"""The twelve fairy-tale biomes: their definitions, features and ground. Loaded by gen_worldgen.py, whose small builders it uses."""
from __future__ import annotations

import os

RABBITS = ("minecraft:rabbit", 10, 2, 3)
FOXES = ("minecraft:fox", 8, 2, 4)
WOLVES = ("minecraft:wolf", 8, 4)
POLAR = ("minecraft:polar_bear", 1, 1, 2)
GOATS = ("minecraft:goat", 5, 1, 3)
SNOW = "frostbound:drifting_snow"

BIOMES: dict[str, dict] = {
    "sleigh_bell_woods": dict(temp=-0.2, down=0.6, sky="#a6b6d6", fog="#e6e2dc", water="#3f76c4", water_fog="#0a1c3c", grass="#a2b48e", foliage="#86a07a",
                              parts=[(SNOW, 0.0012)], creatures=[FOXES, RABBITS, WOLVES]),
    "bellflower_ice_meadow": dict(temp=-0.4, down=0.7, sky="#8fb8e8", fog="#cfe8f2", water="#3aa0d0", water_fog="#0a3448", grass="#86b48c", foliage="#5f9a7a",
                                  glow="#101c24", parts=[(SNOW, 0.0010), ("minecraft:glow", 0.0006)], creatures=[RABBITS]),
    "snowglobe_terraces": dict(temp=0.0, down=0.5, sky="#a8c4ee", fog="#eaf0f0", water="#35c8c0", water_fog="#0c5a5c", grass="#9ab884", foliage="#7c9e6a",
                               parts=[("minecraft:white_smoke", 0.0004), (SNOW, 0.0008)],
                               creatures=[RABBITS, GOATS]),
    "candlelit_waxwood": dict(temp=0.0, down=0.4, sky="#8e93c0", fog="#e2c9a0", water="#6a5a48", water_fog="#241a10", grass="#a8a06c", foliage="#8a8450",
                              glow="#1c1408", parts=[("minecraft:white_ash", 0.004), ("minecraft:small_flame", 0.0002)], creatures=[FOXES, RABBITS]),
    "music_box_glade": dict(temp=-0.2, down=0.5, sky="#9db0e0", fog="#e8dcc4", water="#3f76c4", water_fog="#0a1c3c", grass="#8cae78", foliage="#6d9464",
                            parts=[(SNOW, 0.0008), ("minecraft:note", 0.0002)], creatures=[RABBITS]),
    "patchwork_downs": dict(temp=-0.1, down=0.4, sky="#a8c0f0", fog="#f0ece4", water="#3f76e4", water_fog="#0a1c3c", grass="#9ab87e", foliage="#7c9e66",
                            herds=0.35, parts=[(SNOW, 0.0014)], creatures=[("minecraft:sheep", 40, 4), ("frostbound:festive_llama", 5, 2)]),
    "sunken_frost_archives": dict(temp=-0.5, down=0.6, sky="#7f8cb8", fog="#c4c8dc", water="#31507a", water_fog="#0a1628", grass="#76997a", foliage="#55805e",
                                  parts=[(SNOW, 0.0010), ("frostbound:archive_page", 0.0011)], creatures=[RABBITS, FOXES]),
    "apothecary_greenhouse_bog": dict(temp=-0.1, down=0.9, sky="#7f98a8", fog="#a8c0b0", water="#4a8a5c", water_fog="#12301c", grass="#6f9660", foliage="#567e4c",
                                      parts=[("minecraft:spore_blossom_air", 0.0010), (SNOW, 0.0006)],
                                      creatures=[RABBITS, ("minecraft:frog", 14, 2, 5)]),
    "frozen_lantern_fjord": dict(temp=-0.7, down=0.8, sky="#5f7ab0", fog="#a8bcd4", water="#1c3f78", water_fog="#040c20", grass="#7a9a90", foliage="#5a8278",
                                 parts=[(SNOW, 0.0030)], creatures=[POLAR, GOATS]),
    "frost_coral_caverns": dict(temp=-0.5, down=0.4, sky="#1a2a4c", fog="#101c36", water="#2a7fd8", water_fog="#0a2a58", grass="#6fa89a", foliage="#4f8a7a",
                                glow="#1c2a48", parts=[("minecraft:warped_spore", 0.0040), ("minecraft:crimson_spore", 0.0026)], creatures=[], cave=True),
    "stained_glass_cathedral_glade": dict(temp=-0.4, down=0.6, sky="#7a84c0", fog="#d8c8dc", water="#3a4fa8", water_fog="#0c1030", grass="#7c9c78", foliage="#5a7e5e",
                                          parts=[(SNOW, 0.0014)], creatures=[RABBITS]),
    # not on any map: tale/world/DeadZone lays it over the land round the cathedral
    "hushed_parish": dict(temp=-0.8, down=0.3, sky="#46526e", fog="#6d7c92", water="#24384e", water_fog="#060c16", grass="#5c6a70", foliage="#4c5a60", glow="#0e1a24",
                          parts=[("minecraft:white_ash", 0.0075), (SNOW, 0.0012)], creatures=[], herds=0.0, painted=True, music="stained_glass_cathedral_glade"),
    "astral_observatory_peaks": dict(temp=-0.8, down=0.9, sky="#4a5ab8", fog="#aab4e0", water="#2a3a9a", water_fog="#080a30", grass="#8aa2a0", foliage="#6a8a88",
                                     glow="#141a34", parts=[(SNOW, 0.0018), ("minecraft:end_rod", 0.0010)],
                                     creatures=[GOATS]),
}


