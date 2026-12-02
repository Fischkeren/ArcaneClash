package com.arcaneclash.net;

import com.arcaneclash.ArcaneClash;
import com.arcaneclash.game.GamePhase;
import com.arcaneclash.game.Team;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> client combat snapshot used by the HUD and game menu: class,
 * loadout, resource, cooldowns, round info and ultimate channel progress.
 */
public record CombatSyncPayload(
        String classId,
        String loadout,
        int mana,
        int maxMana,
        int shield,
        int shieldColor,
        int resilience,
        int cooldown0,
        int cooldown1,
        int cooldown2,
        int cooldown3,
        int cooldown4,
        int flags,
        int roundNumber,
        int redWins,
        int blueWins,
        int channelRemaining,
        int channelTotal,
        int costMultiplier,
        int cooldownMultiplier,
        int droughtRemaining
) implements CustomPacketPayload {
    private static final int ACTIVE_BIT = 0b1;
    private static final int ALIVE_BIT = 0b10;
    private static final int PHASE_SHIFT = 2;
    private static final int TEAM_SHIFT = 5;

    public static final CustomPacketPayload.Type<CombatSyncPayload> TYPE =
            new CustomPacketPayload.Type<>(ArcaneClash.id("combat_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CombatSyncPayload> CODEC =
            StreamCodec.of(
                    (buf, payload) -> {
                        buf.writeUtf(payload.classId());
                        buf.writeUtf(payload.loadout());
                        buf.writeVarInt(payload.mana());
                        buf.writeVarInt(payload.maxMana());
                        buf.writeVarInt(payload.shield());
                        buf.writeVarInt(payload.shieldColor());
                        buf.writeVarInt(payload.resilience());
                        buf.writeVarInt(payload.cooldown0());
                        buf.writeVarInt(payload.cooldown1());
                        buf.writeVarInt(payload.cooldown2());
                        buf.writeVarInt(payload.cooldown3());
                        buf.writeVarInt(payload.cooldown4());
                        buf.writeVarInt(payload.flags());
                        buf.writeVarInt(payload.roundNumber());
                        buf.writeVarInt(payload.redWins());
                        buf.writeVarInt(payload.blueWins());
                        buf.writeVarInt(payload.channelRemaining());
                        buf.writeVarInt(payload.channelTotal());
                        buf.writeVarInt(payload.costMultiplier());
                        buf.writeVarInt(payload.cooldownMultiplier());
                        buf.writeVarInt(payload.droughtRemaining());
                    },
                    buf -> new CombatSyncPayload(
                            buf.readUtf(),
                            buf.readUtf(),
                            buf.readVarInt(),
                            buf.readVarInt(),
                            buf.readVarInt(),
                            buf.readVarInt(),
                            buf.readVarInt(),
                            buf.readVarInt(),
                            buf.readVarInt(),
                            buf.readVarInt(),
                            buf.readVarInt(),
                            buf.readVarInt(),
                            buf.readVarInt(),
                            buf.readVarInt(),
                            buf.readVarInt(),
                            buf.readVarInt(),
                            buf.readVarInt(),
                            buf.readVarInt(),
                            buf.readVarInt(),
                            buf.readVarInt(),
                            buf.readVarInt()
                    )
            );

    public static int pack(boolean active, boolean alive, GamePhase phase, Team team) {
        int teamBits = team == null ? 0 : team.ordinal() + 1;
        return (active ? ACTIVE_BIT : 0)
                | (alive ? ALIVE_BIT : 0)
                | ((phase.ordinal() & 0b111) << PHASE_SHIFT)
                | ((teamBits & 0b11) << TEAM_SHIFT);
    }

    public boolean active() {
        return (flags & ACTIVE_BIT) != 0;
    }

    public boolean alive() {
        return (flags & ALIVE_BIT) != 0;
    }

    public GamePhase phase() {
        return GamePhase.values()[(flags >> PHASE_SHIFT) & 0b111];
    }

    public int teamBits() {
        return (flags >> TEAM_SHIFT) & 0b11;
    }

    public int cooldown(int slot) {
        return switch (slot) {
            case 0 -> cooldown0;
            case 1 -> cooldown1;
            case 2 -> cooldown2;
            case 3 -> cooldown3;
            case 4 -> cooldown4;
            default -> 0;
        };
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
