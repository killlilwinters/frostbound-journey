package dev.frostbound.worldgen.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.worldgen.FrostboundBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/**
 * A frozen river that winds through the crystal caverns, wherever a cave crosses its course. The course is a line in a noise, so it runs on
 * from chunk to chunk. The ice lies in level reaches three blocks apart, joined by frozen falls, between banks of snow and calcite.
 * Placed once in each chunk.
 */
public record FrozenCaveRiverFeature(ResourceKey<NormalNoise> course, float width, int bottom, int top) implements Feature {
    public static final MapCodec<FrozenCaveRiverFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        ResourceKey.codec(Registries.NOISE).fieldOf("course").forGetter(FrozenCaveRiverFeature::course),
        Codec.floatRange(0, 1).fieldOf("width").forGetter(FrozenCaveRiverFeature::width),
        Codec.INT.fieldOf("bottom").forGetter(FrozenCaveRiverFeature::bottom),
        Codec.INT.fieldOf("top").forGetter(FrozenCaveRiverFeature::top)
    ).apply(i, FrozenCaveRiverFeature::new));
    private static final int REACH = 3;

    @Override
    public MapCodec<FrozenCaveRiverFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        var line = level.getLevel().getChunkSource().randomState().getOrCreateNoise(course);
        int x0 = origin.getX() & ~15, z0 = origin.getZ() & ~15;
        boolean any = false;
        for (int x = x0; x < x0 + 16; x++) {
            for (int z = z0; z < z0 + 16; z++) {
                double off = Math.abs(line.get(x, 0, z)) / width;
                if (off < 1.6) any |= column(level, random, x, z, off);
            }
        }
        return any;
    }

    private boolean column(WorldGenLevel level, RandomSource random, int x, int z, double off) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(x, top, z);
        boolean any = false;
        int open = 0;
        for (int y = top; y > bottom; y--) {
            at.setY(y);
            BlockState here = level.getBlockState(at);
            if (here.isAir()) {
                open++;
                continue;
            }
            if (open >= 4 && FeatureUtil.isGround(here) && level.getBiome(at).is(FrostboundBiomes.SOLSTICE_CRYSTAL_CAVERNS)) {
                if (off < 1) river(level, x, y, z);
                else if (random.nextFloat() < 2.4 - off * 1.4) FeatureUtil.set(level, at, (random.nextInt(4) == 0 ? Blocks.CALCITE : Blocks.SNOW_BLOCK).defaultBlockState());
                any = true;
            }
            open = 0;
        }
        return any;
    }

    private static void river(WorldGenLevel level, int x, int floor, int z) {
        int ice = Math.floorDiv(floor, REACH) * REACH;
        for (int y = floor; y > ice; y--) FeatureUtil.setForce(level, new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
        FeatureUtil.setForce(level, new BlockPos(x, ice, z), ModBlocks.MIRROR_ICE.get().defaultBlockState());
        for (int k = 1; k <= REACH; k++) FeatureUtil.setForce(level, new BlockPos(x, ice - k, z), (k == 1 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE).defaultBlockState());
    }
}
