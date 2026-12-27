"""Textures of the Candlelit Waxwood, the Music-Box Glade and the Patchwork Downs. Called by tale_textures.py."""
from __future__ import annotations

import json
import math
import os
import random

from PIL import Image

from gen_textures import (N, OUT, Color, foliage, from_mask, hx, lantern_item, lantern_sheet, mix, new, planks, put, rng_for, save, shade, strewn, value_noise)
from tale_textures import grain


# --------------------------------------------------------------------------- 4. Candlelit Waxwood
WAX = [hx("c3a878"), hx("d3ba8b"), hx("dfc99d"), hx("e8d6b0"), hx("f0e3c6")]
CRIMSON = [hx("6f1f24"), hx("82272b"), hx("943134"), hx("a53d3e"), hx("b54d4b")]
GOLDWAX = [hx("a87c2c"), hx("bd8f36"), hx("cea245"), hx("dcb55a"), hx("e8c878")]


def wax_drip(tones: list[Color], kind: str) -> Image.Image:
    """Wax that ran down and set. sheet = covers the whole side, edge = the tongues it ends in, cone = a drop hanging free, cone_top = its root."""
    img = new()
    px = img.load()
    rng = rng_for("wax_drip")
    lengths = (13, 9, 7, 11, 15, 12, 6, 8, 12, 10, 5, 9, 14, 11, 7, 10)
    for x in range(N):
        for y in range(N):
            k = 3 if (x * 5) % 7 < 3 else 2
            c = tones[max(0, min(4, k + (1 if x % 4 == 1 else -1 if x % 4 == 3 else 0) - (rng.random() < 0.12)))]
            if kind == "edge":
                if y >= lengths[x]:
                    continue
                if y == lengths[x] - 1:
                    c = tones[4 if x % 3 else 3]
            elif kind.startswith("cone"):
                t = (y + (0 if kind == "cone_top" else 16)) / 32
                half = 7.4 * (1 - t) ** 1.1 + 0.4 + (((x * 7) % 5) - 2) * 0.35 * (1 - t)
                if abs(x - 7.5) > half:
                    continue
                c = tones[max(0, min(4, 3 - int(abs(x - 7.5) > half - 1.2) - (x % 3 == 2) + (x % 4 == 1)))]
            px[x, y] = c
    return img


FIRE = [hx("a8371a"), hx("cf5a1f"), hx("e8822c"), hx("f3a840"), hx("f9cc66"), hx("fdeaa8")]


def fire_noise(name: str, frames: int):
    """Soft streaks that climb a whole number of times through the picture in one round of the film."""
    rng = random.Random(name)
    grid = [[rng.random() for _ in range(8)] for _ in range(8)]

    def at(x: float, y: float) -> float:
        gx, gy = x / 2, y / 2
        i, j, u, v = math.floor(gx), math.floor(gy), gx % 1, gy % 1
        cell = lambda a, b: grid[b % 8][a % 8]  # noqa: E731
        return (cell(i, j) * (1 - u) + cell(i + 1, j) * u) * (1 - v) + (cell(i, j + 1) * (1 - u) + cell(i + 1, j + 1) * u) * v
    return at


def fire_body(frames: int = 24) -> list[Image.Image]:
    """The heart of a large fire. It joins itself on every side, so flames of any size can be built of it."""
    noise, out = fire_noise("fire_body", frames), []
    for f in range(frames):
        img = Image.new("RGBA", (N, N))
        for y in range(N):
            for x in range(N):
                v = noise(x, y + 16 * f / frames)
                img.load()[x, y] = FIRE[5 if v > 0.50 else 4 if v > 0.27 else 3]
        out.append(img)
    return out


