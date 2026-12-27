"""What fire does to the wood, the leaves and the cloth of the mod: data/neoforge/data_maps/block/flammable.json.

The numbers are those the game gives its own blocks (net.minecraft.world.level.block.FireBlock.bootStrap): how easily a block catches fire, and how fast it is gone.
What burns in a furnace and what rots in a composter is a property of the items: registry/Kindling.java.

Left out on purpose: spectral timber and its sail (a ghost ship, treated like crimson and warped wood), everything ice-bound, frost and crystal that only looks
like a plant, wax, candy, mushrooms, beds and workstations (the game's own do not burn away either)."""

COLORS = ("red", "green", "blue", "gold")
YARN = ("crimson", "pine_green", "cream", "teal", "mustard")
PLANKS = ("dark_chocolate", "silver_birch", "mossy_bog")

FLAMMABLE = {
    # planks, stairs, slabs and fences
    (5, 20): [f"{w}_{kind}" for w in PLANKS for kind in ("planks", "stairs", "slab", "fence")]
        + ["peppermint_planks", *(f"{c}_toy_planks" for c in ("red", "blue", "yellow", "cream")), *(f"toy_block_{c}" for c in "abcd"), "giant_toy_block"]
        + [f"{c}_painted_fence" for c in ("red", "green", "cream", "blue")] + ["garland_railing"]
        + [f"{c}_gift_block" for c in COLORS],                                                            # a wooden box in paper
    # logs
    (5, 5): ["dark_chocolate_log", "silver_birch_log", "stripped_silver_birch_log", "peppermint_log", "stripped_peppermint_log", "bog_willow_log", "bonsai_pine_log",
        "trestle_spruce_beam", "paper_stem"],
    # leaves, wool
    (30, 60): ["peppermint_leaves", "fairy_light_spruce_leaves", "holly_bush", "ornament_spruce_leaves", "frosted_birch_leaves", "snow_dusted_bonsai_leaves", "cocoa_pine_leaves",
        "crimson_fir_leaves", "frosted_willow_leaves", "hearth_sage_bush", "ember_thyme_bush", "star_blossom_leaves", "evergreen_wreath", "festive_garland"]
        + [f"quilted_turf_{c}" for c in ("red", "green", "cream", "navy", "gold")] + [f"{c}_yarn_block" for c in YARN]
        + ["frost_rimed_sail", "rimed_hide", "rimed_hide_stairs", "rimed_hide_slab"],
    # books and paper
    (30, 20): ["frosted_bookshelf", "bound_pages", "stacked_tomes"],
    # thin cloth and rope, like carpets
    (60, 20): ["woolen_bunting", "quilted_tapestry", "hanging_hide", "red_stocking", "green_stocking", "rope_net_bridge", "hanging_fishing_net", "bell_rope"]
        + [f"{c}_loose_yarn" for c in YARN],
    # vines
    (15, 100): ["holly_vines", "frosted_willow_strand", "snow_lichen"],
    # straw targets
    (15, 20): ["range_target"],
    # grass, ferns and flowers
    (60, 100): ["mint_tuft", "sugar_berry_tuft", "frosted_fern", "frosted_silver_grass", "tall_silver_grass", "snow_dusted_cattail", "hearth_sage", "ember_thyme", "glacier_mint",
        "snowdrop_cluster", "frost_crocus", "frostbell", "frost_poinsettia", "golden_snow_crocus", "crystal_berry_bush", "red_button_flower", "yellow_button_flower",
        "blue_button_flower", "crimson_frost_rose", "tall_crimson_frost_rose"],
}


def flammable(ns: str, known) -> dict:
    """The data map. Stops if a name is wrong: a data map with an unknown block is dropped by the game as a whole."""
    values = {}
    for (ignite, burn), names in FLAMMABLE.items():
        for name in names:
            assert name in known, f"no such block: {name}"
            assert f"{ns}:{name}" not in values, f"twice: {name}"
            values[f"{ns}:{name}"] = {"ignite_odds": ignite, "burn_odds": burn}
    return {"values": values}
