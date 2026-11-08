package com.arcaneclash.net;

import com.arcaneclash.ArcaneClash;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client -> server: "I pressed the key for spell slot N".
 * The server owns validation, so the client never sends spell ids.
 */
public record CastSpellPayload(int slot) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<CastSpellPayload> TYPE =
            new CustomPacketPayload.Type<>(ArcaneClash.id("cast_spell"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CastSpellPayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, CastSpellPayload::slot,
                    CastSpellPayload::new
            );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
