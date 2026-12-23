"""Textures of the twelve fairy-tale biomes. Called by gen_textures.py, which also holds the brushes."""
from __future__ import annotations

import math

from PIL import Image

from gen_textures import (N, Color, disc, foliage, from_mask, four, hx, lantern_item, lantern_sheet, mix, new, planks, put, rgba, rng_for, save, shade, strewn,
                          stroke, value_noise)


# --------------------------------------------------------------------------- brushes
def grain(name: str, tones: list[Color], count: int = 26, long: tuple[int, int] = (3, 8), across: bool = False, strength: float = 1.1) -> Image.Image:
    """Even ground of soft strokes that all run down (or across) and go on in the next block: bark, petals, running wax, frozen falls."""
    rng = rng_for(name)
    mid = (len(tones) - 1) / 2
    level = [[mid] * N for _ in range(N)]
    for i in range(count):
        a, b, n, up = (i * 5 + rng.randrange(3)) % N, rng.randrange(N), rng.randint(*long), strength if i % 2 else -strength
        for k in range(n):
            x, y = ((b + k) % N, a) if across else (a, (b + k) % N)
            level[y][x] += up * (0.55 if k in (0, n - 1) else 1)
    img = new()
    px = img.load()
    for y in range(N):
        for x in range(N):
            px[x, y] = tones[max(0, min(len(tones) - 1, round(level[y][x])))]
    return img


def rings(name: str, wood: list[Color], bark: list[Color]) -> Image.Image:
    """The end of a log: square year rings inside a rim of bark, like the game's own."""
    rng = rng_for(name)
    img = new()
    px = img.load()
    for y in range(N):
        for x in range(N):
            r = max(abs(x - 7.5), abs(y - 7.5)) + 0.18 * min(abs(x - 7.5), abs(y - 7.5))
            if min(x, y, N - 1 - x, N - 1 - y) == 0:
                px[x, y] = rng.choice(bark)
            else:
                px[x, y] = wood[0] if int(r * 0.9 + 0.3) % 2 else wood[1 + (rng.random() < 0.4)]
    return img


def tinted(img: Image.Image, spots: list[tuple[int, int]], c: Color, t: float) -> None:
    px = img.load()
    for x, y in spots:
        px[x % N, y % N] = mix(px[x % N, y % N], c, t)


def blade(img: Image.Image, x: float, y: float, lean: float, high: int, tones: list[Color], bend: float = 0.0) -> None:
    """One leaf of grass from its root upwards, paler towards the tip."""
    for k in range(high):
        t = k / max(1, high - 1)
        put(img, [(int(x + lean * k + bend * t * t * high), int(y - k))], tones[min(len(tones) - 1, int(t * len(tones)))])


# --------------------------------------------------------------------------- 1. Silver Birch & Sleigh-Bell Woods
BIRCH = [hx("cfd3d3"), hx("dcdfdf"), hx("e7e9e8"), hx("f1f2f1")]
GOLD = [hx("8f6a28"), hx("ab8232"), hx("c39a40"), hx("d6b258"), hx("e6cd84")]


def birch_bark() -> Image.Image:
    img = grain("silver_birch_bark", BIRCH, 22, (3, 7))
    px = img.load()
    dark, soft = hx("4b4d52"), hx("8d9196")
    # short scars across the bark, thicker in the middle; they keep clear of one another also over the seams
    for x, y, n in ((1, 1, 5), (10, 2, 3), (6, 5, 4), (13, 6, 4), (2, 8, 3), (8, 10, 6), (0, 12, 4), (12, 13, 3), (5, 14, 3)):
        for k in range(n):
            px[(x + k) % N, y] = soft if k in (0, n - 1) else dark
        if n > 3:
            for k in range(1, n - 2):
                px[(x + k) % N, (y + 1) % N] = soft
    return img


def sleigh_bell() -> Image.Image:
    """The metal of the bell, for the parts of its model: polished brass with a darker lower edge every few rows."""
    img = new()
    px = img.load()
    rng = rng_for("brass_sleigh_bell")
    for y in range(N):
        for x in range(N):
            v = 2.2 + 1.3 * math.cos((x - 5) * math.pi / 8) + rng.uniform(-0.3, 0.3) - (0.8 if y in (9, 15) else 0)
            px[x, y] = GOLD[max(0, min(4, round(v)))]
    return img


