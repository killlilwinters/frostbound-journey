"""How the recipes of the mod get into the recipe book: writes data/frostbound/advancement/recipes from the recipes themselves.

As in the original game, holding what is characteristic of a recipe unlocks it, never the sticks and the string that everybody has.
Most recipes need no word about that. Where several ingredients are characteristic, say in WHEN which one counts.
gen_assets.py calls this. After a change in one of the other generators:

    python -I tools/assets/unlock.py          (with --list it also prints what every item unlocks)
"""
from __future__ import annotations

import json
import re
import sys
from collections import defaultdict
from pathlib import Path

DATA = Path(__file__).resolve().parents[2] / "src/main/resources/data/frostbound"
OUT = DATA / "advancement/recipes"
MC, FB = "minecraft:", "frostbound:"
MOST = 21                           # recipes that one thing unlocks; the most in the original game (cobbled deepslate)
NO_BOOK = {MC + "brewing"}          # the game itself never shows these in a book

# Things that say nothing about a recipe as long as something else is in it. If there is nothing else, the one that stands last here says the most.
PLAIN = """stick string paper torch iron_nugget gold_nugget copper_nugget dirt glass #planks #wooden_slabs spruce_planks spruce_slab sugar glass_bottle
    snowball iron_ingot copper_ingot gold_ingot redstone iron_chain glowstone_dust diamond
    white_dye red_dye orange_dye yellow_dye lime_dye green_dye light_blue_dye blue_dye purple_dye pink_dye""".split()

# Recipe (a whole-name pattern): what unlocks it, any of these. Names without a namespace are the mod's if it has such an item.
WHEN = {
    # The first snowball in a new world tells how to stay warm and how to get along in the snow.
    "snowshoes": "string snowball",
    "sled": "lantern snowball",
    "fur_trapper_hat|fur_lined_(parka|trousers|boots)": "leather rabbit_hide snowball",
    "red_pom_pom_beanie": "#wool snowball",
    "santa_hat|elf_cap|woolen_ear_flap_hat": "#wool",
    "festive_scarf": "red_wool green_wool",
    # and the first fire what to warm up with
    "hearth_brazier": "coal_block campfire",
    "empty_mug": "brick campfire",
    "cocoa_cauldron": "cocoa_beans empty_mug campfire",
    "hot_cocoa_mug": "hot_cocoa_bucket empty_mug",
    "hot_cocoa_mug_from_chocolate": "chocolate_bucket empty_mug",
    "mulled_cider": "sweet_berries apple",
    "roast_goose": "cooked_chicken",
    "gingerbread_cookie": "wheat honey_bottle",
    "marshmallow": "sugar egg",
    "campfire_smore": "marshmallow graham_wafer cocoa_ingot",
    "cocoa_ingot": "cocoa_beans chocolate_bucket",
    "golden_truffle": "truffle_shard",
    "sugar_rush_elixir": "syrup_bucket",
    "mint_rush_tonic": "peppermint_spring_bucket",
    # sweets are made of sugar, whatever their color
    "red_candy_block|white_candy_block|small_[a-z]+_lollipop": "sugar",
    "candy_cane_block": "red_candy_block white_candy_block",
    "candy_cane_(pickaxe|battleaxe)": "aurora_star_ingot crystallized_sugar_shard",
    "tempered_chocolate_bricks": "chocolate_bricks",
    "mill_wheel": "dark_chocolate_planks",
    "sugar_spinner": "redstone sugar",
    "sweet_conveyor": "redstone",
    # colored glass by the glass, glass with a light in it by the light
    "[a-z_]+_ornament_glass|frosted_greenhouse_glass": "glass",
    "illuminated_stained_glass_[a-z_]+": "glowstone_dust",
    "ice_lantern": "packed_ice ice",
    "range_target": "red_dye",
    "winter_market_stall": "red_wool",
    "evergreen_wreath|festive_garland": "sweet_berries",
    "carved_holiday_pumpkin": "carved_pumpkin",
    "firework_workbench": "gunpowder firework_rocket",
    "festive_locomotive": "minecart",
    "gallery_bell": "gold_block",
    "high_striker": "target",
    "mossy_archive_bookshelf": "book",
    "star_chart_tile": "lapis_lazuli",
    "cathedral_mossy_ashlar": "mossy_cobblestone",
    # one great thing made of many finds: the find that matters
    "charm_of_the_bloom": "luminous_bellflower_petals frost_crocus",
    "abyssal_frost_charm": "sea_pearl_core",
    "aurora_prismatic_glowstone|frost_coral_chandelier": "cyan_frost_coral_shard magenta_frost_coral_shard pearl_frost_coral_shard violet_frost_coral_shard",
    "sanctuary_candle_shrine": "enchanted_beeswax",
    "solstice_chandelier": "ice_solstice_shard",
    "aurora_lamp_cradle": "clockwork_brass",
    "clockwork_heart": "clockwork_heart_blueprint",
    "steam_vent": "brass_pipe",
    "vault_rib": "vault_plate",
    "brass_telescope": "observatory_lens_glass",
    "astrolabe_compass": "star_chart_tile",
    "elf_gift_crate": "cloud_wool peppermint_crystals",
    "eye_of_the_solstice": "ice_blaze_powder",
}

