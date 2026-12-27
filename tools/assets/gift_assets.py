"""What lies in the parcels: the long lists the single treasures come from, the little houses, the feasts, the kits, and the parcels that were meant for somebody else. gen_assets.gift_loot writes it."""

NS = "frostbound"
OURS = set()


def one(line: str, weight: int = 1) -> dict:
    """'cookie 4-12' or 'f:marshmallow 3 @8': f: is ours, @ is how likely it is among the others."""
    name, count, extra = line.split()[0], (1, 1), None
    for word in line.split()[1:]:
        if word[0] == "@":
            weight = int(word[1:])
        elif word[0] == "+":
            extra = MODIFIERS[word[1:]]
        else:
            lo, _, hi = word.partition("-")
            count = (int(lo), int(hi or lo))
    e: dict = {"type": "minecraft:item", "name": f"{NS}:{name[2:]}" if name.startswith("f:") else f"minecraft:{name}", "weight": weight}
    mods = [{"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": count[0], "max": count[1]} if count[0] != count[1] else count[0]}] if count != (1, 1) else []
    mods += extra or []
    if mods:
        e["modifier"] = mods
    return e


def potion(key: str) -> list[dict]:
    return [{"type": "minecraft:set_potion", "id": key}]


def spell(**levels: int) -> list[dict]:
    return [{"type": "minecraft:set_enchantments", "enchantments": {f"minecraft:{k}": v for k, v in levels.items()}}]


MODIFIERS = {
    "ench": [{"type": "minecraft:enchant_with_levels", "levels": {"type": "minecraft:uniform", "min": 10, "max": 30}}],
    "ench_hi": [{"type": "minecraft:enchant_with_levels", "levels": {"type": "minecraft:uniform", "min": 25, "max": 39}}],
    "worn": [{"type": "minecraft:set_damage", "damage": {"type": "minecraft:uniform", "min": 0.3, "max": 0.8}}],
    "swift": potion("minecraft:swiftness"), "heal": potion("minecraft:strong_healing"), "regen": potion("minecraft:regeneration"), "fireproof": potion("minecraft:long_fire_resistance"),
    "breath": potion("minecraft:long_water_breathing"), "night": potion("minecraft:long_night_vision"), "frost": potion(f"{NS}:long_frost_resistance"), "thaw": potion(f"{NS}:thaw"),
    "hearth": potion(f"{NS}:hearthfire"), "clear": potion(f"{NS}:frost_sight"), "crisp": potion(f"{NS}:crisp_air"),
    "silk": spell(silk_touch=1), "mending": spell(mending=1), "fortune": spell(fortune=2), "frost_walker": spell(frost_walker=2), "looting": spell(looting=2), "lure": spell(lure=2, unbreaking=2),
    "infinity": spell(infinity=1, power=2), "feather": spell(feather_falling=3), "swiftsneak": spell(swift_sneak=2), "depth": spell(depth_strider=2, unbreaking=2), "eff": spell(efficiency=3, unbreaking=2),
}


def fixed(*lines: str) -> list[tuple]:
    """Everything on the list is in the parcel."""
    return [(1, 1, [one(line)]) for line in lines]


def some(lo: int, hi: int, *lines: str) -> tuple:
    return lo, hi, [one(line, 10) for line in lines]


def chart(item: str, destination: str, decoration: str, radius: int, name: str | None = None, zoom: int = 2) -> list[tuple]:
    e = one(item)
    e["modifier"] = [
        {"type": "minecraft:exploration_map", "decoration": decoration, "destination": destination, "search_radius": radius, "skip_existing_chunks": False, "zoom": zoom},
        *([{"type": "minecraft:set_name", "name": {"translate": name}, "target": "item_name"}] if name else []),
        {"type": "minecraft:filtered", "item_filter": {"predicates": {"minecraft:map_id": {}}}, "on_fail": {"type": "minecraft:discard"}}]
    return [(1, 1, [e])]


