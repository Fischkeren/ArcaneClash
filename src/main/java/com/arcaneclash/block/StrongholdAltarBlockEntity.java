package com.arcaneclash.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.instance.SingletonAnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * Capture point altar. The server drives the capture progress and sets the
 * animation phase; the client renders the GeckoLib model and plays stage 1/2/3.
 */
public final class StrongholdAltarBlockEntity extends BlockEntity implements GeoBlockEntity {
    public static final int DEFAULT_RADIUS = 8;
    public static final int MIN_RADIUS = 1;
    public static final int MAX_RADIUS = 64;

    private static final RawAnimation STAGE_1 = RawAnimation.begin()
            .thenLoop("animation.cursed_stronghold.capture_stage_1_spin");
    private static final RawAnimation STAGE_2 = RawAnimation.begin()
            .thenLoop("animation.cursed_stronghold.capture_stage_2_shake");
    private static final RawAnimation STAGE_3 = RawAnimation.begin()
            .thenPlayAndHold("animation.cursed_stronghold.capture_stage_3_complete");

    private final AnimatableInstanceCache cache =
            new SingletonAnimatableInstanceCache(this);

    private int radius = DEFAULT_RADIUS;
    private boolean circular;
    /** 0 = idle, 1/2 = capture stages, 3 = captured. */
    private int animationPhase;

    public StrongholdAltarBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.STRONGHOLD_ALTAR_ENTITY, pos, state);
    }

    public int getRadius() {
        return radius;
    }

    public boolean isCircular() {
        return circular;
    }

    public int getAnimationPhase() {
        return animationPhase;
    }

    public void setRadius(int radius) {
        int clamped = Math.max(MIN_RADIUS, Math.min(MAX_RADIUS, radius));
        if (clamped == this.radius) {
            return;
        }
        this.radius = clamped;
        markUpdated();
    }

    public void setCircular(boolean circular) {
        if (circular == this.circular) {
            return;
        }
        this.circular = circular;
        markUpdated();
    }

    public void setAnimationPhase(int phase) {
        int clamped = Math.max(0, Math.min(3, phase));
        if (clamped == this.animationPhase) {
            return;
        }
        this.animationPhase = clamped;
        markUpdated();
    }

    private void markUpdated() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "capture", 0, state -> {
            return switch (animationPhase) {
                case 1 -> state.setAndContinue(STAGE_1);
                case 2 -> state.setAndContinue(STAGE_2);
                case 3 -> state.setAndContinue(STAGE_3);
                default -> PlayState.STOP;
            };
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public double getTick(Object object) {
        return level == null ? 0.0 : level.getGameTime();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Radius", radius);
        tag.putBoolean("Circular", circular);
        tag.putInt("AnimationPhase", animationPhase);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        radius = tag.contains("Radius") ? tag.getInt("Radius") : DEFAULT_RADIUS;
        radius = Math.max(MIN_RADIUS, Math.min(MAX_RADIUS, radius));
        circular = tag.getBoolean("Circular");
        animationPhase = tag.getInt("AnimationPhase");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
