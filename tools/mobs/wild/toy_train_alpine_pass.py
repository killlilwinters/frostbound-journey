"""toy_train_alpine_pass: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py.

A big dog with a keg, which finds whoever is freezing, and what they have lost. And the man at the points, who has been waiting for the 11:53 since eight minutes to twelve. It comes. But only for him, and only when he
calls it, and nobody has ever seen who drives it."""
import math

from wildkit import *

LAND = 'toy_train_alpine_pass'
HOLD = 'hold_on_last_frame'
NONE, WHOLE = (0, 0, 0), (1, 1, 1)


def always(a, bone, size):
    """The same size from beginning to end."""
    return a.scale(bone, (0, size), (a.length, size))


def poses(a, keys, but=()):
    """Whole poses at their times: (time, {bone: (rx, ry, rz[, x, y, z])}). What a pose does not name stands as in the model."""
    names = {b for _, p in keys for b in p}
    for b in names:
        rows = [(t, tuple(p.get(b, ())) + (0,) * (6 - len(p.get(b, ())))) for t, p in keys]
        if b in but:
            continue
        a.rot(b, *[(t, v[:3]) for t, v in rows])
        if any(any(v[3:]) for _, v in rows):
            a.pos(b, *[(t, v[3:]) for t, v in rows])
    return a


# ----------------------------------------------------------------------------------------------------------- keg dog
WHITE = ramp('#b9aea3', '#d6ccc1', '#e9e2d8', '#f6f1ea', n=7)
RUST = ramp('#6e3f22', '#8f5630', '#ab6d40', '#c18957', n=7)
MASK = ramp('#2c2019', '#443127', '#5b4334', n=5)
OAK = ramp('#5d3f23', '#7d5832', '#987045', '#ad8659', n=6)
BRASS = ramp('#7a5a28', '#a9803b', '#caa052', '#e2c27b', n=6)
IRON = ramp('#22252b', '#363b43', '#4e555f', '#69717c', n=6)
STRAP = ramp('#4a231d', '#6b332a', '#854439', n=5)


def coat(f, patch=0.0, seed=3, top=True):
    """White, long and thick; and over it a rust-brown blanket which is nowhere straight."""
    f.material(WHITE, grain=.75, fall=1.0, streak=.45)
    f.bottom[:] = [[mix(f.pick(WHITE[1:4]), WHITE[0], .3) for _ in range(f.w)] for _ in range(f.d)]
    if patch <= 0:
        return
    if top:
        lie = riglib._smooth(f.rng, f.d, f.w, seed)
        for y in range(f.d):
            for x in range(f.w):
                how = min(1, max(0, (patch + .25 + lie[y, x] * .4) * 1.6 - .5))
                f.top[y, x] = mix(f.top[y, x], f.pick(RUST[2:6]), how)
    for name in ('right', 'left', 'front', 'back'):
        side = getattr(f, name)
        lie = riglib._smooth(f.rng, *side.shape[:2], seed)
        for y in range(side.shape[0]):
            for x in range(side.shape[1]):
                how = min(1, max(0, (patch - y / f.h + lie[y, x] * .3) * 2.6))
                if how > .04:
                    side[y, x] = mix(side[y, x], f.pick(RUST[1:6]), how)


def keg_dog():
    r = Rig('keg_dog', 128, seed=1521, visible=(4, 3))
    root = r.bone('root')
    body = root.bone('body', (0, 12, 0))
    body.cube((-6, 8, -10), (12, 12, 11), lambda f: coat(f, .34, 4))
    body.cube((-5, 8.6, .4), (10, 11, 11), lambda f: coat(f, .62, 4))
    tail = body.bone('tail', (0, 18, 10.6), (52, 0, 0))
    tail.cube((-1.5, 8.6, 10), (3, 10, 3), lambda f: coat(f, .5, 3))
    tail.bone('tail_tip', (0, 9.4, 11.5), (38, 0, 0)).cube((-1.5, 4.4, 10.4), (3, 6, 3), lambda f: coat(f, 0), inflate=-.17)

    neck = body.bone('neck', (0, 16, -8))
    neck.cube((-4, 11.4, -14), (8, 9, 7), lambda f: coat(f, .22, 3), rot=(-14, 0, 0), pivot=(0, 16, -8))

    # what it is known for. The strap goes all the way round, and the keg hangs on it by an iron
    band = neck.bone('band', (0, 15, -12), (-14, 0, 0))
    band.cube((-4.5, 11.2, -13), (9, 9, 2), lambda f: f.material(STRAP, grain=.6, fall=.4), inflate=.12)
    keg = band.bone('keg', (0, 11.6, -13.4), (14, 0, 0))
    keg.cube((-1, 10.4, -14.4), (2, 2, 2), lambda f: f.material(BRASS[1:5], grain=.5), inflate=.05)

    def staves(f):
        f.material(OAK, grain=.6, fall=.5)
        for name in ('front', 'back', 'top', 'bottom'):
            a = getattr(f, name)
            for y in range(1, a.shape[0], 2):
                a[y] = [mix(p, OAK[0], .4) for p in a[y]]
        for name in ('left', 'right'):                                                    # the heads of it, set in a little
            a = getattr(f, name)
            a[1:-1, 1:-1] = [[mix(f.pick(OAK[1:4]), OAK[0], .3) for _ in range(a.shape[1] - 2)] for _ in range(a.shape[0] - 2)]
    keg.cube((-4, 5.4, -16.4), (8, 5, 5), staves, inflate=.06)
    keg.cube((-2.5, 5.4, -16.4), (5, 5, 5), staves, inflate=.35)                          # it has a belly
    for x in (-3.6, 2.6):
        keg.cube((x, 5.4, -16.4), (1, 5, 5), lambda f: f.material(IRON[2:5], grain=.5, fall=.4), inflate=.24, share='hoop')
    tap = keg.bone('tap', (0, 7, -16.6))
    tap.cube((-.5, 6.4, -17.8), (1, 1, 2), lambda f: f.material(BRASS[2:], grain=.4))

    head = neck.bone('head', (0, 19, -13))

    def face(f):
        """Dark round the eyes and at the ears; down the middle it is white."""
        coat(f, 0)
        for name in ('right', 'left'):
            side = getattr(f, name)
            for y in range(side.shape[0]):
                for x in range(side.shape[1]):
                    how = min(1, max(0, 1.25 - y / 6.5))
                    side[y, x] = mix(side[y, x], f.pick(RUST[1:5]), how)
        for y in range(f.h):
            for x in range(f.w):
                off = abs(x - (f.w - 1) / 2)
                if off > 1.3 and y < 6:
                    f.front[y, x] = f.pick(RUST[2:6]) if y < 1 or y > 4 else mix(f.pick(RUST[1:4]), MASK[4], .35 if off > 1.8 else 0)
        for y in range(f.d):
            for x in range(f.w):
                if abs(x - (f.w - 1) / 2) > 1.2 or y < 2:
                    f.top[y, x] = f.pick(RUST[2:6])
        for x, out in ((2, 1), (7, 8)):                                                  # kind eyes: they sink a little at the outside
            f.front[2, x] = C('#17100c')
            f.front[2, out] = mix(WHITE[3], RUST[3], .25)
            f.front[3, out] = mix(MASK[4], '#b8806a', .6)
            f.front[1, x] = f.front[1, out] = C(RUST[5])
    head.cube((-5, 15, -19), (10, 9, 8), face)

    def muzzle(f):
        f.material(WHITE[2:], grain=.5, fall=.9, streak=.2)
        for y in range(f.h):                                                             # deeper at the corners, as with all big dogs; no line, or it would have a mustache
            for x in (0, f.w - 1):
                f.front[y, x] = mix(f.front[y, x], WHITE[0], .25)
        f.front[-1] = [mix(p, WHITE[0], .5) for p in f.front[-1]]
        f.top[0] = [mix(p, RUST[4], .3) for p in f.top[0]]
    head.cube((-3, 15.4, -23), (6, 5, 4), muzzle)
    head.cube((-1.5, 18.6, -23.6), (3, 2, 2), lambda f: (f.material(ramp('#191413', '#2c2422', '#40352f', n=4), grain=.4, fall=.4)))
    jaw = head.bone('jaw', (0, 15.8, -19))
    jaw.cube((-2.5, 14.2, -22.4), (5, 2, 4), lambda f: f.material(WHITE[:4], grain=.5, fall=.5))
    jaw.bone('tongue', (0, 15.6, -21), (8, 0, 0)).cube((-1.5, 15.7, -23.6), (3, 1, 4), lambda f: f.material(ramp('#a2525a', '#c06d73', '#d08a8b', n=4), grain=.4), inflate=-.12)
    head.bone('hand_item_r', (0, 15.4, -22.4))
    head.bone('hand_item_l', (0, 15.4, -22.4))                                             # stays empty, but whoever draws held things asks for it
    for side, sx in (('r', -1), ('l', 1)):
        def ear(f):
            f.material(RUST[:4], grain=.7, fall=1.0, streak=.4)
            f.rows(5, 7, MASK[2:])
        head.bone(f'ear_{side}', (sx * 5, 23, -15), (0, 0, sx * 9)).cube((sx * 5.6 - 1, 16.2, -17), (2, 7, 5), ear, mirror=sx > 0, share='ear')

        def paw(f):
            coat(f, 0)
            for x in range(1, f.w, 2):
                f.front[-1, x] = mix(f.front[-1, x], MASK[4], .35)
        root.bone(f'leg_f{side}', (sx * 3.6, 10, -7)).cube((sx * 3.6 - 2.5, 0, -9.5), (5, 10, 5), paw, mirror=sx > 0, share='fore', inflate=.05)
        hind = root.bone(f'leg_h{side}', (sx * 3.2, 11, 8))
        hind.cube((sx * 3.2 - 2, 0, 6.4), (4, 11, 5), lambda f: coat(f, .3, 3), mirror=sx > 0, share='hind', inflate=.05)
    moves_of_the_dog(r)
    return r


