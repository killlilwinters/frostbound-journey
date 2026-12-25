package dev.frostbound.sweet;

import static dev.frostbound.registry.ModBlocks.leaves;
import static dev.frostbound.registry.ModBlocks.plant;
import static dev.frostbound.registry.ModBlocks.register;
import static dev.frostbound.registry.ModBlocks.simple;

import dev.frostbound.block.DecorLeavesBlock;
import dev.frostbound.block.FrostPlantBlock;
import dev.frostbound.block.SteamVentBlock;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.tale.StrandBlock;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.Stream;
import java.util.Map;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;

/** What the heavens spill: the ground, the growth and the plumbing of the seven sweet lands and the cloud reefs. Models, loot and tags: tools/assets/sweet_assets.py. */
public final class SweetBlocks {
    // ---- Chocolate River & Lollipop Valley -----------------------------------------------------
    public static final DeferredBlock<Block> MINT_SUGAR_GRASS = simple("mint_sugar_grass", p -> p.mapColor(MapColor.COLOR_CYAN).strength(0.6f).sound(BlockSoundSets.GRASS));
    public static final DeferredBlock<FrostPlantBlock> MINT_TUFT = plant("mint_tuft", MapColor.COLOR_CYAN, 0, 13, 13);
    public static final DeferredBlock<FrostPlantBlock> SUGAR_BERRY_TUFT = plant("sugar_berry_tuft", MapColor.SNOW, 2, 13, 12);
    public static final DeferredBlock<SweetLiquidBlock> LIQUID_CHOCOLATE = liquid("liquid_chocolate", SweetFluids.CHOCOLATE, SweetLiquidBlock.Manner.CHOCOLATE, MapColor.COLOR_BROWN, 0);

