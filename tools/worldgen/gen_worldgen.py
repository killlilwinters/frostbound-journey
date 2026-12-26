"""Generates the Frostbound overworld worldgen data (26.4 formats):

  * 23 biomes                      data/frostbound/worldgen/biome/
  * configured + placed features   data/frostbound/worldgen/{feature,placed_feature}/
  * the surface material rule      data/frostbound/worldgen/material_rule/overworld_surface.json
  * biome tags                     data/{frostbound,minecraft}/tags/worldgen/biome/

Astra's NBT set-pieces (tools/spatial_blueprints/*/manifest.json) are wired in via the
vanilla `minecraft:template` feature. Feature order inside every generation step follows
one global MASTER list so biomes can never form a feature-order cycle. Run:

    python -I tools/worldgen/gen_worldgen.py
"""
from __future__ import annotations

import json
import os
import random
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import sweets  # noqa: E402
import tales  # noqa: E402

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
DATA = os.path.join(ROOT, "src", "main", "resources", "data")
WG = os.path.join(DATA, "frostbound", "worldgen")
NS = "frostbound"

FEATURES: dict[str, dict] = {}
PLACED: dict[str, dict] = {}


def w(path: str, obj: object) -> None:
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2)
        f.write("\n")


def fb(name: str) -> str:
    return f"{NS}:{name}"


# --------------------------------------------------------------------------- small builders
def st(block: str, **props: str) -> dict:
    return {"id": block, "properties": props} if props else {"id": block}


def weighted(*pairs) -> dict:
    return {"type": "minecraft:weighted", "entries": [
        {"data": s if isinstance(s, dict) else {"id": s}, "weight": wt} for s, wt in pairs]}


def uni(lo: int, hi: int) -> dict:
    return {"type": "minecraft:uniform", "min_inclusive": lo, "max_inclusive": hi}


def trap(n: int) -> dict:
    return {"type": "minecraft:trapezoid", "min": -n, "max": n, "plateau": 0}


def count(n) -> dict:
    return {"type": "minecraft:count", "count": n}


def wcount(*pairs) -> dict:
    return count({"type": "minecraft:weighted_list", "distribution": [{"data": d, "weight": wt} for d, wt in pairs]})


def groves(open_land: int, in_grove: int) -> dict:
    """A count that changes over some hundred blocks, so that a thing grows in groves with clearings between them."""
    return {"type": "minecraft:noise_threshold_count", "noise_level": 0.2, "below_noise": open_land, "above_noise": in_grove}


def rarity(n: int) -> dict:
    return {"type": "minecraft:rarity_filter", "chance": n}


SQUARE = {"type": "minecraft:in_square"}
BIOME = {"type": "minecraft:biome"}
DRY = {"type": "minecraft:surface_water_depth_filter", "max_water_depth": 0}
AIR = {"type": "minecraft:matching_block_tag", "tag": "minecraft:air"}
ON_FROST_GROUND = {"type": "minecraft:matching_block_tag", "tag": fb("supports_frost_plants"), "offset": [0, -1, 0]}
# Trees keep to the ground and leave the tops of the giant candy canes alone
OFF_THE_SWEETS = {"type": "minecraft:not", "predicate": {
    "type": "minecraft:matching_blocks", "blocks": [fb("candy_cane_block"), fb("red_candy_block"), fb("white_candy_block")],
    "offset": [0, -1, 0]}}
ON_SOLID = {"type": "minecraft:solid", "offset": [0, -1, 0]}


def hmap(kind: str) -> dict:
    return {"type": "minecraft:heightmap", "heightmap": kind}


def filt(pred: dict) -> dict:
    return {"type": "minecraft:block_predicate_filter", "predicate": pred}


def all_of(*preds) -> dict:
    return {"type": "minecraft:all_of", "predicates": list(preds)}


def survives(state: str) -> dict:
    return {"type": "minecraft:would_survive", "state": state}


def yoff(dy: int) -> dict:
    return {"type": "minecraft:offset", "x": 0, "y": dy, "z": 0}


def height_range(lo: int, hi: int) -> dict:
    return {"type": "minecraft:height_range",
            "height": {"type": "minecraft:uniform", "min_inclusive": {"absolute": lo}, "max_inclusive": {"absolute": hi}}}


def scan(direction: str, steps: int = 12) -> dict:
    return {"type": "minecraft:environment_scan", "direction_of_search": direction, "max_steps": steps,
            "allowed_search_condition": AIR, "target_condition": {"type": "minecraft:solid"}}


CAVERN_Y = height_range(-45, 25)


def feature(name: str, cfg: dict) -> str:
    FEATURES[name] = cfg
    return fb(name)


def placed(name: str, feat: str, placement: list[dict]) -> str:
    PLACED[name] = {"feature": feat, "placement": placement}
    return fb(name)


def patch(name: str, feat: str, tries: int, spread: int, patches=None, pred: dict | None = None,
          rare: int | None = None, heightmap: str = "WORLD_SURFACE_WG") -> str:
    """Vanilla-style random patch: optional rarity/patch count, then `tries` offsets around one spot."""
    pl: list[dict] = []
    if rare:
        pl.append(rarity(rare))
    if patches is not None:
        pl.append(patches if isinstance(patches, dict) else count(patches))
    pl += [SQUARE, hmap(heightmap), BIOME, count(tries),
           {"type": "minecraft:offset", "x": trap(spread), "y": trap(2), "z": trap(spread)},
           filt(pred or all_of(AIR, ON_FROST_GROUND))]
    return placed(name, feat, pl)


def surface(name: str, feat: str, freq: dict, extra: list[dict] | None = None, heightmap: str = "WORLD_SURFACE_WG") -> str:
    return placed(name, feat, [freq, SQUARE, hmap(heightmap), BIOME] + (extra or []))


def tree_placed(name: str, feat: str, freq: dict) -> str:
    return placed(name, feat, [freq, SQUARE, DRY, hmap("OCEAN_FLOOR"), BIOME, filt(all_of(AIR, ON_FROST_GROUND, OFF_THE_SWEETS))])


KEEP_GROUND = {"type": "minecraft:rule_based", "rules": []}
SPRUCE_LEAVES = st("minecraft:spruce_leaves", distance="7", persistent="false", waterlogged="false")
SPRUCE_LOG = st("minecraft:spruce_log", axis="y")


def tree(trunk: dict, trunk_placer: dict, foliage: dict, foliage_placer: dict, decorators=None, size=None) -> dict:
    return {"type": "minecraft:tree", "below_trunk_provider": KEEP_GROUND, "decorators": decorators or [],
            "foliage_placer": foliage_placer, "foliage_provider": foliage, "ignore_vines": True,
            "minimum_size": size or {"type": "minecraft:two_layers_feature_size", "limit": 2, "upper_size": 2},
            "trunk_placer": trunk_placer, "trunk_provider": trunk}


def straight(base: int, a: int, b: int) -> dict:
    return {"type": "minecraft:straight_trunk_placer", "base_height": base, "height_rand_a": a, "height_rand_b": b}


def giant(base: int, a: int, b: int) -> dict:
    return {"type": "minecraft:giant_trunk_placer", "base_height": base, "height_rand_a": a, "height_rand_b": b}


def spruce_foliage(r=(2, 3), off=(0, 1), th=(1, 2)) -> dict:
    return {"type": "minecraft:spruce_foliage_placer", "radius": uni(*r), "offset": uni(*off), "trunk_height": uni(*th)}


def mega_pine_foliage(lo: int, hi: int) -> dict:
    return {"type": "minecraft:mega_pine_foliage_placer", "crown_height": uni(lo, hi), "offset": 0, "radius": 0}


def hang_from_leaves(block: dict, prob: float, empty: int = 2) -> dict:
    return {"type": "minecraft:attached_to_leaves", "block_provider": block, "directions": ["down"],
            "exclusion_radius_xz": 1, "exclusion_radius_y": 0, "probability": prob, "required_empty_blocks": empty}


HANGING_LANTERN = st("minecraft:lantern", hanging="true", waterlogged="false")


