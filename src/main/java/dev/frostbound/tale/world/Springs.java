package dev.frostbound.tale.world;

import dev.frostbound.sweet.SweetBlocks;
import dev.frostbound.tale.TaleBlocks;
import dev.frostbound.worldgen.FrostboundBiomes;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The Peppermint Springs: striped pools on low terraces, mounds that throw steam, and towers of rock candy that have grown out of what the steam left behind. docs/spec/AM10_stories.md has the story. */
final class Springs {
    static final Supplier<Block> STONE = () -> SweetBlocks.PEPPERMINT_STONE.get(), WATER = () -> SweetBlocks.PEPPERMINT_SPRING_WATER.get(), TURF = () -> SweetBlocks.MINT_SUGAR_GRASS.get(), VENT = () -> SweetBlocks.GEYSER_VENT_BLOCK.get();
    private static final int NONE = Integer.MIN_VALUE;

    private Springs() {}

    static boolean land(Brush b, BlockPos p) {
        return b.level().getBiome(p).is(FrostboundBiomes.PEPPERMINT_GEYSER_SPRINGS);
    }

    /** Ground as the land has made it, and not a roof, a trunk or a tower of sugar. */
    static boolean soil(BlockState s) {
        return s.is(BlockTags.DIRT) || s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.COARSE_DIRT) || s.is(TURF.get()) || s.is(STONE.get()) || s.is(BlockTags.BASE_STONE_OVERWORLD);
    }

    private static boolean wet(BlockState s) {
        return s.is(WATER.get());
    }

    static BlockState candy(String tone) {
        return SweetBlocks.ROCK_CANDY.get(tone).get().defaultBlockState();
    }

    static BlockState cluster(String tone, Direction out) {
        return SweetBlocks.ROCK_CANDY_CLUSTERS.get(tone).get().defaultBlockState().setValue(AmethystClusterBlock.FACING, out);
    }

    /** What lies on the ground makes way: snow and small plants, up to {@code high} blocks. False where a trunk or a wall stands. */
    private static boolean bare(Brush b, BlockPos ground, int high) {
        for (int y = 1; y <= high; y++) if (!b.isOpen(ground.above(y)) && !b.get(ground.above(y)).is(Blocks.SNOW)) return false;
        return true;
    }

    private static void sweep(Brush b, BlockPos ground, int high) {
        for (int y = high; y >= 1; y--) if (!b.get(ground.above(y)).isAir()) b.force(ground.above(y), Brush.AIR);
    }

    // ------------------------------------------------------------------------- pools
    /** The outline of a pool: a few circles that have run into each other. Below 1 is water. */
    private record Outline(double[][] lobes, double r, int reach) {
        static Outline of(Brush b, double r) {
            double[][] lobes = new double[b.in(2, 4)][];
            lobes[0] = new double[] {0, 0, r};
            for (int k = 1; k < lobes.length; k++) {
                double a = b.turn(), far = r * (0.6 + b.random().nextDouble() * 0.5);
                lobes[k] = new double[] {Math.cos(a) * far, Math.sin(a) * far, r * (0.45 + b.random().nextDouble() * 0.35)};
            }
            return new Outline(lobes, r, Math.min(14, (int) Math.ceil(r * 1.9 + 4)));
        }

        /** How far out this column lies, counted in blocks from the shore; negative in the water. */
        double at(int x, int z) {
            double least = 99;
            for (double[] l : lobes) least = Math.min(least, Math.hypot(x - l[0], z - l[1]) - l[2]);
            return least + 0.5 * Math.sin(x * 1.7 + z * 0.9) * Math.cos(z * 1.3 - x * 0.4);
        }
    }

    /** A hot spring in a rim of striped stone, with mint turf round it as far as the warmth goes. The bigger ones have a vent in the middle now and then. */
    static boolean pool(Brush b) {
        BlockPos at = b.at();
        if (!land(b, at) || !soil(b.get(at)) || b.near(WATER, 12, -4, 4, 2)) return false;
        return basin(b, b.in(28, 64) / 10.0, b.chance(0.4));
    }

    static boolean basin(Brush b, double r, boolean vent) {
        BlockPos at = b.at();
        Outline shape = Outline.of(b, r);
        int e = shape.reach, low = Integer.MAX_VALUE, high = NONE;
        for (int x = -e; x <= e; x++) for (int z = -e; z <= e; z++) {
            if (shape.at(x, z) > 2) continue;
            int g = b.ground(at.getX() + x, at.getZ() + z, NONE);
            if (g == NONE || !soil(b.get(at.offset(x, 0, z).atY(g))) || shape.at(x, z) < 1.5 && !bare(b, at.offset(x, 0, z).atY(g), 5)) return false;
            low = Math.min(low, g);
            high = Math.max(high, g);
        }
        if (high - low > 3 || low < CocoaValley.LEVEL) return false;
        for (int x = -e; x <= e; x++) for (int z = -e; z <= e; z++) {
            double d = shape.at(x, z);
            BlockPos q = at.offset(x, 0, z);
            int g = b.ground(q.getX(), q.getZ(), NONE);
            if (g == NONE || d > 5.5) continue;
            if (d < 0) {
                int deep = d < -r * 0.55 ? 3 : d < -1.4 ? 2 : 1;
                sweep(b, q.atY(low), g - low + 4);
                for (int k = 0; k < deep; k++) b.force(q.atY(low - k), WATER);
                b.force(q.atY(low - deep), b.chance(0.09) ? candy(b.chance(0.7) ? "mint" : "pink") : STONE.get().defaultBlockState());
            } else if (d < 1.9 && g <= low + 3) {                                                          // the rim: a second ring stands one step higher wherever the ground does
                sweep(b, q.atY(g), 2);
                int top = d < 1.0 ? low : Math.min(g, low + 1);
                for (int y = g; y > top; y--) b.force(q.atY(y), Brush.AIR);
                for (int y = low - 2; y <= top; y++) b.force(q.atY(y), STONE);
            } else if (soil(b.get(q.atY(g))) && !b.get(q.atY(g)).is(STONE.get()) && Math.abs(g - low) <= 4 && b.chance(1.15 - d * 0.17)) {
                sweep(b, q.atY(g), 1);
                b.force(q.atY(g), TURF);
                if (b.chance(0.10)) b.open(q.atY(g + 1), cluster(b.any("mint", "pink", "mint", "white"), Direction.UP));
                else if (b.chance(0.16)) b.open(q.atY(g + 1), SweetBlocks.FROST_CRYSTAL_TUFT);
            }
        }
        if (vent && r > 4.4) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) if (x == 0 || z == 0) for (int y = low - 3; y <= low; y++) b.force(at.offset(x, 0, z).atY(y), y == low && x == 0 && z == 0 ? VENT : STONE);
        return true;
    }

    /** Where one terrace ends, the water goes down to the next in steps, each a basin of its own with a striped lip. */
    static boolean cascade(Brush b) {
        BlockPos at = b.at();
        if (!land(b, at) || !soil(b.get(at))) return false;
        for (Direction out : Direction.Plane.HORIZONTAL.shuffledCopy(b.random())) {
            Plan p = new Plan(b, at, out);
            int down = high(p, 0, 7), back = high(p, 0, -4);
            if (down == NONE || back == NONE || down > -3 || down < -7 || Math.abs(back) > 1 || Math.abs(high(p, 4, -3)) > 1 || Math.abs(high(p, -4, -3)) > 1 || high(p, 4, 7) > -2 || high(p, -4, 7) > -2) continue;
            for (int u = -5; u <= 5; u += 5) for (int v = -5; v <= 10; v += 3) if (high(p, u, v) == NONE || wet(p.get(u, v, high(p, u, v))) || !bare(b, p.at(u, v, high(p, u, v)), 4)) return false;
            steps(p, -down);
            p.finish();
            return true;
        }
        return false;
    }

    private static int high(Plan p, int u, int v) {
        BlockPos q = p.at(u, v, 0);
        int g = p.b.ground(q.getX(), q.getZ(), NONE);
        return g == NONE ? NONE : g - p.o.getY();
    }

    private static void steps(Plan p, int drop) {
        Brush b = p.b;
        double lean = b.in(-10, 10) / 40.0, turn = b.turn();
        int wide = 9, from = -5, to = 14, count = drop + 1;
        int[][] step = new int[2 * wide + 1][to - from + 1];
        for (int u = -wide; u <= wide; u++) for (int v = from; v <= to; v++) {
            double side = u - lean * v, span = v < 0 ? 3.6 - 0.12 * v * v : 4.4 + v * 0.32;
            double scallop = 1.1 * Math.abs(Math.sin(side * 0.62 + turn)) - 0.045 * side * side;
            int k = (int) Math.floor((v + scallop + 1.4) / 3.2);
            boolean in = Math.abs(side) <= span && v > -4.6 && k <= count;
            int g = high(p, u, v);
            step[u + wide][v - from] = !in || g == NONE || g > -Math.max(0, k) + 2 ? -1 : Math.max(0, k);
        }
        for (int u = -wide; u <= wide; u++) for (int v = from; v <= to; v++) {
            int k = step[u + wide][v - from];
            if (k < 0) continue;
            int level = -k, g = high(p, u, v);
            if (g == NONE || g > level + 2) continue;
            boolean rim = false, brink = false;
            for (int[] n : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int nu = u + n[0] + wide, nv = v + n[1] - from;
                int other = nu < 0 || nv < 0 || nu > 2 * wide || nv > to - from ? -1 : step[nu][nv];
                rim |= other == -1 || other > k;
                brink |= n[1] == 1 && other == k + 1;
            }
            for (int y = level + 4; y > level; y--) p.clear(u, v, y);
            for (int y = Math.min(g, level - 1); y < level; y++) p.put(u, v, y, STONE);
            p.put(u, v, level - 1, STONE);
            boolean spill = brink && Math.floorMod(u * 7 + k * 3, 4) == 0;
            p.put(u, v, level, rim && !spill ? STONE.get().defaultBlockState() : WATER.get().defaultBlockState());
        }
        // where a lip is broken the water runs over it
        for (int u = -wide; u <= wide; u++) for (int v = from; v < to; v++) {
            int k = step[u + wide][v - from], next = step[u + wide][v + 1 - from];
            if (k < 0 || next != k + 1 || !wet(p.get(u, v, -k)) || !p.get(u, v + 1, -k).isAir()) continue;
            if (!wet(p.get(u, v + 1, -k - 1))) p.put(u, v + 1, -k - 1, WATER);
            p.put(u, v + 1, -k, WATER.get().defaultBlockState().setValue(LiquidBlock.LEVEL, 1));
        }
        for (int t = 0; t < 14; t++) {
            int u = b.in(-wide, wide), v = b.in(from, to), g = high(p, u, v);
            if (g != NONE && soil(p.get(u, v, g)) && b.isOpen(p.at(u, v, g + 1))) b.open(p.at(u, v, g + 1), cluster(b.any("pink", "mint"), Direction.UP));
        }
    }

    // ------------------------------------------------------------------------- geysers
    /** A mound of two or three steps with a vent on top. */
    static boolean geyser(Brush b) {
        BlockPos at = b.at();
        if (!land(b, at) || !soil(b.get(at)) || b.unevenness(5) > 3 || b.near(VENT, 13, -5, 6, 1) || b.near(WATER, 6, -3, 3, 1)) return false;
        return mound(b, b.in(34, 54) / 10.0, b.chance(0.35) ? 3 : 2);
    }

    static boolean mound(Brush b, double r, int steps) {
        BlockPos at = b.at();
        for (int x = -4; x <= 4; x += 2) for (int z = -4; z <= 4; z += 2) {
            int g = b.ground(at.getX() + x, at.getZ() + z, NONE);
            if (g == NONE || !bare(b, at.offset(x, 0, z).atY(g), 5)) return false;
        }
        raise(b, r, steps, 0);
        return true;
    }

    /** @param flat how far round the middle the ground has been levelled already */
    static void raise(Brush b, double r, int steps, int flat) {
        BlockPos at = b.at();
        int e = (int) Math.ceil(r + 5);
        double turn = b.turn();
        for (int x = -e; x <= e; x++) for (int z = -e; z <= e; z++) {
            double a = Math.atan2(z, x), d = Math.hypot(x, z) - 0.45 * Math.sin(a * 3 + turn) - 0.3 * Math.sin(a * 5 - turn);
            BlockPos q = at.offset(x, 0, z);
            int top = at.getY(), g = Math.max(Math.abs(x), Math.abs(z)) <= flat ? top : b.ground(q.getX(), q.getZ(), NONE);
            if (g == NONE || Math.abs(g - top) > 5 || !soil(b.get(q.atY(g))) && d > r) continue;
            int rise = 0;
            for (int k = 1; k <= steps; k++) if (d <= r * (steps == 2 ? k == 1 ? 1 : 0.62 : k == 1 ? 1 : k == 2 ? 0.7 : 0.42)) rise = k;
            if (rise > 0) {
                sweep(b, q.atY(g), 3);
                for (int y = Math.min(g, top); y <= top + rise; y++) b.force(q.atY(y), STONE);
            } else if (d < r + 4 && b.chance(1.05 - (d - r) * 0.24)) {
                sweep(b, q.atY(g), 1);
                b.force(q.atY(g), d < r + 1.3 && b.chance(0.6) ? STONE : TURF);
                if (b.chance(0.09)) b.open(q.atY(g + 1), cluster(b.any("pink", "mint", "white"), Direction.UP));
            }
        }
        b.force(at.above(steps), VENT);
    }

    // ------------------------------------------------------------------------- rock candy
    /** A tower of sugar: one high prong and lower ones round it, each a stack of columns that end at different heights. */
    static boolean spire(Brush b) {
        BlockPos at = b.at();
        if (!land(b, at) || !soil(b.get(at)) || b.get(at).is(STONE.get()) || b.unevenness(3) > 5 || b.near(WATER, 3, -2, 2, 1) || b.near(VENT, 7, -4, 5, 1)) return false;
        String tone = b.any("mint", "mint", "mint", "pink", "pink", "white"), other = tone.equals("white") ? "mint" : "white";
        boolean great = b.chance(0.45);
        int h = great ? b.in(11, 18) : b.in(5, 9);
        prong(b, at, h, h * 0.19 + 0.9, tone, other);
        double a = b.turn();
        for (int k = 0, n = great ? b.in(3, 5) : b.in(1, 3); k < n; k++) {
            a += Mth.TWO_PI / n * (0.7 + b.random().nextDouble() * 0.6);
            double far = h * 0.19 + 1.4 + b.random().nextDouble() * 1.4;
            int x = at.getX() + (int) Math.round(Math.cos(a) * far), z = at.getZ() + (int) Math.round(Math.sin(a) * far), g = b.ground(x, z, NONE), low = Math.max(3, (int) (h * (0.28 + b.random().nextDouble() * 0.38)));
            if (g != NONE && Math.abs(g - at.getY()) < 6) prong(b, new BlockPos(x, Math.min(g, at.getY() + 2), z), low, low * 0.17 + 0.8, tone, other);
        }
        // small crystals on its shoulders and in the snow at its foot
        for (int t = 0; t < (great ? 34 : 16); t++) {
            BlockPos q = at.offset(b.in(-6, 6), b.in(0, h - 1), b.in(-6, 6));
            if (!b.get(q).isAir()) continue;
            for (Direction d : Direction.values()) if (d != Direction.UP && b.get(q.relative(d)).is(SweetBlocks.ROCK_CANDY.get(tone).get()) && b.chance(0.5)) {
                b.open(q, cluster(tone, d.getOpposite()));
                break;
            }
        }
        for (int t = 0; t < 9; t++) {
            int x = at.getX() + b.in(-7, 7), z = at.getZ() + b.in(-7, 7), g = b.ground(x, z, NONE);
            BlockPos q = new BlockPos(x, g, z);
            if (g != NONE && soil(b.get(q))) {
                sweep(b, q, 1);
                b.open(q.above(), cluster(b.chance(0.8) ? tone : other, Direction.UP));
            }
        }
        return true;
    }

    private static void prong(Brush b, BlockPos foot, int h, double r, String tone, String other) {
        int e = (int) Math.ceil(r);
        double px = b.random().nextDouble() * 0.6 - 0.3, pz = b.random().nextDouble() * 0.6 - 0.3;
        for (int x = -e; x <= e; x++) for (int z = -e; z <= e; z++) {
            double d = Math.hypot(x + px, z + pz) / (r + 0.3);
            if (d > 1) continue;
            int top = (int) Math.round(h * Math.pow(1 - d, 0.75) * (0.86 + b.random().nextDouble() * 0.28));
            if (x == 0 && z == 0) top = h;
            if (top < 1) continue;
            BlockPos q = foot.offset(x, 0, z);
            int g = b.ground(q.getX(), q.getZ(), NONE), seam = b.in(0, 5), from = Math.min(g == NONE ? 0 : g - foot.getY(), 0);
            for (int y = Math.max(from, -6); y <= top; y++) {
                boolean pale = Math.floorMod(y + seam, 9) < (tone.equals("pink") ? 1 : 3);                      // other sugar in short lengths, as it has grown
                b.force(q.above(y), candy(pale ? other : tone));
            }
        }
    }

    // ------------------------------------------------------------------------- what else grows
    /** Pale pines on the slopes round the springs, and hardly any on the warm ground. */
    static boolean pine(Brush b) {
        BlockPos foot = b.at();
        BlockState s = b.get(foot);
        if (!land(b, foot) || !soil(s) || s.is(STONE.get()) || s.is(TURF.get()) || b.unevenness(1) > 3) return false;
        if (b.unevenness(6) < 4 && b.chance(0.86) || b.near(WATER, 5, -3, 3, 1)) return false;
        return Firs.frosted(b, b.in(8, 14));
    }

    // ------------------------------------------------------------------------- what the Survey has left out here
    static boolean wayside(Brush b) {
        BlockPos at = b.at();
        if (!land(b, at) || !soil(b.get(at)) || b.unevenness(3) > 3 || b.near(VENT, 5, -3, 4, 1) || b.near(WATER, 3, -2, 2, 1)) return false;
        Plan p = new Plan(b, at, b.side());
        switch (b.in(0, 7)) {
            case 0 -> stake(p);
            case 1 -> robe(p);
            case 2 -> mattresses(p);
            case 3 -> umbrella(p);
            case 4 -> tent(p);
            case 5 -> tripod(p);
            case 6 -> snowman(p);
            default -> boots(p);
        }
        p.finish();
        return true;
    }

    /** Brings a few blocks of ground to one height, with the snow swept off. */
    static void level(Plan p, int u0, int v0, int u1, int v1) {
        for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) {
            int g = high(p, u, v);
            if (g == NONE || Math.abs(g) > 4) continue;
            for (int y = Math.max(g, 0) + 3; y > 0; y--) p.clear(u, v, y);
            for (int y = g + 1; y <= 0; y++) p.put(u, v, y, y == 0 ? TURF.get() : Blocks.DIRT);
        }
    }

    private static final Supplier<Block> FENCE = () -> Blocks.SPRUCE_FENCE, SEAT = () -> Blocks.SPRUCE_STAIRS, PLANKS = () -> Blocks.SPRUCE_PLANKS;

    private static void stake(Plan p) {
        Brush b = p.b;
        p.open(0, 0, 1, FENCE);
        p.open(0, 0, 2, FENCE);
        p.open(0, 0, 3, Blocks.CARPET.pick(b.any(DyeColor.ORANGE, DyeColor.YELLOW, DyeColor.LIME)));
        Clutter.sign(b, p.at(1, 0, 1), p.ahead, "springs.stake_" + b.in(1, 5));
    }

    /** Somebody went in and has not come back for the towel. */
    private static void robe(Plan p) {
        Brush b = p.b;
        level(p, -2, -2, 2, 2);
        for (int u = -2; u <= 2; u++) for (int v = -1; v <= 1; v++) p.put(u, v, 0, PLANKS);
        p.open(-1, 0, 1, Brush.stairs(SEAT, p.ahead.getOpposite(), false));
        p.open(0, 0, 1, Blocks.CARPET.pick(b.any(DyeColor.YELLOW, DyeColor.LIME, DyeColor.PINK)));
        p.open(1, 0, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(1, 0, 1), "survey_bath");
        p.open(1, 0, 2, Plan.candles(b.in(1, 3)));
        for (int y = 1; y <= 2; y++) p.open(2, -1, y, FENCE);
        p.open(2, -1, 3, Blocks.LANTERN);
        Clutter.sign(b, p.at(-2, 1, 1), p.ahead, "springs.bath_" + b.in(1, 4));
    }

    /** They have carried out every mattress of the guest house, for when he comes down. */
    static void mattresses(Plan p) {
        Brush b = p.b;
        level(p, -4, -4, 4, 4);
        for (int u = -3; u <= 3; u++) for (int v = -3; v <= 3; v++) {
            double d = Math.hypot(u, v);
            if (d > 3.7) continue;
            p.put(u, v, 1, Blocks.WOOL.pick(d < 1.2 ? DyeColor.ORANGE : d < 2.4 ? DyeColor.WHITE : b.any(DyeColor.LIME, DyeColor.YELLOW, DyeColor.LIGHT_GRAY)));
            if (d > 2.6 && b.chance(0.3)) p.open(u, v, 2, Blocks.WOOL.pick(DyeColor.WHITE));
        }
        p.open(4, 3, 1, Blocks.LANTERN);
        Clutter.sign(b, p.at(0, 4, 1), p.ahead, "springs.land_" + b.in(1, 4));
    }

    /** Guaranteed dry on the inside. */
    static void umbrella(Plan p) {
        Brush b = p.b;
        DyeColor one = b.any(DyeColor.ORANGE, DyeColor.PURPLE, DyeColor.LIME), two = b.any(DyeColor.YELLOW, DyeColor.PINK);
        for (int y = 1; y <= 3; y++) p.open(0, 0, y, FENCE);
        for (int u = -2; u <= 2; u++) for (int v = -2; v <= 2; v++) if (Math.abs(u) + Math.abs(v) < 4) p.open(u, v, u == 0 && v == 0 ? 5 : 4, Math.max(Math.abs(u), Math.abs(v)) < 2 && (u != 0 || v != 0) ? Blocks.WOOL.pick(one).defaultBlockState()
            : u == 0 && v == 0 ? Blocks.CARPET.pick(two).defaultBlockState() : Blocks.CARPET.pick((u + v) % 2 == 0 ? one : two).defaultBlockState());
        p.open(0, 0, 4, Blocks.WOOL.pick(two));
        p.open(1, 0, 1, Brush.stairs(SEAT, p.right, false));
        p.open(-1, 0, 1, Brush.stairs(SEAT, p.right.getOpposite(), false));
        Clutter.sign(b, p.at(0, 1, 1), p.ahead, "springs.umbrella_" + b.in(1, 3));
    }

    private static void tent(Plan p) {
        Brush b = p.b;
        level(p, -3, -4, 4, 4);
        Clutter.tent(p, 0, -1, 1, () -> Blocks.WOOL.pick(DyeColor.LIGHT_GRAY), "survey_tent");
        Clutter.fire(p, 0, 3, 1, false);
        p.open(3, -2, 1, Clutter.crate());
        p.open(3, 1, 1, Blocks.CAULDRON);
        p.open(3, 2, 1, FENCE);
        p.open(3, 2, 2, Blocks.LANTERN);
        Clutter.sign(b, p.at(2, 3, 1), p.ahead, "springs.tent_" + b.in(1, 4));
    }

    /** An instrument on three legs that points where nobody has looked before: straight up. */
    private static void tripod(Plan p) {
        Brush b = p.b;
        level(p, -2, -2, 2, 2);
        for (int[] leg : new int[][] {{-1, -1}, {1, -1}, {0, 1}}) p.open(leg[0], leg[1], 1, FENCE);
        p.put(0, 0, 2, Plan.slab(() -> Blocks.SPRUCE_SLAB, false));
        for (int[] leg : new int[][] {{-1, -1}, {1, -1}, {0, 1}}) p.open(leg[0], leg[1], 2, Plan.slab(() -> Blocks.SPRUCE_SLAB, false));
        p.put(0, 0, 3, Blocks.LIGHTNING_ROD.waxed().oxidized());
        p.open(2, 0, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(2, 0, 1), "survey_tent");
        p.open(2, 0, 2, CocoaValley.mugs(b, false));
        Clutter.sign(b, p.at(-1, 2, 1), p.ahead, "springs.tripod_" + b.in(1, 3));
    }

    /** It has been standing too near the warm ground. */
    private static void snowman(Plan p) {
        p.put(0, 0, 1, Blocks.SNOW_BLOCK);
        p.open(0, 0, 2, Plan.drift(5));
        p.open(1, 0, 1, Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, p.ahead));
        for (int u = -1; u <= 1; u++) for (int v = -1; v <= 1; v++) p.open(u, v, 1, Plan.drift(p.b.in(2, 4)));
        Clutter.sign(p.b, p.at(0, 2, 1), p.ahead, "springs.snowman");
    }

    private static void boots(Plan p) {
        Brush b = p.b;
        level(p, -1, -1, 1, 1);
        p.put(0, 0, 0, STONE);
        p.open(0, 0, 1, Blocks.CARPET.pick(DyeColor.BROWN));
        Clutter.sign(b, p.at(0, 1, 1), p.ahead, "springs.boots_" + b.in(1, 3));
        p.open(1, 0, 1, Clutter.crate());
    }
}
