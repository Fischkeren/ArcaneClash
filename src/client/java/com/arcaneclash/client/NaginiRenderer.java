package com.arcaneclash.client;

import com.arcaneclash.entity.NaginiEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Renders Nagini with the authored slither animation. */
public final class NaginiRenderer extends GeoEntityRenderer<NaginiEntity> {
    public NaginiRenderer(EntityRendererProvider.Context context) {
        super(context, new NaginiModel());
        this.shadowRadius = 0.3F;
        this.shadowStrength = 0.6F;
    }

    @Override
    protected void applyRotations(NaginiEntity animatable, PoseStack poseStack,
                                  float ageInTicks, float rotationYaw,
                                  float partialTick, float nativeScale) {
        // The Blockbench project is authored with the head on +Z, while
        // Minecraft living models face -Z. Without this flip the familiar
        // crawls tail-first whenever it follows its owner.
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        super.applyRotations(animatable, poseStack, ageInTicks,
                rotationYaw, partialTick, nativeScale);
    }
}
