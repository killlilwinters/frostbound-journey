"""Tiny rig toolkit for Frostbound mobs.

A rig is a set of bones with box-UV cubes. Every cube carries a paint function that draws its six faces as native
16x16-density pixel art. The toolkit packs the UVs, writes the GeckoLib geometry + animation JSON, the texture and the
emissive glow mask, and can render the posed model to an image without starting the game.

Coordinates are Bedrock geometry units: 16 per block, Y up, the mob faces -Z, and -X is the mob's own right side.
Rotations are degrees with vanilla signs: +X pitches the head down / swings a hanging limb backwards, +Y turns to the
mob's right, +Z lifts the right arm outwards.
"""
from __future__ import annotations

import json
import math
import os

import numpy as np
from PIL import Image

# ---------------------------------------------------------------------------------------------------- colour helpers


def C(h):
    """'#rrggbb' or '#rrggbbaa' -> RGBA tuple."""
    if not isinstance(h, str):
        return tuple(h) if len(h) == 4 else (*h, 255)
    h = h.lstrip('#')
    v = [int(h[i:i + 2], 16) for i in range(0, len(h), 2)]
    return tuple(v if len(v) == 4 else v + [255])


def mix(a, b, t):
    a, b = C(a), C(b)
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(4))


def ramp(*stops, n=5):
    """Interpolate a dark-to-light list of n colours through the given stops."""
    stops = [C(s) for s in stops]
    out = []
    for i in range(n):
        t = i / (n - 1) * (len(stops) - 1)
        k = min(int(t), len(stops) - 2)
        out.append(mix(stops[k], stops[k + 1], t - k))
    return out


