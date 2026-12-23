"""Blocks and items of the sweet lands, the cloud reefs and the Confectionery Works: tables, models, recipes and loot. gen_assets.py loads this and writes everything."""
from __future__ import annotations

import os

from boxmodel import box

NS = "frostbound"
LOGS = ["minecraft:logs", "minecraft:logs_that_burn"]
SNOWY = [f"{NS}:supports_frost_plants", f"{NS}:feature_ground"]
GROUND = [f"{NS}:feature_ground"]
SIDES = ("north", "east", "south", "west")
STRATA = (("dark_fudge_terracotta", "Dark Fudge Terracotta"), ("milk_chocolate_stone", "Milk Chocolate Stone"), ("butterscotch_band_block", "Butterscotch Band Block"),
          ("white_chocolate_strata", "White Chocolate Strata"), ("toasted_almond_rock", "Toasted Almond Rock"))
CONTENTS = ("empty", "chocolate", "caramel", "berry_syrup", "rainbow_nectar", "steam")
SMALL_LOLLIPOPS = [f"{NS}:small_{c}_lollipop" for c in ("red", "orange", "yellow", "green", "blue", "purple", "pink")]
FLUIDS = (("liquid_chocolate", "Liquid Chocolate"), ("liquid_caramel", "Liquid Golden Caramel"), ("berry_syrup", "Luminous Berry Syrup"), ("peppermint_spring_water", "Peppermint Spring Water"))


def blocks(B, family) -> list:
    return [
        # ---- Chocolate River & Lollipop Valley
        B("mint_sugar_grass", "Mint Sugar Grass", model="turf", tool="shovel", loot="turf", tags=[*SNOWY, "minecraft:animals_spawnable_on"]),
        B("mint_tuft", "Mint Tuft", model="cross", tool=None, loot="shears"),
        B("sugar_berry_tuft", "Sugar Berry Tuft", model="cross", tool=None, loot="sugar_berries"),
        *(B(i, name, model="fluid", tool=None, loot="none", item=False) for i, name in FLUIDS),
        # ---- Marshmallow Snowdrifts & S'mores Basin
        B("marshmallow_block", "Marshmallow Block", tool="shovel", tags=GROUND),
        B("pink_marshmallow_block", "Pink Marshmallow Block", tool="shovel", tags=GROUND),
        B("toasted_marshmallow_block", "Toasted Marshmallow Block", model="cube_bt", tool="shovel", tags=GROUND,
          tex={"top": "toasted_marshmallow_block_top", "bottom": "marshmallow_block", "side": "toasted_marshmallow_block"}),
        B("graham_wafer_stone", "Graham Wafer Stone", tags=GROUND),
        *family(B, "graham_wafer", "Graham Wafer", "graham_wafer_stone", "sl"),
        B("dark_chocolate_log", "Dark Chocolate Log", model="column", tool="axe", tags=LOGS, item_tags=LOGS),
        B("dark_chocolate_planks", "Dark Chocolate Planks", tool="axe", tags=["minecraft:planks"], item_tags=["minecraft:planks"]),
        *family(B, "dark_chocolate", "Dark Chocolate", "dark_chocolate_planks", "slf", "axe"),
        B("cocoa_pine_leaves", "Cocoa Pine Leaves", tool="hoe", loot="leaves", tags=["minecraft:leaves"], item_tags=["minecraft:leaves"]),
        B("icing_vines", "Icing Vines", model="hanging_icing", tool=None),
        # ---- Glass-Pipe Caramel & Cocoa Gorge
        B("glass_fluid_pipe", "Glass Fluid Pipe", model="glass_pipe", tool="pickaxe"),
        B("copper_pipe_joint", "Copper Pipe Joint"),
        B("copper_pipe_valve", "Copper Pipe Valve", model="valve"),
        B("copper_pump_joint", "Copper Pump Joint", model="cube_bt", tex={"top": "copper_pipe_joint", "bottom": "copper_pipe_joint", "side": "copper_pump_joint"}),
        # ---- Toy-Train Alpine Pass
        B("trestle_spruce_beam", "Trestle Spruce Beam", model="column", tool="axe"),
        B("garland_railing", "Garland Railing", model="garland", tool="axe", tags=["minecraft:wooden_fences"], item_tags=["minecraft:wooden_fences"]),
        # ---- Praline & Golden Caramel Badlands
        *(B(i, name, tags=GROUND) for i, name in STRATA),
        B("golden_truffle_ore", "Golden Truffle Ore", loot="truffle"),
        # ---- Peppermint Geyser & Rock-Candy Springs
        *(B(f"{t}_rock_candy", f"{t.title()} Rock Candy", model="sugar_rock", loot="candy:crystallized_sugar_shard", tags=["minecraft:crystal_sound_blocks", *GROUND]) for t in ("mint", "white", "pink")),
        *(B(f"{t}_rock_candy_cluster", f"{t.title()} Rock Candy Cluster", model="cluster", loot="cluster:crystallized_sugar_shard") for t in ("mint", "white", "pink")),
        B("peppermint_stone", "Peppermint Stone", tags=GROUND),
        *family(B, "peppermint_stone", "Peppermint Stone", "peppermint_stone", "sl"),
        B("geyser_vent_block", "Geyser Vent", model="cube_bt", tex={"top": "geyser_vent_block_top", "bottom": "peppermint_stone", "side": "peppermint_stone"}),
        # ---- Heaven-Touched Solstice Glade
        B("golden_ribbon_block", "Golden Ribbon Block", model="gold_glow", tool=None),
        B("ribbon_vine", "Ribbon Vine", model="cross", tool=None, tags=["minecraft:climbable"]),
        B("star_blossom_leaves", "Star Blossom Leaves", model="blossom", tool="hoe", loot="leaves", tags=["minecraft:leaves"], item_tags=["minecraft:leaves"]),
        # ---- Spun-Sugar Cloud Reefs
        B("cotton_candy_cloud_pink", "Pink Cotton Candy Cloud", tool="shovel", tags=GROUND),
        B("cotton_candy_cloud_cyan", "Cyan Cotton Candy Cloud", tool="shovel", tags=GROUND),
        B("hanging_star_bell", "Hanging Star Bell", model="gold_glow"),
    ]


