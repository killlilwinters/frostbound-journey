"""midnight_astral_snowfield: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py.

The Comet Fox jumps after everything that falls out of the sky. The Starless drew the sky for the observatory, until there was none for the length of one breath."""
from wildkit import *

LAND = 'midnight_astral_snowfield'
none, whole, gone = (0, 0, 0), (1, 1, 1), (0, 0, 0)


def still(a, bone, *keys, channel='rot'):
    """Keys for something that is to stay as it is until the end of the act."""
    last = keys[-1]
    return getattr(a, channel)(bone, *keys, *([(a.length, last[1])] if last[0] < a.length else []))


# ----------------------------------------------------------------------------------------------------- comet fox
PELT = ramp('#6b6277', '#867b8d', '#a195a1', '#b9adb3', '#cdc3c4', n=8)
SOCK = ramp('#373245', '#474157', '#5b5469', n=4)
CREAM = ramp('#c9bcae', '#ddd1c1', '#eee5d6', n=5)
LIGHT = ramp('#e2cf9c', '#f2e4b8', '#fbf4d8', n=4)
SNOW = ramp('#8f97c0', '#b3bad8', '#d5dbec', n=5)


def comet_fox():
    r = Rig('comet_fox', 64, seed=503, visible=(3, 3))
    root = r.bone('root', pivot=(0, 7, 0))
    body = root.bone('body', (0, 8, 0))

    def fur(f):
        f.material(PELT, grain=.8, fall=1.7, streak=.25)
        for x in range(f.w):                                                               # a darker line along the back, not a stripe
            for y in range(f.d):
                if abs(x + .5 - f.w / 2) < 1.1 and f.rng.random() < .75:
                    f.top[y, x] = C(mix(f.top[y, x], SOCK[2], .45))
        f.bottom[:] = [[f.pick(CREAM[:3]) for _ in range(f.w)] for _ in range(f.d)]
        for side in (f.left, f.right):                                                     # the belly comes up at the sides, unevenly
            for x in range(side.shape[1]):
                if f.rng.random() < .7:
                    side[-1, x] = C(mix(side[-1, x], CREAM[1], .6))
    body.cube((-2.5, 6, -5), (5, 5, 11), fur)

    def bib(f):
        fur(f)
        f.front[:] = [[C(mix(PELT[4], f.pick(CREAM[1:]), min(1, .35 + .22 * y))) for _ in range(f.w)] for y in range(f.h)]
        f.tatter(1, faces=('front',))
    body.cube((-3, 5.6, -6), (6, 6, 4), bib)

    def sock(f):
        f.material(PELT[1:5], grain=.7, fall=.6)
        for side in f.sides():
            for y in range(side.shape[0]):
                for x in range(side.shape[1]):
                    dark = float(np.clip((y - 1.2 + f.rng.normal(0, .4)) / 2, 0, 1))
                    side[y, x] = C(mix(side[y, x], f.pick(SOCK), dark))
        f.bottom[:] = C(SOCK[0])
    for name, x, z in (('leg_fr', -1.6, -4), ('leg_fl', 1.6, -4), ('leg_hr', -1.6, 4.4), ('leg_hl', 1.6, 4.4)):
        root.bone(name, (x, 7, z)).cube((x - 1, 0, z - 1), (2, 7, 2), sock, share='leg', mirror=x > 0, inflate=-.02)

    head = body.bone('head', (0, 10, -5.4))

    def face(f):
        f.material(PELT[2:], grain=.7, fall=.9)
        for x in range(f.w):                                                               # pale below the eyes, as far as the cheeks
            for y in range(3, 5):
                f.front[y, x] = C(f.pick(CREAM[1:4]))
        for side, near in ((f.right, f.d - 1), (f.left, 0)):
            for y in range(3, 5):
                for k in range(3):
                    x = near - k if near else k
                    side[y, x] = C(mix(side[y, x], f.pick(CREAM[1:4]), .9 - .28 * k))
        f.stamp('front', 0, 2, ['.k..k.'], dict(k='#231d2c'))
        f.stamp('front', 0, 1, ['.a..a.'], dict(a=mix(PELT[2], SOCK[2], .5)))              # the brow shades the eye
        f.bottom[:] = [[f.pick(CREAM[:3]) for _ in range(f.w)] for _ in range(f.d)]
        f.stamp('top', 2, 2, ['cc', 'cc', '.c'], dict(c=mix(PELT[6], CREAM[3], .6)))        # a pale mark, a little to one side
    head.cube((-3, 8.4, -10.4), (6, 5, 5), face)

    def snout(f):
        f.material(CREAM[1:], grain=.5, fall=.8)
        f.top[:] = [[f.pick(PELT[4:7]) for _ in range(f.w)] for _ in range(f.d)]
        f.front[0, :] = C('#2c2534')
        f.top[-1, :] = C('#352d3d')
    head.cube((-1, 8.4, -13.4), (2, 2, 3), snout)
    for side, sx in (('r', -1), ('l', 1)):
        ear = head.bone(f'ear_{side}', (sx * 2, 13, -7), (0, 0, sx * 10))

        def shell(f):
            f.material(PELT[2:6], grain=.6, fall=-.3)
            for a in f.sides():
                for y in range(2):
                    for x in range(a.shape[1]):
                        a[y, x] = C(f.pick(SOCK[:3] if y == 0 else SOCK[1:]))
            f.front[2:, 1] = C(mix(CREAM[2], '#b98f94', .35))
            f.top[:] = C(SOCK[0])
        ear.cube((sx * 2 - 1.5, 13, -7.5), (3, 3, 1), shell, share='ear', mirror=sx > 0)
        ear.cube((sx * 2 - .5, 16, -7.5), (1, 1, 1), lambda f: f.material(SOCK[:3], grain=.5), share='tip', inflate=-.02)             # they come to a point
        head.bone(f'cheek_{side}', (sx * 2.9, 10, -7), (0, 0, sx * 16)).cube((sx * 2.9 - .5, 7.6, -8.6), (1, 3, 3), lambda f: f.material(CREAM[:4], grain=.7, fall=.8).tatter(1), share='cheek', mirror=sx > 0)

    # the tail of a comet: narrow where it begins, wide and torn where it ends, and what light there is sits at the far end
    def plume(k):
        def paint(f):
            for name in f.NAMES:
                a = getattr(f, name)
                h, w = a.shape[:2]
                for y in range(h):
                    for x in range(w):
                        along = {'right': 1 - (x + .5) / w, 'left': (x + .5) / w, 'top': 1 - (y + .5) / h, 'bottom': (y + .5) / h, 'front': 0, 'back': 1}[name]
                        t = float(np.clip((k + along) / 3 + f.rng.normal(0, .07), 0, 1))
                        ink = mix(f.pick(PELT[2:6]), f.pick(CREAM[2:]), min(1, t * 1.5)) if t < .66 else mix(f.pick(CREAM[2:]), f.pick(LIGHT), (t - .66) * 3)
                        if name == 'bottom' or name in ('left', 'right') and y > h * .6:
                            ink = mix(ink, PELT[2], .22)
                        a[y, x] = C(ink)
                        if t > .8:                                                         # all of it together: single lit cells among dark ones looked like a face
                            f.rng.random()
                            f.lit[name][y, x] = True
        return paint
    tail = body.bone('tail', (0, 10, 5.6), (-14, 0, 0))
    tail.cube((-1, 8.8, 5), (2, 2, 5), plume(0))
    mid = tail.bone('tail_1', (0, 9.8, 9.6), (8, 0, 0))
    mid.cube((-1.5, 8.3, 9.4), (3, 3, 6), plume(1))
    end = mid.bone('tail_2', (0, 9.8, 15), (8, 0, 0))
    end.cube((-2, 7.8, 14.6), (4, 4, 5), plume(2))

    def strand(f):
        f.material(LIGHT, grain=.6, fall=.9)
        for name in f.NAMES:
            f.rng.random(f.lit[name].shape)
            f.lit[name][:] = True
    for x, y, z, size in ((-1.6, 9.7, 19, (2, 2, 4)), (.6, 8.9, 19, (1, 2, 3)), (-.4, 8.1, 19, (2, 1, 5)), (-1.8, 8.3, 19, (1, 1, 2)), (.8, 10.9, 19, (1, 1, 2))):     # and it frays
        end.cube((x, y, z), size, strand)

    # what it sometimes has in its mouth, and what it always has on its nose
    crumb = head.bone('catch', (0, 8.6, -12.6))                                            # between its jaws, and it sticks out on both sides
    for size in ((5, 1, 1), (1, 3, 1), (1, 1, 3)):
        crumb.cube(tuple(c - s / 2 for c, s in zip((0, 8.3, -12.7), size)), size, lambda f: f.material(LIGHT[1:], grain=.4).glow_all(), inflate=.02 * size[1])
    cap = head.bone('cap', (0, 13, -8))
    cap.cube((-3, 12.6, -10.2), (6, 2, 5), lambda f: f.material(SNOW, grain=.6, fall=1).tatter(1), inflate=.06)
    cap.cube((-2, 14.6, -9), (3, 1, 3), lambda f: f.material(SNOW[2:], grain=.6))
    cap.cube((-1, 10.2, -13.2), (2, 1, 3), lambda f: f.material(SNOW[1:], grain=.6), inflate=.05)
    fox_moves(r)
    return r


