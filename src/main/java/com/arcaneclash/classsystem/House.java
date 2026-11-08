package com.arcaneclash.classsystem;

import net.minecraft.network.chat.Component;

/**
 * Hogwarts house a wizard class belongs to. Non-wizard factions use
 * {@link #NONE}.
 */
public enum House {
    GRYFFINDOR("gryffindor"),
    SLYTHERIN("slytherin"),
    RAVENCLAW("ravenclaw"),
    HUFFLEPUFF("hufflepuff"),
    NONE("");

    private final String id;

    House(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public boolean isHouse() {
        return this != NONE;
    }

    public String translationKey() {
        return "house.arcane_clash." + id;
    }

    public Component displayName() {
        return Component.translatable(translationKey());
    }

    public static House byId(String id) {
        for (House house : values()) {
            if (house.id.equalsIgnoreCase(id)) {
                return house;
            }
        }
        return NONE;
    }
}
