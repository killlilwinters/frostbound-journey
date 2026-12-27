package dev.frostbound.registry;

import dev.frostbound.Frostbound;
import dev.frostbound.block.BrassPipeBlock;
import dev.frostbound.block.ClockworkBlock;
import dev.frostbound.block.DecorLeavesBlock;
import dev.frostbound.block.FrostPlantBlock;
import dev.frostbound.block.GiantToyBlock;
import dev.frostbound.block.GiftBlock;
import dev.frostbound.block.HangingDecorBlock;
import dev.frostbound.block.HotCocoaBlock;
import dev.frostbound.block.AuroraOreBlock;
import dev.frostbound.block.LollipopBlock;
import dev.frostbound.block.SmallLollipopBlock;
import dev.frostbound.block.StringLightsBlock;
import dev.frostbound.block.SteamVentBlock;
import dev.frostbound.gift.GiftTier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** All Frostbound blocks. Models, loot and tags come from tools/assets/gen_assets.py. */
public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Frostbound.MODID);
    /** Every block that gets a plain BlockItem + creative tab entry, in display order. */
    public static final List<DeferredBlock<? extends Block>> WITH_ITEMS = new ArrayList<>();

    // ---- Aurora Star progression -------------------------------------------------------------
    public static final DeferredBlock<AuroraOreBlock> AURORA_STAR_ORE = register("aurora_star_ore", AuroraOreBlock::new, p -> p
            .mapColor(MapColor.STONE).instrument(NoteBlockInstrument.BASEDRUM)
            .strength(3.5f, 3.0f).requiresCorrectToolForDrops().lightLevel(s -> 3));
    public static final DeferredBlock<AuroraOreBlock> DEEPSLATE_AURORA_STAR_ORE = register("deepslate_aurora_star_ore", AuroraOreBlock::new, p -> p
            .mapColor(MapColor.DEEPSLATE).instrument(NoteBlockInstrument.BASEDRUM)
            .strength(5.0f, 3.0f).sound(BlockSoundSets.DEEPSLATE).requiresCorrectToolForDrops().lightLevel(s -> 3));
    public static final DeferredBlock<Block> AURORA_STAR_BLOCK = simple("aurora_star_block", p -> p
            .mapColor(MapColor.COLOR_LIGHT_BLUE).strength(5.0f, 6.0f).sound(BlockSoundSets.AMETHYST_BLOCK)
            .requiresCorrectToolForDrops().lightLevel(s -> 9));

    // ---- Lucky Gifts ---------------------------------------------------------------------------
    public static final DeferredBlock<GiftBlock> RED_GIFT_BLOCK = gift("red_gift_block", MapColor.COLOR_RED, GiftTier.RED);
    public static final DeferredBlock<GiftBlock> GREEN_GIFT_BLOCK = gift("green_gift_block", MapColor.COLOR_GREEN, GiftTier.GREEN);
    public static final DeferredBlock<GiftBlock> BLUE_GIFT_BLOCK = gift("blue_gift_block", MapColor.COLOR_BLUE, GiftTier.BLUE);
    public static final DeferredBlock<GiftBlock> GOLD_GIFT_BLOCK = gift("gold_gift_block", MapColor.GOLD, GiftTier.GOLD);

    // ---- Candy Cane & Gingerbread Canyon -------------------------------------------------------
    public static final DeferredBlock<RotatedPillarBlock> PEPPERMINT_LOG = register("peppermint_log",
            RotatedPillarBlock::new, p -> p.mapColor(MapColor.COLOR_RED).strength(2.0f).sound(BlockSoundSets.CHERRY_WOOD).ignitedByLava());
    public static final DeferredBlock<RotatedPillarBlock> STRIPPED_PEPPERMINT_LOG = register("stripped_peppermint_log",
            RotatedPillarBlock::new, p -> p.mapColor(MapColor.COLOR_PINK).strength(2.0f).sound(BlockSoundSets.CHERRY_WOOD).ignitedByLava());
    public static final DeferredBlock<Block> PEPPERMINT_PLANKS = simple("peppermint_planks", p -> p
            .mapColor(MapColor.COLOR_PINK).strength(2.0f, 3.0f).sound(BlockSoundSets.CHERRY_WOOD).ignitedByLava());
    public static final DeferredBlock<DecorLeavesBlock> PEPPERMINT_LEAVES = leaves("peppermint_leaves", MapColor.COLOR_PINK, 0, false);
    public static final DeferredBlock<Block> CANDY_CANE_BLOCK = simple("candy_cane_block", p -> p
            .mapColor(MapColor.COLOR_RED).strength(1.5f, 3.0f).sound(BlockSoundSets.CALCITE).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> RED_CANDY_BLOCK = simple("red_candy_block", p -> p
            .mapColor(MapColor.COLOR_RED).strength(1.5f, 3.0f).sound(BlockSoundSets.CALCITE).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> WHITE_CANDY_BLOCK = simple("white_candy_block", p -> p
            .mapColor(MapColor.SNOW).strength(1.5f, 3.0f).sound(BlockSoundSets.CALCITE).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> WHITE_ICING_BLOCK = simple("white_icing_block", p -> p
            .mapColor(MapColor.SNOW).strength(0.5f).sound(BlockSoundSets.SNOW));
    public static final DeferredBlock<HalfTransparentBlock> CHERRY_SYRUP_ICE = register("cherry_syrup_ice",
            HalfTransparentBlock::new, p -> p.mapColor(MapColor.COLOR_PINK).strength(0.5f).friction(0.98f)
                    .sound(BlockSoundSets.GLASS).noOcclusion().isRedstoneConductor((s, l, pos) -> false));
    private static final Map<String, MapColor> FLAVOURS = new LinkedHashMap<>();
    static {
        FLAVOURS.put("red", MapColor.COLOR_RED);
        FLAVOURS.put("orange", MapColor.COLOR_ORANGE);
        FLAVOURS.put("yellow", MapColor.COLOR_YELLOW);
        FLAVOURS.put("green", MapColor.COLOR_GREEN);
        FLAVOURS.put("blue", MapColor.COLOR_BLUE);
        FLAVOURS.put("purple", MapColor.COLOR_PURPLE);
        FLAVOURS.put("pink", MapColor.COLOR_PINK);
    }
    /** The seven flavours: as blocks for the giant lollipops, and as small ones that grow like flowers and can be eaten. */
    public static final List<DeferredBlock<LollipopBlock>> LOLLIPOP_SWIRLS = FLAVOURS.entrySet().stream().map(f ->
            register("lollipop_" + f.getKey() + "_swirl", LollipopBlock::new, p -> p.mapColor(f.getValue()).strength(1.0f)
                    .sound(BlockSoundSets.CALCITE).lightLevel(s -> s.getValue(LollipopBlock.LIT) ? 13 : 0))).toList();
    public static final List<DeferredBlock<SmallLollipopBlock>> SMALL_LOLLIPOPS = FLAVOURS.entrySet().stream().map(f ->
            register("small_" + f.getKey() + "_lollipop", SmallLollipopBlock::new, p -> p.mapColor(f.getValue()).noCollision().instabreak()
                    .sound(BlockSoundSets.CANDLE).offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.POPPED)
                    .lightLevel(s -> s.getValue(LollipopBlock.LIT) ? 9 : 0))).toList();
    public static final DeferredBlock<RotatedPillarBlock> CANDY_STICK = register("candy_stick",
            RotatedPillarBlock::new, p -> p.mapColor(MapColor.SNOW).strength(1.0f).sound(BlockSoundSets.CALCITE));
    public static final DeferredBlock<FrostPlantBlock> CANDY_CANE_SPROUT = plant("candy_cane_sprout", MapColor.COLOR_RED, 0, 10, 14);
    public static final DeferredBlock<FrostPlantBlock> PEPPERMINT_TOADSTOOL = plant("peppermint_toadstool", MapColor.COLOR_RED, 3, 10, 9);
    public static final DeferredBlock<FrostPlantBlock> FROSTED_FERN = plant("frosted_fern", MapColor.SNOW, 0, 12, 13);
    public static final DeferredBlock<Block> ICING_SNOW = simple("icing_snow", p -> p
            .mapColor(MapColor.SNOW).strength(0.4f).sound(BlockSoundSets.SNOW));
    public static final DeferredBlock<Block> GINGERBREAD_STONE = simple("gingerbread_stone", p -> p
            .mapColor(MapColor.COLOR_BROWN).strength(1.25f, 4.0f).sound(BlockSoundSets.PACKED_MUD).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> GINGERBREAD_BRICKS = simple("gingerbread_bricks", p -> p
            .mapColor(MapColor.COLOR_BROWN).strength(1.5f, 6.0f).sound(BlockSoundSets.MUD_BRICKS).requiresCorrectToolForDrops());

    // ---- Gingerbread & Hot Cocoa Canyon --------------------------------------------------------
    public static final DeferredBlock<RotatedPillarBlock> WAFER_BLOCK = register("wafer_block",
            RotatedPillarBlock::new, p -> p.mapColor(MapColor.COLOR_ORANGE).strength(0.8f).sound(BlockSoundSets.PACKED_MUD));
    public static final DeferredBlock<Block> CHOCOLATE_BRICKS = simple("chocolate_bricks", p -> p
            .mapColor(MapColor.TERRACOTTA_BROWN).strength(1.5f, 6.0f).sound(BlockSoundSets.MUD_BRICKS).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> CRACKED_CHOCOLATE_BRICKS = simple("cracked_chocolate_bricks", p -> p
            .mapColor(MapColor.TERRACOTTA_BROWN).strength(1.5f, 6.0f).sound(BlockSoundSets.MUD_BRICKS).requiresCorrectToolForDrops());
    public static final DeferredBlock<HangingDecorBlock> ICING_DRIP = register("icing_drip",
            p -> new HangingDecorBlock(p, 8, 12), p -> p.mapColor(MapColor.SNOW).strength(0.1f).noCollision()
                    .sound(BlockSoundSets.SNOW).pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<Block> RED_GUMDROP_BLOCK = gumdrop("red_gumdrop_block", MapColor.COLOR_RED);
    public static final DeferredBlock<Block> LIME_GUMDROP_BLOCK = gumdrop("lime_gumdrop_block", MapColor.COLOR_LIGHT_GREEN);
    public static final DeferredBlock<Block> PURPLE_GUMDROP_BLOCK = gumdrop("purple_gumdrop_block", MapColor.COLOR_PURPLE);
    public static final DeferredBlock<Block> YELLOW_GUMDROP_BLOCK = gumdrop("yellow_gumdrop_block", MapColor.COLOR_YELLOW);
    /** The fluid block for Hot Cocoa (no item; the bucket is in ModItems). */
    public static final DeferredBlock<HotCocoaBlock> HOT_COCOA = BLOCKS.registerBlock("hot_cocoa",
            p -> new HotCocoaBlock(ModFluids.HOT_COCOA.get(), p),
            p -> p.mapColor(MapColor.COLOR_BROWN).replaceable().noCollision().strength(100.0f).pushReaction(PushReaction.POPPED)
                    .noLootTable().liquid().lightLevel(s -> 3));

    // ---- Shattered Ornament Peaks --------------------------------------------------------------
    public static final DeferredBlock<Block> GOLD_VEINED_ICE = simple("gold_veined_ice", p -> p
            .mapColor(MapColor.ICE).strength(0.6f).friction(0.98f).sound(BlockSoundSets.GLASS));
    public static final DeferredBlock<TransparentBlock> RED_ORNAMENT_GLASS = ornamentGlass("red_ornament_glass", MapColor.COLOR_RED);
    public static final DeferredBlock<TransparentBlock> GREEN_ORNAMENT_GLASS = ornamentGlass("green_ornament_glass", MapColor.COLOR_GREEN);
    public static final DeferredBlock<TransparentBlock> BLUE_ORNAMENT_GLASS = ornamentGlass("blue_ornament_glass", MapColor.COLOR_BLUE);
    public static final DeferredBlock<TransparentBlock> GOLD_ORNAMENT_GLASS = ornamentGlass("gold_ornament_glass", MapColor.GOLD);
    public static final DeferredBlock<TransparentBlock> ORANGE_ORNAMENT_GLASS = ornamentGlass("orange_ornament_glass", MapColor.COLOR_ORANGE);
    public static final DeferredBlock<TransparentBlock> LIGHT_BLUE_ORNAMENT_GLASS = ornamentGlass("light_blue_ornament_glass", MapColor.COLOR_LIGHT_BLUE);
    public static final DeferredBlock<TransparentBlock> PURPLE_ORNAMENT_GLASS = ornamentGlass("purple_ornament_glass", MapColor.COLOR_PURPLE);
    public static final DeferredBlock<TransparentBlock> PINK_ORNAMENT_GLASS = ornamentGlass("pink_ornament_glass", MapColor.COLOR_PINK);
    public static final DeferredBlock<TransparentBlock> WHITE_ORNAMENT_GLASS = ornamentGlass("white_ornament_glass", MapColor.SNOW);
    public static final DeferredBlock<Block> ORNAMENT_CAP = simple("ornament_cap", p -> p
            .mapColor(MapColor.METAL).strength(3.0f, 6.0f).sound(BlockSoundSets.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<FrostPlantBlock> CRYSTAL_BERRY_BUSH = plant("crystal_berry_bush", MapColor.COLOR_CYAN, 7, 14, 12);
    public static final DeferredBlock<Block> RUBY_SOLSTICE_CRYSTAL_BLOCK = crystal("ruby_solstice_crystal_block", MapColor.COLOR_RED);
    public static final DeferredBlock<Block> EMERALD_SOLSTICE_CRYSTAL_BLOCK = crystal("emerald_solstice_crystal_block", MapColor.EMERALD);
    public static final DeferredBlock<Block> ICE_SOLSTICE_CRYSTAL_BLOCK = crystal("ice_solstice_crystal_block", MapColor.DIAMOND);
    public static final DeferredBlock<Block> GOLD_SOLSTICE_CRYSTAL_BLOCK = crystal("gold_solstice_crystal_block", MapColor.GOLD);
    public static final DeferredBlock<AmethystClusterBlock> RUBY_CRYSTAL_CLUSTER = cluster("ruby_crystal_cluster", MapColor.COLOR_RED);
    public static final DeferredBlock<AmethystClusterBlock> EMERALD_CRYSTAL_CLUSTER = cluster("emerald_crystal_cluster", MapColor.EMERALD);
    public static final DeferredBlock<AmethystClusterBlock> ICE_CRYSTAL_CLUSTER = cluster("ice_crystal_cluster", MapColor.DIAMOND);
    public static final DeferredBlock<AmethystClusterBlock> GOLD_CRYSTAL_CLUSTER = cluster("gold_crystal_cluster", MapColor.GOLD);

    // ---- Clockwork Frostwood Gorge -------------------------------------------------------------
    public static final DeferredBlock<Block> BRASS_BLOCK = simple("brass_block", p -> p
            .mapColor(MapColor.GOLD).strength(3.0f, 6.0f).sound(BlockSoundSets.COPPER).requiresCorrectToolForDrops());
    /** What cogwheels are built of. A broken block falls into scrap. */
    public static final DeferredBlock<ClockworkBlock> CLOCKWORK_BLOCK = register("clockwork_block", ClockworkBlock::new, p -> p
            .mapColor(MapColor.COLOR_ORANGE).strength(3.0f, 6.0f).sound(BlockSoundSets.COPPER).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> WEATHERED_CLOCKWORK_BLOCK = simple("weathered_clockwork_block", p -> p
            .mapColor(MapColor.TERRACOTTA_LIGHT_GREEN).strength(3.0f, 6.0f).sound(BlockSoundSets.COPPER).requiresCorrectToolForDrops());
    public static final DeferredBlock<BrassPipeBlock> BRASS_PIPE = register("brass_pipe",
            BrassPipeBlock::new, p -> p.noOcclusion().mapColor(MapColor.COLOR_ORANGE).strength(3.0f, 6.0f).sound(BlockSoundSets.COPPER).requiresCorrectToolForDrops());
    public static final DeferredBlock<SteamVentBlock> STEAM_VENT = register("steam_vent", SteamVentBlock::new, p -> p
            .noOcclusion().mapColor(MapColor.COLOR_ORANGE).strength(3.0f, 6.0f).sound(BlockSoundSets.COPPER).requiresCorrectToolForDrops());
    public static final DeferredBlock<DecorLeavesBlock> FAIRY_LIGHT_SPRUCE_LEAVES = leaves("fairy_light_spruce_leaves", MapColor.PLANT, 10, true);

    // ---- Starlight Tinsel Canopy ---------------------------------------------------------------
    public static final DeferredBlock<HangingDecorBlock> GOLD_TINSEL_VINE = tinsel("gold_tinsel_vine", MapColor.GOLD);
    public static final DeferredBlock<HangingDecorBlock> SILVER_TINSEL_VINE = tinsel("silver_tinsel_vine", MapColor.METAL);
    public static final DeferredBlock<HangingDecorBlock> STARLIGHT_LANTERN_FRUIT = register("starlight_lantern_fruit",
            p -> new HangingDecorBlock(p, 8, 10), p -> p.mapColor(MapColor.COLOR_YELLOW).strength(0.2f).noCollision()
                    .sound(BlockSoundSets.SHROOMLIGHT).lightLevel(s -> 14).pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<FrostPlantBlock> FROST_POINSETTIA = plant("frost_poinsettia", MapColor.COLOR_RED, 0, 10, 10);

    // ---- Midnight Astral Snowfield -------------------------------------------------------------
    public static final DeferredBlock<Block> INDIGO_SNOW_BLOCK = simple("indigo_snow_block", p -> p
            .mapColor(MapColor.COLOR_BLUE).strength(0.2f).sound(BlockSoundSets.SNOW));
    public static final DeferredBlock<HalfTransparentBlock> MIRROR_ICE = register("mirror_ice",
            HalfTransparentBlock::new, p -> p.mapColor(MapColor.COLOR_BLUE).strength(0.5f).friction(0.989f)
                    .sound(BlockSoundSets.GLASS).noOcclusion().isRedstoneConductor((s, l, pos) -> false));
    public static final DeferredBlock<TransparentBlock> PRISM_CRYSTAL_BLOCK = register("prism_crystal_block",
            TransparentBlock::new, p -> p.mapColor(MapColor.COLOR_MAGENTA).strength(1.5f).sound(BlockSoundSets.AMETHYST_BLOCK)
                    .lightLevel(s -> 8).noOcclusion().isRedstoneConductor((s, l, pos) -> false));
    public static final DeferredBlock<Block> RUNIC_DEEPSLATE = simple("runic_deepslate", p -> p
            .mapColor(MapColor.DEEPSLATE).strength(3.5f, 6.0f).sound(BlockSoundSets.DEEPSLATE).requiresCorrectToolForDrops().lightLevel(s -> 7));
    public static final DeferredBlock<dev.frostbound.block.FloatingLanternBlock> STAR_LANTERN = register("star_lantern",
            dev.frostbound.block.FloatingLanternBlock::new, p -> p.mapColor(MapColor.COLOR_YELLOW).forceSolidOn().strength(1.5f)
                    .sound(BlockSoundSets.LANTERN).lightLevel(s -> 15).noOcclusion().pushReaction(PushReaction.POPPED));

    // ---- Frozen Toybox Valley ------------------------------------------------------------------
    public static final DeferredBlock<Block> TOY_BLOCK_A = toy("toy_block_a", MapColor.COLOR_RED);
    public static final DeferredBlock<Block> TOY_BLOCK_B = toy("toy_block_b", MapColor.COLOR_BLUE);
    public static final DeferredBlock<Block> TOY_BLOCK_C = toy("toy_block_c", MapColor.GOLD);
    public static final DeferredBlock<Block> TOY_BLOCK_D = toy("toy_block_d", MapColor.COLOR_GREEN);
    /** The pieces of the giant ones; the valley is the only place that has them. */
    public static final DeferredBlock<GiantToyBlock> GIANT_TOY_BLOCK = BLOCKS.registerBlock("giant_toy_block", GiantToyBlock::new,
            p -> p.mapColor(MapColor.WOOD).strength(2.0f, 3.0f).sound(BlockSoundSets.WOOD).ignitedByLava());
    public static final DeferredBlock<Block> RED_TOY_PLANKS = toy("red_toy_planks", MapColor.COLOR_RED);
    public static final DeferredBlock<Block> BLUE_TOY_PLANKS = toy("blue_toy_planks", MapColor.COLOR_BLUE);
    public static final DeferredBlock<Block> YELLOW_TOY_PLANKS = toy("yellow_toy_planks", MapColor.COLOR_YELLOW);
    public static final DeferredBlock<Block> CREAM_TOY_PLANKS = toy("cream_toy_planks", MapColor.SAND);

    // ---- Gift Tundra ---------------------------------------------------------------------------
    public static final DeferredBlock<DecorLeavesBlock> HOLLY_BUSH = bush("holly_bush", MapColor.COLOR_GREEN, 0);
    public static final DeferredBlock<DecorLeavesBlock> ORNAMENT_SPRUCE_LEAVES = leaves("ornament_spruce_leaves", MapColor.PLANT, 6, true);

    // ---- Aurora Glacier ------------------------------------------------------------------------
    public static final DeferredBlock<LanternBlock> ICE_LANTERN = lantern("ice_lantern", MapColor.ICE);

    // ---- Lights for the eaves ------------------------------------------------------------------
    public static final DeferredBlock<StringLightsBlock> STRING_LIGHTS = lights("string_lights", MapColor.SAND);
    public static final DeferredBlock<StringLightsBlock> COLORED_STRING_LIGHTS = lights("colored_string_lights", MapColor.COLOR_RED);

    // ---- Solstice Crystal Caverns --------------------------------------------------------------
    public static final DeferredBlock<Block> AURORA_MOSS_BLOCK = simple("aurora_moss_block", p -> p
            .mapColor(MapColor.COLOR_CYAN).strength(0.1f).sound(BlockSoundSets.MOSS).lightLevel(s -> 6));
    public static final DeferredBlock<CarpetBlock> AURORA_MOSS_CARPET = register("aurora_moss_carpet",
            CarpetBlock::new, p -> p.mapColor(MapColor.COLOR_CYAN).strength(0.1f).sound(BlockSoundSets.MOSS_CARPET).lightLevel(s -> 4));
    public static final DeferredBlock<Block> CRYO_GLOWSTONE = simple("cryo_glowstone", p -> p
            .mapColor(MapColor.COLOR_LIGHT_BLUE).strength(0.3f).sound(BlockSoundSets.GLASS).lightLevel(s -> 15));

    // ---- Santa's Cloud Realm -------------------------------------------------------------------
    public static final DeferredBlock<Block> CLOUD_BLOCK = simple("cloud_block", p -> p
            .mapColor(MapColor.SNOW).strength(0.3f).sound(BlockSoundSets.WOOL));

    // -------------------------------------------------------------------------------------------
    private static DeferredBlock<GiftBlock> gift(String name, MapColor color, GiftTier tier) {
        return register(name, p -> new GiftBlock(p, tier), p -> p.mapColor(color).strength(0.8f).sound(BlockSoundSets.WOOL).ignitedByLava());
    }

    private static DeferredBlock<Block> gumdrop(String name, MapColor color) {
        return simple(name, p -> p.mapColor(color).strength(0.6f).sound(BlockSoundSets.HONEY_BLOCK).lightLevel(s -> 4));
    }

    private static DeferredBlock<Block> crystal(String name, MapColor color) {
        return simple(name, p -> p.mapColor(color).strength(1.5f).sound(BlockSoundSets.AMETHYST_BLOCK)
                .requiresCorrectToolForDrops().lightLevel(s -> 14));
    }

    private static DeferredBlock<AmethystClusterBlock> cluster(String name, MapColor color) {
        return register(name, p -> new AmethystClusterBlock(7.0f, 3.0f, p), p -> p.mapColor(color).forceSolidOn().noOcclusion()
                .sound(BlockSoundSets.AMETHYST_CLUSTER).strength(1.5f).lightLevel(s -> 12).pushReaction(PushReaction.POPPED));
    }

    private static DeferredBlock<TransparentBlock> ornamentGlass(String name, MapColor color) {
        return register(name, TransparentBlock::new, p -> p.mapColor(color).strength(0.4f).sound(BlockSoundSets.GLASS)
                .noOcclusion().lightLevel(s -> 6).isRedstoneConductor((s, l, pos) -> false)
                .isSuffocating((s, l, pos) -> false));
    }

    public static DeferredBlock<FrostPlantBlock> plant(String name, MapColor color, int light, double width, double height) {
        return register(name, p -> new FrostPlantBlock(p, width, height), p -> p.mapColor(color).noCollision().instabreak()
                .sound(BlockSoundSets.GRASS).offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.POPPED)
                .lightLevel(s -> light));
    }

    private static DeferredBlock<HangingDecorBlock> tinsel(String name, MapColor color) {
        return register(name, p -> new HangingDecorBlock(p, 14, 16), p -> p.mapColor(color).noCollision().strength(0.2f)
                .sound(BlockSoundSets.VINE).lightLevel(s -> 4).pushReaction(PushReaction.POPPED));
    }

    public static DeferredBlock<DecorLeavesBlock> leaves(String name, MapColor color, int light, boolean twinkles) {
        return foliage(name, color, light, p -> new DecorLeavesBlock(p, twinkles, false));
    }

    /** A hedge: no trunk holds it, so none can be felled under it. */
    public static DeferredBlock<DecorLeavesBlock> bush(String name, MapColor color, int light) {
        return foliage(name, color, light, p -> new DecorLeavesBlock(p, false, true));
    }

    private static DeferredBlock<DecorLeavesBlock> foliage(String name, MapColor color, int light, Function<BlockBehaviour.Properties, DecorLeavesBlock> factory) {
        return register(name, factory, p -> p.mapColor(color).strength(0.2f)
                .sound(BlockSoundSets.CHERRY_LEAVES).noOcclusion().lightLevel(s -> light)
                .isSuffocating((s, l, pos) -> false).isRedstoneConductor((s, l, pos) -> false)
                .pushReaction(PushReaction.POPPED).ignitedByLava());
    }

    private static DeferredBlock<StringLightsBlock> lights(String name, MapColor color) {
        return register(name, StringLightsBlock::new, p -> p.mapColor(color).noCollision().instabreak().sound(BlockSoundSets.CHAIN)
                .lightLevel(s -> 9).pushReaction(PushReaction.POPPED));
    }

    public static final DeferredBlock<dev.frostbound.block.PorcelainAngelBlock> PORCELAIN_ANGEL = register("porcelain_angel", dev.frostbound.block.PorcelainAngelBlock::new,
        p -> p.mapColor(MapColor.TERRACOTTA_WHITE).strength(0.3f).sound(BlockSoundSets.DECORATED_POT).noOcclusion().pushReaction(PushReaction.POPPED));

    public static final DeferredBlock<dev.frostbound.block.WallDecorBlock> EVERGREEN_WREATH = hung("evergreen_wreath", MapColor.PLANT, BlockSoundSets.CHERRY_LEAVES, 1, 0, 15, 15, 3);
    public static final DeferredBlock<dev.frostbound.block.StockingBlock> RED_STOCKING = stocking("red_stocking", MapColor.COLOR_RED);
    public static final DeferredBlock<dev.frostbound.block.StockingBlock> GREEN_STOCKING = stocking("green_stocking", MapColor.COLOR_GREEN);

    private static DeferredBlock<dev.frostbound.block.StockingBlock> stocking(String name, MapColor color) {
        return register(name, p -> new dev.frostbound.block.StockingBlock(p, 4, 1, 14, 16, 3), p -> p.mapColor(color).noCollision().noOcclusion().instabreak().ignitedByLava().sound(BlockSoundSets.WOOL).pushReaction(PushReaction.POPPED));
    }

    private static DeferredBlock<dev.frostbound.block.WallDecorBlock> hung(String name, MapColor color, net.minecraft.resources.ResourceKey<net.minecraft.world.level.block.sounds.BlockSoundSet> sound, int x0, int y0, int x1, int y1, int out) {
        return register(name, p -> new dev.frostbound.block.WallDecorBlock(p, x0, y0, x1, y1, out), p -> p.mapColor(color).noCollision().noOcclusion().instabreak().ignitedByLava().sound(sound).pushReaction(PushReaction.POPPED));
    }

    public static DeferredBlock<LanternBlock> lantern(String name, MapColor color) {
        return register(name, LanternBlock::new, p -> p.mapColor(color).forceSolidOn().strength(3.5f)
                .sound(BlockSoundSets.LANTERN).lightLevel(s -> 15).noOcclusion().pushReaction(PushReaction.POPPED));
    }

    private static DeferredBlock<Block> toy(String name, MapColor color) {
        return simple(name, p -> p.mapColor(color).strength(2.0f, 3.0f).sound(BlockSoundSets.WOOD).ignitedByLava());
    }

    public static DeferredBlock<Block> simple(String name, UnaryOperator<BlockBehaviour.Properties> props) {
        return register(name, Block::new, props);
    }

    public static <T extends Block> DeferredBlock<T> register(String name, Function<BlockBehaviour.Properties, T> factory,
                                                               UnaryOperator<BlockBehaviour.Properties> props) {
        DeferredBlock<T> block = BLOCKS.registerBlock(name, factory, props);
        WITH_ITEMS.add(block);
        return block;
    }

    private ModBlocks() {}
}
