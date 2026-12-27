"""starlight_tinsel_canopy: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py.

Two who live under the tinsel: a squirrel that cannot leave the starlight fruit alone, and a garland nobody came to take in."""
import math

from wildkit import *

LAND = 'starlight_tinsel_canopy'


def look(lean, pitch, yaw, roll=0):
    """How a head has to be turned on a body that leans back by so many degrees, to look up or down and to the side as seen by everybody else. The game knows only one order of turning, and it is not this one."""
    def about(axis, deg):
        c, s_ = math.cos(math.radians(deg)), math.sin(math.radians(deg))
        return np.array({'x': [[1, 0, 0], [0, c, s_], [0, -s_, c]], 'y': [[c, 0, s_], [0, 1, 0], [-s_, 0, c]], 'z': [[c, s_, 0], [-s_, c, 0], [0, 0, 1]]}[axis])
    m = about('x', lean) @ about('y', yaw) @ about('x', pitch) @ about('z', roll)
    y = math.asin(max(-1, min(1, -m[2, 0])))
    return tuple(math.degrees(v) for v in (math.atan2(-m[2, 1], m[2, 2]), y, math.atan2(-m[1, 0], m[0, 0])))


LIGHT = ramp('#d9912f', '#efb74a', '#f8d979', '#fdf0bf', n=5)
HOLD = 'hold_on_last_frame'


