"""Blocks and items of the twelve fairy-tale biomes: tables, models, recipes and loot. gen_assets.py loads this and writes everything."""
from __future__ import annotations

import os

import tale_assets_4_6 as second
import tale_assets_7_9 as third
import tale_assets_10_12 as fourth
import keeper_assets as fifth
import sweet_assets as sixth
from boxmodel import box

NS = "frostbound"
LOGS = ["minecraft:logs", "minecraft:logs_that_burn"]
LEAF = dict(tool="hoe", loot="leaves", tags=["minecraft:leaves"], item_tags=["minecraft:leaves"])
SNOWY = [f"{NS}:supports_frost_plants", f"{NS}:feature_ground"]


def family(B, name: str, title: str, of: str, kinds: str, tool: str = "pickaxe", texture: str | None = None) -> list:
    """Stairs, slabs, walls and fences of one material. kinds: any of the letters s, l, w, f."""
    wood = tool == "axe"
    out = []
    for letter, kind, tag in (("s", "stairs", "stairs"), ("l", "slab", "slabs"), ("w", "wall", "walls"), ("f", "fence", "fences")):
        if letter in kinds:
            tags = [f"minecraft:{'wooden_' if wood and kind != 'wall' else ''}{tag}"]
            out.append(B(f"{name}_{kind}", f"{title} {kind.title()}", model=kind, tool=tool, tags=tags, item_tags=tags, loot="slab" if kind == "slab" else "self",
                         tex={"all": texture or of, "full": of}))
    return out


def blocks(B) -> list:
    return [
        # ---- Silver Birch & Sleigh-Bell Woods
        B("silver_birch_log", "Silver Birch Log", model="column", tool="axe", tags=LOGS, item_tags=LOGS),
        B("stripped_silver_birch_log", "Stripped Silver Birch Log", model="column", tool="axe", tags=LOGS, item_tags=LOGS),
        B("silver_birch_planks", "Silver Birch Planks", tool="axe", tags=["minecraft:planks"], item_tags=["minecraft:planks"]),
        *family(B, "silver_birch", "Silver Birch", "silver_birch_planks", "slf", "axe"),
        B("frosted_birch_leaves", "Frosted Birch Leaves", **LEAF),
        B("brass_sleigh_bell", "Brass Sleigh Bell", model="sleigh_bell"),
        B("crimson_berry_lantern", "Crimson Berry Lantern", model="lantern", tags=[f"{NS}:mild_warmth_sources"]),
        B("frostcap_mushroom", "Frostcap Mushroom", model="frostcap", tool=None),
        B("frosted_silver_grass", "Frosted Silver Grass", model="cross", tool=None, loot="shears"),
        B("tall_silver_grass", "Tall Silver Grass", model="tall_cross", tool=None, loot="tall_shears"),
        # ---- Bellflower Ice Meadow
        B("giant_bellflower_stem", "Giant Bellflower Stem", model="column", tool="axe"),
        B("crystal_bellflower_blossom", "Crystal Bellflower Blossom", model="petal", tool=None, loot="crop:luminous_bellflower_petals:1:3"),
        B("bellflower_petal_block", "Bellflower Petal Block", model="petal", tool=None, loot="crop:luminous_bellflower_petals:1:3"),
        *family(B, "bellflower_petal", "Bellflower Petal", "bellflower_petal_block", "sl", None),
        B("bellflower_lamp", "Bellflower Lamp", model="lantern"),
        B("snowdrop_cluster", "Snowdrop Cluster", model="cross", tool=None),
        B("frost_crocus", "Frost Crocus", model="cross", tool=None),
        B("frostbell", "Frostbell", model="cross", tool=None),
        B("ice_fern", "Ice Fern", model="cross", tool=None, loot="shears"),
        # ---- The Snowglobe Terraces
        B("frosted_limestone", "Frosted Limestone", model="varied", tags=SNOWY),
        *family(B, "frosted_limestone", "Frosted Limestone", "frosted_limestone", "sl"),
        B("carved_terrace_stone", "Carved Terrace Stone"),
        *family(B, "carved_terrace", "Carved Terrace Stone", "carved_terrace_stone", "slw"),
        B("frozen_cascade_ice", "Frozen Cascade Ice", tags=["minecraft:ice", f"{NS}:feature_ground"]),
        B("bonsai_pine_log", "Bonsai Pine Log", model="column", tool="axe", tags=LOGS, item_tags=LOGS),
        B("snow_dusted_bonsai_leaves", "Snow-Dusted Bonsai Leaves", model="snowy_leaves", **LEAF),
        B("terrace_stone_shrine", "Terrace Stone Shrine", model="shrine", tags=[f"{NS}:mild_warmth_sources"]),
        B("thermal_spring_water", "Thermal Spring Water", model="fluid", tool=None, loot="none", item=False, tags=[f"{NS}:warmth_sources"],
          tex={"particle": "thermal_spring_still"}),
        *second.blocks(B, family, LEAF),
        *third.blocks(B, family, LEAF),
        *fourth.blocks(B, family, LEAF),
        *fifth.blocks(B, family, LEAF),
        *sixth.blocks(B, family),
    ]


