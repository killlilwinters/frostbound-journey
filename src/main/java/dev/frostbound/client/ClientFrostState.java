package dev.frostbound.client;

import dev.frostbound.core.WorldState;
import dev.frostbound.network.WorldStatePayload;

/** Client-side mirror of the server's world arc, fed by {@link WorldStatePayload}. */
public final class ClientFrostState {
    private static WorldState state = WorldState.CURSED_WINTER;
    private static long day = 1L;
    private static boolean blizzard;

    private ClientFrostState() {}

    static void accept(WorldStatePayload p) {
        state = p.state();
        day = p.day();
        blizzard = p.blizzard();
    }

    public static WorldState state() { return state; }
    public static long day() { return day; }
    public static boolean blizzard() { return blizzard; }
}
