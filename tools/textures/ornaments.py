"""Faces of the ornaments people put on their shelves. sweets.py gathers them in its BLOCKS."""
from __future__ import annotations

import numpy as np
from PIL import Image

from soft import N, noise
from surfaces import pal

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


BLOCKS = {"porcelain_angel": porcelain_angel}
