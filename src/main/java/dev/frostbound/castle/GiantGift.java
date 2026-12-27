package dev.frostbound.castle;

import java.util.List;

/**
 * A present so big that one has to break into it. Its front looks south, its floor lies level with the ground at y = -1, and whoever has an eye for such things can tell from outside what is in it: air holes,
 * a chimney, claw marks, powder snow that has crept out under the lid. The tag tells the rest.
 */
public final class GiantGift extends Canvas {
    public static final int REACH = 12, DOWN = 3, UP = 17;

    public enum Kind {
        NESTED(3, 5, 5), CUSHION(2, 4, 4), POWDER(2, 5, 4), BASKET(2, 4, 5), JACK(2, 5, 4), COAL(2, 4, 3), IOU(2, 4, 3),
        ROOM(4, 6, 4), DEN(4, 6, 4), BRUTE(5, 7, 3), TRAIN(5, 6, 3), VILLAGE(5, 7, 3), SWEETS(4, 6, 4), SENTRIES(4, 6, 3), MIMIC(4, 6, 3);

        /** From its middle to its wall, how high the walls are, and how often it comes. */
        public final int half, tall, weight;

        Kind(int half, int tall, int weight) {
            this.half = half;
            this.tall = tall;
            this.weight = weight;
        }

        public boolean small() { return half < 4; }
    }

    private enum Print { PLAIN, STRIPES, CANDY, DOTS, BANDS, CHECKS, STARS }

    /** Paper, what is printed on it, the lid, the ribbon. White, blue and red never come together. */
    private record Paper(String base, String print, String lid, String ribbon) {}

    private static final String GOLD = "frostbound:golden_ribbon_block", CREAM = "frostbound:cream_yarn_block", PINE = "frostbound:pine_green_yarn_block", MUSTARD = "frostbound:mustard_yarn_block",
            TEAL = "frostbound:teal_yarn_block", CRIMSON = "frostbound:crimson_yarn_block", LAMP = "lantern hanging=true", GLASS = "frostbound:frosted_greenhouse_glass", BOARDS = "spruce_planks";
    private static final List<Paper> PAPERS = List.of(
            new Paper("red_wool", "white_wool", "red_wool", GOLD), new Paper("green_wool", PINE, PINE, "red_wool"), new Paper(CREAM, CRIMSON, CREAM, "green_wool"), new Paper("cyan_wool", "white_wool", "cyan_wool", GOLD),
            new Paper("purple_wool", "magenta_wool", "magenta_wool", "yellow_wool"), new Paper("blue_wool", "light_blue_wool", "blue_wool", GOLD), new Paper("magenta_wool", "pink_wool", "magenta_wool", CREAM),
            new Paper(MUSTARD, CREAM, MUSTARD, "brown_wool"), new Paper("pink_wool", "white_wool", "pink_wool", "lime_wool"), new Paper("brown_wool", "brown_wool", "brown_wool", CREAM), new Paper(TEAL, MUSTARD, TEAL, CREAM),
            new Paper("black_wool", "gray_wool", "black_wool", GOLD), new Paper("orange_wool", "yellow_wool", "orange_wool", "purple_wool"), new Paper(PINE, CREAM, CREAM, CRIMSON), new Paper("light_gray_wool", CRIMSON, CRIMSON, "white_wool"));

    public final Kind kind;
    private final int half, tall;
    private final Paper paper;
    private final Print print;
    /** How far the box has sunk on its east side, in blocks from one wall to the other. Only boxes without furniture lean. */
    private final int lean;

    public static Kind pick(java.util.Random random, boolean small) {
        int all = 0;
        for (Kind k : Kind.values()) if (k.small() == small) all += k.weight;
        int roll = random.nextInt(all);
        for (Kind k : Kind.values()) if (k.small() == small && (roll -= k.weight) < 0) return k;
        throw new IllegalStateException();
    }

    public GiantGift(Kind kind, long seed) {
        super(seed, REACH, DOWN, UP);
        this.kind = kind;
        half = kind.half;
        tall = kind.tall;
        Paper drawn = PAPERS.get(rng.nextInt(PAPERS.size()));
        paper = kind == Kind.COAL && chance(0.6) ? PAPERS.get(11) : drawn;
        Print any = Print.values()[rng.nextInt(Print.values().length)];
        print = half < 4 && any == Print.STARS ? Print.DOTS : any;
        lean = (kind == Kind.POWDER || kind == Kind.COAL || kind == Kind.IOU || kind == Kind.CUSHION) && chance(0.6) ? 1 : 0;
        box();
        switch (kind) {
            case NESTED -> nested();
            case CUSHION -> cushion();
            case POWDER -> powder();
            case BASKET -> basket();
            case JACK -> jack();
            case COAL -> coal();
            case IOU -> iou();
            case ROOM -> room();
            case DEN -> den();
            case BRUTE -> brute();
            case TRAIN -> train();
            case VILLAGE -> village();
            case SWEETS -> sweets();
            case SENTRIES -> sentries();
            case MIMIC -> mimic();
        }
        lid();
        tag();
        if (kind != Kind.ROOM) drift();
    }

