"""frozen_lantern_fjord: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py."""
from wildkit import *

LAND = 'frozen_lantern_fjord'
NONE, WHOLE = (0, 0, 0), (1, 1, 1)
HOLD = 'hold_on_last_frame'

HEMP = ramp('#6a5c44', '#86765a', '#a59372', n=5)
SNOW = ramp('#d3dcdc', '#e3e9e8', '#f0f3f2', n=4)
ICE = ramp('#6b828b', '#87a0a7', '#a5b9be', '#c3d1d3', '#dbe4e4', n=9)
GLASS = ramp('#3f7466', '#57907f', '#77ab98', '#a0c8b6', n=7)                            # bottle glass, as the floats of the nets are


def always(a, bone, size):
    return a.scale(bone, (0, size), (a.length, size))


def ball(bone, x, y, z):
    """The float: a ball of green glass in a net of hemp, its middle at x, y, z."""
    def glass(f):
        f.material(GLASS[1:6], grain=.6, fall=1.3)
        for n, side in enumerate(f.sides()):
            for r in range(side.shape[0]):
                for c in range(side.shape[1]):
                    if side.shape[1] > 2 and (r + c) % 4 == 0 or side.shape[1] > 2 and (r - c) % 4 == 0:
                        side[r, c] = mix(side[r, c], HEMP[3], .8)
        f.alpha(222)
        if f.w > 2:
            f.front[0, min(1, f.w - 1)] = C('#dcece2')
    bone.cube((x - 2, y - 2.5, z - 2), (4, 5, 4), glass, share='ball_a')
    bone.cube((x - 2.5, y - 2, z - 2), (5, 4, 4), glass, share='ball_b', inflate=-.02)
    bone.cube((x - 2, y - 2, z - 2.5), (4, 4, 5), glass, share='ball_c', inflate=-.04)
    bone.cube((x - .5, y + 2.2, z - .5), (1, 1, 1), lambda f: f.material(HEMP, grain=.6), share='knot')


# ------------------------------------------------------------------------------------------------------ bosun seal
FUR = ramp('#57524c', '#6d675f', '#857d72', '#9d9487', n=8)
BELLY = ramp('#a99f8f', '#c1b7a6', '#d3cab9', n=5)
WET = ramp('#1b1918', '#2a2725', '#3c3834', n=4)
BRASS = ramp('#7d6130', '#a3813f', '#c5a35a', n=5)
NOSE = (0, 8.6, -14.6)                                                                    # where the float sits when it looks up


def bosun_seal():
    """It has found a bosun's pipe, and with it the feeling that somebody has to keep order here."""
    r = Rig('bosun_seal', 128, seed=941, visible=(3, 3))
    root = r.bone('root')
    body = root.bone('body', (0, 0, 5))

    def fur(f, belly=.3):
        f.material(FUR[1:7], grain=.7, fall=.7)
        for side in (f.left, f.right, f.back, f.top):                                     # spots with soft edges, many on the back and few below
            spots = riglib._smooth(f.rng, *side.shape[:2], 2)
            for y in range(side.shape[0]):
                for x in range(side.shape[1]):
                    if spots[y, x] > .75 - .25 * (side is f.top) + .5 * y / f.h * (side is not f.top):
                        side[y, x] = mix(side[y, x], FUR[0], .6)
        low = max(1, int(round(f.h * belly)))
        for side in (f.left, f.right, f.front, f.back):
            for x in range(side.shape[1]):
                for y in range(f.h - low - int(f.rng.integers(0, 2)), f.h):
                    if y >= 0:
                        side[y, x] = mix(side[y, x], f.pick(BELLY[1:4]), .45 + .4 * (y - f.h + low + 1) / (low + 1))
        f.bottom[:] = [[f.pick(BELLY[:3]) for _ in range(f.w)] for _ in range(f.d)]
    body.cube((-5, 0, -2), (10, 8, 9), fur)
    rear = body.bone('rear', (0, 3, 6.5))
    rear.cube((-4, 0, 6.5), (8, 6, 6), fur)
    tail = rear.bone('tail', (0, 2, 12))
    tail.cube((-2.5, 0, 12), (5, 4, 3), fur)

    def web(f):
        f.material(FUR[:4], grain=.6, fall=.3)
        for x in (1, 3):
            for y in range(f.d):
                if x < f.w:
                    f.top[y, x] = mix(f.top[y, x], WET[2], .4)
        f.top[0, 1::2] = 0
        f.bottom[-1, 1::2] = 0
    for side, sx in (('r', -1), ('l', 1)):
        tail.bone(f'fin_{side}', (sx * 1.3, 1, 14.6), (0, sx * -16, 0)).cube((sx * 1.7 - 1.5, .4, 14.4), (3, 1, 6), web, mirror=sx > 0, share='fin')
    chest = body.bone('chest', (0, 3, 0), (-24, 0, 0))

    def front(f):
        fur(f, .25)
        for y in range(f.h):
            for x in range(1, f.w - 1):
                f.front[y, x] = mix(f.front[y, x], f.pick(BELLY[1:5]), .8 if 1 < x < f.w - 2 else .5)
    chest.cube((-4.5, .6, -7), (9, 8, 8), front)
    chest.cube((-3.5, .75, -9.6), (7, 8, 3), front)
    chest.cube((-4, 7.4, -9.9), (8, 1, 6), lambda f: f.material(HEMP, grain=.9), rot=(18, 0, 0), pivot=(0, 8, -7), inflate=.1)
    chest.cube((-4, 1.8, -10.2), (8, 6, 1), lambda f: [f.front.__setitem__((y, x), C(f.pick(HEMP[:2]))) for x in range(f.w) for y in (min(4, 5 - int(abs(x - 3.5) * 1.35)),) if y >= 0], inflate=-.3)
    pipe = chest.bone('pipe', (0, 4.6, -10))
    pipe.cube((-.5, 1.5, -10.6), (1, 3, 1), lambda f: f.material(BRASS, grain=.6, fall=.6), inflate=-.05)
    pipe.cube((-1, .4, -11.1), (2, 2, 2), lambda f: f.material(BRASS[1:], grain=.6, fall=.5), inflate=-.25)
    head = chest.bone('head', (0, 7, -8), (22, 0, 0))

    def face(f):
        fur(f, .2)
        for y in range(1, 6):                                                             # a pale mask, and in it the eyes, large and dark and wet
            for x in range(6):
                f.front[y, x] = mix(f.front[y, x], f.pick(BELLY[1:4]), .6)
        for side, near in ((f.right, f.d - 1), (f.left, 0)):
            step = -1 if side is f.right else 1
            for y in range(1, 5):
                side[y, near] = mix(side[y, near], f.pick(BELLY[1:4]), .5)
                side[y, near + step] = mix(side[y, near + step], f.pick(BELLY[1:3]), .3)
            for x in (near, near + step):
                side[1, x], side[2, x] = C(WET[0]), C(WET[1])
            side[1, near + step] = C('#8d8981')
        for x in (0, 5):
            f.front[1, x], f.front[2, x] = C(WET[0]), C(WET[1])
        for y in (1, 2):
            f.front[y, 1] = f.front[y, 4] = mix(f.front[y, 1], WET[2], .3)
    head.cube((-3, 6, -12.6), (6, 6, 6), face)

    def muzzle(f):
        f.material(BELLY[1:], grain=.6, fall=.5)
        f.stamp('front', 1, 0, ['nn'], dict(n=WET[0]))
        f.stamp('top', 1, f.d - 1, ['nn'], dict(n=WET[1]))
        for x, y in ((0, 1), (3, 1), (0, 2), (3, 2)):
            f.front[y, x] = mix(f.front[y, x], WET[2], .45)
    head.cube((-2, 6.4, -14.4), (4, 3, 2), muzzle)
    for sx in (-1, 1):

        def hairs(f):
            for y, out in ((0, 3), (2, 4)):
                for x in range(4):
                    if x < out:
                        f.front[y, x if sx > 0 else 3 - x] = f.back[y, 3 - x if sx > 0 else x] = C(BELLY[4] if (x + y) % 2 else BELLY[3])
        head.cube((1.8 if sx > 0 else -5.8, 6.2, -13.7), (4, 3, 0), hairs, rot=(0, sx * 24, sx * -10), pivot=(sx * 1.8, 7, -13.7))
    ball(head.bone('float', NOSE), NOSE[0], NOSE[1], NOSE[2] - 2.2)
    for side, sx in (('r', -1), ('l', 1)):
        arm = chest.bone(f'arm_{side}', (sx * 4, 2.6, -4.6), (24, sx * 18, sx * 43))
        arm.cube((-10.4 if sx < 0 else 3.4, 1.8, -6.6), (7, 1, 4), lambda f: (f.material(FUR[:5], grain=.6, fall=.3), f.top.__setitem__((slice(1, 4, 2), 0), C(WET[2]))), mirror=sx > 0, share='flipper')
    ball(root.bone('thrown', (0, 2.5, -20)), 0, 2.5, -20)
    moves_of_the_seal(r)
    return r


