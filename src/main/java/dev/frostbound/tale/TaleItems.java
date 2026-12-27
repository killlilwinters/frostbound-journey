package dev.frostbound.tale;

import dev.frostbound.registry.ModEffects;
import dev.frostbound.registry.ModFluids;
import dev.frostbound.registry.ModItems;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.neoforged.neoforge.registries.DeferredItem;

/** What is gathered in the fairy-tale biomes and made of it. */
public final class TaleItems {
    public static final DeferredItem<Item> LUMINOUS_BELLFLOWER_PETALS = add(ModItems.ITEMS.registerSimpleItem("luminous_bellflower_petals"));
    /** Winter Charms of bellflower petals: they work from anywhere in the inventory (TaleEvents). */
    public static final DeferredItem<Charm> CHARM_OF_THE_BLOOM = charm("charm_of_the_bloom");
    public static final DeferredItem<Charm> CHARM_OF_SNOWLIGHT = charm("charm_of_snowlight");
    public static final DeferredItem<Item> BOTTLED_SPRING_STEAM = add(ModItems.ITEMS.registerItem("bottled_spring_steam", Item::new, p -> p.stacksTo(16)
            .usingConvertsTo(Items.GLASS_BOTTLE).food(new FoodProperties.Builder().nutrition(0).saturationModifier(0).alwaysEdible().build(),
                    Consumables.defaultDrink().consumeSeconds(1.2f).onConsume(new ApplyStatusEffectsConsumeEffect(
                            new MobEffectInstance(ModEffects.STEAMING_VIGOR, 20 * 45, 0))).build())));
    public static final DeferredItem<BucketItem> THERMAL_SPRING_BUCKET = add(ModItems.ITEMS.registerItem("thermal_spring_bucket",
            p -> new BucketItem(ModFluids.THERMAL_SPRING_WATER.get(), p), p -> p.craftRemainder(Items.BUCKET).stacksTo(1).dispensed(DispenseBehaviorIds.FILLED_BUCKET)));
    public static final DeferredItem<BucketItem> CAULDRON_SPRING_BUCKET = add(ModItems.ITEMS.registerItem("cauldron_spring_bucket",
            p -> new BucketItem(ModFluids.CAULDRON_SPRING_WATER.get(), p), p -> p.craftRemainder(Items.BUCKET).stacksTo(1).dispensed(DispenseBehaviorIds.FILLED_BUCKET)));
    public static final DeferredItem<Item> ENCHANTED_BEESWAX = add(ModItems.ITEMS.registerSimpleItem("enchanted_beeswax"));
    public static final DeferredItem<Item> THERMAL_KNIT_YARN = add(ModItems.ITEMS.registerSimpleItem("thermal_knit_yarn"));

    public static final Map<ReefBlocks.Hue, DeferredItem<Item>> CORAL_SHARDS = shards();
    public static final DeferredItem<Item> PRISM_CORAL_CORE = add(ModItems.ITEMS.registerItem("prism_coral_core", Item::new, p -> p.rarity(Rarity.RARE)));
    public static final DeferredItem<Item> SEA_PEARL_CORE = add(ModItems.ITEMS.registerItem("sea_pearl_core", Item::new, p -> p.rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Charm> ABYSSAL_FROST_CHARM = charm("abyssal_frost_charm");
    public static final DeferredItem<Charm> GILDED_RELIC = charm("gilded_relic");
    public static final DeferredItem<AstrolabeItem> ASTROLABE_COMPASS = add(ModItems.ITEMS.registerItem("astrolabe_compass", AstrolabeItem::new, p -> p.stacksTo(1).rarity(Rarity.UNCOMMON)));

    private static Map<ReefBlocks.Hue, DeferredItem<Item>> shards() {
        Map<ReefBlocks.Hue, DeferredItem<Item>> out = new EnumMap<>(ReefBlocks.Hue.class);
        for (ReefBlocks.Hue h : ReefBlocks.Hue.values()) out.put(h, add(ModItems.ITEMS.registerSimpleItem(h.id() + "_frost_coral_shard")));
        return out;
    }

    /** A small thing on a string whose tooltip says what it does. */
    public static class Charm extends Item {
        public Charm(Properties properties) {
            super(properties);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
            lines.accept(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.AQUA));
        }
    }

    public static boolean carries(Player player, DeferredItem<?> item) {
        return player.getInventory().contains(s -> s.is(item.get()));
    }

    private static DeferredItem<Charm> charm(String name) {
        return add(ModItems.ITEMS.registerItem(name, Charm::new, p -> p.stacksTo(1).rarity(Rarity.UNCOMMON)));
    }

    private static <T extends Item> DeferredItem<T> add(DeferredItem<T> item) {
        ModItems.CREATIVE_ORDER.add(item);
        return item;
    }

    public static void load() {}

    private TaleItems() {}
}