    // ---------------------------------------------------------------------------------------------------- paper and ribbon
    private int sunk(int x) { return lean == 0 ? 0 : Math.floorDiv(x + half, half + 1); }

    /** What is printed at this place of a side, seen from outside: {@code u} blocks from its middle, at height {@code y}. */
    private String wrap(int u, int y) {
        boolean mark = switch (print) {
            case PLAIN -> false;
            case STRIPES -> (u & 1) == 0;
            case CANDY -> Math.floorMod(u + y, 4) < 2;
            case DOTS -> Math.floorMod(u, 4) == 2 && Math.floorMod(y, 4) == 1 || Math.floorMod(u, 4) == 0 && Math.floorMod(y, 4) == 3;
            case BANDS -> Math.floorMod(y, 3) == 1;
            case CHECKS -> (Math.floorDiv(u, 2) + Math.floorDiv(y, 2) & 1) == 0;
            case STARS -> {
                int a = Math.floorMod(u + 1, 4), b = Math.floorMod(y + (Math.floorDiv(u + 1, 4) & 1) * 2, 4);
                yield a == 1 && b < 3 || b == 1 && a < 3;
            }
        };
        return mark ? paper.print : paper.base;
    }

    private boolean ribbon(int u) { return Math.abs(u) <= (half > 3 ? 1 : 0); }

    /** Four walls and a floor, hollow. */
    private void box() {
        for (int x = -half; x <= half; x++) for (int z = -half; z <= half; z++) {
            int s = sunk(x);
            leg(x, z, paper.base);
            set(x, -1 - s, z, paper.base);
            boolean wallX = Math.abs(x) == half, wallZ = Math.abs(z) == half;
            for (int y = 0; y < tall; y++) {
                if (!wallX && !wallZ) set(x, y - s, z, AIR);
                else {
                    int u = wallZ ? x : z;
                    set(x, y - s, z, ribbon(u) ? paper.ribbon : wallX && wallZ ? wrap(half, y) : wrap(u, y));
                }
            }
        }
    }

    /** It sits on top like the lid of a box, and on the big ones it reaches over the edge. The bow comes last. */
    private void lid() {
        int over = half > 3 ? 1 : 0;
        boolean glass = kind == Kind.VILLAGE;
        for (int x = -half - over; x <= half + over; x++) for (int z = -half - over; z <= half + over; z++) {
            boolean rim = Math.max(Math.abs(x), Math.abs(z)) > half;
            int s = sunk(Math.clamp(x, -half, half));
            String what = ribbon(x) || ribbon(z) ? paper.ribbon : paper.lid;
            if (untouched(x, tall - s, z) || !get(x, tall - s, z).equals(AIR)) soft(x, tall - s, z, glass && Math.max(Math.abs(x), Math.abs(z)) < half - 1 && !ribbon(x) && !ribbon(z) ? GLASS : what);
            if (rim) soft(x, tall - 1, z, what);
        }
        bow(tall + 1 - sunk(0));
    }

    private void bow(int y) {
        String r = paper.ribbon;
        if (half < 4) {
            boolean across = chance(0.5);
            for (int[] c : new int[][] {{0, 0}, {-1, 0}, {1, 0}, {0, 1}, {-1, 1}, {1, 1}, {-2, 1}, {2, 1}, {-1, 2}, {1, 2}}) set(across ? 0 : c[0], y + c[1], across ? c[0] : 0, r);
            if (half == 3) for (int s = -1; s <= 1; s += 2) set(across ? s : 0, y, across ? 0 : s, r);
            return;
        }
        // four loops round a knot, two of them larger
        for (int d = 0; d < 4; d++) {
            frame(0, 0, 0, d);
            boolean wide = (d & 1) == 0;
            int[][] loop = wide ? new int[][] {{1, 0}, {2, 0}, {3, 1}, {4, 2}, {3, 3}, {2, 3}, {1, 2}} : new int[][] {{1, 0}, {2, 1}, {3, 2}, {2, 3}, {1, 2}};
            for (int[] c : loop) for (int w = 0; w <= (wide ? 1 : 0); w++) set(c[0], y + c[1], w == 0 ? 0 : c[1] == 0 ? 0 : 1, r);
        }
        frame(0, 0, 0, 0);
        for (int k = 0; k < 3; k++) set(0, y + k, 0, r);
    }

