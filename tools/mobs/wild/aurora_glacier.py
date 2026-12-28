"""aurora_glacier: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py."""
from wildkit import *

LAND = 'aurora_glacier'
NONE, WHOLE = (0, 0, 0), (1, 1, 1)
HOLD = 'hold_on_last_frame'


def lay(side, f, colors, much):
    """Lets a colour lie on a face, thicker here and thinner there."""
    h, w = side.shape[:2]
    lie = riglib._smooth(f.rng, h, w, 3)
    for y in range(h):
        for x in range(w):
            t = min(1, max(0, much + lie[y, x] * .3))
            alpha = side[y, x, 3]
            side[y, x] = mix(side[y, x], f.pick(colors), t)
            side[y, x, 3] = max(alpha, int(255 * t))


# ------------------------------------------------------------------------------------------------- toboggan penguin
COAT = ramp('#303134', '#3d3e41', '#4b4b4d', '#5e5d5b', n=7)
SHIRT = ramp('#cfc8ba', '#ded8cb', '#eae5da', '#f3efe6', n=6)
APRICOT = ramp('#b98242', '#cd9a55', '#dcb274', n=4)
HORN = ramp('#7a5634', '#946b40', '#ad824f', n=4)


def toboggan_penguin():
    """Small, stout and upright. It carries its front like a waistcoat that has been paid for."""
    r = Rig('toboggan_penguin', 64, seed=907)
    root = r.bone('tilt').bone('root')                                                    # the renderer lays 'tilt' along the slope

    def foot(f):
        f.material(HORN, grain=.5, fall=.2)
        for face in ('top', 'bottom'):
            f.stamp(face, 0, 0 if face == 'bottom' else 3, ['.-.'], {})
    for side, sx in (('r', -1), ('l', 1)):
        leg = root.bone(f'leg_{side}', (sx * 2, 1.4, 0))
        leg.cube((sx * 2 - 1.5, 0, -3), (3, 1, 4), foot, share='foot', inflate=-.02)
        leg.cube((sx * 2 - 1, .9, -.8), (2, 1, 2), lambda f: f.material(HORN[:3], grain=.4), share='ankle', inflate=-.1)
    body = root.bone('body', (0, 1, 0))

    def coat(f):
        f.material(COAT[1:6], grain=.7, fall=1.0)
        for side in (f.back, f.left, f.right, f.top):                                     # short stiff feathers, tip over tip
            for y in range(side.shape[0]):
                for x in range(side.shape[1]):
                    if (x + 2 * y) % 5 == 0:
                        side[y, x] = mix(side[y, x], COAT[6], .5)
        w, h = f.w, f.h
        for y in range(h):
            open_ = 1 if y < 2 or y == h - 1 else 0
            for x in range(1 + open_, w - 1 - open_):
                f.front[y, x] = C(f.pick(SHIRT[2:5] if y < h - 2 else SHIRT[1:3]))
        for y in range(0, 2):
            for x in range(2, w - 2):
                f.front[y, x] = mix(f.pick(APRICOT[1:]), f.front[y, x], .25 + .35 * y)
        for side, near in ((f.right, -1), (f.left, 0)):                                   # the shirt goes round the corner a little
            for y in range(2, h - 1):
                side[y, near] = mix(side[y, near], SHIRT[2], .72)
        f.bottom[:] = [[f.pick(SHIRT[:2]) for _ in range(f.w)] for _ in range(f.d)]
    body.cube((-4, 1, -3.4), (8, 8, 7), coat)
    body.cube((-3.5, 8.6, -2.9), (7, 2, 6), lambda f: (coat(f), [f.front.__setitem__((y, x), mix(f.pick(APRICOT[1:]), SHIRT[3], .2)) for y in range(f.h) for x in range(2, f.w - 2)]), inflate=-.05)
    body.bone('tail', (0, 2, 3.4), (28, 0, 0)).cube((-1.5, 1.3, 3), (3, 1, 3), lambda f: f.material(COAT[:4], grain=.6), inflate=-.03)
    head = body.bone('head', (0, 10.3, -.2))

    def face(f):
        f.material(COAT[1:5], grain=.6, fall=.5)
        for side, front in ((f.right, -1), (f.left, 1)):                                  # the patch behind the ear, and an eye that is only a little darker than the coat
            w = side.shape[1]
            near = (lambda k: w - 1 - k) if front < 0 else (lambda k: k)
            for y, k, c in ((1, 3, APRICOT[2]), (2, 3, APRICOT[3]), (2, 2, APRICOT[1]), (3, 2, APRICOT[2]), (3, 3, APRICOT[1]), (3, 1, APRICOT[1])):
                side[y, near(k)] = C(c)
            side[1, near(1)] = C('#121213')
            side[0, near(1)] = mix(side[0, near(1)], '#6d6c69', .6)
        f.stamp('front', 0, 3, ['.sss.'], dict(s=APRICOT[1]))
        f.bottom[:] = [[f.pick(APRICOT[:3]) for _ in range(f.w)] for _ in range(f.d)]
    head.cube((-2.5, 10.2, -3), (5, 4, 5), face)
    head.cube((-.5, 11.6, -5.9), (1, 1, 3), lambda f: f.material(ramp('#57504a', '#6b6259', n=3), grain=.4), inflate=.04)
    bill = head.bone('bill', (0, 11.4, -3))
    bill.cube((-.5, 10.8, -5.3), (1, 1, 3), lambda f: f.material(APRICOT[:3], grain=.4), inflate=-.06)

    def flipper(f):
        f.material(COAT[1:5], grain=.6, fall=.7)
        inner = f.left if f is not None else None
        inner[:] = [[f.pick(SHIRT[1:4]) if 0 < x < f.d - 1 and y > 1 else f.pick(COAT[2:4]) for x in range(f.d)] for y in range(f.h)]
    for side, sx in (('r', -1), ('l', 1)):
        arm = body.bone(f'arm_{side}', (sx * 4, 8.6, 0), (0, 0, -sx * 7))
        arm.cube((-4.7 if sx < 0 else 3.7, 2, -1.7), (1, 7, 4), flipper, mirror=sx > 0, share='flipper')
    moves_of_the_penguin(r)
    return r


ON_BELLY = dict(body=((86, 0, 0), (0, 2.5, 5)), head=((-72, 0, 0), (0, .4, 0)), leg=((78, 0, 0), (0, 2.1, 4.6)))
ON_BACK = dict(body=((-88, 0, 0), (0, 2.7, -4.5)), head=((26, 0, 0), NONE), leg=((-74, 0, 0), (0, 4.2, -4.6)), tail=((-78, 0, 0), (0, .5, -.6)))


def lie(a, how, begin, end, **more):
    """From standing to lying (or back again) between two times, and it stays like that to the end."""
    for bone in ('body', 'head', 'leg_r', 'leg_l', 'tail'):
        if bone.split('_')[0] not in how:
            continue
        turn, move = how[bone.split('_')[0]]
        a.rot(bone, (0, NONE), (begin, NONE), (end, turn), (a.length, turn)).pos(bone, (0, NONE), (begin, NONE), (end, move), (a.length, move))
    return a


