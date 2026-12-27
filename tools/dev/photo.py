"""Pictures of a saved world without the game and without a graphics card: every ray is followed through the blocks on the processor.

photo.py <dimension folder> <list of shots> <out folder> [--size 960x540] [--far 170] [--night] [--fov 70] [--cut 100]
  a shot is one line:  name  x,y,z  x,y,z        where the camera stands and what it looks at; a y written as ~3 is counted from the ground there

Models and textures come from the client jar and from src/main/resources. What the game draws by hand (chests, signs, creatures) is drawn as plain boxes. It is for checking what
was built, not for judging how the game looks.
"""
import argparse
import concurrent.futures
import glob
import io
import json
import math
import os
import zipfile

import numpy as np
from PIL import Image

import region

ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../.."))
RESOURCES = os.path.join(ROOT, "src/main/resources/assets")
FACES = {"west": (0, 0), "east": (0, 1), "down": (1, 0), "up": (1, 1), "north": (2, 0), "south": (2, 1)}       # axis, side
SHADE = np.array([[0.62, 0.62], [0.5, 1.0], [0.8, 0.8]])
AIR = {"air", "cave_air", "void_air", "light", "structure_void", "barrier"}
TINTS = {"spruce_leaves": 0x619961, "birch_leaves": 0x80A755, "water": 0x4A78B4, "redstone_wire": 0x4B0000}
FLUIDS = {"water": "minecraft:block/water_still", "lava": "minecraft:block/lava_still"}
# what has no model of its own: boxes in sixteenths and a colour
PLAIN = {
    "chest": ([(1, 0, 1, 15, 14, 15)], 0x8A6430), "trapped_chest": ([(1, 0, 1, 15, 14, 15)], 0x8A6430), "ender_chest": ([(1, 0, 1, 15, 14, 15)], 0x24363B),
    "decorated_pot": ([(1, 0, 1, 15, 16, 15), (5, 16, 5, 11, 19, 11)], 0x8F4F37),
    "wall_hanging_sign": ([(0, 14, 6, 16, 16, 10), (1, 0, 7, 15, 10, 9), (3, 10, 7.5, 4, 14, 8.5), (12, 10, 7.5, 13, 14, 8.5)], 0x6E5232), "hanging_sign": ([(1, 0, 7, 15, 10, 9), (3, 10, 7.5, 4, 16, 8.5), (12, 10, 7.5, 13, 16, 8.5)], 0x6E5232),
    "wall_sign": ([(0, 4.3, 14.6, 16, 12.3, 16)], 0x6E5232), "sign": ([(0, 9.3, 7.3, 16, 17.3, 8.7), (7.3, 0, 7.3, 8.7, 9.3, 8.7)], 0x6E5232),          # the longer names first: a wall sign ends in "_sign" too
    "bed": ([(0, 3, 0, 16, 9, 16)], 0x9A3B34), "banner": ([(1, 0, 7, 15, 28, 9)], 0x7A3F6A), "skull": ([(4, 0, 4, 12, 8, 12)], 0xC9C7BC), "head": ([(4, 0, 4, 12, 8, 12)], 0xC9C7BC), "conduit": ([(5, 5, 5, 11, 11, 11)], 0xA08C6A),
}
CREATURES = {"cow": (0.9, 1.4), "sheep": (0.9, 1.3), "villager": (0.6, 1.95), "iron_golem": (1.4, 2.7), "horse": (1.4, 1.6), "pig": (0.9, 0.9), "chicken": (0.4, 0.7), "wolf": (0.6, 0.85), "fox": (0.6, 0.7), "rabbit": (0.4, 0.5), "goat": (0.9, 1.3)}


# a world only writes down what differs from the default of a block
DEFAULTS = {"axis": "y", "type": "bottom", "facing": "north", "shape": "straight", "half": "bottom", "layers": "1", "level": "0", "candles": "1", "up": "true", "hinge": "left", "thickness": "tip", "vertical_direction": "up",
            "tip_direction": "up", "face": "wall", "attachment": "floor", "part": "foot", "age": "0", "moisture": "0", "bites": "0", "honey_level": "0", "delay": "1", "mode": "compare", "rotation": "0", "power": "0", "books": "1", "tilt": "none"}
UPRIGHT = {"half": "lower"}            # doors and tall plants


def told(short, props, key):
    if key in props:
        return props[key]
    if key == "lit":
        return "true" if "campfire" in short else "false"
    if key == "shape" and "rail" in short:
        return "north_south"
    if key in ("north", "south", "east", "west") and short.endswith("_wall"):
        return "none"
    if key == "up" and not short.endswith("_wall"):
        return "false"
    return DEFAULTS.get(key, "false")


