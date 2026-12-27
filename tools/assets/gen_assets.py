"""Generates client assets + server data JSON for Frostbound blocks/items.

Single source of truth for block/item data: the BLOCKS / ITEMS tables below.
The Java registrations in dev.frostbound.registry.ModBlocks / ModItems must
use the same ids. Run:

    python -I tools/assets/gen_assets.py
"""
from __future__ import annotations

import json
import os
import subprocess
import sys
from dataclasses import dataclass, field

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import burning  # noqa: E402
import unlock  # noqa: E402
import tale_assets as tales  # noqa: E402
from boxmodel import box  # noqa: E402

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
RES = os.path.join(ROOT, "src", "main", "resources")
ASSETS = os.path.join(RES, "assets", "frostbound")
DATA = os.path.join(RES, "data")
NS = "frostbound"


@dataclass
class B:
    id: str
    name: str
    # cube | gift | icing | column | cube_bt | cross | cluster | lantern | carpet | fluid
    model: str = "cube"
    tool: str | None = "pickaxe"     # mineable/<tool>
    tier: str | None = None          # needs_stone_tool / needs_iron_tool / needs_diamond_tool
    # self | none | scrap | ore:<item> | silk:<fallback item or ''> | cluster:<shard> | leaves | shears | crop:<item>:<min>:<max>
    loot: str = "self"
    tags: list[str] = field(default_factory=list)
    item_tags: list[str] = field(default_factory=list)
    tex: dict[str, str] = field(default_factory=dict)   # texture overrides for multi-texture models
    item: bool = True


LOGS = ["minecraft:logs", "minecraft:logs_that_burn"]
SNOWY = [f"{NS}:supports_frost_plants", f"{NS}:feature_ground"]

FLAVOURS = ("red", "orange", "yellow", "green", "blue", "purple", "pink")      # of the lollipops

BLOCKS: list[B] = [
    # ---- Aurora Star progression
    B("aurora_star_ore", "Aurora Star Ore", model="aurora_ore", tier="needs_iron_tool", loot="ore:raw_aurora_star"),
    B("deepslate_aurora_star_ore", "Deepslate Aurora Star Ore", model="aurora_ore", tier="needs_iron_tool", loot="ore:raw_aurora_star"),
    B("aurora_star_block", "Aurora Star Block", tier="needs_iron_tool", tags=["minecraft:beacon_base_blocks"]),
    # ---- Lucky Gifts: breaking without Silk Touch opens the gift (GiftBlock), so loot is silk-only
    B("red_gift_block", "Gift Block [Balanced]", model="gift", tool="axe", loot="silk:", tags=[f"{NS}:gifts"]),
    B("green_gift_block", "Gift Block [Supplies]", model="gift", tool="axe", loot="silk:", tags=[f"{NS}:gifts"]),
    B("blue_gift_block", "Gift Block [Chaos]", model="gift", tool="axe", loot="silk:", tags=[f"{NS}:gifts"]),
    B("gold_gift_block", "Gift Block [Jackpot]", model="gift", tool="axe", loot="silk:", tags=[f"{NS}:gifts"]),
    # ---- Candy Cane & Gingerbread Canyon
    B("peppermint_log", "Peppermint Log", model="column", tool="axe", tags=LOGS, item_tags=LOGS),
    B("stripped_peppermint_log", "Stripped Peppermint Log", model="column", tool="axe", tags=LOGS, item_tags=LOGS),
    B("peppermint_planks", "Peppermint Planks", tool="axe", tags=["minecraft:planks"], item_tags=["minecraft:planks"]),
    B("peppermint_leaves", "Peppermint Leaves", tool="hoe", loot="leaves", tags=["minecraft:leaves"], item_tags=["minecraft:leaves"]),
    B("candy_cane_block", "Candy Cane Block", tags=[f"{NS}:feature_ground"]),
    B("red_candy_block", "Red Hard Candy", tags=[f"{NS}:feature_ground"]),
    B("white_candy_block", "White Hard Candy", tags=[f"{NS}:feature_ground"]),
    B("white_icing_block", "White Icing Block", tool="shovel", tags=SNOWY),
    B("cherry_syrup_ice", "Cherry Syrup Ice", model="varied", tags=["minecraft:ice"]),
    *(B(f"lollipop_{c}_swirl", f"{c.title()} Lollipop Swirl", model="glow_cube", loot=f"candy:small_{c}_lollipop") for c in FLAVOURS),
    *(B(f"small_{c}_lollipop", f"{c.title()} Lollipop", model="glow_cross", tool=None) for c in FLAVOURS),
    B("candy_stick", "Candy Stick", model="column"),
    B("candy_cane_sprout", "Candy Cane", model="cross", tool=None),
    B("peppermint_toadstool", "Peppermint Toadstool", model="cross", tool=None),
    B("frosted_fern", "Frosted Fern", model="cross", tool=None, loot="shears"),
    B("icing_snow", "White Icing Snow", model="icing", tool="shovel", tags=SNOWY),
    B("gingerbread_stone", "Gingerbread Stone", model="varied", tags=SNOWY),
    B("gingerbread_bricks", "Gingerbread Bricks"),
    # ---- Gingerbread & Hot Cocoa Canyon
    B("wafer_block", "Wafer Block", model="column", tool="axe"),
    B("chocolate_bricks", "Chocolate Bricks"),
    B("cracked_chocolate_bricks", "Cracked Chocolate Bricks"),
    B("icing_drip", "Icing Drip", model="cross", tool="shovel"),
    B("red_gumdrop_block", "Red Gumdrop Block", tool="shovel"),
    B("lime_gumdrop_block", "Lime Gumdrop Block", tool="shovel"),
    B("purple_gumdrop_block", "Purple Gumdrop Block", tool="shovel"),
    B("yellow_gumdrop_block", "Yellow Gumdrop Block", tool="shovel"),
    B("hot_cocoa", "Hot Cocoa", model="fluid", tool=None, loot="none", item=False),
    # ---- Shattered Ornament Peaks
    B("gold_veined_ice", "Gold-Veined Ice", model="varied", tags=["minecraft:ice", f"{NS}:feature_ground"]),
    *(B(f"{c}_ornament_glass", f"{c.replace('_', ' ').title()} Ornament Glass", model="lit_glass", tool=None, loot="silk:")
      for c in ("red", "orange", "gold", "green", "light_blue", "blue", "purple", "pink", "white")),
    B("ornament_cap", "Ornament Cap", tier="needs_stone_tool"),
    B("crystal_berry_bush", "Crystal Berry Bush", model="cross", tool=None, loot="crop:crystal_berries:1:3"),
    B("ruby_solstice_crystal_block", "Ruby Solstice Crystal", model="glow", loot="silk:", tags=["minecraft:crystal_sound_blocks", f"{NS}:solstice_crystals"]),
    B("emerald_solstice_crystal_block", "Emerald Solstice Crystal", model="glow", loot="silk:", tags=["minecraft:crystal_sound_blocks", f"{NS}:solstice_crystals"]),
    B("ice_solstice_crystal_block", "Ice-Cyan Solstice Crystal", model="glow", loot="silk:", tags=["minecraft:crystal_sound_blocks", f"{NS}:solstice_crystals"]),
    B("gold_solstice_crystal_block", "Warm-Gold Solstice Crystal", model="glow", loot="silk:", tags=["minecraft:crystal_sound_blocks", f"{NS}:solstice_crystals"]),
    B("ruby_crystal_cluster", "Ruby Crystal Cluster", model="cluster", loot="cluster:ruby_solstice_shard"),
    B("emerald_crystal_cluster", "Emerald Crystal Cluster", model="cluster", loot="cluster:emerald_solstice_shard"),
    B("ice_crystal_cluster", "Ice-Cyan Crystal Cluster", model="cluster", loot="cluster:ice_solstice_shard"),
    B("gold_crystal_cluster", "Warm-Gold Crystal Cluster", model="cluster", loot="cluster:gold_solstice_shard"),
    # ---- Clockwork Frostwood Gorge
    B("brass_block", "Brass Block", tier="needs_stone_tool"),
    B("clockwork_block", "Clockwork Block", tier="needs_stone_tool", loot="scrap"),
    B("weathered_clockwork_block", "Weathered Clockwork Block", tier="needs_stone_tool", loot="scrap"),
    B("brass_pipe", "Brass Pipe", model="pipe", tier="needs_stone_tool"),
    B("steam_vent", "Steam Vent", model="vent", tier="needs_stone_tool", tags=[f"{NS}:warmth_sources"]),
    B("fairy_light_spruce_leaves", "Twinkle-Light Spruce Leaves", model="trimmed_leaves", tool="hoe", loot="leaves", tags=["minecraft:leaves"],
      item_tags=["minecraft:leaves"]),
    # ---- Starlight Tinsel Canopy
    B("gold_tinsel_vine", "Gold Tinsel Vine", model="cross", tool=None, tags=["minecraft:climbable"]),
    B("silver_tinsel_vine", "Silver Tinsel Vine", model="cross", tool=None, tags=["minecraft:climbable"]),
    B("starlight_lantern_fruit", "Starlight Lantern Fruit", model="cross", tool=None, loot="crop:starlight_fruit:1:2"),
    B("frost_poinsettia", "Frost Poinsettia", model="cross", tool=None),
    # ---- Midnight Astral Snowfield
    B("indigo_snow_block", "Indigo Snow", model="varied", tool="shovel", tags=SNOWY),
    B("mirror_ice", "Mirror Ice", model="varied", tags=["minecraft:ice"]),
    B("prism_crystal_block", "Prism Crystal", model="prism", tags=["minecraft:crystal_sound_blocks"]),
    B("runic_deepslate", "Runic Deepslate", model="varied", tier="needs_stone_tool"),
    B("star_lantern", "Star Lantern", model="lantern"),
    # ---- Frozen Toybox Valley
    B("toy_block_a", "Toy Block (A)", tool="axe"),
    B("toy_block_b", "Toy Block (B)", tool="axe"),
    B("toy_block_c", "Toy Block (C)", tool="axe"),
    B("toy_block_d", "Toy Block (D)", tool="axe"),
    B("giant_toy_block", "Giant Toy Block", model="giant_toy", tool="axe", loot="toy", item=False),
    B("red_toy_planks", "Red Toy Planks", tool="axe", tags=["minecraft:planks"], item_tags=["minecraft:planks"]),
    B("blue_toy_planks", "Blue Toy Planks", tool="axe", tags=["minecraft:planks"], item_tags=["minecraft:planks"]),
    B("yellow_toy_planks", "Yellow Toy Planks", tool="axe", tags=["minecraft:planks"], item_tags=["minecraft:planks"]),
    B("cream_toy_planks", "Cream Toy Planks", tool="axe", tags=["minecraft:planks"], item_tags=["minecraft:planks"]),
    # ---- Gift Tundra
    B("holly_bush", "Holly Bush", tool="hoe", loot="leaves", tags=["minecraft:leaves"], item_tags=["minecraft:leaves"]),
    B("ornament_spruce_leaves", "Ornament Spruce Leaves", model="trimmed_leaves", tool="hoe", loot="leaves", tags=["minecraft:leaves"],
      item_tags=["minecraft:leaves"]),
    # ---- Aurora Glacier
    B("ice_lantern", "Ice Lantern", model="lantern"),
    # ---- Lights for the eaves
    B("string_lights", "String Lights", model="strings", tool=None, loot="strings"),
    B("colored_string_lights", "Colored String Lights", model="strings", tool=None, loot="strings"),
    # ---- Solstice Crystal Caverns
    B("aurora_moss_block", "Aurora Moss Block", model="moss", tool="hoe", tags=SNOWY),
    B("aurora_moss_carpet", "Aurora Moss Carpet", model="carpet", tool="hoe", tex={"wool": "aurora_moss_block"}),
    B("cryo_glowstone", "Cryo-Blue Glowstone", tool=None),
    # ---- Santa's Cloud Realm
    B("cloud_block", "Solidified Cloud", tool="shovel"),
    *tales.blocks(B),
]

