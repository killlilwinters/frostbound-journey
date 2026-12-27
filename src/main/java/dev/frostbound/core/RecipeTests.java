package dev.frostbound.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.frostbound.Frostbound;
import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.entity.MobItems;
import dev.frostbound.registry.ModItems;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.advancements.triggers.InventoryChangeTrigger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Whoever finds something new learns what to make of it: every recipe gets into the recipe book. */
public final class RecipeTests {
    public static void init(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> tests = DeferredRegister.create(Registries.TEST_FUNCTION, Frostbound.MODID);
        tests.register("recipes_unlocked", () -> RecipeTests::unlocked);
        tests.register("recipes_first_snow", () -> RecipeTests::firstSnow);
        tests.register(bus);
    }

    private static void unlocked(GameTestHelper t) {
        MinecraftServer server = t.getLevel().getServer();
        List<String> faults = new ArrayList<>();
        Set<Item> had = obtainable(t);
        Map<ResourceKey<Recipe<?>>, RecipeHolder<?>> book = new HashMap<>();
        for (RecipeHolder<?> recipe : server.getRecipeManager().getLearnableRecipes()) {
            if (!recipe.id().identifier().getNamespace().equals(Frostbound.MODID)) continue;
            book.put(recipe.id(), recipe);
            if (!recipe.value().placementInfo().ingredients().stream().allMatch(part -> part.items().anyMatch(item -> had.contains(item.value()))))
                faults.add(name(recipe.id()) + " needs something nobody can get");
        }
        t.assertTrue(book.size() > 300, "Only " + book.size() + " recipes are in the book");

        Set<ResourceKey<Recipe<?>>> taught = new HashSet<>();
        for (AdvancementHolder holder : server.getAdvancements().getAllAdvancements()) {
            if (!holder.id().getNamespace().equals(Frostbound.MODID) || !holder.id().getPath().startsWith("recipes/")) continue;
            Advancement unlock = holder.value();
            if (unlock.rewards().recipes().isEmpty()) faults.add(holder.id().getPath() + " unlocks nothing");
            boolean fires = false;
            for (var criterion : unlock.criteria().values()) {
                if (!(criterion.triggerInstance() instanceof InventoryChangeTrigger.TriggerInstance held)) continue;
                if (!held.items().isEmpty() && held.items().stream().allMatch(what -> what.items().isEmpty() || what.items().get().stream().map(Holder::value).anyMatch(had::contains))) fires = true;
                else faults.add(holder.id().getPath() + " waits for something nobody can get");
            }
            for (ResourceKey<Recipe<?>> recipe : unlock.rewards().recipes()) {
                if (!book.containsKey(recipe)) faults.add(holder.id().getPath() + " unlocks " + name(recipe) + ", which is no recipe of the book");
                else if (fires) taught.add(recipe);
            }
        }
        for (ResourceKey<Recipe<?>> recipe : book.keySet()) if (!taught.contains(recipe)) faults.add("nothing unlocks " + name(recipe));
        faults.sort(null);
        t.assertTrue(faults.isEmpty(), faults.size() + " faults, run tools/assets/unlock.py: " + String.join(", ", faults));
        t.succeed();
    }

    private static void firstSnow(GameTestHelper t) {
        ServerPlayer player = CitadelTests.fighter(t, Vec3.atBottomCenterOf(t.absolutePos(new BlockPos(1, 2, 1))));
        try {
            t.assertFalse(knows(player, "snowshoes"), "A newcomer knows how to make snowshoes");
            find(player, Items.SNOWBALL);
            for (String recipe : List.of("snowshoes", "sled", "fur_lined_parka", "fur_lined_boots", "red_pom_pom_beanie")) t.assertTrue(knows(player, recipe), "Snow does not teach " + recipe);
            find(player, Items.CAMPFIRE);
            for (String recipe : List.of("empty_mug", "cocoa_cauldron", "hearth_brazier")) t.assertTrue(knows(player, recipe), "A campfire does not teach " + recipe);
            t.assertFalse(knows(player, "aurora_infused_boots_from_diamond"), "The aurora armor is known too early");
            find(player, ModItems.AURORA_STAR_INGOT.get());
            t.assertTrue(knows(player, "aurora_infused_boots_from_diamond") && knows(player, "north_star_compass"), "The first aurora star ingot teaches nothing");
        } finally {
            CitadelTests.leave(player);
        }
        t.succeed();
    }

    private static void find(ServerPlayer player, Item item) {
        ItemStack stack = new ItemStack(item);
        player.getInventory().add(stack.copy());
        CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), stack);
    }

    private static boolean knows(ServerPlayer player, String recipe) {
        return player.getRecipeBook().contains(ResourceKey.create(Registries.RECIPE, Frostbound.id(recipe)));
    }

    private static String name(ResourceKey<Recipe<?>> recipe) {
        return recipe.identifier().getPath();
    }

    /** What drops, lies in a chest, is sold or can be scooped up, and all that can be made of it. */
    private static Set<Item> obtainable(GameTestHelper t) {
        MinecraftServer server = t.getLevel().getServer();
        // The blueprint is Santa's gift, and honey and milk are taken from the living.
        Set<Item> had = new HashSet<>(Set.of(MobItems.CLOCKWORK_HEART_BLUEPRINT.get(), Items.HONEY_BOTTLE, Items.MILK_BUCKET));
        for (Item item : BuiltInRegistries.ITEM) if (item instanceof BucketItem) had.add(item);
        read(server, "loot_table", table -> drops(table, had));
        read(server, "villager_trade", trade -> {
            if (trade.getAsJsonObject().get("gives") instanceof JsonObject gives && gives.has("id")) add(gives.get("id").getAsString(), had);
        });
        var context = SlotDisplayContext.fromLevel(t.getLevel());
        for (int before = -1; before != had.size(); ) {
            before = had.size();
            for (RecipeHolder<?> recipe : server.getRecipeManager().getLearnableRecipes()) {
                if (!recipe.value().placementInfo().ingredients().stream().allMatch(part -> part.items().anyMatch(item -> had.contains(item.value())))) continue;
                for (var shown : recipe.value().display()) for (ItemStack made : shown.result().resolveForStacks(context)) had.add(made.getItem());
            }
        }
        return had;
    }

    private static void drops(JsonElement part, Set<Item> had) {
        if (part.isJsonArray()) for (JsonElement one : part.getAsJsonArray()) drops(one, had);
        if (!(part instanceof JsonObject entry)) return;
        if (entry.has("name") && entry.has("type")) {
            String type = entry.get("type").getAsString();
            if (type.equals("minecraft:item")) add(entry.get("name").getAsString(), had);
            if (type.equals("minecraft:tag"))
                BuiltInRegistries.ITEM.getTagOrEmpty(TagKey.create(Registries.ITEM, Identifier.parse(entry.get("name").getAsString()))).forEach(item -> had.add(item.value()));
        }
        for (JsonElement one : entry.asMap().values()) drops(one, had);
    }

    private static void add(String id, Set<Item> had) {
        BuiltInRegistries.ITEM.getOptional(Identifier.parse(id)).ifPresent(had::add);
    }

    private static void read(MinecraftServer server, String folder, Consumer<JsonElement> each) {
        FileToIdConverter.json(folder).listMatchingResources(server.getResourceManager()).forEach((file, resource) -> {
            try (Reader reader = resource.openAsReader()) {
                each.accept(JsonParser.parseReader(reader));
            } catch (IOException e) {
                throw new IllegalStateException("Cannot read " + file, e);
            }
        });
    }
}
