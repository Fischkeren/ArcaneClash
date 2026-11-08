package com.arcaneclash.client;

import com.arcaneclash.net.ModNetworking;
import com.arcaneclash.net.SpellUnlockPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Client-side mirror of the server's per-match unlocked spell sets.
 */
public final class SpellUnlockState {
    private static Set<ResourceLocation> black = Set.of();
    private static Set<ResourceLocation> ancient = Set.of();

    private SpellUnlockState() {
    }

    public static void update(SpellUnlockPayload payload) {
        black = Set.copyOf(parse(payload.black()));
        ancient = Set.copyOf(parse(payload.ancient()));
    }

    public static void clear() {
        black = Set.of();
        ancient = Set.of();
    }

    public static Set<ResourceLocation> black() {
        return black;
    }

    public static Set<ResourceLocation> ancient() {
        return ancient;
    }

    private static Set<ResourceLocation> parse(String value) {
        return new LinkedHashSet<>(ModNetworking.decodeLoadout(value));
    }
}