def moves_of_the_penguin(r):
    a = r.anim('misc.idle', 4.0, True)
    a.wave('body', (1.2, 0, 0)).wave('head', (-1.5, 0, 0), phase=.1).wave('arm_r', (0, 0, 2), phase=.2).wave('arm_l', (0, 0, -2), phase=.2).wave('tail', (3, 0, 0), cycles=2)

    a = r.anim('misc.wait', 3.0, True)                                                    # in line: weight on one foot, weight on the other
    a.wave('body', (0, 0, 3)).wave('head', (0, 0, -3), phase=-.03).wave('arm_r', (0, 0, 3), base=(0, 0, 3), phase=.1).wave('arm_l', (0, 0, 3), base=(0, 0, -3), phase=.1)

    a = r.anim('misc.tap', 2.0, True)                                                     # the last one. It has somewhere to be
    a.rot('body', (0, (-3, 0, 0)), (1.0, (-3, 0, 0)), (1.2, (0, -8, 9)), (1.7, (0, -8, 9)), (1.9, (-3, 0, 0)), (2, (-3, 0, 0)))
    a.rot('head', (0, NONE), (.2, (-20, 0, 0)), (.9, (-20, 0, 0)), (1.2, (0, 10, 6)), (1.7, (4, -12, 6)), (1.9, NONE), (2, NONE))
    taps = [(0, NONE)]
    for k in range(5):
        taps += [(.05 + .2 * k, NONE), (.13 + .2 * k, (-20, 0, 0)), (.2 + .2 * k, NONE)]
    a.rot('leg_r', *taps, (2, NONE)).rot('arm_r', (0, (0, 0, 14)), (2, (0, 0, 14))).rot('arm_l', (0, (0, 0, -14)), (2, (0, 0, -14)))

    a = r.anim('misc.peer', 2.2, HOLD)                                                    # over the edge. It is a long way down. Back again, and nobody has seen it swallow
    a.rot('body', (0, NONE), (.5, (24, 0, 0)), (1.0, (28, 0, 0)), (1.25, (-9, 0, 0)), (1.5, (-5, 0, 0)), (2.2, NONE))
    a.rot('head', (0, NONE), (.5, (18, 0, 0)), (.75, (18, 14, 0)), (1.0, (22, -14, 0)), (1.25, (-10, 0, 0)), (1.5, (8, 0, 0)), (2.2, NONE))
    a.pos('head', (0, NONE), (.5, (0, .3, -.7)), (1.0, (0, .3, -.7)), (1.25, NONE), (1.5, (0, -.9, 0)), (1.7, (0, .3, 0)), (2.2, NONE))
    a.rot('arm_r', (0, NONE), (.5, (30, 0, 16)), (1.0, (34, 0, 18)), (1.25, (-10, 0, 44)), (1.6, NONE), (2.2, NONE)).rot('arm_l', (0, NONE), (.5, (30, 0, -16)), (1.0, (34, 0, -18)), (1.25, (-10, 0, -44)), (1.6, NONE), (2.2, NONE))

    a = r.anim('misc.after_you', 2.8, HOLD)                                               # it turns round, in small steps, and leaves the honour to the next one
    a.rot('root', (0, NONE), (.25, (0, 60, 0)), (.5, (0, 122, 0)), (.75, (0, 180, 0)), (1.95, (0, 180, 0)), (2.2, (0, 240, 0)), (2.45, (0, 302, 0)), (2.7, (0, 360, 0)), (2.8, (0, 360, 0)))
    for leg, first in (('leg_r', 0), ('leg_l', .12)):
        steps = [(0, NONE)]
        for at in (0, .25, .5, 1.95, 2.2, 2.45):
            steps += [(at + first + .02, NONE), (at + first + .07, (0, 1.1, 0)), (at + first + .12, NONE)]
        a.pos(leg, *steps, (2.8, NONE))
    a.rot('body', (0, NONE), (.75, (-4, 0, 0)), (.95, (-8, 0, 0)), (1.25, (38, 0, 0)), (1.6, (38, 0, 0)), (1.9, NONE), (2.8, NONE))
    a.rot('head', (0, NONE), (.95, (-6, 0, 0)), (1.25, (16, 0, 0)), (1.6, (16, 0, 0)), (1.9, NONE), (2.8, NONE))
    a.rot('arm_r', (0, NONE), (.95, (0, 0, 10)), (1.25, (-30, 0, 78)), (1.65, (-30, 0, 78)), (1.95, NONE), (2.8, NONE)).rot('arm_l', (0, NONE), (.95, NONE), (1.25, (-46, 0, 20)), (1.65, (-46, 0, 20)), (1.95, NONE), (2.8, NONE))

    a = r.anim('misc.bow', 1.8, HOLD)                                                     # no, no. After you
    a.rot('body', (0, NONE), (.2, (-8, 0, 0)), (.55, (34, 0, 0)), (1.1, (34, 0, 0)), (1.5, NONE), (1.8, NONE)).rot('head', (0, NONE), (.2, (-6, 0, 0)), (.6, (14, 0, 0)), (1.1, (14, 0, 0)), (1.5, (-4, 0, 0)), (1.8, NONE))
    a.rot('arm_r', (0, NONE), (.2, (0, 0, 10)), (.55, (-44, 0, 16)), (1.1, (-44, 0, 16)), (1.5, NONE), (1.8, NONE)).rot('arm_l', (0, NONE), (.2, (0, 0, -10)), (.6, (-30, 0, -70)), (1.1, (-30, 0, -70)), (1.55, NONE), (1.8, NONE))

    a = r.anim('misc.shove', 1.2, HOLD)                                                   # that will do. With the belly, for which it has one
    a.rot('body', (0, NONE), (.4, (-15, 0, 0)), (.5, (-17, 0, 0)), (.6, (17, 0, 0)), (.8, (9, 0, 0)), (1.2, NONE)).pos('body', (0, NONE), (.4, (0, 0, .5)), (.5, (0, 0, .6)), (.6, (0, .4, -2.2)), (.8, (0, 0, -1.2)), (1.2, NONE))
    a.rot('head', (0, NONE), (.4, (10, 0, 0)), (.6, (-16, 0, 0)), (1.2, NONE))
    a.rot('arm_r', (0, NONE), (.4, (24, 0, 26)), (.6, (-14, 0, 50)), (1.2, NONE)).rot('arm_l', (0, NONE), (.4, (24, 0, -26)), (.6, (-14, 0, -50)), (1.2, NONE))
    a.rot('leg_r', (0, NONE), (.4, NONE), (.6, (20, 0, 0)), (1.0, NONE), (1.2, NONE))

    a = r.anim('misc.dust', 2.2, HOLD)                                                    # that was that. It wipes its flippers, nods, and only then has a look who else is still here
    a.rot('body', (0, NONE), (.25, (-7, 0, 0)), (1.0, (-7, 0, 0)), (1.12, (4, 0, 0)), (1.3, (-4, 0, 0)), (1.9, (-2, 0, 0)), (2.05, (7, 0, 0)), (2.2, NONE))
    a.rot('head', (0, NONE), (.25, (12, 0, 0)), (1.0, (14, 0, 0)), (1.12, (24, 0, 0)), (1.24, NONE), (1.38, (-4, 44, 0)), (1.6, (-4, 44, 0)), (1.76, (-4, -44, 0)), (1.94, (-4, -44, 0)), (2.06, (12, 0, 0)), (2.2, NONE))
    for arm, sx in (('arm_r', 1), ('arm_l', -1)):
        wipes = [(.3 + .12 * k, (-62 + 13 * sx * (-1) ** k, 0, -10 * sx)) for k in range(6)]
        a.rot(arm, (0, NONE), *wipes, (1.15, (0, 0, 16 * sx)), (1.9, (0, 0, 9 * sx)), (2.2, NONE))

    a = r.anim('misc.jolt', .6, HOLD)                                                     # somebody has bumped into it, so it bumps into somebody
    a.rot('body', (0, NONE), (.09, (-13, 0, 0)), (.24, (22, 0, 0)), (.42, (4, 0, 0)), (.6, (13, 0, 0))).rot('head', (0, NONE), (.09, (-24, 0, 0)), (.27, (20, 0, 0)), (.45, (-14, 0, 0)), (.6, (-8, 0, 0)))
    a.pos('body', (0, NONE), (.1, (0, 0, -1.4)), (.26, (0, .3, -1.8)), (.6, (0, .2, -.6)))
    a.rot('arm_r', (0, NONE), (.14, (0, 0, 84)), (.36, (-40, 0, 60)), (.6, (0, 0, 82))).rot('arm_l', (0, NONE), (.14, (0, 0, -84)), (.36, (40, 0, -60)), (.6, (0, 0, -82)))

    a = r.anim('misc.teeter', .6, True)                                                   # on its toes, and rowing with both flippers. It will not help
    a.wave('body', (8, 0, 0), base=(13, 0, 0)).wave('body', (0, .1, .3), base=(0, .2, -.6), channel='position').wave('head', (-9, 0, 0), base=(-8, 0, 0), phase=.08)
    a.wave('arm_r', (62, 0, 9), base=(0, 0, 80)).wave('arm_l', (-62, 0, -9), base=(0, 0, -80))
    a.wave('leg_r', (5, 0, 0), base=(7, 0, 0), phase=.5).wave('leg_l', (5, 0, 0), base=(7, 0, 0))

    a = r.anim('misc.flop', .8, HOLD)                                                     # hit in the back: the belly goes first, then the rest of it
    for bone in ('body', 'leg_r', 'leg_l'):
        turn, move = ON_BELLY[bone.split('_')[0]]
        early, slack = ((-10, 0, 0), (74, 0, 0)) if bone == 'body' else (NONE, tuple(v * 1.12 for v in turn))
        a.rot(bone, (0, NONE), (.1, early), (.28, (16, 0, 0) if bone == 'body' else (6, 0, 0)), (.55, turn), (.64, slack), (.76, turn), (.8, turn)).pos(bone, (0, NONE), (.26, NONE), (.55, move), (.8, move))
    a.rot('head', (0, NONE), (.1, (-22, 0, 0)), (.28, (6, 0, 0)), (.55, (-44, 0, 0)), (.66, (-80, 0, 0)), (.8, ON_BELLY['head'][0])).pos('head', (0, NONE), (.28, NONE), (.55, ON_BELLY['head'][1]), (.8, ON_BELLY['head'][1]))
    a.rot('arm_r', (0, NONE), (.14, (-30, 0, 84)), (.3, (-60, 0, 74)), (.55, (40, 0, 56)), (.8, (24, 0, 34))).rot('arm_l', (0, NONE), (.14, (-30, 0, -84)), (.3, (-60, 0, -74)), (.55, (40, 0, -56)), (.8, (24, 0, -34)))
    a.pos('root', (0, NONE), (.2, NONE), (.36, (0, 1.5, 0)), (.55, NONE), (.64, (0, .5, 0)), (.74, NONE), (.8, NONE))

    a = r.anim('misc.slide', 1.0, True)                                                   # head up. One can at least look as if this had been the plan
    for bone, (turn, move) in dict(body=ON_BELLY['body'], leg_r=ON_BELLY['leg'], leg_l=ON_BELLY['leg']).items():
        a.pos(bone, (0, move), (1, move))
    a.wave('body', (0, 0, 4), base=ON_BELLY['body'][0]).wave('head', (0, 5, 0), base=ON_BELLY['head'][0], phase=.2).pos('head', (0, (0, .4, 0)), (1, (0, .4, 0)))
    a.wave('leg_r', (5, 0, 0), base=ON_BELLY['leg'][0], cycles=2).wave('leg_l', (-5, 0, 0), base=ON_BELLY['leg'][0], cycles=2)
    a.wave('arm_r', (0, 0, 9), base=(24, 0, 34), cycles=2).wave('arm_l', (0, 0, -9), base=(24, 0, -34), cycles=2, phase=.1)

    a = r.anim('misc.rise', 1.7, HOLD)                                                    # up again: first a look round, then the front, then the dignity
    for bone in ('body', 'leg_r', 'leg_l'):
        turn, move = ON_BELLY[bone.split('_')[0]]
        part = lambda k, v: tuple(k * c for c in v)
        a.rot(bone, (0, turn), (.35, turn), (.66, part(.68, turn)), (.78, part(.76, turn)), (1.12, (4, 0, 0) if bone == 'body' else NONE), (1.24, (-8, 0, 0) if bone == 'body' else NONE), (1.4, NONE), (1.7, NONE))
        a.pos(bone, (0, move), (.35, move), (.66, part(.8, move)), (.78, part(.84, move)), (1.12, NONE), (1.7, NONE))
    head, up = ON_BELLY['head']
    a.rot('head', (0, head), (.12, (-72, 20, 0)), (.24, (-72, -20, 0)), (.36, head), (.66, (-52, 0, 0)), (.78, (-46, 0, 0)), (1.12, (10, 0, 0)), (1.3, (-6, 0, 0)), (1.45, NONE), (1.7, NONE)).pos('head', (0, up), (.7, up), (1.12, NONE), (1.7, NONE))
    a.rot('arm_r', (0, (24, 0, 34)), (.35, (64, 0, 22)), (.66, (30, 0, 26)), (.78, (44, 0, 26)), (1.1, (-14, 0, 58)), (1.4, (0, 0, 10)), (1.7, NONE)).rot('arm_l', (0, (24, 0, -34)), (.35, (64, 0, -22)), (.66, (30, 0, -26)), (.78, (44, 0, -26)), (1.1, (-14, 0, -58)), (1.4, (0, 0, -10)), (1.7, NONE))
    a.rot('root', (0, NONE), (1.26, NONE), (1.36, (0, 0, 5)), (1.46, (0, 0, -5)), (1.56, (0, 0, 3)), (1.7, NONE)).rot('tail', (0, NONE), (1.26, NONE), (1.34, (0, 20, 0)), (1.42, (0, -20, 0)), (1.5, (0, 16, 0)), (1.6, NONE), (1.7, NONE))

    a = r.anim('misc.slip', 1.3, HOLD)                                                    # one dignified step. The other foot has other ideas
    for bone in ('body', 'head', 'leg_r', 'leg_l', 'tail'):
        turn, move = ON_BACK[bone.split('_')[0]]
        first = {'body': (-6, 0, 0), 'head': (-12, 0, 0), 'leg_r': (-26, 0, 0), 'leg_l': (12, 0, 0), 'tail': NONE}[bone]
        a.rot(bone, (0, NONE), (.35, first), (.6, NONE if bone != 'leg_l' else (-8, 0, 0)), (.95, turn), (1.3, turn)).pos(bone, (0, NONE), (.6, NONE), (.95, move), (1.3, move))
    a.pos('root', (0, NONE), (.6, NONE), (.75, (0, 4, 0)), (.95, NONE), (1.05, (0, .8, 0)), (1.15, NONE), (1.3, NONE))
    a.rot('arm_r', (0, NONE), (.35, (0, 0, 14)), (.65, (-50, 0, 90)), (.95, (0, 0, 80)), (1.3, (0, 0, 66))).rot('arm_l', (0, NONE), (.35, (0, 0, -14)), (.65, (-50, 0, -90)), (.95, (0, 0, -80)), (1.3, (0, 0, -66)))

    a = r.anim('misc.slide_back', 1.6, True)                                              # on its back, and round and round, as far as it slides: that is turned by the one who draws it. There is nothing left to save
    for bone in ('body', 'head', 'leg_r', 'leg_l', 'tail'):
        turn, move = ON_BACK[bone.split('_')[0]]
        a.pos(bone, (0, move), (1.6, move))
        if bone in ('body', 'tail'):
            a.rot(bone, (0, turn), (1.6, turn))
    a.wave('head', (8, 0, 0), base=ON_BACK['head'][0], cycles=2).wave('leg_r', (26, 0, 0), base=ON_BACK['leg'][0], cycles=4, steps=6).wave('leg_l', (-26, 0, 0), base=ON_BACK['leg'][0], cycles=4, steps=6)
    a.wave('arm_r', (0, 0, 22), base=(0, 0, 66), cycles=4, steps=6).wave('arm_l', (0, 0, -22), base=(0, 0, -66), cycles=4, steps=6, phase=.15)

    a = r.anim('misc.rise_back', 3.2, HOLD)                                               # it lies there for a moment and has a look at the sky, and at what it has done. Then it needs some swing
    for bone in ('body', 'leg_r', 'leg_l', 'tail'):
        turn, move = ON_BACK[bone.split('_')[0]]
        body, far = bone == 'body', 6 if bone == 'leg_l' else 0
        part = lambda k, v: tuple(k * c for c in v)
        a.rot(bone, (0, turn), (1.5, turn), (1.72, (-94, 0, 0) if body else part(1.35, turn)), (1.95, (-66, 0, 0) if body else part(.8, turn)), (2.2, (-94, 0, 0) if body else part(1.45, turn)), (2.62, (8, 0, 0) if body else (far, 0, 0)),
              (2.78, (-6, 0, 0) if body else NONE), (2.94, NONE), (3.2, NONE))
        a.pos(bone, (0, move), (1.72, move), (1.95, part(.86, move)), (2.2, move), (2.62, NONE), (3.2, NONE))
    a.rot('head', (0, ON_BACK['head'][0]), (.2, (8, 0, 0)), (.75, (4, 0, 0)), (.95, (62, 0, 0)), (1.3, (62, 0, 0)), (1.45, (10, 0, 0)), (1.95, (40, 0, 0)), (2.2, (14, 0, 0)), (2.5, (34, 0, 0)), (2.78, (-6, 0, 0)), (3.2, NONE))
    a.rot('arm_r', (0, (0, 0, 66)), (.35, (0, 0, 30)), (.75, (0, 0, 22)), (1.5, (0, 0, 26)), (1.72, (0, 0, 60)), (1.95, (-50, 0, 34)), (2.2, (0, 0, 70)), (2.55, (-60, 0, 40)), (2.85, (0, 0, 22)), (3.2, NONE))
    a.rot('arm_l', (0, (0, 0, -66)), (.35, (0, 0, -30)), (.75, (0, 0, -22)), (1.5, (0, 0, -26)), (1.72, (0, 0, -60)), (1.95, (-50, 0, -34)), (2.2, (0, 0, -70)), (2.55, (-60, 0, -40)), (2.85, (0, 0, -22)), (3.2, NONE))
    a.rot('root', (0, NONE), (2.76, NONE), (2.86, (0, 0, 5)), (2.96, (0, 0, -4)), (3.06, (0, 0, 2)), (3.2, NONE))

    a = r.anim('misc.bowled', 3.7, HOLD)                                                  # an acquaintance comes sliding into its feet: over it goes, stiff as a skittle, and rows. The second try gets it up
    a.rot('root', (0, NONE), (.1, (5, 0, 8)), (.42, (0, 0, 86)), (.52, (0, 0, 72)), (.63, (0, 0, 84)), (2.1, (0, 0, 84)), (2.36, (0, 0, 52)), (2.56, (0, 0, 84)), (2.64, (0, 0, 80)), (2.74, (0, 0, 84)), (3.2, (0, 0, -8)), (3.34, (0, 0, 4)), (3.46, NONE), (3.7, NONE))
    a.pos('root', (0, NONE), (.12, (0, 1.6, 0)), (.42, (0, 4.1, 0)), (.52, (0, 4.7, 0)), (.63, (0, 4.1, 0)), (2.1, (0, 4.1, 0)), (2.36, (0, 3.4, 0)), (2.56, (0, 4.1, 0)), (2.74, (0, 4.1, 0)), (3.2, NONE), (3.7, NONE))
    kicks = [.8 + .17 * k for k in range(8)]
    for leg, sx in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, (0, NONE), (.12, (-24, 0, 0)), (.45, NONE), (.7, NONE), *[(t, (30 * sx * (-1) ** k, 0, 0)) for k, t in enumerate(kicks)], (2.16, NONE), (3.7, NONE))
    a.rot('head', (0, NONE), (.12, (16, 0, 0)), (.42, (0, 0, 10)), (.55, (0, 0, -24)), (1.0, (-6, 30, -22)), (1.35, (-6, 30, -22)), (1.6, (0, -12, -22)), (2.1, (0, 0, -8)), (2.36, (0, 0, -30)), (2.56, (0, 0, 6)), (2.9, (0, 0, -20)), (3.2, NONE),
          (3.3, (0, 16, 0)), (3.4, (0, -16, 0)), (3.5, (0, 10, 0)), (3.6, NONE), (3.7, NONE))
    for arm, sx in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, (0, NONE), (.12, (-50, 0, 70 * sx)), (.42, (0, 0, 50 * sx)), (.63, (0, 0, 16 * sx)), (1.0, (-30, 0, 34 * sx)), (1.35, (24, 0, 24 * sx)), (1.7, (-30, 0, 34 * sx)), (2.1, (0, 0, 10 * sx)), (2.36, (-20, 0, 64 * sx)), (2.56, (0, 0, 14 * sx)),
              (2.95, (-20, 0, 66 * sx)), (3.3, (0, 0, 20 * sx)), (3.7, NONE))

    a = r.anim('misc.compose', 2.8, HOLD)                                                 # it puts its front in order and looks somewhere else. Nothing has happened
    a.rot('head', (0, NONE), (.55, (32, 0, 0)), (.8, (27, 8, 0)), (1.05, (33, -8, 0)), (1.35, (29, 0, 0)), (1.75, (-20, 26, 0)), (2.4, (-20, 26, 0)), (2.8, NONE))
    a.rot('arm_r', (0, NONE), (.5, (-50, 0, -4)), (.75, (-34, 0, -4)), (1.0, (-52, 0, -4)), (1.3, (-30, 0, 0)), (1.65, NONE), (2.8, NONE)).rot('arm_l', (0, NONE), (.6, (-34, 0, 4)), (.85, (-52, 0, 4)), (1.1, (-34, 0, 4)), (1.5, NONE), (2.8, NONE))
    a.rot('body', (0, NONE), (.5, (5, 0, 0)), (1.35, (5, 0, 0)), (1.75, (-8, 0, 0)), (2.4, (-8, 0, 0)), (2.8, NONE))

    a = r.anim('move.spin', 1.0, True)                                                    # once round. The game turns it by the way it has made; this is for the film
    a.rot('root', (0, NONE), (1, (0, 360, 0)))


