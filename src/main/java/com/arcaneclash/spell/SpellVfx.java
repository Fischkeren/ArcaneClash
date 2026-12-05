package com.arcaneclash.spell;

import com.arcaneclash.classsystem.PlayerClass;
import com.arcaneclash.entity.vfx.SpellVfxEntity;
import com.arcaneclash.entity.vfx.VfxVariant;
import com.arcaneclash.game.MatchManager;
import com.arcaneclash.game.PlayerProfile;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * High-level spell VFX helpers. All spell visuals are GeckoLib models; the
 * vanilla particle calls that remain in {@link SpellCatalog} are only small
 * accents layered on top of these.
 */
public final class SpellVfx {
    private static boolean enabled = true;

    /** Custom GeckoLib spell models are suppressed for non-ultimate skills. */
    public static boolean isEnabled() {
        return enabled;
    }

    /** Returns the previous state so callers can restore it in a finally block. */
    public static boolean setEnabled(boolean value) {
        boolean previous = enabled;
        enabled = value;
        return previous;
    }
    public static final int GOLD = 0xFFFFC24A;
    public static final int RED = 0xFFFF3B30;
    public static final int CRIMSON = 0xFFB3122E;
    public static final int PURPLE = 0xFF9B4DFF;
    public static final int VIOLET = 0xFFB07CFF;
    public static final int GREEN = 0xFF4DFF88;
    public static final int POISON = 0xFF8CFF3B;
    public static final int CYAN = 0xFF4DE8FF;
    public static final int ORANGE = 0xFFFF7A1A;
    public static final int FIRE = 0xFFFF5A14;
    public static final int BLUE = 0xFF4D8DFF;
    public static final int WATER = 0xFF3FB6FF;
    public static final int WHITE = 0xFFFFFFFF;
    public static final int HOLY = 0xFFFFF1B8;
    public static final int SOUL = 0xFFFF5544;
    public static final int DARK = 0xFF6A0F1A;
    public static final int MIST = 0xFFB9C7D6;
    public static final int SHADOW = 0xFF7A2BD6;

    private SpellVfx() {
    }

    /** Faction / house colour of the caster, matching the cast burst palette. */
    public static int casterColor(ServerPlayer caster) {
        PlayerProfile profile = MatchManager.INSTANCE.profile(caster);
        PlayerClass playerClass = profile == null ? null : profile.playerClass();
        Vector3f color = SpellEffects.colorFor(playerClass);
        return 0xFF000000
                | ((int) (color.x * 255.0F) << 16)
                | ((int) (color.y * 255.0F) << 8)
                | (int) (color.z * 255.0F);
    }

    /** Straight model beam from the caster's eyes to {@code end}. */
    public static void beam(ServerPlayer caster, Vec3 end, int color) {
        beam(caster, end, color, 11);
    }

