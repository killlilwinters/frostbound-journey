"""Blocks and items of the sweet lands, the cloud reefs and the Confectionery Works: tables, models, recipes and loot. gen_assets.py loads this and writes everything."""
from __future__ import annotations

import os

import camp_assets
import cotton_assets
import ghost_assets
import ornament_assets
import range_assets
import sweet_words
import works_assets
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
FLUIDS = (("liquid_chocolate", "Liquid Chocolate"), ("liquid_caramel", "Liquid Golden Caramel"), ("berry_syrup", "Luminous Berry Syrup"), ("peppermint_spring_water", "Peppermint Spring Water"), ("pink_lemonade", "Pink Lemonade"))


def blocks(B, family) -> list:
    return [
        # ---- Chocolate River & Lollipop Valley
        B("mint_sugar_grass", "Mint Sugar Grass", model="turf", tool="shovel", loot="turf", tags=[*SNOWY, "minecraft:animals_spawnable_on"]),
        B("mint_tuft", "Mint Tuft", model="cross", tool=None, loot="shears"),
        B("sugar_berry_tuft", "Sugar Berry Tuft", model="cross", tool=None, loot="sugar_berries"),
        B("chocolate_pebbles", "Chocolate Pebbles", model="pebbles", tool=None),
        B("river_frost", "River Frost", model="river_frost", tool=None, loot="none", item=False),
        *(B(i, name, model="fluid", tool=None, loot="none", item=False, tags=[f"{NS}:warmth_sources"] if i != "pink_lemonade" else []) for i, name in FLUIDS),
        *(B(f"{i.removeprefix('liquid_')}_cauldron", f"{name.removeprefix('Liquid ')} Cauldron", model="full_cauldron", loot="cauldron", item=False, tex={"particle": i}, tags=["minecraft:cauldrons"]) for i, name in FLUIDS),
        *family(B, "candy_cane", "Candy Cane", "candy_cane_block", "f", "axe"),
        B("cocoa_mugs", "Mugs of Cocoa", model="mugs", tool=None, loot="none", item=False),
        B("mill_wheel", "Mill Wheel", model="axle", tool="axe"),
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
        B("steam_exhaust_vent", "Steam Exhaust Vent", model="cube_bt", tags=[f"{NS}:warmth_sources"],
          tex={"top": "steam_exhaust_vent_top", "bottom": "copper_pipe_joint", "side": "steam_exhaust_vent"}),
        # ---- Toy-Train Alpine Pass
        B("aurora_tunnel_crystal", "Aurora Tunnel Crystal", model="tunnel_crystal", loot="silk:"),
        B("trestle_spruce_beam", "Trestle Spruce Beam", model="column", tool="axe"),
        B("garland_railing", "Garland Railing", model="garland", tool="axe", tags=["minecraft:wooden_fences"], item_tags=["minecraft:wooden_fences"]),
        B("striped_rail_signal", "Striped Rail Signal", model="signal"),
        B("rail_portal", "The Dark of the Tunnel", tool=None, loot="none", item=False),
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
        B("golden_snow_crocus", "Golden Snow Crocus", model="bright_cross", tool=None),
        B("frost_crystal_tuft", "Frost Crystal Tuft", model="bright_cross", tool=None, loot="silk:"),
        B("star_blossom_leaves", "Star Blossom Leaves", model="blossom", tool="hoe", loot="leaves", tags=["minecraft:leaves"], item_tags=["minecraft:leaves"]),
        B("celestial_light_beam", "Light of the Solstice", model="unseen", tex={"particle": "golden_ribbon_block"}, tool=None, loot="none", item=False),
        # ---- Spun-Sugar Cloud Reefs
        B("cotton_candy_cloud_pink", "Pink Cotton Candy Cloud", tool="shovel", tags=GROUND, item_tags=[f"{NS}:cotton_candy"]),
        B("cotton_candy_cloud_cyan", "Cyan Cotton Candy Cloud", tool="shovel", tags=GROUND, item_tags=[f"{NS}:cotton_candy"]),
        B("hanging_star_bell", "Hanging Star Bell", model="gold_glow"),
        # ---- The Solstice Confectionery Works
        *works_assets.blocks(B),
        *ornament_assets.blocks(B),
        *range_assets.blocks(B),
        *camp_assets.blocks(B),
        *ghost_assets.blocks(B),
        *cotton_assets.blocks(B),
    ]


ITEMS = [
    ("cocoa_ingot", "Cocoa Ingot"), ("crystallized_sugar_shard", "Crystallized Sugar Shard"), ("peppermint_essence", "Peppermint Essence"), ("truffle_shard", "Truffle Shard"),
    ("confectioners_brass_wrench", "Confectioner's Brass Wrench"), ("golden_confectioner_key", "Golden Confectioner Key"),
    ("marshmallow", "Marshmallow"), ("graham_wafer", "Graham Wafer"), ("marshmallow_skewer", "Marshmallow Skewer"), ("toasted_marshmallow_skewer", "Toasted Marshmallow Skewer"),
    ("campfire_smore", "Campfire S'more"), ("caramel_apple", "Caramel Apple"), ("golden_truffle", "Golden Truffle"),
    ("gift_minecart", "Gift Minecart"), ("festive_locomotive", "Festive Locomotive"), ("rainbow_nectar", "Rainbow Nectar"), ("sugar_rush_elixir", "Sugar Rush Elixir"), ("mint_rush_tonic", "Mint Rush Tonic"),
    *cotton_assets.ITEMS,
]
BUCKETS = [("chocolate_bucket", "Bucket of Chocolate"), ("caramel_bucket", "Bucket of Caramel"), ("syrup_bucket", "Bucket of Berry Syrup"), ("peppermint_spring_bucket", "Bucket of Peppermint Water"), ("pink_lemonade_bucket", "Bucket of Pink Lemonade")]
TOOLS = [("candy_cane_battleaxe", "Candy Cane Battleaxe"), ("candy_cane_pickaxe", "Candy Cane Pickaxe")]

LANG = {f"item.{NS}.{i}": name for i, name in BUCKETS + TOOLS} | works_assets.LANG | range_assets.LANG | cotton_assets.LANG | {
    **sweet_words.lang(),
    f"entity.{NS}.deputy": "Deputy",
    "subtitles.frostbound.block.pipe.thrum": "Pump thrums",
    "subtitles.frostbound.block.pipe.gurgle": "Pipe gurgles",
    "subtitles.frostbound.block.trestle.creak": "Trestle creaks",
    "subtitles.frostbound.entity.train.chug": "Locomotive chugs",
    "subtitles.frostbound.entity.train.whistle": "Train whistles",
    "subtitles.frostbound.entity.train.bell": "Train bell rings",
    "entity.frostbound.festive_locomotive": "Festive Locomotive",
    "entity.frostbound.gift_minecart": "Gift Minecart",
    "message.frostbound.train.coupled": "Coupled. Cars on this train: %s",
    "message.frostbound.train.full": "This engine pulls no more than eight.",
    "message.frostbound.train.no_cart": "No cart stands close enough behind the train.",
    "message.frostbound.train.not_yours": "The label says: For somebody else.",
    "biome.frostbound.chocolate_river_valley": "Chocolate River Valley",
    "biome.frostbound.glass_pipe_caramel_gorge": "Glass-Pipe Gorge",
    "biome.frostbound.marshmallow_snowdrifts": "Marshmallow Basin",
    "biome.frostbound.toy_train_alpine_pass": "Toy-Train Pass",
    "biome.frostbound.praline_caramel_badlands": "Praline Badlands",
    "biome.frostbound.peppermint_geyser_springs": "Peppermint Springs",
    "biome.frostbound.heaven_touched_solstice_glade": "Heaven-Touched Solstice Glade",
    "biome.frostbound.spun_sugar_cloud_reefs": "Spun-Sugar Cloud Reefs",
}

