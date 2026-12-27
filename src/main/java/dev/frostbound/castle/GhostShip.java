package dev.frostbound.castle;

/**
 * The ship of Captain Frostbeard. It lies along X with its bow to +X, forty blocks from transom to stem, and Y 0 is the topmost block of water.
 *
 * <p>From the keel up: a hold, a lower deck, the open deck, and the cabin and the forecastle on top of that. Three masts carry what is left of the sails.
 */
abstract class GhostShip extends Canvas {
    protected static final String TIMBER = "frostbound:spectral_planks", BEAM = "frostbound:spectral_log axis=", ROPE = "frostbound:spectral_fence", SAIL = "frostbound:spectral_sail",
            GLIM = "frostbound:spectral_lantern", GLIMS = GLIM + " hanging=true", STEP = "frostbound:spectral_stairs", HALF = "frostbound:spectral_slab type=", PORT = "frostbound:spectral_window";
    /** Heights of the floors, and where the cabin ends and the forecastle begins. */
    private static final int HOLD = -4, LOWER = 1, DECK = 6, HIGH = 10, STERN = -20, BOW = 20, CABIN = -8, FORE = 11;
    private static final int[] MASTS = {14, 1, -12}, TOPS = {36, 43, 31};

    protected GhostShip(long seed, int reach, int down, int up) { super(seed, reach, down, up); }

    /** Half the width of the hull at x, y; less than nothing outside it. */
    private static double beam(double x, int y) {
        double stem = BOW - 0.55 * Math.max(0, DECK - y) + 0.25 * Math.max(0, y - DECK), back = STERN + Math.max(0, 1 - y) * 0.9;
        if (x > stem + 0.3 || x < back) return -1;
        double u = (x - STERN) / (stem - STERN), wide = u < 0.32 ? 0.8 + 0.2 * Math.sin(u / 0.32 * Math.PI / 2) : u < 0.58 ? 1 : Math.pow(Math.max(0, 1 - Math.pow((u - 0.58) / 0.42, 2)), 0.62);
        double depth = y >= DECK ? 1 - 0.012 * (y - DECK) : 1 - Math.pow((DECK - y) / 13.0, 2.6);
        return 6.2 * wide * depth;
    }

    private static boolean hull(int x, int y, int z) { return Math.abs(z) <= beam(x, y); }

    private static boolean rim(int x, int y, int z) {
        return hull(x, y, z) && !(hull(x + 1, y, z) && hull(x - 1, y, z) && hull(x, y, z + 1) && hull(x, y, z - 1));
    }

    /** How high the sides stand at x, the rail not counted. */
    private static int side(int x) { return x <= CABIN || x >= FORE ? HIGH + 1 : DECK + 1; }

    protected void ship(int at, int across, int gangway) {
        frame(at, 0, across, 0);
        hullAndDecks(gangway);
        stern();
        forecastle();
        for (int i = 0; i < 3; i++) mast(i);
        rigging();
        below();
        cabin();
        openDeck();
        frame(0, 0, 0, 0);
    }

