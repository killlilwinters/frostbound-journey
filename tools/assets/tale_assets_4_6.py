"""The Candlelit Waxwood, the Enchanted Music-Box Glade and the Patchwork Downs: tables, models, loot and recipes. tale_assets.py calls this."""
from __future__ import annotations

import os

from boxmodel import box

NS = "frostbound"
GEMS = ("ruby", "emerald", "sapphire", "amber", "amethyst")
TURF = ("red", "green", "cream", "navy", "gold")
YARN = ("crimson", "pine_green", "cream", "teal", "mustard")
YARN_DYE = ("red", "green", "white", "cyan", "yellow")
PAINT = ("red", "green", "cream", "blue")
SIDES = ("north", "east", "south", "west")
title = lambda s: s.replace("_", " ").title()  # noqa: E731


def blocks(B, family, LEAF) -> list:
    return [
        # ---- Candlelit Waxwood Thicket
        B("beeswax_pillar_block", "Beeswax Pillar", model="column", tool="axe", loot="crop:enchanted_beeswax:2:4", tags=["minecraft:mineable/shovel"]),
        B("crimson_wax_block", "Crimson Wax Pillar", model="column", tool="axe", loot="crop:enchanted_beeswax:2:4", tags=["minecraft:mineable/shovel"]),
        B("golden_wax_block", "Golden Wax Block", tool="axe", tags=["minecraft:mineable/shovel"]),
        *family(B, "golden_wax", "Golden Wax", "golden_wax_block", "sl", None),
        B("dripping_wax_overhang", "Dripping Wax", model="wax_drip", tool=None),
        B("giant_wick_flame", "Giant Wick Flame", model="wick_flame", tool=None, loot="none"),
        B("molten_wax_puddle", "Warm Wax Puddle", model="puddle", tool=None, tags=[f"{NS}:mild_warmth_sources"]),
        B("taper_candle_sapling", "Taper Candles", model="tapers", tool=None, tags=[f"{NS}:mild_warmth_sources"]),
        B("holly_vines", "Holly Vines", model="vines", tool="axe", loot="shears", tags=["minecraft:climbable"]),
        B("crimson_fir_leaves", "Crimson Fir Needles", **LEAF),
        B("stormproof_wax_lantern", "Stormproof Wax Lantern", model="lantern", tags=[f"{NS}:mild_warmth_sources"]),
        B("everburning_hearth_candle", "Ever-Burning Hearth Candle", model="hearth_candle", tool=None, tags=[f"{NS}:warmth_sources"]),
        B("wax_sealed_crate", "Wax-Sealed Crate", model="crate", tool="axe"),
        # ---- Enchanted Music-Box Glade
        B("brass_organ_pipe", "Brass Organ Pipe", model="organ_pipe"),
        B("music_box_cylinder", "Music Box Cylinder", model="column", loot="cylinder"),
        B("music_box_stairs", "Music Box Stairs", model="stairs", tags=["minecraft:stairs"], item_tags=["minecraft:stairs"], tex={"all": "music_box_cylinder", "full": "music_box_cylinder"}),
        B("tuning_pin", "Tuning Pin", model="pin"),
        *(B(f"{gem}_note_chime", f"{title(gem)} Note Chime", model="chime", tool=None, tags=[f"{NS}:note_chimes"], item_tags=[f"{NS}:note_chimes"]) for gem in GEMS),
        B("resonant_tuning_stone", "Resonant Tuning Stone", model="tuning_stone"),
        # ---- Wool & Quilt Patchwork Downs
        *(B(f"quilted_turf_{c}", f"{title(c)} Quilted Turf", tool="hoe", tags=[f"{NS}:quilted_turf", *GROUND], item_tags=[f"{NS}:quilted_turf"]) for c in TURF),
        *(B(f"{c}_yarn_block", f"{title(c)} Yarn Block", tool="hoe", loot="yarn", tags=[f"{NS}:yarn_blocks"], item_tags=[f"{NS}:yarn_blocks"]) for c in YARN),
        *(B(f"{c}_loose_yarn", f"Loose {title(c)} Yarn", model="loose_yarn", tool=None) for c in YARN),
        *(B(f"{c}_button_flower", f"{title(c)} Button Flower", model="cross", tool=None, tags=["minecraft:small_flowers"], item_tags=["minecraft:small_flowers"]) for c in ("red", "yellow", "blue")),
        B("woolen_bunting", "Woolen Bunting", model="bunting", tool=None),
        *(B(f"{c}_painted_fence", f"{title(c)} Painted Fence", model="fence", tool="axe", tags=["minecraft:wooden_fences"], item_tags=["minecraft:wooden_fences"],
            tex={"all": f"{c}_painted_fence"}) for c in PAINT),
        B("quilted_tapestry", "Quilted Tapestry", model="tapestry", tool=None),
        B("cozy_quilted_bed", "Cozy Quilted Bed", model="bed", tool=None, loot="bed", tags=["minecraft:beds"], item_tags=["minecraft:beds"]),
    ]


