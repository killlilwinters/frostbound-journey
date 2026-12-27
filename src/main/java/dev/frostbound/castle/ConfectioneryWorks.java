package dev.frostbound.castle;

import java.util.ArrayList;
import java.util.Arrays;

/**
 * The Solstice Confectionery Works with everything in it: a brick factory on a cloud of its own, where all that is sweet in the world below comes from.
 *
 * <p>One goes round it once: gate, river hall, boiler room, conveyor floor, ovens, tempering wing, treasury, and from there up the tower to the station on the roof.
 * What moves, opens and lights up in it is looked after by the works keeper; the places it needs are named here.
 */
public final class ConfectioneryWorks extends WorksShell {
    private static final String GRATE = "iron_trapdoor half=top", BARS = "iron_bars", STONE = "frostbound:milk_chocolate_stone", WAFER = "frostbound:graham_wafer_stone", TURF = "frostbound:mint_sugar_grass",
            CARAMEL = "frostbound:liquid_caramel", GLASS = "glass", MALLOW = "frostbound:marshmallow_block", PINK_MALLOW = "frostbound:pink_marshmallow_block", GARLAND = "frostbound:festive_garland facing=",
            STEP = "waxed_cut_copper_stairs half=bottom facing=", TREAD = "dark_oak_stairs half=bottom facing=", BULB = "waxed_copper_bulb lit=false", JOINT = "frostbound:copper_pipe_joint",
            PIPE = "frostbound:glass_fluid_pipe contents=empty", SHUTTER = "frostbound:steam_shutter", PLATE = "frostbound:vault_plate", RIB = "frostbound:vault_rib", BELT = "frostbound:sweet_conveyor facing=",
            TOUGH = "frostbound:tempered_chocolate_bricks", GOLD = "gold_block", COLD_LAMP = "frostbound:ice_lantern";

    /** The three wheels that let the steam in, the way they look, and the lamp above each. */
    public static final int[][] VALVES = {{33, -2, -12, 3}, {19, 9, -13, 1}, {37, 9, -21, 2}};
    /** The shutter between the boilers and the conveyors, and the doors of the vault, as two corners each. */
    public static final int[][] SHUTTER_BOX = {{29, 1, 14}, {31, 4, 14}}, VAULT_BOX = {{-34, 1, -8}, {-28, 7, -8}};
    public static final int[] LOCK = {-31, 4, -8}, CHEST = {-31, 3, -26}, LEVER = {-46, 21, -18}, SMOKE = {22, 51, -29}, FURNACE = {33, -4, -12}, GOBLINS = {26, 2, 28}, FOREMAN = {-31, 1, 0};
    /** The four taps of the frozen wing, x, z and side; they sit two blocks above its floor. And the spout, as two corners. */
    public static final int[][] STEAM_TAPS = {{-44, 26, 1}, {-18, -3, 3}, {-24, 29, 0}, {-44, 1, 1}}, SPOUT = {{-29, 1, 0}, {-19, 12, 7}};
    /** Where the engine of the Sky-Rail stands when it is at home, nose to the west. */
    public static final int[] STATION = {-31, 21, -15};
    /** The warm room, the hall of the goblins and the frozen wing, as two corners each. */
    public static final int[][] OVENS = {{-16, 0, 9}, {7, 12, 37}}, BELTS = {{8, 0, 15}, {44, 13, 41}}, FROZEN = {{-45, 0, -8}, {-17, 18, 30}}, BOILERS = {{18, -6, -22}, {44, 20, 14}};
    /** The great chimney and the two of the boiler house. Only over the ovens there is smoke. */
    public static final int[][] COLD = {SMOKE, {39, 40, 8}, {30, 36, 8}};
    private static final double[][] RIVER = {{-11, 5}, {-5, 0.5}, {5, -3}, {10, -9}, {8, -16}, {0, -20}, {-8, -22.5}, {-19, -26}};

    public ConfectioneryWorks() {
        riverHall();
        lodges();
        offices(5);
        boilerRoom();
        beltHall();
        ovenRoom();
        crates(OVENS, "marshmallow");
        crates(BELTS, "cocoa");
        temperingWing();
        treasury();
        engineRoom();
        stairs();
        platform();
        yards();
        for (int[] top : COLD) set(top[0], top[1], top[2], "campfire lit=false signal_fire=true");
        strings(STRINGS, 3, "deepslate_tile", "dark_oak", "brick_stairs");
        finish();
    }

    // ---- small things ----

    /** A chain from y up to whatever roof there is over it. */
    private void chainUp(int x, int y, int z) { while (y < up && open(x, y, z)) set(x, y++, z, CHAIN); }

    private void hang(int x, int top, int low, int z, String lamp) {
        toRoof(x, top + 1, z);
        for (int y = top; y > low; y--) soft(x, y, z, CHAIN);
        set(x, low, z, lamp);
    }

    /** Goes on with a chain that began lower down, if there is a roof over it at all. */
    private void toRoof(int x, int y, int z) {
        int end = y;
        while (end < up && open(x, end, z)) end++;
        if (end < up) for (; y < end; y++) set(x, y, z, CHAIN);
    }

    /** The same for a pipe two blocks thick: up to the roof over each quarter of it. */
    private void ductToRoof(int x, int y, int z) {
        for (int a = 0; a <= 1; a++) for (int b = 0; b <= 1; b++) {
            int end = y;
            while (end < up && open(x + a, end, z + b)) end++;
            if (end < up) for (int h = y; h < end; h++) set(x + a, h, z + b, COPPER);
        }
    }

    /** A lamp under a bracket on the wall that lies on side {@code d} of it. */
    private void sconce(int x, int y, int z, int d, String lamp) {
        if (!open(x, y, z) || !open(x, y + 1, z) || !full(cell(x + DX[d], y + 1, z + DZ[d]))) return;
        set(x, y + 1, z, "dark_oak_fence");                                                                   // joined to the wall; under a stair a lantern does not hold
        set(x, y, z, lamp + " hanging=true");
    }

    /** Lamps along the four walls of a room, every {@code gap} blocks. */
    private void sconces(int x1, int x2, int y, int z1, int z2, int gap, String lamp) {
        for (int x = x1 + gap / 2; x <= x2; x += gap) { sconce(x, y, z1, 0, lamp); sconce(x, y, z2, 2, lamp); }
        for (int z = z1 + gap / 2; z <= z2; z += gap) { sconce(x1, y, z, 3, lamp); sconce(x2, y, z, 1, lamp); }
    }

    /** A string of lights round a room, wherever there is a wall to hang it on. */
    private void strung(int x1, int x2, int y, int z1, int z2) {
        for (int x = x1; x <= x2; x++) { bulbs(x, y, z1, 0); bulbs(x, y, z2, 2); }
        for (int z = z1; z <= z2; z++) { bulbs(x1, y, z, 3); bulbs(x2, y, z, 1); }
    }

    private void bulbs(int x, int y, int z, int d) { if (full(cell(x + DX[d], y, z + DZ[d]))) soft(x, y, z, STRINGS + " " + SIDES[d] + "=true"); }

    /** Goods along the walls of a store room, higher in the corners, with a way left free through it. */
    private void stock(int x1, int x2, int y, int z1, int z2, int deep, double thin, double[][] way, Brush what) {
        for (int x = x1; x <= x2; x++) for (int z = z1; z <= z2; z++) {
            int edge = Math.min(Math.min(x - x1, x2 - x), Math.min(z - z1, z2 - z));
            if (edge >= deep || way(way, x, z) < 1.8 || noise(x, z, 2.5, 109) < thin) continue;
            pile(x, x, y, z, z, 1 + (int) (hash(x >> 1, z >> 1, 110) * (deep - edge)), what);
        }
    }

    private static double way(double[][] line, double x, double z) {
        double best = 99;
        for (int i = 0; i + 1 < line.length; i++) {
            double ax = line[i][0], az = line[i][1], bx = line[i + 1][0] - ax, bz = line[i + 1][1] - az, t = Math.clamp(((x - ax) * bx + (z - az) * bz) / (bx * bx + bz * bz), 0, 1);
            best = Math.min(best, Math.hypot(x - ax - bx * t, z - az - bz * t));
        }
        return best;
    }

    /** A lollipop of candy blocks, like those in the valleys. */
    private void lollipop(int x, int z, int stalk, int r, boolean alongX, String a, String b, boolean lit) {
        boolean mirrored = chance(0.5);
        for (int y = 1; y <= stalk; y++) set(x, y, z, "stripped_spruce_log axis=y");
        for (int u = -r; u <= r; u++) for (int v = -r; v <= r; v++) {
            double rad = Math.hypot(u, v);
            if (rad > r + 0.45) continue;
            boolean main = Math.floorMod((long) Math.floor(rad / 1.25 + Math.atan2(v, mirrored ? -u : u) / Math.PI), 2L) == 0;
            String t = main ? a : b;
            soft(x + (alongX ? u : 0), stalk + r + 1 + v, z + (alongX ? 0 : u), t.isEmpty() ? WHITE : "frostbound:lollipop_" + t + "_swirl lit=" + lit);
        }
    }

    /** A tree of candy cane: the stem bends over at the top, and what grows there has glass fruit. */
    private void cane(int x, int z, int dx, int dz, int tall) {
        for (int y = 1; y <= tall; y++) for (int w = 0; w <= 1; w++) set(x + (dx == 0 ? w : 0), y, z + (dx == 0 ? 0 : w), (y - 1) / 2 % 2 == 0 ? WHITE : RED);
        for (int i = 0; i <= 4; i++) for (int w = 0; w <= 1; w++) {
            int y = tall + (i == 0 || i == 4 ? 1 : 2);
            set(x + dx * i + (dx == 0 ? w : 0), y, z + dz * i + (dx == 0 ? 0 : w), (i + tall / 2) / 2 % 2 == 0 ? WHITE : RED);
            if (i == 4) for (int k = 1; k <= 2; k++) set(x + dx * i + (dx == 0 ? w : 0), y - k, z + dz * i + (dx == 0 ? 0 : w), k == 1 ? RED : WHITE);
        }
        String[] fruit = {"pink", "gold", "green", "orange"};
        for (int a = -3; a <= 3; a++) for (int b = -2; b <= 2; b++) for (int c = -3; c <= 3; c++) {
            double d = Math.hypot(Math.hypot(a / 3.2, c / 3.0), b / 1.8) + 0.25 * (hash(x + a * 7 + b, z + c * 5, 91) - 0.5);
            int px = x + dx + a, py = tall + 3 + b, pz = z + dz + c;
            if (d < 1) soft(px, py, pz, b == 2 || b == 1 && d > 0.75 ? SNOW : "frostbound:ornament_spruce_leaves");
            else if (d < 1.35 && b == -1 && hash(px, pz, 92) > 0.7) soft(px, py - 1, pz, "frostbound:" + fruit[Math.floorMod(px * 3 + pz, 4)] + "_ornament_glass");
        }
    }

    private String gift() { return "frostbound:" + pick("red", "green", "gold", "red", "green") + "_gift_block"; }

    /** Boxes one on another, highest at the wall. */
    private void pile(int x1, int x2, int y, int z1, int z2, int tall, Brush what) {
        for (int x = x1; x <= x2; x++) for (int z = z1; z <= z2; z++) for (int h = 0, n = between(tall - 1, tall); h < n; h++) soft(x, y + h, z, what.at(x, y + h, z));
    }

    /** Open crates along the walls of a hall, two or three together here and there, never in a doorway. */
    private void crates(int[][] room, String what) {
        for (int x = room[0][0]; x <= room[1][0]; x++) for (int z = room[0][2]; z <= room[1][2]; z++) {
            if (noise(x, z, 3, 111) < 0.62 || !open(x, 1, z) || !open(x, 2, z) || !full(cell(x, 0, z))) continue;
            int walls = 0;
            for (int d = 0; d < 4; d++) if (full(cell(x + DX[d], 1, z + DZ[d])) && full(cell(x + DX[d], 2, z + DZ[d]))) walls++;
            if (walls == 1 || walls == 2 && !(full(cell(x - 1, 1, z)) && full(cell(x + 1, 1, z))) && !(full(cell(x, 1, z - 1)) && full(cell(x, 1, z + 1)))) set(x, 1, z, "frostbound:" + what + "_crate");
        }
    }

    /** What a sweet factory keeps in corners. */
    private final Brush goods = (x, y, z) -> pick("barrel facing=up", "barrel facing=north", gift(), "frostbound:elf_gift_crate", "frostbound:wax_sealed_crate facing=up", "spruce_planks", gift());

