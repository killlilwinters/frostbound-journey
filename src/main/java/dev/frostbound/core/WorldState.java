package dev.frostbound.core;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/** The global progression state of a world (spec §4). */
public enum WorldState implements StringRepresentable {
    CURSED_WINTER("cursed_winter"),
    LIBERATED_NEW_YEAR("liberated_new_year");

    public static final Codec<WorldState> CODEC = StringRepresentable.fromEnum(WorldState::values);
    public static final StreamCodec<ByteBuf, WorldState> STREAM_CODEC =
        ByteBufCodecs.idMapper(i -> values()[i], WorldState::ordinal);

    private final String serialized;

    WorldState(String serialized) {
        this.serialized = serialized;
    }

    @Override
    public String getSerializedName() {
        return serialized;
    }

    public boolean liberated() {
        return this == LIBERATED_NEW_YEAR;
    }
}
