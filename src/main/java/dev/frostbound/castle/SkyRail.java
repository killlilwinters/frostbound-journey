package dev.frostbound.castle;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The Sky-Rail: a trestle from the roof of the Confectionery Works to a halt before the gate of the Citadel, and beside it, on legs of its own, the pipeline that keeps the Citadel in cocoa.
 *
 * <p>It is far longer than anything else in the sky, so it is cut into squares. Every square draws the whole line, in the coordinates of the world, and keeps what lies inside it. For that,
 * nothing here may depend on what a square can see: chance comes from the place alone.
 */
public final class SkyRail extends Canvas {
    /** The squares: the middle of each, in the world. They overlap by the one cell round the edge that no square can finish. */
    public static final int[][] SQUARES = {{211, -114}, {145, -114}, {79, -92}, {30, -64}};
    public static final int REACH = 34, MIDDLE = 104;
    private static final int FROM = 227, BEND = 110, LINE = -111, HOME = -60, TURN = 59, TO = 13;
    private static final int PIPE_FROM = 243, PIPE_LINE = -123, PIPE_HOME = -67, PIPE_BEND = 113, PIPE_TURN = 57, TANK = 20, EAST = 30;
    /** Where the engine stands at the halt, and where it comes into sight of it. */
    public static final int[] HALT = {TO + 1, 91, HOME}, HALT_ENTRY = {75, 97, -76}, STATION_ENTRY = {170, grade(170), LINE};

    private static final String BEAM = ReefIsland.BEAM, JOINT = ReefIsland.JOINT, LEG = "dark_oak_log axis=y", PLANK = "spruce_planks", LAMP = "frostbound:star_lantern", FENCE = "spruce_fence",
            CUT = "waxed_cut_copper", COPPER = "waxed_copper_block", TUBE = "frostbound:glass_fluid_pipe", BRASS = "frostbound:brass_block", TILE = "deepslate_tile_stairs half=bottom facing=";

    private final int cx, cz;

    public SkyRail(int cx, int cz, int reach) {
        super(8_224_1224L, reach, 46, 26);
        this.cx = cx;
        this.cz = cz;
        feet();
        trestle();
        halfway();
        pipeline();
        halt();
        finish();
        for (int x = -reach; x <= reach; x++) for (int z = -reach; z <= reach; z++) if (Math.max(Math.abs(x), Math.abs(z)) == reach) for (int y = -down; y <= up; y++) erase(x, y, z);
        signs.removeIf(s -> !inside(s.x(), s.y(), s.z()));
        chests.removeIf(c -> !inside(c.x(), c.y(), c.z()));
    }

    // ---- in the coordinates of the world ----

    private void put(int x, int y, int z, String spec) { set(x - cx, y - MIDDLE, z - cz, spec); }

    private void ease(int x, int y, int z, String spec) { soft(x - cx, y - MIDDLE, z - cz, spec); }

    private boolean free(int x, int y, int z) { return open(x - cx, y - MIDDLE, z - cz); }

    private void box(int x1, int y1, int z1, int x2, int y2, int z2, String spec) { for (int x = x1; x <= x2; x++) for (int y = y1; y <= y2; y++) for (int z = z1; z <= z2; z++) put(x, y, z, spec); }

    // ---- the line ----

    /** The height of the rails over this X. */
    private static int grade(int x) {
        return x >= BEND ? 113 - Math.clamp((FROM - 1 - x) / 7, 0, 16) : 97 - Math.clamp((TURN + 2 - x) / 5, 0, 6);
    }

    /** All rails, from the roof of the Works to the halt. */
    static List<int[]> rails() {
        var line = new ArrayList<int[]>();
        for (int x = FROM; x > BEND; x--) line.add(new int[]{x, grade(x), LINE});
        for (int k = 0; k < BEND - TURN; k++) {
            line.add(new int[]{BEND - k, 97, LINE + k});
            line.add(new int[]{BEND - k, 97, LINE + k + 1});
        }
        for (int x = TURN; x >= TO; x--) line.add(new int[]{x, grade(x), HOME});
        return line;
    }

