package dev.frostbound.tale;

import static dev.frostbound.registry.ModBlocks.lantern;
import static dev.frostbound.registry.ModBlocks.register;
import static dev.frostbound.registry.ModBlocks.simple;

import dev.frostbound.block.HangingDecorBlock;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.BeaconBeamBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;

/** Bioluminescent Frost-Coral Caverns: the reef, its kelp and pearls, clear old ice, and all that shines when its shards are worked. */
public final class ReefBlocks {
    /** The four corals. {@code beam} is the colour they give to a beacon. */
    public enum Hue {
        CYAN(MapColor.COLOR_CYAN, 0xFF6FE3EA), MAGENTA(MapColor.COLOR_MAGENTA, 0xFFE07AD2), PEARL(MapColor.QUARTZ, 0xFFF0ECF4), VIOLET(MapColor.COLOR_PURPLE, 0xFF9C80EE);

        final MapColor color;
        final int beam;

        Hue(MapColor color, int beam) {
            this.color = color;
            this.beam = beam;
        }

        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final Map<Hue, DeferredBlock<Block>> CORAL = each(h -> simple("frost_coral_" + h.id(), p -> p
            .mapColor(h.color).strength(1.0f, 3.0f).sound(BlockSoundSets.CORAL_BLOCK).lightLevel(s -> 11).requiresCorrectToolForDrops()));
    /** Branches that grow on any side of a block. */
    public static final Map<Hue, DeferredBlock<AmethystClusterBlock>> FAN = each(h -> register("frost_coral_" + h.id() + "_fan", p -> new AmethystClusterBlock(10.0f, 2.0f, p), p -> p
            .mapColor(h.color).noOcclusion().noCollision().instabreak().sound(BlockSoundSets.CORAL_BLOCK).lightLevel(s -> 8).pushReaction(PushReaction.POPPED)));
    public static final DeferredBlock<RotatedPillarBlock> LUMINOUS_KELP_PILLAR = register("luminous_kelp_pillar", RotatedPillarBlock::new, p -> ice(p.mapColor(MapColor.EMERALD))
            .lightLevel(s -> 10));
    public static final DeferredBlock<Block> LUMINOUS_KELP = register("luminous_kelp", KelpBlock::new, p -> p
            .mapColor(MapColor.EMERALD).noCollision().instabreak().sound(BlockSoundSets.WET_GRASS).lightLevel(s -> 9).pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<StrandBlock> SEA_PEARL_ICICLE_CLUSTER = register("sea_pearl_icicle_cluster", StrandBlock::new, p -> p
            .mapColor(MapColor.ICE).noCollision().strength(0.4f).sound(BlockSoundSets.AMETHYST_CLUSTER).lightLevel(s -> 12).pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<TransparentBlock> GLACIER_GLASS_ICE = register("glacier_glass_ice", TransparentBlock::new, p -> ice(p.mapColor(MapColor.ICE)));

    // ---- what is made of the shards
    public static final List<DeferredBlock<Block>> GLOWSTONES = List.of(glowstone("cyan", MapColor.COLOR_CYAN), glowstone("magenta", MapColor.COLOR_MAGENTA), glowstone("pearl", MapColor.QUARTZ),
            glowstone("violet", MapColor.COLOR_PURPLE), glowstone("emerald", MapColor.EMERALD), glowstone("ruby", MapColor.COLOR_RED), glowstone("amber", MapColor.COLOR_ORANGE),
            glowstone("aurora_prismatic", MapColor.COLOR_LIGHT_BLUE));
    /** They burn under water, and no blizzard or wraith can dim them. */
    public static final Map<Hue, DeferredBlock<LanternBlock>> REEF_LANTERN = each(h -> lantern(h.id() + "_reef_lantern", h.color));
    public static final DeferredBlock<Block> FROST_CORAL_CHANDELIER = register("frost_coral_chandelier", p -> new HangingDecorBlock(p, 16, 14), p -> p
            .mapColor(MapColor.QUARTZ).noOcclusion().noCollision().strength(1.0f).sound(BlockSoundSets.LANTERN).lightLevel(s -> 15).pushReaction(PushReaction.POPPED));
    /** Clear, shining glass that also colours the beam of a beacon. */
    public static final Map<Hue, DeferredBlock<PrismGlassBlock>> PRISM_GLASS = each(h -> register(h.id() + "_prism_glass", p -> new PrismGlassBlock(p, h.beam), p -> p
            .mapColor(h.color).strength(0.4f).sound(BlockSoundSets.GLASS).noOcclusion().lightLevel(s -> 10).isRedstoneConductor((s, l, pos) -> false).isSuffocating((s, l, pos) -> false)));

    private static BlockBehaviour.Properties ice(BlockBehaviour.Properties p) {
        return p.strength(0.6f).sound(BlockSoundSets.GLASS).noOcclusion().isRedstoneConductor((s, l, pos) -> false).isSuffocating((s, l, pos) -> false);
    }

    private static DeferredBlock<Block> glowstone(String hue, MapColor color) {
        return simple(hue + "_glowstone", p -> p.mapColor(color).strength(0.3f).sound(BlockSoundSets.GLASS).lightLevel(s -> 15));
    }

    private static <T> Map<Hue, T> each(Function<Hue, T> make) {
        Map<Hue, T> out = new EnumMap<>(Hue.class);
        for (Hue h : Hue.values()) out.put(h, make.apply(h));
        return out;
    }

    public static class PrismGlassBlock extends TransparentBlock implements BeaconBeamBlock {
        private final int beam;

        public PrismGlassBlock(BlockBehaviour.Properties properties, int beam) {
            super(properties);
            this.beam = beam;
        }

        @Override
        public int getColor() {
            return beam;
        }
    }

    static void load() {}

    private ReefBlocks() {}
}
