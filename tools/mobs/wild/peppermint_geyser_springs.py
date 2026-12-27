"""peppermint_geyser_springs: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py.

The Geyser Otter has known for a long time what the Survey is still measuring: thirteen seconds, twenty-three blocks. It goes up for the way down. The Encruster grew rock candy on strings here, and was in the pool to his
knees when it cooled. Sugar goes on growing in the cold. It only needs something to grow on."""
import math
import os
import sys

from haunts import angles, standard
from wildkit import *

LAND = 'peppermint_geyser_springs'
none, whole, gone = (0, 0, 0), (1, 1, 1), (0, 0, 0)


def act(r, name, ticks, base, tracks, loop=False, hidden=()):
    """One act: `base` is the pose it holds, {bone: (rot, pos)}; `tracks` is {bone or bone.pos or bone.scale: [(second, value), ...]}, absolute. Whatever is `hidden` is scaled away."""
    end = ticks / 20
    a = r.anim(name, end, True if loop else 'hold_on_last_frame')
    for bone, (rot, pos) in base.items():
        if bone not in tracks:
            a.rot(bone, (0, rot), (end, rot))
        if bone + '.pos' not in tracks and any(pos):
            a.pos(bone, (0, pos), (end, pos))
    for key, keys in tracks.items():
        bone, _, channel = key.partition('.')
        keys = list(keys)
        if keys[-1][0] < end:
            keys.append((end, keys[-1][1]))
        getattr(a, channel or 'rot')(bone, *keys)
    for bone in hidden:
        if bone + '.scale' not in tracks:
            a.scale(bone, (0, gone), (end, gone))
    return a


# --------------------------------------------------------------------------------------------------------- rock candy
MINT = ramp('#5cae96', '#79c9b0', '#98dcc7', '#b8ecdc', '#dcf7ee', n=8)
WHITE = ramp('#b9c6c2', '#d2dcd8', '#e6edea', '#f8fbf9', n=7)


def facets(pal, alpha=232, end=None):
    """A crystal has a light side, a dark side and one that is neither, on every face again, and is darkest where it grows out of something. `end` is how light its end is, from 0 to 1."""
    def paint(f):
        n = len(pal)
        for name, a in zip(f.NAMES, f.all()):
            h, w = a.shape[:2]
            for y in range(h):
                for x in range(w):
                    if name in ('top', 'bottom'):
                        v = (n - 2.2 if end is None else (n - 1) * end) if name == 'top' else 1
                    else:
                        side = 1.5 * (.5 - (x + .5) / w) * 2 if w > 1 else .4
                        v = n * .52 + side + (.42 - (y + .5) / h) * 2.6 + dict(front=.3, right=.7, left=-.7, back=0)[name]
                    a[y, x] = C(pal[int(np.clip(round(v + f.rng.normal(0, .32)), 0, n - 1))])
        f.alpha(alpha)
    return paint


POINT = {2: ((1, 1, 1), .2), 3: ((2, 2, 3), -.02), 4: ((3, 3, 4), -.11)}                         # how big the box is that makes the edge, and how much it is blown up


def crystal(bone, at, w, long_, rot, pal, name):
    """One prism growing out of `at`, cut to an edge like quartz: a box on its corner, half of it sunk into the shaft. Never a smaller box on top of a bigger one: that looks like a bottle."""
    x, y, z = at
    bone.cube((x - w / 2, y - 1, z - w / 2), (w, long_, w), facets(pal, end=.62 if w > 1 else None), rot=rot, pivot=at, share=f'{name}{w}{long_}')
    if w > 1:
        size, more = POINT[w]
        turned = standard(rot)
        middle = tuple(np.array(at, float) + turned @ np.array([0, long_ - 1.05, 0]))
        bone.cube(tuple(m - s / 2 for m, s in zip(middle, size)), size, facets(pal[1:]), rot=tuple(round(v, 3) for v in angles(turned @ standard((0, 0, 45)))), pivot=middle, share=f'{name}t{w}', inflate=more)


# ------------------------------------------------------------------------------------------------------- geyser otter
COAT = ramp('#594438', '#6e5545', '#846955', '#997d67', '#ae937b', n=8)
CREAM = ramp('#b7a48c', '#cdbda6', '#e0d3bf', '#efe6d6', n=6)
PAD = ramp('#3d302b', '#50403a', '#64524a', n=4)