class Faces:
    """The six faces of a cube as RGBA arrays indexed [row, column], row 0 at the top.

    Seen from outside: `front` columns run from the mob's right to its left, `right` from back to front, `left` from
    front to back, `back` from the mob's left to its right. `top` row 0 is the back edge.
    """
    NAMES = ('right', 'front', 'left', 'back', 'top', 'bottom')

    def __init__(self, w, h, d, rng):
        self.w, self.h, self.d, self.rng = w, h, d, rng
        shape = dict(right=(h, d), front=(h, w), left=(h, d), back=(h, w), top=(d, w), bottom=(d, w))
        for n, s in shape.items():
            setattr(self, n, np.zeros((*s, 4), np.uint8))
        self.lit = {n: np.zeros(shape[n], bool) for n in shape}

    def sides(self):
        return [self.right, self.front, self.left, self.back]

    def all(self):
        return [getattr(self, n) for n in self.NAMES]

    # -- base materials ------------------------------------------------------------------------------------------
    def material(self, pal, grain=0.9, fall=0.8, streak=0.0, top=0.7, faces=None):
        """Mottled fill. `fall` darkens towards the bottom, `streak` stretches the noise vertically (fur, cloth)."""
        n = len(pal)
        arrs = [getattr(self, f) for f in (faces or self.NAMES)]
        names = faces or self.NAMES
        for name, a in zip(names, arrs):
            h, w = a.shape[:2]
            if h == 0 or w == 0:
                continue
            fine = self.rng.normal(0, 1, (h, w))
            coarse = _smooth(self.rng, h, w, 3)
            if streak:
                cols = self.rng.normal(0, 1, (1, w)) * streak
                rowjit = _smooth(self.rng, h, w, 2) * 0.5
                fine = fine * 0.5 + cols + rowjit
            v = (n - 1) / 2 + grain * (0.55 * fine + 0.8 * coarse)
            if name in ('right', 'front', 'left', 'back'):
                g = np.linspace(0.5, -0.5, h)[:, None] if h > 1 else np.zeros((1, 1))
                v = v + fall * g
            elif name == 'top':
                v = v + top
            else:
                v = v - 1.0
            idx = np.clip(np.rint(v), 0, n - 1).astype(int)
            a[:] = np.array(pal, np.uint8)[idx]
        return self

    def flat(self, colour, faces=None):
        for f in faces or self.NAMES:
            getattr(self, f)[:] = C(colour)
        return self

    def plate(self, pal, rivet=None, faces=None):
        """Bevelled plate: light top-left edge, dark bottom-right edge."""
        self.material(pal[1:-1] if len(pal) > 3 else pal, grain=0.5, fall=0.6, faces=faces)
        for f in faces or self.NAMES:
            a = getattr(self, f)
            h, w = a.shape[:2]
            if h < 2 or w < 2:
                continue
            a[0, :] = pal[-1]
            a[:, 0] = mix(pal[-1], pal[-2], 0.5)
            a[-1, :] = pal[0]
            a[:, -1] = mix(pal[0], pal[1], 0.4)
            if rivet and h > 3 and w > 3:
                for y, x in ((1, 1), (1, w - 2), (h - 2, 1), (h - 2, w - 2)):
                    a[y, x] = C(rivet)
        return self

    # -- detail --------------------------------------------------------------------------------------------------
    def stamp(self, face, x, y, rows, key, glow=''):
        """Draw ASCII art; '.' and ' ' are skipped, '-' erases to transparent. Characters in `glow` are emissive."""
        a, lit = getattr(self, face), self.lit[face]
        for r, line in enumerate(rows):
            for c, ch in enumerate(line):
                yy, xx = y + r, x + c
                if ch in '. ' or not (0 <= yy < a.shape[0] and 0 <= xx < a.shape[1]):
                    continue
                if ch == '-':
                    a[yy, xx] = 0
                    continue
                a[yy, xx] = C(key[ch])
                if ch in glow:
                    lit[yy, xx] = True
        return self

    def rows(self, y0, y1, colour, faces=('right', 'front', 'left', 'back'), jitter=0):
        """Paint a horizontal band around the cube. Colour may be a palette (mottled)."""
        for f in faces:
            a = getattr(self, f)
            h, w = a.shape[:2]
            for x in range(w):
                off = int(self.rng.integers(0, jitter + 1)) if jitter else 0
                for y in range(max(0, y0), min(h, y1 + off)):
                    a[y, x] = self.pick(colour)
        return self

    def pick(self, colour):
        if isinstance(colour, list):
            return C(colour[int(self.rng.integers(0, len(colour)))])
        return C(colour)

    def speckle(self, colour, amount, faces=None, glow=False, rows=None):
        for f in faces or self.NAMES:
            a = getattr(self, f)
            m = self.rng.random(a.shape[:2]) < amount
            if rows is not None:
                keep = np.zeros_like(m)
                keep[rows[0]:rows[1]] = True
                m &= keep
            m &= a[..., 3] > 0
            for y, x in zip(*np.nonzero(m)):
                a[y, x] = self.pick(colour)
            if glow:
                self.lit[f] |= m
        return self

    def tatter(self, depth, faces=('right', 'front', 'left', 'back'), edge=None):
        """Tear the bottom edge into ragged strips up to `depth` pixels."""
        for f in faces:
            a = getattr(self, f)
            h, w = a.shape[:2]
            cut = 0
            for x in range(w):
                cut = int(np.clip(cut + self.rng.integers(-2, 3), 0, depth))
                if cut:
                    a[h - cut:, x] = 0
                if edge is not None and h - cut - 1 >= 0:
                    a[h - cut - 1, x] = self.pick(edge)
        return self

    def frost(self, pal, amount=0.5, faces=('right', 'front', 'left', 'back'), depth=3):
        """Rime creeping down from the top edge plus a dusted top face."""
        for f in faces:
            a = getattr(self, f)
            h, w = a.shape[:2]
            for x in range(w):
                n = int(self.rng.integers(0, depth + 1) * (self.rng.random() < amount + 0.3))
                for y in range(min(n, h)):
                    if a[y, x, 3]:
                        a[y, x] = self.pick(pal)
        t = self.top
        m = self.rng.random(t.shape[:2]) < amount + 0.3
        for y, x in zip(*np.nonzero(m & (t[..., 3] > 0))):
            t[y, x] = self.pick(pal)
        return self

    def glow_all(self, faces=None):
        for f in faces or self.NAMES:
            self.lit[f] |= getattr(self, f)[..., 3] > 0
        return self

    def alpha(self, value, faces=None):
        for f in faces or self.NAMES:
            a = getattr(self, f)
            a[..., 3] = np.where(a[..., 3] > 0, value, 0)
        return self