# ------------------------------------------------------------------------------------------------------ lantern squirrel
def lantern_squirrel():
    r = Rig('lantern_squirrel', 64, seed=523, visible=(2, 2))
    fur = ramp('#6d3b24', '#8d5031', '#a9683f', '#c08455', n=6)
    dark = ramp('#4c2a1e', '#653824', '#7c472c', n=4)
    pale = ramp('#c9b196', '#e0cdb2', '#eee1cb', n=4)
    root = r.bone('root')
    body = root.bone('body', (0, 3, 3))

    def coat(f):
        f.material(fur, grain=.7, fall=1.3, streak=.3)
        f.top[:, 1:-1] = [[f.pick(dark[1:]) for _ in range(f.w - 2)] for _ in range(f.d)]     # darker along the back
        f.bottom[:] = [[f.pick(pale[:3]) for _ in range(f.w)] for _ in range(f.d)]
        for side in (f.left, f.right):
            side[-1] = [f.pick(pale[:2]) if f.rng.random() < .6 else f.pick(fur[1:4]) for _ in range(side.shape[1])]
    body.cube((-2.5, 2, -4), (5, 5, 8), coat, inflate=.07)
    body.bone('belly', (0, 2.5, -.5)).cube((-2, 1.5, -3.2), (4, 1, 6), lambda f: f.material(pale, grain=.6, fall=.3))

    def shining(f):
        """The fruit, seen through its own belly: brightest in the middle, amber where the fur begins."""
        for side in f.all():
            h, w = side.shape[:2]
            for y in range(h):
                for x in range(w):
                    off = max(abs(y - (h - 1) / 2) / max(1, h / 2), abs(x - (w - 1) / 2) / max(1, w / 2))
                    side[y, x] = C(LIGHT[int(np.clip(round(4.3 - 3.6 * off + f.rng.normal(0, .45)), 0, 4))])
        f.glow_all()
    body.bone('lit', (0, 3, -.5)).cube((-2, 1.2, -3), (4, 2, 6), shining, inflate=.12)

    for side, sx in (('r', -1), ('l', 1)):
        arm = body.bone(f'leg_f{side}', (sx * 1.7, 3.6, -3))
        arm.cube((sx * 1.7 - .5, 1, -3.6), (1, 3, 1), lambda f: f.material(fur[:4], grain=.6), mirror=sx > 0, share='arm', inflate=.12)
        arm.cube((sx * 1.7 - .5, 0, -4.4), (1, 1, 2), lambda f: f.material(dark[1:], grain=.5), mirror=sx > 0, share='paw', inflate=.06)
        leg = root.bone(f'leg_h{side}', (sx * 2.1, 3, 2.4))
        leg.cube((sx * 2.4 - 1, 1, .4), (2, 4, 4), lambda f: f.material(fur[1:5], grain=.7, fall=1.1), mirror=sx > 0, share='haunch')
        leg.cube((sx * 2.2 - .5, 0, -.8), (1, 1, 4), lambda f: f.material(dark[1:], grain=.5), mirror=sx > 0, share='foot', inflate=.06)

    head = body.bone('head', (0, 6.4, -3.4))

    def face(f):
        f.material(fur[1:], grain=.6, fall=.5)
        f.stamp('front', 0, 0, ['.....', '.....', 'k...k', '.p.p.', 'ppppp'], {'k': '#17100e', 'p': pale[2]})
        f.front[1, 0] = f.front[1, 4] = C(pale[1])                                        # a pale ring over the eye
        for side, at in ((f.right, 3), (f.left, 0)):
            side[2, at + 1 if side is f.right else at] = C('#17100e')                     # the eye goes round the corner, as with everything that is hunted
            side[1, at] = side[1, at + 1] = C(pale[1])
            side[3:, :] = [[f.pick(pale[:3]) if f.rng.random() < .55 else f.pick(fur[2:5]) for _ in range(side.shape[1])] for _ in range(2)]
        f.bottom[:] = [[f.pick(pale[:3]) for _ in range(f.w)] for _ in range(f.d)]
        f.top[:, 2] = [f.pick(dark[1:]) for _ in range(f.d)]
    head.cube((-2.5, 5, -7.4), (5, 5, 5), face)
    head.cube((-1, 5, -8.4), (2, 2, 1), lambda f: f.material(pale, grain=.5).stamp('front', 0, 0, ['nn'], {'n': '#4a2f2c'}))

    def cheek(f):                                                                         # empty, it is no more than a little more fur; pale only below, or it is a mustache
        f.material(fur[2:5], grain=.6)
        for a in (f.front, f.left, f.right):
            a[-1, :] = [f.pick(pale[:3]) if f.rng.random() < .7 else f.pick(fur[3:5]) for _ in range(a.shape[1])]

    for side, sx in (('r', -1), ('l', 1)):                                                # what does not fit into the mouth goes in here
        head.bone(f'cheek_{side}', (sx * 2, 6, -6)).cube((sx * 2 - 1, 5.1, -7), (2, 2, 3), cheek, mirror=sx > 0, share='cheek', inflate=-.36)
        ear = head.bone(f'ear_{side}', (sx * 1.7, 9.6, -4.6), (0, 0, -sx * 10))
        ear.cube((sx * 1.7 - .5, 9.6, -5.4), (1, 2, 2), lambda f: f.material(fur[1:4], grain=.5), mirror=sx > 0, share='ear')
        ear.cube((sx * 1.7 - .5, 11.4, -4.9), (1, 2, 1), lambda f: f.material(dark[:3], grain=.5), mirror=sx > 0, share='tuft', inflate=-.12)

    def plume(f):
        f.material(fur[1:], grain=.9, fall=.9, streak=.8)
        for side in (f.left, f.right, f.front, f.back):                                    # long hair, frosted at the ends
            for x in (0, side.shape[1] - 1):
                for y in range(side.shape[0]):
                    if f.rng.random() < .55:
                        side[y, x] = C(mix(side[y, x], pale[2], .45))
    tail = root.bone('tail', (0, 4.2, 4))
    tail.cube((-1.5, 3, 3.6), (3, 3, 4), plume)
    up = tail.bone('tail_up', (0, 4.5, 6.4), (6, 0, 0))
    up.cube((-2.5, 3.4, 5.2), (5, 9, 4), plume, inflate=.14)

    def through(f):
        """What gets through between the hairs."""
        for side in (f.front, f.back, f.left, f.right):
            h, w = side.shape[:2]
            for y in range(h):
                for x in range(w):
                    near = 1 - math.hypot((y - (h - 1) / 2) / (h / 2), (x - (w - 1) / 2) / (w / 2) * .7)
                    if f.rng.random() < .25 + .75 * near:
                        side[y, x] = C(LIGHT[int(np.clip(round(.4 + 3 * near + f.rng.normal(0, .5)), 0, 4))])
        f.glow_all()
    up.bone('shine', (0, 7.5, 7)).cube((-2, 4.4, 5.2), (4, 6, 4), through, inflate=.72)
    tip = up.bone('tail_tip', (0, 12, 7.4), (18, 0, 0))
    tip.cube((-2, 11.4, 5.9), (4, 4, 5), plume)

    def fruit(f):
        shining(f)
        f.top[:] = C('#5d6b34')
        f.top[0, 0] = C('#48562b')
    paws = body.bone('fruit', (0, 1.6, -5))                                               # held in both paws
    paws.cube((-1.5, -.2, -6.6), (3, 3, 3), fruit)
    paws.cube((-.5, 2.8, -5.6), (1, 1, 1), lambda f: f.flat('#4a3423'), inflate=-.15)

    # -------------------------------------------------------------------------------------------------- how it moves
    none, full = (0, 0, 0), (1, 1, 1)
    SIT = {'body': (-62, 0, 0), 'head': (56, 0, 0), 'leg_fr': (-14, -14, 0), 'leg_fl': (-14, 14, 0)}

    def dark_(a, long, fruit_=False):
        a.scale('lit', (0, none), (long, none)).scale('shine', (0, none), (long, none))
        if not fruit_:
            a.scale('fruit', (0, none), (long, none))

    def sits(a, long, *but):
        for bone, turn in SIT.items():
            if bone not in but:
                a.rot(bone, (0, turn), (long, turn))
        a.pos('body', (0, (0, .4, .6)), (long, (0, .4, .6)))

    for name, glows in (('misc.idle', False), ('misc.glow', True)):
        a = r.anim(name, 2.0, True)
        a.wave('tail', (3, 5, 0)).wave('tail_up', (4, 0, 3), phase=.15).wave('tail_tip', (7, 0, 4), phase=.3).wave('head', (1.5, 0, 0), phase=.1)
        a.rot('ear_r', (0, none), (1.2, none), (1.3, (0, 0, -16)), (1.4, none), (1.5, (0, 0, -10)), (1.6, none), (2, none))
        if glows:
            a.wave('lit', (.05, .1, .04), base=(1.05, 1.25, 1.05), cycles=2, channel='scale').scale('belly', (0, (.9, .6, .9)), (2, (.9, .6, .9))).scale('shine', (0, none), (2, none)).scale('fruit', (0, none), (2, none))
        else:
            dark_(a, 2)

    a = r.anim('misc.climb', .4, True)                                                    # up the bark. Its feet are where the trunk is
    a.rot('root', (0, (-90, 0, 0)), (.4, (-90, 0, 0))).pos('root', (0, (0, 6, -4)), (.4, (0, 6, -4)))
    for bone, phase in (('leg_fr', 0), ('leg_hl', .1), ('leg_fl', .5), ('leg_hr', .6)):
        a.wave(bone, (34, 0, 0), base=(-6, 0, 0), phase=phase)
    a.wave('body', (0, 7, 0)).wave('tail', (0, 9, 0), base=(-48, 0, 0), phase=.3).wave('tail_up', (6, 0, 0), base=(-24, 0, 0), phase=.5).rot('head', (0, (4, 0, 0)), (.4, (4, 0, 0)))
    dark_(a, .4)

    a = r.anim('misc.leap', .5, HOLD)                                                     # at full length through the air, tail last
    a.rot('root', (0, (-90, 0, 0)), (.12, (-30, 0, 0)), (.5, (-34, 0, 0))).pos('root', (0, (0, 6, -4)), (.15, (0, 2, 0)), (.5, (0, 1, 0)))
    for bone, turn in (('leg_fr', (-78, 0, 12)), ('leg_fl', (-78, 0, -12)), ('leg_hr', (72, 0, 8)), ('leg_hl', (72, 0, -8))):
        a.rot(bone, (0, none), (.18, turn), (.5, turn))
    a.rot('tail', (0, (-48, 0, 0)), (.2, (-86, 0, 0)), (.5, (-60, 0, 0))).rot('tail_up', (0, (-24, 0, 0)), (.25, (18, 0, 0)), (.5, (6, 0, 0))).rot('head', (0, (4, 0, 0)), (.5, (2, 0, 0)))
    dark_(a, .5)

    a = r.anim('misc.dangle', 1.5, HOLD)                                                  # it has got it. Now it hangs there, and looks down
    swing = [(0, (-128, 0, 0)), (.25, (-66, 0, 0)), (.55, (-106, 0, 0)), (.85, (-80, 0, 0)), (1.1, (-92, 0, 0)), (1.5, (-88, 0, 0))]
    a.rot('root', *swing).pos('root', (0, (0, -1, 0)), (1.5, (0, -1, 0)))
    for bone, sx in (('leg_fr', 1), ('leg_fl', -1)):
        a.rot(bone, (0, (-84, 0, 10 * sx)), (1.5, (-84, 0, 10 * sx)))
    a.rot('leg_hr', (0, (60, 0, 0)), (.3, (-20, 0, 0)), (.6, (50, 0, 0)), (.9, (-10, 0, 0)), (1.2, (30, 0, 0)), (1.5, (20, 0, 0)))
    a.rot('leg_hl', (0, (60, 0, 0)), (.2, (30, 0, 0)), (.45, (-24, 0, 0)), (.75, (40, 0, 0)), (1.05, (-14, 0, 0)), (1.5, (24, 0, 0)))
    a.rot('head', (0, (-6, 0, 0)), (.75, (-6, 0, 0)), (.95, (66, 0, 0)), (1.25, (66, 0, 0)), (1.36, (-12, 0, 0)), (1.5, (-12, 0, 0)))   # down, and up again at once
    a.rot('tail', (0, (-20, 0, 0)), (.4, (-84, 0, 0)), (.7, (-50, 0, 0)), (1.0, (-74, 0, 0)), (1.5, (-66, 0, 0))).rot('tail_up', (0, none), (.5, (-18, 0, 0)), (.9, (16, 0, 0)), (1.5, none))
    dark_(a, 1.5)

    a = r.anim('misc.fall', .3, True)                                                     # and it comes off, with the squirrel
    a.wave('root', (4, 0, 6), base=(-24, 0, 0))
    for bone, phase in (('leg_hr', 0), ('leg_hl', .5)):
        a.wave(bone, (44, 0, 0), phase=phase)
    a.rot('leg_fr', (0, (-60, -10, 0)), (.3, (-60, -10, 0))).rot('leg_fl', (0, (-60, 10, 0)), (.3, (-60, 10, 0))).pos('fruit', (0, (0, 2.4, -.8)), (.3, (0, 2.4, -.8))).scale('fruit', (0, full), (.3, full))
    a.wave('tail_up', (14, 0, 0), base=(26, 0, 0)).wave('tail_tip', (20, 0, 0), base=(26, 0, 0), phase=.2).rot('tail', (0, (30, 0, 0)), (.3, (30, 0, 0)))
    dark_(a, .3, True)

    a = r.anim('misc.dig', 1.8, HOLD)                                                     # where was it. Where was it. There
    a.rot('body', (0, none), (.2, (22, 0, 0)), (1.3, (22, 0, 0)), (1.5, (-30, 0, 0)), (1.8, SIT['body'])).pos('body', (0, none), (1.3, none), (1.8, (0, .4, .6)))
    a.rot('head', (0, none), (.2, (34, 0, 0)), (.5, (40, 14, 0)), (.8, (34, -14, 0)), (1.2, (44, 0, 0)), (1.5, (10, 0, 0)), (1.8, SIT['head']))
    paddle = [(.2 + .1 * k, (38 if k % 2 else -46, 0, 0)) for k in range(12)]
    a.rot('leg_fr', (0, none), *paddle, (1.5, (-40, -14, 0)), (1.8, SIT['leg_fr'])).rot('leg_fl', (0, none), *[(t + .05, (-x, 0, 0)) for t, (x, y, z) in paddle], (1.5, (-40, 14, 0)), (1.8, SIT['leg_fl']))
    a.rot('tail_up', (0, none), (.3, (-14, 0, 0)), (.5, (8, 0, 0)), (.7, (-14, 0, 0)), (.9, (8, 0, 0)), (1.1, (-14, 0, 0)), (1.3, (4, 0, 0)), (1.5, (-26, 0, 0)), (1.8, none))
    a.scale('fruit', (0, none), (1.32, none), (1.42, full), (1.8, full))
    dark_(a, 1.8, True)

    a = r.anim('misc.eat', 2.6, HOLD)                                                     # first it makes sure. Then very fast, turning it like a corn cob
    sits(a, 2.6, 'head', 'leg_fr', 'leg_fl')
    x = SIT['head'][0]
    a.rot('head', (0, (x, 0, 0)), (.18, look(62, -6, 66)), (.42, look(62, -6, 66)), (.51, look(62, -10, 0)), (.6, look(62, -6, -66)), (.84, look(62, -6, -66)), (1.0, (x + 14, 0, 0)),
          *[(1.0 + .09 * k, (x + (20 if k % 2 else 9), 0, 0)) for k in range(1, 13)], (2.25, (x + 2, 0, 0)), (2.42, (x - 16, 0, 0)), (2.6, (x, 0, 0)))    # and down it goes
    for side, sx in (('r', -1), ('l', 1)):
        a.rot(f'leg_f{side}', (0, (-14, sx * 14, 0)), (1.0, (-34, sx * 20, 0)), *[(1.0 + .18 * k, (-34 + (6 if k % 2 else -6) * sx, sx * 20, 0)) for k in range(1, 7)], (2.3, (-20, sx * 12, 0)), (2.6, (-14, sx * 14, 0)))
        a.scale(f'cheek_{side}', (0, full), (1.1, full), (1.7, (1.5, 1.3, 1.2)), (2.2, (1.9, 1.5, 1.3)), (2.35, (1.9, 1.5, 1.3)), (2.5, full), (2.6, full))
    a.rot('fruit', (0, none), (1.0, none), (2.2, (0, 0, 200)), (2.6, (0, 0, 200))).pos('fruit', (0, none), (1.0, (0, 1.6, .4)), (2.6, (0, 1.6, .4)))
    a.scale('fruit', (0, full), (1.1, full), (1.45, (.8, .8, .8)), (1.8, (.55, .55, .55)), (2.12, (.25, .25, .25)), (2.2, none), (2.6, none))
    a.scale('belly', (0, full), (2.35, full), (2.55, (1.12, 1.6, 1.05)), (2.6, (1.12, 1.5, 1.05)))
    a.wave('tail_tip', (6, 0, 0), cycles=4)
    dark_(a, 2.6, True)

    a = r.anim('misc.light', 2.4, HOLD)                                                   # hic. It looks down at itself. Paws on it. It shines past the paws
    sits(a, 2.4, 'head', 'leg_fr', 'leg_fl', 'body')
    hics = (.1, .5, .95)
    a.rot('body', (0, SIT['body']), *[k for t in hics for k in ((t, SIT['body']), (t + .08, (-72, 0, 0)), (t + .24, SIT['body']))], (2.4, SIT['body']))
    a.pos('body', (0, (0, .4, .6)), *[k for t in hics for k in ((t, (0, .4, .6)), (t + .08, (0, 1.6, .6)), (t + .24, (0, .4, .6)))], (2.4, (0, .4, .6)))
    a.scale('lit', (0, none), (.1, none), (.18, (.8, .7, .7)), (.34, (.35, .3, .3)), (.5, (.35, .3, .3)), (.58, (.95, .9, .9)), (.8, (.6, .5, .6)), (.95, (.6, .5, .6)), (1.03, (1.12, 1.5, 1.1)), (2.4, (1.05, 1.3, 1.05)))
    a.scale('belly', (0, (1.12, 1.5, 1.05)), (.95, (1.12, 1.5, 1.05)), (1.03, (.9, .6, .9)), (2.4, (.9, .6, .9)))
    a.rot('head', (0, (x, 0, 0)), (.18, (x - 22, 0, 0)), (.4, (x, 0, 0)), (.58, (x - 22, 0, 0)), (.8, (x + 6, 0, 0)), (1.03, (x - 26, 0, 0)), (1.2, (x + 42, 0, 0)), (1.55, (x + 42, 0, 0)), (1.75, (x - 6, 0, 0)), (2.4, (x - 6, 0, 0)))
    for side, sx in (('r', -1), ('l', 1)):
        a.rot(f'leg_f{side}', (0, (-14, sx * 14, 0)), (1.1, (-30, sx * 24, 0)), (1.35, (-30, sx * 24, 0)), (1.5, (36, sx * 30, 0)), (2.4, (36, sx * 30, 0)))
        a.rot(f'ear_{side}', (0, none), (1.55, none), (1.75, (0, 0, sx * -24)), (2.4, (0, 0, sx * -24)))
    a.rot('tail_up', (0, none), *[k for t in hics for k in ((t, none), (t + .12, (-20, 0, 0)), (t + .3, none))], (2.4, (-8, 0, 0)))
    a.scale('fruit', (0, none), (2.4, none)).scale('shine', (0, none), (2.4, none))

    a = r.anim('misc.hide', 2.6, HOLD)                                                    # back to the bark, stomach in. Nobody can possibly see it here
    sits(a, 2.6, 'head', 'leg_fr', 'leg_fl', 'body')
    a.rot('body', (0, SIT['body']), (.2, (-76, 0, 0)), (.9, (-76, 0, 0)), (1.2, (-74, 0, 13)), (1.8, (-74, 0, 13)), (2.0, (-78, 0, 0)), (2.6, (-78, 0, 0)))    # it leans out
    a.rot('head', (0, (x, 0, 0)), (.2, (70, 0, 0)), (.9, (70, 0, 0)), (1.2, look(74, -4, 40)), (1.8, look(74, -4, 40)), (1.95, (72, 0, 0)), (2.3, (72, 0, 0)), (2.5, (104, 0, 0)), (2.6, (104, 0, 0)))
    for side, sx in (('r', -1), ('l', 1)):
        a.rot(f'leg_f{side}', (0, (36, sx * 30, 0)), (.2, (-6, 0, -sx * 72)), (2.05, (-6, 0, -sx * 72)), (2.3, (36, sx * 30, 0)), (2.6, (36, sx * 30, 0)))
        a.rot(f'ear_{side}', (0, (0, 0, sx * -24)), (.9, (0, 0, sx * -30)), (1.2, none), (1.8, none), (2.0, (0, 0, sx * -30)), (2.6, (0, 0, sx * -30)))
    a.rot('tail_up', (0, none), (.25, (-26, 0, 0)), (2.0, (-26, 0, 0)), (2.6, none))
    a.wave('lit', (.04, .1, .04), base=(1.05, 1.3, 1.05), cycles=3, channel='scale', steps=6).scale('belly', (0, (.9, .6, .9)), (2.6, (.9, .6, .9)))
    a.scale('fruit', (0, none), (2.6, none)).scale('shine', (0, none), (2.6, none))

    a = r.anim('misc.cover', 2.4, HOLD)                                                   # there is always the tail
    sits(a, 2.4, 'head', 'leg_fr', 'leg_fl')
    a.rot('tail', (0, none), (.15, (0, -20, 0)), (.55, (0, 176, 0)), (.65, (0, 168, 0)), (.8, (0, 174, 0)), (2.4, (0, 174, 0)))
    a.pos('tail', (0, none), (.15, none), (.35, (4, 0, -1)), (.55, (0, -2.6, -5.2)), (2.4, (0, -2.6, -5.2)))
    a.rot('tail_up', (0, none), (.5, (-10, 0, 0)), (.7, (4, 0, 0)), (2.4, (2, 0, 0))).rot('tail_tip', (0, none), (.55, (20, 0, 0)), (.75, (84, 0, 0)), (.95, (68, 0, 0)), (2.4, (72, 0, 0)))
    a.rot('head', (0, (104, 0, 0)), (.3, (60, 0, 0)), (1.0, (56, 0, 0)), (1.25, (56, 0, 0)), (1.45, (74, 0, 0)), (1.9, (74, 0, 0)), (2.05, (50, 0, 0)), (2.4, (50, 0, 0)))    # looks at the tail. Looks at you
    for side, sx in (('r', -1), ('l', 1)):
        a.rot(f'leg_f{side}', (0, (36, sx * 30, 0)), (.45, (-10, -sx * 26, 0)), (.65, (-36, sx * 16, 0)), (2.4, (-36, sx * 16, 0)))
        a.rot(f'ear_{side}', (0, (0, 0, sx * -30)), (.7, none), (1.9, none), (2.05, (0, 0, sx * -26)), (2.4, (0, 0, sx * -26)))
    a.scale('shine', (0, none), (.7, none), (1.15, (1.02, 1.02, 1.02)), (1.5, (.98, .97, .98)), (1.9, (1.04, 1.04, 1.04)), (2.4, full))
    a.scale('lit', (0, (1.05, 1.3, 1.05)), (2.4, (1.05, 1.3, 1.05))).scale('belly', (0, (.9, .6, .9)), (2.4, (.9, .6, .9))).scale('fruit', (0, none), (2.4, none))

    a = r.anim('misc.hiccup', 1.8, HOLD)                                                  # and out
    a.rot('body', (0, SIT['body']), (.4, (-52, 0, 0)), (.55, (-84, 0, 0)), (.8, (-58, 0, 0)), (1.35, SIT['body']), (1.8, none)).pos('body', (0, (0, .4, .6)), (.4, (0, 0, .6)), (.52, (0, 2.6, .6)), (.7, (0, .4, .6)), (1.35, (0, .4, .6)), (1.8, none))
    a.rot('head', (0, (50, 0, 0)), (.4, (72, 0, 0)), (.55, (8, 0, 0)), (.75, (60, 0, 0)), (.9, (98, 0, 0)), (1.3, (98, 0, 0)), (1.5, (40, 0, 10)), (1.8, none))
    a.rot('tail', (0, (0, 174, 0)), (.5, (0, 170, 0)), (.75, (0, 40, 0)), (.95, (0, -8, 0)), (1.1, none), (1.8, none)).pos('tail', (0, (0, -2.6, -5.2)), (.5, (0, -2.6, -5.2)), (.68, (4, 0, -1)), (.9, none), (1.8, none))
    a.rot('tail_tip', (0, (72, 0, 0)), (.5, (72, 0, 0)), (.9, (-22, 0, 0)), (1.2, none), (1.8, none)).rot('tail_up', (0, (2, 0, 0)), (.9, (-14, 0, 0)), (1.2, none), (1.8, none))
    for side, sx in (('r', -1), ('l', 1)):
        a.rot(f'leg_f{side}', (0, (-36, sx * 16, 0)), (.55, (-70, sx * 30, -sx * 30)), (.9, (26, sx * 26, 0)), (1.3, (26, sx * 26, 0)), (1.8, none))
    a.scale('lit', (0, (1.05, 1.3, 1.05)), (.45, (1.15, 1.5, 1.1)), (.56, (.7, .5, .6)), (.66, none), (1.8, none)).scale('shine', (0, full), (.45, (1.05, 1.05, 1.05)), (.56, none), (1.8, none))
    a.scale('belly', (0, (.9, .6, .9)), (.5, (.9, .6, .9)), (.6, full), (1.8, full)).scale('fruit', (0, none), (1.8, none))
    return r