# =========================================================================== features
# Landmarks by the step they are built in; everything else is planted in step 9.
STEP_OF = {
    "post_lanes": 3, "post_town": 3, "feast_lanes": 3, "feast_town": 3, "baths_lanes": 3, "baths_town": 3, "guild_lanes": 3, "guild_town": 3, "school_lanes": 3, "school_town": 3, 
    "quilters_lanes": 3, "quilters_town": 3, "scribes_lanes": 3, "scribes_town": 3, "cure_lanes": 3, "cure_town": 3, "watch_lanes": 3, "watch_town": 3,
    "post_wayside": 5, "feast_wayside": 5, "baths_wayside": 5, "guild_wayside": 5, "school_wayside": 5, "quilters_wayside": 5, "scribes_wayside": 5, "cure_wayside": 5, "watch_wayside": 5,
    "frozen_falls": 2, "ledge_ice": 4,
    "mossy_boulders": 4, "fairy_rings": 4, "bell_shrine_arbors": 4,
    "taper_groves": 4, "tuning_spirals": 4, "pipe_organs": 4, "music_drums": 4, "glade_boulders": 4,
    "shepherd_cottages": 4, "painted_lanes": 4, "quilted_hills": 5, "yarn_balls": 6, "knitting_needles": 6,
    "bellflower_arcades": 4, "shepherds_folds": 4, "dry_stone_walls": 4,
    "buried_studies": 3, "shelf_cliffs": 4, "enchanting_circles": 4, "open_storybooks": 4, "reading_courts": 4, "library_trees": 4, "shelf_ruins": 5,
    "apothecary_greenhouses": 4, "cauldron_pools": 4, "bog_boardwalks": 5, "bog_willows": 6, "bog_thaw": 10,
    "fjord_floes": 2, "fishing_holes": 4, "frozen_ships": 4, "lighthouses": 4, "fjord_piers": 5, "fjord_crossings": 5,
    "star_plazas": 5, "lone_telescopes": 5, "armillary_spheres": 6, "cliff_gantries": 6,
    "cloister_arches": 5, "rose_shrines": 5, "ancient_firs": 6,
    "harbor_quay": 3, "smugglers_cove": 3, "harbor_town": 4, "fjord_flotsam": 5, "crew_camps": 5, "whale_bones": 5,
    "coral_vault": 1, "sunken_ships": 4, "glacier_fissures": 5,
}


