"""candlelit_waxwood: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py.

One lights candles, and one puts them out. They have never met, but each of them keeps finding the other's work."""
from wildkit import *

LAND = 'candlelit_waxwood'
HOLD = 'hold_on_last_frame'
Z = (0, 0, 0)
ON, OFF = (1, 1, 1), (.001, .001, .001)
SIDES = (('r', -1), ('l', 1))

EMBER = ramp('#c8742a', '#e5a044', '#f4cd7a', '#fbe9b4', n=6)
TALLOW = ramp('#b59f74', '#cdb98c', '#decda3', '#ebdfbd', n=6)


def flame(f):
    """Pale at the foot, deep at the tip."""
    for a in f.sides():
        for y in range(a.shape[0]):
            a[y, :] = [f.pick(EMBER[1:3] if y == 0 else EMBER[3:5] if y < a.shape[0] - 1 else EMBER[5:]) for _ in range(a.shape[1])]
    f.top[:] = C(EMBER[1])
    f.bottom[:] = C(EMBER[4])
    f.glow_all()


# ---------------------------------------------------------------------------------------------------------- wick mouse
def wick_mouse():
    """A candle end that has got up and gone. It is warm to the touch, and a little soft where it has sat near the fire."""
    r = Rig('wick_mouse', 64, seed=57, visible=(2, 2))
    wax = ramp('#c7a566', '#dcbd7c', '#ead198', '#f3e2b6', n=7)
    warm = ramp('#cf9450', '#dda765', '#e8bd80', n=4)
    cotton = ramp('#3b2f26', '#5a493a', '#77634e', n=4)
    root = r.bone('root')
    body = root.bone('body', (0, 2.5, 3))

    def coat(f):
        f.material(wax[1:], grain=.7, fall=1.5)
        for a in (f.left, f.right, f.back):                                               # it has run down here and there, and set again
            h, w = a.shape[:2]
            for x in range(w):
                if f.rng.random() < .4:
                    for y in range(int(f.rng.integers(1, h))):
                        a[y, x] = mix(a[y, x], wax[6], .5)
    body.cube((-2.5, 1.2, -1), (5, 6, 5), coat)
    chest = body.bone('chest', (0, 3, -1))
    chest.cube((-2, 1.3, -3), (4, 5, 3), coat, inflate=.1)
    for x, y, z, h in ((-2.9, 3.6, .4, 3), (1.9, 2.8, 1.6, 4), (1.65, 3.6, -2.4, 2)):
        (chest if z < -1 else body).cube((x, y, z), (1, h, 1), lambda f: f.material(wax[4:], grain=.4, fall=.6), share=f'drip_{h}', inflate=-.12)

    head = chest.bone('head', (0, 4.6, -2.6))

    def face(f):
        f.material(wax[2:], grain=.6, fall=.9)
        for a, x in ((f.right, f.d - 1), (f.left, 0)):
            a[1, x] = C('#2a1e17')
        f.front[1, 0] = f.front[1, 3] = C('#2a1e17')
    head.cube((-2, 3, -6), (4, 4, 4), face, inflate=.06)
    head.cube((-1, 3, -7.4), (2, 2, 2), lambda f: f.material(wax[4:], grain=.5, fall=.8), inflate=-.08)
    head.cube((-.5, 4.1, -7.8), (1, 1, 1), lambda f: f.material(ramp('#a05a3c', '#c07a58', n=3), grain=.3), inflate=-.05)
    for side, sx in SIDES:
        ear = head.bone(f'ear_{side}', (sx * 1.4, 6.4, -3.4), (-8, sx * 14, sx * -20))

        def cup(f):
            """Two round slices, soft enough for the light to come through."""
            f.material(wax[2:], grain=.5, fall=.6)
            f.front[1:, 1:-1] = [[f.pick(warm[1:]) for _ in range(f.w - 2)] for _ in range(f.h - 1)]
            for a in (f.front, f.back):
                a[0, 0] = a[0, -1] = 0
            f.top[:, 0] = f.top[:, -1] = 0
            f.left[0, :] = f.right[0, :] = 0
        ear.cube((sx * 2.4 - 2, 6, -3.6), (4, 4, 1), cup, share='ear', inflate=-.1)
        arm = chest.bone(f'arm_{side}', (sx * 1.4, 2.6, -2.2))
        arm.cube((sx * 1.4 - .5, 0, -2.7), (1, 3, 1), lambda f: f.material(warm, grain=.5, fall=.6), share='arm', inflate=.05)
        leg = root.bone(f'leg_{side}', (sx * 1.9, 2, 2.4))
        leg.cube((sx * 2.1 - 1, .9, 1.2), (2, 3, 3), lambda f: f.material(wax[1:5], grain=.6, fall=.8), share='ham', inflate=.05)
        leg.cube((sx * 2.1 - .5, 0, -.4), (1, 1, 4), lambda f: f.material(warm[:3], grain=.5), share='foot', inflate=.02)

    def wick(f):
        f.material(cotton, grain=.5, fall=.3)
        for a in f.sides():
            a[::2, 0] = C(f.pick(cotton[2:]))
    tail = body.bone('tail', (0, 3.2, 3.8), (-56, 0, 0))
    tail.cube((-1, 2.7, 3.2), (2, 2, 2), lambda f: f.material(wax[2:], grain=.5), inflate=-.15)
    tail.cube((-.5, 3.8, 3.7), (1, 5, 1), wick, share='wick', inflate=-.05)
    mid = tail.bone('tail_1', (0, 8.4, 4.2), (28, 0, 0))
    mid.cube((-.5, 8.2, 3.7), (1, 5, 1), wick, share='wick', inflate=-.1)
    tip = mid.bone('tail_2', (0, 12.8, 4.2), (32, 0, 0))
    tip.cube((-.5, 12.6, 3.7), (1, 3, 1), lambda f: (wick(f), f.rows(0, 1, '#1d1512')), inflate=-.14)
    fire = tip.bone('fire', (0, 15, 4.2))
    def burns(*rows):
        """One flame out of two pieces: pale where it sits on the wick, deeper the higher it gets, over both of them."""
        def paint(f):
            for a in f.sides():
                for y, (lo, hi) in enumerate(rows):
                    a[y, :] = [f.pick(EMBER[lo:hi]) for _ in range(a.shape[1])]
            f.top[:] = C(EMBER[rows[0][0]])
            f.bottom[:] = C(EMBER[rows[-1][0]])
            f.glow_all()
        return paint
    fire.cube((-1, 14.8, 3.2), (2, 2, 2), burns((3, 5), (4, 6)), inflate=-.1)
    fire.cube((-.5, 16.6, 3.7), (1, 2, 1), burns((1, 2), (2, 4)), inflate=.02)

    # -------------------------------------------------------------------------------------------------- how it moves
    UP = -52                                                                              # sitting up: the back goes up and the head comes level again
    SIT = {'body': (UP, 0, 0), 'head': (38, 0, 0), 'arm_r': (4, 0, 0), 'arm_l': (4, 0, 0), 'tail': (38, 0, 0)}
    PAWS = {'arm_r': (-38, -8, 0), 'arm_l': (-38, 8, 0)}

    def flicker(a, cycles):
        a.wave('fire', (6, 0, 9), cycles=cycles, steps=6)
        return a

    def lit(a, *keys):
        """(time, how large the flame at its tail is)"""
        return a.scale('fire', *[(t, (v, v, v) if v else OFF) for t, v in keys])

    def between(a, bone, *keys):
        """Like rot, but a key may be the name of a pose."""
        return a.rot(bone, *[(t, SIT[bone] if v == 'sit' else v) for t, v in keys])

    a = flicker(r.anim('misc.idle', 4.0, True), 5)
    a.wave('chest', (1.5, 0, 0)).wave('tail', (4, 9, 0)).wave('tail_1', (5, 7, 0), phase=-.15).wave('tail_2', (5, 6, 0), phase=-.3)
    a.rot('head', (0, Z), (1.2, Z), (1.3, (-9, 0, 0)), (1.42, (0, 0, 0)), (1.54, (-9, 0, 0)), (1.66, Z), (2.6, Z), (2.75, (0, 24, 4)), (3.3, (0, 24, 4)), (3.5, Z), (4, Z))
    a.rot('ear_r', (0, Z), (2.7, Z), (2.8, (0, 0, 16)), (2.95, Z), (4, Z)).rot('ear_l', (0, Z), (3.4, Z), (3.5, (0, 0, -16)), (3.65, Z), (4, Z))

    # It has found one that is out. It gets up, sniffs at it, and feels it with one paw: cold
    a = flicker(r.anim('misc.sniff', 1.8, HOLD), 2)
    between(a, 'body', (0, Z), (.35, 'sit'), (1.45, 'sit'), (1.8, Z))
    between(a, 'tail', (0, Z), (.35, 'sit'), (1.45, 'sit'), (1.8, Z))
    a.rot('head', (0, Z), (.35, (30, 0, 0)), (.5, (38, 0, 0)), (.62, (30, 0, 0)), (.74, (38, 0, 0)), (.86, (30, 0, 0)), (1.0, (34, 0, 14)), (1.4, (34, 0, 14)), (1.8, Z))
    a.rot('arm_r', (0, Z), (.35, (4, 0, 0)), (.85, (4, 0, 0)), (1.0, (-52, 0, 0)), (1.1, (-34, 0, 0)), (1.2, (-52, 0, 0)), (1.45, (4, 0, 0)), (1.8, Z)).rot('arm_l', (0, Z), (.35, (4, 0, 0)), (1.45, (4, 0, 0)), (1.8, Z))

    # It turns its back to the candle, looks over its shoulder and feels for the wick with its tail. The first time it is beside it
    a = flicker(r.anim('misc.light', 3.4, HOLD), 5)
    BACK = 180
    a.rot('root', (0, Z), (.12, (0, 40, 0)), (.2, (0, 40, 0)), (.34, (0, 110, 0)), (.42, (0, 110, 0)), (.58, (0, BACK, 0)), (2.75, (0, BACK, 0)), (2.9, (0, 110, 0)), (2.98, (0, 110, 0)), (3.14, (0, 40, 0)), (3.2, (0, 40, 0)), (3.34, Z), (3.4, Z))
    a.pos('root', (0, Z), (.1, (0, .9, 0)), (.2, Z), (.31, (0, .9, 0)), (.42, Z), (.5, (0, .9, 0)), (.6, Z), (2.75, Z), (2.84, (0, .9, 0)), (2.96, Z), (3.06, (0, .9, 0)), (3.18, Z), (3.28, (0, .7, 0)), (3.4, Z))
    a.rot('chest', (0, Z), (.7, Z), (.95, (0, -20, 0)), (2.6, (0, -20, 0)), (2.8, Z), (3.4, Z)).rot('head', (0, Z), (.7, Z), (.95, (-6, -56, 0)), (1.5, (-6, -56, 0)), (1.58, (-6, -40, 14)), (1.85, (-6, -40, 14)), (1.95, (-10, -58, 0)), (2.6, (-10, -58, 0)), (2.8, Z), (3.4, Z))
    a.rot('body', (0, Z), (.7, Z), (1.0, (9, 0, 0)), (2.6, (9, 0, 0)), (2.8, Z), (3.4, Z))
    for side, _ in SIDES:
        a.rot(f'arm_{side}', (0, Z), (.7, Z), (1.0, (50, 0, 0)), (2.6, (50, 0, 0)), (2.8, Z), (3.4, Z))
    a.rot('tail', (0, Z), (.75, (30, 0, 0)), (1.05, (24, 0, 0)), (1.3, (-4, 22, 0)), (1.45, (-12, 22, 0)), (1.62, (18, 0, 0)), (1.9, (22, -6, 0)), (2.15, (-4, 0, 0)), (2.45, (-4, 0, 0)), (2.65, (26, 0, 0)), (3.4, Z))
    a.rot('tail_1', (0, Z), (.75, (-14, 0, 0)), (1.3, (-30, 0, 0)), (1.45, (-36, 0, 0)), (1.62, (-8, 0, 0)), (2.15, (-32, 0, 0)), (2.45, (-32, 0, 0)), (2.65, Z), (3.4, Z))
    a.rot('tail_2', (0, Z), (1.3, (-30, 0, 0)), (1.45, (-40, 0, 0)), (1.62, (0, 0, 0)), (2.15, (-34, 0, 0)), (2.25, (-46, 0, 0)), (2.35, (-34, 0, 0)), (2.65, Z), (3.4, Z))
    a.rot('ear_r', (0, Z), (1.45, Z), (1.58, (20, 0, 10)), (1.9, Z), (3.4, Z)).rot('ear_l', (0, Z), (1.45, Z), (1.58, (20, 0, -10)), (1.9, Z), (3.4, Z))

    # And now the best of it
    a = flicker(r.anim('misc.warm', 3.6, HOLD), 5)
    between(a, 'body', (0, Z), (.4, 'sit'), (3.6, 'sit'))
    between(a, 'tail', (0, Z), (.4, 'sit'), (3.6, 'sit'))
    a.rot('head', (0, Z), (.4, (38, 0, 0)), (.8, (30, 0, 0)), (1.7, (32, 0, 9)), (2.6, (30, 0, -7)), (3.6, (32, 0, 0)))
    rub = [(1.5 + k * .14, k) for k in range(8)]
    for side, sx in SIDES:
        a.rot(f'arm_{side}', (0, Z), (.4, PAWS[f'arm_{side}']), (.7, (-46, sx * 8, 0)), (1.0, PAWS[f'arm_{side}']), (1.4, (-40, sx * 24, 0)), *[(t, (-40 + (7 if (k + (sx > 0)) % 2 else -7), sx * 24, 0)) for t, k in rub], (2.75, PAWS[f'arm_{side}']), (3.6, PAWS[f'arm_{side}']))
        a.rot(f'ear_{side}', (0, Z), (1.0, (-16, 0, sx * -8)), (3.6, (-20, 0, sx * -10)))
    a.pos('body', (0, Z), (.4, Z), (1.1, (0, -.25, 0)), (3.6, (0, -.3, 0)))

    # Something smells of singed cotton. It takes a while until it knows what
    a = flicker(r.anim('misc.notice', 1.8, HOLD), 3)
    between(a, 'body', (0, 'sit'), (1.35, 'sit'), (1.5, (UP + 14, 0, 0)), (1.8, (0, 0, 0)))
    a.rot('tail', (0, SIT['tail']), (.4, (52, 0, 0)), (1.35, (56, 0, 0)), (1.8, (24, 0, 0))).rot('tail_1', (0, Z), (.4, (26, 0, 0)), (1.35, (30, 0, 0)), (1.8, Z)).rot('tail_2', (0, Z), (.4, (20, 0, 0)), (1.35, (24, 0, 0)), (1.8, Z))
    a.rot('head', (0, (32, 0, 0)), (.25, (32, 0, 0)), (.35, (24, 0, 0)), (.45, (31, 0, 0)), (.55, (24, 0, 0)), (.65, (30, 0, 0)), (.95, (30, 0, 0)), (1.2, (26, 66, 0)), (1.42, (26, 66, 0)), (1.5, (6, 66, 0)), (1.8, Z))
    for side, sx in SIDES:
        a.rot(f'arm_{side}', (0, PAWS[f'arm_{side}']), (1.4, PAWS[f'arm_{side}']), (1.5, (-70, sx * 30, 0)), (1.8, Z)).rot(f'ear_{side}', (0, (-20, 0, sx * -10)), (.35, (6, 0, sx * 6)), (1.8, Z))
    a.pos('root', (0, Z), (1.42, Z), (1.54, (0, 2.4, 0)), (1.68, Z), (1.8, Z))

    # After it, once round, twice round, and it has it
    a = r.anim('misc.blow', 3.6, HOLD)
    a.rot('root', (0, Z), (.3, (0, 200, 0)), (.62, (0, 420, 0)), (.95, (0, 640, 0)), (1.12, (0, 720, 0)), (3.6, (0, 720, 0)))
    a.pos('root', (0, Z), *[(k * .14 + (.07 if h else 0), (0, .9 * h, 0)) for k in range(8) for h in (0, 1)], (1.12, Z), (3.6, Z))
    a.rot('body', (0, Z), (.2, (0, -26, 0)), (.95, (0, -26, 0)), (1.25, (UP, 0, 0)), (3.2, (UP, 0, 0)), (3.6, SIT['body']))
    a.rot('head', (0, Z), (.2, (0, -46, 0)), (.95, (0, -46, 0)), (1.25, (40, 50, 0)), (1.5, (24, 34, 0)), (1.62, (46, 58, 0)), (1.8, (44, 56, 0)), (2.1, (14, 26, 0)), (2.24, (48, 60, 0)), (2.55, (46, 58, 0)), (2.9, (40, 50, 0)), (3.1, (40, 50, 12)), (3.6, (38, 0, 0)))
    CURL = ((83, -72, -115), (37, 99, -5), (35, -72, -25))                                # round its right side, and up in front of its nose
    for bone, v, after in (('tail', CURL[0], SIT['tail']), ('tail_1', CURL[1], Z), ('tail_2', CURL[2], Z)):
        a.rot(bone, (0, (24, 0, 0) if bone == 'tail' else Z), (.2, (20, 30, 0)), (.95, (20, 30, 0)), (1.25, v), (3.1, v), (3.6, after))
    for side, sx in SIDES:
        a.rot(f'arm_{side}', (0, Z), (1.0, Z), (1.25, (-44, 34 if sx < 0 else 12, 0)), (3.1, (-44, 34 if sx < 0 else 12, 0)), (3.6, SIT[f'arm_{side}'])).rot(f'ear_{side}', (0, Z), (1.5, (-10, 0, 0)), (1.62, (24, 0, 0)), (2.1, (-14, 0, 0)), (2.24, (30, 0, 0)), (2.8, Z), (3.6, Z))
    for side, sx in SIDES:
        a.rot(f'leg_{side}', *[(k * .14, (24 * (-1) ** (k + (sx > 0)), 0, 0)) for k in range(8)], (1.12, Z), (3.6, Z))
    a.rot('fire', (0, Z), (1.5, Z), (1.62, (0, 0, -60)), (1.8, (0, 0, -50)), (1.95, Z), (2.1, Z), (2.24, (0, 0, -70)), (3.6, Z))
    lit(a, (0, 1), (1.5, 1), (1.62, .5), (1.8, .45), (2.0, 1.1), (2.2, 1), (2.28, .3), (2.36, 0), (3.6, 0))

    # Out. It looks at the thread of smoke, and then it moves up to the candle. That one is allowed to burn
    a = r.anim('misc.content', 3.0, HOLD)
    lit(a, (0, 0), (3, 0))
    between(a, 'body', (0, 'sit'), (1.2, 'sit'), (1.7, (UP + 6, 0, 0)), (2.6, (UP + 6, 0, 0)), (3, Z))
    between(a, 'tail', (0, 'sit'), (2.6, 'sit'), (3, Z))
    a.rot('head', (0, (38, 0, 0)), (.3, (14, 0, 0)), (.9, (4, 0, 0)), (1.2, (34, 0, 0)), (1.7, (46, 0, 8)), (2.6, (48, 0, 8)), (3, Z))
    for side, sx in SIDES:
        a.rot(f'arm_{side}', (0, SIT[f'arm_{side}']), (1.2, SIT[f'arm_{side}']), (1.6, PAWS[f'arm_{side}']), (2.6, PAWS[f'arm_{side}']), (3, Z)).rot(f'ear_{side}', (0, Z), (1.7, (-24, 0, sx * -12)), (2.6, (-24, 0, sx * -12)), (3, Z))
    # No candle far and wide: then its own has to do
    a = flicker(r.anim('misc.own', 3.2, HOLD), 5)
    between(a, 'body', (0, Z), (.4, 'sit'), (3.2, 'sit'))
    for bone, v in (('tail', CURL[0]), ('tail_1', CURL[1]), ('tail_2', CURL[2])):
        a.rot(bone, (0, Z), (.6, v), (3.0, v), (3.2, SIT.get(bone, Z)))
    a.rot('head', (0, Z), (.5, (40, 46, 0)), (1.4, (36, 42, 8)), (2.4, (36, 46, -4)), (3.2, (32, 0, 0)))
    for side, sx in SIDES:
        a.rot(f'arm_{side}', (0, Z), (.5, (-40, 34 if sx < 0 else 12, 0)), (1.2, (-50, 34 if sx < 0 else 12, 0)), (2.0, (-38, 34 if sx < 0 else 12, 0)), (2.8, (-48, 34 if sx < 0 else 12, 0)), (3.2, PAWS[f'arm_{side}']))
    return r


