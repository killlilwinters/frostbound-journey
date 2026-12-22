package dev.frostbound.worldgen.feature;

import com.mojang.serialization.MapCodec;
import dev.frostbound.block.BrassPipeBlock;
import dev.frostbound.outpost.OutpostModule;
import dev.frostbound.registry.ModBlocks;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Frost-crusted brass steam pipes rising out of the snow, bending, and ending in a puffing steam vent. */
public record ClockworkPipesFeature() implements Feature {
    public static final ClockworkPipesFeature INSTANCE = new ClockworkPipesFeature();
    public static final MapCodec<ClockworkPipesFeature> CODEC = MapCodec.unit(INSTANCE);

    @Override
    public MapCodec<ClockworkPipesFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        BlockPos ground = FeatureUtil.ground(level, origin);
        if (ground == null || OutpostModule.claims(level, ground)) return false;
        int pipes = 1 + random.nextInt(3);
        for (int i = 0; i < pipes; i++) {
            BlockPos start = FeatureUtil.ground(level, ground.offset(random.nextInt(7) - 3, 0, random.nextInt(7) - 3));
            if (start == null) continue;
            // The route first, from the buried root upwards, so that every turn can get its elbow.
            var route = new ArrayList<Direction>();
            BlockPos p = start;
            for (int rise = 2 + random.nextInt(4); rise > 0 && level.isEmptyBlock(p.above()); rise--) {
                route.add(Direction.UP);
                p = p.above();
            }
            if (route.isEmpty()) continue;
            if (random.nextBoolean()) {
                Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                var branch = new ArrayList<Direction>();
                BlockPos q = p;
                for (int run = 2 + random.nextInt(5); run > 0 && level.isEmptyBlock(q.relative(side)); run--) {
                    branch.add(side);
                    q = q.relative(side);
                }
                if (!branch.isEmpty() && level.isEmptyBlock(q.above()) && level.isEmptyBlock(q.above(2))) {
                    branch.add(Direction.UP);
                    route.addAll(branch);
                    p = q.above();
                }
            }
            p = start;
            Direction from = Direction.DOWN;
            for (Direction to : route) {
                FeatureUtil.setForce(level, p, BrassPipeBlock.between(from, to));
                p = p.relative(to);
                from = to.getOpposite();
            }
            FeatureUtil.setForce(level, p, ModBlocks.STEAM_VENT.get().defaultBlockState());
        }
        return true;
    }
}