TOOLS = {"sled", "snowshoes", "flare", "flare_gun", "north_star_compass", "astrolabe_compass", "candy_cane_pickaxe"}
FOLDER = {"building": "building_blocks", "blocks": "building_blocks", "redstone": "redstone", "food": "food"}


def ingredients(recipe: dict) -> list:
    if "key" in recipe:
        return list(recipe["key"].values())
    if "ingredients" in recipe:
        return recipe["ingredients"]
    # The ingot makes the armor; the template and the old armor only go with it.
    return [recipe.get("ingredient", recipe.get("addition"))]


def telling(name: str, recipe: dict, items: set[str]) -> list:
    rules = [then for which, then in WHEN.items() if re.fullmatch(which, name)]
    if len(rules) > 1:
        sys.exit(f"unlock.py: more than one line in WHEN speaks of {name}")
    if rules:
        return [x.replace("#", "#" + MC) if x[0] == "#" else (FB if x in items else MC) + x for x in rules[0].split()]
    parts = []
    for part in ingredients(recipe):
        if part not in parts:
            parts.append(part)
    own = [p for p in parts if FB in str(p)]
    good = own or [p for p in parts if str(p).replace(MC, "") not in PLAIN] or [max(parts, key=lambda p: PLAIN.index(p.replace(MC, "")))]
    if len(good) != 1:
        sys.exit(f"unlock.py: what unlocks {name}? Any of {good} could. Say it in WHEN")
    return good


def folder(name: str, recipe: dict, result: str, foods: set[str]) -> str:
    category = recipe.get("category", "misc")
    if result in foods:
        return "food"
    if name in TOOLS:
        return "tools"
    if category == "equipment" or "smithing" in recipe["type"]:
        return "combat"
    if recipe["type"] == MC + "stonecutting":
        return "building_blocks"
    block = (DATA / f"loot_table/blocks/{result.removeprefix(FB)}.json").exists()
    return FOLDER.get(category) or ("decorations" if block else "misc")


def main(show: bool = False) -> None:
    recipes = {p.relative_to(DATA / "recipe").with_suffix("").as_posix(): json.loads(p.read_text(encoding="utf-8")) for p in sorted((DATA / "recipe").rglob("*.json"))}
    items = {p.stem for p in (DATA.parents[1] / "assets/frostbound/items").glob("*.json")}
    foods = set(json.loads((DATA / "data_maps/item/warming_food.json").read_text(encoding="utf-8"))["values"])
    unlocks, written = defaultdict(list), set()
    for name, recipe in recipes.items():
        if recipe["type"] in NO_BOOK:
            continue
        criteria = {"has_the_recipe": {"trigger": MC + "recipe_unlocked", "conditions": {"recipes": FB + name}}}
        for what in telling(name, recipe, items):
            many = isinstance(what, list)
            label = "one_of_them" if many else what.split(":")[1].replace("/", "_")
            criteria["has_" + label] = {"trigger": MC + "inventory_changed", "conditions": {"items": [{"items": what}]}}
            unlocks[" or ".join(what) if many else what].append(name)
        file = OUT / folder(name, recipe, recipe["result"]["id"], foods) / (name + ".json")
        file.parent.mkdir(parents=True, exist_ok=True)
        file.write_text(json.dumps({"parent": MC + "recipes/root", "criteria": criteria, "requirements": [list(criteria)], "rewards": {"recipes": [FB + name]}}, indent=2) + "\n",
                        encoding="utf-8", newline="\n")
        written.add(file)
    for file in set(OUT.rglob("*.json")) - written:
        file.unlink()               # its recipe is gone or stands elsewhere now; a world does not even load with an unlock of a missing recipe
    for which in WHEN:
        if not any(re.fullmatch(which, name) for name in recipes):
            sys.exit(f"unlock.py: WHEN speaks of {which}, and there is no such recipe")
    ranked = sorted(unlocks.items(), key=lambda one: (-len(one[1]), one[0]))
    if show:
        for what, names in ranked:
            print(len(names), what, *names)
    if len(ranked[0][1]) > MOST:
        sys.exit(f"unlock.py: {ranked[0][0]} unlocks {len(ranked[0][1])} recipes at once")
    print(f"{len(written)} recipes are unlocked by {len(unlocks)} things; the most by {ranked[0][0]} ({len(ranked[0][1])})")


if __name__ == "__main__":
    main("--list" in sys.argv)