def _smooth(rng, h, w, cell):
    gh, gw = h // cell + 2, w // cell + 2
    g = rng.normal(0, 1, (gh, gw))
    ys, xs = np.arange(h) / cell, np.arange(w) / cell
    y0, x0 = ys.astype(int), xs.astype(int)
    fy, fx = (ys - y0)[:, None], (xs - x0)[None, :]
    a = g[y0][:, x0] * (1 - fx) + g[y0][:, x0 + 1] * fx
    b = g[y0 + 1][:, x0] * (1 - fx) + g[y0 + 1][:, x0 + 1] * fx
    return a * (1 - fy) + b * fy


# -------------------------------------------------------------------------------------------------------------- rig


class Cube:
    def __init__(self, origin, size, paint, inflate, mirror, rot, pivot, share):
        self.origin, self.size, self.paint = tuple(origin), tuple(size), paint
        self.inflate, self.mirror, self.rot, self.pivot, self.share = inflate, mirror, rot, pivot, share
        self.uv = None


class Bone:
    def __init__(self, rig, name, parent, pivot, rot):
        self.rig, self.name, self.parent, self.pivot, self.rot = rig, name, parent, tuple(pivot), tuple(rot)
        self.cubes = []

    def cube(self, origin, size, paint=None, inflate=0.0, mirror=False, rot=None, pivot=None, share=None):
        if any(abs(s - round(s)) > 1e-6 for s in size):
            raise ValueError(f'{self.rig.name}/{self.name}: box UV needs whole sizes, got {size}')
        self.cubes.append(Cube(origin, [int(round(s)) for s in size], paint, inflate, mirror, rot, pivot, share))
        return self

    def bone(self, name, pivot=None, rot=(0, 0, 0)):
        return self.rig.bone(name, self.name, pivot if pivot is not None else self.pivot, rot)


