package dev.frostbound.registry;

import dev.frostbound.Frostbound;
import java.util.ArrayList;
import java.util.List;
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

    // ---- Fluids --------------------------------------------------------------------------------
    public static final DeferredItem<BucketItem> HOT_COCOA_BUCKET = register(ITEMS.registerItem("hot_cocoa_bucket",
            p -> new BucketItem(ModFluids.HOT_COCOA.get(), p), p -> p.craftRemainder(Items.BUCKET).stacksTo(1)));

    static {
        ModBlocks.WITH_ITEMS.forEach(b -> CREATIVE_ORDER.add(ITEMS.registerSimpleBlockItem(b)));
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
