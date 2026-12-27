package dev.frostbound.outpost;

import dev.frostbound.Frostbound;
import dev.frostbound.network.MusicCue;
import dev.frostbound.registry.ModItems;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.MapDecorations;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class OutpostModule {
    static final String ID = "frost_raider_outpost";
    private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, Frostbound.MODID);
    private static final DeferredRegister<StructurePieceType> PARTS = DeferredRegister.create(Registries.STRUCTURE_PIECE, Frostbound.MODID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Frostbound.MODID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Frostbound.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Frostbound.MODID);
    private static final DeferredRegister<MapDecorationType> DECORATIONS = DeferredRegister.create(Registries.MAP_DECORATION_TYPE, Frostbound.MODID);
    static final Supplier<StructureType<OutpostStructure>> STRUCTURE = TYPES.register(ID, () -> () -> OutpostStructure.CODEC);
    static final Supplier<StructurePieceType> PART = PARTS.register("outpost_part", () -> OutpostStructure.Part::new);
    static final Supplier<StructurePieceType> CASTLE = PARTS.register("outpost_castle", () -> CastlePiece::new);
    static final Supplier<StructurePieceType> COVER = PARTS.register("outpost_cover", () -> CoverPiece::new);

    static final DeferredBlock<VaultBlock> VAULT = BLOCKS.registerBlock("outpost_vault_chest", VaultBlock::new,
            p -> p.strength(5, 3600000).noOcclusion().pushReaction(PushReaction.IMMOVEABLE).sound(BlockSoundSets.METAL).noLootTable());
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VaultEntity>> VAULT_ENTITY = ENTITIES.register("outpost_vault_chest",
            () -> new BlockEntityType<>(VaultEntity::new, VAULT.get()));
    static final DeferredBlock<Block> WALL = BLOCKS.registerSimpleBlock("cracked_glacial_wall",
            p -> p.strength(2, 3).requiresCorrectToolForDrops().sound(BlockSoundSets.GLASS));
    static final DeferredBlock<SentryBlock> SENTRY = BLOCKS.registerBlock("outpost_sentry", SentryBlock::new,
            p -> p.noCollision().noLootTable().replaceable().noOcclusion());
    static final DeferredBlock<SquallBlock> SQUALL = BLOCKS.registerBlock("squall_emitter", SquallBlock::new,
            p -> p.noCollision().noLootTable().noOcclusion().strength(-1, 3600000));
    static final DeferredBlock<FixtureBlock> DART = fixture("ice_dart_trap");
    static final DeferredBlock<FixtureBlock> SPIKE = fixture("frost_spike_trap");
    static final DeferredBlock<BallistaBlock> BALLISTA = BLOCKS.registerBlock("ice_ballista", BallistaBlock::new,
            p -> p.strength(2.5F).noOcclusion().sound(BlockSoundSets.METAL));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BallistaEntity>> BALLISTA_ENTITY = ENTITIES.register("ice_ballista",
            () -> new BlockEntityType<>(BallistaEntity::new, BALLISTA.get()));
    static final DeferredBlock<FixtureBlock> BANNER = fixture("war_banner");
    static final DeferredBlock<RackBlock> RACK = BLOCKS.registerBlock("weapon_rack", RackBlock::new,
            p -> p.strength(2).noOcclusion().sound(BlockSoundSets.WOOD));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RackEntity>> RACK_ENTITY = ENTITIES.register("weapon_rack",
            () -> new BlockEntityType<>(RackEntity::new, RACK.get()));
    static final DeferredBlock<FixtureBlock> PEDESTAL = BLOCKS.registerBlock("vault_key_pedestal", FixtureBlock::new,
            p -> p.noOcclusion().strength(-1, 3600000).pushReaction(PushReaction.IMMOVEABLE).lightLevel(s -> 8).noLootTable());
    static final DeferredBlock<Block> ICICLE = BLOCKS.registerSimpleBlock("mine_icicle",
            p -> p.strength(0.4F).noCollision().noOcclusion().sound(BlockSoundSets.GLASS).noLootTable());
    static final DeferredItem<Item> KEY = ITEMS.registerSimpleItem("vault_key", p -> p.rarity(Rarity.EPIC)
            .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
            .component(DataComponents.LORE, ItemLore.EMPTY.withLineAdded(Component.translatable("tooltip.frostbound.vault_key"))));

    private static DeferredBlock<FixtureBlock> fixture(String name) {
        return BLOCKS.registerBlock(name, FixtureBlock::new,
                p -> p.strength(2.5F).noOcclusion().sound(BlockSoundSets.METAL));
    }

    public static void init(IEventBus modBus) {
        for (var block : java.util.List.of(WALL, DART, SPIKE, BANNER, RACK, BALLISTA))
            ModItems.CREATIVE_ORDER.add(ITEMS.registerSimpleBlockItem(block));
        ModItems.CREATIVE_ORDER.add(KEY);
        ITEMS.registerItem("frost_raider_explorer_map", MapItem::new,
                p -> p.component(DataComponents.MAP_DECORATIONS, MapDecorations.EMPTY));
        Arsenal.init(ITEMS);
        DECORATIONS.register(ID, () -> new MapDecorationType(Frostbound.id(ID), true, false));
        DECORATIONS.register(modBus);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        TYPES.register(modBus);
        PARTS.register(modBus);
        ENTITIES.register(modBus);
        OutpostTests.init(modBus);
        dev.frostbound.castle.CanvasTests.init(modBus);
    }

    /** True where an outpost stands or will stand. Tall landmarks stay away, or the castle would cut them in half when it clears its approach. */
    public static boolean claims(net.minecraft.world.level.WorldGenLevel level, net.minecraft.core.BlockPos pos) {
        for (var entry : level.getChunk(pos).getAllReferences().entrySet())
            if (entry.getKey() instanceof OutpostStructure && !entry.getValue().isEmpty()) return true;
        return false;
    }

    /** Is this player lost in a labyrinth, or are its raiders after them? Neither, once the vault has been opened. */
    public static MusicCue cue(ServerPlayer player) {
        var level = player.level();
        var found = level.registryAccess().get(ResourceKey.create(Registries.STRUCTURE, Frostbound.id(ID)));
        if (found.isEmpty()) return MusicCue.NONE;
        var structure = found.get().value();
        var here = level.structureManager().getStructureAt(player.blockPosition(), structure);
        if (here != null) {
            if (OutpostTracker.isConquered(level, here.getChunkPos())) return MusicCue.NONE;
            for (var piece : here.getPieces())
                if (piece instanceof CastlePiece castle && player.getY() < castle.floor() - 7) return MusicCue.LABYRINTH;
        }
        for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(40, 24, 40), m -> m.getTarget() instanceof Player)) {
            var home = here != null ? here : level.structureManager().getStructureAt(mob.blockPosition(), structure);
            if (home != null && !OutpostTracker.isConquered(level, home.getChunkPos()) || dev.frostbound.isle.IsleModule.near(level, mob.blockPosition())) return MusicCue.RAID;
        }
        return MusicCue.NONE;
    }

    public static net.minecraft.world.level.block.state.BlockState ballista(net.minecraft.core.Direction look) {
        return BALLISTA.get().defaultBlockState().setValue(FixtureBlock.FACING, look);
    }

    /** One that does not shoot by itself: somebody of the crew has to stand at it. */
    public static void crewedBallista(net.minecraft.world.level.WorldGenLevel level, net.minecraft.core.BlockPos at, net.minecraft.core.Direction look) {
        level.setBlock(at, ballista(look), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        if (level.getBlockEntity(at) instanceof BallistaEntity bow) bow.crewed(true);
        level.scheduleTick(at, BALLISTA.get(), 5);
    }

    /** The cloth of the Legion, for whoever else pitches a tent. */
    public static net.minecraft.world.level.block.state.BlockState warBanner(net.minecraft.core.Direction look) {
        return BANNER.get().defaultBlockState().setValue(FixtureBlock.FACING, look);
    }

    /** A stocked weapon rack. */
    public static void rack(net.minecraft.world.level.ServerLevelAccessor level, net.minecraft.core.BlockPos pos, net.minecraft.core.Direction look) {
        RackBlock.place(level, pos, look, false);
    }

    /** For the terrain map, see {@link OutpostStructure#survey}. */
    public static java.util.List<String> survey(net.minecraft.server.level.ServerLevel level, int reach) { return OutpostStructure.survey(level, reach); }

    /** For the screenshot tool: the middle of the courtyard and the yaw that looks out of the gate, or null for other pieces. */
    public static double[] castleView(net.minecraft.world.level.levelgen.structure.StructurePiece piece) {
        return piece instanceof CastlePiece castle ? castle.view() : null;
    }

    private OutpostModule() {}
}
