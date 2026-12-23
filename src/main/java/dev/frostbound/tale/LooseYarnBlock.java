package dev.frostbound.tale;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A thread that lies on the ground, on its way from one ball of yarn to nowhere. It joins threads and balls of its own colour. */
public class LooseYarnBlock extends Block {
    public static final Map<Direction, BooleanProperty> SIDES = Map.of(Direction.NORTH, PipeBlock.NORTH, Direction.EAST, PipeBlock.EAST, Direction.SOUTH, PipeBlock.SOUTH,
            Direction.WEST, PipeBlock.WEST);
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 2, 15);

    public LooseYarnBlock(Properties properties) {
        super(properties);
        BlockState bare = this.stateDefinition.any();
        for (BooleanProperty side : SIDES.values()) bare = bare.setValue(side, false);
        this.registerDefaultState(bare);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PipeBlock.NORTH, PipeBlock.EAST, PipeBlock.SOUTH, PipeBlock.WEST);
    }

    private boolean joins(BlockState other) {
        if (other.is(this)) return true;
        for (int k = 0; k < WoolBlocks.LOOSE_YARN.size(); k++) if (WoolBlocks.LOOSE_YARN.get(k).get() == this) return other.is(WoolBlocks.YARN.get(k).get());
        return false;
    }

    /** This thread as it lies at {@code pos}, joined to its neighbours. */
    public BlockState laid(BlockGetter level, BlockPos pos) {
        BlockState state = defaultBlockState();
        for (Direction d : Direction.Plane.HORIZONTAL) state = state.setValue(SIDES.get(d), joins(level.getBlockState(pos.relative(d))));
        return state;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return laid(context.getLevel(), context.getClickedPos());
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighbourPos,
                                     BlockState neighbourState, RandomSource random) {
        if (!state.canSurvive(level, pos)) return Blocks.AIR.defaultBlockState();
        return direction.getAxis().isHorizontal() ? state.setValue(SIDES.get(direction), joins(neighbourState)) : state;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
