package com.arcaneclash.spell;

import com.arcaneclash.classsystem.PlayerClass;
import com.arcaneclash.game.Faction;
import com.arcaneclash.game.PlayerProfile;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Shared visual flair layered on top of the individual spell effects:
 * a faction-coloured cast burst, a charging aura for channelled spells and
 * sparkles along beam spells.
 */
public final class SpellEffects {
    private SpellEffects() {
    }

    /** Radius of the burst around the caster when a spell is released. */
    public static void castBurst(ServerPlayer caster, PlayerProfile profile, boolean ultimate) {
        ServerLevel level = caster.serverLevel();
        PlayerClass playerClass = profile == null ? null : profile.playerClass();
        Vector3f tint = colorFor(playerClass);
        DustParticleOptions dust = new DustParticleOptions(
                tint, ultimate ? 1.35F : 0.9F);
        ParticleOptions accent = accentFor(playerClass);

        // Unified model cast seal: every spell gets a real 3D ring at the
        // caster's feet, sized up for ultimates.
        int tintInt = 0xFF000000
                | ((int) (tint.x * 255.0F) << 16)
                | ((int) (tint.y * 255.0F) << 8)
                | (int) (tint.z * 255.0F);
        SpellVfx.selfRing(caster, ultimate ? 2.6 : 1.5, tintInt, ultimate ? 26 : 16);

        Vec3 base = caster.position();
        int ring = ultimate ? 36 : 20;
        double radius = ultimate ? 2.0 : 1.25;
        for (int i = 0; i < ring; i++) {
            double angle = Math.PI * 2.0 * i / ring;
            double x = base.x + Math.cos(angle) * radius;
            double z = base.z + Math.sin(angle) * radius;
            level.sendParticles(dust, x, base.y + 0.25, z, 1,
                    0.0, 0.06, 0.0, 0.0);
        }

        // Soft upward sparkle around the body.
        level.sendParticles(ParticleTypes.END_ROD, base.x, base.y + 1.0, base.z,
                ultimate ? 28 : 12, 0.35, 0.65, 0.35, 0.02);
        level.sendParticles(accent, base.x, base.y + 1.0, base.z,
                ultimate ? 24 : 10, 0.45, 0.6, 0.45, 0.05);

        // Wand-tip flash in front of the caster's eyes.
        Vec3 look = caster.getViewVector(1.0F);
        Vec3 hand = caster.getEyePosition().add(look.scale(0.65)).add(0.0, -0.15, 0.0);
        level.sendParticles(ParticleTypes.END_ROD, hand.x, hand.y, hand.z,
                ultimate ? 18 : 8, 0.06, 0.06, 0.06, 0.01);
        level.sendParticles(accent, hand.x, hand.y, hand.z,
                ultimate ? 16 : 6, 0.1, 0.1, 0.1, 0.03);

        if (ultimate) {
            level.sendParticles(ParticleTypes.ENCHANT, base.x, base.y + 1.2, base.z,
                    36, 0.9, 1.1, 0.9, 0.45);
            level.sendParticles(ParticleTypes.FLASH, hand.x, hand.y, hand.z,
                    1, 0.0, 0.0, 0.0, 0.0);
            for (int i = 0; i < 10; i++) {
                double angle = i * Math.PI * 2.0 / 10.0;
                double x = base.x + Math.cos(angle) * 1.6;
                double z = base.z + Math.sin(angle) * 1.6;
                level.sendParticles(ParticleTypes.DRAGON_BREATH,
                        x, base.y + 0.2, z, 1, 0.02, 0.2, 0.02, 0.01);
            }
        }
    }

