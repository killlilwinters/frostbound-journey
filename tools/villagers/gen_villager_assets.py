"""Winter village assets. Run with Python 3.13 -I and Pillow; no vanilla pixels are copied."""
from pathlib import Path
from tempfile import TemporaryDirectory
from zipfile import ZipFile
import json
import random
import sys

import numpy as np
from PIL import Image, ImageColor

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
sys.path.insert(0, str(HERE.parent / "assets"))
sys.path.insert(0, str(HERE.parent / "textures"))
sys.path.insert(0, str(HERE))
import canyon  # noqa: E402
import soft  # noqa: E402
import surfaces  # noqa: E402
from boxmodel import brick as box, used  # noqa: E402
from books import book  # noqa: E402
from sweet_words import LORE  # noqa: E402

RES = ROOT / "src/main/resources"
ASSETS = RES / "assets/frostbound"
DATA = RES / "data/frostbound"
JAR = Path.home() / ".gradle/caches/neoformruntime/artifacts/minecraft_26.4.1_client.jar"
JOBS = {"winter_merchant": "Winter Merchant", "pyrotechnician": "Firework Pyrotechnician",
        "fair_croupier": "Fairground Croupier"}
BLOCKS = {"winter_market_stall": "Timber Market Stall", "firework_workbench": "Firework Workbench",
          "croupier_podium": "Croupier Podium"}
ITEMS = {"sparkler": "Sparkler", "party_popper": "Party Popper", "flare_gun": "Flare Gun", "flare": "Flare"}
TOKEN = "frostbound:festive_fair_token"
EMERALD = "minecraft:emerald"
RUMOURS = [
    "A Pillager paid me with a coin bearing the Frost King’s seal. Still cold, that one.",
    "They say the Frost King promised the Pillagers every village south of the ice.",
    "Two banners at the last outpost. One bore a crown of ice, the other a Pillager’s face.",
    "Dig beneath a Frost Raider outpost and you’ll find out why they call it Aurora Star.",
    "My sister followed an Aurora Star vein straight into the floor of a raider vault.",
    "The Pillagers have taken up mining. Every new outpost sits over a vein of Aurora Star.",
    "I heard sleigh bells behind the workshop bars. Santa’s still in there.",
    "The elves sent a letter sewn into a mitten. It says Santa’s caged in his own workshop.",
    "A reindeer keeps pawing at the workshop door. Someone inside keeps rattling a chain.",
    "Enjoy the fair while you can. After day three, the Legion stops keeping its distance.",
    "On the fourth morning we found Legion tracks right up to the village bell.",
    "Three days they watched from the treeline. On the fourth, the Legion marched into the square.",
]


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + "\n", encoding="utf-8", newline="\n")


def names_and_tags():
    lang = {"entity.frostbound.flare": "Signal Flare"}
    for category, names in (("block.frostbound", BLOCKS), ("item.frostbound", ITEMS),
                            ("entity.frostbound.villager", JOBS)):
        lang.update({f"{category}.{key}": value for key, value in names.items()})
    lang.update({f"chat.frostbound.croupier.{i}": f"<Fairground Croupier> {line}"
                 for i, line in enumerate(RUMOURS)})
    write(ROOT / "tools/assets/lang/villagers.json", lang)
    # gen_assets.py routes the "point_of_interest_type|" key to tags/point_of_interest_type; plain keys are block tags.
    write(ROOT / "tools/assets/tags/villagers.json", {
        "minecraft:mineable/axe": ["frostbound:" + name for name in BLOCKS],
        "point_of_interest_type|minecraft:acquirable_job_site": ["frostbound:" + name for name in JOBS],
    })


def lands():
    """Which clothes people wear in which land. Whoever is born or cured there is dressed that way, and the golem they call as well."""
    values = {"frostbound:" + path.stem: "minecraft:snow" for path in sorted((DATA / "worldgen/biome").glob("*.json"))}
    values["frostbound:praline_caramel_badlands"] = "frostbound:canyon"
    write(RES / "data/neoforge/data_maps/worldgen/biome/villager_types.json", {"values": {land: {"villager_type": people} for land, people in values.items()}})


def recipes_and_loot():
    planks, stick = "#minecraft:planks", "minecraft:stick"
    powder, paper = "minecraft:gunpowder", "minecraft:paper"
    gold, iron = "minecraft:gold_ingot", "minecraft:iron_ingot"
    recipes = {
        "winter_market_stall": (["RWR", "S S", "PPP"], dict(R="minecraft:red_wool", W="minecraft:white_wool",
                                                           S=stick, P=planks), 1),
        "firework_workbench": (["GFS", "PPP", "P P"], dict(G=powder, F="minecraft:firework_rocket",
                                                          S="minecraft:string", P=planks), 1),
        "croupier_podium": ([" G ", "PPP", " R "], dict(G=gold, P=planks, R="minecraft:red_wool"), 1),
        "sparkler": (["G", "N", "S"], dict(G=powder, N="minecraft:iron_nugget", S=stick), 1),
        "party_popper": (["PD", "GP"], dict(P=paper, G=powder, D="minecraft:yellow_dye"), 4),
        "flare_gun": (["III", " FP", "  P"], dict(I=iron, F="minecraft:flint_and_steel", P=planks), 1),
        "flare": (["R", "G", "P"], dict(R="minecraft:red_dye", G=powder, P=paper), 4),
    }
    for name, (pattern, key, count) in recipes.items():
        write(DATA / f"recipe/{name}.json", {
            "type": "minecraft:crafting_shaped", "category": "equipment" if name.startswith("flare") else "misc", "key": key, "pattern": pattern,
            "result": {"id": "frostbound:" + name, "count": count},
        })
    for name in BLOCKS:
        write(DATA / f"loot_table/blocks/{name}.json", {
            "type": "minecraft:block",
            "pools": [{"condition": {"type": "minecraft:survives_explosion"},
                       "entries": [{"type": "minecraft:item", "name": "frostbound:" + name}], "rolls": 1}],
            "random_sequence": "frostbound:blocks/" + name,
        })
    for test, ticks in (("winter_villagers", 20), ("flare_burn", 1240), ("village_piers", 20), ("life_children", 1500), ("life_stockings", 60), ("life_goods", 60), ("life_evening", 3600)):
        write(DATA / f"test_instance/{test}.json", {
            "type": "minecraft:function", "environment": "frostbound:gifts" if test == "life_evening" else "minecraft:default", "function": "frostbound:" + test,
            "structure": "frostbound:test/arena" if test in ("life_children", "life_stockings") else "minecraft:empty", "max_ticks": ticks, "setup_ticks": 1, "required": True,
        })


