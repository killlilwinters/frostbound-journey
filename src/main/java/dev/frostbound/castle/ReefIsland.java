package dev.frostbound.castle;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * One island of the Spun-Sugar Cloud Reefs: a bowl of cotton candy in three colours, flat on top, with whatever the lookouts and the shearers of the clouds have put there.
 *
 * <p>Y 0 is the top layer of the cloud, so people stand at Y 1. Ways come first, then everything else finds its own free place, biggest first.
 */
public final class ReefIsland extends Canvas {
    public enum Kind { TOWER, GROVE, GARDEN, SHEARERS, STILL, SIDING, CHAIR, PUFF }

    /** What ties two islands of the reefs together. */
    public enum Tie { PIPE, RAIL, ROPE }

    /** Where it ties up: the side it leaves by (north, east, south, west), how far from the middle of that side, and what it is. */
    public record Quay(int side, int off, Tie tie) {}

    static final String CLOUD = "frostbound:cloud_block", PINK = "frostbound:cotton_candy_cloud_pink", CYAN = "frostbound:cotton_candy_cloud_cyan", BELL = "frostbound:hanging_star_bell",
            GOLD = "frostbound:golden_ribbon_block", BEAM = "frostbound:trestle_spruce_beam", JOINT = "frostbound:copper_pipe_joint";
    private static final String ICING = "frostbound:white_icing_block", RED = "frostbound:red_candy_block", WHITE = "frostbound:white_candy_block", TURF = "frostbound:mint_sugar_grass",
            GINGER = "frostbound:gingerbread_bricks", CHAIN = "iron_chain axis=y", PANE = "frostbound:candlelit_glass", NECTAR = "frostbound:glass_fluid_pipe contents=rainbow_nectar";
    /** Two flavours to a lollipop. Blue and red never grow on the same island, so an island is either a warm one, with canes, or a cool one without anything red. */
    private static final String[][] WARM = {{"pink", ""}, {"yellow", ""}, {"red", ""}, {"pink", "yellow"}, {"purple", "pink"}, {"yellow", "orange"}, {"green", ""}},
            COOL = {{"pink", ""}, {"yellow", ""}, {"blue", ""}, {"purple", "pink"}, {"yellow", "orange"}, {"green", ""}};

    private final int radius;
    private final long salt;
    private final boolean cool;
    private final boolean[] taken = new boolean[size()], way = new boolean[size()];
    /** Height of the cloud over its own level, or -1 beyond the rim. */
    private final int[] lift = new int[size()];
    private final Brush stones = (x, y, z) -> pick("cobblestone", "cobblestone", "stone_bricks", "andesite", "mossy_cobblestone");

    public ReefIsland(Kind kind, int radius, long seed, List<Quay> quays) {
        super(seed, radius + 5, Math.min(30, radius + 9), 30);
        this.radius = radius;
        salt = seed & 0xFFFFF;
        cool = chance(0.4);
        cloud(kind);
        ways(quays);
        var works = new ArrayList<Runnable>();
        switch (kind) {
            case TOWER -> {
                works.add(tower());
                works.add(lollipops(between(1, 3)));
                works.add(arches(1));
            }
            case GROVE -> {
                works.add(lollipops(between(4, 7)));
                works.add(arches(2));
            }
            case GARDEN -> {
                works.add(beds());
                works.add(lollipops(2));
                works.add(arches(1));
            }
            case SHEARERS -> {
                works.add(shearers());
                works.add(lollipops(1));
            }
            case STILL -> {
                works.add(still());
                works.add(lollipops(2));
            }
            case SIDING -> {
                works.add(goods());
                works.add(lollipops(2));
                works.add(arches(1));
            }
            case CHAIR -> works.add(chair());
            case PUFF -> {
                if (chance(0.45)) works.add(lollipops(radius > 7 ? 2 : 1));
                else if (chance(0.5)) works.add(arches(1));
            }
        }
        works.add(gumdrops(kind == Kind.PUFF ? between(1, 4) : kind == Kind.GARDEN ? 4 : between(6, 10)));
        for (var work : works) {
            work.run();
            frame(0, 0, 0, 0);
        }
        growth(kind);
        bells(kind == Kind.PUFF ? between(0, 2) : between(2, 4));
        finish();
    }

    private int size() { return (2 * reach + 1) * (2 * reach + 1); }

    /** How far the walkable cloud reaches along a line that passes the middle at this distance. */
    public static int shore(int radius, int off) { return (int) Math.sqrt(0.88 * radius * 0.88 * radius - off * off); }

    // ---- the cloud itself ----

    /** White above, pink below it, and cyan where the light comes through from underneath. The patches are two or three blocks wide, like tufts that have been pulled apart. */
    private String tuft(int x, int y, int z, double deep) {
        double a = noise(x + y * 2.3, z - y * 1.9, 3.1, salt + 20), b = noise(x - y * 1.7, z + y * 2.9, 3.7, salt + 21);
        double pink = y == 0 ? 0.24 : 0.36 + 0.42 * deep, cyan = y == 0 ? 0.17 : 0.10 + 0.26 * deep;
        if (a < pink * 0.92) return PINK;
        return b < cyan + 0.12 ? CYAN : CLOUD;
    }

