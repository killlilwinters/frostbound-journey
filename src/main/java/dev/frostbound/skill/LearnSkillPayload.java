package dev.frostbound.skill;

import dev.frostbound.Frostbound;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client -> server: somebody would like to learn the next rank of a skill. The server decides. */
public record LearnSkillPayload(WinterSkill skill) implements CustomPacketPayload {
    public static final Type<LearnSkillPayload> TYPE = new Type<>(Frostbound.id("learn_skill"));
    public static final StreamCodec<ByteBuf, LearnSkillPayload> STREAM_CODEC = WinterSkill.STREAM_CODEC.map(LearnSkillPayload::new, LearnSkillPayload::skill);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(LearnSkillPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) Skills.learn(player, payload.skill());
    }
}