def place_of(r, pose, bone, point):
    """Where a point of a bone is when the body stands like this: so the float in the air begins and ends on the nose."""
    m = np.eye(4)
    chain, b = [], r.by_name[bone]
    while b:
        chain.append(b)
        b = r.by_name.get(b.parent) if b.parent else None
    for b in reversed(chain):
        p = pose.get(b.name, NONE)
        m = m @ riglib._around(b.pivot, [b.rot[i] + p[i] for i in range(3)])
    return (m @ np.array([*point, 1]))[:3]


UP = dict(chest=(-22, 0, 0), head=(-52, 0, 0))                                            # nose to the sky
MIDDLE = (NOSE[0], NOSE[1], NOSE[2] - 2.2)


def both(a, *keys):
    """The two flippers, the left one as in a mirror. keys: time, turn and move of the right one."""
    a.rot('arm_r', *[(t, turn) for t, turn, _ in keys]).rot('arm_l', *[(t, (turn[0], -turn[1], -turn[2])) for t, turn, _ in keys])
    return a.pos('arm_r', *[(t, move) for t, _, move in keys]).pos('arm_l', *[(t, (-move[0], move[1], move[2])) for t, _, move in keys])


OPEN, SHUT = ((-40, -29, -38), NONE), ((-8, -30, -68), (2, 0, -1.4))                       # clapping
HIDE, PEEP = ((66, -97, 0), (0, 4, -3.6)), ((66, -88, -4), (0, 1.6, -3.2))                 # before the eyes, and a little lower than before the eyes

MOUTH = (0, -2.4, -3.1)                                                                  # from its chest to there, for the pipe


