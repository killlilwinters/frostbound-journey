"""astral_observatory_peaks: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py.

The marmots sit in a row and watch the stars. The Orrery showed how everything goes round the sun, until the sun in it went out; now it takes whatever is there."""
import math

from wildkit import *

LAND = 'astral_observatory_peaks'
none, whole, gone = (0, 0, 0), (1, 1, 1), (0, 0, 0)


def still(a, bone, *keys, channel='rot'):
    """Keys for something that is to stay as it is until the end of the act."""
    last = keys[-1]
    return getattr(a, channel)(bone, *keys, *([(a.length, last[1])] if last[0] < a.length else []))


# ------------------------------------------------------------------------------------------------- stargazing marmot
FUR = ramp('#594e49', '#73665d', '#8c7e72', '#a49687', '#b9ac9b', n=8)
CAP = ramp('#38323a', '#473f45', '#5a5053', n=4)
BUFF = ramp('#a8947a', '#bfab8e', '#d3c2a5', n=5)
MOON = ramp('#ddd3bb', '#efe8d5', n=3)


def stargazing_marmot():
    r = Rig('stargazing_marmot', 64, seed=521, visible=(2, 2))
    root = r.bone('root', pivot=(0, 4, 1))

    def fur(f):
        f.material(FUR, grain=.9, fall=1.5, streak=.2)
        for y in range(f.d):
            for x in range(f.w):
                if f.rng.random() < .35 - .05 * abs(x + .5 - f.w / 2):
                    f.top[y, x] = C(mix(f.top[y, x], CAP[2], .45))

    def speckled(f):                                                                       # a few pale hairs on the back, and one may see in them what one likes
        fur(f)
        f.bottom[:] = [[f.pick(BUFF[1:]) for _ in range(f.w)] for _ in range(f.d)]
        for x, y in ((1, 2), (4, 1), (3, 4), (1, 6), (4, 6)):
            f.top[y, x] = C(mix(f.top[y, x], MOON[1], .6))
        for side in (f.left, f.right):
            for x in range(side.shape[1]):
                side[-1, x] = C(mix(side[-1, x], f.pick(BUFF), .75 if f.rng.random() < .8 else .3))
        f.stamp('bottom', 1, 1, ['.mm.', 'm..m'], dict(m=MOON[1]))                          # the moon it has on its chest: one sees it when it sits up
    root.cube((-3.5, 1, -.5), (7, 6, 6), fur)                                             # it sits on this
    body = root.bone('body', (0, 4, 3))
    body.cube((-3, 1.8, -6), (6, 5, 8), speckled)
    neck = body.bone('neck', (0, 5, -5.4))
    head = neck.bone('head', (0, 5, -5.4))

    def face(f):
        f.material(FUR[2:], grain=.7, fall=1)
        f.top[:] = [[f.pick(CAP[1:]) if y < f.d - 1 or f.rng.random() < .5 else f.pick(FUR[1:4]) for _ in range(f.w)] for y in range(f.d)]
        for a in (f.front, f.left, f.right):
            for x in range(a.shape[1]):
                a[0, x] = C(mix(a[0, x], f.pick(CAP), .7))
                a[-1, x] = C(mix(a[-1, x], f.pick(BUFF), .7))
        f.stamp('front', 0, 1, ['k...k'], dict(k='#1d191f'))
        f.stamp('front', 0, 2, ['b...b'], dict(b=BUFF[3]))
        f.bottom[:] = [[f.pick(BUFF[:3]) for _ in range(f.w)] for _ in range(f.d)]
    head.cube((-2.5, 4, -10), (5, 5, 5), face)

    def muzzle(f):
        f.material(BUFF[1:], grain=.5, fall=.6)
        f.stamp('front', 0, 0, ['.n.', '.w.'], dict(n='#2b2329', w='#e9dfc6'))
        f.stamp('top', 1, 1, ['n'], dict(n='#3a3036'))
        f.bottom[:] = C('#4a2f33')
    head.cube((-1.5, 4.4, -12), (3, 2, 2), muzzle)
    head.bone('jaw', (0, 4.6, -10)).cube((-1, 3.6, -11.7), (2, 1, 2), lambda f: f.material(BUFF[:3], grain=.4), inflate=-.02)
    for side, sx in (('r', -1), ('l', 1)):
        head.bone(f'ear_{side}', (sx * 2, 8.6, -6.5), (0, 0, sx * 14)).cube((sx * 2 - 1, 8.2, -7), (2, 2, 1), lambda f: f.material(FUR[1:5], grain=.6).stamp('front', 0, 1, ['oo'], dict(o='#8a6f68')), share='ear', mirror=sx > 0)
        head.bone(f'cheek_{side}', (sx * 2.4, 6, -7.5), (0, 0, sx * 10)).cube((sx * 2.5 - .5, 4.2, -8.8), (1, 3, 3), lambda f: f.material(BUFF[:4], grain=.7).tatter(1), share='cheek', mirror=sx > 0)

    def paw(f):
        f.material(FUR[1:5], grain=.7, fall=.5)
        for a in f.sides():
            a[-1, :] = [C(f.pick(CAP[1:])) for _ in range(a.shape[1])]
        f.bottom[:] = C(CAP[0])
    for name, x in (('arm_r', -2.1), ('arm_l', 2.1)):
        body.bone(name, (x, 3.6, -4.4)).cube((x - 1, 0, -5.4), (2, 4, 2), paw, share='arm', mirror=x > 0)
    for name, x in (('leg_hr', -2.6), ('leg_hl', 2.6)):
        root.bone(name, (x, 2, 3)).cube((x - 1.5, 0, 0), (3, 2, 5), paw, share='leg', mirror=x > 0, inflate=.04)

    def brush(f):
        f.material(FUR[1:5], grain=.8, fall=.9)
        for name in f.NAMES:
            a = getattr(f, name)
            h, w = a.shape[:2]
            for y in range(h):
                for x in range(w):
                    along = {'right': 1 - (x + .5) / w, 'left': (x + .5) / w, 'top': 1 - (y + .5) / h, 'bottom': (y + .5) / h, 'front': 0, 'back': 1}[name]
                    a[y, x] = C(mix(a[y, x], f.pick(CAP), float(np.clip((along - .3) * 1.8 + f.rng.normal(0, .12), 0, 1))))
    tail = root.bone('tail', (0, 3.5, 5), (-12, 0, 0))
    tail.cube((-1.5, 2.2, 4.6), (3, 2, 5), brush)
    tail.cube((-1, 2.6, 9.4), (2, 1, 2), lambda f: f.material(CAP, grain=.6))
    marmot_moves(r)
    return r


