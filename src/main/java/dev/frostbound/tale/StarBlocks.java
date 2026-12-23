package dev.frostbound.tale;

import static dev.frostbound.registry.ModBlocks.lantern;
import static dev.frostbound.registry.ModBlocks.register;
import static dev.frostbound.registry.ModBlocks.simple;

import dev.frostbound.Frostbound;
import java.util.Set;
import java.util.function.UnaryOperator;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Astral Observatory Peaks: the star charts of the plazas, old brass, lenses, copper lamps, and the eyepiece of the great telescopes. */
public final class StarBlocks {
    private static final UnaryOperator<BlockBehaviour.Properties> CHART = p -> p.mapColor(MapColor.LAPIS).strength(1.8f, 6.0f).sound(BlockSoundSets.DEEPSLATE_TILES)
            .requiresCorrectToolForDrops().lightLevel(s -> 7);
    public static final DeferredBlock<StarChartBlock> STAR_CHART_TILE = register("star_chart_tile", StarChartBlock::new, CHART);
    public static final DeferredBlock<Block> GILDED_CONSTELLATION_TILE = simple("gilded_constellation_tile", p -> CHART.apply(p).mapColor(MapColor.GOLD));

    private static final UnaryOperator<BlockBehaviour.Properties> BRASS = p -> p.mapColor(MapColor.GOLD).strength(3.0f, 6.0f).sound(BlockSoundSets.COPPER).requiresCorrectToolForDrops();
    public static final DeferredBlock<Block> WEATHERED_BRASS_BLOCK = simple("weathered_brass_block", BRASS);
    public static final DeferredBlock<StairBlock> WEATHERED_BRASS_STAIRS = register("weathered_brass_stairs", p -> new StairBlock(WEATHERED_BRASS_BLOCK.get().defaultBlockState(), p), BRASS);
    public static final DeferredBlock<SlabBlock> WEATHERED_BRASS_SLAB = register("weathered_brass_slab", SlabBlock::new, BRASS);
    public static final DeferredBlock<TransparentBlock> OBSERVATORY_LENS_GLASS = register("observatory_lens_glass", TransparentBlock::new, p -> p.mapColor(MapColor.DIAMOND)
            .strength(0.6f).sound(BlockSoundSets.GLASS).noOcclusion().lightLevel(s -> 4).isRedstoneConductor((s, l, pos) -> false).isSuffocating((s, l, pos) -> false));
    public static final DeferredBlock<LanternBlock> COPPER_OBSERVATORY_LAMP = lantern("copper_observatory_lamp", MapColor.COLOR_ORANGE);
    public static final DeferredBlock<AmethystClusterBlock> CELESTIAL_STAR_CRYSTAL = register("celestial_star_crystal", p -> new AmethystClusterBlock(9.0f, 3.0f, p), p -> p
            .mapColor(MapColor.GOLD).noOcclusion().strength(1.0f).sound(BlockSoundSets.AMETHYST_CLUSTER).lightLevel(s -> 10).pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<TelescopeBlock> BRASS_TELESCOPE = register("brass_telescope", TelescopeBlock::new, p -> BRASS.apply(p).noOcclusion());

    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Frostbound.MODID);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TelescopeBlock.Sky>> TELESCOPE = ENTITIES.register("brass_telescope",
            () -> new BlockEntityType<>(TelescopeBlock.Sky::new, Set.of(BRASS_TELESCOPE.get())));

    public static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
    }

    static void load() {}

    private StarBlocks() {}
}
