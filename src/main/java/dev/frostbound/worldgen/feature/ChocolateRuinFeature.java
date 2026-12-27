package dev.frostbound.worldgen.feature;

import com.mojang.serialization.MapCodec;
import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.storage.loot.LootTable;

/** A crumbling dark chocolate-brick ruin with a baker's cache chest, half swallowed by the canyon. */
public record ChocolateRuinFeature() implements Feature {
    public static final ChocolateRuinFeature INSTANCE = new ChocolateRuinFeature();
    public static final MapCodec<ChocolateRuinFeature> CODEC = MapCodec.unit(INSTANCE);
    public static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("chests/chocolate_ruin"));

    @Override
    public MapCodec<ChocolateRuinFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        int w = 5 + random.nextInt(3), d = 5 + random.nextInt(3);
        int minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
        for (int[] corner : new int[][]{{0, 0}, {w - 1, 0}, {0, d - 1}, {w - 1, d - 1}}) {
            int y = FeatureUtil.groundY(level, origin.getX() + corner[0], origin.getZ() + corner[1]);
            if (y == Integer.MIN_VALUE) return false;
            minY = Math.min(minY, y);
            maxY = Math.max(maxY, y);
        }
        if (maxY - minY > 5) return false;
        BlockPos base = new BlockPos(origin.getX(), minY + 1, origin.getZ());
        BlockState bricks = ModBlocks.CHOCOLATE_BRICKS.get().defaultBlockState();
        BlockState cracked = ModBlocks.CRACKED_CHOCOLATE_BRICKS.get().defaultBlockState();
        int h = 3 + random.nextInt(2);
        Direction doorSide = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        for (int x = 0; x < w; x++) {
            for (int z = 0; z < d; z++) {
                boolean wall = x == 0 || z == 0 || x == w - 1 || z == d - 1;
                BlockPos col = base.offset(x, 0, z);
                // Foundation down to the ground, floor, then walls with decay toward the top.
                for (int y = -1; y >= -5; y--) {
                    if (FeatureUtil.isGround(level.getBlockState(col.above(y)))) break;
                    FeatureUtil.setForce(level, col.above(y), bricks);
                }
                FeatureUtil.setForce(level, col.below(), random.nextInt(4) == 0 ? cracked : bricks);
                for (int y = 0; y < h + 1; y++) {
                    BlockPos p = col.above(y);
                    if (wall && y < h) {
                        boolean door = isDoor(doorSide, x, z, w, d) && y < 2;
                        float decay = y / (float) h * 0.55f;
                        if (!door && random.nextFloat() > decay) {
                            FeatureUtil.setForce(level, p, random.nextInt(3) == 0 ? cracked : bricks);
                            continue;
                        }
                    }
                    FeatureUtil.setForce(level, p, Blocks.AIR.defaultBlockState());
                }
            }
        }
        int size = doorSide.getAxis() == Direction.Axis.X ? w : d, back = doorSide.getAxisDirection() == Direction.AxisDirection.POSITIVE ? size / 2 - 1 : size - 2 - size / 2;
        BlockPos chest = base.offset(w / 2, 0, d / 2).relative(doorSide.getOpposite(), back);
        FeatureUtil.setForce(level, chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, doorSide));
        FeatureUtil.stockContainer(level, chest, LOOT, random);
        BlockPos corner = base.offset(1, 0, 1);
        FeatureUtil.setIfOpen(level, corner, random.nextBoolean() ? Blocks.CAKE.defaultBlockState() : ModBlocks.RED_GUMDROP_BLOCK.get().defaultBlockState());
        FeatureUtil.snowOver(level, base.offset(0, -1, 0), base.offset(w - 1, h + 1, d - 1), random, 0.6f);
        return true;
    }

    private static boolean isDoor(Direction side, int x, int z, int w, int d) {
        return switch (side) {
            case NORTH -> z == 0 && x == w / 2;
            case SOUTH -> z == d - 1 && x == w / 2;
            case WEST -> x == 0 && z == d / 2;
            default -> x == w - 1 && z == d / 2;
        };
    }
}
