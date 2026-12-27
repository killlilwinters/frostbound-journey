"""Finds faces that fight for the same place: two visible faces of a model in one plane, one over the other, with different colours. The game draws both at the same depth and the picture flickers between them.

    python tools/mobs/fights.py [name ...]      looks at every exported rig and at every block and item model, and ends with 1 if there is anything to mend
    python tools/mobs/fights.py --mend          moves the smaller of two such boxes of a block or item model outwards by a hair; the generators of those models do this themselves when they are done.
                                                Rigs are mended when they are exported (riglib.settle)

Only what can be seen counts: the holes of a texture hide nothing, and two boxes that merely touch hide each other's faces."""
import glob
import json
import math
import os
import sys
import time

import numpy as np
from PIL import Image

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../src/main/resources/assets/frostbound")
CLOSE = 0.045                                                                       # sixteenths of a block; nearer than this two faces cannot be told apart from some way off
LEAST = 0.12                                                                        # square sixteenths that may flicker unseen
FACES = {"east": "right", "west": "left", "north": "front", "south": "back", "up": "top", "down": "bottom"}


def opened(path):
    """Right after a generator has written a file, Windows may still be looking at it."""
    for wait in (.2, .5, 1, 2, 0):
        try:
            return open(path, "w", encoding="utf8", newline="\n")
        except OSError:
            if not wait:
                raise
            time.sleep(wait)


def turn(axis, degrees):
    a = math.radians(degrees)
    c, s = math.cos(a), math.sin(a)
    return np.array({"x": [[1, 0, 0], [0, c, -s], [0, s, c]], "y": [[c, 0, s], [0, 1, 0], [-s, 0, c]], "z": [[c, -s, 0], [s, c, 0], [0, 0, 1]]}[axis], float)


def about(pivot, matrix):
    m = np.eye(4)
    m[:3, :3] = matrix
    m[:3, 3] = np.array(pivot, float) - matrix @ np.array(pivot, float)
    return m


def bedrock(pivot, rot):
    x, y, z = rot                                                                    # see riglib._around: x of the format is mirrored
    return about(pivot, turn("z", -z) @ turn("y", y) @ turn("x", -x))


class Face:
    def __init__(self, corners, pixels, who, thin, cube, inward=False):
        """corners: top left, top right, bottom left of the picture; thin: seen from both sides; inward: the picture lies in the plane as if seen from inside the box"""
        self.o, right, down = (np.array(c, float) for c in corners)
        self.a, self.b = right - self.o, down - self.o
        n = np.cross(self.a, self.b) * (-1 if inward else 1)
        self.area = float(np.linalg.norm(n))
        self.n = n / self.area if self.area > 1e-6 else n
        self.d = float(self.n @ self.o)
        self.px, self.who, self.thin, self.cube = pixels, who, thin, cube


def laid_on(f, g):
    """The same four corners in the same order: the game's own way to lay one picture over another (grass block), and the second always wins."""
    return not f.thin and all(np.allclose(p, q, atol=1e-6) for p, q in ((f.o, g.o), (f.a, g.a), (f.b, g.b)))


def meet(f, g):
    """How large the part is in which both can be seen and differ."""
    h, w = f.px.shape[:2]
    many = 2
    u, v = np.meshgrid((np.arange(w * many) + .5) / (w * many), (np.arange(h * many) + .5) / (h * many))
    mine = f.px[(v * h).astype(int), (u * w).astype(int)].astype(int)
    p = f.o + u[..., None] * f.a + v[..., None] * f.b - g.o
    s, t = p @ g.a / (g.a @ g.a), p @ g.b / (g.b @ g.b)
    inside = (s > .001) & (s < .999) & (t > .001) & (t < .999) & (mine[..., 3] > 25)
    if not inside.any():
        return 0.0
    gh, gw = g.px.shape[:2]
    other = g.px[np.clip((t * gh).astype(int), 0, gh - 1), np.clip((s * gw).astype(int), 0, gw - 1)].astype(int)
    clash = inside & (other[..., 3] > 25) & (np.abs(mine - other).max(-1) > 10)
    return float(clash.mean()) * f.area


def pairs(faces):
    """Every two faces that fight, and how large the place is."""
    faces = [f for f in faces if f.area > 1e-6 and f.px.size and (f.px[..., 3] > 25).any()]
    for i, f in enumerate(faces):
        for g in faces[i + 1:]:
            same = float(f.n @ g.n)
            if abs(same) < .9995 or same < 0 and not (f.thin or g.thin):
                continue
            if abs(f.d - math.copysign(g.d, g.d * same)) > CLOSE or f.cube == g.cube and not f.thin or laid_on(f, g):
                continue
            size = meet(f, g)
            if size >= LEAST:
                yield f, g, size


