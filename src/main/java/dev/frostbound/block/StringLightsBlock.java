package dev.frostbound.block;

import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Little lamps on a wire. A string hangs along up to four sides of its block, held by the wall there or by whatever is overhead. */
public class StringLightsBlock extends Block {
    private static final Map<Direction, BooleanProperty> SIDES = Map.of(Direction.NORTH, PipeBlock.NORTH, Direction.EAST, PipeBlock.EAST,
            Direction.SOUTH, PipeBlock.SOUTH, Direction.WEST, PipeBlock.WEST);

    private final Function<BlockState, VoxelShape> shapes;

    public StringLightsBlock(Properties properties) {
        super(properties);
        BlockState bare = stateDefinition.any();
        for (BooleanProperty side : SIDES.values()) bare = bare.setValue(side, false);
        registerDefaultState(bare);
        Map<Direction, VoxelShape> strings = Shapes.rotateAll(Block.box(0, 7, 0, 16, 16, 2));
        shapes = getShapeForEachState(state -> {
            VoxelShape shape = Shapes.empty();
            for (Direction d : Direction.Plane.HORIZONTAL) if (state.getValue(SIDES.get(d))) shape = Shapes.or(shape, strings.get(d));
            return shape.isEmpty() ? Shapes.block() : shape;
        });
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PipeBlock.NORTH, PipeBlock.EAST, PipeBlock.SOUTH, PipeBlock.WEST);
    }

    private static boolean holds(BlockGetter level, BlockPos pos, Direction side) {
        BlockPos wall = pos.relative(side);
        return MultifaceBlock.canAttachTo(level, side, wall, level.getBlockState(wall)) || overhead(level, pos);
    }

    private static boolean overhead(BlockGetter level, BlockPos pos) {
        BlockPos above = pos.above();
        return level.getBlockState(above).isFaceSturdy(level, above, Direction.DOWN);
    }

    private static boolean bare(BlockState state) {
        for (BooleanProperty side : SIDES.values()) if (state.getValue(side)) return false;
        return true;
    }

    /** Drops the strings that nothing holds any more. */
    private static BlockState held(BlockState state, BlockGetter level, BlockPos pos) {
        for (Direction d : Direction.Plane.HORIZONTAL) if (state.getValue(SIDES.get(d)) && !holds(level, pos, d)) state = state.setValue(SIDES.get(d), false);
        return state;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return !bare(held(state, level, pos));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction side, BlockPos neighbor, BlockState other, RandomSource random) {
        BlockState left = held(state, level, pos);
        // the last ones fall with the block and its loot table, single ones here
        if (!bare(left) && level instanceof ServerLevel server) for (BooleanProperty one : SIDES.values()) if (state.getValue(one) && !left.getValue(one)) popResource(server, pos, new ItemStack(this));
        return bare(left) ? Blocks.AIR.defaultBlockState() : left;
    }

    /** On a wall it goes to the wall. Under a ledge it goes to the edge nearest to the player, where eaves want it. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        BlockState there = context.getLevel().getBlockState(pos), state = there.is(this) ? there : defaultBlockState();
        Direction face = context.getClickedFace();
        Direction first = face.getAxis().isHorizontal() ? face.getOpposite() : context.getHorizontalDirection().getOpposite();
        for (Direction d : new Direction[]{first, first.getOpposite(), first.getClockWise(), first.getCounterClockWise()})
            if (!state.getValue(SIDES.get(d)) && holds(context.getLevel(), pos, d)) return state.setValue(SIDES.get(d), true);
        return null;
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        if (context.isSecondaryUseActive() || !context.getItemInHand().is(asItem())) return super.canBeReplaced(state, context);
        for (BooleanProperty side : SIDES.values()) if (!state.getValue(side)) return true;
        return false;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.apply(state);
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return true;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState turned = state;
        for (Direction d : Direction.Plane.HORIZONTAL) turned = turned.setValue(SIDES.get(rotation.rotate(d)), state.getValue(SIDES.get(d)));
        return turned;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState turned = state;
        for (Direction d : Direction.Plane.HORIZONTAL) turned = turned.setValue(SIDES.get(mirror.mirror(d)), state.getValue(SIDES.get(d)));
        return turned;
    }
}
