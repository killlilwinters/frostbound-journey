package dev.frostbound.citadel;

import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModItems;
import dev.frostbound.works.WorksModule;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Everything that lives and moves in Santa's Workshop Citadel: its machines, its prisoner and the Frost King. */
public final class CitadelModule {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Frostbound.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Frostbound.MODID);
    private static final DeferredRegister.Entities MOBS = DeferredRegister.createEntities(Frostbound.MODID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Frostbound.MODID);

    public static final DeferredBlock<ClockworkGearBlock> GEAR = BLOCKS.registerBlock("clockwork_gear", ClockworkGearBlock::new,
            p -> p.strength(2, 6).noOcclusion().sound(BlockSoundSets.COPPER));
    public static final DeferredBlock<ToyConveyorBlock> CONVEYOR = BLOCKS.registerBlock("toy_conveyor", ToyConveyorBlock::new,
            p -> p.strength(1.5F, 4).noOcclusion().sound(BlockSoundSets.COPPER));
    public static final DeferredBlock<HearthBrazierBlock> BRAZIER = BLOCKS.registerBlock("hearth_brazier", HearthBrazierBlock::new,
            p -> p.strength(3, 1200).noOcclusion().sound(BlockSoundSets.LANTERN).lightLevel(s -> s.getValue(HearthBrazierBlock.LIT) ? 15 : 4));
    public static final DeferredBlock<HalfTransparentBlock> CAGE = BLOCKS.registerBlock("santa_ice_cage", HalfTransparentBlock::new,
            p -> p.strength(-1, 3600000).noOcclusion().noLootTable().lightLevel(s -> 11).pushReaction(PushReaction.IMMOVEABLE)
                    .sound(BlockSoundSets.GLASS).isSuffocating((s, l, pos) -> false).isViewBlocking((s, l, pos, eye) -> false));
    public static final DeferredBlock<WaystoneBellBlock> BELL = BLOCKS.registerBlock("waystone_bell", WaystoneBellBlock::new,
            p -> p.strength(3, 1200).noOcclusion().sound(BlockSoundSets.ANVIL));
    public static final DeferredBlock<TransparentBlock> CANDLELIT_GLASS = BLOCKS.registerBlock("candlelit_glass", TransparentBlock::new,
            p -> p.strength(.4F).sound(BlockSoundSets.GLASS).noOcclusion().lightLevel(s -> 10).isValidSpawn((s, l, pos, type) -> false).isRedstoneConductor((s, l, pos) -> false)
                    .isSuffocating((s, l, pos) -> false).isViewBlocking((s, l, pos, eye) -> false));
    public static final DeferredBlock<HangingLampBlock> CHANDELIER = BLOCKS.registerBlock("solstice_chandelier", HangingLampBlock::new,
            p -> p.strength(1.5F, 4).noOcclusion().sound(BlockSoundSets.LANTERN).lightLevel(s -> 15).pushReaction(PushReaction.POPPED));
    static final DeferredBlock<FrostCrackBlock> FROST_CRACK = BLOCKS.registerBlock("frost_crack", FrostCrackBlock::new,
            p -> p.noCollision().noOcclusion().instabreak().replaceable().noLootTable().lightLevel(s -> 3).sound(BlockSoundSets.GLASS).pushReaction(PushReaction.POPPED));

    // ---- people and powers ----
    public static final DeferredHolder<EntityType<?>, EntityType<FrostKing>> FROST_KING = MOBS.registerEntityType("frost_king", FrostKing::new,
            MobCategory.MONSTER, b -> b.sized(1.7F, 3.5F).eyeHeight(3.0F).fireImmune().notInPeaceful().canSpawnFarFromPlayer().clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<PermafrostPylon>> PYLON = MOBS.registerEntityType("permafrost_pylon", PermafrostPylon::new,
            MobCategory.MISC, b -> b.noLootTable().sized(1.4F, 2.4F).eyeHeight(1.2F).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<IceFissure>> ICE_FISSURE = MOBS.registerEntityType("ice_fissure", IceFissure::new,
            MobCategory.MISC, b -> b.noLootTable().noSave().sized(1.2F, 1.4F).clientTrackingRange(6).updateInterval(20));
    public static final DeferredHolder<EntityType<?>, EntityType<FrostNova>> FROST_NOVA = MOBS.registerEntityType("frost_nova", FrostNova::new,
            MobCategory.MISC, b -> b.noLootTable().noSave().sized(1.0F, 1.0F).clientTrackingRange(6).updateInterval(20));
    public static final DeferredHolder<EntityType<?>, EntityType<SantaClaus>> SANTA = MOBS.registerEntityType("santa_claus", SantaClaus::new,
            MobCategory.MISC, b -> b.noLootTable().fireImmune().sized(0.8F, 2.1F).eyeHeight(1.8F).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<WorkshopElf>> ELF = MOBS.registerEntityType("workshop_elf", WorkshopElf::new,
            MobCategory.MISC, b -> b.sized(0.5F, 1.25F).eyeHeight(0.95F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<SolsticeStar>> SOLSTICE_STAR = MOBS.registerEntityType("solstice_star", SolsticeStar::new,
            MobCategory.MISC, b -> b.noLootTable().sized(0.4F, 0.4F).clientTrackingRange(6).updateInterval(4));

    public static final DeferredItem<SolsticeScepterItem> SCEPTER = ITEMS.registerItem("solstice_scepter", SolsticeScepterItem::new,
            p -> p.sword(ToolMaterial.NETHERITE, 4.0F, -2.6F).repairable(ModItems.AURORA_STAR_INGOT.get()).fireResistant().rarity(Rarity.EPIC));
    static final DeferredItem<Item> STAR = ITEMS.registerSimpleItem("solstice_star");

    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MachineEntity>> MACHINE = ENTITIES.register("citadel_machine",
            () -> new BlockEntityType<>(MachineEntity::new, GEAR.get(), CONVEYOR.get(), WorksModule.CONVEYOR.get()));

    public static void init(IEventBus modBus) {
        for (var block : java.util.List.of(GEAR, CONVEYOR, BRAZIER, BELL, CANDLELIT_GLASS, CHANDELIER)) ModItems.CREATIVE_ORDER.add(ITEMS.registerSimpleBlockItem(block));
        ModItems.CREATIVE_ORDER.add(SCEPTER);
        for (var mob : java.util.List.of(ELF, SANTA, FROST_KING)) {
            ModItems.CREATIVE_ORDER.add(ITEMS.registerItem(mob.getId().getPath() + "_spawn_egg", SpawnEggItem::new, p -> p.spawns(mob.get())));
        }
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        MOBS.register(modBus);
        CitadelSounds.SOUNDS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(FROST_KING.get(), FrostKing.createAttributes().build());
            event.put(PYLON.get(), PermafrostPylon.createAttributes().build());
            event.put(SANTA.get(), SantaClaus.createAttributes().build());
            event.put(ELF.get(), WorkshopElf.createAttributes().build());
        });
        CitadelKeeper.init(NeoForge.EVENT_BUS);
        Aftermath.init(NeoForge.EVENT_BUS);
        CitadelTests.init(modBus);
    }

    private CitadelModule() {}
}
