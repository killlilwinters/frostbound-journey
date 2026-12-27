package dev.frostbound.works;

import dev.frostbound.registry.ModSounds;
import dev.frostbound.sweet.SweetItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The switch of the Sky-Rail. Somebody has torn its handle off; the Brass Wrench puts it back. Then it only needs a pull. */
public final class DispatchLeverBlock extends HorizontalDirectionalBlock {
    public static final BooleanProperty MENDED = BooleanProperty.create("mended"), POWERED = BlockStateProperties.POWERED;
    private static final VoxelShape LOW = Shapes.or(Block.box(2, 0, 3, 14, 2, 13), Block.box(4, 2, 4, 12, 11, 12)), HIGH = Shapes.or(LOW, Block.box(5, 11, 3, 11, 22, 13));

    public DispatchLeverBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(MENDED, false).setValue(POWERED, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, MENDED, POWERED); }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return state.getValue(MENDED) ? HIGH : LOW; }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()); }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(MENDED) || !stack.is(SweetItems.CONFECTIONERS_WRENCH)) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        return mend(state, level, pos, player);
    }

    private static InteractionResult mend(BlockState state, Level level, BlockPos pos, Player player) {
        if (!level.isClientSide()) {
            level.setBlock(pos, state.setValue(MENDED, true), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1, 1);
            level.playSound(null, pos, ModSounds.GEAR_CLACK.get(), SoundSource.BLOCKS, 1, 0.9F);
            player.sendOverlayMessage(Component.translatable("message.frostbound.works.lever.mended"));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!state.getValue(MENDED) && player.getOffhandItem().is(SweetItems.CONFECTIONERS_WRENCH)) return mend(state, level, pos, player);
        if (level instanceof ServerLevel server) {
            if (!state.getValue(MENDED)) player.sendOverlayMessage(Component.translatable("message.frostbound.works.lever.broken"));
            else if (!state.getValue(POWERED)) {
                level.setBlock(pos, state.setValue(POWERED, true), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 1, 0.5F);
                level.playSound(null, pos, ModSounds.GEAR_CLACK.get(), SoundSource.BLOCKS, 1.4F, 0.6F);
                WorksKeeper.dispatch(server, pos, player);
            } else WorksKeeper.call(server, pos, player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override protected boolean isSignalSource(BlockState state) { return true; }
    @Override protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) { return state.getValue(POWERED) ? 15 : 0; }
}
