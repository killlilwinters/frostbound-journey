"""The Citadel's machines and people: block models, pictures, loot, recipes, texts and tags.

Run with Python -I, then run tools/assets/gen_assets.py to merge the lang and tag fragments.
"""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
sys.path[:0] = [str(HERE), str(ROOT / "tools/assets")]
import art  # noqa: E402
import folk  # noqa: E402
from boxmodel import box, turned  # noqa: E402

DATA = ROOT / "src/main/resources/data/frostbound"
ART = ROOT / "src/main/resources/assets/frostbound"
FB, MC = "frostbound:", "minecraft:"
SIDES = {"north": 0, "east": 90, "south": 180, "west": 270}


def write(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


def model(name, elements, particle, **textures):
    write(ART / f"models/block/{name}.json", {"parent": "minecraft:block/block", "textures": {"particle": particle, **textures}, "elements": elements})


def state(name, variants):
    write(ART / f"blockstates/{name}.json", {"variants": variants})


def ref(name, **turn):
    return {"model": f"frostbound:block/{name}", **turn}


def item(name, target=None):
    write(ART / f"items/{name}.json", {"model": {"type": "minecraft:model", "model": target or f"frostbound:block/{name}"}})


def machines():
    # The conveyor: a belt between brass rails, moving north in the model.
    belt = box("belt", (2, 1, 0), (14, 6, 16), faces=("up", "down", "north", "south"), down="frame", north="end", south="end")
    belt["faces"]["up"]["uv"] = [2, 0, 14, 16]
    model("toy_conveyor", [belt] + [box("rail", (x, 0, 0), (x + 2, 7, 16)) for x in (0, 14)], FB + "block/brass_block",
          belt=FB + "block/conveyor_belt", rail=FB + "block/brass_block", frame=MC + "block/exposed_cut_copper", end=FB + "block/conveyor_belt")
    state("toy_conveyor", {f"facing={d}": ref("toy_conveyor", **({"y": a} if a else {})) for d, a in SIDES.items()})
    item("toy_conveyor")

    # The gear's wheel is drawn by CitadelClient; the block model is the hub, and the item shows a small wheel.
    write(ART / "blockstates/clockwork_gear.json", {"variants": {"": ref("clockwork_gear")}})
    wood, copper, brass = "wood", "copper", "brass"
    wheel = [box(brass, (6, 6, 6), (10, 10, 10)), box(copper, (7, 7, 4), (9, 9, 12))]
    for angle in (0, 45):
        for a, b in (((7, 1, 7), (9, 15, 9)), ((1, 7, 7), (15, 9, 9))):
            wheel.append(box(wood, a, b) if not angle else turned(box(wood, a, b), "z", 45, (8, 8, 8)))
    for angle in (0, 45):
        for a, b in (((5, 13, 6), (11, 15, 10)), ((5, 1, 6), (11, 3, 10)), ((13, 5, 6), (15, 11, 10)), ((1, 5, 6), (3, 11, 10)),
                     ((7, 15, 6), (9, 16, 10)), ((7, 0, 6), (9, 1, 10)), ((15, 7, 6), (16, 9, 10)), ((0, 7, 6), (1, 9, 10))):
            e = box(brass if 16 in (a[0] + 1, b[0], b[1]) or 0 in a[:2] else copper, a, b)
            wheel.append(e if not angle else turned(e, "z", 45, (8, 8, 8)))
    model("clockwork_gear", wheel, FB + "block/brass_block", wood=MC + "block/stripped_spruce_log", copper=MC + "block/exposed_cut_copper", brass=FB + "block/brass_block")
    item("clockwork_gear")

    # The brazier: an iron basket on a short foot, coals inside, and a flame when someone has stoked it.
    basket = [box("iron", (5, 0, 5), (11, 2, 11)), box("iron", (7, 2, 7), (9, 6, 9)), box("iron", (4, 6, 4), (12, 7, 12))]
    for x0, z0, x1, z1 in ((3, 3, 13, 4), (3, 12, 13, 13), (3, 4, 4, 12), (12, 4, 13, 12)):
        basket.append(box("iron", (x0, 7, z0), (x1, 9, z1)))
        basket.append(box("iron", (x0, 11, z0), (x1, 12, z1)))
    for x in (2, 12):
        for z in (2, 12):
            basket.append(box("iron", (x, 7, z), (x + 2, 14, z + 2)))
    coals = box("coal", (4, 7, 4), (12, 11, 12), faces=("up", "north", "south", "east", "west"))
    model("hearth_brazier", basket + [coals], MC + "block/polished_blackstone", iron=MC + "block/polished_blackstone", coal=FB + "block/dying_embers")
    fire = [turned({"from": [1, 10, 8], "to": [15, 24, 8], "shade_direction_override": "up", "light_emission": 15, "faces": {
        s: {"uv": [0, 0, 16, 16], "texture": "#fire"} for s in ("north", "south")}}, "y", a, (8, 8, 8)) for a in (45, -45)]
    model("hearth_brazier_lit", basket + [coals] + fire, MC + "block/polished_blackstone",
          iron=MC + "block/polished_blackstone", coal=MC + "block/magma", fire=MC + "block/campfire_fire")
    state("hearth_brazier", {"lit=false": ref("hearth_brazier"), "lit=true": ref("hearth_brazier_lit")})
    item("hearth_brazier")

    # The bell hangs in a small spruce frame on a stone.
    bell = [box("stone", (2, 0, 2), (14, 2, 14)), box("wood", (2, 2, 7), (4, 14, 9)), box("wood", (12, 2, 7), (14, 14, 9)), box("beam", (1, 14, 6), (15, 16, 10)),
            box("bell", (7, 12, 7), (9, 14, 9)), box("bell", (5, 6, 5), (11, 12, 11)), box("bell", (4, 4, 4), (12, 6, 12))]
    model("waystone_bell", bell, MC + "block/gold_block", stone=MC + "block/polished_andesite", wood=MC + "block/spruce_log", beam=MC + "block/stripped_spruce_log", bell=FB + "block/brass_block")
    state("waystone_bell", {f"facing={d}": ref("waystone_bell", **({"y": a} if a else {})) for d, a in SIDES.items()})
    item("waystone_bell")

    for i in ("", 0, 1, 2):
        write(ART / f"models/block/santa_ice_cage{i}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{FB}block/santa_ice_cage{i}"}})
    state("santa_ice_cage", {"": [ref("santa_ice_cage", weight=9)] + [ref(f"santa_ice_cage{i}") for i in range(3)]})
    # Windows that look lit from inside, by day and by night.
    model("candlelit_glass", [{"from": [0, 0, 0], "to": [16, 16, 16], "light_emission": 11, "faces": {
        f: {"uv": [0, 0, 16, 16], "texture": "#all", "cullface": f} for f in ("up", "down", "north", "south", "east", "west")}}],
          FB + "block/candlelit_glass", all=FB + "block/candlelit_glass")
    # Neighbours share one frame: JoinedGlassModel picks the pieces when a chunk is drawn.
    state("candlelit_glass", {"": {"type": FB + "joined_glass", "texture": FB + "block/candlelit_glass", "light": 11}})
    item("candlelit_glass")

    # The chandelier hangs from a chain: a brass wheel, four candles and a crystal in the middle.
    lamp = [box("brass", (7, 9, 7), (9, 16, 9)), box("brass", (2, 5, 7), (14, 6, 9)), box("brass", (7, 5, 2), (9, 6, 14)),
            box("ice", (6, 1, 6), (10, 5, 10)), box("ice", (7, 0, 7), (9, 1, 9)), box("brass", (6, 6, 6), (10, 9, 10))]
    for x0, z0, x1, z1 in ((1, 1, 15, 3), (1, 13, 15, 15), (1, 3, 3, 13), (13, 3, 15, 13)):
        lamp.append(box("brass", (x0, 5, z0), (x1, 6, z1)))
    for x, z in ((1, 1), (13, 1), (1, 13), (13, 13)):
        lamp.append(box("wax", (x, 6, z), (x + 2, 10, z + 2)))
        lamp.append({"from": [x + .5, 10, z + .5], "to": [x + 1.5, 12, z + 1.5], "shade_direction_override": "up", "light_emission": 15,
                     "faces": {s: {"uv": [7, 5, 8, 7], "texture": "#flame"} for s in ("north", "south", "east", "west", "up")}})
    for e in lamp[3:5]:
        e["light_emission"] = 8
    model("solstice_chandelier", lamp, FB + "block/brass_block", brass=FB + "block/brass_block", ice=MC + "block/blue_ice",
          wax=MC + "block/bone_block_side", flame=MC + "block/glowstone")
    state("solstice_chandelier", {"": ref("solstice_chandelier")})
    item("solstice_chandelier")

    # Cracks of light in the hall's floor, turned at random so no two look the same.
    model("frost_crack", [{"from": [0, .3, 0], "to": [16, .3, 16], "shade_direction_override": "up", "light_emission": 12, "faces": {
        s: {"uv": [0, 0, 16, 16], "texture": "#crack"} for s in ("up", "down")}}], FB + "block/frost_crack", crack=FB + "block/frost_crack")
    state("frost_crack", {"": [ref("frost_crack", **({"y": a} if a else {})) for a in SIDES.values()]})

    for name, parent in (("solstice_scepter", "handheld"), ("solstice_star", "generated")):
        write(ART / f"models/item/{name}.json", {"parent": MC + "item/" + parent, "textures": {"layer0": FB + "item/" + name}})
        item(name, FB + "item/" + name)
    for picture, path in ((art.scepter, "item/solstice_scepter"), (art.star, "item/solstice_star"), (art.crack, "block/frost_crack"), (art.beam, "entity/frost_beam"),
                          (art.hearthfire, "mob_effect/hearthfire"), (art.blessing, "mob_effect/santas_blessing")):
        picture().save(ART / f"textures/{path}.png")
    art.blocks(ART / "textures/block")