class Rig:
    def __init__(self, name, width=64, seed=7, visible=(3, 3)):
        self.name, self.tw, self.seed, self.visible = name, width, seed, visible
        self.bones, self.by_name = [], {}
        self.anims = {}
        self.texture = self.glow = None
        self.th = 0

    def bone(self, name, parent=None, pivot=(0, 0, 0), rot=(0, 0, 0)):
        if name in self.by_name:
            raise ValueError('duplicate bone ' + name)
        b = Bone(self, name, parent, pivot, rot)
        self.bones.append(b)
        self.by_name[name] = b
        return b

    # -- baking ----------------------------------------------------------------------------------------------------
    def bake(self):
        cubes = [c for b in self.bones for c in b.cubes]
        unique, shared = [], {}
        for c in cubes:
            if c.share is not None and c.share in shared:
                if shared[c.share].size != c.size:
                    raise ValueError(f'shared uv {c.share} with different sizes')
                continue
            if c.share is not None:
                shared[c.share] = c
            unique.append(c)

        def dims(c):
            w, h, d = c.size
            return 2 * (w + d), h + d
        order = sorted(unique, key=lambda c: (-dims(c)[1], -dims(c)[0]))
        x = y = shelf = 0
        for c in order:
            w, h = dims(c)
            if w > self.tw:
                raise ValueError(f'{self.name}: cube {c.size} is wider than the {self.tw}px texture')
            if x + w > self.tw:
                x, y, shelf = 0, y + shelf, 0
            c.uv = (x, y)
            x += w
            shelf = max(shelf, h)
        self.th = int(math.ceil((y + shelf) / 16) * 16)
        for c in cubes:
            if c.uv is None:
                c.uv = shared[c.share].uv

        tex = np.zeros((self.th, self.tw, 4), np.uint8)
        glow = np.zeros_like(tex)
        for i, c in enumerate(unique):
            w, h, d = c.size
            f = Faces(w, h, d, np.random.default_rng(self.seed * 1009 + i * 31))
            if c.paint:
                c.paint(f)
            else:
                f.flat('#ff00ff')
            u, v = c.uv
            for name, (px, py) in dict(right=(0, d), front=(d, d), left=(d + w, d), back=(2 * d + w, d),
                                       top=(d, 0), bottom=(d + w, 0)).items():
                a, lit = getattr(f, name), f.lit[name]
                hh, ww = a.shape[:2]
                if hh and ww:
                    tex[v + py:v + py + hh, u + px:u + px + ww] = a
                    g = np.where(lit[..., None], a, 0)
                    glow[v + py:v + py + hh, u + px:u + px + ww] = g
        self.texture, self.glow = tex, glow
        return self

    def geometry(self):
        out = []
        for b in self.bones:
            j = {'name': b.name}
            if b.parent:
                j['parent'] = b.parent
            j['pivot'] = _nums(b.pivot)
            if any(b.rot):
                j['rotation'] = _nums(b.rot)
            cs = []
            for c in b.cubes:
                k = {'origin': _nums(c.origin), 'size': _nums(c.size), 'uv': _sheet_uv(c) if 0 in c.size and not c.inflate else list(c.uv)}
                if c.inflate:
                    k['inflate'] = c.inflate
                if c.mirror:
                    k['mirror'] = True
                if c.rot:
                    k['pivot'] = _nums(c.pivot if c.pivot is not None else b.pivot)
                    k['rotation'] = _nums(c.rot)
                cs.append(k)
            if cs:
                j['cubes'] = cs
            out.append(j)
        return {'format_version': '1.12.0', 'minecraft:geometry': [{
            'description': {'identifier': 'geometry.' + self.name, 'texture_width': self.tw, 'texture_height': self.th,
                            'visible_bounds_width': self.visible[0], 'visible_bounds_height': self.visible[1],
                            'visible_bounds_offset': [0, 1, 0]},
            'bones': out}]}

    # -- animation -------------------------------------------------------------------------------------------------
    def anim(self, name, length, loop=False):
        a = Anim(self, name, length, loop)
        self.anims[name] = a
        return a

    def animation_json(self):
        return {'format_version': '1.8.0', 'animations': {a.name: a.json() for a in self.anims.values()}}

    # -- output ----------------------------------------------------------------------------------------------------
    def settle(self, step=0.08):
        """Where two boxes share a plane the smaller one grows by a hair until nothing flickers. Leaves flat sheets as they are: those have to be moved by hand."""
        import fights
        by_name = {b.name: b for b in self.bones}
        for _ in range(12):
            grown = set()
            for f, g, _size in fights.pairs(fights.rig_faces(self.geometry(), self.texture)):
                a, b = (by_name[n].cubes[k] for n, k in (f.cube, g.cube))
                least = min((c for c in (a, b) if 0 not in c.size), key=lambda c: np.prod(c.size), default=None)
                if least is None:
                    raise ValueError(f'{self.name}: {f.who} and {g.who} are sheets in one plane')
                if id(least) not in grown:
                    grown.add(id(least))
                    least.inflate = round(least.inflate + step, 3)
            if not grown:
                return self
        raise ValueError(f'{self.name}: the boxes do not come to rest')

    def export(self, assets, kind='entity', variants=None):
        if self.texture is None:
            self.bake()
        self.settle()
        _dump(f'{assets}/geckolib/models/{kind}/{self.name}.geo.json', self.geometry())
        _dump(f'{assets}/geckolib/animations/{kind}/{self.name}.animation.json', self.animation_json())
        tdir = f'{assets}/textures/{kind}'
        os.makedirs(tdir, exist_ok=True)
        Image.fromarray(self.texture).save(f'{tdir}/{self.name}.png')
        if self.glow.any():
            Image.fromarray(self.glow).save(f'{tdir}/{self.name}_glowmask.png')

    def zfights(self, tolerance=0.03, min_area=1.5):
        """Pairs of cubes whose visible faces share a plane and overlap in the rest pose (they would flicker)."""
        quads = [(q, n, c) for q, n, c in self.world() if self._face(c, n)[0][..., 3].any()]
        info, middle = [], {}
        for q, n, c in quads:
            middle.setdefault(id(c), []).append(q.mean(0))
        for q, n, c in quads:
            nrm = np.cross(q[1] - q[0], q[3] - q[0])
            nrm = nrm / np.linalg.norm(nrm)
            if nrm @ (q.mean(0) - np.mean(middle[id(c)], 0)) < 0:      # point outwards: touching faces are fine
                nrm = -nrm
            info.append((nrm, float(nrm @ q[0]), q, c))
        owner = {id(c): b.name for b in self.bones for c in b.cubes}
        found = {}
        for i, (n1, d1, q1, c1) in enumerate(info):
            u = (q1[1] - q1[0]) / np.linalg.norm(q1[1] - q1[0])
            v = np.cross(n1, u)
            a = np.stack([q1 @ u, q1 @ v], 1)
            for n2, d2, q2, c2 in info[i + 1:]:
                if c1 is c2 or float(n1 @ n2) < 0.999 or abs(d1 - d2) > tolerance:
                    continue
                b = np.stack([q2 @ u, q2 @ v], 1)
                lo, hi = np.maximum(a.min(0), b.min(0)), np.minimum(a.max(0), b.max(0))
                if (hi > lo).all() and float(np.prod(hi - lo)) >= min_area:
                    key = f'{owner[id(c1)]}{c1.origin} / {owner[id(c2)]}{c2.origin}'
                    found[key] = max(found.get(key, 0), round(float(np.prod(hi - lo)), 1))
        return found

    # -- preview ---------------------------------------------------------------------------------------------------
    def world(self, pose=None, hide=()):
        """Posed quads: (4 corners xyz, face name, cube). pose: {bone: (rx,ry,rz[,tx,ty,tz])} added to the rest pose."""
        pose = pose or {}
        mats, hidden = {}, set()
        for b in self.bones:
            m = mats[b.parent] if b.parent else np.eye(4)
            if b.name in hide or (b.parent and b.parent in hidden):
                hidden.add(b.name)
            p = pose.get(b.name, ())
            r = [b.rot[i] + (p[i] if len(p) > i else 0) for i in range(3)]
            t = [p[3 + i] if len(p) > 3 + i else 0 for i in range(3)]
            mats[b.name] = m @ _trans(t) @ _around(b.pivot, r)
        quads = []
        for b in self.bones:
            if b.name in hidden:
                continue
            for c in b.cubes:
                m = mats[b.name]
                if c.rot:
                    m = m @ _around(c.pivot if c.pivot is not None else b.pivot, c.rot)
                quads += [(np.array([(m @ np.array([*v, 1]))[:3] for v in q]), n, c) for q, n in _cube_quads(c)]
        return quads

    def render(self, yaw=30, pitch=12, scale=9, pose=None, hide=(), size=None, bg=(120, 138, 158), centre=None):
        """Orthographic render with z-buffer; returns an RGB image."""
        quads = self.world(pose, hide)
        ry, rx = math.radians(yaw), math.radians(pitch)
        cy, sy, cx, sx = math.cos(ry), math.sin(ry), math.cos(rx), math.sin(rx)

        def view(p):
            # Camera in front of the mob (it faces -Z); -X (its right) appears on the viewer's left.
            x, y, z = p[..., 0], p[..., 1], p[..., 2]
            x2, z2 = x * cy - z * sy, x * sy + z * cy
            return np.stack([x2, y * cx + z2 * sx, z2 * cx - y * sx], -1)
        vs = [(view(q), n, c) for q, n, c in quads]
        pts = np.concatenate([q for q, _, _ in vs])
        lo, hi = pts.min(0), pts.max(0)
        if size is None:
            size = (int((hi[0] - lo[0]) * scale) + 24, int((hi[1] - lo[1]) * scale) + 24)
        W, H = size
        mid = (lo + hi) / 2 if centre is None else view(np.array(centre, float))
        img = np.zeros((H, W, 3), np.float32)
        img[:] = bg
        zb = np.full((H, W), np.inf, np.float32)
        light = np.array([-0.35, 0.85, -0.55])
        light = light / np.linalg.norm(light)
        for (q, n, c), (wq, _, _) in zip(vs, quads):
            tex, glow = self._face(c, n)
            if tex.size == 0:
                continue
            s = np.empty((4, 2))
            s[:, 0] = W / 2 + (q[:, 0] - mid[0]) * scale
            s[:, 1] = H / 2 - (q[:, 1] - mid[1]) * scale
            o, e1, e2 = s[0], s[1] - s[0], s[3] - s[0]
            det = e1[0] * e2[1] - e1[1] * e2[0]
            if abs(det) < 1e-6:
                continue
            x0, x1 = int(max(0, math.floor(s[:, 0].min()))), int(min(W, math.ceil(s[:, 0].max()) + 1))
            y0, y1 = int(max(0, math.floor(s[:, 1].min()))), int(min(H, math.ceil(s[:, 1].max()) + 1))
            if x0 >= x1 or y0 >= y1:
                continue
            gx, gy = np.meshgrid(np.arange(x0, x1) + 0.5 - o[0], np.arange(y0, y1) + 0.5 - o[1])
            a = (gx * e2[1] - gy * e2[0]) / det
            b = (gy * e1[0] - gx * e1[1]) / det
            inside = (a >= 0) & (a < 1) & (b >= 0) & (b < 1)
            z = q[0, 2] + a * (q[1, 2] - q[0, 2]) + b * (q[3, 2] - q[0, 2])
            th, tw = tex.shape[:2]
            px = np.clip((a * tw).astype(int), 0, tw - 1)
            py = np.clip((b * th).astype(int), 0, th - 1)
            col = tex[py, px].astype(np.float32)
            g = glow[py, px]
            nrm = np.cross(wq[1] - wq[0], wq[3] - wq[0])
            nrm = nrm / (np.linalg.norm(nrm) + 1e-9)
            shade = 0.62 + 0.38 * abs(float(nrm @ light)) if n not in ('top',) else 1.0
            if n == 'bottom':
                shade = 0.5
            sl = (slice(y0, y1), slice(x0, x1))
            ok = inside & (z < zb[sl]) & (col[..., 3] > 25)
            lit = np.where(g[..., None], 1.12, shade)
            al = (col[..., 3:4] / 255)
            blend = np.clip(col[..., :3] * lit, 0, 255) * al + img[sl] * (1 - al)
            img[sl] = np.where(ok[..., None], blend, img[sl])
            solid = ok & (col[..., 3] > 200)
            zb[sl] = np.where(solid, z, zb[sl])
        return Image.fromarray(img.astype(np.uint8))

    def _face(self, c, name):
        w, h, d = c.size
        u, v = c.uv
        px, py, ww, hh = dict(right=(0, d, d, h), front=(d, d, w, h), left=(d + w, d, d, h), back=(2 * d + w, d, w, h),
                              top=(d, 0, w, d), bottom=(d + w, 0, w, d))[name]
        if c.mirror and name in ('right', 'left'):
            px, py, ww, hh = dict(left=(0, d, d, h), right=(d + w, d, d, h))[name]
        t = self.texture[v + py:v + py + hh, u + px:u + px + ww]
        g = self.glow[v + py:v + py + hh, u + px:u + px + ww, 3] > 0
        if c.mirror:
            t, g = t[:, ::-1], g[:, ::-1]
        return t, g

    def sheet(self, path, poses=(None,), views=((35, 12), (90, 6), (205, 14)), scale=8, hide=()):
        rows = [[self.render(y, p, scale, pose, hide) for y, p in views] for pose in poses]
        w = max(sum(i.width + 8 for i in r) for r in rows)
        h = sum(max(i.height for i in r) + 8 for r in rows)
        out = Image.new('RGB', (w, h), (120, 138, 158))
        y = 0
        for r in rows:
            x = 0
            rh = max(i.height for i in r)
            for i in r:
                out.paste(i, (x, y + rh - i.height))
                x += i.width + 8
            y += rh + 8
        os.makedirs(os.path.dirname(path), exist_ok=True)
        out.save(path)
        return out


