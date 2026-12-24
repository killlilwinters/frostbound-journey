package dev.frostbound.castle;

/**
 * The Confectionery Works from outside: the cloud, the walls and the roofs. {@link ConfectioneryWorks} fills the rooms. The gate looks north and Y 0 is the floor.
 *
 * <p>Seen from the gate: the river hall in the middle, the offices and the boiler house with the great chimney on the left (+X), the wheel house with the treasury on the right (-X).
 * Behind them lie the conveyor floor, the ovens and the tempering wing, one round the other, so that whoever goes through all of them comes back to the front.
 */
abstract class WorksShell extends Masonry {
    public static final int REACH = 74, DOWN = 38, UP = 62;
    protected static final String CLOUD = "frostbound:cloud_block", PINK = "frostbound:cotton_candy_cloud_pink", CYAN = "frostbound:cotton_candy_cloud_cyan", CHOC = "frostbound:liquid_chocolate",
            RED = "frostbound:red_candy_block", WHITE = "frostbound:white_candy_block", POST = "dark_oak_log axis=y", BEAM = "stripped_spruce_log";
    /** The floor of the station on the roof. */
    static final int DECK = 20;

    protected WorksShell(boolean drawn) {
        super(2414, REACH, DOWN, UP, drawn);
        island();
        tempering();
        ovens();
        conveyors();
        boilerHouse();
        offices();
        wheelHouse();
        hall();
        wings();
        tower();
        gatehouse();
        chimneys();
        wheels();
        station();
        spillway();
    }

    // ---- the island ----

    /** Below 1 on the island. Lobes on all sides, a nose before the gate for the bridge, a cove where the chocolate falls. */
    static double rim(double x, double z) {
        double dz = z + 2, a = Math.atan2(dz, x);
        double rz = dz < 0 ? 53 + 7 * Math.exp(-Math.pow(x / 9, 4)) - 7 * Math.exp(-Math.pow((x + 27) / 7, 4)) : 55, rx = x < 0 ? 62 : 60;
        double d = Math.pow(Math.pow(Math.abs(x) / rx, 2.7) + Math.pow(Math.abs(dz) / rz, 2.7), 1 / 2.7);
        return d / (1 + 0.035 * Math.sin(5 * a + 0.6) + 0.025 * Math.sin(9 * a - 1.1) + 0.05 * (noise(x, z, 7, 5) - 0.5));
    }

    private static String tuft(int x, int y, int z) {
        double pink = noise(x + y * 0.6, z - y * 0.4, 9, 71), cyan = noise(x - y * 0.5, z + y * 0.7, 10, 72);
        if (y > -3) return CLOUD;
        return pink > 0.70 ? PINK : cyan > 0.72 ? CYAN : CLOUD;
    }

    private void island() {
        for (int x = -REACH; x <= REACH; x++) for (int z = -REACH; z <= REACH; z++) {
            double d = rim(x, z);
            if (d < 1) {
                double ring = Math.pow(1 - Math.pow(d, 1.9), 0.8);
                int bottom = (int) Math.round(1.5 + ring * (17 + 17 * noise(x, z, 15, 31)) + 3 * (noise(x, z, 3, 32) - 0.5) + hash(x, z, 33) - 0.5);
                for (int y = 0; y > -Math.max(2, Math.min(bottom, DOWN - 4)); y--) set(x, y, z, tuft(x, y, z));
            }
            // the outcrop below the spillway
            double o = Math.hypot(x + 27, (z + 60) * 1.05) / (10.5 + 1.6 * (noise(x, z, 4, 41) - 0.5));
            if (o < 1) {
                int deep = (int) Math.round(1.5 + 9 * Math.pow(1 - o * o, 0.8) + 2 * (noise(x, z, 2.6, 42) - 0.5));
                for (int y = -9; y > -9 - deep; y--) set(x, y, z, tuft(x, y, z));
            }
            // and what holds it to the island
            double n = Math.hypot((x + 27) / 6.5, 0) ;
            if (n < 1 && z > -56 && z < -44) for (int y = -9 - (int) (7 * (1 - n * n)); y <= -9; y++) soft(x, y, z, tuft(x, y, z));
        }
    }

