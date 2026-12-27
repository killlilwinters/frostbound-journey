package dev.frostbound.tale.world;

import dev.frostbound.tale.MusicBlocks;
import dev.frostbound.tale.OrganPipeBlock;
import dev.frostbound.tale.TuningPinBlock;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/** The landmarks of the Enchanted Music-Box Glade. */
final class MusicGlade {
    private static final Supplier<? extends Block> DRUM = MusicBlocks.MUSIC_BOX_CYLINDER;
    private static final int NONE = Integer.MIN_VALUE;

    private MusicGlade() {}

    private static BlockState mossy(Brush b) {
        return b.any(Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.MOSS_BLOCK, Blocks.COBBLESTONE).defaultBlockState();
    }

    /** The way the ground falls, from here to five blocks away; {@code fall[0]} says how far. */
    private static Direction downhill(Brush b, int[] fall) {
        Direction best = b.side();
        fall[0] = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos lower = b.at().relative(d, 4), upper = b.at().relative(d, -4);
            int drop = b.ground(upper.getX(), upper.getZ(), b.at().getY()) - b.ground(lower.getX(), lower.getZ(), b.at().getY());
            if (drop > fall[0]) {
                fall[0] = drop;
                best = d;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------------- organs
    /** Five to eleven pipes side by side that have grown out of the bank, the longest a little off the middle. Their mouths look out over the glade. */
    static boolean organ(Brush b) {
        int[] fall = new int[1];
        Direction out = downhill(b, fall), side = out.getClockWise();
        if (fall[0] < 3 && b.chance(0.7) || b.near(MusicBlocks.BRASS_ORGAN_PIPE, 8, 2, 6, 2)) return false;
        int n = b.in(5, 11), peak = b.in(n / 3, n - 1 - n / 3), most = b.in(10, 17), built = 0;
        boolean steps = b.chance(0.6);
        for (int i = 0; i < n; i++) {
            int away = Math.abs(i - peak), h = Math.max(4, most - (steps ? away / 2 * 4 + away % 2 : away * 2) - b.random().nextInt(2));
            int row = i % 3 == 1 ? 1 : 0;                                                      // not quite in one line
            if (pipe(b, b.at().relative(side, i - n / 2).relative(out, row), h, out)) built++;
            if (away == 0 && most > 11) {                                                    // the great pipe: four times as thick, a little higher
                BlockPos great = b.at().relative(side, i - n / 2).relative(out, row);
                for (int k = 1; k < 4; k++) pipe(b, great.relative(side, k & 1).relative(out, -(k >> 1)), h, out);
            } else if (away < 2 && b.chance(0.6)) pipe(b, b.at().relative(side, i - n / 2).relative(out, row + 1), Math.max(3, h / 2 - b.random().nextInt(3)), out);
        }
        if (built < 3) return false;
        for (int k = 0; k < n * 3; k++) {                                                    // rubble where they broke through
            BlockPos p = b.at().relative(side, b.in(-n / 2 - 2, n / 2 + 2)).relative(out, b.in(-2, 3));
            int y = b.ground(p.getX(), p.getZ(), NONE);
            if (y == NONE || Math.abs(y - b.at().getY()) > 6) continue;
            b.force(p.atY(y), mossy(b));
            if (b.chance(0.3)) b.open(p.atY(y + 1), mossy(b));
        }
        return true;
    }

    private static boolean pipe(Brush b, BlockPos at, int h, Direction out) {
        int y = b.ground(at.getX(), at.getZ(), NONE);
        if (y == NONE || Math.abs(y - b.at().getY()) > 5) return false;
        BlockPos foot = at.atY(y);
        h += b.at().getY() - y;                                                              // their tops are what makes the line, not their feet
        if (h < 3) return false;
        for (int k = 1; k <= h; k++) if (!b.isOpen(foot.above(k))) return false;
        BlockState pipe = MusicBlocks.BRASS_ORGAN_PIPE.get().defaultBlockState().setValue(OrganPipeBlock.FACING, out);
        for (int k = -1; k <= h; k++) b.force(foot.above(k), pipe.setValue(OrganPipeBlock.MOUTH, k == h - 1 || k == 2 && h > 6 || k == h / 2 && h > 11));
        return true;
    }

    // ------------------------------------------------------------------------- drums
    /** The drum of a music box, eight-sided, with its pins still in it and its axle sticking out. Half of it lies in the snow. It is hollow, and something was kept inside. */
    static boolean drum(Brush b) {
        boolean x = b.random().nextBoolean();
        Direction along = x ? Direction.EAST : Direction.SOUTH, across = along.getClockWise();
        int half = b.in(3, 4);
        double tilt = b.chance(0.45) ? 0.34 * (b.random().nextBoolean() ? 1 : -1) : 0;
        BlockPos c = b.at();
        int buried = b.in(0, 1);
        for (int u = -half - 1; u <= half + 1; u++) {
            BlockPos p = c.relative(along, u);
            int y = b.ground(p.getX(), p.getZ(), NONE);
            if (y == NONE || tilt == 0 && Math.abs(y - c.getY()) > 2) return false;
            for (int v = -2; v <= 2; v++) for (int up = 3; up <= 5; up++) if (!b.isOpen(p.relative(across, v).above(up + (int) Math.round(u * tilt)))) return false;
        }
        for (int u = -half; u <= half; u++) {
            BlockPos m = c.relative(along, u).above(3 - buried + (int) Math.round(u * tilt));       // the middle of this slice
            boolean end = Math.abs(u) == half;
            for (int v = -2; v <= 2; v++) for (int w = -2; w <= 2; w++) {
                BlockPos p = m.relative(across, v).above(w);
                if (Math.abs(v) == 2 && Math.abs(w) == 2) {
                    b.force(p, Brush.stairs(MusicBlocks.MUSIC_BOX_STAIRS, v < 0 ? across : across.getOpposite(), w < 0));
                } else if (end || Math.abs(v) == 2 || Math.abs(w) == 2) {
                    b.force(p, Brush.pillar(DRUM, along.getAxis()));
                } else {
                    b.force(p, Brush.AIR);
                }
            }
            if (!end && Math.floorMod(u, 2) == 0) {
                stud(b, m.above(3).relative(across, b.in(-1, 1)), Direction.UP);
                stud(b, m.relative(across, 3).above(b.in(-1, 1)), across);
                stud(b, m.relative(across, -3).above(b.in(-1, 1)), across.getOpposite());
            } else if (b.chance(0.5)) {
                stud(b, m.above(3).relative(across, b.in(-1, 1)), Direction.UP);
            }
            for (int v = -1; v <= 1; v++) if (tilt != 0) b.footing(m.relative(across, v).below(3), 5, () -> mossy(b));
            else b.footing(m.relative(across, v).below(3), 3, () -> Blocks.DIRT.defaultBlockState());
        }
        for (int s = -1; s <= 1; s += 2) {
            BlockPos hub = c.relative(along, s * (half + 1)).above(3 - buried + (int) Math.round(s * half * tilt));
            Direction d = s > 0 ? along : along.getOpposite();
            b.force(hub, Brush.pillar(DRUM, along.getAxis()));
            stud(b, hub.relative(d), d);
        }
        BlockPos core = c.above(2 - buried);
        b.force(core, Blocks.CHEST.defaultBlockState());
        b.stock(core, "music_box_core");
        for (int k = 0; k < 14; k++) {
            BlockPos p = c.relative(along, b.in(-half - 1, half + 1)).relative(across, b.any(-3, 3, -4, 4));
            int y = b.ground(p.getX(), p.getZ(), NONE);
            if (y != NONE && Math.abs(y - c.getY()) < 4) {
                if (b.chance(0.5)) b.force(p.atY(y), mossy(b));
                else b.snow(p.atY(y));
            }
        }
        return true;
    }

    private static void stud(Brush b, BlockPos p, Direction d) {
        b.open(p, MusicBlocks.TUNING_PIN.get().defaultBlockState().setValue(TuningPinBlock.FACING, d));
    }

    // ------------------------------------------------------------------------- chime trees
    /** An old spruce with a trunk of two by two blocks. Under its lowest boughs hang carved boxes on chains, each with a crystal below it. */
    static boolean pine(Brush b) {
        BlockPos foot = b.at();
        int h = b.in(19, 27);
        for (int y = 1; y <= h; y += 2) for (int k = 0; k < 4; k++) if (!b.isOpen(foot.offset(k & 1, y, k >> 1))) return false;
        if (b.near(() -> Blocks.SPRUCE_LOG, 5, 3, 4, 1)) return false;
        BlockState leaves = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        int from = b.in(8, 11);
        Firs.tiers(b, foot, h + 1, 5, from, leaves);
        for (int k = 0; k < 4; k++) {
            BlockPos leg = foot.offset(k & 1, 0, k >> 1);
            b.footing(leg, 5, () -> Brush.pillar(() -> Blocks.SPRUCE_LOG, Direction.Axis.Y));
            for (int y = 0; y <= h - 3; y++) b.force(leg.above(y), Brush.pillar(() -> Blocks.SPRUCE_LOG, Direction.Axis.Y));
        }
        for (Direction d : Direction.Plane.HORIZONTAL) if (b.chance(0.6)) {                    // roots
            BlockPos p = foot.offset(d == Direction.EAST ? 2 : d == Direction.WEST ? -1 : b.in(0, 1), 1, d == Direction.SOUTH ? 2 : d == Direction.NORTH ? -1 : b.in(0, 1));
            b.footing(p, 4, () -> Brush.pillar(() -> Blocks.SPRUCE_LOG, Direction.Axis.Y));
        }
        Firs.settle(b, foot, 7, h + 1);
        int hung = 0, want = b.in(5, 9);
        for (int tries = 0; tries < 50 && hung < want; tries++) {
            BlockPos p = foot.offset(b.in(-4, 5), from - 1, b.in(-4, 5));
            if (!b.get(p.above()).is(Blocks.SPRUCE_LEAVES) || !b.get(p).isAir()) continue;
            if (chime(b, p, b.in(0, 2))) hung++;
        }
        return true;
    }

    /** A chain, a carved box and a crystal, if there is room for all of it. */
    static boolean chime(Brush b, BlockPos top, int links) {
        for (int k = 0; k <= links + 3; k++) if (!b.get(top.below(k)).isAir()) return false;
        for (Direction d : Direction.Plane.HORIZONTAL) if (b.get(top.below(links).relative(d)).is(Blocks.NOTE_BLOCK)) return false;
        for (int k = 0; k < links; k++) b.open(top.below(k), Brush.CHAIN);
        b.open(top.below(links), Blocks.NOTE_BLOCK.defaultBlockState());
        b.open(top.below(links + 1), MusicBlocks.NOTE_CHIMES.get(b.random().nextInt(MusicBlocks.NOTE_CHIMES.size())));
        return true;
    }

    // ------------------------------------------------------------------------- the amphitheatre
    /** Old stones laid in a spiral round the one that plays. A few short pipes and two crystal posts stand about it, so that it is never without an instrument. */
    static boolean spiral(Brush b) {
        BlockPos c = b.at();
        if (b.unevenness(6) > 2) return false;
        BlockState slab = Blocks.MOSSY_COBBLESTONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        double turn = b.turn();
        for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) {                         // one level for all of it
            if (x * x + z * z > 52) continue;
            BlockPos g = c.offset(x, 0, z);
            for (int y = 3; y >= 1; y--) if (b.get(g.above(y)).is(Blocks.SHORT_GRASS) || !b.isOpen(g.above(y)) || !b.get(g.above(y)).isAir()) b.force(g.above(y), Brush.AIR);
            b.footing(g, 4, () -> Blocks.DIRT.defaultBlockState());
            if (b.isOpen(g)) b.force(g, Blocks.GRASS_BLOCK.defaultBlockState());
        }
        BlockPos last = null;
        for (double t = 0.35; t < 2.72; t += 0.012) {
            double a = turn + t * 2 * Math.PI, r = 0.9 + t * 2.15;
            BlockPos p = c.offset((int) Math.round(Math.cos(a) * r), 1, (int) Math.round(Math.sin(a) * r));
            if (p.equals(last)) continue;
            last = p;
            if (Math.floorMod((int) (t * 9), 11) == 10) continue;                             // stones that are missing
            b.force(p.below(), mossy(b));
            if (b.get(p).isAir()) b.open(p, slab);
        }
        b.force(c, Blocks.MOSSY_COBBLESTONE.defaultBlockState());
        b.force(c.above(), Brush.AIR);
        b.force(c, MusicBlocks.RESONANT_TUNING_STONE);
        double at = b.turn();
        for (int k = 0; k < 5; k++) {
            double a = at + k * 2 * Math.PI / 5;
            BlockPos p = c.offset((int) Math.round(Math.cos(a) * 8), 0, (int) Math.round(Math.sin(a) * 8));
            Direction in = Direction.getNearest((int) Math.round(-Math.cos(a) * 10), 0, (int) Math.round(-Math.sin(a) * 10), Direction.NORTH);
            if (k % 2 == 0) {
                int h = b.in(4, 8);
                pipe(b, p, h, in);
                pipe(b, p.relative(in.getClockWise()), Math.max(3, h - 2), in);
            } else {
                int y = b.ground(p.getX(), p.getZ(), NONE);
                if (y == NONE || Math.abs(y - c.getY()) > 3) continue;
                BlockPos post = p.atY(y);
                for (int q = 1; q <= 4; q++) b.open(post.above(q), q == 4 ? Brush.pillar(() -> Blocks.SPRUCE_LOG, in.getAxis()) : Brush.pillar(() -> Blocks.SPRUCE_LOG, Direction.Axis.Y));
                b.open(post.above(4).relative(in), Brush.pillar(() -> Blocks.SPRUCE_LOG, in.getAxis()));
                chime(b, post.above(3).relative(in), 0);
            }
        }
        return true;
    }
}