# ----------------------------------------------------------------------------------------------------------- serac
ICE = ramp('#6b828b', '#87a0a7', '#a5b9be', '#c3d1d3', '#dbe4e4', n=9)                    # old glacier ice: gray with a little green in it, never the blue of a crystal
DEEP = ramp('#3f565f', '#516a73', '#667f88', n=5)
SNOW = ramp('#d3dcdc', '#e3e9e8', '#f0f3f2', n=4)
IRON = ramp('#2d2b2a', '#3d3936', '#524c46', n=5)
HEMP = ramp('#5f5340', '#7a6b52', '#978567', n=5)
FLAG = ramp('#7b5c33', '#957242', '#ab8852', n=4)                                          # it was yellow once, so that one could see it in the snow
HEIGHTS = (14, 13, 12, 10)                                                               # of the four pieces; Serac.java has the same


def old_ice(alpha=158, layers=5):
    """A piece of glacier: every winter a layer, pressed together and tilted; broken where it is lightest."""
    def paint(f):
        f.material(ICE[2:8], grain=.8, fall=1.4, streak=.25)
        for n, side in enumerate(f.sides()):
            h, w = side.shape[:2]
            for x in range(w):
                along = (x, x, f.w - 1, f.w - 1 - x)[n]
                for y in range(h):
                    k = (y + along * .34) % layers
                    if k < 1:
                        side[y, x] = mix(side[y, x], DEEP[2], .42)
                    elif k < 2:
                        side[y, x] = mix(side[y, x], SNOW[2], .42)
        f.speckle(SNOW[:2], .05)
        f.alpha(alpha)
    return paint