    // ---- the halls, from the back to the front ----

    protected void floor(int x1, int x2, int z1, int z2, String spec) { fill(x1, 0, z1, x2, 0, z2, spec); }

    protected void hollow(int x1, int x2, int z1, int z2, int y2) { fill(x1 + 1, 1, z1 + 1, x2 - 1, y2, z2 - 1, AIR); }

    /** A roof half as steep as the others: whole blocks and slabs in turn. */
    private int flatGable(int x1, int x2, int z1, int z2, int y) {
        int k = 0;
        for (; x1 - 1 + k <= x2 + 1 - k; k++) {
            int l = x1 - 1 + k, r = x2 + 1 - k, h = y + k / 2;
            for (int z = z1 - 1; z <= z2 + 1; z++) for (int x : new int[]{l, r}) {
                boolean rake = z < z1 || z > z2, white = noise(x, z, 4, 51) > 0.55;
                if (k % 2 == 0) set(x, h, z, rake ? "dark_oak_slab type=bottom" : "deepslate_tile_slab type=bottom");
                else set(x, h, z, rake ? "dark_oak_planks" : white ? SNOW : "deepslate_tiles");
                if (k > 1 && !rake) set(x, h - 1, z, LINING);
            }
            for (int z : new int[]{z1, z2}) for (int x = l + 1; x < r; x++) if (x >= x1 && x <= x2) set(x, h, z, BRICK);
            for (int z = z1 + 1; z < z2; z++) for (int x = l + 1; x < r; x++) soft(x, h, z, AIR);
        }
        return y + k / 2;
    }

    private void tempering() {
        floor(-45, -17, -8, 30, BRICK);
        hollow(-45, -17, -8, 30, 16);
        wall(3, -45, -8, 30, 1, 16, 7, new int[]{5, 7, 1});
        wall(2, 30, -45, -17, 1, 16, 7, new int[]{5, 7, 1});
        wall(0, -8, -45, -17, 1, 16, 7);
        wall(1, -17, -8, 30, 1, 16, 7);
        int ridge = flatGable(-45, -17, -8, 30, 17);
        for (int z = -5; z <= 27; z += 8) fill(-32, ridge - 1, z, -30, ridge + 2, z + 1, (x, y, w) -> x == -31 ? AIR : BRICK);
    }

    private void ovens() {
        floor(-16, 7, 9, 37, BRICK);
        hollow(-16, 7, 9, 37, 10);
        wall(3, -16, 9, 37, 1, 10, 6, new int[]{3, 5, 1});
        wall(2, 37, -16, 7, 1, 10, 6, new int[]{3, 5, 1});
        wall(1, 7, 9, 37, 1, 10, 6, new int[]{3, 5, 1});
        wall(0, 9, -16, 7, 1, 10, 6);
        // a glasshouse for a roof: the sugar likes the light
        for (int k = 0; k <= 8; k++) {
            int x1 = -17 + k, x2 = 8 - k, z1 = 8 + k, z2 = 38 - k, y = 11 + k;
            for (int x = x1; x <= x2; x++) for (int z = z1; z <= z2; z++) {
                boolean edgeX = x == x1 || x == x2, edgeZ = z == z1 || z == z2;
                if (!edgeX && !edgeZ) { soft(x, y, z, AIR); continue; }
                boolean rib = edgeX && edgeZ || Math.floorMod(edgeX ? z - 23 : x + 5, 5) == 0;
                set(x, y, z, k == 0 ? rib ? "dark_oak_planks" : "deepslate_tiles" : rib ? "dark_oak_planks" : noise(x + k, z, 3.4, 52) > 0.72 ? SNOW : SKY);
            }
        }
        for (int x = -8; x <= -1; x++) for (int z = 17; z <= 29; z++) set(x, 20, z, x == -8 || x == -1 || z == 17 || z == 29 ? "dark_oak_planks" : (x + z) % 4 == 0 ? SNOW : "deepslate_tiles");
        for (int z = 19; z <= 27; z += 4) {
            fill(-5, 21, z, -4, 22, z + 1, CUT);
            fill(-5, 23, z, -4, 23, z + 1, "campfire lit=true signal_fire=false");
        }
    }