def fights(faces):
    return {f"{f.who} / {g.who}": size for f, g, size in pairs(faces)}


# ---------------------------------------------------------------------------------------------- rigs
def picture(name):
    for path in sorted(glob.glob(f"{ASSETS}/textures/**/{name}.png", recursive=True)):
        return np.asarray(Image.open(path).convert("RGBA"))
    return None


def rig(path):
    tex = picture(os.path.basename(path).split(".")[0])
    return None if tex is None else fights(rig_faces(json.load(open(path, encoding="utf8")), tex))


def rig_faces(geometry, tex):
    geometry, mats, faces = geometry["minecraft:geometry"][0], {}, []
    for bone in geometry["bones"]:
        m = mats[bone["parent"]] if "parent" in bone else np.eye(4)
        mats[bone["name"]] = m = m @ bedrock(bone["pivot"], bone.get("rotation", (0, 0, 0)))
        for k, c in enumerate(bone.get("cubes", [])):
            at = m @ bedrock(c["pivot"], c["rotation"]) if "rotation" in c else m
            (x0, y0, z0), (w, h, d), i = c["origin"], c["size"], c.get("inflate", 0)
            x1, y1, z1, x0, y0, z0 = x0 + w + i, y0 + h + i, z0 + d + i, x0 - i, y0 - i, z0 - i
            where = dict(front=((x0, y1, z0), (x1, y1, z0), (x0, y0, z0)), back=((x1, y1, z1), (x0, y1, z1), (x1, y0, z1)), right=((x0, y1, z1), (x0, y1, z0), (x0, y0, z1)),
                         left=((x1, y1, z0), (x1, y1, z1), (x1, y0, z0)), top=((x0, y1, z1), (x1, y1, z1), (x0, y1, z0)), bottom=((x0, y0, z1), (x1, y0, z1), (x0, y0, z0)))
            if isinstance(c["uv"], dict):
                uvs = {FACES[f]: (*t["uv"], *t["uv_size"]) for f, t in c["uv"].items()}
            else:
                u, v = c["uv"]
                uvs = dict(right=(u, v + d, d, h), front=(u + d, v + d, w, h), left=(u + d + w, v + d, d, h), back=(u + 2 * d + w, v + d, w, h), top=(u + d, v, w, d), bottom=(u + d + w, v, w, d))
            for f, (u, v, a, b) in uvs.items():
                u, v, a, b = (int(round(q)) for q in (u, v, a, b))
                if not a or not b or w == 0 and f not in ("right", "left") or h == 0 and f not in ("top", "bottom") or d == 0 and f not in ("front", "back"):
                    continue
                px = tex[v:v + b, u:u + a]
                if c.get("mirror"):
                    px = px[:, ::-1]
                faces.append(Face([(at @ np.array([*q, 1.0]))[:3] for q in where[f]], px, f"{bone['name']}[{k}].{f}", 0 in (w, h, d), (bone["name"], k), f == "bottom"))
    return faces


# ---------------------------------------------------------------------------------------------- block and item models
def model(name):
    if ":" not in name or not name.startswith("frostbound:"):
        return None
    path = f"{ASSETS}/models/{name.split(':')[1]}.json"
    if not os.path.exists(path):
        return None
    m = json.load(open(path, encoding="utf8"))
    base = model(m["parent"]) if "parent" in m else None
    out = dict(base or {"textures": {}})
    out["textures"] = {**out["textures"], **m.get("textures", {})}
    if "elements" in m:
        out["elements"] = m["elements"]
    return out


def sheet(textures, ref):
    seen = 0
    while ref.startswith("#") and seen < 9:
        ref, seen = textures.get(ref[1:], ""), seen + 1
        ref = ref.get("sprite", "") if isinstance(ref, dict) else ref
    path = f"{ASSETS}/textures/{ref.split(':')[-1]}.png"
    if not ref.startswith("frostbound:") or not os.path.exists(path):
        return np.full((16, 16, 4), (sum(map(ord, ref)) % 256, 90, 90, 255), np.uint8)                  # one of the game's own: a colour of its own will do
    im = Image.open(path).convert("RGBA")
    return np.asarray(im.crop((0, 0, im.width, min(im.width, im.height))))


def blocky(path):
    return fights(block_faces(path))


