"""Draws a vanilla model with a texture on it, for a look at clothes without starting the game."""
import numpy as np
from PIL import Image, ImageDraw


def turn(x=0.0, y=0.0, z=0.0):
    (cx, sx), (cy, sy), (cz, sz) = ((np.cos(a), np.sin(a)) for a in (x, y, z))
    rx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    rz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return rz @ ry @ rx


def cube(uv, origin, size, inflate=0.0, mirror=False, at=(0, 0, 0), rot=(0, 0, 0), then=None):
    return dict(uv=uv, o=np.array(origin, float), s=size, i=inflate, m=mirror, at=np.array(at, float), r=turn(*rot), then=then)


ARMS = dict(at=(0, 3, -1), rot=(-0.75, 0, 0))
VILLAGER = [
    cube((0, 0), (-4, -10, -4), (8, 10, 8)), cube((32, 0), (-4, -10, -4), (8, 10, 8), 0.51), cube((30, 47), (-8, -8, -6), (16, 16, 1), rot=(-np.pi / 2, 0, 0)),
    cube((24, 0), (-1, -3, -6), (2, 4, 2)), cube((16, 20), (-4, 0, -3), (8, 12, 6)), cube((0, 38), (-4, 0, -3), (8, 20, 6), 0.5),
    cube((44, 22), (-8, -2, -2), (4, 8, 4), **ARMS), cube((44, 22), (4, -2, -2), (4, 8, 4), 0, True, **ARMS), cube((40, 38), (-4, 2, -2), (8, 4, 4), **ARMS),
    cube((0, 22), (-4, 12, -2), (4, 12, 4)), cube((0, 22), (0, 12, -2), (4, 12, 4), 0, True)]
STRAIGHT = dict(rot=(-1.45, 0, 0))
ZOMBIE_VILLAGER = VILLAGER[:6] + [cube((44, 22), (-3, -2, -2), (4, 12, 4), at=(-5, 2, 0), **STRAIGHT), cube((44, 22), (-1, -2, -2), (4, 12, 4), 0, True, at=(5, 2, 0), **STRAIGHT)] + VILLAGER[9:]
HANDS = dict(at=(0, 17.5, 0))
BABY = [
    cube((36, 15), (-1, -2.4925, -1.8401), (2, 4, 2), at=(-3, 18.9, -0.96), rot=(-1.0472, 0, 0)), cube((16, 15), (5, -2.4925, -1.8401), (2, 4, 2), at=(-3, 18.9, -0.96), rot=(-1.0472, 0, 0)),
    cube((24, 17), (-2, -0.9924, -0.9825), (4, 2, 2), at=(0, 18.4, -1.8175), rot=(-1.0472, 0, 0)), cube((8, 23), (-2, 21, -1), (2, 3, 2)), cube((0, 23), (0, 21, -1), (2, 3, 2)),
    cube((0, 0), (-4, 8, -3.5), (8, 8, 7)), cube((0, 30), (-4, 8, -3.5), (8, 8, 7), 0.3), cube((0, 45), (-7, 11, -6), (14, 1, 12)), cube((23, 0), (-1, 14, -4.5), (2, 2, 1)),
    cube((0, 15), (-2, 16, -1.5), (4, 5, 3)), cube((16, 21), (-2, 16, -1.5), (4, 6, 3), 0.2)]
GOLEM = [
    cube((0, 0), (-4, -12, -5.5), (8, 10, 8), at=(0, -7, -2)), cube((24, 0), (-1, -5, -7.5), (2, 4, 2), at=(0, -7, -2)),
    cube((0, 40), (-9, -2, -6), (18, 12, 11), at=(0, -7, 0)), cube((0, 70), (-4.5, 10, -3), (9, 5, 6), 0.5, at=(0, -7, 0)),
    cube((60, 21), (-13, -2.5, -3), (4, 30, 6), at=(0, -7, 0)), cube((60, 58), (9, -2.5, -3), (4, 30, 6), at=(0, -7, 0)),
    cube((37, 0), (-3.5, -3, -3), (6, 16, 5), at=(-4, 11, 0)), cube((60, 0), (-3.5, -3, -3), (6, 16, 5), 0, True, at=(5, 11, 0))]


