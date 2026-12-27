package dev.frostbound.wild.tundra;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** Where one can stand. */
final class Ground {
    private Ground() {}

    /** The place for somebody's feet in this column, at most three blocks higher or lower than {@code near}, with so much air above it. Null if there is none. */
    static @Nullable Vec3 at(Level level, double x, double near, double z, int high) {
        BlockPos.MutableBlockPos p = BlockPos.containing(x, near + 3, z).mutable();
        for (int k = 0; k < 7; k++, p.move(0, -1, 0)) {
            if (!firm(level, p.below())) continue;
            for (int up = 0; up < high; up++) if (!open(level, p.above(up))) return null;
            return new Vec3(Mth.floor(x) + 0.5, p.getY() + top(level, p), Mth.floor(z) + 0.5);
        }
        return null;
    }

    /** Is there something to stand on directly below, or one step farther down? */
    static boolean under(Level level, Vec3 feet) {
        BlockPos p = BlockPos.containing(feet.x, feet.y - 0.1, feet.z);
        return firm(level, p) || open(level, p) && firm(level, p.below());
    }

    private static boolean firm(Level level, BlockPos p) {
        BlockState state = level.getBlockState(p);
        return state.getFluidState().isEmpty() && !(state.getBlock() instanceof SnowLayerBlock) && top(level, p) > 0.9;
    }

    /** Settled snow is no obstacle, as long as it is not deep. */
    private static boolean open(Level level, BlockPos p) {
        BlockState state = level.getBlockState(p);
        return state.getFluidState().isEmpty() && (state.getCollisionShape(level, p).isEmpty() || state.getBlock() instanceof SnowLayerBlock && top(level, p) < 0.6);
    }

    private static double top(Level level, BlockPos p) {
        VoxelShape shape = level.getBlockState(p).getCollisionShape(level, p);
        return shape.isEmpty() ? 0 : shape.max(Direction.Axis.Y);
    }
}
