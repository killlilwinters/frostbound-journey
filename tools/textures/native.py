"""Blocks painted the way the game paints its own: rock made of clumps and not of stripes, lights that lie where chance put them, nothing in the middle of the tile
and nothing in the same place twice. Whatever a wide field is made of carries no mark one could count; what is rare lies only in one of its variants.
Every one of these was laid out as a field beside the game's nearest relative before it was taken.
"""
from __future__ import annotations

import colorsys
import math

import numpy as np
from PIL import Image

from soft import N, _rng, courses, hx, noise, overgrow, pal, plate, ramp, slopes, spread, tones


def clear() -> Image.Image:
    return Image.new("RGBA", (N, N))


def blend(a, b, t: float):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3)) + (a[3] if len(a) > 3 else 255,)


def even(v: np.ndarray) -> np.ndarray:
    """The same picture with its values spread evenly from 0 to 1."""
    return np.argsort(np.argsort(v, axis=None)).reshape(v.shape) / (v.size - 1)


def rows(img: Image.Image, art: str, colours: dict, t: float = 1.0) -> Image.Image:
    """Pixels written down one by one; a dot leaves what is there."""
    px = img.load()
    for y, row in enumerate(art.split()):
        for x, ch in enumerate(row):
            if ch != "." and ch in colours:
                c = colours[ch]
                px[x, y] = c if t == 1 or not px[x, y][3] else blend(px[x, y], c, t)
    return img


def rock(name: str, colours: list, angle: float = 20, rough: float = 0.5) -> Image.Image:
    """Stone: clumps of two to five pixels that lean along the bed, in close tones, and no line that runs on."""
    v = even(slopes(name, angle, 4.4, 1.5, 0.2, 0.8) * (1 - rough) + (noise(name, "h") + 1) / 2 * rough)
    return spread(v, colours)


def wander(name: str, start: list, long: int, lean=(1, -1), broken: float = 0.2) -> list:
    """Veins: each starts somewhere, strays as it goes, breaks off here and there and dies before it meets itself."""
    rng, out = _rng(name + ".vein"), []
    for x, y in start:
        path = []
        for _ in range(int(long * rng.uniform(0.7, 1.3))):
            if rng.random() > broken:
                path.append((x % N, y % N))
            step = rng.random()
            if step < 0.45:
                x += lean[0]
            elif step < 0.8:
                y += lean[1]
            else:
                x, y = x + lean[0], y + lean[1]
        out.append(path)
    return out


# --------------------------------------------------------------------------- liquids
LIQUIDS = {
    "hot_cocoa": ("63391f 6e4326 7a4e2f 875a39 996c49 b28662 cba681", 255), "cauldron_spring": ("327650 3a8158 458d60 53996a 6aa973 88bd7f aed193", 255),
    "thermal_spring": ("45a9ad 52b5b7 60c0c0 72cbc9 8cd8d4 b0e6e2 d8f4f1", 200),
    "liquid_chocolate": ("54301f 5b3624 633d2a 6b4532 78513d 8a624d a37b66", 255), "liquid_caramel": ("c97c27 d0852e d78e37 df9942 e7a854 eebb70 f5d197", 255),
    "white_chocolate": ("dac9a8 e0d0b1 e6d8bc ebdfc7 f0e6d2 f5eedf fbf6ea", 255), "berry_syrup": ("bb4272 c44c7d cd5a89 d66a96 df80a6 e99cba f3bdd1", 205),
    "pink_lemonade": ("d68d9d dd99a7 e3a6b1 e9b4bc efc5ca f5d8da fcecea", 165), "peppermint_spring_water": ("47b09c 53baa7 61c4b1 72cebc 8ad9c9 a9e5d8 d0f2ea", 175),
}
# How strong the light and dark of the game's lava is, by how often it changes across a block (1 = once, 8 = every other pixel).
KNOTS = np.array([0, 0.30, 0.62, 0.75, 0.56, 0.32, 0.20, 0.10, 0.05])


