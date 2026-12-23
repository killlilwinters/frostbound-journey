"""The Frost-Coral Caverns, the Stained-Glass Cathedral Glade and the Astral Observatory Peaks: tables, models, loot, recipes and chests. tale_assets.py calls this."""
from __future__ import annotations

import os

from boxmodel import box
from tale_assets_4_6 import BRIGHT, GROUND, SIDES, plane

NS = "frostbound"
HUES = ("cyan", "magenta", "pearl", "violet")
GLOWSTONES = (*HUES, "emerald", "ruby", "amber", "aurora_prismatic")
GLASS = ("ruby", "sapphire", "emerald", "gold", "amethyst", "rose_mosaic")
TINTS = ("ruby", "gold", "emerald", "sapphire", "amethyst")
title = lambda s: s.replace("_", " ").title()  # noqa: E731


def blocks(B, family, LEAF) -> list:
    warm = [f"{NS}:mild_warmth_sources"]
    return [
        # ---- Frost-Coral Caverns
        *(B(f"frost_coral_{h}", f"{title(h)} Frost-Coral Block", model="lit_glass", loot=f"crop:{h}_frost_coral_shard:1:3") for h in HUES),
        *(B(f"frost_coral_{h}_fan", f"{title(h)} Frost-Coral Fan", model="cluster", tool=None, loot=f"crop:{h}_frost_coral_shard:1:1") for h in HUES),
        B("luminous_kelp_pillar", "Luminous Kelp Pillar", model="column"),
        B("luminous_kelp", "Luminous Kelp", model="lit_strand", tool=None),
        B("sea_pearl_icicle_cluster", "Sea-Pearl Icicle Cluster", model="lit_strand", tool=None, loot="pearl"),
        B("glacier_glass_ice", "Glacier Glass Ice", loot="silk:"),
        *(B(f"{h}_glowstone", f"{title(h)} Glowstone", model="lit_glass", tool=None) for h in GLOWSTONES),
        *(B(f"{h}_reef_lantern", f"{title(h)} Reef Lantern", model="lantern", tags=warm) for h in HUES),
        B("frost_coral_chandelier", "Frost-Coral Chandelier", model="chandelier", tool=None),
        *(B(f"{h}_prism_glass", f"{title(h)} Prism Glass", tool=None, loot="silk:") for h in HUES),
        # ---- Stained-Glass Cathedral Glade
        B("cathedral_mossy_ashlar", "Cathedral Mossy Ashlar", model="varied", tags=GROUND),
        *family(B, "cathedral_mossy_ashlar", "Cathedral Mossy Ashlar", "cathedral_mossy_ashlar", "slw"),
        B("carved_gothic_pillar", "Carved Gothic Pillar", model="column"),
        *(B(f"illuminated_stained_glass_{k}", f"Illuminated {title(k)} Stained Glass", model="lit_glass", tool=None, loot="silk:") for k in GLASS),
        B("stained_light_snow", "Stained-Light Snow", model="stained_light", tool="shovel"),
        B("crimson_frost_rose", "Crimson Frost-Rose", model="cross", tool=None, tags=["minecraft:small_flowers"], item_tags=["minecraft:small_flowers"]),
        B("tall_crimson_frost_rose", "Tall Crimson Frost-Rose", model="tall_cross", tool=None, loot="lower"),
        B("sanctuary_candle_shrine", "Sanctuary Candle Shrine", model="candle_shrine", tags=[f"{NS}:warmth_sources"]),
        # ---- Astral Observatory Peaks
        B("star_chart_tile", "Star-Chart Tile", model="star_chart", tags=[f"{NS}:star_mosaic"], item_tags=[f"{NS}:star_mosaic"]),
        B("gilded_constellation_tile", "Gilded Constellation Tile", model="varied", tags=[f"{NS}:star_mosaic"], item_tags=[f"{NS}:star_mosaic"]),
        B("weathered_brass_block", "Weathered Brass Block"),
        *family(B, "weathered_brass", "Weathered Brass", "weathered_brass_block", "sl"),
        B("observatory_lens_glass", "Observatory Lens Glass", tool=None, loot="silk:"),
        B("copper_observatory_lamp", "Copper Observatory Lamp", model="lantern", tags=warm),
        B("celestial_star_crystal", "Celestial Star Crystal", model="cluster", loot="star"),
        B("brass_telescope", "Brass Telescope", model="telescope"),
    ]