def geyser_otter():
    r = Rig('geyser_otter', 64, seed=611, visible=(2, 2))

    def wet(f):
        """The fur of somebody who is never quite dry: it lies in strands, and it shines along the back."""
        f.material(COAT, grain=.8, fall=1.5, streak=.35, top=.6)
        for y in range(f.top.shape[0]):
            for x in range(f.top.shape[1]):
                if f.rng.random() < .16:
                    f.top[y, x] = C(mix(f.top[y, x], COAT[-1], .55))

    def trunk(f):
        wet(f)
        f.bottom[:] = [[f.pick(CREAM[1:4]) for _ in range(f.w)] for _ in range(f.d)]
        for side in (f.right, f.left):
            for x in range(side.shape[1]):
                side[-1, x] = C(mix(side[-1, x], CREAM[1], .55))
                if f.rng.random() < .35:
                    side[-2, x] = C(mix(side[-2, x], CREAM[0], .4))
        for x in range(f.w):
            for y in range(f.h - 2, f.h):
                f.front[y, x] = f.pick(CREAM[1:4])

    root = r.bone('root')
    roll = root.bone('roll', (0, 5, 1))
    body = roll.bone('body', (0, 5, 3))
    body.cube((-2.5, 3, 1), (5, 4, 7), trunk)
    chest = body.bone('chest', (0, 5, 1.5))
    chest.cube((-2.5, 3.1, -4.5), (5, 4, 6), trunk, inflate=.12)
    head = chest.bone('head', (0, 6, -4))

    def skull(f):
        wet(f)
        for side in (f.right, f.left):
            for x in range(side.shape[1]):
                side[-1, x] = f.pick(CREAM[1:4])
                if f.rng.random() < .6:
                    side[-2, x] = C(mix(side[-2, x], CREAM[2], .55))
        for x in range(f.w):
            f.front[-1, x] = f.pick(CREAM[2:5])
        f.bottom[:] = [[f.pick(CREAM[2:5]) for _ in range(f.w)] for _ in range(f.d)]
        f.front[1, 0] = f.front[1, -1] = C('#241b18')
        f.front[0, 0] = f.front[0, -1] = COAT[5]
    head.cube((-2.5, 4.6, -8.4), (5, 4, 5), skull)

    def snout(f):
        f.material(CREAM[2:], grain=.5, fall=.5)
        f.top[:] = [[f.pick(CREAM[1:4]) for _ in range(f.w)] for _ in range(f.d)]
        f.front[0, 1] = C('#3b2b29')                                                        # a nose
        f.top[-1, 1] = C('#4b3936')
        for x in (0, 2):                                                                    # where the whiskers grow
            f.front[1, x] = C(mix(f.front[1, x], CREAM[0], .7))
    head.cube((-1.5, 4.7, -10.2), (3, 2, 2), snout)
    for sx in (-1, 1):
        head.bone('ear_' + 'rl'[sx > 0], (sx * 2.5, 7.4, -5.4)).cube((sx * 2.6 - .5, 6.9, -5.9), (1, 1, 1), lambda f: f.material(COAT[1:5], grain=.5), share='ear')
    tail = body.bone('tail', (0, 5.4, 7.6))
    tail.cube((-1.5, 3.8, 7.4), (3, 3, 5), wet)
    tail.bone('tip', (0, 5.2, 12)).cube((-1, 4.1, 11.8), (2, 2, 6), wet)

    def leg(f):
        f.material(COAT[:6], grain=.7, fall=1)
        for a in f.sides():
            a[-1] = [f.pick(PAD) for _ in range(a.shape[1])]
        f.bottom[:] = [[f.pick(PAD) for _ in range(f.w)] for _ in range(f.d)]
    for side, sx in (('r', -1), ('l', 1)):
        fore = chest.bone(f'leg_f{side}', (sx * 1.7, 4, -2.6))
        fore.cube((sx * 1.8 - 1, 1, -3.6), (2, 3, 2), leg, share='fore', mirror=sx > 0)
        hind = body.bone(f'leg_h{side}', (sx * 1.8, 4, 6))
        hind.cube((sx * 1.9 - 1, 1, 5), (2, 3, 2), leg, share='hind', mirror=sx > 0)
        hind.cube((sx * 1.9 - 1, 1, 4), (2, 1, 1), lambda f: f.material(PAD, grain=.5), share='toes', mirror=sx > 0)
    # rock candy, sucked until it was round. It lives under one arm, and on the belly when there is time
    chest.bone('pebble', (0, 2.2, -2)).cube((-1, 1.2, -3), (2, 2, 2), facets(MINT[2:], 255))
    for bone in r.bones:                                                                    # it is lower than one would think
        bone.pivot = (bone.pivot[0], bone.pivot[1] - 1, bone.pivot[2])
        for cube in bone.cubes:
            cube.origin = (cube.origin[0], cube.origin[1] - 1, cube.origin[2])
    otter_moves(r)
    return r


