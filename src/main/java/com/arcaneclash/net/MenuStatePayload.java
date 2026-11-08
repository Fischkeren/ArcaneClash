package com.arcaneclash.net;

import com.arcaneclash.ArcaneClash;
import com.arcaneclash.game.GamePhase;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> client snapshot of the selection menu.
 * The {@code flags} field packs the phase ordinal and the "open" bit to keep
 * the payload compact.
 */
public record MenuStatePayload(
        int flags,
        String teamId,
        String classId,
        String loadout,
        int teamSize,
        int redCount,
        int blueCount
) implements CustomPacketPayload {
    private static final int PHASE_MASK = 0b111;
    private static final int OPEN_BIT = 0b1000;
    private static final int ALLOW_BIT = 0b10000;

    public static final CustomPacketPayload.Type<MenuStatePayload> TYPE =
            new CustomPacketPayload.Type<>(ArcaneClash.id("menu_state"));

    public static final StreamCodec<RegistryFriendlyByteBuf, MenuStatePayload> CODEC =
            StreamCodec.of(
                    (buf, payload) -> {
                        buf.writeVarInt(payload.flags());
                        buf.writeUtf(payload.teamId());
                        buf.writeUtf(payload.classId());
                        buf.writeUtf(payload.loadout());
                        buf.writeVarInt(payload.teamSize());
                        buf.writeVarInt(payload.redCount());
                        buf.writeVarInt(payload.blueCount());
                    },
                    buf -> new MenuStatePayload(
                            buf.readVarInt(),
                            buf.readUtf(),
                            buf.readUtf(),
                            buf.readUtf(),
                            buf.readVarInt(),
                            buf.readVarInt(),
                            buf.readVarInt()
                    )
            );

    public static int pack(GamePhase phase, boolean open, boolean allowed) {
        return (phase.ordinal() & PHASE_MASK)
                | (open ? OPEN_BIT : 0)
                | (allowed ? ALLOW_BIT : 0);
    }

    public boolean open() {
        return (flags & OPEN_BIT) != 0;
    }

    public boolean allowed() {
        return (flags & ALLOW_BIT) != 0;
    }

    public GamePhase phase() {
        return GamePhase.values()[flags & PHASE_MASK];
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