NAMES = dict(clockwork_gear="Clockwork Gear", toy_conveyor="Toy Conveyor", hearth_brazier="Hearth Brazier", waystone_bell="Waystone Bell", santa_ice_cage="Rune-Etched Ice", candlelit_glass="Candlelit Glass",
             solstice_chandelier="Solstice Chandelier")


def data():
    for name in ("clockwork_gear", "toy_conveyor", "hearth_brazier", "waystone_bell", "candlelit_glass", "solstice_chandelier"):
        write(DATA / f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": FB + name}],
              "condition": {"type": "minecraft:survives_explosion"}}]})
    shaped("clockwork_gear", 1, [" B ", "BSB", " B "], B=FB + "clockwork_brass", S="minecraft:spruce_planks")
    shaped("toy_conveyor", 4, ["LLL", "B B"], L="minecraft:leather", B=FB + "clockwork_brass")
    shaped("hearth_brazier", 1, ["I I", "ICI", " I "], I="minecraft:iron_ingot", C="minecraft:coal_block")
    shaped("candlelit_glass", 8, ["GGG", "GTG", "GGG"], G="minecraft:glass", T="minecraft:candle")
    shaped("waystone_bell", 1, ["SSS", "SBS", "AAA"], S="minecraft:spruce_planks", B="minecraft:bell", A=FB + "aurora_star_ingot")
    shaped("solstice_chandelier", 1, [" B ", "CSC", "BBB"], B=FB + "clockwork_brass", C="minecraft:candle", S=FB + "ice_solstice_shard")
    folk.trades(write, DATA)
    lang = folk.lang() | {f"block.frostbound.{k}": v for k, v in NAMES.items()}
    lang["message.frostbound.waystone_bell"] = "The bell will call you back here."
    write(ROOT / "tools/assets/lang/citadel.json", lang)
    write(ROOT / "tools/assets/tags/citadel.json", {
        "minecraft:mineable/pickaxe": [FB + n for n in ("clockwork_gear", "toy_conveyor", "hearth_brazier", "waystone_bell", "solstice_chandelier")],
        "item|frostbound:festive_hats": [FB + n for n in ("santa_hat", "elf_cap", "red_pom_pom_beanie", "woolen_ear_flap_hat", "fur_trapper_hat")],
        "item|minecraft:swords": [FB + "solstice_scepter"],
        "frostbound:warmth_sources": [FB + "hearth_brazier"],
        "minecraft:wither_immune": [FB + "santa_ice_cage"], "minecraft:dragon_immune": [FB + "santa_ice_cage"]})


def shaped(name, count, pattern, **key):
    write(DATA / f"recipe/{name}.json", {"type": "minecraft:crafting_shaped", "pattern": pattern, "key": key, "result": {"id": FB + name, "count": count}})


if __name__ == "__main__":
    machines()
    data()
    import subprocess
    import sys
    from pathlib import Path
    subprocess.run([sys.executable, "-W", "ignore", str(Path(__file__).resolve().parents[1] / "mobs/fights.py"), "--mend"], check=True)              # no two faces in one plane
