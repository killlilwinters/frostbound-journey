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
 * The crater of a crystal meteor: a bowl in the indigo snow whose terraces turned to pastel prism crystal, with a pond of dark mirror
 * ice at the bottom and the split meteor still glowing in it.
 */
public record MeteorCraterFeature(IntProvider radius) implements Feature {
    public static final MapCodec<MeteorCraterFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        net.minecraft.util.valueproviders.IntProviders.codec(4, 14).fieldOf("radius").forGetter(MeteorCraterFeature::radius)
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
        for (int k = 0; k < 8; k++) {       // on level snow only, or half the bowl ends up in a hillside
            double a = k * Math.PI / 4;
            int y = FeatureUtil.groundY(level, ground.getX() + (int) Math.round(Math.cos(a) * r), ground.getZ() + (int) Math.round(Math.sin(a) * r));
            if (y == Integer.MIN_VALUE || Math.abs(y - y0) > 4) return false;
        }
        BlockState snow = ModBlocks.INDIGO_SNOW_BLOCK.get().defaultBlockState();
        BlockState ice = ModBlocks.MIRROR_ICE.get().defaultBlockState();
        BlockState prism = ModBlocks.PRISM_CRYSTAL_BLOCK.get().defaultBlockState();
        double pond = r * 0.42, stepWide = 1.45;
        int deep = (int) Math.floor((r - pond) / stepWide);
        for (int dx = -r - 2; dx <= r + 2; dx++) {
            for (int dz = -r - 2; dz <= r + 2; dz++) {
                double angle = Math.atan2(dz, dx);
                double d = Math.hypot(dx, dz) + 0.5 * Math.sin(angle * 3 + r) + 0.35 * Math.sin(angle * 7 - r);
                if (d > r + 1.6) continue;
                BlockPos col = new BlockPos(ground.getX() + dx, y0, ground.getZ() + dz);
                int here = FeatureUtil.groundY(level, col.getX(), col.getZ());
                if (d > r) {       // the rim: broken crystal among the snow
                    if (here != Integer.MIN_VALUE && Math.abs(here - y0) <= 4 && random.nextInt(3) != 0) {
                        FeatureUtil.setForce(level, col.atY(here), prism);
                        if (random.nextInt(5) == 0) FeatureUtil.setIfOpen(level, col.atY(here + 1), prism);
                    }
                    continue;
                }
                int floor = y0 - Math.min(deep, (int) Math.floor((r - d) / stepWide));
                if (here != Integer.MIN_VALUE) floor = Math.max(Math.min(floor, here), y0 - deep);
                for (int y = floor + 1; y <= y0 + 12; y++) FeatureUtil.setForce(level, col.atY(y), Blocks.AIR.defaultBlockState());
                boolean water = d <= pond;
                FeatureUtil.setForce(level, col.atY(floor), water ? ice : random.nextInt(14) == 0 ? snow : prism);
                FeatureUtil.setForce(level, col.atY(floor - 1), water ? ice : prism);
            }
        }
        // The meteor itself, cracked and glowing in the middle of the pond.
        int floorC = y0 - deep;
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