# --------------------------------------------------------------------------------------------------------- the snuffer
SOOT = ramp('#211c1a', '#302926', '#3f3732', '#50463f', n=7)
PEWTER = ramp('#33322f', '#494741', '#605d54', '#7a7669', '#96917f', n=8)
BRASS = ramp('#4a3b22', '#6b552f', '#8b7140', '#a98d56', n=6)
FROZEN = ramp('#5c7f8b', '#7f9faa', '#a6bfc6', '#cbdadc', n=7)
RIME = ramp('#aebfc3', '#cfd9da', '#e8eded', n=4)
HOLLOW = ramp('#0e0c0c', '#1c1817', n=3)


def pewter(f, amount=.12):
    f.material(PEWTER[1:6], grain=.6, fall=1.0)
    f.speckle(PEWTER[6:], .05)
    f.speckle(BRASS[1:3], amount)


def clear(f):
    f.material(FROZEN[1:], grain=.6, fall=.9)
    f.alpha(222)


def the_snuffer():
    """Every evening he went round and put out what nobody needed anymore. Nobody has told him that he can stop."""
    r = Rig('the_snuffer', 128, seed=211, visible=(5, 5))
    root = r.bone('root')
    for side, sx in SIDES:
        leg = root.bone(f'leg_{side}', (sx * 2.2, 13, .5))
        leg.cube((sx * 2.2 - 1.5, 2, -1), (3, 11, 3), clear, mirror=sx > 0, share='shin')
        leg.cube((sx * 2.2 - 2, 0, -3), (4, 3, 5), lambda f: (f.material(SOOT[1:5], grain=.6, fall=.6), f.frost(RIME[:3], .3, depth=1)), mirror=sx > 0, share='shoe')
    body = root.bone('body', (0, 13, 0))

    def coat(f):
        f.material(SOOT[1:6], grain=.7, fall=1.0, streak=.25)
        for a in f.sides():
            for x in range(1, a.shape[1], 4):                                             # the folds
                a[2:, x] = [mix(c, SOOT[0], .4) for c in a[2:, x]]

    def tails(f):
        coat(f)
        f.front[:, 4:6] = [[f.pick(SOOT[:2]) for _ in range(2)] for _ in range(f.h)]
        f.rows(f.h - 3, f.h, [mix(SOOT[4], c, .6) for c in RIME], jitter=0)
        for a in f.sides():
            for x in range(a.shape[1]):
                a[f.h - 3:f.h - 3 + int(f.rng.integers(0, 3)), x] = C(f.pick(SOOT[2:5]))
        f.tatter(2)
        f.bottom[:] = 0
    skirt = body.bone('skirt', (0, 18, 0))
    skirt.cube((-5, 5, -3), (10, 13, 6), tails, inflate=.2)
    torso = body.bone('torso', (0, 17, 0), (7, 0, 0))

    def breast(f):
        coat(f)
        f.front[:, 4:6] = [[f.pick(SOOT[:3]) for _ in range(2)] for _ in range(f.h)]
        for y in range(2, f.h, 3):
            f.front[y, 3] = C(BRASS[4])
            f.front[y + 1 if y + 1 < f.h else y, 3] = C(SOOT[1])
    torso.cube((-4.5, 17, -2.5), (9, 12, 5), breast)

    def cape(f):
        """Forty years of other people's candles have dripped onto it."""
        coat(f)
        f.top[:] = [[f.pick(TALLOW[1:5]) if f.rng.random() < .7 else f.pick(SOOT[3:]) for _ in range(f.w)] for _ in range(f.d)]
        for a in f.sides():
            for x in range(a.shape[1]):
                n = int(f.rng.integers(0, 5)) if f.rng.random() < .7 else 0
                for y in range(min(n, a.shape[0])):
                    a[y, x] = C(f.pick(TALLOW[1:5] if y < n - 1 else TALLOW[3:]))
        f.bottom[:] = 0
    torso.cube((-6, 24, -3.5), (12, 6, 7), cape)
    for x, z, h in ((-5.6, -3.2, 3), (4.6, -3.3, 4), (5.2, 1.2, 3), (-5.7, 2, 4), (-1.6, 3, 3)):
        torso.cube((x, 24.4 - h, z), (1, h, 1), lambda f: f.material(TALLOW[1:], grain=.5, fall=-.6), share=f'run_{h}', inflate=-.12)

    head = torso.bone('head', (0, 30, -1), (-3, 0, 0))

    def face(f):
        f.material(FROZEN[1:5], grain=.6, fall=.8)
        f.front[:, 1:5] = [[f.pick(HOLLOW) for _ in range(4)] for _ in range(f.h)]
        f.front[3, 1] = f.front[3, 4] = C('#b9a16a')
        f.lit['front'][3, 1] = f.lit['front'][3, 4] = True
        f.front[5:, 1:5] = [[f.pick(FROZEN[1:4]) for _ in range(4)] for _ in range(f.h - 5)]
    head.cube((-3, 28.4, -4), (6, 7, 6), face)
    for x, z, h in ((-2.6, -4.3, 2), (-1.1, -4.4, 3), (.5, -4.4, 2), (1.7, -4.2, 3)):    # what hangs from his chin is ice
        head.cube((x, 29 - h, z), (1, h, 1), clear, share=f'chin_{h}', inflate=-.14)
    # The snuffer he began with. It has been on his head since the rain of the year before last
    hat = head.bone('hat', (0, 34, -1), (4, 0, 0))
    hat.cube((-5.5, 33.6, -6.5), (11, 2, 11), pewter)
    hat.cube((-4, 35.4, -5), (8, 3, 8), pewter)
    hat.cube((-2.5, 38.2, -3.5), (5, 3, 5), pewter)
    hat.cube((-1, 41, -2), (2, 2, 2), lambda f: f.material(BRASS[1:], grain=.5))
    for x, z, h in ((-5.2, -6.4, 2), (4.1, -6.2, 3), (4.4, 2.6, 2), (-5, 3, 3)):
        hat.cube((x, 34 - h, z), (1, h, 1), clear, share=f'chin_{h}', inflate=-.14)

    def sleeve(f):
        coat(f)
        f.rows(f.h - 2, f.h, TALLOW[1:4])
    for side, sx in SIDES:
        arm = torso.bone(f'arm_{side}', (sx * 6, 28, 0), (-26 if sx < 0 else -14, 0, sx * -5))
        arm.cube((sx * 6.2 - 1.5, 19.4, -1.5), (3, 10, 3), sleeve, mirror=sx > 0, share='sleeve', inflate=.1)
        fore = arm.bone(f'fore_{side}', (sx * 6.2, 20, 0), (-34 if sx < 0 else -30, 0, 0))
        fore.cube((sx * 6.2 - 1, 13, -1), (2, 8, 2), clear, mirror=sx > 0, share='fore', inflate=.1)
        fore.cube((sx * 6.2 - 1.5, 11, -1.5), (3, 3, 3), clear, mirror=sx > 0, share='hand', inflate=-.1)

    # The pole. In his hand it stands upright, a little ahead of him
    pole = r.by_name['fore_r'].bone('pole', (-6.2, 12.5, 0), (53, 0, 5))
    wood = ramp('#33261c', '#4a382a', '#5f4a38', n=5)

    def shaft(f):
        f.material(wood, grain=.6, fall=.2, streak=.6)
    pole.cube((-7.2, -1, -1), (2, 19, 2), shaft, share='low', inflate=-.25)
    pole.cube((-7.2, 17.5, -1), (2, 19, 2), shaft, share='high', inflate=-.27)
    for y in (17, 34.5):
        pole.cube((-7.2, y, -1), (2, 2, 2), lambda f: f.material(BRASS[1:5], grain=.5), share='ferrule', inflate=.05)
    pole.cube((-6.7, 35.6, -7), (1, 1, 8), lambda f: f.material(BRASS[1:5], grain=.5), inflate=.1)
    bell = pole.bone('bell', (-6.2, 35.8, -6.4))
    bell.cube((-6.7, 33.8, -6.9), (1, 2, 1), lambda f: f.material(BRASS[2:], grain=.4), inflate=-.1)
    bell.cube((-7.7, 31.8, -7.9), (3, 2, 3), pewter)
    bell.cube((-8.7, 29.8, -8.9), (5, 2, 5), pewter)
    bell.cube((-9.7, 27.6, -9.9), (7, 2, 7), lambda f: (pewter(f), f.bottom.__setitem__(slice(None), C(HOLLOW[1]))), inflate=.05)

    # What he has put out is in here. One can count it
    lamp = r.by_name['fore_l'].bone('lamp', (6.2, 11.4, 0), (51, 0, 5))
    lamp.cube((5.7, 9, -.5), (1, 3, 1), lambda f: f.material(PEWTER[1:4], grain=.4), inflate=-.1)
    lamp.cube((3.7, 7.6, -2.5), (5, 2, 5), pewter)
    lamp.cube((3.2, -.4, -3), (6, 1, 6), pewter)
    for k, (x, z, y) in enumerate(((5.7, -.5, .4), (4.3, -1.8, .9), (7.1, .8, .7), (4.4, .9, 1.6), (7, -1.8, 1.8))):
        lamp.bone(f'flame_{k}', (x + .5, y + 1, z + .5)).cube((x, y, z), (1, 3, 1), flame, share='flame', inflate=.12)

    def pane(f):
        for a in f.sides():
            a[:] = C('#4a453a78')
            a[0, :] = a[-1, :] = a[:, 0] = a[:, -1] = [C(f.pick(PEWTER[2:5])) for _ in range(a.shape[1])] if a.shape[1] == a.shape[0] else C(PEWTER[3])
        f.top[:] = f.bottom[:] = 0
    lamp.bone('glass', (6.2, 4, 0)).cube((3.7, .5, -2.5), (5, 7, 5), pane)
    moves_of_the_snuffer(r)
    return r