LIES = {'body': (0, 0, 0, 0, -7.6, 0), 'leg_fr': (-88, 7, 0, 0, -7.6, -1), 'leg_fl': (-88, -7, 0, 0, -7.6, -1), 'leg_hr': (-84, 24, 0, -1.6, -8.2, 1), 'leg_hl': (-84, -24, 0, 1.6, -8.2, 1), 'neck': (0, 0, 0), 'head': (0, 0, 0), 'keg': (0, 0, 0, 0, 2.7, -.6), 'tail': (-20, 24, 0)}
SITS = {'body': (-34, 0, 0, 0, -2.4, 2), 'leg_fr': (-3, 0, 0, 0, 0, 1), 'leg_fl': (-3, 0, 0, 0, 0, 1), 'leg_hr': (-78, 15, 0, 0, -8.4, -1), 'leg_hl': (-78, -15, 0, 0, -8.4, -1), 'neck': (24, 0, 0), 'head': (8, 0, 0), 'tail': (30, 0, 0)}


def moves_of_the_dog(r):
    def act(name, long, loop=HOLD, tongue=False):
        a = r.anim(name, long, loop)
        if tongue is not None: always(a, 'tongue', WHOLE if tongue else NONE)
        return a

    def half(pose, t):
        return {b: tuple(v * t for v in p) for b, p in pose.items()}

    a = act('misc.idle', 3.0, True, True)                                                 # it pants a little; it is never cold
    a.wave('body', (.5, 0, 0), cycles=2).wave('jaw', (3, 0, 0), base=(9, 0, 0), cycles=6, steps=4).wave('tongue', (3, 0, 0), cycles=6, steps=4).wave('tail', (0, 16, 0), cycles=3, steps=6).wave('head', (1.2, 0, 1), phase=.2)
    a.wave('keg', (2, 0, 0), phase=.3)

    # the nose goes over the snow, and stays at one place
    a = act('misc.sniff', 1.6)
    down = {'neck': (46, 0, 0), 'head': (16, 0, 0), 'body': (7, 0, 0)}
    poses(a, [(0, down), (.35, {**down, 'head': (21, 0, 0)}), (.55, {**down, 'head': (22, -16, 0)}), (.75, {**down, 'head': (16, 12, 0)}), (.95, {**down, 'head': (24, 0, 0)}), (1.1, {**down, 'head': (18, 0, 0)}), (1.25, {**down, 'head': (24, 0, 0)}), (1.6, down)])
    a.rot('keg', (0, (-38, 0, 0)), (1.6, (-38, 0, 0)))

    # after a scent: the nose close over the snow, now on this side of it and now on that
    a = act('misc.track', 1.6, True)
    a.wave('neck', (1.5, 7, 0), base=(46, 0, 0)).wave('head', (0, 11, 0), base=(16, 0, 0), phase=-.12, steps=12).wave('body', (0, 0, 0), base=(7, 0, 0), steps=2)
    a.wave('jaw', (1.5, 0, 0), base=(1.5, 0, 0), cycles=5, steps=4).wave('tail', (0, 17, 0), base=(24, 0, 0), cycles=3, steps=6).wave('keg', (2, 0, 0), base=(-38, 0, 0), steps=6)
    # it has lost it. One paw up, and what does the wind say?
    a = act('misc.wind', 2.0)
    high = {'body': (-3, 0, 0), 'neck': (-20, 0, 0), 'head': (-12, 0, 0), 'leg_fr': (-52, 0, 0, 0, 1.6, 1.4), 'tail': (30, 0, 0)}
    side = lambda y, up: {**high, 'neck': (-20, y * .4, 0), 'head': (-12 - up, y, 0)}
    poses(a, [(0, {**down, 'tail': (24, 0, 0)}), (.42, high), (.6, side(20, 4)), (.68, side(24, 0)), (.76, side(25, 5)), (.84, side(24, 0)), (1.0, side(10, 0)), (1.2, side(-24, 4)), (1.28, side(-26, 0)), (1.36, side(-26, 5)), (1.44, side(-24, 0)),
              (1.6, {**high, 'head': (4, -12, 0), 'leg_fr': (-20, 0, 0, 0, .6, .4)}), (2.0, {**down, 'tail': (24, 0, 0)})])
    a.rot('keg', (0, (-38, 0, 0)), (.42, (30, 0, 0)), (.6, (24, 0, 0)), (1.5, (26, 0, 0)), (2.0, (-38, 0, 0)))
    for ear, sx in (('ear_r', 1), ('ear_l', -1)): a.rot(ear, (0, NONE), (.4, (0, 0, 16 * sx)), (1.5, (0, 0, 13 * sx)), (2.0, NONE))
    # what it has it has, and everybody may see it
    a = act('misc.carry', 2.0, True)
    a.wave('neck', (1.2, 0, 0), base=(-9, 0, 0)).wave('head', (0, 0, 2), base=(-3, 0, 0)).wave('jaw', (0, 0, 0), base=(7, 0, 0), steps=2).wave('tail', (0, 26, 0), base=(20, 0, 0), cycles=5, steps=6)

    # with everything it has got, three times, and each time faster
    a = act('misc.dig', 3.0)
    keys, t, k = [], 0, 0
    low = {'body': (13, 0, 0, 0, -1.2, 0), 'neck': (30, 0, 0), 'head': (8, 0, 0), 'leg_hr': (4, 5, 0), 'leg_hl': (4, -5, 0), 'tail': (22, 0, 0)}
    for begin, end, each in ((0, .8, .2), (1.0, 1.8, .16), (2.0, 2.75, .125)):
        t = begin
        while t < end:
            s = 1 if k % 2 else -1
            keys.append((round(t, 3), {**low, 'leg_fr': (-46 * s - 14, 0, 0, 0, 1.4 * max(0, s), 0), 'leg_fl': (46 * s - 14, 0, 0, 0, 1.4 * max(0, -s), 0), 'body': (13, 0, 3 * s, 0, -1.2, 0), 'tail': (22, 14 * s, 0)}))
            t += each
            k += 1
        keys.append((round(end + .02, 3), {**low, 'neck': (38, 0, 0), 'head': (18, 9 if begin else -9, 0)}))
    keys.append((3.0, {**low, 'neck': (44, 0, 0), 'head': (18, 0, 0)}))
    keys[0] = (0, {**down})
    poses(a, keys)
    a.rot('keg', (0, (-38, 0, 0)), (.2, (-28, 0, 0)), (3, (-36, 0, 0)))

    # in with the whole head. It has got something. It has not got it. Now it has got it
    a = act('misc.find', 2.0)
    into = {'body': (24, 0, 0, 0, -2, 0), 'neck': (56, 0, 0), 'head': (12, 0, 0), 'leg_fr': (-30, 0, 0, 0, 0, 0), 'leg_fl': (-30, 0, 0, 0, 0, 0), 'leg_hr': (3, 5, 0), 'leg_hl': (3, -5, 0), 'tail': (14, 0, 0)}
    pull = {**into, 'body': (15, 0, 0, 0, -2.6, 2.6), 'neck': (48, 0, 0), 'leg_fr': (-44, 0, 0, 0, 0, 1), 'leg_fl': (-44, 0, 0, 0, 0, 1), 'leg_hr': (-13, 5, 0, 0, -1, 1), 'leg_hl': (-13, -5, 0, 0, -1, 1)}
    poses(a, [(0, {**low, 'neck': (44, 0, 0), 'head': (18, 0, 0)}), (.25, into), (.5, {**into, 'tail': (14, 22, 0)}), (.65, {**into, 'tail': (14, -22, 0)}), (.85, pull), (1.0, into), (1.2, {**pull, 'head': (12, 0, 9)}), (1.3, {**pull, 'head': (12, 0, -9)}),
              (1.5, {'body': (-9, 0, 0, 0, 0, 0), 'neck': (-16, 0, 0), 'head': (-12, 0, 0), 'leg_fr': (8, 0, 0), 'leg_fl': (8, 0, 0)}), (1.75, {'neck': (4, 0, 0), 'head': (0, 0, 0)}), (2.0, {'head': (0, 0, 5)})])
    a.rot('keg', (0, (-36, 0, 0)), (.25, (-50, 0, 0)), (1.3, (-50, 0, 0)), (1.5, (24, 0, 0)), (1.7, (-9, 0, 0)), (2.0, NONE)).rot('jaw', (0, NONE), (1.2, NONE), (1.35, (7, 0, 0)), (2.0, (7, 0, 0)))

    a = act('misc.sneeze', 1.4)
    poses(a, [(0, {'head': (0, 0, 5)}), (.3, {'neck': (-10, 0, 0), 'head': (-14, 0, 0)}), (.5, {'neck': (-15, 0, 0), 'head': (-24, 0, 0)}), (.58, {'neck': (26, 0, 0), 'head': (20, 0, 0), 'body': (4, 0, 0)}), (.75, {'neck': (4, 0, 0), 'head': (4, 0, 0)}),
              *[(.85 + .07 * k, {'head': (0, 0, 15 if k % 2 else -15)}) for k in range(5)], (1.4, {})])
    a.rot('ear_r', (0, NONE), (.5, (0, 0, 0)), (.6, (0, 0, 42)), *[(.87 + .07 * k, (0, 0, 40 if k % 2 else 4)) for k in range(5)], (1.4, NONE))
    a.rot('ear_l', (0, NONE), (.5, (0, 0, 0)), (.6, (0, 0, -42)), *[(.87 + .07 * k, (0, 0, -4 if k % 2 else -40)) for k in range(5)], (1.4, NONE))

    a.rot('jaw', (0, (7, 0, 0)), (1.4, (7, 0, 0)))

    # down with it, and a step back, and it sits
    a = act('misc.put', 1.2, tongue=None)
    a.scale('tongue', (0, NONE), (.8, NONE), (1.15, WHOLE), (1.2, WHOLE)).rot('jaw', (0, (7, 0, 0)), (.35, (7, 0, 0)), (.45, (14, 0, 0)), (.7, NONE), (1.2, (10, 0, 0)))
    poses(a, [(0, {}), (.35, {'body': (9, 0, 0), 'neck': (48, 0, 0), 'head': (10, 0, 0)}), (.6, {'body': (9, 0, 0), 'neck': (48, 0, 0), 'head': (10, 0, 0)}), (.95, {**half(SITS, .6), 'leg_hr': (-44, 9, 0, 0, -2.6, 0), 'leg_hl': (-44, -9, 0, 0, -2.6, 0)}), (1.2, SITS)])
    a = act('misc.proud', 2.0, True, True)
    poses(a, [(0, SITS), (.7, {**SITS, 'head': (8, 0, 11)}), (1.2, {**SITS, 'head': (8, 0, 11)}), (1.7, {**SITS, 'head': (8, 0, 0)}), (2.0, SITS)], but=('tail',))
    a.wave('tail', (0, 34, 0), base=(30, 0, 0), cycles=5, steps=4).wave('jaw', (3, 0, 0), base=(10, 0, 0), cycles=4, steps=4)
    a = act('misc.rise', .7, tongue=True)
    poses(a, [(0, SITS), (.3, {**half(SITS, .45), 'body': (-6, 0, 0, 0, -1.6, -.6), 'leg_fr': (10, 0, 0), 'leg_fl': (10, 0, 0), 'head': (12, 0, 0)}), (.52, {'body': (2, 0, 0, 0, .5, 0), 'tail': (8, 12, 0)}), (.7, {})])
    a.rot('jaw', (0, (10, 0, 0)), (.7, (9, 0, 0)))

    # close beside somebody, and all of it
    a = act('misc.lie', 1.2)
    poses(a, [(0, {}), (.35, {'body': (9, 0, 0, 0, -4, 0), 'leg_fr': (-66, 3, 0, 0, -5, -1), 'leg_fl': (-66, -3, 0, 0, -5, -1), 'leg_hr': (-58, 12, 0, 0, -1, 0), 'leg_hl': (-58, -12, 0, 0, -1, 0), 'neck': (-6, 0, 0)}), (.75, LIES), (.85, {**LIES, 'body': (0, 0, 0, 0, -8, 0)}), (1.2, {**LIES, 'head': (6, 26, 0), 'neck': (6, 0, 0)})])
    a.scale('body', (0, WHOLE), (.7, WHOLE), (.85, (1.04, .96, 1)), (1.0, WHOLE), (1.2, WHOLE))
    a = act('misc.warm', 3.0, True)                                                       # it breathes. It has put its head where one can get at it
    poses(a, [(0, {**LIES, 'head': (6, 26, 0)}), (3.0, {**LIES, 'head': (6, 26, 0)})], but=('tail', 'neck'))
    a.wave('neck', (1.2, 0, 0), base=(6, 0, 0)).wave('tail', (0, 12, 0), base=(-20, 24, 0), cycles=2, steps=6)
    a.scale('body', (0, WHOLE), (1.4, (1.025, 1.02, 1)), (3.0, WHOLE))
    # the chin goes up, and there it is
    a = act('misc.give', 2.0)
    up = {**LIES, 'neck': (-14, 0, 0), 'head': (-16, 26, 0)}
    poses(a, [(0, {**LIES, 'head': (6, 26, 0), 'neck': (6, 0, 0)}), (.45, up), (.7, {**up, 'head': (-20, 30, 6)}), (1.4, up), (2.0, {**LIES, 'head': (6, 26, 0), 'neck': (6, 0, 0)})], but=('keg',))
    a.pos('keg', (0, LIES['keg'][3:]), (2.0, LIES['keg'][3:]))
    a.rot('keg', (0, NONE), (.45, (26, 0, 0)), (.75, (32, 0, 0)), (1.4, (28, 0, 0)), (1.7, (-8, 0, 0)), (2.0, NONE)).rot('tap', (0, NONE), (.6, NONE), (.75, (0, 0, 90)), (1.3, (0, 0, 90)), (1.45, NONE), (2, NONE))
    a = act('misc.up', 1.0)
    poses(a, [(0, {**LIES, 'head': (6, 26, 0), 'neck': (6, 0, 0)}), (.35, {'body': (-10, 0, 0, 0, -4, 0), 'leg_fr': (-30, 0, 0, 0, -1, 0), 'leg_fl': (-30, 0, 0, 0, -1, 0), 'leg_hr': (-56, 14, 0, 0, -2, 0), 'leg_hl': (-56, -14, 0, 0, -2, 0)}), (.65, {}), *[(.68 + .05 * k, {'body': (0, 0, 5 if k % 2 else -5), 'head': (0, 0, -9 if k % 2 else 9)}) for k in range(5)], (1.0, {})])


