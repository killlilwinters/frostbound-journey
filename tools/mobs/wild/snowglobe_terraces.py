"""snowglobe_terraces: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py.

The Snow Macaque bathes with a towel on its head, and its neighbor thinks that is a very good towel. The Globebearer was the porter of the baths. He carried trunks up the stairs, and sold little snow globes to those who
went home. The one he carries now has nobody in it."""
import math

from gen_mobs import ROOT
from wildkit import *

LAND = 'snowglobe_terraces'
none, whole, gone = (0, 0, 0), (1, 1, 1), (0, 0, 0)


def act(r, name, ticks, base, tracks, loop=False, hidden=()):
    """One act: `base` is the pose it holds, {bone: (rot, pos)}; `tracks` is {bone or bone.pos or bone.scale: [(second, value), ...]}, added to nothing: absolute. Whatever is `hidden` is scaled away."""
    a = r.anim(name, ticks / 20, True if loop else 'hold_on_last_frame')
    end = ticks / 20
    for bone, (rot, pos) in base.items():
        if bone not in tracks:
            a.rot(bone, (0, rot), (end, rot))
        if bone + '.pos' not in tracks and any(pos):
            a.pos(bone, (0, pos), (end, pos))
    for key, keys in tracks.items():
        bone, _, channel = key.partition('.')
        keys = [(t, v) for t, v in keys]
        if keys[-1][0] < end:
            keys.append((end, keys[-1][1]))
        getattr(a, channel or 'rot')(bone, *keys)
    for bone in hidden:
        if bone + '.scale' not in tracks:
            a.scale(bone, (0, gone), (end, gone))
    return a


# ---------------------------------------------------------------------------------------------------- snow macaque
FUR = ramp('#80705f', '#9c8b78', '#b5a591', '#ccbfad', '#e0d7c9', n=8)
SKIN = ramp('#a9605a', '#bf756b', '#d08b7e', '#dea394', n=6)
CLOTH = ramp('#cbc4b4', '#dfdacd', '#eeebe2', '#f9f7f2', n=6)
MUSTARD = ramp('#b98f43', '#cfa757', n=3)
SNOW = ramp('#d9e3ea', '#e9f0f4', '#f8fbfc', n=5)


def snow_macaque():
    r = Rig('snow_macaque', 64, seed=907, visible=(2, 3))
    root = r.bone('root')

    def fur(f):
        f.material(FUR, grain=.9, fall=1.6, streak=.45)

    def shaggy(f):
        fur(f)
        for y, x in zip(*np.nonzero(f.rng.random(f.top.shape[:2]) < .3)):                  # what has been snowing on it for hours
            f.top[y, x] = C(mix(f.top[y, x], SNOW[3], .5))
        for side in f.sides():
            for x in range(side.shape[1]):
                if f.rng.random() < .4:
                    side[-1, x] = 0

    def leather(f):
        f.material(SKIN[:4], grain=.7, fall=.6)

    def limb(f):
        fur(f)
        for side in f.sides():                                                              # hands without gloves
            for x in range(side.shape[1]):
                side[-1, x] = f.pick(SKIN[:3])
                side[-2, x] = f.pick(SKIN[1:4]) if f.rng.random() < .6 else side[-2, x]
        f.bottom[:] = [[f.pick(SKIN[:3]) for _ in range(f.w)] for _ in range(f.d)]

    body = root.bone('body', (0, 5, 1))

    def belly(f):
        fur(f)
        for y in range(f.h):
            for x in range(1, f.w - 1):
                f.front[y, x] = C(mix(f.front[y, x], FUR[7], .5))
    body.cube((-3.5, 4, -2), (7, 8, 6), belly)
    def bib(f):
        shaggy(f)
        for y in range(f.h):
            for x in range(1 + (y > 2), f.w - 1 - (y > 2)):
                if f.front[y, x, 3]:
                    f.front[y, x] = C(mix(f.front[y, x], FUR[7], .55))
    body.cube((-4, 7.6, -2.6), (8, 5, 7), bib, inflate=.05)
    body.bone('tail', (0, 5.5, 4)).cube((-1, 4.6, 3.6), (2, 2, 2), fur)
    head = body.bone('head', (0, 12, .5))
    head.cube((-3, 12, -2.4), (6, 6, 5), fur)

    def ruff(f):
        fur(f)
        for side in f.sides():
            h, w = side.shape[:2]
            for x in range(w):
                side[0, x] = C(mix(side[0, x], FUR[7], .5))
            side[0, 0] = side[0, -1] = side[-1, 0] = side[-1, -1] = 0
        f.top[:, 0] = f.top[:, -1] = f.bottom[:, 0] = f.bottom[:, -1] = 0
    head.cube((-4, 11.6, -1.7), (8, 7, 3), ruff)

    def face(f):
        f.material(SKIN[1:5], grain=.5, fall=-.5)
        for x in range(4):
            f.front[0, x] = C(mix(f.front[0, x], FUR[4], .55))
        for x in (0, 3):                                                                    # it has been in there before: warm cheeks
            f.front[3, x] = C(mix(f.front[3, x], '#c4625c', .5))
    head.cube((-2, 12.6, -3.2), (4, 5, 1), face)

    def chin(f):
        f.material(FUR[4:], grain=.6, fall=.6, streak=.4)
        for a in f.sides():
            a[-1, ::2] = 0
    head.cube((-3, 10.8, -2.9), (6, 2, 2), chin)

    def muzzle(f):
        f.material(SKIN[2:], grain=.4, fall=.3)
        f.front[0, 1] = C(SKIN[0])
    head.cube((-1.5, 12.4, -4.2), (3, 2, 1), muzzle)
    for side, sx in (('r', -1), ('l', 1)):
        eye = head.bone(f'eye_{side}', (sx * 1.2, 15.4, -3.2))
        eye.cube((sx * 1.2 - .5, 14.9, -3.4), (1, 1, 1), lambda f: f.flat('#2c2222'), share='eye')
        head.cube((sx * 4 - .5, 14, -1), (1, 2, 1), leather, share='ear')

    def towel(f):
        """Folded four times. The good one, with the stripe."""
        f.material(CLOTH[1:], grain=.5, fall=.8)
        for side in f.sides():
            for x in range(side.shape[1]):
                if side.shape[0] > 1:
                    side[1, x] = C(mix(side[1, x], CLOTH[0], .8))
        for y in range(f.d):
            f.top[y, 1] = f.pick(MUSTARD)
        f.front[0, 1] = f.front[1, 1] = f.back[0, -2] = f.back[1, -2] = C(MUSTARD[1])
    head.bone('towel', (0, 18.4, 0)).cube((-3, 17.95, -2.6), (6, 2, 5), towel, share='towel')

    def cap(f):
        f.material(SNOW, grain=.6, fall=.8)
        for side in f.sides():
            for x in range(side.shape[1]):
                if f.rng.random() < .4:
                    side[-1, x] = 0
    head.bone('snow', (0, 18.4, 0)).cube((-2.5, 17.7, -3.4), (5, 3, 5), cap)
    for side, sx in (('r', -1), ('l', 1)):
        arm = body.bone(f'arm_{side}', (sx * 4.2, 11, .8))
        arm.cube((sx * 5.2 - 1.5, 2.6, -.7), (3, 9, 3), limb, share='arm', mirror=sx > 0)
        leg = root.bone(f'leg_{side}', (sx * 2, 5, 1.4))
        leg.cube((sx * 2 - 1.5, 0, -.2), (3, 5, 3), limb, share='leg', mirror=sx > 0, inflate=.04)
        leg.cube((sx * 2 - 1.5, 0, -2.2), (3, 1, 2), leather, share='foot', mirror=sx > 0)
    hand = r.by_name['arm_r'].bone('hand', (-5.2, 3, .8))
    hand.bone('towel_hand', (-5.2, 2, .8)).cube((-8.2, .6, -1.7), (6, 2, 5), towel, share='towel')
    r.by_name['arm_l'].bone('towel_left', (5.2, 2, .8)).cube((2.2, .6, -1.7), (6, 2, 5), towel, share='towel')
    hand.bone('ball', (-5.2, 2, .8)).cube((-6.7, .4, -.7), (3, 3, 3), lambda f: f.material(SNOW, grain=.6))
    macaque_moves(r)
    return r