def molten(name: str, colours: list, alpha: int = 255, size: int = 32, frames: int = 32) -> tuple[Image.Image, Image.Image]:
    """A liquid as the game makes lava: dark ground, soft knots of light four or five pixels apart, and small bright crests on few of them. What stands and what
    flows are the same picture: as light, as lively, with knots of the same size; the one stirs on the spot and the other slides down a pixel a frame. So a pool
    and the stream that feeds it run into each other. Joins itself on all sides and in time."""
    # eight steps between each two colours: the light swells and does not jump
    key = np.array([c[:3] for c in colours], float)
    at = np.linspace(0, len(key) - 1, (len(key) - 1) * 3 + 1)
    pal_ = np.stack([np.interp(at, np.arange(len(key)), key[:, i]) for i in range(3)], -1)

    def stir(size: int, down: bool, cast: int) -> np.ndarray:
        rng = _rng(name + (".flow" if down else ".still") + str(cast))
        waves, m = np.zeros((frames, size, size), complex), size // 16
        t = np.arange(frames) / frames
        for kx in range(-8 * m, 8 * m + 1):
            for ky in range(0, 8 * m + 1):
                r = np.hypot(kx, ky) / m
                if (ky == 0 and kx <= 0) or r > 7.5 or r < 0.9:
                    continue
                a = np.interp(r, np.arange(9), KNOTS) * rng.uniform(0.7, 1.3) / m
                turn = int(rng.choice((-2, -1, -1, 0, 1, 1, 2)))
                slide = ky * frames / size if down else 0
                waves[:, ky % size, kx % size] += a * np.exp(2j * np.pi * ((turn - slide) * t + rng.random()))
        return even(np.fft.ifft2(waves).real)

    def film(size: int, down: bool) -> Image.Image:
        def mark(v: np.ndarray) -> float:
            """How much its crests crowd in one corner of the tile: what one would count in a pool of it."""
            crest = np.clip(v[::4] - 0.88, 0, None)
            crowd = sum(np.roll(crest, (a, b), (1, 2)) for a in range(4) for b in range(4))
            return float((crowd.max((1, 2)) / crest.sum((1, 2))).mean())
        v = min((stir(size, down, cast) for cast in range(3 if down else 12)), key=mark)
        # most of the face is ground, and only its last twentieth is as bright as the crest
        level = np.interp(v, [0, 0.12, 0.35, 0.60, 0.80, 0.92, 0.975, 1], [0, 0.07, 0.19, 0.33, 0.50, 0.68, 0.86, 1])
        i = np.round(level * (len(pal_) - 1)).astype(int)
        rgb = np.round(pal_[i]).astype(np.uint8)
        sheet = np.dstack([rgb.reshape(frames * size, size, 3), np.full((frames * size, size), alpha, np.uint8)])
        return Image.fromarray(sheet, "RGBA").copy()
    return film(16, False), film(size, True)


# --------------------------------------------------------------------------- the sweets lands
def gingerbread(k: int) -> Image.Image:
    """Baked ground: brown and dry, with short cracks where it rose. The first cut is plain; crumbs lie in one of the four."""
    img = rock("gingerbread_stone", pal("6f4a33 7a5138 86593d 926342 9c6b49"), 15, 0.45)
    px = img.load()
    for path in wander(f"gingerbread_{k}", [[(3, 6), (11, 13)], [(8, 3)], [(1, 12), (10, 7)], [(13, 9)]][k], 6, (1, 1 if k % 2 else -1), 0.1):
        for x, y in path:
            px[x, y] = hx("5f3f2c")
            if px[x, (y - 1) % N][0] < 0x92:
                px[x, (y - 1) % N] = hx("936344")
    if k == 2:
        px[12, 3], px[5, 9] = hx("b28a62"), hx("a87f59")
    return img


def peppermint(lean: float = 40, share: float = 0.34) -> Image.Image:
    """Pale rock with candy grown through it, as the colours lie in granite: small slanting flecks, red at heart and pink around, and none that runs on into a stripe."""
    img = rock("peppermint_stone", pal("cfc4bd d9cfc8 e1d8d1 e9e1db efe9e4"), 35, 0.45)
    v = even(slopes("peppermint.fleck", lean, 5.2, 1.5, 0.14, 0.85) + 0.10 * noise("peppermint.edge", "d"))
    px, n = img.load(), noise("peppermint.fade", "d")
    for y in range(N):
        for x in range(N):
            deep = (v[y, x] - 1 + share) / share
            if deep > 0:
                c, t = next((c, t) for low, c, t in ((0.72, "a94e59", 0.80), (0.42, "c07a80", 0.72), (0.0, "d8a6a6", 0.62)) if deep >= low)
                px[x, y] = blend(px[x, y], hx(c), t + 0.08 * n[y, x])
    return img


