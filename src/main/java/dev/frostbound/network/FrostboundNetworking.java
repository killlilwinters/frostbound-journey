package dev.frostbound.network;

import dev.frostbound.core.FrostboundWorldData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Payload registry. Server-bound payloads get their handler here; client-bound payloads are registered here
 * without a handler and the client attaches one in {@code FrostboundClient} (keeps client classes off servers).
 */
public final class FrostboundNetworking {
    public static final String PROTOCOL = "1";

    private FrostboundNetworking() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(FrostboundNetworking::register);
    }

    private static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar r = event.registrar(PROTOCOL);
        r.playToClient(WorldStatePayload.TYPE, WorldStatePayload.STREAM_CODEC);
    }

    public static WorldStatePayload snapshot(MinecraftServer server) {
        FrostboundWorldData d = FrostboundWorldData.get(server);
        return new WorldStatePayload(d.state(), d.lastSeenDay(), d.blizzardActive());
    }

    public static void syncWorldState(MinecraftServer server) {
        PacketDistributor.sendToAllPlayers(snapshot(server));
    }

    public static void syncWorldState(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, snapshot(player.level().getServer()));
    }
}