def otter_moves(r):
    shut = ('pebble',)
    a = r.anim('misc.idle', 4, True)
    a.wave('chest', (1.2, 0, 0)).wave('head', (2, 6, 0), phase=.2).wave('tail', (2, 9, 0), base=(-14, 0, 0), phase=.4).wave('tip', (2, 12, 0), base=(-8, 0, 0), phase=.6)
    a.scale('pebble', (0, gone), (4, gone))
    TAIL = {'tail': ((-14, 0, 0), none), 'tip': ((-8, 0, 0), none)}
    # on its back everything is the other way up: its paws meet over its belly, and its chin is on its chest
    BACK = {'roll': ((0, 0, 180), none), 'head': ((34, 0, 0), none), 'chest': ((8, 0, 0), none), 'leg_fr': ((14, 0, -30), none), 'leg_fl': ((14, 0, 30), none), 'leg_hr': ((38, 0, 20), none), 'leg_hl': ((38, 0, -20), none), 'tail': ((4, 0, 0), none),
            'tip': ((4, 0, 0), none)}

    act(r, 'ride.peer', 44, TAIL, {                                                         # is anybody home?
        'chest': [(0, none), (.35, (16, 0, 0)), (.9, (20, 0, 0)), (1.05, (22, 0, 0)), (1.2, (-14, 0, 0)), (1.5, (-10, 0, 0)), (2.2, none)],
        'head': [(0, none), (.35, (34, 0, 0)), (.6, (34, 0, 16)), (.9, (34, 0, -14)), (1.1, (36, 0, 0)), (1.2, (-18, 0, 0)), (1.5, (6, 0, 0)), (1.75, (4, 28, 0)), (2.0, (4, -22, 0)), (2.2, none)],
        'body.pos': [(0, none), (1.1, (0, 0, -1)), (1.2, (0, .4, 1.4)), (1.6, (0, 0, .6)), (2.2, none)], 'tail': [(0, (-14, 0, 0)), (.9, (-20, 0, 0)), (1.2, (28, 0, 0)), (1.6, (-10, 0, 0)), (2.2, (-14, 0, 0))],
        'ear_r': [(0, none), (1.1, none), (1.2, (0, 0, -30)), (1.6, none)], 'ear_l': [(0, none), (1.1, none), (1.2, (0, 0, 30)), (1.6, none)]}, hidden=shut)
    # it sits up like somebody at a bus stop, and passes the pebble from paw to paw
    SIT = {'body': ((-36, 0, 0), (0, -.6, 0)), 'chest': ((-24, 0, 0), none), 'leg_hr': ((32, 0, 6), none), 'leg_hl': ((32, 0, -6), none), 'tail': ((44, 0, 0), none), 'tip': ((-6, 0, 0), none)}
    a = act(r, 'ride.wait', 60, {k: v for k, v in SIT.items() if k not in ('tail', 'tip')}, {
        'head': [(0, (56, 0, 0)), (.7, (56, 0, 0)), (.9, (50, 0, 26)), (1.5, (50, 0, 26)), (1.7, (66, 0, 0)), (2.6, (66, 0, 0)), (3, (56, 0, 0))],
        'leg_fr': [(0, (-34, 0, 14)), (.4, (-44, 0, 14)), (.8, (-34, 0, 14)), (1.2, (-44, 0, 14)), (1.6, (-34, 0, 14)), (3, (-34, 0, 14))], 'leg_fl': [(0, (-44, 0, -14)), (.4, (-34, 0, -14)), (.8, (-44, 0, -14)), (1.2, (-34, 0, -14)), (1.6, (-44, 0, -14)), (3, (-44, 0, -14))],
        'pebble': [(0, none), (3, none)], 'pebble.pos': [(0, (0, -.7, -1.5))], 'pebble.scale': [(0, (.9, .9, .9))]}, loop=True)
    a.wave('tail', (0, 13, 0), base=(44, 0, 0), cycles=2).wave('tip', (0, 16, 0), base=(-6, 0, 0), cycles=2, phase=-.12)
    # there it is. Flat on the hole, ears down, eyes front
    shiver = [(0, none), (.2, none)] + [(.2 + k * .06, (0, 0, (1.2 + k * .16) * (-1) ** k)) for k in range(1, 21)] + [(1.5, none)]
    act(r, 'ride.brace', 30, {}, {
        'roll': shiver, 'root.pos': [(0, none), (.2, (0, 1, 0)), (.4, (0, -1.9, 0))], 'chest': [(0, none), (.4, (4, 0, 0))], 'head': [(0, none), (.2, (-20, 0, 0)), (.4, (6, 0, 0)), (1.2, (-6, 0, 0))],
        'leg_fr': [(0, none), (.4, (-58, 0, 24))], 'leg_fl': [(0, none), (.4, (-58, 0, -24))], 'leg_hr': [(0, none), (.4, (52, 0, 26))], 'leg_hl': [(0, none), (.4, (52, 0, -26))],
        'tail': [(0, (-14, 0, 0)), (.4, (6, 0, 0)), (1.2, (24, 0, 0))], 'tip': [(0, (-8, 0, 0)), (.4, (0, 0, 0)), (1.2, (14, 0, 0))], 'ear_r': [(0, none), (.4, (0, 0, -34))], 'ear_l': [(0, none), (.4, (0, 0, 34))]}, hidden=shut)
    # up: everything it has points down
    a = act(r, 'ride.rise', 12, {'chest': ((-16, 0, 0), none), 'body': ((12, 0, 0), none)}, {}, loop=True, hidden=shut)
    for bone, base, amp, ph in (('leg_fr', (30, 0, 22), 10, 0), ('leg_fl', (30, 0, -22), 10, .5), ('leg_hr', (24, 0, 18), 12, .3), ('leg_hl', (24, 0, -18), 12, .8), ('tail', (-52, 0, 0), 9, .2), ('tip', (-26, 0, 0), 14, .4), ('head', (-14, 0, 0), 3, .1),
                                ('ear_r', (0, 0, -40), 12, 0), ('ear_l', (0, 0, 40), 12, .5)):
        a.wave(bone, (amp, 0, 0), base=base, phase=ph)
    a.wave('roll', (0, 0, 5), phase=.25)
    # on top of the water, twenty-three blocks above the ground, one lies very well
    a = act(r, 'ride.surf', 40, {k: v for k, v in BACK.items() if k not in ('roll', 'head', 'tail', 'tip', 'leg_fr', 'leg_fl', 'leg_hr', 'leg_hl')}, {}, loop=True, hidden=shut)
    a.wave('roll', (3, 0, 9), base=(0, 0, 180)).wave('root', (0, .9, 0), channel='position', cycles=2).wave('head', (3, 10, 0), base=(34, 0, 0), phase=.3).wave('tail', (0, 16, 0), base=(4, 0, 0), phase=.1).wave('tip', (0, 22, 0), base=(4, 0, 0), phase=-.05)
    for bone, base, ph in (('leg_fr', (-20, 0, 74), 0), ('leg_fl', (-20, 0, -74), .5), ('leg_hr', (20, 0, 58), .25), ('leg_hl', (20, 0, -58), .75)):
        a.wave(bone, (9, 0, 8), base=base, phase=ph)

    def lying(name, sway, rock):
        """The pebble on the belly, and two paws that drum on it. Four beats and a rest."""
        beat_r, beat_l = [(0, (14, 0, -30))], [(0, (14, 0, 30))]
        for k in range(4):
            t = .2 + k * .25
            for keys, s in ((beat_r if k % 2 == 0 else beat_l, -1 if k % 2 == 0 else 1),):
                keys += [(t - .1, (-14, 0, 22 * s)), (t, (18, 0, 32 * s)), (t + .1, (14, 0, 30 * s))]
        a = act(r, name, 40, {k: v for k, v in BACK.items() if k in ('chest', 'leg_hr', 'leg_hl')}, {'leg_fr': beat_r, 'leg_fl': beat_l, 'pebble.scale': [(0, whole)]}, loop=True)
        a.wave('roll', (rock, 0, sway), base=(0, 0, 180)).wave('head', (3, 0, 0), base=(36, 0, 0), phase=.4).wave('tail', (0, 15, 0), base=(4, 0, 0)).wave('tip', (0, 20, 0), base=(4, 0, 0), phase=-.12)
        return a
    lying('ride.float', 8, 5)
    lying('ride.bob', 4, 2).wave('root', (0, .6, 0), channel='position', phase=.2)
    # in it goes, back first. Then for a moment there is only the water
    act(r, 'ride.splash', 34, {k: v for k, v in BACK.items() if k in ('chest', 'tail', 'tip')}, {
        'roll': [(0, (0, 0, 180)), (.15, (-34, 0, 180)), (.5, (-20, 0, 196)), (.9, (12, 0, 176)), (1.2, (-4, 0, 182)), (1.5, (0, 0, 180))], 'root.pos': [(0, none), (.15, (0, -7, 0)), (.45, (0, -13, 0)), (.8, (0, -11, 0)), (1.05, (0, 2.4, 0)), (1.3, (0, -.8, 0)), (1.6, none)],
        'head': [(0, (34, 0, 0)), (.2, (60, 0, 0)), (1.0, (10, 0, 0)), (1.15, (30, 26, 0)), (1.28, (30, -26, 0)), (1.4, (32, 12, 0)), (1.6, (36, 0, 0))],
        'leg_fr': [(0, (14, 0, -30)), (.15, (-40, 0, 60)), (.8, (-10, 0, 30)), (1.5, (14, 0, -30))], 'leg_fl': [(0, (14, 0, 30)), (.15, (-40, 0, -60)), (.8, (-10, 0, -30)), (1.5, (14, 0, 30))],
        'leg_hr': [(0, (38, 0, 20)), (.15, (-20, 0, 30)), (1, (38, 0, 20))], 'leg_hl': [(0, (38, 0, -20)), (.15, (-20, 0, -30)), (1, (38, 0, -20))]}, hidden=shut)
    # or not into the water
    act(r, 'ride.land', 50, {}, {
        'roll': [(0, (0, 0, 180)), (.1, (-8, 0, 180)), (.3, (0, 0, 180)), (1.5, (0, 0, 180)), (1.7, (0, 0, 200)), (1.95, (0, 0, 372)), (2.15, (0, 0, 356)), (2.3, (0, 0, 360))],
        'root.pos': [(0, (0, -1, 0)), (.1, (0, -4.4, 0)), (.22, (0, -2.2, 0)), (.34, (0, -3.2, 0)), (1.65, (0, -3.2, 0)), (1.85, (0, 3, 0)), (2.05, (0, -.8, 0)), (2.3, none)],
        'head': [(0, (34, 0, 0)), (.1, (-10, 0, 0)), (.3, (20, 0, 0)), (.8, (22, 0, 0)), (1.0, (40, 34, 0)), (1.3, (40, -30, 0)), (1.6, (20, 0, 0)), (2.0, (14, 0, 0)), (2.5, none)],
        'leg_fr': [(0, (14, 0, -30)), (.1, (-30, 0, 70)), (.35, (-16, 0, 62)), (1.5, (-16, 0, 62)), (1.9, none)], 'leg_fl': [(0, (14, 0, 30)), (.1, (-30, 0, -70)), (.35, (-16, 0, -62)), (1.5, (-16, 0, -62)), (1.9, none)],
        'leg_hr': [(0, (38, 0, 20)), (.1, (-26, 0, 50)), (.35, (6, 0, 44)), (.7, (6, 0, 44)), (.8, (22, 0, 44)), (.9, (6, 0, 44)), (1.5, (6, 0, 44)), (1.9, none)], 'leg_hl': [(0, (38, 0, -20)), (.1, (-26, 0, -50)), (.35, (6, 0, -44)), (1.5, (6, 0, -44)), (1.9, none)],
        'tail': [(0, (4, 0, 0)), (.1, (-30, 0, 0)), (.3, (0, 0, 0)), (1.5, none), (2.0, (-24, 0, 0)), (2.5, (-14, 0, 0))], 'tip': [(0, (4, 0, 0)), (.14, (-34, 0, 0)), (.4, none), (2.5, (-8, 0, 0))]}, hidden=shut)
    wild = lambda amp, late, start=.2: [(0, none), (start, none)] + [(start + late + k * .07, (0, 0, amp * (-1) ** k * math.sin(math.pi * (k + 1) / 15))) for k in range(14)] + [(1.45, none)]
    act(r, 'ride.shake', 30, {}, {
        'head': wild(34, 0), 'chest': wild(20, .06), 'body': wild(14, .12), 'tail': [(t, (-14, z * 1.4, 0)) for t, (_, _, z) in wild(24, .18)[:-1]] + [(1.5, (-14, 0, 0))], 'tip': [(t, (-8, z * 1.6, 0)) for t, (_, _, z) in wild(24, .22)[:-1]] + [(1.5, (-8, 0, 0))],
        'leg_fr': [(0, none), (.2, (-6, 0, 10)), (1.3, (-6, 0, 10)), (1.5, none)], 'leg_fl': [(0, none), (.2, (-6, 0, -10)), (1.3, (-6, 0, -10)), (1.5, none)]}, hidden=shut)


