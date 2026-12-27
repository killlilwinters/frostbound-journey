package dev.frostbound.castle;

/**
 * The Aurora Light: a stack of black rock far out at sea with a striped tower on it, a pier, and the ghost ship that never left.
 *
 * <p>Seen from the front, which is north before {@link #turn}, the stairs climb from the pier in the middle to the terrace on the left and back to the tower,
 * the crag stands behind the terrace, and the ship lies to the right. Y 0 is the topmost block of water.
 */
public final class LighthouseIsle extends GhostShip {
    public static final int REACH = 76, DOWN = 40, UP = 84;
    /** The middle of the tower, its ground floor, how high a storey is, and the floor of the lamp room. */
    public static final int TX = 0, TZ = 6, FLOOR = 21, STOREY = 6, LAMP = FLOOR + 6 * STOREY;
    /** The aurora star in the lamp. */
    public static final int STAR = LAMP + 4;
    private static final int TERRACE = 15, NOTHING = -99;
    private static final int[] PIER = {-42, 5};

    private static final String POST = "spruce_log axis=y", PLANK = "spruce_planks", RAIL = "spruce_fence", LIGHT = "lantern", HUNG = "lantern hanging=true", STEPS = "stone_brick_stairs half=bottom facing=",
            BRASS = "frostbound:brass_block", COURSE = "stone_bricks";
    private static final String[] DEEP = {"deepslate", "deepslate", "cobbled_deepslate", "deepslate", "deepslate", "tuff", "deepslate"}, HIGH = {"stone", "andesite", "stone", "tuff", "stone", "andesite", "deepslate"},
            SOIL = {"dirt", "dirt", "coarse_dirt", "dirt"}, FOOT = {"stone_bricks", "stone_bricks", "polished_andesite", "stone_bricks", "andesite", "stone_bricks", "cracked_stone_bricks"},
            RED = {"cinnabar_bricks", "cinnabar_bricks", "cinnabar_bricks", "cinnabar_bricks", "cinnabar", "cinnabar_bricks", "bricks"},
            PALE = {"polished_calcite_bricks", "polished_calcite_bricks", "polished_calcite_bricks", "calcite", "polished_calcite_bricks", "polished_calcite_bricks", "polished_diorite"};

    private final long salt;
    private final int[] top = new int[(2 * REACH + 1) * (2 * REACH + 1)];
    private final boolean[] soil = new boolean[top.length];
    private final Brush foot = (x, y, z) -> patch(FOOT, x, y, z, 3.2), red = (x, y, z) -> patch(RED, x, y, z, 3), pale = (x, y, z) -> patch(PALE, x, y, z, 3);

    public LighthouseIsle(long seed) {
        super(seed, REACH, DOWN, UP);
        salt = rng.nextLong() >>> 40;
        survey();
        rock();
        cave();
        fall();
        stairs();
        pier();
        tower();
        terrace();
        yard();
        ship(SHIP_X, SHIP_Z, -2);
        gangplank(-19, -37, 3, -25, -24, 7);
        sea();
        icicles();
        shreds(3, "frostbound:spectral_sail", "frostbound:frost_rimed_sail");
        finish();
    }

    /** Stones that weather in patches, not block by block. */
    private String patch(String[] mix, int x, int y, int z, double scale) {
        double n = 0.55 * noise(x + y * 0.7, z - y * 0.6, scale, salt) + 0.35 * noise(x - y * 0.4, z + y * 0.9, scale * 0.6, salt + 1) + 0.10 * rng.nextDouble();
        return mix[Math.min(mix.length - 1, (int) (n * mix.length))];
    }

    private static double smooth(double a, double b, double v) {
        double t = Math.clamp((v - a) / (b - a), 0, 1);
        return t * t * (3 - 2 * t);
    }

    // ---- the rock ----

    /** How many blocks this place lies inside the rim of an oval, with a rim as rough as rock is. */
    private double in(double x, double z, double cx, double cz, double rx, double rz, int k) {
        double d = Math.hypot((x - cx) / rx, (z - cz) / rz);
        return (1 - d) * Math.min(rx, rz) + 4.4 * (noise(x, z, 7, salt + k) - 0.5) + 2.4 * (noise(x, z, 2.7, salt + k + 1) - 0.5);
    }

    /** A cliff: from the sea bed up to the height it carries, almost straight. */
    private static double cliff(double high, double e) {
        if (e > 1.6) return high;
        if (e > 0) return high - (1.6 - e) * 1.6;
        if (e > -2.4) return high - 2.6 + e * (high - 2.6 - 1) / 2.4;
        return 1 + (e + 2.4) * (e > -4.4 ? 3.4 : 5.5) + (e > -4.4 ? 0 : 4.2);
    }

    private void survey() {
        for (int x = -REACH; x <= REACH; x++) for (int z = -REACH; z <= REACH; z++) {
            double stack = cliff(FLOOR, in(x, z, TX - 1, TZ - 1, 18, 17, 10));
            double left = cliff(TERRACE + 1.4 * noise(x, z, 6, salt + 3), in(x, z, 22, -4, 15, 13, 20));
            double neck = cliff(TERRACE + 3, in(x, z, 13, 8, 12, 12, 30));
            // the crag: straight down on the far left, falling in steps toward the tower and toward the front
            double e = in(x, z, 27, 21, 22, 15, 40), rise = smooth(2, 40, x + 0.25 * (z - 20));
            double peak = 22 + 33 * rise - 0.9 * Math.max(0, 17 - z) - 0.35 * Math.max(0, z - 24) + 7 * (noise(x, z, 5, salt + 41) - 0.5) * (0.3 + rise) + 3 * (noise(x, z, 2.2, salt + 42) - 0.5);
            peak = Math.floor(peak / 3) * 3 + Math.min(2, (peak / 3 - Math.floor(peak / 3)) * 5);
            double crag = cliff(peak, e);
            // rocks at the water's edge in front of the terrace, and a few that stand alone
            double shelf = Math.min(6, 1 + 2.1 * in(x, z, 16, -20, 11, 6, 50) * (0.5 + noise(x, z, 3, salt + 51)));
            double teeth = -14;
            for (int[] t : new int[][]{{40, -14, 4, 9}, {-21, 14, 5, 8}, {-14, 27, 4, 6}, {47, 6, 3, 5}})
                teeth = Math.max(teeth, Math.min(t[3] - 1.6 * Math.hypot(x - t[0], z - t[1]) + 4 * noise(x, z, 2.4, salt + 60), t[3]));
            double h = Math.max(Math.max(Math.max(stack, left), Math.max(neck, crag)), Math.max(teeth, shelf > 1 ? shelf : -20));
            // under water the foot of it all spreads
            h = Math.max(h, 1 - 2.2 * Math.max(0, Math.hypot((x - 10) / 1.35, z - 4) - 24) + 4 * noise(x, z, 5, salt + 70) - 6);
            int c = column(x, z);
            top[c] = h < -DOWN ? NOTHING : (int) Math.round(h);
            soil[c] = h >= 10 && h == Math.max(Math.max(stack, left), neck) && crag < h + 1;
        }
    }

    static final int SHIP_X = -35, SHIP_Z = -17;

    private int top(int x, int z) { return inside(x, 0, z) ? top[column(x, z)] : NOTHING; }

    private int steep(int x, int z) {
        int h = top(x, z), low = h;
        for (int d = 0; d < 4; d++) low = Math.min(low, top(x + DX[d], z + DZ[d]));
        return h - low;
    }

