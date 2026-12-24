package dev.frostbound.castle;

/**
 * What a builder of brick houses needs beyond a castle mason: walls with piers and arched windows, tiled gables, tall chimneys, fat copper pipes. Each of these is drawn in a frame of its own
 * and leaves the frame at rest, so that everything else can be written in the coordinates of the finished building: the front looks north, +X is east.
 */
abstract class Masonry extends Canvas {
    protected static final String PANE = "frostbound:candlelit_glass", SKY = "frostbound:frosted_greenhouse_glass", BRICK = "bricks", DARK = "frostbound:chocolate_bricks", SNOW = "snow_block",
            COPPER = "waxed_copper_block", CUT = "waxed_cut_copper", BRASS = "frostbound:brass_block", CHAIN = "iron_chain axis=y", LAMP = "frostbound:star_lantern", HUNG = LAMP + " hanging=true",
            STRINGS = "frostbound:colored_string_lights", LINING = "spruce_planks", LEDGE = "stone_brick_slab type=top";
    /** The drawing shows moving machines as plain blocks, for the offline preview. */
    protected final boolean drawn;

    protected Masonry(long seed, int reach, int down, int up, boolean drawn) {
        super(seed, reach, down, up);
        this.drawn = drawn;
    }

    protected void rest() { frame(0, 0, 0, 0); }

    /** Lays +X along a wall that looks to this side, with the outside at -Z. Returns its length. */
    protected int along(int side, int line, int from, int to) {
        switch (side) {
            case 0 -> frame(from, 0, line, 0);
            case 1 -> frame(line, 0, from, 1);
            case 2 -> frame(to, 0, line, 2);
            default -> frame(line, 0, to, 3);
        }
        return to - from + 1;
    }

    // ---- walls ----

    /**
     * A brick wall between two corners. Piers stand about {@code bay} blocks apart, and every row {@code {sill, height, half width}} puts one arched window between each two of them.
     * A row may name the bays it leaves out after these three.
     */
    protected void wall(int side, int line, int from, int to, int y1, int y2, int bay, int[]... rows) {
        int n = along(side, line, from, to), bays = Math.max(1, (int) Math.round((n - 1) / (double) bay));
        for (int x = 0; x < n; x++) for (int y = y1; y <= y2; y++) set(x, y, 0, y <= y1 + 1 ? DARK : BRICK);
        int[] piers = new int[bays + 1];
        for (int i = 0; i <= bays; i++) {
            int x = piers[i] = (int) Math.round(i * (n - 1) / (double) bays);
            for (int y = y1; y < y2; y++) soft(x, y, -1, y <= y1 + 1 ? DARK : BRICK);
        }
        for (int x = 0; x < n; x++) soft(x, y2, -1, "brick_stairs half=top facing=south");
        for (int[] row : rows) for (int i = 0; i < bays; i++) {
            boolean out = false;
            for (int k = 3; k < row.length; k++) out |= row[k] == i;
            if (!out && piers[i + 1] - piers[i] >= 2 * row[2] + 2) window((piers[i] + piers[i + 1]) / 2, row[0], row[1], row[2]);
        }
        rest();
    }

    /** An arched window in the wall that is being drawn, with a sill of stone. */
    protected void window(int x, int sill, int tall, int half) {
        for (int dx = -half; dx <= half; dx++) {
            for (int y = sill; y < sill + tall; y++) set(x + dx, y, 0, PANE);
            soft(x + dx, sill - 1, -1, LEDGE);
        }
        if (half > 0) {
            set(x - half, sill + tall - 1, 0, "brick_stairs half=top facing=west");
            set(x + half, sill + tall - 1, 0, "brick_stairs half=top facing=east");
        }
        set(x, sill + tall, 0, "polished_granite");
    }

    // ---- roofs ----

