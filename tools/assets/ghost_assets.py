"""The Aurora Light and the ghost ship beside it: blocks, loot and what the two of them wrote down. sweet_assets.py takes them in."""
from __future__ import annotations

import os

NS = "frostbound"
MODELS = ("ghost_sail", "ghost_window", "lamp_cradle")
LOGS = ["minecraft:logs"]
# Snow falls through the ship and does not stay
BARE = [f"spectral_{part}" for part in ("log", "planks", "stairs", "slab", "fence", "sail", "window")]


def blocks(B) -> list:
    from tale_assets import family

    return [B("spectral_log", "Spectral Log", model="column", tool="axe", tags=LOGS, item_tags=LOGS),
            B("spectral_planks", "Spectral Planks", model="varied", tool="axe", tags=["minecraft:planks"], item_tags=["minecraft:planks"]),
            *family(B, "spectral", "Spectral", "spectral_planks", "slf", "axe"),
            B("spectral_window", "Spectral Porthole", model="ghost_window", tool="axe"),
            B("spectral_sail", "Spectral Sail", model="ghost_sail", tool="hoe"),
            B("spectral_lantern", "Spectral Lantern", model="lantern"),
            B("aurora_lamp_cradle", "Aurora Lamp Cradle", model="lamp_cradle")]


def _box(key: str, a: tuple, b: tuple, **more) -> dict:
    """A box whose faces show the part of the texture they lie over."""
    (x0, y0, z0), (x1, y1, z1) = a, b
    side = {"north": [16 - x1, 16 - y1, 16 - x0, 16 - y0], "south": [x0, 16 - y1, x1, 16 - y0], "west": [z0, 16 - y1, z1, 16 - y0], "east": [16 - z1, 16 - y1, 16 - z0, 16 - y0],
            "up": [x0, z0, x1, z1], "down": [x0, 16 - z1, x1, 16 - z0]}
    return {"from": list(a), "to": list(b), "faces": {d: {"uv": [max(0, min(16, v)) for v in uv], "texture": "#" + key} for d, uv in side.items()}, **more}


# A foot, a stem, a dish, and four claws that reach up round the star in the block above.
CRADLE = [_box("brass", (2, 0, 2), (14, 2, 14)), _box("dark", (4, 2, 4), (12, 4, 12)), _box("brass", (6, 4, 6), (10, 9, 10)), _box("dark", (5, 6, 5), (11, 7, 11)), _box("dark", (3, 9, 3), (13, 12, 13)), _box("brass", (1, 12, 1), (15, 14, 15)),
          _box("glow", (3, 14, 3), (13, 14.5, 13), light_emission=12),
          *(_box("brass", (x, 11, z), (x + 3, 16, z + 3)) for x in (-1, 14) for z in (-1, 14))]


def model(b, g) -> str:
    models, state = os.path.join(g.ASSETS, "models", "block"), os.path.join(g.ASSETS, "blockstates", b.id + ".json")
    if b.model == "ghost_sail":                 # cloth that shines a little by itself, four sheets of it
        names = [b.id + (f"_{k}" if k else "") for k in range(4)]
        for name in names:
            g.w(os.path.join(models, name + ".json"), g.glowing_cube(f"{NS}:block/{name}", 7))
        g.w(state, {"variants": {"": [{"model": f"{NS}:block/{name}"} for name in names]}})
    elif b.model == "ghost_window":             # one can see through it, it shines a little by itself, and portholes beside each other join
        g.w(os.path.join(models, b.id + ".json"), g.glowing_cube(f"{NS}:block/{b.id}", 9))
        g.w(state, {"variants": {"": {"type": f"{NS}:joined_glass", "texture": f"{NS}:block/{b.id}", "light": 9}}})
    else:
        g.w(os.path.join(models, b.id + ".json"), {"parent": "minecraft:block/block", "textures": {"brass": f"{NS}:block/brass_block", "dark": f"{NS}:block/weathered_brass_block", "glow": f"{NS}:block/spectral_sail", "particle": f"{NS}:block/brass_block"},
                                                   "elements": CRADLE})
        g.w(state, {"variants": {"": {"model": f"{NS}:block/{b.id}"}}})
    return f"{NS}:block/{b.id}"