ITEMS: list[tuple[str, str]] = [
    ("raw_aurora_star", "Raw Aurora Star"),
    ("aurora_star_ingot", "Aurora Star Ingot"),
    ("ruby_solstice_shard", "Ruby Solstice Shard"),
    ("emerald_solstice_shard", "Emerald Solstice Shard"),
    ("ice_solstice_shard", "Ice-Cyan Solstice Shard"),
    ("gold_solstice_shard", "Warm-Gold Solstice Shard"),
    ("clockwork_scrap", "Clockwork Scrap"),
    ("peppermint_bark", "Peppermint Bark"),
    ("crystal_berries", "Crystal Berries"),
    ("starlight_fruit", "Starlight Fruit"),
    ("hot_cocoa_bucket", "Hot Cocoa Bucket"),
    ("festive_fair_token", "Festive Fair Token"),
    ("empty_mug", "Empty Mug"),
    ("hot_cocoa_mug", "Mug of Hot Cocoa"),
    # comfort food (warmth values: data/frostbound/data_maps/item/warming_food.json)
    ("gingerbread_cookie", "Gingerbread Cookie"),
    ("roast_goose", "Roast Goose"),
    ("mulled_cider", "Mulled Cider"),
    # winter gear (insulation values: data/frostbound/data_maps/item/insulation.json)
    ("red_pom_pom_beanie", "Red Pom-Pom Beanie"),
    ("santa_hat", "Santa Hat"),
    ("fur_trapper_hat", "Fur Trapper Hat"),
    ("elf_cap", "Elf Cap"),
    ("woolen_ear_flap_hat", "Woolen Ear-Flap Hat"),
    ("fur_lined_parka", "Fur-Lined Parka"),
    ("fur_lined_trousers", "Fur-Lined Pants"),
    ("fur_lined_boots", "Fur-Lined Boots"),
    ("snowshoes", "Snowshoes"),
    ("aurora_upgrade_smithing_template", "Aurora Upgrade Smithing Template"),
    ("aurora_infused_helmet", "Aurora-Infused Helmet"),
    ("aurora_infused_chestplate", "Aurora-Infused Chestplate"),
    ("aurora_infused_leggings", "Aurora-Infused Leggings"),
    ("aurora_infused_boots", "Aurora-Infused Boots"),
    ("winter_charm", "Winter Charm"),
    *tales.ITEMS,
]

HATS = ["red_pom_pom_beanie", "santa_hat", "fur_trapper_hat", "elf_cap", "woolen_ear_flap_hat"]
FUR_SET = ["fur_lined_parka", "fur_lined_trousers", "fur_lined_boots"]
AURORA_SET = ["aurora_infused_helmet", "aurora_infused_chestplate", "aurora_infused_leggings", "aurora_infused_boots"]

EXTRA_LANG = {
    "itemGroup.frostbound": "The Frostbound Journey",
    "effect.frostbound.cozy_regeneration": "Cozy Regeneration",
    "fluid_type.frostbound.hot_cocoa": "Hot Cocoa",
    "frostbound.blizzard.bar": "\u2744 BLIZZARD IN PROGRESS \u2744",
    "frostbound.blizzard.start": "\u00a7bThe wind is rising... a blizzard rolls in. Get indoors or get warm.",
    "frostbound.blizzard.start_scenic": "\u00a77A gentle blizzard drifts across the land.",
    "frostbound.blizzard.end": "\u00a7eThe blizzard dies down with the dawn.",
    "subtitles.frostbound.ambient.blizzard.wind": "Blizzard howls",
    "subtitles.frostbound.ambient.blizzard.wind_muffled": "Wind roars outside",
    "subtitles.frostbound.ambient.blizzard.gust": "Wind gusts",
    "subtitles.frostbound.player.frostbite": "Frostbite bites",
    "death.attack.freeze.frostbound": "%1$s froze in the blizzard",
    "item.frostbound.aurora_upgrade_smithing_template.desc": "Aurora Upgrade",
    "item.frostbound.winter_charm.desc": "Carried: 20% less warmth lost to the cold",
    "effect.frostbound.frost_resistance": "Frost Resistance",
    "item.minecraft.potion.effect.frost_resistance": "Potion of Frost Resistance",
    "item.minecraft.splash_potion.effect.frost_resistance": "Splash Potion of Frost Resistance",
    "item.minecraft.lingering_potion.effect.frost_resistance": "Lingering Potion of Frost Resistance",
    "item.minecraft.tipped_arrow.effect.frost_resistance": "Arrow of Frost Resistance",
    **tales.LANG,
}


def w(path: str, obj: object) -> None:
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2)
        f.write("\n")


def tex(name: str) -> str:
    return f"{NS}:block/{name}"


def ref(name: str) -> str:
    return f"{NS}:block/{name}"


def single(b: B) -> dict:
    return {"variants": {"": {"model": ref(b.id)}}}


# --------------------------------------------------------------------------- models
def glowing_cube(texture: str, light: int) -> dict:
    return {"parent": "minecraft:block/block", "textures": {"all": texture, "particle": texture}, "elements": [
        {"from": [0, 0, 0], "to": [16, 16, 16], "light_emission": light,
         "faces": {d: {"uv": [0, 0, 16, 16], "texture": "#all", "cullface": d} for d in ("up", "down", "north", "south", "west", "east")}}]}


