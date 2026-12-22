package dev.frostbound.outpost;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

final class RackEntity extends BlockEntity {
    private static final Item[] PLAIN = {Items.IRON_SWORD, Items.STONE_SWORD, Items.STONE_SWORD, Items.WOODEN_SWORD, Items.IRON_AXE, Items.AIR};
    final NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);

    RackEntity(BlockPos pos, BlockState state) { super(OutpostModule.RACK_ENTITY.get(), pos, state); }

    void set(int slot, ItemStack stack) {
        items.set(slot, stack);
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
    }

    /** Worn weapons of the garrison. In the vault every other rack along a wall keeps a diamond blade. */
    void stock(RandomSource random, boolean vault) {
        int best = vault && Math.floorMod(worldPosition.getX() + worldPosition.getZ(), 2) == 0 ? random.nextInt(2) : -1;
        for (int i = 0; i < items.size(); i++) {
            var stack = new ItemStack(i == best ? Items.DIAMOND_SWORD : PLAIN[random.nextInt(vault ? 4 : PLAIN.length)]);
            if (stack.isDamageableItem()) stack.setDamageValue((int)(stack.getMaxDamage() * (0.45F + 0.45F * random.nextFloat())));
            items.set(i, stack);
        }
        setChanged();
    }

    @Override public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null) Containers.dropContents(level, pos, items);
    }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items, true);
    }

    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items.clear();
        ContainerHelper.loadAllItems(input, items);
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    @Override public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        ContainerHelper.saveAllItems(out, items, true);
        return out.buildResult();
    }
}