def chests(e, lore) -> dict[str, list]:
    n, mc = (lambda s: f"{NS}:{s}"), (lambda s: f"minecraft:{s}")
    worn = [{"type": "minecraft:set_damage", "damage": {"type": "minecraft:uniform", "min": 0.25, "max": 0.8}}]
    ench = [{"type": "minecraft:enchant_with_levels", "levels": {"type": "minecraft:uniform", "min": 18, "max": 30}, "options": "#minecraft:on_random_loot"}]
    brew = lambda which, weight: e(mc("potion"), weight, extra=[{"type": "minecraft:set_potion", "id": which}])  # noqa: E731
    return {
        # the ship
        "ship_crew": [(3, 6, [e(mc("rotten_flesh"), 7, 1, 4), e(mc("dried_kelp"), 8, 3, 9), e(mc("gold_nugget"), 10, 4, 14), e(mc("arrow"), 9, 5, 16), e(n("mulled_cider"), 6, 1, 2), e(mc("string"), 7, 2, 6), e(n("frost_charge"), 6, 2, 6), e(mc("emerald"), 6, 1, 4)]),
                      (0, 1, [e(mc("iron_sword"), 6, extra=worn), e(mc("crossbow"), 6, extra=worn), e(mc("spyglass"), 3), e(n("flare"), 6, 1, 4), e(mc("leather_boots"), 5, extra=ench)])],
        "ship_galley": [(4, 7, [e(mc("cooked_cod"), 10, 3, 9), e(mc("cooked_salmon"), 9, 2, 7), e(mc("dried_kelp"), 8, 4, 12), e(mc("bread"), 7, 2, 6), e(n("mulled_cider"), 8, 1, 3), e(n("empty_mug"), 6, 1, 3), e(mc("charcoal"), 7, 2, 7), e(mc("sugar"), 6, 2, 7)]),
                        (0, 1, [e(mc("golden_carrot"), 6, 2, 5), e(n("roast_goose"), 6), e(mc("golden_apple"), 3)])],
        "ship_treasure": [(1, 1, [e(mc("heart_of_the_sea"), 1)]), (4, 6, [e(mc("gold_ingot"), 11, 4, 12), e(mc("emerald"), 10, 3, 10), e(mc("diamond"), 6, 1, 4), e(n("aurora_dust"), 8, 5, 14), e(n("raw_aurora_star"), 7, 1, 3), e(mc("prismarine_crystals"), 7, 4, 10),
                                                                                       e(mc("lapis_lazuli"), 7, 6, 16), e(mc("nautilus_shell"), 6, 1, 4)]),
                          (1, 2, [e(mc("golden_apple"), 8, 1, 3), e(mc("diamond_chestplate"), 3, extra=ench), e(mc("diamond_boots"), 4, extra=ench), e(mc("trident"), 2), e(n("sea_pearl_core"), 4), e(mc("enchanted_golden_apple"), 1), e(n("icicle_blade"), 4, extra=ench)])],
        "captain_cabin": [(1, 2, [e(mc("spyglass"), 7), e(n("flare_gun"), 7), e(mc("compass"), 5), e(mc("clock"), 5), e(n("astrolabe_compass"), 2)]),
                          (3, 5, [e(mc("gold_ingot"), 10, 3, 9), e(n("flare"), 7, 2, 6), e(mc("emerald"), 8, 2, 8), e(mc("experience_bottle"), 7, 3, 8), e(mc("ender_pearl"), 5, 1, 4), e(mc("golden_apple"), 5, 1, 2), e(mc("diamond"), 5, 1, 3)]),
                          (1, 2, [brew(n("frost_resistance"), 7), brew(n("hearthfire"), 6), brew(mc("water_breathing"), 6), brew(mc("strength"), 4)]), (0, 1, [e(n("music_disc_the_infinite_cold"), 2), e(mc("name_tag"), 4), e(mc("saddle"), 3)])],
        # the light
        "lighthouse_pier": [(4, 7, [e(mc("cod"), 9, 3, 9), e(mc("string"), 8, 3, 9), e(mc("spruce_planks"), 7, 6, 16), e(mc("coal"), 9, 3, 10), e(n("harbor_storm_lantern"), 6, 1, 2), e(n("rope_net_bridge"), 5, 2, 6), e(mc("lead"), 5, 1, 2), e(mc("iron_nugget"), 8, 4, 14)]),
                            (0, 1, [e(mc("fishing_rod"), 7, extra=worn), e(mc("spruce_boat"), 6), e(n("flare"), 6, 1, 3)])],
        "lighthouse_cave": [(3, 5, [e(n("flare"), 9, 2, 5), e(mc("cooked_salmon"), 9, 2, 6), e(n("harbor_storm_lantern"), 8, 1, 2), e(mc("ladder"), 7, 4, 10), e(mc("emerald"), 7, 2, 6), e(n("fur_lined_boots"), 4)]),
                            (1, 1, [e(n("flare_gun"), 5), e(mc("golden_apple"), 5), brew(mc("water_breathing"), 6), brew(n("frost_resistance"), 6)])],
        "lighthouse_store": [(4, 7, [e(mc("coal"), 11, 4, 14), e(mc("honeycomb"), 8, 3, 9), e(mc("copper_ingot"), 9, 3, 10), e(mc("glass"), 7, 3, 9), e(mc("string"), 7, 2, 7), e(n("clockwork_scrap"), 7, 2, 6), e(n("harbor_storm_lantern"), 6, 1, 2), e(mc("iron_ingot"), 8, 2, 6)]),
                             (0, 1, [e(n("clockwork_brass"), 6, 1, 4), e(mc("iron_axe"), 5, extra=worn), e(n("stormproof_wax_lantern"), 6, 1, 2)])],
        "lighthouse_kitchen": [(4, 7, [e(mc("bread"), 10, 2, 6), e(mc("baked_potato"), 9, 3, 8), e(mc("cooked_cod"), 9, 2, 7), e(n("hot_cocoa_mug"), 9, 1, 3), e(n("gingerbread_cookie"), 8, 3, 9), e(mc("beetroot_soup"), 5), e(n("marshmallow"), 7, 2, 6)]),
                               (0, 1, [e(mc("golden_carrot"), 6, 2, 6), e(n("mint_rush_tonic"), 5), e(n("roast_goose"), 5)])],
        "lighthouse_bunks": [(3, 5, [e(n("thermal_knit_yarn"), 9, 2, 6), e(n("festive_scarf"), 7), e(n("red_pom_pom_beanie"), 5), e(mc("book"), 8, 1, 3), e(mc("emerald"), 7, 1, 5), e(mc("candle"), 8, 1, 4), e(n("fur_lined_trousers"), 4), e(mc("leather"), 7, 2, 6)]),
                             (0, 1, [e(n("music_disc_midnight_aurora"), 3), e(n("winter_charm"), 3), e(mc("name_tag"), 5)])],
        "lighthouse_charts": [(3, 5, [e(mc("paper"), 10, 3, 10), e(mc("map"), 9, 1, 3), e(mc("ink_sac"), 8, 1, 5), e(mc("compass"), 7), e(mc("feather"), 7, 2, 6), e(mc("spyglass"), 6), e(mc("experience_bottle"), 6, 1, 5)]),
                              (1, 1, [e(mc("enchanted_book"), 8, extra=ench), e(mc("writable_book"), 4), e(mc("lapis_lazuli"), 6, 4, 12)])],
        "lighthouse_watch": [(3, 5, [e(n("aurora_dust"), 9, 3, 9), e(mc("candle"), 8, 2, 5), e(mc("gold_ingot"), 8, 2, 7), e(mc("bread"), 7, 1, 3), e(mc("experience_bottle"), 7, 2, 6), e(n("flare"), 7, 1, 4)]),
                             (1, 1, [e(n("hearthfire_blade"), 2), e(mc("golden_apple"), 6, 1, 2), e(mc("shield"), 4), e(mc("diamond"), 5, 1, 3), e(mc("crossbow"), 5, extra=ench)])],
        "lighthouse_lamp": [(3, 5, [e(n("aurora_dust"), 10, 6, 16), e(mc("diamond"), 8, 1, 4), e(mc("gold_ingot"), 9, 4, 12), e(mc("emerald"), 9, 4, 12), e(n("clockwork_brass"), 7, 2, 6)]),
                            (1, 2, [e(n("raw_aurora_star"), 9, 1, 3), e(mc("golden_apple"), 7, 1, 2), e(mc("diamond_helmet"), 4, extra=ench), e(mc("enchanted_book"), 6, extra=ench), e(n("aurora_upgrade_smithing_template"), 2)])],
        # the band that holds the rock
        "lighthouse_band": [(3, 6, [e(mc("arrow"), 10, 6, 18), e(mc("cooked_cod"), 9, 2, 6), e(n("frost_charge"), 7, 2, 7), e(n("aurora_dust"), 7, 1, 4), e(mc("iron_ingot"), 8, 1, 5), e(mc("bone"), 7, 1, 5), e(mc("emerald"), 6, 1, 4), e(n("rimed_hide"), 6, 2, 6)]),
                            (0, 1, [e(mc("iron_sword"), 6, extra=ench), e(mc("crossbow"), 6, extra=ench), e(n("frost_repeater"), 2), e(n("raw_aurora_star"), 4)])],
    }


