package com.arcaneclash.classsystem;

import com.arcaneclash.ArcaneClash;
import com.arcaneclash.entity.NaginiEntity;
import com.arcaneclash.game.MatchManager;
import com.arcaneclash.game.PlayerProfile;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;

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
        PassiveRegistry.register(new BellatrixSilentCastingPassive(
                ArcaneClash.id("bellatrix_frenzy")));
        PassiveRegistry.register(new SnapePotionsPassive(
                ArcaneClash.id("snape_potions")));
        PassiveRegistry.register(new LuciusDuelingReflexPassive(
                ArcaneClash.id("lucius_dueling_reflex")));
        PassiveRegistry.register(new ArthurArtifactMasterPassive(
                ArcaneClash.id("artifact_master")));
        PassiveRegistry.register(new YujiFistPassive(
                ArcaneClash.id("yuji_fist")));
        PassiveRegistry.register(new NobaraResonancePassive(
                ArcaneClash.id("nobara_resonance")));
        PassiveRegistry.register(new NanamiRatioPassive(
                ArcaneClash.id("nanami_ratio")));
        PassiveRegistry.register(new MahitoSoulPassive(
                ArcaneClash.id("mahito_soul")));
        PassiveRegistry.register(new SukunaPressurePassive(
                ArcaneClash.id("sukuna_pressure")));
        PassiveRegistry.register(new MegumiShadowsPassive(
                ArcaneClash.id("megumi_shadows")));
        PassiveRegistry.register(new HanamiNaturePassive(
                ArcaneClash.id("hanami_nature")));
        PassiveRegistry.register(new TodoPartnerPassive(
                ArcaneClash.id("todo_partner")));
        PassiveRegistry.register(new DagonAquaticPassive(
                ArcaneClash.id("dagon_aquatic")));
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

    /** Bellatrix: silent casting grants a short burst of movement. */
    private record BellatrixSilentCastingPassive(ResourceLocation id) implements Passive {
        @Override
        public void onTick(ServerPlayer player, PlayerProfile profile, long now) {
            if (now - profile.lastSpellTick > 10) {
                return;
            }
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,
                    20, 0, false, false, true));
        }
    }

    /** Snape: potions lash back at melee attackers. */
    private record SnapePotionsPassive(ResourceLocation id) implements Passive {
        @Override
        public void onDamaged(ServerPlayer player, PlayerProfile profile,
                              DamageSource source, float amount, long now) {
            if (now < profile.passiveCooldownUntil) {
                return;
            }
            if (!(source.getEntity() instanceof LivingEntity attacker)) {
                return;
            }
            if (attacker.distanceToSqr(player) > 8.0 * 8.0) {
                return;
            }
            if (player.getRandom().nextFloat() > 0.5F) {
                return;
            }
            profile.passiveCooldownUntil = now + 160;
            attacker.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0));
        }
    }

    /** Lucius: a duelist's reflex sometimes reflects part of a hit. */
    private record LuciusDuelingReflexPassive(ResourceLocation id) implements Passive {
        @Override
        public void onDamaged(ServerPlayer player, PlayerProfile profile,
                              DamageSource source, float amount, long now) {
            if (now < profile.passiveCooldownUntil) {
                return;
            }
            if (!(source.getEntity() instanceof LivingEntity attacker)) {
                return;
            }
            if (player.getRandom().nextFloat() > 0.3F) {
                return;
            }
            profile.passiveCooldownUntil = now + 200;
            attacker.hurt(player.damageSources().indirectMagic(player, player), 2.0F);
        }
    }

    /** Arthur: reworked gear comes off cooldown faster. */
    private record ArthurArtifactMasterPassive(ResourceLocation id) implements Passive {
        @Override
        public double cooldownMultiplier() {
            return 0.85;
        }
    }

    /** Yuji: hardened fists occasionally land an extra point of damage. */
    private record YujiFistPassive(ResourceLocation id) implements Passive {
        @Override
        public void onHit(ServerPlayer attacker, PlayerProfile profile,
                          LivingEntity victim, DamageSource source, float amount, long now) {
            if (!source.is(DamageTypes.PLAYER_ATTACK)) {
                return;
            }
            if (attacker.getRandom().nextFloat() > 0.2F) {
                return;
            }
            victim.hurt(attacker.damageSources().generic(), 1.0F);
        }
    }

    /** Nobara: nails resonate with already-eroded targets. */
    private record NobaraResonancePassive(ResourceLocation id) implements Passive {
        @Override
        public void onHit(ServerPlayer attacker, PlayerProfile profile,
                          LivingEntity victim, DamageSource source, float amount, long now) {
            if (!victim.hasEffect(MobEffects.WITHER)) {
                return;
            }
            victim.hurt(attacker.damageSources().generic(), 2.0F);
        }
    }

    /** Nanami: melee strikes always find the 7:3 weak point. */
    private record NanamiRatioPassive(ResourceLocation id) implements Passive {
        @Override
        public void onHit(ServerPlayer attacker, PlayerProfile profile,
                          LivingEntity victim, DamageSource source, float amount, long now) {
            if (!source.is(DamageTypes.PLAYER_ATTACK)) {
                return;
            }
            victim.hurt(attacker.damageSources().generic(), 1.5F);
        }
    }

    /** Mahito: reshaping a soul in return for being hit. */
    private record MahitoSoulPassive(ResourceLocation id) implements Passive {
        @Override
        public void onDamaged(ServerPlayer player, PlayerProfile profile,
                              DamageSource source, float amount, long now) {
            if (now < profile.passiveCooldownUntil) {
                return;
            }
            if (!(source.getEntity() instanceof LivingEntity attacker)) {
                return;
            }
            if (player.getRandom().nextFloat() > 0.25F) {
                return;
            }
            profile.passiveCooldownUntil = now + 240;
            attacker.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60, 0));
            attacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0));
        }
    }

    /** Sukuna: pressure cuts shields, at the cost of his own flesh. */
    private record SukunaPressurePassive(ResourceLocation id) implements Passive {
        @Override
        public void onHit(ServerPlayer attacker, PlayerProfile profile,
                          LivingEntity victim, DamageSource source, float amount, long now) {
            if (!source.is(DamageTypes.PLAYER_ATTACK)) {
                return;
            }
            if (!(victim instanceof ServerPlayer other)) {
                return;
            }
            PlayerProfile otherProfile = MatchManager.INSTANCE.profile(other);
            if (otherProfile == null || otherProfile.shield <= 0.0) {
                return;
            }
            victim.hurt(attacker.damageSources().generic(), 2.0F);
            attacker.hurt(attacker.damageSources().generic(), 1.0F);
        }
    }

    /** Megumi: a shadow shikigami retaliates when he is struck. */
    private record MegumiShadowsPassive(ResourceLocation id) implements Passive {
        @Override
        public void onDamaged(ServerPlayer player, PlayerProfile profile,
                              DamageSource source, float amount, long now) {
            if (now < profile.passiveCooldownUntil) {
                return;
            }
            if (!(source.getEntity() instanceof LivingEntity attacker)) {
                return;
            }
            if (player.getRandom().nextFloat() > 0.3F) {
                return;
            }
            profile.passiveCooldownUntil = now + 200;
            attacker.hurt(player.damageSources().indirectMagic(player, player), 2.0F);
        }
    }

    /** Hanami: rooted in nature, slowly blooms back to health. */
    private record HanamiNaturePassive(ResourceLocation id) implements Passive {
        @Override
        public void onTick(ServerPlayer player, PlayerProfile profile, long now) {
            if (now % 40 != 0 || player.getHealth() >= player.getMaxHealth()) {
                return;
            }
            var below = player.serverLevel().getBlockState(player.blockPosition().below());
            if (below.is(Blocks.GRASS_BLOCK) || below.is(Blocks.DIRT)
                    || below.is(Blocks.MOSS_BLOCK) || below.is(BlockTags.LEAVES)) {
                player.heal(1.0F);
            }
        }
    }

    /** Todo: fights faster while a partner is nearby. */
    private record TodoPartnerPassive(ResourceLocation id) implements Passive {
        @Override
        public void onTick(ServerPlayer player, PlayerProfile profile, long now) {
            if (now % 20 != 0 || profile.team == null) {
                return;
            }
            for (ServerPlayer other : player.serverLevel().players()) {
                if (other == player) {
                    continue;
                }
                PlayerProfile otherProfile = MatchManager.INSTANCE.profile(other);
                if (otherProfile == null || otherProfile.team != profile.team) {
                    continue;
                }
                if (other.distanceToSqr(player) > 8.0 * 8.0) {
                    continue;
                }
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,
                        30, 0, false, false, true));
                return;
            }
        }
    }

    /** Dagon: the sea is his home ground. */
    private record DagonAquaticPassive(ResourceLocation id) implements Passive {
        @Override
        public void onTick(ServerPlayer player, PlayerProfile profile, long now) {
            if (now % 20 != 0 || !player.isInWater()) {
                return;
            }
            player.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE,
                    60, 0, false, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING,
                    60, 0, false, false, true));
        }
    }
}
