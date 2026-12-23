package dev.frostbound.tale;

import static dev.frostbound.registry.ModBlocks.plant;
import static dev.frostbound.registry.ModBlocks.register;
import static dev.frostbound.registry.ModBlocks.simple;

import dev.frostbound.block.FrostPlantBlock;
import java.util.List;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;

/** The Wool and Quilt Patchwork Downs. The lists all run in the same order: red, green, cream, blue, gold. */
public final class WoolBlocks {
    public static final List<DeferredBlock<Block>> QUILTED_TURF = List.of(turf("red", MapColor.COLOR_RED), turf("green", MapColor.COLOR_GREEN), turf("cream", MapColor.SAND),
            turf("navy", MapColor.COLOR_BLUE), turf("gold", MapColor.COLOR_YELLOW));
    public static final List<DeferredBlock<Block>> YARN = List.of(yarn("crimson", MapColor.COLOR_RED), yarn("pine_green", MapColor.COLOR_GREEN), yarn("cream", MapColor.SAND),
            yarn("teal", MapColor.COLOR_CYAN), yarn("mustard", MapColor.COLOR_YELLOW));
    public static final List<DeferredBlock<LooseYarnBlock>> LOOSE_YARN = List.of(loose("crimson", MapColor.COLOR_RED), loose("pine_green", MapColor.COLOR_GREEN),
            loose("cream", MapColor.SAND), loose("teal", MapColor.COLOR_CYAN), loose("mustard", MapColor.COLOR_YELLOW));
    public static final List<DeferredBlock<FrostPlantBlock>> BUTTON_FLOWERS = List.of(plant("red_button_flower", MapColor.COLOR_RED, 0, 13, 13),
            plant("yellow_button_flower", MapColor.COLOR_YELLOW, 0, 13, 13), plant("blue_button_flower", MapColor.COLOR_BLUE, 0, 13, 13));
    public static final DeferredBlock<BuntingBlock> WOOLEN_BUNTING = register("woolen_bunting", BuntingBlock::new, p -> p
            .mapColor(MapColor.WOOL).noCollision().instabreak().sound(BlockSoundSets.WOOL).ignitedByLava().pushReaction(PushReaction.POPPED));
    public static final List<DeferredBlock<FenceBlock>> PAINTED_FENCES = List.of(fence("red", MapColor.COLOR_RED), fence("green", MapColor.COLOR_GREEN),
            fence("cream", MapColor.SAND), fence("blue", MapColor.COLOR_BLUE));
    public static final DeferredBlock<TapestryBlock> QUILTED_TAPESTRY = register("quilted_tapestry", TapestryBlock::new, p -> p
            .mapColor(MapColor.COLOR_RED).noCollision().strength(0.4f).sound(BlockSoundSets.WOOL).ignitedByLava().pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<BedBlock> COZY_QUILTED_BED = register("cozy_quilted_bed", p -> new BedBlock(DyeColor.RED, p), p -> p
            .mapColor(MapColor.WOOL).strength(0.2f).sound(BlockSoundSets.WOOD).noOcclusion().ignitedByLava().pushReaction(PushReaction.POPPED));

    private static DeferredBlock<Block> turf(String name, MapColor color) {
        return simple("quilted_turf_" + name, p -> p.mapColor(color).strength(0.8f).sound(BlockSoundSets.WOOL).ignitedByLava());
    }

    private static DeferredBlock<Block> yarn(String name, MapColor color) {
        return simple(name + "_yarn_block", p -> p.mapColor(color).strength(0.8f).sound(BlockSoundSets.WOOL).ignitedByLava());
    }

    private static DeferredBlock<LooseYarnBlock> loose(String name, MapColor color) {
        return register(name + "_loose_yarn", LooseYarnBlock::new, p -> p.mapColor(color).noCollision().instabreak().sound(BlockSoundSets.WOOL).pushReaction(PushReaction.POPPED));
    }

    private static DeferredBlock<FenceBlock> fence(String name, MapColor color) {
        return register(name + "_painted_fence", FenceBlock::new, p -> p.mapColor(color).forceSolidOn().strength(2.0f, 3.0f).sound(BlockSoundSets.WOOD).ignitedByLava());
    }

    static void load() {}

    private WoolBlocks() {}
}
