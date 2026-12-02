package com.arcaneclash.classsystem;

import com.arcaneclash.game.PlayerProfile;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;

/**
 * Class passive. Hooks are intentionally small so content can be added
 * without touching the match code.
 */
public interface Passive {
    ResourceLocation id();

    default void onRoundStart(ServerPlayer player, PlayerProfile profile) {
    }

    /**
     * Damage multiplier applied to the killing curse after a shield breaks.
     * Harry's patronus passive can lower this below 1.0.
     */
    default double deathCurseDamageMultiplier(PlayerProfile profile) {
        return 1.0;
    }

    /** Multiplier applied to this class' spell cooldowns (1.0 = unchanged). */
    default double cooldownMultiplier() {
        return 1.0;
    }

    /** Called every server tick for an online participant (gate by `now`). */
    default void onTick(ServerPlayer player, PlayerProfile profile, long now) {
    }

    /** Called when this player takes damage that was not fully shielded. */
    default void onDamaged(ServerPlayer player, PlayerProfile profile,
                           DamageSource source, float amount, long now) {
    }

    /** Called when this player lands damage on a living target. */
    default void onHit(ServerPlayer attacker, PlayerProfile profile,
                       net.minecraft.world.entity.LivingEntity victim,
                       DamageSource source, float amount, long now) {
    }

    default String nameKey() {
        return "passive." + id().getNamespace() + "." + id().getPath();
    }

    default Component displayName() {
        return Component.translatable(nameKey()).withStyle(ChatFormatting.LIGHT_PURPLE);
    }

    default Component description() {
        return Component.translatable(nameKey() + ".desc");
    }
}
