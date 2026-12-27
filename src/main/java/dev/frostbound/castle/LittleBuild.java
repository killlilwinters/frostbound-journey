package dev.frostbound.castle;

/**
 * What can stand up out of a present: little houses, a laid table, a decorated tree. Their front looks south, the middle of the floor is at 0, 0, 0, and whatever is drawn below that is a footing for
 * ground that falls away. Chests hold the loot tables {@code gifts/house_*}.
 */
public final class LittleBuild extends Canvas {
    public static final int REACH = 8, DOWN = 3, UP = 15;

    public enum Kind {
        IGLOO(4), HUT(3), TENT(3), STALL(3), FORT(4), HEARTH(3), LOOKOUT(3), SAUNA(3), TABLE(3), TREE(3), RAILWAY(4), GLOBE(4), SNOWMAN(1), COAL_HEAP(2);

        /** How far it reaches from its middle, so that it can stand up beside somebody and not on top of them. */
        public final int half;

        Kind(int half) { this.half = half; }
    }

    private static final String LOG = "stripped_spruce_log axis=y", BEAM_X = "stripped_spruce_log axis=x", BEAM_Z = "stripped_spruce_log axis=z", SNOW = "snow_block", LAMP = "lantern hanging=true",
            FAIRY = "frostbound:fairy_light_spruce_leaves", GLASS = "frostbound:candlelit_glass", MUGS = "frostbound:cocoa_mugs full=true mugs=";
    /** How wide a decorated tree is, from the top down. */
    private static final double[] TIERS = {0.3, 1.1, 1.5, 1.1, 2.3, 1.6, 2.9, 2.3, 3.3, 2.9};
    private static final String[] PARCELS = {"red", "green", "blue", "gold"};

    public final Kind kind;

