package dev.frostbound.sweet;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A framed glass conduit, as wide as a block so that one can walk along the top of it. What runs inside is part of its state. */
public class GlassPipeBlock extends Block {
    public static final EnumProperty<PipeContents> CONTENTS = EnumProperty.create("contents", PipeContents.class);
    public static final Map<Direction, BooleanProperty> ARMS = PipeBlock.PROPERTY_BY_DIRECTION;

    public GlassPipeBlock(Properties properties) {
        super(properties);
        BlockState state = defaultBlockState().setValue(CONTENTS, PipeContents.EMPTY);
        for (BooleanProperty arm : ARMS.values()) state = state.setValue(arm, false);
        registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CONTENTS);
        ARMS.values().forEach(builder::add);
    }

    /** The state of a pipe that joins its neighbours on these sides. */
    public BlockState joined(PipeContents contents, Direction... sides) {
        BlockState state = defaultBlockState().setValue(CONTENTS, contents);
        for (Direction side : sides) state = state.setValue(ARMS.get(side), true);
        return state;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
        Level level = context.getLevel();
        PipeContents contents = PipeContents.EMPTY;
        for (Direction side : Direction.values()) {
            BlockState other = level.getBlockState(context.getClickedPos().relative(side));
            if (!PipeNet.joins(other)) continue;
            state = state.setValue(ARMS.get(side), true);
            if (contents == PipeContents.EMPTY) contents = PipeNet.contents(other);
        }
        return state.setValue(CONTENTS, contents);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos otherPos, BlockState other, RandomSource random) {
        return state.setValue(ARMS.get(side), PipeNet.joins(other));
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        InteractionResult poured = PipeNet.pour(stack, level, pos, player, hand);
        return poured != null ? poured : super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override protected boolean skipRendering(BlockState state, BlockState neighbour, Direction side) { return neighbour.is(this) && state.getValue(ARMS.get(side)); }
    @Override protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return Shapes.empty(); }
    @Override protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) { return 1.0F; }
    @Override protected boolean propagatesSkylightDown(BlockState state) { return true; }
}
