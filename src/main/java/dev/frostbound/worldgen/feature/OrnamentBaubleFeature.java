package dev.frostbound.worldgen.feature;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModBlocks;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * A Christmas-tree bauble of clear glass that has fallen into the snow, lit from inside. Its glass is a patchwork, rings, segments, a spiral
 * or a single colour, in one of several palettes, so that hardly two are alike. From five blocks of radius on there is a break in the wall to climb
 * through and a small crystal garden inside, often with a chest.
 */
public record OrnamentBaubleFeature(IntProvider radius) implements Feature {
    public static final MapCodec<OrnamentBaubleFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        net.minecraft.util.valueproviders.IntProviders.codec(2, 11).fieldOf("radius").forGetter(OrnamentBaubleFeature::radius)
    ).apply(i, OrnamentBaubleFeature::new));

    public static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("chests/ornament_bauble"));

    private static final Supplier<TransparentBlock> RED = ModBlocks.RED_ORNAMENT_GLASS, ORANGE = ModBlocks.ORANGE_ORNAMENT_GLASS,
        GOLD = ModBlocks.GOLD_ORNAMENT_GLASS, GREEN = ModBlocks.GREEN_ORNAMENT_GLASS, SKY = ModBlocks.LIGHT_BLUE_ORNAMENT_GLASS,
        BLUE = ModBlocks.BLUE_ORNAMENT_GLASS, PURPLE = ModBlocks.PURPLE_ORNAMENT_GLASS, PINK = ModBlocks.PINK_ORNAMENT_GLASS, WHITE = ModBlocks.WHITE_ORNAMENT_GLASS;
    private static final List<List<Supplier<TransparentBlock>>> PALETTES = List.of(
        List.of(RED, ORANGE, GOLD, GREEN, SKY),                      // the bauble of the concept art, twice as common as the others
        List.of(RED, ORANGE, GOLD, GREEN, SKY),
        List.of(RED, ORANGE, GOLD, GREEN, SKY, BLUE, PURPLE),        // a rainbow
        List.of(SKY, WHITE, BLUE),
        List.of(RED, WHITE, PINK),
        List.of(GREEN, RED, GOLD),
        List.of(PURPLE, PINK, SKY),
        List.of(GOLD, ORANGE, WHITE));

    @Override
    public MapCodec<OrnamentBaubleFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        BlockPos ground = FeatureUtil.ground(level, origin);
        if (ground == null) return false;
        int r = radius.sample(random), sink = r < 4 ? 1 : 2, floor = sink - r;       // the floor inside, seen from the middle
        BlockPos c = ground.above(-floor);
        boolean roomy = r >= 5;
        if (r >= 4 && !level.getFluidState(ground.above()).isEmpty()) return false;       // not in the middle of a lake, it would run in through the door
        Direction door = roomy ? lowestSide(level, c, r, ground.getY()) : Direction.SOUTH;

        Map<BlockPos, BlockState> glass = glass(random, r);
        for (BlockPos d : BlockPos.betweenClosed(-r, -r, -r, r, r, r)) {
            double dist = Math.sqrt(d.distSqr(BlockPos.ZERO));
            if (dist > r + 0.5) continue;
            BlockState state = glass.get(d);
            if (state == null) {
                state = d.getY() <= floor ? Blocks.SNOW_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState();
            } else if (roomy) {
                int out = d.getX() * door.getStepX() + d.getZ() * door.getStepZ();
                int side = Math.abs(d.getX() * door.getStepZ() + d.getZ() * door.getStepX());
                int up = d.getY() - floor;
                if (out > 0 && up > 0 && (side < 2 && up < 4 || side < 3 && up < 6 && random.nextInt(3) == 0)) state = Blocks.AIR.defaultBlockState();
            }
            FeatureUtil.setForce(level, c.offset(d), state);
        }
        light(level, random, c, r, floor);
        if (roomy) garden(level, random, c, r, floor);
        cap(level, random, c, r);
        return true;
    }

    /** The side on which one can walk in: where the ground outside is nearest to the floor and does not bury the door. */
    private static Direction lowestSide(WorldGenLevel level, BlockPos c, int r, int floor) {
        Direction best = Direction.SOUTH;
        int least = Integer.MAX_VALUE;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos at = c.relative(d, r + 1);
            int up = FeatureUtil.groundY(level, at.getX(), at.getZ()) - floor;
            int cost = up > 0 ? up * 4 : -up;
            if (cost < least) {
                least = cost;
                best = d;
            }
        }
        return best;
    }

    /** The shell around the middle of the bauble, one block thick. */
    private static Map<BlockPos, BlockState> glass(RandomSource random, int r) {
        List<BlockState> colours = new ArrayList<>();
        for (var glass : PALETTES.get(random.nextInt(PALETTES.size()))) colours.add(glass.get().defaultBlockState());
        BlockState plain = colours.get(0), band = colours.get(1 + random.nextInt(colours.size() - 1));
        int pattern = random.nextInt(10), n = colours.size(), wide = r < 5 ? 1 : 1 + random.nextInt(2), turns = random.nextBoolean() ? 1 : -1;
        Map<BlockPos, BlockState> shell = new HashMap<>();
        for (BlockPos d : BlockPos.betweenClosed(-r, -r, -r, r, r, r)) {
            double dist = Math.sqrt(d.distSqr(BlockPos.ZERO));
            if (dist > r + 0.5 || dist <= r - 0.5) continue;
            double angle = Math.atan2(d.getZ(), d.getX()) / (Math.PI * 2) + 0.5;
            BlockState beside = shell.get(d.west()), under = shell.get(d.below());
            shell.put(d.immutable(), switch (pattern) {
                case 0, 1, 2, 3, 4 -> beside != null && random.nextInt(4) == 0 ? beside : under != null && random.nextInt(6) == 0 ? under
                    : colours.get(random.nextInt(n));
                case 5, 6 -> colours.get(Math.floorMod(Math.floorDiv(d.getY(), wide), n));
                case 7 -> colours.get((int) (angle * n * 2) % n);
                case 8 -> colours.get(Math.floorMod((int) Math.floor(angle * n + turns * d.getY() * n / (r * 2.0)), n));
                default -> d.getY() == 0 || r > 5 && Math.abs(d.getY()) == r / 2 ? band : plain;
            });
        }
        return shell;
    }

    /** Lumps of glowing crystal behind the glass. */
    private static void light(WorldGenLevel level, RandomSource random, BlockPos c, int r, int floor) {
        BlockState glow = ModBlocks.GOLD_SOLSTICE_CRYSTAL_BLOCK.get().defaultBlockState();
        if (r < 4) {
            FeatureUtil.set(level, c.above(floor + 1), glow);
            return;
        }
        for (int i = 0, left = r + 1; i < 200 && left > 0; i++) {
            BlockPos d = new BlockPos(random.nextInt(2 * r + 1) - r, random.nextInt(2 * r + 1) - r, random.nextInt(2 * r + 1) - r);
            double dist = Math.sqrt(d.distSqr(BlockPos.ZERO));
            if (dist > r - 0.5 || dist <= r - 1.6 || d.getY() <= floor + 3 && r >= 5 || d.getY() <= floor) continue;
            FeatureUtil.set(level, c.offset(d), glow);
            left--;
        }
        if (r >= 6) {
            int top = r - 1;
            while (top > 0 && !level.getBlockState(c.above(top)).isAir()) top--;
            int chain = 1 + random.nextInt(r - 4);
            for (int i = 0; i < chain; i++) FeatureUtil.set(level, c.above(top - i), Blocks.IRON_CHAIN.defaultBlockState());
            FeatureUtil.set(level, c.above(top - chain), ModBlocks.STAR_LANTERN.get().defaultBlockState()
                .setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
        }
    }

    /** Crystals and berries on the floor, and something to find. */
    private static void garden(WorldGenLevel level, RandomSource random, BlockPos c, int r, int floor) {
        List<Block> clusters = List.of(ModBlocks.RUBY_CRYSTAL_CLUSTER.get(), ModBlocks.EMERALD_CRYSTAL_CLUSTER.get(),
            ModBlocks.ICE_CRYSTAL_CLUSTER.get(), ModBlocks.GOLD_CRYSTAL_CLUSTER.get());
        BlockPos middle = c.above(floor + 1);
        if (r >= 7 || random.nextInt(3) == 0) {
            FeatureUtil.setForce(level, middle, Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random)));
            FeatureUtil.stockContainer(level, middle, LOOT, random);
        }
        for (BlockPos p : BlockPos.betweenClosed(middle.offset(-r, 0, -r), middle.offset(r, 0, r))) {
            if (p.distSqr(middle) < 4 || !level.ensureCanWrite(p) || !level.getBlockState(p).isAir() || !level.getBlockState(p.below()).is(Blocks.SNOW_BLOCK)
                || Math.sqrt(p.distSqr(c)) > r - 0.5) continue;
            int roll = random.nextInt(9);
            if (roll < 2) FeatureUtil.set(level, p, clusters.get(random.nextInt(4)).defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP));
            else if (roll == 2) FeatureUtil.set(level, p, ModBlocks.CRYSTAL_BERRY_BUSH.get().defaultBlockState());
        }
    }

    /** The metal cap and the loop it once hung from. */
    private static void cap(WorldGenLevel level, RandomSource random, BlockPos c, int r) {
        BlockState metal = ModBlocks.ORNAMENT_CAP.get().defaultBlockState();
        int wide = r < 4 ? 0 : r < 7 ? 1 : 2;
        for (int tier = 0; tier <= Math.max(1, wide); tier++) {
            double reach = Math.max(0, wide - Math.max(0, tier - 1)) + 0.4;
            for (BlockPos d : BlockPos.betweenClosed(-wide, 0, -wide, wide, 0, wide)) {
                if (Math.hypot(d.getX(), d.getZ()) <= reach) FeatureUtil.setForce(level, c.offset(d.getX(), r + tier, d.getZ()), metal);
            }
        }
        int top = r + Math.max(1, wide) + 1;
        if (r < 4) {
            FeatureUtil.setIfOpen(level, c.above(top), Blocks.IRON_CHAIN.defaultBlockState());
            return;
        }
        Direction.Axis axis = random.nextBoolean() ? Direction.Axis.X : Direction.Axis.Z;
        for (int[] l : new int[][]{{-1, 0}, {-1, 1}, {0, 2}, {1, 1}, {1, 0}}) {
            FeatureUtil.setIfOpen(level, c.above(top + l[1]).relative(axis, l[0]), metal);
        }
    }
}
