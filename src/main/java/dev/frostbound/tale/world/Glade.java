package dev.frostbound.tale.world;

import com.google.common.base.Suppliers;
import dev.frostbound.block.Crowns;
import dev.frostbound.block.HangingDecorBlock;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.sweet.SweetBlocks;
import dev.frostbound.tale.ArchiveBlocks;
import dev.frostbound.tale.StarBlocks;
import dev.frostbound.worldgen.FrostboundBiomes;
import dev.frostbound.worldgen.feature.FeatureUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The Heaven-Touched Solstice Glade: a hollow among the firs where the sky is thin and its light comes down to the ground. There are very few of them, always in the middle of a deep
 * forest, and no map knows them: what is here lays itself over the forest that has grown before, sky, snow and all.
 * <p>Everything in the hollow is thought out once, for the whole glade, and every chunk then takes its share of it. So a tree may be as wide as it likes.
 */
final class Glade {
    private static final int NONE = Settlement.NONE;
    /** The hollow with the trees round it, and how far away the forest begins to feel it. */
    private static final int RING = 37, REACH = 78, MARGIN = 6;
    private static final List<ResourceKey<Biome>> FORESTS = List.of(FrostboundBiomes.FROSTED_PINE_VALLEY, FrostboundBiomes.STARLIGHT_TINSEL_CANOPY, FrostboundBiomes.STAINED_GLASS_CATHEDRAL_GLADE);

    static final Town TOWN = new Town(new Settlement.Kind(null, 896, REACH + 8, 90, 0.85, 9107L, Glade::fit), 9, b -> flag(b.random().nextDouble()), () -> Blocks.SPRUCE_FENCE, () -> Blocks.LANTERN, s -> new Town.Lot[] {
        new Town.Lot(49, -21, 8, Glade::hut), new Town.Lot(-61, trail(-61) - 5, 4, Glade::rest), new Town.Lot(62, trail(62) + 5, 4, Glade::rest)});

    private Glade() {}

    // ------------------------------------------------------------------------- where it lies
    private static boolean wooded(Settlement.Land land, int x, int z) {
        for (ResourceKey<Biome> forest : FORESTS) if (land.is(x, z, forest)) return true;
        return false;
    }

