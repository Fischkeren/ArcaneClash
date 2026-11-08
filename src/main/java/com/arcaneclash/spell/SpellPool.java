package com.arcaneclash.spell;

import com.arcaneclash.game.Faction;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Shared spell pool of a faction. Every class in the faction can choose any
 * spell from this pool as part of its loadout.
 */
public record SpellPool(ResourceLocation id, Faction faction, List<ResourceLocation> spells) {
    public SpellPool {
        spells = List.copyOf(spells);
    }

    public boolean contains(ResourceLocation spellId) {
        return spells.contains(spellId);
    }

    public boolean isEmpty() {
        return spells.isEmpty();
    }
}
