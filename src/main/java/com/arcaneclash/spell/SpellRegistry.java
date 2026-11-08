package com.arcaneclash.spell;

import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class SpellRegistry {
    private static final Map<ResourceLocation, Spell> SPELLS = new LinkedHashMap<>();

    private SpellRegistry() {
    }

    public static void register(Spell spell) {
        Spell previous = SPELLS.putIfAbsent(spell.id(), spell);
        if (previous != null) {
            throw new IllegalStateException("Duplicate spell id: " + spell.id());
        }
    }

    public static Spell get(ResourceLocation id) {
        return id == null ? null : SPELLS.get(id);
    }

    public static Collection<Spell> all() {
        return Collections.unmodifiableCollection(SPELLS.values());
    }
}