def recipes(shaped) -> None:
    n = lambda s: f"{NS}:{s}"  # noqa: E731
    shaped("spectral_planks", ["L"], {"L": n("spectral_log")}, n("spectral_planks"), 4, group="planks")
    shaped("spectral_stairs", ["P  ", "PP ", "PPP"], {"P": n("spectral_planks")}, n("spectral_stairs"), 4, group="wooden_stairs")
    shaped("spectral_slab", ["PPP"], {"P": n("spectral_planks")}, n("spectral_slab"), 6, group="wooden_slab")
    shaped("spectral_fence", ["PSP", "PSP"], {"P": n("spectral_planks"), "S": "minecraft:stick"}, n("spectral_fence"), 3, group="wooden_fence", cat="misc")
    shaped("spectral_window", [" P ", "PGP", " P "], {"P": n("spectral_planks"), "G": "minecraft:glowstone"}, n("spectral_window"), 2)
    shaped("spectral_lantern", ["NNN", "NDN", "NNN"], {"N": "minecraft:iron_nugget", "D": n("aurora_dust")}, n("spectral_lantern"), 1, cat="misc")
    shaped("spectral_sail", ["WWW", "WDW", "WWW"], {"W": "minecraft:white_wool", "D": n("aurora_dust")}, n("spectral_sail"), 8)
    shaped("aurora_lamp_cradle", ["B B", "BGB", " B "], {"B": n("clockwork_brass"), "G": n("clockwork_block")}, n("aurora_lamp_cradle"), 1, cat="misc")


