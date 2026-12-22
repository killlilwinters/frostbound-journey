"""The few Frozen Nether pictures that are drawn and not repainted from vanilla (see frozen.py for those).

* fur, belts and gold shoulder plates, laid over the repainted piglin skins (64x64, vanilla player layout, second skin layer)
* the Ice Blaze: a white-to-blue gradient on head and rods, after concept 3
* the frost charge, the Flash Freeze icon

art.py out.png draws a preview of the clothes and the blaze.
"""
import math
import os
import sys
from random import Random

from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
TEXTURES = os.path.join(ROOT, "src", "main", "resources", "assets", "frostbound", "textures")
FUR = ["#6f5743", "#8a6d54", "#a08366", "#b59a7b", "#c9b193"]
LEATHER = ["#231d1c", "#30282a", "#3d3435"]
STRAP = ["#3b2b22", "#4c382b", "#5c4636"]
GOLD = ["#8a6420", "#b98a2b", "#dcae3e", "#f3d268"]
SKIN = ["#74898f", "#8a9fa7", "#9db1b8", "#b3c5ca"]
# the four sides of a box in the player layout, left to right on the texture: right, front, left, back
JACKET, BODY = (16, 36, 4, 8, 12), (16, 20, 4, 8, 12)                  # x, y of the first side, depth, width, height
RIGHT_SLEEVE, LEFT_SLEEVE = (40, 36, 4, 4, 12), (48, 52, 4, 4, 12)
RIGHT_PANTS, LEFT_PANTS = (0, 36, 4, 4, 12), (0, 52, 4, 4, 12)


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5)) + (255,)


class Skin:
    def __init__(self, seed):
        self.image = Image.new("RGBA", (64, 64))
        self.rng = Random(seed)

    def put(self, x, y, color):
        self.image.putpixel((x, y), rgb(color))

    def tone(self, ramp, bias=0.0):
        """Mostly the middle of the ramp, with a few lighter and darker hairs."""
        i = (len(ramp) - 1) / 2 + bias + self.rng.gauss(0, 0.62)
        return ramp[max(0, min(len(ramp) - 1, round(i)))]

    def ring(self, part):
        """Columns all the way round a box: (column, side, position on that side, width of that side)."""
        x, _, depth, width, _ = part
        at = 0
        for side, w in (("right", depth), ("front", width), ("left", depth), ("back", width)):
            for i in range(w):
                yield x + at, side, i, w
                at += 1

    def shaggy(self, part, first, longest, shortest, ramp, skip=lambda side, i, row: False):
        """Fur that hangs in locks of different length; darker in the gaps and lighter at the tips."""
        y = part[1]
        lock = 0
        length = longest
        for x, side, i, w in self.ring(part):
            if lock == 0:
                lock, length = self.rng.choice((1, 2, 2)), self.rng.randint(shortest, longest)
            lock -= 1
            for row in range(length):
                if skip(side, i, first + row):
                    continue
                tip = 0.9 if row >= length - 1 else 0
                self.put(x, y + first + row, self.tone(ramp, tip - (0.8 if row == 0 else 0) - (0.5 if side == "back" else 0)))

    def erase(self, part):
        """Alpha 1 tells the game to clear the vanilla pixel below (see Repaint)."""
        x, y, depth, width, height = part
        for i in range(2 * (depth + width)):
            for j in range(-depth if depth <= i < depth + 2 * width else 0, height):
                self.image.putpixel((x + i, y + j), (0, 0, 0, 1))

    def lid(self, part, ramp):
        x, y, depth, width, _ = part
        for j in range(depth):
            for i in range(width):
                self.put(x + depth + i, y - depth + j, self.tone(ramp, 0.4))

    def band(self, part, row, height, ramp, trim=None):
        for x, side, i, w in self.ring(part):
            for j in range(height):
                self.put(x, part[1] + row + j, trim[self.rng.random() < 0.3] if trim and j in (0, height - 1) else self.tone(ramp))


def buckle(skin, x, y, w, h):
    for i in range(w):
        for j in range(h):
            edge = i in (0, w - 1) or j in (0, h - 1)
            corner = i in (0, w - 1) and j in (0, h - 1)
            if edge:
                skin.put(x + i, y + j, GOLD[1] if corner or j == h - 1 else GOLD[3] if j == 0 else GOLD[2])
            else:
                skin.put(x + i, y + j, LEATHER[0])


def bare_chest(skin):
    for x, side, i, w in skin.ring(BODY):
        for row in range(12):
            skin.put(x, BODY[1] + row, skin.tone(SKIN, 0.3 if row < 3 else -0.2))


