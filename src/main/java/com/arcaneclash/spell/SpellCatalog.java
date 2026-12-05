package com.arcaneclash.spell;

import com.arcaneclash.ArcaneClash;
import com.arcaneclash.classsystem.PlayerClass;
import com.arcaneclash.entity.NaginiEntity;
import com.arcaneclash.entity.PlayerDummyEntity;
import com.arcaneclash.game.CombatTuning;
import com.arcaneclash.game.Faction;
import com.arcaneclash.game.MatchManager;
import com.arcaneclash.game.PlayerProfile;
import com.arcaneclash.game.ShieldAttributes;
import com.arcaneclash.game.ShieldColor;
import com.arcaneclash.game.ShieldTags;
import com.arcaneclash.game.ShieldVisual;
import com.arcaneclash.sound.ModSounds;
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

        register("stupefy", 30, 280, SpellCatalog::castStupefy);
        register("expelliarmus", 20, 200, SpellCatalog::castExpelliarmus);

        register("episkey", 35, 200, SpellCatalog::castEpiskey);

        register("incarcerous", 30, 240, SpellCatalog::castIncarcerous);
        register("incendio", 40, 180, SpellCatalog::castIncendio);

        register("apparition", 30, 300, SpellCatalog::castApparition);
        register("petrificus", 30, 360, SpellCatalog::castPetrificus);

        // Additional wizard universal spells.
        register("lumos", 10, 100, SpellCatalog::castLumos);
        register("nox", 20, 200, SpellCatalog::castNox);
        register("leviosa", 25, 200, SpellCatalog::castLeviosa);
        register("alohomora", 10, 120, SpellCatalog::castAlohomora);
        register("finite_incantatem", 25, 400, SpellCatalog::castFiniteIncantatem);
        register("rennervate", 30, 300, SpellCatalog::castRennervate);
        register("tarantallegra", 20, 180, SpellCatalog::castTarantallegra);
        register("reducto", 30, 260, SpellCatalog::castReducto);
        register("diffindo", 30, 240, SpellCatalog::castDiffindo);
        register("disillusionment", 30, 320, SpellCatalog::castDisillusionment);
        register("obliviate", 40, 440, SpellCatalog::castObliviate);

        // Death Eater black curses.
        SpellRegistry.register(new CrucioSpell());
        register("imperio", 50, 480, SpellCatalog::castImperio);
        register("sectumsempra", 30, 420, SpellCatalog::castSectumsempra);
        register("dark_mark", 20, 300, SpellCatalog::castDarkMark);
        register("bombarda", 40, 520, SpellCatalog::castBombarda);
        SpellRegistry.register(new AvadaKedavraSpell());

        // Placeholder house + Death Eater ultimates.
        registerUltimate("gryffindor_ultimate", 50, 2400, 40, 8,
                SpellCatalog::castGryffindorUltimate);
        registerUltimate("slytherin_ultimate", 50, 2600, 40, 8,
                SpellCatalog::castSlytherinUltimate);
        registerUltimate("ravenclaw_ultimate", 50, 2600, 50, 10,
                SpellCatalog::castRavenclawUltimate);
        registerUltimate("hufflepuff_ultimate", 50, 2600, 45, 10,
                SpellCatalog::castHufflepuffUltimate);
        registerUltimate("voldemort_ultimate", 60, 3000, 40, 8,
                SpellCatalog::castVoldemortUltimate);
        registerUltimate("bellatrix_ultimate", 50, 2600, 40, 8,
                SpellCatalog::castBellatrixUltimate);
        registerUltimate("expecto_patronum", 55, 2800, 40, 8,
                SpellCatalog::castExpectoPatronum);
        registerUltimate("hermione_barrier", 100, 2600, 40, 10,
                SpellCatalog::castHermioneBarrier);
        registerUltimate("cedric_ultimate", 55, 2600, 40, 8,
                SpellCatalog::castCedricUltimate);
        registerUltimate("luna_ultimate", 55, 2600, 40, 10,
                SpellCatalog::castLunaUltimate);
        registerUltimate("snape_ultimate", 55, 2600, 40, 8,
                SpellCatalog::castSnapeUltimate);
        registerUltimate("bellatrix_barrage", 55, 2600, 40, 12,
                SpellCatalog::castBellatrixBarrage);
        registerUltimate("lucius_ultimate", 55, 2600, 40, 8,
                SpellCatalog::castLuciusUltimate);
        registerUltimate("barty_ultimate", 55, 2600, 40, 10,
                SpellCatalog::castBartyUltimate);
        registerUltimate("yuji_ultimate", 50, 3000, 40, 6,
                SpellCatalog::castYujiUltimate);
        registerUltimate("nobara_ultimate", 50, 3000, 40, 10,
                SpellCatalog::castNobaraUltimate);
        registerUltimate("nanami_ultimate", 50, 2600, 40, 8,
                SpellCatalog::castNanamiUltimate);
        registerUltimate("mahito_ultimate", 50, 3600, 40, 8,
                SpellCatalog::castMahitoUltimate);
        registerUltimate("sukuna_ultimate", 60, 3600, 40, 12,
                SpellCatalog::castSukunaUltimate);

        // Jujutsu universal technique pool (characters are added later).
        register("cursed_energy_reinforcement", 20, 140,
                SpellCatalog::castCursedEnergyReinforcement);
        register("cursed_energy_discharge", 8, 40,
                SpellCatalog::castCursedEnergyDischarge);
        register("reverse_cursed_technique", 40, 400,
                SpellCatalog::castReverseCursedTechnique);
        register("simple_domain", 30, 400, SpellCatalog::castSimpleDomain);

        // Character-bound jujutsu techniques (P3).
        registerClass("gojo_blue", 25, 200, "gojo_satoru",
                SpellCatalog::castGojoBlue);
        registerClass("gojo_red", 25, 240, "gojo_satoru",
                SpellCatalog::castGojoRed);
        registerClass("gojo_purple", 40, 360, "gojo_satoru",
                SpellCatalog::castGojoPurple);
        registerClassUltimate("gojo_ultimate", 60, 3600, 40, 12,
                "gojo_satoru", SpellCatalog::castGojoUltimate);

        registerClass("megumi_divine_dogs", 25, 240, "megumi_fushiguro",
                SpellCatalog::castMegumiDivineDogs);
        registerClass("megumi_nue", 20, 200, "megumi_fushiguro",
                SpellCatalog::castMegumiNue);
        registerClassUltimate("megumi_ultimate", 55, 3600, 40, 12,
                "megumi_fushiguro", SpellCatalog::castMegumiUltimate);

        registerClass("hanami_vines", 20, 180, "hanami",
                SpellCatalog::castHanamiVines);
        registerClass("hanami_barrier", 25, 280, "hanami",
                SpellCatalog::castHanamiBarrier);
        registerClass("hanami_flower_field", 35, 320, "hanami",
                SpellCatalog::castHanamiFlowerField);
        registerClassUltimate("hanami_ultimate", 55, 3600, 40, 10,
                "hanami", SpellCatalog::castHanamiUltimate);

        registerClass("todo_boogie_woogie", 20, 180, "aoi_todo",
                SpellCatalog::castTodoBoogieWoogie);
        registerClassUltimate("todo_ultimate", 50, 2600, 40, 8,
                "aoi_todo", SpellCatalog::castTodoUltimate);

        registerClass("dagon_tide", 25, 200, "dagon",
                SpellCatalog::castDagonTide);
        registerClass("dagon_water_pressure", 30, 320, "dagon",
                SpellCatalog::castDagonWaterPressure);
        // Signature basic techniques that give the shared-pool characters an
        // identity of their own (docs/balance_v1.1.md 3.2).
        registerClass("yuji_heavy_strike", 15, 120, "yuji_itadori",
                SpellCatalog::castYujiHeavyStrike);
        registerClass("nobara_straw_doll", 18, 160, "nobara_kugisaki",
                SpellCatalog::castNobaraStrawDoll);
        registerClass("nanami_ratio_technique", 20, 180, "kento_nanami",
                SpellCatalog::castNanamiRatioTechnique);
        registerClass("mahito_idle_transfiguration", 22, 200, "mahito",
                SpellCatalog::castMahitoIdleTransfiguration);
        registerClass("sukuna_dismantle", 25, 220, "ryomen_sukuna",
                SpellCatalog::castSukunaDismantle);
        registerClassUltimate("dagon_ultimate", 55, 3600, 40, 10,
                "dagon", SpellCatalog::castDagonUltimate);

        // Muggle gear (P4): no resource, cooldown-only.
        registerClass("jacob_pistol", 0, 120, "jacob_kowalski",
                SpellCatalog::castJacobPistol);
        registerClass("jacob_bread", 0, 200, "jacob_kowalski",
                SpellCatalog::castJacobBread);
        registerClass("jacob_lucky_charm", 0, 240, "jacob_kowalski",
                SpellCatalog::castJacobLuckyCharm);
        registerClass("jacob_smoke", 0, 280, "jacob_kowalski",
                SpellCatalog::castJacobSmoke);
        registerClassUltimate("jacob_ultimate", 0, 2400, 40, 8,
                "jacob_kowalski", SpellCatalog::castJacobUltimate);

        registerClass("arthur_shock_baton", 0, 200, "arthur_weasley",
                SpellCatalog::castArthurShockBaton);
        registerClass("arthur_tape", 0, 280, "arthur_weasley",
                SpellCatalog::castArthurTape);
        registerClass("arthur_car_charge", 0, 240, "arthur_weasley",
                SpellCatalog::castArthurCarCharge);
        registerClass("arthur_wrench", 0, 260, "arthur_weasley",
                SpellCatalog::castArthurWrench);
        registerClassUltimate("arthur_ultimate", 0, 2600, 40, 8,
                "arthur_weasley", SpellCatalog::castArthurUltimate);

        // Passive reference entry: shown in the jujutsu pool but never equippable.
        SpellRegistry.register(new BlackFlashSpell());

        SpellPoolRegistry.register(new SpellPool(ArcaneClash.id("wizard"), Faction.WIZARD, List.of(
                ArcaneClash.id("stupefy"),
                ArcaneClash.id("expelliarmus"),
                ArcaneClash.id("episkey"),
                ArcaneClash.id("incarcerous"),
                ArcaneClash.id("incendio"),
                ArcaneClash.id("apparition"),
                ArcaneClash.id("petrificus"),
                ArcaneClash.id("lumos"),
                ArcaneClash.id("nox"),
                ArcaneClash.id("leviosa"),
                ArcaneClash.id("alohomora"),
                ArcaneClash.id("finite_incantatem"),
                ArcaneClash.id("rennervate"),
                ArcaneClash.id("tarantallegra"),
                ArcaneClash.id("reducto"),
                ArcaneClash.id("diffindo"),
                ArcaneClash.id("disillusionment"),
                ArcaneClash.id("obliviate")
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
                ArcaneClash.id("black_flash"),
                ArcaneClash.id("gojo_blue"),
                ArcaneClash.id("gojo_red"),
                ArcaneClash.id("gojo_purple"),
                ArcaneClash.id("megumi_divine_dogs"),
                ArcaneClash.id("megumi_nue"),
                ArcaneClash.id("hanami_vines"),
                ArcaneClash.id("hanami_barrier"),
                ArcaneClash.id("hanami_flower_field"),
                ArcaneClash.id("todo_boogie_woogie"),
                ArcaneClash.id("dagon_tide"),
                ArcaneClash.id("dagon_water_pressure"),
                ArcaneClash.id("yuji_heavy_strike"),
                ArcaneClash.id("nobara_straw_doll"),
                ArcaneClash.id("nanami_ratio_technique"),
                ArcaneClash.id("mahito_idle_transfiguration"),
                ArcaneClash.id("sukuna_dismantle")
        )));
        SpellPoolRegistry.register(new SpellPool(ArcaneClash.id("muggle"),
                Faction.MUGGLE, List.of(
                ArcaneClash.id("jacob_pistol"),
                ArcaneClash.id("jacob_bread"),
                ArcaneClash.id("jacob_lucky_charm"),
                ArcaneClash.id("jacob_smoke"),
                ArcaneClash.id("arthur_shock_baton"),
                ArcaneClash.id("arthur_tape"),
                ArcaneClash.id("arthur_car_charge"),
                ArcaneClash.id("arthur_wrench")
        )));

        // Ancient magic is a separate school that wizards can unlock during a
        // match. The actual ancient spells are still to be designed; keeping
        // the pool registered means the unlock schedule works as soon as they
        // are added here.
        SpellPoolRegistry.registerExtra(new SpellPool(ArcaneClash.id("ancient"),
                Faction.WIZARD, List.of()));

        SpellTags.init();
        Domains.init();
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

    /** Registers a regular spell that only one class can equip. */
    private static void registerClass(String path, int manaCost, int cooldownTicks,
                                      String classPath, SpellEffect effect) {
        SimpleSpell spell = new SimpleSpell(ArcaneClash.id(path), manaCost,
                cooldownTicks, SpellKind.REGULAR, 0, false, 0, false, effect);
        SpellRegistry.register(new ClassBoundSpell(spell, classPath));
    }

    /** Registers a class-bound ultimate (domain or otherwise). */
    private static void registerClassUltimate(String path, int manaCost,
                                              int cooldownTicks, int channelTicks,
                                              int radius, String classPath,
                                              SpellEffect effect) {
        SimpleSpell spell = new SimpleSpell(ArcaneClash.id(path), manaCost,
                cooldownTicks, SpellKind.ULTIMATE, channelTicks, false, radius,
                false, effect);
        SpellRegistry.register(new ClassBoundSpell(spell, classPath));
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

    /** Plant barrier: shares the R-key shield state and presentation. */
    private static void openShield(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        long now = level.getGameTime();
        if (profile.shield > 0 && now > profile.shieldExpireTick) {
            profile.expireShield(now);
        }
        if (!profile.canOpenShield(now)) {
            long remaining = Math.max(profile.shieldCooldownUntil,
                    profile.shieldBreakUntil) - now;
            caster.displayClientMessage(Component.translatable(
                            "spell.arcane_clash.protego.cooldown",
                            String.format(java.util.Locale.ROOT, "%.1f",
                                    Math.max(0L, remaining) / 20.0))
                    .withStyle(ChatFormatting.RED), true);
            return;
        }

        if (profile.hasShield(now)) {
            profile.refreshShield(now);
        } else {
            profile.openShield(now, ShieldColor.random(caster.getRandom()));
        }

        caster.setAbsorptionAmount(0.0F);
        ShieldAttributes.apply(caster);
        ShieldVisual.expand(caster, profile, now);
        ShieldTags.apply(caster, profile);
        caster.displayClientMessage(Component.translatable(
                        "game.arcane_clash.shield_opened")
                .withStyle(ChatFormatting.AQUA), true);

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
        long now = level.getGameTime();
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
            profile.barrierUntil = now + 100;
            profile.barrierReduction = 0.5;
        } else {
            for (ServerPlayer ally : allies) {
                dispelCurses(ally);
                PlayerProfile allyProfile = MatchManager.INSTANCE.profile(ally);
                if (allyProfile != null) {
                    allyProfile.barrierUntil = now + 100;
                    allyProfile.barrierReduction = 0.5;
                }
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
            ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 0));
            ally.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 1));
            ally.clearFire();
            SpellVfx.aura(ally, SpellVfx.WATER, 24);
            level.sendParticles(ParticleTypes.SPLASH,
                    ally.getX(), ally.getY() + 1.0, ally.getZ(),
                    18, 0.4, 0.5, 0.4, 0.05);
        }
        for (LivingEntity enemy : enemiesInRadius(caster, 8.0)) {
            enemy.clearFire();
            enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
            enemy.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
            level.sendParticles(ParticleTypes.SPLASH,
                    enemy.getX(), enemy.getY() + 0.8, enemy.getZ(),
                    20, 0.4, 0.5, 0.4, 0.05);
        }
        spawnRing(level, caster, 8.0, ParticleTypes.SPLASH);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.4F, 0.8F);
    }

    /**
     * Hermione's ultimate: a four second team barrier. Allies inside the dome
     * gain 60% damage reduction and absorption and have debuffs cleansed; the
     * caster then suffers an eight second mana drought with doubled costs.
     */
    private static void castHermioneBarrier(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        long now = level.getGameTime();
        double radius = 10.0;

        for (ServerPlayer ally : playersInRadius(caster, radius, true)) {
            ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,
                    80, 1, false, false, true));
            ally.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,
                    80, 2, false, false, true));
            PlayerProfile allyProfile = MatchManager.INSTANCE.profile(ally);
            if (allyProfile != null) {
                // Control immunity and the extra domain damage reduction are
                // read from this tick stamp by MatchManager.
                allyProfile.barrierUntil = now + 80;
                allyProfile.barrierReduction = 0.6;
                allyProfile.domainLockUntil = 0L;
            }
            clearDebuffs(ally);
            SpellVfx.shield(ally, SpellVfx.HOLY, 80);
            level.sendParticles(ParticleTypes.END_ROD,
                    ally.getX(), ally.getY() + 1.0, ally.getZ(),
                    16, 0.4, 0.6, 0.4, 0.02);
        }
        SpellVfx.barrier(level, caster.position(), radius, SpellVfx.HOLY, 80);
        SpellVfx.ring(level, caster.position(), radius, SpellVfx.GOLD, 40);
        for (int i = 0; i < 48; i++) {
            double angle = i * Math.PI * 2.0 / 48.0;
            double x = caster.getX() + Math.cos(angle) * radius;
            double z = caster.getZ() + Math.sin(angle) * radius;
            level.sendParticles(ParticleTypes.ENCHANT, x, caster.getY() + 1.0, z,
                    1, 0.0, 0.4, 0.0, 0.0);
        }
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                ModSounds.HERMIONE_BARRIER, SoundSource.PLAYERS, 1.4F, 0.8F);
        if (caster.getServer() != null) {
            caster.getServer().getPlayerList().broadcastSystemMessage(
                    Component.translatable("spell.arcane_clash.hermione_barrier.cast",
                            caster.getName()).withStyle(ChatFormatting.GOLD), false);
        }

        // Barrier: 80 ticks. Drought: starts when the barrier drops and lasts
        // 160 ticks (8 seconds) with doubled spell costs.
        profile.manaDroughtStart = now + 80;
        profile.manaDroughtUntil = now + 240;
        profile.manaRegenBlockUntil = now + 80;
        caster.displayClientMessage(Component.translatable(
                "spell.arcane_clash.hermione_barrier.drought")
                .withStyle(ChatFormatting.RED), true);
    }

    /** Removes the common combat debuffs from a barrier-protected ally. */
    private static void clearDebuffs(ServerPlayer player) {
        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        player.removeEffect(MobEffects.WEAKNESS);
        player.removeEffect(MobEffects.BLINDNESS);
        player.removeEffect(MobEffects.POISON);
        player.removeEffect(MobEffects.WITHER);
        player.removeEffect(MobEffects.CONFUSION);
        player.removeEffect(MobEffects.DIG_SLOWDOWN);
        player.removeEffect(MobEffects.HUNGER);
        player.removeEffect(MobEffects.LEVITATION);
    }

    private static void castLunaUltimate(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        SpellVfx.domain(level, caster.position(), 10.0, SpellVfx.MIST, 46);
        SpellVfx.ring(level, caster.position(), 10.0, SpellVfx.MIST, 30);
        // Allies vanish into the mist; enemies are left lost in it.
        for (ServerPlayer ally : playersInRadius(caster, 10.0, true)) {
            ally.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY,
                    60, 0, false, false, false));
            ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,
                    60, 0, false, false, true));
            SpellVfx.aura(ally, SpellVfx.MIST, 20);
        }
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
            // The weaker the target, the faster the venom bites.
            float bonus = (float) ((1.0 - enemy.getHealth() / enemy.getMaxHealth()) * 4.0);
            enemy.hurt(level.damageSources().indirectMagic(caster, caster), 3.0F + bonus);
            enemy.addEffect(new MobEffectInstance(MobEffects.POISON, 140, 1));
            enemy.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 0));
            enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
            enemy.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
            enemy.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0));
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
            // Five escalating bolts; the last ones also stagger the target.
            for (int hit = 0; hit < 5; hit++) {
                enemy.invulnerableTime = 0;
                enemy.hurt(level.damageSources().indirectMagic(caster, caster),
                        2.5F + hit * 0.5F);
                if (hit == 2) {
                    SpellVfx.impact(level, SpellTargeting.centerOf(enemy), 1.0, SpellVfx.SOUL, 12);
                }
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                        enemy.getX(), enemy.getY() + 0.8, enemy.getZ(),
                        10, 0.3, 0.4, 0.3, 0.05);
            }
            enemy.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
            enemy.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60, 0));
            if (enemy.getHealth() < enemy.getMaxHealth() * 0.5F) {
                // Finisher: wounded targets take one extra bolt.
                enemy.invulnerableTime = 0;
                enemy.hurt(level.damageSources().indirectMagic(caster, caster), 4.0F);
                SpellVfx.impact(level, SpellTargeting.centerOf(enemy), 1.2, SpellVfx.CRIMSON, 14);
            }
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
            enemy.hurt(level.damageSources().indirectMagic(caster, caster), 3.0F);
            // Coils pin the target in place before settling into a deep slow.
            enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                    120, 4, false, false, true));
            enemy.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
            SpellVfx.serpent(level, SpellTargeting.centerOf(enemy), 0.7,
                    SpellVfx.SHADOW, 36);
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
            float damage = 12.0F;
            // Replicate the last spell the target cast in the last five seconds.
            PlayerProfile targetProfile = target instanceof ServerPlayer other
                    ? MatchManager.INSTANCE.profile(other) : null;
            if (targetProfile != null && targetProfile.lastSpellId != null
                    && level.getGameTime() - targetProfile.lastSpellTick <= 100L) {
                Spell copied = SpellRegistry.get(targetProfile.lastSpellId);
                if (copied != null) {
                    damage += Math.min(8.0F, copied.cooldownTicks() / 40.0F);
                    target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0));
                    caster.displayClientMessage(Component.translatable(
                            "spell.arcane_clash.barty_ultimate.copied",
                            copied.displayName()), true);
                }
            }
            target.hurt(level.damageSources().indirectMagic(caster, caster), damage);
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                    target.getX(), target.getY() + 0.8, target.getZ(),
                    30, 0.5, 0.6, 0.5, 0.05);
        }
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.4F, 0.7F);
    }

    /**
     * Yuji's ultimate grants three guaranteed Black Flash charges. The
     * ultimate enters cooldown only after the last charge is consumed.
     */
    private static void castYujiUltimate(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        profile.blackFlashCharges = CombatTuning.BLACK_FLASH_ULT_CHARGES;

        Vec3 base = caster.position();
        SpellVfx.aura(caster, SpellVfx.CRIMSON, 34);
        SpellVfx.ring(level, caster.position(), 4.0, SpellVfx.CRIMSON, 24);
        SpellVfx.pillar(level, caster.position(), 1.4, 4.5, SpellVfx.SOUL, 30);
        level.sendParticles(new DustParticleOptions(
                        new Vector3f(0.55F, 0.02F, 0.03F), 1.6F),
                base.x, base.y + 1.0, base.z,
                60, 0.7, 0.9, 0.7, 0.12);
        spawnRing(level, caster, 6.0, ParticleTypes.ELECTRIC_SPARK);
        for (int i = 0; i < 16; i++) {
            double angle = Math.PI * 2.0 * i / 16.0;
            level.sendParticles(ParticleTypes.END_ROD,
                    caster.getX() + Math.cos(angle) * 2.2, caster.getY() + 1.0,
                    caster.getZ() + Math.sin(angle) * 2.2,
                    1, 0.0, 0.08, 0.0, 0.0);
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
            // Detonate existing erosion stacks, then leave a fresh layer behind.
            MobEffectInstance erosion = enemy.getEffect(MobEffects.WITHER);
            float damage = 10.0F;
            if (erosion != null) {
                damage += 4.0F + erosion.getAmplifier() * 2.0F;
            }
            enemy.hurt(level.damageSources().indirectMagic(caster, caster), damage);
            if (erosion != null) {
                enemy.removeEffect(MobEffects.WITHER);
            }
            enemy.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0));
            enemy.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 0));
            SpellVfx.nails(caster, SpellTargeting.centerOf(enemy), 1.0, SpellVfx.VIOLET, 20);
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
            // 7:3 finisher: low-health targets and unshielded targets take more.
            float damage = 12.0F;
            if (enemy.getHealth() < enemy.getMaxHealth() * 0.3F) {
                damage += 6.0F;
            }
            boolean shielded = enemy instanceof ServerPlayer other
                    && MatchManager.INSTANCE.profile(other) != null
                    && MatchManager.INSTANCE.profile(other).shield > 0.0;
            if (!shielded) {
                damage += 3.0F;
            }
            enemy.hurt(level.damageSources().indirectMagic(caster, caster), damage);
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

    // ------------------------------------------------------------------
    // P3 jujutsu characters
    // ------------------------------------------------------------------

    private static void castGojoBlue(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        LivingEntity target = SpellTargeting.raycastEntity(caster, 18.0);
        Vec3 center = target != null
                ? SpellTargeting.centerOf(target)
                : SpellTargeting.aimEnd(caster, 18.0);
        SpellVfx.impact(level, center, 2.6, SpellVfx.HOLY, 14);
        SpellVfx.ring(level, center, 3.4, SpellVfx.HOLY, 22);
        for (LivingEntity enemy : enemiesAround(caster, center, 4.5)) {
            enemy.hurt(level.damageSources().indirectMagic(caster, caster), 4.0F);
            Vec3 pull = center.subtract(enemy.position());
            if (pull.lengthSqr() > 0.01) {
                pull = pull.normalize().scale(0.9);
                enemy.push(pull.x, 0.25, pull.z);
            }
        }
        level.sendParticles(ParticleTypes.END_ROD,
                center.x, center.y, center.z, 32, 0.6, 0.6, 0.6, 0.04);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 1.4F);
    }

    private static void castGojoRed(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        LivingEntity target = SpellTargeting.raycastEntity(caster, 18.0);
        Vec3 center = target != null
                ? SpellTargeting.centerOf(target)
                : SpellTargeting.aimEnd(caster, 18.0);
        SpellVfx.impact(level, center, 2.8, SpellVfx.CRIMSON, 15);
        SpellVfx.ring(level, center, 3.8, SpellVfx.CRIMSON, 24);
        for (LivingEntity enemy : enemiesAround(caster, center, 4.8)) {
            enemy.hurt(level.damageSources().indirectMagic(caster, caster), 6.0F);
            Vec3 away = enemy.position().subtract(center);
            if (away.lengthSqr() > 0.01) {
                away = away.normalize().scale(1.15);
                enemy.push(away.x, 0.3, away.z);
            }
        }
        level.sendParticles(ParticleTypes.CRIT,
                center.x, center.y, center.z, 30, 0.6, 0.6, 0.6, 0.12);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.1F, 0.8F);
    }

    private static void castGojoPurple(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        LivingEntity target = SpellTargeting.raycastEntity(caster, 24.0);
        Vec3 end = target != null
                ? SpellTargeting.centerOf(target)
                : SpellTargeting.aimEnd(caster, 24.0);
        SpellTargeting.spawnBeam(level, caster.getEyePosition(), end,
                ParticleTypes.SOUL_FIRE_FLAME, 36);
        SpellVfx.beam(caster, end, SpellVfx.VIOLET);
        SpellVfx.impact(level, end, 3.0, SpellVfx.VIOLET, 18);
        SpellVfx.ring(level, end, 3.6, SpellVfx.VIOLET, 26);
        for (LivingEntity enemy : enemiesAround(caster, end, 3.8)) {
            enemy.hurt(level.damageSources().indirectMagic(caster, caster), 10.0F);
        }
        level.playSound(null, end.x, end.y, end.z,
                SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 1.5F, 0.5F);
    }

    private static void castGojoUltimate(ServerPlayer caster, PlayerProfile profile) {
        SpellVfx.aura(caster, SpellVfx.HOLY, 38);
        MatchManager.INSTANCE.startDomain(caster, profile,
                ArcaneClash.id("gojo_ultimate"));
    }

    private static void castMegumiDivineDogs(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        LivingEntity target = SpellTargeting.raycastEntity(caster, 14.0);
        Vec3 center = target != null
                ? SpellTargeting.centerOf(target)
                : SpellTargeting.aimEnd(caster, 14.0);
        SpellVfx.impact(level, center, 2.4, SpellVfx.SHADOW, 14);
        SpellVfx.ring(level, center, 3.2, SpellVfx.SHADOW, 22);
        for (LivingEntity enemy : enemiesAround(caster, center, 3.6)) {
            enemy.hurt(level.damageSources().indirectMagic(caster, caster), 5.0F);
            enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                    40, 1, false, false, true));
        }
        level.sendParticles(ParticleTypes.SMOKE,
                center.x, center.y, center.z, 34, 0.6, 0.4, 0.6, 0.03);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.WOLF_HOWL, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private static void castMegumiNue(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        LivingEntity target = SpellTargeting.raycastEntity(caster, 20.0);
        Vec3 end = target != null
                ? SpellTargeting.centerOf(target)
                : SpellTargeting.aimEnd(caster, 20.0);
        SpellTargeting.spawnBeam(level, caster.getEyePosition(), end,
                ParticleTypes.ELECTRIC_SPARK, 28);
        SpellVfx.beam(caster, end, SpellVfx.CYAN);
        if (target == null || SpellTargeting.isAlly(caster, target)) {
            return;
        }
        target.hurt(level.damageSources().indirectMagic(caster, caster), 6.0F);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                40, 1, false, false, true));
        SpellVfx.impact(level, end, 1.2, SpellVfx.CYAN, 14);
        level.playSound(null, end.x, end.y, end.z,
                SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.6F, 1.6F);
    }

    private static void castMegumiUltimate(ServerPlayer caster, PlayerProfile profile) {
        SpellVfx.aura(caster, SpellVfx.SHADOW, 36);
        MatchManager.INSTANCE.startDomain(caster, profile,
                ArcaneClash.id("megumi_ultimate"));
    }

    private static void castHanamiVines(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        LivingEntity target = SpellTargeting.raycastEntity(caster, 16.0);
        Vec3 end = target != null
                ? SpellTargeting.centerOf(target)
                : SpellTargeting.aimEnd(caster, 16.0);
        SpellTargeting.spawnBeam(level, caster.getEyePosition(), end,
                ParticleTypes.SPORE_BLOSSOM_AIR, 24);
        SpellVfx.beam(caster, end, SpellVfx.GREEN);
        if (target == null || SpellTargeting.isAlly(caster, target)) {
            return;
        }
        target.hurt(level.damageSources().indirectMagic(caster, caster), 2.0F);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                40, 4, false, false, true));
        target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN,
                40, 1, false, false, true));
        SpellVfx.impact(level, end, 1.2, SpellVfx.GREEN, 14);
        level.playSound(null, end.x, end.y, end.z,
                SoundEvents.GRASS_BREAK, SoundSource.PLAYERS, 1.2F, 0.8F);
    }

    private static void castHanamiBarrier(ServerPlayer caster, PlayerProfile profile) {
        openShield(caster, profile);
        SpellVfx.aura(caster, SpellVfx.GREEN, 30);
        SpellVfx.ring(caster.serverLevel(), caster.position(), 2.0,
                SpellVfx.GREEN, 20);
    }

    private static void castHanamiFlowerField(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        Vec3 center = caster.position();
        SpellVfx.ring(level, center, 6.0, SpellVfx.POISON, 26);
        SpellVfx.domain(level, center, 6.0, SpellVfx.POISON, 36);
        for (LivingEntity enemy : enemiesAround(caster, center, 6.0)) {
            enemy.hurt(level.damageSources().indirectMagic(caster, caster), 2.0F);
            enemy.addEffect(new MobEffectInstance(MobEffects.POISON,
                    60, 0, false, false, true));
            enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                    40, 1, false, false, true));
        }
        level.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR,
                center.x, center.y + 0.5, center.z, 60, 2.0, 0.4, 2.0, 0.02);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.GRASS_BREAK, SoundSource.PLAYERS, 1.4F, 0.6F);
    }

    private static void castHanamiUltimate(ServerPlayer caster, PlayerProfile profile) {
        SpellVfx.aura(caster, SpellVfx.POISON, 36);
        MatchManager.INSTANCE.startDomain(caster, profile,
                ArcaneClash.id("hanami_ultimate"));
    }

    private static void castTodoBoogieWoogie(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        for (LivingEntity enemy : enemiesInRadius(caster, 14.0)) {
            if (enemy instanceof ServerPlayer target) {
                Vec3 casterPos = caster.position();
                Vec3 targetPos = target.position();
                if (!safeSwapDestination(caster, targetPos)
                        || !safeSwapDestination(target, casterPos)) {
                    caster.displayClientMessage(Component.translatable(
                                    "game.arcane_clash.swap_blocked")
                            .withStyle(ChatFormatting.RED), true);
                    return;
                }
                caster.teleportTo(level, targetPos.x, targetPos.y, targetPos.z,
                        caster.getYRot(), caster.getXRot());
                target.teleportTo(level, casterPos.x, casterPos.y, casterPos.z,
                        target.getYRot(), target.getXRot());
                target.addEffect(new MobEffectInstance(MobEffects.CONFUSION,
                        40, 0, false, false, true));
                SpellVfx.ring(level, caster.position(), 1.4, SpellVfx.GOLD, 18);
                SpellVfx.ring(level, target.position(), 1.4, SpellVfx.GOLD, 18);
                level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                        SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.4F);
                return;
            }
        }
        caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,
                60, 1, false, false, true));
        SpellVfx.aura(caster, SpellVfx.GOLD, 24);
    }

    private static void castTodoUltimate(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        ServerPlayer nearest = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity enemy : enemiesInRadius(caster, 20.0)) {
            if (enemy instanceof ServerPlayer target
                    && target.distanceToSqr(caster) < best) {
                best = target.distanceToSqr(caster);
                nearest = target;
            }
        }
        if (nearest == null) {
            SpellVfx.aura(caster, SpellVfx.GOLD, 28);
            return;
        }
        Vec3 casterPos = caster.position();
        Vec3 targetPos = nearest.position();
        if (!safeSwapDestination(caster, targetPos)
                || !safeSwapDestination(nearest, casterPos)) {
            caster.displayClientMessage(Component.translatable(
                            "game.arcane_clash.swap_blocked")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        caster.teleportTo(level, targetPos.x, targetPos.y, targetPos.z,
                caster.getYRot(), caster.getXRot());
        nearest.teleportTo(level, casterPos.x, casterPos.y, casterPos.z,
                nearest.getYRot(), nearest.getXRot());
        // Resonance hits both ends of the swap.
        for (LivingEntity enemy : enemiesAround(caster, targetPos, 5.0)) {
            enemy.hurt(level.damageSources().indirectMagic(caster, caster), 6.0F);
            enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                    60, 2, false, false, true));
        }
        for (LivingEntity enemy : enemiesAround(caster, casterPos, 5.0)) {
            enemy.hurt(level.damageSources().indirectMagic(caster, caster), 6.0F);
            enemy.addEffect(new MobEffectInstance(MobEffects.CONFUSION,
                    60, 0, false, false, true));
        }
        nearest.addEffect(new MobEffectInstance(MobEffects.CONFUSION,
                60, 0, false, false, true));
        SpellVfx.ring(level, caster.position(), 5.0, SpellVfx.GOLD, 26);
        SpellVfx.ring(level, casterPos, 5.0, SpellVfx.GOLD, 26);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.4F, 0.7F);
    }

    private static void castDagonTide(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        LivingEntity target = SpellTargeting.raycastEntity(caster, 18.0);
        Vec3 center = target != null
                ? SpellTargeting.centerOf(target)
                : SpellTargeting.aimEnd(caster, 18.0);
        SpellVfx.impact(level, center, 3.2, SpellVfx.WATER, 15);
        SpellVfx.ring(level, center, 4.6, SpellVfx.WATER, 24);
        for (LivingEntity enemy : enemiesAround(caster, center, 4.8)) {
            enemy.hurt(level.damageSources().indirectMagic(caster, caster), 4.0F);
            enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                    60, 2, false, false, true));
        }
        level.sendParticles(ParticleTypes.SPLASH,
                center.x, center.y + 0.5, center.z, 50, 1.2, 0.4, 1.2, 0.1);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.BUCKET_EMPTY, SoundSource.PLAYERS, 1.2F, 0.8F);
    }

    private static void castDagonWaterPressure(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        LivingEntity target = SpellTargeting.raycastEntity(caster, 16.0);
        Vec3 end = target != null
                ? SpellTargeting.centerOf(target)
                : SpellTargeting.aimEnd(caster, 16.0);
        SpellTargeting.spawnBeam(level, caster.getEyePosition(), end,
                ParticleTypes.SPLASH, 30);
        SpellVfx.beam(caster, end, SpellVfx.WATER);
        if (target == null || SpellTargeting.isAlly(caster, target)) {
            return;
        }
        target.hurt(level.damageSources().indirectMagic(caster, caster), 7.0F);
        Vec3 away = target.position().subtract(caster.position());
        if (away.lengthSqr() > 0.01) {
            away = away.normalize().scale(1.0);
            target.push(away.x, 0.3, away.z);
        }
        SpellVfx.impact(level, end, 1.4, SpellVfx.WATER, 16);
        level.playSound(null, end.x, end.y, end.z,
                SoundEvents.BUCKET_EMPTY, SoundSource.PLAYERS, 1.4F, 0.6F);
    }

    private static boolean safeSwapDestination(ServerPlayer player, Vec3 destination) {
        AABB moved = player.getBoundingBox().move(destination.subtract(player.position()));
        return player.level().noCollision(player, moved);
    }

    private static void castDagonUltimate(ServerPlayer caster, PlayerProfile profile) {
        SpellVfx.aura(caster, SpellVfx.WATER, 36);
        MatchManager.INSTANCE.startDomain(caster, profile,
                ArcaneClash.id("dagon_ultimate"));
    }

    // ------------------------------------------------------------------
    // P4 muggle gear
    // ------------------------------------------------------------------

    private static void castJacobPistol(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        LivingEntity target = SpellTargeting.raycastEntity(caster, 24.0);
        Vec3 end = target != null
                ? SpellTargeting.centerOf(target)
                : SpellTargeting.aimEnd(caster, 24.0);
        SpellTargeting.spawnBeam(level, caster.getEyePosition(), end,
                ParticleTypes.CRIT, 20);
        SpellVfx.beam(caster, end, SpellVfx.GOLD);
        if (target != null && !SpellTargeting.isAlly(caster, target)) {
            target.hurt(level.damageSources().indirectMagic(caster, caster), 5.0F);
            SpellVfx.impact(level, end, 1.0, SpellVfx.GOLD, 12);
        }
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.8F, 1.6F);
    }

    private static void castJacobBread(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        LivingEntity target = SpellTargeting.raycastEntity(caster, 14.0);
        Vec3 end = target != null
                ? SpellTargeting.centerOf(target)
                : SpellTargeting.aimEnd(caster, 14.0);
        SpellVfx.impact(level, end, 1.2, SpellVfx.GOLD, 12);
        if (target != null && !SpellTargeting.isAlly(caster, target)) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                    60, 2, false, false, true));
            target.addEffect(new MobEffectInstance(MobEffects.CONFUSION,
                    60, 0, false, false, true));
        }
        level.sendParticles(ParticleTypes.ITEM_SLIME,
                end.x, end.y, end.z, 18, 0.4, 0.4, 0.4, 0.05);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    private static void castJacobLuckyCharm(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,
                100, 1, false, false, true));
        caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,
                100, 0, false, false, true));
        SpellVfx.aura(caster, SpellVfx.GOLD, 26);
        level.sendParticles(ParticleTypes.END_ROD,
                caster.getX(), caster.getY() + 1.0, caster.getZ(),
                20, 0.5, 0.7, 0.5, 0.03);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.8F);
    }

    private static void castJacobSmoke(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        Vec3 center = caster.position();
        for (LivingEntity enemy : enemiesAround(caster, center, 6.0)) {
            enemy.addEffect(new MobEffectInstance(MobEffects.BLINDNESS,
                    80, 0, false, false, true));
            enemy.addEffect(new MobEffectInstance(MobEffects.CONFUSION,
                    80, 0, false, false, true));
        }
        SpellVfx.domain(level, center, 6.0, SpellVfx.SHADOW, 34);
        SpellVfx.ring(level, center, 6.0, SpellVfx.SHADOW, 22);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                center.x, center.y + 0.5, center.z, 60, 2.0, 0.6, 2.0, 0.02);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    private static void castJacobUltimate(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        Vec3 center = caster.position();
        // Fresh bread for allies, stale crumbs for everyone else.
        for (ServerPlayer ally : playersInRadius(caster, 8.0, true)) {
            ally.addEffect(new MobEffectInstance(MobEffects.SATURATION, 100, 1));
            ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0));
            SpellVfx.aura(ally, SpellVfx.GOLD, 20);
        }
        for (LivingEntity enemy : enemiesAround(caster, center, 8.0)) {
            enemy.hurt(level.damageSources().indirectMagic(caster, caster), 6.0F);
            enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                    100, 2, false, false, true));
            enemy.addEffect(new MobEffectInstance(MobEffects.HUNGER, 200, 1));
            enemy.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
        }
        SpellVfx.domain(level, center, 8.0, SpellVfx.GOLD, 44);
        SpellVfx.ring(level, center, 8.0, SpellVfx.GOLD, 28);
        level.sendParticles(ParticleTypes.ITEM_SLIME,
                center.x, center.y + 1.0, center.z, 80, 3.0, 1.0, 3.0, 0.05);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.2F, 1.0F);
    }

    private static void castArthurShockBaton(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        LivingEntity target = SpellTargeting.raycastEntity(caster, 12.0);
        Vec3 end = target != null
                ? SpellTargeting.centerOf(target)
                : SpellTargeting.aimEnd(caster, 12.0);
        SpellTargeting.spawnBeam(level, caster.getEyePosition(), end,
                ParticleTypes.ELECTRIC_SPARK, 22);
        SpellVfx.beam(caster, end, SpellVfx.CYAN);
        if (target != null && !SpellTargeting.isAlly(caster, target)) {
            target.hurt(level.damageSources().indirectMagic(caster, caster), 4.0F);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                    40, 4, false, false, true));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,
                    60, 1, false, false, true));
            SpellVfx.impact(level, end, 1.1, SpellVfx.CYAN, 13);
        }
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.7F, 1.6F);
    }

    private static void castArthurTape(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        caster.setAbsorptionAmount(Math.max(caster.getAbsorptionAmount(), 8.0F));
        caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,
                100, 0, false, false, true));
        SpellVfx.aura(caster, SpellVfx.CYAN, 24);
        SpellVfx.shield(caster, SpellVfx.CYAN, 20);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 1.0F, 1.2F);
    }

    private static void castArthurCarCharge(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        Vec3 center = SpellTargeting.aimEnd(caster, 10.0);
        SpellVfx.impact(level, center, 2.8, SpellVfx.GOLD, 16);
        SpellVfx.ring(level, center, 3.6, SpellVfx.GOLD, 22);
        for (LivingEntity enemy : enemiesAround(caster, center, 4.0)) {
            enemy.hurt(level.damageSources().indirectMagic(caster, caster), 6.0F);
            Vec3 away = enemy.position().subtract(center);
            if (away.lengthSqr() > 0.01) {
                away = away.normalize().scale(1.0);
                enemy.push(away.x, 0.3, away.z);
            }
        }
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.MINECART_RIDING, SoundSource.PLAYERS, 1.2F, 0.8F);
    }

    private static void castArthurWrench(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        caster.heal(6.0F);
        caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,
                80, 1, false, false, true));
        SpellVfx.aura(caster, SpellVfx.GREEN, 24);
        level.sendParticles(ParticleTypes.HEART,
                caster.getX(), caster.getY() + 1.0, caster.getZ(),
                18, 0.5, 0.7, 0.5, 0.05);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.8F, 1.2F);
    }

    private static void castArthurUltimate(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        Vec3 start = caster.position();
        Vec3 dir = caster.getLookAngle();
        List<LivingEntity> hits = new ArrayList<>();
        // Drive the Anglia forward, hitting everything along the charge lane.
        for (double travelled = 0.0; travelled <= 8.0; travelled += 1.0) {
            Vec3 point = start.add(dir.scale(travelled));
            for (LivingEntity enemy : enemiesAround(caster, point, 2.2)) {
                if (!hits.contains(enemy)) {
                    hits.add(enemy);
                }
            }
            SpellVfx.impact(level, point.add(0.0, 0.2, 0.0), 0.9, SpellVfx.GOLD, 7);
        }
        for (LivingEntity enemy : hits) {
            enemy.hurt(level.damageSources().indirectMagic(caster, caster), 10.0F);
            Vec3 away = enemy.position().subtract(start);
            if (away.lengthSqr() > 0.01) {
                away = away.normalize().scale(1.3);
                enemy.push(away.x, 0.4, away.z);
            }
        }
        SpellTargeting.safeTeleport(caster, start, dir, 8.0);
        SpellVfx.ring(level, caster.position(), 6.0, SpellVfx.GOLD, 30);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.MINECART_RIDING, SoundSource.PLAYERS, 1.6F, 0.6F);
    }

    private static void castMahitoUltimate(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        SpellVfx.hands(level, caster.position().add(caster.getLookAngle().scale(3.0)),
                1.25, SpellVfx.VIOLET, 50);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.4F, 0.6F);
        MatchManager.INSTANCE.startDomain(caster, profile,
                ArcaneClash.id("mahito_ultimate"));
    }

    private static void castSukunaUltimate(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        SpellVfx.shrine(level,
                caster.position().add(caster.getLookAngle().scale(3.0)),
                caster.getYRot(), 1.3, SpellVfx.CRIMSON, 58);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.8F, 0.4F);
        MatchManager.INSTANCE.startDomain(caster, profile,
                ArcaneClash.id("sukuna_ultimate"));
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
        // Enemy familiars count as valid area targets even though they are not
        // match participants.
        for (NaginiEntity nagini : level.getEntitiesOfClass(NaginiEntity.class,
                caster.getBoundingBox().inflate(radius + 4.0))) {
            if (nagini.isAlive() && !nagini.isOwnedBy(caster)
                    && nagini.position().distanceToSqr(caster.position()) <= radiusSquared) {
                result.add(nagini);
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

    private static void castRennervate(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        profile.stunUntil = 0L;
        profile.stunTier = 0;
        profile.resetResilience();
        for (Holder<MobEffect> effect : List.of(
                MobEffects.MOVEMENT_SLOWDOWN,
                MobEffects.DIG_SLOWDOWN,
                MobEffects.WEAKNESS,
                MobEffects.BLINDNESS,
                MobEffects.DARKNESS,
                MobEffects.CONFUSION,
                MobEffects.LEVITATION)) {
            caster.removeEffect(effect);
        }
        SpellVfx.aura(caster, SpellVfx.GREEN, 26);
        SpellVfx.rune(caster, caster, SpellVfx.GREEN);
        level.sendParticles(ParticleTypes.HEART,
                caster.getX(), caster.getY() + 1.0, caster.getZ(),
                20, 0.5, 0.7, 0.5, 0.05);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9F, 1.5F);
    }

    private static void castTarantallegra(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        LivingEntity target = SpellTargeting.raycastEntity(caster, 14.0);
        Vec3 end = target != null
                ? SpellTargeting.centerOf(target)
                : SpellTargeting.aimEnd(caster, 14.0);
        SpellTargeting.spawnBeam(level, caster.getEyePosition(), end, ParticleTypes.WITCH, 22);
        SpellVfx.beam(caster, end, SpellVfx.PURPLE);
        if (target == null || SpellTargeting.isAlly(caster, target)) {
            return;
        }

        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2));
        target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 40, 0));
        double angle = caster.getRandom().nextDouble() * Math.PI * 2.0;
        target.push(Math.cos(angle) * 0.25, 0.1, Math.sin(angle) * 0.25);
        SpellVfx.impact(level, SpellTargeting.centerOf(target), 1.0, SpellVfx.PURPLE, 12);
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.9F, 1.4F);
    }

    private static void castReducto(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        LivingEntity target = SpellTargeting.raycastEntity(caster, 18.0);
        Vec3 center = target != null
                ? SpellTargeting.centerOf(target)
                : SpellTargeting.aimEnd(caster, 18.0);
        SpellTargeting.spawnBeam(level, caster.getEyePosition(), center,
                ParticleTypes.EXPLOSION, 26);
        SpellVfx.impact(level, center, 3.0, SpellVfx.FIRE, 16);
        SpellVfx.ring(level, center, 3.2, SpellVfx.FIRE, 20);
        for (LivingEntity enemy : enemiesAround(caster, center, 3.2)) {
            enemy.hurt(level.damageSources().indirectMagic(caster, caster), 7.0F);
            Vec3 away = enemy.position().subtract(center);
            enemy.knockback(0.45, away.x, away.z);
        }
        level.sendParticles(ParticleTypes.EXPLOSION,
                center.x, center.y + 0.5, center.z, 12, 0.6, 0.4, 0.6, 0.05);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.0F, 1.2F);
    }

    private static void castDiffindo(ServerPlayer caster, PlayerProfile profile) {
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

        SpellVfx.impact(level, end, 1.1, SpellVfx.CRIMSON, 13);
        SpellVfx.ratioSlash(caster, end, 1.1, SpellVfx.CRIMSON, 26);
        target.hurt(level.damageSources().indirectMagic(caster, caster), 6.0F);
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.1F, 1.2F);
    }

    private static void castDisillusionment(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        caster.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 50, 0,
                false, false, true));
        SpellVfx.aura(caster, SpellVfx.CYAN, 24);
        SpellVfx.ring(level, caster.position(), 1.4, SpellVfx.CYAN, 16);
        level.sendParticles(ParticleTypes.CLOUD,
                caster.getX(), caster.getY() + 1.0, caster.getZ(),
                30, 0.5, 0.8, 0.5, 0.08);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 0.8F);
    }

    private static void castObliviate(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        LivingEntity target = SpellTargeting.raycastEntity(caster, 18.0);
        Vec3 end = target != null
                ? SpellTargeting.centerOf(target)
                : SpellTargeting.aimEnd(caster, 18.0);
        SpellTargeting.spawnBeam(level, caster.getEyePosition(), end,
                ParticleTypes.ENCHANT, 28);
        SpellVfx.beam(caster, end, SpellVfx.VIOLET);
        if (!(target instanceof ServerPlayer victim)
                || SpellTargeting.isAlly(caster, victim)) {
            return;
        }

        MatchManager.INSTANCE.silence(victim, 60);
        victim.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60, 0));
        SpellVfx.rune(caster, victim, SpellVfx.VIOLET);
        SpellVfx.impact(level, end, 1.1, SpellVfx.VIOLET, 13);
        level.playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 0.7F);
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
            entity.hurt(level.damageSources().explosion(caster, caster), damage);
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
        long now = level.getGameTime();
        profile.barrierUntil = now + 60;
        profile.barrierReduction = 0.3;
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
    // Character signature basics (docs/balance_v1.1.md 3.2)
    // ------------------------------------------------------------------

    /** Yuji: close-range cursed-energy strike; Black Flash refunds and resets it. */
    private static void castYujiHeavyStrike(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        LivingEntity target = SpellTargeting.raycastEntity(caster, 3.6);
        Vec3 center = target != null
                ? SpellTargeting.centerOf(target)
                : SpellTargeting.aimEnd(caster, 3.6);
        SpellVfx.impact(level, center, 1.5, SpellVfx.CRIMSON, 12);
        if (target == null || SpellTargeting.isAlly(caster, target)) {
            return;
        }
        boolean guaranteed = profile.blackFlashCharges > 0;
        boolean blackFlash = guaranteed
                || caster.getRandom().nextFloat() < CombatTuning.BLACK_FLASH_CHANCE;
        target.hurt(level.damageSources().indirectMagic(caster, caster), 5.0F);
        if (!blackFlash) {
            return;
        }
        BlackFlash.spawnEffect(target);
        if (target.isAlive()) {
            target.invulnerableTime = 0;
            target.hurt(level.damageSources().generic(), 7.5F);
        }
        if (guaranteed) {
            profile.blackFlashCharges--;
            if (profile.blackFlashCharges == 0) {
                Spell ultimate = profile.playerClass() == null
                        ? null : profile.playerClass().ultimate();
                if (ultimate != null) {
                    profile.cooldowns.put(ultimate.id(),
                            level.getGameTime() + profile.cooldownTicks(ultimate));
                }
            }
        }
        // Black Flash refills cursed energy and refreshes this technique.
        profile.mana = profile.maxResource();
        profile.cooldowns.remove(ArcaneClash.id("yuji_heavy_strike"));
    }

    /** Nobara: straw-doll nail that erodes the target; already-eroded targets take more. */
    private static void castNobaraStrawDoll(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        LivingEntity target = SpellTargeting.raycastEntity(caster, 20.0);
        Vec3 end = target != null
                ? SpellTargeting.centerOf(target)
                : SpellTargeting.aimEnd(caster, 20.0);
        SpellVfx.beam(caster, end, SpellVfx.CRIMSON);
        SpellVfx.nails(caster, end, 0.9, SpellVfx.CRIMSON, 18);
        if (target == null || SpellTargeting.isAlly(caster, target)) {
            return;
        }
        boolean eroded = target.hasEffect(MobEffects.WITHER);
        target.hurt(level.damageSources().indirectMagic(caster, caster),
                eroded ? 6.0F : 4.0F);
        target.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 0));
        target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0));
        level.sendParticles(ParticleTypes.CRIT,
                target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                18, 0.35, 0.4, 0.35, 0.1);
    }

    /** Nanami: 7:3 slash; bonus damage on unshielded targets, weak against shields. */
    private static void castNanamiRatioTechnique(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        LivingEntity target = SpellTargeting.raycastEntity(caster, 14.0);
        Vec3 center = target != null
                ? SpellTargeting.centerOf(target)
                : SpellTargeting.aimEnd(caster, 14.0);
        SpellVfx.ratioSlash(caster, center, 1.0, SpellVfx.GOLD, 14);
        if (target == null || SpellTargeting.isAlly(caster, target)) {
            return;
        }
        float damage = 4.0F;
        boolean shielded = target instanceof ServerPlayer other
                && MatchManager.INSTANCE.profile(other) != null
                && MatchManager.INSTANCE.profile(other).shield > 0.0;
        if (!shielded) {
            damage += Math.min(4.0F, target.getMaxHealth() * 0.15F);
        }
        target.hurt(level.damageSources().indirectMagic(caster, caster), damage);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK,
                target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                6, 0.2, 0.3, 0.2, 0.02);
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 1.1F);
    }

    /** Mahito: idle transfiguration touch; short damage plus a control debuff mix. */
    private static void castMahitoIdleTransfiguration(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        LivingEntity target = SpellTargeting.raycastEntity(caster, 3.5);
        Vec3 center = target != null
                ? SpellTargeting.centerOf(target)
                : SpellTargeting.aimEnd(caster, 3.5);
        SpellVfx.hands(level, center, 1.1, SpellVfx.VIOLET, 16);
        if (target == null || SpellTargeting.isAlly(caster, target)) {
            return;
        }
        target.hurt(level.damageSources().indirectMagic(caster, caster), 2.0F);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
        target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0));
        level.sendParticles(ParticleTypes.SOUL,
                target.getX(), target.getY() + 1.0, target.getZ(),
                20, 0.4, 0.6, 0.4, 0.02);
    }

    /** Sukuna: dismantling slash that cuts through shields (see SpellTags). */
    private static void castSukunaDismantle(ServerPlayer caster, PlayerProfile profile) {
        ServerLevel level = caster.serverLevel();
        LivingEntity target = SpellTargeting.raycastEntity(caster, 16.0);
        Vec3 end = target != null
                ? SpellTargeting.centerOf(target)
                : SpellTargeting.aimEnd(caster, 16.0);
        SpellVfx.beam(caster, end, SpellVfx.CRIMSON, 10);
        SpellVfx.impact(level, end, 1.8, SpellVfx.CRIMSON, 12);
        if (target == null || SpellTargeting.isAlly(caster, target)) {
            return;
        }
        target.hurt(level.damageSources().indirectMagic(caster, caster), 6.0F);
        target.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0));
        level.sendParticles(ParticleTypes.CRIT,
                target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                24, 0.4, 0.5, 0.4, 0.12);
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.2F, 0.7F);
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
                    victim.hurt(level.damageSources().magic(), 14.0F);
                    applyAvadaBacklash(caster, profile);
                    return;
                }

                long now = level.getGameTime();
                if (victimProfile.shield > 0 && now <= victimProfile.shieldExpireTick) {
                    // 改制阿瓦达 is a shatter: clear the shield, apply the
                    // normal 3-second break lock, and let the damage through.
                    victimProfile.breakShield(now);
                    ShieldTags.clear(victim);
                    ShieldAttributes.remove(victim);
                    victim.displayClientMessage(Component.translatable(
                            "spell.arcane_clash.avada.shield_broken"), true);
                }

                double multiplier = 1.0;
                PlayerClass victimClass = victimProfile.playerClass();
                if (victimClass != null && victimClass.passive() != null) {
                    multiplier = victimClass.passive().deathCurseDamageMultiplier(victimProfile);
                }

                float maxHealth = victim.getMaxHealth();
                if (victim.getHealth() <= maxHealth * 0.35F) {
                    MatchManager.INSTANCE.killByDeathCurse(victim);
                } else {
                    // Above 35%: high damage but no execution.
                    victim.hurt(level.damageSources().magic(), (float) (14.0 * multiplier));
                }
                applyAvadaBacklash(caster, profile);
                return;
            }

            target.hurt(level.damageSources().magic(), 14.0F);
            applyAvadaBacklash(caster, profile);
        }

        private static void applyAvadaBacklash(ServerPlayer caster, PlayerProfile profile) {
            // 8-second, -40% defense backlash: DamageTakenMixin amplifies all
            // incoming damage while this timestamp is active.
            profile.defenseDropUntil = caster.serverLevel().getGameTime() + 160;
            caster.displayClientMessage(Component.translatable(
                            "spell.arcane_clash.avada.backlash")
                    .withStyle(ChatFormatting.RED), true);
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

    /** Wraps a spell and restricts it to one character class. */
    private record ClassBoundSpell(SimpleSpell delegate,
                                   String classPath) implements Spell {
        @Override
        public ResourceLocation id() {
            return delegate.id();
        }

        @Override
        public int manaCost() {
            return delegate.manaCost();
        }

        @Override
        public int cooldownTicks() {
            return delegate.cooldownTicks();
        }

        @Override
        public SpellKind kind() {
            return delegate.kind();
        }

        @Override
        public int channelTicks() {
            return delegate.channelTicks();
        }

        @Override
        public boolean requiresPermission() {
            return delegate.requiresPermission();
        }

        @Override
        public int effectRadius() {
            return delegate.effectRadius();
        }

        @Override
        public boolean immobilizesCaster() {
            return delegate.immobilizesCaster();
        }

        @Override
        public boolean canUseClass(PlayerClass playerClass) {
            return playerClass != null
                    && classPath.equals(playerClass.id().getPath());
        }

        @Override
        public void cast(ServerPlayer caster, PlayerProfile profile) {
            delegate.cast(caster, profile);
        }
    }
}
