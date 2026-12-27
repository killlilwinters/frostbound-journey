package dev.frostbound.castle;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/**
 * Santa's Workshop Citadel: a fairy-tale castle that grew into a steam-driven toy factory.
 *
 * <p>The Great Workshop Hall in the middle is Astra's, read from {@code data/frostbound/citadel/hall.txt}. Everything around
 * it is drawn here. The gate looks north, Y 0 is the floor of the yard, and the middle of the hall is a little south of the origin.
 */
public final class SantaCitadel extends Canvas {
    private static final String POST = "spruce_log axis=y", DARK = "dark_oak_log axis=y", BRASS = "frostbound:brass_block", COPPER = "waxed_copper_block",
            PANE = "frostbound:candlelit_glass", GLOW = "shroomlight", FAIRY = "frostbound:fairy_light_spruce_leaves", LIGHT = "frostbound:star_lantern hanging=true",
            SNOW = "snow_block", GARLAND = "frostbound:festive_garland facing=", STRINGS = "frostbound:colored_string_lights";
    private static final String[] LEDGES = {"deepslate_tiles", "cut_copper", "stone_bricks", "polished_andesite", "tuff_bricks", "dark_oak", "spruce_planks"};
    private static final String[] STONE = {"stone_bricks", "stone_bricks", "stone_bricks", "stone_bricks", "stone_bricks", "cracked_stone_bricks", "andesite", "polished_andesite", "tuff_bricks", "stone_bricks"};
    private static final String[] BRICK = {"bricks", "bricks", "bricks", "bricks", "bricks", "bricks", "bricks", "granite", "bricks", "polished_granite"};
    private static final String[] PAVE = {"stone_bricks", "polished_andesite", "andesite", "stone_bricks", "cracked_stone_bricks", "polished_tuff", "stone_bricks", "snow_block"};

    private final Brush stone = (x, y, z) -> STONE[rng.nextInt(STONE.length)];
    private final Brush brick = (x, y, z) -> BRICK[rng.nextInt(BRICK.length)];
    /** Slates and green copper under wind-blown snow. */
    private final Brush roof = (x, y, z) -> noise(x + y * 0.7, z - y * 0.7, 4.5, 11) > 0.56 ? SNOW : chance(0.2) ? "waxed_weathered_cut_copper" : chance(0.12) ? "cracked_deepslate_tiles" : "deepslate_tiles";
    private final Brush green = (x, y, z) -> noise(x + y * 0.8, z - y * 0.8, 3.5, 23) > 0.66 ? SNOW : chance(0.3) ? "waxed_weathered_copper" : chance(0.12) ? "waxed_oxidized_cut_copper" : "waxed_weathered_cut_copper";
    private final Brush copper = (x, y, z) -> chance(0.82) ? COPPER : "waxed_cut_copper";

    private final boolean drawn;

    /** {@code drawn} shows clockwork and moving gifts as plain blocks, for the offline preview. */
    public SantaCitadel(boolean drawn, boolean annex) {
        super(annex ? 2413 : 2412, annex ? R : SHORE, DOWN, UP);
        this.drawn = drawn;
        if (annex) {
            toyIsland();
            strings(STRINGS, 2, LEDGES);
            drips(0.05);
            dust();
            finish();
            return;
        }
        curtain();
        shell();
        facade();
        crownTower();
        works();
        boilerHouse();
        apse();
        belfry();
        watchtower();
        gatehouse();
        walk();
        climbs();
        bridge();
        nutcracker(-15, -49);
        nutcracker(15, -49);
        pipes();
        skyBridge(-43, -14, CLOCK, -20, W);
        skyBridge(14, 42, CLOCK, -20, E);
        for (int x : new int[]{-13, 13}) {                                                                   // through the wall into the clock room
            fill(x, CLOCK, -21, x, CLOCK, -19, "spruce_planks");
            fill(x, CLOCK + 1, -21, x, CLOCK + 3, -19, AIR);
        }
        hall();
        gateWall();
        furnish();
        workshop();
        boilers();
        packing();
        porchRooms();
        yard();
        stage();
        gloom();
        shore();
        strings(STRINGS, 2, LEDGES);
        drips(0.04);
        dust();
        finish();
    }

    // ---- the island ----

    /** No part of the island lies further from the centre than this. */
    public static final int SHORE = 86;

    /**
     * Below 1 inside the island's outline. The cloud generator shapes the land with it. A dozen blocks of cloud lie open all round the walls,
     * with a cove in front of the gate for the bridge.
     */
    public static double rim(double x, double z) {
        double dz = z - 4, rz = dz < 0 ? 69 - 9 * Math.exp(-Math.pow(x / 17, 4)) : 77, a = Math.atan2(dz, x);
        return Math.hypot(x / 80, dz / rz) / (1 + 0.04 * Math.sin(3 * a - 1.2) + 0.025 * Math.sin(7 * a - 1));
    }

