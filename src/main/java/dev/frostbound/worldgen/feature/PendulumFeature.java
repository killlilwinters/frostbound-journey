package dev.frostbound.worldgen.feature;

import com.mojang.serialization.MapCodec;
import dev.frostbound.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/** A stopped pendulum of Santa's old clockwork: a copper arm out of the cliff, a long chain, and a frozen brass bob over the gorge. */
public record PendulumFeature() implements Feature {
    public static final PendulumFeature INSTANCE = new PendulumFeature();
    public static final MapCodec<PendulumFeature> CODEC = MapCodec.unit(INSTANCE);

    @Override
    public MapCodec<PendulumFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        CanyonWalls.Spot wall = CanyonWalls.find(level, random, origin, 16, 16);
        if (wall == null) return false;
        Direction out = wall.out(), side = out.getClockWise();
        int arm = 4 + random.nextInt(3), chain = 5 + random.nextInt(5), r = 2 + random.nextInt(2);
        BlockPos root = wall.open().atY(wall.rim() - 2);
        BlockPos end = root.relative(out, arm);
        if (!CanyonWalls.reach(origin, end.getX(), end.getZ(), r + 1) || FeatureUtil.groundY(level, end.getX(), end.getZ()) > end.getY() - chain - r * 2 - 2) return false;
        BlockState beam = Blocks.CUT_COPPER.weathering().weathered().defaultBlockState();
        for (int k = -3; k <= arm; k++) {
            FeatureUtil.setForce(level, root.relative(out, k), beam);
            if (k < arm / 2) FeatureUtil.setForce(level, root.relative(out, k).below(), beam);
        }
        BlockPos p = end.below();
        for (int k = 0; k < chain; k++, p = p.below()) FeatureUtil.setIfOpen(level, p, Blocks.IRON_CHAIN.defaultBlockState());
        BlockPos bob = p.below(r);
        boolean flat = random.nextBoolean();
        for (int u = -r; u <= r; u++) {
            for (int v = -r; v <= r; v++) {
                double d = Math.hypot(u, v);
                if (d > r + .4) continue;
                BlockState state = d > r - .7 ? beam : ModBlocks.BRASS_BLOCK.get().defaultBlockState();
                FeatureUtil.setIfOpen(level, bob.relative(flat ? side : out, u).above(v), state);
            }
        }
        FeatureUtil.hangIcicle(level, bob.below(r + 1), 2);
        BlockState axle = ModBlocks.BRASS_PIPE.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, (flat ? out : side).getAxis());
        FeatureUtil.setForce(level, bob, axle);
        return true;
    }
}
