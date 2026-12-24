package dev.frostbound.tale.world;

import dev.frostbound.Frostbound;
import dev.frostbound.worldgen.FrostboundBiomes;
import dev.frostbound.worldgen.feature.FeatureUtil;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.synth.Noise;

/**
 * The lie of the glass-pipe gorge round one chunk, read off the same winding line that gen_terrain.py carves it by. Its value is 0 in the middle of the stream and grows to either side, below
 * zero on the one and above it on the other; a hundredth is about three blocks. So whatever runs along the gorge can be built chunk by chunk and still meet at every border.
 */
final class Chasm {
    /** The ledges lie at this height, give or take two blocks. */
    static final int LEDGE = 90;
    /** Where the ledge begins, where the rails run on it, where the cliff behind it stands, and beyond what there is no open air any more. */
    static final double BRINK = 0.060, RAILS = 0.069, CLIFF = 0.091, RIM = 0.110;
    private static final int MARGIN = 26, SPAN = 16 + 2 * MARGIN;

    final Brush b;
    final int x0, z0;
    private final Noise line;
    private final double[] known = new double[SPAN * SPAN];

    Chasm(Brush b) {
        this.b = b;
        x0 = b.at().getX() & ~15;
        z0 = b.at().getZ() & ~15;
        line = line(b.level());
        Arrays.fill(known, Double.NaN);
    }

    static Noise line(WorldGenLevel level) {
        return level.getLevel().getChunkSource().randomState().getOrCreateNoise(ResourceKey.create(Registries.NOISE, Frostbound.id("gorge")));
    }

    double n(int x, int z) {
        int i = x - x0 + MARGIN, j = z - z0 + MARGIN;
        if (i < 0 || j < 0 || i >= SPAN || j >= SPAN) return line.get(x, 0, z);
        double v = known[i * SPAN + j];
        return Double.isNaN(v) ? known[i * SPAN + j] = line.get(x, 0, z) : v;
    }

    double n(BlockPos p) {
        return n(p.getX(), p.getZ());
    }

    /** Whether any of this chunk lies nearer to the middle of the gorge than this. */
    boolean within(double reach) {
        for (int x = 0; x <= 16; x += 4) for (int z = 0; z <= 16; z += 4) if (Math.abs(n(x0 + x, z0 + z)) < reach + 0.008) return true;
        return false;
    }

    boolean land(int x, int z) {
        return b.level().getBiome(new BlockPos(x, LEDGE, z)).is(FrostboundBiomes.GLASS_PIPE_CARAMEL_GORGE);
    }

    boolean own(int x, int z) {
        return (x & ~15) == x0 && (z & ~15) == z0;
    }

    /** Only what lies in this chunk is written; the chunk next door comes to the same conclusions and writes its own. */
    void put(int x, int y, int z, BlockState s) {
        if (own(x, z)) b.force(new BlockPos(x, y, z), s);
    }

    void open(int x, int y, int z, BlockState s) {
        if (own(x, z)) b.open(new BlockPos(x, y, z), s);
    }

    double gx(int x, int z) {
        return (n(x + 2, z) - n(x - 2, z)) / 4;
    }

    double gz(int x, int z) {
        return (n(x, z + 2) - n(x, z - 2)) / 4;
    }

    /** The side on which the chasm lies, seen from a ledge. */
    Direction down(int x, int z) {
        double k = n(x, z) > 0 ? -1 : 1, gx = gx(x, z) * k, gz = gz(x, z) * k;
        return Math.abs(gx) > Math.abs(gz) ? gx > 0 ? Direction.EAST : Direction.WEST : gz > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    /** From a point in the country to the nearest one where the line has this value, or null when it is not near. */
    BlockPos slide(int x, int z, double to) {
        double px = x, pz = z;
        for (int k = 0; k < 14; k++) {
            double here = line.get(px, 0, pz) - to, gx = (line.get(px + 1, 0, pz) - line.get(px - 1, 0, pz)) / 2, gz = (line.get(px, 0, pz + 1) - line.get(px, 0, pz - 1)) / 2;
            if (Math.abs(here) < 0.0012) return new BlockPos((int) Math.floor(px), LEDGE, (int) Math.floor(pz));
            double steep = Math.max(1e-7, gx * gx + gz * gz), step = Math.clamp(-here / steep, -8 / Math.sqrt(steep), 8 / Math.sqrt(steep));
            px += gx * step;
            pz += gz * step;
            if (Math.abs(px - x) > 40 || Math.abs(pz - z) > 40) return null;
        }
        return null;
    }

    // ------------------------------------------------------------------------- the track
    boolean rail(int x, int z) {
        if (n(x, z) < RAILS) return false;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (n(x + dx, z + dz) < RAILS) return land(x, z);
        return false;
    }

    /** Counts along the track: every rail is one more than the one before. Which way it counts depends on how the gorge runs here. */
    int mile(int x, int z) {
        return gx(x, z) * gz(x, z) <= 0 ? x + z : x - z;
    }

    // ------------------------------------------------------------------------- the ground
    /** Rock, earth or snow as it was before anybody came. */
    static boolean natural(BlockState s) {
        return s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.DIRT) || s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.COARSE_DIRT) || s.is(Blocks.GRAVEL) || s.is(Blocks.CALCITE)
            || s.is(Blocks.MUD) || s.is(BlockTags.ORES) || s.is(BlockTags.ICE);
    }

    static boolean soft(BlockState s) {
        return s.isAir() || FeatureUtil.isOpen(s) || FeatureUtil.isFoliage(s) || s.is(BlockTags.LOGS);
    }

    /** The highest natural ground at or below this height, or {@link Settlement#NONE}. */
    int floor(int x, int z, int from) {
        for (int y = from; y > from - 60; y--) if (natural(b.get(new BlockPos(x, y, z)))) return y;
        return Settlement.NONE;
    }

    static RandomSource dice(long seed, int i, int j, int salt) {
        return RandomSource.create((seed ^ salt * 0x5DEECE66DL) + i * 341873128712L ^ j * 132897987541L);
    }
}
