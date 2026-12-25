"""Small things people keep because they are fond of them. sweet_assets.py calls this."""
from __future__ import annotations

import math
import os

from boxmodel import SIDES

NS = "frostbound"
MODELS = ("angel", "hung")
HUNG = (("evergreen_wreath", "Evergreen Wreath"), ("red_stocking", "Red Stocking"), ("green_stocking", "Green Stocking"))


def blocks(B) -> list:
    return [B("porcelain_angel", "Porcelain Angel", model="angel", tool=None), *(B(i, name, model="hung", tool=None, loot=f"filled:{NS}:gameplay/stocking" if i.endswith("stocking") else "self") for i, name in HUNG)]


def part(frm, to, uv) -> dict:
    """A box in model pixels. `uv` gives each side its piece of the sheet, one pixel of it to one of the model, like every texture of the game."""
    return {"from": list(frm), "to": list(to), "faces": {side: {"uv": list(uv[side]), "texture": "#porcelain"} for side in SIDES if side in uv}}


def spun(e: dict, whole: float) -> dict:
    """The whole figure turned about the middle of the block."""
    return e | ({"rotation": {"origin": [8, 8, 8], "axis": "y", "angle": whole}} if whole else {})


def fanned(e: dict, pivot, lean: float, whole: float) -> dict:
    """A part that leans about an upright figure's shoulder and then turns with the figure. An element carries one rotation only, so the two become one about the middle of the block."""
    (c, s), (cw, sw) = ((math.cos(math.radians(v)), math.sin(math.radians(v))) for v in (lean, whole))
    dx, dy, dz = (p - 8 for p in pivot)
    shift = (dx * c + dy * s - dx, dy * c - dx * s - dy, 0)
    # the turn about y after the lean about z, written as the game wants it: x first, then y, then z
    m = ((cw * c, -cw * s, sw), (s, c, 0), (-sw * c, sw * s, cw))
    x, y, z = (math.degrees(v) for v in (math.atan2(m[2][1], m[2][2]), -math.asin(m[2][0]), math.atan2(m[1][0], m[0][0])))
    return {**e, "from": [round(v + d, 4) for v, d in zip(e["from"], shift)], "to": [round(v + d, 4) for v, d in zip(e["to"], shift)],
            "rotation": {"origin": [8, 8, 8], "x": round(x, 4), "y": round(y, 4), "z": round(z, 4)}}


# The folds of a wing from the top: how far each leans, and how long it is. Together their ends make the scalloped edge
FOLDS = ((10, 5.8), (-3, 5.8), (-16, 5.7), (-29, 5.5), (-42, 5.2), (-55, 4.8))


def angel(whole: float) -> list:
    """Looks north. A slim gown that widens little by little, a smooth head without a face, and two pleated wings spread straight out like fans. Measured from a photograph of a real one."""
    out = []
    for w, d, y in ((6.5, 5, 0), (6, 4.5, 2), (5.5, 4, 4), (5, 3.5, 6), (4, 3, 8), (3, 2.5, 10)):
        front, flank = (4.5 - w / 2, 14 - y, 4.5 + w / 2, 16 - y), (12.5 - d / 2, 14 - y, 12.5 + d / 2, 16 - y)
        lid = (4.5 - w / 2, 3, 4.5 + w / 2, 4)                                                         # painted as dark as the sides look, so that the steps run together
        out.append(spun(part((8 - w / 2, y, 8 - d / 2), (8 + w / 2, y + 2, 8 + d / 2), {"up": lid, "down": lid, "north": front, "south": front, "east": flank, "west": flank}), whole))
    # an oval as far as pixels go: a block, and a narrower one that stands out above and below it
    for x0, y0, x1, y1 in ((6, 12.5, 10, 15.5), (6.5, 12, 9.5, 16)):
        u0, u1 = x0 + 2, x1 + 2
        face, cheek = (u0, 0, u1, 3), (12, 0, 15, 3)
        out.append(spun(part((x0, y0, 6.5), (x1, y1, 9.5), {"north": face, "south": face, "east": cheek, "west": cheek, "up": (u0, 0, u1, 1), "down": (u0, 2, u1, 3)}), whole))
    # each fold lies a little behind the one above it, on both sides, and has one shade: light and dark in turn, like the pleats of the gown
    for left in (False, True):
        for k, (lean, long) in enumerate(FOLDS):
            hinge, thick, v = 9 if left else 7, 0.5 - 0.07 * k, k % 2
            x0, x1 = (hinge, hinge + long) if left else (hinge - long, hinge)
            u, back, tip, root = (0, v, long, v + 1), (long, v, 0, v + 1), (long - 1, v, long, v + 1), (0, v, 1, v + 1)
            sides = {"south": u, "north": back, "east": tip, "west": root} if left else {"south": back, "north": u, "west": tip, "east": root}
            out.append(fanned(part((x0, 10.4, 8 - thick), (x1, 11.9, 8 + thick), {**sides, "up": u, "down": u}), (hinge, 11.9, 8), lean if left else -lean, whole))
    return out


def proud(name: str, x: int, y: int, c) -> float:
    """How far a pixel of the picture stands out from the wall: the bow lies on the wreath, and the cuff, the heel and the toe are thicker than the rest of the stocking."""
    if name == "evergreen_wreath":
        return 3 if y >= 9 and c[0] > c[1] else 2
    return 0.5 if y < 2 else 3 if y < 5 else 2