def moves_of_the_seal(r):
    def act(name, long, loop=HOLD, held=NONE, thrown=NONE):
        a = r.anim(name, long, loop)
        return always(always(a, 'float', held), 'thrown', thrown)

    def off(pose):
        """How far 'thrown' has to be moved to be where the nose holds the float in this pose."""
        x, y, z = place_of(r, pose, 'head', MIDDLE)
        return float(x), float(y - 2.5), float(z + 20)

    a = act('misc.idle', 4.0, True)
    a.wave('body', (.8, 0, 0)).wave('chest', (1.6, 0, 0), phase=.05).wave('head', (-2, 0, 0), phase=.12).wave('tail', (2, 5, 0), cycles=2).wave('pipe', (4, 0, 0), phase=.2)
    a = act('misc.watch', 3.0, True)                                                      # in the stalls
    a.wave('chest', (2, 0, 0), base=(-8, 0, 0)).wave('tail', (0, 8, 0), cycles=2).wave('pipe', (5, 0, 0), phase=.2)

    a = act('misc.pipe', 2.0)                                                             # all hands on deck
    a.rot('chest', (0, NONE), (.3, (6, 0, 0)), (.7, (-20, 0, 0)), (1.7, (-23, 0, 0)), (2, NONE)).rot('head', (0, NONE), (.3, (34, 0, 0)), (.55, (38, 0, 0)), (.8, (20, 0, 0)), (1.2, (14, 0, 0)), (1.3, (22, 0, 0)), (1.7, (12, 0, 0)), (2, NONE))
    a.rot('pipe', (0, NONE), (.4, (-58, 0, 0)), (1.75, (-58, 0, 0)), (2, NONE)).pos('pipe', (0, NONE), (.4, MOUTH), (1.75, MOUTH), (2, NONE))
    a.scale('chest', (0, WHOLE), (.6, (1.06, 1.03, 1.03)), (1.7, (.97, 1, 1)), (2, WHOLE))

    # under the snow, where it has hidden it from the others. They all know where
    a = r.anim('misc.fetch', 2.6, HOLD)
    always(a, 'thrown', NONE)
    a.rot('chest', (0, NONE), (.3, NONE), (.6, (30, 0, 0)), (1.5, (32, 0, 0)), (2.1, UP['chest']), (2.6, UP['chest']))
    a.rot('head', (0, (0, 40, 0)), (.15, (0, -40, 0)), (.3, NONE), (.6, (16, 0, 0)), (.75, (16, 16, 0)), (.9, (18, -16, 0)), (1.05, (16, 16, 0)), (1.2, (18, -12, 0)), (1.5, (12, 0, 0)), (2.1, UP['head']), (2.6, UP['head']))
    both(a, (0, NONE, NONE), (.35, NONE, NONE), (.6, (0, 0, 24), NONE), (1.5, (0, 0, 26), NONE), (2.0, NONE, NONE), (2.6, NONE, NONE))
    a.scale('float', (0, NONE), (1.3, NONE), (1.31, (.5, .5, .5)), (1.5, WHOLE), (2.6, WHOLE)).rot('tail', (0, NONE), (.7, (0, 20, 0)), (.9, (0, -20, 0)), (1.1, (0, 20, 0)), (1.3, (0, -20, 0)), (1.6, NONE), (2.6, NONE))

    a = act('misc.balance', 3.0, held=WHOLE)                                              # it is never still for a moment; that is what makes it look so easy
    a.rot('chest', (0, UP['chest']), (.6, (-22, 0, 9)), (1.4, (-24, 0, -10)), (2.2, (-20, 0, 7)), (3, UP['chest'])).rot('head', (0, UP['head']), (.6, (-52, 0, -12)), (1.4, (-50, 0, 13)), (2.2, (-54, 0, -9)), (3, UP['head']))
    a.wave('float', (0, 0, 14), cycles=2, steps=8).rot('arm_r', (0, NONE), (.6, (0, 0, 18)), (1.4, NONE), (2.2, (0, 0, 14)), (3, NONE)).rot('arm_l', (0, NONE), (.6, NONE), (1.4, (0, 0, -18)), (2.2, NONE), (3, NONE)).wave('tail', (0, 12, 0), cycles=2)

    low, x, y, z = dict(chest=(6, 0, 0), head=(-60, 0, 0)), *off(UP)
    lx, ly, lz = off(low)
    a = r.anim('misc.toss', 2.2, HOLD)                                                    # up, once round, and there it is again
    a.scale('float', (0, WHOLE), (.5, WHOLE), (.51, NONE), (1.6, NONE), (1.61, WHOLE), (2.2, WHOLE)).scale('thrown', (0, NONE), (.5, NONE), (.51, WHOLE), (1.6, WHOLE), (1.61, NONE), (2.2, NONE))
    a.rot('chest', (0, UP['chest']), (.35, low['chest']), (.5, UP['chest']), (.7, (-30, 0, 0)), (1.6, UP['chest']), (1.75, (-10, 0, 0)), (2.2, UP['chest'])).rot('head', (0, UP['head']), (.35, low['head']), (.5, UP['head']), (.7, (-50, 0, 0)), (1.6, UP['head']), (1.75, (-60, 0, 0)), (2.2, UP['head']))
    a.pos('thrown', (0, (x, y, z)), (.5, (x, y, z)), (.7, (x, y + 21, z)), (.9, (x, y + 33, z)), (1.05, (x, y + 36, z)), (1.2, (x, y + 33, z)), (1.4, (x, y + 21, z)), (1.6, (x, y, z)), (2.2, (x, y, z)))
    a.rot('thrown', (0, NONE), (.5, NONE), (1.6, (720, 0, 0)), (2.2, (720, 0, 0)))
    a.rot('arm_r', (0, NONE), (.35, NONE), (.55, (0, 0, 40)), (1.5, (0, 0, 30)), (1.75, NONE), (2.2, NONE)).rot('arm_l', (0, NONE), (.35, NONE), (.55, (0, 0, -40)), (1.5, (0, 0, -30)), (1.75, NONE), (2.2, NONE))

    # a little too far to the left. A little too far to the right. And then
    slip = dict(chest=(-14, 0, 14), head=(-38, 0, 22))
    sx, sy, sz = off(slip)
    a = r.anim('misc.fumble', 2.6, HOLD)
    a.scale('float', (0, WHOLE), (1.7, WHOLE), (1.71, NONE), (2.6, NONE)).scale('thrown', (0, NONE), (1.7, NONE), (1.71, WHOLE), (2.1, WHOLE), (2.11, NONE), (2.6, NONE))
    a.rot('chest', (0, UP['chest']), (.4, (-22, 0, -16)), (.75, (-26, 0, 17)), (1.05, (-24, 0, -18)), (1.35, (-28, 0, 8)), (1.7, slip['chest']), (1.95, (4, 0, 10)), (2.1, (10, 0, 0)), (2.6, (4, 0, 0)))
    a.rot('head', (0, UP['head']), (.4, (-52, 0, -14)), (.75, (-50, 0, 16)), (1.05, (-46, 0, -20)), (1.35, (-50, 0, 10)), (1.7, slip['head']), (1.95, (8, 0, 8)), (2.1, (22, 0, 0)), (2.6, (24, 0, 0)))
    a.rot('float', (0, NONE), (.4, (0, 0, 40)), (.75, (0, 0, -44)), (1.05, (0, 0, 60)), (1.35, (0, 0, -30)), (1.7, (0, 0, -80)), (2.6, (0, 0, -80)))
    a.pos('thrown', (0, (sx, sy, sz)), (1.7, (sx, sy, sz)), (1.9, (sx * 1.2, sy * .6, sz - 2)), (2.1, (sx * 1.3, 0, sz - 3)), (2.6, (sx * 1.3, 0, sz - 3))).rot('thrown', (0, NONE), (1.7, NONE), (2.1, (-120, 0, 0)), (2.6, (-120, 0, 0)))
    a.rot('arm_r', (0, NONE), (.4, (0, 0, 40)), (.75, NONE), (1.05, (0, 0, 44)), (1.35, NONE), (1.8, (0, -50, 20)), (2.1, NONE), (2.6, NONE)).rot('arm_l', (0, NONE), (.4, NONE), (.75, (0, 0, -40)), (1.05, NONE), (1.35, (0, 0, -40)), (1.8, (0, 50, -20)), (2.1, NONE), (2.6, NONE))

    a = act('misc.silence', 2.4, True)                                                    # it looks at what is left of it, and does not move
    a.rot('chest', (0, (4, 0, 0)), (2.4, (4, 0, 0))).rot('head', (0, (24, 0, 0)), (2.4, (24, 0, 0)))

    a = act('misc.shame', 3.4)                                                            # and then it is not here
    a.rot('chest', (0, (4, 0, 0)), (.5, (4, 0, 0)), (1.1, (24, 0, 0)), (2.8, (25, 0, 0)), (3.4, NONE)).rot('head', (0, (24, 0, 0)), (.5, (24, 0, 0)), (1.1, (8, 0, 0)), (1.9, (8, 0, 0)), (2.1, (0, 0, 14)), (2.5, (0, 0, 14)), (2.7, (8, 0, 0)), (3.4, NONE))
    both(a, (0, NONE, NONE), (.7, (0, 0, 20), NONE), (1.2, *HIDE), (1.9, *HIDE), (2.1, *PEEP), (2.5, *PEEP), (2.7, *HIDE), (3.0, *HIDE), (3.4, NONE, NONE))

    a = act('misc.clap', 2.0)                                                             # flat and loud, as wet flippers are
    keys = [(0, NONE, NONE), (.25, *OPEN)]
    for k in range(5):
        keys += [(.37 + k * .28, *SHUT), (.49 + k * .28, *OPEN)]
    both(a, *keys, (2, NONE, NONE)).rot('chest', (0, (-8, 0, 0)), (.25, (-30, 0, 0)), (1.65, (-30, 0, 0)), (2, (-8, 0, 0)))
    a.wave('body', (1.5, 0, 0), cycles=7, steps=4)
    a = act('misc.clap_once', 1.0)                                                        # once. In the middle of the silence
    both(a, (0, NONE, NONE), (.25, *OPEN), (.42, *SHUT), (.6, *SHUT), (.75, *OPEN), (1, NONE, NONE))
    a.rot('chest', (0, (-8, 0, 0)), (.25, (-30, 0, 0)), (.75, (-30, 0, 0)), (1, (-8, 0, 0)))

    a = r.anim('misc.bow', 2.0, HOLD)                                                     # it lets the float roll off its nose and does not even look where to
    always(a, 'thrown', NONE).scale('float', (0, WHOLE), (.7, WHOLE), (.75, NONE), (2, NONE))
    a.rot('chest', (0, UP['chest']), (.3, (-26, 0, 0)), (.7, (26, 0, 0)), (1.3, (26, 0, 0)), (1.8, NONE), (2, NONE)).rot('head', (0, UP['head']), (.3, UP['head']), (.7, (12, 0, 0)), (1.3, (12, 0, 0)), (1.8, NONE), (2, NONE))
    a.rot('arm_r', (0, NONE), (.7, (0, 0, 46)), (1.3, (0, 0, 46)), (1.8, NONE), (2, NONE)).rot('arm_l', (0, NONE), (.7, (0, 40, 0)), (1.3, (0, 40, 0)), (1.8, NONE), (2, NONE))