# --------------------------------------------------------------------------------------------------------- encruster
ICE = ramp('#65897d', '#7fa396', '#9cbdb1', '#bad5cb', '#dbebe4', n=8)
APRON = ramp('#a09482', '#b7ab98', '#cdc3b1', '#dfd7c8', '#ece6da', n=8)
STICK = ramp('#5b4736', '#735b45', '#8c7056', n=5)
SUGAR = ramp('#dfe6e0', '#eff3ee', '#fbfcfa', n=4)


def encruster():
    r = Rig('encruster', 128, seed=727, visible=(3, 3))

    def ice(alpha=214):
        def paint(f):
            f.material(ICE, grain=.8, fall=1.5, top=1.6)
            for a in f.sides():
                for x in range(a.shape[1]):
                    if f.rng.random() < .6:
                        a[-1, x] = C(mix(a[-1, x], f.pick(SUGAR), .4))
            f.alpha(alpha)
        return paint

    def sugared(pal, rise):
        """Whatever has stood in that pool has a crust from below up."""
        def paint(f):
            f.material(pal, grain=.7, fall=1.0, streak=.3)
            for a in f.sides():
                h = a.shape[0]
                for x in range(a.shape[1]):
                    for y in range(h - int(f.rng.integers(1, rise + 1)), h):
                        a[max(0, y), x] = C(mix(a[max(0, y), x], f.pick(MINT[3:]), .75))
        return paint

    root = r.bone('root')
    torso = root.bone('torso', (0, 10, 1), (17, 0, 6))
    torso.cube((-4.5, 9.4, -2), (9, 11, 6), ice())

    def bib(f):
        sugared(APRON, 3)(f)
        for y, x in ((2, 2), (3, 5), (6, 3), (5, 6), (8, 1)):                                # syrup, from better days
            if y < f.h and x < f.w:
                f.front[y, x] = C(mix(f.front[y, x], '#9c7a58', .35))
    torso.cube((-3.5, 10, -2.8), (7, 9, 1), bib)
    torso.bone('apron', (0, 10.4, -2.4)).cube((-4.5, 3.4, -3), (9, 7, 1), lambda f: (sugared(APRON, 3)(f), f.tatter(1)))
    head = torso.bone('head', (-1.2, 19.4, -2.6), (-6, 0, -6))

    def face(f):
        ice(238)(f)
        deep = ramp('#22312c', '#33463f', '#4b655b', '#6f9084', n=6)
        for y in range(1, f.h):
            for x in range(1, f.w - 1):
                v = .8 + max(0, y - 3) * .95 + abs(x - 3) * .55 + f.rng.normal(0, .35)
                f.front[y, x] = C(deep[int(np.clip(round(v), 0, 5))])
        f.stamp('front', 1, 3, ['g'], dict(g='#bfe6d6'), glow='g')                          # the other one has grown over
    head.cube((-4.7, 17, -8.6), (7, 7, 7), face)

    def cap(f):
        f.material(APRON[3:], grain=.6, fall=1.0, streak=.6)
        for y, x in zip(*np.nonzero(f.rng.random(f.top.shape[:2]) < .5)):
            f.top[y, x] = f.pick(SUGAR)
    head.cube((-5.2, 23, -9.1), (8, 2, 8), cap)
    head.cube((-4.2, 25, -7.6), (7, 2, 6), cap)
    crystal(head, (1.4, 20, -8.2), 2, 4, (34, 0, -30), MINT, 'm')
    crystal(head, (2.2, 21.8, -5.4), 2, 5, (0, 0, -52), WHITE, 'w')
    crystal(head, (.4, 18.4, -8.4), 1, 3, (60, 0, -10), WHITE, 'w')
    # what it has grown into: a whole hillside of it, on one shoulder
    hump = torso.bone('hump', (2, 18, 3))
    for at, w, long_, rot, pal in (
            ((3.6, 17, 2.6), 4, 13, (-20, 0, -22), MINT), ((0, 18, 3.4), 3, 11, (-36, 0, 2), WHITE), ((6, 16, 1.4), 3, 9, (-8, 0, -52), WHITE), ((2, 14, 3.6), 4, 8, (-66, 0, -14), MINT), ((-3, 17, 3.4), 3, 7, (-48, 0, 22), MINT),
            ((5.6, 13, 2.8), 3, 6, (-58, 0, -58), MINT), ((-1.6, 12, 3.6), 2, 5, (-80, 0, 14), WHITE), ((3.4, 19, -.4), 2, 6, (14, 0, -26), MINT), ((6.4, 18.4, 3), 2, 7, (-34, 0, -40), MINT), ((-3.8, 14, 3.4), 2, 4, (-70, 0, 40), WHITE)):
        crystal(hump, at, w, long_, rot, pal, 'm' if pal is MINT else 'w')
    # the hand he works with
    arm = torso.bone('arm_r', (-5.6, 18.6, .4))
    arm.cube((-8.2, 10.6, -1.4), (4, 9, 4), ice())
    fore = arm.bone('fore_r', (-6.2, 11, .4))
    fore.cube((-7.8, 3, -1), (3, 8, 3), ice())
    hand = fore.bone('hand_r', (-6.3, 3.4, .4))
    hand.cube((-8.3, 1.2, -1.6), (4, 3, 4), ice(228))
    rod = hand.bone('rod', (-6.3, 2.6, .4))
    rod.cube((-6.8, 2.1, -15), (1, 1, 19), lambda f: f.material(STICK, grain=.6, fall=.3))
    string = rod.bone('string', (-6.3, 2.2, -14.4))
    beads = string
    for k, (w, h) in enumerate(((1, 2), (2, 3), (2, 2), (3, 3))):                            # candy on a string, the biggest at the bottom, where it hung in the pot
        y = 2.4 - sum((2, 3, 2, 3)[:k + 1])
        beads = beads.bone(f'bead_{k}', (-6.3, y + h, -14.4))
        beads.cube((-6.3 - w / 2, y, -14.4 - w / 2), (w, h, w), facets(MINT if k % 2 else WHITE), share=f'bead{k}', inflate=-.04 * (k + 1))
    # and the one that was in the pool the longest
    club = torso.bone('arm_l', (5.6, 18.2, .4))
    club.cube((4.2, 10, -1.6), (4, 9, 4), ice())
    fist = club.bone('fore_l', (6.2, 10.6, .4))
    fist.cube((4, 4, -2), (5, 7, 5), facets(MINT), inflate=.06)
    for at, w, long_, rot, pal in (((6.6, 5, .4), 3, 3, (0, 0, 166), MINT), ((8, 7, .8), 3, 6, (10, 0, -112), WHITE), ((6.4, 6.4, -1.4), 2, 5, (104, 0, 8), MINT), ((6, 6, 2.4), 2, 5, (-112, 0, -14), WHITE), ((4.8, 5, -.6), 2, 3, (30, 0, 150), WHITE)):
        crystal(fist, at, w, long_, rot, pal, 'm' if pal is MINT else 'w')
    for side, sx in (('r', -1), ('l', 1)):
        leg = root.bone(f'leg_{side}', (sx * 2.5, 10, 1))
        leg.cube((sx * 2.5 - 2, 3, -1), (4, 7, 4), ice(), share='thigh', mirror=sx > 0)
        leg.cube((sx * 2.5 - 2.5, 0, -1.7), (5, 4, 5), sugared(MINT[1:6], 2), share='shin', mirror=sx > 0)
    crystal(r.by_name['leg_l'], (4.4, 1.4, 1), 2, 4, (0, 0, -50), WHITE, 'w')
    crystal(r.by_name['leg_l'], (3.6, 1.2, 2.8), 2, 4, (-50, 0, -16), MINT, 'm')
    crystal(r.by_name['leg_r'], (-4.4, 1.6, 1.6), 2, 4, (-12, 0, 52), WHITE, 'w')
    encruster_moves(r)
    return r


