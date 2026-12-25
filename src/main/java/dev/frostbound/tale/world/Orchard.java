package dev.frostbound.tale.world;

import dev.frostbound.Frostbound;
import dev.frostbound.cotton.Cotton;
import dev.frostbound.cotton.Flavor;
import dev.frostbound.sweet.SweetBlocks;
import dev.frostbound.worldgen.FrostboundBiomes;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.synth.Noise;
import org.jspecify.annotations.Nullable;

/**
 * The rows of the Cotton Candy Orchard. The land climbs in long low steps, and everything follows them: on each step stands a row of trees of a single color, or several where it is wide, and on
 * every third runs a lane for the carts. The steps are lines of equal height of one function of x and z, the same that tools/worldgen/gen_terrain.py builds the ground from (frostbound:orchard_steps),
 * so each chunk knows by itself where its trees stand.
 */
final class Orchard {
    /** Height of the function where the lowest step begins, and from one step to the next. */
    private static final double FIRST = -0.300, STEP = 0.060;
    /** Which part of a step is level ground, and its middle: the rest is the bank. */
    private static final double LEVEL = 0.80, MIDDLE = 0.60;
    /** Ground of the lowest step. Each further one lies two blocks higher. */
    private static final int LOWEST = 66, HIGHEST = 12;
    /** Blocks between two trees of a row, and about as much between two rows on the same step. */
    private static final int APART = 6;
    private static final double ROWS = 7.2;
    /** Nearer to the middle of the brook than this grows nothing in rows. */
    static final double BANK = 0.048;
    /** And as far as this it is wet. */
    static final double SHORE = 0.019;
    private static final int MARGIN = 9, SPAN = 16 + 2 * MARGIN;

    private final Brush b;
    private final int x0, z0;
    private final Noise steps, line;
    private final double[] known = new double[SPAN * SPAN];

    private Orchard(Brush b) {
        this.b = b;
        x0 = b.at().getX() & ~15;
        z0 = b.at().getZ() & ~15;
        steps = noise(b.level(), "terraces");
        line = noise(b.level(), "gorge");
        Arrays.fill(known, Double.NaN);
    }

    private static Noise noise(WorldGenLevel level, String name) {
        return noise(level.getLevel().getChunkSource().randomState(), name);
    }

    private static Noise noise(RandomState state, String name) {
        return state.getOrCreateNoise(ResourceKey.create(Registries.NOISE, Frostbound.id(name)));
    }

    /** The brook runs where this is nought. */
    static Noise line(RandomState state) {
        return noise(state, "gorge");
    }

    /** On which step this column lies, and how far across it: 3.5 is the middle of the third. */
    private double step(int x, int z) {
        int i = x - x0 + MARGIN, j = z - z0 + MARGIN;
        boolean near = i >= 0 && j >= 0 && i < SPAN && j < SPAN;
        if (near && !Double.isNaN(known[i * SPAN + j])) return known[i * SPAN + j];
        double v = (Math.min(steps.get(x, 0, z), 1.4 * Math.abs(line.get(x, 0, z)) - 0.356) - FIRST) / STEP;
        return near ? known[i * SPAN + j] = v : v;
    }

    double brook(int x, int z) {
        return Math.abs(line.get(x, 0, z));
    }

    /** How wide the step is here, in blocks. */
    private double wide(int x, int z) {
        double gx = (step(x + 3, z) - step(x - 3, z)) / 6, gz = (step(x, z + 3) - step(x, z - 3)) / 6;
        return Math.min(400, 1 / Math.max(1e-4, Math.hypot(gx, gz)));
    }

    private static int rows(double wide) {
        int n = (int) (LEVEL * wide / ROWS);
        return n < 3 ? 1 : Math.min(11, n % 2 == 0 ? n - 1 : n);
    }

    private static boolean lane(int step) {
        return Math.floorMod(step, 3) == 2;
    }

    /** One color to a step, and never the same on both sides of a lane. */
    private static Flavor color(int step, boolean upper) {
        int k = Math.floorMod(step, 9);
        if (lane(step)) k = Math.floorMod(step + (upper ? 1 : -1), 9);
        return switch (k) {
            case 0, 4 -> Flavor.PINK;
            case 1, 6 -> Flavor.LILAC;
            default -> Flavor.LEMON;
        };
    }

