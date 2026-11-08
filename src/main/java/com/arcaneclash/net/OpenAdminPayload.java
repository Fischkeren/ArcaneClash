package com.arcaneclash.net;

import com.arcaneclash.ArcaneClash;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> client: open the admin backend screen. Sent by
 * {@code /ac admin open} so operators can reach the backend in creative mode
 * or during a running match (where E opens the spell-learning menu).
 */
public record OpenAdminPayload() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<OpenAdminPayload> TYPE =
            new CustomPacketPayload.Type<>(ArcaneClash.id("open_admin"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenAdminPayload> CODEC =
            StreamCodec.unit(new OpenAdminPayload());

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