    /** All pipes, from the wall of the Works to the tank at the halt: the lower one of each pair. It comes down one block in every box. */
    public static List<int[]> pipes() {
        var line = new ArrayList<int[]>();
        for (int x = PIPE_FROM; x > PIPE_BEND; x--) line.add(new int[]{x, pipe(x), PIPE_LINE});
        for (int k = 0; k < PIPE_BEND - PIPE_TURN; k++) {
            line.add(new int[]{PIPE_BEND - k, 98, PIPE_LINE + k});
            line.add(new int[]{PIPE_BEND - k, 98, PIPE_LINE + k + 1});
        }
        for (int x = PIPE_TURN; x > TANK; x--) line.add(new int[]{x, pipe(x), PIPE_HOME});
        return line;
    }

    private static int pipe(int x) { return x >= PIPE_BEND ? 110 - Math.clamp((246 - x) / 10, 0, 12) : 98 - Math.clamp((58 - x) / 10, 0, 3); }

    /** Where the pipeline has a box and legs under it. */
    private static List<int[]> boxes() {
        var at = new ArrayList<int[]>();
        for (int x = 236; x > PIPE_BEND + 2; x -= 10) at.add(new int[]{x, pipe(x), PIPE_LINE});
        for (int k = 5; k < PIPE_BEND - PIPE_TURN - 2; k += 9) at.add(new int[]{PIPE_BEND - k, 98, PIPE_LINE + k});
        for (int x = 48; x > TANK + 5; x -= 10) at.add(new int[]{x, pipe(x), PIPE_HOME});
        return at;
    }

    /** The bents of the trestle: where they stand, which way is across, and the height of the rails. */
    private record Bent(int x, int z, int nx, int nz, int y, int number) {}

    private static List<Bent> bents() {
        var at = new ArrayList<Bent>();
        int n = 0;
        for (int x = FROM - 5; x > BEND; x -= 8) at.add(new Bent(x, LINE, 0, 1, grade(x), n++));
        for (int k = 3; k < BEND - TURN; k += 6) at.add(new Bent(BEND - k, LINE + k, 1, 1, 97, n++));
        for (int x = TURN - 4; x > EAST + 1; x -= 8) at.add(new Bent(x, HOME, 0, 1, grade(x), n++));
        return at;
    }

    // ---- what it stands on ----

    /** Wherever a leg comes down there is a cloud under it. Nobody has ever looked into how that works. */
    private void feet() {
        for (Bent b : bents()) if (b.x > 26) puff(b.x, b.y - depth(b.x, b.z), b.z, 5.4 + 1.8 * hash(b.x, b.z, 3), b.x);
        for (int[] b : boxes()) if (b[0] > 30) puff(b[0], b[1] - depth(b[0], b[2]), b[2], 4.2 + 1.6 * hash(b[0], b[2], 3), b[0]);
    }

    private static int depth(int x, int z) { return 12 + (int) (5 * hash(x, z, 8)); }

    /** A flat one, white, and with some of the colours of the reefs the nearer it is to them. */
    private void puff(int x0, int y0, int z0, double r, int east) {
        int n = (int) Math.ceil(r + 1);
        for (int dx = -n; dx <= n; dx++) for (int dz = -n; dz <= n; dz++) {
            int x = x0 + dx, z = z0 + dz;
            double d = Math.hypot(dx, dz * 1.15) / (r * (0.8 + 0.4 * noise(x + 900, z + 900, 3.4, 12)));
            if (d >= 1) continue;
            int under = (int) Math.round(2.7 * Math.sqrt(1 - d * d)), over = d < 0.5 + 0.3 * (hash(x, z, 5) - 0.5) ? 1 : 0;
            for (int y = -under; y <= over; y++) {
                double tint = noise(x + y * 2.3 + 900, z - y * 1.9 + 900, 3.1, 20);
                ease(x, y0 + y, z, y < 0 && east > 90 && tint < 0.34 ? ReefIsland.PINK : y < 0 && east > 90 && tint > 0.74 ? ReefIsland.CYAN : ReefIsland.CLOUD);
            }
        }
    }

    // ---- the trestle ----

