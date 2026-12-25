"""Pictures for the Citadel. Few shades of nearly the same brightness, no outlines (docs/DEV_NOTES.md, "Looking like Minecraft")."""
import json
import math
import sys
from pathlib import Path
from random import Random

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "textures"))
import surfaces  # noqa: E402


def rgb(h, a=255):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5)) + (a,)


def grain(size, ramp, seed, step=0.62):
    rng = Random(seed)
    im = Image.new("RGBA", (size, size))
    for x in range(size):
        for y in range(size):
            i = (len(ramp) - 1) / 2 + rng.gauss(0, step)
            im.putpixel((x, y), rgb(ramp[max(0, min(len(ramp) - 1, round(i)))]))
    return im


def belt():
    """Sixteen frames of dark webbing with a slat every four pixels, moving towards the top."""
    web, slat = ["#3a3632", "#413c37", "#474139"], ["#54493c", "#5d5143", "#66594a"]
    cloth, bars = grain(16, web, 3), grain(16, slat, 4)
    strip = Image.new("RGBA", (16, 256))
    for f in range(16):
        for y in range(16):
            src = (y + f) % 16
            for x in range(16):
                strip.putpixel((x, f * 16 + y), (bars if src % 4 == 0 else cloth).getpixel((x, src)))
    return strip


RUNES = (["...#....", "..###...", ".#.#.#..", "...#....", ".#.#.#..", "..###...", "...#...."],
         ["#.....#.", ".#...#..", "..#.#...", "...#....", "..#.#...", ".#...#..", "#.....#."],
         ["..#.....", "..#.#...", "..##....", "..#.....", "..##....", "..#.#...", "..#....."])


def cage(rune=None):
    """Clear pale ice that runs on from block to block, some of it with a frost rune inside."""
    rng = Random(9)
    im = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            cloud = math.sin(x / 16 * math.tau) * math.sin(y / 16 * math.tau + 1.3)
            im.putpixel((x, y), rgb(rng.choice(["#94b8e0", "#9dc0e6", "#a7c8ea"]), int(66 + 16 * cloud + rng.randrange(14))))
    for x, y, n in ((2, 6, 4), (10, 13, 3), (12, 4, 2)):
        for i in range(n):
            im.putpixel(((x + i) % 16, (y - i) % 16), rgb("#d3e6f4", 125))
    for y, row in enumerate(RUNES[rune] if rune is not None else ()):
        for x, c in enumerate(row):
            if c == "#":
                im.putpixel((4 + x, 4 + y), rgb("#d2ecf4", 190))
    return im


def embers():
    im = grain(16, ["#201d1d", "#2a2524", "#332c2a", "#3c3330"], 5)
    rng = Random(6)
    for _ in range(20):
        x, y = rng.randrange(16), rng.randrange(16)
        im.putpixel((x, y), rgb(rng.choice(["#6d3a26", "#8a4527", "#a4552b"])))
    return im


LEAD = [(74, 57, 43), (82, 63, 47), (67, 52, 40)]
GLASS = (222, 178, 112), (232, 192, 126)                                               # at the bottom of a pane and at the top of it


def candlelit(beside, above, corner=False):
    """Old glass in lead, amber you can look through, thicker near the lead, with one soft streak as vanilla glass has it. A frame of two pixels where the window ends, a thin bar towards the block
    to the left and the one above where it goes on: the block there draws the next one. The five textures of JoinedGlassModel are this glass with and without neighbours."""
    rng = Random(21)
    lead = [[rng.choice(LEAD) for _ in range(16)] for _ in range(16)]
    grain = [[rng.uniform(-.025, .025) for _ in range(16)] for _ in range(16)]
    im = Image.new("RGBA", (16, 16))
    left, right = (0, 16) if beside else (1, 14)                                                                        # the last pixel of the bar before the pane, the first one behind it
    top, bottom = (0, 16) if above else (1, 14)
    for x in range(16):
        for y in range(16):
            if x <= left or x >= right or y <= top or y >= bottom or corner and min(x, 15 - x) < 2 and min(y, 15 - y) < 2:
                im.putpixel((x, y), (*lead[x][y], 255))
                continue
            near = min(x - left - 1, right - 1 - x, y - top - 1, bottom - 1 - y, 3)
            c = [a + (b - a) * (15 - y) / 15 for a, b in zip(*GLASS)]
            k = (.9, .98, 1.03, 1.05)[near] + grain[x][y]
            streak = (x - y) % 16 in (3, 4) or (x - y) % 16 == 7
            im.putpixel((x, y), (min(255, int(c[0] * k * 1.12)), min(255, int(c[1] * k * .97)), min(255, int(c[2] * k * .66)), (142, 116, 104, 100)[near] + (18 if streak else 0)))
    return im


def blocks(out):
    for name, beside, above, corner in (("", 0, 0, 0), ("_beside", 1, 0, 0), ("_above", 0, 1, 0), ("_corner", 1, 1, 1), ("_open", 1, 1, 0)):
        candlelit(beside, above, corner).save(out / f"candlelit_glass{name}.png")
    belt().save(out / "conveyor_belt.png")
    (out / "conveyor_belt.png.mcmeta").write_text(json.dumps({"animation": {"frametime": 2}}) + "\n", encoding="utf-8")
    for i in (None, 0, 1, 2):
        cage(i).save(out / f"santa_ice_cage{'' if i is None else i}.png")
    surfaces.finish(embers(), "dying_embers").save(out / "dying_embers.png")