    public LittleBuild(Kind kind, long seed) {
        super(seed, REACH, DOWN, UP);
        this.kind = kind;
        switch (kind) {
            case IGLOO -> igloo();
            case HUT -> hut();
            case TENT -> tent();
            case STALL -> stall();
            case FORT -> fort();
            case HEARTH -> hearth();
            case LOOKOUT -> lookout();
            case SAUNA -> sauna();
            case TABLE -> table();
            case TREE -> tree();
            case RAILWAY -> railway();
            case GLOBE -> globe();
            case SNOWMAN -> {
                set(0, 0, 0, SNOW);
                set(0, 1, 0, SNOW);
                stand(0, 2, 0, "face", S);
            }
            case COAL_HEAP -> {
                for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int y = 0; y < 3; y++) if (Math.hypot(x, z) + y * 0.9 < 2.3 && chance(0.93)) set(x, y, z, "coal_block");
                set(0, 0, 0, "diamond_ore");
            }
        }
    }

    /** Pillars down to ground that falls away under a corner. */
    private void footing(int x1, int z1, int x2, int z2, String spec) { for (int x = x1; x <= x2; x++) for (int z = z1; z <= z2; z++) leg(x, z, spec); }

    private String parcel(boolean full) { return "frostbound:" + PARCELS[rng.nextInt(4)] + "_gift_block filled=" + full; }

    /** The roof of a small house, its ridge along z: stairs, a course of slabs on top, and boards in the gables. */
    private void gable(int half, int y, int z1, int z2, String stairs, String boards, String ridge) {
        for (int k = 0; k <= half; k++) for (int z = z1; z <= z2; z++) {
            int x = half - k;
            if (x == 0) {
                set(0, y + k, z, ridge);
                continue;
            }
            set(-x, y + k, z, stairs + " facing=east half=bottom");
            set(x, y + k, z, stairs + " facing=west half=bottom");
        }
        for (int z : new int[] {z1 + 1, z2 - 1}) for (int k = 0; k < half; k++) for (int x = k + 1 - half; x < half - k; x++) set(x, y + k, z, boards);
    }

    // ---------------------------------------------------------------------------------------------------- houses
    private void igloo() {
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) for (int y = 0; y <= 4; y++) {
            double d = Math.sqrt(x * x + z * z + y * y * 1.05);
            if (d <= 3.9) set(x, y, z, d > 2.85 ? hash(x * 31 + y * 57, z * 13 - y, seed) < 0.05 ? "packed_ice" : SNOW : AIR);
        }
        footing(-3, -3, 3, 3, SNOW);
        for (int z = 3; z <= 5; z++) for (int x = -1; x <= 1; x++) for (int y = 0; y <= 2; y++) set(x, y, z, x == 0 && y < 2 ? AIR : z == 5 && y == 2 && x != 0 ? null : SNOW);
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) if (Math.hypot(x, z) < 2.5) set(x, 0, z, (x + z & 1) == 0 ? "red_carpet" : "white_carpet");
        for (int z = 3; z <= 4; z++) set(0, 0, z, AIR);
        bed(-2, 0, "red_bed", N);
        set(2, 0, -1, "furnace facing=west lit=false");
        chest(2, 0, 0, "gifts/house_igloo", W);
        set(0, 0, -2, "crafting_table");
        set(0, 2, 0, LAMP);
        set(2, 0, 1, "frostbound:snowman_plushie facing=west");
    }

    /** The head of it lies towards {@code head}. */
    private void bed(int x, int z, String bed, String head) {
        int d = java.util.Arrays.asList(SIDES).indexOf(head);
        set(x, 0, z, bed + " part=foot facing=" + head);
        set(x + DX[d], 0, z + DZ[d], bed + " part=head facing=" + head);
    }

    /** Where somebody fishes through the ice: boards, a stove, nets. */
    private void hut() {
        footing(-2, -2, 2, 2, "spruce_planks");
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            boolean corner = Math.abs(x) == 2 && Math.abs(z) == 2, wall = Math.abs(x) == 2 || Math.abs(z) == 2;
            for (int y = 0; y < 3; y++) set(x, y, z, corner ? LOG : wall ? y == 0 ? "cobblestone" : "spruce_planks" : AIR);
        }
        gable(3, 3, -3, 3, "dark_oak_stairs", "spruce_planks", "dark_oak_slab type=bottom");
        for (int z = -1; z <= 1; z++) for (int x = -1; x <= 1; x++) set(x, 3, z, AIR);
        set(0, 0, 2, "spruce_door half=lower facing=north hinge=left");
        set(0, 1, 2, "spruce_door half=upper facing=north hinge=left");
        for (int s = -1; s <= 1; s += 2) set(2 * s, 1, 0, GLASS);
        set(0, 1, -2, GLASS);
        set(-1, 0, -1, "barrel facing=up");
        chest(-1, 1, -1, "gifts/house_hut", S);
        set(1, 0, -1, "water_cauldron level=3");
        set(1, 0, 0, "spruce_stairs facing=east half=bottom");
        set(-1, 0, 1, "smoker facing=east lit=false");
        set(0, 3, 0, LAMP);
        set(0, 4, 0, BEAM_Z);
        set(1, 2, 2, null);
        set(3, 0, 1, "barrel facing=up");
        set(3, 1, 1, "frostbound:harbor_storm_lantern hanging=false");
        set(-3, 0, 0, "spruce_fence");
        set(-3, 1, 0, "spruce_fence");
        set(-3, 0, 2, "spruce_fence");
        set(-3, 1, 2, "spruce_fence");
        set(-3, 1, 1, "spruce_trapdoor facing=west half=top open=false");
        set(-3, 0, 1, "frostbound:hanging_fishing_net axis=z tip=true");
    }

    private void tent() {
        String[] pair = new String[][] {{"red_wool", "white_wool"}, {"green_wool", "white_wool"}, {"orange_wool", "yellow_wool"}, {"cyan_wool", "white_wool"}, {"frostbound:mustard_yarn_block", "frostbound:pine_green_yarn_block"}}[between(0, 4)];
        for (int z = -3; z <= 1; z++) for (int k = 0; k < 4; k++) {
            String cloth = pair[z & 1];
            set(k - 3, k, z, cloth);
            set(3 - k, k, z, cloth);
            if (z == -3) for (int x = k - 2; x <= 2 - k; x++) set(x, k, z, cloth);
            else for (int x = k - 2; x <= 2 - k; x++) set(x, k, z, AIR);
        }
        footing(-3, -3, 3, 1, "dirt");
        for (int z = -2; z <= 1; z++) for (int x = -1; x <= 1; x++) set(x, 0, z, "brown_carpet");
        bed(-1, -1, "brown_bed", N);
        chest(1, 0, -2, "gifts/house_tent", S);
        set(1, 1, -2, "frostbound:stormproof_wax_lantern hanging=false");
        set(0, 2, 0, LAMP);
        set(0, 0, 4, "campfire lit=true facing=south");
        set(-2, 0, 4, BEAM_Z);
        set(2, 0, 4, BEAM_Z);
        set(3, 0, 2, "spruce_log axis=x");
        set(4, 0, 2, "spruce_log axis=x");
        footing(-2, 4, 2, 4, "dirt");
    }

    /** Cocoa for whoever comes by, under a striped roof. */
    private void stall() {
        String[] pair = new String[][] {{"red_wool", "white_wool"}, {"green_wool", "white_wool"}, {"yellow_wool", "white_wool"}, {"purple_wool", "yellow_wool"}}[between(0, 3)];
        footing(-2, -1, 2, 1, "spruce_planks");
        for (int x : new int[] {-2, 2}) for (int z : new int[] {-1, 1}) for (int y = 0; y < 3; y++) set(x, y, z, "spruce_fence");
        for (int x = -3; x <= 3; x++) for (int z = -2; z <= 2; z++) set(x, z == 0 || Math.abs(z) == 1 ? 3 : 2, z, Math.abs(z) == 2 && Math.abs(x) == 3 ? null : pair[x & 1]);
        for (int x = -1; x <= 1; x++) set(x, 0, 1, x == 0 ? "barrel facing=up" : "spruce_planks");
        set(-2, 0, 1, "spruce_planks");
        set(2, 0, 1, "spruce_planks");
        set(-2, 1, 1, "spruce_fence");
        set(2, 1, 1, "spruce_fence");
        set(-1, 1, 1, MUGS + between(2, 4));
        set(1, 1, 1, MUGS + between(1, 3));
        set(0, 1, 1, chance(0.5) ? "cake bites=0" : "frostbound:reindeer_plushie facing=south");
        set(0, 0, -1, "frostbound:cocoa_cauldron");
        chest(-1, 0, -1, "gifts/house_stall", S);
        set(1, 0, -1, "frostbound:cocoa_crate");
        set(1, 1, -1, "frostbound:marshmallow_crate");
        set(-2, 0, 0, "spruce_fence");
        set(0, 2, 0, LAMP);
        set(-1, 0, 3, "spruce_stairs facing=south half=bottom");
        set(1, 0, 3, "spruce_stairs facing=south half=bottom");
        for (int s = -1; s <= 1; s += 2) set(2 * s, 2, 2, pair[0]);
        note(0, 0, 2, "gift_stall", S);
    }

    /** Snow walls with room for two behind them, and enough balls for an evening. */
    private void fort() {
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
            double d = Math.hypot(x, z * 1.1);
            if (d < 3.4 || d >= 4.5 || z < -1) continue;
            leg(x, z, SNOW);
            set(x, 0, z, SNOW);
            set(x, 1, z, hash(x, z, seed) < 0.12 ? "packed_ice" : SNOW);
            if ((x + 8) % 2 == 0) set(x, 2, z, "snow layers=" + between(4, 7));
        }
        set(0, 1, 4, AIR);
        set(0, 2, 4, AIR);
        chest(1, 0, 1, "gifts/house_fort", N);
        set(-2, 0, 1, SNOW);
        set(-2, 0, 0, SNOW);
        set(-2, 1, 1, "snow layers=5");
        set(-1, 0, 1, "snow layers=6");
        for (int y = 0; y < 5; y++) set(-3, y, -1, y == 4 ? new String[] {"red", "green", "yellow", "purple"}[between(0, 3)] + "_banner rotation=" + between(6, 10) : "spruce_fence");
        set(3, 0, -1, "frostbound:snowball_target facing=north");
        set(2, 0, 2, "frostbound:frozen_lantern hanging=false");
    }

    /** A fireplace and two armchairs, and nothing round them. */
    private void hearth() {
        footing(-2, -2, 2, 1, "spruce_planks");
        for (int x = -2; x <= 2; x++) for (int y = 0; y < 3; y++) for (int z = -2; z <= -1; z++) set(x, y, z, z == -1 && Math.abs(x) == 2 ? null : "bricks");
        for (int y = 3; y < 7; y++) for (int x = -1; x <= 1; x++) if (Math.abs(x) == 0 || y < 5) set(x, y, -2, "bricks");
        set(0, 7, -2, "flower_pot");
        set(0, 0, -1, "campfire lit=true facing=south");
        set(0, 1, -1, AIR);
        for (int x = -2; x <= 2; x++) set(x, 3, -1, "spruce_slab type=bottom");
        set(-2, 3, -1, null);
        set(2, 3, -1, null);
        set(-1, 3, -1, "spruce_slab type=bottom");
        set(-1, 1, 0, "frostbound:red_stocking facing=south");
        set(1, 1, 0, "frostbound:green_stocking facing=south");
        set(0, 2, 0, "frostbound:evergreen_wreath facing=south");
        set(-2, 0, 2, "dark_oak_stairs facing=west half=bottom");
        set(2, 0, 2, "dark_oak_stairs facing=east half=bottom");
        for (int x = -1; x <= 1; x++) for (int z = 0; z <= 3; z++) set(x, 0, z, Math.abs(x) == 1 || z == 3 || z == 0 ? "red_carpet" : "yellow_carpet");
        set(-3, 0, 2, "bookshelf");
        set(-3, 1, 2, "candle candles=3 lit=true");
        chest(3, 0, 2, "gifts/house_hearth", W);
        set(3, 1, 2, MUGS + 2);
        set(-2, 0, 0, "spruce_log axis=x");
        set(2, 0, 0, "spruce_log axis=x");
        footing(-3, 2, 3, 3, "spruce_planks");
    }

    /** Four legs, a ladder, and a view. */
    private void lookout() {
        for (int x : new int[] {-2, 2}) for (int z : new int[] {-2, 2}) {
            leg(x, z, LOG);
            for (int y = 0; y < 8; y++) set(x, y, z, LOG);
        }
        for (int y : new int[] {2}) for (int k = -1; k <= 1; k++) {
            set(k, y, -2, BEAM_X);
            set(-2, y, k, BEAM_Z);
            set(2, y, k, BEAM_Z);
        }
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) if (Math.abs(x) != 2 || Math.abs(z) != 2) set(x, 5, z, "spruce_slab type=top");
        for (int k = -1; k <= 1; k++) {
            set(k, 6, -2, "spruce_fence");
            set(k, 6, 2, "spruce_fence");
            set(-2, 6, k, "spruce_fence");
            set(2, 6, k, "spruce_fence");
        }
        leg(0, -1, LOG);
        for (int y = 0; y < 6; y++) {
            set(0, y, -1, LOG);
            set(0, y, 0, "ladder facing=south");
        }
        set(0, 6, -1, "spruce_trapdoor facing=north half=bottom open=false");
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
            int d = Math.max(Math.abs(x), Math.abs(z));
            if (Math.abs(x) == 3 && Math.abs(z) == 3) continue;
            set(x, 8 + (3 - d) / 2, z, d == 3 ? "spruce_slab type=bottom" : d == 2 ? "spruce_slab type=top" : "spruce_planks");
        }
        for (int x : new int[] {-2, 2}) for (int z : new int[] {-2, 2}) set(x, 8, z, LOG);
        set(0, 10, 0, SNOW);
        set(0, 8, 0, LAMP);
        chest(1, 6, 1, "gifts/house_lookout", N);
        set(-1, 6, 1, "spruce_stairs facing=south half=bottom");
        set(1, 0, 3, "lantern hanging=false");
        footing(1, 3, 1, 3, "spruce_planks");
    }

    /** Logs, two benches, hot stones. The door is the only way the heat gets out. */
    private void sauna() {
        footing(-3, -2, 3, 2, "cobblestone");
        for (int x = -3; x <= 3; x++) for (int z = -2; z <= 2; z++) {
            boolean ex = Math.abs(x) == 3, ez = Math.abs(z) == 2;
            for (int y = 0; y < 3; y++) set(x, y, z, ex && ez ? "spruce_log axis=y" : ez ? "spruce_log axis=x" : ex ? "spruce_log axis=z" : AIR);
            set(x, 3, z, "spruce_planks");
            if (!ex && !ez) set(x, 4, z, SNOW);
            else set(x, 4, z, "snow layers=" + between(2, 5));
        }
        for (int x = -4; x <= 4; x++) for (int z : new int[] {-3, 3}) set(x, 3, z, "spruce_slab type=bottom");
        set(0, 0, 2, "spruce_door half=lower facing=north hinge=right");
        set(0, 1, 2, "spruce_door half=upper facing=north hinge=right");
        set(2, 1, 2, GLASS);
        for (int x = -2; x <= 0; x++) {
            set(x, 0, -1, x == -2 ? "barrel facing=up" : "spruce_stairs facing=north half=bottom");
        }
        chest(-2, 1, -1, "gifts/house_sauna", S);
        set(-2, 0, 0, "spruce_stairs facing=west half=bottom");
        set(-2, 0, 1, "spruce_stairs facing=west half=bottom");
        set(2, 0, -1, "cobblestone_wall");
        set(2, 0, 0, "cobblestone_wall");
        set(1, 0, -1, "cobblestone_wall");
        set(2, 1, -1, "frostbound:steam_vent");
        set(2, 1, 0, "campfire lit=true facing=west");
        set(1, 1, -1, "water_cauldron level=2");
        for (int y = 5; y < 7; y++) set(2, y, -1, "cobblestone_wall");
        set(2, 4, -1, "cobblestone_wall");
        set(-2, 0, 3, "water_cauldron level=3");
        set(-3, 0, 3, SNOW);
        set(3, 0, 3, "spruce_log axis=z");
        set(3, 1, 3, "frostbound:stormproof_wax_lantern hanging=false");
        set(0, 2, 0, "frostbound:copper_observatory_lamp hanging=true");
    }

    // ---------------------------------------------------------------------------------------------------- everything else
    private void table() {
        footing(-3, -1, 3, 1, "spruce_planks");
        String cloth = new String[] {"red_carpet", "green_carpet", "white_carpet", "yellow_carpet"}[between(0, 3)];
        for (int x = -2; x <= 2; x++) {
            set(x, 0, 0, Math.abs(x) == 2 ? "stripped_spruce_wood axis=y" : "spruce_slab type=top");
            set(x, 0, -1, "spruce_stairs facing=north half=bottom");
            set(x, 0, 1, "spruce_stairs facing=south half=bottom");
        }
        String[] dishes = {"cake bites=0", MUGS + between(2, 4), "candle candles=3 lit=true", chance(0.5) ? "red_candle_cake lit=true" : "potted_fern", MUGS + between(1, 3)};
        for (int x = -2; x <= 2; x++) set(x, 1, 0, chance(0.12) ? cloth : dishes[(x + 2 + between(0, 1) * 5) % 5]);
        for (int s = -1; s <= 1; s += 2) {
            for (int y = 0; y < 4; y++) set(4 * s, y, 0, "spruce_fence");
            leg(4 * s, 0, "spruce_planks");
            set(4 * s, 5, 0, "frostbound:star_lantern hanging=false");
        }
        for (int x = -4; x <= 4; x++) set(x, 4, 0, "spruce_slab type=" + (Math.abs(x) == 4 ? "double" : "bottom"));        // the lights need something to hang from
        for (int x = -3; x <= 3; x++) set(x, 3, 0, "frostbound:string_lights north=false south=true east=false west=false");
    }

    /** As they stand in the villages, with something under it. How likely an angel is, is the same everywhere. */
    private void tree() {
        int high = between(7, 9);
        for (int y = 0; y < high - 1; y++) set(0, y, 0, "spruce_log axis=y");
        for (int y = 1; y <= high; y++) {
            double r = TIERS[high - y];
            for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
                if (Math.hypot(x, z) > r || !open(x, y, z)) continue;
                double h = hash(x * 5 + y, z * 3 - y, seed);
                set(x, y, z, h < 0.17 ? FAIRY : h < 0.3 ? "frostbound:ornament_spruce_leaves" : "spruce_leaves persistent=true");
            }
        }
        set(0, high + 1, 0, "frostbound:star_lantern hanging=false");
        String[] colors = {"red", "gold", "green", "purple", "orange", "pink"};
        for (int k = 0; k < 7; k++) {
            double a = k * 2.4 + rng.nextDouble(), r = 1.6 + rng.nextDouble();
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
            for (int y = 2; y < high; y++) if (open(x, y - 1, z) && !open(x, y, z) && y - 1 > 0) {
                set(x, y - 1, z, "frostbound:" + colors[k % 6] + "_ornament_glass");
                break;
            }
        }
        int[][] under = {{1, 1}, {-1, 2}, {2, -1}, {-2, 0}};
        for (int k = 0; k < 4; k++) if (open(under[k][0], 0, under[k][1])) set(under[k][0], 0, under[k][1], k == 3 ? chance(0.5) ? angel(rng.nextDouble()) : null : parcel(k < 2));
        leg(0, 0, "spruce_log axis=y");
        for (int[] u : under) leg(u[0], u[1], SNOW);
    }

    /** A line that goes round a small country and never arrives anywhere. */
    private void railway() {
        for (int x = -4; x <= 4; x++) for (int z = -3; z <= 3; z++) {
            boolean corner = Math.abs(x) == 4 && Math.abs(z) == 3, rim = Math.abs(x) == 4 || Math.abs(z) == 3;
            if (corner) continue;
            leg(x, z, "spruce_planks");
            set(x, 0, z, rim ? Math.abs(x) == 4 ? BEAM_Z : BEAM_X : SNOW);
        }
        for (int x = -3; x <= 3; x++) for (int z = -2; z <= 2; z++) {
            boolean ex = Math.abs(x) == 3, ez = Math.abs(z) == 2;
            if (!ex && !ez) continue;
            boolean driven = x == 0;
            if (driven) set(x, 0, z, "redstone_block");
            set(x, 1, z, ex && ez ? "rail shape=" + (z < 0 ? "south_" : "north_") + (x < 0 ? "east" : "west") : driven ? "powered_rail powered=true shape=east_west" : "rail shape=" + (ex ? "north_south" : "east_west"));
        }
        stand(0, 1, -2, "cart", E);
        for (int y = 1; y < 4; y++) set(-1, y, 0, y == 1 ? "spruce_log axis=y" : FAIRY);
        for (int d = 0; d < 4; d++) soft(-1 + DX[d], 2, DZ[d], "spruce_leaves persistent=true");
        set(1, 1, 0, "frostbound:gingerbread_bricks");
        set(1, 2, 0, "frostbound:peppermint_stone_slab type=bottom");
        set(2, 1, 0, "frostbound:toy_block_a");
        set(1, 1, 1, "frostbound:small_red_lollipop lit=true");
        set(2, 1, -1, "frostbound:small_green_lollipop lit=true");
        set(-2, 1, 1, "frostbound:snowman_plushie facing=south");
        set(0, 1, 1, "snow layers=2");
    }

    /** Glass all round whoever opened the present, on a wooden stand. */
    private void globe() {
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) for (int y = 0; y <= 4; y++) {
            double d = Math.sqrt(x * x + z * z + y * y);
            if (d > 3.55 && d <= 4.45) set(x, y, z, y == 0 ? "spruce_planks" : "glass");
        }
    }
}
