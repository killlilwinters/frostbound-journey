package dev.frostbound.worldgen.feature;

import com.mojang.serialization.MapCodec;
import dev.frostbound.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Frost-crusted brass steam pipes rising out of the snow, bending, and ending in a puffing steam vent. */
public record ClockworkPipesFeature() implements Feature {
    public static final ClockworkPipesFeature INSTANCE = new ClockworkPipesFeature();
    public static final MapCodec<ClockworkPipesFeature> CODEC = MapCodec.unit(INSTANCE);

    @Override
    public MapCodec<ClockworkPipesFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        BlockPos ground = FeatureUtil.ground(level, origin);
        if (ground == null) return false;
        int pipes = 1 + random.nextInt(3);
        for (int i = 0; i < pipes; i++) {
            BlockPos start = FeatureUtil.ground(level, ground.offset(random.nextInt(7) - 3, 0, random.nextInt(7) - 3));
            if (start == null) continue;
            BlockPos p = start;
            // Buried root, then a rise.
            int rise = 2 + random.nextInt(4);
            for (int y = 0; y <= rise; y++) {
                BlockPos at = start.above(y);
                if (y == 0) FeatureUtil.setForce(level, at, pipe(Direction.Axis.Y));
                else if (!FeatureUtil.setIfOpen(level, at, pipe(Direction.Axis.Y))) break;
                p = at;
            }
            if (random.nextBoolean()) {
                Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                int run = 2 + random.nextInt(5);
                for (int k = 0; k < run; k++) {
                    BlockPos at = p.relative(d);
                    if (!FeatureUtil.setIfOpen(level, at, pipe(d.getAxis()))) break;
                    p = at;
                }
                int up = 1 + random.nextInt(2);
                for (int k = 0; k < up; k++) {
                    BlockPos at = p.above();
                    if (!FeatureUtil.setIfOpen(level, at, pipe(Direction.Axis.Y))) break;
                    p = at;
                }
            }
            FeatureUtil.setIfOpen(level, p.above(), ModBlocks.STEAM_VENT.get().defaultBlockState());
        }
        return true;
    }

    private static BlockState pipe(Direction.Axis axis) {
        return ModBlocks.BRASS_PIPE.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }
}