GROUND = [f"{NS}:supports_frost_plants", f"{NS}:feature_ground"]

ITEMS = [
    ("enchanted_beeswax", "Enchanted Beeswax"),
    ("thermal_knit_yarn", "Thermal Knit Yarn"),
]

LANG = {
    "effect.frostbound.well_rested_warmth": "Well-Rested Warmth",
    "subtitles.frostbound.block.organ_pipe.tone": "Organ pipe sounds",
    "subtitles.frostbound.block.note_chime.ring": "Crystal chime rings",
}

MODELS = ("wax_drip", "wick_flame", "puddle", "tapers", "vines", "hearth_candle", "crate", "organ_pipe", "pin", "chime", "tuning_stone", "loose_yarn", "bunting", "tapestry", "bed")

# What stays bare when it snows
BARE = ["beeswax_pillar_block", "crimson_wax_block", "golden_wax_block", "music_box_cylinder", *(f"{c}_yarn_block" for c in YARN)]


# --------------------------------------------------------------------------- models
def plane(texture: str, axis: str, at: float, y: tuple, span=(0, 16), uv=None, **more) -> dict:
    """An upright sheet seen from both sides, standing across `axis`."""
    (y0, y1), (a, b) = y, span
    uv = uv or [a, 16 - y1, b, 16 - y0]
    back = [uv[2], uv[1], uv[0], uv[3]]
    if axis == "z":
        return {"from": [a, y0, at], "to": [b, y1, at], **more, "faces": {"south": {"uv": uv, "texture": "#" + texture}, "north": {"uv": back, "texture": "#" + texture}}}
    return {"from": [at, y0, a], "to": [at, y1, b], **more, "faces": {"west": {"uv": uv, "texture": "#" + texture}, "east": {"uv": back, "texture": "#" + texture}}}


BRIGHT = {"light_emission": 15, "shade_direction_override": "up"}


def candle(x: int, z: int, wide: int, high: int, base: int = 0) -> list[dict]:
    """A small candle with its wick and flame; every side of the flame is the same picture."""
    cx, cz = x + wide / 2, z + wide / 2
    top = base + high
    out = [box("wax", (x, base, z), (x + wide, top, z + wide))]
    if wide > 2:                                                                    # a lip where it has melted
        out.append(box("wax", (x - 1, top - 3, z + 1), (x, top - 1, z + 2)))
    uv = [6, 9, 10, 16]
    out += [plane("flame", "z", cz, (top, top + 7), (cx - 2, cx + 2), uv, **BRIGHT), plane("flame", "x", cx, (top, top + 7), (cz - 2, cz + 2), uv, **BRIGHT)]
    return out


