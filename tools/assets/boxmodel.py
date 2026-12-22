"""Block model elements whose textures sit on Minecraft's own pixel grid: one texture pixel per model pixel, never stretched."""
SIDES = ("down", "up", "north", "south", "west", "east")


def box(texture, frm, to, faces=SIDES, cull=(), tint=None, **textures):
    """A cuboid in model pixels, at most 16 on a side. Keyword arguments give single faces another texture."""
    (x0, y0, z0), (x1, y1, z1) = frm, to
    uv = {"north": (16 - x1, 16 - y1, 16 - x0, 16 - y0), "south": (x0, 16 - y1, x1, 16 - y0),
          "west": (z0, 16 - y1, z1, 16 - y0), "east": (16 - z1, 16 - y1, 16 - z0, 16 - y0),
          "up": (x0, z0, x1, z1), "down": (x0, 16 - z1, x1, 16 - z0)}
    out = {}
    for side in faces:
        u0, v0, u1, v1 = uv[side]
        if u1 - u0 > 16 or v1 - v0 > 16:
            raise ValueError(f"split this box: {frm} {to}")
        du = -16 * (u0 // 16) if u0 < 0 or u1 > 16 else 0
        if u1 + du > 16:
            du = 16 - u1
        dv = -16 * (v0 // 16) if v0 < 0 or v1 > 16 else 0
        if v1 + dv > 16:
            dv = 16 - v1
        out[side] = {"uv": [u0 + du, v0 + dv, u1 + du, v1 + dv], "texture": "#" + textures.get(side, texture)}
        if side in cull:
            out[side]["cullface"] = side
    return {"from": list(frm), "to": list(to), "faces": out}


def boxes(texture, frm, to, **kw):
    """The same, cut into pieces of at most 16 pixels."""
    parts = [(list(frm), list(to))]
    for axis in range(3):
        cut = []
        for a, b in parts:
            while b[axis] - a[axis] > 16:
                m = list(b)
                m[axis] = a[axis] + 16
                cut.append((a, m))
                a = list(a)
                a[axis] += 16
            cut.append((a, b))
        parts = cut
    return [box(texture, a, b, **kw) for a, b in parts]


def turned(element, axis, angle, origin):
    element["rotation"] = {"origin": list(origin), "axis": axis, "angle": angle}
    return element


def brick(texture, x0, y0, z0, x1, y1, z1, uv=None, **textures):
    """A box with its corners in a row, for models of many small parts. `uv` gives single faces another piece of their texture."""
    element = box(texture, (x0, y0, z0), (x1, y1, z1), **textures)
    for side, rect in (uv or {}).items():
        element["faces"][side]["uv"] = list(rect)
    return element


def used(elements, materials):
    """The model's texture list: only the materials its elements use, the first one also for the particles."""
    names = sorted({face["texture"][1:] for element in elements for face in element["faces"].values()})
    return {**{name: materials[name] for name in names}, "particle": elements[0]["faces"]["east"]["texture"]}