def macaque_moves(r):
    extra = ('snow', 'towel_hand', 'towel_left', 'ball')
    a = r.anim('misc.no_towel', 1, True)                                                    # for films, on top of another: in the game SnowglobeLooks takes the towel off the head of whoever has none
    a.scale('towel', (0, gone), (1, gone))
    shut = (1, .28, 1)
    a = r.anim('misc.idle', 4, True)
    a.wave('body', (1.2, 0, 0), base=(9, 0, 0)).wave('head', (1.4, 0, 1.2), base=(-9, 0, 0), phase=.3).wave('arm_r', (2, 0, 1), base=(-12, 0, 3), phase=.2).wave('arm_l', (2, 0, -1), base=(-12, 0, -3), phase=.5)
    a.wave('tail', (0, 9, 0), cycles=2)
    for eye in ('eye_r', 'eye_l'):
        a.scale(eye, (0, whole), (2.9, whole), (2.97, shut), (3.05, shut), (3.12, whole), (4, whole))
    for bone in extra:
        a.scale(bone, (0, gone), (4, gone))

    # how it sits in the water: its back to the rim, on a ledge that only it knows, both arms on the stone behind it
    rest_r, rest_l = (114, -44, 0), (114, 44, 0)
    SIT = {'root': (none, (0, 3.4, 0)), 'body': ((-6, 0, 0), none), 'head': ((4, 0, 0), none), 'arm_r': (rest_r, none), 'arm_l': (rest_l, none), 'leg_r': ((-78, 6, 0), none), 'leg_l': ((-78, -6, 0), none)}
    STAND = {'body': ((9, 0, 0), none), 'head': ((-9, 0, 0), none), 'arm_r': ((-12, 0, 3), none), 'arm_l': ((-12, 0, -3), none), 'leg_r': (none, none), 'leg_l': (none, none)}
    closed = {'eye_r.scale': [(0, shut)], 'eye_l.scale': [(0, shut)]}

    def eyes(*keys):
        return {f'eye_{s}.scale': [(t, v) for t, v in keys] for s in 'rl'}

    # it takes out its towel, shakes it, folds it, and puts it where it belongs
    act(r, 'bath.towel', 36, STAND, {
        'arm_r': [(0, (-12, 0, 3)), (.3, (46, 22, 0)), (.55, (46, 22, 0)), (.8, (-80, -10, 0)), (.95, (-104, -10, 0)), (1.1, (-76, -10, 0)), (1.25, (-168, -14, -18)), (1.5, (-172, -14, -20)), (1.8, (-12, 0, 3))],
        'arm_l': [(0, (-12, 0, -3)), (.6, (-12, 0, -3)), (.8, (-72, 16, 0)), (1.1, (-76, 18, 0)), (1.3, (-20, 0, -3))],
        'body': [(0, (9, 0, 0)), (.3, (12, -14, 0)), (.55, (12, -14, 0)), (.85, (4, 0, 0)), (1.8, (9, 0, 0))],
        'head': [(0, (-9, 0, 0)), (.35, (-4, 26, 0)), (.55, (-4, 26, 0)), (.9, (12, 0, 0)), (1.2, (12, 0, 0)), (1.35, (-3, 0, 0)), (1.8, (-9, 0, 0))],
        'towel_hand': [(0, none), (1.12, none), (1.36, (-7.5, -16, -17.7))], 'towel_hand.pos': [(0, none), (1.16, none), (1.38, (7.2, 3, 1.1))],      # it slides from the palm onto the head
        'towel_hand.scale': [(0, gone), (.5, gone), (.56, whole), (1.4, whole), (1.44, gone)], 'towel.scale': [(0, gone), (1.38, gone), (1.42, whole)]}, hidden=extra)
    # one toe first. Then a look at the water, as if it could have said so
    act(r, 'bath.dip', 46, STAND, {
        'leg_r': [(0, none), (.35, (-34, 0, 0)), (.6, (-42, 0, 0)), (.75, (-42, 0, 0)), (.9, (-74, 0, 0)), (1.0, (-60, 0, 8)), (1.1, (-74, 0, -8)), (1.2, (-60, 0, 8)), (1.3, (-70, 0, 0)), (1.6, none)],
        'body': [(0, (9, 0, 0)), (.35, (2, 0, -5)), (.75, (12, 0, -5)), (.9, (-9, 0, -4)), (1.3, (-7, 0, -4)), (1.6, (9, 0, 0)), (1.8, (2, 0, 0)), (2.0, (-4, 0, 0)), (2.3, (4, 0, 0))],
        'head': [(0, (-9, 0, 0)), (.35, (20, 0, 0)), (.75, (22, 0, 0)), (.9, (-14, 0, 0)), (1.3, (-10, 0, 0)), (1.55, (18, 0, 12)), (1.9, (18, 0, 12)), (2.1, (-6, 0, 0))],
        'arm_r': [(0, (-12, 0, 3)), (.35, (-8, 0, 26)), (.9, (-30, 0, 62)), (1.3, (-24, 0, 52)), (1.7, (-12, 0, 6))], 'arm_l': [(0, (-12, 0, -3)), (.35, (-8, 0, -26)), (.92, (-30, 0, -66)), (1.3, (-24, 0, -56)), (1.7, (-12, 0, -6))],
        **eyes((0, whole), (.85, whole), (.92, shut), (1.25, shut), (1.35, whole), (2.05, whole), (2.15, shut))}, hidden=extra)
    # down on its behind, and in. The server moves it from the rim to the water meanwhile
    act(r, 'bath.enter', 36, SIT, {
        'root.pos': [(0, none), (.35, (0, -3.5, 0)), (.6, (0, -3.5, 0)), (1.05, (0, 1.4, 0)), (1.3, (0, 4.4, 0)), (1.8, (0, 3.4, 0))],
        'body': [(0, (4, 0, 0)), (.35, (-8, 0, 0)), (.7, (12, 0, 0)), (1.05, (6, 0, 0)), (1.4, (-9, 0, 0)), (1.8, (-6, 0, 0))],
        'head': [(0, (-6, 0, 0)), (.5, (8, 0, 0)), (1.0, (-16, 0, 0)), (1.35, (-12, 0, 0)), (1.8, (4, 0, 0))],
        'leg_r': [(0, none), (.35, (-84, 6, 0)), (1.0, (-60, 6, 0)), (1.8, (-78, 6, 0))], 'leg_l': [(0, none), (.4, (-84, -6, 0)), (1.0, (-60, -6, 0)), (1.8, (-78, -6, 0))],
        'arm_r': [(0, (-12, 0, 3)), (.4, (44, 0, 14)), (.75, (60, -10, 18)), (1.05, (84, -34, 0)), (1.45, (122, -48, 0)), (1.8, rest_r)], 'arm_l': [(0, (-12, 0, -3)), (.4, (44, 0, -14)), (.75, (60, 10, -18)), (1.05, (84, 34, 0)), (1.5, (122, 48, 0)), (1.8, rest_l)],
        **eyes((0, whole), (.95, whole), (1.15, shut))}, hidden=extra)
    # ah
    a = act(r, 'bath.soak', 80, {k: v for k, v in SIT.items() if k not in ('root', 'body', 'head')}, dict(closed), loop=True, hidden=extra)
    a.wave('root', (0, .35, 0), base=(0, 3.4, 0), channel='position').wave('body', (1, 0, 0), base=(-6, 0, 0), phase=.2).wave('head', (2, 0, 1.6), base=(5, 0, 0), phase=.4)
    a = act(r, 'bath.innocent', 80, {k: v for k, v in SIT.items() if k not in ('root', 'body', 'head')}, {
        'eye_l.scale': [(0, shut)], 'eye_r.scale': [(0, shut), (1.2, shut), (1.3, whole), (2.0, whole), (2.1, shut)]}, loop=True, hidden=extra)    # whoever has a towel on their head has always had one
    a.wave('root', (0, .35, 0), base=(0, 3.4, 0), channel='position').wave('body', (1, 0, 0), base=(-6, 0, 0), phase=.2)
    a.rot('head', (0, (-10, -24, 0)), (1.1, (-13, -26, -3)), (1.4, (-10, 14, 0)), (2.0, (-10, 14, 0)), (2.3, (-10, -26, 0)), (4, (-10, -24, 0)))
    # alone: it sinks a little deeper, and a little deeper, and then its nose is under
    act(r, 'bath.slip', 92, SIT, {
        'root.pos': [(0, (0, 3.4, 0)), (.6, (0, 2.4, 0)), (1.0, (0, 2.2, 0)), (1.6, (0, .6, 0)), (1.9, (0, .4, 0)), (2.5, (0, -2.4, 0)), (2.7, (0, -2.6, 0)), (2.85, (0, 6.4, 0)), (3.1, (0, 4.8, 0)), (4.2, (0, 3.4, 0))],
        'body': [(0, (-6, 0, 0)), (2.5, (2, 0, 0)), (2.7, (2, 0, 0)), (2.85, (-14, 0, 0)), (3.1, (-4, 0, 0)), (4.4, (-6, 0, 0))],
        'head': [(0, (5, 0, 0)), (.6, (12, 0, 4)), (1.0, (6, 0, 2)), (1.6, (16, 0, 7)), (1.9, (10, 0, 5)), (2.5, (22, 0, 8)), (2.7, (22, 0, 8)), (2.85, (-24, 0, 0)), (3.0, (-8, 20, 0)), (3.1, (-8, -20, 0)), (3.2, (-8, 12, 0)), (3.35, (0, 44, 0)), (3.6, (0, 44, 0)), (3.8, (0, -44, 0)),
                 (4.05, (0, -44, 0)), (4.25, (4, 0, 0))],
        'arm_r': [(0, rest_r), (2.5, (130, -30, 0)), (2.7, (130, -30, 0)), (2.85, (-60, 0, 60)), (3.1, (-150, -8, -10)), (3.35, (-166, -14, -16)), (4.0, (-166, -14, -16)), (4.3, (100, -50, 0)), (4.6, rest_r)],
        'arm_l': [(0, rest_l), (2.5, (130, 30, 0)), (2.7, (130, 30, 0)), (2.85, (-60, 0, -60)), (3.15, (60, 0, -40)), (3.4, (120, 46, 0)), (3.7, rest_l)],
        'towel': [(0, none), (1.0, (0, 0, 3)), (1.9, (4, 0, 8)), (2.7, (10, 0, 14)), (2.85, (-8, 0, 20)), (3.1, (0, 0, 16)), (3.35, none)], 'towel.pos': [(0, none), (2.8, none), (2.9, (0, 1.6, 0)), (3.05, none)],
        **eyes((0, shut), (2.72, shut), (2.8, (1, 1.5, 1)), (3.3, (1, 1.3, 1)), (3.5, whole), (4.2, whole), (4.35, shut))}, hidden=extra)
    # something is missing
    bare = {**SIT}
    act(r, 'bath.feel', 62, bare, {
        'towel.scale': [(0, gone)],
        'arm_r': [(0, rest_r), (.35, (60, -20, 30)), (.6, (-160, -14, -14)), (.72, (-150, -14, -14)), (.84, (-164, -14, -14)), (1.05, (-164, 10, -26)), (1.2, (-152, 10, -26)), (1.32, (-166, 10, -26)), (1.6, (-6, 0, -158)), (2.3, (-6, 0, -158)), (2.7, (40, -30, 10)), (3.1, rest_r)],
        'head': [(0, (5, 0, 0)), (.6, (3, 0, 0)), (1.6, (3, 0, 0)), (1.75, (-12, 0, 0)), (2.0, (-12, 0, 0)), (2.2, (-26, 0, 0)), (2.7, (-26, 0, 0)), (3.1, (0, 0, 0))],
        'root.pos': [(0, (0, 3.4, 0)), (1.6, (0, 3.4, 0)), (1.8, (0, 4.8, 0)), (3.1, (0, 4.2, 0))],
        **eyes((0, shut), (1.55, shut), (1.65, (1, 1.4, 1)), (2.4, (1, 1.4, 1)), (2.7, whole))}, hidden=extra)
    # nobody on that side. And on this side
    act(r, 'bath.look', 56, bare, {
        'towel.scale': [(0, gone)], 'root.pos': [(0, (0, 4.2, 0))],
        'head': [(0, none), (.2, (4, -6, 0)), (.45, (0, 58, 0)), (.85, (0, 58, 0)), (1.2, (0, -62, 0)), (1.5, (0, -62, 0)), (1.7, (0, -10, 0)), (1.95, (2, -64, 0)), (2.8, (8, -66, -5))],
        'body': [(0, (-6, 0, 0)), (.45, (-6, 8, 0)), (.85, (-6, 8, 0)), (1.2, (-6, -10, 0)), (1.7, (-6, 0, 0)), (1.95, (-4, -14, 0)), (2.8, (-2, -16, 0))],
        **eyes((0, whole), (2.1, whole), (2.3, (1, .55, 1)))}, hidden=extra)
    # thank you
    act(r, 'bath.retake', 50, bare, {                                                      # with the hand that is on that side, and with all of itself after it
        'root.pos': [(0, (0, 4.2, 0)), (.2, (0, 4.2, 0)), (.55, (3.7, 4.2, 0)), (.72, (3.7, 4.2, 0)), (1.15, (0, 4.2, 0)), (1.8, (0, 4.2, 0)), (2.5, (0, 3.4, 0))],
        'head': [(0, (8, -66, -5)), (.72, (4, -60, 0)), (.95, (0, -46, 0)), (1.25, (0, -4, 0)), (1.7, (3, 0, 0)), (2.5, (5, 0, 0))],
        'body': [(0, (-2, -16, 0)), (.2, (-3, -13, -3)), (.55, (2, -12, 5)), (.72, (2, -12, 5)), (1.1, (-7, 0, -2)), (1.35, (-6, 0, 0))],
        'arm_l': [(0, rest_l), (.2, (56, 20, -50)), (.42, (0, -4, -132)), (.55, (-5, -4, -145)), (.68, (-5, -4, -145)), (.95, (-8, 0, -160)), (1.2, (-6, 0, -168)), (1.42, (-6, 0, -168)), (1.56, (-10, 0, -160)), (1.68, (-6, 0, -168)), (1.95, (20, 10, -90)), (2.35, rest_l)],
        'arm_r': [(0, rest_r), (.55, (108, -52, 0)), (1.3, rest_r)],
        'towel_left': [(0, (-4, 20.7, 145)), (.68, (-4, 20.7, 145)), (1.24, (-5.8, -5.1, 168.5))], 'towel_left.pos': [(0, (-2.1, -2.4, -1)), (.68, (-2.1, -2.4, -1)), (1.0, (-1.5, .5, 0)), (1.26, (4.8, 1.6, -.1))],
        'towel_left.scale': [(0, gone), (.62, gone), (.66, whole), (1.28, whole), (1.32, gone)], 'towel.scale': [(0, gone), (1.28, gone), (1.32, whole)],
        **eyes((0, (1, .55, 1)), (1.2, whole), (1.8, whole), (1.95, shut))}, hidden=extra)
    # or, if that is how it is going to be
    act(r, 'bath.throw', 52, bare, {
        'towel.scale': [(0, gone)], 'root.pos': [(0, (0, 4.2, 0)), (1.8, (0, 4.2, 0)), (2.6, (0, 3.4, 0))],
        'arm_r': [(0, rest_r), (.25, (128, -20, 0)), (.5, (104, -50, 0)), (.65, (118, -30, 0)), (.95, (-150, 0, 40)), (1.15, (-196, 0, 40)), (1.25, (-196, 0, 40)), (1.38, (-84, -58, 0)), (1.6, (-60, -56, 0)), (2.0, (60, -30, 8)), (2.4, rest_r)],
        'head': [(0, (8, -66, -5)), (.25, (8, 40, 0)), (.65, (8, 40, 0)), (.95, (0, -58, 0)), (1.6, (4, -62, 0)), (1.95, (-4, -58, 6)), (2.2, (2, 0, 0)), (2.6, (5, 0, 0))],
        'body': [(0, (-2, -16, 0)), (.3, (-4, 18, 0)), (.65, (-4, 18, 0)), (1.2, (-14, 20, 0)), (1.38, (8, -26, 0)), (1.7, (0, -18, 0)), (2.2, (-6, 0, 0))],
        'ball.scale': [(0, gone), (.55, gone), (.62, whole), (1.34, whole), (1.37, gone)],
        **eyes((0, (1, .55, 1)), (1.8, (1, .55, 1)), (2.2, shut))}, hidden=extra)
    # the other one: on its toes, from behind
    act(r, 'thief.steal', 56, STAND, {
        'towel.scale': [(0, gone), (2.02, gone), (2.06, whole)], 'towel_hand': [(0, (50.7, 1, 30)), (1.08, (50.7, 1, 30)), (1.6, (0, -8, -8)), (1.75, (0, -8, -8)), (1.98, (-.4, -15.8, -17.5))], 'towel_hand.pos': [(0, (-.1, -.6, -1.9)), (1.08, (-.1, -.6, -1.9)), (1.4, none), (1.75, none), (2.0, (6.9, 2.9, 1.9))],
        'towel_hand.scale': [(0, gone), (1.05, gone), (1.09, whole), (2.02, whole), (2.06, gone)],
        'root.pos': [(0, none), (.4, (0, 1, 0)), (1.2, (0, 1, 0)), (1.5, none)],
        'body': [(0, (9, 0, 0)), (.4, (20, 0, 0)), (.9, (34, 0, 0)), (1.05, (34, 0, 0)), (1.3, (16, 0, 0)), (1.5, (-4, 0, 0)), (2.0, (-4, 0, 0)), (2.8, (9, 0, 0))],
        'head': [(0, (-9, 0, 0)), (.2, (-9, 34, 0)), (.4, (-9, -34, 0)), (.6, (-22, 0, 0)), (1.05, (-26, 0, 0)), (1.3, (-10, 0, 0)), (1.6, (6, 0, 0)), (2.0, (4, 0, 0)), (2.2, (-9, 0, 10)), (2.5, (-9, 0, -8)), (2.8, (-9, 0, 0))],
        'arm_r': [(0, (-12, 0, 3)), (.5, (-60, 0, 0)), (.95, (-90, -31, -2)), (1.08, (-86, -31, -2)), (1.3, (-120, -14, -4)), (1.7, (-172, -14, -18)), (2.2, (-172, -14, -18)), (2.6, (-12, 0, 3))],
        'arm_l': [(0, (-12, 0, -3)), (.5, (24, 0, -34)), (1.1, (30, 0, -44)), (1.6, (-10, 0, -8)), (2.8, (-12, 0, -3))],
        'leg_l': [(0, none), (.6, none), (1.0, (26, 0, 0)), (1.2, (26, 0, 0)), (1.5, none)],
        **eyes((0, whole), (2.3, whole), (2.45, (1, .5, 1)))}, hidden=extra)
    act(r, 'thief.robbed', 50, SIT, {                                                      # well. One can always try
        'towel.scale': [(0, whole), (.6, whole), (.66, gone)],
        'head': [(0, (-10, -24, 0)), (.45, (-10, -30, 0)), (.6, (6, 14, 8)), (.8, (-8, 10, -4)), (1.1, (-4, 0, 0)), (1.5, (-4, 48, 0)), (1.9, (-4, 48, 0)), (2.3, (12, 6, 0))],
        'root.pos': [(0, (0, 3.4, 0)), (.6, (0, 3.4, 0)), (.75, (0, 4.3, 0)), (1.6, (0, 3.6, 0)), (2.05, (0, 2.3, 0)), (2.5, (0, 3.4, 0))],
        'arm_l': [(0, rest_l), (.8, rest_l), (1.1, (-164, 14, 14)), (1.5, (-164, 14, 14)), (2.0, (40, 30, -10)), (2.4, rest_l)],
        **eyes((0, shut), (.6, shut), (.68, (1, 1.4, 1)), (1.4, whole), (2.1, (1, .5, 1)))}, hidden=extra)
    act(r, 'thief.snowed', 66, SIT, {
        'snow.scale': [(0, gone), (.1, gone), (.13, (1.15, 1.1, 1.15)), (.3, whole), (2.0, whole), (2.1, (1.1, .6, 1.1)), (2.25, gone)],
        'head': [(0, (-10, -24, 0)), (.12, (-10, -24, 0)), (.2, (4, 6, 24)), (.4, (-4, 16, 8)), (.6, (0, 14, 12)), (1.4, (0, 10, 10)), (1.7, (4, 0, 0)), (1.85, (0, 0, 14)), (1.95, (0, 0, -14)), (2.05, (0, 0, 14)), (2.15, (0, 0, -12)), (2.25, (0, 0, 8)), (2.4, none), (2.9, (10, 0, 0))],
        'body': [(0, (-6, 0, 0)), (.12, (-6, 0, 0)), (.2, (-6, 0, 12)), (.5, (-6, 0, 3)), (1.7, (-6, 0, 0)), (1.9, (-6, 8, 0)), (2.0, (-6, -8, 0)), (2.1, (-6, 8, 0)), (2.2, (-6, 0, 0))],
        'root.pos': [(0, (0, 3.4, 0)), (.2, (0, 2.6, 0)), (.5, (0, 3.6, 0)), (2.4, (0, 3.6, 0)), (3.3, (0, 1.8, 0))],
        **eyes((0, shut), (.5, shut), (.6, whole), (1.6, whole), (1.75, shut), (2.3, shut), (2.45, whole), (2.9, whole), (3.05, shut))}, hidden=extra)
    # and out again, backward, onto the rim
    act(r, 'bath.out', 36, STAND, {
        'root.pos': [(0, (0, 3.4, 0)), (.25, (0, 1.4, 0)), (.6, (0, 4.6, 0)), (.95, (0, -2.6, 0)), (1.15, (0, -3.4, 0)), (1.4, (0, -1.6, 0)), (1.75, none)],
        'body': [(0, (-6, 0, 0)), (.25, (10, 0, 0)), (.65, (16, 0, 4)), (.95, (10, 0, 0)), (1.2, (30, 0, 0)), (1.45, (26, 0, 0)), (1.78, (9, 0, 0))],
        'head': [(0, (4, 0, 0)), (.3, (-10, 0, 0)), (.7, (-16, 0, -4)), (1.2, (-26, 0, 0)), (1.5, (-14, 0, 0)), (1.78, (-9, 0, 0))],
        'arm_r': [(0, rest_r), (.3, (88, -20, 0)), (.75, (34, -8, 14)), (1.05, (26, 0, 16)), (1.35, (-34, 0, 8)), (1.75, (-12, 0, 3))], 'arm_l': [(0, rest_l), (.38, (92, 22, 0)), (.85, (38, 8, -16)), (1.15, (28, 0, -16)), (1.45, (-30, 0, -8)), (1.8, (-12, 0, -3))],
        'leg_r': [(0, (-78, 6, 0)), (.55, (-46, 6, 0)), (.9, (-70, 8, 0)), (1.2, (-62, 6, 0)), (1.42, (-34, 2, 0)), (1.72, none)], 'leg_l': [(0, (-78, -6, 0)), (.7, (-58, -6, 0)), (1.05, (-84, -8, 0)), (1.3, (-66, -6, 0)), (1.55, (-26, -2, 0)), (1.8, none)],
        **eyes((0, shut), (.3, whole))}, hidden=extra)
    # like a wet dog, but upright: it starts at the nose, runs down to the tail, and is over there last. Slow, hard, and then ever quicker and smaller
    turns = [.2]
    for gap in (.15, .15, .14, .13, .12, .11, .1, .09, .08):
        turns.append(round(turns[-1] + gap, 3))

    def runs(much, late, rest):
        out = [(0, rest), (.12, tuple(rest[i] - much[i] * .3 for i in range(3)))]
        for k, t in enumerate(turns[:-1]):
            s = (-1) ** k * (1 - k / 11) * (.75 if k == 0 else 1)
            out.append((round(t + late, 3), tuple(rest[i] + much[i] * s for i in range(3))))
        return out + [(min(1.68, round(turns[-1] + late + .16, 3)), rest)]
    act(r, 'bath.shake', 34, STAND, {
        'head': runs((3, 30, 17), 0, (-9, 0, 0)), 'body': [(t, (x + (9 if 0 < t < 1.3 else 0), y, z)) for t, (x, y, z) in runs((0, 17, 5), .06, (9, 0, 0))], 'arm_r': runs((-6, 0, 17), .1, (-12, 0, 20))[1:-1] + [(0, (-12, 0, 3)), (1.6, (-12, 0, 3))],
        'arm_l': runs((-6, 0, 20), .13, (-12, 0, -21))[1:-1] + [(0, (-12, 0, -3)), (1.66, (-12, 0, -3))], 'tail': runs((0, 46, 0), .18, none), 'leg_r': [(0, none), (.2, (0, 0, 7)), (1.3, (0, 0, 7)), (1.6, none)], 'leg_l': [(0, none), (.2, (0, 0, -7)), (1.35, (0, 0, -7)), (1.65, none)],
        **eyes((0, whole), (.15, shut), (1.35, shut), (1.45, whole))}, hidden=extra)


