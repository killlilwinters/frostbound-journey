package dev.frostbound.castle;

import java.util.ArrayList;
import java.util.List;

/**
 * The surface fortress of a Frost Raider Outpost, grown from a seed.
 *
 * <p>Towers stand on a crooked ring around the keep at different heights, walls run between them at whatever angle
 * that leaves, and five keeps, three gates and a handful of landmarks are combined freely, so no two outlines match.
 * The gate faces north before {@link #turn} is applied. The keep always covers the stairwell to the labyrinth, whose
 * orientation is fixed because the rooms below never rotate.
 */
public final class RaiderCastle extends Canvas {
    public enum Keep { CROWN, SHARD, SKULL_HALL, TWIN_SPIRES, STACK }
    public enum Gate { TIMBER, JAWS, CLAWS }

    private record Site(int x, int z, int base, int reach) {}

    private static final String POST = "spruce_log axis=y", XLOG = "spruce_log axis=x", ZLOG = "spruce_log axis=z",
            PLANK = "spruce_planks", LANTERN = "soul_lantern hanging=true", CHAIN = "iron_chain axis=y",
            GLOW = "frostbound:cryo_glowstone", BANNER = "war_banner";
    private static final String[][] STONES = {
        {"cobblestone", "stone_bricks", "stone_bricks", "cracked_stone_bricks", "stone_bricks", "tuff_bricks", "deepslate_bricks", "cobbled_deepslate"},
        {"deepslate_bricks", "deepslate_bricks", "cracked_deepslate_bricks", "cobbled_deepslate", "deepslate_tiles", "polished_blackstone_bricks", "deepslate_bricks", "tuff_bricks"},
        {"packed_ice_bricks", "tuff_bricks", "tuff_bricks", "polished_tuff", "deepslate_bricks", "tuff_bricks", "cobbled_deepslate", "deepslate_bricks"}};
    private static final String[] DARK = {"deepslate_bricks", "deepslate_tiles", "cracked_deepslate_bricks", "cobbled_deepslate", "deepslate_bricks", "polished_blackstone_bricks"};
    private static final String[] ROOF = {"deepslate_tiles", "deepslate_tiles", "deepslate_tiles", "cracked_deepslate_tiles", "polished_blackstone"};
    private static final String[] FOOT = {"cobblestone", "cobbled_deepslate", "stone", "tuff", "cobblestone", "mossy_cobblestone"};

    public final Keep keep;
    public final Gate gate;
    public final int facing;
    private final long salt;
    private final String[] theme;
    private final int[] floor = new int[(2 * R + 1) * (2 * R + 1)];
    private final List<Site> ring = new ArrayList<>(), pads = new ArrayList<>();
    private final List<double[]> taken = new ArrayList<>();
    private final Brush stone = (x, y, z) -> patch(this.themed(), x, y, z);
    private final Brush dark = (x, y, z) -> patch(DARK, x, y, z);
    private final Brush roof = (x, y, z) -> ROOF[rng.nextInt(ROOF.length)];
    private final Brush foot = (x, y, z) -> patch(FOOT, x, y, z);
    private final Brush ice = (x, y, z) -> chance(0.75) ? "packed_ice" : "blue_ice";
    private final Brush deepIce = (x, y, z) -> "blue_ice";
    private final Brush bone = (x, y, z) -> chance(0.88) ? "bone_block axis=y" : "calcite";
    private int gateZ, gateX, bridge;
    /** A tower that still needs its way in: its middle, the height of its floor, and the sides of its ladder and of the yard. */
    private record Way(int x, int z, int base, int ladder, int in) {}
    private final List<Way> ways = new ArrayList<>();
    /** The square tower that stands on the roof of a crowned keep: its middle and its top. */
    private int[] upper;

    public RaiderCastle(long seed) {
        this(seed, null, null);
    }

    public RaiderCastle(long seed, Keep wantedKeep, Gate wantedGate) {
        super(seed);
        salt = rng.nextLong() >>> 40;
        keep = wantedKeep != null ? wantedKeep : Keep.values()[rng.nextInt(Keep.values().length)];
        gate = wantedGate != null ? wantedGate : Gate.values()[rng.nextInt(Gate.values().length)];
        theme = STONES[rng.nextInt(STONES.length)];
        facing = turn = rng.nextInt(4);

        survey();
        shapeGround();
        List<int[]> decks = new ArrayList<>();
        for (int i = 0; i + 1 < ring.size(); i++) wall(ring.get(i), ring.get(i + 1));
        for (int i = 1; i + 1 < ring.size(); i++) decks.add(ringTower(ring.get(i), i));
        drawGate(decks);
        drawBridge();
        for (Site pad : pads) {
            int deck = timberTower(pad.x, pad.z, pad.base, between(2, 3), between(13, 19), chance(0.5) ? "spire" : "beacon", 2);
            int[] near = decks.stream().filter(t -> t.length == 3).min((a, b) -> Double.compare(Math.hypot(a[0] - pad.x, a[2] - pad.z), Math.hypot(b[0] - pad.x, b[2] - pad.z))).orElseThrow();
            ropeBridge(pad.x, deck, pad.z, near[0], near[1], near[2]);
        }
        switch (keep) {
            case CROWN -> crownKeep();
            case SHARD -> shardKeep();
            case SKULL_HALL -> skullHall();
            case TWIN_SPIRES -> twinSpires();
            case STACK -> stackedKeep();
        }
        rooms();
        ways.forEach(this::entrance);
        toTheRoof();
        if (upper != null) upperTower(upper[0], upper[1], upper[2]);
        for (int i = 0; i + 1 < decks.size(); i++) {
            int[] a = decks.get(i), b = decks.get(i + 1);
            if (chance(0.75)) chain(a[0], a[1] - 1, a[2], b[0], b[1] - 1, b[2], between(4, 8), (x, y, z) -> chance(0.6) ? "icicle vertical_direction=down" : LANTERN);
        }
        camp();
        approach();
        drips(0.22);
        backs();
        shreds(8, "packed_ice", "blue_ice");
        finish();
    }

    private String[] themed() { return theme; }

    private String patch(String[] mix, int x, int y, int z) {
        double n = noise(x + y * 0.8, z + y * 0.55, 3.4, salt) * 0.72 + rng.nextDouble() * 0.28;
        return mix[Math.min(mix.length - 1, (int) (n * mix.length))];
    }

    // ---- lie of the land ----

    private void survey() {
        gateZ = -between(29, 33);
        gateX = gate == Gate.JAWS ? 16 : gate == Gate.CLAWS ? 10 : 9;
        bridge = between(15, 22);
        ring.add(new Site(gateX, gateZ, 0, 5));
        int n = between(4, 6);
        double lean = rng.nextDouble() * Math.PI * 2;
        for (int i = 0; i < n; i++) {
            double a = Math.toRadians(-36 + 252 * (i + 0.5 + (rng.nextDouble() - 0.5) * 0.55) / n);
            double r = (28 + rng.nextDouble() * 8) * (1 + 0.25 * Math.cos(a - lean));
            r = Math.max(r, 27);
            ring.add(new Site((int) Math.round(Math.cos(a) * r), (int) Math.round(Math.sin(a) * r), between(-3, 6), 5));
        }
        ring.add(new Site(-gateX, gateZ, 0, 5));
        for (int i = between(1, 2); i > 0; i--) {
            double a = Math.toRadians(between(-10, 190));
            for (int r = 30; r < 66; r++) {
                int x = (int) (Math.cos(a) * r), z = (int) (Math.sin(a) * r);
                if (edge(x, z) < 15 + i * 2) continue;
                if (pads.stream().allMatch(p -> Math.hypot(p.x - x, p.z - z) > 24)) pads.add(new Site(x, z, between(-5, 4), 4));
                break;
            }
        }
    }

    /** Signed distance to the outer line of the castle: negative inside. */
    private double edge(double x, double z) {
        double best = 1e9;
        boolean in = false;
        for (int i = 0, j = ring.size() - 1; i < ring.size(); j = i++) {
            Site a = ring.get(j), b = ring.get(i);
            double dx = b.x - a.x, dz = b.z - a.z;
            double t = Math.clamp(((x - a.x) * dx + (z - a.z) * dz) / (dx * dx + dz * dz), 0, 1);
            best = Math.min(best, Math.hypot(x - a.x - dx * t, z - a.z - dz * t));
            if ((a.z > z) != (b.z > z) && x < dx * (z - a.z) / dz + a.x) in = !in;
        }
        return (in ? -best : best) - 6;
    }

    private int floorAt(int x, int z) { return inside(x, 0, z) ? floor[column(x, z)] : 0; }