def stack(item, count=1):
    return {"id": item, "count": count}


def sell(item, price=1, count=1, uses=12):
    return stack(EMERALD, price), stack(item, count), uses


def buy(item, count, price=1):
    return stack(item, count), stack(EMERALD, price), 16


def prize(item, price, count=1, uses=8):
    return stack(TOKEN, price), stack(item, count), uses


def rockets(price, count, flight, currency=EMERALD):
    gold, red, green, white = 0xFFD148, 0xDA1939, 0x16AE5B, 0xFFFEF2
    bursts = [
        ("star", [gold, white], [red]), ("burst", [red, green], [gold, white]),
        ("large_ball", [white, gold, green], [red, gold]),
    ]
    if flight == 3:
        bursts.append(("star", [red, white, green], [white]))
    explosions = [dict(shape=shape, colors=colors, fade_colors=fade, has_trail=True, has_twinkle=True)
                  for shape, colors, fade in bursts]
    result = stack("minecraft:firework_rocket", count)
    result["components"] = {"minecraft:fireworks": {"flight_duration": flight, "explosions": explosions}}
    return stack(currency, price), result, 8


def trades():
    merchant = [
        [buy("minecraft:snowball", 16), sell("frostbound:gingerbread_cookie", 1, 6), sell("minecraft:sweet_berries", 1, 8),
         sell("frostbound:hot_cocoa_mug", 1, 2), sell("frostbound:red_pom_pom_beanie", 3, uses=6),
         sell("frostbound:porcelain_angel", 3, uses=6)],
        [sell("frostbound:roast_goose", 2, 2), sell("frostbound:peppermint_bark", 1, 4),
         sell("minecraft:rabbit_hide", 1, 4), buy("frostbound:ice_solstice_shard", 3, 2),
         sell("frostbound:festive_scarf", 2, uses=6), sell("frostbound:santa_hat", 4, uses=6), sell("frostbound:elf_cap", 4, uses=6),
         sell("frostbound:woolen_ear_flap_hat", 4, uses=6)],
        # Journeyman: the cold-weather outfit and the explorer map below.
        [sell("frostbound:fur_lined_parka", 12, uses=4), sell("frostbound:fur_lined_trousers", 10, uses=4),
         sell("frostbound:fur_lined_boots", 6, uses=4), sell("frostbound:snowshoes", 5, uses=6),
         sell("frostbound:fur_trapper_hat", 6, uses=6), sell("frostbound:mulled_cider", 2, 2),
         buy("frostbound:ruby_solstice_shard", 3, 2)],
        [sell("frostbound:sled", 12, uses=3), sell("minecraft:powder_snow_bucket", 4), sell("frostbound:crystal_berries", 2, 4),
         sell("frostbound:gingerbread_cookie", 2, 16), buy("frostbound:emerald_solstice_shard", 3, 2)],
        [sell("frostbound:starlight_fruit", 4, 3), sell("frostbound:roast_goose", 3, 6),
         buy("frostbound:gold_solstice_shard", 3, 2)],
    ]
    pyro = [
        [buy("minecraft:paper", 24), sell("frostbound:sparkler")],
        [buy("minecraft:gunpowder", 12), sell("frostbound:party_popper", 1, 4), sell("frostbound:snowball_grenade", 2, 3)],
        [sell("frostbound:flare", 2, 6), rockets(3, 4, 2)],
        [sell("frostbound:flare_gun", 14, uses=3), sell("minecraft:firework_rocket", 1, 6), sell("frostbound:firework_rack", 4, uses=6)],
        [rockets(5, 6, 3), sell("frostbound:flare", 4, 16), sell("frostbound:countdown_clock", 24, uses=2)],
    ]
    croupier = [
        [sell(TOKEN, 1, 4, 16), prize("frostbound:gingerbread_cookie", 1, 4, 16)],
        [(stack("minecraft:diamond"), stack(TOKEN, 12), 12), prize("frostbound:hot_cocoa_mug", 2)],
        [prize("minecraft:firework_rocket", 3, 4), prize("frostbound:party_popper", 2, 2)],
        [prize("frostbound:red_gift_block", 24, uses=4), rockets(10, 4, 2, TOKEN)],
        [prize("frostbound:gold_gift_block", 64, uses=2), rockets(16, 6, 3, TOKEN)],
    ]
    for job, levels in (("winter_merchant", merchant), ("pyrotechnician", pyro), ("fair_croupier", croupier)):
        for level, offers in enumerate(levels, 1):
            keys = []
            for wants, gives, uses in offers:
                buying = gives["id"] == EMERALD
                xp = (2, 10, 20, 30, 30) if buying else (1, 5, 10, 15, 30)
                key = f"{job}/{level}/" + wants["id"].split(":")[1] + "_" + gives["id"].split(":")[1]
                write(DATA / f"villager_trade/{key}.json", {
                    "wants": wants, "gives": gives, "max_uses": uses, "xp": xp[level-1],
                    "reputation_discount": 0 if job == "fair_croupier" else 0.05,
                })
                keys.append("frostbound:" + key)
            if job == "winter_merchant" and level in (3, 5):
                key = f"{job}/{level}/frost_raider_explorer_map"
                write(DATA / f"villager_trade/{key}.json", {
                    "wants": stack(EMERALD, 16 if level == 3 else 12), "additional_wants": stack("minecraft:compass"),
                    "gives": stack("frostbound:frost_raider_explorer_map"), "max_uses": 6, "xp": 10 if level == 3 else 30,
                    "reputation_discount": 0.2, "given_item_modifier": [
                        {"type": "minecraft:exploration_map", "destination": "#frostbound:on_frost_raider_maps",
                         "decoration": "frostbound:frost_raider_outpost", "search_radius": 6},
                        {"type": "minecraft:filtered", "item_filter": {"predicates": {"minecraft:map_id": {}}},
                         "on_fail": {"type": "minecraft:discard"}},
                    ],
                })
                keys.append("frostbound:" + key)
            assert len(keys) == len(set(keys))
            write(DATA / f"trade_set/{job}/level_{level}.json", {
                "amount": min(4 if (job, level) == ("winter_merchant", 1) else 3, len(keys)), "trades": keys, "random_sequence": f"frostbound:trade_set/{job}/level_{level}",
            })



