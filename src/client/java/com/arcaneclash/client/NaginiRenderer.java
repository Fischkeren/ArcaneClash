package com.arcaneclash.client;

import com.arcaneclash.entity.NaginiEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Renders Nagini with the authored slither animation. */
public final class NaginiRenderer extends GeoEntityRenderer<NaginiEntity> {
    public NaginiRenderer(EntityRendererProvider.Context context) {
        super(context, new NaginiModel());
        this.shadowRadius = 0.3F;
        this.shadowStrength = 0.6F;
    }
}
