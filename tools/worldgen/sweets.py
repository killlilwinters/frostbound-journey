"""The sweet lands, where the heavens spill over: their biomes, features and ground. Loaded by gen_worldgen.py, whose small builders it uses."""
from __future__ import annotations

import os
import random

RABBITS = ("minecraft:rabbit", 10, 2, 3)
FOXES = ("minecraft:fox", 8, 2, 4)
WOLVES = ("minecraft:wolf", 8, 4)
GOATS = ("minecraft:goat", 5, 1, 3)
LLAMAS = ("frostbound:festive_llama", 8, 2, 3)
REINDEER = ("frostbound:reindeer", 14, 2, 4)
GOBLINS = ("frostbound:snowball_goblin", 45, 2, 3)
SNOW, SMOKE = "frostbound:drifting_snow", "minecraft:white_smoke"

BIOMES: dict[str, dict] = {
    "chocolate_river_valley": dict(temp=-0.1, down=0.6, sky="#a2bcf0", fog="#ecdfdc", water="#6a4a38", water_fog="#1e1008", grass="#8fbfa0", foliage="#6d9c7c",
                                   herds=0.22, parts=[(SNOW, 0.0014)], creatures=[REINDEER, LLAMAS, RABBITS], monsters=[GOBLINS]),
    "cotton_candy_orchard": dict(temp=-0.1, down=0.7, sky="#aab4ee", fog="#f1dfe8", water="#e6aab6", water_fog="#7a4a56", grass="#97c4a6", foliage="#79a487",
                                 herds=0.2, parts=[(SNOW, 0.0012)], creatures=[RABBITS], tended=True),
    "glass_pipe_caramel_gorge": dict(temp=-0.3, down=0.5, sky="#8fb0ea", fog="#e4d6c8", water="#4a6a90", water_fog="#101c2c", grass="#88a888", foliage="#64885f",
                                     parts=[(SNOW, 0.0010), (SMOKE, 0.0005)], creatures=[GOATS, FOXES]),
    "marshmallow_snowdrifts": dict(temp=0.0, down=0.4, sky="#a8bcf0", fog="#f2e4da", water="#6a4a38", water_fog="#1e1008", grass="#a8b890", foliage="#7a6048",
                                   herds=0.12, parts=[(SNOW, 0.0010), ("minecraft:white_ash", 0.0020)], creatures=[RABBITS, LLAMAS], monsters=[GOBLINS]),
    "toy_train_alpine_pass": dict(temp=-0.6, down=0.8, sky="#7f98d0", fog="#c8d2e4", water="#3f6fb8", water_fog="#0a1c3c", grass="#7ca083", foliage="#588662",
                                  parts=[(SNOW, 0.0034)], creatures=[GOATS, WOLVES, FOXES]),
    "praline_caramel_badlands": dict(temp=-0.1, down=0.2, sky="#9cb8f0", fog="#f0dcc0", water="#8a5a30", water_fog="#2a1608", grass="#b4b088", foliage="#94905c",
                                     parts=[("minecraft:white_ash", 0.0030), (SNOW, 0.0006)], creatures=[RABBITS, GOATS]),
    "peppermint_geyser_springs": dict(temp=-0.4, down=0.6, sky="#7f9ce0", fog="#cfe6e4", water="#3fc8b8", water_fog="#0c4a48", grass="#9ccbb0", foliage="#7aa890",
                                      glow="#0e1c1c", parts=[(SNOW, 0.0014), (SMOKE, 0.0005)], creatures=[RABBITS, FOXES]),
    # lies in no climate of its own: Glade.java lays it over the forest. Nothing that means harm comes into being here.
    "heaven_touched_solstice_glade": dict(temp=-0.2, down=0.5, sky="#6f92e0", fog="#dfe6d4", water="#4fa8d8", water_fog="#0c2c44", grass="#8fbd8a", foliage="#6fa078", glow="#1c1a10",
                                          parts=[(SNOW, 0.0008), ("minecraft:end_rod", 0.0002)], creatures=[RABBITS, FOXES], painted=True, gentle=True),
}

