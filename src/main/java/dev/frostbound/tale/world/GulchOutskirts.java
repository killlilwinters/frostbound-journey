package dev.frostbound.tale.world;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Random;

/**
 * What lies outside the gates of Almond Gulch: the ranch, the lookout, and the range where they shoot across the river at the cliffs. The canyon bends as it likes, so all of it goes wherever the
 * ground allows it, and a lane goes there from the gate. Found once for every town, from the bare land, on a grid of two blocks.
 */
record GulchOutskirts(Place ranch, int size, Place lookout, Place range, Place rail, List<int[]> lanes, List<int[]> targets) {
    /** @param look which way it faces, in quarter turns clockwise from the front of the town, @param floor how much higher than the street it lies */
    record Place(int u, int v, int look, int floor) {
        int[] ahead(int far, int side) {
            return new int[] {u + DU[look] * far + DU[(look + 1) & 3] * side, v + DV[look] * far + DV[(look + 1) & 3] * side};
        }
    }

    private static final int U = 112, V = 64, HIGH = 26, CLIFF = 99, RIVER = -99;
    private static final int[] DU = {0, 1, 0, -1}, DV = {1, 0, -1, 0};

    // ------------------------------------------------------------------------- the land, as somebody sees it who walks about on it
    private static final class Map {
        final int[][] high = new int[U + 1][V + 1];
        final double[][] walk = new double[U + 1][V + 1];
        final int[][] from = new int[U + 1][V + 1];
        final List<int[]> taken = new ArrayList<>(), walls = new ArrayList<>();                            // u0, v0, u1, v1: what stands somewhere, and what of it nobody can walk through

        void take(int u, int v, int half, boolean solid) {
            int[] r = {u - half, v - half, u + half, v + half};
            taken.add(r);
            if (solid) walls.add(r);
        }

        int at(int u, int v) {
            int i = (u + U) >> 1, j = (v + V) >> 1;
            return i < 0 || j < 0 || i > U || j > V ? CLIFF : high[i][j];
        }

        double walk(int u, int v) {
            int i = (u + U) >> 1, j = (v + V) >> 1;
            return i < 0 || j < 0 || i > U || j > V ? 1e9 : walk[i][j];
        }

        boolean taken(int u, int v, int margin) {
            return in(taken, u, v, margin);
        }

        static boolean in(List<int[]> places, int u, int v, int margin) {
            for (int[] r : places) if (u >= r[0] - margin && u <= r[2] + margin && v >= r[1] - margin && v <= r[3] + margin) return true;
            return false;
        }

        /** What is against a square of this size here, or a very large number. {@code out[0]} becomes its floor. */
        double level(int u, int v, int half, double most, int[] out) {
            int n = 0, k = 0;
            int[] dry = new int[(half + 1) * (half + 1)];
            for (int x = -half; x <= half; x += 2) for (int z = -half; z <= half; z += 2) {
                int h = at(u + x, v + z);
                n++;
                if (Math.abs(h) < 20) dry[k++] = h;
            }
            if (k < n * (1 - most)) return 1e9;
            Arrays.sort(dry, 0, k);
            int floor = dry[k / 2], bad = n - k;
            double rough = 0;
            for (int i = 0; i < k; i++) {
                int d = Math.abs(dry[i] - floor);
                rough += d;
                if (d > 3) bad++;
            }
            if (bad > n * most || Math.abs(floor) > 7) return 1e9;
            out[0] = floor;
            return 60.0 * bad / n + 6 * rough / k;
        }

        /** Whether an archer whose eyes are at {@code eye} sees a point this high over (u1, v1) and shoots at nobody's house. */
        boolean sees(int u0, int v0, double eye, int u1, int v1, double y1) {
            int steps = (int) (Math.hypot(u1 - u0, v1 - v0) / 2);
            for (int k = 1; k < steps; k++) {
                double t = k / (double) steps, y = eye + (y1 - eye) * t;
                int u = (int) Math.round(u0 + (u1 - u0) * t), v = (int) Math.round(v0 + (v1 - v0) * t);
                if (at(u, v) + 1.4 > y || k > 2 && taken(u, v, 3)) return false;
            }
            return true;
        }
    }

