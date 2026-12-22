"""Renders castles written by Preview.java, so an outline can be judged in seconds instead of a game launch.

Usage: render.py out.jpg view[,view...] castle.bin [castle.bin ...]
Views: far (from a distance, off to one side), front, road (from the bridge), high (from the air), side, back.
"""
import io
import math
import os
import re
import struct
import sys
import zipfile
from concurrent.futures import ProcessPoolExecutor
from functools import cache

import numpy as np
from PIL import Image, ImageDraw

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
JAR = os.path.join(ROOT, 'build/moddev/artifacts/minecraft-patched-26.4.1.0-beta-merged.jar')
SKY, W, H = np.array([88, 100, 134.0]), 800, 500
# yaw from the gate, distance, eye height, field of view, height looked at
VIEWS = {'far': (32, 165, 16, 44, 25), 'front': (5, 150, 8, 44, 25), 'high': (-38, 140, 95, 46, 10), 'back': (205, 165, 16, 44, 25),
         'side': (-62, 165, 16, 44, 25), 'road': (-20, 78, 1, 70, 20), 'gate': (-16, 100, 8, 40, 14), 'yard': (150, 60, 40, 60, 3)}


def load(path):
    data = open(path, 'rb').read()
    r, down, up, facing, n = struct.unpack_from('>5i', data)
    at, palette = 20, []
    for _ in range(n):
        size = struct.unpack_from('>H', data, at)[0]
        palette.append(data[at + 2:at + 2 + size].decode())
        at += 2 + size
    s, layers = 2 * r + 1, down + up + 1
    raw = np.frombuffer(data, '>i2', offset=at).astype(np.int32)
    cells = raw[:s * s * layers].reshape(s, s, layers).transpose(0, 2, 1)      # x, y, z
    low, high, leg = raw[s * s * layers:].reshape(3, s, s)
    return palette, cells, low, high, leg, r, down, facing


@cache
def jar():
    return zipfile.ZipFile(JAR)


SPECIAL = {'untouched': (0, 0, 0), 'air': (0, 0, 0), 'ice': (145, 183, 253), 'snow': (244, 250, 252)}
ALIAS = {'soul_campfire': 'soul_campfire_fire', 'cyan_bed': 'cyan_wool', 'skeleton_skull': 'bone_block_side', 'iron_trapdoor': 'iron_trapdoor',
         'icicle': 'icicle_side', 'pointed_dripstone': 'pointed_dripstone_up_tip', 'chiseled_deepslate': 'chiseled_deepslate'}


@cache
def colour(spec):
    name = spec.split()[0]
    if name in SPECIAL:
        return SPECIAL[name]
    space, _, short = name.rpartition(':')
    short = re.sub(r'_(stairs|slab|fence|wall)$', '', short)
    short = ALIAS.get(short, short)
    for end in ('', '_side', '_top', 's', '_planks', '_front', '_tip', '_block', '_log'):
        try:
            if space == 'frostbound':
                image = Image.open(os.path.join(ROOT, 'src/main/resources/assets/frostbound/textures/block', short + end + '.png'))
            else:
                image = Image.open(io.BytesIO(jar().read(f'assets/minecraft/textures/block/{short}{end}.png')))
        except (KeyError, FileNotFoundError):
            continue
        a = np.asarray(image.convert('RGBA')).reshape(-1, 4).astype(float)
        a = a[a[:, 3] > 60]
        return tuple(a[:, :3].mean(0))
    print('no texture for', spec)
    return (255, 0, 255)


SIDE = {'north': (0, 0, 1, .19), 'south': (0, .81, 1, 1), 'west': (0, 0, .19, 1), 'east': (.81, 0, 1, 1)}
ACROSS = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}


