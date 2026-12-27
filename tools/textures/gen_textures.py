"""Procedural 16x16 pixel-art generator for The Frostbound Journey.

Every texture is drawn from code with a per-name seed, so re-running the script
reproduces the exact same art. Run:

    python -I tools/textures/gen_textures.py

Output goes straight into src/main/resources/assets/frostbound/textures/.
"""
from __future__ import annotations

import colorsys
import json
import math
import os
import random
import sys
from typing import Callable, Iterable

from PIL import Image

import effects
import surfaces
import sweet_items

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "frostbound", "textures")
# The game's own client, as the build downloads it: a few pictures are drawn over its buckets.
VANILLA = os.path.expanduser("~/.gradle/caches/neoformruntime/artifacts/minecraft_26.4.1_client.jar")
N = 16

Color = tuple[int, int, int, int]


# --------------------------------------------------------------------------- helpers
def hx(h: str, a: int = 255) -> Color:
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def shade(c: Color, f: float) -> Color:
    """f < 1 darkens, f > 1 lightens (towards white)."""
    r, g, b, a = c
    if f <= 1:
        return (int(r * f), int(g * f), int(b * f), a)
    t = f - 1
    return (int(r + (255 - r) * t), int(g + (255 - g) * t), int(b + (255 - b) * t), a)


def mix(c1: Color, c2: Color, t: float) -> Color:
    return tuple(int(c1[i] + (c2[i] - c1[i]) * t) for i in range(4))  # type: ignore[return-value]


def new(fill: Color = (0, 0, 0, 0)) -> Image.Image:
    return Image.new("RGBA", (N, N), fill)


def rng_for(name: str) -> random.Random:
    return random.Random(f"frostbound::{name}")


def value_noise(rng: random.Random, cell: int = 4) -> list[list[float]]:
    """Tileable smooth value noise in [0,1]."""
    g = N // cell
    grid = [[rng.random() for _ in range(g)] for _ in range(g)]
    out = [[0.0] * N for _ in range(N)]
    for y in range(N):
        for x in range(N):
            gx, gy = x / cell, y / cell
            x0, y0 = int(gx) % g, int(gy) % g
            x1, y1 = (x0 + 1) % g, (y0 + 1) % g
            tx, ty = gx - int(gx), gy - int(gy)
            tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
            a = grid[y0][x0] + (grid[y0][x1] - grid[y0][x0]) * tx
            b = grid[y1][x0] + (grid[y1][x1] - grid[y1][x0]) * tx
            out[y][x] = a + (b - a) * ty
    return out


def noisy_fill(img: Image.Image, rng: random.Random, palette: list[Color], cell: int = 4,
               jitter: float = 0.35) -> None:
    """Fill with clumpy palette noise (palette ordered dark -> light)."""
    nz = value_noise(rng, cell)
    px = img.load()
    for y in range(N):
        for x in range(N):
            v = nz[y][x] + (rng.random() - 0.5) * jitter
            i = max(0, min(len(palette) - 1, int(v * len(palette))))
            px[x, y] = palette[i]


def strewn(name: str, tones: list[Color], count: int = 46, long: int = 3) -> Image.Image:
    """Even ground of small clumps, the way the game draws dirt or snow. No part of it is lighter than the rest, so a field of it shows no grid; the clumps
    run on into the next block. Use this instead of noisy_fill for anything that lies in wide sheets."""
    img = new()
    px = img.load()
    rng = rng_for(name)
    mid = (len(tones) - 1) / 2
    level = [[mid] * N for _ in range(N)]
    cells = [(x, y) for x in range(0, N, 2) for y in range(0, N, 2)]
    rng.shuffle(cells)
    for i, (x, y) in enumerate(cells[:count]):          # one clump to a cell keeps them evenly spread, light and dark in turn
        x, y, up = x + rng.randrange(2), y + rng.randrange(2), (1 if i % 2 else -1) * rng.uniform(0.6, 1.4)
        for k in range(rng.randint(1, long)):
            level[(y + (k == 2)) % N][(x + min(k, 1)) % N] += up
    for y in range(N):
        for x in range(N):
            px[x, y] = tones[max(0, min(len(tones) - 1, round(level[y][x])))]
    return img


def four(blocks: dict[str, Image.Image], name: str, draw: Callable[[int], Image.Image]) -> None:
    """Four textures of one block. They share their ground, so any two join; only the few things that lie on it differ."""
    for k in range(4):
        blocks[name + (f"_{k}" if k else "")] = draw(k)


def put(img: Image.Image, pts: Iterable[tuple[int, int]], c: Color) -> None:
    px = img.load()
    for x, y in pts:
        if 0 <= x < N and 0 <= y < N:
            px[x, y] = c


def settle(img: Image.Image, contrast: float, colour: float) -> Image.Image:
    """Pull every pixel towards the average of the picture. Vanilla blocks are calm: few colours of nearly the same brightness."""
    seen = [p for p in (img.getpixel((x, y)) for y in range(img.height) for x in range(img.width)) if p[3]]
    mean = [sum(p[i] for p in seen) / len(seen) for i in range(3)]
    out = img.copy()
    px = out.load()
    for y in range(img.height):
        for x in range(img.width):
            p = px[x, y]
            if p[3]:
                c = [mean[i] + (p[i] - mean[i]) * contrast for i in range(3)]
                grey = 0.3 * c[0] + 0.59 * c[1] + 0.11 * c[2]
                px[x, y] = (*(max(0, min(255, round(grey + (v - grey) * colour))) for v in c), p[3])
    return out


# How far each family is calmed down before it is written: (contrast, colour), by a part of its name.
CALM = {"gift_block": (0.80, 0.84), "ornament_glass": (0.95, 0.90), "toy_planks": (0.85, 0.84), "gumdrop": (0.90, 0.80),
        "_swirl": (0.95, 0.84), "candy_block": (0.95, 0.88), "candy_cane_block": (0.84, 0.86), "peppermint_log": (0.86, 0.86),
        "solstice_crystal": (0.96, 0.94), "crystal_cluster": (0.95, 0.92), "runic_deepslate": (0.72, 0.80),
        "aurora_star_ore": (0.80, 0.90), "aurora_star_block": (0.72, 0.84), "aurora_moss": (0.84, 0.86), "ornament_cap": (0.90, 0.88),
        "gingerbread_bricks": (0.72, 0.90), "icing_snow_side": (0.80, 0.90), "holiday_pumpkin": (0.78, 0.84), "indigo_snow": (0.70, 0.84),
        "tinsel_vine": (0.80, 0.84), "chocolate": (0.80, 0.90), "spruce_leaves": (0.82, 0.90),
        "prism_crystal": (0.85, 0.85), "wafer": (0.80, 0.86), "holly_bush": (0.85, 0.88)}


def save(img: Image.Image, kind: str, name: str) -> None:
    if kind == "block":
        img = surfaces.finish(next((settle(img, *how) for part, how in CALM.items() if part in name), img), name)
    elif kind == "item":
        img = surfaces.calm(img, name)
    d = os.path.join(OUT, kind)
    os.makedirs(d, exist_ok=True)
    img.save(os.path.join(d, name + ".png"))


def from_mask(mask: list[str], colors: dict[str, Color]) -> Image.Image:
    img = new()
    px = img.load()
    for y, row in enumerate(mask):
        for x, ch in enumerate(row):
            if ch in colors:
                px[x, y] = colors[ch]
    return img


def inks(letters: str, colors: str) -> dict[str, Color]:
    """Letters of a mask and the colors they stand for, in the same order."""
    return dict(zip(letters, surfaces.pal(colors), strict=True))


# --------------------------------------------------------------------------- palettes
STONE = [hx("5f5f62"), hx("6e6e72"), hx("7c7c80"), hx("88888c"), hx("96969a")]
DEEPSLATE = [hx("2f2f36"), hx("3a3a42"), hx("45454e"), hx("50505a"), hx("5b5b66")]
AURORA = [hx("ff9ad5"), hx("ffd36e"), hx("9dffb0"), hx("7fe8ff"), hx("b59bff"), hx("ffffff")]


def aurora_at(t: float) -> Color:
    """Pastel rainbow ramp, t in [0,1] wraps."""
    h = (0.92 + t * 0.85) % 1.0
    r, g, b = colorsys.hls_to_rgb(h, 0.78, 0.85)
    return (int(r * 255), int(g * 255), int(b * 255), 255)


# --------------------------------------------------------------------------- block textures
def stone_like(name: str, pal: list[Color]) -> Image.Image:
    img = new()
    noisy_fill(img, rng_for(name), pal, cell=4, jitter=0.5)
    return img


# Aurora Star: crumbs of crystal, no two neighbours of the same colour, with a shadow under each group.
AURORA_CRUMBS = {"p": hx("f59cc4"), "o": hx("f6b48e"), "y": hx("f2e28c"), "m": hx("8ee8b2"), "c": hx("84dbe4"), "b": hx("93b3f2"), "v": hx("b98aea")}
AURORA_SPECKS = [
    "................",
    "...p........yv..",
    ".......mc....ss.",
    "........s.......",
    ".....yp....yp...",
    "...mmypbv..bv...",
    "....ssssss..ss..",
    ".pm.............",
    "..s....yp......p",
    "......mcbv......",
    "....o..ssss..pv.",
    "............yov.",
    "..mv.....mcypbv.",
    "...s......ys.sss",
    ".......p........",
    "................",
]


def ore_specks() -> Image.Image:
    return from_mask(AURORA_SPECKS, AURORA_CRUMBS)


def ore_shadow(c: str) -> Image.Image:
    return from_mask(AURORA_SPECKS, {"s": hx(c)})


def gift(name: str, base: str, ribbon: str) -> dict[str, Image.Image]:
    rng = rng_for(name)
    b = hx(base)
    r = hx(ribbon)
    pal = [shade(b, 0.78), shade(b, 0.88), b, shade(b, 1.08)]

    def paper() -> Image.Image:
        img = new()
        noisy_fill(img, rng, pal, cell=4, jitter=0.25)
        px = img.load()
        # festive paper dots
        for (x, y) in [(2, 3), (12, 2), (4, 11), (13, 12), (2, 7), (13, 7)]:
            px[x, y] = shade(r, 1.15)
        return img

    def ribbon_v(img: Image.Image) -> None:
        px = img.load()
        for y in range(N):
            px[6, y] = shade(r, 0.82)
            px[7, y] = shade(r, 1.18)
            px[8, y] = r
            px[9, y] = shade(r, 0.82)

    def ribbon_h(img: Image.Image) -> None:
        px = img.load()
        for x in range(N):
            px[x, 6] = shade(r, 0.82)
            px[x, 7] = shade(r, 1.18)
            px[x, 8] = r
            px[x, 9] = shade(r, 0.82)

    side = paper()
    ribbon_v(side)
    # box seam near top: lid edge
    px = side.load()
    for x in range(N):
        if x not in (6, 7, 8, 9):
            px[x, 3] = shade(pal[0], 0.85)

    top = paper()
    ribbon_v(top)
    ribbon_h(top)
    # bow loops
    bow = from_mask([
        "................",
        "................",
        "................",
        "...aa......aa...",
        "..abba....abba..",
        "..abbba..abbba..",
        "...abbbaabbba...",
        "....abbccbba....",
        "....abbccbba....",
        "...abbbaabbba...",
        "..abbba..abbba..",
        "..abba....abba..",
        "...aa......aa...",
        "................",
        "................",
        "................",
    ], {"a": shade(r, 0.7), "b": shade(r, 1.12), "c": shade(r, 1.4)})
    top.alpha_composite(bow)

    bottom = paper()
    ribbon_v(bottom)
    ribbon_h(bottom)
    return {"side": side, "top": top, "bottom": bottom}