TREASURE = """
f:raw_aurora_star @8|f:snowshoes @6|f:festive_scarf @7|f:fur_lined_boots @5|f:fur_trapper_hat @4|f:woolen_ear_flap_hat @4|f:winter_charm @4|f:charm_of_snowlight @3|f:charm_of_the_bloom @3
f:north_star_compass @3|f:flare_gun @4|f:sled @5|f:party_popper 4-8 @5|f:sparkler 4-8 @5|f:snowball_grenade 6-12 @6|f:reindeer_plushie @7|f:snowman_plushie @7|f:porcelain_angel @4|f:music_box_cylinder 2 @3
f:solstice_star @5|f:celestial_star_crystal 2-4 @5|f:prism_coral_core @3|f:sea_pearl_core @3|f:gilded_relic @3|f:golden_truffle 2-3 @5|f:starlight_fruit 3-6 @5|f:rainbow_nectar 2-3 @5
f:sugar_rush_elixir 2 @5|f:mint_rush_tonic 2 @5|f:thermal_knit_yarn 6-12 @4|f:hearthfire_blade @1|f:icicle_blade @3|f:crystalline_bow @3|f:candy_cane_pickaxe @3|f:candy_cane_battleaxe @2|f:rimed_cutlass @3
f:gulch_longbow @3|f:frost_charge 6-12 @4|f:candy_cane_arrow 12-24 @5|f:stormproof_wax_lantern 2 @5|f:string_lights 8-16 @5|f:colored_string_lights 8-16 @5|f:star_lantern 2-4 @5|f:snowglobe @0
f:evergreen_wreath 2-4 @5|f:red_stocking 2 @4|f:green_stocking 2 @4|f:festive_garland 8-16 @4|f:cozy_quilted_bed @4|f:quilted_tapestry 2 @4|f:solstice_chandelier @3|f:hearth_brazier @4|f:bellflower_lamp 2-4 @4
f:brass_telescope @2|f:festive_locomotive @3|f:countdown_clock @3|f:ruby_note_chime @3|f:amber_note_chime @3|f:emerald_note_chime @3|f:hanging_star_bell 2 @3|f:brass_sleigh_bell 2-4 @5|f:woolen_bunting 6-12 @4
f:gold_ornament_glass 8-16 @4|f:green_ornament_glass 8-16 @4|f:purple_ornament_glass 8-16 @4|f:orange_ornament_glass 8-16 @4|f:illuminated_stained_glass_gold 6-12 @3|f:illuminated_stained_glass_rose_mosaic 6-12 @3
f:golden_ribbon_block 6-12 @3|f:cloud_wool 6-12 @4|f:pine_green_yarn_block 8-16 @3|f:mustard_yarn_block 8-16 @3|f:hot_cocoa_bucket @4|f:roast_goose @6|f:festive_fair_token 6-12 @5|f:frosted_bookshelf 3-6 @3
spyglass @5|goat_horn @5|clock @4|recovery_compass @2|name_tag 2 @5|saddle @5|lead 3 @4|bell @3|jukebox @3|lodestone @2|ender_chest @2|cake @6|golden_carrot 6-12 @5|golden_apple 2 @4|experience_bottle 6-12 @5
ender_pearl 3-6 @5|amethyst_shard 8-16 @5|emerald 5-12 @7|diamond 1-2 @5|gold_ingot 4-9 @6|iron_ingot 8-16 @6|lapis_lazuli 10-20 @5|redstone 14-28 @4|glowstone 6-12 @4|book 6-10 @4|painting 4 @4|item_frame 6 @3|candle 8-12 @4
armor_stand 2 @3|flower_pot 4 @2|lantern 8 @4|white_wool 24 @3|snow_golem_spawn_egg @0|firework_rocket 12-24 @5|axolotl_bucket @2|tropical_fish_bucket @2|brush @2|shears @2|crossbow +ench @3|fishing_rod +lure @4
iron_boots +feather @4|iron_leggings +swiftsneak @2|iron_boots +depth @3|iron_pickaxe +eff @5|iron_axe +eff @4|iron_shovel +eff @3|bow +infinity @2|shield @4|potion +frost @4|potion +thaw @4|potion +hearth @4|potion +clear @4
potion +crisp @4|potion +swift @3|potion +regen @3|potion +breath @3|potion +night @3
"""