    private void cloud(Kind kind) {
        Arrays.fill(lift, -1);
        double depth = Math.min(down - 6, radius * (0.72 + 0.22 * rng.nextDouble())), lean = rng.nextDouble() * 7, wide = 0.9 + 0.1 * rng.nextDouble(), turned = rng.nextDouble() * 7;
        // the high side: one or two steps up, never where most of the ways are
        double up = rng.nextDouble() * 7;
        for (int x = -reach; x <= reach; x++) for (int z = -reach; z <= reach; z++) {
            double a = Math.atan2(z, x), u = x * Math.cos(turned) + z * Math.sin(turned), v = z * Math.cos(turned) - x * Math.sin(turned);
            double d = Math.hypot(u, v / wide) / (radius * (0.955 + 0.045 * Math.sin(5 * a + salt) + 0.05 * (noise(x, z, 4, salt) - 0.5)));
            if (d >= 1) continue;
            double keel = Math.hypot(x - Math.cos(lean) * radius * 0.16, z - Math.sin(lean) * radius * 0.16) / radius;
            // a bowl made of steps: it draws in at once below the rim, and single tufts hang a little lower than the rest
            double ring = Math.pow(1 - Math.pow(Math.min(1, 0.35 * keel + 0.65 * d), 1.7), 0.9);
            int bottom = Math.max(1, (int) Math.round(1.6 + depth * ring + 2.2 * (noise(x, z, 2.6, salt + 3) - 0.5) + 1.1 * (hash(x, z, salt) - 0.5)));
            lift[column(x, z)] = 0;
            for (int y = 0; y > -bottom; y--) set(x, y, z, tuft(x, y, z, Math.min(1, -y / depth)));
            if (kind == Kind.PUFF && radius < 7) continue;
            double hill = (x * Math.cos(up) + z * Math.sin(up)) / radius + 0.5 * (noise(x, z, 6, salt + 9) - 0.5);
            int step = d > 0.93 ? 0 : hill > 0.62 ? 2 : hill > 0.36 ? 1 : 0;
            for (int y = 1; y <= step; y++) set(x, y, z, tuft(x, y == step ? 0 : -1, z, 0));
            lift[column(x, z)] = step;
        }
    }

    /** Stars on long chains below the island, big ones in the middle and small ones further out. */
    private void bells(int count) {
        for (int i = 0; i < count; i++) {
            double a = 2 * Math.PI * (i + rng.nextDouble() * 0.6) / Math.max(1, count) + salt, d = radius * (0.35 + 0.4 * rng.nextDouble());
            int x = (int) Math.round(Math.cos(a) * d), z = (int) Math.round(Math.sin(a) * d), y = 0;
            while (y > -down && cell(x, y, z) != 0) y--;
            if (y == 0) continue;
            int length = Math.min(between(2, 5), y + down - 5);
            for (int k = 0; k < length; k++) set(x, y - k, z, CHAIN);
            star(this, x, y - length, z, i == 0 && radius > 10);
        }
    }

    /** A star with a core of light: five points and a tail, or only a small one. */
    static void star(Canvas c, int x, int y, int z, boolean big) {
        c.set(x, y, z, GOLD);
        c.set(x, y - 1, z, BELL);
        if (!big) {
            for (int d = 0; d < 4; d++) c.soft(x + DX[d], y - 1, z + DZ[d], d % 2 == 0 ? BELL : GOLD);
            c.set(x, y - 2, z, BELL);
            return;
        }
        for (int d = 0; d < 4; d++) {
            c.soft(x + 2 * DX[d], y - 1, z + 2 * DZ[d], GOLD);
            c.set(x + DX[d], y - 1, z + DZ[d], d % 2 == 0 ? BELL : GOLD);
            c.soft(x + DX[d], y - 2, z + DZ[d], d % 2 == 0 ? GOLD : BELL);
        }
        c.set(x, y - 2, z, BELL);
        c.set(x, y - 3, z, GOLD);
    }

    // ---- ground ----

    private int height(int x, int z) { return inside(x, 0, z) ? lift[column(x, z)] : -1; }

    private void claim(int cx, int cz, int half) {
        for (int x = cx - half; x <= cx + half; x++) for (int z = cz - half; z <= cz + half; z++) if (inside(x, 0, z)) taken[column(x, z)] = true;
    }