FEET = ('leg_fr', 'leg_fl', 'leg_hr', 'leg_hl')
TAILS = ('tail', 'tail_1', 'tail_2')
FLAG = 20


def fox_moves(r):
    def act(name, length, loop='hold_on_last_frame', catch=False, cap=False):
        a = r.anim(name, length, loop)
        a.scale('catch', (0, whole if catch else gone), (length, whole if catch else gone))
        a.scale('cap', (0, whole if cap else gone), (length, whole if cap else gone))
        return a

    def stream(a, *keys, late=.07, more=1.25):
        """What the tail does, and its end does it later and more."""
        for k, bone in enumerate(TAILS):
            moved = [(t + late * k * (0 < t < a.length), tuple(v * more ** k for v in turn)) for t, turn in keys]
            still(a, bone, *[key for i, key in enumerate(moved) if i == 0 or key[0] > moved[i - 1][0] and key[0] <= a.length])

    for name, catch in (('misc.idle', False), ('misc.carry', True)):
        a = act(name, 4.0, True, catch)
        a.wave('body', (0, .18, 0), channel='position', cycles=2).wave('head', (1.5, 0, 0), base=(-9 if catch else 0, 0, 0), cycles=2, phase=.2 if not catch else 0)
        for k, bone in enumerate(TAILS):
            a.wave(bone, (2, 6 + 3 * k, 0), base=(FLAG * 1.25 ** k if catch else 0, 0, 0), phase=-.12 * k)          # with a star in its mouth it carries the tail like a flag
        a.rot('ear_r', (0, none), (1.5, none), (1.6, (0, 0, -16)), (1.75, none), (4, none)).rot('ear_l', (0, none), (2.9, none), (3.0, (0, 0, 16)), (3.15, none), (4, none))

    a = act('misc.glimpse', 3.0)                                                           # there. It follows it with its nose, down and down, until it is in the snow
    still(a, 'head', (0, none), (.12, (5, 0, 0)), (.42, (-56, 0, 0)), (.6, (-47, 0, 0)), (.95, (-49, 0, 0)), (1.6, (-44, 0, 0)), (2.1, (-36, 0, 0)), (2.45, (-22, 0, 0)), (2.7, (2, 0, 0)), (2.82, (7, 0, 0)), (2.92, (-2, 0, 0)), (3.0, none))
    still(a, 'body', (0, none), (.12, (2, 0, 0)), (.45, (-7, 0, 0)), (2.0, (-5, 0, 0)), (2.7, (6, 0, 0)), (3.0, (5, 0, 0)))
    still(a, 'body', (0, none), (.12, (0, -.3, 0)), (.45, (0, .7, 0)), (2.0, (0, .3, 0)), (2.7, (0, -.6, -.6)), (3.0, (0, -.5, -.6)), channel='pos')
    for side, sx in (('r', 1), ('l', -1)):
        still(a, f'ear_{side}', (0, none), (.08, (8, 0, 14 * sx)), (.2, (12, 0, 9 * sx)), (3.0, (12, 0, 9 * sx)))
    stream(a, (0, none), (.45, (20, 0, 0)), (.75, (14, 0, 0)), (1.0, (16, 12, 0)), (1.5, (16, -12, 0)), (2.0, (18, 14, 0)), (2.5, (12, -14, 0)), (3.0, (-4, 0, 0)))
    for leg, at in (('leg_fr', 1.3), ('leg_fl', 1.55), ('leg_fr', 1.8), ('leg_fl', 2.05)):                             # it cannot keep its feet still
        keys = a.tracks.get(leg, {}).get('rotation', [(0, none)])[:-1] or [(0, none)]
        a.rot(leg, *keys, (at, none), (at + .12, (-34, 0, 0)), (at + .24, none), (3.0, none))

    low = {'body': (0, -2.6, 0), 'legs': 1 - 2.6 / 7}
    a = act('misc.stalk', 2.2)                                                             # four small steps, stop, one paw in the air. Two more, stop. Nobody has seen it
    still(a, 'body', (0, (0, -.5, -.6)), (.3, low['body']), (2.2, low['body']), channel='pos')
    still(a, 'body', (0, (5, 0, 0)), (.3, (3, 0, 0)), (2.2, (3, 0, 0)))
    still(a, 'head', (0, none), (.3, (8, 0, 0)), (1.0, (6, 0, 0)), (1.1, (6, 0, 14)), (1.35, (6, 0, 14)), (1.45, (8, 0, 0)), (2.2, (8, 0, 0)))
    stream(a, (0, (-4, 0, 0)), (.3, (-6, 0, 0)), (2.2, (-6, 0, 0)))
    for side, sx in (('r', 1), ('l', -1)):
        still(a, f'ear_{side}', (0, (12, 0, 9 * sx)), (.3, (26, 0, 12 * sx)), (2.2, (26, 0, 12 * sx)))
    for k, leg in enumerate(FEET):
        still(a, leg, (0, whole), (.3, (1, low['legs'], 1)), (2.2, (1, low['legs'], 1)), channel='scale')
        turns, lifts = [(0, none), (.3, none)], [(0, none), (.3, (0, -2.6, 0))]
        t, up = .3, k in (0, 3)
        for step in (.175, .175, .175, .175, 0, .2, .2):                                    # CometFox moves on in exactly these times, .14 to .16 of a block a step: the paw that stands goes back as far as the body goes on
            if not step:
                t = 1.45
                turns.append((t - .02, turns[-1][1]))
                lifts.append((t - .02, lifts[-1][1]))
                continue
            turns.append((t + step, (-15 if up else 15, 0, 0)))
            lifts += [(t + step / 2, (0, -1.5 if up else -2.6, 0)), (t + step, (0, -2.6, 0))]
            t, up = t + step, not up
            if abs(t - 1.0) < .01 and k == 0:                                               # and so it stands
                turns.append((1.14, (-34, 0, 0)))
                lifts.append((1.14, (0, -1.4, 0)))
        turns += [(t + .1, turns[-1][1]), (t + .25, none)]
        still(a, leg, *turns)
        still(a, leg, *lifts, channel='pos')

    a = act('misc.wiggle', 1.4)                                                            # the front stays. The back makes up its mind
    still(a, 'body', (0, low['body']), (.2, (0, -2.4, 0)), (1.4, (0, -2.4, .6)), channel='pos')
    sway = [(0, (3, 0, 0)), (.18, (15, 0, 0))]
    t, side = .3, 1
    while t < 1.16:
        sway.append((t, (15, 9 * side, 5 * side)))
        side, t = -side, t + (.17 if t < .7 else .1)
    still(a, 'body', *sway, (1.24, (13, 0, 0)), (1.4, (6, 0, 0)))
    still(a, 'head', (0, (8, 0, 0)), (.2, (-9, 0, 0)), *[(t, (-9, -8 * v[1] / 9, 0)) for t, v in sway[2:]], (1.24, (-8, 0, 0)), (1.4, (-2, 0, 0)))
    stream(a, (0, (-6, 0, 0)), (.4, (10, 0, 0)), *[(t, (10, -20 * v[1] / 9, 0)) for t, v in sway[4::2] if t < 1.05], (1.12, (4, 0, 0)), (1.4, (-8, 0, 0)))
    for side, sx in (('r', 1), ('l', -1)):
        still(a, f'ear_{side}', (0, (26, 0, 12 * sx)), (.2, (14, 0, 8 * sx)), (1.4, (14, 0, 8 * sx)))
    for k, leg in enumerate(FEET):
        high = low['legs'] if k < 2 else .82
        still(a, leg, (0, (1, low['legs'], 1)), (.2, (1, high, 1)), (1.26, (1, high, 1)), (1.4, (1, low['legs'], 1)), channel='scale')
        still(a, leg, (0, (0, -2.6, 0)), (.2, (0, -7 * (1 - high), 0)), (1.26, (0, -7 * (1 - high), 0)), (1.4, (0, -2.6, 0)), channel='pos')
        still(a, leg, (0, none), (.25, (-10 if k < 2 else 6, 0, 0)), (1.4, (-10 if k < 2 else 6, 0, 0)))

    a = act('misc.pounce', .7)                                                             # up on all four, over the top, and down on the nose
    still(a, 'root', (0, none), (.12, (-32, 0, 0)), (.3, (-14, 0, 0)), (.48, (48, 0, 0)), (.62, (88, 0, 0)), (.7, (92, 0, 0)))
    still(a, 'root', (0, none), (.5, none), (.6, (0, -1, 0)), (.7, (0, -5, 0)), channel='pos')
    still(a, 'body', (0, (0, -2.6, 0)), (.1, none), (.7, none), channel='pos')
    still(a, 'body', (0, (6, 0, 0)), (.12, (-4, 0, 0)), (.34, (8, 0, 0)), (.7, none))
    still(a, 'head', (0, (-2, 0, 0)), (.12, (10, 0, 0)), (.34, (34, 0, 0)), (.62, (6, 0, 0)), (.7, none))
    for k, leg in enumerate(FEET):
        still(a, leg, (0, (1, low['legs'], 1)), (.1, whole), channel='scale')
        still(a, leg, (0, (0, -2.6, 0)), (.1, none), channel='pos')
        turns = ((.12, (-50, 0, 0)), (.32, (-72, 0, 0)), (.6, (-38, 0, 0)), (.7, (26, 0, 0))) if k < 2 else ((.12, (46, 0, 0)), (.34, (58, 0, 0)), (.6, (30, 0, 0)), (.7, (18, 0, 0)))
        still(a, leg, (0, none), *turns)
    stream(a, (0, (-8, 0, 0)), (.14, (-12, 0, 0)), (.36, (-4, 0, 0)), (.6, (16, 0, 0)), (.7, (4, 0, 0)), late=.04)
    for side, sx in (('r', 1), ('l', -1)):
        still(a, f'ear_{side}', (0, (14, 0, 8 * sx)), (.2, (-40, 0, 0)), (.7, (-50, 0, 0)))

    a = act('misc.stuck', 3.6)                                                             # the tail stands straight up out of the snow. For a while that is all
    lean = [(0, (92, 0, 0)), (.12, (86, 0, 0)), (.26, (91, 0, 0)), (.8, (90, 0, 0)), (.95, (90, 0, 9)), (1.1, (90, 0, -9)), (1.25, (90, 0, 9)), (1.4, (90, 0, -5)), (1.55, (90, 0, 0)), (2.2, (90, 0, 0)), (2.32, (82, 0, 12)), (2.45, (97, 0, -12)), (2.58, (82, 0, 12)),
            (2.71, (97, 0, -12)), (2.84, (84, 0, 8)), (3.0, (90, 0, 0)), (3.6, (90, 0, 0))]
    still(a, 'root', *lean)
    still(a, 'root', (0, (0, -5, 0)), (.12, (0, -7.8, 0)), (.3, (0, -7, 0)), (.8, (0, -7, 0)), (1.1, (0, -7.6, 0)), (1.5, (0, -7.2, 0)), (2.2, (0, -7.2, 0)), (2.45, (0, -8.4, 0)), (2.7, (0, -7.4, 0)), (3.0, (0, -8, 0)), (3.6, (0, -8, 0)), channel='pos')
    kick = [(.8, 1.5, .15), (2.2, 2.95, .1)]
    for k, leg in enumerate(FEET[2:]):
        keys = [(0, (18, 0, 0)), (.14, (40, 0, 0)), (.3, (12, 0, 0))]
        for start, end, step in kick:
            t, way = start, 1 if k else -1
            keys.append((start - .05, (12, 0, 0)))
            while t < end:
                keys.append((t + step, (12 + 44 * way, 0, 0)))
                way, t = -way, t + step
            keys.append((end + .2, (12, 0, 0)))
        still(a, leg, *keys, (3.3, (12, 0, 0)), (3.4, (40, 0, 0)) if k else (3.4, (12, 0, 0)), (3.6, (12, 0, 0)))
    for leg in FEET[:2]:
        still(a, leg, (0, (26, 0, 0)), (.3, (40, 0, 0)), (2.2, (40, 0, 0)), (2.5, (18, 0, 0)), (2.8, (48, 0, 0)), (3.6, (40, 0, 0)))
    stream(a, (0, (4, 0, 0)), (.2, (15, 0, 0)), (.5, (-5, 0, 0)), (.76, (3, 0, 0)), (1.1, (3, 14, 0)), (1.4, (3, -14, 0)), (1.7, (3, 0, 0)), (1.95, (3, 18, 0)), (2.2, (3, 0, 0)), (2.45, (12, -22, 0)), (2.7, (-8, 22, 0)), (3.0, (3, 0, 0)), (3.3, (3, 0, 0)), (3.6, (-3, 0, 0)))
    for side in 'rl':
        still(a, f'ear_{side}', (0, (-50, 0, 0)), (3.6, (-50, 0, 0)))

    a = act('misc.out', 1.3, cap=True)                                                     # and out it comes, rather suddenly, and sits
    still(a, 'root', (0, (90, 0, 0)), (.2, (97, 0, 0)), (.46, (24, 0, 0)), (.64, (-24, 0, 0)), (.8, (-41, 0, 0)), (.95, (-37, 0, 0)), (1.3, (-38, 0, 0)))
    still(a, 'root', (0, (0, -8, 0)), (.2, (0, -9, 0)), (.44, (0, 3.4, 1)), (.64, (0, 0, 2)), (.8, (0, -2.8, 2)), (.95, (0, -2.4, 2)), (1.3, (0, -2.45, 2)), channel='pos')
    still(a, 'body', (0, none), (1.3, none))
    still(a, 'head', (0, none), (.42, (-16, 0, 0)), (.76, (44, 0, 0)), (.96, (33, 0, 0)), (1.3, (36, 0, 0)))
    for k, leg in enumerate(FEET):
        rest = (38, 0, 0) if k < 2 else (-54, 0, 0)
        still(a, leg, (0, (40, 0, 0) if k < 2 else (12, 0, 0)), (.38, (-30, 0, 0) if k < 2 else (30, 0, 0)), (.72, rest), (1.3, rest))
    stream(a, (0, (-3, 0, 0)), (.38, (-16, 0, 0)), (.8, (27, 0, 0)), (1.08, (17, 0, 0)), (1.3, (20, 0, 0)))
    for side, sx in (('r', 1), ('l', -1)):
        still(a, f'ear_{side}', (0, (-50, 0, 0)), (.46, (-40, 0, 0)), (.76, (0, 0, 30 * sx)), (.92, (0, 0, -6 * sx)), (1.06, none))
    sits = {'root': ((-38, 0, 0), (0, -2.45, 2))}

    def sit(a, start=0, up=None):
        """It sits, and gets up when it is told to."""
        for bone, (turn, move) in sits.items():
            keys = [(start, turn)] + ([(up, turn), (up + .3, none)] if up else [])
            still(a, bone, *keys)
            still(a, bone, *[(t, move if v == turn else none) for t, v in keys], channel='pos')
        for k, leg in enumerate(FEET):
            rest = (38, 0, 0) if k < 2 else (-54, 0, 0)
            still(a, leg, (start, rest), *([(up, rest), (up + .3, none)] if up else []))

    a = act('misc.empty', 3.3, cap=True)                                                   # nothing. It looks down its nose, it sneezes, and it looks up: there must be more of them
    sit(a, up=2.95)
    still(a, 'head', (0, (36, 0, 0)), (.35, (36, 0, 0)), (.5, (48, 0, 16)), (.85, (48, 0, 16)), (1.0, (36, 0, 0)), (1.2, (14, 0, 0)), (1.32, (10, 0, 0)), (1.42, (66, 0, 0)), (1.55, (40, 0, 0)), (1.65, (38, 34, 12)), (1.75, (38, -34, -12)), (1.85, (38, 30, 10)),
          (1.95, (38, -20, -6)), (2.1, (36, 0, 0)), (2.35, (-20, 0, 0)), (2.6, (-20, 22, 0)), (2.9, (-20, -16, 0)), (3.1, (-12, 0, 0)), (3.3, none))
    a.scale('cap', (0, whole), (1.42, whole), (1.5, (1.1, .7, 1.1)), (1.8, (.5, .35, .5)), (1.92, gone), (3.3, gone))
    a.pos('cap', (0, none), (1.42, none), (1.56, (0, 1.5, -1)), (1.84, (0, 1, -1)), (3.3, none))
    for side, sx in (('r', 1), ('l', -1)):
        still(a, f'ear_{side}', (0, none), (.45, (0, 0, 24 * sx)), (1.2, (-10, 0, 20 * sx)), (1.42, (-46, 0, 0)), (1.6, (0, 0, 20 * sx)), (1.7, (0, 0, -20)), (1.8, (0, 0, 20)), (1.95, none), (2.35, (10, 0, 8 * sx)), (3.3, none))
    stream(a, (0, (20, 0, 0)), (1.2, (22, 0, 0)), (1.44, (40, 0, 0)), (1.65, (10, 24, 0)), (1.85, (10, -24, 0)), (2.1, (18, 0, 0)), (2.4, (22, 12, 0)), (2.8, (22, -12, 0)), (3.3, none))

    a = act('misc.proud', 3.0, catch=True, cap=True)                                       # it shakes the snow off, and there is one in its mouth. It can hardly believe it, but one must not show that
    sit(a, up=1.2)
    a.scale('cap', (0, whole), (.7, whole), (.8, (1.08, .75, 1.08)), (.98, (.5, .3, .5)), (1.08, gone), (3.0, gone))
    a.pos('cap', (0, none), (.7, none), (.84, (0, .4, -.6)), (1.08, (0, -1.6, -2)), (3.0, none))
    a.scale('catch', (0, gone), (.74, gone), (.9, (1.3, 1.3, 1.3)), (1.04, whole), (3.0, whole))
    still(a, 'head', (0, (36, 0, 0)), (.3, (44, 0, 0)), (.6, (44, 0, 0)), (.72, (34, 30, 0)), (.84, (34, -30, 0)), (.96, (34, 20, 0)), (1.1, (14, 0, 0)), (1.5, (-20, 0, 0)), (2.6, (-20, 0, 0)), (3.0, (-9, 0, 0)))
    march = [(1.5 + .2 * k, k) for k in range(8)]
    for k, leg in enumerate(FEET):                                                          # knees up, one after the other
        first = a.tracks[leg]['rotation'][:3]
        a.rot(leg, *first, *[(t, (-38 if (n + (k in (1, 2))) % 2 == 0 else 6, 0, 0)) for t, n in march[:-1]], (3.0, none))
    still(a, 'body', (0, none), (1.5, none), *[(t, (0, 0, 3 * (-1) ** n)) for t, n in march[1:-1]], (3.0, none))
    stream(a, (0, (20, 0, 0)), (.6, (26, 0, 0)), (.75, (20, 26, 0)), (.95, (20, -26, 0)), (1.2, (20, 0, 0)), (1.6, (34, 10, 0)), (2.0, (34, -10, 0)), (2.4, (32, 10, 0)), (2.72, (24, -5, 0)), (3.0, (FLAG, 0, 0)))
    for side, sx in (('r', 1), ('l', -1)):
        still(a, f'ear_{side}', (0, none), (.35, (12, 0, 9 * sx)), (2.7, (8, 0, 6 * sx)), (3.0, none))

    a = act('misc.lay', 1.8, catch=True)                                                   # for you. It takes a step back and waits what you say
    a.scale('catch', (0, whole), (.66, whole), (.76, gone), (1.8, gone))
    still(a, 'head', (0, (-9, 0, 0)), (.45, (52, 0, 0)), (.75, (56, 0, 0)), (1.05, (-6, 0, 0)), (1.2, (-8, 0, 20)), (1.6, (-8, 0, 20)), (1.8, none))
    still(a, 'body', (0, none), (.45, (12, 0, 0)), (.75, (12, 0, 0)), (1.05, (-3, 0, 0)), (1.8, none))
    still(a, 'body', (0, none), (.45, (0, -1, 0)), (.75, (0, -1, 0)), (1.05, none), channel='pos')
    for leg in FEET[:2]:
        still(a, leg, (0, none), (.45, (-16, 0, 0)), (.75, (-16, 0, 0)), (1.05, none))
    stream(a, (0, (FLAG, 0, 0)), (.5, (25, 0, 0)), (.85, (20, 14, 0)), (1.1, (18, -14, 0)), (1.35, (12, 8, 0)), (1.8, none))
    for side, sx in (('r', 1), ('l', -1)):
        still(a, f'ear_{side}', (0, none), (.5, (-24, 0, 10 * sx)), (1.05, (10, 0, 8 * sx)), (1.8, none))