# -------------------------------------------------------------------------------------------------- the figurehead
OAK = ramp('#4b4137', '#605346', '#766857', '#8b7c69', '#a0917e', n=9)                   # wood that has been out in salt and frost for a long time
TIMBER = ramp('#38312b', '#4b4138', '#5f5347', '#736656', n=7)
ROBE = ramp('#566a5d', '#6c8172', '#839786', n=5)                                         # what is left of the green paint
GILT = ramp('#6b5a34', '#8a7443', '#a68d57', n=4)
HOLLOW = ramp('#0e0f0f', '#191a19', '#262725', n=3)


def rime(f, much=.5, deep=2, faces=None):
    for face in faces or ('front', 'right', 'left', 'back'):
        side = getattr(f, face)
        low = riglib._smooth(f.rng, 1, side.shape[1], 2)[0]
        for x in range(side.shape[1]):
            for y in range(min(side.shape[0], max(0, int(round(deep * much + low[x]))))):
                if side[y, x, 3]:
                    side[y, x] = mix(side[y, x], f.pick(SNOW[:3]), .85 - .2 * y)
    if faces is None:
        lie = riglib._smooth(f.rng, f.d, f.w, 2)
        for y in range(f.d):
            for x in range(f.w):
                if f.top[y, x, 3]:
                    f.top[y, x] = mix(f.top[y, x], f.pick(SNOW), min(1, max(0, much + .3 + lie[y, x] * .3)))


