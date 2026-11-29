package com.arcaneclash.client;

import com.arcaneclash.ArcaneClash;
import com.arcaneclash.entity.NaginiEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

/**
 * GeckoLib model for Nagini. Geometry, animation and texture are produced by
 * {@code tools/build_nagini_assets.py} from the vendored Blockbench project.
 */
public final class NaginiModel extends GeoModel<NaginiEntity> {
    private static final ResourceLocation MODEL =
            ArcaneClash.id("geo/entity/nagini.geo.json");
    private static final ResourceLocation TEXTURE =
            ArcaneClash.id("textures/entity/nagini.png");
    private static final ResourceLocation ANIMATION =
            ArcaneClash.id("animations/entity/nagini.animation.json");

    @Override
    public ResourceLocation getModelResource(NaginiEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(NaginiEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(NaginiEntity animatable) {
        return ANIMATION;
    }
}