# The settlement of each land and how often something lies by the way (one chunk in so many)
TOWNS = {"sleigh_bell_woods": ("post", 3), "bellflower_ice_meadow": ("feast", 4), "snowglobe_terraces": ("baths", 3), "candlelit_waxwood": ("guild", 3), "music_box_glade": ("school", 4), "patchwork_downs": ("quilters", 4), "sunken_frost_archives": ("scribes", 4), "apothecary_greenhouse_bog": ("cure", 3), "astral_observatory_peaks": ("watch", 4)}


# The one cathedral of a world may reach out of its glade, or stand in another land altogether. So its parts belong to every land; each looks first whether it is anywhere near.
CATHEDRAL = {"surface_structures": ["dom_walls", "abbey_way", "abbey_parts", "parish", "dom_furnish"], "top_layer_modification": ["dead_zone"]}


def everywhere(g) -> None:
    for step, parts in CATHEDRAL.items():
        g.w(os.path.join(os.path.dirname(g.WG), "neoforge", "biome_modifier", "cathedral.json" if step == "surface_structures" else "dead_zone.json"), {
            "type": "neoforge:add_features", "biomes": "#minecraft:is_overworld", "features": [g.fb(p) for p in parts], "step": step})


def features(g, P: dict[str, list]) -> None:
    """g is gen_worldgen.py itself: its builders and the shared features."""
    fb, st, weighted, surface, rarity, count, wcount = g.fb, g.st, g.weighted, g.surface, g.rarity, g.count, g.wcount
    plain = lambda name: g.feature(name, {"type": fb(name)})  # noqa: E731
    simple = lambda name, *of: g.feature(name, {"type": "minecraft:simple_block", "to_place": weighted(*of)})  # noqa: E731
    on_ground = [g.filt(g.ON_FROST_GROUND)]
    tall_grass = st(fb("tall_silver_grass"), half="lower")

    for land, (town, rare) in TOWNS.items():
        P[land] += [g.placed(f"{town}_lanes", plain(f"{town}_lanes"), []), g.placed(f"{town}_town", plain(f"{town}_town"), []),
                    surface(f"{town}_wayside", plain(f"{town}_wayside"), rarity(rare), on_ground if land != "astral_observatory_peaks" else None, "OCEAN_FLOOR")]

    # ---- 1. Silver Birch & Sleigh-Bell Woods
    holly = simple("holly_bush", (fb("holly_bush"), 1))
    silver = simple("silver_undergrowth", (fb("frosted_silver_grass"), 10), (tall_grass, 6), (fb("frosted_fern"), 2))
    P["sleigh_bell_woods"] += [
        surface("bell_shrine_arbors", plain("bell_shrine_arbor"), rarity(48)),
        surface("fairy_rings", plain("fairy_ring"), rarity(5)),
        surface("mossy_boulders", plain("mossy_boulder"), rarity(2)),
        surface("great_silver_birches", plain("great_silver_birch"), count(5), on_ground, "OCEAN_FLOOR"),
        surface("slender_silver_birches", plain("slender_silver_birch"), count(3), on_ground, "OCEAN_FLOOR"),
        g.tree_placed("birch_holly_thickets", fb("holly_thicket"), count(2)),
        g.patch("birch_holly_bushes", holly, 9, 3, patches=2),
        g.patch("silver_undergrowth", silver, 44, 6, patches=4),
    ]

    # ---- 2. Bellflower Ice Meadow
    blooms = simple("meadow_blooms", (fb("snowdrop_cluster"), 6), (fb("frost_crocus"), 5), (fb("frostbell"), 5), (fb("ice_fern"), 6), (fb("frosted_silver_grass"), 7))
    P["bellflower_ice_meadow"] += [
        surface("bellflower_arcades", plain("bellflower_arcade"), rarity(4)),
        surface("shepherds_folds", plain("shepherds_fold"), rarity(16)),
        surface("dry_stone_walls", plain("dry_stone_wall"), rarity(4)),
        surface("giant_bellflowers", plain("giant_bellflower"), wcount((0, 3), (1, 3), (2, 1)), on_ground),
        surface("meadow_spruces", fb("ornament_spruce"), rarity(5), on_ground),
        g.patch("meadow_blooms", blooms, 40, 6, patches=4),
        g.patch("meadow_crocuses", simple("frost_crocuses", (fb("frost_crocus"), 1)), 18, 3, rare=2),
        g.patch("meadow_snowdrops", simple("snowdrops", (fb("snowdrop_cluster"), 1)), 18, 3, rare=2),
        g.patch("meadow_frostbells", simple("frostbells", (fb("frostbell"), 1)), 18, 3, rare=2),
    ]

    # ---- 3. The Snowglobe Terraces
    frost_plants = simple("terrace_plants", (fb("frosted_silver_grass"), 10), (fb("ice_fern"), 5), (fb("snow_dusted_bonsai_leaves"), 3), (tall_grass, 1))
    P["snowglobe_terraces"] += [
        surface("frozen_falls", plain("frozen_falls"), count(2)),
        surface("ledge_ice", plain("ledge_ice"), count(1)),
        surface("bonsai_pines", plain("bonsai_pine"), count(3), on_ground, "OCEAN_FLOOR"),
        g.patch("terrace_plants", frost_plants, 26, 6, patches=3),
    ]

    # ---- 4. Candlelit Waxwood Thicket
    wax_floor = simple("waxwood_undergrowth", (fb("frosted_fern"), 8), (fb("taper_candle_sapling"), 4), (fb("frosted_silver_grass"), 4), ("minecraft:brown_mushroom", 1))
    P["candlelit_waxwood"] += [
        surface("taper_groves", plain("taper_grove"), rarity(5)),
        surface("waxwoods", plain("waxwood"), count(3), on_ground, "OCEAN_FLOOR"),
        surface("crimson_firs", plain("crimson_fir"), count(2), on_ground, "OCEAN_FLOOR"),
        surface("waxwood_firs", plain("waxwood_fir"), count(5), on_ground, "OCEAN_FLOOR"),
        g.patch("waxwood_undergrowth", wax_floor, 30, 6, patches=3),
        g.patch("waxwood_tapers", simple("taper_candles", (fb("taper_candle_sapling"), 1)), 9, 2, patches=2),
    ]

    # ---- 5. Enchanted Music-Box Glade
    P["music_box_glade"] += [
        surface("tuning_spirals", plain("tuning_spiral"), rarity(18)),
        surface("pipe_organs", plain("pipe_organ"), count(1)),
        surface("music_drums", plain("music_drum"), rarity(3)),
        surface("chime_pines", plain("chime_pine"), wcount((1, 1), (2, 2)), on_ground, "OCEAN_FLOOR"),
        surface("glade_firs", plain("music_fir"), wcount((0, 2), (1, 1)), on_ground, "OCEAN_FLOOR"),
        surface("glade_boulders", plain("mossy_boulder"), rarity(2)),
        g.patch("glade_undergrowth", simple("glade_undergrowth", (fb("frosted_fern"), 9), (fb("frosted_silver_grass"), 7), (fb("ice_fern"), 2)), 34, 6, patches=3),
    ]

    # ---- 6. Wool & Quilt Patchwork Downs
    buttons = simple("button_flowers", *((fb(f"{c}_button_flower"), 1) for c in ("red", "yellow", "blue")))
    P["patchwork_downs"] += [
        surface("shepherd_cottages", plain("shepherd_cottage"), rarity(14)),
        surface("painted_lanes", plain("painted_lane"), rarity(4)),
        surface("quilted_hills", plain("quilted_hills"), count(1)),
        surface("yarn_balls", plain("yarn_ball"), rarity(2)),
        surface("knitting_needles", plain("knitting_needles"), rarity(12)),
        surface("downs_firs", plain("dark_fir"), rarity(3), on_ground, "OCEAN_FLOOR"),
        g.patch("button_flowers", buttons, 16, 4, patches=2),
        g.patch("downs_grass", simple("downs_grass", (fb("frosted_silver_grass"), 10), (tall_grass, 5), (fb("ice_fern"), 2)), 34, 6, patches=3),
    ]

    # ---- 7. Sunken Frost-Archives
    tomes = simple("stacked_tomes", *((st(fb("stacked_tomes"), books=str(n), facing=d), 5 - n) for n in range(1, 5) for d in ("north", "east", "south", "west")))
    P["sunken_frost_archives"] += [
        surface("buried_studies", plain("buried_study"), rarity(34)),
        surface("shelf_cliffs", plain("shelf_cliff"), count(2)),
        surface("enchanting_circles", plain("enchanting_circle"), rarity(40)),
        surface("open_storybooks", plain("open_storybook"), rarity(9)),
        surface("reading_courts", plain("reading_court"), rarity(5)),
        surface("library_trees", plain("library_tree"), rarity(2)),
        surface("shelf_ruins", plain("shelf_ruin"), count(1)),
        surface("archive_firs", plain("dark_fir"), count(5), on_ground, "OCEAN_FLOOR"),
        surface("archive_boulders", plain("mossy_boulder"), rarity(2)),
        g.patch("tomes_in_the_snow", tomes, 5, 4, patches=1),
        g.patch("archive_undergrowth", simple("archive_undergrowth", (fb("frosted_fern"), 10), (fb("frosted_silver_grass"), 7), (fb("ice_fern"), 4), (tall_grass, 2)), 32, 6, patches=3),
    ]

    # ---- 8. Apothecary Greenhouse Bog
    P["apothecary_greenhouse_bog"] += [
        surface("apothecary_greenhouses", plain("apothecary_greenhouse"), rarity(7)),
        surface("cauldron_pools", plain("cauldron_pool"), rarity(2)),
        surface("bog_boardwalks", plain("bog_boardwalk"), count(1)),
        surface("bog_willows", plain("bog_willow"), wcount((1, 1), (2, 1)), None, "OCEAN_FLOOR"),
        surface("giant_frostcaps", plain("giant_frostcap"), rarity(2), on_ground),
        g.patch("bog_cattails", simple("bog_cattails", (st(fb("snow_dusted_cattail"), half="lower"), 1)), 26, 5, patches=2),
        g.patch("bog_undergrowth", simple("bog_undergrowth", (fb("frosted_silver_grass"), 9), (fb("frosted_fern"), 5), (fb("ice_fern"), 5), (tall_grass, 2), (fb("frostcap_mushroom"), 2)), 34, 6, patches=3),
        surface("bog_thaw", plain("bog_thaw"), count(1)),
        g.patch("bog_herbs", simple("bog_herbs", *((fb(h), 1) for h in ("hearth_sage", "ember_thyme", "glacier_mint"))), 7, 3, rare=2),
    ]

    # ---- 12. Astral Observatory Peaks
    P["astral_observatory_peaks"] += [
        surface("star_plazas", plain("star_plaza"), rarity(26), None, "OCEAN_FLOOR"),
        surface("lone_telescopes", plain("lone_telescope"), rarity(30), None, "OCEAN_FLOOR"),
        surface("armillary_spheres", plain("armillary_sphere"), rarity(60), None, "OCEAN_FLOOR"),
        surface("cliff_gantries", plain("cliff_gantry"), rarity(2), None, "OCEAN_FLOOR"),
        surface("starstones", plain("starstone"), count(1), None, "OCEAN_FLOOR"),
        surface("observatory_firs", plain("observatory_fir"), count(5), on_ground, "OCEAN_FLOOR"),
        g.patch("observatory_undergrowth", simple("observatory_undergrowth", (fb("frosted_silver_grass"), 8), (fb("ice_fern"), 4)), 18, 6, patches=1),
    ]

    # ---- 11. Stained-Glass Cathedral Glade; the cathedral itself, see everywhere()
    for part in sum(CATHEDRAL.values(), []):
        g.placed(part, plain(part), [])
    P["stained_glass_cathedral_glade"] += [
        surface("cloister_arches", plain("cloister_arches"), rarity(4), on_ground, "OCEAN_FLOOR"),
        surface("rose_shrines", plain("rose_shrine"), rarity(3), on_ground, "OCEAN_FLOOR"),
        surface("glade_mossy_boulders", plain("mossy_boulder"), rarity(3)),
        surface("ancient_firs", plain("ancient_fir"), count(2), on_ground, "OCEAN_FLOOR"),
        surface("cathedral_firs", plain("glade_fir"), count(5), on_ground, "OCEAN_FLOOR"),
        g.patch("cathedral_roses", simple("cathedral_roses", (fb("crimson_frost_rose"), 3), (st(fb("tall_crimson_frost_rose"), half="lower"), 2)), 12, 3, rare=2),
        g.patch("cathedral_undergrowth", simple("cathedral_undergrowth", (fb("frosted_fern"), 9), (fb("frosted_silver_grass"), 8), (tall_grass, 3), (fb("holly_bush"), 2), (fb("snowdrop_cluster"), 1)), 30, 6, patches=3),
    ]

    # ---- 10. Frost-Coral Caverns, chunk by chunk under the fjord
    P["frost_coral_caverns"] += [
        g.placed("coral_vault", plain("coral_vault"), []),
        g.placed("sunken_ships", plain("sunken_ship"), [rarity(12)]),
        g.placed("crew_camps", plain("crew_camp"), [rarity(26)]),
        g.placed("whale_bones", plain("whale_bones"), [rarity(34)]),
    ]

    # ---- 9. Frozen Lantern Fjord
    P["frozen_lantern_fjord"] += [
        surface("fjord_floes", plain("fjord_floes"), count(1)),
        surface("fishing_holes", plain("fishing_hole"), rarity(9)),
        surface("frozen_ships", plain("frozen_ship"), rarity(3)),
        surface("lighthouses", plain("lighthouse"), rarity(38)),
        surface("fjord_piers", plain("fjord_pier"), rarity(2)),
        surface("fjord_crossings", plain("fjord_crossing"), rarity(4)),
        surface("glacier_fissures", plain("glacier_fissure"), rarity(8)),
        g.placed("harbor_quay", plain("harbor_quay"), []),
        g.placed("harbor_town", plain("harbor_town"), []),
        g.placed("smugglers_cove", plain("smugglers_cove"), []),
        surface("fjord_flotsam", plain("fjord_flotsam"), count(2)),
        surface("fjord_firs", plain("fjord_fir"), count(5), on_ground, "OCEAN_FLOOR"),
        g.patch("fjord_undergrowth", simple("fjord_undergrowth", (fb("frosted_silver_grass"), 9), (fb("ice_fern"), 3), (fb("frosted_fern"), 3)), 20, 6, patches=2),
    ]


