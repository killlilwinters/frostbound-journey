package dev.frostbound.wild.orchard;

import dev.frostbound.entity.MobItems;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStackTemplate;

/** One of a pair, and still sharp. It gets a good deal more string out of a block of wool than one would by hand, and it stays in the crafting grid. */
public class CardingCombItem extends MobItems.HintItem {
    public CardingCombItem(Properties properties) { super(properties, ChatFormatting.GRAY); }

    @Override public ItemStackTemplate getCraftingRemainder(ItemInstance instance) { return new ItemStackTemplate(this); }
}
