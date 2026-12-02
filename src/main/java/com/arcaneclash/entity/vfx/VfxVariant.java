package com.arcaneclash.entity.vfx;

import com.arcaneclash.ArcaneClash;
import net.minecraft.resources.ResourceLocation;

/**
 * Model-backed spell VFX variants. Each variant points at a hand-authored
 * Bedrock/GeckoLib geometry plus a soft, mostly transparent glow texture.
 * The models are hollow cages or thin ribbons on purpose: they must never
 * become an opaque wall in front of a player's camera.
 */
public enum VfxVariant {
    /** Flat rotating magic circle. Authored radius: 1 block. */
    RING("spell_ring", 0.88F),
    /** Four crossed ribbons with a bright core. Authored length: 1 block along -Z. */
    BEAM("spell_beam", 0.98F),
    /** Hollow shield cage around a player. Authored radius: 1.25 blocks. */
    SHIELD("spell_shield", 0.54F),
    /** Dome of glowing beads and meridian ribs. Authored radius/height: 1 block. */
    DOMAIN("spell_domain", 0.52F),
    /** Radial impact burst. Authored radius: 0.5 blocks. */
    IMPACT("spell_impact", 0.98F),
    /** Rising energy ribbons around a buffed entity. Authored radius: 0.75 blocks. */
    AURA("spell_aura", 0.84F),
    /** Tall hollow energy column. Authored radius: 1 block, height: 6 blocks. */
    PILLAR("spell_pillar", 0.72F),
    /** Vertical seal that faces the target. Authored radius: 1 block. */
    RUNE("spell_rune", 0.92F),
    /** Harry's stag Patronus. Authored height: ~1.4 blocks. */
    PATRONUS("spell_patronus", 0.88F),
    /** Sukuna's crimson shrine gate. Authored width: ~3 blocks. */
    SHRINE("spell_shrine", 0.62F),
    /** Mahito's oversized hands. Authored height: ~1.5 blocks. */
    MAHITO_HANDS("spell_mahito_hands", 0.80F),
    /** Nanami's 7:3 cross slash. Authored span: 3 blocks. */
    RATIO_SLASH("spell_ratio_slash", 0.92F),
    /** Nobara's seven nails seal. Authored radius: ~1 block. */
    NAILS("spell_nails", 0.92F),
    /** Lucius's serpent helix. Authored height: ~2 blocks. */
    SERPENT("spell_serpent", 0.82F),
    /** Voldemort / Avada skull emblem. Authored height: ~1.3 blocks. */
    SKULL("spell_skull", 0.86F),
    /**
     * Hermione's Absolute Domain Barrier: a layered ward dome with a rune belt,
     * hanging skirt and orbiting shards. Authored radius: 1 block.
     */
    BARRIER("spell_barrier", 0.50F);

    /** Shared placeholder animation file; all motion is driven in code. */
    public static final ResourceLocation ANIMATION =
            ArcaneClash.id("animations/entity/vfx/spell_vfx.animation.json");

    private final ResourceLocation model;
    private final ResourceLocation texture;
    private final float baseAlpha;

    VfxVariant(String assetName, float baseAlpha) {
        this.model = ArcaneClash.id("geo/entity/vfx/" + assetName + ".geo.json");
        this.texture = ArcaneClash.id("textures/entity/vfx/" + assetName + ".png");
        this.baseAlpha = baseAlpha;
    }

    public int id() {
        return ordinal();
    }

    public ResourceLocation model() {
        return model;
    }

    public ResourceLocation texture() {
        return texture;
    }

    public float baseAlpha() {
        return baseAlpha;
    }

    public static VfxVariant byId(int id) {
        VfxVariant[] values = values();
        return id >= 0 && id < values.length ? values[id] : RING;
    }
}