    private void trestle() {
        // the deck: planks to walk on beside the rails, a beam along each edge, and a fence on that. Where two stretches meet, whatever lies nearer to its rails wins
        for (int x = FROM; x >= BEND - 1; x--) for (int w = -2; w <= 2; w++) offer(x, LINE + w, Math.abs(w), grade(Math.max(x, BEND)), grade(Math.max(x, BEND) + 1), true);
        for (int x = TURN - 1; x <= BEND + 4; x++) for (int z = LINE - 4; z <= HOME + 4; z++) {
            int across = x + z + 1, along = x - z;                                                   // the rails take 0 and 1 across
            if (along <= BEND - LINE + 1 && along >= TURN - HOME) offer(x, z, across <= 0 ? -across : across - 1, 97, 97, false);
        }
        for (int x = TURN + 2; x >= TO; x--) for (int w = -2; w <= 2; w++) offer(x, HOME + w, Math.abs(w), grade(Math.min(x, TURN)), grade(Math.min(x, TURN) + 1), true);
        for (Plank p : deck.values()) deck(p);
        for (Bent b : bents()) bent(b);
        // the rails
        var line = rails();
        int flat = 0;
        for (int i = 0; i < line.size(); i++) {
            int[] p = line.get(i), a = line.get(Math.max(0, i - 1)), b = line.get(Math.min(line.size() - 1, i + 1));
            boolean straight = a[2] == b[2], up = straight && a[1] > p[1];
            flat = up || !straight ? 0 : flat + 1;
            boolean power = up ? p[0] % 2 == 0 : straight && (flat == 5 || p[0] % 11 == 0);
            String shape = straight ? up ? "ascending_east" : "east_west" : a[0] > p[0] ? "south_east" : "north_west";
            put(p[0], p[1] - 1, p[2], power ? "redstone_block" : i % 3 == 0 ? "stripped_spruce_log axis=z" : PLANK);
            put(p[0], p[1], p[2], power ? "powered_rail powered=true shape=" + shape : "rail shape=" + shape);
            if (power) ease(p[0], p[1] - 2, p[2], PLANK);
            for (int y = 1; y <= 3; y++) put(p[0], p[1] + y, p[2], AIR);
        }
    }

    /** {@code off}: 0 under the rails, 1 beside them, 2 and more at the edge. {@code east}: how high the rails are one block further up the line. */
    private record Plank(int x, int z, int off, int y, int east, boolean straight) {}

    private final Map<Long, Plank> deck = new LinkedHashMap<>();

    private void offer(int x, int z, int off, int y, int east, boolean straight) {
        if (off <= (straight ? 2 : 3)) deck.merge((long) x << 32 ^ z & 0xFFFFFFFFL, new Plank(x, z, off, y, east, straight), (a, b) -> b.off < a.off ? b : a);
    }

    private void deck(Plank p) {
        int x = p.x, y = p.y, z = p.z;
        if (p.off <= 1) {
            put(x, y - 1, z, hash(x, z, 31) < 0.2 ? "stripped_spruce_log axis=z" : PLANK);
            put(x, y, z, p.east > y ? "spruce_stairs half=bottom facing=east" : AIR);
            for (int k = 1; k <= 2; k++) put(x, y + k, z, AIR);
            return;
        }
        String beam = p.straight ? BEAM + " axis=x" : "dark_oak_planks";
        put(x, y - 1, z, beam);
        if (p.off == 2) ease(x, y - 2, z, beam);
        put(x, y, z, FENCE);
        if (p.east > y) put(x, y + 1, z, FENCE);
    }

    /** The column of a leg, or of whatever stands so far within it. */
    private static int[] side(Bent b, int side, int in) {
        if (b.nx == 0) return new int[]{b.x, b.z + side * (2 - in)};
        return side > 0 ? new int[]{b.x + 2 - (in + 1) / 2, b.z + 2 - in / 2} : new int[]{b.x - 2 + in / 2, b.z - 1 + (in + 1) / 2};
    }