# =========================================================================== ground
def deep_ground(g) -> list[dict]:
    """Rock that goes on inside the cliffs, above y 60."""
    cond, seq, block, noise = g.cond, g.seq, g.block, g.noise
    lime, slate = block(g.fb("frosted_limestone")), block(g.fb("fjord_slate"))
    crag = seq(cond(noise("minecraft:gravel", -0.10, 0.10), block("minecraft:deepslate")), block("minecraft:stone"))
    return [
        # Terraces: cream limestone all through, with snow and a little earth on the ledges
        cond(g.biome_is("snowglobe_terraces"), seq(
            cond(g.ON_FLOOR, cond(g.DRY_SURF, seq(
                cond(g.STEEP, lime),
                cond(noise("minecraft:surface", -0.12, 9.0), block("minecraft:snow_block")),
                cond(noise("minecraft:surface", -0.45, -0.12), block("minecraft:grass_block"))))),
            cond(g.UNDER_FLOOR, cond(noise("minecraft:surface", -0.45, -0.05), block("minecraft:dirt"))),
            lime)),
        # Fjord: slate cliffs, with snow and a little grass on whatever is flat. No earth below it: on these ledges every step would show a brown stripe
        cond(g.biome_is("frozen_lantern_fjord"), seq(
            cond(g.ON_FLOOR, cond(g.DRY_SURF, seq(
                cond(g.STEEP, slate),
                cond(noise("minecraft:surface", -0.30, 9.0), block("minecraft:snow_block")),
                block("minecraft:grass_block")))),
            slate)),
        # Observatory peaks: grey rock with dark seams, deep snow on whatever is flat, a little earth where the firs stand
        cond(g.biome_is("astral_observatory_peaks"), seq(
            cond(g.ON_FLOOR, cond(g.DRY_SURF, seq(
                cond(g.STEEP, crag),
                cond(noise("minecraft:surface", -0.16, 9.0), block("minecraft:snow_block")),
                block("minecraft:grass_block")))),
            crag)),
    ]


