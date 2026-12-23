"""Textures of the Frost-Coral Caverns, the Stained-Glass Cathedral Glade and the Astral Observatory Peaks. Called by tale_textures.py."""
from __future__ import annotations

import math

from PIL import Image

from gen_textures import N, Color, brass_plate, crystal_cluster, four, from_mask, hx, lantern_item, lantern_sheet, mix, new, put, rgba, rng_for, save, shade, shard, strewn, voronoi
from tale_textures import grain, rings
from tale_textures_4_6 import film

WHITE = hx("ffffff")

# --------------------------------------------------------------------------- 10. Frost-Coral Caverns
CORAL = {
    "cyan": [hx("2f8fa0"), hx("4cb0bd"), hx("74cdd4"), hx("a5e4e6"), hx("dcf7f5")],
    "magenta": [hx("8e3485"), hx("ae4aa4"), hx("c868bd"), hx("de95d3"), hx("f4cdea")],
    "pearl": [hx("a79fb4"), hx("c2bccb"), hx("d9d4de"), hx("ebe7ed"), hx("fbf9fb")],
    "violet": [hx("5a419c"), hx("7459b8"), hx("9179cf"), hx("b3a1e2"), hx("ded5f4")],
}
TINGE = {"cyan": hx("8fdcc4"), "magenta": hx("a890e0"), "pearl": hx("a8dbe0"), "violet": hx("6fa6dc")}


def coral(hue: str) -> Image.Image:
    """Crystal that grew like coral: crumbs of five shades, a tinge of the neighbouring colour, and a few small white stars."""
    tones = CORAL[hue]
    img = strewn("frost_coral_" + hue, tones[:4], 64, 3)
    px = img.load()
    rng = rng_for("frost_coral_tinge_" + hue)
    for _ in range(7):
        x, y = rng.randrange(N), rng.randrange(N)
        for a, b in ((0, 0), (1, 0), (0, 1)):
            px[(x + a) % N, (y + b) % N] = mix(px[(x + a) % N, (y + b) % N], TINGE[hue], 0.55)
    for x, y in ((4, 5), (12, 11)):
        px[x, y] = WHITE
        for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            px[(x + a) % N, (y + b) % N] = tones[4]
    return img