# ------------------------------------------------------------------------------------------------------ the switchman
COAT = ramp('#1c2430', '#2a3543', '#3a4757', '#4a596a', n=7)
HOLLOW = ramp('#6d93a6', '#93b7c6', '#b9d5de', '#dcecef', n=6)
RIME = ['#c3cdd2', '#dbe3e5', '#eef2f2']
AMBER = '#ffc56b'
SIGNAL = ramp('#8a5320', '#b87a30', '#d59c48', '#e6b869', n=5)


def uniform_coat(f, rime=.45, deep=3):
    f.material(COAT[1:6], grain=.65, fall=1.0, streak=.35)
    f.frost(RIME, rime, depth=deep)


def the_switchman():
    r = Rig('the_switchman', 128, seed=1531, visible=(4, 3))
    root = r.bone('root')
    for side, sx in (('r', -1), ('l', 1)):
        def boot(f):
            f.material(COAT[:4], grain=.6, fall=.6, streak=.3)
            f.rows(7, 12, IRON[:3])
            f.rows(11, 12, RIME)
        root.bone(f'leg_{side}', (sx * 2.3, 12, 0)).cube((sx * 2.3 - 2, 0, -2), (4, 12, 4), boot, mirror=sx > 0, share='leg', inflate=-.05)
    torso = root.bone('torso', (0, 12, 0))

    def front(f):
        uniform_coat(f)
        for y in range(1, f.h, 3):                                                        # two rows of buttons. One is missing
            for x in (2, 6):
                if (y, x) != (7, 6):
                    f.front[y, x] = C(BRASS[4])
                    if y + 1 < f.h:
                        f.front[y + 1, x] = mix(f.front[y + 1, x], COAT[0], .6)
        f.front[2:, 4] = [mix(p, COAT[0], .5) for p in f.front[2:, 4]]
    torso.cube((-4.5, 12, -2.5), (9, 12, 5), front)
    torso.cube((-5, 21, -3), (10, 3, 6), lambda f: (f.material(COAT[2:], grain=.6, fall=.8), f.frost(RIME, .8, depth=2)), inflate=.1)        # the cape
    torso.cube((-3, 23.4, -2.6), (6, 2, 5), lambda f: f.material(COAT[:4], grain=.5))                                                   # his collar is up
    skirt = torso.bone('skirt', (0, 13, 0))

    def tails(f):
        uniform_coat(f, .1, 1)
        f.front[1:, 4:6] = [[mix(p, COAT[0], .75) for p in row] for row in f.front[1:, 4:6]]
        f.rows(f.h - 1, f.h, RIME)
        f.tatter(1)
        f.bottom[:] = 0
    skirt.cube((-5, 5, -3), (10, 8, 6), tails, inflate=.05)

    head = torso.bone('head', (0, 25, 0))

    def face(f):
        """There is a hat, and a collar, and between them there is ice. One sees a light in it, and it is not in front."""
        f.material(HOLLOW, grain=.6, fall=.5)
        for a in (f.front, f.left, f.right, f.back):
            for y in range(f.h):
                for x in range(a.shape[1]):
                    a[y, x] = mix(a[y, x], '#25404f', .62 if 1 < y < 6 and 0 < x < a.shape[1] - 1 else .2)
        f.stamp('front', 1, 2, ['.d..d.', 'dedded', '.d..d.'], {'d': '#16262f', 'e': '#bfe6ee'}, glow='e')
        for x, y in ((1, 6), (3, 5), (4, 6), (6, 6)):                                     # and cracks, and rime on the breath he no longer has
            f.front[y, x] = C(RIME[1])
    head.cube((-4, 24.8, -4), (8, 7, 8), face)
    head.cube((-4.5, 30, -4.5), (9, 3, 9), lambda f: (f.material(COAT[1:5], grain=.5, fall=.4), f.rows(2, 3, BRASS[1:4]), f.frost(RIME, .5, depth=1), f.stamp('front', 3, 0, ['bBb', '.b.'], {'b': BRASS[3], 'B': BRASS[5]})), inflate=.1)
    head.cube((-5, 32.6, -5), (10, 2, 10), lambda f: (f.material(COAT[1:6], grain=.5, fall=.4), f.frost(RIME, .9, depth=1)))
    head.cube((-4, 29.8, -7), (8, 1, 3), lambda f: f.material(IRON[:3], grain=.4), rot=(9, 0, 0), pivot=(0, 30, -4.5))

    for side, sx in (('r', -1), ('l', 1)):
        def sleeve(f):
            uniform_coat(f, .5, 2)
            f.rows(8, 9, BRASS[1:4])
            f.rows(9, 12, HOLLOW[1:4])
            f.bottom[:] = [[f.pick(HOLLOW[:3]) for _ in range(f.w)] for _ in range(f.d)]
        arm = torso.bone(f'arm_{side}', (sx * 6.4, 22.5, 0), (0, 0, -sx * 4))
        arm.cube((sx * 6.4 - 2, 12.4, -2), (4, 12, 4), sleeve, mirror=sx > 0, share='arm')
        if side == 'r':
            staff(arm.bone('stand', (-6.4, 13.6, 0), (-6, 0, 4)), (-6.4, 0, -3.2))
        else:
            lamp(arm.bone('lantern', (6.4, 13, 0), (0, 0, 4)), (6.4, 12.6, 0))
    moves_of_the_switchman(r)
    return r


