"""praline_caramel_badlands: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py.

Everybody here settles things with a duel. The Jackalopes do it over nothing at all, back to back and ten hops, and one of them faints. The Stranger has an appointment at noon, and it has been eight minutes to twelve ever since."""
import math

from wildkit import *

LAND = 'praline_caramel_badlands'
Z = (0, 0, 0)
HOLD = 'hold_on_last_frame'
SIDES = (('r', -1), ('l', 1))
ON, OFF = (1, 1, 1), (.001, .001, .001)


def held(a, bone, *keys, channel='rot'):
    """Keys for something that stays as it is until the end."""
    last = keys[-1]
    return getattr(a, channel)(bone, *keys, *([(a.length, last[1])] if last[0] < a.length else []))


# ---------------------------------------------------------------------------------------------------------- jackalope
SAND = ramp('#86603f', '#a27a52', '#bb9468', '#d0ae84', n=8)
CREAM = ramp('#cbb596', '#ddcbb0', '#ebdfca', n=5)
DUSK = ramp('#4c382b', '#624a38', '#7a5e47', n=5)
HORN = ramp('#5d4734', '#7a6048', '#9a7f60', '#b99f7c', '#d2bd99', n=8)
SIT = {'body': (-60, 0, 0), 'neck': (30, 0, 0), 'head': (22, 0, 0), 'leg_fr': (-14, 0, 6), 'leg_fl': (-14, 0, -6), 'tail': (30, 0, 0)}
LOW = (0, -.4, 0)


def jackalope():
    r = Rig('jackalope', 64, seed=1617, visible=(3, 3))
    root = r.bone('root')
    body = root.bone('body', (0, 7, 4))

    def coat(f):
        f.material(SAND, grain=.9, fall=1.9, streak=.3)
        for y in range(f.d):                                                               # dust from the plateau, and a darker saddle under it
            for x in range(f.w):
                if f.rng.random() < .5 - .09 * abs(x + .5 - f.w / 2):
                    f.top[y, x] = mix(f.top[y, x], DUSK[4], .28)
        for side in (f.left, f.right):
            for x in range(side.shape[1]):
                side[-1, x] = f.pick(CREAM[:3])
                if f.rng.random() < .5:
                    side[-2, x] = mix(side[-2, x], CREAM[1], .5)
        f.bottom[:] = [[f.pick(CREAM[:4]) for _ in range(f.w)] for _ in range(f.d)]
    body.cube((-3, 5, 0), (6, 7, 7), coat)
    body.cube((-2.5, 5.6, -5), (5, 6, 6), coat)
    body.cube((-2, 11.8, .8), (4, 1, 5), lambda f: f.material(SAND[:6], grain=.9, fall=1.2, streak=.3), inflate=-.05)
    tail = body.bone('tail', (0, 9.5, 6.8))

    def scut(f):
        f.material(CREAM, grain=.8, fall=.8)
        f.top[:] = [[f.pick(DUSK[1:4]) for _ in range(f.w)] for _ in range(f.d)]
    tail.cube((-1.5, 8, 6.6), (3, 4, 2), scut)

    neck = body.bone('neck', (0, 10, -3.8))
    neck.cube((-2, 9, -6), (4, 4, 4), lambda f: (f.material(SAND[1:], grain=.8, fall=1.0, streak=.3), f.front.__setitem__(slice(None), [[f.pick(CREAM) for _ in range(f.w)] for _ in range(f.h)])), inflate=-.1)
    head = neck.bone('head', (0, 12, -5))

    def skull(f):
        f.material(SAND[2:], grain=.7, fall=1.0)
        f.top[:] = [[f.pick(SAND[1:5]) for _ in range(f.w)] for _ in range(f.d)]
        f.stamp('front', 0, 3, ['.ppp.', 'ppppp'], {'p': CREAM[3]})
        for side, x in ((f.right, 3), (f.left, 1)):                                       # large and dark, far out on the sides: it sees nearly everything but what is before it
            side[2, x] = C('#1d1512')
            side[1, x] = mix(side[1, x], CREAM[2], .55)
            side[3, x] = mix(side[3, x], CREAM[2], .7)
            side[4, :] = [f.pick(CREAM[:3]) for _ in range(side.shape[1])]
        f.bottom[:] = [[f.pick(CREAM[:3]) for _ in range(f.w)] for _ in range(f.d)]
    head.cube((-2.5, 11, -9.6), (5, 5, 5), skull)
    head.cube((-1.5, 11.2, -11), (3, 3, 2), lambda f: f.material(CREAM[1:], grain=.6, fall=.7).stamp('front', 1, 0, ['n', 's'], {'n': '#5e3f38', 's': '#b19a80'}), inflate=-.06)

    def ear(f):
        f.material(SAND[2:7], grain=.7, fall=-.8)
        for y in range(f.h):
            f.front[y, 0 if f.w < 2 else 1] = mix(f.front[y, 0 if f.w < 2 else 1], '#b58873', .5)
        f.top[:] = C(DUSK[1])

    def ear_tip(f):
        ear(f)
        for a in f.sides():
            a[0] = [f.pick(DUSK[:3]) for _ in range(a.shape[1])]
            a[1] = [mix(c, DUSK[2], .5) for c in a[1]]
    for side, sx in SIDES:                                                                # long, and laid back a little: before them there is something it is prouder of
        e = head.bone(f'ear_{side}', (sx * 1.6, 15.6, -5.2), (-30, 0, sx * 13))
        e.cube((sx * 1.6 - 1, 15.2, -5.7), (2, 5, 1), ear, mirror=sx > 0, share='ear')
        e.bone(f'ear_tip_{side}', (sx * 1.6, 20, -5.2)).cube((sx * 1.6 - 1, 20, -5.7), (2, 5, 1), ear_tip, mirror=sx > 0, share='ear_tip', inflate=-.04)

    def horn(f, tip=0):
        """Darker where it comes out of the fur, worn pale at the end."""
        n = max(f.h, f.d, f.w)
        f.material(HORN[2:6], grain=.7, fall=-.4)
        for a in f.sides():
            for y in range(a.shape[0]):
                a[y] = [mix(c, HORN[-1], max(0, .75 - .35 * y) * tip) for c in a[y]]
        if tip and n:
            f.top[:] = C(HORN[-1])
    for side, sx in SIDES:                                                                # antlers: a burr on the skull, a beam that leans out, a brow tine, a fork and two points
        x = sx * 1.4
        root_ = head.bone(f'antler_{side}', (x, 15.6, -7.6), (6, 0, sx * 24))
        root_.cube((x - .5, 15.2, -8.1), (1, 1, 1), lambda f: f.material(HORN[:4], grain=.6), share='burr', inflate=.32)
        root_.cube((x - .5, 15.6, -8.1), (1, 4, 1), lambda f: horn(f), mirror=sx > 0, share='beam', inflate=.06)
        brow = root_.bone(f'brow_{side}', (x, 17, -7.8), (52, 0, 0))
        brow.cube((x - .5, 17, -8.3), (1, 2, 1), lambda f: horn(f, 1), mirror=sx > 0, share='brow', inflate=-.12)
        out = root_.bone(f'fork_{side}', (x, 19.3, -7.6), (8, 0, sx * 34))
        out.cube((x - .5, 19, -8.1), (1, 3, 1), lambda f: horn(f, 1), mirror=sx > 0, share='tine', inflate=-.06)
        up = root_.bone(f'crown_{side}', (x, 19.3, -7.6), (-14, 0, sx * -26))
        up.cube((x - .5, 19, -8.1), (1, 4, 1), lambda f: horn(f, 1), mirror=sx > 0, share='crown', inflate=-.03)
        up.bone(f'point_{side}', (x, 21.4, -7.6), (-44, 0, 0)).cube((x - .5, 21.2, -8.1), (1, 2, 1), lambda f: horn(f, 1), mirror=sx > 0, share='point', inflate=-.14)

    for side, sx in SIDES:
        fore = body.bone(f'leg_f{side}', (sx * 1.6, 7.2, -3.4))
        fore.cube((sx * 1.6 - 1, 0, -4.4), (2, 8, 2), lambda f: f.material(SAND[2:], grain=.7, fall=.8).rows(6, 8, CREAM[1:4], jitter=1), mirror=sx > 0, share='fore', inflate=-.1)
        hip = root.bone(f'leg_h{side}', (sx * 2.7, 7.4, 4.4))
        hip.cube((sx * 3 - 1, 3.4, 1.4), (2, 6, 6), coat, mirror=sx > 0, share='haunch', inflate=.05)
        shin = hip.bone(f'shin_{side}', (sx * 2.8, 4, 6))
        shin.cube((sx * 2.8 - 1, .8, 4.8), (2, 4, 2), lambda f: f.material(SAND[1:5], grain=.7), mirror=sx > 0, share='shin', inflate=-.12)
        foot = hip.bone(f'foot_{side}', (sx * 2.8, 1.4, 5.8))
        foot.cube((sx * 2.8 - 1, 0, -.6), (2, 1, 8), lambda f: f.material(CREAM[:4], grain=.7, fall=.3), mirror=sx > 0, share='foot')
    moves_of_the_jackalope(r)
    return r