    private void seat(int x, int y, int z, String back) { set(x, y, z, "spruce_stairs half=bottom facing=" + back); }

    /** A walk of iron grating with a rail on the sides that look into the room. */
    private void walk(int x1, int x2, int y, int z1, int z2) { fill(x1, y, z1, x2, y, z2, GRATE); }

    // ---- where the river runs ----

    private void riverHall() {
        double[][][] paths = {{{0, -34}, {2, -24}}, {{2, -15}, {0, -9}, {1.5, -5}}, {{1.5, 1}, {4, 4}, {17, 3}}};
        for (int x = -16; x <= 16; x++) for (int z = -33; z <= 7; z++) {
            if (x <= -15 && z <= -30) continue;
            double d = way(RIVER, x, z) + 0.7 * (noise(x, z, 3, 81) - 0.5), path = 9;
            for (double[][] p : paths) path = Math.min(path, way(p, x, z));
            if (d < 2.6) {
                set(x, 0, z, CHOC);
                set(x, -1, z, d < 1.6 ? CHOC : STONE);
                set(x, -2, z, STONE);
            } else {
                set(x, 0, z, path < 1.3 + 0.5 * noise(x, z, 2, 82) ? WAFER : d < 3.3 && noise(x, z, 2.5, 83) > 0.55 ? STONE : TURF);
                set(x, -1, z, STONE);
            }
        }
        // under the wall it goes, and nobody has ever followed it
        for (int z = -28; z <= -25; z++) for (int y = 0; y <= 2; y++) {
            if (y == 2 && (z == -28 || z == -25)) continue;
            set(-17, y, z, BARS);
            set(-18, y, z, y == 0 ? CHOC : AIR);
            set(-19, y, z, DARK);
        }
        timbers();
        // the fall: a copper mouth under the roof, as wide as a cart
        duct(16, 11, 5, -8, 11, 5);
        for (int x = -14; x <= -8; x++) for (int y = 10; y <= 14; y++) for (int z = 3; z <= 6; z++) {
            boolean in = x >= -12 && x <= -10 && z >= 4 && z <= 5;
            if (y == 14 && (x == -14 || x == -8)) continue;
            set(x, y, z, in ? y > 12 ? COPPER : y == 11 || y == 12 ? CHOC : CHOC + " level=8" : y == 10 || y == 13 ? CUT : COPPER);
        }
        for (int x : new int[]{-13, -9}) for (int y = 15; y <= 18; y++) soft(x, y, 4, CHAIN);
        fill(-12, 1, 4, -10, 9, 5, CHOC + " level=8");
        fill(-12, 0, 3, -10, 0, 6, CHOC);
        galleries();
        // over the lower arm there is a bridge
        for (int z = -23; z <= -16; z++) {
            fill(1, 1, z, 3, 1, z, "spruce_planks");
            for (int x : new int[]{0, 4}) {
                set(x, 1, z, Math.floorMod(z, 4) < 2 ? RED : WHITE);
                set(x, 2, z, "frostbound:candy_cane_fence");
            }
        }
        for (int x = 1; x <= 3; x++) {
            set(x, 1, -24, "spruce_stairs half=bottom facing=south");
            set(x, 1, -15, "spruce_stairs half=bottom facing=north");
        }
        for (int x : new int[]{0, 4}) for (int z : new int[]{-24, -15}) {
            fill(x, 1, z, x, 2, z, POST);
            set(x, 3, z, LAMP);
        }
        // over the upper one, stones that give a little
        for (int[] s : new int[][]{{1, -4}, {1, -1}}) fill(s[0], 0, s[1], s[0] + 1, 0, s[1] + 1, MALLOW);
        cane(9, -30, -1, 0, 7);
        cane(-7, -11, 1, 0, 7);
        cane(-12, -20, 0, 1, 6);
        cane(11, -1, 0, -1, 5);
        lollipop(-3, -16, 4, 2, true, "yellow", "", true);
        lollipop(0, -13, 6, 2, true, "pink", "", true);
        lollipop(4, -12, 3, 2, true, "green", "", true);
        lollipop(-12, -5, 5, 2, false, "pink", "yellow", true);
        lollipop(-9, -31, 4, 1, true, "orange", "", false);
        lollipop(-6, -32, 5, 2, true, "pink", "", true);
        lollipop(12, -21, 4, 2, false, "yellow", "orange", true);
        for (int[] b : new int[][]{{-11, -30, 2}, {6, -28, 1}, {-3, -7, 2}, {-13, -9, 1}, {12, -25, 1}, {6, 4, 1}, {-14, -1, 2}}) boulder(b[0], b[1], b[2]);
        note(6, 2, -33, "works.river_1", S);
        post(-1, 1, -26, "works.river_2", 2);
        post(4, 1, -7, "works.river_3", 0);
        // everything that grows
        for (int x = -16; x <= 16; x++) for (int z = -33; z <= 7; z++) {
            if (!get(x, 0, z).equals(TURF) || cell(x, 1, z) != 1) continue;
            double r = rng.nextDouble(), white = noise(x, z, 4.5, 84);
            if (white > 0.70) set(x, 1, z, "snow layers=" + (white > 0.76 ? 2 : 1));
            else if (r < 0.26) set(x, 1, z, "frostbound:mint_tuft");
            else if (r < 0.30) set(x, 1, z, "frostbound:sugar_berry_tuft");
            else if (r < 0.33) set(x, 1, z, "frostbound:candy_cane_sprout");
            else if (r < 0.37) set(x, 1, z, "frostbound:small_" + pick("pink", "yellow", "green", "orange") + "_lollipop");
        }
        for (int[] g : new int[][]{{-15, -22}, {15, -12}, {15, 0}, {-15, -8}}) mark(g[0], 8, g[1], "snowball_goblin", g[0] < 0 ? E : W);
    }

    private void boulder(int x, int z, int r) {
        String soft = chance(0.7) ? MALLOW : PINK_MALLOW;
        for (int a = 0; a <= r; a++) for (int b = 0; b <= r; b++) for (int y = 1; y <= r + 1 - Math.max(a, b) * (r > 1 ? 1 : 0) + (a + b == 0 ? 1 : 0); y++) if (!get(x + a, 0, z + b).startsWith(CHOC)) set(x + a, y, z + b, soft);
    }

    /** Posts and tie beams, braces, and what hangs from them. */
    private void timbers() {
        for (int z : new int[]{-27, -20, -13, -6, 1}) {
            for (int s : new int[]{-1, 1}) {
                fill(s * 16, 1, z, s * 16, 14, z, POST);
                for (int i = 1; i <= 3; i++) soft(s * (16 - i), 14 - (3 - i), z, "dark_oak_stairs half=top facing=" + (s < 0 ? W : E));
                set(s * 15, 10, z, "dark_oak_stairs half=top facing=" + (s < 0 ? W : E));
            }
            for (int x = -15; x <= 15; x++) set(x, 14, z, "dark_oak_log axis=x");
            for (int y = 15; y <= 24; y++) for (int s : new int[]{-1, 1}) if (Math.abs(8) < 32 - y) soft(s * 5, y, z, POST);
            for (int x = -4; x <= 4; x++) soft(x, 20, z, "dark_oak_log axis=x");
            for (int x = -12; x <= 12; x += 3) soft(x, 14, z - 1, GARLAND + N);
        }
        for (int z : new int[]{-27, -13, 1}) for (int s = -1; s <= 1; s++) hang(s * 7, 13, s == 0 ? 9 : 8, z, "frostbound:solstice_chandelier");
        for (int z : new int[]{-20, -6}) for (int x : new int[]{-10, 0, 10}) hang(x, 13, 7, z, "frostbound:solstice_chandelier");
        gear(16, 11, -16, 2, "x");
        gear(-16, 11, -10, 2, "x");
    }

    private void galleries() {
        for (int s : new int[]{-1, 1}) {
            int from = s < 0 ? -29 : -25;
            for (int z = from; z <= 7; z++) for (int x = 13; x <= 16; x++) if (open(s * x, 7, z)) set(s * x, 7, z, GRATE);
            for (int z = from; z <= 5; z++) if (open(s * 13, 8, z)) set(s * 13, 8, z, BARS);
            for (int z : new int[]{-27, -20, -13, -6, 1}) for (int x = 13; x <= 15; x++) if (z >= from) set(s * x, 6, z, BEAM + " axis=x");
            for (int z : new int[]{-27, -20, -13, -6, 1}) if (z >= from) soft(s * 14, 5, z, HUNG);
        }
        for (int x = -12; x <= 12; x++) {
            set(x, 7, 6, GRATE);
            set(x, 7, 7, GRATE);
            soft(x, 8, 6, BARS);
        }
        set(13, 8, 6, BARS);
        set(-13, 8, 6, BARS);
        // up from the floor along the front of the east wall
        for (int i = 0; i <= 6; i++) for (int x = 14; x <= 15; x++) {
            set(x, 1 + i, -32 + i, STEP + S);
            for (int y = 1; y < 1 + i; y++) soft(x, y, -32 + i, x == 14 && y == i ? "dark_oak_planks" : y == i ? "dark_oak_planks" : AIR);
        }
        for (int i = 1; i <= 6; i++) soft(13, 2 + i, -32 + i, BARS);
        set(13, 8, -25, BARS);
        set(16, 8, -25, "barrel facing=up");
        set(16, 9, -25, LAMP);
        set(-16, 8, -4, "barrel facing=up");
        chest(16, 8, 4, "works_pantry", W);
        note(15, 9, 7, "works.gallery", N);
        strung(-16, 16, 5, -33, 7);
        strung(-16, 16, 11, -33, 7);
    }

    // ---- the front rooms ----

    private void lodges() {
        // through the wall of the hall on both sides of the gate
        fill(-5, 1, -34, 5, 9, -34, AIR);
        for (int x : new int[]{-5, 5}) fill(x, 1, -34, x, 9, -34, POST);
        for (int x = -4; x <= 4; x++) set(x, 10, -34, "dark_oak_log axis=x");
        for (int s : new int[]{-1, 1}) {
            set(s * 6, 1, -38, "spruce_door half=lower facing=" + (s < 0 ? W : E));
            set(s * 6, 2, -38, "spruce_door half=upper facing=" + (s < 0 ? W : E));
            set(s * 7, 1, -38, AIR);
            set(s * 7, 2, -38, AIR);
            set(s * 5, 1, -36, "frostbound:elf_gift_crate");
            hang(s * 3, 9, 7, -39, HUNG);
        }
        // the porter: a desk, the keys, and the clock in which one leaves one's card
        fill(8, 1, -40, 17, 5, -35, AIR);
        set(10, 1, -40, "spruce_slab type=top");
        set(11, 1, -40, "spruce_slab type=top");
        set(12, 1, -40, "spruce_slab type=top");
        set(10, 2, -40, "frostbound:cocoa_mugs");
        seat(11, 1, -39, S);
        book(13, 1, -40, "works_shift", S);
        set(15, 1, -35, "chiseled_bookshelf facing=north");
        set(15, 2, -35, "chiseled_bookshelf facing=north");
        set(16, 1, -35, "chiseled_bookshelf facing=north");
        set(16, 2, -35, "chiseled_bookshelf facing=north");
        note(14, 2, -35, "works.clock", N);
        set(14, 3, -35, "frostbound:countdown_clock facing=north");
        set(9, 1, -35, "brown_bed part=head facing=west");
        set(10, 1, -35, "brown_bed part=foot facing=west");
        set(8, 1, -40, "barrel facing=up");
        set(8, 2, -40, "frostbound:reindeer_plushie facing=south");
        hang(12, 6, 5, -37, "lantern hanging=true");
        fill(12, 1, -38, 15, 1, -37, "red_carpet");
        set(17, 1, -37, "smoker lit=true facing=west");
        fill(17, 2, -37, 17, 5, -37, "frostbound:brass_pipe axis=y");
        for (int x = 9; x <= 12; x++) set(x, 3, -40, "tripwire_hook facing=south");
        set(17, 1, -40, "barrel facing=up");
        set(17, 2, -40, "potted_fern");
        for (int x = 9; x <= 15; x += 2) soft(x, 5, -35, GARLAND + N);
        note(4, 3, -45, "works.gate_1", N);
        note(-4, 3, -45, "works.gate_2", N);
        // the cloakroom
        fill(-13, 1, -40, -8, 5, -35, AIR);
        for (int z = -40; z <= -36; z += 2) {
            set(-14, 1, z, "spruce_shelf facing=east");
            set(-13, 1, z, z == -38 ? "barrel facing=up" : "red_carpet");
        }
        seat(-9, 1, -40, N);
        seat(-10, 1, -40, N);
        set(-11, 1, -40, "frostbound:snowman_plushie facing=south");
        set(-13, 1, -35, "loom facing=north");
        note(-10, 3, -35, "works.cloak", N);
        hang(-10, 6, 5, -37, "lantern hanging=true");
        // and a passage, round the foot of the great chimney, to the clerks
        for (int x = 18; x <= 27; x++) for (int z = -40; z <= -35; z++) {
            boolean wall = z == -40 || z == -35;
            set(x, 0, z, LINING);
            for (int y = 1; y <= 5; y++) if (wall) set(x, y, z, y > 1 && y < 4 && z == -40 && (x == 21 || x == 24) ? PANE : y == 1 ? DARK : BRICK); else set(x, y, z, x == 18 && y > 3 ? BRICK : AIR);
            if (x > 18 && x < 27) {
                set(x, 5, z, "deepslate_tiles");
                if (noise(x, z, 3, 85) > 0.5) set(x, 6, z, "snow layers=3"); else set(x, 6, z, "deepslate_tile_slab type=bottom");
            }
        }
        hang(23, 4, 4, -38, "lantern hanging=true");
        for (int x = 20; x <= 25; x += 2) soft(x, 1, -36, x == 22 ? "frostbound:elf_gift_crate" : "barrel facing=up");
    }