def staff(at, foot):
    """What he had in his hand when it stopped: the lever of the points, with everything that belongs to it. Foot, rod, weight, and on top the target that says which way it is."""
    x, y, z = foot
    at.cube((x - .5, y + 1, z - .5), (1, 28, 1), lambda f: f.material(IRON[2:], grain=.5, fall=.3), inflate=.12)
    at.cube((x - 2, y, z - 2), (4, 2, 4), lambda f: f.material(IRON[:4], grain=.5, fall=.4))
    at.cube((x - 1.5, y + 7, z - 1.5), (3, 3, 3), lambda f: f.material(IRON[1:5], grain=.5, fall=.5))

    def disc(f):
        """Amber on the one side, on the other pale: nobody agrees any more which of them means what."""
        for a, pal in ((f.front, SIGNAL), (f.back, ramp('#a99f8e', '#c8bfae', '#dcd5c6', n=4))):
            for j in range(f.h):
                for i in range(f.w):
                    if math.hypot(i - 3.5, j - 3.5) < 4.1:
                        a[j, i] = f.pick(pal) if math.hypot(i - 3.5, j - 3.5) < 3.1 else C(IRON[3])
    target = at.bone('target', (x, y + 31, z))
    target.cube((x - 4, y + 27, z - .8), (8, 8, 0), disc)
    target.cube((x - .5, y + 28.4, z - .5), (1, 5, 1), lambda f: f.material(IRON[1:4], grain=.5), inflate=.05)