    private void conveyors() {
        floor(8, 44, 15, 41, "dark_oak_planks");
        hollow(8, 44, 15, 41, 11);
        wall(1, 44, 15, 41, 1, 11, 6, new int[]{4, 4, 1});
        wall(2, 41, 8, 44, 1, 11, 6, new int[]{4, 4, 1});
        wall(3, 8, 15, 41, 1, 11, 6);
        wall(0, 15, 8, 44, 1, 11, 6);
        // four teeth, glazed on the side the morning comes from
        for (int tooth = 0; tooth < 4; tooth++) {
            int x0 = 8 + tooth * 9;
            for (int z = 14; z <= 42; z++) {
                boolean end = z == 15 || z == 41, out = z < 15 || z > 41;
                for (int k = 0; k <= 8; k++) {
                    int x = x0 + 9 - k, half = 24 + k * 10 / 8 + 1, y = half / 2;         // in half blocks, from 12 up to 17
                    if (x > 45) continue;
                    boolean white = noise(x, z, 3.6, 53) > 0.6;
                    set(x, y, z, out ? "dark_oak_slab type=" + (half % 2 == 0 ? "bottom" : "double") : half % 2 == 0 ? "deepslate_tile_slab type=bottom" : white ? SNOW : "deepslate_tiles");
                    if (!out) for (int h = 12; h < y; h++) set(x, h, z, end ? BRICK : h == y - 1 ? LINING : AIR);
                }
                for (int h = 12; h <= 17; h++) if (!out) set(x0, h, z, end || Math.floorMod(z - 15, 4) == 0 || h == 12 || h == 17 ? "dark_oak_planks" : SKY);
            }
        }
    }

    private void boilerHouse() {
        floor(18, 44, -22, 14, BRICK);
        hollow(18, 44, -22, 14, 17);
        wall(0, -22, 18, 44, 1, 17, 6, new int[]{4, 5, 1}, new int[]{12, 4, 1});
        wall(1, 44, -22, 14, 1, 17, 6, new int[]{3, 6, 1}, new int[]{12, 4, 1});
        wall(2, 14, 18, 44, 1, 17, 6, new int[]{13, 3, 1});
        gable(true, 18, 44, -22, -5, 18, (x, y, z) -> BRICK);
        gable(true, 18, 44, -3, 14, 18, (x, y, z) -> BRICK);
        fill(18, 18, -4, 45, 18, -4, CUT);
        // round lights in the two gables
        for (int z : new int[]{-13, 5}) {
            along(1, 44, z, z);
            for (int x = -2; x <= 2; x++) for (int y = -2; y <= 2; y++) if (Math.hypot(x, y) < 2.5) set(x, 22 + y, 0, PANE); else set(x, 22 + y, 0, "polished_granite");
            rest();
        }
    }