def snow_on(f, much=.8, deep=2):
    lay(f.top, f, SNOW, much)
    for side in f.sides():
        lie_ = riglib._smooth(f.rng, 1, side.shape[1], 2)[0]
        for x in range(side.shape[1]):
            for y in range(min(side.shape[0], max(1, int(round(deep - .6 + lie_[x]))))):
                side[y, x] = C(f.pick(SNOW[:3]))


def shard(f):
    f.material(ICE[4:], grain=.5, fall=-1.1).alpha(208)


def cap(bone, name, at, size, turn, foot):
    """What has snowed on it since. It does not reach the edge everywhere."""
    def paint(f):
        f.material(SNOW, grain=.8, fall=.5, top=.4)
        gone = riglib._smooth(f.rng, f.d, f.w, 2)
        for y in range(f.d):
            for x in range(f.w):
                if min(x, y, f.w - 1 - x, f.d - 1 - y) == 0 and gone[y, x] > .5:
                    f.top[y, x, 3] = 0
    bone.cube(at, size, paint, rot=turn, pivot=(0, foot, 0), share=name)


def heart_piece(bone):
    """The lowest one, with the niche the guides cut for their lantern. It has burned out, and still there is something in it."""
    lamp = bone.bone('lamp', (0, 7, -3))
    lamp.cube((-2.5, 3, -5.6), (5, 1, 5), lambda f: f.material(IRON, grain=.5))
    lamp.cube((-2.5, 9, -5.6), (5, 1, 5), lambda f: f.material(IRON[1:], grain=.5))
    lamp.cube((-1, 10, -4.1), (2, 1, 2), lambda f: f.material(IRON, grain=.4))
    for k, (x, z) in enumerate(((-2.5, -5.6), (1.5, -5.6))):
        lamp.cube((x, 4, z), (1, 5, 1), lambda f: f.material(IRON[1:4], grain=.5), share='bar', inflate=-.04)
    lamp.cube((-1.5, 4, -4.4), (3, 5, 3), lambda f: f.material(DEEP[:3], grain=.4))
    flame = lamp.bone('flame', (0, 5, -4.6))
    flame.cube((-1, 5, -5.1), (2, 2, 1), lambda f: f.material(ramp('#7d9893', '#9db5ad', '#bccdc3', n=4), grain=.5, fall=-.8).glow_all())

    def niche(f):
        old_ice(178)(f)
        for y in range(3, 11):
            for x in range(4, 10):
                f.front[y, x] = 0 if not (y == 3 and x in (4, 9)) else f.front[y, x]
        for y in range(2, 12):
            for x in range(3, 11):
                if f.front[y, x, 3]:
                    f.front[y, x] = mix(f.front[y, x], DEEP[3], .34)
        snow_on(f, .75, 1)
    bone.cube((-6, 1, -.2), (12, 12, 6), lambda f: f.material(DEEP, grain=.8, fall=.6), inflate=-.1)
    bone.cube((-7, 0, -6.4), (14, 14, 14), niche)
    cap(bone, 'cap_0', (-6.4, 13.6, -5.8), (13, 1, 13), NONE, 0)
    bone.cube((-8.6, 0, -4), (3, 8, 6), lambda f: (old_ice()(f), snow_on(f, .8, 1)), rot=(0, 9, 4), pivot=(-7, 0, -1))
    bone.cube((5.4, 0, -1), (3, 5, 7), lambda f: (old_ice()(f), snow_on(f, .8, 1)), rot=(0, -8, -6), pivot=(7, 0, 2))
    bone.cube((-4, 0, 6), (7, 6, 3), lambda f: (old_ice()(f), snow_on(f, .8, 1)), rot=(-7, 5, 0), pivot=(0, 0, 7))