def encruster_moves(r):
    ROD = {'arm_r': ((-26, 0, 6), none), 'fore_r': ((-42, 0, 0), none), 'hand_r': ((6, 0, 0), none), 'string': ((44, 0, 0), none)}
    REST = {**ROD, 'arm_l': ((-10, 0, -9), none), 'fore_l': ((-16, 0, 0), none)}
    a = r.anim('misc.idle', 4, True)
    a.wave('torso', (1.6, 0, 1.0)).wave('head', (2, 7, 2), phase=.3).wave('apron', (1.6, 0, 0), phase=.2)
    for bone, (rot, _) in REST.items():
        a.wave(bone, (1.6, 0, .8), base=rot, phase=.1 if bone.endswith('r') else .45)
    for k in range(4):
        a.wave(f'bead_{k}', (2 + k, 0, 2 + k), phase=.2 - k * .07)
    act(r, 'attack.swing', 18, ROD, {                                                       # the heavy one, from below up and across
        'torso': [(0, none), (.28, (-6, -34, 0)), (.42, (14, 34, 0)), (.55, (12, 38, 0)), (.9, none)], 'head': [(0, none), (.28, (4, 24, 0)), (.42, (-8, -26, 0)), (.9, none)],
        'arm_l': [(0, (-10, 0, -9)), (.28, (24, 0, -58)), (.42, (-84, 20, -20)), (.55, (-92, 30, -14)), (.9, (-10, 0, -9))], 'fore_l': [(0, (-16, 0, 0)), (.28, (-34, 0, 0)), (.42, (-6, 0, 0)), (.9, (-16, 0, 0))],
        'leg_r': [(0, none), (.42, (14, 0, 0)), (.9, none)], 'leg_l': [(0, none), (.42, (-18, 0, 0)), (.9, none)]})
    # the rod goes back over the shoulder, and the string begins to turn: one sees what is coming, and it rattles
    turns = [(.35 + k * .1, (0, 0, 90 * k)) for k in range(10)]
    act(r, 'seed.wind', 26, {'fore_l': ((-16, 0, 0), none)}, {
        'torso': [(0, none), (.4, (-20, 26, 0)), (1.3, (-26, 32, 0))], 'head': [(0, none), (.4, (12, -22, 0)), (1.3, (16, -28, 0))], 'arm_l': [(0, (-10, 0, -9)), (.4, (-66, 0, -22)), (1.3, (-72, 0, -18))],
        'arm_r': [(0, (-26, 0, 6)), (.4, (-150, 0, 26)), (1.3, (-166, 0, 24))], 'fore_r': [(0, (-42, 0, 0)), (.4, (-30, 0, 0)), (1.3, (-38, 0, 0))], 'hand_r': [(0, (6, 0, 0)), (.4, (60, 0, 0)), (1.3, (74, 0, 0))],
        'string': [(0, (44, 0, 0)), (.35, (0, 0, 0))] + turns[1:], 'bead_1': [(0, none), (.6, (16, 0, 0))], 'bead_2': [(0, none), (.6, (18, 0, 0))], 'bead_3': [(0, none), (.6, (20, 0, 0))],
        'leg_r': [(0, none), (.4, (20, 0, 0))], 'leg_l': [(0, none), (.4, (-20, 0, 0))]})
    act(r, 'seed.cast', 20, {}, {
        'torso': [(0, (-26, 32, 0)), (.2, (26, -30, 0)), (.4, (30, -34, 0)), (1, none)], 'head': [(0, (16, -28, 0)), (.2, (-18, 22, 0)), (.5, (-20, 26, 0)), (1, none)], 'arm_l': [(0, (-72, 0, -18)), (.2, (30, 0, -34)), (1, (-10, 0, -9))], 'fore_l': [(0, (-16, 0, 0))],
        'arm_r': [(0, (-166, 0, 24)), (.2, (-78, -20, 0)), (.4, (-66, -30, 0)), (1, (-26, 0, 6))], 'fore_r': [(0, (-38, 0, 0)), (.2, (-4, 0, 0)), (.5, (-8, 0, 0)), (1, (-42, 0, 0))], 'hand_r': [(0, (74, 0, 0)), (.2, (0, 0, 0)), (.5, (-6, 0, 0)), (1, (6, 0, 0))],
        'string': [(0, (0, 0, 810)), (.12, (60, 0, 810)), (.24, (-80, 0, 720)), (.5, (-20, 0, 720)), (.75, (58, 0, 720)), (1, (44, 0, 720))], 'bead_1': [(0, (16, 0, 0)), (.24, (-22, 0, 0)), (.6, (10, 0, 0)), (1, none)], 'bead_2': [(0, (18, 0, 0)), (.28, (-26, 0, 0)), (.65, (12, 0, 0)), (1, none)],
        'bead_3': [(0, (20, 0, 0)), (.32, (-28, 0, 0)), (.7, (14, 0, 0)), (1, none)], 'leg_r': [(0, (20, 0, 0)), (.2, (-26, 0, 0)), (1, none)], 'leg_l': [(0, (-20, 0, 0)), (.2, (22, 0, 0)), (1, none)]})
    # somebody has burst beside him, and it has gone through all that he has grown
    act(r, 'misc.cracked', 50, {}, {
        'root.pos': [(0, none), (.12, (0, 0, 2.4)), (.45, (0, -.8, 3)), (1.9, (0, -.8, 3)), (2.4, none)], 'torso': [(0, none), (.12, (-34, 0, -6)), (.45, (22, 0, 8)), (.65, (16, 0, 6)), (1.2, (20, 0, 8)), (1.9, (16, 0, 6)), (2.4, none)],
        'head': [(0, none), (.12, (-20, 0, 0)), (.5, (24, 0, 10)), (.9, (20, 0, -8)), (1.3, (24, 0, 10)), (1.9, (18, 0, 0)), (2.4, none)], 'hump.scale': [(0, whole), (.1, (1.05, 1.05, 1.05)), (.2, (.78, .7, .78)), (1.9, (.78, .7, .78)), (2.4, whole)],
        'arm_r': [(0, (-26, 0, 6)), (.15, (-60, 0, 70)), (.5, (-20, 0, 16)), (1.9, (-20, 0, 16)), (2.4, (-26, 0, 6))], 'fore_r': [(0, (-42, 0, 0))], 'hand_r': [(0, (6, 0, 0))], 'string': [(0, (44, 0, 0)), (.15, (-20, 0, 0)), (.5, (68, 0, 0)), (.9, (34, 0, 0)), (1.3, (52, 0, 0)), (2.4, (44, 0, 0))],
        'arm_l': [(0, (-10, 0, -9)), (.15, (-40, 0, -70)), (.5, (-26, 0, -4)), (1.9, (-26, 0, -4)), (2.4, (-10, 0, -9))], 'fore_l': [(0, (-16, 0, 0))], 'leg_r': [(0, none), (.15, (-16, 0, 0)), (.5, (-24, 0, 0)), (1.9, (-24, 0, 0)), (2.4, none)], 'leg_l': [(0, none), (.15, (10, 0, 0)), (.5, (22, 0, 0)), (1.9, (22, 0, 0)), (2.4, none)]})


