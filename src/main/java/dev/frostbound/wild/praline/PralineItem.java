package dev.frostbound.wild.praline;

import dev.frostbound.entity.MobItems;
import net.minecraft.ChatFormatting;

/** Something one of them has left behind, with a line about it. */
public class PralineItem extends MobItems.HintItem {
    public PralineItem(Properties properties) { super(properties, ChatFormatting.GRAY); }
}
