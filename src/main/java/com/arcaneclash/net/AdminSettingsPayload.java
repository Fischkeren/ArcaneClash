package com.arcaneclash.net;

import com.arcaneclash.ArcaneClash;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> client snapshot of the admin backend settings: the three lobby
 * switches plus match format and spell-unlock schedule.
 */
public record AdminSettingsPayload(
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
    public static final CustomPacketPayload.Type<AdminSettingsPayload> TYPE =
            new CustomPacketPayload.Type<>(ArcaneClash.id("admin_settings"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AdminSettingsPayload> CODEC =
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
                    buf -> new AdminSettingsPayload(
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
