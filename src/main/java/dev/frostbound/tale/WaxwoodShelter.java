package dev.frostbound.tale;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** The heat beneath a burning waxwood: blizzards do not bite there, and nothing made of ice rises from the snow. */
public final class WaxwoodShelter {
    private static final int AROUND = 9, ABOVE = 26;

    private WaxwoodShelter() {}

    /** Sections of the world without any flame in them are passed over at once, so this is cheap wherever nothing burns. */
    public static boolean at(ServerLevel level, BlockPos pos) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int sy = Math.floorDiv(pos.getY() - 1, 16); sy <= Math.floorDiv(pos.getY() + ABOVE, 16); sy++) {
            for (int sx = Math.floorDiv(pos.getX() - AROUND, 16); sx <= Math.floorDiv(pos.getX() + AROUND, 16); sx++) {
                for (int sz = Math.floorDiv(pos.getZ() - AROUND, 16); sz <= Math.floorDiv(pos.getZ() + AROUND, 16); sz++) {
                    if (TaleEvents.mayHold(level, p.set(sx << 4, sy << 4, sz << 4), WaxwoodShelter::burns) && search(level, pos, sx, sy, sz, p)) return true;
                }
            }
        }
        return false;
    }

    private static boolean search(ServerLevel level, BlockPos pos, int sx, int sy, int sz, BlockPos.MutableBlockPos p) {
        for (int y = Math.max(sy << 4, pos.getY() - 1); y <= Math.min((sy << 4) + 15, pos.getY() + ABOVE); y++) {
            for (int x = Math.max(sx << 4, pos.getX() - AROUND); x <= Math.min((sx << 4) + 15, pos.getX() + AROUND); x++) {
                for (int z = Math.max(sz << 4, pos.getZ() - AROUND); z <= Math.min((sz << 4) + 15, pos.getZ() + AROUND); z++) {
                    if (burns(level.getBlockState(p.set(x, y, z)))) return true;
                }
            }
        }
        return false;
    }

    private static boolean burns(BlockState state) {
        return state.is(CandleBlocks.GIANT_WICK_FLAME.get());
    }
}
