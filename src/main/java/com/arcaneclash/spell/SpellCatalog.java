package com.arcaneclash.spell;

import com.arcaneclash.ArcaneClash;
import com.arcaneclash.classsystem.PlayerClass;
import com.arcaneclash.entity.PlayerDummyEntity;
import com.arcaneclash.game.Faction;
import com.arcaneclash.game.MatchManager;
import com.arcaneclash.game.PlayerProfile;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The first spell pack. Eight abilities, two per Hogwarts class.
 */
public final class SpellCatalog {
    private static boolean initialized;

    private SpellCatalog() {
    }

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;

        register("stupefy", 30, 160, SpellCatalog::castStupefy);
        register("expelliarmus", 20, 120, SpellCatalog::castExpelliarmus);

        register("episkey", 35, 200, SpellCatalog::castEpiskey);
        register("protego", 25, 240, SpellCatalog::castProtego);

        register("incarcerous", 30, 240, SpellCatalog::castIncarcerous);
        register("incendio", 40, 280, SpellCatalog::castIncendio);

        register("apparition", 30, 300, SpellCatalog::castApparition);
        register("petrificus", 30, 280, SpellCatalog::castPetrificus);

        // Additional wizard universal spells.
        register("lumos", 10, 100, SpellCatalog::castLumos);
        register("nox", 20, 200, SpellCatalog::castNox);
        register("leviosa", 25, 240, SpellCatalog::castLeviosa);
        registerChanneled("reparo", 35, 300, 40, SpellCatalog::castReparo);
        register("alohomora", 10, 200, SpellCatalog::castAlohomora);
        register("finite_incantatem", 25, 400, SpellCatalog::castFiniteIncantatem);
        register("obstruction", 30, 300, SpellCatalog::castObstruction);

        // Death Eater black curses.
        SpellRegistry.register(new CrucioSpell());
        register("imperio", 50, 600, SpellCatalog::castImperio);
        register("sectumsempra", 30, 200, SpellCatalog::castSectumsempra);
        register("dark_mark", 20, 300, SpellCatalog::castDarkMark);
        register("bombarda", 40, 240, SpellCatalog::castBombarda);
        SpellRegistry.register(new AvadaKedavraSpell());

        // Placeholder house + Death Eater ultimates.
        registerUltimate("gryffindor_ultimate", 50, 600, 40, 8,
                SpellCatalog::castGryffindorUltimate);
        registerUltimate("slytherin_ultimate", 50, 600, 40, 8,
                SpellCatalog::castSlytherinUltimate);
        registerUltimate("ravenclaw_ultimate", 50, 620, 50, 10,
                SpellCatalog::castRavenclawUltimate);
        registerUltimate("hufflepuff_ultimate", 50, 620, 45, 10,
                SpellCatalog::castHufflepuffUltimate);
        registerUltimate("voldemort_ultimate", 60, 700, 40, 8,
                SpellCatalog::castVoldemortUltimate);
        registerUltimate("bellatrix_ultimate", 50, 650, 40, 8,
                SpellCatalog::castBellatrixUltimate);
        registerUltimate("expecto_patronum", 55, 700, 40, 8,
                SpellCatalog::castExpectoPatronum);
        registerUltimate("cedric_ultimate", 55, 650, 40, 8,
                SpellCatalog::castCedricUltimate);
        registerUltimate("luna_ultimate", 55, 650, 40, 10,
                SpellCatalog::castLunaUltimate);
        registerUltimate("snape_ultimate", 55, 650, 40, 8,
                SpellCatalog::castSnapeUltimate);
        registerUltimate("bellatrix_barrage", 55, 650, 40, 12,
                SpellCatalog::castBellatrixBarrage);
        registerUltimate("lucius_ultimate", 55, 650, 40, 8,
                SpellCatalog::castLuciusUltimate);
        registerUltimate("barty_ultimate", 55, 650, 40, 10,
                SpellCatalog::castBartyUltimate);
        registerUltimate("yuji_ultimate", 50, 600, 40, 6,
                SpellCatalog::castYujiUltimate);
        registerUltimate("nobara_ultimate", 50, 650, 40, 10,
                SpellCatalog::castNobaraUltimate);
        registerUltimate("nanami_ultimate", 50, 650, 40, 8,
                SpellCatalog::castNanamiUltimate);
        registerUltimate("mahito_ultimate", 50, 700, 40, 8,
                SpellCatalog::castMahitoUltimate);
        registerUltimate("sukuna_ultimate", 60, 4800, 40, 12,
                SpellCatalog::castSukunaUltimate);

        // Jujutsu universal technique pool (characters are added later).
        register("cursed_energy_reinforcement", 20, 300,
                SpellCatalog::castCursedEnergyReinforcement);
        register("cursed_energy_discharge", 8, 40,
                SpellCatalog::castCursedEnergyDischarge);
        register("reverse_cursed_technique", 40, 400,
                SpellCatalog::castReverseCursedTechnique);
        register("simple_domain", 30, 400, SpellCatalog::castSimpleDomain);

        // Passive reference entry: shown in the jujutsu pool but never equippable.
        SpellRegistry.register(new BlackFlashSpell());

        SpellPoolRegistry.register(new SpellPool(ArcaneClash.id("wizard"), Faction.WIZARD, List.of(
                ArcaneClash.id("stupefy"),
                ArcaneClash.id("expelliarmus"),
                ArcaneClash.id("episkey"),
                ArcaneClash.id("protego"),
                ArcaneClash.id("incarcerous"),
                ArcaneClash.id("incendio"),
                ArcaneClash.id("apparition"),
                ArcaneClash.id("petrificus"),
                ArcaneClash.id("lumos"),
                ArcaneClash.id("nox"),
                ArcaneClash.id("leviosa"),
                ArcaneClash.id("reparo"),
                ArcaneClash.id("alohomora"),
                ArcaneClash.id("finite_incantatem"),
                ArcaneClash.id("obstruction")
        )));
        SpellPoolRegistry.register(new SpellPool(ArcaneClash.id("death_eater"),
                Faction.DEATH_EATER, List.of(
                ArcaneClash.id("crucio"),
                ArcaneClash.id("imperio"),
                ArcaneClash.id("sectumsempra"),
                ArcaneClash.id("dark_mark"),
                ArcaneClash.id("bombarda")
        )));
        SpellPoolRegistry.register(new SpellPool(ArcaneClash.id("jujutsu"),
                Faction.JUJUTSU, List.of(
                ArcaneClash.id("cursed_energy_reinforcement"),
                ArcaneClash.id("cursed_energy_discharge"),
                ArcaneClash.id("reverse_cursed_technique"),
                ArcaneClash.id("simple_domain"),
                ArcaneClash.id("black_flash")
        )));

