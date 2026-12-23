"""Textures of the Sunken Frost Archives, the Apothecary Greenhouse Bog and the Frozen Lantern Fjord. Called by tale_textures.py."""
from __future__ import annotations

import math

from PIL import Image

from gen_textures import N, Color, foliage, four, from_mask, hx, lantern_item, lantern_sheet, mix, new, planks, put, rng_for, save, shade, strewn
from tale_textures import blade, grain, rings
from tale_textures_4_6 import film

SNOWLINE = (2, 2, 1, 2, 3, 2, 2, 1, 1, 2, 2, 3, 2, 1, 2, 2)
SNOW, SNOW_EDGE = hx("f3f7f8"), hx("dbe5ea")


def snowy_top(img: Image.Image, lift: int = 0) -> Image.Image:
    px = img.load()
    for x, deep in enumerate(SNOWLINE):
        for y in range(max(0, deep - lift)):
            px[x, y] = SNOW if y < deep - lift - 1 else SNOW_EDGE
    return img


# --------------------------------------------------------------------------- 7. Sunken Frost Archives
LEATHER = [hx("8f3530"), hx("3f5f86"), hx("4f7341"), hx("b08a3c"), hx("6d4b7a"), hx("7a5232"), hx("a8a08c")]


def shelves(name: str, frame: Image.Image) -> Image.Image:
    """Two rows of leather backs in a frame. The backs are as wide and as muted as those on the game's own shelves."""
    img = frame.copy()
    px = img.load()
    rng = rng_for(name)
    for top in (1, 9):
        x = 1
        while x < 15:
            wide = min(rng.choice((1, 2, 2, 2, 3)), 15 - x)
            c, low = rng.choice(LEATHER), rng.choice((0, 0, 0, 1))
            for y in range(top, top + 6):
                for k in range(wide):
                    if y < top + low:
                        px[x + k, y] = hx("2b2119")
                    else:
                        f = 1.12 if k == 0 and wide > 1 else 0.8 if k == wide - 1 and wide > 1 else 0.96
                        px[x + k, y] = shade(c, f)
            if wide > 1 and rng.random() < 0.7:
                for k in range(wide):
                    px[x + k, top + 1 + low] = mix(px[x + k, top + 1 + low], hx("e0c98e"), 0.55)
            x += wide
        for x in range(1, 15):
            if px[x, top + 5][3]:
                px[x, top + 5] = shade(px[x, top + 5], 0.8)
    return img


def shelf_frame(wood: tuple[str, ...]) -> Image.Image:
    img = new()
    px = img.load()
    rng = rng_for("shelf_frame" + wood[0])
    tones = [hx(c) for c in wood]
    for y in range(N):
        for x in range(N):
            if y in (0, 7, 8, 15) or x in (0, 15):
                px[x, y] = tones[2 if y in (0, 8) else 0 if y in (7, 15) else 1]
                if rng.random() < 0.18:
                    px[x, y] = tones[1]
    return img


def mossy_frame() -> Image.Image:
    img = shelf_frame(("5d615b", "747871", "8a8e86"))
    px = img.load()
    rng = rng_for("mossy_frame")
    for y in range(N):
        for x in range(N):
            if px[x, y][3] and rng.random() < 0.26:
                px[x, y] = rng.choice((hx("55703a"), hx("66824a"), hx("475f33")))
    return img


def moss_over(img: Image.Image) -> Image.Image:
    """Tufts that have crept over the backs from the shelf above."""
    px = img.load()
    for x, deep in ((1, 2), (2, 1), (13, 1), (14, 3)):
        for y in range(1, 1 + deep):
            px[x, y] = hx("5b7a3e") if (x + y) % 2 else hx("4a6433")
    for x, deep in ((1, 1), (5, 1), (14, 1)):
        for y in range(9, 9 + deep):
            px[x, y] = hx("5b7a3e") if (x + y) % 2 else hx("4a6433")
    return img


PARCHMENT = [hx("cdbb93"), hx("d8c8a2"), hx("e2d4b2"), hx("ebe0c4")]


