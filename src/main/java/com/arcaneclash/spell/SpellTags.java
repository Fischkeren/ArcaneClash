package com.arcaneclash.spell;

import com.arcaneclash.ArcaneClash;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Spell metadata registry for the V1.1 shield rules. Keeping tags here avoids
 * changing every spell constructor and lets legacy spells be tagged in one
 * place while the catalog is migrated.
 */
public final class SpellTags {
    private static final Map<ResourceLocation, SpellTag> TAGS = new HashMap<>();
    private static final Map<ResourceLocation, ShieldInteraction> INTERACTIONS = new HashMap<>();
    private static final Set<ResourceLocation> BASE_SPELLS = new HashSet<>();
    private static boolean initialized;

    private SpellTags() {
    }

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;

        // Wizard control / utility.
        tag("stupefy", SpellTag.CONTROL);
        tag("expelliarmus", SpellTag.CONTROL);
        tag("incarcerous", SpellTag.CONTROL);
        tag("petrificus", SpellTag.CONTROL);
        tag("leviosa", SpellTag.CONTROL);
        tag("imperio", SpellTag.CONTROL);
        tag("crucio", SpellTag.CONTROL);

        tag("protego", SpellTag.UTILITY);
        tag("episkey", SpellTag.UTILITY);
        tag("apparition", SpellTag.UTILITY);
        tag("lumos", SpellTag.UTILITY);
        tag("nox", SpellTag.UTILITY);
        tag("alohomora", SpellTag.UTILITY);
        tag("finite_incantatem", SpellTag.UTILITY);
        tag("dark_mark", SpellTag.UTILITY);
        tag("rennervate", SpellTag.UTILITY);
        tag("disillusionment", SpellTag.UTILITY);
        tag("obliviate", SpellTag.CONTROL);
        tag("tarantallegra", SpellTag.CONTROL);

        // Wizard damage.
        tag("incendio", SpellTag.DAMAGE);
        tag("sectumsempra", SpellTag.DAMAGE);
        tag("bombarda", SpellTag.DAMAGE);
        tag("avada_kedavra", SpellTag.DAMAGE);
        tag("reducto", SpellTag.DAMAGE);
        tag("diffindo", SpellTag.DAMAGE);

        // Jujutsu.
        tag("cursed_energy_reinforcement", SpellTag.UTILITY);
        tag("cursed_energy_discharge", SpellTag.DAMAGE);
        tag("cursed_energy_shield", SpellTag.UTILITY);
        tag("reverse_cursed_technique", SpellTag.UTILITY);
        tag("simple_domain", SpellTag.UTILITY);
        tag("black_flash", SpellTag.DAMAGE);
        tag("gojo_blue", SpellTag.DAMAGE);
        tag("gojo_red", SpellTag.DAMAGE);
        tag("gojo_purple", SpellTag.DAMAGE);
        tag("megumi_divine_dogs", SpellTag.DAMAGE);
        tag("megumi_nue", SpellTag.DAMAGE);
        tag("hanami_vines", SpellTag.CONTROL);
        tag("hanami_barrier", SpellTag.UTILITY);
        tag("hanami_flower_field", SpellTag.CONTROL);
        tag("todo_boogie_woogie", SpellTag.UTILITY);
        tag("todo_ultimate", SpellTag.CONTROL);
        tag("dagon_tide", SpellTag.CONTROL);
        tag("dagon_water_pressure", SpellTag.DAMAGE);
        tag("jacob_pistol", SpellTag.DAMAGE);
        tag("jacob_bread", SpellTag.CONTROL);
        tag("jacob_lucky_charm", SpellTag.UTILITY);
        tag("jacob_smoke", SpellTag.CONTROL);
        tag("arthur_shock_baton", SpellTag.CONTROL);
        tag("arthur_tape", SpellTag.UTILITY);
        tag("arthur_car_charge", SpellTag.DAMAGE);
        tag("arthur_wrench", SpellTag.UTILITY);
        tag("yuji_heavy_strike", SpellTag.DAMAGE);
        tag("nobara_straw_doll", SpellTag.DAMAGE);
        tag("nanami_ratio_technique", SpellTag.DAMAGE);
        tag("mahito_idle_transfiguration", SpellTag.CONTROL);
        tag("sukuna_dismantle", SpellTag.DAMAGE);

        interaction("avada_kedavra", ShieldInteraction.SHATTER);
        interaction("black_flash", ShieldInteraction.PENETRATE);
        interaction("sukuna_dismantle", ShieldInteraction.PENETRATE);

        // Basic spells remain castable while under Obliviate-style silence.
        base("alohomora");
        base("leviosa");
        base("petrificus");
        base("rennervate");
        base("tarantallegra");
        base("reducto");
        base("diffindo");
        base("disillusionment");
        base("obliviate");
        base("cursed_energy_reinforcement");
        base("cursed_energy_shield");
        base("cursed_energy_discharge");
    }

    private static void base(String path) {
        BASE_SPELLS.add(ArcaneClash.id(path));
    }

    private static void tag(String path, SpellTag tag) {
        TAGS.put(ArcaneClash.id(path), tag);
    }

    private static void interaction(String path, ShieldInteraction interaction) {
        INTERACTIONS.put(ArcaneClash.id(path), interaction);
    }

    public static SpellTag tag(ResourceLocation id) {
        return id == null ? SpellTag.DAMAGE : TAGS.getOrDefault(id, SpellTag.DAMAGE);
    }

    public static ShieldInteraction interaction(ResourceLocation id) {
        if (id == null) {
            return ShieldInteraction.NORMAL;
        }
        ShieldInteraction interaction = INTERACTIONS.get(id);
        return interaction == null ? ShieldInteraction.NORMAL : interaction;
    }

    public static boolean isBase(ResourceLocation id) {
        return id != null && BASE_SPELLS.contains(id);
    }
}
