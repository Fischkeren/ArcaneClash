package com.arcaneclash.game;

import com.arcaneclash.ArcaneClash;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Bridge to the optional "arcane_hit_effects" mod.
 *
 * <p>The external mod owns its S2C payload and client-side renderer. We only
 * invoke its public {@code play(LivingEntity, ResourceLocation)} API when one
 * of our spell hits lands. Reflection keeps the production jar out of our
 * compile classpath; if the mod is not installed the calls are harmless.</p>
 */
public final class HitEffectBridge {
    private static final String CLASS_NAME = "cn.blockwork.arcanehit.ArcaneHitEffects";
    private static boolean initialized;
    private static Method playMethod;
    private static Object stupefyEffect;
    private static Object controlEffect;
    private static Object damageEffect;

    private HitEffectBridge() {
    }

    public static void playStupefy(LivingEntity target) {
        play(target, stupefyEffect);
    }

    public static void playControl(LivingEntity target) {
        play(target, controlEffect);
    }

    public static void playDamage(LivingEntity target) {
        play(target, damageEffect);
    }

    private static void play(LivingEntity target, Object effect) {
        if (target == null) {
            return;
        }
        initialize();
        if (playMethod == null || effect == null) {
            return;
        }
        try {
            playMethod.invoke(null, target, effect);
        } catch (ReflectiveOperationException e) {
            // Disable after the first failure so a changed API cannot spam logs.
            playMethod = null;
            ArcaneClash.LOGGER.warn("arcane_hit_effects bridge failed", e);
        }
    }

    private static void initialize() {
        if (initialized) {
            return;
        }
        initialized = true;
        try {
            Class<?> clazz = Class.forName(CLASS_NAME);
            playMethod = clazz.getMethod("play", LivingEntity.class,
                    ResourceLocation.class);
            Field stupefy = clazz.getField("STUPEFY");
            Field control = clazz.getField("CONTROL");
            Field damage = clazz.getField("DAMAGE");
            stupefyEffect = stupefy.get(null);
            controlEffect = control.get(null);
            damageEffect = damage.get(null);
        } catch (ReflectiveOperationException | LinkageError e) {
            playMethod = null;
            ArcaneClash.LOGGER.debug(
                    "arcane_hit_effects not installed; hit effects disabled");
        }
    }
}
