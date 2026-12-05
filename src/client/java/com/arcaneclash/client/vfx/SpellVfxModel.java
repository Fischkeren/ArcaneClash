package com.arcaneclash.client.vfx;

import com.arcaneclash.ArcaneClash;
import com.arcaneclash.entity.vfx.SpellVfxEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * GeckoLib model for every spell VFX variant. Model/texture are chosen from
 * the entity's synced variant; motion is procedural so no animation JSON has
 * to be maintained for each spell.
 */
public final class SpellVfxModel extends GeoModel<SpellVfxEntity> {
    private static final boolean VFX_DEMO = Boolean.getBoolean("arcaneclash.vfxDemo");
    private static final Set<Long> DEBUG_LOGGED = ConcurrentHashMap.newKeySet();

    @Override
    public ResourceLocation getModelResource(SpellVfxEntity animatable) {
        return animatable.getVariant().model();
    }

    @Override
    public ResourceLocation getTextureResource(SpellVfxEntity animatable) {
        return animatable.getVariant().texture();
    }

    @Override
    public ResourceLocation getAnimationResource(SpellVfxEntity animatable) {
        return com.arcaneclash.entity.vfx.VfxVariant.ANIMATION;
    }

    @Override
    public RenderType getRenderType(SpellVfxEntity animatable, ResourceLocation texture) {
        // Emissive translucent, no depth write: full-bright magic that never
        // becomes an opaque wall in front of the camera.
        return RenderType.entityTranslucentEmissive(texture, false);
    }

