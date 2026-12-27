package dev.frostbound.block;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;

/** A lollipop or a candy cane. Eaten with a plain click, also while looking at the ground; sneak to plant it. */
public class LollipopItem extends BlockItem {
    public LollipopItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        return context.getPlayer() != null && !context.isSecondaryUseActive() ? InteractionResult.PASS : super.useOn(context);
    }
}