    /** Three storeys of clerks: brick below, timber above, and a bay from where one sees who comes over the bridge. */
    private void offices() {
        floor(27, 43, -42, -23, LINING);
        hollow(27, 43, -42, -23, 15);
        wall(0, -42, 27, 43, 1, 10, 5, new int[]{2, 3, 1}, new int[]{7, 3, 1});
        wall(1, 43, -42, -23, 1, 10, 6, new int[]{2, 3, 1}, new int[]{7, 3, 1});
        wall(3, 27, -42, -23, 1, 10, 6, new int[]{2, 3, 1}, new int[]{7, 3, 1});
        // the upper storey stands out all round
        Brush timber = timbered(35, 4);
        for (int x = 26; x <= 44; x++) for (int z = -43; z <= -22; z++) {
            boolean ex = x == 26 || x == 44, ez = z == -43;
            set(x, 11, z, ex || ez ? "dark_oak_log axis=" + (ez ? "x" : "z") : LINING);
            if (ex || ez) for (int y = 12; y <= 15; y++) set(x, y, z, ex && ez ? POST : y == 15 ? "dark_oak_log axis=" + (ez ? "x" : "z") : Math.floorMod(ez ? x - 35 : z + 33, 4) == 0 ? POST : "frostbound:gingerbread_bricks");
        }
        for (int i = 0; i < 4; i++) {
            along(0, -43, 29 + 4 * i, 29 + 4 * i);
            for (int y = 13; y <= 14; y++) for (int dx = 0; dx <= 0; dx++) set(dx, y, 0, PANE);
            rest();
        }
        for (int s : new int[]{1, 3}) for (int z = -39; z <= -27; z += 4) for (int w = 0; w <= 1; w++) for (int y = 13; y <= 14; y++) {
            along(s, s == 1 ? 44 : 26, z, z);
            set(0, y, 0, PANE);
            rest();
        }
        for (int x : new int[]{26, 44}) for (int z : new int[]{-41, -34, -27}) set(x, 10, z, "dark_oak_stairs half=top facing=" + (x == 26 ? E : W));
        for (int x : new int[]{29, 35, 41}) set(x, 10, -43, "dark_oak_stairs half=top facing=south");
        gable(false, 26, 44, -43, -22, 16, (x, y, z) -> z > -30 ? BRICK : Math.abs(x - 35) <= 1 && y >= 18 && y <= 21 ? PANE : timber.at(x, y, z));
        // the bay
        for (int x = 32; x <= 38; x++) for (int z = -46; z <= -43; z++) {
            boolean edge = Math.abs(x - 35) == 3 || z == -46;
            if (Math.abs(x - 35) == 3 && z == -46) continue;
            set(x, 5, z, "dark_oak_planks");
            for (int y = 6; y <= 9; y++) set(x, y, z, edge ? y == 6 || Math.abs(x - 35) == 3 && z == -45 ? "dark_oak_planks" : PANE : AIR);
            set(x, 10, z, edge ? "deepslate_tile_stairs half=bottom facing=" + (z == -46 ? S : x < 35 ? E : W) : "deepslate_tiles");
        }
        for (int x : new int[]{33, 35, 37}) set(x, 4, -44, "dark_oak_stairs half=top facing=south");
    }

    private void wheelHouse() {
        floor(-43, -18, -43, -9, LINING);
        hollow(-43, -18, -43, -9, 19);
        wall(0, -43, -43, -18, 1, 20, 6, new int[]{3, 4, 1}, new int[]{10, 3, 1}, new int[]{16, 3, 1});
        wall(3, -43, -43, -9, 1, 19, 6, new int[]{3, 4, 1}, new int[]{10, 3, 1}, new int[]{15, 3, 1});
        wall(1, -18, -43, -9, 1, 19, 6, new int[]{15, 3, 1});
        wall(2, -9, -43, -18, 1, 19, 6);
        Brush timber = timbered(-31, 4);
        gable(false, -43, -18, -43, -22, 21, (x, y, z) -> z == -22 ? BRICK : y >= 24 && y <= 27 && (Math.abs(x + 27) <= 1 || Math.abs(x + 34) <= 1) || y >= 29 && y <= 30 && x >= -31 && x <= -30 ? PANE : timber.at(x, y, z));
        fill(-43, DECK, -21, -18, DECK, -9, "polished_andesite");
    }

