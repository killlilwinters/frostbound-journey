"""The mod icon: the Snowball Goblin's face bursting out of a frosty frame.

It ray-traces the goblin's real rig and texture from tools/mobs, so the icon always matches the mob in the game.
Usage: gen_icon.py [out.png] [size]   (without arguments it writes docs/icon.png and the mod-list icon)
"""
import math
import os
import sys

import numpy as np
from PIL import Image, ImageChops, ImageDraw, ImageFilter

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
sys.path.insert(0, os.path.join(ROOT, 'tools', 'mobs'))
import legion  # noqa: E402

# Mid-cackle: head cocked, ears up, the hat's tail flopping over so the pompom stays in view.
POSE = {'head': (-3, 0, -4), 'ear_r': (0, 20, 26), 'ear_l': (0, -4, -14), 'hat_tip': (0, 0, 2, 0, -0.9, 0), 'hat_tail': (0, 0, 26, 0, -0.3, 0)}
HIDE = ('sack', 'snowball', 'leg_r', 'leg_l')
YAW, PITCH, FOV = -13, 2, 30            # camera orbit in degrees
TARGET, DISTANCE = (0.25, 15.55, -1.0), 31.4
KEY, RIM, FILL = np.array([-0.42, 0.72, -1.00]), np.array([0.95, 0.35, 0.45]), np.array([0.2, -0.5, -1.0])
FRAME = (0.055, 0.225, 0.945, 0.985)    # left, top, right, bottom of the framed picture; the hat rises above it
CELLS = 4                               # light samples per texel edge


def unit(v):
    return v / np.linalg.norm(v, axis=-1, keepdims=True)


class Scene:
    def __init__(self, rig):
        self.o, self.e1, self.e2, self.n, self.tex = [], [], [], [], []
        for q, name, cube in rig.world(POSE, HIDE):
            colour, glow = rig._face(cube, name)
            if colour.size == 0 or not colour[..., 3].any():
                continue
            a, b = q[1] - q[0], q[3] - q[0]
            self.o.append(q[0])
            self.e1.append(a)
            self.e2.append(b)
            self.n.append(unit(np.cross(b, a)))
            self.tex.append((colour, glow))

    def hit(self, i, origin, direction):
        """Distance to face i along each ray and where on the face it lands; inf where it misses or is transparent."""
        colour = self.tex[i][0]
        with np.errstate(divide='ignore', invalid='ignore'):
            t = ((self.o[i] - origin) @ self.n[i]) / (direction @ self.n[i])
            p = origin + direction * t[..., None] - self.o[i]
            a, b = p @ self.e1[i] / (self.e1[i] @ self.e1[i]), p @ self.e2[i] / (self.e2[i] @ self.e2[i])
            ok = (t > 1e-3) & (a >= 0) & (a < 1) & (b >= 0) & (b < 1)
        h, w = colour.shape[:2]
        x, y = np.where(ok, a * w, 0).astype(int), np.where(ok, b * h, 0).astype(int)
        return np.where(ok & (colour[y, x, 3] > 25), t, np.inf), a, b

    def light(self, i):
        """Light arriving across face i, sampled on a grid finer than its pixels: key light with soft shadow, and sky."""
        h, w = self.tex[i][0].shape[:2]
        a, b = np.meshgrid((np.arange(w * CELLS) + 0.5) / (w * CELLS), (np.arange(h * CELLS) + 0.5) / (h * CELLS))
        normal = self.n[i]
        points = (self.o[i] + a[..., None] * self.e1[i] + b[..., None] * self.e2[i] + normal * 0.03).reshape(-1, 3)
        rng = np.random.default_rng(5)
        key = unit(unit(KEY) + rng.normal(0, 0.07, (14, 3)))
        dome = unit(normal + unit(rng.normal(0, 1, (36, 3))) * 0.98)
        out = []
        for rays, reach in ((key, None), (dome, 7.0)):
            if reach is None and normal @ unit(KEY) <= 0:
                out.append(np.zeros(len(points)))
                continue
            near = np.full((len(points), len(rays)), np.inf)
            for j in range(len(self.tex)):
                if j != i:
                    near = np.minimum(near, self.hit(j, points[:, None], rays[None])[0])
            out.append(np.where(np.isinf(near), 1.0, 0.0 if reach is None else np.clip(near / reach, 0, 1)).mean(1))
        return [v.reshape(h * CELLS, w * CELLS) for v in out]

    def shade(self, i):
        """Texel colours of face i under the studio lights, as a grid of CELLS x CELLS samples per texel."""
        colour, glow = self.tex[i]
        fine = CELLS * 5
        big = np.repeat(np.repeat(colour, fine, 0), fine, 1)
        lamp = np.repeat(np.repeat(glow, fine, 0), fine, 1)
        albedo, normal = (big[..., :3] / 255.0) ** 1.25, self.n[i]
        lit, sky = (np.asarray(Image.fromarray(v.astype(np.float32)).resize(lamp.shape[::-1], Image.BICUBIC)) for v in self.light(i))
        key = max(0.0, normal @ unit(KEY)) * lit
        rim = max(0.0, normal @ unit(RIM)) ** 1.5 * sky
        light = key[..., None] * np.array([1.30, 1.20, 1.05]) + sky[..., None] * np.array([0.42, 0.50, 0.64]) \
            + rim[..., None] * np.array([0.55, 0.85, 1.05]) + max(0.0, normal @ unit(FILL)) * 0.10
        c = albedo * light
        c = c / (1 + np.maximum(c - 0.8, 0) * 0.8)
        return np.where(lamp[..., None], big[..., :3] / 255.0, np.clip(c, 0, 1)), lamp