# --------------------------------------------------------------------------- Astra NBT set-pieces
def load_templates() -> dict[str, dict]:
    out: dict[str, dict] = {}
    for group in ("toybox_candy", "ornament_canopy_caverns"):
        path = os.path.join(ROOT, "tools", "spatial_blueprints", group, "manifest.json")
        if not os.path.exists(path):
            continue
        with open(path, encoding="utf-8") as f:
            m = json.load(f)
        for t in (m if isinstance(m, list) else m.get("templates", [])):
            out[t["id"].split("/", 1)[1]] = t
    return out


TEMPLATES = load_templates()


def template_feature(name: str, entries: list[tuple[str, int]]) -> str:
    """entries: (template short name, weight). Template ids are frostbound:<group>/<name>."""
    return feature(name, {"type": "minecraft:template", "templates": [
        {"data": {"id": TEMPLATES[n]["id"]}, "weight": wt} for n, wt in entries]})


def template_surface(name: str, entries: list[tuple[str, int]], freq: dict, level: tuple[int, int] | None = None) -> str | None:
    if not all(n in TEMPLATES for n, _ in entries):
        return None
    offsets = {TEMPLATES[n]["ground_offset"] for n, _ in entries}
    assert len(offsets) == 1, f"{name}: mixed ground offsets {offsets}"
    feat = template_feature(name, entries)
    even = [{"type": f"{NS}:level_ground", "radius": level[0], "most": level[1]}] if level else []
    return placed(name, feat, [freq, SQUARE, DRY, hmap("OCEAN_FLOOR_WG"), *even, yoff(-offsets.pop()), BIOME])


def template_cave(name: str, short: str, freq: dict) -> str | None:
    if short not in TEMPLATES:
        return None
    t = TEMPLATES[short]
    feat = template_feature(name, [(short, 1)])
    if t["placement"] == "cave_ceiling":
        dy = -(t["size"][1] - t["ceiling_offset"])
        return placed(name, feat, [freq, SQUARE, CAVERN_Y, scan("up"), yoff(dy), BIOME])
    return placed(name, feat, [freq, SQUARE, CAVERN_Y, scan("down"), yoff(1 - t["ground_offset"]), BIOME])