# --------------------------------------------------------------------------------------------------- glass
def shell(bone, boxes, paint):
    """Boxes that make one hollow thing: whatever of a box lies inside another one stays clear, so that one looks through one pane and never through two. paint(f, face, row, column, point) gives the color."""
    def within(p, who):
        return any(all(o[i] < p[i] < o[i] + s[i] for i in range(3)) for o, s in who)

    def skin(k):
        (ox, oy, oz), (w, h, d) = boxes[k]

        def fill(f):
            for name in f.NAMES:
                a = getattr(f, name)
                for row in range(a.shape[0]):
                    for col in range(a.shape[1]):
                        side, down = col + .5, row + .5
                        p, out = {'front': ((ox + side, oy + h - down, oz), (0, 0, -1)), 'back': ((ox + w - side, oy + h - down, oz + d), (0, 0, 1)), 'right': ((ox, oy + h - down, oz + d - side), (-1, 0, 0)),
                                  'left': ((ox + w, oy + h - down, oz + side), (1, 0, 0)), 'top': ((ox + side, oy + h, oz + d - down), (0, 1, 0)), 'bottom': ((ox + side, oy, oz + d - down), (0, -1, 0))}[name]
                        if within(tuple(p[i] + out[i] * .5 for i in range(3)), boxes) or within(tuple(p[i] - out[i] * .5 for i in range(3)), boxes[:k]):
                            continue
                        ink = paint(f, name, row, col, p)
                        if ink is not None:
                            a[row, col] = ink
        return fill
    for k, (origin, size) in enumerate(boxes):
        bone.cube(origin, size, skin(k))