    /** Who it is for, on the ribbon, at the height of the eyes. */
    private void tag() {
        int at = half > 3 ? 2 : 1;
        String key = "giant_gift." + kind.name().toLowerCase(java.util.Locale.ROOT);
        for (int u : new int[] {at, -at, at + 1, -at - 1}) {
            int y = 1 - sunk(u);
            if (get(u, y, half).endsWith("wool") || get(u, y, half).endsWith("yarn_block") || get(u, y, half).equals(GOLD)) {
                if (!open(u, y, half + 1)) continue;
                note(u, y, half + 1, key, S);
                return;
            }
        }
        post(at + 1, 0, half + 2, key, 0);
    }

    /** The wind has blown snow against one side of it. */
    private void drift() {
        double from = rng.nextDouble() * Math.PI * 2;
        int out = half > 3 ? 1 : 0;
        for (int x = -half - 4; x <= half + 4; x++) for (int z = -half - 4; z <= half + 4; z++) {
            int far = Math.max(Math.abs(x), Math.abs(z)) - half;
            if (far < 1 || Math.abs(x) < 3 && z > 0 || !untouched(x, 0, z)) continue;
            double turn = Math.cos(Math.atan2(z, x) - from), high = (turn - 0.25) * (half > 3 ? 3.4 : 2.4) - (far - 1) * 0.9 + noise(x, z, 5, seed) * 0.8 - 0.2;
            for (int y = 0; y < high && y < tall - 1 - out; y++) soft(x, y, z, "snow_block");
            if (high > 0) leg(x, z, "snow_block");
            int top = Math.max(0, (int) Math.ceil(high));
            if (high > -0.7 && top < tall - 1) soft(x, top, z, "snow layers=" + (1 + (int) (hash(x, z, seed) * 4)));
        }
    }

    /** Somebody with claws was here: three slits, side by side. */
    private void claws(int u, int y, int side) {
        frame(0, 0, 0, side);
        for (int k = 0; k < 3; k++) for (int n = 0; n < 4; n++) if (chance(0.9)) set(u + k * 2 - n / 2, y + n, half, AIR);
        frame(0, 0, 0, 0);
    }

    /** A ragged hole in the front, down to the ground, and shreds of paper in the snow. */
    private void torn(int middle, double wide, double high) {
        for (int x = -half + 1; x < half; x++) for (int y = 0; y < tall - 1; y++) {
            double d = Math.hypot((x - middle) / wide, (y - high * 0.35) / (high * 0.65));
            if (d + (hash(x, y, seed) - 0.5) * 0.35 < 1) set(x, y - sunk(x), half, AIR);
        }
        for (int k = 0; k < 5; k++) {
            int x = middle + between(-3, 3), z = half + between(1, 4);
            if (open(x, 0, z)) set(x, 0, z, carpet(chance(0.5) ? paper.base : paper.lid));
        }
    }

    private static String carpet(String wool) {
        return switch (wool) {
            case CREAM -> "white_carpet";
            case PINE -> "green_carpet";
            case MUSTARD -> "yellow_carpet";
            case TEAL -> "cyan_carpet";
            case CRIMSON -> "red_carpet";
            case GOLD -> "yellow_carpet";
            default -> wool.replace("_wool", "_carpet");
        };
    }

    /** Red ones do not lie beside blue ones. */
    private String parcel() { return "frostbound:" + (blue(paper) ? pick("green", "blue", "gold") : pick("red", "green", "gold")) + "_gift_block"; }

    private static boolean blue(Paper p) { return p.base.contains("blue") || p.base.contains("cyan"); }

    private static boolean red(Paper p) { return p.toString().contains("red_wool") || p.toString().contains("crimson"); }

    /** A block other than a barrel that holds something. */
    private void box(int x, int y, int z, String block, String table) {
        set(x, y, z, block);
        chests.add(new Chest(x, y, z, table));
    }

    private void floor(Brush brush) { for (int x = 1 - half; x < half; x++) for (int z = 1 - half; z < half; z++) set(x, -1, z, brush.at(x, -1, z)); }