# =========================================================================== features
def build_features() -> dict[str, list[str | None]]:
    """Returns biome -> list of placed features (any step); steps are resolved via MASTER."""
    P: dict[str, list[str | None]] = {b: [] for b in BIOME_DEFS}

    # ---- shared clutter -------------------------------------------------------------------
    frosted_fern = feature("frosted_fern", {"type": "minecraft:simple_block", "to_place": st(fb("frosted_fern"))})
    poinsettia = feature("frost_poinsettia", {"type": "minecraft:simple_block", "to_place": st(fb("frost_poinsettia"))})
    gifts = feature("scattered_gifts", {"type": "minecraft:simple_block", "to_place": weighted(
        (fb("red_gift_block"), 40), (fb("green_gift_block"), 30), (fb("blue_gift_block"), 20), (fb("gold_gift_block"), 6))})
    gift_pred = all_of(AIR, ON_SOLID)
    rare_gift = placed("rare_gift", gifts, [rarity(10), SQUARE, hmap("MOTION_BLOCKING_NO_LEAVES"), BIOME, filt(gift_pred)])
    fern_sparse = patch("frosted_fern_sparse", frosted_fern, 10, 5, rare=3)

    # ---- 1. Candy Cane & Gingerbread Canyon --------------------------------------------------
    pepper_trees = feature("peppermint_trees", {"type": f"{NS}:peppermint_tree", "great_chance": 0.3})
    candy_clutter = feature("candy_clutter", {"type": "minecraft:simple_block", "to_place": weighted(
        (fb("candy_cane_sprout"), 5), (fb("peppermint_toadstool"), 3), (fb("frosted_fern"), 3))})
    lollipops = feature("lollipops", {"type": f"{NS}:lollipop", "stick_height": uni(1, 7), "size": trap(3) | {"min": 1, "max": 3, "plateau": 1}, "glow": 0.4})
    giant_lollipops = feature("giant_lollipops", {"type": f"{NS}:lollipop", "stick_height": uni(7, 14), "size": uni(4, 6), "glow": 0.4})
    small_lollipops = feature("small_lollipops", {"type": "minecraft:simple_block", "to_place": weighted(
        *((st(fb(f"small_{c}_lollipop"), lit=lit), wt) for c in ("red", "orange", "yellow", "green", "blue", "purple", "pink")
          for lit, wt in (("false", 3), ("true", 2))))})
    icing_trim = feature("icing_trim", {"type": f"{NS}:cliff_trim", "topping": st(fb("white_icing_block")), "drip": st(fb("icing_drip")),
                                        "cliff_height": 4, "longest_tongue": 3, "cover": 0.72})
    snow_trim = feature("snow_trim", {"type": f"{NS}:cliff_trim", "topping": st("minecraft:snow_block"),
                                      "cliff_height": 5, "longest_tongue": 0, "cover": 0.45})
    candy_span = feature("candy_cane_span", {"type": f"{NS}:canyon_span", "main": st(fb("red_candy_block")), "stripe": st(fb("white_candy_block")),
                                             "striped": True, "radius": 1.6, "rise": 0.16, "floor_below": 72})
    syrup_disk = feature("cherry_syrup_pool", {"type": "minecraft:disk", "half_height": 1, "radius": uni(3, 6),
                                               "state_provider": {"type": "minecraft:rule_based",
                                                                  "fallback": st(fb("cherry_syrup_ice")), "rules": []},
                                               "target": {"type": "minecraft:matching_blocks",
                                                          "blocks": [fb("icing_snow"), fb("gingerbread_stone")]}})
    candy_arch_java = feature("candy_cane_arch", {"type": f"{NS}:candy_cane_arch", "span": uni(10, 22), "tube_radius": 1.4,
                                                  "red": st(fb("red_candy_block")), "white": st(fb("white_candy_block"))})
    P["candy_cane_canyon"] += [
        surface("candy_cane_spans", candy_span, rarity(3)),
        placed("canyon_icing_trim", icing_trim, [hmap("WORLD_SURFACE_WG"), BIOME]),
        template_surface("candy_cane_arches", [("candy_cane_arch_14", 3), ("candy_cane_arch_22", 2), ("candy_cane_arch_30", 1)],
                         rarity(18)),
        surface("candy_cane_arch_small", candy_arch_java, rarity(24)),
        template_surface("towering_peppermint_pines", [("peppermint_pine_16", 3), ("peppermint_pine_22", 2), ("peppermint_pine_28", 1)],
                         rarity(6)),
        surface("giant_lollipops", giant_lollipops, rarity(2), [filt(ON_FROST_GROUND)]),
        surface("lollipops", lollipops, groves(4, 1), [filt(ON_FROST_GROUND)]),
        tree_placed("peppermint_trees", pepper_trees, groves(1, 4)),          # the lollipops leave the groves to them
        patch("candy_clutter", candy_clutter, 40, 7, patches=2),
        patch("small_lollipops", small_lollipops, 22, 7, patches=2),
        placed("cherry_syrup_pools", syrup_disk, [rarity(4), SQUARE, hmap("WORLD_SURFACE_WG"), yoff(-1), BIOME]),
        rare_gift,
    ]

    # ---- 2. Shattered Ornament Peaks ---------------------------------------------------------
    crystals = [fb(f"{c}_solstice_crystal_block") for c in ("ruby", "emerald", "ice", "gold")]
    clusters = [fb(f"{c}_crystal_cluster") for c in ("ruby", "emerald", "ice", "gold")]
    small_spires = feature("small_crystal_spires", {"type": f"{NS}:crystal_spire", "crystals": crystals, "clusters": clusters,
                                                    "height": uni(3, 7), "base_radius": 2.6, "peaks": 3})
    tall_spires = feature("tall_crystal_spires", {"type": f"{NS}:crystal_spire", "crystals": crystals, "clusters": clusters,
                                                  "height": uni(10, 17), "base_radius": 5.4, "peaks": 4})
    bauble = lambda size, lo, hi: feature(f"ornament_bauble_{size}", {"type": f"{NS}:ornament_bauble", "radius": uni(lo, hi)})  # noqa: E731
    berry = feature("crystal_berry_bush", {"type": "minecraft:simple_block", "to_place": st(fb("crystal_berry_bush"))})
    gold_ice = feature("gold_veined_ice_ledge", {"type": "minecraft:disk", "half_height": 2, "radius": uni(2, 5),
                                                 "state_provider": {"type": "minecraft:rule_based",
                                                                    "fallback": st(fb("gold_veined_ice")),
                                                                    "rules": []},
                                                 "target": {"type": "minecraft:matching_blocks",
                                                            "blocks": ["minecraft:snow_block", "minecraft:packed_ice",
                                                                       "minecraft:stone"]}})
    P["shattered_ornament_peaks"] += [
        surface("ornament_baubles_giant", bauble("giant", 8, 10), rarity(22), [{"type": f"{NS}:level_ground", "radius": 7, "most": 7}]),
        surface("ornament_baubles", bauble("large", 4, 7), rarity(7)),
        surface("ornament_baubles_small", bauble("small", 2, 3), rarity(3)),
        surface("crystal_spires_tall", tall_spires, rarity(3)),
        surface("small_crystal_spires", small_spires, wcount((0, 2), (1, 2), (2, 1))),
        placed("gold_veined_ice_ledges", gold_ice, [count(2), SQUARE, hmap("WORLD_SURFACE_WG"), yoff(-1), BIOME]),
        patch("crystal_berry_bushes", berry, 24, 6, rare=2),
        rare_gift,
    ]

    # ---- 3. Gingerbread & Hot Cocoa Canyon ---------------------------------------------------
    gumdrops = []
    for c in ("red", "lime", "purple", "yellow"):
        ore = feature(f"gumdrop_{c}", {"type": "minecraft:ore", "discard_chance_on_air_exposure": 0.0, "size": 9, "targets": [
            {"state": st(fb(f"{c}_gumdrop_block")),
             "target": {"predicate_type": "minecraft:block_match", "block": fb("gingerbread_stone")}}]})
        gumdrops.append(placed(f"gumdrop_{c}_crystals", ore, [count(2), SQUARE, height_range(50, 140), BIOME]))
    cocoa = feature("hot_cocoa_spring", {"type": f"{NS}:cocoa_spring", "radius": uni(3, 6)})
    ruin = feature("chocolate_ruin", {"type": f"{NS}:chocolate_ruin"})
    gum = weighted(*((fb(f"{c}_gumdrop_block"), 1) for c in ("red", "lime", "purple", "yellow")))
    wall_gems = feature("gumdrop_walls", {"type": f"{NS}:wall_gems", "gems": gum})
    giant_gumdrops = feature("giant_gumdrops", {"type": f"{NS}:gumdrop", "gum": gum, "size": uni(1, 3)})
    snowy_trees = feature("snowy_spruces", {"type": "minecraft:random_selector", "default": "minecraft:spruce_checked",
                                              "features": [{"chance": 0.4, "feature": "minecraft:pine_checked"}]})
    P["gingerbread_canyon"] += gumdrops + [
        surface("hot_cocoa_springs", cocoa, rarity(3)),
        surface("chocolate_ruins", ruin, rarity(5)),
        placed("wall_gumdrops", wall_gems, [count(6), SQUARE, hmap("WORLD_SURFACE_WG"), BIOME]),
        surface("giant_gumdrops", giant_gumdrops, rarity(2), [filt(ON_FROST_GROUND)]),
        placed("gingerbread_icing_trim", icing_trim, [hmap("WORLD_SURFACE_WG"), BIOME]),
        tree_placed("gingerbread_spruces", snowy_trees, wcount((0, 1), (1, 3), (3, 2))),
        patch("gingerbread_clutter", candy_clutter, 30, 7, patches=1),
        rare_gift,
    ]

    # ---- 4. Clockwork Frostwood Gorge ---------------------------------------------------------
    fairy_leaves = weighted((SPRUCE_LEAVES, 3), (fb("fairy_light_spruce_leaves"), 2))
    fairy_pine = feature("fairy_light_pine", tree(
        SPRUCE_LOG, straight(6, 4, 0), fairy_leaves,
        {"type": "minecraft:pine_foliage_placer", "height": uni(3, 4), "offset": 1, "radius": 1}))
    fairy_spruce = feature("fairy_light_spruce", tree(SPRUCE_LOG, straight(7, 3, 2), fairy_leaves, spruce_foliage()))
    fairy_trees = feature("fairy_light_trees", {"type": "minecraft:random_selector",
                                                "default": placed("fairy_light_spruce_checked", fairy_spruce, []),
                                                "features": [{"chance": 0.4, "feature": placed("fairy_light_pine_checked",
                                                                                               fairy_pine, [])}]})
    gear = feature("giant_clockwork_gear", {"type": f"{NS}:giant_gear", "radius": uni(4, 10),
                                            "rim": weighted((fb("brass_block"), 3), ("minecraft:cut_copper", 2), ("minecraft:exposed_copper", 3),
                                                            ("minecraft:weathered_copper", 2), ("minecraft:oxidized_copper", 1)),
                                            "hub": st(fb("brass_block"))})
    wall_gear = feature("cliff_clockwork_gear", FEATURES["giant_clockwork_gear"] | {"radius": uni(5, 11), "on_walls": True})
    pendulum = feature("clockwork_pendulum", {"type": f"{NS}:pendulum"})
    ice_span = feature("ice_span", {"type": f"{NS}:canyon_span", "main": st("minecraft:packed_ice"), "stripe": st("minecraft:blue_ice"),
                                    "striped": False, "radius": 2.2, "rise": 0.3, "floor_below": 82})
    pipes = feature("clockwork_steam_pipes", {"type": f"{NS}:clockwork_pipes"})
    P["clockwork_frostwood_gorge"] += [
        surface("giant_clockwork_gears", gear, rarity(12)),
        surface("giant_clockwork_gears_on_cliffs", wall_gear, count(1)),
        surface("clockwork_pendulums", pendulum, rarity(3)),
        surface("clockwork_steam_pipes", pipes, wcount((1, 2), (2, 1))),
        surface("gorge_ice_spans", ice_span, rarity(14)),
        placed("gorge_snow_trim", snow_trim, [hmap("WORLD_SURFACE_WG"), BIOME]),
        tree_placed("gorge_fairy_light_trees", fairy_trees, wcount((3, 3), (5, 3), (7, 1))),
        fern_sparse, rare_gift,
    ]

    # ---- 5. Starlight Tinsel Canopy -----------------------------------------------------------
    canopy_leaves = weighted((SPRUCE_LEAVES, 8), (fb("fairy_light_spruce_leaves"), 1))
    lantern_fruit = st(fb("starlight_lantern_fruit"))
    mega_tinsel = feature("tinsel_mega_spruce", tree(
        SPRUCE_LOG, giant(18, 6, 10), canopy_leaves, mega_pine_foliage(14, 20),
        [hang_from_leaves(lantern_fruit, 0.05), {"type": "minecraft:alter_ground", "provider": "minecraft:podzol_beneath_tree"}],
        {"type": "minecraft:two_layers_feature_size", "lower_size": 1, "upper_size": 2}))
    tall_tinsel = feature("tinsel_spruce", tree(SPRUCE_LOG, straight(11, 4, 3), canopy_leaves, spruce_foliage((2, 4), (0, 2), (2, 4)),
                                                [hang_from_leaves(lantern_fruit, 0.04)]))
    canopy_trees = feature("canopy_trees", {"type": "minecraft:random_selector",
                                            "default": placed("tinsel_spruce_checked", tall_tinsel, []),
                                            "features": [{"chance": 0.55, "feature": placed("tinsel_mega_spruce_checked",
                                                                                            mega_tinsel, [])}]})
    gold_tinsel = feature("gold_tinsel_strands", {"type": f"{NS}:hanging_decor", "block": st(fb("gold_tinsel_vine")),
                                                  "length": uni(3, 9), "tries": 40, "radius": 7, "chain": False, "leaves_only": True})
    silver_tinsel = feature("silver_tinsel_strands", {"type": f"{NS}:hanging_decor", "block": st(fb("silver_tinsel_vine")),
                                                      "length": uni(3, 9), "tries": 32, "radius": 7, "chain": False,
                                                      "leaves_only": True})
    fruit = feature("starlight_lantern_fruits", {"type": f"{NS}:hanging_decor", "block": lantern_fruit, "length": uni(1, 1),
                                                 "tries": 20, "radius": 7, "chain": False, "leaves_only": True})
    fallen = feature("snowy_fallen_spruce", {"type": "minecraft:fallen_tree", "log_length": uni(6, 10), "stump_decorators": [],
                                             "trunk_provider": SPRUCE_LOG, "log_decorators": [
                                                 {"type": "minecraft:attached_to_logs", "directions": ["up"], "probability": 0.35,
                                                  "block_provider": weighted(("minecraft:moss_carpet", 3),
                                                                             (st("minecraft:snow", layers="2"), 2))}]})
    P["starlight_tinsel_canopy"] += [
        template_surface("colossal_tinsel_trees", [("tinsel_spire", 3), ("tinsel_parasol", 2), ("tinsel_cascade", 2)], rarity(2)),
        tree_placed("canopy_trees", canopy_trees, wcount((6, 4), (8, 3), (10, 1))),
        tree_placed("canopy_fallen_logs", fallen, rarity(3)),
        surface("gold_tinsel_strands", gold_tinsel, count(3)),
        surface("silver_tinsel_strands", silver_tinsel, count(2)),
        surface("starlight_lantern_fruits", fruit, count(2)),
        patch("canopy_poinsettias", poinsettia, 32, 6, patches=2),
        rare_gift,
    ]

    # ---- 6. Midnight Astral Snowfield ---------------------------------------------------------
    crater = feature("crystal_meteor_crater", {"type": f"{NS}:meteor_crater", "radius": uni(8, 14)})
    lanterns = feature("floating_star_lanterns", {"type": f"{NS}:floating_lanterns", "lantern": st(fb("star_lantern")),
                                                  "count": uni(2, 5), "radius": 7})
    obelisk = feature("runic_frost_obelisk", {"type": f"{NS}:runic_obelisk"})
    P["midnight_astral_snowfield"] += [
        surface("crystal_meteor_craters", crater, rarity(9)),
        surface("runic_frost_obelisks", obelisk, rarity(12)),
        surface("floating_star_lanterns", lanterns, rarity(2)),
        fern_sparse, rare_gift,
    ]

    # ---- 7. Frozen Toybox Valley ---------------------------------------------------------------
    toy_block = feature("giant_toy_block", {"type": f"{NS}:giant_toy_block"})
    railway = feature("frozen_toy_railway", {"type": f"{NS}:toy_railway"})
    nutcracker_fallback = feature("nutcracker_statue", {"type": f"{NS}:nutcracker_statue"})
    nutcrackers = template_surface("fallen_nutcracker_colossi", [("nutcracker_leaning", 3), ("nutcracker_toppled", 2),
                                                                 ("nutcracker_sunken", 2)], rarity(26), level=(9, 4))
    P["frozen_toybox_valley"] += [
        nutcrackers or surface("fallen_nutcracker_statues", nutcracker_fallback, rarity(28)),
        template_surface("toybox_railway_wrecks", [("toybox_tunnel", 3), ("toybox_derailment", 2)], rarity(4), level=(10, 4)),
        surface("giant_toy_blocks", toy_block, rarity(2)),
        surface("frozen_toy_railways", railway, rarity(5)),
        tree_placed("toybox_spruces", snowy_trees, wcount((0, 3), (2, 4), (4, 2))),
        fern_sparse, rare_gift,
    ]

    # ---- 8. Gift Tundra ------------------------------------------------------------------------
    ornament_leaves = weighted((SPRUCE_LEAVES, 5), (fb("ornament_spruce_leaves"), 2))
    ornament_spruce = feature("ornament_spruce", tree(SPRUCE_LOG, straight(6, 3, 1), ornament_leaves, spruce_foliage()))
    holly = feature("holly_thicket", tree(SPRUCE_LOG, straight(1, 0, 0), st(fb("holly_bush")),
                                          {"type": "minecraft:bush_foliage_placer", "height": 2, "offset": 1, "radius": 2},
                                          size={"type": "minecraft:two_layers_feature_size", "limit": 0, "upper_size": 0}))
    arch = feature("lantern_arch", {"type": f"{NS}:lantern_arch"})
    P["gift_tundra"] += [
        surface("lantern_arches", arch, rarity(5)),
        tree_placed("tundra_ornament_spruces", ornament_spruce, wcount((0, 6), (1, 3), (2, 1))),
        tree_placed("holly_thickets", holly, rarity(5)),
        patch("tundra_holly_bushes", feature("holly_bush", {"type": "minecraft:simple_block", "to_place": st(fb("holly_bush"))}), 7, 6, rare=2),
        placed("tundra_gifts", gifts, [wcount((1, 3), (2, 2), (3, 1)), SQUARE, hmap("MOTION_BLOCKING_NO_LEAVES"), BIOME,
                                       filt(gift_pred)]),
        patch("tundra_gift_piles", gifts, 14, 7, rare=2),
        patch("tundra_poinsettias", poinsettia, 20, 5, rare=3),
        fern_sparse,
    ]

    # ---- 9. Aurora Glacier --------------------------------------------------------------------
    blue_spike = feature("blue_ice_spike", {"type": "minecraft:spike", "state": "minecraft:blue_ice",
                                            "can_place_on": {"type": "minecraft:matching_blocks",
                                                             "blocks": ["minecraft:snow_block", "minecraft:packed_ice"]},
                                            "can_replace": {"type": "minecraft:matching_block_tag",
                                                            "tag": "minecraft:ice_spike_replaceable"}})
    waymarker = feature("ice_lantern_waymarker", {"type": f"{NS}:ice_waymarker"})
    bridge = feature("natural_ice_bridge", {"type": f"{NS}:ice_bridge"})
    P["aurora_glacier"] += [
        surface("glacier_ice_spikes", "minecraft:ice_spike", count(3), heightmap="MOTION_BLOCKING"),
        surface("glacier_blue_ice_spikes", blue_spike, rarity(2), heightmap="MOTION_BLOCKING"),
        placed("glacier_crevasses", "minecraft:ice_crevasse", [
            count(10), SQUARE, {"type": "minecraft:height_range", "height": {
                "type": "minecraft:uniform", "min_inclusive": {"above_bottom": 24}, "max_inclusive": {"below_top": 64}}},
            {"type": "minecraft:environment_scan", "allowed_search_condition": AIR, "direction_of_search": "down",
             "max_steps": 8, "target_condition": {"type": "minecraft:matching_block_tag",
                                                  "tag": "minecraft:ice_crevasse_replaceables"}}, BIOME]),
        surface("ice_lantern_waymarkers", waymarker, rarity(6)),
        surface("natural_ice_bridges", bridge, rarity(7)),
        surface("glacier_ice_spans", ice_span, rarity(3)),
        placed("glacier_snow_trim", snow_trim, [hmap("WORLD_SURFACE_WG"), BIOME]),
    ]

    # ---- 10. Frosted Pine Valley --------------------------------------------------------------
    decorate = feature("fairy_light_garland", {"type": f"{NS}:leaf_decorator", "targets": "minecraft:spruce_leaves",
                                               "replacement": st(fb("fairy_light_spruce_leaves")), "chance": 0.08,
                                               "radius": 8, "height": 20})
    P["frosted_pine_valley"] += [
        tree_placed("valley_fairy_light_trees", fairy_trees, wcount((1, 4), (2, 3), (3, 1))),
        tree_placed("valley_ornament_spruces", ornament_spruce, wcount((0, 4), (1, 2))),
        surface("valley_fairy_light_garlands", decorate, count(2)),
        patch("valley_frosted_ferns", frosted_fern, 24, 6, patches=1),
        rare_gift,
    ]

    # ---- 11. Solstice Crystal Caverns (underground) -------------------------------------------
    floor_spires = feature("cavern_crystal_spires", {"type": f"{NS}:crystal_spire", "crystals": crystals, "clusters": clusters,
                                                     "height": uni(4, 9), "base_radius": 3.0, "peaks": 3})
    hanging_spires = feature("cavern_crystal_stalactites", {"type": f"{NS}:crystal_spire", "crystals": crystals,
                                                            "clusters": clusters, "height": uni(2, 6), "base_radius": 1.8,
                                                            "hanging": True, "peaks": 3})
    moss_veg = feature("aurora_moss_vegetation", {"type": "minecraft:simple_block", "to_place": weighted(
        (fb("aurora_moss_carpet"), 24), (fb("crystal_berry_bush"), 4),
        *[(st(c, facing="up", waterlogged="false"), 1) for c in clusters])})
    moss_patch = feature("aurora_moss_patch", {
        "type": "minecraft:vegetation_patch", "depth": 1, "extra_bottom_block_chance": 0.0, "extra_edge_column_chance": 0.3,
        "ground_state": st(fb("aurora_moss_block")), "replaceable": "#minecraft:moss_replaceable", "surface": "floor",
        "vegetation_chance": 0.55, "vegetation_feature": {"feature": moss_veg, "placement": []}, "vertical_range": 5,
        "xz_radius": uni(4, 7)})
    ceiling_clusters = feature("cavern_ceiling_clusters", {"type": "minecraft:simple_block", "to_place": weighted(
        *[(st(c, facing="down", waterlogged="false"), 1) for c in clusters])})
    mirror_river = feature("mirror_ice_floe", {"type": "minecraft:disk", "half_height": 1, "radius": uni(3, 7),
                                               "state_provider": {"type": "minecraft:rule_based", "rules": [],
                                                                  "fallback": st(fb("mirror_ice"))},
                                               "target": {"type": "minecraft:matching_block_tag",
                                                          "tag": "minecraft:base_stone_overworld"}})
    cave_river = feature("frozen_cave_river", {"type": f"{NS}:frozen_cave_river", "course": f"{NS}:cave_river",
                                               "river": 3.6, "hall": 13, "height": 15, "bottom": -33, "top": 3})
    P["solstice_crystal_caverns"] += [
        placed("cavern_frozen_river", cave_river, []),
        template_cave("crystal_chandelier_frost", "chandelier_frost", rarity(3)),
        template_cave("crystal_chandelier_rose", "chandelier_rose", rarity(4)),
        template_cave("crystal_chandelier_aurora", "chandelier_aurora", rarity(6)),
        template_cave("cavern_moss_cascade", "moss_cascade", rarity(5)),
        template_cave("cavern_moss_arc", "moss_arc", rarity(6)),
        placed("cavern_mirror_ice_floes", mirror_river, [count(3), SQUARE, CAVERN_Y, scan("down"), BIOME]),
        placed("cavern_aurora_moss", moss_patch, [count(26), SQUARE, CAVERN_Y, scan("down"), yoff(1), BIOME]),
        placed("cavern_crystal_spires", floor_spires, [count(9), SQUARE, CAVERN_Y, scan("down"), BIOME]),
        placed("cavern_crystal_stalactites", hanging_spires, [count(10), SQUARE, CAVERN_Y, scan("up"), BIOME]),
        placed("cavern_ceiling_clusters", ceiling_clusters,
               [count(100), SQUARE, CAVERN_Y, scan("up"), yoff(-1), BIOME, filt(AIR)]),
    ]
    tales.features(sys.modules[__name__], P)
    sweets.features(sys.modules[__name__], P)
    keep_clear()
    return P


