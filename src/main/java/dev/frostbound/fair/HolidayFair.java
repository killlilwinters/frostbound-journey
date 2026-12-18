package dev.frostbound.fair;

import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModItems;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.food.Foods;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class HolidayFair {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Frostbound.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Frostbound.MODID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Frostbound.MODID);

    public static final DeferredBlock<Block> AURORA_SLOT_MACHINE = block("aurora_slot_machine", AuroraSlotMachineBlock::new,
            p -> wood(p).lightLevel(s -> 8));
    public static final DeferredBlock<Block> GALLERY_BELL = block("gallery_bell", GalleryBellBlock::new,
            p -> p.mapColor(MapColor.GOLD).strength(3).sound(BlockSoundSets.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> SNOWBALL_TARGET = block("snowball_target", SnowballTargetBlock::new, HolidayFair::wood);
    public static final DeferredBlock<Block> REINDEER_PLUSHIE = plushie("reindeer_plushie");
    public static final DeferredBlock<Block> SNOWMAN_PLUSHIE = plushie("snowman_plushie");
    public static final DeferredBlock<Block> COCOA_CAULDRON = block("cocoa_cauldron", CocoaCauldronBlock::new,
            p -> p.mapColor(MapColor.METAL).sound(BlockSoundSets.COPPER).strength(2).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> FESTIVE_SNOWMAN = block("festive_snowman",
            p -> new FairBlock(p, Block.box(2, 0, 2, 14, 24, 14)),
            p -> p.mapColor(MapColor.SNOW).sound(BlockSoundSets.SNOW).strength(0.5F));
    public static final DeferredItem<Item> GINGERBREAD =
            ITEMS.registerSimpleItem("gingerbread", p -> p.food(Foods.COOKIE));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AuroraSlotMachineBlockEntity>> SLOT_ENTITY =
            ENTITIES.register("aurora_slot_machine", () -> new BlockEntityType<>(AuroraSlotMachineBlockEntity::new, true, AURORA_SLOT_MACHINE.get()));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GalleryBellBlockEntity>> BELL_ENTITY =
            ENTITIES.register("gallery_bell", () -> new BlockEntityType<>(GalleryBellBlockEntity::new, true, GALLERY_BELL.get()));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SnowballTargetBlock.Target>> TARGET_ENTITY =
            ENTITIES.register("snowball_target", () -> new BlockEntityType<>(SnowballTargetBlock.Target::new, SNOWBALL_TARGET.get()));

    private static Properties wood(Properties p) {
        return p.mapColor(MapColor.WOOD).strength(2).sound(BlockSoundSets.WOOD);
    }

    private static DeferredBlock<Block> plushie(String id) {
        return block(id, p -> new FairBlock(p, Block.box(3, 0, 3, 13, 11, 13)),
                p -> p.mapColor(MapColor.COLOR_RED).sound(BlockSoundSets.WOOL).strength(0.4F));
    }

    private static DeferredBlock<Block> block(String id, Function<Properties, Block> factory, UnaryOperator<Properties> properties) {
        var block = BLOCKS.registerBlock(id, factory, p -> properties.apply(p.noOcclusion().pushReaction(PushReaction.IMMOVEABLE)));
        ModItems.CREATIVE_ORDER.add(ITEMS.registerSimpleBlockItem(block));
        return block;
    }

    public static void init(IEventBus modBus) {
        ModItems.CREATIVE_ORDER.add(GINGERBREAD);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        FairGameTest.register(modBus);
    }

    private HolidayFair() {}
}
