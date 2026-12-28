package dev.frostbound.castle;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * One island of Santa's Cloud Realm: a bowl of cloud with a snowy garden on it, and whatever the elves put up there.
 *
 * <p>Y 0 is the top layer of the cloud, so people stand at Y 1. The garden rises from it in terraces of earth and snow.
 * Paths come first, then everything else finds its own free place, biggest first.
 */
public final class CloudIsland extends Canvas {
    public enum Kind { ARRIVAL, APPROACH, COTTAGE, HAMLET, GROVE, CANDY, POND, TOWER, SKERRY, PORCH }

    /** Where a bridge ties up: the side it leaves by (north, east, south, west) and how far from the middle of that side. */
    public record Quay(int side, int off) {}

    private static final String POST = "spruce_log axis=y", DARK = "stripped_dark_oak_log axis=y", ICING = "frostbound:white_icing_block",
            PANE = "frostbound:candlelit_glass", LAMP = "frostbound:star_lantern", HUNG = LAMP + " hanging=true", CLOUD = "frostbound:cloud_block",
            RED = "frostbound:red_candy_block", WHITE = "frostbound:white_candy_block", LEAVES = "spruce_leaves persistent=true";
    private static final String[] STONES = {"cobblestone", "stone_bricks", "andesite", "cobblestone", "stone_bricks", "tuff_bricks"};
    private static final String[] PATH = {"frostbound:gingerbread_stone", "packed_mud", "mud_bricks", "frostbound:gingerbread_stone", "packed_mud", "coarse_dirt"};

    private final int radius;
    private final long salt;
    private final boolean[] taken = new boolean[size()], path = new boolean[size()];
    /** Height of the garden over the cloud, or -1 beyond the rim. */
    private final int[] lift = new int[size()];
    /** Ground in front of a door under a lintel, where nobody could jump up a terrace. */
    private final boolean[] flat = new boolean[size()];
    private final Brush stones = (x, y, z) -> STONES[rng.nextInt(STONES.length)];

    public CloudIsland(Kind kind, int radius, long seed, List<Quay> quays) {
        super(seed, radius + 5, Math.min(30, radius + 6), 34);
        this.radius = radius;
        salt = seed & 0xFFFFF;
        cloud();
        paths(kind, quays);
        var works = new ArrayList<Runnable>();
        switch (kind) {
            case ARRIVAL -> {
                claim(0, -5, 5);
                arch(8);
                works.add(house(4, 9));
                works.add(firs(4));
            }
            case APPROACH -> {
                for (int s : new int[]{-1, 1}) works.add(cane(s * 9, 8, 13, 5, s < 0 ? 1 : 3));
                for (int s : new int[]{-1, 1}) {
                    int half = s > 0 ? 3 : 2;
                    claim(s * 11, -4, half + 1);
                    works.add(() -> parcel(s * 11, -4, half));
                    for (int z = -14; z <= 16; z++) claim(s * 6, z, 1);      // the castle stays in sight from the road
                }
                works.add(firs(5));
                for (int s : new int[]{-1, 1}) for (int z : new int[]{0, 7, 14}) works.add(() -> lamp(s * 4, z));
                for (int x = 3; x <= reach; x++) for (int z = 0; z <= 6; z++) if (inside(x, 0, z)) flat[column(x, z)] = taken[column(x, z)] = true;       // the halt of the Sky-Rail
            }
            case PORCH -> {
                for (int z = 0; z <= radius; z++) claim(1, z, 3);                 // one sees the Works from everywhere on the way to the bridge
                for (int s : new int[]{-1, 1}) works.add(() -> head(1 + 3 * s, shore(radius, 1) - 1));
                works.add(() -> board(1, 7));
                works.add(house(3, 7));
                works.add(crane());
                works.add(firs(5, 0));                                            // low ones: nothing here may stand before the Works
            }
            case COTTAGE -> {
                works.add(house(between(4, 5), between(8, 10)));
                if (radius > 20 && chance(0.6)) works.add(shed());
                works.add(canes(1));
                works.add(firs(between(2, 4)));
            }
            case HAMLET -> {
                works.add(house(4, 8));
                works.add(house(3, 7));
                if (radius > 21) works.add(house(3, 6));
                works.add(firs(2));
                works.add(canes(1));
            }
            case GROVE -> {
                works.add(() -> greatTree(0, 0, 21));
                works.add(firs(between(6, 9)));
            }
            case CANDY -> {
                works.add(canes(between(3, 5)));
                works.add(lollipops(between(3, 5)));
                works.add(firs(1));
            }
            case POND -> {
                works.add(pond());
                works.add(shed());
                works.add(firs(between(3, 5)));
            }
            case TOWER -> {
                works.add(tower());
                works.add(firs(between(2, 4)));
            }
            case SKERRY -> {
                if (chance(0.6)) works.add(firs(radius > 8 ? 2 : 1));
                else if (chance(0.6)) works.add(canes(1));
            }
        }
        garden();
        for (var work : works) {
            work.run();
            frame(0, 0, 0, 0);
        }
        clutter(kind);
        steps();
        lanterns();
        dust();
        finish();
    }

    private int size() { return (2 * reach + 1) * (2 * reach + 1); }

    /** How far the walkable cloud reaches along a line that passes the middle at this distance. */
    public static int shore(int radius, int off) { return (int) Math.sqrt(0.86 * radius * 0.86 * radius - off * off); }