# A Solstice Glade may lie in several forests at once, so every land looks for itself whether one is near.
GLADE = {"glade_places": "surface_structures", "solstice_glade": "top_layer_modification"}
GLADE_FORESTS = ("frosted_pine_valley", "starlight_tinsel_canopy", "stained_glass_cathedral_glade")

# Landmarks by the step they are built in; everything else is planted in step 9.
STEP_OF = {
    "sweet_waters": 0, "landing_lanes": 3, "landing_town": 3, "landing_wayside": 5,
    "gorge_railway": 3, "valve_town": 3, "gorge_pipes": 4, "gorge_places": 4, "gorge_chimneys": 4, "gorge_ice": 5, "valve_wayside": 5,
    "camp_lanes": 3, "camp_town": 3, "pool_stones": 4, "smores_shelters": 4, "puff_stacks": 4, "basin_wayside": 5, "camp_wayside": 5,
    "praline_arches": 3, "gulch_town": 3, "caramel_falls": 4, "quarry_shafts": 4, "truffle_seams": 4, "praline_spires": 4, "rim_hoists": 4, "wind_pumps": 4, "praline_rubble": 4,
    "survey_lanes": 3, "survey_town": 3, "mint_cascades": 4, "mint_pools": 4, "mint_geysers": 4, "candy_spires": 4, "springs_wayside": 5, "survey_wayside": 5,
    "glade_wayside": 5, "praline_icing": 5, "praline_wayside": 5, "gulch_wayside": 5, "truffle_veins": 6,
    "orchard_steps": 0, "orchard_lanes": 3, "hollow_lanes": 3, "hollow_town": 3, "cocoa_footbridges": 4, "tasting_docks": 4, "cane_trees": 4, "lollipop_groves": 4, "marshmallow_stacks": 4, "cocoa_wayside": 5,
}

# What the ground sinks below the sea for is sweet here, except up in the pass, where it is an ordinary brook
SWEET_WATERS = [b for b in BIOMES if b not in ("toy_train_alpine_pass", "heaven_touched_solstice_glade")]
# No water of the ordinary kind springs from these cliffs, and nothing hotter than caramel lies in the open
NOT_HERE = {"minecraft:spring_water", "minecraft:lake_lava_surface"}