def lamp(at, top):
    x, y, z = top
    at.cube((x - .5, y - 3, z - .5), (1, 4, 1), lambda f: f.material(IRON[1:5], grain=.4), inflate=-.1)
    at.cube((x - 2, y - 4.6, z - 2), (4, 2, 4), lambda f: f.material(IRON[1:5], grain=.5, fall=.3))

    def glass(f):
        f.material(ramp('#b06a24', '#dc9238', '#f6b95a', '#ffd98f', n=5), grain=.6, fall=.3)
        for a in f.sides():
            a[:, 0] = a[:, -1] = C(IRON[2])
        for name in ('front', 'back', 'left', 'right'):
            getattr(f, 'lit' and name)
            f.lit[name][:, 1:-1] = True
    at.cube((x - 1.5, y - 8.4, z - 1.5), (3, 4, 3), glass)
    at.cube((x - 2, y - 9.6, z - 2), (4, 1, 4), lambda f: f.material(IRON[:4], grain=.5))


def moves_of_the_switchman(r):
    def act(name, long, loop=HOLD, stand=True):
        a = r.anim(name, long, loop)
        always(a, 'stand', WHOLE if stand else NONE)
        return a

    a = act('misc.idle', 4.0, True)
    a.wave('torso', (.8, 0, .4)).wave('head', (1, 4, 0), phase=.2).wave('lantern', (5, 0, 3), phase=.4).wave('arm_l', (1.5, 0, 0), phase=.3).wave('skirt', (1, 0, 0), phase=.5)
    a = act('attack.swing', 1.0)
    poses(a, [(0, {}), (.35, {'arm_r': (-150, 0, 24), 'torso': (-6, -20, 0), 'stand': (-30, 0, 0)}), (.5, {'arm_r': (-156, 0, 24), 'torso': (-7, -22, 0), 'stand': (-34, 0, 0)}), (.62, {'arm_r': (-52, -14, 0), 'torso': (14, 24, 0), 'stand': (36, 0, 0)}), (.75, {'arm_r': (-42, -14, 0), 'torso': (15, 26, 0), 'stand': (40, 0, 0)}), (1.0, {})])

    # up with it, and down into the ground. It stands there by itself: from then on it is not in his hand any more
    SHOWS = {'arm_l': (-84, 0, -8), 'lantern': (84, 0, 0)}
    a = r.anim('attack.plant', 1.6, HOLD)                                                   # like a spear: back with it, and it stands in the ground two paces off
    poses(a, [(0, {}), (.36, {'arm_r': (-138, 0, 10), 'torso': (-9, -24, 0), 'stand': (112, 0, 0), 'head': (0, 20, 0), 'leg_l': (-16, 0, 0), 'leg_r': (12, 0, 0)}), (.5, {'arm_r': (-144, 0, 10), 'torso': (-11, -27, 0), 'stand': (116, 0, 0), 'head': (0, 23, 0), 'leg_l': (-20, 0, 0), 'leg_r': (14, 0, 0)}),
              (.66, {'arm_r': (-62, -10, 0), 'torso': (14, 18, 0), 'stand': (40, 0, 0), 'head': (-6, -14, 0), 'leg_l': (-20, 0, 0), 'leg_r': (18, 0, 0)}), (.82, {'arm_r': (-40, -10, 0), 'torso': (18, 22, 0), 'head': (-8, -17, 0), 'leg_l': (-20, 0, 0), 'leg_r': (20, 0, 0)}), (1.02, {'arm_r': (-36, -8, 0), 'torso': (15, 18, 0), 'head': (-6, -14, 0), 'leg_l': (-14, 0, 0), 'leg_r': (12, 0, 0)}), (1.38, {**SHOWS, 'arm_r': (-4, 0, 0)}), (1.6, SHOWS)])
    a.scale('stand', (0, WHOLE), (.65, WHOLE), (.651, NONE), (1.6, NONE))
    # clear, clear, clear
    a = act('attack.signal', 1.4, True, False)
    a.wave('arm_l', (0, 34, 0), base=(-84, 0, -8), steps=8).wave('lantern', (0, 0, 20), base=(84, 0, 0)).wave('torso', (0, 7, 0)).wave('head', (0, -5, 0))
    a = act('attack.whistle', 1.0, HOLD, False)                                           # he has no lips. It whistles all the same
    poses(a, [(0, SHOWS), (.25, {**SHOWS, 'arm_r': (-118, 26, 0), 'head': (-10, 0, 0), 'torso': (-5, 0, 0)}), (.75, {**SHOWS, 'arm_r': (-118, 26, 0), 'head': (-14, 0, 0), 'torso': (-7, 0, 0)}), (1.0, SHOWS)])
    a = act('attack.wait', 2.0, True, False)
    poses(a, [(0, SHOWS), (2.0, SHOWS)], but=('lantern', 'torso'))
    a.wave('lantern', (3, 0, 4), base=(84, 0, 0)).wave('torso', (.8, 0, 0))
    a = act('misc.pull', 1.0, HOLD, False)
    poses(a, [(0, SHOWS), (.25, {'arm_r': (-78, -10, 0), 'torso': (6, 12, 0), 'stand': (60, 0, 0)}), (.4, {'arm_r': (-74, -10, 0), 'torso': (6, 12, 0), 'stand': (60, 0, 0)}), (.5, {'arm_r': (-52, 0, 0), 'torso': (-7, -8, 0), 'stand': (44, 0, 0)}), (.75, {'arm_r': (-14, 0, 0), 'torso': (2, 0, 0), 'stand': (12, 0, 0)}), (1.0, {})])
    a.scale('stand', (0, NONE), (.4, NONE), (.401, WHOLE), (1.0, WHOLE))

    # it was for him, then
    a = act('misc.struck', 3.4, HOLD, False)
    flat = {'root': (-88, 0, 0, 0, 2.6, 6), 'arm_r': (0, 0, 62), 'arm_l': (0, 0, -70), 'leg_r': (4, 0, 9), 'leg_l': (-5, 0, -12), 'head': (6, 18, 0)}
    poses(a, [(0, {}), (.12, {'root': (-20, 0, 8, 0, 5, 3), 'arm_r': (-60, 0, 50), 'arm_l': (-60, 0, -50), 'head': (-20, 0, 0)}), (.4, {**flat, 'root': (-88, 0, 0, 0, 7, 6)}), (.55, flat), (.66, {**flat, 'root': (-86, 0, 0, 0, 3.6, 6)}), (.78, flat), (2.2, flat), (2.35, {**flat, 'head': (-22, 0, 0)}), (2.5, flat),
              (2.95, {'root': (-34, 0, 0, 0, 1, 2), 'torso': (30, 0, 0), 'leg_r': (-22, 0, 0), 'leg_l': (-60, 0, 0), 'arm_r': (20, 0, 14)}), (3.4, {})])