    /** A free square with its middle on solid cloud, or null when the island is full. */
    private int[] spot(int half, double near, double far) {
        for (int i = 0; i < 40; i++) {
            double a = rng.nextDouble() * 2 * Math.PI, d = radius * (near + (far - near) * Math.sqrt(rng.nextDouble()));
            int cx = (int) Math.round(Math.cos(a) * d), cz = (int) Math.round(Math.sin(a) * d);
            if (fits(cx, cz, half)) return claimed(cx, cz, half);
        }
        if (half < 3) return null;
        // something big: look at every place there is, and take one of the ten that lie nearest to the middle
        var free = new ArrayList<int[]>();
        for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) if (fits(x, z, half)) free.add(new int[]{x, z});
        if (free.isEmpty()) return null;
        free.sort(java.util.Comparator.comparingInt(p -> p[0] * p[0] + p[1] * p[1]));
        int[] p = free.get(rng.nextInt(Math.min(10, free.size())));
        return claimed(p[0], p[1], half);
    }

    private int[] claimed(int x, int z, int half) {
        claim(x, z, half);
        return new int[]{x, z};
    }

    private boolean fits(int cx, int cz, int half) {
        for (int x = cx - half; x <= cx + half; x++) for (int z = cz - half; z <= cz + half; z++)
            if (height(x, z) < 0 || taken[column(x, z)]) return false;
        return true;
    }

    /** Raises or lowers the cloud inside a square to one height. */
    private void level(int cx, int cz, int half, int to) {
        for (int x = cx - half; x <= cx + half; x++) for (int z = cz - half; z <= cz + half; z++) {
            if (height(x, z) < 0) continue;
            grade(x, z, to);
        }
        // round about it the hill goes down in steps of its own, not in a square
        if (half > 1) for (int x = cx - half - 6; x <= cx + half + 6; x++) for (int z = cz - half - 6; z <= cz + half + 6; z++) {
            double away = Math.hypot(Math.max(0, Math.abs(x - cx) - half + 1), Math.max(0, Math.abs(z - cz) - half + 1));
            int most = to + (int) Math.max(0, (away - 1 + 3 * (noise(x, z, 3.5, salt + 17) - 0.5)) / 2.4);
            if (height(x, z) > most) grade(x, z, most);
        }
    }

    private void grade(int x, int z, int to) {
        for (int y = 1; y <= Math.max(height(x, z), to); y++) if (y > to) erase(x, y, z); else set(x, y, z, tuft(x, y == to ? 0 : -1, z, 0));
        lift[column(x, z)] = to;
    }

    private void cut(int x, int z) {
        if (height(x, z) < 0) return;
        level(x, z, 0, 0);
        way[column(x, z)] = taken[column(x, z)] = true;
    }

    /** Rails run on to wherever another line leaves the island; all other ways are only kept free, with a biscuit to step on here and there. */
    private void ways(List<Quay> quays) {
        var rails = new ArrayList<Quay>();
        for (Quay q : quays) {
            if (q.tie == Tie.RAIL) {
                rails.add(q);
                continue;
            }
            int from = shore(radius, q.off);
            for (int i = 1; i <= from + 1; i++) {
                if (i < from / 3) continue;                                         // the middle belongs to whatever stands there
                double t = Math.min(1, i / (double) Math.max(1, from - 3)), ease = t * t * (3 - 2 * t);
                int s = (int) Math.round(q.off * ease);
                for (int w = -1; w <= 1; w++) {
                    int x = DX[q.side] * i + (DX[q.side] == 0 ? s + w : 0), z = DZ[q.side] * i + (DZ[q.side] == 0 ? s + w : 0);
                    cut(x, z);
                    if (height(x, z) == 0 && w == (i / 3) % 2 && i % 3 != 0 && i < from - 1) set(x, 0, z, "frostbound:gingerbread_stone");
                }
            }
        }
        if (rails.isEmpty()) return;
        var line = new ArrayList<int[]>();
        Quay a = rails.get(0);
        if (rails.size() > 1) {
            Quay b = rails.get(1);
            run(line, a, true, crossing(a, b));
            run(line, b, false, crossing(b, a));
        } else run(line, a, true, Math.min(4, shore(radius, a.off) / 3));
        if (rails.size() > 2) {                                                 // a third line ends at a buffer of its own
            var siding = new ArrayList<int[]>();
            run(siding, rails.get(2), true, shore(radius, rails.get(2).off) * 2 / 3);
            lay(siding, rails.get(2).side, true);
        }
        lay(line, a.side, rails.size() == 1);
    }

    /** How far from the middle this line leaves its straight course to meet the other one. */
    private static int crossing(Quay a, Quay b) {
        if (((a.side ^ b.side) & 1) == 0) return 0;
        return DX[a.side] == 0 ? DZ[a.side] * b.off : DX[a.side] * b.off;
    }

    /** The cells from the shore inwards to {@code stop} blocks from the middle; the other way round for the second half. Both halves meet on the line of the first. */
    private void run(List<int[]> line, Quay q, boolean inwards, int stop) {
        var cells = new ArrayList<int[]>();
        for (int i = shore(radius, q.off) + 2; i >= stop; i--) cells.add(new int[]{DX[q.side] == 0 ? q.off : DX[q.side] * i, DZ[q.side] == 0 ? q.off : DZ[q.side] * i});
        if (inwards) {
            line.addAll(cells);
            return;
        }
        int[] end = line.get(line.size() - 1), goal = cells.get(cells.size() - 1);
        int x = end[0], z = end[1];
        while (x != goal[0] || z != goal[1]) {
            if (x != goal[0]) x += Integer.signum(goal[0] - x);
            else z += Integer.signum(goal[1] - z);
            if (x != goal[0] || z != goal[1]) line.add(new int[]{x, z});
        }
        java.util.Collections.reverse(cells);
        line.addAll(cells);
    }

    private void lay(List<int[]> line, int side, boolean ends) {
        for (int[] c : line) for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) cut(c[0] + dx, c[1] + dz);
        for (int i = 0; i < line.size(); i++) {
            int[] c = line.get(i), from = i > 0 ? line.get(i - 1) : null, to = i + 1 < line.size() ? line.get(i + 1) : null;
            if (height(c[0], c[1]) < 0) continue;
            String shape = shape(c, from, to);
            boolean straight = shape.equals("north_south") || shape.equals("east_west"), power = straight && i % 7 == 3;
            set(c[0], 0, c[1], power ? "redstone_block" : i % 2 == 0 ? BEAM + " axis=" + (shape.startsWith("north_s") ? "x" : "z") : tuft(c[0], 0, c[1], 0));
            set(c[0], 1, c[1], (power ? "powered_rail powered=true shape=" : "rail shape=") + shape);
        }
        if (!ends) return;
        int[] last = line.get(line.size() - 1);
        int bx = last[0] - DX[side], bz = last[1] - DZ[side];
        if (height(bx, bz) == 0) {
            set(bx, 1, bz, BEAM + " axis=" + (DX[side] == 0 ? "x" : "z"));
            set(bx, 2, bz, "lantern");
            claim(bx, bz, 0);
        }
    }

    /** The shape of a rail between two neighbours, either of which may be missing. */
    static String shape(int[] c, int[] from, int[] to) {
        boolean n = false, e = false, s = false, w = false;
        for (int[] o : new int[][]{from, to}) if (o != null) {
            n |= o[1] < c[1];
            s |= o[1] > c[1];
            w |= o[0] < c[0];
            e |= o[0] > c[0];
        }
        if (n && e) return "north_east";
        if (n && w) return "north_west";
        if (s && e) return "south_east";
        if (s && w) return "south_west";
        return e || w ? "east_west" : "north_south";
    }

    // ---- sweets ----

    private static String taste(String name, boolean lit) { return name.isEmpty() ? WHITE : "frostbound:lollipop_" + name + "_swirl lit=" + lit; }

    /** Lollipops of the same candy as those in the valleys, in companies of two or three, tall ones and small ones side by side. */
    private Runnable lollipops(int count) {
        var at = new ArrayList<int[]>();
        for (int i = 0; i < count; i++) {
            int[] p = spot(1, 0.25, 0.9);
            if (p != null) at.add(p);
        }
        return () -> {
            boolean alongX = chance(0.5);
            String[][] tastes = cool ? COOL : WARM;
            int first = rng.nextInt(tastes.length);
            for (int k = 0; k < at.size(); k++) {
                int[] p = at.get(k);
                int r = radius < 9 ? between(1, 2) : k == 0 ? between(3, 4) : between(2, 3), stalk = r + between(2, 5), base = Math.max(0, height(p[0], p[1])), mid = base + stalk + r + 1;
                String[] t = tastes[(first + k) % tastes.length];
                boolean lit = chance(0.35), mirrored = chance(0.5);
                int quarter = rng.nextInt(4);
                for (int y = 1; y <= stalk; y++) set(p[0], base + y, p[1], "stripped_spruce_log axis=y");
                for (int a = -r; a <= r; a++) for (int b = -r; b <= r; b++) {
                    double rad = Math.hypot(a, b);
                    if (rad > r + .45) continue;
                    boolean main = Math.floorMod((long) Math.floor(rad / 1.25 + Math.atan2(b, mirrored ? -a : a) / Math.PI + quarter * .5), 2L) == 0;
                    set(p[0] + (alongX ? a : 0), mid + b, p[1] + (alongX ? 0 : a), taste(main ? t[0] : t[1], lit));
                }
            }
        };
    }

    /** Bows of cane one can walk under, over a way if there is room. */
    private Runnable arches(int count) {
        var at = new ArrayList<int[]>();
        for (int i = 0; i < count && !cool; i++) {
            int[] p = spot(2, 0.3, 0.8);
            if (p != null) at.add(p);
        }
        return () -> {
            for (int[] p : at) {
                boolean alongX = chance(0.5);
                int tall = between(4, 6), k = 0;
                for (int side = -2; side <= 2; side += 4) {
                    int x = p[0] + (alongX ? side : 0), z = p[1] + (alongX ? 0 : side), base = Math.max(0, height(x, z));
                    for (int y = base + 1; y <= tall + 1; y++) set(x, y, z, (y - 1) / 2 % 2 == 0 ? WHITE : RED);
                }
                for (int s = -1; s <= 1; s++) set(p[0] + (alongX ? s : 0), tall + 2, p[1] + (alongX ? 0 : s), s == 0 ? WHITE : RED);
                set(p[0] + (alongX ? 0 : 0), tall + 1, p[1], "frostbound:star_lantern hanging=true");
            }
        };
    }

    /** Gumdrops: some no bigger than a cushion, some as high as a child. */
    private Runnable gumdrops(int count) {
        return () -> {
            for (int i = 0; i < count; i++) {
                int size = chance(0.3) ? 1 : 0;
                int[] p = spot(size, 0.35, 0.95);
                if (p == null) p = spot(0, 0.35, 0.95);
                else if (size == 1) {
                    int base = height(p[0], p[1]);
                    String gum = gum();
                    for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (dx == 0 || dz == 0) set(p[0] + dx, base + 1, p[1] + dz, gum);
                    for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (dx == 0 || dz == 0) for (int y = height(p[0] + dx, p[1] + dz) + 1; y >= 0 && y <= base; y++) set(p[0] + dx, y, p[1] + dz, gum);
                    set(p[0], base + 2, p[1], gum);
                    continue;
                }
                if (p != null) set(p[0], height(p[0], p[1]) + 1, p[1], gum());
            }
        };
    }

    private String gum() { return "frostbound:" + pick(cool ? "purple" : "red", "yellow", "lime", "purple") + "_gumdrop_block"; }

    // ---- what the elves have put up ----

    /** The side of the island's middle, seen from a place, as a number of quarter turns from south. */
    private static int inward(int x, int z) { return Math.abs(x) > Math.abs(z) ? x > 0 ? 1 : 3 : z > 0 ? 2 : 0; }

    /**
     * A crooked watchtower of gingerbread. Every storey is a little wider than the one below and stands a little beside it; the cloud leans, so the lookouts lean as well.
     * The door looks south before turning.
     */
    private Runnable tower() {
        int[] at = spot(6, 0.0, 0.5);
        if (at == null) at = spot(5, 0.0, 0.6);
        if (at == null) return () -> {};
        int[] p = at;
        level(p[0], p[1], 5, 0);
        int storeys = chance(0.35) ? 3 : 2, turn = inward(p[0], p[1]);
        return () -> {
            frame(p[0], 0, p[1], turn);
            int lean = chance(0.5) ? 1 : -1, x0 = 0, y0 = 0;
            for (int k = 0; k < storeys; k++) {
                int half = k == 0 ? 2 : 3, tall = k == 0 ? 5 : 4;
                if (k > 0) x0 += k == 1 ? lean : -lean;
                storey(x0, y0, half, tall, k, storeys);
                y0 += tall;
            }
            roof(x0, y0, 3, lean);
            // the chimney stands outside, on the side the house leans away from
            int cx = -lean * 3;
            for (int y = -1; y <= y0 + 6; y++) for (int dz = 0; dz <= 1; dz++) if (dz == 0 || y < 4) set(cx, y, dz, stones.at(cx, y, dz));
            set(cx, y0 + 7, 0, "campfire lit=true signal_fire=true");
            for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if (open(cx + o[0], y0 + 7, o[1])) set(cx + o[0], y0 + 7, o[1], "spruce_trapdoor facing=" + (o[0] > 0 ? "east" : o[0] < 0 ? "west" : o[1] > 0 ? "south" : "north") + " open=true half=bottom");
            // a mast with the flags of the game the lookouts play with the next tower
            int mx = lean * 5;
            if (height0(mx, 3) >= 0) {
                for (int y = 1; y <= 7; y++) set(mx, y, 3, "spruce_fence");
                set(mx, 8, 3, BELL);
                String[] flags = {"yellow", "purple", "lime", "orange", "pink"};
                int f = rng.nextInt(5);
                soft(mx, 7, 4, flags[f] + "_wall_banner facing=south");
                soft(mx, 5, 4, flags[(f + between(1, 4)) % 5] + "_wall_banner facing=south");
            }
            note(-lean, 3, 3, "reef.tower_" + between(1, 6), "south");
        };
    }

    private void storey(int x0, int y0, int half, int tall, int k, int storeys) {
        for (int x = -half; x <= half; x++) for (int z = -half; z <= half; z++) {
            boolean corner = Math.abs(x) == half && Math.abs(z) == half, edge = Math.abs(x) == half || Math.abs(z) == half;
            set(x0 + x, y0, z, k == 0 ? edge ? "cobblestone" : "spruce_planks" : edge ? ICING : "spruce_planks");
            for (int y = 1; y < tall; y++) set(x0 + x, y0 + y, z, corner ? y % 2 == k % 2 ? ICING : GINGER : edge ? y == tall - 1 && k == 0 ? "frostbound:gingerbread_stone" : GINGER : AIR);
        }
        if (k == 0) {                                                                         // brackets under the storey that juts out
            for (int s : new int[]{-1, 1}) for (int z : new int[]{-half - 1, half + 1}) set(x0 + s * 2, tall - 1, z, "spruce_stairs half=top facing=" + (z < 0 ? "south" : "north"));
        }
        // windows with leads, two high
        for (int d = 0; d < 4; d++) {
            if (k == 0 && d == 2) continue;                                                    // the door is there
            for (int y = 2; y <= (k == 0 ? 3 : 3); y++) if (y < tall) set(x0 + DX[d] * half, y0 + y, DZ[d] * half, PANE);
        }
        // the ladder goes up at the back, next to the window
        if (k > 0) set(x0 + 0, y0, 0, "spruce_planks");
        if (k == 0) {
            set(0, 1, 2, "spruce_door facing=north half=lower hinge=left");
            set(0, 2, 2, "spruce_door facing=north half=upper hinge=left");
            set(0, 0, 3, "spruce_slab type=top");
            set(1, 3, 3, "lantern hanging=true");
            set(1, 4, 3, "spruce_slab type=top");
            set(0, 4, 3, "spruce_slab type=top");
            set(-1, 1, 1, "barrel facing=up");
            set(-1, 2, 1, pick("frostbound:hot_cocoa", "lantern", "frostbound:cocoa_mugs"));
            set(1, 1, 1, "spruce_stairs facing=east half=bottom");
            set(1, 1, 0, "loom facing=west");
            set(-1, 1, -1, "smoker lit=true facing=south");
            set(0, 4, 0, "lantern hanging=true");
            set(0, 3, -1, "frostbound:festive_garland facing=south");
        } else if (k == storeys - 1) {
            lookout(x0, y0, half);
        } else {
            set(x0 - 2, y0 + 1, 2, "white_bed facing=north part=foot");
            set(x0 - 2, y0 + 1, 1, "white_bed facing=north part=head");
            set(x0 + 2, y0 + 1, 2, "bookshelf");
            set(x0 + 2, y0 + 2, 2, "frostbound:snowman_plushie facing=west");
            set(x0 + 2, y0 + 1, 1, "spruce_stairs facing=east half=bottom");
            set(x0, y0 + 3, 1, "lantern hanging=true");
            set(x0 - 2, y0 + 1, -2, "frostbound:frosted_bookshelf");
            set(x0 - 2, y0 + 2, -2, "frostbound:cocoa_mugs");
            for (int x = -1; x <= 1; x++) soft(x0 + x, y0 + 1, 1, "pink_carpet");
            set(x0 - 2, y0 + 3, 1, "frostbound:quilted_tapestry facing=east");
        }
    }

    /** The room under the roof: a glass that points down at the world, the book, the bed of whoever has the night, and the game. */
    private void lookout(int x0, int y0, int half) {
        chest(x0 + 2, y0 + 1, -2, "reef_tower", "west");
        set(x0 - 2, y0 + 1, -1, "white_bed facing=north part=foot");
        set(x0 - 2, y0 + 1, -2, "white_bed facing=north part=head");
        book(x0 + 2, y0 + 1, 1, "reef_log", "west");
        set(x0 - 2, y0 + 1, 2, "barrel facing=up");
        set(x0 - 2, y0 + 2, 2, "polished_blackstone_pressure_plate");
        set(x0 - 1, y0 + 1, 2, "spruce_stairs facing=east half=bottom");
        // a chart of the lands under the window, the shelf with the log books of the last two hundred years, and something warm underfoot
        set(x0 + 2, y0 + 1, 0, "cartography_table");
        set(x0 + 2, y0 + 1, 2, "frostbound:frosted_bookshelf");
        set(x0 + 2, y0 + 2, 2, pick("frostbound:cocoa_mugs", "frostbound:reindeer_plushie facing=west", "frostbound:snowman_plushie facing=west"));
        set(x0 - 2, y0 + 3, 1, "frostbound:quilted_tapestry facing=east");
        set(x0 + 2, y0 + 3, -1, "frostbound:festive_garland facing=west");
        String rug = pick("pink", "yellow", "lime") + "_carpet";
        for (int x = -1; x <= 1; x++) for (int z = 0; z <= 1; z++) set(x0 + x, y0 + 1, z, rug);
        stand(x0 + 1, y0 + 1, 0, "workshop_elf", "south");
        // the balcony, on the side with the best view
        for (int x = -2; x <= 2; x++) for (int z = half + 1; z <= half + 2; z++) set(x0 + x, y0, z, z == half + 2 || Math.abs(x) == 2 ? "stripped_spruce_log axis=x" : "spruce_planks");
        for (int x = -2; x <= 2; x++) {
            set(x0 + x, y0 + 1, half + 2, "frostbound:garland_railing");
            if (Math.abs(x) == 2) set(x0 + x, y0 + 1, half + 1, "frostbound:garland_railing");
        }
        set(x0, y0 + 1, half, "spruce_door facing=north half=lower hinge=right");
        set(x0, y0 + 2, half, "spruce_door facing=north half=upper hinge=right");
        set(x0 + 1, y0 + 1, half + 1, "frostbound:brass_telescope facing=south");
        set(x0 - 2, y0 + 2, half + 2, "lantern");
    }

    /** Steep, edged with icing, and not quite straight. */
    private void roof(int x0, int y0, int half, int lean) {
        for (int k = 0; k <= half + 1; k++) {
            int y = y0 + k + (k > 1 ? k - 1 : 0), shift = k > 2 ? lean : 0;
            for (int z = -half - 1; z <= half + 1; z++) {
                boolean rake = Math.abs(z) == half + 1;
                for (int s : new int[]{-1, 1}) {
                    int x = x0 + shift + s * (half + 1 - k);
                    set(x, y, z, rake || k == 0 ? ICING : noise(x + y, z, 3, salt + 30) > 0.66 ? "snow_block" : "frostbound:chocolate_bricks");
                    if (k > 1) set(x, y - 1, z, rake ? ICING : "frostbound:chocolate_bricks");
                }
                if (Math.abs(z) <= half) for (int x = x0 - half + k; x <= x0 + half - k; x++) {
                    boolean gable = Math.abs(z) == half;
                    if (gable) for (int yy = y; yy <= y + (k > 0 ? 1 : 0); yy++) soft(x + shift, yy, z, GINGER);
                    else if (open(x + shift, y, z)) set(x + shift, y, z, AIR);
                }
            }
        }
        int top = y0 + half + 1 + half;
        for (int z = -half - 1; z <= half + 1; z++) set(x0 + lean, top + 1, z, ICING);
        for (int z : new int[]{-half, half}) for (int y = y0 + 1; y <= y0 + 2; y++) set(x0, y, z, PANE);
        set(x0, y0, 0, "lantern hanging=true");
        for (int y = y0 + 1; y < top + 1 && get(x0, y, 0).equals(AIR); y++) set(x0, y, 0, CHAIN);
        // up and down: one ladder through all the floors
        int foot = 1;
        for (int y = foot; y <= y0 - 4; y++) {
            set(1, y, -1, "ladder facing=south");
            if (get(1, y, -2).equals(AIR) || untouched(1, y, -2)) set(1, y, -2, "spruce_planks");
        }
    }

    private int height0(int x, int z) {
        int px = switch (turn) { case 1 -> -z; case 2 -> -x; case 3 -> z; default -> x; }, pz = switch (turn) { case 1 -> x; case 2 -> -z; case 3 -> -x; default -> z; };
        return height(px + ox, pz + oz);
    }

    /** Beds of sugar turf where next year's lollipops grow in rows. */
    private Runnable beds() {
        var at = new ArrayList<int[]>();
        for (int i = 0; i < 3; i++) {
            int[] p = spot(3, 0.1, 0.75);
            if (p != null) at.add(p);
        }
        return () -> {
            for (int k = 0; k < at.size(); k++) {
                int[] p = at.get(k);
                level(p[0], p[1], 3, 0);
                String colour = pick("red", "orange", "yellow", "pink", "purple");
                for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
                    boolean rim = Math.abs(x) == 2 && Math.abs(z) == 2;
                    if (rim) continue;
                    set(p[0] + x, 0, p[1] + z, TURF);
                    if (x % 2 == 0 && chance(0.85)) set(p[0] + x, 1, p[1] + z, chance(0.7) ? "frostbound:small_" + colour + "_lollipop lit=" + chance(0.3) : "frostbound:candy_cane_sprout");
                    else if (chance(0.3)) set(p[0] + x, 1, p[1] + z, "frostbound:mint_tuft");
                }
                if (k == 0) {
                    set(p[0] + 3, 1, p[1] + 1, "barrel facing=up");
                    set(p[0] + 3, 1, p[1], "water_cauldron level=3");
                    post(p[0] + 3, 1, p[1] - 1, "reef.garden_" + between(1, 3), 0);
                }
            }
        };
    }

    /** Where the clouds are shorn: a shed with bales, and racks on which the wool of the clouds hangs to dry. */
    private Runnable shearers() {
        int[] at = spot(5, 0.1, 0.5);
        if (at == null) return () -> {};
        level(at[0], at[1], 5, 0);
        int turn = inward(at[0], at[1]);
        return () -> {
            frame(at[0], 0, at[1], turn);
            // an open shed under one slanting roof
            for (int x = -4; x <= 0; x++) for (int z = -4; z <= -1; z++) set(x, 0, z, "spruce_planks");
            for (int x : new int[]{-4, 0}) for (int z : new int[]{-4, -1}) for (int y = 1; y <= (z == -4 ? 3 : 4); y++) set(x, y, z, "stripped_spruce_log axis=y");
            for (int x = -4; x <= 0; x++) for (int y = 1; y <= 3; y++) soft(x, y, -4, x == -2 && y == 2 ? PANE : GINGER);
            for (int x = -5; x <= 1; x++) for (int z = -5; z <= 0; z++) set(x, z <= -4 ? 4 : z <= -2 ? 5 : 5, z, Math.abs(x + 2) == 3 || z == 0 || z == -5 ? ICING : z == -3 || z == -2 ? "frostbound:chocolate_bricks" : "spruce_slab type=top");
            for (int[] bale : new int[][]{{-3, 1, -3}, {-3, 2, -3}, {-2, 1, -3}, {-4, 1, -2}}) soft(bale[0], bale[1], bale[2], pick(PINK, CYAN, "white_wool"));
            chest(-1, 1, -3, "reef_shearers", "south");
            set(-3, 1, -2, "loom facing=south");
            set(-2, 4, -2, "lantern hanging=true");
            // the racks
            for (int row = 0; row < 2; row++) {
                int z = 1 + row * 3;
                for (int x = -4; x <= 4; x++) {
                    boolean leg = x == -4 || x == 0 || x == 4;
                    if (leg) for (int y = 1; y <= 3; y++) set(x, y, z, "spruce_fence");
                    else {
                        set(x, 3, z, "spruce_fence");
                        if (chance(0.8)) set(x, 2, z, (x + row) % 3 == 0 ? CYAN : PINK);
                    }
                }
            }
            // the place they have just been at: shorn down to the white
            for (int x = 2; x <= 5; x++) for (int z = -4; z <= -1; z++) if (height0(x, z) >= 0) set(x, 0, z, (x + z) % 3 == 0 ? "white_wool" : CLOUD);
            set(2, 1, -4, "barrel facing=up");
            set(2, 2, -4, PINK);
            post(3, 1, 0, "reef.shear_" + between(1, 3), 0);
            mark(1, 1, 0, "workshop_elf", "south");
        };
    }

    /** Dew falls on the tops of the clouds before sunrise; here it is gathered, warmed and sent down the pipes. */
    private Runnable still() {
        int[] at = spot(4, 0.1, 0.5);
        if (at == null) return () -> {};
        level(at[0], at[1], 4, 0);
        int turn = inward(at[0], at[1]);
        return () -> {
            frame(at[0], 0, at[1], turn);
            for (int x = -3; x <= 3; x++) for (int z = -3; z <= 1; z++) set(x, 0, z, Math.abs(x) == 3 || z == -3 || z == 1 ? "waxed_cut_copper" : "waxed_copper_block");
            // the tank: glass that shines
            for (int y = 1; y <= 4; y++) for (int x = -1; x <= 1; x++) for (int z = -2; z <= 0; z++) {
                boolean corner = x != 0 && z != -1;
                set(x, y, z, corner ? y == 1 || y == 4 ? "frostbound:copper_pump_joint" : JOINT : NECTAR);
            }
            for (int x = -1; x <= 1; x++) for (int z = -2; z <= 0; z++) set(x, 5, z, x == 0 && z == -1 ? "frostbound:steam_exhaust_vent" : "waxed_cut_copper_slab type=bottom");
            // the leaf that catches the dew
            for (int x : new int[]{-3, 3}) {
                for (int y = 1; y <= 3; y++) set(x, y, -1, y == 3 ? JOINT : "lightning_rod facing=up");
                set(x - Integer.signum(x), 3, -1, NECTAR);
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (dx != 0 || dz != 0) soft(x + dx, 4, -1 + dz, "waxed_cut_copper_slab type=" + (dx == 0 || dz == 0 ? "bottom" : "top"));
            }
            set(0, 2, 1, "frostbound:copper_pipe_valve facing=south");
            set(2, 1, 1, "barrel facing=up");
            set(2, 2, 1, "frostbound:cocoa_mugs");
            chest(-2, 1, 1, "reef_still", "south");
            post(3, 1, 2, "reef.still_" + between(1, 3), 0);
            set(-3, 1, 1, "lantern");
        };
    }

    /** Presents on their way down, waiting for a cart. */
    private Runnable goods() {
        int[] at = spot(3, 0.2, 0.6);
        if (at == null) return () -> {};
        level(at[0], at[1], 3, 0);
        int turn = inward(at[0], at[1]);
        return () -> {
            frame(at[0], 0, at[1], turn);
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) set(x, 0, z, "spruce_planks");
            for (int x : new int[]{-2, 2}) for (int y = 1; y <= 4; y++) set(x, y, -2, "stripped_spruce_log axis=y");
            for (int x = -3; x <= 3; x++) for (int z = -3; z <= 0; z++) set(x, 5, z, z == -3 || z == 0 || Math.abs(x) == 3 ? ICING : "frostbound:chocolate_bricks");
            for (int x : new int[]{-2, 2}) for (int y = 1; y <= 4; y++) set(x, y, -1, y == 4 ? "stripped_spruce_log axis=y" : AIR);
            for (int i = 0; i < 9; i++) {
                int x = between(-2, 2), z = between(-2, 0), y = 1;
                while (y < 3 && !open(x, y, z)) y++;
                if (y < 3 && !get(x, y - 1, z).contains("log")) set(x, y, z, "frostbound:" + pick(cool ? "gold" : "red", "green", "gold", "green") + "_gift_block filled=false");
            }
            soft(0, 4, -1, "lantern hanging=true");
            chest(1, 1, 1, "gift_cart", "south");
            post(-2, 1, 2, "reef.goods_" + between(1, 3), 0);
            set(2, 1, 2, "frostbound:elf_gift_crate");
        };
    }

    /** The chair of Vent No. 1 has come down here, quite softly. */
    private Runnable chair() {
        claim(0, 0, 4);
        level(0, 0, 4, 0);
        return () -> {
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) if (Math.hypot(x, z) < 2.5) set(x, 0, z, Math.hypot(x, z) < 1.5 ? "orange_wool" : PINK);      // where he landed
            set(0, 1, 0, "spruce_stairs facing=north half=bottom");
            for (int x : new int[]{-1, 1}) {
                set(x, 1, 0, "iron_chain axis=x");
                set(x, 1, x, "iron_chain axis=z");
            }
            post(2, 1, 2, "reef.chair_1", 2);
            book(-2, 1, 1, "damp_count", "south");
            int[] p = spot(0, 0.4, 0.8);
            if (p != null) post(p[0], height(p[0], p[1]) + 1, p[1], "reef.chair_2", 0);
            p = spot(0, 0.6, 0.9);
            if (p != null) post(p[0], height(p[0], p[1]) + 1, p[1], "reef.chair_3", 4);
        };
    }

    // ---- small things ----

    private void growth(Kind kind) {
        for (int x = -reach; x <= reach; x++) for (int z = -reach; z <= reach; z++) {
            int y = height(x, z) + 1;
            if (y < 1 || way[column(x, z)] || cell(x, y, z) != 0) continue;
            String under = palette.get(cell(x, y - 1, z));
            if (!under.equals(CLOUD) && !under.equals(PINK) && !under.equals(CYAN)) continue;
            double meadow = noise(x, z, 5, salt + 14);
            boolean sunk = true;                                                             // turf has earth on its sides, and nobody should see that on a cloud
            for (int d = 0; d < 4; d++) sunk &= height(x + DX[d], z + DZ[d]) >= y - 1;
            if (meadow > 0.7 && sunk) {
                set(x, y - 1, z, TURF);
                if (chance(0.35)) set(x, y, z, pick("frostbound:mint_tuft", "frostbound:mint_tuft", "frostbound:sugar_berry_tuft", "frostbound:candy_cane_sprout"));
            } else if (chance(0.045)) set(x, y, z, pick("frostbound:pink_rock_candy_cluster facing=up", "frostbound:white_rock_candy_cluster facing=up", "frostbound:pink_rock_candy_cluster facing=up", "frostbound:small_pink_lollipop lit=true", "frostbound:small_yellow_lollipop lit=false"));
        }
    }
}
