package com.arcaneclash.net;

import com.arcaneclash.ArcaneClash;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client -> server: replace the regular spell loadout.
 * Spell ids are comma separated; the server validates them against the
 * faction pool and truncates to four entries.
 */
public record SelectLoadoutPayload(String spells) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SelectLoadoutPayload> TYPE =
            new CustomPacketPayload.Type<>(ArcaneClash.id("select_loadout"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SelectLoadoutPayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, SelectLoadoutPayload::spells,
                    SelectLoadoutPayload::new
            );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