# ------------------------------------------------------------------------------------------------------ the garland
OLD_GOLD = ramp('#7d6838', '#a68c4c', '#c9b06d', n=4)


def tinsel(gold=.3, rime=.12, frayed=0):
    """The very weave of the vines in this forest, so that nobody can tell it by the pattern. Only the shine has gone out of it: some strands still have their gold, all of them have rime."""
    weave = {k: np.asarray(Image.open(f'{ASSETS}/textures/block/{k}_tinsel_vine.png').convert('RGBA')).astype(int) for k in ('silver', 'gold')}

    def paint(f):
        for side in f.all():
            h, w = side.shape[:2]
            if not h or not w:
                continue
            old = riglib._smooth(f.rng, h, w, 4) > .9 - 2 * gold
            for y in range(h):
                for x in range(w):
                    tone = weave['gold' if old[y, x] else 'silver'][y % 16, (x + (16 - w) // 2) % 16]
                    if not tone[3] or frayed and f.rng.random() < frayed * y / h:
                        continue
                    light = sum(tone[:3]) / 765
                    side[y, x] = C(mix(tone, ramp('#3f5263', '#9fb2be', '#e8f1f3', n=9)[int(np.clip(light * 8.9, 0, 8))], .26))
                    if f.rng.random() < rime:
                        side[y, x] = C('#dfeaee')
    return paint


def garland():
    r = Rig('garland', 64, seed=547, visible=(3, 6))
    ice = ramp('#3d5567', '#5f7f93', '#8cadbc', '#c4dce3', n=6)
    hollow = ramp('#0a1016', '#16222c', '#22323f', n=3)
    root = r.bone('root', pivot=(0, 42, 0))

    def core(f):
        f.material(ice[:4], grain=.8, fall=.4)

    def length(bone, y, h):
        bone.cube((-8, y, 0), (16, h, 0), tinsel(), share=f'x{h}', rot=(0, 45, 0), pivot=(0, y, 0))
        bone.cube((-8, y, 0), (16, h, 0), tinsel(), share=f'z{h}', rot=(0, -45, 0), pivot=(0, y, 0))
        bone.cube((-.5, y, -.5), (1, h, 1), core, share=f'core{h}', inflate=-.22)           # a careful eye sees that there is something in it
    cord = root.bone('cord', (0, 42, 0))                                                  # the renderer draws this part itself: up to whatever it hangs from, however far that is
    for k in range(3):
        length(cord, 42 + 16 * k, 16)
    a1 = root.bone('upper', (0, 42, 0))
    length(a1, 29, 13)
    a2 = a1.bone('lower', (0, 29, 0))
    length(a2, 17, 12)
    knot = a2.bone('knot', (0, 17, 0))

    def tied(f):
        """Where all strands are tied together. Two places where there is nothing."""
        f.material(ice[1:5], grain=.8, fall=1.2)
        f.frost(ice[4:], .4, depth=2)
        for side in (f.front, f.back):
            for x in (1, 4):
                side[2, x], side[3, x] = C(hollow[1]), C(hollow[0])
        f.bottom[:] = [[f.pick(hollow) for _ in range(f.w)] for _ in range(f.d)]
    knot.cube((-3, 12, -3), (6, 5, 6), tied)
    knot.cube((-3.5, 15.6, -3.5), (7, 1, 7), lambda f: f.material(OLD_GOLD, grain=.8), inflate=.05)
    for k in range(5):                                                                    # what hangs below it hangs like a tassel. It is not one
        arm = knot.bone(f'turn_{k}', (0, 12.6, 0), (0, 36 + 72 * k, 0))
        finger = arm.bone(f'finger_{k}', (0, 12.6, -2.4), (-5, 0, 0))
        finger.cube((-.5, 6.6, -2.9), (1, 6, 1), lambda f: f.material(ice[1:5], grain=.8, fall=.5), share='bone', inflate=.1)
        finger.cube((-2.5, 5, -2.4), (5, 8, 0), tinsel(.2, frayed=.6), share='fray')
        end = finger.bone(f'claw_{k}', (0, 6.8, -2.4), (9, 0, 0))
        end.cube((-.5, 3.4, -2.9), (1, 4, 1), lambda f: f.material(ice[2:], grain=.7, fall=-.8), share='claw', inflate=-.02)
        end.cube((-.5, -.2, -2.9), (1, 4, 1), lambda f: f.material(ice[3:], grain=.5, fall=-1), share='point', inflate=-.2)

    five = range(5)

    def hand(a, *keys):
        """How far all fingers are open: (time, upper joint, lower joint), each a little later than the one before."""
        for k in five:
            late = .012 * k
            a.rot(f'finger_{k}', *[(t + (late if 0 < t < a.length - .1 else 0), (up, 0, 0)) for t, up, _ in keys])
            a.rot(f'claw_{k}', *[(t + (late if 0 < t < a.length - .1 else 0), (low, 0, 0)) for t, _, low in keys])
    a = r.anim('misc.idle', 6.0, True)                                                    # there is no wind
    a.wave('upper', (1.6, 0, 1.2)).wave('lower', (2.2, 0, 1.6), phase=.12).wave('knot', (2.6, 9, 1.8), phase=.22)
    for k in five:
        a.rot(f'finger_{k}', (0, (0, 0, 0)), (2.4 + .12 * k, (0, 0, 0)), (2.7 + .12 * k, (-7, 0, 0)), (3.3 + .12 * k, (0, 0, 0)), (6, (0, 0, 0)))    # one after the other, as one taps on a table
    a = r.anim('attack.gather', 1.2, HOLD)                                                # it draws itself up, bristles, and opens
    shiver = [(.35 + .07 * k, (0, 13 if k % 2 else -13, 0)) for k in range(12)]
    a.rot('knot', (0, (0, 0, 0)), *shiver, (1.2, (0, 0, 0)))
    a.pos('upper', (0, (0, 0, 0)), (.3, (0, -1.5, 0)), (.8, (0, 7, 0)), (1.2, (0, 8.5, 0)))
    a.rot('upper', (0, (0, 0, 0)), (.8, (16, 0, 0)), (1.2, (20, 0, 0))).rot('lower', (0, (0, 0, 0)), (.8, (-34, 0, 0)), (1.2, (-42, 0, 0)))
    a.scale('upper', (0, (1, 1, 1)), (.8, (1.22, .92, 1.22)), (1.2, (1.3, .9, 1.3)))
    hand(a, (0, 0, 0), (.25, 8, 0), (.8, -52, 24), (1.2, -66, 34))
    a = r.anim('attack.whip', .5, HOLD)
    a.pos('upper', (0, (0, 8.5, 0)), (.1, (0, 0, 0)), (.5, (0, 0, 0))).rot('upper', (0, (20, 0, 0)), (.1, (0, 0, 0)), (.5, (0, 0, 0))).rot('lower', (0, (-42, 0, 0)), (.1, (0, 0, 0)), (.5, (0, 0, 0)))
    a.scale('upper', (0, (1.3, .9, 1.3)), (.1, (.8, 1.08, .8)), (.3, (1, 1, 1)), (.5, (1, 1, 1)))
    hand(a, (0, -66, 34), (.15, -58, 30), (.25, -22, 44), (.32, -30, 46), (.5, -28, 46))
    a = r.anim('attack.hold', 1.6, True)                                                  # closed round two ankles, swinging a little with the weight
    a.wave('upper', (1.5, 0, 0)).wave('lower', (2, 0, 1), phase=.1).wave('knot', (0, 5, 0), cycles=2)
    for k in five:
        a.wave(f'finger_{k}', (2.5, 0, 0), base=(-28, 0, 0), cycles=2, phase=.2 * k).rot(f'claw_{k}', (0, (46, 0, 0)), (1.6, (46, 0, 0)))
    a = r.anim('attack.limp', 2.4, HOLD)                                                  # it has closed on nothing and lies in the snow, and has to think about that
    a.rot('upper', (0, (0, 0, 0)), (.25, (0, 0, 30)), (1.9, (0, 0, 32)), (2.4, (0, 0, 0))).rot('lower', (0, (0, 0, 0)), (.3, (0, 0, 42)), (1.9, (0, 0, 44)), (2.4, (0, 0, 0)))
    a.rot('knot', (0, (0, 0, 0)), (.35, (0, 0, 30)), (1.0, (0, 0, 30)), (1.2, (0, 0, 22)), (1.4, (0, 0, 30)), (1.9, (0, 0, 30)), (2.4, (0, 0, 0))).pos('upper', (0, (0, 0, 0)), (.3, (0, -21, 0)), (1.9, (0, -21, 0)), (2.4, (0, 0, 0)))
    hand(a, (0, -28, 46), (.3, -40, 10), (1.0, -40, 10), (1.2, -20, 34), (1.4, -40, 10), (1.9, -36, 12), (2.4, 0, 0))
    a = r.anim('attack.lose', .8, HOLD)                                                   # struck: it opens, and goes up like a string that has been cut
    a.pos('upper', (0, (0, 0, 0)), (.1, (0, 7, 0)), (.3, (0, 2, 0)), (.5, (0, 5, 0)), (.8, (0, 0, 0))).rot('lower', (0, (0, 0, 0)), (.12, (-40, 0, 20)), (.32, (26, 0, -16)), (.55, (-12, 0, 8)), (.8, (0, 0, 0)))
    a.rot('knot', (0, (0, 0, 0)), (.14, (36, 0, 0)), (.36, (-30, 0, 0)), (.6, (12, 0, 0)), (.8, (0, 0, 0)))
    hand(a, (0, -28, 46), (.1, -74, 0), (.45, -30, 10), (.7, 0, 0), (.8, 0, 0))
    for name, *keys in (('attack.gather', (0, 0), (.3, -1.5), (.8, 7), (1.2, 8.5)), ('attack.whip', (0, 8.5), (.1, 0), (.5, 0)), ('attack.limp', (0, 0), (.3, -21), (1.9, -21), (2.4, 0)),
                        ('attack.lose', (0, 0), (.1, 7), (.3, 2), (.5, 5), (.8, 0))):
        r.anims[name].pos('cord', *[(t, (0, y, 0)) for t, y in keys])                     # so that it holds together for those who look at it without the game
    return r


CREATURES = {
    'lantern_squirrel': dict(
        name='Lantern Squirrel', rig=lantern_squirrel,
        voice={'ambient': ('Lantern Squirrel chatters', loan('entity.bat.ambient', .35, .75)), 'hurt': ('Lantern Squirrel hurts', loan('entity.rabbit.hurt', .8, 1.25)), 'death': ('Lantern Squirrel dies', loan('entity.rabbit.death', .8, 1.25))},
        sounds={'climb': ('Claws scratch on bark', loan('block.wood.hit', .4, 1.7)), 'eat': ('Lantern Squirrel nibbles', loan('entity.parrot.eat', .7, 1.4)), 'light': ('Something begins to shine', loan('block.amethyst_block.chime', 1, 1.5)),
                'hiccup': ('Lantern Squirrel hiccups', loan('entity.puffer_fish.blow_up', .5, 1.9))},
        loot=[drop('starlight_fruit', 0, 1), drop('minecraft:rabbit', 0, 1), drop('starlight_lantern_fruit', 1, 1, chance=.05)],
        egg=('#8d5031', [('#a9683f', 6), ('#6d3b24', 4)], ([
            '................', '......dd.dd.....', '......ff.ff.....', '................', '................', '......k..k......', '.......pp.......', '................', '.....ppyypp.....', '.....pyllyp.....', '.....yllLly.....',
            '.....yllLly.....', '.....pyllyp.....', '......pyyp......', '................', '................'], dict(d='#4c2a1e', f='#a9683f', k='#17100e', p='#e0cdb2', y='#efb74a', l='#f8d979', L='#fdf0bf')))),
    'garland': dict(
        name='The Garland', rig=garland,
        voice={'ambient': ('Tinsel stirs', loan('block.cherry_leaves.step', .35, .6)), 'hurt': ('The Garland frays', loan('block.chain.hit', .8, 1.7)), 'death': ('The Garland comes apart', loan('block.glass.break', .9, 1.4))},
        sounds={'gather': ('Tinsel draws itself up', loan('block.chain.step', 1, .6)), 'whip': ('Something lashes down', loan('entity.fishing_bobber.throw', 1, .5)), 'catch': ('Something closes round an ankle', loan('block.chain.place', 1, .7)),
                'lose': ('The Garland lets go', loan('block.chain.break', 1, 1.3)), 'cut': ('Tinsel is cut', loan('entity.sheep.shear', 1, .9))},
        loot=[drop('silver_tinsel_vine', 0, 2), drop('gold_tinsel_vine', 0, 1), drop('minecraft:shears', 1, 1, chance=.04)],
        egg=('#5f6d7c', [('#8b9aa8', 7), ('#334a5c', 4)], ([
            '......s.g.......', '.......s........', '......g.s.......', '.......s........', '......s.s.......', '......gggg......', '......iiii......', '......oiio......', '......OiiO......', '.....w.ww.w.....', '....w..ww..w....',
            '....w..ww..w....', '.....w....w.....', '................', '................', '................'], dict(s='#e3eaee', g='#c9b06d', i='#86a8b9', o='#16222c', O='#0a1016', w='#bfd8e0')))),
}
CREATURES['garland'].update(spawns=(45, 1, 1), fear=8)
_shears = CREATURES['garland']['loot'][-1]['entries'][0]
_shears['modifier'] = [{'type': 'minecraft:set_name', 'name': {'translate': 'item.frostbound.trimmers_shears'}, 'target': 'item_name'},
                       {'type': 'minecraft:set_lore', 'lore': [{'translate': 'item.frostbound.trimmers_shears.lore', 'color': 'gray', 'italic': True}], 'mode': 'replace_all'}]
ITEMS = {}
WORDS = {'item.frostbound.trimmers_shears': "Trimmer's Shears", 'item.frostbound.trimmers_shears.lore': 'Garlands down by Epiphany. The last one is still up.'}
SEEN = dict(id='light_meal', title='A Light Meal', text='Watch a Lantern Squirrel look for a place to hide', icon='starlight_fruit')
TESTS = {'wild_tinsel_squirrel': 1200, 'wild_tinsel_squirrel_no_way': 200, 'wild_tinsel_squirrel_hurt': 1200, 'wild_tinsel_garland': 500, 'wild_tinsel_garland_miss': 300, 'wild_tinsel_garland_no_way': 200,
         'wild_tinsel_garland_dies': 500, 'wild_tinsel_garland_cut': 500, 'wild_tinsel_garland_friend': 500, 'wild_tinsel_garland_player': 300}


def make():
    """What the strand above the garland is made of. The game draws that part itself, as long as it has to be."""
    f = riglib.Faces(16, 16, 0, np.random.default_rng(547))
    tinsel()(f)
    for y in range(16):                                                                   # the ice in the middle of it
        f.front[y, 7 + (y // 5) % 2] = C(['#5f7f93', '#6f91a4', '#8cadbc'][int(f.rng.integers(3))])
    png(Image.fromarray(f.front), 'entity', 'garland_cord')
