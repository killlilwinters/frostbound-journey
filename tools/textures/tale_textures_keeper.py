"""Textures of the one cathedral: the frozen land round it, the seal and its anchors, the Solstice Spark and what its keeper leaves behind. Called by tale_textures.py."""
from __future__ import annotations

import colorsys
import math
import os

import numpy as np
from PIL import Image

from gen_textures import N, OUT, Color, four, hx, lantern_item, lantern_sheet, mix, new, rgba, rng_for, save
from soft import noise, overgrow, plate, ramp, slopes, spread
from surfaces import pal
from tale_textures import rings

FROST = pal("2b6f9c 4fa3cf 8fd3ee c9f0fb f4fdff")


def _alpha(img: Image.Image, a: np.ndarray) -> Image.Image:
    out = np.asarray(img).copy()
    out[..., 3] = np.clip(np.round(a), 0, 255)
    return Image.fromarray(out, "RGBA").copy()


# --------------------------------------------------------------------------- the ground
EARTH = pal("211f25 28262d 302e36 393740 45434d 56555f")


def permafrost(k: int) -> Image.Image:
    """Earth that froze in lumps: dark clods between hair-fine seams, and in some of them the first breath of blue."""
    v = 0.62 * slopes("permafrost", 20, 5.6, 1.5, 0.16, 0.9) + 0.38 * (noise(f"permafrost_{k}", "d") + 1) / 2
    v = np.argsort(np.argsort(v, axis=None)).reshape(N, N) / (N * N - 1)
    img = spread(v, EARTH, [0.12, 0.24, 0.29, 0.21, 0.11, 0.03])
    px, rng = img.load(), rng_for(f"permafrost_seam_{k}")
    for _ in range((1, 2, 0, 1)[k]):
        x, y = rng.randrange(N), rng.randrange(N)
        for i in range(rng.randint(3, 5)):
            px[x % N, y % N] = mix(px[x % N, y % N], FROST[1], 0.34 if i % 4 else 0.20)
            x, y = x + 1, y + rng.choice((-1, 0, 0, 1))
    return img


# Every arm of a crack leaves its block in the same two columns, so the next one goes on from there; in between it wanders a little, more like a split in a pane than like lightning.
ARMS = ([7, 7, 7, 8, 8, 8, 8, 7], [7, 7, 6, 6, 6, 7, 7, 7], [7, 8, 8, 9, 9, 9, 8, 7])
TWIGS = (((9, 3), (10, 3), (11, 2)), ((5, 4), (4, 4), (4, 5)), ((10, 5), (11, 6), (6, 2)))
SPLIT = pal("173c4e 245f78 3b93ad 63bfd3 9adfe8")


def crack_arm(k: int) -> Image.Image:
    """Light that comes out of a split: brightest where it is deepest, and dark ice at its lips."""
    img = new()
    px = img.load()
    path = ARMS[k]
    for y, x in enumerate(path):
        px[x, y] = SPLIT[4 if (y * 5 + k) % 7 in (2, 3) else 3]
        for d in (-1, 1):
            if (y * 3 + k + d) % 5 != 1:
                px[x + d, y] = rgba(SPLIT[2 if (y + k + d) % 4 == 0 else 1], 205)
            elif 0 <= x + d < N:
                px[x + d, y] = rgba(SPLIT[0], 150)
    for i, (x, y) in enumerate(TWIGS[k]):
        px[x, y] = rgba(SPLIT[2 if i == 0 else 1], 230 - 50 * i)
    return img


def crack_knot() -> Image.Image:
    """Where a crack ends or forks."""
    img = new()
    px = img.load()
    for x, y, i, a in ((7, 7, 3, 255), (8, 7, 3, 255), (7, 8, 4, 255), (8, 8, 3, 255), (6, 7, 1, 200), (9, 8, 1, 200), (8, 6, 1, 190), (7, 9, 1, 190), (6, 8, 0, 150), (9, 7, 0, 150)):
        px[x, y] = rgba(SPLIT[i], a)
    return img


def crack_item() -> Image.Image:
    img = crack_arm(0)
    for k, turn in ((1, 90), (2, 180), (0, 270)):
        img.alpha_composite(crack_arm(k).rotate(turn))
    img.alpha_composite(crack_knot())
    return img


