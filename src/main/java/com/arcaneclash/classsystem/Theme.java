package com.arcaneclash.classsystem;

import net.minecraft.network.chat.Component;

/**
 * Content pack a class belongs to. Both packs share the same combat
 * framework; only their classes, spells and visual language differ.
 */
public enum Theme {
    HOGWARTS("hogwarts"),
    JUJUTSU("jujutsu");

    private final String id;

    Theme(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public String translationKey() {
        return "theme.arcane_clash." + id;
    }

    public Component displayName() {
        return Component.translatable(translationKey());
    }
}
