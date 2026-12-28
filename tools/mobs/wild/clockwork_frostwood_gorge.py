"""clockwork_frostwood_gorge: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py."""
import math

from keys import WAYS, pos, rot, solve, spot
from wildkit import *

LAND = 'clockwork_frostwood_gorge'

BRASS = ramp('#74532f', '#94703f', '#b48c55', '#cba56c', n=6)
IRON = ramp('#3e4448', '#565d61', '#70777a', '#8a9090', n=6)


def turned(f, tones=BRASS, hub=None):
    """A small cogwheel or a disc seen from the side: worn in the middle, the corners cut off."""
    f.material(tones[1:5], grain=.8, fall=.9)
    for a in (f.left, f.right, f.front, f.back):
        h, w = a.shape[:2]
        if min(h, w) > 2 and hub is not None:
            a[h // 2 - 1:h // 2 + 1, w // 2 - 1:w // 2 + 1] = [[f.pick(hub) for _ in range(2)] for _ in range(2)]


# ---------------------------------------------------------------------------------------------------- wind-up hare
def wind_up_hare():
    r = Rig('wind_up_hare', 64, seed=823, visible=(2, 2))
    fur = ramp('#8b6d52', '#a68767', '#bd9e7e', '#d2b898', n=7)
    pale = ramp('#c6b49c', '#dccdb8', '#ebe0d0', n=5)
    root = r.bone('root')
    body = root.bone('body', (0, 6, 3))

    def coat(f):
        f.material(fur, grain=.9, fall=1.7, streak=.3)
        for side in (f.left, f.right):                                                    # the light belly comes up a little way on both sides
            for x in range(side.shape[1]):
                side[-1, x] = f.pick(pale[:3])
                if f.rng.random() < .45:
                    side[-2, x] = mix(side[-2, x], pale[1], .5)
        f.bottom[:] = [[f.pick(pale[:3]) for _ in range(f.w)] for _ in range(f.d)]
    body.cube((-3, 4, 0), (6, 6, 6), coat)
    body.cube((-2.5, 4.4, -5), (5, 5, 5), coat)
    body.cube((-2, 9.8, .9), (4, 1, 4), lambda f: f.material(fur[1:5], grain=.8, streak=.3))                                       # a hare's back is an arch

    def seam(f):
        """Where its two halves are screwed together the plush has worn off."""
        f.material(BRASS[1:5], grain=.7, fall=1.2)
        for a in (f.left, f.right, f.top):
            a[::2, 0] = [mix(p, BRASS[0], .55) for p in a[::2, 0]]
    body.cube((-3, 4, -.6), (6, 6, 1), seam, inflate=.16)

    tail = body.bone('tail', (0, 8, 6))
    tail.cube((-1.5, 7, 5.6), (3, 3, 2), lambda f: f.material(pale, grain=.8, fall=1))

    # the key. Its shaft leans back, and it turns about it
    seat = body.bone('key_seat', (0, 10.2, 2.5), (38, 0, 0))
    seat.cube((-1, 9.2, 1.5), (2, 2, 1), lambda f: f.material(IRON[1:5], grain=.6))
    key = seat.bone('key', (0, 10.2, 2.5))
    key.cube((-.5, 9.7, 2.5), (1, 1, 5), lambda f: f.material(BRASS[1:5], grain=.6))
    key.cube((-1, 9.2, 6.2), (2, 2, 1), lambda f: f.material(BRASS[1:5], grain=.6), inflate=.08)

    def bow(f):
        f.material(BRASS[1:], grain=.8, fall=1.1)
        for a in (f.front, f.back):
            a[1:3, 1:3] = 0
            a[0, 0 if a is f.front else 3] = a[3, 0 if a is f.front else 3] = 0
    for sx in (-1, 1):
        key.cube((.8 if sx > 0 else -4.8, 8.2, 6.2), (4, 4, 1), bow, mirror=sx > 0, share='bow')

    head = body.bone('head', (0, 8.6, -4.2))

    def skull(f):
        f.material(fur[1:], grain=.7, fall=.9)
        f.stamp('front', 0, 2, ['.....', '.ppp.', 'ppppp'], {'p': pale[2]})
        f.front[3, 2] = C('#6b4a44')                                                       # nose
        for side, x in ((f.right, 3), (f.left, 1)):
            side[2, x] = C('#231a17')
            side[1, x] = mix(side[1, x], fur[-1], .6)
            side[4, :] = [f.pick(pale[:3]) for _ in range(side.shape[1])]
        f.bottom[:] = [[f.pick(pale[:3]) for _ in range(f.w)] for _ in range(f.d)]
    head.cube((-2.5, 7.4, -8.6), (5, 5, 5), skull)
    head.cube((-1.5, 7.6, -9.6), (3, 2, 1), lambda f: f.material(pale[1:], grain=.6, fall=.6).stamp('front', 1, 0, ['n'], {'n': '#6b4a44'}), inflate=-.06)

    def ear(f):
        f.material(fur[1:6], grain=.7, fall=-.8)
        for y in range(f.h):
            f.front[y, 0 if f.w < 2 else 1] = mix(f.front[y, 1], '#b98a7c', .55)
        f.top[:] = C(fur[1])
    for side, sx in (('r', -1), ('l', 1)):
        e = head.bone(f'ear_{side}', (sx * 1.5, 12.2, -5), (-14, 0, sx * 5))
        e.cube((sx * 1.5 - 1, 12, -5.5), (2, 4, 1), ear, mirror=sx > 0, share='ear')
        t = e.bone(f'ear_tip_{side}', (sx * 1.5, 16, -5))
        t.cube((sx * 1.5 - 1, 16, -5.5), (2, 4, 1), ear, mirror=sx > 0, share='ear_tip', inflate=-.03)

    for side, sx in (('r', -1), ('l', 1)):
        fore = body.bone(f'leg_f{side}', (sx * 1.6, 5.6, -3.6))
        fore.cube((sx * 1.6 - 1, 0, -4.6), (2, 6, 2), lambda f: f.material(fur[1:], grain=.7, fall=.6).rows(4, 6, pale[1:4]), mirror=sx > 0, share='fore', inflate=-.1)
        hip = root.bone(f'leg_h{side}', (sx * 2.6, 6, 3.2))
        hip.cube((sx * 2.9 - 1, 2.6, .8), (2, 5, 5), coat, mirror=sx > 0, share='haunch', inflate=.05)
        cog = hip.bone(f'cog_{side}', (sx * 4.2, 5.4, 3.3))                                # the joint: it turns whenever the leg does
        cog.cube((sx * 4.2 - .5, 3.9, 1.8), (1, 3, 3), lambda f: turned(f, hub=BRASS[:2]), mirror=sx > 0, share='cog', inflate=-.12)
        cog.cube((sx * 4.2 - .5, 3.9, 1.8), (1, 3, 3), lambda f: turned(f), mirror=sx > 0, share='cog45', rot=(45, 0, 0), pivot=(sx * 4.2, 5.4, 3.3), inflate=-.2)
        foot = hip.bone(f'foot_{side}', (sx * 2.7, 1.4, 4.6))
        foot.cube((sx * 2.7 - 1, 0, -1), (2, 1, 7), lambda f: f.material(pale[:4], grain=.7, fall=.3), mirror=sx > 0, share='foot')
        foot.cube((sx * 2.7 - 1, 1, 3.4), (2, 2, 2), lambda f: f.material(fur[:5], grain=.7), mirror=sx > 0, share='hock', inflate=-.12)

    SIDES = (('r', -1), ('l', 1))
    long = 4.0
    a = r.anim('misc.idle', long, True)
    a.wave('head', (2, 0, 0)).wave('body', (1, 0, 0), phase=.1).wave('ear_l', (0, 0, 4), cycles=2, phase=.2).wave('ear_r', (0, 0, 4), phase=.6).wave('tail', (0, 5, 0), cycles=2)
    a.rot('key', (0, (0, 0, 0)), (long, (0, 0, 360)))
    # (the cogs in its hips turn with its legs, and with nothing else)

    # Three hops, each slower than the one before, and the third is never finished: it stands on the toes of one foot with everything else in the air. What lifts it off the snow is a real jump (see
    # WindUpHare.hop): off on tick 2, down on tick 9, and the second time off on 16 and down on 21. Here are only its limbs
    HANG = {'body': (-20, 0, 0), 'head': (12, 0, 0), 'leg_fr': (-66, 0, 0), 'leg_fl': (-48, 0, 0), 'leg_hr': (58, 0, 0), 'foot_r': (34, 0, 0), 'leg_hl': (10, 0, 0), 'foot_l': (34, 0, 0),
            'ear_r': (-8, 0, 0), 'ear_l': (-14, 0, 0), 'ear_tip_l': (0, 0, 0), 'ear_tip_r': (0, 0, 0)}
    UP = (0, 3.4, 0)
    Z = (0, 0, 0)
    TUCK = {'body': (12, 0, 0), 'head': (-6, 0, 0), 'leg_fr': (18, 0, 0), 'leg_fl': (18, 0, 0), 'leg_hr': (-22, 0, 0), 'leg_hl': (-22, 0, 0), 'foot_r': (10, 0, 0), 'foot_l': (10, 0, 0),
            'ear_r': (14, 0, 0), 'ear_l': (14, 0, 0)}
    LEAP = {'body': (-16, 0, 0), 'head': (10, 0, 0), 'leg_fr': (-46, 0, 0), 'leg_fl': (-40, 0, 0), 'leg_hr': (52, 0, 0), 'leg_hl': (46, 0, 0), 'foot_r': (24, 0, 0), 'foot_l': (24, 0, 0),
            'ear_r': (-34, 0, 0), 'ear_l': (-34, 0, 0)}

    def through(a, *steps):
        """(time, pose, how much of it, how it is got to): all of its limbs together, the ears a little late."""
        for bone in sorted(set(HANG) | set(TUCK)):
            late = .05 if bone.startswith('ear') else 0
            rot(a, bone, *[(min(t + (late if 0 < t < a.length else 0), a.length), tuple(v * much for v in pose_.get(bone, Z)), *how) for t, pose_, much, *how in steps])
        return a
    a = through(r.anim('misc.rundown', 3.0, 'hold_on_last_frame'), (0, {}, 1), (.1, TUCK, 1.1), (.19, LEAP, 1.1, 'stop'), (.3, LEAP, .7), (.43, TUCK, -.3), (.53, TUCK, 1.1, 'stop'), (.66, {}, 1),
                (.8, TUCK, 1), (.89, LEAP, .75, 'stop'), (1.03, TUCK, -.2), (1.17, TUCK, 1.3, 'stop'), (1.5, {}, 1), (1.6, {}, 1), (1.92, TUCK, 1), (2.25, HANG, .55), (2.33, HANG, .5), (2.62, HANG, .86), (2.68, HANG, .82), (2.88, HANG, 1.03), (3.0, HANG, 1))
    pos(a, 'root', (0, Z), (1.92, Z), (2.25, (0, 1.7, 0)), (2.33, (0, 1.6, 0)), (2.62, (0, 2.9, 0)), (2.68, (0, 2.8, 0)), (2.88, (0, 3.5, 0)), (3.0, UP))
    pos(a, 'body', (0, Z), (.1, (0, -.5, 0)), (.19, Z), (.43, Z), (.53, (0, -.6, 0)), (.66, Z), (.8, (0, -.5, 0)), (.89, Z), (1.03, Z), (1.17, (0, -.8, 0)), (1.5, Z), (1.6, Z), (1.92, (0, -.5, 0)), (2.25, Z), (3.0, Z))
    rot(a, 'key', (0, Z), (.6, (0, 0, 540), 'even'), (1.5, (0, 0, 900), 'stop'), (2.33, (0, 0, 1010)), (2.8, (0, 0, 1086), 'stop'), (2.86, (0, 0, 1076)), (3.0, (0, 0, 1080)))
    for side, sx in SIDES:
        rot(a, f'cog_{side}', (0, Z), (.1, Z), (.45, (150, 0, 0), 'stop'), (.8, (170, 0, 0)), (1.05, (260, 0, 0), 'stop'), (1.92, (280, 0, 0)), (2.88, (362, 0, 0)), (3.0, (360, 0, 0)))

    def held(a, end, pose, up=None):
        for bone, turn in pose.items():
            a.rot(bone, (0, turn), (end, turn))
        if up:
            a.pos('root', (0, up), (end, up))
    a = r.anim('misc.stuck', 4.0, True)                                                    # not a hair moves, except that it is not quite in balance. One ear gives up
    held(a, 4.0, HANG, UP)
    a.wave('root', (.8, 0, 1.6))
    droop = [(0, 0), (.5, 0), (1.4, 62), (1.6, 54), (1.8, 58), (3.4, 58), (3.55, -6), (3.7, 3), (4.0, 0)]
    a.rot('ear_tip_l', *[(t, (v, 0, 0)) for t, v in droop])
    a.rot('key', (0, Z), (1.0, Z), (1.05, (0, 0, 7)), (1.15, Z), (2.5, Z), (2.55, (0, 0, 7)), (2.65, Z), (4.0, Z))                 # it tries

    # somebody turns the key: four quarters and a bit, and with each of them it comes a little more to itself
    TURNS = (.35, .85, 1.35, 1.85)
    WIND = 2.4

    def cranks(sign=-1):
        keys, at = [(0, Z)], 0
        for t in TURNS:
            keys += [(t, (0, 0, at)), (t + .22, (0, 0, at + sign * 98)), (t + .3, (0, 0, at + sign * 90))]
            at += sign * 90
        return keys + [(WIND, (0, 0, at))]
    a = r.anim('misc.wound', WIND, 'hold_on_last_frame')
    held(a, WIND, {k: v for k, v in HANG.items() if k not in ('head', 'ear_r', 'ear_l')}, UP)
    a.rot('key', *cranks())
    a.rot('root', (0, Z), *[k for i, t in enumerate(TURNS) for k in ((t, Z), (t + .1, (2 + i, 0, -3 - i)), (t + .2, (-1, 0, 2 + i)), (t + .32, Z))], (2.2, Z), (2.26, (0, 0, 3)), (2.32, (0, 0, -3)), (WIND, Z))
    a.rot('head', (0, HANG['head']), *[k for i, t in enumerate(TURNS) for k in ((t, (12 - 5 * i, 0, 0)), (t + .12, (2 - 5 * i, 0, 0)))], (WIND, (-10, 0, 0)))
    for side, sx in SIDES:
        a.rot(f'ear_{side}', (0, HANG[f'ear_{side}']), *[(t + .2, (-8 + 7 * i, 0, 0)) for i, t in enumerate(TURNS)], (2.2, (16, 0, 0)), (WIND, (18, 0, 0)))

    # and this is how one turns it: sitting up, both paws on the bow, with one's whole weight
    SIT = {'body': (-58, 0, 0), 'head': (46, 0, 0), 'leg_fr': (-26, 0, 8), 'leg_fl': (-26, 0, -8), 'tail': (30, 0, 0)}
    LOW = (0, .6, 0)
    a = r.anim('misc.wind', WIND, 'hold_on_last_frame')
    for bone, turn in SIT.items():
        if bone.startswith('leg_f'):
            continue
        a.rot(bone, (0, Z), (.3, turn), (WIND, turn))
    a.pos('body', (0, Z), (.3, LOW), (WIND, LOW))
    for side, sx in SIDES:
        base = SIT[f'leg_f{side}']
        keys = [(0, Z), (.3, base)]
        for t in TURNS:
            keys += [(t, base), (t + .22, (base[0] - sx * 26, 0, base[2] - 10)), (t + .42, base)]
        a.rot(f'leg_f{side}', *keys, (WIND, base))
        a.rot(f'ear_{side}', (0, Z), (.3, (10, 0, 0)), *[k for t in TURNS for k in ((t, (10, 0, 0)), (t + .24, (-22, 0, 0)), (t + .4, (14, 0, 0)))], (WIND, (0, 0, 0)))
    a.rot('head', (0, Z), (.3, SIT['head']), *[k for t in TURNS for k in ((t, SIT['head']), (t + .2, (58, 0, 9)), (t + .4, (44, 0, 0)))], (WIND, SIT['head']))
    a.rot('key', (0, Z), (.5, (0, 0, 420)), (1.3, (0, 0, 800)), (2.0, (0, 0, 1050)), (2.25, (0, 0, 1086)), (2.3, (0, 0, 1076)), (WIND, (0, 0, 1080)))                      # its own runs down with every turn

    a = r.anim('misc.spent', 4.0, True)                                                    # both paws still up. It had only just enough for one of them
    held(a, 4.0, SIT)
    a.pos('body', (0, LOW), (4.0, LOW))
    a.wave('root', (1.4, 0, .7))
    a.rot('ear_tip_r', *[(t, (v, 0, 0)) for t, v in droop])
    a.rot('key', (0, Z), (1.7, Z), (1.75, (0, 0, 7)), (1.85, Z), (4.0, Z))
    a = r.anim('misc.rewound', WIND, 'hold_on_last_frame')
    held(a, WIND, {k: v for k, v in SIT.items() if k != 'head'})
    a.pos('body', (0, LOW), (WIND, LOW))
    a.rot('key', *cranks())
    a.rot('root', (0, Z), *[k for i, t in enumerate(TURNS) for k in ((t, Z), (t + .1, (2 + i, 0, 3 + i)), (t + .2, (-1, 0, -2 - i)), (t + .32, Z))], (WIND, Z))
    a.rot('head', (0, SIT['head']), *[(t + .15, (46 - 9 * i, 0, 0)) for i, t in enumerate(TURNS)], (WIND, (18, 0, 0)))
    for side, sx in SIDES:
        a.rot(f'ear_{side}', (0, Z), *[(t + .2, (-6 + 7 * i, 0, 0)) for i, t in enumerate(TURNS)], (WIND, (20, 0, 0)))

    # A hop with four turns behind it. The jump itself is a real one again: off on tick 3, and down on tick 13
    WOKEN = {**HANG, 'head': (-10, 0, 0), 'ear_r': (18, 0, 0), 'ear_l': (18, 0, 0)}
    a = through(r.anim('misc.spring', 1.4, 'hold_on_last_frame'), (0, WOKEN, 1), (.14, TUCK, 1.6), (.24, LEAP, 1.3, 'stop'), (.42, LEAP, .8), (.6, TUCK, -.4), (.72, TUCK, 1.6, 'stop'), (.88, TUCK, -.25), (1.0, {}, 1), (1.4, {}, 1))
    pos(a, 'root', (0, UP), (.12, Z), (1.4, Z))
    pos(a, 'body', (0, Z), (.14, (0, -.8, 0)), (.24, Z), (.6, Z), (.72, (0, -.9, 0)), (.88, Z), (1.4, Z))

    def shakes(a, t, more=()):
        rot(a, 'root', (0, Z), *more, (t, Z), (t + .06, (0, 6, 0)), (t + .13, (0, -6, 0)), (t + .2, (0, 5, 0)), (t + .27, (0, -3, 0)), (t + .34, Z), (a.length, Z))
        rot(a, 'tail', (0, Z), (t + .04, Z), (t + .1, (0, 16, 0)), (t + .17, (0, -16, 0)), (t + .24, (0, 12, 0)), (t + .32, Z), (a.length, Z))
    shakes(a, 1.0)
    rot(a, 'key', (0, Z), (.84, (0, 0, 900), 'stop'), (1.4, (0, 0, 1080)))

    def glad(name, long, off, down, wait=0):
        """The same for one that has been sitting up: down on all fours first. And in the air it throws its hind legs to one side, as hares do that are glad."""
        sat = {**{k: v for k, v in SIT.items() if k != 'tail'}, 'ear_r': (12, 0, 0), 'ear_l': (12, 0, 0)}
        nod = [(.12, {**sat, 'head': (58, 0, 0)}, 1), (.24, {**sat, 'head': (42, 0, 0)}, 1), (wait, sat, 1)] if wait else []
        a = through(r.anim(name, long, 'hold_on_last_frame'), (0, sat, 1), *nod, (off - .02, TUCK, 1.5), (off + .09, LEAP, 1.2, 'stop'), (down - .16, LEAP, .7), (down - .04, TUCK, -.4), (down + .08, TUCK, 1.4, 'stop'), (down + .25, TUCK, -.2),
                    (down + .36, {}, 1), (long, {}, 1))
        pos(a, 'body', (0, LOW), (wait, LOW), (off - .02, (0, -.8, 0)), (off + .09, Z), (down - .04, Z), (down + .08, (0, -.9, 0)), (down + .25, Z), (long, Z))
        way = 1 if wait else -1
        shakes(a, down + .32, ((off, Z), ((off + down) / 2, (0, way * 26, way * 14)), (down, Z)))
        rot(a, 'key', (0, Z), (off, Z), (down + .2, (0, 0, 900), 'stop'), (long, (0, 0, 1080)))
    glad('misc.bound', 1.5, .3, .75)
    glad('misc.cheer', 1.9, .65, 1.05, .4)
    a = r.anim('misc.look', 2.0, 'hold_on_last_frame')                                     # and who was that
    a.rot('body', (0, Z), (.08, (3, 0, 0)), (.34, (-47, 0, 0)), (.44, (-44, 0, 0)), (1.42, (-44, 0, 0)), (1.86, (3, 0, 0)), (2.0, Z))
    a.rot('head', (0, Z), (.34, (38, 0, 0)), (.52, (36, 52, 0)), (.8, (36, 52, 0)), (1.0, (36, -60, 0)), (1.18, (36, -60, 0)), (1.27, (28, -74, 0)), (1.46, (28, -74, 0)), (1.86, (-2, -8, 0)), (2.0, Z))
    a.rot('tail', (0, Z), (.34, (26, 0, 0)), (1.42, (26, 0, 0)), (1.86, Z), (2.0, Z))
    for side, sx in SIDES:
        a.rot(f'leg_f{side}', (0, Z), (.34, (18 + sx * 4, 0, 0)), (1.42, (18 - sx * 3, 0, 0)), (1.8, (-6, 0, 0)), (1.9, Z), (2.0, Z))
        a.rot(f'ear_{side}', (0, Z), (.3, (12, 0, 0)), (.42, (-14, 0, 0)), (1.18, (-6, 0, 0)), (1.27, (24, 0, 0)), (1.5, (20, 0, 0)), (1.9, (-8, 0, 0)), (2.0, Z))
    a.rot('key', (0, Z), (2.0, (0, 0, 360)))
    return r


# ----------------------------------------------------------------------------------------------------- frozen jack
VERDIGRIS = ramp('#485b5a', '#617a78', '#7f9994', '#a0b6ae', n=7)
COPPER = ramp('#54392b', '#70503c', '#8d674e', n=5)
ICE = ramp('#5f8fa8', '#8ab8cb', '#b6d6e0', '#d8ebef', n=6)
RIME = ramp('#b3c8cf', '#d3e2e6', '#ecf4f5', n=4)
BEAT = .6


def frozen_jack():
    r = Rig('frozen_jack', 128, seed=1204, visible=(4, 4))
    root = r.bone('root')

    def sheet(f):
        """Sheet copper that has stood in the weather for two hundred years: green, with the brown still showing where the water never ran."""
        f.material(VERDIGRIS, grain=.9, fall=1.4, streak=.5)
        for a in f.sides():
            h, w = a.shape[:2]
            for x in range(w):
                if f.rng.random() < .3:
                    y = int(f.rng.integers(max(1, h // 2), h + 1))
                    for k in range(y, h):
                        a[k, x] = mix(a[k, x], COPPER[2], .55)

    def ice(alpha=205, faces=None):
        def paint(f):
            f.material(ICE, grain=.6, fall=1.3, streak=.25)
            f.alpha(alpha, faces)
        return paint

    def drip(f):
        """An icicle: broad where it hangs, a point below."""
        f.material(ICE[2:], grain=.4, fall=-.6)
        f.alpha(215)

    def hang(bone, x, y, z, long, thick=1, tag=''):
        """Two boxes make a point that hangs down from y."""
        half = long // 2
        if thick == 2:
            bone.cube((x - 1, y - (long - half), z - 1), (2, long - half, 2), drip, share=f'drip2_{long - half}', inflate=-.1)
        else:
            bone.cube((x - .5, y - (long - half), z - .5), (1, long - half, 1), drip, share=f'drip1_{long - half}', inflate=.12)
        bone.cube((x - .5, y - long, z - .5), (1, half, 1), drip, share=f'tip_{half}', inflate=-.16)

    for side, sx in (('r', -1), ('l', 1)):
        leg = root.bone(f'leg_{side}', (sx * 2.3, 13, .5))
        leg.cube((sx * 2.3 - 1.5, 2, -1), (3, 11, 3), lambda f: ice(235)(f) or f.rows(0, 4, COPPER[1:4], jitter=2), mirror=sx > 0, share='leg')
        foot = leg.bone(f'foot_{side}', (sx * 2.3, 2, .5))
        foot.cube((sx * 2.3 - 2, 0, -3), (4, 2, 6), sheet, mirror=sx > 0, share='shoe')
        foot.cube((sx * 2.3 - 1, .2, -5), (2, 1, 2), sheet, mirror=sx > 0, share='toe')

    body = root.bone('body', (0, 13, .5))
    skirt = body.bone('skirt', (0, 18, .5))

    def tails(f):
        sheet(f)
        f.front[1:, 2:-2] = 0                                                              # open in front: the pendulum needs the room
        f.front[4:, 1:-1] = 0
        f.bottom[:] = 0
        f.tatter(2)
    skirt.cube((-5, 9, -3), (10, 9, 7), tails, inflate=.12)
    for x, z, long in ((-4.4, -2.4, 4), (4.3, -2.3, 6), (-4.5, 3.3, 5), (4.4, 3.2, 3), (0, 3.4, 6)):
        hang(skirt, x, 10, z, long)

    # the chest is the case of a clock. First what is in it, then the pane before it: what is drawn later lies in front
    chest = body.bone('chest', (0, 18, .5))
    chest.cube((-5, 18, 1), (10, 12, 3), sheet)
    chest.cube((-3, 20, .4), (6, 8, 1), lambda f: f.material(ramp('#1d2629', '#2a3639', '#36454a', n=4), grain=.6, fall=.8), inflate=-.02)
    pendulum = chest.bone('pendulum', (0, 28, -1))
    pendulum.cube((-.5, 11, -1.9), (1, 17, 1), lambda f: f.material(BRASS[1:4], grain=.4), inflate=-.2)

    def bob(f):
        f.material(BRASS[2:], grain=.5, fall=.9)
        f.lit['front'][1:-1, 1:-1] = f.h > 2                                               # the one warm thing about him
    pendulum.cube((-2, 7.6, -2.4), (4, 4, 1), bob)
    pendulum.cube((-1, 11.6, -2.4), (2, 1, 1), bob, inflate=-.1)
    pendulum.cube((-1, 6.6, -2.4), (2, 1, 1), bob, share='bob_end', inflate=-.1)
    for sx in (-1, 1):
        chest.cube((3 if sx > 0 else -5, 18, -3), (2, 10, 4), sheet, mirror=sx > 0, share='post')
    chest.cube((-5, 28, -3), (10, 2, 4), sheet, inflate=-.02)

    def pane(f):
        """What the glass of the case has grown at its rim. The middle has stayed free, or one would not see what goes there."""
        f.material(ICE[2:], grain=.5, fall=.5)
        for a in f.all():
            a[..., 3] = 0
        for a in (f.front, f.back):
            h, w = a.shape[:2]
            for y in range(h):
                for x in range(w):
                    if min(x, y, w - 1 - x, h - 1 - y) == 0 and f.rng.random() < .85:
                        a[y, x, 3] = int(f.rng.integers(150, 200))
    chest.cube((-3, 20, -2.8), (6, 8, 1), pane)

    def mantle(f):
        sheet(f)
        f.frost(RIME, .5, depth=2)
    chest.cube((-7, 28.4, -3.6), (14, 3, 8), mantle)
    for x, z, long in ((-6.3, -3, 4), (-3.6, -3.1, 3), (6.2, -2.8, 6), (6.3, 3.6, 4), (-6.2, 3.5, 5), (-1.6, 3.8, 3), (2.6, 3.7, 5)):
        hang(chest, x, 28.8, z, long)

    # a head of ice with nothing in it, and for a hat the roof of the tower
    head = chest.bone('head', (0, 31, 0))

    def face(f):
        ice(238)(f)
        f.front[:, 0] = f.front[:, -1] = C(ICE[1])
        f.stamp('front', 1, 2, ['dd..dd', 'kk..kk', 'kd..dk'], {'d': '#3b5866', 'k': '#10191f'})
        for y in range(4, 7):                                                             # and hollow cheeks
            for x in (1, 6):
                f.front[y, x] = mix(f.front[y, x], ICE[0], .5)
    head.cube((-4, 31, -3.4), (8, 7, 7), face)
    for x, long in ((-2.4, 2), (-.4, 7), (.9, 4)):                               # what ran down his chin
        hang(head, x, 31.6, -3.1, long)
    roof = head.bone('roof', (0, 37.5, 0), (-4, 0, 3))

    def shingle(f):
        sheet(f)
        for a in f.sides():
            a[-1] = [mix(p, COPPER[1], .35) for p in a[-1]]
        for y in range(f.d):
            for x in range(f.w):
                if f.rng.random() < .7:
                    f.top[y, x] = f.pick(RIME)
    for k, (w, h) in enumerate(((13, 1), (9, 3), (6, 5), (4, 5), (2, 4))):
        y = 37.4 + sum(b for _, b in ((13, 1), (9, 3), (6, 5), (4, 5), (2, 4))[:k])
        roof.cube((-w / 2, y, -w / 2), (w, h, w), shingle)
    roof.cube((-1, 55.2, -1), (2, 2, 2), lambda f: f.material(BRASS[1:5], grain=.6, fall=1), inflate=.3)
    for x, z, long in ((-6, -6, 4), (-2, -6, 2), (3, -6, 3), (6, -3, 5), (-6, 2, 3), (6, 5.9, 4), (-5.9, 6, 5), (1, 6, 3)):
        hang(roof, x, 37.6, z, long)

    # both arms are one lever, as in every striker of a tower clock: they only go up and down
    arms = chest.bone('arms', (0, 29, -.4), (-40, -30, 0))
    for side, sx in (('r', -1), ('l', 1)):
        arm = arms.bone(f'arm_{side}', (sx * 6.4, 29, -.4), (0, 0, sx * 32))
        arm.cube((sx * 6.4 - 1.5, 18, -1.9), (3, 12, 3), lambda f: ice(235)(f) or f.rows(9, 12, ICE[3:]), mirror=sx > 0, share='arm', inflate=.03 if sx > 0 else 0)
        arm.cube((sx * 6.4 - 2, 23, -2.4), (4, 7, 4), sheet, mirror=sx > 0, share='sleeve')
    hammer = arms.bone('hammer', (0, 19.6, -.4), (-44, 0, 0))
    hammer.cube((-1, 18.6, -20), (2, 2, 25), lambda f: f.material(ramp('#43362d', '#5a493c', '#715d4c', n=5), grain=.8, streak=.2))

    def iron(f):
        f.material(IRON, grain=.8, fall=1.2)
        for a in (*f.sides(), f.top, f.bottom):
            a[0] = [mix(p, IRON[-1], .4) for p in a[0]]
    hammer.cube((-3, 14, -26), (6, 11, 6), iron)
    hammer.cube((-3, 17.6, -26), (6, 4, 6), sheet, inflate=.14)
    hammer.cube((-3, 24, -26), (6, 2, 6), lambda f: ice(225)(f), inflate=.3)

    Z = (0, 0, 0)
    beat = BEAT
    a = r.anim('misc.idle', 4 * beat, True)                                               # the pendulum is not in here nor anywhere else: it goes by the great clock, and the renderer swings it
    a.wave('chest', (.9, 0, 0)).wave('head', (.8, 0, 0), phase=.8).wave('arms', (.8, 0, 0), phase=.15).wave('skirt', (.7, 0, 0), phase=.6)

    # Both soles stay where they are on the snow, whatever the hips do; the leg that gets too short for it goes up on its toe.
    ANKLE, SHIN, TOE, HIP = 2, 11, 5.5, .5

    def stands(hip, right, left):
        """How far the hips have gone forward, and where the two feet stand: pose of root, legs and feet."""
        def reach(foot): return SHIN ** 2 - (hip - foot) ** 2
        high = max(math.sqrt(reach(f)) for f in (right, left))
        pose = {'root': (0, 0, 0, 0, high - SHIN, -hip)}
        for side, foot in (('r', right), ('l', left)):
            def off(v):
                leg, sole = (math.radians(q) for q in v)
                y = high + ANKLE - SHIN * math.cos(leg)
                z = hip + SHIN * math.sin(leg)
                return (y - TOE * math.sin(sole) - ANKLE * math.cos(sole), z + TOE * math.cos(sole) - ANKLE * math.sin(sole) - foot - TOE)
            leg, sole = solve(off, (math.degrees(math.asin((foot - hip) / SHIN)), 2))
            pose[f'leg_{side}'] = (-leg, 0, 0)
            pose[f'foot_{side}'] = (leg + sole, 0, 0)
        return pose

    def pose(hip=0, right=0, left=0, body=0, chest=0, head=0, arms=Z, hammer=0, skirt=0, turn=0):
        return {**stands(hip, right, left), 'body': (body, 0, 0), 'chest': (chest, turn, 0), 'head': (head, -turn * .6, 0), 'arms': arms, 'hammer': (hammer, 0, 0), 'skirt': (skirt, 0, 0)}

    IRON_AT, STRUCK = (0, 19, -23), (5.75, -26.6)                                         # the middle of the hammer's head, and where that is when it lies on the snow

    FEET = dict(right=5.5, left=-2)

    def planted(hip, body, chest, head, skirt, shake=0):
        """The same, with the hammer where it has struck: his arms do what they have to."""
        def so(arms, hammer): return pose(**FEET, hip=hip, body=body, chest=chest, head=head + shake, skirt=skirt, turn=shake, arms=(arms, 30, 0), hammer=hammer)

        def off(v):
            p = spot(r, so(*v), 'hammer', IRON_AT)
            return p[1] - STRUCK[0], p[2] - STRUCK[1]
        return so(*solve(off, (16, 66)))

    def drags(from_, *keys):
        """From one such pose to the next, (time, numbers of planted, how), in small steps, so that the hammer does not stir on the way either."""
        out = []
        for t, to, *how in keys:
            t0, was = from_
            for i in range(1, 5):
                f = i / 4
                g = WAYS[how[0] if how else 'soft'](f)
                out.append((t0 + (t - t0) * f, planted(*(p + (q - p) * g for p, q in zip(was, to))), 'even'))
            from_ = (t, to)
        return out

    def play(a, keys):
        """keys: (time, pose, how it is got to). Head and coat come a little late, as all that hangs does."""
        for bone in keys[0][1]:
            late = {'skirt': .06, 'head': .03}.get(bone, 0)
            for n, write_ in ((0, rot), (3, pos)):
                row = [(min(k[0] + (late if 0 < k[0] < a.length else 0), a.length), (tuple(k[1][bone]) + (0,) * 6)[n:n + 3], *k[2:]) for k in keys]
                if any(any(v) for _, v, *_ in row):
                    write_(a, bone, *row)
        return a

    # Tick, up; tick, higher; and on the third beat it comes down. Between two beats he stands. The blow lands exactly on its beat
    REST = pose()
    HALF, HALF_OVER = (pose(**FEET, hip=1, body=-2 * k, chest=-4 * k, head=3, arms=(-36 * k, 30, 0), hammer=48 * k, skirt=2) for k in (1, 1.12))
    HIGH, HIGHEST = pose(**FEET, hip=.9, body=-5, chest=-8, head=-3, arms=(-74, 30, 0), hammer=70, skirt=5), pose(**FEET, hip=.5, body=-9, chest=-13, head=2, arms=(-82, 30, 0), hammer=76, skirt=8)
    LANDS, DOWN, DEEP = (2.6, 11, 13, -4, 4), (3.4, 19, 17, -14, -14), (3.9, 23, 20, 2, -24)
    a = r.anim('attack.hours', 9 * beat, 'hold_on_last_frame')
    keys = [(0, REST)]
    for hit in (2, 5, 8):
        t = hit * beat
        if hit > 2:
            keys += [(t - 2 * beat, planted(*DOWN)), *drags((t - 2 * beat, DOWN), (t - 2 * beat + .1, DEEP))]                       # into the knees, and up with it
        keys += [(t - 2 * beat + .36, HALF_OVER), (t - 2 * beat + .47, HALF), (t - beat, HALF), (t - beat + .28, HIGH), (t - .3, HIGH), (t - .19, HIGHEST), (t, planted(*LANDS), 'fall'),
                 *drags((t, LANDS), (t + .1, DEEP, 'stop'), (t + .32, DOWN))]
    play(a, [*keys, (9 * beat, planted(*DOWN))])

    # and then it has frozen to the ground. Three times he pulls, each time with more of himself, and the hammer does not stir. Then it does
    ONE, TWO, THREE = (2.4, 13, 10, -2, -4), (1.3, 10, 5, 6, 4), (.5, 8, 1, 12, 10)

    def shakes(t, k, by): return [(t + .05 * i, planted(*k, by if i % 2 else -by)) for i in range(1, 4)]
    a = r.anim('attack.heave', 5 * beat, 'hold_on_last_frame')
    t1, t2, t3 = beat, 2 * beat, 3 * beat
    keys = [(0, planted(*DOWN)), *drags((0, DOWN), (.36, DOWN), (t1, DEEP), (t1 + .14, ONE, 'stop'), (t1 + .3, ONE), (t2 - .2, DOWN), (t2, DEEP), (t2 + .16, TWO, 'stop')), *shakes(t2 + .16, TWO, 1.2),
            *drags((t2 + .31, TWO), (t3 - .12, DOWN), (t3, DEEP), (t3 + .16, THREE, 'stop')), *shakes(t3 + .16, THREE, 1.8)]
    BACK = dict(right=-1, left=-5)
    keys += [(t3 + .5, pose(right=2, left=-4.5, hip=-2, body=-13, chest=-15, head=16, arms=(-34, 2, 0), hammer=18, skirt=18), 'stop'),
             (t3 + .74, pose(**BACK, hip=-3.4, body=-6, chest=-9, head=8, arms=(-24, -4, 0), hammer=8, skirt=-8)),
             (t3 + .95, pose(**BACK, hip=-2.8, body=5, chest=3, head=-6, arms=(5, 0, 0), hammer=6, skirt=-3)), (t3 + 1.05, pose(right=-.5, left=-2, hip=-1.2, body=1, head=-2, arms=(-2, 0, 0), hammer=-2)),
             (5 * beat, REST)]
    play(a, keys)

    a = r.anim('attack.blow', 2 * beat, 'hold_on_last_frame')                              # the haft across somebody's chest
    ACROSS = dict(right=3.5, left=-2)
    AIM = pose(**ACROSS, hip=.6, body=-4, chest=-2, turn=30, arms=(-32, 40, 0), hammer=10, skirt=4)
    play(a, [(0, REST), (.3, AIM, 'stop'), (.4, pose(**ACROSS, hip=.3, body=-6, chest=-4, turn=36, arms=(-36, 46, 0), hammer=8, skirt=6)),
             (beat, pose(**ACROSS, hip=2.6, body=8, chest=6, turn=-26, arms=(-14, -40, 0), hammer=40, skirt=-8), 'fall'), (.74, pose(**ACROSS, hip=3, body=10, chest=8, turn=-40, arms=(-8, -52, 0), hammer=46, skirt=-14), 'stop'),
             (.95, pose(**ACROSS, hip=1.4, body=5, chest=4, turn=-22, arms=(-6, -26, 0), hammer=26, skirt=4)), (2 * beat, REST)])
    return r


CREATURES = {
    'wind_up_hare': dict(
        name='Wind-Up Hare', rig=wind_up_hare,
        voice={'ambient': ('Wind-Up Hare ticks', loan('block.comparator.click', .25, 1.7)), 'hurt': ('Wind-Up Hare hurts', loan('entity.rabbit.hurt', .8, .85), loan('entity.rabbit.hurt', .8, .95)),
               'death': ('Wind-Up Hare runs down', loan('entity.rabbit.death', .8, .8))},
        sounds={'hop': ('Wind-Up Hare hops', loan('entity.rabbit.jump', .6, .9)), 'stop': ('Something runs down', loan('block.iron_trapdoor.close', .5, 1.7)),
                'wind': ('A key turns', loan('block.vault.insert_item_fail', .7, 1.5), loan('block.vault.insert_item_fail', .7, 1.6)), 'spring': ('Something is wound up again', loan('entity.slime.jump_small', .7, 1.5))},
        loot=[drop('clockwork_scrap', 0, 2), drop('minecraft:rabbit_hide', 0, 1), drop('mainspring', 1, 1, chance=.12)],
        egg=('#a88b6e', [('#92765b', 6), ('#dccdb8', 4)], ([
            '................', '................', '................', '................', '......bb.bb.....', '.....b..b..b....', '.....b..b..b....', '......bb.bb.....', '........b.......',
            '........b.......', '................', '................', '................', '................', '................', '................'], dict(b='#b48c55')))),
    'frozen_jack': dict(
        name='Frozen Jack', rig=frozen_jack,
        voice={'ambient': ('Frozen Jack creaks', loan('entity.iron_golem.damage', .35, .6)), 'hurt': ('Frozen Jack hurts', loan('block.copper.hit', 1, .6), loan('block.copper.hit', 1, .7)),
               'death': ('Frozen Jack stops', loan('block.copper.break', 1, .5))},
        sounds={'tick': ('Something ticks', loan('block.note_block.hat', .7, .7)), 'tock': ('Something ticks louder', loan('block.note_block.hat', 1, .5)),
                'strike': ('Frozen Jack strikes the hour', loan('block.bell.use', 1.6, .5)), 'stuck': ('A hammer has frozen fast', loan('block.glass.hit', .8, .6)),
                'step': ('Frozen Jack moves on', loan('block.copper.step', .7, .7)), 'ring': ('Somebody rings', loan('block.note_block.bell', .4, .5))},
        spawns=(120, 1, 1), fear=10,
        loot=[drop('clockwork_scrap', 0, 2), drop('minecraft:raw_copper', 0, 2), drop('pendulum_bob', 1, 1, chance=.08)],
        egg=('#7b9d8e', [('#5d8176', 6), ('#8d674e', 4)], ([
            '................', '................', '................', '................', '.......b........', '......vvv.......', '.....vvvvv......', '....vvvvvvv.....', '......i.i.......',
            '.....iiiiii.....', '.....kk.kk......', '.......b........', '......bbb.......', '................', '................', '................'], dict(b='#b48c55', v='#587d73', i='#b6d6e0', k='#10191f')))),
}


def drawn(rows, key):
    """An item from sixteen rows of letters."""
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != '.':
                img.putpixel((x, y), C(key[c]))
    return img


METAL = dict(k='#4f3a20', d='#7a5930', m='#a07a45', b='#bf9858', l='#d8b67a', h='#ecd7a4', i='#7ba9bd', w='#c9dfe7', s='#5a4a39')


def mainspring():
    """A flat steel band, wound up, with the end by which it was hung."""
    return drawn(['................', '......kkkkk.....', '....kkblllbkk...', '...kblmdddmbdk..', '...kbmdkkkdmbdk.', '..kbmdkbblkdmdk.', '..klmkblmmbkdmk.', '..klmkbmkkmdkmk.',
                  '..klmkdmkdbdkmk.', '..kbmdkmbldkdmk.', '..kdbmdkkkkdmdk.', '...kdbmmdddmdk..', '....kkdbbmmdkk..', '......kkkkkkdk..', '...........kbdkk', '............kkk.'], METAL)


def pendulum_bob():
    """What was left of the rod, the disc, and the cold that it still has in it."""
    return drawn(['..........ks....', '.........kbs....', '.........kbs....', '........kbs.....', '........kbs.....', '.......kbs......', '.....kkkkkk.....', '....kblllbmk....', '...kblhhlbmdk...', '...klhhlbbmdk...',
                  '...kblllbmmdk...', '...kbbbbmmdik...', '...kmbmmmdiwi...', '....kmmddiwi....', '.....kkkkii.....', '.........i......'], METAL)


ITEMS = {
    'mainspring': dict(name='Mainspring', picture=mainspring, desc='Wind it up and hold on'),
    'pendulum_bob': dict(name='Pendulum Bob', picture=pendulum_bob, desc='From the tower above the works. It stopped at eight minutes to twelve'),
}
WORDS = {}
SEEN = dict(id='one_more_turn', title='One More Turn', text='Watch a Wind-Up Hare run down in the middle of a hop, and somebody turn its key', icon='mainspring')
TESTS = {'wild_clockwork_hare': 1100, 'wild_clockwork_hare_alone': 300, 'wild_clockwork_hare_by_hand': 400, 'wild_clockwork_hours': 700, 'wild_clockwork_hours_let_go': 500, 'wild_clockwork_beat': 300}


def make():
    """Whoever has the heart of a striker can make a bell again."""
    write(f'{DATA}/frostbound/recipe/bell_from_pendulum_bob.json', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': [' S ', 'GBG', 'G G'], 'key': {'S': 'minecraft:stick', 'G': 'minecraft:gold_ingot', 'B': FB + 'pendulum_bob'},
        'result': {'id': 'minecraft:bell', 'count': 1}})
