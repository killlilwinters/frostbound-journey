package dev.frostbound.wild.crystal;

import dev.frostbound.registry.ModItems;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;

/** What a Geode Tortoise has inside. From outside they all look the same. */
public enum Kind {
    GOLD(ModItems.GOLD_SOLSTICE_SHARD, 0xF0C060), RUBY(ModItems.RUBY_SOLSTICE_SHARD, 0xE0566A), EMERALD(ModItems.EMERALD_SOLSTICE_SHARD, 0x6FD88C), ICE(ModItems.ICE_SOLSTICE_SHARD, 0x9FDCF0);

    private static final Kind[] ALL = values();
    private final Supplier<? extends Item> shard;
    public final int light;

    Kind(Supplier<? extends Item> shard, int light) {
        this.shard = shard;
        this.light = light;
    }

    public static Kind of(int k) { return ALL[Math.floorMod(k, ALL.length)]; }

    public Item shard() { return shard.get(); }

    public String file() { return name().toLowerCase(Locale.ROOT); }
}
