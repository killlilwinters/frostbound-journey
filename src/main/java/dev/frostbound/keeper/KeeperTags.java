package dev.frostbound.keeper;

import dev.frostbound.Frostbound;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public final class KeeperTags {
    /** Whatever is warm enough to thaw a creature that has frozen to ice. */
    public static final TagKey<Item> THAWS = TagKey.create(Registries.ITEM, Frostbound.id("thaws_ice_bound"));

    private KeeperTags() {}
}