    private void shapeGround() {
        for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) {
            double sum = 0, weight = 0;
            double core = 1 / Math.pow(Math.max(Math.hypot(x, z) - 15, 0.25), 2);
            double lane = Math.abs(x) < 4 && z < 0 ? 40 : 0;
            weight += core + lane;
            for (Site s : ring) {
                double w = 1 / Math.pow(Math.max(Math.hypot(x - s.x, z - s.z) - s.reach, 0.25), 2);
                sum += w * s.base;
                weight += w;
            }
            double rough = noise(x, z, 5, salt + 1) - 0.5;
            boolean paved = Math.hypot(x, z) < 15 || lane > 0;
            int g = (int) Math.round(sum / weight + (paved ? 0 : rough));
            floor[column(x, z)] = g;
            double d = edge(x, z), step = noise(x, z, 2.6, salt + 2) * 2.6 + noise(x, z, 7, salt + 3) * 2.5;
            double low = d <= 0 ? g : d > 25 ? -999 : g - (d * 1.05 + step), high = d <= 0 ? g : g + d * 0.85 + step;
            // The front is cut away under the bridge.
            if (z < gateZ - 4 && z > gateZ - 6 - bridge && Math.abs(x) < 24 + step * 2 && d > 1.5) {
                double cut = -Math.min(9, 4 + (d - 1.5) * 2) - step * 0.7;
                high = Math.min(high, cut);
                low = Math.min(low, cut);
            }
            for (Site p : pads) {
                double k = Math.hypot(x - p.x, z - p.z) - 5;
                if (k <= 0) floor[column(x, z)] = p.base;
                if (k < 14) {
                    low = Math.max(low, k <= 0 ? p.base : p.base - k * 1.7 - step);
                    if (k <= 0) high = p.base;
                    else if (d > 3) high = Math.min(high, p.base + k * 1.2 + step);
                }
            }
            int k = gateZ - 3 - bridge - z, side = Math.max(0, Math.abs(x) - 3);
            if (k >= 0 && k < 16 && side < 5) {
                low = Math.max(-999, -k - side * 1.7);
                high = k + side * 1.7;
            }
            if (d < 10 || k < 16 && z < gateZ && Math.abs(x) < 12) bare(x, z);
            if (low > -900 || high < 60) ground(x, z, low < -900 ? Short.MIN_VALUE : (int) Math.round(low), high > 60 ? Short.MAX_VALUE : (int) Math.round(high));
        }
    }

    // ---- walls ----

    private void wall(Site a, Site b) {
        double dx = b.x - a.x, dz = b.z - a.z, length = Math.hypot(dx, dz);
        double nx = -dz / length, nz = dx / length;          // towards the courtyard
        if (nx * -a.x + nz * -a.z < 0) { nx = -nx; nz = -nz; }
        boolean masonry = chance(0.45), breach = length > 18 && chance(0.4);
        int tall = masonry ? between(8, 11) : between(7, 9);
        double hole = 0.35 + rng.nextDouble() * 0.3;
        int out = Math.abs(nx) > Math.abs(nz) ? (nx > 0 ? 3 : 1) : (nz > 0 ? 0 : 2);
        int m = 5;
        for (int x = Math.min(a.x, b.x) - m; x <= Math.max(a.x, b.x) + m; x++)
            for (int z = Math.min(a.z, b.z) - m; z <= Math.max(a.z, b.z) + m; z++) {
                double t = ((x - a.x) * dx + (z - a.z) * dz) / (length * length);
                if (t < 0 || t > 1) continue;
                double s = (x - a.x) * nx + (z - a.z) * nz, along = t * length;
                int g = (int) Math.round(a.base + (b.base - a.base) * t);
                int top = tall;
                if (breach) top -= (int) Math.max(0, 7 - Math.abs(t - hole) * length * 1.3 + noise(x, z, 2, salt + 9) * 2);
                double rough = hash(x, z, salt + 4);
                if (masonry) {
                    if (Math.abs(s) <= 1.75) {
                        for (int y = g - 9; y <= g + top; y++) set(x, y, z, y < g + 1 ? foot.at(x, y, z) : stone.at(x, y, z));
                        if (s < -0.7 && top == tall) {
                            boolean merlon = Math.floorMod((int) (along / 1.9), 2) == 0;
                            if (merlon) {
                                set(x, g + top + 1, z, dark.at(x, 0, z));
                                if (rough < 0.75) set(x, g + top + 2, z, dark.at(x, 1, z));
                                if (s < -1.1 && rough > 0.35) spike(x, g + top + (rough < 0.75 ? 3 : 2), z, rough > 0.6 ? 2 : 1);
                            }
                        } else if (top < tall && rough > 0.6) soft(x, g + top + 1, z, "cobblestone_wall");
                    } else if (s < 0 && s > -3.6 && Math.floorMod((int) along, 7) < 2) {
                        int h = (int) (top - 2 - (-s - 1.75) * 3.5);
                        for (int y = g - 9; y <= g + h; y++) set(x, y, z, foot.at(x, y, z));
                    }
                } else {
                    if (Math.abs(s) <= 0.74) {
                        int h = top + (int) (rough * 3);
                        String log = rough < 0.62 ? "spruce_log" : rough < 0.85 ? "stripped_spruce_log" : "dark_oak_log";
                        for (int y = g - 9; y <= g + 2; y++) set(x, y, z, foot.at(x, y, z));
                        for (int y = g + 3; y <= g + h; y++) set(x, y, z, log + " axis=y");
                        if (h > 3) for (int k = 1; k <= 1 + (int) (hash(z, x, salt) * 2); k++) set(x, g + h + k, z, "pointed_dripstone vertical_direction=up");
                        if (h > 6 && hash(z, x, salt + 5) < 0.45) plate(x, g + 6, z, out);
                    } else if (s > 0 && s <= 3.1 && top >= 6) {
                        soft(x, g + 5, z, s > 2.6 ? XLOG : PLANK);
                        if (s > 2.3 && Math.floorMod((int) along, 5) == 0) for (int y = g + 4; y > g - 4; y--) soft(x, y, z, "spruce_fence");
                    } else if (s < 0 && s > -2.4 && rough > 0.72) {
                        spike(x, g - 1, z, between(1, 3));     // ice heaped against the logs
                    }
                }
            }
        if (breach) {
            double x = a.x + dx * hole, z = a.z + dz * hole;
            int g = (int) Math.round(a.base + (b.base - a.base) * hole);
            for (int i = 0; i < 3; i++) {
                double s = between(5, 13), w = (rng.nextDouble() - 0.5) * 8;
                shard(x + w * dx / length, g - 3, z + w * dz / length, x + w * 1.8 * dx / length - nx * between(2, 6), g + s, z + w * 1.8 * dz / length - nz * between(2, 6),
                        1.4 + s * 0.09, deepIce, ice);
            }
        }
    }

    // ---- towers ----

    /** Returns the middle of the fighting deck. */
    private int[] ringTower(Site s, int index) {
        boolean wing = index == 1 || index == ring.size() - 2;        // the outer towers always carry the great ballistas
        int style = wing ? 0 : rng.nextInt(10);
        int height = between(15, 27);
        if (style < 5) {
            int deck = timberTower(s.x, s.z, s.base, between(3, 4), height, wing ? "ballista" : pick("ballista", "spire", "beacon"), 2);
            return new int[]{s.x, deck, s.z};
        }
        Plan plan = pick("a", "b", "c").equals("a") ? Plan.SQUARE : chance(0.5) ? Plan.OCTAGON : Plan.ROUND;
        double r = 4 + rng.nextDouble() * 1.4;
        if (style < 9) {
            boolean pointed = chance(0.5);
            stoneTower(plan, s.x, s.z, s.base, r, height, pointed ? "needle" : "jagged", stone);
            return pointed ? new int[]{s.x, s.base + height, s.z, 0} : new int[]{s.x, s.base + height, s.z};       // four numbers: no deck to stand on
        }
        stoneTower(plan, s.x, s.z, s.base, r + 0.8, height + 4, "none", stone);
        ruin(s.x, s.z, 8, s.base + between(9, 13));
        for (int i = 0; i < 4; i++) shard(s.x + between(-3, 3), s.base - 2, s.z + between(-3, 3), s.x + between(-8, 8), s.base + between(12, 25), s.z + between(-8, 8), between(2, 3), deepIce, ice);
        return new int[]{s.x, s.base + 9, s.z, 0};
    }

    private int inward(int x, int z) { return Math.abs(x) > Math.abs(z) ? (x > 0 ? 3 : 1) : (z > 0 ? 0 : 2); }

    /** Open timber frame on a stone foot, with a corbelled fighting deck. Returns the deck height. */
    private int timberTower(int cx, int cz, int base, int half, int height, String crown, int overhang) {
        int top = base + height, in = inward(cx, cz), climb = (in + 1) & 3;
        mass(Plan.SQUARE, cx, cz, base - 9, base + 1, y -> half + (y < base - 1 ? 1.5 : 1), foot);
        int level = base + between(5, 7);
        fill(cx - half, base + 1, cz - half, cx + half, level, cz + half, stone);
        fill(cx - half + 1, base + 1, cz - half + 1, cx + half - 1, top + 4, cz + half - 1, AIR);
        int before = base + 1;
        for (int i = 0; ; i++) {
            int next = level + between(5, 6);
            if (next > top - 4) next = top;
            storey(cx, cz, half, level, next, next == top ? 0 : rng.nextInt(3), in);
            before = level;
            if (next == top) break;
            level = next;
        }
        for (int d = 0; d < 4; d++) {
            int sx = cx + DX[d] * half, sz = cz + DZ[d] * half;
            fill(sx, base + 2, sz, sx, base + 4, sz, "iron_bars");                                          // an arrow slit
            for (int y = base + 1; y <= top; y++) if (Math.abs(half) > 0)
                for (int k = -half; k <= half; k += 2 * half) set(cx + k, y, cz + (d % 2 == 0 ? half : -half), POST);
        }
        int lx = cx + DX[climb] * (half - 1), lz = cz + DZ[climb] * (half - 1);
        deck(cx, cz, top, half, overhang, crown);
        for (int y = base + 1; y <= top; y++) {
            set(cx + DX[climb] * half, y, cz + DZ[climb] * half, POST);
            set(lx, y, lz, "ladder facing=" + SIDES[climb ^ 2]);
        }
        set(lx, top + 1, lz, AIR);
        ways.add(new Way(cx, cz, base, climb, in));
        return top;
    }

    /** Cuts the way into a tower where it is shortest, through its foot and whatever else is in front of it, with steps down or up to the yard; and a second one where that is hardly longer, to go through. */
    private void entrance(Way t) {
        var sides = new ArrayList<int[]>();                                                                 // side, first block of the wall, first column outside
        for (int turned : new int[]{0, 1, 3, 2}) {
            int d = (t.in + turned) & 3, from = 1;
            if (d == t.ladder) continue;
            while (from < 9 && open(t.x + DX[d] * from, t.base + 1, t.z + DZ[d] * from) && open(t.x + DX[d] * from, t.base + 2, t.z + DZ[d] * from)) from++;
            for (int k = from; k < from + 12; k++) {
                int x = t.x + DX[d] * k, z = t.z + DZ[d] * k, g = floorAt(x, z);
                String here = get(x, g + 1, z) + get(x, t.base + 1, z);
                if (here.contains("chest") || here.contains("ladder") || here.contains("bed ")) break;
                if (Math.abs(g - t.base) > k - from || !open(x, g + 1, z) || !open(x, g + 2, z) || open(x, g, z) && !untouched(x, g, z)) continue;
                sides.add(new int[]{d, from, k});
                break;
            }
        }
        sides.sort(java.util.Comparator.comparingInt(s -> s[2] - s[1]));                                    // the sort keeps the order of equals: the side of the yard first
        for (int i = 0; i < Math.min(2, sides.size()); i++) {
            int[] s = sides.get(i);
            if (i == 0 || s[2] - s[1] <= 4) cut(t, s[0], s[1], s[2]);
        }
    }

    private void cut(Way t, int d, int wall, int out) {
        int dx = DX[d], dz = DZ[d], end = floorAt(t.x + dx * out, t.z + dz * out), h = t.base;
        for (int k = wall; k <= out; k++) {
            int x = t.x + dx * k, z = t.z + dz * k, left = out - k;
            int next = end < t.base ? Math.min(t.base, end + left) : Math.max(t.base, end - left);
            for (int y = Math.max(next, h) + 1; y <= Math.max(next, h) + 2; y++) set(x, y, z, AIR);
            if (k < out || next != end) for (int y = next, n = 0; n < 9 && (n == 0 || open(x, y, z)); n++, y--) set(x, y, z, foot.at(x, y, z));
            if (next < h) set(x, next + 1, z, "deepslate_brick_stairs facing=" + SIDES[d ^ 2]);
            if (next > h) {                                                                                   // the step up stands in the column before
                set(x - dx, h + 1, z - dz, "deepslate_brick_stairs facing=" + SIDES[d]);
                set(x - dx, h + 3, z - dz, AIR);
            }
            h = next;
        }
    }

    /** Every ladder keeps its wall, also where a footbridge has broken through beside it or the wall has crumbled. */
    private void backs() {
        frame(0, 0, 0, 0);
        for (int x = -reach + 1; x < reach; x++) for (int z = -reach + 1; z < reach; z++) for (int y = 1; y < up; y++) {
            String s = get(x, y, z);
            if (!s.startsWith("ladder facing=")) continue;
            int d = List.of(SIDES).indexOf(s.substring(14)) ^ 2, bx = x + DX[d], bz = z + DZ[d];
            if (!open(bx, y, bz)) continue;
            int below = y;
            while (below > y - 9 && !full(cell(bx, below, bz))) below--;
            set(bx, y, bz, full(cell(bx, below, bz)) ? get(bx, below, bz) : POST);
        }
    }

    /** A ladder from the armory out through the ceiling, at the wall where the way is shortest. */
    private void toTheRoof() {
        int[] best = null;
        for (int a : new int[]{-7, 7, -5, 5, -3, 3}) for (int d = 0; d < 4; d++) {
            int x = DX[d] * 8 + (DZ[d] == 0 ? 0 : a), z = DZ[d] * 8 + (DZ[d] == 0 ? a : 0), inX = x - DX[d], inZ = z - DZ[d];
            if (!open(x, 16, z) || !open(x, 17, z) || !open(inX, 16, inZ) || open(x, 15, z)) continue;
            for (int y = 16; y < 46 && !open(x + DX[d], y, z + DZ[d]); y++) {
                boolean out = y > 22 && open(x, y + 1, z) && open(x, y + 2, z) && !open(inX, y, inZ) && open(inX, y + 1, inZ) && open(inX, y + 2, inZ);
                if (!out) continue;
                if (best == null || y < best[3]) best = new int[]{x, z, d, y};
                break;
            }
        }
        if (best != null) for (int y = 16; y <= best[3]; y++) set(best[0], y, best[1], "ladder facing=" + SIDES[best[2] ^ 2]);
    }

    /** What the tower on the roof is good for: a door, three floors with a ladder, and at the top what the raiders did not want to share. */
    private void upperTower(int ox, int oz, int high) {
        int side = ox > 0 ? -1 : 1;
        String out = side > 0 ? E : W, in = side > 0 ? W : E;
        for (int k = 5; k <= 8; k++) fill(ox + side * k, 27, oz, ox + side * k, 28, oz, AIR);
        set(ox + side * 7, 26, oz, "deepslate_brick_stairs facing=" + in);
        set(ox + side * 8, 26, oz, AIR);
        int last = 26;
        for (int y = 33; y < high - 4; last = y, y += 6) {
            fill(ox - 4, y, oz - 4, ox + 4, y, oz + 4, PLANK);
            for (int z = -4; z <= 4; z += 4) fill(ox - 4, y - 1, oz + z, ox + 4, y - 1, oz + z, XLOG);
            set(ox, y - 2, oz, CHAIN);
            set(ox, y - 3, oz, LANTERN);
        }
        for (int y = 27; y <= high; y++) set(ox - side * 4, y, oz - 2, "ladder facing=" + out);
        for (int y = high + 1; y <= high + 3; y++) set(ox - side * 4, y, oz - 2, AIR);
        chest(ox + side * 3, last + 1, oz + 4, "keep", N);
        set(ox + side * 4, last + 1, oz + 4, "barrel facing=up");
        set(ox - side * 2, last + 1, oz + 4, "smithing_table");
        for (int i = -1; i <= 1; i++) set(ox + side * 2, last + 1, oz - 3 + i, i == 0 ? "gray_carpet" : "light_gray_carpet");
        mark(ox, 27, oz + 2, "spawn_frost_pillager", N);
        mark(ox + side, last + 1, oz, "spawn_frost_pillager", N);
        set(ox - side * 3, 27, oz + 4, "barrel facing=up");
        set(ox - side * 2, 27, oz + 4, "barrel facing=north");
        set(ox - side * 3, 28, oz + 4, "frostbound:cryo_glowstone");
    }

    /** A banner on the outermost wall one meets on this side, coming from outside. */
    private void banner(int cx, int y, int cz, int d, int from) {
        int k = from;
        while (k > 1 && open(cx + DX[d] * (k - 1), y, cz + DZ[d] * (k - 1))) k--;
        if (k > 1) mark(cx + DX[d] * k, y, cz + DZ[d] * k, BANNER, SIDES[d]);
    }

    /** One floor of a timber frame. kind: 0 open with braces, 1 masonry, 2 planks. */
    private void storey(int cx, int cz, int half, int from, int to, int kind, int in) {
        fill(cx - half + 1, from, cz - half + 1, cx + half - 1, from, cz + half - 1, PLANK);
        for (int d = 0; d < 4; d++) {
            int px = DZ[d] == 0 ? 0 : 1, pz = 1 - px;
            for (int i = -half; i <= half; i++) {
                int x = cx + DX[d] * half + px * i, z = cz + DZ[d] * half + pz * i;
                boolean corner = Math.abs(i) == half;
                set(x, from, z, corner ? POST : px == 1 ? XLOG : ZLOG);
                for (int y = from + 1; y < to; y++) {
                    if (corner) set(x, y, z, POST);
                    else if (kind == 1) set(x, y, z, stone.at(x, y, z));
                    else if (kind == 2) set(x, y, z, i % 2 == 0 ? "stripped_spruce_log axis=y" : PLANK);
                    else set(x, y, z, AIR);
                }
                if (kind == 0) {
                    if (!corner) set(x, from + 1, z, "spruce_fence");
                    if (Math.abs(i) == half - 1) set(x, to - 1, z, "spruce_stairs half=top facing=" + (px == 1 ? (i > 0 ? E : W) : (i > 0 ? S : N)));
                }
                if (corner) {
                    plate(x, from, z, d);
                    if (to - from > 4) plate(x, to - 2, z, d);
                }
            }
            int fx = cx + DX[d] * (half + 1), fz = cz + DZ[d] * (half + 1);
            if (kind != 0) {
                fill(cx + DX[d] * half, from + 2, cz + DZ[d] * half, cx + DX[d] * half, from + 3, cz + DZ[d] * half, "iron_bars");
                if (d != in && chance(0.7)) {
                    set(fx, to - 1, fz, "blue_ice");
                    set(fx, to - 2, fz, CHAIN);
                    set(fx, to - 3, fz, LANTERN);
                }
            } else if (chance(0.5)) {
                set(cx, to - 1, cz, CHAIN);
                set(cx, to - 2, cz, LANTERN);
            }
        }
    }

    /** Fighting deck: beams that stick out past the frame, a parapet with ice on every merlon, and what stands on it. */
    private void deck(int cx, int cz, int top, int half, int overhang, String crown) {
        int o = half + overhang;
        for (int step = 1; step <= overhang; step++)
            for (int[] c : ring(Plan.SQUARE, cx, cz, half + step)) {
                int dx = c[0] - cx, dz = c[1] - cz, r = half + step, y = top - overhang + step - 1;
                if (Math.abs(dx) == r && Math.abs(dz) == r) set(c[0], y, c[1], PLANK);
                else set(c[0], y, c[1], "spruce_stairs half=top facing=" + (Math.abs(dx) == r ? (dx > 0 ? W : E) : (dz > 0 ? N : S)));
            }
        fill(cx - o, top, cz - o, cx + o, top, cz + o, PLANK);
        for (int[] c : ring(Plan.SQUARE, cx, cz, o)) {
            int dx = c[0] - cx, dz = c[1] - cz;
            boolean corner = Math.abs(dx) == o && Math.abs(dz) == o, alongX = Math.abs(dz) == o;
            int i = alongX ? dx : dz, d = alongX ? (dz > 0 ? 2 : 0) : (dx > 0 ? 1 : 3);
            set(c[0], top, c[1], corner ? POST : alongX ? XLOG : ZLOG);
            boolean merlon = corner || Math.abs(i) % 3 == (o % 3 == 0 ? 0 : o % 3) || i == 0;
            set(c[0], top + 1, c[1], corner ? "cobbled_deepslate" : merlon ? POST : "spruce_fence");
            if (merlon) {
                set(c[0], top + 2, c[1], corner ? "deepslate_tiles" : dark.at(c[0], top, c[1]));
                spike(c[0], top + 3, c[1], corner ? between(3, 4) : between(1, 3));
            } else if (chance(0.5)) set(c[0], top + 2, c[1], "spruce_fence");
            if (corner) {
                plate(c[0], top, c[1], dx > 0 ? 1 : 3);
                plate(c[0], top, c[1], dz > 0 ? 2 : 0);
                plate(c[0], top + 2, c[1], dx > 0 ? 1 : 3);
                plate(c[0], top + 2, c[1], dz > 0 ? 2 : 0);
            }
            if (i == 0) mark(c[0] + DX[d], top - 1, c[1] + DZ[d], BANNER, SIDES[d]);
        }
        fill(cx - o + 1, top + 1, cz - o + 1, cx + o - 1, top + 4, cz + o - 1, AIR);
        int out = inward(cx, cz) ^ 2;
        switch (crown) {
            case "ballista" -> {
                giantBallista(cx, top + 1, cz, out);
                // It stands on a post, so that it can be worked at eye level and shoots over the parapet, which is a plain breastwork there.
                // (The parapet has had its draws above, it is only changed here.)
                for (int k = -2; k <= 2; k++) {
                    int px = cx - DX[out] * o + DZ[out] * k, pz = cz - DZ[out] * o + DX[out] * k;
                    set(px, top + 1, pz, POST);
                    fill(px, top + 2, pz, px, top + 6, pz, AIR);
                }
                int bx = cx - DX[out] * (o - 1), bz = cz - DZ[out] * (o - 1);
                set(bx, top + 1, bz, POST);
                mark(bx, top + 2, bz, "ice_ballista", SIDES[out]);
            }
            case "spire" -> {
                for (int k = 0; k < 4; k++) fill(cx + (k % 2 == 0 ? half : -half), top + 1, cz + (k < 2 ? half : -half), cx + (k % 2 == 0 ? half : -half), top + 6, cz + (k < 2 ? half : -half), POST);
                int h = half * 3 + between(5, 9);
                spire(Plan.SQUARE, cx, cz, o + 0.9, top + 7, h, 1.55, roof);
                fill(cx - half, top + 6, cz - half, cx + half, top + 6, cz + half, PLANK);
                spike(cx, top + 8 + h, cz, 4);
                fill(cx, top + 4, cz, cx, top + 5, cz, CHAIN);
                set(cx, top + 3, cz, LANTERN);
            }
            default -> {
                // A brazier between four curved horns.
                fill(cx - 1, top + 1, cz - 1, cx + 1, top + 1, cz + 1, dark);
                set(cx, top + 2, cz, "soul_campfire");
                for (int k = 0; k < 4; k++) {
                    int sx = k % 2 == 0 ? 1 : -1, sz = k < 2 ? 1 : -1;
                    curve(1.1, 0.4, dark, new double[]{cx + sx * o, top - 1, cz + sz * o}, new double[]{cx + sx * (o + 2.6), top + 3, cz + sz * (o + 2.6)},
                            new double[]{cx + sx * (o + 2.4), top + 8, cz + sz * (o + 2.4)}, new double[]{cx + sx * (o - 0.5), top + 12, cz + sz * (o - 0.5)});
                }
            }
        }
        mark(cx + (half > 2 ? 2 : 1), top + 1, cz + (half > 2 ? 2 : 1), "spawn_frost_pillager", SIDES[out]);
    }

    /** A siege engine big enough to read from the far side of a valley. */
    private void giantBallista(int cx, int y, int cz, int d) {
        int fx = DX[d], fz = DZ[d], sx = DX[(d + 1) & 3], sz = DZ[(d + 1) & 3];
        String along = fx == 0 ? ZLOG : XLOG, across = fx == 0 ? XLOG : ZLOG;
        fill(cx, y, cz, cx, y + 2, cz, POST);
        for (int k = -1; k <= 1; k += 2) {
            set(cx + sx * k, y, cz + sz * k, "spruce_stairs facing=" + SIDES[k > 0 ? (d + 3) & 3 : (d + 1) & 3]);
        }
        for (int i = -4; i <= 6; i++) {
            int h = y + 2 + Math.floorDiv(i + 4, 3);
            set(cx + fx * i, h, cz + fz * i, along);
            if (i > -4 && (i + 4) % 3 == 0) soft(cx + fx * i, h - 1, cz + fz * i, along);                      // where the stock steps up it overlaps
            if (i >= -1 && i <= 5) set(cx + fx * i, h + 1, cz + fz * i, i > 3 ? "blue_ice" : "packed_ice");
        }
        for (int i = 6; i <= 8; i++) set(cx + fx * i, y + 6 + (i == 8 ? 1 : 0), cz + fz * i, i == 8 ? "packed_ice" : "blue_ice");
        for (int k = 1, was = 0; k <= 7; was = k * k / 9, k++) {
            int back = k * k / 9, h = y + 5 + k / 4;
            for (int side = -1; side <= 1; side += 2) {
                int x = cx + fx * (4 - back) + sx * k * side, z = cz + fz * (4 - back) + sz * k * side;
                set(x, h, z, k < 3 ? across : ice.at(x, h, z));
                for (int i = was; i < back; i++) soft(cx + fx * (4 - i) + sx * k * side, h, cz + fz * (4 - i) + sz * k * side, ice.at(x, h, z));       // an arm is one piece
                if (k < 6) set(x, h + 1, z, k < 3 ? "blue_ice" : "packed_ice");
                if (k == 7) {
                    spike(x, h + 1, z, 2);
                    for (int i = 1; i < 8; i++) soft(x - sx * side * i, h, z - sz * side * i, "iron_chain axis=" + (sx == 0 ? "z" : "x"));       // the string, from tip to tip
                }
            }
        }
    }

    private void stoneTower(Plan plan, int cx, int cz, int base, double r, int height, String crown, Brush brush) {
        int top = base + height;
        mass(plan, cx, cz, base - 9, top, y -> r + Math.max(0, (base + 5 - y) * 0.32), brush);
        mass(plan, cx, cz, base - 9, base, y -> r + Math.max(0, (base + 5 - y) * 0.32), foot);
        for (int y = base + 7; y < top - 3; y += between(6, 8)) for (int[] c : ring(plan, cx, cz, r)) set(c[0], y, c[1], "polished_deepslate");
        int wall = 0, climb = inward(cx, cz) ^ 2, last = base;
        if (r >= 3.5) {
            mass(plan, cx, cz, base + 1, top - 1, y -> r - 1.7, (x, y, z) -> AIR);
            for (int y = base + 7; y < top - 4; last = y, y += 7) mass(plan, cx, cz, y, y, v -> r - 1.7, (x, h, z) -> PLANK);
            int in = climb ^ 2;
            while (get(cx + DX[climb] * (wall + 1), base + 2, cz + DZ[climb] * (wall + 1)).equals(AIR)) wall++;
            // under a pointed roof there is nothing above the last floor
            for (int y = base + 1; y <= (crown.equals("needle") ? last : top); y++) set(cx + DX[climb] * wall, y, cz + DZ[climb] * wall, "ladder facing=" + SIDES[in]);
            ways.add(new Way(cx, cz, base, climb, in));
            for (int y = base + 4; y < top - 3; y += 6) for (int d = 0; d < 4; d++) if (d != climb && !(d == in && y < base + 6)) slit(cx, y, cz, d);
        }
        crown(plan, cx, cz, top, r, crown, brush);
        if (r >= 3.5 && !crown.equals("needle")) {                                                           // out through the lid, onto the fighting deck
            int x = cx + DX[climb] * wall, z = cz + DZ[climb] * wall;
            for (int y = top - 1; y <= top; y++) set(x, y, z, "ladder facing=" + SIDES[climb ^ 2]);
            for (int y = top + 1; y <= top + 3; y++) set(x, y, z, AIR);
        }
    }

    /** Cuts an arrow slit from the inside out, with cold light behind the bars. */
    private void slit(int x, int y, int z, int d) {
        for (int k = 1; k < 16; k++) {
            int px = x + DX[d] * k, pz = z + DZ[d] * k;
            if (!untouched(px, y, pz)) continue;
            int bx = px - DX[d], bz = pz - DZ[d];
            if (!full(cell(bx, y, bz)) && turn == 0) return;
            for (int h = 0; h < 2; h++) {
                if (untouched(bx, y + h, bz)) continue;
                set(bx, y + h, bz, "iron_bars");
                set(bx - DX[d], y + h, bz - DZ[d], GLOW);
            }
            return;
        }
    }

    private void crown(Plan plan, int cx, int cz, int top, double r, String crown, Brush brush) {
        if (crown.equals("none")) return;
        mass(plan, cx, cz, top - 1, top - 1, y -> r + 0.6, dark);
        mass(plan, cx, cz, top, top, y -> r + 1.3, dark);
        if (crown.equals("needle")) {
            mass(plan, cx, cz, top + 1, top + 2, y -> r + 0.4, brush);
            int h = (int) (r * 3.1) + between(3, 8);
            spire(plan, cx, cz, r + 2.2, top + 3, h, 1.45, roof);
            spike(cx, top + 4 + h, cz, 5);
            for (int d = 0; d < 4; d++) if (chance(0.4)) banner(cx, top - 3, cz, d, (int) Math.ceil(r + 3));
            return;
        }
        for (int[] c : ring(plan, cx, cz, r + 1.3)) {
            double a = Math.atan2(c[1] - cz, c[0] - cx);
            int h = 1 + (Math.sin(a * 5 + salt) > -0.2 ? 1 : 0) + (int) (Math.pow(noise(a * 9, r, 2, salt + cx), 2) * 6);
            for (int y = 1; y <= h; y++) set(c[0], top + y, c[1], dark.at(c[0], top + y, c[1]));
            if (h > 1 && chance(0.6)) spike(c[0], top + h + 1, c[1], between(1, 3));
        }
        mass(plan, cx, cz, top + 1, top + 4, y -> r - 0.2, (x, y, z) -> AIR);
        mark(cx, top + 1, cz, "spawn_frost_pillager", N);
    }

    /** Tears the top off everything within reach, along a slope. */
    private void ruin(int cx, int cz, int reach, int height) {
        double a = rng.nextDouble() * Math.PI * 2, sx = Math.cos(a), sz = Math.sin(a);
        for (int x = cx - reach; x <= cx + reach; x++) for (int z = cz - reach; z <= cz + reach; z++) {
            int cut = (int) (height + ((x - cx) * sx + (z - cz) * sz) * 0.9 + noise(x, z, 2.2, salt + 8) * 6);
            for (int y = cut; y <= UP; y++) erase(x, y, z);
        }
    }

    private Brush besideLadders(String spec) { return (x, y, z) -> get(x, y, z).startsWith("ladder") ? null : spec; }

    // ---- gate and bridge ----

    private void drawGate(List<int[]> decks) {
        int z = gateZ;
        int left = between(21, 26), right = left - between(3, 6);
        if (chance(0.5)) { int swap = left; left = right; right = swap; }
        // The wall that carries the arch.
        fill(-gateX, -9, z - 1, gateX, 9, z + 2, (x, y, k) -> y < 1 ? foot.at(x, y, k) : stone.at(x, y, k));
        fill(-2, 1, z - 3, 2, 5, z + 4, AIR);
        fill(-1, 6, z - 3, 1, 6, z + 4, AIR);
        fill(-2, 0, z - 3, 2, 0, z + 4, (x, y, k) -> chance(0.7) ? "polished_deepslate" : "cobbled_deepslate");
        fill(-2, 5, z + 1, 2, 5, z + 1, "iron_bars");
        fill(-1, 4, z + 1, 1, 6, z + 1, "iron_bars");
        for (int x = -2; x <= 2; x += 4) fill(x, 1, z - 1, x, 3, z - 1, "spruce_fence");
        switch (gate) {
            case TIMBER -> {
                decks.addFirst(new int[]{gateX, timberTower(gateX, z, 0, 4, right, "beacon", 2), z});
                decks.addLast(new int[]{-gateX, timberTower(-gateX, z, 0, 4, left, "ballista", 2), z});
                // all of it round the ladders of the two towers
                fill(-5, 10, z - 3, 5, 10, z + 3, besideLadders(PLANK));
                for (int k : new int[]{-3, 3}) fill(-6, 10, z + k, 6, 10, z + k, besideLadders(XLOG));
                for (int x = -6; x <= 6; x += 4) fill(x, 9, z - 3, x, 9, z + 3, besideLadders(ZLOG));
                for (int x = -4; x <= 4; x++) {
                    boolean merlon = x % 2 == 0;
                    set(x, 11, z - 3, merlon ? dark.at(x, 11, z) : "spruce_fence");
                    if (merlon) { set(x, 12, z - 3, chance(0.5) ? "cobbled_deepslate" : POST); set(x, 13, z - 3, "pointed_dripstone vertical_direction=up"); set(x, 14, z - 3, "pointed_dripstone vertical_direction=up"); }
                }
                for (int x : new int[]{-3, 3}) { fill(x, 6, z - 3, x, 9, z - 3, CHAIN); set(x, 5, z - 3, LANTERN); plate(x, 10, z - 3, 0); }
                mark(0, 10, z - 4, BANNER, N);
                mark(-3, 11, z, "spawn_frost_pillager", N);
            }
            case JAWS -> {
                stoneTower(Plan.OCTAGON, gateX + 2, z + 1, 0, 5, right, "jagged", stone);
                stoneTower(Plan.OCTAGON, -gateX - 2, z + 1, 0, 5.3, left + 3, "needle", stone);
                decks.addFirst(new int[]{gateX + 2, right, z + 1});
                decks.addLast(new int[]{-gateX - 2, left + 3, z + 1, 0});
                skull(0, 1, z - 14, 1.0, false);
            }
            case CLAWS -> {
                stoneTower(Plan.SQUARE, gateX, z + 1, 0, 4.4, right - 4, "jagged", dark);
                stoneTower(Plan.SQUARE, -gateX, z + 1, 0, 4.4, left - 6, "jagged", dark);
                decks.addFirst(new int[]{gateX, right - 4, z + 1});
                decks.addLast(new int[]{-gateX, left - 6, z + 1});
                for (int s = -1; s <= 1; s += 2) {
                    Brush claw = (x, y, k) -> y > 27 ? ice.at(x, y, k) : dark.at(x, y, k);
                    curve(3.4, 0.5, claw, new double[]{s * 7, 0, z - 2}, new double[]{s * 13, 13, z - 4}, new double[]{s * 12, 25, z - 7}, new double[]{s * 4, 34, z - 11});
                    curve(2.2, 0.4, claw, new double[]{s * 12, 0, z - 1}, new double[]{s * 19, 9, z - 4}, new double[]{s * 18, 17, z - 8}, new double[]{s * 12, 23, z - 12});
                }
                for (int x = -6; x <= 6; x++) {
                    fill(x, 10, z - 1, x, 11 + (6 - Math.abs(x)) / 2, z + 2, dark);
                    if (x % 2 == 0) spike(x, 12 + (6 - Math.abs(x)) / 2, z - 1, between(2, 5));
                }
                mask(0, 14, z - 2);
            }
        }
        // The passage stays clear whatever the towers did around it.
        fill(-2, 1, z - 3, 2, 4, z, AIR);
        fill(-2, 1, z + 2, 2, 4, z + 6, AIR);
        mark(0, 1, z + 4, "spawn_frost_brute_gatekeeper", N);
    }

    /** The raiders' sign: a bone mask with cold eyes. */
    private void mask(int cx, int top, int z) {
        String[] rows = {" ##### ", "#######", "#..#..#", "#..#..#", "### ###", " ##### ", " # # # "};
        for (int j = 0; j < rows.length; j++) for (int i = 0; i < 7; i++) {
            char c = rows[j].charAt(i);
            if (c != ' ') set(cx + i - 3, top - j, z, c == '#' ? "bone_block axis=y" : GLOW);
        }
    }

    /** The skull of something that should have stayed under the ice. Its jaws open to the north from {@code front}. */
    private void skull(int cx, int base, int front, double k, boolean closed) {
        int back = (int) Math.round(18 * k);
        for (int x = (int) (-11 * k); x <= 11 * k; x++) for (int w = 0; w <= back + 4; w++) for (int y = 0; y <= 20 * k; y++) {
            double u = x / k, v = y / k, d = w / k;
            double a = Math.abs(u);
            boolean brain = sq(u / (8.4 - Math.max(0, v - 13) * 0.35)) + sq((v - 12.5) / 6.6) + sq((d - 15) / 7) <= 1;
            double half = d < 3 ? 3.1 : 2.7 + (d - 3) * 0.36, lid = 9.2 + d * 0.42;
            boolean snout = d <= 15 && a <= half && v >= 6.6 && v <= lid - Math.max(0, a - half + 2.2) * 0.9;
            boolean brow = d > 6 && d < 13 && a > 2 && a < 8.6 - (d - 6) * 0.1 && Math.abs(v - 14.2 - a * 0.22) < 1.2;
            boolean cheek = d > 10 && d < 19 && Math.abs(a - 7.2) < 1.3 && Math.abs(v - 7.5 + (d - 14) * 0.3) < 1.7;
            boolean eye = d > 5.5 && d < 13 && sq((a - 5.2) / 2.5) + sq((v - 11.6) / 2.2) < 1;
            boolean nose = d < 4 && Math.abs(a - 1.5 - d * 0.1) < 0.9 && v > 8.4 + d * 0.3;
            boolean mouth = v < 6.6 && a < 5.2;
            boolean jaw = !closed && v <= 1.6 && d > 0.5 && d < 17 && Math.abs(a - (3.5 + d * 0.19)) < 1.25;
            boolean solid = (brain || snout || brow || cheek) && !(eye && !brow) && !nose && !mouth;
            if (solid || jaw) set(cx + x, base + y - 1, front + w, bone.at(x, y, w));
            else if ((brain || snout) && eye) set(cx + x, base + y - 1, front + w,
                    d > 11.6 ? sq((a - 5) / 1.2) + sq(v - 11.4) < 1.2 ? GLOW : "polished_blackstone" : AIR);
        }
        for (int s = -1; s <= 1; s += 2) {
            // Fangs along both jaws.
            for (int i = 0; i < 6; i++) {
                double d = 1 + i * 2.1;
                int x = cx + (int) Math.round(s * (3.1 + d * 0.27) * k), z = front + (int) Math.round(d * k), length = i == 1 ? 4 : i % 2 == 0 ? 2 : 3;
                for (int in = 0; in <= 1; in++) soft(x - s * in, base + (int) Math.round(5 * k) + 1, z, "bone_block axis=y");                   // the gum it sits in
                for (int j = 0; j < length * k; j++) set(x, base + (int) Math.round(5 * k) - j, z, j < length * k - 2 ? "bone_block axis=y" : "pointed_dripstone vertical_direction=down");
                if (!closed && i > 0) for (int j = 0; j < 2; j++) soft(cx + (int) Math.round(s * (3.7 + d * 0.16) * k), base + 1 + j, z, "pointed_dripstone vertical_direction=up");
            }
            curve(2.3 * k, 0.6, (x, y, z) -> y % 5 == 0 ? "deepslate_tiles" : "bone_block axis=y",
                    at(cx + s * 6 * k, base + 15 * k, front + 14 * k), at(cx + s * 10.5 * k, base + 20 * k, front + 18 * k),
                    at(cx + s * 12 * k, base + 28 * k, front + 14 * k), at(cx + s * 9 * k, base + 36 * k, front + 5 * k));
            curve(1.2 * k, 0.4, bone, at(cx + s * 7.5 * k, base + 10 * k, front + 14 * k), at(cx + s * 11.5 * k, base + 9 * k, front + 11 * k), at(cx + s * 12.5 * k, base + 13 * k, front + 5 * k));
        }
    }

    private static double sq(double v) { return v * v; }

    private static double[] at(double x, double y, double z) { return new double[]{x, y, z}; }

    private void drawBridge() {
        int from = gateZ - 3, to = from - bridge;
        for (int z = from; z >= to; z--) {
            for (int x = -2; x <= 2; x++) {
                boolean lost = chance(0.05) && z < from - 2 && z > to + 2;
                set(x, 0, z, lost ? "spruce_slab type=top" : chance(0.12) ? "stripped_spruce_log axis=x" : PLANK);
            }
            boolean post = Math.floorMod(from - z, 5) == 1;
            for (int s = -1; s <= 1; s += 2) {
                fill(s * 3, -1, z, s * 3, 0, z, ZLOG);
                if (post) {
                    fill(s * 3, -2, z, s * 3, 1, z, POST);
                    leg(s * 3, z, POST);
                    set(s * 3, 2, z, "cobbled_deepslate");
                    set(s * 3, 1, z, dark.at(s * 3, 1, z));
                    spike(s * 3, 3, z, between(2, 3));
                    plate(s * 3, 0, z, s > 0 ? 1 : 3);
                    plate(s * 3, -2, z, s > 0 ? 1 : 3);
                } else set(s * 3, 1, z, "spruce_fence");
            }
            if (post) {
                fill(-2, -2, z, 2, -2, z, XLOG);
                set(-2, -3, z, "spruce_stairs half=top facing=west");
                set(2, -3, z, "spruce_stairs half=top facing=east");
            }
        }
        fill(-3, -6, to - 1, 3, 0, to - 1, foot);
        for (int s = -1; s <= 1; s += 2) {
            fill(s * 3, 1, to - 1, s * 3, 3, to - 1, stone);
            set(s * 3, 4, to - 1, "soul_lantern");
        }
        for (int s : new int[]{from - 5, to + 5}) mark(s == from - 5 ? -1 : 1, 1, s, "spawn_ice_walker", N);
    }

    /** What the raiders leave along the road for visitors to look at. */
    private void approach() {
        int from = gateZ - 3, to = from - bridge;
        if (gate == Gate.TIMBER && chance(0.6)) {
            // The road runs through the ribcage of the beast.
            int pairs = between(3, 4);
            for (int i = 0; i < pairs; i++) {
                int z = from - 4 - i * 6;
                double w = 7 + 2 * Math.sin(Math.PI * (i + 1) / (pairs + 1)), h = 9 + 5 * Math.sin(Math.PI * (i + 1) / (pairs + 1));
                for (int s = -1; s <= 1; s += 2) curve(1.1, 0.4, bone, at(s * (w - 1), -9, z), at(s * (w + 1), 0, z - 1), at(s * w, h * 0.7, z - 1), at(s * (1.5 + i % 2), h + 2, z - 3));
            }
        } else {
            for (int s = -1; s <= 1; s += 2) shard(s * between(13, 18), -9, to + between(4, 12), s * between(18, 25), between(4, 14), to - between(0, 5), between(2, 4), deepIce, ice);
        }
        for (int k = 3; k < 14; k += 4) for (int s = -1; s <= 1; s += 2) pike(s * 4, -k, to - k, 3);
        for (Site a : ring) if (chance(0.5)) {
            double r = Math.hypot(a.x, a.z), k = (r + 11) / r;
            int x = (int) (a.x * k), z = (int) (a.z * k);
            if (z > gateZ + 4) shard(x, a.base - 13, z, x + a.x * 0.2, a.base + between(-3, 7), z + a.z * 0.2, between(2, 3), deepIce, ice);
        }
    }

    private void pike(int x, int y, int z, int height) {
        for (int i = -2; i <= height; i++) set(x, y + i, z, "spruce_fence");
        set(x, y + height + 1, z, "skeleton_skull rotation=" + rng.nextInt(16));
    }

    private void ropeBridge(int x1, int y1, int z1, int x2, int y2, int z2) {
        double dx = x2 - x1, dz = z2 - z1, length = Math.hypot(dx, dz);
        for (int x = Math.min(x1, x2) - 2; x <= Math.max(x1, x2) + 2; x++) for (int z = Math.min(z1, z2) - 2; z <= Math.max(z1, z2) + 2; z++) {
            double t = ((x - x1) * dx + (z - z1) * dz) / (length * length), s = Math.abs((x - x1) * dz - (z - z1) * dx) / length;
            if (t < 0 || t > 1 || s > 1.9) continue;
            double y = y1 + (y2 - y1) * t - 5 * 4 * t * (1 - t) * Math.min(1, length / 30);
            int h = (int) Math.floor(y);
            if (s < 1.2 && t * length > 2.5 && (1 - t) * length > 2.5) for (int up = 1; up <= 3; up++) if (!untouched(x, h + up, z)) set(x, h + up, z, AIR);     // through the parapet
            if (!untouched(x, h, z)) continue;
            if (s < 1.2) set(x, h, z, "spruce_slab type=" + (y - h > 0.5 ? "top" : "bottom"));
            else if (untouched(x, h + 1, z)) { set(x, h, z, "spruce_fence"); set(x, h + 1, z, "spruce_fence"); }
        }
    }

    // ---- keeps ----

    private void battered(int half, int top, Brush brush) {
        mass(Plan.SQUARE, 0, 0, -9, top, y -> half + Math.max(0, (6 - y) * 0.45), (x, y, z) -> y < 1 ? foot.at(x, y, z) : brush.at(x, y, z));
    }

    /** A half-timbered gallery hung on the wall of a keep. */
    private void hoarding(int d, int wall, int y, int half) {
        int px = DZ[d] == 0 ? 0 : 1, pz = 1 - px;
        for (int i = -half; i <= half; i++) for (int k = 1; k <= 3; k++) {
            int x = DX[d] * (wall + k) + px * i, z = DZ[d] * (wall + k) + pz * i;
            boolean end = Math.abs(i) == half, face = k == 3;
            if (k < 3) set(x, y - 3 + k, z, "spruce_stairs half=top facing=" + SIDES[d ^ 2]);
            set(x, y, z, px == 1 ? XLOG : ZLOG);
            for (int h = 1; h <= 4; h++) set(x, y + h, z, !face && !end ? AIR : i % 3 == 0 && face || end && face ? POST : h == 3 && face ? "spruce_fence" : PLANK);
            set(x, y + 5 + (3 - k), z, "deepslate_tile_stairs facing=" + SIDES[d ^ 2]);
            if (k < 3) fill(x, y + 5, z, x, y + 4 + (3 - k), z, "deepslate_tiles");
        }
        mark(DX[d] * (wall + 4), y + 1, DZ[d] * (wall + 4), BANNER, SIDES[d]);
    }

    private void crownKeep() {
        battered(10, 25, stone);
        for (int d = 0; d < 4; d++) for (int i : new int[]{-7, 7}) {
            // Stepped buttresses.
            for (int k = 1; k <= 4; k++) {
                int x = DX[d] * (10 + k) + (DZ[d] == 0 ? 0 : i), z = DZ[d] * (10 + k) + (DZ[d] == 0 ? i : 0);
                fill(x, -9, z, x, 20 - k * 4, z, dark);
                spike(x, 21 - k * 4, z, k == 1 ? 3 : 1);
            }
        }
        hoarding(1 + 2 * rng.nextInt(2), 10, 15, 6);
        if (chance(0.6)) hoarding(2, 10, 17, 5);
        crown(Plan.SQUARE, 0, 0, 25, 10, "jagged", stone);
        int ox = chance(0.5) ? 3 : -3, oz = 3, high = between(41, 47);
        mass(Plan.SQUARE, ox, oz, 24, high, y -> 6, dark);
        mass(Plan.SQUARE, ox, oz, 27, high - 1, y -> 4, (x, y, z) -> AIR);
        for (int d = 0; d < 4; d++) for (int y = 30; y < high - 4; y += 6) slit(ox, y, oz, d);
        crown(Plan.SQUARE, ox, oz, high, 6, "jagged", dark);
        upper = new int[]{ox, oz, high};
        for (int k = 0; k < 4; k++) {
            int x = ox + (k % 2 == 0 ? 7 : -7), z = oz + (k < 2 ? 7 : -7), h = between(5, 11);
            mass(Plan.SQUARE, x, z, high - 4, high + h, y -> 1.0, dark);
            spike(x, high + h + 1, z, 4);
            fill(x, high - 7, z, x, high - 5, z, dark);
        }
        for (int d = 0; d < 4; d++) banner(ox, high - 3, oz, d, 9);
        bartizan(-ox * 3 - Integer.signum(-ox), -10, 13, 3.3, between(17, 23));
        bartizan(Integer.signum(-ox) * 11, 10, 10, 3.8, between(27, 35));
    }

    /** A turret that grows out of a corner on a stone corbel. */
    private void bartizan(int cx, int cz, int y, double r, int height) {
        mass(Plan.ROUND, cx, cz, y - 5, y, v -> r * (v - y + 6) / 6.0, dark);
        mass(Plan.ROUND, cx, cz, y, y + height, v -> r, stone);
        for (int[] c : ring(Plan.ROUND, cx, cz, r)) set(c[0], y, c[1], "polished_deepslate");
        crown(Plan.ROUND, cx, cz, y + height, r, "needle", stone);
        for (int d = 0; d < 4; d++) slit(cx, y + height - 4, cz, d);
    }

    /** A round keep that a glacier has speared from below. */
    private void shardKeep() {
        mass(Plan.ROUND, 0, 0, -9, 34, y -> 13 + Math.max(0, (7 - y) * 0.4), (x, y, z) -> y < 1 ? foot.at(x, y, z) : stone.at(x, y, z));
        for (int y : new int[]{8, 16, 24}) for (int[] c : ring(Plan.ROUND, 0, 0, 13)) set(c[0], y, c[1], y == 16 ? "chiseled_deepslate" : "polished_deepslate");
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * (i + 0.5) / 4;
            int x = (int) Math.round(Math.cos(a) * 14.4), z = (int) Math.round(Math.sin(a) * 14.4);
            mass(Plan.SQUARE, x, z, -9, 22, y -> y > 15 ? 0.6 : 1, dark);
            spike(x, 23, z, between(4, 6));
        }
        double lean = rng.nextDouble() * Math.PI * 2, lx = Math.cos(lean), lz = Math.sin(lean);
        mass(Plan.ROUND, -lx * 3, -lz * 3, 30, 46, y -> 8, dark);
        // Break the drum open on the side the ice came out of.
        for (int x = -18; x <= 18; x++) for (int z = -18; z <= 18; z++) {
            int cut = (int) (37 - (x * lx + z * lz) * 1.15 + noise(x, z, 3, salt + 6) * 9);
            for (int y = Math.max(24, cut); y < 60; y++) if (y > cut + 1 || chance(0.6)) erase(x, y, z);
        }
        int tall = between(56, 66);
        shard(lx * 3, 18, lz * 3, lx * 13, tall, lz * 13, 6.6, deepIce, ice);
        for (int i = 0; i < 6; i++) {
            double a = lean + (rng.nextDouble() - 0.5) * 3.4, r = 6 + rng.nextDouble() * 5, reach = 10 + rng.nextDouble() * 12;
            shard(Math.cos(a) * r, 21, Math.sin(a) * r, Math.cos(a) * (r + reach), 30 + rng.nextInt(20), Math.sin(a) * (r + reach), 2 + rng.nextDouble() * 1.8, deepIce, ice);
        }
        for (int i = 0; i < 4; i++) {
            double a = lean + (i - 1.5) * 0.55;
            shard(Math.cos(a) * 14, -8, Math.sin(a) * 14, Math.cos(a) * 21, between(8, 20), Math.sin(a) * 21, 2.6, deepIce, ice);
        }
        // Pieces of the wall still hang around the wound on their chains.
        for (int i = 0; i < 5; i++) {
            double a = lean + (rng.nextDouble() - 0.5) * 2.6;
            int x = (int) (Math.cos(a) * between(17, 21)), z = (int) (Math.sin(a) * between(17, 21)), y = between(33, 46);
            mass(Plan.ROUND, x, z, y, y + 3, v -> 1.4 + (v - y) * 0.5, dark);
            chain(x, y + 2, z, (int) (lx * 8), y + 4, (int) (lz * 8), 2, null);
        }
        stoneTower(Plan.ROUND, (int) (-lx * 12), (int) (-lz * 12), 0, 4.2, between(44, 50), "needle", dark);
    }

    /** The great hall: a roof like an overturned longship with the beast's bones laid over it. */
    private void skullHall() {
        battered(10, 22, stone);
        int front = -13, back = 17, eaves = 13, ridge = 40;
        fill(-10, -9, front + 2, 10, 14, back - 2, (x, y, z) -> y < 1 ? foot.at(x, y, z) : stone.at(x, y, z));
        for (int z = front; z <= back; z++) {
            double along = Math.abs(z - 2) / 15.0, rise = Math.pow(along, 3) * 7;       // the ridge sweeps up at both ends
            int top = (int) Math.round(ridge + rise);
            for (int y = eaves - 3; y <= top; y++) {
                double t = (y - eaves + 3) / (double) (top - eaves + 3), half = 15.5 * Math.pow(1 - t, 1.35) + 0.5;
                for (int x = (int) -half; x <= half; x++) {
                    boolean skin = Math.abs(x) > half - 1.7 || y > top - 3;
                    if (skin) set(x, y, z, (z - front) % 5 == 0 ? "dark_oak_log axis=y" : roof.at(x, y, z));
                    else if (y > 14) set(x, y, z, z < front + 2 || z > back - 2 ? null : Math.abs(z - 2) > 12 ? PLANK : PLANK);
                }
            }
        }
        for (int s : new int[]{front, back}) for (int k = -1; k <= 1; k += 2) {
            // Crossed dragon-head beams over the gables.
            int dir = s == front ? -1 : 1;
            curve(1.3, 0.5, (x, y, z) -> "dark_oak_log axis=y", at(k * 9, 24, s), at(k * 1, 44, s + dir), at(-k * 6, 53, s + dir * 3), at(-k * 5, 58, s + dir * 8));
        }
        for (int i = 0; i < 5; i++) {
            int z = front + 6 + i * 5;
            double w = 1 - Math.abs(i - 2) * 0.12;
            for (int s = -1; s <= 1; s += 2) curve(1.2, 0.5, bone, at(0, 42 + Math.abs(i - 2), z), at(s * 9 * w, 40, z + 1), at(s * 15 * w, 27, z + 1), at(s * 16 * w, 14, z), at(s * 12 * w, 6, z - 1));
        }
        curve(1.5, 1.5, bone, at(0, 47, front + 1), at(0, 42, front + 8), at(0, 41, 2), at(0, 43, back - 6), at(0, 49, back + 2));
        skull(0, 16, front - 15, 0.95, true);
        int side = chance(0.5) ? 1 : -1;
        stoneTower(Plan.ROUND, side * 12, back - 1, 0, 5.4, between(46, 54), "needle", dark);
        stoneTower(Plan.SQUARE, -side * 13, back - 5, 0, 4, between(26, 32), "jagged", stone);
    }

    /** Two thin towers of unequal height, joined high above the yard. */
    private void twinSpires() {
        battered(11, 23, stone);
        crown(Plan.SQUARE, 0, 0, 23, 11, "jagged", stone);
        int side = chance(0.5) ? 1 : -1, tall = between(50, 57), low = between(34, 40);
        int ax = side * 8, az = 5, bx = -side * 9, bz = -3;
        mass(Plan.OCTAGON, ax, az, 22, tall, y -> 5.6 - (y - 22) * 0.03, dark);
        mass(Plan.OCTAGON, bx, bz, 22, low, y -> 4.6, stone);
        for (int y = 28; y < tall; y += 7) for (int[] c : ring(Plan.OCTAGON, ax, az, 6)) if (chance(0.9)) set(c[0], y, c[1], "polished_deepslate");
        for (int d = 0; d < 4; d++) {
            for (int y = 26; y < tall - 4; y += 7) slit(ax, y, az, d);
            for (int y = 26; y < low - 3; y += 6) slit(bx, y, bz, d);
        }
        crown(Plan.OCTAGON, ax, az, tall, 5.4, "needle", dark);
        crown(Plan.OCTAGON, bx, bz, low, 4.6, "needle", stone);
        for (int i = 0; i < 5; i++) {
            // Thorns around the taller tower.
            double a = i * Math.PI * 2 / 5 + 0.4;
            curve(1.5, 0.4, dark, at(ax + Math.cos(a) * 5, tall - 9, az + Math.sin(a) * 5), at(ax + Math.cos(a) * 9, tall - 5, az + Math.sin(a) * 9),
                    at(ax + Math.cos(a) * 9.5, tall + 4, az + Math.sin(a) * 9.5));
        }
        // The bridge between them, and a second one that fell.
        int y = low - 7;
        for (int i = 0; i <= 40; i++) {
            double t = i / 40.0, x = ax + (bx - ax) * t, z = az + (bz - az) * t;
            int arch = (int) (3 * (1 - 4 * (t - 0.5) * (t - 0.5)));
            fill((int) Math.round(x), y - 2 + arch, (int) Math.round(z) - 1, (int) Math.round(x), y + 1, (int) Math.round(z) + 1, dark);
            if (i % 6 == 0) for (int k = -1; k <= 1; k += 2) spike((int) Math.round(x), y + 2, (int) Math.round(z) + k, 2);
        }
        for (int s = -1; s <= 1; s += 2) for (int z = -7; z <= 7; z += 7) {
            // Flying buttresses with a pinnacle each.
            mass(Plan.SQUARE, s * 17, z, -9, 14, v -> v > 8 ? 0.6 : 1, stone);
            spire(Plan.SQUARE, s * 17, z, 1.6, 15, 6, 1, dark);
            curve(1.0, 1.0, dark, at(s * 17, 12, z), at(s * 14, 17, z), at(s * 11, 19, z));
        }
        bartizan(side * -11, 11, 14, 3.2, between(12, 16));
        bartizan(side * 11, -11, 12, 3.0, between(10, 14));
    }

    /** Storey on stolen storey, each set down a little crooked. */
    private void stackedKeep() {
        battered(11, 9, stone);
        int[] halves = {11, 10, 11, 8, 9, 6, 7, 5};
        int y = 9, ox = 0, oz = 0, n = between(6, 8);
        for (int i = 0; i < n; i++) {
            int half = halves[i], h = i < 3 ? 6 : between(5, 7);
            if (i > 2) { ox += pick("a", "b").equals("a") ? -2 : 2; oz += between(-1, 2); }
            final int cx = ox, cz = oz, from = y;
            fill(cx - half, from, cz - half, cx + half, from + h, cz + half, i % 3 == 2 ? stone : (x, v, z) -> Math.floorMod(x + z, 3) == 0 ? "stripped_spruce_log axis=y" : PLANK);
            for (int k = 0; k < 4; k++) fill(cx + (k % 2 == 0 ? half : -half), from, cz + (k < 2 ? half : -half), cx + (k % 2 == 0 ? half : -half), from + h, cz + (k < 2 ? half : -half), POST);
            for (int[] c : ring(Plan.SQUARE, cx, cz, half)) {
                boolean alongX = Math.abs(c[1] - cz) == half;
                set(c[0], from, c[1], alongX ? XLOG : ZLOG);
                set(c[0], from + h, c[1], alongX ? XLOG : ZLOG);
                if (Math.floorMod(alongX ? c[0] : c[1], 4) == 0) fill(c[0], from + 1, c[1], c[0], from + h - 1, c[1], POST);
            }
            // Eaves: a ragged skirt of slate around every second floor.
            if (i % 2 == 1 || i == n - 1) for (int k = 0; k < 4; k++) {
                int r = half + 4 - k, v = from + h - 1 + k;
                for (int[] c : ring(Plan.SQUARE, cx, cz, r)) {
                    int dx = c[0] - cx, dz = c[1] - cz;
                    String face = Math.abs(dx) >= Math.abs(dz) ? (dx > 0 ? W : E) : (dz > 0 ? N : S);
                    if (k > 0 || chance(0.85)) set(c[0], v, c[1], Math.abs(dx) == r && Math.abs(dz) == r ? "deepslate_tiles" : "deepslate_tile_stairs facing=" + face);
                    if (k == 0 && Math.abs(dx) == r && Math.abs(dz) == r) spike(c[0], v + 1, c[1], 3);
                }
            }
            for (int d = 0; d < 4; d++) {
                if (chance(0.6)) mark(cx + DX[d] * (half + 1), from + h - 2, cz + DZ[d] * (half + 1), BANNER, SIDES[d]);
                else if (from > 20 && chance(0.6)) slit(cx, from + 2, cz, d);
                if (chance(0.45)) {
                    // A crane arm with a cage or a lantern.
                    int a = between(-half + 1, half - 1), len = between(3, 6), v = from + h;
                    int px = DZ[d] == 0 ? 0 : a, pz = DZ[d] == 0 ? a : 0;
                    for (int k = 1; k <= len; k++) set(cx + px + DX[d] * (half + k), v, cz + pz + DZ[d] * (half + k), DZ[d] == 0 ? XLOG : ZLOG);
                    int ex = cx + px + DX[d] * (half + len), ez = cz + pz + DZ[d] * (half + len), drop = between(2, 6);
                    fill(ex, v - drop, ez, ex, v - 1, ez, CHAIN);
                    if (chance(0.5)) cage(ex, v - drop - 1, ez); else set(ex, v - drop - 1, ez, LANTERN);
                }
            }
            y += h;
        }
        deck(ox, oz, y + 1, halves[n - 1], 2, "ballista");
        bartizan(-12, 12, 9, 3.4, between(24, 32));
        stoneTower(Plan.OCTAGON, 13, 9, 0, 4.4, between(30, 38), "jagged", stone);
    }

    private void cage(int x, int top, int z) {
        fill(x - 1, top, z - 1, x + 1, top, z + 1, "polished_blackstone");
        fill(x - 1, top - 3, z - 1, x + 1, top - 1, z + 1, "iron_bars");
        fill(x - 1, top - 4, z - 1, x + 1, top - 4, z + 1, "polished_blackstone");
        fill(x, top - 3, z, x, top - 1, z, AIR);
        set(x, top - 3, z, "skeleton_skull rotation=" + rng.nextInt(16));
    }

    // ---- inside the keep ----

    private void rooms() {
        int[] floors = {0, 8, 15, 22};
        for (int i = 0; i < 3; i++) {
            fill(-8, floors[i] + 1, -8, 8, floors[i + 1] - 1, 8, AIR);
            fill(-8, floors[i], -8, 8, floors[i], 8, i == 0 ? (x, y, z) -> chance(0.6) ? "polished_deepslate" : "deepslate_tiles" : (x, y, z) -> PLANK);
            if (i > 0) for (int k = -8; k <= 8; k += 4) fill(-8, floors[i] - 1, k, 8, floors[i] - 1, k, XLOG);
        }
        for (int x = -6; x <= 6; x += 12) for (int z = -6; z <= 6; z += 12) {
            fill(x, 1, z, x, 21, z, POST);
            for (int y : new int[]{1, 7, 9, 14, 16}) set(x, y, z, "chiseled_deepslate");
        }
        for (int i = 0; i < 8; i++) step(7, 1 + i, -5 + i, S);
        for (int i = 0; i < 7; i++) step(-8, 9 + i, 5 - i, N);
        // Doorway: cut through whatever stands between the hall and the yard.
        int z = -9;
        while (z > -26 && !(untouched(0, 2, z) && untouched(2, 4, z) && untouched(-2, 4, z))) z--;
        fill(-2, 1, z + 1, 2, 4, -9, AIR);
        fill(-1, 5, z + 1, 1, 6, -9, AIR);
        fill(-2, 0, z + 1, 2, 0, -9, "polished_deepslate");
        fill(-1, 5, -10, 1, 6, -10, "iron_bars");
        for (int s = -1; s <= 1; s += 2) {
            fill(s * 3, 1, z + 1, s * 3, 6, z + 1, "chiseled_deepslate");
            set(s * 3, 7, z + 1, "polished_deepslate");
            set(s * 3, 5, z, "polished_deepslate");
            set(s * 3, 4, z, LANTERN);
            fill(s * 2, 1, z - 1, s * 2, 4, z - 1, AIR);
        }
        fill(-2, 7, z + 1, 2, 7, z + 1, "polished_deepslate");
        for (int y : new int[]{3, 11, 18}) for (int d = 1; d < 4; d++) slit(0, y, 0, d);
        slit(0, 11, 0, 0);
        slit(0, 18, 0, 0);

        chest(-7, 1, 7, "keep", N);
        chest(5, 1, 8, "keep", N);
        set(-8, 1, -7, "crafting_table");
        for (int k : new int[]{-7, 7}) {
            for (int x : new int[]{-3, 1}) {
                set(x, 9, k, "cyan_bed facing=west part=head");
                set(x + 1, 9, k, "cyan_bed facing=west part=foot");
            }
            set(-1, 9, k, "spruce_slab type=top");
        }
        chest(4, 9, 8, "barracks", N);
        chest(-5, 9, -8, "barracks", S);
        chest(4, 16, 8, "armory", N);
        chest(-4, 16, 8, "armory", N);
        for (int x = -2; x <= 2; x += 2) mark(x, 16, -8, "weapon_rack", S);
        set(8, 16, 6, "smithing_table");
        set(8, 16, 4, "anvil facing=north");
        furnish();
        for (int[] c : new int[][]{{0, 7, 6}, {0, 7, -6}, {3, 14, 0}, {-3, 14, 4}, {3, 21, 3}, {-3, 21, -3}}) {
            soft(c[0], c[1], c[2], CHAIN);                                                                  // where no beam runs it reaches the boards
            set(c[0], c[1] - 1, c[2], CHAIN);
            set(c[0], c[1] - 2, c[2], LANTERN);
        }
        mark(5, 1, 6, "spawn_frost_pillager", N);
        mark(0, 9, 3, "spawn_frost_pillager", N);
        stairwell();
        mark(0, 23 + 12, 0, "squall_emitter", N);
    }

    private void furnish() {
        // Hall: colours on the walls, a fire in an iron bowl, loot nobody has sorted yet.
        for (int z = -4; z <= 4; z += 8) mark(-8, 5, z, BANNER, E);
        for (int x = -4; x <= 4; x += 8) mark(x, 5, 8, BANNER, N);
        set(-7, 1, 0, "polished_blackstone");
        set(-7, 2, 0, "soul_campfire");
        for (int z = -1; z <= 1; z += 2) set(-7, 1, z, "iron_bars");
        for (int[] c : new int[][]{{8, 1, 8}, {8, 2, 8}, {7, 1, 8}, {-8, 1, 8}, {8, 1, -8}, {-6, 1, 8}}) set(c[0], c[1], c[2], pick("barrel facing=up", "spruce_planks", "hay_block axis=y"));
        for (int x = -6; x <= 6; x += 12) for (int z = -6; z <= 6; z += 12) set(x + (x < 0 ? 1 : -1), 4, z, "skeleton_wall_skull facing=" + (x < 0 ? E : W));
        // Barracks: a table with benches, one lamp, and a pelt to stand on.
        for (int x = -2; x <= 2; x++) {
            set(x, 9, 1, Math.abs(x) == 2 ? "spruce_fence" : AIR);
            set(x, 10, 1, "spruce_slab type=top");
            set(x, 9, -1, "spruce_stairs facing=north");
            set(x, 9, 2, "spruce_stairs facing=south");
        }
        set(1, 11, 1, "soul_lantern");
        for (int x = -3; x <= 3; x++) for (int z = -4; z <= -2; z++) if (chance(0.85)) set(x, 9, z, "gray_carpet");
        mark(5, 12, 8, BANNER, N);
        mark(-5, 13, 8, BANNER, N);
        // Armoury: racks on both walls, spare ice for the ballistas, a whetstone.
        for (int x = -2; x <= 2; x += 2) mark(x, 16, 8, "weapon_rack", N);
        for (int[] c : new int[][]{{-8, 16, -7}, {-8, 16, -6}, {-7, 16, -7}, {-8, 17, -7}}) set(c[0], c[1], c[2], "blue_ice");
        spike(-8, 18, -7, 2);
        set(8, 16, -7, "grindstone face=floor facing=north");
        set(8, 16, 7, "iron_block");
        set(8, 17, 7, "soul_lantern");
        for (int x = -5; x <= 5; x += 10) mark(x, 19, -8, BANNER, S);
    }

    private void step(int x, int y, int z, String facing) {
        fill(x, y + 1, z, x + 1, y + 5, z, AIR);
        fill(x, y, z, x + 1, y, z, "spruce_stairs facing=" + facing);
        if (y > 1 && y != 9) fill(x, y - 1, z, x + 1, y - 1, z, XLOG);
    }

    /** Top of the switchback that continues in the outpost_keep_shaft template. Never rotates. */
    private void stairwell() {
        int kept = turn;
        turn = 0;
        fill(-7, -6, -8, 9, -1, 8, (x, y, z) -> dark.at(x, y, z));
        for (int x = -1; x <= 1; x++) {
            for (int z = -2; z <= 3; z++) {
                int y = -2 - z;
                set(x, y, z, "deepslate_brick_stairs facing=north");
                fill(x, y + 1, z, x, y + 5, z, AIR);
            }
            for (int z = 4; z <= 6; z++) { set(x, -6, z, "polished_deepslate"); fill(x, -5, z, x, -1, z, AIR); }
        }
        for (int z = 4; z <= 6; z++) for (int x = 2; x <= 4; x++) {
            if (x == 2) set(x, -6, z, "deepslate_brick_stairs facing=west");
            fill(x, x == 2 ? -5 : -6, z, x, 1 - x, z, AIR);
        }
        for (int x = -2; x <= 2; x += 4) {
            fill(x, 0, -3, x, 0, 3, "deepslate_tiles");
            fill(x, 1, -2, x, 1, 3, "iron_bars");
            for (int z = -2; z <= 3; z += 5) { set(x, 1, z, "chiseled_deepslate"); set(x, 2, z, "soul_lantern"); }
        }
        fill(-1, 0, 4, 1, 0, 4, "deepslate_tiles");
        fill(-1, 1, 4, 1, 1, 4, "iron_bars");
        for (int y = -6; y <= -1; y++) { set(-4, y, 1, POST); set(-3, y, 1, "ladder facing=east"); }
        set(-3, 0, 1, "iron_trapdoor half=top facing=east open=false");
        set(-4, 0, 1, "iron_block");
        set(-4, 1, 1, "lever face=floor facing=east powered=false");
        set(-3, 0, 0, "chiseled_deepslate");
        set(-3, 0, 2, "chiseled_deepslate");
        turn = kept;
    }

    // ---- the yard ----

    private boolean claim(int x, int z, int r) {
        if (edge(x, z) > -5 - r || Math.hypot(x, z) < 17 + r || Math.abs(x) < 4 + r && z < 0) return false;
        for (Site s : ring) if (Math.hypot(x - s.x, z - s.z) < 7 + r) return false;
        for (Way t : ways) if (Math.hypot(x - t.x, z - t.z) < 7 + r) return false;                         // the towers of the keep
        for (double[] t : taken) if (Math.hypot(x - t[0], z - t[1]) < t[2] + r + 1) return false;
        taken.add(new double[]{x, z, r});
        return true;
    }

    private void camp() {
        int walkers = 0, tents = 0;
        for (int tries = 0; tries < 500; tries++) {
            int x = between(-46, 46), z = between(-40, 46), what = rng.nextInt(9);
            int r = what < 3 ? 4 : what == 3 ? 3 : what == 4 ? 2 : 1;
            if (what < 3 && tents > 4 || !claim(x, z, r)) continue;
            int g = floorAt(x, z);
            switch (what) {
                case 0, 1, 2 -> { tent(x, g, z, between(3, 4)); tents++; }
                case 3 -> {
                    for (int[] c : ring(Plan.ROUND, x, z, 2.4)) if (chance(0.7)) soft(c[0], floorAt(c[0], c[1]) + 1, c[1], pick("cobblestone_slab type=bottom", "cobbled_deepslate_wall", "spruce_stairs facing=north"));
                    set(x, g, z, "soul_soil");
                    set(x, g + 1, z, "soul_campfire");
                }
                case 4 -> {
                    int h = between(6, 8);
                    fill(x, g - 1, z, x, g + h, z, POST);
                    int d = rng.nextInt(4);
                    for (int k = 1; k <= 3; k++) set(x + DX[d] * k, g + h, z + DZ[d] * k, DZ[d] == 0 ? XLOG : ZLOG);
                    set(x + DX[d], g + h - 1, z + DZ[d], "spruce_stairs half=top facing=" + SIDES[d ^ 2]);
                    set(x + DX[d] * 3, g + h - 1, z + DZ[d] * 3, CHAIN);
                    cage(x + DX[d] * 3, g + h - 2, z + DZ[d] * 3);
                }
                case 5 -> { fill(x, g, z, x, g + 3, z, POST); mark(x, g + 1, z - 1, "weapon_rack", N); }
                case 6 -> shard(x, g - 2, z, x + between(-3, 3), g + between(4, 9), z + between(-3, 3), 1.5, deepIce, ice);
                default -> {
                    set(x, g + 1, z, "barrel facing=up");
                    if (chance(0.5)) set(x + 1, floorAt(x + 1, z) + 1, z, "barrel facing=north");
                }
            }
            if (walkers < 7 && chance(0.6)) {
                int wx = x + r + 1, wz = z;
                if (untouched(wx, floorAt(wx, wz) + 1, wz) && untouched(wx, floorAt(wx, wz) + 2, wz)) {
                    mark(wx, floorAt(wx, wz) + 1, wz, walkers % 4 == 3 ? "spawn_frost_pillager" : "spawn_ice_walker", N);
                    walkers++;
                }
            }
        }
        for (int s = -1; s <= 1; s += 2) mark(s * 3, floorAt(s * 3, -19) + 1, -19, "spawn_ice_walker", N);
        mark(0, 14, -21, "squall_emitter", N);
    }

    /** Hides over crossed poles. */
    private void tent(int cx, int g, int cz, int r) {
        String[] hide = pick("a", "b").equals("a") ? new String[]{"brown_wool", "brown_terracotta", "brown_wool"} : new String[]{"gray_wool", "light_gray_wool", "gray_wool"};
        int h = r + between(3, 4), door = inward(cx, cz);
        for (int y = 0; y <= h; y++) {
            double w = r * (1 - y / (h + 1.0)) + 0.3;
            for (int[] c : ring(Plan.ROUND, cx, cz, w)) set(c[0], g + y, c[1], (c[0] - cx) * (c[1] - cz) == 0 && y % 3 == 2 ? "cyan_wool" : hide[rng.nextInt(3)]);
        }
        for (int[] p : new int[][]{{1, 1}, {-1, 1}, {1, -1}}) for (int y = 0; y < 3; y++) set(cx + p[0] * (y + 1) / 2, g + h + 1 + y, cz + p[1] * (y + 1) / 2, "spruce_fence");
        for (int k = 0; k <= r + 1; k++) for (int y = 1; y <= 2; y++) erase(cx + DX[door] * k, g + y, cz + DZ[door] * k);
        soft(cx, g + 1, cz, "soul_campfire");
    }
}
