package dev.frostbound.worldgen.feature;

import com.mojang.serialization.MapCodec;
import dev.frostbound.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Rustic wooden lantern arch of the Gift Tundra: spruce posts, a holly-trimmed beam and lanterns on chains. */
public record LanternArchFeature() implements Feature {
    public static final LanternArchFeature INSTANCE = new LanternArchFeature();
    public static final MapCodec<LanternArchFeature> CODEC = MapCodec.unit(INSTANCE);

    @Override
    public MapCodec<LanternArchFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        Direction axis = random.nextBoolean() ? Direction.EAST : Direction.SOUTH;
        int half = 2 + random.nextInt(2);
        BlockPos left = FeatureUtil.ground(level, origin.relative(axis, -half));
        BlockPos right = FeatureUtil.ground(level, origin.relative(axis, half));
        if (left == null || right == null || Math.abs(left.getY() - right.getY()) > 2) return false;
        int top = Math.max(left.getY(), right.getY()) + 4 + random.nextInt(2);
        BlockState post = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
        for (BlockPos foot : new BlockPos[]{left, right}) {
            for (int y = foot.getY() + 1; y <= top; y++) FeatureUtil.setIfOpen(level, foot.atY(y), post);
        }
        BlockState beam = Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis.getAxis());
        BlockPos mid = origin.atY(top);
        for (int k = -half - 1; k <= half + 1; k++) {
            BlockPos b = mid.relative(axis, k);
            FeatureUtil.setIfOpen(level, b, beam);
            if (Math.abs(k) <= half && random.nextInt(3) != 0) FeatureUtil.setIfOpen(level, b.above(), ModBlocks.HOLLY_BUSH.get().defaultBlockState());
            else FeatureUtil.setIfOpen(level, b.above(), Blocks.SNOW.defaultBlockState());
        }
        BlockState lantern = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        for (int k = -half + 1; k <= half - 1; k += Math.max(1, half - 1)) {
            BlockPos under = mid.relative(axis, k).below();
            if (FeatureUtil.setIfOpen(level, under, Blocks.IRON_CHAIN.defaultBlockState())) {
                FeatureUtil.setIfOpen(level, under.below(), lantern);
            }
        }
        return true;
    }
}
