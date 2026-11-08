package com.arcaneclash.classsystem;

import com.arcaneclash.game.Faction;
import com.arcaneclash.spell.Spell;
import com.arcaneclash.spell.SpellRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * A selectable class. Faction decides the shared spell pool and resource;
 * classes differ by their passive, ultimate and default loadout.
 */
public record PlayerClass(
        ResourceLocation id,
        Faction faction,
        House house,
        ChatFormatting color,
        int maxResource,
        double resourceRegenPerSecond,
        ResourceLocation passiveId,
        ResourceLocation ultimateId,
        List<ResourceLocation> defaultLoadout
) {
    public PlayerClass {
        if (faction == null) {
            throw new IllegalArgumentException("Class needs a faction: " + id);
        }
        if (house == null) {
            house = House.NONE;
        }
        defaultLoadout = List.copyOf(defaultLoadout);
        if (defaultLoadout.size() > 4) {
            throw new IllegalArgumentException("A class can have at most 4 default spells: " + id);
        }
        if (maxResource < 0) {
            throw new IllegalArgumentException("maxResource must not be negative: " + id);
        }
    }

    public Theme theme() {
        return faction.theme();
    }

    public String nameKey() {
        return "class." + id.getNamespace() + "." + id.getPath();
    }

    public String descriptionKey() {
        return nameKey() + ".desc";
    }

    public Component displayName() {
        return Component.translatable(nameKey()).withStyle(color);
    }

    public Component description() {
        return Component.translatable(descriptionKey());
    }

    public Passive passive() {
        return PassiveRegistry.get(passiveId);
    }

    public Spell ultimate() {
        return SpellRegistry.get(ultimateId);
    }
}