    private void rock() {
        for (int x = -REACH; x <= REACH; x++) for (int z = -REACH; z <= REACH; z++) {
            int h = top(x, z);
            if (h == NOTHING) continue;
            boolean soft = soil[column(x, z)], flat = steep(x, z) == 0;
            for (int y = -DOWN; y <= h; y++) {
                double grey = (y - 14) / 16.0 + 1.1 * (noise(x + y * 0.6, z - y * 0.8, 6, salt + 80) - 0.5);
                String s = patch(grey > 0.2 && x > 6 && !soft ? HIGH : DEEP, x, y, z, 4.5);
                if (soft && y > h - (steep(x, z) > 2 ? 1 : 2) - (int) (2 * noise(x, z, 3, salt + 81))) s = y == h ? "grass_block snowy=true" : SOIL[rng.nextInt(SOIL.length)];
                else if (!soft && y == h && flat && h > 1) s = "snow_block";
                set(x, y, z, s);
            }
            leg(x, z, "deepslate");
            bare(x, z);
        }
        // wind and spray have been at the cliffs: they are bitten out in bands that run a little uphill
        for (int x = -REACH + 3; x <= REACH - 3; x++) for (int z = -REACH + 3; z <= REACH - 3; z++) {
            int h = top(x, z);
            if (h < 8 || soil[column(x, z)]) continue;
            int[] low = {h, h, h};
            for (int a = -3; a <= 3; a++) for (int b = -3; b <= 3; b++) {
                int far = (int) Math.round(Math.hypot(a, b));
                for (int d = Math.max(1, far); d <= 3; d++) low[d - 1] = Math.min(low[d - 1], top(x + a, z + b));
            }
            boolean gone = false;
            for (int y = Math.max(3, low[2] + 1); y <= h; y++) {
                int deep = y > low[0] ? 1 : y > low[1] ? 2 : 3;
                double n = 0.7 * noise(x * 0.5 + z * 0.5, y * 1.5 + x * 0.35 - z * 0.2, 4.5, salt + 85) + 0.3 * noise(x + y, z - y, 3, salt + 86);
                if (n > 0.46 + 0.085 * deep) { set(x, y, z, AIR); gone = true; }
                else if (gone && get(x, y, z).equals("snow_block")) set(x, y, z, "stone");
            }
            for (int y = Math.max(3, low[2] + 1); y < h; y++) if (get(x, y + 1, z).equals(AIR) && !get(x, y, z).equals(AIR) && hash(x, z, salt + y) < 0.75) set(x, y + 1, z, "snow layers=" + (1 + (int) (3 * noise(x, z, 2, salt + 87))));
        }
        // the ledges carry snow of their own
        for (int x = -REACH; x <= REACH; x++) for (int z = -REACH; z <= REACH; z++) {
            int h = top(x, z);
            if (h > 1 && !soil[column(x, z)] && steep(x, z) > 0 && !get(x, h, z).equals(AIR) && noise(x, z, 3, salt + 82) > 0.36) soft(x, h + 1, z, "snow layers=" + (1 + (int) (3 * noise(x, z, 2, salt + 83))));
        }
    }

    /** A cave at the water on the lee side. The keeper kept his boat here, and a ladder that nobody else knew of. */
    private void cave() {
        int cx = -6, cz = 19;
        for (int x = cx - 12; x <= cx + 8; x++) for (int z = cz - 7; z <= cz + 6; z++) for (int y = -3; y <= 8; y++) {
            double d = Math.pow((x - cx) / (x < cx ? 13.0 : 7.0), 2) + Math.pow((z - cz) / 5.6, 2) + Math.pow((y - 1) / 6.2, 2) + 0.35 * (noise(x + y, z - y, 3, salt + 90) - 0.5);
            if (d < 0.9) set(x, y, z, y > 0 ? AIR : "water");
        }
        for (int x = cx - 1; x <= cx + 6; x++) for (int z = cz - 3; z <= cz + 1; z++) if (get(x, 0, z).equals("water")) set(x, 1, z, z == cz + 1 || x == cx - 1 ? "spruce_log axis=" + (z == cz + 1 ? "x" : "z") : PLANK);
        set(cx, 2, cz + 1, POST);
        set(cx, 3, cz + 1, LIGHT);
        chest(cx + 4, 2, cz - 2, "lighthouse_cave", S);
        set(cx + 5, 2, cz - 2, "barrel facing=up");
        set(cx + 3, 2, cz - 2, "frostbound:hanging_fishing_net axis=x");
        // up to the cellar
        for (int y = 2; y <= 14; y++) for (int z = 14; z <= 15; z++) set(0, y, z, y <= 13 && z == 14 ? "ladder facing=south" : AIR);
        for (int z = 15; z <= 18; z++) for (int y = 2; y <= 3; y++) for (int x = -1; x <= 0; x++) if (full(cell(x, y, z))) set(x, y, z, AIR);
        for (int y = 2; y <= 13; y++) if (!full(cell(0, y, 13))) set(0, y, 13, "cobbled_deepslate");
    }

    /** What the melting snow of the crag left when it froze again. */
    private void fall() {
        int x0 = 21, z0 = 11;
        for (int x = x0 - 2; x <= x0 + 2; x++) {
            int from = NOTHING;
            for (int z = z0 + 12; z >= z0 - 6; z--) {
                int h = top(x, z), ahead = top(x, z - 1);
                if (h < TERRACE + 2 || Math.abs(x - x0) + 0.02 * h > 2.4) continue;
                if (from == NOTHING) from = h;
                for (int y = Math.max(ahead, TERRACE - 1); y <= h; y++) set(x, y, z, "packed_ice");
                if (h - ahead > 3) for (int y = ahead + 1; y < h; y++) if (chance(0.5)) soft(x, y, z - 1, "packed_ice");
            }
        }
        for (int x = x0 - 5; x <= x0 + 4; x++) for (int z = z0 - 9; z <= z0 + 2; z++) {
            double d = Math.hypot((x - x0 + 0.5) / 4.6, (z - z0 + 4) / 3.6) + 0.3 * (noise(x, z, 2.5, salt + 95) - 0.5);
            int h = top(x, z);
            if (d < 1 && Math.abs(h - TERRACE) <= 2) {
                set(x, h, z, "packed_ice");
                for (int y = h + 1; y <= h + 3; y++) if (get(x, y, z).startsWith("snow")) erase(x, y, z);
            }
        }
    }

    // ---- the way up ----

    /** One step of a stair five wide: rock under it, nothing over it. */
    private void tread(int x, int y, int z, String spec) {
        set(x, y, z, spec);
        for (int k = 1; k <= 7; k++) if (!untouched(x, y + k, z)) erase(x, y + k, z);
        for (int k = y - 1; k >= -6 && (open(x, k, z) || k > y - 3); k--) set(x, k, z, k == y - 1 ? COURSE : patch(DEEP, x, k, z, 4));
    }

    /** A post with a light on it, footed in the rock. */
    private void lamp(int x, int y, int z) {
        for (int k = y; k >= -8 && (k > y - 3 || open(x, k, z)); k--) set(x, k, z, k > y - 3 ? POST : patch(DEEP, x, k, z, 4));
        for (int k = 2; k <= 4; k++) if (!untouched(x, y + k, z)) erase(x, y + k, z);
        set(x, y + 1, z, LIGHT);
    }

