package com.arcaneclash.game;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public enum Team {
    RED("red", ChatFormatting.RED),
    BLUE("blue", ChatFormatting.BLUE);

    private final String id;
    private final ChatFormatting color;

    Team(String id, ChatFormatting color) {
        this.id = id;
        this.color = color;
    }

    public String id() {
        return id;
    }

    public ChatFormatting color() {
        return color;
    }

    public String translationKey() {
        return "team.arcane_clash." + id;
    }

    public Component displayName() {
        return Component.translatable(translationKey()).withStyle(color);
    }

    public Team opposite() {
        return this == RED ? BLUE : RED;
    }

    public static Team byId(String id) {
        for (Team team : values()) {
            if (team.id.equalsIgnoreCase(id)) {
                return team;
            }
        }
        return null;
    }
}