def piece(k, bone, y):
    """One of those on top of it, its foot at y. Used by the tower and by the loose ones, so that it is the same piece when it comes back."""
    if k == 1:                                                                            # the rope of the last party goes round this one
        bone.cube((-4.5, y + .3, -4), (9, 12, 9), lambda f: f.material(DEEP, grain=.8, fall=.6), share='core_1')
        bone.cube((-6.5, y, -6), (13, 13, 12), lambda f: (old_ice()(f), snow_on(f, .7, 1)), rot=(0, -6, 0), pivot=(0, y, 0), share='body_1')
        bone.cube((-7.2, y + 5, -6.6), (14, 1, 13), lambda f: f.material(HEMP, grain=.8), rot=(0, -6, 5), pivot=(0, y + 5, 0), share='rope_a', inflate=.12)
        bone.cube((-7.2, y + 6.6, -6.6), (14, 1, 13), lambda f: f.material(HEMP, grain=.8), rot=(2, -6, 1), pivot=(0, y + 6, 0), share='rope_b', inflate=.1)
        bone.cube((3.4, y + 1.4, -7.7), (1, 5, 1), lambda f: f.material(HEMP, grain=.8), rot=(0, -6, -7), pivot=(3, y + 6, -7), share='rope_end')
        bone.cube((-9, y + 1, -2), (4, 7, 5), lambda f: (old_ice()(f), snow_on(f, .8, 1)), rot=(4, 0, 9), pivot=(-7, y, 0), share='slab_1')
        cap(bone, 'cap_1', (-5.6, y + 12.7, -5.4), (12, 1, 11), (0, -6, 0), y)
        for n, (x, z, long) in enumerate(((-4.4, -6.6, 3), (5.6, -6.3, 2))):
            bone.cube((x - .5, y + 9 - long, z - .5), (1, long, 1), shard, share=f'drip_{long}', inflate=-.08)
    elif k == 2:                                                                          # leans out to one side, and drips
        bone.cube((-3.5, y + .3, -3.5), (8, 11, 8), lambda f: f.material(DEEP, grain=.8, fall=.6), share='core_2')
        bone.cube((-4.4, y, -5.4), (12, 12, 11), lambda f: (old_ice()(f), snow_on(f, .8, 2)), rot=(0, 8, -4), pivot=(0, y, 0), share='body_2')
        bone.cube((4.6, y + 6, -4), (5, 5, 7), lambda f: (old_ice()(f), snow_on(f, .9, 1)), rot=(0, 8, -8), pivot=(6, y + 8, 0), share='slab_2')
        cap(bone, 'cap_2', (-4.4, y + 11.7, -4.9), (10, 2, 10), (0, 8, -4), y)
        cap(bone, 'cap_2s', (5, y + 10.8, -3.6), (4, 1, 6), (0, 8, -8), y + 8)
        for n, (x, z, long) in enumerate(((8.6, -3.4, 5), (8.4, -.4, 3), (7.4, 1.8, 4), (5.6, -5.2, 3))):
            bone.cube((x - .5, y + 6.6 - long, z - .5), (1, long, 1), shard, share=f'drip_{long}', inflate=-.08)
    else:                                                                                 # the top, broken off, with the pole the flag is on
        bone.cube((-2.5, y + .3, -2.5), (5, 8, 5), lambda f: f.material(DEEP, grain=.8, fall=.6), share='core_3')
        bone.cube((-4, y, -4.4), (9, 10, 9), lambda f: (old_ice()(f), snow_on(f, .8, 1)), rot=(0, -10, 3), pivot=(0, y, 0), share='body_3')
        for n, (x, z, w, long, rx, rz) in enumerate(((-3.6, -3, 3, 7, 5, 6), (.4, .6, 4, 10, -4, -3), (1.6, -3.8, 3, 5, 7, -8), (-3.4, 1.4, 3, 5, -9, 5))):
            bone.cube((x, y + 8.6, z), (w, long, w), shard, rot=(rx, 8 * n - 9, rz), pivot=(x + w / 2, y + 8.6, z + w / 2), share=f'top_{n}')
        cap(bone, 'cap_3', (-3.6, y + 9.7, -4), (8, 1, 8), (0, -10, 3), y)
        pole = bone.bone('pole', (-1.2, y + 9, -.6), (-6, 0, 11))
        pole.cube((-1.7, y + 8.6, -1.1), (1, 15, 1), lambda f: f.material(ramp('#4d4034', '#65543f', n=4), grain=.7), share='pole')
        flag = pole.bone('flag', (-1.2, y + 22, -.1))

        def cloth(f):
            f.material(FLAG, grain=.7, fall=.4)
            for side in (f.left, f.right):
                w = side.shape[1]
                for q, x in enumerate(range(w) if side is f.left else reversed(range(w))):
                    if q > 4:
                        side[4 - (q - 5):, x] = 0
                    if q > 5:
                        side[:1, x] = 0
            f.top[:] = f.bottom[:] = f.back[:] = 0
        flag.cube((-1.7, y + 17.6, -.1), (1, 5, 8), cloth, share='flag', inflate=-.2)