def features(g, P: dict[str, list]) -> None:
    """g is gen_worldgen.py itself: its builders and the shared features."""
    fb, st, weighted, surface, rarity, count, wcount = g.fb, g.st, g.weighted, g.surface, g.rarity, g.count, g.wcount
    plain = lambda name: g.feature(name, {"type": fb(name)})  # noqa: E731
    simple = lambda name, *of: g.feature(name, {"type": "minecraft:simple_block", "to_place": weighted(*of)})  # noqa: E731
    on_ground = [g.filt(g.ON_FROST_GROUND)]
    waters = g.placed("sweet_waters", plain("sweet_waters"), [])
    for land in SWEET_WATERS:
        P[land].append(waters)

    # ---- 1. Chocolate River & Lollipop Valley
    sprouts = simple("valley_growth", (fb("mint_tuft"), 10), (fb("candy_cane_sprout"), 4), (fb("sugar_berry_tuft"), 4), (fb("frosted_fern"), 3), (fb("frosted_silver_grass"), 2))
    lollies = simple("valley_lollipops", *((st(fb(f"small_{c}_lollipop"), lit=lit), w) for c in ("red", "orange", "yellow", "pink", "purple") for lit, w in (("false", 3), ("true", 1))))
    P["chocolate_river_valley"] += [
        g.placed("landing_lanes", plain("landing_lanes"), []), g.placed("landing_town", plain("landing_town"), []),
        surface("landing_wayside", plain("landing_wayside"), rarity(5), on_ground),
        g.placed("cocoa_footbridges", plain("cocoa_footbridge"), [rarity(5)]),
        surface("tasting_docks", plain("tasting_dock"), count(1)),
        surface("cane_trees", plain("cane_tree"), count(3), on_ground),
        surface("lollipop_groves", plain("lollipop_grove"), rarity(2), on_ground),
        surface("marshmallow_stacks", plain("marshmallow_stack"), wcount((0, 2), (1, 3), (2, 1))),
        surface("cocoa_wayside", plain("cocoa_wayside"), rarity(8), on_ground),
        surface("stray_cotton_trees", plain("stray_cotton_tree"), rarity(9), on_ground),
        surface("valley_pines", plain("valley_pine"), count(7), on_ground, "OCEAN_FLOOR"),
        g.patch("valley_growth", sprouts, 46, 6, patches=5),
        g.patch("valley_sprouts", simple("candy_cane_sprouts", (fb("candy_cane_sprout"), 1)), 12, 3, patches=1),
        g.patch("valley_lollipops", lollies, 10, 4, patches=1),
        g.patch("chocolate_pebbles", simple("chocolate_pebbles", (fb("chocolate_pebbles"), 1)), 8, 4, patches=1),
        g.placed("river_frost", plain("river_frost"), []),
    ]

    # ---- and the trees that grow where it is wetter still
    for c in ("pink", "lilac", "lemon"):
        plain(f"{c}_cotton_tree")                  # what a planted cone grows into
    P["cotton_candy_orchard"] += [
        g.placed("orchard_steps", plain("orchard_steps"), []), g.placed("orchard_lanes", plain("orchard_lanes"), []), g.placed("hollow_lanes", plain("hollow_lanes"), []),
        g.placed("hollow_town", plain("hollow_town"), []), g.placed("orchard_rows", plain("orchard_rows"), []),
        surface("orchard_pines", plain("orchard_pine"), count(5), on_ground, "OCEAN_FLOOR"),
        surface("orchard_wayside", plain("orchard_wayside"), count(2), on_ground, "OCEAN_FLOOR"),
        surface("orchard_brookside", plain("orchard_brookside"), rarity(2)),
        surface("hollow_wayside", plain("hollow_wayside"), rarity(5), on_ground),
        g.patch("orchard_growth", simple("orchard_growth", (fb("mint_tuft"), 12), (fb("frosted_silver_grass"), 5), (fb("sugar_berry_tuft"), 3), (fb("frosted_fern"), 2)), 40, 6, patches=5),
    ]

    # ---- 2. Glass-Pipe Caramel Gorge
    P["glass_pipe_caramel_gorge"] += [
        *(g.placed(name, plain(name), []) for name in ("gorge_railway", "valve_town", "gorge_pipes", "gorge_places", "gorge_ice")),
        surface("gorge_chimneys", plain("gorge_chimneys"), rarity(7)),
        surface("valve_wayside", plain("valve_wayside"), rarity(4)),
        surface("gorge_pines", plain("gorge_pine"), count(5), on_ground),
        g.patch("gorge_growth", simple("gorge_growth", (fb("frosted_fern"), 5), (fb("frosted_silver_grass"), 5), (fb("sugar_berry_tuft"), 2)), 26, 6, patches=2),
    ]

    # ---- 3. Marshmallow Snowdrifts & S'mores Basin
    P["marshmallow_snowdrifts"] += [
        g.placed("camp_lanes", plain("camp_lanes"), []), g.placed("camp_town", plain("camp_town"), []), g.placed("pool_stones", plain("pool_stones"), []),
        surface("smores_shelters", plain("smores_shelter"), rarity(4)),
        surface("puff_stacks", plain("puff_stack"), wcount((0, 1), (1, 3), (2, 2))),
        surface("basin_wayside", plain("basin_wayside"), rarity(5)),
        surface("camp_wayside", plain("camp_wayside"), rarity(4), on_ground),
        surface("cocoa_pines", plain("cocoa_pine"), count(5), None, "OCEAN_FLOOR"),
        surface("puff_trees", plain("puff_tree"), rarity(4)),
        g.patch("basin_growth", simple("basin_growth", ("minecraft:dead_bush", 10), (fb("sugar_berry_tuft"), 1), (fb("frosted_silver_grass"), 1)), 26, 6, patches=3),
        g.patch("basin_pebbles", simple("basin_pebbles", (fb("chocolate_pebbles"), 1)), 10, 5, patches=2),
    ]

    # ---- 4. Toy-Train Alpine Pass
    P["toy_train_alpine_pass"] += [
        *(g.placed(name, plain(name), []) for name in ("pass_brook", "pass_line", "pass_path", "pass_places")),
        surface("pass_talus", plain("pass_talus"), count(1)),
        surface("derailed_carts", plain("derailed_cart"), rarity(5), on_ground),
        surface("pass_wayside", plain("pass_wayside"), rarity(7), on_ground),
        surface("pass_pines", plain("pass_pine"), count(8), on_ground, "OCEAN_FLOOR"),
        g.placed("pass_ice", plain("pass_ice"), []),
        g.patch("pass_growth", simple("pass_growth", (fb("frosted_fern"), 6), (fb("frosted_silver_grass"), 5), (fb("holly_bush"), 1)), 24, 6, patches=2),
    ]

    # ---- 5. Praline & Golden Caramel Badlands
    bands = ("dark_fudge_terracotta", "milk_chocolate_stone", "butterscotch_band_block", "white_chocolate_strata", "toasted_almond_rock")
    veins = g.feature("truffle_vein", {"type": "minecraft:ore", "discard_chance_on_air_exposure": 0.0, "size": 8, "targets": [
        {"state": st(fb("golden_truffle_ore")), "target": {"predicate_type": "minecraft:block_match", "block": fb(b)}} for b in bands]})
    P["praline_caramel_badlands"] += [
        *(g.placed(name, plain(kind), []) for name, kind in (("praline_arches", "praline_arch"), ("gulch_town", "gulch_town"), ("caramel_falls", "caramel_fall"), ("quarry_shafts", "quarry_shaft"),
                                                           ("truffle_seams", "truffle_seams"), ("praline_icing", "praline_icing"))),
        g.placed("truffle_veins", veins, [count(9), g.SQUARE, g.height_range(60, 114), g.BIOME]),
        surface("praline_spires", plain("praline_spire"), rarity(3)),
        surface("praline_rubble", plain("praline_rubble"), count(3)),
        surface("rim_hoists", plain("rim_hoist"), rarity(3)),
        surface("wind_pumps", plain("wind_pump"), rarity(26)),
        surface("praline_wayside", plain("praline_wayside"), rarity(2)),
        surface("gulch_wayside", plain("gulch_wayside"), rarity(9)),
        surface("praline_pines", plain("praline_pine"), count(6)),
        g.patch("praline_growth", simple("praline_growth", ("minecraft:short_dry_grass", 9), ("minecraft:tall_dry_grass", 7), ("minecraft:dead_bush", 4), (fb("frosted_fern"), 3), (fb("sugar_berry_tuft"), 1)), 40, 6, patches=4),
        g.patch("praline_pebbles", simple("praline_pebbles", (fb("chocolate_pebbles"), 1)), 10, 5, patches=1),
    ]

    # ---- 6. Peppermint Geyser & Rock-Candy Springs
    P["peppermint_geyser_springs"] += [
        g.placed("survey_lanes", plain("survey_lanes"), []), g.placed("survey_town", plain("survey_town"), []),
        surface("survey_wayside", plain("survey_wayside"), rarity(8)),
        surface("mint_cascades", plain("mint_cascade"), count(6)),
        surface("mint_pools", plain("mint_pool"), count(3)),
        surface("mint_geysers", plain("mint_geyser"), count(1)),
        surface("candy_spires", plain("candy_spire"), wcount((0, 2), (1, 3), (2, 2))),
        surface("springs_wayside", plain("springs_wayside"), rarity(4)),
        surface("springs_pines", plain("springs_pine"), count(9)),
        g.patch("springs_growth", simple("springs_growth", (fb("frost_crystal_tuft"), 5), (fb("mint_tuft"), 6), (fb("frosted_fern"), 4), (fb("frosted_silver_grass"), 2)), 34, 6, patches=4),
    ]

    # ---- 7. Heaven-Touched Solstice Glade: only its signposts belong to a land, see everywhere()
    signs = surface("glade_wayside", plain("glade_wayside"), rarity(12), on_ground)
    for land in GLADE_FORESTS:
        P[land].append(signs)


