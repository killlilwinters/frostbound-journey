"""The faces of whole blocks, painted with the brushes of soft.py. What is drawn here takes the place of whatever another generator makes for the same name,
and `finish` takes the poster look out of everything else. All generators that write block textures call finish(img, name) before they save.
"""
from __future__ import annotations

import re

import numpy as np
from PIL import Image

from soft import N, courses, dust, overgrow, plate, ramp, slopes, soften, spread


def hx(h: str, a: int = 255):
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def pal(text: str, a: int = 255) -> list:
    return [hx(c, a) for c in text.split()]


MOSS = pal("4c5834 566339 616f41 6d7c49 7a8953")
RIME = pal("a3aaac b9c1c3 ced6d8 e1e8ea f0f5f6")


def _joints(rows) -> np.ndarray:
    """1 in a joint, less beside it: where damp stays and snow is not trodden away."""
    m = np.zeros((N, N))
    for y0, high, cols in rows:
        m[(y0 + high - 1) % N] = 1
        for y in range(y0, y0 + high):
            for x in cols:
                m[y % N, x] = 1
    return np.maximum(m, 0.55 * np.maximum.reduce([np.roll(m, 1, 0), np.roll(m, -1, 0), np.roll(m, 1, 1), np.roll(m, -1, 1)]))


# --------------------------------------------------------------------------- stone
ASHLAR = [(0, 8, [9]), (8, 8, [1])]


def cathedral_ashlar(k: int) -> Image.Image:
    img, _ = courses("cathedral_ashlar", ramp(hx("585c56"), hx("8f9288"), 6), pal("484b47 52564f"), ASHLAR)
    low = np.array([[0.35 * ((y % 8) >= 4)] * N for y in range(N)])
    return overgrow(img, f"cathedral_ashlar_moss_{k}", MOSS, (0.07, 0.13, 0.10, 0.22)[k], _joints(ASHLAR) * 0.6 + low, keep=0.15)


def soot_ashlar(k: int) -> Image.Image:
    img, _ = courses("soot_ashlar", ramp(hx("2b2a2d"), hx("5d5a59"), 6, 0.04), pal("201f22 28272a"), ASHLAR)
    if k in (0, 2, 3):                                                                    # the rain has washed a pale run into it
        pale = np.array([[1.0 if abs(x - (4, 0, 12, 7)[k]) < 1 else 0.4 if abs(x - (4, 0, 12, 7)[k]) < 3 else -1 for x in range(N)]] * N)
        img = overgrow(img, f"soot_runs_{k}", pal("3a3837 484544 575351 67625f 75706b"), 0.07, pale, keep=0.45)
    return img


PAVING = [(0, 8, [5, 13]), (8, 8, [1, 9])]
SLABS = [(0, 8, [11]), (8, 8, [4])]


def flagstone(k: int) -> Image.Image:
    """Broad worn slabs. The snow has mostly been trodden away: a breath of rime on the stone, never white lines in the joints."""
    img, _ = courses("flagstone", ramp(hx("707374"), hx("8f9290"), 6), pal("5f6263 686b6b"), SLABS, rough=0.8, bevel=0.4)
    img = overgrow(img, f"flagstone_moss_{k}", MOSS, (0.04, 0.02, 0.07, 0.03)[k], _joints(SLABS) * 0.8, keep=0.35)
    return overgrow(img, f"flagstone_rime_{k}", pal("8b908c 989e9a a6aca9 b3b9b7"), (0.10, 0.18, 0.05, 0.30)[k], keep=0.35)


def terrace_stone() -> Image.Image:
    return courses("carved_terrace_stone", ramp(hx("bdb29b"), hx("eae2cf"), 6, 0.03), pal("a3977f aea28a"), [(0, 8, [7, 15]), (8, 8, [3, 11])], rough=0.75, bevel=0.8)[0]


