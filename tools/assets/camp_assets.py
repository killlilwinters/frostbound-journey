"""The camps of the Frost Legion: hides, what the bands carry, and what they took from each land. sweet_assets.py takes them in."""
from __future__ import annotations

NS = "frostbound"


def blocks(B) -> list:
    from tale_assets import family

    return [B("rimed_hide", "Rimed Hide", model="varied", tool="hoe"), *family(B, "rimed_hide", "Rimed Hide", "rimed_hide", "sl", "hoe"),
            B("hanging_hide", "Hanging Hide", model="hung_net", tool=None)]


# What is worth more than the heap itself, land by land: item, weight, fewest, most. No name in front means one of our own.
HAUL = {
    "apothecary_greenhouse_bog": [("ember_thyme", 9, 2, 6), ("hearth_sage", 9, 2, 6), ("mossy_bog_planks", 6, 6, 14), ("starlight_fruit", 5, 1, 3), ("minecraft:glass_bottle", 6, 2, 6), ("mint_rush_tonic", 3, 1, 1), ("hanging_potion_chime", 3, 1, 2)],
    "astral_observatory_peaks": [("minecraft:copper_ingot", 9, 4, 12), ("brass_block", 5, 1, 3), ("star_chart_tile", 5, 3, 8), ("celestial_star_crystal", 4, 1, 2), ("minecraft:amethyst_shard", 8, 3, 9), ("minecraft:spyglass", 4, 1, 1), ("brass_telescope", 1, 1, 1)],
    "aurora_glacier": [("aurora_dust", 9, 2, 6), ("glacier_mint", 8, 2, 6), ("ice_solstice_shard", 7, 2, 5), ("minecraft:blue_ice", 6, 3, 8), ("minecraft:cod", 7, 2, 6), ("fur_lined_boots", 3, 1, 1), ("minecraft:rabbit_hide", 6, 2, 5)],
    "bellflower_ice_meadow": [("luminous_bellflower_petals", 9, 3, 9), ("bellflower_lamp", 5, 1, 3), ("minecraft:honey_bottle", 7, 1, 3), ("snowdrop_cluster", 6, 2, 5), ("minecraft:mutton", 7, 2, 5), ("crystal_bellflower_blossom", 4, 1, 2)],
    "candlelit_waxwood": [("minecraft:honeycomb", 10, 4, 12), ("enchanted_beeswax", 6, 1, 4), ("minecraft:candle", 9, 3, 8), ("golden_wax_block", 6, 3, 8), ("stormproof_wax_lantern", 4, 1, 2), ("everburning_hearth_candle", 3, 1, 1)],
    "candy_cane_canyon": [("peppermint_bark", 9, 2, 6), ("small_red_lollipop", 8, 2, 6), ("small_pink_lollipop", 8, 2, 6), ("peppermint_essence", 7, 1, 4), ("candy_cane_block", 7, 4, 12), ("crystallized_sugar_shard", 7, 2, 7)],
    "chocolate_river_valley": [("cocoa_ingot", 9, 2, 6), ("minecraft:cocoa_beans", 10, 5, 14), ("chocolate_bucket", 5, 1, 1), ("small_yellow_lollipop", 8, 2, 6), ("hot_cocoa_mug", 7, 1, 3), ("golden_truffle", 3, 1, 1)],
    "cotton_candy_orchard": [("cotton_candy_rips", 10, 3, 10), ("pink_cotton_candy", 8, 2, 6), ("paper_stem", 7, 2, 7), ("lemon_cotton_candy_cone", 5, 1, 3), ("minecraft:sugar", 9, 4, 12), ("sugar_spinner", 2, 1, 1)],
    "clockwork_frostwood_gorge": [("clockwork_block", 9, 2, 6), ("clockwork_scrap", 10, 3, 9), ("brass_pipe", 7, 2, 6), ("minecraft:redstone", 7, 3, 9), ("minecraft:clock", 5, 1, 1), ("clockwork_brass", 5, 1, 3), ("tuning_pin", 4, 1, 3)],
    "frosted_pine_valley": [("gingerbread_cookie", 9, 3, 9), ("festive_scarf", 5, 1, 1), ("minecraft:pumpkin_pie", 8, 1, 4), ("roast_goose", 5, 1, 1), ("evergreen_wreath", 6, 1, 3), ("string_lights", 7, 2, 6), ("minecraft:emerald", 6, 2, 6)],
    "frozen_lantern_fjord": [("minecraft:cod", 9, 3, 9), ("minecraft:salmon", 8, 2, 7), ("harbor_storm_lantern", 6, 1, 3), ("hanging_fishing_net", 6, 2, 6), ("frost_rimed_sail", 6, 3, 8), ("minecraft:fishing_rod", 4, 1, 1), ("minecraft:compass", 4, 1, 1)],
    "frozen_toybox_valley": [("clockwork_scrap", 9, 2, 7), ("reindeer_plushie", 4, 1, 1), ("snowman_plushie", 4, 1, 1), ("minecraft:rail", 8, 4, 12), ("yellow_toy_planks", 6, 6, 14), ("minecraft:note_block", 5, 1, 2), ("red_button_flower", 5, 2, 5)],
    "gift_tundra": [("red_gift_block", 8, 1, 2), ("green_gift_block", 8, 1, 2), ("gold_gift_block", 3, 1, 1), ("golden_ribbon_block", 6, 2, 5), ("festive_scarf", 5, 1, 1), ("gingerbread_cookie", 9, 3, 9)],
    "gingerbread_canyon": [("gingerbread_cookie", 10, 4, 12), ("hot_cocoa_mug", 8, 1, 3), ("marshmallow", 8, 2, 6), ("minecraft:sugar", 8, 3, 9), ("caramel_apple", 7, 1, 3), ("graham_wafer", 8, 2, 7)],
    "glass_pipe_caramel_gorge": [("caramel_bucket", 6, 1, 1), ("glass_fluid_pipe", 8, 3, 9), ("copper_pipe_valve", 7, 1, 3), ("minecraft:copper_ingot", 9, 4, 12), ("caramel_apple", 8, 1, 4), ("confectioners_brass_wrench", 3, 1, 1)],
    "marshmallow_snowdrifts": [("marshmallow", 11, 4, 12), ("graham_wafer", 9, 3, 9), ("campfire_smore", 6, 1, 3), ("toasted_marshmallow_skewer", 7, 1, 4), ("hot_cocoa_mug", 7, 1, 3), ("minecraft:slime_ball", 6, 1, 4)],
    "midnight_astral_snowfield": [("minecraft:amethyst_shard", 10, 4, 12), ("aurora_dust", 9, 2, 7), ("celestial_star_crystal", 6, 1, 3), ("star_lantern", 5, 1, 2), ("minecraft:ender_pearl", 5, 1, 2), ("raw_aurora_star", 3, 1, 1)],
    "music_box_glade": [("clockwork_block", 8, 2, 6), ("minecraft:note_block", 7, 1, 3), ("amber_note_chime", 6, 1, 2), ("tuning_pin", 8, 2, 6), ("ribbon_vine", 6, 2, 6), ("music_disc_clockwork_toybox", 1, 1, 1), ("minecraft:gold_nugget", 7, 3, 10)],
    "patchwork_downs": [("thermal_knit_yarn", 9, 2, 7), ("woolen_ear_flap_hat", 5, 1, 1), ("red_pom_pom_beanie", 4, 1, 1), ("crimson_yarn_block", 7, 2, 6), ("minecraft:mutton", 8, 2, 5), ("quilted_tapestry", 4, 1, 2), ("minecraft:shears", 4, 1, 1)],
    "peppermint_geyser_springs": [("peppermint_essence", 9, 2, 5), ("mint_rock_candy", 7, 2, 5), ("bottled_spring_steam", 5, 1, 2), ("crystallized_sugar_shard", 9, 2, 8), ("peppermint_spring_bucket", 5, 1, 1), ("peppermint_bark", 8, 2, 6)],
    "praline_caramel_badlands": [("truffle_shard", 9, 2, 6), ("golden_truffle", 4, 1, 1), ("minecraft:gold_nugget", 9, 4, 14), ("cocoa_ingot", 7, 2, 5), ("candy_cane_arrow", 7, 3, 9), ("caramel_apple", 7, 1, 3), ("minecraft:raw_gold", 6, 2, 6)],
    "shattered_ornament_peaks": [("gold_ornament_glass", 7, 2, 6), ("green_ornament_glass", 7, 2, 6), ("ornament_cap", 6, 1, 3), ("minecraft:gold_nugget", 9, 4, 14), ("gold_tinsel_vine", 6, 2, 6), ("ruby_solstice_shard", 6, 1, 4)],
    "sleigh_bell_woods": [("brass_sleigh_bell", 8, 1, 4), ("festive_scarf", 5, 1, 1), ("minecraft:sweet_berries", 9, 3, 9), ("crystal_berries", 7, 2, 6), ("silver_birch_log", 6, 4, 10), ("sled", 3, 1, 1), ("minecraft:lead", 5, 1, 2)],
    "snowglobe_terraces": [("golden_snow_crocus", 8, 2, 6), ("frost_crocus", 7, 2, 6), ("minecraft:paper", 7, 3, 9), ("minecraft:glass", 7, 3, 9), ("carved_terrace_stone", 6, 4, 10), ("woolen_bunting", 6, 2, 5), ("minecraft:goat_horn", 3, 1, 1)],
    "starlight_tinsel_canopy": [("gold_tinsel_vine", 8, 2, 7), ("silver_tinsel_vine", 8, 2, 7), ("starlight_lantern_fruit", 7, 1, 4), ("starlight_fruit", 7, 2, 5), ("colored_string_lights", 6, 2, 6), ("solstice_star", 3, 1, 1), ("minecraft:glowstone_dust", 7, 3, 9)],
    "stained_glass_cathedral_glade": [("minecraft:gold_ingot", 8, 1, 5), ("minecraft:candle", 9, 3, 8), ("enchanted_beeswax", 6, 1, 4), ("gilded_relic", 3, 1, 1), ("minecraft:amethyst_shard", 8, 2, 7), ("illuminated_stained_glass_gold", 5, 1, 4)],
    "sunken_frost_archives": [("minecraft:book", 9, 1, 4), ("minecraft:paper", 9, 3, 10), ("bound_pages", 7, 2, 5), ("minecraft:ink_sac", 7, 1, 4), ("archive_brass_lantern", 5, 1, 2), ("minecraft:experience_bottle", 4, 1, 4), ("inscribed_storybook_block", 4, 1, 3)],
    "toy_train_alpine_pass": [("minecraft:coal", 10, 4, 14), ("minecraft:rail", 9, 6, 16), ("minecraft:powered_rail", 6, 2, 6), ("green_gift_block", 5, 1, 1), ("minecraft:iron_ingot", 8, 2, 7), ("striped_rail_signal", 4, 1, 2), ("hot_cocoa_mug", 6, 1, 2)],
    # nobody camps in these, but a present can be opened anywhere
    "frost_coral_caverns": [("cyan_frost_coral_shard", 9, 2, 6), ("magenta_frost_coral_shard", 8, 2, 6), ("pearl_frost_coral_shard", 8, 2, 6), ("luminous_kelp", 8, 3, 8), ("pearl_reef_lantern", 5, 1, 2), ("minecraft:prismarine_crystals", 7, 2, 7), ("sea_pearl_core", 2, 1, 1)],
    "heaven_touched_solstice_glade": [("gold_solstice_shard", 9, 2, 6), ("ice_solstice_shard", 8, 2, 6), ("starlight_fruit", 7, 1, 4), ("minecraft:glowstone_dust", 8, 3, 9), ("star_lantern", 5, 1, 2), ("minecraft:golden_carrot", 6, 1, 4), ("celestial_star_crystal", 4, 1, 2)],
    "hushed_parish": [("minecraft:candle", 10, 3, 8), ("enchanted_beeswax", 6, 1, 4), ("minecraft:book", 7, 1, 3), ("crimson_frost_rose", 7, 1, 4), ("stormproof_wax_lantern", 4, 1, 2), ("minecraft:iron_nugget", 8, 4, 12), ("gilded_relic", 2, 1, 1)],
    "santas_realm": [("gingerbread_cookie", 10, 3, 9), ("hot_cocoa_mug", 8, 1, 3), ("red_gift_block", 6, 1, 1), ("cloud_wool", 8, 3, 9), ("toy_block_a", 6, 2, 5), ("festive_scarf", 4, 1, 1), ("brass_sleigh_bell", 5, 1, 2)],
    "solstice_crystal_caverns": [("ice_solstice_shard", 9, 2, 6), ("ruby_solstice_shard", 8, 2, 5), ("emerald_solstice_shard", 8, 2, 5), ("gold_solstice_shard", 7, 2, 5), ("minecraft:glow_berries", 8, 2, 7), ("minecraft:amethyst_shard", 7, 2, 7), ("minecraft:raw_iron", 6, 2, 6)],
    "spun_sugar_cloud_reefs": [("cloud_wool", 9, 3, 10), ("crystallized_sugar_shard", 9, 2, 8), ("pink_cotton_candy", 7, 2, 6), ("cotton_candy_cloud_pink", 6, 2, 6), ("cotton_candy_cloud_cyan", 6, 2, 6), ("minecraft:feather", 7, 2, 7), ("minecraft:sugar", 8, 3, 9)],
    "below": [("minecraft:gold_ingot", 9, 2, 7), ("minecraft:quartz", 10, 5, 14), ("ice_blaze_powder", 7, 1, 4), ("minecraft:gold_nugget", 9, 6, 18), ("minecraft:netherite_scrap", 1, 1, 1), ("cryo_glowstone", 7, 2, 6), ("minecraft:magma_cream", 5, 1, 3), ("everfrost_icicle", 5, 2, 6)],
    "elsewhere": [("minecraft:cod", 7, 2, 6), ("minecraft:leather", 8, 2, 6), ("minecraft:iron_ingot", 8, 1, 5), ("minecraft:emerald", 6, 1, 4), ("minecraft:bread", 9, 1, 5), ("minecraft:rabbit_hide", 7, 1, 5), ("festive_scarf", 3, 1, 1)],
}