def everywhere(g) -> None:
    for name, step in GLADE.items():
        g.placed(name, g.feature(name, {"type": g.fb(name)}), [])
        g.w(os.path.join(os.path.dirname(g.WG), "neoforge", "biome_modifier", name + ".json"), {
            "type": "neoforge:add_features", "biomes": "#minecraft:is_overworld", "features": [g.fb(name)], "step": step})
    # what the wind has carried out of the cotton candy orchard, after everything it could be caught on has grown
    g.w(os.path.join(os.path.dirname(g.WG), "neoforge", "biome_modifier", "stray_floss.json"), {
        "type": "neoforge:add_features", "biomes": "#minecraft:is_overworld", "step": "vegetal_decoration",
        "features": [surface_floss(g)]})


def surface_floss(g) -> str:
    return g.surface("stray_floss", g.feature("stray_floss", {"type": g.fb("stray_floss")}), g.rarity(1), None, "OCEAN_FLOOR")


# =========================================================================== ground
def strata(g, seed: str, lo: int, hi: int) -> dict:
    """The banded walls of the badlands: every band one, two, three or more blocks thick, never the same kind twice running. They sag and rise a little on their way through the rock."""
    rng = random.Random(seed)
    kinds = [(g.fb("dark_fudge_terracotta"), 5, (2, 5)), (g.fb("white_chocolate_strata"), 4, (1, 3)), (g.fb("milk_chocolate_stone"), 5, (2, 5)),
             (g.fb("butterscotch_band_block"), 3, (1, 2)), (g.fb("toasted_almond_rock"), 4, (2, 4))]
    y, last, found = lo, None, []
    while y < hi:
        kind = rng.choices([k for k in kinds if k[0] != last], [k[1] for k in kinds if k[0] != last])[0]
        found.append((y, kind[0]))
        last = kind[0]
        y += rng.randint(*kind[2])
    return g.seq(*(g.cond(g.y_above(y0, 1), g.block(blk)) for y0, blk in reversed(found[1:])), g.block(found[0][1]))


