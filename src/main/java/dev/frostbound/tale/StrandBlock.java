package dev.frostbound.tale;

import dev.frostbound.block.HangingDecorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Something that hangs down in one piece as long as it likes: the frozen shoots of a bog willow, or icicles of pearl. The lowest block runs out in a point. */
public class StrandBlock extends HangingDecorBlock {
    public static final BooleanProperty TIP = BooleanProperty.create("tip");

    public StrandBlock(Properties properties) {
        super(properties, 14, 16);
        this.registerDefaultState(this.stateDefinition.any().setValue(TIP, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TIP);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(TIP, !context.getLevel().getBlockState(context.getClickedPos().below()).is(this));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighbourPos,
                                     BlockState neighbourState, RandomSource random) {
        BlockState now = super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbourState, random);
        return now.is(this) && direction == Direction.DOWN ? now.setValue(TIP, !neighbourState.is(this)) : now;
    }
}
