"""Draws block models without the game: a quick look at boxes, faces and pixels while a model is being made.

    python tools/assets/look.py out.png [--size 420] <model> <turn>,<tilt> [<turn>,<tilt> ...] [-- <model> ...]

A model is a path under models/, such as block/porcelain_angel_0. Turn 0 looks at its north side. Shaded the way the game shades sides; nothing here knows of light or neighbours.
"""
import json
import math
import os
import sys
from pathlib import Path

import numpy as np
from PIL import Image

ART = Path(os.environ.get("LOOK_ART") or Path(__file__).resolve().parents[2] / "src/main/resources/assets/frostbound")       # LOOK_ART: drafts that lie elsewhere


def corners(side, a, b):
    """Upper left, upper right and lower left of a face, as somebody sees it who stands before it."""
    (x0, y0, z0), (x1, y1, z1) = a, b
    return {"north": ((x1, y1, z0), (x0, y1, z0), (x1, y0, z0)), "south": ((x0, y1, z1), (x1, y1, z1), (x0, y0, z1)), "west": ((x0, y1, z0), (x0, y1, z1), (x0, y0, z0)),
            "east": ((x1, y1, z1), (x1, y1, z0), (x1, y0, z1)), "up": ((x0, y1, z0), (x1, y1, z0), (x0, y1, z1)), "down": ((x0, y0, z1), (x1, y0, z1), (x0, y0, z0))}[side]


def rotate(p, rot):
    if not rot:
        return np.array(p, float)
    o = np.array(rot["origin"], float)
    x, y, z = np.array(p, float) - o
    for axis in "xyz":                                                      # about several axes the game turns x first and z last
        t = math.radians(rot["angle"] if rot.get("axis") == axis else rot.get(axis, 0))
        c, s = math.cos(t), math.sin(t)
        x, y, z = {"y": (x * c + z * s, y, z * c - x * s), "x": (x, y * c - z * s, y * s + z * c), "z": (x * c - y * s, x * s + y * c, z)}[axis]
    return np.array((x, y, z)) + o


def draw(name, turn, tilt, size, ss=2):
    """Every face as a cloud of points, dense enough to leave no gaps; the nearest one wins."""
    model = json.loads((ART / "models" / f"{name}.json").read_text(encoding="utf-8"))
    pics = {k: np.asarray(Image.open(ART / "textures" / (v.split(":")[1] + ".png")).convert("RGBA")) for k, v in model["textures"].items() if v.startswith("frostbound:")}
    a, b, wide = math.radians(turn + 180), math.radians(tilt), size * ss
    scale, dense = wide / 25, wide / 25 * 1.5
    buffer, deep = np.full((wide * wide, 3), (120, 134, 150), float), np.full(wide * wide, -1e9)
    for e in model["elements"]:
        for side, f in e["faces"].items():
            p, q, r = (rotate(c, e.get("rotation")) for c in corners(side, e["from"], e["to"]))
            pic, (u0, v0, u1, v1) = pics[f["texture"][1:]], f["uv"]
            n = np.cross(r - p, q - p)
            n = n / np.linalg.norm(n)
            shade = abs(n[1]) * (1.0 if n[1] > 0 else 0.5) * abs(n[1]) + 0.8 * n[2] ** 2 + 0.6 * n[0] ** 2
            nu, nv = (max(2, int(np.linalg.norm(k) * dense)) for k in (q - p, r - p))
            s, t = (g.ravel() for g in np.meshgrid((np.arange(nu) + 0.5) / nu, (np.arange(nv) + 0.5) / nv))
            unit = pic.shape[1] / 16
            c = pic[np.clip(((v0 + (v1 - v0) * t) * unit).astype(int), 0, pic.shape[0] - 1), np.clip(((u0 + (u1 - u0) * s) * unit).astype(int), 0, pic.shape[1] - 1)]
            x, y, z = (p + np.outer(s, q - p) + np.outer(t, r - p) - (8, 7.5, 8)).T
            x, z = x * math.cos(a) - z * math.sin(a), x * math.sin(a) + z * math.cos(a)
            y, z = y * math.cos(b) - z * math.sin(b), y * math.sin(b) + z * math.cos(b)
            near = 60 / (60 - z)
            px, py = (wide / 2 + x * scale * near).astype(int), (wide / 2 - y * scale * near).astype(int)
            see = (px >= 0) & (px < wide) & (py >= 0) & (py < wide) & (c[:, 3] > 25)
            order = np.argsort(z[see], kind="stable")
            at, z, c = (py * wide + px)[see][order], z[see][order], c[see][order]
            front = z > deep[at]
            deep[at[front]], buffer[at[front]] = z[front], c[front, :3] * shade
    return Image.fromarray(np.clip(buffer, 0, 255).astype(np.uint8).reshape(wide, wide, 3), "RGB").resize((size, size), Image.LANCZOS)


def main():
    args, size = sys.argv[2:], 420
    if args[0] == "--size":
        size, args = int(args[1]), args[2:]
    rows, row = [], []
    for w in args + ["--"]:
        if w == "--":
            rows.append(row)
            row = []
        else:
            row.append(w)
    pics = [[draw(r[0], *map(float, v.split(",")), size) for v in r[1:]] for r in rows]
    sheet = Image.new("RGB", (size * max(map(len, pics)), size * len(pics)))
    for j, r in enumerate(pics):
        for i, p in enumerate(r):
            sheet.paste(p, (i * size, j * size))
    sheet.save(sys.argv[1])


if __name__ == "__main__":
    main()