def mend(paths=None):
    """Grows the smaller of two boxes by a hair towards the side on which they fight, until nothing does. Returns the names of what it changed."""
    changed = []
    for path in paths or glob.glob(ASSETS + "/models/**/*.json", recursive=True):
        text = open(path, encoding="utf8").read()
        if '"elements"' not in text:
            continue
        own = json.loads(text)
        for _ in range(10):
            grown = set()
            for f, g, _size in pairs(block_faces(path)):
                room = lambda k: math.prod(max(b - a, .01) for a, b in zip(own["elements"][k]["from"], own["elements"][k]["to"]))  # noqa: E731
                k, side = min(((f.cube, f.who), (g.cube, g.who)), key=lambda c: room(c[0]))
                side = side.split(".")[1]
                if (k, side) not in grown:
                    grown.add((k, side))
                    end, axis, way = dict(east=("to", 0, 1), west=("from", 0, -1), up=("to", 1, 1), down=("from", 1, -1), south=("to", 2, 1), north=("from", 2, -1))[side]
                    own["elements"][k][end][axis] = round(own["elements"][k][end][axis] + way * .06, 3)
            if not grown:
                break
            with opened(path) as out:
                out.write(json.dumps(own, indent=2) + "\n" if text.startswith("{\n") else json.dumps(own, separators=(",", ":") if '": ' not in text else None) + ("\n" if text.endswith("\n") else ""))
            changed.append(os.path.basename(path)[:-5])
        else:
            raise ValueError(f"{path}: the boxes do not come to rest")
    return sorted(set(changed))


def block_faces(path):
    m = model("frostbound:" + os.path.relpath(path, ASSETS + "/models").replace("\\", "/")[:-5])
    if not m or "elements" not in m:
        return []
    faces = []
    for k, e in enumerate(m["elements"]):
        (x0, y0, z0), (x1, y1, z1), at = e["from"], e["to"], np.eye(4)
        if r := e.get("rotation"):
            turned = turn(r["axis"], r["angle"]) if "axis" in r else turn("z", r.get("z", 0)) @ turn("y", r.get("y", 0)) @ turn("x", r.get("x", 0))
            at = about(r["origin"], turned)
        where = dict(north=((x1, y1, z0), (x0, y1, z0), (x1, y0, z0)), south=((x0, y1, z1), (x1, y1, z1), (x0, y0, z1)), east=((x1, y1, z1), (x1, y1, z0), (x1, y0, z1)),
                     west=((x0, y1, z0), (x0, y1, z1), (x0, y0, z0)), up=((x0, y1, z0), (x1, y1, z0), (x0, y1, z1)), down=((x0, y0, z1), (x1, y0, z1), (x0, y0, z0)))
        own = dict(north=(16 - x1, 16 - y1, 16 - x0, 16 - y0), south=(x0, 16 - y1, x1, 16 - y0), east=(16 - z1, 16 - y1, 16 - z0, 16 - y0), west=(z0, 16 - y1, z1, 16 - y0), up=(x0, z0, x1, z1), down=(x0, 16 - z1, x1, 16 - z0))
        for f, t in e["faces"].items():
            px = sheet(m["textures"], t["texture"])
            u0, v0, u1, v1 = (q / 16 for q in t.get("uv", own[f]))
            s = 16
            us, vs = (np.clip(((a + (b - a) * (np.arange(s) + .5) / s) * n).astype(int), 0, n - 1) for a, b, n in ((u0, u1, px.shape[1]), (v0, v1, px.shape[0])))
            faces.append(Face([(at @ np.array([*q, 1.0]))[:3] for q in where[f]], np.rot90(px[np.ix_(vs, us)], -t.get("rotation", 0) // 90), f"{k}.{f}", False, k))
    return faces


def main() -> int:
    if sys.argv[1:] == ["--mend"]:
        print("mended:", ", ".join(mend()) or "nothing")
        return 0
    asked, bad = sys.argv[1:], 0
    rigs = sorted(glob.glob(ASSETS + "/geckolib/models/**/*.geo.json", recursive=True)) + sorted(glob.glob(ASSETS + "/rigs/*.json"))
    models = sorted(glob.glob(ASSETS + "/models/**/*.json", recursive=True))
    for path, look in [(p, rig) for p in rigs] + [(p, blocky) for p in models]:
        name = os.path.basename(path).split(".")[0]
        if asked and name not in asked:
            continue
        found = look(path)
        if found is None:
            print(f"{name}: no texture of its own, not looked at")
        elif found:
            bad += 1
            worst = sorted(found.items(), key=lambda kv: -kv[1])
            print(f"{name}: {len(found)}  " + "   ".join(f"{k} {v:.1f}" for k, v in worst[:6]))
    print(f"{len(rigs)} rigs and {len(models)} models, {bad} with faces that fight")
    return bad > 0


if __name__ == "__main__":
    sys.exit(main())