# ---------------------------------------------------------------------------------------------------- what grows on people
# stage, where on the back (as on a player, 24 high, the back at z = 2), how thick, how long, which way, which color. The same table stands in CrustLayer.java, with the places on the texture that make() prints
CRUST = [
    (1, (2, 20, 2), 1, 3, (-60, 0, -10), 'm'), (1, (-1, 18.4, 2), 2, 3, (-74, 0, 12), 'w'),
    (2, (-2.8, 21.4, 1.8), 2, 5, (-46, 0, 18), 'm'), (2, (1.4, 16, 2), 2, 4, (-80, 0, -16), 'w'),
    (3, (3, 22.8, .8), 2, 6, (-24, 0, -26), 'w'), (3, (-2, 14.8, 2), 3, 5, (-72, 0, 14), 'm'),
    (4, (.2, 21.6, 1.8), 3, 9, (-42, 0, -6), 'm'), (4, (3.2, 18, 1.8), 3, 5, (-66, 0, -34), 'm'), (4, (-3.6, 23, 1), 2, 5, (-20, 0, 34), 'w'),
    (5, (-1.6, 22.6, 1.4), 4, 12, (-26, 0, 10), 'm'), (5, (2.2, 22.8, 1.6), 3, 10, (-34, 0, -16), 'w'), (5, (-3.4, 17, 1.8), 3, 7, (-70, 0, 34), 'w'), (5, (.6, 13.4, 1.8), 2, 6, (-86, 0, -4), 'm'),
]


