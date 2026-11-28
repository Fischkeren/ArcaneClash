package com.arcaneclash.game;

import com.arcaneclash.ArcaneClash;
import com.arcaneclash.block.ModBlocks;
import com.arcaneclash.block.StrongholdAltarBlockEntity;
import com.arcaneclash.classsystem.ClassRegistry;
import com.arcaneclash.classsystem.Passive;
import com.arcaneclash.classsystem.PlayerClass;
import com.arcaneclash.config.ArcaneClashConfig;
import com.arcaneclash.config.ConfigManager;
import com.arcaneclash.config.MatchRules;
import com.arcaneclash.entity.PlayerDummyEntity;
import com.arcaneclash.item.WandItems;
import com.arcaneclash.net.SpellUnlockPayload;
import com.arcaneclash.spell.BlackFlash;
import com.arcaneclash.spell.Spell;
import com.arcaneclash.spell.SpellAccess;
import com.arcaneclash.spell.SpellEffects;
import com.arcaneclash.spell.SpellRegistry;
import com.arcaneclash.spell.SpellTargeting;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Owns the whole match lifecycle:
 * CLOSED -> WAITING -> COUNTDOWN -> RUNNING -> (ROUND_END -> COUNTDOWN)* -> ENDING -> CLOSED.
 * Everything runs on the server thread.
 */
public final class MatchManager {
    public static final MatchManager INSTANCE = new MatchManager();

    public static final String[] HUD_KEYS = {"Z", "X", "C", "V", "R"};

    public enum StartResult {
        OK,
        NOT_WAITING,
        NO_PLAYERS,
        ARENA_MISSING,
        NEED_BOTH_TEAMS,
        TEAMS_FULL,
        NO_CAPTURE_POINT
    }

    /** Data shown by the client-side class/team selection screen. */
    public record MenuSnapshot(
            GamePhase phase,
            Team team,
            ResourceLocation classId,
            List<ResourceLocation> loadout,
            int teamSize,
            int redCount,
            int blueCount
    ) {
    }

    private record SpellChannel(ResourceLocation spellId, int slot, long startTick, long endTick,
                                LivingEntity target) {
    }

    private static final class CapturePoint {
        final BlockPos pos;
        Team owner;
        int progress;

        CapturePoint(BlockPos pos) {
            this.pos = pos;
        }
    }

    private final Map<UUID, PlayerProfile> participants = new LinkedHashMap<>();
    private final Map<UUID, PlayerProfile> lobbyChoices = new LinkedHashMap<>();
    private final Map<Team, Integer> roundWins = new EnumMap<>(Team.class);
    private final Map<UUID, SpellChannel> channels = new ConcurrentHashMap<>();

    private final Set<ResourceLocation> unlockedBlack = new LinkedHashSet<>();
    private final Set<ResourceLocation> unlockedAncient = new LinkedHashSet<>();
    private final Random random = new Random();
    private int lastUnlockRound;

    private GamePhase phase = GamePhase.CLOSED;
    private int roundNumber;
    private Team lastRoundWinner;
    private int phaseTicks;
    private int hudTicks;
    private int boundaryTicks;
    private Arena arena;
    private Team winner;
    private MinecraftServer server;

    /** Regulation round count; {@link #targetWins} is the wins needed to take it. */
    private int regulationRounds;
    private int targetWins;
    private boolean inOvertime;
    private int overtimeStartRound;

    private MatchMode activeMatchMode = MatchMode.TEAM_DEATHMATCH;
    private final List<CapturePoint> capturePoints = new ArrayList<>();
    private int captureTarget = 160;
    /** Safety cap so a huge arena cannot freeze the server during the scan. */
    private static final long MAX_CAPTURE_SCAN_BLOCKS = 2_000_000L;

    private MatchManager() {
    }