def cut_out(name: str, picture) -> list:
    """The picture cut out and given a thickness, a box for every run of pixels in a row, looking north. Rows that are alike become one box."""
    alpha, runs = picture.load(), []
    for y in range(16):
        x = 0
        while x < 16:
            if not alpha[x, y][3]:
                x += 1
                continue
            a, deep = x, proud(name, x, y, alpha[x, y])
            while x < 16 and alpha[x, y][3] and proud(name, x, y, alpha[x, y]) == deep:
                x += 1
            same = next((r for r in runs if r[:3] == [a, x, deep] and r[4] == y), None)
            if same:
                same[4] = y + 1
            else:
                runs.append([a, x, deep, y, y + 1])
    out = []
    for a, b, deep, y0, y1 in runs:
        face = lambda *uv: {"uv": list(uv), "texture": "#sheet"}  # noqa: E731
        out.append({"from": [16 - b, 16 - y1, 16 - deep], "to": [16 - a, 16 - y0, 16], "faces": {"north": face(a, y0, b, y1), "east": face(a, y0, a + 1, y1), "west": face(b - 1, y0, b, y1),
                                                                                                  "up": face(a, y0, b, y0 + 1), "down": face(a, y1 - 1, b, y1)}})
    return out


def goods(parcel: str) -> list:
    """What looks out over the cuff of a stocking that has been filled: the crook of a candy cane, and the corner of a parcel."""
    def of(sheet, frm, to, uv):
        u0, v0 = uv
        (x0, y0, z0), (x1, y1, z1) = frm, to
        w, h, d = x1 - x0, y1 - y0, z1 - z0
        size = {"north": (w, h), "south": (w, h), "east": (d, h), "west": (d, h), "up": (w, d), "down": (w, d)}
        return {"from": list(frm), "to": list(to), "faces": {side: {"uv": [u0, v0, u0 + a, v0 + b], "texture": "#" + sheet} for side, (a, b) in size.items()}}
    return [of("cane", (9.6, 13.5, 13.7), (10.6, 16.6, 14.7), (4, 2)), of("cane", (10.6, 15.6, 13.7), (12.4, 16.6, 14.7), (7, 5)), of("cane", (11.4, 14.6, 13.7), (12.4, 15.6, 14.7), (8, 8)),
            of("parcel", (5.4, 13.5, 13.4), (8.4, 15.8, 15.3), (6.5, 6))]


def model(b, g) -> str | None:
    if b.model == "hung":
        from PIL import Image

        me = f"{NS}:block/{b.id}"
        with Image.open(os.path.join(g.ASSETS, "textures", "block", b.id + ".png")) as pic:
            boxes = cut_out(b.id, pic.convert("RGBA"))
        g.w(os.path.join(g.ASSETS, "models", "block", b.id + ".json"), {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": {"particle": me, "sheet": me}, "elements": boxes})
        full = b.id.endswith("stocking")
        if full:
            parcel = "green" if b.id.startswith("red") else "red"
            g.w(os.path.join(g.ASSETS, "models", "block", b.id + "_filled.json"), {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": {
                "particle": me, "sheet": me, "cane": f"{NS}:block/candy_cane_block", "parcel": f"{NS}:block/{parcel}_gift_block_side"}, "elements": boxes + goods(parcel)})
        ways = [(d, {"y": 90 * i} if i else {}) for i, d in enumerate(("north", "east", "south", "west"))]
        g.w(os.path.join(g.ASSETS, "blockstates", b.id + ".json"), {"variants": {f"facing={d},filled=true" if on else f"facing={d},filled=false" if full else f"facing={d}": {"model": me + "_filled" if on else me} | y
                                                                                 for on in ((False, True) if full else (False,)) for d, y in ways}})
        return g.generated_item(b.id, me)
    if b.model != "angel":
        return None
    me, bs = f"{NS}:block/{b.id}", os.path.join(g.ASSETS, "blockstates", b.id + ".json")
    tex = {"particle": me, "porcelain": me}
    for k in range(4):
        g.w(os.path.join(g.ASSETS, "models", "block", f"{b.id}_{k}.json"), {"parent": "minecraft:block/block", "textures": tex, "elements": angel(-22.5 * k)})
    # sixteen ways to look, like a head: 0 is south, and it goes on clockwise
    g.w(bs, {"variants": {f"rotation={r}": {"model": f"{me}_{r % 4}"} | ({"y": y} if (y := (180 + r // 4 * 90) % 360) else {}) for r in range(16)}})
    g.w(os.path.join(g.ASSETS, "models", "item", b.id + ".json"), {"parent": f"{me}_0", "display": {
        "gui": {"rotation": [20, 200, 0], "translation": [0, 0.75, 0], "scale": [0.95, 0.95, 0.95]},
        "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.9, 0.9, 0.9]},
        "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.45, 0.45, 0.45]},
        "thirdperson_righthand": {"rotation": [45, 180, 0], "translation": [0, 3, 1], "scale": [0.5, 0.5, 0.5]},
        "firstperson_righthand": {"rotation": [0, 170, 0], "translation": [0, 2.5, 0], "scale": [0.6, 0.6, 0.6]},
        "firstperson_lefthand": {"rotation": [0, 170, 0], "translation": [0, 2.5, 0], "scale": [0.6, 0.6, 0.6]}}})
    return f"{NS}:item/{b.id}"
