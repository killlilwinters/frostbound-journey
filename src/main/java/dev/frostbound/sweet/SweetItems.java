package dev.frostbound.sweet;

import dev.frostbound.registry.ModEffects;
import dev.frostbound.registry.ModItems;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MinecartItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.registries.DeferredItem;

/** Buckets, sweets and the tools that are forged of them. How much each food warms is in data_maps/item/warming_food.json. */
public final class SweetItems {
    public static final DeferredItem<BucketItem> CHOCOLATE_BUCKET = feast("chocolate_bucket", () -> SweetFluids.CHOCOLATE.get());
    public static final DeferredItem<BucketItem> CARAMEL_BUCKET = bucket("caramel_bucket", () -> SweetFluids.CARAMEL.get());
    public static final DeferredItem<BucketItem> SYRUP_BUCKET = feast("syrup_bucket", () -> SweetFluids.SYRUP.get());
    public static final DeferredItem<BucketItem> PEPPERMINT_SPRING_BUCKET = bucket("peppermint_spring_bucket", () -> SweetFluids.PEPPERMINT.get());
    public static final DeferredItem<BucketItem> PINK_LEMONADE_BUCKET = feast("pink_lemonade_bucket", () -> SweetFluids.LEMONADE.get());

    public static final DeferredItem<Item> COCOA_INGOT = plain("cocoa_ingot");
    public static final DeferredItem<Item> CRYSTALLIZED_SUGAR_SHARD = plain("crystallized_sugar_shard");
    public static final DeferredItem<Item> PEPPERMINT_ESSENCE = plain("peppermint_essence");
    public static final DeferredItem<Item> TRUFFLE_SHARD = plain("truffle_shard");
    public static final DeferredItem<Item> CONFECTIONERS_WRENCH = add(ModItems.ITEMS.registerItem("confectioners_brass_wrench", Item::new, p -> p.stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> CONFECTIONER_KEY = add(ModItems.ITEMS.registerItem("golden_confectioner_key", Item::new, p -> p.stacksTo(1).rarity(Rarity.RARE)));

    public static final DeferredItem<Item> MARSHMALLOW = food("marshmallow", 1, 0.2f, 0.8f, false);
    public static final DeferredItem<Item> GRAHAM_WAFER = food("graham_wafer", 2, 0.3f, 1.2f, false);
    public static final DeferredItem<Item> MARSHMALLOW_SKEWER = food("marshmallow_skewer", 2, 0.3f, 1.4f, false);
    /** Eaten in half the time, and the sugar goes straight to the legs. */
    public static final DeferredItem<Item> TOASTED_MARSHMALLOW_SKEWER = food("toasted_marshmallow_skewer", 5, 0.5f, 0.8f, false, new MobEffectInstance(MobEffects.SPEED, 20 * 12, 0));
    public static final DeferredItem<Item> CAMPFIRE_SMORE = food("campfire_smore", 9, 1.0f, 1.6f, false, new MobEffectInstance(MobEffects.ABSORPTION, 20 * 45, 0));
    public static final DeferredItem<Item> CARAMEL_APPLE = food("caramel_apple", 7, 0.7f, 1.6f, false, new MobEffectInstance(ModEffects.STEAMING_VIGOR, 20 * 30, 0));
    /** The ration for the Frost King: no frost takes hold of whoever has eaten one (SweetEvents). */
    public static final DeferredItem<Item> GOLDEN_TRUFFLE = add(ModItems.ITEMS.registerItem("golden_truffle", Item::new, p -> p.rarity(Rarity.RARE)
            .food(new FoodProperties.Builder().nutrition(10).saturationModifier(1.2f).alwaysEdible().build(), Consumables.defaultFood().onConsume(new ApplyStatusEffectsConsumeEffect(List.of(
                    new MobEffectInstance(MobEffects.ABSORPTION, 20 * 120, 1), new MobEffectInstance(MobEffects.REGENERATION, 20 * 10, 1),
                    new MobEffectInstance(ModEffects.FROST_RESISTANCE, 20 * 120, 0), new MobEffectInstance(ModEffects.HEARTHFIRE, 20 * 120, 0)))).build())));
    public static final DeferredItem<Item> RAINBOW_NECTAR = drink("rainbow_nectar", new MobEffectInstance(MobEffects.SPEED, 20 * 180, 0), new MobEffectInstance(MobEffects.JUMP_BOOST, 20 * 180, 0),
            new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 180, 0), new MobEffectInstance(MobEffects.GLOWING, 20 * 180, 0));
    public static final DeferredItem<Item> SUGAR_RUSH_ELIXIR = drink("sugar_rush_elixir", new MobEffectInstance(MobEffects.SPEED, 20 * 90, 1), new MobEffectInstance(MobEffects.HASTE, 20 * 90, 0));
    public static final DeferredItem<Item> MINT_RUSH_TONIC = drink("mint_rush_tonic", new MobEffectInstance(MobEffects.SPEED, 20 * 90, 1), new MobEffectInstance(MobEffects.JUMP_BOOST, 20 * 90, 1));

    public static final DeferredItem<Item> CANDY_CANE_BATTLEAXE = add(ModItems.ITEMS.registerItem("candy_cane_battleaxe", Item::new, p -> p.axe(ToolMaterial.DIAMOND, 6.0F, -3.0F).durability(1900).rarity(Rarity.EPIC)));
    public static final DeferredItem<Item> CANDY_CANE_PICKAXE = add(ModItems.ITEMS.registerItem("candy_cane_pickaxe", Item::new, p -> p.pickaxe(ToolMaterial.DIAMOND, 1.0F, -2.8F).durability(1900).rarity(Rarity.EPIC)));

    public static final DeferredItem<MinecartItem> FESTIVE_LOCOMOTIVE = add(ModItems.ITEMS.registerItem("festive_locomotive", MinecartItem::new, p -> p.stacksTo(1).rarity(Rarity.UNCOMMON).spawns(SweetModule.FESTIVE_LOCOMOTIVE_TYPE.get()).dispensed(DispenseBehaviorIds.MINECART)));
    public static final DeferredItem<MinecartItem> GIFT_MINECART = add(ModItems.ITEMS.registerItem("gift_minecart", MinecartItem::new, p -> p.stacksTo(1).spawns(SweetModule.GIFT_MINECART_TYPE.get()).dispensed(DispenseBehaviorIds.MINECART)));

    private static DeferredItem<BucketItem> bucket(String name, java.util.function.Supplier<? extends Fluid> fluid) {
        return add(ModItems.ITEMS.registerItem(name, p -> new BucketItem(fluid.get(), p), p -> p.craftRemainder(Items.BUCKET).stacksTo(1).dispensed(DispenseBehaviorIds.FILLED_BUCKET)));
    }

    /** Held up to the sky instead of poured out, a bucket like this is drunk to the last drop. */
    private static DeferredItem<BucketItem> feast(String name, java.util.function.Supplier<? extends Fluid> fluid) {
        return add(ModItems.ITEMS.registerItem(name, p -> new BucketItem(fluid.get(), p) {
            @Override
            public InteractionResult use(Level level, Player player, InteractionHand hand) {
                InteractionResult poured = super.use(level, player, hand);
                Consumable drink = player.getItemInHand(hand).get(DataComponents.CONSUMABLE);
                return poured != InteractionResult.PASS || drink == null ? poured : drink.startConsuming(player, player.getItemInHand(hand), hand);
            }
        }, p -> p.craftRemainder(Items.BUCKET).stacksTo(1).dispensed(DispenseBehaviorIds.FILLED_BUCKET).usingConvertsTo(Items.BUCKET)
            .food(new FoodProperties.Builder().nutrition(8).saturationModifier(0.8f).alwaysEdible().build(), Consumables.defaultDrink().consumeSeconds(3.2f).build())));
    }

    private static DeferredItem<Item> plain(String name) { return add(ModItems.ITEMS.registerSimpleItem(name)); }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation, float seconds, boolean always, MobEffectInstance... effects) {
        return add(ModItems.ITEMS.registerItem(name, Item::new, p -> {
            var eaten = Consumables.defaultFood().consumeSeconds(seconds);
            if (effects.length > 0) eaten.onConsume(new ApplyStatusEffectsConsumeEffect(List.of(effects)));
            var food = new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation);
            return p.food((always ? food.alwaysEdible() : food).build(), eaten.build());
        }));
    }

    private static DeferredItem<Item> drink(String name, MobEffectInstance... effects) {
        return add(ModItems.ITEMS.registerItem(name, Item::new, p -> p.stacksTo(16).rarity(Rarity.UNCOMMON).usingConvertsTo(Items.GLASS_BOTTLE)
            .food(new FoodProperties.Builder().nutrition(1).saturationModifier(0.2f).alwaysEdible().build(),
                Consumables.defaultDrink().onConsume(new ApplyStatusEffectsConsumeEffect(List.of(effects))).build())));
    }

    private static <T extends Item> DeferredItem<T> add(DeferredItem<T> item) {
        ModItems.CREATIVE_ORDER.add(item);
        return item;
    }

    static void load() {}

    private SweetItems() {}
}
