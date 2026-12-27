package dev.frostbound.keeper;

import static dev.frostbound.registry.ModBlocks.register;
import static dev.frostbound.registry.ModBlocks.simple;

import dev.frostbound.Frostbound;
import dev.frostbound.block.FrostPlantBlock;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** What the open door between the worlds did to the land round the cathedral, and what holds the seal in it. */
public final class KeeperBlocks {
    /** Black earth, frozen so hard that even the best pickaxe needs half a minute for a few blocks of it: nobody digs their way into the church. */
    public static final DeferredBlock<Block> CURSED_PERMAFROST = simple("cursed_permafrost", p -> p.mapColor(MapColor.COLOR_BLACK).strength(180.0f, 1200.0f).sound(BlockSoundSets.DEEPSLATE)
            .requiresCorrectToolForDrops().pushReaction(PushReaction.IMMOVEABLE));
    public static final DeferredBlock<CreepingFrostBlock> CREEPING_FROST = register("creeping_frost", CreepingFrostBlock::new, p -> p.mapColor(MapColor.ICE).noCollision().noOcclusion()
            .strength(0.4f).sound(BlockSoundSets.GLASS).lightLevel(s -> 5).replaceable().pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<RotatedPillarBlock> ICE_BOUND_LOG = register("ice_bound_log", RotatedPillarBlock::new, p -> p.mapColor(MapColor.ICE).strength(3.0f).friction(0.98f).sound(BlockSoundSets.GLASS));
    public static final DeferredBlock<TransparentBlock> ICE_BOUND_LEAVES = register("ice_bound_leaves", TransparentBlock::new, p -> p.mapColor(MapColor.ICE).strength(0.8f).friction(0.98f).sound(BlockSoundSets.GLASS)
            .noOcclusion().isRedstoneConductor((s, l, pos) -> false).isSuffocating((s, l, pos) -> false));
    /** What the grass has become. It is long dead and stands wherever it froze. */
    public static final DeferredBlock<FrostPlantBlock> RIMED_HUSK = register("rimed_husk", p -> new FrostPlantBlock(p, 12, 13) {
        @Override
        protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            return state.isFaceSturdy(level, pos, Direction.UP);
        }
    }, p -> p.mapColor(MapColor.ICE).noCollision().instabreak().sound(BlockSoundSets.GRASS).offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<IronBarsBlock> RIMED_GLASS_PANE = register("rimed_glass_pane", IronBarsBlock::new, p -> p.strength(0.3f).sound(BlockSoundSets.GLASS).noOcclusion());
    /** A lantern whose flame has frozen. */
    public static final DeferredBlock<LanternBlock> FROZEN_LANTERN = register("frozen_lantern", LanternBlock::new, p -> p.mapColor(MapColor.METAL).forceSolidOn().strength(3.5f).sound(BlockSoundSets.LANTERN).noOcclusion()
            .pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<HeadstoneBlock> WEATHERED_HEADSTONE = register("weathered_headstone", HeadstoneBlock::new, p -> p.mapColor(MapColor.STONE).strength(1.5f, 6.0f).sound(BlockSoundSets.STONE).noOcclusion()
            .requiresCorrectToolForDrops().pushReaction(PushReaction.POPPED));
    /** The dome over the altar. Nothing breaks it but the end of the two chains. */
    public static final DeferredBlock<TransparentBlock> SEAL_ICE = register("seal_ice", TransparentBlock::new, p -> p.mapColor(MapColor.DIAMOND).strength(-1.0f, 3600000.0f).noLootTable().sound(BlockSoundSets.GLASS)
            .noOcclusion().lightLevel(s -> 6).isRedstoneConductor((s, l, pos) -> false).isSuffocating((s, l, pos) -> false).pushReaction(PushReaction.IMMOVEABLE));
    /** The heart of ice that has grown round the bell of a tower and holds one of the chains. */
    public static final DeferredBlock<SpireAnchorBlock> SPIRE_ANCHOR = register("spire_anchor", SpireAnchorBlock::new, p -> p.mapColor(MapColor.DIAMOND).strength(40.0f, 3600000.0f).noLootTable().sound(BlockSoundSets.GLASS)
            .noOcclusion().lightLevel(s -> 12).pushReaction(PushReaction.IMMOVEABLE));
    public static final DeferredBlock<BellRopeBlock> BELL_ROPE = register("bell_rope", BellRopeBlock::new, p -> p.mapColor(MapColor.WOOL).strength(0.4f).sound(BlockSoundSets.WOOL).noOcclusion().noCollision().ignitedByLava()
            .pushReaction(PushReaction.POPPED));
    /** The stone on the altar over which the Spark hovers. */
    public static final DeferredBlock<SparkShrineBlock> SPARK_SHRINE = register("spark_shrine", SparkShrineBlock::new, p -> p.mapColor(MapColor.GOLD).strength(-1.0f, 3600000.0f).noLootTable().sound(BlockSoundSets.DEEPSLATE_BRICKS)
            .noOcclusion().lightLevel(s -> 15).pushReaction(PushReaction.IMMOVEABLE));

    static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Frostbound.MODID);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SpireAnchorBlock.Heart>> ANCHOR = ENTITIES.register("spire_anchor",
            () -> new BlockEntityType<>(SpireAnchorBlock.Heart::new, Set.of(SPIRE_ANCHOR.get())));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SparkShrineBlock.Hold>> SHRINE = ENTITIES.register("spark_shrine",
            () -> new BlockEntityType<>(SparkShrineBlock.Hold::new, Set.of(SPARK_SHRINE.get())));

    public static void load() {}

    private KeeperBlocks() {}
}
