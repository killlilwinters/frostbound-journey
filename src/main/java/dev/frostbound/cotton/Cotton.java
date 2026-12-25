package dev.frostbound.cotton;

import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.registry.ModItems;
import dev.frostbound.tale.StrandBlock;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jspecify.annotations.Nullable;

/** The Cotton Candy Orchard: spun sugar in three colors, the paper it grows on, the machine that spins it, and the two who live among the trees. Models, loot and tags: tools/assets/cotton_assets.py. */
public final class Cotton {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Frostbound.MODID);
    private static final DeferredRegister.Entities MOBS = DeferredRegister.createEntities(Frostbound.MODID);

    /** All spun sugar by the block, the clouds of the realm among them. */
    public static final TagKey<Item> SUGAR = TagKey.create(Registries.ITEM, Frostbound.id("cotton_candy"));
    /** What a raccoon does anything for. */
    public static final TagKey<Item> TREATS = TagKey.create(Registries.ITEM, Frostbound.id("raccoon_food"));

    // ---- blocks
    public static final Map<Flavor, DeferredBlock<CottonCandyBlock>> CANDY = each("_cotton_candy", (f, p) -> new CottonCandyBlock(f, p), f -> p -> p.mapColor(f.map).strength(0.1F).sound(BlockSoundSets.WOOL));
    public static final Map<Flavor, DeferredBlock<ConeBlock>> CONES = each("_cotton_candy_cone", (f, p) -> new ConeBlock(grower(f), p), f -> p -> p.mapColor(f.map).noCollision().randomTicks().instabreak()
        .sound(BlockSoundSets.WOOL).pushReaction(PushReaction.POPPED));
    public static final Map<Flavor, DeferredBlock<FlossBlock>> FLOSS = each("_floss", (f, p) -> new FlossBlock(p), f -> p -> p.mapColor(f.map).noCollision().replaceable().instabreak().sound(BlockSoundSets.WOOL).pushReaction(PushReaction.POPPED));
    public static final Map<Flavor, DeferredBlock<StrandBlock>> STRANDS = each("_floss_strands", (f, p) -> new StrandBlock(p), f -> p -> p.mapColor(f.map).noCollision().strength(0.1F).sound(BlockSoundSets.WOOL).pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<RotatedPillarBlock> PAPER_STEM = ModBlocks.BLOCKS.registerBlock("paper_stem", RotatedPillarBlock::new, p -> p.mapColor(MapColor.SAND).strength(0.8F).sound(BlockSoundSets.BAMBOO_WOOD).ignitedByLava());
    public static final DeferredBlock<SugarSpinnerBlock> SUGAR_SPINNER = ModBlocks.BLOCKS.registerBlock("sugar_spinner", SugarSpinnerBlock::new, p -> p.mapColor(MapColor.COLOR_ORANGE).strength(2.0F, 6.0F).sound(BlockSoundSets.COPPER)
        .requiresCorrectToolForDrops().noOcclusion().isRedstoneConductor((s, l, pos) -> false));
    /** Nobody carries this home: it is gone before one gets there. */
    public static final DeferredBlock<SpunIceBlock> SPUN_ICE = ModBlocks.BLOCKS.registerBlock("spun_ice", SpunIceBlock::new, p -> p.mapColor(MapColor.ICE).noCollision().strength(1.5F).randomTicks().noLootTable()
        .sound(BlockSoundSets.GLASS).pushReaction(PushReaction.POPPED));

    // ---- items, in the order in which they stand in the creative tab
    private static final Map<Flavor, DeferredItem<? extends Item>> CONE_ITEMS = new EnumMap<>(Flavor.class);
    public static final DeferredItem<Item> RIPS;
    static {
        for (Flavor f : Flavor.values()) item(CANDY.get(f), p -> new SugarItem.Placed(CANDY.get(f).get(), f, p));
        // Light as air, so one is only half a drumstick, but there is always room for one more.
        RIPS = ITEMS.registerItem("cotton_candy_rips", SugarItem.Loose::new, p -> p.food(new FoodProperties.Builder().nutrition(1).saturationModifier(0.1F).alwaysEdible().build(), quick(0.6F)));
        ModItems.CREATIVE_ORDER.add(RIPS);
        for (Flavor f : Flavor.values()) CONE_ITEMS.put(f, item(CONES.get(f), p -> new SugarItem.Placed(CONES.get(f).get(), f, p.food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.1F).alwaysEdible().build(), quick(1.2F)))));
        for (Flavor f : Flavor.values()) item(FLOSS.get(f), p -> new BlockItem(FLOSS.get(f).get(), p));
        for (Flavor f : Flavor.values()) item(STRANDS.get(f), p -> new BlockItem(STRANDS.get(f).get(), p));
        item(PAPER_STEM, p -> new BlockItem(PAPER_STEM.get(), p));
        item(SUGAR_SPINNER, p -> new BlockItem(SUGAR_SPINNER.get(), p));
    }

    // ---- those who live there
    public static final DeferredHolder<EntityType<?>, EntityType<Raccoon>> RACCOON = MOBS.registerEntityType("raccoon", Raccoon::new, MobCategory.CREATURE, b -> b.sized(0.7F, 0.75F).eyeHeight(0.55F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<RimeWeaver>> RIME_WEAVER = MOBS.registerEntityType("rime_weaver", RimeWeaver::new, MobCategory.MONSTER, b -> b.sized(1.3F, 0.95F).eyeHeight(0.6F).notInPeaceful().clientTrackingRange(8));

    private Cotton() {}

    /** Called before the first item is registered. */
    public static void load() {}

    public static void init(IEventBus modBus) {
        for (var mob : List.of(RACCOON, RIME_WEAVER)) ModItems.CREATIVE_ORDER.add(ITEMS.registerItem(mob.getId().getPath() + "_spawn_egg", SpawnEggItem::new, p -> p.spawns(mob.get())));
        ITEMS.register(modBus);
        MOBS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(RACCOON.get(), Raccoon.createAttributes().build());
            event.put(RIME_WEAVER.get(), RimeWeaver.createAttributes().build());
        });
        modBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            event.register(RACCOON.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Raccoon::maySettle, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(RIME_WEAVER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        });
        CottonTests.init(modBus);
    }

    /** The color of a block of spun sugar or of a cone, or null if it is neither. The clouds of the realm count: from far away one is as good as the other. */
    public static @Nullable Flavor flavor(ItemStack stack) {
        if (stack.getItem() instanceof BlockItem item) for (Flavor f : Flavor.values()) if (item.getBlock() == CANDY.get(f).get() || item.getBlock() == CONES.get(f).get()) return f;
        return stack.is(SUGAR) || stack.is(RIPS) ? Flavor.PINK : null;
    }

    private static TreeGrower grower(Flavor flavor) {
        ResourceKey<Feature> tree = ResourceKey.create(Registries.FEATURE, Frostbound.id(flavor.getSerializedName() + "_cotton_tree"));
        return new TreeGrower(WeightedList.of(tree), WeightedList.of(), WeightedList.of(), tree);
    }

    private static Consumable quick(float seconds) {
        return Consumables.defaultFood().consumeSeconds(seconds).build();
    }

    private static <T extends Item> DeferredItem<T> item(DeferredBlock<? extends Block> block, Function<Item.Properties, T> how) {
        DeferredItem<T> item = ITEMS.registerItem(block.getId().getPath(), how, Item.Properties::useBlockDescriptionPrefix);
        ModItems.CREATIVE_ORDER.add(item);
        return item;
    }

    private static <T extends Block> Map<Flavor, DeferredBlock<T>> each(String name, BiFunction<Flavor, BlockBehaviour.Properties, T> how, Function<Flavor, UnaryOperator<BlockBehaviour.Properties>> like) {
        Map<Flavor, DeferredBlock<T>> all = new EnumMap<>(Flavor.class);
        for (Flavor f : Flavor.values()) all.put(f, ModBlocks.BLOCKS.registerBlock(f.getSerializedName() + name, p -> how.apply(f, p), like.apply(f)));
        return all;
    }
}
