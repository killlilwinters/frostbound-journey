package dev.frostbound.realm;

import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.minecraft.util.RandomSource;

/**
 * Which part of the realm's sky belongs to the Spun-Sugar Cloud Reefs. They lie round the Confectionery Works, east of the Citadel, and in patches further out. Like the Citadel they are in the
 * same place in every world, because a biome has to be known before the seed is.
 */
final class Reefs {
    /** The middle of the Confectionery Works. */
    static final int WORKS_X = 288, WORKS_Z = -96;
    private static final SimplexNoise SWIRL = new SimplexNoise(RandomSource.create(8_041_224L));

    /** The lattice cells the Works stand in. No island floats there. */
    static boolean works(int ix, int iz) { return ix >= 4 && ix <= 5 && iz >= -3 && iz <= 0; }

    static boolean here(int x, int z) {
        // the road from the portal to the Citadel, and the sky round it, stay white
        if (Math.abs(x) < 118 && z > -480 && z < 230) return false;
        double d = Math.hypot(x - WORKS_X, (z - WORKS_Z) * 0.92), wave = SWIRL.get(x * 0.009, z * 0.009);
        return d < 285 + 55 * wave || SWIRL.get(x * 0.0031 + 40, z * 0.0031) + 0.25 * wave > 0.20;
    }

    private Reefs() {}
}