    /** A gabled roof over the walls x1..x2, z1..z2, sitting on the row {@code y - 1}. Its ridge runs along Z, or along X. Returns the height of the ridge. */
    protected int gable(boolean ridgeX, int x1, int x2, int z1, int z2, int y, Brush gable) {
        if (ridgeX) {
            frame(0, 0, 0, 1);                  // +X becomes +Z, and +Z becomes -X
            int a = z1, b = z2, c = -x2, d = -x1;
            x1 = a; x2 = b; z1 = c; z2 = d;
        }
        long salt = rng.nextInt(1000);
        int k = 0;
        for (; x1 - 1 + k <= x2 + 1 - k; k++) {
            int l = x1 - 1 + k, r = x2 + 1 - k, h = y + k;
            for (int z = z1 - 1; z <= z2 + 1; z++) {
                boolean rake = z < z1 || z > z2;
                for (int s = 0; s < 2; s++) {
                    int x = s == 0 ? l : r;
                    boolean white = !rake && noise(k * 1.3 + s * 40, z, 3.2, salt) > 0.60;
                    set(x, h, z, l == r ? rake ? "dark_oak_planks" : white ? SNOW : "deepslate_tiles" : white ? SNOW : (rake ? "dark_oak_stairs" : "deepslate_tile_stairs") + " half=bottom facing=" + (s == 0 ? E : W));
                    if (l < r && !rake && l + 1 <= x2) soft(s == 0 ? x + 1 : x - 1, h, z, LINING);
                }
                if (l == r || l + 1 == r) for (int x = l; x <= r; x++) set(x, h + 1, z, rake ? "dark_oak_slab type=bottom" : noise(x, z, 3, salt + 1) > 0.5 ? "snow layers=3" : "deepslate_tile_slab type=bottom");
            }
            for (int z : new int[]{z1, z2}) for (int x = l + 1; x < r; x++) {
                String s = gable.at(x, h, z);
                if (x >= x1 && x <= x2) set(x, h, z, s);
            }
            // inside, under the lining, there is only air
            for (int z = z1 + 1; z < z2; z++) for (int x = l + 2; x <= r - 2; x++) soft(x, h, z, AIR);
        }
        rest();
        return y + k;
    }

    /** Timber and plaster for a gable: posts, a tie beam now and then, and gingerbread between them. */
    protected Brush timbered(int middle, int step) {
        return (x, y, z) -> Math.floorMod(x - middle, step) == 0 ? "dark_oak_log axis=y" : Math.floorMod(y, 5) == 0 ? "dark_oak_log axis=x" : "frostbound:gingerbread_bricks";
    }

    /** Eight-sided, a little thinner toward the top, with a crown, and always smoking or meaning to. */
    protected void chimney(int cx, int cz, double foot, double top, int y1, int y2, boolean lights) {
        mass(Plan.OCTAGON, cx, cz, y1, y2, y -> foot + (top - foot) * (y - y1) / (double) (y2 - y1), (x, y, z) -> y - y1 < 2 || (y2 - y) % 9 == 4 ? DARK : BRICK);
        mass(Plan.OCTAGON, cx, cz, y2 - 1, y2, y -> top + 1, (x, y, z) -> y == y2 ? "polished_granite" : BRICK);
        for (int[] c : ring(Plan.OCTAGON, cx, cz, top + 1)) set(c[0], y2 + 1, c[1], "brick_wall");
        int n = (int) Math.floor(top - 0.5);
        for (int x = -n; x <= n; x++) for (int z = -n; z <= n; z++) if (Plan.OCTAGON.reach(x, z) <= n + 0.2)
            set(cx + x, y2, cz + z, x == 0 && z == 0 ? "campfire lit=true signal_fire=true" : "coal_block");
        set(cx, y2 - 1, cz, "hay_block axis=y");
        if (!lights) return;
        // a string of lights wound round it from bottom to top
        double turns = (y2 - y1) / 9.0;
        for (int i = 0, n2 = (y2 - y1 - 6) * 12; i < n2; i++) {
            double t = i / (double) n2, a = t * turns * 2 * Math.PI, y = y1 + 5 + t * (y2 - y1 - 8), r = foot + (top - foot) * t + 1.0;
            int x = cx + (int) Math.round(Math.cos(a) * r), z = cz + (int) Math.round(Math.sin(a) * r), h = (int) Math.round(y);
            if (!untouched(x, h, z)) continue;
            var arms = new StringBuilder();
            for (int d = 0; d < 4; d++) if (full(cell(x + DX[d], h, z + DZ[d]))) arms.append(' ').append(SIDES[d]).append("=true");
            if (!arms.isEmpty()) set(x, h, z, STRINGS + arms);
        }
    }

