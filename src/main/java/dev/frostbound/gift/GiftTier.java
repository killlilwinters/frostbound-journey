package dev.frostbound.gift;

import dev.frostbound.Frostbound;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The four Lucky Gift wrappings (spec §5.8). Each tier scales the shared good/goofy/hostile weights from the
 * config and rolls its own loot tables in {@code data/frostbound/loot_table/gifts/}.
 */
public enum GiftTier {
    RED("red", ChatFormatting.RED, 0xE0303A, 1.0, 1.0, 1.0),
    GREEN("green", ChatFormatting.GREEN, 0x2FA84F, 1.25, 0.9, 0.5),
    BLUE("blue", ChatFormatting.AQUA, 0x3D7BE0, 0.6, 1.6, 1.4),
    GOLD("gold", ChatFormatting.GOLD, 0xF2C230, 1.6, 0.6, 0.3);

    public final String id;
    public final ChatFormatting colour;
    public final int rgb;
    public final double goodScale;
    public final double goofyScale;
    public final double hostileScale;

    GiftTier(String id, ChatFormatting colour, int rgb, double good, double goofy, double hostile) {
        this.id = id;
        this.colour = colour;
        this.rgb = rgb;
        this.goodScale = good;
        this.goofyScale = goofy;
        this.hostileScale = hostile;
    }

    /** The present itself, wrapped like this. */
    public net.minecraft.world.level.block.Block block() {
        return (switch (this) {
            case RED -> dev.frostbound.registry.ModBlocks.RED_GIFT_BLOCK;
            case GREEN -> dev.frostbound.registry.ModBlocks.GREEN_GIFT_BLOCK;
            case BLUE -> dev.frostbound.registry.ModBlocks.BLUE_GIFT_BLOCK;
            case GOLD -> dev.frostbound.registry.ModBlocks.GOLD_GIFT_BLOCK;
        }).get();
    }

    public ResourceKey<LootTable> lootTable(String kind) {
        return ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("gifts/" + id + "_" + kind));
    }
}