ITEMS = [
    ("cocoa_ingot", "Cocoa Ingot"), ("crystallized_sugar_shard", "Crystallized Sugar Shard"), ("peppermint_essence", "Peppermint Essence"), ("truffle_shard", "Truffle Shard"),
    ("confectioners_brass_wrench", "Confectioner's Brass Wrench"), ("golden_confectioner_key", "Golden Confectioner Key"),
    ("marshmallow", "Marshmallow"), ("graham_wafer", "Graham Wafer"), ("marshmallow_skewer", "Marshmallow Skewer"), ("toasted_marshmallow_skewer", "Toasted Marshmallow Skewer"),
    ("campfire_smore", "Campfire S'more"), ("caramel_apple", "Caramel Apple"), ("golden_truffle", "Golden Truffle"),
    ("rainbow_nectar", "Rainbow Nectar"), ("sugar_rush_elixir", "Sugar Rush Elixir"), ("mint_rush_tonic", "Mint Rush Tonic"),
]
BUCKETS = [("chocolate_bucket", "Bucket of Chocolate"), ("caramel_bucket", "Bucket of Caramel"), ("syrup_bucket", "Bucket of Berry Syrup"), ("peppermint_spring_bucket", "Bucket of Peppermint Water")]
TOOLS = [("candy_cane_battleaxe", "Candy Cane Battleaxe"), ("candy_cane_pickaxe", "Candy Cane Pickaxe")]

LANG = {f"item.{NS}.{i}": name for i, name in BUCKETS + TOOLS} | {
    "biome.frostbound.chocolate_river_valley": "Chocolate River Valley",
    "biome.frostbound.glass_pipe_gorge": "Glass-Pipe Gorge",
    "biome.frostbound.marshmallow_basin": "Marshmallow Basin",
    "biome.frostbound.toy_train_pass": "Toy-Train Pass",
    "biome.frostbound.praline_badlands": "Praline Badlands",
    "biome.frostbound.peppermint_springs": "Peppermint Springs",
    "biome.frostbound.solstice_glade": "Heaven-Touched Solstice Glade",
    "biome.frostbound.cloud_reefs": "Spun-Sugar Cloud Reefs",
}

MODELS = ("turf", "hanging_icing", "glass_pipe", "valve", "garland", "sugar_rock", "gold_glow", "blossom")

