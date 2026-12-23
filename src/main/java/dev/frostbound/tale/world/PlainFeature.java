package dev.frostbound.tale.world;

import com.mojang.serialization.MapCodec;
import dev.frostbound.worldgen.feature.FeatureUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/** A landmark without settings of its own: everything about it is decided by the ground it stands on and by chance. */
final class PlainFeature implements Feature {
    interface Builder {
        boolean build(Brush brush);
    }

    private final MapCodec<PlainFeature> codec = MapCodec.unit(this);
    private final Builder builder;

    PlainFeature(Builder builder) {
        this.builder = builder;
    }

    @Override
    public MapCodec<PlainFeature> codec() {
        return codec;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        BlockPos ground = FeatureUtil.ground(level, origin);
        if (ground == null) return false;
        Brush brush = new Brush(level, random, ground);
        boolean built = builder.build(brush);
        brush.finish();
        return built;
    }
}