def tricorn() -> list[dict]:
    """The captain's hat as the crew's rig has it (tools/mobs/crew.py), at the size of a player's head: sixteen units are ten of its pixels."""
    k, y = 1.6, 15.3

    def part(key: str, a: tuple, size: tuple, turn: dict | None = None, pivot: tuple = (0, 0, 0)) -> dict:
        at = lambda p: [round(8 + k * p[0], 3), round(y + k * p[1], 3), round(8 + k * p[2], 3)]  # noqa: E731
        e = _box(key, tuple(at(a)), tuple(at([a[i] + size[i] for i in range(3)])))
        return e | ({"rotation": {"origin": at(pivot), **turn}} if turn else {})
    crown = ((8.6, -.6, 4.4, 4.0), (6.4, -2.6, -.6, 3.95), (4.2, -4.4, -2.6, 3.9))                                    # width, front, back, height: narrower where the sides meet
    out = [part("felt", (-w / 2, -.2, z0), (w, h + .2, z1 - z0)) for w, z0, z1, h in crown]
    out += [part("felt", (-w / 2, -.7, z0), (w, .9, z1 - z0)) for w, z0, z1 in ((12.4, 1.8, 5.2), (9.8, -1.2, 1.8), (7.2, -4.2, -1.2), (4.6, -7.4, -4.2))]                                   # the brim
    out += [part("snow", (-3.2, 3.98, -.2), (6.2, .18, 3.6)), part("snow", (-2.2, 3.93, -2.2), (4.0, .18, 2.0))]
    back = dict(x=12.0, y=0.0, z=0.0)
    out += [part("felt", (-7, -.4, 4.4), (14, 4.4, 1), back, (0, 0, 5)), part("gold", (-7.1, 4.0, 4.3), (14.2, .8, 1.2), back, (0, 0, 5))]
    for sx in (-1, 1):
        side = dict(x=0.0, y=25.0 * sx, z=-9.0 * sx)
        out += [part("felt", (sx * 6.2 - .5, -.4, -9.2), (1, 4.4, 15), side, (sx * 6.2, 0, 5)), part("gold", (sx * 6.2 - .6, 4.0, -9.3), (1.2, .8, 15.2), side, (sx * 6.2, 0, 5))]
    quill = dict(x=34.0, y=0.0, z=-12.0)
    out += [part("snow", (3.6, 2, -1), (.8, 6.8, 3.2), quill, (3.8, 2, 0)), part("ice", (3.7, 8.8, -.4), (.6, 1.5, 2.0), quill, (3.8, 2, 0))]
    return out