def fire_tongues(frames: int = 24) -> list[Image.Image]:
    """Where a fire ends: three tongues that lick up, lean over and draw back, bright inside and red at their edges."""
    noise, out = fire_noise("fire_tongues", frames), []
    tongues = ((3.0, 4.6, 12.5, 1, 0.0), (8.6, 4.8, 15.5, 2, 2.1), (13.8, 4.4, 11.0, 1, 4.0))
    for f in range(frames):
        turn = 2 * math.pi * f / frames
        img = Image.new("RGBA", (N, N), (0, 0, 0, 0))
        for y in range(N):
            up = N - 1 - y
            for x in range(N):
                best = 0.0
                for c, wide, tall, beat, phase in tongues:
                    h = tall * (0.80 + 0.20 * math.sin(turn * beat + phase))
                    if up >= h:
                        continue
                    lean = 1.6 * math.sin(turn + phase * 1.7) * (up / N) ** 1.3
                    d = abs((x + 0.5 - c - lean + N / 2) % N - N / 2)
                    half = wide * (1 - up / h) ** 0.75
                    if d < half:
                        best = max(best, min(1.0, (1 - d / half) * 0.9 + 0.25) * (1 - 0.62 * up / h))
                if best > 0.0:
                    v = best + 0.28 * (noise(x, y + 16 * f / frames) - 0.5)
                    img.load()[x, y] = FIRE[5 if v > 0.74 else 4 if v > 0.58 else 3 if v > 0.43 else 2 if v > 0.29 else 1 if v > 0.16 else 0]
        out.append(img)
    return out


def film(frames: list[Image.Image], name: str, ticks: int) -> None:
    w, h = frames[0].size
    strip = Image.new("RGBA", (w, h * len(frames)))
    for i, f in enumerate(frames):
        strip.paste(f, (0, i * h))
    path = os.path.join(OUT, "block", name + ".png")
    strip.save(path)
    with open(path + ".mcmeta", "w", encoding="utf-8", newline="\n") as f:
        json.dump({"animation": {"frametime": ticks}}, f, indent=2)
        f.write("\n")


def taper_flames() -> list[Image.Image]:
    """The flame of a small candle in four frames; it stands in the lower middle of its texture."""
    a, b, c, d = FIRE[1], FIRE[2], FIRE[4], FIRE[5]
    shapes = [["..a.", ".ab.", ".bca", "abca", "bcdb", "bddb", ".cc."], [".a..", ".ba.", "abb.", "acba", "bdcb", "bddb", ".cc."],
              ["....", "..a.", ".ab.", "abca", "bdcb", "bddb", ".cc."], [".a..", ".aa.", ".bba", "abca", "bcdb", "bddb", ".cc."]]
    out = []
    for rows in shapes:
        img = new()
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                if ch != ".":
                    img.load()[6 + x, 9 + y] = {"a": a, "b": b, "c": c, "d": d}[ch]
        out.append(img)
    return out


def holly_vines() -> Image.Image:
    img = new()
    dark, mid, light, stem = hx("23452b"), hx("33603a"), hx("4a7c4c"), hx("4b4030")
    red, bright = hx("a62b30"), hx("cf4b48")
    rng = rng_for("holly_vines")
    for x0, phase in ((2, 0), (7, 2), (12, 4)):                          # three stems that go on in the next block
        for y in range(N):
            x = x0 + round(1.3 * math.sin((y + phase) * math.pi / 8))
            put(img, [(x % N, y)], stem)
            if (y + phase) % 3 != 1:
                side = 1 if (y + phase) % 6 < 3 else -1
                leaf = [(x + side, y), (x + 2 * side, y), (x + side, (y + 1) % N), (x + 2 * side, (y - 1) % N)]
                for k, (a, b) in enumerate(leaf):
                    put(img, [(a % N, b % N)], (light, mid, dark, mid)[(k + rng.randrange(2)) % 4])
    for x, y in ((4, 3), (10, 6), (1, 9), (13, 12), (7, 14)):
        put(img, [(x, y), (x + 1, y), (x, (y + 1) % N)], red)
        put(img, [(x, y)], bright)
    return img


def seal(img: Image.Image, cx: int, cy: int) -> None:
    for y in range(-2, 3):
        for x in range(-2, 3):
            if abs(x) + abs(y) < 4:
                put(img, [(cx + x, cy + y)], CRIMSON[3 if x + y < 0 else 2 if x + y < 2 else 1])
    put(img, [(cx, cy), (cx - 1, cy), (cx, cy - 1)], CRIMSON[1])