# =========================================================================== biomes
VANILLA_STEPS = {
    1: ["minecraft:lake_lava_underground", "minecraft:lake_lava_surface"],
    2: ["minecraft:amethyst_geode"],
    3: ["minecraft:monster_room", "minecraft:monster_room_deep"],
    6: ["minecraft:ore_dirt", "minecraft:ore_gravel", "minecraft:ore_granite_upper", "minecraft:ore_granite_lower",
        "minecraft:ore_diorite_upper", "minecraft:ore_diorite_lower", "minecraft:ore_andesite_upper",
        "minecraft:ore_andesite_lower", "minecraft:ore_tuff", "minecraft:ore_coal_upper", "minecraft:ore_coal_lower",
        "minecraft:ore_iron_upper", "minecraft:ore_iron_middle", "minecraft:ore_iron_small", "minecraft:ore_gold",
        "minecraft:ore_gold_lower", "minecraft:ore_redstone", "minecraft:ore_redstone_lower", "minecraft:ore_diamond",
        "minecraft:ore_diamond_medium", "minecraft:ore_diamond_large", "minecraft:ore_diamond_buried",
        "minecraft:ore_lapis", "minecraft:ore_lapis_buried", "minecraft:ore_copper", "minecraft:underwater_magma",
        "minecraft:disk_sand", "minecraft:disk_clay", "minecraft:disk_gravel"],
    8: ["minecraft:spring_water", "minecraft:spring_lava"],
    9: ["minecraft:glow_lichen"],
}

