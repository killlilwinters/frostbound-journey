package dev.frostbound.works;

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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/** The middle of the vault's doors. The Golden Confectioner Key turns in it once. */
public final class VaultLockBlock extends HorizontalDirectionalBlock {
    public VaultLockBlock(Properties properties) { super(properties); }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()); }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(SweetItems.CONFECTIONER_KEY)) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        return turn(stack, state, level, pos, player);
    }

    private static InteractionResult turn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player) {
        if (level instanceof ServerLevel server && WorksKeeper.unlock(server, pos, state)) stack.consume(1, player);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.getOffhandItem().is(SweetItems.CONFECTIONER_KEY)) return turn(player.getOffhandItem(), state, level, pos, player);
        if (!level.isClientSide()) {
            level.playSound(null, pos, SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 1, 0.6F);
            player.sendOverlayMessage(Component.translatable("message.frostbound.works.vault"));
        }
        return InteractionResult.SUCCESS;
    }
}
