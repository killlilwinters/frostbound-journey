"""stained_glass_cathedral_glade: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py."""
import math

from wildkit import *

LAND = 'stained_glass_cathedral_glade'
NO, WHOLE, HOLD = (0, 0, 0), (1, 1, 1), 'hold_on_last_frame'
STILL = 'hold_on_last_frame'

# ------------------------------------------------------------------------------------------------- rose-window moth
LEAD = ramp('#443d4a', '#554d5b', n=3)
PANES = {'ruby': ramp('#8a4644', '#a55a55', '#ba746c', n=4), 'gold': ramp('#a08246', '#bf9d58', '#d4b878', n=4), 'emerald': ramp('#467a5e', '#5b9476', '#78ac8e', n=4),
         'amethyst': ramp('#68517f', '#806697', '#9a80ae', n=4), 'rose': ramp('#96556d', '#b06f87', '#c78c9e', n=4)}
FUR = ramp('#7d6a5c', '#9a8673', '#b9a78f', '#d3c4ab', n=6)
DUSK = ramp('#5b4b46', '#74625a', '#8c786c', n=4)
APEX, RADIUS = 9, 20                                                                     # the middle of the window lies this far before the middle of the moth; a wing reaches this far from there
GLASS = 168


def pane(s, t):
    """The window, seen from its middle: s along the moth, t across. One quarter of it is one moth. None is a hole, 'lead' a strip of lead, else which glass it is."""
    r, a = math.hypot(s, t), math.degrees(math.atan2(abs(t), s))
    if r > RADIUS or r < 5.6:
        return None
    if r > RADIUS - 1.05 or abs(r - 12.3) < .55 or r < 6.5:
        return 'lead'
    if t == s or abs(abs(t) - s * math.tan(math.radians(22.5))) < .5:
        return 'lead'
    if r < 12:                                                                            # the inner ring: eight long panes
        return 'gold' if a < 22.5 else 'rose'
    middle = 11.25 if a < 22.5 else 33.75
    d = math.hypot(s - 15.6 * math.cos(math.radians(middle)), abs(t) - 15.6 * math.sin(math.radians(middle)))
    if d < 2.5:
        return 'gold' if a > 22.5 else 'ruby'
    return 'emerald' if a < 22.5 else 'amethyst'


def wing(side, fore):
    """side -1 is its right. Painted flat, as it lies in the window."""
    def paint(f):
        lie = riglib._smooth(f.rng, f.d, f.w, 4)
        for row in range(f.d):
            for col in range(f.w):
                s, t = f.d - row - .5, side * (f.w - col - .5) if side < 0 else col + .5
                if abs(t) > s or t == -s or (abs(t) > s * math.tan(math.radians(22.5))) != fore:
                    continue
                what = pane(s, t)
                if what is None:
                    continue
                if what == 'lead':
                    f.top[row, col] = C(f.pick(LEAD))
                    continue
                glass = PANES[what]
                k = int(np.clip(round(1.3 + lie[row, col] * .8 + f.rng.normal(0, .35)), 0, 3))
                f.top[row, col] = (*C(glass[k])[:3], GLASS + 8 * k)
                if f.rng.random() < .035:                                                 # rime, where the lead is cold
                    f.top[row, col] = (*mix(glass[3], '#e6dfe2', .5)[:3], 205)
    return paint


def moth_fur(pal, bands=0):
    def paint(f):
        f.material(pal, grain=.8, fall=1.0, streak=.3)
        if bands:
            for side in (f.top, f.right, f.left):
                for y in range(side.shape[0]):
                    for x in range(side.shape[1]):
                        along = y if side is f.top else x if side is f.left else side.shape[1] - 1 - x
                        if along % bands == 1:
                            side[y, x] = mix(side[y, x], DUSK[1], .55)
    return paint


def rose_window_moth():
    """Its wings are a window with a body where the mullion is. Four of them make a whole one, heads together."""
    r = Rig('rose_window_moth', 128, seed=1401, visible=(4, 4))
    root = r.bone('root', pivot=(0, 4, 0))
    wheel = root.bone('wheel', (0, 4, -APEX))                                             # round this all four of them turn
    body = wheel.bone('body', (0, 4, 0))
    body.cube((-2, 2.2, -4), (4, 4, 5), moth_fur(FUR))                                    # a coat with a collar, one cannot see its neck
    body.cube((-2.5, 2.7, -4.4), (5, 4, 2), moth_fur(FUR[2:]), inflate=-.05)
    tail = body.bone('tail', (0, 4, 1))
    tail.cube((-1.5, 2.6, 1), (3, 3, 4), moth_fur(DUSK[1:] + FUR[1:3], 2))
    tail.cube((-1, 3.0, 5), (2, 2, 3), moth_fur(DUSK[1:] + FUR[1:2], 2))
    head = body.bone('head', (0, 4, -4))

    def face(f):
        f.material(FUR[1:5], grain=.6, fall=.7)
        for side, x in ((f.right, 2), (f.left, 0)):
            side[1, x] = side[2, x] = C('#241c20')
        f.front[2, 0] = f.front[2, -1] = C('#241c20')
        f.front[3, 1:-1] = [C(DUSK[1])] * (f.w - 2)
    head.cube((-2, 2.4, -7), (4, 4, 3), face, inflate=-.1)
    for side, sx in (('r', -1), ('l', 1)):
        horn = head.bone(f'feeler_{side}', (sx * 1.2, 6, -6.4), (-34, sx * -26, 0))

        def comb(f, sx=sx):
            for y in range(f.d):
                f.top[y, 1] = C(DUSK[1])
                if y < f.d - 1:
                    f.top[y, 0] = f.top[y, 2] = C(f.pick(FUR[1:4])) if y % 2 == 0 else C(f.pick(DUSK[1:3]))
            f.top[0, 0] = f.top[0, 2] = 0
        horn.cube((sx * 1.2 - 1.5, 6, -12), (3, 0, 6), comb)
        fore = body.bone(f'fore_{side}', (sx * 1.8, 5.6, -3))
        fore.cube((-15 if sx < 0 else 0, 5.75, -APEX), (15, 0, RADIUS), wing(sx, True))
        hind = body.bone(f'hind_{side}', (sx * 1.6, 5.4, 0))
        hind.cube((-9 if sx < 0 else 0, 5.45, -APEX), (9, 0, RADIUS), wing(sx, False))
        for k, z in enumerate((-3.4, -1.6, .2)):
            leg = body.bone(f'leg_{k}{side}', (sx * 1.4, 2.6, z + .5), (0, 0, sx * -14))
            leg.cube((sx * 1.4 - .5, .1, z), (1, 3, 1), lambda f: f.material(DUSK, grain=.5), share='leg', inflate=-.08)
    moves_of_the_moth(r)
    return r


