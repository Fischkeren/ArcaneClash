package com.arcaneclash.spell;

import com.arcaneclash.classsystem.PlayerClass;
import com.arcaneclash.game.PlayerProfile;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * One castable ability. Resource cost and cooldown are validated by the
 * match manager before {@link #cast(ServerPlayer, PlayerProfile)} runs.
 */
public interface Spell {
    ResourceLocation id();

    int manaCost();

    int cooldownTicks();

    default SpellKind kind() {
        return SpellKind.REGULAR;
    }

    /** Wind-up in ticks for ultimates. 40 ticks = 2 seconds. */
    default int channelTicks() {
        return 0;
    }

    default boolean requiresPermission() {
        return false;
    }

    /** Display/radius hint for area ultimates. */
    default int effectRadius() {
        return 0;
    }

    default boolean isUltimate() {
        return kind() == SpellKind.ULTIMATE;
    }

    /** Primary tag used by the shield color matching rules. */
    default SpellTag tag() {
        return SpellTags.tag(id());
    }

    /** How this spell interacts with an active shield. */
    default ShieldInteraction shieldInteraction() {
        return SpellTags.interaction(id());
    }

    /**
     * False for abilities that are shown in the spell pool for reference but
     * can never be equipped in the four skill slots (for example Black Flash).
     */
    default boolean selectable() {
        return true;
    }

    /** Class / character restriction. Most spells are available to the whole faction. */
    default boolean canUse(PlayerProfile profile) {
        return canUseClass(profile.playerClass());
    }

    default boolean canUseClass(PlayerClass playerClass) {
        return true;
    }

    /** Avada-style spells consume their cooldown when the wind-up starts. */
    default boolean cooldownStartsOnChannel() {
        return false;
    }

    /** Repair-style spells root the caster during the wind-up. */
    default boolean immobilizesCaster() {
        return false;
    }

    /**
     * Called every tick while the spell is winding up.
     * Return false to cancel the channel (for example when the target dies).
     */
    default boolean onChannelTick(ServerPlayer caster, PlayerProfile profile,
                                  LivingEntity target, int elapsedTicks, int totalTicks) {
        return true;
    }

    /**
     * Called when a wind-up completes, before {@link #cast}.
     * Target-based channeled spells use this instead of putting logic in cast.
     */
    default void onChannelEnd(ServerPlayer caster, PlayerProfile profile, LivingEntity target) {
    }

    void cast(ServerPlayer caster, PlayerProfile profile);

    default String nameKey() {
        return "spell." + id().getNamespace() + "." + id().getPath();
    }

    default Component displayName() {
        return Component.translatable(nameKey()).withStyle(ChatFormatting.AQUA);
    }
}
