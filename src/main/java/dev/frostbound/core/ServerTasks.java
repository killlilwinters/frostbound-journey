package dev.frostbound.core;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Tiny delayed-task queue on the server thread (jingles, staged gift events, boss choreography). */
public final class ServerTasks {
    private record Task(long runAt, Runnable action) {}

    private static final List<Task> TASKS = new ArrayList<>();
    private static final List<Task> PENDING = new ArrayList<>();
    private static long now;
    private static int failures;

    private ServerTasks() {}

    public static void install(IEventBus gameBus) {
        gameBus.addListener((ServerTickEvent.Post e) -> tick(e.getServer()));
        gameBus.addListener((ServerStoppedEvent e) -> { TASKS.clear(); PENDING.clear(); });
    }

    public static void schedule(int delayTicks, Runnable action) {
        synchronized (PENDING) {
            PENDING.add(new Task(now + Math.max(1, delayTicks), action));
        }
    }

    /** How many tasks have thrown something since the server came up. For tests. */
    public static int failures() { return failures; }

    private static void tick(MinecraftServer server) {
        now++;
        synchronized (PENDING) {
            TASKS.addAll(PENDING);
            PENDING.clear();
        }
        Iterator<Task> it = TASKS.iterator();
        List<Task> due = new ArrayList<>();
        while (it.hasNext()) {
            Task t = it.next();
            if (t.runAt() <= now) {
                due.add(t);
                it.remove();
            }
        }
        for (Task t : due) {
            try {
                t.action().run();
            } catch (RuntimeException ex) {
                failures++;
                dev.frostbound.Frostbound.LOGGER.error("Scheduled Frostbound task failed", ex);
            }
        }
    }
}