# What stays bare when it snows
BARE = ["glass_fluid_pipe", "copper_pipe_valve", "mint_rock_candy", "white_rock_candy", "pink_rock_candy", "golden_ribbon_block", "hanging_star_bell",
        "cotton_candy_cloud_pink", "cotton_candy_cloud_cyan", "marshmallow_block", "pink_marshmallow_block", "toasted_marshmallow_block", "geyser_vent_block"]


# --------------------------------------------------------------------------- models
def turned(model: str, side: str) -> dict:
    """A model made for the north side, turned to another one."""
    x, y = {"north": (0, 0), "east": (0, 90), "south": (0, 180), "west": (0, 270), "up": (270, 0), "down": (90, 0)}[side]
    return {"model": model} | ({"x": x} if x else {}) | ({"y": y} if y else {})


def cube(key: str, **more) -> dict:
    return {"from": [0, 0, 0], "to": [16, 16, 16], **more,
            "faces": {d: {"uv": [0, 0, 16, 16], "texture": key, "cullface": d} for d in ("down", "up", *SIDES)}}


def model(b, g) -> str | None:
    m, bs = os.path.join(g.ASSETS, "models", "block"), os.path.join(g.ASSETS, "blockstates", b.id + ".json")
    put = lambda name, obj: g.w(os.path.join(m, name + ".json"), obj)  # noqa: E731
    me, t = g.ref(b.id), g.tex
    if b.model not in MODELS:
        return None
    if b.model == "turf":
        put(b.id, {"parent": "minecraft:block/block", "textures": {"particle": "minecraft:block/dirt", "earth": "minecraft:block/dirt", "top": t(b.id), "side": t(b.id + "_side")}, "elements": [
            {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {d: {"uv": [0, 0, 16, 16], "texture": "#top" if d == "up" else "#earth", "cullface": d} for d in ("down", "up", *SIDES)}},
            {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {d: {"uv": [0, 0, 16, 16], "texture": "#side", "cullface": d} for d in SIDES}}]})
        g.w(bs, g.single(b))
    elif b.model == "hanging_icing":
        put(b.id, {"parent": "minecraft:block/cross", "textures": {"cross": t(b.id)}})
        put(b.id + "_end", {"parent": "minecraft:block/cross", "textures": {"cross": t(b.id + "_end")}})
        g.w(bs, {"variants": {"tip=false": {"model": me}, "tip=true": {"model": me + "_end"}}})
        return g.generated_item(b.id, t(b.id + "_end"))
    elif b.model == "glass_pipe":
        return glass_pipe(b, g, put, bs)
    elif b.model == "valve":
        # a riveted housing with a red wheel on a short stem, and the tap under it
        put(b.id, {"parent": "minecraft:block/block", "textures": {"particle": t("copper_pipe_joint"), "copper": t("copper_pipe_joint"), "band": t("copper_band"),
                                                                    "wheel": "minecraft:block/red_terracotta", "dark": "minecraft:block/anvil"}, "elements": [
            box("copper", (0, 0, 4), (16, 16, 16), cull=("down", "up", "south", "west", "east")),
            box("band", (6, 7, 1), (10, 11, 4), faces=("down", "up", "north", "west", "east")),
            box("wheel", (3, 13, 0), (13, 14, 1)), box("wheel", (3, 4, 0), (13, 5, 1)), box("wheel", (3, 5, 0), (4, 13, 1)), box("wheel", (12, 5, 0), (13, 13, 1)),
            box("wheel", (4, 8, 0), (12, 10, 1)), box("wheel", (7, 5, 0), (9, 8, 1)), box("wheel", (7, 10, 0), (9, 13, 1)),
            box("dark", (6, 1, 1), (10, 3, 4), faces=("down", "up", "north", "west", "east"))]})
        g.w(bs, {"variants": {f"facing={d}": turned(me, d) for d in ("north", "east", "south", "west", "up", "down")}})
    elif b.model == "garland":
        wood, green = t("trestle_spruce_beam"), t("fairy_light_spruce_leaves")
        head = {"textures": {"particle": wood, "wood": wood, "green": green}}
        put(b.id + "_post", {"parent": "minecraft:block/block"} | head | {"elements": [
            box("wood", (6, 0, 6), (10, 16, 10), cull=("down", "up"))]})
        # the upper rail wound round with green and small lights, sagging a little half way
        put(b.id + "_side", {"parent": "minecraft:block/block"} | head | {"elements": [
            box("wood", (7, 5, 0), (9, 8, 7), cull=("north",), faces=("down", "up", "north", "west", "east")),
            box("wood", (7, 12, 0), (9, 15, 7), cull=("north",), faces=("down", "up", "north", "west", "east")),
            box("green", (6, 9, 0), (10, 15, 3), cull=("north",)) | {"light_emission": 6}, box("green", (6, 11, 3), (10, 16, 6)) | {"light_emission": 6}]})
        put(b.id + "_inventory", {"parent": "minecraft:block/fence_inventory", "textures": {"texture": wood}} | {"textures": {"texture": wood, "wood": wood, "green": green, "particle": wood}, "elements": [
            box("wood", (6, 0, 0), (10, 16, 4)), box("wood", (6, 0, 12), (10, 16, 16)), box("wood", (7, 5, 4), (9, 8, 12)), box("wood", (7, 12, 4), (9, 15, 12)),
            box("green", (6, 9, 6), (10, 15, 10)), box("green", (6, 11, 4), (10, 16, 6)), box("green", (6, 11, 10), (10, 16, 12))]})
        g.w(bs, {"multipart": [{"apply": {"model": me + "_post"}}] + [{"apply": turned(me + "_side", d), "when": {d: "true"}} for d in SIDES]})
        return me + "_inventory"
    elif b.model == "sugar_rock":
        put(b.id, g.glowing_cube(t(b.id), 8))
        g.w(bs, g.single(b))
    elif b.model == "gold_glow":
        put(b.id, g.glowing_cube(t(b.id), 13))
        g.w(bs, g.single(b))
    elif b.model == "blossom":
        put(b.id, {"parent": "minecraft:block/block", "textures": {"particle": t(b.id), "leaf": t(b.id), "stars": t(b.id + "_glow")}, "elements": [
            cube("#leaf"), cube("#stars", light_emission=14, shade_direction_override="up")]})
        g.w(bs, g.single(b))
    return me