def deep_ground(g) -> list[dict]:
    """Rock that goes on inside the cliffs, above y 60."""
    cond, seq, block, noise, fb = g.cond, g.seq, g.block, g.noise, g.fb
    snow, earth, coarse, grass = (block(b) for b in ("minecraft:snow_block", "minecraft:dirt", "minecraft:coarse_dirt", "minecraft:grass_block"))
    flat = {"type": "minecraft:not", "invert": g.STEEP}

    def crag(soil: float) -> dict:
        """Grey rock in tall seams, with brown earth caught in it."""
        return seq(cond(noise("minecraft:surface_secondary", soil, 9.0), cond(noise("minecraft:gravel", -0.35, 0.35), coarse)),
                   cond(noise("minecraft:gravel", -0.09, 0.09), block("minecraft:deepslate")), cond(noise("minecraft:calcite", -0.07, 0.07), block("minecraft:andesite")), block("minecraft:stone"))

    bands = strata(g, "praline", 60, 190)
    wafer = block(fb("graham_wafer_stone"))
    puff = seq(cond(noise("minecraft:surface_secondary", 0.12, 9.0), block(fb("pink_marshmallow_block"))), block(fb("marshmallow_block")))
    # one side of the basin is baked, the other one whipped
    basin = seq(cond(g.y_above(85), puff), cond(noise(fb("gorge"), -9.0, 0.0), wafer), puff)
    return [
        # Glass-pipe gorge: grey cliffs, earth and snow on whatever is flat
        cond(g.biome_is("glass_pipe_caramel_gorge"), seq(
            cond(g.ON_FLOOR, cond(g.DRY_SURF, cond(flat, seq(cond(noise("minecraft:surface", 0.3, 9.0), snow), grass)))),
            cond(g.UNDER_FLOOR, cond(flat, earth)),
            crag(0.05))),
        # Toy-train pass: the same rock with less earth in it, and more snow. Where the snow lies, the rock begins right under it
        cond(g.biome_is("toy_train_alpine_pass"), seq(
            cond(g.ON_FLOOR, cond(g.DRY_SURF, cond(flat, seq(cond(noise("minecraft:surface", -0.22, 9.0), snow), grass)))),
            cond(g.UNDER_FLOOR, cond(flat, cond(noise("minecraft:surface", -9.0, -0.22), earth))),
            crag(0.22))),
        # Marshmallow basin: wafer cliffs, marshmallow billows, snow between them
        cond(g.biome_is("marshmallow_snowdrifts"), seq(
            cond(g.ON_FLOOR, seq(
                cond(g.DRY_SURF, seq(
                    cond(g.STEEP, basin),
                    cond(noise(fb("gorge"), 0.0, 9.0), cond(noise("minecraft:surface", 0.1, 9.0), puff)),
                    cond(noise(fb("gorge"), -9.0, 0.0), cond(noise("minecraft:surface", 0.3, 0.46), wafer)),
                    cond(noise("minecraft:surface", -0.1, 0.18), snow),
                    grass)),
                wafer)),
            basin)),
        # Praline badlands: chocolate and almond in bands all the way through, snow on every shelf
        cond(g.biome_is("praline_caramel_badlands"), seq(
            cond(g.ON_FLOOR, cond(g.DRY_SURF, cond(flat, seq(cond(noise("minecraft:surface", 0.42, 9.0), snow), cond(noise("minecraft:gravel", 0.2, 0.5), earth), coarse)))),
            cond(g.UNDER_FLOOR, cond(flat, cond(noise("minecraft:gravel", -0.3, 0.6), coarse))),
            bands)),
    ]


