package dev.frostbound.tale.world;

import dev.frostbound.Frostbound;
import dev.frostbound.nether.NetherModule;
import dev.frostbound.tale.HangingNetBlock;
import dev.frostbound.tale.HarborBlocks;
import dev.frostbound.tale.KelpBlock;
import dev.frostbound.tale.ReefBlocks;
import dev.frostbound.tale.ReefBlocks.Hue;
import dev.frostbound.tale.StrandBlock;
import dev.frostbound.worldgen.feature.FeatureUtil;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SpeleothemThickness;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.synth.Noise;

/** The Frost-Coral Caverns: a sea floor without a sea, sealed in under the fjord. Halls as high as a cathedral, terraces of glowing coral round them, and the ships that the ice pulled down. */
final class Reef {
    private static final int LOW = -46, HIGH = 26;
    private static final BlockState AIR = Brush.AIR, ROCK = Blocks.DEEPSLATE.defaultBlockState(), BLUE = Blocks.BLUE_ICE.defaultBlockState(), PACKED = Blocks.PACKED_ICE.defaultBlockState();

    private Reef() {}

    // ------------------------------------------------------------------------- the shape of the halls
    /** One column of the caverns. {@code open} is 0 at the foot of a wall and 1 far out in a hall; below zero there is only rock. {@code rise} counts blocks above the level floor. */
    record Hall(double open, int floor, int ceiling, int rise) {}

    /** Everything here follows from the seed and the place, so halls run on from chunk to chunk whatever is generated first. */
    static final class Shape {
        private final Noise line;
        private final Climate.Sampler climate;
        private final RandomState state;
        private final DensityFunction realm;
        private final Map<Long, Double> corners = new HashMap<>();

        Shape(WorldGenLevel level) {
            this.state = level.getLevel().getChunkSource().randomState();
            this.line = state.getOrCreateNoise(ResourceKey.create(Registries.NOISE, Frostbound.id("reef")));
            this.climate = state.createClimateSampler(SamplerContext.EMPTY_UNCACHED);
            this.realm = level.registryAccess().lookupOrThrow(Registries.DENSITY_FUNCTION).getOrThrow(ResourceKey.create(Registries.DENSITY_FUNCTION, Frostbound.id("realm"))).value();
        }

        /** How far inside the land of the fjord this place lies: below zero outside. TaleLands draws the same borders. */
        private double corner(int x, int z) {
            return corners.computeIfAbsent((long) x << 32 ^ z & 0xFFFFFFFFL, k -> {
                double fairy = state.sampleBlockValueUncached(realm, x, 0, z);
                if (fairy < -0.03) return -1.0;
                double heat = climate.temperature().sampleValue(x, 0, z), warm = heat > 2 ? heat - 4 : heat;
                double in = Math.min(fairy / 0.03, Math.min((-0.29 - warm) / 0.05, -climate.humidity().sampleValue(x, 0, z) / 0.07));
                in = Math.min(in, Math.min((climate.continentalness().sampleValue(x, 0, z) + 0.19) / 0.04, (climate.erosion().sampleValue(x, 0, z) + 0.375) / 0.06));
                return Math.clamp(in, -1.0, 1.5);
            });
        }

        double inside(int x, int z) {
            int x0 = x & ~7, z0 = z & ~7;
            double fx = (x - x0) / 8.0, fz = (z - z0) / 8.0;
            return (corner(x0, z0) * (1 - fx) + corner(x0 + 8, z0) * fx) * (1 - fz) + (corner(x0, z0 + 8) * (1 - fx) + corner(x0 + 8, z0 + 8) * fx) * fz;
        }

        double noise(double x, double y, double z) {
            return line.get(x, y, z);
        }