def crust(name='crust', body=False):
    r = Rig(name, 64, seed=373)
    root = r.bone('root')
    if body:                                                                                # somebody to look at it on
        cloth = lambda *c: (lambda f: f.material(ramp(*c, n=5), grain=.6, fall=.8))
        for at, size, c in (((-4, 24, -4), (8, 8, 8), ('#6d5140', '#8a6a55')), ((-4, 12, -2), (8, 12, 4), ('#6a6258', '#857c70')), ((-8, 12, -2), (4, 12, 4), ('#5f584f', '#786f64')), ((4, 12, -2), (4, 12, 4), ('#5f584f', '#786f64')),
                            ((-4, 0, -2), (4, 12, 4), ('#4c4640', '#635b52')), ((0, 0, -2), (4, 12, 4), ('#4c4640', '#635b52'))):
            root.cube(at, size, cloth(*c))
    for stage in range(1, 6):
        bone = root.bone(f'stage_{stage}')
        for one, at, w, long_, rot, pal in CRUST:
            if one == stage:
                crystal(bone, at, w, long_, rot, MINT if pal == 'm' else WHITE, pal)
    if body:
        a = r.anim('misc.idle', 5, 'hold_on_last_frame')
        for stage in range(1, 6):
            a.scale(f'stage_{stage}', (0, whole if stage == 1 else gone), *([] if stage == 1 else [(stage - 1.2, gone), (stage - 1, (1.15, 1.15, 1.15)), (stage - .9, whole)]))
    return r


def edge():
    """What the one who wears it sees of it: a few points that reach over the shoulder into the lower corner. As big as it is on the screen, and it slides in as it grows."""
    size, rng = 64, np.random.default_rng(8)
    img = np.zeros((size, size, 4), np.uint8)
    for bx, by, angle, wide, long_, pal in ((30, 66, 24, 9, 30, WHITE), (4, 40, 62, 9, 28, WHITE), (20, 68, 36, 11, 46, MINT), (2, 54, 52, 13, 48, MINT), (4, 66, 44, 14, 38, WHITE), (42, 68, 12, 8, 20, MINT), (0, 28, 74, 7, 18, MINT)):
        ax, ay = math.sin(math.radians(angle)), -math.cos(math.radians(angle))
        for y in range(size):
            for x in range(size):
                dx, dy = x + .5 - bx, y + .5 - by
                along, across = dx * ax + dy * ay, dx * -ay + dy * ax
                half = wide / 2 * min(1, (long_ - along) / (wide * .8))
                if along < -4 or along > long_ or abs(across) > half:
                    continue
                v = len(pal) * .5 + (1.5 if across < -half * .25 else -1.3 if across > half * .35 else .2) + (along / long_ - .5) * 2 + rng.normal(0, .3)
                img[y, x] = (*pal[int(np.clip(round(v), 0, len(pal) - 1))][:3], 225)
    return Image.fromarray(img)


def pebble():
    """Sucked round. There are three flavors, and they are all mint."""
    rng, img = np.random.default_rng(5), np.zeros((16, 16, 4), np.uint8)
    pal = MINT[1:]
    for y in range(16):
        for x in range(16):
            dx, dy = (x - 7.5) / 5.6, (y - 8.5) / 4.6
            far = dx * dx + dy * dy
            if far < 1:
                v = 3.2 - (dx + dy * 1.4) * 2.0 - far * .7 + rng.normal(0, .3)
                img[y, x] = C(pal[int(np.clip(round(v), 0, len(pal) - 1))])
    for x, y in ((5, 6), (6, 6), (5, 7)):
        img[y, x] = C('#f2fcf8')
    for x, y in ((9, 10), (10, 9), (8, 11), (9, 8)):                                        # what is left of the edges
        img[y, x] = C(mix(img[y, x], WHITE[5], .5))
    return Image.fromarray(img)


def string():
    """A cotton string with the first sugar on it. Give it a week, and leave it alone."""
    rng, img = np.random.default_rng(6), np.zeros((16, 16, 4), np.uint8)
    for k in range(13):                                                                     # the stick it hangs from
        img[2 + (k > 8), 1 + k] = C(STICK[int(np.clip(3 - k * .1 + rng.normal(0, .5), 0, 4))])
        img[3 + (k > 8), 1 + k] = C(STICK[int(np.clip(1 + rng.normal(0, .5), 0, 4))])
    for y in range(4, 15):
        img[y, 7] = C(APRON[5 + y % 2])
    for x, y, pal in ((6, 6, WHITE), (8, 7, MINT), (6, 9, MINT), (8, 10, WHITE), (6, 12, WHITE), (8, 12, MINT), (7, 13, MINT), (7, 10, MINT), (6, 13, MINT), (8, 13, WHITE), (7, 14, WHITE), (7, 7, WHITE), (6, 10, WHITE), (8, 9, MINT)):
        img[y, x] = C(pal[int(np.clip(len(pal) - 3 + (1 if x == 6 else -1 if x == 8 else 0) + rng.normal(0, .5), 0, len(pal) - 1))])
    return Image.fromarray(img)


