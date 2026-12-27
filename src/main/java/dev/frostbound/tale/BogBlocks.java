package dev.frostbound.tale;

import static dev.frostbound.registry.ModBlocks.bush;
import static dev.frostbound.registry.ModBlocks.leaves;
import static dev.frostbound.registry.ModBlocks.plant;
import static dev.frostbound.registry.ModBlocks.register;
import static dev.frostbound.registry.ModBlocks.simple;

import dev.frostbound.block.DecorLeavesBlock;
import dev.frostbound.block.FrostPlantBlock;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.registry.ModFluids;
import java.util.function.UnaryOperator;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;

/** The Frosted Apothecary Greenhouse Bog: ironwork and glass, herbs that keep their own warmth, and what grows out of the mire. */
public final class BogBlocks {
    private static final UnaryOperator<BlockBehaviour.Properties> FRAME = p -> p.mapColor(MapColor.WARPED_NYLIUM).strength(3.0f, 6.0f).sound(BlockSoundSets.COPPER).requiresCorrectToolForDrops();
    public static final DeferredBlock<Block> VERDIGRIS_GREENHOUSE_FRAME = simple("verdigris_greenhouse_frame", FRAME);
    public static final DeferredBlock<StairBlock> VERDIGRIS_GREENHOUSE_STAIRS = register("verdigris_greenhouse_stairs", p -> new StairBlock(VERDIGRIS_GREENHOUSE_FRAME.get().defaultBlockState(), p), FRAME);
    public static final DeferredBlock<SlabBlock> VERDIGRIS_GREENHOUSE_SLAB = register("verdigris_greenhouse_slab", SlabBlock::new, FRAME);
    private static final UnaryOperator<BlockBehaviour.Properties> GLASS = p -> p.mapColor(MapColor.ICE).strength(0.3f).sound(BlockSoundSets.GLASS).noOcclusion();
    public static final DeferredBlock<TransparentBlock> FROSTED_GREENHOUSE_GLASS = register("frosted_greenhouse_glass", TransparentBlock::new, p -> GLASS.apply(p)
            .isRedstoneConductor((s, l, pos) -> false).isSuffocating((s, l, pos) -> false));
    public static final DeferredBlock<IronBarsBlock> FROSTED_GREENHOUSE_PANE = register("frosted_greenhouse_pane", IronBarsBlock::new, GLASS);

    public static final DeferredBlock<FrostPlantBlock> HEARTH_SAGE = plant("hearth_sage", MapColor.GOLD, 10, 13, 13);
    public static final DeferredBlock<FrostPlantBlock> EMBER_THYME = plant("ember_thyme", MapColor.COLOR_RED, 9, 13, 12);
    public static final DeferredBlock<FrostPlantBlock> GLACIER_MINT = plant("glacier_mint", MapColor.COLOR_CYAN, 7, 13, 12);
    /** Herbs that nobody has cut for years. */
    public static final DeferredBlock<DecorLeavesBlock> HEARTH_SAGE_BUSH = bush("hearth_sage_bush", MapColor.GOLD, 11);
    public static final DeferredBlock<DecorLeavesBlock> EMBER_THYME_BUSH = bush("ember_thyme_bush", MapColor.COLOR_ORANGE, 11);
    public static final DeferredBlock<PotionChimeBlock> HANGING_POTION_CHIME = register("hanging_potion_chime", PotionChimeBlock::new, p -> p
            .mapColor(MapColor.NONE).noCollision().strength(0.2f).sound(BlockSoundSets.GLASS).noOcclusion().lightLevel(s -> 8).pushReaction(PushReaction.POPPED));

    private static final UnaryOperator<BlockBehaviour.Properties> CAP = p -> p.mapColor(MapColor.COLOR_RED).strength(0.3f).sound(BlockSoundSets.FUNGUS);
    public static final DeferredBlock<Block> RED_FROSTCAP_BLOCK = simple("red_frostcap_block", CAP);
    public static final DeferredBlock<Block> TEAL_FROSTCAP_BLOCK = simple("teal_frostcap_block", p -> CAP.apply(p).mapColor(MapColor.COLOR_CYAN));
    public static final DeferredBlock<RotatedPillarBlock> FROSTCAP_STEM = register("frostcap_stem", RotatedPillarBlock::new, p -> CAP.apply(p).mapColor(MapColor.WOOL));

    private static final UnaryOperator<BlockBehaviour.Properties> WOOD = p -> p.mapColor(MapColor.PODZOL).strength(2.0f, 3.0f).sound(BlockSoundSets.WOOD).ignitedByLava();
    public static final DeferredBlock<RotatedPillarBlock> BOG_WILLOW_LOG = register("bog_willow_log", RotatedPillarBlock::new, WOOD);
    public static final DeferredBlock<DecorLeavesBlock> FROSTED_WILLOW_LEAVES = leaves("frosted_willow_leaves", MapColor.COLOR_LIGHT_BLUE, 0, false);
    public static final DeferredBlock<StrandBlock> FROSTED_WILLOW_STRAND = register("frosted_willow_strand", StrandBlock::new, p -> p
            .mapColor(MapColor.COLOR_LIGHT_BLUE).replaceable().noCollision().strength(0.1f).sound(BlockSoundSets.CHERRY_LEAVES).pushReaction(PushReaction.POPPED).ignitedByLava());
    public static final DeferredBlock<TallFrostPlantBlock> SNOW_DUSTED_CATTAIL = register("snow_dusted_cattail", TallFrostPlantBlock::new, p -> p
            .mapColor(MapColor.PLANT).noCollision().instabreak().sound(BlockSoundSets.GRASS).offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<Block> MOSSY_BOG_PLANKS = simple("mossy_bog_planks", WOOD);
    public static final DeferredBlock<StairBlock> MOSSY_BOG_STAIRS = register("mossy_bog_stairs", p -> new StairBlock(MOSSY_BOG_PLANKS.get().defaultBlockState(), p), WOOD);
    public static final DeferredBlock<SlabBlock> MOSSY_BOG_SLAB = register("mossy_bog_slab", SlabBlock::new, WOOD);
    public static final DeferredBlock<FenceBlock> MOSSY_BOG_FENCE = register("mossy_bog_fence", FenceBlock::new, p -> WOOD.apply(p).forceSolidOn());

    /** Its fluid is in ModFluids. No item: it is carried in a bucket. */
    public static final DeferredBlock<CauldronSpringBlock> CAULDRON_SPRING_WATER = ModBlocks.BLOCKS.registerBlock("cauldron_spring_water",
            p -> new CauldronSpringBlock(ModFluids.CAULDRON_SPRING_WATER.get(), p), p -> p.mapColor(MapColor.EMERALD).replaceable().noCollision().strength(100.0f)
                    .pushReaction(PushReaction.POPPED).noLootTable().liquid().lightLevel(s -> 9));

    static void load() {}

    private BogBlocks() {}
}
