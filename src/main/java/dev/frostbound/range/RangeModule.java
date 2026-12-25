package dev.frostbound.range;

import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The archery range of Almond Gulch: a bell, figures on hinges, and what there is to win. */
public final class RangeModule {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Frostbound.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Frostbound.MODID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Frostbound.MODID);
    private static final DeferredRegister.Entities MOBS = DeferredRegister.createEntities(Frostbound.MODID);

    public static final DeferredBlock<RangeTargetBlock> TARGET = BLOCKS.registerBlock("range_target", RangeTargetBlock::new,
            p -> p.mapColor(MapColor.WOOD).strength(1, 3).sound(BlockSoundSets.WOOD).noOcclusion().pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<RangeBellBlock> BELL = BLOCKS.registerBlock("range_bell", RangeBellBlock::new, p -> p.mapColor(MapColor.GOLD).strength(2, 6).sound(BlockSoundSets.METAL).noOcclusion());
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RangeBellBlockEntity>> BELL_ENTITY = ENTITIES.register("range_bell", () -> new BlockEntityType<>(RangeBellBlockEntity::new, BELL.get()));

    public static final DeferredItem<CandyCaneArrowItem> CANDY_CANE_ARROW = ITEMS.registerItem("candy_cane_arrow", CandyCaneArrowItem::new);
    public static final DeferredItem<LongbowItem> LONGBOW = ITEMS.registerItem("gulch_longbow", LongbowItem::new, p -> p.durability(720).enchantable(12).rarity(Rarity.RARE).repairable(net.minecraft.tags.ItemTags.PLANKS));
    public static final DeferredHolder<EntityType<?>, EntityType<CandyCaneArrow>> CANDY_CANE_ARROW_ENTITY = MOBS.registerEntityType("candy_cane_arrow",
            CandyCaneArrow::new, MobCategory.MISC, b -> b.noLootTable().sized(0.5F, 0.5F).eyeHeight(0.13F).clientTrackingRange(4).updateInterval(20));

    public static void init(IEventBus modBus) {
        ModItems.CREATIVE_ORDER.add(ITEMS.registerSimpleBlockItem(BELL));
        ModItems.CREATIVE_ORDER.add(ITEMS.registerSimpleBlockItem(TARGET));
        ModItems.CREATIVE_ORDER.add(LONGBOW);
        ModItems.CREATIVE_ORDER.add(CANDY_CANE_ARROW);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        MOBS.register(modBus);
        RangeTests.init(modBus);
    }

    private RangeModule() {}
}