    /** The post, the counting house and the forewoman's room, one above the other. */
    private void offices(int storey) {
        fill(28, storey, -41, 42, storey, -24, LINING);
        fill(27, 1, -38, 27, 3, -37, AIR);
        // stairs at the back
        fill(34, storey, -25, 37, storey, -24, AIR);
        fill(34, 11, -25, 38, 11, -24, AIR);
        for (int from = 1; from <= 6; from += storey) for (int i = 0; i < (from == 1 ? 5 : 6); i++) {
            fill(33 + i, from + i, -25, 33 + i, from + i, -24, TREAD + E);
            if (i > 0) fill(33 + i, from + i - 1, -25, 33 + i, from + i - 1, -24, "dark_oak_stairs half=top facing=west");
        }
        // the post: pigeon-holes, a counter, sacks nobody has emptied
        for (int x = 29; x <= 41; x++) for (int y = 1; y <= 3; y++) if (x < 32 || x > 38) set(x, y, -41, y == 1 ? "barrel facing=south" : "chiseled_bookshelf facing=south");
        for (int z = -39; z <= -29; z++) if (z % 3 != 0) for (int y = 1; y <= 2; y++) set(42, y, z, "barrel facing=west");
        for (int z = -38; z <= -33; z++) set(32, 1, z, z == -36 ? AIR : "spruce_planks");
        set(32, 2, -38, "frostbound:cocoa_mugs");
        set(32, 2, -34, LAMP);
        book(32, 2, -33, "works_post", W);
        for (int[] sack : new int[][]{{38, 1, -31}, {39, 1, -31}, {39, 1, -30}, {38, 2, -31}, {41, 1, -26}, {36, 1, -38}, {37, 1, -38}, {36, 2, -38}, {40, 1, -36}}) set(sack[0], sack[1], sack[2], "brown_wool");
        for (int[] letter : new int[][]{{38, 1, -30}, {39, 2, -31}, {37, 2, -38}, {40, 1, -31}, {36, 1, -37}, {38, 1, -38}}) set(letter[0], letter[1], letter[2], "white_carpet");
        // a long table for sorting, and the way every morning ended: on the floor
        fill(34, 1, -35, 39, 1, -34, "spruce_slab type=top");
        for (int x = 34; x <= 39; x++) for (int z = -35; z <= -34; z++) set(x, 2, z, x == 36 && z == -35 ? LAMP : hash(x, z, 107) < 0.62 ? pick("white_carpet", "white_carpet", "light_gray_carpet") : x == 39 ? gift() : AIR);
        seat(35, 1, -33, S);
        seat(38, 1, -33, S);
        for (int x = 33; x <= 41; x++) for (int z = -40; z <= -27; z++) if (hash(x, z, 108) > 0.84) soft(x, 1, z, "white_carpet");
        // the stove in the corner, with a bench that was always taken
        fill(28, 1, -26, 29, 1, -26, BRICK);
        set(28, 1, -27, "smoker lit=true facing=east");
        fill(28, 2, -27, 28, 4, -27, "frostbound:brass_pipe axis=y");
        for (int z = -32; z <= -30; z++) seat(29, 1, z, W);
        soft(30, 1, -28, "frostbound:frosted_fern");
        fill(29, 1, -29, 31, 1, -27, "red_carpet");
        pile(40, 42, 1, -28, -26, 3, goods);
        strung(28, 42, 4, -41, -26);
        note(39, 3, -40, "works.post_1", S);
        post(37, 1, -30, "works.post_2", 1);
        chest(41, 1, -40, "works_office", S);
        for (int x : new int[]{30, 35, 40}) hang(x, 4, 4, -35, "lantern hanging=true");
        for (int y = 1; y <= 9; y++) set(28, y, -30, "frostbound:brass_pipe axis=y");
        // the counting house
        for (int[] desk : new int[][]{{30, -37}, {30, -32}, {39, -37}, {39, -32}}) {
            fill(desk[0], 6, desk[1], desk[0] + 1, 6, desk[1], "spruce_slab type=top");
            set(desk[0], 7, desk[1], chance(0.5) ? "frostbound:cocoa_mugs" : "candle candles=2 lit=true");
            seat(desk[0], 6, desk[1] + 1, S);
        }
        for (int z = -40; z <= -28; z += 2) {
            set(42, 6, z, "bookshelf");
            if (z % 4 == 0) set(42, 7, z, "bookshelf");
        }
        book(35, 6, -42, "works_ledger", S);
        fill(34, 6, -40, 36, 6, -36, "green_carpet");
        // money on the big table, ledgers along the wall, and a safe that is better than the money in it
        fill(34, 6, -33, 37, 6, -31, "spruce_slab type=top");
        for (int x = 34; x <= 37; x++) for (int z = -33; z <= -31; z++) if (hash(x, z, 111) < 0.7) set(x, 7, z, hash(x, z, 112) < 0.5 ? "light_weighted_pressure_plate" : hash(x, z, 112) < 0.8 ? "white_carpet" : "frostbound:stacked_tomes");
        set(35, 7, -32, LAMP);
        for (int x : new int[]{33, 38}) for (int z : new int[]{-33, -31}) seat(x, 6, z, x == 33 ? W : E);
        for (int z = -40; z <= -30; z++) {
            soft(28, 6, z, z % 4 == 0 ? "barrel facing=east" : "chiseled_bookshelf facing=east");
            if (z % 3 != 0) soft(28, 7, z, z % 2 == 0 ? "frostbound:stacked_tomes" : "chiseled_bookshelf facing=east");
        }
        fill(40, 6, -41, 41, 7, -41, "frostbound:vault_plate");
        fill(39, 6, -41, 39, 7, -41, "frostbound:vault_rib");
        for (int[] rug : new int[][]{{30, -37}, {30, -32}, {39, -37}, {39, -32}}) for (int x = 0; x <= 1; x++) for (int z = 2; z <= 3; z++) soft(rug[0] + x, 6, rug[1] + z, "red_carpet");
        set(28, 6, -28, "smoker lit=true facing=east");
        fill(28, 7, -28, 28, 9, -28, "frostbound:brass_pipe axis=y");
        soft(29, 6, -29, "coal_block");
        for (int[] pot : new int[][]{{33, -41}, {37, -41}, {42, -27}}) { soft(pot[0], 6, pot[1], "barrel facing=up"); soft(pot[0], 7, pot[1], "potted_fern"); }
        note(32, 8, -41, "works.count", S);
        sconces(28, 42, 8, -41, -26, 5, "lantern");
        for (int z : new int[]{-37, -30}) hang(35, 10, 9, z, "lantern hanging=true");
        // Nettie Nougat's room: a bed that has not been slept in
        set(28, 12, -41, "red_bed part=head facing=west");
        set(29, 12, -41, "red_bed part=foot facing=west");
        set(28, 12, -40, "barrel facing=up");
        set(28, 13, -40, "candle candles=1 lit=true");
        fill(31, 12, -40, 37, 12, -35, "red_carpet");
        set(41, 12, -41, "bookshelf");
        set(42, 12, -41, "bookshelf");
        set(42, 13, -41, "frostbound:snowman_plushie facing=west");
        set(41, 13, -41, "frostbound:porcelain_angel rotation=1");
        set(42, 12, -36, "spruce_slab type=top");
        set(42, 12, -35, "spruce_slab type=top");
        set(42, 13, -36, "frostbound:cocoa_mugs");
        seat(41, 12, -36, W);
        note(35, 13, -42, "works.nettie", S);
        chest(42, 12, -30, "works_office", W);
        hang(35, 17, 15, -36, "frostbound:solstice_chandelier");
        sconces(28, 42, 13, -41, -26, 5, "lantern");
        strung(28, 42, 14, -41, -26);
        // what she was working on: a table with drawings, a rack of moulds, something in a pot that nobody has named yet
        fill(31, 12, -30, 33, 12, -30, "spruce_slab type=top");
        set(31, 13, -30, "candle candles=3 lit=true");
        set(32, 13, -30, "white_carpet");
        set(33, 13, -30, "frostbound:small_purple_lollipop");
        seat(32, 12, -29, S);
        set(29, 12, -30, "cartography_table");
        for (int z = -34; z <= -32; z++) { set(28, 12, z, "barrel facing=east"); set(28, 13, z, "spruce_shelf facing=east"); }
        set(28, 13, -36, "frostbound:reindeer_plushie facing=east");
        set(28, 12, -36, "frostbound:elf_gift_crate");
        // her stove with two chairs before it, a bench for trying things out, and a tree, because it is that time of the year here all year
        set(28, 12, -38, "smoker lit=true facing=east");
        fill(28, 13, -38, 28, 15, -38, "frostbound:brass_pipe axis=y");
        set(32, 12, -39, "spruce_stairs half=bottom facing=east");
        set(32, 12, -37, "spruce_stairs half=bottom facing=east");
        set(31, 12, -38, "spruce_slab type=top");
        set(31, 13, -38, "frostbound:cocoa_mugs");
        for (int z = -33; z <= -31; z++) set(42, 12, z, "smooth_quartz_slab type=top");
        set(42, 13, -33, "frostbound:small_orange_lollipop");
        set(42, 13, -32, "candle candles=3 lit=true");
        set(42, 13, -31, "frostbound:small_green_lollipop");
        for (int x = 39; x <= 40; x++) set(x, 12, -41, "frostbound:elf_gift_crate");
        set(40, 13, -41, "frostbound:stacked_tomes");
        fill(40, 12, -28, 40, 13, -28, "spruce_log axis=y");
        for (int x = 39; x <= 41; x++) for (int z = -29; z <= -27; z++) for (int y = 13; y <= 15; y++) {
            int off = Math.abs(x - 40) + Math.abs(z + 28);
            if (y == 13 && off > 0 || y == 14 && off < 2 || y == 15 && off == 0) set(x, y, z, "frostbound:fairy_light_spruce_leaves");
        }
        for (int[] g : new int[][]{{39, -29}, {41, -29}, {41, -27}, {39, -27}, {38, -28}}) set(g[0], 12, g[1], gift());
        fill(37, 12, -30, 38, 12, -30, "barrel facing=up");
        set(37, 13, -30, "frostbound:chocolate_cauldron");
        for (int z = -42; z <= -26; z++) for (int x = 27; x <= 43; x++) if (x < 32 || x > 38 || z > -28) soft(x, 16, z, LINING);
    }

    // ---- boilers ----

    /** A box of glass in a frame of copper, with something in it that ought to be moving. */
    private void tank(int x1, int x2, int y1, int y2, int z1, int z2, String stuff, int level) {
        for (int x = x1; x <= x2; x++) for (int z = z1; z <= z2; z++) for (int y = y1; y <= y2; y++) {
            boolean ex = x == x1 || x == x2, ez = z == z1 || z == z2, rim = y == y1 || y == y2, corner = ex && ez;
            set(x, y, z, ex || ez ? corner || rim ? rim ? CUT : COPPER : GLASS : y == y1 ? COPPER : y <= level ? stuff : AIR);
        }
    }