def white_icing() -> Image.Image:
    """Icing as a knife leaves it: broad soft swells, and a stroke or two with a shadow under its lip."""
    img = spread(slopes("white_icing_block", 14, 7.5, 1.7, 0.06, 0.75), pal("e9edf4 eff2f8 f4f6fb f8fafd fcfdfe"), [0.14, 0.26, 0.30, 0.20, 0.10])
    px = img.load()
    for x0, y0, long in ((2, 4, 7), (9, 11, 6)):
        for i in range(long):
            x, y = (x0 + i) % N, (y0 - (i + 1) // 4) % N
            px[x, y] = hx("fdfeff") if 0 < i < long - 1 else hx("f6f8fc")
            px[x, (y + 1) % N] = hx("e6ebf3") if 0 < i < long - 2 else hx("ecf0f6")
    return img


def almond() -> Image.Image:
    """Biscuit-coloured rock with a few slivers of almond in it, hardly lighter than the rock itself."""
    img = rock("toasted_almond_rock", pal("b2905f bb9a6b c4a477 cdae83 d5b88f"), 8, 0.5)
    return rows(img, """
        ................
        ..ab............
        .aab........b...
        ...........aab..
        ...........ab...
        .....b..........
        ................
        ................
        ...........b....
        .aa.......aab...
        aab........b....
        ................
        .......a........
        ......aab.......
        .......b......a.
        ...............b
    """, {"a": hx("dfc99f"), "b": hx("a5804f")}, 0.75)


def truffle_ore(ground: Image.Image) -> Image.Image:
    """Leaf gold in fudge: six ragged flakes, no two alike, each with its lit side up."""
    return rows(ground.copy(), """
        ................
        ....2...........
        ..1234......13..
        ..344......2344.
        ...5........45..
        ................
        .......23.......
        13....1344......
        345....455....2.
        .5...........134
        ..............45
        ....12..........
        ...2344..1......
        ....45..234.....
        .........45.....
        ................
    """, {"1": hx("f2d98a"), "2": hx("e2b955"), "3": hx("cf9c3e"), "4": hx("a8742d"), "5": hx("4a2c1c")})


def star_blossom(base: Image.Image, glow: bool) -> Image.Image:
    """Two ragged blossoms in dark spruce. No arms and no cross: petals as flowering azalea has them."""
    return rows(clear() if glow else base, """
        ................
        ................
        ...bc...........
        ..bdcb..........
        ...ca...........
        ....b...........
        ................
        ...........b....
        ..........cdb...
        ..........bca...
        ................
        .b..............
        .ac.............
        ................
        ................
        ................
    """, {"a": hx("c99a45"), "b": hx("e0bb68"), "c": hx("efd593"), "d": hx("fdf0c8")})


def lit_spruce(base: Image.Image, lights: list, k: int, baubles: bool) -> Image.Image:
    """Small lights or baubles that hang among the needles, each with the shade it throws: four or five on two of the cuts, two on the third."""
    img = base.copy()
    px = img.load()
    for i, (x, y) in enumerate((((3, 5), (11, 3), (8, 12), (14, 9)), ((13, 12), (5, 10), (6, 2), (12, 5), (1, 14)), ((10, 8), (3, 13)))[k]):
        c = hx(lights[(i + k) % len(lights)])
        px[x, y] = blend(c, hx("fff4dc"), 0.30 if baubles else 0.45)
        if baubles or i % 2 == 0:
            px[(x + 1) % N, y] = c
        px[x, (y + 1) % N] = blend(c, hx("14261b"), 0.35 if baubles else 0.62)
        if baubles:
            px[(x + 1) % N, (y + 1) % N] = blend(c, hx("14261b"), 0.55)
    return img


def cushion(name: str, colours: list) -> Image.Image:
    """Marshmallow: soft hollows, and a breath of shade along its foot only, so that a wall of it shows no posts."""
    y, x = np.mgrid[0:N, 0:N]
    rim = np.minimum.reduce([x, y, 15 - x, 15 - y])
    v = slopes(name, 20, 6.5, 1.4, 0.08, 0.9) * 0.8 + 0.2 * np.clip(rim / 2, 0, 1) - 0.16 * (y == 15) - 0.05 * (y == 14)
    return spread(even(v), colours, [0.10, 0.17, 0.27, 0.28, 0.18])


def log_top() -> Image.Image:
    """The end of a peppermint trunk: bark whose stripes go round the corner, and rings that no compass drew."""
    v = noise("peppermint_log_top", "d")
    img, wood = clear(), pal("d9b9bc e4cccc edddda f3e8e4")
    px = img.load()
    for y in range(N):
        for x in range(N):
            d = max(abs(x - 7.5), abs(y - 7.5)) + (0.7 if abs(abs(x - 7.5) - abs(y - 7.5)) < 1 and v[y, x] > -0.2 else 0) * -1
            ring = (0.6, 2.2, 1.0, 2.6, 0.8, 2.3, 1.4)[int(np.clip(d, 0, 6))] + v[y, x] * 0.7
            px[x, y] = wood[int(np.clip(round(ring), 0, 3))]
    way = [(i, 0) for i in range(N)] + [(15, i) for i in range(1, N)] + [(i, 15) for i in range(14, -1, -1)] + [(0, i) for i in range(14, 0, -1)]
    for i, (x, y) in enumerate(way):
        red = i % 7 < 4 if i % 14 < 7 else i % 7 < 3
        px[x, y] = blend(hx("a5434c") if red else hx("cfc0ba"), hx("8a3a42") if red else hx("b9a8a3"), 0.5 + 0.5 * v[y, x])
    return img


def toy_face(boards: Image.Image, frame, letter, paint) -> Image.Image:
    """Big painted letters. The paint is whole; only at the corners and along the frame is it knocked off, in chips and not in dust."""
    size = boards.width
    rng = _rng("toy." + str(paint))
    chip = np.zeros((size, size), bool)
    for _ in range(26):
        a, b = (int(v) for v in rng.integers(0, size, 2))
        near = min(a, b, size - 1 - a, size - 1 - b)
        if near > 7 and rng.random() < 0.75:
            continue
        for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1), (2, 0))[: int(rng.integers(3, 6))]:
            if a + dx < size and b + dy < size:
                chip[b + dy, a + dx] = True
    v, px = noise("toy" + str(paint), "h", (size, size)), boards.load()
    painted = lambda x, y: 0 <= x < size and 0 <= y < size and (frame(x, y) or letter(x, y))  # noqa: E731
    for y in range(size):
        for x in range(size):
            if painted(x, y) and not chip[y, x]:
                f = 1 + 0.05 * v[y, x]
                if not painted(x, y + 1) or not painted(x + 1, y):
                    f *= 0.80
                elif not painted(x, y - 1) or not painted(x - 1, y):
                    f *= 1.10
                if y % 4 == 3:
                    f *= 0.90                                                    # the seam between two boards shows through
                px[x, y] = tuple(min(255, round(c * f)) for c in paint[:3]) + (255,)
    return boards