def rope(grip: bool) -> Image.Image:
    """Hemp laid in three strands, or the wool that is worked into it where the ringers take hold: wine red all over, with one thread of old gold."""
    img = new()
    px = img.load()
    fine = noise("bell_rope", "grip" if grip else "hemp")
    hemp, wool = pal("6e5637 84693f 9a7d4f b09363 c2a879"), (pal("4f2026 5f2830 70323a"), pal("5a242b 6b2d35 7d3a41"), pal("96783f a98a4e b99b60"))
    for y in range(N):
        for x in range(N):
            turn = (x + y * 0.5) / 4 if not grip else (y + x * 0.5) / 5
            across = turn % 1
            if grip:
                ramp_ = wool[2 if 0.42 < across < 0.62 and int(turn) % 3 == 1 else int(turn) % 2]
                px[x, y] = ramp_[int(np.clip(1 + 1.1 * fine[y, x] - (across < 0.14), 0, 2))]
            else:
                px[x, y] = hemp[int(np.clip(3.4 - 5.2 * abs(across - 0.45) + 0.8 * fine[y, x], 0, 4))]
    return img


def rope_item() -> Image.Image:
    img, hemp, wool = new(), rope(False), rope(True)
    px, a, b = img.load(), hemp.load(), wool.load()
    for y in range(N):
        thick = 4 <= y <= 10
        for x in range(6 if thick else 7, 10 if thick else 9):
            px[x, y] = b[x, y] if thick else a[x, y]
    for x, y in ((6, 13), (9, 13), (6, 14), (9, 14), (7, 15), (8, 15)):
        px[x, y] = a[x, y]
    px[7, 14] = px[8, 14] = (0, 0, 0, 0)
    return img


# --------------------------------------------------------------------------- trees and fields
BOUND = pal("6d9fd3 7dafdf 8ebde8 a0cbef b6daf6 d3ebfb")
DEEP = pal("3b5f86 4a7199 5b85ad 6f9bc1 88b3d4")


def bound_log() -> Image.Image:
    """Bark under a finger of ice: its furrows still show, blue and a little out of focus."""
    img = spread(slopes("ice_bound_log", 90, 4.6, 2.6, 0.08, 0.6), DEEP + [BOUND[3]], [0.13, 0.24, 0.27, 0.21, 0.12, 0.03])
    return img


def bound_leaves() -> Image.Image:
    """The needles stand inside clear ice."""
    v = slopes("ice_bound_leaves", 45, 5.2, 2.4, 0.07)
    img = spread(v, BOUND, [0.16, 0.27, 0.30, 0.18, 0.07, 0.02])
    px = img.load()
    for x, y, long, side in ((2, 3, 4, 1), (9, 1, 3, -1), (13, 6, 4, -1), (5, 9, 4, 1), (11, 12, 3, 1), (1, 13, 3, 1), (7, 5, 2, -1)):
        for i in range(long):
            p = ((x + side * i) % N, (y + i) % N)
            px[p] = mix(px[p], hx("2f6072"), 0.42 if i % 2 else 0.30)
    return _alpha(img, 214 + 22 * v)


