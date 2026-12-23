package dev.frostbound.worldgen.feature;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/** A small patch of gems pressed flush into a cliff, every block its own colour, like gumdrops in gingerbread. */
public record WallGemsFeature(Holder<BlockStateProvider> gems) implements Feature {
    public static final MapCodec<WallGemsFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        BlockStateProvider.CODEC.fieldOf("gems").forGetter(WallGemsFeature::gems)).apply(i, WallGemsFeature::new));

    @Override
    public MapCodec<WallGemsFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        CanyonWalls.Spot wall = CanyonWalls.find(level, random, origin, 5, 12);
        if (wall == null) return false;
        BlockPos start = wall.rock().above(1 + random.nextInt(Math.max(1, wall.height() - 4)));
        Direction side = wall.out().getClockWise();
        int wide = 2 + random.nextInt(2), high = 2 + random.nextInt(2);
        boolean any = false;
        for (int u = 0; u < wide; u++) {
            for (int v = 0; v < high; v++) {
                if (wide * high > 4 && random.nextInt(5) == 0) continue;
                // follow the wall when it steps back or forward
                for (int w = 1; w >= -1; w--) {
                    BlockPos p = start.relative(side, u).above(v).relative(wall.out(), w);
                    if (!CanyonWalls.reach(origin, p.getX(), p.getZ()) || !FeatureUtil.isGround(level.getBlockState(p))) continue;
                    if (level.getBlockState(p.relative(wall.out())).isAir()) any |= FeatureUtil.setForce(level, p, FeatureUtil.pick(gems, level, random, p));
                    break;
                }
            }
        }
        return any;
    }
}
