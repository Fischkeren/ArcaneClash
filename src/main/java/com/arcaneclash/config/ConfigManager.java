package com.arcaneclash.config;

import com.arcaneclash.ArcaneClash;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ConfigManager {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("arcane_clash.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private static ArcaneClashConfig config = new ArcaneClashConfig();

    private ConfigManager() {
    }

    public static ArcaneClashConfig get() {
        return config;
    }

    public static void load() {
        if (Files.exists(FILE)) {
            try (Reader reader = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
                ArcaneClashConfig loaded = GSON.fromJson(reader, ArcaneClashConfig.class);
                if (loaded != null) {
                    config = loaded;
                }
            } catch (Exception e) {
                ArcaneClash.LOGGER.error("Could not read {}, using defaults", FILE, e);
                config = new ArcaneClashConfig();
            }
        } else {
            save();
        }
        validate();
    }

    public static void save() {
        validate();
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(config), StandardCharsets.UTF_8);
        } catch (IOException e) {
            ArcaneClash.LOGGER.error("Could not write {}", FILE, e);
        }
    }

    private static void validate() {
        if (config.arenaDimension == null || config.arenaDimension.isBlank()) {
            config.arenaDimension = "minecraft:overworld";
        }
        if (config.matchMode == null) {
            config.matchMode = com.arcaneclash.game.MatchMode.TEAM_DEATHMATCH;
        }
        config.captureScore = clamp(config.captureScore, 20, 1000);
        config.teamSize = clamp(config.teamSize, 1, 50);
        config.countdownSeconds = clamp(config.countdownSeconds, 1, 60);
        config.roundEndSeconds = clamp(config.roundEndSeconds, 1, 30);
        if (!MatchRules.isValidTotalRounds(config.totalRounds)) {
            config.totalRounds = 6;
        }
        config.blackUnlockRound = clamp(config.blackUnlockRound, 0, config.totalRounds);
        config.blackUnlockInterval = clamp(config.blackUnlockInterval, 1, config.totalRounds);
        config.ancientUnlockRound = clamp(config.ancientUnlockRound, 0, config.totalRounds);
        config.ancientUnlockInterval = clamp(config.ancientUnlockInterval, 1, config.totalRounds);
        config.postGameSeconds = clamp(config.postGameSeconds, 1, 60);
        config.roundTimeSeconds = clamp(config.roundTimeSeconds, 0, 3600);
        config.reconnectGraceSeconds = clamp(config.reconnectGraceSeconds, 0, 300);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