# --------------------------------------------------------------------------- lights
def nodules(name: str, count: int = 19) -> tuple[np.ndarray, np.ndarray]:
    """Glowstone's own build: many small knobs that crowd each other. Gives how far a pixel lies inside its knob (0 = in the seam) and how bright that knob is."""
    rng = _rng(name + ".knobs")
    seeds: list = []
    for _ in range(4000):
        a, b = rng.uniform(0, N, 2)
        if all(np.hypot((a - p + 8) % N - 8, (b - q + 8) % N - 8) > 3.0 for p, q, _, _ in seeds):
            seeds.append((a, b, rng.uniform(-0.55, 0.55), rng.random()))
        if len(seeds) == count:
            break
    y, x = np.mgrid[0:N, 0:N] + 0.5
    d = np.stack([np.hypot((x - p + 8) % N - 8, ((y - q + 8) % N - 8)) - r for p, q, r, _ in seeds])
    first = d.argmin(0)
    two = np.sort(d, 0)
    lit = np.array([s[3] for s in seeds])[first]
    p, q = np.array([s[0] for s in seeds])[first], np.array([s[1] for s in seeds])[first]
    up = -(((x - p + 8) % N - 8) + ((y - q + 8) % N - 8)) * 0.10                                       # each knob catches the light on its upper left
    return two[1] - two[0] + up, lit


def glowstone(name: str, colours) -> Image.Image:
    """`colours` are six tones from the seam to the heart, or a function that gives them for a place."""
    deep, lit = nodules("frost_glowstone")
    v = even(deep + lit * 1.5 + 0.22 * noise("frost_glowstone.grain", "n"))
    i = np.searchsorted(np.cumsum([0.19, 0.21, 0.21, 0.17, 0.13, 0.09]), np.clip(v, 0, 1 - 1e-9), side="right").clip(0, 5)
    img = clear()
    px = img.load()
    for y in range(N):
        for x in range(N):
            px[x, y] = (colours(x, y) if callable(colours) else colours)[i[y, x]]
    return img


GLOW = {
    "amber": "5e3b1c 8a5a28 b98138 dfaa58 f4d294 fff0d0", "cyan": "23505f 32768a 4aa0b2 76c8d2 b0e6e6 e4f8f4", "magenta": "56295a 823f84 ae5ea8 d288ca eab6e2 fae4f2",
    "pearl": "6c6478 8d8598 afa8b8 cec8d4 e6e2e8 f8f6f8", "violet": "382c66 554798 7867bc 9f8eda c7baf0 ebe4fb", "emerald": "24543a 347c50 4ea26a 7cc690 b4e6b8 e6f7de",
    "ruby": "5a2428 8a3438 b64c4c da7871 f2b2a6 fde2d8", "cryo": "355f76 4a849a 6aaabc 94cdd8 c2e8ec ebf9fa",
}


def six(c) -> list:
    """The six tones of a glowstone from the one colour of its light."""
    dark, light = tuple(round(v * 0.36) for v in c[:3]) + (255,), hx("fffaf0")
    return [dark, blend(dark, c, 0.38), blend(dark, c, 0.78), blend(c, light, 0.16), blend(c, light, 0.52), blend(c, light, 0.82)]


def beacon(frames: int = 24) -> list:
    """The great lens: facets of ground glass in a thin rim, and a light that passes behind them. No figure in it."""
    facet, grain = slopes("beacon", 45, 3.8, 1.1, 0.15, 0.9), noise("beacon", "n")
    y, x = np.mgrid[0:N, 0:N]
    ring, rim = np.hypot(x - 7.5, y - 7.5), np.minimum.reduce([x, y, 15 - x, 15 - y])
    out = []
    for f in range(frames):
        at = 7.5 + 11 * np.sin(f / frames * 2 * np.pi)
        glow = 1.25 * np.exp(-((x - at) / 5.0) ** 2)
        v = 3.1 - ring * 0.17 + (facet - 0.5) * 1.2 + 0.2 * grain - 0.4 * (np.abs(ring % 3.2 - 1.6) < 0.45) + glow
        v = np.where(rim == 0, 0.35 + 0.4 * grain + 0.3 * glow, np.where(rim == 1, v - 0.5, v))
        out.append(tones(np.clip(v / 4, 0, 1), pal("a87b36 cf9c48 e6bd68 f4da9a fcf0cc")))
    return out


def lantern(frame, glow, core) -> Image.Image:
    """The sheet of a lantern as the game lays it out: beaten metal, and a flame that is orange at its rim and white only at its foot."""
    img = clear()
    m = [blend(frame, hx("0c0d14"), 0.62), blend(frame, hx("14151c"), 0.42), blend(frame, hx("14151c"), 0.18), frame, blend(frame, hx("fff6e0"), 0.24)]
    r, g, b = (v / 255 for v in glow[:3])
    h, l, s = colorsys.rgb_to_hls(r, g, b)
    warm = colorsys.hls_to_rgb((h - (0.035 if h < 0.2 else -0.03)) % 1, l * 0.62, min(1, s * 0.95))
    f = [tuple(round(v * 255) for v in warm) + (255,), blend(tuple(round(v * 255) for v in warm) + (255,), glow, 0.55), glow, blend(glow, core, 0.6), core]
    key = {"0": m[0], "1": m[1], "2": m[2], "3": m[3], "4": m[4], "a": f[0], "b": f[1], "c": f[2], "d": f[3], "e": f[4]}
    return rows(img, """
        .3432......232..
        .1221......2.1..
        343321.....1.2..
        3abba1.....121..
        2bccb1..........
        3bcdb0..........
        2cdec1.....2.1..
        3bedb0.....121..
        121100..........
        223221..........
        233322.....121..
        233321.....2.1..
        223321..........
        223221..........
        121110..........
        ................
    """, key)