    private void boiler(int cx, int cz, double r, int y1, int y2) {
        mass(Plan.ROUND, cx, cz, y1, y2, y -> r, (x, y, z) -> (y - y1) % 4 == 0 ? CUT : COPPER);
        mass(Plan.ROUND, cx, cz, y2 + 1, y2 + 2, y -> r - (y - y2), (x, y, z) -> CUT);
        duct(cx, y2 + 3, cz, cx, 19, cz);
        ductToRoof(cx, 20, cz);
    }

    private void boilerRoom() {
        // in from the hall
        fill(17, 1, 2, 18, 4, 4, AIR);
        for (int z : new int[]{1, 5}) fill(16, 1, z, 16, 4, z, CUT);
        for (int z = 1; z <= 5; z++) set(16, 5, z, CUT);
        // the pit
        for (int x = 21; x <= 41; x++) for (int z = -19; z <= 11; z++) {
            boolean edge = x == 21 || x == 41 || z == -19 || z == 11;
            for (int y = -5; y <= 0; y++) set(x, y, z, y == -5 ? "polished_tuff" : edge ? y == 0 ? CUT : BRICK : AIR);
        }
        tank(23, 28, -4, 5, -17, -7, CHOC, 2);
        tank(23, 28, -4, 4, -1, 5, "frostbound:white_chocolate_strata", 1);
        tank(34, 40, -4, 8, -1, 8, CARAMEL, 6);
        boiler(37, -12, 3.6, -4, 11);
        boiler(25, 9, 1.9, -4, 6);
        duct(25, 6, -12, 25, 19, -12);
        duct(25, 5, 2, 25, 19, 2);
        duct(37, 9, 3, 37, 19, 3);
        for (int[] p : new int[][]{{25, -12}, {25, 2}, {37, 3}}) ductToRoof(p[0], 20, p[1]);
        duct(25, 16, -12, 37, 16, -12);
        duct(37, 16, -11, 37, 16, 3);
        // the fire doors
        for (int z = -13; z <= -11; z++) set(33, -4, z, z == -12 ? "blast_furnace lit=false facing=west" : "iron_bars");
        for (int z = -14; z <= -10; z++) if (z != -12) soft(32, -4, z, z % 2 == 0 ? "coal_block" : "barrel facing=up");
        seat(31, -4, -13, W);
        set(30, -4, -13, "pink_carpet");
        post(31, -4, -15, "works.damp", 1);
        // walks: across the pit at the height of the door, and round the walls one storey up
        walk(30, 32, 0, -18, 10);
        walk(22, 40, 0, -5, -3);
        for (int z = -18; z <= 10; z++) for (int x : new int[]{30, 32}) if (z < -5 || z > -3) soft(x, 1, z, BARS);
        for (int x = 22; x <= 40; x++) for (int z : new int[]{-5, -3}) if (x < 30 || x > 32) soft(x, 1, z, BARS);
        for (int x = 19; x <= 43; x++) for (int z = -21; z <= 13; z++) {
            boolean ring = x <= 20 || x >= 42 || z <= -20, cross = z >= -5 && z <= -4;
            if (!ring && !cross) continue;
            if (open(x, 7, z)) set(x, 7, z, GRATE);
            boolean rail = x == 20 && z > -20 || x == 42 && z > -20 || z == -20 && x > 20 && x < 42;
            if (ring && rail && !(cross) && open(x, 8, z)) set(x, 8, z, BARS);
            if (cross && !ring && open(x, 8, z)) { set(x, 8, z, z == -5 ? BARS : AIR); }
        }
        for (int z : new int[]{-15, -8, -1, 6}) for (int x : new int[]{19, 43}) set(x, 6, z, BEAM + " axis=x");
        // up along the south wall, down into the pit from the middle walk
        for (int i = 0; i < 7; i++) {
            set(27 - i, 1 + i, 13, STEP + W);
            set(27 - i, 1 + i, 12, STEP + W);
            for (int z = 12; z <= 13; z++) if (i > 0) soft(27 - i, i, z, "dark_oak_planks");
        }
        for (int i = 0; i < 5; i++) for (int x = 30; x <= 32; x++) {
            set(x, 0 - i, 9 - i, STEP + S);
            for (int y = 1; y <= 2; y++) soft(x, y, 9 - i, AIR);
            set(x, 1, 9 - i, x == 31 ? AIR : BARS);
            if (x != 31) { set(x, 0 - i, 9 - i, STEP + S); }
        }
        for (int z = 5; z <= 9; z++) for (int x = 30; x <= 32; x++) for (int y = 0; y > z - 9; y--) set(x, y, z, AIR);
        for (int[] v : VALVES) {
            set(v[0], v[1], v[2], "frostbound:pressure_valve facing=" + SIDES[v[3]]);
            set(v[0], v[1] + 1, v[2], v[1] < 0 ? get(v[0], v[1] + 1, v[2]) : BULB);
        }
        // the shutter, with a lamp for every wheel
        fill(29, 1, 14, 31, 4, 14, SHUTTER);
        fill(29, 1, 15, 31, 4, 15, AIR);
        for (int x : new int[]{28, 32}) fill(x, 1, 13, x, 5, 13, CUT);
        for (int x = 28; x <= 32; x++) set(x, 5, 13, CUT);
        for (int x = 29; x <= 31; x++) set(x, 6, 13, BULB);
        note(27, 2, 13, "works.shutter", N);
        for (int z : new int[]{-13, 5}) set(18, 14, z, CUT);                                             // bearings in the wall
        gear(19, 14, -13, 3, "x");
        gear(19, 14, 5, 4, "x");
        gear(43, 14, -4, 3, "x");
        for (int z = -19; z <= 11; z += 6) for (int x : new int[]{22, 40}) hang(x, 17, 11, z, "waxed_copper_lantern hanging=true");
        for (int z = -16; z <= 8; z += 6) hang(31, 17, 5, z == -4 ? -6 : z, "waxed_copper_lantern hanging=true");
        for (int z : new int[]{-17, -12, -6, 1, 7}) { sconce(22, -2, z, 3, "waxed_copper_lantern"); sconce(40, -2, z, 1, "waxed_copper_lantern"); }
        for (int x : new int[]{25, 30, 35}) { sconce(x, -2, -18, 0, "waxed_copper_lantern"); sconce(x, -2, 10, 2, "waxed_copper_lantern"); }
        sconces(19, 43, 4, -21, 13, 6, "waxed_copper_lantern");
        strung(19, 43, 10, -21, 13);
        for (int x = 20; x <= 42; x += 3) soft(x, 12, -21, GARLAND + S);
        for (int z = -18; z <= 12; z += 3) {
            if (full(cell(18, 12, z))) soft(19, 12, z, GARLAND + E);
            if (full(cell(44, 12, z))) soft(43, 12, z, GARLAND + W);
        }
        pile(42, 43, 1, 8, 12, 3, goods);
        pile(19, 20, 1, -21, -18, 3, (x, y, z) -> pick("coal_block", "barrel facing=up", "coal_block"));
        chest(43, 8, 12, "works_pantry", W);
        for (int[] m : new int[][]{{31, 1, -10}, {31, -4, 2}, {24, 1, -4}, {39, 1, -4}, {29, -4, -5}}) stand(m[0], m[1], m[2], "ice_walker", S);
    }

    // ---- belts ----

    private void beltHall() {
        floor(9, 43, 16, 40, DARK);
        for (int x = 12; x <= 40; x += 7) for (int z : new int[]{24, 32}) fill(x, 0, z, x + 1, 0, z + 1, GRATE);
        // one long belt that comes back to where it began
        for (int k = 0; k <= 1; k++) {
            for (int x = 10 + k; x <= 42 - k; x++) { set(x, 1, 20 + k, BELT + W); set(x, 1, 37 - k, BELT + E); }
            for (int z = 20 + k; z <= 37 - k; z++) { set(10 + k, 1, z, BELT + (z == 37 - k ? E : S)); set(42 - k, 1, z, BELT + (z == 20 + k ? W : N)); }
        }
        // a second one above it, for what has passed the test
        for (int x = 9; x <= 43; x++) {
            set(x, 6, 28, "dark_oak_slab type=top");
            set(x, 7, 28, BELT + E);
            if (x % 8 == 1) for (int s : new int[]{27, 29}) {
                for (int y = 1; y <= 6; y++) soft(x, y, s, y == 6 ? BRASS : "waxed_copper_bars");
                chainUp(x, 8, s);
            }
        }
        // and two across, higher still, on girders
        for (int x : new int[]{15, 37}) for (int z = 16; z <= 40; z++) {
            set(x, 9, z, BELT + (x == 15 ? S : N));
            set(x, 8, z, z % 6 == 4 ? BRASS : "dark_oak_slab type=top");
            if (z % 6 == 4) { soft(x, 10, z, AIR); for (int s : new int[]{-1, 1}) { soft(x + s, 9, z, CUT); for (int y = 10; y <= 12; y++) soft(x + s, y, z, CHAIN); } }
        }
        // where the coating is put on: an oven at the wall, an arm over the belt, a nozzle, and a pipe to the roof
        for (int i = 0; i < 3; i++) for (int far = 0; far <= 1; far++) {
            int cx = 18 + 9 * i + far * 3, z = far == 0 ? 20 : 36, back = far == 0 ? z - 1 : z + 2, front = far == 0 ? z + 2 : z - 1, way = far == 0 ? -1 : 1;
            for (int y = 1; y <= 3; y++) for (int a = -1; a <= 1; a++) set(cx + a, y, back, a != 0 ? CUT : y == 3 ? BRASS : "blast_furnace lit=" + (i != 1) + " facing=" + (far == 0 ? S : N));
            for (int a = -1; a <= 1; a++) set(cx + a, 4, back, a == 0 ? BRASS : "waxed_cut_copper_slab type=bottom");
            for (int k = 0; k <= 1; k++) set(cx, 5, z + k, "waxed_cut_copper_slab type=bottom");
            set(cx, 5, back, BRASS);
            set(cx, 4, back - way, "waxed_copper_grate");
            set(cx, 4, back - 2 * way, "waxed_copper_grate");
            for (int y = 1; y <= 5; y++) set(cx, y, front, y == 5 ? BRASS : y == 1 ? CUT : "waxed_copper_bars");
            for (int y = 6; y <= 12; y++) soft(cx, y, back, y == 9 ? JOINT : "frostbound:brass_pipe axis=y");
            set(cx, 6, front, "redstone_lamp lit=" + (i % 2 == far));
        }
        // benches between the belts, where things are wrapped
        for (int[] b : new int[][]{{18, 24, 0}, {30, 24, 1}, {30, 34, 0}, {15, 34, 1}}) {
            for (int x = 0; x <= 3; x++) set(b[0] + x, 1, b[1], x == 0 || x == 3 ? "stripped_spruce_log axis=y" : "spruce_slab type=top");
            set(b[0], 2, b[1], gift());
            set(b[0] + 1 + b[2], 2, b[1], pick("red_carpet", "green_carpet", "frostbound:small_pink_lollipop"));
            if (b[2] == 1) set(b[0] + 3, 2, b[1], "frostbound:elf_gift_crate");
            seat(b[0] + 1, 1, b[1] + 1, S);
        }
        for (int[] c : new int[][]{{12, 23}, {40, 34}, {39, 24}}) {
            set(c[0], 1, c[1], "frostbound:chocolate_cauldron");
            for (int y = 3; y <= 5; y++) soft(c[0], y, c[1], y == 3 ? "hopper facing=down" : CHAIN);
            toRoof(c[0], 6, c[1]);
        }
        // somebody has opened the box with the wires in it
        for (int[] w : new int[][]{{34, 1, 27}, {35, 1, 27}, {35, 1, 26}, {36, 1, 26}}) set(w[0], w[1], w[2], "redstone_wire power=9");
        set(37, 1, 26, "redstone_lamp lit=true");
        set(33, 1, 27, "redstone_lamp lit=true");
        // pools for what drips
        for (int[] p : new int[][]{{13, 27}, {33, 30}, {21, 32}}) for (int x = 0; x <= 4; x++) for (int z = 0; z <= 2; z++) {
            boolean rim = x == 0 || x == 4 || z == 0 || z == 2;
            set(p[0] + x, 0, p[1] + z, rim ? CUT : CARAMEL);
        }
        // the desk of whoever thinks they are in charge
        fill(24, 1, 26, 28, 1, 30, "spruce_planks");
        for (int x = 24; x <= 28; x++) { set(x, 1, 31, "spruce_stairs half=bottom facing=north"); set(x, 1, 25, "spruce_stairs half=bottom facing=south"); }
        set(25, 2, 26, "spruce_slab type=top");
        set(26, 2, 26, "spruce_slab type=top");
        set(27, 2, 26, "spruce_slab type=top");
        set(27, 3, 26, "bell attachment=floor facing=south");
        set(25, 3, 26, "frostbound:cocoa_mugs");
        pile(12, 24, 1, 39, 40, 4, (x, y, z) -> pick(gift(), gift(), "frostbound:elf_gift_crate", RED, WHITE, "barrel facing=north"));
        pile(33, 42, 1, 39, 40, 3, goods);
        pile(9, 20, 1, 16, 17, 3, goods);
        pile(38, 43, 1, 16, 17, 4, (x, y, z) -> pick(gift(), gift(), WHITE, RED, "barrel facing=south"));
        chest(36, 1, 38, "works_pantry", N);
        note(33, 3, 16, "works.belt_1", S);
        note(24, 4, 40, "works.belt_2", N);
        for (int x = 13; x <= 40; x += 9) for (int z : new int[]{24, 32}) { hang(x, 11, 7, z, "waxed_copper_lantern hanging=true"); chainUp(x, 12, z); }
        for (int x : new int[]{13, 23, 32, 41}) { hang(x, 11, 8, 35, "waxed_copper_lantern hanging=true"); chainUp(x, 12, 35); }
        for (int x : new int[]{18, 27, 35}) for (int z : new int[]{18, 38}) { hang(x, 11, 8, z, "waxed_copper_lantern hanging=true"); chainUp(x, 12, z); }
        strung(9, 43, 5, 16, 40);
        for (int[] g : new int[][]{{22, 20}, {33, 21}, {41, 28}, {11, 25}, {26, 36}, {18, 37}, {31, 22}, {20, 28}}) stand(g[0], 2, g[1], "snowball_goblin", N);
        // on to the ovens
        fill(7, 1, 29, 8, 4, 31, AIR);
        for (int z : new int[]{28, 32}) fill(9, 1, z, 9, 4, z, CUT);
        for (int z = 28; z <= 32; z++) set(9, 5, z, CUT);
    }