def life():
    """What makes trading worth a second look: the pickaxe crystals can be cut with, maps to places far off, somebody who takes lollipops, and what people give away for nothing."""
    n = "frostbound:"
    enchant = lambda **levels: {"type": "minecraft:set_enchantments", "enchantments": {f"minecraft:{k}": v for k, v in levels.items()}}  # noqa: E731
    named = lambda key: {"type": "minecraft:set_name", "name": {"translate": key}, "target": "item_name"}  # noqa: E731

    def chart(destination, decoration, radius, zoom=2):
        return [{"type": "minecraft:exploration_map", "destination": destination, "decoration": decoration, "search_radius": radius, "zoom": zoom},
                {"type": "minecraft:filtered", "item_filter": {"predicates": {"minecraft:map_id": {}}}, "on_fail": {"type": "minecraft:discard"}}]

    def offer(key, wants, gives, uses, xp, also=None, modifier=None, discount=0.05):
        write(DATA / f"villager_trade/{key}.json", {"wants": wants, **({"additional_wants": also} if also else {}), "gives": gives, "max_uses": uses, "xp": xp, "reputation_discount": discount,
                                                    **({"given_item_modifier": modifier} if modifier else {})})
        return n + key

    merchant = {
        2: [offer("winter_merchant/2/small_pink_lollipop_emerald", stack(n + "small_pink_lollipop", 8), stack(EMERALD), 16, 10), offer("winter_merchant/2/small_green_lollipop_emerald", stack(n + "small_green_lollipop", 8), stack(EMERALD), 16, 10)],
        4: [offer("winter_merchant/4/emerald_crystal_cutters_pickaxe", stack(EMERALD, 22), stack("minecraft:iron_pickaxe"), 2, 15, stack(n + "ice_solstice_shard", 4), [enchant(silk_touch=1, unbreaking=2), named("item.frostbound.crystal_cutters_pickaxe")], 0.2)],
        5: [offer("winter_merchant/5/emerald_silk_touch_book", stack(EMERALD, 30), stack("minecraft:enchanted_book"), 2, 30, stack("minecraft:book"), [enchant(silk_touch=1)], 0.2),
            offer("winter_merchant/5/emerald_blue_gift_block", stack(EMERALD, 9), stack(n + "blue_gift_block"), 3, 30)],
    }
    for level, keys in merchant.items():
        path = DATA / f"trade_set/winter_merchant/level_{level}.json"
        old = json.loads(path.read_text(encoding="utf8"))
        write(path, old | {"trades": old["trades"] + keys})
    everywhere = {
        "farmer/level_2": [offer("farmer/2/small_red_lollipop_emerald", stack(n + "small_red_lollipop", 8), stack(EMERALD), 12, 10), offer("farmer/2/small_yellow_lollipop_emerald", stack(n + "small_yellow_lollipop", 8), stack(EMERALD), 12, 10)],
        "cartographer/level_3": [offer("cartographer/3/emerald_and_compass_frost_raider_outpost_map", stack(EMERALD, 14), stack(n + "frost_raider_explorer_map"), 12, 10, stack("minecraft:compass"), chart("#frostbound:on_frost_raider_maps", "frostbound:frost_raider_outpost", 6), 0.2)],
        "cartographer/level_5": [offer("cartographer/5/emerald_and_compass_aurora_light_map", stack(EMERALD, 18), stack(n + "aurora_light_chart"), 12, 30, stack("minecraft:compass"), chart("#frostbound:aurora_lighthouses", "frostbound:aurora_light", 8, 3), 0.2)],
        "wandering_trader/common": [offer(f"wandering_trader/emerald_{i}", stack(EMERALD, price), stack(n + i, count), uses, 1) for i, price, count, uses in (
            ("candy_cane_sprout", 1, 1, 8), ("snow_lichen", 1, 2, 8), ("small_purple_lollipop", 1, 2, 8), ("crystal_berries", 1, 3, 6), ("marshmallow", 1, 6, 6), ("starlight_fruit", 3, 1, 4), ("frostbell", 1, 1, 8), ("taper_candle_sapling", 5, 1, 4))],
        "wandering_trader/uncommon": [offer(f"wandering_trader/emerald_{i}", stack(EMERALD, price), stack(n + i, count), uses, 1) for i, price, count, uses in (
            ("red_ornament_glass", 1, 4, 6), ("gold_ornament_glass", 1, 4, 6), ("porcelain_angel", 5, 1, 2), ("music_box_cylinder", 6, 1, 2))],
    }
    for tag, keys in everywhere.items():
        write(RES / f"data/minecraft/tags/villager_trade/{tag}.json", {"values": keys})

    def thing(name, weight=1, lo=1, hi=1, key=None):
        mods = ([{"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi} if hi > lo else lo}] if hi > 1 else []) + ([named(key)] if key else [])
        return {"type": "minecraft:item", "name": name if ":" in name else "minecraft:" + name, "weight": weight, **({"modifier": mods} if mods else {})}

    def gift(path, pools, kind="gift"):
        write(DATA / f"loot_table/gameplay/{path}.json", {"type": "minecraft:" + kind, "pools": [{"entries": e, "rolls": {"type": "minecraft:uniform", "min": r[0], "max": r[1]} if isinstance(r, tuple) else r} for r, e in pools],
                                                          "random_sequence": f"frostbound:gameplay/{path}"})

    gift("childs_thanks", [(1, [thing("paper", 5, key="item.frostbound.childs_drawing"), thing("stick", 4, key="item.frostbound.very_good_stick"), thing("snowball", 3, key="item.frostbound.best_snowball"), thing("poppy", 2), thing("cornflower", 2),
                                thing(n + "crystal_berries", 2, 1, 2), thing("feather", 2), thing(n + "small_blue_lollipop", 2), thing(n + "toy_block_a", 1), thing("gold_nugget", 2, 1, 3), thing("emerald", 1)])])
    gift("village_present", [(1, [thing(n + "gingerbread_cookie", 5, 2, 4), thing(n + "marshmallow", 4, 2, 4), thing(n + "peppermint_bark", 4, 1, 3), thing(n + "hot_cocoa_mug", 3), thing("baked_potato", 3, 2, 4), thing(n + "string_lights", 2, 2, 4),
                                  thing(n + "thermal_knit_yarn", 2, 1, 2), thing("candle", 2, 1, 3), thing(n + "red_gift_block", 2), thing(n + "green_gift_block", 2), thing("emerald", 1, 1, 2), thing(n + "festive_scarf", 1), thing(n + "snowman_plushie", 1)])])
    gift("stocking", [((2, 3), [thing(n + "gingerbread_cookie", 5, 2, 4), thing(n + "small_red_lollipop", 4, 1, 3), thing(n + "small_green_lollipop", 4, 1, 3), thing("apple", 4, 1, 2), thing(n + "marshmallow", 4, 2, 5), thing(n + "toy_block_b", 3),
                                thing(n + "toy_block_d", 3), thing("gold_nugget", 3, 2, 6), thing("coal", 2)]),
                      (1, [{"type": "minecraft:loot_table", "value": "frostbound:gifts/treasure", "weight": 5}, thing("emerald", 5, 1, 3), thing(n + "party_popper", 4, 1, 2), thing(n + "sparkler", 4, 1, 3), thing(n + "raw_aurora_star", 1), thing("golden_carrot", 4, 1, 3),
                           thing("experience_bottle", 4, 1, 3), thing("name_tag", 1)])], "chest")
    heroes = {"winter_merchant": [thing(n + "roast_goose"), thing(n + "festive_scarf"), thing(n + "hot_cocoa_mug", 1, 2, 2)], "pyrotechnician": [thing("firework_rocket", 1, 2, 4), thing(n + "party_popper", 1, 2, 4), thing(n + "sparkler", 1, 2, 4)],
              "fair_croupier": [thing(n + "festive_fair_token", 1, 4, 10), thing(n + "caramel_apple", 1, 1, 2), thing(n + "red_gift_block")]}
    for job, things in heroes.items():
        gift(f"hero_of_the_village/{job}_gift", [(1, things)])
    write(RES / "data/neoforge/data_maps/villager_profession/raid_hero_gifts.json", {"values": {n + job: {"loot_table": f"{n}gameplay/hero_of_the_village/{job}_gift"} for job in heroes}})


def canyon_trades():
    """What only the people of the badlands deal in. The offers join the lists of the game and are kept to that dress by the merchant's looks,
    the way the game keeps an acacia boat to the savanna."""
    gazette = stack("minecraft:written_book")
    gazette["components"] = book("gulch_gazette", len(LORE["gulch_gazette"][2]))
    n = "frostbound:"
    offers = {
        "butcher": {1: [sell(n + "caramel_apple", 1, 3), sell(n + "hot_cocoa_mug", 1, 2)], 2: [sell("minecraft:cooked_beef", 1, 4), sell("minecraft:pumpkin_pie", 1, 4)],
                    3: [buy(n + "caramel_bucket", 1), buy("minecraft:sugar", 24)], 4: [sell(n + "peppermint_bark", 2, 6)], 5: [sell(n + "golden_truffle", 9, uses=4)]},
        "leatherworker": {1: [sell("minecraft:lead", 1, 2), buy("minecraft:hay_block", 5)], 2: [sell("minecraft:saddle", 6, uses=4), buy("minecraft:apple", 12)],
                          3: [sell("minecraft:copper_horse_armor", 5, uses=4), buy("minecraft:golden_carrot", 6)], 4: [sell("minecraft:iron_horse_armor", 9, uses=4)],
                          5: [sell("minecraft:golden_horse_armor", 14, uses=3)]},
        "shepherd": {1: [sell(n + "cocoa_ingot", 1, 3), sell("minecraft:lantern", 1, 1)], 2: [sell(n + "chocolate_bricks", 1, 16), sell(n + "white_chocolate_strata", 1, 16)],
                     3: [sell(n + "toasted_almond_rock", 1, 8), sell(n + "festive_scarf", 2, uses=6)], 4: [sell(n + "gilded_chocolate_bricks", 2, 8)], 5: [sell(n + "caramel_bucket", 3)]},
        "fletcher": {1: [sell("minecraft:arrow", 1, 16)], 2: [sell("minecraft:lead", 1, 2)], 3: [sell("minecraft:spectral_arrow", 2, 8), sell("minecraft:target", 2, 3)], 4: [sell("minecraft:spyglass", 5, uses=4)], 5: [sell(n + "candy_cane_arrow", 3, 4)]},
        "cleric": {1: [sell(n + "peppermint_essence", 1, 2), buy("minecraft:sugar", 24)], 2: [sell("minecraft:bone_meal", 1, 8), sell("minecraft:honey_bottle", 1, 2)], 3: [buy(n + "peppermint_essence", 9)],
                   4: [sell("minecraft:golden_carrot", 2, 5)]},
        "armorer": {1: [buy(n + "truffle_shard", 9), buy("minecraft:raw_gold", 5)], 2: [buy(n + "crystallized_sugar_shard", 8), buy("minecraft:raw_copper", 14)], 3: [sell(n + "truffle_shard", 2, 3), buy(n + "golden_truffle", 1, 5)],
                    4: [sell("minecraft:gold_ingot", 2, 3)]},
        "librarian": {1: [(stack(EMERALD), gazette, 6)], 2: [buy("minecraft:ink_sac", 5)], 4: [sell("minecraft:map", 1, 1)]},
    }
    for job, levels in offers.items():
        for level, listed in levels.items():
            keys = []
            for wants, gives, uses in listed:
                buying = gives["id"] == EMERALD
                key = f"canyon/{job}/{level}/" + wants["id"].split(":")[1] + "_" + gives["id"].split(":")[1]
                write(DATA / f"villager_trade/{key}.json", {
                    "wants": wants, "gives": gives, "max_uses": uses, "xp": ((2, 10, 20, 30, 30) if buying else (1, 5, 10, 15, 30))[level - 1], "reputation_discount": 0.05,
                    "merchant_predicate": {"type": "minecraft:entity_properties", "entity": "this", "predicate": {"minecraft:predicates": {"minecraft:villager/variant": "frostbound:canyon"}}},
                })
                keys.append("frostbound:" + key)
            assert len(keys) == len(set(keys))
            write(RES / f"data/minecraft/tags/villager_trade/{job}/level_{level}.json", {"values": keys})


# Three-shade ramps shared by the awning, the clothing, the token stacks and the items.
# The tones of vanilla's wool, wood and dyes, so that nothing here is louder than the blocks around it.
PALETTE = dict(zip(
    "kbcdfgGWhriRxnmtuopqsav",
    ("#2a2220", "#4a3524", "#684a2e", "#8a6641", "#b18e60", "#a87a2e", "#dcb452", "#ece5d3",
     "#c3b49b", "#7a2024", "#a02b2b", "#b8433c", "#24382c", "#2f5238", "#44714a", "#6b9468",
     "#2f4258", "#456a86", "#6e9db4", "#b5d0d6", "#5f6064", "#a3a9ad", "#dc8a35")))


def rect(im, x, y, w, h, color):
    im.paste(PALETTE[color], (x, y, x+w, y+h))


def pixels(im, x, y, *rows, colors=PALETTE):
    for dy, row in enumerate(rows):
        for dx, color in enumerate(row):
            if color != ".":
                im.paste(colors[color], (x+dx, y+dy, x+dx+1, y+dy+1))


def cloth(im, box, ramp, seed=13):
    """Five close tones between the ramp's three, in threads that run down the cloth; a little darker along the hem and the left seam."""
    x, y, w, h = box
    dark, mid, light = (np.array(ImageColor.getrgb(PALETTE[c])[:3], float) for c in ramp)
    tones = [mid + (dark - mid) * 0.62, mid + (dark - mid) * 0.30, mid, mid + (light - mid) * 0.26, mid + (light - mid) * 0.52]
    weave = soft.noise(f"cloth{seed}.{ramp}.{box}", "v" if h > 3 else "h", (h, w))
    for row in range(h):
        for col in range(w):
            v = 2 + weave[row, col] * 1.9 - (0.9 if row == h - 1 else 0) - (0.7 if col == 0 else 0)
            im.putpixel((x + col, y + row), tuple(int(round(c)) for c in tones[int(np.clip(round(v), 0, 4))]) + (255,))


def save(im, path):
    path.parent.mkdir(parents=True, exist_ok=True)
    if "item" in path.parts:
        im = surfaces.calm(im, path.stem)
    elif "block" in path.parts:
        im = surfaces.finish(im, path.stem)
    im.save(path)


# A fat paper tube with its mouth open, and three pieces of confetti.
POPPER = [
    "..........gg....",
    "...v..........y.",
    "...vv.........y.",
    ".......kkk......",
    "......kHYYk.....",
    ".....kRYDDYk....",
    ".....kRRYDDYk...",
    "....krCRRYDDYk..",
    "....kRrCRRYDYk..",
    "...kRRrCCRRYHk..",
    "...kRRRrcCRrk...",
    "..kCRRRrrcrk....",
    "..kcCRRrrkk.....",
    ".kRrccrkk.......",
    ".kRrrkk.........",
    "..kkk...........",
]
POPPER_COLORS = dict(k="#4a1316", R="#b8322f", r="#86211f", C="#e3d3b2", c="#b59c78", Y="#cf9c3a", H="#f0cf78", D="#4a2a1c", g="#5a9a4c", y="#e3b548", v="#8a5fa8")


def icons():
    designs = {
        "sparkler": (1, 0, [
            ".........G", ".....v...W..G", "......G..W.G", ".......WWWG..v", "....G.GWWWWGG",
            ".......GWWG", ".....v.aG.W.G", "......as..G", ".....as.....v", "....as", "...as",
            "..as", ".as", "as",
        ]),
        # Before it burns: a bare wire below, the grey powder above.
        "sparkler_unlit": (1, 0, [
            "", ".............c", "............cb", "...........cb", "..........cb", ".........cb", "........cb", ".......cb", "......as",
            ".....as", "....as", "...as", "..as", ".as", "as",
        ]),
        "flare_gun": (0, 1, [
            "..........kk..k", "....kkkrrRRRRRRk", "...kssRiiWWiiRRk",
            "...kaaiiiGGiirrk", "..ksssirrrrrrrrk", "..kakkssskkkkkk", ".kbddk..sk",
            ".kcdbk..k", "kbcGbkkkk", "kdcbbk", "kcbbk", "kbbbk", ".kkk",
        ]),
        "flare": (2, 1, [
            "........rR", ".......rRWG", "......rRWGGr", ".....khrRir", "....iWhhir", "...iRiWWr",
            "..rRiirb", ".rRiirb", "khiirb", "gGhrb", "bGGg", ".bg",
        ]),
    }
    for name, (x, y, rows) in [*designs.items(), ("party_popper", (0, 0, POPPER))]:
        im = Image.new("RGBA", (16, 16))
        pixels(im, x, y, *rows, colors=POPPER_COLORS if rows is POPPER else PALETTE)
        save(im, ASSETS / f"textures/item/{name}.png")
        parent = "handheld" if name.startswith("sparkler") else "generated"
        write(ASSETS / f"models/item/{name}.json", {
            "parent": "minecraft:item/" + parent, "textures": {"layer0": "frostbound:item/" + name},
        })
    # Lighting it takes the first point of durability.
    burning, cold = ({"type": "minecraft:model", "model": "frostbound:item/" + name} for name in ("sparkler", "sparkler_unlit"))
    write(ASSETS / "items/sparkler.json", {"model": {"type": "minecraft:condition", "property": "minecraft:damaged", "on_true": burning, "on_false": cold}})
    for name in [*BLOCKS, *(set(ITEMS) - {"sparkler"})]:
        category = "block" if name in BLOCKS else "item"
        write(ASSETS / f"items/{name}.json", {
            "model": {"type": "minecraft:model", "model": f"frostbound:{category}/{name}"},
        })


MATERIALS = {
    "wood": "minecraft:block/spruce_planks", "dark": "minecraft:block/dark_oak_planks", "post": "minecraft:block/stripped_spruce_log",
    "awning": "frostbound:block/striped_awning", "red": "minecraft:block/red_wool", "green": "minecraft:block/green_wool",
    "paper": "minecraft:block/white_wool", "brass": "frostbound:block/brass_block", "steel": "frostbound:block/worn_iron",
    "fuse": "minecraft:block/brown_wool", "powder": "minecraft:block/black_wool", "amber": "minecraft:block/yellow_terracotta",
    "red_rocket": "frostbound:block/firework_paper_red", "blue_rocket": "frostbound:block/firework_paper_blue",
    "green_rocket": "frostbound:block/firework_paper_green",
}


def awning():
    """Woven stripes, four pixels each: short threads a shade lighter or darker, row by row, like vanilla's wool."""
    im, rng = Image.new("RGBA", (16, 16)), random.Random(4)
    for stripe in range(4):
        tones = (("#8f2321", "#9d2826", "#a92f2a"), ("#d3d6d5", "#e0e3e2", "#eaecec"))[stripe % 2]
        for y in range(16):
            thread = rng.randrange(3)
            for x in range(4):
                if rng.random() < 0.45:
                    thread = min(2, max(0, thread + rng.choice((-1, 1))))
                im.putpixel((4*stripe + x, y), ImageColor.getrgb(tones[thread if y % 2 else min(thread, 1)]) + (255,))
    save(im, ASSETS / "textures/block/striped_awning.png")


def workstations():
    awning()
    stall = [box("wood", 1, 0, 3, 15, 7, 14), box("dark", 0, 7, 2, 16, 8, 15), box("dark", 1, 0, 2, 15, 1, 3)]
    stall += [box("post", x, 8, 12, x + 2, 15, 14) for x in (1, 13)]
    stall += [box("awning", 0, 14, 0, 16, 15, 8), box("awning", 0, 15, 8, 16, 16, 16), box("awning", 0, 12, 0, 16, 14, 1)]
    stall += [box("awning", x, 11, 0, x + 2, 12, 1) for x in (1, 5, 9, 13)]
    for x, paper in ((3, "red"), (8, "green")):
        stall += [box(paper, x, 8, 7, x + 4, 11, 11), box("amber", x + 1, 8, 6.95, x + 2, 11.05, 11.05)]

    bench = [box("post", x, 0, z, x + 3, 6, z + 3) for x in (1, 12) for z in (1, 12)]
    bench += [box("wood", 1, 6, 1, 15, 9, 15), box("dark", 0, 9, 0, 16, 11, 16)]
    for x, z, paper in ((2, 10, "red_rocket"), (5, 8, "green_rocket"), (7, 11, "blue_rocket")):
        bench += [box(paper, x, 11, z, x + 2, 15, z + 2), box("red", x, 15, z, x + 2, 16, z + 2)]
    bench += [box("wood", 11, y, 4, 15, y + 1, 8) for y in (11, 14)]
    bench += [box("fuse", 12, 12, 5, 14, 14, 7), box("paper", 4, 11, 2, 10, 11.25, 6), box("powder", 6, 11.25, 3, 8, 12, 5)]

    podium = [box("dark", 1, 0, 1, 15, 2, 15), box("wood", 3, 2, 3, 13, 9, 13), box("brass", 2, 9, 2, 14, 10, 14),
              box("dark", 0, 10, 0, 16, 12, 16, up="green")]
    for x, z, height in ((2, 5, 3), (6, 8, 2), (2, 9, 1)):
        for y in range(12, 12 + height):
            podium.append(box(("red", "amber", "paper")[(x + y) % 3], x, y, z, x + 3, y + 1, z + 3))
    podium += [box("dark", 10, 12, 5, 15, 13, 10), box("brass", 11, 13, 6, 14, 15, 9), box("steel", 12, 15, 7, 13, 16, 8)]

    for name, parts in (("winter_market_stall", stall), ("firework_workbench", bench), ("croupier_podium", podium)):
        model = "frostbound:block/" + name
        write(ASSETS / f"models/block/{name}.json", {
            "parent": "minecraft:block/block", "textures": used(parts, MATERIALS), "elements": parts,
        })
        write(ASSETS / f"blockstates/{name}.json", {
            "variants": {f"facing={side}": {"model": model, "y": i*90}
                         for i, side in enumerate(("north", "east", "south", "west"))},
        })


def hood(im, job):
    if job in ("snow", "winter_merchant"):
        ramp = "uop" if job == "snow" else "bcd"
        cloth(im, (40, 0, 8, 8), ramp)
        cloth(im, (32, 8, 32, 10), ramp)
        im.paste((0, 0, 0, 0), (41, 12, 47, 18))
        for x in (38, 47):
            cloth(im, (x, 11, 3, 7), "fhW")
        pixels(im, 39, 10, "hWW.hW.WWh", "WhWWWhWWhW", "hW......Wh")
        if job == "snow":
            pixels(im, 40, 8, "opqppqpo", "pqoqqoqp")
            for x in (34, 51, 58):
                pixels(im, x, 11, ".q.", "qWq", ".q.")
        else:
            pixels(im, 40, 8, "dcGddGcd", "cGdGGdGc")
        return

    cloth(im, (40, 0, 8, 8), "riR")
    cloth(im, (32, 8, 32, 5), "riR")
    if job == "pyrotechnician":
        for x in range(32, 64, 2):
            rect(im, x, 10, 1, 2, "r")
        rect(im, 32, 12, 32, 1, "r")
        rect(im, 32, 14, 32, 1, "k")
        pixels(im, 40, 13, "bGGbbGGb", "gWqggqWg", "gpukkuog", "bgg..ggb")
    else:
        cloth(im, (32, 11, 32, 2), "hWW")
        pixels(im, 45, 8, "RRir.", ".RRir", "..riR", "...WW", "..WhW", "...Wh")
        pixels(im, 39, 10, "nmt...", ".mRr..", "nnG...")


def jacket(im, job, zombie):
    # VillagerModel and ZombieVillagerModel share the outer jacket, opposite mirrored
    # sleeves and leg UVs. Only live villagers have a separate folded hand cube.
    ramp = {"snow": "uop", "winter_merchant": "bcd", "pyrotechnician": "kbc", "fair_croupier": "xnm"}[job]
    parka = job in ("snow", "winter_merchant")
    arm = ramp if job != "fair_croupier" else "hWW"
    cloth(im, (48, 22, 8, 4), arm)
    cloth(im, (44, 26, 16, 12 if zombie else 8), arm)
    cuff_y = 34 if zombie else 31
    cloth(im, (44, cuff_y, 16, 2), "fhW" if parka else "cgg")
    glove = "riR" if job == "snow" else "kbc"
    cloth(im, (44, cuff_y+2, 16, 2 if zombie else 1), glove)
    if not zombie:
        cloth(im, (44, 38, 16, 4), glove)
        cloth(im, (40, 42, 24, 4), glove)
        rect(im, 48, 42, 1, 4, "r" if job == "snow" else "k")
        if job == "snow":
            pixels(im, 44, 42, ".W....W.", "WWW..WWW", ".W....W.")
    cloth(im, (4, 22, 8, 4), "kbc")
    cloth(im, (0, 26, 16, 12), "kbc")
    rect(im, 0, 35, 16, 1, "d")
    rect(im, 0, 37, 16, 1, "k")
    cloth(im, (22, 20, 16, 6), ramp)
    cloth(im, (16, 26, 28, 12), ramp)
    cloth(im, (6, 38, 16, 6), ramp)
    if parka:
        cloth(im, (0, 44, 28, 20), ramp)
        cloth(im, (0, 61, 28, 3), "fhW")
        cloth(im, (9, 46, 2, 16), "hhW")
        for y in (49, 53, 57):
            pixels(im, 8, y, "bGgb")
        rect(im, 0, 54, 28, 2, "b")
        pixels(im, 8, 54, "gGGg", "gcdg")
        for x in (4, 13):
            pixels(im, x, 57, "hhh", "cdc", ".b.")
        scarf = "riR" if job == "snow" else "nmt"
        cloth(im, (0, 44, 28, 3), scarf)
        cloth(im, (11, 46, 2, 7), scarf)
        for y in (47, 50, 52):
            rect(im, 11, y, 2, 1, "W" if job == "snow" else "G")
        for x in range(1, 28, 4):
            pixels(im, x, 44, ".G.", "G.G")
    elif job == "pyrotechnician":
        # Copper rivets, leather straps, charred hem and a breast pocket of fuse lengths.
        cloth(im, (0, 44, 28, 16), "kbc")
        cloth(im, (5, 47, 10, 14), "bcd")
        pixels(im, 6, 44, "cdb..bdc", "cd....dc", "cd....dc", "cGddddGc", ".bccccb.")
        rect(im, 0, 54, 28, 2, "k")
        pixels(im, 7, 53, "ggg..s", "gbg.sg", "gggbbs", "....cc")
        pixels(im, 9, 56, ".R..G", ".vs.h", "gbbbg", "bcdcb", ".bbb.")
        pixels(im, 5, 58, "kk.b.....k", "kbb.....bb", "kkkbbkbkkk")
    else:
        cloth(im, (0, 44, 28, 14), "xnm")
        cloth(im, (0, 58, 28, 6), "kuu")
        rect(im, 0, 56, 28, 1, "g")
        pixels(im, 6, 44, "gWhWWhWg", "mGWWWWGm", "mGgWWgGm", "n.GhhG.n", "..mGGm..",
               "...gG...", "...x....", "...G....", "...x....", "...G....", ".G.x.GG.", "...G....")
        pixels(im, 6, 44, "gGgWWgGg", "gWWGGWWg", "gGgWWgGg")
        pixels(im, 20, 48, "...G....", "..GWG...", ".GGWGG..", "..GWG...", "...G....")
        for x in range(0, 28, 4):
            pixels(im, x, 60, "n..n", ".mm.", ".GG.")
    if zombie:
        # Worn, frayed outer edges while preserving the profession's silhouette.
        hem = 58 if job == "pyrotechnician" else 62
        for x, y in ((3, hem), (13, hem-1), (23, hem), (46, 35), (56, 36)):
            pixels(im, x, y, "bk", "k.")
            im.putpixel((x, y+1), (0, 0, 0, 0))


def outfits():
    with TemporaryDirectory() as temp, ZipFile(JAR) as jar:
        for mob in ("villager", "zombie_villager"):
            for job in ["snow", *JOBS]:
                if job == "snow" and mob != "villager":
                    continue
                # Use the stock layout for the 64x64 canvas and verify its hat/jacket UV islands.
                ref = "type/snow" if job == "snow" else "profession/librarian"
                source = jar.extract(f"assets/minecraft/textures/entity/{mob}/{ref}.png", temp)
                with Image.open(source) as template:
                    alpha = template.convert("RGBA").getchannel("A")
                    assert template.size == (64, 64) and alpha.crop((40, 8, 48, 18)).getbbox()
                    assert alpha.crop((6, 44, 14, 64)).getbbox()
                    im = Image.new("RGBA", template.size)
                hood(im, job)
                jacket(im, job, mob == "zombie_villager")
                root = ASSETS if job != "snow" else RES / "assets/minecraft"
                name = "type/snow" if job == "snow" else "profession/" + job
                path = root / f"textures/entity/{mob}/{name}.png"
                save(im, path)
                write(path.with_suffix(".png.mcmeta"), {"villager": {"hat": "full"}})
    for mob, undead in (("villager", False), ("zombie_villager", True)):
        for kind, im in (("type", canyon.adult(undead)), ("baby", canyon.child(undead))):
            path = ASSETS / f"textures/entity/{mob}/{kind}/canyon.png"
            save(im, path)
            write(path.with_suffix(".png.mcmeta"), {"villager": {"hat": "full"}})


if __name__ == "__main__":
    names_and_tags()
    lands()
    recipes_and_loot()
    trades()
    life()
    canyon_trades()
    icons()
    workstations()
    outfits()
    import subprocess
    import sys
    from pathlib import Path
    subprocess.run([sys.executable, "-W", "ignore", str(Path(__file__).resolve().parents[1] / "mobs/fights.py"), "--mend"], check=True)              # no two faces in one plane