def gingerbread_bricks() -> Image.Image:
    rows = [(0, 4, [7, 15]), (4, 4, [3, 11]), (8, 4, [7, 15]), (12, 4, [3, 11])]
    return courses("gingerbread_bricks", ramp(hx("7d4524"), hx("a9683b"), 6), pal("bda587 cbb596"), rows, rough=0.8, bevel=0.9)[0]


def shrine_stone() -> Image.Image:
    img = spread(slopes("shrine_stone", 10, 4.6, 2.0, 0.14), ramp(hx("7d7f77"), hx("a3a49b"), 5))
    return overgrow(img, "shrine_stone_moss", MOSS, 0.10, keep=0.25)


def firebox() -> Image.Image:
    """The small window of the stone lantern: brightest in the middle, and the stone about it is warm."""
    img = shrine_stone()
    px = img.load()
    for y in range(N):
        for x in range(N):
            d = max(abs(x - 7.5) - 2.5, abs(y - 8) - 3)
            if d <= 0:
                px[x, y] = pal("fff3cd ffeab3 f8d68c eebb63")[min(3, int((abs(x - 7.5) + abs(y - 8)) * 0.62))]
            elif d <= 1.5:
                px[x, y] = tuple(round(v + (w - v) * (0.32 if d <= 1 else 0.14)) for v, w in zip(px[x, y][:3], hx("e0a04c"))) + (255,)
    return img


def slate(k: int) -> Image.Image:
    img = spread(slopes("fjord_slate", 90, 4.2, 2.2, 0.12, 0.7), ramp(hx("3c4450"), hx("646c78"), 6))
    if k % 2:
        img = overgrow(img, f"fjord_slate_rime_{k}", pal("5d6873 6d7883 7f8a94 929ca5 a6b0b7"), 0.06, keep=0.3)
    return img


def layered(k: int) -> Image.Image:
    base = slopes("frosted_limestone", 0, 5.2, 4.0, 0.12)
    img = spread(base, ramp(hx("b3a995"), hx("e4dccb"), 6, 0.03))
    return dust(img, f"limestone_rime_{k}", pal("dcd6c8 e3ded3 eae7df"), (0.05, 0.09, 0.03, 0.07)[k])


# --------------------------------------------------------------------------- baked, boiled and sugared
def gingerbread(k: int) -> Image.Image:
    img = spread(slopes("gingerbread_stone", 25, 4.2, 1.5, 0.22), ramp(hx("7c431f"), hx("ab6a38"), 6))
    px = img.load()
    for x, y in (((3, 4), (11, 12), (13, 2)), ((6, 9), (14, 13)), ((2, 13), (9, 6), (12, 9)), ((5, 2), (10, 14)))[k]:       # a grain of sugar and the dimple it lies in
        for (a, b), c in (((0, 0), "ecd3ac"), ((1, 0), "cf9f6c"), ((0, 1), "c08c58"), ((1, 1), "6f3b1b")):
            px[(x + a) % N, (y + b) % N] = hx(c)
    return img


def candy(name: str, dark: str, light: str, gloss: str) -> Image.Image:
    c = ramp(hx(dark), hx(light), 5, 0.02) + [hx(gloss)]
    return spread(slopes(name, 45, 6.4, 3.0, 0.05), c, [0.20, 0.27, 0.27, 0.17, 0.07, 0.02])


def gumdrop(name: str, base: list) -> Image.Image:
    img = spread(slopes(name, 60, 5.0, 1.1, 0.10, 0.8), base[:5], [0.12, 0.27, 0.34, 0.20, 0.07])
    px = img.load()
    for x, y in ((2, 3), (7, 1), (12, 4), (5, 7), (10, 9), (15, 8), (1, 11), (7, 13), (13, 14)):                          # sugar
        px[x, y] = base[5]
        px[(x + 1) % N, (y + 1) % N] = base[0]
    return img


