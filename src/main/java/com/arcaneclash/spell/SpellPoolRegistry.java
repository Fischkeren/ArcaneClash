package com.arcaneclash.spell;

import com.arcaneclash.game.Faction;
import net.minecraft.resources.ResourceLocation;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

public final class SpellPoolRegistry {
    private static final Map<Faction, SpellPool> BY_FACTION = new EnumMap<>(Faction.class);
    private static final Map<ResourceLocation, SpellPool> BY_ID = new LinkedHashMap<>();

    private SpellPoolRegistry() {
    }

    public static void register(SpellPool pool) {
        if (BY_FACTION.putIfAbsent(pool.faction(), pool) != null) {
            throw new IllegalStateException("Duplicate spell pool for faction: " + pool.faction());
        }
        BY_ID.put(pool.id(), pool);
    }

    /**
     * Registers a pool that is not a faction's primary shared pool (for
     * example the ancient-magic school). It is only reachable by id.
     */
    public static void registerExtra(SpellPool pool) {
        SpellPool previous = BY_ID.putIfAbsent(pool.id(), pool);
        if (previous != null) {
            throw new IllegalStateException("Duplicate spell pool id: " + pool.id());
        }
    }

    public static SpellPool get(Faction faction) {
        return faction == null ? null : BY_FACTION.get(faction);
    }

    public static SpellPool get(ResourceLocation id) {
        return id == null ? null : BY_ID.get(id);
    }

    public static Map<Faction, SpellPool> all() {
        return Collections.unmodifiableMap(BY_FACTION);
    }
}
