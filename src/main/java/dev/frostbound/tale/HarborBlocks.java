package dev.frostbound.tale;

import static dev.frostbound.registry.ModBlocks.lantern;
import static dev.frostbound.registry.ModBlocks.register;
import static dev.frostbound.registry.ModBlocks.simple;

import dev.frostbound.Frostbound;
import java.util.Set;
import java.util.function.UnaryOperator;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Frozen Lantern Fjord: slate, rigging, and the lights that bring ships home. */
public final class HarborBlocks {
    private static final UnaryOperator<BlockBehaviour.Properties> SLATE = p -> p.mapColor(MapColor.DEEPSLATE).strength(2.0f, 6.0f).sound(BlockSoundSets.DEEPSLATE).requiresCorrectToolForDrops();
    public static final DeferredBlock<Block> FJORD_SLATE = simple("fjord_slate", SLATE);
    public static final DeferredBlock<StairBlock> FJORD_SLATE_STAIRS = register("fjord_slate_stairs", p -> new StairBlock(FJORD_SLATE.get().defaultBlockState(), p), SLATE);
    public static final DeferredBlock<SlabBlock> FJORD_SLATE_SLAB = register("fjord_slate_slab", SlabBlock::new, SLATE);
    public static final DeferredBlock<WallBlock> FJORD_SLATE_WALL = register("fjord_slate_wall", WallBlock::new, p -> SLATE.apply(p).forceSolidOn());
    private static final UnaryOperator<BlockBehaviour.Properties> ROPE = p -> p.mapColor(MapColor.SAND).strength(0.6f).sound(BlockSoundSets.WOOL).noOcclusion().ignitedByLava();
    public static final DeferredBlock<IronBarsBlock> ROPE_NET_BRIDGE = register("rope_net_bridge", IronBarsBlock::new, ROPE);
    public static final DeferredBlock<HangingNetBlock> HANGING_FISHING_NET = register("hanging_fishing_net", HangingNetBlock::new, p -> ROPE.apply(p).noCollision().pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<Block> FROST_RIMED_SAIL = simple("frost_rimed_sail", p -> p.mapColor(MapColor.WOOL).strength(0.8f).sound(BlockSoundSets.WOOL).ignitedByLava());
    public static final DeferredBlock<LanternBlock> HARBOR_STORM_LANTERN = lantern("harbor_storm_lantern", MapColor.GOLD);
    public static final DeferredBlock<LighthouseBlock> LIGHTHOUSE_BEACON_BLOCK = register("lighthouse_beacon_block", LighthouseBlock::new, p -> p
            .mapColor(MapColor.GOLD).strength(2.0f, 6.0f).sound(BlockSoundSets.LANTERN).lightLevel(s -> 15));

    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Frostbound.MODID);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LighthouseBlock.Lens>> LIGHTHOUSE_LENS = ENTITIES.register("lighthouse_lens",
            () -> new BlockEntityType<>(LighthouseBlock.Lens::new, Set.of(LIGHTHOUSE_BEACON_BLOCK.get())));

    public static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
    }

    static void load() {}

    private HarborBlocks() {}
}
