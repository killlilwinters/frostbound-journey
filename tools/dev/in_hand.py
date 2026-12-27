"""How much of every item one sees while holding it, without starting the game.

python tools/dev/in_hand.py                 all items of the mod, the worst first; ends with 1 if one is hidden
python tools/dev/in_hand.py <jar> minecraft  the same for the original game, to compare with
python tools/dev/in_hand.py --sheet out.png a b c   draws the view of single items

Each texture pixel of a model goes through the same steps as in ItemInHandRenderer and is put on a small screen.
"""
import functools
import io
import json
import math
import os
import sys
import zipfile

import numpy as np
from PIL import Image

ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", ".."))
OURS = os.path.join(ROOT, "src", "main", "resources", "assets")
GAME = os.path.join(ROOT, "run", "pack", "prod", "mc", "versions", "26.4.1", "26.4.1.jar")
W, H = 384, 216
FOCUS = 1 / math.tan(math.radians(35))
# Hidden is what shows fewer pixels than the smallest things of the original game do, or only the upper edge of a block: slabs show 1504 pixels and 13%, a button 431 and 37%.
LEAST, EDGE, SHARE = 280, 1200, 0.18


class Assets:
    def __init__(self, jar):
        self.zip = zipfile.ZipFile(jar)
        self.names = set(self.zip.namelist())

    def read(self, kind, name, end):
        space, _, path = name.rpartition(":")
        part = f"{space or 'minecraft'}/{kind}/{path}{end}"
        file = os.path.join(OURS, part)
        if os.path.exists(file):
            with open(file, "rb") as f:
                return f.read()
        return self.zip.read("assets/" + part) if "assets/" + part in self.names else None

    @functools.lru_cache(None)
    def model(self, name):
        raw = self.read("models", name, ".json")
        if raw is None:
            return dict(builtin=name.split("/")[-1], textures={}, display={})
        own = json.loads(raw)
        up = self.model(own["parent"]) if "parent" in own else dict(textures={}, display={})
        out = dict(up, textures={**up["textures"], **own.get("textures", {})}, display={**up["display"], **own.get("display", {})})
        if "elements" in own:
            out["elements"] = own["elements"]
        return out

    @functools.lru_cache(None)
    def alpha(self, name):
        raw = self.read("textures", name, ".png")
        if raw is None:
            return np.ones((16, 16), bool), np.full((16, 16, 3), 200, np.uint8)
        im = Image.open(io.BytesIO(raw)).convert("RGBA")
        if im.height > im.width and im.height % im.width == 0:
            im = im.crop((0, 0, im.width, im.width))
        a = np.asarray(im)
        return a[..., 3] > 20, a[..., :3]

    def texture(self, model, key):
        for _ in range(12):
            if isinstance(key, dict):
                key = key.get("sprite", "")
            if not key.startswith("#"):
                return key
            key = model["textures"].get(key[1:], "minecraft:missingno")
        return "minecraft:missingno"


def turn(axis, angle):
    c, s = math.cos(math.radians(angle)), math.sin(math.radians(angle))
    return np.array({"x": [[1, 0, 0], [0, c, -s], [0, s, c]], "y": [[c, 0, s], [0, 1, 0], [-s, 0, c]], "z": [[c, -s, 0], [s, c, 0], [0, 0, 1]]}[axis], float)


def spots(assets, model):
    """The middle, the size and the color of every texture pixel that is not see-through, in the coordinates of the model."""
    where, color = [], []
    if "elements" not in model:
        k = 0
        while f"layer{k}" in model["textures"]:
            solid, rgb = assets.alpha(assets.texture(model, f"#layer{k}"))
            n = solid.shape[0]
            for y, x in zip(*np.nonzero(solid)):
                step = 16 / n
                where.append([[(x + a) * step, 16 - (y + b) * step, 8] for a, b in ((0, 0), (1, 0), (1, 1), (0, 1))])
                color.append(rgb[y, x])
            k += 1
        return np.array(where, float), np.array(color)
    for e in model["elements"]:
        lo, hi = np.array(e["from"], float), np.array(e["to"], float)
        r = e.get("rotation")
        for side, face in e["faces"].items():
            axis, u, v = {"down": (1, 0, 2), "up": (1, 0, 2), "north": (2, 0, 1), "south": (2, 0, 1), "west": (0, 2, 1), "east": (0, 2, 1)}[side]
            at = lo[axis] if side in ("down", "north", "west") else hi[axis]
            uv = face.get("uv") or ([lo[u], lo[v], hi[u], hi[v]] if axis == 1 else [lo[u], 16 - hi[v], hi[u], 16 - lo[v]])
            solid, rgb = assets.alpha(assets.texture(model, face["texture"]))
            n = solid.shape[0]
            nu, nv = max(1, round(hi[u] - lo[u])), max(1, round(hi[v] - lo[v]))
            for i in range(nu):
                for j in range(nv):
                    tx = int((uv[0] + (uv[2] - uv[0]) * (i + 0.5) / nu) / 16 * n) % n
                    ty = int((uv[1] + (uv[3] - uv[1]) * (j + 0.5) / nv) / 16 * n) % n
                    if not solid[ty, tx]:
                        continue
                    quad = []
                    for a, b in ((0, 0), (1, 0), (1, 1), (0, 1)):
                        p = np.zeros(3)
                        p[axis] = at
                        p[u] = lo[u] + (hi[u] - lo[u]) * (i + a) / nu
                        t = (j + b) / nv
                        p[v] = lo[v] + (hi[v] - lo[v]) * (t if axis == 1 else 1 - t)
                        quad.append(p)
                    quad = np.array(quad)
                    if r:
                        o = np.array(r.get("origin", [8, 8, 8]), float)
                        turns = [(r["axis"], r["angle"])] if "axis" in r else [(k, r[k]) for k in "zyx" if r.get(k)]
                        for ax, angle in reversed(turns):
                            quad = (quad - o) @ turn(ax, angle).T + o
                    where.append(quad)
                    color.append(rgb[ty, tx])
    return np.array(where, float), np.array(color)


