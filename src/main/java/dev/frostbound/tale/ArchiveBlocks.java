package dev.frostbound.tale;

import static dev.frostbound.registry.ModBlocks.lantern;
import static dev.frostbound.registry.ModBlocks.register;
import static dev.frostbound.registry.ModBlocks.simple;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;

/** The Sunken Frost-Archives: shelves the forest grew over, and books made of stone. */
public final class ArchiveBlocks {
    public static final DeferredBlock<Block> FROSTED_BOOKSHELF = simple("frosted_bookshelf", p -> p
            .mapColor(MapColor.WOOD).strength(1.5f).sound(BlockSoundSets.WOOD).ignitedByLava());
    public static final DeferredBlock<Block> MOSSY_ARCHIVE_BOOKSHELF = simple("mossy_archive_bookshelf", p -> p
            .mapColor(MapColor.STONE).strength(1.5f, 6.0f).sound(BlockSoundSets.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> INSCRIBED_STORYBOOK_BLOCK = simple("inscribed_storybook_block", p -> p
            .mapColor(MapColor.SAND).strength(1.0f, 4.0f).sound(BlockSoundSets.CALCITE).requiresCorrectToolForDrops());
    public static final DeferredBlock<StorybookPageBlock> STORYBOOK_PAGE = register("storybook_page", StorybookPageBlock::new, p -> p
            .mapColor(MapColor.SAND).strength(1.0f, 4.0f).sound(BlockSoundSets.CALCITE).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<Block> BOUND_PAGES = simple("bound_pages", p -> p.mapColor(MapColor.SAND).strength(0.8f).sound(BlockSoundSets.WOOL).ignitedByLava());
    public static final DeferredBlock<Block> SNOW_DUSTED_FLAGSTONE = simple("snow_dusted_flagstone", p -> p
            .mapColor(MapColor.STONE).strength(1.5f, 6.0f).sound(BlockSoundSets.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<TomesBlock> STACKED_TOMES = register("stacked_tomes", TomesBlock::new, p -> p
            .mapColor(MapColor.COLOR_RED).strength(0.2f).sound(BlockSoundSets.WOOL).noOcclusion().ignitedByLava().pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<LanternBlock> ARCHIVE_BRASS_LANTERN = lantern("archive_brass_lantern", MapColor.GOLD);

    static void load() {}

    private ArchiveBlocks() {}
}