# sitting up: what every bone does then
UPRIGHT = {'body': (-78, 0, 0), 'neck': (78, 0, 0), 'arm_r': (58, 0, -6), 'arm_l': (58, 0, 6), 'tail': (16, 0, 0)}
LEAN = 4                                                                                   # how far they lean toward where it is
FORWARD = (0, 0, -2.6)                                                                     # and the hind feet come out in front
FIRST, FROM, TO, HIGH, LOW = .5, -48, 48, 48, 28                                           # the star: when the heads have found it, from where to where, how high at most and at least. WatchedStar.java knows them too


def marmot_moves(r):
    def upright(a, t0=0.0, t1=None, begin=True, sway=0.0):
        """Upright from t0 on; with t1 it goes down on all fours again by then."""
        for bone, turn in UPRIGHT.items():
            keys = [] if begin else [(0, none), (t0 * .55, tuple(v * 1.12 for v in turn)), (t0, turn)]
            keys += [(0, turn)] if begin else []
            if t1:
                keys += [(t1 - .35, turn), (t1, none)]
            still(a, bone, *keys)
        for leg in ('leg_hr', 'leg_hl'):
            still(a, leg, *([(0, FORWARD)] if begin else [(0, none), (t0, FORWARD)]), *([(t1 - .35, FORWARD), (t1, none)] if t1 else []), channel='pos')

    a = r.anim('misc.idle', 4.0, True)
    a.wave('body', (0, .15, 0), channel='position', cycles=2).wave('tail', (3, 5, 0))
    a.rot('head', (0, none), (.9, none), (1.0, (10, 0, 0)), (1.3, (12, 0, 0)), (1.4, (6, 0, 0)), (1.5, (12, 0, 0)), (1.6, none), (2.6, none), (2.75, (-10, 14, 0)), (3.4, (-10, 14, 0)), (3.55, none), (4.0, none))
    a.rot('ear_l', (0, none), (2.2, none), (2.3, (0, 0, 20)), (2.4, none), (4, none))

    a = r.anim('misc.sit', 1.0, 'hold_on_last_frame')
    upright(a, .75, begin=False)
    still(a, 'head', (0, none), (.3, (-14, 0, 0)), (.7, (6, 0, 0)), (.9, none), (1.0, none))
    still(a, 'root', (0, none), (.42, (0, .5, 0)), (.65, (0, -.3, 0)), (.8, none), channel='pos')

    a = r.anim('misc.wait', 4.0, True)                                                     # the others are still coming
    for bone, turn in UPRIGHT.items():
        a.rot(bone, (0, turn), (2, tuple(v * 1.015 for v in turn)), (4, turn))
    for leg in ('leg_hr', 'leg_hl'):
        a.pos(leg, (0, FORWARD), (4, FORWARD))
    a.rot('head', (0, none), (.5, none), (.75, (-4, 42, 0)), (1.6, (-4, 42, 0)), (1.9, none), (2.5, none), (2.75, (-4, -42, 0)), (3.4, (-4, -42, 0)), (3.7, none), (4.0, none))

    a = r.anim('misc.gaze', 8.5, 'hold_on_last_frame')                                     # all of them, the same star, at the same speed
    a.dense = True
    upright(a)
    path = [(FIRST + k * .25, k * .25 / 7.5) for k in range(31)]
    still(a, 'head', (0, none), (FIRST * .3, (-6, FROM * .25, 0)), (FIRST * .7, (-22, FROM * .8, 0)), *[(t, (-LOW - (HIGH - LOW) * math.sin(math.pi * u), FROM + (TO - FROM) * u, 0)) for t, u in path])
    a.rot('ear_r', (0, none), (3.1, none), (3.2, (0, 0, -18)), (3.3, none), (8.5, none))
    a.wave('body', (1.2, 0, 0), base=UPRIGHT['body'], cycles=3)
    still(a, 'root', (0, none), (FIRST, (0, 0, -LEAN)), *[(t, (0, 0, LEAN * (2 * u - 1))) for t, u in path[1:]])                                  # and they lean after it

    after = (-LOW, TO, 0)
    a = r.anim('misc.hold', 2.0, True)                                                     # one of them still looks at where it was
    for bone, turn in UPRIGHT.items():
        a.rot(bone, (0, turn), (2, turn))
    for leg in ('leg_hr', 'leg_hl'):
        a.pos(leg, (0, FORWARD), (2, FORWARD))
    a.wave('body', (1.2, 0, 0), base=UPRIGHT['body']).wave('head', (1.5, 1, 0), base=after).rot('root', (0, (0, 0, LEAN)), (2, (0, 0, LEAN)))
    a.rot('ear_l', (0, none), (1.2, none), (1.3, (0, 0, 18)), (1.42, none), (2, none))

    a = r.anim('misc.where', 2.6, 'hold_on_last_frame')                                    # it was there. It is not there
    upright(a)
    still(a, 'head', (0, after), (.2, (-LOW - 8, TO + 4, 0)), (.45, (-LOW - 8, TO + 4, 0)), (.65, (-31, 24, 0)), (.85, (-31, 37, 0)), (1.02, (-14, 30, 0)), (1.12, (-8, 34, 0)), (1.3, (0, 62, 0)), (1.6, (0, 60, 0)), (1.8, (-5, 12, 0)), (1.9, (-5, 6, 0)), (2.1, (0, -60, 0)), (2.36, (0, -58, 0)), (2.6, none))
    still(a, 'root', (0, (0, 0, LEAN)), (.45, (0, 0, LEAN + 1)), (1.1, none), (2.6, none))
    for side, sx in (('r', 1), ('l', -1)):
        still(a, f'ear_{side}', (0, none), (.2, (0, 0, 16 * sx)), (.95, (0, 0, 16 * sx)), (1.1, none))
        still(a, f'arm_{side}', (0, (58, 0, -6 * sx)), (1.3, (58, 0, -6 * sx)), (1.6, (40, 0, -24 * sx)), (2.2, (40, 0, -24 * sx)), (2.5, (58, 0, -6 * sx)))

    a = r.anim('misc.alone', 2.2, 'hold_on_last_frame')                                    # and one of them has not noticed
    upright(a)
    still(a, 'head', (0, after), (.55, (-LOW - 6, TO + 4, 0)), (.82, (-8, 66, 0)), (1.12, (-4, 64, 0)), (1.3, (-8, 14, 0)), (1.38, (-8, 8, 0)), (1.58, (-4, -66, 0)), (1.84, (-4, -64, 0)), (2.0, (-12, 0, 0)), (2.1, (4, 0, 0)), (2.2, none))
    still(a, 'root', (0, (0, 0, LEAN)), (.55, (0, 0, LEAN)), (1.0, none), (2.2, none))
    still(a, 'root', (0, none), (1.88, none), (1.98, (0, 1.6, 0)), (2.1, none), channel='pos')

    a = r.anim('misc.whistle', 1.3, 'hold_on_last_frame')
    upright(a)
    still(a, 'body', (0, UPRIGHT['body']), (.25, (-72, 0, 0)), (.38, (-86, 0, 0)), (.7, (-84, 0, 0)), (.78, (-80, 0, 0)), (.86, (-87, 0, 0)), (1.1, (-86, 0, 0)), (1.3, UPRIGHT['body']))
    still(a, 'body', (0, none), (.25, (0, -.6, 0)), (.38, (0, 1, 0)), (.75, (0, .6, 0)), (.86, (0, 1.2, 0)), (1.1, (0, 1, 0)), (1.3, none), channel='pos')
    still(a, 'head', (0, none), (.25, (12, 0, 0)), (.38, (-34, 0, 0)), (.72, (-32, 0, 0)), (.78, (-22, 0, 0)), (.86, (-38, 0, 0)), (1.1, (-36, 0, 0)), (1.3, none))
    still(a, 'jaw', (0, none), (.33, none), (.4, (34, 0, 0)), (.68, (34, 0, 0)), (.76, (6, 0, 0)), (.86, (38, 0, 0)), (1.08, (38, 0, 0)), (1.18, none))

    a = r.anim('misc.startle', .7, 'hold_on_last_frame')
    upright(a)
    still(a, 'root', (0, none), (.12, (0, 2.4, 0)), (.26, none), (.7, none), channel='pos')
    still(a, 'head', (0, none), (.1, (-16, 0, 0)), (.3, (-6, 0, 0)), (.42, (-4, 38, 0)), (.56, (-4, -38, 0)), (.7, none))
    for side, sx in (('r', 1), ('l', -1)):
        still(a, f'arm_{side}', (0, (58, 0, -6 * sx)), (.12, (20, 0, -34 * sx)), (.4, (34, 0, -20 * sx)), (.7, (30, 0, -12 * sx)))

    a = r.anim('misc.dive', .8, 'hold_on_last_frame')                                      # head first, and the feet last
    for bone, turn in UPRIGHT.items():
        still(a, bone, (0, turn), (.3, none))
    for leg in ('leg_hr', 'leg_hl'):
        still(a, leg, (0, FORWARD), (.25, none), channel='pos')
        still(a, leg, (0, none), (.3, (50, 0, 0)), (.45, (20, 0, 0)), (.55, (66, 0, 0)), (.65, (24, 0, 0)), (.8, (60, 0, 0)))
    still(a, 'root', (0, none), (.1, (-10, 0, 0)), (.34, (52, 0, 0)), (.5, (94, 0, 0)), (.8, (94, 0, 0)))
    still(a, 'root', (0, none), (.1, (0, -.6, 0)), (.28, (0, 6, -3)), (.46, (0, 1.5, -4.5)), (.6, (0, -5, -4.5)), (.8, (0, -19, -4.5)), channel='pos')
    a.scale('root', (0, whole), (.78, whole), (.8, gone))

    a = r.anim('misc.under', 1.0, True)
    a.scale('root', (0, gone), (1.0, gone))

    a = r.anim('misc.up', 2.6, 'hold_on_last_frame')                                       # one eye first. Then the other. Then all the rest
    a.scale('root', (0, gone), (.02, whole), (2.6, whole))
    upright(a, t1=2.45)
    still(a, 'root', (0, (0, -18, 0)), (.28, (0, -10.5, 0)), (.38, (0, -11.5, 0)), (1.25, (0, -11.5, 0)), (1.5, (0, -7, 0)), (1.6, (0, -7.5, 0)), (1.8, (0, -7.5, 0)), (2.1, (0, 2.5, 0)), (2.3, (0, .4, 0)), (2.45, none), channel='pos')
    still(a, 'head', (0, none), (.45, none), (.6, (0, 48, 0)), (.85, (0, 48, 0)), (.98, (0, -48, 0)), (1.25, (0, -48, 0)), (1.4, (-20, 0, 0)), (1.8, (-24, 0, 0)), (2.1, (10, 0, 0)), (2.45, none))
    for side, sx in (('r', 1), ('l', -1)):
        still(a, f'ear_{side}', (0, (0, 0, 40 * sx)), (.3, (0, 0, 40 * sx)), (.4, none), (2.6, none))