# ---------------------------------------------------------------------------------------------------- the starless
CLOTH = ramp('#262937', '#323648', '#41465a', '#545a70', '#6a7087', n=8)
RIME = ramp('#8e9ab2', '#aebaca', '#ced7e0', n=5)
ICE = ramp('#5c7389', '#7d95a9', '#a3b8c7', '#c9d8df', n=7)
HOLLOW = ramp('#0e0f16', '#171924', '#212432', n=4)
HIDE = ramp('#3b332d', '#4b4038', '#5e5146', '#73645a', n=6)
PAPER = ramp('#a79f91', '#bdb5a6', '#d2cabb', n=5)
OLD_BRASS = ramp('#57482d', '#756240', '#917b50', '#ac9566', n=6)


def the_starless():
    r = Rig('the_starless', 64, seed=509, visible=(4, 4))
    root = r.bone('root')

    def powder(f, much=.3, deep=2):
        """Rime where snow would lie: on top, and creeping down from there, thinner and thinner."""
        h, w = f.top.shape[:2]
        for y in range(h):
            for x in range(w):
                f.top[y, x] = C(mix(f.top[y, x], f.pick(RIME), float(np.clip(much + f.rng.normal(.25, .15), 0, .9))))
        for side in f.sides():
            for x in range(side.shape[1]):
                n = int(f.rng.integers(1, deep + 2))
                for y in range(min(n, side.shape[0])):
                    if side[y, x, 3]:
                        side[y, x] = C(mix(side[y, x], f.pick(RIME), float(np.clip((much + .3) * (1 - y / n), 0, .85))))

    def cloth(f):
        f.material(CLOTH, grain=.7, fall=1.6, streak=.5)

    def coat(f):
        cloth(f)
        powder(f, .15, 3)
        for y in range(3, f.h):                                                            # the seam it was buttoned with, and what is left of the buttons
            f.front[y, 4] = C(mix(f.front[y, 4], CLOTH[0], .6))
        for y in (4, 8):
            f.front[y, 3] = C(OLD_BRASS[3])

    def ice(alpha=196, down=2.2):
        def paint(f):
            f.material(ICE, grain=.7, fall=down)
            f.alpha(alpha)
        return paint

    for side, sx in (('r', -1), ('l', 1)):                                                 # thin, and of ice up to the knee
        leg = root.bone(f'leg_{side}', (sx * 2, 16, 0))
        leg.cube((sx * 2 - 1, 0, -1), (2, 9, 2), ice(214), share='shin')
        leg.cube((sx * 2 - 1.5, 9, -1.5), (3, 7, 3), cloth, share='thigh')
        leg.cube((sx * 2 - 1, 0, -2.4), (2, 1, 2), ice(222), share='toe', inflate=-.03)
    torso = root.bone('torso', (0, 16, 0))
    torso.cube((-4, 15, -2.5), (8, 13, 5), coat)

    def skirt(f):
        cloth(f)
        f.tatter(4, edge=RIME[1:3])
        f.top[:] = f.bottom[:] = 0
    hem = torso.bone('hem', (0, 17, 0))
    hem.cube((-4.5, 6, -3), (9, 11, 6), skirt, inflate=.02)
    for x, y, z, h in ((-3.6, 7, -2.6, 3), (2.4, 6, -2.4, 4), (3.6, 7, 1.8, 3), (-2.4, 6.4, 2.4, 3)):                 # it has dripped, once, and then no more
        hem.cube((x - .5, y - h + 2, z - .5), (1, h, 1), ice(200, 1), inflate=-.04)
    torso.cube((-5.5, 25.6, -3), (11, 3, 6), lambda f: (cloth(f), powder(f, .5, 2)), inflate=.03)                      # the shoulder cape, white with rime

    # a hood with nobody in it. One looks through it, and there is nothing behind it that has any light
    neck = torso.bone('neck', (0, 28, 0), (6, 0, 0))
    head = neck.bone('head', (0, 28.4, 0))

    def brim(inner):
        def paint(f):
            cloth(f)
            if 'bottom' not in inner:
                powder(f, .3, 2)
            for name in inner:
                a = getattr(f, name)
                a[:] = [[f.pick(HOLLOW) for _ in range(a.shape[1])] for _ in range(a.shape[0])]
            for a in (f.front, f.back):                                                    # rime has grown on the edge
                for y, x in zip(*np.nonzero(f.rng.random(a.shape[:2]) < .4)):
                    a[y, x] = C(mix(a[y, x], f.pick(RIME), .5))
        return paint
    head.cube((-5, 28, -4), (10, 2, 8), brim(('top',)))
    head.cube((-5, 36, -4.5), (10, 2, 9), lambda f: (brim(('bottom',))(f), powder(f, .4, 2)))
    head.cube((-5, 30, -4), (2, 6, 8), brim(('left',)), inflate=-.01)
    head.cube((3, 30, -4), (2, 6, 8), brim(('right',)), inflate=-.01)
    head.cube((-3.5, 38, -2.5), (7, 1, 7), lambda f: (cloth(f), powder(f, .5, 1)))
    head.bone('peak', (0, 37, 4), (-24, 0, 0)).cube((-2, 35, 3.6), (4, 3, 4), lambda f: (cloth(f), powder(f, .3, 2)))
    for k, (x, h) in enumerate(((-2.2, 2), (-.6, 3), (1.7, 1))):
        head.cube((x - .5, 36 - h, -3.9), (1, h, 1), ice(206, 1), inflate=-.03)
    for x, h in ((1.2, 2), (-1.4, 1)):
        head.cube((x - .5, 36 - h, 3.1), (1, h, 1), ice(206, 1), inflate=-.03)

    # the tube with the charts, and the last sheet, which is blank
    tube = torso.bone('tube', (0, 22, 4), (0, 0, 34))
    tube.cube((-1.5, 13, 2.6), (3, 17, 3), lambda f: (f.material(HIDE, grain=.8, fall=.5), f.rows(2, 3, OLD_BRASS[1:4]), f.rows(13, 14, OLD_BRASS[1:4]), powder(f, .2, 1)))
    tube.cube((-1, 30, 3.1), (2, 3, 2), lambda f: f.material(PAPER, grain=.6, fall=.8))

    def sheet(f):
        """Not one star on it. The frost has got at the edges."""
        for a in (f.front, f.back):
            h, w = a.shape[:2]
            soft = riglib._smooth(f.rng, h, w, 4)
            for y in range(h):
                for x in range(w):
                    ink = PAPER[int(np.clip(round(3 + soft[y, x] * .8 - 1.6 * y / h + f.rng.normal(0, .3)), 0, 4))]
                    edge = min(x, w - 1 - x, h - 1 - y)
                    a[y, x] = C(mix(ink, RIME[2], .5 if edge == 0 else 0))
        f.tatter(3, faces=('front',))
        f.back[:] = np.where(f.front[:, ::-1, 3:] == 0, 0, f.back)
    page = torso.bone('page', (0, 25, 3.4), (12, 0, 0))
    page.cube((-3, 13, 3.2), (6, 12, 0), sheet)

    for side, sx in (('r', -1), ('l', 1)):
        arm = torso.bone(f'arm_{side}', (sx * 5.5, 26.6, 0), (0, 0, sx * -4))
        arm.cube((sx * 5.6 - 1.5, 17, -1.5), (3, 11, 3), lambda f: (cloth(f), f.tatter(2, edge=RIME[1:3]), f.bottom.fill(0)), share='sleeve', inflate=-.02)
        fore = arm.bone(f'fore_{side}', (sx * 5.6, 18.4, 0))
        fore.cube((sx * 5.6 - 1, 10, -1), (2, 9, 2), ice(212, 1.6), share='fore')
        for k, x in enumerate((-.9, .3)):                                                    # fingers, two, too long
            fore.cube((sx * 5.6 + x, 7.6 - k, -.5), (1, 3, 1), ice(212, 1), share='finger', inflate=-.12)
    # dividers, as those have who measure the sky: a hinge and two long legs
    tool = r.by_name['fore_r'].bone('tool', (-5.6, 9.4, -.8), (-62, 0, 0))
    tool.cube((-6.6, 8.6, -1.6), (2, 2, 2), lambda f: f.material(OLD_BRASS, grain=.7, fall=1))
    for side, sx in (('a', -1), ('b', 1)):
        leg = tool.bone(f'leg_{side}', (-5.6, 9.4, -.6), (0, 0, sx * -15))
        leg.cube((-6.1, -.6, -1.1), (1, 10, 1), lambda f: f.material(OLD_BRASS[1:], grain=.7, fall=.8), share='point', inflate=-.06 - .02 * (sx > 0))
        leg.cube((-6.1, -2.6, -1.1), (1, 2, 1), lambda f: f.material(RIME, grain=.5), share='tip', inflate=-.2)

    # what it has plucked out of the sky, before it lets go of them
    few = r.by_name['fore_l'].bone('handful', (5.6, 7.4, 0))
    for x, y, z in ((0, 7.4, 0), (-1.4, 8.2, -.7), (1.3, 7.9, .8), (-.6, 6.1, .9), (.9, 6.3, -1.1)):
        few.cube((5.6 + x - .5, y - .5, z - .5), (1, 1, 1), lambda f: f.material(STAR[2:], grain=.4).glow_all(), share='pluck', inflate=.08)
    starless_moves(r)
    for a in r.anims.values():
        if 'handful' not in a.tracks:
            a.scale('handful', (0, gone), (a.length, gone))
    return r