    private static Map map(Settlement.Land land, Settlement.Site s) {
        Map m = new Map();
        int y0 = s.heart().getY(), low = AlmondGulch.LEVEL;
        Settlement.Ground ground = land.ground(s.at(-U, -V, low - 1), s.at(U, V, y0 + HIGH));
        for (int i = 0; i <= U; i++) for (int j = 0; j <= V; j++) {
            int y = y0 + HIGH, u = 2 * i - U, v = 2 * j - V;
            while (y >= low && !ground.solid(s.at(u, v, y))) y--;
            m.high[i][j] = y == y0 + HIGH ? CLIFF : y <= low ? RIVER : y - y0;
        }
        return m;
    }

    /** From the street outward, over dry ground, uphill only where it is not steep. */
    private static void roam(Map m) {
        for (double[] row : m.walk) Arrays.fill(row, 1e9);
        PriorityQueue<double[]> next = new PriorityQueue<>((a, b) -> Double.compare(a[0], b[0]));
        m.walk[U / 2][V / 2] = 0;
        next.add(new double[] {0, U / 2, V / 2});
        while (!next.isEmpty()) {
            double[] c = next.poll();
            int i = (int) c[1], j = (int) c[2];
            if (c[0] > m.walk[i][j]) continue;
            for (int di = -1; di <= 1; di++) for (int dj = -1; dj <= 1; dj++) {
                int x = i + di, z = j + dj;
                if (x < 1 || z < 1 || x >= U || z >= V || di == 0 && dj == 0) continue;
                int u = 2 * x - U, v = 2 * z - V, h = m.high[x][z], step = Math.abs(h - m.high[i][j]);
                if (Math.abs(h) > 12 || step > 3 || Map.in(m.walls, u, v, 0)) continue;
                boolean edge = m.high[x - 1][z] == RIVER || m.high[x + 1][z] == RIVER || m.high[x][z - 1] == RIVER || m.high[x][z + 1] == RIVER;
                double far = c[0] + Math.hypot(di, dj) * (1 + 0.5 * step + (edge ? 1.5 : 0));
                if (far >= m.walk[x][z]) continue;
                m.walk[x][z] = far;
                m.from[x][z] = i * 1000 + j;
                next.add(new double[] {far, x, z});
            }
        }
    }

    static GulchOutskirts find(Settlement.Land land, Settlement.Site s) {
        Map m = map(land, s);
        int west = AlmondGulch.end(s, -1) - 9, east = AlmondGulch.end(s, 1) + 9;
        for (Town.Lot l : AlmondGulch.town(s)) m.take(l.u(), l.v(), l.half(), l.half() > 5 && l.v() != 9);
        roam(m);
        List<int[]> lanes = new ArrayList<>(), targets = new ArrayList<>();
        Place ranch = place(m, 10, 0.14, 70, 0);
        int half = 10;
        if (ranch == null) ranch = place(m, half = 8, 0.25, 70, 0);                                     // where the canyon is narrow
        if (ranch != null) {
            // its back to the cliff, or at least uphill
            int look = 0;
            double most = -1e9;
            for (int d = 0; d < 4; d++) {
                double fall = d == 0 ? 0.5 : 0;
                for (int side = -8; side <= 8; side += 4) for (int far = half + 2; far <= half + 8; far += 3)
                    fall += Math.clamp(m.at(ranch.u - DU[d] * far + DU[(d + 1) & 3] * side, ranch.v - DV[d] * far + DV[(d + 1) & 3] * side), -4, 16)
                        - Math.clamp(m.at(ranch.u + DU[d] * far + DU[(d + 1) & 3] * side, ranch.v + DV[d] * far + DV[(d + 1) & 3] * side), -4, 16);
                if (fall > most) {
                    most = fall;
                    look = d;
                }
            }
            ranch = new Place(ranch.u, ranch.v, look, ranch.floor);
            lane(m, ranch, half + 1, west, east, lanes);
            m.take(ranch.u, ranch.v, half + 1, true);
            roam(m);                                                                                   // from now on round it, not through it
        }
        Place range = range(m);
        Place rail = null;
        if (range != null) {
            lane(m, range, 4, west, east, lanes);
            rail = rail(m, range);
            aim(m, range, rail, targets, new Random(s.seed() ^ 9105));
            m.take(range.u, range.v, 7, true);
        }
        Place lookout = place(m, 4, 0.2, 45, 3);
        if (lookout != null) lane(m, lookout, 4, west, east, lanes);
        return new GulchOutskirts(ranch, half, lookout, range, rail, lanes, targets);
    }

