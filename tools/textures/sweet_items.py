"""The things in the hand that belong to the sweet lands: buckets, sweets, and the candy-forged tools. Form comes from tones of one colour, as in the game's own items.
    python sweet_items.py <client jar> out.png     draws them all on one sheet
"""
from __future__ import annotations

import io
import math
import random
import sys
import zipfile
from typing import Callable

from PIL import Image

from surfaces import hx, pal

N = 16
RED, WHITE = pal("5f1a1e 7c2325 96302e ad3f39 ba4c44 d0776a"), pal("8d8279 a99e94 c5bbb0 dbd3c9 e4ddd4 f7f3ec")
SUGAR = pal("5b6f86 7f95aa a3b8c9 c6d7e2 dce9f0 f7fcff")
CHOCO, CARAMEL = pal("2c170e 3d2115 52301f 66402b 754b34 9a6d50"), pal("7a3f0e 9f5a16 c67c22 dd9835 ebb04c ffdc8f")
GOLD = pal("7a5414 a3761f c99a30 e2b745 efca62 fff0ab")
BISCUIT = pal("7c5122 9c6b30 bd8a48 d2a25e deb374 f2d3a0")
MALLOW = pal("8a7d78 aca09a cbc2bc e0d9d3 eee9e4 faf7f3")
STICK = pal("3b2712 54381b 6e4b26 8a6033 9c7040 b48852")
GLASS = pal("7f97a4 a3bac4 c3d6dc d6e6ea e4f0f3 fbffff")
BRASS = pal("4f3516 6f4d20 97702f b98f42 caa254 ecd08a")


def relief(img: Image.Image, mask, ramp, seed: int = 0) -> None:
    """A dark rim of its own colour, darkest below and right, light along the upper left. `ramp` may be a function of the place."""
    px, rng, inside = img.load(), random.Random(seed), {p for p in mask if 0 <= p[0] < N and 0 <= p[1] < N}
    rim = {p: 0 if {(p[0] + 1, p[1]), (p[0], p[1] + 1)} - inside else 1 for p in inside if {(p[0] + 1, p[1]), (p[0], p[1] + 1), (p[0] - 1, p[1]), (p[0], p[1] - 1)} - inside}
    for x, y in sorted(inside):
        tone = rim.get((x, y))
        if tone is None:
            lit, shaded = rim.keys() & {(x - 1, y), (x, y - 1)}, rim.keys() & {(x + 1, y), (x, y + 1)}
            tone = 5 if lit and not shaded else 2 if shaded and not lit else rng.choice((3, 3, 4))
        px[x, y] = (ramp(x, y) if callable(ramp) else ramp)[tone]


def shape(*rows: str, at: tuple[int, int] = (0, 0), of: str = "#") -> set:
    return {(x + at[0], y + at[1]) for y, row in enumerate(rows) for x, ch in enumerate(row) if ch in of}


def new() -> Image.Image:
    return Image.new("RGBA", (N, N))


def disc(cx: float, cy: float, r: float, squash: float = 1.0) -> set:
    return {(x, y) for x in range(N) for y in range(N) if math.hypot(x - cx, (y - cy) / squash) <= r}


def slab(img: Image.Image, corners: list, thick: int, top: list, side: list, seed: int = 0) -> None:
    """Something flat that lies at a slant: its upper face between the corners, and below that `thick` pixels of its edge."""
    px, rng = img.load(), random.Random(seed)

    def within(x: float, y: float) -> bool:
        odd = False
        for (x1, y1), (x2, y2) in zip(corners, corners[-1:] + corners[:-1]):
            if (y1 > y) != (y2 > y) and x < (x2 - x1) * (y - y1) / (y2 - y1) + x1:
                odd = not odd
        return odd
    face = {(x, y) for x in range(N) for y in range(N) if within(x + 0.5, y + 0.5)}
    whole = {(x, y + d) for x, y in face for d in range(thick + 1) if y + d < N}
    for x, y in sorted(whole):
        low, high = {(x + 1, y), (x, y + 1)} - whole, {(x - 1, y), (x, y - 1)} - whole
        if (x, y) not in face:
            px[x, y] = side[0 if low else 2 if (x, y - 1) in face else 1]
        elif low or high:
            px[x, y] = top[0 if low else 1]
        else:
            lit = {(x - 2, y), (x, y - 2), (x - 1, y - 1)} - whole
            px[x, y] = top[5 if lit and rng.random() < 0.7 else 4 if rng.random() < 0.3 else 3]