# Not in the crystal caverns, whose walls are dark.
PALE_BLOBS = tuple(f"minecraft:ore_{b}" for b in ("dirt", "gravel", "granite", "diorite", "andesite"))

# Step for each custom placed feature family (by name prefix match); everything else -> vegetal (9).
STEP_OF = {
    "gumdrop_": 6,
    "cavern_": 7, "crystal_chandelier_": 7,
    "candy_cane_arches": 4, "towering_peppermint_pines": 4, "ornament_baubles": 4, "crystal_spires_tall": 4,
    "colossal_tinsel_trees": 4, "fallen_nutcracker": 4, "toybox_railway_wrecks": 4,
    "crystal_meteor_craters": 2, "hot_cocoa_springs": 2, "cherry_syrup_pools": 2, "gold_veined_ice_ledges": 2,
    "glacier_crevasses": 2, "glacier_ice_spikes": 2, "glacier_blue_ice_spikes": 2,
    "chocolate_ruins": 4, "giant_toy_blocks": 4, "frozen_toy_railways": 4, "giant_clockwork_gears": 4,
    "runic_frost_obelisks": 4, "lantern_arches": 4, "ice_lantern_waymarkers": 4, "natural_ice_bridges": 4,
    "clockwork_steam_pipes": 4, "clockwork_pendulums": 4, "candy_cane_spans": 4, "gorge_ice_spans": 4, "glacier_ice_spans": 4, "wall_gumdrops": 4,
    "canyon_icing_trim": 4, "gingerbread_icing_trim": 4, "gorge_snow_trim": 4, "glacier_snow_trim": 4, "giant_gumdrops": 4,
    **tales.STEP_OF,
    **sweets.STEP_OF,
}


def keep_clear() -> None:
    """Landmarks stay away from our villages and outposts (worldgen/feature/ClearOfStructuresFilter.java)."""
    for name, cfg in PLACED.items():
        if step_of(fb(name)) in (2, 4) or name in ("lollipops", "giant_lollipops", "peppermint_trees", "holly_thickets"):
            cfg["placement"].append({"type": f"{NS}:clear_of_structures"})
        elif name in ("great_silver_birches", "slender_silver_birches", "giant_bellflowers", "canopy_trees"):   # at the cathedral the frost gets them
            cfg["placement"].append({"type": f"{NS}:clear_of_structures", "cathedral": False})


def step_of(placed_id: str) -> int:
    name = placed_id.split(":", 1)[1]
    for prefix, step in STEP_OF.items():
        if name.startswith(prefix):
            return step
    return 9


def spawns(creatures: list, monsters_extra: list | None = None, underground: bool = False, gentle: bool = False) -> dict:
    def e(t, wt, lo, hi=None):
        c = lo if hi is None else {"type": "minecraft:uniform", "min_inclusive": lo, "max_inclusive": hi}
        return {"type": t, "count": c, "weight": wt}
    monsters = [e("minecraft:spider", 100, 4), e("minecraft:zombie", 95, 4), e("minecraft:zombie_villager", 5, 1),
                e("minecraft:skeleton", 20, 4), e("minecraft:creeper", 100, 4), e("minecraft:slime", 100, 4),
                e("minecraft:enderman", 10, 1, 4), e("minecraft:witch", 5, 1), e("minecraft:stray", 80, 4),
                e("minecraft:frostbite", 15, 4)] + [e(*m) for m in (monsters_extra or [])]
    cats = {"ambient": [e("minecraft:bat", 10, 8)], "monster": [] if gentle else monsters,
            "underground_water_creature": [e("minecraft:glow_squid", 10, 4, 6)]}
    if creatures:
        cats["creature"] = [e(*c) for c in creatures]
        if not underground:
            cats["creature"] = [e("minecraft:sheep", 12, 4), e("minecraft:pig", 10, 4), e("minecraft:chicken", 10, 4),
                                e("minecraft:cow", 8, 4)] + cats["creature"]
    return {"argument": {"spawn_costs": {}, "spawns_by_category": cats}, "modifier": "overlay"}