def name(item: str) -> str:
    return item if ":" in item else f"{NS}:{item}"


def chests(e, lore) -> dict[str, list]:
    n, mc = (lambda s: f"{NS}:{s}"), (lambda s: f"minecraft:{s}")
    worn = [{"type": "minecraft:set_damage", "damage": {"type": "minecraft:uniform", "min": 0.25, "max": 0.8}}]
    out = {
        # beside every bed: a soldier's things
        "camp_legion": [(3, 5, [e(mc("beef"), 9, 1, 3), e(mc("bread"), 8, 1, 4), e(mc("bone"), 7, 1, 5), e(mc("leather"), 8, 1, 4), e(mc("arrow"), 10, 4, 14), e(n("aurora_dust"), 5, 1, 3), e(mc("iron_nugget"), 8, 3, 11), e(mc("coal"), 8, 2, 6),
                                e(mc("string"), 7, 1, 5), e(mc("rabbit_hide"), 7, 1, 4)]),
                        (0, 1, [e(mc("iron_sword"), 5, extra=worn), e(mc("iron_axe"), 4, extra=worn), e(mc("leather_boots"), 5, extra=worn), e(n("rimed_hide"), 6, 2, 6), e(n("frost_charge"), 4, 2, 5), e(mc("emerald"), 6, 1, 3), e(n("snowball_grenade"), 5, 1, 3)])],
        # the captain's own
        "camp_warlord": [(3, 5, [e(mc("iron_ingot"), 10, 3, 8), e(mc("gold_ingot"), 8, 2, 6), e(mc("emerald"), 9, 2, 7), e(n("aurora_dust"), 9, 3, 8), e(mc("cooked_beef"), 8, 2, 6), e(n("frost_charge"), 6, 4, 9), e(mc("experience_bottle"), 5, 2, 5)]),
                         (1, 2, [e(n("raw_aurora_star"), 8, 1, 2), e(mc("diamond"), 6, 1, 2), e(n("icicle_blade"), 2), e(n("frost_repeater"), 2), e(n("war_banner"), 5), e(n("winter_charm"), 2)]), (0, 1, [lore("march_orders")])],
        # nobody has opened these for years
        "camp_hollow": [(3, 5, [e(mc("bone"), 11, 2, 7), e(mc("rotten_flesh"), 9, 1, 5), e(mc("coal"), 7, 1, 5), e(mc("iron_nugget"), 8, 3, 12), e(mc("string"), 8, 1, 5), e(n("aurora_dust"), 7, 1, 4), e(mc("candle"), 6, 1, 3), e(mc("gold_nugget"), 7, 3, 12)]),
                        (0, 1, [e(mc("experience_bottle"), 6, 2, 6), e(mc("diamond"), 2), e(mc("iron_helmet"), 5, extra=worn), e(mc("spyglass"), 3), e(n("raw_aurora_star"), 3)]), (0, 1, [lore("last_watch")])],
        # the hoist and the tool shed of a digging
        "camp_dig": [(3, 5, [e(mc("raw_iron"), 11, 3, 9), e(mc("coal"), 11, 4, 12), e(mc("raw_copper"), 8, 4, 12), e(mc("raw_gold"), 6, 1, 4), e(mc("lapis_lazuli"), 6, 2, 7), e(mc("redstone"), 6, 3, 9), e(mc("torch"), 8, 4, 12), e(mc("ladder"), 6, 3, 9)]),
                     (0, 1, [e(n("raw_aurora_star"), 7, 1, 1), e(mc("diamond"), 4, 1, 2), e(mc("iron_pickaxe"), 7, extra=worn), e(mc("tnt"), 4, 1, 3)]), (0, 1, [lore("dig_tally")])],
    }
    for land, goods in HAUL.items():
        out[f"camp/{land}"] = [(3, 5, [e(name(i), w, lo, hi) for i, w, lo, hi in goods]), (0, 1, [e(n("aurora_dust"), 6, 1, 4), e(n("raw_aurora_star"), 2), e(mc("emerald"), 6, 1, 4), e(mc("iron_ingot"), 5, 1, 4)])]
    return out


def recipes(shaped) -> None:
    n = lambda s: f"{NS}:{s}"  # noqa: E731
    shaped("rimed_hide", ["LSL", "SLS", "LSL"], {"L": "minecraft:leather", "S": "minecraft:snowball"}, n("rimed_hide"), 8)
    shaped("hanging_hide", ["S", "H"], {"S": "minecraft:stick", "H": n("rimed_hide")}, n("hanging_hide"), 2, cat="misc")
    shaped("rimed_hide_stairs", ["#  ", "## ", "###"], {"#": n("rimed_hide")}, n("rimed_hide_stairs"), 4)
    shaped("rimed_hide_slab", ["###"], {"#": n("rimed_hide")}, n("rimed_hide_slab"), 6)