        Hall at(int x, int z) {
            double in = inside(x, z);
            if (in < -0.6) return new Hall(-1, 0, 0, 0);
            double open = Math.min(1.9 * noise(x * 0.7, 0, z * 0.7) + 0.85, in) + 0.10 * noise(x * 6, 40, z * 6);
            double s = Math.clamp(open * 1.7, 0.0, 1.0);
            int level = (int) Math.round(-35 + 5 * noise(x * 0.8, 90, z * 0.8));
            double rise = 23 * Math.pow(1 - s, 1.5) + (s > 0.9 ? 0 : 0.9 * noise(x * 9, 140, z * 9));
            double crag = noise(x * 2.4, 500, z * 2.4) - 0.52;                                           // ice that broke through from below
            int up = Math.max(0, 2 * (int) Math.floor(rise / 2)) + (crag > 0 ? (int) (crag * 46) : 0);
            double vault = 8 + 7 * noise(x * 1.2, 170, z * 1.2) - 19 * Math.pow(1 - s, 2.2) + 2.2 * noise(x * 11, 210, z * 11);
            double tooth = noise(x * 2.8, 900, z * 2.8) - 0.5;                                            // and hangs from above
            return new Hall(open, level + up, (int) Math.round(vault - (tooth > 0 ? tooth * 40 : 0)), up);
        }
    }

