package dev.frostbound.village;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class WorkstationBlock extends HorizontalDirectionalBlock {
    static final VoxelShape STALL = Shapes.or(box(0, 0, 2, 16, 8, 15), box(1, 8, 12, 3, 15, 14),
            box(13, 8, 12, 15, 15, 14), box(0, 14, 0, 16, 16, 16));
    static final VoxelShape BENCH = Shapes.or(box(0, 0, 0, 16, 11, 16), box(2, 11, 8, 9, 16, 13),
            box(11, 11, 4, 15, 14, 8));
    static final VoxelShape PODIUM = Shapes.or(column(14, 0, 2), column(10, 2, 10), column(16, 10, 12),
            box(2, 12, 5, 8, 15, 10), box(10, 12, 5, 15, 16, 10));
    private final Map<Direction, VoxelShape> shapes;

    WorkstationBlock(Properties properties, VoxelShape shape) {
        super(properties);
        shapes = Shapes.rotateHorizontal(shape);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state.getValue(FACING));
    }
}
