package dev.frostbound.cotton;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** Whatever is made of spun sugar does not survive a bath, not even as something that lies in the water. */
final class SugarItem {
    private SugarItem() {}

    static boolean soak(ItemEntity thing, Flavor flavor) {
        if (!(thing.level() instanceof ServerLevel level) || thing.tickCount < 14 || !CottonCandyBlock.wet(level.getFluidState(thing.blockPosition()))) return false;
        CottonCandyBlock.fizz(level, thing.getX(), thing.getY() + 0.2, thing.getZ(), 0.3, flavor, 14);
        thing.discard();
        return true;
    }

    static class Loose extends Item {
        Loose(Properties properties) { super(properties); }
        @Override public boolean onEntityItemUpdate(ItemStack stack, ItemEntity thing) { return soak(thing, Flavor.PINK); }
    }

    static class Placed extends BlockItem {
        private final Flavor flavor;

        Placed(Block block, Flavor flavor, Properties properties) {
            super(block, properties);
            this.flavor = flavor;
        }

        @Override public boolean onEntityItemUpdate(ItemStack stack, ItemEntity thing) { return soak(thing, flavor); }
    }
}
