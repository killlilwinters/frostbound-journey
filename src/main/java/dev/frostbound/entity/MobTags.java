package dev.frostbound.entity;

import dev.frostbound.Frostbound;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

public final class MobTags {
    /** The Frost Legion Alliance: ice mobs and the Frost-Sworn Pillagers. They never fight one another. */
    public static final TagKey<EntityType<?>> FROST_LEGION = TagKey.create(Registries.ENTITY_TYPE, Frostbound.id("frost_legion"));
    /** Food that tames, heals and breeds reindeer: snow lichen and carrots. */
    public static final TagKey<Item> REINDEER_FOOD = item("reindeer_food");
    /** Hats and scarves that turn a vanilla snow golem into a festive one. */
    public static final TagKey<Item> DRESSES_SNOW_GOLEMS = item("dresses_snow_golems");
    public static final TagKey<Item> REPAIRS_ICE_WEAPONS = item("repairs_ice_weapons");

    private MobTags() {}

    private static TagKey<Item> item(String name) {
        return TagKey.create(Registries.ITEM, Frostbound.id(name));
    }
}
