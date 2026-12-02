package com.arcaneclash.classsystem;

import com.arcaneclash.ArcaneClash;
import com.arcaneclash.entity.NaginiEntity;
import com.arcaneclash.game.PlayerProfile;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * Placeholder passives used by the four Hogwarts house classes. They apply a
 * long lasting vanilla effect at the start of each round and are meant to be
 * replaced by the final class design.
 */
public final class Passives {
    private static final int ROUND_DURATION = 24_000;
    private static boolean initialized;

    private Passives() {
    }

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;

        register("gryffindor_courage", MobEffects.DAMAGE_BOOST, 0);
        register("slytherin_cunning", MobEffects.MOVEMENT_SPEED, 0);
        register("ravenclaw_insight", MobEffects.DIG_SPEED, 0);
        register("hufflepuff_loyalty", MobEffects.DAMAGE_RESISTANCE, 0);
        register("bellatrix_frenzy", MobEffects.MOVEMENT_SPEED, 0);
        register("snape_potions", MobEffects.DAMAGE_RESISTANCE, 0);
        register("lucius_dueling_reflex", MobEffects.DAMAGE_RESISTANCE, 0);
        register("artifact_master", MobEffects.MOVEMENT_SPEED, 0);
        register("yuji_fist", MobEffects.DAMAGE_BOOST, 0);
        register("nobara_resonance", MobEffects.DAMAGE_BOOST, 0);
        register("nanami_ratio", MobEffects.DAMAGE_BOOST, 0);
        register("mahito_soul", MobEffects.MOVEMENT_SPEED, 0);
        register("sukuna_pressure", MobEffects.DAMAGE_BOOST, 0);
        register("megumi_shadows", MobEffects.DAMAGE_RESISTANCE, 0);
        register("hanami_nature", MobEffects.REGENERATION, 0);
        register("todo_partner", MobEffects.MOVEMENT_SPEED, 0);
        register("dagon_aquatic", MobEffects.WATER_BREATHING, 0);

