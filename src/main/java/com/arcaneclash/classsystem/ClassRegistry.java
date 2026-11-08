package com.arcaneclash.classsystem;

import com.arcaneclash.game.Faction;
import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ClassRegistry {
    private static final Map<ResourceLocation, PlayerClass> CLASSES = new LinkedHashMap<>();

    private ClassRegistry() {
    }

    public static void register(PlayerClass playerClass) {
        PlayerClass previous = CLASSES.putIfAbsent(playerClass.id(), playerClass);
        if (previous != null) {
            throw new IllegalStateException("Duplicate class id: " + playerClass.id());
        }
    }

    public static PlayerClass get(ResourceLocation id) {
        return id == null ? null : CLASSES.get(id);
    }

    public static Collection<PlayerClass> all() {
        return Collections.unmodifiableCollection(CLASSES.values());
    }

    public static List<PlayerClass> byTheme(Theme theme) {
        return CLASSES.values().stream().filter(c -> c.faction().theme() == theme).toList();
    }

    public static List<PlayerClass> byFaction(Faction faction) {
        return CLASSES.values().stream().filter(c -> c.faction() == faction).toList();
    }

    public static List<PlayerClass> byHouse(Faction faction, House house) {
        return CLASSES.values().stream()
                .filter(c -> c.faction() == faction && c.house() == house)
                .toList();
    }

    public static PlayerClass defaultClass() {
        PlayerClass harry = get(com.arcaneclash.ArcaneClash.id("harry_potter"));
        if (harry != null) {
            return harry;
        }
        return CLASSES.values().stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("No classes registered"));
    }
}