def open_wings(a, *keys):
    """keys: (second, how far up, how far spread). Spread 0 is flat as in the window; 1 as when it flies."""
    for side, sx in (('r', 1), ('l', -1)):
        a.rot(f'fore_{side}', *[(t, (0, sx * 34 * spread, sx * up)) for t, up, spread in keys])
        a.rot(f'hind_{side}', *[(t, (0, sx * 9 * spread, sx * up * .8)) for t, up, spread in keys])
    return a


def feelers(a, *keys):
    """How far they are laid back over the wings, 0 to 1."""
    for side, sx in (('r', -1), ('l', 1)):
        a.rot(f'feeler_{side}', *[(t, (-116 * how, sx * -10 * how, 0)) for t, how in keys])
    return a


def tuck(a, *keys):
    """Its legs: 0 as when it flies, 1 flat under the body, so that from the front there is only glass and fur."""
    for side in 'rl':
        for k in range(3):
            a.rot(f'leg_{k}{side}', *[(t, (38 + 40 * how, 0, 0)) for t, how in keys])
    return a


def flutter(a, start, end, beat=.1, top=58, low=-26):
    keys, t, up = [], start, True
    while t < end - 1e-6:
        keys.append((round(t, 3), top if up else low, 1))
        t, up = t + beat, not up
    return keys