def moves_of_the_jackalope(r):
    ALL = ('body', 'neck', 'head', 'leg_fr', 'leg_fl', 'leg_hr', 'leg_hl', 'foot_r', 'foot_l', 'ear_r', 'ear_l', 'ear_tip_r', 'ear_tip_l', 'tail')

    def poses(a, *stages, only=ALL):
        """Whole attitudes one after the other: (second, {bone: turn})."""
        for b in only:
            if any(b in p for _, p in stages):
                held(a, b, *[(t, p.get(b, Z)) for t, p in stages])
        return a

    def more(p, **q):
        return {**p, **q}
    PROUD = more(SIT, body=(-68, 0, 0), neck=(26, 0, 0), head=(30, 0, 0), ear_r=(16, 0, 0), ear_l=(16, 0, 0))
    CREST = more(SIT, body=(-72, 0, 0), leg_fr=(20, 0, 10), leg_fl=(20, 0, -10), head=(26, 0, 0), ear_r=(22, 0, 0), ear_l=(22, 0, 0))

    a = r.anim('misc.idle', 5.0, True)
    a.wave('neck', (2, 0, 0)).wave('body', (1, 0, 0), phase=.12).wave('tail', (0, 5, 0), cycles=3)
    a.rot('ear_r', (0, Z), (1.6, Z), (1.75, (0, -34, 6)), (2.5, (0, -34, 6)), (2.7, Z), (5, Z)).rot('ear_l', (0, Z), (3.1, Z), (3.2, (-12, 0, 4)), (3.3, Z), (3.4, (-12, 0, 4)), (3.55, Z), (5, Z))
    a.rot('head', (0, Z), (1.7, Z), (1.95, (0, 10, 5)), (2.5, (0, 10, 5)), (2.8, Z), *[(3.7 + .1 * k, (3 if k % 2 else 0, 0, 0)) for k in range(7)], (5, Z))

    # Up on its haunches, from all fours: a dip first, and a little too far at the end
    a = r.anim('misc.up', .5, HOLD)
    poses(a, (0, {}), (.1, {'body': (7, 0, 0), 'neck': (8, 0, 0), 'ear_r': (14, 0, 0), 'ear_l': (14, 0, 0)}), (.32, more(CREST, body=(-79, 0, 0), head=(18, 0, 0), leg_fr=(4, 0, 6), leg_fl=(10, 0, -6), ear_r=(-6, 0, 0), ear_l=(0, 0, 0))), (.42, more(CREST, ear_r=(32, 0, 0), ear_l=(28, 0, 0))), (.5, CREST))
    held(a, 'body', (0, Z), (.1, (0, -.9, 0)), (.32, LOW), channel='pos')

    # They have found each other, and stand before each other as tall as they are. Then a bow, as deep as the antlers allow, and not a hair deeper than the other one's
    a = r.anim('misc.bow', 1.5, HOLD)
    DEEP = {'body': (13, 0, 0), 'neck': (20, 0, 0), 'head': (14, 0, 0), 'leg_fr': (-30, 0, 0), 'leg_fl': (16, 0, 0), 'ear_r': (-10, 0, 0), 'ear_l': (-10, 0, 0)}
    poses(a, (0, CREST), (.24, more(CREST, body=(-77, 0, 0), head=(16, 0, 0), ear_r=(12, 0, 0), ear_l=(12, 0, 0))), (.5, more(DEEP, body=(-22, 0, 0), leg_fr=(-52, 0, 4), leg_fl=(-20, 0, -4), ear_r=(20, 0, 0), ear_l=(24, 0, 0))), (.66, DEEP),
          (.8, more(DEEP, neck=(23, 0, 0), head=(17, 0, 0), ear_r=(-22, 0, 0), ear_l=(-26, 0, 0))), (1.12, more(DEEP, neck=(23, 0, 0), head=(16, 0, 0), ear_r=(-16, 0, 0), ear_l=(-18, 0, 0))), (1.32, {'neck': (-5, 0, 0), 'ear_r': (8, 0, 0), 'ear_l': (10, 0, 0)}), (1.5, {}))
    held(a, 'body', (0, LOW), (.24, LOW), (.66, (0, -1.3, 0)), (1.12, (0, -1.2, 0)), (1.36, Z), channel='pos')

    # Back to back, upright, tails touching. The turn is a small jump on the spot. Each of them looks as large as it can, and one of them looks whether the other one is larger
    a = r.anim('misc.back', 1.4, HOLD)
    TALL = more(CREST, ear_r=(44, 0, 0), ear_l=(44, 0, 0))
    poses(a, (0, {}), (.08, {'body': (6, 0, 0), 'ear_r': (10, 0, 0), 'ear_l': (10, 0, 0)}), (.24, {'body': (-34, 0, 0), 'neck': (14, 0, 0), 'head': (10, 0, 0), 'leg_fr': (-30, 0, 8), 'leg_fl': (-24, 0, -8), 'leg_hr': (16, 0, 0), 'leg_hl': (22, 0, 0), 'ear_r': (6, 0, 14), 'ear_l': (6, 0, -14)}),
          (.42, more(TALL, body=(-78, 0, 0), ear_r=(20, 0, 0), ear_l=(20, 0, 0))), (.56, more(TALL, ear_r=(54, 0, 0), ear_l=(54, 0, 0))), (.66, TALL), (.72, TALL), (.84, more(TALL, head=(24, 28, 4))), (1.04, more(TALL, head=(24, 30, 4))), (1.16, TALL), (1.4, {}))
    held(a, 'body', (0, Z), (.42, LOW), (1.16, LOW), (1.4, Z), channel='pos')
    held(a, 'root', (0, Z), (.08, Z), (.2, (0, 2.2, 0)), (.34, Z), channel='pos')

    # one hop: nine ticks. The hop itself is a real one; this is what the legs do meanwhile
    a = r.anim('misc.hop', .45, HOLD)
    poses(a, (0, {}), (.06, {'body': (12, 0, 0), 'neck': (-10, 0, 0), 'leg_hr': (-20, 0, 0), 'leg_hl': (-20, 0, 0), 'foot_r': (14, 0, 0), 'foot_l': (14, 0, 0), 'ear_r': (10, 0, 0), 'ear_l': (10, 0, 0)}),
          (.2, {'body': (-16, 0, 0), 'neck': (8, 0, 0), 'leg_fr': (-44, 0, 0), 'leg_fl': (-38, 0, 0), 'leg_hr': (50, 0, 0), 'leg_hl': (46, 0, 0), 'foot_r': (26, 0, 0), 'foot_l': (26, 0, 0), 'ear_r': (-24, 0, 0), 'ear_l': (-24, 0, 0)}),
          (.36, {'body': (10, 0, 0), 'neck': (-6, 0, 0), 'leg_fr': (16, 0, 0), 'leg_fl': (12, 0, 0), 'leg_hr': (-18, 0, 0), 'leg_hl': (-18, 0, 0), 'foot_r': (12, 0, 0), 'foot_l': (12, 0, 0), 'ear_r': (14, 0, 0), 'ear_l': (14, 0, 0)}), (.45, {}))

    # The turn: in the air, all the way round, and down on all fours with the antlers forward
    AIM = {'body': (9, 0, 0), 'neck': (26, 0, 0), 'head': (6, 0, 0), 'leg_fr': (-24, 0, 0), 'leg_fl': (16, 0, 0), 'ear_r': (-26, 0, 0), 'ear_l': (-26, 0, 0)}
    a = r.anim('misc.whirl', .8, HOLD)
    poses(a, (0, {}), (.12, {'body': (14, 0, 0), 'leg_hr': (-22, 0, 0), 'leg_hl': (-22, 0, 0), 'ear_r': (12, 0, 0), 'ear_l': (12, 0, 0)}), (.32, {'body': (-22, 0, 0), 'leg_fr': (-34, 0, 14), 'leg_fl': (-34, 0, -14), 'leg_hr': (30, 0, 8), 'leg_hl': (30, 0, -8),
          'ear_r': (0, 0, 40), 'ear_l': (0, 0, -40)}), (.56, more(AIM, body=(16, 0, 0))), (.8, AIM))
    held(a, 'root', (0, Z), (.12, Z), (.34, (0, 6, 0)), (.56, Z), channel='pos')
    held(a, 'body', (0, Z), (.56, (0, -1, 0)), channel='pos')

    # Nobody moves. One ear does
    a = r.anim('misc.stare', 2.0, HOLD)
    poses(a, (0, AIM), (.7, AIM), (.8, more(AIM, ear_l=(-26, 0, -30))), (.95, AIM), (1.2, more(AIM, neck=(30, 0, 0), head=(9, 0, 0))), (1.7, more(AIM, neck=(31, 0, 0), head=(10, 0, 0))), (2.0, AIM))
    held(a, 'body', (0, (0, -1, 0)), channel='pos')
    a.rot('tail', *[(.1 * k, (0, 7 if k % 2 else -7, 0)) for k in range(20)], (2.0, Z))
    a.rot('leg_hr', (0, Z), (1.3, Z), (1.5, (-14, 0, 0)), (1.7, Z), (2.0, Z))

    # One stamps its foot. That is all. That is the whole of it: up with the leg, and down with everything it weighs. Then it stands there, very tall
    a = r.anim('misc.stamp', 1.1, HOLD)
    poses(a, (0, AIM), (.24, more(SIT, body=(-64, 0, 0), leg_hr=(-46, 0, 0), foot_r=(30, 0, 0), ear_r=(16, 0, 0), ear_l=(16, 0, 0))), (.42, more(SIT, body=(-70, 0, 0), leg_hr=(-54, 0, 0), foot_r=(36, 0, 0), ear_r=(20, 0, 0), ear_l=(20, 0, 0))),
          (.5, more(SIT, body=(-50, 0, 0), neck=(38, 0, 0), head=(26, 0, 0), leg_fr=(8, 0, 10), leg_fl=(8, 0, -10), ear_r=(2, 0, 0), ear_l=(2, 0, 0))), (.58, more(SIT, body=(-52, 0, 0), neck=(36, 0, 0), ear_r=(-38, 0, 8), ear_l=(-38, 0, -8))),
          (.74, more(CREST, body=(-76, 0, 0), ear_r=(38, 0, 0), ear_l=(34, 0, 0))), (.9, CREST), (1.1, CREST))
    held(a, 'body', (0, (0, -1, 0)), (.24, LOW), (.42, (0, .5, 0)), (.5, (0, -2.2, 0)), (.58, (0, -2.5, 0)), (.74, (0, .2, 0)), (.86, LOW), channel='pos')
    held(a, 'root', (0, Z), (.24, (0, 0, -3)), (.42, (0, 0, -5)), (.5, Z))

    # And the other one is hit by nothing at all. It clutches its breast. It staggers. It looks whether everybody is looking. It staggers once more, and falls over like a chair
    STIFF = {'body': (-6, 0, 0), 'neck': (-22, 0, 0), 'head': (-16, 0, 0), 'leg_fr': (-12, 0, 0), 'leg_fl': (-26, 0, 0), 'leg_hr': (14, 0, 0), 'leg_hl': (26, 0, 0), 'foot_r': (50, 0, 0), 'foot_l': (50, 0, 0), 'ear_r': (-10, 0, 0), 'ear_l': (-10, 0, 0)}
    CLUTCH = more(CREST, leg_fr=(-58, -24, 0), leg_fl=(-52, 26, 0), head=(-4, 0, 0), ear_r=(-30, 0, 0), ear_l=(-30, 0, 0))
    WOE = more(CREST, leg_fr=(-150, 0, 14), leg_fl=(-44, 22, 0), head=(-14, 0, 12), ear_r=(-34, 0, 0), ear_l=(4, 0, -30))
    a = r.anim('misc.faint', 3.4, HOLD)
    poses(a, (0, AIM), (.1, more(AIM, body=(-30, 0, 0), neck=(-10, 0, 0), leg_fr=(-40, 0, 12), leg_fl=(-30, 0, -12), ear_r=(26, 0, 0), ear_l=(26, 0, 0))), (.32, more(CLUTCH, body=(-80, 0, 0))), (.46, CLUTCH), (.62, more(CLUTCH, leg_hl=(-20, 0, 0))), (.76, CLUTCH), (.9, more(CLUTCH, leg_hr=(-22, 0, 0))), (1.02, CLUTCH),
          (1.24, WOE), (1.5, more(WOE, head=(18, 34, 4))), (1.76, more(WOE, head=(18, 36, 4))), (1.9, WOE), (2.02, more(WOE, leg_hl=(-20, 0, 0), leg_fr=(-160, 0, 20))), (2.16, more(WOE, head=(-22, 0, -8))), (2.34, more(WOE, body=(-58, 0, 0), head=(-24, 0, -12), leg_hr=(8, 0, 0), leg_hl=(12, 0, 0))), (2.56, STIFF),
          (2.7, more(STIFF, leg_hr=(-10, 0, 0), leg_hl=(2, 0, 0), leg_fr=(-30, 0, 0), neck=(-12, 0, 0))), (2.84, STIFF), (3.0, STIFF), (3.05, more(STIFF, leg_hl=(4, 0, 0))), (3.12, STIFF), (3.18, more(STIFF, leg_hl=(10, 0, 0))), (3.26, STIFF), (3.4, STIFF))

    def topple(a, *keys):
        """Over to one side, about the edge it stands on: the farther it leans, the higher is its middle, and it is slow at first and then no longer."""
        held(a, 'root', *((t, (0, 0, z)) for t, z in keys))
        held(a, 'root', *((t, (0, 3.1 * abs(math.sin(math.radians(z))), 0)) for t, z in keys), channel='pos')
    topple(a, (0, 0), (.32, 0), (.6, 9), (.9, -7), (1.24, 7), (1.9, -8), (2.12, -5), (2.26, 4), (2.36, 16), (2.46, 38), (2.54, 66), (2.6, 92), (2.69, 82), (2.78, 91), (2.84, 90))
    held(a, 'body', (0, (0, -1, 0)), (.32, LOW), (2.3, LOW), (2.56, Z), channel='pos')
    LAID = ((0, 0, 90), (0, 3.1, 0))

    def laid(a):
        held(a, 'root', (0, LAID[0]))
        held(a, 'root', (0, LAID[1]), channel='pos')
        return a
    a = laid(r.anim('misc.gone', 4.0, True))                                              # there is nothing more to be done for it
    poses(a, (0, STIFF), (1.8, STIFF), (1.86, more(STIFF, leg_hl=(8, 0, 0))), (1.94, STIFF), (4.0, STIFF), only=tuple(b for b in ALL if b not in ('neck', 'head')))
    a.wave('neck', (1.5, 0, 0), base=STIFF['neck']).rot('head', (0, STIFF['head']), (4.0, STIFF['head']))
    # It lifts its head and looks how it is going. Somebody is looking back. It has not moved, and it never will again
    a = laid(r.anim('misc.peek', 2.2, HOLD))                                              # lying on its side, to turn the head is to lift it, and to nod is to look from one to the other
    def peers(nod, up=1.0, ear=26): return more(STIFF, neck=(-10, -34 * up, -22 * up), head=(nod, -18 * up, -36 * up), ear_r=(ear, 0, 0), ear_l=(ear * .4, 0, 0))
    poses(a, (0, STIFF), (.12, more(STIFF, ear_r=(14, 0, 0))), (.42, peers(-6)), (.52, peers(-4, .92)), (.95, peers(-8, .95, 32)), (1.08, peers(20, .95, 32)), (1.5, peers(20, .95, 36)), (1.62, more(STIFF, neck=(-24, 6, 0), ear_r=(4, 0, 0))), (1.7, more(STIFF, neck=(-20, -6, 0))), (1.8, STIFF), (2.2, STIFF))

    # What have I done
    a = r.anim('misc.aghast', 1.6, HOLD)
    poses(a, (0, CREST), (.16, more(SIT, body=(-66, 0, 0), ear_r=(34, 0, 0), ear_l=(34, 0, 0), leg_fr=(-40, 0, 20), leg_fl=(-40, 0, -20))), (.7, more(SIT, body=(-66, 0, 0), ear_r=(30, 0, 0), ear_l=(30, 0, 0), leg_fr=(-40, 0, 20), leg_fl=(-40, 0, -20))),
          (.86, more(SIT, head=(22, 42, 0), leg_fr=(-126, 22, 0), leg_fl=(-126, -22, 0), ear_l=(-20, 0, 0))), (1.06, more(SIT, head=(22, 42, 0), leg_fr=(-126, 22, 0), leg_fl=(-126, -22, 0), ear_l=(-20, 0, 0))), (1.2, more(SIT, head=(22, -42, 0), leg_fr=(-126, 22, 0), leg_fl=(-126, -22, 0))),
          (1.4, more(SIT, head=(22, -42, 0), leg_fr=(-126, 22, 0), leg_fl=(-126, -22, 0))), (1.6, {}))
    held(a, 'body', (0, LOW), (1.4, LOW), (1.6, Z), channel='pos')

    # Air. It needs air. Both paws, and both ears as well
    a = r.anim('misc.fan', 3.2, HOLD)
    BEND = more(SIT, body=(-52, 0, 0), neck=(40, 0, 0), head=(30, 0, 0))
    base = [b for b in ('body', 'neck', 'tail')]
    poses(a, (0, {}), (.25, BEND), (2.95, BEND), (3.2, {}), only=base)
    held(a, 'body', (0, Z), (.25, LOW), (2.95, LOW), (3.2, Z), channel='pos')
    beats = [.3 + .17 * k for k in range(16)]
    for side, sx in SIDES:
        a.rot(f'leg_f{side}', (0, Z), *[(t, ((-70 if k % 2 else -22), 0, sx * -8)) for k, t in enumerate(beats)], (2.95, (-14, 0, 0)), (3.2, Z))
        a.rot(f'ear_{side}', (0, Z), *[(t + .04, ((-34 if k % 2 else 22), 0, 0)) for k, t in enumerate(beats)], (3.0, (-10, 0, 0)), (3.2, Z))
        a.rot(f'ear_tip_{side}', (0, Z), *[(t + .1, ((-26 if k % 2 else 30), 0, 0)) for k, t in enumerate(beats)], (3.1, Z), (3.2, Z))
    a.rot('head', (0, Z), (.25, BEND['head']), (1.3, BEND['head']), (1.45, (16, 40, 0)), (1.8, (16, 40, 0)), (1.95, BEND['head']), (2.95, BEND['head']), (3.2, Z))         # is anybody coming to help?

    # A miracle. It gets up, one half after the other, shakes itself, and has never felt better
    a = r.anim('misc.rise', 2.2, HOLD)
    poses(a, (0, STIFF), (.2, more(STIFF, neck=(-8, -26, -16), head=(4, -12, -24), leg_fr=(-30, 0, 0))), (.36, {'body': (-20, 0, 0), 'neck': (4, 0, 10), 'leg_fr': (-52, 0, 0), 'leg_fl': (-20, 0, 0), 'leg_hr': (-10, 0, 0), 'leg_hl': (20, 0, 0)}), (.56, {'body': (-14, 0, 0), 'leg_fr': (-24, 0, 0), 'leg_fl': (-6, 0, 0)}), (.78, {'body': (4, 0, 0)}),
          *[(.9 + .08 * k, {'head': (0, 0, 16 if k % 2 else -16), 'body': (0, 0, 5 if k % 2 else -5), 'ear_r': (0, 0, 24 if k % 2 else -14), 'ear_l': (0, 0, 14 if k % 2 else -24)}) for k in range(6)], (1.42, {}), (1.52, {'body': (7, 0, 0), 'ear_r': (14, 0, 0), 'ear_l': (14, 0, 0)}),
          (1.76, more(CREST, body=(-80, 0, 0), head=(16, 0, 0), ear_r=(-4, 0, 0), ear_l=(-4, 0, 0))), (1.94, more(CREST, ear_r=(32, 0, 0), ear_l=(28, 0, 0))), (2.06, CREST), (2.2, CREST))
    held(a, 'body', (0, Z), (1.42, Z), (1.52, (0, -.9, 0)), (1.76, LOW), channel='pos')
    topple(a, (0, 90), (.2, 83), (.36, 56), (.56, 16), (.7, -7), (.82, 0))

    # If nothing helps one can always lie down as well
    a = r.anim('misc.follow', 2.4, HOLD)
    poses(a, (0, {}), (.3, {'neck': (24, 0, 0), 'head': (18, 0, 0), 'ear_r': (-34, 0, 0), 'ear_l': (-34, 0, 0)}), (.9, {'neck': (30, 10, 0), 'head': (20, 0, 8), 'ear_r': (-40, 0, 0), 'ear_l': (-40, 0, 0)}), (1.15, more(CREST, leg_fr=(-150, 0, 14), head=(-10, 0, 0))),
          (1.34, more(CREST, leg_fr=(-150, 0, 14), head=(-16, 0, 0))), (1.62, STIFF), (1.78, more(STIFF, leg_hr=(-10, 0, 0), leg_hl=(0, 0, 0))), (1.9, STIFF), (2.4, STIFF))
    topple(a, (0, 0), (1.1, 0), (1.3, -6), (1.42, 9), (1.52, 34), (1.59, 62), (1.65, 92), (1.74, 83), (1.82, 90))

    # standing by, very straight, until the other one is there
    a = r.anim('misc.ready', 2.0, True)
    for b, v in CREST.items():
        a.rot(b, (0, v), (2.0, v))
    a.pos('body', (0, LOW), (2.0, LOW)).wave('body', (.8, 0, 0), base=CREST['body']).wave('ear_r', (5, 0, 0), base=CREST['ear_r']).wave('ear_l', (5, 0, 0), base=CREST['ear_l'], phase=.3)