    // ---- ovens ----

    private void ovenRoom() {
        for (int cz : new int[]{18, 28}) {
            for (int x = -15; x <= -11; x++) for (int z = cz - 3; z <= cz + 3; z++) {
                boolean mouth = Math.abs(z - cz) <= 2 && x > -15;
                for (int y = 1; y <= 5; y++) set(x, y, z, mouth && y <= 3 && !(y == 3 && Math.abs(z - cz) == 2) ? AIR : BRICK);
                set(x, 0, z, "polished_tuff");
            }
            for (int z = cz - 2; z <= cz + 2; z++) {
                set(-13, 1, z, "campfire lit=true facing=east");
                set(-14, 1, z, "campfire lit=true facing=east");
                set(-11, 1, z, z == cz ? AIR : BARS);
                if (Math.abs(z - cz) < 2) set(-12, 3, z, "iron_trapdoor half=bottom facing=east");
                set(-10, 5, z, "spruce_slab type=top");
                set(-10, 6, z, z == cz ? "frostbound:toasted_marshmallow_block" : Math.abs(z - cz) == 1 ? "candle candles=3 lit=true" : "frostbound:cocoa_mugs");
            }
            set(-12, 1, cz, AIR);
            for (int z : new int[]{cz - 2, cz + 2}) soft(-10, 4, z, GARLAND + E);
            for (int k = 0; k <= 2; k++) for (int x = -15; x <= -11 - k; x++) for (int z = cz - 3 + k; z <= cz + 3 - k; z++) set(x, 6 + k, z, BRICK);
            for (int y = 9; y <= 10; y++) mass(Plan.OCTAGON, -13, cz, y, y, v -> 2.0, (x, v, z) -> BRICK);
            set(-10, 1, cz - 3, "spruce_log axis=x");
            set(-10, 1, cz + 3, "barrel facing=up");
            set(-10, 2, cz + 3, MALLOW);
        }
        // the fountain, three bowls high
        int fx = -3, fz = 17;
        mass(Plan.OCTAGON, fx, fz, 1, 1, y -> 3.1, (x, y, z) -> Plan.OCTAGON.reach(x - fx, z - fz) > 2.2 ? CUT : CHOC);
        set(fx, 1, fz, STONE);
        mass(Plan.ROUND, fx, fz, 2, 2, y -> 1.0, (x, y, z) -> STONE);
        mass(Plan.ROUND, fx, fz, 3, 3, y -> 1.9, (x, y, z) -> Math.abs(x - fx) + Math.abs(z - fz) > 1 ? "waxed_cut_copper_slab type=top" : CHOC);
        set(fx, 4, fz, COPPER);
        set(fx, 5, fz, "frostbound:steam_exhaust_vent");
        for (int d = 0; d < 4; d++) {                                                                        // over four gaps in the rim of the bowl, so that it keeps on running
            set(fx + DX[d] * 2, 3, fz + DZ[d] * 2, CHOC + " level=1");
            set(fx + DX[d] * 2, 2, fz + DZ[d] * 2, CHOC + " level=8");
        }
        // sugar clouds under glass, where they are quite happy
        dome(3, 13, PINK);
        dome(3, 34, CYAN);
        dome(-12, 12, CYAN);
        dome(-12, 34, PINK);
        for (int[] p : new int[][]{{-8, 14}, {-8, 32}, {1, 23}}) fill(p[0], 1, p[1], p[0], 10, p[1], "frostbound:wafer_block");
        // a long table, laid for more than there are
        for (int x = -4; x <= 3; x++) {
            set(x, 1, 26, x == -4 || x == 3 ? "spruce_planks" : "spruce_slab type=top");
            if (x % 2 == 0) { seat(x, 1, 25, N); seat(x, 1, 27, S); }
            if (hash(x, 26, 93) > 0.35) set(x, 2, 26, x == 0 ? "candle candles=4 lit=true" : "frostbound:cocoa_mugs");
        }
        // carts of marshmallow
        for (int[] c : new int[][]{{-6, 22}, {4, 18}}) {
            fill(c[0], 1, c[1], c[0] + 1, 1, c[1], "barrel facing=up");
            set(c[0], 2, c[1], MALLOW);
            set(c[0] + 1, 2, c[1], PINK_MALLOW);
        }
        pile(5, 6, 1, 20, 23, 3, (x, y, z) -> (x + z) % 3 == 0 ? PINK_MALLOW : MALLOW);
        // the board: whoever came up here has left word
        fill(-8, 1, 10, 0, 1, 10, "spruce_slab type=top");
        fill(-7, 2, 10, -1, 4, 10, LINING);
        for (int i = 0; i < 6; i++) note(-7 + (i % 3) * 3, 4 - i / 3 * 2, 11, "works.board_" + (i + 1), S);
        for (int i = 0; i < 2; i++) note(-5 + i * 3, 3, 11, "works.board_" + (i + 7), S);
        book(-4, 1, 12, "works_board", S);
        hang(-7, 10, 6, 12, "lantern hanging=true");
        hang(-1, 10, 6, 12, "lantern hanging=true");
        for (int[] l : new int[][]{{-6, 20}, {2, 20}, {-6, 29}, {3, 29}}) hang(l[0], 14, 7, l[1], "lantern hanging=true");
        sconces(-15, 6, 4, 10, 36, 6, "lantern");
        strung(-15, 6, 6, 10, 36);
        for (int i = 0; i < 3; i++) {
            set(-6 + 2 * i, 1, 36, (i == 1 ? "green" : "red") + "_bed part=head facing=south");
            set(-6 + 2 * i, 1, 35, (i == 1 ? "green" : "red") + "_bed part=foot facing=south");
        }
        chest(0, 1, 36, "works_ovens", N);
        set(-9, 1, 23, "frostbound:chocolate_cauldron");
        note(-10, 3, 20, "works.oven", E);
        mark(-6, 1, 13, "nettie_nougat", S);                                                                    // beside the fountain: on its rim she let the chocolate out
        mark(-1, 1, 24, "workshop_elf", S);
        mark(2, 1, 29, "workshop_elf", W);
        // the way into the cold
        fill(-17, 1, 22, -16, 4, 24, AIR);
        for (int z : new int[]{22, 24}) for (int y = 3; y <= 4; y++) set(-16, y, z, y == 4 ? CUT : AIR);
        note(-15, 3, 21, "works.cold", E);
    }