    private void stairs() {
        // from the pier to the first landing
        for (int i = 0; i < 6; i++) for (int x = -2; x <= 2; x++) tread(x, 3 + i, -23 + i, STEPS + S);
        for (int x = -3; x <= 4; x++) for (int z = -17; z <= -12; z++) tread(x, 8, z, chance(0.25) ? "cracked_stone_bricks" : COURSE);
        // to the left, along the face of the cliff, up to the terrace
        for (int i = 0; i < 7; i++) for (int z = -17; z <= -13; z++) tread(5 + i, 9 + i, z, STEPS + E);
        for (int x = 12; x <= 15; x++) for (int z = -18; z <= -11; z++) tread(x, TERRACE, z, x > 13 && chance(0.5) ? "gravel" : COURSE);
        // over the terrace, and back up to the tower
        for (int z = -11; z <= -4; z++) for (int x = 13; x <= 16; x++) tread(x, TERRACE, z, hash(x, z, salt) < 0.55 ? "gravel" : hash(x, z, salt + 1) < 0.5 ? "cobblestone" : "coarse_dirt");
        for (int i = 0; i < 6; i++) for (int z = -9; z <= -5; z++) tread(12 - i, TERRACE + 1 + i, z, STEPS + W);
        for (int x = -7; x <= 6; x++) for (int z = -10; z <= -3; z++) {
            if (x < -4 && z < -8 || Math.hypot(x, (z + 3) * 1.1) > 8.8) continue;
            tread(x, FLOOR, z, hash(x, z, salt + 2) < 0.6 ? COURSE : hash(x, z, salt + 3) < 0.5 ? "cobblestone" : "polished_andesite");
        }
        for (int i = 0; i <= 6; i += 3) for (int s = -1; s <= 1; s += 2) lamp(3 * s, 4 + i, -23 + i);
        for (int i = 0; i <= 6; i += 3) for (int z : new int[]{-18, -12}) lamp(5 + i, 10 + i, z);
        lamp(-4, 9, -17);
        for (int i = 0; i <= 5; i += 5) for (int z : new int[]{-10, -4}) lamp(12 - i, TERRACE + 2 + i, z);
        lamp(17, TERRACE + 2, -12);
        // rails between the posts, a step at a time
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 6; i++) if (i % 3 != 0) side(3 * s, 4 + i, -23 + i);
        for (int i = 0; i < 6; i++) if (i % 3 != 0) for (int z : new int[]{-18, -12}) side(5 + i, 10 + i, z);
        for (int i = 1; i < 5; i++) for (int z : new int[]{-10, -4}) side(12 - i, TERRACE + 2 + i, z);
        for (int z = -16; z <= -13; z++) side(-4, 9, z);
        for (int x = -3; x <= 3; x++) if (Math.abs(x) == 3) side(x, 9, -18);
    }

    private void side(int x, int y, int z) {
        for (int k = 0; k <= 4; k++) if (!untouched(x, y + k, z)) erase(x, y + k, z);
        set(x, y, z, RAIL);
        for (int k = y - 1; k >= -6 && (open(x, k, z) || k > y - 3); k--) set(x, k, z, k == y - 1 ? "cobblestone" : patch(DEEP, x, k, z, 4));
    }

    private void pier() {
        int a = PIER[0], b = PIER[1], n = -32, s = -26;
        for (int x = a; x <= b; x++) for (int z = n; z <= s; z++) plank(x, z, z == n || z == s || x == a);
        for (int x = -5; x <= 5; x++) for (int z = s + 1; z <= -24; z++) plank(x, z, Math.abs(x) == 5);
        // a finger toward the open sea, where boats can come in
        for (int x = -20; x <= -14; x++) for (int z = -44; z < n; z++) plank(x, z, x == -20 || x == -14 || z == -44);
        for (int x = -19; x <= -15; x++) deck(x, n);
        for (int x = a; x <= b; x++) for (int z : new int[]{n, s}) {
            if (z == n && x >= -19 && x <= -15 || z == s && (x >= -4 && x <= 4 || x <= -19 && x >= -21)) continue;
            if (Math.floorMod(x - a, 6) == 0) pile(x, z, Math.floorMod(x - a, 12) == 0); else set(x, 3, z, RAIL);
        }
        for (int z = n + 1; z < s; z++) if (z != -29) set(a, 3, z, RAIL);
        for (int z = -44; z < n; z++) for (int x : new int[]{-20, -14}) if (Math.floorMod(z, 6) == 4) pile(x, z, z == -44 || z == -38 && x == -14); else if (z > -41 || x == -20) set(x, 3, z, RAIL);
        for (int z = s + 1; z <= -24; z++) for (int x : new int[]{-5, 5}) if (z == -24) pile(x, z, true); else set(x, 3, z, RAIL);
        for (int x = -2; x <= 2; x++) tread(x, 2, -24, COURSE);                                           // the threshold of the stairs
        // a stage of logs at the level of the water, and steps up from it: from a boat, or for somebody who has swum
        for (int x = -13; x <= -9; x++) for (int z = -44; z <= -40; z++) {
            set(x, 0, z, x == -9 || z == -44 || z == -40 ? "spruce_log axis=" + (x == -9 ? "z" : "x") : PLANK);
            set(x, 1, z, x == -13 && z > -44 && z < -40 ? "spruce_stairs half=bottom facing=" + W : AIR);
            for (int y = 2; y <= 4; y++) if (!untouched(x, y, z)) set(x, y, z, AIR);
            bare(x, z);
        }
        for (int z : new int[]{-44, -40}) {
            for (int y = -6; y <= 2; y++) set(-9, y, z, POST);
            leg(-9, z, POST);
        }
        set(-9, 3, -44, LIGHT);
        set(-9, 3, -40, "snow layers=2");
        for (int z = -43; z <= -41; z++) deck(-14, z);
        // a derrick at the head, and what has been landed
        for (int y = 3; y <= 9; y++) set(-40, y, -31, POST);
        for (int z = -36; z <= -30; z++) set(-40, 10, z, "spruce_log axis=z");
        for (int y = 5; y <= 9; y++) set(-40, y, -36, "iron_chain axis=y");
        set(-40, 4, -36, "frostbound:wax_sealed_crate");
        set(-40, 8, -32, RAIL);
        set(-40, 9, -33, RAIL);
        String[][] goods = {{"barrel facing=up", "barrel facing=up"}, {"frostbound:wax_sealed_crate"}, {"barrel facing=north", "barrel facing=up"}, {"composter"}, {"hay_block axis=x", "hay_block axis=z"}, {"barrel facing=east"}};
        for (int[] g : new int[][]{{-37, -31, 0}, {-36, -31, 1}, {-37, -30, 3}, {-26, -27, 2}, {-25, -27, 5}, {-8, -31, 0}, {-7, -31, 1}, {-9, -31, 5}, {3, -31, 4}, {-15, -35, 3}, {-15, -36, 1}}) {
            String[] heap = goods[g[2]];
            for (int k = 0; k < heap.length; k++) set(g[0], 3 + k, g[1], heap[k]);
            set(g[0], 2, g[1], PLANK);
        }
        set(-24, 2, -27, PLANK);
        chest(-24, 3, -27, "lighthouse_pier", N);
        stand(-12, 3, -29, "corsair", E);
        stand(-5, 3, -28, "corsair_shot", N);
        stand(-30, 3, -29, "corsair", E);
        stand(1, 3, -27, "walker", N);
        stand(-1, 3, -29, "walker", N);
        stand(-17, 3, -40, "walker", N);
        stand(-17, 2, -47, "boat", W);
    }

    private void plank(int x, int z, boolean kerb) {
        set(x, 1, z, Math.floorMod(x, 3) == 0 ? "spruce_log axis=z" : AIR);
        if (kerb) set(x, 2, z, "stripped_spruce_log axis=" + (x == PIER[0] || (x == -20 || x == -14 || Math.abs(x) == 5) && z != -32 && z != -26 && z != -44 ? "z" : "x"));
        else deck(x, z);
        bare(x, z);
    }

    private void deck(int x, int z) { set(x, 2, z, "spruce_slab type=bottom"); }

    /** A pile rammed into the sea bed, as thick as a tree and with snow on its head. */
    private void pile(int x, int z, boolean lit) {
        for (int y = -9; y <= 4; y++) set(x, y, z, POST);
        leg(x, z, POST);
        set(x, 5, z, lit ? LIGHT : "snow layers=" + between(2, 4));
    }

    // ---- the tower ----

    private static double wide(int y) { return y <= FLOOR + 3 ? 9.4 : y <= FLOOR + 11 ? 8.4 : 7.4; }

    /** From the foot up: grey stone, then white, red, white, red. A new colour starts where a floor is, so that every room has walls of one. */
    private Brush band(int y) {
        int h = y - FLOOR;
        return h <= 12 ? foot : h <= 18 ? pale : h <= 24 ? red : h <= 30 ? pale : red;
    }

    private void tower() {
        frame(TX, 0, TZ, 0);
        for (int y = 6; y <= FLOOR; y++) {
            double r = 9.4;
            for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) if (Plan.OCTAGON.reach(x, z) <= r && (y > FLOOR - 9 || open(x, y, z))) set(x, y, z, foot.at(x, y, z));
        }
        for (int y = FLOOR + 1; y < LAMP; y++) {
            Brush b = band(y);
            for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) {
                double r = Plan.OCTAGON.reach(x, z);
                if (r <= 6.4) set(x, y, z, AIR); else if (r <= wide(y)) set(x, y, z, b.at(x, y, z));
            }
        }
        // every step in of the wall is a ledge
        for (int[] ledge : new int[][]{{FLOOR + 4, 9}, {FLOOR + 12, 8}}) for (int[] c : ring(Plan.OCTAGON, 0, 0, ledge[1] + 0.4)) soft(c[0], ledge[0], c[1], STEPS + facing(c[0], c[1]));
        for (int[] c : ring(Plan.OCTAGON, 0, 0, 8.4)) for (int h : new int[]{18, 30}) soft(c[0], FLOOR + h, c[1], "polished_calcite_slab type=top");
        cellar();
        floors();
        for (int k = 0; k < 6; k++) flight(FLOOR + k * STOREY, (k + 1) % 4);
        door();
        windows();
        gallery();
        lampRoom();
        flight(FLOOR + 5 * STOREY, 6 % 4);                                                                // through the floor that has just been laid
        store(FLOOR + 1);
        kitchen(FLOOR + 7);
        bunks(FLOOR + 13);
        charts(FLOOR + 19);
        watch(FLOOR + 25);
        clockwork(FLOOR + 31);
        frame(0, 0, 0, 0);
    }

    /** Which way a step on this side of the tower has to look to rise toward the middle. */
    private static String facing(int x, int z) { return Math.abs(x) > Math.abs(z) ? x > 0 ? W : E : z > 0 ? N : S; }

    private void cellar() {
        int f = FLOOR - 7;
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) if (Plan.OCTAGON.reach(x, z) <= 5.4) {
            set(x, f - 1, z, "cobbled_deepslate");
            for (int y = f; y < FLOOR; y++) set(x, y, z, y == FLOOR - 1 && (x == 0 || z == 0) ? "spruce_log axis=" + (z == 0 ? "x" : "z") : AIR);
        }
        for (int s = -1; s <= 1; s += 2) for (int i = -2; i <= 2; i++) {
            set(5 * s, f, i, "barrel facing=" + (s > 0 ? W : E));
            if (i % 2 == 0) set(5 * s, f + 1, i, "barrel facing=" + (s > 0 ? W : E));
        }
        set(-3, f, -4, "coal_block");
        set(-2, f, -4, "coal_block");
        set(-2, f, -5, "coal_block");
        set(-2, f + 1, -5, "coal_block");
        chest(-1, f, -5, "lighthouse_store", S);
        set(2, f, -5, "frostbound:wax_sealed_crate");
        set(1, f, -5, "frostbound:wax_sealed_crate");
        set(2, f + 1, -5, "decorated_pot");
        set(3, f, -4, "hay_block axis=z");
        for (int x = 1; x <= 3; x++) for (int y = f; y <= f + 1; y++) if (x < 3 || y == f) set(x, y, x == 3 ? 4 : 5, "spruce_log axis=" + (x == 3 ? "x" : "z"));
        set(-2, f, 5, "frostbound:cocoa_crate");
        set(-3, f, 4, "composter");
        for (int x = -4; x <= 4; x++) soft(x, FLOOR - 1, -3, "spruce_log axis=x");                              // the pole they hang from
        for (int x = -2; x <= 2; x += 2) set(x, FLOOR - 2, -3, x == 0 ? "frostbound:hanging_fishing_net axis=x" : "frostbound:hanging_hide axis=x");
        set(0, FLOOR - 2, 0, HUNG);
        set(3, FLOOR - 1, 3, "cobweb");
        // the way to the ladder in the rock is behind the shelves
        for (int z = 6; z <= 8; z++) for (int y = f - 1; y <= f + 1; y++) set(0, y, z, y < f ? "cobbled_deepslate" : AIR);
        set(0, f - 1, 8, "ladder facing=south");
        for (int y = f; y <= f + 1; y++) set(0, y, 9, AIR);
        // and a ladder to the storeroom
        for (int y = f; y <= FLOOR; y++) set(-4, y, 3, "ladder facing=east");
        for (int y = f; y <= FLOOR; y++) set(-5, y, 3, COURSE);
    }

    private void floors() {
        for (int k = 1; k <= 5; k++) {
            int y = FLOOR + k * STOREY;
            for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) if (Plan.OCTAGON.reach(x, z) <= 6.4) set(x, y, z, x == 0 || z == 0 ? "spruce_log axis=" + (z == 0 ? "x" : "z") : PLANK);
        }
        for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) if (Plan.OCTAGON.reach(x, z) <= 6.4) set(x, FLOOR, z, hash(x, z, salt + 6) < 0.5 ? "polished_andesite" : COURSE);
        set(-4, FLOOR, 3, "ladder facing=east");
        // the weight that drives the lamp hangs in the middle of the whole tower
        for (int y = FLOOR + 9; y < LAMP - 1; y++) set(0, y, 0, "iron_chain axis=y");
        set(0, FLOOR + 8, 0, "iron_block");
        set(0, FLOOR + 7, 0, "iron_block");
    }

    /** Six steps along one wall, from the floor at y to the one above. */
    private void flight(int y, int side) {
        frame(TX, 0, TZ, side);
        for (int i = 0; i < STOREY; i++) for (int z = -6; z <= -5; z++) {
            int x = -3 + i;
            if (Plan.OCTAGON.reach(x, z) > 6.4) continue;
            if (y + STOREY < LAMP || z == -5 || Math.abs(x) <= 2) set(x, y + 1 + i, z, "spruce_stairs half=bottom facing=east");
            if (i > 0 && i < STOREY - 1) set(x, y + i, z, "spruce_stairs half=top facing=west");
            if (i >= 2 && i < 5) set(x, y + STOREY, z, AIR);
        }
        for (int i = 1; i < STOREY - 1; i++) soft(-3 + i, y + STOREY + 1, -4, RAIL);
        frame(TX, 0, TZ, 0);
    }

    private void door() {
        int y = FLOOR + 1;
        for (int z = -10; z <= -7; z++) for (int x = -1; x <= 1; x++) for (int h = 0; h < 4; h++) if (h < 3 || x == 0) set(x, y + h, z, AIR);
        for (int s = -1; s <= 1; s += 2) {
            for (int h = 0; h < 4; h++) set(2 * s, y + h, -10, h == 3 ? "chiseled_stone_bricks" : "polished_andesite");
            set(s, y + 3, -10, "stone_brick_stairs half=top facing=" + (s > 0 ? E : W));
            set(3 * s, y + 2, -11, "iron_chain axis=y");
            soft(3 * s, y + 1, -11, HUNG);
            for (int x = 2; x <= 3; x++) soft(x * s, y + 3, -11, "stone_brick_slab type=top");
        }
        set(0, y + 4, -10, "chiseled_stone_bricks");
        // the leaves of the door have been broken in
        set(-1, y, -7, "spruce_trapdoor facing=west half=bottom open=true");
        set(1, y, -8, "spruce_trapdoor facing=south half=bottom open=false");
        set(1, y, -6, "spruce_slab type=bottom");
        stand(0, y, -12, "brute", N);
    }

    private void windows() {
        for (int k = 0; k < 6; k++) for (int side = 0; side < 4; side++) {
            int f = FLOOR + k * STOREY;
            if (k == 0 && side == 0) continue;
            boolean stair = side == (k + 1) % 4, landing = side == (k + 2) % 4;
            frame(TX, 0, TZ, side);
            int y = stair ? f + 5 : f + 2;
            for (int z = -10; z <= -7; z++) for (int h = 0; h < (stair ? 2 : 3); h++) {
                boolean outer = Plan.OCTAGON.reach(0, z) <= wide(y + h) && Plan.OCTAGON.reach(0, z - 1) > wide(y + h);
                if (Plan.OCTAGON.reach(0, z) > wide(y + h)) continue;
                set(0, y + h, z, outer ? k < 2 ? "iron_bars" : "frostbound:candlelit_glass" : AIR);
            }
            int z = -(int) Math.floor(wide(y - 1));
            soft(0, y - 1, z - 1, "stone_brick_stairs half=top facing=south");
            if (landing && k == 2) continue;
        }
        frame(TX, 0, TZ, 0);
    }

    private void gallery() {
        // three rows that lean out, then the floor
        for (int[] c : ring(Plan.OCTAGON, 0, 0, 8.4)) set(c[0], LAMP - 2, c[1], "stone_brick_stairs half=top facing=" + facing(c[0], c[1]));
        mass(Plan.OCTAGON, 0, 0, LAMP - 1, LAMP - 1, y -> 8.4, (x, y, z) -> Plan.OCTAGON.reach(x, z) <= 6.4 ? null : COURSE);
        for (int[] c : ring(Plan.OCTAGON, 0, 0, 9.4)) set(c[0], LAMP - 1, c[1], "stone_brick_stairs half=top facing=" + facing(c[0], c[1]));
        mass(Plan.OCTAGON, 0, 0, LAMP, LAMP, y -> 10.4, (x, y, z) -> {
            double r = Plan.OCTAGON.reach(x, z);
            return r > 9.4 ? "spruce_planks" : r > 7.4 ? "deepslate_tiles" : (x + z & 1) == 0 ? "polished_deepslate" : "deepslate_tiles";
        });
        int i = 0;
        for (int[] c : ring(Plan.OCTAGON, 0, 0, 10.4)) {
            boolean corner = Math.abs(c[0]) == 10 && Math.abs(c[1]) == 4 || Math.abs(c[1]) == 10 && Math.abs(c[0]) == 4;
            set(c[0], LAMP + 1, c[1], corner ? POST : RAIL);
            if (corner && i++ % 2 == 0) set(c[0], LAMP + 2, c[1], LIGHT);
        }
        stand(8, LAMP + 1, 0, "archer", E);
        stand(-8, LAMP + 1, 2, "corsair_shot", W);
    }

    private void lampRoom() {
        int y1 = LAMP + 1, y2 = LAMP + 7;
        for (int[] c : ring(Plan.OCTAGON, 0, 0, 7.4)) {
            int a = Math.abs(c[0]), b = Math.abs(c[1]);
            boolean mullion = a == 7 && b == 3 || a == 3 && b == 7, way = a == 7 && b <= 1;
            for (int y = y1; y <= y2; y++) {
                boolean sill = y == y1 || y == y2;
                if (way && y <= y1 + 2) set(c[0], y, c[1], AIR);
                else set(c[0], y, c[1], mullion ? "frostbound:weathered_brass_block" : sill ? "polished_deepslate" : "glass");
            }
        }
        for (int y = y1; y <= y2; y++) mass(Plan.OCTAGON, 0, 0, y, y, v -> 6.4, (x, v, z) -> AIR);
        // the dome: slates, with snow where it lies flat, and a rod on top
        double[] r = {9.0, 8.4, 8.0, 7.2, 6.2, 4.8, 3.0, 1.4};
        for (int k = 0; k < r.length; k++) {
            int y = y2 + 1 + k;
            double in = k + 1 < r.length ? r[k + 1] - 1.2 : 0, out = r[k];
            for (int x = -9; x <= 9; x++) for (int z = -9; z <= 9; z++) {
                double d = Plan.OCTAGON.reach(x, z);
                if (d > out) continue;
                if (d < in - 0.8 && k > 0) set(x, y, z, AIR);
                else if (d < in - 0.8) set(x, y, z, d > 6.4 ? "polished_deepslate" : AIR);
                else set(x, y, z, k == 0 && d > out - 1 ? "deepslate_tile_stairs half=top facing=" + facing(x, z) : hash(x + 5 * y, z, salt + 7) < 0.2 ? "cracked_deepslate_tiles" : "deepslate_tiles");
            }
        }
        int tip = y2 + 1 + r.length;
        set(0, tip, 0, "waxed_copper_block");
        set(0, tip + 1, 0, "waxed_copper_block");
        for (int d = 0; d < 4; d++) set(DX[d], tip, DZ[d], "deepslate_tile_wall");
        for (int k = 2; k <= 4; k++) set(0, tip + k, 0, "iron_bars");
        set(0, tip + 5, 0, "lightning_rod facing=up");
        // the lamp: a stone table, a cradle of brass, and the star in it
        int f = LAMP + 1;
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) set(x, f, z, x == 0 && z == 0 ? "polished_deepslate" : "deepslate_tile_stairs half=bottom facing=" + facing(x, z));
        set(0, f + 1, 0, "chiseled_deepslate");
        set(0, STAR - 1, 0, "frostbound:aurora_lamp_cradle");
        set(0, STAR, 0, "frostbound:aurora_star_block");
        set(0, y2 + 2, 0, BRASS);
        for (int d = 0; d < 4; d++) set(DX[d], y2 + 2, DZ[d], BRASS);
        for (int y = y2 + 3; y < tip && open(0, y, 0); y++) set(0, y, 0, BRASS);                                // it hangs from the tip of the roof
        chest(4, f, -4, "lighthouse_lamp", S);
        set(-4, f, -4, "barrel facing=up");
        set(-4, f, 4, "barrel facing=up");
        stand(0, f, -4, "captain", N);
    }

    // ---- its rooms, all of them with the way up along one wall and the way down along the next ----

    private void store(int f) {
        // way up: east wall. The storeroom: boots, coats, rope, wood.
        set(-6, f, -1, "barrel facing=east");
        set(-6, f, 0, "barrel facing=east");
        set(-6, f + 1, -1, "barrel facing=east");
        set(-6, f + 1, 0, "frostbound:stormproof_wax_lantern");
        set(-6, f, -2, "frostbound:wax_sealed_crate");
        chest(-5, f, -3, "lighthouse_store", E);
        for (int x = -2; x <= 2; x++) set(x, f + 3, 6, "spruce_log axis=x");
        for (int x = -2; x <= 2; x++) set(x, f + 2, 6, x % 2 == 0 ? "frostbound:hanging_hide axis=x" : "frostbound:hanging_fishing_net axis=x");
        for (int x = -2; x <= 0; x++) set(x, f, 6, "spruce_slab type=bottom");
        set(1, f, 6, "frostbound:wax_sealed_crate");
        set(2, f, 6, "hay_block axis=y");
        set(4, f, 4, "coal_block");
        set(3, f, 5, "spruce_log axis=x");
        set(3, f + 1, 5, "spruce_log axis=x");
        set(-3, f, 5, "crafting_table");
        set(-3, f + 2, 5, "spruce_shelf facing=north");
        set(5, f, 0, "composter");
        set(6, f, 0, "barrel facing=west");
        set(6, f, 1, "frostbound:cocoa_crate");
        for (int y = f; y < f + 2; y++) set(6, y, 2, "barrel facing=west");
        set(4, f, -4, "grindstone face=floor facing=north");
        for (int x = -1; x <= 1; x++) for (int z = -5; z <= -4; z++) set(x, f, z, "brown_carpet");
        // the door has been open for two winters
        for (int[] d : new int[][]{{0, -9, 2}, {-1, -8, 3}, {0, -7, 2}, {-1, -6, 2}, {-2, -6, 3}, {2, -6, 1}, {-3, -5, 1}}) soft(d[0], f, d[1], "snow layers=" + d[2]);
        note(-6, f + 2, -2, "light_rules", E);
        set(-2, f + 4, -2, "frostbound:harbor_storm_lantern hanging=true");
        stand(-2, f, 1, "walker", N);
        stand(2, f, 2, "walker", N);
    }

    private void kitchen(int f) {
        // way up: south, way down: east
        set(-6, f, -2, "smoker facing=east lit=true");
        set(-6, f, -1, "furnace facing=east");
        for (int y = f + 1; y <= f + 4; y++) set(-6, y, -2, "brick_wall");
        set(-6, f, 0, "cauldron");
        set(-6, f, -3, "barrel facing=up");
        set(-6, f, 1, "barrel facing=east");
        set(-6, f + 1, 1, "frostbound:cocoa_mugs mugs=3 full=false");
        set(-6, f + 2, 1, "spruce_shelf facing=east");
        set(-6, f + 2, 2, "spruce_shelf facing=east");
        chest(-6, f, 2, "lighthouse_kitchen", E);
        // the dresser on the north wall, on both sides of the window
        String[] board = {"barrel facing=south", "spruce_planks", "barrel facing=south", "spruce_planks", "barrel facing=south", "frostbound:cocoa_crate"};
        for (int x = -3; x <= 2; x++) set(x, f, -6, board[x + 3]);
        set(-3, f + 1, -6, "potted_fern");
        set(-1, f + 1, -6, "frostbound:stacked_tomes books=2 facing=south");
        set(1, f + 1, -6, "cake bites=4");
        set(2, f + 1, -6, "decorated_pot");
        for (int x : new int[]{-3, -2, 2}) set(x, f + 3, -6, "spruce_shelf facing=south");
        set(3, f, -5, "composter");
        // the table, laid for four who never sat down together again
        for (int x = -3; x <= -2; x++) for (int z = -2; z <= 0; z++) set(x, f, z, "spruce_slab type=top");
        for (int z = -2; z <= 0; z += 2) {
            set(-4, f, z, "spruce_stairs half=bottom facing=west");
            set(-1, f, z, "spruce_stairs half=bottom facing=east");
        }
        set(-2, f + 1, -2, "frostbound:cocoa_mugs mugs=2 full=true");
        set(-3, f + 1, -1, "candle candles=2 lit=true");
        set(-3, f + 1, 0, "frostbound:cocoa_mugs mugs=1 full=false");
        set(-2, f + 1, 0, "potted_spruce_sapling");
        // under the stairs
        set(0, f, 6, "frostbound:marshmallow_crate");
        set(-1, f, 6, "barrel facing=north");
        set(-2, f, 6, "hay_block axis=x");
        set(-2, f + 1, 6, "barrel facing=north");
        set(1, f + 3, -6, "frostbound:evergreen_wreath facing=south");
        set(-3, f + 4, 2, HUNG);
        set(3, f + 4, -3, HUNG);
        stand(2, f, -2, "walker", W);
        stand(1, f, 3, "walker", N);
    }

    private void bunks(int f) {
        // way up: west, way down: south
        for (int s = -1; s <= 1; s += 2) {
            set(5, f, 2 * s, "red_bed part=head facing=east");
            set(4, f, 2 * s, "red_bed part=foot facing=east");
            set(6, f, 2 * s, "barrel facing=west");
            set(6, f + 1, 2 * s, "candle candles=1 lit=" + (s > 0));
            set(5, f, 3 * s, "spruce_trapdoor facing=" + (s > 0 ? N : S) + " half=bottom open=false");
        }
        set(6, f, 0, "bookshelf");
        set(6, f, 1, "bookshelf");
        set(6, f, -1, "bookshelf");
        set(6, f + 1, 1, angel(hash(5, 2, seed)));
        set(6, f + 1, -1, "frostbound:stacked_tomes books=3 facing=west");
        set(-2, f, -6, "frostbound:cozy_quilted_bed part=head facing=north");
        set(-2, f, -5, "frostbound:cozy_quilted_bed part=foot facing=north");
        set(-3, f, -5, "bookshelf");
        set(-3, f + 1, -5, "frostbound:frozen_lantern");
        set(-1, f, -6, "barrel facing=south");
        set(-1, f + 2, -6, "frostbound:red_stocking facing=south");
        set(-2, f + 2, -6, "frostbound:quilted_tapestry facing=south");
        set(1, f + 2, -6, "frostbound:green_stocking facing=south");
        chest(1, f, -6, "lighthouse_bunks", S);
        // his tree: two armfuls of spruce and a star, on a day when no boat came
        set(3, f, -5, "frostbound:fairy_light_spruce_leaves");
        set(3, f + 1, -5, "spruce_leaves persistent=true");
        set(3, f + 2, -5, "frostbound:star_lantern");
        set(2, f, -5, "frostbound:gold_gift_block");
        // a table for draughts, on the rug
        for (int x = 0; x <= 3; x++) for (int z = -3; z <= 1; z++) if (x != 0 || z != 0) set(x, f, z, x == 0 || x == 3 || z == -3 || z == 1 ? "red_carpet" : "white_carpet");
        set(2, f, -1, "spruce_slab type=top");
        set(2, f + 1, -1, "frostbound:cocoa_mugs mugs=2 full=false");
        set(2, f, -2, "spruce_stairs half=bottom facing=north");
        set(2, f, 0, "spruce_stairs half=bottom facing=south");
        // under the stairs: what the winters are long enough for
        set(-6, f, 0, "loom facing=east");
        set(-6, f, -1, "frostbound:crimson_yarn_block");
        set(-6, f, -2, "bookshelf");
        set(-6, f + 1, -2, "frostbound:reindeer_plushie facing=east");
        set(-6, f + 1, -1, "frostbound:cream_yarn_block");
        set(-2, f + 4, -2, HUNG);
        set(3, f + 4, 3, HUNG);
        stand(1, f, 3, "corsair", N);
        stand(-2, f, -3, "walker", S);
    }

    private void charts(int f) {
        // way up: north, way down: west
        for (int x = 1; x <= 4; x++) for (int z = 1; z <= 4; z++) set(x, f, z, x == 1 || x == 4 || z == 1 || z == 4 ? "green_carpet" : "brown_carpet");
        for (int z = 2; z <= 3; z++) set(2, f, z, "spruce_slab type=top");
        for (int z = 2; z <= 3; z++) set(3, f, z, z == 3 ? "cartography_table" : "spruce_slab type=top");
        set(2, f + 1, 2, "candle candles=3 lit=true");
        set(2, f + 1, 3, "frostbound:stacked_tomes books=2 facing=west");
        set(3, f + 1, 2, "frostbound:frozen_lantern");
        set(1, f, 3, "spruce_stairs half=bottom facing=west");
        set(4, f, 2, "spruce_stairs half=bottom facing=east");
        for (int y = f; y <= f + 3; y++) for (int z = -3; z <= 3; z++) if (z != 0 || y == f) set(6, y, z, y == f + 3 ? "spruce_planks" : hash(y, z, salt + 12) < 0.25 ? "frostbound:frosted_bookshelf" : "bookshelf");
        set(6, f + 1, 0, "frostbound:stacked_tomes books=4 facing=west");
        for (int y = f; y <= f + 2; y++) set(5, y, -2, "ladder facing=west");
        book(-1, f, 5, "keepers_log", N);
        for (int x = -3; x <= 3; x++) if (Math.abs(x) >= 2) for (int y = f; y <= f + 2; y++) set(x, y, 6, y == f && x == -3 ? "barrel facing=north" : x == 3 && y == f + 1 ? "decorated_pot" : "bookshelf");
        set(1, f, 6, "frostbound:stacked_tomes books=3 facing=north");
        set(-2, f, 5, "candle candles=4 lit=true");
        set(4, f, -4, "frostbound:brass_telescope facing=east");
        chest(4, f, 5, "lighthouse_charts", N);
        // under the stairs
        set(0, f, -6, "barrel facing=south");
        set(1, f, -6, "spruce_shelf facing=south");
        set(1, f + 1, -6, "spruce_shelf facing=south");
        set(2, f, -6, "barrel facing=south");
        set(2, f + 1, -6, "frostbound:bound_pages");
        set(-3, f + 4, 3, HUNG);
        set(3, f + 4, -2, HUNG);
        stand(2, f, 0, "archer", W);
        stand(-1, f, 3, "wraith", E);
    }

    private void watch(int f) {
        // way up: east, way down: north. Here the keeper shut himself in.
        for (int x = -2; x <= 2; x++) if (x != 0) set(x, f, 6, "barrel facing=north");
        set(-2, f + 1, 6, "frostbound:wax_sealed_crate");
        book(0, f, 5, "keepers_last_page", N);
        for (int x = -2; x <= 1; x++) for (int z = 2; z <= 4; z++) set(x, f, z, "gray_carpet");
        set(-5, f, 2, "white_bed part=head facing=west");
        set(-4, f, 2, "white_bed part=foot facing=west");
        set(-6, f, 2, "spruce_planks");
        set(-6, f + 1, 2, "frostbound:cocoa_mugs mugs=1 full=false");
        set(-6, f, 0, "furnace facing=east");
        for (int y = f + 1; y <= f + 4; y++) set(-6, y, 0, "brick_wall");
        set(-6, f, -1, "coal_block");
        set(-6, f, -2, "spruce_log axis=x");
        set(-5, f, -3, "frostbound:weathered_headstone facing=east");
        set(-4, f, -3, "candle candles=1 lit=true");
        set(-5, f, 4, "candle candles=4");
        set(-4, f, 4, "frostbound:stacked_tomes books=4 facing=north");
        set(-3, f, 5, "candle candles=2");
        chest(3, f, 5, "lighthouse_watch", N);
        // he had nailed up the way down. They came through it.
        set(4, f, -5, "barrel facing=up");
        set(4, f + 1, -5, "barrel facing=south");
        set(4, f, -4, "spruce_trapdoor facing=north half=bottom open=false");
        set(2, f, -3, "spruce_trapdoor facing=east half=bottom open=false");
        set(3, f, -3, "spruce_slab type=bottom");
        set(-3, f, -5, "frostbound:wax_sealed_crate");
        // under the stairs
        set(6, f, 0, "crafting_table");
        set(6, f, 1, "barrel facing=west");
        set(6, f, 2, "spruce_shelf facing=west");
        set(6, f + 1, 2, "cobweb");
        set(5, f, 2, "frostbound:frozen_lantern");
        set(-3, f + 4, -3, "cobweb");
        set(4, f + 4, 4, "cobweb");
        set(2, f + 4, 3, HUNG);
        stand(-1, f, 1, "wraith", E);
        stand(2, f, 1, "corsair", N);
    }

    /** The works that turn the light: wheels, a drum, and the chain that runs down through every floor. */
    private void clockwork(int f) {
        // way up: south, way down: east
        for (int y = f; y <= f + 4; y++) set(0, y, 0, y < f + 2 ? "iron_chain axis=y" : BRASS);
        cogwheel(-1, f + 2, 0, 2, "x", "frostbound:weathered_clockwork_block", "stripped_dark_oak_log");
        cogwheel(0, f + 2, -3, 2, "z", "frostbound:weathered_clockwork_block", "stripped_dark_oak_log");
        for (int s = -1; s <= 1; s += 2) for (int y = f; y <= f + 4; y++) set(-4, y, 3 * s, "frostbound:weathered_brass_block");
        for (int z = -2; z <= 2; z++) set(-4, f + 4, z, "frostbound:weathered_brass_block");
        set(-6, f, -2, "frostbound:brass_pipe axis=y bend=none");
        for (int y = f + 1; y <= f + 4; y++) set(-6, y, -2, "frostbound:brass_pipe axis=y bend=none");
        set(-6, f, -1, "barrel facing=east");
        set(-6, f, 1, "barrel facing=east");
        set(-6, f + 1, 1, "frostbound:harbor_storm_lantern");
        set(-6, f, 2, "spruce_shelf facing=east");
        set(-6, f + 1, 2, "spruce_shelf facing=east");
        chest(-6, f, 0, "lighthouse_store", E);
        // the bench on the north wall
        set(-2, f, -6, "anvil facing=north");
        set(-1, f, -6, "smithing_table");
        set(1, f, -6, "crafting_table");
        set(1, f + 1, -6, "frostbound:cocoa_mugs mugs=1 full=false");
        set(2, f, -6, "frostbound:wax_sealed_crate");
        set(3, f, -6, "barrel facing=south");
        for (int x : new int[]{-2, -1, 1, 2}) set(x, f + 2, -6, "spruce_shelf facing=south");
        set(-3, f, -5, "grindstone face=floor facing=south");
        // under the stairs
        set(0, f, 6, "frostbound:weathered_brass_block");
        set(-1, f, 6, "barrel facing=north");
        set(-2, f, 6, "coal_block");
        set(3, f + 4, -3, HUNG);
        stand(3, f, -1, "corsair", W);
        stand(2, f, 2, "corsair_shot", S);
    }

    // ---- outside ----

    private void fir(int x, int z, int tall) {
        int h = top(x, z);
        if (h < 6) return;
        for (int y = h + 1; y <= h + tall; y++) set(x, y, z, POST);
        set(x, h, z, "dirt");
        double r = 1.2 + tall * 0.24;
        for (int k = 0; k <= tall + 1; k++) {
            int y = h + tall + 1 - k;
            if (y < h + 3) break;
            // tiers: each wide, then drawn in
            double w = k < 2 ? 0.6 : (0.35 + 0.65 * k / tall) * r * (k % 3 == 1 ? 1 : k % 3 == 2 ? 0.55 : 0.75);
            for (int a = (int) -r - 1; a <= r + 1; a++) for (int b = (int) -r - 1; b <= r + 1; b++)
                if (Math.hypot(a, b) <= w + 0.35 && (Math.hypot(a, b) < w - 0.4 || hash(x + a, z + b, salt + y) < 0.86)) soft(x + a, y, z + b, "spruce_leaves persistent=true");
        }
    }

    /** The terrace on the left: firs, the band that holds the rock, and those who tried to take it back. */
    private void terrace() {
        for (int[] t : new int[][]{{31, -9, 15}, {27, -13, 12}, {33, -2, 13}, {20, 3, 9}, {8, 13, 10}, {-13, 9, 11}, {24, -16, 8}, {36, -7, 7}, {-9, 17, 8}}) fir(t[0], t[1], t[2]);
        // two tents of the Legion round a cold fire
        ridgeTent(21, -9, 1);
        ridgeTent(27, -4, 3);
        int h = top(24, -8);
        for (int x = 22; x <= 26; x++) for (int z = -10; z <= -6; z++) if (hash(x, z, salt + 8) < 0.7 && open(x, top(x, z) + 1, z)) set(x, top(x, z), z, "coarse_dirt");
        set(24, h, -7, "cobblestone");
        set(24, h + 1, -7, "soul_campfire lit=true");
        mark(20, top(20, -13) + 1, -13, "war_banner", N);
        mark(19, top(19, -5) + 1, -5, "weapon_rack", W);
        set(28, top(28, -16) + 1, -16, "spruce_log axis=y");
        mark(28, top(28, -16) + 2, -16, "ice_ballista", N);
        set(23, top(23, -12) + 1, -12, "frostbound:wax_sealed_crate");
        chest(24, top(24, -12) + 1, -12, "lighthouse_band", S);
        stand(23, h + 1, -9, "walker", N);
        stand(25, h + 1, -9, "archer", N);
        stand(18, top(18, -10) + 1, -10, "pillager", N);
        stand(14, TERRACE + 1, -14, "walker", N);
        stand(10, 15, -15, "archer", N);
        stand(1, 9, -14, "walker", N);
        // the graves lie at the foot of the crag
        int n = 0;
        for (int[] g : new int[][]{{28, 2}, {30, 3}, {26, 3}, {24, 1}, {29, 6}}) {
            int y = top(g[0], g[1]);
            if (y < 10) continue;
            set(g[0], y + 1, g[1], n == 3 ? "stone_brick_wall" : "frostbound:weathered_headstone facing=north");
            set(g[0], top(g[0], g[1] - 1), g[1] - 1, "coarse_dirt");
            set(g[0], top(g[0], g[1] - 2), g[1] - 2, "podzol");
            if (n++ == 0) set(g[0] + 1, top(g[0] + 1, g[1]) + 1, g[1], "candle candles=2 lit=true");
        }
    }

    /** A tent of hides over a ridge pole, open toward {@code out}. */
    private void ridgeTent(int cx, int cz, int out) {
        int g = top(cx, cz);
        frame(cx, g, cz, out);
        for (int z = -3; z <= 2; z++) for (int k = 0; k < 3; k++) for (int s = -1; s <= 1; s += 2) {
            if (!open(s * (3 - k), 1 + k, z)) continue;
            set(s * (3 - k), 1 + k, z, "frostbound:rimed_hide_stairs half=bottom facing=" + (s > 0 ? W : E));
        }
        for (int z = -4; z <= 3; z++) set(0, 4, z, "stripped_spruce_log axis=z");
        for (int x = -2; x <= 2; x++) for (int y = 1; y <= 3; y++) if (Math.abs(x) + y <= 3) set(x, y, 2, "frostbound:rimed_hide");
        set(0, 1, -4, RAIL);
        set(0, 2, -4, RAIL);
        set(0, 3, -4, RAIL);
        set(1, 1, 1, "frostbound:rimed_hide_slab type=bottom");
        set(1, 1, 0, "frostbound:rimed_hide_slab type=bottom");
        chest(-1, 1, 1, "lighthouse_band", N);
        frame(0, 0, 0, 0);
    }

    /** Round the foot of the tower: the horn, the oil house, the keeper's garden and his tree. */
    private void yard() {
        int f = FLOOR + 1;
        // the fog bell, on the edge toward the sea
        int bx = -9, bz = -7, y = Math.max(top(bx, bz), FLOOR - 1);
        for (int s = -1; s <= 1; s += 2) for (int k = 1; k <= 4; k++) set(bx + s, y + k, bz, k < 4 ? POST : "spruce_log axis=x");
        set(bx, y + 4, bz, "spruce_log axis=x");
        set(bx, y + 3, bz, "bell attachment=ceiling facing=north");
        for (int s = -1; s <= 1; s += 2) set(bx + s, y + 5, bz, "spruce_slab type=bottom");
        set(bx, y + 5, bz, "spruce_slab type=bottom");
        smokehouse(-15, -1);
        // a small tree that somebody has dressed, although nobody was coming
        int tx = 10, tz = 0, t = top(tx, tz);
        if (t > 10) {
            for (int k = 1; k <= 4; k++) set(tx, t + k, tz, POST);
            for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) for (int k = 2; k <= 6; k++) {
                double w = k == 2 ? 2.2 : k == 3 ? 1.5 : k == 4 ? 1.5 : k == 5 ? 1 : 0.5;
                if (Math.hypot(a, b) <= w) soft(tx + a, t + k, tz + b, hash(tx + a + 7 * k, tz + b, salt) < 0.3 ? "frostbound:fairy_light_spruce_leaves" : "spruce_leaves persistent=true");
            }
            set(tx, t + 7, tz, "frostbound:star_lantern");
            for (int[] g : new int[][]{{1, 1, 0}, {-1, 1, 1}, {1, -1, 2}}) if (open(tx + g[0], t + 1, tz + g[1]))
                set(tx + g[0], top(tx + g[0], tz + g[1]) + 1, tz + g[1], g[2] == 2 ? angel(hash(8, 8, seed)) : g[2] == 0 ? "frostbound:red_gift_block" : "frostbound:green_gift_block");
        }
        // wood under a roof against the wall, and a bench
        for (int z = 3; z <= 8; z++) {
            int h = Math.max(top(11, z), FLOOR - 2);
            if (top(11, z) < FLOOR - 3) continue;
            for (int k = 1; k <= 3; k++) set(11, h + k, z, k == 3 ? "spruce_slab type=bottom" : "spruce_log axis=x");
        }
    }

    /** Where the keeper smoked his herring: a hut of boards over a fire that has not gone out, open toward the tower. */
    private void smokehouse(int x0, int z0) {
        int x1 = x0 + 4, z1 = z0 + 4, low = Integer.MAX_VALUE, f = 0;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) { low = Math.min(low, top(x, z)); f = Math.max(f, top(x, z)); }
        if (low < FLOOR - 5 || f > FLOOR + 3) return;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean corner = (x == x0 || x == x1) && (z == z0 || z == z1), wall = x == x0 || x == x1 || z == z0 || z == z1;
            for (int y = top(x, z) + 1; y <= f; y++) set(x, y, z, "cobbled_deepslate");
            for (int y = f + 1; y <= f + 5; y++) set(x, y, z, AIR);
            set(x, f, z, wall ? "cobbled_deepslate" : "stone_bricks");
            for (int y = f + 1; y <= f + 3; y++) if (corner) set(x, y, z, POST); else if (wall && !(x == x1 && z == z0 + 2 && y < f + 3)) set(x, y, z, y == f + 1 ? "cobbled_deepslate" : PLANK);
        }
        // the roof runs along z, with a slit in the ridge for the smoke
        for (int z = z0 - 1; z <= z1 + 1; z++) {
            for (int k = 0; k < 2; k++) {
                set(x0 + k, f + 4 + k, z, "spruce_stairs facing=east half=bottom");
                set(x1 - k, f + 4 + k, z, "spruce_stairs facing=west half=bottom");
                if (k == 1 && (z == z0 || z == z1)) for (int x = x0 + 1; x < x1; x++) set(x, f + 4, z, PLANK);
            }
            set(x0 + 2, f + 6, z, z == z0 + 2 ? "iron_bars" : "spruce_slab type=bottom");
            set(x0 - 1, f + 4, z, "spruce_slab type=bottom");
            set(x1 + 1, f + 4, z, "spruce_slab type=bottom");
        }
        set(x0 + 2, f + 1, z0 + 2, "campfire lit=true facing=east signal_fire=false");
        set(x0 + 1, f + 1, z0 + 1, "smoker lit=false facing=south");
        set(x0 + 1, f + 1, z0 + 3, "barrel facing=up");
        set(x0 + 1, f + 2, z0 + 3, "barrel facing=east");
        for (int z = z0 + 1; z <= z0 + 3; z += 2) set(x0 + 2, f + 4, z, "spruce_log axis=x");
        for (int z = z0 + 1; z <= z0 + 3; z += 2) set(x0 + 2, f + 3, z, "frostbound:hanging_fishing_net axis=x");
        set(x1 + 1, f + 3, z0 + 1, "wall_torch facing=east");
        chest(x0 + 3, f + 1, z0 + 3, "lighthouse_kitchen", W);
    }

    // ---- the sea round it ----

    private void sea() {
        // floes, thin and wide, never where boats have to pass
        for (int i = 0; i < 46; i++) {
            double a = rng.nextDouble() * 2 * Math.PI, far = 24 + rng.nextDouble() * 50;
            int cx = (int) (8 + Math.cos(a) * far), cz = (int) (2 + Math.sin(a) * far);
            double r = 2.5 + rng.nextDouble() * 6;
            for (int x = (int) (cx - r - 2); x <= cx + r + 2; x++) for (int z = (int) (cz - r - 2); z <= cz + r + 2; z++) {
                if (!inside(x, 0, z) || !free(x, z)) continue;
                double d = Math.hypot(x - cx, (z - cz) * 1.3) / r + 0.5 * (noise(x, z, 3.5, salt + 120) - 0.5);
                if (d > 1) continue;
                soft(x, 0, z, "packed_ice");
                if (d < 0.8) soft(x, -1, z, "packed_ice");
                if (d < 0.62 && r > 4.5) soft(x, 1, z, "snow_block");
            }
        }
        // two bergs in the offing
        for (int[] b : new int[][]{{57, -34, 10, 17}, {-50, 34, 9, 14}, {44, 50, 7, 10}}) {
            for (int x = b[0] - 16; x <= b[0] + 16; x++) for (int z = b[1] - 16; z <= b[1] + 16; z++) {
                double d = away(b, x, z);
                int h = berg(b, x, z), deep = (int) Math.round(-22 * (1.25 - d)), low = h;
                for (int s = 0; s < 4; s++) low = Math.min(low, berg(b, x + DX[s], z + DZ[s]));
                if (d > 1.2 || !inside(x, 0, z)) continue;
                for (int y = Math.max(deep, -DOWN); y <= (d < 1 ? Math.max(0, h) : 0); y++) soft(x, y, z, y == h && h > 0 && low >= h ? "snow_block" : "packed_ice");
                if (h > 0 && d < 1 && low < h && noise(x, z, 3, salt + 132) > 0.35) soft(x, h + 1, z, "snow layers=" + (1 + (int) (3 * noise(x, z, 2, salt + 133))));
            }
        }
        // the mast of one that did not make it
        int wx = 38, wz = -26;
        tube(new double[]{wx, -8, wz}, new double[]{wx + 4, 9, wz + 2}, 0.3, 0.3, (x, y, z) -> "stripped_spruce_log axis=y");
        for (int z = -3; z <= 3; z++) soft(wx + 3, 6, wz + 1 + z, "stripped_spruce_log axis=z");
        for (int z = -2; z <= 2; z++) for (int y = 5; y > 5 - (int) (hash(z, 3, salt + 9) * 3.9); y--) soft(wx + 3, y, wz + 1 + z, "frostbound:frost_rimed_sail");
        for (int x = -5; x <= 5; x++) for (int z = -2; z <= 2; z++) for (int y = -2; y <= 2; y++)
            if (Math.abs(z) == 2 - (y < 0 ? 1 : 0) && y <= 2 - Math.abs(x + 1) / 3 && hash(x, y + 9 * z, salt + 10) < 0.8) soft(wx + x, y, wz + z, "spruce_planks");
    }

    private double away(int[] berg, int x, int z) { return Math.hypot(x - berg[0], z - berg[1]) / berg[2] + 0.35 * (noise(x, z, 4, salt + 130) - 0.5); }

    private int berg(int[] berg, int x, int z) { return (int) Math.round(berg[3] * Math.pow(Math.max(0, 1 - away(berg, x, z)), 0.8) + 2.5 * (noise(x, z, 2.5, salt + 131) - 0.5)); }

    /** Open water that nothing has a claim on: not the pier, not the ship, not the way in for boats. */
    private boolean free(int x, int z) {
        return !(x > -64 && x < 9 && z > -50 && z < -8);
    }

    private void icicles() {
        for (int x = -REACH; x <= REACH; x++) for (int z = -REACH; z <= REACH; z++) for (int y = UP - 1; y > 3; y--) {
            int over = cell(x, y + 1, z);
            if (cell(x, y, z) != 0 || !full(over)) continue;
            String what = palette.get(over);
            if (y > LAMP && Math.hypot(x - TX, z - TZ) < 12 && rng.nextDouble() > 0.12 || what.contains("spectral") || what.contains("leaves") || what.contains("spruce") || rng.nextDouble() > 0.42 * (0.2 + 1.6 * noise(x, z, 4, 77))) continue;
            int room = 0;
            while (room < 6 && y - room > 1 && cell(x, y - room, z) == 0) room++;
            for (int k = 0, n = Math.min(room - 3, between(1, 3)); k < n; k++) set(x, y - k, z, "icicle vertical_direction=down");
        }
    }
}
