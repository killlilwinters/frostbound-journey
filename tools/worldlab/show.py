"""Looking at a piece of world without the game: letters, floor plans, cuts and views. Pictures are drawn by tools/dev/photo.py from the real models and textures."""
import contextlib
import io
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

import lab as labs

sys.path.insert(0, os.path.join(labs.ROOT, "tools", "dev"))
import photo  # noqa: E402

ASSETS, STATES = None, {}
MARKS = [("door", "D"), ("bed", "B"), ("chest|barrel|shulker", "C"), ("ladder|vine", "H"), ("stairs", "s"), ("slab", "-"), ("fence_gate", "G"), ("fence|wall$|bars|chain", "|"), ("glass|pane", "o"), ("lantern|torch|candle|glow|lamp", "*"),
         ("campfire|fire|furnace|stove|smoker", "F"), ("lectern|bookshelf", "L"), ("sign|banner", "!"), ("table|anvil|loom|grindstone|cauldron|brewing|composter|stonecutter", "T"), ("carpet", ","), ("pot|flower|sapling|bush", "p"),
         ("water", "~"), ("rail", "="), ("leaves", "%"), ("log|wood", "O"), ("snow", "."), ("ice", "i"), ("planks", "#"), ("brick|cobble|stone|deepslate|andesite|diorite|granite|tuff", "X"), ("dirt|grass|podzol|gravel|sand", ":")]


def letters(volume):
    import re
    out = []
    for i, s in enumerate(volume.lab.short):
        if "a" in volume.lab.flags[i]:
            out.append(" ")
        else:
            out.append(next((m for p, m in MARKS if re.search(p, s)), "?"))
    return np.array(out)


