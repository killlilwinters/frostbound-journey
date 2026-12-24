package dev.frostbound.keeper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A gravestone of the old parish. The ones that stand there have something to say to whoever bends down to them; a new one is still blank. */
public class HeadstoneBlock extends HorizontalDirectionalBlock {
    /** How it was cut: 0 with a round head, 1 a cross, 2 a low tablet that leans, 3 broken. */
    public static final IntegerProperty CUT = IntegerProperty.create("cut", 0, 3);
    public static final BooleanProperty CARVED = BooleanProperty.create("carved");
    /** How many epitaphs the language file has. */
    public static final int EPITAPHS = 30;
    private static final VoxelShape ALONG = box(1, 0, 4, 15, 15, 12), ACROSS = box(4, 0, 1, 12, 15, 15), LOW = box(1, 0, 4, 15, 11, 12), LOW_ACROSS = box(4, 0, 1, 12, 11, 15);

    public HeadstoneBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CUT, 0).setValue(CARVED, false));
    }


    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CUT, CARVED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()).setValue(CUT, (int) Math.floorMod(Mth.getSeed(context.getClickedPos()) >> 16, 3L));
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean along = state.getValue(FACING).getAxis() == Direction.Axis.Z;
        return state.getValue(CUT) >= 2 ? along ? LOW : LOW_ACROSS : along ? ALONG : ACROSS;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos otherPos, BlockState other, RandomSource random) {
        return side == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, level, ticks, pos, side, otherPos, other, random);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer reader) reader.sendOverlayMessage(Component.translatable(state.getValue(CARVED) ? "epitaph.frostbound." + epitaph(pos) : "epitaph.frostbound.blank"));
        return InteractionResult.SUCCESS;
    }

    /** Every place in the yard has its own line, always the same one. */
    static int epitaph(BlockPos pos) {
        return (int) Math.floorMod(Mth.getSeed(pos) >> 12, (long) EPITAPHS) + 1;
    }
}