def carved(f, pal=OAK, paint=0.0):
    """Wood with its grain upright, checked by the frost, and here and there the paint is still on it."""
    f.material(pal[1:8] if len(pal) > 7 else pal, grain=.7, fall=.9, streak=.8)
    for side in f.sides():
        h, w = side.shape[:2]
        left = riglib._smooth(f.rng, h, w, 2) * .45 + riglib._smooth(f.rng, 1, w, 1) * .75     # and it goes in streaks, as the grain does
        for y in range(h):
            for x in range(w):
                if paint and left[y, x] > .55 - paint:
                    side[y, x] = mix(side[y, x], f.pick(ROBE), .78)
        for _ in range(max(1, w // 5)):                                                   # cracks run with the grain
            x, y = int(f.rng.integers(0, w)), int(f.rng.integers(0, max(1, h - 3)))
            for k in range(int(f.rng.integers(2, max(3, h // 2 + 1)))):
                if y + k < h:
                    side[y + k, x] = mix(side[y + k, x], TIMBER[0], .55)


def folds(f, paint=.5, hem=False):
    """A robe as a carver makes it: deep furrows from the belt down."""
    carved(f, OAK, paint)
    for side in f.sides():
        h, w = side.shape[:2]
        for x in range(w):
            deep = (x * 5 + 2) % 7
            for y in range(h):
                if deep in (0, 1):
                    side[y, x] = mix(side[y, x], TIMBER[1], .42 if deep == 0 else .2)
                elif deep == 4:
                    side[y, x] = mix(side[y, x], OAK[8], .32)
        if hem:
            for x in range(w):
                side[h - 2, x] = mix(side[h - 2, x], f.pick(GILT), .75 if (x * 3) % 5 else .3)


def drop_of_ice(f):
    f.material(ICE[4:], grain=.5, fall=-1.1).alpha(206)


def the_figurehead():
    """She stood at the bow of the Constance and looked ahead. When there was fog she sang, so that they heard on shore where the ship was. The planks behind her are all there is of it now."""
    r = Rig('the_figurehead', 128, seed=953, visible=(5, 4))
    root = r.bone('root')
    hull = root.bone('hull', (0, 0, 2))

    def floe(f):
        f.material(ICE[2:8], grain=.8, fall=1.2)
        rime(f, .5, 1)
        f.alpha(212)
        f.top[..., 3] = 255
    hull.cube((-7, 0, -6), (14, 3, 15), floe)                                              # the floe she is frozen to, and slides about on
    hull.cube((-5, 0, -9), (9, 2, 4), floe, rot=(0, 9, 0), pivot=(0, 0, -6))
    hull.cube((-4, 0, 8), (9, 2, 4), floe, rot=(0, -12, 0), pivot=(0, 0, 9))

    stem = hull.bone('stem', (0, 2, 6), (9, 0, 0))                                         # the timber she was bolted to, broken off at both ends
    stem.cube((-1.5, 1.5, 4), (3, 17, 4), lambda f: carved(f, TIMBER))
    stem.cube((-1.5, 18.2, 3.4), (3, 16, 4), lambda f: (carved(f, TIMBER), rime(f, .4)), inflate=-.05)
    stem.cube((-2, 14, 3.2), (4, 2, 5), lambda f: f.material(ramp('#33302d', '#4a4440', '#5b4a3c', n=5), grain=.8), inflate=.1)
    sprit = stem.bone('sprit', (0, 33, 5), (-20, 0, 0))
    sprit.cube((-1.5, 31.6, -9), (3, 3, 17), lambda f: (carved(f, TIMBER), rime(f, .7, 1), f.front.__setitem__((slice(None), slice(None)), C(OAK[7]))))
    sprit.cube((-2, 31.1, -5), (4, 4, 2), lambda f: f.material(HEMP[:4], grain=.9), inflate=.05)
    for n, (x, z, long) in enumerate(((-1, -8, 5), (1, -3.5, 3), (-.4, 1.5, 4))):
        sprit.cube((x - .5, 32 - long, z - .5), (1, long, 1), drop_of_ice, share=f'ice_{long}', inflate=-.1)

    for side, sx in (('r', -1), ('l', 1)):                                                # the bow on both sides of her, plank over plank, torn off where it went down
        wing = stem.bone(f'wing_{side}', (sx * 1.4, 16, 6), (0, sx * -34, 0))
        for n, (y, long, tall) in enumerate(((5, 7, 5), (9.4, 10, 5), (13.8, 13, 5), (18.2, 11, 5), (22.6, 12, 5), (27, 8, 4))):
            if sx > 0:
                long = (8, 9, 11, 13, 10, 6)[n]

            def plank(f, n=n, long=long):
                f.material(TIMBER[1:6], grain=.7, fall=.9)
                for a in (f.front, f.back):                                                # its grain lies along it, and at the end it is splintered
                    for y_ in range(a.shape[0]):
                        tone = f.pick(TIMBER[1:6])
                        for x_ in range(a.shape[1]):
                            a[y_, x_] = mix(a[y_, x_], tone, .5)
                            if (y_ + n) % 4 == 3:
                                a[y_, x_] = mix(a[y_, x_], TIMBER[0], .3)
                    for y_ in range(a.shape[0]):
                        cut = int((y_ * 7 + n * 5) % 4)
                        for q in range(cut):
                            a[y_, (0 if (a is f.front) == (sx < 0) else a.shape[1] - 1) + (q if (a is f.front) == (sx < 0) else -q)] = 0
                    for x_ in (2, a.shape[1] - 3):
                        if 0 < x_ < a.shape[1] - 1:
                            a[1, x_] = C('#3a3532')
                for a in (f.left, f.right):
                    a[:] = 0
                for x_ in range(f.w):
                    if (x_ < 3) if sx < 0 else (x_ > f.w - 4):
                        f.top[0, x_] = f.bottom[0, x_] = 0
                rime(f, .5 if n > 2 else .3, 1, ('front', 'back'))
                f.top[:] = np.where(f.top[..., 3:] > 0, np.array([C(f.pick(SNOW[:3])) for _ in range(f.w)], np.uint8)[None], 0)
            at = (-1.4 - long if sx < 0 else 1.4, y, 5.4 + .45 * (n % 2))
            wing.cube(at, (long, tall, 1), plank, rot=(-5, 0, sx * (2.5 * n - 4)), pivot=(sx * 1.4, y, 6))
            if n in (2, 4):
                for q, (far, drop_) in enumerate(((.45, 4), (.72, 6))):
                    wing.cube((sx * (1.4 + long * far) - .5, y + .6 - drop_ + (sx * sx) * long * far * .02, 5.4), (1, drop_, 1), drop_of_ice, share=f'ice_{drop_}', inflate=-.12, rot=(0, 0, sx * (2.5 * n - 4)), pivot=(sx * 1.4, y, 6))

    figure = hull.bone('figure', (0, 3, 2), (12, 0, 0))
    figure.cube((-4.5, 2.2, -3.4), (9, 8, 8), lambda f: folds(f, .6, hem=True))
    figure.cube((-5.5, 3.2, -4.9), (11, 3, 3), lambda f: (carved(f, OAK), [getattr(f, s).__setitem__((1, 1), C(GILT[1])) for s in ('left', 'right')]))    # the scroll she grows out of, as broad as she is
    figure.cube((-4, 10, -3), (8, 7, 7), lambda f: folds(f, .65))
    figure.cube((-4.1, 9.4, -3.2), (8, 1, 7), lambda f: f.material(GILT, grain=.9), inflate=.12)
    figure.cube((-4.5, 16.4, -2.8), (9, 6, 7), lambda f: (carved(f, OAK, .6), rime(f, .5, 1)))
    figure.cube((-5.4, 13.8, -2), (3, 8, 5), lambda f: folds(f, .5), share='upper_arm', inflate=.05)
    figure.cube((2.4, 13.8, -2), (3, 8, 5), lambda f: folds(f, .5), share='upper_arm', mirror=True, inflate=.05)
    sleeves = figure.bone('sleeves', (0, 15.4, -2.6))                                      # arms folded, hands in the sleeves
    sleeves.cube((-5, 13.4, -5.4), (10, 4, 4), lambda f: (folds(f, .6), rime(f, .5, 1)))
    for x, long in ((-4.2, 4), (-2.4, 2), (3.6, 5), (1.8, 3)):
        sleeves.cube((x - .5, 13.8 - long, -4.6), (1, long, 1), drop_of_ice, share=f'ice_{long}', inflate=-.12)
    figure.cube((-2, 22, -1.6), (4, 2, 4), lambda f: carved(f, OAK))
    head = figure.bone('head', (0, 23, .4), (-13, 0, 0))

    def face(f):
        carved(f, OAK)
        for y in range(1, f.h):
            for x in range(f.w):
                f.front[y, x] = mix(f.front[y, x], OAK[6], .35)
        for x in (0, 1, 4, 5):                                                            # the brow throws a shadow; the paint of the eyes is long gone
            f.front[2, x] = mix(f.front[2, x], TIMBER[0], .75)
        f.stamp('front', 1, 3, ['e..e'], dict(e='#6d8578'), glow='e')
        f.stamp('front', 1, 2, ['h..h'], dict(h=HOLLOW[0]))
        for y, x in ((2, 2), (3, 2), (4, 2), (4, 3)):                                     # the ridge of the nose, and a crack that runs past it
            f.front[y, x] = mix(f.front[y, x], OAK[8], .4)
        for y, x in ((0, 4), (1, 4), (4, 4), (5, 5), (6, 5)):
            f.front[y, x] = mix(f.front[y, x], TIMBER[0], .7)
        for x in (2, 3):
            f.front[5, x] = mix(f.front[5, x], TIMBER[1], .55)
        for y in range(4, f.h):
            f.front[y, 0] = mix(f.front[y, 0], f.pick(SNOW[:2]), .5)
    head.cube((-3, 23, -3.4), (6, 7, 6), face)

    def hair(f):
        carved(f, TIMBER)
        for side in f.sides():                                                            # it lies in waves, as if there were still a wind
            for y in range(side.shape[0]):
                for x in range(side.shape[1]):
                    if (y + int(round(1.3 * np.sin(x * 1.1)))) % 3 == 0:
                        side[y, x] = mix(side[y, x], OAK[7], .42)
        rime(f, .4, 1)
    head.cube((-3.5, 22, -1.4), (7, 9, 5), hair, inflate=.04)
    head.cube((-3.5, 29, -3.8), (7, 2, 4), hair, inflate=.1)
    locks = head.bone('locks', (0, 27, 3.4), (26, 0, 0))
    locks.cube((-3, 17.4, 3), (6, 10, 2), hair)
    head.cube((-3.8, 28.2, -4.2), (8, 1, 8), lambda f: f.material(GILT, grain=1.0), inflate=.08)
    moves_of_the_figurehead(r)
    return r


def moves_of_the_figurehead(r):
    a = r.anim('misc.idle', 5.0, True)                                                    # as if there were water under her
    a.wave('hull', (1.6, 0, 0)).wave('hull', (1.6, 0, 2.2), phase=.0).wave('figure', (1.2, 0, 0), phase=.15).wave('head', (-1.5, 0, 0), phase=.25).wave('wing_r', (0, 2.5, 0), phase=.2).wave('wing_l', (0, -2.5, 0), phase=.2)

    a = r.anim('attack.ram', .7, HOLD)                                                    # bow first
    a.rot('hull', (0, NONE), (.24, (-14, 0, 0)), (.36, (20, 0, 0)), (.46, (17, 0, 0)), (.7, NONE)).pos('hull', (0, NONE), (.24, (0, .6, 2)), (.36, (0, .4, -7)), (.7, NONE))
    a.rot('wing_r', (0, NONE), (.24, (0, -14, 0)), (.38, (0, 20, 0)), (.7, NONE)).rot('wing_l', (0, NONE), (.24, (0, 14, 0)), (.38, (0, -20, 0)), (.7, NONE))

    # three notes, each higher than the last. The planks open as if there were a whole ship behind her
    a = r.anim('attack.song', 2.2, HOLD)
    a.rot('head', (0, NONE), (.2, (-16, 0, 0)), (.6, (-8, -6, 0)), (.8, (-22, 6, 0)), (1.2, (-11, 0, 0)), (1.4, (-32, 0, 0)), (2.0, (-34, 0, 0)), (2.2, (-24, 0, 0)))
    a.rot('figure', (0, NONE), (.2, (-6, 0, 0)), (.8, (-10, 0, 0)), (1.4, (-15, 0, 0)), (2.2, (-11, 0, 0)))
    a.rot('wing_r', (0, NONE), (.3, (0, 8, 0)), (.9, (0, 16, 0)), (1.5, (0, 32, 0)), (2.2, (0, 30, 0))).rot('wing_l', (0, NONE), (.3, (0, -8, 0)), (.9, (0, -16, 0)), (1.5, (0, -32, 0)), (2.2, (0, -30, 0)))
    a.rot('hull', (0, NONE), (.4, (0, 0, 3)), (1.0, (0, 0, -4)), (1.6, (-5, 0, 2)), (2.2, (-3, 0, 0))).rot('locks', (0, NONE), (1.5, (14, 0, 0)), (2.2, (10, 0, 0)))

    # the deck goes to one side, stands there for a moment, and goes to the other, farther
    a = r.anim('attack.roll', 3.0, HOLD)
    a.rot('hull', (0, (-3, 0, 0)), (.35, (-3, 0, 19)), (.95, (-3, 0, 21)), (1.25, NONE), (1.65, (-3, 0, -25)), (2.35, (-3, 0, -28)), (2.8, (-3, 0, 0)), (3, (-3, 0, 0)))
    a.pos('hull', (0, NONE), (.35, (0, 1.6, 0)), (.95, (0, 1.8, 0)), (1.25, NONE), (1.65, (0, 2.4, 0)), (2.35, (0, 2.6, 0)), (2.8, NONE), (3, NONE))
    a.rot('figure', (0, (-11, 0, 0)), (.45, (-10, 0, -8)), (1.05, (-10, 0, -8)), (1.8, (-10, 0, 11)), (2.45, (-10, 0, 11)), (3, (-11, 0, 0))).rot('head', (0, (-24, 0, 0)), (.55, (-24, 0, -9)), (1.1, (-24, 0, -9)), (1.9, (-24, 0, 12)), (2.5, (-24, 0, 12)), (3, (-24, 0, 0)))
    a.rot('wing_r', (0, (0, 30, 0)), (.5, (0, 38, 0)), (1.8, (0, 20, 0)), (3, (0, 30, 0))).rot('wing_l', (0, (0, -30, 0)), (.5, (0, -20, 0)), (1.8, (0, -38, 0)), (3, (0, -30, 0))).rot('locks', (0, (10, 0, 0)), (3, (10, 0, 0)))

    # up the front of the sea and down behind it
    a = r.anim('attack.breaker', 1.5, HOLD)
    a.rot('hull', (0, (-3, 0, 0)), (.55, (-27, 0, 0)), (.8, (-30, 0, 0)), (.95, (16, 0, 0)), (1.1, (12, 0, 0)), (1.5, (6, 0, 13)))
    a.pos('hull', (0, NONE), (.55, (0, 4.4, 1)), (.8, (0, 5, 1)), (.95, (0, .6, -4)), (1.1, NONE), (1.5, (0, .6, 0)))
    a.rot('figure', (0, (-11, 0, 0)), (.8, (-16, 0, 0)), (.98, (10, 0, 0)), (1.5, (6, 0, 0))).rot('head', (0, (-24, 0, 0)), (.8, (-30, 0, 0)), (1.0, (12, 0, 0)), (1.5, (14, 0, 0))).rot('locks', (0, (10, 0, 0)), (.8, (24, 0, 0)), (1.05, (-14, 0, 0)), (1.5, NONE))
    a.rot('wing_r', (0, (0, 30, 0)), (.8, (0, 40, 0)), (.98, (0, -6, 0)), (1.5, NONE)).rot('wing_l', (0, (0, -30, 0)), (.8, (0, -40, 0)), (.98, (0, 6, 0)), (1.5, NONE))

    # aground. She heels over and cannot get off
    a = r.anim('misc.aground', 3.4, HOLD)
    a.rot('hull', (0, (6, 0, 13)), (.5, (6, 0, 15)), (.75, (3, 0, 9)), (1.0, (6, 0, 15)), (1.6, (6, 0, 15)), (1.85, (2, 0, 7)), (2.1, (6, 0, 14)), (2.7, (6, 0, 14)), (2.95, (-6, 0, -5)), (3.2, (0, 0, 2)), (3.4, NONE)).pos('hull', (0, (0, .6, 0)), (2.7, (0, .6, 0)), (3.2, NONE), (3.4, NONE))
    a.rot('figure', (0, (6, 0, 0)), (2.7, (7, 0, 0)), (3.4, NONE)).rot('head', (0, (14, 0, 0)), (1.2, (18, -8, 0)), (2.4, (18, 8, 0)), (3.4, NONE)).rot('wing_r', (0, NONE), (.75, (0, 8, 0)), (1.0, NONE), (1.85, (0, 10, 0)), (2.1, NONE), (3.4, NONE)).rot('wing_l', (0, NONE), (.75, (0, -8, 0)), (1.0, NONE), (1.85, (0, -10, 0)), (2.1, NONE), (3.4, NONE))


# ---------------------------------------------------------------------------------------------------- the breaker
SEA = ramp('#3d5650', '#4f6b64', '#668279', '#85a096', n=7)
FOAM = ramp('#b9c7c0', '#d2dbd5', '#e6ebe6', n=4)


def breaker():
    """A sea, though there is none here: gray and green, half water and half ice, five blocks wide. Where it is about to break one can see through it."""
    r = Rig('breaker', 256, seed=967, visible=(6, 3))
    root = r.bone('root')

    def water(alpha, foam=0):
        def paint(f):
            f.material(SEA[1:6], grain=.7, fall=-1.0, streak=.6)
            for side in (f.front, f.back):
                rise = riglib._smooth(f.rng, 1, side.shape[1], 5)[0]
                for x in range(side.shape[1]):
                    for y in range(side.shape[0]):
                        if (y + int(round(rise[x] * 2 + x * .15))) % 6 == 0:
                            side[y, x] = mix(side[y, x], SEA[6], .5)
            f.alpha(alpha)
            if foam:                                                                      # it breaks up into streaks, with soft edges
                for side in f.sides():
                    rise = riglib._smooth(f.rng, 1, side.shape[1], 3)[0]
                    for x in range(side.shape[1]):
                        far = foam + rise[x] * 1.3
                        for y in range(side.shape[0]):
                            if y < far:
                                side[y, x] = mix(side[y, x], f.pick(FOAM), max(.35, min(.95, 1.1 - y / (far + 1.5))))
                                side[y, x, 3] = 236
                lace = riglib._smooth(f.rng, f.d, f.w, 3)
                for y in range(f.d):
                    for x in range(f.w):
                        f.top[y, x] = mix(f.top[y, x], f.pick(FOAM), max(.25, min(.95, .72 + lace[y, x] * .35)))
                        f.top[y, x, 3] = 236
        return paint
    back = root.bone('back', (0, 0, 6))
    back.cube((-38, -4, 6), (76, 14, 9), water(196), inflate=-.02)
    wall = root.bone('wall', (0, 0, 2))
    for n, (x, w, up, z) in enumerate(((-40, 8, 13, .9), (-32, 9, 17, .3), (-23, 8, 21, -.2), (-15, 10, 25, -.6), (-5, 11, 28, -.9), (6, 9, 26, -.5), (15, 9, 22, 0), (24, 8, 18, .4), (32, 8, 14, .8))):
        part = wall.bone(f'part_{n}', (x + w / 2, 0, 2))
        part.cube((x, -4, z), (w, up, 7), water(204))
        lip = part.bone(f'lip_{n}', (x + w / 2, up - 5, 3), (24, 0, 0))
        lip.cube((x + .4, up - 6, z - 1.6), (w - 1, 5, 6), water(214, 2), inflate=.06)
        lip.cube((x + .9, up - 5.6, z - 4.6), (w - 2, 3, 4), water(224, 2), rot=(26, 0, 0), pivot=(x, up - 4, z - 1))
    foot = root.bone('foot', (0, 0, -3))

    def scum(f):
        f.material(FOAM, grain=.8, fall=.6)
        f.alpha(232)
    for n, (x, w, up, z) in enumerate(((-38, 9, 2, -1.4), (-30, 12, 4, -3), (-19, 8, 3, -1.8), (-12, 14, 5, -3.6), (1, 10, 3, -2.2), (10, 13, 4, -3.3), (22, 8, 3, -1.6), (29, 10, 2, -2.6))):
        foot.cube((x, -2 - .15 * (n % 3), z), (w, up + 1, 5), scum, rot=(0, (n * 37) % 11 - 5, 0), pivot=(x + w / 2, 0, z + 3))
        if n % 2:
            foot.cube((x + 2, -2.4 - .15 * (n % 3), z - 2), (w - 5, up - 1, 3), scum, rot=(0, (n * 23) % 13 - 6, 0), pivot=(x + w / 2, 0, z))

    a = r.anim('misc.idle', .8, True)
    for n in range(9):
        a.wave(f'part_{n}', (3, 0, 0), phase=n * .14).wave(f'part_{n}', (0, .9, 0), channel='position', phase=n * .14).wave(f'lip_{n}', (9, 0, 0), phase=.15 + n * .14)
    a.wave('foot', (0, 1.2, 0), channel='position', phase=.4).wave('back', (0, 1, 0), channel='position', phase=.1)
    a = r.anim('misc.rise', .3, HOLD)
    a.scale('root', (0, (.9, .05, .7)), (.3, WHOLE))
    a = r.anim('misc.run_out', .7, HOLD)                                                  # and then it was only snow
    a.scale('root', (0, WHOLE), (.35, (1.02, .45, 1.3)), (.7, (1.04, .02, 1.6)))
    for n in range(9):
        a.rot(f'lip_{n}', (0, NONE), (.3, (40, 0, 0)), (.7, (50, 0, 0)))
    return r


THINGS = {'breaker': breaker}


# ----------------------------------------------------------------------------------------------------------- things
def glass_float():
    rows = ['................', '......hh........', '......hHh.......', '.....gHgHgg.....', '...ggHgggHggg...', '...gHwggggHgg...', '..gHwwgggggHgg..', '..Hgwggggggg.H..', '..gHgggggggHgd..', '..ggHgggggHggd..',
            '...gghggghgdd...', '...dgghghgddd...', '....ddghgddd....', '......dhd.......', '................', '................']
    img, rng = np.zeros((16, 16, 4), np.uint8), np.random.default_rng(5)
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            tone = max(0, min(4, 4 - (x + y - 8) // 4))
            pick = dict(g=GLASS[1 + tone], d=GLASS[1], w='#cfe3d8', h=HEMP[2], H=HEMP[3], **{'.': None}).get(c)
            if c == '.' and row[max(0, x - 1)] != '.' and x < 15 and row[x + 1] == 'H':
                pick = GLASS[2]
            if pick is not None:
                img[y, x] = mix(pick, '#ffffff' if rng.random() < .5 else '#000000', .05)
    return Image.fromarray(img)


def nameboard():
    """Of her ship. Somebody who has come far for it can write another name on it."""
    key, pool = 'item.frostbound.nameboard', drop('minecraft:name_tag', 1, 1, chance=.06)
    pool['entries'][0]['modifier'] = [{'type': 'minecraft:set_name', 'target': 'item_name', 'name': {'translate': key}},
                                      {'type': 'minecraft:set_lore', 'mode': 'append', 'lore': [{'translate': key + '.lore', 'color': 'gray', 'italic': True}]}]
    return pool


BLANK = '................'
CREATURES = {
    'bosun_seal': dict(
        name='Bosun Seal', rig=bosun_seal,
        voice={'ambient': ('Bosun Seal barks', loan('entity.wolf_big.ambient', .35, .7)), 'hurt': ('Bosun Seal hurts', loan('entity.turtle.hurt', .8, .7)), 'death': ('Bosun Seal dies', loan('entity.turtle.death', .8, .7))},
        sounds={'pipe': ('All hands are piped', loan('block.note_block.flute', .8, 1.6)), 'dig': ('Somebody digs in the snow', loan('block.snow.break', .6, .9)), 'toss': ('A float is tossed', loan('entity.snowball.throw', .4, 1.2)),
                'catch': ('A float is caught', loan('block.glass.hit', .4, 1.6)), 'clap': ('Flippers clap', loan('entity.cod.flop', .9, .9), loan('entity.player.attack.weak', .3, 1.3)),
                'smash': ('A glass float breaks', loan('block.glass.break', .9, 1.2)), 'whimper': ('Somebody is ashamed', loan('entity.wolf.whine', .4, .8)), 'galumph': ('Bosun Seal flops along', loan('entity.turtle.shamble', .5, .9))},
        loot=[drop('minecraft:cod', 0, 2), drop('minecraft:leather', 0, 1), drop('glass_float', 1, 1, chance=.12)],
        egg=('#857d72', [('#57524c', 7), ('#9d9487', 5)], ([
            BLANK, '......gg........', '.....gGGg.......', '.....gGGg.......', '......gg........', '......nn........', '....k.mm.k......', '.....mmmm.......', '....hhhhhhh.....', '...bbbybbbb.....', '...bbbybbbbb....', '...bbbbbbbbb....', '....bbbbbbb.....', BLANK, BLANK, BLANK],
            dict(g=GLASS[2], G=GLASS[4], n=WET[0], m=BELLY[3], k=WET[0], h=HEMP[2], b=BELLY[2], y=BRASS[3])))),
    'the_figurehead': dict(
        name='The Figurehead', rig=the_figurehead,
        voice={'ambient': ('Timber creaks', loan('entity.creaking.sway', .8, .6)), 'hurt': ('Old timber splits', loan('block.wood.break', .8, .6), loan('entity.creaking.sway', .8, .8)), 'death': ('The Figurehead goes down', loan('entity.zombie.break_wooden_door', .7, .5))},
        sounds={'song': ('Somebody sings through the fog', loan('block.note_block.flute', 1, .75), loan('block.amethyst_block.chime', 1, .5)), 'heel': ('The deck heels over', loan('entity.creaking.activate', .8, .5), loan('block.wood.step', 1, .5)),
                'wave': ('A sea breaks', loan('entity.generic.splash', .9, .5), loan('entity.breeze.slide', .7, .5)), 'wash': ('Somebody is washed away', loan('entity.player.splash.high_speed', .6, .8)), 'ram': ('A bow strikes', loan('entity.zombie.attack_wooden_door', .5, .7)),
                'aground': ('A keel runs aground', loan('entity.creaking.sway', 1, .5), loan('block.gravel.break', .8, .5)), 'silence': ('The song breaks off', loan('block.wood.break', 1, .8)), 'glide': ('Something slides over the ice', loan('block.wood.step', .3, .6))},
        loot=[drop('minecraft:dark_oak_planks', 0, 2), drop('minecraft:string', 0, 2), nameboard()],
        egg=('#65584a', [('#8f8170', 6), ('#3f362e', 6)], ([
            BLANK, BLANK, '......gggg......', '.....hhhhhh.....', '.....hwwwwh.....', '..t..hdwwdh..t..', '..tt.hwwwwh.tt..', '..ttt.wwww.ttt..', '..tttrrrrrrttt..', '..ttrrrrrrrrtt..', '...tssssssssti..', '...irrrrrrrr.i..', '...i.rrrrrr.....', '.....yyyyyy.....', BLANK, BLANK],
            dict(g=GILT[2], h=TIMBER[4], w=OAK[7], d=HOLLOW[0], t=TIMBER[2], r=ROBE[2], s=OAK[5], i=ICE[7], y=GILT[2]))),
        spawns=(50, 1, 1), fear=12),
}
ITEMS = {'glass_float': dict(name='Glass Float', picture=glass_float, desc='Bosun Seals know what to do with it')}
WORDS = {'entity.frostbound.breaker': 'Breaker', 'item.frostbound.nameboard': 'Nameboard of the Constance', 'item.frostbound.nameboard.lore': 'She was to bring them home'}
SEEN = dict(id='slow_clap', title='Slow Clap', text='Be there when a Bosun Seal performs with a glass float', icon='glass_float')
TESTS = {'wild_fjord_show': 1500, 'wild_fjord_show_falls': 1500, 'wild_fjord_show_alone': 200, 'wild_fjord_show_no_way': 200, 'wild_fjord_show_broken_off': 600, 'wild_fjord_ticket': 700,
         'wild_fjord_song_sweeps': 700, 'wild_fjord_song_holds': 700, 'wild_fjord_song_wall': 700, 'wild_fjord_song_edge': 700, 'wild_fjord_song_broken_off': 500, 'wild_fjord_song_dies': 500}


def make():
    for rig in THINGS.values():
        rig().bake().export(ASSETS)
    write(f'{DATA}/frostbound/recipe/harbor_storm_lantern_from_glass_float.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': ['frostbound:glass_float', 'minecraft:torch', 'minecraft:copper_ingot'],
                                                                                  'result': {'id': 'frostbound:harbor_storm_lantern', 'count': 2}})