def particles(*pairs) -> dict:
    return {"argument": [{"particle": {"type": t}, "probability": p} for t, p in pairs], "modifier": "append"}


def music(sound: str) -> dict:
    """The client plays our pieces by itself (BiomeMusicController), so they are in no registry: the biome names the file. Only seen where one of our biomes is used in another world."""
    return {"default": {"max_delay": 24000, "min_delay": 12000, "sound": {"sound_id": sound}}}


RABBITS = ("minecraft:rabbit", 10, 2, 3)
FOXES = ("minecraft:fox", 8, 2, 4)
WOLVES = ("minecraft:wolf", 8, 4)
POLAR = ("minecraft:polar_bear", 1, 1, 2)
GOATS = ("minecraft:goat", 5, 1, 3)

# id: (temperature, downfall, sky, fog, water, water_fog, grass, foliage, particles, creatures, freeze)
BIOME_DEFS: dict[str, dict] = {
    "candy_cane_canyon": dict(temp=-0.1, down=0.4, sky="#a9b8ff", fog="#ffe3ec", water="#e05a7a", water_fog="#5a1426",
                              grass="#9fc5a0", foliage="#7fae86", parts=[("frostbound:drifting_snow", 0.0012)], creatures=[RABBITS]),
    "shattered_ornament_peaks": dict(temp=-0.7, down=0.9, sky="#7f9cff", fog="#dbe6ff", water="#3d57d6", water_fog="#050533",
                                     grass="#8fb2a0", foliage="#6f9a86",
                                     parts=[("frostbound:drifting_snow", 0.0028), ("minecraft:end_rod", 0.0004)], creatures=[GOATS]),
    "gingerbread_canyon": dict(temp=0.0, down=0.3, sky="#b8c6ff", fog="#f7e2c9", water="#7a4a2c", water_fog="#2a1608",
                               grass="#a8b98a", foliage="#8aa06e", parts=[("minecraft:white_ash", 0.004)], creatures=[RABBITS], freeze=False),
    "clockwork_frostwood_gorge": dict(temp=-0.3, down=0.6, sky="#8aa6d8", fog="#c9d6e6", water="#3a6fb0", water_fog="#0a2440",
                                      grass="#6f9a7a", foliage="#4f7f5e", parts=[("minecraft:white_smoke", 0.0006)], creatures=[WOLVES, FOXES]),
    "starlight_tinsel_canopy": dict(temp=-0.3, down=0.8, sky="#5f74c8", fog="#56608f", water="#2c4fa8", water_fog="#081638",
                                    grass="#5d8a62", foliage="#3f6f4c", parts=[("minecraft:firefly", 0.006)], creatures=[WOLVES, FOXES, RABBITS]),
    "midnight_astral_snowfield": dict(temp=-0.5, down=0.5, sky="#3a3f9e", fog="#4b3f8f", water="#2a2f8a", water_fog="#0a0830",
                                      grass="#6a7fb0", foliage="#5a6a9e", glow="#1f1c4a",
                                      parts=[("minecraft:end_rod", 0.0012), ("frostbound:drifting_snow", 0.0012)], creatures=[RABBITS]),
    "frozen_toybox_valley": dict(temp=-0.3, down=0.6, sky="#90a8e0", fog="#d8dfee", water="#3d6ad0", water_fog="#0b1d44",
                                 grass="#7a9e86", foliage="#5c8a6c", parts=[("frostbound:drifting_snow", 0.0016)], creatures=[RABBITS, FOXES]),
    "gift_tundra": dict(temp=-0.2, down=0.5, sky="#8fb3ff", fog="#e2ecff", water="#3d57d6", water_fog="#050533",
                        grass="#80a88c", foliage="#60906e", herds=0.3, parts=[("frostbound:drifting_snow", 0.002)], creatures=[RABBITS, FOXES, POLAR]),
    "aurora_glacier": dict(temp=-0.9, down=0.9, sky="#6f8fff", fog="#cfe6ff", water="#2a6fd6", water_fog="#04203f",
                           grass="#8fb0b0", foliage="#709a9a", glow="#122030", parts=[("frostbound:drifting_snow", 0.0045)], creatures=[POLAR, GOATS]),
    "frosted_pine_valley": dict(temp=-0.2, down=0.6, sky="#9ab8ff", fog="#e6eeff", water="#3f76e4", water_fog="#050533",
                                grass="#79a07e", foliage="#58865f", parts=[("frostbound:drifting_snow", 0.0012)], creatures=[WOLVES, RABBITS, FOXES]),
    "solstice_crystal_caverns": dict(temp=-0.4, down=0.4, sky="#1c2740", fog="#141a2c", water="#2fa8c8", water_fog="#0a3044",
                                     grass="#6fa89a", foliage="#4f8a7a", glow="#2c3654", parts=[("minecraft:glow", 0.003)], creatures=[], cave=True),
    **tales.BIOMES,
    **sweets.BIOMES,
}


def biome_json(bid: str, d: dict, feats: list[str]) -> dict:
    steps: list[list[str]] = [[] for _ in range(11)]
    for i, lst in VANILLA_STEPS.items():
        steps[i] = [f for f in lst if bid not in ("solstice_crystal_caverns", "frost_coral_caverns") or not f.startswith(PALE_BLOBS)]
        if bid == "frost_coral_caverns":                                                     # sealed off: no springs, no lakes, no rooms but its own
            steps[i] = [f for f in steps[i] if i not in (1, 2, 3, 8)]
        if bid in sweets.BIOMES:
            steps[i] = [f for f in steps[i] if f not in sweets.NOT_HERE]
    for f in feats:
        steps[step_of(f)].append(f)
    if d.get("freeze", True):
        steps[10] = ["minecraft:freeze_top_layer", *steps[10]]
    return {
        "attributes": {
            "minecraft:audio/background_music": music(f"frostbound:music.{d.get('music', bid)}"),
            "minecraft:gameplay/creature_world_gen_spawn_probability": d.get("herds", 0.07),
            "minecraft:gameplay/natural_mob_spawns": spawns(d["creatures"], d.get("monsters"), underground=d.get("cave", False), gentle=d.get("gentle", False)),
            "minecraft:visual/ambient_particles": particles(*d["parts"]),
            **({"minecraft:visual/ambient_light_color": d["glow"]} if "glow" in d else {}),      # a little colour in the dark
            "minecraft:visual/fog_color": d["fog"],
            "minecraft:visual/sky_color": d["sky"],
            "minecraft:visual/water_fog_color": d["water_fog"],
        },
        "carvers": ["minecraft:cave", "minecraft:cave_extra_underground"] + ([] if d.get("tended", False) else ["minecraft:canyon"]),
        "downfall": d["down"],
        "effects": {"water_color": d["water"], "grass_color": d["grass"], "foliage_color": d["foliage"]},
        "features": steps,
        "has_precipitation": True,
        "temperature": d["temp"],
    }


def order_features(per_biome: dict[str, list[str]]) -> dict[str, list[str]]:
    """Every biome lists its custom features in one global master order (first-seen order)."""
    master: list[str] = []
    for feats in per_biome.values():
        for f in feats:
            if f not in master:
                master.append(f)
    return {b: sorted(set(fs), key=master.index) for b, fs in per_biome.items()}


# =========================================================================== surface rule
def cond(c, then) -> dict:
    return {"type": "minecraft:condition", "if_true": c, "then_run": then}


def seq(*rules) -> dict:
    return {"type": "minecraft:sequence", "sequence": list(rules)}


