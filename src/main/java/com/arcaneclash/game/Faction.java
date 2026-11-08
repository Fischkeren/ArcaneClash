package com.arcaneclash.game;

import com.arcaneclash.classsystem.Theme;
import net.minecraft.network.chat.Component;

/**
 * Content alignment of a class. Match teams (red/blue) stay independent;
 * factions decide which spell pool, resource and item rules apply.
 */
public enum Faction {
    WIZARD(Theme.HOGWARTS, "wizard", ResourceKind.MANA,
            true, true, false),
    DEATH_EATER(Theme.HOGWARTS, "death_eater", ResourceKind.MANA,
            true, true, false),
    MUGGLE(Theme.HOGWARTS, "muggle", ResourceKind.NONE,
            false, true, true),
    JUJUTSU(Theme.JUJUTSU, "jujutsu", ResourceKind.CURSED_ENERGY,
            true, false, false);

    private final Theme theme;
    private final String id;
    private final ResourceKind resource;
    private final boolean hasSpellPool;
    private final boolean canUseMagicItems;
    private final boolean canUseMuggleGear;

    Faction(Theme theme, String id, ResourceKind resource,
            boolean hasSpellPool, boolean canUseMagicItems, boolean canUseMuggleGear) {
        this.theme = theme;
        this.id = id;
        this.resource = resource;
        this.hasSpellPool = hasSpellPool;
        this.canUseMagicItems = canUseMagicItems;
        this.canUseMuggleGear = canUseMuggleGear;
    }

    public Theme theme() {
        return theme;
    }

    public String id() {
        return id;
    }

    public ResourceKind resource() {
        return resource;
    }

    public boolean hasSpellPool() {
        return hasSpellPool;
    }

    public boolean canUseMagicItems() {
        return canUseMagicItems;
    }

    public boolean canUseMuggleGear() {
        return canUseMuggleGear;
    }

    public String translationKey() {
        return "faction.arcane_clash." + id;
    }

    public Component displayName() {
        return Component.translatable(translationKey());
    }

    public static Faction byId(String id) {
        for (Faction faction : values()) {
            if (faction.id.equalsIgnoreCase(id)) {
                return faction;
            }
        }
        return null;
    }
}
