package dev.frostbound.worldgen.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/** A drift of star-lantern wisps hovering 2-4 blocks above the snowfield. */
public record FloatingLanternsFeature(Holder<BlockStateProvider> lantern, IntProvider count, int radius) implements Feature {
    public static final MapCodec<FloatingLanternsFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        BlockStateProvider.CODEC.fieldOf("lantern").forGetter(FloatingLanternsFeature::lantern),
        net.minecraft.util.valueproviders.IntProviders.codec(1, 16).fieldOf("count").forGetter(FloatingLanternsFeature::count),
        Codec.intRange(0, 12).fieldOf("radius").forGetter(FloatingLanternsFeature::radius)
    ).apply(i, FloatingLanternsFeature::new));

    @Override
    public MapCodec<FloatingLanternsFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        int n = count.sample(random);
        boolean any = false;
        for (int i = 0; i < n; i++) {
            int x = origin.getX() + random.nextInt(radius * 2 + 1) - radius;
            int z = origin.getZ() + random.nextInt(radius * 2 + 1) - radius;
            int g = FeatureUtil.groundY(level, x, z);
            if (g == Integer.MIN_VALUE) continue;
            BlockPos p = new BlockPos(x, g + 2 + random.nextInt(3), z);
            if (level.getBlockState(p).isAir() && level.getBlockState(p.below()).isAir()) {
                any |= FeatureUtil.set(level, p, FeatureUtil.pick(lantern, level, random, p));
            }
        }
        return any;
    }
}
