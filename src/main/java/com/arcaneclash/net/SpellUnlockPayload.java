package com.arcaneclash.net;

import com.arcaneclash.ArcaneClash;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> client mirror of the match's unlocked spell sets. Comma-separated
 * spell ids; an empty string means nothing of that school is unlocked yet.
 */
public record SpellUnlockPayload(String black, String ancient)
        implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SpellUnlockPayload> TYPE =
            new CustomPacketPayload.Type<>(ArcaneClash.id("spell_unlocks"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SpellUnlockPayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, SpellUnlockPayload::black,
                    ByteBufCodecs.STRING_UTF8, SpellUnlockPayload::ancient,
                    SpellUnlockPayload::new
            );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