    private void bent(Bent b) {
        int deep = depth(b.x, b.z);
        String beam = b.nx == 0 ? BEAM + " axis=z" : "dark_oak_planks";
        for (int down : new int[]{3, 7}) for (int s = -1; s <= 1; s += 2) for (int in = 0; in <= (b.nx == 0 ? 2 : 4); in++) {
            int[] p = side(b, s, in);
            ease(p[0], b.y - down, p[1], beam);
        }
        for (int s = -1; s <= 1; s += 2) {
            int[] p = side(b, s, 0);
            for (int k = 1; k <= deep + 1; k++) {
                // the feet stand a little apart
                boolean wide = k >= 9;
                put(p[0] + (wide && b.nx != 0 ? s : 0), b.y - k, p[1] + (wide && b.nx == 0 ? s : 0), LEG);
                if (k == 9) put(p[0], b.y - k, p[1], LEG);
            }
            // struts along the line, so that the deck does not look laid upon poles
            if (b.nx == 0) for (int d = -1; d <= 1; d += 2) {
                ease(b.x + d, b.y - 3, p[1], BEAM + " axis=x");
                ease(b.x + 2 * d, b.y - 3, p[1], "spruce_stairs half=top facing=" + (d > 0 ? W : E));
                ease(b.x + d, b.y - 4, p[1], "spruce_stairs half=top facing=" + (d > 0 ? W : E));
            }
            // on both sides a post, and on one of them an arm that holds a lantern over the walkway
            boolean lamp = b.number % 2 == 0 == s > 0;
            for (int k = 0; k <= (lamp ? 3 : 0); k++) put(p[0], b.y + k, p[1], k == 0 ? "stripped_dark_oak_log axis=y" : FENCE);
            if (!lamp) {
                put(p[0], b.y + 1, p[1], LAMP);
                continue;
            }
            int[] end = p;
            for (int in = 1; in <= (b.nx == 0 ? 1 : 2); in++) {
                end = side(b, s, in);
                put(end[0], b.y + 3, end[1], FENCE);
            }
            put(end[0], b.y + 2, end[1], LAMP + " hanging=true");
        }
        if (b.nx == 0) for (int w = -1; w <= 1; w++) for (int s = -1; s <= 1; s += 2) ease(b.x, b.y - 5 + s * w, b.z + w, FENCE);
    }

    // ---- half way ----

