package dev.frostbound.worldgen.feature;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/** Giant lollipop "mushroom": a candy stick crowned with a flat, spiral-swirled disc facing a random way. */
public record LollipopFeature(IntProvider stickHeight, IntProvider capRadius, Holder<BlockStateProvider> swirl,
                              Holder<BlockStateProvider> swirlAlt, Holder<BlockStateProvider> stick) implements Feature {
    public static final MapCodec<LollipopFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        net.minecraft.util.valueproviders.IntProviders.codec(2, 12).fieldOf("stick_height").forGetter(LollipopFeature::stickHeight),
        net.minecraft.util.valueproviders.IntProviders.codec(1, 5).fieldOf("cap_radius").forGetter(LollipopFeature::capRadius),
        BlockStateProvider.CODEC.fieldOf("swirl").forGetter(LollipopFeature::swirl),
        BlockStateProvider.CODEC.fieldOf("swirl_alt").forGetter(LollipopFeature::swirlAlt),
        BlockStateProvider.CODEC.fieldOf("stick").forGetter(LollipopFeature::stick)
    ).apply(i, LollipopFeature::new));

    @Override
    public MapCodec<LollipopFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        BlockPos ground = FeatureUtil.ground(level, origin);
        if (ground == null) return false;
        int h = stickHeight.sample(random);
        int r = capRadius.sample(random);
        for (int y = 1; y <= h; y++) {
            BlockState st = FeatureUtil.pick(stick, level, random, ground.above(y));
            if (st.hasProperty(RotatedPillarBlock.AXIS)) st = st.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
            if (!FeatureUtil.setIfOpen(level, ground.above(y), st)) return y > 1;
        }
        boolean faceX = random.nextBoolean();
        BlockPos centre = ground.above(h + r);
        double width = 1.6 + random.nextDouble() * 0.6;
        double spin = random.nextDouble() * Math.PI * 2;
        for (int u = -r; u <= r; u++) {
            for (int v = -r; v <= r; v++) {
                double rad = Math.sqrt(u * u + v * v);
                if (rad > r + 0.45) continue;
                double angle = Math.atan2(v, u) + spin;
                double phase = (rad + angle / (2 * Math.PI) * width * 2) / width;
                boolean main = Math.floorMod((long) Math.floor(phase), 2L) == 0;
                BlockPos p = faceX ? centre.offset(0, v, u) : centre.offset(u, v, 0);
                FeatureUtil.setIfOpen(level, p, FeatureUtil.pick(main ? swirl : swirlAlt, level, random, p));
            }
        }
        return true;
    }
}
