package dev.frostbound.tale;

import static dev.frostbound.registry.ModBlocks.lantern;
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
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;

/** What grows, hangs and stands in the twelve fairy-tale biomes. Models, loot and tags come from tools/assets/tale_assets.py. */
public final class TaleBlocks {
    // ---- Silver Birch & Sleigh-Bell Woods ------------------------------------------------------
    private static final UnaryOperator<BlockBehaviour.Properties> BIRCH = p -> p.mapColor(MapColor.SNOW).strength(2.0f, 3.0f).sound(BlockSoundSets.WOOD).ignitedByLava();
    public static final DeferredBlock<RotatedPillarBlock> SILVER_BIRCH_LOG = register("silver_birch_log", RotatedPillarBlock::new, BIRCH);
    public static final DeferredBlock<RotatedPillarBlock> STRIPPED_SILVER_BIRCH_LOG = register("stripped_silver_birch_log", RotatedPillarBlock::new, BIRCH);
    public static final DeferredBlock<Block> SILVER_BIRCH_PLANKS = simple("silver_birch_planks", BIRCH);
    public static final DeferredBlock<StairBlock> SILVER_BIRCH_STAIRS = stairs("silver_birch_stairs", SILVER_BIRCH_PLANKS, BIRCH);
    public static final DeferredBlock<SlabBlock> SILVER_BIRCH_SLAB = register("silver_birch_slab", SlabBlock::new, BIRCH);
    public static final DeferredBlock<FenceBlock> SILVER_BIRCH_FENCE = register("silver_birch_fence", FenceBlock::new, BIRCH);
    public static final DeferredBlock<DecorLeavesBlock> FROSTED_BIRCH_LEAVES = leaves("frosted_birch_leaves", MapColor.SNOW, 0, false);
    public static final DeferredBlock<SleighBellBlock> BRASS_SLEIGH_BELL = register("brass_sleigh_bell", SleighBellBlock::new, p -> p
            .mapColor(MapColor.GOLD).strength(1.0f).sound(BlockSoundSets.LANTERN).noOcclusion().noCollision().pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<LanternBlock> CRIMSON_BERRY_LANTERN = register("crimson_berry_lantern", LanternBlock::new, p -> p
            .mapColor(MapColor.COLOR_RED).forceSolidOn().strength(3.5f).sound(BlockSoundSets.LANTERN).lightLevel(s -> 13).noOcclusion().pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<FrostPlantBlock> FROSTCAP_MUSHROOM = plant("frostcap_mushroom", MapColor.COLOR_CYAN, 9, 10, 9);
    public static final DeferredBlock<FrostPlantBlock> FROSTED_SILVER_GRASS = plant("frosted_silver_grass", MapColor.SNOW, 0, 13, 13);
    public static final DeferredBlock<TallFrostPlantBlock> TALL_SILVER_GRASS = register("tall_silver_grass", TallFrostPlantBlock::new, p -> p
            .mapColor(MapColor.SNOW).noCollision().instabreak().replaceable().sound(BlockSoundSets.GRASS).offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.POPPED));

    // ---- Bellflower Ice Meadow -----------------------------------------------------------------
    public static final DeferredBlock<RotatedPillarBlock> GIANT_BELLFLOWER_STEM = register("giant_bellflower_stem", RotatedPillarBlock::new, p -> p
            .mapColor(MapColor.PLANT).strength(1.0f).sound(BlockSoundSets.STEM));
    private static final UnaryOperator<BlockBehaviour.Properties> PETAL = p -> p.mapColor(MapColor.DIAMOND).strength(0.5f).sound(BlockSoundSets.AMETHYST_BLOCK).lightLevel(s -> 14);
    public static final DeferredBlock<BlossomBlock> CRYSTAL_BELLFLOWER_BLOSSOM = register("crystal_bellflower_blossom", BlossomBlock::new, PETAL);
    public static final DeferredBlock<BlossomBlock> BELLFLOWER_PETAL_BLOCK = register("bellflower_petal_block", BlossomBlock::new, PETAL);
    public static final DeferredBlock<StairBlock> BELLFLOWER_PETAL_STAIRS = stairs("bellflower_petal_stairs", BELLFLOWER_PETAL_BLOCK, PETAL);
    public static final DeferredBlock<SlabBlock> BELLFLOWER_PETAL_SLAB = register("bellflower_petal_slab", SlabBlock::new, PETAL);
    public static final DeferredBlock<LanternBlock> BELLFLOWER_LAMP = lantern("bellflower_lamp", MapColor.DIAMOND);
    public static final DeferredBlock<FrostPlantBlock> SNOWDROP_CLUSTER = plant("snowdrop_cluster", MapColor.SNOW, 0, 13, 10);
    public static final DeferredBlock<FrostPlantBlock> FROST_CROCUS = plant("frost_crocus", MapColor.COLOR_BLUE, 0, 13, 12);
    public static final DeferredBlock<FrostPlantBlock> FROSTBELL = plant("frostbell", MapColor.COLOR_LIGHT_BLUE, 0, 13, 13);
    public static final DeferredBlock<FrostPlantBlock> ICE_FERN = plant("ice_fern", MapColor.ICE, 0, 13, 13);

    // ---- The Snowglobe Terraces ----------------------------------------------------------------
    private static final UnaryOperator<BlockBehaviour.Properties> LIMESTONE = p -> p.mapColor(MapColor.SAND).strength(1.25f, 5.0f).sound(BlockSoundSets.CALCITE).requiresCorrectToolForDrops();
    public static final DeferredBlock<Block> FROSTED_LIMESTONE = simple("frosted_limestone", LIMESTONE);
    public static final DeferredBlock<StairBlock> FROSTED_LIMESTONE_STAIRS = stairs("frosted_limestone_stairs", FROSTED_LIMESTONE, LIMESTONE);
    public static final DeferredBlock<SlabBlock> FROSTED_LIMESTONE_SLAB = register("frosted_limestone_slab", SlabBlock::new, LIMESTONE);
    public static final DeferredBlock<Block> CARVED_TERRACE_STONE = simple("carved_terrace_stone", LIMESTONE);
    public static final DeferredBlock<StairBlock> CARVED_TERRACE_STAIRS = stairs("carved_terrace_stairs", CARVED_TERRACE_STONE, LIMESTONE);
    public static final DeferredBlock<SlabBlock> CARVED_TERRACE_SLAB = register("carved_terrace_slab", SlabBlock::new, LIMESTONE);
    public static final DeferredBlock<WallBlock> CARVED_TERRACE_WALL = register("carved_terrace_wall", WallBlock::new, p -> LIMESTONE.apply(p).forceSolidOn());
    public static final DeferredBlock<HalfTransparentBlock> FROZEN_CASCADE_ICE = register("frozen_cascade_ice", HalfTransparentBlock::new, p -> p
            .mapColor(MapColor.ICE).strength(0.5f).friction(0.98f).sound(BlockSoundSets.GLASS).noOcclusion().isRedstoneConductor((s, l, pos) -> false));
    public static final DeferredBlock<RotatedPillarBlock> BONSAI_PINE_LOG = register("bonsai_pine_log", RotatedPillarBlock::new, p -> p
            .mapColor(MapColor.PODZOL).strength(2.0f).sound(BlockSoundSets.WOOD).ignitedByLava());
    public static final DeferredBlock<DecorLeavesBlock> SNOW_DUSTED_BONSAI_LEAVES = leaves("snow_dusted_bonsai_leaves", MapColor.SNOW, 0, false);
    public static final DeferredBlock<ShrineLanternBlock> TERRACE_STONE_SHRINE = register("terrace_stone_shrine", ShrineLanternBlock::new, p -> p
            .mapColor(MapColor.STONE).strength(2.0f, 6.0f).sound(BlockSoundSets.STONE).requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> 14));
    /** Its fluid is in ModFluids. No item: it is carried in a bucket. */
    public static final DeferredBlock<ThermalSpringBlock> THERMAL_SPRING_WATER = ModBlocks.BLOCKS.registerBlock("thermal_spring_water",
            p -> new ThermalSpringBlock(ModFluids.THERMAL_SPRING_WATER.get(), p), p -> p.mapColor(MapColor.WATER).replaceable().noCollision().strength(100.0f)
                    .pushReaction(PushReaction.POPPED).noLootTable().liquid().lightLevel(s -> 6));

    // -------------------------------------------------------------------------------------------
    private static DeferredBlock<StairBlock> stairs(String name, DeferredBlock<? extends Block> of, UnaryOperator<BlockBehaviour.Properties> props) {
        return register(name, p -> new StairBlock(of.get().defaultBlockState(), p), props);
    }

    /** Called before the items are registered: they read the list these blocks add themselves to. */
    public static void load() {
        CandleBlocks.load();
        MusicBlocks.load();
        WoolBlocks.load();
        ArchiveBlocks.load();
        BogBlocks.load();
        HarborBlocks.load();
        ReefBlocks.load();
        CathedralBlocks.load();
        StarBlocks.load();
    }

    private TaleBlocks() {}
}