def held(display, left):
    """Matrix and shift from the model to the eyes of whoever holds it."""
    right = display.get("firstperson_righthand", {})
    d = display.get("firstperson_lefthand", right) if left else right
    sign = -1 if left else 1
    rot, move, size = d.get("rotation", [0, 0, 0]), np.array(d.get("translation", [0, 0, 0]), float), np.array(d.get("scale", [1, 1, 1]), float)
    m = turn("x", rot[0]) @ turn("y", rot[1] * sign) @ turn("z", rot[2] * sign) @ np.diag(size)
    move = np.clip(move, -80, 80) / 16 * [sign, 1, 1]
    return m, move + [0.56 * sign, -0.52, -0.72]


def view(assets, name, left=False, paint=None):
    """Pixels on the screen, and pixels there would be on a screen without edges."""
    model = assets.model(name)
    if "elements" not in model and "layer0" not in model["textures"]:
        return None
    quads, color = spots(assets, model)
    if not len(quads):
        return 0, 0
    m, move = held(model["display"], left)
    p = (quads / 16 - 0.5) @ m.T + move
    z = -p[..., 2]
    ok = (z > 0.05).all(axis=1)
    p, z, color = p[ok], z[ok], color[ok]
    x, y = (p[..., 0] * FOCUS / z * H / 2 + W / 2), (H / 2 - p[..., 1] * FOCUS / z * H / 2)
    # a texture pixel is about four screen pixels wide: a few points in each are enough
    steps = (0.1, 0.3, 0.5, 0.7, 0.9)
    w = np.array([((1 - a) * (1 - b), a * (1 - b), a * b, (1 - a) * b) for a in steps for b in steps])
    far = np.argsort(-z.mean(axis=1))
    i, j = np.floor(x[far] @ w.T).astype(int), np.floor(y[far] @ w.T).astype(int)
    on = (i >= 0) & (i < W) & (j >= 0) & (j < H)
    if paint is not None:
        paint[j[on], i[on]] = np.repeat(color[far][:, None], len(w), axis=1)[on]
    spot = np.unique(i * 100003 + j)
    return len(np.unique(i[on] * 100003 + j[on])), len(spot)


def models(node):
    """All models an item definition can show, and whether something is drawn by code."""
    if isinstance(node, dict):
        kind = node.get("type", "").split(":")[-1]
        if kind == "model":
            yield node["model"], False
        elif kind == "special":
            yield node["base"], True
        else:
            for v in node.values():
                yield from models(v)
    elif isinstance(node, list):
        for v in node:
            yield from models(v)


def items(assets, space):
    if space == "minecraft":
        names = [n.split("/")[-1][:-5] for n in assets.names if n.startswith("assets/minecraft/items/") and n.endswith(".json")]
    else:
        names = [n[:-5] for n in os.listdir(os.path.join(OURS, space, "items"))]
    return sorted(names)


def main():
    args = sys.argv[1:]
    if args[:1] == ["--sheet"]:
        assets, many = Assets(GAME), args[2:]
        across = min(4, len(many))
        sheet = Image.new("RGB", (across * (W + 6), -(-len(many) // across) * (H + 6)), "#222")
        for k, name in enumerate(many):
            first = next(iter(models(json.loads(assets.read("items", name if ":" in name else "frostbound:" + name, ".json"))["model"])))[0]
            paint = np.full((H, W, 3), (120, 150, 185), np.uint8)
            print(name, first, view(assets, first, paint=paint))
            sheet.paste(Image.fromarray(paint), (k % across * (W + 6), k // across * (H + 6)))
        sheet.save(args[1])
        return 0
    assets, space = Assets(args[0] if args else GAME), args[1] if len(args) > 1 else "frostbound"
    rows, code, seen = [], [], {}
    for item in items(assets, space):
        shown = dict(models(json.loads(assets.read("items", f"{space}:{item}", ".json"))["model"]))
        for name, special in shown.items():
            if name not in seen:
                seen[name] = [view(assets, name, left) for left in (False, True)] if not special else None
            if special or seen[name][0] is None:
                code.append(item)
                continue
            for left, (on, whole) in zip((False, True), seen[name]):
                rows.append((on, on / max(1, whole), item, name, "left" if left else "right"))
    bad = sorted(r for r in rows if r[0] < LEAST or r[0] < EDGE and r[1] < SHARE)
    for on, share, item, name, hand in bad:
        print(f"{on:6d} px {share:5.0%}  {item}  ({name}, {hand} hand)")
    print(f"{len(rows)} views of {len(items(assets, space))} items, {len(bad)} hidden or nearly so")
    if code:
        print("drawn by code, look at them in the game:", ", ".join(sorted(set(code))))
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