    // ---- the cloud itself ----

    private void cloud() {
        int puffs = 4 + radius / 5;
        var lobes = new ArrayList<double[]>();
        double phase = rng.nextDouble() * 7;
        for (int i = 0; i < puffs; i++) {
            double a = phase + 2 * Math.PI * (i + rng.nextDouble() * 0.5) / puffs, r = radius * (0.26 + 0.14 * rng.nextDouble()), d = radius * 0.86 - r;
            lobes.add(new double[]{Math.cos(a) * d, -r * (0.5 + 0.5 * rng.nextDouble()), Math.sin(a) * d, r});
        }
        double depth = Math.min(down - 3, radius * (0.72 + 0.2 * rng.nextDouble())), tilt = rng.nextDouble() * 7;
        for (int x = -reach; x <= reach; x++) for (int z = -reach; z <= reach; z++) {
            lift[column(x, z)] = -1;
            double wobble = 0.94 + 0.12 * noise(x, z, 7, salt), d = Math.hypot(x, z) / (radius * wobble);
            // The keel hangs a little off the middle, so no two bowls are alike.
            double keel = Math.hypot(x - Math.cos(tilt) * radius * 0.2, z - Math.sin(tilt) * radius * 0.2) / radius;
            for (int y = 0; y > -down; y--) {
                double lump = 0.22 * (noise(x + y * 1.7, z - y * 1.3, 4.5, salt + 5) - 0.5), t = -y / depth;
                boolean in = Math.pow(Math.max(d, y < -4 ? keel : 0), 2) + Math.pow(t, 1.05) + lump < 1 && d < 1;
                if (!in && d < 1.04) for (double[] p : lobes) in |= Math.hypot(Math.hypot(x - p[0], y - p[1]), z - p[2]) < p[3] * (1 + lump);
                if (!in) continue;
                set(x, y, z, CLOUD);
                if (y == 0) lift[column(x, z)] = 0;
            }
        }
        // Nothing may hang loose, and the top must be whole.
        for (int x = -reach; x <= reach; x++) for (int z = -reach; z <= reach; z++) {
            boolean floating = false;
            for (int y = 0; y > -down; y--) {
                if (cell(x, y, z) == 0) floating = y == 0 || floating;
                else if (floating) { erase(x, y, z); if (y == 0) lift[column(x, z)] = -1; }
            }
        }
    }

    /** Lanterns on long chains under the rim. */
    private void lanterns() {
        int n = 3 + radius / 4;
        for (int i = 0; i < n; i++) {
            double a = 2 * Math.PI * (i + rng.nextDouble() * 0.7) / n, d = radius * (0.55 + 0.33 * rng.nextDouble());
            int x = (int) Math.round(Math.cos(a) * d), z = (int) Math.round(Math.sin(a) * d), y = 0;
            while (y > -down && cell(x, y, z) != 0) y--;
            if (y == 0) continue;
            int length = between(2, 5);
            for (int k = 0; k < length; k++) set(x, y - k, z, "iron_chain axis=y");
            set(x, y - length, z, HUNG);
        }
    }

    // ---- ground ----

    private int height(int x, int z) { return inside(x, 0, z) ? lift[column(x, z)] : -1; }

    private void claim(int cx, int cz, int half) {
        for (int x = cx - half; x <= cx + half; x++) for (int z = cz - half; z <= cz + half; z++) if (inside(x, 0, z)) taken[column(x, z)] = true;
    }

    /** A free square with its middle on solid cloud, or null when the island is full. */
    private int[] spot(int half, double near, double far) {
        for (int i = 0; i < 90; i++) {
            double a = rng.nextDouble() * 2 * Math.PI, d = radius * (near + (far - near) * Math.sqrt(rng.nextDouble()));
            int cx = (int) Math.round(Math.cos(a) * d), cz = (int) Math.round(Math.sin(a) * d);
            if (fits(cx, cz, half)) {
                claim(cx, cz, half);
                return new int[]{cx, cz};
            }
        }
        return null;
    }

    private boolean fits(int cx, int cz, int half) {
        for (int x = cx - half; x <= cx + half; x++) for (int z = cz - half; z <= cz + half; z++)
            if (height(x, z) < 0 || taken[column(x, z)]) return false;
        return true;
    }

