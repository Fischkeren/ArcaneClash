package com.arcaneclash.net;

import com.arcaneclash.ArcaneClash;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record SelectTeamPayload(String teamId) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SelectTeamPayload> TYPE =
            new CustomPacketPayload.Type<>(ArcaneClash.id("select_team"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SelectTeamPayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, SelectTeamPayload::teamId,
                    SelectTeamPayload::new
            );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
