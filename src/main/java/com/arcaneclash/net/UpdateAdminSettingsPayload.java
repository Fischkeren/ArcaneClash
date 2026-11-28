package com.arcaneclash.net;

import com.arcaneclash.ArcaneClash;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client -> server: update the admin backend settings. The server verifies
 * that the sender is an operator before applying it.
 */
public record UpdateAdminSettingsPayload(
        boolean allowClassMenuBeforeStart,
        boolean autoOpenClassMenuBeforeStart,
        boolean showCombatHudBeforeStart,
        int teamSize,
        int totalRounds,
        boolean overtime,
        int blackUnlockRound,
        boolean blackRandom,
        int blackUnlockInterval,
        int ancientUnlockRound,
        boolean ancientRandom,
        int ancientUnlockInterval,
        boolean allowSkillsBeforeStart,
        int matchMode,
        int captureScore
) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<UpdateAdminSettingsPayload> TYPE =
            new CustomPacketPayload.Type<>(ArcaneClash.id("update_admin_settings"));

    public static final StreamCodec<RegistryFriendlyByteBuf, UpdateAdminSettingsPayload> CODEC =
            StreamCodec.of(
                    (buf, payload) -> {
                        buf.writeBoolean(payload.allowClassMenuBeforeStart());
                        buf.writeBoolean(payload.autoOpenClassMenuBeforeStart());
                        buf.writeBoolean(payload.showCombatHudBeforeStart());
                        buf.writeVarInt(payload.teamSize());
                        buf.writeVarInt(payload.totalRounds());
                        buf.writeBoolean(payload.overtime());
                        buf.writeVarInt(payload.blackUnlockRound());
                        buf.writeBoolean(payload.blackRandom());
                        buf.writeVarInt(payload.blackUnlockInterval());
                        buf.writeVarInt(payload.ancientUnlockRound());
                        buf.writeBoolean(payload.ancientRandom());
                        buf.writeVarInt(payload.ancientUnlockInterval());
                        buf.writeBoolean(payload.allowSkillsBeforeStart());
                        buf.writeVarInt(payload.matchMode());
                        buf.writeVarInt(payload.captureScore());
                    },
                    buf -> new UpdateAdminSettingsPayload(
                            buf.readBoolean(),
                            buf.readBoolean(),
                            buf.readBoolean(),
                            buf.readVarInt(),
                            buf.readVarInt(),
                            buf.readBoolean(),
                            buf.readVarInt(),
                            buf.readBoolean(),
                            buf.readVarInt(),
                            buf.readVarInt(),
                            buf.readBoolean(),
                            buf.readVarInt(),
                            buf.readBoolean(),
                            buf.readVarInt(),
                            buf.readVarInt()
                    )
            );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