    private void paths(Kind kind, List<Quay> quays) {
        double plaza = switch (kind) { case ARRIVAL, PORCH -> 4.6; case GROVE -> 6.5; case SKERRY -> 0; case APPROACH -> 3.5; default -> 2.6; };
        for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) if (Math.hypot(x, z) < plaza) trodden(x, z);
        for (Quay q : quays) {
            int from = shore(radius, q.off);
            for (int i = 0; i <= from + 1; i++) {
                double t = Math.min(1, i / (double) Math.max(1, from - 4)), ease = t * t * (3 - 2 * t);
                double side = q.off * ease + 1.6 * (noise(i, q.side * 9, 5, salt + 2) - 0.5) * 4 * ease * (1 - ease);
                int half = kind == Kind.APPROACH && q.side == 2 ? 2 : 1;
                for (int w = -half; w <= half; w++) {
                    int s = (int) Math.round(side) + w;
                    trodden(DX[q.side] * i + (DX[q.side] == 0 ? s : 0), DZ[q.side] * i + (DZ[q.side] == 0 ? s : 0));
                }
            }
        }
    }

    private void trodden(int x, int z) {
        if (height(x, z) < 0) return;
        path[column(x, z)] = taken[column(x, z)] = true;
        if (chance(0.86)) set(x, 0, z, PATH[rng.nextInt(PATH.length)]);
    }

    /** Terraces of earth under snow, wherever nobody walks. */
    private void garden() {
        for (int x = -reach; x <= reach; x++) for (int z = -reach; z <= reach; z++) {
            int i = column(x, z);
            if (lift[i] < 0 || path[i] || flat[i]) continue;
            double away = 9;
            for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++)
                if (inside(x + dx, 0, z + dz) && path[column(x + dx, z + dz)]) away = Math.min(away, Math.hypot(dx, dz));
            double hill = noise(x, z, 9, salt + 3) + 0.75 * (1 - Math.hypot(x, z) / radius) + Math.min(0, away - 3) * 0.2;
            lift[i] = Math.max(lift[i], hill > 1.12 ? 2 : hill > 0.62 ? 1 : 0);
        }
        for (int x = -reach; x <= reach; x++) for (int z = -reach; z <= reach; z++) {
            int top = lift[column(x, z)];
            for (int y = 1; y <= top; y++) set(x, y, z, y == top ? "grass_block snowy=true" : "dirt");
            if (top > 0) set(x, 0, z, "dirt");
        }
    }

    /** Raises or lowers the garden inside a square to one height. */
    private void level(int cx, int cz, int half, int to) {
        for (int x = cx - half; x <= cx + half; x++) for (int z = cz - half; z <= cz + half; z++) if (height(x, z) >= 0) lift[column(x, z)] = to;
    }

    /** Half steps where a path meets a terrace. */
    private void steps() {
        for (int x = -reach + 1; x < reach; x++) for (int z = -reach + 1; z < reach; z++) {
            if (height(x, z) != 0 || !path[column(x, z)] || cell(x, 1, z) != 0) continue;
            for (int d = 0; d < 4; d++) if (path[column(x + DX[d], z + DZ[d])] && height(x + DX[d], z + DZ[d]) == 1) {
                set(x, 1, z, "spruce_slab type=bottom");
                break;
            }
        }
    }

    // ---- houses ----

    /**
     * Finds a place for a house of this half width and depth and turns its door to the middle of the island.
     * Its yard is claimed now, so the terraces grow around it; it is built later.
     */
    private Runnable house(int half, int deep) {
        int yard = Math.max(half + 2, deep / 2 + 2);
        int[] at = spot(yard, 0.35, 0.78);
        if (at == null) return () -> {};
        int turn = Math.abs(at[0]) > Math.abs(at[1]) ? at[0] > 0 ? 1 : 3 : at[1] > 0 ? 2 : 0;       // the door looks south before turning
        level(at[0], at[1], yard - 1, 1);
        int out = deep / 2 + 1, dx = new int[]{0, -1, 0, 1}[turn], dz = new int[]{1, 0, -1, 0}[turn];
        double x = at[0] + dx * out, z = at[1] + dz * out;
        for (int i = 0; i < 40 && Math.hypot(x, z) > 1.5; i++) {
            for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) {
                int px = (int) Math.floor(x) + a, pz = (int) Math.floor(z) + b;
                int was = height(px, pz);
                trodden(px, pz);
                if (was > 0) lift[column(px, pz)] = 1;
            }
            double d = Math.hypot(x, z);
            x -= (i < 3 ? -dx * 1.0 : x / d);
            z -= (i < 3 ? -dz * 1.0 : z / d);
        }
        return () -> {
            frame(at[0] + dx * (deep / 2), 1, at[1] + dz * (deep / 2), turn);
            cottage(half, deep);
        };
    }

    /** A gingerbread house. The door is in the middle of the front wall, at z 0, and looks south; the floor is Y 0. */
    private void cottage(int half, int deep) {
        int walls = between(3, 4), chimney = chance(0.5) ? 1 : -1;
        String plank = pick("dark_oak_planks", "spruce_planks", "frostbound:chocolate_bricks"), body = pick("frostbound:gingerbread_bricks", "bricks", "frostbound:gingerbread_stone", "mud_bricks");
        boolean timbered = chance(0.5);
        Brush wall = (x, y, z) -> body;
        Brush tile = (x, y, z) -> noise(x * 1.3 + y, z, 4, salt + half) > 0.68 ? "snow_block" : plank;
        for (int x = -half; x <= half; x++) for (int z = -deep; z <= 0; z++) {
            boolean edge = Math.abs(x) == half || z == 0 || z == -deep;
            set(x, 0, z, edge ? STONES[rng.nextInt(STONES.length)] : "spruce_planks");
            for (int y = 1; y <= walls; y++) set(x, y, z, edge ? wall.at(x, y, z) : AIR);
        }
        if (timbered) for (int x = -half; x <= half; x++) for (int z : new int[]{0, -deep}) set(x, walls, z, "stripped_dark_oak_log axis=x");
        for (int sx : new int[]{-half, half}) for (int z : new int[]{0, -deep}) for (int y = 1; y <= walls; y++)
            set(sx, y, z, timbered ? DARK : y % 2 == 0 ? RED : WHITE);
        // A steep roof: it starts gently over the eaves and stands nearly upright at the ridge.
        int[] rise = new int[half + 2];
        for (int k = 0; k <= half + 1; k++) rise[k] = walls + k + Math.max(0, k - half / 2 - 1);
        for (int x = -half - 1; x <= half + 1; x++) {
            int k = half + 1 - Math.abs(x), top = rise[k], low = k == 0 ? top : Math.min(top, rise[k - 1] + 1);
            for (int z = -deep - 1; z <= 1; z++) {
                boolean rake = z == 1 || z == -deep - 1;
                for (int y = low; y <= top; y++) set(x, y, z, rake ? ICING : tile.at(x, y, z));
                if (z <= 0 && z >= -deep) for (int y = walls + 1; y < low; y++) set(x, y, z, z == 0 || z == -deep ? timbered && x == 0 ? DARK : wall.at(x, y, z) : AIR);
            }
            if (k == 0) for (int z = -deep - 1; z <= 1; z++) soft(x, top - 1, z, "frostbound:icing_drip");
        }
        int ridge = rise[half + 1];
        for (int z = -deep - 1; z <= 1; z++) set(0, ridge + 1, z, z == 1 || z == -deep - 1 ? ICING : noise(z, 0, 3, salt) > 0.4 ? ICING : plank);
        set(0, ridge + 2, 1, "spruce_fence");
        set(0, ridge + 3, 1, LAMP);
        // Light in the gable, and pairs of windows below it.
        for (int z : new int[]{0, -deep}) {
            set(0, walls + 2, z, PANE);
            if (half > 3) set(0, walls + 3, z, PANE);
        }
        for (int s : new int[]{-1, 1}) {
            int wx = s * (half - 1);
            if (half > 3) for (int y = 2; y <= 3 && y <= walls - (timbered ? 1 : 0); y++) set(wx, y, 0, PANE);
            for (int z = -2; z >= -deep + 2; z -= 3) if (s != chimney || Math.abs(z + deep / 2) > 1) {
                for (int y = 2; y <= Math.min(3, walls - 1); y++) set(s * half, y, z, PANE);
                set(s * half, 1, z, "spruce_planks");
            }
        }
        // The porch: two sugar sticks under a little gable.
        set(0, 1, 0, "spruce_door facing=north half=lower");
        set(0, 2, 0, "spruce_door facing=north half=upper");
        for (int s : new int[]{-1, 1}) {
            for (int y = 1; y <= 3; y++) set(s * 2, y, 2, y % 2 == 1 ? RED : WHITE);
            set(s * 2, 0, 2, "cobblestone");
            for (int z = 1; z <= 3; z++) {
                set(s * 3, 3, z, z == 3 ? ICING : plank);
                set(s * 2, 4, z, z == 3 ? ICING : tile.at(s * 2, 4, z));
                set(s, 5, z, z == 3 ? ICING : tile.at(s, 5, z));
            }
            set(s, 3, 1, HUNG);
            set(s, 4, 1, "spruce_planks");
        }
        for (int z = 1; z <= 3; z++) {
            set(0, 6, z, z == 3 ? ICING : plank);
            for (int x = -1; x <= 1; x++) set(x, 0, z, "spruce_planks");
        }
        chimney(chimney * half, chimney, -deep / 2, ridge + 2);
        for (int s : new int[]{-1, 1}) set(chimney * (half - 1), 2, -deep / 2 + s, "frostbound:" + (s > 0 ? "red" : "green") + "_stocking facing=" + (chimney > 0 ? "west" : "east"));      // by the fire, where else
        furnish(half - 1, deep, -chimney);
        if (deep > 8 && half > 3) lean(-chimney * (half + 1), -chimney, deep);
    }

    /** Stands half outside the wall, with a hearth in the room. */
    private void chimney(int x, int out, int z, int top) {
        for (int y = 0; y <= top; y++) for (int a = 0; a <= 1; a++) for (int b = -1; b <= 1; b++) {
            if (y > 5 && (b == 1 || a == 0 && y > top)) continue;
            set(x + out * a, y, z + b, stones.at(x, y, z));
        }
        set(x, 1, z, "campfire lit=true");
        set(x, 2, z, AIR);
        for (int a = 0; a <= 1; a++) for (int b = -1; b <= 0; b++) set(x + out * a, top + 1, z + b, a == 0 && b == 0 ? "campfire lit=true signal_fire=true" : "cobblestone_slab type=bottom");
        for (int a = 0; a <= 1; a++) for (int b = -1; b <= 0; b++) if (a + b * -1 > 0 && chance(0.6)) set(x + out * a, top + 1, z + b, "cobblestone_wall");
    }

    private void furnish(int half, int deep, int side) {
        set(side * half, 1, -deep + 2, "red_bed facing=north part=foot");
        set(side * half, 1, -deep + 1, "red_bed facing=north part=head");
        set(side * (half - 1), 1, -deep + 1, "bookshelf");
        set(side * (half - 1), 2, -deep + 1, pick("frostbound:reindeer_plushie facing=south", "frostbound:snowman_plushie facing=south", "lantern", "frostbound:porcelain_angel rotation=0"));
        chest(-side * half, 1, -deep + 1, "elf_cottage", "south");
        set(-side * half, 1, -1, "crafting_table");
        set(side * half, 1, -1, pick("bookshelf", "frostbound:toy_block_a", "loom facing=south", "barrel facing=up"));
        set(side * half, 2, -1, pick("frostbound:hot_cocoa", "lantern", AIR));
        for (int x = -1; x <= 1; x++) for (int z = -deep / 2 - 1; z <= -deep / 2 + 1; z++) soft(x, 1, z, Math.abs(x) == 1 ? "red_carpet" : "white_carpet");
        set(0, 4, -deep / 2, "lantern hanging=true");
        for (int y = 5; y < 12 && open(0, y, -deep / 2); y++) set(0, y, -deep / 2, "iron_chain axis=y");
        mark(0, 1, -deep / 2 + 2, "workshop_elf", "south");
    }

    /** A lean-to with firewood along one side of the house. */
    private void lean(int x, int out, int deep) {
        for (int z = -deep + 1; z <= -deep + 4; z++) {
            for (int a = 0; a < 2; a++) {
                if (height0(x + out * a, z) < 0) return;
                set(x + out * a, 1, z, "spruce_log axis=x");
                if (a == 0) set(x, 2, z, z % 2 == 0 ? "spruce_log axis=x" : "spruce_slab type=bottom");
            }
        }
    }

    /** The garden's height under a cell of the current frame. */
    private int height0(int x, int z) {
        int px = switch (turn) { case 1 -> -z; case 2 -> -x; case 3 -> z; default -> x; }, pz = switch (turn) { case 1 -> x; case 2 -> -z; case 3 -> -x; default -> z; };
        return height(px + ox, pz + oz);
    }

    /** An open shelter: four posts under a pointed roof, with a bench and a pot of cocoa. */
    private Runnable shed() {
        int[] at = spot(4, 0.3, 0.75);
        if (at == null) return () -> {};
        level(at[0], at[1], 3, 1);
        return () -> {
            frame(at[0], 1, at[1], 0);
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) set(x, 0, z, "spruce_planks");
            for (int x : new int[]{-2, 2}) for (int z : new int[]{-2, 2}) for (int y = 1; y <= 4; y++) set(x, y, z, y % 2 == 1 ? RED : WHITE);       // up to the second row of the roof
            for (int k = 0; k <= 3; k++) for (int x = -3 + k; x <= 3 - k; x++) for (int z = -3 + k; z <= 3 - k; z++) {
                int edge = Math.max(Math.abs(x), Math.abs(z));
                if (edge == 3 - k) set(x, 4 + k + (k > 1 ? k - 1 : 0), z, k == 0 ? ICING : noise(x, z, 3, salt) > 0.5 ? "snow_block" : "dark_oak_planks");
                if (edge == 3 - k && k > 1) set(x, 3 + k + (k > 2 ? k - 2 : 0), z, "dark_oak_planks");
            }
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) set(x, 6, z, "dark_oak_planks");        // the roof is steep here, two rows to a step
            set(0, 8, 0, "dark_oak_planks");
            set(0, 9, 0, LAMP);
            set(0, 5, 0, "iron_chain axis=y");
            set(0, 4, 0, HUNG);
            set(-1, 1, -2, "spruce_stairs facing=north half=bottom");
            set(0, 1, -2, "spruce_stairs facing=north half=bottom");
            set(1, 1, -2, "spruce_stairs facing=north half=bottom");
            set(0, 1, 0, "barrel facing=up");
            set(0, 2, 0, "frostbound:hot_cocoa");
        };
    }

    /** A round lighthouse for sleighs. The star room has a chest and the best view of the islands. */
    private Runnable tower() {
        int[] at = spot(6, 0.1, 0.6);
        if (at == null) return () -> {};
        level(at[0], at[1], 5, 1);
        for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) if (inside(at[0] + dx, 0, at[1] + dz)) flat[column(at[0] + dx, at[1] + dz)] = true;
        int top = between(14, 18);
        return () -> {
            frame(at[0], 1, at[1], at[1] > 0 ? 2 : 0);
            mass(Plan.ROUND, 0, 0, -1, top, y -> y < 1 ? 4.7 : 3.6 + 0.9 * Math.pow(1 - y / (double) top, 2),
                    (x, y, z) -> y > 0 && (y / 4) % 2 == 1 ? "bricks" : stones.at(x, y, z));
            mass(Plan.ROUND, 0, 0, 1, top - 1, y -> 2.4, (x, y, z) -> AIR);
            mass(Plan.ROUND, 0, 0, 0, 0, y -> 2.4, (x, y, z) -> "spruce_planks");
            mass(Plan.ROUND, 0, 0, top, top, y -> 5, (x, y, z) -> "spruce_planks");
            for (int[] c : ring(Plan.ROUND, 0, 0, 5)) set(c[0], top + 1, c[1], "spruce_fence");
            for (int d = 0; d < 8; d++) {
                int x = (int) Math.round(Math.cos(d * Math.PI / 4 + 0.39) * 2.6), z = (int) Math.round(Math.sin(d * Math.PI / 4 + 0.39) * 2.6);
                for (int y = 1; y <= 3; y++) set(x, top + y, z, DARK);
            }
            spire(Plan.ROUND, 0, 0, 4.6, top + 4, 9, 1.35, (x, y, z) -> noise(x + y, z - y, 3.5, salt) > 0.6 ? "snow_block" : chance(0.3) ? "waxed_weathered_copper" : "waxed_weathered_cut_copper");
            set(0, top + 14, 0, "spruce_fence");
            set(0, top + 15, 0, "frostbound:gold_solstice_crystal_block");
            set(0, top + 3, 0, "frostbound:gold_solstice_crystal_block");
            // The way up is a ladder on the wall opposite the door.
            for (int y = 1; y <= top; y++) set(0, y, -2, "ladder facing=south");
            for (int y = 1; y <= top; y++) if (get(0, y, -3).equals(AIR)) set(0, y, -3, "bricks");
            for (int y = 1; y <= 3; y++) for (int z = 2; z <= 5; z++) set(0, y, z, y == 3 ? "stone_bricks" : AIR);
            set(0, 1, 4, "spruce_door facing=north half=lower");
            set(0, 2, 4, "spruce_door facing=north half=upper");
            set(1, 4, 5, "dark_oak_log axis=z");
            set(1, 3, 5, HUNG);
            for (int y = 6; y < top - 2; y += 5) for (int d = 0; d < 4; d += 1) if (d != 0) for (int k = 2; k <= 4; k++) for (int h = 0; h < 2; h++)
                if (!untouched(DX[d] * k, y + h, DZ[d] * k) && !get(DX[d] * k, y + h, DZ[d] * k).equals(AIR)) set(DX[d] * k, y + h, DZ[d] * k, PANE);
            for (int y = 4; y < top; y += 5) {
                soft(2, y + 1, 1, "dark_oak_log axis=x");
                set(2, y, 1, "lantern hanging=true");
            }
            chest(1, top + 1, 1, "elf_cottage", "south");
            mark(-1, 1, 0, "workshop_elf", "south");
        };
    }

    /** A frozen pond with lamps around it. */
    private Runnable pond() {
        int r = Math.min(7, radius / 3);
        int[] at = spot(r, 0.3, 0.6);
        if (at == null) return () -> {};
        level(at[0], at[1], r, 0);
        return () -> {
            for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
                double d = Math.hypot(x, z) + 1.4 * (noise(x + at[0], z + at[1], 4, salt) - 0.5);
                if (d > r) continue;
                set(at[0] + x, 0, at[1] + z, d > r - 1.3 ? "snow_block" : noise(x, z, 3, salt + 9) > 0.72 ? "packed_ice" : "ice");
                if (d <= r - 1.3) set(at[0] + x, -1, at[1] + z, "packed_ice");
            }
            for (int d = 0; d < 4; d++) lamp(at[0] + (DX[d] - DZ[d]) * (r - 2), at[1] + (DZ[d] + DX[d]) * (r - 2));
        };
    }

    // ---- trees and sweets ----

    private Runnable firs(int count) { return firs(count, count / 2 + 1); }

    private Runnable firs(int count, int great) {
        var at = new ArrayList<int[]>();
        for (int i = 0; i < count; i++) {
            int half = i < great && radius > 12 ? 3 : 2;
            int[] p = spot(half, 0.2, 0.86);
            if (p != null) at.add(new int[]{p[0], p[1], half});
        }
        return () -> { for (int[] p : at) fir(p[0], p[1], p[2] == 3 ? between(11, 16) : between(6, 9)); };
    }

    /** A dark, heavy spruce: tiers of boughs that droop at the ends, each with its own snow. */
    private void fir(int x, int z, int tall) {
        int base = height(x, z) + 1;
        for (int y = 0; y < tall - 1; y++) set(x, base + y, z, POST);
        double widest = tall * 0.27 + 0.6;
        int phase = rng.nextInt(3);
        for (int y = 2; y <= tall; y++) {
            double t = (y - 2) / (double) (tall - 2);
            int tier = Math.floorMod(tall - y + phase, 3);
            double r = y == tall ? 0.3 : Math.max(0.8, widest * (1 - t) * (0.62 + 0.19 * tier) + 0.5);
            mass(Plan.ROUND, x, z, base + y, base + y, v -> r, (a, b, c) -> open(a, b, c) ? LEAVES : null);
        }
        if (chance(0.3)) set(x, base + tall + 1, z, LAMP);
    }

    /** The island's own Christmas tree, with a star on top and parcels under it. */
    private void greatTree(int x, int z, int tall) {
        for (int y = 1; y < tall - 2; y++) for (int a = 0; a < (y < tall / 2 ? 2 : 1); a++) set(x + a, y, z, POST);
        for (int y = 3; y <= tall; y++) {
            double t = (y - 3) / (double) (tall - 3);
            int tier = Math.floorMod(tall - y, 4);
            double r = Math.max(0.6, 6.2 * (1 - t) * (0.6 + 0.14 * tier) + 0.7);
            mass(Plan.ROUND, x, z, y, y, v -> r, (a, b, c) -> !open(a, b, c) ? null : chance(0.13) ? "frostbound:fairy_light_spruce_leaves" : chance(0.08) ? "frostbound:ornament_spruce_leaves" : LEAVES);
        }
        set(x, tall + 1, z, "frostbound:gold_solstice_crystal_block");
        set(x, tall + 2, z, "frostbound:gold_solstice_crystal_block");
        for (int d = 0; d < 4; d++) soft(x + DX[d], tall + 1, z + DZ[d], "frostbound:gold_ornament_glass");
        for (int i = 0; i < 16; i++) {
            double a = rng.nextDouble() * 7, d = 2 + rng.nextDouble() * 3;
            String parcel = gift();
            soft(x + (int) Math.round(Math.cos(a) * d), 1, z + (int) Math.round(Math.sin(a) * d), i == 3 && hash(x, z, seed + 7) < 0.5 ? angel(hash(z, x, seed + 8)) : parcel);
        }
    }

    private String gift() { return "frostbound:" + pick("red", "green", "blue", "gold") + "_gift_block filled=false"; }

    /** Two canes that lean together over the path, seen first on arrival. */
    private void arch(int z) {
        for (int s : new int[]{-1, 1}) {
            claim(s < 0 ? -8 : 7, z, 1);
            cane(s < 0 ? -8 : 7, z, 14, 4, s < 0 ? 1 : 3).run();
        }
    }

    // ---- the yard before the Confectionery Works ----

    /** One of the two posts a great bridge hangs on. */
    private void head(int x, int z) {
        for (int y = 0; y <= 2; y++) set(x, y, z, "dark_oak_log axis=y");
        set(x, 3, z, LAMP);
    }

    /** The name of the firm over the way, on two posts. */
    private void board(int x, int z) {
        for (int s : new int[]{-3, 3}) {
            for (int y = 0; y <= 6; y++) set(x + s, y, z, "dark_oak_log axis=y");
            set(x + s, 7, z, LAMP);
            set(x + s - Integer.signum(s), 4, z, "dark_oak_stairs half=top facing=" + (s < 0 ? W : E));
        }
        for (int dx = -2; dx <= 2; dx++) {
            set(x + dx, 5, z, "frostbound:chocolate_bricks");
            set(x + dx, 6, z, Math.abs(dx) == 2 ? "dark_oak_slab type=bottom" : "stripped_dark_oak_log axis=x");
        }
        for (int dx = -1; dx <= 1; dx++) note(x + dx, 5, z - 1, "works.porch_" + (2 - dx), N);
        set(x, 4, z, HUNG);
    }

    /** Where the clouds deliver: a crane, and what it has put down since anybody last fetched something. */
    private Runnable crane() {
        int[] at = spot(4, 0.35, 0.8);
        if (at == null) return () -> {};
        level(at[0], at[1], 3, 0);
        return () -> {
            frame(at[0], 0, at[1], at[0] > 0 ? 0 : 2);
            for (int x = -3; x <= 3; x++) for (int z = -2; z <= 2; z++) if (Math.abs(x) + Math.abs(z) < 5) set(x, 0, z, "spruce_planks");
            for (int y = 1; y <= 7; y++) set(-2, y, 0, y == 1 ? "stone_bricks" : "dark_oak_log axis=y");
            for (int x = -3; x <= 3; x++) set(x, 8, 0, "stripped_dark_oak_log axis=x");
            set(-3, 7, 0, "waxed_copper_block");
            for (int k = 0; k < 3; k++) set(k - 1, 5 + k, 0, "dark_oak_stairs half=top facing=west");
            for (int y = 5; y <= 7; y++) set(3, y, 0, "iron_chain axis=y");
            set(3, 4, 0, "barrel facing=up");
            int n = 0;
            for (int[] p : new int[][]{{0, 1, -2}, {1, 1, -2}, {0, 2, -2}, {2, 1, -1}, {-1, 1, 2}, {0, 1, 2}, {2, 1, 2}}) set(p[0], p[1], p[2], n++ % 3 == 1 ? "frostbound:wax_sealed_crate" : "barrel facing=" + pick("up", N, E));
            set(1, 2, -2, "snow layers=3");
            set(-1, 2, 2, "snow layers=2");
            chest(3, 1, 1, "works_pantry", W);
            post(1, 1, 2, "works.porch_4", 0);
        };
    }

    private Runnable canes(int count) {
        var works = new ArrayList<Runnable>();
        for (int i = 0; i < count; i++) {
            int[] p = spot(1, 0.3, 0.85);
            if (p != null) works.add(cane(p[0], p[1], between(9, 14), between(3, 5), Math.abs(p[0]) > Math.abs(p[1]) ? p[0] > 0 ? 3 : 1 : p[1] > 0 ? 0 : 2));
        }
        return () -> works.forEach(Runnable::run);
    }

    /** A striped cane whose hook bends toward the given side. */
    private Runnable cane(int x, int z, int tall, int hook, int side) {
        claim(x, z, 1);
        return () -> {
            int base = Math.max(0, height(x, z));
            double r = hook / 2.0 + 0.5, straight = tall - r, end = straight + Math.PI * r + 2.4;
            for (double s = 0; s <= end; s += 0.2) {
                double out, up;
                if (s < straight) { out = 0; up = s; }
                else if (s < straight + Math.PI * r) { double a = (s - straight) / r; out = r - Math.cos(a) * r; up = straight + Math.sin(a) * r; }
                else { out = 2 * r; up = straight - (s - straight - Math.PI * r); }
                for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) {
                    int px = x + (int) Math.round(DX[side] * out) + a, pz = z + (int) Math.round(DZ[side] * out) + b;
                    set(px, base + 1 + (int) Math.round(up), pz, Math.floorMod((int) Math.floor((s + (a ^ b) * 0.9) / 2.3), 2) == 0 ? WHITE : RED);
                }
            }
        };
    }

    private Runnable lollipops(int count) {
        var at = new ArrayList<int[]>();
        for (int i = 0; i < count; i++) {
            int[] p = spot(2, 0.2, 0.85);
            if (p != null) at.add(p);
        }
        return () -> {
            for (int[] p : at) {
                int tall = between(4, 7), base = height(p[0], p[1]);
                double r = 1.6 + rng.nextDouble() * 1.2;
                boolean alongX = chance(0.5);
                String colour = pick(RED, "red_terracotta", "frostbound:green_toy_planks", "green_terracotta", "yellow_terracotta");
                for (int y = 1; y <= tall; y++) set(p[0], base + y, p[1], "bone_block axis=y");
                int n = (int) Math.ceil(r);
                for (int a = -n; a <= n; a++) for (int b = -n; b <= n; b++) {
                    double d = Math.hypot(a, b);
                    if (d > r + 0.3) continue;
                    boolean band = Math.floorMod((int) Math.floor(Math.atan2(b, a) / Math.PI * 2 + d * 0.8 + 8), 2) == 0;
                    set(p[0] + (alongX ? a : 0), base + tall + n + b, p[1] + (alongX ? 0 : a), band ? colour.contains("toy") ? "green_terracotta" : colour : WHITE);
                }
            }
        };
    }

    // ---- small things ----

    /** A present taller than a player. */
    private void parcel(int cx, int cz, int half) {
        int base = height(cx, cz);
        if (base < 0) return;
        String paper = pick("red_wool", "green_wool", "blue_wool"), ribbon = "white_wool";
        for (int x = -half; x <= half; x++) for (int z = -half; z <= half; z++) for (int y = 1; y <= 2 * half; y++)
            set(cx + x, base + y, cz + z, x == 0 || z == 0 ? ribbon : paper);
        for (int s : new int[]{-1, 1}) {
            set(cx + s, base + 2 * half + 1, cz, ribbon);
            set(cx, base + 2 * half + 1, cz + s, ribbon);
        }
    }

    private void lamp(int x, int z) {
        int base = height(x, z);
        if (base < 0 || cell(x, base + 1, z) != 0) return;
        set(x, base + 1, z, WHITE);
        set(x, base + 2, z, RED);
        set(x, base + 3, z, WHITE);
        set(x, base + 4, z, LAMP);
    }

    private void clutter(Kind kind) {
        if (kind != Kind.SKERRY) for (int i = 0; i < 4; i++) {
            // Lamps stand where the path meets the snow.
            for (int k = 0; k < 40; k++) {
                int x = between(-radius, radius), z = between(-radius, radius);
                if (height(x, z) < 0 || taken[column(x, z)]) continue;
                boolean edge = false;
                for (int d = 0; d < 4; d++) edge |= inside(x + DX[d], 0, z + DZ[d]) && path[column(x + DX[d], z + DZ[d])];
                if (!edge) continue;
                lamp(x, z);
                claim(x, z, 3);
                break;
            }
        }
        if (kind != Kind.SKERRY && kind != Kind.APPROACH) {
            int[] crate = spot(0, 0.2, 0.8);
            if (crate != null) set(crate[0], height(crate[0], crate[1]) + 1, crate[1], "frostbound:elf_gift_crate");
            for (int i = 0, n = between(0, 2); i < n; i++) {
                int[] p = spot(1, 0.2, 0.85);
                if (p != null) set(p[0], height(p[0], p[1]) + 1, p[1], "frostbound:festive_snowman facing=" + SIDES[Math.abs(p[0]) > Math.abs(p[1]) ? p[0] > 0 ? 3 : 1 : p[1] > 0 ? 0 : 2]);
            }
        }
        for (int x = -reach; x <= reach; x++) for (int z = -reach; z <= reach; z++) {
            int y = height(x, z) + 1;
            if (y < 1 || path[column(x, z)] || cell(x, y, z) != 0) continue;
            String under = palette.get(cell(x, y - 1, z));
            if (!under.startsWith("grass") && !under.endsWith("cloud_block") || !chance(under.startsWith("grass") ? 0.07 : 0.03)) continue;
            set(x, y, z, under.startsWith("grass") ? pick("frostbound:frosted_fern", "frostbound:holly_bush", "frostbound:frost_poinsettia", "frostbound:frosted_fern", "frostbound:frosted_fern") : "frostbound:frost_tuft");
        }
    }

    /** Snow on whatever looks up at the sky. Turf always gets some, or it would turn green. */
    private void dust() {
        for (int x = -reach; x <= reach; x++) for (int z = -reach; z <= reach; z++) for (int y = up - 1; y > -down; y--) {
            int id = cell(x, y, z);
            if (id < 2) continue;
            String s = palette.get(id);
            boolean turf = s.startsWith("grass"), walked = height(x, z) >= 0 && path[column(x, z)] && y < 3;
            if (full(id) && !s.contains("glass") && !s.contains("crystal") && !s.endsWith("ice") && !walked && cell(x, y + 1, z) == 0
                    && (turf || (y == 0 ? noise(x, z, 4, salt + 6) > 0.42 : noise(x, z, 5, salt + 8) + 0.3 * hash(x, z, y) > 0.5)))
                set(x, y + 1, z, "snow layers=" + (noise(x, z, 5, salt + 12) > 0.66 ? 2 : 1));
            break;
        }
    }
}
