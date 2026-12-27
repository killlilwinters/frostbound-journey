package dev.frostbound.prank;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Snow on somebody's head: since when, by the world's clock, and on which side of it (0 the face, then to their right). Everybody around sees it. */
public record Splat(long since, int side) {
    /** Nobody has thrown anything yet. */
    public static final Splat NONE = new Splat(Long.MIN_VALUE / 2, 0);
    public static final StreamCodec<ByteBuf, Splat> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_LONG, Splat::since, ByteBufCodecs.VAR_INT, Splat::side, Splat::new);
    /** So long it takes to melt, and in so many steps. */
    public static final int MELTS = 180, STAGES = 3;

    /** How far it has melted, from 0 to {@link #STAGES}, where nothing is left. */
    public int stage(long now) {
        long age = now - since;
        return age < 0 || age >= MELTS ? STAGES : age < MELTS * 4 / 9 ? 0 : age < MELTS * 7 / 9 ? 1 : 2;
    }
}
