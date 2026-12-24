package dev.frostbound.tale.world;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The ground between the church and its wall: trodden lanes from door to door, lamps along them, and the graves of four hundred years, row after row, all of them looking at the gate.
 * Families that could pay for it lie behind railings of their own.
 */
final class Close {
    private static final int NONE = Settlement.NONE;
    /** From the terrace round the church on both sides, with a turning to every door. Each is a row of points (u, v). */
    private static final double[][] LANES = {
        {-31, 58, -38, 48, -40, 24, -41, 8, -44, -6, -44, -28, -36, -36, -26, -50, -21, -60, 0, -64}, {31, 58, 36, 50, 37, 30, 40, 10, 44, -4, 44, -28, 36, -38, 28, -50, 22, -60, 0, -64},
        {-11, 83, -22, 83}, {11, 84, 24, 86, 37, 84, 42, 80}, {37, 34, 49, 34}, {33, 56, 44, 58}, {38, -36, 42, -47}, {-39, 38, -48, 38}, {-44, -12, -50, -12}, {-44, -28, -50, -31}, {-20, -61, -24, -66}};
    private static final int WIDE = 15, LONG = 12;

    private record Lamp(int u, int v, double du, double dv) {}

    private static final List<Lamp> LAMPS = lamps();

    private Close() {}

    /** How far this place is from the middle of the nearest lane. */
    static double lane(double u, double v) {
        double best = 99;
        if (Math.abs(u) > 60 || Math.abs(v) > 92) return best;
        for (double[] l : LANES) for (int k = 0; k + 3 < l.length; k += 2) best = Math.min(best, Abbey.segment(u, v, l[k], l[k + 1], l[k + 2], l[k + 3]));
        return best;
    }

    /** One every eighteen steps, now on this side of the lane and now on that. */
    private static List<Lamp> lamps() {
        List<Lamp> all = new ArrayList<>();
        for (double[] l : LANES) {
            double next = 8, side = 1;
            for (int k = 0; k + 3 < l.length; k += 2) {
                double du = l[k + 2] - l[k], dv = l[k + 3] - l[k + 1], long1 = Math.hypot(du, dv);
                for (; next < long1; next += 18, side = -side) {
                    double nu = -dv / long1 * side, nv = du / long1 * side;
                    all.add(new Lamp((int) Math.round(l[k] + du * next / long1 + nu * 2.7), (int) Math.round(l[k + 1] + dv * next / long1 + nv * 2.7), -nu, -nv));
                }
                next -= long1;
            }
        }
        return List.copyOf(all);
    }

    /** Ground nobody has built on, walks on or needs. */
    private static boolean free(Settlement.Site s, double u, double v, double margin) {
        return Parish.wall(u, v) < -2 - margin && Dom.outside((int) u, Dom.LENGTH / 2 - (int) v) > 5 && (Math.abs(u) > 17 || v < 50) && lane(u, v) > 1.8 + margin / 2 && Parish.road(s, u, v) > 3 + margin && !Abbey.occupied(s, u, v, margin);
    }

    /** Whether the square of ground (c, d) belongs to one family. */
    private static boolean plot(Settlement.Site s, int c, int d) {
        if (DeadZone.hash(s.seed(), c, 96, d) > 0.85) return false;
        for (int k = 0; k <= WIDE; k += 3) if (!free(s, c * WIDE + k, d * LONG, 0) || !free(s, c * WIDE + k, d * LONG + LONG, 0)) return false;
        for (int k = 3; k < LONG; k += 3) if (!free(s, c * WIDE, d * LONG + k, 0) || !free(s, c * WIDE + WIDE, d * LONG + k, 0)) return false;
        return true;
    }

    /** What is wrong with the lie of the close, for the tests: doors no lane leads to, lanes through houses, lamps in the way, too few graves. */
    static List<String> faults(Settlement.Site s, int[][] doors) {
        List<String> all = new ArrayList<>();
        for (int[] d : doors) if (lane(d[0], d[1]) > 13) all.add("No lane leads to the door at " + d[0] + ", " + d[1]);
        for (double[] l : LANES) for (int k = 0; k + 3 < l.length; k += 2) for (double t = 0; t <= 1; t += 0.05) {
            double u = l[k] + (l[k + 2] - l[k]) * t, v = l[k + 1] + (l[k + 3] - l[k + 1]) * t;
            if (Abbey.occupied(s, u, v, -3) && Abbey.road(s, u, v) > 2) all.add("A lane runs through a house at " + u + ", " + v);
            if (Parish.wall(u, v) > -4 || Dom.outside((int) u, Dom.LENGTH / 2 - (int) v) < 1) all.add("A lane runs into a wall at " + u + ", " + v);
        }
        for (Lamp l : LAMPS) if (lane(l.u, l.v) < 1.5) all.add("A lamp stands on the lane at " + l.u + ", " + l.v);
        int graves = 0;
        for (int i = -22; i <= 22; i++) for (int j = -20; j <= 25; j++) if (free(s, i * 3 + 1, j * 4 + 1, 0.8) && free(s, i * 3 + 2, j * 4 + 4, 0.6)) graves++;
        if (graves < 250) all.add("Only " + graves + " places for graves");
        return all;
    }

