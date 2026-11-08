package com.arcaneclash.net;

import com.arcaneclash.ArcaneClash;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record RequestAdminSettingsPayload() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<RequestAdminSettingsPayload> TYPE =
            new CustomPacketPayload.Type<>(ArcaneClash.id("request_admin_settings"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RequestAdminSettingsPayload> CODEC =
            StreamCodec.unit(new RequestAdminSettingsPayload());

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