def moves_of_the_moth(r):
    a = r.anim('misc.idle', 4.0, True)                                                    # it sits, and lets the glass breathe
    for side, sx in (('r', 1), ('l', -1)):
        a.wave(f'fore_{side}', (0, 0, sx * 12), base=(0, sx * 14, sx * 34)).wave(f'hind_{side}', (0, 0, sx * 10), base=(0, sx * 3, sx * 27), phase=-.04)
        a.wave(f'feeler_{side}', (5, sx * 4, 0), phase=.2 if sx > 0 else .35)
    a.wave('tail', (4, 0, 0), phase=.1)
    a = r.anim('misc.fly', .4, True)
    for side, sx in (('r', 1), ('l', -1)):
        a.wave(f'fore_{side}', (0, 0, sx * 44), base=(0, sx * 34, sx * 14)).wave(f'hind_{side}', (0, 0, sx * 34), base=(0, sx * 9, sx * 10), phase=-.12)
        a.wave(f'feeler_{side}', (6, 0, 0), phase=.3)
        for k in range(3):
            a.wave(f'leg_{k}{side}', (4, 0, 0), base=(38, 0, 0), phase=.1 * k)
    a.wave('body', (3, 0, 0), base=(-6, 0, 0), phase=.5).wave('root', (0, 1.1, 0), channel='position', phase=.5).wave('tail', (6, 0, 0), base=(12, 0, 0), phase=.25)
    r.anims['misc.wait'] = a.__class__(r, 'misc.wait', .4, True)
    r.anims['misc.wait'].tracks = a.tracks

    for k in range(4):
        roll = 90 * k if k < 3 else -90
        flat = (90, 0, roll)
        # into its place: it swings up into the plane, lays the wings down and it clicks
        if k < 3:
            a = r.anim(f'window.enter_{k}', 1.0, HOLD)
            a.rot('root', (0, NO), (.12, (-12, 0, 0)), (.56, (90, 0, roll)), (.66, (90, 0, roll + 4)), (.75, flat), (1, flat))
            a.pos('root', (0, NO), (.3, (0, 0, -5)), (.56, (0, 0, -3)), (.75, NO), (1, NO))
            open_wings(a, *flutter(a, 0, .5), (.58, 34, .7), (.72, -5, -.02), (.82, 2, 0), (1, 0, 0))
            feelers(a, (0, 0), (.6, 0), (.85, 1), (1, 1))
            tuck(a, (0, 0), (.4, 1), (1, 1))
        else:
            # the last one has it the wrong way round. It is very sure of itself: once, and once more, harder. Then it notices that it is looking at the edge
            a = r.anim('window.wrong', 4.0, HOLD)
            back = roll + 180
            a.rot('root', (0, NO), (.12, (-12, 0, 0)), (.56, (90, 0, back)), (.66, (90, 0, back + 5)), (.75, (90, 0, back + 3)), (1.0, (84, 0, back + 9)), (1.14, (84, 0, back + 9)), (1.28, (90, 0, back - 5)), (1.42, (90, 0, back - 3)),
                  (2.55, (90, 0, back - 3)), (2.72, (80, 0, back + 6)), (3.26, (84, 0, roll - 4)), (3.45, flat), (4, flat))
            a.pos('root', (0, NO), (.3, (-3, 0, -7)), (.56, (-3, 0, -5)), (.75, (-2.6, 0, -3.4)), (1.0, (-5, 0, -7)), (1.14, (-5, 0, -7)), (1.28, (-2, 0, -3.2)), (1.42, (-2.6, 0, -3.4)),
                  (2.55, (-2.6, 0, -3.4)), (2.75, (-7, 0, -8)), (3.2, (-5, 0, -7)), (3.45, NO), (4, NO))
            open_wings(a, *flutter(a, 0, .5), (.58, 34, .7), (.72, -4, 0), (.82, 1, 0), (.98, 16, .1), (1.14, 16, .1), (1.28, -4, 0), (1.36, 3, 0), (1.44, 0, 0), (2.5, 0, 0), (2.62, 30, .6),
                       *[(t, u, .8) for t, u, _ in flutter(a, 2.7, 3.2)], (3.28, 24, .4), (3.42, -4, 0), (3.52, 2, 0), (4, 0, 0))
            feelers(a, (0, 0), (.6, 0), (.85, 1), (1.5, 1), (1.66, 0), (1.76, .25), (1.86, 0), (3.3, 0), (3.6, 1), (4, 1))
            tuck(a, (0, 0), (.4, 1), (4, 1))
            a.rot('head', (0, NO), (1.5, NO), (1.66, (-6, 34, 0)), (1.92, (-6, 34, 0)), (2.08, (-6, -34, 0)), (2.34, (-6, -34, 0)), (2.48, (-20, 0, 0)), (3.0, NO), (4, NO))
        a = r.anim(f'window.hold_{k}', 2.0, True)
        a.rot('root', (0, flat), (2, flat)).wave('fore_r', (0, 0, .8)).wave('fore_l', (0, 0, -.8), phase=.05).wave('tail', (0, 5, 0), phase=.23 * k)
        feelers(a, (0, 1), (2, 1))
        tuck(a, (0, 1), (2, 1))
        if k < 3:                                                                         # the other three look at it, one after the other, then at each other, and say nothing
            a = r.anim(f'window.stare_{k}', 4.0, HOLD)
            a.rot('root', (0, flat), (4, flat))
            open_wings(a, (0, 0, 0), (.74, 0, 0), (.79, 5, 0), (.9, 0, 0), (1.27, 0, 0), (1.32, 7, 0), (1.45, 0, 0), (3.44, 0, 0), (3.5, 5, 0), (3.64, 0, 0), (4, 0, 0))
            toward = {0: -40, 1: 0, 2: 40}[k]
            late = k * .13
            feelers(a, (0, 1), (.8 + late, 1), (1.0 + late, .3), (3.5, .3), (3.8, 1), (4, 1))
            tuck(a, (0, 1), (4, 1))
            a.rot('head', (0, NO), (.85 + late, NO), (1.05 + late, (-24, toward, 0)), (1.95 + late, (-24, toward, 0)), (2.1 + late, (-20, -toward * .5, 0)), (2.3 + late, (-20, -toward * .5, 0)), (2.45 + late, (-24, toward, 0)),
                  (3.35, (-24, toward, 0)), (3.7, NO), (4, NO))
        a = r.anim(f'window.shine_{k}', 7.0, HOLD)                                        # and now the light comes through, and the whole window goes round once
        a.rot('root', (0, flat), (7, flat)).rot('wheel', (0, NO), (.7, NO), (6.1, (0, 360, 0)), (7, (0, 360, 0)))
        open_wings(a, (0, 0, 0), (.15, -3, 0), (.4, 0, 0), (7, 0, 0))
        feelers(a, (0, 1), (7, 1))
        tuck(a, (0, 1), (7, 1))
        a = r.anim(f'window.leave_{k}', .8, HOLD)
        a.rot('root', (0, flat), (.12, (94, 0, roll)), (.66, (-8, 0, 0)), (.8, NO))
        a.pos('root', (0, NO), (.3, (0, 0, -7)), (.8, NO))
        open_wings(a, (0, 0, 0), *flutter(a, .1, .8), (.8, 14, 1))
        feelers(a, (0, 1), (.3, 0), (.8, 0))
        tuck(a, (0, 1), (.3, 1), (.8, 0))

    # nobody else is there. It opens the wings to the light and turns until something colored falls on the snow
    a = r.anim('solo.spread', 5.0, HOLD)
    a.rot('root', (0, NO), (.5, (-14, 0, 0)), (.9, (62, 0, 0)), (1.1, (56, 0, 0)), (1.6, (58, -26, 0)), (2.4, (58, -26, 0)), (3.1, (58, 24, 0)), (3.7, (58, 8, 0)), (5, (58, 8, 0)))
    a.pos('root', (0, NO), (.5, (0, -.4, 0)), (.9, (0, 5.4, 1)), (5, (0, 5, 1)))
    open_wings(a, (0, 12, .3), (.5, 40, .4), (.95, -4, .0), (1.15, 2, 0), (1.4, 0, 0), (3.9, 0, 0), (4.1, -4, -.03), (4.4, 0, 0), (5, 0, 0))
    a.rot('head', (0, NO), (3.7, (-10, 0, 0)), (4.1, (-34, 0, 0)), (5, (-34, 0, 0)))
    # and a flake comes down on the best pane
    a = r.anim('solo.flake', 3.0, HOLD)
    a.rot('root', (0, (58, 8, 0)), (1.5, (58, 8, 0)), (1.62, (50, 8, 0)), (1.7, (62, 8, 0)), (2.3, (58, 8, 0)), (2.7, (-6, 0, 0)), (3, NO))
    a.pos('root', (0, (0, 5, 1)), (2.3, (0, 5, 1)), (2.7, (0, -.3, 0)), (3, NO))
    a.rot('head', (0, (-34, 0, 0)), (.5, (-34, 0, 0)), (.72, (-12, 42, 0)), (1.45, (-12, 42, 0)), (1.6, (12, 0, 0)), (3, NO))
    shiver = [(1.5 + .06 * k, 14 if k % 2 else -8, .1) for k in range(12)]
    open_wings(a, (0, 0, 0), (1.44, 0, 0), *shiver, (2.4, 0, 0), (2.7, 34, .5), (3, 12, .3))


