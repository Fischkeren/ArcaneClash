package com.arcaneclash.game;

import com.arcaneclash.classsystem.ClassRegistry;
import com.arcaneclash.classsystem.Passive;
import com.arcaneclash.classsystem.PlayerClass;
import com.arcaneclash.spell.Spell;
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
    public ShieldColor shieldColor = ShieldColor.NONE;
    public long shieldExpireTick;
    public long shieldVisualStart;
    public long shieldCooldownUntil;
    public long shieldBreakUntil;
    public double resilience = CombatTuning.BASE_RESILIENCE;
    public long resilienceRegenStartTick;
    public int stunTier;
    public long stunStartTick;
    public long stunBaseTicks;
    public long stunUntil;
    public long stunImmunityUntil;
    public double controlReduction;
    public ResourceLocation lastSpellId;
    public long lastSpellTick;
    public long silenceUntil;
    public long domainLockUntil;
    public long manaRegenBlockUntil;
    /** Resource actually paid for the current spell (for interrupt refunds). */
    public int lastSpellCost;
    /** Hermione's ultimate: costs are doubled between these two ticks. */
    public long manaDroughtStart;
    public long manaDroughtUntil;
    /** Hermione's team barrier: control immunity and domain damage reduction. */
    public long barrierUntil;
    /** Fraction of domain damage ignored while the barrier is active. */
    public double barrierReduction;
    /** Avada backlash: incoming damage is amplified until this tick. */
    public long defenseDropUntil;
    /** Barty's disguise cooldown. */
    public long disguiseCooldownUntil;
    /** Shared cooldown for trigger-style passives (one class per player). */
    public long passiveCooldownUntil;
    public boolean infinityPassive;
    public int infinityTriggers;
    public long infinityWindowStart;
    public long infinityOverloadUntil;
    public long infinityOverloadCooldownUntil;
    public boolean alive = true;
    /** Set while the owner is offline and may still reconnect. */
    public long disconnectedUntil;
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

    /** Resource cost of {@code spell} after drought-style multipliers. */
    public int spellCost(Spell spell, long now) {
        if (spell == null) {
            return 0;
        }
        double multiplier = isManaDrought(now) ? 2.0 : 1.0;
        return (int) Math.max(0L, Math.round(spell.manaCost() * multiplier));
    }

    /** True during Hermione's post-barrier mana drought. */
    public boolean isManaDrought(long now) {
        return now >= manaDroughtStart && now < manaDroughtUntil;
    }

    /** Spell cooldown in ticks after passive modifiers (Hermione's Studious). */
    public long cooldownTicks(Spell spell) {
        if (spell == null) {
            return 0L;
        }
        if (spell.isUltimate()) {
            return Math.max(1L, spell.cooldownTicks());
        }
        Passive passive = playerClass() == null ? null : playerClass().passive();
        double multiplier = passive == null ? 1.0 : passive.cooldownMultiplier();
        return Math.max(1L, Math.round(spell.cooldownTicks() * multiplier));
    }

    public boolean hasResource() {
        return maxResource() > 0.0;
    }

    public double maxResource() {
        return switch (resourceKind()) {
            case MANA, CURSED_ENERGY -> CombatTuning.RESOURCE_CAP;
            case NONE -> 0.0;
        };
    }

    public double resourceRegenPerTick() {
        return switch (resourceKind()) {
            case MANA -> CombatTuning.MANA_REGEN_PER_SECOND / 20.0;
            case CURSED_ENERGY -> CombatTuning.CURSED_ENERGY_REGEN_PER_SECOND / 20.0;
            case NONE -> 0.0;
        };
    }

    public void setLoadout(List<ResourceLocation> spells) {
        loadout.clear();
        loadout.addAll(spells);
    }

    public boolean hasShield(long now) {
        return shield > 0.0 && now <= shieldExpireTick;
    }

    public boolean canOpenShield(long now) {
        return now >= shieldCooldownUntil && now >= shieldBreakUntil;
    }

    public void openShield(long now, ShieldColor color) {
        shield = CombatTuning.SHIELD_CAPACITY;
        shieldColor = color;
        shieldExpireTick = now + CombatTuning.SHIELD_DURATION_TICKS;
    }

    /** Re-opening an active shield only refreshes its duration. */
    public void refreshShield(long now) {
        shieldExpireTick = now + CombatTuning.SHIELD_DURATION_TICKS;
    }

    public void expireShield(long now) {
        shield = 0.0;
        shieldColor = ShieldColor.NONE;
        shieldExpireTick = 0L;
        shieldCooldownUntil = now + CombatTuning.SHIELD_COOLDOWN_TICKS;
    }

    public void breakShield(long now) {
        shield = 0.0;
        shieldColor = ShieldColor.NONE;
        shieldExpireTick = 0L;
        shieldCooldownUntil = now + CombatTuning.SHIELD_COOLDOWN_TICKS;
        shieldBreakUntil = now + CombatTuning.SHIELD_BREAK_LOCK_TICKS;
    }

    public void clearShield() {
        shield = 0.0;
        shieldColor = ShieldColor.NONE;
        shieldExpireTick = 0L;
        shieldVisualStart = 0L;
        shieldCooldownUntil = 0L;
        shieldBreakUntil = 0L;
    }

    public int currentStunTier(long now) {
        return now < stunUntil ? stunTier : 0;
    }

    public void resetResilience() {
        resilience = CombatTuning.BASE_RESILIENCE;
        resilienceRegenStartTick = 0L;
        stunTier = 0;
        stunUntil = 0L;
        stunImmunityUntil = 0L;
        silenceUntil = 0L;
        domainLockUntil = 0L;
        manaRegenBlockUntil = 0L;
        manaDroughtStart = 0L;
        manaDroughtUntil = 0L;
        barrierUntil = 0L;
        barrierReduction = 0.0;
        disconnectedUntil = 0L;
        defenseDropUntil = 0L;
        disguiseCooldownUntil = 0L;
        passiveCooldownUntil = 0L;
        infinityPassive = false;
        infinityTriggers = 0;
        infinityWindowStart = 0L;
        infinityOverloadUntil = 0L;
        infinityOverloadCooldownUntil = 0L;
    }
}