def bucket(jar: zipfile.ZipFile, colours: list) -> Image.Image:
    """Only the liquid; the bucket itself is the game's own picture, one layer below. Where it lies is read off the game's water bucket."""
    empty, full = (Image.open(io.BytesIO(jar.read(f"assets/minecraft/textures/item/{n}.png"))).convert("RGBA") for n in ("bucket", "water_bucket"))
    spot = {(x, y) for x in range(N) for y in range(N) if empty.getpixel((x, y)) != full.getpixel((x, y))}
    light = {p: sum(full.getpixel(p)[:3]) for p in spot}
    order = sorted(set(light.values()))
    img = new()
    for p in spot:
        img.putpixel(p, colours[2 + round(3 * order.index(light[p]) / max(1, len(order) - 1))])
    return img


def bar() -> Image.Image:
    img = new()
    relief(img, shape("..........###...", ".......#######..", "....##########..", ".#############..", "##############..", "###########.....", "########........", "#####...........", ".#..............", at=(0, 4)), CHOCO, 2)
    px = img.load()
    for x, y in ((4, 7), (5, 7), (8, 6), (9, 5), (12, 4), (6, 9), (10, 8)):
        if px[x, y][3]:
            px[x, y] = CHOCO[5]
    for x, y in ((5, 8), (6, 8), (9, 7), (10, 6)):
        if px[x, y][3]:
            px[x, y] = CHOCO[2]
    return img


def shard(ramp: list, gold: bool = False) -> Image.Image:
    """Broken pieces with flat faces: each half of a piece has its own light, and the ridge between them is the palest line."""
    img = new()
    px = img.load()
    for cx, cy, w, up, down in ((10.6, 7.6, 2.6, 5.4, 4.2), (4.6, 10.0, 2.3, 4.0, 3.6), (8.2, 12.2, 2.0, 2.6, 2.2)):
        inside = {(x, y) for x in range(N) for y in range(N) if abs(x - cx) / w + (abs(y - cy) / (up if y < cy else down)) <= 1.0}
        for x, y in inside:
            edge = {(x + 1, y), (x, y + 1)} - inside
            tone = 0 if edge else 5 if abs(x - cx + 0.3) < 0.6 else 4 if x < cx else 2
            px[x, y] = ramp[tone]
    if gold:
        for x, y in ((10, 6), (11, 8), (4, 9), (5, 11), (8, 12)):
            px[x, y] = GOLD[4 if x % 2 else 5]
    return img


def vial(liquid: Callable | list) -> Image.Image:
    """A round bottle with a cork; the drink stands up to its shoulder."""
    img, body = new(), disc(7.5, 10, 4.9)
    relief(img, body | shape("####", "####", "####", at=(6, 4)), GLASS, 1)
    relief(img, {(x, y) for x, y in disc(7.5, 10, 3.9) if y >= 8}, liquid, 3)
    relief(img, shape("####", "####", at=(6, 2)), STICK, 1)
    px = img.load()
    px[5, 8] = px[5, 9] = px[6, 7] = (255, 255, 255, 230)
    return img