    @Override
    public void setCustomAnimations(SpellVfxEntity animatable, long instanceId,
                                    AnimationState<SpellVfxEntity> state) {
        float partial = state.getPartialTick();
        float age = animatable.tickCount + partial;
        float life = Math.max(1.0F, animatable.getLifetimeTicks());
        float progress = Mth.clamp(age / life, 0.0F, 1.0F);
        float easeOut = 1.0F - (1.0F - progress) * (1.0F - progress);
        float scale = animatable.getScale();
        float length = animatable.getLength();

        GeoBone root = bone("root");
        if (VFX_DEMO && DEBUG_LOGGED.add(instanceId)) {
            StringBuilder bones = new StringBuilder();
            for (GeoBone geoBone : getAnimationProcessor().getRegisteredBones()) {
                bones.append(geoBone.getName()).append(':').append(geoBone.getCubes().size())
                        .append(' ');
            }
            ArcaneClash.LOGGER.info(
                    "[VFX MODEL] variant={} bones=[{}] model={} texture={}",
                    animatable.getVariant(), bones,
                    getModelResource(animatable), getTextureResource(animatable));
        }
        if (root == null) {
            return;
        }

        switch (animatable.getVariant()) {
            case RING -> {
                setScale(root, scale * (0.72F + 0.28F * easeOut));
                rotateY(bone("outer"), age * 0.06F);
                rotateY(bone("inner"), -age * 0.10F);
                rotateY(bone("runes"), age * 0.03F);
                rotateY(bone("core"), -age * 0.02F);
            }
            case BEAM -> {
                setScale(root, 1.0F);
                GeoBone beam = bone("beam");
                if (beam != null) {
                    beam.setScaleZ(length * (1.0F + Mth.sin(age * 1.4F) * 0.015F));
                }
                GeoBone tip = bone("tip");
                if (tip != null) {
                    tip.setPosZ(-length * 16.0F);
                }
                rotateZ(bone("muzzle"), age * 0.35F);
            }
            case SHIELD -> {
                // The R-key shield starts as a small orb and expands into the
                // front half-circle over the first 0.5 seconds.
                float growth = Mth.clamp(age / 10.0F, 0.0F, 1.0F);
                setScale(root, scale * (0.08F + 0.92F * growth));
                rotateY(bone("ring_low"), age * 0.09F);
                rotateY(bone("ring_mid"), -age * 0.07F);
                rotateY(bone("ring_high"), age * 0.11F);
                rotateY(bone("ribs"), age * 0.02F);
                rotateY(bone("core"), -age * 0.15F);
                rotateZ(bone("core"), age * 0.08F);
            }
            case DOMAIN -> {
                float s = scale * (0.82F + 0.18F * easeOut);
                root.setScaleX(s);
                root.setScaleZ(s);
                root.setScaleY(s * 0.70F);
                rotateY(bone("cage"), age * 0.018F);
            }
            case IMPACT -> {
                float s = scale * (0.35F + 0.65F * easeOut);
                setScale(root, s);
                rotateY(bone("spikes"), age * 0.05F);
                rotateZ(bone("ring"), -age * 0.08F);
            }
            case AURA -> {
                setScale(root, scale * (1.0F + Mth.sin(age * 0.35F) * 0.04F));
                rotateY(bone("swirl"), age * 0.18F);
                rotateY(bone("rings"), -age * 0.05F);
                GeoBone swirl = bone("swirl");
                if (swirl != null) {
                    swirl.setScaleY(1.0F + Mth.sin(age * 0.6F) * 0.03F);
                }
            }
            case PILLAR -> {
                root.setScaleX(scale);
                root.setScaleZ(scale);
                root.setScaleY(length / 6.0F);
                rotateY(bone("cage"), -age * 0.06F);
            }
            case RUNE -> {
                setScale(root, scale * (0.90F + 0.10F * easeOut));
                rotateZ(bone("seal"), age * 0.05F);
            }
            case PATRONUS -> {
                setScale(root, scale);
                root.setPosZ(-age * 4.5F);
                root.setPosY(Mth.sin(age * 0.75F) * 0.5F);
                rotateX(bone("leg_fl"), Mth.sin(age * 0.75F) * 0.65F);
                rotateX(bone("leg_br"), Mth.sin(age * 0.75F) * 0.65F);
                rotateX(bone("leg_fr"), -Mth.sin(age * 0.75F) * 0.65F);
                rotateX(bone("leg_bl"), -Mth.sin(age * 0.75F) * 0.65F);
            }
            case SHRINE -> {
                setScale(root, scale * (0.82F + 0.18F * easeOut));
                rotateZ(bone("slashes"), age * 0.10F);
                rotateY(bone("gate"), Mth.sin(age * 0.04F) * 0.04F);
            }
            case MAHITO_HANDS -> {
                setScale(root, scale);
                root.setPosY(-20.0F * (1.0F - easeOut));
                rotateX(bone("left_fingers"), 0.9F * easeOut);
                rotateX(bone("right_fingers"), 0.9F * easeOut);
                rotateZ(bone("left_hand"), -0.08F * Mth.sin(age * 0.10F));
                rotateZ(bone("right_hand"), 0.08F * Mth.sin(age * 0.10F));
            }
            case RATIO_SLASH -> {
                setScale(root, scale * (0.70F + 0.30F * easeOut));
                rotateZ(bone("blades"), Mth.sin(age * 0.15F) * 0.08F);
                rotateZ(bone("markers"), -age * 0.06F);
            }
            case NAILS -> {
                setScale(root, scale * (0.70F + 0.30F * easeOut));
                rotateZ(bone("nails"), age * 0.10F);
            }
            case SERPENT -> {
                setScale(root, scale);
                root.setPosY(Mth.sin(age * 0.40F) * 0.6F);
                rotateY(bone("coils"), age * 0.10F);
                rotateY(bone("head"), age * 0.16F);
                rotateX(bone("head"), Mth.sin(age * 0.30F) * 0.15F);
            }
            case SKULL -> {
                setScale(root, scale * (0.90F + 0.10F * easeOut));
                root.setPosY(Mth.sin(age * 0.25F) * 0.8F);
                rotateY(bone("skull"), Mth.sin(age * 0.06F) * 0.18F);
            }
            case BARRIER -> {
                // Snap open in the first few ticks, then keep the outer shell
                // and inner membrane counter-rotating for a "ward" feel.
                float open = Mth.clamp(age / 7.0F, 0.0F, 1.0F);
                float grow = 0.30F + 0.70F * (1.0F - (1.0F - open) * (1.0F - open));
                setScale(root, scale * grow);
                rotateY(bone("shell"), age * 0.010F);
                rotateY(bone("inner"), -age * 0.016F);
                rotateY(bone("runes"), age * 0.05F);
                GeoBone runes = bone("runes");
                if (runes != null) {
                    runes.setPosY(Mth.sin(age * 0.12F) * 0.9F);
                }
                GeoBone inner = bone("inner");
                if (inner != null) {
                    inner.setScaleY(1.0F + Mth.sin(age * 0.20F) * 0.03F);
                }
            }
        }
    }

    private GeoBone bone(String name) {
        return getAnimationProcessor().getBone(name);
    }

    private static void setScale(GeoBone bone, float scale) {
        if (bone == null) {
            return;
        }
        bone.setScaleX(scale);
        bone.setScaleY(scale);
        bone.setScaleZ(scale);
    }

    private static void rotateY(GeoBone bone, float radians) {
        if (bone != null) {
            bone.setRotY(radians);
        }
    }

    private static void rotateZ(GeoBone bone, float radians) {
        if (bone != null) {
            bone.setRotZ(radians);
        }
    }

    private static void rotateX(GeoBone bone, float radians) {
        if (bone != null) {
            bone.setRotX(radians);
        }
    }
}