class Anim:
    """Keyframed animation. Values are degrees / model units with the same signs as bone rotations."""

    def __init__(self, rig, name, length, loop):
        self.rig, self.name, self.length, self.loop, self.tracks = rig, name, length, loop, {}
        self.dense = False                                                              # so many keys that easing between two of them would only make it stutter

    def _track(self, bone, channel, keys):
        if bone not in self.rig.by_name:
            raise ValueError(f'{self.rig.name}/{self.name}: no bone {bone}')
        self.tracks.setdefault(bone, {})[channel] = [(round(t, 4), tuple(v)) for t, v in sorted(keys)]
        return self

    def rot(self, bone, *keys):
        return self._track(bone, 'rotation', keys)

    def pos(self, bone, *keys):
        return self._track(bone, 'position', keys)

    def scale(self, bone, *keys):
        return self._track(bone, 'scale', keys)

    def wave(self, bone, amp, phase=0.0, base=(0, 0, 0), cycles=1, channel='rotation', steps=12):
        """Sampled sine loop: base + amp * sin(2*pi*(cycles*t/length + phase))."""
        keys = []
        for i in range(steps * cycles + 1):
            t = self.length * i / (steps * cycles)
            s = math.sin(2 * math.pi * (cycles * t / self.length + phase))
            keys.append((t, tuple(base[k] + amp[k] * s for k in range(3))))
        return self._track(bone, channel, keys)

    def json(self):
        bones = {}
        for b, ch in self.tracks.items():
            bones[b] = {}
            for name, keys in ch.items():
                bones[b][name] = {_num_key(t): {'vector': _nums(v), 'easing': 'linear' if self.loop is True or self.dense else 'easeInOutSine'}
                                  for t, v in keys}
        j = {'animation_length': self.length, 'bones': bones}
        if self.loop is True:
            j['loop'] = True
        elif self.loop:
            j['loop'] = self.loop
        return j

    def pose(self, t):
        out = {}
        for b, ch in self.tracks.items():
            v = [0.0] * 6
            for name, keys in ch.items():
                if name == 'scale':
                    continue
                k = _sample(keys, t)
                off = 0 if name == 'rotation' else 3
                for i in range(3):
                    v[off + i] = k[i]
            out[b] = v
        return out