HANGS = (-118, 3, -18)          # so that it hangs straight down when the pole is let down over a light


def moves_of_the_snuffer(r):
    a = r.anim('misc.idle', 5.0, True)
    a.wave('torso', (1.4, 0, 0)).wave('head', (2, 0, 1), phase=.1).wave('arm_l', (2, 0, 1), phase=.2).wave('lamp', (3, 0, 4), phase=.3).wave('bell', (4, 0, 3), phase=.1).wave('skirt', (1, 0, 0), phase=.3)
    for k in range(5):
        a.wave(f'flame_{k}', (0, 0, 8), phase=.21 * k, cycles=4, steps=6)

    def act(name, long, loop=HOLD, bell=True):
        a = r.anim(name, long, loop)
        if not bell:
            a.scale('bell', (0, OFF), (long, OFF))
        return a

    # the lower end of the pole, across the shins
    a = act('attack.sweep', .8)
    a.rot('torso', (0, Z), (.26, (0, 34, 0)), (.4, (6, -30, 0)), (.52, (5, -34, 0)), (.8, Z)).rot('arm_r', (0, Z), (.26, (10, 0, 34)), (.4, (-30, 0, 10)), (.8, Z)).rot('pole', (0, Z), (.26, (-18, 0, 20)), (.4, (34, 0, -10)), (.8, Z))
    a.rot('head', (0, Z), (.26, (0, -26, 0)), (.4, (0, 22, 0)), (.8, Z)).rot('bell', (0, Z), (.4, (-30, 0, 0)), (.6, (20, 0, 0)), (.8, Z))

    # over the light with it, quite gently, as one has always done it
    a = act('attack.snuff', 1.7)
    a.rot('torso', (0, Z), (.35, (-6, 0, 0)), (.66, (22, 0, 0)), (1.05, (22, 0, 0)), (1.4, (2, 0, 0)), (1.7, Z)).rot('head', (0, Z), (.4, (6, 0, 0)), (.66, (4, 0, 0)), (1.05, (4, 0, 0)), (1.3, (-10, 0, 0)), (1.7, Z))
    a.rot('arm_r', (0, Z), (.35, (-34, 0, 10)), (.66, (-92, -27, -10)), (1.05, (-92, -27, -10)), (1.4, (-6, 0, 0)), (1.7, Z)).rot('fore_r', (0, Z), (.35, (6, -10, 0)), (.66, (10, 8, 41)), (1.05, (10, 8, 41)), (1.7, Z))
    a.rot('pole', (0, Z), (.35, (24, 0, 0)), (.6, (165, 1, -35)), (.68, (174, 1, -35)), (1.05, (174, 1, -35)), (1.4, (4, 0, 0)), (1.7, Z)).rot('bell', (0, Z), (.35, (-20, 0, 0)), (.66, HANGS), (1.05, HANGS), (1.4, (24, 0, 0)), (1.55, (-10, 0, 0)), (1.7, Z))
    a.rot('arm_l', (0, Z), (1.1, Z), (1.35, (-34, 0, 0)), (1.5, (-30, 0, 0)), (1.7, Z)).rot('lamp', (0, Z), (1.1, Z), (1.35, (34, 0, 0)), (1.7, Z))

    # up with it, right over his head, and it grows. Then he flings it off the hook
    a = act('attack.fling', 1.0)
    a.rot('torso', (0, Z), (.3, (-14, 0, 0)), (.66, (-20, 0, 0)), (.76, (18, 0, 0)), (1.0, (12, 0, 0))).rot('head', (0, Z), (.3, (8, 0, 0)), (.66, (12, 0, 0)), (.76, (-20, 0, 0)), (1.0, (-16, 0, 0)))
    a.rot('arm_r', (0, Z), (.3, (-84, 0, 6)), (.66, (-106, 0, 8)), (.76, (-52, 0, 0)), (1.0, (-46, 0, 0))).rot('fore_r', (0, Z), (.3, (20, 0, 0)), (.66, (26, 0, 0)), (.76, (14, 0, 0)), (1.0, (14, 0, 0)))
    a.rot('pole', (0, Z), (.3, (44, 0, 0)), (.66, (36, 0, 0)), (.76, (64, 0, 0)), (1.0, (56, 0, 0))).rot('bell', (0, Z), (.3, (30, 0, 0)), (.66, (44, 0, 0)), (.76, (-60, 0, 0)), (1.0, Z))
    a.scale('bell', (0, ON), (.2, ON), (.66, (1.9, 1.9, 1.9)), (.74, (2.1, 2.1, 2.1)), (.76, OFF), (1.0, OFF)).rot('arm_l', (0, Z), (.4, (0, 0, -30)), (.66, (10, 0, -40)), (.8, (-20, 0, -10)), (1.0, Z))
    a.pos('body', (0, Z), (.3, (0, .4, 0)), (.76, (0, -.8, -1)), (1.0, (0, -.6, -1)))

    # He holds it down. From where he stands, with the flat of his hand
    a = act('attack.press', 2.0, True, bell=False)
    a.wave('torso', (2, 0, 0), base=(14, 0, 0)).wave('head', (0, 9, 0), base=(-6, 0, 8), phase=.1).wave('arm_r', (1, 0, 0), base=(-10, 0, 0)).wave('pole', (0, 0, 0), base=(4, 0, 0))
    a.wave('arm_l', (4, 0, 0), base=(-52, 0, 4), cycles=2, steps=8).wave('fore_l', (3, 0, 0), base=(10, 0, 0), cycles=2, steps=8).wave('lamp', (4, 0, 7), base=(40, 0, 0), cycles=2, steps=8)

    a = act('attack.fetch', .7, bell=False)                                               # it comes back to the hook
    a.tracks['bell'] = {}
    a.scale('bell', (0, OFF), (.4, OFF), (.46, (1.6, 1.6, 1.6)), (.7, ON)).rot('arm_r', (0, (-10, 0, 0)), (.3, (-66, 0, 0)), (.46, (-40, 0, 0)), (.7, Z)).rot('torso', (0, (14, 0, 0)), (.3, (-6, 0, 0)), (.7, Z)).rot('bell', (0, Z), (.46, (-40, 0, 0)), (.6, (18, 0, 0)), (.7, Z))
    a.rot('pole', (0, (4, 0, 0)), (.3, (40, 0, 0)), (.46, (44, 0, 0)), (.7, Z)).rot('arm_l', (0, (-52, 0, 4)), (.7, Z)).rot('fore_l', (0, (10, 0, 0)), (.7, Z)).rot('lamp', (0, (40, 0, 0)), (.7, Z)).rot('head', (0, (-6, 0, 8)), (.7, Z))

    # There is nobody under it. He bends down and looks
    a = act('misc.missed', 2.2, bell=False)
    a.rot('torso', (0, (14, 0, 0)), (.4, (30, 0, 0)), (.9, (34, 10, 0)), (1.5, (34, -10, 0)), (1.9, (4, 0, 0)), (2.2, Z)).rot('head', (0, Z), (.4, (10, 0, 12)), (.9, (6, 14, 18)), (1.5, (6, -14, -18)), (1.9, Z), (2.2, Z))
    a.rot('arm_r', (0, (-10, 0, 0)), (.4, (-34, 10, -20)), (.9, (-37, 11, -39)), (1.5, (-37, 33, -30)), (2.2, Z)).rot('pole', (0, (4, 0, 0)), (.4, (-8, -9, 0)), (.9, (-10, -9, 10)), (1.5, (-6, -10, -23)), (2.2, Z)).pos('pole', (0, Z), (.4, (0, 1, -1.3)), (1.5, (0, 1, -1.3)), (2.2, Z)).rot('arm_l', (0, (-20, 0, 0)), (.4, (-64, 0, -6)), (1.5, (-64, 0, -6)), (2.2, Z)).rot('lamp', (0, Z), (.4, (34, 0, 0)), (1.5, (34, 0, 0)), (2.2, Z))

    # A light. It gets in under the hat, and one of those in the lamp goes home
    a = act('misc.recoil', 1.4)
    a.rot('torso', (0, Z), (.12, (-22, 0, 0)), (.3, (-14, 18, 0)), (.8, (26, 14, 0)), (1.1, (22, 8, 0)), (1.4, Z)).rot('head', (0, Z), (.12, (-20, 0, 0)), (.3, (18, 34, 0)), (1.0, (24, 28, 0)), (1.4, Z))
    a.rot('arm_l', (0, Z), (.12, (-40, 0, -30)), (.3, (-6, 0, -44)), (.8, (-4, 0, -34)), (1.4, Z)).rot('lamp', (0, Z), (.12, (30, 0, -30)), (.3, (0, 0, 40)), (.5, (0, 0, -24)), (.7, (0, 0, 16)), (.9, (0, 0, -8)), (1.4, Z))
    a.rot('arm_r', (0, Z), (.12, (-30, 0, 24)), (.4, (-22, 7, 28)), (1.0, (-22, 7, 28)), (1.4, Z)).rot('pole', (0, Z), (.12, Z), (.4, (-1, 44, -11)), (1.0, (-1, 44, -11)), (1.4, Z)).rot('bell', (0, Z), (.2, (40, 0, 20)), (.45, (-34, 0, -14)), (.75, (20, 0, 8)), (1.1, (-8, 0, 0)), (1.4, Z)).pos('body', (0, Z), (.2, (0, -.6, 1.6)), (1.0, (0, -1, 1.2)), (1.4, Z))


