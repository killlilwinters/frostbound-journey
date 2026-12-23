package dev.frostbound.tale;

import static dev.frostbound.registry.ModBlocks.leaves;
import static dev.frostbound.registry.ModBlocks.register;
import static dev.frostbound.registry.ModBlocks.simple;

import dev.frostbound.block.DecorLeavesBlock;
import java.util.function.UnaryOperator;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.registries.DeferredBlock;

/** The Candlelit Waxwood: candles as tall as trees, what runs down them, and what is made of their wax. */
public final class CandleBlocks {
    private static final UnaryOperator<BlockBehaviour.Properties> WAX = p -> p.mapColor(MapColor.SAND).strength(0.6f).sound(BlockSoundSets.CANDLE);
    private static final UnaryOperator<BlockBehaviour.Properties> GOLD = p -> p.mapColor(MapColor.GOLD).strength(0.6f).sound(BlockSoundSets.CANDLE).lightLevel(s -> 5);
    public static final DeferredBlock<RotatedPillarBlock> BEESWAX_PILLAR_BLOCK = register("beeswax_pillar_block", RotatedPillarBlock::new, WAX);
    public static final DeferredBlock<RotatedPillarBlock> CRIMSON_WAX_BLOCK = register("crimson_wax_block", RotatedPillarBlock::new, p -> WAX.apply(p).mapColor(MapColor.COLOR_RED));
    public static final DeferredBlock<Block> GOLDEN_WAX_BLOCK = simple("golden_wax_block", GOLD);
    public static final DeferredBlock<StairBlock> GOLDEN_WAX_STAIRS = register("golden_wax_stairs", p -> new StairBlock(GOLDEN_WAX_BLOCK.get().defaultBlockState(), p), GOLD);
    public static final DeferredBlock<SlabBlock> GOLDEN_WAX_SLAB = register("golden_wax_slab", SlabBlock::new, GOLD);
    public static final DeferredBlock<WaxDripBlock> DRIPPING_WAX_OVERHANG = register("dripping_wax_overhang", WaxDripBlock::new, p -> p
            .mapColor(MapColor.SAND).strength(0.2f).sound(BlockSoundSets.CANDLE).noCollision().noOcclusion().pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<WickFlameBlock> GIANT_WICK_FLAME = register("giant_wick_flame", WickFlameBlock::new, p -> p
            .mapColor(MapColor.FIRE).replaceable().noCollision().instabreak().sound(BlockSoundSets.WOOL).lightLevel(s -> 15).pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<WaxPuddleBlock> MOLTEN_WAX_PUDDLE = register("molten_wax_puddle", WaxPuddleBlock::new, p -> p
            .mapColor(MapColor.GOLD).strength(0.1f).sound(BlockSoundSets.HONEY_BLOCK).lightLevel(s -> 8).pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<TaperCandlesBlock> TAPER_CANDLE_SAPLING = register("taper_candle_sapling", TaperCandlesBlock::new, p -> p
            .mapColor(MapColor.SAND).noCollision().instabreak().sound(BlockSoundSets.CANDLE).lightLevel(s -> 12).pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<VineBlock> HOLLY_VINES = register("holly_vines", VineBlock::new, p -> p
            .mapColor(MapColor.PLANT).replaceable().noCollision().strength(0.2f).sound(BlockSoundSets.VINE).ignitedByLava().pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<DecorLeavesBlock> CRIMSON_FIR_LEAVES = leaves("crimson_fir_leaves", MapColor.COLOR_RED, 0, false);

    public static final DeferredBlock<LanternBlock> STORMPROOF_WAX_LANTERN = dev.frostbound.registry.ModBlocks.lantern("stormproof_wax_lantern", MapColor.GOLD);
    public static final DeferredBlock<HearthCandleBlock> EVERBURNING_HEARTH_CANDLE = register("everburning_hearth_candle", HearthCandleBlock::new, p -> p
            .mapColor(MapColor.SAND).strength(0.5f).sound(BlockSoundSets.CANDLE).noOcclusion().lightLevel(s -> 14).pushReaction(PushReaction.POPPED));
    /** A barrel closed with wax. Neither fire nor blasts open it. */
    public static final DeferredBlock<BarrelBlock> WAX_SEALED_CRATE = register("wax_sealed_crate", BarrelBlock::new, p -> p
            .mapColor(MapColor.WOOD).strength(2.5f, 1200.0f).sound(BlockSoundSets.WOOD));

    public static void init(IEventBus modBus) {
        modBus.addListener(BlockEntityTypeAddBlocksEvent.class, e -> e.modify(BlockEntityTypes.BARREL, WAX_SEALED_CRATE.get()));
    }

    static void load() {}

    private CandleBlocks() {}
}
