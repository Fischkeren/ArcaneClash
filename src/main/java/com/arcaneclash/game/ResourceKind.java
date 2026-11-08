package com.arcaneclash.game;

/**
 * Combat resource used by a faction. Wizards and Death Eaters use mana,
 * Jujutsu characters use cursed energy, and Muggles use gear instead.
 */
public enum ResourceKind {
    MANA("mana", "hud.arcane_clash.mana", "hud.arcane_clash.mana_bar"),
    CURSED_ENERGY("cursed_energy", "hud.arcane_clash.cursed_energy", "hud.arcane_clash.cursed_energy_bar"),
    NONE("none", "", "");

    private final String id;
    private final String labelKey;
    private final String barKey;

    ResourceKind(String id, String labelKey, String barKey) {
        this.id = id;
        this.labelKey = labelKey;
        this.barKey = barKey;
    }

    public String id() {
        return id;
    }

    public boolean hasResource() {
        return this != NONE;
    }

    public String labelKey() {
        return labelKey;
    }

    public String barKey() {
        return barKey;
    }
}