# ------------------------------------------------------------------------------------------------ what he has flung off
def snuffer_bell():
    """The same thing, only that there is room in it for somebody. It is hollow, and from inside one sees that."""
    r = Rig('snuffer_bell', 128, seed=212, visible=(4, 5))
    root = r.bone('root')
    cone = root.bone('cone', (0, 0, 0))

    def ring(w, inner, bottom):
        def paint(f):
            f.material(PEWTER[1:6], grain=.7, fall=1.0, faces=['right', 'front', 'left', 'back', 'top'])
            for a in f.sides():
                for x in range(0, a.shape[1], 6):                                         # where the sheets are joined
                    a[:, x] = [mix(c, PEWTER[0], .45) for c in a[:, x]]
                a[-1, :] = [C(f.pick(BRASS[1:4])) for _ in range(a.shape[1])]
                a[0, :] = [mix(c, PEWTER[6], .4) for c in a[0, :]]
            f.speckle(BRASS[1:3], .05)
            f.frost(RIME[:3], .12, depth=2)
            f.bottom[:] = 0
            if inner:
                k = (f.w - inner) // 2
                f.top[k:f.d - k, k:f.w - k] = 0
        return paint
    cone.cube((-12, 0, -12), (24, 12, 24), ring(24, 18, True))
    cone.cube((-9, 11.9, -9), (18, 12, 18), ring(18, 12, False))
    cone.cube((-6, 23.8, -6), (12, 9, 12), ring(12, 6, False))
    cone.cube((-3, 32.7, -3), (6, 4, 6), ring(6, 0, False))

    def eye(f):
        f.material(BRASS[1:], grain=.5, fall=.6)
        for a in (f.front, f.back):
            a[1:3, 1:3] = 0
    cone.cube((-2, 36.4, -.5), (4, 4, 1), eye)
    r.anim('misc.idle', 1.0, True).wave('cone', (0, 0, 0))
    a = r.anim('misc.fall', 1.0, True)
    a.wave('cone', (0, 0, 5)).pos('root', (0, Z), (1, Z))
    a = r.anim('misc.shut', .6, HOLD)
    a.scale('cone', (0, ON), (.05, (1.1, .86, 1.1)), (.16, (.97, 1.06, .97)), (.3, (1.02, .98, 1.02)), (.45, ON), (.6, ON))
    a = r.anim('misc.lifted', .6, True)                                                   # somebody is getting out from under it
    a.rot('cone', (0, (9, 0, 2)), (.15, (11, 0, -1)), (.3, (9, 0, 2)), (.45, (12, 0, 0)), (.6, (9, 0, 2)))
    return r