    // ---------------------------------------------------------------------------------------------------- the small ones
    /** Three of them, one in the other. */
    private void nested() {
        Paper inner = paper;
        while (inner == paper || blue(paper) && red(inner) || red(paper) && blue(inner)) inner = PAPERS.get(rng.nextInt(PAPERS.size()));
        for (int x = -1; x <= 1; x++) for (int y = 0; y <= 2; y++) for (int z = -1; z <= 1; z++) set(x, y, z, x == 0 && y == 1 && z == 0 ? "frostbound:gold_gift_block" : x == 0 || z == 0 ? inner.ribbon : inner.base);
        set(0, 3, 0, inner.ribbon);
        set(half + 1, 0, 1, parcel());
    }

    /** One good block, on velvet, between four candles. */
    private void cushion() {
        int s = sunk(0);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) set(x, -sunk(x), z, carpet(paper.ribbon));
        set(0, -s, 0, paper.ribbon);
        set(0, 1 - s, 0, pick("gold_block", "gold_block", "emerald_block", "lapis_block", "amethyst_block", "frostbound:aurora_star_block", "frostbound:ice_solstice_crystal_block", "frostbound:gold_solstice_crystal_block", "diamond_block", "frostbound:celestial_star_crystal"));
        for (int x = -1; x <= 1; x += 2) for (int z = -1; z <= 1; z += 2) if (sunk(x) == s) set(x, -s, z, "white_candle candles=" + between(1, 3) + " lit=true");
    }

    /** Snow to the lid, and somewhere at the bottom of it a chest. */
    private void powder() {
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) for (int y = 0; y < tall; y++) set(x, y - sunk(x), z, "powder_snow");
        int deep = between(-1, 1);
        chest(deep, -sunk(deep), 0, "gifts/giant_small", S);
        // it creeps out under the lid
        for (int d = 0; d < 4; d++) {
            frame(0, 0, 0, d);
            for (int u = -half; u <= half; u++) if (chance(0.5)) set(u, 0, half + 1, "snow layers=" + between(3, 7));
        }
        frame(0, 0, 0, 0);
        set(1, tall - 1 - sunk(1), half, "powder_snow");
    }

    /** Straw, a blanket, holes to breathe through, and somebody who has waited long enough. */
    private void basket() {
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) set(x, -1, z, "hay_block axis=y");
        set(0, 0, -1, "red_carpet");
        set(1, 0, -1, "red_carpet");
        set(-1, 0, -1, "frostbound:" + pick("crimson", "teal", "mustard", "cream", "pine_green") + "_loose_yarn");
        chest(-1, 0, 1, "gifts/giant_pet", E);
        stand(0, 0, 0, "pet", S);
        for (int d = 0; d < 4; d++) {
            frame(0, 0, 0, d);
            for (int u = -1; u <= 1; u += 2) set(u, 2, half, "iron_bars");
        }
        frame(0, 0, 0, 0);
        set(half + 1, 0, 0, "water_cauldron level=2");
    }

    /** One step on any of the plates, and something jumps up. */
    private void jack() {
        set(0, -2, 0, paper.base);
        box(0, -1, 0, "dispenser facing=up", "gifts/giant_jack");
        for (int d = 1; d < 4; d++) {
            frame(0, 0, 0, d);
            set(0, 0, 1, "stone_pressure_plate");
        }
        frame(0, 0, 0, 0);
        set(0, 0, 1, "stone_pressure_plate");
        set(0, 0, -1, "spruce_fence");
        set(0, 1, -1, paper.ribbon);
        set(0, 2, -1, "frostbound:carved_holiday_pumpkin facing=south");
        for (int x = -1; x <= 1; x += 2) {
            set(x, 0, -1, "frostbound:toy_block_" + pick("a", "b", "c", "d"));
            set(x, 1, -1, "frostbound:toy_block_" + pick("a", "b", "c", "d"));
        }
    }

    /** They know what somebody did. But they are not heartless. */
    private void coal() {
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) for (int y = 0; y < tall - 1; y++) if (y < 2 || chance(0.5)) set(x, y - sunk(x), z, "coal_block");
        set(0, -sunk(0), 0, "diamond_block");
        for (int k = 0; k < 3; k++) soft(between(-half, half), 0, half + between(1, 2), "black_carpet");
    }

    /** Somebody was quicker. */
    private void iou() {
        torn(0, 1.6, 3);
        for (int k = 0; k < 4; k++) {
            int x = between(-1, 1);
            set(x, -sunk(x), between(-1, 1), carpet(chance(0.5) ? paper.base : paper.ribbon));
        }
        note(0, 1 - sunk(0), 1 - half, "giant_gift.debt", S);
        stand(half + 3, 0, 2, "thief", W);
    }

    // ---------------------------------------------------------------------------------------------------- the big ones
    /** Somebody has spent the winter in here, and spent it well. */
    private void room() {
        int w = half - 1;
        floor((x, y, z) -> BOARDS);
        for (int x = -w; x <= w; x++) for (int z = -w; z <= w; z++) set(x, -2, z, paper.base);
        set(-2, 0, half, "spruce_door half=lower facing=north hinge=left");
        set(-2, 1, half, "spruce_door half=upper facing=north hinge=left");
        set(-2, 0, half + 1, "red_carpet");
        for (int s = -1; s <= 1; s += 2) for (int z = 2; z <= 3; z++) for (int y = 1; y <= 2; y++) set(s * half, y, z, "frostbound:candlelit_glass");
        // the hearth in the middle of the back wall, and its chimney out through the lid
        for (int x = -1; x <= 1; x++) for (int y = 0; y < tall; y++) set(x, y, -w, x == 0 && y < 2 ? y == 0 ? "campfire lit=true facing=south" : AIR : "bricks");
        for (int y = tall; y <= tall + 1; y++) set(2, y, -w, "bricks");
        set(1, tall - 1, -w, "bricks");
        set(2, tall - 1, -w, "bricks");
        set(2, tall + 2, -w, "campfire lit=true signal_fire=false facing=south");
        set(-1, 2, 1 - w, "frostbound:red_stocking facing=south");
        set(1, 2, 1 - w, "frostbound:green_stocking facing=south");
        // bed, books, stove
        set(-w, 0, -w + 1, "red_bed part=head facing=north");
        set(-w, 0, -w + 2, "red_bed part=foot facing=north");
        set(-w, 0, -w, "bookshelf");
        set(-w, 1, -w, "lantern hanging=false");
        set(-w + 1, 0, -w, "bookshelf");
        set(-w + 1, 1, -w, "frostbound:reindeer_plushie facing=south");
        set(w, 0, -w, "smoker facing=west lit=false");
        set(w, 0, -w + 1, "crafting_table");
        chest(w - 1, 0, -w, "gifts/giant_room", S);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) set(x, 0, z, (x + z & 1) == 0 ? "green_carpet" : "red_carpet");
        set(1, 0, 0, "spruce_fence");
        set(1, 1, 0, "spruce_pressure_plate");
        set(2, 0, 0, "spruce_stairs facing=east half=bottom");
        book(w, 0, 1, "box", W);
        set(w, 0, w, "loom facing=west");
        set(w, 1, w, "frostbound:cocoa_mugs full=true mugs=2");
        set(w - 1, 0, w, "potted_spruce_sapling");
        set(0, tall - 1, 1, LAMP);
        for (int x = -w; x <= w; x++) if (x != 0) soft(x, tall - 1, w, "frostbound:string_lights south=true");
        set(-3, 0, half + 1, "spruce_stairs facing=north half=bottom");
        set(half + 1, 0, 2, "spruce_log axis=x");
        set(half + 1, 0, 1, "spruce_log axis=x");
        set(half + 1, 1, 1, "spruce_log axis=x");
    }

    /** Goblins have moved in. Nothing in here is theirs. */
    private void den() {
        int w = half - 1;
        torn(-1, 2.2, 4);
        floor((x, y, z) -> hash(x, z, seed) < 0.5 ? "snow_block" : hash(x, z, seed) < 0.75 ? "coarse_dirt" : "packed_ice");
        for (int[] c : new int[][] {{-w, -w}, {-w, -w + 1}, {-w + 1, -w}}) for (int y = 0; y < (c[0] == c[1] ? 3 : between(1, 2)); y++) set(c[0], y, c[1], parcel());
        for (int[] c : new int[][] {{w, -w}, {w - 1, -w}, {w, 1 - w}}) for (int y = 0; y < (c[0] == -c[1] ? 2 : 1); y++) set(c[0], y, c[1], "snow_block");
        set(w - 1, 1, -w, "snow layers=5");
        set(w, 1, 1 - w, "snow layers=4");
        chest(0, 0, -w, "gifts/giant_den", S);
        set(0, 0, 0, "soul_campfire lit=true facing=south");
        set(w, 0, 0, "frostbound:rimed_hide");
        set(w, 0, 1, "frostbound:rimed_hide_slab type=bottom");
        set(-w, 0, 1, "hay_block axis=x");
        set(-w, 0, 2, "white_carpet");
        set(w, 0, w, "frostbound:snowball_target facing=west");
        set(-w, tall - 1, 0, "cobweb");
        set(w, tall - 2, -w, "cobweb");
        set(1, tall - 1, 0, "iron_chain axis=y");
        set(1, tall - 2, 0, LAMP.replace("lantern", "soul_lantern"));
        for (int[] g : new int[][] {{-1, 1}, {1, -1}, {2, 2}}) stand(g[0], 0, g[1], "goblin", S);
        stand(2, 0, half + 3, "sled", W);
        for (int k = 0; k < 4; k++) soft(half + 1 + (k & 1), k / 2, 1 + (k >> 1), "snow_block");
    }

    /** It breathes. Walk softly. */
    private void brute() {
        int w = half - 1;
        torn(-2, 2.4, 5);
        claws(1, 2, 1);
        floor((x, y, z) -> hash(x, z, seed) < 0.35 ? "packed_ice" : "snow_block");
        for (int x = -w; x <= w; x++) for (int z = -w; z <= w; z++) {
            boolean edge = Math.max(Math.abs(x), Math.abs(z)) == w;
            if (edge && z < w && hash(x, z, seed + 5) < 0.55) set(x, 0, z, hash(z, x, seed) < 0.4 ? "packed_ice" : "snow_block");
            else if (hash(x, z, seed + 9) < 0.16 && z < 2) soft(x, 0, z, "bone_block axis=" + (hash(z, x, 3) < 0.5 ? "x" : "z"));
            if (edge && hash(x, z, seed + 7) < 0.4) for (int k = 0; k < 1 + (int) (hash(z, x, seed + 2) * 3); k++) set(x, tall - 1 - k, z, "icicle vertical_direction=down");
        }
        for (int x = -2; x <= 2; x++) for (int z = -1; z <= 1; z++) set(x, 0, z, AIR);
        stand(0, 0, 0, "brute", S);
        chest(0, 0, -w, "gifts/giant_brute", S);
        set(-1, 0, -w, "frostbound:gold_gift_block");
        set(1, 0, -w, parcel());
        set(2, 0, -w, parcel());
        set(1, 1, -w, parcel());
        set(0, 0, 1 - w, AIR);
    }

    /** Round and round, with nobody to watch it. */
    private void train() {
        int w = half - 1;
        floor((x, y, z) -> "frostbound:" + ((Math.floorDiv(x, 2) + Math.floorDiv(z, 2) & 1) == 0 ? "quilted_turf_green" : "quilted_turf_cream"));
        int r = w - 1;
        for (int u = 1 - r; u < r; u++) {
            boolean power = Math.abs(u) == 1;
            for (int d = 0; d < 4; d++) {
                frame(0, 0, 0, d);
                if (power) {                                          // a torch under the floor, so that nothing red shows between the sleepers
                    set(u, -3, r, "stone");
                    set(u, -2, r, "redstone_torch lit=true");
                }
                set(u, 0, r, power ? "powered_rail shape=east_west powered=true" : "rail shape=east_west");
                frame(0, 0, 0, 0);
            }
        }
        set(r, 0, r, "rail shape=north_west");
        set(-r, 0, r, "rail shape=north_east");
        set(-r, 0, -r, "rail shape=south_east");
        set(r, 0, -r, "rail shape=south_west");
        // a tunnel through the hill at the back
        for (int x = -2; x <= 2; x++) for (int z = -w; z <= 2 - w; z++) for (int y = 0; y <= 2; y++) {
            boolean bore = z == -r && y < 2;
            if (!bore && Math.abs(x) + y < 4) set(x, y, z, y == 2 || Math.abs(x) + y == 3 ? "snow_block" : "stone");
        }
        set(0, 3, -r, "spruce_leaves persistent=true");
        set(-1, 2, -r, "frostbound:snowman_plushie facing=south");
        // the village it calls at: two houses, a tree, a lamp
        for (int[] h : new int[][] {{-1, 0}, {1, -1}}) {
            set(h[0], 0, h[1], h[0] < 0 ? "red_wool" : "yellow_wool");
            set(h[0], 1, h[1], "dark_oak_stairs facing=" + (h[0] < 0 ? "north" : "south") + " half=bottom");
        }
        set(1, 0, 1, "spruce_leaves persistent=true");
        set(1, 1, 1, "spruce_leaves persistent=true");
        set(0, 0, 1, "lantern hanging=false");
        chest(-1, 0, 1, "gifts/giant_train", S);
        stand(1 - r, 0, r, "cart", E);
        for (int s = -1; s <= 1; s += 2) for (int y = 0; y < between(2, 4); y++) set(s * w, y, -w, "frostbound:" + pick("giant_toy_block", "toy_block_a", "toy_block_b", "toy_block_c"));
        set(w, 0, w, "note_block");
        set(-w, 0, w, "frostbound:giant_toy_block");
        set(0, tall - 1, 0, LAMP);
        // the line runs on outside, for a step or two, as if it had tried to leave
        set(half + 1, 0, 0, "rail shape=east_west");
        set(half + 2, 0, 0, "rail shape=east_west");
    }

    /** Streets, a pond and a church, all of it no higher than one's knees. The light in it can be seen from outside. */
    private void village() {
        int w = half - 1;
        for (int d = 0; d < 4; d++) {
            frame(0, 0, 0, d);
            for (int u = -half + 1; u < half; u++) for (int y = 1; y <= 3; y++) if (Math.abs(u) > 1 && Math.abs(u) < half - 0) set(u, y, half, GLASS);
        }
        frame(0, 0, 0, 0);
        floor((x, y, z) -> Math.abs(x) <= 1 && Math.abs(z) <= 1 || x == 0 || z == 0 ? "frostbound:snow_dusted_flagstone" : "snow_block");
        for (int x = 1; x <= 3; x++) for (int z = 2; z <= 3; z++) set(x, -1, z, x + z == 6 ? "snow_block" : "ice");
        String[] walls = {"red_terracotta", "yellow_terracotta", "white_terracotta", "brown_terracotta", "birch_planks", "bricks"};
        int n = 0;
        for (int[] h : new int[][] {{-3, 2}, {-3, 0}, {-2, -3}, {2, -3}, {3, -1}, {-1, 3}, {3, 1}}) {
            set(h[0], 0, h[1], walls[(n + (int) (seed & 7)) % walls.length]);
            set(h[0], 1, h[1], pick("dark_oak", "spruce", "brick") + "_stairs facing=" + pick(N, S, E, W) + " half=bottom");
            n++;
        }
        // the church stands on the chest
        chest(0, -1, -w + 1, "gifts/giant_village", S);
        set(0, 0, -w + 1, "white_terracotta");
        set(0, 1, -w + 1, "white_terracotta");
        set(0, 2, -w + 1, "spruce_fence");
        set(0, 0, -w + 2, "white_terracotta");
        set(0, 1, -w + 2, "dark_oak_slab type=bottom");
        set(0, -1, 0, "frostbound:snow_dusted_flagstone");
        set(0, 0, 0, "spruce_leaves persistent=true");
        set(0, 1, 0, "frostbound:fairy_light_spruce_leaves");
        set(0, 2, 0, "end_rod facing=up");
        for (int[] c : new int[][] {{-1, 1}, {1, -1}, {-2, -1}, {2, 1}, {-2, 3}, {1, 1}}) soft(c[0], 0, c[1], "white_candle candles=1 lit=true");
        for (int[] c : new int[][] {{-w, -w}, {w, -w}, {-w, w}, {w, w}, {-3, -3}, {-w, -2}, {w, 3}}) {
            soft(c[0], 0, c[1], "spruce_leaves persistent=true");
            if (chance(0.5)) soft(c[0], 1, c[1], "spruce_leaves persistent=true");
        }
        for (int x = -w; x <= w; x++) for (int z = -w; z <= w; z++) if (hash(x, z, seed) < 0.4 && get(x, -1, z).equals("snow_block")) soft(x, 0, z, "snow layers=1");
    }

    /** The stock of a sweet shop, delivered to the wrong address. */
    private void sweets() {
        int w = half - 1;
        floor((x, y, z) -> (x + z & 1) == 0 ? "frostbound:white_candy_block" : "pink_wool");
        String[] stock = {"frostbound:marshmallow_crate", "frostbound:cocoa_crate", "frostbound:red_gumdrop_block", "frostbound:yellow_gumdrop_block", "frostbound:lime_gumdrop_block", "frostbound:purple_gumdrop_block", "frostbound:wafer_block",
            "frostbound:marshmallow_block", "frostbound:pink_marshmallow_block", "frostbound:candy_cane_block", "frostbound:lollipop_pink_swirl", "frostbound:lollipop_yellow_swirl"};
        for (int d = 0; d < 4; d++) {
            frame(0, 0, 0, d);
            for (int u = -w; u < w; u++) {
                int high = d == 0 ? Math.abs(u) < 2 ? 0 : 1 : (int) (hash(u, d, seed) * 3.4);
                String one = stock[(int) (hash(u, d + 9, seed) * stock.length)];
                for (int y = 0; y < high; y++) set(u, y, w, y > 0 && hash(u, y, seed) < 0.3 ? stock[(int) (hash(u + 7, y + d, seed) * stock.length)] : one);
                if (high == 1 && !one.endsWith("crate") && hash(d, u, seed) < 0.6) set(u, 1, w, pick("cake", "cake bites=2", "pink_candle candles=3", "frostbound:cocoa_mugs full=false mugs=2", "frostbound:pink_rock_candy_cluster facing=up", "frostbound:white_rock_candy_cluster facing=up"));
            }
        }
        frame(0, 0, 0, 0);
        // the counter, with a scale on it
        for (int x = -1; x <= 1; x++) set(x, 0, 0, "frostbound:dark_chocolate_planks");
        set(0, 1, 0, "frostbound:cocoa_mugs full=true mugs=1");
        set(1, 1, 0, "cake");
        chest(-1, 0, -1, "gifts/giant_sweets", N);
        set(0, tall - 1, 0, LAMP);
        for (int k = 0; k < 9; k++) {
            int x = between(-half - 3, half + 3), z = half + between(1, 4);
            soft(x, 0, z, "frostbound:small_" + pick("red", "orange", "yellow", "green", "pink", "purple") + "_lollipop");
        }
    }

    /** Four of them, standing at attention since the paper was folded. */
    private void sentries() {
        int w = half - 1;
        floor((x, y, z) -> (x + z & 1) == 0 ? "polished_deepslate" : "smooth_stone");
        for (int x = -2; x <= 2; x += 4) for (int z = -2; z <= 1; z += 3) {
            set(x, -1, z, "chiseled_deepslate");
            stand(x, 0, z, "sentry", x < 0 ? E : W);
        }
        for (int z = 1 - w; z <= w; z++) set(0, 0, z, carpet(paper.ribbon));
        chest(0, 0, -w, "gifts/giant_sentries", S);
        set(0, 1, -w, "frostbound:gold_gift_block");
        for (int s = -1; s <= 1; s += 2) {
            set(s, 0, -w, "polished_deepslate");
            set(s, 1, -w, "soul_lantern hanging=false");
            set(s * w, 3, -w, "iron_chain axis=y");
            set(s * w, 4, -w, "iron_chain axis=y");
            set(s * w, tall - 1, -w, "iron_chain axis=y");
            set(s * w, 0, w, "frostbound:brass_block");
        }
        cogwheel(half + 1, 2, -1, 2, "x", "frostbound:clockwork_block", "stripped_spruce_log");             // what winds them up
        claws(-3, 1, 3);
    }

    /** It is not a present at all. */
    private void mimic() {
        int w = half - 1;
        // the mouth: the lid stands open at the front, and there are teeth in it
        for (int x = -w; x <= w; x++) for (int y = 0; y < tall; y++) {
            boolean lip = Math.abs(x) == w && (y == 0 || y >= tall - 2);
            if (!lip) set(x, y, half, AIR);
        }
        for (int x = 1 - w; x < w; x++) {
            int down = 1 + (int) (hash(x, 1, seed) * 2.6), up = (x & 1) == 0 || Math.abs(x) < 2 ? 0 : 1;
            for (int k = 0; k < down; k++) set(x, tall - 1 - k, half, "icicle vertical_direction=down");
            for (int k = 0; k < up; k++) set(x, k, half, "icicle vertical_direction=up");
        }
        // two eyes above it, in the shadow of the lid
        floor((x, y, z) -> "black_wool");
        for (int x = -w; x <= w; x++) for (int y = 0; y < tall; y++) for (int z = -w; z <= w; z++) {
            boolean skin = Math.abs(x) == w || z == -w;
            if (skin && hash(x * 7 + z, y, seed) < 0.6) set(x, y, z, hash(y, x + z, seed) < 0.3 ? "blue_ice" : "black_wool");
        }
        for (int z = -1; z <= half + 3; z++) for (int x = -1; x <= 1; x++) if (z < half + 3 || x == 0) set(x, 0, z, x == 0 && z > 0 ? "red_carpet" : "pink_carpet");
        for (int x = -2; x <= 2; x += 4) set(x, tall - 1, 0, "frostbound:pearl_glowstone");
        chest(0, 0, -2, "gifts/giant_mimic", S);
        for (int[] p : new int[][] {{-2, -2}, {2, -1}, {-2, 1}}) {
            set(p[0], 0, p[1], AIR);
            stand(p[0], 0, p[1], "mimic", S);
        }
        set(2, 0, -2, parcel());
        set(-1, 0, -2, parcel());
        for (int k = 0; k < 4; k++) soft(between(-4, 4), 0, half + between(2, 5), "bone_block axis=" + pick("x", "z"));
    }
}