ITEMS = [
    ("luminous_bellflower_petals", "Luminous Bellflower Petals"),
    ("charm_of_the_bloom", "Charm of the Bloom"),
    ("charm_of_snowlight", "Charm of Snowlight"),
    ("bottled_spring_steam", "Bottled Spring Steam"),
    ("thermal_spring_bucket", "Bucket of Thermal Spring Water"),
    *second.ITEMS,
    *third.ITEMS,
    *fourth.ITEMS,
    *fifth.ITEMS,
    *sixth.ITEMS,
]

LANG = {
    "fluid_type.frostbound.thermal_spring_water": "Thermal Spring Water",
    "effect.frostbound.frost_sight": "Frost-Sight",
    "effect.frostbound.starlight_step": "Starlight Step",
    "effect.frostbound.steaming_vigor": "Steaming Vigor",
    **{f"item.minecraft.{c}.effect.frost_sight": f"{n} of Frost-Sight" for c, n in (
        ("potion", "Potion"), ("splash_potion", "Splash Potion"), ("lingering_potion", "Lingering Potion"), ("tipped_arrow", "Arrow"))},
    "item.frostbound.charm_of_the_bloom.desc": "Carried: slowly heals you while you are warm",
    "item.frostbound.charm_of_snowlight.desc": "Carried: soft light in the dark",
    "subtitles.frostbound.block.sleigh_bell.chime": "Sleigh bell chimes",
    "biome.frostbound.aurora_glacier": "Aurora Glacier & Frost Chasms",
    "biome.frostbound.candy_cane_canyon": "Candy Cane Canyon",
    "biome.frostbound.clockwork_frostwood_gorge": "Clockwork Frostwood Gorge",
    "biome.frostbound.frosted_pine_valley": "Frosted Pine Valley",
    "biome.frostbound.frozen_toybox_valley": "Frozen Toybox Valley",
    "biome.frostbound.gift_tundra": "The Gift Tundra",
    "biome.frostbound.gingerbread_canyon": "Gingerbread & Hot Cocoa Canyon",
    "biome.frostbound.midnight_astral_snowfield": "Midnight Astral Snowfield",
    "biome.frostbound.shattered_ornament_peaks": "Shattered Ornament Peaks",
    "biome.frostbound.solstice_crystal_caverns": "Solstice Crystal Caverns",
    "biome.frostbound.starlight_tinsel_canopy": "Starlight Tinsel Canopy",
    "biome.frostbound.sleigh_bell_woods": "Silver Birch & Sleigh-Bell Woods",
    "biome.frostbound.bellflower_ice_meadow": "Bellflower Ice Meadow",
    "biome.frostbound.snowglobe_terraces": "Snowglobe Terraces",
    "biome.frostbound.candlelit_waxwood": "Candlelit Waxwood Thicket",
    "biome.frostbound.music_box_glade": "Enchanted Music-Box Glade",
    "biome.frostbound.patchwork_downs": "Wool & Quilt Patchwork Downs",
    "biome.frostbound.sunken_frost_archives": "Sunken Frost Archives",
    "biome.frostbound.apothecary_greenhouse_bog": "Apothecary Greenhouse Bog",
    "biome.frostbound.frozen_lantern_fjord": "Frozen Lantern Fjord",
    "biome.frostbound.frost_coral_caverns": "Frost Coral Caverns",
    "biome.frostbound.stained_glass_cathedral_glade": "Stained-Glass Cathedral Glade",
    "biome.frostbound.hushed_parish": "The Hushed Parish",
    "biome.frostbound.astral_observatory_peaks": "Astral Observatory Peaks",
    **second.LANG,
    **third.LANG,
    **fourth.LANG,
    **fifth.LANG,
    **sixth.LANG,
}

