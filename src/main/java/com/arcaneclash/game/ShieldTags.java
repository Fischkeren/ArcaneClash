package com.arcaneclash.game;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * Scoreboard tags used to mirror shield state to every client (arm pose,
 * optional UI). Tags are part of entity data and are synced automatically.
 */
public final class ShieldTags {
    public static final String ACTIVE = "arcane_shield_active";
    public static final String RED = "arcane_shield_red";
    public static final String YELLOW = "arcane_shield_yellow";

    private ShieldTags() {
    }

    public static void apply(ServerPlayer player, PlayerProfile profile) {
        clear(player);
        long now = player.serverLevel().getGameTime();
        if (!profile.hasShield(now)) {
            return;
        }
        player.addTag(ACTIVE);
        player.addTag(profile.shieldColor == ShieldColor.RED ? RED : YELLOW);
    }

    public static void clear(ServerPlayer player) {
        if (player == null) {
            return;
        }
        player.removeTag(ACTIVE);
        player.removeTag(RED);
        player.removeTag(YELLOW);
    }

    public static boolean isActive(Entity entity) {
        return entity != null && entity.getTags().contains(ACTIVE);
    }

    public static boolean isYellow(Entity entity) {
        return entity != null && entity.getTags().contains(YELLOW);
    }
}
