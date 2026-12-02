package com.arcaneclash.client;

import com.arcaneclash.entity.NaginiEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Renders Nagini with the authored slither animation and a small health bar. */
public final class NaginiRenderer extends GeoEntityRenderer<NaginiEntity> {
    private static final float BAR_WIDTH = 0.9F;
    private static final float BAR_HEIGHT = 0.11F;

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

    @Override
    public void render(NaginiEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        if (entity.isAlive()) {
            renderHealthBar(entity, poseStack, bufferSource);
        }
    }

    private void renderHealthBar(NaginiEntity entity, PoseStack poseStack,
                                 MultiBufferSource bufferSource) {
        float ratio = Mth.clamp(entity.getHealth() / entity.getMaxHealth(), 0.0F, 1.0F);
        poseStack.pushPose();
        poseStack.translate(0.0, entity.getBbHeight() + 0.55, 0.0);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        Matrix4f matrix = poseStack.last().pose();
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.debugFilledBox());

        float half = BAR_WIDTH / 2.0F;
        // Frame.
        quad(consumer, matrix, -half - 0.02F, BAR_HEIGHT + 0.02F,
                half + 0.02F, -0.02F, 0.0F, 0xFF200000);
        // Fill.
        quad(consumer, matrix, -half, BAR_HEIGHT,
                -half + BAR_WIDTH * ratio, 0.0F, 0.001F, 0xFF2ECC40);
        poseStack.popPose();
    }

    private static void quad(VertexConsumer consumer, Matrix4f matrix,
                             float x0, float y1, float x1, float y0,
                             float z, int color) {
        consumer.addVertex(matrix, x0, y1, z).setColor(color);
        consumer.addVertex(matrix, x1, y1, z).setColor(color);
        consumer.addVertex(matrix, x1, y0, z).setColor(color);
        consumer.addVertex(matrix, x0, y0, z).setColor(color);
    }
}
