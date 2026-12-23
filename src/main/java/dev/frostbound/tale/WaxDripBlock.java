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
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Set wax: a sheet down the side of a block, or a drop hanging from one. {@code facing} is the side it holds on to; the lowest one of a run ends in tongues. */
public class WaxDripBlock extends Block {
    public static final EnumProperty<Direction> FACING = EnumProperty.create("facing", Direction.class, d -> d != Direction.DOWN);
    public static final BooleanProperty TIP = BooleanProperty.create("tip");
    private static final Map<Direction, VoxelShape> SHEETS = Shapes.rotateAll(Block.box(0, 0, 0, 16, 16, 2));
    private static final VoxelShape DROP = Block.box(2, 0, 2, 14, 16, 14);

    public WaxDripBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.UP).setValue(TIP, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, TIP);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        for (Direction d : context.getNearestLookingDirections()) {
            if (d == Direction.DOWN) continue;
            BlockState state = defaultBlockState().setValue(FACING, d);
            if (state.canSurvive(context.getLevel(), context.getClickedPos())) return ended(state, context.getLevel(), context.getClickedPos());
        }
        return null;
    }

    private static BlockState ended(BlockState state, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return state.setValue(TIP, !(below.getBlock() instanceof WaxDripBlock && below.getValue(FACING) == state.getValue(FACING)));
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction side = state.getValue(FACING);
        BlockPos holder = pos.relative(side);
        BlockState above = level.getBlockState(pos.above());
        return level.getBlockState(holder).isFaceSturdy(level, holder, side.getOpposite())
                || above.getBlock() instanceof WaxDripBlock && above.getValue(FACING) == side;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighbourPos,
                                     BlockState neighbourState, RandomSource random) {
        return state.canSurvive(level, pos) ? ended(state, level, pos) : Blocks.AIR.defaultBlockState();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING) == Direction.UP ? DROP : SHEETS.get(state.getValue(FACING));
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return true;
    }
}