    // ---- copper ----

    /** A straight pipe two blocks thick, with a flange every few blocks and at both ends. */
    protected void duct(int x1, int y1, int z1, int x2, int y2, int z2) {
        int dx = Integer.signum(x2 - x1), dy = Integer.signum(y2 - y1), dz = Integer.signum(z2 - z1), n = Math.abs(x2 - x1) + Math.abs(y2 - y1) + Math.abs(z2 - z1);
        for (int i = 0; i <= n; i++) {
            boolean flange = i % 6 == 0 || i == n;
            for (int a = 0; a <= 1; a++) for (int b = 0; b <= 1; b++) {
                int x = x1 + dx * i + (dx == 0 ? a : 0), y = y1 + dy * i + (dy == 0 ? dx == 0 ? b : a : 0), z = z1 + dz * i + (dz == 0 ? b : 0);
                set(x, y, z, flange ? "waxed_cut_copper" : COPPER);
            }
        }
    }

    /** A wheel of clockwork. In the game its hub is all there is; the preview shows it as a plain wheel. */
    protected void gear(int cx, int cy, int cz, int r, String axis, boolean reversed) {
        if (!drawn) {
            set(cx, cy, cz, "frostbound:clockwork_gear axis=" + axis + " size=" + r + " reversed=" + reversed + " brass=true");
            return;
        }
        for (int a = -r - 1; a <= r + 1; a++) for (int b = -r - 1; b <= r + 1; b++) {
            double d = Math.hypot(a, b), angle = Math.toDegrees(Math.atan2(b, a)) + 360;
            boolean tooth = d <= r + 0.9 && d > r - 0.2 && Math.floorMod((int) Math.round(angle), 30) < 15, rim = d <= r && d > r - 1.9,
                    spoke = d <= r && (Math.abs(a) < 1 || Math.abs(b) < 1 || Math.abs(Math.abs(a) - Math.abs(b)) < 1), hub = d < 2.2;
            if (tooth || rim || spoke || hub) soft(cx + (axis.equals("z") ? a : 0), cy + b, cz + (axis.equals("z") ? 0 : a), hub ? BRASS : rim || tooth ? "frostbound:weathered_brass_block" : "stripped_dark_oak_log axis=y");
        }
    }

    /** A round clock on a wall that looks to this side. It stopped at eight minutes to twelve. */
    protected void clock(int side, int line, int middle, int cy, double r) {
        along(side, line, middle, middle);
        double[][] hands = {{-4, r - 2.2}, {-48, r - 0.8}};
        for (int x = (int) -r - 2; x <= r + 2; x++) for (int y = (int) -r - 2; y <= r + 2; y++) {
            double d = Math.hypot(x, y);
            if (d > r + 1.3) continue;
            String s = d > r ? BRASS : "smooth_quartz";
            if (d <= r && d > r - 1 && (x == 0 || y == 0)) s = "black_concrete";
            for (double[] h : hands) {
                double a = Math.toRadians(-h[0]), way = x * Math.sin(a) + y * Math.cos(a), off = Math.abs(x * Math.cos(a) - y * Math.sin(a));
                if (way >= 0 && way <= h[1] && off < 0.6) s = "black_concrete";
            }
            if (x == 0 && y == 0) s = BRASS;
            set(x, cy + y, 0, s);
            if (d <= r) set(x, cy + y, 1, "ochre_froglight axis=y");
        }
        rest();
    }
}