def crate() -> dict[str, Image.Image]:
    wood = hx("8f6b45")
    side = planks("wax_crate_side", wood)
    for x in range(N):
        for y in (0, 1, 14, 15):
            side.load()[x, y] = shade(hx("6f5135"), 1.08 if y in (0, 14) else 0.9)
    top = planks("wax_crate_top", wood)
    for i in range(N):
        for a, b in ((i, 0), (i, 15), (0, i), (15, i)):
            top.load()[a, b] = shade(hx("6f5135"), 1.0)
    for x in range(N):                                                    # wax along the joint
        if (x * 3) % 7 < 5:
            put(side, [(x, 2)], WAX[2 + (x % 3 == 0)])
        if (x * 5) % 9 < 3:
            put(side, [(x, 3)], WAX[1])
    lid = top.copy()
    for i in range(1, 15):
        put(lid, [(i, 7), (7, i)], WAX[3])
        put(lid, [(i, 8), (8, i)], WAX[1])
    seal(lid, 7, 7)
    opened = top.copy()
    for y in range(3, 13):
        for x in range(3, 13):
            opened.load()[x, y] = hx("2c2118") if 3 < x < 12 and 3 < y < 12 else hx("5c432c")
    return {"side": side, "bottom": top, "top": lid, "top_open": opened}


# --------------------------------------------------------------------------- 5. Music-Box Glade
OLDBRASS = [hx("5f4d25"), hx("7b6530"), hx("957c3c"), hx("ab914a"), hx("bfa65e")]
BRIGHT = [hx("8f6824"), hx("ae822f"), hx("c69b40"), hx("d8b159"), hx("e6c77e")]


def organ_pipe(mouth: bool) -> Image.Image:
    img = new()
    px = img.load()
    rng = rng_for("brass_organ_pipe")
    spots = value_noise(rng, 5)
    for y in range(N):
        for x in range(N):
            v = 2.4 + 1.1 * math.cos((x - 5) * math.pi / 9) + (rng.random() < 0.12) - (rng.random() < 0.14)
            c = OLDBRASS[max(0, min(4, round(v)))]
            if spots[y][x] > 0.68:
                c = mix(c, hx("6f8a68"), 0.35)                            # verdigris
            elif spots[y][x] < 0.24:
                c = mix(c, hx("7a4a24"), 0.30)
            if y in (0, 15):
                c = OLDBRASS[4 if y == 0 else 0]
            elif y in (1, 14):
                c = OLDBRASS[2 if y == 1 else 3]
            px[x, y] = c
    for x in (3, 12):
        put(img, [(x, 1), (x, 14)], OLDBRASS[4])
    if mouth:
        for y in range(4, 11):
            for x in range(4, 12):
                edge = y in (4, 10) or x in (4, 11)
                px[x, y] = (OLDBRASS[4] if y == 4 or x == 4 else OLDBRASS[1]) if edge else hx("1d160c") if y < 9 else hx("33270f")
    return img


def organ_pipe_top() -> Image.Image:
    img = new()
    px = img.load()
    for y in range(N):
        for x in range(N):
            r = max(abs(x - 7.5), abs(y - 7.5))
            px[x, y] = OLDBRASS[3] if r > 7 else OLDBRASS[4 if x + y < 15 else 2] if r > 6 else OLDBRASS[1] if r > 5 else hx("2a200f") if r > 4 else hx("140f07")
    return img