def starless_moves(r):
    a = r.anim('misc.idle', 5.0, True)                                                     # it hardly moves. The sheet does, as if there were a wind
    a.wave('torso', (.8, 0, .6)).wave('neck', (1.6, 0, 0), phase=.1).wave('page', (3, 0, 2), base=(2, 0, 0), cycles=2).wave('hem', (.8, 0, 0), phase=.3)
    a.wave('arm_r', (1.5, 0, 1), phase=.2).wave('arm_l', (1.5, 0, -1), phase=.4).wave('leg_a', (0, 0, 2), cycles=1).wave('leg_b', (0, 0, -2), cycles=1)

    a = r.anim('misc.plot', 1.8, 'hold_on_last_frame')                                     # it looks up. The arm goes up into the sky, takes five stars out of it, and throws them
    still(a, 'head', (0, none), (.3, (10, 0, 0)), (.75, (-34, 0, 0)), (1.1, (-34, 0, 0)), (1.3, (14, 0, 0)), (1.8, (6, 0, 0)))
    still(a, 'torso', (0, none), (.3, (8, 0, 0)), (.75, (-10, 0, 0)), (1.1, (-13, 16, 0)), (1.22, (16, -20, 0)), (1.45, (8, -10, 0)), (1.8, (4, -12, 0)))
    still(a, 'arm_l', (0, none), (.35, (-20, 0, 0)), (.75, (-150, 0, 10)), (1.1, (-172, 0, 14)), (1.22, (-62, 0, -22)), (1.4, (-40, 0, -14)), (1.8, (-22, 0, 0)))
    still(a, 'fore_l', (0, none), (.75, (-48, 0, 0)), (1.1, (-60, 0, 0)), (1.24, (-4, 0, 0)), (1.8, (-8, 0, 0)))
    still(a, 'arm_r', (0, none), (.4, (-20, 0, 6)), (.9, (-96, 0, 10)), (1.3, (-100, 0, 9)), (1.8, (-104, -20, 8)))
    a.scale('handful', (0, gone), (.62, gone), (.8, (.7, .7, .7)), (.88, (.5, .5, .5)), (1.0, (1.25, 1.25, 1.25)), (1.08, whole), (1.14, whole), (1.17, gone), (1.8, gone))          # the tick in which TheStarless throws them
    still(a, 'fore_r', (0, none), (.9, (-14, 0, 0)), (1.8, (-10, 0, 0)))
    still(a, 'tool', (0, none), (.9, (24, 0, 0)), (1.8, (24, 0, 0)))
    still(a, 'page', (0, none), (.9, (4, 0, 0)), (1.25, (26, 0, 0)), (1.5, (2, 0, 0)), (1.8, (6, 0, 0)))
    still(a, 'hem', (0, none), (.9, (5, 0, 0)), (1.3, (-8, 0, 0)), (1.8, none))
    for side, sx in (('a', 1), ('b', -1)):
        still(a, f'leg_{side}', (0, none), (.9, (0, 0, 10 * sx)), (1.5, (0, 0, -14 * sx)), (1.8, (0, 0, -14 * sx)))

    a = r.anim('misc.join', 1.3, True)                                                     # point over point, in the air: that is how one carries a distance from star to star. Two lines each time round
    a.rot('head', (0, (6, 0, 0)), (.65, (6, 0, 0)), (1.3, (6, 0, 0)))
    a.rot('torso', (0, (4, -12, 0)), (.5, (4, 10, 0)), (.65, (6, 12, 0)), (1.15, (4, -10, 0)), (1.3, (4, -12, 0)))
    a.rot('arm_r', (0, (-104, -20, 8)), (.25, (-118, 0, 8)), (.5, (-98, 20, 8)), (.65, (-94, 22, 8)), (.9, (-118, 0, 8)), (1.15, (-100, -18, 8)), (1.3, (-104, -20, 8)))
    a.rot('fore_r', (0, (-10, 0, 0)), (1.3, (-10, 0, 0)))
    a.rot('tool', (0, (24, 0, 0)), (.5, (24, 180, 0)), (.65, (24, 180, 0)), (1.15, (24, 360, 0)), (1.3, (24, 360, 0)))
    for side, sx in (('a', -14), ('b', 14)):
        a.rot(f'leg_{side}', (0, (0, 0, sx)), (1.3, (0, 0, sx)))
    a.rot('arm_l', (0, (-22, 0, 0)), (.65, (-28, 0, -4)), (1.3, (-22, 0, 0))).rot('fore_l', (0, (-8, 0, 0)), (1.3, (-8, 0, 0)))
    a.wave('page', (4, 0, 3), base=(6, 0, 0), cycles=2).wave('hem', (1, 0, 0))

    a = r.anim('misc.close', 1.2, 'hold_on_last_frame')                                    # the last line. The dividers snap shut
    still(a, 'arm_r', (0, (-104, -20, 8)), (.14, (-140, 0, 8)), (.24, (-70, 0, 0)), (.7, (-66, 0, 0)), (1.2, none))
    still(a, 'arm_l', (0, (-22, 0, 0)), (.14, (-60, 0, -20)), (.24, (-20, 0, -40)), (.7, (-16, 0, -34)), (1.2, none))
    still(a, 'fore_l', (0, (-8, 0, 0)), (.24, (-20, 0, 0)), (1.2, none))
    still(a, 'fore_r', (0, (-10, 0, 0)), (1.2, none))
    still(a, 'tool', (0, (24, 0, 0)), (.24, (30, 0, 0)), (.7, (30, 0, 0)), (1.2, none))
    for side, sx in (('a', 1), ('b', -1)):
        still(a, f'leg_{side}', (0, (0, 0, -14 * sx)), (.14, (0, 0, -24 * sx)), (.22, (0, 0, 14 * sx)), (.8, (0, 0, 14 * sx)), (1.2, none))
    still(a, 'torso', (0, (4, -12, 0)), (.14, (-10, 0, 0)), (.26, (16, 0, 0)), (.7, (12, 0, 0)), (1.2, none))
    still(a, 'head', (0, (6, 0, 0)), (.14, (-16, 0, 0)), (.26, (20, 0, 0)), (.7, (16, 0, 0)), (1.2, none))
    still(a, 'page', (0, (6, 0, 0)), (.3, (34, 0, 0)), (.6, (4, 0, 0)), (.8, (12, 0, 0)), (1.2, none))
    still(a, 'hem', (0, none), (.26, (-10, 0, 0)), (.6, (3, 0, 0)), (1.2, none))

    a = r.anim('misc.erased', 2.5, 'hold_on_last_frame')                                   # a line that does not go where it ought to. It takes its hood in its hands and looks for the mistake
    still(a, 'torso', (0, none), (.14, (-18, 0, 0)), (.4, (24, 0, 0)), (.6, (20, 0, 0)), (1.0, (22, 0, 4)), (1.4, (22, 0, -4)), (2.0, (20, 0, 0)), (2.5, none))
    still(a, 'head', (0, none), (.14, (-24, 0, 0)), (.42, (30, 0, 0)), (.8, (30, 14, 0)), (1.2, (30, -14, 0)), (1.6, (30, 10, 0)), (2.0, (24, 0, 0)), (2.5, none))
    for side, sx in (('r', 1), ('l', -1)):
        still(a, f'arm_{side}', (0, none), (.14, (-30, 0, 50 * sx)), (.45, (-120, 0, -4 * sx)), (2.0, (-118, 0, -4 * sx)), (2.5, none))
        still(a, f'fore_{side}', (0, none), (.45, (-46, 0, 0)), (2.0, (-46, 0, 0)), (2.5, none))
    still(a, 'tool', (0, none), (.4, (60, 0, 0)), (2.0, (60, 0, 0)), (2.5, none))
    still(a, 'page', (0, none), (.4, (30, 0, 0)), (.8, (2, 0, 0)), (2.5, none))
    for side in 'rl':
        still(a, f'leg_{side}', (0, none), (.4, (0, 0, 0)), (2.5, none))

    a = r.anim('attack.stab', .8, 'hold_on_last_frame')                                    # with both points
    still(a, 'arm_r', (0, none), (.28, (28, 0, 14)), (.36, (30, 0, 14)), (.46, (-94, 0, -4)), (.58, (-88, 0, -4)), (.8, none))
    still(a, 'fore_r', (0, none), (.28, (-70, 0, 0)), (.46, (-4, 0, 0)), (.8, none))
    still(a, 'tool', (0, none), (.28, (20, 0, 0)), (.46, (54, 0, 0)), (.58, (52, 0, 0)), (.8, none))
    still(a, 'torso', (0, none), (.3, (-6, 22, 0)), (.46, (14, -20, 0)), (.6, (12, -16, 0)), (.8, none))
    still(a, 'page', (0, none), (.3, (-6, 0, 0)), (.5, (22, 0, 0)), (.8, none))
    for side, sx in (('a', 1), ('b', -1)):
        still(a, f'leg_{side}', (0, none), (.3, (0, 0, 9 * sx)), (.6, (0, 0, 9 * sx)), (.8, none))