def round_(middle, y0, tiers):
    """Rounded in plan: for each (half width, height) three boxes that make an octagon with steps."""
    boxes, y = [], y0
    for half, high in tiers:
        a, b = round(half * .62), round(half * .84)
        for w, d in ((half, a), (a, half), (b, b)):
            boxes.append(((middle[0] - w, y, middle[1] - d), (2 * w, high, 2 * d)))
        y += high
    return boxes


PANE = ramp('#a9c7cf', '#bdd6dc', '#d2e5e8', '#e6f2f3', n=6)
WOOD = ramp('#46362b', '#584535', '#6b5642', '#80694f', n=7)
BRASS = ramp('#8a6f3c', '#a98a4d', '#c6a765', '#dbc083', n=6)


def glass(top, cracked=False, thin=62):
    """Clear in the middle and a little thicker at the edges, with one soft window of light in it."""
    def paint(f, face, row, col, p):
        a = getattr(f, face)
        h, w = a.shape[:2]
        high = p[1] / top
        light = 2.2 + 1.8 * high + f.rng.normal(0, .3)
        alpha = thin + 26 * high + f.rng.normal(0, 4)
        if face == 'bottom':
            return None
        if face != 'top' and w > 10 and face in ('front', 'left', 'right', 'back'):
            x = col / w
            if .16 < x - row * .012 < .25 and h * .15 < row < h * .62:
                light, alpha = light + 1.4, alpha + 44
            elif .29 < x - row * .012 < .33 and h * .2 < row < h * .45:
                light, alpha = light + 1, alpha + 26
        if cracked:
            n = math.sin(p[0] * .9 + p[2] * .7) * 3 + math.sin(p[1] * .55 + p[0] * .3 - p[2] * .4) * 4
            if abs((p[1] * .8 + n + p[0] * .5 - p[2] * .6) % 11 - 5) < .55 or abs((p[1] * .4 - n - p[0] * .7 - p[2] * .5) % 14 - 6) < .5:
                light, alpha = 5, 200
        ink = PANE[int(np.clip(round(light), 0, 5))]
        return (*ink[:3], int(np.clip(alpha, 40, 230)))
    return paint