    /** Where the river runs: long and high, with a lantern of glass on the ridge and windows in the slopes. */
    private void hall() {
        floor(-17, 17, -34, 8, "frostbound:mint_sugar_grass");
        hollow(-17, 17, -34, 8, 13);
        wall(0, -34, -17, 17, 1, 13, 6);
        wall(1, 17, -34, 8, 1, 13, 7);
        wall(3, -17, -34, 8, 1, 13, 7);
        wall(2, 8, -17, 17, 1, 13, 6);
        for (int k = 0; k <= 10; k++) for (int z = -35; z <= 9; z++) for (int s : new int[]{-1, 1}) {
            int x = s * (18 - k), y = 14 + k;
            boolean rake = z < -34 || z > 8, white = noise(k * 1.2 + s * 30, z, 3.4, 61) > 0.62, light = k >= 3 && k <= 8 && !rake && Math.floorMod(z + 34, 7) >= 2 && Math.floorMod(z + 34, 7) <= 5;
            set(x, y, z, light ? SKY : white && !rake ? SNOW : (rake ? "dark_oak_stairs" : "deepslate_tile_stairs") + " half=bottom facing=" + (s < 0 ? E : W));
            if (!rake && !light) soft(x - s, y, z, LINING);
            if (z == -34 || z == 8) for (int in = -17 + k; in <= 17 - k; in++) soft(in, y, z, BRICK);
            else if (!rake) for (int in = -16 + k; in <= 16 - k; in++) soft(in, y, z, AIR);
        }
        // the lantern
        for (int z = -34; z <= 8; z++) for (int s : new int[]{-1, 1}) for (int y = 25; y <= 27; y++) set(s * 7, y, z, Math.floorMod(z + 34, 6) == 0 || y == 27 ? "dark_oak_planks" : SKY);
        for (int k = 0; k <= 8; k++) for (int z = -35; z <= 9; z++) for (int s : new int[]{-1, 1}) {
            int x = s * (8 - k), y = 28 + k / 2;
            boolean rake = z < -34 || z > 8, white = noise(x, z, 3.4, 62) > 0.55;
            set(x, y, z, k % 2 == 0 ? (rake ? "dark_oak" : "deepslate_tile") + "_slab type=bottom" : rake ? "dark_oak_planks" : white ? SNOW : "deepslate_tiles");
            if (k > 1 && !rake) set(x, y - 1, z, LINING);
        }
        for (int z : new int[]{-34, 8}) for (int y = 25; y <= 31; y++) for (int x = -6; x <= 6; x++) if (Math.abs(x) < 8 - 2 * (y - 28)) soft(x, y, z, BRICK);
        // a round window high up in the front
        along(0, -34, 0, 0);
        for (int x = -4; x <= 4; x++) for (int y = -4; y <= 4; y++) {
            double d = Math.hypot(x, y);
            if (d < 4.4) set(x, 24 + y, 0, d > 3.4 ? "polished_granite" : x == 0 || y == 0 ? "dark_oak_planks" : PANE);
        }
        rest();
    }

    /** The low front on both sides of the gate. */
    private void wings() {
        for (int s : new int[]{-1, 1}) {
            int a = s < 0 ? -14 : 7, b = s < 0 ? -7 : 18;
            floor(a, b, -41, -35, LINING);
            fill(a, 1, -40, b, 6, -35, AIR);
            wall(0, -41, a, b, 1, 6, s < 0 ? 7 : 5, new int[]{2, 4, 1});
            if (s > 0) wall(1, 18, -41, -35, 1, 6, 6, new int[]{2, 4, 1});
            for (int k = 0; k <= 7; k++) for (int x = a; x <= b + (s > 0 ? 1 : 0); x++) {
                boolean white = noise(x, k, 3, 63) > 0.58;
                set(x, 7 + k, -42 + k, white ? SNOW : "deepslate_tile_stairs half=bottom facing=south");
                if (x >= a && x <= b) for (int z = -41 + k; z <= -35; z++) soft(x, 7 + k, z, x == 18 ? BRICK : k > 0 || z > -41 ? LINING : BRICK);
            }
        }
    }

    // ---- what stands out ----