ITEMS = [
    *((f"{h}_frost_coral_shard", f"{title(h)} Frost-Coral Shard") for h in HUES),
    ("prism_coral_core", "Prism Coral Core"),
    ("sea_pearl_core", "Sea Pearl Core"),
    ("abyssal_frost_charm", "Abyssal Frost Charm"),
    ("gilded_relic", "Gilded Relic"),
]
MODELS = ("lit_strand", "chandelier", "stained_light", "candle_shrine", "star_chart", "telescope")
BARE = [*(f"frost_coral_{h}" for h in HUES), "luminous_kelp_pillar", "star_chart_tile", "gilded_constellation_tile"]

# More books for LORE in tale_assets_7_9.py, in the same form
LORE = {
    "reef": ("Log of the Cormorant", "Her First Mate", [
        "The solstice bell had not finished ringing when the harbour froze, all of it, between one stroke and the next. Nine ships. We heard the ice take hold of the keels like a hand.",
        "Then it pulled. The Marigold was near the cliff and stayed. We went down through the dark, upright, sails and all, and nobody was so much as wet. It set us on the floor of a place with no sky.",
        "There are gardens here. They shine, and they ring when one walks among them. The hearts of the oldest hold every colour at once. We have hung our lanterns by habit. We do not need them."]),
    "solstice": ("Tablet from Beneath the Altar", "The Last Sexton", [
        "On the longest night we opened all the doors, as we did every year, and lit one candle for each house in the valley. He came in among the others and sat down in the last row.",
        "We knew him. He was the king from the far north, whose own hall had grown so quiet. He asked us what the windows showed. We said: everybody who was ever welcome here. He looked for a long time and did not find himself.",
        "When he left, the candles leaned after him and went out, all but those that stand on stone. He swore that night that no door would open at midwinter again. Keep a shrine burning. He has never crossed a threshold that has one."]),
    "stars": ("Notes from the Upper Terrace", "The Night Astronomer", [
        "Clear. Minus thirty. Coffee frozen in the pot. The great glass moves again since we warmed the bearings with lamps.",
        "It has become plain what the raiders are after. Wherever a stockade stands, a star has fallen beside it. Turn the eyepiece by night and the sky draws the way to the nearest of them by itself, in gold.",
        "Stand on the chart with a spyglass if your hands are too cold for the wheel; the instrument will understand. And look straight up once. There is a light at the top of everything that is not on any chart. It has windows."]),
}

LANG = {
    "item.frostbound.astrolabe_compass": "Astrolabe Compass",
    "item.frostbound.astrolabe_compass.outpost": "Pointing to the nearest raider outpost",
    "item.frostbound.astrolabe_compass.village": "Pointing to the nearest festive village",
    "item.frostbound.astrolabe_compass.home": "Pointing home",
    "item.frostbound.astrolabe_compass.lost": "The rule turns and finds nothing",
    "item.frostbound.astrolabe_compass.desc": "Use it to choose where it points",
    "item.frostbound.abyssal_frost_charm.desc": "Breath and clear sight under water, and a firm step on any ice",
    "item.frostbound.gilded_relic.desc": "Creatures of ice strike its bearer less hard",
    "block.frostbound.brass_telescope.day": "Only the sun is out. Come back at night.",
    "block.frostbound.brass_telescope.found": "The stars line up toward an outpost, about %s blocks away",
    "block.frostbound.brass_telescope.sky": "The stars point straight up",
}