def model(b, g) -> str | None:
    m, bs = os.path.join(g.ASSETS, "models", "block"), os.path.join(g.ASSETS, "blockstates", b.id + ".json")
    put = lambda name, obj: g.w(os.path.join(m, name + ".json"), obj)  # noqa: E731
    me, t = g.ref(b.id), g.tex
    shape = lambda textures, elements, **more: {"parent": "minecraft:block/block", "textures": {"particle": next(iter(textures.values())), **textures}, "elements": elements, **more}  # noqa: E731
    turn = lambda name, k: {"model": name, "y": 90 * k} if k else {"model": name}  # noqa: E731
    gui = lambda size, up=0: {"display": {"gui": {"rotation": [30, 225, 0], "translation": [0, up, 0], "scale": [size, size, size]}}}  # noqa: E731

    if b.model == "wax_drip":
        for suffix, kind in (("", "sheet"), ("_tip", "edge")):
            tx = {"wax": t(f"{b.id}_{kind}")}
            sheet = [box("wax", (0, 0, 0), (16, 16, 2), faces=("south", "west", "east", "up", "down"))] if kind == "sheet" else [
                plane("wax", "z", 2, (0, 16)), plane("wax", "z", 1, (0, 16))]
            put(b.id + suffix, shape(tx, sheet))
        for suffix, kind in (("_drop", "cone_top"), ("_drop_tip", "cone")):
            put(b.id + suffix, {"parent": "minecraft:block/cross", "textures": {"cross": t(f"{b.id}_{kind}")}})
        variants = {}
        for tip in (False, True):
            end = "_tip" if tip else ""
            for k, d in enumerate(SIDES):
                variants[f"facing={d},tip={str(tip).lower()}"] = turn(me + end, k)
            variants[f"facing=up,tip={str(tip).lower()}"] = {"model": me + "_drop" + end}
        g.w(bs, {"variants": variants})
        return g.generated_item(b.id, t(b.id + "_edge"))
    if b.model == "wick_flame":
        for suffix in ("", "_tip"):
            put(b.id + suffix, {"ambientocclusion": False} | shape({"fire": t(b.id + suffix)}, [plane("fire", axis, at, (0, 16), **BRIGHT) for axis in "xz" for at in (3, 13)]))
        g.w(bs, {"variants": {"tip=false": {"model": me}, "tip=true": {"model": me + "_tip"}}})
        return g.generated_item(b.id, t(b.id + "_tip"))
    if b.model == "puddle":
        sheet = box("wax", (0, 0, 0), (16, 1, 16), cull=("down", "north", "south", "west", "east"))
        put(b.id, shape({"wax": t(b.id)}, [sheet | {"light_emission": 7}]))
        g.w(bs, g.single(b))
        return g.generated_item(b.id, t(b.id))
    if b.model == "tapers":
        groups = [[(6, 6, 4, 8), (2, 9, 3, 5), (11, 3, 3, 6), (10, 11, 3, 4)], [(4, 4, 4, 6), (10, 7, 3, 9), (5, 11, 2, 4)],
                  [(7, 3, 3, 5), (3, 8, 4, 9), (10, 9, 4, 6), (12, 3, 2, 3), (2, 3, 2, 4)]]
        for k, group in enumerate(groups):
            put(b.id + (f"_{k}" if k else ""), {"ambientocclusion": False} | shape({"wax": t("beeswax_pillar_block"), "flame": t("taper_flame")}, [e for c in group for e in candle(*c)]))
        g.w(bs, {"variants": {"": [turn(me + (f"_{k}" if k else ""), q) for k in range(3) for q in range(4)]}})
        put(b.id + "_item", {"parent": me} | gui(0.95, 1))
        return me + "_item"
    if b.model == "vines":
        put(b.id, {"ambientocclusion": False, "textures": {"particle": t(b.id), "vine": t(b.id)}, "elements": [plane("vine", "z", 0.8, (0, 16), shade_direction_override="up")]})
        none = {d: "false" for d in (*SIDES, "up")}
        g.w(bs, {"multipart": [*({"apply": turn(me, k) | ({"uvlock": True} if k else {}), "when": {d: "true"}} for k, d in enumerate(SIDES)),
                               {"apply": {"model": me, "uvlock": True, "x": 270}, "when": {"up": "true"}}, {"apply": {"model": me}, "when": none}]})
        return g.generated_item(b.id, t(b.id))
    if b.model == "hearth_candle":
        dish = [box("brass", (3, 0, 3), (13, 1, 13)), *(box("brass", a, c) for a, c in (((3, 1, 3), (13, 2, 4)), ((3, 1, 12), (13, 2, 13)), ((3, 1, 4), (4, 2, 12)), ((12, 1, 4), (13, 2, 12)))),
                box("brass", (13, 0, 7), (15, 1, 9))]
        runs = [box("wax", a, c) for a, c in (((4, 1, 6), (5, 6, 8)), ((11, 1, 8), (12, 8, 10)), ((7, 1, 11), (9, 5, 12)), ((8, 1, 4), (10, 7, 5)))]
        put(b.id, shape({"wax": t("beeswax_pillar_block"), "brass": t("music_box_cylinder"), "flame": t("taper_flame")}, dish + candle(5, 5, 6, 9)[:1] + runs + candle(5, 5, 6, 9)[2:]) | {"parent": "minecraft:block/thin_block"})
        g.w(bs, g.single(b))
        put(b.id + "_item", {"parent": me} | gui(0.95, 1))
        return me + "_item"
    if b.model == "crate":
        for suffix, top in (("", "_top"), ("_open", "_top_open")):
            put(b.id + suffix, {"parent": "minecraft:block/cube_bottom_top", "textures": {"top": t(b.id + top), "bottom": t(b.id + "_bottom"), "side": t(b.id + "_side")}})
        ways = {"down": {"x": 180}, "east": {"x": 90, "y": 90}, "north": {"x": 90}, "south": {"x": 90, "y": 180}, "up": {}, "west": {"x": 90, "y": 270}}
        g.w(bs, {"variants": {f"facing={d},open={o}": {"model": me + ("_open" if o == "true" else "")} | way for d, way in ways.items() for o in ("false", "true")}})
        return me
    if b.model == "organ_pipe":
        put(b.id, {"parent": "minecraft:block/cube_column", "textures": {"end": t(b.id + "_top"), "side": t(b.id)}})
        put(b.id + "_mouth", {"parent": "minecraft:block/orientable_with_bottom", "textures": {"top": t(b.id + "_top"), "bottom": t(b.id + "_top"), "side": t(b.id), "front": t(b.id + "_mouth")}})
        g.w(bs, {"variants": {f"facing={d},mouth={v}": turn(me, 0) if v == "false" else turn(me + "_mouth", k) for k, d in enumerate(SIDES) for v in ("false", "true")}})
        return me + "_mouth"
    if b.model == "pin":
        put(b.id, shape({"brass": t("music_box_cylinder")}, [box("brass", (6, 0, 6), (10, 5, 10))]) | {"parent": "minecraft:block/thin_block"})
        ways = {"down": {"x": 180}, "east": {"x": 90, "y": 90}, "north": {"x": 90}, "south": {"x": 90, "y": 180}, "up": {}, "west": {"x": 90, "y": 270}}
        g.w(bs, {"variants": {f"facing={d}": {"model": me} | way for d, way in ways.items()}})
        put(b.id + "_item", {"parent": me} | gui(1.6, 5))
        return me + "_item"
    if b.model == "chime":
        shine = lambda e: e | {"light_emission": 11}  # noqa: E731
        put(b.id, shape({"gem": t(b.id), "hook": "minecraft:block/anvil", "cap": t("music_box_cylinder")}, [
            box("hook", (7, 14, 7), (9, 16, 9)), box("cap", (5, 12, 5), (11, 14, 11)),
            shine(box("gem", (5, 5, 5), (11, 12, 11))), shine(box("gem", (6, 2, 6), (10, 5, 10))), shine(box("gem", (7, 0, 7), (9, 2, 9)))]))
        g.w(bs, g.single(b))
        put(b.id + "_item", {"parent": me} | gui(1.05))
        return me + "_item"
    if b.model == "tuning_stone":
        put(b.id, {"parent": "minecraft:block/cube_bottom_top", "textures": {"top": t(b.id), "bottom": "minecraft:block/mossy_cobblestone", "side": "minecraft:block/mossy_cobblestone"}})
        g.w(bs, g.single(b))
        return me
    if b.model == "loose_yarn":
        tx = {"yarn": t(b.id.replace("_loose_yarn", "_yarn_block"))}
        put(b.id, shape(tx, [box("yarn", (7, 0, 7), (9, 2, 9), faces=("up", "north", "south", "west", "east"))]))
        put(b.id + "_arm", shape(tx, [box("yarn", (7, 0, 0), (9, 2, 7), faces=("up", "west", "east", "north"))]))
        g.w(bs, {"multipart": [{"apply": {"model": me}}] + [{"apply": turn(me + "_arm", k), "when": {d: "true"}} for k, d in enumerate(SIDES)]})
        return g.generated_item(b.id, f"{NS}:item/{b.id}")
    if b.model == "bunting":
        variants = {}
        for drop in range(4):
            for k in range(4):
                put(f"{b.id}_{k}_{drop}", {"ambientocclusion": False} | shape({"wool": t(f"{b.id}_{k}")}, [
                    plane("wool", "z", 8, (-4 * drop, 16 - 4 * drop), uv=[0, 0, 16, 16], shade_direction_override="up")]))
            for axis, y in (("x", 0), ("z", 90)):
                variants[f"axis={axis},drop={drop}"] = [{"model": f"{me}_{k}_{drop}"} | ({"y": y} if y else {}) for k in range(4)]
        g.w(bs, {"variants": variants})
        return g.generated_item(b.id, t(b.id + "_0"))
    if b.model == "tapestry":
        put(b.id, shape({"quilt": t(b.id)}, [box("quilt", (0, 0, 15), (16, 16, 16), faces=("north", "west", "east", "up", "down"))]))
        g.w(bs, {"variants": {f"facing={d}": turn(me, k) for k, d in enumerate(SIDES)}})
        return g.generated_item(b.id, t(b.id))
    if b.model == "bed":
        put(b.id + "_head", {"parent": "minecraft:block/template_bed_head", "textures": {"particle": t("quilted_turf_red")} | {s: t(f"{b.id}_head_{s}") for s in ("east", "west", "up")}})
        put(b.id + "_foot", {"parent": "minecraft:block/template_bed_foot", "textures": {"particle": t("quilted_turf_red")} | {s: t(f"{b.id}_foot_{s}") for s in ("east", "west", "south", "up")}})
        g.w(bs, {"variants": {f"facing={d},part={part}": turn(f"{me}_{part}", k) for k, d in enumerate(SIDES) for part in ("foot", "head")}})
        still = [0.0, 0.0, 0.0, 1.0]
        g.w(os.path.join(g.ASSETS, "items", b.id + ".json"), {"model": {"type": "minecraft:composite", "models": [
            {"type": "minecraft:model", "model": me + "_head"},
            {"type": "minecraft:model", "model": me + "_foot", "transformation": {"left_rotation": still, "right_rotation": still, "scale": [1.0, 1.0, 1.0], "translation": [0.0, 0.0, 1.0]}}]}})
        return "written"
    return None


