package com.arcaneclash.map;

import com.arcaneclash.ArcaneClash;
import com.arcaneclash.config.ArcaneClashConfig;
import com.arcaneclash.config.ConfigManager;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/**
 * Server-side map / lobby persistence.
 *
 * <p>Maps live in {@code <world>/arcane_clash_maps/<name>.json}:
 * <pre>
 * {
 *   "minx": -50.0, "miny": 60.0, "minz": -50.0,
 *   "maxx": 50.0,  "maxy": 100.0, "maxz": 50.0,
 *   "dimension": "minecraft:overworld"
 * }
 * </pre>
 *
 * <p>The post-match lobby lives in {@code <world>/arcane_clash_lobby.json}.
 * The active map name is stored in {@link ArcaneClashConfig#activeMap}; its
 * bounds are applied to the normal arena config on server start and on
 * {@code /ac map select}.
 */
public final class ServerMapStore {
    public static final String MAP_DIRECTORY = "arcane_clash_maps";
    public static final String LOBBY_FILE = "arcane_clash_lobby.json";

    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .create();

    private static LobbySpawn lobbySpawn;

    private ServerMapStore() {
    }

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            lobbySpawn = readLobby(server);
            applyActiveMap(server);
        });
    }

    public static Path worldDirectory(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT);
    }

    public static Path mapsDirectory(MinecraftServer server) {
        return worldDirectory(server).resolve(MAP_DIRECTORY);
    }

    /** Makes a command/file friendly name; returns null when unusable. */
    public static String sanitizeName(String raw) {
        if (raw == null) {
            return null;
        }
        String name = raw.trim()
                .replaceAll("[\\\\/:*?\"<>|\\s]+", "_");
        if (name.isEmpty() || ".".equals(name) || "..".equals(name)) {
            return null;
        }
        return name.length() > 64 ? name.substring(0, 64) : name;
    }

    public static Path mapFile(MinecraftServer server, String rawName) {
        String name = sanitizeName(rawName);
        if (name == null) {
            return null;
        }
        Path file = mapsDirectory(server).resolve(name + ".json");
        return file.normalize().startsWith(mapsDirectory(server).normalize()) ? file : null;
    }

    public static boolean saveMap(MinecraftServer server, String rawName,
                                  double[] first, double[] second, String dimension) {
        Path file = mapFile(server, rawName);
        if (file == null || first == null || second == null) {
            return false;
        }
        MapDefinition definition = new MapDefinition(first, second, dimension);
        if (!definition.isValid()) {
            return false;
        }
        try {
            Files.createDirectories(mapsDirectory(server));
            Files.writeString(file, GSON.toJson(definition), StandardCharsets.UTF_8);
            return true;
        } catch (IOException exception) {
            ArcaneClash.LOGGER.error("Could not write map file {}", file, exception);
            return false;
        }
    }

    public static MapDefinition readMap(MinecraftServer server, String rawName) {
        Path file = mapFile(server, rawName);
        if (file == null || !Files.isRegularFile(file)) {
            return null;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            MapDefinition definition = GSON.fromJson(reader, MapDefinition.class);
            if (definition == null) {
                return null;
            }
            if (definition.dimension == null || definition.dimension.isBlank()
                    || ResourceLocation.tryParse(definition.dimension) == null) {
                definition.dimension = "minecraft:overworld";
            }
            return definition.isValid() ? definition : null;
        } catch (Exception exception) {
            ArcaneClash.LOGGER.error("Could not read map file {}", file, exception);
            return null;
        }
    }

    public static List<String> listMapNames(MinecraftServer server) {
        Path directory = mapsDirectory(server);
        if (!Files.isDirectory(directory)) {
            return List.of();
        }
        try (Stream<Path> paths = Files.list(directory)) {
            return paths
                    .filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString())
                    .filter(name -> name.endsWith(".json"))
                    .map(name -> name.substring(0, name.length() - ".json".length()))
                    .sorted()
                    .toList();
        } catch (IOException exception) {
            ArcaneClash.LOGGER.error("Could not list map files in {}", directory, exception);
            return List.of();
        }
    }

    public static boolean deleteMap(MinecraftServer server, String rawName) {
        Path file = mapFile(server, rawName);
        if (file == null) {
            return false;
        }
        try {
            return Files.deleteIfExists(file);
        } catch (IOException exception) {
            ArcaneClash.LOGGER.error("Could not delete map file {}", file, exception);
            return false;
        }
    }

    public static boolean selectMap(MinecraftServer server, String rawName) {
        MapDefinition definition = readMap(server, rawName);
        String name = sanitizeName(rawName);
        if (definition == null || name == null) {
            return false;
        }
        ArcaneClashConfig config = ConfigManager.get();
        applyToConfig(config, definition);
        config.activeMap = name;
        ConfigManager.save();
        return true;
    }

    public static void applyActiveMap(MinecraftServer server) {
        ArcaneClashConfig config = ConfigManager.get();
        String name = sanitizeName(config.activeMap);
        if (name == null) {
            return;
        }
        MapDefinition definition = readMap(server, name);
        if (definition == null) {
            ArcaneClash.LOGGER.warn("Active map '{}' could not be loaded; keeping current arena bounds", name);
            return;
        }
        applyToConfig(config, definition);
        ConfigManager.save();
        ArcaneClash.LOGGER.info("Applied active map '{}' from {}", name, worldDirectory(server));
    }

    private static void applyToConfig(ArcaneClashConfig config, MapDefinition definition) {
        config.arenaDimension = definition.dimension;
        config.arenaMin = definition.minArray();
        config.arenaMax = definition.maxArray();
        // Drop spawn overrides that point outside the new map; the arena code
        // will derive sensible ones from the map corners.
        if (!inside(definition, config.redSpawn)) {
            config.redSpawn = null;
        }
        if (!inside(definition, config.blueSpawn)) {
            config.blueSpawn = null;
        }
        if (!inside(definition, config.spectatorSpawn)) {
            config.spectatorSpawn = null;
        }
    }

    private static boolean inside(MapDefinition definition, double[] position) {
        if (position == null || position.length < 3) {
            return true;
        }
        return position[0] >= definition.minx && position[0] <= definition.maxx
                && position[1] >= definition.miny && position[1] <= definition.maxy
                && position[2] >= definition.minz && position[2] <= definition.maxz;
    }

    public static LobbySpawn lobby() {
        return lobbySpawn;
    }

    public static ServerLevel lobbyLevel(MinecraftServer server) {
        if (server == null || lobbySpawn == null) {
            return null;
        }
        ResourceLocation id = ResourceLocation.tryParse(lobbySpawn.dimension);
        if (id == null) {
            id = ResourceLocation.withDefaultNamespace("overworld");
        }
        return server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
    }

    public static LobbySpawn readLobby(MinecraftServer server) {
        Path file = worldDirectory(server).resolve(LOBBY_FILE);
        if (!Files.isRegularFile(file)) {
            return null;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            LobbySpawn spawn = GSON.fromJson(reader, LobbySpawn.class);
            if (spawn != null && (spawn.dimension == null || spawn.dimension.isBlank()
                    || ResourceLocation.tryParse(spawn.dimension) == null)) {
                spawn.dimension = "minecraft:overworld";
            }
            return spawn;
        } catch (Exception exception) {
            ArcaneClash.LOGGER.error("Could not read lobby file {}", file, exception);
            return null;
        }
    }

    public static boolean saveLobby(MinecraftServer server, ServerPlayer player) {
        LobbySpawn spawn = new LobbySpawn(
                player.getX(), player.getY(), player.getZ(),
                player.getYRot(), player.getXRot(),
                player.serverLevel().dimension().location().toString()
        );
        Path file = worldDirectory(server).resolve(LOBBY_FILE);
        try {
            Files.writeString(file, GSON.toJson(spawn), StandardCharsets.UTF_8);
            lobbySpawn = spawn;
            return true;
        } catch (IOException exception) {
            ArcaneClash.LOGGER.error("Could not write lobby file {}", file, exception);
            return false;
        }
    }

    public static boolean clearLobby(MinecraftServer server) {
        lobbySpawn = null;
        try {
            return Files.deleteIfExists(worldDirectory(server).resolve(LOBBY_FILE));
        } catch (IOException exception) {
            ArcaneClash.LOGGER.error("Could not delete lobby file", exception);
            return false;
        }
    }
}
