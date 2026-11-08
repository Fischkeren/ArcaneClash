package com.arcaneclash.game;

import com.arcaneclash.config.ArcaneClashConfig;
import com.arcaneclash.config.ConfigManager;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * Axis aligned arena region inside one dimension. Spawns fall back to points
 * derived from the region corners when the owner has not set them explicitly.
 */
public record Arena(
        ResourceKey<Level> dimension,
        Vec3 min,
        Vec3 max,
        Vec3 redSpawn,
        Vec3 blueSpawn,
        Vec3 spectatorSpawn
) {
    private static final double MARGIN = 2.0;

    public static Optional<Arena> fromConfig() {
        ArcaneClashConfig config = ConfigManager.get();
        ResourceLocation dimensionId = ResourceLocation.tryParse(config.arenaDimension);
        if (dimensionId == null) {
            return Optional.empty();
        }

        Vec3 first = toVec(config.arenaMin);
        Vec3 second = toVec(config.arenaMax);
        if (first == null || second == null) {
            return Optional.empty();
        }

        Vec3 min = new Vec3(
                Math.min(first.x, second.x),
                Math.min(first.y, second.y),
                Math.min(first.z, second.z)
        );
        Vec3 max = new Vec3(
                Math.max(first.x, second.x),
                Math.max(first.y, second.y),
                Math.max(first.z, second.z)
        );
        Vec3 center = min.add(max).scale(0.5);

        Vec3 red = toVec(config.redSpawn);
        if (red == null) {
            red = new Vec3(min.x + 2.5, center.y, center.z);
        }
        Vec3 blue = toVec(config.blueSpawn);
        if (blue == null) {
            blue = new Vec3(max.x - 2.5, center.y, center.z);
        }
        Vec3 spectator = toVec(config.spectatorSpawn);
        if (spectator == null) {
            spectator = new Vec3(center.x, max.y + 6.0, center.z);
        }

        ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, dimensionId);
        return Optional.of(new Arena(dimension, min, max, red, blue, spectator));
    }

    private static Vec3 toVec(double[] values) {
        if (values == null || values.length < 3) {
            return null;
        }
        return new Vec3(values[0], values[1], values[2]);
    }

    public Vec3 center() {
        return min.add(max).scale(0.5);
    }

    public Vec3 spawn(Team team) {
        if (team == Team.RED) {
            return redSpawn;
        }
        if (team == Team.BLUE) {
            return blueSpawn;
        }
        return spectatorSpawn;
    }

    public ServerLevel level(MinecraftServer server) {
        return server.getLevel(dimension);
    }

    public boolean contains(Level level, Vec3 position) {
        if (!level.dimension().equals(dimension)) {
            return false;
        }
        return position.x >= min.x - MARGIN && position.x <= max.x + MARGIN
                && position.y >= min.y - MARGIN && position.y <= max.y + MARGIN
                && position.z >= min.z - MARGIN && position.z <= max.z + MARGIN;
    }
}