def storybook(k: int) -> Image.Image:
    """Stone cut as smooth as parchment, with lines of small runes. Every texture has other words, and one of the four has a picture."""
    img = strewn("storybook", PARCHMENT, 34, 3)
    px = img.load()
    rng = rng_for(f"storybook_{k}")
    ink, faint = hx("7b6140"), hx("9f865e")
    for row in (2, 5, 8, 11, 14):
        x = 1 + rng.randrange(2)
        while x < 15:
            n = rng.randint(1, 4)
            for i in range(n):
                if x + i < 15 and not (k == 3 and 4 <= x + i <= 11 and 4 <= row <= 11):
                    px[x + i, row] = ink if rng.random() < 0.7 else faint
                    if rng.random() < 0.3:
                        px[x + i, row - 1] = faint
            x += n + 1
    if k == 3:                                                              # a fir with a star
        for y, half in ((5, 0), (6, 1), (7, 1), (8, 2), (9, 2), (10, 3)):
            for x in range(8 - half, 9 + half):
                px[x, y] = hx("6a7f4e") if (x + y) % 3 else hx("55693e")
        px[8, 11] = ink
        px[8, 4] = hx("c08a35")
    return img


INK, FAINT, RUBRIC, LEAF_GOLD, FIR, SKY_INK = hx("6f5636"), hx("9a8259"), hx("9c4438"), hx("c2923f"), hx("5d7450"), hx("6d86a0")