    /** Deep in a forest, on ground that is nearly even, and nothing else anywhere near. It looks down the slope, so the great pine stands against the sky. */
    private static Settlement.Site fit(Settlement.Land land, int x, int z, long seed) {
        if (!wooded(land, x, z)) return null;
        for (int k = 0; k < 8; k++) if (!wooded(land, x + (int) (54 * Math.cos(k * Mth.PI / 4)), z + (int) (54 * Math.sin(k * Mth.PI / 4)))) return null;
        int mid = land.height(x, z), low = mid, high = mid, least = Integer.MAX_VALUE;
        if (mid < 67 || mid > 150) return null;
        Direction front = Direction.SOUTH;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int sum = 0;
            for (int far = 13; far <= 26; far += 13) for (int side = -1; side <= 1; side++) {
                int y = land.height(x + d.getStepX() * far + d.getStepZ() * side * far * 2 / 3, z + d.getStepZ() * far + d.getStepX() * side * far * 2 / 3);
                low = Math.min(low, y);
                high = Math.max(high, y);
                if (high - low > (far == 13 ? 7 : 12) || low < 65) return null;
                sum += y;
            }
            if (sum < least) {
                least = sum;
                front = d;
            }
        }
        if (!Minster.alone(land.level().getLevel(), land.biomes(), new BlockPos(x, mid, z), true)) return null;
        return new Settlement.Site(new BlockPos(x, Math.min(mid, (low + high) / 2) - 1, z), front, new int[0], seed);
    }

    // ------------------------------------------------------------------------- its shape
    private static double hash(long seed, int a, int b, int c) {
        return DeadZone.hash(seed, a, b, c);
    }

    /** How far out this place lies; the edge of the hollow is no circle. */
    private static double far(Settlement.Site s, double u, double v) {
        double a = Math.atan2(v, u), p = (s.seed() & 1023) / 163.0;
        return Math.hypot(u * 0.95, v) - 1.3 * Math.sin(3 * a + p) - 0.8 * Math.sin(5 * a - p);
    }

    /** The height of the ground: a level floor, two steps up to the rim, and from there on more and more of the land as it was. */
    private static int level(Settlement.Site s, int u, int v, int land) {
        double r = far(s, u, v), span = (r - 21) * 0.55;
        int floor = s.heart().getY();
        return r < 13.5 ? floor : r < 17 ? floor + 1 : r < 21 ? floor + 2 : (int) Math.round(Math.clamp(land, floor + 2 - span, floor + 2 + span));
    }

    /** Two trails, one from either side: out of the forest, under the arches and to the light. This is how far in front of the middle they run. */
    private static int trail(int u) {
        double a = Math.abs(u);
        return (int) Math.round(6.5 * Math.sin(Math.min(a / 13, 1) * Mth.HALF_PI) + (a > 20 ? 2.4 * Math.sin((a - 20) * 0.16) : 0));
    }

    /** The distance to the nearest path. */
    private static double path(int u, int v) {
        double d = Math.abs(u) <= 60 ? Math.abs(v - trail(u)) : 99;
        d = Math.min(d, Math.max(0, Math.hypot(u, v) - 3.4));
        d = Math.min(d, Abbey.segment(u, v, 0, 0, 0, -14) + 0.4);
        return Math.min(d, Abbey.segment(u, v, 30, trail(30), 43, -17) + 0.3);
    }

    private static BlockState flag(double luck) {
        return (luck < 0.46 ? Blocks.MOSSY_COBBLESTONE : luck < 0.62 ? Blocks.COBBLESTONE : luck < 0.78 ? Blocks.GRAVEL : ArchiveBlocks.SNOW_DUSTED_FLAGSTONE.get()).defaultBlockState();
    }

    // ------------------------------------------------------------------------- the whole of it
    private static final Map<Long, Supplier<Scene>> SCENES = new ConcurrentHashMap<>();

    /** All that grows and stands in the hollow, before it is there. */
    private static final class Scene {
        private static final Supplier<Block> LOG = () -> Blocks.SPRUCE_LOG;
        private final Settlement.Site s;
        private final Settlement.Land land;
        private final RandomSource random;
        private final Map<BlockPos, BlockState> all = new HashMap<>();
        final Map<BlockPos, String> words = new HashMap<>();
        /** Where a string of little lamps goes: middle, height, how far out, where it begins and how far round it reaches. */
        private final List<double[]> strings = new ArrayList<>();
        final Map<Long, List<Map.Entry<BlockPos, BlockState>>> chunks = new HashMap<>();

        Scene(WorldGenLevel level, Settlement.Site s) {
            this.s = s;
            land = Settlement.land(level);
            random = s.random(1);
            pine(0, -20, 39, 9.6);
            ring();
            for (int side = -1; side <= 1; side += 2) {
                arch(side * 14, 6, 5, side, 2);
                arch(side * 20, 5, 4, side, 1);
            }
            gifts();
            along();
            thin();
            strings.forEach(this::string);
            put(0, 0, floor() + 1, SweetBlocks.CELESTIAL_LIGHT_BEAM.get().defaultBlockState());
            snow();
            for (var e : all.entrySet()) chunks.computeIfAbsent(ChunkPos.pack(e.getKey()), k -> new ArrayList<>()).add(e);
        }

        private int in(int least, int most) {
            return least + random.nextInt(most - least + 1);
        }

        private boolean chance(double p) {
            return random.nextDouble() < p;
        }

        private int floor() {
            return s.heart().getY();
        }

        private int ground(int u, int v) {
            BlockPos q = s.at(u, v, 0);
            return level(s, u, v, land.height(q.getX(), q.getZ()));
        }

        private void put(int u, int v, int y, BlockState state) {
            all.put(s.at(u, v, y), state);
        }

        private void leaf(int u, int v, int y, BlockState leaves) {
            all.putIfAbsent(s.at(u, v, y), leaves);
        }

        // ---- trees
        private static BlockState needles() {
            return Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        }

        private static BlockState stars() {
            return SweetBlocks.STAR_BLOSSOM_LEAVES.get().defaultBlockState();
        }

        /** One bough: a disc of needles with a ragged edge, whose outermost twigs hang a little. */
        private void bough(double mu, double mv, int y, double r, double turn, boolean hangs) {
            int e = (int) Math.ceil(r + 1);
            for (int x = -e; x <= e; x++) for (int z = -e; z <= e; z++) {
                int u = (int) Math.floor(mu + 0.5) + x, v = (int) Math.floor(mv + 0.5) + z;
                double d = Math.hypot(u - mu, v - mv), a = Math.atan2(z, x), edge = r + 0.45 * Math.sin(4 * a + turn) + 0.25 * Math.sin(7 * a - turn);
                if (d > edge) continue;
                leaf(u, v, y, chance(0.10) ? ModBlocks.FAIRY_LIGHT_SPRUCE_LEAVES.get().defaultBlockState() : needles());
                if (hangs && d > edge - 1.0 && chance(0.4)) leaf(u, v, y - 1, needles());
            }
        }

        /** Stars that have come out at the edge of a bough, two or three together. */
        private void blossoms(double mu, double mv, int y, double r, double share) {
            for (int k = 0, n = (int) Math.round(r * share + random.nextDouble() * 0.8); k < n; k++) {
                double a = random.nextDouble() * Mth.TWO_PI;
                int u = (int) Math.round(mu + Math.cos(a) * (r - 0.3)), v = (int) Math.round(mv + Math.sin(a) * (r - 0.3));
                put(u, v, y, stars());
                if (chance(0.6)) put(u, v, y - 1, stars());
                if (chance(0.5)) {
                    Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                    put(u + d.getStepX(), v + d.getStepZ(), y, stars());
                }
            }
        }

        /** A lantern on a chain below the edge of a bough. */
        private void lamp(double mu, double mv, int y, double r, int links) {
            double a = random.nextDouble() * Mth.TWO_PI;
            int u = (int) Math.round(mu + Math.cos(a) * (r - 0.9)), v = (int) Math.round(mv + Math.sin(a) * (r - 0.9));
            leaf(u, v, y, needles());
            for (int k = 1; k <= links; k++) put(u, v, y - k, Brush.CHAIN);
            put(u, v, y - links - 1, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }

        /** Little lamps on a wire, laid round the rim of a bough. It climbs on the twigs there are. */
        private void string(double[] at) {
            int e = (int) Math.ceil(at[3] + 3), y = (int) at[2];
            Map<BlockPos, BlockState> wire = new HashMap<>();
            for (int x = -e; x <= e; x++) for (int z = -e; z <= e; z++) {
                int u = (int) Math.round(at[0]) + x, v = (int) Math.round(at[1]) + z;
                if (Math.hypot(x, z) < at[3] - 1.6 || Mth.positiveModulo(Math.atan2(z, x) - at[4], Mth.TWO_PI) > at[5] || all.containsKey(s.at(u, v, y))) continue;
                BlockState lamps = ModBlocks.STRING_LIGHTS.get().defaultBlockState();
                boolean any = false;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockState bough = all.get(s.at(u, v, y).relative(d));
                    if (bough == null || !FeatureUtil.isFoliage(bough)) continue;
                    lamps = lamps.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d), true);
                    any = true;
                }
                if (any) wire.put(s.at(u, v, y), lamps);
            }
            all.putAll(wire);
        }

        private void fir(int u, int v, int h, double widest, double share) {
            int y0 = ground(u, v), from = in(4, 5);
            for (int y = -3; y < h - 1; y++) put(u, v, y0 + y, Brush.pillar(LOG, Direction.Axis.Y));
            double turn = random.nextDouble() * 6;
            for (int y = from; y < h; y += 3) {
                double r = widest * Math.pow(1 - (double) (y - from) / (h - from + 2), 0.85) + 0.8;
                bough(u, v, y0 + y, r, turn + y, true);
                bough(u, v, y0 + y + 1, Math.max(1, r * 0.66), turn - y, false);
                if (y > h / 3) bough(u, v, y0 + y + 2, Math.max(1, r * 0.4), turn, false);
                blossoms(u, v, y0 + y, r, share);
                if (share > 0.3 && y < h * 2 / 3 && r > 2.2 && chance(0.55)) strings.add(new double[] {u, v, y0 + y, r, Math.atan2(-v, -u) - 1.5 + random.nextDouble(), 2.2 + random.nextDouble()});
                if (y < h / 2 && r > 2.6 && chance(0.75)) lamp(u, v, y0 + y, r, in(1, 2));
            }
            leaf(u, v, y0 + h - 1, needles());
            leaf(u, v, y0 + h, needles());
            leaf(u, v, y0 + h + 1, needles());
            BlockPos foot = s.at(u, v, y0);
            Crowns.settle(foot.offset(-9, 1, -9), foot.offset(9, h + 2, 9), all::get, all::put);
        }

        /** The Solstice Pine: twice as high as any other. Whoever has left a wish has hung it on its lowest boughs. */
        private void pine(int u, int v, int h, double widest) {
            int y0 = ground(u, v), from = 6;
            for (int a = -1; a <= 1; a++) for (int c = -1; c <= 1; c++) {
                int top = a == 0 && c == 0 ? h - 1 : a == 0 || c == 0 ? h * 3 / 5 : h * 2 / 5;
                for (int y = -4; y < top; y++) put(u + a, v + c, y0 + y, Brush.pillar(LOG, Direction.Axis.Y));
                if (chance(0.5)) put(u + a * 2, v + c * 2, y0 + 1, Brush.pillar(LOG, Direction.Axis.Y));
            }
            for (int y = from; y < h; y += 4) {
                double r = widest * Math.pow(1 - (double) (y - from) / (h - from + 2), 0.9) + 0.9;
                bough(u, v, y0 + y, r, y, true);
                bough(u, v, y0 + y + 1, Math.max(1.2, r * 0.78), -y, false);
                bough(u, v, y0 + y + 2, Math.max(1, r * 0.5), y * 2, false);
                bough(u, v, y0 + y + 3, Math.max(1, r * 0.3), 0, false);
                blossoms(u, v, y0 + y, r, 0.95);
                if (r > 1.8) strings.add(new double[] {u, v, y0 + y, r, y * 0.32, 4.1});
                for (int k = 0; k < (r > 5 ? 3 : r > 3 ? 1 : 0); k++) lamp(u, v, y0 + y, r, in(1, 2));
            }
            for (int y = h; y <= h + 1; y++) leaf(u, v, y0 + y, needles());
            for (Direction d : Direction.Plane.HORIZONTAL) put(u + d.getStepX(), v + d.getStepZ(), y0 + h + 2, stars());
            put(u, v, y0 + h + 2, stars());
            put(u, v, y0 + h + 3, stars());
            put(u, v, y0 + h + 4, StarBlocks.CELESTIAL_STAR_CRYSTAL.get().defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP));
            int wish = 0;
            for (int[] way : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {1, 1}, {-1, 1}}) {
                boolean aslant = way[0] != 0 && way[1] != 0;
                Direction along = way[0] != 0 ? s.side() : s.front();
                for (int k = 2; k <= (aslant ? 5 : 7); k++) {
                    put(u + way[0] * k, v + way[1] * k, y0 + 5, Brush.pillar(LOG, along.getAxis()));
                    if (aslant) put(u + way[0] * k, v + way[1] * (k - 1), y0 + 5, Brush.pillar(LOG, along.getAxis()));
                    if (wish < 8 && (aslant ? k == 4 : k == 4 || k == 7)) {
                        BlockPos at = s.at(u + way[0] * k, v + way[1] * k, y0 + 4);
                        all.put(at, Blocks.SPRUCE_HANGING_SIGN.defaultBlockState().setValue(CeilingHangingSignBlock.ROTATION, RotationSegment.convertToSegment(s.front())));
                        words.put(at, "glade.wish_" + ++wish);
                    }
                }
            }
            BlockPos foot = s.at(u, v, y0);
            Crowns.settle(foot.offset(-13, 1, -13), foot.offset(13, h + 1, 13), all::get, all::put);
        }

        private void ring() {
            for (int k = 0; k < 24; k++) {
                double a = (k + 0.5 * random.nextDouble()) * Mth.TWO_PI / 24, r = 26 + k % 3 * 2.6 + random.nextDouble() * 1.8;
                int u = (int) Math.round(Math.cos(a) * r), v = (int) Math.round(Math.sin(a) * r);
                if (path(u, v) < 4 || Math.abs(u) < 14 && v < -10 && v > -33 || Math.abs(u) < 7 && v > 0) continue;
                fir(u, v, in(18, 27), 3.8 + random.nextDouble() * 1.6, 0.55);
            }
            for (int k = 0; k < 26; k++) {                                                                           // and the forest behind them, darker
                double a = (k + random.nextDouble()) * Mth.TWO_PI / 26, r = 40 + random.nextDouble() * 15;
                int u = (int) Math.round(Math.cos(a) * r), v = (int) Math.round(Math.sin(a) * r);
                if (path(u, v) < 4 || Math.max(Math.abs(u - 49), Math.abs(v + 21)) < 14) continue;
                fir(u, v, in(15, 24), 3.4 + random.nextDouble() * 1.3, 0.2 * (1 - (r - 40) / 18));
            }
        }

        // ---- what somebody has built, or not
        /** A bow of golden ribbon over the trail, stepped like everything that is made of blocks. */
        private void arch(int u, int half, int pillar, int side, int deep) {
            int mid = trail(u), y0 = Math.min(ground(u, mid - half), Math.min(ground(u, mid), ground(u, mid + half)));
            int[] rise = {0, 2, 3, 4, 4, 5, 5};
            BlockState gold = SweetBlocks.GOLDEN_RIBBON_BLOCK.get().defaultBlockState();
            for (int dv = -half; dv <= half; dv++) for (int k = 0; k < deep; k++) {
                int in = half - Math.abs(dv), top = pillar + rise[in], from = in == 0 ? -2 : pillar + rise[in - 1];
                for (int y = from; y <= top; y++) put(u + side * k, mid + dv, y0 + y, gold);
                if (in == 0 && k == 0) put(u + side * k, mid + dv, y0 + top, gold);
                if (k == 0 && (dv == 0 || Math.abs(dv) == half - 3)) {
                    put(u, mid + dv, y0 + from - 1, Brush.CHAIN);
                    put(u, mid + dv, y0 + from - 2, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
                }
            }
        }

        /** Living ribbon that has come up through the snow and lifts a present, each to another height. */
        private void gifts() {
            Block[] wraps = {ModBlocks.RED_GIFT_BLOCK.get(), ModBlocks.GREEN_GIFT_BLOCK.get(), ModBlocks.GOLD_GIFT_BLOCK.get(), ModBlocks.BLUE_GIFT_BLOCK.get()};
            int[] order = {0, 1, 0, 2, 1, 3, 0, 1, 2, 0, 3, 1};
            List<int[]> taken = new ArrayList<>();
            for (int k = 0; k < 90 && taken.size() < 21; k++) {
                double a = k * 2.399963, r = 7 + 14.5 * ((k * 0.618034) % 1);
                int u = (int) Math.round(Math.cos(a) * r), v = (int) Math.round(Math.sin(a) * r);
                if (path(u, v) < 2.4 || Math.hypot(u, v + 20) < 8 || Math.abs(u) < 4 && v > 5 || taken.stream().anyMatch(t -> Math.hypot(t[0] - u, t[1] - v) < 4.2)) continue;
                boolean blocked = false;
                int y0 = ground(u, v), h = in(2, 5);
                for (int y = 1; y <= h + 1; y++) blocked |= all.containsKey(s.at(u, v, y0 + y));
                if (blocked) continue;
                for (int y = 1; y <= h; y++) put(u, v, y0 + y, SweetBlocks.RIBBON_VINE.get().defaultBlockState());
                put(u, v, y0 + h + 1, wraps[order[taken.size() % order.length]].defaultBlockState());
                taken.add(new int[] {u, v});
            }
        }

        private void light(int u, int v, boolean post) {
            int y0 = ground(u, v);
            for (int y = 1; y <= (post ? 2 : 0); y++) put(u, v, y0 + y, Blocks.SPRUCE_FENCE.defaultBlockState());
            put(u, v, y0 + (post ? 3 : 1), Blocks.LANTERN.defaultBlockState());
        }

        /** Lanterns and little piles of stones along the trails, one stone from everybody who has come by. */
        private void along() {
            for (int side = -1; side <= 1; side += 2) {
                for (int u : new int[] {5, 11}) light(side * u, trail(u) + (u == 5 ? 3 : -3), false);
                for (int u : new int[] {27, 41, 55}) light(side * u, trail(u) + (u == 41 ? -3 : 3), true);
                for (int u : new int[] {24, 34, 48}) {
                    int v = trail(u) + (u == 34 ? 3 : -3), y0 = ground(side * u, v);
                    for (int y = 1; y <= in(1, 2); y++) put(side * u, v, y0 + y, Blocks.MOSSY_COBBLESTONE_WALL.defaultBlockState());
                    int top = 1;
                    while (all.containsKey(s.at(side * u, v, y0 + top))) top++;
                    put(side * u, v, y0 + top, Plan.candles(in(1, 3)));
                }
            }
            for (int[] seat : new int[][] {{-6, 5}, {6, -5}, {-7, -4}}) {                                              // logs to sit on, turned to the light
                int y0 = ground(seat[0], seat[1]);
                boolean u = Math.abs(seat[0]) < Math.abs(seat[1]);
                for (int k = 0; k < 2; k++) if (path(seat[0] + (u ? k : 0), seat[1] + (u ? 0 : k)) > 1.4)
                    put(seat[0] + (u ? k : 0), seat[1] + (u ? 0 : k), y0 + 1, Brush.pillar(() -> Blocks.STRIPPED_SPRUCE_LOG, (u ? s.side() : s.front()).getAxis()));
            }
        }

        /** Two stones in the ground on the open side. Somebody has measured out where a gate would go. */
        private void thin() {
            int y0 = floor();
            for (int u = -3; u <= 2; u++) put(u, 11, y0, u == -2 || u == 1 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Blocks.MOSSY_STONE_BRICKS.defaultBlockState());
            BlockPos at = s.at(4, 11, y0 + 1);
            all.put(at, Blocks.SPRUCE_SIGN.defaultBlockState().setValue(net.minecraft.world.level.block.StandingSignBlock.ROTATION, RotationSegment.convertToSegment(s.front())));
            words.put(at, "glade.thin");
        }

        /** It has snowed since. */
        private void snow() {
            Map<Long, BlockPos> tops = new HashMap<>();
            for (BlockPos p : all.keySet()) tops.merge(BlockPos.asLong(p.getX(), 0, p.getZ()), p, (a, b) -> a.getY() >= b.getY() ? a : b);
            for (BlockPos p : tops.values()) {
                BlockState top = all.get(p);
                if (p.getY() > floor() + 1 && (FeatureUtil.isFoliage(top) && !top.is(SweetBlocks.STAR_BLOSSOM_LEAVES.get()) || top.is(SweetBlocks.GOLDEN_RIBBON_BLOCK.get()))) all.put(p.above(), Blocks.SNOW.defaultBlockState());
            }
        }
    }

    // ------------------------------------------------------------------------- one chunk
    static boolean build(Brush b) {
        int x0 = b.at().getX() & ~15, z0 = b.at().getZ() & ~15;
        Settlement.Site s = Settlement.near(b.level(), TOWN.kind, x0 + 8, z0 + 8, REACH + 8);
        if (s == null) return false;
        air(b, s, x0, z0);
        if (SCENES.size() > 12) SCENES.clear();
        Scene scene = SCENES.computeIfAbsent(s.seed(), k -> Suppliers.memoize(() -> new Scene(b.level(), s))).get();
        Brush here = b.moved(new BlockPos(x0 + 8, s.heart().getY(), z0 + 8));
        boolean near = false;
        for (int x = x0 - MARGIN; x < x0 + 16 + MARGIN; x++) for (int z = z0 - MARGIN; z < z0 + 16 + MARGIN; z++) near |= hollow(here, s, x, z);
        if (near) orphans(here, s, x0, z0);
        for (int cx = -1; cx <= 1; cx++) for (int cz = -1; cz <= 1; cz++) for (var e : scene.chunks.getOrDefault(ChunkPos.pack((x0 >> 4) + cx, (z0 >> 4) + cz), List.of())) {
            BlockPos p = e.getKey();
            if (p.getX() < x0 - MARGIN || p.getX() >= x0 + 16 + MARGIN || p.getZ() < z0 - MARGIN || p.getZ() >= z0 + 16 + MARGIN) continue;
            BlockState now = here.get(p), then = e.getValue();
            boolean inside = Math.hypot(s.u(p.getX(), p.getZ()), s.v(p.getX(), p.getZ())) < RING;
            if (!inside && !(here.isOpen(p) || now.is(Blocks.SNOW) || then.is(BlockTags.LOGS) && FeatureUtil.isFoliage(now))) continue;
            FeatureUtil.setForce(here.level(), p, then);
            String words = scene.words.get(p);
            if (words != null) Clutter.write(here, p, words);
        }
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) approach(here, s, x, z);
        return true;
    }

    private static void air(Brush b, Settlement.Site s, int x0, int z0) {
        Holder<Biome> glade = b.level().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(FrostboundBiomes.HEAVEN_TOUCHED_SOLSTICE_GLADE);
        ChunkAccess chunk = b.level().getChunk(x0 >> 4, z0 >> 4);
        int deepest = s.heart().getY() - 24;
        chunk.fillBiomes((bx, by, bz) -> by >= deepest && far(s, s.u(Mth.floor(bx), Mth.floor(bz)), s.v(Mth.floor(bx), Mth.floor(bz))) < 56 ? glade : chunk.getBiome(bx, by, bz));
    }

    /** One column of the hollow: whatever has grown here goes, the ground is laid, and what belongs on it comes up. */
    private static boolean hollow(Brush b, Settlement.Site s, int x, int z) {
        int u = s.u(x, z), v = s.v(x, z);
        if (Math.hypot(u, v) >= RING) return false;
        int g = b.ground(x, z, NONE);
        if (g == NONE) return true;
        int t = level(s, u, v, g);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, 0, z);
        for (int y = Math.max(b.level().getHeight(Heightmap.Types.WORLD_SURFACE, x, z), t + 2); y > t; y--) if (!b.get(p.setY(y)).isAir()) FeatureUtil.setForce(b.level(), p, Brush.AIR);
        for (int y = Math.min(g, t) - 3; y < t; y++) if (y > g || !b.get(p.setY(y)).canOcclude() || y >= t - 2) FeatureUtil.setForce(b.level(), p.setY(y), Blocks.DIRT.defaultBlockState());
        double path = path(u, v), luck = hash(s.seed(), x, 1, z), kind = hash(s.seed(), x, 2, z);
        BlockPos on = new BlockPos(x, t, z);
        if (path < 1.3 || path < 2.4 && luck < 0.5) {
            FeatureUtil.setForce(b.level(), on, flag(kind));
            Direction out = u > 0 ? s.side() : s.side().getOpposite();
            BlockPos next = on.relative(out);
            int land = b.ground(next.getX(), next.getZ(), NONE);
            if (Math.abs(u) > 9 && path < 1.3 && land != NONE && level(s, u + (u > 0 ? 1 : -1), v, land) == t + 1) FeatureUtil.setForce(b.level(), on.above(), Brush.stairs(() -> Blocks.MOSSY_COBBLESTONE_STAIRS, out, false));
            else if (path > 1 && luck < 0.12) FeatureUtil.setForce(b.level(), on.above(), Blocks.SNOW.defaultBlockState());
            return true;
        }
        double warm = Math.max(0, 1 - Math.hypot(u, v) / 12) * 0.10 + (path < 4 ? 0.07 : 0);
        Block plant = luck < 0.035 + warm ? SweetBlocks.GOLDEN_SNOW_CROCUS.get() : luck < 0.075 + warm ? SweetBlocks.FROST_CRYSTAL_TUFT.get() : luck < 0.14 + warm ? ModBlocks.FROSTED_FERN.get() : null;
        boolean snow = plant == null && DeadZone.field(s.seed(), x / 7.0, z / 7.0, 3) * 0.8 + 0.2 * kind > 0.26;
        FeatureUtil.setForce(b.level(), on, Blocks.GRASS_BLOCK.defaultBlockState().setValue(BlockStateProperties.SNOWY, snow));
        if (plant != null) FeatureUtil.setForce(b.level(), on.above(), plant.defaultBlockState());
        else if (snow) FeatureUtil.setForce(b.level(), on.above(), Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, kind > 0.9 && path > 3 ? 2 : 1));
        return true;
    }

    /** Boughs outside the hollow whose trunk stood in it. */
    private static void orphans(Brush b, Settlement.Site s, int x0, int z0) {
        List<int[]> trunks = new ArrayList<>();
        for (int x = x0 - MARGIN; x < x0 + 16 + MARGIN; x++) for (int z = z0 - MARGIN; z < z0 + 16 + MARGIN; z++) {
            double r = Math.hypot(s.u(x, z), s.v(x, z));
            if (r < RING || r > RING + 14) continue;
            int g = b.ground(x, z, NONE);
            if (g != NONE && b.get(new BlockPos(x, g + 2, z)).is(BlockTags.LOGS)) trunks.add(new int[] {x, z});
        }
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) {
            double r = Math.hypot(s.u(x, z), s.v(x, z));
            if (r < RING || r > RING + 6) continue;
            int i = x, j = z;
            if (trunks.stream().anyMatch(t -> Math.hypot(t[0] - i, t[1] - j) < 4.6)) continue;
            int top = b.level().getHeight(Heightmap.Types.WORLD_SURFACE, x, z), g = b.ground(x, z, NONE);
            for (int y = top; g != NONE && y > g + 1; y--) {
                BlockState now = b.get(p.set(x, y, z));
                boolean loose = now.getBlock() instanceof HangingDecorBlock && b.get(p.above()).isAir();                     // tinsel whose bough has just gone
                if (loose || FeatureUtil.isFoliage(now) || now.is(Blocks.SNOW) && y > g + 2) FeatureUtil.setForce(b.level(), p, Brush.AIR);
            }
        }
    }

    /** Outside: flagstones that are lost and found again, crocuses beside them, and a star here and there in the trees, more of them the nearer the glade is. */
    private static void approach(Brush b, Settlement.Site s, int x, int z) {
        int u = s.u(x, z), v = s.v(x, z);
        double r = Math.hypot(u, v), luck = hash(s.seed(), x, 4, z), path = path(u, v);
        if (r < RING || r > REACH) return;
        double nearness = 1 - (r - RING) / (REACH - RING);
        int g = b.ground(x, z, NONE);
        if (g == NONE) return;
        BlockPos on = new BlockPos(x, g, z);
        BlockState over = b.get(on.above());
        if (path < 5 && DeadZone.soil(b.get(on)) && (b.isOpen(on.above()) || over.is(Blocks.SNOW))) {
            if (path < 1.5 && luck < 0.45 + 0.5 * nearness) {
                FeatureUtil.setForce(b.level(), on, flag(hash(s.seed(), x, 2, z)));
                FeatureUtil.setForce(b.level(), on.above(), Brush.AIR);
            } else if (path > 1.5 && luck < 0.05 + 0.10 * nearness) FeatureUtil.setForce(b.level(), on.above(), (luck < 0.10 ? SweetBlocks.GOLDEN_SNOW_CROCUS : SweetBlocks.FROST_CRYSTAL_TUFT).get().defaultBlockState());
        }
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = b.level().getHeight(Heightmap.Types.WORLD_SURFACE, x, z); y > g + 1; y--) {
            if (hash(s.seed(), x >> 1, y >> 1, z >> 1) > 0.10 * nearness || !FeatureUtil.isFoliage(b.get(p.set(x, y, z)))) continue;
            boolean edge = false;
            for (Direction d : Direction.Plane.HORIZONTAL) edge |= b.get(p.relative(d)).isAir();
            if (edge) FeatureUtil.setForce(b.level(), p, Scene.stars());
        }
    }

    // ------------------------------------------------------------------------- what lies round it
    private static final Supplier<Block> SEAT = () -> Blocks.SPRUCE_STAIRS;
    private static final House.Style STYLE = new House.Style(b -> b.any(Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE).defaultBlockState(), b -> Blocks.SPRUCE_PLANKS.defaultBlockState(), () -> Blocks.SPRUCE_LOG, () -> Blocks.SPRUCE_PLANKS, SEAT,
        () -> Blocks.SPRUCE_SLAB, () -> Blocks.SPRUCE_FENCE, () -> Blocks.DARK_OAK_STAIRS, () -> Blocks.DARK_OAK_SLAB, () -> Blocks.DARK_OAK_PLANKS, () -> Blocks.SPRUCE_DOOR, () -> Blocks.SPRUCE_TRAPDOOR, () -> Blocks.LANTERN, 0);

    /** One room, one bed and two chairs. */
    private static void hut(Plan at, Brush b, Settlement.Site s) {
        Plan p = Survey.inward(at, s);
        Town.terrace(p, -7, -6, 7, 8);
        House h = new House(p, STYLE).iced().lived().wing(-4, -3, 4, 3, 1).shed(-7, -2, -5, 2).raise();
        h.door(-1, 3).hearth(4, 0, true).windows(1.0);
        h.keep(1, 0, 1, Plan.counter(() -> Blocks.SPRUCE_SLAB)).keep(1, -1, 1, Brush.stairs(SEAT, p.ahead.getOpposite(), false)).keep(1, 1, 1, Brush.stairs(SEAT, p.ahead, false));
        p.put(1, 0, 2, CocoaValley.mugs(b, false));
        Clutter.plaque(b, p.at(1, 2, 2), p.ahead.getOpposite(), "glade.chair");
        BlockState bed = Blocks.BED.pick(DyeColor.GREEN).defaultBlockState().setValue(BedBlock.FACING, p.right.getOpposite());
        h.keep(-2, -2, 1, bed.setValue(BedBlock.PART, BedPart.FOOT)).keep(-3, -2, 1, bed.setValue(BedBlock.PART, BedPart.HEAD));
        h.keep(-3, -1, 1, Clutter.barrel(Direction.UP)).keep(-3, 2, 1, Blocks.BOOKSHELF.defaultBlockState()).keep(-3, 2, 2, Blocks.BOOKSHELF.defaultBlockState()).keep(-3, 1, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(-3, 1, 1), "hermit_hut");
        p.open(-3, -1, 2, Plan.candles(2));
        h.keep(0, -2, 1, Brush.AIR);
        Clutter.lectern(b, p.at(0, -2, 1), p.ahead, "glade_book");
        for (int u = 0; u <= 1; u++) for (int v = -1; v <= 1; v++) p.open(u, v, 1, Blocks.CARPET.pick(DyeColor.GREEN).defaultBlockState());
        b.hang(p.at(-1, 0, 4), 0, () -> Blocks.LANTERN);
        h.weather();
        Clutter.plaque(b, p.at(0, 4, 2), p.ahead, "glade.hut");
        // letters nobody has fetched, sorted by where the wind brought them back from
        for (int k = 0; k < 3; k++) p.open(-7 + k, 1, 1, k == 1 ? Clutter.crate() : Clutter.barrel(Direction.UP));
        b.stock(p.at(-7, 1, 1), "hermit_letters");
        Clutter.plaque(b, p.at(-6, 3, 2), p.ahead, "glade.letters");
        // a bed of crocuses that would grow anyway
        for (int u = 2; u <= 6; u++) for (int v = 5; v <= 7; v++) {
            boolean edge = u == 2 || u == 6 || v == 7;
            if (edge) p.open(u, v, 1, Blocks.SPRUCE_FENCE);
            else {
                p.put(u, v, 0, Blocks.GRASS_BLOCK);
                p.open(u, v, 1, SweetBlocks.GOLDEN_SNOW_CROCUS);
            }
        }
        Clutter.woodpile(p, 5, -4, 1, () -> Blocks.SPRUCE_LOG);
        for (int u = -4; u <= -3; u++) p.open(u, 4, 1, Brush.stairs(SEAT, p.ahead.getOpposite(), false));
    }

    /** Where the trail begins: a bench, and what people did not want to carry any farther. */
    private static void rest(Plan at, Brush b, Settlement.Site s) {
        Plan p = Survey.inward(at, s);
        Town.terrace(p, -3, -2, 3, 2);
        boolean left = s.u(b.at().getX(), b.at().getZ()) < 0;
        for (int u = -1; u <= 1; u++) p.open(u, -1, 1, Brush.stairs(SEAT, p.ahead.getOpposite(), false));
        for (int y = 1; y <= 3; y++) p.open(-3, -1, y, Blocks.SPRUCE_FENCE);
        p.open(-3, -1, 4, Blocks.LANTERN);
        Clutter.sign(b, p.at(3, 0, 1), p.ahead, left ? "glade.hurry" : "glade.hurry_back");
        p.open(2, -2, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(2, -2, 1), "left_behind");
        p.open(-2, -2, 1, Clutter.crate());
        if (left) Clutter.cart(p, 0, 2, 1, true);
        else Clutter.snowman(p, 1, 1, 1, p.ahead);
    }

    /** Signposts in the forest, a long way out. */
    static boolean signpost(Brush b) {
        Settlement.Site s = Settlement.near(b.level(), TOWN.kind, b.at().getX(), b.at().getZ(), 330);
        if (s == null || !DeadZone.soil(b.get(b.at())) || b.unevenness(2) > 2) return false;
        int dx = s.heart().getX() - b.at().getX(), dz = s.heart().getZ() - b.at().getZ();
        if (Math.hypot(dx, dz) < REACH + 6) return false;
        Direction to = Math.abs(dx) > Math.abs(dz) ? dx > 0 ? Direction.EAST : Direction.WEST : dz > 0 ? Direction.SOUTH : Direction.NORTH;
        Plan p = new Plan(b, b.at(), to.getOpposite());
        int h = b.in(1, 3);
        for (int y = 1; y <= h; y++) p.open(0, 0, y, SweetBlocks.RIBBON_VINE);
        p.open(0, 0, h + 1, b.any(ModBlocks.RED_GIFT_BLOCK, ModBlocks.GREEN_GIFT_BLOCK));
        Clutter.sign(b, p.at(1, 1, 1), p.ahead, "glade.way_" + to.getName());
        for (int k = 0; k < 4; k++) p.open(b.in(-2, 2), b.in(-2, 2), 1, b.any(SweetBlocks.GOLDEN_SNOW_CROCUS, SweetBlocks.FROST_CRYSTAL_TUFT));
        p.finish();
        return true;
    }
}
