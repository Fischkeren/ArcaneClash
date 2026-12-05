package com.arcaneclash.command;

import com.arcaneclash.ArcaneClash;
import com.arcaneclash.classsystem.ClassRegistry;
import com.arcaneclash.classsystem.PlayerClass;
import com.arcaneclash.config.ArcaneClashConfig;
import com.arcaneclash.config.ConfigManager;
import com.arcaneclash.config.MatchRules;
import com.arcaneclash.entity.NaginiEntity;
import com.arcaneclash.entity.PlayerDummyEntity;
import com.arcaneclash.entity.vfx.VfxVariant;
import com.arcaneclash.game.MatchManager;
import com.arcaneclash.game.Team;
import com.arcaneclash.map.LobbySpawn;
import com.arcaneclash.map.ServerMapStore;
import com.arcaneclash.net.ModNetworking;
import com.arcaneclash.net.OpenAdminPayload;
import com.arcaneclash.spell.SpellVfx;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

public final class ArcaneClashCommands {
    private ArcaneClashCommands() {
    }

    public static void init() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> register(dispatcher));
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("ac")
                .executes(context -> help(context.getSource()))
                .then(Commands.literal("help").executes(context -> help(context.getSource())))
                .then(Commands.literal("join").executes(ArcaneClashCommands::join))
                .then(Commands.literal("leave").executes(ArcaneClashCommands::leave))
                .then(Commands.literal("menu").executes(ArcaneClashCommands::openMenu))
                .then(Commands.literal("class")
                        .then(Commands.literal("list").executes(ArcaneClashCommands::classList))
                        .then(Commands.literal("select")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .suggests((context, builder) -> {
                                            for (PlayerClass playerClass : ClassRegistry.all()) {
                                                builder.suggest(playerClass.id().getPath());
                                            }
                                            return builder.buildFuture();
                                        })
                                        .executes(ArcaneClashCommands::selectClass))))
                .then(Commands.literal("team")
                        .then(Commands.literal("join")
                                .then(Commands.literal("red")
                                        .executes(context -> joinTeam(context, Team.RED)))
                                .then(Commands.literal("blue")
                                        .executes(context -> joinTeam(context, Team.BLUE))))
                        .then(Commands.literal("auto").executes(ArcaneClashCommands::autoTeams))
                        .then(Commands.literal("size")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("size", IntegerArgumentType.integer(1, 50))
                                        .executes(ArcaneClashCommands::setTeamSize))))
                .then(Commands.literal("arena")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("pos1").executes(context -> setCorner(context, true)))
                        .then(Commands.literal("pos2").executes(context -> setCorner(context, false)))
                        .then(Commands.literal("spawn")
                                .then(Commands.literal("red")
                                        .executes(context -> setSpawn(context, Team.RED)))
                                .then(Commands.literal("blue")
                                        .executes(context -> setSpawn(context, Team.BLUE)))
                                .then(Commands.literal("spectator")
                                        .executes(ArcaneClashCommands::setSpectatorSpawn)))
                        .then(Commands.literal("info").executes(ArcaneClashCommands::arenaInfo)))
                .then(Commands.literal("map")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("list").executes(ArcaneClashCommands::mapList))
                        .then(Commands.literal("info").executes(ArcaneClashCommands::mapInfo))
                        .then(Commands.literal("save")
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .executes(ArcaneClashCommands::mapSave)))
                        .then(Commands.literal("select")
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .suggests(ArcaneClashCommands::suggestMaps)
                                        .executes(ArcaneClashCommands::mapSelect)))
                        .then(Commands.literal("delete")
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .suggests(ArcaneClashCommands::suggestMaps)
                                        .executes(ArcaneClashCommands::mapDelete))))
                .then(Commands.literal("lobby")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("set").executes(ArcaneClashCommands::setLobby))
                        .then(Commands.literal("info").executes(ArcaneClashCommands::lobbyInfo))
                        .then(Commands.literal("clear").executes(ArcaneClashCommands::clearLobby)))
                .then(Commands.literal("game")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("open").executes(ArcaneClashCommands::openGame))
                        .then(Commands.literal("start").executes(ArcaneClashCommands::startGame))
                        .then(Commands.literal("stop").executes(ArcaneClashCommands::stopGame))
                        .then(Commands.literal("rounds")
                                .executes(context -> {
                                    context.getSource().sendSuccess(() -> Component.translatable(
                                            "command.arcane_clash.rounds_info",
                                            MatchManager.INSTANCE.totalRounds(),
                                            MatchRules.firstToWin(MatchManager.INSTANCE.totalRounds()),
                                            Boolean.toString(ConfigManager.get().overtime)), false);
                                    return 1;
                                })
                                .then(Commands.argument("rounds", IntegerArgumentType.integer(2, 24))
                                        .suggests((context, builder) -> {
                                            for (int option : MatchRules.TOTAL_ROUND_OPTIONS) {
                                                builder.suggest(option);
                                            }
                                            return builder.buildFuture();
                                        })
                                        .executes(ArcaneClashCommands::setTotalRounds)))
                        .then(Commands.literal("overtime")
                                .then(Commands.argument("value", BoolArgumentType.bool())
                                        .executes(ArcaneClashCommands::setOvertime)))
                        .then(Commands.literal("timeout")
                                .then(Commands.argument("seconds", IntegerArgumentType.integer(0, 3600))
                                        .executes(ArcaneClashCommands::setRoundTimeout)))
                        .then(Commands.literal("autostart")
                                .then(Commands.argument("value", BoolArgumentType.bool())
                                        .executes(ArcaneClashCommands::setAutoStart)))
                        .then(Commands.literal("reconnect")
                                .then(Commands.argument("seconds", IntegerArgumentType.integer(0, 300))
                                        .executes(ArcaneClashCommands::setReconnectGrace))))
                .then(Commands.literal("cast")
                        .then(Commands.argument("slot", IntegerArgumentType.integer(1, 5))
                                .executes(ArcaneClashCommands::castSpell)))
                .then(Commands.literal("vfx")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("variant", StringArgumentType.word())
                                .suggests((context, builder) -> {
                                    for (VfxVariant variant : VfxVariant.values()) {
                                        builder.suggest(variant.name().toLowerCase(Locale.ROOT));
                                    }
                                    return builder.buildFuture();
                                })
                                .executes(ArcaneClashCommands::previewVfx)))
                .then(Commands.literal("dummy")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("spawn")
                                .executes(context -> spawnDummy(context, null))
                                .then(Commands.argument("name", StringArgumentType.greedyString())
                                        .executes(context -> spawnDummy(context,
                                                StringArgumentType.getString(context, "name")))))
                        .then(Commands.literal("remove").executes(ArcaneClashCommands::removeDummy))
                        .then(Commands.literal("clear").executes(ArcaneClashCommands::clearDummies)))
                .then(Commands.literal("nagini")
                        .requires(source -> source.hasPermission(2))
                        .executes(ArcaneClashCommands::summonNagini))
                .then(Commands.literal("admin")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("open").executes(ArcaneClashCommands::openAdminBackend))
                        .then(Commands.literal("allowclass")
                                .then(Commands.argument("value", BoolArgumentType.bool())
                                        .executes(context -> setAdminSetting(context, true))))
                        .then(Commands.literal("autogui")
                                .then(Commands.argument("value", BoolArgumentType.bool())
                                        .executes(context -> setAdminSetting(context, false))))
                        .then(Commands.literal("hud")
                                .then(Commands.argument("value", BoolArgumentType.bool())
                                        .executes(ArcaneClashCommands::setCombatHudSetting))))
        );
    }

    private static int help(CommandSourceStack source) {
        source.sendSuccess(() -> Component.translatable("command.arcane_clash.help"), false);
        return 1;
    }

    /** Debug helper: spawns Nagini next to the executing player (no match needed). */
    private static int summonNagini(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        MatchManager.INSTANCE.clearNaginiRespawn(player);
        NaginiEntity nagini = NaginiEntity.summonFor(player);
        if (nagini == null) {
            context.getSource().sendFailure(Component.literal("Nagini spawn failed"));
            return 0;
        }
        context.getSource().sendSuccess(() -> Component.translatable(
                "command.arcane_clash.nagini_spawned"), false);
        return 1;
    }

    private static int previewVfx(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        String raw = StringArgumentType.getString(context, "variant").toUpperCase(Locale.ROOT);
        VfxVariant variant;
        try {
            variant = VfxVariant.valueOf(raw);
        } catch (IllegalArgumentException exception) {
            context.getSource().sendFailure(Component.literal("Unknown VFX variant: " + raw));
            return 0;
        }
        SpellVfx.preview(player, variant);
        context.getSource().sendSuccess(() -> Component.translatable(
                "command.arcane_clash.vfx_preview", variant.name().toLowerCase(Locale.ROOT)), false);
        return 1;
    }

    private static int join(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        MatchManager.INSTANCE.join(player);
        if (ConfigManager.get().autoOpenClassMenuBeforeStart
                && MatchManager.INSTANCE.canOpenMenu(player)) {
            ModNetworking.sendMenuState(player, true);
        }
        return 1;
    }

    private static int leave(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        MatchManager.INSTANCE.leave(context.getSource().getPlayerOrException());
        return 1;
    }

    private static int openMenu(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        if (MatchManager.INSTANCE.canOpenMenu(player)) {
            ModNetworking.sendMenuState(player, true);
        } else {
            context.getSource().sendFailure(Component.translatable("menu.arcane_clash.unavailable"));
        }
        return 1;
    }

    private static int classList(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        source.sendSuccess(() -> Component.translatable("command.arcane_clash.class_list_header"), false);
        for (PlayerClass playerClass : ClassRegistry.all()) {
            source.sendSuccess(() -> Component.translatable("command.arcane_clash.class_list_entry",
                    playerClass.faction().displayName(),
                    playerClass.displayName(),
                    playerClass.description()), false);
        }
        return 1;
    }

    private static int selectClass(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        String raw = StringArgumentType.getString(context, "id");
        ResourceLocation id = raw.contains(":")
                ? ResourceLocation.tryParse(raw)
                : ArcaneClash.id(raw);

        if (id == null || ClassRegistry.get(id) == null) {
            context.getSource().sendFailure(Component.translatable(
                    "command.arcane_clash.class_unknown", raw));
            return 0;
        }

        MatchManager.INSTANCE.selectClass(player, id);
        return 1;
    }

    private static int joinTeam(CommandContext<CommandSourceStack> context, Team team)
            throws CommandSyntaxException {
        MatchManager.INSTANCE.setTeam(context.getSource().getPlayerOrException(), team);
        return 1;
    }

    private static int autoTeams(CommandContext<CommandSourceStack> context) {
        MatchManager.INSTANCE.autoAssignTeams(true);
        return 1;
    }

    private static int setTeamSize(CommandContext<CommandSourceStack> context) {
        int size = IntegerArgumentType.getInteger(context, "size");
        MatchManager.INSTANCE.setTeamSize(size);
        ModNetworking.broadcastAdminSettings(context.getSource().getServer());
        context.getSource().sendSuccess(() -> Component.translatable(
                "command.arcane_clash.team_size_set", size), true);
        return 1;
    }

    private static int setCorner(CommandContext<CommandSourceStack> context, boolean first)
            throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        ArcaneClashConfig config = ConfigManager.get();
        double[] position = {player.getX(), player.getY(), player.getZ()};

        config.arenaDimension = player.serverLevel().dimension().location().toString();
        // Manual corners no longer match the selected saved map.
        config.activeMap = null;
        if (first) {
            config.arenaMin = position;
        } else {
            config.arenaMax = position;
        }
        ConfigManager.save();

        context.getSource().sendSuccess(() -> Component.translatable(
                "command.arcane_clash.arena_pos_set", first ? "1" : "2"), true);
        return 1;
    }

    private static int setSpawn(CommandContext<CommandSourceStack> context, Team team)
            throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        ArcaneClashConfig config = ConfigManager.get();
        double[] position = {player.getX(), player.getY(), player.getZ()};

        config.arenaDimension = player.serverLevel().dimension().location().toString();
        if (team == Team.RED) {
            config.redSpawn = position;
        } else {
            config.blueSpawn = position;
        }
        ConfigManager.save();

        context.getSource().sendSuccess(() -> Component.translatable(
                "command.arcane_clash.arena_spawn_set", team.displayName()), true);
        return 1;
    }

    private static int setSpectatorSpawn(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        ArcaneClashConfig config = ConfigManager.get();

        config.arenaDimension = player.serverLevel().dimension().location().toString();
        config.spectatorSpawn = new double[]{player.getX(), player.getY(), player.getZ()};
        ConfigManager.save();

        context.getSource().sendSuccess(() -> Component.translatable(
                "command.arcane_clash.arena_spawn_set",
                Component.translatable("command.arcane_clash.spectator")), true);
        return 1;
    }

    private static int arenaInfo(CommandContext<CommandSourceStack> context) {
        ArcaneClashConfig config = ConfigManager.get();
        context.getSource().sendSuccess(() -> Component.translatable(
                "command.arcane_clash.arena_info",
                config.arenaDimension,
                formatPosition(config.arenaMin),
                formatPosition(config.arenaMax)), false);
        return 1;
    }

    private static CompletableFuture<Suggestions> suggestMaps(
            CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        for (String name : ServerMapStore.listMapNames(context.getSource().getServer())) {
            builder.suggest(name);
        }
        return builder.buildFuture();
    }

    private static int mapList(CommandContext<CommandSourceStack> context) {
        List<String> names = ServerMapStore.listMapNames(context.getSource().getServer());
        if (names.isEmpty()) {
            context.getSource().sendSuccess(() -> Component.translatable(
                    "command.arcane_clash.map_list_empty"), false);
            return 1;
        }
        context.getSource().sendSuccess(() -> Component.translatable(
                "command.arcane_clash.map_list",
                Integer.toString(names.size()),
                String.join(", ", names)), false);
        return 1;
    }

    private static int mapSave(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        ArcaneClashConfig config = ConfigManager.get();
        if (config.arenaMin == null || config.arenaMax == null) {
            context.getSource().sendFailure(Component.translatable(
                    "command.arcane_clash.map_arena_missing"));
            return 0;
        }

        String rawName = StringArgumentType.getString(context, "name");
        String name = ServerMapStore.sanitizeName(rawName);
        boolean saved = name != null && ServerMapStore.saveMap(
                context.getSource().getServer(), name,
                config.arenaMin, config.arenaMax, config.arenaDimension);
        if (!saved) {
            context.getSource().sendFailure(Component.translatable(
                    "command.arcane_clash.map_save_failed", rawName));
            return 0;
        }

        config.activeMap = name;
        ConfigManager.save();
        context.getSource().sendSuccess(() -> Component.translatable(
                "command.arcane_clash.map_saved", name), true);
        return 1;
    }

    private static int mapSelect(CommandContext<CommandSourceStack> context) {
        String rawName = StringArgumentType.getString(context, "name");
        String name = ServerMapStore.sanitizeName(rawName);
        if (name == null || !ServerMapStore.selectMap(context.getSource().getServer(), name)) {
            context.getSource().sendFailure(Component.translatable(
                    "command.arcane_clash.map_missing", rawName));
            return 0;
        }
        context.getSource().sendSuccess(() -> Component.translatable(
                "command.arcane_clash.map_selected", name), true);
        return 1;
    }

    private static int mapDelete(CommandContext<CommandSourceStack> context) {
        String rawName = StringArgumentType.getString(context, "name");
        String name = ServerMapStore.sanitizeName(rawName);
        if (name == null || !ServerMapStore.deleteMap(context.getSource().getServer(), name)) {
            context.getSource().sendFailure(Component.translatable(
                    "command.arcane_clash.map_missing", rawName));
            return 0;
        }

        ArcaneClashConfig config = ConfigManager.get();
        if (name.equals(ServerMapStore.sanitizeName(config.activeMap))) {
            config.activeMap = null;
            ConfigManager.save();
        }
        context.getSource().sendSuccess(() -> Component.translatable(
                "command.arcane_clash.map_deleted", name), true);
        return 1;
    }

    private static int mapInfo(CommandContext<CommandSourceStack> context) {
        ArcaneClashConfig config = ConfigManager.get();
        String active = config.activeMap == null || config.activeMap.isBlank()
                ? "-"
                : config.activeMap;
        context.getSource().sendSuccess(() -> Component.translatable(
                "command.arcane_clash.map_info",
                active,
                config.arenaDimension,
                formatPosition(config.arenaMin),
                formatPosition(config.arenaMax)), false);
        return 1;
    }

    private static int setLobby(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        if (!ServerMapStore.saveLobby(context.getSource().getServer(), player)) {
            context.getSource().sendFailure(Component.translatable(
                    "command.arcane_clash.lobby_save_failed"));
            return 0;
        }

        context.getSource().sendSuccess(() -> Component.translatable(
                "command.arcane_clash.lobby_set",
                formatPosition(new double[]{player.getX(), player.getY(), player.getZ()}),
                player.serverLevel().dimension().location().toString()), true);
        return 1;
    }

    private static int lobbyInfo(CommandContext<CommandSourceStack> context) {
        LobbySpawn spawn = ServerMapStore.lobby();
        if (spawn == null) {
            context.getSource().sendSuccess(() -> Component.translatable(
                    "command.arcane_clash.lobby_none"), false);
            return 1;
        }
        context.getSource().sendSuccess(() -> Component.translatable(
                "command.arcane_clash.lobby_info",
                formatPosition(new double[]{spawn.x, spawn.y, spawn.z}),
                spawn.dimension), false);
        return 1;
    }

    private static int clearLobby(CommandContext<CommandSourceStack> context) {
        ServerMapStore.clearLobby(context.getSource().getServer());
        context.getSource().sendSuccess(() -> Component.translatable(
                "command.arcane_clash.lobby_cleared"), true);
        return 1;
    }

    private static int openGame(CommandContext<CommandSourceStack> context) {
        boolean opened = MatchManager.INSTANCE.open(context.getSource().getServer());
        if (!opened) {
            context.getSource().sendFailure(Component.translatable(
                    "command.arcane_clash.game_open_failed"));
            return 0;
        }
        context.getSource().sendSuccess(() -> Component.translatable(
                "command.arcane_clash.game_opened"), true);
        return 1;
    }

    private static int startGame(CommandContext<CommandSourceStack> context) {
        MatchManager.StartResult result = MatchManager.INSTANCE.start(context.getSource().getServer());
        return switch (result) {
            case OK -> {
                context.getSource().sendSuccess(() -> Component.translatable(
                        "command.arcane_clash.game_started"), true);
                yield 1;
            }
            case NOT_WAITING -> failure(context.getSource(), "command.arcane_clash.game_not_waiting");
            case NO_PLAYERS -> failure(context.getSource(), "command.arcane_clash.no_players");
            case ARENA_MISSING -> failure(context.getSource(), "game.arcane_clash.arena_missing");
            case NEED_BOTH_TEAMS -> failure(context.getSource(), "game.arcane_clash.need_both_teams");
            case TEAMS_FULL -> failure(context.getSource(), "command.arcane_clash.teams_full");
            case NO_CAPTURE_POINT -> failure(context.getSource(), "game.arcane_clash.no_capture_point");
        };
    }

    private static int stopGame(CommandContext<CommandSourceStack> context) {
        boolean stopped = MatchManager.INSTANCE.stop(context.getSource().getServer());
        if (!stopped) {
            context.getSource().sendFailure(Component.translatable(
                    "command.arcane_clash.game_not_running"));
            return 0;
        }
        context.getSource().sendSuccess(() -> Component.translatable(
                "command.arcane_clash.game_stopped"), true);
        return 1;
    }

    private static int setTotalRounds(CommandContext<CommandSourceStack> context) {
        int rounds = IntegerArgumentType.getInteger(context, "rounds");
        if (!MatchRules.isValidTotalRounds(rounds)) {
            context.getSource().sendFailure(Component.translatable(
                    "command.arcane_clash.rounds_invalid"));
            return 0;
        }
        MatchManager.INSTANCE.setTotalRounds(rounds);
        ModNetworking.broadcastAdminSettings(context.getSource().getServer());
        context.getSource().sendSuccess(() -> Component.translatable(
                "command.arcane_clash.rounds_set", rounds,
                MatchRules.firstToWin(rounds)), true);
        return 1;
    }

    private static int setOvertime(CommandContext<CommandSourceStack> context) {
        boolean value = BoolArgumentType.getBool(context, "value");
        ConfigManager.get().overtime = value;
        ConfigManager.save();
        MatchManager.INSTANCE.refreshMatchRules();
        ModNetworking.broadcastAdminSettings(context.getSource().getServer());
        context.getSource().sendSuccess(() -> Component.translatable(
                "command.arcane_clash.overtime_set", Boolean.toString(value)), true);
        return 1;
    }

    private static int setRoundTimeout(CommandContext<CommandSourceStack> context) {
        int seconds = IntegerArgumentType.getInteger(context, "seconds");
        ConfigManager.get().roundTimeSeconds = seconds;
        ConfigManager.save();
        context.getSource().sendSuccess(() -> Component.literal(seconds <= 0
                ? "Round timeout disabled"
                : "Round timeout: " + seconds + " seconds"), true);
        return 1;
    }

    private static int setAutoStart(CommandContext<CommandSourceStack> context) {
        boolean value = BoolArgumentType.getBool(context, "value");
        ConfigManager.get().autoStartWhenFull = value;
        ConfigManager.save();
        context.getSource().sendSuccess(() -> Component.literal(
                "Auto start when full: " + value), true);
        return 1;
    }

    private static int setReconnectGrace(CommandContext<CommandSourceStack> context) {
        int seconds = IntegerArgumentType.getInteger(context, "seconds");
        ConfigManager.get().reconnectGraceSeconds = seconds;
        ConfigManager.save();
        context.getSource().sendSuccess(() -> Component.literal(
                "Reconnect grace: " + seconds + " seconds"), true);
        return 1;
    }

    private static int castSpell(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        int slot = IntegerArgumentType.getInteger(context, "slot") - 1;
        MatchManager.INSTANCE.castSpell(player, slot);
        return 1;
    }

    private static int spawnDummy(CommandContext<CommandSourceStack> context, String name)
            throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        ServerLevel level = player.serverLevel();
        PlayerDummyEntity dummy = PlayerDummyEntity.TYPE.create(level);
        if (dummy == null) {
            context.getSource().sendFailure(Component.translatable(
                    "command.arcane_clash.dummy_spawn_failed"));
            return 0;
        }

        Vec3 look = player.getViewVector(1.0F);
        dummy.moveTo(player.getX() + look.x * 3.0, player.getY(), player.getZ() + look.z * 3.0,
                player.getYRot(), 0.0F);
        dummy.setCustomName(name == null || name.isBlank()
                ? Component.translatable("entity.arcane_clash.player_dummy")
                : Component.literal(name));
        dummy.setCustomNameVisible(true);
        dummy.setHealth(dummy.getMaxHealth());
        level.addFreshEntity(dummy);

        context.getSource().sendSuccess(() -> Component.translatable(
                "command.arcane_clash.dummy_spawned", dummy.getName()), true);
        return 1;
    }

    private static int removeDummy(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        List<PlayerDummyEntity> dummies = player.serverLevel().getEntitiesOfClass(
                PlayerDummyEntity.class, player.getBoundingBox().inflate(32.0));
        PlayerDummyEntity nearest = dummies.stream()
                .min(Comparator.comparingDouble(dummy -> dummy.distanceToSqr(player)))
                .orElse(null);
        if (nearest == null) {
            context.getSource().sendFailure(Component.translatable(
                    "command.arcane_clash.dummy_none"));
            return 0;
        }
        nearest.discard();
        context.getSource().sendSuccess(() -> Component.translatable(
                "command.arcane_clash.dummy_removed", nearest.getName()), true);
        return 1;
    }

    private static int openAdminBackend(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        ServerPlayNetworking.send(player, new OpenAdminPayload());
        context.getSource().sendSuccess(() -> Component.translatable(
                "command.arcane_clash.admin_opened"), false);
        return 1;
    }

    private static int setAdminSetting(CommandContext<CommandSourceStack> context, boolean allowClass) {
        boolean value = BoolArgumentType.getBool(context, "value");
        if (allowClass) {
            ConfigManager.get().allowClassMenuBeforeStart = value;
        } else {
            ConfigManager.get().autoOpenClassMenuBeforeStart = value;
        }
        ConfigManager.save();
        ModNetworking.broadcastAdminSettings(context.getSource().getServer());
        context.getSource().sendSuccess(() -> Component.translatable(
                allowClass
                        ? "command.arcane_clash.admin_allowclass"
                        : "command.arcane_clash.admin_autogui",
                Boolean.toString(value)), true);
        return 1;
    }

    private static int setCombatHudSetting(CommandContext<CommandSourceStack> context) {
        boolean value = BoolArgumentType.getBool(context, "value");
        ConfigManager.get().showCombatHudBeforeStart = value;
        ConfigManager.save();
        ModNetworking.broadcastAdminSettings(context.getSource().getServer());
        context.getSource().sendSuccess(() -> Component.translatable(
                "command.arcane_clash.admin_hud", Boolean.toString(value)), true);
        return 1;
    }

    private static int clearDummies(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        List<PlayerDummyEntity> dummies = player.serverLevel().getEntitiesOfClass(
                PlayerDummyEntity.class, player.getBoundingBox().inflate(256.0));
        int count = dummies.size();
        dummies.forEach(PlayerDummyEntity::discard);
        context.getSource().sendSuccess(() -> Component.translatable(
                "command.arcane_clash.dummy_cleared", count), true);
        return 1;
    }

    private static int failure(CommandSourceStack source, String key) {
        source.sendFailure(Component.translatable(key));
        return 0;
    }

    private static String formatPosition(double[] position) {
        if (position == null || position.length < 3) {
            return "unset";
        }
        return String.format(Locale.ROOT, "%.1f, %.1f, %.1f", position[0], position[1], position[2]);
    }
}
