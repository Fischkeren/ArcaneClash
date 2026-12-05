package com.arcaneclash.classsystem;

import com.arcaneclash.ArcaneClash;
import com.arcaneclash.game.Faction;
import net.minecraft.ChatFormatting;

import java.util.List;

/**
 * Class catalog. Houses are categories, not classes: each house page lists
 * the actual characters belonging to that house.
 */
public final class ClassCatalog {
    private static boolean initialized;

    private ClassCatalog() {
    }

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;

        // Hogwarts houses.
        register("harry_potter", Faction.WIZARD, House.GRYFFINDOR, ChatFormatting.GOLD,
                110, 11.0, "harry_patronus_resonance", "expecto_patronum",
                List.of("expelliarmus", "stupefy", "apparition", "incendio"));
        register("hermione_granger", Faction.WIZARD, House.GRYFFINDOR, ChatFormatting.GOLD,
                100, 8.0, "hermione_study", "hermione_barrier",
                List.of("finite_incantatem", "expelliarmus", "incendio", "episkey"));
        register("cedric_digory", Faction.WIZARD, House.HUFFLEPUFF, ChatFormatting.YELLOW,
                120, 12.0, "cedric_hufflepuff_trait", "cedric_ultimate",
                List.of("episkey", "incendio", "incarcerous", "stupefy"));
        register("luna_lovegood", Faction.WIZARD, House.RAVENCLAW, ChatFormatting.AQUA,
                110, 11.0, "luna_keen_eye", "luna_ultimate",
                List.of("lumos", "nox", "apparition", "stupefy"));
        register("severus_snape", Faction.WIZARD, House.SLYTHERIN, ChatFormatting.DARK_GREEN,
                110, 11.0, "snape_potions", "snape_ultimate",
                List.of("incendio", "incarcerous", "stupefy", "finite_incantatem"));

        // Death Eaters.
        register("voldemort", Faction.DEATH_EATER, House.NONE, ChatFormatting.DARK_RED,
                120, 12.0, "voldemort_presence", "avada_kedavra",
                List.of("crucio", "imperio", "sectumsempra", "bombarda"));
        register("bellatrix", Faction.DEATH_EATER, House.NONE, ChatFormatting.RED,
                110, 11.0, "bellatrix_frenzy", "bellatrix_barrage",
                List.of("crucio", "sectumsempra", "bombarda", "imperio"));
        register("lucius_malfoy", Faction.DEATH_EATER, House.NONE, ChatFormatting.DARK_PURPLE,
                110, 11.0, "lucius_dueling_reflex", "lucius_ultimate",
                List.of("imperio", "crucio", "dark_mark", "sectumsempra"));
        register("barty_crouch_jr", Faction.DEATH_EATER, House.NONE, ChatFormatting.DARK_GRAY,
                100, 10.0, "barty_disguise", "barty_ultimate",
                List.of("crucio", "imperio", "sectumsempra", "bombarda"));

        // Muggle gear (P4): cooldown-only kit, no mana/cursed energy.
        register("jacob_kowalski", Faction.MUGGLE, House.NONE, ChatFormatting.GRAY,
                0, 0.0, "muggle_intuition", "jacob_ultimate",
                List.of("jacob_pistol", "jacob_bread", "jacob_lucky_charm",
                        "jacob_smoke"));
        register("arthur_weasley", Faction.MUGGLE, House.NONE, ChatFormatting.GOLD,
                0, 0.0, "artifact_master", "arthur_ultimate",
                List.of("arthur_shock_baton", "arthur_tape", "arthur_car_charge",
                        "arthur_wrench"));

        // Jujutsu Kaisen crossover characters (shared cursed-energy technique pool).
        register("yuji_itadori", Faction.JUJUTSU, House.NONE, ChatFormatting.RED,
                110, 11.0, "yuji_fist", "yuji_ultimate",
                List.of("yuji_heavy_strike", "cursed_energy_reinforcement",
                        "simple_domain", "reverse_cursed_technique"));
        register("nobara_kugisaki", Faction.JUJUTSU, House.NONE, ChatFormatting.LIGHT_PURPLE,
                100, 10.0, "nobara_resonance", "nobara_ultimate",
                List.of("nobara_straw_doll", "cursed_energy_discharge",
                        "cursed_energy_reinforcement", "simple_domain"));
        register("kento_nanami", Faction.JUJUTSU, House.NONE, ChatFormatting.YELLOW,
                110, 11.0, "nanami_ratio", "nanami_ultimate",
                List.of("nanami_ratio_technique", "cursed_energy_reinforcement",
                        "cursed_energy_discharge", "simple_domain"));
        register("mahito", Faction.JUJUTSU, House.NONE, ChatFormatting.DARK_PURPLE,
                100, 10.0, "mahito_soul", "mahito_ultimate",
                List.of("mahito_idle_transfiguration", "cursed_energy_reinforcement",
                        "cursed_energy_discharge", "simple_domain"));
        register("ryomen_sukuna", Faction.JUJUTSU, House.NONE, ChatFormatting.DARK_RED,
                100, 7.0, "sukuna_pressure", "sukuna_ultimate",
                List.of("sukuna_dismantle", "cursed_energy_reinforcement",
                        "cursed_energy_discharge", "simple_domain"));

        // P3 jujutsu characters.
        register("gojo_satoru", Faction.JUJUTSU, House.NONE, ChatFormatting.AQUA,
                100, 7.0, "gojo_infinity", "gojo_ultimate",
                List.of("gojo_blue", "gojo_red", "gojo_purple", "simple_domain"));
        register("megumi_fushiguro", Faction.JUJUTSU, House.NONE, ChatFormatting.DARK_AQUA,
                100, 7.0, "megumi_shadows", "megumi_ultimate",
                List.of("megumi_divine_dogs", "megumi_nue", "simple_domain",
                        "cursed_energy_discharge"));
        register("hanami", Faction.JUJUTSU, House.NONE, ChatFormatting.DARK_GREEN,
                100, 7.0, "hanami_nature", "hanami_ultimate",
                List.of("hanami_vines", "hanami_barrier", "hanami_flower_field",
                        "simple_domain"));
        register("aoi_todo", Faction.JUJUTSU, House.NONE, ChatFormatting.GOLD,
                100, 7.0, "todo_partner", "todo_ultimate",
                List.of("todo_boogie_woogie", "cursed_energy_reinforcement",
                        "simple_domain", "cursed_energy_discharge"));
        register("dagon", Faction.JUJUTSU, House.NONE, ChatFormatting.BLUE,
                100, 7.0, "dagon_aquatic", "dagon_ultimate",
                List.of("dagon_tide", "dagon_water_pressure", "simple_domain",
                        "cursed_energy_discharge"));
    }

    private static void register(String id, Faction faction, House house,
                                 ChatFormatting color, int maxResource, double regen,
                                 String passive, String ultimate, List<String> loadout) {
        ClassRegistry.register(new PlayerClass(
                ArcaneClash.id(id),
                faction,
                house,
                color,
                maxResource,
                regen,
                passive == null ? null : ArcaneClash.id(passive),
                ultimate == null ? null : ArcaneClash.id(ultimate),
                loadout.stream().map(ArcaneClash::id).toList()
        ));
    }
}