def stand(bone, boxes, y0, plate=True):
    """The foot of a snow globe: turned walnut, and in front a brass plate on which nobody has written anything yet."""
    high = max(o[1] + s[1] for o, s in boxes)

    def paint(f, face, row, col, p):
        v = 3 + math.sin(p[0] * .5 + p[2] * .5) * .8 + f.rng.normal(0, .7) + (1.2 if face == 'top' else -1.3 if face == 'bottom' else 0)
        if face not in ('top', 'bottom') and high - p[1] < 1:
            return C(BRASS[int(np.clip(round(3 + f.rng.normal(0, .7)), 0, 5))])
        return C(WOOD[int(np.clip(round(v), 0, 6))])
    shell(bone, boxes, paint)
    if plate:
        front = min(o[2] for o, s in boxes)
        bone.cube((-3, y0 + .6, front - .3), (6, 2, 1), lambda f: f.material(BRASS[2:], grain=.5))


def flakes(bone, spots, share):
    """Snow that is on its way."""
    for k, (x, y, z) in enumerate(spots):
        bone.cube((x - .5, y - .5, z - .5), (1, 1, 1), lambda f: f.material(SNOW[2:], grain=.4), share=share)


def snow_globe(cracked=False):
    """What he throws: big enough for a grown man, and as empty inside as a bell."""
    r = Rig('snow_globe', 256, seed=941, visible=(4, 4))
    root = r.bone('root')
    base = root.bone('base')
    ring = []                                                                               # a ring: whoever is inside stands on the ground
    for w, d in ((23, 14), (14, 23), (19, 19)):
        t = 3
        ring += [((-w, 0, -d), (2 * w, 4, t)), ((-w, 0, d - t), (2 * w, 4, t)), ((-w, 0, -d + t), (t, 4, 2 * (d - t))), ((w - t, 0, -d + t), (t, 4, 2 * (d - t)))]
    stand(base, ring, 0)
    dome = root.bone('dome', (0, 4, 0))
    shell(dome, round_((0, 0), 4, ((21, 19), (19, 5), (16, 5), (12, 4), (7, 2))), glass(39, cracked))
    storm = root.bone('storm', (0, 18, 0))
    rng = np.random.default_rng(7)
    for name, count, near, far in (('gust_a', 22, 6, 17), ('gust_b', 22, 5, 17)):
        spots = []
        while len(spots) < count:
            x, z, y = rng.uniform(-far, far), rng.uniform(-far, far), rng.uniform(5, 34)
            if near < math.hypot(x, z) < far - max(0, y - 26) * .7:
                spots.append((round(x * 2) / 2, round(y * 2) / 2, round(z * 2) / 2))
        flakes(storm.bone(name, (0, 18, 0)), spots, 'flake')
    a = r.anim('globe.fly', .7, 'hold_on_last_frame')
    a.rot('root', (0, (-6, 0, 0)), (.3, (12, 0, 5)), (.5, (3, 0, 2)), (.7, none)).rot('gust_a', (0, none), (.7, (0, 160, 0))).rot('gust_b', (0, none), (.7, (0, -230, 0)))
    a = r.anim('globe.land', .6, 'hold_on_last_frame')
    a.pos('root', (0, (0, 3, 0)), (.1, none), (.22, (0, 1.4, 0)), (.32, none), (.6, none)).rot('root', (0, none), (.1, (0, 0, -2)), (.22, (0, 0, 2.5)), (.36, (0, 0, -1)), (.6, none))
    a.rot('gust_a', (0, none), (.6, (0, 200, 0))).rot('gust_b', (0, none), (.6, (0, -240, 0)))
    a = r.anim('misc.idle', 3, True)
    a.rot('gust_a', (0, none), (3, (0, 360, 0))).rot('gust_b', (0, none), (3, (0, -360, 0))).wave('gust_a', (0, 1.5, 0), channel='position').wave('gust_b', (0, 1.5, 0), phase=.5, channel='position')
    a = r.anim('globe.shaken', .7, True)
    a.wave('root', (0, 0, 5.5), cycles=2).wave('root', (.9, 0, 0), cycles=2, phase=.1, channel='position').rot('gust_a', (0, none), (.7, (0, 360, 0))).rot('gust_b', (0, none), (.7, (0, -360, 0)))
    a.wave('gust_a', (0, 4, 0), cycles=2, channel='position').wave('gust_b', (0, 4, 0), cycles=2, phase=.5, channel='position')
    return r


# --------------------------------------------------------------------------------------------------- globebearer
FROST = ramp('#6f8fa0', '#88a7b5', '#a3bfca', '#bed5dc', '#d8e7ea', n=8)
STRAW = ramp('#655a46', '#7c6f57', '#94866b', '#aa9d82', '#bfb49b', n=8)
RIME = ramp('#cfdbe2', '#e2eaee', '#f3f7f8', n=4)