def frostcap(name: str, skin: list, spot: list) -> Image.Image:
    """Like the game's red mushroom: one skin of close tones, a few round spots, each lit on its upper left and sunk into a lighter ring."""
    img = spread(slopes(name, 0, 4.4, 3.2, 0.12), skin[:4], [0.18, 0.30, 0.34, 0.18])
    px = img.load()
    for x, y in ((3, 2), (11, 6), (6, 11), (14, 13)):
        for a, b in ((-1, 0), (-1, 1), (0, -1), (1, -1), (2, 0), (2, 1), (0, 2), (1, 2)):
            px[(x + a) % N, (y + b) % N] = skin[4]
        for (a, b), i in (((0, 0), 1), ((1, 0), 0), ((0, 1), 0), ((1, 1), 1)):
            px[(x + a) % N, (y + b) % N] = spot[1 - i]
    return img


def snow(name: str, colours: list, angle: float = 40) -> Image.Image:
    return spread(slopes(name, angle, 4.4, 1.5, 0.14, 0.8), colours)


def night_snow(k: int) -> Image.Image:
    img = snow("indigo_snow", pal("3b3f74 41457c 474c85 4d538e 545a97"))
    px = img.load()
    for x, y in (((4, 5), (12, 11)), ((9, 3),), ((2, 12), (13, 6)), ((7, 9),))[k]:
        px[x, y] = hx("a9b4e0")
        px[(x + 1) % N, y] = px[x, (y + 1) % N] = hx("6a72ae")
    return img


# --------------------------------------------------------------------------- wax and mushroom flesh
def wax(name: str, dark: str, light: str, run: float = 90) -> Image.Image:
    return spread(slopes(name, run, 4.6, 1.9, 0.16, 0.8), ramp(hx(dark), hx(light), 6, 0.03))


def petal(name: str, colours: list) -> Image.Image:
    """The wall of a flower the size of a house: veins that run from the stalk to the rim, and light that comes through between them."""
    return spread(slopes(name, 90, 4.8, 1.7, 0.10, 0.7), colours, [0.14, 0.24, 0.28, 0.22, 0.12])


def kelp(name: str, angle: float) -> Image.Image:
    img = spread(slopes(name, angle, 4.4, 2.0, 0.12, 0.7), pal("2f8478 38917f 439e89 51ab94 62b7a0 7cc6b0", 232), [0.13, 0.24, 0.28, 0.21, 0.11, 0.03])
    return img


# --------------------------------------------------------------------------- ice
def ice(name: str, colours: list, k: int, wave: float = 5.4) -> Image.Image:
    """The game's packed ice in other colours: bands that climb to the right through six close tones, the lightest only as a glint on a crest."""
    v = slopes(name, 45, wave, 2.8, 0.05)
    img = spread(v, colours, [0.19, 0.30, 0.31, 0.16, 0.03, 0.01])
    if k:                                                                                       # a scratch or two, no lighter than the crests are
        px = img.load()
        for x, y, long in (((3, 12, 4), (11, 5, 3)), ((8, 9, 5),), ((2, 6, 3), (10, 14, 4)))[k - 1]:
            for i in range(long):
                p = ((x + i) % N, (y - i) % N)
                px[p] = colours[4 if 0 < i < long - 1 else 3]
    return img


MIRROR = pal("5767a0 6072aa 6a7db3 7689bd 889acb a3b3dc")
GLACIAL = pal("7aa1ee 84aaf4 90b5fa 9dbffc b4cffd c4dafe")
VEINED = pal("94b1da 9ebae1 a8c4e7 b4ceed c4daf2 d8e7f8")
CHERRY = [(*c[:3], 184 - 2 * i) for i, c in enumerate(pal("b84a62 c3556d cd6279 d77187 e2879a efa6b4"))]


