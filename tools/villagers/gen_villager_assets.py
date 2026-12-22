"""Winter village assets. Run with Python 3.13 -I and Pillow; no vanilla pixels are copied."""
from pathlib import Path
from tempfile import TemporaryDirectory
from zipfile import ZipFile
import json
import random

from PIL import Image, ImageDraw, ImageFont

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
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
        "sparkler": (["G", "N", "S"], dict(G=powder, N="minecraft:iron_nugget", S=stick), 2),
        "party_popper": (["PD", "GP"], dict(P=paper, G=powder, D="minecraft:yellow_dye"), 4),
        "flare_gun": (["III", " FP", "  P"], dict(I=iron, F="minecraft:flint_and_steel", P=planks), 1),
        "flare": (["R", "G", "P"], dict(R="minecraft:red_dye", G=powder, P=paper), 4),
    }
    for name, (pattern, key, count) in recipes.items():
        write(DATA / f"recipe/{name}.json", {
            "type": "minecraft:crafting_shaped", "key": key, "pattern": pattern,
            "result": {"id": "frostbound:" + name, "count": count},
        })
    for name in BLOCKS:
        write(DATA / f"loot_table/blocks/{name}.json", {
            "type": "minecraft:block",
            "pools": [{"condition": {"type": "minecraft:survives_explosion"},
                       "entries": [{"type": "minecraft:item", "name": "frostbound:" + name}], "rolls": 1}],
            "random_sequence": "frostbound:blocks/" + name,
        })
    for test, ticks in (("winter_villagers", 20), ("flare_burn", 1240)):
        write(DATA / f"test_instance/{test}.json", {
            "type": "minecraft:function", "environment": "minecraft:default", "function": "frostbound:" + test,
            "structure": "minecraft:empty", "max_ticks": ticks, "setup_ticks": 1, "required": True,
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
         sell("frostbound:hot_cocoa_mug", 1, 2), sell("frostbound:red_pom_pom_beanie", 3, uses=6)],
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
        [sell("frostbound:flare_gun", 14, uses=3), sell("minecraft:firework_rocket", 1, 6)],
        [rockets(5, 6, 3), sell("frostbound:flare", 4, 16)],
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
                "amount": min(3, len(keys)), "trades": keys, "random_sequence": f"frostbound:trade_set/{job}/level_{level}",
            })



# Three-shade ramps shared by the awning, the clothing, the token stacks and the items.
PALETTE = dict(zip(
    "kbcdfgGWhriRxnmtuopqsav",
    ("#291f2b", "#542f2d", "#784334", "#a3643e", "#ce9156", "#bd741c", "#f5c844", "#fff4d6",
     "#d5bda0", "#88132c", "#c52538", "#ef5050", "#193837", "#185a46", "#29855c", "#57b781",
     "#27425e", "#356e8d", "#51adc2", "#a1e3e2", "#62616c", "#a7b1bb", "#ff8c23")))
PREVIEWS = {}


def rect(im, x, y, w, h, color):
    im.paste(PALETTE[color], (x, y, x+w, y+h))


def pixels(im, x, y, *rows):
    for dy, row in enumerate(rows):
        for dx, color in enumerate(row):
            if color != ".":
                rect(im, x+dx, y+dy, 1, 1, color)


def cloth(im, box, ramp, seed=13):
    x, y, w, h = box
    rng = random.Random(seed)
    for row in range(h):
        for col in range(w):
            tone = rng.choice((0, 1, 1, 1, 1, 2))
            if (row == h-1 or col == 0) and rng.random() < 0.7:
                tone = 0
            rect(im, x+col, y+row, 1, 1, ramp[tone])


def save(im, path, label):
    path.parent.mkdir(parents=True, exist_ok=True)
    im.save(path)
    PREVIEWS[label] = im