# --------------------------------------------------------------------------- loot kinds
def loot(b, g):
    me = f"{NS}:{b.id}"
    several = lambda name, lo, hi, weight=1: {"type": "minecraft:item", "name": name, "weight": weight, "modifier": [  # noqa: E731
        {"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}, {"type": "minecraft:explosion_decay"}]}
    if b.loot == "bed":
        return [{"condition": {"type": "minecraft:all_of", "terms": [{"type": "minecraft:survives_explosion"}, {"type": "minecraft:match_block", "blocks": me, "state": {"part": "head"}}]},
                 "entries": [{"type": "minecraft:item", "name": me}], "rolls": 1}]
    if b.loot == "yarn":                                                        # shears unravel it, anything else takes it along whole
        return [{"entries": [{"type": "minecraft:alternatives", "children": [
            {"type": "minecraft:item", "name": f"{NS}:thermal_knit_yarn", "condition": "minecraft:tool/can_shear", "modifier": [
                {"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1, "max": 3}}]},
            {"type": "minecraft:item", "name": me, "condition": {"type": "minecraft:survives_explosion"}}]}], "rolls": 1}]
    if b.loot == "cylinder":                                                    # whole with silk touch, else its clockwork, and with luck the record it played
        silk = "minecraft:tool/can_silk_touch"
        return [{"condition": silk, "entries": [{"type": "minecraft:item", "name": me}], "rolls": 1},
                {"condition": {"type": "minecraft:inverted", "term": silk}, "rolls": 1, "entries": [
                    several(f"{NS}:clockwork_scrap", 1, 2, 6), several("minecraft:gold_nugget", 2, 5, 5), several("minecraft:copper_ingot", 1, 2, 3)]},
                {"condition": {"type": "minecraft:all_of", "terms": [{"type": "minecraft:inverted", "term": silk}, {"type": "minecraft:random_chance", "chance": 0.012}]}, "rolls": 1, "entries": [
                    {"type": "minecraft:item", "name": f"{NS}:music_disc_{d}"} for d in ("waltz_of_the_clockwork_pines", "clockwork_toybox", "peppermint_waltz", "midnight_aurora")]}]
    return None


# --------------------------------------------------------------------------- recipes
def recipes(shaped, shapeless, cook, cut, mix, shapes) -> None:
    n = lambda s: f"{NS}:{s}"  # noqa: E731
    wax, yarn = n("enchanted_beeswax"), n("thermal_knit_yarn")
    shaped("beeswax_pillar_block", ["##", "##"], {"#": wax}, n("beeswax_pillar_block"), 2)
    shaped("crimson_wax_block", ["#R#", "# #"], {"#": wax, "R": "minecraft:red_dye"}, n("crimson_wax_block"), 2, group="wax_block")
    shaped("golden_wax_block", ["#G#", "# #"], {"#": wax, "G": "minecraft:gold_nugget"}, n("golden_wax_block"), 2, group="wax_block")
    shapes("golden_wax", "golden_wax_block", "sl")
    shapeless("dripping_wax_overhang", [wax], n("dripping_wax_overhang"), 4)
    shapeless("molten_wax_puddle", [wax, "minecraft:gold_nugget"], n("molten_wax_puddle"), 3)
    shaped("taper_candle_sapling", ["S", "W"], {"S": "minecraft:string", "W": wax}, n("taper_candle_sapling"), 2, cat="misc")
    shaped("stormproof_wax_lantern", ["NWN", "WTW", "NWN"], {"N": "minecraft:iron_nugget", "W": wax, "T": "minecraft:torch"}, n("stormproof_wax_lantern"), 2, cat="misc")
    shaped("everburning_hearth_candle", [" S ", "WWW", "NNN"], {"S": "minecraft:string", "W": wax, "N": "minecraft:gold_nugget"}, n("everburning_hearth_candle"), cat="misc")
    shaped("wax_sealed_crate", ["WPW", "P P", "WPW"], {"W": wax, "P": "#minecraft:planks"}, n("wax_sealed_crate"), 1, "misc")
    shaped("giant_wick_flame", ["WSW", "SFS", "WSW"], {"W": wax, "S": "minecraft:string", "F": "minecraft:fire_charge"}, n("giant_wick_flame"), 4, cat="misc")

    scrap = n("clockwork_scrap")
    shaped("brass_organ_pipe", ["CSC", "C C", "CSC"], {"C": "minecraft:copper_ingot", "S": scrap}, n("brass_organ_pipe"), 8, "redstone")
    shaped("music_box_cylinder", ["CNC", "NSN", "CNC"], {"C": "minecraft:copper_ingot", "N": "minecraft:gold_nugget", "S": scrap}, n("music_box_cylinder"), 4)
    shapes("music_box", "music_box_cylinder", "s")
    shapeless("tuning_pin", ["minecraft:gold_nugget", "minecraft:copper_ingot"], n("tuning_pin"), 4, "misc")
    for gem, dye in zip(GEMS, ("red", "green", "light_blue", "orange", "purple")):
        shaped(f"{gem}_note_chime", [" C ", "DAD", " A "], {"C": "minecraft:iron_chain", "D": f"minecraft:{dye}_dye", "A": "minecraft:amethyst_shard"}, n(f"{gem}_note_chime"), 2, "redstone", group="note_chime")
    shaped("resonant_tuning_stone", ["NSN", "MAM", "NSN"], {"N": "minecraft:gold_nugget", "S": scrap, "M": "minecraft:mossy_cobblestone", "A": "minecraft:amethyst_shard"},
           n("resonant_tuning_stone"), 1, "misc")

    for colour, dye in zip(TURF, ("red", "green", "white", "blue", "yellow")):
        shaped(f"quilted_turf_{colour}", ["SWS", "WDW", "SWS"], {"S": "minecraft:string", "W": f"minecraft:{dye}_wool", "D": "minecraft:dirt"}, n(f"quilted_turf_{colour}"), 4, group="quilted_turf")
    for colour, dye in zip(YARN, YARN_DYE):
        shaped(f"{colour}_yarn_block", ["YY", "YY"], {"Y": f"minecraft:{dye}_wool"}, n(f"{colour}_yarn_block"), 4, group="yarn_block")
        shapeless(f"{colour}_loose_yarn", [n(f"{colour}_yarn_block")], n(f"{colour}_loose_yarn"), 9, group="loose_yarn")
    shaped("thermal_knit_yarn", ["SWS"], {"S": "minecraft:string", "W": "#minecraft:wool"}, yarn, 1, "misc")
    for colour, dye in (("red", "red"), ("yellow", "yellow"), ("blue", "blue")):
        shapeless(f"{dye}_dye_from_button_flower", [n(f"{colour}_button_flower")], f"minecraft:{dye}_dye", 1, "misc", group=f"{dye}_dye")
    shaped("woolen_bunting", ["SSS", "YYY"], {"S": "minecraft:string", "Y": yarn}, n("woolen_bunting"), 6, cat="misc")
    for colour, dye in zip(PAINT, ("red", "green", "white", "blue")):
        shaped(f"{colour}_painted_fence", ["FFF", "FDF", "FFF"], {"F": "#minecraft:wooden_fences", "D": f"minecraft:{dye}_dye"}, n(f"{colour}_painted_fence"), 8, group="painted_fence", cat="misc")
    shaped("quilted_tapestry", ["TTT", "YYY", "YYY"], {"T": "minecraft:stick", "Y": yarn}, n("quilted_tapestry"), 2, cat="misc")
    shaped("cozy_quilted_bed", ["YYY", "PPP"], {"Y": yarn, "P": "#minecraft:planks"}, n("cozy_quilted_bed"), 1, "misc")
    shaped("fur_lined_parka_from_knit_yarn", ["Y Y", "YLY", "YYY"], {"Y": yarn, "L": "minecraft:leather"}, n("fur_lined_parka"), 1, "equipment", group="fur_lined_parka")
    shaped("red_pom_pom_beanie_from_knit_yarn", [" R ", "YYY", "Y Y"], {"Y": yarn, "R": "minecraft:red_dye"}, n("red_pom_pom_beanie"), 1, "equipment", group="red_pom_pom_beanie")


# --------------------------------------------------------------------------- chests
def chests(e, chest, ench) -> dict[str, list]:
    n = lambda s: f"{NS}:{s}"  # noqa: E731
    return {
        "waxwood_cache": [(3, 5, [e(n("enchanted_beeswax"), 14, 3, 8), e(n("stormproof_wax_lantern"), 8, 1, 3), e("minecraft:honey_bottle", 8, 1, 3), e("minecraft:gold_ingot", 6, 2, 5),
                                  e("minecraft:cooked_beef", 8, 2, 5), e("minecraft:flint_and_steel", 4), e(n("taper_candle_sapling"), 8, 2, 6)]),
                          (0, 1, [e("minecraft:golden_apple", 4), e(n("raw_aurora_star"), 3), e("minecraft:crossbow", 5, extra=ench), e(n("everburning_hearth_candle"), 6)])],
        # the hollow core of a music box: nowhere in this world are there more records
        "music_box_core": [(1, 1, [e(n("music_disc_waltz_of_the_clockwork_pines"), 5), e(n("music_disc_clockwork_toybox"), 5), e(n("music_disc_peppermint_waltz"), 4), e(n("music_disc_midnight_aurora"), 3), e("minecraft:music_disc_otherside", 1),
                                   e("minecraft:music_disc_cat", 2), e("minecraft:music_disc_wait", 2), e("minecraft:music_disc_strad", 2)]),
                           (2, 4, [e(n("clockwork_scrap"), 12, 2, 6), e("minecraft:gold_nugget", 10, 5, 14), e("minecraft:copper_ingot", 8, 3, 8), e("minecraft:amethyst_shard", 6, 2, 6),
                                   e(n("tuning_pin"), 6, 3, 8), e("minecraft:note_block", 5, 1, 2)])],
        "shepherd_cottage": [(3, 5, [e(n("thermal_knit_yarn"), 14, 3, 8), e("minecraft:red_wool", 6, 2, 6), e("minecraft:cyan_wool", 6, 2, 6), e("minecraft:yellow_wool", 6, 2, 6),
                                     e("minecraft:bread", 8, 2, 5), e("minecraft:shears", 4), e("minecraft:mutton", 6, 2, 4), e("minecraft:rabbit_hide", 6, 2, 5), e(n("woolen_bunting"), 6, 3, 8)]),
                             (1, 1, [e(n("red_pom_pom_beanie"), 6), e(n("fur_lined_boots"), 4), e(n("fur_lined_parka"), 2), e("minecraft:leather_boots", 4, extra=ench), e("minecraft:emerald", 6, 1, 3),
                                     e(n("quilted_tapestry"), 5)])],
    }
