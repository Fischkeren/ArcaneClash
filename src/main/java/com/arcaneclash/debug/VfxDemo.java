package com.arcaneclash.debug;

import com.arcaneclash.ArcaneClash;
import com.arcaneclash.entity.vfx.VfxVariant;
import com.arcaneclash.spell.SpellVfx;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Development-only VFX showcase. Enabled with {@code -Darcaneclash.vfxDemo=true}
 * (or the Gradle {@code -PvfxDemo} flag). It lifts the first player into the
 * air and cycles through every model variant, logging each one so screenshots
 * can be matched to a variant. No part of this runs in a normal launch.
 */
public final class VfxDemo {
    private static final int CYCLE_TICKS = 140;
    private static final int FIRST_OFFSET = 100;
    private static Vec3 base;
    private static boolean initialized;

    private VfxDemo() {
    }

    public static void init() {
        if (initialized || !Boolean.getBoolean("arcaneclash.vfxDemo")) {
            return;
        }
        initialized = true;
        ServerTickEvents.END_SERVER_TICK.register(VfxDemo::tick);
        ArcaneClash.LOGGER.info("[VFX DEMO] enabled");
    }

    private static void tick(MinecraftServer server) {
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) {
            return;
        }
        ServerPlayer player = players.get(0);
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();

        if (base == null) {
            level.setDayTime(6000L);
            level.setWeatherParameters(6000, 0, false, false);
            player.setGameMode(GameType.CREATIVE);
            player.getAbilities().mayfly = true;
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            // Fixed high point above the world spawn. Using the spawn instead
            // of the player's current position prevents the demo from
            // ratcheting the saved player position upward on every run.
            base = Vec3.atBottomCenterOf(level.getSharedSpawnPos()).add(0.0, 40.0, 0.0);
            ArcaneClash.LOGGER.info("[VFX DEMO] base at {}, {}, {}",
                    base.x, base.y, base.z);
        }

        if (now % CYCLE_TICKS != FIRST_OFFSET % CYCLE_TICKS) {
            return;
        }

        VfxVariant[] variants = VfxVariant.values();
        VfxVariant variant = variants[(int) ((now / CYCLE_TICKS) % variants.length)];
        float pitch = switch (variant) {
            case RING -> 35.0F;
            case AURA, SHIELD, DOMAIN -> 12.0F;
            default -> 0.0F;
        };
        player.teleportTo(level, base.x, base.y, base.z, 0.0F, pitch);
        SpellVfx.preview(player, variant);
        ArcaneClash.LOGGER.info("[VFX DEMO] variant={} tick={}", variant, now);
    }
}