def boxes(spec):
    """The boxes a thin block is made of, or None for a full cube."""
    name, *props = spec.split()
    p = dict(q.split('=') for q in props)
    if name in ('untouched', 'air', 'ladder', 'lever'):
        return []
    if name.endswith(('_fence', '_wall', '_bars')):
        w = .25 if name.endswith('_wall') else .375 if name.endswith('_fence') else .45
        out = [(w, 0, w, 1 - w, 1, 1 - w)] if p.get('up') != 'false' else []
        arms = {'north': (.42, .2, 0, .58, .95, .5), 'south': (.42, .2, .5, .58, .95, 1), 'west': (0, .2, .42, .5, .95, .58), 'east': (.5, .2, .42, 1, .95, .58)}
        return out + [arms[d] for d in p if d in arms]
    if name.endswith('_chain'):
        return [{'x': (0, .4, .4, 1, .6, .6), 'y': (.4, 0, .4, .6, 1, .6), 'z': (.4, .4, 0, .6, .6, 1)}[p['axis']]]
    if name in ('icicle', 'pointed_dripstone'):
        w = {'tip': .36, 'frustum': .28, 'middle': .2, 'base': .14}.get(p.get('thickness'), .3)
        h = .72 if p.get('thickness') == 'tip' else 1
        return [(w, 0, w, 1 - w, h, 1 - w) if p['vertical_direction'] == 'up' else (w, 1 - h, w, 1 - w, 1, 1 - w)]
    if name.endswith('_trapdoor'):
        if p.get('open') == 'true':
            x0, z0, x1, z1 = SIDE[ACROSS[p['facing']]]
            return [(x0, 0, z0, x1, 1, z1)]
        return [(0, .8, 0, 1, 1, 1)]
    if name.endswith('_slab'):
        return [(0, .5, 0, 1, 1, 1) if p.get('type') == 'top' else (0, 0, 0, 1, .5, 1)]
    if name.endswith('_stairs'):
        top = p.get('half') == 'top'
        x0, z0, x1, z1 = {'north': (0, 0, 1, .5), 'south': (0, .5, 1, 1), 'west': (0, 0, .5, 1), 'east': (.5, 0, 1, 1)}[p['facing']]
        return [(0, .5 if top else 0, 0, 1, 1 if top else .5, 1), (x0, 0 if top else .5, z0, x1, .5 if top else 1, z1)]
    if 'lantern' in name and 'sea' not in name:
        return [(.25, 0, .25, .75, .65, .75)]
    if 'campfire' in name:
        return [(0, 0, 0, 1, .4, 1), (.3, .4, .3, .7, 1, .7)]
    if '_skull' in name:
        return [(.25, 0, .25, .75, .5, .75)]
    if name.endswith('_bed'):
        return [(0, 0, 0, 1, .55, 1)]
    return None


FACES = [((0, 1, 0), 1.0, [(0, 1, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1)]), ((0, -1, 0), .5, [(0, 0, 0), (1, 0, 0), (1, 0, 1), (0, 0, 1)]),
         ((0, 0, -1), .8, [(0, 0, 0), (1, 0, 0), (1, 1, 0), (0, 1, 0)]), ((0, 0, 1), .8, [(0, 0, 1), (1, 0, 1), (1, 1, 1), (0, 1, 1)]),
         ((-1, 0, 0), .62, [(0, 0, 0), (0, 0, 1), (0, 1, 1), (0, 1, 0)]), ((1, 0, 0), .62, [(1, 0, 0), (1, 0, 1), (1, 1, 1), (1, 1, 0)])]
GLOWING = ('lantern', 'glowstone', 'campfire', 'sea_')


