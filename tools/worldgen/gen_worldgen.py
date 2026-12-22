"""Generates the Frostbound overworld worldgen data (26.4 formats):

  * 11 biomes                      data/frostbound/worldgen/biome/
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


def rarity(n: int) -> dict:
    return {"type": "minecraft:rarity_filter", "chance": n}


SQUARE = {"type": "minecraft:in_square"}
BIOME = {"type": "minecraft:biome"}
DRY = {"type": "minecraft:surface_water_depth_filter", "max_water_depth": 0}
AIR = {"type": "minecraft:matching_block_tag", "tag": "minecraft:air"}
ON_FROST_GROUND = {"type": "minecraft:matching_block_tag", "tag": fb("supports_frost_plants"), "offset": [0, -1, 0]}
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
    return placed(name, feat, [freq, SQUARE, DRY, hmap("OCEAN_FLOOR"), BIOME, filt(all_of(AIR, ON_FROST_GROUND))])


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


def template_surface(name: str, entries: list[tuple[str, int]], freq: dict) -> str | None:
    if not all(n in TEMPLATES for n, _ in entries):
        return None
    offsets = {TEMPLATES[n]["ground_offset"] for n, _ in entries}
    assert len(offsets) == 1, f"{name}: mixed ground offsets {offsets}"
    feat = template_feature(name, entries)
    return placed(name, feat, [freq, SQUARE, DRY, hmap("OCEAN_FLOOR_WG"), yoff(-offsets.pop()), BIOME])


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
    pepper_leaves = weighted((fb("peppermint_leaves"), 7), (fb("white_icing_block"), 1))
    pepper_log = st(fb("peppermint_log"), axis="y")
    peppermint_pine = feature("peppermint_pine", tree(
        pepper_log, straight(7, 3, 2), pepper_leaves, spruce_foliage((2, 3), (0, 1), (1, 2)),
        [hang_from_leaves(HANGING_LANTERN, 0.05)]))
    mega_peppermint = feature("mega_peppermint_pine", tree(
        pepper_log, giant(12, 3, 6), pepper_leaves, mega_pine_foliage(8, 12),
        [hang_from_leaves(HANGING_LANTERN, 0.07)],
        {"type": "minecraft:two_layers_feature_size", "lower_size": 1, "upper_size": 2}))
    pepper_trees = feature("peppermint_trees", {"type": "minecraft:random_selector", "default": placed(
        "peppermint_pine_checked", peppermint_pine, []), "features": [
        {"chance": 0.2, "feature": placed("mega_peppermint_pine_checked", mega_peppermint, [])}]})
    candy_clutter = feature("candy_clutter", {"type": "minecraft:simple_block", "to_place": weighted(
        (fb("candy_cane_sprout"), 5), (fb("peppermint_toadstool"), 3), (fb("frosted_fern"), 3))})
    lollipop = feature("lollipop_mushroom", {"type": f"{NS}:lollipop", "stick_height": uni(3, 7), "cap_radius": uni(2, 4),
                                            "swirl": st(fb("lollipop_red_swirl")), "swirl_alt": st(fb("lollipop_yellow_swirl")),
                                            "stick": st(fb("candy_stick"), axis="y")})
    icing_drips = feature("icing_drips", {"type": f"{NS}:hanging_decor", "block": st(fb("icing_drip")), "length": uni(1, 1),
                                          "tries": 28, "radius": 7, "chain": False, "leaves_only": False})
    syrup_disk = feature("cherry_syrup_pool", {"type": "minecraft:disk", "half_height": 1, "radius": uni(3, 6),
                                               "state_provider": {"type": "minecraft:rule_based",
                                                                  "fallback": st(fb("cherry_syrup_ice")), "rules": []},
                                               "target": {"type": "minecraft:matching_blocks",
                                                          "blocks": [fb("icing_snow"), fb("gingerbread_stone")]}})
    candy_arch_java = feature("candy_cane_arch", {"type": f"{NS}:candy_cane_arch", "span": uni(10, 22), "tube_radius": 1.4,
                                                  "red": st(fb("red_candy_block")), "white": st(fb("white_candy_block"))})
    P["candy_cane_canyon"] += [
        template_surface("candy_cane_arches", [("candy_cane_arch_14", 3), ("candy_cane_arch_22", 2), ("candy_cane_arch_30", 1)],
                         rarity(9)),
        surface("candy_cane_arch_small", candy_arch_java, rarity(16)),
        template_surface("towering_peppermint_pines", [("peppermint_pine_16", 3), ("peppermint_pine_22", 2), ("peppermint_pine_28", 1)],
                         rarity(3)),
        tree_placed("peppermint_trees", pepper_trees, wcount((1, 6), (2, 3), (3, 1))),
        surface("lollipop_mushrooms", lollipop, wcount((0, 3), (1, 2), (2, 1)), [filt(ON_FROST_GROUND)]),
        patch("candy_clutter", candy_clutter, 40, 7, patches=2),
        surface("canyon_icing_drips", icing_drips, count(2)),
        placed("cherry_syrup_pools", syrup_disk, [rarity(2), SQUARE, hmap("WORLD_SURFACE_WG"), yoff(-1), BIOME]),
        rare_gift,
    ]

    # ---- 2. Shattered Ornament Peaks ---------------------------------------------------------
    crystals = [fb(f"{c}_solstice_crystal_block") for c in ("ruby", "emerald", "ice", "gold")]
    clusters = [fb(f"{c}_crystal_cluster") for c in ("ruby", "emerald", "ice", "gold")]
    small_spires = feature("small_crystal_spires", {"type": f"{NS}:crystal_spire", "crystals": crystals, "clusters": clusters,
                                                    "height": uni(4, 10), "base_radius": 1.2, "satellites": 2, "tilt": 0.35})
    berry = feature("crystal_berry_bush", {"type": "minecraft:simple_block", "to_place": st(fb("crystal_berry_bush"))})
    gold_ice = feature("gold_veined_ice_ledge", {"type": "minecraft:disk", "half_height": 2, "radius": uni(2, 5),
                                                 "state_provider": {"type": "minecraft:rule_based",
                                                                    "fallback": weighted((fb("gold_veined_ice"), 3),
                                                                                         ("minecraft:packed_ice", 2)),
                                                                    "rules": []},
                                                 "target": {"type": "minecraft:matching_blocks",
                                                            "blocks": ["minecraft:snow_block", "minecraft:packed_ice",
                                                                       "minecraft:stone"]}})
    P["shattered_ornament_peaks"] += [
        template_surface("ornament_geodes", [("geode_green", 2), ("geode_blue", 1)], rarity(22)),
        template_surface("ornament_geode_grand", [("geode_red", 1)], rarity(55)),
        template_surface("crystal_spire_clusters", [("spires_ruby", 1), ("spires_emerald", 1), ("spires_ice", 1),
                                                    ("spires_gold", 1)], rarity(4)),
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
        gumdrops.append(placed(f"gumdrop_{c}_crystals", ore, [count(4), SQUARE, height_range(50, 180), BIOME]))
    cocoa = feature("hot_cocoa_spring", {"type": f"{NS}:cocoa_spring", "radius": uni(3, 6)})
    ruin = feature("chocolate_ruin", {"type": f"{NS}:chocolate_ruin"})
    P["gingerbread_canyon"] += gumdrops + [
        surface("hot_cocoa_springs", cocoa, rarity(5)),
        surface("chocolate_ruins", ruin, rarity(9)),
        surface("gingerbread_icing_drips", icing_drips, count(2)),
        patch("gingerbread_clutter", candy_clutter, 20, 6, rare=2),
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
                                            "rim": weighted(("minecraft:weathered_copper", 3), ("minecraft:oxidized_copper", 2),
                                                            ("minecraft:exposed_copper", 1)),
                                            "hub": st(fb("brass_block"))})
    pipes = feature("clockwork_steam_pipes", {"type": f"{NS}:clockwork_pipes"})
    P["clockwork_frostwood_gorge"] += [
        surface("giant_clockwork_gears", gear, rarity(5)),
        surface("clockwork_steam_pipes", pipes, wcount((0, 1), (1, 2))),
        tree_placed("gorge_fairy_light_trees", fairy_trees, wcount((2, 5), (3, 3), (5, 1))),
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
    crater = feature("crystal_meteor_crater", {"type": f"{NS}:meteor_crater", "radius": uni(5, 12)})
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
    spruce_trees = feature("snowy_spruces", {"type": "minecraft:random_selector", "default": "minecraft:spruce_checked",
                                             "features": [{"chance": 0.35, "feature": "minecraft:pine_checked"}]})
    nutcracker_fallback = feature("nutcracker_statue", {"type": f"{NS}:nutcracker_statue"})
    nutcrackers = template_surface("fallen_nutcracker_colossi", [("nutcracker_leaning", 3), ("nutcracker_toppled", 2),
                                                                 ("nutcracker_sunken", 2)], rarity(30))
    P["frozen_toybox_valley"] += [
        nutcrackers or surface("fallen_nutcracker_statues", nutcracker_fallback, rarity(28)),
        template_surface("toybox_railway_wrecks", [("toybox_tunnel", 1), ("toybox_derailment", 1)], rarity(20)),
        surface("giant_toy_blocks", toy_block, rarity(5)),
        surface("frozen_toy_railways", railway, rarity(16)),
        tree_placed("toybox_spruces", spruce_trees, wcount((2, 5), (4, 3), (6, 1))),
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
        surface("lantern_arches", arch, rarity(10)),
        tree_placed("tundra_ornament_spruces", ornament_spruce, wcount((0, 6), (1, 3), (2, 1))),
        tree_placed("holly_thickets", holly, wcount((0, 3), (1, 2), (2, 1))),
        placed("tundra_gifts", gifts, [wcount((1, 3), (2, 2), (3, 1)), SQUARE, hmap("MOTION_BLOCKING_NO_LEAVES"), BIOME,
                                       filt(gift_pred)]),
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
                                                     "height": uni(5, 14), "base_radius": 1.4, "satellites": 3, "tilt": 0.25})
    hanging_spires = feature("cavern_crystal_stalactites", {"type": f"{NS}:crystal_spire", "crystals": crystals,
                                                            "clusters": clusters, "height": uni(3, 8), "base_radius": 1.0,
                                                            "hanging": True, "satellites": 2, "tilt": 0.15})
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
                                                                  "fallback": weighted((fb("mirror_ice"), 4),
                                                                                       ("minecraft:blue_ice", 2),
                                                                                       ("minecraft:packed_ice", 1))},
                                               "target": {"type": "minecraft:matching_block_tag",
                                                          "tag": "minecraft:base_stone_overworld"}})
    P["solstice_crystal_caverns"] += [
        template_cave("crystal_chandelier_frost", "chandelier_frost", rarity(3)),
        template_cave("crystal_chandelier_rose", "chandelier_rose", rarity(4)),
        template_cave("crystal_chandelier_aurora", "chandelier_aurora", rarity(6)),
        template_cave("cavern_moss_cascade", "moss_cascade", rarity(5)),
        template_cave("cavern_moss_arc", "moss_arc", rarity(6)),
        placed("cavern_mirror_ice_floes", mirror_river, [count(6), SQUARE, CAVERN_Y, scan("down"), BIOME]),
        placed("cavern_aurora_moss", moss_patch, [count(70), SQUARE, CAVERN_Y, scan("down"), yoff(1), BIOME]),
        placed("cavern_crystal_spires", floor_spires, [count(8), SQUARE, CAVERN_Y, scan("down"), BIOME]),
        placed("cavern_crystal_stalactites", hanging_spires, [count(10), SQUARE, CAVERN_Y, scan("up"), BIOME]),
        placed("cavern_ceiling_clusters", ceiling_clusters,
               [count(40), SQUARE, CAVERN_Y, scan("up"), yoff(-1), BIOME, filt(AIR)]),
    ]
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

# Step for each custom placed feature family (by name prefix match); everything else -> vegetal (9).
STEP_OF = {
    "gumdrop_": 6,
    "cavern_": 7, "crystal_chandelier_": 7,
    "candy_cane_arches": 4, "towering_peppermint_pines": 4, "ornament_geode": 4, "crystal_spire_clusters": 4,
    "colossal_tinsel_trees": 4, "fallen_nutcracker": 4, "toybox_railway_wrecks": 4,
    "crystal_meteor_craters": 2, "hot_cocoa_springs": 2, "cherry_syrup_pools": 2, "gold_veined_ice_ledges": 2,
    "glacier_crevasses": 2, "glacier_ice_spikes": 2, "glacier_blue_ice_spikes": 2,
    "chocolate_ruins": 4, "giant_toy_blocks": 4, "frozen_toy_railways": 4, "giant_clockwork_gears": 4,
    "runic_frost_obelisks": 4, "lantern_arches": 4, "ice_lantern_waymarkers": 4, "natural_ice_bridges": 4,
    "clockwork_steam_pipes": 4,
}


def step_of(placed_id: str) -> int:
    name = placed_id.split(":", 1)[1]
    for prefix, step in STEP_OF.items():
        if name.startswith(prefix):
            return step
    return 9


def spawns(creatures: list, monsters_extra: list | None = None, underground: bool = False) -> dict:
    def e(t, wt, lo, hi=None):
        c = lo if hi is None else {"type": "minecraft:uniform", "min_inclusive": lo, "max_inclusive": hi}
        return {"type": t, "count": c, "weight": wt}
    monsters = [e("minecraft:spider", 100, 4), e("minecraft:zombie", 95, 4), e("minecraft:zombie_villager", 5, 1),
                e("minecraft:skeleton", 20, 4), e("minecraft:creeper", 100, 4), e("minecraft:slime", 100, 4),
                e("minecraft:enderman", 10, 1, 4), e("minecraft:witch", 5, 1), e("minecraft:stray", 80, 4),
                e("minecraft:frostbite", 15, 4)] + [e(*m) for m in (monsters_extra or [])]
    cats = {"ambient": [e("minecraft:bat", 10, 8)], "monster": monsters,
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
    return {"default": {"max_delay": 24000, "min_delay": 12000, "sound": sound}}


RABBITS = ("minecraft:rabbit", 10, 2, 3)
FOXES = ("minecraft:fox", 8, 2, 4)
WOLVES = ("minecraft:wolf", 8, 4)
POLAR = ("minecraft:polar_bear", 1, 1, 2)
GOATS = ("minecraft:goat", 5, 1, 3)

# id: (temperature, downfall, sky, fog, water, water_fog, grass, foliage, particles, music, creatures, freeze)
BIOME_DEFS: dict[str, dict] = {
    "candy_cane_canyon": dict(temp=-0.1, down=0.4, sky="#a9b8ff", fog="#ffe3ec", water="#e05a7a", water_fog="#5a1426",
                              grass="#9fc5a0", foliage="#7fae86", parts=[("frostbound:drifting_snow", 0.0012)],
                              music="minecraft:music.overworld.cherry_grove", creatures=[RABBITS]),
    "shattered_ornament_peaks": dict(temp=-0.7, down=0.9, sky="#7f9cff", fog="#dbe6ff", water="#3d57d6", water_fog="#050533",
                                     grass="#8fb2a0", foliage="#6f9a86",
                                     parts=[("frostbound:drifting_snow", 0.0028), ("minecraft:end_rod", 0.0004)],
                                     music="minecraft:music.overworld.frozen_peaks", creatures=[GOATS]),
    "gingerbread_canyon": dict(temp=0.0, down=0.3, sky="#b8c6ff", fog="#f7e2c9", water="#7a4a2c", water_fog="#2a1608",
                               grass="#a8b98a", foliage="#8aa06e", parts=[("minecraft:white_ash", 0.004)],
                               music="minecraft:music.overworld.desert", creatures=[RABBITS], freeze=False),
    "clockwork_frostwood_gorge": dict(temp=-0.3, down=0.6, sky="#8aa6d8", fog="#c9d6e6", water="#3a6fb0", water_fog="#0a2440",
                                      grass="#6f9a7a", foliage="#4f7f5e", parts=[("minecraft:white_smoke", 0.0006)],
                                      music="minecraft:music.overworld.grove", creatures=[WOLVES, FOXES]),
    "starlight_tinsel_canopy": dict(temp=-0.3, down=0.8, sky="#5f74c8", fog="#56608f", water="#2c4fa8", water_fog="#081638",
                                    grass="#5d8a62", foliage="#3f6f4c", parts=[("minecraft:firefly", 0.006)],
                                    music="minecraft:music.overworld.old_growth_taiga", creatures=[WOLVES, FOXES, RABBITS]),
    "midnight_astral_snowfield": dict(temp=-0.5, down=0.5, sky="#3a3f9e", fog="#4b3f8f", water="#2a2f8a", water_fog="#0a0830",
                                      grass="#6a7fb0", foliage="#5a6a9e",
                                      parts=[("minecraft:end_rod", 0.0012), ("frostbound:drifting_snow", 0.0012)],
                                      music="minecraft:music.overworld.meadow", creatures=[RABBITS]),
    "frozen_toybox_valley": dict(temp=-0.3, down=0.6, sky="#90a8e0", fog="#d8dfee", water="#3d6ad0", water_fog="#0b1d44",
                                 grass="#7a9e86", foliage="#5c8a6c", parts=[("frostbound:drifting_snow", 0.0016)],
                                 music="minecraft:music.overworld.forest", creatures=[RABBITS, FOXES]),
    "gift_tundra": dict(temp=-0.2, down=0.5, sky="#8fb3ff", fog="#e2ecff", water="#3d57d6", water_fog="#050533",
                        grass="#80a88c", foliage="#60906e", parts=[("frostbound:drifting_snow", 0.002)],
                        music="minecraft:music.overworld.snowy_slopes", creatures=[RABBITS, FOXES, POLAR]),
    "aurora_glacier": dict(temp=-0.9, down=0.9, sky="#6f8fff", fog="#cfe6ff", water="#2a6fd6", water_fog="#04203f",
                           grass="#8fb0b0", foliage="#709a9a", parts=[("frostbound:drifting_snow", 0.0045)],
                           music="minecraft:music.overworld.jagged_peaks", creatures=[POLAR, GOATS]),
    "frosted_pine_valley": dict(temp=-0.2, down=0.6, sky="#9ab8ff", fog="#e6eeff", water="#3f76e4", water_fog="#050533",
                                grass="#79a07e", foliage="#58865f", parts=[("frostbound:drifting_snow", 0.0012)],
                                music="minecraft:music.overworld.forest", creatures=[WOLVES, RABBITS, FOXES]),
    "solstice_crystal_caverns": dict(temp=-0.4, down=0.4, sky="#7fa1ff", fog="#9fd8ff", water="#2fa8c8", water_fog="#0a3044",
                                     grass="#6fa89a", foliage="#4f8a7a", parts=[("minecraft:glow", 0.003)],
                                     music="minecraft:music.overworld.lush_caves", creatures=[], cave=True),
}


def biome_json(bid: str, d: dict, feats: list[str]) -> dict:
    steps: list[list[str]] = [[] for _ in range(11)]
    for i, lst in VANILLA_STEPS.items():
        steps[i] = list(lst)
    for f in feats:
        steps[step_of(f)].append(f)
    if d.get("freeze", True):
        steps[10] = ["minecraft:freeze_top_layer"]
    return {
        "attributes": {
            "minecraft:audio/background_music": music(d["music"]),
            "minecraft:gameplay/creature_world_gen_spawn_probability": 0.07,
            "minecraft:gameplay/natural_mob_spawns": spawns(d["creatures"], underground=d.get("cave", False)),
            "minecraft:visual/ambient_particles": particles(*d["parts"]),
            "minecraft:visual/fog_color": d["fog"],
            "minecraft:visual/sky_color": d["sky"],
            "minecraft:visual/water_fog_color": d["water_fog"],
        },
        "carvers": ["minecraft:cave", "minecraft:cave_extra_underground", "minecraft:canyon"],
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
ON_FLOOR, UNDER_FLOOR, DEEP_UNDER = "minecraft:on_floor", "minecraft:under_floor", "minecraft:deep_under_floor"
DRY_SURF = "minecraft:not_underwater"


def bands(seed: str, palette: list[tuple[str, int]], lo: int = 56, hi: int = 260) -> dict:
    """Wobbly horizontal strata (like badlands bands) from `lo` up to `hi`."""
    rng = random.Random(seed)
    rules = []
    y = lo
    layers = []
    while y < hi:
        blk = rng.choices([b for b, _ in palette], [wt for _, wt in palette])[0]
        th = rng.randint(1, 4)
        layers.append((y, blk))
        y += th
    for y0, blk in reversed(layers):
        rules.append(cond(y_above(y0, 1, True), block(blk)))
    return seq(*rules)


def material_rule() -> dict:
    candy_bands = bands("candy", [(fb("red_candy_block"), 3), (fb("white_candy_block"), 3), (fb("candy_cane_block"), 2),
                                  (fb("gingerbread_stone"), 4), (fb("white_icing_block"), 1)])
    ginger_bands = bands("ginger", [(fb("gingerbread_stone"), 8), (fb("wafer_block"), 2), (fb("chocolate_bricks"), 1),
                                    (fb("gingerbread_bricks"), 1)])
    surface_rules = seq(
        # Candy Cane Canyon: icing-capped candy strata
        cond(biome_is("candy_cane_canyon"), seq(
            cond(ON_FLOOR, cond(DRY_SURF, seq(cond(STEEP, candy_bands), block(fb("icing_snow"))))),
            cond(UNDER_FLOOR, block(fb("gingerbread_stone"))),
            cond(y_above(62, 0, True), candy_bands))),
        # Gingerbread & Hot Cocoa Canyon: gingerbread cliffs with wafer terraces
        cond(biome_is("gingerbread_canyon"), seq(
            cond(ON_FLOOR, cond(DRY_SURF, seq(cond(STEEP, ginger_bands), block(fb("icing_snow"))))),
            cond(UNDER_FLOOR, block(fb("gingerbread_stone"))),
            cond(y_above(62, 0, True), ginger_bands))),
        # Shattered Ornament Peaks: snowfields, packed/gold-veined ice on cliffs
        cond(biome_is("shattered_ornament_peaks"), seq(
            cond(ON_FLOOR, seq(
                cond(STEEP, seq(cond(noise("minecraft:packed_ice", -0.2, 0.2), block(fb("gold_veined_ice"))),
                                block("minecraft:packed_ice"))),
                cond(noise("minecraft:ice", 0.0, 0.05), block(fb("gold_veined_ice"))),
                cond(DRY_SURF, block("minecraft:snow_block")))),
            cond(UNDER_FLOOR, block("minecraft:packed_ice")))),
        # Aurora Glacier: packed + blue ice
        cond(biome_is("aurora_glacier"), seq(
            cond(ON_FLOOR, seq(
                cond(STEEP, block("minecraft:blue_ice")),
                cond(noise("minecraft:packed_ice", 0.0, 0.25), block("minecraft:packed_ice")),
                cond(noise("minecraft:ice", 0.0, 0.03), block("minecraft:ice")),
                cond(DRY_SURF, block("minecraft:snow_block")))),
            cond(UNDER_FLOOR, block("minecraft:packed_ice")),
            cond(DEEP_UNDER, cond(noise("minecraft:packed_ice", -0.3, 0.3), block("minecraft:blue_ice"))))),
        # Midnight Astral Snowfield: indigo snow
        cond(biome_is("midnight_astral_snowfield"), seq(
            cond(ON_FLOOR, cond(DRY_SURF, block(fb("indigo_snow_block")))),
            cond(UNDER_FLOOR, block("minecraft:snow_block")))),
        # Gift Tundra / Frosted Pine Valley / Toybox: snow drifts and powder snow over snowy grass
        cond(biome_is("gift_tundra", "frosted_pine_valley", "frozen_toybox_valley"), cond(ON_FLOOR, cond(DRY_SURF, seq(
            cond(STEEP, block("minecraft:stone")),
            cond(noise("minecraft:powder_snow", 0.45, 0.58), block("minecraft:powder_snow")),
            cond(noise("minecraft:surface", 0.25, 0.8), block("minecraft:snow_block")))))),
        # Clockwork Gorge: stone/tuff cliffs, snow on the ledges
        cond(biome_is("clockwork_frostwood_gorge"), cond(ON_FLOOR, seq(
            cond(STEEP, seq(cond(noise("minecraft:calcite", -0.1, 0.1), block("minecraft:tuff")), block("minecraft:stone"))),
            cond(DRY_SURF, cond(noise("minecraft:surface", 0.3, 0.9), block("minecraft:snow_block")))))),
        # Starlight Tinsel Canopy: podzol and moss under the giants
        cond(biome_is("starlight_tinsel_canopy"), cond(ON_FLOOR, cond(DRY_SURF, seq(
            cond(noise("minecraft:surface", 0.1, 0.6), block("minecraft:podzol")),
            cond(noise("minecraft:surface", -0.9, -0.55), block("minecraft:moss_block")))))),
    )
    below_30 = {"type": "minecraft:not", "invert": y_above(30)}
    cavern = cond(biome_is("solstice_crystal_caverns"), cond(y_above(-54), cond(below_30, seq(
        cond(ON_FLOOR, seq(cond(noise("minecraft:calcite", -0.15, 0.15), block("minecraft:calcite")),
                           cond(noise("minecraft:packed_ice", 0.35, 0.6), block("minecraft:packed_ice")))),
        cond("minecraft:on_ceiling", cond(noise("minecraft:calcite", -0.2, 0.2), block("minecraft:calcite")))))))
    return seq(cond({"type": "minecraft:above_preliminary_surface"}, surface_rules), cavern)


# =========================================================================== tags
def tags() -> None:
    surface = [b for b in BIOME_DEFS if not BIOME_DEFS[b].get("cave")]
    allb = list(BIOME_DEFS)
    t = os.path.join(DATA, "{ns}", "tags", "worldgen", "biome")

    def tag(ns: str, path: str, ids: list[str]) -> None:
        w(os.path.join(t.format(ns=ns), path + ".json"), {"replace": False, "values": [fb(i) for i in ids]})
    tag(NS, "is_frostbound", allb)
    tag(NS, "extreme_cold", ["aurora_glacier", "shattered_ornament_peaks"])
    tag(NS, "frostbound_surface", surface)
    tag("minecraft", "is_overworld", allb)
    tag("minecraft", "stronghold_biased_to", surface)
    tag("minecraft", "has_structure/mineshaft", allb)
    tag("minecraft", "has_structure/trial_chambers", allb)
    tag("minecraft", "has_structure/ruined_portal_standard", [b for b in surface if b not in ("aurora_glacier",)])
    tag("minecraft", "has_structure/ruined_portal_mountain", ["aurora_glacier", "shattered_ornament_peaks"])
    tag("minecraft", "has_structure/igloo", ["gift_tundra", "frosted_pine_valley", "midnight_astral_snowfield"])
    # Villages: frostbound:festive_village (tags/worldgen/biome/has_structure/festive_village.json) replaces the
    # vanilla snowy and taiga villages in our biomes.
    tag("minecraft", "spawns_snow_foxes", surface)
    tag("minecraft", "spawns_white_rabbits", surface)
    tag("minecraft", "spawns_cold_variant_farm_animals", surface)
    tag("minecraft", "spawns_cold_variant_frogs", surface)
    tag("minecraft", "spawns_cold_variants_underground", ["solstice_crystal_caverns"])
    tag("minecraft", "is_cave", ["solstice_crystal_caverns"])
    tag("minecraft", "is_taiga", ["frosted_pine_valley", "starlight_tinsel_canopy", "clockwork_frostwood_gorge"])
    tag("minecraft", "is_forest", ["frozen_toybox_valley"])
    tag("minecraft", "is_mountain", ["shattered_ornament_peaks", "aurora_glacier"])
    tag("minecraft", "is_badlands", ["candy_cane_canyon"])
    tag("minecraft", "is_savanna", [])


# =========================================================================== main
def main() -> None:
    for sub in ("biome", "feature", "placed_feature", "material_rule"):
        for name in os.listdir(os.path.join(WG, sub)) if os.path.isdir(os.path.join(WG, sub)) else ():
            # The Nether and the Cloud Realm have generators of their own.
            if name not in ("frozen_nether_pass.json", "snow_lichen.json", "snow_lichen_patches.json", "santas_realm.json"):
                os.remove(os.path.join(WG, sub, name))
    per_biome = build_features()
    per_biome = order_features({b: [f for f in fs if f] for b, fs in per_biome.items()})
    for bid, d in BIOME_DEFS.items():
        w(os.path.join(WG, "biome", bid + ".json"), biome_json(bid, d, per_biome[bid]))
    for name, cfg in FEATURES.items():
        w(os.path.join(WG, "feature", name + ".json"), cfg)
    for name, cfg in PLACED.items():
        w(os.path.join(WG, "placed_feature", name + ".json"), cfg)
    w(os.path.join(WG, "material_rule", "overworld_surface.json"), material_rule())
    tags()
    print(f"{len(BIOME_DEFS)} biomes, {len(FEATURES)} features, {len(PLACED)} placed features, "
          f"{len(TEMPLATES)} Astra templates available")


if __name__ == "__main__":
    main()
