package dev.frostbound.tale;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** One of the sixteen tiles of a map of the sky. Which one follows from the place, so any floor of them shows the whole map without a seam. */
public class StarChartBlock extends Block {
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 15);

    public StarChartBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(PART, 6));
    }

    public BlockState at(BlockPos pos) {
        return defaultBlockState().setValue(PART, (pos.getX() & 3) + 4 * (pos.getZ() & 3));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return at(context.getClickedPos());
    }
}