def glass_pipe(b, g, put, bs) -> str:
    """Glass on every side that has no neighbour, and inside it a core that reaches out to the neighbours. Two pixels of air between them, so nothing ever flickers."""
    me, t = g.ref(b.id), g.tex
    put(b.id + "_pane", {"textures": {"particle": t(b.id), "glass": t(b.id)}, "elements": [box("glass", (0, 0, 0), (16, 16, 16), faces=("north",), cull=("north",))]})
    parts = [{"apply": turned(me + "_pane", d), "when": {d: "false"}} for d in ("north", "east", "south", "west", "up", "down")]
    glow = {"empty": 0, "chocolate": 3, "caramel": 13, "berry_syrup": 11, "rainbow_nectar": 15, "steam": 4}
    for contents in CONTENTS[1:]:
        core = {"textures": {"particle": t(b.id), "core": t(f"pipe_{contents}")}}
        lit = lambda e: e | {"light_emission": glow[contents]}  # noqa: B023, E731
        put(f"{b.id}_{contents}_cap", core | {"elements": [lit(box("core", (2, 2, 2), (14, 14, 14), faces=("north",)))]})
        put(f"{b.id}_{contents}_arm", core | {"elements": [lit(box("core", (2, 2, 0), (14, 14, 2), faces=("up", "down", "east", "west")))]})
        for d in ("north", "east", "south", "west", "up", "down"):
            for on, part in (("false", "cap"), ("true", "arm")):
                parts.append({"apply": turned(f"{me}_{contents}_{part}", d), "when": {"contents": contents, d: on}})
    g.w(bs, {"multipart": parts})
    put(b.id + "_item", {"parent": "minecraft:block/cube_all", "textures": {"all": t(b.id)}})
    return me + "_item"


def item_model(iid: str, g) -> bool:
    """Items that are more than one flat picture."""
    path = os.path.join(g.ASSETS, "models", "item", iid + ".json")
    if iid in dict(BUCKETS):
        g.w(path, {"parent": "minecraft:item/generated", "textures": {"layer0": "minecraft:item/bucket", "layer1": f"{NS}:item/{iid}_liquid"}})
    elif iid in dict(TOOLS) or iid == "confectioners_brass_wrench":
        g.w(path, {"parent": "minecraft:item/handheld", "textures": {"layer0": f"{NS}:item/{iid}"}})
    else:
        return False
    g.w(os.path.join(g.ASSETS, "items", iid + ".json"), {"model": {"type": "minecraft:model", "model": f"{NS}:item/{iid}"}})
    return True