def diagonal_stripes(name: str, c1: Color, c2: Color, period: int = 8, width: int = 4,
                     flip: bool = False) -> Image.Image:
    img = new()
    px = img.load()
    rng = rng_for(name)
    for y in range(N):
        for x in range(N):
            k = ((x - y) if flip else (x + y)) % period
            c = c1 if k < width else c2
            # soft edge shading + slight grain
            if k in (0, width):
                c = shade(c, 0.9)
            elif k in (width - 1, period - 1):
                c = shade(c, 1.06)
            c = shade(c, 0.97 + rng.random() * 0.05)
            px[x, y] = c
    return img


def peppermint_log_top() -> Image.Image:
    img = new()
    px = img.load()
    rings = [hx("f7e3ea"), hx("f2c5d2"), hx("f7e3ea"), hx("e79ab0"), hx("f7e3ea")]
    for y in range(N):
        for x in range(N):
            d = max(abs(x - 7.5), abs(y - 7.5))
            px[x, y] = rings[int(d) % len(rings)]
    # bark ring: red/white stripes around border
    for i in range(N):
        for p in ((i, 0), (i, 15), (0, i), (15, i)):
            px[p] = hx("d8243a") if (i // 2) % 2 == 0 else hx("f4f0f0")
    return img


def leaves(name: str, pal: list[Color], blossom: Color) -> Image.Image:
    img = new()
    rng = rng_for(name)
    noisy_fill(img, rng, pal, cell=2, jitter=0.6)
    px = img.load()
    for _ in range(14):
        x, y = rng.randrange(N), rng.randrange(N)
        px[x, y] = blossom
    # a few transparent holes like vanilla leaves
    for _ in range(10):
        px[rng.randrange(N), rng.randrange(N)] = (0, 0, 0, 0)
    return img


def planks(name: str, base: Color) -> Image.Image:
    img = new()
    px = img.load()
    rng = rng_for(name)
    for y in range(N):
        board = y // 4
        for x in range(N):
            c = shade(base, 0.92 + 0.08 * ((x * 5 + board * 11) % 7) / 6)
            if y % 4 == 3:
                c = shade(base, 0.7)
            px[x, y] = shade(c, 0.97 + rng.random() * 0.05)
        # board end seams, staggered
        seam = (board * 7 + 3) % N
        if y % 4 != 3:
            px[seam, y] = shade(base, 0.72)
    return img


def bricks(name: str, base: Color, mortar: Color) -> Image.Image:
    img = new()
    px = img.load()
    rng = rng_for(name)
    for y in range(N):
        row = y // 4
        off = 4 if row % 2 else 0
        for x in range(N):
            if y % 4 == 3 or (x + off) % 8 == 7:
                px[x, y] = mortar
            else:
                f = 1.08 if y % 4 == 0 else (0.9 if y % 4 == 2 else 1.0)
                px[x, y] = shade(shade(base, f), 0.95 + rng.random() * 0.08)
    return img


def gingerbread(k: int = 0) -> Image.Image:
    """Baked dough with a grain of sugar here and there."""
    img = strewn("gingerbread_stone", [hx("844c25"), hx("8f5429"), hx("995c2f"), hx("a46636")])
    px = img.load()
    for x, y in (((3, 4), (11, 9), (6, 13)), ((8, 2), (13, 12)), ((2, 10), (9, 6), (14, 3), (7, 14)), ((5, 8),))[k]:
        px[x, y] = hx("e6d3b0")
    return img


def icing() -> dict[str, Image.Image]:
    top = strewn("icing_snow", [hx("eff3f8"), hx("f5f8fc"), hx("fafcff"), hx("ffffff")])
    side = gingerbread()
    px = side.load()
    tp = top.load()
    drips = [5, 3, 7, 4, 2, 6, 3, 8, 4, 2, 5, 7, 3, 4, 6, 3]
    for x in range(N):
        for y in range(drips[x]):
            px[x, y] = tp[x, y]
        px[x, drips[x]] = hx("cfd8e3")  # drip shadow
    return {"top": top, "side": side}


def glossy(name: str, base: str) -> Image.Image:
    """Jelly under a crust of sugar. It has no rim and no lit side, for a gumdrop is many blocks and not one."""
    b = hx(base)
    img = strewn(name, [shade(b, f) for f in (0.88, 0.95, 1.02, 1.09)], 54, 2)
    px = img.load()
    rng = rng_for(name + "_sugar")
    for x in range(0, N, 4):
        for y in range(0, N, 4):
            px[x + rng.randrange(4), y + rng.randrange(4)] = mix(b, hx("ffffff"), rng.uniform(0.3, 0.5))
    return img


def cryo_glowstone() -> Image.Image:
    """Glowstone gone cold: rounded crystal clumps in the arrangement of the vanilla block, lit from inside."""
    pal = [hx("3f7f97"), hx("5799af"), hx("7cbccb"), hx("a3d8e0"), hx("cdeef0")]
    img = new()
    rng = rng_for("cryo_glowstone")
    seeds = []
    while len(seeds) < 13:
        s = (rng.random() * N, rng.random() * N, rng.random())
        if all(math.hypot((s[0] - t[0] + 8) % N - 8, (s[1] - t[1] + 8) % N - 8) > 3.1 for t in seeds):
            seeds.append(s)
    px = img.load()
    for y in range(N):
        for x in range(N):
            near = sorted((math.hypot((x - a + 8) % N - 8, (y - b + 8) % N - 8), r, (x - a + 8) % N - 8, (y - b + 8) % N - 8) for a, b, r in seeds)
            d, r, dx, dy = near[0]
            v = 3.6 - d * 1.05 + (0.5 if dx + dy < 0 else -0.3) + (r - 0.5) * 0.9 + rng.uniform(-0.3, 0.3)
            px[x, y] = pal[max(0, min(4, round(v)))]
    return img


def cloud() -> Image.Image:
    return strewn("cloud_block", [hx("edf3f9"), hx("f3f8fc"), hx("f9fcfe"), hx("ffffff")], 40)


# --------------------------------------------------------------------------- item textures
def raw_aurora() -> Image.Image:
    """Three lumps grown together: rose, mint and pale straw."""
    return from_mask([
        "................",
        "................",
        "......1113......",
        "....11122433....",
        "...1122244453...",
        "...12224445553..",
        "..666244455533..",
        ".6677764555aaac.",
        "66777888533aabbc",
        "67778889903aabbc",
        "6778889990aabbbc",
        ".078899900abbbc.",
        ".00999000.0ccc..",
        "...0000.........",
        "................",
        "................",
    ], {"1": hx("e3aac8"), "2": hx("f7d9e4"), "3": hx("6f5580"), "4": hx("e0a0c4"), "5": hx("ab7eb8"),
        "6": hx("a4d9c6"), "7": hx("def7e4"), "8": hx("9fdcc6"), "9": hx("74b3bf"), "0": hx("46657c"),
        "a": hx("f2ecb9"), "b": hx("d2c592"), "c": hx("7f7282")})


def ingot() -> Image.Image:
    """The bar goes over from mint through straw and rose to violet, a little darker on its sides."""
    mask = [
        "................",
        "................",
        "................",
        "..........vvv...",
        ".......vvvtttv..",
        "....vvvttttttv..",
        ".vvvttttttttttd.",
        "vtttttttttttlld.",
        "vlltttttlllfffd.",
        "veellllllfffffd.",
        "veeelfffffffdd..",
        ".deelfffffdd....",
        "..ddlffddd......",
        "....ddd.........",
        "................",
        "................",
    ]
    ramp = [hx(c) for c in ("b5e8cd", "cdf0c8", "ebecb8", "f1d2be", "eab3d0", "c7a6e2")]
    img = new()
    px = img.load()
    for y, row in enumerate(mask):
        for x, ch in enumerate(row):
            if ch != ".":
                c = ramp[min(5, max(0, int((x + (y - 6) * 0.7) / 2.5)))]
                px[x, y] = {"t": c, "l": shade(c, 1.45), "f": shade(mix(c, hx("9a80bc"), 0.28), 0.86), "e": shade(mix(c, hx("8a86b4"), 0.35), 0.80),
                            "v": shade(mix(c, hx("8a86b4"), 0.35), 0.88), "d": shade(mix(c, hx("5e4a7c"), 0.62), 0.74)}[ch]
    return img


# =========================================================================== M2 art
def stroke(img: Image.Image, pts: list[tuple[float, float]], width: int,
           color_fn: Callable[[float, float], Color]) -> None:
    """Paints a `width`-pixel ribbon along a polyline; color_fn(arc_length, side in [-1, 1])."""
    px = img.load()
    s = 0.0
    for i in range(len(pts) - 1):
        (x0, y0), (x1, y1) = pts[i], pts[i + 1]
        seg = math.hypot(x1 - x0, y1 - y0)
        if seg < 1e-6:
            continue
        nx, ny = -(y1 - y0) / seg, (x1 - x0) / seg
        steps = max(1, int(seg * 4))
        for k in range(steps + 1):
            t = k / steps
            x, y = x0 + (x1 - x0) * t, y0 + (y1 - y0) * t
            for w in range(width):
                off = w - (width - 1) / 2
                ix, iy = int(math.floor(x + nx * off)), int(math.floor(y + ny * off))
                if 0 <= ix < N and 0 <= iy < N:
                    px[ix, iy] = color_fn(s + seg * t, off / max((width - 1) / 2, 0.5))
        s += seg


def disc(img: Image.Image, cx: float, cy: float, r: float, fn: Callable[[float, float, float], Color]) -> None:
    """fn(dx, dy, d/r) for every pixel centre inside the circle."""
    px = img.load()
    for y in range(N):
        for x in range(N):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            d = math.hypot(dx, dy)
            if d <= r:
                px[x, y] = fn(dx, dy, d / r)


def voronoi(name: str, cells: int):
    """Tileable voronoi: returns seeds (x, y, rnd) and a lookup giving (cell index, edge distance)."""
    rng = rng_for(name + "_vor")
    seeds = [(rng.uniform(0, N), rng.uniform(0, N), rng.random()) for _ in range(cells)]

    def look(x: float, y: float) -> tuple[int, float]:
        ds = []
        for i, (sx, sy, _) in enumerate(seeds):
            dx = min(abs(x - sx), N - abs(x - sx))
            dy = min(abs(y - sy), N - abs(y - sy))
            ds.append((math.hypot(dx, dy), i))
        ds.sort()
        return ds[0][1], ds[1][0] - ds[0][0]
    return seeds, look


def rgba(c: Color, a: int) -> Color:
    return (c[0], c[1], c[2], a)


# ---- M1 polish ----------------------------------------------------------------------------------
def solstice_crystal(name: str, base: str, light: float = 1.0) -> Image.Image:
    """Solid crystal full of four-pointed stars, as in the concept art: each is a little pyramid seen from above, white at its point, with bright ridges
    running down to a darker, diagonally grained ground. Three big ones to a block, smaller and fainter ones between them.
    light darkens the crystal for the sides of the block and leaves the stars white: the game's own shading would turn them grey."""
    b, white = shade(hx(base), light), hx("ffffff")
    ground = [shade(b, f) for f in (0.56, 0.67, 0.79, 0.92)]
    rng = rng_for(name + "_stars")
    img = new()
    px = img.load()
    nz = value_noise(rng, 4)
    for y in range(N):
        for x in range(N):
            grain = 0.5 + 0.5 * math.sin((x + y) * math.pi / 4)
            px[x, y] = ground[max(0, min(3, int(nz[y][x] * 1.7 + grain * 1.5 + rng.random() * 0.9)))]
    stars: list[tuple[int, int, int]] = []

    def room(x: int, y: int, size: int) -> float:
        """Distance to the nearest star, across the seams too; less where the arms of two would run into one line."""
        best = 99.0
        for i, j, other in stars:
            dx, dy = abs((x - i + 8) % N - 8), abs((y - j + 8) % N - 8)
            best = min(best, math.hypot(dx, dy) - 0.8 * (size + other) - (1.5 if min(dx, dy) == 0 else 0))
        return best
    for size, count in ((2, 3), (1, 5), (0, 3)):
        for _ in range(count):
            x, y = max(((rng.randrange(N), rng.randrange(N)) for _ in range(80)), key=lambda p: room(p[0], p[1], size))
            stars.append((x, y, size))
    for x, y, size in reversed(stars):
        if size == 2:
            for dx, dy, tone in ((-1, -1, mix(b, white, 0.16)), (1, -1, b), (-1, 1, b), (1, 1, shade(b, 0.74))):     # the sides, lit from the top left
                px[(x + dx) % N, (y + dy) % N] = tone
        for r, tone in ((2, 0.26), (1, 0.64)) if size == 2 else ((1, 0.18),) if size == 1 else ((1, 0.0),):
            for dx, dy in ((r, 0), (-r, 0), (0, r), (0, -r)):
                px[(x + dx) % N, (y + dy) % N] = mix(b, white, tone)
        px[x, y] = mix(b, white, (0.24, 0.60, 0.97)[size])
    return img


# Single leaves, light at the tip and dark underneath: (x, y, tone), tone 0 = darkest
BROAD_LEAVES = (((2, 0, 3), (1, 1, 3), (2, 1, 2), (0, 2, 2), (1, 2, 1), (0, 3, 0)),
                ((0, 0, 3), (0, 1, 2), (1, 1, 2), (1, 2, 1), (2, 2, 1), (2, 3, 0)),
                ((1, 0, 3), (0, 1, 2), (1, 1, 3), (0, 2, 1), (1, 2, 1), (0, 3, 0)),
                ((0, 0, 2), (1, 0, 3), (2, 0, 2), (1, 1, 2), (2, 1, 1), (3, 1, 0)),
                ((2, 0, 3), (3, 0, 2), (0, 1, 1), (1, 1, 2), (2, 1, 1), (0, 2, 0)),
                ((0, 0, 3), (1, 0, 2), (0, 1, 2), (1, 1, 0)))
NEEDLES = (((3, 0, 3), (2, 1, 2), (1, 2, 1), (0, 3, 0), (2, 2, 0)),
           ((0, 0, 3), (1, 1, 2), (2, 2, 1), (3, 3, 0), (0, 1, 0)),
           ((1, 0, 3), (1, 1, 2), (0, 2, 1), (0, 3, 0), (1, 2, 0)),
           ((0, 0, 2), (1, 1, 2), (1, 2, 1), (2, 3, 0)),
           ((0, 1, 2), (1, 0, 3), (2, 1, 1), (3, 2, 0), (1, 1, 1)))


def foliage(name: str, pal: list[Color], gaps: int, leaves=BROAD_LEAVES) -> Image.Image:
    """Foliage as vanilla draws it: many small leaves over one another with the sky between them (gaps = clear pixels).
    pal = 4 colours, dark to light."""
    img = new()
    px = img.load()
    rng = rng_for(name)
    spots: list[tuple[int, int]] = []
    for _ in range(600):
        x, y = rng.randrange(N), rng.randrange(N)
        if all(math.hypot((x - a + 8) % N - 8, (y - b + 8) % N - 8) >= 2.8 for a, b in spots):
            spots.append((x, y))

    def lay(x: int, y: int) -> None:
        for dx, dy, tone in rng.choice(leaves):
            px[(x + dx) % N, (y + dy) % N] = pal[tone]

    def clear() -> list[tuple[int, int]]:
        return [(x, y) for y in range(N) for x in range(N) if not px[x, y][3]]

    for spot in spots:
        lay(*spot)
    while len(clear()) > gaps:
        x, y = max(clear(), key=lambda c: sum(not px[(c[0] + i) % N, (c[1] + j) % N][3] for i in (-1, 0, 1) for j in (-1, 0, 1)))
        lay(x - 1, y - 1)
    return img


def aurora_block_v2() -> Image.Image:
    img = new()
    px = img.load()
    for y in range(N):
        for x in range(N):
            px[x, y] = shade(aurora_at((x + y) / 30.0), 0.97 + ((x * 7 + y * 3) % 5) * 0.012)
    for i in range(N):
        for p, f in (((i, 0), 1.25), ((0, i), 1.2), ((i, 15), 0.76), ((15, i), 0.8)):
            px[p] = shade(px[p], f)
    white = hx("ffffff", 235)
    flake: set[tuple[int, int]] = set()
    for k in range(3, 13):
        flake |= {(7, k), (8, k), (k, 7), (k, 8)}
    for k in range(4, 12):
        flake |= {(k, k), (15 - k, k)}
    for (a, b) in [(6, 4), (5, 3), (9, 4), (10, 3)]:
        for (x, y) in [(a, b), (15 - b, a), (15 - a, 15 - b), (b, 15 - a)]:
            flake.add((x, y))
    for (x, y) in flake:
        px[x, y] = white
    for (x, y) in [(7, 7), (8, 7), (7, 8), (8, 8)]:
        px[x, y] = hx("7fe8ff")
    return img


# ---- Candy Cane & Gingerbread -------------------------------------------------------------------
def stripped_peppermint() -> dict[str, Image.Image]:
    rng = rng_for("stripped_peppermint_log")
    side = new()
    px = side.load()
    base = hx("f3d1da")
    col_f = [0.94 + rng.random() * 0.1 for _ in range(N)]
    for y in range(N):
        for x in range(N):
            px[x, y] = shade(base, col_f[x] + rng.random() * 0.03)
    for x in (3, 9, 13):
        for y in range(N):
            if rng.random() < 0.8:
                px[x, y] = hx("e3a7b7")
    top = new()
    tp = top.load()
    rings = [hx("f7e3ea"), hx("f0c8d3"), hx("f7e3ea"), hx("eab3c2")]
    for y in range(N):
        for x in range(N):
            d = max(abs(x - 7.5), abs(y - 7.5))
            tp[x, y] = rings[int(d) % len(rings)]
    for i in range(N):
        for p in ((i, 0), (i, 15), (0, i), (15, i)):
            tp[p] = hx("e3a7b7")
    return {"side": side, "top": top}


def white_icing_block() -> Image.Image:
    img = new()
    px = img.load()
    rng = rng_for("white_icing_block")
    for y in range(N):
        for x in range(N):
            w = math.sin((y + 1.5 * math.sin(x * math.pi / 4)) * math.pi / 2)
            f = 1.0 + 0.25 * max(0.0, w) - (0.08 if w < -0.6 else 0.0) + rng.random() * 0.02
            px[x, y] = shade(hx("e9eef6"), f)
    return img


def cherry_syrup_ice(k: int) -> Image.Image:
    img = ice_grain("cherry_syrup_ice", [hx("c2445b", 186), hx("cd5068", 182), hx("d75f76", 178), hx("e27488", 174)])
    glints(img, k)
    return img


def candy_stick() -> dict[str, Image.Image]:
    side = new()
    px = side.load()
    prof = [0.78, 0.86, 0.93, 0.98, 1.04, 1.1, 1.12, 1.08, 1.03, 1.0, 0.97, 0.94, 0.9, 0.86, 0.82, 0.76]
    rng = rng_for("candy_stick")
    for y in range(N):
        for x in range(N):
            px[x, y] = shade(hx("eeeae0"), prof[x] + rng.random() * 0.02)
    top = new(hx("d9d3c4"))
    disc(top, 8, 8, 7.6, lambda dx, dy, t: shade(hx("f4f1e8"), 1.05 - 0.2 * t))
    return {"side": side, "top": top}


def candy_cane_sprout() -> Image.Image:
    img = new()
    pts: list[tuple[float, float]] = [(9.5, 16.0), (9.5, 6.0)]
    pts += [(7.0 + 2.5 * math.cos(a), 6.0 - 2.5 * math.sin(a)) for a in [i * math.pi / 12 for i in range(13)]]
    pts += [(4.5, 7.8)]
    red, white = hx("b4343c"), hx("e6ddd6")

    def col(s: float, side: float) -> Color:
        c = red if int(s / 2.0) % 2 == 0 else white
        return shade(c, 1.12 if side < 0 else 0.85)
    stroke(img, pts, 2, col)
    put(img, [(6, 15), (7, 14), (7, 15), (5, 14), (12, 15), (11, 14), (12, 14), (13, 13)], hx("4c7f46"))
    put(img, [(6, 14), (12, 13), (4, 13)], hx("77a768"))
    return img


CANDY_CANE = ("................", ".........llm....", "........llmmm...", "........lm.mmd..", "........md.lmd..", "..........lmmd..", ".........lmmd...", "........lmmd....",
              ".......lmmd.....", "......lmmd......", ".....lmmd.......", "....lmmd........", "...lmmd.........", "..lmmd..........", "..mmd...........", "................")


def candy_cane_item() -> Image.Image:
    """The picked cane lies across the picture like a stick or a bone, its crook up and to the right."""
    img, along, s = new(), [], 0.0
    path = [(3, 14.5), (12.3, 5.2), (12.6, 3.6), (11.6, 2.2), (10, 1.8), (8.8, 2.6), (8.6, 4.6)]
    for (a, b), (c, d) in zip(path, path[1:]):
        n = math.hypot(c - a, d - b)
        along += [(a + (c - a) * k / 40, b + (d - b) * k / 40, s + n * k / 40) for k in range(40)]
        s += n
    red, white = {"l": "c95258", "m": "b2333c", "d": "8c2630"}, {"l": "f1ece4", "m": "e2dad0", "d": "beb4ac"}
    for y, row in enumerate(CANDY_CANE):
        for x, ch in enumerate(row):
            if ch != ".":
                far = min((math.hypot(px - x - 0.5, py - y - 0.5), k) for px, py, k in along)[1]
                put(img, [(x, y)], hx((white if int((far + {"l": -0.9, "m": 0.0, "d": 0.9}[ch]) / 2.6) % 2 else red)[ch]))
    return img


def candy_cane_upright() -> Image.Image:
    """The same cane as a child holds it: straight up, with the stick in the middle of the picture."""
    grown, img = candy_cane_sprout(), new()
    for y in range(N):
        for x in range(2, N):
            r, g, b, a = grown.getpixel((x, y))
            if a and g <= r:                                   # without the leaves at its foot
                img.putpixel((x - 2, y), (r, g, b, a))
    return img


FLAVOURS = {"red": ("b63640", "dc9a9b"), "orange": ("c67a35", "e6b98a"), "yellow": ("d2a63f", "ead9a0"), "green": ("5c9a5a", "a9cfa0"),
            "blue": ("5580b4", "a8c3de"), "purple": ("8560a8", "bfa6d2"), "pink": ("cc7894", "ebbccb")}


def candy_head(img: Image.Image, cx: int, cy: int, base: str, streak: str) -> None:
    """A round pop, eight pixels across, so that a stick of two pixels stands exactly under its middle: a spiral of pale sugar, lit from the upper left."""
    px = img.load()
    rows = ("..LLBB..", ".LPPPPB.", "LPBBBBQB", "LPBPPBQD", "LPBPPBQD", "BPBBPQBD", ".BQQBBD.", "..BDDD..")
    c = {"L": shade(hx(base), 1.14), "B": hx(base), "D": shade(hx(base), 0.78), "P": hx(streak), "Q": shade(hx(streak), 0.90)}
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                px[cx + x, cy + y] = c[ch]


def lollipop_upright(base: str, streak: str) -> Image.Image:
    """As a child holds it."""
    img = new()
    for y in range(9, 16):
        put(img, [(7, y)], hx("e4dfd6"))
        put(img, [(8, y)], hx("bdb6ab"))
    candy_head(img, 4, 1, base, streak)
    return img


def small_lollipop(base: str, streak: str) -> tuple[Image.Image, Image.Image]:
    """The plant, and the part of it that glows when it is one of the glowing ones."""
    img, glow = new(), new()
    for y in range(9, 16):
        put(img, [(7, y)], hx("e4dfd6"))
        put(img, [(8, y)], hx("bdb6ab"))
    put(img, [(6, 15), (5, 14), (9, 15), (10, 14), (11, 13)], hx("4c7f46"))
    put(img, [(5, 13), (9, 14), (6, 14)], hx("77a768"))
    candy_head(img, 4, 1, base, streak)
    candy_head(glow, 4, 1, base, streak)
    return img, glow


def lollipop_item(base: str, streak: str) -> Image.Image:
    """It lies across the picture, and the stick runs along the diagonal through the middle of the candy, with as much of it on one side as on the other."""
    img = new()
    for k in range(7):
        put(img, [(7 - k, 8 + k)], hx("d8d1c6"))
        put(img, [(7 - k, 7 + k)], hx("ece8e0"))
        put(img, [(8 - k, 8 + k)], hx("aca59a"))
    candy_head(img, 7, 1, base, streak)
    return img


def peppermint_toadstool() -> Image.Image:
    img = new()
    px = img.load()
    for y in range(9, 16):
        for x in (6, 7, 8, 9):
            px[x, y] = hx("cbbd9e") if x == 9 else (hx("fbf5e6") if x == 6 else hx("efe6d2"))
    widths = {3: 3, 4: 5, 5: 6, 6: 7, 7: 7, 8: 7, 9: 6}
    for y, hw in widths.items():
        for x in range(N):
            dx = x + 0.5 - 8
            if abs(dx) <= hw:
                ang = math.atan2(y - 9.5, dx)
                c = hx("b4343c") if int(ang / math.pi * 8 + 16) % 2 else hx("e6ddd6")
                if y == 9:
                    c = shade(c, 0.72)
                elif abs(dx) > hw - 1:
                    c = shade(c, 0.86)
                elif y <= 4:
                    c = shade(c, 1.1)
                px[x, y] = c
    put(img, [(5, 5), (6, 4), (5, 6)], hx("ffffff"))
    return img


def frosted_fern() -> Image.Image:
    img = new()
    dark, mid, light, frost = hx("3d7a6a"), hx("5fa58e"), hx("98d6c0"), hx("f0fbff")
    for ang, length in [(-64, 8), (-38, 11), (-12, 13), (14, 12), (40, 11), (66, 8)]:
        a = math.radians(ang - 90)
        bend = 0.5 if ang > 0 else -0.5
        for i in range(length + 1):
            t = i / length
            aa = a + bend * t * t
            x, y = 8 + math.cos(aa) * i, 15.6 + math.sin(aa) * i
            c = frost if t > 0.8 else (light if t > 0.5 else mid)
            put(img, [(int(x), int(y))], c)
            if 2 <= i < length and i % 2 == 0:
                nx, ny = -math.sin(aa), math.cos(aa)
                for sg in (-1, 1):
                    put(img, [(int(x + nx * sg * 1.4), int(y + ny * sg * 1.4))], frost if t > 0.7 else dark)
    return img


def crystal_berry_bush() -> Image.Image:
    img = new()
    px = img.load()
    rng = rng_for("crystal_berry_bush")
    pal = [hx("123d45"), hx("1b5560"), hx("246d78"), hx("2f8790")]
    for y in range(3, 16):
        for x in range(N):
            dx, dy = (x + 0.5 - 8) / 7.6, (y + 0.5 - 10.5) / 6.4
            d = dx * dx + dy * dy
            if d < 1.0 and rng.random() > d * 0.5:
                px[x, y] = pal[min(3, int((1 - d) * 3 + rng.random()))]
    for bx, by in [(4, 6), (9, 4), (11, 9), (6, 10), (2, 11), (12, 13), (8, 7)]:
        put(img, [(bx, by), (bx + 1, by), (bx, by + 1), (bx + 1, by + 1)], hx("5fe6ff"))
        put(img, [(bx, by)], hx("e6fdff"))
        put(img, [(bx + 1, by + 1)], hx("2aa9d0"))
    return img


def frost_poinsettia() -> Image.Image:
    img = new()
    put(img, [(7, y) for y in range(10, 16)], hx("2e6b34"))
    put(img, [(8, 12), (9, 11), (10, 11), (11, 10), (6, 13), (5, 12), (4, 12), (3, 11)], hx("3f8a45"))
    cx, cy = 8.0, 6.5
    for k in range(6):
        a = k * math.pi / 3 + 0.26
        for i in range(1, 7):
            for w in (-0.7, 0.0, 0.7):
                ww = w if 1 < i < 6 else 0.0
                x = cx + math.cos(a) * i - math.sin(a) * ww
                y = cy + math.sin(a) * i + math.cos(a) * ww
                c = hx("f4fbff") if i == 6 else (hx("b52d2d") if w <= 0 else hx("862120"))
                put(img, [(int(x), int(y))], c)
    put(img, [(7, 6), (8, 6), (7, 7), (8, 7)], hx("d9b04a"))
    put(img, [(7, 6)], hx("fff2a8"))
    return img


def icing_drip() -> Image.Image:
    img = new()
    px = img.load()
    icing, shadow = hx("f6f8fc"), hx("c9d3df")
    lengths = [3, 6, 4, 9, 5, 3, 11, 6, 4, 8, 3, 5, 10, 4, 6, 3]
    for x in range(N):
        for y in range(lengths[x]):
            px[x, y] = icing if y else hx("ffffff")
        px[x, lengths[x]] = shadow
    for x in range(1, 15):
        L = lengths[x]
        if L >= 8:
            put(img, [(x - 1, L - 1), (x + 1, L - 1), (x, L)], icing)
            put(img, [(x - 1, L), (x + 1, L), (x, L + 1)], shadow)
    return img


def wafer() -> dict[str, Image.Image]:
    rng = rng_for("wafer_block")
    side = new()
    px = side.load()
    base = hx("d9a35b")
    for y in range(N):
        for x in range(N):
            if x % 4 == 0 or y % 4 == 0:
                c = shade(base, 0.74)
            elif x % 4 == 1 or y % 4 == 1:
                c = shade(base, 1.12)
            else:
                c = base
            px[x, y] = shade(c, 0.97 + rng.random() * 0.05)
    top = new()
    tp = top.load()
    for y in range(N):
        for x in range(N):
            c = hx("f3e6cf") if y % 3 == 2 else shade(base, 1.0 if y % 3 == 0 else 0.88)
            tp[x, y] = shade(c, 0.97 + rng.random() * 0.05)
    return {"side": side, "top": top}


def chocolate_bar(name: str, cracked: bool = False) -> Image.Image:
    base = hx("5a2e16")
    img = new()
    px = img.load()
    rng = rng_for(name)
    for y in range(N):
        for x in range(N):
            u, v = x % 8, y % 8
            if u == 0 or v == 0:
                c = shade(base, 1.28)
            elif u == 7 or v == 7:
                c = shade(base, 0.62)
            elif u == 1 or v == 1:
                c = shade(base, 1.1)
            else:
                c = base
            px[x, y] = shade(c, 0.96 + rng.random() * 0.06)
    if cracked:
        for sx, sy in [(2, 3), (10, 9), (12, 1)]:
            x, y = sx, sy
            for _ in range(7):
                px[x % N, y % N] = hx("2b140a")
                x += rng.choice((1, 0, 1))
                y += rng.choice((1, 1, 0, -1))
    return img


def cocoa_frames(pal: list[Color] | None = None) -> tuple[Image.Image, Image.Image]:
    def tile_noise(rng: random.Random, size: int, cx: int, cy: int) -> Callable[[float, float], float]:
        gx_n, gy_n = size // cx, size // cy
        grid = [[rng.random() for _ in range(gx_n)] for _ in range(gy_n)]

        def f(x: float, y: float) -> float:
            gx, gy = (x / cx) % gx_n, (y / cy) % gy_n
            x0, y0 = int(gx), int(gy)
            x1, y1 = (x0 + 1) % gx_n, (y0 + 1) % gy_n
            tx, ty = gx - x0, gy - y0
            tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
            a = grid[y0][x0] + (grid[y0][x1] - grid[y0][x0]) * tx
            b = grid[y1][x0] + (grid[y1][x1] - grid[y1][x0]) * tx
            return a + (b - a) * ty
        return f
    pal = pal or [hx("4a2511"), hx("5c2f16"), hx("6e3a1c"), hx("7f4623"), hx("92542c"), hx("b07444"), hx("dcb88c")]
    frames = 32
    a = tile_noise(rng_for("cocoa_a"), 16, 4, 4)
    b = tile_noise(rng_for("cocoa_b"), 16, 8, 8)
    still = Image.new("RGBA", (16, 16 * frames))
    sp = still.load()
    for f in range(frames):
        t = f / frames
        for y in range(16):
            for x in range(16):
                v = 0.6 * a(x + t * 16, y + t * 16) + 0.4 * b(x - t * 16, y + t * 32)
                v = v * 1.25 - 0.12
                sp[x, y + f * 16] = pal[max(0, min(len(pal) - 1, int(v * len(pal))))]
    fa = tile_noise(rng_for("cocoa_flow_a"), 32, 4, 16)
    fb = tile_noise(rng_for("cocoa_flow_b"), 32, 8, 8)
    flow = Image.new("RGBA", (32, 32 * frames))
    fp = flow.load()
    for f in range(frames):
        t = f / frames
        for y in range(32):
            for x in range(32):
                v = 0.65 * fa(x, y - t * 32) + 0.35 * fb(x, y - t * 64)
                v = v * 1.2 - 0.1
                fp[x, y + f * 32] = pal[max(0, min(len(pal) - 2, int(v * (len(pal) - 1))))]
    return still, flow


# ---- Shattered Ornament Peaks -------------------------------------------------------------------
def ice_grain(name: str, tones: list[Color]) -> Image.Image:
    """Ice with the grain of the game's own: soft strokes that all run up to the right and go on in the next block. Every texture of one ice uses the
    same grain, and the blocks are never turned, so a wide sheet shows neither seams nor strokes that run different ways."""
    img = new()
    px = img.load()
    rng = rng_for(name)
    level = [[1.4] * N for _ in range(N)]
    for i in range(15):
        x, y, long, up = rng.randrange(N), (i * 7 + rng.randrange(3)) % N, rng.randint(4, 8), 0.8 if i % 2 else -0.8
        for k in range(long):
            for wide in range(2):
                level[(y - k) % N][(x + k + wide) % N] += up * (0.5 if k in (0, long - 1) or wide else 1)
    for y in range(N):
        for x in range(N):
            px[x, y] = tones[max(0, min(len(tones) - 1, round(level[y][x])))]
    return img


# Where the glints lie in each of the four textures of an ice: a start, how long, how bright.
GLINTS = [((3, 6, 4, .5), (10, 13, 3, .3)), ((8, 5, 3, .45), (2, 13, 3, .3)), ((5, 11, 4, .5), (11, 4, 2, .3)), ((10, 9, 3, .35),)]


def glints(img: Image.Image, k: int) -> None:
    px = img.load()
    for x, y, long, tone in GLINTS[k]:
        for i in range(long):
            px[x + i, y - i] = rgba(mix(px[x + i, y - i], hx("e9f1fd"), tone), px[x + i, y - i][3])


def gold_veined_ice(k: int) -> Image.Image:
    """Pale ice with a hair of gold in it. The vein leaves every block where the next one takes it up; the textures show different stretches of it."""
    img = ice_grain("gold_veined_ice", [hx("9dbce6"), hx("a8c6ec"), hx("b3cff1"), hx("c0d9f5")])
    glints(img, (k + 1) % 4)
    px = img.load()
    rising = [(0, 9), (1, 8), (2, 8), (3, 7), (4, 6), (5, 6), (6, 5), (6, 4), (7, 3), (8, 2), (8, 1), (9, 0)]
    onward = [(9, 15), (9, 14), (10, 13), (11, 13), (12, 12), (12, 11), (13, 10), (14, 10), (15, 9)]
    branch = [(7, 5), (8, 5), (9, 6), (10, 6), (11, 5)]
    for path in ((rising, onward), (rising, branch), (onward,), ())[k]:
        for i, (x, y) in enumerate(path):
            edge = min(i, len(path) - 1 - i)
            px[x, y] = mix(px[x, y], hx("d9b768" if i % 4 == 1 else "c29a4c"), (0.55, 0.8, 0.92)[min(edge, 2)])
    return img


def ornament_glass(name: str, base: str) -> Image.Image:
    """Blown glass, clear in the middle and richer towards the rim, with a round gleam where the light falls on it."""
    b = hx(base)
    img = new()
    px = img.load()
    for y in range(N):
        for x in range(N):
            rim = max(abs(x - 7.5), abs(y - 7.5)) / 7.5
            px[x, y] = rgba(shade(b, 1.10 - (x + y) / 32 * 0.22), round(104 + 40 * rim * rim))
    for i in range(N):
        for p in ((i, 0), (0, i), (i, 15), (15, i)):
            px[p] = rgba(shade(b, 0.86 if min(p) else 1.0), 214)
    for p in [(3, 5), (3, 4), (4, 3), (5, 3)]:
        px[p] = rgba(mix(b, hx("ffffff"), 0.66), 205)
    for p in [(12, 11), (11, 12), (4, 4)]:
        px[p] = rgba(mix(b, hx("ffffff"), 0.32), 160)
    return img


def crystal_cluster(name: str, base: str) -> Image.Image:
    """Broad spear points growing out of one root: two lit faces and a shaded one each, white-hot along the ridge and at the tip."""
    img = new()
    px = img.load()
    b, white = hx(base), hx("ffffff")
    # foot x, lean in degrees, length, half the width; the ones at the back come first
    for foot, lean, length, half in ((8.3, 6, 11.2, 2.1), (5.4, -50, 8.6, 1.9), (10.8, 52, 9.4, 1.9), (9.4, 27, 13.6, 2.2), (6.6, -17, 15.4, 2.5),
                                     (10.8, 8, 8.8, 1.7), (4.6, -33, 6.4, 1.6)):
        sx, sy = math.sin(math.radians(lean)), -math.cos(math.radians(lean))
        for y in range(N):
            for x in range(N):
                dx, dy = x + 0.5 - foot, y + 0.5 - 16
                along, across = dx * sx + dy * sy, -dx * sy + dy * sx
                wide = min(half, (length - along) * 0.30 + 0.35)
                if along < -1 or along > length or abs(across) > wide:
                    continue
                side = across / wide
                c = mix(b, white, 0.30) if side < -0.45 else shade(b, 0.62) if side > 0.42 else shade(b, 0.96)
                if -0.45 <= side < 0.0 and along > length * 0.36:
                    c = mix(b, white, 0.52)                       # the ridge
                if along > length - 2.4:
                    c = mix(b, white, 0.88 if side < 0.42 else 0.45)
                elif along < 2.2:
                    c = shade(c, 0.72)
                px[x, y] = rgba(c, 255)
    for x, y in ((4, 8), (12, 8), (7, 12)):                      # sparks, as in the blocks they grow from
        if px[x, y][3]:
            px[x, y] = mix(b, white, 0.86)
    return img


# ---- Clockwork Frostwood Gorge -------------------------------------------------------------------
BRASS = [hx("7d5f35"), hx("93723f"), hx("a5834b"), hx("b49258"), hx("c5a56c")]
BRONZE = [hx("754a34"), hx("8a5a3f"), hx("9b6848"), hx("aa7652"), hx("b98760")]        # the weathered copper of the pipes
PATINA = [hx("7d7a62"), hx("6f8573")]


def brass_plate(name: str, tones: list[Color] = BRASS) -> Image.Image:
    """One cast plate with a soft sheen running across it, lit like vanilla's block of copper."""
    img = new()
    px = img.load()
    rng = rng_for(name)
    worn = value_noise(rng, 8)
    for y in range(N):
        for x in range(N):
            sheen = 0.9 * math.sin((x + y) * math.pi / 15) - 0.45
            v = 2.0 + sheen + (worn[y][x] - 0.5) * 1.3 + rng.uniform(-0.35, 0.35)
            c = tones[max(1, min(3, round(v)))]
            rim = min(x, y) == 0, max(x, y) == 15
            px[x, y] = mix(c, tones[4], 0.6) if rim[0] and not rim[1] else mix(c, tones[0], 0.55) if rim[1] else c
    return img


def brass_pipe() -> dict[str, Image.Image]:
    """Side of the pipe (pixels 2-13 show), its collar and the open end. A soft light runs along the pipe and patina spots its shaded side."""
    lift = [0, 0, -1.1, -0.5, 0.1, 0.7, 1.1, 0.9, 0.5, 0.2, -0.1, -0.4, -0.8, -1.3, 0, 0]
    side, collar, top = new(), new(), new()
    rng = rng_for("brass_pipe")
    worn, green = value_noise(rng, 4), value_noise(rng, 8)
    px, cx, tp = side.load(), collar.load(), top.load()
    for y in range(N):
        for x in range(N):
            v = 2 + lift[x] * 0.9 + (worn[y][x] - 0.5) * 1.9 + (rng.random() - 0.5) * 0.7
            px[x, y] = BRONZE[max(0, min(4, round(v)))]
            if green[y][x] > 0.62 and rng.random() < 0.55:
                px[x, y] = mix(px[x, y], PATINA[rng.randrange(2)], 0.7)
            v = 2 + lift[x] * 0.5 + (rng.random() - 0.5) * 1.2 + (0.8 if y in (1, 14) else -0.7 if y in (0, 15) else 0)
            cx[x, y] = mix(BRASS[max(0, min(4, round(v)))], BRONZE[3], 0.35)
    for y in range(N):
        for x in range(N):
            rim = min(x, y, 15 - x, 15 - y)
            if rim < 4:
                c = 3 if rim == 1 and (x < 8 or y < 8) else 1 if rim == 3 else 2
                tp[x, y] = mix(BRASS[c if rng.random() < 0.8 else 2], BRONZE[3], 0.35)
            else:
                tp[x, y] = mix(hx("2b211b"), hx("46362a"), (rim - 4) / 3 * 0.2 + rng.random() * 0.35 + (0.5 if y > 10 else 0))
    return {"side": side, "collar": collar, "top": top}


def steam_vent() -> Image.Image:
    """The grate inside the mouth of a pipe."""
    img = new()
    px = img.load()
    rng = rng_for("steam_vent")
    for y in range(N):
        for x in range(N):
            px[x, y] = hx("2b211b") if y % 3 == 0 or rng.random() < 0.05 else BRONZE[1 if y % 3 == 1 else 0]
    return img


def clockwork_scrap() -> Image.Image:
    """A cog that lost a piece of its rim, and the end of a bent iron strip."""
    img = new()
    cog = set()
    for y in range(N):
        for x in range(N):
            dx, dy = x - 6, y - 6.5
            r, a = math.hypot(dx, dy), math.degrees(math.atan2(dy, dx)) % 360
            if not 15 < a < 80 and 2.1 < r < (6.7 if (a + 11) % 45 < 24 else 4.9):
                cog.add((x, y))
    iron = surfaces.pal("2b3138 434c56 66727e 8794a0 99a6b1 c9d3da")
    sweet_items.relief(img, cog, sweet_items.BRASS, 3)
    sweet_items.relief(img, sweet_items.shape("....###", "...####", "..####.", "######.", "#####..", ".###...", at=(8, 9)), iron, 2)
    put(img, [(12, 11)], iron[0])
    return img


# ---- Starlight Tinsel Canopy --------------------------------------------------------------------
def tinsel(name: str, base: str, hi: str) -> Image.Image:
    img = new()
    px = img.load()
    rng = rng_for(name)
    b, h = hx(base), hx(hi)
    for x0 in (1, 4, 7, 10, 13):
        phase = rng.random() * 6.28
        for y in range(N):
            x = int(round(x0 + math.sin(y * math.pi / 4 + phase) * 0.9)) % N
            px[x, y] = h if (y + x0) % 3 == 0 else b
            if rng.random() < 0.35:
                px[(x + rng.choice((-1, 1))) % N, y] = shade(b, 0.78)
    for _ in range(7):
        x, y = rng.randrange(N), rng.randrange(N)
        if px[x, y][3]:
            px[x, y] = hx("ffffff")
    return img


def starlight_lantern_fruit() -> Image.Image:
    img = new()
    put(img, [(7, y) for y in range(0, 5)] + [(8, 4)], hx("4a3a22"))
    put(img, [(9, 2), (10, 2), (10, 3), (11, 3)], hx("4f8f3a"))
    disc(img, 8, 10, 4.4, lambda dx, dy, t: mix(hx("fff8c8"), hx("ee9a1c"), t ** 1.4))
    put(img, [(6, 8), (7, 8), (6, 9)], hx("ffffff"))
    put(img, [(8, 6), (8, 14)], hx("c9771a"))
    return img


# ---- Midnight Astral Snowfield ------------------------------------------------------------------
def indigo_snow(k: int) -> Image.Image:
    """Snow under a night sky, with a flake that catches a star now and then."""
    img = strewn("indigo_snow_block", [hx("353a78"), hx("3b4082"), hx("41478b"), hx("494f96")])
    px = img.load()
    for x, y, c in (((4, 5, "dfe8ff"), (12, 11, "8fb4d8")), ((9, 3, "8fb4d8"),), ((3, 12, "d9cfa4"), (11, 6, "8fb4d8")), ())[k]:
        px[x, y] = hx(c)
    return img


def mirror_ice(k: int) -> Image.Image:
    """Dark, clear ice with a few short glints."""
    img = ice_grain("mirror_ice", [rgba(hx(c), 244) for c in ("54659a", "5a6ca2", "6173aa", "6a7db4")])
    glints(img, k)
    return img


def prism_crystal(name: str, hue: float) -> Image.Image:
    """Many small facets round one pastel hue; a crater mixes five of these. All of them grow paler towards the edge, where the next hue begins."""
    seeds, look = voronoi("prism_crystal_block", 13)
    img = new()
    px = img.load()
    for y in range(N):
        for x in range(N):
            i, edge = look(x + 0.5, y + 0.5)
            c = aurora_at(hue + (seeds[i][2] - 0.5) * 0.12)
            c = mix(c, hx("c4c4e8"), 0.18 + 0.62 * max(0.0, 1 - min(x, y, 15 - x, 15 - y) / 3.5))
            c = shade(c, (0.88, 1.0, 1.10, 0.95, 1.05)[i % 5])
            px[x, y] = rgba(mix(c, hx("ffffff"), 0.22) if edge < 0.45 else c, 205)
    for x, y in ((4, 5), (12, 10)):
        px[x, y] = rgba(mix(px[x, y], hx("ffffff"), 0.6), 225)
    return img


# Marks of no alphabet: a flake, a bough, a pair of gates, a star over hills.
RUNES = [["...#...", ".#.#.#.", "..###..", "#######", "..###..", ".#.#.#.", "...#..."],
         ["...#...", "#..#..#", ".#.#.#.", "..###..", "...#...", "...#...", "..###.."],
         ["#.....#", ".#...#.", "..#.#..", "...#...", "..#.#..", ".#...#.", "#.....#"],
         ["...#...", "..###..", "...#...", ".......", ".#...#.", "#.#.#.#", "...#..."]]


def runic_deepslate(k: int) -> Image.Image:
    img = stone_like("runic_deepslate", DEEPSLATE)
    px = img.load()
    glyph = {(x + 4, y + 4) for y, row in enumerate(RUNES[k]) for x, ch in enumerate(row) if ch == "#"}
    for (x, y) in glyph:
        for dx in (-1, 0, 1):
            for dy in (-1, 0, 1):
                p = (x + dx, y + dy)
                if p not in glyph and 0 <= p[0] < N and 0 <= p[1] < N:
                    px[p] = mix(px[p], hx("2a8aa8"), 0.55)
    for p in glyph:
        px[p] = hx("7ff4ff")
    for i in range(N):
        for p in ((i, 0), (0, i)):
            px[p] = shade(px[p], 1.15)
        for p in ((i, 15), (15, i)):
            px[p] = shade(px[p], 0.75)
    return img


def lantern_sheet(frame: str, glow: str, core: str) -> Image.Image:
    """Texture in the vanilla lantern UV layout (body, plates, cap, handle)."""
    img = new()
    px = img.load()
    f = hx(frame)
    fd, fl = shade(f, 0.68), shade(f, 1.28)
    g, gc = hx(glow), hx(core)
    for x in range(6):
        for y in range(2, 9):
            if x in (0, 5) or y in (2, 8):
                px[x, y] = fd if (x == 5 or y == 8) else f
            else:
                px[x, y] = gc if (x in (2, 3) and y in (4, 5, 6)) else g
    for x in range(6):
        for y in range(9, 15):
            px[x, y] = f if (x in (0, 5) or y in (9, 14)) else fd
    for x in range(1, 5):
        px[x, 0] = fl
        px[x, 1] = f
        for y in range(10, 14):
            px[x, y] = shade(f, 0.9)
    for yy, row in enumerate(["###", "#.#", "#.#", "###"]):
        for xx, ch in enumerate(row):
            if ch == "#":
                px[11 + xx, 1 + yy] = shade(f, 0.85)
    for yy, row in enumerate(["#.#", "###", "...", "...", "###", "#.#"]):
        for xx, ch in enumerate(row):
            if ch == "#":
                px[11 + xx, 6 + yy] = shade(f, 0.85)
    return img


WARM = [("fff6d8", "f8dc9a", "e0b164")] * 4
FESTIVE = [("f4b3a2", "dc5a4b", "a8372f"), ("fff6d8", "f8dc9a", "e0b164"), ("c6ecb0", "66b85c", "3d7d40"), ("fff6d8", "f8dc9a", "e0b164")]


def string_lights(colors: list[tuple[str, str, str]], item: bool = False) -> tuple[Image.Image, Image.Image]:
    """One sag of a wire, which meets the next block's at both ends, and four bulbs hanging from it."""
    wire, bulbs = new(), new()
    w, b = wire.load(), bulbs.load()
    drop, top, tall = (6, 3, 3) if item else (3, 1, 3)
    at = [top + round(drop * math.sin(math.pi * (x + 0.5) / N)) for x in range(N)]
    for x in range(N):
        for y in range(at[x], max(at[x], at[x - 1] if 0 < x <= N // 2 else 0, at[x + 1] if N // 2 <= x < N - 1 else 0) + 1):
            w[x, y] = hx("4b443c") if (x + y) % 3 else hx("5e564b")
    for (light, mid, low), x in zip(colors, (1, 5, 9, 13)):
        y = max(at[x], at[x + 1]) + 1
        w[x, y] = w[x + 1, y] = hx("39342f")
        for k in range(tall):
            b[x, y + 1 + k], b[x + 1, y + 1 + k] = hx(light if k < tall - 1 else mid), hx(mid if k < tall - 1 else low)
    return wire, bulbs


def lantern_item(frame: str, glow: str, core: str) -> Image.Image:
    return from_mask([
        "................",
        "......aaaa......",
        "......a..a......",
        ".....cccccc.....",
        "......cccc......",
        "....ffffffff....",
        "....fggggggd....",
        "....fgGGGGgd....",
        "....fgGGGGgd....",
        "....fgGGGGgd....",
        "....fggggggd....",
        "....fddddddd....",
        ".....cccccc.....",
        "................",
        "................",
        "................",
    ], {"a": shade(hx(frame), 0.8), "c": shade(hx(frame), 0.7), "f": hx(frame), "d": shade(hx(frame), 0.62),
        "g": hx(glow), "G": hx(core)})


# ---- Frozen Toybox Valley -----------------------------------------------------------------------
LETTERS = {
    "A": ["..###..", ".##.##.", "##...##", "##...##", "#######", "##...##", "##...##", "##...##", "##...##"],
    "B": ["######.", "##...##", "##...##", "######.", "######.", "##...##", "##...##", "##...##", "######."],
    "C": [".#####.", "##...##", "##.....", "##.....", "##.....", "##.....", "##.....", "##...##", ".#####."],
    "D": ["#####..", "##..##.", "##...##", "##...##", "##...##", "##...##", "##...##", "##..##.", "#####.."],
}


TOY_PAINT = {"red": "b3301f", "blue": "2f5ca6", "yellow": "dba52a", "green": "3d7a3a"}


def serif(ch: str, u: float, v: float) -> bool:
    """A bold serif letter in the unit square, as it is stencilled on wooden alphabet blocks."""
    def ring(cx, cy, rx, ry, ix, iy):
        x, y = u - cx, v - cy
        return (x / rx) ** 2 + (y / ry) ** 2 <= 1 and (x / ix) ** 2 + (y / iy) ** 2 >= 1
    if ch == "A":
        left, right = 0.45 - 0.36 * v, 0.50 + 0.36 * v
        foot = v > 0.91 and (u < 0.32 or u > 0.60)
        return foot or left <= u <= left + 0.11 or right - 0.10 <= u <= right + 0.12 or (0.58 < v < 0.68 and left < u < right)
    stem = 0.14 <= u <= 0.36 or (u < 0.42 and (v < 0.08 or v > 0.92))
    if ch == "B":
        return stem or (u > 0.30 and (ring(0.42, 0.26, 0.42, 0.27, 0.20, 0.17) or ring(0.42, 0.74, 0.52, 0.27, 0.28, 0.17)))
    if ch == "C":
        return (ring(0.54, 0.50, 0.50, 0.50, 0.27, 0.40) and not (u > 0.66 and 0.34 < v < 0.68)) or (0.84 < u < 0.94 and (0.06 < v < 0.34 or 0.68 < v < 0.82))
    return stem or (u > 0.30 and ring(0.36, 0.50, 0.60, 0.50, 0.36, 0.40))


def toy_face(name: str, paint: str, ch: str, size: int) -> Image.Image:
    """Bare oak with a painted frame and letter, both rubbed away at the corners. Three blocks wide for the giant ones."""
    wood = Image.new("RGBA", (size, size))
    px = wood.load()
    rng = rng_for(name)
    for y in range(size):
        board = y // 4
        for x in range(size):
            c = shade(hx("a9874f"), 0.88 + 0.10 * ((x * 5 // 3 + board * 11) % 7) / 6 + 0.05 * rng.random())
            if y % 4 == 3:
                c = shade(c, 0.74)
            elif x == (board * 19 + 7) % size:
                c = shade(c, 0.80)
            px[x, y] = c
    big = size > N
    inset, width, corner = (2, 4, 3) if big else (1, 1, 1)
    colour = hx(TOY_PAINT[paint])
    worn = [value_noise(rng, 4 if big else 8) for _ in range(9)]
    for y in range(size):
        for x in range(size):
            edge = min(x, y, size - 1 - x, size - 1 - y)
            other = sorted((min(x, size - 1 - x), min(y, size - 1 - y)))[1]
            frame = inset <= edge < inset + width or (inset + width <= edge and edge + other < 2 * (inset + width) + corner - 1)
            if big:
                letter = 12 <= x < 37 and 11 <= y < 38 and serif(ch, (x - 11.5) / 25, (y - 10.5) / 27)
            else:
                letter = 4 <= x < 11 and 4 <= y < 13 and LETTERS[ch][y - 4][x - 4] == "#"
            if not (frame or letter):
                continue
            rub = worn[(y // N) * 3 + x // N][y % N][x % N] * 0.6 + rng.random() * 0.4
            if big and rub > (0.60 if edge <= inset else 0.70 if frame else 0.80):
                continue
            under = sum(px[x, y][:3]) / (3 * 128)            # the boards still show through the paint
            px[x, y] = shade(colour, max(0.62, min(1.08, 0.42 + 0.58 * under)) * (0.94 + 0.10 * rng.random()))
    return wood


# ---- Gift Tundra / Glacier / Caverns ------------------------------------------------------------
def holly() -> Image.Image:
    img = foliage("holly_bush", [hx("12361c"), hx("1d4f2a"), hx("2a6638"), hx("41824c")], 34)
    rng = rng_for("holly_berries")
    for _ in range(4):
        x, y = rng.randrange(1, 14), rng.randrange(1, 14)
        put(img, [(x + 1, y), (x, y + 1)], hx("a8242e"))
        put(img, [(x + 1, y + 1)], hx("7a1a24"))
        put(img, [(x, y)], hx("cf5a58"))
    return img


def decorated_spruce(name: str, lights: list[str], baubles: bool) -> Image.Image:
    img = foliage(name, [hx("10281a"), hx("1a3b27"), hx("245034"), hx("2f6643")], 58, NEEDLES)
    px = img.load()
    spots = [(3, 3), (11, 2), (7, 7), (2, 11), (13, 10), (8, 13), (12, 6)]
    for i, (x, y) in enumerate(spots):
        c = hx(lights[i % len(lights)])
        if baubles and i % 2 == 0:
            put(img, [(x, y), (x + 1, y), (x, y + 1), (x + 1, y + 1)], c)
            put(img, [(x, y)], shade(c, 1.6))
            put(img, [(x + 1, y + 1)], shade(c, 0.65))
        else:
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                p = ((x + dx) % N, (y + dy) % N)
                px[p] = mix(px[p] if px[p][3] else hx("1a3b27"), c, 0.45)
            px[x, y] = shade(c, 1.25)
    return img


def aurora_moss(hue: str | None) -> Image.Image:
    """Dark teal moss full of shining spores, with a tuft of another hue that dies away before the edge."""
    pal = {"teal": ("256a69", "2c7774", "33847f", "3b928b", "8ff0dc"), "green": ("2f6a3e", "387845", "42864b", "4d9552", "b8ef7e"),
           "blue": ("2b5f80", "316b8e", "38789c", "4086aa", "9fdcf6")}
    base = strewn("aurora_moss", [hx(c) for c in pal["teal"][:4]], 58)
    img, px = base, base.load()
    rng = rng_for("aurora_moss_spores")
    spots = [((x + rng.randrange(3)) % N, (y + rng.randrange(3)) % N) for x in range(0, N, 4) for y in range(0, N, 4)]
    rng.shuffle(spots)
    for i, (x, y) in enumerate(spots[:11]):
        for dx, dy in ((1, 0), (0, 1), (-1, 0), (0, -1)) if i < 7 else ():
            px[(x + dx) % N, (y + dy) % N] = mix(hx(pal["teal"][3]), hx(pal["teal"][4]), 0.38)
        px[x, y] = mix(hx(pal["teal"][4]), hx("ffffff"), 0.35) if i < 7 else mix(hx(pal["teal"][3]), hx(pal["teal"][4]), 0.7)
    if hue:
        nz = value_noise(rng_for("aurora_moss_" + hue), 4)
        cx, cy = {"green": (6.2, 8.8), "blue": (9.0, 6.4)}[hue]
        low, high = sum(hx(pal["teal"][1])[:3]), sum(hx(pal["teal"][4])[:3])
        for y in range(N):
            for x in range(N):
                inside = max(0.0, 1.55 - math.hypot(x - cx, (y - cy) * 1.15) / 5.2 + (nz[y][x] - 0.5) * 1.3) * min(1, min(x, y, 15 - x, 15 - y) / 2)
                tone = min(1.0, max(0.0, (sum(px[x, y][:3]) - low) / (high - low)))
                px[x, y] = mix(px[x, y], mix(hx(pal[hue][1]), hx(pal[hue][4]), tone), 0.8 * min(1.0, inside))
    return img


# ---- items --------------------------------------------------------------------------------------
def shard_tones(base: str) -> dict[str, Color]:
    """Six tones of one hue for a shard, a (its rim) to f (where it gleams)."""
    return dict(zip("abcdef", (shade(hx(base), f) for f in (0.42, 0.62, 0.82, 1.04, 1.32, 1.74))))


def shard(base: str) -> Image.Image:
    """A splinter with a sharp end and a chip beside it: a lit face above the ridge, two shaded ones below, and a gleam that breaks off twice."""
    return from_mask([
        "................",
        "...........bb...",
        "..........bfb...",
        ".........bfeca..",
        ".......bbfedca..",
        "......bfeeddca..",
        ".....beeeddca...",
        "....bfeedddca...",
        "...bffedddca....",
        "..beeedddcca....",
        "..beedddcca..b..",
        ".bfeddccca..bfb.",
        ".beddccca..beeca",
        ".bddcca...bfddca",
        ".baaaa....bdcca.",
        "...........aaa..",
    ], shard_tones(base))


def coral_shard(base: str) -> Image.Image:
    """A broken twig of coral with three blunt arms."""
    return from_mask([
        "................",
        "...........bb...",
        "....bb....bfeb..",
        "...bfeb...bedca.",
        "...bedca.bfdca..",
        "...beddcbeddca..",
        "....bcddeddca...",
        ".....bceddca.bb.",
        "......beddcabfeb",
        ".....bfedddcedca",
        ".....beddcddcca.",
        "....bfddcaaaaa..",
        "...bfeddca......",
        "...bedcca.......",
        "....baaa........",
        "................",
    ], shard_tones(base))


def peppermint_bark() -> Image.Image:
    """A slab of white chocolate on dark, broken in two, with crushed candy cane in it."""
    img = new()
    white = surfaces.pal("9a8a80 b8a99e d5cbc0 e4dcd3 eee8e0 f8f3ea")
    sweet_items.slab(img, [(3, 1.4), (14, 2.4), (15, 6), (11.4, 9), (8, 7.4), (2, 7)], 2, white, sweet_items.CHOCO, 1)
    sweet_items.slab(img, [(1, 10.4), (5, 9), (8.4, 10.6), (6.6, 13), (2, 13)], 2, white, sweet_items.CHOCO, 2)
    for x, y, tone in ((6, 3, 4), (7, 3, 3), (6, 4, 2), (11, 4, 3), (12, 4, 4), (11, 5, 2), (8, 6, 3), (9, 6, 2), (4, 5, 3), (5, 5, 2), (4, 11, 3), (5, 11, 2)):
        img.putpixel((x, y), sweet_items.RED[tone])
    return img


def fair_token() -> Image.Image:
    img = new()
    disc(img, 7.5, 7.5, 6.4, lambda dx, dy, d: hx("fff3b0") if (dx < -2 and dy < -2) else mix(hx("f2c230"), hx("b07a12"), d))
    disc(img, 7.5, 7.5, 4.2, lambda dx, dy, d: mix(hx("d8243a"), hx("9e1426"), d))
    star = [(7, 4), (8, 4), (7, 5), (8, 5), (5, 6), (6, 6), (7, 6), (8, 6), (9, 6), (10, 6), (6, 7), (7, 7), (8, 7), (9, 7),
            (6, 8), (7, 8), (8, 8), (9, 8), (5, 9), (6, 9), (9, 9), (10, 9), (5, 10), (10, 10)]
    put(img, star, hx("fff6d6"))
    put(img, [(3, 4), (4, 3)], hx("ffffff"))
    return img


def mug(filled: bool) -> Image.Image:
    img = from_mask([
        "................",
        "................",
        "................",
        "................",
        "...aaaaaaaaa....",
        "...bccccccdb....",
        "...bbbbbbbbbee..",
        "...bbbbbbbbb..e.",
        "...bbwbwbwbb..e.",
        "...bwbwbwbwb..e.",
        "...bbbbbbbbbee..",
        "...bbbbbbbbb....",
        "....bbbbbbb.....",
        "....fffffff.....",
        "................",
        "................",
    ], {"a": hx("f6f2ea"), "b": hx("c8343c"), "c": hx("9e1f2a"), "d": hx("9e1f2a"), "e": hx("a8262f"),
        "w": hx("e6cfc4"), "f": hx("7d1820")})
    px = img.load()                                                 # round: the light falls on its left shoulder
    for y in range(6, 14):
        for x in range(3, 12):
            if px[x, y][3]:
                k = (0.98, 1.10, 1.14, 1.08, 1.02, 0.97, 0.91, 0.84, 0.76)[x - 3] * (1.03 - 0.015 * (y - 6))
                px[x, y] = tuple(min(255, round(v * k)) for v in px[x, y][:3]) + (255,)
    if filled:
        put(img, [(4, 5), (5, 5), (6, 5), (7, 5), (8, 5), (9, 5), (10, 5)], hx("6b3a1e"))
        put(img, [(5, 5), (8, 5)], hx("8a5230"))
        put(img, [(6, 4), (7, 4)], hx("ffffff"))  # marshmallow
        put(img, [(5, 1), (6, 2), (8, 0), (8, 2), (9, 1)], hx("ffffff", 150))  # steam
    else:
        put(img, [(4, 5), (5, 5), (6, 5), (7, 5), (8, 5), (9, 5), (10, 5)], hx("5a1218"))
    return img


def crystal_berries() -> Image.Image:
    """Three berries on a twig with one leaf."""
    return from_mask([
        "................",
        "..........gh....",
        "....hii..gh.....",
        "...hiihhgh......",
        "...ghh.ghgbcc...",
        "....g.gh.bdedb..",
        "..bcc.g..cddcb..",
        ".bdedbg..bccba..",
        ".cddcb.bccabb...",
        ".bccbabdedb.....",
        "..bba.cddcba....",
        "......bccbba....",
        ".......bbba.....",
        "................",
        "................",
        "................",
    ], inks("abcdeghi", "0e3a48 14505f 2a7f92 58b4c0 b4e4e4 1d3822 295230 3f6f40"))


def starlight_fruit_item() -> Image.Image:
    """Round and golden under a star of green leaves, with a paler star that shines through its skin."""
    return from_mask([
        "................",
        ".......ss.......",
        "....gg.sG.gg....",
        "...bgGGgGGGgb...",
        "..bcdgGGGGgdcb..",
        ".bcdeegGgGeedcb.",
        ".bdefeegeeeddcb.",
        ".cdeffeeefeddca.",
        ".cdeffeeffeddca.",
        ".cdeeeeffffedca.",
        ".bdeeeeeffddcba.",
        ".bcdeeedefdccba.",
        "..bcdddddddcba..",
        "...bbccccccba...",
        ".....aaaaaa.....",
        "................",
    ], inks("abcdefsgG", "6b360d 8a4a12 b86a16 d99a28 eec05c f8e6a4 4a3a1c 2f5a2c 55853f"))


def hot_cocoa_bucket() -> Image.Image:
    return from_mask([
        "................",
        "....aaaaaaaa....",
        "...a........a...",
        "...a........b...",
        "...aaaaaaaaab...",
        "..accffcccccb...",
        "..accccfcccccb..",
        "..abbbbbbbbbbb..",
        "...ammmmmmmmb...",
        "...ammmmmmmmb...",
        "....ammmmmmb....",
        "....ammmmmmb....",
        "....ammmmmmb....",
        ".....abbbbb.....",
        "................",
        "................",
    ], {"a": hx("eef2f6"), "b": hx("7d8590"), "m": hx("c6ccd4"), "c": hx("6b3a1f"), "f": hx("e2c29a")})


# --------------------------------------------------------------------------- main
def main() -> None:
    blocks: dict[str, Image.Image] = {}
    for i, hue in enumerate(("6fe3ea", "f0bf5a", "bd7cf0")):
        glint = from_mask([".......", "...a...", "...m...", ".amWma.", "...m...", "...a..."] if i == 2 else
                          ["...a...", "...a...", "...m...", "aamWmaa", "...m...", "...a...", "...a..."],
                          {"a": shade(hx(hue), 0.86), "m": shade(hx(hue), 1.25), "W": hx("ffffff")})
        save(glint.crop((0, 0, 7, 7)), "particle", f"aurora_glint_{i}")
    # the gold dust of a Solstice Glade: three soft little stars, warm from the heart to the tips
    for i, rows in enumerate(([".......", "...t...", "...g...", ".tgWgt.", "...g...", "...t...", "......."],
                              ["...t...", "...g...", "..ogo..", "tggWggt", "..ogo..", "...g...", "...t..."],
                              [".......", ".......", "...o...", "..oWo..", "...o...", ".......", "......."])):
        save(from_mask(rows, {"t": hx("c98a2c"), "g": hx("f2b944"), "o": hx("dd9c36"), "W": hx("ffe9a8")}).crop((0, 0, 7, 7)), "particle", f"heaven_dust_{i}")
    # and the spun sugar that drifts between the cloud reefs
    for i, rows in enumerate(([".......", "...a...", "..amb..", ".amWm..", "..bma..", "...a...", "......."], [".......", ".......", "..am...", "..mWa..", "...a...", ".......", "......."])):
        save(from_mask(rows, {"a": hx("e39ac0"), "m": hx("f2bcd6"), "b": hx("d487b0"), "W": hx("fff0f6")}).crop((0, 0, 7, 7)), "particle", f"sugar_dust_{i}")
    blocks["aurora_star_ore_specks"] = ore_specks()
    blocks["aurora_star_ore_shadow"] = ore_shadow("626264")
    blocks["deepslate_aurora_star_ore_shadow"] = ore_shadow("333338")
    blocks["aurora_star_block"] = aurora_block_v2()

    for color, base, ribbon in [("red", "c8202f", "f2c335"), ("green", "2f8a35", "f2c335"),
                                ("blue", "2a4fb0", "f2c335"), ("gold", "e6b422", "d8243a")]:
        for face, img in gift(f"{color}_gift", base, ribbon).items():
            blocks[f"{color}_gift_block_{face}"] = img

    # Candy Cane & Gingerbread Canyon
    blocks["peppermint_log"] = diagonal_stripes("peppermint_log", hx("b2333c"), hx("e6e1d8"), 8, 4)
    blocks["peppermint_log_top"] = peppermint_log_top()
    sp = stripped_peppermint()
    blocks["stripped_peppermint_log"], blocks["stripped_peppermint_log_top"] = sp["side"], sp["top"]
    blocks["peppermint_planks"] = planks("peppermint_planks", hx("e9a3b4"))
    blocks["peppermint_leaves"] = foliage("peppermint_leaves", [hx("9c4257"), hx("c4647b"), hx("dd8fa3"), hx("efd0d7")], 48)
    blocks["candy_cane_block"] = diagonal_stripes("candy_cane_block", hx("b2333c"), hx("e6e1d8"), 8, 4, flip=True)
    blocks["white_icing_block"] = white_icing_block()
    for c, (base, streak) in FLAVOURS.items():
        blocks[f"small_{c}_lollipop"], blocks[f"small_{c}_lollipop_glow"] = small_lollipop(base, streak)
        save(lollipop_item(base, streak), "item", f"small_{c}_lollipop")
        save(lollipop_upright(base, streak), "item", f"small_{c}_lollipop_upright")
    cs = candy_stick()
    blocks["candy_stick"], blocks["candy_stick_top"] = cs["side"], cs["top"]
    blocks["candy_cane_sprout"] = candy_cane_sprout()
    save(candy_cane_item(), "item", "candy_cane_sprout")
    save(candy_cane_upright(), "item", "candy_cane_sprout_upright")
    blocks["peppermint_toadstool"] = peppermint_toadstool()
    blocks["frosted_fern"] = frosted_fern()
    ic = icing()
    blocks["icing_snow_side"] = ic["side"]

    # Gingerbread & Hot Cocoa Canyon
    wf = wafer()
    blocks["wafer_block"], blocks["wafer_block_top"] = wf["side"], wf["top"]
    blocks["chocolate_bricks"] = chocolate_bar("chocolate_bricks")
    blocks["cracked_chocolate_bricks"] = chocolate_bar("cracked_chocolate_bricks", cracked=True)
    blocks["icing_drip"] = icing_drip()

    # Shattered Ornament Peaks
    for color, base in [("red", "dc2c3c"), ("orange", "ee7f26"), ("gold", "f0c030"), ("green", "2fa850"), ("light_blue", "4cb8ee"),
                        ("blue", "3560dc"), ("purple", "9440cc"), ("pink", "ee7cb4"), ("white", "eaf2f6")]:
        blocks[f"{color}_ornament_glass"] = ornament_glass(f"{color}_ornament_glass", base)
    blocks["ornament_cap"] = brass_plate("ornament_cap", [hx("c08a2e"), hx("dba93e"), hx("ebc154"), hx("f5d676"), hx("fdf0b4")])
    blocks["crystal_berry_bush"] = crystal_berry_bush()
    for color, base in [("ruby", "e0283c"), ("emerald", "35c44f"), ("ice", "52c4e6"), ("gold", "f6ae34")]:
        for face, light in (("", 1.0), ("_front", 0.91), ("_side", 0.78)):
            blocks[f"{color}_solstice_crystal_block{face}"] = solstice_crystal(f"{color}_solstice", base, light)
        blocks[f"{color}_crystal_cluster"] = crystal_cluster(f"{color}_cluster", base)

    # Clockwork Frostwood Gorge
    bp = brass_pipe()
    blocks["brass_pipe"], blocks["brass_pipe_collar"], blocks["brass_pipe_top"] = bp["side"], bp["collar"], bp["top"]
    blocks["steam_vent_top"] = steam_vent()
    blocks["fairy_light_spruce_leaves"] = decorated_spruce("fairy_light_spruce_leaves",
                                                           ["ff5a5a", "ffd84a", "6ad1ff", "7dff8a", "ff8af0"], False)

    # Starlight Tinsel Canopy
    blocks["gold_tinsel_vine"] = tinsel("gold_tinsel_vine", "e0b33c", "fff0a8")
    blocks["silver_tinsel_vine"] = tinsel("silver_tinsel_vine", "b9c4d0", "ffffff")
    blocks["starlight_lantern_fruit"] = starlight_lantern_fruit()
    blocks["frost_poinsettia"] = frost_poinsettia()

    # Midnight Astral Snowfield
    for k, hue in enumerate((0.976, 0.0, 0.247, 0.647, 0.753)):         # lilac, rose, gold, teal, sky
        name = "prism_crystal_block" + (f"_{k}" if k else "")
        blocks[name] = prism_crystal(name, hue)
    four(blocks, "runic_deepslate", runic_deepslate)
    blocks["star_lantern"] = lantern_sheet("b88f42", "f6d58c", "fff3cf")

    # Frozen Toybox Valley
    for paint, ch in (("red", "A"), ("blue", "B"), ("yellow", "C"), ("green", "D")):
        blocks[f"toy_block_{ch.lower()}"] = toy_face(f"toy_block_{ch}", paint, ch, N)
    for paint, letters in (("red", "ACD"), ("blue", "ABD"), ("yellow", "BC")):
        for ch in letters:
            blocks[f"giant_toy_{paint}_{ch.lower()}"] = toy_face(f"giant_toy_{paint}_{ch}", paint, ch, 3 * N)
    for color, base in [("red", "c8333a"), ("blue", "3462c0"), ("yellow", "e8b830"), ("cream", "eedcb8")]:
        blocks[f"{color}_toy_planks"] = planks(f"{color}_toy_planks", hx(base))

    # Gift Tundra / Glacier / Caverns / Cloud
    blocks["holly_bush"] = holly()
    blocks["ornament_spruce_leaves"] = decorated_spruce("ornament_spruce_leaves", ["d8243a", "e6b422", "2a6fe0"], True)
    blocks["ice_lantern"] = lantern_sheet("86b4d6", "bfe6f2", "f4fcff")
    for name, colors in (("string_lights", WARM), ("colored_string_lights", FESTIVE)):
        blocks["string_lights_wire"], blocks[name] = string_lights(colors)
        save(Image.alpha_composite(*string_lights(colors, True)), "item", name)
    blocks["aurora_moss_block"] = aurora_moss(None)
    blocks["aurora_moss_block_1"] = aurora_moss("green")
    blocks["aurora_moss_block_2"] = aurora_moss("blue")
    blocks["cryo_glowstone"] = cryo_glowstone()
    sys.modules["gen_textures"] = sys.modules[__name__]
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import tale_textures
    tale_textures.draw(blocks)
    blocks |= {name: draw() for name, draw in surfaces.PAINT.items() if name not in surfaces.ELSEWHERE}
    import sweets
    sweets.draw(blocks, save, OUT, VANILLA)
    import camps
    import ghost
    camps.draw(blocks)
    ghost.draw(blocks)
    __import__("cotton").draw(blocks, save, VANILLA, OUT)

    for name, img in blocks.items():
        save(img, "block", name)

    for fluid, pal in (("hot_cocoa", None), ("thermal_spring", tale_textures.SPRING), ("cauldron_spring", tale_textures.CAULDRON)):
        for kind, img, frametime in zip(("still", "flow"), cocoa_frames(pal), (3 if pal else 2, 1)):
            path = os.path.join(OUT, "block", f"{fluid}_{kind}.png")
            img.save(path)
            with open(path + ".mcmeta", "w", encoding="utf-8", newline="\n") as f:
                json.dump({"animation": {"frametime": frametime} if frametime > 1 else {}}, f, indent=2)
                f.write("\n")

    items: dict[str, Image.Image] = {
        "raw_aurora_star": raw_aurora(),
        "aurora_star_ingot": ingot(),
        "ruby_solstice_shard": shard("d9253c"),
        "emerald_solstice_shard": shard("27c25a"),
        "ice_solstice_shard": shard("4fd6f0"),
        "gold_solstice_shard": shard("f0b52a"),
        "clockwork_scrap": clockwork_scrap(),
        "peppermint_bark": peppermint_bark(),
        "crystal_berries": crystal_berries(),
        "starlight_fruit": starlight_fruit_item(),
        "hot_cocoa_bucket": hot_cocoa_bucket(),
        "ice_lantern": lantern_item("86b4d6", "bfe6f2", "f4fcff"),
        "star_lantern": lantern_item("b88f42", "f6d58c", "fff3cf"),
        "spectral_lantern": lantern_item("7d9f9b", "a4ece0", "f0fffa"),
        "aurora_light_chart": ghost.chart(),
        "festive_fair_token": fair_token(),
        "empty_mug": mug(False),
        "hot_cocoa_mug": mug(True),
    }
    for name, img in items.items():
        save(img, "item", name)
    for name, img in effects.icons().items():
        img.save(os.path.join(OUT, "mob_effect", name + ".png"))
    print(f"wrote {len(blocks) + 2} block textures + {len(items)} item textures to {OUT}")


if __name__ == "__main__":
    sys.exit(main())
