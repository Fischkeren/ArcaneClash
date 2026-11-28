package com.arcaneclash.game;

import com.arcaneclash.classsystem.ClassRegistry;
import com.arcaneclash.classsystem.PlayerClass;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Per-match state for one participant: team, class, mana, cooldowns and the
 * location/gamemode to restore when the match ends.
 */
public final class PlayerProfile {
    public final UUID uuid;

    public final ResourceKey<Level> lobbyDimension;
    public final double lobbyX;
    public final double lobbyY;
    public final double lobbyZ;
    public final float lobbyYaw;
    public final float lobbyPitch;
    public final GameType lobbyGameType;

    public Team team;
    public ResourceLocation classId;
    public double mana;
    public double shield;
    public long shieldExpireTick;
    public long shieldBreakUntil;
    public boolean alive = true;
    /** Remaining guaranteed Black Flash melee hits (Yuji's ultimate). */
    public int blackFlashCharges;
    /** Game tick until which Yuji cannot trigger Master of Black Flash again. */
    public long masterBlackFlashCooldownUntil;
    public final List<ResourceLocation> loadout = new ArrayList<>();
    public final Map<ResourceLocation, Long> cooldowns = new HashMap<>();
    public ItemStack[] savedInventory;

    private PlayerProfile(UUID uuid, ResourceKey<Level> lobbyDimension,
                          double lobbyX, double lobbyY, double lobbyZ,
                          float lobbyYaw, float lobbyPitch, GameType lobbyGameType) {
        this.uuid = uuid;
        this.lobbyDimension = lobbyDimension;
        this.lobbyX = lobbyX;
        this.lobbyY = lobbyY;
        this.lobbyZ = lobbyZ;
        this.lobbyYaw = lobbyYaw;
        this.lobbyPitch = lobbyPitch;
        this.lobbyGameType = lobbyGameType;
    }

    public static PlayerProfile snapshot(ServerPlayer player) {
        return new PlayerProfile(
                player.getUUID(),
                player.serverLevel().dimension(),
                player.getX(), player.getY(), player.getZ(),
                player.getYRot(), player.getXRot(),
                player.gameMode.getGameModeForPlayer()
        );
    }

    public PlayerClass playerClass() {
        return classId == null ? null : ClassRegistry.get(classId);
    }

    public ResourceKind resourceKind() {
        PlayerClass playerClass = playerClass();
        return playerClass == null ? ResourceKind.NONE : playerClass.faction().resource();
    }

    public boolean hasResource() {
        return maxResource() > 0.0;
    }

    public double maxResource() {
        PlayerClass playerClass = playerClass();
        return playerClass == null ? 0.0 : playerClass.maxResource();
    }

    public double resourceRegenPerTick() {
        PlayerClass playerClass = playerClass();
        return playerClass == null ? 0.0 : playerClass.resourceRegenPerSecond() / 20.0;
    }

    public void setLoadout(List<ResourceLocation> spells) {
        loadout.clear();
        loadout.addAll(spells);
    }

    public boolean hasShield(long now) {
        return shield > 0.0 && now <= shieldExpireTick;
    }

    public void clearShield() {
        shield = 0.0;
        shieldExpireTick = 0L;
        shieldBreakUntil = 0L;
    }
}