def globebearer():
    r = Rig('globebearer', 128, seed=953, visible=(3, 4))

    def ice(alpha=206):
        def paint(f):
            f.material(FROST, grain=.8, fall=1.4, top=1.6)
            for a in f.sides():
                for x in range(a.shape[1]):
                    a[0, x] = C(mix(a[0, x], f.pick(RIME), .5))
            f.alpha(alpha)
        return paint

    def thatch(f):
        """A porter's cape of straw, as they wear them here against the snow. It has frozen as stiff as a board."""
        f.material(STRAW, grain=.7, fall=1.3, streak=.9)
        for y, x in zip(*np.nonzero(f.rng.random(f.top.shape[:2]) < .7)):
            f.top[y, x] = C(mix(f.top[y, x], f.pick(RIME), .7))
        for side in f.sides():
            for x in range(side.shape[1]):
                for y in range(int(f.rng.integers(0, 3))):
                    side[y, x] = C(mix(side[y, x], f.pick(RIME), .6))
        f.tatter(2)

    root = r.bone('root')
    torso = root.bone('torso', (0, 11, 1), (13, 0, 0))                                      # bent under it, for good
    torso.cube((-4.5, 10, -2), (9, 12, 6), ice())
    cape = torso.bone('cape', (0, 21, 1))
    cape.cube((-6, 13.3, -3.4), (12, 9, 9), thatch)
    cape.bone('skirt', (0, 14, 1)).cube((-5, 7.4, -2.8), (10, 8, 8), thatch)
    head = torso.bone('head', (0, 19, -3), (4, 0, 0))

    def face(f):
        """There is a hat, and there is ice under it. Farther in it only gets darker."""
        ice(236)(f)
        deep = ramp('#26323b', '#36464f', '#4d626d', '#6b8593', n=6)
        for y in range(f.h):
            for x in range(1, f.w - 1):
                v = 1.0 + max(0, y - 3) * .9 + abs(x - 3) * .5 + f.rng.normal(0, .35)
                f.front[y, x] = C(deep[int(np.clip(round(v), 0, 5))])
        f.stamp('front', 1, 3, ['g...g'], dict(g='#a9c9cf'), glow='g')
    head.cube((-3.5, 15.6, -9.4), (7, 7, 7), face)

    def hood(f):
        f.material(STRAW[1:], grain=.7, fall=1, streak=.6)
        for y, x in zip(*np.nonzero(f.rng.random(f.top.shape[:2]) < .6)):
            f.top[y, x] = C(mix(f.top[y, x], f.pick(RIME), .7))
    head.cube((-6, 21.4, -12), (12, 1, 12), hood)                                           # and the hat that goes with it
    head.cube((-4, 22.4, -10), (8, 1, 8), hood)
    beard = head.bone('beard', (0, 21.4, -9))                                               # what has dripped from the brim since then
    for x, z, long_ in ((-5.4, -11.4, 4), (-3.7, -11.6, 2), (4.6, -11.5, 5), (3, -11.6, 1), (-5.6, -8, 2), (5.4, -7.6, 3), (5.45, -4.4, 2), (-5.45, -3.8, 4)):
        beard.cube((x - .5, 21.5 - long_, z - .4), (1, long_, 1), ice(196))
    for side, sx in (('r', -1), ('l', 1)):
        arm = torso.bone(f'arm_{side}', (sx * 6, 20, 0))
        arm.cube((sx * 7 - 2, 12.6, -2), (4, 9, 4), ice(), share='upper', mirror=sx > 0)
        fore = arm.bone(f'fore_{side}', (sx * 7, 13, 0))
        fore.cube((sx * 7 - 1.5, 5, -1.5), (3, 8, 3), ice(), share='fore', mirror=sx > 0)
        fore.cube((sx * 7 - 2, 3, -2), (4, 3, 4), ice(224), share='hand', mirror=sx > 0)
        leg = root.bone(f'leg_{side}', (sx * 2.6, 11, 1))
        leg.cube((sx * 2.6 - 2, 3, -1), (4, 8, 4), ice(), share='leg', mirror=sx > 0)
        leg.cube((sx * 2.6 - 2.5, 0, -2.4), (5, 3, 6), lambda f: f.material(STRAW[:6], grain=.7, fall=1, streak=.5).frost(RIME, .3, depth=1), share='boot', mirror=sx > 0)
    # the globe rests on the nape of his neck. In it: snow, and a small stand on which nobody stands
    globe = root.bone('globe', (0, 23, 1))
    stand(globe, round_((0, 1), 23, ((8, 3),)), 23, plate=False)
    globe.cube((-2, 23.7, -7.4), (4, 1, 1), lambda f: f.material(BRASS[2:], grain=.5))
    shell(globe, round_((0, 1), 26, ((10, 2), (11, 8), (10, 3), (8, 3), (5, 2))), glass(44, thin=84))
    inner = globe.bone('inner', (0, 26, 1))
    inner.cube((-6, 26.1, -5), (12, 1, 12), lambda f: f.material(SNOW, grain=.6))
    inner.cube((-3, 27, -2), (6, 1, 6), lambda f: f.material(SNOW, grain=.6))
    inner.cube((-1, 28, 0), (2, 2, 2), lambda f: f.material(WOOD, grain=.7))
    rng = np.random.default_rng(3)
    spots = []
    while len(spots) < 16:
        x, z, y = rng.uniform(-8, 8), rng.uniform(-8, 8), rng.uniform(29, 40)
        if 3 < math.hypot(x, z) < 8:
            spots.append((round(x * 2) / 2, round(y * 2) / 2, round(z * 2) / 2 + 1))
    flakes(inner.bone('swirl', (0, 34, 1)), spots, 'flake')
    bearer_moves(r)
    return r


