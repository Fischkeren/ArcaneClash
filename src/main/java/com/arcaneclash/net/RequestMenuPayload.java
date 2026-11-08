package com.arcaneclash.net;

import com.arcaneclash.ArcaneClash;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client -> server: open (or refresh) the class/team menu.
 *
 * @param showMessage show a message when the menu cannot be opened
 */
public record RequestMenuPayload(boolean showMessage) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<RequestMenuPayload> TYPE =
            new CustomPacketPayload.Type<>(ArcaneClash.id("request_menu"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RequestMenuPayload> CODEC =
            StreamCodec.of(
                    (buf, payload) -> buf.writeBoolean(payload.showMessage()),
                    buf -> new RequestMenuPayload(buf.readBoolean())
            );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