# ------------------------------------------------------------------------------------------------------- the orrery
BRASS = ramp('#54442a', '#6c5834', '#867041', '#9d8650', '#b39c66', n=9)
PATINA = ramp('#5b7468', '#71897b', '#8aa091', n=4)
RIME = ramp('#8e9ab2', '#aebaca', '#ced7e0', n=5)
ICE = ramp('#7f97aa', '#a3b8c7', '#c9d8df', n=5)
ENAMEL = ramp('#3c4a5b', '#516173', '#6b7b8b', n=5)
MIDDLE = 15                                                                                # how high the middle hangs in which nothing is


def the_orrery():
    r = Rig('the_orrery', 64, seed=523, visible=(4, 4))
    root = r.bone('root')

    def brass(rime=.3, patina=.35, marks=False):
        def paint(f):
            f.material(BRASS[1:8], grain=.45, fall=.8, streak=.3)
            for a in f.all():                                                              # green and rime come in patches with soft edges, and never as single dots
                h, w = a.shape[:2]
                green = riglib._smooth(f.rng, h, w, 3)
                for y in range(h):
                    for x in range(w):
                        much = float(np.clip((green[y, x] - (1.05 - patina)) * 2.2, 0, .5))
                        a[y, x] = C(mix(a[y, x], PATINA[1], much))
            if marks:                                                                      # degrees: every other one is engraved
                for a in (f.front, f.back):
                    if a.shape[0] == 1:
                        a[0, ::2] = [C(mix(v, BRASS[0], .4)) for v in a[0, ::2]]
            cold = riglib._smooth(f.rng, f.d, f.w, 3)
            for y in range(f.d):
                for x in range(f.w):
                    f.top[y, x] = C(mix(f.top[y, x], RIME[1 + (x + y) % 2], float(np.clip((cold[y, x] - (1 - rime)) * 2, 0, .6))))
        return paint

    def ring(bone, inner, thick, wide, long, plane, paint, leave=()):
        """Twelve pieces of brass. Every other one is a hair thicker, so that they can overlap at the joints."""
        for k in range(12):
            if k in leave:
                continue
            origin, size, turn = {'yz': ((-wide / 2, MIDDLE + inner, -long / 2), (wide, thick, long), (30 * k, 0, 0)), 'xy': ((-long / 2, MIDDLE + inner, -wide / 2), (long, thick, wide), (0, 0, 30 * k)),
                                  'xz': ((-long / 2, MIDDLE - wide / 2, -inner - thick), (long, wide, thick), (0, 30 * k, 0))}[plane]
            bone.cube(origin, size, paint, rot=turn, pivot=(0, MIDDLE, 0), inflate=.045 * (k % 2), share=f'{plane}{(k * 7) % 5 % 4}')

    # the wheel it has come down from its stand on
    wheel = root.bone('wheel', (0, MIDDLE, 0))
    ring(wheel, 13, 2, 3, 8, 'yz', brass(.22))
    for k in range(0, 12, 2):                                                              # clamps over every other joint
        wheel.cube((-2, MIDDLE + 12.6, 3), (4, 3, 2), lambda f: f.plate(BRASS[1:6], rivet=BRASS[7]), rot=(30 * k, 0, 0), pivot=(0, MIDDLE, 0), share='clamp', inflate=-.1)
    # inside it, upright: the ring with the degrees, and the axle with nothing on it
    ring_1 = root.bone('meridian', (0, MIDDLE, 0))
    ring(ring_1, 11.4, 1, 2, 7, 'xy', brass(.5, marks=True))
    for low in (False, True):
        ring_1.cube((-.5, 3.4 if low else 19.4, -.5), (1, 7, 1), brass(0), share='axle')
        ring_1.cube((-1.5, MIDDLE + (-12.6 if low else 10.8), -1.5), (3, 2, 3), lambda f: f.plate(BRASS[1:6]), share='hub', inflate=.05)
        ring_1.cube((-1, 9.8 if low else 19.2, -1), (2, 1, 2), brass(.4), share='cup')
        for k in range(4):                                                                 # claws. They held the sun
            turn = 45 + 90 * k
            reach = ring_1.bone(f'claw_{"b" if low else "t"}{k}', (0, 10.4 if low else 19.6, 0), (0, turn, 0))
            reach.cube((-.5, 10.4 if low else 16.6, -1.1), (1, 3, 1), brass(0), rot=(38 if low else -38, 0, 0), pivot=(0, 10.4 if low else 19.6, -.6), share='claw')
            reach.cube((-.5, 12.5 if low else 16.4, -3), (1, 1, 1), brass(0), share='tip', inflate=.04)

    def ice(f):
        f.material(ICE, grain=.6, fall=-.8).tatter(1)
        f.alpha(215)
    for x, long, at in ((-6.6, 4, 25.6), (-4.4, 2, 26.2), (5.4, 3, 25.8), (2.6, 2, 26.6), (7.6, 2, 24.6)):
        ring_1.cube((x - .5, at - long, -.5), (1, long, 1), ice, share=f'icicle{long}')
    # and the course of the planets, aslant, with one piece of it missing
    slant = ring_1.bone('ecliptic', (0, MIDDLE, 0), (23, 0, 0))
    ring(slant, 9.4, 1, 2, 6, 'xz', brass(.45), leave=(5,))
    for sx in (-1, 1):
        slant.cube((sx * 10.9 - 1, MIDDLE - .5, -.5), (2, 1, 1), brass(0), share='pin', inflate=-.04)

    def ball(tones, band=None):
        def paint(f):
            f.material(tones, grain=.7, fall=1.2)
            if band:
                f.rows(1, 2, band)
            for y in range(f.d):
                for x in range(f.w):
                    if f.rng.random() < .5:
                        f.top[y, x] = C(mix(f.top[y, x], f.pick(RIME), .6))
        return paint
    for k, (turn, size, paint) in enumerate(((20, 3, ball(ENAMEL, BRASS[5:])), (135, 2, ball(BRASS[3:])), (255, 2, ball(ramp('#6f5a55', '#8b7269', '#a38b7f', n=5))))):
        arm = slant.bone(f'planet_{k}', (0, MIDDLE, 0), (0, turn, 0))
        arm.cube((-.5, MIDDLE - .5, -9.7), (1, 1, 2), brass(0), share='stem')
        arm.cube((-size / 2, MIDDLE - size / 2, -7.9 - size / 2), (size, size, size), paint)
    # the hand that shows where one has to look. It has found something
    hand = root.bone('pointer', (0, 7.5, 0))
    hand.cube((-1, 6.5, -1), (2, 2, 2), lambda f: f.plate(BRASS[2:7]), inflate=.1)
    hand.cube((-.5, 7, -7), (1, 1, 11), brass(.25, .2))
    hand.cube((-1.5, 7, -6.4), (3, 1, 1), brass(.2, .2), inflate=.03)
    hand.cube((-.5, 7, -9), (1, 1, 2), lambda f: f.material(ENAMEL[:3], grain=.4), inflate=.03)
    for x, z, size in ((-1.5, 3.6, (3, 1, 1)), (-2.2, 4.4, (1, 1, 2)), (1.2, 4.4, (1, 1, 2))):       # its other end is a moon
        hand.cube((x, 7, z), size, brass(.3, .1), inflate=.05)
    orrery_moves(r)
    return r