        // Ancient magic is a separate school that wizards can unlock during a
        // match. The actual ancient spells are still to be designed; keeping
        // the pool registered means the unlock schedule works as soon as they
        // are added here.
        SpellPoolRegistry.registerExtra(new SpellPool(ArcaneClash.id("ancient"),
                Faction.WIZARD, List.of()));
    }

    private static void register(String path, int manaCost, int cooldownTicks, SpellEffect effect) {
        ResourceLocation id = ArcaneClash.id(path);
        SpellRegistry.register(new SimpleSpell(id, manaCost, cooldownTicks,
                SpellKind.REGULAR, 0, false, 0, false, effect));
    }

    private static void registerChanneled(String path, int manaCost, int cooldownTicks,
                                          int channelTicks, SpellEffect effect) {
        ResourceLocation id = ArcaneClash.id(path);
        SpellRegistry.register(new SimpleSpell(id, manaCost, cooldownTicks,
                SpellKind.REGULAR, channelTicks, false, 0, true, effect));
    }

    private static void registerUltimate(String path, int manaCost, int cooldownTicks,
                                         int channelTicks, int radius, SpellEffect effect) {
        ResourceLocation id = ArcaneClash.id(path);
        SpellRegistry.register(new SimpleSpell(id, manaCost, cooldownTicks,
                SpellKind.ULTIMATE, channelTicks, false, radius, false, effect));
    }

    // ------------------------------------------------------------------
    // Auror
    // ------------------------------------------------------------------

    private static void castStupefy(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.0F, 1.3F);

        LivingEntity target = SpellTargeting.raycastEntity(caster, 24.0);
        Vec3 end = target != null
                ? SpellTargeting.centerOf(target)
                : SpellTargeting.aimEnd(caster, 24.0);
        SpellTargeting.spawnBeam(level, caster.getEyePosition(), end, ParticleTypes.CRIT, 30);
        SpellVfx.beam(caster, end, SpellVfx.GOLD);

        if (target == null || SpellTargeting.isAlly(caster, target)) {
            return;
        }

        Vec3 center = SpellTargeting.centerOf(target);
        SpellVfx.impact(level, center, 1.15, SpellVfx.GOLD, 13);
        level.sendParticles(ParticleTypes.CRIT, center.x, center.y, center.z,
                28, 0.5, 0.6, 0.5, 0.12);

        target.hurt(level.damageSources().indirectMagic(caster, caster), 6.0F);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 6));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
    }

    private static void castExpelliarmus(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.9F, 1.6F);

        LivingEntity target = SpellTargeting.raycastEntity(caster, 18.0);
        Vec3 end = target != null
                ? SpellTargeting.centerOf(target)
                : SpellTargeting.aimEnd(caster, 18.0);
        SpellTargeting.spawnBeam(level, caster.getEyePosition(), end,
                ParticleTypes.ELECTRIC_SPARK, 24);
        SpellVfx.beam(caster, end, SpellVfx.RED);

        if (target == null || SpellTargeting.isAlly(caster, target)) {
            return;
        }

        SpellVfx.impact(level, SpellTargeting.centerOf(target), 1.0, SpellVfx.RED, 13);

        if (target instanceof ServerPlayer victim) {
            MatchManager.INSTANCE.interruptChannel(victim,
                    Component.translatable("game.arcane_clash.disarmed"));
        }

        Vec3 away = target.position().subtract(caster.position());
        target.knockback(0.8, away.x, away.z);
        target.hurt(level.damageSources().indirectMagic(caster, caster), 3.0F);
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1));

        level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(),
                24, 0.4, 0.4, 0.4, 0.15);
    }

    // ------------------------------------------------------------------
    // Healer
    // ------------------------------------------------------------------

    private static void castEpiskey(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        ServerPlayer ally = SpellTargeting.nearestAlly(caster, 12.0);
        ally.heal(10.0F);
        ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 1));

        if (ally != caster) {
            SpellTargeting.spawnBeam(level, caster.getEyePosition(),
                    SpellTargeting.centerOf(ally), ParticleTypes.HEART, 18);
            SpellVfx.beam(caster, SpellTargeting.centerOf(ally), SpellVfx.GREEN);
        }
        SpellVfx.aura(ally, SpellVfx.GREEN);
        level.sendParticles(ParticleTypes.HEART,
                ally.getX(), ally.getY() + ally.getBbHeight() * 0.7, ally.getZ(),
                16, 0.5, 0.5, 0.5, 0.06);
        level.playSound(null, ally.getX(), ally.getY(), ally.getZ(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.6F);
    }

    private static void castProtego(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        long now = level.getGameTime();
        if (now < profile.shieldBreakUntil) {
            caster.displayClientMessage(Component.translatable(
                    "spell.arcane_clash.protego.broken",
                    String.format(java.util.Locale.ROOT, "%.1f",
                            (profile.shieldBreakUntil - now) / 20.0)), true);
            return;
        }
        profile.shield = 10.0;
        profile.shieldExpireTick = now + 200;
        caster.setAbsorptionAmount(0.0F);
        SpellVfx.shield(caster, SpellVfx.GOLD, 32);

        for (int i = 0; i < 28; i++) {
            double angle = i * Math.PI * 2.0 / 28.0;
            double x = caster.getX() + Math.cos(angle) * 1.2;
            double z = caster.getZ() + Math.sin(angle) * 1.2;
            level.sendParticles(ParticleTypes.ENCHANT, x, caster.getY() + 1.0, z,
                    1, 0.0, 0.15, 0.0, 0.0);
        }
        level.sendParticles(ParticleTypes.END_ROD,
                caster.getX(), caster.getY() + 1.0, caster.getZ(),
                12, 0.5, 0.9, 0.5, 0.02);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8F, 1.4F);
    }

    // ------------------------------------------------------------------
    // Charms master
    // ------------------------------------------------------------------

    private static void castIncarcerous(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.0F, 0.8F);

        LivingEntity target = SpellTargeting.raycastEntity(caster, 18.0);
        Vec3 end = target != null
                ? SpellTargeting.centerOf(target)
                : SpellTargeting.aimEnd(caster, 18.0);
        SpellTargeting.spawnBeam(level, caster.getEyePosition(), end, ParticleTypes.SMOKE, 26);
        SpellVfx.beam(caster, end, SpellVfx.PURPLE);

        if (target == null || SpellTargeting.isAlly(caster, target)) {
            return;
        }

        SpellVfx.rune(caster, target, SpellVfx.PURPLE);
        SpellVfx.impact(level, SpellTargeting.centerOf(target), 1.2, SpellVfx.PURPLE, 14);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 6));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 70, 2));
        target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 70, 2));

        level.sendParticles(ParticleTypes.SMOKE,
                target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                36, 0.5, 0.6, 0.5, 0.02);
    }

    private static void castIncendio(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        LivingEntity target = SpellTargeting.raycastEntity(caster, 20.0);
        Vec3 end = target != null
                ? SpellTargeting.centerOf(target)
                : SpellTargeting.aimEnd(caster, 20.0);
        SpellTargeting.spawnBeam(level, caster.getEyePosition(), end, ParticleTypes.FLAME, 30);
        SpellVfx.beam(caster, end, SpellVfx.FIRE);
        SpellVfx.impact(level, end, 1.9, SpellVfx.FIRE, 14);
        SpellVfx.ring(level, end, 2.2, SpellVfx.FIRE, 18);

        if (target != null && !SpellTargeting.isAlly(caster, target)) {
            target.hurt(level.damageSources().indirectMagic(caster, caster), 6.0F);
            target.igniteForSeconds(4.0F);
            level.sendParticles(ParticleTypes.FLAME,
                    target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(),
                    36, 0.5, 0.7, 0.5, 0.1);
        }

        BlockPos ground = BlockPos.containing(end);
        if (!level.getBlockState(ground).isAir()
                && level.getBlockState(ground.above()).isAir()) {
            ground = ground.above();
        }
        if (level.getBlockState(ground).isAir()
                && !level.getBlockState(ground.below()).isAir()) {
            level.setBlockAndUpdate(ground, Blocks.FIRE.defaultBlockState());
        }

        level.sendParticles(ParticleTypes.FLAME,
                end.x, end.y + 0.5, end.z, 30, 0.6, 0.5, 0.6, 0.08);
        level.playSound(null, end.x, end.y, end.z,
                SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.2F, 0.8F);
    }

    // ------------------------------------------------------------------
    // Transfigurer
    // ------------------------------------------------------------------

    private static void castApparition(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        Vec3 direction = caster.getViewVector(1.0F);
        Vec3 origin = caster.position();

        if (!SpellTargeting.safeTeleport(caster, caster.position(), direction, 14.0)) {
            caster.displayClientMessage(Component.translatable("spell.arcane_clash.apparition.blocked")
                    .withStyle(ChatFormatting.RED), false);
            return;
        }

        SpellVfx.ring(level, origin, 1.5, SpellVfx.PURPLE, 16);
        SpellVfx.ring(level, caster.position(), 1.5, SpellVfx.PURPLE, 16);
        SpellVfx.pillar(level, caster.position(), 0.8, 2.2, SpellVfx.PURPLE, 14);
        level.sendParticles(ParticleTypes.PORTAL,
                origin.x, origin.y + 1.0, origin.z, 30, 0.4, 0.7, 0.4, 0.1);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9F, 1.2F);
    }

    private static void castPetrificus(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.8F, 1.5F);

        LivingEntity target = SpellTargeting.raycastEntity(caster, 16.0);
        Vec3 end = target != null
                ? SpellTargeting.centerOf(target)
                : SpellTargeting.aimEnd(caster, 16.0);
        SpellTargeting.spawnBeam(level, caster.getEyePosition(), end, ParticleTypes.ENCHANT, 24);
        SpellVfx.beam(caster, end, SpellVfx.CYAN);

        if (target == null || SpellTargeting.isAlly(caster, target)) {
            return;
        }

        SpellVfx.rune(caster, target, SpellVfx.CYAN);
        target.hurt(level.damageSources().indirectMagic(caster, caster), 2.0F);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 6));
        target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 70, 0));

        level.sendParticles(ParticleTypes.ENCHANT,
                target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                36, 0.5, 0.6, 0.5, 0.3);
    }

    // ------------------------------------------------------------------
    // Placeholder ultimates
    // ------------------------------------------------------------------

    private static void castGryffindorUltimate(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        SpellVfx.ring(level, caster.position(), 8.0, SpellVfx.FIRE, 28);
        SpellVfx.pillar(level, caster.position(), 1.5, 4.0, SpellVfx.FIRE, 24);
        for (LivingEntity enemy : enemiesInRadius(caster, 8.0)) {
            enemy.hurt(level.damageSources().indirectMagic(caster, caster), 10.0F);
            enemy.igniteForSeconds(5.0F);
            SpellVfx.impact(level, SpellTargeting.centerOf(enemy), 1.4, SpellVfx.FIRE, 14);
            level.sendParticles(ParticleTypes.FLAME,
                    enemy.getX(), enemy.getY() + 1.0, enemy.getZ(),
                    30, 0.5, 0.8, 0.5, 0.1);
        }
        spawnRing(level, caster, 8.0, ParticleTypes.FLAME);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.5F, 0.6F);
    }

    private static void castSlytherinUltimate(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        SpellVfx.domain(level, caster.position(), 8.0, SpellVfx.GREEN, 38);
        SpellVfx.ring(level, caster.position(), 8.0, SpellVfx.GREEN, 28);
        for (LivingEntity enemy : enemiesInRadius(caster, 8.0)) {
            enemy.hurt(level.damageSources().indirectMagic(caster, caster), 6.0F);
            enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 4));
            enemy.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
            enemy.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0));
        }
        spawnRing(level, caster, 8.0, ParticleTypes.WITCH);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.4F, 0.6F);
    }

    private static void castRavenclawUltimate(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        SpellVfx.domain(level, caster.position(), 10.0, SpellVfx.BLUE, 44);
        SpellVfx.ring(level, caster.position(), 10.0, SpellVfx.CYAN, 30);
        for (LivingEntity enemy : enemiesInRadius(caster, 10.0)) {
            enemy.hurt(level.damageSources().indirectMagic(caster, caster), 8.0F);
            enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
            SpellVfx.impact(level, SpellTargeting.centerOf(enemy), 1.1, SpellVfx.CYAN, 14);
        }
        spawnRing(level, caster, 10.0, ParticleTypes.ENCHANT);
        level.sendParticles(ParticleTypes.END_ROD,
                caster.getX(), caster.getY() + 1.0, caster.getZ(),
                30, 0.5, 1.0, 0.5, 0.05);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5F, 0.8F);
    }

    private static void castHufflepuffUltimate(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        SpellVfx.domain(level, caster.position(), 10.0, SpellVfx.HOLY, 44);
        SpellVfx.ring(level, caster.position(), 10.0, SpellVfx.HOLY, 30);
        for (ServerPlayer ally : playersInRadius(caster, 10.0, true)) {
            ally.heal(12.0F);
            ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 1));
            SpellVfx.aura(ally, SpellVfx.GREEN, 26);
            ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 1));
            level.sendParticles(ParticleTypes.HEART,
                    ally.getX(), ally.getY() + ally.getBbHeight() * 0.7, ally.getZ(),
                    16, 0.5, 0.5, 0.5, 0.05);
        }
        spawnRing(level, caster, 10.0, ParticleTypes.ENCHANT);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.2F);
    }

    private static void castExpectoPatronum(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        Vec3 start = caster.getEyePosition();
        Vec3 direction = caster.getViewVector(1.0F).normalize();
        Vec3 end = start.add(direction.scale(24.0));

        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.6F, 0.7F);
        SpellVfx.beam(caster, end, SpellVfx.HOLY, 16);
        SpellVfx.pillar(level, caster.position(), 1.6, 4.5, SpellVfx.HOLY, 32);
        SpellVfx.patronus(caster, SpellVfx.HOLY);
        SpellTargeting.spawnBeam(level, start, end, ParticleTypes.END_ROD, 72);
        SpellTargeting.spawnBeam(level, start, end, ParticleTypes.ELECTRIC_SPARK, 36);
        for (int i = 0; i < 24; i++) {
            Vec3 point = start.add(direction.scale(i));
            level.sendParticles(ParticleTypes.CLOUD,
                    point.x, point.y, point.z, 2, 0.2, 0.2, 0.2, 0.01);
        }

        // The patronus dispels curse-type debuffs from the caster and allies.
        List<ServerPlayer> allies = playersInRadius(caster, 10.0, true);
        if (allies.isEmpty()) {
            dispelCurses(caster);
        } else {
            for (ServerPlayer ally : allies) {
                dispelCurses(ally);
            }
        }

        for (LivingEntity target : entitiesAlongLine(caster, start, end, 2.5)) {
            if (SpellTargeting.isAlly(caster, target)) {
                continue;
            }
            boolean deathEater = isDeathEater(target);
            float damage = deathEater ? 21.0F : 14.0F;
            target.hurt(level.damageSources().indirectMagic(caster, caster), damage);

            Vec3 away = target.position().subtract(caster.position());
            Vec3 horizontal = new Vec3(away.x, 0.0, away.z);
            horizontal = horizontal.lengthSqr() < 1.0E-4 ? direction : horizontal.normalize();
            target.knockback(deathEater ? 1.8 : 1.0, horizontal.x, horizontal.z);

            level.sendParticles(ParticleTypes.END_ROD,
                    target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(),
                    30, 0.4, 0.5, 0.4, 0.1);
        }
        spawnRing(level, caster, 4.0, ParticleTypes.END_ROD);
    }

    private static void castCedricUltimate(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        SpellVfx.domain(level, caster.position(), 8.0, SpellVfx.WATER, 42);
        SpellVfx.ring(level, caster.position(), 8.0, SpellVfx.WATER, 28);
        for (ServerPlayer ally : playersInRadius(caster, 8.0, true)) {
            ally.heal(6.0F);
            ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
            SpellVfx.aura(ally, SpellVfx.WATER, 24);
            ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 0));
            level.sendParticles(ParticleTypes.SPLASH,
                    ally.getX(), ally.getY() + 1.0, ally.getZ(),
                    18, 0.4, 0.5, 0.4, 0.05);
        }
        for (LivingEntity enemy : enemiesInRadius(caster, 8.0)) {
            enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
            enemy.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
            level.sendParticles(ParticleTypes.SPLASH,
                    enemy.getX(), enemy.getY() + 0.8, enemy.getZ(),
                    20, 0.4, 0.5, 0.4, 0.05);
        }
        spawnRing(level, caster, 8.0, ParticleTypes.SPLASH);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.4F, 0.8F);
    }

    private static void castLunaUltimate(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        SpellVfx.domain(level, caster.position(), 10.0, SpellVfx.MIST, 46);
        SpellVfx.ring(level, caster.position(), 10.0, SpellVfx.MIST, 30);
        for (LivingEntity enemy : enemiesInRadius(caster, 10.0)) {
            enemy.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 140, 0));
            enemy.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
            enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
            level.sendParticles(ParticleTypes.CLOUD,
                    enemy.getX(), enemy.getY() + 0.8, enemy.getZ(),
                    24, 0.5, 0.5, 0.5, 0.02);
        }
        spawnRing(level, caster, 10.0, ParticleTypes.CLOUD);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.4F, 0.7F);
    }

    private static void castSnapeUltimate(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        SpellVfx.domain(level, caster.position(), 8.0, SpellVfx.POISON, 40);
        SpellVfx.ring(level, caster.position(), 8.0, SpellVfx.POISON, 28);
        for (LivingEntity enemy : enemiesInRadius(caster, 8.0)) {
            enemy.hurt(level.damageSources().indirectMagic(caster, caster), 3.0F);
            enemy.addEffect(new MobEffectInstance(MobEffects.POISON, 140, 1));
            enemy.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 0));
            enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
            enemy.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
            level.sendParticles(ParticleTypes.WITCH,
                    enemy.getX(), enemy.getY() + 0.8, enemy.getZ(),
                    24, 0.4, 0.5, 0.4, 0.03);
        }
        spawnRing(level, caster, 8.0, ParticleTypes.WITCH);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.4F, 0.6F);
    }

    private static void castBellatrixBarrage(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        SpellVfx.ring(level, caster.position(), 12.0, SpellVfx.RED, 30);
        for (LivingEntity enemy : enemiesInRadius(caster, 12.0)) {
            for (int hit = 0; hit < 5; hit++) {
                enemy.invulnerableTime = 0;
                enemy.hurt(level.damageSources().indirectMagic(caster, caster), 3.5F);
                if (hit == 2) {
                    SpellVfx.impact(level, SpellTargeting.centerOf(enemy), 1.0, SpellVfx.SOUL, 12);
                }
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                        enemy.getX(), enemy.getY() + 0.8, enemy.getZ(),
                        10, 0.3, 0.4, 0.3, 0.05);
            }
            enemy.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
        }
        spawnRing(level, caster, 12.0, ParticleTypes.SOUL_FIRE_FLAME);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.6F, 0.5F);
    }

    private static void castLuciusUltimate(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        SpellVfx.domain(level, caster.position(), 8.0, SpellVfx.SHADOW, 40);
        SpellVfx.serpent(level, caster.position(), 1.0, SpellVfx.SHADOW, 46);
        SpellVfx.ring(level, caster.position(), 8.0, SpellVfx.SHADOW, 28);
        for (LivingEntity enemy : enemiesInRadius(caster, 8.0)) {
            enemy.hurt(level.damageSources().indirectMagic(caster, caster), 2.0F);
            enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 140, 2));
            enemy.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
            level.sendParticles(ParticleTypes.WITCH,
                    enemy.getX(), enemy.getY() + 0.8, enemy.getZ(),
                    24, 0.5, 0.6, 0.5, 0.04);
        }
        spawnRing(level, caster, 8.0, ParticleTypes.WITCH);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.4F, 0.6F);
    }

    private static void castBartyUltimate(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        LivingEntity target = SpellTargeting.raycastEntity(caster, 20.0);
        Vec3 end = target != null
                ? SpellTargeting.centerOf(target)
                : SpellTargeting.aimEnd(caster, 20.0);
        SpellTargeting.spawnBeam(level, caster.getEyePosition(), end,
                ParticleTypes.SOUL_FIRE_FLAME, 32);
        SpellVfx.beam(caster, end, SpellVfx.PURPLE, 13);
        if (target != null && !SpellTargeting.isAlly(caster, target)) {
            SpellVfx.impact(level, end, 1.4, SpellVfx.PURPLE, 14);
            target.hurt(level.damageSources().indirectMagic(caster, caster), 12.0F);
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                    target.getX(), target.getY() + 0.8, target.getZ(),
                    30, 0.5, 0.6, 0.5, 0.05);
        }
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.4F, 0.7F);
    }

    private static final int MASTER_BLACK_FLASH_HITS = 8;
    private static final float MASTER_BLACK_FLASH_CHANCE = 0.25F;
    /** Master of Black Flash can only trigger once per 60 seconds. */
    private static final int MASTER_BLACK_FLASH_COOLDOWN_TICKS = 1200;

    /**
     * Yuji's ultimate is a buff: the next melee attack is guaranteed Black
     * Flash. A 25% roll can trigger "Master of Black Flash" (only when its
     * own cooldown is ready), extending that to the next eight melee attacks.
     */
    private static void castYujiUltimate(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        long now = level.getGameTime();
        boolean master = now >= profile.masterBlackFlashCooldownUntil
                && caster.getRandom().nextFloat() < MASTER_BLACK_FLASH_CHANCE;
        profile.blackFlashCharges = master ? MASTER_BLACK_FLASH_HITS : 1;

        if (master) {
            profile.masterBlackFlashCooldownUntil =
                    now + MASTER_BLACK_FLASH_COOLDOWN_TICKS;
            if (caster.getServer() != null) {
                caster.getServer().getPlayerList().broadcastSystemMessage(
                        Component.translatable("game.arcane_clash.master_of_black_flash",
                                caster.getName()).withStyle(ChatFormatting.GOLD), false);
            }
        }

        Vec3 base = caster.position();
        SpellVfx.aura(caster, SpellVfx.CRIMSON, master ? 34 : 26);
        SpellVfx.ring(level, caster.position(), master ? 4.0 : 3.0, SpellVfx.CRIMSON, 24);
        if (master) {
            SpellVfx.pillar(level, caster.position(), 1.4, 4.5, SpellVfx.SOUL, 30);
        }
        level.sendParticles(new DustParticleOptions(
                        new Vector3f(0.55F, 0.02F, 0.03F), 1.6F),
                base.x, base.y + 1.0, base.z,
                master ? 60 : 32, 0.7, 0.9, 0.7, 0.12);
        spawnRing(level, caster, master ? 6.0 : 4.0, ParticleTypes.ELECTRIC_SPARK);
        if (master) {
            for (int i = 0; i < 16; i++) {
                double angle = Math.PI * 2.0 * i / 16.0;
                level.sendParticles(ParticleTypes.END_ROD,
                        caster.getX() + Math.cos(angle) * 2.2, caster.getY() + 1.0,
                        caster.getZ() + Math.sin(angle) * 2.2,
                        1, 0.0, 0.08, 0.0, 0.0);
            }
        }
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.6F, 0.5F);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 0.6F);
    }

    private static void castNobaraUltimate(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        SpellVfx.ring(level, caster.position(), 10.0, SpellVfx.VIOLET, 30);
        SpellVfx.pillar(level, caster.position(), 1.6, 3.5, SpellVfx.VIOLET, 26);
        SpellVfx.nails(caster, caster.position().add(caster.getLookAngle().scale(3.0))
                .add(0.0, 1.0, 0.0), 1.35, SpellVfx.VIOLET, 42);
        for (LivingEntity enemy : enemiesInRadius(caster, 10.0)) {
            enemy.hurt(level.damageSources().indirectMagic(caster, caster), 14.0F);
            enemy.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0));
            SpellVfx.impact(level, SpellTargeting.centerOf(enemy), 1.3, SpellVfx.VIOLET, 14);
            level.sendParticles(ParticleTypes.WITCH,
                    enemy.getX(), enemy.getY() + 0.8, enemy.getZ(),
                    28, 0.5, 0.6, 0.5, 0.06);
        }
        spawnRing(level, caster, 10.0, ParticleTypes.WITCH);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.5F, 0.7F);
    }

    private static void castNanamiUltimate(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        SpellVfx.ring(level, caster.position(), 8.0, SpellVfx.CRIMSON, 26);
        for (LivingEntity enemy : enemiesInRadius(caster, 8.0)) {
            enemy.hurt(level.damageSources().indirectMagic(caster, caster), 12.0F);
            enemy.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1));
            SpellVfx.impact(level, SpellTargeting.centerOf(enemy), 1.2, SpellVfx.CRIMSON, 14);
            SpellVfx.ratioSlash(caster, SpellTargeting.centerOf(enemy), 1.25,
                    SpellVfx.CRIMSON, 32);
            level.sendParticles(ParticleTypes.CRIT,
                    enemy.getX(), enemy.getY() + 0.8, enemy.getZ(),
                    24, 0.4, 0.5, 0.4, 0.1);
        }
        spawnRing(level, caster, 8.0, ParticleTypes.CRIT);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.4F, 0.7F);
    }

    private static void castMahitoUltimate(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        var random = caster.getRandom();
        SpellVfx.domain(level, caster.position(), 8.0, SpellVfx.VIOLET, 44);
        SpellVfx.hands(level, caster.position().add(caster.getLookAngle().scale(3.0)),
                1.25, SpellVfx.VIOLET, 50);
        SpellVfx.ring(level, caster.position(), 8.0, SpellVfx.VIOLET, 30);
        for (LivingEntity enemy : enemiesInRadius(caster, 8.0)) {
            enemy.hurt(level.damageSources().indirectMagic(caster, caster), 2.0F);
            switch (random.nextInt(3)) {
                case 0 -> enemy.addEffect(new MobEffectInstance(
                        MobEffects.MOVEMENT_SLOWDOWN, 120, 2));
                case 1 -> {
                    enemy.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
                    enemy.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0));
                }
                default -> enemy.addEffect(new MobEffectInstance(
                        MobEffects.CONFUSION, 140, 0));
            }
            level.sendParticles(ParticleTypes.SOUL,
                    enemy.getX(), enemy.getY() + 0.8, enemy.getZ(),
                    24, 0.4, 0.5, 0.4, 0.03);
        }
        spawnRing(level, caster, 8.0, ParticleTypes.SOUL);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.4F, 0.6F);
    }

    private static void castSukunaUltimate(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        SpellVfx.domain(level, caster.position(), 12.0, SpellVfx.CRIMSON, 54);
        SpellVfx.shrine(level,
                caster.position().add(caster.getLookAngle().scale(3.0)),
                caster.getYRot(), 1.3, SpellVfx.CRIMSON, 58);
        SpellVfx.ring(level, caster.position(), 12.0, SpellVfx.SOUL, 34);
        for (LivingEntity entity : allEntitiesInRadius(caster, 12.0)) {
            entity.hurt(level.damageSources().indirectMagic(caster, caster), 8.0F);
            SpellVfx.impact(level, SpellTargeting.centerOf(entity), 1.4, SpellVfx.SOUL, 14);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                    entity.getX(), entity.getY() + 0.8, entity.getZ(),
                    18, 0.4, 0.5, 0.4, 0.06);
        }
        spawnRing(level, caster, 12.0, ParticleTypes.SOUL_FIRE_FLAME);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.8F, 0.4F);
    }

    private static List<LivingEntity> allEntitiesInRadius(ServerPlayer caster, double radius) {
        ServerLevel level = caster.serverLevel();
        List<LivingEntity> result = new ArrayList<>();
        double radiusSquared = radius * radius;
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class,
                caster.getBoundingBox().inflate(radius),
                entity -> entity.isAlive() && !entity.isSpectator())) {
            if (entity.position().distanceToSqr(caster.position()) <= radiusSquared) {
                result.add(entity);
            }
        }
        return result;
    }

    private static void dispelCurses(ServerPlayer player) {
        for (var effect : List.of(
                MobEffects.MOVEMENT_SLOWDOWN, MobEffects.WEAKNESS, MobEffects.BLINDNESS,
                MobEffects.POISON, MobEffects.WITHER, MobEffects.DARKNESS,
                MobEffects.BAD_OMEN, MobEffects.HUNGER, MobEffects.DIG_SLOWDOWN,
                MobEffects.CONFUSION, MobEffects.GLOWING)) {
            player.removeEffect(effect);
        }
    }

    private static List<LivingEntity> entitiesAlongLine(ServerPlayer caster,
                                                        Vec3 start, Vec3 end,
                                                        double radius) {
        ServerLevel level = caster.serverLevel();
        AABB box = new AABB(
                Math.min(start.x, end.x) - radius,
                Math.min(start.y, end.y) - radius,
                Math.min(start.z, end.z) - radius,
                Math.max(start.x, end.x) + radius,
                Math.max(start.y, end.y) + radius,
                Math.max(start.z, end.z) + radius
        );
        List<LivingEntity> result = new ArrayList<>();
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box,
                entity -> entity.isAlive() && !entity.isSpectator()
                        && !SpellTargeting.isAlly(caster, entity))) {
            if (distanceToSegment(SpellTargeting.centerOf(entity), start, end) <= radius) {
                result.add(entity);
            }
        }
        return result;
    }

    private static double distanceToSegment(Vec3 point, Vec3 start, Vec3 end) {
        Vec3 segment = end.subtract(start);
        double lengthSqr = segment.lengthSqr();
        if (lengthSqr <= 1.0E-6) {
            return point.distanceTo(start);
        }
        double t = net.minecraft.util.Mth.clamp(
                point.subtract(start).dot(segment) / lengthSqr, 0.0, 1.0);
        return point.distanceTo(start.add(segment.scale(t)));
    }

    private static boolean isDeathEater(LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player)) {
            return false;
        }
        PlayerProfile targetProfile = MatchManager.INSTANCE.profile(player);
        return targetProfile != null
                && targetProfile.playerClass() != null
                && targetProfile.playerClass().faction() == Faction.DEATH_EATER;
    }

    private static List<LivingEntity> enemiesInRadius(ServerPlayer caster, double radius) {
        PlayerProfile own = MatchManager.INSTANCE.profile(caster);
        List<LivingEntity> result = new ArrayList<>();
        if (own == null || own.team == null || caster.getServer() == null) {
            return result;
        }

        ServerLevel level = caster.serverLevel();
        double radiusSquared = radius * radius;
        for (PlayerProfile candidate : MatchManager.INSTANCE.participants()) {
            if (!candidate.alive || candidate.team == null || candidate.team == own.team) {
                continue;
            }
            ServerPlayer player = caster.getServer().getPlayerList().getPlayer(candidate.uuid);
            if (player == null || player.level() != level) {
                continue;
            }
            if (player.position().distanceToSqr(caster.position()) <= radiusSquared) {
                result.add(player);
            }
        }
        for (PlayerDummyEntity dummy : level.getEntitiesOfClass(PlayerDummyEntity.class,
                caster.getBoundingBox().inflate(radius))) {
            if (dummy.isAlive() && dummy.position().distanceToSqr(caster.position()) <= radiusSquared) {
                result.add(dummy);
            }
        }
        return result;
    }

    private static List<LivingEntity> enemiesAround(ServerPlayer caster, Vec3 center, double radius) {
        ServerLevel level = caster.serverLevel();
        AABB box = new AABB(
                center.x - radius, center.y - radius, center.z - radius,
                center.x + radius, center.y + radius, center.z + radius
        );
        double radiusSquared = radius * radius;
        List<LivingEntity> result = new ArrayList<>();
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box,
                entity -> entity.isAlive() && !entity.isSpectator()
                        && !SpellTargeting.isAlly(caster, entity))) {
            if (entity.position().distanceToSqr(center) <= radiusSquared) {
                result.add(entity);
            }
        }
        return result;
    }

    private static List<LivingEntity> blastTargets(ServerPlayer caster, Vec3 center, double radius) {
        ServerLevel level = caster.serverLevel();
        AABB box = new AABB(
                center.x - radius, center.y - radius, center.z - radius,
                center.x + radius, center.y + radius, center.z + radius
        );
        double radiusSquared = radius * radius;
        List<LivingEntity> result = new ArrayList<>();
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box,
                entity -> entity.isAlive() && !entity.isSpectator()
                        && (entity == caster || !SpellTargeting.isAlly(caster, entity)))) {
            if (entity.position().distanceToSqr(center) <= radiusSquared) {
                result.add(entity);
            }
        }
        return result;
    }

    private static List<ServerPlayer> playersInRadius(ServerPlayer caster, double radius, boolean allies) {
        PlayerProfile own = MatchManager.INSTANCE.profile(caster);
        if (own == null || own.team == null || caster.getServer() == null) {
            return List.of();
        }

        List<ServerPlayer> result = new ArrayList<>();
        double radiusSquared = radius * radius;
        for (PlayerProfile candidate : MatchManager.INSTANCE.participants()) {
            if (!candidate.alive || candidate.team == null) {
                continue;
            }
            boolean sameTeam = candidate.team == own.team;
            if (sameTeam != allies) {
                continue;
            }
            ServerPlayer player = caster.getServer().getPlayerList().getPlayer(candidate.uuid);
            if (player == null || player.level() != caster.level()) {
                continue;
            }
            if (player.position().distanceToSqr(caster.position()) > radiusSquared) {
                continue;
            }
            result.add(player);
        }
        return result;
    }

    private static void spawnRing(ServerLevel level, ServerPlayer caster, double radius,
                                  ParticleOptions particle) {
        for (int i = 0; i < 48; i++) {
            double angle = i * Math.PI * 2.0 / 48.0;
            double x = caster.getX() + Math.cos(angle) * radius;
            double z = caster.getZ() + Math.sin(angle) * radius;
            level.sendParticles(particle, x, caster.getY() + 0.3, z,
                    1, 0.0, 0.1, 0.0, 0.01);
        }
    }

    // ------------------------------------------------------------------
    // Additional wizard universal spells
    // ------------------------------------------------------------------

    private static void castLumos(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        caster.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0,
                false, false, true));
        SpellVfx.aura(caster, SpellVfx.HOLY, 28);
        level.sendParticles(ParticleTypes.END_ROD,
                caster.getX(), caster.getY() + 1.5, caster.getZ(),
                24, 0.5, 0.5, 0.5, 0.02);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.6F);
    }

    private static void castNox(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        for (LivingEntity enemy : enemiesInRadius(caster, 8.0)) {
            enemy.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
            enemy.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0));
        }
        SpellVfx.ring(level, caster.position(), 4.0, SpellVfx.SHADOW, 22);
        SpellVfx.domain(level, caster.position(), 4.0, SpellVfx.SHADOW, 30);
        level.sendParticles(ParticleTypes.SMOKE,
                caster.getX(), caster.getY() + 1.0, caster.getZ(),
                50, 0.8, 0.8, 0.8, 0.03);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.8F, 0.6F);
    }

    private static void castLeviosa(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        LivingEntity target = SpellTargeting.raycastEntity(caster, 12.0);
        if (target == null) {
            target = caster;
        }
        target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 40, 0));
        target.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0));
        SpellVfx.aura(target, SpellVfx.CYAN, 26);
        SpellVfx.ring(level, target.position(), 1.2, SpellVfx.CYAN, 18);
        level.sendParticles(ParticleTypes.ENCHANT,
                target.getX(), target.getY() + 0.5, target.getZ(),
                24, 0.5, 0.8, 0.5, 0.15);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.7F, 1.8F);
    }

    private static void castReparo(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        long now = level.getGameTime();
        profile.shield = Math.max(profile.shield, 5.0);
        profile.shieldExpireTick = now + 200;
        caster.heal(4.0F);
        SpellVfx.aura(caster, SpellVfx.GREEN, 24);
        SpellVfx.shield(caster, SpellVfx.GREEN, 22);
        level.sendParticles(ParticleTypes.HEART,
                caster.getX(), caster.getY() + 1.0, caster.getZ(),
                18, 0.5, 0.7, 0.5, 0.05);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8F, 1.2F);
    }

    private static void castAlohomora(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        BlockPos origin = caster.blockPosition();
        int opened = 0;
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-8, -4, -8),
                origin.offset(8, 4, 8))) {
            BlockState state = level.getBlockState(pos);
            if (state.hasProperty(BlockStateProperties.OPEN)
                    && !state.getValue(BlockStateProperties.OPEN)) {
                level.setBlock(pos, state.setValue(BlockStateProperties.OPEN, true), 3);
                opened++;
                if (opened >= 32) {
                    break;
                }
            }
        }
        caster.displayClientMessage(Component.translatable(
                "spell.arcane_clash.alohomora.opened", opened), true);
        SpellVfx.ring(level, caster.position(), 2.0, SpellVfx.GOLD, 18);
        level.sendParticles(ParticleTypes.ENCHANT,
                caster.getX(), caster.getY() + 1.0, caster.getZ(),
                16, 0.8, 0.8, 0.8, 0.1);
    }

    private static void castFiniteIncantatem(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        ServerPlayer ally = SpellTargeting.nearestAlly(caster, 10.0);
        List<Holder<MobEffect>> harmful = List.of(
                MobEffects.MOVEMENT_SLOWDOWN,
                MobEffects.DIG_SLOWDOWN,
                MobEffects.WEAKNESS,
                MobEffects.POISON,
                MobEffects.WITHER,
                MobEffects.BLINDNESS,
                MobEffects.DARKNESS,
                MobEffects.CONFUSION,
                MobEffects.LEVITATION,
                MobEffects.GLOWING
        );
        for (Holder<MobEffect> effect : harmful) {
            ally.removeEffect(effect);
        }
        SpellVfx.rune(caster, ally, SpellVfx.CYAN);
        SpellVfx.aura(ally, SpellVfx.CYAN, 22);
        level.sendParticles(ParticleTypes.ENCHANT,
                ally.getX(), ally.getY() + 1.0, ally.getZ(),
                32, 0.6, 0.8, 0.6, 0.2);
        level.playSound(null, ally.getX(), ally.getY(), ally.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9F, 1.3F);
    }

    private static void castObstruction(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        LivingEntity target = SpellTargeting.raycastEntity(caster, 14.0);
        Vec3 center = target != null
                ? SpellTargeting.centerOf(target)
                : SpellTargeting.aimEnd(caster, 14.0);
        for (LivingEntity enemy : enemiesAround(caster, center, 4.5)) {
            enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
            Vec3 away = enemy.position().subtract(center);
            enemy.knockback(0.6, away.x, away.z);
        }
        SpellVfx.impact(level, center, 3.0, SpellVfx.PURPLE, 14);
        SpellVfx.ring(level, center, 4.5, SpellVfx.PURPLE, 18);
        spawnRing(level, caster, 4.5, ParticleTypes.ENCHANT);
        level.sendParticles(ParticleTypes.END_ROD,
                center.x, center.y + 0.5, center.z,
                24, 1.5, 0.2, 1.5, 0.02);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.7F, 1.4F);
    }

    // ------------------------------------------------------------------
    // Death Eater black curses
    // ------------------------------------------------------------------

    private static void castImperio(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        LivingEntity target = SpellTargeting.raycastEntity(caster, 20.0);
        if (target == null || SpellTargeting.isAlly(caster, target)) {
            return;
        }
        if (target instanceof ServerPlayer victim) {
            float ratio = victim.getHealth() / Math.max(1.0F, victim.getMaxHealth());
            int duration = ratio < 0.25F ? 120 : ratio < 0.5F ? 80 : 50;
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration, 6));
            victim.addEffect(new MobEffectInstance(MobEffects.CONFUSION, duration, 0));
            victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, duration / 2, 0));
        } else {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 6));
        }
        SpellVfx.beam(caster, SpellTargeting.centerOf(target), SpellVfx.VIOLET);
        SpellVfx.rune(caster, target, SpellVfx.VIOLET);
        level.sendParticles(ParticleTypes.WITCH,
                target.getX(), target.getY() + 1.0, target.getZ(),
                30, 0.5, 0.7, 0.5, 0.1);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, 1.0F, 0.7F);
    }

    private static void castSectumsempra(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        LivingEntity target = SpellTargeting.raycastEntity(caster, 20.0);
        Vec3 end = target != null
                ? SpellTargeting.centerOf(target)
                : SpellTargeting.aimEnd(caster, 20.0);
        SpellTargeting.spawnBeam(level, caster.getEyePosition(), end, ParticleTypes.CRIT, 24);
        SpellVfx.beam(caster, end, SpellVfx.CRIMSON);
        if (target == null || SpellTargeting.isAlly(caster, target)) {
            return;
        }
        SpellVfx.impact(level, end, 1.2, SpellVfx.CRIMSON, 13);
        target.hurt(level.damageSources().indirectMagic(caster, caster), 5.0F);
        target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 0));
        level.sendParticles(ParticleTypes.CRIT,
                target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(),
                28, 0.4, 0.5, 0.4, 0.15);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    private static void castDarkMark(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        LivingEntity target = SpellTargeting.raycastEntity(caster, 24.0);
        if (target == null || SpellTargeting.isAlly(caster, target)) {
            return;
        }
        target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 400, 0));
        caster.displayClientMessage(Component.translatable(
                "spell.arcane_clash.dark_mark.marked", target.getName()), true);
        SpellVfx.rune(caster, target, SpellVfx.POISON);
        SpellVfx.pillar(level, target.position(), 0.9, 3.0, SpellVfx.POISON, 26);
        level.sendParticles(ParticleTypes.WITCH,
                target.getX(), target.getY() + 1.0, target.getZ(),
                24, 0.5, 0.8, 0.5, 0.05);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, 0.8F, 0.8F);
    }

    private static void castBombarda(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        LivingEntity target = SpellTargeting.raycastEntity(caster, 20.0);
        Vec3 center = target != null
                ? SpellTargeting.centerOf(target)
                : SpellTargeting.aimEnd(caster, 20.0);
        double radius = 4.0;

        for (LivingEntity entity : blastTargets(caster, center, radius)) {
            double distance = entity.position().distanceTo(center);
            float damage = (float) (8.0 * Math.max(0.2, 1.0 - distance / radius));
            entity.hurt(level.damageSources().explosion(null, null), damage);
        }

        SpellVfx.impact(level, center, 4.5, SpellVfx.FIRE, 15);
        SpellVfx.ring(level, center, 4.0, SpellVfx.FIRE, 18);
        level.sendParticles(ParticleTypes.EXPLOSION,
                center.x, center.y, center.z, 4, 0.6, 0.6, 0.6, 0.0);
        level.sendParticles(ParticleTypes.SMOKE,
                center.x, center.y, center.z, 40, 2.5, 1.0, 2.5, 0.08);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.2F, 0.9F);
    }

    private static void castVoldemortUltimate(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        SpellVfx.domain(level, caster.position(), 8.0, SpellVfx.DARK, 40);
        SpellVfx.pillar(level, caster.position(), 1.4, 4.0, SpellVfx.SOUL, 30);
        SpellVfx.skullAt(level,
                caster.position().add(caster.getLookAngle().scale(3.0)).add(0.0, 2.0, 0.0),
                caster.getYRot(), 1.7, SpellVfx.SOUL, 42);
        for (LivingEntity enemy : enemiesInRadius(caster, 8.0)) {
            enemy.hurt(level.damageSources().indirectMagic(caster, caster), 12.0F);
            enemy.addEffect(new MobEffectInstance(MobEffects.WITHER, 120, 1));
            SpellVfx.impact(level, SpellTargeting.centerOf(enemy), 1.3, SpellVfx.SOUL, 14);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                    enemy.getX(), enemy.getY() + 1.0, enemy.getZ(),
                    24, 0.5, 0.8, 0.5, 0.05);
        }
        spawnRing(level, caster, 8.0, ParticleTypes.SOUL_FIRE_FLAME);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.6F, 0.5F);
    }

    private static void castBellatrixUltimate(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        SpellVfx.ring(level, caster.position(), 8.0, SpellVfx.CRIMSON, 28);
        for (LivingEntity enemy : enemiesInRadius(caster, 8.0)) {
            enemy.hurt(level.damageSources().indirectMagic(caster, caster), 6.0F);
            enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 6));
            SpellVfx.rune(caster, enemy, SpellVfx.CRIMSON);
            enemy.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 1));
        }
        spawnRing(level, caster, 8.0, ParticleTypes.CRIT);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, 1.6F, 0.6F);
    }

    // ------------------------------------------------------------------
    // Jujutsu universal techniques
    // ------------------------------------------------------------------

    private static void castCursedEnergyReinforcement(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 0));
        caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 0));
        SpellVfx.aura(caster, SpellVfx.ORANGE, 30);
        SpellVfx.ring(level, caster.position(), 2.0, SpellVfx.ORANGE, 20);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                caster.getX(), caster.getY() + 1.0, caster.getZ(),
                30, 0.6, 0.8, 0.6, 0.1);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 0.7F);
    }

    private static void castCursedEnergyDischarge(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        LivingEntity target = SpellTargeting.raycastEntity(caster, 20.0);
        Vec3 end = target != null
                ? SpellTargeting.centerOf(target)
                : SpellTargeting.aimEnd(caster, 20.0);
        SpellTargeting.spawnBeam(level, caster.getEyePosition(), end,
                ParticleTypes.ELECTRIC_SPARK, 26);
        SpellVfx.beam(caster, end, SpellVfx.ORANGE, 9);
        if (target == null || SpellTargeting.isAlly(caster, target)) {
            return;
        }
        SpellVfx.impact(level, end, 0.8, SpellVfx.ORANGE, 10);
        target.hurt(level.damageSources().indirectMagic(caster, caster), 3.0F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                target.getX(), target.getY() + 0.8, target.getZ(),
                20, 0.4, 0.5, 0.4, 0.15);
    }

    private static void castReverseCursedTechnique(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        caster.heal(8.0F);
        caster.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
        SpellVfx.aura(caster, SpellVfx.GREEN, 26);
        SpellVfx.ring(level, caster.position(), 1.7, SpellVfx.GREEN, 20);
        level.sendParticles(ParticleTypes.HEART,
                caster.getX(), caster.getY() + 1.0, caster.getZ(),
                20, 0.5, 0.8, 0.5, 0.04);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.4F);
    }

    private static void castSimpleDomain(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 1));
        caster.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        caster.removeEffect(MobEffects.LEVITATION);
        SpellVfx.domain(level, caster.position(), 2.6, SpellVfx.CYAN, 32);
        SpellVfx.ring(level, caster.position(), 2.6, SpellVfx.CYAN, 22);
        for (int i = 0; i < 32; i++) {
            double angle = i * Math.PI * 2.0 / 32.0;
            double x = caster.getX() + Math.cos(angle) * 2.5;
            double z = caster.getZ() + Math.sin(angle) * 2.5;
            level.sendParticles(ParticleTypes.ENCHANT, x, caster.getY() + 1.0, z,
                    1, 0.0, 0.2, 0.0, 0.0);
        }
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 0.9F);
    }

    // ------------------------------------------------------------------
    // Passive / reference spells
    // ------------------------------------------------------------------

    /**
     * Black Flash appears in the jujutsu pool so players can read its rules,
     * but it cannot be equipped or cast manually. It has no damage roll of its
     * own; Yuji's ultimate drives its own Black Flash sequence.
     */
    private static final class BlackFlashSpell implements Spell {
        @Override
        public ResourceLocation id() {
            return ArcaneClash.id("black_flash");
        }

        @Override
        public int manaCost() {
            return 0;
        }

        @Override
        public int cooldownTicks() {
            return 0;
        }

        @Override
        public boolean selectable() {
            return false;
        }

        @Override
        public void cast(ServerPlayer caster, PlayerProfile profile) {
            // Passive: never cast from a skill slot.
        }
    }

    // ------------------------------------------------------------------
    // Channeled curses
    // ------------------------------------------------------------------

    private static final class CrucioSpell implements Spell {
        @Override
        public ResourceLocation id() {
            return ArcaneClash.id("crucio");
        }

        @Override
        public int manaCost() {
            return 40;
        }

        @Override
        public int cooldownTicks() {
            return 400;
        }

        @Override
        public int channelTicks() {
            return 60;
        }

        @Override
        public boolean onChannelTick(ServerPlayer caster, PlayerProfile profile,
                                     LivingEntity target, int elapsedTicks, int totalTicks) {
            if (target == null || !target.isAlive() || SpellTargeting.isAlly(caster, target)) {
                return false;
            }
            if (elapsedTicks % 10 == 0) {
                ServerLevel level = caster.serverLevel();
                target.hurt(level.damageSources().indirectMagic(caster, caster), 1.5F);
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0));
                target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 40, 0));
                level.sendParticles(ParticleTypes.CRIT,
                        target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(),
                        18, 0.4, 0.5, 0.4, 0.08);
            }
            return true;
        }

        @Override
        public void cast(ServerPlayer caster, PlayerProfile profile) {
        }
    }

    private static final class AvadaKedavraSpell implements Spell {
        private static final Set<String> ALLOWED_CLASSES = Set.of("voldemort");

        @Override
        public SpellKind kind() {
            return SpellKind.ULTIMATE;
        }

        @Override
        public ResourceLocation id() {
            return ArcaneClash.id("avada_kedavra");
        }

        @Override
        public int manaCost() {
            return 60;
        }

        @Override
        public int cooldownTicks() {
            return 2400;
        }

        @Override
        public int channelTicks() {
            return 60;
        }

        @Override
        public boolean cooldownStartsOnChannel() {
            return true;
        }

        @Override
        public boolean canUseClass(PlayerClass playerClass) {
            return playerClass != null && ALLOWED_CLASSES.contains(playerClass.id().getPath());
        }

        @Override
        public void onChannelEnd(ServerPlayer caster, PlayerProfile profile, LivingEntity target) {
            if (target == null || !target.isAlive() || SpellTargeting.isAlly(caster, target)) {
                caster.displayClientMessage(Component.translatable(
                        "spell.arcane_clash.avada.miss"), true);
                return;
            }

            ServerLevel level = caster.serverLevel();
            Vec3 aim = SpellTargeting.centerOf(target);
            SpellVfx.beam(caster, aim, SpellVfx.GREEN, 16);
            SpellVfx.pillar(level, aim, 1.2, 4.0, SpellVfx.GREEN, 26);
            Vec3 toTarget = aim.subtract(caster.position());
            float skullYaw = (float) Math.toDegrees(
                    Math.atan2(-toTarget.x, toTarget.z));
            SpellVfx.skullAt(level, aim.add(0.0, 1.0, 0.0), skullYaw,
                    1.45, SpellVfx.GREEN, 32);
            if (target instanceof PlayerDummyEntity dummy) {
                dummy.discard();
                broadcastMessage(caster, "spell.arcane_clash.avada.dummy");
                return;
            }

            if (target instanceof ServerPlayer victim) {
                PlayerProfile victimProfile = MatchManager.INSTANCE.profile(victim);
                if (victimProfile == null) {
                    victim.hurt(level.damageSources().magic(), 1000.0F);
                    return;
                }
                if (victimProfile.playerClass() != null
                        && victimProfile.playerClass().faction() == Faction.MUGGLE) {
                    MatchManager.INSTANCE.killByDeathCurse(victim);
                    return;
                }

                long now = level.getGameTime();
                if (victimProfile.shield > 0 && now <= victimProfile.shieldExpireTick) {
                    victimProfile.shield = 0.0;
                    victimProfile.shieldBreakUntil = now + 1200;
                    double multiplier = 1.0;
                    PlayerClass victimClass = victimProfile.playerClass();
                    if (victimClass != null && victimClass.passive() != null) {
                        multiplier = victimClass.passive().deathCurseDamageMultiplier(victimProfile);
                    }
                    victim.hurt(level.damageSources().magic(), (float) (12.0 * multiplier));
                    victim.displayClientMessage(Component.translatable(
                            "spell.arcane_clash.avada.shield_broken"), true);
                } else {
                    MatchManager.INSTANCE.killByDeathCurse(victim);
                }
                return;
            }

            target.hurt(level.damageSources().magic(), 1000.0F);
        }

        @Override
        public void cast(ServerPlayer caster, PlayerProfile profile) {
        }
    }

    private static void broadcastMessage(ServerPlayer caster, String key) {
        if (caster.getServer() != null) {
            caster.getServer().getPlayerList().broadcastSystemMessage(
                    Component.translatable(key, caster.getName()), false);
        }
    }

    // ------------------------------------------------------------------

    @FunctionalInterface
    private interface SpellEffect {
        void cast(ServerPlayer caster, PlayerProfile profile);
    }

    private record SimpleSpell(
            ResourceLocation id,
            int manaCost,
            int cooldownTicks,
            SpellKind kind,
            int channelTicks,
            boolean requiresPermission,
            int effectRadius,
            boolean immobilizesCaster,
            SpellEffect effect
    ) implements Spell {
        @Override
        public void cast(ServerPlayer caster, PlayerProfile profile) {
            effect.cast(caster, profile);
        }
    }
}
