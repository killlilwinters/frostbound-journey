"""The small pictures of the effects that the lands give: 18x18, one plain thing each, an edge in a darker shade of its own colour, light from the
top left, as the effects of the game itself are drawn."""
from __future__ import annotations

import math

from PIL import Image

SIZE = 18
Art = dict[tuple[int, int], tuple[int, int, int]]


def rgb(code: str) -> tuple[int, int, int]:
    return tuple(int(code[i:i + 2], 16) for i in (0, 2, 4))


def solid(inside, edge: str, tones: list[str]) -> Art:
    """A filled shape: its rim in the edge colour, the rest in three tones from the top left to the bottom right."""
    cells = {(x, y) for x in range(SIZE) for y in range(SIZE) if inside(x + .5, y + .5)}
    left, top = min(x for x, _ in cells), min(y for _, y in cells)
    far = max(x + y for x, y in cells) - left - top
    art = {}
    for x, y in cells:
        if any((x + a, y + b) not in cells for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))):
            art[x, y] = rgb(edge)
        else:
            art[x, y] = rgb(tones[min(len(tones) - 1, int((x + y - left - top) / far * len(tones)))])
    return art


def rows(at: tuple[int, int], key: dict[str, str], *lines: str) -> Art:
    return {(at[0] + x, at[1] + y): rgb(key[c]) for y, line in enumerate(lines) for x, c in enumerate(line) if c != "."}


def paint(*layers: Art) -> Image.Image:
    im = Image.new("RGBA", (SIZE, SIZE))
    for layer in layers:
        for (x, y), c in layer.items():
            if 0 <= x < SIZE and 0 <= y < SIZE:
                im.putpixel((x, y), (*c, 255))
    return im


STAR = ("..y..", ".yYy.", "yYWYy", ".yYy.", "..y..")
GOLD = {"y": "b9812c", "Y": "eec14f", "W": "fff6cf"}


def frost_sight() -> Image.Image:
    """The eye of night vision, only pale as ice, and what it looks out of is a star of frost."""
    lens = solid(lambda x, y: abs(y - 9) < 5.6 * (1 - ((x - 9) / 9.2) ** 2), "2b5f86", ["d9f3f8", "bfe3ee", "9fcfe2"])
    iris = solid(lambda x, y: math.hypot(x - 9, y - 9) < 4.2, "2b5f86", ["5da5cc", "4a8fbb", "3b7aa6"])
    return paint(lens, iris, rows((5, 5), {"d": "1c4463", "w": "a9dcee", "W": "ffffff"}, "...dd...", "..dwwd..", ".ddWWdd.", "dwWWWWwd", "dwWWWWwd", ".ddWWdd.", "..dwwd..", "...dd..."))


def starlight_step() -> Image.Image:
    """Two prints in the snow, and what twinkles in them."""
    key = {"e": "5b7fa8", "l": "e4f3fb", "m": "c3dcee"}
    left = (".eeee.", "elllme", "ellmme", "ellmme", "elmmme", ".emme.", ".emme.", "ellmme", "elmmme", ".eeee.")
    return paint(rows((1, 8), key, *left), rows((9, 0), key, *left), rows((2, 1), GOLD, *STAR), rows((11, 12), GOLD, *STAR))


def steaming_vigor() -> Image.Image:
    """A warm pool and three wisps above it."""
    pool = solid(lambda x, y: ((x - 9) / 8.4) ** 2 + ((y - 13.6) / 3.9) ** 2 < 1, "1f6f7a", ["7fdcd6", "57c4c4", "3ea9b0"])
    steam: Art = {}
    for middle, top in ((4.2, 2), (8.6, 0), (13, 2)):
        for y in range(top, top + 9):
            x = round(middle + 1.25 * math.sin((y - top) / 1.45))
            steam[x, y], steam[x + 1, y] = rgb("f4fafb"), rgb("b4c6cc")
    return paint(pool, rows((5, 12), {"w": "d6fbf6"}, "ww......", ".....www", "..ww....") , steam)


def well_rested_warmth() -> Image.Image:
    """The moon somebody slept under, and the warmth that is left in the morning."""
    moon = solid(lambda x, y: math.hypot(x - 8, y - 9) < 7.8 and math.hypot(x - 11.6, y - 7) > 6.1, "9a6a24", ["f8dc8a", "f0c562", "dca544"])
    fire = rows((9, 4), {"r": "a8431d", "o": "e0752a", "y": "f6b542", "w": "fde9a0"},
                "...r....", "..ror...", ".rooor..", ".royor.r", "royyoror", "royyyoor", "rywwyyor", ".rywwyr.", "..rrrr..")
    return paint(moon, fire)


def focused_mind() -> Image.Image:
    """An open book and the spark over it."""
    key = {"b": "6b3f26", "B": "8c5633", "p": "f1e6c8", "P": "d9c9a0", "g": "9c8a68"}
    book = rows((1, 8), key, ".bbbbbb.bbbbbb.", "bppppppbPpppppb", "bpgggppbPpggggb".replace("ggggb", "gggpb"), "bppppppbPpppppb", "bpggggpbPpgggpb", "bppppppbPpppppb", "bPPPPPpbPpPPPPb", "bbbbbbPbPbbbbbb", "BBBBBBbbbBBBBBB")
    return paint(book, rows((6, 1), GOLD, *STAR))


def thaw() -> Image.Image:
    """A drop of melted ice with the fire that melted it still inside."""
    def drop(x: float, y: float) -> bool:
        return math.hypot(x - 9, y - 11) < 6.2 or 1 < y < 11 and abs(x - 9) < (y - 1) * .56
    water = solid(drop, "2a648f", ["c4eaf5", "93cde6", "6fb2d6"])
    fire = rows((6, 7), {"r": "b24a1e", "o": "ea7d2c", "y": "f9bf49", "w": "fff0b0"}, "...o..", "..oo..", ".ooyo.", ".oyyo.", "oyywyo", "oywwyo", ".oyyo.")
    return paint(water, fire, rows((5, 8), {"w": "f2fcff"}, "w", "w"))


def crisp_air() -> Image.Image:
    """A leaf of glacier mint and the wind that carries it."""
    turn = math.sqrt(.5)

    def leaf(x: float, y: float) -> bool:
        along, across = ((x - 11.6) - (y - 5.9)) * turn, ((x - 11.6) + (y - 5.9)) * turn
        return abs(along) < 7.2 and abs(across) < 3.9 * (1 - (along / 7.2) ** 2) ** .8
    green = solid(leaf, "23685a", ["a4ecd2", "6fcfae", "4cae92"])
    vein = {(x, 17 - x): rgb("d6fbec") for x in range(7, 15)}
    wind = rows((0, 7), {"w": "eef6ff", "s": "93a9d4"},
                "..www.............", ".ws.sw............", ".w...w............", ".sw..w............", "..s.ww............", "...wwwwwwwwwwwww..", "...ssssssssssssw..",
                "......wwwwww...s..", ".....wssssss......", ".....w..w.........", ".....sww..........")
    return paint(green, vein, wind)


def icons() -> dict[str, Image.Image]:
    return {f.__name__: f() for f in (frost_sight, starlight_step, steaming_vigor, well_rested_warmth, focused_mind, thaw, crisp_air)}