def serac():
    r = Rig('serac', 128, seed=919, visible=(9, 5))
    root = r.bone('root')
    tower = root.bone('tower', (0, 0, -6.4))
    heart_piece(tower.bone('piece_0', (0, 0, 0)))
    y = HEIGHTS[0]
    for k in (1, 2, 3):
        piece(k, tower.bone(f'piece_{k}', (0, y, 0)), y)
        y += HEIGHTS[k]
    pieces = ('piece_1', 'piece_2', 'piece_3')

    a = r.anim('misc.idle', 6.0, True)                                                    # it stands there like any other. Only the flag moves
    a.wave('flag', (0, 9, 0), cycles=3, steps=8).wave('flame', (0, 0, 3), cycles=4, steps=6)

    a = r.anim('attack.nod', .8, HOLD)
    a.rot('tower', (0, NONE), (.3, (-8, 0, 0)), (.45, (24, 0, 0)), (.55, (21, 0, 0)), (.8, NONE))
    for n, b in enumerate(pieces):
        a.rot(b, (0, NONE), (.32, (-3 - n, 0, 0)), (.48, (4 + n, 0, 0)), (.8, NONE))

    # it groans, and leans back. Then for a moment nothing. Then all of it at once
    a = r.anim('attack.topple', 2.0, HOLD)
    a.rot('tower', (0, NONE), (.25, (3, 0, 1)), (.5, (-3, 0, -2)), (.8, (-5, 0, 2)), (1.2, (-10, 0, 0)), (1.5, (-11, 0, 0)), (1.65, (-4, 0, 0)), (1.8, (20, 0, 0)), (1.92, (58, 0, 0)), (2.0, (90, 0, 0)))
    for n, b in enumerate(pieces):
        a.rot(b, (0, NONE), (.3, (0, 5 + 3 * n, 0)), (.6, (-2, -5 - 3 * n, 0)), (.95, (-2, 4 + 2 * n, 0)), (1.3, (-3, 0, 0)), (1.8, (-4 - n, 0, 0)), (2.0, NONE))
    a.rot('flag', (0, NONE), (1.6, (0, 10, 0)), (1.9, (-60, 0, 0)), (2.0, (-60, 0, 0)))

    # the lowest one is left. It gets halfway up, drops back, and then it stands on its foot again
    a = r.anim('attack.heave', 1.3, HOLD)
    a.rot('tower', (0, (90, 0, 0)), (.14, (90, 0, 0)), (.42, (58, 0, 0)), (.6, (90, 0, 0)), (.68, (86, 0, 0)), (.76, (90, 0, 0)), (1.06, (-9, 0, 0)), (1.18, (4, 0, 0)), (1.3, NONE))
    for b in pieces:                                                                      # they are lying about somewhere
        a.scale(b, (0, NONE), (1.3, NONE))
    a = r.anim('misc.alone', 1.2, True)
    a.wave('tower', (0, 3, 1.4), cycles=3, steps=6)
    a = r.anim('misc.stack', .7, HOLD)                                                    # somebody has come home, and it is not a light one
    a.pos('tower', (0, NONE), (.1, (0, -.7, 0)), (.24, (0, .2, 0)), (.38, NONE), (.7, NONE)).rot('tower', (0, NONE), (.12, (-2, 0, 4)), (.3, (1, 0, -3)), (.48, (0, 0, 1.4)), (.7, NONE))
    for n, b in enumerate(pieces):
        a.rot(b, (0, NONE), (.16 + .03 * n, (0, 8, -3)), (.36 + .03 * n, (0, -4, 2)), (.54, (0, 2, 0)), (.7, NONE))
    a = r.anim('misc.struck', .9, HOLD)                                                   # one of its own, thrown back at it
    a.rot('tower', (0, NONE), (.08, (-17, 0, 6)), (.26, (9, 0, -5)), (.44, (-5, 0, 4)), (.62, (3, 0, -2)), (.9, NONE)).pos('tower', (0, NONE), (.1, (0, .8, 1.6)), (.3, (0, 0, .9)), (.9, NONE))
    for n, b in enumerate(pieces):
        a.rot(b, (0, NONE), (.12, (8, 0, -3)), (.32, (-6, 0, 3)), (.5, (3, 0, 0)), (.9, NONE))
    # Which pieces are up there, and whether the lamp burns, the game knows by itself. These are for the film, laid over the others
    for name, up in (('stand.foot', 0), ('stand.one', 1), ('stand.two', 2)):
        a = r.anim(name, 1.0, True)
        for n, b in enumerate(pieces):
            a.scale(b, (0, WHOLE if n < up else NONE), (1, WHOLE if n < up else NONE))
    r.anim('stand.asleep', 1.0, True).scale('flame', (0, NONE), (1, NONE))
    return r