def rainbow(x: int, y: int) -> list:
    return (pal("9a4a78 b8608f d884ac eba3c2 f3b9d1 ffe0ec"), pal("8a7430 ab9040 cfb45c e4cd7c eeda94 fff4c4"), pal("3b7a5c 4f9673 71b792 93d0ac abdcbf d5f5e2"), pal("41628f 567bab 7a9fcb 9bbce0 b1cdea dcecfb"))[(x + y) // 2 % 4]


def lump(ramp: list, seed: int, cx=7.5, cy=8.5, r=4.6) -> Image.Image:
    img = new()
    relief(img, disc(cx, cy, r), ramp, seed)
    return img


def marshmallow() -> Image.Image:
    """A soft drum: a pale round top, a side that goes down into the shade."""
    img = new()
    px, tones = img.load(), dict(zip("abcdef", MALLOW))
    for y, row in enumerate(("....bbbbbb......", "..bbffffffbb....", ".bfffeeeeeeeb...", ".beeeeeeeeedcb..", ".bfdeeeeeddccb..", ".bfedddddcccbb..", ".beeeeddddccca..", ".bedeeddddccca..", ".beeedddddccca..",
                             "..bedddddccca...", "...bccccccba....", ".....aaaaaa.....")):
        for x, ch in enumerate(row):
            if ch != ".":
                px[x, y + 2] = tones[ch]
    return img


def wafer() -> Image.Image:
    img = new()
    slab(img, [(5.4, 1), (15, 4.4), (10.6, 12), (1, 8.4)], 2, BISCUIT, BISCUIT, 4)
    px = img.load()
    for x, y in ((6, 4), (9, 5), (12, 6), (4, 7), (10, 9)):                             # pricked
        px[x, y] = BISCUIT[0]
    for x, y in ((3, 6), (4, 6), (5, 7), (6, 7), (7, 7), (8, 8), (9, 8), (10, 8), (11, 9), (12, 9)):     # and scored where it is to break
        px[x, y] = BISCUIT[1]
    return img


def skewer(toasted: bool) -> Image.Image:
    img = new()
    px = img.load()
    for i in range(N - 1):
        px[i, 15 - i] = STICK[3 if i % 4 else 2]
        if i < N - 2:
            px[i + 1, 15 - i] = STICK[0]
    brown = pal("7a4a20 9a6230 bf8446 d6a263 e3b87e f4d9ac")
    for k, (cx, cy) in enumerate(((4.5, 10.5), (8, 7), (11.5, 3.5))):
        relief(img, disc(cx, cy, 2.6), (lambda x, y, cy=cy: brown if y > cy or (x * 3 + y) % 4 == 0 else MALLOW) if toasted else MALLOW, k)
    return img


def smore() -> Image.Image:
    """From below: a cracker, chocolate, marshmallow that swells out, a cracker."""
    img = new()
    for down, inset, thick, top, side, seed in ((5.6, 0, 1, BISCUIT, BISCUIT, 4), (3.8, 0.2, 1, CHOCO, CHOCO, 5), (2, 0.4, 2, MALLOW, MALLOW[:2] + MALLOW[4:5], 6), (0, 0, 1, BISCUIT, BISCUIT, 7)):
        slab(img, [(x + (inset if x < 8 else -inset), y + down) for x, y in ((5.4, 1), (15, 3.6), (10.6, 8.6), (1, 6))], thick, top, side, seed)
    return img


def apple() -> Image.Image:
    img, body = new(), shape("..###..###..", ".##########.", "############", "############", "############", "############", ".##########.", ".##########.", "..########..", "...##..##...", at=(2, 5))
    coat = pal("5f2f10 7f4418 a05c22 b87231 c98744 eec07c")
    relief(img, body, lambda x, y: RED if y > (9, 10, 11, 10, 9, 10, 11, 10, 9, 10, 10, 9)[(x - 2) % 12] else coat, 4)
    relief(img, {(7, 6), (8, 6), (7, 5), (8, 5), (7, 4), (8, 4), (7, 3), (8, 3), (7, 2), (8, 2), (7, 1), (8, 1)}, STICK)
    return img


def truffle() -> Image.Image:
    img = new()
    relief(img, disc(7.5, 8, 5.4), GOLD, 7)
    px = img.load()
    for x, y in ((6, 4), (8, 5), (10, 7), (5, 7), (7, 8), (9, 10), (4, 9), (11, 9), (6, 11)):                             # crinkled foil
        px[x, y], px[x + 1, y] = GOLD[5], GOLD[2]
    relief(img, shape(".##########.", "..########..", at=(2, 12)), lambda x, y: CHOCO if x % 3 else pal("4a3020 5b3a28 6b4630 7d553c 8a6046 a77c5e"), 1)
    return img


def wrench() -> Image.Image:
    """An open jaw above, a ring below."""
    img = new()
    bar_ = {(x, y) for x in range(N) for y in range(N) if abs(x + y - 15) <= 1 and 4 <= x <= 11 and 4 <= y <= 11}
    jaw = {(x, y) for x, y in disc(11.6, 3.4, 3.7) if not (abs((x - 11.6) + (y - 3.4)) < 1.5 and (x - 11.6) - (y - 3.4) > 0)}
    ring = disc(3.2, 11.8, 3.1) - disc(3.2, 11.8, 1.2)
    relief(img, bar_ | jaw | ring, BRASS, 3)
    return img


def key() -> Image.Image:
    img = new()
    bow = {(x, y) for x in range(N) for y in range(N) if (abs(x - 4.5) + abs(y - 4.5) <= 4.2)} - {(4, 4), (5, 4), (4, 5), (5, 5)}
    relief(img, bow | {(i, i) for i in range(7, 14)} | {(i + 1, i) for i in range(7, 13)} | {(11, 13), (10, 14), (9, 12), (8, 13)}, GOLD, 5)
    px = img.load()
    for x, y in ((4, 4), (5, 5)):
        px[x, y] = RED[3]
    return img


def haft(img: Image.Image, start: int, end: int) -> None:
    """A stick of peppermint from the lower left to the upper right, two pixels wide with a rim, red and white in turns."""
    mask = {(x, 15 - x + d) for x in range(start, end) for d in (0, 1)} | {(x + 1, 15 - x) for x in range(start, end)}
    relief(img, mask, lambda x, y: RED if (x - y + 40) // 3 % 2 else WHITE)


def battleaxe() -> Image.Image:
    """Two blades that flare out from the haft, candy red at the root and frosted sugar along the edge."""
    img = new()
    haft(img, 1, 13)
    head, sharp = set(), set()
    for x in range(N):
        for y in range(N):
            u, v = ((x - 9.6) - (y - 5.4)) / math.sqrt(2), abs((x - 9.6) + (y - 5.4)) / math.sqrt(2)
            if 0.9 < v <= 5.6 - 0.05 * u * u and abs(u) <= 1.0 + 0.62 * v:
                head.add((x, y))
                if v > 3.4:
                    sharp.add((x, y))
    relief(img, head, lambda x, y: SUGAR if (x, y) in sharp else RED, 3)
    px = img.load()
    for x, y in ((9, 6), (10, 5)):
        px[x, y] = BRASS[4]
    for x, y in ((8, 7), (11, 4), (10, 6), (9, 7)):
        if px[x, y][3]:
            px[x, y] = BRASS[2]
    return img


def pickaxe() -> Image.Image:
    img = new()
    haft(img, 1, 12)
    head = shape("....#####.......", "...##########...", "....##########..", "........######..", "..........#####.", "...........####.", "...........####.", "............###.", "............###.", "............###.", "............###.", ".............#..", at=(0, 1))
    relief(img, head, lambda x, y: SUGAR if x < 6 or y > 9 else (RED if (x + y) // 2 % 2 else WHITE), 5)
    return img


def cluster(ramp: list) -> Image.Image:
    """Sugar that grew in points: broad at the root, sharp at the tip, two faces each. It stands as a block, so it is lit from the left and not rimmed."""
    img = new()
    px = img.load()
    for foot, lean, length, half in ((8.4, 4, 10.4, 2.6), (4.6, -44, 8.8, 2.4), (11.6, 46, 9.2, 2.4), (10.4, 22, 13.0, 2.7), (5.8, -18, 14.2, 2.9), (8.2, 6, 7.0, 2.4)):
        sx, sy = math.sin(math.radians(lean)), -math.cos(math.radians(lean))
        for y in range(N):
            for x in range(N):
                dx, dy = x + 0.5 - foot, y + 0.5 - 16
                along, across = dx * sx + dy * sy, -dx * sy + dy * sx
                wide = min(half, (length - along) * 0.27 + 0.3)
                if along < -1 or along > length or abs(across) > wide:
                    continue
                side = across / wide
                tone = 5 if -0.30 < side < 0.05 and along > length * 0.3 else 4 if side < 0 else 2 if side < 0.6 else 1
                if along < 2.5:
                    tone = max(0, tone - 1)
                px[x, y] = ramp[tone]
    return img


def mill_wheel() -> Image.Image:
    """The wheel as the smith would sketch it: a rim with eight paddles, four spokes, an axle."""
    img = Image.new("RGBA", (16, 16))
    px, tones = img.load(), pal("2c1a12 4d3022 6e4a37 8a614a")
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            far = (dx * dx + dy * dy) ** 0.5
            light = 1 if dx + dy > 3 else 2 if dx + dy > -5 else 3
            if 4.9 <= far < 6.4:
                px[x, y] = tones[light]
            elif far < 1.6:
                px[x, y] = tones[3 if dx + dy < 0 else 1]
            elif far < 5 and (abs(dx) < 1 or abs(dy) < 1):
                px[x, y] = tones[light - 1]
    for x, y in ((7, 0), (8, 0), (7, 15), (8, 15), (0, 7), (0, 8), (15, 7), (15, 8), (2, 2), (13, 2), (2, 13), (13, 13), (3, 2), (12, 13)):
        px[x, y] = tones[2 if x + y < 16 else 1]
    return img


def gift_minecart(jar: zipfile.ZipFile) -> Image.Image:
    """The game's own minecart with a present in it, laid out like the block in the chest and furnace minecarts: seen from a corner, a bright lid, one side in the light and one in the shade."""
    img = Image.open(io.BytesIO(jar.read("assets/minecraft/textures/item/minecart.png"))).convert("RGBA")
    tones = dict(zip("oedcbaigGw", pal("33100f 5e171a 7c1f24 a3292e b5363a cb5150 8a6420 b98a2c d9ae45 f3d682")))
    for y, row in enumerate(GIFT_IN_CART):
        for x, tone in enumerate(row):
            if tone in tones:
                img.putpixel((x, y), tones[tone])
    return img


# o outline, a b lid, c the side in the light, d e the side in the shade, i g G w ribbon from dark to bright
GIFT_IN_CART = (
    ".......ooo......",
    ".....ooabGo.....",
    "...ooGabbgbo....",
    "..obawGiGwabo...",
    "..ocbbgwibbbdo..",
    "..oigGbagGbdee..",
    "...cgcbabbgde...",
    "....icdbdig.....",
    ".....cdde.......",
    "......e.........",
)


def locomotive() -> Image.Image:
    """The engine from the side: funnel, dome, boiler with its brass bands, the red cab, and the wheels under it."""
    img = Image.new("RGBA", (N, N))
    black, cab, tin = pal("17171a 212226 2c2e33 393c42 4a4e55 666b73"), pal("4a1a16 64241d 7f3126 984032 ab5140 c4705a"), pal("26282c 34373c 454950 5b6068 747a82 989ea6")
    relief(img, shape("#####", "#####", "#####", "#####", "#####", "#####", "#####", "#####", at=(10, 3)), cab, 3)
    relief(img, shape("########", "########", "########", "########", "########", at=(2, 6)), black, 5)
    px = img.load()
    for y, row in enumerate(((0, 0, 0, 0), (2, 4, 3, 1), (None, 4, 2, None), (None, 3, 1, None), (None, 3, 1, None))):      # the funnel, wider at the top
        for x, tone in enumerate(row):
            if tone is not None:
                px[2 + x, 1 + y] = black[tone]
    for x in range(9, 16):                                                         # the roof stands out on both sides
        px[x, 2] = tin[(2, 4, 4, 4, 3, 3, 1)[x - 9]]
    for x, y, c in ((7, 5, GOLD[4]), (8, 5, GOLD[2]), (1, 7, GOLD[5]), (1, 8, GOLD[3]), (11, 5, CARAMEL[4]), (12, 5, CARAMEL[5]), (13, 5, CARAMEL[3]), (11, 6, CARAMEL[3]), (12, 6, CARAMEL[4]), (13, 6, CARAMEL[2])):
        px[x, y] = c
    for y in range(6, 11):                                                         # brass bands round the boiler
        for x in (4, 7):
            px[x, y] = BRASS[(4, 4, 3, 2, 1)[y - 6]]
    for x in range(1, 15):
        px[x, 11] = tin[2 if x < 9 else 1]
    for cx in (3, 7, 12):                                                          # wheels with a brass hub
        for x, y, c in ((0, 0, 3), (1, 0, 4), (2, 0, 2), (0, 1, 4), (1, 1, None), (2, 1, 1), (0, 2, 2), (1, 2, 1), (2, 2, 0)):
            px[cx + x - 1, 12 + y] = BRASS[3] if c is None else tin[c]
    for x, y, c in ((0, 12, 4), (1, 12, 2), (0, 13, 3), (1, 13, 2), (0, 14, 1)):      # the cowcatcher
        px[x, y] = tin[c]
    return img


def items(jar: zipfile.ZipFile) -> dict[str, Image.Image]:
    syrup, mint = pal("7a2148 9c2f60 c8477d de6596 ea84ac fbc3d7"), pal("1f7a68 2f9480 4bb8a2 6bcdb8 8adccb d2f7ee")
    return {
        "chocolate_bucket_liquid": bucket(jar, CHOCO), "caramel_bucket_liquid": bucket(jar, CARAMEL), "syrup_bucket_liquid": bucket(jar, syrup), "peppermint_spring_bucket_liquid": bucket(jar, mint), "pink_lemonade_bucket_liquid": bucket(jar, pal("b5677a cc8492 e3a6b0 eec0c4 f6d6d6 fdf0ec")),
        "cocoa_ingot": bar(), "crystallized_sugar_shard": shard(SUGAR), "truffle_shard": shard(CHOCO, True), "peppermint_essence": vial(lambda x, y: RED if (x + y) // 2 % 2 else WHITE),
        "marshmallow": marshmallow(), "graham_wafer": wafer(), "marshmallow_skewer": skewer(False), "toasted_marshmallow_skewer": skewer(True), "campfire_smore": smore(), "caramel_apple": apple(),
        "golden_truffle": truffle(), "mill_wheel": mill_wheel(), "rainbow_nectar": vial(rainbow), "sugar_rush_elixir": vial(syrup), "mint_rush_tonic": vial(mint),
        "festive_locomotive": locomotive(), "gift_minecart": gift_minecart(jar), "confectioners_brass_wrench": wrench(), "golden_confectioner_key": key(), "candy_cane_battleaxe": battleaxe(), "candy_cane_pickaxe": pickaxe(),
    }


CLUSTERS = {"mint_rock_candy_cluster": pal("3f9c82 5bb79c 78ccb2 93dcc5 b0ebd9 dffaf0"), "white_rock_candy_cluster": pal("93a9b4 aec1ca c6d6dc d9e5ea e9f1f4 ffffff"), "pink_rock_candy_cluster": pal("a9506c c46a86 d984a0 e79db4 f0b8c9 fde4ea")}

if __name__ == "__main__":
    jar = zipfile.ZipFile(sys.argv[1])
    shown = items(jar) | {n: cluster(r) for n, r in CLUSTERS.items()}
    base = Image.open(io.BytesIO(jar.read("assets/minecraft/textures/item/bucket.png"))).convert("RGBA")
    others = [Image.open(io.BytesIO(jar.read(f"assets/minecraft/textures/item/{n}.png"))).convert("RGBA") for n in ("diamond_axe", "golden_apple", "cookie", "honey_bottle")]
    cols, z = 10, 7
    pics = [Image.alpha_composite(base, i) if "bucket" in n else i for n, i in shown.items()] + others
    sheet = Image.new("RGB", (cols * 18 * z, -(-len(pics) // cols) * 18 * z), (139, 139, 139))
    for k, i in enumerate(pics):
        big = i.resize((16 * z, 16 * z), Image.NEAREST)
        sheet.paste(big, (k % cols * 18 * z + z, k // cols * 18 * z + z), big)
    sheet.save(sys.argv[2])
