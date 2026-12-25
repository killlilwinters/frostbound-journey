package dev.frostbound.network;

import dev.frostbound.Frostbound;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** Server -> client: where aurora lamps burn round the player, near and far. */
public record AuroraLightsPayload(ResourceKey<Level> dimension, List<BlockPos> stars) implements CustomPacketPayload {
    public static final Type<AuroraLightsPayload> TYPE = new Type<>(Frostbound.id("aurora_lights"));
    public static final StreamCodec<ByteBuf, AuroraLightsPayload> STREAM_CODEC = StreamCodec.composite(
            ResourceKey.streamCodec(Registries.DIMENSION), AuroraLightsPayload::dimension,
            BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list()), AuroraLightsPayload::stars, AuroraLightsPayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