RARE = """
f:raw_aurora_star 2-4 @10|f:aurora_star_ingot 1-2 @6|f:aurora_infused_boots @3|f:aurora_infused_helmet @3|f:aurora_infused_chestplate @1|f:aurora_infused_leggings @2|f:aurora_upgrade_smithing_template @3
f:frost_piercing_crossbow @4|f:hearthfire_blade @4|f:frost_repeater @4|f:glacial_aegis @3|f:glacial_cutlass @2|f:north_star_compass @4|f:astrolabe_compass @4|f:brass_telescope @4|f:cauldron_spring_bucket @4
f:clockwork_heart @3|f:solstice_star 3-5 @6|f:gold_gift_block @4|f:porcelain_angel @5|f:gilded_relic 2-3 @5|f:solstice_chandelier 2 @4|f:music_disc_midnight_aurora @3|f:music_disc_the_infinite_cold @3
f:music_disc_dies_irae_in_frost @2|f:music_disc_waltz_of_the_clockwork_pines @3|f:fur_lined_parka @4|f:thermal_spring_bucket @3|f:gold_bar_stack 1-2 @4
diamond 3-6 @8|diamond_pickaxe +eff @5|diamond_sword +looting @4|diamond_pickaxe +fortune @3|diamond_axe +ench_hi @4|diamond_boots +frost_walker @4|diamond_chestplate +ench_hi @3|diamond_helmet +ench_hi @3
iron_pickaxe +silk @4|enchanted_book +mending @3|enchanted_book +silk @4|totem_of_undying @3|trident +ench_hi @2|elytra +worn @1|enchanted_golden_apple @2|golden_apple 3-5 @6|emerald 16-32 @6|heart_of_the_sea @2
shulker_box @2|ender_chest 2 @3|netherite_scrap 1-2 @3|beacon @0|gold_block 1-2 @4|experience_bottle 16-32 @5|ancient_debris @2|echo_shard 2 @2|potion +heal @3|potion +fireproof @3
"""


def long_list(text: str) -> list[tuple]:
    lines = [one(line.strip()) for row in text.strip().splitlines() for line in row.split("|")]
    return [(1, 1, [e for e in lines if e["weight"]])]