def block(b: str) -> dict:
    return {"type": "minecraft:block", "result_state": b}


def biome_is(*ids: str) -> dict:
    return {"type": "minecraft:biome", "biome_is": [fb(i) for i in ids]}


def noise(n: str, lo: float, hi: float) -> dict:
    return {"type": "minecraft:noise_threshold", "noise": n, "min_threshold": lo, "max_threshold": hi}


def y_above(y: int, mult: int = 0, stone: bool = False) -> dict:
    return {"type": "minecraft:y_above", "anchor": {"absolute": y}, "surface_depth_multiplier": mult, "add_stone_depth": stone}


STEEP = {"type": "minecraft:steep"}
ON_FLOOR, UNDER_FLOOR = "minecraft:on_floor", "minecraft:under_floor"
DRY_SURF = "minecraft:not_underwater"


def layers(seed: str, filling: list[tuple[str, int, int]], creams: list[tuple[str, int]], lo: int = 60, hi: int = 250) -> dict:
    """Layer cake: thick fillings (block, thinnest, thickest) with a one-block line of cream between them."""
    rng = random.Random(seed)
    y, found = lo, []
    while y < hi:
        blk, a, b = filling[len(found) // 2 % len(filling)]
        found.append((y, blk))
        y += rng.randint(a, b)
        found.append((y, rng.choices([b for b, _ in creams], [wt for _, wt in creams])[0]))
        y += 1
    return seq(*(cond(y_above(y0), block(blk)) for y0, blk in reversed(found)))


def river(half: float, *then, below: int = 72) -> dict:
    """On the canyon floor, along the line that gen_terrain.py carved it by."""
    return cond({"type": "minecraft:not", "invert": y_above(below)}, cond(noise(fb("gorge"), -half, half), seq(*then)))


def canyon_rule() -> dict:
    """The biomes with a landscape of their own. Not tied to the preliminary surface: that one is too coarse for a deep canyon."""
    ginger, wafer, icing = fb("gingerbread_stone"), fb("wafer_block"), fb("white_icing_block")
    candy_cake = seq(cond({"type": "minecraft:not", "invert": y_above(74, 3)}, block("minecraft:stone")),
                     layers("candy", [(ginger, 5, 9), (ginger, 3, 6)], [(icing, 4), (ginger, 6), (fb("red_candy_block"), 1), (wafer, 1)]))
    ginger_cake = layers("ginger", [(ginger, 5, 10), (wafer, 2, 3), (ginger, 4, 8)], [(icing, 3), (ginger, 5), (wafer, 2)], lo=34)
    ice_cake = layers("glacier", [("minecraft:packed_ice", 4, 9), ("minecraft:snow_block", 2, 4), ("minecraft:packed_ice", 3, 7)],
                      [("minecraft:blue_ice", 5), ("minecraft:snow_block", 2)])
    ice = seq(cond(noise("minecraft:packed_ice", 0.05, 0.6), block("minecraft:blue_ice")), block("minecraft:packed_ice"))
    cellar = cond(y_above(34), cond(biome_is("gingerbread_canyon"), ginger_cake))      # caves that open in the canyon floor are baked too
    return seq(cond(y_above(60), seq(
        # Candy Cane Canyon: gingerbread cake cliffs, icing on every ledge, a cherry syrup stream at the bottom
        cond(biome_is("candy_cane_canyon"), seq(
            cond(ON_FLOOR, cond(DRY_SURF, seq(
                river(0.012, block(fb("cherry_syrup_ice"))),
                cond(STEEP, candy_cake),
                block(fb("icing_snow"))))),
            cond(UNDER_FLOOR, block(ginger)),
            candy_cake)),
        # Gingerbread & Hot Cocoa Canyon: the same cake with wafer terraces, and a wafer floor for the cocoa springs
        cond(biome_is("gingerbread_canyon"), seq(
            cond(ON_FLOOR, cond(DRY_SURF, seq(
                river(0.022, cond(noise("minecraft:surface", -0.45, 9.0), block(wafer))),
                cond(STEEP, ginger_cake),
                block(fb("icing_snow"))))),
            cond(UNDER_FLOOR, block(ginger)),
            ginger_cake)),
        # Clockwork Gorge: a frozen stream, bare stone and tuff walls with earth on top, snow on the ledges
        cond(biome_is("clockwork_frostwood_gorge"), seq(
            cond(ON_FLOOR, cond(DRY_SURF, seq(
                river(0.013, ice),
                cond(STEEP, seq(cond(noise("minecraft:calcite", -0.1, 0.1), block("minecraft:tuff")),
                                cond(noise("minecraft:surface", -0.2, 0.35), block("minecraft:coarse_dirt")), block("minecraft:stone"))),
                cond(noise("minecraft:surface", 0.0, 0.9), block("minecraft:snow_block")),
                block("minecraft:grass_block")))),
            cond(UNDER_FLOOR, block("minecraft:dirt")),
            cond(noise("minecraft:gravel", -0.12, 0.12), block("minecraft:tuff")))),
        # Aurora Glacier: a whole country of ice, layered deep down into its chasms, with a mirror of blue ice at the bottom
        cond(biome_is("aurora_glacier"), seq(
            cond(ON_FLOOR, seq(
                river(0.030, block("minecraft:blue_ice")),
                cond(STEEP, ice_cake),
                cond(noise("minecraft:packed_ice", 0.0, 0.25), block("minecraft:packed_ice")),
                cond(DRY_SURF, block("minecraft:snow_block")))),
            ice_cake)),
        *tales.deep_ground(sys.modules[__name__]),
        *sweets.deep_ground(sys.modules[__name__]),
    )), cellar)


def material_rule() -> dict:
    surface_rules = seq(
        # Shattered Ornament Peaks: snowfields, packed/gold-veined ice on cliffs
        cond(biome_is("shattered_ornament_peaks"), seq(
            cond(ON_FLOOR, seq(
                cond(STEEP, seq(cond(noise("minecraft:packed_ice", -0.2, 0.2), block(fb("gold_veined_ice"))),
                                block("minecraft:packed_ice"))),
                cond(noise("minecraft:ice", 0.0, 0.05), block(fb("gold_veined_ice"))),
                cond(DRY_SURF, block("minecraft:snow_block")))),
            cond(UNDER_FLOOR, block("minecraft:packed_ice")))),
        # Midnight Astral Snowfield: indigo snow
        cond(biome_is("midnight_astral_snowfield"), seq(
            cond(ON_FLOOR, cond(DRY_SURF, seq(                                      # fresh drifts over it: under the aurora they are what looks lavender
                cond({"type": "minecraft:not", "invert": STEEP}, cond(noise("minecraft:surface", 0.02, 0.30), block("minecraft:snow_block"))),
                block(fb("indigo_snow_block"))))),
            cond(UNDER_FLOOR, block(fb("indigo_snow_block"))),
            cond(y_above(62), cond({"type": "minecraft:stone_depth", "add_surface_depth": True, "offset": 4, "secondary_depth_range": 0,
                                    "surface_type": "floor"}, block("minecraft:packed_ice"))))),
        # Toybox crags: frozen falls down the rock
        cond(biome_is("frozen_toybox_valley"), cond(y_above(76), cond({"type": "minecraft:not", "invert": ON_FLOOR}, seq(
            cond(noise("minecraft:ice", -0.035, 0.035), block("minecraft:blue_ice")),
            cond(noise("minecraft:packed_ice", -0.06, 0.06), block("minecraft:packed_ice")))))),
        # Gift Tundra / Frosted Pine Valley / Toybox: snow drifts and powder snow over snowy grass
        cond(biome_is("gift_tundra", "frosted_pine_valley", "frozen_toybox_valley"), cond(ON_FLOOR, cond(DRY_SURF, seq(
            cond(STEEP, seq(cond(noise("minecraft:packed_ice", 0.1, 0.45), block("minecraft:packed_ice")), block("minecraft:stone"))),
            cond(noise("minecraft:powder_snow", 0.45, 0.58), block("minecraft:powder_snow")),
            cond(noise("minecraft:surface", 0.25, 0.8), block("minecraft:snow_block")))))),
        # Starlight Tinsel Canopy: podzol and moss under the giants
        cond(biome_is("starlight_tinsel_canopy"), cond(ON_FLOOR, cond(DRY_SURF, seq(
            cond(noise("minecraft:surface", 0.1, 0.6), block("minecraft:podzol")),
            cond(noise("minecraft:surface", -0.9, -0.55), block("minecraft:moss_block")))))),
        *tales.ground(sys.modules[__name__]),
        *sweets.ground(sys.modules[__name__]),
    )
    below_30 = {"type": "minecraft:not", "invert": y_above(30)}
    cavern = cond(biome_is("solstice_crystal_caverns"), cond(y_above(-54), cond(below_30, seq(
        cond(ON_FLOOR, seq(cond(noise("minecraft:calcite", -0.15, 0.15), block("minecraft:calcite")),
                           cond(noise("minecraft:packed_ice", 0.35, 0.6), block("minecraft:packed_ice")))),
        cond("minecraft:on_ceiling", cond(noise("minecraft:calcite", -0.2, 0.2), block("minecraft:calcite"))),
        block("minecraft:deepslate")))))           # dark walls all the way up, for the crystals to shine against
    return seq(canyon_rule(), cond({"type": "minecraft:above_preliminary_surface"}, surface_rules), cavern)


# =========================================================================== light
def moonlight() -> None:
    """Vanilla's night turns snow and ice a loud blue. Here the moon over the snow is paler, so white stays nearly white."""
    w(os.path.join(DATA, NS, "timeline", "pale_moonlight.json"), {"clock": "minecraft:overworld", "period_ticks": 24000, "tracks": {
        "minecraft:visual/sky_light_color": {"modifier": "add", "keyframes": [
            {"ticks": 730, "value": "#000000"}, {"ticks": 11270, "value": "#000000"},
            {"ticks": 13140, "value": "#2c3600"}, {"ticks": 22860, "value": "#2c3600"}]}}})
    w(os.path.join(DATA, "minecraft", "tags", "timeline", "in_overworld.json"), {"replace": False, "values": [fb("pale_moonlight")]})


# =========================================================================== tags
def dead_ground() -> None:
    """Whatever our lands are made of on top, from the rule that lays it: near the cathedral the frost turns all of it black."""
    found = set()

    def look(node) -> None:
        if isinstance(node, dict):
            state = node.get("result_state")
            if state:
                found.add(state if isinstance(state, str) else state.get("id") or state.get("Name") or state["name"])
            for v in node.values():
                look(v)
        elif isinstance(node, list):
            for v in node:
                look(v)

    with open(os.path.join(DATA, NS, "worldgen", "material_rule", "overworld_surface.json"), encoding="utf-8") as f:
        look(json.load(f))
    paved = {"minecraft:ice", "minecraft:blue_ice", "minecraft:mossy_cobblestone", fb("snow_dusted_flagstone")}      # the abbey has built with these
    w(os.path.join(DATA, NS, "tags", "block", "dead_ground.json"), {"replace": False, "values": sorted(found - paved)})


def tags() -> None:
    surface = [b for b in BIOME_DEFS if not BIOME_DEFS[b].get("cave") and not BIOME_DEFS[b].get("painted")]
    allb = list(BIOME_DEFS)
    t = os.path.join(DATA, "{ns}", "tags", "worldgen", "biome")

    def tag(ns: str, path: str, ids: list[str]) -> None:
        w(os.path.join(t.format(ns=ns), path + ".json"), {"replace": False, "values": [fb(i) for i in ids]})
    tag(NS, "is_frostbound", allb)
    w(os.path.join(t.format(ns=NS), "cathedral_grounds.json"), {"replace": False, "values": [fb(b) for b in (
        "stained_glass_cathedral_glade", "midnight_astral_snowfield", "frosted_pine_valley", "sleigh_bell_woods", "bellflower_ice_meadow", "aurora_glacier")] + [f"minecraft:{b}" for b in (
        "plains", "snowy_plains", "taiga", "snowy_taiga", "old_growth_pine_taiga", "old_growth_spruce_taiga", "forest", "birch_forest", "dark_forest", "meadow", "grove", "windswept_forest", "snowy_slopes")]})
    tag(NS, "extreme_cold", ["aurora_glacier", "shattered_ornament_peaks", "frozen_lantern_fjord", "astral_observatory_peaks"])
    tag(NS, "frostbound_surface", surface)
    tag("minecraft", "is_overworld", allb)
    tag("minecraft", "stronghold_biased_to", surface)
    dug = [b for b in allb if b not in ("frost_coral_caverns", "frozen_lantern_fjord")]       # nothing may be dug through the coral halls
    tag("minecraft", "has_structure/mineshaft", dug)
    tag("minecraft", "has_structure/trial_chambers", dug)
    tag("minecraft", "has_structure/ruined_portal_standard", [b for b in surface if b not in ("aurora_glacier", "astral_observatory_peaks", "frozen_lantern_fjord")])
    tag("minecraft", "has_structure/ruined_portal_mountain", ["aurora_glacier", "shattered_ornament_peaks", "astral_observatory_peaks"])
    tag("minecraft", "has_structure/igloo", ["gift_tundra", "frosted_pine_valley", "midnight_astral_snowfield", "sleigh_bell_woods"])
    # Villages: frostbound:festive_village (tags/worldgen/biome/has_structure/festive_village.json) replaces the
    # vanilla snowy and taiga villages in our biomes.
    tag("minecraft", "spawns_snow_foxes", surface)
    tag("minecraft", "spawns_white_rabbits", surface)
    tag("minecraft", "spawns_cold_variant_farm_animals", surface)
    tag("minecraft", "spawns_cold_variant_frogs", surface)
    caves = [b for b in allb if BIOME_DEFS[b].get("cave")]
    tag("minecraft", "spawns_cold_variants_underground", caves)
    tag("minecraft", "is_cave", caves)
    tag("minecraft", "is_taiga", ["frosted_pine_valley", "starlight_tinsel_canopy", "clockwork_frostwood_gorge"])
    tag("minecraft", "is_forest", ["frozen_toybox_valley", "sleigh_bell_woods", "candlelit_waxwood", "music_box_glade", "stained_glass_cathedral_glade", "chocolate_river_valley", "cotton_candy_orchard"])
    tag("minecraft", "is_mountain", ["shattered_ornament_peaks", "aurora_glacier", "snowglobe_terraces", "astral_observatory_peaks", "toy_train_alpine_pass", "glass_pipe_caramel_gorge"])
    tag("minecraft", "is_badlands", ["candy_cane_canyon", "praline_caramel_badlands"])
    tag("minecraft", "is_savanna", [])


# =========================================================================== main
def main() -> None:
    for sub in ("biome", "feature", "placed_feature", "material_rule"):
        for name in os.listdir(os.path.join(WG, sub)) if os.path.isdir(os.path.join(WG, sub)) else ():
            # The Nether and the Cloud Realm have generators of their own.
            if name not in ("frozen_nether_pass.json", "snow_lichen.json", "snow_lichen_patches.json", "santas_realm.json", "spun_sugar_cloud_reefs.json"):
                os.remove(os.path.join(WG, sub, name))
    per_biome = build_features()
    per_biome = order_features({b: [f for f in fs if f] for b, fs in per_biome.items()})
    for bid, d in BIOME_DEFS.items():
        w(os.path.join(WG, "biome", bid + ".json"), biome_json(bid, d, per_biome[bid]))
    sweets.everywhere(sys.modules[__name__])
    for name, cfg in FEATURES.items():
        w(os.path.join(WG, "feature", name + ".json"), cfg)
    for name, cfg in PLACED.items():
        w(os.path.join(WG, "placed_feature", name + ".json"), cfg)
    w(os.path.join(WG, "material_rule", "overworld_surface.json"), material_rule())
    tales.everywhere(sys.modules[__name__])
    tags()
    dead_ground()
    moonlight()
    print(f"{len(BIOME_DEFS)} biomes, {len(FEATURES)} features, {len(PLACED)} placed features, "
          f"{len(TEMPLATES)} Astra templates available")


if __name__ == "__main__":
    main()