def piglin():
    s = Skin("ice piglin")
    bare_chest(s)
    neck = lambda side, i, row: side == "front" and abs(i - 3.5) < 2.6 - row * 0.62       # an open collar
    s.shaggy(JACKET, 0, 8, 8, FUR, neck)
    s.lid(RIGHT_SLEEVE, FUR)
    s.lid(LEFT_SLEEVE, FUR)
    s.shaggy(RIGHT_SLEEVE, 0, 5, 3, FUR)
    s.shaggy(LEFT_SLEEVE, 0, 5, 3, FUR)
    s.band(JACKET, 7, 2, STRAP)
    buckle(s, 22, 36 + 6, 4, 4)
    s.shaggy(JACKET, 9, 3, 3, FUR)
    s.shaggy(RIGHT_PANTS, 0, 6, 3, FUR)
    s.shaggy(LEFT_PANTS, 0, 6, 3, FUR)
    return s.image


def brute():
    s = Skin("ice piglin brute")
    bare_chest(s)
    for part in (JACKET, RIGHT_SLEEVE, LEFT_SLEEVE, RIGHT_PANTS, LEFT_PANTS):  # vanilla's plate gives way to a girdle and two shoulders
        s.erase(part)
    s.shaggy(JACKET, 0, 3, 1, FUR, lambda side, i, row: side == "front" and 1 < i < 6)
    s.band(JACKET, 6, 6, LEATHER)
    s.band(JACKET, 7, 1, GOLD[:3])
    s.band(JACKET, 9, 1, GOLD[:3])
    buckle(s, 21, 36 + 5, 6, 6)
    s.put(23, 36 + 8, GOLD[2])
    for part in (RIGHT_SLEEVE, LEFT_SLEEVE):
        s.lid(part, GOLD[1:])
        s.shaggy(part, 0, 5, 4, GOLD)
        s.shaggy(part, 5, 2, 1, FUR)
    s.shaggy(RIGHT_PANTS, 0, 6, 4, LEATHER)
    s.shaggy(LEFT_PANTS, 0, 6, 4, LEATHER)
    return s.image


ICE = ["#2b6f9e", "#3a8db5", "#4fabc8", "#74c5d6", "#a3dde4", "#cdeef0", "#eaf8f8"]


def ice(rng, t):
    """t = 0 at the blue foot, 1 at the white crown."""
    i = t * (len(ICE) - 1) + rng.gauss(0, 0.45)
    return ICE[max(0, min(len(ICE) - 1, round(i)))]


def blaze():
    """64x32: head 8x8x8 at (0, 0), one rod 3x9x3 at (0, 16)."""
    im = Image.new("RGBA", (64, 32))
    rng = Random("ice blaze")
    for x in range(32):
        drip = rng.choice((0, 0, 1, 1, 2))                                  # frost runs down from the crown in uneven tongues
        for y in range(8):
            im.putpixel((x, 8 + y), rgb(ice(rng, max(0, min(1, 1.02 - max(0, y - drip) * 0.15)))))
    for x in range(8):
        for y in range(8):
            im.putpixel((8 + x, y), rgb(ice(rng, 0.97)))
            im.putpixel((16 + x, y), rgb(ice(rng, 0.10)))
    for x0 in (9, 13):                                                      # deep navy eyes with a white glint on the outside
        for i in range(2):
            im.putpixel((x0 + i, 11), rgb(ICE[2]))
        white, dark = (x0, x0 + 1) if x0 == 9 else (x0 + 1, x0)
        im.putpixel((white, 12), rgb("#f4fdfd"))
        im.putpixel((dark, 12), rgb("#1d2f5c"))
    for x in range(12):
        for y in range(9):
            im.putpixel((x, 19 + y), rgb(ice(rng, 1 - y / 8.5)))
    for x in range(3):
        for y in range(3):
            im.putpixel((3 + x, 16 + y), rgb(ice(rng, 1)))
            im.putpixel((6 + x, 16 + y), rgb(ice(rng, 0)))
    return im


def charge():
    """A ball of packed frost: bright core, soft blue rim."""
    im = Image.new("RGBA", (16, 16))
    rng = Random("frost charge")
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5 + rng.uniform(-0.35, 0.35)
            if d < 6.6:
                lit = 1.05 - d / 7.6 + ((7.5 - x) + (7.5 - y)) * 0.012
                im.putpixel((x, y), rgb(ice(rng, max(0.12, min(1, lit)))))
    return im


