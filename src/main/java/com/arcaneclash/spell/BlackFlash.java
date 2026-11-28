package com.arcaneclash.spell;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Black Flash damage/visual helper. A charged melee hit already dealt normal
 * damage; this adds the remaining 1.5x so the total is 2.5x, then plays the
 * distortion burst. The jujutsu pool entry for Black Flash is view-only;
 * Yuji's ultimate is what grants the charges.
 */
public final class BlackFlash {
    public static final float MULTIPLIER = 1.5F;
    private static final float EXTRA_MULTIPLIER = MULTIPLIER - 1.0F;

    private BlackFlash() {
    }

    /**
     * Applies the Black Flash bonus on top of a normal melee hit.
     *
     * <p>Uses neutral damage rather than magic: the physical strike already
     * landed, and a Protego shield must not eat the guaranteed Black Flash
     * bonus after the charge has been spent.</p>
     */
    public static void apply(ServerPlayer caster, LivingEntity victim, float normalDamage) {
        float extra = normalDamage * EXTRA_MULTIPLIER;
        if (extra > 0.0F && victim.isAlive()) {
            victim.invulnerableTime = 0;
            victim.hurt(victim.level().damageSources().generic(), extra);
        }
        spawnEffect(victim);
    }

    /** Spatial-distortion burst at the victim. */
    public static void spawnEffect(LivingEntity victim) {
        if (!(victim.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 center = SpellTargeting.centerOf(victim);
        SpellVfx.impact(level, center, 1.4, SpellVfx.CRIMSON, 13);
        SpellVfx.ring(level, center, 1.6, SpellVfx.CRIMSON, 14);
        DustParticleOptions distortion = new DustParticleOptions(
                new Vector3f(0.55F, 0.02F, 0.03F), 1.6F);
        level.sendParticles(distortion, center.x, center.y, center.z,
                40, 0.35, 0.5, 0.35, 0.12);
        level.sendParticles(ParticleTypes.CRIT, center.x, center.y, center.z,
                36, 0.4, 0.5, 0.4, 0.2);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y, center.z,
                24, 0.45, 0.55, 0.45, 0.15);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, center.x, center.y, center.z,
                16, 0.3, 0.45, 0.3, 0.06);
        level.sendParticles(ParticleTypes.FLASH, center.x, center.y, center.z,
                1, 0.0, 0.0, 0.0, 0.0);
        for (int i = 0; i < 16; i++) {
            double angle = Math.PI * 2.0 * i / 16.0;
            level.sendParticles(ParticleTypes.END_ROD,
                    center.x + Math.cos(angle) * 1.1, center.y,
                    center.z + Math.sin(angle) * 1.1,
                    1, 0.0, 0.05, 0.0, 0.0);
        }
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.4F, 0.6F);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 1.0F, 0.7F);
    }
}