def ground(g) -> list[dict]:
    cond, seq, block, noise = g.cond, g.seq, g.block, g.noise
    return [
        # Birch woods: drifts between the trunks, moss and leaf mould where the wind has cleared them
        cond(g.biome_is("sleigh_bell_woods"), cond(g.ON_FLOOR, cond(g.DRY_SURF, seq(
            cond(noise("minecraft:surface", -0.22, 9.0), block("minecraft:snow_block")),
            cond(noise("minecraft:surface", -0.34, -0.22), block("minecraft:moss_block")),
            cond(noise("minecraft:surface", -0.46, -0.34), block("minecraft:podzol")))))),
        # Meadow: a frozen brook, snow on the open ground, earth on the banks
        cond(g.biome_is("bellflower_ice_meadow"), cond(g.ON_FLOOR, seq(
            g.river(0.011, block("minecraft:packed_ice"), below=100),
            cond(g.DRY_SURF, seq(
                cond(g.STEEP, seq(cond(noise("minecraft:surface", 0.0, 9.0), block("minecraft:coarse_dirt")), block("minecraft:stone"))),
                cond(noise("minecraft:surface", 0.0, 9.0), block("minecraft:snow_block"))))))),
        # Archives: old paths of mossy cobble wind between the courts, the steps are walls of brick
        cond(g.biome_is("sunken_frost_archives"), seq(
            cond(g.ON_FLOOR, cond(g.DRY_SURF, seq(
                cond(g.STEEP, seq(cond(noise("minecraft:surface", -0.1, 9.0), block("minecraft:mossy_cobblestone")), block("minecraft:stone"))),
                cond(noise(g.fb("gorge"), -0.012, 0.012), seq(cond(noise("minecraft:surface", 0.25, 9.0), block("minecraft:mossy_cobblestone")), block(g.fb("snow_dusted_flagstone")))),
                cond(noise("minecraft:surface", -0.05, 9.0), block("minecraft:snow_block")),
                cond(noise("minecraft:surface", -0.30, -0.18), block("minecraft:podzol"))))),
            cond(g.UNDER_FLOOR, cond(g.STEEP, block("minecraft:mossy_cobblestone"))))),
        # Cathedral glade: the old processional ways of flagstone, moss and needles under the firs
        cond(g.biome_is("stained_glass_cathedral_glade"), cond(g.ON_FLOOR, cond(g.DRY_SURF, seq(
            cond(g.STEEP, seq(cond(noise("minecraft:surface", -0.1, 9.0), block("minecraft:mossy_cobblestone")), block("minecraft:stone"))),
            cond(noise(g.fb("gorge"), -0.014, 0.014), seq(cond(noise("minecraft:surface", 0.18, 9.0), block("minecraft:mossy_cobblestone")), block(g.fb("snow_dusted_flagstone")))),
            cond(noise("minecraft:surface", -0.08, 9.0), block("minecraft:snow_block")),
            cond(noise("minecraft:surface", -0.24, -0.08), block("minecraft:moss_block")),
            cond(noise("minecraft:surface", -0.40, -0.24), block("minecraft:podzol")))))),
        # Bog: moss and mud between the pools, snow only where it stays dry
        cond(g.biome_is("apothecary_greenhouse_bog"), cond(g.ON_FLOOR, seq(
            cond(g.DRY_SURF, seq(
                cond(noise("minecraft:surface", 0.12, 9.0), block("minecraft:snow_block")),
                cond(noise("minecraft:surface", -0.12, 0.12), block("minecraft:grass_block")),
                cond(noise("minecraft:surface", -0.34, -0.12), block("minecraft:moss_block")),
                block("minecraft:podzol"))),
            block("minecraft:mud")))),
    ]