def orrery_moves(r):
    a = r.anim('misc.idle', 12.0, True)                                                    # it goes on. Not evenly any more
    a.rot('meridian', (0, none), (3, (0, 100, 0)), (3.2, (0, 97, 0)), (6, (0, 190, 0)), (9, (0, 285, 0)), (9.15, (0, 282, 0)), (12, (0, 360, 0)))
    a.wave('ecliptic', (2.5, 0, 0), cycles=2).wave('pointer', (3, 4, 0), cycles=3)

    a = r.anim('misc.wind', 1.5, 'hold_on_last_frame')                                     # back, back, like a spring, a tooth at a time: one with every tick one hears. Then it lets go
    a.dense = True
    ticks = [(k * .05) for k in range(31)]

    def wound(t):
        tooth, on = divmod(min(t, 1.1999), .3)
        pull = min(on / .15, 1)
        return -18 * (tooth + pull * pull * (3 - 2 * pull)) + 2.5 * max(0, min((on - .15) / .15, 1)) * (t < 1.1) + 325 * max(0, t - 1.1) ** 2        # it leaves the spring as fast as misc.orbit begins
    back = [wound(t) for t in ticks]
    still(a, 'meridian', *[(t, (0, v, 0)) for t, v in zip(ticks, back)])
    still(a, 'ecliptic', (0, none), (1.1, (-14, 0, 0)), (1.3, (8, 0, 0)), (1.5, none))
    still(a, 'pointer', (0, none), (.3, (-14, 0, 0)), (.4, (-10, 0, 0)), (1.1, (-14, 0, 0)), (1.3, (6, 0, 0)), (1.5, none))
    still(a, 'root', (0, none), (.6, (0, 0, 3)), (1.1, (0, 0, 4)), (1.3, (0, 0, -2)), (1.5, none))

    start = back[-1]
    a = r.anim('misc.orbit', 3.5, 'hold_on_last_frame')                                    # faster and faster
    a.dense = True
    keys, turn = [], start
    for k in range(71):
        t = k * .05
        keys.append((t, turn))
        turn += .05 * (260 + 720 * (t / 3.5) ** 1.4)
    still(a, 'meridian', *[(t, (0, v, 0)) for t, v in keys])
    still(a, 'wheel', *[(t, (0, -(v - start) * .45, 0)) for t, v in keys])
    still(a, 'ecliptic', (0, none), (3.5, (24, 0, 0)))
    still(a, 'pointer', *[(t, (6 * math.sin(t * 9), (v - start), 0)) for t, v in keys])
    shake = [(k * .1, (0, 0, 1.5 * (k / 35) ** 2 * (-1) ** k)) for k in range(36)]
    still(a, 'root', *shake)

    last, wheel, hand = keys[-1][1] % 360, -(keys[-1][1] - start) * .45 % 360, (keys[-1][1] - start) % 360
    a = r.anim('misc.fling', 1.2, 'hold_on_last_frame')                                    # and it lets go of everything
    still(a, 'meridian', (0, (0, last, 0)), (.1, (0, last + 30, 0)), (.3, (0, last - 12, 0)), (1.2, (0, 360, 0)))
    still(a, 'wheel', (0, (0, wheel, 0)), (.12, (0, wheel - 24, 0)), (1.05, (0, 0 if wheel > 110 else -360, 0)))           # on in the same direction, slower and slower, until it stands as it stood
    still(a, 'ecliptic', (0, (24, 0, 0)), (.1, (-16, 0, 0)), (.35, (8, 0, 0)), (1.2, none))
    still(a, 'pointer', (0, (0, hand, 0)), (.15, (-18, hand + 40, 0)), (1.0, (0, 360, 0)))
    for ring in ('meridian', 'ecliptic'):
        still(a, ring, (0, whole), (.08, (1.02, 1.02, 1.02)), (.3, whole), channel='scale')
    still(a, 'root', (0, none), (.1, (0, -.4, 0)), (.2, (0, 1.4, 0)), (.36, none), channel='pos')
    still(a, 'root', (0, none), (.4, none), (.55, (0, 0, 4)), (.75, (0, 0, -3)), (1.0, none))

    a = r.anim('misc.jammed', 3.0, 'hold_on_last_frame')                                   # something is in it that does not belong there
    jerk = [(0, none), (.08, (0, 26, 9)), (.16, (0, 18, 7))]
    t = .4
    while t < 2.3:
        jerk += [(t, (0, 18, 7)), (t + .08, (0, 27, 9)), (t + .2, (0, 18, 7))]
        t += .42
    still(a, 'meridian', *jerk, (2.5, (0, 18, 7)), (2.65, (0, 60, -4)), (3.0, (0, 0, 0)))
    still(a, 'ecliptic', (0, none), (.1, (34, 0, 8)), (.25, (26, 0, 6)), (2.5, (28, 0, 6)), (2.7, (-8, 0, 0)), (3.0, none))
    still(a, 'wheel', (0, none), (.14, (0, 24, 0)), (2.5, (0, 24, 0)), (2.8, none))
    still(a, 'pointer', (0, none), (.15, (22, 50, 0)), (.4, (14, -40, 0)), (.7, (20, 26, 0)), (1.0, (18, -14, 0)), (1.3, (20, 0, 0)), (2.5, (20, 0, 0)), (2.7, (-8, 0, 0)), (3.0, none))
    still(a, 'root', (0, none), (.2, (0, 0, 13)), (.35, (0, 0, 9)), (.5, (0, 0, 11)), (2.45, (0, 0, 10)), (2.65, (0, 0, -5)), (2.85, (0, 0, 2)), (3.0, none))

    a = r.anim('attack.ram', .9, 'hold_on_last_frame')
    still(a, 'root', (0, none), (.32, (-13, 0, 0)), (.5, (16, 0, 0)), (.62, (-6, 0, 0)), (.9, none))
    still(a, 'pointer', (0, none), (.3, (-10, 0, 0)), (.5, (10, 0, 0)), (.9, none))
    still(a, 'meridian', (0, none), (.3, (0, -40, 0)), (.55, (0, 70, 0)), (.9, none))