def fan(hue: str) -> Image.Image:
    """A bush of thin branches from one root. Every branch forks, and its tips are the lightest."""
    tones = CORAL[hue]
    img = new()
    px = img.load()
    rng = rng_for("frost_coral_fan_" + hue)

    def branch(x: float, y: float, a: float, long: float, depth: int) -> None:
        steps = int(long * 2)
        for k in range(steps):
            x, y = x + 0.5 * math.sin(a), y - 0.5 * math.cos(a)
            i, j = int(x), int(y)
            if not (0 <= i < N and 0 <= j < N):
                return
            up = (15.5 - y) / 15
            tone = min(4, max(0, int(up * 3.6 + (1 if depth else 0) + (k > steps - 3))))
            if px[i, j][3] == 0 or tone > 2:
                px[i, j] = tones[tone]
            if depth < 1 and k > 3 and k % 6 == 0:
                side = 1 if (k // 6) % 2 else -1
                branch(x, y, a + side * rng.uniform(0.7, 1.0), long * rng.uniform(0.24, 0.34), depth + 1)
        if not depth:
            put(img, [(int(x), int(y))], WHITE)

    for lean in (-1.12, 1.08, -0.6, 0.56, -0.12):
        branch(7.5 + lean * 1.6, 15.4, lean, 13.2 - 4.2 * abs(lean) + rng.uniform(-0.6, 0.6), 0)
    for x in range(6, 10):
        px[x, 15] = tones[0]
    return img


KELP = [hx("1f6f68"), hx("2f8f80"), hx("46ab94"), hx("6cc7a8"), hx("a8e6c6")]


def kelp_pillar() -> tuple[Image.Image, Image.Image]:
    """Leaves that froze pressed together, seen through clear ice."""
    side = grain("luminous_kelp_pillar", KELP[:4], 40, (4, 9), strength=1.3)
    px = side.load()
    for x, y in ((2, 3), (7, 11), (12, 6), (10, 14), (5, 7)):
        px[x, y] = KELP[4]
        px[x, (y + 1) % N] = mix(KELP[3], KELP[4], 0.5)
    top = strewn("luminous_kelp_pillar_top", KELP[1:], 40, 3)
    for img in (side, top):
        q = img.load()
        for y in range(N):
            for x in range(N):
                q[x, y] = rgba(q[x, y], 232)
    return side, top


def kelp(tip: bool) -> Image.Image:
    """A stem with a pair of leaves at every fourth pixel; they rise from it like the feathers of an arrow."""
    img = new()
    px = img.load()
    for y in range(3 if tip else 0, N):
        px[7, y], px[8, y] = KELP[2], KELP[0]
    for y in range(3 if tip else -1, N + 3, 4):
        long = 5 if not tip or y > 8 else 3 if y > 4 else 2
        for k in range(1, long + 1):
            for d, tone in ((0, 3 if k < long else 4), (1, 1)):
                j = y - k + d
                j = j % N if not tip else j
                if 0 <= j < N:
                    if d == 0 or px[7 - k, j][3] == 0:
                        px[7 - k, j] = KELP[tone]
                    if d == 0 or px[8 + k, j][3] == 0:
                        px[8 + k, j] = KELP[max(0, tone - 1)] if d == 0 else KELP[0]
    if tip:
        put(img, [(7, 0), (8, 0), (6, 1), (9, 1), (6, 2), (9, 2)], KELP[4])
        put(img, [(7, 1), (8, 1), (7, 2)], hx("e9fff2"))
        put(img, [(8, 2)], KELP[4])
    return img


PEARL_ICE = [hx("5f8fa8"), hx("7facc0"), hx("9cc6d3"), hx("b9dbe2"), hx("d6ecee")]


def pearl_cluster(end: bool) -> Image.Image:
    """Crystals that hang side by side. Where the cluster ends every one of them has its own length and a point."""
    img = new()
    px = img.load()
    spears = ((0, 2, 5), (2, 3, 10), (5, 2, 7), (7, 3, 15), (10, 2, 8), (12, 2, 12), (14, 2, 6))
    for k, (x0, wide, deep) in enumerate(spears):
        for y in range(deep if end else N):
            left = deep - y if end else N
            shrink = 0 if left > 4 or not end else 1 if left > 1 and wide == 3 else wide - 1
            for i in range(shrink if wide == 3 and shrink == 1 else 0, wide - (1 if shrink else 0)):
                tone = 4 if i == (1 if wide == 3 else 0) else 2 if i == 0 else 1
                c = PEARL_ICE[tone if (y + k) % 5 else max(0, tone - 1)]
                if (y + 2 * k) % 9 == 3:
                    c = mix(c, hx("c9a6cc"), 0.4)
                px[min(15, x0 + i), y] = c
    return img


def glacier_glass() -> Image.Image:
    """Ice so old that all its air has gone: nearly clear, with a few long scratches."""
    img = new(hx("a9d3ea", 92))
    px = img.load()
    rng = rng_for("glacier_glass_ice")
    for _ in range(26):
        x, y = rng.randrange(N), rng.randrange(N)
        px[x, y] = px[(x + 1) % N, y] = hx("93c4e2", 108)
    for x, y, n in ((2, 5, 5), (9, 12, 6), (11, 3, 3), (5, 14, 3)):
        for k in range(n):
            px[(x + k) % N, (y - k) % N] = hx("e6f6fc", 190 if 0 < k < n - 1 else 140)
    return img


GLOW = {"cyan": "4fc9d6", "magenta": "d768c8", "pearl": "e6e0ea", "violet": "9a7de6", "emerald": "4fc27f", "ruby": "dc5a56", "amber": "eda544"}


def glowstone(name: str, at) -> Image.Image:
    """Nodules with a lit heart and a dull seam between them, like the game's own glowstone. `at` gives the colour of a pixel."""
    seeds, look = voronoi("frost_glowstone", 13)
    img = new()
    px = img.load()
    rng = rng_for("frost_glowstone_grain")
    for y in range(N):
        for x in range(N):
            i, edge = look(x + 0.5, y + 0.5)
            b, light = at(x, y), seeds[i][2]
            c = shade(b, 0.62) if edge < 0.55 else shade(b, 0.82 + 0.12 * light) if edge < 1.5 else mix(b, WHITE, 0.18 + 0.4 * light) if edge < 3 else mix(b, WHITE, 0.62)
            px[x, y] = shade(c, 0.97 + 0.06 * rng.random())
    return img


AURORA_RING = [hx("5fd0c8"), hx("6fb0e6"), hx("9a86e8"), hx("d980cf"), hx("eaa07f"), hx("d6d27a"), hx("72cf93")]


def aurora_film(frames: int = 14) -> list[Image.Image]:
    def at(t: float) -> Color:
        t = t % 1 * len(AURORA_RING)
        i = min(int(t), len(AURORA_RING) - 1)
        return mix(AURORA_RING[i], AURORA_RING[(i + 1) % len(AURORA_RING)], t - i)
    return [glowstone("aurora_prismatic", lambda x, y, k=k: at(k / frames + (math.sin(2 * math.pi * x / N) + math.cos(2 * math.pi * y / N)) * 0.16)) for k in range(frames)]


def prism_glass(hue: str) -> Image.Image:
    """Clear coloured glass with broad facets of light across it and a bright bevel."""
    b = CORAL[hue][2]
    img = new()
    px = img.load()
    for y in range(N):
        for x in range(N):
            band = (x + 2 * y) % N
            c, a = (mix(b, WHITE, 0.45), 150) if band in (3, 4, 5) else (mix(b, WHITE, 0.25), 134) if band in (6, 11) else (b, 112)
            rim = min(x, y, 15 - x, 15 - y)
            if rim == 0:
                c, a = (mix(b, WHITE, 0.6), 220) if x == 0 or y == 0 else (shade(b, 0.8), 210)
            px[x, y] = rgba(c, a)
    return img


def chandelier_metal() -> Image.Image:
    return grain("chandelier_metal", [hx("6b7480"), hx("85909b"), hx("a0abb4"), hx("bcc6cc")], 26, (2, 5), across=True, strength=0.8)


PEARL_CORE = [
    "................",
    "................",
    "......9999......",
    "....99pppp99....",
    "...9ppwwpppq9...",
    "...9pwwwppqq9...",
    "..9ppwwpppqqr9..",
    "..9pppppppqqr9..",
    "..9ppppppqqrr9..",
    "..9qpppqqqrrr9..",
    ".s99qqqqqrrr99s.",
    ".sss9rrrrrr9sss.",
    ".tsssst99tssstt.",
    "..ttssssssstt...",
    "....tttttttt....",
    "................"]
PRISM_CORE = [
    "................",
    ".......cc.......",
    "....c..cC..m....",
    "....cC.CC.mM....",
    ".....CcCCmMM....",
    "..cc.CCwwMm..mm.",
    "...cCCwwwwMMmm..",
    ".....cwwwwwM....",
    ".....pwwwwwv....",
    "...pPPwwwwVVvv..",
    "..pp.PPwwVV..vv.",
    ".....pPPVVvV....",
    "....pP.PV.vV....",
    "....p..PV..v....",
    ".......pv.......",
    "................"]


def core(rows: list[str]) -> Image.Image:
    return from_mask(rows, {"9": hx("8b92a4"), "p": hx("dfe3ec"), "w": WHITE, "q": hx("c3cadb"), "r": hx("a5add0"), "s": hx("d9b9a4"), "t": hx("a9836f"),
                            "c": CORAL["cyan"][1], "C": CORAL["cyan"][3], "m": CORAL["magenta"][1], "M": CORAL["magenta"][3], "P": CORAL["pearl"][3], "v": CORAL["violet"][1], "V": CORAL["violet"][3]}
                     | ({"p": CORAL["pearl"][1]} if rows is PRISM_CORE else {}))


def abyssal_charm() -> Image.Image:
    return from_mask([
        "......sSs.......",
        ".....s...S......",
        "......sSs.......",
        "..c....S....m...",
        ".cC.c..S..m.Mm..",
        "..CcC.999.MmM...",
        "...CC9ppp9MM....",
        ".ccC9ppwwp9Mmm..",
        "...C9pwwpq9M....",
        ".ppP9pppqr9Vvv..",
        "...PP9qrr9VV....",
        "..PpP.999.VvV...",
        ".pP.p.....v.Vv..",
        "..p.........v...",
        "................",
        "................"], {"s": hx("8f7f62"), "S": hx("b9a98c"), "9": hx("7f8aa4"), "p": hx("d5dcea"), "w": WHITE, "q": hx("b9c4dc"), "r": hx("98a5cc"), "c": CORAL["cyan"][1],
                              "C": CORAL["cyan"][3], "m": CORAL["magenta"][1], "M": CORAL["magenta"][3], "P": CORAL["pearl"][3], "v": CORAL["violet"][1], "V": CORAL["violet"][3]})


# --------------------------------------------------------------------------- 11. Cathedral Glade
ASHLAR = [hx("4f514c"), hx("5b5d57"), hx("676961"), hx("73756c"), hx("7f8177")]
MOSS = [hx("3f5230"), hx("4d6239"), hx("5d7444")]


def ashlar(k: int) -> Image.Image:
    """Two courses of dressed stone. All four share their joints; the moss in them differs."""
    img = strewn("cathedral_ashlar", ASHLAR, 52, 3)
    px = img.load()
    joint, lit = hx("3c3e3a"), hx("888a80")
    for x in range(N):
        px[x, 7] = px[x, 15] = joint
        px[x, 0] = px[x, 8] = mix(px[x, 0 if x % 2 else 8], lit, 0.5)
    for y in range(0, 7):
        px[9, y] = joint
        px[10, y] = mix(px[10, y], lit, 0.4)
    for y in range(8, 15):
        px[1, y] = joint
        px[2, y] = mix(px[2, y], lit, 0.4)
    rng = rng_for(f"cathedral_ashlar_moss_{k}")
    for _ in range((3, 6, 4, 8)[k]):
        x, y = rng.randrange(1, 14), rng.choice((5, 6, 13, 14, 3, 11))
        for a, b in ((0, 0), (1, 0), (0, 1), (-1, 1), (1, 1), (0, -1)):
            if rng.random() < 0.75 and 0 <= y + b < N:
                px[(x + a) % N, y + b] = MOSS[rng.randrange(3)]
    return img


SOOT = [hx("242326"), hx("2e2d30"), hx("39373a"), hx("454345"), hx("535051")]


def soot_ashlar(k: int) -> Image.Image:
    """The dressed stone of the abbey under centuries of smoke: nearly black, with pale runs where the rain found a way down."""
    img = strewn("soot_ashlar", SOOT, 50, 3)
    px = img.load()
    joint, lit = hx("19181b"), hx("5f5b5a")
    for x in range(N):
        px[x, 7] = px[x, 15] = joint
        px[x, 0] = mix(px[x, 0], lit, 0.45) if x % 3 else px[x, 0]
        px[x, 8] = mix(px[x, 8], lit, 0.45) if x % 3 != 1 else px[x, 8]
    for y in range(0, 7):
        px[9, y] = joint
    for y in range(8, 15):
        px[1, y] = joint
    rng = rng_for(f"soot_ashlar_runs_{k}")
    for _ in range((1, 0, 2, 1)[k]):
        x, y, long = rng.choice((3, 5, 7, 11, 13)), rng.choice((1, 9)), rng.randint(3, 5)
        for i in range(long):
            px[x, y + i] = mix(px[x, y + i], hx("8a8480"), 0.42 - 0.07 * i)
    return img


def mourner_robe() -> Image.Image:
    """Cloth of stone: deep folds that run from top to bottom."""
    img = new()
    px = img.load()
    rng = rng_for("mourner_robe")
    fold = [2, 3, 4, 3, 1, 0, 1, 3, 4, 3, 2, 0, 1, 2, 3, 1]
    tones = [hx("1c1b1f"), hx("28272b"), hx("353438"), hx("434246"), hx("525054")]
    for x in range(N):
        for y in range(N):
            v = max(0, min(4, fold[x] + (1 if rng.random() < 0.10 else -1 if rng.random() < 0.12 else 0)))
            px[x, y] = tones[v]
    for x, y in ((2, 3), (8, 6), (14, 11), (7, 13)):
        px[x, y] = hx("6d6b6e")
    return img


def mourner_void() -> Image.Image:
    img = new(hx("060609"))
    px = img.load()
    for i in range(N):
        for a, b in ((i, 2), (4, i), (11, i)):
            px[a, b] = hx("111116")
    return img


def gothic_pillar(stone=ASHLAR, damp=4) -> tuple[Image.Image, Image.Image]:
    """Slender shafts bundled together: each has its light on the left and its shadow on the right."""
    side, top = new(), new()
    px, tp = side.load(), top.load()
    rng = rng_for("carved_gothic_pillar")
    lift = [1, 3, 2, 0, 0, 2, 4, 3, 2, 1, 0, 2, 3, 2, 1, 0]
    for x in range(N):
        for y in range(N):
            v = max(0, min(4, lift[x] + (1 if rng.random() < 0.16 else -1 if rng.random() < 0.16 else 0)))
            px[x, y] = stone[v]
    for _ in range(damp):
        x, y = rng.randrange(N), rng.randrange(N)
        for k in range(3):
            px[x, (y + k) % N] = MOSS[k % 3]
    for y in range(N):
        for x in range(N):
            r = max(abs(x - 7.5), abs(y - 7.5))
            tp[x, y] = shade(stone[3 if r < 5 else 1 if r < 6 else 4 if r < 7 else 2], 0.95 + 0.1 * rng.random())
    return side, top


LEAD = hx("2b2c33")
PANES = {
    "ruby": ("b8383c", "d2544a", "8f2c44", "d59a44"), "sapphire": ("3458b4", "4f7fd0", "5a4aa8", "78b4d8"), "emerald": ("2f8f56", "57b06a", "2f7f86", "c9b24c"),
    "gold": ("d69c34", "ecc058", "c9743a", "f2dc94"), "amethyst": ("7a48b0", "9c6cd0", "4e4cae", "d07ab8"), "rose_mosaic": ("cc4a6a", "4a72c8", "e0aa48", "7e54ba"),
}


def stained(name: str) -> Image.Image:
    """Diamonds of clear coloured glass in lead. The lattice runs on into every neighbour, and each pane has a lit corner."""
    tones = [hx(c) for c in PANES[name]]
    img = new()
    px = img.load()
    order = {(0, 0): 0, (1, 1): 1, (1, 0): 2, (0, 1): 3}
    for y in range(N):
        for x in range(N):
            a, b = (x + y) % 8, (x - y) % 8
            if a == 0 or b == 0:
                px[x, y] = LEAD if (x * 3 + y) % 5 else shade(LEAD, 1.4)
                continue
            i, j = ((x + y) // 8) % 2, ((x - y) // 8) % 2
            c = tones[order[i, j]]
            heart = min(a, 8 - a) + min(b, 8 - b)
            # as clear as the game's own stained glass: one sees through the panes, and only their lit corners and the lead hold the eye
            lit = a < 3 and heart > 3
            c = mix(c, WHITE, 0.30) if lit else c if heart > 3 else shade(c, 0.9)
            px[x, y] = rgba(c, 150 if lit else 112 if heart > 3 else 128)
    return img


SPILL = {"ruby": "e0555a", "gold": "eec05a", "emerald": "62c486", "sapphire": "6a90e6", "amethyst": "a97de0"}


def spilled(name: str) -> Image.Image:
    """Snow with the light of a window on it: soft diamonds of colour, as the lead let them through."""
    img = strewn("stained_light", [hx("e2eaee"), hx("ecf1f3"), hx("f4f7f8")], 26, 3)
    px = img.load()
    for y in range(N):
        for x in range(N):
            a, b = (x + y) % 8, (x - y) % 8
            px[x, y] = mix(px[x, y], hx(SPILL[name]), 0.34 if a == 0 or b == 0 else 0.62 if (((x + y) // 8) + ((x - y) // 8)) % 2 else 0.52)
    return img


ROSE = {"a": hx("6e1c22"), "b": hx("992a2c"), "c": hx("be3f3a"), "d": hx("dc7466"), "y": hx("e2b65a"), "f": hx("e6eff2"),
        "g": hx("2f4a2c"), "h": hx("41633a"), "i": hx("58804a"), "s": hx("4a4030"), "t": hx("5f5340")}


def rose_low() -> Image.Image:
    return from_mask([
        "................",
        "....f.....cd....",
        "...cdc...bcyc...",
        "..bcycd.hbbcb...",
        "...bbbh.hiabi...",
        "..hiabihsih.....",
        "...ihs.hs...f...",
        ".f...shst.cdc...",
        ".cdc.hsti.bcycd.",
        "bcycdhisihhbbb..",
        ".bbbihshs.iabh..",
        ".habi.htsi.hsih.",
        "..ihshistihshi..",
        "...hsihsthis....",
        ".hi.shistshi.h..",
        "..hihsitsihihs.."], ROSE)


def rose_tall(half: str) -> Image.Image:
    if half == "upper":
        return from_mask([
            "................",
            "................",
            ".....f..........",
            "....cdc.........",
            "...bcycd..cd....",
            "....bbb..bcycf..",
            ".f..iabh..bbb...",
            ".cdc.hsi.hiab...",
            "bcycd.shihsh....",
            ".bbbhihs.si..cd.",
            ".iabi.hshs..bcyc",
            "..hshi.sti.hibb.",
            "...ihshshihsiab.",
            ".cd..hisihs.hi..",
            "bcychi.sths.....",
            ".bbbihshihsi...."], ROSE)
    return from_mask([
        ".hab.hsths.hi...",
        "..hi..sti.hcd...",
        "...hihshs.bcyc..",
        ".f..hisihiibbb..",
        ".cdc..hshshabi..",
        "bcycdihtihs.....",
        ".bbbhi.sth.cdf..",
        ".iab.hisihbcyc..",
        "..hihshthiibbb..",
        "...hihisih.iab..",
        ".cd..hsths.hi...",
        "bcyci.hshihs....",
        ".bbbhihtsih..h..",
        ".hab.hsihsihih..",
        "..hihsihtshshi..",
        ".hihishsthihsih."], ROSE)


def relic() -> Image.Image:
    """A small gilded casket with a window of ruby glass."""
    return from_mask([
        "................",
        ".......gg.......",
        "......gGGd......",
        ".....gGWGGd.....",
        "....gGGGGGGd....",
        "...gGGggggGGd...",
        "..gGWGGGGGGGGd..",
        "..dddddddddddd..",
        "..gGrrGrrGrrGd..",
        "..gGrWGrWGrWGd..",
        "..gGrrGrrGrrGd..",
        "..gGrrGrrGrrGd..",
        "..gGGGGGGGGGGd..",
        "..dddddddddddd..",
        ".gGGGGGGGGGGGGd.",
        "................"], {"g": hx("b98a38"), "G": hx("dcb45c"), "W": hx("fff0c0"), "d": hx("80581f"), "r": hx("a8333c")})


# --------------------------------------------------------------------------- 12. Observatory Peaks
NIGHT = [hx("1c2752"), hx("212e60"), hx("27366e"), hx("2e3f7c")]
CHART = 4                                                                    # tiles to a side; the chart repeats without a seam
GOLD = [hx("8f6a28"), hx("b98d3c"), hx("dbb258"), hx("f3d98c"), hx("fff6d0")]


def star_chart() -> tuple[Image.Image, Image.Image]:
    """Four by four tiles of a map of the sky: the ground with its faint circles, and the stars with the lines between them, which shine."""
    size = CHART * N
    ground, light = Image.new("RGBA", (size, size)), Image.new("RGBA", (size, size), (0, 0, 0, 0))
    base = strewn("star_chart_tile", NIGHT, 40, 3)
    for x in range(0, size, N):
        for y in range(0, size, N):
            ground.paste(base, (x, y))
    g, s = ground.load(), light.load()
    rng = rng_for("star_chart")
    for cx, cy, r in ((22, 26, 17), (22, 26, 11), (54, 52, 15), (54, 52, 8)):                       # the paths of the planets
        for k in range(int(r * 9)):
            a = k * 2 * math.pi / (r * 9)
            x, y = round(cx + r * math.cos(a)) % size, round(cy + r * math.sin(a)) % size
            g[x, y] = mix(g[x, y], hx("6f8fd0"), 0.36 if k % 9 < 7 else 0)
    for i in range(size):                                                                              # the joints of the tiles
        for j in range(0, size, N):
            g[i, j + 15] = shade(g[i, j + 15], 0.78)
            g[j + 15, i] = shade(g[j + 15, i], 0.78)

    def star(x: int, y: int, big: int) -> None:
        x, y = x % size, y % size
        s[x, y] = GOLD[4]
        for k in range(1, big + 1):
            for a, b in ((k, 0), (-k, 0), (0, k), (0, -k)):
                s[(x + a) % size, (y + b) % size] = GOLD[3 if k == 1 else 2]

    def line(x0: int, y0: int, x1: int, y1: int) -> None:
        n = max(abs(x1 - x0), abs(y1 - y0))
        for k in range(2, n - 1):
            x, y = round(x0 + (x1 - x0) * k / n) % size, round(y0 + (y1 - y0) * k / n) % size
            if s[x, y][3] == 0:
                s[x, y] = GOLD[1]

    signs = (
        ([(6, 8), (14, 5), (22, 9), (29, 14), (27, 24), (38, 27), (40, 16), (29, 14)], (1, 1, 2, 1, 1, 2, 1, 1)),                    # the wain
        ([(48, 6), (55, 12), (51, 20), (60, 24), (68, 19), (67, 9), (55, 12)], (2, 1, 1, 1, 2, 1, 1)),                               # the crown, over the edge
        ([(9, 36), (18, 41), (15, 50), (25, 55), (24, 66), (12, 60), (15, 50)], (1, 2, 1, 1, 1, 2, 1)),                               # the sled
        ([(35, 40), (45, 38), (52, 45), (49, 55), (40, 58), (35, 50), (35, 40)], (1, 1, 2, 1, 1, 1, 1)))                              # the bell
    for points, big in signs:
        for (x0, y0), (x1, y1) in zip(points, points[1:]):
            line(x0, y0, x1, y1)
        for (x, y), b in zip(points, big):
            star(x, y, b)
    for _ in range(46):
        x, y = rng.randrange(size), rng.randrange(size)
        if s[x, y][3] == 0:
            s[x, y] = rng.choice((GOLD[1], GOLD[2], hx("b9cdf4")))
    return ground, light


def gilded(k: int) -> Image.Image:
    """Gold leaf with a diamond of night sky let into it, and in the diamond a star, a moon, small stars or a sun."""
    img = strewn("gilded_constellation", [hx("b88b3a"), hx("c99b45"), hx("d8ac54"), hx("e4bd68")], 34, 3)
    px = img.load()
    for y in range(N):
        for x in range(N):
            d = abs(x - 7.5) + abs(y - 7.5)
            if d < 6.5:
                px[x, y] = NIGHT[1 + (x * 3 + y * 5) % 2]
            elif d < 7.5:
                px[x, y] = GOLD[0]
            elif d < 8.5 and (x < 8 or y < 8):
                px[x, y] = mix(px[x, y], GOLD[3], 0.5)
    art = (("...4....", "...3....", "..232...", "4334334.", "..232...", "...3....", "...4....", "........"),
           ("........", "..333...", ".433....", ".43.....", ".43.....", ".433..3.", "..33333.", "........"),
           ("...4....", "........", ".3...2..", "........", "4..3...4", "........", ".2...3..", "...4...."),
           ("...3....", ".3...3..", "..222...", "3.242.3.", "..222...", ".3...3..", "...3....", "........"))[k]
    for y, row in enumerate(art):
        for x, c in enumerate(row):
            if c != ".":
                px[4 + x, 4 + y] = GOLD[int(c)]
    return img


BRASS = [hx("8a6526"), hx("a97f33"), hx("c49a45"), hx("d6ae58"), hx("e8c777")]


def old_brass() -> Image.Image:
    """Cast brass that has stood in the weather: a soft sheen, and green in its lower corners."""
    img = brass_plate("weathered_brass_block", BRASS)
    px = img.load()
    rng = rng_for("weathered_brass_patina")
    for x, y in ((1, 14), (2, 14), (1, 13), (3, 14), (13, 14), (14, 14), (14, 13), (14, 1), (8, 14)):
        if rng.random() < 0.8:
            px[x, y] = mix(px[x, y], hx("6f9480"), 0.5)
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        px[x, y], px[x, y - 1] = BRASS[0], BRASS[4]
    return img


def lens() -> Image.Image:
    """Ground glass with a breath of blue in it. One arc of light runs from corner to corner."""
    img = new(hx("9fdbe6", 84))
    px = img.load()
    for y in range(N):
        for x in range(N):
            r = math.hypot(x + 6, y + 6)
            if 14.5 < r < 16 or 20 < r < 20.8:
                px[x, y] = hx("e9fbff", 170)
            elif 16 <= r < 17.4:
                px[x, y] = hx("c2ecf4", 120)
            if min(x, y) == 0 or max(x, y) == 15:
                px[x, y] = hx("78b8c8", 150)
    return img


def tube_end() -> Image.Image:
    """What one sees in the eyepiece: a ring of brass and a disc of night with one star."""
    img = new()
    px = img.load()
    for y in range(N):
        for x in range(N):
            r = math.hypot(x - 7.5, y - 7.5)
            px[x, y] = BRASS[1 if r > 7.4 else 3 if r > 5.6 else 0] if r > 4.6 else NIGHT[0 if r > 3 else 2]
    put(img, [(7, 7)], GOLD[4])
    put(img, [(6, 7), (8, 7), (7, 6), (7, 8)], GOLD[3])
    return img


def astrolabe(k: int) -> Image.Image:
    """Thirty-two positions of the rule on a small brass astrolabe."""
    img = new()
    px = img.load()
    a = k * 2 * math.pi / 32
    for y in range(N):
        for x in range(N):
            dx, dy = x - 7.5, y - 7.5
            r = math.hypot(dx, dy)
            if r > 7.6:
                continue
            if r > 6.4:
                c = BRASS[4 if dx + dy < -5 else 0 if dx + dy > 5 else 2]
            elif r > 5.4:
                c = BRASS[1] if int((math.atan2(dy, dx) + math.pi) * 6 / math.pi) % 2 else BRASS[3]
            else:
                c = NIGHT[1 + (x + y) % 2]
            px[x, y] = c
    for x, y in ((5, 5), (10, 6), (6, 10), (9, 10)):
        px[x, y] = hx("9fb4e4")
    for t in range(-9, 11):
        x, y = 7.5 + math.sin(a) * t * 0.5, 7.5 - math.cos(a) * t * 0.5
        i, j = int(x + 0.5), int(y + 0.5)
        px[i, j] = GOLD[4] if t > 6 else GOLD[3] if t > 0 else hx("a8763a")
    put(img, [(7, 7), (8, 8), (7, 8), (8, 7)], GOLD[2])
    return img


def knocker() -> Image.Image:
    return strewn("shrine_wax", [hx("d9cdb0"), hx("e6dcc3"), hx("f1e9d6"), hx("f9f4e8")], 24, 2)


# ---------------------------------------------------------------------------
def draw(blocks: dict[str, Image.Image]) -> None:
    # ---- the reef
    for hue in CORAL:
        blocks["frost_coral_" + hue], blocks[f"frost_coral_{hue}_fan"] = coral(hue), fan(hue)
        blocks[hue + "_prism_glass"] = prism_glass(hue)
        c = CORAL[hue]
        metal, glow, heart = "5d6b74", "%02x%02x%02x" % c[2][:3], "%02x%02x%02x" % c[4][:3]
        blocks[hue + "_reef_lantern"] = lantern_sheet(metal, glow, heart)
        save(lantern_item(metal, glow, heart), "item", hue + "_reef_lantern")
        save(shard("%02x%02x%02x" % c[2][:3]), "item", hue + "_frost_coral_shard")
    blocks["luminous_kelp_pillar"], blocks["luminous_kelp_pillar_top"] = kelp_pillar()
    blocks["luminous_kelp"], blocks["luminous_kelp_tip"] = kelp(False), kelp(True)
    blocks["sea_pearl_icicle_cluster"], blocks["sea_pearl_icicle_cluster_end"] = pearl_cluster(False), pearl_cluster(True)
    blocks["glacier_glass_ice"] = glacier_glass()
    for hue, c in GLOW.items():
        blocks[hue + "_glowstone"] = glowstone(hue, lambda x, y, c=hx(c): c)
    film(aurora_film(), "aurora_prismatic_glowstone", 7)
    blocks["chandelier_metal"] = chandelier_metal()
    save(core(PEARL_CORE), "item", "sea_pearl_core")
    save(core(PRISM_CORE), "item", "prism_coral_core")
    save(abyssal_charm(), "item", "abyssal_frost_charm")

    # ---- the cathedral
    four(blocks, "cathedral_mossy_ashlar", ashlar)
    four(blocks, "soot_blackened_ashlar", soot_ashlar)
    blocks["mourner_robe"], blocks["mourner_void"] = mourner_robe(), mourner_void()
    blocks["carved_gothic_pillar"], blocks["carved_gothic_pillar_top"] = gothic_pillar()
    blocks["soot_blackened_pillar"], blocks["soot_blackened_pillar_top"] = gothic_pillar(SOOT, 0)
    for name in PANES:
        blocks["illuminated_stained_glass_" + name] = stained(name)
    for name in SPILL:
        blocks["stained_light_snow_" + name] = spilled(name)
    blocks["crimson_frost_rose"] = rose_low()
    for half in ("lower", "upper"):
        blocks["tall_crimson_frost_rose_" + half] = rose_tall(half)
    blocks["shrine_wax"] = knocker()
    save(relic(), "item", "gilded_relic")

    # ---- the observatory
    ground, light = star_chart()
    for part in range(CHART * CHART):
        x, y = part % CHART * N, part // CHART * N
        blocks[f"star_chart_tile_{part}"], blocks[f"star_chart_lines_{part}"] = ground.crop((x, y, x + N, y + N)), light.crop((x, y, x + N, y + N))
    blocks["star_chart_side"] = strewn("star_chart_tile", NIGHT, 40, 3)
    four(blocks, "gilded_constellation_tile", gilded)
    blocks["weathered_brass_block"], blocks["observatory_lens_glass"], blocks["telescope_eyepiece"] = old_brass(), lens(), tube_end()
    blocks["copper_observatory_lamp"] = lantern_sheet("a85f3c", "ffc06a", "fff1cc")
    save(lantern_item("a85f3c", "ffc06a", "fff1cc"), "item", "copper_observatory_lamp")
    blocks["celestial_star_crystal"] = crystal_cluster("celestial_star_crystal", "ecc772")
    for k in range(32):
        save(astrolabe(k), "item", f"astrolabe_compass_{k:02d}")