        PassiveRegistry.register(new PatronusResonancePassive(
                ArcaneClash.id("harry_patronus_resonance")));
        PassiveRegistry.register(new GojoInfinityPassive(
                ArcaneClash.id("gojo_infinity")));
        PassiveRegistry.register(new VoldemortPresencePassive(
                ArcaneClash.id("voldemort_presence")));
        PassiveRegistry.register(new HermioneStudyPassive(
                ArcaneClash.id("hermione_study")));
        PassiveRegistry.register(new CedricHufflepuffPassive(
                ArcaneClash.id("cedric_hufflepuff_trait")));
        PassiveRegistry.register(new LunaKeenEyePassive(
                ArcaneClash.id("luna_keen_eye")));
        PassiveRegistry.register(new BartyDisguisePassive(
                ArcaneClash.id("barty_disguise")));
        PassiveRegistry.register(new MuggleIntuitionPassive(
                ArcaneClash.id("muggle_intuition")));
    }

    private static void register(String path, Holder<MobEffect> effect, int amplifier) {
        ResourceLocation id = ArcaneClash.id(path);
        PassiveRegistry.register(new EffectPassive(id, effect, amplifier));
    }

    private record EffectPassive(
            ResourceLocation id,
            Holder<MobEffect> effect,
            int amplifier
    ) implements Passive {
        @Override
        public void onRoundStart(ServerPlayer player, PlayerProfile profile) {
            player.addEffect(new MobEffectInstance(effect, ROUND_DURATION, amplifier,
                    false, false, true));
        }
    }

    /**
     * Harry's patronus resonance: general resistance plus reduced post-shield
     * killing-curse damage.
     */
    private record PatronusResonancePassive(ResourceLocation id) implements Passive {
        @Override
        public void onRoundStart(ServerPlayer player, PlayerProfile profile) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,
                    ROUND_DURATION, 0, false, false, true));
        }

        @Override
        public double deathCurseDamageMultiplier(PlayerProfile profile) {
            return 0.7;
        }
    }

    /**
     * Gojo's Infinity flag. The actual control cancellation and overload
     * window live in MatchManager#tryGojoInfinity because they need combat
     * timing information.
     */
    private record GojoInfinityPassive(ResourceLocation id) implements Passive {
        @Override
        public void onRoundStart(ServerPlayer player, PlayerProfile profile) {
            profile.infinityPassive = true;
        }
    }

    /**
     * Voldemort's Parseltongue. The familiar is summoned at the start of every
     * round and grants the resistance rider only while it is alive; the rider
     * is applied and removed by NaginiEntity's summon/death hooks.
     */
    private record VoldemortPresencePassive(ResourceLocation id) implements Passive {
        @Override
        public void onRoundStart(ServerPlayer player, PlayerProfile profile) {
            NaginiEntity.summonFor(player);
        }
    }

    /**
     * Hermione's Studious: her spell cooldowns are 15% shorter than the shared
     * pool values, which is what makes her the sustained caster of the roster.
     */
    private record HermioneStudyPassive(ResourceLocation id) implements Passive {
        @Override
        public double cooldownMultiplier() {
            return 0.85;
        }
    }

    /** Cedric: regeneration plus a poison/wither cleanse every two seconds. */
    private record CedricHufflepuffPassive(ResourceLocation id) implements Passive {
        @Override
        public void onRoundStart(ServerPlayer player, PlayerProfile profile) {
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION,
                    ROUND_DURATION, 0, false, false, true));
        }

        @Override
        public void onTick(ServerPlayer player, PlayerProfile profile, long now) {
            if (now % 40 != 0) {
                return;
            }
            player.removeEffect(MobEffects.POISON);
            player.removeEffect(MobEffects.WITHER);
        }
    }

    /** Luna: night vision plus a periodic reveal of invisible enemies nearby. */
    private record LunaKeenEyePassive(ResourceLocation id) implements Passive {
        @Override
        public void onRoundStart(ServerPlayer player, PlayerProfile profile) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION,
                    ROUND_DURATION, 0, false, false, true));
        }

        @Override
        public void onTick(ServerPlayer player, PlayerProfile profile, long now) {
            if (now % 20 != 0) {
                return;
            }
            for (ServerPlayer other : player.serverLevel().players()) {
                if (other == player || other.isSpectator()) {
                    continue;
                }
                if (other.distanceToSqr(player) > 24.0 * 24.0) {
                    continue;
                }
                if (other.hasEffect(MobEffects.INVISIBILITY)) {
                    other.addEffect(new MobEffectInstance(MobEffects.GLOWING,
                            40, 0, false, false, true));
                }
            }
        }
    }

    /** Barty: a chance to vanish in a burst of speed when hit (15s cooldown). */
    private record BartyDisguisePassive(ResourceLocation id) implements Passive {
        @Override
        public void onDamaged(ServerPlayer player, PlayerProfile profile,
                              net.minecraft.world.damagesource.DamageSource source,
                              float amount, long now) {
            if (now < profile.disguiseCooldownUntil) {
                return;
            }
            if (player.getRandom().nextFloat() > 0.35F) {
                return;
            }
            profile.disguiseCooldownUntil = now + 300;
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY,
                    60, 0, false, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,
                    60, 0, false, false, true));
        }
    }

    /** Jacob: resistance plus immunity to illusion-type effects. */
    private record MuggleIntuitionPassive(ResourceLocation id) implements Passive {
        @Override
        public void onRoundStart(ServerPlayer player, PlayerProfile profile) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,
                    ROUND_DURATION, 0, false, false, true));
        }

        @Override
        public void onTick(ServerPlayer player, PlayerProfile profile, long now) {
            if (now % 20 != 0) {
                return;
            }
            player.removeEffect(MobEffects.CONFUSION);
            player.removeEffect(MobEffects.BLINDNESS);
        }
    }
}