def extras(g) -> None:
    chart = g.generated_item("aurora_light_chart", f"{NS}:item/aurora_light_chart")
    g.w(os.path.join(g.ASSETS, "items", "aurora_light_chart.json"), {"model": {"type": "minecraft:model", "model": chart}})
    import sys
    sys.path.insert(0, os.path.join(g.ROOT, "tools", "textures"))
    import ghost
    marks = os.path.join(g.ASSETS, "textures", "map", "decorations")
    os.makedirs(marks, exist_ok=True)
    ghost.mark().save(os.path.join(marks, "aurora_light.png"))
    tx = {"felt": g.tex("tricorn_felt"), "gold": g.tex("relic_gold"), "ice": g.tex("relic_ice"), "snow": g.tex("tricorn_plume")}
    pose = lambda r=(0, 0, 0), t=(0, 0, 0), s=1.0: {"rotation": list(r), "translation": list(t), "scale": [s, s, s]}  # noqa: E731
    g.w(os.path.join(g.ASSETS, "models", "item", "captain_tricorn.json"), {"textures": {"particle": tx["felt"], **tx}, "elements": tricorn(), "gui_light": "side", "display": {
        "gui": pose((24, 215, 0), (0, -4.6, 0), 0.58), "ground": pose((0, 0, 0), (0, 0, 0), 0.4), "fixed": pose((0, 0, 0), (0, -6, 0), 0.6), "head": pose(),
        "thirdperson_righthand": pose((60, 180, 0), (0, -1, 0), 0.4), "thirdperson_lefthand": pose((60, 180, 0), (0, -1, 0), 0.4),
        "firstperson_righthand": pose((0, 200, 0), (1, 1, -1), 0.3), "firstperson_lefthand": pose((0, 200, 0), (1, 1, -1), 0.3)}})
    g.w(os.path.join(g.ASSETS, "items", "captain_tricorn.json"), {"model": {"type": "minecraft:model", "model": f"{NS}:item/captain_tricorn"}})