def husk() -> Image.Image:
    """What stood in the field or by the road that night: a tuft of stalks, bent one way more than the other, every one in a sleeve of rime."""
    img = new()
    px = img.load()
    stalk, rime = pal("667a86 8297a4 a2b8c4"), pal("bdd8e4 d4e8f0 eef8fb")
    for x, high in ((6, 4), (11, 3)):                                           # what is behind, in the shade
        for k in range(high):
            px[x, N - 1 - k] = stalk[0]
    for i, (x, high, reach) in enumerate(((3, 8, -2), (5, 11, -2), (7, 13, 0), (8, 9, 2), (10, 12, 2), (12, 8, 3))):
        for k in range(high):
            t = k / (high - 1)
            u = x + int(round(reach * t * t))
            c = mix(stalk[min(2, int(t * 4))], rime[min(2, int(t * 3))], min(1, max(0, t * 1.25 - 0.1)))
            px[min(N - 1, max(0, u)), N - 1 - k] = c
            if k in (high // 2, high - 3) and high > 8:                                         # rime on the side the wind came from
                px[min(N - 1, u + 1), N - 1 - k] = rime[k * 2 // high]
    return img


def rimed_glass(edge: bool) -> Image.Image:
    """A window of a house that nobody has heated since: ferns of frost from the corners, the middle still lets you look in."""
    if edge:
        img = new((0, 0, 0, 0))
        px = img.load()
        for y in range(N):
            px[7, y], px[8, y] = rgba(pal("a7c6d6")[0], 230), rgba(pal("c4dde8")[0], 230)
        return img
    f = noise("rimed_glass", "d")
    out = np.zeros((N, N, 4), np.uint8)
    for y in range(N):
        for x in range(N):
            rim = min(x, y, N - 1 - x, N - 1 - y)
            corner = min(math.hypot(x - a, y - b) for a in (0, 15) for b in (0, 15))
            ice = 1.15 - rim * 0.30 - max(0, corner - 3) * 0.055 + 0.34 * f[y, x]
            if rim == 0:
                c, a = hx("b4cfdc"), 235
            elif ice > 0.55:
                c, a = hx("dcebf2") if ice > 0.85 else hx("c3dae6"), 205
            elif ice > 0.25:
                c, a = hx("b7d3e2"), 120
            else:
                c, a = hx("9fc4d8"), 34
            out[y, x] = (*c[:3], a)
    return Image.fromarray(out, "RGBA").copy()


# --------------------------------------------------------------------------- the seal
def seal_ice(k: int) -> Image.Image:
    """Ice of one winter's making, seen through as through water, with a light somewhere behind it."""
    v = slopes("seal_ice", 60, 7.5, 1.5, 0.05, 0.95)
    img = spread(v, pal("5aafdb 6cbbe3 80c8ea 97d6f1 b4e4f7"), [0.16, 0.26, 0.28, 0.20, 0.10])
    a = 84 + 40 * v ** 2
    px = img.load()
    if k in (1, 3):                                                                             # one letter of the oath, as if breathed on the glass
        rune = ((7, 3), (7, 4), (7, 5), (7, 6), (7, 7), (7, 8), (7, 9), (7, 10), (8, 4), (9, 5), (10, 6), (9, 7), (8, 8)) if k == 1 else \
               ((5, 4), (5, 5), (6, 6), (7, 7), (8, 8), (9, 9), (10, 10), (10, 9), (10, 5), (9, 6), (6, 9), (5, 10), (10, 4))
        for x, y in rune:
            px[x, y] = mix(px[x, y], hx("f4fdff"), 0.45)
            a[y, x] = max(a[y, x], 150)
    return _alpha(img, a)


def anchor_ice() -> Image.Image:
    v = slopes("spire_anchor", 80, 5.2, 2.6, 0.05, 0.5)
    return _alpha(spread(v, pal("3b83bd 559ccf 74b6e0 99d0ee c4e8f8 eefaff"), [0.15, 0.25, 0.27, 0.19, 0.10, 0.04]), 150 + 70 * v)


def anchor_heart() -> Image.Image:
    return spread(slopes("spire_anchor_heart", 45, 5.5, 1.8, 0.05), pal("7fd9f5 a5e8fa c8f4fd e6fbff ffffff"), [0.18, 0.27, 0.27, 0.18, 0.10])


# --------------------------------------------------------------------------- metal and cloth of the relics
GOLD = pal("7a5a25 97732f b08a3d c7a04d d9b663 e9cd83 f6e6b0")
BRONZE = pal("2c2822 3d362b 4e4437 5f5240 706048 80704f 9a8a66")
SLATE = pal("151d28 1d2836 263445 304255 3e5368 5b7488")


def gold(name: str) -> Image.Image:
    return plate(name, GOLD, frame=False, angle=40, wave=5.6)


def light(name: str) -> Image.Image:
    return spread(slopes(name, 45, 6, 1.7, 0.04), pal("ffe9a8 fff1c6 fff8e0 fffdf4 ffffff"), [0.12, 0.22, 0.28, 0.24, 0.14])


def slate_cloth() -> Image.Image:
    return spread(slopes("relic_slate", 12, 4.6, 1.8, 0.12, 0.8), SLATE, [0.14, 0.25, 0.28, 0.20, 0.10, 0.03])


def eye() -> Image.Image:
    """The Eye of the Solstice: a ring of every colour in the sky over that church, and a dark blue star that looks out of it."""
    rng = np.random.default_rng(5)
    out = np.zeros((N, N, 4), np.uint8)
    for y in range(N):
        for x in range(N):
            dx, dy = x - 7.5, y - 7.5
            r = math.hypot(dx, dy)
            if r > 7.15:
                continue
            turn = (math.atan2(dy, dx) / math.tau + 0.62) % 1                      # cyan in the upper left, white, rose, violet below
            stops = [(0, "5fe3ea"), (.16, "b8f7f2"), (.30, "f6fdff"), (.46, "f7c7ec"), (.62, "c987ea"), (.78, "7f8df0"), (.90, "4fc2ea"), (1, "5fe3ea")]
            for (a, c), (b, d) in zip(stops, stops[1:]):
                if a <= turn <= b:
                    tone = mix(hx(c), hx(d), (turn - a) / (b - a))
                    break
            lit = 1.0 - 0.34 * max(0, (r - 5.6) / 1.5) + 0.10 * (-dx - dy) / 10 + rng.uniform(-.03, .03)
            if r > 6.35:
                lit *= 0.74
            inner = abs(dx) + abs(dy) * 0.9
            if inner < 2.1:
                tone, lit = hx("22407e"), 1.0
            elif inner < 3.4:
                tone, lit = mix(hx("3f7fc4"), tone, 0.22), 1.0
            out[y, x] = (*(int(max(0, min(255, c * lit))) for c in tone[:3]), 255)
    img = Image.fromarray(out, "RGBA").copy()
    px = img.load()
    px[7, 7] = hx("0f1f4a")
    for p in ((4, 3), (3, 4), (5, 3)):
        px[p] = hx("ffffff")
    return img


def ice_powder() -> Image.Image:
    """What is left of an Ice Blaze: a small heap, and a few grains that will not lie still."""
    img = new()
    px, rng, tones = img.load(), rng_for("ice_blaze_powder"), pal("1f5f93 3f93c2 67bfdd 9fe0ee d5f6fa ffffff")
    heap = [(12, 3, 12), (11, 3, 13), (10, 4, 11), (9, 5, 11), (8, 6, 9), (13, 4, 11), (7, 7, 8)]
    for y, a, b in heap:
        for x in range(a, b + 1):
            rim = x in (a, b) or y == 13
            px[x, y] = tones[max(0, min(5, (0 if rim and y > 9 else 1) + rng.randint(1, 3) + (y < 10)))] if not (rim and y > 11) else tones[rng.randint(0, 1)]
    for x, y, i in ((4, 6, 4), (11, 5, 5), (7, 3, 3), (13, 8, 3), (2, 9, 2), (9, 2, 4)):
        px[x, y] = tones[i]
    px[11, 4], px[10, 5], px[12, 5], px[11, 6] = (tones[3],) * 4
    return img


def spark_shaft() -> Image.Image:
    """A shaft of light that starts at the bottom and is gone at the top, soft on both sides. White: the renderer gives it its colour."""
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            side = max(0.0, 1 - abs(x - 7.5) / 7.5) ** 1.4
            im.putpixel((x, y), (255, 255, 255, round(255 * side * ((y + 0.5) / 16) ** 1.5)))
    return im


GRAVE = pal("585b57 676a64 767972 868980 95978d a5a69b")
LICHEN = pal("4d5a3c 5f6e47 748255 8c9668")


def headstone(name: str = "headstone") -> Image.Image:
    """Stone that has stood in the rain for a hundred years: smooth, a little streaked, green at its foot."""
    v = 0.6 * slopes("headstone", 82, 6.0, 2.4, 0.12, 0.7) + 0.4 * (noise(name, "d") + 1) / 2
    img = spread(np.argsort(np.argsort(v, axis=None)).reshape(N, N) / (N * N - 1), GRAVE, [0.10, 0.20, 0.27, 0.24, 0.14, 0.05])
    foot = np.clip((np.arange(N)[:, None] - 6) / 10, 0, 1) * np.ones((N, N))
    return overgrow(img, name, LICHEN, 0.16, foot)


# what the mason cut into each of them, as columns of every line; a face is read from the north, where the picture runs from right to left
MARKS = ([(3, 7, 8), (4, 6, 7, 8, 9), (5, 7, 8), (8, 5, 6, 7, 9, 10), (10, 5, 6, 8, 9, 10), (12, 6, 7, 8, 9)],
         [(5, 7, 8), (8, 7, 8)],
         [(9, 6, 7, 8, 9), (11, 4, 5, 6, 8, 9, 10, 11), (13, 5, 6, 7, 9, 10)],
         [(10, 9, 10, 11), (12, 5, 6, 8, 9, 10), (13, 5, 6, 7, 9)])


def headstone_face(k: int) -> Image.Image:
    img = headstone(f"headstone_face_{k}")
    px = img.load()
    cut = {(y, x) for y, *xs in MARKS[k] for x in xs}
    for y, *xs in MARKS[k]:
        for x in xs:
            px[x, y] = mix(px[x, y], hx("3d403d"), 0.72)
            if y + 1 < N and (y + 1, x) not in cut:
                px[x, y + 1] = mix(px[x, y + 1], GRAVE[5], 0.40)          # the lower edge of a cut catches the light
    return img


def seal_chain() -> Image.Image:
    """Two views of a chain of light, side by side: where one shows a link from the front, the other shows its edge."""
    img = new()
    px = img.load()
    core, soft = hx("f2fcff"), hx("8fd6f4")
    for x0, first in ((0, 0), (8, 8)):
        for y in range(10):                                                       # the open link
            j = (first + y) % N
            for x in range(1, 7):
                shell = min(x - 1, 6 - x, y, 9 - y)
                if shell == 0 and not ((x in (1, 6)) and y in (0, 9)):
                    px[x0 + x, j] = rgba(core, 245)
                elif shell == 1 or shell == 0:
                    px[x0 + x, j] = rgba(soft, 150)
        for y in range(8):                                                        # the next one, from its edge
            j = (first + 9 + y) % N
            for x, c, a in ((2, soft, 110), (3, core, 245), (4, core, 245), (5, soft, 110)):
                if px[x0 + x, j][3] < a:
                    px[x0 + x, j] = rgba(c, a)
    return img


def draw(blocks: dict[str, Image.Image]) -> None:
    four(blocks, "cursed_permafrost", permafrost)
    for k in range(3):
        blocks[f"creeping_frost_{k}"] = crack_arm(k)
    blocks["creeping_frost_knot"] = crack_knot()
    save(crack_item(), "item", "creeping_frost")
    blocks["headstone"] = headstone()
    for k in range(4):
        blocks[f"headstone_face_{k}"] = headstone_face(k)
    blocks["bell_rope"], blocks["bell_rope_grip"] = rope(False), rope(True)
    save(rope_item(), "item", "bell_rope")
    blocks["ice_bound_log"], blocks["ice_bound_log_top"] = bound_log(), rings("ice_bound_log_top", BOUND[1:4], DEEP[:3])
    blocks["ice_bound_leaves"], blocks["rimed_husk"] = bound_leaves(), husk()
    blocks["rimed_glass"], blocks["rimed_glass_edge"] = rimed_glass(False), rimed_glass(True)
    blocks["frozen_lantern"] = lantern_sheet("566069", "7d9fb8", "b9dbea")
    save(lantern_item("566069", "7d9fb8", "b9dbea"), "item", "frozen_lantern")
    four(blocks, "seal_ice", seal_ice)
    blocks["spire_anchor_ice"], blocks["spire_anchor_heart"] = anchor_ice(), anchor_heart()
    blocks["relic_gold"], blocks["relic_light"], blocks["relic_slate"] = gold("relic_gold"), light("relic_light"), slate_cloth()
    blocks["relic_bronze"] = plate("relic_bronze", BRONZE, frame=False, angle=40, wave=5.0)
    blocks["relic_ice"] = spread(slopes("relic_ice", 80, 5.0, 2.2, 0.06), pal("6fa9c4 8cc0d6 abd5e5 cbe8f1 eaf8fb"), [0.14, 0.25, 0.29, 0.21, 0.11])
    save(eye(), "item", "eye_of_the_solstice")
    save(ice_powder(), "item", "ice_blaze_powder")
    seal_chain().save(os.path.join(OUT, "entity", "seal_chain.png"))
    spark_shaft().save(os.path.join(OUT, "entity", "spark_shaft.png"))