class Assets:
    def __init__(self):
        jars = glob.glob(os.path.expanduser("~/.gradle/caches/neoformruntime/artifacts/minecraft_*_client.jar"))
        self.jar = zipfile.ZipFile(max(jars, key=os.path.getmtime))
        self.models, self.images = {}, {}

    def read(self, kind, name, ending):
        space, path = name.split(":") if ":" in name else ("minecraft", name)
        own = os.path.join(RESOURCES, space, kind, path + ending)
        if os.path.exists(own):
            with open(own, "rb") as f:
                return f.read()
        try:
            return self.jar.read(f"assets/{space}/{kind}/{path}{ending}")
        except KeyError:
            return None

    def model(self, name):
        if name not in self.models:
            data = self.read("models", name, ".json")
            m = json.loads(data) if data else {}
            up = self.model(m["parent"]) if m.get("parent") and not m["parent"].startswith("builtin") else {"textures": {}, "elements": []}
            self.models[name] = {"textures": {**up["textures"], **m.get("textures", {})}, "elements": m.get("elements", up["elements"])}
        return self.models[name]

    def image(self, name):
        if isinstance(name, dict):
            name = name.get("sprite") or name.get("texture")
        if name not in self.images:
            data = self.read("textures", name, ".png")
            if data is None:
                pic = np.full((16, 16, 4), (200, 0, 200, 255), np.uint8)
            else:
                im = Image.open(io.BytesIO(data)).convert("RGBA")
                im = im.crop((0, 0, im.width, im.width))
                pic = np.asarray(im)
            self.images[name] = pic.astype(np.float32) / 255
        return self.images[name]

    def sheet(self, name):
        """A texture as it is, not cut to its first square."""
        data = self.read("textures", name, ".png")
        return None if data is None else np.asarray(Image.open(io.BytesIO(data)).convert("RGBA")).astype(np.float32) / 255


def meets(when, short, props):
    if "OR" in when:
        return any(meets(w, short, props) for w in when["OR"])
    if "AND" in when:
        return all(meets(w, short, props) for w in when["AND"])
    return all(told(short, props, k) in str(v).lower().split("|") for k, v in when.items())


def turn(axis, degrees):
    c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
    return np.array({"x": [[1, 0, 0], [0, c, -s], [0, s, c]], "y": [[c, 0, s], [0, 1, 0], [-s, 0, c]], "z": [[c, -s, 0], [s, c, 0], [0, 0, 1]]}[axis])


class Box:
    """One element of a model: the matrix that brings a point of the cell to it, its corners and its six pictures."""

    def __init__(self, low, high, pictures, back=None, shade=True):
        self.low, self.high, self.pictures, self.shade = np.array(low, float), np.array(high, float), pictures, shade
        self.m, self.t = back if back else (np.eye(3), np.zeros(3))