def growler():
    """That is what sailors call a piece of ice too small to be seen and too large to be hit. All three in one body; which one it is, its animation says."""
    r = Rig('growler', 128, seed=919, visible=(2, 2))
    root = r.bone('root')
    for k in (1, 2, 3):
        piece(k, root.bone(f'piece_{k}', (0, 0, 0)), 0)
    for k, name in ((1, 'misc.idle'), (2, 'misc.two'), (3, 'misc.three')):
        a = r.anim(name, 1.0, True)
        for other in (1, 2, 3):
            a.scale(f'piece_{other}', (0, WHOLE if other == k else NONE), (1, WHOLE if other == k else NONE))
        a.wave(f'piece_{k}', (0, .8, .6), cycles=2, steps=6)
    a = r.anim('move.corners', 1.0, True)                                                 # home, from one corner onto the other. The game does it by the way it has made (GlacierLooks); this is for the film
    a.wave('root', (0, 13.75, 0), phase=.25)
    turn = a.tracks['root']['rotation']
    a.rot('root', *[(t, (0, v[1], 8 * np.sin(2 * np.pi * t))) for t, v in turn]).pos('root', *[(t, (0, .9 * abs(np.sin(2 * np.pi * t)), 0)) for t, _ in turn])
    return r


STEPS = 10                                                                                # half blocks; GlacierCrack.java has the same


def glacier_crack():
    """Where it will fall the ice opens, half a block at a time; every bit of it lies on the ground at its own height. When it falls teeth of ice come up on both sides."""
    r = Rig('glacier_crack', 128, seed=929, visible=(11, 3))
    root = r.bone('root')
    rng = np.random.default_rng(31)
    line, at = [], 6.0
    for _ in range(8 * STEPS + 8):
        at = min(8.5, max(3.5, at + rng.choice([-1, 0, 0, 1])))
        line.append(at)

    def torn(k):
        def paint(f):
            for z in range(8):
                n = 8 * k + z
                mid, wide = line[n], 1.0 + .9 * abs(np.sin(n * .55)) * min(1, n / 6) * min(1, (8 * STEPS - n) / 10)
                for x in range(12):
                    off = abs(x + .5 - mid)
                    if off < wide * .62:
                        f.top[z, x] = (*C(DEEP[0])[:3], 236)
                    elif off < wide + .35:
                        f.top[z, x] = (*C(DEEP[2 + (x + z) % 2])[:3], 205)
                    elif off < wide + 1.1 and (x * 7 + n * 5) % 3:
                        f.top[z, x] = (*C(SNOW[(x + n) % 3])[:3], 200)
        return paint
    for k in range(STEPS):
        bone = root.bone(f'part_{k}', (0, 0, -8 * k - 4))
        bone.bone(f'sheet_{k}', (line[8 * k] - 6, 0, -8 * k)).cube((-6, .3, -8 * k - 8), (12, 0, 8), torn(k))
        teeth = bone.bone(f'teeth_{k}', (0, 0, -8 * k - 4))
        for side, sx in enumerate((-1, 1)):
            for x, w, long in ((rng.uniform(1.8, 3.4), int(rng.integers(3, 6)), int(rng.integers(5, 10))), (rng.uniform(3.6, 5), int(rng.integers(2, 4)), int(rng.integers(3, 6)))):
                x, z = line[8 * k + 4] - 6 + sx * x, -8 * k - rng.uniform(1.5, 6.5)
                teeth.cube((x - .5, -2, z - w / 2), (1, long, w), tooth, rot=(rng.uniform(-9, 9), rng.uniform(-28, 28), sx * rng.uniform(18, 40)), pivot=(x, -1, z), share=f'tooth_{w}_{long}')

    down = (0, -12, 0)
    a = r.anim('misc.idle', 1.7, HOLD)                                                    # it runs outward from the foot of the tower
    for k in range(STEPS):
        t = .12 * k
        a.scale(f'sheet_{k}', (0, (.01, 1, .01)), (t + .001, (.01, 1, .01)), (t + .16, (.55, 1, 1)), (1.6, WHOLE), (1.7, WHOLE)).pos(f'teeth_{k}', (0, down), (1.7, down)).scale(f'teeth_{k}', (0, NONE), (1.7, NONE))
    a = r.anim('misc.burst', 3.0, HOLD)
    for k in range(STEPS):
        t = .02 * k
        a.pos(f'teeth_{k}', (0, down), (t + .001, down), (t + .12, (0, 1.2, 0)), (t + .3, NONE), (2.0, NONE), (2.8, down), (3.0, down)).scale(f'teeth_{k}', (0, WHOLE), (2.8, WHOLE), (2.85, NONE), (3.0, NONE))
        a.scale(f'sheet_{k}', (0, WHOLE), (2.0, WHOLE), (2.9, (.01, 1, 1)), (3.0, (.01, 1, .01)))
    return r