def lantern_icon(frame, glow, core) -> Image.Image:
    """The same lantern in the hand: a ring to hang it by, a cap, the flame behind glass, and an edge of its own dark metal."""
    img = clear()
    sheet = lantern(frame, glow, core).load()
    key = {"0": sheet[5, 8], "1": sheet[4, 8], "2": sheet[0, 9], "3": sheet[1, 9], "4": sheet[2, 0],
           "a": sheet[1, 3], "b": sheet[2, 3], "c": sheet[2, 4], "d": sheet[3, 5], "e": sheet[3, 6]}
    return rows(img, """
        ................
        .......11.......
        ......2..0......
        ......1..0......
        .......21.......
        ......3420......
        .....234210.....
        ....23343210....
        ....2abbba10....
        ....3bccdb10....
        ....2bcddc00....
        ....3cdeec10....
        ....2bdedb00....
        ....23222100....
        .....110000.....
        ................
    """, key)


# --------------------------------------------------------------------------- halls and castles
def runic(k: int) -> Image.Image:
    """Dressed deepslate; into every other stone a sign of frost is cut, thin and off the middle, and only its deepest strokes still hold a little light."""
    img, _ = courses("runic_deepslate", pal("3c3c42 45454b 4d4d54 56565d 5f5f66"), pal("2a2a2f 303035"), [(0, 16, [15])], rough=1.0, bevel=0.75)
    px = img.load()
    sign = ("""
        ................
        ................
        ........c.......
        ......c.l.c.....
        .......c.c......
        .....c.....c....
        ....cl.....lc...
        .....c.....c....
        .......c.c......
        ......c.l.c.....
        ........c.......
        ................
    """, """
        ................
        ................
        ................
        .......c........
        ......c.c.......
        .....c.l.c......
        .......c........
        ......c.c.......
        .....c.l.c......
        .......c........
        .......l........
        .......c........
        .......c........
    """, """
        ................
        ................
        ................
        ..........d.....
        .........dd.....
        ........dd......
        ................
        ......d.........
        .....dd.........
        ................
        ................
        ................
        ..........ddd...
    """, """
        ................
        ................
        ....d...........
        ....dd..........
        .....d..........
        .....dd.........
        ......d.........
        ................
        ................
        .........dd.....
        ..........dd....
    """)
    cuts = {(x, y): ch for y, row in enumerate(sign[k].split()) for x, ch in enumerate(row) if ch != "."}
    for (x, y), ch in cuts.items():                                                                        # the wall of the cut that lies in shade
        if ch != "d" and (x + 1, y + 1) not in cuts:
            px[x + 1, y + 1] = blend(px[x + 1, y + 1], hx("26272c"), 0.55)
    for (x, y), ch in cuts.items():
        px[x, y] = {"c": hx("4f8590"), "l": hx("8ac6c9"), "d": hx("3b3b41")}[ch]
    return img


def gilded_tile(k: int) -> Image.Image:
    """A floor of old gold with night sky let into it. The corners of the inlay touch, so a floor of it is a lattice and not a row of badges."""
    img = rock("gilded_constellation", pal("a07f3c b08c44 bd9950 c8a55c d3b169"), 30, 0.5)
    px, v = img.load(), noise("gilded_night", "d")
    for y in range(N):
        for x in range(N):
            d = abs(x - 7.5) + abs(y - 7.5)
            if d < 8:
                px[x, y] = pal("2a3158 2f3660 343c68 3a4270")[int(np.clip(round((v[y, x] + 1) * 1.5), 0, 3))]
            if 7 <= d < 8 or 8 <= d < 9:
                px[x, y] = hx("7a5f2d") if d >= 8 else hx("272d50") if x + y < 15 else hx("424b7a")
    art = ("""
        .......2........
        .......1........
        ......121.......
        ....2123212.....
        ......121.......
        .......1........
        .......2........
    """, """
        ................
        ......122.......
        .....12.........
        .....22.........
        .....22......1..
        .....122.12.....
        ......1222......
    """, """
        .......1........
        ................
        ....2......1....
        ........2.......
        .....1..........
        ..........2.....
        .......1........
    """, """
        ................
        ................
        ................
        ........1.......
        ................
        .....1..........
        ................
    """)[k]
    return rows(img, "................ " * 4 + art, {"1": hx("a08a58"), "2": hx("cdb877"), "3": hx("e8dcae")})


