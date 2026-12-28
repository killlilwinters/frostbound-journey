"""heaven_touched_solstice_glade: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py.

Here people hang letters in a tree, and the light takes them up. At eight minutes to twelve the light went out for one breath, and since then the letters are too heavy for it. The Wish Hart carries up those it finds, one at a time. The Unanswered is
what has become of those that nobody has found: it takes the tool out of people's hands, for how is anybody to hold a letter with their hands full?"""
import math

from wildkit import *

LAND = 'heaven_touched_solstice_glade'
Z = (0, 0, 0)
HOLD = 'hold_on_last_frame'
SIDES = (('r', -1), ('l', 1))
ON, OFF = (1, 1, 1), (.001, .001, .001)


def held(a, bone, *keys, channel='rot'):
    """Keys for something that stays as it is until the end."""
    last = keys[-1]
    return getattr(a, channel)(bone, *keys, *([(a.length, last[1])] if last[0] < a.length else []))


# ---------------------------------------------------------------------------------------------------------- wish hart
SNOW = ramp('#a89d8b', '#ccc2b1', '#e6dfd2', '#f8f5ee', n=9)
MANE = ramp('#c9c9c3', '#dcdcd6', '#ecece7', '#f8f8f4', n=7)
GOLD = ramp('#8d6d3a', '#ae8a4b', '#c9a765', '#dfc388', n=7)
TINE = ramp('#a18a63', '#bba47b', '#d2bf98', '#e6d8b8', n=8)
GLOW = '#fff0c6'
PAPER = ramp('#bcaf96', '#d2c7af', '#e4dbc7', '#f0eadb', n=8)
INK = ramp('#1f1c1b', '#2d2927', '#3b3633', n=4)
WAX = ramp('#8a6638', '#a67f49', '#bd975c', n=4)
STRING = ramp('#8d8068', '#a69880', '#bdb097', n=5)
# how much of a stride a hoof stands, how far it goes with one (blocks), how steep. WishHart.java has the same numbers
STAND, LONG, STEEP = .5, 1.8, 22
BEAT = {'leg_hl': 0, 'leg_fl': .25, 'leg_hr': .5, 'leg_fr': .75}


