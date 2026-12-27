package dev.frostbound.skill;

import dev.frostbound.Frostbound;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client -> server: somebody would like to go back to the signpost of a path. The server decides. */
public record TurnBackPayload(WinterSkill.Path path) implements CustomPacketPayload {
    public static final Type<TurnBackPayload> TYPE = new Type<>(Frostbound.id("turn_back"));
    private static final WinterSkill.Path[] PATHS = WinterSkill.Path.values();
    public static final StreamCodec<ByteBuf, TurnBackPayload> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(i -> new TurnBackPayload(PATHS[Math.floorMod(i, PATHS.length)]), p -> p.path().ordinal());

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(TurnBackPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) Skills.turnBack(player, payload.path());
    }
}
