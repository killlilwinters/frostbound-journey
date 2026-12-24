"""What the machines of the Confectionery Works are made of: brass, dark iron, tempered chocolate. Painted with the brushes of soft.py like all other faces."""
from __future__ import annotations

import numpy as np
from PIL import Image

from soft import N, courses, noise, plate, ramp, slopes, spread
from surfaces import BRASS, hx, pal

STEEL = pal("33343a 3c3e44 45474e 4e5158 585b62 63676d 6f7379 7f8388")
WARM = pal("6b5230 7a6038 896d42 977a4c a48757 b19562 bfa471 d0b888")


def bricks() -> Image.Image:
    """Chocolate that was cooled slowly and laid like stone: broad bricks, close in tone, with a dull gleam along the upper edge."""
    rows = [(0, 8, [7, 15]), (8, 8, [3, 11])]
    return courses("tempered_chocolate_bricks", ramp(hx("442a1e"), hx("6a4634"), 6, 0.03), pal("33201a 3a251c"), rows, rough=0.7, bevel=0.7)[0]


def shutter() -> Image.Image:
    """A roller shutter: iron slats four lines high, each a little rounded, with old scratches where crates went under too early."""
    v = noise("steam_shutter", "n")
    img = Image.new("RGBA", (N, N))
    px = img.load()
    for y in range(N):
        for x in range(N):
            tone = (5, 4, 3, 1)[y % 4] + (0.7 if v[y, x] > 0.45 else -0.7 if v[y, x] < -0.5 else 0)
            px[x, y] = STEEL[int(np.clip(round(tone), 0, 6))]
    for x, y, long in ((3, 5, 4), (10, 9, 3)):
        for i in range(long):
            px[x + i, y] = STEEL[7 if i == 1 else 6]
    return img


def vault_plate() -> Image.Image:
    return plate("vault_plate", STEEL, frame=False, wave=7.0)


def vault_rib() -> Image.Image:
    """The brass that holds the plates together, with one rivet in each corner."""
    img = plate("vault_rib", WARM)
    px = img.load()
    for x, y in ((2, 2), (12, 2), (2, 12), (12, 12)):
        px[x, y], px[x + 1, y], px[x, y + 1], px[x + 1, y + 1] = WARM[7], WARM[6], WARM[5], WARM[1]
    return img


def vault_dial() -> Image.Image:
    """The round of the lock, twelve pixels across: a ring of brass, a darker field, and the hole for a key as long as a hand."""
    img = plate("vault_dial", BRASS, frame=False)
    px = img.load()
    for y in range(N):
        for x in range(N):
            r = np.hypot(x - 7.5, y - 7.5)
            if r > 6.2:
                continue
            if r > 4.9:
                px[x, y] = BRASS[6 if x + y < 14 else 2]
            elif r > 4.0:
                px[x, y] = BRASS[1 if x + y < 14 else 4]
    for x, y in ((7, 5), (8, 5), (6, 6), (7, 6), (8, 6), (9, 6), (7, 7), (8, 7), (7, 8), (8, 8), (7, 9), (8, 9), (6, 10), (7, 10), (8, 10), (9, 10)):
        px[x, y] = hx("2a211a" if y > 5 else "3a2e22")
    return img


def gauge(turns: int) -> Image.Image:
    """A dial eight pixels wide in the upper left of the sheet: cream, a red corner that nobody should reach, and a needle."""
    img = Image.new("RGBA", (N, N))
    px = img.load()
    face, rim = pal("d9d0bb e6decb efe9da"), (BRASS[6], BRASS[2])
    v = noise("pressure_gauge", "d")
    for y in range(8):
        for x in range(8):
            edge = x in (0, 7) or y in (0, 7)
            px[x, y] = rim[0 if y == 0 or x == 0 and y < 7 else 1] if edge else face[int(np.clip(1 + v[y, x], 0, 2))]
    px[6, 3] = px[6, 4] = hx("b5524a")
    px[5, 2] = hx("c98a5a")
    for x, y in ({0: ((3, 4), (2, 5)), 1: ((3, 4), (2, 3)), 2: ((3, 4), (3, 3), (4, 2)), 3: ((3, 4), (4, 4), (5, 3))}[turns]):
        px[x, y] = hx("3b3230")
    px[3, 5] = px[4, 5] = BRASS[2]
    return img


def belt() -> Image.Image:
    """Sixteen frames of rubber the colour of liquorice with an iron slat every eighth line."""
    web = spread(slopes("sweet_belt", 90, 4.2, 1.6, 0.18, 0.8), pal("2c2a2b 312f30 363435 3c3a3a"))
    bar = spread(slopes("sweet_belt.bar", 0, 5.0, 1.6, 0.1), pal("4b4a4d 545357 5e5d61"))
    strip = Image.new("RGBA", (N, N * 16))
    for f in range(16):
        for y in range(N):
            src = (y + f) % N
            for x in range(N):
                c = bar.getpixel((x, src)) if src % 8 == 0 else web.getpixel((x, src))
                strip.putpixel((x, f * N + y), hx("232122") if src % 8 == 1 else c)
    return strip


def frame() -> Image.Image:
    return spread(slopes("sweet_conveyor_frame", 15, 4.6, 1.8, 0.14, 0.8), pal("3d3b3c 454345 4e4c4e 575558 615f62"))


BLOCKS = {
    "tempered_chocolate_bricks": bricks, "steam_shutter": shutter, "vault_plate": vault_plate, "vault_rib": vault_rib, "vault_dial": vault_dial, "sweet_conveyor_frame": frame,
    **{f"pressure_gauge_{n}": (lambda n=n: gauge(n)) for n in range(4)},
}