    private static int luck(int x, int z, int salt) {
        long h = x * 73428767L ^ z * 912931L ^ salt * 19349663L;
        h = (h ^ h >>> 13) * 0x5DEECE66DL;
        return (int) ((h ^ h >>> 21) & 1023);
    }

    /** The color of the tree that stands in this column, or null. Trees stand where a row crosses the lines of a wide grid, so they line up across the rows too, as in any orchard. */
    private @Nullable Flavor tree(int x, int z) {
        double here = step(x, z), gx = Math.abs(step(x + 2, z) - step(x - 2, z)), gz = Math.abs(step(x, z + 2) - step(x, z - 2));
        boolean alongX = gz >= gx;
        double next = alongX ? step(x, z + 1) : step(x + 1, z), low = Math.min(here, next), high = Math.max(here, next);
        int cross = alongX ? x : z, n = rows(wide(x, z));
        for (int k = (int) Math.floor(low); k <= (int) Math.floor(high); k++) for (int j = 0; j < n; j++) {
            double at = k + MIDDLE + (j - (n - 1) / 2.0) * LEVEL / n;
            if (at < low || at >= high || lane(k) && j == (n - 1) / 2) continue;
            if (Math.floorMod(cross + (Math.floorMod(k + j, 2) == 0 ? 0 : APART / 2), APART) != 0) continue;
            return color(k, j > (n - 1) / 2);
        }
        return null;
    }

    /** How far this column lies from the middle of a lane, in blocks, or 99. */
    private double lane(int x, int z) {
        double s = step(x, z);
        int k = (int) Math.floor(s);
        return lane(k) ? Math.abs(s - k - MIDDLE) * wide(x, z) : 99;
    }

    private boolean own(int x, int z) {
        BlockPos p = new BlockPos(x, 72, z);
        // two chunks away nothing can be asked while the land is being made: there the map of the lands has to do
        return (b.reach(p) ? b.level().getBiome(p) : b.level().getUncachedBiome(x, 72, z)).is(FrostboundBiomes.COTTON_CANDY_ORCHARD);
    }

    // ------------------------------------------------------------------------- what is built of it
    /** Cuts the even slope into steps. Each is two blocks higher than the last, with half of that as a stair in front, so that one can walk up anywhere. */
    static boolean steps(Brush b) {
        Orchard o = new Orchard(b);
        List<int[]> built = SpindleHollow.boxes(b);
        for (int x = o.x0; x < o.x0 + 16; x++) for (int z = o.z0; z < o.z0 + 16; z++) {
            boolean taken = false;
            for (int[] q : built) taken |= x >= q[0] && z >= q[1] && x <= q[2] && z <= q[3];
            if (!taken) o.step(x, z, b.level());
        }
        return true;
    }

    /** The same for a building that reaches out of its own chunk. The land there may still lie as it came, and when its turn comes the house is standing on it: so {@link #steps} leaves it alone, and this
     *  has to be asked before anything is built. It does no harm to ask twice. */
    static void shape(Brush b, int[] box) {
        Orchard o = new Orchard(b);
        for (int x = box[0]; x <= box[2]; x++) for (int z = box[1]; z <= box[3]; z++) if (x >> 4 != o.x0 >> 4 || z >> 4 != o.z0 >> 4) if (b.reach(new BlockPos(x, 64, z))) o.step(x, z, b.level());
    }

    private void step(int x, int z, WorldGenLevel level) {
        if (!own(x, z)) return;
        int in = 0, all = 0;                                              // towards the neighbours the steps run out into the slope they were cut from
        for (int far = 4; far <= 12; far += 4) for (Direction d : Direction.Plane.HORIZONTAL) {
            all++;
            if (own(x + d.getStepX() * far, z + d.getStepZ() * far)) in++;
        }
        double weight = Math.clamp((in - all * 0.45) / (all * 0.5), 0, 1), s = step(x, z), brook = brook(x, z);
        if (weight <= 0) return;
        int k = Math.clamp((int) Math.floor(s), -1, HIGHEST);
        double want = LOWEST + 2 * (k + 1) - (k >= 0 && k < HIGHEST && (s - k) * wide(x, z) < 1.2 ? 1 : 0);
        int is = b.ground(x, z, Settlement.NONE);
        if (is == Settlement.NONE || want - is > 9) {
            if (weight < 0.5) return;
            is = mend(level, x, z, (brook < BANK ? CocoaValley.LEVEL - 5 : (int) want) - 4);
        }
        if (is - want > 11) return;
        int y = (int) Math.round(Mth.lerp(weight, is, want));
        if (brook < BANK) {
            if (weight > 0.6) bank(level, x, z, is, brook);
            return;
        }
        if (is == y || y <= CocoaValley.LEVEL) return;
        BlockState turf = b.get(new BlockPos(x, is, z)), earth = Blocks.DIRT.defaultBlockState();
        if (!turf.is(Blocks.GRASS_BLOCK) && !turf.is(Blocks.DIRT) && !turf.is(Blocks.GRAVEL) && !turf.is(Blocks.SAND)) turf = SweetBlocks.MINT_SUGAR_GRASS.get().defaultBlockState();
        for (int h = is + 1; h > y; h--) set(level, new BlockPos(x, h, z), Brush.AIR);
        for (int h = Math.min(is, y - 3); h < y; h++) set(level, new BlockPos(x, h, z), earth);
        set(level, new BlockPos(x, y, z), turf);
    }

