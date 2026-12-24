package dev.frostbound.sweet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** A striped mast with a lamp. Set one on another and it grows: only the topmost has the lamp. Amber means nothing is near, green means a train is coming, and then it gives redstone power too. */
public class RailSignalBlock extends Block implements EntityBlock {
    public static final BooleanProperty LAMP = BooleanProperty.create("lamp"), GREEN = BooleanProperty.create("green");
    static final double SIGHT = 26;
    private static final VoxelShape MAST = Block.box(6, 0, 6, 10, 16, 10), HEAD = net.minecraft.world.phys.shapes.Shapes.or(Block.box(6, 0, 6, 10, 4, 10), Block.box(3, 4, 3, 13, 15, 13));

    public RailSignalBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LAMP, true).setValue(GREEN, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(LAMP, GREEN); }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return state.getValue(LAMP) ? HEAD : MAST; }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(LAMP, !context.getLevel().getBlockState(context.getClickedPos().above()).is(this));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos otherPos, BlockState other, RandomSource random) {
        if (side != Direction.UP) return state;
        boolean top = !other.is(this);
        return top ? state.setValue(LAMP, true) : state.setValue(LAMP, false).setValue(GREEN, false);
    }

    static void tick(Level level, BlockPos pos, BlockState state, BlockEntity self) {
        if (level.getGameTime() % 10 != 0 || !state.getValue(LAMP)) return;
        boolean coming = RailPortalBlock.due(level, pos, 72) || !level.getEntitiesOfClass(FestiveLocomotive.class, new AABB(pos).inflate(SIGHT, 8, SIGHT), FestiveLocomotive::moving).isEmpty();
        if (coming == state.getValue(GREEN)) return;
        level.setBlock(pos, state.setValue(GREEN, coming), Block.UPDATE_ALL);
        level.playSound(null, pos, coming ? SoundEvents.NOTE_BLOCK_BELL.value() : SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.8F, coming ? 1.4F : 0.7F);
    }

    @Override protected boolean isSignalSource(BlockState state) { return state.getValue(LAMP); }
    @Override protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) { return state.getValue(LAMP) && state.getValue(GREEN) ? 15 : 0; }

    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new SweetModule.SignalEntity(pos, state); }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return !level.isClientSide() && type == SweetModule.SIGNAL.get() ? (BlockEntityTicker<T>) (BlockEntityTicker<BlockEntity>) RailSignalBlock::tick : null;
    }
}