def block_models(b: B) -> None:
    m = os.path.join(ASSETS, "models", "block")
    bs = os.path.join(ASSETS, "blockstates", b.id + ".json")
    item_model = tales.model(b, sys.modules[__name__]) or ref(b.id)
    if b.model in tales.MODELS:
        pass
    elif b.model == "gift":
        w(os.path.join(m, b.id + ".json"), {"parent": "minecraft:block/cube_bottom_top", "textures": {
            "top": tex(b.id + "_top"), "bottom": tex(b.id + "_bottom"), "side": tex(b.id + "_side")}})
        w(bs, single(b))
    elif b.model == "joined":                                                # glass that becomes one window with the glass beside it: JoinedGlassModel, and five textures
        w(os.path.join(m, b.id + ".json"), {"parent": "minecraft:block/cube_all", "textures": {"all": tex(b.id)}})
        w(bs, {"variants": {"": {"type": f"{NS}:joined_glass", "texture": tex(b.id)}}})
    elif b.model == "icing":
        w(os.path.join(m, b.id + ".json"), {"parent": "minecraft:block/cube_bottom_top", "textures": {
            "top": tex("icing_snow"), "bottom": tex("gingerbread_stone"), "side": tex("icing_snow_side")}})
        w(bs, single(b))
    elif b.model == "cube_bt":
        w(os.path.join(m, b.id + ".json"), {"parent": "minecraft:block/cube_bottom_top", "textures": {
            k: tex(v) for k, v in b.tex.items()}})
        w(bs, single(b))
    elif b.model == "column":
        t = {"end": tex(b.id + "_top"), "side": tex(b.id)}
        w(os.path.join(m, b.id + ".json"), {"parent": "minecraft:block/cube_column", "textures": t})
        w(os.path.join(m, b.id + "_horizontal.json"), {"parent": "minecraft:block/cube_column_horizontal", "textures": t})
        mdl, hor = ref(b.id), ref(b.id + "_horizontal")
        w(bs, {"variants": {"axis=y": {"model": mdl}, "axis=z": {"model": hor, "x": 90},
                            "axis=x": {"model": hor, "x": 90, "y": 90}}})
    elif b.model in ("pipe", "vent"):
        pipework(b, m, bs)
    elif b.model == "varied":                       # four textures, so a wide sheet shows no grid; never turned, or their strokes run every way
        names = [b.id + (f"_{k}" if k else "") for k in range(4)]
        for name in names:
            w(os.path.join(m, name + ".json"), {"parent": "minecraft:block/cube_all", "textures": {"all": tex(name)}})
        w(bs, {"variants": {"": [{"model": ref(name)} for name in names]}})
    elif b.model == "trimmed_leaves":               # boughs with lights or baubles on them, in three cuts
        for k in range(3):
            w(os.path.join(m, b.id + (f"_{k}" if k else "") + ".json"), {"parent": "minecraft:block/cube_all", "textures": {"all": tex(b.id + (f"_{k}" if k else ""))}})
        w(bs, {"variants": {"": [{"model": ref(b.id + (f"_{k}" if k else ""))} for k in range(3)]}})
    elif b.model == "glow":
        # The sides are darker by their textures, not by the game: so the stars stay white all round.
        side = {"up": "top", "north": "front", "south": "front", "west": "side", "east": "side", "down": "side"}
        w(os.path.join(m, b.id + ".json"), {"parent": "minecraft:block/block", "textures": {
            "particle": tex(b.id), "top": tex(b.id), "front": tex(b.id + "_front"), "side": tex(b.id + "_side")}, "elements": [
            {"from": [0, 0, 0], "to": [16, 16, 16], "light_emission": 15, "shade_direction_override": "up",
             "faces": {d: {"uv": [0, 0, 16, 16], "texture": "#" + t, "cullface": d} for d, t in side.items()}}]})
        w(bs, single(b))
    elif b.model == "lit_glass":                    # glass that keeps its colour in the dark
        w(os.path.join(m, b.id + ".json"), glowing_cube(tex(b.id), 9))
        w(bs, single(b))
    elif b.model == "aurora_ore":                   # the game's own rock, and crystals that shine a little by themselves
        deep = b.id.startswith("deepslate")
        rock = "minecraft:block/deepslate" if deep else "minecraft:block/stone"
        cube = lambda key, **more: {"from": [0, 0, 0], "to": [16, 16, 16], **more, "faces": {  # noqa: E731
            d: {"uv": [0, 0, 16, 16], "texture": key if key != "#rock" or d not in ("up", "down") else "#rock_top", "cullface": d}
            for d in ("up", "down", "north", "south", "west", "east")}}
        w(os.path.join(m, b.id + ".json"), {"parent": "minecraft:block/block", "textures": {
            "particle": rock, "rock": rock, "rock_top": rock + ("_top" if deep else ""), "shadow": tex(b.id + "_shadow"), "specks": tex("aurora_star_ore_specks")},
            "elements": [cube("#rock"), cube("#shadow"), cube("#specks", light_emission=8)]})
        w(bs, single(b))
    elif b.model == "moss":                         # teal, with some green and blue tufts in it
        for k in range(3):
            w(os.path.join(m, b.id + (f"_{k}" if k else "") + ".json"), glowing_cube(tex(b.id + (f"_{k}" if k else "")), 7))
        w(bs, {"variants": {"": [{"model": ref(b.id + (f"_{k}" if k else "")), "weight": n} for k, n in enumerate((4, 2, 1))]}})
    elif b.model == "prism":                        # every block takes one of five pastel hues
        for k in range(5):
            w(os.path.join(m, b.id + (f"_{k}" if k else "") + ".json"), glowing_cube(tex(b.id + (f"_{k}" if k else "")), 11))
        w(bs, {"variants": {"": [{"model": ref(b.id + (f"_{k}" if k else ""))} for k in range(5)]}})
    elif b.model == "glow_cube":                    # lit=true shines in the dark
        w(os.path.join(m, b.id + ".json"), {"parent": "minecraft:block/cube_all", "textures": {"all": tex(b.id)}})
        w(os.path.join(m, b.id + "_lit.json"), glowing_cube(tex(b.id), 15))
        w(bs, {"variants": {"lit=false": {"model": ref(b.id)}, "lit=true": {"model": ref(b.id + "_lit")}}})
    elif b.model == "glow_cross":
        w(os.path.join(m, b.id + ".json"), {"parent": "minecraft:block/cross", "textures": {"cross": tex(b.id)}})
        w(os.path.join(m, b.id + "_lit.json"), {"parent": "minecraft:block/cross_emissive", "textures": {
            "cross": tex(b.id), "cross_emissive": tex(b.id + "_glow")}})
        w(bs, {"variants": {"lit=false": {"model": ref(b.id)}, "lit=true": {"model": ref(b.id + "_lit")}}})
        item_model = sweet_on_a_stick(b.id)
    elif b.model in ("cross", "cluster"):
        w(os.path.join(m, b.id + ".json"), {"parent": "minecraft:block/cross", "textures": {"cross": tex(b.id)}} if b.model == "cross" else
          {"parent": "minecraft:block/cross_emissive", "textures": {"cross": tex(b.id), "cross_emissive": tex(b.id)}})
        if b.model == "cross":
            w(bs, single(b))
        else:
            mdl = ref(b.id)
            w(bs, {"variants": {
                "facing=down": {"model": mdl, "x": 180}, "facing=east": {"model": mdl, "x": 90, "y": 90},
                "facing=north": {"model": mdl, "x": 90}, "facing=south": {"model": mdl, "x": 90, "y": 180},
                "facing=up": {"model": mdl}, "facing=west": {"model": mdl, "x": 90, "y": 270}}})
        item_model = sweet_on_a_stick(b.id) if b.id == "candy_cane_sprout" else generated_item(b.id, tex(b.id))
    elif b.model == "lantern":
        w(os.path.join(m, b.id + ".json"), {"parent": "minecraft:block/template_lantern", "textures": {"lantern": tex(b.id)}})
        w(os.path.join(m, b.id + "_hanging.json"), {"parent": "minecraft:block/template_hanging_lantern",
                                                     "textures": {"lantern": tex(b.id)}})
        w(bs, {"variants": {"hanging=false": {"model": ref(b.id)}, "hanging=true": {"model": ref(b.id + "_hanging")}}})
        item_model = generated_item(b.id, f"{NS}:item/{b.id}")
    elif b.model == "carpet":
        w(os.path.join(m, b.id + ".json"), {"parent": "minecraft:block/carpet", "textures": {"wool": tex(b.tex["wool"])}})
        w(bs, single(b))
    elif b.model == "strings":                      # one string on each side that has one: a dull wire and shining bulbs
        faces = lambda key: {d: {"uv": [0, 0, 16, 16] if d == "north" else [16, 0, 0, 16], "texture": key} for d in ("north", "south")}  # noqa: E731
        part = lambda key, **more: {"from": [0, 0, 0.6], "to": [16, 16, 0.6], "shade_direction_override": "up", **more, "faces": faces(key)}  # noqa: E731
        w(os.path.join(m, b.id + ".json"), {"ambientocclusion": False, "textures": {
            "particle": tex(b.id), "wire": tex("string_lights_wire"), "bulbs": tex(b.id)}, "elements": [part("#wire"), part("#bulbs", light_emission=15)]})
        w(bs, {"multipart": [{"apply": {"model": ref(b.id)} | ({"y": k * 90} if k else {}), "when": {d: "true"}}
                             for k, d in enumerate(("north", "east", "south", "west"))]})
        item_model = generated_item(b.id, f"{NS}:item/{b.id}")
    elif b.model == "giant_toy":
        giant_toy(b, m, bs)
    elif b.model == "fluid":
        w(os.path.join(m, b.id + ".json"), {"textures": {"particle": tex(b.tex.get("particle", b.id + "_still"))}})
        w(bs, single(b))
    else:
        w(os.path.join(m, b.id + ".json"), {"parent": "minecraft:block/cube_all", "textures": {"all": tex(b.id)}})
        w(bs, single(b))
    if b.item and item_model != "written":
        w(os.path.join(ASSETS, "items", b.id + ".json"), {"model": {"type": "minecraft:model", "model": item_model}})


# paint of each kind, with the letter on its north and south, its east and west, and its top and bottom sides
GIANT_TOYS = (("red", "aaa"), ("red", "cda"), ("blue", "bbb"), ("blue", "dab"), ("yellow", "bcc"), ("yellow", "ccb"))


def giant_toy(b: B, m: str, bs: str) -> None:
    """27 pieces whose outer sides each show their ninth of a 48 pixel painting; broken open they are bare oak inside."""
    third = 16 / 3
    for part in range(27):
        x, z, y = part % 3, part // 3 % 3, part // 9
        outer = {"north": (z == 0, 2 - x, 2 - y, "#z"), "south": (z == 2, x, 2 - y, "#z"), "west": (x == 0, z, 2 - y, "#x"),
                 "east": (x == 2, 2 - z, 2 - y, "#x"), "up": (y == 2, x, z, "#y"), "down": (y == 0, x, 2 - z, "#y")}
        faces = {side: ({"uv": [round(u * third, 4), round(v * third, 4), round((u + 1) * third, 4), round((v + 1) * third, 4)], "texture": t}
                        if out else {"uv": [0, 0, 16, 16], "texture": "#inside"}) | {"cullface": side} for side, (out, u, v, t) in outer.items()}
        w(os.path.join(m, "giant_toy", f"part_{part}.json"), {"parent": "minecraft:block/block", "textures": {
            "inside": "minecraft:block/oak_planks", "particle": "minecraft:block/oak_planks"},
            "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": faces}]})
        for kind, (paint, letters) in enumerate(GIANT_TOYS):
            w(os.path.join(m, "giant_toy", f"kind_{kind}_part_{part}.json"), {"parent": ref(f"giant_toy/part_{part}"), "textures": {
                axis: tex(f"giant_toy_{paint}_{c}") for axis, c in zip("zxy", letters)}})
    w(bs, {"variants": {f"kind={k},part={p}": {"model": ref(f"giant_toy/kind_{k}_part_{p}")} for k in range(6) for p in range(27)}})