# one of the five. It carries the line to the next one with it: 64 pixels, the renderer makes it as long as it has to be
STAR = ramp('#a9b4c6', '#cfd6dd', '#efeee2', n=5)


def chart_star():
    r = Rig('chart_star', 64, seed=521, visible=(10, 3))
    root = r.bone('root')
    star = root.bone('star', (0, 6, 0))
    pale = lambda f: f.material(STAR[1:], grain=.6).glow_all()                             # noqa: E731
    star.cube((-1.5, 4.5, -1.5), (3, 3, 3), pale)
    for size in ((1, 9, 1), (7, 1, 1), (1, 1, 7)):
        star.cube(tuple(c - s / 2 for c, s in zip((0, 6, 0), size)), size, pale, inflate=-.06)
    star.bone('small', (0, 6, 0), (0, 45, 0)).cube((-2.5, 5.5, -.5), (5, 1, 1), lambda f: f.material(STAR[:3], grain=.6).glow_all(), inflate=-.12)
    aim = root.bone('aim', (0, 6, 0))
    line = aim.bone('line', (0, 6, 0))
    for k in range(4):
        line.cube((-.5, 5.5, -16 * (k + 1)), (1, 1, 16), lambda f: f.material(STAR[2:], grain=.5).glow_all(), share='line', inflate=0)
    dots = aim.bone('dots', (0, 6, 0))
    for k in range(9):                                                                      # where it is going to be
        dots.cube((-.5, 5.5, -6.4 * (k + 1) - .5), (1, 1, 1), lambda f: f.material(STAR[:2], grain=.4).glow_all(), share='dot', inflate=-.2)
    for name, length, loop, drawn in (('misc.idle', 2.0, True, 0), ('misc.join', .65, 'hold_on_last_frame', None), ('misc.joined', 2.0, True, 1), ('misc.shut', .7, 'hold_on_last_frame', 2)):
        a = r.anim(name, length, loop)
        if drawn == 2:                                                                      # the picture is finished: it flares up, and the lines burn away from both ends
            a.scale('star', (0, (1.05, 1.05, 1.05)), (.12, (1.9, 1.9, 1.9)), (.3, (1.3, 1.3, 1.3)), (.7, (.001, .001, .001))).rot('star', (0, none), (.7, (0, 120, 0)))
            a.scale('line', (0, whole), (.1, (2.2, 2.2, 1)), (.26, whole), (.62, (.001, .001, 1)), (.7, (.001, .001, 1))).scale('dots', (0, gone), (.7, gone))
            continue
        if loop is True:
            a.wave('star', (0, 0, 0), base=(1, 1, 1), channel='scale').rot('star', (0, none), (length, (0, 90, 0)))
            a.wave('star', tuple(.12 for _ in range(3)), base=((.8, .8, .8), None, (1.05, 1.05, 1.05))[drawn * 2], channel='scale')
        if drawn is None:
            a.scale('line', (0, (1, 1, .001)), (.65, whole)).scale('dots', (0, whole), (.5, whole), (.65, gone))
            a.scale('star', (0, (.8, .8, .8)), (.12, (1.5, 1.5, 1.5)), (.3, (1.05, 1.05, 1.05)), (.65, (1.05, 1.05, 1.05))).rot('star', (0, none), (.65, none))
        else:
            a.scale('line', (0, whole if drawn else (1, 1, .001)), (length, whole if drawn else (1, 1, .001))).scale('dots', (0, gone if drawn else whole), (length, gone if drawn else whole))
    return r