MODELS = (*works_assets.MODELS, *ornament_assets.MODELS, *range_assets.MODELS, *ghost_assets.MODELS, *cotton_assets.MODELS, "signal", "mugs", "axle", "pebbles", "river_frost", "full_cauldron", "tunnel_crystal", "bright_cross", "turf", "hanging_icing", "glass_pipe", "valve", "garland", "sugar_rock", "gold_glow", "blossom", "unseen")

# What stays bare when it snows
BARE = [*ghost_assets.BARE, *cotton_assets.BARE, "pressure_valve", "sweet_conveyor", "steam_shutter", "vault_lock", "dispatch_lever", "mint_sugar_grass", "glass_fluid_pipe", "copper_pipe_valve", "mint_rock_candy", "white_rock_candy", "pink_rock_candy", "golden_ribbon_block", "hanging_star_bell",
        "cotton_candy_cloud_pink", "cotton_candy_cloud_cyan", "marshmallow_block", "pink_marshmallow_block", "toasted_marshmallow_block", "geyser_vent_block",
        "peppermint_stone", "peppermint_stone_stairs", "peppermint_stone_slab"]                    # the hot springs keep it warm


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
    if b.model in ornament_assets.MODELS:
        return ornament_assets.model(b, g)
    if b.model in range_assets.MODELS:
        return range_assets.model(b, g)
    if b.model in ghost_assets.MODELS:
        return ghost_assets.model(b, g)
    if b.model in cotton_assets.MODELS:
        return cotton_assets.model(b, g)
    if b.model in works_assets.MODELS:
        return works_assets.model(b, g, put, bs, me, t, turned)
    if b.model == "turf":
        put(b.id, {"parent": "minecraft:block/block", "textures": {"particle": "minecraft:block/dirt", "earth": "minecraft:block/dirt", "top": t(b.id), "side": t(b.id + "_side")}, "elements": [
            {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {d: {"uv": [0, 0, 16, 16], "texture": "#top" if d == "up" else "#earth", "cullface": d} for d in ("down", "up", *SIDES)}},
            {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {d: {"uv": [0, 0, 16, 16], "texture": "#side", "cullface": d} for d in SIDES}}]})
        g.w(bs, g.single(b))
    elif b.model == "unseen":
        put(b.id, {"textures": {"particle": t(b.tex["particle"])}})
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
    elif b.model == "signal":
        mast, lamp = {"particle": t(b.id + "_mast"), "mast": t(b.id + "_mast")}, lambda hue: {"lamp": t(f"{b.id}_{hue}"), "cap": t(b.id + "_cap")}
        put(b.id + "_pole", {"parent": "minecraft:block/block", "textures": mast, "elements": [box("mast", (6, 0, 6), (10, 16, 10), cull=("down", "up"))]})
        for hue, light in (("amber", 11), ("green", 13)):
            put(f"{b.id}_{hue}", {"parent": "minecraft:block/block", "textures": mast | lamp(hue), "elements": [
                box("mast", (6, 0, 6), (10, 5, 10), faces=("down", "north", "south", "west", "east"), cull=("down",)),
                {"from": [3, 5, 3], "to": [13, 13, 13], "light_emission": light, "faces": {d: {"uv": [3, 4, 13, 12], "texture": "#lamp"} for d in SIDES}},
                box("cap", (3, 4, 3), (13, 5, 13)), box("cap", (2, 13, 2), (14, 15, 14)), box("cap", (6, 15, 6), (10, 16, 10), faces=("up", "north", "south", "west", "east"))]})
        g.w(bs, {"variants": {f"green={str(green).lower()},lamp={str(top).lower()}": {"model": f"{me}_{('green' if green else 'amber') if top else 'pole'}"} for green in (True, False) for top in (True, False)}})
        return me + "_amber"
    elif b.model == "bright_cross":
        put(b.id, {"parent": "minecraft:block/cross_emissive", "textures": {"cross": t(b.id), "cross_emissive": t(b.id)}})
        g.w(bs, g.single(b))
        return g.generated_item(b.id, t(b.id))
    elif b.model == "tunnel_crystal":
        variants = {}
        for hue in ("cyan", "violet", "gold"):
            put(f"{b.id}_{hue}", {"parent": "minecraft:block/cross_emissive", "textures": {"cross": t(f"{b.id}_{hue}"), "cross_emissive": t(f"{b.id}_{hue}")}})
            for d, (x, y) in {"down": (180, 0), "east": (90, 90), "north": (90, 0), "south": (90, 180), "up": (0, 0), "west": (90, 270)}.items():
                variants[f"facing={d},hue={hue}"] = {"model": f"{me}_{hue}"} | ({"x": x} if x else {}) | ({"y": y} if y else {})
        g.w(bs, {"variants": variants})
        return g.generated_item(b.id, t(b.id + "_cyan"))
    elif b.model == "full_cauldron":
        water = b.tex["particle"]
        put(b.id, {"parent": "minecraft:block/template_cauldron_full", "textures": {
            "bottom": "minecraft:block/cauldron_bottom", "content": t(water + "_still"), "inside": "minecraft:block/cauldron_inner",
            "particle": "minecraft:block/cauldron_side", "side": "minecraft:block/cauldron_side", "top": "minecraft:block/cauldron_top"}})
        g.w(bs, g.single(b))
    elif b.model == "mugs":
        at = {1: [(6, 6, "e")], 2: [(2, 5, "s"), (10, 8, "n")], 3: [(2, 2, "s"), (10, 4, "s"), (5, 10, "e")], 4: [(2, 2, "s"), (10, 2, "s"), (2, 10, "n"), (10, 9, "e")]}
        for full in ("full", "empty"):
            for n, places in at.items():
                parts = []
                for x, z, ear in places:
                    parts.append(box("glaze", (x, 0, z), (x + 4, 5, z + 4), faces=("down", "north", "south", "west", "east")))
                    parts.append({"from": [x, 0, z], "to": [x + 4, 4.6 if full == "full" else 5, z + 4], "faces": {"up": {"uv": [6, 6, 10, 10], "texture": "#in"}}})
                    dx, dz = {"e": (4, 1.5), "s": (1.5, 4), "n": (1.5, -1)}[ear]
                    parts.append({"from": [x + dx, 1, z + dz], "to": [x + dx + 1, 4, z + dz + 1], "faces": {d: {"uv": [1, 4, 2, 7], "texture": "#glaze"} for d in SIDES + ("up", "down")}})
                put(f"{b.id}_{n}_{full}", {"parent": "minecraft:block/block", "textures": {"particle": t("cocoa_mug"), "glaze": t("cocoa_mug"), "in": t(f"cocoa_mug_{full}")}, "elements": parts})
        g.w(bs, {"variants": {f"full={'true' if full == 'full' else 'false'},mugs={n}": [{"model": f"{me}_{n}_{full}"} | ({"y": y} if y else {}) for y in (0, 90, 180, 270)] for n in at for full in ("full", "empty")}})
        return None
    elif b.model == "axle":
        wood, end = t("dark_chocolate_log"), t("dark_chocolate_log_top")
        put(b.id, {"parent": "minecraft:block/block", "textures": {"particle": wood, "wood": wood, "end": end}, "elements": [box("wood", (4, 0, 4), (12, 16, 12), up="end", down="end")]})
        g.w(bs, {"variants": {"axis=y": {"model": me}, "axis=z": {"model": me, "x": 90}, "axis=x": {"model": me, "x": 90, "y": 90}}})
        g.w(os.path.join(g.ASSETS, "models", "item", b.id + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/{b.id}"}})
        return f"{NS}:item/{b.id}"
    elif b.model == "pebbles":
        # three crumbs that rolled apart; turned four ways, so no two places look alike
        put(b.id, {"parent": "minecraft:block/thin_block", "textures": {"particle": t(b.id), "rock": t(b.id)}, "elements": [
            box("rock", (2, 0, 8), (7, 3, 13)), box("rock", (3, 3, 9), (6, 4, 12), faces=("up", "north", "south", "west", "east")), box("rock", (9, 0, 3), (13, 2, 7)), box("rock", (11, 0, 11), (13, 1, 13))]})
        g.w(bs, {"variants": {"": [{"model": me} | ({"y": y} if y else {}) for y in (0, 90, 180, 270)]}})
    elif b.model == "river_frost":
        # one picture for every way of lying at the bank, drawn with the river to the north, and turned
        variants = {}
        for k, name in enumerate(("0000", "1000", "1100", "1010", "1110", "1111")):                    # which sides are open: north, east, south, west
            put(f"{b.id}_{k}", {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": {"particle": t(f"{b.id}_{k}"), "frost": t(f"{b.id}_{k}")},
                                "elements": [{"from": [0, 0.25, 0], "to": [16, 0.25, 16], "faces": {f: {"uv": uv, "texture": "#frost"} for f, uv in (("down", [0, 16, 16, 0]), ("up", [0, 0, 16, 16]))}}]})
            for turn in range(4 if k else 1):
                lies = name[4 - turn:] + name[:4 - turn]
                variants.setdefault(",".join(f"{side}={'false' if lies[i] == '1' else 'true'}" for i, side in enumerate(SIDES)), {"model": f"{me}_{k}"} | ({"y": turn * 90} if turn else {}))
        assert len(variants) == 16, len(variants)
        g.w(bs, {"variants": variants})
        return None
    elif b.model == "sugar_rock":
        put(b.id, g.glowing_cube(t(b.id), 8))
        g.w(bs, g.single(b))
    elif b.model == "gold_glow":
        put(b.id, g.glowing_cube(t(b.id), 13))
        g.w(bs, g.single(b))
    elif b.model == "blossom":
        put(b.id, {"parent": "minecraft:block/block", "textures": {"particle": t(b.id), "leaf": t(b.id), "stars": t(b.id + "_glow")}, "elements": [
            cube("#leaf"), cube("#stars", light_emission=14, shade_direction_override="up")]})
        put(b.id + "_1", {"parent": "minecraft:block/cube_all", "textures": {"all": t(b.id + "_1")}})                    # boughs without a blossom, or the crown looks printed
        g.w(bs, {"variants": {"": [{"model": me, "weight": 3}, {"model": me + "_1", "weight": 2}]}})
    return me


def glass_pipe(b, g, put, bs) -> str:
    """Glass on every side that has no neighbour, and a core behind it with two pixels of air between, so nothing ever flickers.
    In a straight run the core streams along the pipe; at bends and ends it turns over on the spot. Each core has a calm and a bright twin,
    and the client shows the one that belongs to the state of the world (frostbound:by_year). In the cursed winter some stretches wear rime."""
    me, t = g.ref(b.id), g.tex
    every = ("north", "east", "south", "west", "up", "down")
    across = {"north": "south", "south": "north", "east": "west", "west": "east", "up": "down", "down": "up"}
    put(b.id + "_pane", {"textures": {"particle": t(b.id), "glass": t(b.id)}, "elements": [box("glass", (0, 0, 0), (16, 16, 16), faces=("north",), cull=("north",))]})
    frost = box("rime", (0, 0, 0), (16, 16, 16), faces=("north",), cull=("north",))
    frost["from"][2] = 0.5
    put(b.id + "_rime", {"textures": {"particle": t(b.id), "rime": t("pipe_rime")}, "elements": [frost]})
    parts = [{"apply": turned(me + "_pane", d), "when": {d: "false"}} for d in every]
    parts += [{"apply": {"type": f"{NS}:by_year", "winter": turned(me + "_rime", d), "share": 0.14}, "when": {"AND": [{d: "false"}, {"contents": "|".join(CONTENTS[1:])}]}} for d in every]
    glow = {"chocolate": 3, "caramel": 13, "berry_syrup": 11, "rainbow_nectar": 15, "steam": 4}

    def straight(d: str, yes: bool) -> dict:
        """Is the pipe a straight run through side d, with nothing to either hand?"""
        rest = [o for o in every if o not in (d, across[d])]
        if yes:
            return {d: "true", across[d]: "true"} | {o: "false" for o in rest}
        return {"OR": [{d: "false"}, {across[d]: "false"}] + [{o: "true"} for o in rest]}

    for contents in CONTENTS[1:]:
        lit = lambda e: e | {"light_emission": glow[contents]}  # noqa: B023, E731
        for twin in ("", "_bright"):
            still, run = {"particle": t(b.id), "core": t(f"pipe_{contents}{twin}")}, {"particle": t(b.id), "core": t(f"pipe_{contents}_run{twin}")}
            put(f"{b.id}_{contents}_cap{twin}", {"textures": still, "elements": [lit(box("core", (2, 2, 2), (14, 14, 14), faces=("north",)))]})
            put(f"{b.id}_{contents}_arm{twin}", {"textures": still, "elements": [lit(box("core", (2, 2, 0), (14, 14, 2), faces=("up", "down", "east", "west")))]})
            # from north to south; the turns lay the streaming picture along the pipe on every side
            sides = {"up": 0, "down": 180, "west": 270, "east": 90}
            put(f"{b.id}_{contents}_run{twin}", {"textures": run, "elements": [lit({"from": [2, 2, 0], "to": [14, 14, 16], "faces": {
                d: {"uv": [2, 0, 14, 16], "texture": "#core"} | ({"rotation": r} if r else {}) for d, r in sides.items()}})]})
        both = lambda part, d: {"type": f"{NS}:by_year", "winter": turned(f"{me}_{contents}_{part}", d), "new_year": turned(f"{me}_{contents}_{part}_bright", d)}  # noqa: B023, E731
        for d in ("north", "west", "up"):
            parts.append({"apply": both("run", d), "when": {"contents": contents} | straight(d, True)})
        for d in every:
            beside = [a for a in ("north", "east", "up") if a not in (d, across[d])]
            parts.append({"apply": both("cap", d), "when": {"AND": [{"contents": contents, d: "false"}] + [straight(a, False) for a in beside]}})
            parts.append({"apply": both("arm", d), "when": {"AND": [{"contents": contents, d: "true"}, straight(d, False)]}})
    g.w(bs, {"multipart": parts})
    put(b.id + "_item", {"parent": "minecraft:block/cube_all", "textures": {"all": t(b.id)}})
    return me + "_item"


def item_model(iid: str, g) -> bool:
    """Items that are more than one flat picture."""
    path = os.path.join(g.ASSETS, "models", "item", iid + ".json")
    if iid.endswith("_bucket"):                    # the metal is the game's, and our liquid covers its water (tools/textures/buckets.py)
        g.w(path, {"parent": "minecraft:item/generated", "textures": {"layer0": "minecraft:item/water_bucket", "layer1": f"{NS}:item/{iid}_liquid"}})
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
    if b.loot == "bars":
        more = [{"type": "minecraft:set_count", "count": n, "condition": {"type": "minecraft:match_block", "blocks": me, "state": {"layers": str(n)}}} for n in (2, 3, 4)]
        return [{"entries": [{"type": "minecraft:item", "name": me, "modifier": [*more, boom]}], "rolls": 1}]
    if b.loot == "cauldron":
        return [{"condition": {"type": "minecraft:survives_explosion"}, "entries": [{"type": "minecraft:item", "name": "minecraft:cauldron"}], "rolls": 1}]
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
    # for the wall and the mantelpiece
    shaped("evergreen_wreath", ["LBL", "L L", "LWL"], {"L": "minecraft:spruce_leaves", "B": "minecraft:sweet_berries", "W": "minecraft:red_wool"}, n("evergreen_wreath"), 2, cat="misc")
    for c in ("red", "green"):
        shaped(f"{c}_stocking", ["SW ", " W ", " WW"], {"S": "minecraft:string", "W": f"minecraft:{c}_wool"}, n(f"{c}_stocking"), 2, group="stocking", cat="misc")
    shaped("marshmallow_block", ["##", "##"], {"#": n("marshmallow")}, n("marshmallow_block"))
    shapeless("marshmallow_from_block", [n("marshmallow_block")], n("marshmallow"), 4, group="marshmallow")
    shapeless("marshmallow", ["minecraft:sugar", "minecraft:sugar", "#minecraft:eggs"], n("marshmallow"), 3, group="marshmallow")
    shapeless("pink_marshmallow_block", [n("marshmallow_block"), "minecraft:pink_dye"], n("pink_marshmallow_block"), cat="building")
    cook("toasted_marshmallow_block", "smoking", n("marshmallow_block"), n("toasted_marshmallow_block"), 0.1, 80, "food")
    shaped("graham_wafer", ["W", "S", "W"], {"W": "minecraft:wheat", "S": "minecraft:sugar"}, n("graham_wafer"), 4, cat="misc")
    cut("graham_wafer_from_stone", n("graham_wafer_stone"), n("graham_wafer"), 4)
    shaped("graham_wafer_stone", ["##", "##"], {"#": n("graham_wafer")}, n("graham_wafer_stone"))
    shapes("graham_wafer", "graham_wafer_stone", "sl")
    shapeless("marshmallow_skewer", ["minecraft:stick", n("marshmallow"), n("marshmallow")], n("marshmallow_skewer"))
    cook("toasted_marshmallow_skewer", "smelting", n("marshmallow_skewer"), n("toasted_marshmallow_skewer"), 0.2, 200, "food")
    cook("toasted_marshmallow_skewer_from_smoking", "smoking", n("marshmallow_skewer"), n("toasted_marshmallow_skewer"), 0.2, 100, "food")
    cook("toasted_marshmallow_skewer_from_campfire", "campfire_cooking", n("marshmallow_skewer"), n("toasted_marshmallow_skewer"), 0.2, 300, "food")
    shaped("campfire_smore", ["G", "M", "C"], {"G": n("graham_wafer"), "M": n("marshmallow"), "C": cocoa}, n("campfire_smore"), 2, cat="misc")
    shapeless("caramel_apple", ["minecraft:apple", "minecraft:apple", "minecraft:apple", "minecraft:apple", "minecraft:stick", "minecraft:stick", "minecraft:stick", "minecraft:stick", n("caramel_bucket")], n("caramel_apple"), 4)
    shapeless("hot_cocoa_mug_from_chocolate", [n("chocolate_bucket"), *[n("empty_mug")] * 4], n("hot_cocoa_mug"), 4, group="hot_cocoa_mug")
    shaped("cocoa_ingot", ["###", "#B#", "###"], {"#": "minecraft:cocoa_beans", "B": n("chocolate_bucket")}, cocoa, 4, cat="misc")
    shaped("golden_truffle", ["TIT", "ICI", "TIT"], {"T": n("truffle_shard"), "I": cocoa, "C": n("caramel_bucket")}, n("golden_truffle"), 2, cat="misc")
    shapeless("sugar_rush_elixir", [n("syrup_bucket"), sugar, *["minecraft:glass_bottle"] * 3], n("sugar_rush_elixir"), 3)
    shapeless("mint_rush_tonic", [n("peppermint_spring_bucket"), essence, *["minecraft:glass_bottle"] * 3], n("mint_rush_tonic"), 3)
    # what the lollipops and the peppermint trees give the smith
    cook("crystallized_sugar_shard", "smelting", SMALL_LOLLIPOPS, sugar, 0.2, 200, group="crystallized_sugar_shard")
    shapeless("peppermint_essence", [n("stripped_peppermint_log"), "minecraft:glass_bottle"], essence, 2, group="peppermint_essence")
    shapeless("peppermint_essence_from_candy", [n("red_candy_block"), "minecraft:glass_bottle"], essence, group="peppermint_essence")
    cook("crystallized_sugar_shard_from_candy", "smelting", n("white_candy_block"), sugar, 0.2, 200, group="crystallized_sugar_shard")
    shaped("mill_wheel", ["SPS", "PLP", "SPS"], {"S": n("dark_chocolate_slab"), "P": n("dark_chocolate_planks"), "L": n("dark_chocolate_log")}, n("mill_wheel"), cat="misc")
    # wood and stone
    shapeless("dark_chocolate_planks", [n("dark_chocolate_log")], n("dark_chocolate_planks"), 4, "building", "planks")
    shapes("dark_chocolate", "dark_chocolate_planks", "slf")
    shapes("candy_cane", "candy_cane_block", "f")
    shapes("peppermint_stone", "peppermint_stone", "sl")
    for name in ("peppermint_stone", "graham_wafer"):
        of = "graham_wafer_stone" if name == "graham_wafer" else name
        cut(f"{name}_stairs_from_stonecutting", n(of), n(f"{name}_stairs"))
        cut(f"{name}_slab_from_stonecutting", n(of), n(f"{name}_slab"), 2)
    shaped("icing_vines", ["S", "S", "S"], {"S": n("white_icing_block")}, n("icing_vines"), 6, cat="misc")
    # plumbing
    shaped("glass_fluid_pipe", ["GCG", "G G", "GCG"], {"G": "minecraft:glass", "C": "minecraft:copper_ingot"}, n("glass_fluid_pipe"), 8, cat="misc")
    shaped("copper_pipe_joint", ["NCN", "C C", "NCN"], {"N": "minecraft:copper_nugget", "C": "minecraft:copper_ingot"}, n("copper_pipe_joint"), 4, cat="misc")
    shapeless("copper_pipe_valve", [n("copper_pipe_joint"), "minecraft:lever"], n("copper_pipe_valve"))
    shapeless("copper_pump_joint", [n("copper_pipe_joint"), "minecraft:piston"], n("copper_pump_joint"))
    shapeless("steam_exhaust_vent", [n("copper_pipe_joint"), "minecraft:iron_bars"], n("steam_exhaust_vent"))
    works_assets.recipes(shaped, shapeless)
    range_assets.recipes(shaped)
    camp_assets.recipes(shaped)
    ghost_assets.recipes(shaped)
    cotton_assets.recipes(shaped, shapeless)
    # railway
    shaped("trestle_spruce_beam", [" N ", "NLN", " N "], {"N": "minecraft:iron_nugget", "L": "minecraft:spruce_log"}, n("trestle_spruce_beam"), 2)
    shaped("garland_railing", ["LLL", "#S#", "#S#"], {"L": n("fairy_light_spruce_leaves"), "#": "minecraft:spruce_planks", "S": "minecraft:stick"}, n("garland_railing"), 3, cat="misc")
    shaped("striped_rail_signal", ["ILI", " W ", " R "], {"I": "minecraft:iron_ingot", "L": "minecraft:redstone_lamp", "W": n("candy_cane_block"), "R": "minecraft:redstone"}, n("striped_rail_signal"), 3, cat="redstone")
    shaped("festive_locomotive", ["BGI", "FKR", "IMI"], {"B": "minecraft:bell", "G": "minecraft:gold_ingot", "I": "minecraft:iron_ingot", "F": "minecraft:furnace", "K": "minecraft:cauldron", "R": "minecraft:redstone_block", "M": "minecraft:minecart"}, n("festive_locomotive"), cat="misc")
    for colour in ("red", "green", "blue", "gold"):
        shapeless(f"gift_minecart_{colour}", ["minecraft:minecart", n(f"{colour}_gift_block")], n("gift_minecart"), group="gift_minecart")
    # gold
    shaped("golden_ribbon_block", ["GWG", "WSW", "GWG"], {"G": "minecraft:gold_nugget", "W": "minecraft:yellow_wool", "S": "minecraft:glowstone_dust"}, n("golden_ribbon_block"), 4)
    shaped("ribbon_vine", ["#", "#"], {"#": n("golden_ribbon_block")}, n("ribbon_vine"), 8, cat="misc")
    shaped("hanging_star_bell", ["GCG", "GSG", "GGG"], {"G": "minecraft:gold_ingot", "C": "minecraft:iron_chain", "S": n("aurora_star_ingot")}, n("hanging_star_bell"), 2, cat="misc")
    # the arsenal
    for name, base in (("candy_cane_battleaxe", "minecraft:diamond_axe"), ("candy_cane_pickaxe", "minecraft:diamond_pickaxe")):
        shaped(name, ["SAS", "CTC", "SPS"], {"S": sugar, "A": n("aurora_star_ingot"), "C": cocoa, "T": base, "P": essence}, n(name), 1, "equipment")


def chests(e, lore) -> dict[str, list]:
    """What the sweet lands keep in their barrels; the form is that of tale_assets_10_12.chests."""
    n = lambda s: f"{NS}:{s}"  # noqa: E731
    lollies = [e(n(f"small_{c}_lollipop"), 3, 1, 4) for c in ("red", "pink", "yellow", "orange")]
    return works_assets.chests(e, lore) | camp_assets.chests(e, lore) | ghost_assets.chests(e, lore) | cotton_assets.chests(e, lore) | {
        "tasting_dock": [(2, 4, [e(n("hot_cocoa_mug"), 12, 1, 3), e("minecraft:cocoa_beans", 11, 3, 10), e("minecraft:sugar", 10, 2, 8), e(n("marshmallow"), 9, 2, 6), e(n("chocolate_bucket"), 2), e("minecraft:bucket", 3),
                                 e("minecraft:gold_nugget", 5, 1, 5), e(n("peppermint_bark"), 5, 1, 3)])],
        "sweetwater_store": [(3, 5, [e("minecraft:cocoa_beans", 12, 6, 20), e("minecraft:sugar", 10, 4, 14), e(n("cocoa_ingot"), 6, 1, 4), e(n("crystallized_sugar_shard"), 7, 1, 5), e(n("peppermint_essence"), 5, 1, 3), e(n("marshmallow"), 8, 2, 8),
                                     e("minecraft:emerald", 6, 1, 4), e("minecraft:gold_ingot", 4, 1, 3), e("minecraft:lantern", 5, 1, 3), e(n("festive_scarf"), 3), e(n("gingerbread_cookie"), 7, 2, 7), *lollies]),
                             (0, 1, [e(n("chocolate_bucket"), 4), e("minecraft:diamond", 1), lore("taster")])],
        "gift_cart": [(3, 5, [e(n("red_gift_block"), 6, 1, 2), e(n("green_gift_block"), 5), e(n("blue_gift_block"), 2), e(n("gold_gift_block"), 2), e(n("gingerbread_cookie"), 9, 3, 9), e(n("marshmallow"), 8, 2, 8), *lollies,
                                    e(n("hot_cocoa_mug"), 5, 1, 2), e("minecraft:emerald", 6, 1, 5), e("minecraft:gold_ingot", 5, 1, 4), e("minecraft:firework_rocket", 7, 3, 9), e(n("festive_scarf"), 3)]),
                      (0, 1, [e(n("candy_cane_block"), 5, 4, 10), e("minecraft:diamond", 2, 1, 2), e("minecraft:music_disc_chirp", 1), lore("valve_log")])],
        "pump_house": [(3, 6, [e("minecraft:copper_ingot", 12, 4, 14), e("minecraft:iron_ingot", 9, 2, 8), e(n("glass_fluid_pipe"), 10, 3, 9), e(n("copper_pipe_valve"), 6, 1, 2), e(n("copper_pipe_joint"), 8, 2, 6), e(n("copper_pump_joint"), 3), e("minecraft:bucket", 6),
                                     e("minecraft:redstone", 6, 3, 9), e("minecraft:bread", 6, 2, 5), e(n("caramel_bucket"), 2), e(n("caramel_apple"), 4, 1, 2)]),
                       (0, 1, [e(n("confectioners_brass_wrench"), 2), e("minecraft:diamond", 2), lore("valve_log")])],
        "canteen": [(3, 6, [e("minecraft:bread", 12, 2, 6), e("minecraft:cooked_beef", 8, 1, 4), e("minecraft:baked_potato", 9, 2, 6), e(n("caramel_apple"), 7, 1, 3), e(n("hot_cocoa_mug"), 9, 1, 3), e("minecraft:honey_bottle", 5, 1, 2), e("minecraft:pumpkin_pie", 7, 1, 3),
                                  e(n("campfire_smore"), 4, 1, 2), e("minecraft:emerald", 4, 1, 3), e("minecraft:lantern", 4, 1, 2)])],
        "valve_office": [(1, 1, [lore("valve_log")]), (3, 5, [e(n("confectioners_brass_wrench"), 5), e(n("caramel_bucket"), 4), e(n("syrup_bucket"), 4), e("minecraft:gold_ingot", 8, 2, 6), e("minecraft:emerald", 8, 2, 7), e("minecraft:diamond", 4, 1, 3), e("minecraft:spyglass", 4),
                                       e("minecraft:clock", 5), e(n("cocoa_ingot"), 6, 2, 5), e(n("music_disc_clockwork_toybox"), 2)])],
        "smores_shelter": [(3, 5, [e(n("marshmallow"), 12, 3, 9), e(n("graham_wafer"), 11, 3, 8), e(n("marshmallow_skewer"), 9, 2, 5), e(n("toasted_marshmallow_skewer"), 5, 1, 3), e(n("campfire_smore"), 4, 1, 2), e(n("cocoa_ingot"), 5, 1, 3), e("minecraft:stick", 8, 3, 9),
                                         e(n("hot_cocoa_mug"), 8, 1, 3), e("minecraft:charcoal", 7, 2, 6), e(n("festive_scarf"), 2), e("minecraft:emerald", 3, 1, 3)])],
        "camp_tent": [(3, 5, [e(n("marshmallow"), 10, 2, 7), *lollies, e("minecraft:slime_ball", 5, 1, 4), e("minecraft:feather", 5, 1, 4), e("minecraft:book", 6, 1, 2), e("minecraft:firework_rocket", 6, 2, 5), e("minecraft:amethyst_shard", 5, 1, 3),
                                    e(n("festive_scarf"), 5), e("minecraft:leather_boots", 3), e("minecraft:compass", 3), e("minecraft:gold_nugget", 7, 3, 9), e("minecraft:diamond", 1)])],
        "camp_mess": [(4, 6, [e("minecraft:bread", 11, 2, 6), e(n("graham_wafer"), 10, 3, 9), e(n("marshmallow"), 10, 3, 9), e("minecraft:cocoa_beans", 9, 3, 10), e("minecraft:sugar", 8, 3, 9), e("minecraft:pumpkin_pie", 7, 1, 3), e("minecraft:baked_potato", 7, 2, 6),
                                    e(n("hot_cocoa_mug"), 9, 1, 4), e(n("chocolate_bucket"), 2), e("minecraft:honey_bottle", 4, 1, 2), e("minecraft:emerald", 4, 1, 3)])],
        "contest_prize": [(1, 1, [e(n("golden_ribbon_block"), 1)]), (1, 1, [e(n("golden_truffle"), 1, 2, 3)]), (2, 4, [e(n("campfire_smore"), 8, 1, 3), *lollies, e(n("gold_gift_block"), 3), e("minecraft:golden_apple", 2), e("minecraft:emerald", 6, 2, 6), lore("roll_call")])],
        "derailed_cart": [(3, 6, [e("minecraft:powered_rail", 9, 2, 6), e("minecraft:rail", 10, 4, 14), e("minecraft:iron_ingot", 8, 2, 7), e("minecraft:gold_ingot", 6, 1, 5), e("minecraft:firework_rocket", 8, 3, 9), e(n("santa_hat"), 3), e(n("woolen_ear_flap_hat"), 3),
                                        e(n("festive_scarf"), 4), e(n("red_gift_block"), 6, 1, 2), e(n("green_gift_block"), 5, 1, 2), e(n("gold_gift_block"), 2), *lollies]),
                          (0, 1, [e("minecraft:diamond", 2, 1, 2), e("minecraft:minecart", 5), e(n("striped_rail_signal"), 4, 1, 2)])],
        "station_luggage": [(3, 5, [e(n("festive_scarf"), 6), e(n("santa_hat"), 3), e(n("woolen_ear_flap_hat"), 4), e("minecraft:bread", 9, 1, 4), e(n("gingerbread_cookie"), 9, 2, 7), e("minecraft:book", 6, 1, 2), e("minecraft:compass", 3), e("minecraft:leather_boots", 4),
                                          e("minecraft:gold_nugget", 8, 3, 11), e("minecraft:emerald", 5, 1, 3), e(n("hot_cocoa_mug"), 7, 1, 2), e("minecraft:goat_horn", 1), *lollies])],
        "station_office": [(1, 1, [lore("halfway_log")]), (3, 5, [e("minecraft:clock", 8), e("minecraft:paper", 8, 3, 9), e("minecraft:emerald", 8, 2, 7), e("minecraft:gold_ingot", 7, 2, 6), e("minecraft:map", 5, 1, 2), e("minecraft:diamond", 4, 1, 3), e(n("striped_rail_signal"), 6, 1, 3),
                                         e(n("golden_truffle"), 2), e(n("music_disc_clockwork_toybox"), 2)])],
        "engine_shed": [(3, 6, [e("minecraft:coal", 12, 5, 16), e("minecraft:iron_ingot", 9, 3, 9), e("minecraft:rail", 10, 6, 18), e("minecraft:powered_rail", 6, 2, 7), e("minecraft:iron_chain", 8, 2, 6), e("minecraft:bucket", 4), e("minecraft:redstone", 6, 3, 9), e("minecraft:minecart", 5)]),
                        (0, 1, [e("minecraft:bell", 4), e(n("confectioners_brass_wrench"), 2), e("minecraft:diamond", 2, 1, 2), e("minecraft:redstone_block", 3)])],
        "switch_house": [(1, 1, [e(n("striped_rail_signal"), 6, 1, 3), e("minecraft:redstone_lamp", 3, 1, 2), e("minecraft:lever", 3, 1, 2)]), (3, 5, [e("minecraft:rail", 11, 6, 16), e("minecraft:powered_rail", 8, 2, 6), e("minecraft:detector_rail", 6, 1, 4), e("minecraft:redstone", 9, 3, 10),
                                       e("minecraft:repeater", 5, 1, 3), e("minecraft:iron_ingot", 7, 2, 6), e("minecraft:lantern", 5, 1, 2), e(n("hot_cocoa_mug"), 7, 1, 2), e("minecraft:emerald", 4, 1, 3), e("minecraft:spyglass", 2)]),
                         (0, 1, [e("minecraft:bell", 2), e("minecraft:gold_ingot", 5, 2, 6), lore("halfway_log")])],
        "wedding_cargo": [(1, 1, [e("minecraft:cake", 3), e(n("golden_ribbon_block"), 2), e("minecraft:golden_apple", 2)]), (4, 6, [e(n("gold_gift_block"), 5), e(n("red_gift_block"), 8, 1, 2), e(n("green_gift_block"), 6, 1, 2), e("minecraft:sugar", 7, 4, 12), e("minecraft:candle", 7, 2, 6),
                                          e("minecraft:firework_rocket", 7, 4, 12), e("minecraft:honey_bottle", 5, 1, 3), e("minecraft:white_tulip", 6, 2, 6), e("minecraft:emerald", 5, 2, 6), e("minecraft:diamond", 2, 1, 2), e(n("music_disc_peppermint_waltz"), 2)])],
        "quarry_cache": [(3, 6, [e(n("cocoa_ingot"), 11, 2, 7), e(n("truffle_shard"), 10, 2, 6), e("minecraft:raw_gold", 10, 2, 8), e("minecraft:gold_nugget", 10, 5, 18), e("minecraft:rail", 7, 4, 12), e("minecraft:lantern", 5, 1, 2),
                                       e("minecraft:bread", 6, 1, 4), e("minecraft:iron_pickaxe", 4), e("minecraft:tnt", 3, 1, 3), e(n("golden_truffle"), 2)]),
                         (0, 1, [e("minecraft:diamond", 3, 1, 2), e("minecraft:golden_pickaxe", 3), lore("gulch_gazette")])],
        "digger_camp": [(3, 5, [e("minecraft:baked_potato", 10, 2, 6), e("minecraft:cooked_beef", 7, 1, 3), e("minecraft:gold_nugget", 11, 3, 14), e(n("truffle_shard"), 6, 1, 3), e("minecraft:iron_shovel", 5), e("minecraft:bucket", 4),
                                      e(n("festive_scarf"), 3), e("minecraft:leather_boots", 4), e(n("hot_cocoa_mug"), 7, 1, 2), e("minecraft:rabbit_stew", 3), e(n("caramel_bucket"), 2)])],
        "stagecoach": [(3, 5, [e("minecraft:paper", 9, 3, 10), e("minecraft:emerald", 8, 2, 7), e("minecraft:gold_ingot", 6, 1, 5), e("minecraft:saddle", 4), e("minecraft:lead", 5, 1, 2), e(n("red_gift_block"), 5), e(n("gold_gift_block"), 3),
                                     e(n("festive_scarf"), 4), e(n("santa_hat"), 2), e(n("gingerbread_cookie"), 7, 2, 7), *lollies]), (0, 1, [e("minecraft:diamond", 2, 1, 2), lore("gulch_gazette")])],
        "reef_tower": [(3, 5, [e(n("golden_truffle"), 5, 1, 2), e(n("candy_cane_arrow"), 8, 2, 7), e("minecraft:spectral_arrow", 6, 4, 12), e("minecraft:arrow", 8, 6, 16), e(n("rainbow_nectar"), 7, 1, 2), e(n("cloud_wool"), 11, 2, 7), e(n("hot_cocoa_mug"), 8, 1, 2),
                               e("minecraft:firework_rocket", 7, 3, 9), e(n("festive_scarf"), 4), e("minecraft:emerald", 6, 2, 6), *lollies]),
                       (0, 1, [e("minecraft:spyglass", 5), e("minecraft:diamond", 3, 1, 2), e("minecraft:bow", 3), lore("reef_log")])],
        "reef_shearers": [(3, 6, [e(n("cloud_wool"), 14, 4, 12), e("minecraft:pink_wool", 8, 2, 6), e("minecraft:white_wool", 9, 2, 8), e("minecraft:shears", 6), e("minecraft:string", 9, 3, 9), e(n("hot_cocoa_mug"), 6, 1, 2),
                                  e(n("festive_scarf"), 6, 1, 2), e("minecraft:bread", 7, 1, 4), e("minecraft:emerald", 5, 1, 4)]), (0, 1, [e(n("santa_hat"), 3), e("minecraft:diamond", 2), e("minecraft:name_tag", 3)])],
        "reef_still": [(3, 5, [e(n("rainbow_nectar"), 10, 1, 3), e("minecraft:glass_bottle", 12, 2, 7), e("minecraft:copper_ingot", 9, 3, 9), e(n("glass_fluid_pipe"), 8, 2, 6), e(n("copper_pipe_joint"), 6, 1, 4), e(n("copper_pipe_valve"), 5),
                               e("minecraft:honey_bottle", 5, 1, 2), e("minecraft:emerald", 5, 1, 4), e("minecraft:glowstone_dust", 7, 2, 7)]), (0, 1, [e(n("confectioners_brass_wrench"), 3), e("minecraft:diamond", 2, 1, 2)])],
        "gulch_bank": [(4, 6, [e("minecraft:gold_ingot", 12, 2, 7), e("minecraft:gold_nugget", 12, 7, 24), e("minecraft:raw_gold", 9, 2, 8), e(n("truffle_shard"), 7, 2, 6), e("minecraft:emerald", 7, 2, 8), e("minecraft:gold_block", 2),
                                     e("minecraft:diamond", 3, 1, 3), e("minecraft:golden_carrot", 4, 1, 4), e(n("golden_truffle"), 3)])],
        "gulch_store": [(4, 6, [e("minecraft:iron_pickaxe", 6), e("minecraft:iron_shovel", 6), e("minecraft:bucket", 7, 1, 2), e("minecraft:lantern", 8, 1, 4), e("minecraft:rail", 7, 4, 14), e("minecraft:bread", 8, 2, 6), e("minecraft:candle", 7, 2, 8),
                                      e(n("cocoa_ingot"), 7, 1, 5), e("minecraft:lead", 5, 1, 2), e("minecraft:leather_boots", 5), e("minecraft:tnt", 4, 1, 4), e(n("festive_scarf"), 4), *lollies])],
        "gulch_saloon": [(4, 6, [e(n("hot_cocoa_mug"), 12, 1, 4), e("minecraft:honey_bottle", 7, 1, 3), e(n("caramel_bucket"), 5), e(n("chocolate_bucket"), 4), e("minecraft:cooked_beef", 8, 1, 4), e("minecraft:gold_nugget", 9, 3, 12),
                                       e("minecraft:pumpkin_pie", 6, 1, 3), e(n("caramel_apple"), 6, 1, 3), e("minecraft:emerald", 5, 1, 4)]), (0, 1, [e(n("music_disc_clockwork_toybox"), 1), e("minecraft:goat_horn", 2), e("minecraft:diamond", 2)])],
        "gulch_office": [(1, 1, [lore("gulch_gazette"), e("minecraft:paper", 1, 3, 9)]), (3, 5, [e("minecraft:emerald", 8, 2, 6), e("minecraft:gold_ingot", 7, 1, 4), e("minecraft:iron_chain", 6, 1, 4), e("minecraft:spyglass", 4), e("minecraft:compass", 5),
                                       e("minecraft:map", 5), e("minecraft:crossbow", 4), e("minecraft:arrow", 8, 6, 18), e(n("hot_cocoa_mug"), 6, 1, 2)])],
        "gulch_assay": [(4, 6, [e(n("truffle_shard"), 11, 2, 7), e("minecraft:raw_gold", 11, 3, 9), e("minecraft:raw_iron", 9, 3, 9), e("minecraft:raw_copper", 9, 4, 12), e("minecraft:lapis_lazuli", 6, 3, 9), e("minecraft:gold_ingot", 6, 1, 5),
                                      e(n("crystallized_sugar_shard"), 7, 2, 6), e("minecraft:amethyst_shard", 5, 1, 5), e("minecraft:diamond", 3, 1, 2), e(n("golden_truffle"), 3)])],
        "gulch_dentist": [(3, 5, [e("minecraft:bone_meal", 10, 3, 10), e("minecraft:bone", 7, 1, 4), e("minecraft:quartz", 7, 2, 7), e("minecraft:gold_nugget", 9, 3, 12), e(n("peppermint_essence"), 9, 1, 4), e("minecraft:glass_bottle", 6, 1, 3),
                                        e("minecraft:shears", 5), e("minecraft:honey_bottle", 4, 1, 2), e("minecraft:golden_carrot", 4, 1, 3), e("minecraft:string", 7, 2, 6)])],
        "gulch_room": [(3, 5, [e("minecraft:leather_boots", 6), e("minecraft:leather_helmet", 5), e(n("festive_scarf"), 6), e("minecraft:gold_nugget", 10, 3, 14), e("minecraft:book", 6), e("minecraft:candle", 7, 1, 4), e("minecraft:bread", 6, 1, 3),
                                     e(n("truffle_shard"), 5, 1, 3), e("minecraft:emerald", 5, 1, 3), *lollies])],
        "posse_lunch": [(4, 6, [e("minecraft:bread", 10, 3, 8), e("minecraft:cooked_beef", 9, 2, 5), e("minecraft:pumpkin_pie", 7, 1, 3), e(n("hot_cocoa_mug"), 9, 1, 4), e("minecraft:golden_apple", 3), e("minecraft:lead", 6, 1, 3), e("minecraft:spyglass", 4),
                                      e("minecraft:ladder", 7, 4, 12), e(n("caramel_apple"), 6, 1, 3)]), (0, 1, [e("minecraft:diamond", 3, 1, 2), lore("gulch_gazette")])],
        "gulch_ranch": [(4, 6, [e("minecraft:saddle", 7), e("minecraft:lead", 9, 1, 3), e("minecraft:hay_block", 10, 1, 4), e("minecraft:apple", 9, 2, 6), e("minecraft:golden_carrot", 6, 1, 4), e("minecraft:leather", 9, 2, 7), e("minecraft:sugar", 7, 3, 9),
                                      e("minecraft:copper_horse_armor", 4), e("minecraft:iron_horse_armor", 3), e("minecraft:string", 6, 2, 6), e(n("caramel_apple"), 6, 1, 3), e(n("festive_scarf"), 4)]),
                        (0, 1, [e("minecraft:golden_horse_armor", 4), e("minecraft:diamond_horse_armor", 1), e("minecraft:name_tag", 4), e("minecraft:golden_apple", 3)])],
        "gulch_range": [(3, 5, [e("minecraft:arrow", 16, 12, 32), e("minecraft:bow", 7), e("minecraft:string", 6, 2, 6), e("minecraft:feather", 7, 3, 9), e("minecraft:flint", 7, 2, 7), e(n("hot_cocoa_mug"), 5, 1, 2)])],
        "legion_baggage": [(4, 7, [e("minecraft:emerald", 12, 3, 9), e("minecraft:gold_ingot", 9, 2, 6), e("minecraft:iron_ingot", 10, 3, 9), e(n("cocoa_ingot"), 7, 2, 6), e("minecraft:arrow", 9, 8, 24), e(n("candy_cane_arrow"), 6, 4, 10), e("minecraft:cooked_beef", 9, 3, 8),
                                       e(n("gingerbread_cookie"), 7, 3, 9), e(n("hot_cocoa_mug"), 7, 1, 3), e("minecraft:golden_apple", 4, 1, 2), e("minecraft:saddle", 4), e(n("ice_solstice_shard"), 6, 1, 3)]),
                          (1, 1, [e(n("raw_aurora_star"), 6, 1, 2), e("minecraft:diamond", 6, 1, 3), e(n("frost_repeater"), 3), e(n("icicle_blade"), 3), e(n("crystalline_bow"), 3), e(n("clockwork_scrap"), 5, 3, 7), e("minecraft:totem_of_undying", 1)])],
        "gulch_lookout": [(3, 5, [e("minecraft:arrow", 13, 8, 24), e("minecraft:spectral_arrow", 6, 3, 9), e("minecraft:string", 6, 2, 6), e("minecraft:bread", 8, 1, 4), e(n("hot_cocoa_mug"), 10, 1, 3), e("minecraft:lantern", 6, 1, 2), e("minecraft:firework_rocket", 6, 2, 7),
                                        e("minecraft:cooked_beef", 7, 1, 4), e(n("festive_scarf"), 5)]), (0, 1, [e("minecraft:spyglass", 5), e("minecraft:bow", 4), e("minecraft:crossbow", 3), e("minecraft:bell", 1)])],
        "survey_lab": [(1, 1, [lore("survey_log"), e("minecraft:paper", 1, 3, 9)]), (3, 5, [e("minecraft:glass_bottle", 9, 2, 6), e(n("crystallized_sugar_shard"), 10, 2, 7), e(n("peppermint_essence"), 8, 1, 4), e("minecraft:spyglass", 5), e("minecraft:clock", 6),
                                      e("minecraft:sugar", 7, 2, 8), e("minecraft:redstone", 6, 3, 10), e("minecraft:rabbit_foot", 4), e(n("peppermint_spring_bucket"), 4), e("minecraft:emerald", 6, 1, 4)]), (0, 1, [e("minecraft:diamond", 3, 1, 2), e("minecraft:wind_charge", 6, 3, 9)])],
        "survey_lodge": [(3, 6, [e("minecraft:leather_boots", 6), e(n("festive_scarf"), 7), e(n("santa_hat"), 3), e("minecraft:book", 6, 1, 2), e("minecraft:candle", 7, 1, 4), e("minecraft:emerald", 7, 1, 5), e(n("gingerbread_cookie"), 8, 2, 7),
                                        e(n("hot_cocoa_mug"), 8, 1, 3), e("minecraft:sweet_berries", 6, 3, 9), e("minecraft:gold_ingot", 5, 1, 3), *lollies]), (0, 1, [lore("survey_log"), e("minecraft:diamond", 2)])],
        "survey_bath": [(3, 5, [e("minecraft:white_carpet", 7, 1, 4), e("minecraft:yellow_carpet", 7, 1, 3), e(n("peppermint_essence"), 8, 1, 3), e("minecraft:bucket", 6), e("minecraft:honeycomb", 6, 1, 4), e(n("peppermint_spring_bucket"), 4),
                                       e("minecraft:gold_nugget", 8, 3, 12), e("minecraft:leather_boots", 4), e("minecraft:pufferfish_bucket", 1), *lollies])],
        "survey_tent": [(3, 5, [e(n("hot_cocoa_mug"), 9, 1, 3), e("minecraft:bread", 8, 2, 5), e("minecraft:spyglass", 3), e("minecraft:compass", 4), e("minecraft:string", 7, 2, 7), e("minecraft:feather", 6, 2, 6), e("minecraft:lantern", 6, 1, 2),
                                       e(n("crystallized_sugar_shard"), 8, 1, 5), e("minecraft:emerald", 4, 1, 3), e("minecraft:wind_charge", 5, 2, 6)]), (0, 1, [lore("survey_log"), e("minecraft:diamond", 2)])],
        "umbrella_stall": [(3, 5, [e("minecraft:stick", 8, 3, 9), e("minecraft:yellow_wool", 8, 1, 5), e("minecraft:purple_wool", 7, 1, 5), e("minecraft:string", 7, 2, 8), e("minecraft:gold_nugget", 9, 4, 16), e(n("truffle_shard"), 6, 1, 4),
                                          e("minecraft:feather", 7, 2, 8), e("minecraft:shield", 4), e("minecraft:phantom_membrane", 3, 1, 2)]), (0, 1, [e("minecraft:diamond", 3), e("minecraft:wind_charge", 9, 4, 12)])],
        "hermit_hut": [(3, 5, [e("minecraft:sweet_berries", 8, 3, 9), e("minecraft:honey_bottle", 7, 1, 3), e(n("hot_cocoa_mug"), 8, 1, 2), e("minecraft:bread", 8, 2, 5), e("minecraft:candle", 9, 2, 6), e("minecraft:book", 7, 1, 3),
                                      e(n("golden_snow_crocus"), 7, 2, 6), e(n("festive_scarf"), 4), e("minecraft:golden_apple", 2)]), (0, 1, [e("minecraft:diamond", 2), e(n("golden_truffle"), 2)])],
        "hermit_letters": [(4, 7, [e("minecraft:paper", 14, 3, 11), e("minecraft:string", 8, 2, 7), e("minecraft:feather", 7, 1, 4), e("minecraft:ink_sac", 6, 1, 3), e(n("ribbon_vine"), 6, 1, 4), e(n("star_blossom_leaves"), 4, 1, 3), e(n("gingerbread_cookie"), 6, 1, 4)]),
                           (0, 1, [e("minecraft:experience_bottle", 6, 2, 5), e("minecraft:emerald", 6, 1, 5), e(n("music_disc_peppermint_waltz"), 1)])],
        "left_behind": [(3, 5, [e("minecraft:clock", 9), e("minecraft:compass", 7), e("minecraft:map", 5), e("minecraft:gold_nugget", 7, 3, 12), e("minecraft:iron_sword", 5), e("minecraft:shield", 4), e("minecraft:leather_boots", 6), e("minecraft:lead", 5),
                                      e("minecraft:bell", 1), e("minecraft:emerald", 5, 1, 4), e(n("gingerbread_cookie"), 7, 2, 6), e("minecraft:gold_ingot", 4, 1, 4)]), (0, 1, [e("minecraft:diamond", 3, 1, 2)])],
        "ferry_cargo": [(1, 1, [e(n("chocolate_bucket"), 1)]), (2, 4, [e(n("hot_cocoa_mug"), 8, 1, 4), e(n("red_gift_block"), 3), e(n("gold_gift_block"), 2), e("minecraft:honey_bottle", 6, 1, 3), e("minecraft:cake", 4),
                                                                        e("minecraft:golden_apple", 2), e("minecraft:emerald", 6, 2, 6), e(n("cocoa_ingot"), 6, 2, 5)])],
    }
