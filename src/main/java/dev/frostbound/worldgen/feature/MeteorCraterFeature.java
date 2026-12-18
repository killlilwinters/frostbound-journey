package dev.frostbound.worldgen.feature;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Iridescent crystal meteor crater: a shallow bowl in the indigo snow with a dark mirror-ice pond, a ring of
 * pastel prism crystals on the raised rim, and the shattered prism meteor still glowing at the heart.
 */
public record MeteorCraterFeature(IntProvider radius) implements Feature {
    public static final MapCodec<MeteorCraterFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        net.minecraft.util.valueproviders.IntProviders.codec(4, 13).fieldOf("radius").forGetter(MeteorCraterFeature::radius)
    ).apply(i, MeteorCraterFeature::new));

    @Override
    public MapCodec<MeteorCraterFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        BlockPos ground = FeatureUtil.ground(level, origin);
        if (ground == null) return false;
        int r = radius.sample(random);
        int y0 = ground.getY();
        BlockState snow = ModBlocks.INDIGO_SNOW_BLOCK.get().defaultBlockState();
        BlockState ice = ModBlocks.MIRROR_ICE.get().defaultBlockState();
        BlockState prism = ModBlocks.PRISM_CRYSTAL_BLOCK.get().defaultBlockState();
        double pond = r * 0.42;
        for (int dx = -r - 2; dx <= r + 2; dx++) {
            for (int dz = -r - 2; dz <= r + 2; dz++) {
                double d = Math.hypot(dx, dz) + random.nextDouble() * 0.6 - 0.3;
                BlockPos col = new BlockPos(ground.getX() + dx, y0, ground.getZ() + dz);
                if (d <= r) {
                    double depth = (1 - (d / r) * (d / r)) * r * 0.32;
                    int floor = y0 - (int) Math.round(depth);
                    for (int y = floor + 1; y <= y0 + 8; y++) FeatureUtil.setForce(level, col.atY(y), Blocks.AIR.defaultBlockState());
                    FeatureUtil.setForce(level, col.atY(floor), d <= pond ? ice : snow);
                    FeatureUtil.setForce(level, col.atY(floor - 1), d <= pond ? ice : snow);
                } else if (d <= r + 1.6) {
                    FeatureUtil.setForce(level, col.atY(y0), snow);
                    FeatureUtil.setIfOpen(level, col.atY(y0 + 1), snow);
                    if (random.nextInt(4) == 0) {
                        int tall = 1 + random.nextInt(3);
                        for (int k = 2; k < 2 + tall; k++) FeatureUtil.setIfOpen(level, col.atY(y0 + k), prism);
                    }
                }
            }
        }
        // The meteor itself, cracked and glowing in the middle of the pond.
        int floorC = y0 - (int) Math.round(r * 0.32);
        BlockPos core = ground.atY(floorC + 1);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = 0; dy <= 2; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (Math.abs(dx) + Math.abs(dy - 1) + Math.abs(dz) <= 2 && random.nextInt(6) != 0) {
                        FeatureUtil.setForce(level, core.offset(dx, dy, dz), prism);
                    }
                }
            }
        }
        FeatureUtil.setForce(level, core.above(), ModBlocks.CRYO_GLOWSTONE.get().defaultBlockState());
        return true;
    }
}
