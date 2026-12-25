package dev.frostbound.camp;

import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModItems;
import dev.frostbound.tale.HangingNetBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The camps of the Frost Legion out in the country. {@link dev.frostbound.tale.world.LegionCamps} builds them. */
public final class CampModule {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Frostbound.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Frostbound.MODID);
    private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, Frostbound.MODID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, Frostbound.MODID);

    public static final DeferredBlock<Block> HIDE = BLOCKS.registerSimpleBlock("rimed_hide", CampModule::pelt);
    public static final DeferredBlock<StairBlock> HIDE_STAIRS = BLOCKS.registerBlock("rimed_hide_stairs", p -> new StairBlock(HIDE.get().defaultBlockState(), p), CampModule::pelt);
    public static final DeferredBlock<SlabBlock> HIDE_SLAB = BLOCKS.registerBlock("rimed_hide_slab", SlabBlock::new, CampModule::pelt);
    /** A pelt on a frame. Hangs like a net, but nobody climbs it. */
    public static final DeferredBlock<HangingNetBlock> HANGING_HIDE = BLOCKS.registerBlock("hanging_hide", p -> new HangingNetBlock(p) {
        @Override public boolean isLadder(BlockState state, LevelReader level, BlockPos pos, LivingEntity entity) { return false; }
    }, p -> pelt(p).noCollision().noOcclusion().pushReaction(PushReaction.POPPED));

    static final DeferredHolder<StructureType<?>, StructureType<CampStructure>> CAMP = TYPES.register("legion_camp", () -> () -> CampStructure.CODEC);
    static final DeferredHolder<StructurePieceType, StructurePieceType> LOT = PIECES.register("legion_camp_lot", () -> CampPiece::new);

    private static BlockBehaviour.Properties pelt(BlockBehaviour.Properties p) {
        return p.mapColor(MapColor.COLOR_BROWN).strength(0.8F).sound(BlockSoundSets.WOOL).ignitedByLava();
    }

    public static void init(IEventBus modBus) {
        for (var block : java.util.List.of(HIDE, HIDE_STAIRS, HIDE_SLAB, HANGING_HIDE)) ModItems.CREATIVE_ORDER.add(ITEMS.registerSimpleBlockItem(block));
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        TYPES.register(modBus);
        PIECES.register(modBus);
    }

    private CampModule() {}
}