def _sample(keys, t):
    if t <= keys[0][0]:
        return keys[0][1]
    for (t0, a), (t1, b) in zip(keys, keys[1:]):
        if t <= t1:
            f = (t - t0) / (t1 - t0) if t1 > t0 else 1
            f = 0.5 - 0.5 * math.cos(math.pi * f)
            return tuple(a[i] + (b[i] - a[i]) * f for i in range(3))
    return keys[-1][1]


def _sheet_uv(c):
    """A flat sheet gets one face, the one that looks away from the middle of the body. It is seen from both sides anyway; two faces in one plane would fight for the same place and flicker."""
    (x, y, z), (w, h, d), (u, v) = c.origin, c.size, c.uv
    if h == 0 and c.mirror:
        raise ValueError('a level sheet cannot be mirrored: GeckoLib turns it over')
    if d == 0:
        return {'south': {'uv': [u + 2 * d + w, v + d], 'uv_size': [w, h]}} if z > 0 else {'north': {'uv': [u + d, v + d], 'uv_size': [w, h]}}
    if w == 0:
        return {'west': {'uv': [u + d + w, v + d], 'uv_size': [d, h]}} if x > 0 else {'east': {'uv': [u, v + d], 'uv_size': [d, h]}}
    return {'up': {'uv': [u + d, v], 'uv_size': [w, d]}}


