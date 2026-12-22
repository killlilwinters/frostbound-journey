package dev.frostbound.citadel;

import net.minecraft.world.phys.Vec3;

/** Where the Frost King's indoor blizzard rages. Filled in by the client's copy of the king, read by its fog and wind. */
public final class Whiteout {
    private static final double REACH = 48.0;
    private static Vec3 eye = Vec3.ZERO;
    private static long until;

    static void rage(Vec3 at) {
        eye = at;
        until = System.nanoTime() + 1_000_000_000L;
    }

    public static boolean at(Vec3 spot) {
        return System.nanoTime() < until && spot.closerThan(eye, REACH);
    }

    private Whiteout() {}
}