def switch_lever():
    """The same thing, where he has planted it."""
    r = Rig('switch_lever', 64, seed=1532, visible=(4, 3))
    root = r.bone('root')
    staff(root.bone('stand', (0, 0, 0)), (0, 0, 0))
    root.cube((-4, 0, -2.5), (8, 1, 5), lambda f: f.material(HOLLOW[1:], grain=.6), inflate=.05)
    a = r.anim('misc.idle', 2.0, True)
    a.wave('stand', (0, 0, .5))
    a = r.anim('misc.thrown', .8, HOLD)                                                   # over, and the target shows its other face
    a.rot('stand', (0, NONE), (.12, (0, 0, -16)), (.3, (0, 0, 24)), (.42, (0, 0, 18)), (.55, (0, 0, 21)), (.8, (0, 0, 20))).rot('target', (0, NONE), (.1, NONE), (.4, (0, 200, 0)), (.55, (0, 172, 0)), (.8, (0, 180, 0)))
    return r


# ---------------------------------------------------------------------------------------------------------- the 11:53
FROST = ramp('#4f6f80', '#7397a7', '#9dbdc9', '#c6dce2', '#e9f2f3', n=9)


def pale(r):
    """What it was painted with one has to guess now. Only the lamps are still warm."""
    t = r.texture
    there = t[..., 3] > 0
    light = (t[..., :3].astype(float) * (.35, .45, .2)).sum(axis=2) / 255
    level = np.clip(light ** .7 * 8.4, 0, 8)
    low = np.floor(level).astype(int)
    pal = np.array([C(c)[:3] for c in FROST], float)
    high = np.minimum(low + 1, 8)
    part = (level - low)[..., None]
    out = pal[low] * (1 - part) + pal[high] * part
    lit = r.glow[..., 3] > 0
    t[there & ~lit, :3] = out[there & ~lit].astype(np.uint8)
    t[there & ~lit, 3] = 168
    return r


def pale_engine():
    import trains
    r = trains.locomotive()
    r.name = 'pale_engine'
    return r


