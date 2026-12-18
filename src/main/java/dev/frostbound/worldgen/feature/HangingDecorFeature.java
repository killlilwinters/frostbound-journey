package dev.frostbound.worldgen.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/**
 * Dangles decorations beneath foliage (or any overhang): tinsel strands, lantern fruit, or lanterns on chains.
 * Scans a column at random spots around the origin for a leaf with open air below it.
 */
public record HangingDecorFeature(Holder<BlockStateProvider> block, IntProvider length, int tries, int radius,
                                  boolean chain, boolean leavesOnly) implements Feature {
    public static final MapCodec<HangingDecorFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        BlockStateProvider.CODEC.fieldOf("block").forGetter(HangingDecorFeature::block),
        net.minecraft.util.valueproviders.IntProviders.codec(1, 24).fieldOf("length").forGetter(HangingDecorFeature::length),
        Codec.intRange(1, 256).fieldOf("tries").forGetter(HangingDecorFeature::tries),
        Codec.intRange(0, 15).fieldOf("radius").forGetter(HangingDecorFeature::radius),
        Codec.BOOL.optionalFieldOf("chain", false).forGetter(HangingDecorFeature::chain),
        Codec.BOOL.optionalFieldOf("leaves_only", true).forGetter(HangingDecorFeature::leavesOnly)
    ).apply(i, HangingDecorFeature::new));

    @Override
    public MapCodec<HangingDecorFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        int placed = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int t = 0; t < tries; t++) {
            int x = origin.getX() + random.nextInt(radius * 2 + 1) - radius;
            int z = origin.getZ() + random.nextInt(radius * 2 + 1) - radius;
            int top = Math.min(level.getMaxY() - 2, origin.getY() + 36);
            for (int y = top; y > origin.getY() - 8; y--) {
                m.set(x, y, z);
                BlockState s = level.getBlockState(m);
                boolean anchor = FeatureUtil.isFoliage(s) || (!leavesOnly && FeatureUtil.isGround(s) && s.isFaceSturdy(level, m, Direction.DOWN));
                if (!anchor) continue;
                BlockPos below = m.below();
                if (!level.getBlockState(below).isAir()) break;
                if (hang(level, random, below)) placed++;
                break;
            }
        }
        return placed > 0;
    }

    private boolean hang(WorldGenLevel level, RandomSource random, BlockPos start) {
        int len = length.sample(random);
        BlockPos p = start;
        if (chain) {
            for (int i = 0; i < len - 1; i++) {
                if (!level.getBlockState(p).isAir() || !level.getBlockState(p.below()).isAir()) return false;
                FeatureUtil.set(level, p, Blocks.IRON_CHAIN.defaultBlockState());
                p = p.below();
            }
            if (!level.getBlockState(p).isAir()) return false;
            return FeatureUtil.set(level, p, FeatureUtil.pick(block, level, random, p));
        }
        boolean any = false;
        for (int i = 0; i < len; i++) {
            if (!level.getBlockState(p).isAir() || p.getY() <= level.getMinY() + 2) break;
            FeatureUtil.set(level, p, FeatureUtil.pick(block, level, random, p));
            any = true;
            p = p.below();
        }
        return any;
    }
}