def bearer_moves(r):
    # arms up, a hand on each side of the glass
    hold_r, hold_l = (-12, 0, 150), (-12, 0, -150)
    UP = {'arm_r': (hold_r, none), 'arm_l': (hold_l, none), 'fore_r': ((0, 0, 18), none), 'fore_l': ((0, 0, -18), none)}
    LOW = {'arm_r': ((-14, 0, 6), none), 'arm_l': ((-14, 0, -6), none), 'fore_r': ((-16, 0, 0), none), 'fore_l': ((-16, 0, 0), none)}

    def idle(name, base, bare):
        a = r.anim(name, 4, True)
        a.wave('torso', (1.4, 0, .8), base=(6 if bare else 0, 0, 0)).wave('head', (2, 5, 0), base=(-4, 0, 0), phase=.3).wave('beard', (3, 0, 0), phase=.5).wave('skirt', (1.6, 0, 0), phase=.2)
        for bone, (rot, _) in base.items():
            a.wave(bone, (1.5, 0, .6), base=rot, phase=.15 if bone.endswith('r') else .4)
        if bare:
            a.scale('globe', (0, gone), (4, gone))
        else:
            a.wave('globe', (.8, 0, 1.6), phase=.1).rot('swirl', (0, none), (4, (0, 360, 0)))
        return a
    idle('misc.idle', UP, False)
    idle('misc.bare', LOW, True)
    BIG = (1.88, 1.88, 1.88)                                                                # up there the cold gets at it from all sides, and it grows: a grown man fits into it, and it is the one that flies
    # in the knees, and up with it
    act(r, 'globe.hoist', 32, {}, {
        'root.pos': [(0, none), (.35, (0, -2, 0)), (.55, (0, -2.4, 0)), (.8, (0, 0, 0))], 'leg_r': [(0, none), (.35, (-26, 0, 0)), (.55, (-28, 0, 0)), (.8, (-14, 0, 0))], 'leg_l': [(0, none), (.35, (16, 0, 0)), (.55, (18, 0, 0)), (.8, (16, 0, 0))],
        'torso': [(0, none), (.35, (12, 0, 0)), (.55, (14, 0, 0)), (.85, (-26, 0, 0)), (1.6, (-34, 0, 0))], 'head': [(0, (-4, 0, 0)), (.55, (-10, 0, 0)), (.9, (16, 0, 0)), (1.6, (22, 0, 0))],
        'arm_r': [(0, hold_r), (0.55, (-14, 0, 148)), (0.85, (-22, 0, 135)), (1.0, (-22, 0, 133)), (1.15, (-20, 0, 140)), (1.3, (-20, 0, 141)), (1.6, (-20, 0, 138))], 'arm_l': [(0, hold_l), (0.55, (-14, 0, -148)), (0.85, (-22, 0, -135)), (1.0, (-22, 0, -133)), (1.15, (-20, 0, -140)), (1.3, (-20, 0, -141)), (1.6, (-20, 0, -138))],      # elbows out, the palms under the foot of it
        'fore_r': [(0, (0, 0, 18)), (0.55, (0, 0, 22)), (0.85, (9, 0, 59)), (1.0, (9, 0, 60)), (1.15, (8, 0, 47)), (1.3, (6, 0, 43)), (1.6, (8, 0, 45))], 'fore_l': [(0, (0, 0, -18)), (0.55, (0, 0, -22)), (0.85, (9, 0, -59)), (1.0, (9, 0, -60)), (1.15, (8, 0, -47)), (1.3, (6, 0, -43)), (1.6, (8, 0, -45))],
        'globe.pos': [(0, none), (.35, (0, -3, 0)), (.55, (0, -3.4, 0)), (.85, (0, 13.6, 1.4)), (1.0, (0, 12.4, 1.8)), (1.15, (0, 13.4, 2.4)), (1.6, (0, 12.6, 4.6))], 'globe.scale': [(0, whole), (.8, whole), (1.0, (1.3, 1.25, 1.3)), (1.1, (1.24, 1.3, 1.24)), (1.3, (1.66, 1.58, 1.66)), (1.38, (1.6, 1.64, 1.6)), (1.55, BIG)], 'globe': [(0, none), (.85, none), (1.0, (0, 0, 4)), (1.15, (0, 0, -4)), (1.3, (0, 0, 3)), (1.6, (-5, 0, 0))],
        'swirl': [(0, none), (.8, (0, 120, 0)), (1.6, (0, 720, 0))]})
    act(r, 'globe.throw', 20, {}, {
        'torso': [(0, (-34, 0, 0)), (.12, (-38, 0, 0)), (.28, (30, 0, 0)), (.45, (38, 0, 0)), (1, (8, 0, 0))], 'head': [(0, (22, 0, 0)), (.28, (-26, 0, 0)), (.5, (-34, 0, 0)), (1, (-4, 0, 0))],
        'arm_r': [(0, (-20, 0, 138)), (.12, (-26, 0, 132)), (.24, (-12, 0, 118)), (.32, (-60, 0, 80)), (.42, (-80, 0, 20)), (.5, (-60, 0, 8)), (1, (-14, 0, 6))], 'arm_l': [(0, (-20, 0, -138)), (.12, (-26, 0, -132)), (.24, (-12, 0, -118)), (.32, (-60, 0, -80)), (.42, (-80, 0, -20)), (.5, (-60, 0, -8)), (1, (-14, 0, -6))],
        'fore_r': [(0, (8, 0, 45)), (.12, (5, 0, 53)), (.24, (24, 0, 80)), (.36, (-10, 0, 10)), (1, (-16, 0, 0))], 'fore_l': [(0, (8, 0, -45)), (.12, (5, 0, -53)), (.24, (24, 0, -80)), (.36, (-10, 0, -10)), (1, (-16, 0, 0))], 'leg_r': [(0, (-14, 0, 0)), (.3, (-34, 0, 0)), (1, none)], 'leg_l': [(0, (16, 0, 0)), (.3, (26, 0, 0)), (1, none)],
        'globe.pos': [(0, (0, 12.6, 4.6)), (.12, (0, 12, 5)), (.25, (0, 8, -10))], 'globe.scale': [(0, BIG), (.25, BIG), (.251, gone)]})
    # his hands on the glass, and his face quite near
    shove = [(0, none), (.3, (10, 0, 0))]
    grip = [(0, (-14, 0, 6)), (.3, (-88, 0, 14))]
    for beat in (.5, 1.2, 1.9):
        for k, s in enumerate((1, -1, 1, -1)):
            shove.append((beat + k * .1, (16, 15 * s, 5 * s)))
            grip.append((beat + k * .1, (-92, 0, 14 + 9 * s)))
        shove.append((beat + .45, (10, 0, 0)))
        grip.append((beat + .45, (-88, 0, 14)))
    grip += [(2.5, (-86, 0, 12)), (2.9, (-14, 0, 6))]                                       # and he takes his hands off it, and looks
    shove += [(2.5, (8, 0, 0)), (2.9, (6, 0, 0))]
    act(r, 'globe.shake', 58, {}, {
        'globe.scale': [(0, gone)], 'torso': shove, 'arm_r': grip, 'arm_l': [(t, (x, -y, -z if t in (0, 2.5, 2.9) or z == 14 else z - 28)) for t, (x, y, z) in grip], 'fore_r': [(0, (-16, 0, 0)), (.3, (-14, 0, 0)), (2.5, (-20, 0, 0)), (2.9, (-16, 0, 0))], 'fore_l': [(0, (-16, 0, 0)), (.3, (-14, 0, 0)), (2.6, (-20, 0, 0)), (2.9, (-16, 0, 0))],
        'head': [(0, (-4, 0, 0)), (.3, (-20, 0, 0)), (.95, (-16, 0, 14)), (1.15, (-16, 0, 14)), (1.6, (-20, 0, -12)), (1.85, (-20, 0, -12)), (2.4, (-14, 0, 0)), (2.65, (-10, 0, 10)), (2.9, (-6, 0, 4))],
        'leg_r': [(0, none), (.15, (14, 0, 0)), (.3, (-18, 0, 0)), (2.5, (-18, 0, 0)), (2.9, none)], 'leg_l': [(0, none), (.15, (-10, 0, 0)), (.3, (18, 0, 0)), (2.5, (18, 0, 0)), (2.9, none)]})
    # and there it is all over him
    act(r, 'globe.stagger', 50, {}, {
        'globe.scale': [(0, gone)], 'root.pos': [(0, none), (.1, (0, 0, .6)), (.32, (0, .4, 4)), (.6, (0, -1.5, 5.5)), (.9, (0, -1.1, 5)), (1.8, (0, -1.3, 4.6)), (2.4, none)],
        'head': [(0, (-20, 0, 0)), (.18, (-40, 0, 6)), (.4, (-20, 0, 0)), (.65, (24, 0, 0)), (1.0, (22, 22, 0)), (1.35, (22, -22, 0)), (1.6, (22, 14, 0)), (1.85, (20, 0, 0)), (2.45, (-4, 0, 0))],
        'torso': [(0, (12, 0, 0)), (.1, (8, 0, 2)), (.32, (-38, 0, 9)), (.64, (26, 0, -9)), (.85, (15, 0, -5)), (1.1, (21, 8, -2)), (1.4, (17, -8, -6)), (1.8, (20, 0, -4)), (2.4, (6, 0, 0))],
        'arm_r': [(0, (-86, 0, 14)), (.14, (-96, 0, 34)), (.38, (-128, 0, 58)), (.7, (-114, -30, 0)), (1.0, (-120, -34, 0)), (1.2, (-110, -28, 0)), (1.4, (-120, -34, 0)), (1.8, (-112, -30, 0)), (2.45, (-14, 0, 6))],
        'arm_l': [(0, (-86, 0, -14)), (.18, (-94, 0, -40)), (.44, (-110, 0, -66)), (.78, (-30, 0, -26)), (1.1, (-44, 0, -36)), (1.5, (-26, 0, -18)), (1.8, (-32, 0, -22)), (2.4, (-14, 0, -6))],
        'fore_r': [(0, (-14, 0, 0)), (.3, (-20, 0, 0)), (.7, (-72, 0, 0)), (1.8, (-70, 0, 0)), (2.45, (-16, 0, 0))], 'fore_l': [(0, (-14, 0, 0)), (.8, (-30, 0, 0)), (2.4, (-16, 0, 0))],
        'leg_r': [(0, (-18, 0, 0)), (.2, (-8, 0, 0)), (.4, (24, 0, 0)), (.65, (-34, 0, 0)), (1.8, (-34, 0, 0)), (2.3, none)], 'leg_l': [(0, (18, 0, 0)), (.3, (-14, 0, 0)), (.6, (30, 0, 0)), (1.8, (26, 0, 0)), (2.45, none)]})
    # the cold makes him another one
    act(r, 'globe.grow', 40, {}, {
        'torso': [(0, (6, 0, 0)), (.4, (16, 0, 0)), (1.4, (8, 0, 0)), (2, none)], 'head': [(0, (-4, 0, 0)), (.4, (14, 0, 0)), (1.6, (6, 0, 0)), (2, (-4, 0, 0))],
        'arm_r': [(0, (-14, 0, 6)), (.4, (-20, 0, 120)), (1.5, hold_r)], 'arm_l': [(0, (-14, 0, -6)), (.4, (-20, 0, -120)), (1.5, hold_l)], 'fore_r': [(0, (-16, 0, 0)), (1.5, (0, 0, 18))], 'fore_l': [(0, (-16, 0, 0)), (1.5, (0, 0, -18))],
        'globe.scale': [(0, gone), (.35, gone), (.6, (.3, .2, .3)), (1.0, (.6, .7, .6)), (1.4, (1.06, 1.08, 1.06)), (1.6, whole)], 'swirl': [(0, none), (2, (0, 360, 0))]})
    act(r, 'attack.swing', 18, {}, {
        'globe.scale': [(0, gone)], 'torso': [(0, (6, 0, 0)), (.3, (-4, 26, 0)), (.45, (22, -30, 0)), (.6, (20, -28, 0)), (.9, (6, 0, 0))], 'arm_r': [(0, (-14, 0, 6)), (.3, (-118, 0, 34)), (.45, (-52, -18, 0)), (.6, (-46, -18, 0)), (.9, (-14, 0, 6))],
        'arm_l': [(0, (-14, 0, -6)), (.3, (-30, 0, -20)), (.9, (-14, 0, -6))], 'fore_r': [(0, (-16, 0, 0)), (.3, (-50, 0, 0)), (.45, (-6, 0, 0)), (.9, (-16, 0, 0))], 'fore_l': [(0, (-16, 0, 0))]})