def render(size, ss=3):
    """RGBA goblin on nothing, plus its glow layer."""
    scene = Scene(legion.snowball_goblin().bake())
    n = size * ss
    yaw, pitch = math.radians(YAW), math.radians(PITCH)
    eye = np.array(TARGET) + DISTANCE * np.array([math.sin(yaw) * math.cos(pitch), math.sin(pitch), -math.cos(yaw) * math.cos(pitch)])
    forward = unit(np.array(TARGET) - eye)
    right = unit(np.cross(forward, np.array([0, 1.0, 0])))
    right = right if right[0] > 0 else -right           # the mob's own right (-X) is on the viewer's left, as in the game
    up = np.cross(right, forward)
    up = up if up[1] > 0 else -up
    k = math.tan(math.radians(FOV) / 2)
    depth = np.full((n, n), np.inf)
    image, shine = np.zeros((n, n, 4), np.float32), np.zeros((n, n, 4), np.float32)
    for i in range(len(scene.tex)):
        corners = np.array([scene.o[i], scene.o[i] + scene.e1[i], scene.o[i] + scene.e2[i], scene.o[i] + scene.e1[i] + scene.e2[i]]) - eye
        sx = ((corners @ right) / (corners @ forward) / k + 1) / 2 * n
        sy = (1 - (corners @ up) / (corners @ forward) / k) / 2 * n
        x0, x1 = max(0, int(sx.min())), min(n, int(sx.max()) + 2)
        y0, y1 = max(0, int(sy.min())), min(n, int(sy.max()) + 2)
        if x0 >= x1 or y0 >= y1:
            continue
        px, py = np.meshgrid(((np.arange(x0, x1) + 0.5) / n * 2 - 1) * k, -((np.arange(y0, y1) + 0.5) / n * 2 - 1) * k)
        rays = forward + px[..., None] * right + py[..., None] * up
        t, a, b = scene.hit(i, eye, rays)
        box = (slice(y0, y1), slice(x0, x1))
        near = t < depth[box]
        if not near.any():
            continue
        if scene.n[i] @ forward > 0:
            scene.n[i] = -scene.n[i]                    # the inside of a paper-thin face
        colour, lamp = scene.shade(i)
        h, w = lamp.shape
        yy, xx = np.nonzero(near)
        v, u = (b[near] * h).astype(int), (a[near] * w).astype(int)
        depth[box][near] = t[near]
        image[box][yy, xx, :3], image[box][yy, xx, 3] = colour[v, u], 1
        shine[box][yy, xx, :3], shine[box][yy, xx, 3] = colour[v, u], lamp[v, u]

    def down(img):
        c = img.reshape(size, ss, size, ss, 4)
        w = c[..., 3].sum((1, 3))[..., None]
        rgb = (c[..., :3] * c[..., 3:4]).sum((1, 3)) / np.maximum(w, 1e-6)
        return Image.fromarray((np.concatenate([rgb, w / ss ** 2], -1) * 255 + 0.5).astype(np.uint8), 'RGBA')
    return down(image), down(shine)


def rounded(size, box, radius, ss=4):
    m = Image.new('L', (size * ss, size * ss))
    ImageDraw.Draw(m).rounded_rectangle([v * ss for v in box], radius * ss, fill=255)
    return m.resize((size, size), Image.LANCZOS)


def grown(mask, px):
    """Dilate a mask by px with a round brush."""
    a = mask.filter(ImageFilter.GaussianBlur(px * 0.62))
    return a.point(lambda v: max(0, min(255, int((v - 14) * 9))))


SKY = [(0.0, (222, 255, 214)), (0.22, (112, 240, 178)), (0.36, (30, 164, 152)), (0.52, (28, 78, 128)), (0.72, (26, 26, 84))]