CREATURES = {
    'geyser_otter': dict(
        name='Geyser Otter', rig=geyser_otter,
        voice={'ambient': ('Geyser Otter chirps', loan('entity.fox.ambient', .5, 1.8), loan('entity.dolphin.ambient', .35, 1.7)), 'hurt': ('Geyser Otter hurts', loan('entity.fox.hurt', .8, 1.5)), 'death': ('Geyser Otter dies', loan('entity.fox.death', .8, 1.4))},
        sounds={'sniff': ('Something sniffs at a hole', loan('entity.fox.sniff', 1, 1.3)), 'tap': ('Two pebbles click', loan('block.amethyst_cluster.hit', .6, 1.7), loan('block.stone.hit', .7, 1.8)), 'whee': ('Geyser Otter is on its way up', loan('entity.dolphin.play', .8, 1.6)),
                'splash': ('Something falls into the water', loan('entity.dolphin.splash', .9, 1.2)), 'thump': ('Something falls into the snow', loan('block.snow.fall', 1, .7), loan('block.powder_snow.fall', 1, .8)), 'shake': ('Geyser Otter shakes itself', loan('entity.wolf.shake', .7, 1.4))},
        loot=[drop('minecraft:cod', 0, 1), drop('minecraft:leather', 0, 1), drop('polished_pebble', 1, 1, chance=.08)],
        egg=('#846955', [('#6e5545', 7), ('#997d67', 4)], ([
            '................', '................', '................', '................', '................', '.....k....k.....', '....cccnnccc....', '....ccccccccc...', '.....cccccc.....', '................',
            '......mmm.......', '.....mwwmm......', '.....mwmmm......', '......mmm.......', '................', '................'], dict(k='#241b18', c=CREAM[4], n='#3b2b29', m=MINT[3], w=MINT[7])))),
    'encruster': dict(
        name='The Encruster', rig=encruster,
        voice={'ambient': ('The Encruster crackles', loan('block.amethyst_block.hit', .7, .6), loan('block.amethyst_cluster.step', .9, .6)), 'hurt': ('The Encruster chips', loan('block.amethyst_cluster.break', .8, .7), loan('block.glass.hit', .9, .7)),
               'death': ('The Encruster falls to pieces', loan('block.amethyst_block.break', 1, .6), loan('block.amethyst_cluster.break', 1, .5))},
        sounds={'wind': ('A string of sugar whirls', loan('entity.breeze.whirl', .5, 1.3), loan('item.trident.riptide_1', .25, 1.7)), 'cast': ('Sugar seeds fly', loan('entity.breeze.shoot', .6, 1.5), loan('block.amethyst_cluster.break', .8, 1.5)),
                'grow': ('Rock candy grows', loan('block.amethyst_cluster.place', 1, 1.2), loan('block.large_amethyst_bud.place', 1, 1.1)), 'crackle': ('Rock candy crackles', loan('block.amethyst_block.resonate', .7, 1.6), loan('entity.turtle.egg_crack', 1, 1.3)),
                'burst': ('Rock candy bursts', loan('block.amethyst_block.break', 1, .8), loan('block.glass.break', .9, .8)), 'off': ('Rock candy comes off', loan('block.amethyst_cluster.break', .8, 1.3)), 'melt': ('Sugar dissolves', loan('block.fire.extinguish', .3, 1.5), loan('block.bubble_column.bubble_pop', 1, .9)),
                'step': ('Crystals scrape', loan('block.amethyst_cluster.step', .5, .8))},
        loot=[drop('peppermint_crystals', 0, 2), drop('minecraft:sugar', 0, 2), drop('seed_string', 1, 1, chance=.08)],
        spawns=(55, 1, 1), fear=8, tags=['minecraft:undead', 'frostbound:frost_legion'],
        egg=('#8fb3a6', [('#7fa396', 7), ('#a9c8bd', 4)], ([
            '................', '..........m.....', '..........mm....', '.....w....mw....', '.....ww..mmw....', '....mww..mww.m..', '....mmw..mw.mm..', '....mmwwmmwmmw..', '.....mmwmmwmw...', '......mmmwmw....',
            '......gmmww.....', '................', '................', '................', '................', '................'], dict(m=MINT[4], w=MINT[7], g=MINT[1])))),
}
ITEMS = {
    'polished_pebble': dict(name='Polished Pebble', picture=pebble, desc='Somebody has had it before you'),
    'seed_string': dict(name='Seed String', picture=string, desc='It has to hang very still'),
}
WORDS = {}
SEEN = dict(id='right_on_time', title='Right on Time', text='Watch a Geyser Otter ride an eruption up, and come down again', icon='polished_pebble')
TESTS = {'wild_geyser_ride': 1100, 'wild_geyser_ride_snow': 1100, 'wild_geyser_no_vent': 200, 'wild_geyser_no_way': 200, 'wild_geyser_hurt_lets_go': 900, 'wild_geyser_clock': 400, 'wild_geyser_cast_hits': 300, 'wild_geyser_cast_misses': 300,
         'wild_geyser_cast_behind': 300, 'wild_geyser_burst': 500, 'wild_geyser_burst_near': 500, 'wild_geyser_wash': 300, 'wild_geyser_warm': 300, 'wild_geyser_friend': 200, 'wild_geyser_falls_off': 500, 'wild_geyser_several': 300, 'wild_geyser_ends': 200}


def make():
    one = crust().bake()
    Image.fromarray(one.texture).save(f'{ASSETS}/textures/entity/player/crust.png')
    right = edge()
    os.makedirs(f'{ASSETS}/textures/gui/crust', exist_ok=True)
    right.save(f'{ASSETS}/textures/gui/crust/left.png')
    right.transpose(Image.Transpose.FLIP_LEFT_RIGHT).save(f'{ASSETS}/textures/gui/crust/right.png')
    if '--crust' in sys.argv:                                                               # the numbers for CrustLayer.java
        for bone in one.bones[1:]:
            print(bone.name, [(c.size, c.uv) for c in bone.cubes], (one.tw, one.th))
    write(f'{DATA}/frostbound/recipe/mint_rock_candy_from_seed_string.json', {'type': 'minecraft:crafting_shapeless', 'category': 'building', 'ingredients': [FB + 'seed_string', *['minecraft:sugar'] * 8],
                                                                             'result': {'id': FB + 'mint_rock_candy', 'count': 4}})