    /** What lies outside the walls: a walk right round the castle, with lamps, firs, benches and what the storm blew off the sleigh. */
    private void shore() {
        int n = 2 * SHORE + 1;
        int[] far = new int[n * n];             // steps from the nearest wall
        var next = new java.util.ArrayDeque<int[]>();
        java.util.Arrays.fill(far, -1);
        for (int x = -SHORE; x <= SHORE; x++) for (int z = -SHORE; z <= SHORE; z++) {
            boolean built = Math.abs(x) <= 6 && z < -44;
            for (int y = 0; y <= 5 && !built; y++) built = !open(x, y, z);
            if (built) { far[(x + SHORE) * n + z + SHORE] = 0; next.add(new int[]{x, z}); }
        }
        while (!next.isEmpty()) {
            int[] at = next.poll();
            int steps = far[(at[0] + SHORE) * n + at[1] + SHORE];
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                int x = at[0] + dx, z = at[1] + dz;
                if (Math.abs(x) > SHORE || Math.abs(z) > SHORE || far[(x + SHORE) * n + z + SHORE] >= 0) continue;
                far[(x + SHORE) * n + z + SHORE] = steps + 1;
                next.add(new int[]{x, z});
            }
        }
        var lawn = new java.util.ArrayList<int[]>();
        for (int x = -SHORE; x <= SHORE; x++) for (int z = -SHORE; z <= SHORE; z++) {
            int d = far[(x + SHORE) * n + z + SHORE];
            double rim = rim(x, z);
            if (d < 1 || rim > 0.93) continue;
            if (d >= 3 && d <= 5 && (d == 4 ? chance(0.9) : chance(0.6))) set(x, 0, z, PAVE[rng.nextInt(PAVE.length)]);
            if (d >= 7) lawn.add(new int[]{x, z, d});
        }
        // Out of the gate and round the corner: the parapet opens where the bridge meets the cloud.
        for (int s : new int[]{-1, 1}) {
            fill(s * 6, 1, -53, s * 6, 4, -51, AIR);
            for (int x = 6; x <= 10; x++) for (int z = -53; z <= -51; z++) if (rim(x, z) < 0.99) set(s * x, 0, z, PAVE[rng.nextInt(PAVE.length)]);
        }
        java.util.Collections.shuffle(lawn, rng);
        var taken = new java.util.ArrayList<int[]>();
        int firs = 0, seats = 0, parcels = 0;
        for (int[] at : lawn) {
            int x = at[0], z = at[1];
            double rim = rim(x, z);
            boolean lamp = at[2] == 7;
            double apart = lamp ? 9 : 7;
            if (taken.stream().anyMatch(t -> Math.hypot(t[0] - x, t[1] - z) < apart)) continue;
            if (lamp && taken.size() % 2 == 0) {
                set(x, 1, z, "stone_brick_wall");
                fill(x, 2, z, x, 3, z, "spruce_fence");
                set(x, 4, z, "frostbound:star_lantern");
            } else if (at[2] >= 9 && rim < 0.88 && firs < 26) {
                firs++;
                int height = 7 + rng.nextInt(7);
                fir(x, z, height);
                if (height > 9) for (int d = 0; d < 4; d++) soft(x + DX[d] * 3, 1, z + DZ[d] * 3, "snow layers=" + (2 + rng.nextInt(3)));
            } else if (at[2] >= 8 && rim > 0.86 && rim < 0.9 && seats < 7) {
                // A bench at the edge that looks out over the sky.
                seats++;
                boolean across = Math.abs(x) * 0.9 > Math.abs(z - 4);
                String look = across ? x > 0 ? W : E : z > 4 ? N : S;
                for (int i = -1; i <= 1; i++) set(across ? x : x + i, 1, across ? z + i : z, "spruce_stairs facing=" + look);
                int ex = across ? x : x + 2, ez = across ? z + 2 : z;
                set(ex, 1, ez, "spruce_fence");
                set(ex, 2, ez, "frostbound:star_lantern");
            } else if (at[2] >= 8 && rim < 0.86 && parcels < 5) {
                parcels++;
                String[] wool = {"red_wool", "green_wool", "blue_wool", "white_wool"};
                int i = rng.nextInt(4);
                present(x, 1, z, 2 + rng.nextInt(2), wool[i], i == 3 ? "red_wool" : i == 1 ? "yellow_wool" : "white_wool");
            } else continue;
            taken.add(new int[]{x, z});
        }
    }

    /** A plain snowy fir. */
    private void fir(int cx, int cz, int height) {
        fill(cx, 1, cz, cx, 2, cz, "spruce_log axis=y");
        for (int y = 2; y <= height; y++) {
            double t = (y - 2) / (double) (height - 2), r = height * 0.3 * (1 - t) * ((height - y) % 2 == 0 ? 0.72 : 1) + 0.4;
            mass(Plan.ROUND, cx, cz, y, y, v -> r, (x, v, z) -> chance(0.04) ? FAIRY : "spruce_leaves persistent=true");
        }
    }

    // ---- walls ----

    private static final int[][] LINE = {{-56, 22}, {-58, -4}, {-49, -25}, {-31, -41}, {-10, -45}, {10, -45}, {31, -41}, {49, -25}, {58, -4}, {56, 22}};

    private static final int WALK = 15;                       // floor of the wall walk

    private void curtain() {
        for (int i = 0; i + 1 < LINE.length; i++) if (i != 4) wall(LINE[i][0], LINE[i][1], LINE[i + 1][0], LINE[i + 1][1], i == 0 || i == LINE.length - 2 ? 9 : WALK - 1);
        for (int s : new int[]{-1, 1}) {
            drum(s * 31, -41, 4.6, 21, true);
            drum(s * 58, -4, 4.2, 20, true);
            drum(s * 56, 22, 3.6, 12, false);
        }
    }

    /** A walkway on a thick wall: buttresses, a corbelled parapet, and a string of lights under it. */
    private void wall(int x1, int z1, int x2, int z2, int height) {
        double length = Math.hypot(x2 - x1, z2 - z1), ux = (x2 - x1) / length, uz = (z2 - z1) / length;
        double nx = uz, nz = -ux;                                   // outward, because the line runs clockwise from the south-west
        if (nx * (x1 + x2) + nz * (z1 + z2 - 8) < 0) { nx = -nx; nz = -nz; }
        for (int x = Math.min(x1, x2) - 5; x <= Math.max(x1, x2) + 5; x++) for (int z = Math.min(z1, z2) - 5; z <= Math.max(z1, z2) + 5; z++) {
            double along = (x - x1) * ux + (z - z1) * uz, out = (x - x1) * nx + (z - z1) * nz;
            if (along < 0 || along > length) continue;
            boolean butt = Math.floorMod((int) Math.round(along), 7) < 2, merlon = Math.floorMod((int) Math.round(along), 4) < 2;
            for (int y = -4; y <= height; y++) if (Math.abs(out) <= 1.6 || butt && out > 0 && out <= 3.4 - y / (double) height * 1.2) set(x, y, z, stone.at(x, y, z));
            if (out >= -1.6 && out <= 2.6) set(x, height + 1, z, stone.at(x, height, z));
            if (out > 1.7 && out <= 2.6) {
                set(x, height + 2, z, "stone_brick_wall");
                if (merlon) { set(x, height + 2, z, stone.at(x, 0, z)); set(x, height + 3, z, SNOW); }
                if (Math.floorMod((int) Math.round(along), 3) == 0) soft(x, height, z, LIGHT);
            }
        }
    }

    /** A round tower with a machicolated crown; some carry a chimney instead of a roof. */
    private void drum(int cx, int cz, double r, int height, boolean chimney) {
        mass(Plan.ROUND, cx, cz, -6, height, y -> r + Math.max(0, (2 - y) * 0.18), stone);
        mass(Plan.ROUND, cx, cz, height + 1, height + 2, y -> r + 1.2, stone);
        crenels(Plan.ROUND, cx, cz, r + 1.2, height + 3);
        for (int d = 0; d < 4; d++) window(cx + DX[d] * (int) Math.ceil(r), 7, cz + DZ[d] * (int) Math.ceil(r), d, 1, 3);
        if (chimney) stack(cx, cz, height + 2, height + 11, 1);
    }

    private void crenels(Plan plan, int cx, int cz, double r, int y) {
        var ring = ring(plan, cx, cz, r);
        for (int i = 0; i < ring.size(); i++) {
            int[] c = ring.get(i);
            set(c[0], y, c[1], i % 4 < 2 ? "stone_bricks" : "stone_brick_wall");
            if (i % 4 < 2) set(c[0], y + 1, c[1], SNOW);
        }
        for (int i = 0; i < ring.size(); i += 3) {
            int[] c = ring.get(i);
            int ox = c[0] + Integer.signum(c[0] - cx), oz = c[1] + Integer.signum(c[1] - cz);
            soft(ox, y - 1, oz, FAIRY);
        }
    }

    /** A lit window set into the face that looks towards {@code d}. half 0 is one block wide. */
    private void window(int x, int y, int z, int d, int half, int height) {
        int ax = Math.abs(DZ[d]), az = Math.abs(DX[d]);
        for (int w = -half - 1; w <= half + 1; w++) for (int h = -1; h <= height; h++) {
            int wx = x + ax * w, wz = z + az * w;
            boolean frame = Math.abs(w) > half || h < 0 || h == height || h == height - 1 && half > 0 && Math.abs(w) == half;
            // Find the surface: towers are round, so the wall may start a block or two further in.
            for (int in = 0; in < 4; in++) {
                int px = wx - DX[d] * in, pz = wz - DZ[d] * in;
                if (open(px, y + h, pz)) continue;
                if (frame) set(px, y + h, pz, h == height && w == 0 ? BRASS : "polished_andesite");
                else {
                    set(px, y + h, pz, PANE);
                    if (!open(px - DX[d], y + h, pz - DZ[d])) set(px - DX[d], y + h, pz - DZ[d], GLOW);
                }
                break;
            }
        }
        for (int w = -half; w <= half; w++) for (int out = 0; out < 3; out++) {
            int px = x + ax * w + DX[d] * out, pz = z + az * w + DZ[d] * out;
            if (open(px, y - 1, pz) && !open(px - DX[d], y - 1, pz - DZ[d])) { set(px, y - 1, pz, "stone_brick_slab type=top"); break; }
        }
    }

    // ---- roofs, chimneys, trim ----

    /** A brick chimney with a flared head and a fire inside, so it smokes. */
    private void stack(int cx, int cz, int y1, int y2, int half) {
        double r = half + 0.4;
        mass(Plan.SQUARE, cx, cz, y1, y2, y -> r, brick);
        for (int y = y1 + 5; y < y2 - 3; y += 7) mass(Plan.SQUARE, cx, cz, y, y, v -> r, (x, v, z) -> "stone_bricks");
        mass(Plan.SQUARE, cx, cz, y2 - 1, y2, y -> r + 1, (x, y, z) -> y == y2 ? "stone_bricks" : "polished_granite");
        mass(Plan.SQUARE, cx, cz, y2 + 1, y2 + 1, y -> r + (half > 0 ? 0 : 1), brick);
        for (int x = -half + 1; x < half || x == 0 && half <= 1; x++) for (int z = -half + 1; z < half || z == 0 && half <= 1; z++) {
            set(cx + x, y2 + 1, cz + z, AIR);
            set(cx + x, y2, cz + z, "campfire lit=true signal_fire=true");
        }
        // Lights wound round it like tinsel.
        int k = half + 1, y = y2 - 3;
        for (int i = 0; y > Math.max(y1 + 3, y2 - 30); i++) {
            int d = i / (2 * half + 1) & 3, w = i % (2 * half + 1) - half;
            soft(cx + DX[d] * k - DZ[d] * w, y, cz + DZ[d] * k + DX[d] * w, GARLAND + SIDES[d]);
            if (i % 3 == 2) y--;
        }
    }

    /**
     * A gabled roof over a rectangle. The ridge runs along z, or along x when {@code cross} is set.
     * {@code pitch} is the rise per block; the gable ends are filled with the given wall.
     */
    private void gable(int cx, int cz, int half, int length, int eaves, double pitch, boolean cross, Brush skin, Brush infill, boolean lights) {
        int thick = (int) Math.ceil(pitch) + 1;
        for (int a = -half - 1; a <= half + 1; a++) {
            int top = eaves + (int) Math.round((half + 1 - Math.abs(a)) * pitch);
            for (int b = -length - 1; b <= length + 1; b++) {
                int x = cx + (cross ? b : a), z = cz + (cross ? a : b);
                boolean edge = Math.abs(b) > length;
                for (int y = top; y > top - thick; y--) {
                    String tile = edge ? (cross ? "dark_oak_log axis=z" : "dark_oak_log axis=x") : skin.at(x, y, z);
                    set(x, y, z, y < top && tile.equals(SNOW) ? "deepslate_tiles" : tile);      // no snow on the inside
                }
                if (Math.abs(b) == length) for (int y = eaves; y <= top - thick; y++) if (Math.abs(a) <= half) set(x, y, z, infill.at(x, y, z));
                if (edge && lights && Math.floorMod(a, 2) == 0) soft(x + (cross ? Integer.signum(b) : 0), top, z + (cross ? 0 : Integer.signum(b)), FAIRY);
                if (a == 0) set(x, top + 1, z, edge ? BRASS : "deepslate_tile_wall");
            }
        }
    }

    /** Hollow walls with stone feet, timber posts and beams. Leaves the inside as air. */
    private void walls(int cx, int cz, int hx, int hz, int y1, int y2, Brush upper) {
        for (int x = -hx; x <= hx; x++) for (int z = -hz; z <= hz; z++) for (int y = y1; y <= y2; y++) {
            boolean ex = Math.abs(x) == hx, ez = Math.abs(z) == hz;
            if (!ex && !ez) { set(cx + x, y, cz + z, y <= 0 ? "spruce_planks" : AIR); continue; }
            boolean post = ex && ez || Math.floorMod(ex ? z : x, 6) == 0 && y > 4;
            set(cx + x, y, cz + z, y <= 4 ? stone.at(x, y, z) : post ? POST : y == y2 || Math.floorMod(y, 8) == 5 ? "spruce_log axis=" + (ex ? "z" : "x") : upper.at(x, y, z));
        }
    }

    /** A needle roof with a brass ball, on a corbelled eave. */
    private void needle(Plan plan, double cx, double cz, double r, int y, int height, Brush skin) {
        mass(plan, cx, cz, y, y, v -> r + 0.6, (x, v, z) -> "dark_oak_planks");
        spire(plan, cx, cz, r + 1, y + 1, height, 1.25, skin);
        int x = (int) Math.round(cx), z = (int) Math.round(cz);
        set(x, y + height + 2, z, BRASS);
        set(x, y + height + 3, z, "lightning_rod facing=up");
        var ring = ring(plan, x, z, r + 1.6);
        for (int i = 0; i < ring.size(); i += 2) soft(ring.get(i)[0], y, ring.get(i)[1], FAIRY);
    }

    private void turret(double cx, double cz, double r, int y1, int y2, int roof, Brush wall, Brush skin) {
        mass(Plan.OCTAGON, cx, cz, y1, y2, y -> r, wall);
        for (int y = y1 + 1; y <= y2; y += 9) mass(Plan.OCTAGON, cx, cz, y, y, v -> r + 0.5, (x, v, z) -> "stone_bricks");
        for (int y = y1 + 4; y + 4 < y2; y += 9) for (int d = 0; d < 4; d++)
            window((int) Math.round(cx) + DX[d] * (int) Math.ceil(r), y, (int) Math.round(cz) + DZ[d] * (int) Math.ceil(r), d, 0, 4);
        needle(Plan.OCTAGON, cx, cz, r, y2 + 1, roof, skin);
    }

    // ---- the great hall ----

    /** Astra's interior, laid over the shell. Cells the file leaves out keep what the castle put there. */
    private void hall() {
        try (var in = new BufferedReader(new InputStreamReader(SantaCitadel.class.getResourceAsStream("/data/frostbound/citadel/hall.txt"), StandardCharsets.UTF_8))) {
            String[] size = in.readLine().split(" ");
            int w = Integer.parseInt(size[0]), d = Integer.parseInt(size[2]), x0 = Integer.parseInt(size[3]), y0 = Integer.parseInt(size[4]), z0 = Integer.parseInt(size[5]);
            String[] blocks = new String[Integer.parseInt(in.readLine())];
            for (int i = 0; i < blocks.length; i++) {
                blocks[i] = in.readLine();
                if (blocks[i].endsWith("_gift_block")) blocks[i] += " filled=false";
            }
            for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) {
                int y = y0;
                for (String run : in.readLine().split(" ")) {
                    int star = run.indexOf('*'), n = Integer.parseInt(run.substring(0, star)), id = Integer.parseInt(run.substring(star + 1));
                    if (id >= 0) for (int i = 0; i < n; i++) set(x0 + x, y + i, z0 + z, blocks[id]);
                    y += n;
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static final int[] POSTS = {2, 12, 22, 32};
    private static final int LOFT = 6;                          // floor of the galleries along both sides of the hall

    /**
     * Makes a home of the hall. The middle stays clear for the battle, from wall to wall at the arches and ten blocks to either side of the carpet elsewhere.
     * Low beams and warm lanterns hang where the bare height was; under and on the galleries people cook, read, wrap gifts and sleep.
     */
    private void furnish() {
        warmLamps();
        beams();
        for (int s : new int[]{-1, 1}) loft(s);
        for (int s : new int[]{-1, 1}) {
            for (int x = 17; x <= 22; x++) for (int z = 2; z <= 10; z++) for (int y = 1; y <= 5; y++) if (z > 2 || x < 23) set(s * x, y, z, AIR);
            for (int y = 1; y <= 5; y++) set(s * 17, y, 2, POST);
        }
        for (int x = 18; x <= 22; x++) for (int z = 22; z <= 32; z++) for (int y = 1; y <= 5; y++) set(-x, y, z, AIR);
        hearth(-1, 7);
        study(1);
        kitchen(-1);
        wrapping(1);
        nooks();
        feast(-12, 23, 32);
        railway(13, 27);
        for (int s : new int[]{-1, 1}) {
            tree(s * 13, -1, 7);
            tree(s * 13, 13, 7);
            for (int x = 9; x <= 13; x++) for (int z = 37; z <= 42; z++) for (int y = 1; y <= 4; y++) set(s * x, y, z, AIR);
            tree(s * 13, 44, 12);
            heap(s * 13, 1, 39, 2.6, 2);
            heap(s * 16, 1, 41, 1.8, 2);
        }
    }

    /** The old chandeliers over the galleries burn gold now, not blue. */
    private void warmLamps() {
        for (int s : new int[]{-1, 1}) for (int x = 16; x <= 22; x++) for (int y = 12; y <= 17; y++) for (int z = -6; z <= 49; z++) {
            String was = get(s * x, y, z);
            String now = was.equals("frostbound:ice_solstice_crystal_block") || was.equals("frostbound:cryo_glowstone") ? "frostbound:gold_solstice_crystal_block"
                    : was.equals("iron_block") ? BRASS : was.startsWith("frostbound:ice_lantern") ? was.replace("ice_lantern", "star_lantern") : null;
            if (now != null) set(s * x, y, z, now);
        }
    }

    /** Tie beams across the nave at every truss, garlanded, with a wagon wheel of lanterns on either side of the carpet. */
    private void beams() {
        for (int z : POSTS) {
            for (int x = -21; x <= 21; x++) {
                if (!open(x, 18, z)) continue;
                set(x, 18, z, "dark_oak_log axis=x");
                soft(x, 19, z, "spruce_planks");
                for (int d : new int[]{-1, 1}) soft(x, 18, z + d, GARLAND + (d < 0 ? N : S));
            }
            for (int s : new int[]{-1, 1}) {
                for (int i = 0; i < 4; i++) soft(s * (19 - i), 14 + i, z, "dark_oak_stairs half=top facing=" + (s < 0 ? W : E));
                wheel(s * 9, 12, z);
                soft(s * 9, 18, z - 1, "dark_oak_log axis=z");
                soft(s * 9, 18, z + 1, "dark_oak_log axis=z");
            }
            for (int x : new int[]{-3, 3}) soft(x, 17, z, LIGHT);
        }
        for (int s : new int[]{-1, 1}) for (int z = POSTS[0]; z <= POSTS[3]; z++) if (open(s * 9, 18, z)) {
            set(s * 9, 18, z, "dark_oak_log axis=z");
            soft(s * 9, 17, z, STRINGS);
        }
    }

    /** Four spokes with a lantern under the end of each. */
    private void wheel(int cx, int y, int cz) {
        fill(cx, y + 1, cz, cx, 17, cz, "iron_chain axis=y");
        set(cx, y, cz, "stripped_dark_oak_log axis=y");
        for (int d = 0; d < 4; d++) {
            for (int i = 1; i <= 2; i++) set(cx + DX[d] * i, y, cz + DZ[d] * i, "dark_oak_fence");
            set(cx + DX[d] * 2, y - 1, cz + DZ[d] * 2, LIGHT);
            set(cx + DX[d] * 2, y + 1, cz + DZ[d] * 2, "candle candles=1 lit=true");
        }
        set(cx, y - 1, cz, LIGHT);
    }

    /** The gallery: posts and braces under it, a rail with lamps and a garland along it, and a place to sit or browse in every bay. */
    private void loft(int s) {
        String in = s < 0 ? E : W, out = s < 0 ? W : E;
        for (int z : POSTS) {
            for (int y = 1; y < LOFT; y++) set(s * 17, y, z, POST);
            for (int d : new int[]{-1, 1}) soft(s * 17, LOFT - 1, z + d, "spruce_stairs half=top facing=" + (d < 0 ? S : N));
            soft(s * 16, LOFT - 1, z, "spruce_stairs half=top facing=" + out);
        }
        for (int z = -1; z <= 37; z++) {
            if (open(s * 17, LOFT, z)) continue;
            soft(s * 16, LOFT, z, GARLAND + in);
            boolean gap = z == 9 || z == 10 || z == 27 || z == 28;
            if (gap) continue;
            boolean post = Math.floorMod(z, 5) == 2;
            soft(s * 17, LOFT + 1, z, post ? POST : "spruce_fence");
            if (post && get(s * 17, LOFT + 1, z).equals(POST)) soft(s * 17, LOFT + 2, z, "frostbound:star_lantern hanging=false");
        }
        for (int i = 0; i < POSTS.length; i++) {
            int z = POSTS[i];
            // Shelves on both sides of every truss, where no window is.
            for (int d : new int[]{-2, -1, 1, 2}) if (open(s * 24, LOFT + 1, z + d) && !open(s * 24, LOFT, z + d))
                for (int y = 1; y <= (Math.abs(d) == 1 ? 4 : 2); y++) soft(s * 24, LOFT + y, z + d, chance(0.75) ? "bookshelf" : "chiseled_bookshelf facing=" + in);
            soft(s * 24, LOFT + 3, z - 2, "candle candles=3 lit=true");
            soft(s * 24, LOFT + 3, z + 2, i % 2 == 0 ? "frostbound:reindeer_plushie facing=" + in : "frostbound:snowman_plushie facing=" + in);
            if (z == 32) continue;
            int mid = z + 5;
            switch (Math.floorMod(i + (s < 0 ? 0 : 1), 3)) {
                case 0 -> {                 // a window seat with something to read
                    for (int k = -1; k <= 1; k++) soft(s * 24, LOFT + 1, mid + k, "spruce_stairs facing=" + out);
                    soft(s * 24, LOFT + 1, mid - 2, "barrel facing=up");
                    soft(s * 24, LOFT + 2, mid - 2, "candle candles=2 lit=true");
                    for (int x = 20; x <= 22; x++) for (int k = -1; k <= 1; k++) soft(s * x, LOFT + 1, mid + k, (k == 0 ? "white" : "red") + "_carpet");
                }
                case 1 -> {                 // where the elves sleep
                    for (int k : new int[]{-2, 0, 2}) {
                        soft(s * 24, LOFT + 1, mid + k, (k == 0 ? "green" : "red") + "_bed part=head facing=" + out);
                        soft(s * 23, LOFT + 1, mid + k, (k == 0 ? "green" : "red") + "_bed part=foot facing=" + out);
                    }
                    soft(s * 24, LOFT + 1, mid - 1, "barrel facing=up");
                    soft(s * 24, LOFT + 2, mid - 1, "candle candles=1 lit=true");
                    soft(s * 24, LOFT + 1, mid + 1, gift());
                }
                default -> {
                    heap(s * 23, LOFT + 1, mid, 2.2, 2);
                    soft(s * 21, LOFT + 1, mid + 2, "frostbound:festive_snowman facing=" + in);
                }
            }
        }
    }

    /** A wide fireplace with a mantel full of small things, and two chairs drawn up to it. */
    private void hearth(int s, int cz) {
        String in = s < 0 ? E : W, out = s < 0 ? W : E;
        for (int z = -3; z <= 3; z++) for (int x = 22; x <= 24; x++) for (int y = 1; y <= 5; y++) {
            boolean mouth = Math.abs(z) <= 1 && x < 24 && y <= 2;
            if (mouth) set(s * x, y, cz + z, y == 1 && x == 23 ? "campfire lit=true signal_fire=false facing=" + in : AIR);
            else if (y > 3 && (x == 22 || Math.abs(z) == 3)) set(s * x, y, cz + z, AIR);
            else set(s * x, y, cz + z, Math.abs(z) <= 1 && x == 24 ? "bricks" : y > 3 ? "bricks" : stone.at(x, y, z));
        }
        for (int z = -1; z <= 1; z++) set(s * 22, 3, cz + z, z == 0 ? "chiseled_stone_bricks" : "stone_bricks");
        for (int z = -4; z <= 4; z++) set(s * 22, 4, cz + z, "dark_oak_slab type=bottom");
        for (int z = -4; z <= 4; z++) if (Math.abs(z) > 2) set(s * 23, 4, cz + z, "dark_oak_slab type=bottom");
        for (int z : new int[]{-3, -2, 2, 3}) set(s * 21, 3, cz + z, (Math.abs(z) == 3 ? "red" : "green") + "_wall_banner facing=" + in);
        for (int x = 20; x <= 21; x++) for (int z = -2; z <= 2; z++) set(s * x, 0, cz + z, "polished_andesite");
        for (int x = 17; x <= 20; x++) for (int z = -3; z <= 3; z++) soft(s * x, 1, cz + z, (x == 17 || x == 20 || Math.abs(z) == 3 ? "red" : "white") + "_carpet");
        for (int z : new int[]{-2, 2}) {
            set(s * 18, 1, cz + z, "dark_oak_stairs facing=" + in);
            set(s * 18, 1, cz + z + Integer.signum(z), "barrel facing=up");
            set(s * 18, 2, cz + z + Integer.signum(z), z < 0 ? "frostbound:reindeer_plushie facing=" + out : "candle candles=3 lit=true");
        }
        set(s * 21, 1, cz + 3, "frostbound:cocoa_cauldron");
        set(s * 21, 1, cz - 3, "stripped_spruce_log axis=z");
        set(s * 21, 2, cz - 3, "stripped_spruce_log axis=z");
        set(s * 20, 5, cz, LIGHT);
    }

    /** Santa's own corner: a desk with the long list on it, a chart of the night's route, and more books than he has read. */
    private void study(int s) {
        String in = s < 0 ? E : W, out = s < 0 ? W : E;
        for (int z = 3; z <= 11; z++) for (int y = 1; y <= 4; y++) soft(s * 24, y, z, y == 4 ? "dark_oak_slab type=top" : z == 7 && y > 1 ? AIR : chance(0.8) ? "bookshelf" : "chiseled_bookshelf facing=" + in);
        set(s * 24, 2, 7, "frostbound:countdown_clock facing=" + in);
        for (int x = 18; x <= 23; x++) for (int z = 4; z <= 10; z++) soft(s * x, 1, z, (x == 18 || x == 23 || z == 4 || z == 10 ? "green" : "red") + "_carpet");
        for (int z = 6; z <= 8; z++) set(s * 20, 1, z, z == 7 ? "dark_oak_slab type=top" : "barrel facing=" + in);
        set(s * 20, 2, 6, "candle candles=4 lit=true");
        set(s * 20, 2, 8, "frostbound:toy_block_a");
        set(s * 22, 1, 7, "dark_oak_stairs facing=" + out);
        set(s * 19, 1, 10, "lectern facing=" + in);
        set(s * 21, 1, 10, "cartography_table");
        set(s * 22, 1, 4, "dark_oak_stairs facing=" + N);
        set(s * 21, 1, 4, "barrel facing=up");
        set(s * 21, 2, 4, "lantern hanging=false");
        set(s * 20, 5, 7, LIGHT);
    }

    /** Stoves, a counter and stools for whoever comes in from the cold. */
    private void kitchen(int s) {
        String in = s < 0 ? E : W, out = s < 0 ? W : E;
        String[] stove = {"barrel facing=up", "smoker lit=true facing=" + in, "frostbound:cocoa_cauldron", "furnace lit=true facing=" + in, "barrel facing=" + in, "frostbound:cocoa_cauldron", "smoker lit=true facing=" + in, "barrel facing=up"};
        for (int i = 0; i < stove.length; i++) {
            int z = 24 + i;
            set(s * 24, 1, z, stove[i]);
            set(s * 24, 3, z, "spruce_slab type=top");
            soft(s * 24, 4, z, pick("decorated_pot facing=" + in, "candle candles=2 lit=true", "decorated_pot facing=" + in, gift(), "frostbound:snowman_plushie facing=" + in));
            if (stove[i].startsWith("barrel")) set(s * 24, 2, z, i == 0 ? "cake" : "candle candles=3 lit=true");
        }
        for (int z = 24; z <= 30; z++) {
            boolean end = z == 24 || z == 30;
            set(s * 21, 1, z, end ? "stripped_spruce_log axis=y" : "spruce_planks");
            set(s * 21, 2, z, "dark_oak_slab type=bottom");
            if (z % 2 == 1) set(s * 19, 1, z, "spruce_stairs facing=" + in);
        }
        set(s * 21, 2, 26, "cake");
        set(s * 21, 2, 28, "dark_oak_planks");
        set(s * 21, 3, 28, "candle candles=4 lit=true");
        set(s * 20, 5, 25, LIGHT);
        set(s * 20, 5, 29, LIGHT);
    }

    /** Where the last gifts are wrapped: a belt that brings the toys, a bench with paper and ribbon, and heaps of what is done. */
    private void wrapping(int s) {
        String in = s < 0 ? E : W;
        belt(s * 19, 1, 25, 2, 7);
        for (int z = 26; z <= 29; z++) {
            set(s * 24, 1, z, z % 2 == 0 ? "loom facing=" + in : "crafting_table");
            set(s * 24, 2, z, pick("red_wool", "frostbound:toy_block_c", "green_wool", "frostbound:reindeer_plushie facing=" + in));
            set(s * 24, 4, z, z % 2 == 0 ? "red_wool" : "yellow_wool");
        }
        set(s * 22, 1, 27, "spruce_stairs facing=" + in);
        set(s * 22, 1, 29, "spruce_stairs facing=" + in);
        heap(s * 21, 1, 35, 2.4, 3);
        set(s * 21, 5, 27, LIGHT);
    }

    /** What is left of the bays: a wall of gifts, a chair by itself, a snowman who got in. */
    private void nooks() {
        for (int s : new int[]{-1, 1}) {
            String in = s < 0 ? E : W;
            for (int z = 34; z <= 36; z++) soft(s * 24, 1, z, z == 35 ? "dark_oak_stairs facing=" + (s < 0 ? W : E) : "barrel facing=up");
            soft(s * 24, 2, 34, "candle candles=3 lit=true");
            soft(s * 24, 2, 36, "frostbound:snowman_plushie facing=" + in);
            soft(s * 20, 5, 35, LIGHT);
            soft(s * 20, 5, 13, LIGHT);
            soft(s * 22, 1, 0, "frostbound:festive_snowman facing=" + in);
            heap(s * 23, 1, 14, 1.4, 2);
        }
    }

    /** A long table laid for the feast that never came. Benches on both sides, a runner down the middle. */
    private void feast(int cx, int z1, int z2) {
        for (int z = z1; z <= z2; z++) {
            boolean leg = z == z1 || z == z2 || z == (z1 + z2) / 2;
            for (int x = cx - 1; x <= cx; x++) set(x, 1, z, leg ? "spruce_planks" : "spruce_slab type=top");
            set(cx - 3, 1, z, "spruce_stairs facing=" + W);
            if (z % 5 != 0) set(cx + 1, 1, z, "spruce_stairs facing=" + E);
            for (int x = cx - 1; x <= cx; x++) set(x, 2, z, pick("red_carpet", "red_carpet", "white_carpet", "candle candles=2 lit=true", "cake", "frostbound:frost_poinsettia", "red_carpet", "green_carpet"));
        }
    }

    /** A toy railway on a table: a round of track, a hill with a fir on it, and a village of gingerbread. */
    private void railway(int cx, int cz) {
        for (int x = -2; x <= 2; x++) for (int z = -4; z <= 4; z++) {
            boolean ew = Math.abs(x) == 2, ns = Math.abs(z) == 4;
            set(cx + x, 1, cz + z, ew || ns ? "spruce_planks" : SNOW);
            if (!ew && !ns) continue;
            String shape = ew && ns ? (z < 0 ? "south_" : "north_") + (x < 0 ? "east" : "west") : ew ? "north_south" : "east_west";
            set(cx + x, 2, cz + z, "rail shape=" + shape);
        }
        set(cx, 2, cz, SNOW);
        set(cx, 3, cz, "spruce_log axis=y");
        for (int d = 0; d < 4; d++) set(cx + DX[d], 3, cz + DZ[d], FAIRY);
        set(cx, 4, cz, FAIRY);
        set(cx, 5, cz, "frostbound:gold_solstice_crystal_block");
        for (int z : new int[]{-2, 2}) {
            set(cx, 2, cz + z, "frostbound:gingerbread_bricks");
            set(cx, 3, cz + z, "frostbound:white_icing_block");
        }
        set(cx - 1, 2, cz - 3, "frostbound:snowman_plushie facing=" + W);
        set(cx + 1, 2, cz + 3, "frostbound:toy_block_b");
        set(cx - 1, 2, cz + 1, "lantern hanging=false");
        set(cx + 1, 2, cz - 1, "lantern hanging=false");
    }

    /** Unseen lights over the floor and between the beams: enough to see the king by, less than when the hall is free. */
    private void gloom() {
        for (int[] spot : unseenLights()) if (open(spot[0], spot[1], spot[2])) set(spot[0], spot[1], spot[2], "light level=12");
    }

    /** They stand close, because light that has five blocks to go in every direction arrives as a glimmer. */
    public static int[][] unseenLights() {
        var spots = new java.util.ArrayList<int[]>();
        for (int x = -20; x <= 20; x += 5) for (int y = 4; y <= 18; y += 7) for (int z = -5; z <= 45; z += 5) spots.add(new int[]{x, y, z});
        return spots.toArray(int[][]::new);
    }

    /** The inside of the gate: a singers' gallery with a pipe organ, and a round window into the clock room. */
    private void gateWall() {
        // Dressed stone round the arch.
        for (int x = -8; x <= 8; x++) for (int y = 1; y <= 15; y++) {
            if (open(x, y, -10)) continue;
            int near = 9;
            for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) if (y + b > 0 && open(x + a, y + b, -10)) near = Math.min(near, Math.abs(a) + Math.abs(b));
            if (near <= 2) set(x, y, -10, near == 2 ? "polished_andesite" : "stone_bricks");
            if (near == 1) set(x, y, -9, x == 0 ? BRASS : "stone_bricks");
        }
        for (int s : new int[]{-1, 1}) {
            // Piers carry the corners, with a stone bench in the niche between them.
            for (int x = 11; x <= 21; x++) for (int y = 1; y <= 6; y++) if (x <= 13 || x >= 19) fill(s * x, y, -9, s * x, y, -8, stone.at(x, y, -8));
            for (int x = 14; x <= 18; x++) { set(s * x, 1, -9, "stone_brick_slab type=double"); set(s * x, 1, -8, "stone_brick_slab type=top"); }
            set(s * 14, 2, -9, "candle candles=3 lit=true"); set(s * 18, 2, -9, "candle candles=4 lit=true"); set(s * 16, 6, -9, LIGHT);
            for (int x : new int[]{11, 21}) { fill(s * x, 7, -8, s * x, 25, -8, DARK); set(s * x, 12, -6, "dark_oak_stairs half=top facing=north"); set(s * x, 12, -7, "dark_oak_planks"); set(s * x, 11, -7, "dark_oak_stairs half=top facing=north"); }
            fill(s * 12, 23, -8, s * 20, 23, -8, "dark_oak_log axis=x");
            // A window wrapped like a parcel, as along the sides of the hall.
            for (int x = 13; x <= 19; x++) for (int y = 15; y <= 22; y++) {
                boolean frame = x == 13 || x == 19 || y == 15 || y == 22;
                set(s * x, y, -8, frame ? "polished_andesite" : x == 16 || y == 19 ? "frostbound:gold_veined_ice" : s < 0 ? "frostbound:red_ornament_glass" : "frostbound:green_ornament_glass");
                if (!frame) set(s * x, y, -9, (x + y) % 2 == 0 ? GLOW : "bricks");
            }
            // The gallery, and the ladder up to it.
            fill(s * 11, 13, -7, s * 21, 13, -5, "spruce_planks");
            fill(s * 12, 1, -7, s * 12, 13, -7, "ladder facing=south");
        }
        fill(-10, 13, -9, 10, 13, -5, "spruce_planks");
        for (int x = -21; x <= 21; x++) {
            set(x, 13, -4, "dark_oak_slab type=top");
            soft(x, 14, -5, Math.floorMod(x, 5) == 0 ? "dark_oak_log axis=y" : "dark_oak_fence");
            if (Math.floorMod(x, 10) == 5) soft(x, 15, -5, "candle candles=2 lit=true");
            soft(x, 12 - (int) Math.round(1.8 * Math.sin(Math.PI * Math.floorMod(x + 21, 7) / 7.0)), -5, FAIRY);
        }
        // The organ: pipes that rise away from the middle, so the round window stands in the dip.
        for (int x = -9; x <= 9; x++) {
            int a = Math.abs(x), top = 19 + (int) Math.round(a * a * 0.11);
            fill(x, 14, -9, x, 16, -9, "dark_oak_planks");
            fill(x, 17, -10, x, top + 2, -10, "dark_oak_planks");
            if (a % 2 == 1) { set(x, 17, -9, "dark_oak_slab type=bottom"); set(x, top + 2, -9, "dark_oak_slab type=bottom"); continue; }
            set(x, 17, -9, "polished_blackstone");
            fill(x, 18, -9, x, top, -9, BRASS);
        }
        for (int s : new int[]{-1, 1}) {
            fill(s * 10, 14, -9, s * 10, 29, -9, DARK);
            set(s * 10, 30, -9, BRASS);
            set(s * 3, 14, -8, "spruce_planks");
            set(s * 3, 15, -8, "candle candles=4 lit=true");
        }
        for (int x = -2; x <= 2; x++) set(x, 14, -8, "note_block note=" + (10 + x * 2));
        set(0, 14, -7, "spruce_stairs facing=south half=bottom");
        // Through the round window the wheels of the clock can be seen.
        for (int x = -6; x <= 6; x++) for (int y = -6; y <= 6; y++) {
            double r = Math.hypot(x, y);
            if (r > 5.5) continue;
            boolean bar = x == 0 || y == 0 || Math.abs(r - 2.2) < 0.45;
            for (int z = -13; z <= -10; z++) set(x, 30 + y, z, r > 4.4 ? z == -13 ? AIR : z == -10 ? BRASS : "stone_bricks" : z == -11 ? bar ? BRASS : PANE : AIR);
        }
    }

    private static final int BAY = 10, FIRST = -3;            // Astra's windows: one every ten blocks

    private void shell() {
        for (int s : new int[]{-1, 1}) for (int z = -13; z <= 54; z++) {
            int in = Math.floorMod(z - FIRST + BAY / 2, BAY) - BAY / 2;
            boolean pane = Math.abs(in) <= 2 && z > -8 && z < 52, butt = Math.abs(in) == 5 || in == 4;
            for (int y = -3; y <= 25; y++) for (int a = 26; a <= (butt ? 31 - y / 9 : 28); a++) {
                if (pane && y >= 9 && y <= 17 - Math.abs(in) / 2) { set(s * a, y, z, AIR); continue; }
                set(s * a, y, z, y <= 5 || butt || y == 19 || y == 8 && Math.abs(in) <= 3 ? stone.at(a, y, z) : y == 25 ? "polished_andesite" : brick.at(a, y, z));
            }
            if (butt && in != 4) { set(s * 30, 24, z, "stone_brick_wall"); set(s * 29, 24, z, SNOW); }
        }
        // Side arches of the hall, open to the wings.
        for (int s : new int[]{-1, 1}) for (int x = 26; x <= 31; x++) for (int z = 15; z <= 22; z++) for (int y = 0; y <= 7; y++)
            set(s * x, y, z, y == 0 ? "spruce_planks" : z == 15 || z == 22 || y == 7 || y == 6 && (z == 16 || z == 21) ? "stone_bricks" : AIR);
        for (int x = -28; x <= 28; x++) for (int y = -3; y <= 25; y++) for (int z : new int[]{-12, -11, 53, 54}) set(x, y, z, y < 6 ? stone.at(x, y, z) : brick.at(x, y, z));
        gable(0, 21, 28, 34, 25, 0.93, false, roof, brick, true);
        for (int z = 2; z <= 42; z += 10) for (int s : new int[]{-1, 1}) dormer(s * 22, 32, z, s);
        // Boiler flues, no two alike.
        int[][] flues = {{-33, 21, 47, 1}, {-33, 34, 58, 2}, {33, 30, 52, 1}, {33, 42, 61, 2}, {-33, 46, 44, 1}};
        for (int[] f : flues) stack(f[0], f[1], -2, f[2], f[3]);
        // A bell turret half way down the ridge.
        turret(0, 32, 3.4, 48, 58, 15, (x, y, z) -> chance(0.8) ? "bricks" : "polished_granite", green);
    }

    /** A little gabled window standing on a roof slope that falls towards {@code side}. */
    private void dormer(int x, int y, int z, int side) {
        for (int a = -2; a <= 2; a++) for (int out = -5; out <= 3; out++) {
            int top = y + 6 - Math.abs(a);
            for (int h = y - 3; h <= top; h++) set(x + side * out, h, z + a, h == top ? roof.at(x + out, h, z + a) : Math.abs(a) == 2 || out == 3 ? "spruce_planks" : AIR);
            set(x + side * out, top + 1, z + a, SNOW);
        }
        for (int a = -1; a <= 1; a++) for (int h = y; h <= y + 3 - Math.abs(a); h++) { set(x + side * 3, h, z + a, PANE); set(x + side * 2, h, z + a, GLOW); }
        soft(x + side * 4, y + 5, z, FAIRY);
    }

    // ---- the clock front ----

    private static final int CLOCK = 25;                      // floor of the clock room, the belfry gallery and the sky bridges

    private void facade() {
        int front = -24;
        // The porch block carries the clock; a deep arch leads through it into the hall.
        for (int x = -14; x <= 14; x++) for (int z = front; z <= -11; z++) for (int y = -3; y <= 40; y++) {
            boolean quoin = Math.abs(x) >= 13 && Math.floorMod(y, 4) < 2;
            set(x, y, z, y < 7 || quoin || y == 20 || y == 40 ? stone.at(x, y, z) : brick.at(x, y, z));
        }
        arch(0, 5, 11, front - 1, -7);
        gable(0, (front - 11) / 2, 14, (-11 - front) / 2 + 1, 41, 1.45, false, roof, brick, true);
        for (int s : new int[]{-1, 1}) {
            turret(s * 16, front, 3.6, -3, 46, 20, stone, green);
            window(s * 9, 9, front, 0, 1, 7);
            // Steps down the front, like a guildhall.
            for (int i = 0; i < 5; i++) for (int x = 18; x <= 27; x++) for (int z = front + 6 + i; z <= -11; z++)
                for (int y = i == 0 ? -3 : 25 + i * 3 - 3; y <= 25 + i * 3; y++) if (x <= 28 - i * 2) set(s * x, y, z, y < 7 ? stone.at(x, y, z) : brick.at(x, y, z));
            window(s * 22, 8, front + 6, 0, 1, 8);
            window(s * 22, 20, front + 6, 0, 1, 4);
            gear(s * 24, 47, -14, 10, "z");
            gear(s * 34, 38, -15, 6, "z");
        }
        clock(0, 31, front - 1, 7.4);
        fill(-12, CLOCK, front + 2, 12, CLOCK, -13, "spruce_planks");
        fill(-12, CLOCK + 1, front + 2, 12, 38, -13, AIR);
        for (int x : new int[]{-12, -6, 6, 12}) { fill(x, CLOCK + 1, -13, x, 38, -13, DARK); fill(x, 38, front + 2, x, 38, -13, "dark_oak_log axis=z"); }
        gear(-5, 31, -18, 5, "z");
        gear(4, 34, -17, 4, "z");
        gear(5, 27, -16, 3, "z");
        fill(-12, 38, -15, 12, 38, -15, "dark_oak_log axis=x");
        for (int x : new int[]{-9, 0, 9}) set(x, 37, -15, LIGHT);
        for (int x : new int[]{-9, 0, 9}) { fill(x, 32, -20, x, 38, -20, "iron_chain axis=y"); set(x, 31, -20, "frostbound:solstice_chandelier"); }
        // The clockmaker's bench under the works.
        for (int x : new int[]{-3, -2, 2, 3}) set(x, CLOCK + 1, -14, "barrel facing=up");
        set(-4, CLOCK + 1, -14, "crafting_table"); set(4, CLOCK + 1, -14, "smithing_table");
        set(-3, CLOCK + 2, -14, "candle candles=3 lit=true"); set(3, CLOCK + 2, -14, "candle candles=2 lit=true"); set(-2, CLOCK + 2, -14, "frostbound:reindeer_plushie facing=north");
        chest(-11, CLOCK + 1, -14, "citadel_supplies", N);
        fill(-13, 41, front + 1, 13, 41, -11, "spruce_planks");
        for (int x : new int[]{-5, 0, 5}) window(x, 45, front, 0, x == 0 ? 1 : 0, x == 0 ? 8 : 5);
        // A wreath over the arch.
        for (int x = -4; x <= 4; x++) for (int y = -4; y <= 4; y++) {
            double r = Math.hypot(x, y);
            if (r <= 4.3 && r >= 2.2) set(x, 17 + y, front - 1, Math.floorMod(x * 3 + y * 5, 7) == 0 ? "red_wool" : FAIRY);
        }
    }

    /** A passage from north to south with a pointed vault, lined in stone. */
    private void arch(int cx, int half, int height, int z1, int z2) {
        for (int z = z1; z <= z2; z++) for (int x = -half - 1; x <= half + 1; x++) for (int y = 0; y <= height + half; y++) {
            int crown = height - (int) Math.round(Math.pow(Math.abs(x) / (double) half, 2) * half * 0.9);
            if (Math.abs(x) <= half && y <= crown) set(cx + x, y, z, y == 0 ? "polished_andesite" : AIR);
            else if (y <= crown + 1 || Math.abs(x) > half && y <= height - half + 2) set(cx + x, y, z, "stone_bricks");
        }
    }

    /** Five to midnight, for ever. */
    private void clock(int cx, int cy, int z, double r) {
        double[][] hands = {{-2.5, r - 3.4}, {-30, r - 1.4}};
        for (int x = (int) -r - 2; x <= r + 2; x++) for (int y = (int) -r - 2; y <= r + 2; y++) {
            double d = Math.hypot(x, y);
            if (d > r + 1.4) continue;
            String s = d > r ? BRASS : "smooth_quartz";
            if (d <= r && d > r - 1.6 && Math.floorMod(Math.round(Math.toDegrees(Math.atan2(x, y))) + 7, 30) < 14 && (x == 0 || y == 0 || d > r - 1)) s = "black_concrete";
            for (double[] h : hands) {
                double a = Math.toRadians(h[0]), along = x * Math.sin(a) + y * Math.cos(a), off = Math.abs(x * Math.cos(a) - y * Math.sin(a));
                if (along >= -1 && along <= h[1] && off < 0.6) s = "black_concrete";
            }
            if (x == 0 && y == 0) s = BRASS;
            set(cx + x, cy + y, z, s);
            set(cx + x, cy + y, z + 1, d > r ? BRASS : "ochre_froglight axis=y");
        }
    }

    /** Clockwork is a block entity in the game; the preview shows it as a plain wheel. */
    private void gear(int cx, int cy, int cz, int r, String axis) {
        if (!drawn) { set(cx, cy, cz, "frostbound:clockwork_gear axis=" + axis + " size=" + r + " reversed=" + (r % 2 == 0)); return; }
        for (int a = -r - 1; a <= r + 1; a++) for (int b = -r - 1; b <= r + 1; b++) {
            double d = Math.hypot(a, b), angle = Math.toDegrees(Math.atan2(b, a)) + 360;
            boolean tooth = d <= r + 0.9 && d > r - 0.2 && Math.floorMod((int) Math.round(angle), 30) < 15;
            boolean rim = d <= r && d > r - 1.9, spoke = d <= r && (Math.abs(a) < 1 || Math.abs(b) < 1 || Math.abs(Math.abs(a) - Math.abs(b)) < 1), hub = d < 2.2;
            if (tooth || rim || spoke || hub) soft(cx + (axis.equals("z") ? a : 0), cy + b, cz + (axis.equals("z") ? 0 : a), hub ? BRASS : rim || tooth ? "waxed_exposed_cut_copper" : "stripped_spruce_wood");
        }
    }

    // ---- the tall tower ----

    private void crownTower() {
        int cz = 0;
        mass(Plan.SQUARE, 0, cz, 40, 66, y -> y < 44 ? 8.4 : 7.4, (x, y, z) -> Math.abs(x) >= 7 && Math.abs(z - cz) >= 7 || y % 9 == 0 ? stone.at(x, y, z) : brick.at(x, y, z));
        for (int d = 0; d < 4; d++) {
            for (int w = -4; w <= 4; w += 4) window(DX[d] * 7 + Math.abs(DZ[d]) * w, 51, cz + DZ[d] * 7 + Math.abs(DX[d]) * w, d, 0, 8);
        }
        // Belfry: open arches with a lantern inside.
        mass(Plan.SQUARE, 0, cz, 67, 68, y -> 8.6, stone);
        mass(Plan.SQUARE, 0, cz, 69, 78, y -> 7.4, (x, y, z) -> {
            int a = Math.abs(x), b = Math.abs(z - cz);
            if (a < 6 && b < 6) return y == 69 ? "stone_bricks" : AIR;
            int along = a >= 6 ? b : a;
            return along <= 4 && along != 0 && y < 77 - Math.abs(along - 2) ? AIR : stone.at(x, y, z);
        });
        for (int y = 75; y <= 77; y++) mass(Plan.ROUND, 0, cz, y, y, v -> 1.8, (x, v, z) -> GLOW);
        set(0, 78, cz, "iron_chain axis=y");
        crenels(Plan.SQUARE, 0, cz, 8.6, 69);
        needle(Plan.SQUARE, 0, cz, 7.4, 79, 20, green);
        for (int x : new int[]{-8, 8}) for (int z : new int[]{cz - 8, cz + 8}) turret(x, z, 2.2, 38, 70, 13, stone, green);
    }

    // ---- the wings ----

    /** East: the toy works, a steep brick house with twin chimneys and a long shed with a saw-tooth roof. */
    private void works() {
        walls(42, 2, 11, 15, -2, 22, brick);
        gable(42, 2, 11, 15, 23, 1.7, false, roof, (x, y, z) -> chance(0.5) ? "bricks" : "polished_granite", true);
        for (int x : new int[]{36, 42, 48}) { window(x, 7, -13, 0, 1, 4); window(x, 15, -13, 0, 1, 5); }
        window(42, 25, -13, 0, 2, 8);
        window(42, 37, -13, 0, 0, 3);
        for (int z = -7; z <= 14; z += 6) { window(53, 6, z, 1, 1, 4); window(53, 15, z, 1, 1, 5); }
        stack(50, -8, 1, 65, 1);
        stack(50, 0, 1, 72, 1);
        stack(35, 14, 13, 53, 1);
        gear(47, 34, -14, 4, "z");
        // Loom shed.
        walls(41, 34, 10, 16, -2, 11, brick);
        for (int z = 18; z <= 50; z++) for (int x = 30; x <= 52; x++) {
            int tooth = Math.floorMod(z - 18, 8), top = z == 50 ? 13 : 12 + 7 - tooth;
            boolean side = Math.abs(x - 41) >= 10;
            for (int y = 12; y <= top; y++) set(x, y, z, side || z == 50 ? brick.at(x, y, z) : tooth == 0 && y < top ? (x - 41) % 4 == 0 ? BRASS : PANE : y >= top - 1 ? roof.at(x, y, z) : AIR);
        }
        for (int z = 21; z <= 48; z += 7) window(51, 4, z, 1, 1, 4);
        window(41, 6, 50, 2, 2, 5);
    }

    /** West: the boiler house, a copper barrel on brick walls, and the packing house behind it. */
    private void boilerHouse() {
        walls(-42, 8, 11, 16, -2, 13, brick);
        for (int z = -9; z <= 25; z++) for (int x = -12; x <= 12; x++) for (int y = 13; y <= 26; y++) {
            double r = Math.hypot(x, (y - 13) * 0.95);
            if (r > 12.4) continue;
            boolean end = z == -8 || z == 24, rib = Math.floorMod(z, 8) == 0;
            if (r > 10.9) set(x - 42, y, z, rib ? BRASS : noise(x + y, z, 5, 5) > 0.7 && y > 21 ? SNOW : copper.at(x, y, z));
            else if (end) set(x - 42, y, z, brick.at(x, y, z));
            else if (y == 13) set(x - 42, y, z, AIR);
        }
        window(-42, 15, -8, 0, 3, 7);
        for (int x : new int[]{-35, -49}) window(x, 5, -8, 0, 1, 5);
        for (int z = -2; z <= 22; z += 6) window(-53, 5, z, 3, 1, 5);
        stack(-49, 20, 1, 50, 2);
        stack(-42, 27, -2, 43, 1);
        walls(-41, 38, 10, 9, -2, 15, (x, y, z) -> chance(0.9) ? "white_terracotta" : "calcite");
        gable(-38, 38, 9, 14, 16, 1.5, true, roof, (x, y, z) -> "white_terracotta", true);
        window(-52, 18, 38, 3, 1, 5);
        for (int z : new int[]{33, 38, 43}) window(-51, 6, z, 3, 1, 4);
        window(-41, 6, 47, 2, 1, 4);
    }

    /** Behind Santa's throne: a round choir and two slim towers, for the outline from the south. */
    private void apse() {
        mass(Plan.ROUND, 0, 56, -4, 30, y -> 10.4, (x, y, z) -> y < 6 || y % 10 == 0 ? stone.at(x, y, z) : brick.at(x, y, z));
        for (int x : new int[]{-6, 0, 6}) window(x, 10, x == 0 ? 67 : 65, 2, 1, 10);
        needle(Plan.ROUND, 0, 56, 10.4, 31, 27, green);
        for (int s : new int[]{-1, 1}) {
            turret(s * 27, 53, 4.6, -4, 52, 24, stone, green);
            turret(s * 14, 58, 3, -4, 38, 15, brick, green);
        }
    }

    private void belfry() {
        int x = -48, z = -25;
        mass(Plan.OCTAGON, x, z, -8, 31, y -> 6.6 + Math.max(0, 3 - y) * 0.2, stone);
        for (int y : new int[]{6, 19}) for (int d = 0; d < 4; d++) window(x + DX[d] * 7, y, z + DZ[d] * 7, d, 0, 4);
        mass(Plan.OCTAGON, x, z, 32, 33, y -> 8.2, (a, y, b) -> "polished_andesite");
        mass(Plan.OCTAGON, x, z, 34, 43, y -> 7, (a, y, b) -> {
            double r = Plan.OCTAGON.reach(a - x, b - z);
            if (r < 5.4) return AIR;
            boolean hole = (Math.abs(a - x) <= 2 || Math.abs(b - z) <= 2) && y > 34 && y < 42 - Math.min(Math.abs(a - x), Math.abs(b - z)) / 2;
            return hole ? AIR : brick.at(a, y, b);
        });
        mass(Plan.ROUND, x, z, 40, 42, y -> 1.8, (a, y, b) -> GLOW);
        crenels(Plan.OCTAGON, x, z, 8.2, 34);
        needle(Plan.OCTAGON, x, z, 7.6, 44, 24, green);
    }

    /** Lower and heavier than its twin, with a watch room of timber on top. */
    private void watchtower() {
        int x = 49, z = -25;
        mass(Plan.SQUARE, x, z, -8, 24, y -> 5.4 + Math.max(0, 1 - y) * 0.15, stone);
        for (int d = 0; d < 4; d++) window(x + DX[d] * 5, 7, z + DZ[d] * 5, d, 0, 4);
        mass(Plan.SQUARE, x, z, 25, 34, y -> 7.4, (a, y, b) -> {
            int p = Math.abs(a - x), q = Math.abs(b - z);
            if (y == 25) return "spruce_planks";
            if (p < 7 && q < 7) return AIR;
            return (p == 7 && q == 7) || (p == 7 ? q : p) % 4 == 3 ? DARK : y == 34 || y == 29 ? "dark_oak_log axis=" + (p == 7 ? "z" : "x") : "white_terracotta";
        });
        for (int d = 0; d < 4; d++) window(x + DX[d] * 7, 30, z + DZ[d] * 7, d, 1, 3);
        gable(x, z, 7, 7, 35, 1.6, false, roof, (a, y, b) -> "white_terracotta", true);
        stack(x + 5, z + 5, 26, 54, 1);
        // Someone kept watch here once.
        set(x - 6, 26, z + 6, "red_bed facing=west part=head");
        set(x - 5, 26, z + 6, "red_bed facing=west part=foot");
        set(x - 6, 26, z - 6, "bookshelf");
        set(x - 6, 27, z - 6, "frostbound:reindeer_plushie facing=south");
        set(x + 6, 26, z - 6, "cartography_table");
        chest(x + 5, 26, z - 6, "citadel_supplies", S);
        for (int s : new int[]{-3, 3}) {
            fill(x - 6, 35, z + s, x + 6, 35, z + s, "dark_oak_log axis=x");
            set(x, 34, z + s, LIGHT);
        }
    }

    // ---- stairs and doors ----

    /** A spiral stair round a post. Its first step is just above y1 and the last one is level with y2. {@code hand} is 1 or -1. */
    private void spiral(int cx, int cz, int y1, int y2, int entry, int hand) {
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) for (int y = y1 + 1; y <= y2 + 3; y++) set(cx + x, y, cz + z, AIR);
        for (int y = y1 + 1; y <= y2 + 1; y++) set(cx, y, cz, y % 7 == 3 ? GLOW : POST);
        for (int y = y1 + 1; y <= y2; y++) {
            int q = entry - 3 * hand + (y - y1 - 1) * hand & 3, next = q + hand & 3;
            set(cx + DX[q], y, cz + DZ[q], "stone_brick_stairs facing=" + SIDES[next]);
            set(cx + DX[q] + DX[next], y, cz + DZ[q] + DZ[next], "polished_andesite");
        }
        cut(cx + DX[entry] * 2, y1, cz + DZ[entry] * 2, entry, 8, 1, 4);
    }

    /** A doorway from a spiral stair at the given floor. The step there must be next to the wall it leads through. */
    private void landing(int cx, int cz, int y1, int entry, int hand, int floor, int side, int length) {
        int q = entry - 3 * hand + (floor - y1 - 1) * hand & 3, next = q + hand & 3;
        if (side != q && side != next) throw new IllegalStateException("No step at floor " + floor + " on side " + side);
        int x = cx + DX[q] + DX[next], z = cz + DZ[q] + DZ[next];
        cut(x + DX[side], floor, z + DZ[side], side, length, 0, 3);
    }

    /** Cuts a way through masonry: {@code half} blocks to either side, {@code height} high, standing on {@code floor}. */
    private void cut(int x, int floor, int z, int side, int length, int half, int height) {
        int ax = Math.abs(DZ[side]), az = Math.abs(DX[side]);
        for (int i = 0; i < length; i++) for (int w = -half; w <= half; w++) for (int h = 1; h <= height; h++) {
            int px = x + DX[side] * i + ax * w, pz = z + DZ[side] * i + az * w;
            if (h == height && half > 0 && Math.abs(w) == half) continue;
            if (!open(px, floor + h, pz)) set(px, floor + h, pz, AIR);
        }
    }

    /** The walk runs along the top of the curtain wall, straight through every tower. */
    private void walk() {
        for (int i = 1; i + 2 < LINE.length; i++) {
            double x1 = LINE[i][0], z1 = LINE[i][1], x2 = LINE[i + 1][0], z2 = LINE[i + 1][1];
            int n = (int) (Math.hypot(x2 - x1, z2 - z1) * 2);
            for (int k = 0; k <= n; k++) {
                double x = x1 + (x2 - x1) * k / n, z = z1 + (z2 - z1) * k / n;
                for (int a = (int) Math.ceil(x - 1.4); a <= x + 1.4; a++) for (int b = (int) Math.ceil(z - 1.4); b <= z + 1.4; b++) {
                    for (int y = WALK + 1; y <= WALK + 3; y++) if (!open(a, y, b)) set(a, y, b, AIR);
                    if (open(a, WALK, b)) set(a, WALK, b, "stone_bricks");
                }
            }
        }
        // The winch room over the gate.
        fill(-9, WALK + 1, -47, 9, WALK + 3, -42, AIR);
        for (int x : new int[]{-7, 7}) {
            fill(x, WALK + 1, -46, x, WALK + 2, -46, POST);
            set(x, WALK + 2, -45, "iron_chain axis=y");
            set(x, WALK + 1, -45, "grindstone face=floor facing=north");
            set(x, WALK + 3, -43, LIGHT);
        }
        chest(8, WALK + 1, -47, "citadel_supplies", S);
    }

    private void climbs() {
        for (int s : new int[]{-1, 1}) {
            // Front turrets: yard, clock room, attic.
            spiral(s * 16, -24, 0, 41, 0, -s);
            landing(s * 16, -24, 0, 0, -s, CLOCK, s < 0 ? 1 : 3, 3);
            landing(s * 16, -24, 0, 0, -s, 41, s < 0 ? 1 : 3, 5);
        }
        around(-48, -25, WALK);
        around(-48, -25, CLOCK);
        cut(-46, CLOCK, -22, 2, 4, 1, 4);
        cut(-46, CLOCK, -20, 1, 4, 1, 4);
        spiral(-48, -25, 0, 33, 1, 1);
        around(49, -25, WALK);
        spiral(49, -25, 0, CLOCK, 3, -1);
        // The great tower, reached through the attic.
        mass(Plan.SQUARE, 0, 0, 42, 66, y -> 5.4, (x, y, z) -> AIR);
        cut(0, 41, -14, 2, 11, 1, 4);
        for (int x = -1; x <= 1; x++) for (int z = -10; z <= -6; z++) set(x, 41, z, "spruce_planks");
        spiral(0, 0, 41, 69, 0, 1);
        for (int x = -5; x <= 5; x++) for (int z : new int[]{-5, 5}) if (Math.abs(x) % 5 == 0) for (int y = 47; y <= 66; y += 9) {
            int h = x == 0 && y == 56 ? 60 : y;                                                              // not before the window
            set(x, h + 1, z, "dark_oak_log axis=z");
            set(x, h, z, LIGHT);
        }
    }

    /** A gallery round a stairwell, so that every side of the tower can be reached from it. */
    private void around(int cx, int cz, int floor) {
        mass(Plan.SQUARE, cx, cz, floor, floor, y -> 3, (x, y, z) -> "polished_andesite");
        mass(Plan.SQUARE, cx, cz, floor + 1, floor + 3, y -> 3, (x, y, z) -> AIR);
    }

    // ---- the way in ----

    private void gatehouse() {
        for (int x = -11; x <= 11; x++) for (int z = -49; z <= -40; z++) for (int y = -6; y <= 20; y++) set(x, y, z, y == 14 ? "polished_andesite" : stone.at(x, y, z));
        arch(0, 4, 10, -50, -39);
        for (int x = -12; x <= 12; x++) for (int z = -50; z <= -39; z++) if (Math.abs(x) == 12 || z == -50 || z == -39) {
            set(x, 20, z, "stone_bricks");
            set(x, 21, z, "stone_bricks");
            if (Math.floorMod(x + z, 4) < 2) { set(x, 22, z, "stone_bricks"); set(x, 23, z, SNOW); }
            if (Math.floorMod(x + z, 3) == 0) set(x, 19, z, LIGHT);
        }
        for (int s : new int[]{-1, 1}) {
            stack(s * 9, -47, 20, 30, 1);
            stack(s * 9, -42, 20, 27, 1);
        }
        for (int x = -3; x <= 3; x++) for (int y = -3; y <= 3; y++) {
            double r = Math.hypot(x, y);
            if (r <= 3.4 && r >= 1.7) set(x, 15 + y, -50, Math.floorMod(x * 3 + y * 5, 6) == 0 ? "red_wool" : FAIRY);
        }
        // Portcullis, raised.
        for (int x = -3; x <= 3; x++) for (int y = 8; y <= 10; y++) if (open(x, y, -46)) set(x, y, -46, "iron_bars");
    }

    /** Three stone arches over open sky. */
    private void bridge() {
        for (int z = -72; z <= -50; z++) {
            int along = Math.floorMod(z + 72, 12);
            double span = Math.sqrt(Math.max(0, 1 - Math.pow((along - 6) / 5.0, 2)));
            boolean pier = along < 1 || along > 11;
            for (int x = -6; x <= 6; x++) {
                int bottom = pier ? -16 : -10 + (int) Math.round(span * 7);
                for (int y = bottom; y <= 0; y++) if (Math.abs(x) <= 6 - Math.max(0, -10 - y) / 2) set(x, y, z, y == 0 && Math.abs(x) < 5 ? PAVE[rng.nextInt(PAVE.length)] : stone.at(x, y, z));
                if (Math.abs(x) == 6) {
                    set(x, 1, z, "stone_bricks");
                    if (along % 6 == 0) { set(x, 2, z, "stone_bricks"); set(x, 3, z, "spruce_fence"); set(x, 4, z, "frostbound:star_lantern"); }
                    else set(x, 2, z, "stone_brick_wall");
                }
            }
            if (along % 6 == 3) for (int x : new int[]{-7, 7}) {                                         // from the end of a beam that sticks out of the parapet
                soft(x, 1, z, "dark_oak_log axis=x");
                soft(x, 0, z, LIGHT);
            }
        }
        for (int x = -7; x <= 7; x++) for (int z = -56; z <= -49; z++) if (Math.abs(x) < 5 && open(x, 0, z)) set(x, 0, z, "stone_bricks");
    }

    /** A toy soldier six men tall. */
    private void nutcracker(int cx, int cz) {
        String red = "red_terracotta", black = "black_wool", gold = "gold_block", skin = "white_terracotta", white = "white_wool";
        for (int x = -5; x <= 5; x++) for (int z = -4; z <= 3; z++) for (int y = -10; y <= 0; y++) if (Math.abs(x) + Math.max(0, -y - 2) < 9) set(cx + x, y, cz + z, y == 0 ? "polished_andesite" : stone.at(x, y, z));
        for (int s : new int[]{-1, 1}) {
            box(cx + s, 1, cz - 1, cx + s * 2, 3, cz + 1, black);
            box(cx + s, 1, cz - 2, cx + s * 2, 1, cz - 2, black);
            box(cx + s, 4, cz - 1, cx + s * 2, 6, cz + 1, "white_terracotta");
            box(cx + s * 4, 7, cz - 1, cx + s * 4, 12, cz + 1, red);
            box(cx + s * 4, 6, cz - 1, cx + s * 4, 6, cz + 1, white);
            box(cx + s * 3, 13, cz - 1, cx + s * 4, 13, cz + 1, gold);
        }
        box(cx - 3, 7, cz - 1, cx + 3, 13, cz + 1, red);
        box(cx - 3, 7, cz - 1, cx + 3, 7, cz + 1, black);
        set(cx, 7, cz - 1, gold);
        box(cx, 8, cz - 1, cx, 12, cz - 1, white);
        for (int y = 9; y <= 12; y += 2) for (int s : new int[]{-1, 1}) box(cx + s, y, cz - 1, cx + s * 2, y, cz - 1, gold);
        box(cx - 2, 14, cz - 2, cx + 2, 18, cz + 2, skin);
        box(cx - 2, 14, cz + 2, cx + 2, 18, cz + 2, white);
        box(cx - 1, 13, cz - 2, cx + 1, 14, cz - 2, white);
        set(cx, 15, cz - 2, black);
        box(cx - 1, 16, cz - 3, cx + 1, 16, cz - 3, white);
        for (int s : new int[]{-1, 1}) set(cx + s, 17, cz - 2, black);
        box(cx - 3, 19, cz - 3, cx + 3, 19, cz + 3, black);
        box(cx - 2, 20, cz - 2, cx + 2, 23, cz + 2, black);
        box(cx - 2, 20, cz - 2, cx + 2, 20, cz + 2, gold);
        set(cx, 22, cz - 3, gold);
        box(cx, 24, cz, cx, 25, cz, "red_wool");
    }

    private void box(int x1, int y1, int z1, int x2, int y2, int z2, String spec) { fill(x1, y1, z1, x2, y2, z2, spec); }

    // ---- plumbing ----

    /** Pipes thick enough to read from the next island, banded in brass, plunging into the cloud. */
    private void pipes() {
        main(new double[]{-42, 9, -8}, new double[]{-42, 9, -16}, new double[]{-41, 8, -34}, new double[]{-40, 6, -41}, new double[]{-40, -14, -42});
        main(new double[]{-52, 11, 2}, new double[]{-62, 11, 2}, new double[]{-64, 8, 3}, new double[]{-64, -18, 3});
        main(new double[]{-55, 21, -25}, new double[]{-61, 21, -24}, new double[]{-63, 18, -24}, new double[]{-63, -16, -23});
        main(new double[]{53, 13, 14}, new double[]{61, 13, 14}, new double[]{63, 9, 14}, new double[]{63, -18, 14});
        main(new double[]{26, 18, -18}, new double[]{27, 21, -30}, new double[]{27, 19, -45}, new double[]{27, 12, -48}, new double[]{27, -14, -48});
        main(new double[]{-31, 14, -17}, new double[]{-36, 29, -12}, new double[]{-42, 31, -2}, new double[]{-42, 25, 6});
        main(new double[]{31, 27, 6}, new double[]{33, 38, 6}, new double[]{30, 43, 14}, new double[]{20, 36, 18});
        main(new double[]{-31, 24, 12}, new double[]{-34, 38, 14}, new double[]{-30, 44, 22}, new double[]{-18, 38, 24});
    }

    private void main(double[]... points) {
        double[] last = null;
        for (int i = 0; i + 1 < points.length; i++) {
            double[] a = points[i], b = points[i + 1];
            tube(a, b, 1.25, 1.25, copper);
            double length = Math.sqrt(Math.pow(b[0] - a[0], 2) + Math.pow(b[1] - a[1], 2) + Math.pow(b[2] - a[2], 2));
            for (double t = 3; t < length - 1; t += 6) {
                double k = t / length, m = (t + 0.6) / length;
                tube(at(a, b, k), at(a, b, m), 2, 2, (x, y, z) -> BRASS);
            }
        }
    }

    private static double[] at(double[] a, double[] b, double t) { return new double[]{a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t}; }

    // ---- the ground ----

    private void yard() {
        for (int x = -56; x <= 56; x++) for (int z = -46; z <= 24; z++) {
            if (!open(x, 0, z) || rim(x, z) > 0.94 || !behindWall(x, z)) continue;
            set(x, 0, z, PAVE[rng.nextInt(PAVE.length)]);
        }
        tree(-26, -32, 19);
        tree(36, -33, 13);
        for (int s : new int[]{-1, 1}) for (int z : new int[]{-37, -29}) {
            int x = s * 8;
            set(x, 1, z, "polished_andesite");
            for (int y = 2; y <= 4; y++) set(x, y, z, "spruce_fence");
            set(x, 5, z, "spruce_planks");
            for (int d = 0; d < 4; d++) set(x + DX[d], 5, z + DZ[d], "spruce_slab type=bottom");
            set(x + 1, 4, z, LIGHT);
            set(x - 1, 4, z, LIGHT);
        }
        present(-33, 1, -29, 4, "red_wool", "white_wool");
        present(-37, 1, -26, 3, "green_wool", "yellow_wool");
        present(-32, 1, -34, 2, "blue_wool", "white_wool");
        present(29, 1, -28, 3, "green_wool", "red_wool");
        sleigh(20, -33);
    }

    /** The sleigh, where the storm caught it. */
    private void sleigh(int cx, int cz) {
        for (int s : new int[]{-1, 1}) for (int z = -5; z <= 5; z++) set(cx + s * 2, z < -4 ? 2 : 1, cz + z, z == -5 ? "frostbound:brass_block" : "stripped_dark_oak_log axis=z");
        fill(cx - 2, 2, cz - 3, cx + 2, 2, cz + 4, "red_terracotta");
        for (int z = -3; z <= 4; z++) for (int s : new int[]{-1, 1}) { set(cx + s * 2, 3, cz + z, "red_terracotta"); if (z > 0) set(cx + s * 2, 4, cz + z, z == 4 ? BRASS : "red_terracotta"); }
        fill(cx - 2, 3, cz + 4, cx + 2, 5, cz + 4, "red_terracotta");
        fill(cx - 1, 3, cz - 3, cx + 1, 3, cz - 3, "red_terracotta");
        fill(cx - 1, 3, cz + 1, cx + 1, 3, cz + 3, "green_wool");
        set(cx, 3, cz - 1, "spruce_stairs facing=south");
        set(cx - 1, 4, cz + 2, "frostbound:red_gift_block filled=false");
        set(cx + 1, 4, cz + 3, "frostbound:gold_gift_block filled=false");
        set(cx, 4, cz + 2, "frostbound:reindeer_plushie facing=north");
        set(cx, 6, cz + 4, SNOW);
    }

    /** A parcel taller than a man, with a ribbon and a bow. */
    private void present(int x0, int y0, int z0, int n, String paper, String ribbon) {
        for (int x = 0; x < n; x++) for (int y = 0; y < n; y++) for (int z = 0; z < n; z++) {
            boolean band = n % 2 == 1 ? x == n / 2 || z == n / 2 : n > 2 && (x == n / 2 || x == n / 2 - 1 || z == n / 2 || z == n / 2 - 1);
            set(x0 + x, y0 + y, z0 + z, band ? ribbon : paper);
        }
        set(x0 + n / 2, y0 + n, z0 + n / 2, ribbon);
    }

    private static final String[] GIFTS = {"red", "green", "gold", "blue"};

    private String gift() { return "frostbound:" + GIFTS[rng.nextInt(4)] + "_gift_block filled=false"; }

    /** A heap of parcels as high as a man at its middle. */
    private void heap(int cx, int y, int cz, double r, int height) {
        for (int x = (int) -r; x <= r; x++) for (int z = (int) -r; z <= r; z++) {
            int top = (int) Math.round(height * (1 - Math.hypot(x, z) / (r + 0.6)) + rng.nextDouble() - 0.3);
            for (int k = 0; k < top; k++) soft(cx + x, y + k, cz + z, gift());
        }
    }

    // ---- inside the wings ----

    /** A moving belt. The gifts on it are drawn by the game; the preview lays them out by hand. */
    private void belt(int x, int y, int z, int side, int length) {
        for (int i = 0; i < length; i++) {
            set(x + DX[side] * i, y, z + DZ[side] * i, "frostbound:toy_conveyor facing=" + SIDES[side]);
            if (drawn && i % 5 == 2) soft(x + DX[side] * i, y + 1, z + DZ[side] * i, gift());
        }
    }

    private String bench() {
        return pick("crafting_table", "spruce_slab type=top", "loom facing=west", "fletching_table", "smithing_table", "spruce_slab type=top", "barrel facing=up", "cartography_table", "frostbound:toy_block_a", "stonecutter facing=west");
    }

    private String toy() {
        return pick("frostbound:toy_block_a", "frostbound:toy_block_b", "frostbound:toy_block_c", "frostbound:toy_block_d", "frostbound:red_toy_planks", "frostbound:blue_toy_planks", "frostbound:yellow_toy_planks",
                "frostbound:red_gift_block filled=false", "frostbound:green_gift_block filled=false", "bookshelf", "bookshelf", "barrel facing=up");
    }

    /** A row of work tables with half-made toys on them. */
    private void benches(int x, int y, int z1, int z2) {
        for (int z = z1; z <= z2; z++) {
            if (Math.floorMod(z - z1, 7) == 6) continue;
            String b = bench();
            set(x, y, z, b);
            if (chance(0.45)) set(x, y + 1, z, pick("frostbound:reindeer_plushie facing=west", "frostbound:snowman_plushie facing=east", "frostbound:toy_block_b", gift(), "lantern", "frostbound:toy_block_d"));
        }
    }

    private void workshop() {
        int up = 12;
        // The house: benches and the main belt below, the paint shop above.
        fill(32, up, -12, 52, up, 16, "spruce_planks");
        for (int z = -10; z <= 16; z += 6) fill(32, up - 1, z, 52, up - 1, z, "dark_oak_log axis=x");
        fill(33, up, 1, 34, up, 12, AIR);
        for (int i = 0; i < 12; i++) for (int x = 33; x <= 34; x++) {
            set(x, 1 + i, 13 - i, "spruce_stairs facing=north");
            for (int y = 1; y <= i; y++) set(x, y, 13 - i, "spruce_planks");
            for (int y = i + 2; y <= i + 4; y++) set(x, y, 13 - i, AIR);
        }
        for (int z = 2; z <= 13; z++) soft(35, up + 1, z, "spruce_fence north=true south=true");
        door(42, -13, 0);
        cut(53, up, 8, 1, 2, 1, 4);                // to the mill's gallery
        cut(42, 0, 16, 2, 4, 2, 5);
        belt(42, 1, -8, 2, 55);
        press(42, -3);
        press(42, 9);
        press(42, 26);
        press(42, 38);
        benches(38, 1, -9, 15);
        benches(46, 1, 5, 15);
        for (int z = -10; z <= 14; z += 6) for (int x : new int[]{38, 46}) set(x, up - 2, z, LIGHT);
        for (int z : new int[]{-8, 0}) {              // a hearth in the foot of each chimney
            fill(48, 1, z - 1, 48, 4, z + 1, brick);
            fill(48, 1, z, 49, 2, z, AIR);
            set(49, 1, z, "campfire lit=true");
        }
        for (int z : new int[]{-11, 16}) for (int x = 36; x <= 48; x++) if (Math.abs(x - 42) > 3) for (int y = 1; y <= 4; y++) if (chance(0.85)) soft(x, y, z, toy());
        chest(37, 1, -11, "citadel_supplies", S);
        chest(47, 1, 16, "citadel_supplies", N);
        chest(52, 1, 13, "citadel_supplies", W);
        mark(40, 1, -6, "workshop_elf", E);
        mark(44, 1, 13, "workshop_elf", W);
        // Upstairs.
        benches(40, up + 1, -8, 12);
        benches(41, up + 1, -8, 12);
        heap(48, up + 1, 11, 3.4, 4);
        present(43, up + 1, -11, 3, "red_wool", "white_wool");
        present(47, up + 1, -12, 2, "green_wool", "white_wool");
        for (int z = -10; z <= 14; z += 6) { fill(32, 22, z, 52, 22, z, "dark_oak_log axis=x"); for (int x : new int[]{37, 45}) set(x, 21, z, LIGHT); }
        for (int x = 36; x <= 40; x++) for (int y = up + 1; y <= up + 3; y++) if (chance(0.8)) soft(x, y, 16, toy());
        chest(33, up + 1, -11, "citadel_supplies", S);
        chest(38, up + 1, -11, "citadel_supplies", S);
        mark(44, up + 1, 4, "workshop_elf", W);
        // The long shed: looms either side of the belt, parcels at the end.
        for (int z = 21; z <= 45; z += 6) for (int x : new int[]{34, 48}) {
            set(x, 1, z, BRASS);
            set(x, 2, z, "loom facing=" + (x < 41 ? E : W));
            set(x, 3, z, "piston facing=down");
            fill(x, 4, z, x, 11, z, POST);
            set(x, 1, z + 1, "white_wool");
            set(x, 1, z - 1, pick("red_wool", "green_wool", "blue_wool"));
            if (x < 41) fill(32, 10, z + 3, 50, 10, z + 3, "dark_oak_log axis=x");                          // tie beams from wall to wall
            set(x < 41 ? 37 : 46, 9, z + 3, LIGHT);
        }
        heap(35, 1, 47, 3.2, 4);
        heap(47, 1, 47, 3.2, 4);
        cut(31, 0, 20, 1, 1, 1, 5);                // from the hall's east arch
        chest(32, 1, 25, "citadel_supplies", E);
        chest(50, 1, 33, "citadel_supplies", W);
    }

    /** A stamping press straddling the belt. */
    private void press(int x, int z) {
        for (int s : new int[]{-2, 2}) { fill(x + s, 1, z, x + s, 5, z, BRASS); set(x + s, 1, z, "polished_andesite"); }
        fill(x - 2, 6, z, x + 2, 6, z, "waxed_cut_copper");
        fill(x - 1, 5, z, x + 1, 5, z, "waxed_copper_block");
        set(x, 4, z, "piston facing=down");
        set(x, 7, z, "frostbound:steam_vent");
    }

    private void door(int x, int z, int side) {
        cut(x, 0, z, side + 2 & 3, 2, 1, 5);
        cut(x, 0, z, side, 3, 1, 5);
        for (int s : new int[]{-2, 2}) {                                                                      // under the end of a beam, where no roof reaches over them
            int lx = x + Math.abs(DZ[side]) * s + DX[side], lz = z + Math.abs(DX[side]) * s + DZ[side];
            soft(lx, 5, lz, "dark_oak_log axis=" + (DX[side] == 0 ? "z" : "x"));
            soft(lx, 4, lz, LIGHT);
        }
    }

    /** Three boilers with their fires lit, feeding the pipes in the roof. */
    private void boilers() {
        door(-42, -8, 0);
        for (int z : new int[]{-2, 6, 14}) {
            for (int x = -51; x <= -41; x++) for (int y = 1; y <= 8; y++) for (int w = -3; w <= 3; w++) {
                double d = Math.hypot(y - 4.6, w);
                if (d > 3.5) { if (y == 1 && Math.abs(w) < 3 && x % 3 == 0) set(x, y, z + w, "polished_andesite"); continue; }
                boolean band = Math.floorMod(x + 41, 4) == 0;
                set(x, y, z + w, d > 2.6 ? band ? BRASS : COPPER : x == -41 ? "waxed_cut_copper" : COPPER);
            }
            fill(-41, 2, z - 1, -41, 3, z + 1, "polished_blackstone_bricks");
            set(-41, 2, z, "blast_furnace facing=east lit=true");
            set(-41, 3, z, "blast_furnace facing=east lit=true");
            set(-41, 6, z, BRASS);
            fill(-47, 9, z, -47, 24, z, COPPER);
            for (int y = 12; y <= 22; y += 5) for (int d = 0; d < 4; d++) set(-47 + DX[d], y, z + DZ[d], BRASS);
            set(-44, 9, z, "frostbound:steam_vent");
        }
        fill(-47, 20, -2, -47, 20, 14, COPPER);
        for (int i = 0; i < 26; i++) {                 // coal, shovelled into the corner
            int x = -36 - rng.nextInt(4), z = 20 + rng.nextInt(4), y = 1;
            while (!open(x, y, z)) y++;
            if (y < 5) set(x, y, z, "coal_block");
        }
        for (int z = -5; z <= 17; z += 7) for (int x : new int[]{-37}) for (int y = 14; y <= 22; y++) set(x, y, z, y == 14 ? LIGHT : "iron_chain axis=y");
        chest(-32, 1, -6, "citadel_supplies", W);
        chest(-32, 1, -5, "citadel_supplies", W);
        chest(-32, 1, 12, "citadel_supplies", W);
        set(-33, 1, 2, "frostbound:cocoa_cauldron");
        gear(-32, 9, 5, 4, "x");
        gear(-32, 13, 11, 3, "x");
        mark(-37, 1, 9, "workshop_elf", W);
        // A covered way to the packing house.
        fill(-38, 0, 25, -34, 0, 28, "spruce_planks");
        fill(-38, 1, 25, -34, 5, 28, (x, y, z) -> x == -38 || x == -34 ? y == 3 && z == 27 ? PANE : brick.at(x, y, z) : y == 5 ? "spruce_planks" : AIR);
        fill(-38, 6, 25, -34, 6, 28, roof);
        cut(-36, 0, 23, 2, 8, 1, 5);
        cut(-31, 0, 19, 3, 1, 1, 5);               // from the hall's west arch
    }

    /** Where parcels are wrapped and stacked for the sleigh. */
    private void packing() {
        heap(-46, 1, 33, 4.6, 7);
        heap(-45, 1, 43, 3.8, 5);
        present(-39, 1, 43, 3, "red_wool", "white_wool");
        present(-35, 1, 43, 3, "blue_wool", "yellow_wool");
        benches(-33, 1, 31, 40);
        for (int x = -50; x <= -32; x += 6) { fill(x, 14, 30, x, 14, 46, "dark_oak_log axis=z"); for (int z : new int[]{34, 42}) set(x, 13, z, LIGHT); }
        set(-40, 1, 31, "frostbound:elf_gift_crate");
        set(-41, 1, 31, "frostbound:elf_gift_crate");
        chest(-32, 1, 42, "citadel_supplies", W);
        chest(-41, 1, 46, "citadel_supplies", N);
        chest(-42, 1, 46, "citadel_supplies", N);
        mark(-38, 1, 37, "workshop_elf", E);
    }

    /** Two rooms in the thickness of the porch: a warm corner for whoever falls in the hall, and a store. */
    private void porchRooms() {
        for (int s : new int[]{-1, 1}) {
            fill(s * 7, 0, -21, s * 12, 0, -13, "spruce_planks");
            fill(s * 7, 1, -21, s * 12, 5, -13, AIR);
            fill(s * 7, 6, -21, s * 12, 6, -13, "dark_oak_planks");
            for (int z : new int[]{-21, -17, -13}) fill(s * 7, 5, z, s * 12, 5, z, "dark_oak_log axis=x");
            cut(s * 7, 0, -17, s < 0 ? 1 : 3, 3, 1, 4);
            set(s * 9, 5, -19, LIGHT);
            set(s * 9, 5, -15, LIGHT);
        }
        for (int z : new int[]{-20, -18, -16}) {
            set(-12, 1, z, "red_bed facing=west part=head");
            set(-11, 1, z, "red_bed facing=west part=foot");
            if (z < -16) set(-12, 1, z + 1, "bookshelf");
        }
        set(-8, 1, -14, "frostbound:waystone_bell facing=north");
        set(-12, 1, -14, "frostbound:cocoa_cauldron");
        chest(-10, 1, -13, "citadel_supplies", N);
        for (int z = -20; z <= -14; z++) for (int y = 1; y <= 3; y++) if (chance(0.8)) set(12, y, z, y == 1 ? "barrel facing=west" : toy());
        chest(8, 1, -21, "citadel_supplies", S);
        chest(9, 1, -21, "citadel_supplies", S);
        chest(8, 1, -13, "citadel_supplies", N);
        mark(9, 1, -16, "workshop_elf", W);
    }

    /** Where the battle happens, measured from the Citadel's centre. The game's own rules read these. */
    public static final int[] KING = {0, 1, 33}, SANTA = {0, 6, 47}, CAVALRY = {0, 1, -15}, HALL_MIN = {-24, 1, -8}, HALL_MAX = {24, 24, 50};
    public static final int[][] PYLONS = {{-21, 10, 4}, {21, 10, 4}, {0, 17, 42}}, BRAZIERS = {{-18, 3, 15}, {18, 3, 15}}, ARCHES = {{-24, 1, 18}, {24, 1, 18}};
    /** Where the elves go back to work once the hall is free: by the fire, the desk, the stoves, the belt, the table and the trains. */
    public static final int[][] HOMECOMING = {{-17, 1, 9}, {18, 1, 8}, {-22, 1, 27}, {21, 1, 28}, {-11, 1, 21}, {10, 1, 27}, {-20, 7, 17}, {20, 7, 27}};
    /** The ice round the throne: a box without a floor. */
    public static boolean cage(int x, int y, int z) {
        return y >= 6 && y <= 11 && Math.abs(x) <= 2 && z >= 45 && z <= 49 && (y == 11 || Math.abs(x) == 2 || z == 45 || z == 49);
    }

    private void stage() {
        for (int[] b : BRAZIERS) set(b[0], b[1], b[2], "frostbound:hearth_brazier");
        for (int x = -2; x <= 2; x++) for (int y = 6; y <= 11; y++) for (int z = 45; z <= 49; z++) if (cage(x, y, z)) set(x, y, z, "frostbound:santa_ice_cage");
        String[] garrison = {"nutcracker_golem", "nutcracker_golem", "ice_walker", "ice_walker", "ice_walker", "ice_archer", "ice_archer", "frost_brute", "frost_brute"};
        int[][] at = {{-13, -35}, {13, -36}, {-5, -31}, {4, -30}, {17, -27}, {-20, -27}, {24, -36}, {-10, -28}, {9, -27}};
        for (int i = 0; i < at.length; i++) mark(at[i][0], 1, at[i][1], garrison[i], N);
        mark(-20, WALK + 1, -43, "ice_archer", N);
        mark(20, WALK + 1, -43, "ice_archer", N);
    }

    // ---- the sky bridges ----

    /** A gallery of brass and glass with a belt of parcels down one side. Runs along x; {@code end} is where the belt goes. */
    private void skyBridge(int x1, int x2, int floor, int z, String end) {
        for (int x = x1; x <= x2; x++) {
            boolean rib = Math.floorMod(x - x1, 5) == 0;
            for (int w = -2; w <= 2; w++) {
                boolean edge = Math.abs(w) == 2;
                set(x, floor, z + w, edge ? "waxed_cut_copper" : "spruce_planks");
                for (int y = 1; y <= 4; y++) {
                    if (y == 4) set(x, floor + y, z + w, rib ? BRASS : edge ? AIR : "glass");
                    else set(x, floor + y, z + w, edge ? rib ? BRASS : "glass" : AIR);
                }
                if (edge && !rib) erase(x, floor + 4, z + w);
                if (rib && !edge) set(x, floor - 1, z + w, "waxed_copper_block");
            }
            if (rib && x > x1 && x < x2) soft(x, floor - 1, z, "waxed_copper_block");
            if (rib) soft(x, floor - 2, z, LIGHT);
            if (Math.floorMod(x - x1, 5) == 2) set(x, floor + 3, z, LIGHT);
        }
        belt(end.equals(E) ? x1 : x2, floor + 1, z - 1, end.equals(E) ? 1 : 3, x2 - x1 + 1);
    }

    // ---- the toy island ----

    /** Centre of the annex, measured from the Citadel's own. */
    public static final int ANNEX_X = 102, ANNEX_Y = 4, ANNEX_Z = 8;

    /** A small brick mill on its own cloud, tied to the works by a long gallery. Drawn round its own origin. */
    private void toyIsland() {
        int west = 54 - ANNEX_X, floor = 12 - ANNEX_Y;
        walls(0, 0, 8, 7, -1, 17, brick);
        gable(0, 0, 8, 7, 18, 1.6, false, roof, (x, y, z) -> chance(0.8) ? "bricks" : "polished_granite", true);
        for (int d = 0; d < 4; d++) for (int w : new int[]{-4, 4}) {
            int half = d % 2 == 0 ? 7 : 8;
            window(DX[d] * half + Math.abs(DZ[d]) * w, 3, DZ[d] * half + Math.abs(DX[d]) * w, d, 1, 3);
            if (d != 3) window(DX[d] * half + Math.abs(DZ[d]) * w, 11, DZ[d] * half + Math.abs(DX[d]) * w, d, 0, 4);
        }
        window(0, 20, -7, 0, 1, 5);
        stack(6, 5, 1, 38, 1);
        stack(1, 5, 1, 46, 1);
        stack(-4, 5, 1, 42, 1);
        fill(-7, floor, -6, 7, floor, 6, "spruce_planks");
        fill(-7, floor - 1, -2, 7, floor - 1, -2, "dark_oak_log axis=x");
        for (int i = 0; i < floor; i++) {
            set(5 - i, 1 + i, -6, "spruce_stairs facing=west");
            for (int y = 1; y <= i; y++) set(5 - i, y, -6, "spruce_planks");
            for (int y = i + 2; y <= i + 4; y++) set(5 - i, y, -6, AIR);
        }
        skyBridge(west, -7, floor, 0, W);
        cut(-9, floor, 1, 1, 4, 1, 4);
        door(8, 0, 1);
        heap(3, floor + 1, 2, 3, 3);
        for (int z = -3; z <= 3; z++) set(7, floor + 1, z, toy());
        for (int x = -5; x <= 5; x += 5) set(x, floor - 1, 1, LIGHT);
        fill(-7, 17, -1, 7, 17, -1, "dark_oak_log axis=x");
        // The painter's loft: a big lamp, a long table and a rug.
        fill(0, 15, -1, 0, 16, -1, "iron_chain axis=y");
        set(0, 14, -1, "frostbound:solstice_chandelier");
        for (int x : new int[]{-5, 5}) set(x, 16, -1, LIGHT);
        fill(-4, floor + 1, -2, 0, floor + 1, 1, "red_carpet");
        for (int x = -5; x <= -2; x++) set(x, floor + 1, 4, x == -5 || x == -2 ? "barrel facing=up" : "spruce_slab type=top");
        set(-5, floor + 2, 4, "candle candles=3 lit=true"); set(-4, floor + 2, 4, "frostbound:reindeer_plushie facing=north"); set(-3, floor + 2, 4, toy());
        for (int y = 1; y <= 3; y++) for (int z = -3; z <= 0; z++) set(-7, floor + y, z, chance(0.7) ? "bookshelf" : "chiseled_bookshelf facing=east");
        benches(-5, 1, -3, 3);
        set(-6, 1, -4, "red_bed facing=west part=foot");
        set(-7, 1, -4, "red_bed facing=west part=head");
        chest(-7, 1, -1, "citadel_supplies", E);
        chest(6, floor + 1, -4, "citadel_supplies", S);
        mark(0, 1, 1, "workshop_elf", N);
        mark(-2, floor + 1, 3, "workshop_elf", W);
        main(new double[]{0, 9, 8}, new double[]{0, 9, 11}, new double[]{0, 6, 13}, new double[]{0, -14, 14});
        tree(-10, -8, 9);
        tree(9, -11, 7);
    }

    private static boolean behindWall(int x, int z) {
        for (int i = 0; i + 1 < LINE.length; i++) {
            int[] a = LINE[i], b = LINE[i + 1];
            if ((b[0] - a[0]) * (z - a[1]) - (b[1] - a[1]) * (x - a[0]) < 0) return false;
        }
        return true;
    }

    private static final int PARCELS = 5;

    /** With a few parcels under it, and under some of them an angel who has not been put on the shelf yet. */
    private void tree(int cx, int cz, int height) {
        for (int y = 1; y < 4; y++) set(cx, y, cz, POST);
        for (int y = 3; y <= height; y++) {
            double t = (y - 3) / (double) (height - 3), r = (height * 0.33) * (1 - t) * (0.72 + 0.28 * ((y % 4) == 3 ? 1 : 1 - (y % 4) / 4.0)) + 0.6;
            mass(Plan.ROUND, cx, cz, y, y, v -> r, (x, v, z) -> chance(0.16) ? FAIRY : chance(0.09) ? "frostbound:ornament_spruce_leaves" : "spruce_leaves persistent=true");
        }
        set(cx, height + 1, cz, "frostbound:gold_solstice_crystal_block");
        for (int d = 0; d < 4; d++) soft(cx + DX[d], height + 1, cz + DZ[d], FAIRY);
        set(cx, height + 2, cz, "frostbound:gold_solstice_crystal_block");
        int angel = (int) (hash(cx, cz, seed + 7) * 3 * PARCELS);                                          // under every third tree
        for (int i = 0; i < PARCELS; i++) {
            double a = i * 2.4 + 6.28 * hash(cx, cz, seed + 9), d = Math.min(1.6 + height * 0.12 * hash(cz, i, seed + 10), height * 0.33);
            int x = cx + (int) Math.round(Math.cos(a) * d), z = cz + (int) Math.round(Math.sin(a) * d);
            if (open(x, 1, z) && open(x, 2, z) && full(cell(x, 0, z))) set(x, 1, z, i == angel ? angel(hash(cz, cx, seed + 8)) : "frostbound:" + GIFTS[(int) (hash(x, z, seed + 11) * 4)] + "_gift_block filled=false");
        }
    }

    /** Snow on whatever looks up at the sky. */
    private void dust() {
        for (int x = -reach; x <= reach; x++) for (int z = -reach; z <= reach; z++) for (int y = UP - 1; y > -DOWN; y--) {
            int id = cell(x, y, z);
            if (id == 0) continue;
            String s = palette.get(id);
            if (full(id) && !s.equals(SNOW) && !s.contains("glass") && y < UP - 1 && cell(x, y + 1, z) == 0 && noise(x, z, 6, 31) + 0.25 * hash(x, z, y) > 0.55) set(x, y + 1, z, "snow layers=" + (hash(x, z, 9) > 0.7 ? 2 : 1));
            break;
        }
    }
}