def gilded_bricks(first: bool) -> Image.Image:
    """Chocolate bricks that once were gilded: what is left of the leaf clings to a corner here and an edge there."""
    img, index = courses("tempered_chocolate_bricks", ramp(hx("442a1e"), hx("6a4634"), 6, 0.03), pal("33201a 3a251c"), [(0, 8, [7, 15]), (8, 8, [3, 11])], rough=0.7, bevel=0.7)
    px, v = img.load(), noise("gilt" + str(first), "d")
    art = ("""
        ................
        ...33...........
        ..34432.........
        ...332..........
        .........2......
        ........343.....
        .........32.....
        ................
        ................
        ............332.
        ............3443
        3............23.
        2....2..........
        ....343.........
        .....2..........
        ................
    """ if first else """
        ................
        ................
        .........332....
        ........34443...
        .........233....
        ................
        .32.............
        ................
        ................
        ....23..........
        .....3432.......
        ......332.......
        ...............2
        .............343
        ..............2.
        ................
    """)
    for y, row in enumerate(art.split()):
        for x, ch in enumerate(row):
            if ch != "." and index[y, x] >= 0:
                px[x, y] = pal("8d6a2f a8803a c49a4c d8b568")[int(np.clip(int(ch) - 1 + (v[y, x] > 0.6) - (v[y, x] < -0.6), 0, 3))]
    return img


def stained(panes: list) -> Image.Image:
    """Large panes in soft lead: one in the middle and one shared by four neighbours. As clear as the game's own stained glass."""
    img, lead = clear(), pal("4a4552 544e5c")
    px, v = img.load(), noise("stained_lead", "d")
    for y in range(N):
        for x in range(N):
            a, b = (x + y) % 16, (x - y) % 16
            if a == 7 or b == 8:
                px[x, y] = lead[int(v[y, x] > 0.2)][:3] + (225,)
                continue
            inner = abs(x - 7.5) + abs(y - 7.5) < 8
            c = panes[0] if inner else panes[1]
            up, down = inner and a in (8, 9), inner and a in (5, 6)
            glint = (b in (3, 4) and 9 <= a <= 13) if inner else (b in (11, 12) and 1 <= a <= 4)
            px[x, y] = blend(c, hx("ffffff"), 0.42 if glint else 0.16 if up else 0)[:3] + (150 if glint else 128 if up or down else 108,)
    return img


def window_light(tint, name: str) -> Image.Image:
    """Snow that a window colours: it stays snow, and the light lies on it in two or three soft pools with no edge."""
    snow = np.asarray(spread(slopes("stained_light", 20, 5.6, 1.4, 0.12, 0.8), pal("eef2f6 f4f7f9 f9fbfc fdfefe"), [0.16, 0.34, 0.34, 0.16])).astype(float)
    pool = slopes("pool." + name, 20, 6.4, 0.7, 0.10, 1.5)
    t = np.select([pool < 0.30, pool < 0.62, pool < 0.88], [0.11, 0.16, 0.21], 0.26)[..., None]
    snow[..., :3] = snow[..., :3] * (1 - t) + np.array(tint[:3], float) * t
    return Image.fromarray(np.round(snow).astype(np.uint8), "RGBA").copy()


def star_block() -> Image.Image:
    """A block of the northern lights, cut like the game's gem blocks: a lit rim, slanting facets, and in them the colours of mother-of-pearl."""
    base = np.asarray(plate("aurora_star_block", pal("8aa9c0 a9cbd3 bcdcdc cee8e2 dff2ea f2fcf8"), True, 45, 5.0)).astype(float)
    hue = slopes("aurora_star.hue", 45, 7.5, 2.0, 0.05, 0.8)
    tint = np.array([c[:3] for c in pal("a9e2cf b2dcea bdc6ee d6bfe6 ecc6da")], float)[np.clip((hue * 5).astype(int), 0, 4)]
    y, x = np.mgrid[0:N, 0:N]
    inside = ((x > 0) & (y > 0) & (x < 15) & (y < 15))[..., None]
    out = base.copy()
    lum = (base[..., :3] @ np.array([0.3, 0.59, 0.11]))[..., None] / 214
    out[..., :3] = np.where(inside, base[..., :3] * 0.35 + np.clip(tint * lum, 0, 255) * 0.65, base[..., :3])
    return Image.fromarray(np.clip(np.round(out), 0, 255).astype(np.uint8), "RGBA").copy()


def gift(base, ribbon) -> dict:
    """A parcel: paper with a fold in it, a ribbon of cloth that catches the light in runs, and on the lid a bow one could pull open."""
    p = [blend(base, hx("140a10"), 0.30), blend(base, hx("140a10"), 0.16), blend(base, hx("140a10"), 0.07), base, blend(base, hx("fff0dc"), 0.07)]
    r = [blend(ribbon, hx("1a0c10"), 0.46), blend(ribbon, hx("1a0c10"), 0.24), ribbon, blend(ribbon, hx("fffaf0"), 0.24), blend(ribbon, hx("fffaf0"), 0.46)]
    v, w = noise(f"paper{base}", "h"), noise(f"cloth{ribbon}", "v")

    def paper(foot: bool) -> Image.Image:
        s = slopes(f"paper{base}", 65, 7.0, 2.2, 0.08, 0.8)
        img = spread(even(s + 0.3 * v), p, [0.02, 0.15, 0.40, 0.36, 0.07])
        px = img.load()
        if foot:
            for x in range(N):
                px[x, 15], px[x, 14] = p[0 if v[15, x] < 0.3 else 1], p[1] if v[14, x] < 0.1 else px[x, 14]
        return img

    def band(img: Image.Image, across: bool) -> None:
        px = img.load()
        for i in range(N):
            for k, tone in enumerate((1, 3, 2, 1)):
                if tone == 3 and w[i, k + across * 5] < -0.1:
                    tone = 2
                elif tone == 2 and w[i, k + across * 5] > 0.62:
                    tone = 3
                px[(i, 6 + k) if across else (6 + k, i)] = r[tone]
            q = (i, 10) if across else (10, i)                                                             # the shade it throws on the paper
            if not (6 <= i <= 9):
                px[q] = p[0] if w[i, 9] > -0.4 else p[1]
    side = paper(True)
    band(side, False)
    px = side.load()
    for x in range(N):
        if not 6 <= x <= 9:                                                                                # the lid ends here
            px[x, 3], px[x, 4] = p[0], p[1] if v[4, x] < 0.4 else px[x, 4]
    bottom = paper(False)
    band(bottom, False)
    band(bottom, True)
    top = bottom.copy()
    rows(top, """
        ................
        ................
        ..122.....221...
        .134321..13431..
        .1300321.30031..
        .12000342200211.
        ..1210243301210.
        ...12134431210..
        ....1123321100..
        ....1323213100..
        ...13210012310..
        ..1321.0.01231..
        ..121.0...0121..
        ..01.......010..
        ................
        ................
    """, {"0": r[0], "1": r[1], "2": r[2], "3": r[3], "4": r[4]})
    return {"side": side, "top": top, "bottom": bottom}