    private void hullAndDecks(int gangway) {
        for (int x = STERN; x <= BOW + 3; x++) for (int y = -7; y <= HIGH + 1; y++) for (int z = -7; z <= 7; z++) {
            if (y > side(x) || !hull(x, y, z)) continue;
            boolean skin = rim(x, y, z) || y < DECK && !hull(x, y - 1, z);
            boolean floor = y == HOLD || y == LOWER || y == DECK || y == HIGH && (x <= CABIN || x >= FORE);
            // two wales run round the hull, and the timber between them is planked
            if (skin) set(x, y, z, (y == 2 || y == DECK || y == HIGH && side(x) > DECK + 1) && beam(x, y) > 1.2 ? BEAM + "x" : TIMBER);
            else if (floor) set(x, y, z, y == DECK && Math.floorMod(x, 9) == 5 || y == LOWER && Math.floorMod(x, 9) == 2 ? BEAM + "z" : TIMBER);
            else set(x, y, z, y < HOLD ? TIMBER : AIR);
        }
        // the rail
        for (int x = STERN; x <= BOW + 2; x++) for (int z = -7; z <= 7; z++) {
            int y = side(x);
            if (!rim(x, y, z)) continue;
            if (y == DECK + 1 && z < 0 && Math.abs(x - gangway) <= 1) {
                set(x, y, z, AIR);
                continue;
            }
            soft(x, y + 1, z, Math.floorMod(x, 5) == 1 ? BEAM + "y" : ROPE);
        }
        // ports along the lower deck, and what the ice has torn open on the far side
        for (int x = -15; x <= 13; x += 4) for (int s = -1; s <= 1; s += 2) {
            int z = s * (int) Math.floor(beam(x, 4));
            if (!get(x, 4, z).equals(TIMBER)) continue;
            set(x, 4, z, PORT);
        }
        for (int x = -4; x <= 9; x++) for (int y = 2; y <= 6; y++) {
            double d = Math.hypot((x - 2.5) / 4.6, (y - 3.6) / 2.4) + 0.55 * (hash(x, y, seed) - 0.5);
            int z = (int) Math.floor(beam(x, y));
            if (d < 0.72 && y < DECK) for (int k = z; k > z - 2; k--) if (rim(x, y, k)) set(x, y, k, AIR);
        }
        // the keel shows under the stem
        curve(0.4, 0.4, (x, y, z) -> BEAM + "y", new double[]{BOW - 7, -6, 0}, new double[]{BOW - 3, -1, 0}, new double[]{BOW, 5, 0}, new double[]{BOW + 2, 10, 0}, new double[]{BOW + 3, 13, 0});
    }

    private void stern() {
        int wide = (int) Math.floor(beam(STERN, 8));
        for (int z = -wide + 1; z < wide; z++) {
            set(STERN, 8, z, z % 2 == 0 ? BEAM + "y" : PORT);
            set(STERN, 9, z, z % 2 == 0 ? BEAM + "y" : PORT);
        }
        // a gallery under the windows, and a lower row of lights
        for (int z = -wide; z <= wide; z++) {
            set(STERN - 1, DECK, z, STEP + " half=top facing=east");
            set(STERN - 1, DECK + 1, z, Math.abs(z) == wide || z == 0 ? BEAM + "y" : ROPE);
            if (Math.abs(z) < wide && z % 2 != 0) set(STERN, 4, z, PORT);
        }
        for (int z = -wide; z <= wide; z++) set(STERN, HIGH + 1, z, Math.abs(z) == wide ? BEAM + "y" : TIMBER);
        for (int s = -1; s <= 1; s++) {
            int z = s * (wide - 1), y = HIGH + 2 + (s == 0 ? 1 : 0);
            set(STERN, y, z, BEAM + "y");
            set(STERN, y + 1, z, GLIM);
        }
    }

    private void forecastle() {
        // bulkheads that shut off the forecastle and the cabin from the open deck, each with a doorway
        for (int bulk : new int[]{CABIN, FORE}) for (int z = -6; z <= 6; z++) for (int y = DECK + 1; y < HIGH; y++) if (hull(bulk, y, z) && !rim(bulk, y, z))
            set(bulk, y, z, Math.abs(z) < 1 && y < HIGH - 1 ? AIR : Math.abs(z) == 3 && y == DECK + 2 ? PORT : TIMBER);
        for (int bulk : new int[]{CABIN, FORE}) for (int z = -5; z <= 5; z++) {
            if (Math.abs(z) >= 3 && Math.abs(z) <= 4) continue;                                                    // the ways up
            if (open(bulk, HIGH + 1, z)) set(bulk, HIGH + 1, z, Math.abs(z) == 5 || Math.abs(z) == 2 ? BEAM + "y" : ROPE);
        }
        for (int s = -1; s <= 1; s += 2) for (int w = 3; w <= 4; w++) for (int k = 0; k < 4; k++) {
            set(CABIN + 4 - k, DECK + 1 + k, s * w, STEP + " half=bottom facing=west");
            set(FORE - 4 + k, DECK + 1 + k, s * w, STEP + " half=bottom facing=east");
            for (int y = DECK + 1; y < DECK + 1 + k; y++) {
                set(CABIN + 4 - k, y, s * w, TIMBER);
                set(FORE - 4 + k, y, s * w, TIMBER);
            }
        }
        // the bowsprit, with the figure under it: something with antlers that nobody has named
        tube(new double[]{BOW - 1, 11, 0}, new double[]{BOW + 13, 18, 0}, 0.3, 0.3, (x, y, z) -> BEAM + "x");
        for (int y = 7; y <= 10; y++) set(BOW + 2 + (y > 8 ? 1 : 0), y, 0, "bone_block axis=y");
        set(BOW + 4, 10, 0, "bone_block axis=x");
        for (int s = -1; s <= 1; s += 2) {
            set(BOW + 3, 11, s, ROPE);
            set(BOW + 3, 11, 2 * s, ROPE);
            set(BOW + 3, 12, 2 * s, ROPE);
        }
    }

