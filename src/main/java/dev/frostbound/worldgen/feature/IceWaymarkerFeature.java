package dev.frostbound.worldgen.feature;

import com.mojang.serialization.MapCodec;
import dev.frostbound.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Ancient glowing ice-lantern waymarker: a packed-ice cairn topped with an ice lantern. */
public record IceWaymarkerFeature() implements Feature {
    public static final IceWaymarkerFeature INSTANCE = new IceWaymarkerFeature();
    public static final MapCodec<IceWaymarkerFeature> CODEC = MapCodec.unit(INSTANCE);

    @Override
    public MapCodec<IceWaymarkerFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        BlockPos ground = FeatureUtil.ground(level, origin);
        if (ground == null) return false;
        int h = 2 + random.nextInt(2);
        for (int y = 1; y <= h; y++) {
            FeatureUtil.setIfOpen(level, ground.above(y), (y == h ? Blocks.BLUE_ICE : Blocks.PACKED_ICE).defaultBlockState());
        }
        FeatureUtil.setIfOpen(level, ground.above(h + 1), ModBlocks.ICE_LANTERN.get().defaultBlockState());
        if (random.nextBoolean()) FeatureUtil.setIfOpen(level, ground.offset(1, 1, 0), Blocks.PACKED_ICE.defaultBlockState());
        return true;
    }
}
