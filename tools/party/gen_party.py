"""The last hour of the year: countdown clock, firework rack, sparks, confetti and three records.

Run with Python -I, then run tools/assets/gen_assets.py to merge the lang, tag and sound fragments.
"""
import json
import random
import sys
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
sys.path.insert(0, str(ROOT / "tools/assets"))
from boxmodel import box  # noqa: E402
sys.path.insert(0, str(ROOT / "tools/textures"))
import surfaces  # noqa: E402

DATA = ROOT / "src/main/resources/data/frostbound"
ART = ROOT / "src/main/resources/assets/frostbound"
FB, MC = "frostbound:", "minecraft:"
TURNS = {"north": {}, "east": {"y": 90}, "south": {"y": 180}, "west": {"y": 270}}
# Shared with the brass block, so that the clock looks made of the same metal.
BRASS = ("#735730", "#866739", "#93723f", "#a5834b", "#b49258", "#be9d64")
OAK = ("#291a0c", "#301e0e", "#3a2411", "#3e2912", "#492f17", "#4f3218")
SPRUCE = ("#553a1f", "#5a4424", "#70522e", "#7a5a34", "#82613a", "#886539")
# Title, comparator output, and the label with its colors: each has a pattern of its own, so that no two are mistaken for each other. The dot in the middle is the hole.
RECORDS = {
    "midnight_aurora": ("Midnight Aurora", 14, ("..aab..", ".abxcc.", "..bcc.."), dict(a="#8fc9b0", b="#4f988a", c="#7b62a6")),  # a wave of green and violet
    "peppermint_waltz": ("Peppermint Waltz", 10, ("..abb..", ".abxba.", "..bba.."), dict(a="#e0d3c4", b="#b0443f")),  # a swirl
    "clockwork_toybox": ("Clockwork Toybox", 12, (".abbba.", "abbxbba", ".aabaa."), dict(a="#a5834b", b="#d0ad6c")),  # one full plate
    "dies_irae_in_frost": ("Dies Irae in Frost", 15, ("..aaa..", ".aaxbb.", "..bbb.."), dict(a="#5b4680", b="#c9a75c")),  # two halves
    "the_infinite_cold": ("The Infinite Cold", 13, ("...a...", "aabxbaa", "...a..."), dict(a="#a9c3dc", b="#5b7fbe")),  # a snow star
    "waltz_of_the_clockwork_pines": ("Waltz of the Clockwork Pines", 11, ("...a...", "..axa..", ".bbbbb."), dict(a="#6f9a58", b="#b79a5c")),  # a fir
    "the_keeper_of_the_seal": ("The Keeper of the Seal", 15, (".aaaaa.", "a..x..a", ".aaaaa."), dict(a="#5fa9c0")),  # a ring
    "eight_bells_under_ice": ("Eight Bells under Ice", 14, (".b.b.b.", "b.axa.b", ".b.b.b."), dict(a="#4f9c9c", b="#d2b768")),  # eight dots
    "symphony_of_cocoa_and_brass": ("Symphony of Cocoa & Brass", 9, ("..aaa..", ".bbxbb.", "..ccc.."), dict(a="#7a4c2e", b="#d9b98a", c="#a5834b")),  # three stripes
}


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


def rgb(text, alpha=255):
    return tuple(int(text[i:i + 2], 16) for i in (1, 3, 5)) + (alpha,)


def save(im, where):
    path = ART / "textures" / (where + ".png")
    path.parent.mkdir(parents=True, exist_ok=True)
    (surfaces.finish(im, path.stem) if where.startswith("block/") else im).save(path)


def grain(ramp, seed, size=(16, 16)):
    """Quiet noise that runs sideways, the way vanilla draws boards."""
    rng, im = random.Random(seed), Image.new("RGBA", size)
    for y in range(size[1]):
        x = 0
        while x < size[0]:
            tone, run = rng.choice(ramp), rng.randint(2, 5)
            for i in range(x, min(size[0], x + run)):
                im.putpixel((i, y), rgb(tone))
            x += run
    return im


