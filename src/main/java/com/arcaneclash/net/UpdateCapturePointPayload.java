package com.arcaneclash.net;

import com.arcaneclash.ArcaneClash;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client -> server: save a capture point's radius/style. Only operators are
 * allowed to apply it.
 */
public record UpdateCapturePointPayload(BlockPos pos, int radius, boolean circular)
        implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<UpdateCapturePointPayload> TYPE =
            new CustomPacketPayload.Type<>(ArcaneClash.id("update_capture_point"));

    public static final StreamCodec<RegistryFriendlyByteBuf, UpdateCapturePointPayload> CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC, UpdateCapturePointPayload::pos,
                    ByteBufCodecs.VAR_INT, UpdateCapturePointPayload::radius,
                    ByteBufCodecs.BOOL, UpdateCapturePointPayload::circular,
                    UpdateCapturePointPayload::new
            );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