    private static Place place(Map m, int half, double most, double far, double high) {
        Place best = null;
        double least = 1e9;
        int[] floor = new int[1];
        for (int u = -U + half + 2; u <= U - half - 2; u += 2) for (int v = -V + half + 2; v <= V - half - 2; v += 2) {
            double walk = m.walk(u, v);
            if (walk > far || m.taken(u, v, half + 1)) continue;
            double against = m.level(u, v, half, most, floor);
            if (against > 1e8) continue;
            against += walk * 2 - high * floor[0];
            if (against >= least) continue;
            least = against;
            best = new Place(u, v, 0, floor[0]);
        }
        return best;
    }

    // ------------------------------------------------------------------------- the range
    /** Where most of the cliffs opposite can be seen between fifteen and fifty blocks away, and nobody lives in between. */
    private static Place range(Map m) {
        Place best = null;
        double most = 3;
        int[] floor = new int[1];
        for (int u = -U + 8; u <= U - 8; u += 2) for (int v = -V + 8; v <= V - 8; v += 2) {
            double walk = m.walk(u, v);
            if (walk > 60 || m.taken(u, v, 6)) continue;
            double against = m.level(u, v, 4, 0.2, floor);
            if (against > 1e8) continue;
            for (int look = 0; look < 4; look++) {
                Place p = new Place(u, v, look, floor[0]);
                double seen = 0;
                for (int far = 14; far <= 46; far += 4) for (int side = -far / 2; side <= far / 2; side += 4) {
                    int[] q = p.ahead(far, side);
                    int h = m.at(q[0], q[1]);
                    if (h == CLIFF || !m.sees(u, v, floor[0] + 1.6, q[0], q[1], Math.max(h, -4) + 1.5)) continue;
                    seen += (h == RIVER ? 0.6 : h > floor[0] + 5 ? 2 : 1) * far / 28;
                }
                double worth = Math.min(seen, 70) - against * 0.4 - walk * 0.5;
                if (worth <= most) continue;
                most = worth;
                best = p;
            }
        }
        return best;
    }

    /** Where a frame can stand across the line of fire, half way, for the targets that ride. */
    private static Place rail(Map m, Place range) {
        Place best = null;
        double most = 5;
        for (int far = 18; far <= 28; far += 2) for (int side = -6; side <= 6; side += 2) {
            int free = 0;
            for (int w = -6; w <= 6; w += 2) {
                int[] q = range.ahead(far, side + w);
                int h = m.at(q[0], q[1]);
                if (h < range.floor + 2 && !m.taken(q[0], q[1], 2) && m.sees(range.u, range.v, range.floor + 1.6, q[0], q[1], range.floor + 4)) free++;
            }
            double worth = free - Math.abs(side) * 0.1 - Math.abs(far - 22) * 0.05;
            if (free < 7 || worth <= most) continue;
            most = worth;
            int[] q = range.ahead(far, side);
            best = new Place(q[0], q[1], range.look, range.floor);
        }
        return best;
    }

    /** Eighteen places for targets, near and far, high and low, none in front of another. */
    private static void aim(Map m, Place range, Place rail, List<int[]> targets, Random random) {
        int[][] rings = {{12, 20, 6}, {20, 32, 7}, {32, 48, 5}};
        for (int[] ring : rings) {
            int found = 0;
            for (int t = 0; t < 1200 && found < ring[2]; t++) {
                int far = ring[0] + random.nextInt(ring[1] - ring[0]), side = (int) ((random.nextDouble() - 0.5) * 1.3 * far);
                int[] q = range.ahead(far, side);
                q[0] &= ~1;
                q[1] &= ~1;
                int h = m.at(q[0], q[1]);
                if (found < ring[2] / 2 && t < 700 && h < range.floor + 5) continue;                                   // half of them up on the ledges, if there are any
                if (h == CLIFF || h == RIVER && random.nextInt(2) > 0 || m.taken(q[0], q[1], 3) || rail != null && Math.hypot(q[0] - rail.u, q[1] - rail.v) < 9) continue;
                double top = Math.max(h, -4) + 1.5;
                if (!m.sees(range.u, range.v, range.floor + 1.6, q[0], q[1], top)) continue;
                boolean free = true;
                for (int[] o : targets) free &= Math.hypot(o[0] - q[0], o[1] - q[1]) > 4
                    && (Math.abs(Math.atan2(o[1] - range.v, o[0] - range.u) - Math.atan2(q[1] - range.v, q[0] - range.u)) > 0.06 || Math.abs(m.at(o[0], o[1]) - h) > 4);
                if (!free) continue;
                targets.add(q);
                found++;
            }
        }
    }