CREATURES = {
    'wick_mouse': dict(
        name='Wick Mouse', rig=wick_mouse,
        voice={'ambient': ('Wick Mouse squeaks', loan('entity.bat.ambient', .35, 1.5)), 'hurt': ('Wick Mouse hurts', loan('entity.bat.hurt', .5, 1.5)), 'death': ('Wick Mouse goes out', loan('entity.bat.death', .5, 1.4))},
        sounds={'sniff': ('Wick Mouse sniffs', loan('entity.fox.sniff', .7, 1.8)), 'light': ('A candle catches', loan('item.flintandsteel.use', .4, 1.7), loan('item.firecharge.use', .15, 1.8)), 'miss': ('Wick Mouse misses', loan('block.candle.hit', .8, 1.4)),
                'warm': ('Wick Mouse warms its paws', loan('entity.fox.sleep', .5, 1.7)), 'singe': ('Something is singed', loan('block.candle.extinguish', .6, .7)), 'chase': ('Wick Mouse runs after its tail', loan('entity.rabbit.jump', .4, 1.8)),
                'puff': ('Wick Mouse blows', loan('entity.breeze.inhale', .2, 1.9)), 'out': ('Wick Mouse puts itself out', loan('block.candle.extinguish', 1, 1.3))},
        loot=[drop('enchanted_beeswax', 0, 1), drop('minecraft:string', 1, 1, chance=.08)],
        egg=('#ead198', [('#f3e2b6', 6), ('#cf9450', 3)], ([
            '................', '................', '..........oy....', '..........yo....', '..........k.....', '....ww..w.k.....', '....wrwwrwk.....', '.....wwww.k.....', '.....ewew.k.....', '.....wnww.k.....', '......wwwwk.....', '......wwww......',
            '......r..r......', '................', '................', '................'], dict(o='#e5a044', y='#fbe9b4', k='#5a493a', w='#f3e2b6', r='#cf9450', e='#2a1e17', n='#b0643f')))),
    'the_snuffer': dict(
        name='The Snuffer', rig=the_snuffer,
        voice={'ambient': ('The Snuffer breathes out', loan('entity.breeze.inhale', .35, .5)), 'hurt': ('The Snuffer rattles', loan('block.lantern.hit', 1, .6)), 'death': ('The Snuffer goes out', loan('block.lantern.break', 1, .5), loan('entity.breeze.death', .5, .6))},
        sounds={'raise': ('Metal is unhooked', loan('block.chain.step', 1, .6)), 'snuff': ('A light is put out', loan('block.candle.extinguish', 1, .6), loan('block.lantern.place', .7, .6)), 'fling': ('A bell flies', loan('item.trident.throw', 1, .5)),
                'hover': ('Something hangs overhead', loan('block.bell.resonate', .5, .6)), 'clap': ('A bell comes down', loan('block.anvil.land', .5, .6), loan('block.bell.use', .8, .5)), 'knock': ('Somebody knocks against a bell', loan('block.bell.use', .6, .8)),
                'scrape': ('A bell is lifted', loan('block.grindstone.use', .35, .6)), 'lift': ('A bell flies off', loan('item.trident.return', 1, .6)), 'recoil': ('The Snuffer shrinks from a light', loan('entity.breeze.hurt', .7, .6), loan('item.firecharge.use', .3, 1.4)),
                'relight': ('A light comes back', loan('item.firecharge.use', .35, 1.7)), 'grow': ('The Snuffer grows', loan('entity.breeze.charge', .35, .5)), 'swish': ('A pole swings', loan('entity.player.attack.sweep', .8, .7))},
        loot=[drop('minecraft:candle', 0, 2), drop('minecraft:iron_nugget', 0, 3), drop('minecraft:paper', 1, 1, chance=.08), drop('stormproof_wax_lantern', 1, 1, chance=.05)],
        egg=('#3f3732', [('#50463f', 6), ('#302926', 4)], ([
            '.......bb.......', '......pppp......', '.....pppppp.....', '....pppppppp....', '.....hhhhhh.....', '.....heheeh.....'.replace('heheeh', 'hehheh'), '.....ihhhhi.....', '......iiii......', '...ttttttttt....', '...t.tcct.tt....', '......cccc......', '......cycc......',
            '......cccc......', '......cycc......', '................', '................'], dict(b='#a98d56', p='#7a7669', h='#1c1817', e='#b9a16a', i='#a6bfc6', t='#decda3', c='#302926', y='#a98d56'))),
        spawns=(55, 1, 1), fear=10, tags=['frostbound:frost_legion']),
}
_round = CREATURES['the_snuffer']['loot'][2]['entries'][0]
_round['modifier'] = [{'type': 'minecraft:set_name', 'name': {'translate': 'item.frostbound.evening_round'}, 'target': 'item_name'},
                      {'type': 'minecraft:set_lore', 'lore': [{'translate': 'item.frostbound.evening_round.lore', 'color': 'gray', 'italic': True}], 'mode': 'replace_all'}]