def plan(volume, y, deep=1):
    """One floor in letters, north up. Where the cell is empty, small letters of what lies just below are not shown: only a dot for a floor to walk on."""
    v, marks, solid = volume, letters(volume), volume.lab.solid
    layer = v.ids[:, y - v.low[1], :]
    below = v.ids[:, max(0, y - 1 - v.low[1]), :]
    rows = ["y=%d, x from %d, z from %d; north is up" % (y, v.low[0], v.low[2]), "      " + "".join(str(abs(int(x)) // 10 % 10) if x % 10 == 0 else " " for x in range(v.low[0], v.high[0] + 1))]
    used = {}
    for z in range(v.size[2]):
        line = ""
        for x in range(v.size[0]):
            m = marks[layer[x, z]]
            if m == " ":
                m = "·" if solid[below[x, z]] else " "
            else:
                used.setdefault(m, set()).add(v.lab.short[layer[x, z]])
            line += m
        rows.append(f"{v.low[2] + z:5d} {line}")
    return "\n".join(rows + ["· floor below, blank: a hole"] + [f"{m} " + ", ".join(sorted(names)[:9]) for m, names in sorted(used.items())])


def section(volume, axis, at):
    """A cut through the building in letters: axis 'x' looks along x at the plane x=at."""
    v, marks = volume, letters(volume)
    layer = v.ids[at - v.low[0], :, :] if axis == "x" else v.ids[:, :, at - v.low[2]].T
    first = v.low[2] if axis == "x" else v.low[0]
    used, rows = {}, [f"{axis}={at}, across: {'z' if axis == 'x' else 'x'} from {first}", "      " + "".join(str(abs(first + i) // 10 % 10) if (first + i) % 10 == 0 else " " for i in range(layer.shape[1]))]
    for y in range(layer.shape[0] - 1, -1, -1):
        row = marks[layer[y]]
        for i, m in enumerate(row):
            if m != " ":
                used.setdefault(m, set()).add(v.lab.short[layer[y, i]])
        rows.append(f"{v.low[1] + y:5d} " + "".join(row))
    return "\n".join(rows + [f"{m} " + ", ".join(sorted(names)[:9]) for m, names in sorted(used.items())])


class Scene(photo.Scene):
    """The blocks of a volume, ready to be photographed."""

    def __init__(self, volume, hide=None, bright=False, creatures=True):
        global ASSETS
        ASSETS = ASSETS or photo.Assets()
        v = volume
        self.low, self.high, self.assets, self.figures = v.low.copy(), v.high + 1, ASSETS, {}
        self.states, table = [self.state("minecraft:air", {})], np.zeros(len(v.lab.states), np.uint16)
        for i in np.unique(v.ids):
            s = self.state(v.lab.states[i].split("[")[0], v.lab.props[i])
            if not s.air and s.boxes:
                table[i] = len(self.states)
                self.states.append(s)
        self.ids = table[v.ids]
        self.sky, self.lamp = (v.light >> 4).copy(), (v.light & 15).copy()
        self.sky[np.broadcast_to(~v.made[:, None, :], v.size)] = 15          # what was not recorded casts no shadow
        if hide is not None:
            self.ids[hide] = 0
        if bright:
            self.sky[:] = 15
        self.creatures = [(c["id"].split(":")[1], c["at"], {"Rotation": [c.get("yaw", 0), 0]}) for c in v.lab.creatures(v.dim, v.low, v.high)] if creatures else []
        self.finish()

    @staticmethod
    def state(name, props):
        key = (name, tuple(sorted(props.items())))
        if key not in STATES:
            STATES[key] = photo.State(ASSETS, name, props)
        return STATES[key]


def shoot(scene, eye, look, size, fov, night=False, far=400):
    with contextlib.redirect_stdout(io.StringIO()):
        return scene.shoot(eye, look, *size, fov, far, night)


def flat(scene, eye, look, across, down, scale, night=False):
    """A picture without perspective: a very long lens from very far away."""
    away = 6000
    eye, look = np.array(eye, float), np.array(look, float)
    back = (eye - look) / np.linalg.norm(eye - look)
    size = (max(1, int(across * scale)), max(1, int(down * scale)))
    return shoot(scene, look + back * away, look, size, math.degrees(2 * math.atan(down / 2 / away)), night, far=40000)


def ruler(image, x0, y0, scale, step=10, up=False, height=0):
    """Numbers of the world along the edges."""
    out = Image.new("RGB", (image.width + 44, image.height + 18), (24, 26, 30))
    out.paste(image, (44, 18))
    d = ImageDraw.Draw(out)
    for v in range(math.ceil(x0 / step) * step, int(x0 + image.width / scale) + 1, step):
        px = 44 + (v - x0) * scale
        d.line([(px, 12), (px, 18)], fill=(200, 200, 200))
        d.text((px + 2, 2), str(v), fill=(220, 220, 220))
    for v in range(math.ceil(y0 / step) * step, int(y0 + image.height / scale) + 1, step):
        py = 18 + (image.height - (v - y0) * scale if up else (v - y0) * scale)
        d.line([(38, py), (44, py)], fill=(200, 200, 200))
        d.text((2, py - (12 if up else 0)), str(v), fill=(220, 220, 220))
    return out


def floor(volume, y, height=2, scale=None):
    """Looking down on one floor, everything above it taken away."""
    v = volume
    scale = scale or max(4, min(20, 1300 // max(v.size[0], v.size[2])))
    hide = np.s_[:, y + height - v.low[1]:, :]
    scene = Scene(v, hide, bright=True)
    middle = ((v.low[0] + v.high[0] + 1) / 2, y, (v.low[2] + v.high[2] + 1) / 2)
    image = flat(scene, (middle[0], y + 100, middle[2] + 0.02), middle, v.size[0], v.size[2], scale)
    return ruler(image, v.low[0], v.low[2], scale)


def cut(volume, axis, at, scale=None):
    """Looking into the building from the side, everything before the plane taken away. axis 'x': the plane x=at, seen from the west; 'z': z=at, seen from the south."""
    v = volume
    across = v.size[2] if axis == "x" else v.size[0]
    scale = scale or max(4, min(20, 1300 // max(across, v.size[1])))
    middle = [(v.low[i] + v.high[i] + 1) / 2 for i in range(3)]
    if axis == "x":
        scene = Scene(v, np.s_[:at - v.low[0], :, :], bright=True)
        image = flat(scene, (middle[0] - 100, middle[1], middle[2]), middle, across, v.size[1], scale)
        return ruler(image, v.low[2], v.low[1], scale, up=True)
    scene = Scene(v, np.s_[:, :, at + 1 - v.low[2]:], bright=True)
    image = flat(scene, (middle[0], middle[1], middle[2] + 100), middle, across, v.size[1], scale)
    return ruler(image, v.low[0], v.low[1], scale, up=True)


def view(volume, eye, look, size=(960, 540), fov=70, night=False, roof=None):
    """What somebody standing at eye would see. roof: leave out everything from this height up."""
    scene = Scene(volume, None if roof is None else np.s_[:, roof - volume.low[1]:, :], bright=roof is not None)
    return shoot(scene, eye, look, size, fov, night)
