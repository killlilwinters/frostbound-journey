package dev.frostbound.worldgen.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.worldgen.FrostboundBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.synth.Noise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/**
 * The great hall of the crystal caverns: a vaulted passage that a frozen river has worn into the rock. Its course is a line in a noise, so it
 * winds on from chunk to chunk for as long as the caverns last. The ice lies in level reaches three blocks apart, joined by frozen falls, and
 * the banks climb to the walls in steps of snow and calcite. Only natural rock gives way. Placed once in each chunk.
 */
public record FrozenCaveRiverFeature(ResourceKey<NormalNoise> course, float river, float hall, int height, int bottom, int top) implements Feature {
    public static final MapCodec<FrozenCaveRiverFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        ResourceKey.codec(Registries.NOISE).fieldOf("course").forGetter(FrozenCaveRiverFeature::course),
        Codec.floatRange(1, 8).fieldOf("river").forGetter(FrozenCaveRiverFeature::river),
        Codec.floatRange(4, 24).fieldOf("hall").forGetter(FrozenCaveRiverFeature::hall),
        Codec.intRange(4, 32).fieldOf("height").forGetter(FrozenCaveRiverFeature::height),
        Codec.INT.fieldOf("bottom").forGetter(FrozenCaveRiverFeature::bottom),
        Codec.INT.fieldOf("top").forGetter(FrozenCaveRiverFeature::top)
    ).apply(i, FrozenCaveRiverFeature::new));
    private static final int REACH = 3, STEP = 3;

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
                // how many blocks it is to the middle of the river, from the noise and how steeply it rises here
                double here = line.get(x, 0, z);
                double slope = Math.hypot(line.get(x + STEP, 0, z) - line.get(x - STEP, 0, z), line.get(x, 0, z + STEP) - line.get(x, 0, z - STEP)) / (2 * STEP);
                double off = Math.abs(here) / Math.max(slope, 0.008);
                double rough = line.get(x * 9, 700, z * 9), wall = hall * (1 + 0.25 * line.get(x * 2, -700, z * 2)) + 1.6 * rough;
                if (off < wall + 2) any |= column(level, random, line, x, z, off, wall, rough);
            }
        }
        return any;
    }

    private boolean column(WorldGenLevel level, RandomSource random, Noise line, int x, int z, double off, double wall, double rough) {
        double middle = (bottom + top) / 2.0, depth = Math.clamp(middle + 0.9 * (top - bottom) * line.get(x * 0.3 + 7000, 0, z * 0.3), bottom, top);
        int ice = (int) Math.floor(depth / REACH) * REACH;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(x, ice + 2, z);
        if (!level.getBiome(at).is(FrostboundBiomes.SOLSTICE_CRYSTAL_CAVERNS)) return false;
        double width = river * (1 + 0.3 * line.get(x * 3, 300, z * 3)), out = Math.max(0, off - width) / Math.max(1, wall - width);
        int floor = off < width ? ice : ice + Math.clamp((int) Math.floor(out * 5.5 + rough - 0.6), 0, 5);
        double vault = 5 + height * Math.sqrt(Math.max(0, 1 - off * off / (wall * wall))) + 2.5 * line.get(x * 14, 900, z * 14);
        int ceiling = (int) Math.floor(depth + vault);
        boolean inside = off < wall, any = false;
        for (int y = ceiling + 2; y > floor; y--) {
            at.setY(y);
            if ((y & 3) == 3 && !level.getBiome(at).is(FrostboundBiomes.SOLSTICE_CRYSTAL_CAVERNS)) {
                y -= 3;
                continue;
            }
            BlockState here = level.getBlockState(at);
            boolean wet = !here.getFluidState().isEmpty();
            if (inside && y <= ceiling) {
                if (wet || isRock(here)) any |= FeatureUtil.setForce(level, at, Blocks.AIR.defaultBlockState());
            } else if (wet) {
                FeatureUtil.setForce(level, at, Blocks.DEEPSLATE.defaultBlockState());       // no lake hangs on the wall
            }
        }
        if (!inside) return any;
        for (int y = floor; y > floor - 4; y--) {
            at.setY(y);
            BlockState here = level.getBlockState(at);
            if (here.isAir() || !here.getFluidState().isEmpty() || isRock(here)) {
                FeatureUtil.setForce(level, at, off < width ? ice(floor - y) : y == floor ? bank(random, floor - ice, rough) : Blocks.DEEPSLATE.defaultBlockState());
            }
        }
        return true;
    }

    private static BlockState ice(int down) {
        return down == 0 ? ModBlocks.MIRROR_ICE.get().defaultBlockState() : down == 1 ? Blocks.BLUE_ICE.defaultBlockState() : Blocks.PACKED_ICE.defaultBlockState();
    }

    /** Snow and pale calcite by the water, bare rock towards the wall. */
    private static BlockState bank(RandomSource random, int rise, double rough) {
        if (rise > 2 && random.nextInt(5) < rise) return (rough > 0 ? Blocks.TUFF : Blocks.DEEPSLATE).defaultBlockState();
        return (rough + 0.3 * random.nextFloat() > 0.25 ? Blocks.CALCITE : Blocks.SNOW_BLOCK).defaultBlockState();
    }

    private static boolean isRock(BlockState s) {
        return s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.DIRT) || s.is(BlockTags.ORES) || s.is(Blocks.GRAVEL) || s.is(Blocks.CALCITE)
            || s.is(BlockTags.ICE) || s.is(Blocks.CLAY) || s.is(Blocks.MAGMA_BLOCK) || s.is(Blocks.GLOW_LICHEN);
    }
}
