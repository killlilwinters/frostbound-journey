package dev.frostbound.fair;

import dev.frostbound.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

final class AuroraSlotMachineBlock extends FairBlock implements EntityBlock {
    AuroraSlotMachineBlock(Properties properties) {
        super(properties, box(0, 0, 0, 16, 16, 16));
    }

    @Override
    public AuroraSlotMachineBlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AuroraSlotMachineBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        if (!(level instanceof ServerLevel server) || type != HolidayFair.SLOT_ENTITY.get()) return null;
        return (l, pos, s, entity) -> ((AuroraSlotMachineBlockEntity) entity).tick(server);
    }

    @Override
    protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int data) {
        return level.getBlockEntity(pos) instanceof AuroraSlotMachineBlockEntity machine && machine.triggerEvent(id, data);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof AuroraSlotMachineBlockEntity machine)) return InteractionResult.PASS;
        boolean diamond = stack.is(Items.DIAMOND);
        if (!machine.busy() && !diamond && !stack.is(Items.EMERALD) && !stack.is(ModItems.FESTIVE_FAIR_TOKEN.get())) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (level instanceof ServerLevel server) {
            if (machine.busy()) {
                player.sendOverlayMessage(Component.translatable("fair.frostbound.busy"));
            } else {
                machine.spin(server, player.getScoreboardName(), diamond);
                stack.consume(1, player);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) player.sendOverlayMessage(Component.translatable("fair.frostbound.wager"));
        return InteractionResult.PASS;
    }
}
