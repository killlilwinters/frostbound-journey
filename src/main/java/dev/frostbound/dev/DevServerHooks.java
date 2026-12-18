package dev.frostbound.dev;

import dev.frostbound.Frostbound;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/** Dev-only: with -Dfrostbound.worldgenAndExit=true the server generates its world, saves, and halts. */
public final class DevServerHooks {
    public static void install(IEventBus gameBus) {
        if (!Boolean.getBoolean("frostbound.worldgenAndExit")) return;
        gameBus.addListener(ServerStartedEvent.class, e -> {
            Frostbound.LOGGER.info("[Dev] world generated, halting server");
            e.getServer().halt(false);
        });
    }

    private DevServerHooks() {}
}