def pixels(im, x, y, colours, *rows):
    for dy, row in enumerate(rows):
        for dx, c in enumerate(row):
            if c != ".":
                im.putpixel((x + dx, y + dy), rgb(colours[c]))


# ---------------------------------------------------------------- pictures

def clock_pictures():
    face = grain(("#1c1a1f", "#1f1d22", "#222026"), 4)
    for i in range(2, 14):                                       # the frame throws a shadow over the upper left edge
        for at in ((i, 2), (2, i)):
            face.putpixel(at, rgb("#151318"))
        for at in ((i, 13), (13, i)):
            face.putpixel(at, rgb("#29262d"))
    save(face, "block/countdown_clock_face")

    side = grain(OAK[2:], 9)
    for i in range(2, 14):
        for at in ((i, 2), (2, i)):
            side.putpixel(at, rgb(OAK[0]))
        for at in ((i, 13), (13, i)):
            side.putpixel(at, rgb(OAK[1]))
    metal = {"a": BRASS[1], "b": BRASS[3], "c": BRASS[5]}
    pixels(side, 4, 4, metal, "...cb...", ".b.cb.a.", "..bcba..", "ccccbbbb", "bbbbbaaa", "..abba..", ".a.ba.a.", "...ba...")
    save(side, "block/countdown_clock_side")

    back = grain(OAK[2:], 21)
    for y in (5, 9, 13):
        for x in range(16):
            back.putpixel((x, y), rgb(OAK[0]))
    pixels(back, 6, 6, metal, ".bc.", "a..b", "a..b", ".aa.")
    save(back, "block/countdown_clock_back")

    star = Image.new("RGBA", (16, 16))
    pixels(star, 3, 1, metal,
           "....c....", "....c....", "...ccb...", "cccccbbbb", ".bcccbba.", "..bcbba..", "..bbbaa..", ".bba.aaa.", ".b.....a.", "....b....", "....a....")
    save(star, "block/countdown_clock_star")

    lamp = Image.new("RGBA", (8, 8), (255, 255, 255, 255))
    for i in range(8):
        for at in ((i, 7), (7, i)):
            lamp.putpixel(at, (214, 214, 214, 255))
    save(lamp, "entity/clock_lamp")