def gold_vein(k: int) -> Image.Image:
    img = ice("gold_veined_ice", VEINED, (k + 1) % 4)
    px = img.load()
    rising = [(0, 9), (1, 8), (2, 8), (3, 7), (4, 6), (5, 6), (6, 5), (6, 4), (7, 3), (8, 2), (8, 1), (9, 0)]
    onward = [(9, 15), (9, 14), (10, 13), (11, 13), (12, 12), (12, 11), (13, 10), (14, 10), (15, 9)]
    branch = [(7, 5), (8, 5), (9, 6), (10, 6), (11, 5)]
    for path in ((rising, onward), (rising, branch), (onward,), ())[k]:
        for i, (x, y) in enumerate(path):
            c, t = ("cdb06d", "bf9f58", "d8c081", "b8954f")[(i * 3 + x) % 4], min(0.88, 0.5 + 0.18 * min(i, len(path) - 1 - i))
            px[x, y] = tuple(round(px[x, y][j] * (1 - t) + hx(c)[j] * t) for j in range(3)) + (255,)
            if y + 1 < N and (x, y + 1) not in path:                                             # the ice is a shade darker beneath it
                px[x, y + 1] = tuple(round(v * 0.94) for v in px[x, y + 1][:3]) + (255,)
    return img


def cracked_wall(k: int) -> Image.Image:
    img = ice("cracked_glacial_wall", GLACIAL, 0)
    px = img.load()
    crack = (((3, 0), (3, 1), (4, 2), (4, 3), (5, 4), (6, 5), (6, 6), (7, 7), (5, 7), (4, 8), (8, 8), (8, 9)), ((12, 9), (11, 10), (11, 11), (10, 12), (9, 13), (9, 14), (12, 11), (13, 12)), ())[k]
    for x, y in crack:
        px[x, y] = tuple(round(v * 0.84) for v in px[x, y][:3]) + (255,)
        px[(x + 1) % N, y] = tuple(round(v + (w - v) * 0.4) for v, w in zip(px[(x + 1) % N, y][:3], hx("c0d7fe"))) + (255,)
    return img


# --------------------------------------------------------------------------- metal
BRASS = pal("735b32 85693b 947745 a1834e ad8f58 b99c63 c6aa71 d5bc86")
OLD = pal("6d5524 806530 92743a a38445 b39452 c1a45f cfb571 dcc686")


def brass() -> Image.Image:
    return plate("brass_block", BRASS)


def old_brass() -> Image.Image:
    img = plate("weathered_brass_block", OLD)
    corner = np.array([[1.0 if min(x, 15 - x) + min(y, 15 - y) < 5 else 0.3 if min(x, 15 - x, y, 15 - y) < 2 else -0.5 for x in range(N)] for y in range(N)])
    img = overgrow(img, "weathered_brass_patina", pal("56684f 64785a 738866 839873 94a783"), 0.13, corner, keep=0.35)
    px = img.load()
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        px[x, y] = OLD[7]
        px[x + 1 if x < 8 else x, y + 1] = OLD[0]
    return img


def iron(name: str, dark: str, light: str) -> Image.Image:
    return spread(slopes(name, 12, 4.4, 1.8, 0.14, 0.8), ramp(hx(dark), hx(light), 6, 0.01))


def frame_iron() -> Image.Image:
    img = plate("verdigris_frame", pal("343a33 3e453c 495146 545d50 60695b 6e7768"), wave=5.0)
    return overgrow(img, "verdigris_frame", pal("3f5a4b 4b6957 587964 678972 789a82"), 0.24, keep=0.25)


# --------------------------------------------------------------------------- which block gets which face
def _four(name: str, draw) -> dict:
    return {name + (f"_{k}" if k else ""): (lambda k=k: draw(k)) for k in range(4)}


FLAVOUR = {"red": ("942f3b", "ac424f", "c4747d"), "white": ("cfc9bd", "e4dfd5", "f5f2ec")}
SWIRL = {"blue": ("4e709d", "6385b1", "8fabcc"), "green": ("508755", "659c68", "92bb92"), "orange": ("ad6f38", "c1844c", "d8a779"), "pink": ("b56a84", "c87f97", "dca3b5"),
         "purple": ("6e548d", "8268a1", "a591bf"), "red": ("953541", "aa4852", "c47a82"), "yellow": ("b8974e", "cbac63", "ddc78d")}
