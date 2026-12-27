package dev.frostbound.registry;

import dev.frostbound.Frostbound;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.component.Compostable;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProviders;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;

/**
 * What burns in a furnace and what rots in a composter, as long and as well as the block of the game it stands for. In one place, because the items are made in a
 * dozen modules. How fire spreads over the placed blocks is data: {@code tools/assets/burning.py}, where it also says what does not burn and why.
 */
public final class Kindling {
    private static final List<String> WOODS = List.of("dark_chocolate", "silver_birch", "mossy_bog");
    static final Map<ResourceKey<ContextIntProvider>, List<String>> FUEL = new LinkedHashMap<>(), COMPOST = new LinkedHashMap<>();

    static {
        FUEL.put(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS, Stream.of(
            WOODS.stream().flatMap(w -> Stream.of("planks", "stairs", "fence").map(part -> w + "_" + part)),
            Stream.of("dark_chocolate_log", "silver_birch_log", "stripped_silver_birch_log", "peppermint_log", "stripped_peppermint_log", "bog_willow_log", "bonsai_pine_log",
                "trestle_spruce_beam", "paper_stem", "peppermint_planks", "garland_railing", "frosted_bookshelf", "mill_wheel", "weapon_rack", "war_banner",
                "winter_market_stall", "firework_workbench", "croupier_podium", "toy_block_a", "toy_block_b", "toy_block_c", "toy_block_d"),
            Stream.of("red", "blue", "yellow", "cream").map(c -> c + "_toy_planks"),
            Stream.of("red", "green", "cream", "blue").map(c -> c + "_painted_fence")).flatMap(s -> s).toList());
        FUEL.put(ContextIntProviders.COOKING_TIME_WOOD_SLABS, WOODS.stream().map(w -> w + "_slab").toList());
        FUEL.put(ContextIntProviders.COOKING_TIME_WOOL, Stream.of(
            Stream.of("red", "green", "cream", "navy", "gold").map(c -> "quilted_turf_" + c),
            Stream.of("crimson", "pine_green", "cream", "teal", "mustard").map(c -> c + "_yarn_block"),
            Stream.of("frost_rimed_sail", "rimed_hide", "rimed_hide_stairs")).flatMap(s -> s).toList());
        FUEL.put(ContextIntProviders.COOKING_TIME_WOOL_SLABS, List.of("rimed_hide_slab"));
        FUEL.put(ContextIntProviders.COOKING_TIME_WOOL_CARPETS, List.of("woolen_bunting", "quilted_tapestry", "hanging_hide"));

        COMPOST.put(ContextIntProviders.COMPOSTABLE_LOW, List.of("peppermint_leaves", "fairy_light_spruce_leaves", "holly_bush", "ornament_spruce_leaves", "frosted_birch_leaves",
            "snow_dusted_bonsai_leaves", "cocoa_pine_leaves", "crimson_fir_leaves", "frosted_willow_leaves", "hearth_sage_bush", "ember_thyme_bush", "star_blossom_leaves",
            "frosted_willow_strand", "evergreen_wreath", "festive_garland", "aurora_moss_carpet", "mint_tuft", "sugar_berry_tuft", "frosted_silver_grass", "luminous_kelp"));
        COMPOST.put(ContextIntProviders.COMPOSTABLE_LOW_MEDIUM, List.of("holly_vines", "tall_silver_grass", "snow_lichen"));
        COMPOST.put(ContextIntProviders.COMPOSTABLE_MEDIUM, List.of("frosted_fern", "snow_dusted_cattail", "hearth_sage", "ember_thyme", "glacier_mint", "snowdrop_cluster", "frost_crocus",
            "frostbell", "frost_poinsettia", "golden_snow_crocus", "crystal_berry_bush", "red_button_flower", "yellow_button_flower", "blue_button_flower", "crimson_frost_rose",
            "tall_crimson_frost_rose", "frostcap_mushroom", "peppermint_toadstool", "frostcap_stem", "aurora_moss_block", "carved_holiday_pumpkin"));
        COMPOST.put(ContextIntProviders.COMPOSTABLE_MEDIUM_HIGH, List.of("red_frostcap_block", "teal_frostcap_block"));
    }

    public static void init(IEventBus modBus) {
        MaterialTests.init(modBus);
        modBus.addListener(ModifyDefaultComponentsEvent.class, e -> {
            FUEL.forEach((time, names) -> names.forEach(name -> e.modify(BuiltInRegistries.ITEM.getValueOrThrow(ResourceKey.create(BuiltInRegistries.ITEM.key(), Frostbound.id(name))),
                (components, context, item) -> components.set(DataComponents.COOKING_FUEL, new CookingFuel(time, ContextFloatProviders.COOKING_DEFAULT_SPEED_MULTIPLIER)))));
            COMPOST.forEach((layers, names) -> names.forEach(name -> e.modify(BuiltInRegistries.ITEM.getValueOrThrow(ResourceKey.create(BuiltInRegistries.ITEM.key(), Frostbound.id(name))),
                (components, context, item) -> components.set(DataComponents.COMPOSTABLE, new Compostable(layers)))));
        });
    }

    private Kindling() {}
}
