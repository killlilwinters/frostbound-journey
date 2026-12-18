package dev.frostbound.worldgen.feature;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/** A steaming Hot Cocoa Spring: an oval pool sunk into the canyon floor, sealed in gingerbread and ringed by wafer ledges. */
public record CocoaSpringFeature(IntProvider radius) implements Feature {
    public static final MapCodec<CocoaSpringFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        net.minecraft.util.valueproviders.IntProviders.codec(2, 8).fieldOf("radius").forGetter(CocoaSpringFeature::radius)
    ).apply(i, CocoaSpringFeature::new));

    @Override
    public MapCodec<CocoaSpringFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        BlockPos ground = FeatureUtil.ground(level, origin);
        if (ground == null) return false;
        int r = radius.sample(random);
        double rx = r + random.nextDouble(), rz = r + random.nextDouble() * 1.5;
        int y0 = ground.getY();
        // Needs fairly level ground so the pool doesn't spill down a cliff.
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int y = FeatureUtil.groundY(level, ground.getX() + d.getStepX() * (r + 1), ground.getZ() + d.getStepZ() * (r + 1));
            if (y == Integer.MIN_VALUE || Math.abs(y - y0) > 2) return false;
        }
        BlockState cocoa = ModBlocks.HOT_COCOA.get().defaultBlockState();
        BlockState wafer = ModBlocks.WAFER_BLOCK.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        BlockState seal = ModBlocks.GINGERBREAD_STONE.get().defaultBlockState();
        int ext = (int) Math.ceil(Math.max(rx, rz)) + 2;
        for (int dx = -ext; dx <= ext; dx++) {
            for (int dz = -ext; dz <= ext; dz++) {
                double e = (dx * dx) / (rx * rx) + (dz * dz) / (rz * rz);
                BlockPos col = new BlockPos(ground.getX() + dx, y0, ground.getZ() + dz);
                if (e <= 1.0) {
                    int depth = e < 0.45 ? 3 : 2;
                    for (int k = 0; k < depth; k++) FeatureUtil.setForce(level, col.below(k), cocoa);
                    FeatureUtil.setForce(level, col.below(depth), seal);
                    for (int k = 1; k <= 4; k++) FeatureUtil.setForce(level, col.above(k), Blocks.AIR.defaultBlockState());
                } else if (e <= 1.9) {
                    FeatureUtil.setForce(level, col, wafer);
                    FeatureUtil.setForce(level, col.below(), seal);
                    for (int k = 1; k <= 3; k++) {
                        BlockState above = level.getBlockState(col.above(k));
                        if (!above.isAir() && FeatureUtil.isOpen(above)) FeatureUtil.set(level, col.above(k), Blocks.AIR.defaultBlockState());
                    }
                    if (random.nextInt(9) == 0) FeatureUtil.setIfOpen(level, col.above(), ModBlocks.WHITE_ICING_BLOCK.get().defaultBlockState());
                }
            }
        }
        return true;
    }
}