def effect_icon():
    """Flash Freeze, 18x18: a heart locked in ice."""
    art = ["..................", "...aaaa....aaaa...", "..abccba..abccba..", ".abcddcbaabcddcba.", ".acdeedccccdeedca.", ".acdeeddcddeeddca.",
           ".acddedddddeddcca.", ".abcdddeeeddddcba.", "..acddeefeeddcca..", "..abcddeeeddccba..", "...abcddeddccba...", "....abcdddccba....",
           ".....abcdccba.....", "......abccba......", ".......abba.......", "........aa........", "..................", ".................."]
    pal = dict(a="#24506f", b="#3a7fa2", c="#5ba9c4", d="#8fd0de", e="#c4ebef", f="#ffffff")
    im = Image.new("RGBA", (18, 18))
    for y, line in enumerate(art):
        for x, c in enumerate(line):
            if c != ".":
                im.putpixel((x, y), rgb(pal[c]))
    return im


def frozen_edges(width=640, height=360):
    """The Flash Freeze overlay: ferns of ice creeping in from every edge and thickest in the corners, over a pale haze (concept 3)."""
    rng = Random("flash freeze")
    ink = [[0.0] * width for _ in range(height)]

    def dot(x, y, a):
        i, j = int(x), int(y)
        if 0 <= i < width and 0 <= j < height:
            ink[j][i] = min(1.0, ink[j][i] + a)

    def fern(x, y, angle, length, depth):
        bend = rng.uniform(-0.012, 0.012)
        for step in range(int(length)):
            x += math.cos(angle)
            y += math.sin(angle)
            angle += bend
            fade = 1 - step / length
            dot(x, y, 0.22 + 0.38 * fade)
            if depth < 2 and fade > 0.3:
                dot(x + 1, y, 0.25 * fade)
            if depth and step > 2 and step % (4 if depth > 1 else 3) == 0:
                for side in (-1, 1):
                    if rng.random() < 0.85:
                        fern(x, y, angle + side * rng.uniform(0.85, 1.15), length * rng.uniform(0.25, 0.42) * fade + 2, depth - 1)

    perimeter = 2 * (width + height)
    at = 0
    while at < perimeter:
        if at < width:
            x, y, inward = at, 0, math.pi / 2
        elif at < width + height:
            x, y, inward = width - 1, at - width, math.pi
        elif at < 2 * width + height:
            x, y, inward = 2 * width + height - at, height - 1, -math.pi / 2
        else:
            x, y, inward = 0, perimeter - at, 0
        corner = min(math.hypot(x - cx, y - cy) for cx in (0, width) for cy in (0, height))
        reach = 26 + 62 * max(0, 1 - corner / 170) ** 1.2
        fern(x, y, inward + rng.uniform(-0.7, 0.7), reach * rng.uniform(0.55, 1.15), 2)
        at += rng.randint(7, 17)
    im = Image.new("RGBA", (width, height))
    for y in range(height):
        for x in range(width):
            edge = min(x, width - 1 - x, y, height - 1 - y)
            corner = min(math.hypot(x - cx, y - cy) for cx in (0, width) for cy in (0, height))
            haze = 0.55 * max(0, 1 - edge / 40) ** 1.7 + 0.30 * max(0, 1 - corner / 150) ** 1.5
            line = ink[y][x]
            alpha = min(0.78, haze + line * 0.46)
            if alpha > 0.015:
                mix = min(1, line * 0.95)
                im.putpixel((x, y), tuple(round(a + (b - a) * mix) for a, b in zip((116, 163, 198), (226, 243, 251))) + (round(alpha * 255),))
    return im


def steam(seed, size=16):
    """One puff: a few overlapping blobs, white with a cooler underside."""
    rng = Random(f"steam{seed}")
    blobs = [(size / 2 + rng.uniform(-3, 3), size / 2 + rng.uniform(-3, 3), rng.uniform(2.6, 4.6)) for _ in range(6)]
    im = Image.new("RGBA", (size, size))
    for y in range(size):
        for x in range(size):
            depth = max(r - math.hypot(x + 0.5 - bx, y + 0.5 - by) for bx, by, r in blobs)
            if depth <= rng.uniform(0, 0.7):
                continue
            tone = 236 + rng.randint(-7, 7) - round(max(0, y - size / 2) * 2.2)
            im.putpixel((x, y), (tone, min(255, tone + 5), min(255, tone + 11), 150 if depth < 1 else 215 if depth < 2 else 255))
    return im


def save():
    for path, image in {**{f"particle/steam_{i}": steam(i) for i in range(4)},
                        "entity/nether/ice_piglin_overlay": piglin(), "entity/nether/ice_piglin_brute_overlay": brute(), "entity/nether/ice_blaze": blaze(),
                        "item/frost_charge": charge(), "mob_effect/flash_freeze": effect_icon(),
                        "misc/flash_freeze": frozen_edges()}.items():
        out = os.path.join(TEXTURES, *path.split("/")) + ".png"
        os.makedirs(os.path.dirname(out), exist_ok=True)
        image.save(out)


if __name__ == "__main__":
    save()
