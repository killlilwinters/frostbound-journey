package dev.frostbound.worldgen.feature;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/** A few giant gumdrops of different colours and sizes huddled together: straight sides, a round top. */
public record GumdropFeature(Holder<BlockStateProvider> gum, IntProvider size) implements Feature {
    public static final MapCodec<GumdropFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        BlockStateProvider.CODEC.fieldOf("gum").forGetter(GumdropFeature::gum),
        IntProviders.codec(1, 4).fieldOf("size").forGetter(GumdropFeature::size)).apply(i, GumdropFeature::new));

    @Override
    public MapCodec<GumdropFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        boolean any = false;
        for (int n = 1 + random.nextInt(3); n > 0; n--) {
            BlockPos ground = FeatureUtil.ground(level, origin.offset(random.nextInt(9) - 4, 0, random.nextInt(9) - 4));
            if (ground == null || !FeatureUtil.isOpen(level.getBlockState(ground.above()))) continue;
            BlockState state = FeatureUtil.pick(gum, level, random, ground);
            int r = size.sample(random), h = r + 1;
            for (int y = -1; y <= h; y++) {
                double wide = y <= 0 ? r + .4 : (r + .4) * Math.sqrt(Math.max(0, 1 - Math.pow((double) y / (h + .4), 2.6)));
                for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dz * dz <= wide * wide) any |= FeatureUtil.setIfOpen(level, ground.offset(dx, y + 1, dz), state);
                }
            }
        }
        return any;
    }
}