HOUSES = {
    "igloo": [some(3, 5, "cod 3-8", "salmon 2-6", "f:thermal_knit_yarn 2-5", "f:hot_cocoa_mug 1-2", "torch 6-14", "leather 2-6", "f:snowball_grenade 2-5", "bone 3-7", "blue_ice 2-4 @4"),
              some(1, 1, "fishing_rod +lure @5", "f:snowshoes @8", "f:fur_lined_boots @6", "f:raw_aurora_star @5", "splash_potion +heal @4", "golden_apple @6")],
    "hut": [some(3, 5, "cod 4-10", "salmon 3-7", "string 4-10", "lily_pad 2-5", "ink_sac 2-6", "glow_ink_sac 1-3", "leather_boots", "f:mulled_cider 1-2", "bread 2-5"),
            some(1, 1, "fishing_rod +lure @9", "name_tag @5", "saddle @4", "nautilus_shell 1-3 @5", "f:music_disc_eight_bells_under_ice @2", "tropical_fish_bucket @3")],
    "tent": [some(3, 5, "f:campfire_smore 2-4", "f:marshmallow 4-9", "arrow 8-20", "cooked_beef 2-5", "torch 6-14", "white_wool 4-9", "map", "f:rimed_hide 2-5", "coal 4-9"),
             some(1, 1, "f:north_star_compass @4", "spyglass @7", "compass @6", "bow +ench @6", "f:raw_aurora_star @5", "f:flare_gun @5")],
    "stall": [some(4, 6, "f:hot_cocoa_mug 1-3", "f:marshmallow 4-9", "cookie 4-10", "f:gingerbread_cookie 3-7", "f:caramel_apple 1-3", "f:mulled_cider 1-2", "emerald 1-4", "f:peppermint_bark 3-7", "f:festive_fair_token 2-6"),
              some(1, 1, "f:hot_cocoa_bucket @8", "emerald 5-10 @6", "cake @5", "f:golden_truffle 1-2 @5")],
    "fort": [some(4, 6, "snowball 16", "snowball 8-16", "f:snowball_grenade 3-8", "f:frost_charge 2-6", "carrot 1-4", "f:snowball_target 1-2", "f:red_pom_pom_beanie", "f:woolen_ear_flap_hat"),
             some(1, 1, "shield @8", "f:candy_cane_battleaxe @4", "f:festive_scarf @6", "goat_horn @5")],
    "hearth": [some(3, 5, "charcoal 6-14", "book 1-3", "cookie 4-9", "f:hot_cocoa_mug 1-2", "f:thermal_knit_yarn 3-7", "baked_potato 3-7", "f:red_stocking", "f:green_stocking", "candle 2-5"),
               some(1, 1, "f:hearth_brazier @6", "f:quilted_tapestry @6", "potion +hearth @7", "enchanted_book +ench @7", "f:cozy_quilted_bed @5")],
    "lookout": [some(3, 5, "arrow 12-28", "bread 2-6", "f:candy_cane_arrow 4-10", "torch 8-16", "firework_rocket 3-8", "f:flare 2-4", "apple 2-5", "string 2-6"),
                some(1, 1, "spyglass @10", "crossbow +ench @7", "bow +infinity @3", "f:gulch_longbow @5", "f:brass_telescope @2")],
    "sauna": [some(3, 5, "birch_log 6-14", "f:bottled_spring_steam 1-3", "white_carpet 2-5", "f:peppermint_essence 2-4", "bucket", "sponge 1-2 @4", "honey_bottle 1-3", "f:mint_rush_tonic"),
              some(1, 1, "potion +hearth @8", "potion +regen @7", "f:thermal_spring_bucket @5", "potion +frost @7")],
}
FEASTS = {
    "goose": fixed("f:roast_goose", "baked_potato 4-6", "pumpkin_pie 2-3", "f:mulled_cider", "f:caramel_apple 2"),
    "breakfast": fixed("bread 3-5", "honey_bottle 2", "f:hot_cocoa_mug", "sweet_berries 6-10", "f:crystal_berries 3-6", "milk_bucket"),
    "sweets": fixed("cake", "f:gingerbread_cookie 6-10", "f:peppermint_bark 6-10", "f:golden_truffle", "f:toasted_marshmallow_skewer 3-5", "f:small_pink_lollipop 3"),
    "fish": fixed("cooked_salmon 5-8", "cooked_cod 5-8", "dried_kelp 6-10", "baked_potato 3-5", "f:mulled_cider"),
    "soup": fixed("rabbit_stew", "mushroom_stew", "beetroot_soup", "bread 5-8", "golden_carrot 3-5"),
    "campfire": fixed("cooked_beef 4-6", "cooked_mutton 3-5", "f:campfire_smore 3-5", "f:graham_wafer 4-6", "f:hot_cocoa_mug"),
}
KITS = {
    "miner": fixed("iron_pickaxe +eff", "torch 32-48", "ladder 16", "bread 6-9", "tnt 2", "f:bellflower_lamp 2"),
    "archer": fixed("bow +ench", "arrow 32-48", "f:candy_cane_arrow 8-12", "f:range_target 2", "leather_chestplate", "f:festive_scarf"),
    "builder": fixed("spruce_log 24-32", "stone_bricks 32-48", "glass_pane 16", "scaffolding 16", "lantern 4", "f:gingerbread_bricks 24-32", "f:string_lights 8"),
    "angler": fixed("fishing_rod +lure", "f:mulled_cider", "cooked_salmon 3-5", "f:hanging_fishing_net 3", "barrel", "f:fur_lined_boots"),
    "sailor": fixed("spruce_chest_boat", "compass", "map 2", "spyglass", "f:harbor_storm_lantern 2", "dried_kelp 8-12"),
    "baker": fixed("wheat 12-20", "sugar 12-20", "egg 6", "cocoa_beans 8-12", "milk_bucket", "furnace", "f:cocoa_ingot 3-5"),
    "stargazer": fixed("spyglass", "f:aurora_dust 6-10", "f:raw_aurora_star", "f:star_chart_tile 6-9", "f:star_lantern 2", "book"),
    "tailor": fixed("f:thermal_knit_yarn 8-12", "shears", "loom", "f:festive_scarf", "f:fur_trapper_hat", "f:woolen_bunting 6-9"),
    "party": fixed("f:party_popper 6-9", "f:sparkler 6-9", "firework_rocket 10-16", "f:colored_string_lights 8-12", "cake", "jukebox"),
    "gardener": fixed("bone_meal 16-24", "f:frost_poinsettia 3-5", "f:snowdrop_cluster 3-5", "flower_pot 4", "f:frosted_greenhouse_glass 8-12", "iron_hoe", "f:ember_thyme 4-7"),
    "apothecary": fixed("brewing_stand", "potion +thaw", "potion +regen", "potion +frost", "glass_bottle 6", "f:hearth_sage 4-7", "blaze_powder 3"),
    "tinkerer": fixed("f:clockwork_scrap 8-12", "f:clockwork_block 3-5", "redstone 16-24", "piston 3", "f:clockwork_brass 4-6", "comparator 2", "f:festive_locomotive"),
    "traveler": fixed("f:snowshoes", "f:hot_cocoa_mug", "campfire", "compass", "f:toasted_marshmallow_skewer 4", "f:flare 3", "white_bed"),
    "painter": fixed("painting 3", "item_frame 4", "red_dye 5", "green_dye 5", "yellow_dye 5", "purple_dye 5", "f:gold_ornament_glass 5", "f:green_ornament_glass 5"),
}
LOST = {
    "grandmother": fixed("f:fur_lined_trousers", "f:woolen_ear_flap_hat", "f:gingerbread_cookie 8-12", "f:thermal_knit_yarn 4-6"),
    "lighthouse": fixed("f:stormproof_wax_lantern 2", "candle 6-9", "f:roast_goose", "spyglass"),
    "sheriff": fixed("f:gulch_longbow", "f:candy_cane_arrow 12-16", "golden_carrot 6", "gold_nugget 9"),
    "organist": fixed("f:resonant_tuning_stone", "f:brass_organ_pipe 2", "candle 3", "f:music_disc_the_keeper_of_the_seal"),
    "astronomer": fixed("f:observatory_lens_glass 2", "f:celestial_star_crystal 2-3", "f:hot_cocoa_mug", "book 2"),
    "captain": fixed("f:rimed_cutlass", "f:mulled_cider", "gold_nugget 14-20", "parrot_spawn_egg", "map"),
    "frost_king": fixed("f:hot_cocoa_mug", "f:fur_lined_boots", "f:raw_aurora_star 2", "f:red_stocking"),
    "school": fixed("snowball 16", "slime_ball 3", "f:snowball_grenade 4", "gold_ingot 2-3", "book 1-2", "f:small_red_lollipop 2"),
}
MAPS = {
    "outpost": chart("f:frost_raider_explorer_map", f"#{NS}:on_frost_raider_maps", f"{NS}:frost_raider_outpost", 5),
    "light": chart("f:aurora_light_chart", f"#{NS}:aurora_lighthouses", f"{NS}:aurora_light", 8, zoom=3),
    "camp": chart("filled_map", f"{NS}:legion_camp", "minecraft:target_x", 4, "gift.frostbound.map.camp.name", 1),
    "village": chart("filled_map", f"{NS}:festive_village", "minecraft:village_snowy", 5, "gift.frostbound.map.village.name"),
}


