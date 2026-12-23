package dev.frostbound.dev;

import dev.frostbound.Frostbound;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/** Dev-only: with -Dfrostbound.worldgenAndExit=true the server generates its world, saves, and halts. */
public final class DevServerHooks {
    public static void install(IEventBus gameBus) {
        String map = System.getProperty("frostbound.terrainMap");
        if (map != null) {
            gameBus.addListener(ServerStartedEvent.class, e -> {
                new Thread(() -> {                    // not on the server thread: the watchdog would kill a slow drawing
                    TerrainMap.draw(e.getServer(), map);
                    e.getServer().halt(false);
                }, "terrain map").start();
            });
        }
        if (!Boolean.getBoolean("frostbound.worldgenAndExit")) return;
        gameBus.addListener(ServerStartedEvent.class, e -> {
            Frostbound.LOGGER.info("[Dev] world generated, halting server");
            e.getServer().halt(false);
        });
    }

    private DevServerHooks() {}
}
