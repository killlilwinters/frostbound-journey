package dev.frostbound.network;

import dev.frostbound.Frostbound;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server -> client: the player has walked into a fight for an outpost, its labyrinth or a village, or out of it. */
public record MusicCuePayload(MusicCue cue) implements CustomPacketPayload {
    public static final Type<MusicCuePayload> TYPE = new Type<>(Frostbound.id("music_cue"));
    public static final StreamCodec<ByteBuf, MusicCuePayload> STREAM_CODEC = MusicCue.STREAM_CODEC.map(MusicCuePayload::new, MusicCuePayload::cue);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
