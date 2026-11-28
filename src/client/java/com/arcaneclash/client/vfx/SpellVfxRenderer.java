package com.arcaneclash.client.vfx;

import com.arcaneclash.ArcaneClash;
import com.arcaneclash.entity.vfx.SpellVfxEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.Color;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Renders the model VFX. Frustum culling is bypassed because large beams and
 * domains have a model much bigger than the tiny physics-free entity; the
 * distance check remains so far-away VFX are still skipped.
 */
public final class SpellVfxRenderer extends GeoEntityRenderer<SpellVfxEntity> {
    private static final boolean VFX_DEMO = Boolean.getBoolean("arcaneclash.vfxDemo");
    private static final Set<java.util.UUID> DEBUG_LOGGED = ConcurrentHashMap.newKeySet();

    public SpellVfxRenderer(EntityRendererProvider.Context context) {
        super(context, new SpellVfxModel());
        this.shadowRadius = 0.0F;
        this.shadowStrength = 0.0F;
    }

    @Override
    public void render(SpellVfxEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        if (VFX_DEMO && DEBUG_LOGGED.add(entity.getUUID())) {
            Color color = getRenderColor(entity, partialTick, packedLight);
            ArcaneClash.LOGGER.info(
                    "[VFX CLIENT] render {} at {} removed={} color=0x{} tick={} life={}",
                    entity.getVariant(), entity.position(), entity.isRemoved(),
                    Integer.toHexString(color.argbInt()), entity.tickCount,
                    entity.getLifetimeTicks());
        }
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    @Override
    protected void applyRotations(SpellVfxEntity animatable, PoseStack poseStack,
                                  float ageInTicks, float rotationYaw,
                                  float partialTick, float nativeScale) {
        // Non-living entities get rotationYaw = 0 from GeckoLib, so read the
        // entity's own synced yaw/pitch instead.
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - animatable.getYRot()));
        poseStack.mulPose(Axis.XP.rotationDegrees(-animatable.getXRot()));
    }

    @Override
    public boolean shouldRender(SpellVfxEntity entity, Frustum frustum,
                                double camX, double camY, double camZ) {
        return entity.shouldRender(camX, camY, camZ);
    }

    @Override
    public Color getRenderColor(SpellVfxEntity animatable, float partialTick, int packedLight) {
        int argb = animatable.getColor();
        float progress = (animatable.tickCount + partialTick)
                / Math.max(1.0F, animatable.getLifetimeTicks());
        float alpha = animatable.getVariant().baseAlpha()
                * Mth.clamp(progress * 12.0F, 0.0F, 1.0F)
                * (1.0F - Mth.clamp((progress - 0.55F) / 0.45F, 0.0F, 1.0F));
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        return Color.ofRGBA(r, g, b,
                Math.round(Mth.clamp(alpha, 0.0F, 1.0F) * 255.0F));
    }
}
