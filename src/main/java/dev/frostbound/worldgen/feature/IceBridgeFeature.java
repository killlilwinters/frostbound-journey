package dev.frostbound.worldgen.feature;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Natural ice bridges: finds a chasm next to the origin and spans it with a gently arched band of packed and blue ice. */
public record IceBridgeFeature() implements Feature {
    public static final IceBridgeFeature INSTANCE = new IceBridgeFeature();
    public static final MapCodec<IceBridgeFeature> CODEC = MapCodec.unit(INSTANCE);

    @Override
    public MapCodec<IceBridgeFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        BlockPos start = FeatureUtil.ground(level, origin);
        if (start == null) return false;
        int y0 = start.getY();
        for (Direction dir : Direction.Plane.HORIZONTAL.shuffledCopy(random)) {
            int gapStart = -1, gapEnd = -1;
            for (int i = 1; i <= 14; i++) {
                BlockPos col = start.relative(dir, i);
                int g = FeatureUtil.groundY(level, col.getX(), col.getZ());
                if (g == Integer.MIN_VALUE) g = level.getMinY();
                if (gapStart < 0 && y0 - g >= 6) gapStart = i;
                else if (gapStart > 0 && g >= y0 - 1) { gapEnd = i; break; }
            }
            if (gapStart < 0 || gapEnd < 0 || gapEnd - gapStart < 3) continue;
            int span = gapEnd - gapStart + 2;
            Direction side = dir.getClockWise();
            for (int k = 0; k <= span; k++) {
                int lift = (int) Math.round(Math.sin(Math.PI * k / span) * span * 0.18);
                BlockPos c = start.relative(dir, gapStart - 1 + k).atY(y0 + lift);
                for (int w = -1; w <= 1; w++) {
                    BlockState s = (w == 0 ? Blocks.PACKED_ICE : (random.nextBoolean() ? Blocks.BLUE_ICE : Blocks.PACKED_ICE)).defaultBlockState();
                    BlockPos p = c.relative(side, w);
                    FeatureUtil.setIfOpen(level, p, s);
                    if (level.getBlockState(p.below()).isAir() && random.nextInt(3) == 0) FeatureUtil.hangIcicle(level, p.below(), 1 + random.nextInt(3));
                }
            }
            return true;
        }
        return false;
    }
}