def frostcap() -> dict[str, Image.Image]:
    """Cap (rows 0-9) and stem (rows 10-15) of the model, and the picture in the hand."""
    img = new()
    px = img.load()
    rng = rng_for("frostcap")
    cap = [hx("2f8fb8"), hx("43acd0"), hx("63c6e2"), hx("95e0ef")]
    nz = value_noise(rng, 4)
    for y in range(N):
        for x in range(N):
            px[x, y] = cap[max(0, min(3, int(nz[y][x] * 3.2 + rng.random() * 0.8)))]
    for x, y in ((3, 2), (4, 2), (10, 4), (7, 8), (13, 9), (1, 7), (12, 13), (5, 12), (6, 12)):
        px[x, y] = hx("dcf6fa")
    stem = new()
    for y in range(N):
        for x in range(N):
            stem.load()[x, y] = [hx("cfc6b4"), hx("ddd5c5"), hx("e9e3d6")][(x * 3 + y) % 5 % 3]
    item = from_mask([
        "................",
        "................",
        ".....bbbbb......",
        "...bbcwccbbb....",
        "..bbccccwwcbb...",
        ".bbcwcccwwccab..",
        ".bccccwccccaab..",
        ".aaccccccbaaaa..",
        "...aaauuuaaa....",
        "......ssv.......",
        "......ssv.......",
        "......sSv.......",
        "......ssv.......",
        ".....sssvv......",
        "................",
        "................"], {"a": cap[0], "b": cap[1], "c": cap[2], "w": hx("e2f8fb"), "u": hx("2a6f90"), "s": hx("e4ddcf"), "S": hx("d6cdbb"), "v": hx("bfb5a2")})
    return {"cap": img, "stem": stem, "item": item}


SILVER_GRASS = [hx("6f9088"), hx("8fb0a8"), hx("b2cfc9"), hx("d6e8e4"), hx("f0f8f7")]


