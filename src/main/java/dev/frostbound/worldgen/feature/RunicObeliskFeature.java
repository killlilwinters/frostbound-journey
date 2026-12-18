package dev.frostbound.worldgen.feature;

import com.mojang.serialization.MapCodec;
import dev.frostbound.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/** An ancient deepslate obelisk etched with glowing cyan runes, frosted with moss and hung with icicles. */
public record RunicObeliskFeature() implements Feature {
    public static final RunicObeliskFeature INSTANCE = new RunicObeliskFeature();
    public static final MapCodec<RunicObeliskFeature> CODEC = MapCodec.unit(INSTANCE);

    @Override
    public MapCodec<RunicObeliskFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        BlockPos ground = FeatureUtil.ground(level, origin);
        if (ground == null) return false;
        BlockState polished = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        BlockState tiles = Blocks.DEEPSLATE_TILES.defaultBlockState();
        BlockState runic = ModBlocks.RUNIC_DEEPSLATE.get().defaultBlockState();
        // Plinth, sunk to meet uneven ground.
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int y = -3; y <= 1; y++) {
                    BlockPos p = ground.offset(dx, y, dz);
                    if (y <= 0 && FeatureUtil.isGround(level.getBlockState(p)) && y < 0) continue;
                    FeatureUtil.setForce(level, p, polished);
                }
                if (random.nextInt(3) == 0) FeatureUtil.setIfOpen(level, ground.offset(dx, 2, dz), Blocks.MOSS_CARPET.defaultBlockState());
            }
        }
        int h = 6 + random.nextInt(5);
        boolean wide = random.nextInt(3) == 0;
        for (int y = 2; y < 2 + h; y++) {
            BlockState s = (y % 2 == 0) ? runic : tiles;
            FeatureUtil.setForce(level, ground.above(y), s);
            if (wide && y < 2 + h - 2) {
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    if (y % 3 == 0) FeatureUtil.setForce(level, ground.above(y).relative(d), tiles);
                }
            }
        }
        int top = 2 + h;
        FeatureUtil.setForce(level, ground.above(top), Blocks.CHISELED_DEEPSLATE.defaultBlockState());
        FeatureUtil.setForce(level, ground.above(top + 1), runic);
        // A lip near the top with icicles hanging beneath it.
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos lip = ground.above(top - 1).relative(d);
            FeatureUtil.setForce(level, lip, polished);
            FeatureUtil.hangIcicle(level, lip.below(), 1 + random.nextInt(3));
            if (random.nextBoolean()) FeatureUtil.setIfOpen(level, lip.above(), Blocks.SNOW.defaultBlockState());
        }
        FeatureUtil.setIfOpen(level, ground.above(top + 2), Blocks.SNOW.defaultBlockState());
        return true;
    }
}