def pipework(b: B, m: str, bs: str) -> None:
    """A 12 pixel pipe whose 14 pixel collars meet at every joint, its two kinds of elbow, and the flared mouth that lets the steam out."""
    pipe, collar, hole = "pipe", "collar", "hole"
    head = {"parent": "minecraft:block/block", "textures": {
        "particle": tex("brass_pipe"), pipe: tex("brass_pipe"), collar: tex("brass_pipe_collar"), hole: tex("brass_pipe_top")}}
    ring = {"up": box(collar, (1, 14, 1), (15, 16, 15), up=hole), "down": box(collar, (1, 0, 1), (15, 2, 15), down=hole),
            "north": box(collar, (1, 1, 0), (15, 15, 2), north=hole), "east": box(collar, (14, 1, 1), (16, 15, 15), east=hole)}
    if b.model == "vent":
        rim = [((0, 11, 0), (16, 16, 3)), ((0, 11, 13), (16, 16, 16)), ((0, 11, 3), (3, 16, 13)), ((13, 11, 3), (16, 16, 13))]
        w(os.path.join(m, b.id + ".json"), head | {"elements": [
            box(pipe, (2, 2, 2), (14, 11, 14), faces=("north", "south", "west", "east")), ring["down"],
            *(box(collar, *r) for r in rim), box("grate", (3, 11, 3), (13, 13, 13), faces=("up",))],
            "textures": head["textures"] | {"grate": tex("steam_vent_top")}})
        w(bs, single(b))
        return
    sides = ("north", "south", "west", "east")
    w(os.path.join(m, b.id + ".json"), head | {"elements": [box(pipe, (2, 2, 2), (14, 14, 14), faces=sides), ring["up"], ring["down"]]})
    # the outer edge of an elbow is stepped back, which is as round as a block can be
    w(os.path.join(m, b.id + "_elbow.json"), head | {"elements": [
        box(pipe, (2, 2, 2), (14, 14, 11)), box(pipe, (2, 5, 11), (14, 14, 14)), ring["up"], ring["north"]]})
    w(os.path.join(m, b.id + "_elbow_side.json"), head | {"elements": [
        box(pipe, (5, 2, 2), (14, 14, 14)), box(pipe, (2, 2, 2), (5, 14, 11)), ring["north"], ring["east"]]})
    mdl, up, side = ref(b.id), ref(b.id + "_elbow"), ref(b.id + "_elbow_side")
    turns = {"bend=none,axis=y": {"model": mdl}, "bend=none,axis=z": {"model": mdl, "x": 90}, "bend=none,axis=x": {"model": mdl, "x": 90, "y": 90}}
    for i, d in enumerate(("north", "east", "south", "west")):
        turns[f"bend=up_{d}"] = {"model": up, "y": 90 * i}
        turns[f"bend=down_{d}"] = {"model": up, "x": 180, "y": (90 * i + 180) % 360}
    for i, d in enumerate(("north_east", "south_east", "south_west", "north_west")):
        turns[f"bend={d}"] = {"model": side, "y": 90 * i}
    w(bs, {"variants": turns})


def generated_item(iid: str, layer0: str) -> str:
    w(os.path.join(ASSETS, "models", "item", iid + ".json"),
      {"parent": "minecraft:item/generated", "textures": {"layer0": layer0}})
    return f"{NS}:item/{iid}"


def sweet_on_a_stick(name: str) -> str:
    """A lollipop or a candy cane: a child holds it upright (LollipopLayer), and a picture that lies across would hang beside its own stick there."""
    model = lambda n: {"type": "minecraft:model", "model": generated_item(n, f"{NS}:item/{n}")}  # noqa: E731
    w(os.path.join(ASSETS, "items", name + ".json"), {"model": {
        "type": "minecraft:select", "property": "minecraft:display_context",
        "cases": [{"when": "none", "model": model(name + "_upright")}], "fallback": model(name)}})
    return "written"


def item_models(iid: str) -> None:
    if tales.sixth.item_model(iid, sys.modules[__name__]):
        return
    model = generated_item(iid, f"{NS}:item/{iid}")
    w(os.path.join(ASSETS, "items", iid + ".json"), {"model": {"type": "minecraft:model", "model": model}})


# --------------------------------------------------------------------------- loot
# 26.4 schema (entry/pool `condition`, entry `modifier` lists with `type`), checked against the
# vanilla stone/diamond_ore/oak_leaves/amethyst_cluster tables in the 26.4.1 jar.
SHEARS_OR_SILK = {"type": "minecraft:any_of", "terms": ["minecraft:tool/can_shear", "minecraft:tool/can_silk_touch"]}


def table(block: str, pools: list[dict]) -> dict:
    return {"type": "minecraft:block", "pools": pools, "random_sequence": block.replace(":", ":blocks/")}