def scene(path):
    """Every visible face of the castle and of a rolling snowfield around it, with flat Minecraft-like shading."""
    palette, cells, low, high, leg, r, down, facing = load(path)
    gx, gz = np.meshgrid(np.arange(-r, r + 1), np.arange(-r, r + 1), indexing='ij')
    terrain = np.round(-5 + 3.0 * np.sin(gx / 17 + 1) * np.cos(gz / 23) + 1.6 * np.sin(gz / 9 + gx / 31)).astype(int)
    g = np.clip(terrain, low, high)[:, None, :]
    names = palette + ['snow', 'dirt', 'stone']
    snow, dirt, stone = range(len(palette), len(palette) + 3)
    ys = np.arange(cells.shape[1])[None, :, None] - down
    earth = np.where(ys > g, 0, np.where(ys == g, snow, np.where(ys >= g - 2, dirt, stone)))
    cells = np.where(cells > 0, cells, earth)
    for x, z in np.argwhere(leg > 0):
        column = cells[x, :, z]
        k = int(np.argmax(column == leg[x, z])) - 1
        while k >= 0 and column[k] == 0:
            column[k] = leg[x, z]
            k -= 1
    shapes = [boxes(n) for n in names]
    solid = np.array([b is None for b in shapes])[cells]
    rgb = np.array([colour(n) for n in names])
    glow = np.array([any(k in n for k in GLOWING) for n in names])
    padded = np.pad(solid, 1)
    covered = np.flip(np.maximum.accumulate(np.flip(cells > 1, 1), 1), 1)
    sky = ~np.concatenate([covered[:, 1:], np.zeros_like(covered[:, :1])], 1)
    quads, colours = [], []
    rng = np.random.default_rng(1)
    for (dx, dy, dz), light, corners in FACES:
        hidden = padded[1 + dx:padded.shape[0] - 1 + dx, 1 + dy:padded.shape[1] - 1 + dy, 1 + dz:padded.shape[2] - 1 + dz]
        at = np.argwhere(solid & ~hidden)
        ids = cells[at[:, 0], at[:, 1], at[:, 2]]
        c = np.where(glow[ids][:, None], rgb[ids] * 1.15, rgb[ids] * light * rng.uniform(.9, 1.06, (len(ids), 1)))
        if dy == 1:
            c = np.where(sky[at[:, 0], at[:, 1], at[:, 2]][:, None], np.array([232, 240, 248.0]) * rng.uniform(.95, 1, (len(ids), 1)), c)
        quads.append(at[:, None, :] + np.array(corners)[None])
        colours.append(c)
    for i, parts in enumerate(shapes):
        at = np.argwhere(cells == i) if parts else ()
        if not len(at):
            continue
        for x0, y0, z0, x1, y1, z1 in parts:
            for _, light, corners in FACES:
                q = np.array([(x1 if a else x0, y1 if b else y0, z1 if c else z0) for a, b, c in corners])
                quads.append(at[:, None, :] + q[None])
                colours.append(np.tile(rgb[i] * (1.15 if glow[i] else light), (len(at), 1)))
    return np.concatenate(quads) + np.array([-r, -down, -r]), np.concatenate(colours), facing


def draw(quads, colours, facing, view):
    yaw, distance, up, fov, aim = VIEWS[view]
    a = math.radians(yaw + 90 * facing)
    eye = np.array([math.sin(a) * distance, up, -math.cos(a) * distance])
    f = np.array([0, aim, 0.0]) - eye
    f /= np.linalg.norm(f)
    right = np.cross(f, [0, 1, 0])
    right /= np.linalg.norm(right)
    top = np.cross(right, f)
    rel = quads - eye
    depth = rel @ f
    keep = depth.min(1) > 1
    rel, depth, colours = rel[keep], depth[keep], colours[keep]
    k = W / 2 / math.tan(math.radians(fov / 2))
    sx, sy = W / 2 + rel @ right / depth * k, H / 2 - rel @ top / depth * k
    area = np.abs((sx[:, 0] - sx[:, 2]) * (sy[:, 1] - sy[:, 3]) - (sx[:, 1] - sx[:, 3]) * (sy[:, 0] - sy[:, 2])) / 2
    on = (sx.max(1) > 0) & (sx.min(1) < W) & (sy.max(1) > 0) & (sy.min(1) < H) & (area > .15)
    sx, sy, depth, colours = sx[on], sy[on], depth[on].mean(1), colours[on]
    fog = np.clip((depth - 60) / 320, 0, .55)[:, None]
    paint = np.clip(colours * np.array([.72, .78, .95]) * (1 - fog) + SKY * fog, 0, 255).astype(int)
    image = Image.new('RGB', (W, H), tuple(int(v) for v in SKY))
    pen = ImageDraw.Draw(image)
    xy = np.stack([sx, sy], -1).reshape(len(sx), 8)
    for i in np.argsort(-depth):
        pen.polygon(xy[i].tolist(), fill=tuple(int(v) for v in paint[i]))
    return image


def job(args):
    path, views = args
    quads, colours, facing = scene(path)
    row = [draw(quads, colours, facing, v) for v in views]
    for image in row:
        ImageDraw.Draw(image).text((8, 6), os.path.basename(path)[:-4], fill=(255, 255, 255))
    return row


if __name__ == '__main__':
    out, views, paths = sys.argv[1], sys.argv[2].split(','), sys.argv[3:]
    with ProcessPoolExecutor(3) as pool:
        rows = list(pool.map(job, [(p, views) for p in paths]))
    sheet = Image.new('RGB', (W * len(views), H * len(rows)))
    for j, row in enumerate(rows):
        for i, image in enumerate(row):
            sheet.paste(image, (i * W, j * H))
    sheet.save(out, quality=88)
    print(out, sheet.size)