    private void tower() {
        int cx = -19, cz = -34;
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
            boolean ex = Math.abs(x) == 4, ez = Math.abs(z) == 4;
            for (int y = 0; y <= 30; y++) set(cx + x, y, cz + z, ex || ez ? y < 3 || y == 14 || y == 23 ? DARK : BRICK : y == 0 ? LINING : AIR);
        }
        for (int x : new int[]{-5, 5}) for (int z : new int[]{-5, 5}) for (int y = 1; y <= 29; y++) {
            set(cx + x, y, cz + z, y < 3 ? DARK : BRICK);
            set(cx + x, y, cz + z - Integer.signum(z), y < 3 ? DARK : BRICK);
            set(cx + x - Integer.signum(x), y, cz + z, y < 3 ? DARK : BRICK);
        }
        for (int d = 0; d < 4; d++) for (int sill : new int[]{9, 17, 25}) {
            along(d, d == 0 ? cz - 4 : d == 2 ? cz + 4 : d == 1 ? cx + 4 : cx - 4, (d & 1) == 0 ? cx : cz, (d & 1) == 0 ? cx : cz);
            window(0, sill, 3, 0);
            rest();
        }
        // the clock stage
        mass(Plan.SQUARE, cx, cz, 31, 31, y -> 5.4, (x, y, z) -> "dark_oak_planks");
        mass(Plan.SQUARE, cx, cz, 32, 39, y -> 5.4, (x, y, z) -> {
            boolean ex = Math.abs(x - cx) == 5, ez = Math.abs(z - cz) == 5;
            return ex && ez ? POST : ex || ez ? BRICK : AIR;
        });
        for (int d = 0; d < 4; d++) clock(d, d == 0 ? cz - 5 : d == 2 ? cz + 5 : d == 1 ? cx + 5 : cx - 5, (d & 1) == 0 ? cx : cz, 36, 3.1);
        mass(Plan.SQUARE, cx, cz, 40, 40, y -> 6.4, (x, y, z) -> "dark_oak_planks");
        mass(Plan.SQUARE, cx, cz, 41, 43, y -> 4.4, (x, y, z) -> {
            int a = Math.abs(x - cx), b = Math.abs(z - cz);
            return a == 4 && b == 4 || Math.max(a, b) == 4 && Math.min(a, b) == 1 ? POST : y == 43 && Math.max(a, b) == 4 ? "dark_oak_planks" : a == 0 && b == 0 ? "ochre_froglight axis=y" : AIR;
        });
        spire(Plan.SQUARE, cx, cz, 6.4, 44, 16, 1.25, (x, y, z) -> noise(x + y, z - y, 3.2, 64) > 0.62 ? SNOW : "deepslate_tiles");
        set(cx, 60, cz, BRASS);
        set(cx, 61, cz, "lightning_rod facing=up");
    }

    /** Red and white candy, set in brass, wide enough for a cart and never closed. */
    private void gatehouse() {
        floor(-6, 6, -44, -34, "polished_granite");
        fill(-5, 1, -43, 5, 11, -34, AIR);
        for (int s : new int[]{1, 3}) wall(s, s == 1 ? 6 : -6, -44, -35, 1, 11, 5, new int[]{8, 3, 0});
        wall(0, -44, -6, 6, 1, 11, 6);
        gable(false, -6, 6, -44, -36, 12, (x, y, z) -> BRICK);
        int[] wide = {7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 6, 6, 5, 4, 4, 3, 2, 2, 1, 1, 0};
        for (int y = 1; y < wide.length; y++) for (int x = -wide[y]; x <= wide[y]; x++) {
            int a = Math.abs(x), open = y <= 6 ? 3 : y == 7 ? 2 : y == 8 ? 1 : -1;
            if (a <= open) { for (int z = -47; z <= -44; z++) set(x, y, z, AIR); continue; }
            int above = y + 1 < wide.length ? wide[y + 1] : -1;
            boolean edge = a >= wide[y] || a > above || a == open + 1;
            String candy = Math.floorMod(y + a, 4) < 2 ? RED : WHITE;
            set(x, y, -46, edge ? BRASS : candy);
            set(x, y, -45, edge && a != open + 1 ? BRASS : candy);
            if (edge && a >= wide[y]) set(x, y, -47, y < 2 ? DARK : BRASS);
        }
        for (int s : new int[]{-1, 1}) {
            set(s * 7, 10, -47, BRASS);
            set(s * 7, 11, -47, LAMP);
            set(s * 5, 8, -47, HUNG);
            set(s * 5, 9, -47, "dark_oak_slab type=top");
        }
        set(0, 21, -46, LAMP);
        for (int x = -2; x <= 2; x++) set(x, x == 0 ? 11 : 12, -47, "frostbound:festive_garland facing=north");
    }

    private void chimneys() {
        chimney(22, -29, 4.3, 3.0, 1, 51, true);
        chimney(39, 8, 2.8, 2.2, 18, 40, false);
        chimney(30, 8, 2.8, 2.2, 18, 36, false);
        chimney(-13, 18, 2.2, 1.6, 11, 25, false);
        chimney(-13, 28, 2.2, 1.6, 11, 28, false);
    }

    private void wheels() {
        for (int z : new int[]{-45, -44}) set(-36, 14, z, BRASS);
        gear(-36, 14, -46, 7, "z", false);
        // the great wheel on the roof stands in a trestle of its own
        int cx = -13, cy = 34, cz = -24;
        for (int s : new int[]{-1, 1}) for (int leg : new int[]{-1, 1}) for (int k = 0; k <= 14; k++) {
            int x = cx + leg * (k * 2 / 5), y = cy - k;
            if (open(x, y, cz + 2 * s)) set(x, y, cz + 2 * s, BEAM + " axis=y");
        }
        for (int z = -2; z <= 2; z++) if (z != 0) set(cx, cy, cz + z, z == -2 || z == 2 ? BRASS : "stripped_spruce_log axis=z");
        gear(cx, cy, cz, 8, "z", true);
    }

    private void station() {
        // the platform goes on beyond the wall, on posts that stand in the cloud
        fill(-60, DECK, -20, -44, DECK, -10, (x, y, z) -> z == -20 || z == -10 || x % 6 == 0 ? BEAM + " axis=" + (x % 6 == 0 && z != -20 && z != -10 ? "z" : "x") : LINING);
        for (int x : new int[]{-59, -52}) for (int z : new int[]{-19, -11}) for (int y = -2; y < DECK; y++) soft(x, y, z, y % 7 == 0 ? CUT : POST);
        // a roof of glass on iron arches
        for (int x = -50; x <= -19; x++) for (int a = -7; a <= 7; a++) {
            double h = Math.sqrt(Math.max(0, 7.4 * 7.4 - a * a)), next = Math.sqrt(Math.max(0, 7.4 * 7.4 - (Math.abs(a) + 1) * (Math.abs(a) + 1)));
            int top = (int) Math.round(h), low = Math.abs(a) == 7 ? 1 : (int) Math.round(next) + 1;
            boolean rib = Math.floorMod(x, 5) == 0;
            for (int y = Math.min(low, top); y <= top; y++) set(x, DECK + 3 + y, -15 + a, rib ? CUT : noise(x, a * 2, 4, 66) > 0.7 ? SNOW : SKY);
            if (rib && Math.abs(a) == 7) for (int y = DECK + 1; y <= DECK + 3; y++) set(x, y, -15 + a, COPPER);
        }
    }

    private void spillway() {
        int cx = -27;
        for (int z = -48; z <= -43; z++) for (int x = -4; x <= 4; x++) for (int y = 2; y <= 9; y++) {
            boolean out = Math.abs(x) == 4 && (y == 2 || y == 9);
            if (out) continue;
            boolean shell = Math.abs(x) == 4 || y == 2 || y == 9 || Math.abs(x) == 3 && (y == 3 || y == 8);
            set(cx + x, y, z, shell ? z == -48 || z == -44 ? CUT : COPPER : y <= 5 ? CHOC : AIR);
        }
        for (int x = -2; x <= 2; x++) {
            set(cx + x, 5, -49, CHOC + " level=1");
            for (int y = 4; y >= -7; y--) set(cx + x, y, -49, CHOC + " level=8");
        }
        // the basin: eight sides of copper, always full
        for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) {
            double r = Plan.OCTAGON.reach(x, z);
            if (r > 6.2) continue;
            for (int y = -9; y <= -7; y++) set(cx + x, y, -53 + z, r > 5 ? y == -7 ? CUT : COPPER : y == -9 ? COPPER : CHOC);
        }
    }
}