# --------------------------------------------------------------------------- plants, ice and moss
def moss(k: int) -> Image.Image:
    """Teal moss in small cushions, with two spores that glow in each cut and never in the same place. The tint of the other hues lies in clumps."""
    v = even(slopes("aurora_moss", 60, 3.4, 1.0, 0.3, 0.95) * 0.5 + (noise("aurora_moss", "d") + 1) / 2 * 0.6)
    img = spread(v, pal("29625f 306f6b 377b75 40877f 4d9489"), [0.14, 0.26, 0.30, 0.20, 0.10])
    px = img.load()
    if k:
        clump = slopes(f"aurora_moss_tint_{k}", 20, 6.0, 1.0, 0.25, 0.95)
        for y in range(N):
            for x in range(N):
                if clump[y, x] > 0.72:
                    px[x, y] = blend(px[x, y], hx("5a9660" if k == 1 else "437a9c"), 0.45 if clump[y, x] > 0.84 else 0.25)
    for x, y in (((4, 9), (12, 3)), ((9, 13), (2, 4)), ((13, 11), (7, 6)))[k]:
        px[x, y] = hx("8fd2c4")
        px[(x + 1) % N, y] = hx("5fa99c")
        px[x, (y + 1) % N] = hx("24564f")
    return img


def coral(colours: list, tinge, name: str) -> Image.Image:
    """Coral as the game carves it: soft ridges that wind, and pores between them."""
    v = slopes("frost_coral_" + name, {"cyan": 30, "magenta": 120, "pearl": 70, "violet": 155}[name], 4.4, 0.75, 0.10, 1.3)
    img = spread(v, [blend(colours[0], colours[1], 0.55), colours[1], colours[2], blend(colours[2], colours[3], 0.6), blend(colours[3], colours[4], 0.10)], [0.12, 0.26, 0.34, 0.21, 0.07])
    px, n = img.load(), noise("coral.tinge." + name, "d")
    for y in range(N):
        for x in range(N):
            if n[y, x] > 0.72:
                px[x, y] = blend(px[x, y], tinge, 0.38)
            elif v[y, x] < 0.09:
                px[x, y] = blend(px[x, y], hx("182838"), 0.22)
    return img


def snowed_leaves(leaves: Image.Image) -> Image.Image:
    """Snow caught between the needles in clumps, more of it towards the top, and nowhere a line that a wall of leaves would repeat."""
    px, hold = leaves.load(), slopes("bonsai_snow", 12, 5.0, 1.4, 0.15, 0.9)
    hold = hold - np.mgrid[0:N, 0:N][0] / 15 * 0.42
    edge = np.quantile(hold, 0.80)
    for y in range(N):
        for x in range(N):
            if hold[y, x] > edge and px[x, y][3]:
                px[x, y] = hx("eef4f4") if hold[y, x] > edge + 0.12 else hx("d3dfe0")
    return leaves


def herb_leaves(leaves: Image.Image, blooms: list, name: str) -> Image.Image:
    """A bush in leaf with a few small flower heads; the colour is in the flowers and not all over it."""
    px, rng = leaves.load(), _rng(name + ".bloom")
    spots: list = []
    while len(spots) < 6:
        x, y = (int(v) for v in rng.integers(0, N, 2))
        if all(np.hypot((x - a + 8) % N - 8, (y - b + 8) % N - 8) > 4.6 for a, b in spots) and px[x, y][3]:
            spots.append((x, y))
    for i, (x, y) in enumerate(spots):
        for (dx, dy), c in zip(((0, 0), (1, 0), (0, 1), (-1, 1))[: 4 if i % 3 == 0 else 3 if i % 3 == 1 else 2], (2, 1, 0, 0)):
            px[(x + dx) % N, (y + dy) % N] = blooms[c]
    return leaves