    /** Where a ravine or a cave has broken through, somebody has filled it up long ago. Returns the height of the new ground. */
    private static int mend(WorldGenLevel level, int x, int z, int top) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, top, z);
        for (int k = 0; k < 90 && p.getY() > level.getMinY() + 5 && !level.getBlockState(p).canOcclude(); k++, p.move(Direction.DOWN)) level.setBlock(p, Blocks.STONE.defaultBlockState(), 2);
        set(level, new BlockPos(x, top, z), Blocks.STONE.defaultBlockState());
        return top;
    }

    /** The brook and the meadow beside it: a pale bed under four blocks of lemonade in the middle, then a shore no higher than the lemonade, so that anybody can climb out of it and a raccoon can reach in, then the turf up to the first row. */
    private static void bank(WorldGenLevel level, int x, int z, int is, double brook) {
        boolean wet = brook < SHORE;
        int y = wet ? CocoaValley.LEVEL - 1 - (int) Math.round(3 * Math.sqrt(1 - brook / SHORE)) : Math.min(67, CocoaValley.LEVEL + (int) ((brook - SHORE) / 0.0056));
        for (int h = Math.max(is, CocoaValley.LEVEL) + 1; h > y; h--) set(level, new BlockPos(x, h, z), wet && h <= CocoaValley.LEVEL ? SweetBlocks.PINK_LEMONADE.get().defaultBlockState() : Brush.AIR);
        BlockState bed = (luck(x >> 1, z >> 1, 7) < 420 ? Blocks.SNOW_BLOCK : Blocks.CALCITE).defaultBlockState();
        for (int h = Math.min(is, y - 3); h <= y; h++) set(level, new BlockPos(x, h, z), wet ? bed : h == y ? luck(x >> 2, z >> 2, 8) < 240 ? Blocks.GRASS_BLOCK.defaultBlockState() : SweetBlocks.MINT_SUGAR_GRASS.get().defaultBlockState() : Blocks.DIRT.defaultBlockState());
    }

    /** Also tells the heightmaps that everything else is planted by. */
    private static void set(WorldGenLevel level, BlockPos p, BlockState s) {
        level.setBlock(p, s, 2);
        var chunk = level.getChunk(p);
        for (Heightmap.Types map : new Heightmap.Types[] {Heightmap.Types.WORLD_SURFACE_WG, Heightmap.Types.OCEAN_FLOOR_WG}) chunk.getOrCreateHeightmapUnprimed(map).update(p.getX() & 15, p.getY(), p.getZ() & 15, s);
    }

    /** Two ruts with turf between them, and a lamp now and then. */
    static boolean lanes(Brush b) {
        Orchard o = new Orchard(b);
        boolean any = false;
        for (int x = o.x0; x < o.x0 + 16; x++) for (int z = o.z0; z < o.z0 + 16; z++) {
            double d = o.lane(x, z);
            if (d > 3.4 || o.brook(x, z) < BANK || !o.own(x, z)) continue;
            int y = b.ground(x, z, Settlement.NONE);
            if (y < CocoaValley.LEVEL + 1) continue;
            BlockPos p = new BlockPos(x, y, z);
            if (!SpindleHollow.free(b.moved(p), d < 1.9 ? 0 : 2)) continue;
            if (d < 1.9) {
                boolean rut = d >= 0.6 && d < 1.6;
                b.force(p, (rut ? b.chance(0.9) ? Blocks.DIRT_PATH : Blocks.COARSE_DIRT : SweetBlocks.MINT_SUGAR_GRASS.get()).defaultBlockState());
                if (b.get(p.above()).canBeReplaced() && !b.get(p.above()).isAir()) b.force(p.above(), Brush.AIR);
                any = true;
            } else if (d > 2.4 && luck(x, z, 5) < 9) {
                for (int k = 1; k <= 2; k++) b.open(p.above(k), Blocks.PALE_OAK_FENCE.defaultBlockState());
                b.open(p.above(3), Blocks.LANTERN.defaultBlockState());
            }
        }
        return any;
    }

    /** The trees whose stems stand in this chunk. */
    static boolean rows(Brush b) {
        Orchard o = new Orchard(b);
        boolean any = false;
        for (int x = o.x0; x < o.x0 + 16; x++) for (int z = o.z0; z < o.z0 + 16; z++) {
            Flavor flavor = o.tree(x, z);
            if (flavor == null || o.brook(x, z) < BANK || !o.own(x, z)) continue;
            int y = b.ground(x, z, Settlement.NONE);
            Brush here = b.moved(new BlockPos(x, y, z));
            if (y < CocoaValley.LEVEL + 2 || here.unevenness(1) > 3 || !SpindleHollow.free(here, 3)) continue;
            int luck = luck(x, z, 1);
            if (luck < 50) young(here, flavor);
            else if (luck < 78) stump(here, flavor);
            else any |= CottonTree.grow(here, flavor, luck < 330 ? CottonTree.Size.SMALL : luck < 800 ? CottonTree.Size.MIDDLE : CottonTree.Size.LARGE);
        }
        return any;
    }

    /** Where one was missing they have planted a new cone, and tied it to a stick. */
    private static void young(Brush b, Flavor flavor) {
        if (!b.isOpen(b.at().above())) return;
        b.force(b.at(), SweetBlocks.MINT_SUGAR_GRASS);
        b.open(b.at().above(), Cotton.CONES.get(flavor).get().defaultBlockState());
        b.open(b.at().relative(b.side()).above(), Blocks.PALE_OAK_FENCE.defaultBlockState());
    }

    private static void stump(Brush b, Flavor flavor) {
        b.open(b.at().above(), Cotton.PAPER_STEM.get().defaultBlockState());
        CottonTree.litter(b, b.at(), flavor, 2.6, 0.5);
    }

    /** Whether nothing of the orchard comes nearer to this place than so many blocks. */
    static boolean open(Brush b, int far) {
        Orchard o = new Orchard(b);
        int x = b.at().getX(), z = b.at().getZ();
        for (int dx = -far; dx <= far; dx++) for (int dz = -far; dz <= far; dz++) if (o.lane(x + dx, z + dz) < 2 || o.tree(x + dx, z + dz) != null && o.brook(x + dx, z + dz) >= BANK) return false;
        return true;
    }

    /** How far it is from here to the next lane, seen from the outside of it, and which way: for whatever wants to stand beside one. */
    static CocoaValley.@Nullable Shore lane(Brush b, int most) {
        Orchard o = new Orchard(b);
        BlockPos p = b.at();
        if (o.lane(p.getX(), p.getZ()) < 2.2) return null;
        for (int far = 1; far <= most; far++) for (Direction d : Direction.Plane.HORIZONTAL) if (o.lane(p.getX() + d.getStepX() * far, p.getZ() + d.getStepZ() * far) < 1.6) return new CocoaValley.Shore(d, far);
        return null;
    }

    /** A dark pine among the pale trees, with all kinds of colors caught in it. */
    static boolean pine(Brush b) {
        if (b.at().getY() < CocoaValley.LEVEL + 2 || !open(b, 4) || !SpindleHollow.free(b, 4) || !Firs.dark(b)) return false;
        caught(b, 5, 22);
        return true;
    }

    /** Threads on whatever green there is round here. */
    static void caught(Brush b, int wide, int high) {
        for (BlockPos q : BlockPos.betweenClosed(b.at().offset(-wide, 2, -wide), b.at().offset(wide, high, wide))) {
            BlockState s = b.get(q);
            if (!s.is(net.minecraft.tags.BlockTags.LEAVES)) continue;
            BlockPos p = q.immutable();
            Flavor flavor = b.any(Flavor.values());
            if (b.get(p.below()).isAir() && b.chance(0.07)) CottonTree.strand(b, p.below(), flavor, b.in(1, 3));
        }
    }
}