def ground(g) -> list[dict]:
    cond, seq, block, noise, fb = g.cond, g.seq, g.block, g.noise, g.fb
    grass, earth, coarse, mint = (block(b) for b in ("minecraft:grass_block", "minecraft:dirt", "minecraft:coarse_dirt", fb("mint_sugar_grass")))
    stripes = block(fb("peppermint_stone"))
    # striped stone lies bare round the lowest pools and in the middle of the basin; up on the slopes only its ledges look out of the snow
    below = lambda y: {"type": "minecraft:not", "invert": g.y_above(y)}  # noqa: E731
    hot = seq(cond(below(65), cond(noise("minecraft:surface", -0.10, 9.0), stripes)), cond(below(80), cond(noise("minecraft:surface", 0.46, 9.0), stripes)),
              cond(noise("minecraft:surface", 0.05, 9.0), seq(*(cond(g.y_above(y), cond(below(y + 2), stripes)) for y in (79, 87, 94, 102, 111, 119, 128)))))
    return [
        # Chocolate valley: mint turf and snow by turns, brown earth on every step, cocoa mud under the river
        cond(g.biome_is("chocolate_river_valley"), seq(
            cond(g.ON_FLOOR, seq(
                cond(g.DRY_SURF, seq(
                    cond(noise(fb("patches"), 0.16, 9.0), mint),
                    grass)),
                cond(noise("minecraft:gravel", -0.2, 0.2), coarse),
                block("minecraft:mud"))),
            cond(g.UNDER_FLOOR, earth))),
        # Cotton candy orchard: more turf than snow, for nobody lets the snow lie between the rows, and a pale bed that the lemonade shines on
        cond(g.biome_is("cotton_candy_orchard"), seq(
            cond(g.ON_FLOOR, seq(
                cond(g.DRY_SURF, seq(
                    cond(noise(fb("patches"), -0.10, 9.0), mint),
                    grass)),
                cond(noise("minecraft:gravel", -0.15, 0.25), block("minecraft:snow_block")),
                block("minecraft:calcite"))),
            cond(g.UNDER_FLOOR, earth))),
        # Peppermint springs: striped stone where it is hot, mint turf round it, snow further off
        cond(g.biome_is("peppermint_geyser_springs"), seq(
            cond(g.ON_FLOOR, seq(
                cond(g.DRY_SURF, seq(
                    hot,
                    cond(noise("minecraft:surface", 0.12, 0.46), mint),
                    cond(noise("minecraft:surface", -0.62, -0.42), mint),
                    grass)),
                stripes)),
            cond(g.UNDER_FLOOR, seq(hot, earth)))),
    ]