PAINT = {
    **_four("cathedral_mossy_ashlar", cathedral_ashlar), **_four("soot_blackened_ashlar", soot_ashlar), **_four("snow_dusted_flagstone", flagstone),
    **_four("fjord_slate", slate), **_four("frosted_limestone", layered), **_four("gingerbread_stone", gingerbread), **_four("indigo_snow_block", night_snow),
    **_four("mirror_ice", lambda k: ice("mirror_ice", MIRROR, k)), **_four("gold_veined_ice", gold_vein), **_four("cherry_syrup_ice", lambda k: ice("cherry_syrup_ice", CHERRY, k)),
    **{f"cracked_glacial_wall_{k}": (lambda k=k: cracked_wall(k)) for k in range(3)},
    "carved_terrace_stone": terrace_stone, "gingerbread_bricks": gingerbread_bricks, "terrace_stone_shrine": shrine_stone, "terrace_stone_shrine_fire": firebox,
    **{f"{c}_candy_block": (lambda c=c: candy(f"{c}_candy_block", *FLAVOUR[c])) for c in FLAVOUR},
    **{f"lollipop_{c}_swirl": (lambda c=c: candy(f"lollipop_{c}_swirl", *SWIRL[c])) for c in SWIRL},
    "red_gumdrop_block": lambda: gumdrop("red_gumdrop", pal("ad3a47 b8434f c24c58 cb5662 d4626d e4959c")),
    "lime_gumdrop_block": lambda: gumdrop("lime_gumdrop", pal("67a848 70b04f 79b957 83c061 8ec86d b5dd9d")),
    "purple_gumdrop_block": lambda: gumdrop("purple_gumdrop", pal("7a4aa3 824fab 8b59b3 9463bb 9e70c3 bf9fd9")),
    "yellow_gumdrop_block": lambda: gumdrop("yellow_gumdrop", pal("cba63a d3ae41 d9b74b dfbf56 e5c864 f0dd98")),
    "red_frostcap_block": lambda: frostcap("red_frostcap", pal("8d302f 973534 a03b39 a9423f b5524d"), pal("e9d9d3 cfa9a2")),
    "teal_frostcap_block": lambda: frostcap("teal_frostcap", pal("2b7674 307f7d 368886 3d9290 4fa29f"), pal("dcebe8 a5ccc8")),
    "frostcap_mushroom": lambda: frostcap("frostcap_mushroom", pal("3f9cc6 48a5cd 52aed4 5db7da 74c6e2"), pal("d9f3fa a6dff0")),
    "bellflower_petal_block": lambda: petal("bellflower_petal", pal("93dcd2 a3e5db b3ece3 c3f2ea d4f7f1")),
    "crystal_bellflower_blossom": lambda: petal("crystal_bellflower_blossom", pal("93a9e2 a0b6ea adc3f0 bbd0f5 ccdef9")),
    "luminous_kelp_pillar": lambda: kelp("luminous_kelp_pillar", 90), "luminous_kelp_pillar_top": lambda: kelp("luminous_kelp_top", 30),
    "icing_snow": lambda: snow("icing_snow", pal("eceff6 f1f4f9 f6f8fb fafbfd fefeff"), 20),
    "cloud_block": lambda: snow("cloud_block", pal("e6edf4 edf2f8 f3f7fb f9fbfd ffffff"), 0),
    "beeswax_pillar_block": lambda: wax("beeswax_pillar_block", "d0b37c", "e9d3a1"), "beeswax_pillar_block_top": lambda: wax("beeswax_top", "d3b883", "ecd8aa", 20),
    "crimson_wax_block": lambda: wax("crimson_wax_block", "842a2d", "a03a3c"), "crimson_wax_block_top": lambda: wax("crimson_wax_top", "8f2f31", "a53e40", 20),
    "golden_wax_block": lambda: wax("golden_wax_block", "b98e38", "d6ae53", 35), "shrine_wax": lambda: wax("shrine_wax", "dfd5bd", "f3ecdc"),
    "molten_wax_puddle": lambda: wax("molten_wax_puddle", "d59d3a", "eec462", 15),
    "frostcap_stem": lambda: wax("frostcap_stem", "b8b1a2", "dfdacf"), "frostcap_stem_top": lambda: wax("frostcap_stem_top", "bfb8a9", "ddd7ca", 15), "frostcap_gills": lambda: wax("frostcap_gills", "a0957f", "d6cdb9"),
    "brass_block": brass, "weathered_brass_block": old_brass, "worn_iron": lambda: iron("worn_iron", "6d7271", "888e8c"), "chandelier_metal": lambda: iron("chandelier_metal", "858f97", "a9b3ba"),
    "lighthouse_beacon_block_top": lambda: iron("lighthouse_top", "574725", "85703f"), "verdigris_greenhouse_frame": frame_iron,
}