MODELS = ("stairs", "slab", "wall", "fence", "petal", "snowy_leaves", "tall_cross", "sleigh_bell", "frostcap", "shrine", *second.MODELS, *third.MODELS, *fourth.MODELS, *fifth.MODELS, *sixth.MODELS)

# What stays bare when it snows
BARE = ["crystal_bellflower_blossom", "bellflower_petal_block", "giant_bellflower_stem", "frozen_cascade_ice", *second.BARE, *third.BARE, *fourth.BARE, *fifth.BARE, *sixth.BARE]


# --------------------------------------------------------------------------- models
def model(b, g) -> str | None:
    """Writes the models of the kinds only these biomes have and gives back the item's model, or None if the kind is not one of them."""
    m, bs = os.path.join(g.ASSETS, "models", "block"), os.path.join(g.ASSETS, "blockstates", b.id + ".json")
    put = lambda name, obj: g.w(os.path.join(m, name + ".json"), obj)  # noqa: E731
    me = g.ref(b.id)
    if b.model in ("stairs", "slab", "wall", "fence"):
        all_ = g.tex(b.tex["all"])
        if b.model == "stairs":
            t = {"bottom": all_, "top": all_, "side": all_}
            for suffix, parent in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
                put(b.id + suffix, {"parent": f"minecraft:block/{parent}", "textures": t})
            variants = {}
            for facing, y in (("east", 0), ("south", 90), ("west", 180), ("north", 270)):
                for half in ("bottom", "top"):
                    for shape in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
                        kind, _, side = shape.partition("_")
                        turn = y + (270 if side == "left" and half == "bottom" else 90 if side == "right" and half == "top" else 0)
                        v = {"model": me + ("" if kind == "straight" else "_" + kind)}
                        if half == "top":
                            v["x"] = 180
                        if turn % 360:
                            v["y"] = turn % 360
                        if len(v) > 1:
                            v["uvlock"] = True
                        variants[f"facing={facing},half={half},shape={shape}"] = v
            g.w(bs, {"variants": variants})
        elif b.model == "slab":
            t = {"bottom": all_, "top": all_, "side": all_}
            put(b.id, {"parent": "minecraft:block/slab", "textures": t})
            put(b.id + "_top", {"parent": "minecraft:block/slab_top", "textures": t})
            g.w(bs, {"variants": {"type=bottom": {"model": me}, "type=top": {"model": me + "_top"}, "type=double": {"model": g.ref(b.tex["full"])}}})
        elif b.model == "wall":
            for part in ("post", "side", "side_tall"):
                put(f"{b.id}_{part}", {"parent": f"minecraft:block/template_wall_{part}", "textures": {"wall": all_}})
            put(b.id + "_inventory", {"parent": "minecraft:block/wall_inventory", "textures": {"wall": all_}})
            parts = [{"apply": {"model": me + "_post"}, "when": {"up": "true"}}]
            for height, part in (("low", "side"), ("tall", "side_tall")):
                for k, d in enumerate(("north", "east", "south", "west")):
                    parts.append({"apply": {"model": f"{me}_{part}", "uvlock": True} | ({"y": k * 90} if k else {}), "when": {d: height}})
            g.w(bs, {"multipart": parts})
            return me + "_inventory"
        else:
            for part in ("post", "side", "inventory"):
                put(f"{b.id}_{part}", {"parent": f"minecraft:block/fence_{part}", "textures": {"texture": all_}})
            g.w(bs, {"multipart": [{"apply": {"model": me + "_post"}}] + [
                {"apply": {"model": me + "_side", "uvlock": True} | ({"y": k * 90} if k else {}), "when": {d: "true"}}
                for k, d in enumerate(("north", "east", "south", "west"))]})
            return me + "_inventory"
    elif b.model == "petal":
        cube = g.glowing_cube(g.tex(b.id), 15)
        cube["elements"][0]["shade_direction_override"] = "up"
        put(b.id, cube)
        g.w(bs, g.single(b))
    elif b.model == "snowy_leaves":
        put(b.id, {"parent": "minecraft:block/cube_bottom_top", "textures": {
            "top": "minecraft:block/snow", "bottom": g.tex(b.id + "_bottom"), "side": g.tex(b.id)}})
        g.w(bs, g.single(b))
    elif b.model == "tall_cross":
        for half in ("lower", "upper"):
            put(f"{b.id}_{half}", {"parent": "minecraft:block/cross", "textures": {"cross": g.tex(f"{b.id}_{half}")}})
        g.w(bs, {"variants": {f"half={half}": {"model": f"{me}_{half}"} for half in ("lower", "upper")}})
        return g.generated_item(b.id, g.tex(b.id + "_upper"))
    elif b.model == "sleigh_bell":
        # a loop, a crown, two shoulders and a broad lip with the clapper under it; the swing tilts all but the loop
        def bell(angle: float) -> dict:
            body = [box("brass", (6, 11, 6), (10, 12, 10)), box("brass", (5, 6, 5), (11, 11, 11)), box("brass", (4, 4, 4), (12, 6, 12)), box("clapper", (7, 3, 7), (9, 4, 9))]
            for e in body:
                if angle:
                    e["rotation"] = {"origin": [8, 12, 8], "axis": "z", "angle": angle}
            return {"parent": "minecraft:block/block", "textures": {"particle": g.tex(b.id), "brass": g.tex(b.id), "clapper": "minecraft:block/blackstone",
                                                                    "chain": "minecraft:block/anvil"},
                    "elements": [box("chain", (7, 12, 7), (9, 16, 9), faces=("north", "south", "west", "east")), *body]}
        for suffix, angle in (("", 0), ("_left", 22.5), ("_right", -22.5)):
            put(b.id + suffix, bell(angle))
        g.w(bs, {"variants": {"swing=0": {"model": me}, "swing=1": {"model": me + "_left"}, "swing=2": {"model": me + "_right"}}})
        put(b.id + "_item", {"parent": me, "display": {"gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [1.05, 1.05, 1.05]}}})
        return me + "_item"
    elif b.model == "frostcap":
        glow = lambda e: e | {"light_emission": 11, "shade_direction_override": "up"}  # noqa: E731
        for suffix, h, dx in (("", 6, 0), ("_1", 4, 1)):
            put(b.id + suffix, {"parent": "minecraft:block/block", "textures": {"particle": g.tex(b.id), "cap": g.tex(b.id), "stem": g.tex(b.id + "_stem")}, "elements": [
                box("stem", (7, 0, 7), (9, h, 9), faces=("north", "south", "west", "east")),
                glow(box("cap", (3 + dx, h - 1, 3 + dx), (13 - dx, h + 1, 13 - dx))), glow(box("cap", (5, h + 1, 5), (11, h + 3 - dx, 11)))]})
        g.w(bs, {"variants": {"": [{"model": me, "y": y} if y else {"model": me} for y in (0, 90)] + [{"model": me + "_1"}]}})
        return g.generated_item(b.id, f"{NS}:item/{b.id}")
    elif b.model == "shrine":
        fire = lambda e: e | {"light_emission": 12}  # noqa: E731
        put(b.id, {"parent": "minecraft:block/block", "textures": {"particle": g.tex(b.id), "stone": g.tex(b.id), "fire": g.tex(b.id + "_fire")}, "elements": [
            box("stone", (3, 0, 3), (13, 2, 13)), fire(box("fire", (4, 2, 4), (12, 9, 12), faces=("north", "south", "west", "east"))),
            box("stone", (1, 9, 1), (15, 12, 15)), box("stone", (4, 12, 4), (12, 14, 12)), box("stone", (7, 14, 7), (9, 16, 9))]})
        g.w(bs, g.single(b))
    else:
        return second.model(b, g) or third.model(b, g) or fourth.model(b, g) or fifth.model(b, g) or sixth.model(b, g)
    return me


# --------------------------------------------------------------------------- loot kinds
def loot(b, g):
    """Pools of the loot kinds only these biomes have, or None."""
    me = f"{NS}:{b.id}"
    if b.loot == "slab":
        return [{"entries": [{"type": "minecraft:item", "name": me, "modifier": [
            {"type": "minecraft:set_count", "count": 2, "condition": {"type": "minecraft:match_block", "blocks": me, "state": {"type": "double"}}},
            {"type": "minecraft:explosion_decay"}]}], "rolls": 1}]
    if b.loot == "tall_shears":
        return [{"condition": {"type": "minecraft:all_of", "terms": [g.SHEARS_OR_SILK, {"type": "minecraft:match_block", "blocks": me, "state": {"half": "lower"}}]},
                 "entries": [{"type": "minecraft:item", "name": me}], "rolls": 1}]
    return second.loot(b, g) or third.loot(b, g) or fourth.loot(b, g) or fifth.loot(b, g) or sixth.loot(b, g)


# --------------------------------------------------------------------------- recipes
def recipes(shaped, shapeless, cook, cut, mix) -> None:
    n = lambda s: f"{NS}:{s}"  # noqa: E731

    def cuts(of: str, *names: str) -> None:
        for name in names:
            cut(f"{name}_from_{of}_stonecutting", n(of), n(name), 2 if name.endswith("_slab") else 1)

    # As in the original game, fences and walls stand with the decorations, and wooden things share a button with those of the other woods.
    def shapes(name: str, of: str, kinds: str) -> None:
        def wood(kind: str) -> str | None:
            return f"wooden_{kind}" if of.endswith("_planks") else None

        if "s" in kinds:
            shaped(f"{name}_stairs", ["#  ", "## ", "###"], {"#": n(of)}, n(f"{name}_stairs"), 4, group=wood("stairs"))
        if "l" in kinds:
            shaped(f"{name}_slab", ["###"], {"#": n(of)}, n(f"{name}_slab"), 6, group=wood("slab"))
        if "w" in kinds:
            shaped(f"{name}_wall", ["###", "###"], {"#": n(of)}, n(f"{name}_wall"), 6, "misc")
        if "f" in kinds:
            shaped(f"{name}_fence", ["#S#", "#S#"], {"#": n(of), "S": "minecraft:stick"}, n(f"{name}_fence"), 3, "misc", wood("fence"))

    for log in ("silver_birch_log", "stripped_silver_birch_log"):
        shapeless(f"silver_birch_planks_from_{log}", [n(log)], n("silver_birch_planks"), 4, "building", "planks")
    shapeless("spruce_planks_from_bonsai_pine_log", [n("bonsai_pine_log")], "minecraft:spruce_planks", 4, "building", "planks")
    shapes("silver_birch", "silver_birch_planks", "slf")
    shaped("brass_sleigh_bell", [" C ", "SSS", "S S"], {"C": "minecraft:iron_chain", "S": n("clockwork_scrap")}, n("brass_sleigh_bell"), 2, "misc")
    shaped("crimson_berry_lantern", ["NBN", "BTB", "NBN"], {"N": "minecraft:iron_nugget", "B": "minecraft:sweet_berries", "T": "minecraft:torch"}, n("crimson_berry_lantern"), cat="misc")
    shaped("bellflower_petal_block", ["##", "##"], {"#": n("luminous_bellflower_petals")}, n("bellflower_petal_block"))
    shapes("bellflower_petal", "bellflower_petal_block", "sl")
    shaped("bellflower_lamp", ["SPS", "PTP", "SPS"], {"S": "minecraft:stick", "P": n("luminous_bellflower_petals"), "T": "minecraft:torch"}, n("bellflower_lamp"), cat="misc")
    shaped("charm_of_the_bloom", [" S ", "PCP", " P "], {"S": "minecraft:string", "P": n("luminous_bellflower_petals"), "C": n("frost_crocus")}, n("charm_of_the_bloom"), 1, "equipment")
    shaped("charm_of_snowlight", [" S ", "PCP", " P "], {"S": "minecraft:string", "P": n("luminous_bellflower_petals"), "C": "minecraft:glowstone_dust"}, n("charm_of_snowlight"), 1, "equipment")
    shapes("frosted_limestone", "frosted_limestone", "sl")
    shaped("carved_terrace_stone", ["##", "##"], {"#": n("frosted_limestone")}, n("carved_terrace_stone"), 4)
    shapes("carved_terrace", "carved_terrace_stone", "slw")
    cuts("frosted_limestone", "frosted_limestone_stairs", "frosted_limestone_slab", "carved_terrace_stone", "carved_terrace_stairs", "carved_terrace_slab", "carved_terrace_wall")
    cuts("carved_terrace_stone", "carved_terrace_stairs", "carved_terrace_slab", "carved_terrace_wall")
    shaped("terrace_stone_shrine", [" S ", "STS", " S "], {"S": n("carved_terrace_stone"), "T": "minecraft:torch"}, n("terrace_stone_shrine"), cat="misc")

    second.recipes(shaped, shapeless, cook, cut, mix, shapes)
    third.recipes(shaped, shapeless, cook, cut, mix, shapes)
    fourth.recipes(shaped, shapeless, cook, cut, mix, shapes)
    fifth.recipes(shaped, shapeless, cook, cut, mix, shapes)
    sixth.recipes(shaped, shapeless, cook, cut, mix, shapes)

    sight, long_sight = n("frost_sight"), n("long_frost_sight")
    for container in ("potion", "splash_potion", "lingering_potion"):
        mix(container, "minecraft:awkward", n("frostcap_mushroom"), sight)
        mix(container, sight, "minecraft:redstone", long_sight)
    for p in (sight, long_sight):
        mix("potion", p, "minecraft:gunpowder", p, "splash_potion")
        mix("splash_potion", p, "minecraft:dragon_breath", p, "lingering_potion")


# --------------------------------------------------------------------------- chests
def chests(e, chest, ench) -> dict[str, dict]:
    """e = item_entry(item, weight, least, most)."""
    n = lambda s: f"{NS}:{s}"  # noqa: E731
    out = {
        "bell_shrine": [(3, 5, [e("minecraft:leather_boots", 6, extra=ench), e("minecraft:leather_chestplate", 5, extra=ench), e("minecraft:arrow", 12, 6, 16),
                                e(n("silver_birch_planks"), 8, 6, 16), e("minecraft:sweet_berries", 10, 3, 9), e(n("brass_sleigh_bell"), 8, 1, 3), e("minecraft:bread", 8, 2, 5)]),
                        (1, 1, [e(n("crystal_berries"), 6, 2, 5), e(n("frostcap_mushroom"), 6, 2, 4), e("minecraft:emerald", 4, 1, 3), e(n("red_pom_pom_beanie"), 3), e(n("gingerbread_cookie"), 6, 2, 6)])],
        "supply_urn": [(1, 2, [e("minecraft:wheat_seeds", 6, 2, 5), e("minecraft:string", 8, 2, 5), e("minecraft:emerald", 4, 1, 2), e("minecraft:bread", 8, 1, 3),
                               e(n("luminous_bellflower_petals"), 5, 1, 3), e("minecraft:iron_nugget", 8, 3, 9), e("minecraft:shears", 2), e("minecraft:honey_bottle", 3)])],
        "hermit_grotto": [(3, 5, [e(n("bottled_spring_steam"), 12, 1, 3), e("minecraft:raw_gold", 8, 2, 5), e("minecraft:raw_iron", 10, 3, 8), e("minecraft:diamond", 3, 1, 2),
                                  e("minecraft:fishing_rod", 5, extra=ench), e("minecraft:iron_pickaxe", 5, extra=ench), e("minecraft:lantern", 6, 1, 2), e("minecraft:cooked_salmon", 8, 2, 5)]),
                          (0, 1, [e(n("raw_aurora_star"), 3), e("minecraft:golden_apple", 2), e("minecraft:writable_book", 4), e(n("music_disc_midnight_aurora"), 1)])],
    } | second.chests(e, chest, ench) | third.chests(e, chest, ench) | fourth.chests(e, chest, ench, lambda name: third.volume(e, name)) | sixth.chests(e, lambda name: third.volume(e, name))
    return {name: chest(f"{NS}:chests/{name}", pools) for name, pools in out.items()}