    /**
     * Charging ring for channelled spells. The ring shrinks towards the caster
     * as the wind-up progresses, then flashes on release.
     */
    public static void channelPulse(ServerPlayer caster, PlayerProfile profile,
                                    int elapsed, int total) {
        ServerLevel level = caster.serverLevel();
        PlayerClass playerClass = profile == null ? null : profile.playerClass();
        DustParticleOptions dust = new DustParticleOptions(colorFor(playerClass), 0.8F);
        ParticleOptions accent = accentFor(playerClass);

        double progress = total <= 0 ? 0.0 : Math.min(1.0, (double) elapsed / total);
        double radius = 2.1 * (1.0 - progress) + 0.45;
        Vec3 base = caster.position();
        int points = 10;
        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2.0 * i / points + progress * Math.PI * 2.0;
            double x = base.x + Math.cos(angle) * radius;
            double z = base.z + Math.sin(angle) * radius;
            double y = base.y + 0.3 + progress * 0.9;
            level.sendParticles(dust, x, y, z, 1, 0.0, 0.02, 0.0, 0.0);
            if (i % 3 == 0) {
                level.sendParticles(ParticleTypes.END_ROD, x, y, z, 1,
                        0.0, 0.02, 0.0, 0.0);
            }
        }

        Vec3 look = caster.getViewVector(1.0F);
        Vec3 hand = caster.getEyePosition().add(look.scale(0.7)).add(0.0, -0.15, 0.0);
        level.sendParticles(accent, hand.x, hand.y, hand.z, 3,
                0.06, 0.06, 0.06, 0.01);
        level.sendParticles(ParticleTypes.ENCHANT, base.x, base.y + 1.1, base.z,
                4, 0.35, 0.45, 0.35, 0.02);
    }

    public static void beamSparkle(ServerLevel level, Vec3 point) {
        level.sendParticles(ParticleTypes.END_ROD, point.x, point.y, point.z,
                1, 0.0, 0.0, 0.0, 0.0);
    }

    /** Small burst at the point where a beam ends. */
    public static void beamImpact(ServerLevel level, Vec3 point, ParticleOptions particle) {
        level.sendParticles(particle, point.x, point.y, point.z,
                16, 0.22, 0.22, 0.22, 0.06);
        level.sendParticles(ParticleTypes.END_ROD, point.x, point.y, point.z,
                12, 0.18, 0.18, 0.18, 0.04);
        level.sendParticles(ParticleTypes.ENCHANT, point.x, point.y, point.z,
                10, 0.28, 0.28, 0.28, 0.12);
    }

    /** Faction / house colour used by the dust particles. */
    public static Vector3f colorFor(PlayerClass playerClass) {
        if (playerClass == null) {
            return new Vector3f(0.85F, 0.70F, 0.35F);
        }
        if (playerClass.faction() == Faction.DEATH_EATER) {
            return new Vector3f(0.62F, 0.04F, 0.05F);
        }
        if (playerClass.faction() == Faction.MUGGLE) {
            return new Vector3f(0.45F, 0.45F, 0.45F);
        }
        if (playerClass.faction() == Faction.JUJUTSU) {
            return new Vector3f(1.0F, 0.38F, 0.08F);
        }
        return switch (playerClass.house()) {
            case GRYFFINDOR -> new Vector3f(1.0F, 0.62F, 0.18F);
            case SLYTHERIN -> new Vector3f(0.15F, 0.85F, 0.38F);
            case RAVENCLAW -> new Vector3f(0.42F, 0.82F, 1.0F);
            case HUFFLEPUFF -> new Vector3f(1.0F, 0.90F, 0.22F);
            default -> new Vector3f(0.85F, 0.70F, 0.35F);
        };
    }

    private static ParticleOptions accentFor(PlayerClass playerClass) {
        if (playerClass == null) {
            return ParticleTypes.ENCHANT;
        }
        return switch (playerClass.faction()) {
            case DEATH_EATER -> ParticleTypes.SOUL_FIRE_FLAME;
            case JUJUTSU -> ParticleTypes.ELECTRIC_SPARK;
            case MUGGLE -> ParticleTypes.SMOKE;
            case WIZARD -> ParticleTypes.ENCHANT;
        };
    }
}