def rack_pictures():
    front = grain(SPRUCE[2:], 31)
    for y in (9, 12):
        for x in range(16):
            front.putpixel((x, y), rgb(SPRUCE[0]))
    for x in (1, 14):                                            # the straps that hold the crate together
        for y in range(6, 13):
            front.putpixel((x, y), rgb(BRASS[2 if y % 3 else 4]))
    save(front, "block/firework_rack_side")

    top = grain(SPRUCE[2:], 33)
    for i in range(1, 15):
        for at in ((i, 1), (1, i), (i, 14), (14, i)):
            top.putpixel(at, rgb(SPRUCE[1]))
    for x in (3, 7, 11):
        for y in (3, 7, 11):
            for i, tone in enumerate(("#1d130a", "#241810", "#241810", "#2c1d12")):
                top.putpixel((x + i % 2, y + i // 2), rgb(tone))
            for i in (0, 1):
                top.putpixel((x + i, y - 1), rgb(SPRUCE[0]))
    save(top, "block/firework_rack_top")

    # Wrapped paper: slanting stripes, with a dark band where the string ties it.
    for name, dark, light in (("red", ("#8c2f2c", "#a33d37"), ("#cfc3b2", "#dcd1c0")),
                              ("blue", ("#33507a", "#3f6190"), ("#c4c9ce", "#d3d8dc")),
                              ("green", ("#3a5f36", "#487342"), ("#cbb06a", "#d8bf7c"))):
        paper, rng = Image.new("RGBA", (16, 16)), random.Random(name)
        for y in range(16):
            for x in range(16):
                paper.putpixel((x, y), rgb(rng.choice(dark if (x + y) % 4 < 2 else light)))
        save(paper, f"block/firework_paper_{name}")


def panel():
    """The settings screen, on the same grey plate as every other machine."""
    sheet, (w, h) = Image.new("RGBA", (256, 256)), (196, 156)
    fill, light, dark, edge = (198, 198, 198, 255), (255, 255, 255, 255), (85, 85, 85, 255), (0, 0, 0, 255)

    def rect(x0, y0, x1, y1, colour):
        sheet.paste(colour, (x0, y0, x1, y1))
    rect(2, 0, w - 2, h, edge)
    rect(0, 2, w, h - 2, edge)
    rect(1, 1, w - 1, h - 1, edge)
    rect(1, 2, w - 1, h - 2, fill)
    rect(2, 1, w - 2, h - 1, fill)
    rect(1, 2, 3, h - 3, light)
    rect(2, 1, w - 3, 3, light)
    rect(w - 3, 3, w - 1, h - 2, dark)
    rect(3, h - 3, w - 2, h - 1, dark)
    rect(3, 3, 4, 4, light)
    rect(w - 4, h - 4, w - 3, h - 3, dark)
    rect(8, 20, 188, 54, (55, 55, 55, 255))
    rect(9, 21, 188, 54, light)
    rect(9, 21, 187, 53, (28, 26, 31, 255))
    save(sheet, "gui/countdown_clock")


def particles():
    for i, rows in enumerate(((".#..", "###.", ".#..", "...."), ("##..", "##..", "....", "...."), ("....", ".##.", ".##.", "...."))):
        im = Image.new("RGBA", (4, 4))
        pixels(im, 0, 0, {"#": "#ffffff"}, *rows)
        save(im, f"particle/golden_spark_{i}")
    for i, rows in enumerate(((".###", ".###", ".==="), (".##.", ".##.", ".##.", ".==."), ("##..", ".##.", "..==", "...="), ("####", "===="))):
        im = Image.new("RGBA", (4, 4))
        pixels(im, 0, 0, {"#": "#ffffff", "=": "#d8d8d8"}, *rows)
        save(im, f"particle/confetti_{i}")
    write(ART / "particles/golden_spark.json", {"textures": [FB + f"golden_spark_{i}" for i in range(3)]})
    write(ART / "particles/confetti.json", {"textures": [FB + f"confetti_{i}" for i in range(4)]})


def discs():
    for name, (_, _, label, colors) in RECORDS.items():
        im = Image.new("RGBA", (16, 16))
        pixels(im, 0, 3, {"o": "#24222a", "v": "#3d3b44", "w": "#4d4b55", "u": "#17151b"},
               ".....ooooo......", "..ooovvvvvooo...", ".ovvvvwvwwvvvo..", "oovwwvvvvvvwvvo.", "ovwvvvvuvvvvwvo.", "oovwvvvvvvwwvvo.",
               "ouvvvwwvwvvvvuo.", ".uuuuvvvvvuuuu..", "..uuuuuuuuuuu...", ".....uuuuu......")
        pixels(im, 4, 6, {**colors, "x": "#17151b"}, *label)
        save(im, f"item/music_disc_{name}")
        write(ART / f"models/item/music_disc_{name}.json", {"parent": "minecraft:item/template_music_disc", "textures": {"layer0": FB + f"item/music_disc_{name}"}})
        write(ART / f"items/music_disc_{name}.json", {"model": {"type": "minecraft:model", "model": FB + f"item/music_disc_{name}"}})


# ---------------------------------------------------------------- models

def model(name, elements, particle, textures, **extra):
    write(ART / f"models/block/{name}.json", {"parent": "minecraft:block/block", **extra, "textures": {"particle": particle, **textures}, "elements": elements})


def item(name, target):
    write(ART / f"items/{name}.json", {"model": {"type": "minecraft:model", "model": FB + "block/" + target}})


def clock():
    parts = [box("wood", (0, 0, 0), (16, 2, 16), cull=("down",)), box("wood", (0, 14, 0), (16, 16, 16))]
    parts += [box("post", (x, 2, z), (x + 2, 14, z + 2), faces=("north", "south", "west", "east")) for x in (0, 14) for z in (0, 14)]
    parts += [box("side", (2, 2, 2), (14, 14, 14), faces=("north", "south", "west", "east"), north="face", south="back")]
    # Brass feet and capitals on the posts, half a pixel proud of them.
    for x in (0, 14):
        for z in (0, 14):
            for y in (2, 13):
                a, b = (x - 0.25, y, z - 0.25), (x + 2.25, y + 1, z + 2.25)
                parts.append({"from": list(a), "to": list(b), "faces": {f: {"uv": [2, 4, 5, 5] if f not in ("up", "down") else [2, 4, 4, 6], "texture": "#brass"}
                                                                       for f in ("north", "south", "west", "east", "up", "down")}})
    parts += [box("wood", (2, 16, 2), (14, 18, 14), faces=("up", "north", "south", "west", "east")),
              box("wood", (5, 18, 5), (11, 19, 11), faces=("up", "north", "south", "west", "east")),
              box("brass", (6, 19, 6), (10, 21, 10), faces=("up", "north", "south", "west", "east"))]
    star = {"uv": [3, 1, 12, 12], "texture": "#star"}
    parts += [{"from": [3.5, 19, 8], "to": [12.5, 30, 8], "faces": {"north": star, "south": star}, "shade_direction_override": "up"},
              {"from": [8, 19, 3.5], "to": [8, 30, 12.5], "faces": {"west": star, "east": star}, "shade_direction_override": "up"}]
    model("countdown_clock", parts, MC + "block/dark_oak_planks",
          dict(wood=MC + "block/dark_oak_planks", post=MC + "block/stripped_dark_oak_log", brass=FB + "block/brass_block",
               **{k: FB + "block/countdown_clock_" + k for k in ("face", "side", "back", "star")}),
          display={"gui": {"rotation": [30, 225, 0], "translation": [0, -2.25, 0], "scale": [0.48] * 3},
                   "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, -1.5, 0], "scale": [0.3] * 3},
                   "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, -1.5, 0], "scale": [0.3] * 3},
                   "fixed": {"translation": [0, -2, 0], "scale": [0.5] * 3}})
    write(ART / "blockstates/countdown_clock.json", {"variants": {f"facing={d}": {"model": FB + "block/countdown_clock", **turn} for d, turn in TURNS.items()}})
    item("countdown_clock", "countdown_clock")


def rack():
    crate = [box("wood", (x, 0, z), (x + 2, 3, z + 2)) for x in (1, 13) for z in (1, 13)]
    crate.append(box("side", (1, 3, 1), (15, 10, 15), up="top", down="wood"))
    # Nine holes; each step fills three more of them. Red, blue and green stand mixed.
    order = [((3, 3), "red"), ((11, 7), "blue"), ((7, 11), "green"), ((7, 3), "blue"), ((3, 11), "red"), ((11, 11), "red"),
             ((11, 3), "green"), ((3, 7), "green"), ((7, 7), "blue")]
    rockets = []
    for i, ((x, z), colour) in enumerate(order):
        top = 14 + (i * 5 % 3 == 0)
        rockets.append([box(colour, (x, 10, z), (x + 2, top, z + 2), faces=("north", "south", "west", "east", "up")),
                        {"from": [x + 0.5, top, z + 0.5], "to": [x + 1.5, top + 1, z + 1.5],
                         "faces": {f: {"uv": [4, 4, 5, 5], "texture": "#brass"} for f in ("north", "south", "west", "east", "up")}}])
    textures = dict(wood=MC + "block/spruce_planks", side=FB + "block/firework_rack_side", top=FB + "block/firework_rack_top", brass=FB + "block/brass_block",
                    **{c: FB + "block/firework_paper_" + c for c in ("red", "blue", "green")})
    particle = MC + "block/spruce_planks"
    parts = [{"when": {"facing": d}, "apply": {"model": FB + "block/firework_rack", **turn}} for d, turn in TURNS.items()]
    model("firework_rack", crate, particle, textures)
    for step in (1, 2, 3):
        third = [e for rocket in rockets[3 * step - 3:3 * step] for e in rocket]
        model(f"firework_rack_rockets_{step}", third, particle, textures)
        parts.append({"when": {"rockets": "|".join(str(n) for n in range(step, 4))}, "apply": {"model": FB + f"block/firework_rack_rockets_{step}"}})
    write(ART / "blockstates/firework_rack.json", {"multipart": parts})
    model("firework_rack_full", crate + [e for rocket in rockets for e in rocket], particle, textures)
    item("firework_rack", "firework_rack_full")


# ---------------------------------------------------------------- data

def data():
    for name in ("countdown_clock", "firework_rack"):
        write(DATA / f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [
            {"condition": {"type": "minecraft:survives_explosion"}, "entries": [{"type": "minecraft:item", "name": FB + name}], "rolls": 1}],
            "random_sequence": FB + "blocks/" + name})
    recipes = {
        "countdown_clock": ("redstone", ["BGB", "PCP", "PRP"], dict(B=FB + "clockwork_brass", G=MC + "bell", P=MC + "dark_oak_planks", C=MC + "clock", R=MC + "redstone")),
        "firework_rack": ("redstone", ["PPP", "SRS", "P P"], dict(P="#minecraft:planks", S=MC + "stick", R=MC + "redstone")),
    }
    for name, (category, pattern, key) in recipes.items():
        write(DATA / f"recipe/{name}.json", {"type": "minecraft:crafting_shaped", "category": category, "pattern": pattern, "key": key, "result": {"id": FB + name}})
    lengths = json.loads((HERE / "songs.json").read_text(encoding="utf-8")) if (HERE / "songs.json").exists() else {}
    for name, (_, comparator, *_) in RECORDS.items():
        write(DATA / f"jukebox_song/{name}.json", {"sound_event": FB + "music_disc." + name, "description": {"translate": "jukebox_song.frostbound." + name},
                                                  "length_in_seconds": lengths.get(name, 60.0), "comparator_output": comparator})
    for test, ticks, environment in (("countdown", 560, "minecraft:default"), ("midnight", 160, FB + "alone")):
        write(DATA / f"test_instance/{test}.json", {"type": "minecraft:function", "function": FB + test, "environment": environment,
                                                    "structure": "minecraft:empty", "max_ticks": ticks, "setup_ticks": 1, "required": True})
    write(ROOT / "tools/assets/tags/party.json", {"minecraft:mineable/axe": [FB + "countdown_clock", FB + "firework_rack"]})
    write(ROOT / "tools/assets/lang/party.json", {
        "block.frostbound.countdown_clock": "Countdown Clock",
        "block.frostbound.firework_rack": "Firework Rack",
        "frostbound.clock.start": "Start",
        "frostbound.clock.stop": "Stop",
        "frostbound.clock.wait": "Wait for Midnight",
        "frostbound.clock.wait.tooltip": "Strikes at midnight by the clock on your computer, and brings in the year if there is a new one",
        "frostbound.clock.new_year": "Happy New Year!",
        "frostbound.clock.midnight": "Midnight",
        "frostbound.clock.done": "The clock strikes!",
        "frostbound.clock.year.calendar": "Year %s (calendar)",
        "frostbound.clock.year.chosen": "Year %s (by hand)",
        "frostbound.clock.year.none": "No new year",
        "frostbound.clock.year.tooltip": "The next year comes from your computer's calendar. Click to leave it out, or pick any year with - and + (shift: ten at a time)",
        **{f"item.frostbound.music_disc_{name}": "Music Disc" for name in RECORDS},
        **{f"jukebox_song.frostbound.{name}": f"The Frostbound Journey - {title}" for name, (title, *_) in RECORDS.items()},
        "subtitles.frostbound.block.countdown_clock.toll": "Clock strikes",
        "subtitles.frostbound.block.countdown_clock.peal": "Bells ring in the year",
        "subtitles.frostbound.block.countdown_clock.tick": "Clock ticks",
        "subtitles.frostbound.item.party_popper.pop": "Party popper bangs",
    })


if __name__ == "__main__":
    clock_pictures()
    rack_pictures()
    panel()
    particles()
    discs()
    clock()
    rack()
    data()
    print("party assets written")