CREATURES = {
    'stargazing_marmot': dict(
        name='Stargazing Marmot', rig=stargazing_marmot,
        voice={'ambient': ('Marmot chirps', loan('entity.rabbit.ambient', .8, .8)), 'hurt': ('Marmot hurts', loan('entity.rabbit.hurt', .7, .75)), 'death': ('Marmot dies', loan('entity.rabbit.death', .7, .75))},
        sounds={'whistle': ('Marmot whistles', loan('item.goat_horn.sound.4', .06, 2.0), loan('entity.parrot.ambient', 1, 1.9)), 'dive': ('Marmot dives into the snow', loan('block.powder_snow.place', 1, 1.1)), 'up': ('Something comes up', loan('block.powder_snow.break', .9, 1.3)),
                'out': ('A star goes out', loan('block.candle.extinguish', 1, .6), loan('block.amethyst_block.chime', .7, .5)), 'hm': ('Marmot wonders', loan('entity.rabbit.ambient', .9, .6))},
        loot=[drop('minecraft:rabbit', 1, 1), drop('minecraft:rabbit_hide', 0, 1), drop('observatory_lens_glass', 1, 1, chance=.05)],
        egg=('#8c7e72', [('#6d6058', 7), ('#a99b8b', 4)], ([
            '................', '................', '................', '......dddd......', '.....dddddd.....', '................', '......k..k......', '.......bb.......', '.......nn.......', '................',
            '......m..m......', '.......mm.......', '................', '................', '................', '................'], dict(d=CAP[1], k='#1d191f', b=BUFF[2], n='#2b2329', m=MOON[1])))),
    'the_orrery': dict(
        name='The Orrery', rig=the_orrery,
        voice={'ambient': ('The Orrery ticks', loan('block.copper_bulb.turn_off', .8, .6), loan('block.chain.step', .8, .6)), 'hurt': ('The Orrery clanks', loan('block.copper.hit', 1, .7), loan('entity.iron_golem.damage', .3, 1.5)),
               'death': ('The Orrery falls apart', loan('block.copper_grate.break', 1, .6), loan('entity.iron_golem.damage', .7, .8))},
        sounds={'wind': ('Something is wound up', loan('block.chain.place', 1, .6), loan('block.crafter.craft', .8, .6)), 'turn': ('Brass rings whir', loan('entity.breeze.whirl', .5, .7), loan('block.grindstone.use', .12, .5)),
                'fling': ('The Orrery lets go', loan('entity.breeze.shoot', .8, .7), loan('block.copper.break', .7, .6)), 'jam': ('Something is stuck in the rings', loan('block.anvil.land', .3, 1.3), loan('block.copper_grate.break', 1, .8)),
                'tick': ('The Orrery ticks', loan('block.copper_bulb.turn_on', .7, .7)), 'ram': ('The Orrery rolls', loan('block.copper.hit', .9, .6)), 'step': ('Brass rolls', loan('block.copper.step', .5, .8))},
        loot=[drop('clockwork_scrap', 0, 2), drop('minecraft:gold_nugget', 0, 3), drop('brass_planet', 1, 1, chance=.08)],
        spawns=(100, 1, 1), fear=8, tags=['frostbound:frost_legion'],
        egg=('#867041', [('#6c5834', 7), ('#9d8650', 4)], ([
            '................', '......yyyy......', '....yy....yy....', '...y........y...', '...y........y...', '..y...oooo...y..', '..y..oooooo..y..', '..yyyoooooo..y..', '..y..oooooyyyy..', '..y...oooo...y..',
            '...y........y...', '...y........y...', '....yy....yy....', '......yyyy......', '................', '................'], dict(y=BRASS[7], o='#3a3226')))),
}