CREATURES = {
    'comet_fox': dict(
        name='Comet Fox', rig=comet_fox,
        voice={'ambient': ('Comet Fox yips', loan('entity.fox.ambient', .7, 1.25)), 'hurt': ('Comet Fox hurts', loan('entity.fox.hurt', .8, 1.2)), 'death': ('Comet Fox dies', loan('entity.fox.death', .8, 1.2))},
        sounds={'star': ('A star falls', loan('block.amethyst_block.resonate', .9, 1.5), loan('block.amethyst_block.chime', .7, .6)), 'land': ('Something small lands in the snow', loan('block.powder_snow.fall', 1, 1.2), loan('block.amethyst_cluster.hit', .5, 1.7)),
                'leap': ('Comet Fox pounces', loan('entity.fox.aggro', .5, 1.4)), 'dive': ('Something is in the snow', loan('block.powder_snow.place', 1, .8), loan('entity.player.hurt_freeze', .1, 1.8)),
                'dig': ('Snow flies', loan('block.snow.break', .7, 1.2)), 'sneeze': ('Comet Fox sneezes', loan('entity.fox.sniff', 1, 1.7), loan('entity.panda.sneeze', .5, 1.6))},
        loot=[drop('minecraft:rabbit_hide', 0, 1), drop('star_crumb', 1, 1, chance=.2)],
        egg=('#93889a', [('#776d80', 7), ('#c5babc', 4)], ([
            '................', '................', '................', '....d.....d.....', '....d.....d.....', '................', '.....k...k......', '......ccc.......', '.......k........', '................',
            '.........cl.....', '........cll.l...', '.......cl.l.....', '................', '................', '................'], dict(d=SOCK[1], k='#231d2c', c=CREAM[3], l=LIGHT[2])))),
    'the_starless': dict(
        name='The Starless', rig=the_starless,
        voice={'ambient': ('The Starless sighs', loan('entity.stray.ambient', .5, .5), loan('entity.breeze.idle_ground', .35, .5)), 'hurt': ('The Starless creaks', loan('entity.stray.hurt', .8, .6), loan('block.powder_snow.hit', 1, .6)),
               'death': ('The Starless goes out', loan('entity.stray.death', .8, .55))},
        sounds={'throw': ('Stars are taken down', loan('entity.breeze.charge', .6, .7), loan('block.amethyst_block.resonate', 1, .6)), 'join': ('A line is drawn', loan('block.amethyst_block.chime', 1.3, .8), loan('block.amethyst_block.hit', .9, .9)),
                'close': ('A constellation closes', loan('block.glass.break', .9, .6), loan('block.bell.resonate', .6, 1.6)), 'crack': ('A star cracks', loan('block.amethyst_cluster.hit', 1, .8)),
                'out': ('A star goes out', loan('block.amethyst_cluster.break', 1, .7), loan('block.candle.extinguish', 1, .7)), 'touch': ('A line holds', loan('block.amethyst_block.hit', 1, .6), loan('entity.player.hurt_freeze', .6, 1.2)),
                'step': ('Footsteps', loan('block.snow.step', .7, .6))},
        loot=[drop('minecraft:paper', 0, 2), drop('minecraft:lapis_lazuli', 0, 2), drop('chartmakers_dividers', 1, 1, chance=.06)],
        spawns=(120, 1, 1), fear=8, tags=['frostbound:frost_legion', 'minecraft:undead'],
        egg=('#41465a', [('#323648', 7), ('#6a7087', 4)], ([
            '................', '................', '.....rrrrrr.....', '....rrrrrrrr....', '....rrhhhhrr....', '....rrhhhhrr....', '....rrhhhhrr....', '....rrhhhhrr....', '.....rrrrrr.....', '................',
            '......b.b.......', '.....b...b......', '.....b...b......', '................', '................', '................'], dict(r=RIME[1], h=HOLLOW[1], b=OLD_BRASS[4])))),
}


