package dev.frostbound.block;

import com.google.common.collect.ImmutableMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Something flat that people hang on a wall for the holidays: a garland, a wreath, a {@link StockingBlock}. It falls when the wall goes. */
public class WallDecorBlock extends HorizontalDirectionalBlock {
    private final Map<Direction, VoxelShape> shapes;

    /** The corners of what is seen of it by somebody standing before it, in pixels from the lower left, and how far it stands out. */
    public WallDecorBlock(Properties properties, double x0, double y0, double x1, double y1, double out) {
        super(properties);
        shapes = ImmutableMap.of(Direction.NORTH, box(16 - x1, y0, 16 - out, 16 - x0, y1, 16), Direction.SOUTH, box(x0, y0, 0, x1, y1, out),
            Direction.EAST, box(0, y0, 16 - x1, out, y1, 16 - x0), Direction.WEST, box(16 - out, y0, x0, 16, y1, x1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        return face.getAxis().isHorizontal() ? defaultBlockState().setValue(FACING, face) : null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction face = state.getValue(FACING);
        BlockPos wall = pos.relative(face.getOpposite());
        return level.getBlockState(wall).isFaceSturdy(level, wall, face);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos neighbor, BlockState other, RandomSource random) {
        return canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state.getValue(FACING));
    }
}
