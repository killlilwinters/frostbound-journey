package dev.frostbound.network;

import dev.frostbound.Frostbound;
import dev.frostbound.core.WorldState;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server -> client: global progression state, current day and whether a blizzard is raging. */
public record WorldStatePayload(WorldState state, long day, boolean blizzard) implements CustomPacketPayload {
    public static final Type<WorldStatePayload> TYPE = new Type<>(Frostbound.id("world_state"));
    public static final StreamCodec<ByteBuf, WorldStatePayload> STREAM_CODEC = StreamCodec.composite(
        WorldState.STREAM_CODEC, WorldStatePayload::state,
        ByteBufCodecs.VAR_LONG, WorldStatePayload::day,
        ByteBufCodecs.BOOL, WorldStatePayload::blizzard,
        WorldStatePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
