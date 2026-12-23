package dev.frostbound.worldgen.feature;

import com.mojang.serialization.MapCodec;
import dev.frostbound.Frostbound;
import dev.frostbound.block.GiantToyBlock;
import dev.frostbound.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Giant wooden alphabet blocks as a child left them: one alone, two side by side, or two with a third on top. Some rattle,
 * because there is a cache in the middle.
 */
public record GiantToyBlockFeature() implements Feature {
    public static final GiantToyBlockFeature INSTANCE = new GiantToyBlockFeature();
    public static final MapCodec<GiantToyBlockFeature> CODEC = MapCodec.unit(INSTANCE);
    public static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("chests/toybox"));
    private static final int S = GiantToyBlock.SIZE, KINDS = 6, UNEVEN = 2;

    @Override
    public MapCodec<GiantToyBlockFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        BlockPos first = stand(level, origin.getX(), origin.getZ());
        if (first == null) return false;
        int kind = random.nextInt(KINDS);
        cube(level, random, first, kind);
        if (random.nextInt(5) < 2) return true;

        Direction along = Direction.Plane.HORIZONTAL.getRandomDirection(random), aside = along.getClockWise();
        int gap = random.nextInt(2), shift = random.nextInt(3) - 1;
        BlockPos beside = first.relative(along, S + gap).relative(aside, shift);
        BlockPos second = stand(level, beside.getX(), beside.getZ());
        if (second == null) return true;
        cube(level, random, second, other(random, kind));
        if (second.getY() == first.getY() && random.nextInt(3) != 0) {
            cube(level, random, first.relative(along, 1 + random.nextInt(2)).above(S), other(random, kind));
        }
        return true;
    }

    private static int other(RandomSource random, int kind) {
        return (kind + 1 + random.nextInt(KINDS - 1)) % KINDS;
    }

    /** The lowest north-western corner of a cube that rests on the lowest ground under it, or null where it would hang over a slope. */
    private static BlockPos stand(WorldGenLevel level, int x, int z) {
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        for (int dx = 0; dx < S; dx++) {
            for (int dz = 0; dz < S; dz++) {
                int y = FeatureUtil.groundY(level, x + dx, z + dz);
                if (y == Integer.MIN_VALUE || level.getBlockState(new BlockPos(x + dx, y, z + dz)).is(ModBlocks.GIANT_TOY_BLOCK.get())) return null;
                low = Math.min(low, y);
                high = Math.max(high, y);
            }
        }
        return high - low > UNEVEN || level.isWaterAt(new BlockPos(x, low + 1, z)) ? null : new BlockPos(x, low + 1, z);
    }

    private static void cube(WorldGenLevel level, RandomSource random, BlockPos corner, int kind) {
        for (int x = 0; x < S; x++) {
            for (int y = 0; y < S; y++) {
                for (int z = 0; z < S; z++) {
                    FeatureUtil.setForce(level, corner.offset(x, y, z), ModBlocks.GIANT_TOY_BLOCK.get().piece(kind, x, y, z));
                }
            }
        }
        if (random.nextInt(3) == 0) {
            BlockPos middle = corner.offset(1, 1, 1);
            BlockState cache = Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP);
            FeatureUtil.setForce(level, middle, cache);
            FeatureUtil.stockContainer(level, middle, LOOT, random);
        }
        FeatureUtil.snowOver(level, corner.above(S - 1), corner.offset(S - 1, S - 1, S - 1), random, 1.0F);
    }
}
