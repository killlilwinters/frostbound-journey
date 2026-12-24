package dev.frostbound.keeper;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;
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
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A glowing crack of ice on one face of a block. It joins the cracks beside it on the same side, so a row of them is one long line that forks where a third one meets it. */
public class CreepingFrostBlock extends Block {
    /** The side of its own place on which it lies: DOWN on a floor. */
    public static final EnumProperty<Direction> ON = BlockStateProperties.FACING;
    private static final Map<Direction, BooleanProperty> ARMS = PipeBlock.PROPERTY_BY_DIRECTION;
    private static final Map<Direction, VoxelShape> SHAPES = Arrays.stream(Direction.values()).collect(Collectors.toMap(d -> d, d -> switch (d) {
        case DOWN -> Block.box(0, 0, 0, 16, 1, 16);
        case UP -> Block.box(0, 15, 0, 16, 16, 16);
        case NORTH -> Block.box(0, 0, 0, 16, 16, 1);
        case SOUTH -> Block.box(0, 0, 15, 16, 16, 16);
        case WEST -> Block.box(0, 0, 0, 1, 16, 16);
        case EAST -> Block.box(15, 0, 0, 16, 16, 16);
    }));

    public CreepingFrostBlock(Properties properties) {
        super(properties);
        BlockState s = stateDefinition.any().setValue(ON, Direction.DOWN);
        for (BooleanProperty arm : ARMS.values()) s = s.setValue(arm, false);
        registerDefaultState(s);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ON);
        ARMS.values().forEach(builder::add);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(ON));
    }

    /** The crack with its arms toward every neighbour that lies on the same side. */
    public static BlockState joined(BlockState state, BlockGetter level, BlockPos pos) {
        Direction on = state.getValue(ON);
        for (Direction d : Direction.values()) state = state.setValue(ARMS.get(d), d.getAxis() != on.getAxis() && meets(level, pos, on, d) && !rung(level, pos, on, d));
        return state;
    }

    public static BlockState arm(BlockState state, Direction toward, boolean there) {
        return state.setValue(ARMS.get(toward), there);
    }

    /** A crack that leads nowhere. */
    public static boolean alone(BlockState state) {
        return ARMS.values().stream().noneMatch(state::getValue);
    }

    /** Where cracks fill a square, one side of it stays open: two of them running side by side would otherwise look like a ladder. */
    private static boolean rung(BlockGetter level, BlockPos pos, Direction on, Direction toward) {
        if (toward.getAxis() != (on.getAxis() == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X)) return false;
        Direction next = on.getAxis() == Direction.Axis.Y ? Direction.SOUTH : Direction.UP;
        BlockPos side = pos.relative(toward);
        return lies(level, side, on) && lies(level, pos.relative(next), on) && lies(level, side.relative(next), on);
    }

    private static boolean lies(BlockGetter level, BlockPos pos, Direction on) {
        BlockState s = level.getBlockState(pos);
        return s.getBlock() instanceof CreepingFrostBlock && s.getValue(ON) == on;
    }

    private static boolean meets(BlockGetter level, BlockPos pos, Direction on, Direction toward) {
        BlockState next = level.getBlockState(pos.relative(toward));
        if (next.getBlock() instanceof CreepingFrostBlock) return next.getValue(ON) == on || next.getValue(ON) == toward;           // the second: up the wall it runs into
        BlockState round = level.getBlockState(pos.relative(toward).relative(on));                                              // and round an outer corner
        return next.isAir() && round.getBlock() instanceof CreepingFrostBlock && round.getValue(ON) == toward.getOpposite();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState s = defaultBlockState().setValue(ON, context.getClickedFace().getOpposite());
        return canSurvive(s, context.getLevel(), context.getClickedPos()) ? joined(s, context.getLevel(), context.getClickedPos()) : null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction on = state.getValue(ON);
        BlockPos behind = pos.relative(on);
        return level.getBlockState(behind).isFaceSturdy(level, behind, on.getOpposite());
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction toward, BlockPos neighbour, BlockState neighbourState,
                                     RandomSource random) {
        if (toward == state.getValue(ON) && !canSurvive(state, level, pos)) return Blocks.AIR.defaultBlockState();
        return joined(state, level, pos);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return turned(state, rotation::rotate);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return turned(state, mirror::mirror);
    }

    private static BlockState turned(BlockState state, java.util.function.UnaryOperator<Direction> turn) {
        BlockState out = state.setValue(ON, turn.apply(state.getValue(ON)));
        for (Direction d : Direction.values()) out = out.setValue(ARMS.get(turn.apply(d)), state.getValue(ARMS.get(d)));
        return out;
    }
}