# --------------------------------------------------------------------------- loot kinds
def loot(b, g):
    me = f"{NS}:{b.id}"
    fortune = {"type": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:uniform_bonus_count", "parameters": {"bonusMultiplier": 1}}
    some = lambda lo, hi: {"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}  # noqa: E731
    boom = {"type": "minecraft:explosion_decay"}
    silk = "minecraft:tool/can_silk_touch"
    if b.loot == "turf":
        return [{"entries": [{"type": "minecraft:alternatives", "children": [{"type": "minecraft:item", "condition": silk, "name": me},
                {"type": "minecraft:item", "condition": {"type": "minecraft:survives_explosion"}, "name": "minecraft:dirt"}]}], "rolls": 1}]
    if b.loot == "sugar_berries":
        return [{"condition": g.SHEARS_OR_SILK, "entries": [{"type": "minecraft:item", "name": me}], "rolls": 1},
                {"condition": {"type": "minecraft:inverted", "term": g.SHEARS_OR_SILK}, "entries": [{"type": "minecraft:item", "name": "minecraft:sweet_berries", "modifier": [some(1, 2), fortune, boom]}], "rolls": 1}]
    if b.loot == "truffle":                      # gold for the piglins, and the heart of a golden truffle
        whole = {"type": "minecraft:item", "condition": silk, "name": me}
        return [{"entries": [{"type": "minecraft:alternatives", "children": [whole, {"type": "minecraft:item", "name": "minecraft:gold_nugget", "modifier": [some(3, 8), fortune, boom]}]}], "rolls": 1},
                {"condition": {"type": "minecraft:inverted", "term": silk}, "entries": [{"type": "minecraft:item", "name": f"{NS}:truffle_shard", "modifier": [some(1, 2), boom]}], "rolls": 1}]
    return None


# --------------------------------------------------------------------------- recipes
def recipes(shaped, shapeless, cook, cut, mix, shapes) -> None:
    n = lambda s: f"{NS}:{s}"  # noqa: E731
    sugar, essence, cocoa = n("crystallized_sugar_shard"), n("peppermint_essence"), n("cocoa_ingot")
    # sweets
    shaped("marshmallow_block", ["##", "##"], {"#": n("marshmallow")}, n("marshmallow_block"))
    shapeless("marshmallow_from_block", [n("marshmallow_block")], n("marshmallow"), 4)
    shapeless("marshmallow", ["minecraft:sugar", "minecraft:sugar", "minecraft:egg"], n("marshmallow"), 3)
    shapeless("pink_marshmallow_block", [n("marshmallow_block"), "minecraft:pink_dye"], n("pink_marshmallow_block"))
    cook("toasted_marshmallow_block", "smoking", n("marshmallow_block"), n("toasted_marshmallow_block"), 0.1, 80, "food")
    shaped("graham_wafer", ["W", "S", "W"], {"W": "minecraft:wheat", "S": "minecraft:sugar"}, n("graham_wafer"), 4)
    cut("graham_wafer_from_stone", n("graham_wafer_stone"), n("graham_wafer"), 4)
    shaped("graham_wafer_stone", ["##", "##"], {"#": n("graham_wafer")}, n("graham_wafer_stone"))
    shapes("graham_wafer", "graham_wafer_stone", "sl")
    shapeless("marshmallow_skewer", ["minecraft:stick", n("marshmallow"), n("marshmallow")], n("marshmallow_skewer"))
    cook("toasted_marshmallow_skewer", "smelting", n("marshmallow_skewer"), n("toasted_marshmallow_skewer"), 0.2, 200, "food")
    cook("toasted_marshmallow_skewer_from_smoking", "smoking", n("marshmallow_skewer"), n("toasted_marshmallow_skewer"), 0.2, 100, "food")
    cook("toasted_marshmallow_skewer_from_campfire", "campfire_cooking", n("marshmallow_skewer"), n("toasted_marshmallow_skewer"), 0.2, 300, "food")
    shaped("campfire_smore", ["G", "M", "C"], {"G": n("graham_wafer"), "M": n("marshmallow"), "C": cocoa}, n("campfire_smore"), 2)
    shapeless("caramel_apple", ["minecraft:apple", "minecraft:apple", "minecraft:apple", "minecraft:apple", "minecraft:stick", "minecraft:stick", "minecraft:stick", "minecraft:stick", n("caramel_bucket")], n("caramel_apple"), 4)
    shapeless("hot_cocoa_mug_from_chocolate", [n("chocolate_bucket"), *[n("empty_mug")] * 4], n("hot_cocoa_mug"), 4)
    shaped("cocoa_ingot", ["###", "#B#", "###"], {"#": "minecraft:cocoa_beans", "B": n("chocolate_bucket")}, cocoa, 4)
    shaped("golden_truffle", ["TIT", "ICI", "TIT"], {"T": n("truffle_shard"), "I": cocoa, "C": n("caramel_bucket")}, n("golden_truffle"), 2)
    shapeless("sugar_rush_elixir", [n("syrup_bucket"), sugar, *["minecraft:glass_bottle"] * 3], n("sugar_rush_elixir"), 3)
    shapeless("mint_rush_tonic", [n("peppermint_spring_bucket"), essence, *["minecraft:glass_bottle"] * 3], n("mint_rush_tonic"), 3)
    # what the lollipops and the peppermint trees give the smith
    cook("crystallized_sugar_shard", "smelting", SMALL_LOLLIPOPS, sugar, 0.2, 200)
    shapeless("peppermint_essence", [n("stripped_peppermint_log"), "minecraft:glass_bottle"], essence, 2)
    # wood and stone
    shapeless("dark_chocolate_planks", [n("dark_chocolate_log")], n("dark_chocolate_planks"), 4, "building", "planks")
    shapes("dark_chocolate", "dark_chocolate_planks", "slf")
    shapes("peppermint_stone", "peppermint_stone", "sl")
    for name in ("peppermint_stone", "graham_wafer"):
        of = "graham_wafer_stone" if name == "graham_wafer" else name
        cut(f"{name}_stairs_from_stonecutting", n(of), n(f"{name}_stairs"))
        cut(f"{name}_slab_from_stonecutting", n(of), n(f"{name}_slab"), 2)
    shaped("icing_vines", ["S", "S", "S"], {"S": n("white_icing_block")}, n("icing_vines"), 6)
    # plumbing
    shaped("glass_fluid_pipe", ["GCG", "G G", "GCG"], {"G": "minecraft:glass", "C": "minecraft:copper_ingot"}, n("glass_fluid_pipe"), 8)
    shaped("copper_pipe_joint", ["NCN", "C C", "NCN"], {"N": "minecraft:copper_nugget", "C": "minecraft:copper_ingot"}, n("copper_pipe_joint"), 4)
    shapeless("copper_pipe_valve", [n("copper_pipe_joint"), "minecraft:lever"], n("copper_pipe_valve"))
    shapeless("copper_pump_joint", [n("copper_pipe_joint"), "minecraft:piston"], n("copper_pump_joint"))
    # railway
    shaped("trestle_spruce_beam", [" N ", "NLN", " N "], {"N": "minecraft:iron_nugget", "L": "minecraft:spruce_log"}, n("trestle_spruce_beam"), 2)
    shaped("garland_railing", ["LLL", "#S#", "#S#"], {"L": n("fairy_light_spruce_leaves"), "#": "minecraft:spruce_planks", "S": "minecraft:stick"}, n("garland_railing"), 3)
    # gold
    shaped("golden_ribbon_block", ["GWG", "WSW", "GWG"], {"G": "minecraft:gold_nugget", "W": "minecraft:yellow_wool", "S": "minecraft:glowstone_dust"}, n("golden_ribbon_block"), 4)
    shaped("ribbon_vine", ["#", "#"], {"#": n("golden_ribbon_block")}, n("ribbon_vine"), 8)
    shaped("hanging_star_bell", ["GCG", "GSG", "GGG"], {"G": "minecraft:gold_ingot", "C": "minecraft:iron_chain", "S": n("aurora_star_ingot")}, n("hanging_star_bell"), 2)
    # the arsenal
    for name, base in (("candy_cane_battleaxe", "minecraft:diamond_axe"), ("candy_cane_pickaxe", "minecraft:diamond_pickaxe")):
        shaped(name, ["SAS", "CTC", "SPS"], {"S": sugar, "A": n("aurora_star_ingot"), "C": cocoa, "T": base, "P": essence}, n(name), 1, "equipment")
