package dev.frostbound.castle;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * A castle drawn as blocks in memory, with the tools a mason needs: masses, spires, ice shards, beams and chains.
 *
 * <p>It uses no game classes, so {@code tools/castle} can compile it alone and render a whole castle in seconds.
 * Blocks are written as {@code "spruce_log axis=y"}. Coordinates are relative to the castle's centre: +X east,
 * +Z south, and Y 0 is the floor block of the courtyard. {@link #turn} rotates everything that is drawn after it.
 */
public class Canvas {
    public static final int R = 72, DOWN = 24, UP = 103;
    public static final String AIR = "air";
    protected static final String N = "north", E = "east", S = "south", W = "west";
    protected static final String[] SIDES = {N, E, S, W};
    protected static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};

    public record Marker(int x, int y, int z, String name, String facing) {}
    public record Chest(int x, int y, int z, String table) {}
    /** Words on a sign, or a book on a lectern. */
    public record Text(int x, int y, int z, String key) {}
    /** A cogwheel built of blocks. {@code alongX}: its axle lies along X, else along Z. {@code asked} is the size it was meant to have; {@code held}: its axle ends in something solid. */
    public record Wheel(int x, int y, int z, int size, boolean alongX, int asked, boolean held) {}

    /** Picks the block for a cell; null leaves the cell as it is. */
    public interface Brush { String at(int x, int y, int z); }
    public interface Radius { double at(int y); }

    /** Footprints a tower can have. */
    public enum Plan {
        SQUARE, OCTAGON, ROUND;

        public double reach(double dx, double dz) {
            double a = Math.abs(dx), b = Math.abs(dz);
            return switch (this) {
                case SQUARE -> Math.max(a, b);
                case OCTAGON -> Math.max(Math.max(a, b), (a + b) * 0.72);
                case ROUND -> Math.sqrt(a * a + b * b) - 0.35;
            };
        }
    }

    public final List<String> palette = new ArrayList<>(List.of("untouched", AIR));
    public final List<Marker> markers = new ArrayList<>();
    public final List<Chest> chests = new ArrayList<>();
    public final List<Text> signs = new ArrayList<>(), books = new ArrayList<>();
    public final List<Wheel> wheels = new ArrayList<>();
    /** How far this drawing reaches from its centre. Castles use {@link #R}, {@link #DOWN} and {@link #UP}. */
    public final int reach, down, up;
    private final int size, layers;
    /** The ground is clamped between these two heights in every column; the terrain supplies the rest. */
    public final short[] low, high;
    /** Columns where nothing that grew there may stay. */
    public final boolean[] bare;
    /** Block that each column continues with below its lowest drawn cell, down to the terrain. 0 is none. */
    public final short[] leg;
    private final short[] cells;
    private final Map<String, Short> ids = new HashMap<>(Map.of(AIR, (short) 1));
    protected final Random rng;
    /** For draws by place, which leave the order of the others alone. */
    protected final long seed;
    /** What is drawn next is turned this many quarters and then moved to this origin. */
    protected int turn, ox, oy, oz;

    protected Canvas(long seed) { this(seed, R, DOWN, UP); }

    protected Canvas(long seed, int reach, int down, int up) {
        rng = new Random(seed);
        this.seed = seed;
        this.reach = reach;
        this.down = down;
        this.up = up;
        size = 2 * reach + 1;
        layers = down + up + 1;
        low = new short[size * size];
        high = new short[size * size];
        bare = new boolean[size * size];
        leg = new short[size * size];
        cells = new short[size * size * layers];
        Arrays.fill(low, Short.MIN_VALUE);
        Arrays.fill(high, Short.MAX_VALUE);
    }

    // ---- cells ----

    /** Where the column at x, z is in the ground maps. */
    public final int column(int x, int z) { return (x + reach) * size + z + reach; }

    public final boolean inside(int x, int y, int z) {
        return Math.abs(x) <= reach && Math.abs(z) <= reach && y >= -down && y <= up;
    }

    /** Palette index in the castle's final orientation. */
    public int cell(int x, int y, int z) {
        return inside(x, y, z) ? cells[column(x, z) * layers + y + down] : 0;
    }

    private int turnedX(int x, int z) { return ox + switch (turn) { case 1 -> -z; case 2 -> -x; case 3 -> z; default -> x; }; }

    private int turnedZ(int x, int z) { return oz + switch (turn) { case 1 -> x; case 2 -> -z; case 3 -> -x; default -> z; }; }

    /** Moves the origin of what is drawn next. */
    protected void frame(int x, int y, int z, int turn) {
        ox = x;
        oy = y;
        oz = z;
        this.turn = turn;
    }

    protected String get(int x, int y, int z) { return palette.get(cell(turnedX(x, z), y + oy, turnedZ(x, z))); }

    protected boolean untouched(int x, int y, int z) { return cell(turnedX(x, z), y + oy, turnedZ(x, z)) == 0; }

    protected boolean open(int x, int y, int z) { return cell(turnedX(x, z), y + oy, turnedZ(x, z)) < 2; }

    private short id(String spec) {
        Short known = ids.get(spec);
        if (known != null) return known;
        short fresh = (short) palette.size();
        palette.add(spec);
        ids.put(spec, fresh);
        return fresh;
    }

    private static String turned(String spec, int turn) {
        if (turn == 0 || spec.indexOf(' ') < 0) return spec;
        String[] parts = spec.split(" ");
        for (int i = 1; i < parts.length; i++) {
            if (parts[i].startsWith("facing=")) parts[i] = "facing=" + side(parts[i].substring(7), turn);
            else if ((turn & 1) == 1 && parts[i].equals("axis=x")) parts[i] = "axis=z";
            else if ((turn & 1) == 1 && parts[i].equals("axis=z")) parts[i] = "axis=x";
            else if (parts[i].startsWith("rotation=")) parts[i] = "rotation=" + (Integer.parseInt(parts[i].substring(9)) + 4 * turn & 15);
            else if (parts[i].startsWith("shape=")) parts[i] = "shape=" + bent(parts[i].substring(6), turn);
            else for (String arm : SIDES) if (parts[i].startsWith(arm + "=")) {
                parts[i] = side(arm, turn) + parts[i].substring(arm.length());
                break;
            }
        }
        return String.join(" ", parts);
    }

    /** The shape of a rail after it has been turned. The shapes of stairs are the same from every side. */
    private static String bent(String shape, int turn) {
        if (shape.startsWith("ascending_")) return "ascending_" + side(shape.substring(10), turn);
        if (shape.equals("north_south") || shape.equals("east_west")) return (turn & 1) == 0 ? shape : shape.equals("north_south") ? "east_west" : "north_south";
        String[] ends = shape.split("_");
        if (ends.length != 2 || !Arrays.asList(SIDES).contains(ends[0])) return shape;
        String a = side(ends[0], turn), b = side(ends[1], turn);
        return a.equals(N) || a.equals(S) ? a + "_" + b : b + "_" + a;
    }

    protected static String side(String side, int turns) {
        int i = Arrays.asList(SIDES).indexOf(side);
        return i < 0 ? side : SIDES[(i + turns) & 3];
    }

    protected void set(int x, int y, int z, String spec) {
        int px = turnedX(x, z), pz = turnedZ(x, z);
        if (spec != null && inside(px, y + oy, pz)) cells[column(px, pz) * layers + y + oy + down] = id(turned(spec, turn));
    }

    /** Returns a cell to the open air outside the castle. */
    protected void erase(int x, int y, int z) {
        int px = turnedX(x, z), pz = turnedZ(x, z);
        if (inside(px, y + oy, pz)) cells[column(px, pz) * layers + y + oy + down] = 0;
    }

    protected void soft(int x, int y, int z, String spec) { if (open(x, y, z)) set(x, y, z, spec); }

    protected void fill(int x1, int y1, int z1, int x2, int y2, int z2, Brush brush) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++)
            for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++)
                for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) set(x, y, z, brush.at(x, y, z));
    }

    protected void fill(int x1, int y1, int z1, int x2, int y2, int z2, String spec) {
        fill(x1, y1, z1, x2, y2, z2, (x, y, z) -> spec);
    }

    /** The column under this cell continues down to the terrain with the given block. */
    protected void leg(int x, int z, String spec) { leg[column(turnedX(x, z), turnedZ(x, z))] = id(turned(spec, turn)); }

    protected void ground(int x, int z, int lo, int hi) {
        int px = turnedX(x, z), pz = turnedZ(x, z);
        if (!inside(px, 0, pz)) return;
        low[column(px, pz)] = (short) lo;
        high[column(px, pz)] = (short) Math.max(lo, hi);
    }

    protected void bare(int x, int z) {
        int px = turnedX(x, z), pz = turnedZ(x, z);
        if (inside(px, 0, pz)) bare[column(px, pz)] = true;
    }

    protected void mark(int x, int y, int z, String name, String facing) {
        set(x, y, z, AIR);
        markers.add(new Marker(turnedX(x, z), y + oy, turnedZ(x, z), name, side(facing, turn)));
    }

    /** Somebody or something that stands in a cell that is drawn already, like a cart on its rail. */
    protected void stand(int x, int y, int z, String name, String facing) {
        markers.add(new Marker(turnedX(x, z), y + oy, turnedZ(x, z), name, side(facing, turn)));
    }

    protected void chest(int x, int y, int z, String table, String facing) {
        set(x, y, z, "barrel facing=" + facing);
        chests.add(new Chest(turnedX(x, z), y + oy, turnedZ(x, z), table));
    }

    /** A sign on a wall that looks this way. */
    protected void note(int x, int y, int z, String key, String facing) {
        set(x, y, z, "spruce_wall_sign facing=" + facing);
        signs.add(new Text(turnedX(x, z), y + oy, turnedZ(x, z), key));
    }

    /** A sign on a post, turned this many quarters from south. */
    protected void post(int x, int y, int z, String key, int quarters) {
        set(x, y, z, "spruce_sign rotation=" + 4 * (quarters & 3));
        signs.add(new Text(turnedX(x, z), y + oy, turnedZ(x, z), key));
    }

    /** A lectern with one of the books of the lore on it. */
    protected void book(int x, int y, int z, String id, String facing) {
        set(x, y, z, "lectern has_book=true facing=" + facing);
        books.add(new Text(turnedX(x, z), y + oy, turnedZ(x, z), id));
    }

    /** The longest axle a wheel may stand away from a wall. */
    private static final int AXLE = 7;

    /**
     * Builds a cogwheel of blocks round an axle that lies along {@code axis}. Nothing is built into anything: if a wheel of this size would cut into what stands there, the next smaller one is
     * taken, and none at all when even the smallest has no room. The axle goes on to the nearest wall or post, on both sides where there is one. Returns the wheel's size.
     */
    protected int cogwheel(int cx, int cy, int cz, int most, String axis, String metal, String wood) {
        boolean alongX = axis.equals("x"), held = false;
        int size = Cogwheel.fitting(most);
        for (; size > 0; size = Cogwheel.smaller(size)) {
            boolean[] room = {true};
            Cogwheel.draw(size, (a, b, part) -> room[0] &= a == 0 && b == 0 || open(alongX ? cx : cx + a, cy + b, alongX ? cz + a : cz));
            if (room[0]) break;
        }
        if (size > 0) {
            Cogwheel.draw(size, (a, b, part) -> set(alongX ? cx : cx + a, cy + b, alongX ? cz + a : cz, switch (part) {
                case HUB -> "frostbound:brass_block";
                case SPOKE -> wood + " axis=" + (a == 0 ? "y" : alongX ? "z" : "x");
                default -> metal;
            }));
            for (int s = -1; s <= 1; s += 2) {
                int n = 1;
                while (n <= AXLE && open(alongX ? cx + s * n : cx, cy, alongX ? cz : cz + s * n)) n++;
                if (n > AXLE || !full(cell(turnedX(alongX ? cx + s * n : cx, alongX ? cz : cz + s * n), cy + oy, turnedZ(alongX ? cx + s * n : cx, alongX ? cz : cz + s * n)))) continue;
                held = true;
                for (int i = 1; i < n; i++) set(alongX ? cx + s * i : cx, cy, alongX ? cz : cz + s * i, wood + " axis=" + axis);
            }
        }
        wheels.add(new Wheel(turnedX(cx, cz), cy + oy, turnedZ(cx, cz), size, alongX == ((turn & 1) == 0), most, held));
        return size;
    }

    /** Two frames of beams, one on each side of a wheel to come, for its axle to rest on. They stand on whatever is below, with their legs a little apart. */
    protected void trestle(int cx, int cy, int cz, String axis, String beam) {
        boolean alongX = axis.equals("x");
        for (int s = -2; s <= 2; s += 4) {
            int x = alongX ? cx + s : cx, z = alongX ? cz : cz + s;
            for (int leg = -1; leg <= 1; leg += 2) for (int k = 1; k < 40; k++) {
                int lx = alongX ? x : x + leg * (k / 3), lz = alongX ? z + leg * (k / 3) : z;
                if (!open(lx, cy - k, lz) && !get(lx, cy - k, lz).startsWith(beam)) break;
                set(lx, cy - k, lz, beam + " axis=y");
            }
            set(x, cy, z, "frostbound:brass_block");
        }
    }

    // ---- chance ----

    protected int between(int a, int b) { return a + rng.nextInt(b - a + 1); }

    protected boolean chance(double p) { return rng.nextDouble() < p; }

    protected String pick(String... options) { return options[rng.nextInt(options.length)]; }

    /** Smooth noise in 0..1 with features about {@code scale} blocks wide. */
    protected static double noise(double x, double z, double scale, long salt) {
        double u = x / scale, v = z / scale;
        int i = (int) Math.floor(u), j = (int) Math.floor(v);
        double a = u - i, b = v - j;
        a = a * a * (3 - 2 * a);
        b = b * b * (3 - 2 * b);
        return (hash(i, j, salt) * (1 - a) + hash(i + 1, j, salt) * a) * (1 - b)
                + (hash(i, j + 1, salt) * (1 - a) + hash(i + 1, j + 1, salt) * a) * b;
    }

    /** Somebody's porcelain angel, turned any way at all: {@code turn} from 0 to 1. */
    protected static String angel(double turn) { return "frostbound:porcelain_angel rotation=" + (int) (turn * 16); }

    protected static double hash(int x, int z, long salt) {
        long h = (x * 341873128712L + z * 132897987541L + salt * 42317861L) * 0x9E3779B97F4A7C15L;
        h = (h ^ (h >>> 29)) * 0xBF58476D1CE4E5B9L;
        return ((h ^ (h >>> 32)) & 0xFFFFFFL) / (double) 0x1000000;
    }

    // ---- masses ----

    /** A solid body whose radius may change with height. */
    protected void mass(Plan plan, double cx, double cz, int y1, int y2, Radius radius, Brush brush) {
        for (int y = y1; y <= y2; y++) {
            double r = radius.at(y);
            if (r < 0) continue;
            for (int x = (int) Math.floor(cx - r); x <= Math.ceil(cx + r); x++)
                for (int z = (int) Math.floor(cz - r); z <= Math.ceil(cz + r); z++)
                    if (plan.reach(x - cx, z - cz) <= r) set(x, y, z, brush.at(x, y, z));
        }
    }

    /** The outermost cells of one layer. */
    protected List<int[]> ring(Plan plan, int cx, int cz, double r) {
        var cells = new ArrayList<int[]>();
        int n = (int) Math.ceil(r);
        for (int x = -n; x <= n; x++) for (int z = -n; z <= n; z++) {
            if (plan.reach(x, z) > r) continue;
            boolean edge = false;
            for (int d = 0; d < 4; d++) edge |= plan.reach(x + DX[d], z + DZ[d]) > r;
            if (edge) cells.add(new int[]{cx + x, cz + z});
        }
        cells.sort((a, b) -> Double.compare(Math.atan2(a[1] - cz, a[0] - cx), Math.atan2(b[1] - cz, b[0] - cx)));
        return cells;
    }

    /** A pointed roof. {@code flare} above 1 sweeps the eaves out and draws the tip into a needle. */
    protected void spire(Plan plan, double cx, double cz, double r, int y, int height, double flare, Brush brush) {
        mass(plan, cx, cz, y, y + height, v -> r * Math.pow(1 - (v - y) / (double) (height + 1), flare), brush);
    }

    /** A leaning crystal with flat facets, thickest a little above its root. */
    protected void shard(double x0, double y0, double z0, double x1, double y1, double z1, double r, Brush core, Brush skin) {
        double ax = x1 - x0, ay = y1 - y0, az = z1 - z0, length = Math.sqrt(ax * ax + ay * ay + az * az);
        ax /= length; ay /= length; az /= length;
        // Two axes across the crystal.
        double ux = ay, uy = -ax, uz = 0, m = Math.sqrt(ux * ux + uy * uy);
        if (m < 1e-6) { ux = 1; uy = 0; } else { ux /= m; uy /= m; }
        double vx = ay * uz - az * uy, vy = az * ux - ax * uz, vz = ax * uy - ay * ux;
        int sides = 5 + rng.nextInt(2);
        double facet = 2 * Math.PI / sides, phase = rng.nextDouble() * facet;
        for (int x = (int) Math.floor(Math.min(x0, x1) - r); x <= Math.max(x0, x1) + r; x++)
            for (int y = (int) Math.floor(Math.min(y0, y1) - r); y <= Math.max(y0, y1) + r; y++)
                for (int z = (int) Math.floor(Math.min(z0, z1) - r); z <= Math.max(z0, z1) + r; z++) {
                    double px = x - x0, py = y - y0, pz = z - z0, t = (px * ax + py * ay + pz * az) / length;
                    if (t < 0 || t > 1) continue;
                    double u = px * ux + py * uy + pz * uz, v = px * vx + py * vy + pz * vz, d = Math.hypot(u, v);
                    double angle = Math.floorMod((long) ((Math.atan2(v, u) + phase + 7) * 1e6), (long) (facet * 1e6)) / 1e6;
                    double flat = d * Math.cos(angle - facet / 2);
                    double here = r * (t < 0.18 ? 0.8 + t * 1.1 : Math.pow((1 - t) / 0.82, 0.8));
                    if (flat <= Math.max(here, 0.55)) set(x, y, z, (flat < here - 1.3 ? core : skin).at(x, y, z));
                }
    }

    /** A thick line, for horns, ribs and ropes. Radius runs from r0 to r1. */
    protected void tube(double[] a, double[] b, double r0, double r1, Brush brush) {
        double length = Math.sqrt(Math.pow(b[0] - a[0], 2) + Math.pow(b[1] - a[1], 2) + Math.pow(b[2] - a[2], 2));
        int steps = Math.max(1, (int) (length * 2));
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps, r = r0 + (r1 - r0) * t;
            double x = a[0] + (b[0] - a[0]) * t, y = a[1] + (b[1] - a[1]) * t, z = a[2] + (b[2] - a[2]) * t;
            int n = (int) Math.ceil(r);
            for (int i1 = -n; i1 <= n; i1++) for (int j = -n; j <= n; j++) for (int k = -n; k <= n; k++) {
                int bx = (int) Math.round(x) + i1, by = (int) Math.round(y) + j, bz = (int) Math.round(z) + k;
                if (Math.hypot(Math.hypot(bx - x, by - y), bz - z) <= Math.max(r, 0.87)) set(bx, by, bz, brush.at(bx, by, bz));
            }
        }
    }

    /** A tube through several points, smoothed. */
    protected void curve(double r0, double r1, Brush brush, double[]... points) {
        int n = 10;
        double[] last = points[0];
        int total = (points.length - 1) * n;
        for (int i = 1; i <= total; i++) {
            int s = Math.min((i - 1) / n, points.length - 2);
            double t = (i - s * n) / (double) n;
            double[] p0 = points[Math.max(0, s - 1)], p1 = points[s], p2 = points[s + 1], p3 = points[Math.min(points.length - 1, s + 2)];
            double[] next = new double[3];
            for (int k = 0; k < 3; k++) next[k] = 0.5 * (2 * p1[k] + (p2[k] - p0[k]) * t
                    + (2 * p0[k] - 5 * p1[k] + 4 * p2[k] - p3[k]) * t * t + (3 * p1[k] - p0[k] - 3 * p2[k] + p3[k]) * t * t * t);
            tube(last, next, r0 + (r1 - r0) * (i - 1) / total, r0 + (r1 - r0) * i / total, brush);
            last = next;
        }
    }

    // ---- trim ----

    /** An ice spike standing on the cell below: a solid root when it is tall, then a natural icicle. */
    protected void spike(int x, int y, int z, int height) {
        int root = Math.max(0, height - 2);
        for (int i = 0; i < height; i++) soft(x, y + i, z, i < root ? (i == 0 ? "blue_ice" : "packed_ice") : "icicle vertical_direction=up");
    }

    /** Iron plate bolted flat on the outside of a post. */
    protected void plate(int x, int y, int z, int side) {
        int px = x + DX[side], pz = z + DZ[side];
        if (open(px, y, pz)) set(px, y, pz, "iron_trapdoor facing=" + SIDES[side] + " half=bottom open=true");
    }

    /** A chain that sags between two points and steps along the grid, like the ones on a siege tower. Things hang from it only where a link points down. */
    protected void chain(int x1, int y1, int z1, int x2, int y2, int z2, double sag, Brush pendant) {
        int steps = Math.abs(x2 - x1) + Math.abs(z2 - z1);
        if (steps == 0) return;
        int x = x1, z = z1, y = y1, hooks = 0;
        for (int i = 1; i <= steps; i++) {
            double t = i / (double) steps;
            boolean alongX = Math.abs(x + Integer.signum(x2 - x) - (x1 + (x2 - x1) * t)) + Math.abs(z - (z1 + (z2 - z1) * t))
                    < Math.abs(x - (x1 + (x2 - x1) * t)) + Math.abs(z + Integer.signum(z2 - z) - (z1 + (z2 - z1) * t));
            if (x == x2) alongX = false;
            if (z == z2) alongX = true;
            if (alongX) x += Integer.signum(x2 - x); else z += Integer.signum(z2 - z);
            int next = (int) Math.round(y1 + (y2 - y1) * t - sag * 4 * t * (1 - t));
            int low = Math.min(y, next), high = Math.max(y, next);
            for (int h = low; h <= high; h++) soft(x, h, z, "iron_chain axis=" + (h < high ? "y" : alongX ? "x" : "z"));
            y = next;
            if (pendant != null && low < high && i < steps - 1 && hooks++ % 2 == 0) {
                String hung = pendant.at(x, y, z);
                if (hung == null) continue;
                int length = hung.startsWith("icicle") ? 0 : between(1, 3);
                for (int k = 1; k <= length; k++) soft(x, low - k, z, "iron_chain axis=y");
                for (int k = 1; k <= (length == 0 ? 2 : 1); k++)                                             // unless the chain went through something here
                    if (get(x, low - length - k + 1, z).startsWith(k == 1 ? "iron_chain" : hung)) soft(x, low - length - k, z, hung);
            }
        }
    }

    // ---- finishing ----

    /** Icicles under every ledge that is open to the sky side of the castle. */
    protected void drips(double density) {
        frame(0, 0, 0, 0);
        for (int x = -reach; x <= reach; x++) for (int z = -reach; z <= reach; z++) for (int y = up - 1; y > -6; y--) {
            if (cell(x, y, z) != 0 || !full(cell(x, y + 1, z)) || rng.nextDouble() > density * (0.3 + 1.4 * noise(x, z, 4, 77))) continue;
            int room = 0;
            while (room < 6 && cell(x, y - room, z) == 0) room++;
            for (int k = 0, n = Math.min(room - 3, between(1, 3)); k < n; k++) set(x, y - k, z, "icicle vertical_direction=down");
        }
    }

    /**
     * Strings of lights along the eaves, gables and parapets that look out into the open, hung at their outer edge.
     * They need some height under them and company beside them, so that steps in a slope and odd corners stay bare.
     * An upside-down stair has nothing to hold on to at its outer edge, so there they run along the wall below it.
     */
    protected void strings(String lights, int from, String... ledges) {
        frame(0, 0, 0, 0);
        var hung = new java.util.LinkedHashMap<Integer, String>();
        for (int y = from; y < up; y++) for (int x = 2 - reach; x <= reach - 2; x++) for (int z = 2 - reach; z <= reach - 2; z++) {
            if (cell(x, y, z) != 0 || cell(x, y - 1, z) != 0 || cell(x, y - 2, z) != 0 || cell(x, y - 3, z) != 0) continue;
            String ledge = palette.get(cell(x, y + 1, z));
            if (java.util.Arrays.stream(ledges).noneMatch(ledge::contains)) continue;
            var spec = new StringBuilder();
            boolean thin = ledge.contains("half=top") || ledge.contains("type=top");
            for (int d = 0; d < 4; d++) {
                boolean edge = cell(x + DX[d], y, z + DZ[d]) == 0 && cell(x + DX[d], y + 1, z + DZ[d]) == 0 && cell(x + 2 * DX[d], y, z + 2 * DZ[d]) == 0;
                boolean wall = full(cell(x - DX[d], y, z - DZ[d]));
                if (edge && (wall || !thin && full(cell(x - 2 * DX[d], y, z - 2 * DZ[d])))) spec.append(' ').append(SIDES[thin ? d ^ 2 : d]).append("=true");
            }
            if (!spec.isEmpty()) hung.put(column(x, z) * layers + y, lights + spec);
        }
        var seen = new java.util.HashSet<Integer>();
        for (int start : hung.keySet()) {
            if (!seen.add(start)) continue;
            var row = new java.util.ArrayList<>(java.util.List.of(start));
            for (int i = 0; i < row.size(); i++) for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) for (int dy = -2; dy <= 2; dy++) {
                int next = row.get(i) + (column(dx, dz) - column(0, 0)) * layers + dy;
                if (hung.containsKey(next) && seen.add(next)) row.add(next);
            }
            if (row.size() >= 4) for (int c : row) cells[c + down] = id(hung.get(c));
        }
    }

    protected boolean full(int id) {
        if (id < 2) return false;
        String s = palette.get(id);
        int space = s.indexOf(' ');
        String name = space < 0 ? s : s.substring(0, space);
        if (name.equals("light")) return false;
        for (String thin : THIN) if (name.endsWith(thin)) return false;
        return true;
    }

    private static final String[] THIN = {"_fence", "_wall", "_bars", "_pane", "_hide_slab", "hanging_hide", "_net", "porcelain_angel", "_headstone", "stocking", "water", "_chain", "icicle", "_trapdoor", "_slab", "_stairs", "lantern",
            "campfire", "ladder", "lever", "_skull", "_bed", "snow", "_carpet", "cobweb", "_door", "torch", "_crystal", "pointed_dripstone",
            "_fence_gate", "anvil", "_button", "_rod", "string_lights", "rail", "_railing", "_sign", "lectern", "_lollipop", "_tuft", "_sprout", "_cluster", "telescope", "_garland", "_leaves", "frost_lance", "_mugs", "_plate", "hot_cocoa", "_banner"};
    private static final String PIPE = "frostbound:glass_fluid_pipe", FITTING = "frostbound:copper_p";

    private boolean piped(int id) { return palette.get(id).startsWith(PIPE) || palette.get(id).startsWith(FITTING); }

    /** Takes away the shreds of this stuff that touch nothing but more of it, from the height {@code low} upwards. */
    protected void shreds(int low, String... stuff) {
        List<String> kinds = List.of(stuff);
        var seen = new java.util.HashSet<List<Integer>>();
        for (int x = -reach; x <= reach; x++) for (int z = -reach; z <= reach; z++) for (int y = low; y <= up; y++) {
            if (!kinds.contains(palette.get(cell(x, y, z))) || !seen.add(List.of(x, y, z))) continue;
            var rag = new ArrayList<>(List.of(List.of(x, y, z)));
            boolean held = false;
            for (int i = 0; i < rag.size(); i++) for (int d = 0; d < 6; d++) {
                List<Integer> at = rag.get(i), to = List.of(at.get(0) + (d < 4 ? DX[d] : 0), at.get(1) + (d == 4 ? 1 : d == 5 ? -1 : 0), at.get(2) + (d < 4 ? DZ[d] : 0));
                int there = cell(to.get(0), to.get(1), to.get(2));
                if (to.get(1) >= low && kinds.contains(palette.get(there))) {
                    if (seen.add(to)) rag.add(to);
                } else held |= there > 1;
            }
            if (held) continue;
            frame(0, 0, 0, 0);
            for (List<Integer> at : rag) set(at.get(0), at.get(1), at.get(2), AIR);
        }
    }

    /** Works out what depends on neighbours: fence and wall arms, bars, pipes, and the taper of icicles. */
    protected void finish() {
        frame(0, 0, 0, 0);
        for (int x = -reach; x <= reach; x++) for (int z = -reach; z <= reach; z++) for (int y = -down; y <= up; y++) {
            int id = cell(x, y, z);
            if (id < 2) continue;
            String spec = palette.get(id);
            if (spec.startsWith("icicle") || spec.startsWith("pointed_dripstone")) {
                if (spec.contains("thickness")) continue;
                int step = spec.endsWith("up") ? 1 : -1, toTip = 0, toRoot = 0;
                String kind = spec.substring(0, 6);
                while (palette.get(cell(x, y + step * (toTip + 1), z)).startsWith(kind)) toTip++;
                while (palette.get(cell(x, y - step * (toRoot + 1), z)).startsWith(kind)) toRoot++;
                String thickness = toTip == 0 ? "tip" : toTip == 1 ? "frustum" : toRoot == 0 ? "base" : "middle";
                set(x, y, z, spec + " thickness=" + thickness + (toRoot == 0 && kind.equals("icicle") ? " attached=true" : ""));
            } else if (spec.startsWith(PIPE)) {
                var arms = new StringBuilder(spec);
                for (int d = 0; d < 4; d++) if (piped(cell(x + DX[d], y, z + DZ[d]))) arms.append(' ').append(SIDES[d]).append("=true");
                if (piped(cell(x, y + 1, z))) arms.append(" up=true");
                if (piped(cell(x, y - 1, z))) arms.append(" down=true");
                set(x, y, z, arms.toString());
            } else if (spec.endsWith("_fence") || spec.endsWith("_railing") || spec.endsWith("_bars") || spec.endsWith("_wall") || spec.endsWith("_pane")) {
                var arms = new StringBuilder(spec);
                boolean wall = spec.endsWith("_wall");
                int count = 0, mask = 0;
                for (int d = 0; d < 4; d++) {
                    String next = palette.get(cell(x + DX[d], y, z + DZ[d]));
                    boolean joined = full(cell(x + DX[d], y, z + DZ[d])) || next.startsWith(spec)
                            || !spec.endsWith("_fence") && !spec.endsWith("_railing") && (next.contains("_bars") || next.contains("_wall"));
                    if (!joined) continue;
                    arms.append(' ').append(SIDES[d]).append(wall ? "=low" : "=true");
                    mask |= 1 << d;
                    count++;
                }
                if (wall && (mask == 5 || mask == 10) && count == 2 && cell(x, y + 1, z) < 2) arms.append(" up=false");
                set(x, y, z, arms.toString());
            }
        }
    }
}