def nest(table: str) -> tuple:
    """One roll of another list."""
    return 1, 1, [{"type": "minecraft:loot_table", "value": f"{NS}:gifts/{table}", "weight": 1}]


# What is in the presents one can walk into. The great ones have something out of the long list too.
GIANTS = {
    "small": [nest("treasure"), some(2, 4, "f:marshmallow 4-9", "f:gingerbread_cookie 3-7", "f:small_red_lollipop 1-3", "emerald 2-6", "iron_ingot 3-8", "f:string_lights 3-8", "f:snowball_grenade 2-5", "gold_ingot 2-5", "f:hot_cocoa_mug 1-2")],
    "pet": [*fixed("name_tag"), some(3, 4, "bone 4-9", "sweet_berries 4-9", "cod 3-7", "carrot 3-7", "hay_block 2-4", "lead 1-2", "f:thermal_knit_yarn 2-4", "white_wool 2-5")],
    "jack": [some(9, 9, "firework_rocket 2-4", "f:snowball_grenade 1-3", "experience_bottle 2-5", "f:party_popper 1-3", "splash_potion +regen", "splash_potion +swift", "f:small_yellow_lollipop 1-3", "f:gold_gift_block @3", "snowball 3-8")],
    "room": [nest("treasure"), some(4, 6, "book 1-3", "charcoal 4-12", "f:hot_cocoa_mug 1-2", "baked_potato 3-7", "candle 2-5", "f:thermal_knit_yarn 3-7", "leather 2-5", "map", "bread 3-6", "emerald 2-6"),
             some(1, 1, "f:quilted_tapestry @8", "f:fur_trapper_hat @5", "f:snowshoes @6", "potion +hearth @7", "enchanted_book +ench @7", "f:north_star_compass @3", "clock @6")],
    "den": [nest("treasure"), nest("sack"), some(4, 6, "cookie 4-10", "gold_nugget 5-15", "f:snowball_grenade 3-7", "f:clockwork_scrap 2-5", "f:rimed_hide 2-5", "f:small_green_lollipop 1-3", "f:toy_block_a 1-3", "emerald 2-6", "f:festive_fair_token 2-6", "f:red_stocking")],
    "brute": [nest("treasure_rare"), nest("treasure"), some(3, 5, "f:rimed_hide 3-7", "f:ice_solstice_shard 3-7", "bone 4-9", "iron_ingot 4-10", "f:raw_aurora_star 1-2", "blue_ice 3-7", "emerald 4-9")],
    "train": [nest("treasure"), some(4, 6, "powered_rail 6-14", "rail 16-32", "minecart", "f:clockwork_scrap 3-7", "f:clockwork_block 1-2", "redstone 6-14", "f:toy_block_b 2-5", "coal 6-14", "f:snowman_plushie"),
              some(1, 1, "chest_minecart @6", "f:clockwork_heart @2", "tnt_minecart @4", "f:music_disc_clockwork_toybox @3")],
    "village": [nest("treasure"), some(4, 6, "spruce_log 12-24", "f:string_lights 6-12", "lantern 2-5", "f:gingerbread_bricks 12-24", "f:quilted_turf_green 8-16", "glowstone 2-6", "f:evergreen_wreath 1-3", "white_wool 6-12", "brush", "emerald 2-6")],
    "sweets": [nest("sack"), some(5, 7, "f:small_red_lollipop 2-4", "f:small_pink_lollipop 2-4", "f:small_purple_lollipop 2-4", "f:pink_cotton_candy_cone 1-2", "f:cotton_candy_rips 4-9", "f:marshmallow 5-12", "f:peppermint_bark 4-9", "f:gingerbread_cookie 5-12", "f:caramel_apple 1-4", "cake", "f:dark_chocolate_planks 12-24"),
               some(1, 1, "f:golden_truffle 1-3 @8", "f:sugar_rush_elixir @6", "f:mint_rush_tonic @6", "f:rainbow_nectar 1-2 @5")],
    "sentries": [nest("treasure_rare"), nest("treasure"), some(3, 4, "iron_ingot 5-12", "f:clockwork_scrap 3-7", "f:clockwork_block 1-3", "gold_ingot 3-7", "iron_block 1-2", "emerald 4-9")],
    "mimic": [nest("treasure_rare"), some(3, 5, "f:ice_solstice_shard 3-7", "paper 4-12", "bone 4-9", "gold_ingot 3-7", "emerald 4-9", "blue_ice 2-5")],
}