# --------------------------------------------------------------------------- models
def model(b, g) -> str | None:
    m, bs = os.path.join(g.ASSETS, "models", "block"), os.path.join(g.ASSETS, "blockstates", b.id + ".json")
    put = lambda name, obj: g.w(os.path.join(m, name + ".json"), obj)  # noqa: E731
    me, t = g.ref(b.id), g.tex
    shape = lambda textures, elements, **more: {"parent": "minecraft:block/block", "textures": {"particle": next(iter(textures.values())), **textures}, "elements": elements, **more}  # noqa: E731
    turn = lambda name, k: {"model": name, "y": 90 * k} if k else {"model": name}  # noqa: E731

    if b.model == "lit_strand":
        end = "_tip" if "kelp" in b.id else "_end"
        for suffix in ("", end):
            put(b.id + suffix, {"parent": "minecraft:block/cross_emissive", "textures": {"cross": t(b.id + suffix), "cross_emissive": t(b.id + suffix)}})
        g.w(bs, {"variants": {"tip=false": {"model": me}, "tip=true": {"model": me + end}}})
        return g.generated_item(b.id, t(b.id + end))
    if b.model == "chandelier":
        # a stem, a crown of two crossed arms with a bowl at every end, a crystal standing in each bowl, and a drop of pearl in the middle
        glow = lambda e: e | {"light_emission": 12}  # noqa: E731
        parts = [box("metal", (7, 12, 7), (9, 16, 9)), box("metal", (6, 10, 6), (10, 12, 10)), box("metal", (1, 9, 7), (15, 10, 9)), box("metal", (7, 9, 1), (9, 10, 15)),
                 glow(box("pearl", (6, 5, 6), (10, 9, 10))), glow(box("pearl", (7, 2, 7), (9, 5, 9)))]
        for hue, x, z in (("cyan", 0, 6), ("magenta", 12, 6), ("violet", 6, 0), ("pearl", 6, 12)):
            parts += [box("metal", (x, 8, z), (x + 4, 9, z + 4)), glow(box(hue, (x + 1, 10, z + 1), (x + 3, 13, z + 3))), glow(box(hue, (x + 1, 6, z + 1), (x + 3, 8, z + 3)))]
        put(b.id, shape({"metal": t("chandelier_metal"), **{h: t(f"frost_coral_{h}") for h in HUES}}, parts))
        g.w(bs, g.single(b))
        return me
    if b.model == "stained_light":
        for tint in TINTS:
            sheet = box("light", (0, 0, 0), (16, 1, 16), cull=("down", "north", "south", "west", "east"))
            put(f"{b.id}_{tint}", shape({"light": t(f"{b.id}_{tint}")}, [sheet | {"light_emission": 6}]))
        g.w(bs, {"variants": {f"tint={tint}": {"model": f"{me}_{tint}"} for tint in TINTS}})
        return me + "_ruby"
    if b.model == "candle_shrine":
        # CandleShrineBlock.WICKS has the places of these flames
        parts = [box("stone", (0, 0, 0), (16, 4, 16), cull=("down",)), box("stone", (2, 4, 2), (14, 8, 14)), box("wax", (3, 8, 3), (13, 9, 13))]
        for (cx, cz, wide, high) in ((8, 7, 4, 7), (4, 6, 2, 3), (12, 5, 2, 4), (5, 12, 2, 1), (11, 11, 2, 2)):
            x, z, top = cx - wide // 2, cz - wide // 2, 9 + high
            uv = [6, 9, 10, 16]
            parts += [box("wax", (x, 9, z), (x + wide, top, z + wide)), plane("flame", "z", cz, (top, top + 7), (cx - 2, cx + 2), uv, **BRIGHT), plane("flame", "x", cx, (top, top + 7), (cz - 2, cz + 2), uv, **BRIGHT)]
        put(b.id, shape({"stone": t("cathedral_mossy_ashlar"), "wax": t("shrine_wax"), "flame": t("taper_flame")}, parts))
        g.w(bs, g.single(b))
        return me
    if b.model == "star_chart":
        for part in range(16):
            side = {"uv": [0, 0, 16, 16], "texture": "#side"}
            cube = {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#chart", "cullface": "up"}, **{d: side | {"cullface": d} for d in ("down", *SIDES)}}}
            shine = {"from": [0, 0, 0], "to": [16, 16, 16], "light_emission": 13, "shade_direction_override": "up", "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#lines", "cullface": "up"}}}
            put(f"{b.id}_{part}", shape({"side": t("star_chart_side"), "chart": t(f"{b.id}_{part}"), "lines": t(f"star_chart_lines_{part}")}, [cube, shine]))
        g.w(bs, {"variants": {f"part={part}": {"model": f"{me}_{part}"} for part in range(16)}})
        return me + "_6"
    if b.model == "telescope":
        tilt = {"rotation": {"origin": [8, 9, 8], "axis": "x", "angle": 35}}
        parts = [box("brass", (4, 0, 4), (12, 1, 12), cull=("down",)), box("brass", (7, 1, 7), (9, 7, 9)), box("brass", (4, 6, 7), (5, 12, 9)), box("brass", (11, 6, 7), (12, 12, 9)), box("brass", (4, 5, 7), (12, 6, 9)),
                 box("brass", (5, 7, 0), (11, 13, 5), north="lens") | tilt, box("brass", (5, 7, 5), (11, 13, 11)) | tilt, box("brass", (6, 8, 11), (10, 12, 15)) | tilt, box("brass", (5, 7, 15), (11, 13, 16), south="eye") | tilt]
        put(b.id, shape({"brass": t("weathered_brass_block"), "lens": t("observatory_lens_glass"), "eye": t("telescope_eyepiece")}, parts))
        g.w(bs, {"variants": {f"facing={d}": turn(me, k) for k, d in enumerate(SIDES)}})
        return me
    return None


