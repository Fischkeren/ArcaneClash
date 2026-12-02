package com.arcaneclash.net;

import com.arcaneclash.block.StrongholdAltarBlockEntity;
import com.arcaneclash.classsystem.PlayerClass;
import com.arcaneclash.config.ConfigManager;
import com.arcaneclash.config.MatchRules;
import com.arcaneclash.game.GamePhase;
import com.arcaneclash.game.MatchManager;
import com.arcaneclash.game.MatchMode;
import com.arcaneclash.game.PlayerProfile;
import com.arcaneclash.game.Team;
import com.arcaneclash.spell.Spell;
import com.arcaneclash.spell.SpellRegistry;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

public final class ModNetworking {
    private static int syncTicks;

    private ModNetworking() {
    }

    public static void init() {
        PayloadTypeRegistry.playC2S().register(CastSpellPayload.TYPE, CastSpellPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(RequestMenuPayload.TYPE, RequestMenuPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(SelectClassPayload.TYPE, SelectClassPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(SelectTeamPayload.TYPE, SelectTeamPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(SelectLoadoutPayload.TYPE, SelectLoadoutPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(RequestAdminSettingsPayload.TYPE, RequestAdminSettingsPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(UpdateAdminSettingsPayload.TYPE, UpdateAdminSettingsPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(UpdateCapturePointPayload.TYPE, UpdateCapturePointPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenCapturePointPayload.TYPE, OpenCapturePointPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(MenuStatePayload.TYPE, MenuStatePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(CombatSyncPayload.TYPE, CombatSyncPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(AdminSettingsPayload.TYPE, AdminSettingsPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SpellUnlockPayload.TYPE, SpellUnlockPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenAdminPayload.TYPE, OpenAdminPayload.CODEC);

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                sendAdminSettings(handler.getPlayer()));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++syncTicks < 10) {
                return;
            }
            syncTicks = 0;
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                sendCombatSync(player);
            }
        });

        ServerPlayNetworking.registerGlobalReceiver(CastSpellPayload.TYPE, (payload, context) ->
                context.server().execute(() -> {
                    MatchManager.INSTANCE.castSpell(context.player(), payload.slot());
                    sendCombatSync(context.player());
                }));

        ServerPlayNetworking.registerGlobalReceiver(RequestMenuPayload.TYPE, (payload, context) ->
                context.server().execute(() -> handleMenuRequest(context.player(), payload.showMessage())));

        ServerPlayNetworking.registerGlobalReceiver(SelectClassPayload.TYPE, (payload, context) ->
                context.server().execute(() -> {
                    ServerPlayer player = context.player();
                    ResourceLocation classId = ResourceLocation.tryParse(payload.classId());
                    if (classId != null) {
                        MatchManager.INSTANCE.selectClass(player, classId);
                    }
                    sendMenuState(player, false);
                    sendCombatSync(player);
                }));

        ServerPlayNetworking.registerGlobalReceiver(SelectTeamPayload.TYPE, (payload, context) ->
                context.server().execute(() -> {
                    ServerPlayer player = context.player();
                    Team team = Team.byId(payload.teamId());
                    if (team != null) {
                        MatchManager.INSTANCE.setTeam(player, team);
                    }
                    sendMenuState(player, false);
                    sendCombatSync(player);
                }));

        ServerPlayNetworking.registerGlobalReceiver(SelectLoadoutPayload.TYPE, (payload, context) ->
                context.server().execute(() -> {
                    ServerPlayer player = context.player();
                    MatchManager.INSTANCE.setLoadout(player, decodeLoadout(payload.spells()));
                    sendMenuState(player, false);
                    sendCombatSync(player);
                }));

        ServerPlayNetworking.registerGlobalReceiver(RequestAdminSettingsPayload.TYPE, (payload, context) ->
                context.server().execute(() -> sendAdminSettings(context.player())));

        ServerPlayNetworking.registerGlobalReceiver(UpdateCapturePointPayload.TYPE, (payload, context) ->
                context.server().execute(() -> {
                    ServerPlayer player = context.player();
                    if (!player.hasPermissions(2)) {
                        return;
                    }
                    if (player.level().getBlockEntity(payload.pos())
                            instanceof StrongholdAltarBlockEntity altar) {
                        altar.setRadius(payload.radius());
                        altar.setCircular(payload.circular());
                    }
                }));

        ServerPlayNetworking.registerGlobalReceiver(UpdateAdminSettingsPayload.TYPE, (payload, context) ->
                context.server().execute(() -> {
                    ServerPlayer player = context.player();
                    if (!player.hasPermissions(2)) {
                        return;
                    }
                    ConfigManager.get().allowClassMenuBeforeStart = payload.allowClassMenuBeforeStart();
                    ConfigManager.get().autoOpenClassMenuBeforeStart = payload.autoOpenClassMenuBeforeStart();
                    ConfigManager.get().showCombatHudBeforeStart = payload.showCombatHudBeforeStart();
                    if (payload.teamSize() >= 1 && payload.teamSize() <= 50) {
                        ConfigManager.get().teamSize = payload.teamSize();
                    }
                    if (MatchRules.isValidTotalRounds(payload.totalRounds())) {
                        ConfigManager.get().totalRounds = payload.totalRounds();
                    }
                    ConfigManager.get().overtime = payload.overtime();
                    ConfigManager.get().blackUnlockRound = payload.blackUnlockRound();
                    ConfigManager.get().blackRandom = payload.blackRandom();
                    ConfigManager.get().blackUnlockInterval = payload.blackUnlockInterval();
                    ConfigManager.get().ancientUnlockRound = payload.ancientUnlockRound();
                    ConfigManager.get().ancientRandom = payload.ancientRandom();
                    ConfigManager.get().ancientUnlockInterval = payload.ancientUnlockInterval();
                    boolean skillsBefore = ConfigManager.get().allowSkillsBeforeStart;
                    ConfigManager.get().allowSkillsBeforeStart = payload.allowSkillsBeforeStart();
                    ConfigManager.get().matchMode = MatchMode.byOrdinal(payload.matchMode());
                    ConfigManager.get().captureScore = payload.captureScore();
                    ConfigManager.save();
                    if (!skillsBefore && payload.allowSkillsBeforeStart()) {
                        MatchManager.INSTANCE.refillPreMatchMana();
                    }
                    MatchManager.INSTANCE.refreshMatchRules();
                    broadcastAdminSettings(context.server());

                    if (payload.autoOpenClassMenuBeforeStart()) {
                        for (ServerPlayer target : context.server().getPlayerList().getPlayers()) {
                            if (MatchManager.INSTANCE.canOpenMenu(target)) {
                                sendMenuState(target, true);
                            }
                        }
                    }
                }));
    }

    public static void openCapturePointScreen(ServerPlayer player,
                                              StrongholdAltarBlockEntity altar) {
        ServerPlayNetworking.send(player, new OpenCapturePointPayload(
                altar.getBlockPos(), altar.getRadius(), altar.isCircular()));
    }

    public static void sendAdminSettings(ServerPlayer player) {
        ServerPlayNetworking.send(player, new AdminSettingsPayload(
                ConfigManager.get().allowClassMenuBeforeStart,
                ConfigManager.get().autoOpenClassMenuBeforeStart,
                ConfigManager.get().showCombatHudBeforeStart,
                ConfigManager.get().teamSize,
                ConfigManager.get().totalRounds,
                ConfigManager.get().overtime,
                ConfigManager.get().blackUnlockRound,
                ConfigManager.get().blackRandom,
                ConfigManager.get().blackUnlockInterval,
                ConfigManager.get().ancientUnlockRound,
                ConfigManager.get().ancientRandom,
                ConfigManager.get().ancientUnlockInterval,
                ConfigManager.get().allowSkillsBeforeStart,
                ConfigManager.get().matchMode.ordinal(),
                ConfigManager.get().captureScore
        ));
    }

    public static void broadcastAdminSettings(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            sendAdminSettings(player);
        }
    }

    public static void sendCombatSync(ServerPlayer player) {
        PlayerProfile profile = MatchManager.INSTANCE.hudProfile(player);
        if (profile == null) {
            // Push an inactive snapshot so the client stops showing its last
            // combat HUD immediately after leaving/resetting a match instead
            // of waiting for the 2s staleness timer.
            ServerPlayNetworking.send(player, new CombatSyncPayload(
                    "", "", 0, 0, 0, 0, 0,
                    0, 0, 0, 0, 0,
                    CombatSyncPayload.pack(false, false, GamePhase.CLOSED, null),
                    0, 0, 0, 0, 0, 100, 100, 0));
            return;
        }

        PlayerClass playerClass = profile.playerClass();
        long now = player.serverLevel().getGameTime();
        int[] cooldowns = new int[5];

        for (int slot = 0; slot < 4; slot++) {
            if (slot >= profile.loadout.size()) {
                continue;
            }
            Spell spell = SpellRegistry.get(profile.loadout.get(slot));
            if (spell != null) {
                long remaining = profile.cooldowns.getOrDefault(spell.id(), 0L) - now;
                cooldowns[slot] = (int) Math.max(0, Math.min(profile.cooldownTicks(spell), remaining));
            }
        }

        if (playerClass != null) {
            Spell ultimate = playerClass.ultimate();
            if (ultimate != null) {
                long remaining = profile.cooldowns.getOrDefault(ultimate.id(), 0L) - now;
                cooldowns[4] = (int) Math.max(0, Math.min(profile.cooldownTicks(ultimate), remaining));
            }
        }

        GamePhase phase = MatchManager.INSTANCE.phase();
        boolean active = phase == GamePhase.COUNTDOWN
                || phase == GamePhase.RUNNING
                || phase == GamePhase.ROUND_END;

        int costMultiplier = profile.isManaDrought(now) ? 200 : 100;
        double passiveCooldown = playerClass != null && playerClass.passive() != null
                ? playerClass.passive().cooldownMultiplier() : 1.0;
        int cooldownMultiplier = (int) Math.round(passiveCooldown * 100);
        int droughtRemaining = profile.isManaDrought(now)
                ? (int) Math.max(0L, profile.manaDroughtUntil - now) : 0;

        ServerPlayNetworking.send(player, new CombatSyncPayload(
                profile.classId == null ? "" : profile.classId.toString(),
                encodeLoadout(profile.loadout),
                (int) Math.round(profile.mana),
                (int) Math.round(profile.maxResource()),
                (int) Math.round(profile.shield),
                profile.shieldColor.ordinal(),
                (int) Math.round(profile.resilience),
                cooldowns[0], cooldowns[1], cooldowns[2], cooldowns[3], cooldowns[4],
                CombatSyncPayload.pack(active, profile.alive, phase, profile.team),
                MatchManager.INSTANCE.roundNumber(),
                MatchManager.INSTANCE.roundWins(Team.RED),
                MatchManager.INSTANCE.roundWins(Team.BLUE),
                MatchManager.INSTANCE.channelRemainingTicks(player),
                MatchManager.INSTANCE.channelTotalTicks(player),
                costMultiplier,
                cooldownMultiplier,
                droughtRemaining
        ));
    }

    private static void handleMenuRequest(ServerPlayer player, boolean notify) {
        if (MatchManager.INSTANCE.canOpenMenu(player)) {
            MatchManager.INSTANCE.sendSpellUnlocks(player);
            sendMenuState(player, true);
            return;
        }
        if (notify) {
            GamePhase phase = MatchManager.INSTANCE.phase();
            boolean preStart = phase == GamePhase.WAITING || phase == GamePhase.COUNTDOWN;
            String key = preStart && !ConfigManager.get().allowClassMenuBeforeStart
                    ? "game.arcane_clash.class_menu_disabled"
                    : "menu.arcane_clash.unavailable";
            player.displayClientMessage(Component.translatable(key)
                    .withStyle(ChatFormatting.RED), true);
        }
        sendMenuState(player, false);
    }

    public static void sendMenuState(ServerPlayer player, boolean open) {
        MatchManager.MenuSnapshot snapshot = MatchManager.INSTANCE.menuSnapshot(player);
        if (snapshot == null) {
            // Close any menu the client still has open after leaving the match.
            ServerPlayNetworking.send(player, new MenuStatePayload(
                    MenuStatePayload.pack(GamePhase.CLOSED, false, false),
                    "", "", "", MatchManager.INSTANCE.teamSize(), 0, 0));
            return;
        }

        String teamId = snapshot.team() == null ? "" : snapshot.team().id();
        String classId = snapshot.classId() == null ? "" : snapshot.classId().toString();
        ServerPlayNetworking.send(player, new MenuStatePayload(
                MenuStatePayload.pack(snapshot.phase(), open,
                        MatchManager.INSTANCE.canOpenMenu(player)),
                teamId,
                classId,
                encodeLoadout(snapshot.loadout()),
                snapshot.teamSize(),
                snapshot.redCount(),
                snapshot.blueCount()
        ));
    }

    public static String encodeLoadout(List<ResourceLocation> loadout) {
        StringBuilder builder = new StringBuilder();
        for (ResourceLocation id : loadout) {
            if (builder.length() > 0) {
                builder.append(',');
            }
            builder.append(id);
        }
        return builder.toString();
    }

    public static List<ResourceLocation> decodeLoadout(String value) {
        List<ResourceLocation> result = new ArrayList<>();
        if (value == null || value.isBlank()) {
            return result;
        }
        for (String part : value.split(",")) {
            ResourceLocation id = ResourceLocation.tryParse(part.trim());
            if (id != null) {
                result.add(id);
            }
        }
        return result;
    }
}