def bath_towel():
    """Folded, still warm, and with the stripe."""
    rng, img = np.random.default_rng(12), np.zeros((16, 16, 4), np.uint8)
    for y in range(4, 13):
        for x in range(2, 14):
            fold = (y - 4) % 3
            v = 4.2 - fold * 1.2 - (x - 2) * .06 + rng.normal(0, .35)
            ink = MUSTARD[2 if fold == 0 else 1 if fold == 1 else 0] if x in (4, 5) else CLOTH[int(np.clip(round(v), 0, 5))]
            img[y, x] = C(ink)
    for y, x in ((4, 2), (4, 13), (12, 13), (7, 13), (10, 13)):
        img[y, x] = 0
    return Image.fromarray(img)


def porters_globe():
    """A small one, from his tray. Somebody ought to stand on that stand."""
    rng, img = np.random.default_rng(14), np.zeros((16, 16, 4), np.uint8)
    for y in range(1, 12):
        for x in range(2, 14):
            far = math.hypot(x - 7.5, y - 6)
            if far < 5.6:
                rim = far > 4.6
                v = 1.6 + (12 - y) * .22 + rng.normal(0, .3)
                img[y, x] = (*PANE[int(np.clip(round(v + (1 if rim else 0)), 0, 5))][:3], 215 if rim else 130)
    for y in range(9, 11):
        for x in range(4, 12):
            if img[y, x, 3] and (y == 10 or 5 < x < 10):
                img[y, x] = C(SNOW[int(rng.integers(1, 5))])
    img[8, 7], img[8, 8] = C(WOOD[4]), C(WOOD[3])
    for x, y in ((5, 5), (9, 4), (10, 7), (6, 7), (8, 6)):
        img[y, x] = C(SNOW[4])
    for x, y in ((5, 3), (4, 4)):
        img[y, x] = (*PANE[5][:3], 235)
    for y, (a, b) in ((11, (4, 12)), (12, (3, 13)), (13, (3, 13)), (14, (4, 12))):
        for x in range(a, b):
            img[y, x] = C(BRASS[int(rng.integers(2, 5))] if y == 11 else WOOD[int(np.clip(5 - (y - 12) * 1.4 - (x - 3) * .12 + rng.normal(0, .5), 0, 6))])
    return Image.fromarray(img)


CREATURES = {
    'snow_macaque': dict(
        name='Snow Macaque', rig=snow_macaque,
        voice={'ambient': ('Snow Macaque coos', loan('entity.panda.ambient', .7, 1.5), loan('entity.parrot.imitate.witch', .35, .8)), 'hurt': ('Snow Macaque hurts', loan('entity.panda.hurt', .7, 1.5)), 'death': ('Snow Macaque dies', loan('entity.panda.death', .7, 1.4))},
        sounds={'fold': ('A towel is folded', loan('block.wool.place', .8, 1.1)), 'dip': ('A toe goes into the water', loan('entity.generic.swim', .3, 1.8)), 'in': ('Snow Macaque gets into the bath', loan('entity.generic.splash', .45, 1.2)), 'sigh': ('Snow Macaque sighs', loan('entity.panda.eat', .3, .5), loan('entity.camel.sit', .4, 1.5)),
                'steal': ('A towel changes hands', loan('block.wool.hit', .9, 1.4)), 'huh': ('Snow Macaque misses something', loan('entity.panda.worried_ambient', .8, 1.5)), 'throw': ('Snowball flies', loan('entity.snowball.throw', .5, .9)), 'smack': ('Snow lands on somebody', loan('block.snow.break', 1, .8)),
                'shake': ('Snow Macaque shakes itself', loan('entity.wolf.shake', .7, 1.1))},
        loot=[drop('minecraft:sweet_berries', 0, 2), drop('minecraft:leather', 0, 1)],
        egg=('#b5a591', [('#9c8b78', 7), ('#ccbfad', 4)], ([
            '................', '................', '.....tttttt.....', '.....tyttyt.....', '.....tttttt.....', '................', '.....ssssss.....', '.....sksskss....', '....sssssss.....', '.....ssnnss.....',
            '......ssss......', '................', '................', '................', '................', '................'], dict(t=CLOTH[4], y=MUSTARD[1], s=SKIN[3], k='#2c2222', n=SKIN[0])))),
    'globebearer': dict(
        name='Globebearer', rig=globebearer,
        voice={'ambient': ('Globebearer rustles', loan('block.azalea_leaves.step', 1, .6), loan('entity.stray.ambient', .5, .6)), 'hurt': ('Globebearer cracks', loan('block.glass.hit', 1, .6), loan('entity.stray.hurt', .5, .7)), 'death': ('Globebearer sets down his load', loan('entity.stray.death', .7, .6), loan('block.glass.break', .7, .6))},
        sounds={'hoist': ('Something heavy is lifted', loan('entity.iron_golem.repair', .5, .6), loan('block.wooden_trapdoor.open', .9, .6)), 'throw': ('Globebearer lets go of it', loan('entity.snow_golem.shoot', 1, .5)), 'shake': ('A snow globe is shaken', loan('block.powder_snow.fall', 1, .7), loan('block.glass.step', 1, .6)),
                'grow': ('Water freezes to glass', loan('block.glass.place', .8, .6), loan('block.amethyst_block.chime', .8, .6)), 'step': ('Straw boots tread', loan('block.grass.step', .7, .7))},
        loot=[drop('minecraft:snowball', 1, 4), drop('minecraft:glass', 0, 1), drop('porters_globe', 1, 1, chance=.08)],
        spawns=(100, 1, 1), fear=8, tags=['minecraft:undead', 'frostbound:frost_legion'],
        egg=('#94866b', [('#7c6f57', 7), ('#aa9d82', 4)], ([
            '................', '......gggg......', '....ggwwgggg....', '....gwgggggg....', '...gggggsgggg...', '...ggsggggggg...', '...ggggggsggg...', '...gsggwwggsg...', '....ggwwwwgg....', '....wwwwwwww....',
            '....bbbbbbbb....', '...dddddddddd...', '...dddddddddd...', '................', '................', '................'], dict(g=PANE[2], w=SNOW[4], s=SNOW[3], b=BRASS[3], d=WOOD[4])))),
}
ITEMS = {
    'bath_towel': dict(name='Bath Towel', picture=bath_towel, desc='The good one, with the stripe'),
    'porters_globe': dict(name="Porter's Globe", picture=porters_globe, desc='Nobody stands in it'),
}
WORDS = {'entity.frostbound.snow_globe': 'Snow Globe', 'subtitles.frostbound.entity.snow_globe.land': 'A snow globe closes', 'subtitles.frostbound.entity.snow_globe.crack': 'Glass cracks', 'subtitles.frostbound.entity.snow_globe.shatter': 'A snow globe breaks'}
SEEN = dict(id='the_good_towel', title='The Good Towel', text='Watch a Snow Macaque take a bath, and somebody take the towel', icon='bath_towel')
TESTS = {'wild_snowglobe_bath_alone': 1500, 'wild_snowglobe_bath_pair': 2400, 'wild_snowglobe_bath_no_water': 200, 'wild_snowglobe_bath_no_way': 200, 'wild_snowglobe_bath_hurt': 1500, 'wild_snowglobe_catch': 500, 'wild_snowglobe_miss': 400, 'wild_snowglobe_roof': 400,
         'wild_snowglobe_outside': 500, 'wild_snowglobe_inside': 500, 'wild_snowglobe_time': 600, 'wild_snowglobe_dies': 500, 'wild_snowglobe_edge': 600,
         'wild_snowglobe_bath_walk_hurt': 300, 'wild_snowglobe_bath_towel': 1500, 'wild_snowglobe_bath_towel_dies': 1500, 'wild_snowglobe_bath_retake': 1500, 'wild_snowglobe_bath_drained': 1500, 'wild_snowglobe_bath_drained_rim': 500, 'wild_snowglobe_ground': 400, 'wild_snowglobe_laden': 200, 'wild_snowglobe_porters_globe': 500}


def make():
    snow_globe().bake().export(ASSETS)
    Image.fromarray(snow_globe(True).bake().texture).save(f'{ASSETS}/textures/entity/snow_globe_cracked.png')
    write(f'{ROOT}/tools/assets/sounds/wild_{LAND}_globe.json', {'entity.snow_globe.' + kind: {'subtitle': 'subtitles.frostbound.entity.snow_globe.' + kind, 'sounds': files} for kind, files in (
        ('land', [loan('block.glass.place', 1, .5), loan('block.wood.fall', 1, .6)]), ('crack', [loan('block.glass.hit', 1, .8)]), ('shatter', [loan('block.glass.break', 1, .7)]))})
