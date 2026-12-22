package dev.frostbound.party;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Nine holes for rockets. */
public final class FireworkRackEntity extends DispenserBlockEntity {
    FireworkRackEntity(BlockPos pos, BlockState state) { super(PartyModule.RACK_ENTITY.get(), pos, state); }

    @Override protected Component getDefaultName() { return Component.translatable("block.frostbound.firework_rack"); }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return stack.is(Items.FIREWORK_ROCKET); }

    @Override
    public void setChanged() {
        super.setChanged();
        if (level == null || level.isClientSide() || !(getBlockState().getBlock() instanceof FireworkRackBlock)) return;
        int filled = 0;
        for (ItemStack stack : getItems()) if (!stack.isEmpty()) filled++;
        int look = (filled + 2) / 3;
        if (getBlockState().getValue(FireworkRackBlock.ROCKETS) != look)
            level.setBlock(worldPosition, getBlockState().setValue(FireworkRackBlock.ROCKETS, look), Block.UPDATE_CLIENTS);
    }
}