    /** Posts on both sides of the line of fire that say how far it is, every ten paces: u, v, how far. */
    List<int[]> marks() {
        List<int[]> marks = new ArrayList<>();
        for (int far = 10; far <= 40; far += 10) for (int side = -1; side <= 1; side += 2) {
            int[] q = range.ahead(far, side * (4 + far * 2 / 5));
            if (targets.stream().allMatch(o -> Math.hypot(o[0] - q[0], o[1] - q[1]) > 3) && (rail == null || Math.hypot(q[0] - rail.u, q[1] - rail.v) > 7)
                && lanes.stream().allMatch(o -> Math.hypot(o[0] - q[0], o[1] - q[1]) > 2) && (ranch == null || Math.max(Math.abs(q[0] - ranch.u), Math.abs(q[1] - ranch.v)) > size + 3))
                marks.add(new int[] {q[0], q[1], far});
        }
        return marks;
    }

    // ------------------------------------------------------------------------- the lanes
    /** The way there, from the end of the street to the edge of the place. */
    private static void lane(Map m, Place to, int half, int west, int east, List<int[]> lanes) {
        List<int[]> way = new ArrayList<>();
        for (int i = (to.u + U) / 2, j = (to.v + V) / 2; !(i == U / 2 && j == V / 2) && way.size() < 200; ) {
            int u = 2 * i - U, v = 2 * j - V;
            if (u > west + 4 && u < east - 4 && Math.abs(v) <= 3) break;
            if (Math.max(Math.abs(u - to.u), Math.abs(v - to.v)) >= half) way.add(new int[] {u, v});
            int back = m.from[i][j];
            i = back / 1000;
            j = back % 1000;
        }
        for (int[] q : way) if (lanes.stream().noneMatch(o -> Math.abs(o[0] - q[0]) + Math.abs(o[1] - q[1]) < 2)) lanes.add(q);
    }

    // ------------------------------------------------------------------------- as numbers, for the notes on a site
    int[] written(int[] before) {
        List<Integer> all = new ArrayList<>();
        for (int i : before) all.add(i);
        all.add(size);
        for (Place p : new Place[] {ranch, lookout, range, rail}) all.addAll(p == null ? List.of(0, 0, 0, 0) : List.of(p.u, p.v, p.look, p.floor));
        for (List<int[]> l : List.of(lanes, targets)) {
            all.add(l.size());
            for (int[] q : l) {
                all.add(q[0]);
                all.add(q[1]);
            }
        }
        return all.stream().mapToInt(Integer::intValue).toArray();
    }

    static GulchOutskirts read(int[] notes, int from) {
        Place[] places = new Place[4];
        int size = notes[from++];
        for (int k = 0; k < 4; k++) if (notes[from + 4 * k] != 0 || notes[from + 4 * k + 1] != 0) places[k] = new Place(notes[from + 4 * k], notes[from + 4 * k + 1], notes[from + 4 * k + 2], notes[from + 4 * k + 3]);
        int at = from + 16;
        List<List<int[]>> lists = new ArrayList<>();
        for (int k = 0; k < 2; k++) {
            List<int[]> l = new ArrayList<>();
            int n = notes[at++];
            for (int i = 0; i < n; i++, at += 2) l.add(new int[] {notes[at], notes[at + 1]});
            lists.add(l);
        }
        return new GulchOutskirts(places[0], size, places[1], places[2], places[3], lists.get(0), lists.get(1));
    }
}
