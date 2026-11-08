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
                List.of("expelliarmus", "stupefy", "apparition", "protego"));
        register("cedric_digory", Faction.WIZARD, House.HUFFLEPUFF, ChatFormatting.YELLOW,
                120, 12.0, "cedric_hufflepuff_trait", "cedric_ultimate",
                List.of("episkey", "protego", "incarcerous", "stupefy"));
        register("luna_lovegood", Faction.WIZARD, House.RAVENCLAW, ChatFormatting.AQUA,
                110, 11.0, "luna_keen_eye", "luna_ultimate",
                List.of("lumos", "nox", "apparition", "stupefy"));
        register("severus_snape", Faction.WIZARD, House.SLYTHERIN, ChatFormatting.DARK_GREEN,
                110, 11.0, "snape_potions", "snape_ultimate",
                List.of("obstruction", "incarcerous", "stupefy", "protego"));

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

        // Muggles have no active casting or ultimate yet (gear system pending).
        register("jacob_kowalski", Faction.MUGGLE, House.NONE, ChatFormatting.GRAY,
                0, 0.0, "muggle_intuition", null, List.of());
        register("arthur_weasley", Faction.MUGGLE, House.NONE, ChatFormatting.GOLD,
                0, 0.0, "artifact_master", null, List.of());

        // Jujutsu Kaisen crossover characters (shared cursed-energy technique pool).
        register("yuji_itadori", Faction.JUJUTSU, House.NONE, ChatFormatting.RED,
                110, 11.0, "yuji_fist", "yuji_ultimate",
                List.of("cursed_energy_reinforcement", "cursed_energy_discharge",
                        "simple_domain", "reverse_cursed_technique"));
        register("nobara_kugisaki", Faction.JUJUTSU, House.NONE, ChatFormatting.LIGHT_PURPLE,
                100, 10.0, "nobara_resonance", "nobara_ultimate",
                List.of("cursed_energy_discharge", "cursed_energy_reinforcement",
                        "simple_domain", "reverse_cursed_technique"));
        register("kento_nanami", Faction.JUJUTSU, House.NONE, ChatFormatting.YELLOW,
                110, 11.0, "nanami_ratio", "nanami_ultimate",
                List.of("cursed_energy_reinforcement", "cursed_energy_discharge",
                        "simple_domain", "reverse_cursed_technique"));
        register("mahito", Faction.JUJUTSU, House.NONE, ChatFormatting.DARK_PURPLE,
                100, 10.0, "mahito_soul", "mahito_ultimate",
                List.of("cursed_energy_reinforcement", "cursed_energy_discharge",
                        "simple_domain", "reverse_cursed_technique"));
        register("ryomen_sukuna", Faction.JUJUTSU, House.NONE, ChatFormatting.DARK_RED,
                130, 13.0, "sukuna_pressure", "sukuna_ultimate",
                List.of("cursed_energy_reinforcement", "cursed_energy_discharge",
                        "simple_domain", "reverse_cursed_technique"));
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