# Drawn here but written by the generators of the outpost.
ELSEWHERE = ("worn_iron", "cracked_glacial_wall_0", "cracked_glacial_wall_1", "cracked_glacial_wall_2")

# Settled by eye and not to be touched: the portal, the crystals, the baubles, and everything seen through.
LEAVE = ("aurora_portal", "solstice_crystal", "ornament_glass", "prism_", "_glass", "glowstone", "note_chime", "aurora_star", "flame", "string_lights", "stained_light", "lantern", "_still", "_flow", "mourner_void",
         "star_chart_lines", "ice_cage", "creeping_frost", "seal_ice", "ice_bound", "cursed_permafrost", "spire_anchor", "relic_")
# Pieces of a larger picture: their edges belong to the neighbour and not to themselves.
PIECES = ("storybook_page", "star_chart_tile", "giant_toy", "bed_", "tapestry", "banner")
DOWN = ("log", "bark", "pillar", "stem", "cone", "kelp", "cylinder", "pipe", "robe", "bell", "candy_stick", "sheet", "coral_pillar")


BRIGHT = ("shard", "crystal", "star", "compass", "coral", "aurora", "spawn_egg", "music_disc", "pearl", "bellflower")
# Loved the way they are, down to the pixel: they keep the grain they were always written with.
LOVED = ("candy_cane_pickaxe", "candy_cane_battleaxe", "cotton_candy", "rainbow_nectar", "porcelain_angel", "ornament")
# Drawn without a darker edge: they get one here. Whatever is painted with its own does not belong in this list.
RIMLESS = ("festive_fair_token", "empty_mug", "hot_cocoa_mug", "roast_goose", "_lollipop", "thermal_knit_yarn", "enchanted_beeswax", "festive_scarf", "gilded_relic")
GRAY = np.array([0.3, 0.59, 0.11])


def calm(img: Image.Image, name: str, loud: float = 0.52) -> Image.Image:
    """For things in the hand and on the body: the loudest colors come down a little, and tones that can hardly be told apart become one, for the game paints an icon with
    about ten. No grain: a drawing that has its few tones and its rim already comes out as it went in."""
    if "spawn_egg" in name:
        return img
    a = np.asarray(img.convert("RGBA")).astype(float)
    if not any(part in name for part in BRIGHT):                                    # what is meant to gleam stays as loud as it is
        rgb = a[..., :3]
        chroma = (rgb.max(-1) - rgb.min(-1)) / 255
        less = np.where(chroma > loud, (loud + (chroma - loud) * 0.35) / np.maximum(chroma, 1e-6), 1)[..., None]
        grey = (rgb @ GRAY)[..., None]
        a = np.dstack([np.clip(np.round(grey + (rgb - grey) * less), 0, 255), a[..., 3]])
    img = Image.fromarray(a.astype(np.uint8), "RGBA").copy()
    if any(part in name for part in LOVED):
        return soften(img, name, 3.4, 0.10, wrap=False)
    if any(part in name for part in RIMLESS):
        img = rim(img)
    return fewer(img, 12 if img.width <= N else 16)


