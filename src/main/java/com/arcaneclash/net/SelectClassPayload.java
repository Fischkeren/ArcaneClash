package com.arcaneclash.net;

import com.arcaneclash.ArcaneClash;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record SelectClassPayload(String classId) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SelectClassPayload> TYPE =
            new CustomPacketPayload.Type<>(ArcaneClash.id("select_class"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SelectClassPayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, SelectClassPayload::classId,
                    SelectClassPayload::new
            );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