def planet():
    """The biggest of the three. It has a brass band round its middle, and, if one looks very closely, a small harbor."""
    rng, img = np.random.default_rng(41), np.zeros((16, 16, 4), np.uint8)
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            far = math.hypot(dx, dy)
            if far < 4.9:
                shade = float(np.clip(.55 - (dx + dy) / 13 + rng.normal(0, .06), 0, 1))
                img[y, x] = C(mix(mix(ENAMEL[0], ENAMEL[2], min(1, shade * 2)), ENAMEL[-1], max(0, shade * 2 - 1)))
    for x, y in ((6, 5), (7, 5), (5, 6), (8, 10), (9, 9), (9, 10)):                         # land
        img[y, x] = C(PATINA[1 + (x + y) % 2])
    for k in range(-13, 14):                                                               # the band, aslant, in front
        a = math.radians(k * 7)
        x, y = 7.5 + 7.2 * math.sin(a), 7.5 + 2.2 * math.cos(a) - 2.6 * math.sin(a)
        img[int(round(y)), int(round(x))] = C(BRASS[int(np.clip(5 - 3 * math.sin(a) + rng.normal(0, .5), 1, 8))])
    img[7, 6] = C('#d8c48c')
    return Image.fromarray(img)


ITEMS = {'brass_planet': dict(name='Brass Planet', picture=planet, desc='There is a very small harbor on it')}
WORDS = {'entity.frostbound.watched_star': 'Star'}
SEEN = dict(id='lights_out', title='Lights Out', text='Watch a star go out in the company of marmots', icon='observatory_lens_glass')
TESTS = {'wild_observatory_row': 1500, 'wild_observatory_row_no_way': 300, 'wild_observatory_row_frightened': 900, 'wild_observatory_orbit_flings': 500, 'wild_observatory_orbit_behind': 400, 'wild_observatory_orbit_jammed': 400,
         'wild_observatory_orbit_cliff': 500, 'wild_observatory_orbit_dies': 300,
         'wild_observatory_row_view_gone': 900, 'wild_observatory_orbit_ground_gone': 300, 'wild_observatory_orbit_prey_gone': 300}


def make():
    write(f'{DATA}/frostbound/recipe/brass_telescope_from_planet.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['AP ', ' S ', 'S S'],
                                                                        'key': {'A': 'minecraft:amethyst_shard', 'P': FB + 'brass_planet', 'S': 'minecraft:stick'},
                                                                        'result': {'id': FB + 'brass_telescope', 'count': 1}})
