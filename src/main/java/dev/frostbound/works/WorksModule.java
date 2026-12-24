package dev.frostbound.works;

import dev.frostbound.Frostbound;
import dev.frostbound.citadel.ToyConveyorBlock;
import dev.frostbound.registry.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/** The machines of the Solstice Confectionery Works, and what its doors are made of. */
public final class WorksModule {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Frostbound.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Frostbound.MODID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Frostbound.MODID);

    /** Hard enough that nobody saves himself the walk through the factory. */
    public static final DeferredBlock<Block> TEMPERED_BRICKS = BLOCKS.registerSimpleBlock("tempered_chocolate_bricks", p -> p.strength(50, 1200).requiresCorrectToolForDrops().sound(BlockSoundSets.DEEPSLATE_BRICKS));
    public static final DeferredBlock<ToyConveyorBlock> CONVEYOR = BLOCKS.registerBlock("sweet_conveyor", ToyConveyorBlock::new, p -> p.strength(1.5F, 4).noOcclusion().sound(BlockSoundSets.COPPER));
    public static final DeferredBlock<PressureValveBlock> VALVE = BLOCKS.registerBlock("pressure_valve", PressureValveBlock::new, p -> p.strength(5, 1200).requiresCorrectToolForDrops().noOcclusion().sound(BlockSoundSets.COPPER));
    public static final DeferredBlock<Block> SHUTTER = BLOCKS.registerSimpleBlock("steam_shutter", p -> p.strength(50, 1200).requiresCorrectToolForDrops().sound(BlockSoundSets.IRON));
    public static final DeferredBlock<Block> VAULT_PLATE = BLOCKS.registerSimpleBlock("vault_plate", p -> p.strength(50, 1200).requiresCorrectToolForDrops().sound(BlockSoundSets.NETHERITE_BLOCK));
    public static final DeferredBlock<Block> VAULT_RIB = BLOCKS.registerSimpleBlock("vault_rib", p -> p.strength(50, 1200).requiresCorrectToolForDrops().sound(BlockSoundSets.NETHERITE_BLOCK));
    /** These three belong to the building. Nobody can take them away, and nobody needs a second one. */
    static final DeferredBlock<VaultLockBlock> LOCK = BLOCKS.registerBlock("vault_lock", VaultLockBlock::new, p -> p.strength(-1, 3600000).noLootTable().pushReaction(PushReaction.IMMOVEABLE).sound(BlockSoundSets.NETHERITE_BLOCK));
    static final DeferredBlock<DispatchLeverBlock> LEVER = BLOCKS.registerBlock("dispatch_lever", DispatchLeverBlock::new, p -> p.strength(-1, 3600000).noLootTable().noOcclusion().pushReaction(PushReaction.IMMOVEABLE).sound(BlockSoundSets.COPPER));
    static final DeferredBlock<TreasuryChestBlock> CHEST = BLOCKS.registerBlock("confectioner_treasury_chest", TreasuryChestBlock::new,
            p -> p.strength(4, 1200).noLootTable().noOcclusion().pushReaction(PushReaction.IMMOVEABLE).lightLevel(s -> 7).sound(BlockSoundSets.METAL));

    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TreasuryEntity>> TREASURY_ENTITY = ENTITIES.register("confectioner_treasury_chest", () -> new BlockEntityType<>(TreasuryEntity::new, CHEST.get()));

    public static void init(IEventBus modBus) {
        for (var block : List.of(TEMPERED_BRICKS, CONVEYOR, VALVE, SHUTTER, VAULT_PLATE, VAULT_RIB)) ModItems.CREATIVE_ORDER.add(ITEMS.registerSimpleBlockItem(block));
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        WorksKeeper.init(NeoForge.EVENT_BUS);
        WorksTests.init(modBus);
    }

    private WorksModule() {}
}
