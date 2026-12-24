package dev.frostbound.works;

import dev.frostbound.Frostbound;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Six rows. What lies in them is weighed out when the lid is first raised: one hoard, and a share for everybody who has helped. */
public final class TreasuryEntity extends BaseContainerBlockEntity {
    static final int SIZE = 54;
    static final ResourceKey<LootTable> HOARD = table("works_treasury"), SHARE = table("works_treasury_share");
    private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    UUID opener;

    TreasuryEntity(BlockPos pos, BlockState state) { super(WorksModule.TREASURY_ENTITY.get(), pos, state); }

    private static ResourceKey<LootTable> table(String name) { return ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("chests/" + name)); }

    void fill(ServerLevel level, Player player, int crew) {
        var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(getBlockPos())).withParameter(LootContextParams.THIS_ENTITY, player).withLuck(player.getLuck())
                .create(LootContextParamSets.CHEST);
        List<ItemStack> all = new ArrayList<>(level.getServer().reloadableRegistries().getLootTable(HOARD).getRandomItems(params));
        for (int i = 0; i < crew; i++) all.addAll(level.getServer().reloadableRegistries().getLootTable(SHARE).getRandomItems(params));
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < SIZE; i++) if (items.get(i).isEmpty()) free.add(i);
        java.util.Collections.shuffle(free, new java.util.Random(level.getRandom().nextLong()));
        for (ItemStack stack : all) {
            if (free.isEmpty()) net.minecraft.world.level.block.Block.popResource(level, getBlockPos().above(), stack);       // a very large party
            else items.set(free.removeLast(), stack);
        }
        setChanged();
    }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
    }

    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(in, items);
    }

    private boolean open() { return getBlockState().getValue(TreasuryChestBlock.STAGE) == TreasuryChestBlock.OPEN; }

    @Override public int getContainerSize() { return SIZE; }
    @Override public boolean canOpen(Player player) { return open() && super.canOpen(player); }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return open(); }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> now) { items = now; }
    @Override protected Component getDefaultName() { return Component.translatable("block.frostbound.confectioner_treasury_chest"); }
    @Override protected AbstractContainerMenu createMenu(int id, Inventory inventory) { return ChestMenu.sixRows(id, inventory, this); }
}
