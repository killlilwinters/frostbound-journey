package dev.frostbound.tale;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** The stones round a candle shrine: the blizzard does not bite there, and no hostile creature rises by itself. */
public final class HallowedGround {
    private static final int AROUND = 12, BELOW = 4, ABOVE = 8;

    private HallowedGround() {}

    /** Looks only through sections that hold a shrine at all. */
    public static boolean at(ServerLevel level, BlockPos pos) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int sy = pos.getY() - ABOVE >> 4; sy <= pos.getY() + BELOW >> 4; sy++) for (int sx = pos.getX() - AROUND >> 4; sx <= pos.getX() + AROUND >> 4; sx++) {
            for (int sz = pos.getZ() - AROUND >> 4; sz <= pos.getZ() + AROUND >> 4; sz++) {
                if (!TaleEvents.mayHold(level, p.set(sx << 4, sy << 4, sz << 4), HallowedGround::shrine)) continue;
                for (int y = Math.max(sy << 4, pos.getY() - ABOVE); y <= Math.min((sy << 4) + 15, pos.getY() + BELOW); y++) {
                    for (int x = Math.max(sx << 4, pos.getX() - AROUND); x <= Math.min((sx << 4) + 15, pos.getX() + AROUND); x++) {
                        for (int z = Math.max(sz << 4, pos.getZ() - AROUND); z <= Math.min((sz << 4) + 15, pos.getZ() + AROUND); z++) {
                            if (shrine(level.getBlockState(p.set(x, y, z)))) return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private static boolean shrine(BlockState state) {
        return state.is(CathedralBlocks.SANCTUARY_CANDLE_SHRINE.get()) && state.getValue(CandleShrineBlock.LIT);
    }
}