# ------------------------------------------------------------------------------------------------- the fight and its spoils
def picture(rows, key, size=16):
    im = Image.new("RGBA", (size, size))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != ".":
                im.putpixel((x, y), rgb(key[c]))
    return im


ICE = dict(k="#2f4a63", d="#4f7391", m="#7ba3bd", l="#a3c4d5", w="#cfe2ea")
GOLD = dict(o="#7d5a22", g="#b08a3c", G="#d1ad5c", y="#ead08f", Y="#f6ebc4")


def scepter():
    """The king's staff, reforged: dark spruce bound in gold, a star held between two horns of ice."""
    return picture([
        "...........ll...",
        "........l..kdl..",
        ".......lk...kml.",
        "......lmk.G..kml",
        "......mdk.G...dm",
        "......mdkGYG..dm",
        "......dmGYYYG.dm",
        ".......dkGYG.kmd",
        ".......kdkG.kmd.",
        "......sgGdkdmd..",
        ".....sWogkddk...",
        "....sWb.k.......",
        "...sgo..........",
        "..sWb...........",
        ".sWb............",
        ".ob............."], {**ICE, **GOLD, "s": "#6b5137", "W": "#57402c", "b": "#3d2d20"})


def star():
    return picture([
        "................",
        ".......y........",
        ".......y........",
        "......GyG.......",
        "......GYG.......",
        ".....cyYyc......",
        "...GGyYWYyGG....",
        ".yyyYYWWWYYyyy..",
        "...GGyYWYyGG....",
        ".....vyYyv......",
        "......GYG.......",
        "......GyG.......",
        ".......y........",
        ".......y........",
        "................",
        "................"], {**GOLD, "W": "#fbf6e4", "c": "#7fb8a4", "v": "#9a8cbd"})


def crack():
    """Glowing hairlines running out from a broken corner; most of the picture is empty."""
    rng = Random(31)
    im = Image.new("RGBA", (16, 16))
    glow, core = ["#5f9dbb", "#6eacc6", "#7ebad0"], ["#a9d6e0", "#bfe2e8"]

    def run(x, y, a, length, main):
        for _ in range(length):
            a += rng.uniform(-.55, .55)
            x, y = x + math.cos(a), y + math.sin(a)
            if not (0 <= x < 16 and 0 <= y < 16):
                return
            im.putpixel((int(x), int(y)), rgb(rng.choice(core if main else glow)))
            if main and rng.random() < .55:
                sx, sy = int(x) + rng.choice((-1, 0, 1)), int(y) + rng.choice((-1, 0, 1))
                if 0 <= sx < 16 and 0 <= sy < 16 and not im.getpixel((sx, sy))[3]:
                    im.putpixel((sx, sy), rgb(rng.choice(glow), 190))
            if main and rng.random() < .22:
                run(x, y, a + rng.choice((-1, 1)) * rng.uniform(.6, 1.2), 5, False)
    for a in (.35, 1.5, 2.9, 4.4, 5.5):
        run(8, 8, a, 11, True)
    return im


def beam():
    """Streaks of cold running along the pylons' beams."""
    rng = Random(17)
    im = Image.new("RGBA", (16, 16))
    for x in range(16):
        base = rng.choice([(118, 170, 198), (142, 190, 211), (168, 208, 222), (196, 224, 232)])
        for y in range(16):
            k = 1 + .07 * math.sin((y + x * 5) / 16 * math.tau) + rng.uniform(-.03, .03)
            im.putpixel((x, y), (*(min(255, int(v * k)) for v in base), 255))
    return im


def hearthfire():
    return picture([
        "..................",
        ".........r........",
        "........rr........",
        "........rRr.......",
        ".......rRRr..r....",
        "....r..rRORr.rr...",
        "....rr.rROORrRr...",
        "...rRr.rROOORRr...",
        "...rRRrRROyOORRr..",
        "...rROORROyyOORr..",
        "..rRROOOOyyyOORr..",
        "..rRROOyyyYyyORr..",
        "..rRROyyYYYYyORr..",
        "...rROyyYYYYyORr..",
        "...rRROyYYYyORr...",
        "....rRROyyyORr....",
        ".....rrRRRRrr.....",
        ".................."], dict(r="#8a3a22", R="#b5552b", O="#d07f38", y="#e3ab57", Y="#f2dc9d"), 18)


def blessing():
    """His hat."""
    return picture([
        "..................",
        "........rrrr......",
        "......rrRRRRrr....",
        ".....rRRRRRRRRr...",
        "....rRRRhhRRRRRr..",
        "....rRRhRRRRRrRr..",
        "...rRRhRRRRRr.rRr.",
        "...rRRhRRRRRr.rRr.",
        "..rRRhRRRRRRr..ww.",
        "..rRRRRRRRRRRr.wWw",
        "..rRRRRRRRRRRrwWWw",
        ".swwwwwwwwwwwws.w.",
        "swWWWWWWWWWWWWws..",
        "swWWWWWWWWWWWWws..",
        "swwWWWWWWWWWWwws..",
        ".sswwwwwwwwwwss...",
        "...ssssssssss.....",
        ".................."], dict(r="#6e2323", R="#95302f", h="#ad4a45", s="#a9aeb2", w="#ccd1d3", W="#e6e8e8"), 18)
