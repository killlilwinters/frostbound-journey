package dev.frostbound.worldgen.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;

/** Lets a wide set piece stand only where the ground around it, {@code radius} blocks away in eight directions, lies within {@code most} blocks of its own. */
public record LevelGroundFilter(int radius, int most) implements PlacementFilter {
    public static final MapCodec<LevelGroundFilter> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        Codec.intRange(1, 16).fieldOf("radius").forGetter(LevelGroundFilter::radius),
        Codec.intRange(0, 32).fieldOf("most").forGetter(LevelGroundFilter::most)
    ).apply(i, LevelGroundFilter::new));

    @Override
    public boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos origin) {
        int here = context.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, origin.getX(), origin.getZ());
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4;
            int there = context.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, origin.getX() + (int) Math.round(Math.cos(a) * radius), origin.getZ() + (int) Math.round(Math.sin(a) * radius));
            if (Math.abs(there - here) > most) return false;
        }
        return true;
    }

    @Override
    public MapCodec<LevelGroundFilter> codec() {
        return CODEC;
    }
}
