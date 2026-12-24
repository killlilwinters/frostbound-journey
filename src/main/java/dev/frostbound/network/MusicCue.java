package dev.frostbound.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** What only the server knows about where a player is, as far as the music needs it. */
public enum MusicCue {
    NONE, RAID, LABYRINTH, BAZAAR, ABBEY, WORKS, WORKS_FROZEN;

    public static final StreamCodec<ByteBuf, MusicCue> STREAM_CODEC =
        ByteBufCodecs.VAR_INT.map(i -> i >= 0 && i < values().length ? values()[i] : NONE, MusicCue::ordinal);
}