def quads(c, tex):
    """Every texel of the box as a small square in space: corners, colour, shade."""
    (u, v), (w, h, d), i = c["uv"], c["s"], c["i"]
    lo, hi = c["o"] - i, c["o"] + np.array(c["s"]) + i
    X, Y, Z = (lambda t, a=a: lo[a] + (hi[a] - lo[a]) * t for a in range(3))
    faces = [  # start in the texture, columns, rows, where a point (s, t) of the face lies, normal
        ((u + d, v + d), w, h, lambda s, t: (X(s), Y(t), Z(0)), (0, 0, -1)), ((u + 2 * d + w, v + d), w, h, lambda s, t: (X(1 - s), Y(t), Z(1)), (0, 0, 1)),
        ((u, v + d), d, h, lambda s, t: (X(0), Y(t), Z(1 - s)), (-1, 0, 0)), ((u + d + w, v + d), d, h, lambda s, t: (X(1), Y(t), Z(s)), (1, 0, 0)),
        ((u + d, v), w, d, lambda s, t: (X(s), Y(0), Z(1 - t)), (0, -1, 0)), ((u + d + w, v), w, d, lambda s, t: (X(s), Y(1), Z(1 - t)), (0, 1, 0))]
    for (a, b), n, m, at, normal in faces:
        for q in range(m):
            for p in range(n):
                if not (0 <= a + p < tex.shape[1] and 0 <= b + q < tex.shape[0]) or tex[b + q, a + p, 3] < 26:
                    continue
                ps = [np.array(at(s / n, t / m)) for s, t in ((p, q), (p + 1, q), (p + 1, q + 1), (p, q + 1))]
                if c["m"]:
                    mid = (lo[0] + hi[0]) / 2
                    ps = [np.array((2 * mid - k[0], k[1], k[2])) for k in ps]
                nn = np.array(normal, float) * ((-1 if c["m"] else 1), 1, 1)
                yield [c["r"] @ k + c["at"] for k in ps], tex[b + q, a + p, :3], c["r"] @ nn


def draw(boxes, texs, yaw=30, pitch=10, scale=10, size=(360, 420), centre=(0, 7, 0), bg=(126, 142, 158)):
    im, view = Image.new("RGB", size, bg), turn(np.radians(pitch)) @ turn(0, np.radians(yaw))
    out = []
    for layer, tex in enumerate(texs):
        tex = np.asarray(tex.convert("RGBA"))
        for c in boxes:
            for ps, col, n in quads(c, tex):
                ps, n = [view @ (k - centre) for k in ps], view @ n
                shade = 0.62 + 0.38 * max(0, float(-n[2]) * 0.55 + float(-n[1]) * 0.75 + float(-n[0]) * 0.1)
                out.append((-np.mean([k[2] for k in ps]) + 0.002 * layer, [(size[0] / 2 + k[0] * scale, size[1] / 2 + k[1] * scale) for k in ps], tuple(int(min(255, k * shade)) for k in col)))
    d = ImageDraw.Draw(im)
    for _, ps, col in sorted(out, key=lambda e: e[0]):
        d.polygon(ps, fill=col, outline=col)
    return im


def sheet(path, rows, views=((25, 12), (-60, 8), (180, 12)), **kw):
    size = kw.get("size", (360, 420))
    im = Image.new("RGB", (size[0] * len(views), size[1] * len(rows)))
    for j, (boxes, texs) in enumerate(rows):
        for i, (yaw, pitch) in enumerate(views):
            im.paste(draw(boxes, texs, yaw, pitch, **kw), (i * size[0], j * size[1]))
    im.save(path, quality=92)