def pale_wagon():
    import trains
    r = Rig('pale_wagon', 128, seed=1533, visible=(4, 3))
    root = r.bone('root')
    root.cube((-6, 4, -14), (12, 3, 28), lambda f: f.material(trains.DARK, grain=.4, fall=.3))
    root.cube((-1, 4, -17), (2, 2, 3), lambda f: f.plate(trains.BRASS))
    root.cube((-1, 4, 14), (2, 2, 3), lambda f: f.plate(trains.BRASS), share=None)

    def wall(f):
        f.material(trains.CAB, grain=.8, fall=.7)
        f.rows(0, 1, trains.CAB[1])
        f.rows(8, 9, trains.BRASS[1:4])
        for name in ('left', 'right'):                                                    # five windows. Nobody sits there
            for k in range(5):
                f.stamp(name, 1 + k * 5, 2, ['bbbb', 'bddb', 'bddb', 'bddb', 'bbbb'], {'b': trains.BRASS[3], 'd': '#0d0e12'})
        for name in ('front', 'back'):
            f.stamp(name, 5, 2, ['bbbb', 'bddb', 'bddb', 'bddb', 'bddb', 'bddb', 'bddb', 'bddb', 'bbbb'], {'b': trains.BRASS[2], 'd': trains.CAB[0]})
    root.cube((-7, 7, -13), (14, 11, 26), wall)
    root.cube((-7.6, 18, -14), (15, 1, 28), lambda f: f.material(trains.DARK, grain=.4, top=1), inflate=.1)
    root.cube((-5, 19, -13.4), (10, 1, 27), lambda f: f.material(trains.DARK, grain=.4, top=1), inflate=.1)
    for k, z in enumerate((-9, 9)):
        for side, sx in (('r', -1), ('l', 1)):
            r.bone(f'wheel_{side}{k}', 'root', (0, 3, z)).cube((sx * 6.35 - .5, 0, z - 3), (1, 6, 6), lambda f: trains.wheel_face(f, ('left', 'right')), mirror=sx > 0, share='wheel')
    a = r.anim('move.roll', 1.0, True)
    for b in list(r.by_name):
        if b.startswith('wheel'):
            a.rot(b, (0, NONE), (1, (360, 0, 0)))
    a = r.anim('misc.idle', 1.0, True)
    a.wave('root', (0, 0, .3))
    return r


THINGS = {'switch_lever': switch_lever, 'pale_engine': lambda: pale_engine(), 'pale_wagon': lambda: pale_wagon()}


def track_picture():
    """Two rails of ice on sleepers of rime. Left it goes straight on, right it goes round."""
    rng = np.random.default_rng(1534)
    a = np.zeros((16, 32, 4), np.uint8)

    def put(x, y, pal, alpha):
        a[y, x] = (*[int(v) for v in C(pal[int(rng.integers(0, len(pal)))])[:3]], alpha)
    for y in (1, 2, 5, 6, 9, 10, 13, 14):
        for x in range(1, 15):
            put(x, y, HOLLOW[2:5], 225)
    for y in range(16):
        for x in (2, 3, 12, 13):
            put(x, y, HOLLOW[:2] if x in (3, 13) else HOLLOW[1:3], 250)
    for y in range(16):                                                                   # from the edge below to the edge on the right: round the corner there
        for x in range(16):
            d, turn = math.hypot(15.5 - x, 15.5 - y), math.degrees(math.atan2(15.5 - y, 15.5 - x))
            if 1 < d < 15 and (turn % 22.5) < 9:
                put(16 + x, y, HOLLOW[2:5], 225)
            if 2 <= d < 4 or 12 <= d < 14:
                put(16 + x, y, HOLLOW[:3], 250)
    return Image.fromarray(a, 'RGBA')


BLANK = '................'
CREATURES = {
    'keg_dog': dict(
        name='Keg Dog', rig=keg_dog,
        voice={'ambient': ('Keg Dog pants', loan('entity.wolf.pant', .8, .7)), 'hurt': ('Keg Dog yelps', loan('entity.wolf.hurt', .8, .65)), 'death': ('Keg Dog dies', loan('entity.wolf.death', .8, .65))},
        sounds={'bark': ('Keg Dog has found somebody', loan('entity.wolf.ambient', 1.2, .6)), 'sniff': ('Keg Dog sniffs', loan('entity.fox.sniff', 1, .7)), 'dig': ('Keg Dog digs', loan('block.snow.break', .9, .8)),
                'find': ('Keg Dog has got something', loan('block.snow.break', 1, .5), loan('entity.wolf.growl', .5, .8)), 'sneeze': ('Keg Dog sneezes', loan('entity.panda.sneeze', 1, .7)),
                'lie': ('Keg Dog lies down beside somebody', loan('block.wool.fall', 1, .5)), 'pour': ('A keg is tapped', loan('item.bottle.fill', .9, .7)), 'proud': ('A tail beats on the snow', loan('block.snow.step', .8, .7))},
        loot=[drop('minecraft:leather', 0, 2), drop('hot_cocoa_mug', 1, 1, chance=.2)],
        egg=('#efe8de', [('#ab6d40', 6), ('#ffffff', 5)], ([
            BLANK, '....rrwwrr......', '...rrrwwrrr.....', '..rrrrwwrrrr....', '..rrkrwwrkrr....', '..rr.wwww.rr....', '..rr.wnnw.rr....', '..m..wnnw..m....', '.....wwww.......', '....ssssss......', '....boobbo......', '....boobbo......', '....boobbo......', BLANK, BLANK, BLANK],
            dict(r='#9c6137', w='#f6f1ea', k='#17100c', n='#2c2422', m='#443127', s='#6b332a', b='#987045', o='#caa052')))),
    'the_switchman': dict(
        name='The Switchman', rig=the_switchman,
        voice={'ambient': ('The Switchman listens for a train', loan('entity.stray.ambient', .6, .5), loan('block.lantern.hit', .5, .7)), 'hurt': ('The Switchman cracks', loan('block.glass.hit', .9, .7), loan('entity.stray.hurt', .5, .6)),
               'death': ('The Switchman goes off duty', loan('entity.stray.death', .7, .5), loan('block.lantern.break', .9, .7))},
        sounds={'swing': ('A lever is swung', loan('entity.player.attack.sweep', .8, .6)), 'plant': ('A lever is planted', loan('block.anvil.land', .5, .6), loan('block.glass.place', .9, .6)),
                'rails': ('Rails freeze over the ground', loan('block.glass.place', .7, 1.3), loan('entity.player.hurt_freeze', .4, 1.4)), 'stuck': ('Somebody freezes to the rails', loan('entity.player.hurt_freeze', .7, .7)),
                'whistle': ('A whistle blows', loan('item.goat_horn.sound.0', .5, 1.9)), 'train': ('The 11:53', loan('entity.minecart.riding', .9, .7), loan('block.campfire.crackle', .9, .5)),
                'horn': ('Something is coming on the rails', loan('entity.breeze.idle_ground', 1.2, .5), loan('item.goat_horn.sound.2', .8, 1.3)), 'thrown': ('The points are set', loan('block.iron_trapdoor.open', 1, .6), loan('block.anvil.place', .3, 1.4)),
                'hit': ('The 11:53 stops for nobody', loan('entity.iron_golem.damage', 1, .6), loan('block.glass.break', .8, .6)), 'gone': ('Rails melt away', loan('block.glass.break', .4, 1.5)), 'step': ('Heavy boots', loan('block.snow.step', .8, .6)), 'lantern': ('A lantern is swung', loan('block.lantern.hit', .8, .7))},
        loot=[drop('minecraft:iron_nugget', 1, 4), drop('minecraft:rail', 0, 3)],
        egg=('#2a3543', [('#4a596a', 6), ('#dbe3e5', 5)], ([
            '...uuuuuuu......', '..uuuuuuuuu.....', '...bbbBbbb......', '...ihhhhhi..rr..', '...ieiiiei..rr..', '...iiiiiii...p..', '....uuuuu....p..', '..uuububuuu..p..', '..u.ububu.u.pp..', '..u.uuuuu.uup...', '..a.ububu....p..', '.aAa.uuuuu...p..', '.aAa.uu.uu...p..', '..a..uu.uu..ppp.', BLANK, BLANK],
            dict(u='#3a4757', b='#caa052', B='#ffe3a0', i='#93b7c6', h='#25404f', e='#dff6fa', r='#d59c48', p='#69717c', a='#b06a24', A='#ffd98f'))),
        spawns=(100, 1, 1), fear=12),
}