def cylinder() -> tuple[Image.Image, Image.Image]:
    """Rolled brass with a seam at every block and rivets beside it; the end shows the wheel inside the drum."""
    side = grain("music_box_cylinder", BRIGHT, 20, (4, 9), across=True, strength=0.8)
    px = side.load()
    for i in range(N):
        px[0, i], px[1, i] = BRIGHT[0], BRIGHT[4]
        px[15, i], px[14, i] = BRIGHT[0], BRIGHT[1]
    for y in (3, 12):
        for x in (3, 12):
            put(side, [(x, y)], BRIGHT[4])
            put(side, [(x, y + 1)], BRIGHT[0])
    end = new()
    px = end.load()
    rng = rng_for("cylinder_end")
    for y in range(N):
        for x in range(N):
            v = 2 + ((x + y) % 5 == 0) - ((x - y) % 7 == 0) * (rng.random() < 0.5)
            px[x, y] = BRIGHT[0] if min(x, y) == 0 else BRIGHT[1] if max(x, y) == 15 else BRIGHT[v]
    return side, end


CHIMES = {"ruby": "c8424f", "emerald": "3fae6c", "sapphire": "4f8fd0", "amber": "d99a35", "amethyst": "9a62c4"}


def chime(base: str) -> Image.Image:
    """A cut crystal, lit from inside: broad faces with one bright edge, and stars in it like all the crystals of this land."""
    c = hx(base)
    tones = [shade(c, 0.72), shade(c, 0.9), c, mix(c, hx("ffffff"), 0.28), mix(c, hx("ffffff"), 0.58)]
    img = new()
    px = img.load()
    for y in range(N):
        for x in range(N):
            px[x, y] = tones[(3, 2, 2, 1)[x % 4] if (y // 4 + x // 4) % 2 else (2, 3, 2, 1)[x % 4]]
    for x, y in ((2, 3), (9, 2), (5, 9), (13, 8), (10, 13), (1, 13)):
        put(img, [(x, y)], hx("ffffff"))
        for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            put(img, [((x + a) % N, (y + b) % N)], tones[4])
    return img


def tuning_stone() -> Image.Image:
    """An old flagstone with a brass spiral let into it."""
    img = strewn("tuning_stone", [hx("686b63"), hx("777a71"), hx("868980"), hx("94978d")], 44, 2)
    px = img.load()
    for i in range(N):
        for a, b in ((i, 0), (0, i)):
            px[a, b] = hx("9a9d93")
        for a, b in ((i, 15), (15, i)):
            px[a, b] = hx("5a5d55")
    for k in range(150):
        t = k / 149
        a, r = t * 2.4 * 2 * math.pi, 0.4 + 5.6 * t
        put(img, [(int(7.6 + math.cos(a) * r), int(7.6 + math.sin(a) * r))], BRIGHT[3 if math.sin(a) < 0.2 else 2])
    for x, y in ((1, 12), (2, 13), (2, 12), (13, 2), (13, 3), (12, 1)):
        px[x, y] = hx("66824c")
    return img


# --------------------------------------------------------------------------- 6. Patchwork Downs
YARN = {"crimson": "9e3336", "teal": "2f6b6c", "cream": "d5c8aa", "mustard": "bd8f38", "pine_green": "4f6b38"}
QUILT = {"red": "a13a38", "green": "5a733c", "cream": "d3c7a9", "navy": "394f6c", "gold": "bb9242"}
THREAD = hx("e9dfc6")


def yarn(name: str, base: str) -> Image.Image:
    """Thick strands wound one way and then the other: a basket weave whose strands go on in the next block."""
    c = hx(base)
    tones = [shade(c, 0.70), shade(c, 0.86), c, mix(c, hx("ffffff"), 0.12)]
    img = new()
    px = img.load()
    rng = rng_for("yarn_" + name)
    for y in range(N):
        for x in range(N):
            across = (x // 8 + y // 8) % 2 == 0
            a, b = (y, x) if across else (x, y)
            row = (3, 2, 1, 0)[a % 4]                                       # light above, dark in the gap: one strand is four pixels thick
            twist = (b + a % 4) % 4 == 0 and row in (1, 2)                  # and it is twisted
            v = row - (1 if twist else 0) - (1 if b % 8 in (0, 7) and row > 0 else 0)
            px[x, y] = shade(tones[max(0, v)], 0.98 + rng.random() * 0.04)
    return img


def quilt(name: str, base: str) -> Image.Image:
    """A knitted patch with a hem, sewn to its neighbours with big stitches."""
    c = hx(base)
    img = new()
    px = img.load()
    rng = rng_for("quilt_" + name)
    for y in range(N):
        for x in range(N):
            v = (x % 4 in (0, 3)) ^ (y % 3 == 1)                            # rows of little v's
            t = 1.05 if v else 0.95
            if y % 3 == 2:
                t -= 0.05
            px[x, y] = shade(c, t + rng.uniform(-0.02, 0.02))
    for i in range(N):
        for a, b, t in ((i, 0, 0.84), (0, i, 0.84), (i, 15, 0.78), (15, i, 0.78)):
            px[a, b] = shade(c, t)
    thread = THREAD if name != "cream" else hx("a2916c")
    for i in (2, 7, 12):                                                    # half of a stitch on each side of the seam
        for a, b in ((i, 0), (i, 1), (i, 15), (i, 14), (0, i), (1, i), (15, i), (14, i)):
            px[a, b] = thread
    return img


def button_flower(base: str) -> Image.Image:
    img = new()
    c = hx(base)
    green, pale = hx("5b7a45"), hx("86a067")
    for x0, x1, y1 in ((7, 7, 6), (8, 3, 9), (8, 12, 10)):
        for k in range(16 - y1):
            t = k / (15 - y1)
            put(img, [(round(x0 + (x1 - x0) * t * t), 15 - k)], green)
    for x, y in ((5, 13), (4, 12), (10, 12), (11, 11), (6, 11), (9, 14)):
        put(img, [(x, y), (x + (1 if x > 7 else -1), y - 1)], pale)
    for cx, cy, big in ((7, 4, True), (3, 8, False), (12, 9, False)):
        r = 3 if big else 2
        for y in range(-r, r + 1):
            for x in range(-r, r + 1):
                if x * x + y * y <= r * r + (1 if big else 0.5):
                    edge = x * x + y * y > (r - 1) * (r - 1) + 0.6
                    put(img, [(cx + x, cy + y)], shade(c, (1.18 if x + y < 0 else 0.78) if edge else 1.0))
        holes = [(-1, -1), (1, -1), (-1, 1), (1, 1)] if big else [(0, -1), (0, 1)] if cx < 7 else [(-1, 0), (1, 0)]
        for x, y in holes:
            put(img, [(cx + x, cy + y)], shade(c, 0.5))
    return img


def bunting(k: int) -> Image.Image:
    """Two knitted pennants on a cord."""
    img = new()
    px = img.load()
    pair = (("crimson", "cream"), ("teal", "mustard"), ("pine_green", "crimson"), ("cream", "teal"))[k]
    for x in range(N):
        put(img, [(x, 0)], hx("a58a5e") if x % 3 else hx("866d47"))
        put(img, [(x, 1)], hx("866d47") if x % 3 else hx("6c5738"))
    for side, name in enumerate(pair):
        c = hx(YARN[name])
        for y in range(2, 12):
            for x in range(6):
                if y > 8 and abs(x - 2.5) < (y - 8) * 0.9:
                    continue                                                 # the swallow's tail
                t = 1.08 if (x + y) % 3 == 0 else 0.92 if (x - y) % 3 == 0 else 1.0
                px[1 + side * 8 + x, y] = shade(c, t * (0.84 if x == 5 or y == 2 else 1))
    return img


def tapestry() -> Image.Image:
    """Four patches with a fringe below, on a rod."""
    img = new()
    px = img.load()
    names = ("red", "cream", "navy", "green")
    for y in range(1, 14):
        for x in range(1, 15):
            which = (x > 7) + 2 * (y > 7)
            c = hx(QUILT[names[which]])
            seam = x in (7, 8) or y == 7
            px[x, y] = (THREAD if (x + y) % 3 == 0 else shade(c, 0.8)) if seam else shade(c, 1.05 if (x + y) % 3 == 0 else 0.95)
    for x in range(N):
        put(img, [(x, 0)], hx("7b5b3b") if x % 5 else hx("5c4129"))
    for x in range(1, 15, 2):
        put(img, [(x, 14), (x, 15)], THREAD)
    star = hx(QUILT["gold"])
    put(img, [(4, 3), (3, 4), (4, 4), (5, 4), (4, 5), (11, 10), (10, 11), (11, 11), (12, 11), (11, 12)], star)
    return img


# The bed: white linen at the head, and over it a quilt of patches as large as a hand
def bed() -> dict[str, Image.Image]:
    order = ("red", "gold", "green", "cream", "navy")                              # in both directions no patch has the neighbours that would make a flag
    wood, dark = hx("8a6641"), hx("6b4e31")

    def patch(col: int, row: int) -> Color:
        return hx(QUILT[order[(col * 2 + row * 3) % 5]])

    def quilted(img: Image.Image, x: int, y: int, col: int, row: int, u: int, v: int, tone: float = 1.0) -> None:
        """One pixel of the quilt; u and v count inside a patch of four pixels."""
        c = patch(col, row)
        seam = u == 0 or v == 0
        img.load()[x, y] = shade(THREAD, tone * 0.98) if u == 0 and v == 2 or v == 0 and u == 2 else shade(c, tone * (0.84 if seam else 1.06 if (u + v) % 3 == 0 else 0.97))

    out = {}
    for part in ("head", "foot"):
        up = new()
        for y in range(N):
            for x in range(N):
                linen = part == "head" and y < 10
                if linen:                                                    # the pillow lies on the sheet
                    pillow = 2 <= x <= 13 and 1 <= y <= 7
                    edge = pillow and (x in (2, 13) or y in (1, 7))
                    up.load()[x, y] = hx("dcd7cb") if edge else hx("f2efe7") if pillow and (x * 3 + y * 5) % 11 else hx("e6e2d8") if pillow else hx("cfc9bb")
                else:
                    down = y + (0 if part == "head" else N)
                    quilted(up, x, y, x // 4, down // 4, x % 4, down % 4)
        out[f"{part}_up"] = up
        for side in ("east", "west"):
            img = new()
            for y in range(7, N):
                for x in range(N):
                    toward_foot = x if side == "west" else 15 - x            # how far along the bed, as the template lays it out
                    along = toward_foot + (0 if part == "head" else N)
                    if y >= 13:                                              # the feet of the bedstead, and spare wood beside them
                        img.load()[x, y] = dark if (x + y) % 5 == 0 or y == 15 else wood
                    elif y == 12:
                        img.load()[x, y] = dark
                    elif y == 11:
                        img.load()[x, y] = wood
                    elif part == "head" and toward_foot < 10:
                        img.load()[x, y] = hx("d3cdbf") if y < 10 else hx("bcb5a5")
                    else:
                        quilted(img, x, y, 7, along // 4, y - 7, along % 4, 0.96)
            out[f"{part}_{side}"] = img
    end = new()
    for y in range(7, N):
        for x in range(N):
            if y >= 13:
                end.load()[x, y] = dark if (x + y) % 5 == 0 or y == 15 else wood
            elif y >= 11:
                end.load()[x, y] = wood if y == 11 else dark
            else:
                quilted(end, x, y, x // 4, 9, x % 4, y - 7, 0.96)
    out["foot_south"] = end
    return out


def loose_strand(base: str) -> Image.Image:
    """A length of yarn that lies in a loose coil with its end sticking up, twisted light and dark, with its own shade below and beside it."""
    c = hx(base)
    path = [(9.5 + 1.2 * math.sin(k / 6), 1 + 3.5 * k / 30) for k in range(31)]
    for k in range(200):
        t = k / 199
        turn, r = math.pi * (3.44 * t - 0.35), 1 - 0.62 * t
        path.append((7.5 + 6.2 * r * math.cos(turn) + 0.5 * (1 - r), 8.8 + 5.0 * r * math.sin(turn)))
    thread = list(dict.fromkeys((round(x), round(y)) for x, y in path))
    img = new()
    put(img, [q for x, y in thread for q in ((x, y + 1), (x + 1, y)) if q not in thread], shade(c, 0.5))
    for k, p in enumerate(thread):
        put(img, [p], shade(c, 0.88 if k // 2 % 3 == 2 else 1.24))
    return img


# --------------------------------------------------------------------------- items
def beeswax_item() -> Image.Image:
    c = {str(i): GOLDWAX[i] for i in range(5)} | {"w": hx("f8e6b4")}
    return from_mask([
        "................", "................", "................", ".....33333......", "...334444443....", "..33444w44443...", "..3344w4434432..", ".233444443w4432.",
        ".12333444444321.", ".11223334433211.", "..1112222222111.", "...0111111110...", ".....000000.....", "................", "................", "................"], c)


def yarn_item() -> Image.Image:
    c = {"a": shade(hx("c25a44"), 0.66), "b": shade(hx("c25a44"), 0.84), "c": hx("c25a44"), "d": shade(hx("c25a44"), 1.2), "g": hx("d9a94e"), "h": hx("f0d08a")}
    return from_mask([
        "................", ".....bbbb.......", "...bcddccbb.....", "..bcdcghgccb....", "..cdcghgcdcb....", ".bcdghgcdccba...", ".bcghgcdcgcba...", ".bcggcdcghcba...",
        ".abgcdcghgcba...", "..abcdghgcba....", "..aabcggcbaa....", "....aabbaaa.cc..", "......aaa..c..c.", "........bcc...c.", ".........c...cc.", "................"], c)


def draw(blocks: dict[str, Image.Image]) -> None:
    # ---- wax
    for kind in ("sheet", "edge", "cone", "cone_top"):
        blocks["dripping_wax_overhang_" + kind] = wax_drip(WAX, kind)
    film(fire_tongues(), "giant_wick_flame_tip", 2)
    film(fire_body(), "giant_wick_flame", 2)
    film(taper_flames(), "taper_flame", 3)
    blocks["holly_vines"] = holly_vines()
    blocks["crimson_fir_leaves"] = foliage("crimson_fir_leaves", [hx("5a1b20"), hx("7a2529"), hx("983337"), hx("b34b4a")], 40)
    for part, img in crate().items():
        blocks["wax_sealed_crate_" + part] = img
    blocks["stormproof_wax_lantern"] = lantern_sheet("6b5a34", "f0c060", "fff2c8")
    save(lantern_item("6b5a34", "f0c060", "fff2c8"), "item", "stormproof_wax_lantern")
    save(beeswax_item(), "item", "enchanted_beeswax")

    # ---- music boxes
    blocks["brass_organ_pipe"], blocks["brass_organ_pipe_mouth"], blocks["brass_organ_pipe_top"] = organ_pipe(False), organ_pipe(True), organ_pipe_top()
    blocks["music_box_cylinder"], blocks["music_box_cylinder_top"] = cylinder()
    for gem, base in CHIMES.items():
        blocks[f"{gem}_note_chime"] = chime(base)
    blocks["resonant_tuning_stone"] = tuning_stone()

    # ---- wool
    for name, base in QUILT.items():
        blocks["quilted_turf_" + name] = quilt(name, base)
    for name, base in YARN.items():
        blocks[f"{name}_yarn_block"] = yarn(name, base)
        save(loose_strand(base), "item", f"{name}_loose_yarn")
    for part, img in bed().items():
        blocks["cozy_quilted_bed_" + part] = img
    for name, base in (("red", "c4413c"), ("yellow", "e0b040"), ("blue", "5a80c8")):
        blocks[f"{name}_button_flower"] = button_flower(base)
    for k in range(4):
        blocks[f"woolen_bunting_{k}"] = bunting(k)
    for name, base in (("red", "9c3b36"), ("green", "4c6b45"), ("blue", "3f5f86"), ("cream", "d2c6a6")):
        blocks[f"{name}_painted_fence"] = planks(f"{name}_painted_fence", hx(base))
    blocks["quilted_tapestry"] = tapestry()
    save(yarn_item(), "item", "thermal_knit_yarn")
