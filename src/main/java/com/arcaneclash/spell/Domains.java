package com.arcaneclash.spell;

import com.arcaneclash.ArcaneClash;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/**
 * V1.1 domain-expansion registry. Domains are 8-second persistent zones with
 * sure-hit effects; the match manager owns their runtime instances.
 */
public final class Domains {
    public enum Effect {
        GOJO_LOCK,
        SUKUNA_SLASH,
        MEGUMI_SHADOW,
        DAGON_WATER,
        HANAMI_BLIGHT,
        MAHITO_SOUL
    }

    public record Domain(double radius, int power, double damagePerSecond,
                         Effect effect, int color) {
    }

    private static final Map<ResourceLocation, Domain> DOMAINS = new HashMap<>();
    private static boolean initialized;

    private Domains() {
    }

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;

        register("sukuna_ultimate", 12.0, 110, 4.0, Effect.SUKUNA_SLASH,
                SpellVfx.CRIMSON);
        register("mahito_ultimate", 8.0, 95, 2.0, Effect.MAHITO_SOUL,
                SpellVfx.VIOLET);

        // P3 domains are registered ahead of their classes so the generic
        // runtime already understands them when the characters land.
        register("gojo_ultimate", 12.0, 100, 2.0, Effect.GOJO_LOCK,
                SpellVfx.HOLY);
        register("megumi_ultimate", 12.0, 90, 2.0, Effect.MEGUMI_SHADOW,
                SpellVfx.SHADOW);
        register("dagon_ultimate", 10.0, 85, 3.0, Effect.DAGON_WATER,
                SpellVfx.WATER);
        register("hanami_ultimate", 10.0, 85, 2.0, Effect.HANAMI_BLIGHT,
                SpellVfx.POISON);
    }

    private static void register(String path, double radius, int power,
                                 double dps, Effect effect, int color) {
        DOMAINS.put(ArcaneClash.id(path),
                new Domain(radius, power, dps, effect, color));
    }

    public static Domain get(ResourceLocation spellId) {
        return spellId == null ? null : DOMAINS.get(spellId);
    }

    public static boolean isDomain(ResourceLocation spellId) {
        return get(spellId) != null;
    }
}