def iced_bark(ice: list) -> Image.Image:
    """Bark first: furrows from top to bottom, blue with cold. Ice only where it ran down and stayed."""
    v = even(slopes("ice_bound_log", 90, 3.6, 3.2, 0.10, 0.5) + 0.20 * noise("ice_bound_log", "v"))
    img = spread(v, pal("364a5c 41576a 4c6478 577186 638097"), [0.16, 0.27, 0.29, 0.19, 0.09])
    px, rng = img.load(), _rng("iced_bark")
    for x, y0, long in ((2, 9, 10), (7, 1, 7), (12, 5, 12)):
        for i in range(long):
            y = (y0 + i) % N
            if rng.random() < 0.88:
                px[x, y] = blend(px[x, y], ice[1 if i == 0 or i == long - 1 else 2], 0.72)
            if 1 < i < long - 2 and rng.random() < 0.45:
                px[(x + 1) % N, y] = blend(px[(x + 1) % N, y], ice[1], 0.5)
    return img


# --------------------------------------------------------------------------- wafers
def wafer(cell: int = 8) -> Image.Image:
    """A wafer has pockets: the ridges stand out and catch the light, the floor lies deeper, dim under the upper left ridge and lit where it rises again."""
    v, w = noise("wafer", "d"), noise("wafer.floor", "h")
    ridge, floor, shade_, lit = pal("c29657 cda263 d8ae70 e0b97e"), pal("a97c44 b1844b b98c52"), pal("8d6434 976d3b"), pal("bd9157 c69a5f")
    img = clear()
    px = img.load()
    wide = 2 if cell == 8 else 1
    for y in range(N):
        for x in range(N):
            a, b = x % cell, y % cell
            n = v[y, x]
            if a < wide or b < wide:
                top = 2.0 + 0.9 * n - (0.9 if wide == 2 and ((a == 1 and b >= wide) or (b == 1 and a >= wide)) else 0)
                px[x, y] = ridge[int(np.clip(round(top), 0, 3))]
            elif a == wide or b == wide:
                px[x, y] = shade_[int(n > 0.1)]
            elif (a == cell - 1 or b == cell - 1) and wide == 2:
                px[x, y] = lit[int(n > 0)]
            else:
                px[x, y] = floor[int(np.clip(round(1 + w[y, x] * 1.2), 0, 2))]
    return img


def wafer_edge() -> Image.Image:
    """Where it is cut: three crisp sheets, brittle and full of holes, and cream between them that does not lie quite even."""
    v, w = noise("wafer_edge", "h"), noise("wafer_edge.cream", "h")
    sheet, cream = pal("a1743e b0834a bd9056 c99e63"), pal("ceb68c d8c29b e0cda9")
    img = clear()
    px = img.load()
    for y in range(N):
        for x in range(N):
            soft = y in (3, 4, 9, 10, 14, 15)
            if soft:
                last = y in (4, 10, 15)
                px[x, y] = cream[int(np.clip(round(1.4 - 0.9 * last + 0.8 * w[y, x]), 0, 2))]
            else:
                first = y in (0, 5, 11)
                px[x, y] = sheet[int(np.clip(round(1.5 + 1.0 * first + 1.3 * v[y, x] - 0.6 * (y in (2, 8, 13))), 0, 3))]
    return img


# --------------------------------------------------------------------------- clockwork
COG = """
................
................
................
.......##.......
....##.##.##....
....########....
.....######.....
...####..####...
...####..####...
.....######.....
....########....
....##.##.##....
.......##.......
................
................
................
""".split()
CLOCKWORK = pal("674b2e 7e5c37 936b42 a67b4d b68b5a c69c6b d6b080")
AGED_CLOCKWORK = pal("5a4a34 6a5a3f 7b6a4b 8c7a57 9b8a65 ab9b77 bbae8c")
VERDIGRIS = pal("4f6a5a 5d7a68 6d8b77 7f9c87 93ad98")


def clockwork(name: str, colours: list, patina: float = 0) -> Image.Image:
    """The plate that a cogwheel is built of, with the relief of a little cogwheel pressed into it, no stronger than the one on the game's chiseled copper."""
    img = spread(slopes(name, 45, 6.0, 2.0, 0.08, 0.7), colours[2:5], [0.3, 0.42, 0.28])
    wheel = np.array([[ch == "#" for ch in row] for row in COG])
    grain = noise(name + ".grain", "d")
    if patina:
        near = np.array([[1.0 if min(x, 15 - x) + min(y, 15 - y) < 5 else 0.2 if not wheel[y, x] else -0.6 for x in range(N)] for y in range(N)])
        img = overgrow(img, name + "_patina", VERDIGRIS, patina, near, keep=0.3)
    px = img.load()

    def tone(x: int, y: int, k: int, t: float = 1.0) -> None:
        px[x, y] = blend(px[x, y], colours[k], t)

    for y in range(N):
        for x in range(N):
            up, left, down, right = wheel[y - 1, x], wheel[y, x - 1], wheel[(y + 1) % N, x], wheel[y, (x + 1) % N]
            if wheel[y, x]:
                k = 5 if not up or not left else 3 if not down or not right else 4
                tone(x, y, 3 if k == 4 and grain[y, x] < -0.5 else k, 0.85)
            elif up or left:
                tone(x, y, 1, 0.75 if up else 0.55)
    for i in range(N):
        tone(i, 15, 0 if grain[15, i] < 0.3 else 1)
        tone(15, i, 0 if grain[i, 15] < 0.3 else 1)
        if i < 15:
            tone(i, 0, 5 if grain[0, i] > -0.5 else 4, 0.9)
            tone(0, i, 5 if grain[i, 0] > -0.2 else 4, 0.9)
    return img