# ---------------------------------------------------------------------------------------------------- the downspout
STONE = ramp('#50534c', '#64675d', '#787b70', '#8c9083', '#9ea294', n=8)
DEEP = ramp('#15171a', '#22262a', '#30353a', n=3)
MOSS = ramp('#4c5a34', '#5e6f40', '#70804c', n=3)
SOOT = ramp('#393a38', '#474944', n=3)
RIME = ramp('#93a4a6', '#b3c2c2', '#cfdad8', '#e4ebe8', n=5)
THROAT = ramp('#6f929b', '#8fb0b5', '#b2cdce', '#d2e4e2', n=5)


def carved(moss=.5, rime=.4, wet=False):
    """The stone of the abbey after four hundred years of rain: grain, soot where the water never ran, moss where it stood."""
    def paint(f):
        f.material(STONE[1:7], grain=.95, fall=1.0, streak=.25)
        for side in f.sides():
            h, w = side.shape[:2]
            grow, dark = riglib._smooth(f.rng, h, w, 3), riglib._smooth(f.rng, h, w, 4)
            for y in range(h):
                for x in range(w):
                    if dark[y, x] > .75:
                        side[y, x] = mix(side[y, x], f.pick(SOOT), .5)
                    if grow[y, x] + moss * (.5 + y / max(1, h)) > 1.35:
                        side[y, x] = mix(side[y, x], f.pick(MOSS), .7)
        lie = riglib._smooth(f.rng, f.d, f.w, 3)
        for y in range(f.d):
            for x in range(f.w):
                f.top[y, x] = mix(f.top[y, x], f.pick(RIME[1:4]), float(np.clip(rime + lie[y, x] * .45, 0, .85)))
        for side in f.sides():
            for x in range(side.shape[1]):
                if f.rng.random() < rime:
                    side[0, x] = mix(side[0, x], f.pick(RIME[1:3]), .5)
        if wet:
            f.front[:, f.w // 2 - 1:f.w // 2 + 1] = [[mix(p, SOOT[0], .45) for p in row] for row in f.front[:, f.w // 2 - 1:f.w // 2 + 1]]
    return paint


def spout_ice(f):
    f.material(THROAT[1:], grain=.6, fall=-.9).alpha(190)


def claws(f):
    carved(.2, .2)(f)
    for x in range(1, f.w, 2):
        f.front[:, x] = [mix(p, SOOT[0], .6) for p in f.front[:, x]]
        f.top[-1, x] = mix(f.top[-1, x], SOOT[0], .5)


def downspout():
    """It crouches as the masons have set it down, neck stretched out over the edge. It was made to spit what the roof could not hold."""
    r = Rig('downspout', 128, seed=1402, visible=(5, 4))
    root = r.bone('root')
    # what has come down with it when it lies on the ground: the piece of cornice it was carved on
    rubble = root.bone('rubble', (0, 0, 0), (3, 6, -4))
    rubble.cube((-7, -3, -6), (14, 4, 14), carved(1.0, .8))
    rubble.cube((5, -2, -9), (5, 3, 4), carved(1.0, .8), rot=(0, 24, 8), pivot=(7, -1, -7))
    body = root.bone('body', (0, 4, 4))
    body.cube((-4, 3, -1), (8, 9, 8), carved(.5, .5), rot=(-16, 0, 0), pivot=(0, 4, 4))
    chest = body.bone('chest', (0, 9, 0))
    chest.cube((-4.5, 7, -6), (9, 8, 8), carved(.35, .6, True))
    chest.cube((-1, 14.6, -4), (2, 2, 3), carved(.2, .7), share='spine')
    body.cube((-1, 13.4, 2), (2, 2, 3), carved(.2, .7), share='spine', rot=(-22, 0, 0), pivot=(0, 13, 3))
    for side, sx in (('r', -1), ('l', 1)):
        leg = root.bone(f'leg_h{side}', (sx * 5, 8, 4))
        leg.cube((sx * 5.2 - 2, 2, 0), (4, 8, 7), carved(.7, .4), mirror=sx > 0, share='thigh')
        leg.cube((sx * 5.6 - 2, 0, -3), (4, 2, 8), claws, mirror=sx > 0, share='paw_h', inflate=.02)
        arm = root.bone(f'leg_f{side}', (sx * 4.4, 12, -4))
        arm.cube((sx * 4.9 - 1.5, 6, -5.5), (3, 7, 4), carved(.3, .5), mirror=sx > 0, share='arm')
        arm.cube((sx * 4.9 - 1.5, 1, -6.6), (3, 6, 3), carved(.4, .1), mirror=sx > 0, share='forearm', inflate=-.1)
        arm.cube((sx * 4.9 - 2, -.6, -9), (4, 2, 5), claws, mirror=sx > 0, share='paw_f')
        wing_ = chest.bone(f'wing_{side}', (sx * 3.6, 14, 0), (24, sx * 16, sx * -10))
        wing_.cube((sx * 4 - .5, 7, .5), (1, 10, 9), stone_wing, mirror=sx > 0, share='wing')
        wing_.cube((sx * 4 - 1, 15.4, -.5), (2, 2, 11), carved(.2, .8), mirror=sx > 0, share='bone')
    tail = body.bone('tail', (0, 4, 7), (-10, 0, 0))
    tail.cube((-1.5, 2.4, 6), (3, 3, 6), carved(.6, .5))
    tip = tail.bone('tail_tip', (0, 3.5, 12), (0, -58, 0))
    tip.cube((-1, 2.7, 11.4), (2, 2, 6), carved(.5, .5))
    neck = chest.bone('neck', (0, 12, -5), (6, 0, 0))
    neck.cube((-2.5, 9.4, -13), (5, 5, 9), carved(.2, .7))
    throat = neck.bone('throat', (0, 9.6, -8))
    throat.cube((-2.5, 8.2, -11.4), (5, 3, 7), carved(.3, 0), inflate=.12)
    head = neck.bone('head', (0, 12, -12), (-8, 0, 0))
    head.cube((-3.5, 10, -17), (7, 5, 6), skull)
    head.cube((-4, 13.9, -17.6), (8, 2, 3), carved(.1, .8))                                # the brow: that it looks angry is the masons' doing
    head.cube((-2.5, 10.4, -22), (5, 3, 5), snout)
    jaw = head.bone('jaw', (0, 10.4, -15), (24, 0, 0))
    jaw.cube((-2.5, 8.4, -21.4), (5, 2, 7), lambda f: (carved(.5, 0)(f), dark_top(f)))
    for side, sx, tall in (('r', -1, 5), ('l', 1, 3)):                                     # one of its horns has been lost
        horn = head.bone(f'horn_{side}', (sx * 3, 14.4, -12.6), (-34, 0, sx * 16))
        horn.cube((sx * 3 - 1, 14, -13.6), (2, tall, 2), carved(.1, .5))
        ear = head.bone(f'ear_{side}', (sx * 3.5, 12.6, -12.5), (0, sx * -24, sx * 12))
        ear.cube((sx * 5 - 1.5, 11.6, -13), (3, 3, 1), carved(.2, .3), mirror=sx > 0, share='ear')
        head.bone(f'glare_{side}', (sx * 2, 12.8, -17)).cube((sx * 2 - .5, 12.3, -17.25), (1, 1, 1), lambda f: f.flat('#cfe6e2').glow_all(), share='glare', inflate=-.2)
    # what it has in its throat, and what has run over its lip and never came down
    ice = head.bone('ice', (0, 10.6, -18))
    ice.cube((-1.5, 9.4, -21), (3, 2, 7), spout_ice)
    lip = jaw.bone('lip', (0, 9.4, -21))
    for k, (x, z, long, wide) in enumerate(((-1.8, -21.3, 3, 1), (.1, -21.7, 6, 2), (1.9, -21.2, 4, 1))):
        lip.cube((x - wide / 2, 9 - long + 2, z - .5), (wide, long - 2, 1), spout_ice, share=f'lip_{long}')
        lip.cube((x - .5, 9 - long, z - .5), (1, 2, 1), spout_ice, inflate=-.18, share='point')
    for k, (x, z, long) in enumerate(((-3.6, -4.8, 3), (3.5, -4.4, 4), (-2.2, -5.6, 2))):
        chest.cube((x - .5, 7.2 - long, z - .5), (1, long, 1), spout_ice, share=f'belly_{long}', inflate=-.12)
    jet = head.bone('jet', (0, 11, -21), (14, 0, 0))                                      # only for pictures: in the game it goes where it is aimed at
    jet.cube((-1, 10, -29), (2, 2, 8), lambda f: f.material(THROAT[2:], grain=.7).alpha(170))
    moves_of_the_downspout(r)
    return r


def stone_wing(f):
    carved(.4, .3)(f)
    for side, flip in ((f.right, True), (f.left, False)):
        h, w = side.shape[:2]
        for x in range(w):
            z = w - 1 - x if flip else x                                                   # 0 at the shoulder
            cut = [0, 0, 1, 0, 1, 2, 1, 3, 4][z]
            if cut:
                side[h - cut:, x] = 0
            if z in (3, 6):
                side[:h - cut, x] = [mix(p, STONE[7], .35) for p in side[:h - cut, x]]
            elif z in (4, 7):
                side[:h - cut, x] = [mix(p, SOOT[0], .4) for p in side[:h - cut, x]]
    f.bottom[:] = 0
    f.back[-4:] = 0


def skull(f):
    carved(.15, .6)(f)
    f.stamp('front', 1, 1, ['dd.dd', 'dd.dd'], dict(d=DEEP[0]))
    f.stamp('front', 1, 3, ['s...s'], dict(s=SOOT[0]))


def snout(f):
    carved(.1, .5)(f)
    f.front[1:, 1:-1] = [[C(f.pick(DEEP[:2])) for _ in range(f.w - 2)] for _ in range(f.h - 1)]
    f.stamp('front', 0, 0, ['.d.d.'], dict(d=SOOT[0]))
    f.bottom[:] = [[C(f.pick(DEEP)) for _ in range(f.w)] for _ in range(f.d)]


def dark_top(f):
    f.top[:] = [[C(f.pick(DEEP)) for _ in range(f.w)] for _ in range(f.d)]
    f.front[0, 1:-1] = [C(DEEP[1])] * (f.w - 2)


def moves_of_the_downspout(r):
    def act(name, long, loop=HOLD, awake=True, jet=()):
        a = r.anim(name, long, loop)
        for side in 'rl':
            a.scale(f'glare_{side}', (0, WHOLE if awake else NO), (long, WHOLE if awake else NO))
        a.scale('jet', *(jet or ((0, NO), (long, NO))))
        return a

    def shuffles(a, start, end):
        step = (end - start) / 4
        for k, (paw, x) in enumerate((('leg_fr', -20), ('leg_hl', 12), ('leg_fl', -20), ('leg_hr', 12))):
            t = start + step * k
            a.rot(paw, (0, NO), (t, NO), (t + step * .5, (x, 0, 0)), (t + step, NO), (a.length, NO)).pos(paw, (0, NO), (t, NO), (t + step * .5, (0, 1.3, 0)), (t + step, NO), (a.length, NO))

    act('misc.sit', 2.0, True, awake=False)                                               # not a breath
    a = act('misc.idle', 3.0, True)
    a.wave('chest', (1.6, 0, 0)).wave('neck', (3, 0, 0), phase=.1).wave('head', (-2, 0, 0), phase=.2).wave('tail', (0, 6, 0)).wave('tail_tip', (0, 10, 0), phase=.15).wave('wing_r', (0, 0, 2)).wave('wing_l', (0, 0, -2))
    a.wave('jaw', (2, 0, 0), phase=.3)

    # stone does not wake up. It grinds
    a = r.anim('misc.wake', 1.2, HOLD)
    for side in 'rl':
        a.scale(f'glare_{side}', (0, NO), (.5, NO), (.6, WHOLE), (1.2, WHOLE))
    a.scale('jet', (0, NO), (1.2, NO))
    a.rot('neck', (0, NO), (.35, NO), (.42, (0, 13, 0)), (.62, (0, 13, 0)), (.7, (0, -14, 0)), (.9, (0, -14, 0)), (1.0, (-6, 0, 0)), (1.2, NO))
    a.rot('head', (0, NO), (.42, (0, 8, 0)), (.62, (0, 8, 0)), (.7, (0, -10, 0)), (.9, (0, -10, 0)), (1.0, (-10, 0, 0)), (1.2, NO))
    a.rot('wing_r', (0, NO), (.8, NO), (.92, (0, 26, 18)), (1.2, NO)).rot('wing_l', (0, NO), (.8, NO), (.92, (0, -26, -18)), (1.2, NO))
    shuffles(a, .64, 1.2)                                                                 # now it turns round to whoever is there, one paw after the other

    # it fills up. The neck goes back, the throat grows, and something gurgles that has been frozen for a long time
    a = act('attack.swell', 1.6)
    shuffles(a, .04, .72)
    a.rot('chest', (0, NO), (.4, (-10, 0, 0)), (1.44, (-18, 0, 0)), (1.6, (-10, 0, 0))).rot('neck', (0, NO), (.4, (-26, 0, 0)), (1.0, (-34, 0, 0)), (1.44, (-44, 0, 0)), (1.6, (-28, 0, 0)))
    a.rot('head', (0, NO), (.4, (16, 0, 0)), (1.44, (30, 0, 0)), (1.6, (20, 0, 0))).rot('jaw', (0, NO), (.4, (-20, 0, 0)), (1.44, (-22, 0, 0)), (1.6, (-10, 0, 0)))
    a.scale('throat', (0, WHOLE), (.5, (1.25, 1.3, 1.05)), (.7, (1.15, 1.2, 1.05)), (1.0, (1.55, 1.7, 1.15)), (1.15, (1.42, 1.55, 1.15)), (1.6, (1.8, 2.1, 1.25)))
    a.rot('wing_r', (0, NO), (.5, (0, 34, 22)), (1.44, (0, 48, 30)), (1.6, (0, 38, 24))).rot('wing_l', (0, NO), (.5, (0, -34, -22)), (1.44, (0, -48, -30)), (1.6, (0, -38, -24))).rot('tail', (0, NO), (1.44, (-26, 0, 0)), (1.6, (-14, 0, 0)))

    # and spits: a thin hard jet that begins behind them, comes down the one side, goes back and comes down the other. The head goes with it
    a = act('attack.gutter', 1.4)
    a.rot('chest', (0, (-10, 0, 0)), (.14, (7, 0, 0)), (.24, (5, 0, 0)), (1.0, (5, 0, 0)), (1.4, (4, 0, 0)))
    side = [(.14, (6, 0, 0)), (.24, (1, -4, 0)), (.36, (3, -17, 0)), (.5, (4, -20, 0)), (.62, (0, 7, 0)), (.74, (2, 18, 0)), (.86, (4, 20, 0)), (1.02, (3, 18, 0))]
    a.rot('neck', (0, (-28, 0, 0)), *side, (1.4, (0, 0, 0))).rot('head', (0, (20, 0, 0)), (.14, (-7, 0, 0)), (.26, (-4, 0, 0)), (1.0, (-4, 0, 0)), (1.4, (-4, 0, 0))).rot('jaw', (0, (-10, 0, 0)), (.12, (15, 0, 0)), (1.0, (12, 0, 0)), (1.14, (-4, 0, 0)), (1.4, (2, 0, 0)))
    a.scale('throat', (0, (1.8, 2.1, 1.25)), (.2, (1.4, 1.5, 1.1)), (1.1, WHOLE), (1.4, WHOLE)).rot('wing_r', (0, (0, 38, 24)), (.2, (0, 6, 2)), (.34, (0, 13, 6)), (1.4, NO)).rot('wing_l', (0, (0, -38, -24)), (.2, (0, -6, -2)), (.34, (0, -13, -6)), (1.4, NO))
    a.rot('tail', (0, (-14, 0, 0)), (.2, (9, 0, 0)), (.5, (0, 10, 0)), (.8, (0, -10, 0)), (1.4, NO))

    # that was only the gutter. Now what goes through it
    a = act('attack.gulp', 1.0)
    a.rot('chest', (0, (4, 0, 0)), (.5, (-22, 0, 0)), (.84, (-28, 0, 0)), (1, (-18, 0, 0))).rot('neck', (0, NO), (.5, (-44, 0, 0)), (.84, (-54, 0, 0)), (1, (-36, 0, 0))).rot('head', (0, (-4, 0, 0)), (.5, (30, 0, 0)), (.84, (40, 0, 0)), (1, (28, 0, 0)))
    a.rot('jaw', (0, (2, 0, 0)), (.3, (-22, 0, 0)), (.84, (-22, 0, 0)), (1, (-10, 0, 0))).scale('throat', (0, WHOLE), (.3, (1.4, 1.5, 1.1)), (.42, (1.3, 1.4, 1.1)), (.7, (1.9, 2.2, 1.3)), (.8, (1.8, 2.1, 1.3)), (1, (2.2, 2.6, 1.4)))
    a.rot('wing_r', (0, NO), (.6, (0, 60, 40)), (.84, (0, 68, 48)), (1, (0, 50, 34))).rot('wing_l', (0, NO), (.6, (0, -60, -40)), (.84, (0, -68, -48)), (1, (0, -50, -34))).rot('tail', (0, NO), (.84, (-36, 0, 0)), (1, (-20, 0, 0)))
    a = act('attack.flush', 1.2)
    a.rot('chest', (0, (-18, 0, 0)), (.14, (14, 0, 0)), (.26, (10, 0, 0)), (.9, (10, 0, 0)), (1.2, NO)).rot('neck', (0, (-36, 0, 0)), (.14, (9, 0, 0)), *[(.22 + .08 * k, (4 + 2 * (k % 2), 1.5 if k % 2 else -1.5, 0)) for k in range(9)], (1.2, NO))
    a.rot('head', (0, (28, 0, 0)), (.14, (-12, 0, 0)), (.26, (-8, 0, 0)), (.9, (-8, 0, 0)), (1.2, NO)).rot('jaw', (0, (-10, 0, 0)), (.12, (24, 0, 0)), (.95, (20, 0, 0)), (1.2, NO))
    a.scale('throat', (0, (2.2, 2.6, 1.4)), (.12, (1.5, 1.6, 1.1)), (.9, WHOLE), (1.2, WHOLE)).rot('wing_r', (0, (0, 50, 34)), (.2, (0, 2, -4)), (.36, (0, 12, 4)), (1.2, NO)).rot('wing_l', (0, (0, -50, -34)), (.2, (0, -2, 4)), (.36, (0, -12, -4)), (1.2, NO))
    a.rot('tail', (0, (-20, 0, 0)), (.2, (13, 0, 0)), (1.2, NO))

    # somebody has stopped it up. It cannot spit, and it cannot swallow
    a = act('misc.choke', 3.2)
    gag = [(.25 + .32 * k, ((18, 6, 0) if k % 2 else (-34, -8, 0))) for k in range(8)]
    a.rot('neck', (0, (-34, 0, 0)), *gag, (2.9, (14, 0, 0)), (3.2, NO)).rot('head', (0, (26, 0, 0)), *[(t, (-x * .7, -y, 0)) for t, (x, y, _) in gag], (2.9, (-6, 0, 0)), (3.2, NO))
    a.rot('jaw', (0, (-14, 0, 0)), *[(t, (14 if k % 2 else -18, 0, 0)) for k, (t, _) in enumerate(gag)], (2.75, (26, 0, 0)), (3.2, NO))
    a.scale('throat', (0, (1.8, 2.1, 1.25)), *[(t, (2.1, 2.5, 1.3) if k % 2 else (1.7, 1.9, 1.25)) for k, (t, _) in enumerate(gag)], (2.7, (2.3, 2.7, 1.4)), (2.8, WHOLE), (3.2, WHOLE))
    a.rot('chest', (0, (-12, 0, 0)), *[(t, (6 if k % 2 else -8, 0, 0)) for k, (t, _) in enumerate(gag)], (2.9, (12, 0, 0)), (3.2, NO))

    # from the roof to the snow and back again. It is heavy, and it does not glide
    a = act('misc.leap', 1.0)
    a.rot('body', (0, NO), (.2, (14, 0, 0)), (.35, (-26, 0, 0)), (.7, (-6, 0, 0)), (.9, (12, 0, 0)), (1, (10, 0, 0)))
    for limb, back in (('leg_hr', 60), ('leg_hl', 60), ('leg_fr', -46), ('leg_fl', -46)):
        a.rot(limb, (0, NO), (.2, (-back * .2, 0, 0)), (.4, (back, 0, 0)), (.75, (back * .3, 0, 0)), (.92, (-back * .3, 0, 0)), (1, NO))
    beat = [(.2, -30), (.34, 74), (.46, 6), (.58, 74), (.7, 6), (.82, 60), (1, 10)]
    a.rot('wing_r', (0, NO), *[(t, (0, u, u * .6)) for t, u in beat]).rot('wing_l', (0, NO), *[(t, (0, -u, -u * .6)) for t, u in beat]).rot('neck', (0, NO), (.35, (12, 0, 0)), (1, NO)).rot('tail', (0, NO), (.4, (22, 0, 0)), (1, NO))
    a = act('attack.bite', .6)
    a.rot('neck', (0, NO), (.2, (-30, 0, 0)), (.32, (16, 0, 0)), (.6, NO)).rot('head', (0, NO), (.2, (22, 0, 0)), (.32, (-10, 0, 0)), (.6, NO)).rot('jaw', (0, NO), (.2, (26, 0, 0)), (.32, (-24, 0, 0)), (.6, NO))
    a.rot('chest', (0, NO), (.2, (-10, 0, 0)), (.32, (12, 0, 0)), (.6, NO))


CREATURES = {
    'rose_window_moth': dict(
        name='Rose-Window Moth', rig=rose_window_moth,
        voice={'ambient': ('Rose-Window Moth chimes', loan('block.amethyst_block.chime', .4, 1.5)), 'hurt': ('Rose-Window Moth hurts', loan('block.glass.hit', .7, 1.5)),
               'death': ('Rose-Window Moth dies', loan('block.glass.break', .6, 1.5))},
        sounds={'flap': ('Glass wings beat', loan('entity.phantom.flap', .2, 1.9)), 'click': ('A pane falls into place', loan('block.glass.place', 1, 1.3), loan('block.amethyst_block.hit', .8, 1.2)),
                'wrong': ('A pane does not fit', loan('block.glass.hit', 1, .7), loan('block.amethyst_block.hit', .6, .6)), 'shine': ('Light falls through a window', loan('block.amethyst_block.resonate', 1.4, .8)),
                'chord': ('A window rings', loan('block.note_block.chime', .7, 1)), 'shiver': ('Rose-Window Moth shivers', loan('block.amethyst_cluster.hit', .8, 1.6))},
        loot=[drop('glass_scale', 0, 2), drop('minecraft:string', 0, 1)],
        egg=('#cbbba2', [('#8c786c', 6), ('#e0d3bc', 6)], ([
            '................', '................', '.r............p.', '.rrg........gpp.', '.lrggl.ff.lggpl.', '..erglkffklgpe..', '..eelgmffmgpee..', '...lelmffmlel...', '...llemffmell...',
            '....llmffmll....', '......mffm......', '.......ff.......', '.......mm.......', '................', '................', '................'],
            dict(r='#96504e', g='#ab8d52', p='#745d8c', e='#52836a', l='#4c4552', f='#b9a78f', k='#241c20', m='#8c786c')))),
    'downspout': dict(
        name='Downspout', rig=downspout,
        voice={'ambient': ('Water runs in stone', loan('block.pointed_dripstone.drip_water', 1, .6)), 'hurt': ('Downspout chips', loan('block.stone.break', .8, .8)),
               'death': ('Downspout falls to pieces', loan('block.stone.break', 1.2, .5), loan('block.glass.break', .7, .6))},
        sounds={'drip': ('Something drips', loan('block.pointed_dripstone.drip_water', .9, 1)), 'wake': ('Stone grinds', loan('block.grindstone.use', .7, .5)),
                'swell': ('Downspout fills', loan('entity.strider.ambient', .8, .4), loan('block.bubble_column.upwards_ambient', 1.6, .6)), 'gulp': ('Downspout fills to the brim', loan('entity.strider.ambient', 1, .3)),
                'jet': ('A jet freezes', loan('entity.player.hurt_freeze', .8, .8), loan('item.bucket.empty_powder_snow', 1, 1.2)), 'wall': ('Ice grows', loan('block.glass.place', .9, .6)),
                'flush': ('Downspout pours', loan('entity.player.splash.high_speed', 1.2, .7)), 'choke': ('Downspout chokes', loan('entity.strider.hurt', 1, .4)), 'free': ('Downspout coughs it up', loan('entity.llama.spit', 1.2, .5)),
                'leap': ('Stone wings beat', loan('entity.ender_dragon.flap', .5, .6)), 'land': ('Stone lands', loan('entity.iron_golem.step', 1.2, .5), loan('block.stone.place', 1, .5)),
                'step': ('Downspout crawls', loan('block.stone.step', .8, .6)), 'melt': ('Ice melts', loan('block.fire.extinguish', .3, 1.6))},
        loot=[drop('cathedral_mossy_ashlar', 0, 2), drop('minecraft:packed_ice', 0, 1)],
        egg=('#787b70', [('#64675d', 7), ('#8c9083', 6), ('#5e6f40', 3)], ([
            '................', '................', '..s.............', '..ss....ww......', '.ssssss.www.....', '.sddssss.www....', 'ssssssssswww....', 'iddssssssssw....', '.isss.ssssss....', '.i....sssssss...',
            '.i....ss.sssss..', '......ss.ssssss.', '......ss..sss.s.', '.....sss.ssss...', '................', '................'],
            dict(s='#9ea294', w='#5b5e55', d='#15171a', i='#b2cdce'))),
        spawns=(60, 1, 1), fear=8),
}


def scale():
    """One pane, still in its lead. It is as thin as the wing it was."""
    rng, img = np.random.default_rng(1405), np.zeros((16, 16, 4), np.uint8)
    rows = ['................', '..........ll....', '........llppl...', '.......lppppl...', '......lppppppl..', '.....lggpppppl..', '.....lgggppppl..', '....lgggggppl...', '....leggggggl...', '...leeeggggl....', '...leeeeegl.....', '...leeeeel......', '...lleeel.......', '....llll........', '................', '................']
    tones = dict(p=ramp('#6d5684', '#8a739f', '#a793b8', n=5), g=ramp('#a58548', '#c0a263', '#d6bf88', n=5), e=ramp('#4a7a62', '#669880', '#8ab39e', n=5), l=ramp('#3e3844', '#575060', '#716a79', n=4))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '.':
                pal = tones[ch]
                k = int(np.clip((1 - (x + y) / 26) * (len(pal) - 1) + rng.normal(0, .7), 0, len(pal) - 1))
                img[y, x] = (*C(pal[k])[:3], 255 if ch == 'l' else 205)
    return Image.fromarray(img)


def named(key, item, chance):
    """Something ordinary with a name of its own. It turns up now and then."""
    pool = drop(item, 1, 1, chance=chance)
    pool['entries'][0]['modifier'] = [{'type': 'minecraft:set_name', 'target': 'item_name', 'name': {'translate': key}}, {'type': 'minecraft:set_lore', 'mode': 'append', 'lore': [{'translate': key + '.lore', 'color': 'gray', 'italic': True}]}]
    return pool


COIN = 'item.frostbound.coin_from_the_gutter'
CREATURES['downspout']['loot'].append(named(COIN, 'minecraft:gold_nugget', .08))
ITEMS = {'glass_scale': dict(name='Glass Scale', picture=scale, desc='It belongs in a window')}
WORDS = {COIN: 'Coin from the Gutter', COIN + '.lore': 'Somebody threw it up there for luck'}
TESTS = {'wild_cathedral_window': 1600, 'wild_cathedral_window_no_room': 200, 'wild_cathedral_window_hurt': 900, 'wild_cathedral_moth_alone': 700, 'wild_cathedral_spout_walls': 500, 'wild_cathedral_spout_turns': 300, 'wild_cathedral_spout_misses': 400,
         'wild_cathedral_spout_chokes': 500, 'wild_cathedral_spout_dies': 400, 'wild_cathedral_spout_torch': 400, 'wild_cathedral_spout_ledge': 1200,
         'wild_cathedral_window_built_in': 900, 'wild_cathedral_window_partner': 900, 'wild_cathedral_moth_snow_gone': 700, 'wild_cathedral_spout_ledge_gone': 500, 'wild_cathedral_spout_nobody': 400}
SEEN = dict(id='rose_window', title='The Missing Pane', text='Watch four moths put a window together', icon='illuminated_stained_glass_rose_mosaic')


def make():
    write(f'{DATA}/frostbound/recipe/illuminated_stained_glass_rose_mosaic_from_scales.json', {'type': 'minecraft:crafting_shaped', 'category': 'building', 'group': 'illuminated_stained_glass', 'pattern': ['SS', 'SS'],
          'key': {'S': 'frostbound:glass_scale'}, 'result': {'id': 'frostbound:illuminated_stained_glass_rose_mosaic', 'count': 1}})
