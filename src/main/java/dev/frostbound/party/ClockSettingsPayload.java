package dev.frostbound.party;

import dev.frostbound.Frostbound;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client -> server: someone set the countdown clock at {@code pos}, by the calendar of the time zone they live in. */
public record ClockSettingsPayload(BlockPos pos, CountdownClockEntity.Mode mode, int seconds, int year, String zone) implements CustomPacketPayload {
    public static final Type<ClockSettingsPayload> TYPE = new Type<>(Frostbound.id("clock_settings"));
    private static final CountdownClockEntity.Mode[] MODES = CountdownClockEntity.Mode.values();
    public static final StreamCodec<ByteBuf, ClockSettingsPayload> STREAM_CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC, ClockSettingsPayload::pos,
        ByteBufCodecs.VAR_INT.map(i -> MODES[Math.floorMod(i, MODES.length)], Enum::ordinal), ClockSettingsPayload::mode,
        ByteBufCodecs.VAR_INT, ClockSettingsPayload::seconds,
        ByteBufCodecs.INT, ClockSettingsPayload::year,
        ByteBufCodecs.stringUtf8(64), ClockSettingsPayload::zone,
        ClockSettingsPayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    /** Whoever sends this has to stand by the clock and be allowed to touch it. */
    public static void handle(ClockSettingsPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || player.isSpectator()) return;
        if (!player.isWithinBlockInteractionRange(payload.pos(), 4.0) || !player.level().mayInteract(player, payload.pos())) return;
        if (player.level().getBlockEntity(payload.pos()) instanceof CountdownClockEntity clock) 
            clock.set(player.level(), payload.mode(), payload.seconds(), payload.year(), CountdownClockEntity.zone(payload.zone()));
    }
}
