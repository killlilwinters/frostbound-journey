package dev.frostbound.wild.geyser;

import dev.frostbound.sweet.SweetBlocks;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * What the otter knows about the springs: where the vents are, when they go off, and where there is water. The clock is that of {@code GeyserVentBlock}, which keeps it to itself; a test compares the two, so if somebody changes
 * the one, they hear of the other.
 */
final class Vents {
    static final int PERIOD = 260, RUMBLE = 30, BLAST = 66, HIGH = 23;

    private Vents() {}

    /** Ticks since it last began to rumble. */
    static int phase(Level level, BlockPos vent) {
        return (int) Math.floorMod(level.getGameTime() + Math.floorDiv(vent.getX(), 5) * 37L + Math.floorDiv(vent.getZ(), 5) * 61L, (long) PERIOD);
    }

    static boolean isVent(LevelReader level, BlockPos pos) { return level.getBlockState(pos).is(SweetBlocks.GEYSER_VENT_BLOCK); }

    static BlockPos top(LevelReader level, int x, int z) { return new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1, z); }

    /** Vents under the open sky within so many blocks, the nearest first. */
    static List<BlockPos> near(LevelReader level, BlockPos around, int far, int most) {
        List<BlockPos> found = new ArrayList<>();
        for (int dx = -far; dx <= far; dx++) for (int dz = -far; dz <= far; dz++) {
            int x = around.getX() + dx, z = around.getZ() + dz;
            if (!level.hasChunk(x >> 4, z >> 4)) continue;
            BlockPos top = top(level, x, z);
            if (Math.abs(top.getY() - around.getY()) <= 8 && isVent(level, top)) found.add(top);
        }
        found.sort(Comparator.comparingDouble(around::distSqr));
        return found.subList(0, Math.min(most, found.size()));
    }

    static boolean isPool(LevelReader level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(SweetBlocks.PEPPERMINT_SPRING_WATER) && state.getFluidState().isSource() && level.getBlockState(pos.above()).isAir();
    }

    /** Warm water that is wide enough to fall into: water on all four sides of it as well. */
    static boolean isOpenPool(LevelReader level, BlockPos pos) {
        if (!isPool(level, pos)) return false;
        for (Direction way : Direction.Plane.HORIZONTAL) if (!isPool(level, pos.relative(way))) return false;
        return true;
    }
}