def draw(rows, tones, seed, glow=1.0):
    """An item in the game's manner: each letter is a ramp, light falls from the upper left."""
    rng, img = np.random.default_rng(seed), np.zeros((16, 16, 4), np.uint8)
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != '.':
                of = tones[c]
                img[y, x] = C(of[int(np.clip(round(rng.normal((1 - (x + y) / 30) * (len(of) - 1), .4)), 0, len(of) - 1))])
    return Image.fromarray(img)


def crumb():
    return draw(['................', '................', '................', '.......a........', '.......a........', '......bab.......', '......bcb.......', '...aabcccbaa....', '.....bcccb......', '......bcbb......', '......ba.b......', '.......a........', '.......a........',
                 '................', '................', '................'], dict(a=ramp('#b79f6c', '#dcc890', n=4), b=ramp('#cbb47c', '#ead9a4', n=4), c=ramp('#efe0ae', '#fdf8e2', n=4)), 31)


def dividers():
    return draw(['................', '.........ss.....', '........shhs....', '........shhs....', '.........ss.....', '........bbbb....', '.......bb.bb....', '.......b...b....', '......bb...bb...', '......b.....b...', '.....bb.....bb..', '.....b.......b..', '....bb.......b..',
                 '....r........r..', '...rr........r..', '...r............'], dict(s=OLD_BRASS[1:5], h=OLD_BRASS[3:], b=OLD_BRASS[1:], r=RIME[1:]), 37)