def spread() -> Image.Image:
    """The open storybook: two pages of four by five blocks. On the left a story begins with a red letter and a fir under a star, on the right somebody has drawn a castle on a cloud."""
    w, h = 4 * N, 5 * N
    img = Image.new("RGBA", (2 * w, h))
    ground = strewn("storybook", PARCHMENT[1:], 22, 3)
    for x in range(0, 2 * w, N):
        for y in range(0, h, N):
            img.paste(ground, (x, y))
    px = img.load()
    rng = rng_for("storybook_spread")

    def dot(x: int, y: int, c: Color) -> None:
        px[x, y] = c

    def line(x0: int, x1: int, y: int) -> None:
        x = x0
        while x < x1:
            n = rng.choice((2, 3, 3, 4, 5, 6))
            for i in range(x, min(x + n, x1)):
                dot(i, y, INK if rng.random() < 0.85 else FAINT)
                if rng.random() < 0.22:
                    dot(i, y - 1, FAINT)
            x += n + 1

    def frame(x0: int, y0: int, x1: int, y1: int) -> None:
        for x in range(x0, x1 + 1):
            dot(x, y0, LEAF_GOLD), dot(x, y1, LEAF_GOLD)
        for y in range(y0, y1 + 1):
            dot(x0, y, LEAF_GOLD), dot(x1, y, LEAF_GOLD)
        for x, y in ((x0, y0), (x1, y0), (x0, y1), (x1, y1)):
            dot(x, y, RUBRIC)

    # left page: a heading, the letter, eight lines, the picture, two lines more
    left, right = 5, w - 5
    for x in range(left + 12, right - 12):
        dot(x, 6, RUBRIC if x % 5 else LEAF_GOLD)
        if x % 3:
            dot(x, 5, RUBRIC)
    letter = ("########..", ".##....##.", ".##....##.", ".##....##.", ".#######..", ".##.......", ".##.......", ".##.......", "####......")
    for y, row in enumerate(letter):
        for x, c in enumerate(row):
            if c == "#":
                dot(left + 1 + x, 12 + y, RUBRIC)
    for k, y in enumerate(range(13, 42, 4)):
        line(left + 14 if y < 24 else left, right - (rng.randrange(4) if k % 3 else 12 if k == 6 else 0), y)
    x0, y0, x1, y1 = 14, 44, 49, 69
    for y in range(y0, y1):
        for x in range(x0, x1):
            dot(x, y, mix(px[x, y], SKY_INK, 0.42 if y < y1 - 6 else 0.05))
    frame(x0, y0, x1, y1)
    for y, half in enumerate((0, 1, 1, 2, 3, 2, 3, 4, 5, 4, 5, 6, 7, 8)):
        for x in range(31 - half, 32 + half):
            dot(x, 50 + y, FIR if (x + y) % 4 else mix(FIR, hx("dfe8e6"), 0.5))
    for y in range(64, 67):
        dot(31, y, INK)
    for x, y in ((31, 47), (31, 48), (31, 49), (30, 48), (32, 48)):
        dot(x, y, LEAF_GOLD)
    for x, y in ((18, 49), (23, 54), (41, 48), (45, 55), (20, 60), (43, 61), (37, 52)):
        dot(x, y, hx("eef2f0"))
    for y in (73, 77):
        line(left, right - (10 if y == 77 else 0), y)

    # right page: three lines, the castle on its cloud, the rest of the story, the number of the page
    o = w
    for y in (6, 10, 14):
        line(o + left, o + right - rng.randrange(3), y)
    x0, y0, x1, y1 = o + 10, 18, o + 53, 47
    for y in range(y0, y1):
        for x in range(x0, x1):
            dot(x, y, mix(px[x, y], SKY_INK, 0.55 - 0.012 * (y - y0)))
    frame(x0, y0, x1, y1)
    wall, roof = hx("c9c0ae"), hx("7c4a45")
    for x, half, top, foot in ((o + 31, 3, 25, 38), (o + 24, 2, 29, 38), (o + 38, 2, 28, 38), (o + 18, 1, 32, 38), (o + 44, 1, 31, 38)):
        for y in range(top, foot + 1):
            for i in range(x - half, x + half + 1):
                dot(i, y, wall if i < x + half else shade(wall, 0.85))
        for k in range(half + 2):
            for i in range(x - k // 1 if k <= half else x - half - 1, (x + k if k <= half else x + half + 1) + 1):
                dot(i, top - half - 2 + k, roof)
        dot(x, top + 3, hx("e3b45c"))
    for i in range(o + 17, o + 46):
        for y in range(35, 39):
            dot(i, y, wall if y > 35 or i % 2 else px[i, y])
    for x, y, r in ((o + 20, 41, 4), (o + 27, 42, 5), (o + 35, 42, 5), (o + 43, 41, 4), (o + 31, 40, 4)):
        for i in range(x - r - 1, x + r + 2):
            for j in range(y - r // 2, y + r // 2 + 1):
                if ((i - x) / (r + 1)) ** 2 + ((j - y) / (r / 2 + 0.5)) ** 2 <= 1:
                    dot(i, j, hx("eef0ea") if j <= y else hx("d5dcdf"))
    for x, y in ((o + 14, 22), (o + 49, 24), (o + 40, 21), (o + 22, 23), (o + 48, 36), (o + 13, 34)):
        dot(x, y, hx("f3e3a8"))
    for y in range(52, 73, 4):
        line(o + left, o + right - (14 if y == 72 else rng.randrange(3)), y)
    for x in (o + 30, o + 31, o + 33):
        dot(x, 77, RUBRIC)
    # the paper is a little darker toward the fold and toward its worn edge
    for y in range(h):
        for x in range(2 * w):
            near, far = min(abs(x - w), abs(x - w + 1)), min(x, 2 * w - 1 - x)
            f = 0.9 if near < 1 else 0.95 if near < 3 else 0.93 if far == 0 or y in (0, h - 1) else 1
            if f < 1:
                px[x, y] = shade(px[x, y], f)
    return img


def page_fold() -> Image.Image:
    """The valley between the pages, with the ribbon that keeps the place."""
    img = strewn("storybook", PARCHMENT[1:], 22, 3)
    px = img.load()
    for y in range(N):
        for x in range(N):
            d = abs(x - 7.5)
            px[x, y] = shade(px[x, y], 0.62 + 0.035 * d if d < 8 else 1)
        for x in (7, 8, 9):
            px[x, y] = shade(RUBRIC, (0.92, 1.06, 0.8)[x - 7] * (0.94 if y % 5 == 0 else 1))
    return img


def leaf_edges(slope: bool = False) -> Image.Image:
    """The cut edges of a hundred leaves. The slanting one ends where the page above it does."""
    img = new()
    px = img.load()
    rng = rng_for("leaf_edges")
    tones = [hx("b7a57e"), hx("c8b78f"), hx("d6c7a2"), hx("e2d6b6")]
    rows = [(2, 1, 3, 2, 0, 3, 1, 2, 3, 1, 2, 0, 3, 2, 1, 3)[y] for y in range(N)]
    for y in range(N):
        for x in range(N):
            px[x, y] = tones[max(0, rows[y] - (rng.random() < 0.18))]
            if slope and x >= y:
                px[x, y] = (0, 0, 0, 0)
    return img


def flagstone(k: int) -> Image.Image:
    """Old paving under a little snow. All four share their joints, so any of them lies beside any other."""
    img = strewn("flagstone", [hx("6d716f"), hx("7b7f7c"), hx("898d89"), hx("969a95")], 40, 2)
    px = img.load()
    joint = hx("565a57")
    for i in range(N):
        px[i, 7] = px[i, 15] = joint
    for y in range(0, 7):
        px[5, y] = px[13, y] = joint
    for y in range(8, 15):
        px[1, y] = px[9, y] = joint
    rng = rng_for(f"flagstone_{k}")
    for x, y in ((3, 7), (4, 7), (13, 3), (13, 4), (9, 12), (1, 10), (11, 15), (12, 15), (6, 15)):
        px[x, y] = SNOW_EDGE if rng.random() < 0.8 else px[x, y]
    for _ in range(3):
        x, y = rng.choice(((2, 3), (8, 4), (15, 2), (4, 11), (12, 12), (6, 10)))
        for a, b in ((0, 0), (1, 0), (0, 1), (-1, 0), (1, 1)):
            px[(x + a) % N, y + b] = SNOW if (a + b) % 2 == 0 else SNOW_EDGE
    for _ in range(2):
        x, y = rng.choice(((10, 2), (3, 13), (14, 10), (7, 5)))
        for a, b in ((0, 0), (1, 0), (0, 1)):
            px[(x + a) % N, y + b] = hx("5c7840")
    return img


def tomes() -> Image.Image:
    """An atlas for the stacked books: four covers in the left half (4 rows each), their pages in the right half."""
    img = new()
    px = img.load()
    rng = rng_for("stacked_tomes")
    for book, c in enumerate((LEATHER[0], LEATHER[2], LEATHER[1], LEATHER[5])):
        for y in range(4):
            for x in range(12):
                px[x, book * 4 + y] = shade(c, (1.08 if y == 0 else 0.82 if y == 3 else 0.98) + rng.uniform(-0.04, 0.04))
            for x in range(12, 16):
                px[x, book * 4 + y] = PARCHMENT[2 if y % 2 else 1] if y < 3 else PARCHMENT[0]
        for x in (2, 9):
            px[x, book * 4 + 1] = mix(c, hx("e0c98e"), 0.6)
    return img


def tome_item() -> Image.Image:
    a, b, c, d = hx("8f3530"), hx("6c2623"), hx("3f5f86"), hx("2e4766")
    e, f, p, q = hx("4f7341"), hx("3b5731"), hx("e2d4b2"), hx("bfae88")
    return from_mask([
        "................", "................", "................", "...eeeeeeeee....", "..eEeeeeeeeef...", "..fppppppppqf...", "..ffffffffff....", ".cccccccccccc...",
        ".cCcccccccccd...", ".dpppppppppqd...", ".dddddddddddd...", "..aaaaaaaaaaaa..", "..aAaaaaaaaaab..", "..bppppppppppb..", "..bbbbbbbbbbbb..", "................"],
        {"a": a, "A": shade(a, 1.3), "b": b, "c": c, "C": shade(c, 1.3), "d": d, "e": e, "E": shade(e, 1.3), "f": f, "p": p, "q": q})


def page_particle(k: int) -> Image.Image:
    img = Image.new("RGBA", (8, 8), (0, 0, 0, 0))
    a, b, ink = hx("f6dd9a"), hx("dcb965"), hx("9a7434")
    rows = (["........", "..aaaa..", ".aaiiab.", ".aiiaab.", ".aaiiab.", "..aaab..", "........", "........"], ["........", "...aaa..", "..aiia..", ".aaiab..", ".aiiab..", ".aaab...", "..b.....", "........"],
            ["........", "........", ".aaaaaa.", ".aiiiab.", ".aaaabb.", "........", "........", "........"])[k]
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                img.load()[x, y] = {"a": a, "b": b, "i": ink}[ch]
    return img


# --------------------------------------------------------------------------- 8. Apothecary Greenhouse Bog
IRON = [hx("33352f"), hx("3f423b"), hx("4b4f46"), hx("585d52")]


def greenhouse_frame() -> Image.Image:
    """Riveted iron with verdigris in its corners."""
    img = strewn("greenhouse_frame", IRON, 34, 3)
    px = img.load()
    rng = rng_for("greenhouse_frame_rust")
    for i in range(N):
        px[i, 0] = px[0, i] = IRON[3]
        px[i, 15] = px[15, i] = IRON[0]
    for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
        px[x, y] = hx("747a6c")
        px[x, y + 1] = IRON[0]
    for _ in range(26):
        x, y = rng.randrange(N), rng.randrange(N)
        if min(x, y, 15 - x, 15 - y) < 4:
            px[x, y] = mix(px[x, y], hx("5f9080"), 0.55)
    return img


def greenhouse_glass(edge: bool = False) -> Image.Image:
    """White glazing bars round a clear pane, with frost creeping in from the corners."""
    img = new()
    px = img.load()
    bar, low = hx("d6dedd"), hx("a9b6b6")
    for i in range(N):
        px[i, 0] = px[0, i] = bar
        px[i, 15] = px[15, i] = low
    rng = rng_for("greenhouse_glass")
    for y in range(1, 15):
        for x in range(1, 15):
            corner = min(x, 15 - x) + min(y, 15 - y)
            if corner < 5 and rng.random() < 0.92 - corner * 0.15:
                px[x, y] = (*hx("e6f1f3")[:3], 215)
    for x, y in ((9, 5), (8, 6), (7, 7), (11, 5), (10, 6)):
        px[x, y] = (*hx("eef6f7")[:3], 150)
    return img


def pane_edge() -> Image.Image:
    img = new()
    for y in range(N):
        for x in range(N):
            img.load()[x, y] = hx("d6dedd") if x % 2 else hx("bcc8c8")
    return img


def herb(kind: str) -> Image.Image:
    img = new()
    px = img.load()
    rng = rng_for(kind)
    if kind == "hearth_sage":                                                # broad soft leaves with golden spires
        for x0, lean, high in ((4, -0.25, 7), (8, 0.0, 8), (12, 0.25, 7), (6, -0.1, 6), (10, 0.1, 6)):
            blade(img, x0, 15, lean, high, [hx("4f6444"), hx("66805a"), hx("83a075"), hx("a3bd92")], 0.05)
            blade(img, x0 + 1, 15, lean * 1.6, high - 2, [hx("4f6444"), hx("66805a"), hx("83a075")])
        for x, top in ((4, 4), (8, 1), (12, 4)):
            for y in range(top, top + 7):
                w = 1 if (y - top) % 3 else 0
                put(img, [(x - w, y), (x, y), (x + w, y)], hx("d99b34") if (x + y) % 2 else hx("f0c45c"))
            put(img, [(x, top), (x, top + 3)], hx("fbe6a6"))
    elif kind == "ember_thyme":                                              # a low wiry bush full of red sparks
        for x0, lean, high in ((3, -0.35, 8), (5, -0.2, 10), (8, 0.05, 11), (10, 0.2, 10), (13, 0.35, 8), (7, -0.1, 8)):
            blade(img, x0, 15, lean, high, [hx("5a3b2a"), hx("6f4a32"), hx("6d5a36"), hx("7d6a3e")])
        for _ in range(26):
            x, y = rng.randint(1, 14), rng.randint(3, 11)
            if any(0 <= x + a < N and 0 <= y + b < N and px[x + a, y + b][3] for a in (-1, 0, 1) for b in (0, 1)):
                c = rng.choice((hx("b8342c"), hx("d4493a"), hx("e8683f")))
                put(img, [(x, y), (x + 1, y)], c)
                if rng.random() < 0.4:
                    put(img, [(x, y)], hx("f8b070"))
    else:                                                                    # paired leaves of frozen teal
        for x0, lean, high in ((4, -0.2, 10), (8, 0.0, 13), (12, 0.2, 10)):
            for i in range(high):
                x, y = round(x0 + lean * i), 15 - i
                put(img, [(x, y)], hx("3d7f80"))
                if i % 3 == 1:
                    wide = 2 if i < high - 4 else 1
                    for w in range(1, wide + 1):
                        put(img, [(x - w, y - (w == 2))], hx("5fb3b1") if w == 1 else hx("93d8d2"))
                        put(img, [(x + w, y - (w == 2))], hx("4a9a9a") if w == 1 else hx("b9ece6"))
            put(img, [(round(x0 + lean * high), 15 - high)], hx("dcf8f4"))
    return img


VIALS = {"red": "c8443f", "amber": "d99a35", "emerald": "44ad68", "cyan": "46b4c4"}


def vial(base: str) -> Image.Image:
    """Glass on the left (0-5), cork (6-9 by 0-3), all for the small boxes of the model."""
    c = hx(base)
    img = new()
    px = img.load()
    for y in range(N):
        for x in range(N):
            px[x, y] = shade(c, 0.82) if (x + y) % 5 == 0 else c
    for x, y in ((1, 2), (1, 3), (6, 7), (10, 3), (11, 12), (5, 12)):
        px[x, y] = mix(c, hx("ffffff"), 0.65)
    for x in range(12, 16):
        for y in range(4):
            px[x, y] = hx("9a7448") if (x + y) % 2 else hx("86623b")
    return img


def vial_item() -> Image.Image:
    k = hx("4b4f55")
    out = {"k": k, "o": hx("9a7448"), "w": hx("eef4f4")}
    for ch, name in (("r", "red"), ("a", "amber"), ("e", "emerald")):
        out[ch] = hx(VIALS[name])
        out[ch.upper()] = shade(hx(VIALS[name]), 0.72)
    return from_mask(["........k.......", ".......k........", "........k.......", "...kkkkkkkkk....", "...k...k...k....", "...o...k...o....", "..rrr..k..eee...", "..rwR..o..ewE...",
                      "..rrR.aaa.eeE...", "..RRR.awA.EEE...", "......aaA.......", "......aaA.......", "......AAA.......", "................", "................", "................"], out)


def frostcap_skin(base: str, name: str) -> Image.Image:
    """The cap of a giant mushroom: matt skin, pale spots, some frost."""
    c = hx(base)
    img = strewn(name, [shade(c, 0.84), shade(c, 0.93), c, shade(c, 1.08)], 42, 3)
    px = img.load()
    for x, y, big in ((3, 3, 1), (11, 5, 1), (6, 10, 1), (14, 12, 0), (1, 13, 0), (8, 1, 0)):
        cells = [(0, 0), (1, 0), (0, 1), (1, 1)] + ([(2, 0), (2, 1), (0, 2), (1, 2)] if big else [])
        for a, b in cells:
            px[(x + a) % N, (y + b) % N] = hx("e9ece8") if (a + b) % 3 else hx("d3d9d6")
    return img


def willow_strand(end: bool) -> Image.Image:
    img = new()
    rng = rng_for("willow_strand")
    tones = [hx("4d6f78"), hx("6c919b"), hx("93b7bf"), hx("bfdbe0"), hx("e3f1f3")]
    for x0, n in ((1, 12), (5, 16), (9, 9), (13, 14)):                       # four thin shoots with small leaves on either side
        for y in range(N if not end else n):
            x = x0 + (1 if (y + x0) % 16 in (4, 5, 6, 7, 8, 9) else 0)
            put(img, [(x, y)], tones[1])
            if y % 4 == x0 % 4:
                put(img, [(x + 1, y), (x + 1, (y + 1) % N if not end or y < n - 1 else y)], tones[2 + rng.randrange(2)])
            elif y % 4 == (x0 + 2) % 4:
                put(img, [(x - 1, y), (x - 1, (y + 1) % N if not end or y < n - 1 else y)], tones[3 + rng.randrange(2)])
    return img


def cattail(part: str) -> Image.Image:
    sheet = Image.new("RGBA", (N, 2 * N), (0, 0, 0, 0))
    px = sheet.load()

    def dot(x: int, y: int, c: Color) -> None:
        if 0 <= x < N and 0 <= y < 2 * N:
            px[x, y] = c
    for x0, lean, high in ((2, -0.05, 18), (5, 0.03, 22), (9, -0.02, 17), (12, 0.06, 20), (14, 0.02, 14)):
        for i in range(high):
            dot(round(x0 + lean * i + 0.004 * i * i * (1 if lean > 0 else -1)), 31 - i, (hx("5e6f4a"), hx("7b8b60"), hx("98a67b"), hx("c9d3b8"))[min(3, i * 4 // high)])
    for x, top in ((4, 4), (8, 7), (11, 2)):
        for y in range(top, 32):
            dot(x, y, hx("76865a"))
        for y in range(top + 2, top + 9):
            dot(x, y, hx("6b4529"))
            dot(x + 1, y, hx("85593a"))
        for a in range(-1, 3):
            dot(x + a if a < 2 else x + 1, top + 1, SNOW if a in (0, 1) else (0, 0, 0, 0))
    return sheet.crop((0, 0, N, N) if part == "upper" else (0, N, N, 2 * N))


def mossy_planks() -> Image.Image:
    img = planks("mossy_bog_planks", hx("6d5337"))
    px = img.load()
    rng = rng_for("mossy_bog_planks_moss")
    for _ in range(11):
        x, y = rng.randrange(N), rng.choice((2, 3, 6, 7, 10, 11, 14, 15))
        for k in range(rng.randint(2, 4)):
            px[(x + k) % N, y] = hx("566f3a") if rng.random() < 0.6 else hx("6b8648")
    return img



# --------------------------------------------------------------------------- 9. Frozen Lantern Fjord
SLATE = [hx("41464e"), hx("4b515a"), hx("565c66"), hx("616872"), hx("6d747e")]


def slate(k: int) -> Image.Image:
    """Dark sea rock in thin upright leaves, with a pale seam here and there."""
    img = grain("fjord_slate", SLATE, 34, (4, 10), strength=0.95)
    px = img.load()
    rng = rng_for(f"fjord_slate_{k}")
    for _ in range((0, 1, 1, 0)[k]):
        x, y, n = rng.randint(3, 12), rng.randint(2, 8), rng.randint(3, 5)
        for i in range(n):
            px[x, y + i] = hx("79828d") if i in (0, n - 1) else hx("8a949f")
            if rng.random() < 0.3:
                x = max(2, min(13, x + rng.choice((-1, 1))))
    return img


ROPE = [hx("7c6440"), hx("977c51"), hx("b09365"), hx("c6ab7c")]


def rope_net() -> Image.Image:
    """Two thick ropes with a mesh knotted between them."""
    img = new()
    px = img.load()
    for x in range(N):
        for y, tone in ((2, 3), (3, 1), (14, 3), (15, 1)):
            px[x, y] = ROPE[max(0, tone - ((x + y) % 4 == 0))]
    for y in range(4, 14):
        for x in range(N):
            if (x + y) % 5 == 0 or (x - y) % 5 == 0:
                px[x, y] = ROPE[2 if (x + y) % 5 == 0 else 1]
            if (x + y) % 5 == 0 and (x - y) % 5 == 0:
                px[x, y] = ROPE[3]
    return img


def fishing_net(end: bool) -> Image.Image:
    img = new()
    px = img.load()
    for y in range(N):
        for x in range(N):
            low = 12 + (x % 8 in (3, 4)) * 2 - (x % 8 in (0, 7)) * 2
            if end and y > low:
                continue
            if (x + y) % 4 == 0 or (x - y) % 4 == 0:
                px[x, y] = hx("a9a081") if (x + y) % 4 == 0 else hx("8b8267")
            if (x + y) % 8 == 0 and (x - y) % 8 == 0:
                px[x, y] = hx("dfe9ec")                                      # frost on the knots
    if end:
        for x in (3, 11):
            put(img, [(x, 14), (x + 1, 14), (x, 15), (x + 1, 15)], hx("b5533c"))
            put(img, [(x, 14)], hx("d17455"))
    return img


def beacon_frames() -> list[Image.Image]:
    """The great lens: rings of cut glass, and a light that passes behind them from side to side."""
    out = []
    for f in range(24):
        img = new()
        px = img.load()
        at = 7.5 + 9.5 * math.sin(f / 24 * 2 * math.pi)
        for y in range(N):
            for x in range(N):
                ring = int(max(abs(x - 7.5), abs(y - 7.5)))
                v = 1.6 + (ring % 2) * 0.55 + 1.9 * math.exp(-((x - at) / 4.2) ** 2)
                if ring == 7:
                    v = 0
                px[x, y] = (hx("a8792c"), hx("e0ab4a"), hx("f2c970"), hx("fae3a4"), hx("fff6d8"))[max(0, min(4, round(v)))]
        out.append(img)
    return out


def sail() -> Image.Image:
    """Heavy canvas with rime in its folds."""
    img = grain("frost_rimed_sail", [hx("b9b4a4"), hx("c8c3b4"), hx("d6d2c5"), hx("e4e1d7"), hx("eff0ec")], 20, (6, 13), strength=0.7)
    px = img.load()
    for y in (5, 13):
        for x in range(N):
            if x % 3:
                px[x, y] = shade(px[x, y], 0.88)
    return img


def draw(blocks: dict[str, Image.Image]) -> None:
    # ---- archives
    blocks["frosted_bookshelf"] = snowy_top(shelves("frosted_bookshelf", shelf_frame(("6d5236", "84653f", "9c7a4e"))), 1)
    blocks["frosted_bookshelf_top"] = strewn("frosted_bookshelf_top", [hx("dbe5ea"), hx("e6eef1"), hx("f0f5f7"), hx("f8fbfb")], 30, 3)
    blocks["mossy_archive_bookshelf"] = moss_over(shelves("mossy_archive_bookshelf", mossy_frame()))
    four(blocks, "inscribed_storybook_block", storybook)
    four(blocks, "snow_dusted_flagstone", flagstone)
    book = spread()
    for part in range(40):
        page, row, col = part // 20, part % 20 // 4, part % 4
        x, y = (page * 4 + col) * N, row * N
        blocks[f"storybook_page_{part}"] = book.crop((x, y, x + N, y + N))
    blocks["storybook_page_40"] = page_fold()
    blocks["bound_pages"], blocks["bound_pages_slope"] = leaf_edges(), leaf_edges(True)
    blocks["bound_pages_top"] = strewn("storybook", PARCHMENT[1:], 22, 3)
    blocks["stacked_tomes"] = tomes()
    save(tome_item(), "item", "stacked_tomes")
    blocks["archive_brass_lantern"] = lantern_sheet("8a6a32", "f0b95a", "fff0c4")
    save(lantern_item("8a6a32", "f0b95a", "fff0c4"), "item", "archive_brass_lantern")
    for k in range(3):
        save(page_particle(k), "particle", f"archive_page_{k}")

    # ---- greenhouse bog
    blocks["verdigris_greenhouse_frame"], blocks["frosted_greenhouse_glass"], blocks["frosted_greenhouse_pane_edge"] = greenhouse_frame(), greenhouse_glass(), pane_edge()
    for kind in ("hearth_sage", "ember_thyme", "glacier_mint"):
        blocks[kind] = herb(kind)
    for kind, leaf, bloom in (("hearth_sage_bush", ("7d6a2e", "a78a38", "cda94a", "e6cc78"), ("f6dc8c", "fff2c2")), ("ember_thyme_bush", ("7a3a20", "a65428", "cd7434", "e39a52"), ("f2b45e", "ffd894"))):
        img = foliage(kind, [hx(c) for c in leaf], 36)
        rng = rng_for(kind + "_bloom")
        for _ in range(11):
            x, y = rng.randrange(N), rng.randrange(N)
            put(img, [(x, y), ((x + 1) % N, y)], hx(bloom[0]))
            put(img, [(x, y)], hx(bloom[1]))
        blocks[kind] = img
    for name, base in VIALS.items():
        blocks["hanging_potion_chime_" + name] = vial(base)
    save(vial_item(), "item", "hanging_potion_chime")
    blocks["red_frostcap_block"], blocks["teal_frostcap_block"] = frostcap_skin("a33a38", "red_frostcap"), frostcap_skin("2f8f8c", "teal_frostcap")
    blocks["frostcap_gills"] = grain("frostcap_gills", [hx("a99e88"), hx("bdb29b"), hx("cfc5af"), hx("dcd4c1")], 34, (5, 12), strength=1.0)
    blocks["frostcap_stem"] = grain("frostcap_stem", [hx("b9b2a2"), hx("c9c2b3"), hx("d6d0c2"), hx("e2ddd1")], 24, (4, 10), strength=0.8)
    blocks["frostcap_stem_top"] = strewn("frostcap_stem_top", [hx("c0b9aa"), hx("cfc8b9"), hx("dcd6c8")], 26, 2)
    blocks["bog_willow_log"] = grain("bog_willow_log", [hx("3a322b"), hx("4a4138"), hx("5a5045"), hx("6c6155")], 38, (3, 8), strength=1.25)
    blocks["bog_willow_log_top"] = rings("bog_willow_log_top", [hx("7b6a52"), hx("94826a"), hx("88765c")], [hx("3a322b"), hx("4a4138"), hx("5a5045")])
    blocks["frosted_willow_leaves"] = foliage("frosted_willow_leaves", [hx("4d6f78"), hx("6c919b"), hx("93b7bf"), hx("cfe4e8")], 42)
    blocks["frosted_willow_strand"], blocks["frosted_willow_strand_end"] = willow_strand(False), willow_strand(True)
    for part in ("lower", "upper"):
        blocks["snow_dusted_cattail_" + part] = cattail(part)
    blocks["mossy_bog_planks"] = mossy_planks()

    # ---- fjord
    four(blocks, "fjord_slate", slate)
    blocks["rope_net_bridge"], blocks["hanging_fishing_net"], blocks["hanging_fishing_net_end"] = rope_net(), fishing_net(False), fishing_net(True)
    blocks["harbor_storm_lantern"] = lantern_sheet("6e5528", "f5bd55", "fff4cf")
    save(lantern_item("6e5528", "f5bd55", "fff4cf"), "item", "harbor_storm_lantern")
    film(beacon_frames(), "lighthouse_beacon_block", 3)
    blocks["lighthouse_beacon_block_top"] = strewn("lighthouse_top", [hx("5b4a26"), hx("6e5a30"), hx("826b3b")], 26, 2)
    blocks["frost_rimed_sail"] = sail()