def loot(b: B) -> None:
    if b.loot == "none":
        return
    path = os.path.join(DATA, NS, "loot_table", "blocks", b.id + ".json")
    me = f"{NS}:{b.id}"
    kind, _, arg = b.loot.partition(":")
    pools = tales.loot(b, sys.modules[__name__])
    if pools:
        w(path, table(me, pools))
    elif kind == "self":
        w(path, table(me, [{"condition": {"type": "minecraft:survives_explosion"},
                            "entries": [{"type": "minecraft:item", "name": me}], "rolls": 1}]))
    elif kind == "ore":
        w(path, table(me, [{"entries": [{"type": "minecraft:alternatives", "children": [
            {"type": "minecraft:item", "condition": "minecraft:tool/can_silk_touch", "name": me},
            {"type": "minecraft:item", "modifier": [
                # Fortune helps, but never so much that one drift pays for the whole portal (tools/balance/stars.py).
                {"type": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:binomial_with_bonus_count",
                 "parameters": {"extra": 0, "probability": 0.15}},
                {"type": "minecraft:explosion_decay"}], "name": f"{NS}:{arg}"}]}], "rolls": 1}]))
    elif kind == "candy":                           # like a melon: whole with silk touch, else it shatters into a bite or two
        w(path, table(me, [{"entries": [{"type": "minecraft:alternatives", "children": [
            {"type": "minecraft:item", "condition": "minecraft:tool/can_silk_touch", "name": me},
            {"type": "minecraft:item", "modifier": [
                {"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1, "max": 2}},
                {"type": "minecraft:apply_bonus", "enchantment": "minecraft:fortune",
                 "formula": "minecraft:uniform_bonus_count", "parameters": {"bonusMultiplier": 1}},
                {"type": "minecraft:limit_count", "limit": {"max": 4}},
                {"type": "minecraft:explosion_decay"}], "name": f"{NS}:{arg}"}]}], "rolls": 1}]))
    elif kind == "strings":
        w(path, table(me, [{"entries": [{"type": "minecraft:item", "name": me, "modifier": [
            *({"type": "minecraft:set_count", "add": True, "count": 1, "condition": {
                "type": "minecraft:match_block", "blocks": me, "state": {d: "true"}}} for d in ("north", "east", "south", "west")),
            {"type": "minecraft:set_count", "add": True, "count": -1}, {"type": "minecraft:explosion_decay"}]}], "rolls": 1}]))
    elif kind == "filled":                          # whatever somebody has put into it comes out too
        w(path, table(me, [{"condition": {"type": "minecraft:survives_explosion"}, "entries": [{"type": "minecraft:item", "name": me}], "rolls": 1},
                           {"condition": {"type": "minecraft:match_block", "blocks": me, "state": {"filled": "true"}}, "entries": [{"type": "minecraft:loot_table", "value": arg}], "rolls": 1}]))
    elif kind == "silk":
        w(path, table(me, [{"condition": "minecraft:tool/can_silk_touch",
                            "entries": [{"type": "minecraft:item", "name": me}], "rolls": 1}]))
    elif kind == "shears":
        w(path, table(me, [{"condition": SHEARS_OR_SILK, "entries": [{"type": "minecraft:item", "name": me}], "rolls": 1}]))
    elif kind == "leaves":
        w(path, table(me, [
            {"condition": SHEARS_OR_SILK, "entries": [{"type": "minecraft:item", "name": me}], "rolls": 1},
            {"condition": {"type": "minecraft:inverted", "term": SHEARS_OR_SILK}, "entries": [{
                "type": "minecraft:item", "name": "minecraft:stick",
                "condition": {"type": "minecraft:table_bonus", "enchantment": "minecraft:fortune",
                              "chances": [0.02, 0.022222223, 0.025, 0.033333335, 0.1]},
                "modifier": [{"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1, "max": 2}},
                             {"type": "minecraft:explosion_decay"}]}], "rolls": 1}]))
    elif kind == "cluster":
        w(path, table(me, [{"entries": [{"type": "minecraft:alternatives", "children": [
            {"type": "minecraft:item", "condition": "minecraft:tool/can_silk_touch", "name": me},
            {"type": "minecraft:item", "condition": {"type": "minecraft:match_tool",
                                                     "predicate": {"items": "#minecraft:cluster_max_harvestables"}},
             "modifier": [{"type": "minecraft:set_count", "count": 4},
                          {"type": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"}],
             "name": f"{NS}:{arg}"},
            {"type": "minecraft:item", "modifier": [{"type": "minecraft:set_count", "count": 2},
                                                    {"type": "minecraft:explosion_decay"}], "name": f"{NS}:{arg}"}]}],
            "rolls": 1}]))
    elif kind == "scrap":                           # like glowstone: whole with silk touch, else it falls into the pieces it is made of, never more than went in
        w(path, table(me, [{"entries": [{"type": "minecraft:alternatives", "children": [
            {"type": "minecraft:item", "condition": "minecraft:tool/can_silk_touch", "name": me},
            {"type": "minecraft:item", "modifier": [
                {"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 2, "max": 4}},
                {"type": "minecraft:apply_bonus", "enchantment": "minecraft:fortune",
                 "formula": "minecraft:uniform_bonus_count", "parameters": {"bonusMultiplier": 1}},
                {"type": "minecraft:limit_count", "limit": {"max": 4}},
                {"type": "minecraft:explosion_decay"}], "name": f"{NS}:clockwork_scrap"}]}], "rolls": 1}]))
    elif kind == "toy":
        w(path, table(me, [{"condition": {"type": "minecraft:survives_explosion"}, "entries": [{"type": "minecraft:alternatives", "children": [
            *({"type": "minecraft:item", "name": f"{NS}:{paint}_toy_planks", "condition": {
                "type": "minecraft:match_block", "blocks": me, "state": {"kind": str(k)}}}
              for k, (paint, _) in enumerate(GIANT_TOYS[:-1])),
            {"type": "minecraft:item", "name": f"{NS}:{GIANT_TOYS[-1][0]}_toy_planks"}]}], "rolls": 1}]))
    elif kind == "crop":
        item, lo, hi = arg.split(":")
        w(path, table(me, [
            {"condition": SHEARS_OR_SILK, "entries": [{"type": "minecraft:item", "name": me}], "rolls": 1},
            {"entries": [{"type": "minecraft:item", "name": f"{NS}:{item}", "modifier": [
                {"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": int(lo), "max": int(hi)}},
                {"type": "minecraft:apply_bonus", "enchantment": "minecraft:fortune",
                 "formula": "minecraft:uniform_bonus_count", "parameters": {"bonusMultiplier": 1}},
                {"type": "minecraft:explosion_decay"}]}], "rolls": 1}]))
    else:
        raise ValueError(b.loot)


def item_entry(item: str, weight: int, lo: int = 1, hi: int = 1, extra: list[dict] | None = None) -> dict:
    e: dict = {"type": "minecraft:item", "name": item, "weight": weight}
    mods: list[dict] = []
    if hi > 1 or lo != 1:
        mods.append({"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}})
    mods += extra or []
    if mods:
        e["modifier"] = mods
    return e


ENCH = [{"type": "minecraft:enchant_with_levels", "levels": {"type": "minecraft:uniform", "min": 10, "max": 30}}]
ENCH_HI = [{"type": "minecraft:enchant_with_levels", "levels": {"type": "minecraft:uniform", "min": 25, "max": 39}}]


def chest(seq: str, pools: list[tuple[int, int, list[dict]]]) -> dict:
    return {"type": "minecraft:chest", "pools": [
        {"rolls": {"type": "minecraft:uniform", "min": lo, "max": hi}, "entries": entries} for lo, hi, entries in pools],
        "random_sequence": seq}


def gift_loot() -> None:
    """Loot rolled by LuckyGifts: gifts/<tier>_good (supplies) and gifts/<tier>_gear (equipment)."""
    d = os.path.join(DATA, NS, "loot_table", "gifts")
    common = [
        item_entry("minecraft:cookie", 20, 4, 12), item_entry("minecraft:bread", 14, 3, 8),
        item_entry("minecraft:cooked_beef", 12, 3, 7), item_entry("minecraft:pumpkin_pie", 10, 2, 5),
        item_entry(f"{NS}:peppermint_bark", 14, 2, 6), item_entry("minecraft:torch", 14, 8, 24),
        item_entry("minecraft:coal", 12, 6, 16), item_entry("minecraft:iron_ingot", 10, 3, 8),
        item_entry("minecraft:gold_ingot", 6, 2, 6), item_entry("minecraft:snowball", 8, 8, 16),
        item_entry("minecraft:arrow", 8, 8, 24), item_entry("minecraft:campfire", 6, 1, 2),
        item_entry(f"{NS}:crystal_berries", 8, 3, 8), item_entry(f"{NS}:gingerbread_cookie", 12, 3, 9),
        item_entry(f"{NS}:marshmallow", 9, 3, 9), item_entry(f"{NS}:hot_cocoa_mug", 9), item_entry(f"{NS}:mulled_cider", 5),
        item_entry(f"{NS}:toasted_marshmallow_skewer", 7, 1, 4), item_entry(f"{NS}:caramel_apple", 6, 1, 3),
        item_entry(f"{NS}:candy_cane_arrow", 6, 4, 12), item_entry(f"{NS}:thermal_knit_yarn", 6, 2, 5),
        item_entry(f"{NS}:snowball_grenade", 5, 2, 5), item_entry(f"{NS}:string_lights", 5, 3, 8),
        item_entry(f"{NS}:gingerbread_bricks", 5, 12, 24), item_entry(f"{NS}:clockwork_scrap", 5, 2, 5),
        item_entry("minecraft:cooked_salmon", 8, 2, 6), item_entry("minecraft:baked_potato", 8, 3, 8),
        item_entry("minecraft:leather", 7, 2, 6), item_entry("minecraft:string", 6, 3, 9),
        item_entry("minecraft:spruce_log", 7, 8, 20), item_entry("minecraft:lantern", 6, 1, 4),
        item_entry("minecraft:redstone", 6, 6, 14), item_entry("minecraft:lapis_lazuli", 6, 4, 10),
        item_entry("minecraft:firework_rocket", 5, 3, 9), item_entry("minecraft:sweet_berries", 7, 4, 10),
    ]
    rich = [
        item_entry("minecraft:diamond", 8, 1, 3), item_entry("minecraft:emerald", 10, 3, 9),
        item_entry(f"{NS}:raw_aurora_star", 3), item_entry("minecraft:golden_apple", 6, 1, 2),
        item_entry("minecraft:experience_bottle", 8, 4, 10), item_entry("minecraft:name_tag", 3),
        item_entry("minecraft:saddle", 3), item_entry("minecraft:ender_pearl", 5, 2, 4),
        item_entry(f"{NS}:golden_truffle", 5, 1, 2), item_entry(f"{NS}:solstice_star", 4), item_entry(f"{NS}:gilded_relic", 3),
        item_entry(f"{NS}:celestial_star_crystal", 4, 1, 3), item_entry(f"{NS}:starlight_fruit", 5, 2, 4),
        item_entry(f"{NS}:snowshoes", 3), item_entry(f"{NS}:festive_scarf", 3), item_entry(f"{NS}:winter_charm", 2),
        item_entry("minecraft:golden_carrot", 5, 4, 9), item_entry("minecraft:amethyst_shard", 5, 4, 10),
        item_entry("minecraft:gold_ingot", 6, 5, 10), item_entry("minecraft:clock", 2), item_entry("minecraft:spyglass", 3),
    ]
    records = [item_entry(f"{NS}:music_disc_{song}", 2) for song in ("midnight_aurora", "peppermint_waltz", "clockwork_toybox")]
    gear = [
        item_entry(f"{NS}:icicle_blade", 8, extra=ENCH), item_entry(f"{NS}:crystalline_bow", 8, extra=ENCH),
        item_entry(f"{NS}:candy_cane_pickaxe", 7, extra=ENCH), item_entry(f"{NS}:rimed_cutlass", 6, extra=ENCH),
        item_entry(f"{NS}:gulch_longbow", 6, extra=ENCH), item_entry(f"{NS}:fur_lined_boots", 6), item_entry(f"{NS}:fur_lined_parka", 4),
        item_entry(f"{NS}:snowshoes", 5), item_entry("minecraft:copper_spear", 5, extra=ENCH), item_entry("minecraft:fishing_rod", 5, extra=ENCH),
        item_entry("minecraft:iron_sword", 12, extra=ENCH), item_entry("minecraft:iron_pickaxe", 12, extra=ENCH),
        item_entry("minecraft:iron_axe", 8, extra=ENCH), item_entry("minecraft:bow", 10, extra=ENCH),
        item_entry("minecraft:crossbow", 6, extra=ENCH), item_entry("minecraft:iron_helmet", 8, extra=ENCH),
        item_entry("minecraft:iron_chestplate", 6, extra=ENCH), item_entry("minecraft:iron_leggings", 6, extra=ENCH),
        item_entry("minecraft:iron_boots", 8, extra=ENCH), item_entry("minecraft:leather_boots", 8, extra=ENCH),
        item_entry("minecraft:shield", 8),
    ]
    gear_rich = [
        item_entry("minecraft:diamond_sword", 10, extra=ENCH_HI), item_entry("minecraft:diamond_pickaxe", 10, extra=ENCH_HI),
        item_entry("minecraft:diamond_chestplate", 6, extra=ENCH_HI), item_entry("minecraft:diamond_boots", 6, extra=ENCH_HI),
        item_entry("minecraft:trident", 2, extra=ENCH_HI), item_entry("minecraft:totem_of_undying", 2),
        item_entry(f"{NS}:frost_piercing_crossbow", 6, extra=ENCH), item_entry(f"{NS}:hearthfire_blade", 5, extra=ENCH),
        item_entry(f"{NS}:frost_repeater", 5, extra=ENCH), item_entry("minecraft:diamond_axe", 6, extra=ENCH_HI),
        item_entry("minecraft:diamond_helmet", 6, extra=ENCH_HI), item_entry("minecraft:diamond_leggings", 5, extra=ENCH_HI),
    ]
    tiers = {
        # tier: (common rolls, rich rolls, gear pool, gear rolls)
        "red": ((2, 4), (0, 1), gear, (1, 1)),
        "green": ((4, 6), (0, 1), gear, (1, 2)),
        "blue": ((2, 3), (1, 1), gear + gear_rich, (1, 1)),
        "gold": ((2, 4), (2, 3), gear_rich, (1, 2)),
    }
    for t, (c, r, g, gr) in tiers.items():
        w(os.path.join(d, f"{t}_good.json"), chest(f"{NS}:gifts/{t}_good", [(c[0], c[1], common), (r[0], r[1], rich + (records if t == "gold" else []))]))
        w(os.path.join(d, f"{t}_gear.json"), chest(f"{NS}:gifts/{t}_gear", [(gr[0], gr[1], g)]))
    import gift_assets
    for name, pools in gift_assets.tables().items():
        w(os.path.join(d, f"{name}.json"), chest(f"{NS}:gifts/{name}", pools))


def chest_loot() -> None:
    d = os.path.join(DATA, NS, "loot_table", "chests")
    w(os.path.join(d, "ornament_bauble.json"), chest(f"{NS}:chests/ornament_bauble", [
        (2, 4, [item_entry(f"{NS}:ruby_solstice_shard", 10, 2, 5), item_entry(f"{NS}:emerald_solstice_shard", 10, 2, 5),
                item_entry(f"{NS}:ice_solstice_shard", 10, 2, 5), item_entry(f"{NS}:gold_solstice_shard", 10, 2, 5),
                item_entry("minecraft:gold_ingot", 8, 2, 5), item_entry("minecraft:amethyst_shard", 6, 3, 8)]),
        (1, 2, [item_entry("minecraft:diamond", 4, 1, 2), item_entry(f"{NS}:raw_aurora_star", 3, 1, 2),
                item_entry("minecraft:golden_apple", 3), item_entry("minecraft:spyglass", 3),
                item_entry("minecraft:music_disc_otherside", 1), item_entry("minecraft:book", 5, extra=ENCH)]),
    ]))
    w(os.path.join(d, "chocolate_ruin.json"), chest(f"{NS}:chests/chocolate_ruin", [
        (3, 6, [item_entry("minecraft:cocoa_beans", 12, 3, 9), item_entry("minecraft:cookie", 12, 4, 12),
                item_entry("minecraft:sugar", 10, 4, 10), item_entry("minecraft:milk_bucket", 4),
                item_entry(f"{NS}:peppermint_bark", 8, 2, 5), item_entry("minecraft:cake", 3),
                item_entry("minecraft:gold_nugget", 8, 4, 12)]),
        (0, 1, [item_entry(f"{NS}:hot_cocoa_bucket", 4), item_entry("minecraft:golden_carrot", 4, 2, 5),
                item_entry("minecraft:emerald", 4, 1, 4), item_entry(f"{NS}:music_disc_peppermint_waltz", 2)]),
    ]))
    w(os.path.join(d, "toybox.json"), chest(f"{NS}:chests/toybox", [
        (3, 6, [item_entry("minecraft:firework_rocket", 10, 3, 8), item_entry("minecraft:note_block", 6, 1, 2),
                item_entry("minecraft:jukebox", 2), item_entry("minecraft:painting", 6), item_entry("minecraft:lead", 6, 1, 2),
                item_entry("minecraft:music_disc_cat", 2), item_entry(f"{NS}:music_disc_clockwork_toybox", 3),
                item_entry(f"{NS}:clockwork_scrap", 10, 2, 6), item_entry("minecraft:redstone", 8, 4, 12)]),
        (1, 1, [item_entry(f"{NS}:red_gift_block", 6), item_entry(f"{NS}:green_gift_block", 6),
                item_entry(f"{NS}:blue_gift_block", 4), item_entry(f"{NS}:gold_gift_block", 1)]),
    ]))
    w(os.path.join(d, "toy_delivery.json"), chest(f"{NS}:chests/toy_delivery", [
        (4, 8, [item_entry("minecraft:coal", 12, 4, 12), item_entry("minecraft:rail", 10, 4, 16),
                item_entry("minecraft:powered_rail", 4, 1, 4), item_entry("minecraft:cookie", 10, 3, 8),
                item_entry(f"{NS}:clockwork_scrap", 8, 1, 4), item_entry("minecraft:iron_ingot", 8, 2, 6)]),
        (1, 2, [item_entry(f"{NS}:red_gift_block", 5), item_entry(f"{NS}:green_gift_block", 5),
                item_entry(f"{NS}:blue_gift_block", 4), item_entry(f"{NS}:gold_gift_block", 1)]),
    ]))


    tales.third.enchantments(sys.modules[__name__])
    tales.fourth.extras(sys.modules[__name__])
    tales.fifth.extras(sys.modules[__name__])
    __import__("ghost_assets").extras(sys.modules[__name__])
    __import__("cotton_assets").extras(sys.modules[__name__])
    for name, contents in tales.chests(item_entry, chest, ENCH).items():
        w(os.path.join(d, name + ".json"), contents)


def interact_loot() -> None:
    """Logs an axe strips. From peppermint flakes of bark come off (block_interact table)."""
    values = {}
    for log, flakes in (("peppermint_log", f"{NS}:peppermint_bark"), ("silver_birch_log", None)):
        act = {
            "block_state_provider": {"type": "minecraft:rule_based", "rules": [{
                "if_true": {"type": "minecraft:matching_blocks", "blocks": f"{NS}:{log}"},
                "then": {"type": "minecraft:copy_properties",
                         "source": {"id": f"{NS}:stripped_{log}", "properties": {"axis": "y"}}}}]},
            "sound": "minecraft:item.axe.strip",
            "item_damage_per_use": 1}
        if flakes:
            act["loot"] = f"{NS}:strip/{log}"
            w(os.path.join(DATA, NS, "loot_table", "strip", f"{log}.json"), {
                "type": "minecraft:block_interact", "pools": [{
                    "condition": {"type": "minecraft:random_chance", "chance": 0.35},
                    "entries": [{"type": "minecraft:item", "name": flakes}], "rolls": 1}],
                "random_sequence": f"{NS}:strip/{log}"})
        values[f"{NS}:{log}"] = {"transformer": "minecraft:axe", "transform_data": act}
    w(os.path.join(DATA, "neoforge", "data_maps", "block", "transformables.json"), {"values": values})
    w(os.path.join(DATA, "neoforge", "data_maps", "block", "flammable.json"),
        burning.flammable(NS, {f[:-5] for f in os.listdir(os.path.join(ASSETS, "blockstates"))}))


# --------------------------------------------------------------------------- tags
def tags() -> None:
    block_tags: dict[str, list[str]] = {}
    item_tags: dict[str, list[str]] = {}
    for b in BLOCKS:
        me = f"{NS}:{b.id}"
        if b.tool:
            block_tags.setdefault(f"minecraft:mineable/{b.tool}", []).append(me)
        if b.tier:
            block_tags.setdefault(f"minecraft:{b.tier}", []).append(me)
        for t in b.tags:
            block_tags.setdefault(t, []).append(me)
        for t in b.item_tags:
            item_tags.setdefault(t, []).append(me)
    block_tags.setdefault(f"{NS}:supports_frost_plants", []).extend([
        "#minecraft:substrate_overworld", "minecraft:snow_block", "minecraft:powder_snow", "minecraft:packed_ice",
        f"{NS}:candy_cane_block", f"{NS}:red_candy_block", f"{NS}:white_candy_block", f"{NS}:gold_veined_ice",
        f"{NS}:cloud_block", f"{NS}:cotton_candy_cloud_pink", f"{NS}:cotton_candy_cloud_cyan"])
    # Rivers of syrup and blue ice stay bare and glossy when it snows, and so do sweets, crystals, toys and presents
    lollipops = [f"lollipop_{c}_swirl" for c in ("red", "orange", "yellow", "green", "blue", "purple", "pink")]
    gumdrops = [f"{c}_gumdrop_block" for c in ("red", "lime", "purple", "yellow")]
    crystals = [f"{c}_solstice_crystal_block" for c in ("ruby", "emerald", "ice", "gold")]
    festive = [f"{c}_{kind}" for c in ("red", "green", "blue", "gold") for kind in ("gift_block",)]
    toys = [f"toy_block_{c}" for c in "abcd"] + ["giant_toy_block"]
    block_tags.setdefault("minecraft:cannot_support_snow_layer", []).extend(["minecraft:blue_ice"] + [f"{NS}:{b}" for b in (
        "cherry_syrup_ice", "mirror_ice", "gold_veined_ice", "icing_snow", "white_icing_block", "red_candy_block",
        "white_candy_block", "candy_cane_block", "candy_stick", "wafer_block", "indigo_snow_block", "aurora_moss_block",
        "prism_crystal_block", "cryo_glowstone", "cloud_block", "ornament_cap",
        *lollipops, *gumdrops, *crystals, *festive, *toys, *tales.BARE)])
    block_tags.setdefault(f"{NS}:feature_ground", []).extend([
        "#minecraft:substrate_overworld", "#minecraft:base_stone_overworld", "#minecraft:sand", "#minecraft:terracotta",
        "minecraft:snow_block", "minecraft:powder_snow", "minecraft:gravel", "minecraft:ice", "minecraft:packed_ice",
        "minecraft:blue_ice", "minecraft:calcite", "minecraft:tuff", "minecraft:moss_block", "minecraft:mud"])
    # Hearths: real heat (lit campfires, fires, lava, lit furnaces, cocoa springs). Unlit blocks are ignored in code.
    block_tags.setdefault(f"{NS}:warmth_sources", []).extend([
        "#minecraft:campfires", "#minecraft:fire", "minecraft:lava", "minecraft:magma_block", "minecraft:furnace",
        "minecraft:blast_furnace", "minecraft:smoker", f"{NS}:hot_cocoa", f"{NS}:cocoa_cauldron"])
    block_tags.setdefault(f"{NS}:mild_warmth_sources", []).extend([
        "minecraft:lantern", "minecraft:soul_lantern", "minecraft:torch", "minecraft:wall_torch",
        "minecraft:jack_o_lantern", "#minecraft:candles"])
    item_tags.setdefault("minecraft:head_armor", []).extend([f"{NS}:{i}" for i in HATS] + [f"{NS}:aurora_infused_helmet"])
    item_tags.setdefault("minecraft:chest_armor", []).extend([f"{NS}:fur_lined_parka", f"{NS}:aurora_infused_chestplate"])
    item_tags.setdefault("minecraft:leg_armor", []).extend([f"{NS}:fur_lined_trousers", f"{NS}:aurora_infused_leggings"])
    item_tags.setdefault("minecraft:foot_armor", []).extend([f"{NS}:fur_lined_boots", f"{NS}:snowshoes", f"{NS}:aurora_infused_boots"])
    item_tags.setdefault("minecraft:trimmable_armor", []).extend([f"{NS}:{i}" for i in FUR_SET + AURORA_SET])
    item_tags.setdefault("minecraft:freeze_immune_wearables", []).extend([f"{NS}:{i}" for i in HATS + FUR_SET + ["snowshoes"] + AURORA_SET])
    item_tags.setdefault(f"{NS}:repairs_fur_lined_armor", []).extend(["minecraft:rabbit_hide", "minecraft:leather"])
    item_tags.setdefault(f"{NS}:repairs_aurora_armor", []).extend([f"{NS}:aurora_star_ingot"])
    block_tags.setdefault(f"{NS}:snowshoe_surfaces", []).extend([
        "minecraft:snow", "minecraft:snow_block", "minecraft:powder_snow", "minecraft:ice", "minecraft:packed_ice",
        "minecraft:blue_ice", f"{NS}:indigo_snow_block", f"{NS}:mirror_ice", f"{NS}:gold_veined_ice"])
    # Feature modules list extra tag members in tools/assets/tags/<module>.json: {"minecraft:mineable/axe": ["ns:id"], ...}
    # A key without a prefix is a block tag; "<registry folder>|ns:tag" picks another registry, e.g.
    # "item|frostbound:gifts" or "point_of_interest_type|minecraft:acquirable_job_site".
    other_tags: dict[str, dict[str, list[str]]] = {}
    frag_dir = os.path.join(os.path.dirname(os.path.abspath(__file__)), "tags")
    if os.path.isdir(frag_dir):
        for frag in sorted(os.listdir(frag_dir)):
            if not frag.endswith(".json"):
                continue
            with open(os.path.join(frag_dir, frag), encoding="utf-8") as f:
                for tag, values in json.load(f).items():
                    kind, _, tag_id = tag.partition("|") if "|" in tag else ("block", "", tag)
                    if kind == "block":
                        target = block_tags
                    elif kind == "item":
                        target = item_tags
                    else:
                        target = other_tags.setdefault(kind, {})
                    target.setdefault(tag_id, []).extend(v for v in values if v not in target.get(tag_id, []))
    for kind, tags_of_kind in other_tags.items():
        for tag, values in tags_of_kind.items():
            ns, path = tag.split(":")
            w(os.path.join(DATA, ns, "tags", kind, path + ".json"), {"replace": False, "values": values})
    # Our leaves hold the game's leaves beside them. They go when their trunk is felled (block/Crowns), and then the others notice it. A hedge holds nobody.
    block_tags.setdefault("minecraft:prevents_nearby_leaf_decay", []).extend(
        leaf for leaf in block_tags["minecraft:leaves"] if not leaf.endswith("_bush") and "ice_bound" not in leaf)
    for tag, values in block_tags.items():
        ns, path = tag.split(":")
        w(os.path.join(DATA, ns, "tags", "block", path + ".json"), {"replace": False, "values": values})
    item_tags.setdefault(f"{NS}:gifts", []).extend([f"{NS}:{c}_gift_block" for c in ("red", "green", "blue", "gold")])
    item_tags.setdefault(f"{NS}:solstice_shards", []).extend(
        [f"{NS}:{c}_solstice_shard" for c in ("ruby", "emerald", "ice", "gold")])
    item_tags.setdefault(f"{NS}:toy_planks", []).extend(
        [f"{NS}:{c}_toy_planks" for c in ("red", "blue", "yellow", "cream")])
    for tag, values in item_tags.items():
        ns, path = tag.split(":")
        w(os.path.join(DATA, ns, "tags", "item", path + ".json"), {"replace": False, "values": values})


# --------------------------------------------------------------------------- recipes
def brewing(r: str):
    """Frost Resistance, written like the vanilla 26.4 data-driven brewing recipes (recipe/brewing/*.json)."""
    def potion(container: str, name: str) -> dict:
        return {"id": f"minecraft:{container}", "components": {"minecraft:potion_contents": {"potion": name}}}

    def mix(container: str, base: str, reagent: str, out: str, out_container: str | None = None) -> None:
        out_container = out_container or container
        w(os.path.join(r, "brewing", f"{container}_{base.split(':')[1]}_{reagent.split(':')[1]}.json"), {
            "type": "minecraft:brewing",
            "input": {"item": f"minecraft:{container}", "potion_contents": {"potions": base}},
            "reagent": {"item": reagent},
            "output": potion(out_container, out),
        })

    frost, long_frost = f"{NS}:frost_resistance", f"{NS}:long_frost_resistance"
    for container in ("potion", "splash_potion", "lingering_potion"):
        mix(container, "minecraft:awkward", f"{NS}:crystal_berries", frost)
        mix(container, frost, "minecraft:redstone", long_frost)
    for p in (frost, long_frost):
        mix("potion", p, "minecraft:gunpowder", p, "splash_potion")
        mix("splash_potion", p, "minecraft:dragon_breath", p, "lingering_potion")
    return mix


def recipes() -> None:
    r = os.path.join(DATA, NS, "recipe")

    def shaped(name: str, pattern: list[str], key: dict[str, str], result: str, count: int = 1, cat: str = "building",
               group: str | None = None) -> None:
        w(os.path.join(r, name + ".json"), {"type": "minecraft:crafting_shaped", "category": cat, **({"group": group} if group else {}), "pattern": pattern,
                                            "key": key, "result": {"id": result, "count": count}})

    def shapeless(name: str, ingredients: list[str], result: str, count: int = 1, cat: str = "misc",
                  group: str | None = None) -> None:
        obj: dict = {"type": "minecraft:crafting_shapeless", "category": cat, "ingredients": ingredients,
                     "result": {"id": result, "count": count}}
        if group:
            obj["group"] = group
        w(os.path.join(r, name + ".json"), obj)

    def cook(name: str, kind: str, ingredient: str, result: str, xp: float, time: int, cat: str = "misc",
             group: str | None = None) -> None:
        w(os.path.join(r, name + ".json"), {"type": f"minecraft:{kind}", "category": cat, **({"group": group} if group else {}), "ingredient": ingredient,
                                            "result": {"id": result}, "experience": xp, "cookingtime": time})

    def cut(name: str, ingredient: str, result: str, count: int = 1) -> None:
        w(os.path.join(r, name + ".json"), {"type": "minecraft:stonecutting", "ingredient": ingredient,
                                            "result": {"id": result, "count": count}})

    n = lambda s: f"{NS}:{s}"  # noqa: E731
    cook("aurora_star_ingot_from_smelting", "smelting", n("raw_aurora_star"), n("aurora_star_ingot"), 1.0, 200, group="aurora_star_ingot")
    cook("aurora_star_ingot_from_blasting", "blasting", n("raw_aurora_star"), n("aurora_star_ingot"), 1.0, 100, group="aurora_star_ingot")
    shaped("aurora_star_block", ["###", "###", "###"], {"#": n("aurora_star_ingot")}, n("aurora_star_block"))
    shapeless("aurora_star_ingot_from_block", [n("aurora_star_block")], n("aurora_star_ingot"), 9, group="aurora_star_ingot")
    shapeless("peppermint_planks", [n("peppermint_log")], n("peppermint_planks"), 4, "building", "planks")
    shapeless("peppermint_planks_from_stripped", [n("stripped_peppermint_log")], n("peppermint_planks"), 4, "building", "planks")
    shaped("empty_mug", ["# #", " # "], {"#": "minecraft:brick"}, n("empty_mug"), 3, "misc")
    shapeless("hot_cocoa_mug", [n("hot_cocoa_bucket"), n("empty_mug"), n("empty_mug"), n("empty_mug")], n("hot_cocoa_mug"), 3, "misc", group="hot_cocoa_mug")
    # winter gear
    shaped("red_pom_pom_beanie", [" S ", "RRR", "R R"], {"S": "minecraft:white_wool", "R": "minecraft:red_wool"}, n("red_pom_pom_beanie"), 1, "equipment", group="red_pom_pom_beanie")
    shaped("santa_hat", ["  S", " R ", "WWW"], {"S": "minecraft:white_wool", "R": "minecraft:red_wool", "W": "minecraft:white_wool"}, n("santa_hat"), 1, "equipment")
    shaped("fur_trapper_hat", ["LHL", "H H"], {"L": "minecraft:leather", "H": "minecraft:rabbit_hide"}, n("fur_trapper_hat"), 1, "equipment")
    shaped("elf_cap", [" G ", "GRG", "R R"], {"G": "minecraft:green_wool", "R": "minecraft:red_wool"}, n("elf_cap"), 1, "equipment")
    shaped("woolen_ear_flap_hat", ["BBB", "W W"], {"B": "minecraft:blue_wool", "W": "minecraft:white_wool"}, n("woolen_ear_flap_hat"), 1, "equipment")
    shaped("fur_lined_parka", ["H H", "LWL", "LHL"], {"H": "minecraft:rabbit_hide", "L": "minecraft:leather", "W": "#minecraft:wool"}, n("fur_lined_parka"), 1, "equipment", group="fur_lined_parka")
    shaped("fur_lined_trousers", ["LWL", "H H", "L L"], {"H": "minecraft:rabbit_hide", "L": "minecraft:leather", "W": "#minecraft:wool"}, n("fur_lined_trousers"), 1, "equipment")
    shaped("fur_lined_boots", ["H H", "L L"], {"H": "minecraft:rabbit_hide", "L": "minecraft:leather"}, n("fur_lined_boots"), 1, "equipment")
    shaped("snowshoes", ["S S", "P P", "S S"], {"S": "minecraft:stick", "P": "minecraft:string"}, n("snowshoes"), 1, "equipment")
    shaped("winter_charm", [" S ", "GIG", " G "], {"S": "minecraft:string", "G": "minecraft:gold_nugget", "I": n("ice_solstice_shard")}, n("winter_charm"), 1, "equipment")
    tales.recipes(shaped, shapeless, cook, cut, brewing(r))
    shaped("aurora_upgrade_smithing_template", ["DAD", "DID", "DDD"], {"D": "minecraft:diamond", "A": n("aurora_star_ingot"), "I": "minecraft:blue_ice"}, n("aurora_upgrade_smithing_template"), 1, "misc", group="aurora_upgrade_smithing_template")
    shaped("aurora_upgrade_smithing_template_duplicate", ["DTD", "DID", "DDD"], {"D": "minecraft:diamond", "T": n("aurora_upgrade_smithing_template"), "I": "minecraft:blue_ice"}, n("aurora_upgrade_smithing_template"), 2, "misc", group="aurora_upgrade_smithing_template")
    for piece, vanilla in (("helmet", "helmet"), ("chestplate", "chestplate"), ("leggings", "leggings"), ("boots", "boots")):
        for tier in ("diamond", "netherite"):
            w(os.path.join(r, f"aurora_infused_{piece}_from_{tier}.json"), {
                "type": "minecraft:smithing_transform", "template": n("aurora_upgrade_smithing_template"),
                "base": f"minecraft:{tier}_{vanilla}", "addition": n("aurora_star_ingot"),
                "result": {"id": n(f"aurora_infused_{piece}")}})
    # comfort food
    shapeless("gingerbread_cookie", ["minecraft:wheat", "minecraft:wheat", "minecraft:sugar", "minecraft:honey_bottle"], n("gingerbread_cookie"), 6, "misc")
    shapeless("roast_goose", ["minecraft:cooked_chicken", "minecraft:apple", "minecraft:honey_bottle", "minecraft:sweet_berries"], n("roast_goose"), 1, "misc")
    shapeless("mulled_cider", ["minecraft:glass_bottle", "minecraft:apple", "minecraft:sweet_berries", "minecraft:sugar"], n("mulled_cider"), 1, "misc")
    shaped("gingerbread_bricks", ["##", "##"], {"#": n("gingerbread_stone")}, n("gingerbread_bricks"), 4)
    cut("gingerbread_bricks_from_stonecutting", n("gingerbread_stone"), n("gingerbread_bricks"))
    shaped("chocolate_bricks", ["CC", "CC"], {"C": "minecraft:cocoa_beans"}, n("chocolate_bricks"))
    cook("cracked_chocolate_bricks", "smelting", n("chocolate_bricks"), n("cracked_chocolate_bricks"), 0.1, 200, "blocks")
    shaped("wafer_block", ["WWW", "SSS", "WWW"], {"W": "minecraft:wheat", "S": "minecraft:sugar"}, n("wafer_block"), 4)
    shaped("white_icing_block", ["SS", "SS"], {"S": "minecraft:sugar"}, n("white_icing_block"))
    shaped("candy_cane_block", ["RW", "WR"], {"R": n("red_candy_block"), "W": n("white_candy_block")}, n("candy_cane_block"), 4)
    shaped("red_candy_block", ["SSS", "SRS", "SSS"], {"S": "minecraft:sugar", "R": "minecraft:red_dye"}, n("red_candy_block"), 4)
    shaped("white_candy_block", ["SSS", "SWS", "SSS"], {"S": "minecraft:sugar", "W": "minecraft:white_dye"},
           n("white_candy_block"), 4)
    for res in ("lollipop_red_swirl", "candy_stick"):
        cut(res + "_from_stonecutting", n("candy_cane_block" if res != "candy_stick" else "white_candy_block"), n(res))
    for c in FLAVOURS:
        if c != "red":
            shapeless(f"lollipop_{c}_swirl", [n("white_candy_block"), f"minecraft:{c}_dye"], n(f"lollipop_{c}_swirl"), group="lollipop_swirl", cat="building")
        shapeless(f"small_{c}_lollipop_from_swirl", [n(f"lollipop_{c}_swirl")], n(f"small_{c}_lollipop"), 9, group="small_lollipop_from_swirl")
        shapeless(f"small_{c}_lollipop", ["minecraft:stick", "minecraft:sugar", "minecraft:sugar", f"minecraft:{c}_dye"], n(f"small_{c}_lollipop"), 2, group="small_lollipop")
    shapeless("candy_cane_from_block", [n("candy_cane_block")], n("candy_cane_sprout"), 9)
    for c in ("red", "lime", "purple", "yellow"):
        shapeless(f"{c}_gumdrop_block", ["minecraft:slime_ball", "minecraft:sugar", "minecraft:sugar", f"minecraft:{c}_dye"],
                  n(f"{c}_gumdrop_block"), 2, "building", group="gumdrop_block")
    for c in ("red", "orange", "green", "light_blue", "blue", "purple", "pink", "white"):
        shaped(f"{c}_ornament_glass", ["GGG", "GDG", "GGG"], {"G": "minecraft:glass", "D": f"minecraft:{c}_dye"},
               n(f"{c}_ornament_glass"), 8, group="ornament_glass")
    shaped("gold_ornament_glass", ["GGG", "GDG", "GGG"], {"G": "minecraft:glass", "D": "minecraft:gold_nugget"},
           n("gold_ornament_glass"), 8, group="ornament_glass")
    shaped("ornament_cap", ["NNN", "N N", "NNN"], {"N": "minecraft:gold_nugget"}, n("ornament_cap"), 2, cat="misc")
    for c in ("ruby", "emerald", "ice", "gold"):
        shaped(f"{c}_solstice_crystal_block", ["##", "##"], {"#": n(f"{c}_solstice_shard")}, n(f"{c}_solstice_crystal_block"), group="solstice_crystal_block")
    shaped("brass_block", ["###", "###", "###"], {"#": n("clockwork_scrap")}, n("brass_block"))
    shapeless("clockwork_scrap_from_brass", [n("brass_block")], n("clockwork_scrap"), 9)
    shaped("clockwork_block", ["##", "##"], {"#": n("clockwork_scrap")}, n("clockwork_block"))
    shaped("weathered_clockwork_block", ["###", "#W#", "###"], {"#": n("clockwork_block"), "W": "minecraft:water_bucket"}, n("weathered_clockwork_block"), 8)
    shaped("brass_pipe", ["#", "#", "#"], {"#": n("brass_block")}, n("brass_pipe"), 3, cat="misc")
    shaped("steam_vent", [" P ", "#F#", "###"], {"P": n("brass_pipe"), "#": n("brass_block"), "F": "minecraft:campfire"},
           n("steam_vent"), cat="misc")
    shaped("ice_lantern", ["NIN", "ITI", "NIN"], {"N": "minecraft:iron_nugget", "I": "minecraft:packed_ice",
                                                   "T": "minecraft:torch"}, n("ice_lantern"), cat="misc")
    shaped("string_lights", ["SSS", "GIG"], {"S": "minecraft:string", "G": "minecraft:glowstone_dust", "I": "minecraft:iron_nugget"}, n("string_lights"), 6, cat="misc")
    shapeless("colored_string_lights", [n("string_lights")] * 4 + ["minecraft:red_dye", "minecraft:green_dye"], n("colored_string_lights"), 4)
    shaped("star_lantern", ["NNN", "NCN", "NNN"], {"N": "minecraft:gold_nugget", "C": n("cryo_glowstone")}, n("star_lantern"), cat="misc")
    shaped("aurora_moss_carpet", ["##"], {"#": n("aurora_moss_block")}, n("aurora_moss_carpet"), 3, "misc")
    for c, dye in (("red", "red"), ("blue", "blue"), ("yellow", "yellow"), ("cream", "white")):
        shaped(f"{c}_toy_planks", ["PPP", "PDP", "PPP"], {"P": "#minecraft:planks", "D": f"minecraft:{dye}_dye"},
               n(f"{c}_toy_planks"), 8, group="toy_planks")
    for letter, plank in (("a", "red"), ("b", "blue"), ("c", "yellow"), ("d", "cream")):
        shaped(f"toy_block_{letter}", ["##", "##"], {"#": n(f"{plank}_toy_planks")}, n(f"toy_block_{letter}"), 4, group="toy_block")
    shapeless("peppermint_bark", ["minecraft:cocoa_beans", "minecraft:sugar", n("candy_cane_block")], n("peppermint_bark"),
              4, "misc")


# --------------------------------------------------------------------------- lang
def lang() -> None:
    path = os.path.join(ASSETS, "lang", "en_us.json")
    data: dict[str, str] = {}
    if os.path.exists(path):
        with open(path, encoding="utf-8") as f:
            data = json.load(f)
    data.update(EXTRA_LANG)
    # Feature modules keep their strings in tools/assets/lang/<module>.json; merge them all.
    frag_dir = os.path.join(os.path.dirname(os.path.abspath(__file__)), "lang")
    if os.path.isdir(frag_dir):
        for frag in sorted(os.listdir(frag_dir)):
            if frag.endswith(".json"):
                with open(os.path.join(frag_dir, frag), encoding="utf-8") as f:
                    data.update(json.load(f))
    for b in BLOCKS:
        data[f"block.{NS}.{b.id}"] = b.name
    for iid, name in ITEMS:
        data[f"item.{NS}.{iid}"] = name
    w(path, dict(sorted(data.items())))


def sounds() -> None:
    """sounds.json is the union of the fragments the sound generators leave in tools/assets/sounds/."""
    frag_dir = os.path.join(os.path.dirname(os.path.abspath(__file__)), "sounds")
    merged: dict[str, object] = {}
    for frag in sorted(os.listdir(frag_dir)):
        with open(os.path.join(frag_dir, frag), encoding="utf-8") as f:
            merged.update(json.load(f))
    w(os.path.join(ASSETS, "sounds.json"), merged)


def main() -> None:
    for b in BLOCKS:
        block_models(b)
        loot(b)
    for iid, _ in ITEMS + tales.sixth.BUCKETS + tales.sixth.TOOLS:
        item_models(iid)
    gift_loot()
    chest_loot()
    interact_loot()
    tags()
    recipes()
    unlock.main()
    lang()
    sounds()
    print(f"generated assets for {len(BLOCKS)} blocks and {len(ITEMS)} items")
    # No two faces of a model may lie in one plane: they would flicker.
    subprocess.run([sys.executable, "-W", "ignore", os.path.join(ROOT, "tools", "mobs", "fights.py"), "--mend"], check=True)
    # No block may show its seams or have strokes that run every way: this fails if one does.
    sys.exit(subprocess.run([sys.executable, "-I", os.path.join(ROOT, "tools", "textures", "check_tiles.py")]).returncode)


if __name__ == "__main__":
    main()