def tables() -> dict[str, list[tuple]]:
    out = {"treasure": long_list(TREASURE), "treasure_rare": long_list(RARE),
           "sack": [some(4, 6, "f:gingerbread_cookie 3-6", "f:marshmallow 3-6", "f:small_red_lollipop 1-3", "f:small_green_lollipop 1-3", "f:peppermint_bark 3-6", "sweet_berries 3-6", "f:crystal_berries 2-4", "f:party_popper 1-3",
                         "emerald 1-3", "gold_nugget 3-9", "f:toy_block_c 1-2", "f:sparkler 1-3", "f:aurora_dust 1-3"),
                    some(1, 1, "f:raw_aurora_star @5", "f:snowman_plushie @7", "f:reindeer_plushie @7", "f:brass_sleigh_bell @7", "diamond @4", "f:golden_truffle @6")],
           # what Santa's helper finds on top: small things, and never a star
           "santas_helper": [some(1, 1, "f:gingerbread_cookie 2-4", "f:hot_cocoa_mug", "f:candy_cane_arrow 4-8", "f:snowball_grenade 1-3", "emerald 1-2", "experience_bottle 1-2", "f:clockwork_scrap 1-3", "golden_carrot 2-4", "f:marshmallow 3-6",
                                  "firework_rocket 2-4", "f:thermal_knit_yarn 1-3", "gold_ingot 1-2", "f:sparkler 2-4", "f:party_popper 1-2", "diamond @2", "golden_apple @3")]}
    for prefix, group in (("house", HOUSES), ("feast", FEASTS), ("kit", KITS), ("lost", LOST), ("map", MAPS), ("giant", GIANTS)):
        out |= {f"{prefix}_{k}": v for k, v in group.items()}
    return out
