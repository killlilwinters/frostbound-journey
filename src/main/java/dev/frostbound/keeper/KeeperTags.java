package dev.frostbound.keeper;

import dev.frostbound.Frostbound;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class KeeperTags {
    /** Whatever is warm enough to thaw a creature that has frozen to ice. */
    public static final TagKey<Item> THAWS = TagKey.create(Registries.ITEM, Frostbound.id("thaws_ice_bound"));

    /** What the lands of the mod are made of on top. In the dead zone it turns to permafrost, like soil. Written by tools/worldgen. */
    public static final TagKey<Block> DEAD_GROUND = TagKey.create(Registries.BLOCK, Frostbound.id("dead_ground"));

    private KeeperTags() {}
}
