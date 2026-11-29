package com.arcaneclash.map;

/**
 * One server-defined map region. Stored as JSON in
 * {@code <world>/arcane_clash_maps/<name>.json}. Coordinates use normal world
 * coordinates (block positions, doubles allowed).
 */
public final class MapDefinition {
    public double minx;
    public double miny;
    public double minz;
    public double maxx;
    public double maxy;
    public double maxz;
    public String dimension = "minecraft:overworld";

    public MapDefinition() {
    }

    public MapDefinition(double[] first, double[] second, String dimension) {
        if (first != null && first.length >= 3 && second != null && second.length >= 3) {
            this.minx = Math.min(first[0], second[0]);
            this.miny = Math.min(first[1], second[1]);
            this.minz = Math.min(first[2], second[2]);
            this.maxx = Math.max(first[0], second[0]);
            this.maxy = Math.max(first[1], second[1]);
            this.maxz = Math.max(first[2], second[2]);
        }
        this.dimension = dimension == null || dimension.isBlank()
                ? "minecraft:overworld"
                : dimension;
    }

    public double[] minArray() {
        return new double[]{minx, miny, minz};
    }

    public double[] maxArray() {
        return new double[]{maxx, maxy, maxz};
    }

    public boolean isValid() {
        return maxx >= minx && maxy >= miny && maxz >= minz;
    }
}