    /** A platform for nobody, with the water tower the engine drinks from. */
    private void halfway() {
        int y = 96;
        for (int x = 80; x <= 98; x++) for (int z = -92; z <= -74; z++) {
            int across = x + z + 1, along = Math.abs(x - z - 171);
            if (across < 2 || across > 11 || along > 9 || across < 5 && along > 3) continue;
            put(x, y, z, hash(x, z, 31) < 0.2 ? "dark_oak_planks" : PLANK);
            put(x, y + 1, z, across > 4 && (across >= 10 || along >= 8) ? FENCE : AIR);
        }
        for (int[] leg : new int[][]{{94, -85}, {86, -77}}) {
            for (int k = 1; k <= 13; k++) put(leg[0], y - k, leg[1], LEG);
            puff(leg[0], y - 12, leg[1], 4.4, leg[0]);
            put(leg[0], y + 1, leg[1], "stripped_dark_oak_log axis=y");
            put(leg[0], y + 2, leg[1], LAMP);
        }
        // the tower: four legs, a round tank with hoops, a hat of tiles and a spout that reaches over the rails
        int tx = 90, tz = -84;
        for (int dx = -1; dx <= 1; dx += 2) for (int dz = -1; dz <= 1; dz += 2) for (int k = -11; k <= 4; k++) put(tx + dx, y + k, tz + dz, LEG);
        puff(tx, y - 12, tz, 5.6, tx);
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
            if (corner) continue;
            boolean rim = Math.max(Math.abs(dx), Math.abs(dz)) == 2;
            for (int k = 5; k <= 9; k++) put(tx + dx, y + k, tz + dz, k == 5 ? "dark_oak_planks" : !rim ? "water" : k == 7 ? CUT : k == 9 ? "stripped_spruce_log axis=" + (Math.abs(dx) == 2 ? "z" : "x") : PLANK);
        }
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            int m = Math.max(Math.abs(dx), Math.abs(dz)), n = Math.min(Math.abs(dx), Math.abs(dz));
            if (m == 3 && n > 1) continue;
            put(tx + dx, y + 13 - m, tz + dz, m == 0 ? BRASS : TILE + (Math.abs(dx) >= Math.abs(dz) ? dx > 0 ? W : E : dz > 0 ? N : S));
            if (m < 3) for (int k = 10; k < 13 - m; k++) put(tx + dx, y + k, tz + dz, "dark_oak_planks");
        }
        for (int x = tx - 5; x <= tx - 3; x++) put(x, y + 6, tz, COPPER);
        put(tx - 6, y + 6, tz, "waxed_cut_copper_stairs half=top facing=east");
        put(tx - 5, y + 5, tz, "iron_chain axis=y");
        for (int[] ice : new int[][]{{2, -1}, {-1, 2}, {2, 1}, {0, -2}}) for (int k = 0; k < 2 + (ice[0] & 1); k++) ease(tx + ice[0], y + 4 - k, tz + ice[1], "icicle vertical_direction=down");
        sign(85, y + 1, -80, "works.halfway", 1);
        put(87, y + 1, -79, "barrel facing=up");
        put(87, y + 2, -79, LAMP);
        put(88, y + 1, -79, "barrel facing=west");
    }

    private void sign(int x, int y, int z, String key, int quarters) { post(x - cx, y - MIDDLE, z - cz, key, quarters); }

    // ---- the pipeline ----

    private void pipeline() {
        for (int[] p : pipes()) for (int k = 0; k < 2; k++) put(p[0], p[1] + k, p[2], TUBE);
        for (int[] b : boxes()) {
            boolean across = b[2] == PIPE_LINE || b[2] == PIPE_HOME;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int y = -1; y <= 3; y++) {
                boolean middle = dx == 0 && dz == 0, edge = Math.abs(dx) + Math.abs(dz) == 2 || y == -1 || y == 3;
                if (!middle || y == -1 || y == 3) put(b[0] + dx, b[1] + y, b[2] + dz, edge ? CUT : COPPER);
            }
            for (int y = 0; y <= 2; y++) put(b[0], b[1] + y, b[2], JOINT);
            // where the glass goes in and out: a box is one block higher on the side of the Works
            boolean step = across && pipe(b[0] + 1) > b[1];
            for (int k = 0; k < 2; k++) {
                if (across) {
                    put(b[0] + 1, b[1] + k + (step ? 1 : 0), b[2], TUBE);
                    put(b[0] - 1, b[1] + k, b[2], TUBE);
                } else {
                    // on the slant the line comes in over one corner of the box and leaves over the opposite one
                    put(b[0] + 1, b[1] + k, b[2] - 1, TUBE);
                    put(b[0] + 1, b[1] + k, b[2], TUBE);
                    put(b[0], b[1] + k, b[2] + 1, TUBE);
                    put(b[0] - 1, b[1] + k, b[2] + 1, TUBE);
                }
            }
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (hash(b[0] + dx, b[2] + dz, 9) < 0.7) put(b[0] + dx, b[1] + 4, b[2] + dz, "snow layers=" + (1 + (int) (3 * hash(b[0] + dx, b[2] + dz, 10))));
            int deep = b[0] > 30 ? depth(b[0], b[2]) + 1 : 9;
            for (int side = -1; side <= 1; side += 2) for (int k = 2; k <= deep; k++) put(b[0] + (across ? 0 : side), b[1] - k, b[2] + side, LEG);
            for (int k = 5; k < deep - 2; k += 5) if (across) ease(b[0], b[1] - k, b[2], BEAM + " axis=z"); else {
                ease(b[0], b[1] - k, b[2], "dark_oak_planks");
                ease(b[0] + 1, b[1] - k, b[2], "dark_oak_planks");
                ease(b[0], b[1] - k, b[2] - 1, "dark_oak_planks");
            }
        }
        // out of the wall of the Works, through a collar
        for (int dz = -2; dz <= 2; dz++) for (int y = -2; y <= 3; y++) {
            boolean corner = Math.abs(dz) == 2 && (y == -2 || y == 3), hole = dz == 0 && (y == 0 || y == 1);
            if (!corner) put(PIPE_FROM + 1, 110 + y, PIPE_LINE + dz, hole ? JOINT : Math.abs(dz) == 2 || y == -2 || y == 3 ? CUT : COPPER);
        }
        // and into the tank
        int tx = TANK - 1, tz = PIPE_HOME;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int y = 90; y <= 97; y++) {
            boolean corner = dx != 0 && dz != 0;
            put(tx + dx, y, tz + dz, dx == 0 && dz == 0 && y < 97 ? JOINT : y == 93 ? BRASS : corner || y == 97 || y == 90 ? CUT : COPPER);
        }
        for (int k = 0; k < 2; k++) put(tx + 1, 95 + k, tz, JOINT);
        put(tx, 98, tz, "waxed_cut_copper_slab type=bottom");
        put(tx, 92, tz + 1, JOINT);
        put(tx, 92, tz + 2, "frostbound:copper_pipe_valve facing=south");
        put(tx, 91, tz + 2, "cauldron");
    }

    // ---- the halt before the Citadel ----

    private void halt() {
        int west = TO - 1, east = EAST;
        // level ground up to the plaza of the island, and a platform on the side of the pipes
        for (int x = 4; x < west; x++) for (int z = HOME - 3; z <= HOME - 1; z++) {
            put(x, 90, z, hash(x, z, 40) < 0.3 ? "packed_mud" : hash(x, z, 40) < 0.5 ? "mud_bricks" : "frostbound:gingerbread_stone");
            for (int y = 91; y <= 93; y++) put(x, y, z, AIR);
        }
        for (int x = west; x <= east; x++) for (int z = HOME - 4; z <= HOME - 1; z++) {
            boolean kerb = z == HOME - 1;
            put(x, 90, z, kerb ? "polished_granite" : hash(x, z, 31) < 0.2 ? "stripped_spruce_log axis=z" : PLANK);
            for (int y = 91; y <= 95; y++) if (free(x, y, z) || y == 91) put(x, y, z, AIR);
            if (z == HOME - 4 && x > 20) {
                put(x, 91, z, FENCE);
                ease(x, 89, z, BEAM + " axis=x");
            }
        }
        for (int z = HOME - 4; z < HOME - 1; z++) put(east, 91, z, FENCE);
        for (int x = west; x < 21; x++) put(x, 91, HOME + 2, x % 4 == 0 ? "stripped_dark_oak_log axis=y" : FENCE);
        for (int x : new int[]{22, east}) for (int z : new int[]{HOME - 4, HOME + 2}) for (int y = 88; y > 80; y--) ease(x, y, z, LEG);
        // the buffers
        for (int z = HOME - 1; z <= HOME + 1; z++) put(west, 91, z, BEAM + " axis=z");
        put(west, 92, HOME, "frostbound:striped_rail_signal");
        for (int y = 92; y <= 94; y++) for (int z = HOME - 1; z <= HOME + 1; z++) if (z != HOME || y > 93) put(west, y, z, AIR);
        // a roof to wait under: the back closed, with a window, a bench along it and a stove
        int x1 = 23, x2 = 28, back = HOME - 4, front = HOME - 2;
        for (int x = x1; x <= x2; x++) for (int y = 91; y <= 93; y++) {
            boolean post = x == x1 || x == x2;
            put(x, y, back, post ? "stripped_dark_oak_log axis=y" : y == 92 && x > x1 + 1 && x < x2 - 1 ? "frostbound:candlelit_glass" : PLANK);
            if (post) put(x, y, front, "stripped_dark_oak_log axis=y");
        }
        for (int x = x1 - 1; x <= x2 + 1; x++) {
            boolean gable = x == x1 || x == x2;
            put(x, 94, back - 1, TILE + S);
            put(x, 95, back, TILE + S);
            put(x, 96, back + 1, "deepslate_tile_slab type=bottom");
            put(x, 95, front, TILE + N);
            put(x, 94, front + 1, TILE + N);
            put(x, 94, back, "dark_oak_planks");
            put(x, 95, back + 1, "stripped_dark_oak_log axis=x");
            put(x, 94, front, "stripped_dark_oak_log axis=x");
            if (gable) put(x, 94, back + 1, "dark_oak_planks");
        }
        for (int x = x1 + 1; x <= x1 + 3; x++) put(x, 91, back + 1, "spruce_stairs half=bottom facing=north");
        put(x2 - 1, 91, back + 1, "furnace facing=south lit=true");
        put(x1 + 3, 94, back + 1, LAMP + " hanging=true");
        // who has been waiting here, and for what
        sign(west + 1, 91, HOME - 4, "works.halt", 0);
        sign(TANK - 3, 91, HOME - 4, "works.halt_tap", 0);
        put(west, 91, HOME - 3, "bell attachment=floor facing=north");
        put(15, 91, HOME - 4, "frostbound:elf_gift_crate");
        put(TANK, 91, HOME - 4, "barrel facing=up");
        put(TANK, 92, HOME - 4, "frostbound:cocoa_mugs");
        put(east - 1, 91, HOME - 2, "frostbound:gold_gift_block filled=false");
    }
}