# -------------------------------------------------------------------------------------------------------- the stranger
DUSTER = ramp('#4a3a30', '#5e4b3d', '#75604e', '#8b7560', n=8)
FELT = ramp('#2f2622', '#3d322c', '#4e4138', n=6)
AMBER = ramp('#6e4320', '#8f5b2a', '#b07a3b', '#cb9a58', n=7)
RIME = ramp('#a9aca3', '#c8cac0', '#e4e4da', n=5)
DARK = ramp('#120d0a', '#1c1511', '#271d17', n=4)
WOOL = ramp('#6d5a3e', '#84704f', '#9a8664', n=5)
OCHRE = ramp('#5b2f28', '#6d3b31', '#7e493c', n=4)
TIN = ramp('#6f6a5e', '#8d887a', '#aba697', '#c6c1b1', n=6)


def caramel(f):
    """What he is made of: caramel that was poured slowly and froze while it ran. One sees into it, not through it."""
    f.material(AMBER[1:6], grain=.6, fall=1.4, streak=.45)
    f.alpha(222)


def drop_(f):
    """It hangs down and ends in a point."""
    f.material(AMBER[2:], grain=.4, fall=-.8)
    f.alpha(214)


def spike(bone, x, y, z, long, thick=1, tag='s'):
    """Two boxes, the lower one much thinner: a point that hangs down from y."""
    top = (long + 1) // 2
    bone.cube((x - thick / 2, y - top, z - thick / 2), (thick, top, thick), drop_, share=f'{tag}{thick}_{top}', inflate=-.08)
    bone.cube((x - .5, y - long, z - .5), (1, long - top + 1, 1), drop_, share=f'{tag}t_{long - top + 1}', inflate=-.27)