    public static final DeferredBlock<PebblesBlock> CHOCOLATE_PEBBLES = register("chocolate_pebbles", PebblesBlock::new, p -> p.mapColor(MapColor.COLOR_BROWN).noCollision().instabreak()
            .sound(BlockSoundSets.PACKED_MUD).offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.POPPED));

    /** Lies on the river and is not for anybody's pocket, so it has no item. */
    public static final DeferredBlock<RiverFrostBlock> RIVER_FROST = ModBlocks.BLOCKS.registerBlock("river_frost", RiverFrostBlock::new, p -> p.mapColor(MapColor.ICE).noCollision().noOcclusion().replaceable().instabreak()
            .randomTicks().noLootTable().sound(BlockSoundSets.GLASS).pushReaction(PushReaction.POPPED));

    public static final DeferredBlock<FenceBlock> CANDY_CANE_FENCE = register("candy_cane_fence", FenceBlock::new, p -> p.mapColor(MapColor.COLOR_RED).strength(1.5f, 3.0f).sound(BlockSoundSets.WOOD));
    public static final DeferredBlock<CocoaMugsBlock> COCOA_MUGS = ModBlocks.BLOCKS.registerBlock("cocoa_mugs", CocoaMugsBlock::new, p -> p.mapColor(MapColor.COLOR_RED).noOcclusion().strength(0.2f).sound(BlockSoundSets.DECORATED_POT).pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<MillWheelBlock> MILL_WHEEL = register("mill_wheel", MillWheelBlock::new, p -> p.mapColor(MapColor.TERRACOTTA_BROWN).noOcclusion().strength(2.5f, 4.0f).sound(BlockSoundSets.WOOD));

    // ---- Marshmallow Snowdrifts & S'mores Basin ------------------------------------------------
    /** Soft: takes 85 % of a fall and gives half a jump back. */
    private static final UnaryOperator<BlockBehaviour.Properties> MARSHMALLOW = p -> p.mapColor(MapColor.SNOW).strength(0.4f).sound(BlockSoundSets.WOOL).bounceRestitution(0.5f);
    public static final DeferredBlock<CushionBlock> MARSHMALLOW_BLOCK = register("marshmallow_block", p -> new CushionBlock(p, 0.15f), MARSHMALLOW);
    public static final DeferredBlock<CushionBlock> PINK_MARSHMALLOW_BLOCK = register("pink_marshmallow_block", p -> new CushionBlock(p, 0.15f), p -> MARSHMALLOW.apply(p).mapColor(MapColor.COLOR_PINK));
    public static final DeferredBlock<CushionBlock> TOASTED_MARSHMALLOW_BLOCK = register("toasted_marshmallow_block", p -> new CushionBlock(p, 0.15f), p -> MARSHMALLOW.apply(p).mapColor(MapColor.SAND));
    private static final UnaryOperator<BlockBehaviour.Properties> WAFER = p -> p.mapColor(MapColor.COLOR_ORANGE).strength(1.0f, 3.0f).sound(BlockSoundSets.PACKED_MUD).requiresCorrectToolForDrops();
    public static final DeferredBlock<Block> GRAHAM_WAFER_STONE = simple("graham_wafer_stone", WAFER);
    public static final DeferredBlock<StairBlock> GRAHAM_WAFER_STAIRS = stairs("graham_wafer_stairs", GRAHAM_WAFER_STONE, WAFER);
    public static final DeferredBlock<SlabBlock> GRAHAM_WAFER_SLAB = register("graham_wafer_slab", SlabBlock::new, WAFER);
    private static final UnaryOperator<BlockBehaviour.Properties> COCOA_WOOD = p -> p.mapColor(MapColor.TERRACOTTA_BROWN).strength(2.0f, 3.0f).sound(BlockSoundSets.WOOD).ignitedByLava();
    public static final DeferredBlock<RotatedPillarBlock> DARK_CHOCOLATE_LOG = register("dark_chocolate_log", RotatedPillarBlock::new, COCOA_WOOD);
    public static final DeferredBlock<Block> DARK_CHOCOLATE_PLANKS = simple("dark_chocolate_planks", COCOA_WOOD);
    public static final DeferredBlock<StairBlock> DARK_CHOCOLATE_STAIRS = stairs("dark_chocolate_stairs", DARK_CHOCOLATE_PLANKS, COCOA_WOOD);
    public static final DeferredBlock<SlabBlock> DARK_CHOCOLATE_SLAB = register("dark_chocolate_slab", SlabBlock::new, COCOA_WOOD);
    public static final DeferredBlock<FenceBlock> DARK_CHOCOLATE_FENCE = register("dark_chocolate_fence", FenceBlock::new, COCOA_WOOD);
    public static final DeferredBlock<DecorLeavesBlock> COCOA_PINE_LEAVES = leaves("cocoa_pine_leaves", MapColor.TERRACOTTA_BROWN, 0, false);
    public static final DeferredBlock<StrandBlock> ICING_VINES = register("icing_vines", StrandBlock::new, p -> p.mapColor(MapColor.SNOW).noCollision().strength(0.1f)
            .sound(BlockSoundSets.SNOW).pushReaction(PushReaction.POPPED));

    // ---- Glass-Pipe Caramel & Cocoa Gorge ------------------------------------------------------
    public static final DeferredBlock<SweetLiquidBlock> LIQUID_CARAMEL = liquid("liquid_caramel", SweetFluids.CARAMEL, SweetLiquidBlock.Manner.CARAMEL, MapColor.COLOR_ORANGE, 11);
    public static final DeferredBlock<SweetLiquidBlock> BERRY_SYRUP = liquid("berry_syrup", SweetFluids.SYRUP, SweetLiquidBlock.Manner.SYRUP, MapColor.COLOR_PINK, 7);
    public static final DeferredBlock<GlassPipeBlock> GLASS_FLUID_PIPE = register("glass_fluid_pipe", GlassPipeBlock::new, p -> p.mapColor(MapColor.NONE).strength(0.6f, 2.0f).sound(BlockSoundSets.GLASS)
            .noOcclusion().isRedstoneConductor((s, l, pos) -> false).isSuffocating((s, l, pos) -> false).lightLevel(s -> s.getValue(GlassPipeBlock.CONTENTS).light()));
    private static final UnaryOperator<BlockBehaviour.Properties> COPPER = p -> p.mapColor(MapColor.COLOR_ORANGE).strength(2.5f, 6.0f).sound(BlockSoundSets.COPPER).requiresCorrectToolForDrops();
    public static final DeferredBlock<CopperFittingBlock> COPPER_PIPE_JOINT = register("copper_pipe_joint", CopperFittingBlock::new, COPPER);
    public static final DeferredBlock<CopperFittingBlock.Valve> COPPER_PIPE_VALVE = register("copper_pipe_valve", CopperFittingBlock.Valve::new, p -> COPPER.apply(p).noOcclusion());
    public static final DeferredBlock<CopperFittingBlock.Pump> COPPER_PUMP_JOINT = register("copper_pump_joint", CopperFittingBlock.Pump::new, COPPER);

    public static final DeferredBlock<SteamVentBlock> STEAM_EXHAUST_VENT = register("steam_exhaust_vent", SteamVentBlock::new, COPPER);


    // ---- Toy-Train Alpine Pass -----------------------------------------------------------------
    public static final DeferredBlock<RotatedPillarBlock> TRESTLE_SPRUCE_BEAM = register("trestle_spruce_beam", RotatedPillarBlock::new, p -> p.mapColor(MapColor.PODZOL).strength(2.0f, 4.0f).sound(BlockSoundSets.WOOD).ignitedByLava());
    public static final DeferredBlock<FenceBlock> GARLAND_RAILING = register("garland_railing", FenceBlock::new, p -> p.mapColor(MapColor.PODZOL).strength(2.0f, 3.0f).sound(BlockSoundSets.WOOD).ignitedByLava());

    /** Lines the tunnels of the pass in the colours of the aurora. Which of the three it takes is chance. */
    public static final DeferredBlock<TunnelCrystalBlock> AURORA_TUNNEL_CRYSTAL = register("aurora_tunnel_crystal", TunnelCrystalBlock::new, p -> p.mapColor(MapColor.DIAMOND).forceSolidOn().noOcclusion()
            .sound(BlockSoundSets.AMETHYST_CLUSTER).strength(1.0f).lightLevel(s -> 10).pushReaction(PushReaction.POPPED));

    public static final DeferredBlock<RailSignalBlock> STRIPED_RAIL_SIGNAL = register("striped_rail_signal", RailSignalBlock::new, p -> p.mapColor(MapColor.COLOR_RED).strength(1.5f, 4.0f).sound(BlockSoundSets.LANTERN).noOcclusion()
            .lightLevel(s -> s.getValue(RailSignalBlock.LAMP) ? 11 : 0));
    /** Where the trains of the pass come from. Nobody can take it along. */
    public static final DeferredBlock<RailPortalBlock> RAIL_PORTAL = ModBlocks.BLOCKS.registerBlock("rail_portal", RailPortalBlock::new, p -> p.mapColor(MapColor.COLOR_BLACK).strength(-1, 3600000).noLootTable()
            .sound(BlockSoundSets.STONE).pushReaction(PushReaction.IMMOVEABLE));

    // ---- Praline & Golden Caramel Badlands -----------------------------------------------------
    private static final Map<String, MapColor> BEDS = new LinkedHashMap<>();
    static {
        BEDS.put("dark_fudge_terracotta", MapColor.TERRACOTTA_BROWN);
        BEDS.put("milk_chocolate_stone", MapColor.COLOR_BROWN);
        BEDS.put("butterscotch_band_block", MapColor.COLOR_ORANGE);
        BEDS.put("white_chocolate_strata", MapColor.SAND);
        BEDS.put("toasted_almond_rock", MapColor.DIRT);
    }
    /** The layers of the mesas, from dark fudge to white chocolate. */
    public static final Map<String, DeferredBlock<Block>> STRATA = strata();
    public static final DeferredBlock<Block> GOLDEN_TRUFFLE_ORE = simple("golden_truffle_ore", p -> p.mapColor(MapColor.GOLD).strength(2.2f, 3.0f).sound(BlockSoundSets.NETHER_GOLD_ORE).requiresCorrectToolForDrops().lightLevel(s -> 3));

    // ---- Peppermint Geyser & Rock-Candy Springs ------------------------------------------------
    private static final Map<String, MapColor> SUGARS = Map.of("mint", MapColor.COLOR_CYAN, "white", MapColor.SNOW, "pink", MapColor.COLOR_PINK);
    public static final Map<String, DeferredBlock<Block>> ROCK_CANDY = new LinkedHashMap<>();
    public static final Map<String, DeferredBlock<AmethystClusterBlock>> ROCK_CANDY_CLUSTERS = new LinkedHashMap<>();
    static {
        for (String tone : new String[] {"mint", "white", "pink"}) {
            ROCK_CANDY.put(tone, simple(tone + "_rock_candy", p -> p.mapColor(SUGARS.get(tone)).strength(1.2f).sound(BlockSoundSets.AMETHYST_BLOCK).requiresCorrectToolForDrops().lightLevel(s -> 8)));
            ROCK_CANDY_CLUSTERS.put(tone, register(tone + "_rock_candy_cluster", p -> new AmethystClusterBlock(7.0f, 3.0f, p), p -> p.mapColor(SUGARS.get(tone)).forceSolidOn().noOcclusion()
                    .sound(BlockSoundSets.AMETHYST_CLUSTER).strength(1.0f).lightLevel(s -> 8).pushReaction(PushReaction.POPPED)));
        }
    }
    private static final UnaryOperator<BlockBehaviour.Properties> PEPPERMINT = p -> p.mapColor(MapColor.COLOR_RED).strength(1.3f, 5.0f).sound(BlockSoundSets.CALCITE).requiresCorrectToolForDrops();
    public static final DeferredBlock<Block> PEPPERMINT_STONE = simple("peppermint_stone", PEPPERMINT);
    public static final DeferredBlock<StairBlock> PEPPERMINT_STONE_STAIRS = stairs("peppermint_stone_stairs", PEPPERMINT_STONE, PEPPERMINT);
    public static final DeferredBlock<SlabBlock> PEPPERMINT_STONE_SLAB = register("peppermint_stone_slab", SlabBlock::new, PEPPERMINT);
    public static final DeferredBlock<GeyserVentBlock> GEYSER_VENT_BLOCK = register("geyser_vent_block", GeyserVentBlock::new, PEPPERMINT);
    public static final DeferredBlock<SweetLiquidBlock> PEPPERMINT_SPRING_WATER = liquid("peppermint_spring_water", SweetFluids.PEPPERMINT, SweetLiquidBlock.Manner.MINT, MapColor.COLOR_CYAN, 9);

    // ---- Cotton Candy Orchard: only its brook. Everything else is in cotton/Cotton.java ----------
    public static final DeferredBlock<SweetLiquidBlock> PINK_LEMONADE = liquid("pink_lemonade", SweetFluids.LEMONADE, SweetLiquidBlock.Manner.LEMONADE, MapColor.COLOR_PINK, 0);

    // ---- Heaven-Touched Solstice Glade ---------------------------------------------------------
    public static final DeferredBlock<Block> GOLDEN_RIBBON_BLOCK = simple("golden_ribbon_block", p -> p.mapColor(MapColor.GOLD).strength(1.5f, 6.0f).sound(BlockSoundSets.WOOL).lightLevel(s -> 10));
    public static final DeferredBlock<RibbonVineBlock> RIBBON_VINE = register("ribbon_vine", RibbonVineBlock::new, p -> p.mapColor(MapColor.GOLD).noCollision().strength(0.2f).sound(BlockSoundSets.VINE)
            .lightLevel(s -> 9).pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<DecorLeavesBlock> STAR_BLOSSOM_LEAVES = leaves("star_blossom_leaves", MapColor.PLANT, 12, false);

    /** Where the light comes down. Nobody can take it along, and nothing is in the way there. */
    public static final DeferredBlock<CelestialBeamBlock> CELESTIAL_LIGHT_BEAM = ModBlocks.BLOCKS.registerBlock("celestial_light_beam", CelestialBeamBlock::new, p -> p.mapColor(MapColor.NONE).strength(-1, 3600000).noLootTable()
            .noCollision().noOcclusion().sound(BlockSoundSets.AMETHYST_CLUSTER).lightLevel(s -> 14).pushReaction(PushReaction.IMMOVEABLE));
    public static final DeferredBlock<FrostPlantBlock> GOLDEN_SNOW_CROCUS = plant("golden_snow_crocus", MapColor.GOLD, 7, 12, 11);
    public static final DeferredBlock<FrostPlantBlock> FROST_CRYSTAL_TUFT = plant("frost_crystal_tuft", MapColor.DIAMOND, 6, 12, 12);

    // ---- Spun-Sugar Cloud Reefs ----------------------------------------------------------------
    private static final UnaryOperator<BlockBehaviour.Properties> CLOUD = p -> p.strength(0.3f).sound(BlockSoundSets.WOOL);
    public static final DeferredBlock<CushionBlock> COTTON_CANDY_CLOUD_PINK = register("cotton_candy_cloud_pink", p -> new CushionBlock(p, 0.25f), p -> CLOUD.apply(p).mapColor(MapColor.COLOR_PINK));
    public static final DeferredBlock<CushionBlock> COTTON_CANDY_CLOUD_CYAN = register("cotton_candy_cloud_cyan", p -> new CushionBlock(p, 0.25f), p -> CLOUD.apply(p).mapColor(MapColor.COLOR_LIGHT_BLUE));
    public static final DeferredBlock<Block> HANGING_STAR_BELL = simple("hanging_star_bell", p -> p.mapColor(MapColor.GOLD).strength(1.0f).sound(BlockSoundSets.LANTERN).lightLevel(s -> 15));

    /** Every warm liquid also stays in a cauldron. */
    static final Map<SweetLiquidBlock.Manner, DeferredBlock<SweetCauldronBlock>> CAULDRONS = new EnumMap<>(SweetLiquidBlock.Manner.class);
    static {
        cauldron("chocolate_cauldron", SweetLiquidBlock.Manner.CHOCOLATE, 0);
        cauldron("caramel_cauldron", SweetLiquidBlock.Manner.CARAMEL, 11);
        cauldron("berry_syrup_cauldron", SweetLiquidBlock.Manner.SYRUP, 7);
        cauldron("peppermint_spring_water_cauldron", SweetLiquidBlock.Manner.MINT, 9);
        cauldron("pink_lemonade_cauldron", SweetLiquidBlock.Manner.LEMONADE, 0);
    }

    private static void cauldron(String name, SweetLiquidBlock.Manner manner, int light) {
        CAULDRONS.put(manner, ModBlocks.BLOCKS.registerBlock(name, p -> new SweetCauldronBlock(manner, p), p -> p.mapColor(MapColor.STONE).requiresCorrectToolForDrops().strength(2.0f).noOcclusion().lightLevel(s -> light)));
    }

    private static Map<String, DeferredBlock<Block>> strata() {
        Map<String, DeferredBlock<Block>> out = new LinkedHashMap<>();
        BEDS.forEach((name, colour) -> out.put(name, simple(name, p -> p.mapColor(colour).strength(1.25f, 4.2f).requiresCorrectToolForDrops().sound(BlockSoundSets.PACKED_MUD))));
        return out;
    }

    private static DeferredBlock<StairBlock> stairs(String name, DeferredBlock<? extends Block> of, UnaryOperator<BlockBehaviour.Properties> props) {
        return register(name, p -> new StairBlock(of.get().defaultBlockState(), p), props);
    }

    /** A liquid has no item of its own: it is carried in a bucket. */
    private static DeferredBlock<SweetLiquidBlock> liquid(String name, Supplier<SweetFluid> fluid, SweetLiquidBlock.Manner manner, MapColor colour, int light) {
        return ModBlocks.BLOCKS.registerBlock(name, p -> new SweetLiquidBlock(fluid.get(), manner, p), p -> p.mapColor(colour).replaceable().noCollision().strength(100.0f)
                .pushReaction(PushReaction.POPPED).noLootTable().liquid().lightLevel(s -> light));
    }

    static void load() {}

    private SweetBlocks() {}
}
