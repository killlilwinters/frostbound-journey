package dev.frostbound.registry;

import dev.frostbound.Frostbound;
import dev.frostbound.block.LollipopItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Frostbound.MODID);
    public static final List<DeferredItem<? extends Item>> CREATIVE_ORDER = new ArrayList<>();

    // ---- Aurora Star ---------------------------------------------------------------------------
    public static final DeferredItem<Item> RAW_AURORA_STAR = item("raw_aurora_star");
    public static final DeferredItem<Item> AURORA_STAR_INGOT = item("aurora_star_ingot");

    // ---- Crystal shards & scavenged parts ------------------------------------------------------
    public static final DeferredItem<Item> RUBY_SOLSTICE_SHARD = item("ruby_solstice_shard");
    public static final DeferredItem<Item> EMERALD_SOLSTICE_SHARD = item("emerald_solstice_shard");
    public static final DeferredItem<Item> ICE_SOLSTICE_SHARD = item("ice_solstice_shard");
    public static final DeferredItem<Item> GOLD_SOLSTICE_SHARD = item("gold_solstice_shard");
    public static final DeferredItem<Item> CLOCKWORK_SCRAP = item("clockwork_scrap");

    // ---- Winter foods --------------------------------------------------------------------------
    public static final DeferredItem<Item> PEPPERMINT_BARK = food("peppermint_bark",
            new FoodProperties.Builder().nutrition(3).saturationModifier(0.4f).alwaysEdible().build(),
            Consumables.defaultFood().consumeSeconds(1.0f)
                    .onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.SPEED, 20 * 30, 0))).build());
    public static final DeferredItem<Item> CRYSTAL_BERRIES = food("crystal_berries",
            new FoodProperties.Builder().nutrition(2).saturationModifier(0.2f).build(),
            Consumables.defaultFood().consumeSeconds(0.8f)
                    .onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 20, 0))).build());
    public static final DeferredItem<Item> STARLIGHT_FRUIT = food("starlight_fruit",
            new FoodProperties.Builder().nutrition(4).saturationModifier(0.6f).build(),
            Consumables.defaultFood()
                    .onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.GLOWING, 20 * 15, 0))).build());

    // Warmth restored by each food lives in data/frostbound/data_maps/item/warming_food.json.
    public static final DeferredItem<Item> GINGERBREAD_COOKIE = food("gingerbread_cookie",
            new FoodProperties.Builder().nutrition(2).saturationModifier(0.3f).build(),
            Consumables.defaultFood().consumeSeconds(0.8f).build());
    public static final DeferredItem<Item> ROAST_GOOSE = food("roast_goose",
            new FoodProperties.Builder().nutrition(9).saturationModifier(0.8f).build(),
            Consumables.defaultFood().consumeSeconds(2.0f).build());
    public static final DeferredItem<Item> MULLED_CIDER = register(ITEMS.registerItem("mulled_cider", Item::new, p -> p
            .stacksTo(16)
            .usingConvertsTo(Items.GLASS_BOTTLE)
            .food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3f).alwaysEdible().build(),
                    Consumables.defaultDrink().consumeSeconds(1.4f)
                            .onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.RESISTANCE, 20 * 20, 0))).build())));

    // ---- Holiday Fair & cocoa (shared by the fair, the villagers and the warmth system) ---------
    public static final DeferredItem<Item> FESTIVE_FAIR_TOKEN = item("festive_fair_token");
    public static final DeferredItem<Item> EMPTY_MUG = item("empty_mug");
    /** Filled at the Community Cocoa Cauldron or a Hot Cocoa Spring; drinking it warms you through. */
    public static final DeferredItem<Item> HOT_COCOA_MUG = register(ITEMS.registerItem("hot_cocoa_mug", Item::new, p -> p
            .stacksTo(16)
            .usingConvertsTo(EMPTY_MUG.get())
            .food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.5f).alwaysEdible().build(),
                    Consumables.defaultDrink().consumeSeconds(1.2f)
                            .onConsume(new ApplyStatusEffectsConsumeEffect(
                                    new MobEffectInstance(ModEffects.COZY_REGENERATION, 20 * 30, 0))).build())));

    // ---- Fluids --------------------------------------------------------------------------------
    public static final DeferredItem<BucketItem> HOT_COCOA_BUCKET = register(ITEMS.registerItem("hot_cocoa_bucket",
            p -> new BucketItem(ModFluids.HOT_COCOA.get(), p), p -> p.craftRemainder(Items.BUCKET).stacksTo(1).dispensed(DispenseBehaviorIds.FILLED_BUCKET)));

    static {
        ModBlocks.WITH_ITEMS.forEach(b -> CREATIVE_ORDER.add(ModBlocks.SMALL_LOLLIPOPS.contains(b) || b == ModBlocks.CANDY_CANE_SPROUT
            // The canyon is full of them, so one is only half a drumstick.
            ? ITEMS.registerItem(b.getId().getPath(), p -> new LollipopItem(b.get(), p.useBlockDescriptionPrefix()
                .food(new FoodProperties.Builder().nutrition(1).saturationModifier(0.1f).build(), Consumables.defaultFood().consumeSeconds(0.8F).build())))
            : ITEMS.registerSimpleBlockItem(b)));
    }

    private static DeferredItem<Item> item(String name) {
        return register(ITEMS.registerSimpleItem(name));
    }

    private static DeferredItem<Item> food(String name, FoodProperties food, Consumable consumable) {
        return register(ITEMS.registerItem(name, Item::new, p -> p.food(food, consumable)));
    }

    private static <T extends Item> DeferredItem<T> register(DeferredItem<T> item) {
        CREATIVE_ORDER.add(item);
        return item;
    }

    private ModItems() {}
}