def tooth(f):
    """A splinter of the top layer, set on edge: torn above."""
    f.material(ICE[4:], grain=.6, fall=1.2).alpha(214)
    w = f.d
    for side in (f.left, f.right):
        for x in range(w):
            k = x if side is f.left else w - 1 - x
            cut = int(abs(k - (w - 1) * .4) * 1.3)
            side[:cut, x] = 0
            if cut < f.h:
                side[cut, x] = C(f.pick(SNOW[1:]))
    f.top[:] = 0
    f.front[:3] = f.back[:3] = 0


THINGS = {'growler': growler, 'glacier_crack': glacier_crack}


def the_rope():
    """What went round it. The knots still hold."""
    key, pool = 'item.frostbound.guides_rope', drop('minecraft:lead', 1, 1, chance=.08)
    pool['entries'][0]['modifier'] = [{'type': 'minecraft:set_name', 'target': 'item_name', 'name': {'translate': key}},
                                      {'type': 'minecraft:set_lore', 'mode': 'append', 'lore': [{'translate': key + '.lore', 'color': 'gray', 'italic': True}]}]
    return pool


BLANK = '................'
CREATURES = {
    'toboggan_penguin': dict(
        name='Toboggan Penguin', rig=toboggan_penguin,
        voice={'ambient': ('Toboggan Penguin clears its throat', loan('entity.goat.ambient', .35, 1.7)), 'hurt': ('Toboggan Penguin hurts', loan('entity.parrot.hurt', .7, .7)),
               'death': ('Toboggan Penguin dies', loan('entity.parrot.death', .7, .7))},
        sounds={'bow': ('Somebody insists', loan('entity.goat.ambient', .4, 1.5)), 'shove': ('Somebody is pushed', loan('entity.player.attack.knockback', .6, .8)), 'flop': ('Penguin flops', loan('entity.slime.squish_small', .7, .8)),
                'slide': ('Penguin slides', loan('entity.breeze.slide', .35, 1.4)), 'bump': ('Penguin is bowled over', loan('entity.player.attack.weak', .7, .7), loan('entity.parrot.hurt', .4, .8)),
                'waddle': ('Penguin waddles', loan('block.snow.step', .5, 1.5))},
        loot=[drop('minecraft:cod', 0, 2), drop('minecraft:feather', 0, 2)],
        egg=('#3b3c3f', [('#535352', 6), ('#2a2b2e', 5)], ([
            BLANK, BLANK, BLANK, '......kkkk......', '.....okkkko.....', '.....oohhoo.....', '......shhs......', '.....ssssss.....', '....ssssssss....', '....ssssssss....', '....ssssssss....', '....ssssssss....', '.....ssssss.....',
            BLANK, BLANK, BLANK], dict(k='#2a2b2e', o=APRICOT[2], h=HORN[1], s=SHIRT[3])))),
    'serac': dict(
        name='Serac', rig=serac,
        voice={'ambient': ('Ice settles', loan('block.glass.step', .5, .5)), 'hurt': ('Serac cracks', loan('block.glass.hit', 1, .6), loan('block.amethyst_block.hit', .5, .6)), 'death': ('Serac collapses', loan('block.glass.break', 1, .5), loan('block.trial_spawner.break', .7, .6))},
        sounds={'groan': ('A glacier groans', loan('entity.warden.dig', .35, .6)), 'crack': ('Ice cracks underfoot', loan('block.glass.break', .6, .5)), 'fall': ('Something tall comes down', loan('item.trident.riptide_1', .5, .5)),
                'crash': ('Serac shatters', loan('entity.generic.explode', .55, 1.4), loan('block.glass.break', 1, .6)), 'glide': ('Ice skids over ice', loan('entity.breeze.slide', .5, .7)),
                'knock': ('Ice is struck', loan('block.glass.hit', 1, .8)), 'burst': ('A growler bursts', loan('block.glass.break', .9, .8)), 'stack': ('Ice is stacked', loan('block.stone.place', 1, .7), loan('block.glass.place', .8, .7)),
                'grind': ('Serac grinds along', loan('block.grindstone.use', .25, .5))},
        loot=[drop('minecraft:packed_ice', 0, 2), drop('minecraft:blue_ice', 0, 1), the_rope()],
        egg=('#9fb3b8', [('#c3d1d3', 7), ('#6b828b', 6)], ([
            BLANK, '......i..i......', '.....ii.ii......', '.....iiiii......', '....wwiiiww.....', '....iidiiii.....', '...hhhhhhhhh....', '...iiidiidii....', '...wiiwwiiww....', '...iikkkkiii....', '...iikffkiii....', '...iikffkiii....',
            '...iikkkkiii....', '....iiiiiii.....', BLANK, BLANK], dict(i=ICE[5], w=SNOW[2], d=DEEP[3], h=HEMP[2], k=IRON[1], f='#c6d8d0'))),
        spawns=(45, 1, 1), fear=10),
}
ITEMS = {}
WORDS = {'entity.frostbound.growler': 'Growler', 'entity.frostbound.glacier_crack': 'Crack in the Ice', 'item.frostbound.guides_rope': "Guide's Rope", 'item.frostbound.guides_rope.lore': 'The knots are good. Nobody has undone them'}
SEEN = dict(id='after_you', title='After You', text='Watch the Toboggan Penguins be polite at the top of a slope', icon='minecraft:snow_block')
TESTS = {'wild_glacier_slide': 1500, 'wild_glacier_slide_flat': 200, 'wild_glacier_slide_no_way': 200, 'wild_glacier_slide_broken_off': 900, 'wild_glacier_serac_falls': 500, 'wild_glacier_serac_misses': 500,
         'wild_glacier_serac_curling': 700, 'wild_glacier_serac_dies': 400, 'wild_glacier_serac_no_room': 200, 'wild_glacier_serac_edge': 500,
         'wild_glacier_slide_dug_away': 900, 'wild_glacier_serac_walled': 400}


def make():
    for rig in THINGS.values():
        rig().bake().export(ASSETS)