def picture(image, uv, turns, tint):
    """The part of a texture a face shows, as 16 x 16."""
    u0, v0, u1, v1 = uv
    k = (np.arange(16) + 0.5) / 16
    a, b = np.meshgrid(k, k)                       # a to the right, b down
    for _ in range(turns // 90 % 4):
        a, b = b, 1 - a
    n = image.shape[0]
    x, y = np.clip(((u0 + (u1 - u0) * a) * n / 16).astype(int), 0, n - 1), np.clip(((v0 + (v1 - v0) * b) * n / 16).astype(int), 0, n - 1)
    out = image[y, x].copy()
    if tint is not None:
        out[..., :3] *= np.array([tint >> 16 & 255, tint >> 8 & 255, tint & 255]) / 255
    return out


class State:
    def __init__(self, assets, name, props):
        self.name, short = name, name.split(":")[1]
        self.boxes, self.cube, self.clear = [], None, False
        self.air = short in AIR
        if self.air:
            return
        for end, (boxes, colour) in PLAIN.items():
            if (short == end or short.endswith("_" + end)) and not (end == "head" and "piston" in short):
                flat = np.ones((16, 16, 4), np.float32)
                flat[..., :3] = np.array([colour >> 16 & 255, colour >> 8 & 255, colour & 255]) / 255 * (0.92 + 0.08 * (np.indices((16, 16)).sum(0) % 2))[..., None]
                back = None
                if end.endswith("sign"):
                    wood = assets.image("minecraft:block/" + short[:-len(end) - 1] + "_planks")
                    flat = picture(wood, (0, 0, 16, 16), 0, None)
                    angle = {"north": 0, "south": 180, "west": 90, "east": -90}[props.get("facing", "north")] if "wall" in end else 180 - 22.5 * int(props.get("rotation", 0))
                    spin, middle = turn("y", angle), np.array([0.5, 0.5, 0.5])
                    back = (spin.T, middle - spin.T @ middle)
                self.boxes = [Box(np.array(b[:3]) / 16, np.array(b[3:]) / 16, [[flat, flat]] * 3, back) for b in boxes]
                return
        if short in FLUIDS or assets.read("textures", f"frostbound:block/{short}_still", ".png"):
            pic = picture(assets.image(FLUIDS.get(short, f"frostbound:block/{short}_still")), (0, 0, 16, 16), 0, TINTS.get(short))
            level = int(props.get("level", 0))
            if short == "water":
                pic[..., 3] = 0.72
            self.boxes = [Box((0, 0, 0), (1, 1 if level >= 8 or level == 0 else (8 - level) / 9, 1), [[pic, pic]] * 3)]
            self.clear = True
            return
        for part in self.parts(assets, name, props):
            self.add(assets, part, short)
        if len(self.boxes) == 1 and not self.boxes[0].low.any() and (self.boxes[0].high == 1).all():
            self.bake()

    def parts(self, assets, name, props):
        data = assets.read("blockstates", name, ".json")
        if data is None:
            return []
        data, found, short = json.loads(data), [], name.split(":")[1]
        variants = [({k: v for k, v in (pair.split("=") for pair in key.split(",") if "=" in pair)}, value) for key, value in data.get("variants", {}).items()]
        if variants:
            if any(want.get("half") == "lower" for want, _ in variants):
                props = {**UPRIGHT, **props}
            exact = [value for want, value in variants if all(told(short, props, k) == v for k, v in want.items())]
            found += exact[:1] or [value for want, value in variants if all(want.get(k, v) == v for k, v in props.items())][:1]            # a default nobody told us of: the first that does not contradict
        found += [p["apply"] for p in data.get("multipart", []) if meets(p.get("when", {}), short, props)]
        found = [{"model": f["texture"]} if isinstance(f, dict) and f.get("type", "").endswith("joined_glass") else f["winter"] if isinstance(f, dict) and f.get("type", "").endswith("by_year") and "share" not in f else f for f in found]
        found = [f[0] if isinstance(f, list) else f for f in found]
        return [f for f in found if "model" in f and assets.model(f["model"])["elements"]]

    def add(self, assets, part, short):
        model = assets.model(part["model"])
        # the game turns by x first and then by y, both clockwise
        spin = turn("y", -part.get("y", 0)) @ turn("x", -part.get("x", 0)) @ turn("z", -part.get("z", 0))
        for e in model["elements"]:
            back, middle = spin.T, np.array([0.5, 0.5, 0.5])
            m, t = back, middle - back @ middle
            r = e.get("rotation")
            if r:
                at, angles = np.array(r["origin"]) / 16, [(r["axis"], r["angle"])] if "axis" in r else [(a, r.get(a, 0)) for a in "zyx"]
                turned = np.eye(3)
                for axis, angle in angles:
                    turned = turned @ turn(axis, angle)
                if r.get("rescale") and "axis" in r:
                    grow = np.full(3, 1 / math.cos(math.radians(r["angle"])))
                    grow["xyz".index(r["axis"])] = 1
                    turned = turned @ np.diag(grow)
                inverse = np.linalg.inv(turned)
                m, t = inverse @ m, inverse @ (t - at) + at
            low, high, pictures = np.array(e["from"]) / 16, np.array(e["to"]) / 16, [[None, None] for _ in range(3)]
            for side, face in e.get("faces", {}).items():
                image = face["texture"]
                while isinstance(image, str) and image.startswith("#"):
                    image = model["textures"].get(image[1:], "missing")
                (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]
                uv = face.get("uv") or {"down": (x0, 16 - z1, x1, 16 - z0), "up": (x0, z0, x1, z1), "north": (16 - x1, 16 - y1, 16 - x0, 16 - y0), "south": (x0, 16 - y1, x1, 16 - y0),
                                        "west": (z0, 16 - y1, z1, 16 - y0), "east": (16 - z1, 16 - y1, 16 - z0, 16 - y0)}[side]
                tint = TINTS.get(short, 0x8FB39A if "grass" in short or "fern" in short else 0x71A06C) if face.get("tintindex", -1) >= 0 else None
                axis, far = FACES[side]
                pictures[axis][far] = picture(assets.image(image), uv, face.get("rotation", 0), tint)
            last = self.boxes[-1] if self.boxes else None
            if last and np.allclose(last.low, low) and np.allclose(last.high, high) and np.allclose(last.m, m) and np.allclose(last.t, t):
                for axis in range(3):                              # a second coat on the same box, such as the green edge of a grass block
                    for far in range(2):
                        over, under = pictures[axis][far], last.pictures[axis][far]
                        if over is not None:
                            last.pictures[axis][far] = over if under is None else np.where(over[..., 3:] > 0.1, over, under)
                continue
            self.boxes.append(Box(low, high, pictures, (m, t), e.get("shade", True) and e.get("shade_direction_override") != "up"))

    def bake(self):
        """A whole cube gets its six sides as they are seen in the world, so that no matrix is needed for it."""
        k, self.cube = (np.arange(16) + 0.5) / 16, np.zeros((3, 2, 16, 16, 4), np.float32)
        box = self.boxes[0]
        for axis in range(3):
            for far in range(2):
                a, b = np.meshgrid(k, k, indexing="ij")
                p = np.empty((256, 3))
                p[:, axis], p[:, (axis + 1) % 3], p[:, (axis + 2) % 3] = far, a.ravel(), b.ravel()
                normal = np.zeros(3)
                normal[axis] = 1 if far else -1
                own = np.rint(box.m @ normal).astype(int)
                side = int(np.argmax(np.abs(own)))
                pic = box.pictures[side][int(own[side] > 0)]
                if pic is not None:
                    self.cube[axis, far] = sample(pic, p @ box.m.T + box.t, side, int(own[side] > 0), box).reshape(16, 16, 4)
        self.clear = bool((self.cube[..., 3] < 0.99).any())


def sample(pic, p, axis, far, box):
    """Colours of points on a face, in the space of its box."""
    size = np.where(box.high - box.low > 1e-6, box.high - box.low, 1)
    q = (p - box.low) / size
    if axis == 1:
        a, b = q[:, 0], q[:, 2] if far else 1 - q[:, 2]
    elif axis == 2:
        a, b = q[:, 0] if far else 1 - q[:, 0], 1 - q[:, 1]
    else:
        a, b = 1 - q[:, 2] if far else q[:, 2], 1 - q[:, 1]
    return pic[np.clip((b * pic.shape[0]).astype(int), 0, pic.shape[0] - 1), np.clip((a * pic.shape[1]).astype(int), 0, pic.shape[1] - 1)]


class Scene:
    """All blocks round some cameras, as numbers of states in one big box."""

    def __init__(self, folder, low, high, assets, cut=None):
        self.low = np.array([low[0] >> 4 << 4, max(-64, low[1]) >> 4 << 4, low[2] >> 4 << 4])
        self.high = np.array([(high[0] | 15) + 1, (min(319, high[1]) | 15) + 1, (high[2] | 15) + 1])
        size = self.high - self.low
        self.ids, self.sky, self.lamp = np.zeros(size, np.uint16), np.full(size, 15, np.uint8), np.zeros(size, np.uint8)
        self.assets, self.figures = assets, {}
        self.states, known, self.creatures, missing, unknown = [State(assets, "minecraft:air", {})], {}, [], 0, set()
        for cx in range(self.low[0] >> 4, self.high[0] >> 4):
            for cz in range(self.low[2] >> 4, self.high[2] >> 4):
                c = region.chunk(os.path.join(folder, "region"), cx, cz)
                if c is None or "sections" not in c:
                    missing += 1
                    continue
                x, z, lit = cx * 16 - self.low[0], cz * 16 - self.low[2], set()
                for s in c["sections"]:
                    y = s["Y"] * 16 - self.low[1]
                    if y < 0 or y >= size[1]:
                        continue
                    where = np.s_[x:x + 16, y:y + 16, z:z + 16]
                    for key, into in (("SkyLight", self.sky), ("BlockLight", self.lamp)):
                        if key in s:
                            half = np.array(s[key], np.int8).view(np.uint8)
                            into[where] = np.stack([half & 15, half >> 4], 1).reshape(16, 16, 16).transpose(2, 0, 1)
                    if "SkyLight" in s:
                        lit.add(y)
                    if "block_states" not in s:
                        continue
                    numbers = []
                    for entry in s["block_states"]["palette"]:
                        if isinstance(entry, dict):
                            name = entry.get("") or entry.get("id") or entry.get("Name")
                            props = entry.get("properties") or entry.get("Properties") or {}
                        else:
                            name, props = entry, {}
                        key = (name, tuple(sorted(props.items())))
                        if key not in known:
                            state = State(assets, name, props)
                            known[key] = 0 if state.air or not state.boxes else len(self.states)
                            if known[key]:
                                self.states.append(state)
                            elif not state.air:
                                unknown.add(name)
                        numbers.append(known[key])
                    numbers = np.array(numbers, np.uint16)
                    if "data" in s["block_states"]:
                        longs, bits = np.array(s["block_states"]["data"], np.int64).view(np.uint64), max(4, (len(numbers) - 1).bit_length())
                        at = (longs[:, None] >> (np.arange(64 // bits, dtype=np.uint64) * np.uint64(bits))) & np.uint64((1 << bits) - 1)
                        self.ids[where] = numbers[at.ravel()[:4096].astype(int)].reshape(16, 16, 16).transpose(2, 0, 1)
                    else:
                        self.ids[where] = numbers[0]
                if not lit or "full" not in c.get("status", c.get("Status", "full")):
                    self.sky[x:x + 16, :, z:z + 16] = 15
                elif lit:
                    for y in range(0, min(lit), 16):
                        self.sky[x:x + 16, y:y + 16, z:z + 16] = 0
                e = region.chunk(os.path.join(folder, "entities"), cx, cz)
                for one in (e or {}).get("entities", []) or (e or {}).get("Entities", []):
                    self.creatures.append((one["id"].split(":")[1], one["Pos"], one))
        if unknown:
            print("not drawn:", *sorted(unknown))
        self.finish(cut)
        print(f"{size} blocks, {len(self.states)} states, {missing} chunks missing, {len(self.creatures)} creatures")

    def finish(self, cut=None):
        """Once ids, sky and lamp are filled in: what the rays need to know."""
        size = self.high - self.low
        if cut is not None:                                    # take the roofs off, to look into the rooms from above
            self.ids[:, cut - self.low[1]:] = 0
            self.sky[:] = 15
        cubes = [i for i, s in enumerate(self.states) if s.cube is not None]
        self.which = np.zeros(len(self.states), int)
        self.which[cubes] = np.arange(len(cubes))
        self.cubes = np.stack([self.states[i].cube for i in cubes])
        self.kind = np.array([0 if i == 0 else 3 if s.cube is None else 2 if s.clear else 1 for i, s in enumerate(self.states)], np.uint8)      # nothing, solid, see-through cube, any other shape
        self.solid = self.kind[self.ids] == 1
        # how many blocks a ray may safely jump
        near, self.free = self.ids != 0, np.zeros(size, np.uint8)
        for _ in range(12):
            self.free += ~near
            grown = near.copy()
            for axis in range(3):
                a = np.swapaxes(grown, 0, axis)
                b = a.copy()
                b[1:] |= a[:-1]
                b[:-1] |= a[1:]
                grown = np.swapaxes(b, 0, axis)
            near = grown

    def ground(self, x, z):
        column = np.nonzero(self.solid[x - self.low[0], :, z - self.low[2]])[0]
        return int(column[-1]) + self.low[1] + 1 if len(column) else 64

    # ---- light
    def bright(self, cell, night):
        x, y, z = cell
        sky, lamp = self.sky[x, y, z] / 15, self.lamp[x, y, z] / 15
        curve = lambda v: v / (4 - 3 * v)
        day = curve(sky)[:, None] * (np.array([0.17, 0.21, 0.33]) if night else np.array([0.96, 0.98, 1.0]))
        return np.clip(np.maximum(day, curve(lamp)[:, None] * np.array([1.0, 0.86, 0.66])) + 0.05, 0, 1.05)

    def corners(self, before, axis, spot):
        """How dark it is in the corner of a cube face, from the eight blocks round the open one before it."""
        out, size = np.ones(len(axis)), np.array(self.solid.shape)
        for a in range(3):
            pick = np.nonzero(axis == a)[0]
            if not len(pick):
                continue
            c, u, v = before[:, pick], (a + 1) % 3, (a + 2) % 3
            fu, fv = spot[pick, u], spot[pick, v]

            def full(du, dv):
                q = c.copy()
                q[u] = np.clip(q[u] + du, 0, size[u] - 1)
                q[v] = np.clip(q[v] + dv, 0, size[v] - 1)
                return self.solid[q[0], q[1], q[2]].astype(np.float32)

            side = {(i, j): full(i, j) for i in (-1, 0, 1) for j in (-1, 0, 1) if i or j}
            total = 0
            for i, wu in ((-1, 1 - fu), (1, fu)):
                for j, wv in ((-1, 1 - fv), (1, fv)):
                    total = total + wu * wv * np.where(side[i, 0] * side[0, j] > 0, 3, side[i, 0] + side[0, j] + side[i, j])
            out[pick] = 1 - 0.17 * total
        return out

    # ---- one picture
    def shoot(self, eye, look, width, height, fov, far, night):
        eye, look = np.array(eye, float), np.array(look, float)
        ahead = look - eye
        ahead /= np.linalg.norm(ahead)
        right = np.cross(ahead, (0, 1, 0))
        right /= np.linalg.norm(right)
        up, k = np.cross(right, ahead), math.tan(math.radians(fov) / 2)
        a, b = np.meshgrid((np.arange(width) + 0.5) / height * 2 - width / height, 1 - (np.arange(height) + 0.5) / height * 2)
        d = ahead + (a.ravel()[:, None] * right + b.ravel()[:, None] * up) * k
        d /= np.linalg.norm(d, axis=1)[:, None]
        d[np.abs(d) < 1e-9] = 1e-9
        n = len(d)
        horizon = np.array([0.05, 0.07, 0.13]) if night else np.array([0.80, 0.85, 0.91])
        zenith = np.array([0.02, 0.03, 0.08]) if night else np.array([0.55, 0.68, 0.86])
        sky = horizon + (zenith - horizon) * np.clip(d[:, 1:2] * 1.6, 0, 1)
        colour, left, last = np.zeros((n, 3)), np.ones(n), np.full(n, float(far))
        body = self.meet_creatures(eye, d, far)
        o, size = eye - self.low, np.array(self.ids.shape)
        a, b = -o / d, (size - o) / d                          # a camera outside of the box begins where its rays enter it
        t = np.clip(np.minimum(a, b).max(1), 0, None)
        t[t > 0] += 1e-6
        live, cell = np.arange(n), np.floor(o + d * t[:, None]).astype(int)
        axis, was = np.where(t > 0, np.minimum(a, b).argmax(1), 1), np.zeros(n, np.uint16)
        sign = np.where(d > 0, 1, -1)

        def paint(rays, colours, alpha, light, distance):
            fog = np.clip((distance - far * 0.55) / (far * 0.45), 0, 1)[:, None] ** 1.5
            seen = colours * light * (1 - fog) + sky[rays] * fog
            colour[rays] += (left[rays] * alpha)[:, None] * seen
            left[rays] *= 1 - alpha

        while len(live):
            dd = d[live]
            c = cell[live]
            inside = ((c >= 0) & (c < size)).all(1) & (t[live] < last[live])
            if body is not None:
                hit = t[live] >= body[0][live]
                if hit.any():
                    r = live[hit & inside]
                    if len(r):
                        q = np.clip(np.floor(o + d[r] * (body[0][r] - 0.01)[:, None]).astype(int), 0, size - 1).T
                        paint(r, body[1][r], np.ones(len(r)), self.bright(q, night), body[0][r])
                    left[live[hit]] = np.minimum(left[live[hit]], 0)
                    inside &= ~hit
            live, dd, c = live[inside], dd[inside], c[inside]
            if not len(live):
                break
            ids = self.ids[c[:, 0], c[:, 1], c[:, 2]]
            kind = self.kind[ids]
            gone = np.zeros(len(live), bool)
            for wanted in (1, 2):
                pick = np.nonzero((kind == wanted) & ((wanted == 1) | (ids != was[live])))[0]
                if not len(pick):
                    continue
                r, q, ax = live[pick], c[pick], axis[live[pick]]
                at = o + d[r] * t[r][:, None] - q
                side = (d[r, ax] < 0).astype(int)
                u, v = np.clip((at[np.arange(len(r)), (ax + 1) % 3] * 16).astype(int), 0, 15), np.clip((at[np.arange(len(r)), (ax + 2) % 3] * 16).astype(int), 0, 15)
                tex = self.cubes[self.which[ids[pick]], ax, side, u, v]
                before = q.copy()
                before[np.arange(len(r)), ax] -= sign[r, ax]
                before = np.clip(before, 0, size - 1).T
                shade = SHADE[ax, side] * self.corners(before, ax, at)
                paint(r, tex[:, :3] * shade[:, None], tex[:, 3], self.bright(before, night), t[r])
            others = np.nonzero(kind == 3)[0]
            if len(others):
                for number in np.unique(ids[others]):
                    pick = others[ids[others] == number]
                    if self.states[number].clear:
                        pick = pick[was[live[pick]] != number]
                    if len(pick):
                        self.shape(self.states[number], live[pick], c[pick], o, d, paint, t, night)
            was[live] = ids
            gone = left[live] < 0.02
            keep = ~gone
            live, dd, c = live[keep], dd[keep], c[keep]
            if not len(live):
                break
            # on to the next block, or over as many empty ones as there are
            free = self.free[c[:, 0], c[:, 1], c[:, 2]].astype(int)
            jump = free > 2
            if jump.any():
                r = live[jump]
                t[r] += (free[jump] - 1.01) / np.abs(d[r]).max(1)
                cell[r] = np.floor(o + d[r] * t[r][:, None]).astype(int)
            r = live[~jump]
            if len(r):
                edge = (cell[r] + (sign[r] > 0) - o) / d[r]
                ax = np.argmin(edge, 1)
                t[r] = edge[np.arange(len(r)), ax]
                cell[r, ax] += sign[r, ax]
                axis[r] = ax
        colour += np.clip(left, 0, 1)[:, None] * sky
        return Image.fromarray((np.clip(colour, 0, 1) * 255).astype(np.uint8).reshape(height, width, 3))

    def shape(self, state, rays, cells, o, d, paint, t, night):
        """Anything that is not a whole cube: the nearest of its boxes that shows something."""
        best, tex, shade = np.full(len(rays), np.inf), np.zeros((len(rays), 4)), np.ones(len(rays))
        for box in state.boxes:
            p, w = (o - cells) @ box.m.T + box.t, d[rays] @ box.m.T
            w = np.where(np.abs(w) < 1e-9, 1e-9, w)
            a, b = (box.low - p) / w, (box.high - p) / w
            into, out = np.minimum(a, b), np.maximum(a, b)
            ax, enter = np.argmax(into, 1), into.max(1)
            ok = (enter <= out.min(1) + 1e-6) & (enter > 0) & (enter < best)
            for axis in range(3):
                for far in range(2):
                    pic = box.pictures[axis][far]
                    pick = np.nonzero(ok & (ax == axis) & ((w[:, axis] < 0) == bool(far)))[0]
                    if pic is None or not len(pick):
                        continue
                    colours = sample(pic, p[pick] + w[pick] * enter[pick][:, None], axis, far, box)
                    show = colours[:, 3] > 0.1
                    pick = pick[show]
                    normal = box.m.T[:, axis]
                    best[pick], tex[pick], shade[pick] = enter[pick], colours[show], float((SHADE[:, far] * normal ** 2).sum()) if box.shade else 1
        hit = np.nonzero(np.isfinite(best))[0]
        if len(hit):
            most = np.array(self.ids.shape) - 1
            cell, before = np.clip(cells[hit], 0, most).T, np.clip(np.floor(o + d[rays[hit]] * (t[rays[hit]] - 0.02)[:, None]).astype(int), 0, most).T
            above = cell.copy()
            above[1] = np.minimum(above[1] + 1, most[1])
            light = np.maximum(np.maximum(self.bright(cell, night), self.bright(before, night)), self.bright(above, night))         # a stair or a slab is as light as what is round it
            paint(rays[hit], tex[hit, :3] * shade[hit][:, None], tex[hit, 3], light, best[hit])

    def meet_creatures(self, eye, d, far):
        first, colours = np.full(len(d), np.inf), np.zeros((len(d), 3))
        for name, at, one in self.creatures:
            away = np.array(at, float) + (0, 0.7, 0) - eye
            if name in ("item", "marker", "area_effect_cloud") or np.linalg.norm(away) > far:
                continue
            along = d @ away
            near = np.nonzero((along > -2) & (np.linalg.norm(d * along[:, None] - away, axis=1) < 2.2))[0]         # only the rays that come close
            if not len(near):
                continue
            yaw = math.radians(float((one.get("Rotation") or [0])[0]))
            if name.endswith("minecart"):
                yaw += math.pi / 2
            ahead = np.array([-math.sin(yaw), 0, math.cos(yaw)])
            lean, flat = math.radians(float((one.get("Rotation") or [0, 0])[1])) if name == "festive_locomotive" else 0, ahead
            ahead, up = flat * math.cos(lean) - np.array([0, math.sin(lean), 0]), np.array([0, math.cos(lean), 0]) + flat * math.sin(lean)
            m = np.array([np.cross(ahead, up), up, -ahead])                                       # into the space of the figure, which looks north
            for box in self.figure(name, self.load(one, at) if name == "gift_minecart" else int(name == "festive_locomotive" and not one.get("Fuel", 1))):
                bm, bt = box.m @ m, box.t
                p, w = bm @ (eye - np.array(at, float)) + bt, d[near] @ bm.T
                w = np.where(np.abs(w) < 1e-9, 1e-9, w)
                a, b = (box.low - p) / w, (box.high - p) / w
                into, out = np.minimum(a, b), np.maximum(a, b)
                ax, enter = np.argmax(into, 1), into.max(1)
                ok = (enter <= out.min(1) + 1e-6) & (enter > 0) & (enter < first[near])
                for axis in range(3):
                    for side in range(2):
                        pick, pic = np.nonzero(ok & (ax == axis) & ((w[:, axis] < 0) == bool(side)))[0], box.pictures[axis][side]
                        if pic is None or not len(pick):
                            continue
                        seen = sample(pic, p + w[pick] * enter[pick][:, None], axis, side, box)
                        show = seen[:, 3] > 0.1
                        pick, seen, normal = pick[show], seen[show], np.linalg.inv(bm)[:, axis] * (1 if side else -1)
                        normal = normal / np.linalg.norm(normal)
                        light = sum(SHADE[k, int(normal[k] > 0)] * normal[k] ** 2 for k in range(3))
                        first[near[pick]] = enter[pick]
                        colours[near[pick]] = seen[:, :3] * np.maximum(light, seen[:, 3:] - 1)                # what glows has an alpha of two
        return (first, colours) if np.isfinite(first).any() else None

    @staticmethod
    def load(one, at):
        """The colour of the box in a gift cart: what is written down, or any."""
        shown = str((one.get("DisplayState") or {}).get("Name", ""))
        return next((k for k, c in enumerate(("red", "green", "blue", "gold")) if c in shown), int(abs(at[0] * 7 + at[2] * 13)) % 4)

    def figure(self, name, load=0):
        """The boxes of a creature, in blocks, looking north. Models of our own are read, a gift cart is put together, anything else is a plain box."""
        if (name, load) in self.figures:
            return self.figures[name, load]
        own, boxes = os.path.join(RESOURCES, "frostbound", "geckolib", "models", "entity", name + ".geo.json"), []

        def cut(sheet, u, v, w, h, flip=False):
            n = sheet.shape[1] / wide
            part = sheet[int(v * n):max(int(v * n) + 1, int((v + h) * n)), int(u * n):max(int(u * n) + 1, int((u + w) * n))]
            return part[:, ::-1] if flip else part

        if name.endswith("minecart"):
            wide, sheet = 64, self.assets.sheet("entity/minecart/minecart")
            side, floor = cut(sheet, 2, 2, 16, 8), cut(sheet, 2, 12, 20, 16)
            for low, high in (((-8, 3, -10), (8, 11, -8)), ((-8, 3, 8), (8, 11, 10)), ((-8, 3, -8), (-6, 11, 8)), ((6, 3, -8), (8, 11, 8))):
                boxes.append(Box(np.array(low) / 16, np.array(high) / 16, [[side, side], [side[-2:], side[:2]], [side, side]]))
            boxes.append(Box((-0.5, 1 / 16, -0.625), (0.5, 3 / 16, 0.625), [[floor[:2], floor[:2]], [floor.transpose(1, 0, 2)] * 2, [floor[:2], floor[:2]]]))
            what, deep = {"minecart": ("minecraft:air", 6), "chest_minecart": ("minecraft:chest", 8), "furnace_minecart": ("minecraft:furnace", 6), "tnt_minecart": ("minecraft:tnt", 6),
                          "gift_minecart": (f"frostbound:{('red', 'green', 'blue', 'gold')[load]}_gift_block", 6)}.get(name, ("minecraft:air", 6))
            for b in State(self.assets, what, {}).boxes:
                m = b.m / 0.75                                                                                  # as the game shows a block in a cart: three quarters as big
                boxes.append(Box(b.low, b.high, b.pictures, (m, b.t + m @ np.array([0.375, -0.375 + 0.75 * (8 - deep) / 16, 0.375]))))
        elif os.path.exists(own):
            with open(own, encoding="utf8") as f:
                geo = json.load(f)["minecraft:geometry"][0]
            wide, sheet, glow = geo["description"]["texture_width"], self.assets.sheet("frostbound:entity/" + name), self.assets.sheet("frostbound:entity/" + name + "_glowmask")
            sheet = sheet.copy()
            if load:                                                                                            # its fire is out
                sheet = self.assets.sheet("frostbound:entity/" + name + "_cold").copy()
            elif glow is not None:
                sheet[glow[..., 3] > 0.1, 3] = 2
            for bone in geo["bones"]:
                for c in bone.get("cubes", []):
                    (x, y, z), (w, h, l), uv, g = c["origin"], c["size"], c["uv"], c.get("inflate", 0)
                    if isinstance(uv, dict):                                                                    # every side has a place of its own on the sheet
                        def side(which):
                            at = uv.get(which)
                            if at is None: return np.zeros((1, 1, 4), np.float32)
                            (a, b), (m, n) = at["uv"], at.get("uv_size", (1, 1))
                            return cut(sheet, int(min(a, a + m)), int(min(b, b + n)), max(1, int(abs(m))), max(1, int(abs(n))))
                        boxes.append(Box((np.array([-x - w, y, z]) - g) / 16, (np.array([-x, y + h, z + l]) + g) / 16, [[side("east"), side("west")], [side("down"), side("up")], [side("north"), side("south")]]))
                        continue
                    u, v = uv
                    r, f, e, b = cut(sheet, u, v + l, l, h), cut(sheet, u + l, v + l, w, h), cut(sheet, u + l + w, v + l, l, h), cut(sheet, u + 2 * l + w, v + l, w, h)       # right, front, left, back
                    # the file counts x to the left of the creature, the figure to the right
                    boxes.append(Box((np.array([-x - w, y, z]) - g) / 16, (np.array([-x, y + h, z + l]) + g) / 16, [[e, r], [cut(sheet, u + l + w, v, w, l, True), cut(sheet, u + l, v, w, l)[:, ::-1]], [f, b]]))
        else:
            across, high = CREATURES.get(name, (0.7, 1.6))
            flat = np.ones((1, 1, 4), np.float32)
            flat[..., :3] = (0.55, 0.74, 0.92)
            boxes = [Box((-across / 2, 0, -across / 2), (across / 2, high, across / 2), [[flat, flat]] * 3)]
        self.figures[name, load] = boxes
        return boxes

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("folder"), ap.add_argument("shots"), ap.add_argument("out")
    ap.add_argument("--size", default="960x540"), ap.add_argument("--far", type=int, default=170), ap.add_argument("--fov", type=float, default=70), ap.add_argument("--night", action="store_true"), ap.add_argument("--cut", type=int, help="leave out everything from this height up")
    a = ap.parse_args()
    width, height = map(int, a.size.split("x"))
    shots, extra = [], []
    with open(a.shots) as f:
        for line in f:
            if line.startswith("+"):                                      # "+ name x,y,z yaw [colour]": something to put into the picture that is not in the world
                _, name, at, yaw, *load = line.split()
                extra.append((name, [float(v) for v in at.split(",")], {"Rotation": [float(yaw), 0], "DisplayState": {"Name": "".join(load)}}))
            elif line.strip() and not line.startswith("#"):
                name, eye, look = line.split()
                shots.append((name, eye.split(","), look.split(",")))
    os.makedirs(a.out, exist_ok=True)
    assets = Assets()
    # one box of blocks for all cameras that stand close together
    while shots:
        x, z = float(shots[0][1][0]), float(shots[0][1][2])
        group = [s for s in shots if abs(float(s[1][0]) - x) < 96 and abs(float(s[1][2]) - z) < 96]
        shots = [s for s in shots if s not in group]
        xs, zs = [float(s[1][0]) for s in group], [float(s[1][2]) for s in group]
        scene = Scene(a.folder, (int(min(xs)) - a.far, 40, int(min(zs)) - a.far), (int(max(xs)) + a.far, 260, int(max(zs)) + a.far), assets, a.cut)
        scene.creatures += extra

        def take(shot):
            name, eye, look = shot
            points = []
            for p in (eye, look):
                y = scene.ground(int(float(p[0])), int(float(p[2]))) + float(p[1][1:] or 0) if p[1].startswith("~") else float(p[1])
                points.append((float(p[0]), y, float(p[2])))
            scene.shoot(*points, width, height, a.fov, a.far, a.night).save(os.path.join(a.out, name + ".png"))
            print(name, flush=True)

        with concurrent.futures.ThreadPoolExecutor(4) as pool:
            list(pool.map(take, group))


if __name__ == "__main__":
    main()
