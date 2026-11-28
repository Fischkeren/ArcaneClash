package com.arcaneclash.block;

import com.arcaneclash.item.CapturePointAdjusterItem;
import com.arcaneclash.net.ModNetworking;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.server.level.ServerPlayer;

/**
 * The visible body is rendered by GeckoLib from the block entity; the vanilla
 * block model is intentionally invisible.
 */
public final class StrongholdAltarBlock extends BaseEntityBlock {
    public static final MapCodec<StrongholdAltarBlock> CODEC =
            simpleCodec(StrongholdAltarBlock::new);

    public StrongholdAltarBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StrongholdAltarBlockEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
                                              BlockPos pos, Player player, InteractionHand hand,
                                              BlockHitResult hit) {
        if (!(stack.getItem() instanceof CapturePointAdjusterItem)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()
                && player instanceof ServerPlayer serverPlayer
                && player.hasPermissions(2)
                && level.getBlockEntity(pos) instanceof StrongholdAltarBlockEntity altar) {
            ModNetworking.openCapturePointScreen(serverPlayer, altar);
        }
        return ItemInteractionResult.SUCCESS;
    }
}
