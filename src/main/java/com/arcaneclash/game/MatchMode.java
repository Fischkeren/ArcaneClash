package com.arcaneclash.game;

import net.minecraft.network.chat.Component;

/**
 * Playable match modes. Single-point capture is implemented; multi-point is a
 * registered shell for the next iteration.
 */
public enum MatchMode {
    TEAM_DEATHMATCH("team_deathmatch"),
    CAPTURE_SINGLE("capture_single"),
    CAPTURE_MULTI("capture_multi");

    private final String id;

    MatchMode(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public boolean isCapture() {
        return this != TEAM_DEATHMATCH;
    }

    public String translationKey() {
        return "matchmode.arcane_clash." + id;
    }

    public Component displayName() {
        return Component.translatable(translationKey());
    }

    public static MatchMode byId(String id) {
        for (MatchMode mode : values()) {
            if (mode.id.equalsIgnoreCase(id)) {
                return mode;
            }
        }
        return TEAM_DEATHMATCH;
    }

    public static MatchMode byOrdinal(int ordinal) {
        MatchMode[] values = values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : TEAM_DEATHMATCH;
    }
}