    // ------------------------------------------------------------------------- one chunk
    static void build(Brush b, Settlement.Site s, int x0, int z0) {
        if (Parish.wall(s.u(x0 + 8, z0 + 8), s.v(x0 + 8, z0 + 8)) > 12) return;
        for (Lamp l : LAMPS) {
            BlockPos q = here(b, s, l.u, l.v, x0, z0);
            if (q == null || Abbey.occupied(s, l.u, l.v, 0)) continue;
            Brush at = new Brush(b.level(), s.random(8000 + l.u * 131 + l.v * 7), q, b.joints());
            Direction toLane = Math.abs(l.du) > Math.abs(l.dv) ? l.du > 0 ? s.side() : s.side().getOpposite() : l.dv > 0 ? s.front() : s.front().getOpposite();
            Parish.lamp(new Plan(at, q, toLane), 0, 0);
        }
        for (int i = -22; i <= 22; i++) for (int j = -20; j <= 25; j++) {
            int u = i * 3 + 1, v = j * 4 + 1;
            BlockPos q = here(b, s, u, v, x0, z0);
            if (q == null || !free(s, u, v, 0.8) || !free(s, u + 1, v + 3, 0.6)) continue;
            RandomSource random = s.random(7000 + i * 97 + j * 3301);
            boolean kin = plot(s, Math.floorDiv(u, WIDE), Math.floorDiv(v, LONG));
            if (!kin && DeadZone.field(s.seed(), u / 15.0, v / 15.0, 95) < 0.06 || random.nextInt(kin ? 24 : 13) == 0 || !b.isOpen(q.above()) || !b.get(q).canOcclude()) continue;
            Brush at = new Brush(b.level(), random, q, b.joints());
            Parish.grave(new Plan(at, q, s.front()), 0, 0);
        }
        for (int c = -5; c <= 4; c++) for (int d = -7; d <= 8; d++) if (near(s, c, d, x0, z0) && plot(s, c, d)) railings(b, s, c * WIDE, d * LONG, x0, z0);
    }

    private static boolean near(Settlement.Site s, int c, int d, int x0, int z0) {
        BlockPos m = s.at(c * WIDE + WIDE / 2, d * LONG + LONG / 2, 0);
        return Math.abs(m.getX() - x0 - 8) < 18 && Math.abs(m.getZ() - z0 - 8) < 18;
    }

    /** The ground at (u, v) if that is in this chunk. */
    private static BlockPos here(Brush b, Settlement.Site s, int u, int v, int x0, int z0) {
        BlockPos q = s.at(u, v, 0);
        if ((q.getX() & ~15) != x0 || (q.getZ() & ~15) != z0) return null;
        int y = b.ground(q.getX(), q.getZ(), NONE);
        return y == NONE ? null : q.atY(y);
    }

    /** Iron round one square of graves, with stone posts and a gap toward the gate where its little door hung. */
    private static void railings(Brush b, Settlement.Site s, int u0, int v0, int x0, int z0) {
        for (int side = 0; side < 4; side++) for (int along = 0; along < (side % 2 == 0 ? WIDE : LONG); along++) {
            int u = side == 0 ? along : side == 1 ? WIDE : side == 2 ? WIDE - along : 0, v = side == 0 ? 0 : side == 1 ? along : side == 2 ? LONG : LONG - along;
            BlockPos q = here(b, s, u0 + u, v0 + v, x0, z0);
            if (q == null || !b.isOpen(q.above()) || !b.get(q).canOcclude()) continue;
            boolean door = side == 2 && along >= 7 && along <= 8;
            if (door) continue;
            if (along == 0 || side == 2 && (along == 6 || along == 9)) {
                b.force(q.above(), Ruins.stone(b, 1, 0.75));
                b.force(q.above(2), (along == 0 && b.chance(0.3) ? Plan.slab(Blocks.MOSSY_STONE_BRICK_SLAB, false) : Blocks.MOSSY_STONE_BRICK_WALL.defaultBlockState()));
                continue;
            }
            if (b.chance(0.09)) continue;
            BlockState foot = Ruins.stone(b, 0, 0.7);
            if (b.get(q).is(dev.frostbound.keeper.KeeperBlocks.CURSED_PERMAFROST.get()) || DeadZone.soil(b.get(q))) b.force(q, foot);
            b.force(q.above(), Blocks.IRON_BARS.defaultBlockState());
        }
    }
}