def envelope(f, seal=True):
    """The side with the flap is in front: two soft folds, and a drop of wax where they meet."""
    f.material(PAPER[2:], grain=.55, fall=.6)
    w, h = f.w, f.h
    if w >= 4:
        for x in range(w):
            y = int(round((x if x < w / 2 else w - 1 - x) * (h * .55) / (w / 2)))
            f.front[min(y, h - 1), x] = mix(f.front[min(y, h - 1), x], PAPER[0], .6)
        if seal:
            f.front[int(h * .5), w // 2] = WAX[2]
            if w % 2 == 0:
                f.front[int(h * .5), w // 2 - 1] = WAX[1]
        for k in range(2):                                                               # and on the other side, to whom
            for x in range(1, w - 1 - k):
                if f.h > 2 + k and f.rng.random() < .75:
                    f.back[1 + 2 * k if 1 + 2 * k < h else h - 1, x] = mix(PAPER[2], INK[3], .35)


def wish_hart():
    r = Rig('wish_hart', 128, seed=2412, visible=(3, 4))
    root = r.bone('root')
    body = root.bone('body', (0, 18, 1))

    def coat(f):
        f.material(SNOW[1:], grain=1.0, fall=2.4, streak=.4)
        for side in (f.left, f.right):                                                    # a breath of gold along the back, as if the sun had just been there
            for x in range(side.shape[1]):
                side[0, x] = mix(side[0, x], GOLD[-1], .3)
                if f.rng.random() < .5:
                    side[1, x] = mix(side[1, x], GOLD[-1], .16)
        for y in range(f.d):
            for x in range(f.w):
                f.top[y, x] = mix(f.top[y, x], GOLD[-1], .34 - .08 * abs(x + .5 - f.w / 2))
    body.cube((-3.5, 14.5, -1), (7, 7, 12), coat, inflate=-.1)
    body.cube((-3.5, 13.5, -8), (7, 9, 8), coat, inflate=.15)
    body.cube((-3, 15, 8), (6, 7, 4), coat, inflate=.2)
    tail = body.bone('tail', (0, 21, 11.8), (24, 0, 0))
    tail.cube((-1.5, 16.5, 11.2), (3, 5, 2), lambda f: f.material(MANE, grain=.7, fall=1.0, streak=.5).tatter(1), inflate=-.05)

    neck = body.bone('neck', (0, 20, -6), (30, 0, 0))
    neck.cube((-2, 18, -8.6), (4, 13, 5), lambda f: f.material(SNOW[3:], grain=.7, fall=1.2, streak=.4), inflate=-.05)

    def ruff(f, deep=3):
        """The mane: long hair that has frozen while it hung down."""
        f.material(MANE, grain=.8, fall=1.5, streak=.8).tatter(deep)
        f.bottom[:] = 0
        f.front[:] = np.where(f.front[..., 3:] > 0, np.array([[f.pick(MANE[-3:]) for _ in range(f.w)] for _ in range(f.h)], np.uint8), 0)
        f.top[:] = [[f.pick(SNOW[2:5]) for _ in range(f.w)] for _ in range(f.d)]
    mane = neck.bone('mane', (0, 25, -6), (-22, 0, 0))                                    # it hangs straight down, however far the neck leans; along the neck its front would be in its own shade
    mane.cube((-3, 15.5, -8.6), (6, 9, 7), ruff, inflate=.15)
    mane.cube((-2.5, 20, -8.9), (5, 8, 6), ruff, inflate=.2)
    neck.cube((-1, 22, -4.4), (2, 10, 2), lambda f: f.material(MANE, grain=.8, fall=1.0, streak=.8), inflate=.1)
    head = neck.bone('head', (0, 30, -6), (-22, 0, 0))

    def skull(f):
        f.material(SNOW[3:], grain=.6, fall=.9)
        f.top[:] = [[mix(f.pick(SNOW[5:]), GOLD[-1], .22) for _ in range(f.w)] for _ in range(f.d)]
        for side, x in ((f.right, f.d - 2), (f.left, 1)):                                 # dark, large and calm, with one soft lid above them
            side[2, x] = side[1, x] = C('#241d1a')
            side[1, x] = mix(side[1, x], '#6b5a48', .35)
            side[0, x] = mix(side[0, x], SNOW[0], .5)
            side[3, x] = mix(side[3, x], SNOW[0], .3)
    head.cube((-2.5, 28.8, -10.5), (5, 5, 6), skull)
    head.cube((-1.5, 28.8, -13.6), (3, 3, 4), lambda f: f.material(SNOW[3:], grain=.5, fall=.8).stamp('front', 0, 0, ['nnn', '.n.'], {'n': '#7d6a58'}), inflate=.08)
    for side, sx in SIDES:
        ear = head.bone(f'ear_{side}', (sx * 2.3, 32.6, -5.6), (10, 0, sx * 66))
        ear.cube((sx * 2.3 - 1, 32.6, -6.1), (2, 4, 1), lambda f: (f.material(SNOW[3:], grain=.5, fall=-.6), f.front.__setitem__((slice(1, 4), slice(None)), mix(SNOW[4], '#c79a80', .4))), mirror=sx > 0, share='ear', inflate=-.05)

    def horn(f, tip=0):
        """Pale as old gold, and at the ends there is still some of the light in it."""
        f.material(TINE[1:7], grain=.6, fall=-.5)
        if not tip:
            return
        for k, a in enumerate(f.sides()):
            for y in range(min(tip, a.shape[0])):
                a[y] = [mix(c, GLOW, .85 - .4 * y) for c in a[y]]
                if y == 0:
                    (f.right, f.front, f.left, f.back)[k][y] = [C(GLOW)] * a.shape[1]
        f.top[:] = C(GLOW)
        for n in ('right', 'front', 'left', 'back'):
            f.lit[n][:1] = True
        f.lit['top'][:] = True

    for side, sx in SIDES:                                                                # a lyre: out, up, and in again, and the letter lies between the two halves
        def rod(bone, x, y, z, long, tag, tip=0, thick=0.0):
            bone.cube((x - .5, y, z - .5), (1, long, 1), lambda f: horn(f, tip), mirror=sx > 0, share=tag, inflate=thick)
        x, z = sx * 1.5, -7
        a = head.bone(f'antler_{side}', (x, 33.4, z), (-16, 0, sx * 44))
        a.cube((x - .5, 33, z - .5), (1, 1, 1), lambda f: f.material(TINE[:5], grain=.5), share='burr', inflate=.42)
        rod(a, x, 33.4, z, 7, 'beam', thick=.24)
        brow = a.bone(f'brow_{side}', (x, 34.8, z), (58, 0, sx * -16))
        rod(brow, x, 34.8, z, 4, 'brow', 1, thick=.04)
        b = a.bone(f'beam_{side}', (x, 39.8, z), (4, 0, sx * -40))
        rod(b, x, 39.6, z, 7, 'beam_2', thick=.16)
        hold = b.bone(f'hold_{side}', (x, 40.4, z), (0, 0, sx * -76))                      # two short tines that point at each other: here it rests
        rod(hold, x, 40.4, z, 4, 'hold', 1, thick=.0)
        for k, (y, rx, rz, long) in enumerate(((41.6, 54, 12, 4), (44.6, 44, 22, 5))):
            t = b.bone(f'tine_{side}{k}', (x, y, z), (rx, 0, sx * rz))
            rod(t, x, y, z, long, f'tine{k}', 1, thick=.02)
        c = b.bone(f'crown_{side}', (x, 46.2, z), (-6, 0, sx * -24))
        rod(c, x, 46, z, 6, 'crown', 2, thick=.06)
        rod(c.bone(f'fork_{side}', (x, 48.2, z), (-34, 0, sx * 38)), x, 48.2, z, 4, 'fork', 1, thick=.0)

    letter = head.bone('letter', (0, 40.5, -5.6), (-16, 0, -5))
    letter.cube((-3.5, 38.4, -6.1), (7, 5, 1), envelope, inflate=-.16)

    def flank(f):
        f.material(SNOW[2:], grain=.9, fall=1.2, streak=.3)
    for side, sx in SIDES:
        fore = body.bone(f'leg_f{side}', (sx * 2.1, 15, -5))
        fore.cube((sx * 2.1 - 1.5, 7, -6.7), (3, 9, 3), lambda f: f.material(SNOW[3:], grain=.6, fall=.8, streak=.3), mirror=sx > 0, share='fore', inflate=-.12)
        shin = fore.bone(f'shin_f{side}', (sx * 2.1, 7.6, -5.2))
        shin.cube((sx * 2.1 - 1, 1, -6.2), (2, 7, 2), stocking, mirror=sx > 0, share='shin', inflate=-.02)
        shin.cube((sx * 2.1 - 1, 0, -6.4), (2, 2, 2), hoof, mirror=sx > 0, share='hoof', inflate=.22)
        hind = body.bone(f'leg_h{side}', (sx * 2.2, 16.5, 9))
        hind.cube((sx * 2.2 - 1.5, 12.5, 6.4), (3, 6, 5), flank, mirror=sx > 0, share='haunch', inflate=.1)
        hind.cube((sx * 2.2 - 1.5, 8, 7.6), (3, 6, 4), flank, mirror=sx > 0, share='thigh', inflate=-.14)
        hock = hind.bone(f'shin_h{side}', (sx * 2.2, 9, 10.2))
        hock.cube((sx * 2.2 - 1, 1, 9.4), (2, 9, 2), stocking, mirror=sx > 0, share='hock', inflate=-.02)
        hock.cube((sx * 2.2 - 1, 0, 9.1), (2, 2, 2), hoof, mirror=sx > 0, share='hoof', inflate=.22)
    moves_of_the_hart(r)
    return r


def stocking(f):
    f.material(SNOW[2:], grain=.6, fall=.5, streak=.3)
    f.rows(f.h - 3, f.h, GOLD[4:], jitter=0)
    for a in f.sides():
        a[f.h - 4] = [mix(c, GOLD[-1], .4) for c in a[f.h - 4]]


def hoof(f):
    f.material(GOLD[1:6], grain=.5, fall=.8)


class Climb:
    """The way as the game goes it: {@code WishHart.Way}, in strides and blocks. The first stride sets off and the last one comes to rest, and so does the slope."""
    def __init__(self, strides=7):
        self.end, self.up = strides + 1, strides * LONG

    def after(self, t):
        if t <= 1: return LONG * max(0, t) ** 2 / 2
        if t <= self.end - 1: return LONG * (t - .5)
        return self.up - LONG * max(0, self.end - t) ** 2 / 2

    def steep(self, s):
        v = min(1, max(0, min(s, self.up - s) / (LONG / 2)))
        return v * v * (3 - 2 * v)

    def high(self, s):
        d = LONG / 2
        def ramp(x): v = min(1, max(0, x / d)); return d * (v ** 3 - v ** 4 / 2)
        s = min(self.up, max(0, s))
        return math.tan(math.radians(STEEP)) * (ramp(s) + max(0, min(s, self.up - d) - d) + (d / 2 - ramp(self.up - s) if s > self.up - d else 0))

    def steps(self, first):
        """(when a hoof comes down, when it leaves, over which point of the way it stands)"""
        out = [(-9, STAND if first == 0 else max(0, first - 1 + STAND), 0)]
        for k in range(1 if first == 0 else 0, self.end + 1):
            t = min(self.end, k + first)
            out.append((t, t + STAND, self.up if t > self.end - STAND else self.after(t + STAND / 2)))
            if t == self.end: break
        return out


# from the hip to the knee, from there to the sole: to the front and up, in pixels. And where the hip is
LEGS = {'f': ((-5, 15), (.2, -7.4), (.2, -7.6)), 'h': ((9, 16.5), (-1.2, -7.5), (.1, -9))}
CROUCH, ACROSS = 1.6, .5


def bow_of(v): return math.atan2(-v[0], -v[1])


def stride(a, climb, begin, down, letter):
    """One stride. A hoof stays where it was put while the body goes on over it: thigh and shin are bent so that it does."""
    n = 20
    a.dense = True
    sign = -1 if down else 1
    high = (lambda s: climb.high(climb.up - s)) if down else climb.high
    tracks, body, neck, head, mane = {}, [], [], [], []
    for k in range(n + 1):
        t, at = begin + k / n, k * a.length / n
        s = climb.after(t)
        much = climb.steep(s)
        lean = math.atan(math.tan(math.radians(STEEP)) * much) * sign
        go = min(1, t, climb.end - t)
        sink = -CROUCH * go + .3 * go * math.sin(math.tau * 2 * t)
        body.append((at, (-math.degrees(lean), 0, 0), (0, sink, 0)))
        nod = math.sin(math.tau * 2 * t)
        neck.append((at, (math.degrees(lean) * .55 + 3 * go * nod, 0, 0)))
        mane.append((at, (min(26, max(-12, -math.degrees(lean) * .55 - 3 * go * nod)), 0, 0)))
        head.append((at, (math.degrees(lean) * .4 - 2 * go * math.sin(math.tau * (2 * t + .1)), 0, 0)))
        for leg, first in BEAT.items():
            (hz, hy), thigh, shin = LEGS[leg[4]]
            f, y = 1 - hz, hy - 18
            hip = (f * math.cos(lean) - y * math.sin(lean) - 1, 18 + sink + f * math.sin(lean) + y * math.cos(lean))   # over the ground, from where the hart is
            def stands(p):                                                                # a leg on a slope stands halfway between upright and across it
                lean = math.atan(math.tan(math.radians(STEEP)) * climb.steep(p)) * sign
                return p + (f * math.cos(lean) - y * math.sin(lean) - 1 + thigh[0] + shin[0] - ACROSS * (thigh[1] + shin[1] + CROUCH) * math.sin(lean)) / 16
            steps = climb.steps(first)
            i = max(j for j, one in enumerate(steps) if one[0] <= t + 1e-9)
            if t <= steps[i][1] or i + 1 == len(steps):
                x, lift = stands(steps[i][2]), 0
            else:
                q = (t - steps[i][1]) / (steps[i + 1][0] - steps[i][1])
                x, z = stands(steps[i][2]), stands(steps[i + 1][2])
                x, lift = x + (z - x) * (.5 - .5 * math.cos(math.pi * q)), 2.6 * math.sin(math.pi * q)
            foot = ((x - s) * 16, (high(x) - high(s)) * 16 + lift)
            d = (foot[0] - hip[0], foot[1] - hip[1])
            u, l = math.hypot(*thigh), math.hypot(*shin)
            far = min(math.hypot(*d), (u + l) * .9995)
            if not lift: worst[leg[4], down] = max(worst.get((leg[4], down), (0,)), (math.hypot(*d) - u - l, round(t, 2)))
            if s == LONG * 3 and leg in ('leg_hl', 'leg_fl'): hoof_at[leg[4], down] = stands(3 * LONG) - 3 * LONG
            line = bow_of(d)
            fold = 1 if leg[4] == 'f' else -1                                               # a wrist bends to the front, a hock to the back
            up_ = line - fold * math.acos((u * u + far * far - l * l) / (2 * u * far))
            low = line + fold * math.acos((l * l + far * far - u * u) / (2 * l * far))
            turn = up_ - bow_of(thigh)
            tracks.setdefault(leg, []).append((at, (math.degrees(lean + turn), 0, 0)))
            tracks.setdefault(leg.replace('leg', 'shin'), []).append((at, (math.degrees(low - bow_of(shin) - turn), 0, 0)))
    for bone, keys in tracks.items():
        a.rot(bone, *keys)
    a.rot('body', *((t, r) for t, r, _ in body)).pos('body', *((t, p) for t, _, p in body))
    a.rot('neck', *neck).rot('mane', *mane).rot('head', *head)                            # the head stays level, whatever the body does, and nods with every fore hoof
    a.wave('tail', (4, 6, 0))
    a.scale('letter', (0, ON if letter else OFF), (a.length, ON if letter else OFF))


worst, hoof_at = {}, {}


def bend(a, *keys):
    """The neck, and the mane with it: hair hangs down, whatever the neck does. Only when the head is far below does it lie against it."""
    held(a, 'neck', *keys)
    held(a, 'mane', *((t, (min(26, max(-12, -r[0])), 0, 0)) for t, r in keys))


def moves_of_the_hart(r):
    def has(a, *keys):
        held(a, 'letter', *[(t, ON if v else OFF) for t, v in keys], channel='scale')

    for name, letter in (('misc.idle', False), ('misc.carry', True)):
        a = r.anim(name, 6.0, True)
        a.wave('body', (0, .18, 0), channel='position', cycles=2).wave('neck', (1.6, 0, 0), cycles=2, phase=.1).wave('tail', (0, 6, 0), cycles=2)
        if letter:                                                                        # it knows what it has up there
            a.wave('head', (1, 2, 0), base=(-4, 0, 0))
            a.rot('letter', (0, Z), (2.0, (0, 0, 1.5)), (4.0, (0, 0, -1.5)), (6.0, Z))
        else:
            a.rot('head', (0, Z), (1.8, Z), (2.2, (-3, 24, 0)), (3.4, (-3, 24, 0)), (3.8, Z), (6.0, Z))
        a.rot('ear_r', (0, Z), (2.4, Z), (2.5, (0, 30, 0)), (2.7, Z), (2.8, (0, 26, 0)), (3.0, Z), (6.0, Z)).rot('ear_l', (0, Z), (4.4, Z), (4.5, (0, -30, 0)), (4.75, Z), (6.0, Z))
        has(a, (0, letter))

    # It has found one. The antlers go down to the snow as if it bowed to it, and when they come up again there is a letter between them
    a = r.anim('misc.pick', 2.8, HOLD)
    bend(a, (0, Z), (.3, (-6, 0, 0)), (1.0, (62, 0, 0)), (1.35, (66, 0, 0)), (1.6, (62, 0, 0)), (2.3, (-8, 0, 0)), (2.8, Z))
    held(a, 'head', (0, Z), (.4, (6, 0, 0)), (1.0, (38, 0, 0)), (1.35, (60, 0, 0)), (1.6, (22, 0, 0)), (2.3, (-10, 0, 0)), (2.8, (-4, 0, 0)))
    held(a, 'body', (0, Z), (1.0, (7, 0, 0)), (1.6, (7, 0, 0)), (2.3, (-2, 0, 0)), (2.8, Z))
    held(a, 'leg_fr', (0, Z), (1.0, (-22, 0, 0)), (1.6, (-22, 0, 0)), (2.3, Z))
    held(a, 'leg_fl', (0, Z), (1.0, (12, 0, 0)), (1.6, (12, 0, 0)), (2.3, Z))
    held(a, 'shin_fl', (0, Z), (1.0, (6, 0, 0)), (1.6, (6, 0, 0)), (2.3, Z))
    for side, sx in SIDES:
        held(a, f'leg_h{side}', (0, Z), (1.0, (-7, 0, 0)), (1.6, (-7, 0, 0)), (2.3, Z))
        held(a, f'ear_{side}', (0, Z), (1.0, (0, sx * 20, 0)), (2.3, Z))
    has(a, (0, False), (1.28, False), (1.32, True))

    # Somebody holds one out to it. It takes a breath to think about that, and bends its head
    a = r.anim('misc.take', 2.2, HOLD)
    bend(a, (0, Z), (.4, (4, 0, 0)), (.9, (34, 0, 0)), (1.3, (36, 0, 0)), (1.9, (-6, 0, 0)), (2.2, Z))
    held(a, 'head', (0, Z), (.4, (0, 0, 8)), (.9, (30, 0, 0)), (1.3, (34, 0, 0)), (1.9, (-8, 0, 0)), (2.2, (-4, 0, 0)))
    held(a, 'leg_fr', (0, Z), (.9, (-12, 0, 0)), (1.3, (-12, 0, 0)), (1.8, Z))
    has(a, (0, False), (1.05, False), (1.15, True))

    # No. One wish at a time
    a = r.anim('misc.refuse', 1.4, HOLD)
    held(a, 'head', (0, Z), (.2, (0, 16, 0)), (.45, (0, -18, 0)), (.7, (0, 14, 0)), (.95, (0, -8, 0)), (1.2, Z))
    bend(a, (0, Z), (.3, (-6, 0, 0)), (1.0, (-6, 0, 0)), (1.4, Z))
    has(a, (0, False))

    # the first stride, one of those in the middle, and the last
    for name, down, letter in (('misc.climb', False, True), ('misc.climb_empty', False, False), ('misc.down', True, False), ('misc.down_carrying', True, True)):
        for more, begin in (('_on', 0), ('', 3), ('_off', Climb().end - 1)):
            stride(r.anim(name + more, 1.0, HOLD if more else True), Climb(), begin, down, letter)

    # At the top. It lifts its head as far as it goes, and lets go, and looks after it for a while
    a = r.anim('misc.offer', 3.2, HOLD)
    bend(a, (0, Z), (.5, (14, 0, 0)), (1.1, (-26, 0, 0)), (2.4, (-24, 0, 0)), (3.2, Z))
    held(a, 'head', (0, Z), (.5, (10, 0, 0)), (1.1, (-26, 0, 0)), (2.4, (-30, 0, 0)), (3.2, Z))
    held(a, 'leg_fr', (0, Z), (.6, (-34, 0, 0)), (1.0, (-46, 0, 0)), (2.2, (-46, 0, 0)), (2.7, Z))
    held(a, 'shin_fr', (0, Z), (.6, (60, 0, 0)), (1.0, (76, 0, 0)), (2.2, (76, 0, 0)), (2.7, Z))
    held(a, 'body', (0, Z), (.5, (2, 0, 0)), (1.1, (-5, 0, 0)), (2.4, (-5, 0, 0)), (3.2, Z))
    for side, sx in SIDES:
        held(a, f'leg_h{side}', (0, Z), (1.1, (5, 0, 0)), (2.4, (5, 0, 0)), (3.2, Z))
    held(a, 'leg_fl', (0, Z), (1.1, (5, 0, 0)), (2.4, (5, 0, 0)), (3.2, Z))
    has(a, (0, True), (1.15, True), (1.2, False))

    # And when the light is whole again: something comes down to it, and it holds still until it lies between the antlers
    a = r.anim('misc.receive', 3.2, HOLD)
    bend(a, (0, Z), (.6, (-22, 0, 0)), (1.3, (-16, 0, 0)), (1.7, (10, 0, 0)), (2.3, (-4, 0, 0)), (3.2, Z))
    held(a, 'head', (0, Z), (.6, (-26, 0, 0)), (1.3, (-12, 0, 0)), (1.7, (12, 0, 0)), (2.3, (-6, 0, 0)), (3.2, (-4, 0, 0)))
    has(a, (0, False), (1.4, False), (1.45, True))

    # What it has brought is for somebody. It lays it down before them
    a = r.anim('misc.lay', 2.6, HOLD)
    bend(a, (0, Z), (.8, (58, 0, 0)), (1.4, (60, 0, 0)), (2.1, (-6, 0, 0)), (2.6, Z))
    held(a, 'head', (0, (-4, 0, 0)), (.8, (40, 0, 0)), (1.1, (50, 0, 0)), (1.4, (34, 0, 0)), (2.1, (-6, 0, 0)), (2.6, Z))
    held(a, 'body', (0, Z), (.8, (8, 0, 0)), (1.4, (8, 0, 0)), (2.1, Z))
    held(a, 'leg_fr', (0, Z), (.8, (-50, 0, 0)), (1.4, (-50, 0, 0)), (2.0, Z))
    held(a, 'shin_fr', (0, Z), (.8, (64, 0, 0)), (1.4, (64, 0, 0)), (2.0, Z))
    held(a, 'leg_fl', (0, Z), (.8, (-26, 0, 0)), (1.4, (-26, 0, 0)), (2.0, Z))
    for side, sx in SIDES:
        held(a, f'leg_h{side}', (0, Z), (.8, (-8, 0, 0)), (1.4, (-8, 0, 0)), (2.1, Z))
    has(a, (0, True), (1.05, True), (1.1, False))

    # Somebody has struck it. It does not run, and it does not strike back. It looks at them, and the light in its antlers goes out
    a = r.anim('misc.look', 2.4, HOLD)
    bend(a, (0, Z), (.12, (-16, 0, 0)), (.5, (-10, 0, 0)), (1.6, (-8, 0, 0)), (2.2, (12, 0, 0)), (2.4, (10, 0, 0)))
    held(a, 'head', (0, Z), (.12, (-12, 0, 6)), (.5, (-2, 0, 0)), (1.6, (-2, 0, 0)), (2.2, (14, 0, 0)), (2.4, (12, 0, 0)))
    for side, sx in SIDES:
        held(a, f'ear_{side}', (0, Z), (.12, (0, 0, sx * 26)), (1.6, (0, 0, sx * 30)), (2.4, (0, 0, sx * 34)))
    has(a, (0, False))


# ------------------------------------------------------------------------------------------- what is under its hooves, and what goes on by itself
def light_tread():
    """A flower of frost that is only light: it opens under a hoof and goes out behind it."""
    r = Rig('light_tread', 64, seed=77, visible=(1, 1))

    def bloom(f):
        for a in (f.top, f.bottom):
            n = a.shape[0]
            for y in range(n):
                for x in range(n):
                    dx, dy = x + .5 - n / 2, y + .5 - n / 2
                    far, turn = math.hypot(dx, dy) / (n / 2), math.atan2(dy, dx)
                    petal = .62 + .38 * abs(math.cos(turn * 3))
                    v = max(0, 1 - far / petal)
                    if v > 0:
                        c = mix('#ffe9b4', '#fffdf4', min(1, v * 1.5))
                        a[y, x] = (*[int(k) for k in C(c)[:3]], int(70 + 170 * min(1, v * 1.7)))
        f.glow_all()
    r.bone('root').bone('disc', (0, .1, 0)).cube((-6, .1, -6), (12, 0, 12), bloom)
    a = r.anim('misc.show', .8, HOLD)
    a.scale('disc', (0, (.3, 1, .3)), (.12, (1.12, 1, 1.12)), (.3, ON), (.8, (1.25, 1, 1.25)))
    a = r.anim('misc.idle', 1.0, True)
    a.scale('disc', (0, ON), (1, ON))
    return r


def risen_letter():
    """A letter on its own way."""
    r = Rig('risen_letter', 32, seed=78, visible=(3, 4))
    root = r.bone('root')
    root.bone('letter', (0, 3, 0)).cube((-3.5, .5, -.5), (7, 5, 1), lambda f: (envelope(f), f.glow_all()), inflate=-.16)
    a = r.anim('misc.lie', 3.0, True)                                                     # it has not got up there, and lies in the snow
    a.rot('letter', (0, (-68, 0, 9)), (3, (-68, 0, 9))).pos('letter', (0, (0, -1.6, 0)), (3, (0, -1.6, 0)))
    a = r.anim('misc.idle', 3.0, True)
    a.wave('letter', (8, 0, 12)).wave('letter', (.8, .4, 0), channel='position', phase=.25)
    return r


# ----------------------------------------------------------------------------------------------------- the unanswered
COLD = ramp('#a9a89f', '#c2c1b8', '#d6d5cc', '#e8e7df', n=8)


def old(f, seal=True):
    """Paper that has lain in the snow for a long time: gray at the edges, and rimed on top."""
    envelope(f, seal)
    for a in f.all():
        for y in range(a.shape[0]):
            for x in range(a.shape[1]):
                if f.rng.random() < .55:
                    a[y, x] = mix(a[y, x], f.pick(COLD[1:6]), .5)
    f.frost(COLD[5:], .45, depth=1)


def sheet_(f):
    """One that was taken out of its envelope once, and never put back."""
    f.material(PAPER[1:6], grain=.6, fall=.7)
    for a in (f.front, f.back):
        for y in range(1, a.shape[0] - 1, 2):
            for x in range(1, a.shape[1] - 1):
                if f.rng.random() < .8:
                    a[y, x] = mix(a[y, x], INK[3], .32)
    f.tatter(1)


def cord(f):
    f.material(STRING, grain=.7)


RINGS = ((3.6, 6.7, 4), (6.2, 14.5, 6), (8.4, 23.3, 7))


def the_unanswered():
    r = Rig('the_unanswered', 128, seed=1152, visible=(3, 4))
    root = r.bone('root')
    foot = root.bone('foot', (0, 0, 0))
    # what it stands on: a knot of the string they once hung by, with the oldest of them in it, trodden together
    foot.cube((-2, 0, -1.5), (4, 3, 3), lambda f: f.material(PAPER[:5], grain=1.0, fall=1.0), rot=(0, 24, 0), pivot=(0, 0, 0))
    foot.cube((-1.5, 1.6, -1.5), (3, 3, 3), lambda f: f.material(COLD[:5], grain=1.0, fall=.8), rot=(12, -18, 14), pivot=(0, 3, 0), inflate=-.1)
    foot.cube((-2, 2.2, -2), (4, 1, 4), cord, rot=(0, 40, 7), pivot=(0, 2.5, 0), inflate=-.12)
    stem = root.bone('stem', (0, 3, 0))
    y = 3.4
    for k in range(5):                                                                    # the string itself, twisted by the wind and never quite straight
        s = math.radians(k * 75)
        stem.cube((-.5 + .7 * math.cos(s), y, -.5 + .7 * math.sin(s)), (1, 5, 1), cord, rot=(9 * math.sin(s), 0, 9 * math.cos(s)), pivot=(.7 * math.cos(s), y, .7 * math.sin(s)), share='stem', inflate=-.2)
        y += 4.1

    # one long cord winds up around it, wider and wider: that is the shape of the wind
    coil = stem.bone('coil', (0, 3, 0))
    n = 17
    pts = []
    for k in range(n + 1):
        t = k / n
        a, rad = t * math.pi * 2 * 2.3, 1.4 + 6.6 * t ** 1.1
        pts.append((rad * math.cos(a), 3 + 22 * t, rad * math.sin(a)))
    for p, q in zip(pts, pts[1:]):
        dx, dy, dz = (q[i] - p[i] for i in range(3))
        flat, long = math.hypot(dx, dz), max(1, round(math.sqrt(dx * dx + dy * dy + dz * dz) + .3))
        coil.cube((p[0] - .5, p[1] - .5, p[2] - .5), (1, 1, long), cord, rot=(math.degrees(math.atan2(dy, flat)), math.degrees(math.atan2(dx, dz)), 0), pivot=p, share=f'coil{long}', inflate=-.26)

    for i, (rad, high, many) in enumerate(RINGS):
        ring = stem.bone(f'ring_{i}', (0, high, 0))
        side = 2 * rad * math.tan(math.pi / 8)
        w = math.ceil(side + .3)
        for k in range(8):
            ring.cube((-w / 2, high - .5 + .14 * (k % 2), -rad - .5), (w, 1, 1), cord, rot=(0, k * 45, 0), pivot=(0, high, 0), share=f'hoop{i}', inflate=-.3)
        for turn in (22, 112):                                                            # and two spokes, so that it hangs on something
            length = int(2 * rad)
            ring.cube((-length / 2, high - .5, -.5), (length, 1, 1), cord, rot=(0, turn, 0), pivot=(0, high, 0), share=f'spoke{i}', inflate=-.39)
        for k in range(many):
            about, tilt = 360 * k / many + 17 * i, (-16, 11, -7, 18, -12, 6, 14)[k % 7]
            leaf = ring.bone(f'leaf_{i}{k}', (0, high, 0), (0, about, 0)).bone(f'paper_{i}{k}', (0, high + .4, -rad), (tilt, 0, (9, -13, 6, -8, 14, -5, 11)[(k + i) % 7]))
            if (k + i) % 3 == 1:
                leaf.cube((-2, high - 5.4, -rad - .9), (4, 6, 1), sheet_, share=f'sheet{k % 2}', inflate=-.28)
            else:
                wide = 5 if i == 0 else 6
                leaf.cube((-wide / 2, high - 3.7, -rad - .9), (wide, 4, 1), lambda f: old(f, f.rng.random() < .8), share=f'old{wide}{k % 3}', inflate=-.22)

    # Two of them have got wet, and the ink has run. Now and then the two blots hang side by side
    face = stem.bone('face', (0, 22, 0))
    face.cube((-4, 21.5, -8), (8, 1, 1), cord, inflate=-.3)
    face.cube((-.5, 21.5, -7.6), (1, 1, 8), cord, inflate=-.31)
    for side, sx in SIDES:
        def blot(f, sx=sx):
            old(f, False)
            f.front[:] = [[mix(f.pick(PAPER[3:]), f.pick(COLD[3:]), .4) for _ in range(f.w)] for _ in range(f.h)]
            f.stamp('front', 1, 1, ['.aa', 'abb', 'bbb', '.ba', '.c.'] if sx < 0 else ['aa.', 'bba', 'bbb', 'ab.', '..c'], {'a': mix(INK[2], PAPER[1], .3), 'b': INK[0], 'c': mix(INK[3], PAPER[2], .5)})
        eye = face.bone(f'eye_{side}', (sx * 3, 22, -7.6), (0, 0, sx * -7))
        eye.cube((sx * 3 - 2.5, 16.4, -8.9), (5, 6, 1), blot, inflate=-.2)
    moves_of_the_unanswered(r)
    return r


def moves_of_the_unanswered(r):
    LEAVES = [(i, k) for i, (_, _, n) in enumerate(RINGS) for k in range(n)]

    def flutter(a, size=6, cycles=2):
        for i, k in LEAVES:
            a.wave(f'paper_{i}{k}', (size, 0, size * .6), phase=(i * .31 + k * .23) % 1, cycles=cycles)

    def spread(a, *keys):
        """How wide it is: one number for every ring, from the lowest to the highest."""
        for i in range(3):
            held(a, f'ring_{i}', *[(t, (s[i], 1, s[i])) for t, s in keys], channel='scale')

    # the turning itself is not here: it never stands still, whatever it does, and that is for the one who draws it
    a = r.anim('misc.idle', 4.0, True)
    a.wave('stem', (3, 0, 4)).wave('foot', (0, 6, 0))
    a.wave('face', (0, 9, 0), cycles=1)
    a.wave('eye_r', (5, 0, 6), cycles=2).wave('eye_l', (5, 0, 6), cycles=2, phase=.4)
    a.pos('eye_r', (0, Z), (1.2, (0, -1.6, 0)), (2.4, Z), (3.0, Z), (4, Z)).pos('eye_l', (0, (0, -1.4, 0)), (1.2, Z), (2.2, Z), (3.0, Z), (4, (0, -1.4, 0)))
    flutter(a)

    # It draws together until it is as narrow as somebody who has made up their mind
    a = r.anim('attack.gather', 1.4, HOLD)
    spread(a, (0, (1, 1, 1)), (.5, (.8, .75, .72)), (1.0, (.7, .55, .5)), (1.22, (.68, .48, .43)), (1.4, (.8, .7, .66)))
    held(a, 'stem', (0, Z), (.5, (-8, 0, 0)), (1.0, (-17, 0, 0)), (1.2, (-20, 0, 0)), (1.4, (24, 0, 4)))               # leans back, and throws itself forward: that is the first step of the gust
    held(a, 'face', (0, Z), (.4, Z), (1.2, (8, 0, 0)), (1.4, (-14, 0, 0)))
    held(a, 'eye_r', (0, Z), (.4, (0, 0, 7)), (1.15, (0, 0, -8)), (1.4, Z))
    held(a, 'eye_l', (0, Z), (.4, (0, 0, -7)), (1.15, (0, 0, 8)), (1.4, Z))
    held(a, 'root', (0, Z), *[(.5 + .1 * k, (.35 if k % 2 else -.35, 0, 0)) for k in range(9)], (1.4, Z), channel='pos')
    for i, k in LEAVES:                                                                    # faster and faster, and at last they trail behind
        keys = []
        for n in range(29):
            t = n / 20
            late = min(1, max(0, (t - 1.2) / .2))
            s = math.sin(math.tau * (3.2 * t + i * .31 + k * .23)) * (1 - late) + math.sin(math.tau * k * .23) * late
            keys.append((t, ((9 + late) * s + 34 * late, 0, (5.4 + .6 * late) * s)))
        a.rot(f'paper_{i}{k}', *keys)

    a = r.anim('attack.rush', .5, True)
    a.rot('stem', (0, (24, 0, 4)), (.25, (27, 0, -4)), (.5, (24, 0, 4)))
    a.rot('face', (0, (-14, 0, 0)), (.5, (-14, 0, 0)))
    for i, s in enumerate((.8, .7, .66)):
        a.scale(f'ring_{i}', (0, (s, 1, s)), (.5, (s, 1, s)))
    for i, k in LEAVES:
        a.wave(f'paper_{i}{k}', (10, 0, 6), base=(34, 0, 0), phase=(k * .23) % 1)

    # and opens all at once, around their hand
    a = r.anim('attack.snatch', .8, HOLD)
    spread(a, (0, (.8, .7, .66)), (.14, (1.5, 1.4, 1.3)), (.34, (1.35, 1.25, 1.2)), (.8, (1, 1, 1)))
    held(a, 'stem', (0, (24, 0, 0)), (.14, (10, 0, 0)), (.4, (-10, 0, 0)), (.8, Z))
    flutter(a, 16, 2)

    # A sheet of paper has an edge
    a = r.anim('attack.cut', .7, HOLD)
    held(a, 'stem', (0, Z), (.16, (-10, -30, 0)), (.32, (18, 34, 0)), (.7, Z))
    held(a, 'ring_1', (0, ON), (.16, (.8, 1, .8)), (.32, (1.5, 1, 1.5)), (.7, ON), channel='scale')
    held(a, 'ring_2', (0, ON), (.16, (.85, 1, .85)), (.32, (1.25, 1, 1.25)), (.7, ON), channel='scale')
    flutter(a, 12, 2)

    # Every now and then it opens. One can see right into it, and what it has taken hangs there on a string
    a = r.anim('misc.open', 1.6, HOLD)
    spread(a, (0, (1, 1, 1)), (.3, (1, 1.45, 1.35)), (1.25, (1, 1.5, 1.4)), (1.6, (1, 1, 1)))
    held(a, 'ring_2', (0, Z), (.3, (0, 2.6, 0)), (1.25, (0, 3.0, 0)), (1.6, Z), channel='pos')
    held(a, 'ring_1', (0, Z), (.3, (0, -2.0, 0)), (1.25, (0, -2.2, 0)), (1.6, Z), channel='pos')
    held(a, 'face', (0, Z), (.3, (0, 62, 0)), (1.25, (0, 66, 0)), (1.6, Z))
    flutter(a, 7, 2)

    # Somebody is reading aloud. It has never heard that. Everything hangs still, and the two blots are eyes, just for as long as it lasts
    a = r.anim('misc.listen', 4.0, HOLD)
    held(a, 'stem', (0, Z), (.6, (12, 0, 0)), (1.8, (12, 0, 7)), (3.0, (13, 0, -5)), (3.6, (12, 0, 0)), (4.0, Z))
    spread(a, (0, (1, 1, 1)), (.6, (.9, .92, .94)), (3.6, (.9, .92, .94)), (4.0, (1, 1, 1)))
    held(a, 'face', (0, Z), (.6, (-8, 0, 0)), (3.6, (-8, 0, 0)), (4.0, Z))
    held(a, 'eye_r', (0, Z), (.6, (0, 0, -7)), (3.6, (0, 0, -7)), (4.0, Z))
    held(a, 'eye_l', (0, Z), (.6, (0, 0, 7)), (3.6, (0, 0, 7)), (4.0, Z))
    held(a, 'eye_r', (0, Z), (.6, (.4, 0, 0)), (3.6, (.4, 0, 0)), (4.0, Z), channel='pos')
    held(a, 'eye_l', (0, Z), (.6, (-.4, 0, 0)), (3.6, (-.4, 0, 0)), (4.0, Z), channel='pos')
    flutter(a, 2, 2)

    # All of it that was heavy is said. They go up one after the other, the two with the blots at last, and the string falls down
    a = r.anim('misc.answered', 5.0, HOLD)
    order = sorted(LEAVES, key=lambda p: (-p[0], p[1] * 7 % 5))
    for n, (i, k) in enumerate(order):
        t = .3 + n * .16
        way = -1 if n % 2 else 1
        held(a, f'paper_{i}{k}', (0, Z), (t, Z), (t + .14, (0, -.8, 0)), (t + .6, (way * 1.5, 9, 0)), (t + 1.2, (way * -2.5, 26, -1)), (t + 1.9, (way * 2, 50, 0)), channel='pos')
        held(a, f'paper_{i}{k}', (0, ON), (t + 1.0, ON), (t + 1.5, (.7, .7, .7)), (t + 1.9, OFF), channel='scale')
        held(a, f'paper_{i}{k}', (0, Z), (t * .5, (4, 0, 3)), (t, Z), (t + .6, (-24, 0, way * 16)), (t + 1.2, (-8, 0, way * -18)), (t + 1.9, (-40, 0, way * 14)))
    for n, side in enumerate(('r', 'l')):
        t = 2.8 + .3 * n
        held(a, f'eye_{side}', (0, Z), (t, Z), (t + .14, (0, -.8, 0)), (t + .7, (0, 9, 0)), (t + 1.3, (n * 2 - 1, 26, 0)), (t + 1.9, (0, 46, 0)), channel='pos')
        held(a, f'eye_{side}', (0, ON), (t + 1.1, ON), (t + 1.9, OFF), channel='scale')
        held(a, f'eye_{side}', (0, Z), (.8, (0, 0, 5 - n * 10)), (t, Z), (t + .7, (-10, 0, 8)), (t + 1.3, (4, 0, -8)), (t + 1.9, (-10, 0, 6)))
    for i, y in enumerate((-5.8, -13.6, -22.4)):
        held(a, f'ring_{i}', (0, Z), (2.9 + .3 * i, Z), (4.2 + .2 * i, (0, y, 0)), channel='pos')
        held(a, f'ring_{i}', (0, ON), (2.9 + .3 * i, ON), (4.2 + .2 * i, (.6, 1, .6)), (4.6, (.6, 1, .6)), (5.0, OFF), channel='scale')
    held(a, 'face', (0, Z), (4.0, Z), (4.6, (0, -20, 0)), channel='pos')
    held(a, 'face', (0, ON), (4.5, ON), (4.9, OFF), channel='scale')
    held(a, 'coil', (0, ON), (3.4, ON), (4.6, (1, .08, 1)), (5.0, OFF), channel='scale')
    held(a, 'stem', (0, ON), (3.6, ON), (4.7, (1, .06, 1)), (5.0, OFF), channel='scale')
    held(a, 'foot', (0, ON), (4.6, ON), (5.0, OFF), channel='scale')


# --------------------------------------------------------------------------------------------------------- the entries
def picture(rows, key, soft=True):
    img = np.zeros((16, 16, 4), np.uint8)
    rng = np.random.default_rng(len(''.join(rows)) + sum(map(ord, ''.join(rows))))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '.':
                c = C(key[ch])
                n = rng.normal(0, 3.5) if soft else 0
                img[y, x] = (*[int(np.clip(v + n, 0, 255)) for v in c[:3]], c[3])
    return Image.fromarray(img)


def letter_picture():
    return picture(['................', '................', '................', '..prrpppprrppp..', '..qoqqqqqqqqoq..', '..qqoqqqqqqoqq..', '..qqqoqqqqoqqq..', '..qqqqoaaoqqqq..', '..qqqqabbaqqqo..', '..qqqoqaaqoqqo..', '..qqoqqqqqqoqo..', '..poqqqqqqqqoo..', '..oooooooooooo..', '................',
                    '................', '................'], dict(p='#e6dfcd', q='#d5cbb5', o='#b3a78e', r='#e9e9e2', a='#a67f49', b='#bd975c'))


LINES = ('I do not need anything this year. I only wanted to write.', 'Please let my brother win at checkers once. He is getting hard to live with.', 'The sled from last year is still good. Thank you. You need not bring another.',
         'Could it snow a little less, please. We cannot find the goat.', 'Is it true that you read all of these? If yes, please clap.', 'I have been good since Tuesday.', 'Please send Father\'s other glove. He says he does not mind. He minds.',
         'What do you wish for? Nobody ever asks.')
ANSWERS = (('Read. The goat is behind the mill.', 'It always was.'), ('Read twice.', 'The second time aloud.'), ('This one was not heavy at all.',), ('Yes, all of them.', 'It takes a while.'), ('It is on its way. So are we.',), ('You asked how I am.', 'Better, since Tuesday.'))

CREATURES = {
    'wish_hart': dict(
        name='Wish Hart', rig=wish_hart,
        voice={'ambient': ('Wish Hart breathes', loan('entity.horse.breathe', .6, .7), loan('block.amethyst_block.chime', .25, .8)), 'hurt': ('Wish Hart is struck', loan('block.amethyst_block.hit', .9, .6), loan('entity.horse.breathe', .8, .6)),
               'death': ('A light goes out', loan('block.amethyst_block.break', 1, .5), loan('block.beacon.deactivate', .4, 1.2))},
        sounds={'pick': ('A letter is found', loan('block.powder_snow.step', .8, 1.1), loan('item.book.page_turn', .9, .9)), 'take': ('Wish Hart takes a letter', loan('item.book.page_turn', 1, .8)), 'refuse': ('Wish Hart declines', loan('entity.horse.breathe', .9, .85)),
                'tread': ('A hoof treads on light', loan('block.amethyst_block.step', .5, 1.3), loan('block.note_block.chime', .18, 1.6)), 'offer': ('A letter goes up', loan('block.amethyst_block.resonate', .9, .9), loan('item.elytra.flying', .02, 1.6)),
                'heard': ('Something above has read it', loan('block.bell.resonate', .8, 1.6), loan('block.amethyst_block.chime', 1, 1.2)), 'receive': ('An answer comes down', loan('block.amethyst_block.resonate', .9, 1.2), loan('item.book.page_turn', .7, 1.2)),
                'lay': ('An answer is laid down', loan('block.powder_snow.place', .7, 1.2), loan('block.note_block.chime', .4, 1.2)), 'dim': ('A light goes out', loan('block.beacon.deactivate', .35, 1.4)), 'kindle': ('A light comes back', loan('block.beacon.activate', .3, 1.6))},
        loot=[drop('minecraft:glowstone_dust', 0, 1)],
        egg=('#e8e2d6', [('#cbb27c', 5), ('#f6f3ea', 5)], (['..g..........g..', '.g..g......g..g.', '.t.t........t.t.', '.tt..t....t..tt.', '..tt.t....t.tt..', '...ttt....ttt...', '.....tt..tt.....', '......tsst......', '....sssssss.....', '.....ssssss.....', '.....ksssks.....', '......ssss......', '......sccs......', '......cnnc......', '................',
             '................'], dict(g='#fff0c6', t='#c9b388', s='#e6dfd2', c='#f4f0e6', k='#241d1a', n='#7d6a58')))),
    'the_unanswered': dict(
        name='The Unanswered', rig=the_unanswered,
        voice={'ambient': ('Letters rustle', loan('item.book.page_turn', .8, .6), loan('item.book.page_turn', .6, .8)), 'hurt': ('Paper tears', loan('item.book.page_turn', 1, 1.5), loan('block.wool.break', .8, 1.3)), 'death': ('Letters fall to the ground', loan('item.book.put', 1, .6), loan('block.azalea_leaves.break', .9, .8))},
        sounds={'gather': ('Letters draw together', loan('item.elytra.flying', .06, 1.8), loan('item.book.page_turn', 1, .5)), 'rush': ('A gust comes', loan('entity.breeze.slide', .7, 1.1)), 'snatch': ('Something is taken', loan('entity.item.pickup', 1, .6), loan('item.book.page_turn', 1, 1.2)),
                'cut': ('Paper cuts', loan('entity.sheep.shear', .7, 1.4)), 'open': ('The letters part', loan('item.book.page_turn', 1, 1.1), loan('block.note_block.chime', .5, .9)), 'give': ('It gives something back', loan('entity.item.pickup', 1, 1.1), loan('block.amethyst_block.chime', .8, 1)),
                'read': ('Somebody reads aloud', loan('item.book.page_turn', 1, .9)), 'listen': ('The letters listen', loan('block.amethyst_block.resonate', .5, .7)), 'go': ('A letter goes up', loan('block.amethyst_block.chime', .8, 1.2)), 'answered': ('Somebody has been answered', loan('block.bell.resonate', .7, 1.4), loan('item.book.put', .8, .8))},
        loot=[drop('minecraft:paper', 1, 3), drop('minecraft:string', 0, 2), drop('unanswered_letter', 1, 1, chance=.35)],
        egg=('#d3c9b3', [('#b5a88f', 6), ('#e6e4da', 4)], (['................', '................', '...oooooooooo...', '..opppopppppo...', '...qqqqq.qqqqq..', '...qkkqq.qqkkq..', '...qkkqq.qqkkq..', '...qqqqq.qqqqq..', '....ss.sss.s....', '....pppsppp.....', '.....ppspp......', '......sss.......', '......ppp.......', '.......s........', '......ppp.......',
             '................'], dict(o='#a69880', p='#d2c7af', q='#ece6d6', k='#262220', s='#8d8068'))),
        spawns=(110, 1, 1), fear=8, tags=['frostbound:frost_legion']),
}
ITEMS = {'unanswered_letter': dict(name='Unanswered Letter', picture=letter_picture, desc='Read it aloud, or give it to somebody who knows the way up')}
WORDS = {
    'entity.frostbound.light_tread': 'Light', 'entity.frostbound.risen_letter': 'Letter',
    'item.frostbound.unanswered_letter.read': '%s reads: "%s"',
    'item.frostbound.wish_answer': 'An Answer',
    'message.frostbound.wish_hart.enough': 'It has carried one for you already. Come back in a few days.',
    'message.frostbound.wish_hart.no_way': 'It looks around for the light. There is none it could walk up here.',
    'message.frostbound.unanswered.taken': 'It has taken what was in your hand. It opens now and then: reach in.',
    'message.frostbound.unanswered.back': 'You have it back.',
    'message.frostbound.unanswered.full': 'Your hands are full. What was taken waits until there is room.',
    **{f'letter.frostbound.unanswered.{k}': line for k, line in enumerate(LINES)},
    **{f'letter.frostbound.answer.{k}.{n}': line for k, lines in enumerate(ANSWERS) for n, line in enumerate(lines)},
}
SEEN = [dict(id='carried_up', title='Second Delivery', text='See the Wish Hart carry a letter up the light', icon='unanswered_letter'),
        dict(id='read_aloud', title='Dear Whoever Is Up There', text='Read a letter aloud to the Unanswered', icon='unanswered_letter')]
TESTS = {'wild_solstice_climb': 1800, 'wild_solstice_no_light': 300, 'wild_solstice_blocked': 300, 'wild_solstice_safe': 900, 'wild_solstice_saved': 900, 'wild_solstice_gift': 1900, 'wild_solstice_gift_kept': 900, 'wild_solstice_dim': 700,
         'wild_solstice_free': 1900, 'wild_solstice_taken': 700, 'wild_solstice_dodged': 600, 'wild_solstice_beaten': 700, 'wild_solstice_reach': 900, 'wild_solstice_friend': 900, 'wild_solstice_aloud': 900, 'wild_solstice_light': 1200,
         'wild_solstice_unloaded': 700, 'wild_solstice_left': 700, 'wild_solstice_died': 900, 'wild_solstice_elsewhere': 700, 'wild_solstice_full': 700, 'wild_solstice_two': 1200, 'wild_solstice_spared': 500, 'wild_solstice_tired': 1900, 'wild_solstice_near': 1300,
         'wild_solstice_struck': 1500, 'wild_solstice_struck_found': 1200, 'wild_solstice_light_gone': 900, 'wild_solstice_peace': 600}


def make():
    for rig in (light_tread(), risen_letter()):
        rig.bake().export(ASSETS)
    # what comes down again: some words, and something small to hold on to. The words are only for whoever had asked
    words = [{'type': 'minecraft:item', 'name': 'minecraft:paper', 'modifier': [
        {'type': 'minecraft:set_name', 'target': 'item_name', 'name': {'translate': 'item.frostbound.wish_answer'}},
        {'type': 'minecraft:set_lore', 'mode': 'replace_all', 'lore': [{'translate': f'letter.frostbound.answer.{k}.{n}', 'color': 'gray', 'italic': False} for n in range(len(lines))]}]} for k, lines in enumerate(ANSWERS)]
    gifts = [('minecraft:cookie', 8, 3, 6), ('minecraft:golden_carrot', 6, 1, 3), ('minecraft:glowstone_dust', 6, 2, 5), ('minecraft:candle', 5, 1, 3), ('minecraft:amethyst_shard', 5, 1, 3), ('minecraft:gold_ingot', 4, 1, 2), ('minecraft:name_tag', 2, 1, 1), ('minecraft:diamond', 1, 1, 1)]
    write(f'{DATA}/frostbound/loot_table/gameplay/wish_answer.json', {'type': 'minecraft:gift', 'pools': [
        {'rolls': 1, 'entries': words},
        {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': n, 'weight': w, 'modifier': [{'type': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': a, 'max': b}}]} for n, w, a, b in gifts]}]})