    // ---- masts, sails, ropes ----

    private void mast(int i) {
        int mx = MASTS[i], top = TOPS[i];
        for (int y = HOLD; y <= top; y++) set(mx, y, 0, BEAM + "y");
        for (int y = DECK + 1; y <= DECK + 2; y++) for (int d = 0; d < 4; d++) if (open(mx + DX[d], y, DZ[d]) && y == DECK + 1) set(mx + DX[d], y, DZ[d], STEP + " half=bottom facing=" + SIDES[d + 2 & 3]);
        int[][] yards = i == 0 ? new int[][]{{24, 7, 13}, {33, 5, 26}} : i == 1 ? new int[][]{{26, 8, 12}, {37, 6, 28}} : new int[][]{{27, 5, 17}};
        for (int[] yard : yards) square(mx, yard[0], yard[1], yard[2], i);
        if (i == 2) spanker(mx);
        // the masthead: a cap, a pole, and on the mainmast the nest
        if (i == 1) {
            int y = 39;
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) if (Math.abs(x) + Math.abs(z) < 4) {
                if (x != 0 || z != 0) set(mx + x, y, z, TIMBER);
                if (Math.max(Math.abs(x), Math.abs(z)) == 2) set(mx + x, y + 1, z, Math.abs(x) + Math.abs(z) == 3 ? BEAM + "y" : ROPE);
            }
            for (int s = -1; s <= 1; s += 2) {
                set(mx + 2 * s, y + 2, s, GLIM);
                set(mx - 2 * s, y + 2, s, GLIM);
            }
        } else for (int d = 0; d < 4; d++) set(mx + DX[d], top - 5, DZ[d], HALF + "top");
        for (int k = 1; k <= 3; k++) set(mx, top + k, 0, ROPE);
    }

    /** What the years have left of a square sail that bellies toward the bow. The yards are braced round, so that it can be seen from the pier as well. */
    private void square(int mx, int yard, int half, int foot, int i) {
        for (int z = -half - 1; z <= half + 1; z++) {
            set(mx + 1 + braced(z), yard, z, BEAM + "z");
            if (z > -half - 1 && braced(z - 1) != braced(z)) set(mx + 1 + braced(z - 1), yard, z, BEAM + "z");
        }
        int tall = yard - foot;
        for (int y = foot; y < yard; y++) for (int z = -half; z <= half; z++) {
            double v = (yard - y) / (double) tall, belly = Math.sin(Math.PI * Math.pow(v, 0.8)) * Math.sqrt(Math.max(0, 1 - Math.pow(z / (half + 1.0), 2)));
            double worn = 0.72 * noise(z + i * 31, y * 1.15, 3.1, seed + yard) + 0.28 * hash(z, y, seed + yard);
            if (worn > 0.97 - 0.46 * Math.pow(v, 1.4)) continue;
            int x = mx + 1 + (int) Math.round(BRACE * z + 2.9 * belly);
            soft(x, y, z, SAIL);
            // no gap where the cloth steps from one row to the next
            double before = Math.sin(Math.PI * Math.pow(v, 0.8)) * Math.sqrt(Math.max(0, 1 - Math.pow((z - 1) / (half + 1.0), 2)));
            int last = mx + 1 + (int) Math.round(BRACE * (z - 1) + 2.9 * before);
            if (z > -half) for (int k = Math.min(x, last) + 1; k < Math.max(x, last) + (last < x ? 0 : 1); k++) soft(k, y, z, SAIL);
        }
    }

    private static final double BRACE = 0.62;

    private static int braced(int z) { return (int) Math.round(BRACE * z); }

    /** The sail behind the mizzen, along the ship. */
    private void spanker(int mx) {
        tube(new double[]{mx - 1, 14, 0}, new double[]{mx - 10, 15, 0}, 0.3, 0.3, (x, y, z) -> BEAM + "x");
        tube(new double[]{mx - 1, 23, 0}, new double[]{mx - 7, 27, 0}, 0.3, 0.3, (x, y, z) -> BEAM + "x");
        for (int x = mx - 9; x < mx; x++) for (int y = 15; y <= 27; y++) {
            double t = (mx - x) / 9.0, high = 23 + 4 * t * 1.2 - (t > 0.7 ? (t - 0.7) * 26 : 0);
            if (y >= high || 0.7 * noise(x, y, 3, seed + 5) + 0.3 * hash(x, y, seed + 5) > 0.76) continue;
            soft(x, y, 0, SAIL);
        }
    }

    /** A rope as a stair of rails, one step along the grid at a time. */
    private void rope(int x1, int y1, int z1, int x2, int y2, int z2) {
        int n = Math.max(1, 2 * Math.max(Math.abs(x2 - x1), Math.max(Math.abs(y2 - y1), Math.abs(z2 - z1))));
        int x = x1, y = y1, z = z1;
        soft(x, y, z, ROPE);
        for (int i = 1; i <= n; i++) {
            double t = i / (double) n;
            int nx = (int) Math.round(x1 + (x2 - x1) * t), ny = (int) Math.round(y1 + (y2 - y1) * t), nz = (int) Math.round(z1 + (z2 - z1) * t);
            while (x != nx) soft(x += Integer.signum(nx - x), y, z, ROPE);
            while (z != nz) soft(x, y, z += Integer.signum(nz - z), ROPE);
            while (y != ny) soft(x, y += Integer.signum(ny - y), z, ROPE);
        }
    }

    private void rigging() {
        rope(BOW + 12, 18, 0, MASTS[0] + 1, TOPS[0] - 1, 0);
        rope(MASTS[0] - 1, TOPS[0] - 6, 0, MASTS[1] + 3, TOPS[1] - 4, 0);
        rope(MASTS[1] - 3, TOPS[1] - 4, 0, MASTS[2] + 1, TOPS[2] - 1, 0);
        rope(MASTS[2] - 1, TOPS[2], 0, STERN + 1, HIGH + 5, 0);
        for (int i = 0; i < 3; i++) for (int s = -1; s <= 1; s += 2) for (int k = 0; k < 2; k++) {
            int x = MASTS[i] - 1 - 3 * k, y = side(x) + 2, z = s * (int) Math.floor(beam(x, side(x)));
            rope(x, y, z, MASTS[i] - 1, TOPS[i] - 11 + 3 * k, s);
        }
        // a rag of a jib on the forestay
        for (int x = BOW - 3; x <= BOW + 10; x++) for (int y = 13; y <= 28; y++) {
            double low = 14 + 0.35 * (x - BOW + 3), high = TOPS[0] - 3 - (x - MASTS[0]) * (TOPS[0] - 19.0) / (BOW + 11 - MASTS[0]);
            if (y < low || y > high - 2 || 0.7 * noise(x, y, 2.8, seed + 9) + 0.3 * hash(x, y, seed + 9) > 0.66) continue;
            soft(x, y, 0, SAIL);
        }
    }

    // ---- inside ----

    private void ladder(int x, int z, int from, int to, String facing) {
        for (int y = from; y <= to; y++) set(x, y, z, "ladder facing=" + facing);
    }

    private void below() {
        // hatches: from the deck to the lower deck, and from there to the hold
        // the hole begins over the third step already, where a head would otherwise meet the deck
        for (int x = -4; x <= -2; x++) for (int z = -1; z <= 1; z++) set(x, DECK, z, AIR);
        for (int x = -5; x <= -1; x++) for (int z = -2; z <= 2; z++) if (Math.abs(z) == 2 || x == -5 || x == -1 && z == 1) soft(x, DECK + 1, z, HALF + "bottom");
        for (int k = 0; k < 5; k++) for (int z = -1; z <= 0; z++) {
            set(-6 + k, LOWER + 1 + k, z, STEP + " half=bottom facing=east");
            for (int y = LOWER + 1; y < LOWER + 1 + k; y++) set(-6 + k, y, z, TIMBER);
        }
        for (int x = 5; x <= 6; x++) for (int z = -1; z <= 1; z++) set(x, LOWER, z, AIR);
        for (int y = HOLD + 1; y <= LOWER; y++) set(7, y, 0, BEAM + "y");
        ladder(6, 0, HOLD + 1, LOWER, W);

        // the lower deck: the crew's hammocks aft, the galley forward
        for (int s = -1; s <= 1; s += 2) for (int x : new int[]{-16, -12}) {
            for (int k = 0; k < 3; k++) set(x + k, LOWER + 2, 3 * s, k == 0 ? "frostbound:rimed_hide_slab type=bottom" : "frostbound:rimed_hide_slab type=bottom");
            set(x - 1, LOWER + 2, 3 * s, ROPE);
            set(x - 1, LOWER + 1, 3 * s, BEAM + "y");
            set(x + 3, LOWER + 2, 3 * s, ROPE);
            set(x + 3, LOWER + 1, 3 * s, BEAM + "y");
        }
        set(-18, LOWER + 1, 1, "barrel facing=up");
        chest(-18, LOWER + 1, 0, "ship_crew", E);
        set(10, LOWER + 1, -2, "smoker facing=west");
        set(10, LOWER + 1, -1, "cauldron");
        set(10, LOWER + 1, 1, "spruce_slab type=top");
        set(10, LOWER + 1, 2, "spruce_slab type=top");
        set(10, LOWER + 2, 1, "frostbound:cocoa_mugs");
        chest(11, LOWER + 1, 0, "ship_galley", W);
        for (int[] g : new int[][]{{-14, 0}, {-7, 3}, {3, -3}, {9, 0}}) set(g[0], DECK - 1, g[1], GLIMS);
        set(0, LOWER + 1, -4, "skeleton_skull rotation=5");
        set(2, LOWER + 1, 4, "barrel facing=south");
        set(2, LOWER + 2, 4, "barrel facing=up");
        set(3, LOWER + 1, 4, "frostbound:wax_sealed_crate");

        // the hold: what was taken in two winters, and ice where the sea came in
        for (int x = -15; x <= 13; x++) for (int z = -3; z <= 3; z++) {
            if (!open(x, HOLD + 1, z) || !full(cell(ox + x, HOLD, oz + z))) continue;
            double n = noise(x, z, 3.4, seed + 21);
            if (x > 8 || n > 0.8) {
                set(x, HOLD, z, "packed_ice");
                if (x > 10) set(x, HOLD + 1, z, "packed_ice");
            } else if (Math.abs(z) >= 1 && n < 0.46 && (x < 3 || Math.abs(z) > 1)) {
                String thing = CARGO[rng.nextInt(CARGO.length)];
                set(x, HOLD + 1, z, thing);
                if (chance(0.36) && full(cell(ox + x, HOLD + 1, oz + z))) set(x, HOLD + 2, z, CARGO[rng.nextInt(CARGO.length)]);
            }
        }
        chest(-13, HOLD + 1, 0, "ship_treasure", E);
        chest(-6, HOLD + 1, -1, "ship_hold", S);
        chest(1, HOLD + 1, 1, "ship_hold", N);
        set(-9, LOWER - 1, 0, GLIMS);
        set(2, LOWER - 1, 0, GLIMS);
        stand(-3, HOLD + 1, 0, "corsair", E);
        stand(-9, LOWER + 1, 0, "corsair", E);
        stand(5, LOWER + 1, 2, "wraith", N);
    }

    private static final String[] CARGO = {"barrel facing=up", "barrel facing=north", "frostbound:wax_sealed_crate", "spruce_log axis=x", "frostbound:cocoa_crate", "frostbound:marshmallow_crate", "frostbound:red_gift_block",
            "frostbound:green_gift_block", "frostbound:gold_gift_block", "frostbound:elf_gift_crate", "hay_block axis=x", "composter", "frostbound:toy_block_a", "coal_block"};

    /** The captain's cabin: his bed, his charts, and what he keeps to himself. */
    private void cabin() {
        int f = DECK + 1;
        for (int x = STERN + 3; x <= CABIN - 2; x++) for (int z = -1; z <= 1; z++) set(x, f, z, Math.abs(z) == 1 || x == STERN + 3 || x == CABIN - 2 ? "cyan_carpet" : "light_gray_carpet");
        for (int z = -1; z <= 1; z++) set(-15, f, z, z == 0 ? "cartography_table" : "spruce_slab type=top");
        set(-15, f + 1, -1, "frostbound:frozen_lantern");
        set(-15, f + 1, 1, "candle candles=3 lit=true");
        set(-17, f, 0, "spruce_stairs half=bottom facing=west");
        book(-13, f, -3, "frostbeards_log", E);
        set(-18, f, 3, "cyan_bed part=head facing=west");
        set(-17, f, 3, "cyan_bed part=foot facing=west");
        chest(-15, f, 4, "captain_cabin", N);
        set(-14, f, 4, "bookshelf");
        set(-14, f + 1, 4, angel(hash(3, 9, seed)));
        for (int y = f; y < HIGH; y++) set(-12, y, -4, "bookshelf");
        set(-11, f, -4, "frostbound:gold_bar_stack layers=3");
        set(-18, f, -3, "frostbound:gold_bar_stack layers=2");
        set(-18, f, -2, "decorated_pot");
        set(-13, HIGH - 1, 0, GLIMS);
        set(-18, HIGH - 1, 0, GLIMS);
        mark(-10, f, -3, "weapon_rack", S);
        stand(-10, f, 2, "corsair", E);
    }

    private void openDeck() {
        int f = DECK + 1;
        // the wheel stands on the high deck, behind the mizzen
        set(-15, HIGH + 1, 0, BEAM + "y");
        set(-14, HIGH + 1, 0, "spruce_trapdoor facing=east half=bottom open=true");
        set(-15, HIGH + 2, 0, "spruce_trapdoor facing=east half=bottom open=false");
        // both on a post, at eye level and above the bulwark, with a gap in the rail before them; the one in the bows stands beside the bowsprit
        for (int x = -18; x <= -16; x++) for (int z = -7; z <= -4; z++) set(x, HIGH + 2, z, AIR);
        for (int x = 17; x <= BOW + 3; x++) for (int z = -3; z <= -1; z++) set(x, HIGH + 2, z, AIR);
        set(-17, HIGH + 1, -2, BEAM + "y");
        mark(-17, HIGH + 2, -2, "ice_ballista", N);
        set(16, HIGH + 1, -2, BEAM + "y");
        mark(16, HIGH + 2, -2, "ice_ballista", E);
        for (int[] g : new int[][]{{-6, -5}, {5, 5}, {-6, 5}}) if (get(g[0], f + 1, g[1]).equals(ROPE) || get(g[0], f + 1, g[1]).startsWith(BEAM)) set(g[0], f + 2, g[1], GLIM);
        set(8, f, 0, "barrel facing=up");
        set(9, f, 0, "barrel facing=east");
        set(9, f, 1, "frostbound:hanging_fishing_net axis=x");
        set(4, f, -2, "barrel facing=up");
        set(3, f, 3, "frostbound:wax_sealed_crate");
        set(13, f, -2, "frostbound:wax_sealed_crate");
        chest(17, f, 0, "ship_crew", W);
        set(15, HIGH - 1, 0, GLIMS);
        stand(-2, f, 4, "corsair", N);
        stand(6, f, -3, "corsair", N);
        stand(-16, HIGH + 1, 2, "corsair_shot", N);
        stand(14, HIGH + 1, 2, "corsair_shot", N);
        stand(4, f + 14, -6, "wraith", N);
        stand(MASTS[1], 41, 1, "archer", N);
    }

    /** From the pier up to the gap in the rail, half a step at a time. {@code from} and {@code to} are along the ship; the planks lie outside its side at z. */
    protected void gangplank(int from, int to, int y1, int z1, int z2, int walk) {
        int d = Integer.signum(to - from), n = Math.abs(to - from);
        for (int i = 0; i <= n; i++) {
            double high = Math.min(walk, y1 + 0.5 * i);
            int y = (int) Math.ceil(high) - 1;
            for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) set(from + d * i, y, z, high == Math.floor(high) ? HALF + "top" : HALF + "bottom");
            if (i % 4 == 2 && i < n) set(from + d * i, y + 1, z1, ROPE);
        }
    }
}
