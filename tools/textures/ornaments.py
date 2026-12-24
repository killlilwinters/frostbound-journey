"""Faces of the ornaments people put on their shelves. sweets.py gathers them in its BLOCKS."""
from __future__ import annotations

import numpy as np
from PIL import Image

from soft import N, noise
from surfaces import hx, pal

# Unglazed porcelain: warm where the light falls, a breath of blue grey in the folds. Vanilla's calcite and bone block lie in the same place.
PORCELAIN = pal("bdbab7 cbc8c5 d9d6d3 e5e2df edeae7 f4f2ef")


def porcelain_angel() -> Image.Image:
    """The sheet of the angel: a light and a dark fold of the wing at the upper left, the head beside them, then the ledges of the gown and the gown itself, front first and then the flank."""
    tone = np.full((N, N), 4.2)
    grain = noise("porcelain", "d")
    # the head is smooth, with the light on its brow and shade under the chin
    tone[0:3, 8:12] = np.array((5.0, 4.8, 3.9))[:, None]
    tone[0:3, 12:16] = np.array((4.7, 4.3, 3.3))[:, None]
    # pleats from the collar to the hem, darkest right under the chin. The game lights whatever faces up, so the ledges are painted darker
    pleat = np.arange(N) % 2
    tone[3] = np.where(pleat, 0.3, 1.5)
    tone[4:] = np.where(np.arange(N) < 9, np.where(pleat, 2.8, 4.8), np.where(pleat, 2.6, 4.5))
    tone[4] -= 1.0
    level = tone + 0.28 * grain
    # a fold of the wing is plain, and only a little darker at the shoulder
    level[0, 0:7] = (4, 4, 5, 5, 5, 5, 5)
    level[1, 0:7] = (2, 3, 3, 3, 3, 3, 3)
    return Image.fromarray(np.array(PORCELAIN, np.uint8)[np.clip(np.round(level), 0, 5).astype(int)], "RGBA").copy()


# What hangs on walls in winter. The greens are those of the festive garland, the reds those of its baubles.
NEEDLES = pal("1e3625 24402b 2f5236 3b6341 47704c")
RIBBON = pal("6d1f1d 842723 9e2f2a b5463c")
CREAM = pal("b9ae9c cdc3b2 ddd5c6 e9e3d7")


def evergreen_wreath() -> Image.Image:
    """Spruce twigs bent into a ring, needles standing off its rim, a few berries, a ribbon tied at its foot."""
    px, rough = np.zeros((N, N, 4), np.uint8), noise("wreath", "d")
    y, x = np.mgrid[0:N, 0:N] - 7.5
    y = y + 1
    r = np.hypot(x, y)
    body = (r < 6.7) & (r > 3.2)
    for ty, side in ((1, 0), (1, 1), (4, 0), (5, 1), (8, 0), (9, 1), (11, 0), (11, 1)):            # tips of twigs, right at the rim
        on = np.flatnonzero(body[ty])
        body[ty, on[-1] + 1 if side else on[0] - 1] = True
    level = 2.1 - 0.16 * (x + 1.4 * y) / 2 + 0.95 * rough - 1.0 * (r < 4.0) - 0.6 * (r > 6.2)   # light from the upper left, and shade inside the ring
    px[body] = np.array(NEEDLES, np.uint8)[np.clip(np.round(level), 0, 4).astype(int)][body]
    for bx, by in ((3, 3), (11, 2), (1, 7), (13, 7)):
        px[by, bx] = RIBBON[2]
        px[by + 1, bx] = RIBBON[0]
    bow = ("22....22", "202..202", "20233202", "22.33.22", "..2112..", ".22..22.", ".1....1.")
    for j, row in enumerate(bow):
        for i, c in enumerate(row):
            if c != ".":
                px[9 + j, 4 + i] = RIBBON[int(c)]
    return Image.fromarray(px, "RGBA").copy()


def stocking(wool: list) -> Image.Image:
    """Knitted: a cream cuff, a cream heel and toe, and a loop to hang it by."""
    rows = {0: (8, 9), 1: (8, 9), 2: (4, 11), 3: (4, 11), 4: (4, 11), 5: (5, 10), 6: (5, 10), 7: (5, 10), 8: (5, 10), 9: (5, 10), 10: (5, 11), 11: (5, 13), 12: (5, 14), 13: (6, 14), 14: (7, 13)}
    px, rough = np.zeros((N, N, 4), np.uint8), noise("stocking", "h")
    for y, (a, b) in rows.items():
        for x in range(a, b):
            cream = 2 <= y <= 4 or x >= 12 or y >= 11 and x - 5 <= y - 11 and x < 8 and y < 13
            shade = 2.2 + 0.7 * rough[y, x] - (0.6 if (x + abs(y % 4 - 2)) % 3 == 0 and y > 4 else 0) - (0.9 if x == b - 1 or y == 14 or y == 5 else 0) + (0.4 if x == a else 0)
            px[y, x] = (CREAM if cream else wool)[int(np.clip(round(shade), 0, 3))] if y > 1 else hx("6b5138", 255)
    return Image.fromarray(px, "RGBA").copy()


BLOCKS = {"porcelain_angel": porcelain_angel, "evergreen_wreath": evergreen_wreath, "red_stocking": lambda: stocking(RIBBON), "green_stocking": lambda: stocking(pal("24402b 2f5236 3b6341 4a7450"))}