    private static boolean natural(BlockState s) {
        return s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.DIRT) || s.is(BlockTags.ORES) || s.is(Blocks.GRAVEL) || s.is(Blocks.CALCITE) || s.is(BlockTags.ICE) || s.is(Blocks.CLAY)
            || s.is(Blocks.MAGMA_BLOCK) || s.is(Blocks.GLOW_LICHEN) || s.is(Blocks.SANDSTONE) || s.is(Blocks.SAND) || s.is(Blocks.SMOOTH_BASALT);
    }

    private static Hue hue(Shape shape, int x, int y, int z) {
        long h = (x >> 1) * 341873128712L ^ (y >> 1) * 42317861L ^ (z >> 1) * 132897987541L;
        h = (h ^ h >>> 29) * 0x9E3779B97F4A7C15L;
        int k = (int) (h >>> 40 & 127);
        double bed = shape.noise(x * 1.8, 610, z * 1.8);                                                  // every bed has a colour it likes best
        if (k < 44) return bed > 0.2 ? Hue.MAGENTA : bed > -0.1 ? Hue.CYAN : bed > -0.35 ? Hue.PEARL : Hue.VIOLET;
        return k < 74 ? Hue.PEARL : k < 102 ? Hue.CYAN : k < 117 ? Hue.MAGENTA : Hue.VIOLET;
    }

    // ------------------------------------------------------------------------- hollowing out
    /** One chunk of the halls, with everything that grows in them. Works on its own columns only, for a neighbour may be hollowed out later. */
    static boolean vault(Brush b) {
        Shape shape = new Shape(b.level());
        int x0 = b.at().getX() & ~15, z0 = b.at().getZ() & ~15;
        if (shape.inside(x0 + 8, z0 + 8) < -0.9 && shape.inside(x0, z0) < -0.9 && shape.inside(x0 + 15, z0 + 15) < -0.9) return false;
        Hall[] halls = new Hall[256];
        boolean any = false;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            Hall h = halls[x * 16 + z] = shape.at(x0 + x, z0 + z);
            if (h.open < -0.3) continue;
            boolean hollow = h.open > 0 && h.ceiling > h.floor + 2;
            for (int y = HIGH; y >= LOW; y--) {
                p.set(x0 + x, y, z0 + z);
                BlockState s = b.level().getBlockState(p);
                boolean wet = !s.getFluidState().isEmpty();
                if (hollow && y > h.floor && y <= h.ceiling) {
                    if (wet || natural(s)) FeatureUtil.setForce(b.level(), p, AIR);
                } else if (hollow && (y <= h.floor && y > h.floor - 4 || y > h.ceiling && y <= h.ceiling + 3)) {
                    if (wet || s.isAir() || natural(s)) FeatureUtil.setForce(b.level(), p, y > h.ceiling ? overhead(shape, p, y - h.ceiling) : ground(shape, p, h, h.floor - y));
                } else if (wet) {
                    FeatureUtil.setForce(b.level(), p, ROCK);                                              // no lake may break in
                }
            }
            any |= hollow;
        }
        if (!any) return false;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            Hall h = halls[x * 16 + z];
            if (h.open <= 0 || h.ceiling <= h.floor + 4) continue;
            grow(b, shape, new BlockPos(x0 + x, h.floor, z0 + z), h);
            if (h.ceiling - h.floor > 12 && b.chance(0.035)) drip(b, new BlockPos(x0 + x, h.ceiling, z0 + z));
        }
        if (b.chance(0.62)) {
            int x = b.in(2, 13), z = b.in(2, 13);
            Hall h = halls[x * 16 + z];
            if (h.open > 0.12 && h.ceiling - h.floor > 14) chandelier(b, halls, x0, z0, x, z);
        }
        for (int k = b.chance(0.4) ? 2 : 1; k > 0; k--) {
            int x = b.in(0, 15), z = b.in(0, 15);
            Hall h = halls[x * 16 + z];
            if (h.open > 0.35 && h.ceiling - h.floor > 20) kelp(b, new BlockPos(x0 + x, h.floor + 1, z0 + z), h.ceiling - h.floor);
        }
        return true;
    }

    private static BlockState ice(Shape shape, int x, int y, int z) {
        return shape.noise(x * 1.6, 300 + y * 0.5, z * 1.6) > 0 ? BLUE : PACKED;
    }

    private static BlockState overhead(Shape shape, BlockPos p, int up) {
        return shape.noise(p.getX() * 3.2, 700, p.getZ() * 3.2) > 0.28 ? ice(shape, p.getX(), p.getY(), p.getZ()) : ROCK;
    }

    private static BlockState ground(Shape shape, BlockPos p, Hall h, int down) {
        int x = p.getX(), y = p.getY(), z = p.getZ();
        double bed = shape.noise(x * 2.0, 800, z * 2.0);
        if (h.rise > 0 && h.open < 0.62) {
            if (down < 2 && bed > -0.12) return ReefBlocks.CORAL.get(hue(shape, x, y, z)).get().defaultBlockState();
            return bed < -0.42 ? ice(shape, x, y, z) : ROCK;
        }
        if (h.rise == 0 && shape.noise(x * 5, 200, z * 5) > 0.34) return ROCK;                            // shelves of bare rock between the floes
        return ice(shape, x, y, z);
    }

    // ------------------------------------------------------------------------- what grows
    private static void grow(Brush b, Shape shape, BlockPos ground, Hall h) {
        BlockState under = b.get(ground);
        if (!b.isOpen(ground.above()) || !under.canOcclude()) return;
        boolean reef = ReefBlocks.CORAL.values().stream().anyMatch(c -> under.is(c.get()));
        double near = shape.noise(ground.getX() * 4, 1200, ground.getZ() * 4);
        if (!b.chance(reef ? 0.36 : near > 0.25 ? 0.16 : 0.03)) return;
        if (!reef && b.chance(0.2)) {
            stalk(b, ground.above(), b.in(1, 3));
            return;
        }
        Hue hue = b.chance(0.6) ? hue(shape, ground.getX(), ground.getY(), ground.getZ()) : b.any(Hue.values());
        b.open(ground.above(), fan(hue, Direction.UP));
    }

    static BlockState fan(Hue hue, Direction out) {
        return ReefBlocks.FAN.get(hue).get().defaultBlockState().setValue(AmethystClusterBlock.FACING, out);
    }

    private static void drip(Brush b, BlockPos top) {
        if (b.chance(0.5)) {
            b.icicle(top, b.in(1, 4));
            return;
        }
        if (!b.get(top.above()).canOcclude() || b.get(top.above()).is(BlockTags.ICE)) return;
        int n = b.in(1, 4);
        for (int k = 0; k < n; k++) {
            if (!b.get(top.below(k)).isAir()) return;
            var part = k == n - 1 ? SpeleothemThickness.TIP : k == n - 2 ? SpeleothemThickness.FRUSTUM
                : k == 0 ? SpeleothemThickness.BASE : SpeleothemThickness.MIDDLE;
            b.force(top.below(k), Blocks.POINTED_DRIPSTONE.defaultBlockState().setValue(PointedDripstoneBlock.TIP_DIRECTION, Direction.DOWN).setValue(PointedDripstoneBlock.THICKNESS, part));
        }
    }

    /** Pearl coral under the vault, with crystals hanging from every part of it. */
    private static void chandelier(Brush b, Hall[] halls, int x0, int z0, int cx, int cz) {
        double r = b.any(1.5, 2.0, 2.3);
        int hub = halls[cx * 16 + cz].ceiling;
        for (int x = Math.max(0, cx - 2); x <= Math.min(15, cx + 2); x++) for (int z = Math.max(0, cz - 2); z <= Math.min(15, cz + 2); z++) {
            double d = Math.hypot(x - cx, z - cz);
            Hall h = halls[x * 16 + z];
            if (d > r || h.open <= 0 || Math.abs(h.ceiling - hub) > 5) continue;
            int bottom = Math.min(h.ceiling, hub - (d < 1 ? 2 : d < 1.6 ? 1 : 0));
            for (int y = h.ceiling; y >= bottom; y--) b.open(new BlockPos(x0 + x, y, z0 + z), ReefBlocks.CORAL.get(Hue.PEARL));
            int long_ = d < 1 ? b.in(3, 5) : b.in(1, 3);
            for (int k = 1; k <= long_; k++) {
                BlockPos q = new BlockPos(x0 + x, bottom - k, z0 + z);
                if (!b.get(q).isAir()) break;
                b.force(q, ReefBlocks.SEA_PEARL_ICICLE_CLUSTER.get().defaultBlockState().setValue(StrandBlock.TIP, k == long_));
            }
        }
    }

    /** A column of ice and pressed kelp, and on it a stalk that reaches for the light it makes itself. */
    private static void kelp(Brush b, BlockPos foot, int room) {
        if (!b.get(foot.below()).canOcclude() || !b.isOpen(foot)) return;
        int ice = b.in(0, 1), pillar = b.in(2, 4), stalk = Math.min(b.in(6, 13), room - 9);
        int y = 0;
        for (int k = 0; k < ice; k++) b.force(foot.above(y++), PACKED);
        for (int k = 0; k < pillar; k++) b.force(foot.above(y++), Brush.pillar(ReefBlocks.LUMINOUS_KELP_PILLAR, Direction.Axis.Y));
        if (b.chance(0.4)) b.force(foot.above(y++), PACKED);
        stalk(b, foot.above(y), stalk);
        for (Direction d : Direction.Plane.HORIZONTAL) if (b.chance(0.4) && b.get(foot.relative(d).below()).canOcclude()) b.open(foot.relative(d), fan(b.any(Hue.CYAN, Hue.PEARL), Direction.UP));
    }

    private static void stalk(Brush b, BlockPos foot, int n) {
        for (int k = 0; k < n; k++) {
            if (!b.isOpen(foot.above(k))) return;
            b.force(foot.above(k), ReefBlocks.LUMINOUS_KELP.get().defaultBlockState().setValue(KelpBlock.TIP, k == n - 1 || !b.isOpen(foot.above(k + 1))));
        }
    }

    // ------------------------------------------------------------------------- the ships
    /** A ship of the harbour, as the ice set it down: broken, leaning, and long since a part of the reef. */
    static boolean wreck(Brush b) {
        Shape shape = new Shape(b.level());
        for (int tries = 0; tries < 6; tries++) {
            int x = b.in(b.at().getX() & ~15, b.at().getX() | 15), z = b.in(b.at().getZ() & ~15, b.at().getZ() | 15), half = b.in(8, 11);
            Direction ahead = b.side();
            Hall mid = shape.at(x, z);
            boolean room = mid.rise == 0 && mid.open > 0.4;
            for (int l = -half; l <= half && room; l += 4) for (int w = -4; w <= 4 && room; w += 4) {
                BlockPos q = new BlockPos(x, 0, z).relative(ahead, l).relative(ahead.getClockWise(), w);
                Hall h = shape.at(q.getX(), q.getZ());
                room = b.reach(q) && h.open > 0.25 && Math.abs(h.floor - mid.floor) <= 3 && h.ceiling - h.floor > 18;
            }
            if (!room) continue;
            Brush here = new Brush(b.level(), b.random(), new BlockPos(x, mid.floor + 2, z));
            new Fjord.Ship(new Plan(here, here.at(), ahead), half, 3, b.any(-1, 1) * (0.06 + 0.12 * b.random().nextDouble()), b.any(-1, 1) * (0.22 + 0.2 * b.random().nextDouble()), true).build();
            return true;
        }
        return false;
    }

    /** A level place in one of the halls of this chunk, with room for something {@code long_} by {@code wide}; the brush stands on its floor. */
    private static Brush clearing(Brush b, Shape shape, int long_, int wide, Direction ahead) {
        for (int tries = 0; tries < 8; tries++) {
            int x = b.in(b.at().getX() & ~15, b.at().getX() | 15), z = b.in(b.at().getZ() & ~15, b.at().getZ() | 15);
            Hall mid = shape.at(x, z);
            boolean room = mid.rise == 0 && mid.open > 0.4;
            for (int l = -long_; l <= long_ && room; l += 4) for (int w = -wide; w <= wide && room; w += 4) {
                BlockPos q = new BlockPos(x, 0, z).relative(ahead, l).relative(ahead.getClockWise(), w);
                Hall h = shape.at(q.getX(), q.getZ());
                room = b.reach(q) && h.open > 0.3 && Math.abs(h.floor - mid.floor) <= 2 && h.ceiling - h.floor > 14;
            }
            if (room) return new Brush(b.level(), b.random(), new BlockPos(x, mid.floor, z));
        }
        return null;
    }

    /** Where the crew of the Cormorant has lived since. */
    static boolean camp(Brush at) {
        Direction ahead = at.side();
        Shape shape = new Shape(at.level());
        Brush b = clearing(at, shape, 9, 9, ahead);
        if (b == null) return false;
        Plan p = new Plan(b, b.at(), ahead);
        for (int u = -9; u <= 9; u++) for (int v = -8; v <= 9; v++) {                                  // planks from the hold over the worst of the ice
            if (Math.hypot(u, v) > 9.4) continue;
            for (int y = 7; y >= 1; y--) {
                BlockState s = p.get(u, v, y);
                if (!s.isAir() && (natural(s) || s.getBlock() instanceof KelpBlock || s.getBlock() instanceof AmethystClusterBlock)) p.put(u, v, y, AIR);
            }
            if (!p.get(u, v, 0).canOcclude()) p.put(u, v, 0, PACKED);
            if (Math.hypot(u, v) < 3.4 || b.chance(0.10)) p.put(u, v, 0, b.chance(0.8) ? Blocks.SPRUCE_PLANKS : Blocks.DARK_OAK_PLANKS);
        }
        java.util.function.Supplier<? extends net.minecraft.world.level.block.Block> sail = HarborBlocks.FROST_RIMED_SAIL;
        Clutter.tent(p, -6, -2, 1, sail, "sailor_trunk");
        Clutter.tent(p, 0, -5, 1, sail, null);
        Clutter.tent(p, 6, -2, 1, sail, "ship_hold");
        Clutter.fire(p, 0, 1, 1, true);
        p.put(-1, 2, 1, Blocks.CHIPPED_ANVIL);                                                            // the stove the cook has made of the anchor
        p.open(-2, 2, 1, Blocks.SMOKER);
        for (int u = 3; u <= 5; u++) {                                                                    // a hatch on two casks is a table
            p.open(u, 3, 1, u == 4 ? AIR : Clutter.barrel(Direction.UP));
            p.put(u, 3, 2, Plan.slab(Blocks.DARK_OAK_SLAB, false));
            p.open(u, 4, 1, Brush.stairs(() -> Blocks.SPRUCE_STAIRS, p.ahead, false));
        }
        p.put(4, 3, 3, Plan.candles(3));
        Clutter.lectern(b, p.at(2, 4, 1), p.ahead.getOpposite(), "tobin");
        for (int k = 0; k < 2; k++) {                                                                      // hammocks between posts
            int u = -8 + k * 3;
            for (int s = 0; s < 2; s++) for (int y = 1; y <= 2; y++) p.open(u, 3 + s * 3, y, Blocks.SPRUCE_FENCE);
            for (int v = 4; v <= 5; v++) p.open(u, v, 1, HarborBlocks.HANGING_FISHING_NET.get().defaultBlockState().setValue(HangingNetBlock.AXIS, ahead.getAxis()).setValue(HangingNetBlock.TIP, false));
        }
        for (int u = 3; u <= 7; u++) for (int v = 6; v <= 8; v++) {                                        // Tobin's garden: rows of the blue ones that ring
            boolean edge = u == 3 || u == 7 || v == 8;
            p.put(u, v, 1, edge ? Plan.slab(Blocks.SPRUCE_SLAB, false) : fan(v == 6 ? Hue.CYAN : b.any(Hue.CYAN, Hue.VIOLET), Direction.UP));
            if (!edge) p.put(u, v, 0, ReefBlocks.CORAL.get(Hue.CYAN));
        }
        Clutter.sign(b, p.at(5, 5, 1), p.ahead.getOpposite(), "reef.garden");
        Clutter.sign(b, p.at(-3, 4, 1), p.ahead, "reef.tally");
        Clutter.goods(b, p.at(-4, -6, 1), 6);
        for (int k = 0; k < 4; k++) {
            BlockPos post = p.at(k % 2 == 0 ? -8 : 8, k < 2 ? -6 : 8, 1);
            if (!b.isOpen(post) || !b.get(post.below()).canOcclude()) continue;
            for (int y = 0; y < 3; y++) b.force(post.above(y), Blocks.SPRUCE_FENCE.defaultBlockState());
            b.force(post.above(3), HarborBlocks.HARBOR_STORM_LANTERN.get().defaultBlockState());
        }
        // the stair toward the light, as far as the planks went
        int[][] round = {{0, 0}, {1, 0}, {2, 0}, {2, 1}, {2, 2}, {1, 2}, {0, 2}, {0, 1}};
        int steps = b.in(16, 24);
        for (int k = 0; k < steps; k++) {
            int[] c = round[k % 8], next = round[(k + 1) % 8];
            Direction up = next[0] > c[0] ? p.right : next[0] < c[0] ? p.right.getOpposite() : next[1] > c[1] ? p.ahead : p.ahead.getOpposite();
            BlockPos q = p.at(-2 + c[0], 6 + c[1], 1 + k);
            if (!b.isOpen(q)) break;
            p.set(q, Brush.stairs(() -> Blocks.SPRUCE_STAIRS, up, false));
            p.put(-1, 7, 1 + k, Brush.pillar(() -> Blocks.SPRUCE_LOG, Direction.Axis.Y));
            if (k % 7 == 6) b.open(p.at(-1, 7, 2 + k), HarborBlocks.HARBOR_STORM_LANTERN.get().defaultBlockState());
        }
        p.put(-1, 7, steps + 1, HarborBlocks.HARBOR_STORM_LANTERN);
        p.finish();
        return true;
    }

    /** The bones of a whale, half out of the clear ice in which it was kept. */
    static boolean whale(Brush at) {
        Direction ahead = at.side();
        Shape shape = new Shape(at.level());
        Brush b = clearing(at, shape, 13, 5, ahead);
        if (b == null) return false;
        Plan p = new Plan(b, b.at(), ahead);
        BlockState bone = Blocks.BONE_BLOCK.defaultBlockState(), glass = ReefBlocks.GLACIER_GLASS_ICE.get().defaultBlockState();
        for (int v = -12; v <= 6; v++) {                                                                  // the spine, sinking toward the tail
            int y = v < -4 ? Math.max(1, 6 + (v + 4) * 5 / 8) : 6;
            p.open(0, v, y, bone.setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, ahead.getAxis()));
            if (Math.floorMod(v, 2) == 0) p.open(0, v, y + 1, bone);
            if (v < -5 || v > 5 || Math.floorMod(v, 2) != 0) continue;
            int wide = v > 3 || v < -3 ? 3 : 4;
            for (int side = -1; side <= 1; side += 2) {
                if (b.chance(0.12)) continue;                                                             // a rib or two is lost
                for (int w = 1; w <= wide; w++) p.open(side * w, v, y - (w == wide ? 1 : 0), bone.setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, p.right.getAxis()));
                for (int h = y - 2; h >= (b.chance(0.2) ? 3 : 1); h--) p.open(side * (h == 1 ? wide - 1 : wide), v, h, bone);
            }
        }
        for (int w = -2; w <= 2; w += 1) p.open(w, -13, 1, bone.setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, p.right.getAxis()));   // the fluke
        for (int v = 7; v <= 13; v++) for (int u = -3; u <= 3; u++) for (int y = 1; y <= 5; y++) {               // the skull, with a long jaw
            double t = (v - 7) / 6.0, wide = 3.2 - 1.9 * t, high = 5 - 2.2 * t;
            boolean in = Math.abs(u) <= wide && y <= high, shell = Math.abs(u) > wide - 1 || y > high - 1;
            boolean mouth = y == 2 && v > 8, eye = v == 8 && y == 3 && Math.abs(u) == 3;
            if (in && shell && !mouth && !eye) p.open(u, v, y, bone);
        }
        p.put(2, 8, 3, Clutter.barrel(p.right));
        b.stock(p.at(2, 8, 3), "whale_eye");
        for (int v = -12; v <= 9; v++) for (int u = -5; u <= 5; u++) for (int y = 1; y <= 4; y++) {              // the ice has let go of the upper half only
            double edge = 2.3 + 1.5 * shape.noise((b.at().getX() + u) * 5, 2000 + v * 6, (b.at().getZ() + v) * 5) - Math.max(0, Math.abs(u) - 3) * 0.8;
            if (y <= edge && v < 5) p.open(u, v, y, glass);
        }
        for (int k = 0; k < 16; k++) {
            BlockPos q = p.at(b.in(-4, 4), b.in(-11, 12), b.in(1, 7));
            if (b.isOpen(q) && b.get(q.below()).is(Blocks.BONE_BLOCK)) b.force(q, fan(b.any(Hue.values()), Direction.UP));
        }
        p.finish();
        return true;
    }

    // ------------------------------------------------------------------------- the way down
    /** A crack in the ice of the fjord. Nets hang down one side of it into the hall below, and a deep drift lies where they end. */
    static boolean fissure(Brush b) {
        int sea = b.level().getSeaLevel();
        Shape shape = new Shape(b.level());
        BlockPos o = null;
        Hall hall = null;
        for (int tries = 0; tries < 8 && o == null; tries++) {
            int x = b.in(b.at().getX() & ~15, b.at().getX() | 15), z = b.in(b.at().getZ() & ~15, b.at().getZ() | 15);
            hall = shape.at(x, z);
            int bed = b.ground(x, z, sea);
            if (hall.rise == 0 && hall.open > 0.5 && hall.ceiling - hall.floor > 18 && bed < sea - 3) o = new BlockPos(x, sea, z);
        }
        if (o == null || b.near(HarborBlocks.HARBOR_STORM_LANTERN, 8, -1, 6, 1)) return false;
        Direction wall = b.side();
        for (int y = sea + 1; y > hall.ceiling - 1; y--) {
            double r = 2.9 + 0.9 * shape.noise(o.getX() * 9 + 31, y * 7, o.getZ() * 9);
            int deep = sea - y;
            for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) {
                BlockPos p = new BlockPos(o.getX() + x, y, o.getZ() + z);
                double d = Math.sqrt(x * x + z * z) + 0.5 * shape.noise(p.getX() * 14, y * 11, p.getZ() * 14);
                if (d > r + 2.2 || !b.reach(p)) continue;
                BlockState s = b.get(p);
                if (d <= r) {
                    if (!s.isAir()) b.force(p, AIR);
                } else if (y > sea - 1) {                                                                 // broken slabs round the rim
                    if (d < r + 1.4 && shape.noise(p.getX() * 8, 77, p.getZ() * 8) > (y == sea ? 0.0 : 0.25)) b.force(p, BLUE);
                } else if (y > hall.ceiling) {
                    boolean coral = deep > 14 && d < r + 1.1 && b.chance(Math.min(0.5, (deep - 14) * 0.012));
                    b.force(p, coral ? ReefBlocks.CORAL.get(hue(shape, p.getX(), y, p.getZ())).get().defaultBlockState() : deep < 26 || shape.noise(p.getX() * 4, y * 4, p.getZ() * 4) > 0.1 ? ice(shape, p.getX(), y, p.getZ()) : ROCK);
                }
            }
        }
        // corals that lean out into the shaft
        for (int k = 0; k < 40; k++) {
            int y = b.in(hall.ceiling, sea - 14);
            Direction d = b.side();
            BlockPos p = o.atY(y).relative(d.getClockWise(), b.in(-1, 1));
            for (int s = 0; s < 6 && b.get(p.relative(d)).isAir(); s++) p = p.relative(d);
            if (b.get(p).isAir() && b.get(p.relative(d)).isFaceSturdy(b.level(), p.relative(d), d.getOpposite())) b.force(p, fan(b.any(Hue.values()), d.getOpposite()));
        }
        // a gallows of spruce over the edge, and the net that hangs from it all the way
        for (int s = 1; s <= 5; s++) b.force(o.relative(wall, s).above(3), Brush.pillar(() -> Blocks.SPRUCE_LOG, wall.getAxis()));
        for (int y = 2; y >= -4; y--) if (b.isOpen(o.relative(wall, 5).above(y)) || y >= 0) b.force(o.relative(wall, 5).above(y), Brush.pillar(() -> Blocks.SPRUCE_LOG, Direction.Axis.Y));
        for (int u = -1; u <= 1; u++) b.force(o.relative(wall, 1).relative(wall.getClockWise(), u).above(3), Brush.pillar(() -> Blocks.SPRUCE_LOG, wall.getClockWise().getAxis()));
        BlockState net = HarborBlocks.HANGING_FISHING_NET.get().defaultBlockState().setValue(HangingNetBlock.AXIS, wall.getClockWise().getAxis()).setValue(HangingNetBlock.TIP, false);
        for (int u = 0; u <= 1; u++) {
            BlockPos top = o.relative(wall, 1).relative(wall.getClockWise(), u).above(2);
            for (int k = 0; top.getY() - k > hall.floor + 3; k++) b.force(top.below(k), net.setValue(HangingNetBlock.TIP, top.getY() - k == hall.floor + 4));
        }
        BlockState lamp = HarborBlocks.HARBOR_STORM_LANTERN.get().defaultBlockState();
        b.force(o.relative(wall, 5).above(4), lamp);
        b.force(o.relative(wall, 1).relative(wall.getClockWise(), -1).above(2), lamp.setValue(LanternBlock.HANGING, true));
        for (int y = sea - 14; y > hall.ceiling + 4; y -= 15) {                                         // ledges to catch one's breath on
            Direction side = wall.getClockWise();
            for (int u = 1; u <= 6; u++) for (int v = 0; v <= 2; v++) {
                BlockPos p = new BlockPos(o.getX(), y, o.getZ()).relative(wall, v).relative(side, u + 1);
                if (b.get(p).isAir()) b.force(p, Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
            BlockPos stand = new BlockPos(o.getX(), y + 1, o.getZ()).relative(wall, 1).relative(side, 2);
            if (b.get(stand).isAir() && b.get(stand.below()).canOcclude()) b.force(stand, lamp);
        }
        // whoever lets go falls into snow
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d > 4.4) continue;
            for (int y = 1; y <= 3; y++) {
                BlockPos p = new BlockPos(o.getX() + x, hall.floor + y, o.getZ() + z);
                if (d <= 3.3 && b.isOpen(p)) b.force(p, Blocks.POWDER_SNOW.defaultBlockState());
                else if (y == 1 && b.isOpen(p) && b.get(p.below()).canOcclude()) b.force(p, Blocks.SNOW_BLOCK.defaultBlockState());
            }
        }
        return true;
    }
}