def the_stranger():
    r = Rig('the_stranger', 128, seed=1184, visible=(4, 4))
    root = r.bone('root')

    def cloth(f):
        f.material(DUSTER[1:7], grain=.8, fall=1.3, streak=.35)

    def boot(f):
        f.material(FELT, grain=.7, fall=.9)
        for a in f.sides():
            for x in range(a.shape[1]):
                if f.rng.random() < .7:
                    a[-1, x] = mix(a[-1, x], AMBER[4], .6)
    for side, sx in SIDES:
        leg = root.bone(f'leg_{side}', (sx * 2.1, 14, 0))
        leg.cube((sx * 2.1 - 1.5, 7, -1.5), (3, 7, 3), lambda f: f.material(FELT[1:], grain=.7, fall=.6, streak=.3), mirror=sx > 0, share='thigh')
        shin = leg.bone(f'shin_{side}', (sx * 2.1, 7.5, 0))
        shin.cube((sx * 2.1 - 1.5, 4, -1.5), (3, 4, 3), lambda f: f.material(FELT[1:], grain=.7, fall=.9, streak=.3), mirror=sx > 0, share='shin', inflate=-.06)
        shin.cube((sx * 2.1 - 1.5, 0, -1.9), (3, 5, 4), boot, mirror=sx > 0, share='boot', inflate=.12)
        shin.cube((sx * 2.1 - 1.5, 0, -3.9), (3, 2, 2), boot, mirror=sx > 0, share='toe', inflate=.02)

    body = root.bone('body', (0, 14, 0))

    def tails(f):
        cloth(f)
        for a in f.sides():
            h, w = a.shape[:2]
            for x in range(w):
                n = int(f.rng.integers(2, 6))
                for y in range(h - n, h):                                                 # the dust of six counties, up to the knees
                    a[y, x] = mix(a[y, x], AMBER[5], .18 + .3 * (y - h + n) / n)
        f.bottom[:] = f.top[:] = 0
        f.tatter(2)
    for side, sx in SIDES:                                                                # the coat is open in front and slit behind: two halves that blow about by themselves
        flap = body.bone(f'coat_{side}', (sx * 2.5, 15, .5), (0, 0, sx * 3))

        def half(f, inner=sx):
            tails(f)
            (f.left if inner < 0 else f.right)[:] = 0
            f.front[2:, 3:] = 0
        flap.cube((-5.2 if sx < 0 else .2, 4, -3), (5, 11, 6), half, inflate=.1)
        for x, z, n in ((sx * 4.7, 2.2, 3), (sx * 4.8, -1.4, 4)):
            spike(flap, x, 5.6, z, n)

    torso = body.bone('torso', (0, 14.5, 0), (4, 0, 0))

    def breast(f):
        cloth(f)
        for y in range(f.h):                                                              # what is under the coat is caramel, and there is a crack in it from the shoulder down
            for x in (3, 4, 5):
                f.front[y, x] = mix(f.pick(AMBER[:3]), DARK[2], .25)
            f.front[y, 2] = mix(f.front[y, 2], DUSTER[-1], .5)
            f.front[y, 6] = mix(f.front[y, 6], DUSTER[0], .4)
        for y, x in ((3, 3), (4, 4), (5, 4), (6, 5), (7, 4)):
            f.front[y, x] = C(AMBER[5])
    torso.cube((-4.5, 14, -2.5), (9, 12, 5), breast)
    belt = body.bone('belt', (0, 14, 0))
    belt.cube((-4.5, 13, -2.5), (9, 2, 5), lambda f: f.material(FELT[1:5], grain=.6).stamp('front', 3, 0, ['ttt', 't.t'], {'t': TIN[3]}), inflate=.3)

    def shawl(f):
        """A blanket over his shoulders, brown and rust red in stripes. The rime has settled in the weave."""
        f.material(WOOL, grain=.7, fall=.9)
        for a in f.sides():
            for y in range(a.shape[0]):
                if y in (2, 5):
                    a[y] = [mix(c, f.pick(OCHRE), .75) for c in a[y]]
        f.frost([mix(WOOL[3], c, .55) for c in RIME[:3]], .2, depth=1)
        f.bottom[:] = 0
        f.tatter(1)
    shoulders = torso.bone('shawl', (0, 25, 0), (0, 0, 3))
    shoulders.cube((-7, 19, -3.5), (14, 7, 7), shawl, inflate=.05)
    for x, z, n in ((-6.3, -3, 4), (-3.8, -3.2, 2), (6.4, 2.9, 5), (3.3, 3.2, 3), (6.3, -2.6, 2), (-6.2, 3, 3)):
        spike(shoulders, x, 19.8, z, n)

    def collar(f):
        cloth(f)
        f.front[:, 2:-2] = 0
        f.top[:] = f.bottom[:] = 0
    torso.cube((-4, 24.5, -4), (8, 4, 8), collar, inflate=.12)

    # Under the hat there is not much. Two places where the light does not come back, and they are looking at you
    neck = torso.bone('neck', (0, 25.5, -.4))
    neck.cube((-1.5, 24, -1.9), (3, 3, 3), caramel, inflate=.1)
    head = neck.bone('head', (0, 26, -.4), (6, 0, 0))

    def face(f):
        caramel(f)
        for a in (f.front, f.left, f.right):
            for y in range(3):                                                            # in the shadow of the brim
                a[y] = [(*mix(c, DARK[1], .72 - .2 * y)[:3], 235) for c in a[y]]
        for x in (1, 4):
            f.front[2, x:x + 2] = C(DARK[1])
            f.front[3, x:x + 2] = C(DARK[0])
        f.front[4, 2] = f.front[4, 4] = mix(AMBER[0], DARK[1], .6)                            # they have run a little
        f.front[5, 2] = mix(AMBER[0], DARK[1], .2)
        for y, x in ((3, 0), (4, 0), (5, 1), (4, 6), (6, 5)):
            f.front[y, x] = mix(f.front[y, x], AMBER[-1], .5)
    head.cube((-3.5, 26, -4), (7, 7, 7), face)
    for x, n in ((-1.7, 2), (-.4, 4), (.9, 3)):                                            # it ran down his chin and stopped
        spike(head, x, 26.6, -3.5, n)
    hat = head.bone('hat', (0, 32, -.5), (-3, 0, -3))

    def rimed(f, a, edge, most):
        """Old rime on felt: thickest at the edge, thinning inwards, in patches a few pixels wide."""
        h, w = a.shape[:2]
        rough = [[f.rng.random() for _ in range(w // 3 + 2)] for _ in range(h // 3 + 2)]
        for y in range(h):
            for x in range(w):
                if not a[y, x, 3]:
                    continue
                i, j, u, v = y // 3, x // 3, y % 3 / 3, x % 3 / 3
                patch = (rough[i][j] * (1 - v) + rough[i][j + 1] * v) * (1 - u) + (rough[i + 1][j] * (1 - v) + rough[i + 1][j + 1] * v) * u
                near = max(0, 1 - min(x, y, w - 1 - x, h - 1 - y) / edge)
                a[y, x] = mix(a[y, x], RIME[1], most * min(1, max(0, near * .75 + patch * .9 - .45)))

    def brim(f):
        f.material(FELT[1:], grain=.7, fall=.3)
        d, w = f.d, f.w
        for a in (f.top, f.bottom):
            for y in range(d):
                for x in range(w):
                    e = min(x, w - 1 - x) + min(y, d - 1 - y)
                    if e < 2:
                        a[y, x] = 0
        rimed(f, f.top, 4, .42)
        for a in f.sides():
            a[:, 0] = a[:, -1] = 0
            a[:, 1] = a[:, -2] = 0
        f.bottom[:] = [[(*mix(DARK[2], c, .3)[:3], c[3]) for c in row] for row in f.bottom]
    hat.cube((-8, 31.4, -8.5), (16, 1, 16), brim)

    def crown(f):
        f.material(FELT[1:], grain=.8, fall=1.0, streak=.2)
        f.rows(f.h - 2, f.h, OCHRE[:3])
        f.top[1:-1, f.w // 2 - 1:f.w // 2 + 1] = [[f.pick(FELT[:2]) for _ in range(2)] for _ in range(f.d - 2)]
        rimed(f, f.top, 3, .3)
    hat.cube((-4, 32.2, -4.5), (8, 5, 8), crown)
    hat.cube((-3, 36.8, -4), (2, 1, 7), lambda f: (f.material(FELT[2:], grain=.7), rimed(f, f.top, 2, .3)), share='dent', inflate=-.05)
    hat.cube((1, 36.8, -4), (2, 1, 7), lambda f: (f.material(FELT[2:], grain=.7), rimed(f, f.top, 2, .3)), share='dent', inflate=-.05)
    for x, z, n in ((-7.2, -3.4, 4), (-7.3, .6, 6), (-7.2, 3.6, 3), (7.1, 3.4, 4), (7.2, -.4, 2), (-3.2, 6.9, 5), (2.4, 6.8, 3), (4.4, 6.8, 2)):
        spike(hat, x, 31.7, z, n)

    def sleeve(f):
        cloth(f)
        f.rows(f.h - 2, f.h, FELT[2:5])
    for side, sx in SIDES:
        arm = torso.bone(f'arm_{side}', (sx * 5.6, 24.4, 0), (0, 0, sx * 6))
        arm.cube((sx * 6 - 1.5, 17, -1.5), (3, 8, 3), sleeve, mirror=sx > 0, share='sleeve')
        fore = arm.bone(f'fore_{side}', (sx * 6, 17.6, 0), (-12, 0, 0))
        fore.cube((sx * 6 - 1.5, 12, -1.5), (3, 6, 3), sleeve, mirror=sx > 0, share='cuff', inflate=-.08)
        hand = fore.bone(f'hand_{side}', (sx * 6, 12.4, 0))
        hand.cube((sx * 6 - 1, 9.4, -1.5), (2, 3, 3), caramel, mirror=sx > 0, share='palm')
        for z in (-1.4, .4):                                                               # fingers that have grown longer
            hand.cube((sx * 6 - .5, 7.4, z), (1, 3, 1), caramel, share='finger', inflate=-.1)

    def shard(f):
        f.material(AMBER[3:], grain=.4, fall=-.6)
        f.alpha(232)

    # At his hip hangs a long holster, and in it stands a splinter of the falls. They froze with the hand still in them
    hip = body.bone('holster', (-4.9, 14, 0), (-4, 0, -5))
    hip.cube((-6.3, 7, -1.5), (2, 7, 3), lambda f: f.material(FELT[1:5], grain=.7, fall=.8).stamp('right', 0, 5, ['aaa'], {'a': FELT[0]}))
    hip.cube((-5.8, 4.4, -.5), (1, 3, 1), lambda f: f.material(FELT[:3], grain=.6), inflate=.1)
    cold = hip.bone('shard_hip', (-5.3, 13, 0))
    cold.cube((-5.8, 13.4, -1), (1, 3, 2), shard, inflate=.05)
    cold.cube((-5.8, 16.2, -.5), (1, 2, 1), shard, inflate=-.18)
    drawn = r.by_name['hand_r'].bone('shard_hand', (-6, 9, 0), (90, 0, 0))
    drawn.cube((-6.5, 7.4, -1), (1, 4, 2), shard, inflate=.08)
    drawn.cube((-6.5, 2.8, -1), (1, 5, 2), shard, inflate=-.12)
    drawn.cube((-6.5, -.6, -.5), (1, 4, 1), shard, inflate=-.24)

    # And in his other hand a watch
    chain = r.by_name['hand_l'].bone('chain', (6, 8.4, -.4))
    for k in range(4):
        chain.cube((5.5, 7.2 - k, -.9), (1, 1, 1), lambda f: f.material(TIN[1:5], grain=.5), share='link', inflate=-.2 if k % 2 else -.32)
    watch = chain.bone('watch', (6, 4.6, -.4))
    watch.cube((5.5, 3.6, -.9), (1, 1, 1), lambda f: f.material(TIN[2:], grain=.5), share='crownwheel', inflate=-.1)

    def case(f):
        f.material(TIN[1:], grain=.6, fall=.8)
        f.front[:] = [[f.pick(RIME[2:]) for _ in range(f.w)] for _ in range(f.h)]
        f.front[1, 1] = f.front[0, 1] = C(DARK[1])
        f.front[1, 2] = mix(DARK[2], RIME[2], .3)
        f.lit['front'][:] = True
    watch.cube((4.5, .8, -.9), (3, 3, 1), case)
    watch.bone('lid', (6, 3.8, -1)).cube((4.5, .8, -1.7), (3, 3, 1), lambda f: f.material(TIN[1:], grain=.6, fall=.8), inflate=-.12)
    moves_of_the_stranger(r)
    return r


def moves_of_the_stranger(r):
    KIT = ('shard_hand', 'chain')

    def blow(a, much=1.0, cycles=1):
        """There is always a little wind about him, and it is not from here."""
        a.wave('coat_r', (3 * much, 0, 2 * much), phase=.1, cycles=cycles).wave('coat_l', (3.4 * much, 0, -2 * much), phase=.35, cycles=cycles)

    def kit(a, hand=None, watch=None, hip=None):
        """What he has in his hands: (when, 0 or 1), and how long it takes to come or go if that is not at once an eighth of a second."""
        for bone, keys in (('shard_hand', hand or [(0, 0)]), ('chain', watch or [(0, 0)]), ('shard_hip', hip or [(0, 1)])):
            out, last = [], None
            for t, v, *long in keys:
                if last is not None:
                    out.append((t, ON if last else OFF))
                    t += long[0] if long else .12
                out.append((t, ON if v else OFF))
                last = v
            held(a, bone, *out, channel='scale')

    SHOW = {'arm_l': (-80, -20, 0), 'fore_l': (-34, 0, 0), 'hand_l': (0, 0, 0), 'chain': (120, 0, 0)}
    WAIT = {'arm_r': (0, 0, 22), 'fore_r': (-14, 0, -20), 'torso': (-3, 0, 0), 'head': (7, 0, 0), 'hand_r': (0, 0, -6)}

    a = r.anim('misc.idle', 6.0, True)
    a.wave('torso', (.8, 0, 0)).wave('head', (1.2, 0, 0), phase=.15).wave('arm_r', (1.2, 0, 1), phase=.1).wave('arm_l', (1.4, 0, 0), phase=.4).wave('hat', (0, 0, .6), phase=.3)
    a.rot('hand_r', (0, Z), (3.2, Z), *[(3.4 + .12 * k, (0, 0, -9 if k % 2 else 3)) for k in range(6)], (4.4, Z), (6, Z))
    blow(a)
    kit(a)

    # when somebody comes too close: the back of a hand, without looking
    a = r.anim('attack.cuff', .8, HOLD)
    held(a, 'arm_l', (0, Z), (.22, (-60, 54, -20)), (.38, (-78, -46, 0)), (.5, (-74, -52, 0)), (.8, Z))
    held(a, 'fore_l', (0, Z), (.22, (-50, 0, 0)), (.38, (6, 0, 0)), (.8, Z))
    held(a, 'torso', (0, Z), (.22, (0, 26, 0)), (.38, (4, -24, 0)), (.8, Z))
    held(a, 'head', (0, Z), (.22, (4, -22, 0)), (.38, (4, 20, 0)), (.8, Z))
    kit(a)

    # The challenge. He stops, he touches the brim, he lets the lid of the watch fall open and holds it up, so that nobody can say they had not known
    a = r.anim('attack.challenge', 3.0, HOLD)
    held(a, 'arm_r', (0, Z), (.35, (-74, 0, 6)), (.6, (-70, 0, 6)), (.85, (-74, 0, 6)), (1.2, WAIT['arm_r']))
    held(a, 'fore_r', (0, Z), (.35, (-104, 0, -14)), (.6, (-96, 0, -14)), (.85, (-104, 0, -14)), (1.2, WAIT['fore_r']))
    held(a, 'hand_r', (0, Z), (1.2, WAIT['hand_r']))
    held(a, 'head', (0, Z), (.35, (4, 0, 0)), (.6, (18, 0, 0)), (.85, (18, 0, 0)), (1.15, (2, 0, 0)), (2.2, (2, 0, 0)), (2.5, WAIT['head']))
    held(a, 'hat', (0, Z), (.4, Z), (.6, (10, 0, 0)), (.85, (10, 0, 0)), (1.1, Z))
    held(a, 'torso', (0, Z), (.6, (6, 0, 0)), (1.1, WAIT['torso']))
    held(a, 'arm_l', (0, Z), (1.0, Z), (1.25, (-10, -26, 0)), (1.45, (-10, -26, 0)), (1.8, (-88, -20, 0)), (1.95, SHOW['arm_l']))
    held(a, 'fore_l', (0, Z), (1.0, Z), (1.25, (-70, 20, 0)), (1.45, (-70, 20, 0)), (1.8, SHOW['fore_l']))
    held(a, 'chain', (0, Z), (1.4, (80, 0, 0)), (1.8, (150, 0, 0)), (2.0, (104, 0, 0)), (2.2, (128, 0, 0)), (2.4, SHOW['chain']))
    held(a, 'lid', (0, Z), (2.0, Z), (2.12, (0, 0, 0)), (2.3, (-150, 0, 0)), (2.4, (-138, 0, 0)), (2.5, (-145, 0, 0)))
    kit(a, watch=[(0, 0), (1.3, 1, .14)])
    blow(a, 1.3, 2)

    def standing(a, how=1.0):
        for b, v in {**SHOW, **WAIT, 'lid': (-145, 0, 0)}.items():
            if b not in ('hand_r', 'head'):
                a.rot(b, (0, v), (a.length, v))
        kit(a, watch=[(0, 1)])
        blow(a, how)
    # It ticks. His hand hangs beside the holster, and only the fingers are alive
    # Once in a while he looks at the watch that swings from his other hand, a full swing for every two strokes, and back at whoever it is
    a = r.anim('attack.count', 4.0, True)
    standing(a, 1.6)
    a.wave('chain', (15, 0, 0), base=SHOW['chain'], cycles=4)
    a.wave('torso', (.9, 0, 0), base=WAIT['torso'], cycles=2)
    a.rot('head', (0, WAIT['head']), (.9, (8, 1, 0)), (1.1, (15, -27, 0)), (1.24, (13, -24, 0)), (1.9, (14, -25, 0)), (2.08, (5, 3, 0)), (2.25, WAIT['head']), (3.1, (8, 0, 2)), (4.0, WAIT['head']))
    a.rot('arm_r', (0, WAIT['arm_r']), (.6, (0, 0, 20)), (1.5, (1, 0, 24)), (2.1, (3, 0, 17)), (2.9, (4, 0, 16)), (4.0, WAIT['arm_r']))
    a.rot('fore_r', (0, WAIT['fore_r']), (1.5, (-14, 0, -21)), (2.1, (-20, 0, -16)), (2.9, (-21, 0, -15)), (4.0, WAIT['fore_r']))
    a.rot('hand_r', *[(.25 * k, (0, 0, -6 + (7 if k % 2 else -5) * (1.3 if 8 <= k < 12 else .8))) for k in range(16)], (4.0, (0, 0, -10)))

    # TWELVE. He has not been fast since the frost: the arm has to be broken loose first. Then it comes up all at once
    a = r.anim('attack.draw', 2.2, HOLD)
    held(a, 'arm_r', (0, WAIT['arm_r']), (.12, (4, 0, 26)), (.3, (10, 0, 14)), (.42, (12, 0, 10)), (.5, (9, 0, 13)), (.66, (14, 0, 9)), (.74, (11, 0, 11)), (.92, (16, 0, 8)), (1.12, (-150, -8, 6)), (1.28, (-158, -8, 8)), (1.4, (-66, 6, 0)), (1.52, (-48, 10, 0)), (1.8, (-60, 4, 0)), (2.2, Z))
    held(a, 'fore_r', (0, WAIT['fore_r']), (.3, (-26, 0, -6)), (.92, (-32, 0, 0)), (1.12, (-70, 0, 0)), (1.28, (-76, 0, 0)), (1.4, (4, 0, 0)), (1.8, (0, 0, 0)), (2.2, Z))
    held(a, 'torso', (0, WAIT['torso']), (.3, (-2, -4, 0)), (.92, (2, -8, 2)), (1.12, (-8, -16, 0)), (1.28, (-10, -18, 0)), (1.4, (10, 16, 0)), (1.8, (6, 10, 0)), (2.2, Z))
    held(a, 'head', (0, WAIT['head']), (.92, (6, 4, 0)), (1.28, (8, 14, 0)), (1.4, (2, -14, 0)), (1.8, (0, -8, 0)), (2.2, Z))
    held(a, 'arm_l', (0, SHOW['arm_l']), (.5, (-60, -14, 0)), (1.2, (-30, 0, 10)), (1.8, (-10, 0, 6)), (2.2, Z))
    held(a, 'fore_l', (0, SHOW['fore_l']), (1.2, (-20, 0, 0)), (2.2, Z))
    held(a, 'chain', (0, SHOW['chain']), (.5, (80, 0, 0)), (.8, (60, 0, 0)), (1.2, (40, 0, 0)), (2.2, Z))
    held(a, 'lid', (0, (-145, 0, 0)), (1.3, (-145, 0, 0)), (1.45, Z))
    kit(a, hand=[(0, 0), (.9, 1, .1), (1.38, 0, .02)], watch=[(0, 1), (1.8, 0, .16)], hip=[(0, 1), (.9, 0, .1), (1.6, 1, .6)])      # out of one goes what the other holds, and a new one grows where it stood
    a.wave('coat_r', (14, 0, 6), cycles=2).wave('coat_l', (12, 0, -6), cycles=2, phase=.3)

    # Somebody could not wait. He shakes his head about it, twice. He is in no hurry any more, for this was not a duel
    a = r.anim('attack.foul', 1.9, HOLD)
    held(a, 'head', (0, WAIT['head']), (.18, (4, 22, 0)), (.36, (4, -22, 0)), (.54, (4, 18, 0)), (.7, (4, -8, 0)), (.8, (8, 10, 0)), (1.12, (2, -14, 0)), (1.9, Z))
    held(a, 'arm_l', (0, SHOW['arm_l']), (.3, (-60, -20, 0)), (.5, (-20, 0, 0)), (1.9, Z))
    held(a, 'fore_l', (0, SHOW['fore_l']), (.5, (-20, 0, 0)), (1.9, Z))
    held(a, 'chain', (0, SHOW['chain']), (.4, (60, 0, 0)), (1.9, Z))
    held(a, 'lid', (0, (-145, 0, 0)), (.2, (-145, 0, 0)), (.3, Z))
    held(a, 'arm_r', (0, WAIT['arm_r']), (.4, (6, 0, 14)), (.62, (14, 0, 9)), (.84, (-154, -8, 6)), (.98, (-158, -8, 8)), (1.1, (-66, 6, 0)), (1.24, (-48, 10, 0)), (1.9, Z))
    held(a, 'fore_r', (0, WAIT['fore_r']), (.62, (-32, 0, 0)), (.84, (-70, 0, 0)), (1.1, (4, 0, 0)), (1.9, Z))
    held(a, 'torso', (0, WAIT['torso']), (.62, (0, -6, 0)), (.84, (-8, -16, 0)), (1.1, (10, 16, 0)), (1.9, Z))
    kit(a, hand=[(0, 0), (.6, 1, .1), (1.08, 0, .02)], watch=[(0, 1), (.42, 0, .16)], hip=[(0, 1), (.6, 0, .1), (1.28, 1, .6)])
    a.wave('coat_r', (12, 0, 6), cycles=2).wave('coat_l', (10, 0, -6), cycles=2, phase=.3)

    # Somebody does not care to. That is their right. Two fingers to the brim, a small bow, and he has never seen them
    a = r.anim('misc.tip_hat', 2.0, HOLD)
    held(a, 'arm_l', (0, SHOW['arm_l']), (.4, (-20, -20, 0)), (.6, Z))
    held(a, 'fore_l', (0, SHOW['fore_l']), (.4, (-60, 20, 0)), (.7, Z))
    held(a, 'chain', (0, SHOW['chain']), (.4, (70, 0, 0)), (.7, Z))
    held(a, 'lid', (0, (-145, 0, 0)), (.14, Z))
    held(a, 'arm_r', (0, WAIT['arm_r']), (.5, WAIT['arm_r']), (.85, (-74, 0, 6)), (1.05, (-62, 0, 6)), (1.4, (-62, 0, 6)), (1.75, Z))
    held(a, 'fore_r', (0, WAIT['fore_r']), (.5, WAIT['fore_r']), (.85, (-104, 0, -14)), (1.05, (-98, 0, -14)), (1.4, (-98, 0, -14)), (1.75, Z))
    held(a, 'head', (0, WAIT['head']), (.8, (4, 0, 0)), (1.05, (24, 0, 0)), (1.4, (24, 0, 0)), (1.75, Z))
    held(a, 'torso', (0, WAIT['torso']), (.8, Z), (1.05, (14, 0, 0)), (1.4, (14, 0, 0)), (1.8, Z))
    held(a, 'hat', (0, Z), (.85, Z), (1.05, (12, 0, 0)), (1.4, (12, 0, 0)), (1.7, Z))
    kit(a, watch=[(0, 1), (.4, 0, .14)])
    blow(a, 1.2, 1)

    # The same to somebody he has not even asked yet, or who does not let him finish: his hands are free
    a = r.anim('misc.greet', 1.8, HOLD)
    held(a, 'arm_r', (0, Z), (.12, (5, 0, 4)), (.45, (-76, 0, 6)), (.55, (-74, 0, 6)), (.75, (-62, 0, 6)), (1.15, (-62, 0, 6)), (1.5, (-14, 0, 5)), (1.65, (3, 0, 0)), (1.8, Z))
    held(a, 'fore_r', (0, Z), (.45, (-106, 0, -14)), (.55, (-104, 0, -14)), (.75, (-98, 0, -14)), (1.15, (-98, 0, -14)), (1.5, (-22, 0, 0)), (1.8, Z))
    held(a, 'head', (0, Z), (.4, (-3, 0, 0)), (.75, (25, 0, 0)), (.88, (23, 0, 0)), (1.15, (24, 0, 0)), (1.5, (-2, 0, 0)), (1.8, Z))
    held(a, 'torso', (0, Z), (.4, (-3, 0, 0)), (.75, (15, 0, 0)), (.88, (13, 0, 0)), (1.15, (14, 0, 0)), (1.55, (-1, 0, 0)), (1.8, Z))
    held(a, 'hat', (0, Z), (.52, Z), (.75, (12, 0, 0)), (1.15, (12, 0, 0)), (1.45, Z))
    held(a, 'arm_l', (0, Z), (.75, (8, 0, 4)), (1.15, (7, 0, 4)), (1.6, Z))
    kit(a)
    blow(a, 1.2, 1)

    # The hand is at the holster, and it is over. What was in it lies about him in pieces. He goes down on one knee, and there he stays for a while. The watch he does not let go of
    a = r.anim('misc.beaten', 4.0, HOLD)
    held(a, 'torso', (0, WAIT['torso']), (.08, (-20, 24, 0)), (.16, (-23, 27, 0)), (.32, (-15, 21, 0)), (.62, (14, 9, 0)), (.82, (31, 5, 0)), (1.0, (25, 6, 0)), (2.0, (24, 6, 0)), (2.5, (22, 5, 0)), (3.1, (27, 6, 0)), (3.3, (30, 4, 0)), (3.65, (12, 0, 0)), (3.85, (-2, 0, 0)), (4.0, Z))
    held(a, 'head', (0, WAIT['head']), (.08, (-24, 10, 0)), (.18, (-28, 12, 0)), (.34, (-10, 6, 0)), (.84, (34, 0, 0)), (1.02, (26, 0, 0)), (1.6, (30, 0, 0)), (2.05, (-10, 0, 0)), (2.2, (-7, 0, 0)), (2.9, (-8, 0, 0)), (3.2, (20, 0, 0)), (3.75, (6, 0, 0)), (4.0, Z))
    held(a, 'arm_r', (0, (10, 0, 14)), (.08, (-40, 0, 70)), (.2, (-46, 0, 78)), (.45, (-24, 0, 48)), (.84, (-20, -10, 4)), (.98, (-27, -10, 7)), (2.4, (-25, -10, 6)), (3.2, (-30, -10, 6)), (3.6, (-14, 0, 8)), (4.0, Z))
    held(a, 'fore_r', (0, (-26, 0, 0)), (.08, (-10, 0, 0)), (.45, (-28, 0, 0)), (.84, (-70, 0, 0)), (.98, (-63, 0, 0)), (3.2, (-66, 0, 0)), (4.0, Z))
    held(a, 'arm_l', (0, SHOW['arm_l']), (.12, (-58, -6, 14)), (.32, (-34, 6, 22)), (.84, (-66, 34, 0)), (1.0, (-60, 34, 0)), (3.2, (-62, 34, 0)), (3.55, (-26, -14, 0)), (3.75, (-12, -10, 0)), (4.0, Z))
    held(a, 'fore_l', (0, SHOW['fore_l']), (.84, (-55, 0, 0)), (1.0, (-50, 0, 0)), (3.2, (-52, 0, 0)), (3.55, (-68, 14, 0)), (3.75, (-40, 8, 0)), (4.0, Z))
    held(a, 'chain', (0, SHOW['chain']), (.12, (70, 0, 10)), (.35, (128, 0, 12)), (.62, (74, 0, 6)), (.9, (124, 0, -6)), (1.2, (98, 0, 4)), (1.5, (120, 0, -3)), (1.8, (106, 0, 2)), (2.1, (115, 0, 0)), (2.5, (110, 0, 0)), (3.2, (112, 0, 0)), (3.55, (84, 0, 0)), (3.8, (50, 0, 0)), (4.0, Z))
    held(a, 'lid', (0, (-145, 0, 0)), (.14, (-120, 0, 0)), (.3, (-150, 0, 0)), (3.3, (-145, 0, 0)), (3.44, Z))
    held(a, 'root', (0, Z), (.12, (0, .3, 1.8)), (.3, (0, 0, 1.6)), (.45, (0, -.8, 1.6)), (.62, (0, -3.2, 1.6)), (.78, (0, -5.6, 1.6)), (.92, (0, -4.9, 1.6)), (1.05, (0, -5.2, 1.6)), (3.15, (0, -5.2, 1.6)), (3.3, (0, -5.4, 1.5)), (3.65, (0, -.9, .8)), (4.0, Z), channel='pos')
    held(a, 'leg_r', (0, Z), (.12, (9, 0, 0)), (.3, (4, 0, 0)), (.8, (6, 0, 0)), (3.2, (6, 0, 0)), (4.0, Z))
    held(a, 'shin_r', (0, Z), (.3, (6, 0, 0)), (.8, (80, 0, 0)), (3.2, (80, 0, 0)), (4.0, Z))
    held(a, 'leg_l', (0, Z), (.12, (-12, 0, 0)), (.3, (-8, 0, 0)), (.8, (-76, 0, 0)), (3.2, (-76, 0, 0)), (4.0, Z))
    held(a, 'shin_l', (0, Z), (.3, (8, 0, 0)), (.8, (76, 0, 0)), (3.2, (76, 0, 0)), (4.0, Z))
    held(a, 'coat_r', (0, Z), (.14, (-16, 0, 4)), (.5, (20, 0, 6)), (.85, (52, 0, 12)), (1.1, (44, 0, 7)), (2.2, (47, 0, 9)), (3.2, (45, 0, 8)), (4.0, Z))
    held(a, 'coat_l', (0, Z), (.14, (-18, 0, -4)), (.5, (-8, 0, -7)), (.85, (-34, 0, -14)), (1.1, (-28, 0, -9)), (2.2, (-31, 0, -11)), (3.2, (-30, 0, -10)), (4.0, Z))
    held(a, 'hat', (0, Z), (.1, (-9, 0, -4)), (.3, (3, 0, 3)), (.5, Z), (.86, (7, 0, 0)), (1.05, (-2, 0, 0)), (1.2, Z))
    kit(a, watch=[(0, 1), (3.62, 0, .14)], hip=[(0, 1), (.04, 0, .06), (3.2, 1, .6)])

    # A bell, and it was not his. He looks at the watch, he shakes it, he holds it to where an ear would be. Meanwhile it is noon
    a = r.anim('misc.fooled', 3.0, HOLD)
    held(a, 'arm_l', (0, SHOW['arm_l']), (.4, (-70, -22, 0)), *[(.7 + .12 * k, (-70 + (10 if k % 2 else -8), -22, 0)) for k in range(7)], (1.7, (-128, -10, 0)), (2.5, (-128, -10, 0)), (3.0, Z))
    held(a, 'fore_l', (0, SHOW['fore_l']), (.4, (-46, 30, 0)), (1.5, (-46, 30, 0)), (1.7, (-70, 40, 0)), (2.5, (-70, 40, 0)), (3.0, Z))
    held(a, 'chain', (0, SHOW['chain']), (.5, (110, 0, 0)), *[(.75 + .12 * k, (110 + (24 if k % 2 else -24), 0, 0)) for k in range(7)], (1.8, (150, 0, 0)), (2.5, (150, 0, 0)), (3.0, Z))
    held(a, 'head', (0, WAIT['head']), (.12, (-6, 0, 0)), (.3, (26, 20, 0)), (1.5, (26, 20, 0)), (1.75, (8, 26, 14)), (2.5, (8, 26, 14)), (3.0, Z))
    held(a, 'torso', (0, WAIT['torso']), (.12, (-8, 0, 0)), (.4, (8, 6, 0)), (2.5, (6, 6, 0)), (3.0, Z))
    held(a, 'arm_r', (0, WAIT['arm_r']), (.12, (0, 0, 34)), (.5, (0, 0, 8)), (3.0, Z))
    held(a, 'lid', (0, (-145, 0, 0)), (2.6, (-145, 0, 0)), (2.75, Z))
    kit(a, watch=[(0, 1), (2.74, 0, .16)])
    blow(a, 1, 1)

    # There is nobody left to wait for. He shuts the watch
    a = r.anim('misc.shut', 1.2, HOLD)
    held(a, 'lid', (0, (-145, 0, 0)), (.3, (-145, 0, 0)), (.42, Z))
    for b in ('arm_l', 'fore_l', 'chain'):
        held(a, b, (0, SHOW[b]), (.5, SHOW[b]), (1.1, Z))
    for b in ('arm_r', 'fore_r', 'torso', 'head'):
        held(a, b, (0, WAIT[b]), (.5, WAIT[b]), (1.1, Z))
    kit(a, watch=[(0, 1), (.82, 0, .16)])
    blow(a)

    # It has been noon twice, and he was beaten twice. That will do. He takes off his hat, and under it there is no more of him than there was
    a = r.anim('misc.settled', 4.0, HOLD)
    for b in ('arm_l', 'fore_l', 'chain'):                                                 # first of all he puts the watch away. He will not need it any more
        held(a, b, (0, SHOW[b]), (.18, SHOW[b]), (.62, Z))
    held(a, 'lid', (0, (-145, 0, 0)), (.05, (-145, 0, 0)), (.17, Z))
    held(a, 'torso', (0, WAIT['torso']), (.5, (-4, 0, 0)), (1.4, (18, 0, 0)), (2.2, (18, 0, 0)), (2.8, (4, 0, 0)))
    held(a, 'head', (0, WAIT['head']), (.6, (0, 0, 0)), (1.4, (22, 0, 0)), (2.2, (22, 0, 0)), (2.8, (-10, 0, 0)))
    held(a, 'arm_r', (0, WAIT['arm_r']), (.5, (-74, 0, 6)), (.7, (-78, 0, 6)), (1.2, (-58, -22, 0)), (2.2, (-54, -26, 0)), (4.0, (-50, -26, 0)))
    held(a, 'fore_r', (0, WAIT['fore_r']), (.5, (-104, 0, -14)), (.7, (-108, 0, -14)), (1.2, (-40, 0, 24)))
    held(a, 'hat', (0, Z), (.7, Z), (1.2, (24, 0, -14)), (2.2, (24, 0, -14)))
    held(a, 'hat', (0, Z), (.7, Z), (.85, (0, 3, -2)), (1.2, (-4.4, -11.6, -9)), (2.2, (-4.4, -11.6, -9)), channel='pos')
    held(a, 'root', (0, ON), (2.7, ON), (3.2, (1.14, .68, 1.14)), (3.7, (1.5, .12, 1.5)), (4.0, (1.7, .02, 1.7)), channel='scale')         # caramel, after all
    kit(a, watch=[(0, 1), (.42, 0, .16)])
    a.wave('coat_r', (3, 0, 2)).wave('coat_l', (3.4, 0, -2), phase=.35)


# --------------------------------------------------------------------------------------------------------------- his noon
FACE = ramp('#8f938c', '#aeb2aa', '#c9ccc3', '#dfe0d6', n=7)
BEATS = 8


def stranger_noon():
    """The hour itself: a clock of frost that comes out of the ground behind him, as large as the moon when it rises. Both small hands stand at eight minutes to twelve. The long one goes round, an eighth of the way with every stroke."""
    r = Rig('stranger_noon', 128, seed=1152, visible=(5, 5))
    root = r.bone('root')
    disc = root.bone('disc', (0, 26, 0))
    R = 26

    def plate(f):
        f.material(FACE[1:5], grain=.7, fall=.5)
        for a in (f.front, f.back):
            h, w = a.shape[:2]
            for y in range(h):
                for x in range(w):
                    d, turn = math.hypot(x + .5 - w / 2, y + .5 - h / 2), math.atan2(y + .5 - h / 2, x + .5 - w / 2)
                    edge = R - .4
                    if d > edge:
                        a[y, x] = 0
                        continue
                    rim = d > edge - 3
                    c = f.pick(FACE[4:]) if rim else tuple(a[y, x])
                    if not rim and abs(d - 20) < .55:
                        c = mix(c, FACE[-1], .55)
                    ray = abs(math.sin(turn * 6 + .3 * math.sin(d * .5)))                    # ferns of frost from the rim inward
                    if not rim and ray < .16 and d > 8 + 5 * f.rng.random():
                        c = mix(c, FACE[-1], .5)
                    a[y, x] = (*c[:3], 205 if rim else int(118 + 22 * (d / R) + 14 * f.rng.random()))
        for a in (f.left, f.right, f.top, f.bottom):
            a[:] = 0
    disc.cube((-26, 0, 0), (52, 52, 1), plate)

    def notch(f, glow=False):
        f.material(AMBER[3:] if glow else FELT[1:5], grain=.5, fall=.4)
        if glow:
            f.glow_all()
    for k in range(12):                                                                   # the hours
        long = 4 if k % 3 == 0 else 2
        h = disc.bone(f'hour_{k}', (0, 26, .5), (0, 0, k * 30))
        h.cube((-1 if long == 4 else -.5, 48 - long, -.5), (2 if long == 4 else 1, long, 2), notch, share=f'notch_{long}', inflate=.05)
    for k in range(1, BEATS + 1):                                                         # and one light for each of the eight minutes
        b = disc.bone(f'light_{k}', (0, 26, .5), (0, 0, k * 45))
        b.bone(f'lamp_{k}', (0, 40.5, .5)).cube((-1.5, 39, -.5), (3, 3, 2), lambda f: notch(f, True), share='lamp', inflate=.12)

    def hand(f):
        f.material(FELT[:4], grain=.6, fall=.2)
    disc.bone('hour_hand', (0, 26, .5), (0, 0, -4)).cube((-1.5, 25, -.5), (3, 11, 2), hand, inflate=.2)
    disc.bone('minute_hand', (0, 26, .5), (0, 0, -48)).cube((-1, 25, -.5), (2, 18, 2), hand, inflate=.32)

    def long_(f):
        f.material(AMBER[2:], grain=.5, fall=.4)
        f.glow_all()
    disc.bone('sweep', (0, 26, .5)).cube((-.5, 21, -.5), (1, 24, 2), long_, inflate=.42)
    disc.cube((-2, 24, -.5), (4, 4, 2), lambda f: f.material(AMBER[1:5], grain=.5, fall=.5), inflate=.55)

    def drift(f):
        f.material(RIME[1:], grain=.6, fall=.5)
    for x, w, h, z in ((-13, 9, 3, -2), (-5, 11, 4, -3), (5, 8, 3, -2)):                     # where it has broken through
        root.bone(f'drift_{x + 20}', (x + w / 2, 0, 0)).cube((x, 0, z), (w, h, 6), drift)

    down = (0, -56, 0)

    def at(a, beat, lamps, minutes=0, hours=0):
        held(a, 'sweep', (0, (0, 0, 45 * beat)))
        for k in range(1, BEATS + 1):
            held(a, f'lamp_{k}', (0, ON if k <= lamps else OFF), channel='scale')
        held(a, 'minute_hand', (0, (0, 0, minutes)))
        held(a, 'hour_hand', (0, (0, 0, hours)))
    drifts = [b.name for b in r.bones if b.name.startswith('drift_')]
    a = r.anim('misc.come', 1.6, HOLD)
    at(a, 0, 0)
    held(a, 'disc', (0, down), (.2, down), (1.2, (0, 1, 0)), (1.35, (0, -1.6, 0)), channel='pos')
    held(a, 'disc', (0, OFF), (.1, OFF), (.12, ON), channel='scale')                          # where the ground is thin nobody sees it hang there beforehand
    for d in drifts:
        held(a, d, (0, OFF), (.1, OFF), (.4, (1.1, 1.3, 1.1)), (.7, ON), channel='scale')
    for k in range(BEATS + 1):
        a = r.anim(f'misc.beat_{k}', .5, HOLD)
        at(a, k, k)
        held(a, 'disc', (0, (0, -1.6, 0)), channel='pos')
        if k:
            held(a, 'sweep', (0, (0, 0, 45 * (k - 1))), (.08, (0, 0, 45 * k + 7)), (.16, (0, 0, 45 * k - 3)), (.24, (0, 0, 45 * k)))
            held(a, f'lamp_{k}', (0, OFF), (.05, OFF), (.12, (1.7, 1.7, 1.2)), (.3, ON), channel='scale')
    for k in range(BEATS + 1):                                                            # it sticks. It is a very old frost
        a = r.anim(f'misc.stuck_{k}', .5, True)
        at(a, k, k)
        held(a, 'disc', (0, (0, -1.6, 0)), channel='pos')
        a.rot('sweep', *[(.0625 * i, (0, 0, 45 * k + (5 if i % 2 else 0))) for i in range(8)], (.5, (0, 0, 45 * k)))
    a = r.anim('misc.noon', 1.0, HOLD)                                                    # all hands up, and so they stay for as long as it rings
    at(a, 8, 8)
    held(a, 'sweep', (0, (0, 0, 315)), (.08, (0, 0, 367)), (.16, (0, 0, 357)), (.24, (0, 0, 360)))
    held(a, 'lamp_8', (0, OFF), (.05, OFF), (.12, (1.7, 1.7, 1.2)), (.3, ON), channel='scale')
    held(a, 'minute_hand', (0, Z), (.12, (0, 0, 54)), (.2, (0, 0, 45)), (.28, (0, 0, 48)))
    held(a, 'hour_hand', (0, Z), (.12, (0, 0, 7)), (.24, (0, 0, 4)))
    held(a, 'disc', (0, (0, -1.6, 0)), (.08, (0, -.2, 0)), (.2, (0, -1.9, 0)), (.32, (0, -1.6, 0)), channel='pos')
    held(a, 'disc', (0, ON), (.08, (1.06, 1.06, 1)), (.24, ON), channel='scale')
    for k in range(BEATS + 1):                                                            # not today; or, after the last of them, no more. It goes with its hands as they are, and the lights go out one after the other
        a = r.anim(f'misc.go_{k}', 1.2, HOLD)
        at(a, k, k, *((48, 4) if k == BEATS else ()))
        for i in range(1, k + 1):
            held(a, f'lamp_{i}', (0, ON), (.05 * i, ON), (.05 * i + .16, OFF), channel='scale')
        held(a, 'disc', (0, (0, -1.6, 0)), (.14, (0, -.6, 0)), (.35, (0, -5, 0)), (.6, (0, -18, 0)), (.85, (0, -39, 0)), (1.03, down), channel='pos')
        held(a, 'disc', (0, ON), (1.03, ON), (1.05, OFF), channel='scale')
        for d in drifts:
            held(a, d, (0, ON), (.3, (1.08, 1.15, 1.08)), (.8, ON), (1.2, OFF), channel='scale')
    a = r.anim('misc.idle', 1.0, True)
    at(a, 3, 3)
    held(a, 'disc', (0, (0, -1.6, 0)), channel='pos')
    return r


def caramel_shard():
    r = Rig('caramel_shard', 32, seed=93, visible=(2, 2))
    b = r.bone('root', pivot=(0, 2, 0))

    def glassy(f):
        f.material(AMBER[3:], grain=.4, fall=.6)
        f.alpha(236)
    b.cube((-1, 1, 0), (2, 2, 5), glassy)
    b.cube((-1, 1.5, -5), (2, 1, 6), glassy, inflate=-.1)
    b.cube((-.5, 1.5, -9), (1, 1, 5), glassy, inflate=-.22)
    b.cube((-.5, 1.5, 4.6), (1, 1, 3), glassy, inflate=-.2)
    r.anim('misc.idle', .4, True).rot('root', (0, Z), (.1, (0, 0, 90)), (.2, (0, 0, 180)), (.3, (0, 0, 270)), (.4, (0, 0, 360)))
    return r


# ----------------------------------------------------------------------------------------------------- what they leave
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


def antler_picture():
    return picture(['................', '..........e.....', '...e......d..e..', '...d..e..cd..d..', '...c..d..c..dc..', '...cc.c..c.cc...', '....cccc.ccc....', '......cc.cb.....', '.......cccb.....', '........ccb.....', '........cb......', '.......ccb......', '......bcba......', '......aba.......', '................', '................'],
                   dict(a='#5d4734', b='#7a6048', c='#9a7f60', d='#b99f7c', e='#d2bd99'))


def deed_picture():
    return picture(['................', '................', '..ppppppppppqo..', '..pqqqqqqqqqqo..', '...qwwwqwwqwq...', '...qqqqqqqqqq...', '...qwwqwwwqwq...', '...pqqqqqqqqq...', '...pwwwwqwwqq...', '...pqqqqqqqqo...', '...pqwwqqqrro...', '...pqqqqqrsro...', '..oqqqqqqqrroo..', '..oooooooooooo..', '................', '................'],
                   dict(p='#dccca6', q='#cdb98f', o='#a68f66', w='#8d7550', r='#7e493c', s='#a06a55'))


def watch_picture():
    return picture(['..tt............', '.t..t...........', '....st..........', '.....st.........', '......s.........', '.....tst........', '....ssttss......', '...sffffffs.....', '..sffkffffft....', '..sffkkffgft....', '..tfffkkfgft....', '..tffffffgft....', '..tgfffffggt....', '...tgggggtu.....', '....uttttu......', '................'],
                   dict(t='#8d887a', s='#b4af9f', u='#6f6a5e', f='#d9d8cc', g='#bfc1b6', k='#2a201a'))


CREATURES = {
    'jackalope': dict(
        name='Jackalope', rig=jackalope,
        voice={'ambient': ('Jackalope grunts', loan('entity.rabbit.ambient', .8, .75)), 'hurt': ('Jackalope hurts', loan('entity.rabbit.hurt', .8, .8)), 'death': ('Jackalope dies', loan('entity.rabbit.death', .8, .8))},
        sounds={'bow': ('Antlers click', loan('entity.goat.horn_break', .35, 1.7)), 'hop': ('Jackalope counts a hop', loan('entity.rabbit.jump', 1, .85), loan('block.note_block.hat', .35, 1.2)), 'whirl': ('Jackalope whirls around', loan('entity.breeze.jump', .3, 1.6)),
                'stamp': ('Jackalope stamps a foot', loan('block.wood.fall', 1, .6), loan('block.note_block.basedrum', .6, .8)), 'gasp': ('Jackalope is hit by nothing', loan('entity.rabbit.hurt', .7, 1.4)), 'thud': ('Jackalope faints', loan('entity.player.small_fall', 1, .7)),
                'sigh': ('Jackalope sighs its last', loan('entity.fox.sleep', .7, 1.3)), 'aghast': ('Jackalope is horrified', loan('entity.rabbit.attack', .7, 1.5)), 'fan': ('Jackalope fans', loan('entity.phantom.flap', .35, 1.8)), 'well': ('Jackalope has recovered', loan('entity.rabbit.ambient', .9, 1.2))},
        loot=[drop('minecraft:rabbit', 0, 1), drop('minecraft:rabbit_hide', 0, 1), drop('jackalope_antler', 1, 1, chance=.08)],
        egg=('#b08a60', [('#8a6646', 6), ('#dccbb0', 4)], (['................', '....e....e......', '...ed....de.....', '....dd..dd......', '.....d..d.......', '....ssssss......', '....ksssks......', '....sscccs......', '.....ccnc.......', '......cc........', '................', '................',
             '................', '................', '................', '................'], dict(e='#d2bd99', d='#9a7f60', s='#c29d72', c='#e4d6be', k='#1d1512', n='#5e3f38')))),
    'the_stranger': dict(
        name='The Stranger', rig=the_stranger,
        voice={'ambient': ('A watch does not tick', loan('block.chain.step', .5, .6)), 'hurt': ('The Stranger cracks', loan('block.glass.hit', .8, .5), loan('block.honey_block.hit', .8, .7)), 'death': ('The Stranger has been met', loan('block.glass.break', .9, .5), loan('block.bell.resonate', .5, .7))},
        sounds={'challenge': ('A watch is opened', loan('item.flintandsteel.use', .7, .7), loan('block.note_block.chime', .7, .6)), 'rise': ('A clock comes out of the ground', loan('block.powder_snow.place', 1.2, .5), loan('block.glass.step', 1, .5)), 'tick': ('A minute strikes', loan('block.note_block.hat', 1.2, .6), loan('block.note_block.bell', .5, .5)),
                'stuck': ('A clock sticks', loan('block.chain.hit', .8, .6)), 'noon': ('The bell strikes twelve', loan('block.bell.use', 2.0, .8), loan('block.bell.resonate', 1.2, 1)), 'crack': ('A frozen arm breaks loose', loan('block.glass.hit', .8, .6)), 'throw': ('The Stranger throws', loan('item.trident.throw', .9, .8)),
                'foul': ('Somebody could not wait', loan('block.note_block.didgeridoo', .8, .6)), 'hit': ('Caramel ice bursts', loan('block.glass.break', .8, .8), loan('block.honey_block.break', .7, 1)), 'beaten': ('A splinter bursts in a hand', loan('block.glass.break', 1.1, .7), loan('block.note_block.bell', .8, 1.2)),
                'tip': ('A hat is tipped', loan('item.armor.equip_leather', .7, .7)), 'shut': ('A watch is shut', loan('block.iron_trapdoor.close', .4, 1.8)), 'cuff': ('The Stranger strikes', loan('entity.player.attack.weak', .8, .6)), 'settled': ('An appointment has been kept', loan('block.bell.use', .7, .5))},
        loot=[drop('minecraft:gold_nugget', 0, 3), drop('frostbound:butterscotch_band_block', 0, 1), drop('second_deed', 1, 1, chance=.08), drop('stopped_watch', 1, 1, chance=.05)],
        egg=('#75604e', [('#5e4b3d', 6), ('#b07a3b', 4)], (['................', '................', '.....ffffff.....', '.....ffffff.....', '.....oooooo.....', '..rffffffffffr..', '..a..dddddd..a..', '..a..dkddkd.....', '.....bbbbbb.....', '.....bbbbbb.....', '......b.bb......', '....w..b..w.....', '....wwwwwww.....',
             '....oowwwoo.....', '................', '................'], dict(f='#463a32', o='#6d3b31', r='#c8cac0', a='#cb9a58', d='#4a2f1a', k='#120d0a', b='#a8733a', w='#84704f'))),
        spawns=(90, 1, 1), fear=8, tags=['frostbound:frost_legion']),
}
ITEMS = {
    'jackalope_antler': dict(name='Jackalope Antler', picture=antler_picture, desc='Shed in good health. It grows back larger, they say'),
    'second_deed': dict(name='Deed to Claim No. 7', picture=deed_picture, desc='The second of two. "Noon, by the well. Bring this. H. Nougat"'),
    'stopped_watch': dict(name='Stopped Watch', picture=watch_picture, desc='Eight minutes to twelve. Hold it up before a Stranger, and he remembers his manners'),
}
WORDS = {
    'entity.frostbound.stranger_noon': 'Noon', 'entity.frostbound.caramel_shard': 'Caramel Splinter',
    'message.frostbound.stranger.challenge': 'Stand still, and strike after the bell. Or walk away.',
    'message.frostbound.stranger.noon': 'Noon', 'message.frostbound.stranger.fooled': 'That was not his bell.', 'message.frostbound.stranger.early': 'Too early', 'message.frostbound.stranger.won': 'Quicker than noon', 'message.frostbound.stranger.late': 'Too late',
    'message.frostbound.stranger.declined': 'He tips his hat.', 'message.frostbound.stranger.rude': 'It was not your duel.',
}
SEEN = [dict(id='ten_hops', title='Ten Hops', text='Watch two Jackalopes settle it once and for all', icon='jackalope_antler'),
        dict(id='high_noon', title='High Noon', text='Strike after the bell and before the Stranger', icon='stopped_watch')]
TESTS = {'wild_praline_duel': 1600, 'wild_praline_alone': 300, 'wild_praline_no_line': 300, 'wild_praline_partner_dies': 700, 'wild_praline_both_faint': 1600, 'wild_praline_watcher': 1700,
         'wild_praline_won': 700, 'wild_praline_early': 700, 'wild_praline_late': 800, 'wild_praline_lag': 800, 'wild_praline_declined': 600, 'wild_praline_rude': 700, 'wild_praline_bell': 800, 'wild_praline_dodge': 800,
         'wild_praline_ends': 600, 'wild_praline_settled': 1500, 'wild_praline_range': 300,
         'wild_praline_ground': 900}


def make():
    for rig in (stranger_noon(), caramel_shard()):
        rig.bake().export(ASSETS)
    # what one does with them
    write(f'{DATA}/frostbound/recipe/bone_meal_from_jackalope_antler.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [FB + 'jackalope_antler'], 'result': {'id': 'minecraft:bone_meal', 'count': 4}})
    write(f'{DATA}/frostbound/recipe/clock_from_stopped_watch.json', {'type': 'minecraft:crafting_shapeless', 'category': 'equipment', 'ingredients': [FB + 'stopped_watch', 'minecraft:redstone'], 'result': {'id': 'minecraft:clock', 'count': 1}})