ITEMS = {'star_crumb': dict(name='Star Crumb', picture=crumb, desc='Still a little warm'), 'chartmakers_dividers': dict(name="Chartmaker's Dividers", picture=dividers, desc='Measured every star but the last', handheld=True)}
WORDS = {'entity.frostbound.chart_star': 'Star', 'entity.frostbound.falling_star': 'Falling Star'}
SEEN = dict(id='make_a_wish', title='Make a Wish', text='Watch a Comet Fox go after a falling star, head first', icon='star_crumb')
TESTS = {'wild_astral_star': 1100, 'wild_astral_star_no_way': 200, 'wild_astral_star_frightened': 900, 'wild_astral_figure_closes': 360, 'wild_astral_figure_gap': 360, 'wild_astral_figure_star_out': 300, 'wild_astral_figure_block': 360,
         'wild_astral_figure_dies': 300,
         'wild_astral_star_snow_gone': 1100, 'wild_astral_star_blocked': 900, 'wild_astral_figure_left': 300, 'wild_astral_figure_ground_gone': 300}


def make():
    chart_star().bake().export(ASSETS)
    rows = ['.......a........', '.......a........', '.......b........', '.......b........', '......bcb.......', '......bcb.......', '....bbcwcbb.....', 'aabbccwwwccbbaa.', '....bbcwcbb.....', '......bcb.......', '......bcb.......', '.......b........', '.......b........',
            '.......a........', '.......a........', '................']
    img = np.zeros((16, 16, 4), np.uint8)
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != '.':
                img[y, x] = {'a': C('#e2cf9c70'), 'b': C('#ecdcaeb4'), 'c': C('#f6ebc8f0'), 'w': C('#fffbecff')}[c]
    png(Image.fromarray(img), 'entity', 'falling_star')
    write(f'{DATA}/frostbound/recipe/star_lantern_from_crumb.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': [' N ', 'NSN', ' N '], 'key': {'N': 'minecraft:gold_nugget', 'S': FB + 'star_crumb'},
                                                                     'result': {'id': FB + 'star_lantern', 'count': 1}})
    write(f'{DATA}/frostbound/recipe/astrolabe_compass_from_dividers.json', {'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': ['D', 'C'],
                                                                             'key': {'D': FB + 'chartmakers_dividers', 'C': 'minecraft:compass'}, 'result': {'id': FB + 'astrolabe_compass', 'count': 1}})