def icons():
    designs = {
        "sparkler": (1, 0, [
            ".........G", ".....v...W..G", "......G..W.G", ".......WWWG..v", "....G.GWWWWGG",
            ".......GWWG", ".....v.aG.W.G", "......as..G", ".....as.....v", "....as", "...as",
            "..as", ".as", "as",
        ]),
        "party_popper": (1, 0, [
            ".........G..R", ".....t..GG....G", ".......W..q.i", "...G.ii..p..im", "......i.m.G..m",
            "....bGGb....t", "...bWrrGb.G", "...rGWWrGb", "..rRiGGWrGb", "..iRRirGGb",
            ".rGiiirrb", ".iWGrrb", "riiGb", "rib", "b",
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
    for name, (x, y, rows) in designs.items():
        im = Image.new("RGBA", (16, 16))
        pixels(im, x, y, *rows)
        save(im, ASSETS / f"textures/item/{name}.png", name)
        parent = "handheld" if name == "sparkler" else "generated"
        write(ASSETS / f"models/item/{name}.json", {
            "parent": "minecraft:item/" + parent, "textures": {"layer0": "frostbound:item/" + name},
        })
    for name in [*BLOCKS, *ITEMS]:
        category = "block" if name in BLOCKS else "item"
        write(ASSETS / f"items/{name}.json", {
            "model": {"type": "minecraft:model", "model": f"frostbound:{category}/{name}"},
        })


def workstation_textures():
    wood = Image.new("RGBA", (16, 16))
    for row in range(4):
        cloth(wood, (0, row*4, 16, 4), "cdf", row)
        rect(wood, 0, row*4+3, 16, 1, "b")
        rect(wood, (3+row*7) % 16, row*4, 1, 3, "c")
    canopy = Image.new("RGBA", (16, 16))
    for col in range(4):
        cloth(canopy, (4*col, 0, 4, 16), "riR" if col % 2 == 0 else "hWW", col+2)
    rect(canopy, 0, 14, 16, 1, "G")
    apron = wood.copy()
    cloth(apron, (2, 1, 12, 6), "xnm")
    pixels(apron, 3, 1, "....GG....", "G..WGGW..G", ".GGGWWGGG.", "...WGGW...", "..GG..GG..")
    rect(apron, 2, 6, 12, 1, "G")
    # Individual UV patches for red cloth, brass, paper, pine felt, wound fuse and striped rockets.
    detail = Image.new("RGBA", (16, 16))
    for idx, ramp in enumerate(("riR", "gGG", "hWW", "nmt", "bcd", "dfh", "ksa", "uop")):
        cloth(detail, (4*(idx % 4), 4*(idx // 4), 4, 4), ramp, idx)
    pixels(detail, 4, 0, "WGGg", "GWGg", "GGGg", "gggg")
    pixels(detail, 4, 4, "hfhf", "dfdf", "fhfh", "cddd")
    for x, colors in enumerate(("iR", "op", "mt", "Gg")):
        for row in range(8):
            for col in range(4):
                rect(detail, 4*x+col, 8+row, 1, 1, "W" if (col+row) % 4 == 1 else colors[col % 2])
    for name, im in (("market_timber", wood), ("striped_awning", canopy), ("fair_inlay", apron),
                     ("workstation_details", detail)):
        save(im, ASSETS / f"textures/block/{name}.png", name)


def workstations():
    workstation_textures()
    textures = {"particle": "frostbound:block/market_timber", "wood": "frostbound:block/market_timber",
                "detail": "frostbound:block/workstation_details", "front": "frostbound:block/fair_inlay",
                "awning": "frostbound:block/striped_awning"}
    patches = {"red": (0, 0), "gold": (4, 0), "paper": (8, 0), "green": (12, 0), "bark": (0, 4),
               "fuse": (4, 4), "steel": (8, 4), "candy": (0, 8), "blue": (4, 8), "mint": (8, 8)}

    def box(start, end, material="wood", front=False):
        w, h, d = (a-b for a, b in zip(end, start))
        faces = {}
        for side in ("north", "south", "east", "west", "up", "down"):
            top = side in ("up", "down")
            a, b = (w, d) if top else (w if side in ("north", "south") else d, h)
            texture = material
            if material in patches:
                texture = "detail"
                u, v = patches[material]
                a, b = min(4, a), min(4, b)
            elif material == "awning":
                u, v = start[0], 0 if top else 16-b
                if side in ("east", "west"):
                    u = 0
            else:
                u, v = 0, 0 if top else 16-b
            if side == "north" and front:
                texture, u, v, a, b = "front", 0, 0, 16, 8
            faces[side] = {"texture": "#" + texture, "uv": [u, v, u+a, v+b]}
        parts.append({"from": start, "to": end, "faces": faces})

    def finish(name):
        model = "frostbound:block/" + name
        write(ASSETS / f"models/block/{name}.json", {
            "parent": "minecraft:block/block", "textures": textures, "elements": parts,
        })
        write(ASSETS / f"blockstates/{name}.json", {
            "variants": {f"facing={side}": {"model": model, "y": i*90}
                         for i, side in enumerate(("north", "east", "south", "west"))},
        })
        parts.clear()

    parts = []
    box((1, 0, 3), (15, 7, 14), front=True)
    box((0, 7, 2), (16, 8, 15))
    for x in (1, 13):
        box((x, 8, 12), (x+2, 15, 14), "bark")
    box((0, 14, 0), (16, 15, 8), "awning")
    box((0, 15, 8), (16, 16, 16), "awning")
    for x in range(0, 16, 4):
        box((x, 12, 0), (x+4, 14, 1), "awning")
        box((x+1, 11, 0), (x+3, 12, 1), "awning")
    for x, paper in ((3, "red"), (8, "green")):
        box((x, 8, 7), (x+4, 11, 11), paper)
        box((x+1, 8, 6.95), (x+2, 11.05, 11.05), "gold")
    finish("winter_market_stall")

    for x in (1, 12):
        for z in (1, 12):
            box((x, 0, z), (x+3, 9, z+3), "bark")
    box((1, 6, 1), (15, 9, 15))
    box((0, 9, 0), (16, 11, 16))
    for x, z, stripe in ((2, 10, "candy"), (5, 8, "mint"), (7, 11, "blue")):
        box((x, 11, z), (x+2, 14, z+2), stripe)
        box((x-0.5, 14, z-0.5), (x+2.5, 15, z+2.5), "red")
        box((x+0.5, 15, z+0.5), (x+1.5, 16, z+1.5), "gold")
    for y in (11, 13.5):
        box((11, y, 4), (15, y+0.5, 8), "bark")
    box((11.5, 11.5, 4.5), (14.5, 13.5, 7.5), "fuse")
    box((4, 11, 2), (10, 11.2, 6), "paper")
    finish("firework_workbench")

    box((1, 0, 1), (15, 2, 15))
    box((3, 2, 3), (13, 10, 13), front=True)
    box((0, 10, 0), (16, 11, 16), "gold")
    box((0, 11, 0), (16, 12, 16), "green")
    for x, z, height in ((2, 5, 3), (5, 7, 2), (4, 10, 1)):
        for layer in range(height):
            y = 12+layer
            box((x, y, z), (x+3, y+0.5, z+3), "red")
            box((x, y+0.5, z), (x+3, y+1, z+3), "gold")
    box((10, 12, 5), (15, 13, 10), "bark")
    box((10.5, 13, 5.5), (14.5, 14, 9.5), "gold")
    box((11, 14, 6), (14, 15, 9), "gold")
    box((12, 15, 7), (13, 16, 8), "steel")
    finish("croupier_podium")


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
                save(im, path, f"{mob}/{job}")
                write(path.with_suffix(".png.mcmeta"), {"villager": {"hat": "full"}})


def contact_sheet():
    sheet = Image.new("RGB", (2208, 1384), "#111c2c")
    draw = ImageDraw.Draw(sheet)
    font = ImageFont.load_default(size=20)
    draw.text((28, 18), "FROSTBOUND    /    WINTER VILLAGERS                                      8x   PIXEL STUDIES",
              fill="#f8d477", font=ImageFont.load_default(size=28))

    def tile(label, x, y):
        im = PREVIEWS[label]
        w, h = im.width*8, im.height*8
        draw.rectangle((x, y, x+w-1, y+h-1), fill="#253647")
        for r in range(0, h, 32):
            for c in range((r // 32 % 2)*32, w, 64):
                draw.rectangle((x+c, y+r, x+c+31, y+r+31), fill="#293d50")
        sheet.paste(im.resize((w, h), Image.Resampling.NEAREST), (x, y),
                    im.getchannel("A").resize((w, h), Image.Resampling.NEAREST))
        draw.text((x, y+h+6), label.replace("_", " "), font=font, fill="#d3e9ea")

    tile("villager/snow", 32, 76)
    for col, job in enumerate(JOBS):
        tile("villager/" + job, 576+544*col, 76)
        tile("zombie_villager/" + job, 576+544*col, 635)
    for idx, label in enumerate([*ITEMS, "market_timber", "striped_awning", "fair_inlay", "workstation_details"]):
        tile(label, 32+270*idx, 1200)
    # Show the eight-pixel-wide front islands together, at the same scale as the UV sheets.
    draw.text((36, 668), "HOODS AND TORSOS", font=font, fill="#f8d477")
    for idx, job in enumerate(["snow", *JOBS]):
        im = PREVIEWS["villager/" + job]
        for y, region in ((744, (40, 8, 48, 18)), (824, (6, 44, 14, 64))):
            crop = im.crop(region)
            crop = crop.resize((64, crop.height*8), Image.Resampling.NEAREST)
            sheet.paste(crop, (65+124*idx, y), crop)
    (HERE / "previews").mkdir(exist_ok=True)
    sheet.save(HERE / "previews/winter_villagers_8x.png")


if __name__ == "__main__":
    names_and_tags()
    recipes_and_loot()
    trades()
    icons()
    workstations()
    outfits()
    contact_sheet()