    private void dome(int cx, int cz, String sugar) {
        mass(Plan.OCTAGON, cx, cz, 1, 1, y -> 2.4, (x, y, z) -> LINING);
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int y = 0; y <= 5; y++) {
            double d = Math.hypot(Math.hypot(x, z), y - 2.4);
            boolean corner = Math.abs(x) == 2 && Math.abs(z) == 2;
            if (corner) continue;
            boolean shell = Math.abs(x) == 2 || Math.abs(z) == 2 || y == 5;
            if (y == 5 && Math.max(Math.abs(x), Math.abs(z)) == 2) continue;
            set(cx + x, 2 + y, cz + z, shell ? y == 0 ? "waxed_cut_copper_slab type=bottom" : y == 5 && x == 0 && z == 0 ? COPPER : GLASS : d < 1.75 ? sugar : AIR);
        }
    }

    // ---- the frozen wing ----

    private static final int UP = 4, DROP = 5;
    private static final String ICE = "packed_ice";
    private static final String[] WAYS = {"north", "east", "south", "west", "up", "down"}, LENGTHS = {"base", "middle", "tip"};
    private static final int[][] WAY = {{0, 0, -1}, {1, 0, 0}, {0, 0, 1}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}};

    /** A lance of ice: where it starts, which way it goes, which way it leans or -1, and how many lengths there are of it. It ends early where something stands in its way. */
    private void lance(int... l) {
        for (int k = 0; k < l[5]; k++) {
            int[] at = {l[0], l[1], l[2]};
            for (int i = 0; i < 3; i++) at[i] += k * (2 * WAY[l[3]][i] + (l[4] < 0 ? 0 : WAY[l[4]][i]));
            if (!open(at[0], at[1], at[2])) return;
            set(at[0], at[1], at[2], "frostbound:frost_lance facing=" + WAYS[l[3]] + " lean=" + (l[4] < 0 ? "none" : WAYS[l[4]]) + " part=" + LENGTHS[k + 3 - l[5]]);
        }
    }

    /** A lump of ice with a rough skin, wherever there is room for it. */
    private void lump(double cx, double cy, double cz, double rx, double ry, double rz) {
        for (int x = (int) Math.floor(cx - rx); x <= cx + rx + 1; x++) for (int y = (int) Math.floor(cy - ry); y <= cy + ry + 1; y++) for (int z = (int) Math.floor(cz - rz); z <= cz + rz + 1; z++) {
            double d = Math.sqrt(Math.pow((x - cx) / rx, 2) + Math.pow((y - cy) / ry, 2) + Math.pow((z - cz) / rz, 2));
            if (d + 0.3 * (hash(x * 3 + y, z * 5 - y, 83) - 0.5) < 1) soft(x, y, z, ICE);
        }
    }

    private void temperingWing() {
        for (int x = -44; x <= -18; x++) for (int z = -7; z <= 29; z++) {
            double cold = noise(x, z, 5, 86) + 0.25 * Math.max(0, 1 - Math.hypot(x + 38, z - 12) / 12);
            if (cold > 0.62) set(x, 1, z, cold > 0.74 ? "snow layers=3" : "snow layers=1");
            if (cold > 0.80) set(x, 0, z, SNOW);
        }
        // tie beams, some of them broken
        for (int z : new int[]{-4, 4, 12, 20}) for (int x = -44; x <= -18; x++) if (z != 12 || x > -31) set(x, 16, z, "dark_oak_log axis=x");
        for (int z : new int[]{0, 8, 16, 24}) for (int x : new int[]{-22, -40}) if (x != -40 || z != 8 && z != 16) hang(x, 17, 8, z, COLD_LAMP + " hanging=true");
        for (int z : new int[]{-3, 5, 21}) hang(-31, 17, 9, z, COLD_LAMP + " hanging=true");
        for (int[] l : new int[][]{{-34, 8}, {-34, 17}, {-41, 5}, {-41, 21}}) hang(l[0], 17, 13, l[1], COLD_LAMP + " hanging=true");
        duct(-44, 12, -5, -19, 12, -5);
        duct(-25, 12, -3, -25, 12, 26);
        duct(-39, 12, 20, -39, 12, 28);
        // it came through the pipes, all at once
        for (int x = -44; x <= -39; x++) for (int y = 5; y <= 10; y++) for (int z = 10; z <= 15; z++) {
            double r = Math.max(Math.abs(y - 7.5), Math.abs(z - 12.5));
            boolean corner = Math.abs(y - 7.5) > 2 && Math.abs(z - 12.5) > 2;
            if (corner || x > -41 && hash(x * 3 + y, z, 88) < (x + 41) * 0.36) continue;
            set(x, y, z, r > 2 ? x == -42 ? CUT : COPPER : ICE);
        }
        lump(-38.2, 7.6, 12.5, 2.7, 2.7, 2.6);
        for (int[] l : new int[][]{{-35, 8, 12, 1, -1, 3}, {-35, 9, 13, 1, UP, 3}, {-35, 8, 11, 1, 0, 3}, {-35, 7, 14, 1, 2, 3}, {-35, 6, 12, 1, DROP, 2}, {-36, 10, 11, UP, 1, 3}, {-37, 11, 13, UP, 1, 2}, {-38, 10, 15, UP, 2, 2},
                {-37, 8, 16, 2, 1, 3}, {-37, 7, 9, 0, 1, 3}, {-38, 6, 16, 2, DROP, 2}, {-36, 5, 14, DROP, 1, 2}, {-37, 5, 10, DROP, 0, 1}, {-36, 10, 14, 1, UP, 2}, {-36, 6, 10, 1, 0, 2}}) lance(l);
        // what fell out of it lies below, and has grown where it lay
        for (int x = -44; x <= -40; x++) for (int z = 10; z <= 15; z++) for (int y = 1, tall = (int) (4.6 - (x + 44) * 0.9 - 2.2 * hash(x >> 1, z >> 1, 87)); y <= tall; y++) soft(x, y, z, ICE);
        lump(-41.5, 1.4, 5, 2.6, 2.4, 2.2);
        for (int[] l : new int[][]{{-40, 4, 5, UP, 1, 3}, {-42, 4, 4, UP, 0, 2}, {-39, 3, 6, 1, UP, 3}, {-39, 2, 4, 1, -1, 2}, {-41, 4, 6, UP, 2, 2}, {-39, 3, 3, 1, 0, 2}, {-42, 4, 5, UP, -1, 3}}) lance(l);
        lump(-42.5, 1.2, 22.5, 2.3, 2.6, 2);
        for (int[] l : new int[][]{{-41, 4, 22, UP, 1, 3}, {-42, 4, 23, UP, 2, 2}, {-40, 2, 22, 1, UP, 3}, {-40, 2, 21, 1, 0, 2}, {-42, 4, 21, UP, 0, 3}}) lance(l);
        lump(-19.5, 0.6, -5, 1.8, 2.2, 1.8);
        for (int[] l : new int[][]{{-20, 3, -5, UP, 3, 2}, {-21, 2, -4, 3, UP, 2}, {-20, 2, -3, 2, UP, 2}}) lance(l);
        // and it hangs in the roof, round the beams
        for (int[] c : new int[][]{{-35, 5}, {-29, 11}, {-36, 20}, {-23, 17}, {-26, -3}}) {
            lump(c[0], 16.2, c[1], 2.1 + hash(c[0], c[1], 84), 2.0, 1.9 + hash(c[0], c[1], 85));
            int d = (int) (hash(c[0], c[1], 86) * 4);
            for (int[] l : new int[][]{{c[0], 13, c[1], DROP, -1, 3}, {c[0] + DX[d], 13, c[1] + DZ[d], DROP, d, 3}, {c[0] - DX[d], 14, c[1] - DZ[d], DROP, d + 2 & 3, 2}, {c[0] + DZ[d], 14, c[1] + DX[d], DROP, d + 1 & 3, 2}}) lance(l);
        }
        // outside it came through the wall as well
        lump(-46.6, 7.4, 13, 2.2, 2.6, 2.6);
        for (int[] l : new int[][]{{-49, 8, 13, 3, UP, 3}, {-49, 7, 15, 3, 2, 3}, {-49, 7, 11, 3, 0, 2}, {-48, 10, 13, UP, 3, 3}, {-49, 6, 13, 3, DROP, 2}, {-47, 10, 15, UP, 2, 2}, {-47, 5, 12, DROP, 3, 2}}) lance(l);
        for (int[] c : new int[][]{{-30, 27, 3}, {-24, 27, 2}, {-26, -6, 2}, {-20, 27, 4}, {-37, 27, 3}}) spike(c[0], 1, c[1], c[2]);
        for (int x = -44; x <= -19; x++) for (int z = -7; z <= 28; z++) for (int y : new int[]{4, 5, 11, 13, 14, 15}) {
            boolean ice = y != 11 && ICE.equals(get(x, y + 1, z));
            if (cell(x, y, z) != 1 || !full(cell(x, y + 1, z)) || !ice && y != 11 && y != 15 || hash(x, z, 94) < (ice ? 0.35 : 0.72)) continue;
            int n = 1 + (int) (hash(x, z, 95) * 3);
            for (int k = 0; k < n; k++) if (cell(x, y - k, z) == 1) set(x, y - k, z, "icicle vertical_direction=down");
        }
        // the great spout, stopped in the middle of a sentence
        for (int x = -19; x >= -27; x--) for (int y = 9; y <= 12; y++) for (int z = 2; z <= 5; z++) {
            boolean mouth = x < -23, in = z > 2 && z < 5 && y < 12 && (y > 9 || mouth) && x > -27;
            if (mouth && y == 9 && !in || x == -27 && y == 12) continue;
            set(x, y, z, in ? STONE : x % 2 == 0 ? BRASS : "frostbound:weathered_brass_block");
        }
        for (int y = 3; y <= 9; y++) for (int x = -27; x <= -23; x++) for (int z = 1; z <= 6; z++) {
            double r = Math.hypot(x + 25, z - 3.5), wide = 1.5 + Math.max(0, 5 - y) * 0.25;
            if (r <= wide) set(x, y, z, STONE);
            else if (r <= wide + 0.8 && hash(x + y, z - y, 96) > 0.45) soft(x, y, z, "frostbound:glacier_glass_ice");
        }
        for (int x = -29; x <= -21; x++) for (int z = 0; z <= 7; z++) {
            double r = Plan.OCTAGON.reach(x + 25, z - 3.5);
            if (r > 4.1) continue;
            set(x, 1, z, r > 3 ? "frostbound:weathered_brass_block" : STONE);
            set(x, 2, z, r > 3 ? BRASS : STONE);
            if (r > 3 && hash(x, z, 97) > 0.5) set(x, 3, z, "snow layers=2");
        }
        // a balcony over it, on legs of candy
        for (int z = 9; z <= 20; z++) {
            for (int x = -20; x <= -18; x++) set(x, 7, z, LINING);
            set(-21, 7, z, "dark_oak_log axis=z");
            set(-21, 8, z, BARS);
            soft(-22, 7, z, STRINGS + " east=true");
        }
        for (int z : new int[]{9, 20}) for (int x = -20; x <= -19; x++) set(x, 8, z, BARS);
        for (int z : new int[]{9, 20}) for (int y = 1; y <= 6; y++) set(-21, y, z, y % 4 < 2 ? RED : WHITE);
        for (int y = 1; y <= 7; y++) set(-18, y, 15, "ladder facing=west");
        set(-18, 7, 15, "ladder facing=west");
        chest(-18, 8, 19, "works_pantry", W);
        // tables for tempering
        for (int[] t : new int[][]{{-36, 25}, {-29, 24}, {-31, 13}}) for (int x = 0; x <= 3; x++) {
            set(t[0] + x, 1, t[1], "smooth_quartz_slab type=top");
            if (hash(t[0] + x, t[1], 98) > 0.4) set(t[0] + x, 2, t[1], "brown_carpet");
        }
        // wheels that still have steam in them, once there is steam again
        for (int[] v : STEAM_TAPS) {
            int x = v[0], z = v[1];
            set(x, 2, z, "frostbound:copper_pipe_valve facing=" + SIDES[v[2]]);
            for (int y = 3; y <= 9; y++) set(x, y, z, y == 5 || y == 9 ? JOINT : PIPE);
            set(x, 1, z, JOINT);
        }
        note(-24, 4, 28, "works.steam", N);
        // the cold itself gives light: in the mouth of the pipe, and where the first of it came down
        for (int[] l : new int[][]{{-38, 5, 12}, {-39, 1, 12}, {-39, 1, 5}, {-40, 1, 22}}) set(l[0], l[1], l[2], "frostbound:cryo_glowstone");
        set(-30, 2, 13, COLD_LAMP);
        set(-34, 2, 25, COLD_LAMP);
        set(-33, 1, 8, COLD_LAMP);
        sconces(-44, -18, 5, -7, 29, 6, COLD_LAMP);
        // the vault
        for (int z : new int[]{-8, -9}) for (int x = -36; x <= -26; x++) for (int y = 1; y <= 9; y++) set(x, y, z, x == -36 || x == -26 || y == 9 ? "dark_oak_log axis=" + (y == 9 ? "x" : "y") : x == -35 || x == -27 || y == 8 ? BRASS : z == -9 ? AIR : door(x + 31, y - 4));
        set(LOCK[0], LOCK[1], LOCK[2], "frostbound:vault_lock facing=south");
        note(-25, 3, -7, "works.vault", S);
        for (int[] m : new int[][]{{-34, 1, 3}, {-28, 1, 9}, {-36, 1, 19}, {-27, 1, 18}}) mark(m[0], m[1], m[2], "ice_walker", S);
        for (int[] m : new int[][]{{-19, 8, 11}, {-19, 8, 18}}) mark(m[0], m[1], m[2], "ice_archer", W);
    }

    /** Two wings with a rib from corner to corner, and studs. */
    private static String door(int x, int y) {
        int a = Math.abs(x), b = Math.abs(y);
        return a == 3 || b == 3 || a == b || x == 0 ? RIB : PLATE;
    }

    // ---- the treasury ----

    private void treasury() {
        fill(-42, 1, -42, -19, 9, -10, AIR);
        fill(-42, 10, -42, -19, 10, -10, LINING);
        for (int x = -42; x <= -20; x++) for (int z = -30; z <= -10; z++) {
            if (x >= -23 && z <= -30) continue;
            int a = Math.abs(x + 31), b = z + 19;
            boolean cut = a + Math.abs(b) > 15, wall = a > 9 || z < -28 || cut;
            for (int y = 0; y <= 9; y++) set(x, y, z, wall ? inlaid(x, y, z) : y == 0 ? "dark_oak_planks" : y == 9 ? coffer(x + 31, z + 19) : AIR);
        }
        // half pillars along the walls, and on each a plate of brass over the greens
        for (int[] p : new int[][]{{-40, -24, 1}, {-40, -19, 1}, {-40, -14, 1}, {-22, -24, 3}, {-22, -19, 3}, {-22, -14, 3}, {-36, -28, 2}, {-26, -28, 2}}) {
            fill(p[0], 1, p[1], p[0], 6, p[1], "dark_oak_log axis=y");
            set(p[0], 7, p[1], RIB);
            set(p[0], 8, p[1], "dark_oak_log axis=y");
            for (int d = 0; d < 4; d++) soft(p[0] + DX[d], 6, p[1] + DZ[d], GARLAND + SIDES[d]);
            soft(p[0] + DX[p[2]], 8, p[1] + DZ[p[2]], "dark_oak_stairs half=top facing=" + SIDES[p[2] + 2 & 3]);
        }
        // four pillars with greens round their heads
        for (int x : new int[]{-37, -25}) for (int z : new int[]{-24, -14}) {
            fill(x, 1, z, x, 8, z, "dark_oak_log axis=y");
            for (int d = 0; d < 4; d++) {
                set(x + DX[d], 8, z + DZ[d], "dark_oak_stairs half=top facing=" + SIDES[d + 2 & 3]);
                soft(x + DX[d], 7, z + DZ[d], GARLAND + SIDES[d]);
            }
        }
        // a red carpet with a golden hem, up three steps
        for (int z = -23; z <= -10; z++) for (int x = -33; x <= -29; x++) soft(x, 1, z, Math.abs(x + 31) == 2 ? "yellow_carpet" : "red_carpet");
        for (int k = 0; k <= 1; k++) for (int x = -35 + k; x <= -27 - k; x++) for (int z = -28; z <= -23 - k; z++) {
            set(x, 1 + k, z, z == -23 - k && Math.abs(x + 31) <= 2 ? (Math.abs(x + 31) == 2 ? "yellow_wool" : "red_wool") + "_stairs half=bottom facing=north" : z == -23 - k || x == -35 + k || x == -27 - k ? GOLD : "dark_oak_planks");
        }
        for (int z = -28; z <= -25; z++) for (int x = -33; x <= -29; x++) set(x, 3, z, Math.abs(x + 31) == 2 ? "yellow_carpet" : "red_carpet");
        set(CHEST[0], CHEST[1], CHEST[2], "frostbound:confectioner_treasury_chest side=middle");
        set(CHEST[0] - 1, CHEST[1], CHEST[2], "frostbound:confectioner_treasury_chest side=west");
        set(CHEST[0] + 1, CHEST[1], CHEST[2], "frostbound:confectioner_treasury_chest side=east");
        for (int x : new int[]{-34, -28}) { set(x, 3, -27, GOLD); set(x, 4, -27, "candle candles=4 lit=true"); }
        // gold in heaps: loose, in bars, in crates that never closed properly
        for (int[] h : new int[][]{{-40, -20, 3}, {-37, -17, 1}, {-22, -20, 3}, {-25, -17, 1}, {-37, -28, 3}, {-25, -28, 3}, {-39, -12, 2}, {-23, -12, 2}}) for (int a = -h[2]; a <= h[2]; a++) for (int b = -h[2]; b <= h[2]; b++) {
            int tall = h[2] + 1 - Math.max(Math.abs(a), Math.abs(b)) - (hash(h[0] + a, h[1] + b, 99) > 0.6 ? 1 : 0);
            for (int y = 1; y <= tall; y++) {
                double what = hash(h[0] + a + y * 5, h[1] + b, 100);
                soft(h[0] + a, y, h[1] + b, y < tall ? what > 0.8 ? "raw_gold_block" : what > 0.65 ? "barrel facing=up" : GOLD : loose(what));
            }
        }
        for (int[] c : new int[][]{{-40, -15}, {-36, -11}, {-26, -11}, {-22, -15}, {-40, -23}, {-22, -23}}) {
            soft(c[0], 1, c[1], "barrel facing=up open=true");
            soft(c[0], 2, c[1], pick(BARS_OF_GOLD + 3, "frostbound:golden_truffle_crate", gift()));
        }
        pile(-35, -35, 1, -12, -11, 2, (x, y, z) -> gift());
        pile(-27, -27, 1, -12, -11, 2, (x, y, z) -> gift());
        // Big Dolores, on a cushion, as she likes it
        set(-34, 1, -19, "red_wool");
        set(-34, 2, -19, "frostbound:golden_truffle_ore");
        set(-35, 1, -18, "red_carpet");
        post(-34, 1, -17, "works.dolores", 0);
        for (int[] l : new int[][]{{-34, -20}, {-28, -20}, {-34, -13}, {-28, -13}}) hang(l[0], 8, 6, l[1], "lantern hanging=true");
        for (int[] l : new int[][]{{-39, -21}, {-23, -21}, {-39, -16}, {-23, -16}, {-38, -26}, {-24, -26}}) hang(l[0], 8, 7, l[1], "lantern hanging=true");
        for (int x : new int[]{-33, -29}) hang(x, 8, 7, -27, "lantern hanging=true");
        for (int x : new int[]{-37, -25}) for (int z : new int[]{-24, -14}) for (int d = 1; d <= 3; d += 2) sconce(x + DX[d], 4, z, d + 2 & 3, "lantern");
        // boxes to both sides of the chest, candlesticks along the carpet, sacks and crates wherever somebody has put them down
        for (int k : new int[]{-1, 1}) {
            for (int[] g : new int[][]{{3, 3, -28}, {2, 3, -28}, {4, 2, -27}, {4, 2, -26}, {4, 3, -27}, {3, 3, -25}}) soft(-31 + k * g[0], g[1], g[2], gift());
            for (int z : new int[]{-21, -16, -11}) {
                soft(-31 + k * 3, 1, z, GOLD);
                if (get(-31 + k * 3, 1, z).equals(GOLD)) soft(-31 + k * 3, 2, z, "candle candles=4 lit=true");
            }
            for (int[] a : new int[][]{{8, -16}, {7, -13}, {5, -10}, {6, -21}, {9, -24}}) {
                double what = hash(a[0] * k, a[1], 103);
                soft(-31 + k * a[0], 1, a[1], what < 0.45 ? "frostbound:golden_truffle_crate" : what < 0.75 ? "frostbound:cocoa_crate" : "barrel facing=up");
                if (what >= 0.75) soft(-31 + k * a[0], 2, a[1], BARS_OF_GOLD + 4);
            }
            soft(-31 + k * 5, 1, -15, "frostbound:elf_gift_crate");
            soft(-31 + k * 5, 2, -15, "candle candles=3 lit=true");
        }
        // behind the hoard a small door, for the people who dust it
        fill(-25, 1, -33, -24, 3, -29, AIR);
        for (int z = -33; z <= -28; z++) for (int x = -26; x <= -23; x++) {
            set(x, 0, z, "dark_oak_planks");
            if (x == -26 || z == -33 && x < -23) for (int y = 1; y <= 4; y++) soft(x, y, z, TOUGH);
        }
        fill(-25, 1, -28, -25, 3, -28, AIR);
        // the trough that feeds the spillway
        for (int x = -41; x <= -24; x++) for (int z = -41; z <= -35; z++) {
            boolean rim = z == -35 || x == -41 || x == -24 || z == -41 && (x < -30 || x > -24);
            for (int y = 1; y <= 5; y++) soft(x, y, z, rim || y == 1 ? y == 5 ? CUT : COPPER : CHOC);
        }
    }

    /** The ceiling of the treasury: beams both ways, and gold in the middle of every other field. */
    private static String coffer(int x, int z) {
        int a = Math.floorMod(x, 4), b = Math.floorMod(z, 4);
        if (a == 2 || b == 2) return BEAM + (b == 2 ? " axis=x" : " axis=z");
        return a == 0 && b == 0 && Math.floorMod(Math.floorDiv(x, 4) + Math.floorDiv(z, 4), 2) == 0 ? GOLD : "frostbound:dark_chocolate_planks";
    }

    private static final String BARS_OF_GOLD = "frostbound:gold_bar_stack layers=";

    /** What lies on top of a heap of gold. */
    private static String loose(double what) {
        return what < 0.42 ? BARS_OF_GOLD + (1 + (int) (what * 9.5)) : what < 0.62 ? "frostbound:golden_truffle_crate" : what < 0.72 ? "light_weighted_pressure_plate" : what < 0.84 ? "raw_gold_block" : GOLD;
    }

    /** Fields of the treasury's walls, six wide and from the seventh row down to the second: G a block of gold, g bricks laid in gold. */
    private static final String[][] FIELDS = {{" GG   ", "      ", "    G ", "GggG  ", "GggG  ", " G    "}, {"   GG ", " G    ", " G gg ", "   ggG", "     G", " G    "},
            {"G   G ", "   G  ", " ggG  ", " gg   ", "G     ", "   G  "}, {"  GG  ", "G     ", "   gGg", "   ggG", " G    ", "    g "}};

    /** Chocolate brick, set with gold where the hand of a mason could reach, and in some places where it could not. */
    private static String inlaid(int x, int y, int z) {
        if (y < 2 || y > 7) return TOUGH;
        int along = x + z + 600, field = along / 6;
        char c = FIELDS[Math.floorMod(field * 3 + field / 4, 4)][7 - y].charAt(along % 6);
        return c == 'G' ? GOLD : c == 'g' ? "frostbound:gilded_chocolate_bricks" : TOUGH;
    }

    // ---- above it ----

    private void engineRoom() {
        fill(-42, 11, -42, -19, 19, -10, AIR);
        for (int x = -42; x <= -19; x++) for (int z = -42; z <= -22; z++) set(x, DECK, z, LINING);
        // the shaft of the wheel outside, and what it turns
        for (int z = -43; z <= -14; z++) set(-36, 14, z, z % 6 == 0 ? BRASS : "stripped_dark_oak_log axis=z");
        for (int z : new int[]{-38, -28, -18}) gear(-36, 14, z, 3, "z");
        for (int z : new int[]{-40, -24, -14}) { fill(-36, 11, z, -36, 13, z, POST); fill(-36, 15, z, -36, 19, z, CHAIN); }
        for (int z : new int[]{-30, -26}) fill(-29, 11, z, -29, 14, z, POST);
        for (int z = -30; z <= -26; z++) if (z != -28) set(-29, 15, z, BRASS);
        gear(-29, 15, -28, 4, "z");
        for (int[] l : new int[][]{{-39, -33}, {-39, -22}, {-25, -26}, {-33, -15}, {-32, -33}}) hang(l[0], 19, 15, l[1], "waxed_copper_lantern hanging=true");
        sconces(-42, -19, 14, -42, -10, 6, "waxed_copper_lantern");
        // the engine: a boiler lying on two saddles, a flywheel, and the pipe that lets it breathe
        for (int z = -21; z <= -13; z++) for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) {
            if (Math.hypot(a, b) > 2.3) continue;
            boolean cap = z == -21 || z == -13;
            if (cap && Math.hypot(a, b) > 1.6) continue;
            set(-29 + a, 14 + b, z, cap ? a == 0 && b == 0 ? BRASS : COPPER : z % 4 == -1 || z % 4 == -3 && Math.abs(a) == 2 && b == 0 ? CUT : COPPER);
        }
        for (int z : new int[]{-20, -14}) fill(-31, 11, z, -27, 11, z, "polished_tuff");
        for (int z : new int[]{-20, -14}) for (int a : new int[]{-2, 2}) soft(-29 + a, 12, z, "polished_tuff_stairs half=top facing=" + (a < 0 ? E : W));
        duct(-29, 17, -19, -29, 19, -19);
        soft(-29, 17, -15, BRASS);
        soft(-29, 18, -15, "lightning_rod facing=up");
        gear(-24, 14, -17, 3, "x");
        fill(-26, 14, -17, -25, 14, -17, BRASS);
        soft(-32, 14, -17, JOINT);
        soft(-32, 13, -17, "frostbound:copper_pipe_valve facing=west");
        // coal for it, oil for everything else, and a bench with too many tools
        pile(-34, -32, 11, -12, -11, 2, (x, y, z) -> "coal_block");
        soft(-32, 11, -14, "cauldron");
        for (int z = -33; z <= -27; z++) { soft(-42, 11, z, "barrel facing=" + (z % 2 == 0 ? "up" : E)); if (z % 3 != 0) soft(-42, 12, z, z % 2 == 0 ? "barrel facing=east" : "frostbound:brass_block"); }
        for (int x = -33; x <= -26; x++) {
            soft(x, 11, -42, x % 4 == 0 ? "stripped_dark_oak_log axis=y" : "dark_oak_slab type=top");
            soft(x, 13, -42, "spruce_shelf facing=south");
        }
        soft(-32, 12, -42, "grindstone face=floor facing=south");
        soft(-30, 12, -42, "stonecutter facing=south");
        soft(-28, 12, -42, "frostbound:cocoa_mugs");
        soft(-27, 12, -42, "frostbound:star_lantern");
        for (int[] g : new int[][]{{-34, -40}, {-33, -39}, {-26, -39}, {-41, -24}, {-40, -24}}) soft(g[0], 11, g[1], hash(g[0], g[1], 105) < 0.5 ? BRASS : "waxed_cut_copper_slab type=bottom");
        for (int x = -35; x <= -31; x++) for (int z = -26; z <= -23; z++) if (hash(x, z, 106) > 0.35) soft(x, 11, z, "gray_carpet");
        // the machinists have a table by the window, and somebody was winning
        fill(-41, 11, -36, -40, 11, -36, "spruce_slab type=top");
        set(-41, 12, -36, "polished_blackstone_pressure_plate");
        set(-40, 12, -36, "frostbound:cocoa_mugs");
        seat(-41, 11, -37, N);
        seat(-40, 11, -35, S);
        pile(-26, -20, 11, -13, -11, 3, goods);
        pile(-42, -40, 11, -13, -11, 2, goods);
        set(-22, 11, -18, "crafting_table");
        set(-21, 11, -18, "smithing_table");
        set(-20, 11, -18, "anvil facing=west");
        chest(-19, 11, -18, "works_tools", W);
        post(-24, 11, -35, "works.engine", 1);
        // the loft: sugar in sacks, and the door to the roof
        for (int[] s : new int[][]{{-39, -40}, {-38, -40}, {-39, -38}, {-24, -26}, {-38, -30}, {-39, -30}, {-39, -26}, {-38, -26}}) pile(s[0], s[0] + 1, 21, s[1], s[1] + 1, 2, (x, y, z) -> pick("white_wool", "white_wool", "brown_wool"));
        for (int z : new int[]{-39, -33, -27, -18, -12}) for (int x : new int[]{-37, -31, -25}) if (cell(x, 24, z) == 1) hang(x, 31, 24, z, "lantern hanging=true");
        stock(-42, -19, 21, -42, -23, 4, 0.42, new double[][]{{-21, -30}, {-22, -27}, {-31, -27}, {-31, -21}}, (x, y, z) -> pick("white_wool", "white_wool", "brown_wool", "barrel facing=up", "frostbound:elf_gift_crate"));
        stock(-42, -24, 11, -41, -23, 2, 0.55, new double[][]{{-23, -37}, {-31, -34}, {-31, -20}}, (x, y, z) -> pick("barrel facing=up", BRASS, CUT, "frostbound:elf_gift_crate", "barrel facing=north"));
        // a hoist, with something still on the hook
        for (int y = 24; y <= 30; y++) soft(-34, y, -33, CHAIN);
        fill(-35, 22, -34, -34, 23, -33, "white_wool");
        set(-35, 22, -33, "brown_wool");
        fill(-32, 21, -22, -30, 23, -22, AIR);
        for (int x : new int[]{-33, -29}) fill(x, 21, -22, x, 24, -22, POST);
        for (int x = -32; x <= -30; x++) set(x, 24, -22, "dark_oak_log axis=x");
    }

    /** One turn round the tower from the ground to the loft, with doors on the way, and a ladder to the clock. */
    private void stairs() {
        int cx = -19, cz = -34;
        fill(cx - 3, 1, cz - 3, cx + 3, 30, cz + 3, AIR);
        int[] turnX = {3, 3, -3, -3}, turnZ = {3, -3, -3, 3};
        int y = 0;
        for (int side = 0; side < 4; side++) {
            int next = side + 1 & 3, dx = Integer.signum(turnX[next] - turnX[side]), dz = Integer.signum(turnZ[next] - turnZ[side]);
            if (y > 0) set(cx + turnX[side], y, cz + turnZ[side], "dark_oak_planks");
            for (int i = 1; i <= 5; i++) {
                y++;
                set(cx + turnX[side] + dx * i, y, cz + turnZ[side] + dz * i, TREAD + (dx > 0 ? E : dx < 0 ? W : dz > 0 ? S : N));
                if (y > 1) soft(cx + turnX[side] + dx * i, y - 1, cz + turnZ[side] + dz * i, "dark_oak_slab type=top");
            }
        }
        // from the last step back to the door of the loft and to the foot of the ladder, beside the stairs and not over them
        for (int x : new int[]{-3, -2, 3}) set(cx + x, 20, cz + 3, "dark_oak_planks");      // the last step itself stays a step
        fill(cx - 3, 20, cz + 1, cx + 3, 20, cz + 2, "dark_oak_planks");
        fill(cx - 2, 21, cz + 1, cx + 3, 21, cz + 1, "dark_oak_fence");
        // to the hall, but only from this side
        set(-15, 1, -32, "iron_door half=lower facing=east");
        set(-15, 2, -32, "iron_door half=upper facing=east");
        set(-16, 2, -31, "stone_button face=wall facing=west");
        // to the hoard, to the engines, to the loft
        fill(-23, 1, -32, -23, 2, -32, AIR);
        fill(-23, 11, -37, -23, 13, -37, AIR);
        fill(-21, 21, -30, -21, 22, -30, AIR);
        // a plank across to the gallery of the hall
        for (int z = -36; z <= -31; z++) set(-18, 7, z, "dark_oak_planks");
        set(-18, 7, -30, "dark_oak_planks");
        set(-16, 8, -30, AIR);
        for (int x = -18; x <= -16; x++) set(x, 7, -31, "dark_oak_planks");
        set(-16, 8, -30, "iron_door half=lower facing=south");
        set(-16, 9, -30, "iron_door half=upper facing=south");
        set(-17, 9, -31, "stone_button face=wall facing=north");
        set(-16, 7, -29, GRATE);
        for (int h = 21; h <= 30; h++) set(cx - 3, h, cz, "ladder facing=east");
        set(cx - 3, 31, cz, "ladder facing=east");
        fill(cx, 9, cz, cx, 30, cz, CHAIN);
        set(cx, 8, cz, "lantern hanging=true");
        for (int h : new int[]{17, 27}) {                                                                    // two pairs on yokes in the chain
            fill(cx - 1, h + 1, cz, cx + 1, h + 1, cz, "stripped_dark_oak_log axis=x");
            for (int x : new int[]{-1, 1}) set(cx + x, h, cz, "lantern hanging=true");
        }
        // the clock room
        set(cx + 1, 32, cz, "frostbound:brass_block");
        gear(cx + 2, 36, cz, 2, "x");
        gear(cx - 2, 36, cz, 2, "x");
        seat(cx + 3, 32, cz + 3, E);
        set(cx + 3, 32, cz + 2, "barrel facing=up");
        set(cx + 3, 33, cz + 2, "frostbound:cocoa_mugs");
        book(cx + 1, 32, cz - 3, "works_clock", S);
        chest(cx - 3, 32, cz - 3, "works_office", S);
        set(cx, 39, cz, "lantern hanging=true");
    }

    // ---- the roof ----

    private void platform() {
        for (int x = -60; x <= -20; x++) {
            boolean power = x % 6 == 0;
            set(x, DECK, -15, "spruce_planks");
            set(x, DECK + 1, -15, power ? "powered_rail powered=false shape=east_west" : "rail shape=east_west");      // the keeper puts the redstone under them
        }
        set(-19, DECK + 1, -15, "red_wool");
        set(-19, DECK + 2, -15, LAMP);
        for (int x = -59; x <= -47; x++) for (int z : new int[]{-20, -10}) set(x, DECK + 1, z, x % 6 == 0 ? POST : "frostbound:garland_railing");
        for (int x = -54; x <= -48; x += 6) for (int z : new int[]{-20, -10}) set(x, DECK + 2, z, LAMP);
        for (int x : new int[]{-42, -36, -30, -24}) {
            seat(x, DECK + 1, -20, N);
            seat(x + 1, DECK + 1, -20, N);
            seat(x, DECK + 1, -10, S);
        }
        for (int x = -45; x <= -25; x += 10) hang(x, DECK + 10, DECK + 7, -15, "frostbound:solstice_chandelier");
        pile(-39, -38, DECK + 1, -20, -19, 2, goods);
        pile(-27, -26, DECK + 1, -11, -10, 2, goods);
        set(-34, DECK + 1, -10, "barrel facing=up");
        set(-34, DECK + 2, -10, "lantern");
        post(-33, DECK + 1, -11, "works.hortensia", 2);
        post(-43, DECK + 1, -18, "works.station_1", 0);
        note(-28, DECK + 3, -21, "works.station_2", S);
        set(-47, DECK + 1, -18, "frostbound:striped_rail_signal lamp=false green=false");
        set(-47, DECK + 2, -18, "frostbound:striped_rail_signal lamp=false green=false");
        set(-47, DECK + 3, -18, "frostbound:striped_rail_signal lamp=true green=false");
        set(LEVER[0], LEVER[1], LEVER[2], "frostbound:dispatch_lever facing=north");
    }

    // ---- outside ----

    private void yards() {
        // what is delivered at the back, and what waits to be fetched on the east side
        for (int[] p : new int[][]{{47, 18, 50, 24}, {47, 30, 49, 36}, {12, 43, 20, 45}, {30, 43, 38, 45}, {-30, 32, -24, 34}, {-12, 39, -4, 41}, {46, -20, 49, -14}, {46, -2, 48, 4}})
            for (int x = p[0]; x <= p[2]; x++) for (int z = p[1]; z <= p[3]; z++) if (rim(x, z) < 0.95 && cell(x, 1, z) == 0 && cell(x, 0, z) != 0)
                for (int y = 1, n = (int) (3.4 * noise(x, z, 3, 102)); y <= n; y++) set(x, y, z, goods.at(x, y, z));
        // copper outside the walls, thick as a tree
        duct(45, 14, 10, 45, 14, 18);
        duct(45, 1, 10, 45, 13, 10);
        duct(-47, 2, -4, -47, 14, -4);
        duct(-47, 14, -4, -47, 14, 24);
        duct(-47, 1, 24, -47, 13, 24);
        duct(24, 12, 42, 24, 1, 42);
        duct(8, 12, 42, 24, 12, 42);
        // firs that found a hold
        var taken = new ArrayList<int[]>();
        for (int i = 0; i < 900 && taken.size() < 17; i++) {
            int x = between(-60, 60), z = between(-57, 55), r = 2;
            if (rim(x, z) > 0.94 || taken.stream().anyMatch(t -> Math.hypot(t[0] - x, t[1] - z) < 7) || Math.abs(x) < 9 && z < -40 || x > -36 && x < -18 && z < -44) continue;
            boolean free = true;
            for (int a = -r; a <= r && free; a++) for (int b = -r; b <= r && free; b++) for (int y = 1; y <= 8 && free; y++) free = cell(x + a, y, z + b) == 0 && cell(x + a, 0, z + b) != 0;
            if (!free) continue;
            taken.add(new int[]{x, z});
            fir(x, z, between(5, 8));
        }
        for (int i = 0; i < 70; i++) {
            int x = between(-60, 60), z = between(-57, 55);
            if (rim(x, z) > 0.96 || cell(x, 1, z) != 0 || cell(x, 0, z) == 0) continue;
            set(x, 1, z, pick("frostbound:candy_cane_sprout", "frostbound:small_pink_lollipop", "frostbound:small_yellow_lollipop", "snow layers=2", "snow layers=3", "frostbound:frost_tuft"));
        }
        // lamps along the path to the gate
        for (int z : new int[]{-56, -50}) for (int x : new int[]{-5, 5}) if (rim(x, z) < 0.99) {
            fill(x, 1, z, x, 2, z, "dark_oak_fence");
            set(x, 3, z, LAMP);
        }
        for (int x = -3; x <= 3; x++) for (int z = -61; z <= -47; z++) if (cell(x, 0, z) != 0 && noise(x, z, 3, 103) + 0.12 * (3 - Math.abs(x)) > 0.45) set(x, 0, z, "polished_granite");
        // stars under the cloud
        for (int i = 0; i < 26; i++) {
            int x = between(-48, 48), z = between(-44, 42), y = 0;
            while (y > -DOWN && cell(x, y, z) != 0) y--;
            if (y >= -3 || y < -DOWN + 9) continue;
            int length = between(2, 5);
            for (int k = 0; k < length; k++) set(x, y - k, z, CHAIN);
            ReefIsland.star(this, x, y - length, z, i % 4 == 0);
        }
    }

    private void fir(int x, int z, int tall) {
        for (int y = 1; y <= tall; y++) set(x, y, z, "spruce_log axis=y");
        for (int y = 2; y <= tall + 1; y++) {
            double r = y > tall ? 0.5 : (tall - y + 1) * 0.42 + (y % 2 == 0 ? 0.9 : 0.2);
            for (int a = -3; a <= 3; a++) for (int b = -3; b <= 3; b++) if (Math.hypot(a, b) <= r) soft(x + a, y, z + b, hash(x + a * 3 + y, z + b, 104) > 0.8 ? "frostbound:fairy_light_spruce_leaves" : "spruce_leaves persistent=true");
        }
        set(x, tall + 2, z, "snow layers=1");
        set(x, tall + 1, z, "spruce_leaves persistent=true");
    }

    static { assert Arrays.stream(VALVES).allMatch(v -> v.length == 4); }
}
