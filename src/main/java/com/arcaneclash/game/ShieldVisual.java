package com.arcaneclash.game;

import com.arcaneclash.spell.SpellVfx;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Shield presentation:
 * <ol>
 *     <li>a small colored orb appears in front of the wand tip / raised hand;</li>
 *     <li>the orb grows into the front half-circle over 0.5 seconds;</li>
 *     <li>the half-circle is kept visible with colored dust while the shield lasts.</li>
 * </ol>
 * The combat hitbox remains the front 180-degree arc handled by MatchManager.
 */
public final class ShieldVisual {
    private static final double RADIUS = 1.55;
    private static final int EXPAND_TICKS = 10;

    private ShieldVisual() {
    }

    /** Plays the initial orb-to-half-circle expansion. */
    public static void expand(ServerPlayer caster, PlayerProfile profile, long now) {
        profile.shieldVisualStart = now;
        ServerLevel level = caster.serverLevel();
        Vec3 center = orbCenter(caster);
        // Shield visuals are not "skill" VFX and must bypass the skill gate.
        boolean previous = SpellVfx.setEnabled(true);
        try {
            SpellVfx.shieldBubble(level, center, color(profile.shieldColor));
            level.sendParticles(ParticleTypes.END_ROD,
                    center.x, center.y, center.z, 10, 0.15, 0.15, 0.15, 0.01);
        } finally {
            SpellVfx.setEnabled(previous);
        }
    }

    /** Keeps the front half-circle visible while the shield is active. */
    public static void tick(ServerPlayer caster, PlayerProfile profile, long now) {
        if (now % 4 != 0) {
            return;
        }
        ServerLevel level = caster.serverLevel();
        int color = color(profile.shieldColor);
        DustParticleOptions dust = dust(profile.shieldColor);

        double age = Math.max(0L, now - profile.shieldVisualStart);
        if (age < EXPAND_TICKS) {
            drawExpandingOrb(level, caster, profile.shieldColor, age);
            return;
        }

        Vec3 look = caster.getLookAngle();
        Vec3 front = new Vec3(look.x, 0.0, look.z);
        if (front.lengthSqr() < 1.0E-4) {
            front = new Vec3(0.0, 0.0, 1.0);
        }
        front = front.normalize();
        Vec3 right = new Vec3(-front.z, 0.0, front.x);
        Vec3 base = caster.position().add(0.0, 1.15, 0.0);

        // Front hemisphere: 180 degrees horizontal and a few vertical bands.
        for (double height : new double[]{-0.2, 0.25, 0.7}) {
            double ring = Math.sqrt(Math.max(0.0, RADIUS * RADIUS - height * height));
            for (int angle = -90; angle <= 90; angle += 30) {
                double radians = Math.toRadians(angle);
                Vec3 offset = front.scale(Math.cos(radians) * ring)
                        .add(right.scale(Math.sin(radians) * ring));
                Vec3 point = base.add(offset).add(0.0, height, 0.0);
                level.sendParticles(dust, point.x, point.y, point.z, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }

        // Bright rim so the front boundary is readable.
        if (now % 20 == 0) {
            for (int angle = -90; angle <= 90; angle += 30) {
                double radians = Math.toRadians(angle);
                Vec3 point = base.add(front.scale(Math.cos(radians) * RADIUS))
                        .add(right.scale(Math.sin(radians) * RADIUS))
                        .add(0.0, 0.2, 0.0);
                level.sendParticles(ParticleTypes.END_ROD,
                        point.x, point.y, point.z, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
    }

    private static void drawExpandingOrb(ServerLevel level, ServerPlayer caster,
                                         ShieldColor color, double age) {
        Vec3 center = orbCenter(caster);
        double radius = RADIUS * Mth.clamp(age / (double) EXPAND_TICKS, 0.0, 1.0);
        DustParticleOptions dust = dust(color);
        int points = 10;
        for (int i = 0; i < points; i++) {
            double theta = Math.PI * 2.0 * i / points;
            for (int layer = -1; layer <= 1; layer++) {
                double y = layer * radius / 2.4;
                double ring = Math.sqrt(Math.max(0.0, radius * radius - y * y));
                level.sendParticles(dust,
                        center.x + Math.cos(theta) * ring,
                        center.y + y,
                        center.z + Math.sin(theta) * ring,
                        1, 0.0, 0.0, 0.0, 0.0);
            }
        }
    }

    private static Vec3 orbCenter(ServerPlayer caster) {
        return caster.getEyePosition().add(caster.getLookAngle().scale(1.0))
                .add(0.0, -0.15, 0.0);
    }

    private static int color(ShieldColor color) {
        return color == ShieldColor.RED ? 0xFFFF3B30 : 0xFFFFD34D;
    }

    private static DustParticleOptions dust(ShieldColor color) {
        Vector3f rgb = color == ShieldColor.RED
                ? new Vector3f(0.95F, 0.08F, 0.08F)
                : new Vector3f(0.95F, 0.76F, 0.18F);
        return new DustParticleOptions(rgb, 0.65F);
    }
}