# --------------------------------------------------------------------------- loot kinds
def loot(b, g):
    me = f"{NS}:{b.id}"
    whole = {"condition": g.SHEARS_OR_SILK, "entries": [{"type": "minecraft:item", "name": me}], "rolls": 1}
    if b.loot == "pearl":
        return [whole, {"entries": [{"type": "minecraft:item", "name": f"{NS}:pearl_frost_coral_shard", "modifier": [
                    {"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 0, "max": 2}}, {"type": "minecraft:explosion_decay"}]}], "rolls": 1},
                {"entries": [{"type": "minecraft:item", "name": f"{NS}:sea_pearl_core", "condition": {
                    "type": "minecraft:table_bonus", "enchantment": "minecraft:fortune", "chances": [0.06, 0.08, 0.1, 0.14]}}], "rolls": 1}]
    if b.loot == "star":
        return [{"entries": [{"type": "minecraft:alternatives", "children": [
            {"type": "minecraft:item", "condition": "minecraft:tool/can_silk_touch", "name": me},
            {"type": "minecraft:item", "name": "minecraft:glowstone_dust", "modifier": [{"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1, "max": 3}}, {"type": "minecraft:explosion_decay"}]}]}], "rolls": 1}]
    return None


# --------------------------------------------------------------------------- recipes
def recipes(shaped, shapeless, cook, cut, mix, shapes) -> None:
    n = lambda s: f"{NS}:{s}"  # noqa: E731
    shard = lambda h: n(f"{h}_frost_coral_shard")  # noqa: E731
    for h in HUES:
        shapeless(f"{h}_glowstone", [shard(h)] * 4 + ["minecraft:glowstone"], n(f"{h}_glowstone"))
        shaped(f"{h}_reef_lantern", ["NSN", "SGS", "NNN"], {"N": "minecraft:iron_nugget", "S": shard(h), "G": "minecraft:glowstone_dust"}, n(f"{h}_reef_lantern"), 2)
        shaped(f"{h}_prism_glass", ["GGG", "GSG", "GGG"], {"G": "minecraft:glass", "S": shard(h)}, n(f"{h}_prism_glass"), 8)
        shaped(f"frost_coral_{h}", ["SS", "SS"], {"S": shard(h)}, n(f"frost_coral_{h}"))
    for name, hue, dye in (("emerald", "cyan", "green"), ("ruby", "magenta", "red"), ("amber", "pearl", "orange")):
        shapeless(f"{name}_glowstone", [shard(hue)] * 4 + ["minecraft:glowstone", f"minecraft:{dye}_dye"], n(f"{name}_glowstone"))
    shaped("aurora_prismatic_glowstone", [" C ", "MAP", " V "], {"C": shard("cyan"), "M": shard("magenta"), "P": shard("pearl"), "V": shard("violet"), "A": n("raw_aurora_star")}, n("aurora_prismatic_glowstone"), 4)
    shaped("aurora_prismatic_glowstone_from_core", ["GGG", "GPG", "GGG"], {"G": "minecraft:glowstone", "P": n("prism_coral_core")}, n("aurora_prismatic_glowstone"), 8)
    shaped("frost_coral_chandelier", ["NIN", "CPM", "VGV"], {"N": "minecraft:iron_nugget", "I": "minecraft:iron_chain", "C": shard("cyan"), "P": shard("pearl"), "M": shard("magenta"), "V": shard("violet"), "G": "minecraft:glowstone"},
           n("frost_coral_chandelier"))
    shaped("abyssal_frost_charm", [" S ", "CPM", "VSV"], {"S": "minecraft:string", "C": shard("cyan"), "M": shard("magenta"), "V": shard("violet"), "P": n("sea_pearl_core")}, n("abyssal_frost_charm"), 1, "misc")
    shaped("luminous_kelp_pillar", ["K", "K"], {"K": n("luminous_kelp")}, n("luminous_kelp_pillar"))

    shaped("cathedral_mossy_ashlar", ["BM", "MB"], {"B": "minecraft:stone_bricks", "M": "minecraft:mossy_cobblestone"}, n("cathedral_mossy_ashlar"), 4)
    shapes("cathedral_mossy_ashlar", "cathedral_mossy_ashlar", "slw")
    for kind, k in (("stairs", 1), ("slab", 2), ("wall", 1)):
        cut(f"cathedral_mossy_ashlar_{kind}_from_cathedral_mossy_ashlar_stonecutting", n("cathedral_mossy_ashlar"), n(f"cathedral_mossy_ashlar_{kind}"), k)
    cut("carved_gothic_pillar_from_cathedral_mossy_ashlar_stonecutting", n("cathedral_mossy_ashlar"), n("carved_gothic_pillar"), 1)
    shaped("carved_gothic_pillar", ["A", "A"], {"A": n("cathedral_mossy_ashlar")}, n("carved_gothic_pillar"), 2)
    for name, dye in (("ruby", "red"), ("sapphire", "blue"), ("emerald", "green"), ("gold", "yellow"), ("amethyst", "purple")):
        shaped(f"illuminated_stained_glass_{name}", ["GNG", "DSD", "GNG"], {"G": "minecraft:glass", "N": "minecraft:iron_nugget", "D": f"minecraft:{dye}_dye", "S": "minecraft:glowstone_dust"},
               n(f"illuminated_stained_glass_{name}"), 4)
    shaped("illuminated_stained_glass_rose_mosaic", ["GRG", "BSY", "GPG"], {"G": "minecraft:glass", "R": "minecraft:red_dye", "B": "minecraft:blue_dye", "Y": "minecraft:yellow_dye", "P": "minecraft:purple_dye", "S": "minecraft:glowstone_dust"},
           n("illuminated_stained_glass_rose_mosaic"), 4)
    shaped("stained_light_snow", ["G", "S"], {"G": n("illuminated_stained_glass_ruby"), "S": "minecraft:snow_block"}, n("stained_light_snow"), 6)
    shaped("sanctuary_candle_shrine", ["CCC", "AHA"], {"C": "minecraft:candle", "A": n("cathedral_mossy_ashlar"), "H": n("enchanted_beeswax")}, n("sanctuary_candle_shrine"))
    shapeless("red_dye_from_crimson_frost_rose", [n("crimson_frost_rose")], "minecraft:red_dye", 1, "misc")
    shapeless("red_dye_from_tall_crimson_frost_rose", [n("tall_crimson_frost_rose")], "minecraft:red_dye", 2, "misc")

    shaped("star_chart_tile", ["NLN", "LTL", "NLN"], {"N": "minecraft:gold_nugget", "L": "minecraft:lapis_lazuli", "T": "minecraft:deepslate_tiles"}, n("star_chart_tile"), 4)
    shaped("gilded_constellation_tile", ["NNN", "NTN", "NNN"], {"N": "minecraft:gold_nugget", "T": n("star_chart_tile")}, n("gilded_constellation_tile"), 2)
    shaped("weathered_brass_block", ["CNC", "NCN", "CNC"], {"C": "minecraft:copper_ingot", "N": "minecraft:gold_nugget"}, n("weathered_brass_block"), 8)
    shapes("weathered_brass", "weathered_brass_block", "sl")
    for kind, k in (("stairs", 1), ("slab", 2)):
        cut(f"weathered_brass_{kind}_from_weathered_brass_block_stonecutting", n("weathered_brass_block"), n(f"weathered_brass_{kind}"), k)
    shaped("observatory_lens_glass", ["GAG", "AGA", "GAG"], {"G": "minecraft:glass", "A": "minecraft:amethyst_shard"}, n("observatory_lens_glass"), 5)
    shaped("copper_observatory_lamp", ["NCN", "CTC", "NCN"], {"N": "minecraft:gold_nugget", "C": "minecraft:copper_ingot", "T": "minecraft:torch"}, n("copper_observatory_lamp"), 2)
    shaped("brass_telescope", ["LBB", " B ", "S S"], {"L": n("observatory_lens_glass"), "B": n("weathered_brass_block"), "S": "minecraft:stick"}, n("brass_telescope"))
    shaped("astrolabe_compass", [" B ", "TCT", " B "], {"B": n("weathered_brass_block"), "T": n("star_chart_tile"), "C": "minecraft:compass"}, n("astrolabe_compass"), 1, "equipment")


def extras(g) -> None:
    """The thirty-two positions of the astrolabe's rule."""
    frames = [g.generated_item(f"astrolabe_compass_{k:02d}", f"{NS}:item/astrolabe_compass_{k:02d}") for k in range(32)]
    entries = [{"threshold": max(0, k - 0.5), "model": {"type": "minecraft:model", "model": frame}} for k, frame in enumerate(frames)]
    entries.append({"threshold": 31.5, "model": entries[0]["model"]})
    g.w(os.path.join(g.ASSETS, "items", "astrolabe_compass.json"), {"model": {"type": "minecraft:range_dispatch", "property": "minecraft:compass", "target": "lodestone", "scale": 32, "entries": entries}})


# --------------------------------------------------------------------------- chests
def chests(e, chest, ench, lore) -> dict[str, list]:
    n = lambda s: f"{NS}:{s}"  # noqa: E731
    scroll = lambda *names: [{"type": "minecraft:set_components", "components": {"minecraft:recipes": [n(x) for x in names]}}]  # noqa: E731
    return {
        "sunken_cabin": [(1, 1, [e("minecraft:heart_of_the_sea", 3), e(n("prism_coral_core"), 4), e("minecraft:trident", 3, extra=ench), e("minecraft:diamond_sword", 2, extra=ench)]),
                         (3, 5, [e("minecraft:diamond", 5, 1, 3), e("minecraft:gold_ingot", 9, 3, 8), e("minecraft:emerald", 7, 2, 6), e("minecraft:nautilus_shell", 5, 1, 3), e("minecraft:prismarine_crystals", 8, 2, 6),
                                 e(n("sea_pearl_core"), 3), e(n("cyan_frost_coral_shard"), 7, 2, 6), e(n("violet_frost_coral_shard"), 7, 2, 6)]),
                         (1, 1, [lore("reef")])],
        "sunken_hold": [(3, 6, [e("minecraft:iron_ingot", 9, 2, 6), e("minecraft:prismarine_shard", 8, 3, 8), e("minecraft:string", 7, 3, 7), e("minecraft:dried_kelp_block", 6, 1, 4), e("minecraft:lapis_lazuli", 7, 4, 10),
                                e(n("magenta_frost_coral_shard"), 8, 2, 5), e(n("pearl_frost_coral_shard"), 8, 2, 5), e("minecraft:gunpowder", 5, 2, 6), e("minecraft:gold_nugget", 7, 4, 14), e("minecraft:cooked_cod", 8, 3, 8)])],
        "reliquary": [(1, 1, [e("minecraft:totem_of_undying", 1)]),
                      (2, 2, [e(n("gilded_relic"), 3), e("minecraft:golden_chestplate", 3, extra=ench), e("minecraft:diamond_sword", 4, extra=ench), e("minecraft:diamond_helmet", 3, extra=ench), e("minecraft:diamond_boots", 3, extra=ench),
                              e("minecraft:mace", 1)]),
                      (3, 5, [e("minecraft:gold_ingot", 9, 4, 10), e("minecraft:gold_block", 3, 1, 2), e("minecraft:golden_apple", 5, 1, 3), e("minecraft:emerald", 7, 3, 8), e("minecraft:diamond", 5, 1, 4), e(n("raw_aurora_star"), 5, 1, 3),
                              e("minecraft:experience_bottle", 7, 4, 10)]),
                      (1, 1, [lore("solstice")])],
        "altar": [(1, 1, [e("minecraft:knowledge_book", 1, extra=scroll("sanctuary_candle_shrine", "illuminated_stained_glass_ruby", "illuminated_stained_glass_sapphire", "illuminated_stained_glass_emerald",
                                                                         "illuminated_stained_glass_gold", "illuminated_stained_glass_amethyst", "illuminated_stained_glass_rose_mosaic", "stained_light_snow"))]),
                  (2, 4, [e("minecraft:candle", 9, 2, 6), e("minecraft:honeycomb", 7, 1, 4), e("minecraft:glowstone_dust", 7, 3, 9), e("minecraft:gold_nugget", 8, 4, 12), e(n("enchanted_beeswax"), 7, 1, 4), e("minecraft:book", 4, extra=ench)]),
                  (0, 1, [lore("solstice")])],
        "astronomer_chest": [(1, 2, [e("minecraft:spyglass", 8), e(n("astrolabe_compass"), 2), e("minecraft:clock", 5), e("minecraft:bow", 5, extra=ench), e("minecraft:crossbow", 5, extra=ench)]),
                             (3, 5, [e("minecraft:gold_ingot", 9, 2, 6), e("minecraft:copper_ingot", 9, 4, 12), e(n("weathered_brass_block"), 7, 2, 6), e(n("raw_aurora_star"), 5, 1, 2), e("minecraft:amethyst_shard", 7, 2, 6),
                                     e(n("hot_cocoa_mug"), 8), e("minecraft:lapis_lazuli", 6, 4, 10), e("minecraft:map", 5), e(n("observatory_lens_glass"), 5, 1, 4), e("minecraft:diamond", 2, 1, 2)]),
                             (0, 1, [lore("stars")])],
    }
