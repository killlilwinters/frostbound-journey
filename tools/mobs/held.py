"""Puts an item into the hand of a rig, in the place where the game draws it, so that the preview shows how a weapon is held.

The steps are those of GeckoLib's ItemInHandGeoLayer followed by the item's own display settings for the third person."""
import json
import math
import os

import numpy as np
from PIL import Image

from riglib import _around, _trans

ART = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../src/main/resources/assets/frostbound')
HOLD = {'minecraft:item/handheld': ((0, -90, 55), (0, 4, .5), (.85, .85, .85)), 'minecraft:item/crossbow': ((-90, 0, -60), (2, .1, -3), (.9, .9, .9)),
        'minecraft:item/bow': ((-80, 260, -40), (-1, -2, 2.5), (.9, .9, .9)), 'minecraft:item/generated': ((0, 0, 0), (0, 3, 1), (.55, .55, .55))}
FLIP = np.diag([-1., 1, 1, 1])                                                           # rigs are mirrored in x


class Sheet:
    """One side of the picture."""
    def __init__(self, pixels):
        self.pixels, self.dark = pixels, np.zeros(pixels.shape[:2], bool)


def _turn(axis, degrees):
    c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
    m = np.eye(4)
    a, b = {'x': (1, 2), 'y': (2, 0), 'z': (0, 1)}[axis]
    m[a, a], m[a, b], m[b, a], m[b, b] = c, -s, s, c
    return m


def _place(name):
    model = json.load(open(f'{ART}/models/item/{name}.json'))
    rot, move, size = HOLD[model['parent']]
    own = model.get('display', {}).get('thirdperson_righthand')
    if own:
        rot, move, size = own.get('rotation', (0, 0, 0)), own.get('translation', (0, 0, 0)), own.get('scale', (1, 1, 1))
    return _turn('x', -90) @ _trans((0, 2, -1)) @ _trans(move) @ _turn('x', rot[0]) @ _turn('y', rot[1]) @ _turn('z', rot[2]) @ np.diag([*size, 1.]) @ _trans((-8, -8, -8))


def _slab(name):
    art = np.asarray(Image.open(f'{ART}/textures/item/{name}.png').convert('RGBA'))[:16]
    for z in (7.5, 8.5):
        yield np.array([[0, 16, z], [16, 16, z], [16, 0, z], [0, 0, z]], float), 'front', Sheet(art)
    solid = np.pad(art[..., 3] > 25, 1)
    for y, x in zip(*np.nonzero(solid[1:-1, 1:-1])):
        side = Sheet(art[y:y + 1, x:x + 1])
        top, low = 16 - y, 15 - y
        for dy, dx, a, b in ((-1, 0, (x, top), (x + 1, top)), (1, 0, (x, low), (x + 1, low)), (0, -1, (x, top), (x, low)), (0, 1, (x + 1, top), (x + 1, low))):
            if not solid[y + 1 + dy, x + 1 + dx]:
                yield np.array([[*a, 7.5], [*b, 7.5], [*b, 8.5], [*a, 8.5]], float), 'left' if dx else 'top', side


def give(rig, name, bone='hand_item_r'):
    """The rig holds this item from now on, whatever pose it is drawn in."""
    bare, face, sheets, by = rig.world, rig._face, list(_slab(name)), {b.name: b for b in rig.bones}
    place = _place(name)

    def matrix(b, pose):
        p = [*pose.get(b.name, ()), 0, 0, 0, 0, 0, 0][:6]
        up = matrix(by[b.parent], pose) if b.parent else np.eye(4)
        return up @ _trans(p[3:6]) @ _around(b.pivot, [b.rot[i] + p[i] for i in range(3)])

    def world(pose=None, hide=()):
        m = matrix(by[bone], pose or {}) @ _trans(by[bone].pivot) @ FLIP @ place
        return bare(pose, hide) + [((m @ np.c_[q, np.ones(4)].T).T[:, :3], n, s) for q, n, s in sheets]
    rig.world = world
    rig._face = lambda c, n: (c.pixels, c.dark) if isinstance(c, Sheet) else face(c, n)
    return rig
