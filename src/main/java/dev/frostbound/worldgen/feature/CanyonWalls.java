package dev.frostbound.worldgen.feature;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import org.jspecify.annotations.Nullable;

/** Finds cliffs for the features that hang on them, and keeps those features inside the three by three chunks they may write to. */
public final class CanyonWalls {
    /** A spot in the open right in front of a cliff. {@code out} points from the rock to the open; the wall runs from {@code foot} up to {@code rim}. */
    public record Spot(BlockPos open, Direction out, int foot, int rim) {
        public BlockPos rock() {
            return open.relative(out.getOpposite());
        }

        public int height() {
            return rim - foot;
        }
    }

    private CanyonWalls() {}

    public static boolean reach(BlockPos origin, int x, int z) {
        return Math.abs(SectionPos.blockToSectionCoord(x) - SectionPos.blockToSectionCoord(origin.getX())) <= 1
            && Math.abs(SectionPos.blockToSectionCoord(z) - SectionPos.blockToSectionCoord(origin.getZ())) <= 1;
    }

    public static boolean reach(BlockPos origin, int x, int z, int margin) {
        return reach(origin, x - margin, z - margin) && reach(origin, x + margin, z + margin);
    }

    /** Looks around the origin for a wall at least {@code least} blocks high. The spot is at its foot. */
    public static @Nullable Spot find(WorldGenLevel level, RandomSource random, BlockPos origin, int least, int tries) {
        for (int t = 0; t < tries; t++) {
            int x = origin.getX() + random.nextInt(17) - 8, z = origin.getZ() + random.nextInt(17) - 8;
            int foot = FeatureUtil.groundY(level, x, z);
            if (foot == Integer.MIN_VALUE) continue;
            for (Direction in : Direction.Plane.HORIZONTAL.shuffledCopy(random)) {
                int rim = FeatureUtil.groundY(level, x + in.getStepX(), z + in.getStepZ());
                if (rim != Integer.MIN_VALUE && rim - foot >= least) return new Spot(new BlockPos(x, foot + 1, z), in.getOpposite(), foot, rim);
            }
        }
        return null;
    }
}