ITEMS = {}
WORDS = {'wild.frostbound.snuffer.under': 'Knock five times, or crouch and lift it', 'entity.frostbound.snuffer_bell': "The Snuffer's Bell", 'item.frostbound.evening_round': 'Evening Round', 'item.frostbound.evening_round.lore': 'All out by ten. NOT the nine for the harbor. (Underlined twice.)'}
SEEN = dict(id='own_tail', title='Burning at Both Ends', text='Watch a Wick Mouse light a candle and then put itself out', icon='taper_candle_sapling')
TESTS = {'wild_waxwood_mouse': 900, 'wild_waxwood_mouse_no_way': 400, 'wild_waxwood_mouse_no_candle': 300, 'wild_waxwood_lights_death': 900, 'wild_waxwood_lights_unloaded': 900, 'wild_waxwood_lights_later': 100, 'wild_waxwood_relit': 600,
         'wild_waxwood_torch': 300, 'wild_waxwood_bell': 400, 'wild_waxwood_bell_miss': 300, 'wild_waxwood_bell_roof': 200, 'wild_waxwood_bell_dies': 300, 'wild_waxwood_bell_unloaded': 300, 'wild_waxwood_bell_friend': 300,
         'wild_waxwood_bell_light': 300, 'wild_waxwood_bell_player': 500}

THINGS = [snuffer_bell]


def make():
    for thing in THINGS:
        thing().bake().export(ASSETS)