    public void init() {
        ServerTickEvents.END_SERVER_TICK.register(this::tick);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(this::allowDamage);
        ServerLivingEntityEvents.AFTER_DAMAGE.register(this::afterDamage);
        ServerLivingEntityEvents.ALLOW_DEATH.register(this::allowDeath);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> onDisconnect(handler.getPlayer()));
    }

    // ------------------------------------------------------------------
    // Accessors
    // ------------------------------------------------------------------

    public GamePhase phase() {
        return phase;
    }

    public Collection<PlayerProfile> participants() {
        return Collections.unmodifiableCollection(participants.values());
    }

    public PlayerProfile profile(UUID uuid) {
        return participants.get(uuid);
    }

    public PlayerProfile profile(ServerPlayer player) {
        return player == null ? null : participants.get(player.getUUID());
    }

    /**
     * Profile used by the combat HUD. Falls back to the pre-match lobby
     * selection while waiting, so the HUD can preview the chosen class.
     */
    public PlayerProfile hudProfile(ServerPlayer player) {
        if (player == null) {
            return null;
        }
        PlayerProfile participant = participants.get(player.getUUID());
        if (participant != null) {
            return participant;
        }
        if ((phase == GamePhase.CLOSED || phase == GamePhase.WAITING)
                && (ConfigManager.get().showCombatHudBeforeStart
                || ConfigManager.get().allowSkillsBeforeStart)) {
            return lobbyProfile(player);
        }
        return null;
    }

    public Arena arena() {
        return arena;
    }

    public Team winner() {
        return winner;
    }

    public int teamSize() {
        return ConfigManager.get().teamSize;
    }

    public int roundNumber() {
        return roundNumber;
    }

    public int totalRounds() {
        return ConfigManager.get().totalRounds;
    }

    /** Round wins needed to take the current regulation (or overtime) segment. */
    public int targetWins() {
        return targetWins;
    }

    public boolean inOvertime() {
        return inOvertime;
    }

    public int roundWins(Team team) {
        return roundWins.getOrDefault(team, 0);
    }

    public Team lastRoundWinner() {
        return lastRoundWinner;
    }

    public Set<ResourceLocation> unlockedBlack() {
        return Collections.unmodifiableSet(unlockedBlack);
    }

    public Set<ResourceLocation> unlockedAncient() {
        return Collections.unmodifiableSet(unlockedAncient);
    }

    /** Applies a round count and resets the unlock schedule to its defaults. */
    public void setTotalRounds(int totalRounds) {
        if (!MatchRules.isValidTotalRounds(totalRounds)) {
            return;
        }
        ArcaneClashConfig config = ConfigManager.get();
        config.totalRounds = totalRounds;
        MatchRules.UnlockDefault defaults = MatchRules.defaultUnlock(totalRounds);
        config.blackUnlockRound = defaults.unlockRound();
        config.blackRandom = defaults.random();
        config.blackUnlockInterval = defaults.interval();
        config.ancientUnlockRound = defaults.unlockRound();
        config.ancientRandom = defaults.random();
        config.ancientUnlockInterval = defaults.interval();
        ConfigManager.save();
        refreshMatchRules();
    }

    /**
     * Re-reads format rules after an admin change. A match in progress keeps
     * its score; the new regulation target applies immediately.
     */
    public void refreshMatchRules() {
        if (phase == GamePhase.CLOSED || phase == GamePhase.WAITING) {
            return;
        }
        if (!inOvertime) {
            regulationRounds = ConfigManager.get().totalRounds;
            targetWins = MatchRules.firstToWin(regulationRounds);
        }
    }

    /** True while the match has not started yet (lobby, waiting or countdown). */
    public boolean isPreStartPhase() {
        return phase == GamePhase.CLOSED
                || phase == GamePhase.WAITING
                || phase == GamePhase.COUNTDOWN;
    }

    /** True when spells may be cast outside a live round. */
    public boolean preMatchCastingAllowed() {
        return ConfigManager.get().allowSkillsBeforeStart && isPreStartPhase();
    }

    /** Fills pre-match mana and hands out wands when lobby casting is enabled. */
    public void refillPreMatchMana() {
        if (!isPreStartPhase()) {
            return;
        }
        for (PlayerProfile profile : lobbyChoices.values()) {
            profile.mana = profile.maxResource();
            ServerPlayer player = online(profile);
            if (player != null && isWandUser(profile.playerClass())) {
                giveWand(player, profile);
            }
        }
        for (PlayerProfile profile : participants.values()) {
            if (!profile.alive) {
                continue;
            }
            profile.mana = profile.maxResource();
            ServerPlayer player = online(profile);
            if (player != null && isWandUser(profile.playerClass())) {
                giveWand(player, profile);
            }
        }
    }

    public MenuSnapshot menuSnapshot(ServerPlayer player) {
        PlayerProfile profile = participants.get(player.getUUID());
        if (profile == null) {
            if (!canOpenMenu(player)) {
                return null;
            }
            profile = lobbyProfile(player);
        }
        return new MenuSnapshot(
                phase,
                profile.team,
                profile.classId,
                List.copyOf(profile.loadout),
                teamSize(),
                (int) teamCountIncludingLobby(Team.RED),
                (int) teamCountIncludingLobby(Team.BLUE)
        );
    }

    public boolean canOpenMenu(ServerPlayer player) {
        if (!ConfigManager.get().allowClassMenuBeforeStart) {
            return false;
        }
        return phase == GamePhase.CLOSED
                || phase == GamePhase.WAITING
                || phase == GamePhase.COUNTDOWN;
    }

    private PlayerProfile lobbyProfile(ServerPlayer player) {
        return lobbyChoices.computeIfAbsent(player.getUUID(), id -> {
            PlayerProfile profile = PlayerProfile.snapshot(player);
            profile.mana = 0.0;
            return profile;
        });
    }

    public void setTeamSize(int size) {
        ConfigManager.get().teamSize = size;
        ConfigManager.save();
    }

    // ------------------------------------------------------------------
    // Lobby / player flow
    // ------------------------------------------------------------------

    public boolean open(MinecraftServer server) {
        if (phase != GamePhase.CLOSED) {
            return false;
        }
        this.server = server;
        phase = GamePhase.WAITING;
        phaseTicks = 0;
        winner = null;
        broadcast(Component.translatable("game.arcane_clash.opened"));
        return true;
    }

    public boolean join(ServerPlayer player) {
        if (phase != GamePhase.WAITING) {
            player.displayClientMessage(Component.translatable("game.arcane_clash.cannot_join")
                    .withStyle(ChatFormatting.RED), false);
            return false;
        }
        if (participants.containsKey(player.getUUID())) {
            player.displayClientMessage(Component.translatable("game.arcane_clash.already_joined")
                    .withStyle(ChatFormatting.YELLOW), false);
            return false;
        }

        PlayerProfile profile = PlayerProfile.snapshot(player);
        profile.mana = 0.0;

        PlayerProfile choice = lobbyChoices.remove(player.getUUID());
        if (choice != null) {
            profile.classId = choice.classId;
            profile.setLoadout(choice.loadout);
            profile.team = choice.team;
            if (profile.team != null && teamCountIncludingLobby(profile.team) >= teamSize()) {
                player.displayClientMessage(Component.translatable(
                        "game.arcane_clash.team_full", profile.team.displayName()), false);
                profile.team = null;
            }
        }
        participants.put(player.getUUID(), profile);

        broadcast(Component.translatable("game.arcane_clash.joined", player.getName()));
        player.displayClientMessage(Component.translatable("game.arcane_clash.menu_hint")
                .withStyle(ChatFormatting.YELLOW), false);
        sendSpellUnlocks(player);
        refreshHud(player);
        return true;
    }

    public boolean leave(ServerPlayer player) {
        PlayerProfile profile = participants.get(player.getUUID());
        if (profile == null) {
            player.displayClientMessage(Component.translatable("game.arcane_clash.not_joined")
                    .withStyle(ChatFormatting.YELLOW), false);
            return false;
        }

        if (phase == GamePhase.RUNNING && profile.alive) {
            eliminate(player);
        }
        channels.remove(player.getUUID());
        participants.remove(player.getUUID());
        restoreLobby(player, profile);
        broadcast(Component.translatable("game.arcane_clash.left", player.getName()));
        refreshAllHud();
        return true;
    }

    public boolean selectClass(ServerPlayer player, ResourceLocation classId) {
        PlayerClass playerClass = ClassRegistry.get(classId);
        if (playerClass == null) {
            return false;
        }

        PlayerProfile profile = participants.get(player.getUUID());
        boolean lobby = profile == null;
        if (lobby) {
            if (!canOpenMenu(player)) {
                player.displayClientMessage(Component.translatable("game.arcane_clash.class_locked")
                        .withStyle(ChatFormatting.RED), false);
                return false;
            }
            profile = lobbyProfile(player);
        } else if (phase != GamePhase.WAITING && phase != GamePhase.COUNTDOWN) {
            player.displayClientMessage(Component.translatable("game.arcane_clash.class_locked")
                    .withStyle(ChatFormatting.RED), false);
            return false;
        }

        PlayerClass previousClass = profile.playerClass();
        boolean classChanged = previousClass == null
                || !previousClass.id().equals(classId);
        profile.classId = classId;
        boolean postStart = phase == GamePhase.COUNTDOWN
                || phase == GamePhase.RUNNING
                || phase == GamePhase.ROUND_END;
        // Before the match the class default is a preview; after the start the
        // player learns/chooses their four spells in the in-match menu.
        profile.setLoadout(postStart ? List.of() : playerClass.defaultLoadout());
        boolean preMatchCasting = ConfigManager.get().allowSkillsBeforeStart
                && (lobby ? isPreStartPhase() : phase == GamePhase.WAITING);
        profile.mana = lobby && !preMatchCasting ? 0.0 : playerClass.maxResource();
        if (classChanged) {
            profile.cooldowns.clear();
            profile.blackFlashCharges = 0;
            profile.masterBlackFlashCooldownUntil = 0L;
        }
        profile.clearShield();

        if (!lobby) {
            if (classChanged) {
                channels.remove(player.getUUID());
            }
            if (phase == GamePhase.COUNTDOWN) {
                player.removeAllEffects();
                applyPassive(player, profile);
                giveWand(player, profile);
            } else if (preMatchCasting) {
                syncPreMatchWand(player, profile, playerClass, previousClass);
            }
        } else if (preMatchCasting) {
            syncPreMatchWand(player, profile, playerClass, previousClass);
        }

        player.displayClientMessage(Component.translatable("game.arcane_clash.class_selected",
                playerClass.displayName()), false);
        refreshHud(player);
        return true;
    }

    public boolean setTeam(ServerPlayer player, Team team) {
        PlayerProfile profile = participants.get(player.getUUID());
        boolean lobby = profile == null;
        if (lobby) {
            if (!canOpenMenu(player)) {
                player.displayClientMessage(Component.translatable("game.arcane_clash.team_locked")
                        .withStyle(ChatFormatting.RED), false);
                return false;
            }
            profile = lobbyProfile(player);
        } else {
            boolean teamChangesAllowed = phase == GamePhase.WAITING
                    || (phase == GamePhase.COUNTDOWN && roundNumber <= 1);
            if (!teamChangesAllowed) {
                player.displayClientMessage(Component.translatable("game.arcane_clash.team_locked")
                        .withStyle(ChatFormatting.RED), false);
                return false;
            }
        }
        if (profile.team == team) {
            return true;
        }
        if (teamCountIncludingLobby(team) >= teamSize()) {
            player.displayClientMessage(Component.translatable("game.arcane_clash.team_full",
                    team.displayName()), false);
            return false;
        }

        profile.team = team;
        player.displayClientMessage(Component.translatable("game.arcane_clash.team_changed",
                team.displayName()), false);

        // During the countdown participants are already at their spawn, so move them.
        if (!lobby && phase == GamePhase.COUNTDOWN && arena != null && server != null) {
            ServerLevel level = arena.level(server);
            if (level != null) {
                Vec3 spawn = arena.spawn(team);
                player.teleportTo(level, spawn.x, spawn.y, spawn.z,
                        player.getYRot(), player.getXRot());
                player.lookAt(EntityAnchorArgument.Anchor.EYES, arena.center());
            }
        }

        refreshHud(player);
        return true;
    }

    public void autoAssignTeams(boolean announce) {
        for (PlayerProfile profile : participants.values()) {
            if (profile.team == null) {
                long red = teamCount(Team.RED);
                long blue = teamCount(Team.BLUE);
                if (red <= blue && red < teamSize()) {
                    profile.team = Team.RED;
                } else if (blue < teamSize()) {
                    profile.team = Team.BLUE;
                } else if (red < teamSize()) {
                    profile.team = Team.RED;
                }
            }
            if (profile.classId == null) {
                PlayerClass defaultClass = ClassRegistry.defaultClass();
                profile.classId = defaultClass.id();
                profile.setLoadout(defaultClass.defaultLoadout());
                profile.mana = defaultClass.maxResource();
                ServerPlayer player = online(profile);
                if (player != null) {
                    player.displayClientMessage(Component.translatable("game.arcane_clash.class_defaulted",
                            defaultClass.displayName()), false);
                }
            }
        }
        if (announce && server != null) {
            broadcast(Component.translatable("command.arcane_clash.auto_teams"));
        }
        refreshAllHud();
    }

    // ------------------------------------------------------------------
    // Match lifecycle
    // ------------------------------------------------------------------

    public StartResult start(MinecraftServer server) {
        this.server = server;
        if (phase != GamePhase.WAITING) {
            return StartResult.NOT_WAITING;
        }

        participants.entrySet().removeIf(entry -> server.getPlayerList().getPlayer(entry.getKey()) == null);
        if (participants.isEmpty()) {
            return StartResult.NO_PLAYERS;
        }

        Arena loadedArena = Arena.fromConfig().orElse(null);
        if (loadedArena == null || loadedArena.level(server) == null) {
            return StartResult.ARENA_MISSING;
        }
        arena = loadedArena;

        activeMatchMode = ConfigManager.get().matchMode == null
                ? MatchMode.TEAM_DEATHMATCH : ConfigManager.get().matchMode;
        captureTarget = Math.max(20, ConfigManager.get().captureScore);
        capturePoints.clear();
        if (activeMatchMode.isCapture()) {
            ServerLevel captureLevel = arena.level(server);
            List<BlockPos> altars = findCaptureAltars(captureLevel, arena);
            if (altars.isEmpty()) {
                arena = null;
                return StartResult.NO_CAPTURE_POINT;
            }
            // Single point uses the first altar. Multi-point is a shell for
            // now and also uses the first point until its rules are defined.
            capturePoints.add(new CapturePoint(altars.get(0)));
            resetCapturePoints(captureLevel);
        }

        autoAssignTeams(false);

        if (participants.values().stream().anyMatch(profile -> profile.team == null)) {
            return StartResult.TEAMS_FULL;
        }
        if (onlineParticipantCount(Team.RED) == 0 || onlineParticipantCount(Team.BLUE) == 0) {
            return StartResult.NEED_BOTH_TEAMS;
        }

        roundWins.clear();
        roundWins.put(Team.RED, 0);
        roundWins.put(Team.BLUE, 0);
        roundNumber = 1;
        lastRoundWinner = null;
        winner = null;

        regulationRounds = ConfigManager.get().totalRounds;
        targetWins = MatchRules.firstToWin(regulationRounds);
        inOvertime = false;
        overtimeStartRound = 0;
        unlockedBlack.clear();
        unlockedAncient.clear();
        lastUnlockRound = 0;

        for (PlayerProfile profile : participants.values()) {
            ServerPlayer player = online(profile);
            if (player != null) {
                prepareForMatch(player, profile);
            }
        }

        updateUnlocksForRound(roundNumber);
        broadcastSpellUnlocks();

        phase = GamePhase.COUNTDOWN;
        phaseTicks = ConfigManager.get().countdownSeconds * 20;
        broadcast(Component.translatable("game.arcane_clash.countdown",
                ConfigManager.get().countdownSeconds));
        if (activeMatchMode == MatchMode.CAPTURE_MULTI) {
            broadcast(Component.translatable("game.arcane_clash.capture_multi_shell")
                    .withStyle(ChatFormatting.YELLOW));
        }
        refreshAllHud();
        return StartResult.OK;
    }

    public boolean stop(MinecraftServer server) {
        if (phase == GamePhase.CLOSED) {
            return false;
        }
        reset(server);
        return true;
    }

    private void prepareForMatch(ServerPlayer player, PlayerProfile profile) {
        if (ConfigManager.get().clearInventory) {
            profile.savedInventory = copyInventory(player);
            player.getInventory().clearContent();
        }
        // A fresh match starts with all cooldowns cleared; between rounds the
        // map is intentionally left untouched so dying does not refund them.
        profile.cooldowns.clear();
        resetForRound(player, profile);
        giveWand(player, profile);
        // No default spells at match start: the player picks four in the
        // in-match spell-learning menu.
        profile.setLoadout(List.of());
    }

    private void resetForRound(ServerPlayer player, PlayerProfile profile) {
        profile.alive = true;
        // Cooldowns deliberately persist across rounds/deaths. Only a fresh
        // match or an actual class change clears them.
        profile.mana = profile.maxResource();
        profile.clearShield();
        profile.blackFlashCharges = 0;
        channels.remove(player.getUUID());

        player.setGameMode(GameType.ADVENTURE);
        player.removeAllEffects();
        player.clearFire();
        player.setAbsorptionAmount(0.0F);
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(20.0F);

        applyPassive(player, profile);

        if (arena != null && server != null) {
            ServerLevel level = arena.level(server);
            if (level != null) {
                Vec3 spawn = arena.spawn(profile.team);
                player.teleportTo(level, spawn.x, spawn.y, spawn.z,
                        player.getYRot(), player.getXRot());
                player.lookAt(EntityAnchorArgument.Anchor.EYES, arena.center());
            }
        }
    }

    private void applyPassive(ServerPlayer player, PlayerProfile profile) {
        PlayerClass playerClass = profile.playerClass();
        if (playerClass == null) {
            return;
        }
        Passive passive = playerClass.passive();
        if (passive != null) {
            passive.onRoundStart(player, profile);
        }
    }

    private void beginRun() {
        if (onlineParticipantCount(Team.RED) == 0 || onlineParticipantCount(Team.BLUE) == 0) {
            Team matchWinner = onlineParticipantCount(Team.RED) > 0 ? Team.RED
                    : onlineParticipantCount(Team.BLUE) > 0 ? Team.BLUE : null;
            endMatch(matchWinner);
            return;
        }

        phase = GamePhase.RUNNING;
        phaseTicks = 0;
        hudTicks = 0;
        boundaryTicks = 0;
        broadcast(Component.translatable("game.arcane_clash.round_fight",
                Integer.toString(roundNumber)).withStyle(ChatFormatting.GOLD));
        refreshAllHud();
    }

    private void endRound() {
        phase = GamePhase.ROUND_END;
        phaseTicks = ConfigManager.get().roundEndSeconds * 20;
        clearChannels();
        refreshAllHud();
    }

    private void startNextRound() {
        long redOnline = onlineParticipantCount(Team.RED);
        long blueOnline = onlineParticipantCount(Team.BLUE);
        if (redOnline == 0 || blueOnline == 0) {
            Team matchWinner = redOnline > 0 ? Team.RED : blueOnline > 0 ? Team.BLUE : null;
            endMatch(matchWinner);
            return;
        }

        roundNumber++;
        for (PlayerProfile profile : participants.values()) {
            ServerPlayer player = online(profile);
            if (player != null) {
                resetForRound(player, profile);
            }
        }

        if (arena != null) {
            ServerLevel captureLevel = arena.level(server);
            if (captureLevel != null) {
                resetCapturePoints(captureLevel);
            }
        }

        updateUnlocksForRound(roundNumber);
        broadcastSpellUnlocks();

        phase = GamePhase.COUNTDOWN;
        phaseTicks = ConfigManager.get().countdownSeconds * 20;
        broadcast(Component.translatable("game.arcane_clash.round_start",
                        Integer.toString(roundNumber),
                        Integer.toString(ConfigManager.get().countdownSeconds))
                .withStyle(ChatFormatting.YELLOW));
        refreshAllHud();
    }

    private void endMatch(Team winnerTeam) {
        winner = winnerTeam;
        phase = GamePhase.ENDING;
        phaseTicks = ConfigManager.get().postGameSeconds * 20;
        clearChannels();

        if (winnerTeam == null) {
            broadcast(Component.translatable("game.arcane_clash.match_draw",
                            Integer.toString(roundWins(Team.RED)),
                            Integer.toString(roundWins(Team.BLUE)))
                    .withStyle(ChatFormatting.YELLOW));
        } else {
            broadcast(Component.translatable("game.arcane_clash.match_won",
                            winnerTeam.displayName(),
                            Integer.toString(roundWins(Team.RED)),
                            Integer.toString(roundWins(Team.BLUE)))
                    .withStyle(ChatFormatting.GOLD));
        }
        refreshAllHud();
    }

    private void reset(MinecraftServer server) {
        this.server = server;
        for (PlayerProfile profile : participants.values()) {
            ServerPlayer player = online(profile);
            if (player != null) {
                restoreLobby(player, profile);
            }
        }
        unlockedBlack.clear();
        unlockedAncient.clear();
        broadcastSpellUnlocks();
        lastUnlockRound = 0;
        regulationRounds = 0;
        targetWins = 0;
        inOvertime = false;
        overtimeStartRound = 0;

        if (arena != null && server != null) {
            ServerLevel captureLevel = arena.level(server);
            if (captureLevel != null) {
                resetCapturePoints(captureLevel);
            }
        }
        capturePoints.clear();
        activeMatchMode = MatchMode.TEAM_DEATHMATCH;

        participants.clear();
        arena = null;
        winner = null;
        roundWins.clear();
        roundNumber = 0;
        lastRoundWinner = null;
        clearChannels();
        phase = GamePhase.CLOSED;
        phaseTicks = 0;
        broadcast(Component.translatable("game.arcane_clash.reset").withStyle(ChatFormatting.GRAY));
    }

    private void restoreLobby(ServerPlayer player, PlayerProfile profile) {
        profile.clearShield();
        if (profile.savedInventory != null) {
            restoreInventory(player, profile.savedInventory);
            profile.savedInventory = null;
        } else {
            removeWands(player);
        }

        player.removeAllEffects();
        player.clearFire();
        player.setAbsorptionAmount(0.0F);
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(20.0F);
        player.setGameMode(profile.lobbyGameType);
        player.displayClientMessage(Component.empty(), true);

        ServerLevel lobby = server == null ? null : server.getLevel(profile.lobbyDimension);
        if (lobby != null) {
            player.teleportTo(lobby, profile.lobbyX, profile.lobbyY, profile.lobbyZ,
                    profile.lobbyYaw, profile.lobbyPitch);
        }
    }

    // ------------------------------------------------------------------
    // Tick loop and HUD
    // ------------------------------------------------------------------

    private void tick(MinecraftServer server) {
        this.server = server;

        switch (phase) {
            case COUNTDOWN -> {
                if (preMatchCastingAllowed()) {
                    regenerateMana();
                    tickChannels();
                }
                if (--phaseTicks <= 0) {
                    beginRun();
                } else if (phaseTicks % 10 == 0) {
                    refreshAllHud();
                }
            }
            case RUNNING -> {
                regenerateMana();
                tickChannels();
                if (activeMatchMode.isCapture()) {
                    tickCapture(server);
                }
                if (++hudTicks >= 10) {
                    hudTicks = 0;
                    refreshAllHud();
                }
                if (++boundaryTicks >= 20) {
                    boundaryTicks = 0;
                    enforceArena();
                }
            }
            case ROUND_END -> {
                if (--phaseTicks <= 0) {
                    startNextRound();
                } else if (phaseTicks % 10 == 0) {
                    refreshAllHud();
                }
            }
            case ENDING -> {
                if (--phaseTicks <= 0) {
                    reset(server);
                } else if (phaseTicks % 10 == 0) {
                    refreshAllHud();
                }
            }
            case CLOSED, WAITING -> {
                if (preMatchCastingAllowed()) {
                    regenerateMana();
                    tickChannels();
                }
            }
            default -> {
            }
        }
    }

    private void regenerateMana() {
        regenerateMana(participants.values());
        if (preMatchCastingAllowed()) {
            regenerateMana(lobbyChoices.values());
        }
    }

    private void regenerateMana(Collection<PlayerProfile> profiles) {
        for (PlayerProfile profile : profiles) {
            if (!profile.alive) {
                continue;
            }
            double max = profile.maxResource();
            if (max <= 0.0) {
                continue;
            }
            if (profile.mana < max) {
                profile.mana = Math.min(max, profile.mana + profile.resourceRegenPerTick());
            }
        }
    }

    private void enforceArena() {
        if (arena == null || server == null) {
            return;
        }
        ServerLevel level = arena.level(server);
        if (level == null) {
            return;
        }

        for (PlayerProfile profile : participants.values()) {
            if (!profile.alive) {
                continue;
            }
            ServerPlayer player = online(profile);
            if (player == null) {
                continue;
            }
            if (!arena.contains(player.level(), player.position())) {
                Vec3 spawn = arena.spawn(profile.team == null ? Team.RED : profile.team);
                player.teleportTo(level, spawn.x, spawn.y, spawn.z,
                        player.getYRot(), player.getXRot());
                player.displayClientMessage(Component.translatable("game.arcane_clash.out_of_bounds")
                        .withStyle(ChatFormatting.RED), true);
            }
        }
    }

    public void refreshHud(ServerPlayer player) {
        if (player == null || phase == GamePhase.CLOSED) {
            return;
        }
        PlayerProfile profile = participants.get(player.getUUID());
        if (profile == null) {
            return;
        }
        player.displayClientMessage(buildHud(player, profile), true);
    }

    private void refreshAllHud() {
        if (server == null) {
            return;
        }
        for (PlayerProfile profile : participants.values()) {
            ServerPlayer player = online(profile);
            if (player != null) {
                player.displayClientMessage(buildHud(player, profile), true);
            }
        }
    }

    private Component buildHud(ServerPlayer player, PlayerProfile profile) {
        MutableComponent line = Component.empty();

        if (profile.team != null) {
            line.append(profile.team.displayName()).append(Component.literal(" "));
        }

        PlayerClass playerClass = profile.playerClass();
        if (playerClass != null) {
            line.append(playerClass.displayName());
        } else {
            line.append(Component.translatable("hud.arcane_clash.no_class")
                    .withStyle(ChatFormatting.GRAY));
        }

        if (profile.hasResource()) {
            line.append(Component.literal("  "));
            line.append(Component.translatable(profile.resourceKind().labelKey(),
                            Integer.toString((int) Math.round(profile.mana)),
                            Integer.toString((int) Math.round(profile.maxResource())))
                    .withStyle(ChatFormatting.GRAY));
        }

        long gameTime = player.serverLevel().getGameTime();
        if (profile.shield > 0 && gameTime <= profile.shieldExpireTick) {
            line.append(Component.literal("  "))
                    .append(Component.translatable("hud.arcane_clash.shield",
                                    Integer.toString((int) Math.ceil(profile.shield)))
                            .withStyle(ChatFormatting.AQUA));
        } else if (gameTime < profile.shieldBreakUntil) {
            line.append(Component.literal("  "))
                    .append(Component.translatable("hud.arcane_clash.shield_cooldown",
                                    String.format(Locale.ROOT, "%.1f",
                                            (profile.shieldBreakUntil - gameTime) / 20.0))
                            .withStyle(ChatFormatting.DARK_GRAY));
        }

        if (phase == GamePhase.WAITING) {
            line.append(Component.literal("  "))
                    .append(Component.translatable("hud.arcane_clash.waiting")
                            .withStyle(ChatFormatting.YELLOW));
        } else if (phase == GamePhase.COUNTDOWN) {
            line.append(Component.literal("  "))
                    .append(Component.translatable("hud.arcane_clash.round_countdown",
                                    Integer.toString(roundNumber),
                                    Integer.toString(Math.max(1, phaseTicks / 20)),
                                    Integer.toString(roundWins(Team.RED)),
                                    Integer.toString(roundWins(Team.BLUE)))
                            .withStyle(ChatFormatting.YELLOW));
        } else if (phase == GamePhase.ROUND_END) {
            line.append(Component.literal("  "))
                    .append(Component.translatable("hud.arcane_clash.round_over",
                                    Integer.toString(roundNumber),
                                    Integer.toString(roundWins(Team.RED)),
                                    Integer.toString(roundWins(Team.BLUE)))
                            .withStyle(ChatFormatting.YELLOW));
        } else if (phase == GamePhase.ENDING) {
            line.append(Component.literal("  "))
                    .append(Component.translatable("hud.arcane_clash.ending")
                            .withStyle(ChatFormatting.YELLOW));
        } else if (phase == GamePhase.RUNNING && playerClass != null) {
            line.append(Component.literal("  "))
                    .append(Component.translatable("hud.arcane_clash.round_score",
                                    Integer.toString(roundNumber),
                                    Integer.toString(roundWins(Team.RED)),
                                    Integer.toString(roundWins(Team.BLUE)))
                            .withStyle(ChatFormatting.GRAY));

            SpellChannel channel = channels.get(player.getUUID());
            if (channel != null) {
                Spell channelSpell = SpellRegistry.get(channel.spellId());
                long remaining = channel.endTick() - player.serverLevel().getGameTime();
                line.append(Component.literal("  "))
                        .append(Component.translatable("hud.arcane_clash.channeling",
                                        channelSpell == null ? Component.literal("?") : channelSpell.displayName(),
                                        String.format(Locale.ROOT, "%.1f", Math.max(0, remaining) / 20.0))
                                .withStyle(ChatFormatting.GOLD));
            } else {
                appendSpellStatus(line, player, profile, playerClass);
            }
        }

        return line;
    }

    private void appendSpellStatus(MutableComponent line, ServerPlayer player,
                                   PlayerProfile profile, PlayerClass playerClass) {
        long now = player.serverLevel().getGameTime();
        for (int slot = 0; slot < 4; slot++) {
            ResourceLocation spellId = slot < profile.loadout.size() ? profile.loadout.get(slot) : null;
            appendSpellStatusLine(line, profile, spellId, HUD_KEYS[slot], now, false);
        }
        Spell ultimate = playerClass.ultimate();
        appendSpellStatusLine(line, profile, ultimate == null ? null : ultimate.id(),
                HUD_KEYS[4], now, true);
    }

    private void appendSpellStatusLine(MutableComponent line, PlayerProfile profile,
                                       ResourceLocation spellId, String key,
                                       long now, boolean ultimate) {
        line.append(Component.literal("  "));
        if (spellId == null) {
            line.append(Component.translatable("hud.arcane_clash.empty_slot", key)
                    .withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        Spell spell = SpellRegistry.get(spellId);
        if (spell == null) {
            line.append(Component.translatable("hud.arcane_clash.empty_slot", key)
                    .withStyle(ChatFormatting.DARK_GRAY));
            return;
        }

        long remaining = profile.cooldowns.getOrDefault(spell.id(), 0L) - now;
        if (remaining > 0) {
            line.append(Component.translatable("hud.arcane_clash.spell_cooldown",
                            key, spell.displayName(),
                            String.format(Locale.ROOT, "%.1f", remaining / 20.0))
                    .withStyle(ChatFormatting.DARK_GRAY));
        } else {
            line.append(Component.translatable(ultimate
                            ? "hud.arcane_clash.ultimate_ready"
                            : "hud.arcane_clash.spell_ready",
                            key, spell.displayName())
                    .withStyle(ultimate ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        }
    }

    // ------------------------------------------------------------------
    // Spell casting
    // ------------------------------------------------------------------

    public boolean setLoadout(ServerPlayer player, List<ResourceLocation> spells) {
        PlayerProfile profile = participants.get(player.getUUID());
        boolean lobby = profile == null;
        if (lobby) {
            if (!canOpenMenu(player)) {
                player.displayClientMessage(Component.translatable("game.arcane_clash.loadout_locked")
                        .withStyle(ChatFormatting.RED), false);
                return false;
            }
            profile = lobbyProfile(player);
        } else if (phase != GamePhase.WAITING
                && phase != GamePhase.COUNTDOWN
                && phase != GamePhase.RUNNING
                && phase != GamePhase.ROUND_END) {
            player.displayClientMessage(Component.translatable("game.arcane_clash.loadout_locked")
                    .withStyle(ChatFormatting.RED), false);
            return false;
        }
        PlayerClass playerClass = profile.playerClass();
        if (playerClass == null) {
            return false;
        }
        List<ResourceLocation> learnable = SpellAccess.learnable(playerClass,
                unlockedBlack, unlockedAncient);
        if (learnable.isEmpty()) {
            player.displayClientMessage(Component.translatable("game.arcane_clash.no_spell_pool")
                    .withStyle(ChatFormatting.RED), false);
            return false;
        }

        List<ResourceLocation> cleaned = new ArrayList<>();
        for (ResourceLocation spellId : spells) {
            Spell spell = SpellRegistry.get(spellId);
            if (spellId != null && learnable.contains(spellId) && spell != null
                    && spell.canUseClass(playerClass)
                    && !cleaned.contains(spellId) && cleaned.size() < 4) {
                cleaned.add(spellId);
            }
        }
        if (cleaned.isEmpty() && !spells.isEmpty()) {
            player.displayClientMessage(Component.translatable("game.arcane_clash.invalid_loadout")
                    .withStyle(ChatFormatting.RED), false);
            return false;
        }

        profile.setLoadout(cleaned);
        // Cooldowns survive loadout edits: swapping spells back in must not
        // refund their remaining cooldown. An ultimate channel in progress is
        // intentionally left running; editing the four regular slots must not
        // cancel it (which would dodge its cooldown).
        player.displayClientMessage(Component.translatable("game.arcane_clash.loadout_saved")
                .withStyle(ChatFormatting.GREEN), false);
        refreshHud(player);
        return true;
    }

    public void castSpell(ServerPlayer player, int slot) {
        boolean preMatch = preMatchCastingAllowed();
        PlayerProfile profile = participants.get(player.getUUID());
        if (profile == null && preMatch) {
            // Players who have only picked a class in the lobby can still
            // test their spells when the admin enables pre-match casting.
            profile = lobbyProfile(player);
        }
        if (profile == null || !profile.alive) {
            return;
        }
        if (phase != GamePhase.RUNNING && !preMatch) {
            player.displayClientMessage(Component.translatable("game.arcane_clash.not_running")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }

        PlayerClass playerClass = profile.playerClass();
        if (playerClass == null) {
            return;
        }
        if (isWandUser(playerClass) && !holdingWand(player)) {
            player.displayClientMessage(Component.translatable(
                            "game.arcane_clash.wand_required")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        Faction faction = playerClass.faction();
        if (!faction.hasSpellPool()) {
            player.displayClientMessage(Component.translatable("game.arcane_clash.no_spell_pool")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        if (channels.containsKey(player.getUUID())) {
            player.displayClientMessage(Component.translatable("game.arcane_clash.already_channeling")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }

        Spell spell;
        if (slot == 4) {
            spell = playerClass.ultimate();
            if (spell == null) {
                return;
            }
        } else {
            if (slot < 0 || slot >= profile.loadout.size()) {
                return;
            }
            spell = SpellRegistry.get(profile.loadout.get(slot));
            if (spell == null) {
                return;
            }
            if (!preMatch && !SpellAccess.isLearnable(playerClass,
                    unlockedBlack, unlockedAncient, spell.id())) {
                player.displayClientMessage(Component.translatable("game.arcane_clash.invalid_loadout")
                        .withStyle(ChatFormatting.RED), true);
                return;
            }
        }

        if (!spell.canUse(profile)) {
            player.displayClientMessage(Component.translatable("game.arcane_clash.no_permission")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        if (spell.requiresPermission() && !player.hasPermissions(2)) {
            player.displayClientMessage(Component.translatable("game.arcane_clash.no_permission")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }

        long now = player.serverLevel().getGameTime();
        long cooldownEnd = profile.cooldowns.getOrDefault(spell.id(), 0L);
        if (now < cooldownEnd) {
            player.displayClientMessage(Component.translatable("hud.arcane_clash.on_cooldown")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        if (profile.mana < spell.manaCost()) {
            player.displayClientMessage(Component.translatable("hud.arcane_clash.no_mana")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }

        profile.mana -= spell.manaCost();
        SpellEffects.castBurst(player, profile, spell.isUltimate());
        if (spell.channelTicks() > 0) {
            startChannel(player, profile, spell, slot);
            return;
        }
        profile.cooldowns.put(spell.id(), now + spell.cooldownTicks());
        spell.cast(player, profile);
        refreshHud(player);
    }

    private void startChannel(ServerPlayer player, PlayerProfile profile, Spell spell, int slot) {
        long now = player.serverLevel().getGameTime();
        LivingEntity target = SpellTargeting.raycastEntity(player, 30.0);
        channels.put(player.getUUID(), new SpellChannel(spell.id(), slot, now,
                now + spell.channelTicks(), target));

        if (spell.cooldownStartsOnChannel()) {
            profile.cooldowns.put(spell.id(), now + spell.cooldownTicks());
        }
        if (spell.immobilizesCaster()) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                    spell.channelTicks() + 10, 6, false, false, true));
        }

        broadcast(Component.translatable("game.arcane_clash.ultimate_started",
                        player.getName(), spell.displayName())
                .withStyle(ChatFormatting.GOLD));
        refreshAllHud();
    }

    private void tickChannels() {
        if (channels.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, SpellChannel>> iterator = channels.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, SpellChannel> entry = iterator.next();
            ServerPlayer player = server == null ? null
                    : server.getPlayerList().getPlayer(entry.getKey());
            PlayerProfile profile = participants.get(entry.getKey());
            boolean allowed = phase == GamePhase.RUNNING || preMatchCastingAllowed();
            if (profile == null && preMatchCastingAllowed()) {
                profile = lobbyChoices.get(entry.getKey());
            }
            if (player == null || profile == null || !profile.alive || !allowed) {
                iterator.remove();
                continue;
            }

            SpellChannel channel = entry.getValue();
            Spell spell = SpellRegistry.get(channel.spellId());
            long now = player.serverLevel().getGameTime();
            LivingEntity target = validTarget(player, channel.target());

            if (now >= channel.endTick()) {
                iterator.remove();
                if (spell != null) {
                    spell.onChannelEnd(player, profile, target);
                    spell.cast(player, profile);
                    SpellEffects.castBurst(player, profile, spell.isUltimate());
                    // Always refresh the cooldown when the channel completes.
                    // (Avada already started its cooldown at channel start.)
                    if (!spell.cooldownStartsOnChannel()) {
                        profile.cooldowns.put(spell.id(), now + spell.cooldownTicks());
                    }
                    if (spell.immobilizesCaster()) {
                        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                    }
                }
                refreshHud(player);
                continue;
            }

            if (spell != null) {
                int elapsed = (int) (now - channel.startTick());
                int total = (int) (channel.endTick() - channel.startTick());
                if (!spell.onChannelTick(player, profile, target, elapsed, total)) {
                    iterator.remove();
                    // A channel that aborts (target died / left range / the
                    // opening raycast missed) still consumes its cooldown.
                    // Otherwise players could fire channeled spells at thin
                    // air to keep the cooldown reset.
                    if (!spell.cooldownStartsOnChannel()) {
                        profile.cooldowns.put(spell.id(), now + spell.cooldownTicks());
                    }
                    if (spell.immobilizesCaster()) {
                        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                    }
                    refreshHud(player);
                    continue;
                }
            }

            if (now % 3 == 0) {
                int elapsed = (int) (now - channel.startTick());
                int total = (int) Math.max(1, channel.endTick() - channel.startTick());
                SpellEffects.channelPulse(player, profile, elapsed, total);
            }
        }
    }

    private static LivingEntity validTarget(ServerPlayer caster, LivingEntity target) {
        if (target == null || !target.isAlive() || target.level() != caster.level()) {
            return null;
        }
        if (target.position().distanceToSqr(caster.position()) > 40.0 * 40.0) {
            return null;
        }
        return target;
    }

    public int channelRemainingTicks(ServerPlayer player) {
        SpellChannel channel = player == null ? null : channels.get(player.getUUID());
        if (channel == null) {
            return 0;
        }
        long now = player.serverLevel().getGameTime();
        return (int) Math.max(0, Math.min(channel.endTick() - now,
                channel.endTick() - channel.startTick()));
    }

    public int channelTotalTicks(ServerPlayer player) {
        SpellChannel channel = player == null ? null : channels.get(player.getUUID());
        if (channel == null) {
            return 0;
        }
        return (int) Math.max(1, channel.endTick() - channel.startTick());
    }

    /** Direct killing-curse death: participants are eliminated, outsiders die normally. */
    public void killByDeathCurse(ServerPlayer player) {
        PlayerProfile profile = participants.get(player.getUUID());
        if (phase != GamePhase.RUNNING && profile != null) {
            // Never eliminate a match participant outside a live round (for
            // example when testing ultimates before the match starts).
            return;
        }
        if (profile != null && profile.alive) {
            eliminate(player);
        } else {
            player.hurt(player.level().damageSources().magic(), 1000.0F);
        }
    }

    /**
     * Clears every channel while restoring caster-side state (the Reparo
     * immobilise effect). Used when a round/match ends; a plain map clear
     * would leave the caster rooted during the result screen.
     */
    private void clearChannels() {
        if (server != null) {
            for (Map.Entry<UUID, SpellChannel> entry : channels.entrySet()) {
                ServerPlayer caster = server.getPlayerList().getPlayer(entry.getKey());
                Spell spell = SpellRegistry.get(entry.getValue().spellId());
                if (caster != null && spell != null && spell.immobilizesCaster()) {
                    caster.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                }
            }
        }
        channels.clear();
    }

    public void interruptChannel(ServerPlayer player, Component reason) {
        SpellChannel channel = channels.remove(player.getUUID());
        if (channel == null) {
            return;
        }
        PlayerProfile profile = participants.get(player.getUUID());
        if (profile == null && preMatchCastingAllowed()) {
            profile = lobbyChoices.get(player.getUUID());
        }
        Spell spell = SpellRegistry.get(channel.spellId());
        if (profile != null && spell != null) {
            if (!spell.cooldownStartsOnChannel()) {
                profile.mana = Math.min(profile.maxResource(), profile.mana + spell.manaCost());
            }
            if (spell.immobilizesCaster()) {
                player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            }
        }
        broadcast(Component.translatable("game.arcane_clash.ultimate_interrupted",
                player.getName(), reason).withStyle(ChatFormatting.RED));
        refreshHud(player);
    }

    // ------------------------------------------------------------------
    // Death / damage rules
    // ------------------------------------------------------------------

    /**
     * Yuji's charged normal attacks: the server has already applied the
     * normal melee damage, so add the remaining Black Flash multiplier and
     * play the distortion effect.
     */
    private void afterDamage(LivingEntity victim, DamageSource source,
                             float baseDamage, float damageTaken, boolean blocked) {
        if (!(source.getEntity() instanceof ServerPlayer attacker)) {
            return;
        }
        if (!source.is(DamageTypes.PLAYER_ATTACK)) {
            return;
        }
        PlayerProfile profile = participants.get(attacker.getUUID());
        if (profile == null && preMatchCastingAllowed()) {
            profile = lobbyChoices.get(attacker.getUUID());
        }
        if (profile == null || profile.blackFlashCharges <= 0) {
            return;
        }
        if (damageTaken <= 0.0F) {
            return;
        }
        PlayerClass playerClass = profile.playerClass();
        if (playerClass == null
                || !"yuji_itadori".equals(playerClass.id().getPath())) {
            return;
        }
        profile.blackFlashCharges--;
        BlackFlash.apply(attacker, victim, damageTaken);
    }

    private boolean allowDamage(LivingEntity victim, DamageSource source, float amount) {
        if (victim instanceof PlayerDummyEntity) {
            return true;
        }
        ServerPlayer attacker = source.getEntity() instanceof ServerPlayer player ? player : null;
        boolean victimInMatch = victim instanceof ServerPlayer player && participants.containsKey(player.getUUID());
        boolean attackerInMatch = attacker != null && participants.containsKey(attacker.getUUID());

        if (!victimInMatch && !attackerInMatch) {
            return true;
        }
        if (phase != GamePhase.RUNNING) {
            return false;
        }
        if (!victimInMatch) {
            return false;
        }
        if (attacker != null && !attackerInMatch) {
            return false;
        }

        PlayerProfile victimProfile = participants.get(victim.getUUID());
        if (victimProfile == null || !victimProfile.alive) {
            return false;
        }

        boolean allowed;
        if (attackerInMatch) {
            PlayerProfile attackerProfile = participants.get(attacker.getUUID());
            if (attackerProfile == null || !attackerProfile.alive) {
                return false;
            }
            allowed = victimProfile.team == null
                    || attackerProfile.team != victimProfile.team;
        } else {
            allowed = true;
        }
        if (!allowed) {
            return false;
        }

        long now = victim.level().getGameTime();
        if (victimProfile.shield > 0 && isShieldBlockable(source)) {
            ServerPlayer shieldVictim = (ServerPlayer) victim;
            if (now > victimProfile.shieldExpireTick) {
                victimProfile.shield = 0;
            } else {
                double remaining = victimProfile.shield - amount;
                if (remaining > 0) {
                    victimProfile.shield = remaining;
                    shieldVictim.displayClientMessage(Component.translatable(
                                    "hud.arcane_clash.shield_hit",
                                    Integer.toString((int) Math.ceil(remaining)))
                            .withStyle(ChatFormatting.AQUA), true);
                    return false;
                }
                victimProfile.shield = 0;
                victimProfile.shieldBreakUntil = now + 600;
                shieldVictim.displayClientMessage(Component.translatable(
                                "hud.arcane_clash.shield_broken")
                        .withStyle(ChatFormatting.RED), true);
            }
        }

        if (victim instanceof ServerPlayer serverVictim) {
            interruptChannelOnDamage(serverVictim);
        }
        spawnMagicHitFlash(victim, source);
        return true;
    }

    /** Small spark burst wherever an accepted magic/explosion hit lands. */
    private static void spawnMagicHitFlash(LivingEntity victim, DamageSource source) {
        if (!isShieldBlockable(source) || !(victim.level() instanceof ServerLevel level)) {
            return;
        }
        double x = victim.getX();
        double y = victim.getY() + victim.getBbHeight() * 0.6;
        double z = victim.getZ();
        level.sendParticles(ParticleTypes.CRIT, x, y, z,
                10, 0.25, 0.3, 0.25, 0.15);
        level.sendParticles(ParticleTypes.END_ROD, x, y, z,
                6, 0.2, 0.25, 0.2, 0.04);
        level.sendParticles(ParticleTypes.ENCHANT, x, y, z,
                6, 0.3, 0.35, 0.3, 0.1);
    }

    private static boolean isShieldBlockable(DamageSource source) {
        return source.is(DamageTypes.MAGIC)
                || source.is(DamageTypes.INDIRECT_MAGIC)
                || source.is(DamageTypeTags.IS_EXPLOSION);
    }

    private void interruptChannelOnDamage(ServerPlayer victim) {
        if (channels.containsKey(victim.getUUID())) {
            interruptChannel(victim,
                    Component.translatable("game.arcane_clash.ultimate_interrupted_damage"));
        }
    }

    private boolean allowDeath(LivingEntity entity, DamageSource source, float amount) {
        if (!(entity instanceof ServerPlayer player)) {
            return true;
        }
        PlayerProfile profile = participants.get(player.getUUID());
        if (profile == null) {
            return true;
        }
        if (phase == GamePhase.RUNNING && profile.alive) {
            eliminate(player);
            return false;
        }
        if (phase == GamePhase.ROUND_END) {
            // A simultaneous second death in the same tick: keep the player alive
            // until the next round reset instead of letting vanilla kill them.
            player.setHealth(player.getMaxHealth());
            player.setAbsorptionAmount(0.0F);
            player.clearFire();
            return false;
        }
        return true;
    }

    private void eliminate(ServerPlayer player) {
        PlayerProfile profile = participants.get(player.getUUID());
        if (profile == null || !profile.alive) {
            return;
        }

        profile.alive = false;
        profile.clearShield();
        channels.remove(player.getUUID());
        player.setHealth(player.getMaxHealth());
        player.setAbsorptionAmount(0.0F);
        player.removeAllEffects();
        player.clearFire();
        player.setGameMode(GameType.SPECTATOR);

        if (arena != null && server != null) {
            ServerLevel level = arena.level(server);
            if (level != null) {
                Vec3 spawn = arena.spectatorSpawn();
                player.teleportTo(level, spawn.x, spawn.y, spawn.z,
                        player.getYRot(), player.getXRot());
            }
        }

        broadcast(Component.translatable("game.arcane_clash.eliminated", player.getName())
                .withStyle(ChatFormatting.RED));
        checkWin();
        refreshAllHud();
    }

    private void checkWin() {
        if (phase != GamePhase.RUNNING) {
            return;
        }
        long red = aliveCount(Team.RED);
        long blue = aliveCount(Team.BLUE);
        if (red > 0 && blue > 0) {
            return;
        }
        completeRound(red > 0 ? Team.RED : blue > 0 ? Team.BLUE : null, false);
    }

    /**
     * Awards the current round to {@code roundWinner} (null = draw), updates
     * the series score and advances the match/round state. Capture point
     * completion calls this even while players are still alive.
     */
    private void completeRound(Team roundWinner, boolean byCapture) {
        if (phase != GamePhase.RUNNING) {
            return;
        }
        lastRoundWinner = roundWinner;
        if (roundWinner != null) {
            roundWins.merge(roundWinner, 1, Integer::sum);
        }

        int redWins = roundWins(Team.RED);
        int blueWins = roundWins(Team.BLUE);
        if (byCapture && roundWinner != null) {
            broadcast(Component.translatable("game.arcane_clash.point_captured",
                            roundWinner.displayName())
                    .withStyle(ChatFormatting.GOLD));
        }
        if (roundWinner == null) {
            broadcast(Component.translatable("game.arcane_clash.round_draw",
                            Integer.toString(roundNumber),
                            Integer.toString(redWins),
                            Integer.toString(blueWins))
                    .withStyle(ChatFormatting.YELLOW));
        } else {
            broadcast(Component.translatable("game.arcane_clash.round_end",
                            roundWinner.displayName(),
                            Integer.toString(roundNumber),
                            Integer.toString(redWins),
                            Integer.toString(blueWins))
                    .withStyle(ChatFormatting.YELLOW));
        }

        if (!inOvertime) {
            Team leader = leaderOf(redWins, blueWins);
            if (leader != null && Math.max(redWins, blueWins) >= targetWins) {
                endMatch(leader);
                return;
            }
            if (roundNumber >= regulationRounds) {
                if (redWins == blueWins) {
                    if (ConfigManager.get().overtime) {
                        beginOvertime(redWins);
                    } else {
                        endMatch(null);
                        return;
                    }
                } else {
                    endMatch(leader);
                    return;
                }
            }
        } else {
            Team leader = leaderOf(redWins, blueWins);
            if (leader != null && Math.max(redWins, blueWins) >= targetWins) {
                endMatch(leader);
                return;
            }
            if (roundNumber - overtimeStartRound + 1 >= MatchRules.OVERTIME_ROUNDS) {
                if (leader != null) {
                    // Draws inside overtime can leave the leader short of the
                    // target after the block; award the block to the leader.
                    endMatch(leader);
                    return;
                }
                // The six-round overtime block ended tied: start another one.
                targetWins = redWins + MatchRules.OVERTIME_WINS;
                overtimeStartRound = roundNumber + 1;
                broadcast(Component.translatable("game.arcane_clash.overtime_next",
                                Integer.toString(redWins),
                                Integer.toString(blueWins))
                        .withStyle(ChatFormatting.YELLOW));
            }
        }

        long redOnline = onlineParticipantCount(Team.RED);
        long blueOnline = onlineParticipantCount(Team.BLUE);
        if (redOnline == 0 || blueOnline == 0) {
            Team matchWinner = redOnline > 0 ? Team.RED : blueOnline > 0 ? Team.BLUE : null;
            endMatch(matchWinner);
            return;
        }

        endRound();
    }

    private void beginOvertime(int tiedWins) {
        inOvertime = true;
        targetWins = tiedWins + MatchRules.OVERTIME_WINS;
        overtimeStartRound = roundNumber + 1;
        broadcast(Component.translatable("game.arcane_clash.overtime_started",
                        Integer.toString(tiedWins),
                        Integer.toString(tiedWins),
                        Integer.toString(targetWins))
                .withStyle(ChatFormatting.GOLD));
    }

    private static Team leaderOf(int redWins, int blueWins) {
        if (redWins > blueWins) {
            return Team.RED;
        }
        return blueWins > redWins ? Team.BLUE : null;
    }

    // ------------------------------------------------------------------
    // Spell unlock schedule
    // ------------------------------------------------------------------

    private void updateUnlocksForRound(int round) {
        if (round <= lastUnlockRound) {
            return;
        }
        lastUnlockRound = round;
        ArcaneClashConfig config = ConfigManager.get();
        applyUnlocks(unlockedBlack, SpellAccess.blackPool(), round,
                config.blackUnlockRound, config.blackRandom, config.blackUnlockInterval,
                "game.arcane_clash.black_magic_name");
        applyUnlocks(unlockedAncient, SpellAccess.ancientPool(), round,
                config.ancientUnlockRound, config.ancientRandom, config.ancientUnlockInterval,
                "game.arcane_clash.ancient_magic_name");
    }

    private void applyUnlocks(Set<ResourceLocation> unlocked, List<ResourceLocation> pool,
                              int round, int unlockRound, boolean randomMode, int interval,
                              String schoolKey) {
        if (unlockRound <= 0 || round < unlockRound || pool.isEmpty()) {
            return;
        }
        if (!randomMode) {
            boolean changed = false;
            for (ResourceLocation spellId : pool) {
                changed |= unlocked.add(spellId);
            }
            if (changed) {
                broadcast(Component.translatable("game.arcane_clash.magic_unlocked",
                                Component.translatable(schoolKey))
                        .withStyle(ChatFormatting.GOLD));
            }
            return;
        }

        int step = Math.max(1, interval);
        if ((round - unlockRound) % step != 0) {
            return;
        }
        List<ResourceLocation> remaining = new ArrayList<>();
        for (ResourceLocation spellId : pool) {
            if (!unlocked.contains(spellId)) {
                remaining.add(spellId);
            }
        }
        if (remaining.isEmpty()) {
            return;
        }
        ResourceLocation picked = remaining.get(random.nextInt(remaining.size()));
        unlocked.add(picked);
        Spell spell = SpellRegistry.get(picked);
        broadcast(Component.translatable("game.arcane_clash.spell_unlocked",
                        Component.translatable(schoolKey),
                        spell == null ? Component.literal(picked.toString()) : spell.displayName())
                .withStyle(ChatFormatting.GOLD));
    }

    // ------------------------------------------------------------------
    // Capture points
    // ------------------------------------------------------------------

    private static List<BlockPos> findCaptureAltars(ServerLevel level, Arena arena) {
        BlockPos min = BlockPos.containing(arena.min());
        BlockPos max = BlockPos.containing(arena.max());
        long volume = (long) (max.getX() - min.getX() + 1)
                * (max.getY() - min.getY() + 1)
                * (max.getZ() - min.getZ() + 1);
        if (volume > MAX_CAPTURE_SCAN_BLOCKS) {
            ArcaneClash.LOGGER.warn(
                    "Arena volume {} exceeds the capture-point scan limit ({}); "
                            + "shrink the arena or use a smaller capture arena.",
                    volume, MAX_CAPTURE_SCAN_BLOCKS);
            return List.of();
        }
        return BlockPos.betweenClosedStream(min, max)
                .filter(pos -> level.getBlockState(pos).is(ModBlocks.STRONGHOLD_ALTAR))
                .map(BlockPos::immutable)
                .toList();
    }

    private void resetCapturePoints(ServerLevel level) {
        for (CapturePoint point : capturePoints) {
            point.owner = null;
            point.progress = 0;
            if (level.getBlockEntity(point.pos) instanceof StrongholdAltarBlockEntity altar) {
                altar.setAnimationPhase(0);
            }
        }
    }

    private void tickCapture(MinecraftServer server) {
        if (!activeMatchMode.isCapture() || capturePoints.isEmpty()
                || arena == null || server == null) {
            return;
        }
        ServerLevel level = arena.level(server);
        if (level == null) {
            return;
        }
        boolean draw = level.getGameTime() % 5 == 0;

        for (CapturePoint point : capturePoints) {
            if (!(level.getBlockEntity(point.pos) instanceof StrongholdAltarBlockEntity altar)) {
                continue;
            }
            int radius = altar.getRadius();
            boolean circular = altar.isCircular();
            int[] counts = countCapturePlayers(level, point.pos, radius, circular);
            int red = counts[0];
            int blue = counts[1];
            Team dominant = red > blue ? Team.RED : blue > red ? Team.BLUE : null;

            if (dominant != null) {
                if (point.owner == null) {
                    point.owner = dominant;
                }
                if (point.owner == dominant) {
                    point.progress = Math.min(captureTarget, point.progress + 1);
                } else {
                    point.progress = Math.max(0, point.progress - 1);
                    if (point.progress == 0) {
                        point.owner = dominant;
                    }
                }
            }

            if (dominant != null && point.progress >= captureTarget) {
                altar.setAnimationPhase(3);
                if (draw) {
                    drawCaptureRange(level, point.pos, altar, red, blue, dominant);
                }
                completeRound(dominant, true);
                return;
            }

            boolean any = red + blue > 0;
            int phase = 0;
            if (any) {
                int percent = captureTarget <= 0
                        ? 100 : point.progress * 100 / captureTarget;
                phase = percent <= 80 ? 1 : 2;
            }
            altar.setAnimationPhase(phase);
            if (draw) {
                drawCaptureRange(level, point.pos, altar, red, blue, dominant);
            }
        }
    }

    private int[] countCapturePlayers(ServerLevel level, BlockPos pos,
                                      int radius, boolean circular) {
        int red = 0;
        int blue = 0;
        double centerX = pos.getX() + 0.5;
        double centerY = pos.getY() + 0.5;
        double centerZ = pos.getZ() + 0.5;
        double radiusSq = (double) radius * radius;
        double verticalLimit = Math.max(4.0, radius + 2.0);

        for (PlayerProfile profile : participants.values()) {
            if (!profile.alive || profile.team == null) {
                continue;
            }
            ServerPlayer player = online(profile);
            if (player == null || player.level() != level) {
                continue;
            }
            if (Math.abs(player.getY() - centerY) > verticalLimit) {
                continue;
            }
            double dx = player.getX() - centerX;
            double dz = player.getZ() - centerZ;
            boolean inside = circular
                    ? dx * dx + dz * dz <= radiusSq
                    : Math.abs(dx) <= radius && Math.abs(dz) <= radius;
            if (!inside) {
                continue;
            }
            if (profile.team == Team.RED) {
                red++;
            } else {
                blue++;
            }
        }
        return new int[]{red, blue};
    }

    private static void drawCaptureRange(ServerLevel level, BlockPos pos,
                                         StrongholdAltarBlockEntity altar,
                                         int red, int blue, Team dominant) {
        int radius = altar.getRadius();
        boolean circular = altar.isCircular();
        double centerX = pos.getX() + 0.5;
        double centerZ = pos.getZ() + 0.5;
        double y = pos.getY() + 0.2;

        DustParticleOptions redDust = new DustParticleOptions(
                new Vector3f(0.9F, 0.08F, 0.08F), 1.1F);
        DustParticleOptions blueDust = new DustParticleOptions(
                new Vector3f(0.12F, 0.35F, 1.0F), 1.1F);
        DustParticleOptions neutralDust = new DustParticleOptions(
                new Vector3f(0.85F, 0.7F, 0.35F), 1.1F);
        int index = 0;

        if (circular) {
            int points = Math.min(96, Math.max(32, radius * 4));
            for (int i = 0; i < points; i++) {
                double angle = Math.PI * 2.0 * i / points;
                DustParticleOptions dust = chooseDust(red, blue, dominant, index++,
                        redDust, blueDust, neutralDust);
                level.sendParticles(dust,
                        centerX + Math.cos(angle) * radius, y,
                        centerZ + Math.sin(angle) * radius,
                        1, 0, 0, 0, 0);
            }
            for (int i = 0; i < 4; i++) {
                double angle = Math.PI * 0.5 * i;
                double x = centerX + Math.cos(angle) * radius;
                double z = centerZ + Math.sin(angle) * radius;
                DustParticleOptions dust = chooseDust(red, blue, dominant, index++,
                        redDust, blueDust, neutralDust);
                for (int h = 0; h < 4; h++) {
                    level.sendParticles(dust, x, y + h * 0.6, z, 1, 0, 0, 0, 0);
                }
            }
        } else {
            int step = Math.max(1, radius / 24);
            for (int i = -radius; i <= radius; i += step) {
                DustParticleOptions dust = chooseDust(red, blue, dominant, index++,
                        redDust, blueDust, neutralDust);
                level.sendParticles(dust, centerX + i, y, centerZ - radius, 1, 0, 0, 0, 0);
                level.sendParticles(dust, centerX + i, y, centerZ + radius, 1, 0, 0, 0, 0);
                level.sendParticles(dust, centerX - radius, y, centerZ + i, 1, 0, 0, 0, 0);
                level.sendParticles(dust, centerX + radius, y, centerZ + i, 1, 0, 0, 0, 0);
            }
            double[][] corners = {
                    {-radius, -radius}, {radius, -radius},
                    {-radius, radius}, {radius, radius}
            };
            for (double[] corner : corners) {
                DustParticleOptions dust = chooseDust(red, blue, dominant, index++,
                        redDust, blueDust, neutralDust);
                for (int h = 0; h < 4; h++) {
                    level.sendParticles(dust, centerX + corner[0], y + h * 0.6,
                            centerZ + corner[1], 1, 0, 0, 0, 0);
                }
            }
        }
    }

    private static DustParticleOptions chooseDust(int red, int blue, Team dominant, int index,
                                                  DustParticleOptions redDust,
                                                  DustParticleOptions blueDust,
                                                  DustParticleOptions neutralDust) {
        if (red > 0 && blue > 0) {
            if (red == blue) {
                return (index & 1) == 0 ? redDust : blueDust;
            }
            return dominant == Team.RED ? redDust : blueDust;
        }
        if (red > 0) {
            return redDust;
        }
        if (blue > 0) {
            return blueDust;
        }
        return neutralDust;
    }

    private void broadcastSpellUnlocks() {
        if (server == null) {
            return;
        }
        for (PlayerProfile profile : participants.values()) {
            ServerPlayer player = online(profile);
            if (player != null) {
                sendSpellUnlocks(player);
            }
        }
    }

    public void sendSpellUnlocks(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ServerPlayNetworking.send(player, new SpellUnlockPayload(
                joinIds(unlockedBlack), joinIds(unlockedAncient)));
    }

    private static String joinIds(Collection<ResourceLocation> ids) {
        StringBuilder builder = new StringBuilder();
        for (ResourceLocation id : ids) {
            if (builder.length() > 0) {
                builder.append(',');
            }
            builder.append(id);
        }
        return builder.toString();
    }

    private void onDisconnect(ServerPlayer player) {
        PlayerProfile profile = participants.remove(player.getUUID());
        channels.remove(player.getUUID());
        lobbyChoices.remove(player.getUUID());
        if (profile == null) {
            return;
        }
        broadcast(Component.translatable("game.arcane_clash.left", player.getName()));
        if (phase == GamePhase.RUNNING && profile.alive) {
            broadcast(Component.translatable("game.arcane_clash.eliminated", player.getName())
                    .withStyle(ChatFormatting.RED));
            checkWin();
        }
        refreshAllHud();
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private ServerPlayer online(PlayerProfile profile) {
        return server == null ? null : server.getPlayerList().getPlayer(profile.uuid);
    }

    public long teamCount(Team team) {
        return participants.values().stream().filter(profile -> profile.team == team).count();
    }

    private long teamCountIncludingLobby(Team team) {
        return participants.values().stream().filter(profile -> profile.team == team).count()
                + lobbyChoices.values().stream().filter(profile -> profile.team == team).count();
    }

    private long onlineParticipantCount(Team team) {
        if (server == null) {
            return 0;
        }
        return participants.values().stream()
                .filter(profile -> profile.team == team)
                .filter(profile -> server.getPlayerList().getPlayer(profile.uuid) != null)
                .count();
    }

    private long aliveCount(Team team) {
        return participants.values().stream()
                .filter(profile -> profile.team == team && profile.alive)
                .count();
    }

    private void broadcast(Component component) {
        if (server != null) {
            server.getPlayerList().broadcastSystemMessage(component, false);
        }
    }

    /** Wizards and Death Eaters need a wand to cast. */
    private static boolean isWandUser(PlayerClass playerClass) {
        return playerClass != null
                && (playerClass.faction() == Faction.WIZARD
                || playerClass.faction() == Faction.DEATH_EATER);
    }

    private static boolean holdingWand(ServerPlayer player) {
        return WandItems.isWand(player.getMainHandItem())
                || WandItems.isWand(player.getOffhandItem());
    }

    /**
     * Gives the correct wand when a wand-using class is selected before the
     * match, or removes it when switching to a non-wand class.
     */
    private void syncPreMatchWand(ServerPlayer player, PlayerProfile profile,
                                  PlayerClass newClass, PlayerClass previousClass) {
        if (isWandUser(newClass)) {
            giveWand(player, profile);
        } else if (previousClass != null && isWandUser(previousClass)) {
            removeWands(player);
        }
    }

    private void giveWand(ServerPlayer player, PlayerProfile profile) {
        removeWands(player);
        Item wand = WandItems.forClass(profile.playerClass());
        if (wand == null) {
            return;
        }
        ItemStack stack = new ItemStack(wand);
        if (!player.getInventory().add(stack)) {
            return;
        }
        for (int slot = 0; slot < 9; slot++) {
            if (player.getInventory().getItem(slot).is(wand)) {
                player.getInventory().selected = slot;
                if (player.connection != null) {
                    player.connection.send(new ClientboundSetCarriedItemPacket(slot));
                }
                break;
            }
        }
    }

    private static void removeWands(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (WandItems.isWand(inventory.getItem(slot))) {
                inventory.setItem(slot, ItemStack.EMPTY);
            }
        }
    }

    private static ItemStack[] copyInventory(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        ItemStack[] copy = new ItemStack[inventory.getContainerSize()];
        for (int i = 0; i < copy.length; i++) {
            copy[i] = inventory.getItem(i).copy();
        }
        return copy;
    }

    private static void restoreInventory(ServerPlayer player, ItemStack[] copy) {
        Inventory inventory = player.getInventory();
        inventory.clearContent();
        int size = Math.min(inventory.getContainerSize(), copy.length);
        for (int i = 0; i < size; i++) {
            if (!copy[i].isEmpty()) {
                inventory.setItem(i, copy[i].copy());
            }
        }
    }
}