def named(pool, key, lines=0):
    """A thing that has belonged to somebody has a name, and sometimes a line."""
    first = pool['entries'][0]
    name = {'type': 'minecraft:set_name', 'name': {'translate': 'item.frostbound.' + key}, 'target': 'item_name'}
    lore = {'type': 'minecraft:set_lore', 'lore': [{'translate': f'item.frostbound.{key}.{k + 1}', 'color': 'gray', 'italic': True} for k in range(lines)], 'mode': 'replace_all'}
    pool['entries'] = [{**first, 'modifier': [name, lore] if lines else [name]}]
    return pool


CREATURES['the_switchman']['loot'].append(named(drop('minecraft:clock', 1, 1, chance=.07), 'switchmans_watch', 2))


def ski():
    a = np.zeros((16, 16, 4), np.uint8)
    rng = np.random.default_rng(9)
    wood = ramp('#6a4526', '#8a5f37', '#a97d4e', '#c29a69', n=5)
    for k in range(13):
        x, y = 2 + k, 14 - k
        for dx, dy, c in ((0, 0, 3), (1, 0, 1), (0, -1, 4)):
            if 0 <= x + dx < 16 and 0 <= y + dy < 16:
                a[y + dy, x + dx] = C(wood[max(0, min(4, c - int(rng.random() < .3)))])
    for x, y, c in ((13, 1, 4), (12, 1, 3), (11, 1, 2), (7, 7, None), (8, 7, None), (9, 7, None), (8, 6, None), (8, 8, None), (7, 8, None)):
        a[y, x] = C(wood[c]) if c is not None else C(STRAP[2 + (x + y) % 2])
    return Image.fromarray(a, 'RGBA')


def sandwich():
    key = {'c': '#a86f35', 'C': '#c78f4e', 'd': '#8a5626', 'b': '#e8cfa0', 'B': '#f3e0ba', 'g': '#7f9c4b', 'G': '#9ab562', 'h': '#d58c80', 'H': '#e3a89a', 'y': '#e2b950'}
    rows = [BLANK, BLANK, BLANK, '......CCCC......', '....CCCCCCbB....', '...cCCCCCCBb....', '..dcccCCcccB....', '..dbbBBbBbbg....', '..gGggGgGGgh....', '..hHhHHhhHhy....', '..yyyyyyyyyb....', '..dbBbbBbBbB....', '..dccCcccCcb....', '...dddddddd.....', BLANK, BLANK]
    a = np.zeros((16, 16, 4), np.uint8)
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in key:
                a[y, x] = C(key[ch])
    return Image.fromarray(a, 'RGBA')


ITEMS = {'the_right_ski': dict(name='The Right Ski', picture=ski, desc='The left one is at Halfway Station', handheld=True), 'half_a_sandwich': dict(name='Half a Sandwich', picture=sandwich, desc='The other half of it')}
WORDS = {'item.frostbound.switchmans_watch': "The Switchman's Watch", 'item.frostbound.switchmans_watch.1': '11:52. The 11:53 is expected any minute', 'item.frostbound.switchmans_watch.2': 'It has been expected for some time',
         'item.frostbound.one_of_nine_hats': "Somebody's Hat", 'item.frostbound.one_of_nine_hats.1': 'One of nine', 'entity.frostbound.switch_lever': 'Switch Lever', 'entity.frostbound.pale_engine': 'The 11:53', 'entity.frostbound.pale_wagon': 'The 11:53',
         'entity.frostbound.ice_track': 'Ice Track'}
SEEN = [dict(id='found_by_the_keg', title='Found', text='Be found by a Keg Dog when you are nearly frozen', icon='hot_cocoa_mug'), dict(id='lost_and_found', title='Lost and Found', text='Let a Keg Dog dig something up and bring it to you', icon='the_right_ski'),
        dict(id='wrong_track', title='All to Amber', text='Set the points, so that the 11:53 takes the Switchman along', icon='minecraft:lever')]
TESTS = {'wild_train_dog_finds': 600, 'wild_train_dog_warm': 200, 'wild_train_dog_digs': 700, 'wild_train_dog_scent': 400, 'wild_train_dog_hurt': 500, 'wild_train_dog_mugs': 200, 'wild_train_switch_hits': 600, 'wild_train_switch_dodged': 600, 'wild_train_switch_thrown': 600,
         'wild_train_switch_ground': 600, 'wild_train_switch_wall': 300, 'wild_train_switch_dies': 600, 'wild_train_switch_pain': 400,
         'wild_train_dog_kicked': 700, 'wild_train_dog_no_snow': 600, 'wild_train_dog_scent_hurt': 500, 'wild_train_dog_too_late': 700, 'wild_train_switch_dug': 600, 'wild_train_switch_blocked': 600}


def make():
    for name, rig in THINGS.items():
        r = rig().bake()
        (pale(r) if name.startswith('pale') else r).export(ASSETS)
    track_picture().save(ASSETS + '/textures/entity/ice_track.png')
    hat = named(drop('minecraft:leather_helmet', 1, 1), 'one_of_nine_hats', 1)['entries'][0]
    write(f'{DATA}/frostbound/loot_table/gameplay/keg_dog_finds.json', {'type': 'minecraft:gift', 'pools': [{'rolls': 1, 'entries': [
        {**hat, 'weight': 9}, {'type': 'minecraft:item', 'name': FB + 'the_right_ski', 'weight': 1}, {'type': 'minecraft:item', 'name': FB + 'half_a_sandwich', 'weight': 4}, {'type': 'minecraft:item', 'name': 'minecraft:bone', 'weight': 6},
        {'type': 'minecraft:item', 'name': 'minecraft:rail', 'weight': 4}, {'type': 'minecraft:item', 'name': 'minecraft:coal', 'weight': 4}, {'type': 'minecraft:item', 'name': 'minecraft:gold_nugget', 'weight': 3}]}],
        'random_sequence': FB + 'gameplay/keg_dog_finds'})
    write(f'{DATA}/frostbound/test_environment/wild_train.json', {'type': 'minecraft:all_of', 'definitions': [{'type': 'minecraft:clock_time', 'clock': 'minecraft:overworld', 'time': 18000}]})