def _cube_quads(c):
    (x0, y0, z0), (w, h, d), i = c.origin, c.size, c.inflate
    x1, y1, z1 = x0 + w + i, y0 + h + i, z0 + d + i
    x0, y0, z0 = x0 - i, y0 - i, z0 - i
    # corner order: top-left, top-right, bottom-right, bottom-left as seen in the face's texture
    q = {
        'front': [(x0, y1, z0), (x1, y1, z0), (x1, y0, z0), (x0, y0, z0)],
        'back': [(x1, y1, z1), (x0, y1, z1), (x0, y0, z1), (x1, y0, z1)],
        'right': [(x0, y1, z1), (x0, y1, z0), (x0, y0, z0), (x0, y0, z1)],
        'left': [(x1, y1, z0), (x1, y1, z1), (x1, y0, z1), (x1, y0, z0)],
        'top': [(x0, y1, z1), (x1, y1, z1), (x1, y1, z0), (x0, y1, z0)],
        'bottom': [(x0, y0, z1), (x1, y0, z1), (x1, y0, z0), (x0, y0, z0)],
    }
    if w == 0:
        q = {k: q[k] for k in ('right', 'left')}
    elif h == 0:
        q = {k: q[k] for k in ('top', 'bottom')}
    elif d == 0:
        q = {k: q[k] for k in ('front', 'back')}
    if 0 in c.size and not c.inflate:                                                # one face, as _sheet_uv writes it
        q = {k: q[k] for k in [dict(south='back', north='front', west='left', east='right', up='top')[f] for f in _sheet_uv(c)]}
    return [(np.array(v, float), k) for k, v in q.items()]


def _trans(t):
    m = np.eye(4)
    m[:3, 3] = t
    return m


def _around(pivot, rot):
    rx, ry, rz = (math.radians(a) for a in rot)
    # Work in Bedrock space (X mirrored): +X pitch moves "up" towards -Z, +Y turns -Z towards -X, +Z lifts -X side.
    cx, sx, cy, sy, cz, sz = math.cos(rx), math.sin(rx), math.cos(ry), math.sin(ry), math.cos(rz), math.sin(rz)
    X = np.array([[1, 0, 0], [0, cx, sx], [0, -sx, cx]])
    Y = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    Z = np.array([[cz, sz, 0], [-sz, cz, 0], [0, 0, 1]])
    m = np.eye(4)
    m[:3, :3] = Z @ Y @ X
    p = np.array(pivot, float)
    m[:3, 3] = p - m[:3, :3] @ p
    return m


def _nums(v):
    return [int(x) if float(x) == int(x) else round(float(x), 4) for x in v]


def _num_key(t):
    return f'{t:.4f}'.rstrip('0').rstrip('.') if t else '0.0'


def _dump(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf8', newline='\n') as f:
        json.dump(obj, f, separators=(',', ':'))
        f.write('\n')