    public static void beam(ServerPlayer caster, Vec3 end, int color, int lifetimeTicks) {
        ServerLevel level = caster.serverLevel();
        Vec3 start = caster.getEyePosition();
        Vec3 delta = end.subtract(start);
        double horizontal = Math.hypot(delta.x, delta.z);
        double length = delta.length();
        if (length < 0.6) {
            return;
        }
        // Start the ribbon slightly in front of the eyes so the first-person
        // camera is never inside the beam geometry.
        double visualLength = length - 1.2;
        if (visualLength < 0.3) {
            return;
        }
        Vec3 direction = delta.scale(1.0 / length);
        Vec3 visualStart = start.add(direction.scale(1.2));
        float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(delta.y, horizontal));
        SpellVfxEntity.spawn(level, VfxVariant.BEAM, visualStart, yaw, pitch,
                lifetimeTicks, 1.0F, (float) visualLength, color);
        // Small muzzle flare so the caster gets immediate feedback even when
        // the beam points straight away from the first-person camera.
        impact(level, visualStart, 0.55, color, 8);
    }

    /** Flat magic circle centred on {@code center}. {@code radius} is in blocks. */
    public static void ring(ServerLevel level, Vec3 center, double radius, int color) {
        ring(level, center, radius, color, 22);
    }

    public static void ring(ServerLevel level, Vec3 center, double radius, int color,
                            int lifetimeTicks) {
        SpellVfxEntity.spawn(level, VfxVariant.RING, center.add(0.0, 0.12, 0.0),
                0.0F, 0.0F, lifetimeTicks, (float) radius, 1.0F, color);
    }

    /** Magic circle under an entity's feet. */
    public static void selfRing(ServerPlayer caster, double radius, int color) {
        selfRing(caster, radius, color, 22);
    }

    public static void selfRing(ServerPlayer caster, double radius, int color, int lifetimeTicks) {
        ring(caster.serverLevel(), caster.position(), radius, color, lifetimeTicks);
    }

    /** Radial impact burst. {@code radius} is in blocks. */
    public static void impact(ServerLevel level, Vec3 center, double radius, int color) {
        impact(level, center, radius, color, 12);
    }

    public static void impact(ServerLevel level, Vec3 center, double radius, int color,
                              int lifetimeTicks) {
        // Authored impact radius is 0.5 blocks.
        SpellVfxEntity.spawn(level, VfxVariant.IMPACT, center, 0.0F, 0.0F,
                lifetimeTicks, (float) (radius * 2.0), 1.0F, color);
    }

    /** Rising energy ribbons around a buffed / healed entity. */
    public static void aura(LivingEntity target, int color) {
        aura(target, color, 24);
    }

    public static void aura(LivingEntity target, int color, int lifetimeTicks) {
        auraAt((ServerLevel) target.level(), target.position(), color, lifetimeTicks);
    }

    public static void auraAt(ServerLevel level, Vec3 base, int color, int lifetimeTicks) {
        SpellVfxEntity.spawn(level, VfxVariant.AURA, base,
                0.0F, 0.0F, lifetimeTicks, 1.0F, 1.0F, color);
    }

    /** Hollow shield cage around an entity. */
    public static void shield(LivingEntity target, int color) {
        shield(target, color, 26);
    }

    public static void shield(LivingEntity target, int color, int lifetimeTicks) {
        shieldAt((ServerLevel) target.level(), target.position(), color, lifetimeTicks);
    }

    public static void shieldAt(ServerLevel level, Vec3 base, int color, int lifetimeTicks) {
        SpellVfxEntity.spawn(level, VfxVariant.SHIELD, base,
                0.0F, 0.0F, lifetimeTicks, 1.0F, 1.0F, color);
    }

    /** Short expanding orb used by the R-key shield. */
    public static void shieldBubble(ServerLevel level, Vec3 center, int color) {
        SpellVfxEntity.spawn(level, VfxVariant.SHIELD, center,
                0.0F, 0.0F, 10, 1.0F, 1.0F, color);
    }

    /** Hollow domain dome. {@code radius} is in blocks. */
    public static void domain(ServerLevel level, Vec3 center, double radius, int color) {
        domain(level, center, radius, color, 48);
    }

    /**
     * Layered team ward dome used by Hermione's ultimate. {@code radius} is in
     * blocks; the model is authored at a one block radius and scaled here.
     */
    public static void barrier(ServerLevel level, Vec3 center, double radius, int color) {
        barrier(level, center, radius, color, 80);
    }

    public static void barrier(ServerLevel level, Vec3 center, double radius, int color,
                               int lifetimeTicks) {
        SpellVfxEntity.spawn(level, VfxVariant.BARRIER, center, 0.0F, 0.0F,
                lifetimeTicks, (float) radius, 1.0F, color);
    }

    public static void domain(ServerLevel level, Vec3 center, double radius, int color,
                              int lifetimeTicks) {
        SpellVfxEntity.spawn(level, VfxVariant.DOMAIN, center, 0.0F, 0.0F,
                lifetimeTicks, (float) radius, 1.0F, color);
    }

    /** Tall hollow energy column. */
    public static void pillar(ServerLevel level, Vec3 center, double radius,
                              double heightBlocks, int color) {
        pillar(level, center, radius, heightBlocks, color, 34);
    }

    public static void pillar(ServerLevel level, Vec3 center, double radius,
                              double heightBlocks, int color, int lifetimeTicks) {
        SpellVfxEntity.spawn(level, VfxVariant.PILLAR, center, 0.0F, 0.0F,
                lifetimeTicks, (float) radius, (float) heightBlocks, color);
    }

    /** Vertical seal facing the caster, centred on a target. */
    public static void rune(ServerPlayer caster, LivingEntity target, int color) {
        Vec3 center = SpellTargeting.centerOf(target);
        Vec3 delta = center.subtract(caster.position());
        float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
        SpellVfxEntity.spawn(caster.serverLevel(), VfxVariant.RUNE, center,
                yaw, 0.0F, 30, 1.0F, 1.0F, color);
    }

    /** Small seal in front of the caster. */
    public static void runeAt(ServerPlayer caster, Vec3 center, float yaw, int color,
                              double radius, int lifetimeTicks) {
        SpellVfxEntity.spawn(caster.serverLevel(), VfxVariant.RUNE, center,
                yaw, 0.0F, lifetimeTicks, (float) radius, 1.0F, color);
    }

    // ------------------------------------------------------------------
    // Character signature models
    // ------------------------------------------------------------------

    /**
     * Harry's stag Patronus. It is offset slightly to the caster's right so
     * the player sees its side profile instead of only its rear while it
     * charges away.
     */
    public static void patronus(ServerPlayer caster, int color) {
        Vec3 look = caster.getLookAngle();
        Vec3 right = new Vec3(-look.z, 0.0, look.x).normalize();
        Vec3 base = caster.position().add(right.scale(1.4));
        patronusAt(caster.serverLevel(), base, caster.getYRot(), color, 30);
    }

    public static void patronusAt(ServerLevel level, Vec3 base, float yaw, int color,
                                  int lifetimeTicks) {
        SpellVfxEntity.spawn(level, VfxVariant.PATRONUS, base, yaw, 0.0F,
                lifetimeTicks, 2.6F, 1.0F, color);
    }

    /** Sukuna's shrine gate. */
    public static void shrine(ServerLevel level, Vec3 center, float yaw, double scale,
                              int color, int lifetimeTicks) {
        SpellVfxEntity.spawn(level, VfxVariant.SHRINE, center, yaw, 0.0F,
                lifetimeTicks, (float) scale, 1.0F, color);
    }

    public static void shrine(ServerLevel level, Vec3 center, double scale, int color,
                              int lifetimeTicks) {
        shrine(level, center, 0.0F, scale, color, lifetimeTicks);
    }

    /** Mahito's oversized hands rising from the ground. */
    public static void hands(ServerLevel level, Vec3 center, double scale, int color,
                             int lifetimeTicks) {
        SpellVfxEntity.spawn(level, VfxVariant.MAHITO_HANDS, center, 0.0F, 0.0F,
                lifetimeTicks, (float) scale, 1.0F, color);
    }

    /** Nanami's 7:3 cross slash, facing the caster. */
    public static void ratioSlash(ServerPlayer caster, Vec3 center, double scale, int color,
                                  int lifetimeTicks) {
        Vec3 delta = center.subtract(caster.position());
        float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
        SpellVfxEntity.spawn(caster.serverLevel(), VfxVariant.RATIO_SLASH, center,
                yaw, 0.0F, lifetimeTicks, (float) scale, 1.0F, color);
    }

    /** Nobara's seven-nail seal, facing the caster. */
    public static void nails(ServerPlayer caster, Vec3 center, double scale, int color,
                             int lifetimeTicks) {
        Vec3 delta = center.subtract(caster.position());
        float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
        SpellVfxEntity.spawn(caster.serverLevel(), VfxVariant.NAILS, center,
                yaw, 0.0F, lifetimeTicks, (float) scale, 1.0F, color);
    }

    /** Lucius's serpent helix. */
    public static void serpent(ServerLevel level, Vec3 center, double scale, int color,
                               int lifetimeTicks) {
        SpellVfxEntity.spawn(level, VfxVariant.SERPENT, center, 0.0F, 0.0F,
                lifetimeTicks, (float) scale, 1.0F, color);
    }

    /** Voldemort / Avada skull emblem. */
    public static void skullAt(ServerLevel level, Vec3 center, float yaw, double scale,
                               int color, int lifetimeTicks) {
        SpellVfxEntity.spawn(level, VfxVariant.SKULL, center, yaw, 0.0F,
                lifetimeTicks, (float) scale, 1.0F, color);
    }

    public static void skull(ServerLevel level, Vec3 center, double scale, int color,
                             int lifetimeTicks) {
        skullAt(level, center, 0.0F, scale, color, lifetimeTicks);
    }

    /** Development preview used by {@code /ac vfx <variant>}. */
    public static void preview(ServerPlayer player, VfxVariant variant) {
        ServerLevel level = player.serverLevel();
        int color = casterColor(player);
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 ahead = eye.add(look.scale(4.0));
        switch (variant) {
            case RING -> ring(level, player.position(), 2.5, color, 60);
            case BEAM -> beam(player, eye.add(look.scale(20.0)), color, 40);
            case SHIELD -> shieldAt(level, ahead, color, 60);
            case DOMAIN -> domain(level, player.position(), 8.0, color, 100);
            case IMPACT -> impact(level, ahead, 2.0, color, 30);
            case AURA -> auraAt(level, ahead, color, 60);
            case PILLAR -> pillar(level, ahead, 1.5, 6.0, color, 60);
            case RUNE -> {
                Vec3 delta = ahead.subtract(player.position());
                float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
                runeAt(player, ahead, yaw, color, 2.0, 60);
            }
            case PATRONUS -> {
                Vec3 right = new Vec3(-look.z, 0.0, look.x).normalize();
                patronusAt(level, ahead.add(right.scale(1.2)), player.getYRot(), color, 60);
            }
            case SHRINE -> shrine(level, ahead, player.getYRot(), 1.2, color, 70);
            case MAHITO_HANDS -> hands(level, ahead, 1.2, color, 60);
            case RATIO_SLASH -> ratioSlash(player, ahead, 1.3, color, 60);
            case NAILS -> nails(player, ahead, 1.3, color, 60);
            case SERPENT -> serpent(level, ahead, 1.0, color, 60);
            case SKULL -> skullAt(level, ahead.add(0.0, 1.0, 0.0),
                    player.getYRot(), 1.5, color, 60);
        }
    }
}
