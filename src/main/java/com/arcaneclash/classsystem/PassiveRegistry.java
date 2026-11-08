package com.arcaneclash.classsystem;

import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class PassiveRegistry {
    private static final Map<ResourceLocation, Passive> PASSIVES = new LinkedHashMap<>();

    private PassiveRegistry() {
    }

    public static void register(Passive passive) {
        Passive previous = PASSIVES.putIfAbsent(passive.id(), passive);
        if (previous != null) {
            throw new IllegalStateException("Duplicate passive id: " + passive.id());
        }
    }

    public static Passive get(ResourceLocation id) {
        return id == null ? null : PASSIVES.get(id);
    }

    public static Collection<Passive> all() {
        return Collections.unmodifiableCollection(PASSIVES.values());
    }
}