def backdrop(size, box):
    """Aurora sky with light rays fanning out behind the head, and square Minecraft snow."""
    y, x = np.mgrid[0:size, 0:size] / size
    cx, cy = 0.5, 0.58
    r = np.hypot(x - cx, y - cy)
    stops = SKY
    rgb = np.stack([np.interp(r, [s[0] for s in stops], [s[1][c] for s in stops]) for c in range(3)], -1)
    rays = (np.sin(np.arctan2(y - cy, x - cx) * 14 + 0.5) > 0) * np.clip((r - 0.1) * 2.2, 0, 1)
    rgb += rays[..., None] * np.array([26, 26, 26])
    im = Image.fromarray(np.clip(rgb, 0, 255).astype(np.uint8)).convert('RGBA')
    rng = np.random.default_rng(12)
    snow = Image.new('RGBA', im.size)
    d = ImageDraw.Draw(snow)
    for _ in range(46):
        px, py = rng.uniform(box[0], box[2]), rng.uniform(box[1], box[3])
        s = rng.choice([0.007, 0.010, 0.015]) * size
        d.rectangle([px, py, px + s, py + s], fill=(255, 255, 255, int(rng.integers(110, 230))))
    im.alpha_composite(snow)
    return im


def snowcap(size, box, radius):
    """Blocky snow lying along the top of the frame and following its rounded corners."""
    im = Image.new('L', (size, size))
    d = ImageDraw.Draw(im)
    cell = size / 64
    rng = np.random.default_rng(21)
    depth = 2
    for i in range(64):
        x = (i + 0.5) * cell
        inset = max(box[0] + radius - x, x - (box[2] - radius), 0)
        if inset > radius * 0.86:
            continue
        top = box[1] + radius - math.sqrt(radius ** 2 - inset ** 2)
        depth = int(np.clip(depth + rng.integers(-1, 2), 1, 3))
        y = round(top / cell)
        d.rectangle([i * cell, (y - 1) * cell, (i + 1) * cell - 1, (y + depth) * cell - 1], fill=255)
    return im


def compose(size, layers=None):
    goblin, shine = layers or render(size)
    s = size / 1024
    box = [v * size for v in FRAME]
    radius = 150 * s
    edge = 26 * s
    outer = rounded(size, box, radius)
    inner = rounded(size, [box[0] + edge, box[1] + edge, box[2] - edge, box[3] - edge], radius - edge)
    clear = Image.new('RGBA', (size, size))
    icon = clear.copy()

    # Frame: a frosted border, dark outside line, bright bevel along the top.
    line = grown(outer, 9 * s)
    icon.paste((12, 24, 62, 255), (0, 0), line)
    y = np.linspace(0, 1, size)[:, None, None]
    ice = np.array([236, 250, 255]) * (1 - y) + np.array([112, 176, 224]) * y
    icon.paste(Image.fromarray(np.broadcast_to(ice, (size, size, 3)).astype(np.uint8)).convert('RGBA'), (0, 0), outer)
    icon.paste((22, 58, 122, 255), (0, 0), grown(inner, 5 * s))
    icon.paste(backdrop(size, box), (0, 0), inner)

    snow = snowcap(size, box, radius)
    icon.paste((12, 24, 62, 255), (0, 0), grown(snow, 7 * s))
    icon.paste((176, 212, 240, 255), (0, 0), snow)
    lifted = Image.new('L', (size, size))
    lifted.paste(snow, (0, -round(size / 90)))
    icon.paste((255, 255, 255, 255), (0, 0), ImageChops.multiply(snow, lifted))

    # Inside the frame everything shows; above its top edge only the head and hat break out. Sides and bottom stay cropped.
    popout = Image.new('L', (size, size))
    ImageDraw.Draw(popout).rectangle([0, 0, size, box[1] + radius * 0.8], fill=255)
    allowed = ImageChops.lighter(inner, popout)
    alpha = goblin.getchannel('A')
    outline = ImageChops.multiply(grown(alpha, 15 * s), allowed)
    drop = Image.new('L', (size, size))
    drop.paste(alpha, (int(8 * s), int(20 * s)))
    icon.paste((8, 20, 60, 255), (0, 0), ImageChops.multiply(drop.filter(ImageFilter.GaussianBlur(16 * s)).point(lambda v: v * 6 // 10), inner))
    icon.paste((10, 18, 48, 255), (0, 0), outline)
    icon.paste(goblin, (0, 0), ImageChops.multiply(alpha, allowed))

    # The eyes glow a little onto the face around them.
    halo = shine.filter(ImageFilter.GaussianBlur(20 * s))
    a = np.asarray(icon).astype(float)
    h = np.asarray(halo).astype(float)
    a[..., :3] += h[..., :3] * (h[..., 3:4] / 255) * 0.42 * (np.asarray(ImageChops.multiply(alpha, allowed))[..., None] / 255)
    return Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), 'RGBA')


if __name__ == '__main__':
    if len(sys.argv) > 1:
        compose(int(sys.argv[2]) if len(sys.argv) > 2 else 512).save(sys.argv[1])
    else:
        big = compose(1024)
        big.save(os.path.join(ROOT, 'docs', 'icon.png'), optimize=True)
        big.resize((256, 256), Image.LANCZOS).save(os.path.join(ROOT, 'src', 'main', 'resources', 'frostbound_icon.png'), optimize=True)
