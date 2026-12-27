package dev.frostbound.wild.ornament;

import dev.frostbound.registry.ModBlocks;
import java.util.function.Supplier;
import net.minecraft.world.level.block.Block;

/** What a Bauble Hermit may live in. Each sounds another note when somebody taps it. There is no blue one: the west window of the abbey never got any blue either, and the reason walks about up here. */
public enum Bauble {
    GOLD(ModBlocks.GOLD_ORNAMENT_GLASS, 1.0F), RED(ModBlocks.RED_ORNAMENT_GLASS, 0.75F), GREEN(ModBlocks.GREEN_ORNAMENT_GLASS, 0.89F),
    ORANGE(ModBlocks.ORANGE_ORNAMENT_GLASS, 1.19F), PURPLE(ModBlocks.PURPLE_ORNAMENT_GLASS, 1.33F), PINK(ModBlocks.PINK_ORNAMENT_GLASS, 1.5F);

    private static final Bauble[] ALL = values();
    private final Supplier<? extends Block> glass;
    /** The pitch of its note. */
    public final float note;

    Bauble(Supplier<? extends Block> glass, float note) {
        this.glass = glass;
        this.note = note;
    }

    public static Bauble of(int k) { return ALL[Math.floorMod(k, ALL.length)]; }

    public Block glass() { return glass.get(); }

    /** As in the names of its pictures. */
    public String file() { return name().toLowerCase(java.util.Locale.ROOT); }
}
