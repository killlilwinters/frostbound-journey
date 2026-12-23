package dev.frostbound.tale;

import dev.frostbound.block.FrostPlantBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/** Small candles that sprout from the snow like mushrooms, already burning. */
public class TaperCandlesBlock extends FrostPlantBlock {
    public TaperCandlesBlock(Properties properties) {
        super(properties, 12, 11);
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return super.mayPlaceOn(state, level, pos) || state.isFaceSturdy(level, pos, Direction.UP);
    }
}