def silver_grass(part: str) -> Image.Image:
    """Single blades with air between them, every second one in the shade of its neighbour. The tall grass is one drawing cut in half."""
    tall = part != "short"
    high = 2 * N if tall else N
    sheet = Image.new("RGBA", (N, high), (0, 0, 0, 0))
    px = sheet.load()
    rng = rng_for("silver_grass_tall" if tall else "silver_grass_short")
    for k, x in enumerate((1.5, 3.5, 5, 6.5, 8, 9.5, 11, 12.5, 14.5)):
        n = rng.randint(high // 2, high - 3) if k % 2 else rng.randint(high * 3 // 5, high - 1)
        lean = (x - 8) * (0.55 if tall else 0.8) + rng.uniform(-1.2, 1.2)
        for i in range(n):
            t = i / (n - 1)
            u = int(8 + (x - 8) * (0.62 + 0.38 * min(1, t * 2)) + lean * t * t)
            if 0 <= u < N:
                px[u, high - 1 - i] = SILVER_GRASS[max(0, min(4, int(t * 4.4) - k % 2))]
    return sheet if not tall else sheet.crop((0, 0, N, N) if part == "upper" else (0, N, N, 2 * N))


# --------------------------------------------------------------------------- 2. Bellflower Ice Meadow
STEM = [hx("3f6b4c"), hx("4d7d58"), hx("5f9166"), hx("77a678"), hx("93bb8e")]
PETAL = [hx("57b4cb"), hx("84cede"), hx("b0e2ea"), hx("d6f2f4"), hx("f3fbfb")]


def stem_side() -> Image.Image:
    """Ribs that run up the stalk without a break, with a paler edge on each."""
    img = new()
    px = img.load()
    rng = rng_for("bellflower_stem")
    ribs = (3, 2, 1, 2, 3, 4, 2, 1)
    for y in range(N):
        for x in range(N):
            v = ribs[x % 8] + (rng.random() < 0.10) - (rng.random() < 0.10)
            px[x, y] = STEM[max(0, min(4, v))]
    return img


def stem_top() -> Image.Image:
    img = new()
    px = img.load()
    rng = rng_for("bellflower_stem_top")
    for y in range(N):
        for x in range(N):
            r = max(abs(x - 7.5), abs(y - 7.5))
            v = 1 if r > 7 else 3 if r > 5 else 4 if (x + y) % 4 < 2 and r > 2 else 3
            px[x, y] = STEM[max(0, min(4, v - (rng.random() < 0.15)))]
    return img


def flower_petals(name: str, shades: tuple) -> Image.Image:
    """Glowing petals: soft patches a little taller than wide, in shades close to one another, with no lines at all."""
    rng = rng_for(name)
    field = [[rng.random() for _ in range(8)] for _ in range(4)]                                 # 2 x 4 pixels each, wrapping round
    img = new()
    px = img.load()
    for y in range(N):
        for x in range(N):
            gx, gy = (x + 1) // 2 % 8, (y + 2) // 4 % 4
            v = field[gy][gx] * 0.62 + field[(gy + 1) % 4][gx] * 0.2 + field[gy][(gx + 1) % 8] * 0.18
            px[x, y] = hx(shades[max(0, min(len(shades) - 1, int((v - 0.18) / 0.64 * len(shades))))])
    return img


def snowdrop() -> Image.Image:
    img = new()
    green, pale, white, grey = hx("4f7f5c"), hx("7fa884"), hx("f5f8f8"), hx("cdd8da")
    for x, lean, high in ((3, -0.10, 7), (6, -0.02, 9), (9, 0.05, 8), (12, 0.12, 6), (4, 0.18, 5), (11, -0.2, 6)):
        blade(img, x, 15, lean, high, [green, green, pale])
    for x, y, side in ((5, 5, -1), (9, 3, 1), (12, 8, 1), (2, 9, -1)):
        blade(img, 7.5 + (x - 7.5) * 0.35, 15, (x - 7.5) * 0.045, 15 - y + 1, [green, green, pale])
        put(img, [(x, y - 1), (x + side, y - 1)], pale)
        put(img, [(x + side, y), (x + side, y + 1), (x + side - 1, y + 1), (x + side + 1, y + 1), (x + side - 1, y + 2), (x + side + 1, y + 2)], white)
        put(img, [(x + side, y + 2)], grey)
    return img


def crocus() -> Image.Image:
    img = new()
    frost = [hx("6f9488"), hx("9dbdb4"), hx("d3e4e0"), hx("eff7f6")]
    rng = rng_for("frost_crocus")
    for k in range(9):
        x = 2.5 + k * 1.3
        blade(img, x, 15, (x - 8) * 0.07, rng.randint(4, 7), frost, (x - 8) * 0.05)
    deep, blue, light, gold = hx("4f5fc0"), hx("6d80dc"), hx("9cacf0"), hx("e2b75c")
    for x, y in ((4, 6), (8, 3), (12, 7)):
        for k in range(y + 4, 15):
            put(img, [(x + (1 if k > 11 and x < 8 else -1 if k > 11 and x > 8 else 0), k)], hx("86aa9a"))
        put(img, [(x - 1, y), (x + 1, y), (x - 1, y + 1), (x, y + 1), (x + 1, y + 1), (x - 1, y + 2), (x, y + 2), (x + 1, y + 2), (x, y + 3)], blue)
        put(img, [(x - 1, y), (x - 1, y + 1)], light)
        put(img, [(x + 1, y + 2), (x, y + 3), (x + 1, y + 1)], deep)
        put(img, [(x, y)], gold)
    return img


def frostbell() -> Image.Image:
    """Little sky-blue bells on arched stalks: the giants' seedlings."""
    img = new()
    green, pale = hx("3f7a54"), hx("6fa277")
    for x0, y0, x1, y1 in ((7, 15, 3, 6), (8, 15, 7, 3), (8, 15, 12, 5), (7, 15, 14, 10), (7, 15, 1, 11)):
        for k in range(15):
            t = k / 14
            put(img, [(round(x0 + (x1 - x0) * t * t), round(y0 + (y1 - y0) * (1 - (1 - t) ** 1.6)))], green if t < 0.6 else pale)
        a, b, c = hx("5a9ae0"), hx("86b8ec"), hx("c4e0f6")
        put(img, [(x1, y1), (x1 - 1, y1 + 1), (x1, y1 + 1), (x1 + 1, y1 + 1)], b)
        put(img, [(x1 - 1, y1 + 2), (x1 + 1, y1 + 2)], a)
        put(img, [(x1, y1 + 2)], c)
    return img


def ice_fern() -> Image.Image:
    """Five fronds, dark along the rib and white at the tips."""
    img = new()
    rib, leaf, tip = hx("83aabd"), hx("b4d2de"), hx("f1f9fb")
    for ang, n in ((-62, 9), (-32, 13), (0, 15), (32, 13), (62, 9)):
        a = math.radians(ang - 90)
        for i in range(n + 1):
            t = i / n
            bend = a + (0.5 if ang > 0 else -0.5 if ang else 0) * t * t
            x, y = 7.5 + math.cos(bend) * i, 15.5 + math.sin(bend) * i
            if i > 2 and i % 3 != 1 and i < n:
                wide = 2 if 0.25 < t < 0.7 else 1
                for sg in (-1, 1):
                    for w in range(1, wide + 1):
                        put(img, [(int(x - math.sin(bend) * sg * w), int(y + math.cos(bend) * sg * w - 0.4 * w))], tip if w == wide or t > 0.7 else leaf)
            put(img, [(int(x), int(y))], tip if t > 0.85 else rib)
    return img


# --------------------------------------------------------------------------- 3. Snowglobe Terraces
LIME = [hx("b3aa97"), hx("c3baa7"), hx("d0c8b5"), hx("dcd5c4"), hx("e7e2d5")]
SPRING = [hx("37aeb0", 196), hx("42bbba", 196), hx("52c6c3", 198), hx("68d0cc", 200), hx("86dbd7", 204), hx("aee8e4", 214), hx("dcf6f3", 226)]
CAULDRON = [hx("1f5a3a"), hx("28704a"), hx("33875a"), hx("44a069"), hx("6fbb6c"), hx("b7cf66"), hx("f0dc86")]
CASCADE = [hx("6f9fd6", 205), hx("86b2e2", 205), hx("a2c6ec", 215), hx("c6def5", 230), hx("eef6fd", 246)]


def limestone(k: int) -> Image.Image:
    """Beds of pale rock, one over the other. All four textures have the same beds, so they run on along the whole cliff."""
    img = new()
    px = img.load()
    rng = rng_for(f"limestone_{k}")
    beds = (3, 3, 2, 2, 3, 4, 3, 2, 1, 2, 3, 3, 2, 2, 1, 2)
    for y in range(N):
        for x in range(N):
            px[x, y] = LIME[max(0, min(4, beds[y] + (rng.random() < 0.13) - (rng.random() < 0.13)))]
    for _ in range(4):                                  # short cracks along the beds
        x, y, n = rng.randrange(1, 10), rng.choice((3, 8, 12, 15)), rng.randint(2, 4)
        for i in range(n):
            px[x + i, y] = LIME[0]
    return img


def carved_stone() -> Image.Image:
    """Smooth blocks of the same rock, cut and laid."""
    img = new()
    px = img.load()
    rng = rng_for("carved_terrace_stone")
    for y in range(N):
        for x in range(N):
            row, col = y // 8, (x + (4 if y // 8 else 0)) % N
            joint = y % 8 == 7 or col % 8 == 7
            lit = y % 8 == 0 or col % 8 == 0
            px[x, y] = LIME[1] if joint else LIME[4 if lit and rng.random() < 0.7 else 3 if rng.random() < 0.75 else 2]
            if joint:
                px[x, y] = shade(LIME[0], 0.94)
    return img


def cascade() -> Image.Image:
    return grain("frozen_cascade_ice", CASCADE, 34, (5, 12), strength=1.15)


def bonsai_bark() -> Image.Image:
    return grain("bonsai_bark", [hx("35281f"), hx("433327"), hx("523f31"), hx("63503f")], 36, (2, 6), strength=1.2)


BONSAI = [hx("49645a"), hx("6f8d81"), hx("a9c0b8"), hx("e9f1ef")]


def bonsai_side() -> Image.Image:
    img = foliage("bonsai_leaves", BONSAI, 34)
    px = img.load()
    for x, deep in enumerate((3, 2, 2, 4, 3, 2, 3, 3, 1, 2, 4, 3, 2, 2, 3, 2)):          # snow lying over the edge
        for y in range(deep):
            px[x, y] = hx("f4f8f9") if y < deep - 1 else hx("dfe8ea")
    return img


def shrine_stone() -> Image.Image:
    img = strewn("terrace_shrine", [hx("7b7f78"), hx("8a8e86"), hx("989c93"), hx("a7aaa1")], 40, 2)
    px = img.load()
    for x, y in ((2, 3), (3, 3), (2, 4), (9, 11), (10, 11), (10, 12), (11, 12), (13, 5), (5, 14), (6, 14)):
        px[x, y] = hx("6f8a55") if (x + y) % 2 else hx("5d7748")
    return img


def firebox() -> Image.Image:
    """The small window of the stone lantern."""
    img = shrine_stone()
    px = img.load()
    for y in range(16):
        for x in range(16):
            if 5 <= x <= 10 and 5 <= y <= 11:
                px[x, y] = hx("fff0c0") if 6 <= x <= 9 and 7 <= y <= 10 else hx("f0bb62")
    return img


# --------------------------------------------------------------------------- items
def petals_item() -> Image.Image:
    c = {str(i): PETAL[i] for i in range(5)}
    return from_mask([
        "................",
        "......44........",
        ".....4332.......",
        "....443321......",
        "....43321.......",
        "....33211.44....",
        ".....211.4432...",
        ".........43321..",
        "..44....443211..",
        ".4432...43321...",
        ".43321..3321....",
        ".433221..11.....",
        "..332211........",
        "...3211.........",
        "................",
        "................"], c)


def charm(petal: list[Color], heart: str) -> Image.Image:
    """Four petals round a bright heart, on a loop of string."""
    c = {"a": petal[0], "b": petal[1], "c": petal[2], "d": petal[3], "h": hx(heart), "H": shade(hx(heart), 1.5), "s": hx("b9a98c"), "S": hx("d6c9ae")}
    return from_mask([
        "......sSs.......",
        ".....s...S......",
        ".....S...s......",
        "......sSs.......",
        ".......S........",
        "......ddc.......",
        ".....dddcb......",
        "..ddc.dcb.dcb...",
        ".dddccHhhcdccb..",
        ".ddccbhHhbccbb..",
        "..cbb.hhb.bba...",
        ".....dccbb......",
        ".....ccbba......",
        "......cba.......",
        "................",
        "................"], c)


def bottle(fill: list[Color], mist: bool = False) -> Image.Image:
    c = {"g": hx("a9c3cf"), "G": hx("dfeef4"), "k": hx("8d6b48"), "K": hx("a98560"), "a": fill[0], "b": fill[1], "c": fill[2], "m": hx("eef8f8", 200)}
    rows = ["......kKk.......", "......kKk.......", ".....gGGgg......", "......G.g.......", "......G.g.......", ".....G...g......", "....G.....g.....",
            "...GbbccbbGg....", "...Gbcbbbabg....", "...Gbbbbbaag....", "...Gbbabbaag....", "...Ggbbbaagg....", "....gggggg......", "................", "................", "................"]
    if mist:
        rows[4] = "......GmgM......".replace("M", "m")
        rows[5] = ".....Gm.mg......"
        rows[6] = "....G.mm..g....."
    return from_mask(rows, c)


def bucket(fill: list[Color]) -> Image.Image:
    """The game's own iron bucket, full to the brim."""
    c = {"d": hx("3f3f44"), "m": hx("8f8f94"), "l": hx("c3c3c8"), "w": hx("e6e6ea"), "a": fill[1], "b": fill[3], "c": fill[5]}
    return from_mask([
        "................", "................", "................",
        "....dddddddd....", "..ddbbcbbbbbdd..", ".dmbbcbbbbabbld.", ".dlaabbbbcaabmd.", ".dwlaaaaaaaammd.",
        "..dwllmmmmmmdd..", "..dwllmmmmmdd...", "...dwlmmmmmd....", "...dwllmmmdd....", "...dwllmmmd.....", "....dllmmdd.....", ".....ddddd......", "................"], c)


def draw(blocks: dict[str, Image.Image]) -> None:
    save(charm(PETAL[1:], "f0c35a"), "item", "charm_of_the_bloom")
    save(charm([hx("8fa4c8"), hx("b4c4e2"), hx("d6e0f2"), hx("f4f7fc")], "ffe9a6"), "item", "charm_of_snowlight")
    save(bottle([rgba(SPRING[0], 255), rgba(SPRING[2], 255), rgba(SPRING[5], 255)], True), "item", "bottled_spring_steam")
    save(bucket([rgba(c, 255) for c in SPRING]), "item", "thermal_spring_bucket")
    save(bucket([rgba(c, 255) for c in CAULDRON]), "item", "cauldron_spring_bucket")
    grain0 = from_mask([".b..", "bWb.", ".b..", "...."], {"b": hx("8fdcec"), "W": hx("ffffff")})
    grain1 = from_mask([".aa.", "aWa.", ".a..", "...."], {"a": hx("c6f0f6"), "W": hx("ffffff")})
    for k, img in enumerate((grain0, grain1)):
        save(img.crop((0, 0, 4, 4)), "particle", f"pollen_{k}")
    blocks["silver_birch_log"] = birch_bark()
    wood = [hx("cbbfa8"), hx("ded5c1"), hx("d5cbb5")]
    blocks["silver_birch_log_top"] = rings("silver_birch_log_top", wood, BIRCH)
    blocks["stripped_silver_birch_log"] = grain("stripped_silver_birch", [hx("cdc4b1"), hx("d9d1c0"), hx("e2dbcc"), hx("e9e4d8")], 24, (5, 11))
    blocks["stripped_silver_birch_log_top"] = rings("stripped_silver_birch_top", wood, [hx("cdc4b1"), hx("d9d1c0")])
    blocks["silver_birch_planks"] = planks("silver_birch_planks", hx("dad6cb"))
    blocks["frosted_birch_leaves"] = foliage("frosted_birch_leaves", [hx("6c7a6c"), hx("9dab9a"), hx("cbd5ca"), hx("f1f5f2")], 50)
    blocks["brass_sleigh_bell"] = sleigh_bell()
    cap = frostcap()
    blocks["frostcap_mushroom"], blocks["frostcap_mushroom_stem"] = cap["cap"], cap["stem"]
    save(cap["item"], "item", "frostcap_mushroom")
    blocks["crimson_berry_lantern"] = lantern_sheet("4a4550", "e0564a", "ffd9a0")
    save(lantern_item("4a4550", "e0564a", "ffd9a0"), "item", "crimson_berry_lantern")
    blocks["frosted_silver_grass"] = silver_grass("short")
    blocks["tall_silver_grass_lower"], blocks["tall_silver_grass_upper"] = silver_grass("lower"), silver_grass("upper")

    blocks["giant_bellflower_stem"], blocks["giant_bellflower_stem_top"] = stem_side(), stem_top()
    blocks["bellflower_petal_block"] = flower_petals("bellflower_petal_block", ("8fe0da", "a3eae2", "b8f3e9", "ccf9ef", "e0fdf5"))
    blocks["crystal_bellflower_blossom"] = flower_petals("crystal_bellflower_blossom", ("8ea8e4", "9cb8ec", "acc8f2", "bcd7f7", "cfe6fa"))
    blocks["bellflower_lamp"] = lantern_sheet("5f9166", "a8e2ec", "f6fdfd")
    save(lantern_item("5f9166", "a8e2ec", "f6fdfd"), "item", "bellflower_lamp")
    blocks["snowdrop_cluster"], blocks["frost_crocus"], blocks["ice_fern"], blocks["frostbell"] = snowdrop(), crocus(), ice_fern(), frostbell()
    save(petals_item(), "item", "luminous_bellflower_petals")

    four(blocks, "frosted_limestone", limestone)
    blocks["carved_terrace_stone"] = carved_stone()
    blocks["frozen_cascade_ice"] = cascade()
    blocks["bonsai_pine_log"] = bonsai_bark()
    blocks["bonsai_pine_log_top"] = rings("bonsai_pine_log_top", [hx("7d6146"), hx("9a7a5a"), hx("8d6e50")], [hx("35281f"), hx("433327"), hx("523f31")])
    blocks["snow_dusted_bonsai_leaves"] = bonsai_side()
    blocks["snow_dusted_bonsai_leaves_bottom"] = foliage("bonsai_leaves_under", BONSAI[:3] + [hx("c4d4ce")], 40)
    blocks["terrace_stone_shrine"], blocks["terrace_stone_shrine_fire"] = shrine_stone(), firebox()

    import tale_textures_4_6 as four_to_six
    four_to_six.draw(blocks)
    import tale_textures_7_9 as seven_to_nine
    seven_to_nine.draw(blocks)
    import tale_textures_10_12 as ten_to_twelve
    ten_to_twelve.draw(blocks)
