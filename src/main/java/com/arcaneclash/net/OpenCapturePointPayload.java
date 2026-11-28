package com.arcaneclash.net;

import com.arcaneclash.ArcaneClash;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> client: open the capture point adjustment screen for a placed
 * altar, carrying its current radius/style.
 */
public record OpenCapturePointPayload(BlockPos pos, int radius, boolean circular)
        implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<OpenCapturePointPayload> TYPE =
            new CustomPacketPayload.Type<>(ArcaneClash.id("open_capture_point"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenCapturePointPayload> CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC, OpenCapturePointPayload::pos,
                    ByteBufCodecs.VAR_INT, OpenCapturePointPayload::radius,
                    ByteBufCodecs.BOOL, OpenCapturePointPayload::circular,
                    OpenCapturePointPayload::new
            );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
