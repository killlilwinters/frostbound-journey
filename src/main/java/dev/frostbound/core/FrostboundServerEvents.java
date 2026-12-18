package dev.frostbound.core;

import dev.frostbound.network.FrostboundNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Game-bus wiring for world-state bookkeeping: day counter, login sync, commands. */
public final class FrostboundServerEvents {
    public static final long TICKS_PER_DAY = 24000L;

    private FrostboundServerEvents() {}

    public static void install(IEventBus gameBus) {
        gameBus.addListener(FrostboundServerEvents::onServerTick);
        gameBus.addListener(FrostboundServerEvents::onLogin);
        gameBus.addListener((RegisterCommandsEvent e) -> FrostboundCommands.register(e.getDispatcher()));
    }

    /** Day 1 is the first day of the world. Derived from the overworld clock so /time set behaves. */
    public static long currentDay(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        return overworld.getOverworldClockTime() / TICKS_PER_DAY + 1L;
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 != 0) return;
        FrostboundWorldData data = FrostboundWorldData.get(server);
        long day = currentDay(server);
        if (day != data.lastSeenDay()) {
            data.setLastSeenDay(day);
            FrostboundNetworking.syncWorldState(server);
        }
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            FrostboundNetworking.syncWorldState(player);
        }
    }
}