def rim(img: Image.Image, light: float = 0.80, dark: float = 0.56) -> Image.Image:
    """A darker edge of its own color round a drawing that has none, darkest below and on the right. Pixels that are dark beside what lies behind them stay as they are, and
    so does everything thinner than four pixels: sticks, fringes, steam."""
    a = np.asarray(img.convert("RGBA")).astype(float)
    high, wide = a.shape[:2]
    solid = np.pad(a[..., 3] > 128, 4)
    body = np.zeros_like(solid)
    for y in range(high + 5):
        for x in range(wide + 5):
            if solid[y:y + 4, x:x + 4].all():
                body[y:y + 4, x:x + 4] = True
    out = a.copy()
    for y, x in zip(*np.nonzero(body[4:-4, 4:-4])):
        bare = [(p, q) for p, q in ((1, 0), (0, 1), (-1, 0), (0, -1)) if not solid[y + 4 + q, x + 4 + p]]
        behind = [a[y - q, x - p, :3] @ GRAY for p, q in bare if body[y + 4 - q, x + 4 - p]]
        if behind:
            much, have = dark if {(1, 0), (0, 1)} & set(bare) else light, a[y, x, :3] @ GRAY
            want = max(have * much, min(have, max(behind) * much))
            out[y, x, :3] = np.clip(a[y, x, :3] * want / max(have, 1) * np.array([1.0, 0.97, 1.02]) if want < have else a[y, x, :3], 0, 255)
    return Image.fromarray(np.round(out).astype(np.uint8), "RGBA").copy()


def fewer(img: Image.Image, most: int, near: float = 2.6, far: float = 13.0) -> Image.Image:
    """Joins the tones that lie closest together, the rarest first, until no two are nearer than `near` and at most `most` are left. A color that stands apart by more than
    `far` is a feature, however small, and stays, even if that makes it one or two too many."""
    a = np.asarray(img.convert("RGBA")).copy()
    solid = a[..., 3] > 0
    tones, which, count = np.unique(a[solid], axis=0, return_inverse=True, return_counts=True)
    mean, count, which = tones.astype(float), count.astype(float), which.reshape(-1)
    while len(mean) > 1:
        eye = mean[:, :3] * np.array([0.55, 0.77, 0.33])
        apart = np.sqrt(((eye[:, None] - eye[None]) ** 2).sum(-1))
        cost = apart ** 2 * count[:, None] * count[None] / (count[:, None] + count[None])
        cost[(apart > (far if len(mean) > most else near)) | (mean[:, None, 3] != mean[None, :, 3]) | np.eye(len(mean), dtype=bool)] = np.inf
        i, j = sorted(np.unravel_index(np.argmin(cost), cost.shape))
        if not np.isfinite(cost[i, j]):
            break
        mean[i] = (mean[i] * count[i] + mean[j] * count[j]) / (count[i] + count[j])
        count[i] += count[j]
        which = np.where(which == j, i, which) - (which > j)
        mean, count = np.delete(mean, j, 0), np.delete(count, j)
    a[solid] = np.round(mean[which])
    return Image.fromarray(a, "RGBA").copy()


def finish(img: Image.Image, name: str) -> Image.Image:
    if name in PAINT:
        return PAINT[name]()
    if name == "porcelain_angel" or any(part in name for part in LEAVE) or img.width not in (16, 32, 48) or img.width != img.height:
        return img
    plant = (np.asarray(img.convert("RGBA"))[..., 3] < 250).mean() > 0.02
    seed = re.sub(r"_\d+$", "", name)
    run = "v" if plant or any(p in name for p in DOWN) else "h"
    if plant:
        return soften(img, seed, 3.4, 0.14, run, wrap=False)
    return soften(img, seed, 3.0, 0.16, run, wrap=not any(p in name for p in PIECES))

