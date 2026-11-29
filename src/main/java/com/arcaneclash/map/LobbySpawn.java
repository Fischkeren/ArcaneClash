package com.arcaneclash.map;

/**
 * Global lobby spawn used after a match ends. Stored as JSON in
 * {@code <world>/arcane_clash_lobby.json}.
 */
public final class LobbySpawn {
    public double x;
    public double y;
    public double z;
    public float yaw;
    public float pitch;
    public String dimension = "minecraft:overworld";

    public LobbySpawn() {
    }

    public LobbySpawn(double x, double y, double z, float yaw, float pitch, String dimension) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
        this.dimension = dimension == null || dimension.isBlank()
                ? "minecraft:overworld"
                : dimension;
    }
}
