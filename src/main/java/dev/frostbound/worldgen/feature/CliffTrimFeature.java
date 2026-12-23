package dev.frostbound.worldgen.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/**
 * Runs once per chunk and dresses the rims of the ledges in it: the topping sticks out one block over the drop, runs down the wall in uneven
 * tongues and ends in drips. It covers a rim in long runs with gaps between them, and leaves steep stepped slopes alone. White icing on the
 * gingerbread canyons, snow with icicles everywhere else.
 */
public record CliffTrimFeature(Holder<BlockStateProvider> topping, Optional<Holder<BlockStateProvider>> drip, int least, int longest, float cover)
    implements Feature {
    public static final MapCodec<CliffTrimFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        BlockStateProvider.CODEC.fieldOf("topping").forGetter(CliffTrimFeature::topping),
        BlockStateProvider.CODEC.optionalFieldOf("drip").forGetter(CliffTrimFeature::drip),
        Codec.intRange(2, 32).fieldOf("cliff_height").forGetter(CliffTrimFeature::least),
        Codec.intRange(0, 8).fieldOf("longest_tongue").forGetter(CliffTrimFeature::longest),
        Codec.floatRange(0, 1).fieldOf("cover").forGetter(CliffTrimFeature::cover)
    ).apply(i, CliffTrimFeature::new));

    @Override
    public MapCodec<CliffTrimFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        int x0 = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(origin.getX())), z0 = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(origin.getZ()));
        int[][] ground = new int[18][18];
        for (int x = -1; x <= 16; x++) for (int z = -1; z <= 16; z++) ground[x + 1][z + 1] = FeatureUtil.groundY(level, x0 + x, z0 + z);
        boolean any = false;
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int y = ground[x + 1][z + 1];
                if (y == Integer.MIN_VALUE || !level.getBiome(new BlockPos(x0 + x, y, z0 + z)).equals(level.getBiome(origin))) continue;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    int below = ground[x + 1 + d.getStepX()][z + 1 + d.getStepZ()];
                    int behind = ground[x + 1 - d.getStepX()][z + 1 - d.getStepZ()];
                    if (y - below < least || behind == Integer.MIN_VALUE || behind > y + 1) continue;
                    float run = swell(x0 + x, z0 + z, y);
                    if (run >= cover) continue;
                    any |= pour(level, random, new BlockPos(x0 + x + d.getStepX(), y, z0 + z + d.getStepZ()), y - below - 2, 1 - run / cover);
                }
            }
        }
        return any;
    }

    /** 0 to 1, changing slowly from block to block along a rim and evenly spread, so that runs of icing carry on across chunk borders. */
    private static float swell(int x, int z, int y) {
        double wave = Math.sin(x * 0.43 + y * 1.7) + Math.sin(z * 0.47 - y * 2.3) + 0.6 * Math.sin((x + z) * 0.21 + y);
        return (float) Math.clamp(wave / 4.2 + 0.5, 0, 1);
    }

    private boolean pour(WorldGenLevel level, RandomSource random, BlockPos lip, int room, float thick) {
        if (!FeatureUtil.setIfOpen(level, lip, FeatureUtil.pick(topping, level, random, lip))) return false;
        int tongue = Math.min(room, longest == 0 ? 0 : Math.max(0, Math.round(longest * thick) + random.nextInt(3) - 1));
        BlockPos p = lip.below();
        for (int k = 0; k < tongue && level.getBlockState(p).isAir(); k++, p = p.below()) FeatureUtil.set(level, p, FeatureUtil.pick(topping, level, random, p));
        if (random.nextInt(5) < 3 && level.getBlockState(p).isAir()) {
            if (drip.isEmpty()) {
                FeatureUtil.hangIcicle(level, p, 1 + random.nextInt(3));
            } else {
                BlockState state = FeatureUtil.pick(drip.get(), level, random, p);
                FeatureUtil.set(level, p, state);
            }
        }
        return true;
    }
}
