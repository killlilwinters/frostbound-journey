package dev.frostbound.citadel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The hub of a turning cogwheel. The wheel itself reaches {@code size} blocks out from it and can be walked through. */
public class ClockworkGearBlock extends RotatedPillarBlock implements EntityBlock {
    public static final IntegerProperty SIZE = IntegerProperty.create("size", 1, 10);
    public static final BooleanProperty REVERSED = BooleanProperty.create("reversed");
    private static final int LARGEST_BY_HAND = 5;

    public ClockworkGearBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(SIZE, 2).setValue(REVERSED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(SIZE, REVERSED));
    }

    /** A wheel turns against its neighbour, so that their teeth agree. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        Direction.Axis axis = state.getValue(AXIS);
        for (BlockPos pos : BlockPos.betweenClosed(context.getClickedPos().offset(-10, -10, -10), context.getClickedPos().offset(10, 10, 10))) {
            var other = context.getLevel().getBlockState(pos);
            if (other.is(this) && other.getValue(AXIS) == axis && pos.get(axis) == context.getClickedPos().get(axis))
                return state.setValue(REVERSED, !other.getValue(REVERSED));
        }
        return state;
    }

    /** A bare hand fits the next larger wheel; sneaking turns it the other way round. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.mayBuild()) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            level.setBlockAndUpdate(pos, player.isSecondaryUseActive() ? state.cycle(REVERSED) : state.setValue(SIZE, state.getValue(SIZE) % LARGEST_BY_HAND + 1));
            level.playSound(null, pos, SoundEvents.COPPER_BULB_TURN_ON, SoundSource.BLOCKS, 0.7F, 0.7F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(6) == 0)
            level.playLocalSound(pos, SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.BLOCKS, 0.12F, 0.5F + 0.5F / state.getValue(SIZE), false);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(AXIS)) {
            case X -> box(0, 3, 3, 16, 13, 13);
            case Y -> box(3, 0, 3, 13, 16, 13);
            case Z -> box(3, 3, 0, 13, 13, 16);
        };
    }

    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new MachineEntity(pos, state); }
}
