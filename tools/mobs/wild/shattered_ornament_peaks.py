"""shattered_ornament_peaks: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py.

The Bauble Hermit lives in a glass bauble as other crabs live in snail shells. The Shattered is a glazier's man who was sent up here for blue glass and stayed."""
from wildkit import *

LAND = 'shattered_ornament_peaks'


def still(a, bone, *keys, channel='rot'):
    """Keys for something that is to stay as it is until the end of the act."""
    last = keys[-1]
    return getattr(a, channel)(bone, *keys, *([(a.length, last[1])] if last[0] < a.length else []))


# --------------------------------------------------------------------------------------------------- bauble hermit
# base and band of each kind. No blue one: on the snow, next to a red one, it would be somebody's flag.
BAUBLES = {
    'gold': (ramp('#a8842f', '#cda644', '#e2c266', n=4), ramp('#b9702f', '#d58c48', n=2)),
    'red': (ramp('#8f2f3c', '#b43d4b', '#cc5b66', n=4), ramp('#c79c42', '#ddb862', n=2)),
    'green': (ramp('#2f7350', '#439068', '#64aa82', n=4), ramp('#c79c42', '#ddb862', n=2)),
    'orange': (ramp('#a35c2c', '#c97a40', '#dd975c', n=4), ramp('#d9b25a', '#e6c87c', n=2)),
    'purple': (ramp('#65408f', '#8156ad', '#9d78c2', n=4), ramp('#c07aa6', '#d294bb', n=2)),
    'pink': (ramp('#a9587f', '#c8769b', '#db97b4', n=4), ramp('#8d5cab', '#a678c0', n=2)),
}
BALL = [(10, 6, 6), (6, 10, 6), (6, 6, 10), (8, 8, 6), (8, 6, 8), (6, 8, 8)]                    # together they are round


def ball(bone, middle, colors):
    """A bauble of clear glass. Every bit of its skin is painted once: what lies inside another of its boxes stays clear, so that one looks through one pane and not through three."""
    base, band = colors
    cx, cy, cz = middle

    def within(x, y, z):
        return any(abs(x) < w / 2 and abs(y) < h / 2 and abs(z) < d / 2 for w, h, d in BALL)

    def glass(w, h, d):
        def paint(f):
            for name in f.NAMES:
                a = getattr(f, name)
                for r in range(a.shape[0]):
                    for c in range(a.shape[1]):
                        side, up = c + .5, h / 2 - r - .5
                        x, y, z, out = {'front': (side - w / 2, up, -d / 2, (0, 0, -1)), 'back': (w / 2 - side, up, d / 2, (0, 0, 1)), 'right': (-w / 2, up, d / 2 - side, (-1, 0, 0)),
                                        'left': (w / 2, up, side - d / 2, (1, 0, 0)), 'top': (side - w / 2, h / 2, d / 2 - r - .5, (0, 1, 0)), 'bottom': (side - w / 2, -h / 2, d / 2 - r - .5, (0, -1, 0))}[name]
                        if within(x + out[0] * .5, y + out[1] * .5, z + out[2] * .5):
                            continue
                        light = 1.6 + y * .22 - z * .06 + f.rng.normal(0, .38)
                        ink = f.pick(band) if abs(y) < 1 else C(base[int(np.clip(round(light), 0, len(base) - 1))])
                        rim = max(abs(x), abs(y), abs(z)) < 4.6
                        a[r, c] = (*ink[:3], 176 if abs(y) < 1 else 158 if rim else 128)
                        if (name, r, c) in (('front', 1, 1), ('front', 1, 2), ('front', 2, 1), ('left', 1, 1), ('left', 2, 1), ('right', 1, 1), ('right', 1, 2)) and max(w, d) == 10:
                            a[r, c] = (*mix(ink, '#ffffff', .5)[:3], 176)                   # the window it hangs opposite to is long gone, its light is not
        return paint
    for size in BALL:
        w, h, d = size
        bone.cube((cx - w / 2, cy - h / 2, cz - d / 2), size, glass(w, h, d))
    gold = ramp('#96742f', '#bb9544', '#d8b665', '#e8cd86', n=5)
    bone.cube((cx - 2, cy + 4.7, cz - 2), (4, 2, 4), lambda f: f.material(gold, grain=.7, fall=1.2))
    bone.cube((cx - 1.5, cy + 6.5, cz - .5), (3, 3, 1), lambda f: f.material(gold[1:], grain=.5).stamp('front', 1, 1, ['-'], {}).stamp('back', 1, 1, ['-'], {}))
    bone.cube((cx - 1, cy - 1.6, cz + 1.6), (2, 2, 2), lambda f: f.material(ramp('#e8b85a', '#f6d88c', n=3), grain=.4).glow_all())          # what the big ones have inside as well: a crumb of warm crystal


SHELL = (0, 6.6, 4)


def hermit_shell(name='hermit_bauble', colors=BAUBLES['gold']):
    r = Rig(name, 64, seed=421)
    ball(r.bone('root').bone('shell', SHELL, (-34, 0, 0)), SHELL, colors)
    a = r.anim('misc.idle', 1.0, True)
    a.rot('shell', (0, (0, 0, 0)), (1, (0, 0, 0)))
    a = r.anim('misc.rock', 1.2, 'hold_on_last_frame')                                     # somebody has just jumped out of it
    a.rot('shell', (0, (0, 0, 0)), (.15, (-16, 0, 6)), (.4, (11, 0, -5)), (.65, (-6, 0, 3)), (.9, (3, 0, 0)), (1.2, (0, 0, 0)))
    return r


def bauble_hermit(colors=BAUBLES['gold']):
    r = Rig('bauble_hermit', 64, seed=421)
    coral = ramp('#93584a', '#ab6d5b', '#c08470', '#d29d88', '#dfb3a0', n=7)
    soft = ramp('#c99a8c', '#dbb3a5', '#e8c9bd', n=4)
    root = r.bone('root')
    ball(root.bone('shell', SHELL, (-34, 0, 0)), SHELL, colors)
    body = root.bone('body', (0, 3.5, 0))

    def back(f):
        f.material(coral[1:6], grain=.9, fall=1.4)
        for _ in range(5):                                                                 # warts, as crabs have them
            y, x = f.rng.integers(0, f.top.shape[0]), f.rng.integers(0, f.top.shape[1])
            f.top[y, x] = C(coral[6])
        f.stamp('front', 2, 2, ['mm'], dict(m=mix(coral[0], coral[1], .5)))
    body.cube((-3, 2.4, -4.6), (6, 4, 5), back)
    body.cube((-2, 5.9, -4), (4, 1, 4), lambda f: f.material(coral[2:], grain=.8))
    belly = body.bone('belly', (0, 4.4, 0))

    def rings(f):
        """Soft, with a harder band here and there: what every crab of this kind has got and does not show."""
        f.material(soft, grain=.6, fall=1.0)
        for side in f.sides()[::2] + [f.top]:
            for y in range(side.shape[0]):
                for x in range(side.shape[1]):
                    if (y if side is f.top else x) == 1:
                        side[y, x] = C(mix(side[y, x], coral[2], .55))
    belly.cube((-2, 2.6, 0), (4, 4, 4), rings)
    curl = belly.bone('curl', (0, 4, 3.6), (0, -34, 0))                                    # it winds to one side, as the shells do that these crabs used to live in
    curl.cube((-1.6, 2.4, 3), (3, 3, 3), rings)
    curl.bone('tip', (0, 3.4, 5.6), (0, -44, 0)).cube((-1.2, 2.2, 5), (2, 2, 3), rings)
    for side, sx in (('r', -1), ('l', 1)):
        eye = body.bone(f'eye_{side}', (sx * 1.6, 6, -3.6), (0, 0, sx * 14))
        eye.cube((sx * 1.6 - .5, 6, -4.1), (1, 3, 1), lambda f: f.material(coral[2:6], grain=.7), share='stalk')
        eye.cube((sx * 1.6 - 1, 8.7, -4.6), (2, 2, 2), lambda f: f.material(ramp('#231b1d', '#33282a', n=3), grain=.5).stamp('front', 0, 0, ['h'], dict(h='#6a5a5a')).stamp('top', 0, 1, ['h'], dict(h='#54474a')), share='bead')
    # the right one is for show, the left one is for eating with
    arm = body.bone('claw_r', (-3, 4, -3.4), (0, 14, 0))
    arm.cube((-5, 3, -5), (2, 2, 3), lambda f: f.material(coral[1:5], grain=.8))
    hand = arm.bone('hand_r', (-4, 4, -5))
    hand.cube((-6, 2.4, -8.6), (4, 4, 4), lambda f: f.material(coral[2:], grain=.8, fall=1.2))
    hand.cube((-5.5, 4.6, -11.4), (3, 1, 3), lambda f: f.material(soft[1:], grain=.6))
    hand.bone('pinch_r', (-4, 3.4, -8.4), (14, 0, 0)).cube((-5.5, 2.9, -11), (3, 1, 3), lambda f: f.material(soft[:3], grain=.6))
    arm = body.bone('claw_l', (3, 3.6, -3.4), (0, -10, 0))
    arm.cube((2.6, 3, -5), (1, 1, 2), lambda f: f.material(coral[1:5], grain=.8))
    hand = arm.bone('hand_l', (3.4, 3.5, -5))
    hand.cube((2.2, 2.6, -7.4), (2, 2, 3), lambda f: f.material(coral[2:], grain=.8, fall=1.0))
    hand.cube((2.7, 3.4, -9.2), (1, 1, 2), lambda f: f.material(soft[1:], grain=.6))
    hand.bone('pinch_l', (3.2, 3, -7.2), (12, 0, 0)).cube((2.7, 2.5, -9), (1, 1, 2), lambda f: f.material(soft[:3], grain=.6))
    for k, (z, turn) in enumerate(((-3.4, 24), (-1.6, 2), (.2, -22))):
        for side, sx in (('r', -1), ('l', 1)):
            leg = root.bone(f'leg_{k}{side}', (sx * 2.6, 3, z), (0, sx * turn, 0))
            leg.cube((sx * 4.4 - 2, 2.6, z - .5), (4, 1, 1), lambda f: f.material(coral[1:5], grain=.9), share='thigh')
            leg.cube((sx * 6 - .5, 0, z - .5), (1, 3, 1), lambda f: f.material(coral[:5], grain=.8, fall=2.2), share='shin', inflate=-.04)
    hermit_moves(r)
    return r


def hermit_moves(r):
    MODEST = {'claw_r': ((0, 146, 0), (-1.6, 0, 1)), 'claw_l': ((0, -140, 0), (1, 0, 1))}                     # one claw for each side of what is not to be seen
    legs = [f'leg_{k}{s}' for k in range(3) for s in 'rl']
    none = (0, 0, 0)

    def trip(a, *spans, step=.12, high=16):
        """Six feet that shuffle on the spot, once or several times."""
        for i, leg in enumerate(legs):
            keys = [(0, none)]
            for start, end in spans:
                t, up = start + step * (i % 2), True
                keys.append((start, none))
                while t < end - .01:
                    keys.append((t + step / 2, (0, 0, (high if leg.endswith('r') else -high) if up else 0)))
                    up, t = not up, t + step / 2
                keys.append((end, none))
            still(a, leg, *sorted(dict(keys).items()))

    a = r.anim('misc.idle', 4.0, True)
    a.wave('body', (1.2, 0, 0)).wave('eye_r', (3, 0, 2), cycles=1, phase=.1).wave('eye_l', (3, 0, -2), cycles=1, phase=.45)
    a.wave('claw_l', (4, 0, 0), cycles=2).wave('pinch_l', (9, 0, 0), base=(6, 0, 0), cycles=4).wave('claw_r', (1.5, 0, 0), phase=.3).wave('shell', (.8, 0, .8), phase=.2)
    a = r.anim('misc.bare', 2.0, True)                                                    # without its bauble it does not know where to put its claws
    a.scale('shell', (0, (0, 0, 0)), (2, (0, 0, 0)))
    a.wave('body', (0, 0, 1.5), cycles=4).wave('belly', (2, 5, 0), base=(-6, 0, 0), cycles=2, phase=.2).wave('curl', (0, 7, 0), cycles=2, phase=.4)
    a.wave('eye_r', (4, 0, 4), cycles=2).wave('eye_l', (4, 0, -4), cycles=2, phase=.3)
    for side, (turn, move) in MODEST.items():
        a.rot(side, (0, turn), (2, turn)).pos(side, (0, move), (2, move))

    a = r.anim('misc.show', 2.2, 'hold_on_last_frame')                                    # look at this. And it takes the knocks of the other one: at .95 and 1.35
    still(a, 'root', (0, none), (.14, (0, -9, 0)), (.78, (0, 160, 0)), (.95, (0, 157, 0)), (1.02, (0, 157, 2)), (1.2, (0, 157, -1)), (1.35, (0, 157, 0)), (1.43, (0, 157, 3)), (1.65, (0, 157, 0)), (2.2, none))
    still(a, 'shell', (0, none), (.75, (-8, 0, 0)), (.95, (-8, 0, 0)), (1.01, (1, 0, 2)), (1.13, (-13, 0, -2)), (1.24, (-6, 0, 1)), (1.35, (-8, 0, 0)), (1.41, (3, 0, -3)), (1.54, (-14, 0, 2)), (1.67, (-5, 0, -1)), (1.8, (-8, 0, 0)), (2.2, none))
    still(a, 'body', (0, none), (.6, (-10, 0, 0)), (1.6, (-10, 0, 0)), (2.2, none))
    still(a, 'eye_r', (0, none), (.75, (-13, 0, 22)), (.95, (-13, 0, 22)), (1.05, (-6, 0, 30)), (1.7, (-13, 0, 22)), (2.1, none))
    still(a, 'eye_l', (0, none), (.8, (-13, 0, 34)), (1.35, (-13, 0, 34)), (1.45, (-6, 0, 42)), (1.7, (-13, 0, 34)), (2.1, none))
    trip(a, (.12, .78), (1.66, 2.16))
    a = r.anim('misc.tap', 2.2, 'hold_on_last_frame')                                     # and the other one waits until it has turned, and knocks on it. One hears from the ring what it is worth
    still(a, 'body', (0, none), (.5, (-3, 0, -3)), (.8, (6, 0, 0)), (1.45, (7, 0, 0)), (1.8, (-8, 0, 0)), (2.2, (-4, 0, 6)))
    a.pos('body', (0, none), (.5, (0, 0, .4)), (.8, (0, 0, -1.6)), (1.45, (0, 0, -1.6)), (1.8, (0, .5, .8)), (2.2, (0, 0, 0)))
    still(a, 'claw_r', (0, none), (.55, (-10, 8, 0)), (.86, (-40, 14, 0)), (.95, (-6, 14, 0)), (1.0, (-10, 14, 0)), (1.2, (-36, 14, 0)), (1.35, (-6, 14, 0)), (1.4, (-10, 14, 0)), (1.7, (-16, 8, 0)), (2.2, none))
    a.pos('claw_r', (0, none), (.86, (0, 1, .6)), (.95, (0, .4, -1.4)), (1.2, (0, 1, .4)), (1.35, (0, .4, -1.4)), (1.7, none), (2.2, none))
    still(a, 'claw_l', (0, none), (.8, (12, 0, 0)), (1.5, (12, 0, 0)), (1.8, (-20, 0, 0)), (2.2, none))
    still(a, 'eye_r', (0, none), (.3, (-8, 0, 0)), (.7, (18, 0, 0)), (1.45, (18, 0, 0)), (1.75, (-10, 0, 0)), (2.2, (0, 0, 8)))
    still(a, 'eye_l', (0, none), (.36, (-8, 0, 0)), (.75, (22, 0, 0)), (1.45, (22, 0, 0)), (1.8, (-14, 0, 0)), (2.2, (0, 0, 14)))
    a = r.anim('misc.covet', 1.3, 'hold_on_last_frame')                                   # what the other one has is nicer. That is the trouble with baubles
    still(a, 'body', (0, (-4, 0, 6)), (.35, (-8, 0, 0)), (.6, (6, 0, 0)), (1.3, (6, 0, 0)))
    for side, late in (('r', 0), ('l', .12)):
        still(a, f'eye_{side}', (0, none), (.3 + late, (-14, 0, 0)), (.6 + late, (26, 0, 0)), (1.3, (30, 0, 0)))
        a.scale(f'eye_{side}', (0, (1, 1, 1)), (.35 + late, (1, .7, 1)), (.65 + late, (1, 1.55, 1)), (1.3, (1, 1.6, 1)))
        still(a, f'claw_{side}', (0, none), (.7, (10, 0, 0)), (1.3, (13, 0, 0)))
    still(a, 'pinch_r', (0, none), (.7, (24, 0, 0)), (.85, (0, 0, 0)), (1.0, (24, 0, 0)), (1.15, (0, 0, 0)), (1.3, (10, 0, 0)))
    a = r.anim('misc.glance', 1.5, 'hold_on_last_frame')                                  # is anybody looking? One eye for each side
    still(a, 'body', (0, (6, 0, 0)), (.2, (-2, 0, 0)), (1.5, (-2, 0, 0)))
    still(a, 'eye_r', (0, (30, 0, 0)), (.2, (0, 0, 0)), (.32, (0, 0, -52)), (.7, (0, 0, -52)), (.82, (38, 0, -16)), (1.15, (38, 0, -16)), (1.3, none))
    still(a, 'eye_l', (0, (30, 0, 0)), (.24, (0, 0, 0)), (.36, (0, 0, 52)), (.7, (0, 0, 52)), (.86, (38, 0, 16)), (1.15, (38, 0, 16)), (1.3, none))
    for side in 'rl':
        a.scale(f'eye_{side}', (0, (1, 1.6, 1)), (.2, (1, 1.1, 1)), (1.5, (1, 1, 1)))
        still(a, f'claw_{side}', (0, (13, 0, 0)), (.25, (6, 0, 0)), (1.5, (6, 0, 0)))
    a = r.anim('misc.out', 1.5, 'hold_on_last_frame')                                     # it sits tight. Nobody has been out of there for years
    pulls = [(.1, .6), (.45, 1.0), (.8, 1.5)]
    lean, shove, glass = [(0, (-2, 0, 0))], [(0, none)], [(0, none)]
    for at, how in pulls:
        lean += [(at, (0, 0, 0)), (at + .14, (13 * how, 0, 4 * how)), (at + .3, (-5, 0, -3))]
        shove += [(at, none), (at + .14, (0, .5 * how, -.9 * how)), (at + .3, (0, 0, .3))]            # its claws hold on to the ground, and the two do not touch
        glass += [(at, none), (at + .14, (9 * how, 0, -4 * how)), (at + .3, (-3, 0, 2))]
    still(a, 'body', *lean, (1.15, (18, 0, 0)), (1.3, (-10, 0, 0)), (1.5, (0, 0, 0)))
    a.pos('body', *shove, (1.15, (0, -.6, 0)), (1.3, (0, 1.4, 0)), (1.5, none)).rot('shell', *glass, (1.5, none))
    a.scale('shell', (0, (1, 1, 1)), (1.149, (1, 1, 1)), (1.15, (0, 0, 0)), (1.5, (0, 0, 0)))           # from here on the bauble is a thing of its own
    for side, sx in (('r', 1), ('l', -1)):
        still(a, f'claw_{side}', (0, (6, 0, 0)), (.1, (26, 24 * sx, 0)), (.25, (32, 34 * sx, 0)), (.42, (22, 20 * sx, 0)), (.6, (34, 38 * sx, 0)), (.78, (22, 20 * sx, 0)), (.95, (38, 44 * sx, 0)), (1.1, (20, 14 * sx, 0)), (1.28, (-54, 0, 0)), (1.5, (0, 0, 0)))
        still(a, f'eye_{side}', (0, none), (.24, (20, 0, 0)), (.45, none), (.6, (24, 0, 0)), (.8, none), (.95, (30, 0, 6 * sx)), (1.2, (-30, 0, 0)), (1.5, none))
    still(a, 'belly', (0, none), (1.15, none), (1.28, (16, 0, 0)), (1.5, (-6, 0, 0)))
    a = r.anim('misc.bashful', 1.4, 'hold_on_last_frame')                                 # and there they stand
    a.scale('shell', (0, (0, 0, 0)), (1.4, (0, 0, 0)))
    still(a, 'body', (0, none), (.5, none), (.65, (-12, 0, 0)), (.8, (4, 0, 0)), (1.4, (4, 0, 0)))
    a.pos('body', (0, none), (.5, none), (.62, (0, 1.4, 0)), (.75, (0, -.8, 0)), (1.4, (0, -.8, 0)))
    still(a, 'belly', (0, (-6, 0, 0)), (.5, (-6, 0, 0)), (.65, (8, 0, 0)), (.8, (-12, 14, 0)), (1.4, (-12, 14, 0)))
    for side, (turn, move) in MODEST.items():
        still(a, side, (0, none), (.55, none), (.75, turn), (1.4, turn))
        still(a, side, (0, none), (.55, none), (.75, move), (1.4, move), channel='pos')
    for side, late in (('r', 0), ('l', .06)):
        a.scale(f'eye_{side}', (0, (1, 1, 1)), (.45 + late, (1, 1, 1)), (.6 + late, (1, 1.5, 1)), (.95, (1, 1.5, 1)), (1.15, (1, .6, 1)), (1.4, (1, .7, 1)))
        still(a, f'eye_{side}', (0, none), (1.0, none), (1.2, (24, 0, 0)), (1.4, (24, 0, 0)))
    a = r.anim('misc.in', 1.4, 'hold_on_last_frame')                                      # backward, by feel. It jumps at .35 and sits at .8
    a.scale('shell', (0, (0, 0, 0)), (.799, (0, 0, 0)), (.8, (1, 1, 1)), (1.4, (1, 1, 1)))
    still(a, 'body', (0, (4, 0, 0)), (.24, (16, 0, 0)), (.42, (-16, 0, 0)), (.66, (10, 0, 0)), (.8, (-6, 0, 0)), (.92, (8, 0, 7)), (1.06, (6, 0, -7)), (1.22, (3, 0, 4)), (1.4, none))
    a.pos('body', (0, (0, -.8, 0)), (.24, (0, -1.3, 0)), (.42, (0, .6, 0)), (.7, (0, .4, 0)), (.84, (0, -1.2, 0)), (.96, (0, .3, -1)), (1.1, (0, 0, -.6)), (1.25, none), (1.4, none))
    for k, leg in enumerate(legs):                                                        # the legs hang while it is in the air
        sx = 1 if leg.endswith('r') else -1
        still(a, leg, (0, none), (.24, (0, 0, 8 * sx)), (.34, none), (.5 + .02 * k, (0, 0, -24 * sx)), (.76, (0, 0, -10 * sx)), (.84, (0, 0, 9 * sx)), (.95, none))
    still(a, 'belly', (0, (-12, 14, 0)), (.1, (4, -18, 0)), (.22, (4, 18, 0)), (.42, (22, 0, 0)), (.66, (26, 0, 0)), (.8, none))
    still(a, 'shell', (0, none), (.8, none), (.92, (10, 0, -8)), (1.06, (4, 0, 8)), (1.22, (4, 0, -4)), (1.4, none))
    for side, sx in (('r', 1), ('l', -1)):
        turn, move = MODEST[f'claw_{side}']
        still(a, f'claw_{side}', (0, turn), (.2, turn), (.45, (-40, 20 * sx, 0)), (.7, (-46, 10 * sx, 0)), (.86, (12, 0, 0)), (1.1, (4, 0, 0)), (1.4, none))
        still(a, f'claw_{side}', (0, move), (.2, move), (.45, none), channel='pos')
        still(a, f'eye_{side}', (0, (24, 0, 0)), (.2, (-34, 0, 0)), (.6, (-30, 0, 6 * sx)), (.84, (14, 0, 0)), (1.0, none))
        a.scale(f'eye_{side}', (0, (1, .7, 1)), (.3, (1, 1.2, 1)), (.84, (1, .7, 1)), (1.0, (1, 1, 1)), (1.4, (1, 1, 1)))
    a = r.anim('misc.fit', 2.0, 'hold_on_last_frame')                                     # well? It turns before a mirror that is not there
    still(a, 'root', (0, none), (.12, (0, 6, 0)), (.6, (0, -48, 0)), (.86, (0, -46, 0)), (1.42, (0, 46, 0)), (1.6, (0, 45, 0)), (2.0, none))
    still(a, 'body', (0, none), (.25, (-14, 0, 0)), (1.6, (-14, 0, 0)), (2.0, none))
    still(a, 'shell', (0, none), (.55, (-10, 0, 6)), (.72, (-10, 0, 10)), (.9, (-10, 0, 0)), (1.35, (-10, 0, -6)), (1.52, (-10, 0, -10)), (1.7, (-6, 0, 0)), (2.0, none))
    still(a, 'claw_r', (0, none), (.35, (-50, 0, 0)), (.9, (-44, 0, 0)), (1.4, (-52, 0, 0)), (1.6, (-50, 0, 0)), (2.0, none))
    still(a, 'claw_l', (0, none), (.42, (-34, 0, 0)), (1.0, (-40, 0, 0)), (1.6, (-34, 0, 0)), (2.0, none))
    for side in 'rl':
        still(a, f'eye_{side}', (0, none), (.5, (-8, 0, -24)), (.86, (-8, 0, -24)), (1.3, (-8, 0, 24)), (1.6, (-8, 0, 24)), (2.0, none))
    trip(a, (.1, .6), (.86, 1.42), (1.58, 1.98))
    a = r.anim('misc.look_back', 3.3, 'hold_on_last_frame')                               # the old one was nicer after all. Both of them think so, and each of them sees that the other one does
    still(a, 'root', (0, none), (.4, none), (1.1, (0, 152, 0)), (2.0, (0, 150, 0)), (2.12, (0, 154, 0)), (2.56, (0, -8, 0)), (2.76, none), (3.3, none))
    trip(a, (.38, 1.1), (2.12, 2.6))
    for side, late, sx in (('r', 0, -1), ('l', .1, 1)):                                   # first an eye past its own bauble, then all of it
        still(a, f'eye_{side}', (0, none), (.1 + late, none), (.32 + late, (-24, 0, 46 * sx)), (.7, (-20, 0, 30 * sx)), (1.1, (8, 0, 6 * sx)), (1.95, (12, 0, 4 * sx)), (2.06, (-26, 0, 12 * sx)), (2.5, none), (2.9, (22, 0, 0)), (3.3, (14, 0, 0)))
        a.scale(f'eye_{side}', (0, (1, 1, 1)), (.9 + late, (1, 1.1, 1)), (1.3 + late, (1, 1.75, 1)), (1.94, (1, 1.8, 1)), (2.06, (1, .5, 1)), (2.6, (1, .9, 1)), (3.3, (1, .85, 1)))
    still(a, 'claw_r', (0, none), (1.25, none), (1.6, (-24, 10, 0)), (1.8, (-18, 10, 0)), (1.94, (-26, 10, 0)), (2.06, (20, 0, 0)), (2.7, (4, 0, 0)), (3.0, (13, 0, 0)), (3.3, (8, 0, 0)))    # it would like to have it back
    still(a, 'claw_l', (0, none), (1.94, (4, 0, 0)), (2.06, (22, 0, 0)), (2.7, (4, 0, 0)), (3.05, (12, 0, 0)), (3.3, (8, 0, 0)))
    still(a, 'body', (0, none), (.4, (-6, 0, 0)), (1.3, (6, 0, 0)), (1.94, (9, 0, 0)), (2.08, (-14, 0, 0)), (2.4, none), (2.75, (-9, 0, 0)), (3.0, (7, 0, 0)), (3.3, (3, 0, 0)))                 # caught. A sigh
    a.pos('body', (0, none), (1.94, none), (2.06, (0, 1.6, .6)), (2.18, (0, -.6, 0)), (2.4, none), (2.75, (0, .7, 0)), (3.02, (0, -1, 0)), (3.3, (0, -.5, 0)))

# ------------------------------------------------------------------------------------------------- the shattered
SILVER = ramp('#64748e', '#8293ab', '#a2b2c5', '#c0cdd9', '#dee7ed', n=9)
RIME = ramp('#cfdbe4', '#e2eaef', '#f1f5f7', n=4)
LEATHER, WOOD = ramp('#43382f', '#554739', '#685847', '#7a6955', n=6), ramp('#4c3e30', '#614f3c', '#77634b', '#8b765c', n=6)


def the_shattered():
    r = Rig('the_shattered', 64, seed=433, visible=(3, 4))

    def mirror(slant=1, chip=2, alpha=214):
        """What is left of a mirror: light lies across it in broad slanting bands, dim and without an edge, and the rim is chipped."""
        def paint(f):
            turn = float(f.rng.uniform(0, 6))
            for name in f.NAMES:
                a = getattr(f, name)
                h, w = a.shape[:2]
                for y in range(h):
                    for x in range(w):
                        wave = np.sin((x * slant + y) * .62 + turn) * 1.5 + np.sin((x * slant + y) * .23 + turn * 2) * 1.2
                        v = 4.4 + wave + (1.3 if name == 'top' else -1.6 if name == 'bottom' else 1.4 * (.5 - y / max(1, h - 1))) + f.rng.normal(0, .42)
                        a[y, x] = (*SILVER[int(np.clip(round(v), 0, 8))][:3], alpha)
            for side in f.sides():
                h, w = side.shape[:2]
                for x, depth in ((0, chip), (w - 1, max(0, chip - 1))):
                    for k in range(min(depth, h, w)):
                        side[h - 1 - k, abs(x - min(k, w - 1)) if x else 0] = 0
        return paint

    def powder(f, much):
        """Rime on what lies upward: thickest in the middle, thinning out, never a pixel of white alone on brown."""
        h, w = f.top.shape[:2]
        for y in range(h):
            for x in range(w):
                edge = min(x, w - 1 - x, y, h - 1 - y) / max(1, min(h, w) / 2)
                f.top[y, x] = C(mix(f.top[y, x], f.pick(RIME), float(np.clip(much + edge * .7 + f.rng.normal(0, .12), 0, .9))))
        for side in f.sides():
            for x in range(side.shape[1]):
                if side[0, x, 3]:
                    side[0, x] = C(mix(side[0, x], f.pick(RIME), .35 + .2 * f.rng.random()))

    def hide(f):
        f.material(LEATHER, grain=1.0, fall=1.2)
        powder(f, .1)

    def timber(f):
        f.material(WOOD, grain=.8, fall=.5, streak=.5)
        for y, x in zip(*np.nonzero(f.rng.random(f.top.shape[:2]) < .55)):
            f.top[y, x] = C(mix(f.top[y, x], f.pick(RIME), .5))

    root = r.bone('root')
    torso = root.bone('torso', (0, 12, 0))
    torso.bone('chest_r', (-2, 18, 0), (0, 0, 3)).cube((-4.6, 14.4, -2), (4, 9, 4), mirror(1, 3))
    torso.bone('chest_l', (2, 18, 0), (0, 0, -4)).cube((.3, 13.2, -1.7), (4, 10, 4), mirror(-1, 2))
    torso.bone('waist', (0, 13, 0), (0, 6, 0)).cube((-3, 11.4, -1.6), (6, 4, 3), mirror(1, 1), inflate=-.05)

    def apron(f):
        hide(f)
        f.tatter(2, faces=('front', 'back'))
        f.stamp('front', 2, 3, ['ppp', 'ppp'], dict(p=LEATHER[1]))                         # the pocket, for the cutter
    torso.bone('apron', (0, 17, -2.2), (3, 0, 0)).cube((-3.5, 6.4, -3.3), (7, 11, 1), apron)
    for sx in (-1, 1):
        torso.cube((sx * 2.6 - .5, 16.6, -2.6), (1, 7, 1), lambda f: f.material(LEATHER[1:5], grain=.7), share='strap')
        torso.cube((sx * 2.6 - .5, 23.2, -2.6), (1, 1, 6), lambda f: f.material(LEATHER[1:5], grain=.7), share='yoke')

    # what glaziers walk the country with: a frame on the back, and the panes standing in it
    rack = torso.bone('rack', (0, 13, 3), (-5, 0, 0))
    for sx in (-1, 1):
        rack.cube((sx * 6.4 - .5, 11, 2.8), (1, 23, 1), timber, share='upright')
        rack.cube((sx * 6.4 - .5, 11, 3.8), (1, 1, 5), timber, share='foot')
    for y in (11, 21, 32):
        rack.cube((-5.9, y, 2.8), (12, 1, 1), timber, share='rung', inflate=-.03)
    rack.cube((-5.9, 11, 7.8), (12, 1, 1), timber, share='rung', inflate=-.03)

    def pane(cut):
        def paint(f):
            mirror(1, 0, 150)(f)
            for side in (f.front, f.back):
                h, w = side.shape[:2]
                for k, n in enumerate(cut):                                                # a corner that is gone
                    if n:
                        if side is f.front:
                            side[k, w - n:] = 0
                        else:
                            side[k, :n] = 0
                y, x = h - 5, 2 if side is f.front else w - 3
                for step in range(8):                                                      # and a crack that has not got through yet
                    if 0 <= y < h and 0 <= x < w and side[y, x, 3]:
                        side[y, x] = (*SILVER[8][:3], 190)
                    y, x = y - 1, x + (1 if side is f.front else -1) * (step % 3 != 1)
            f.top[:, max(1, f.w - cut[0]):] = 0
            f.left[:len([n for n in cut if n])] = 0
        return paint
    for name, z, size, x, turn, cut in (('pane_a', 4.2, (11, 21, 1), -5.6, 2, (5, 4, 4, 2, 1)), ('pane_b', 5.6, (10, 23, 1), -4.7, -3, (2, 1)), ('pane_c', 7, (11, 17, 1), -5.4, 3, (7, 6, 4, 3, 2, 1))):
        rack.bone(name, (0, 12, z), (0, 0, turn)).cube((x, 12.1, z), size, pane(cut))

    head = torso.bone('head', (0, 24, 0))
    jaw = mirror(1, 1, 226)

    def face(low):
        """No face. A pane, and whoever looks into it is not there either."""
        def paint(f):
            jaw(f)
            for x, y in ((2, 0), (3, 1), (3, 2), (4, 3)) if low else ((0, 0), (1, 1), (1, 2), (2, 3), (5, 2), (4, 3)):
                f.front[y, x] = (*SILVER[1][:3], 235)
        return paint
    head.bone('head_low', (0, 24, 0), (0, 0, -2)).cube((-3.7, 24.1, -3.5), (7, 4, 7), face(True))
    top = head.bone('head_top', (0, 28, 0), (0, 5, 4))
    top.cube((-3.2, 28.3, -3.6), (7, 4, 7), face(False))
    top.cube((-3.7, 31.4, -4), (8, 2, 8), lambda f: (f.material(LEATHER[:5], grain=.9, fall=.8), powder(f, .4)))
    top.cube((-3.2, 31.2, -6), (7, 1, 2), lambda f: f.material(LEATHER[:4], grain=.8))

    for side, sx in (('r', -1), ('l', 1)):
        arm = torso.bone(f'arm_{side}', (sx * 5.6, 22, 0))
        arm.cube((sx * 6.2 - 1.5, 17, -1.6), (3, 6, 3), mirror(sx, 2), share='upper_arm', mirror=sx > 0)
        fore = arm.bone(f'fore_{side}', (sx * 6.2, 17, 0), (-7, 0, sx * -3))
        fore.cube((sx * 6.4 - 1.5, 10.6, -1.3), (3, 6, 3), mirror(-sx, 1), share='fore_arm', mirror=sx > 0)
        leg = root.bone(f'leg_{side}', (sx * 2.1, 12, 0))
        leg.cube((sx * 2.1 - 1.5, 6.3, -1.5), (3, 6, 3), mirror(sx, 2), share='thigh', mirror=sx > 0)
        shin = leg.bone(f'shin_{side}', (sx * 2.1, 6.4, 0), (4, 0, 0))
        shin.cube((sx * 2.1 - 1.5, 2.4, -1.3), (3, 4, 3), mirror(-sx, 0), share='shin', mirror=sx > 0, inflate=-.04)
        shin.bone(f'foot_{side}', (sx * 2.1, 6.4, 0), (-4, 0, 0)).cube((sx * 2.1 - 2, 0, -2.8), (4, 3, 5), hide, share='boot', mirror=sx > 0)
    grip = r.by_name['fore_r'].bone('blade', (-6.4, 11.4, .2), (0, 0, 0))                    # a splinter as long as a sword, and a rag round it
    grip.cube((-7.4, 10.4, -3), (2, 2, 4), lambda f: f.material(LEATHER[1:], grain=.9))
    grip.cube((-6.9, 9.8, -11), (1, 3, 8), mirror(1, 0, 200))
    grip.cube((-6.9, 10.6, -16), (1, 2, 5), mirror(1, 0, 200), inflate=-.03)
    grip.cube((-6.9, 11.4, -19), (1, 1, 3), mirror(1, 0, 200), inflate=-.06)

    none = (0, 0, 0)
    a = r.anim('misc.idle', 4.0, True)
    a.wave('chest_l', (.35, 0, 0), channel='position', phase=.1).wave('chest_r', (-.25, 0, 0), channel='position', phase=.4)
    a.wave('head_top', (.35, .2, 0), channel='position', phase=.25).wave('head_top', (0, 0, 2.5), phase=.25).wave('head', (0, 9, 0), phase=.6)
    a.wave('torso', (1, 0, 0), cycles=1).wave('arm_l', (2, 0, 1.5), phase=.3).wave('arm_r', (2, 0, -1), base=(-4, 0, 0), phase=.2).wave('apron', (1.2, 0, 0), phase=.5)

    SHARDS = (('chest_r', (-2.2, .6, -.9)), ('chest_l', (2.2, .2, -.8)), ('head_top', (1.6, 2.4, 0)), ('head_low', (-1.0, .6, 0)), ('waist', (0, -.4, .8)))
    a = r.anim('misc.split', 1.3, 'hold_on_last_frame')                                    # it folds up, every crack in it opens, and then it bursts
    still(a, 'torso', (0, none), (.35, (22, 0, 0)), (.75, (26, 0, 0)), (.95, (-20, 0, 0)), (1.3, (-24, 0, 0)))
    still(a, 'head', (0, none), (.35, (26, 0, 0)), (.8, (30, 0, 0)), (1.0, (-34, 0, 0)), (1.3, (-38, 0, 0)))
    for side, sx in (('r', -1), ('l', 1)):
        still(a, f'arm_{side}', (0, none), (.35, (-62, sx * -22, 0)), (.78, (-68, sx * -26, 0)), (1.0, (-18, 0, sx * -82)), (1.3, (-10, 0, sx * -92)))
        still(a, f'leg_{side}', (0, none), (.35, (-14 if sx < 0 else 10, 0, 0)), (.95, (-14 if sx < 0 else 10, 0, 0)), (1.3, (-10 if sx < 0 else 14, 0, 0)))
    for bone, way in SHARDS:
        small = tuple(v * .12 for v in way)
        still(a, bone, (0, none), (.45, small), (.6, none), (.75, small), (.95, tuple(v * .75 for v in way)), (1.12, way), (1.3, tuple(v * 4 for v in way)), channel='pos')
        a.scale(bone, (0, (1, 1, 1)), (1.12, (1, 1, 1)), (1.3, (.2, .2, .2)))
    for bone, way in (('arm_r', (-7, 3, 0)), ('arm_l', (7, 3, 0)), ('rack', (0, 3, 7)), ('apron', (0, 0, -3)), ('leg_r', (-3, 0, 2)), ('leg_l', (3, 0, -2))):
        a.pos(bone, (0, none), (1.12, none), (1.3, way)).scale(bone, (0, (1, 1, 1)), (1.12, (1, 1, 1)), (1.3, (.2, .2, .2)))
    for bone, turn in (('pane_a', (0, 0, 30)), ('pane_b', (0, 0, -6)), ('pane_c', (0, 0, -38))):
        still(a, bone, (0, none), (.75, none), (1.05, turn), (1.3, tuple(v * 1.6 for v in turn)))

    WIDE, GUARD = 9.5, {'arm_r': (-46, -7, 0), 'arm_l': (-30, 12, 0), 'blade': (24, -14, 0)}
    a = r.anim('misc.rise', .9, 'hold_on_last_frame')                                      # nobody sees it before .25. Out of the dust the pieces come together again, and there are five
    a.scale('root', (0, (.05, .05, .05)), (.24, (.3, .3, .3)), (.5, (1.03, 1.03, 1.03)), (.62, (1, 1, 1)), (.9, (1, 1, 1)))
    still(a, 'torso', (0, (-24, 0, 0)), (.24, (-20, 0, 0)), (.55, (16, 0, 0)), (.9, (9, 0, 0)))
    still(a, 'head', (0, (-38, 0, 0)), (.24, (-30, 0, 0)), (.6, (4, 0, 0)), (.9, (-7, 0, 0)))
    for side, sx in (('r', -1), ('l', 1)):
        still(a, f'arm_{side}', (0, (-10, 0, sx * -92)), (.24, (-10, 0, sx * -80)), (.6, tuple(v * 1.2 for v in GUARD[f'arm_{side}'])), (.9, GUARD[f'arm_{side}']))
        still(a, f'leg_{side}', (0, none), (.3, none), (.65, (0, 0, sx * -WIDE)), (.9, (0, 0, sx * -WIDE)))
        still(a, f'foot_{side}', (0, none), (.3, none), (.65, (0, 0, sx * WIDE)), (.9, (0, 0, sx * WIDE)))
    still(a, 'blade', (0, none), (.24, none), (.65, (30, -14, 0)), (.9, GUARD['blade']))
    a.pos('root', (0, none), (.3, none), (.65, (0, -.2, 0)), (.9, (0, -.2, 0)))
    for k, (bone, way) in enumerate(SHARDS):
        still(a, bone, (0, tuple(v * 5 for v in way)), (.24, tuple(v * 4 for v in way)), (.5 + .05 * k, tuple(v * -.12 for v in way)), (.62 + .05 * k, none), channel='pos')
    for bone, turn in (('pane_a', (0, 0, 40)), ('pane_b', (0, 0, -10)), ('pane_c', (0, 0, -50))):
        still(a, bone, (0, turn), (.3, turn), (.7, tuple(v * -.1 for v in turn)), (.85, none))

    # Round and round, always facing the middle: the leading foot out to the side, and the other one after it. A foot that stands on the ground goes back as fast as the ring goes on (WAY in MirrorRing.java)
    PACE = .016 * 3.4 * 20 * 16                                                            # model units in a second
    LONG, STANDS, LATER = .7, .6, .4
    REACH = PACE * LONG * STANDS / 2

    def foot(p):
        """How far to the side it is, from where it stands on the average, and how high above the ground."""
        p %= 1
        if p < STANDS:
            return REACH * (1 - 2 * p / STANDS), 0
        u = (p - STANDS) / (1 - STANDS)
        return REACH * (2 * u * u * (3 - 2 * u) - 1), np.sin(np.pi * u)
    for name, to in (('misc.ring', 1), ('misc.ring_back', -1)):                            # toward its left, toward its right
        a = r.anim(name, LONG, True)
        keys = {}
        for k in range(15):
            p, low = k / 14, []
            for side, sx, late in (('l', 1, 0 if to > 0 else LATER), ('r', -1, LATER if to > 0 else 0)):
                aside, up = foot(p - late)
                out = float(np.degrees(np.arcsin((sx * 12 * np.sin(np.radians(WIDE)) + to * aside) / 12)))
                for bone, turn in ((f'leg_{side}', (-15 * up, 0, -out)), (f'shin_{side}', (27 * up, 0, 0)), (f'foot_{side}', (-12 * up, 0, out))):
                    keys.setdefault(bone, []).append((LONG * p, tuple(float(v) for v in turn)))
                if up < .01:
                    low.append(12 * (1 - np.cos(np.radians(out))))
            keys.setdefault('root', []).append((LONG * p, (0, -float(min(low)), 0)))
        for bone, row in keys.items():
            a.pos(bone, *row) if bone == 'root' else a.rot(bone, *row)
        a.wave('torso', (0, 2.5 * to, 1.4 * to), base=(9, 0, 0), phase=.25).wave('head', (0, -2 * to, -1), base=(-7, 0, 0), phase=.35).wave('rack', (0, 0, 1.6 * to), phase=.05)
        a.wave('arm_r', (3, 0, 0), base=GUARD['arm_r'], phase=.1).wave('arm_l', (3, 0, 0), base=GUARD['arm_l'], phase=.6).wave('blade', (2, 0, 0), base=GUARD['blade'], phase=.3)

    a = r.anim('misc.close', 1.9, 'hold_on_last_frame')                                    # all of them lift it, and all of them bring it down. At 1.0 it lands; at 1.35 there is only one left, and it straightens up
    still(a, 'torso', (0, (9, 0, 0)), (.4, (-14, 0, 0)), (.86, (-19, 0, 0)), (1.0, (31, 0, 0)), (1.15, (25, 0, 0)), (1.4, (27, 0, 0)), (1.9, none))
    still(a, 'head', (0, (-7, 0, 0)), (.4, (8, 0, 0)), (.86, (13, 0, 0)), (1.0, (-22, 0, 0)), (1.15, (-16, 0, 0)), (1.4, (-18, 0, 0)), (1.9, none))
    still(a, 'arm_r', (0, (-46, -7, 0)), (.4, (-138, -6, 0)), (.86, (-152, -6, 0)), (1.0, (-50, -8, 0)), (1.15, (-42, -8, 0)), (1.4, (-45, -8, 0)), (1.9, (-4, 0, 0)))
    still(a, 'arm_l', (0, (-30, 12, 0)), (.44, (-134, 12, 0)), (.86, (-148, 12, 0)), (1.0, (-48, 14, 0)), (1.15, (-38, 14, 0)), (1.4, (-41, 14, 0)), (1.9, none))
    still(a, 'blade', (0, (24, -14, 0)), (.4, (34, 0, 0)), (.86, (20, 0, 0)), (1.0, (34, 0, 0)), (1.3, (30, 0, 0)), (1.9, none))
    still(a, 'rack', (0, none), (.45, (3, 0, 0)), (.95, (2, 0, 0)), (1.1, (-9, 0, 0)), (1.3, (3, 0, 0)), (1.9, none))
    for side, sx, wind, hit in (('r', -1, (6, 0, 0), (-34, 0, 0)), ('l', 1, (-4, 0, 0), (24, 0, 0))):
        still(a, f'leg_{side}', (0, (0, 0, sx * -WIDE)), (.4, (0, 0, sx * -4)), (.86, wind), (1.0, hit), (1.4, tuple(v * .9 for v in hit)), (1.9, none))
        still(a, f'foot_{side}', (0, (0, 0, sx * WIDE)), (.4, (0, 0, sx * 4)), (.86, none), (1.0, tuple(-v * .8 for v in hit)), (1.4, tuple(-v * .7 for v in hit)), (1.9, none))
    a.pos('root', (0, (0, -.2, 0)), (.86, none), (1.0, (0, -1.4, -5)), (1.4, (0, -1.2, -5)), (1.9, none))

    a = r.anim('misc.broken', 2.5, 'hold_on_last_frame')                                   # it was the right one
    still(a, 'torso', (0, (-10, 0, 0)), (.12, (-30, 0, 6)), (.45, (34, 0, -6)), (.7, (30, 0, -5)), (1.7, (34, 0, -5)), (2.1, (6, 0, 0)), (2.5, none))
    still(a, 'head', (0, none), (.12, (-20, 0, 0)), (.5, (30, 0, 12)), (1.7, (34, 0, 14)), (2.1, (0, 0, 0)), (2.5, none))
    a.pos('root', (0, none), (.45, (0, -4.6, 0)), (.55, (0, -4.2, 0)), (1.7, (0, -4.6, 0)), (2.1, none), (2.5, none))
    for side, sx in (('r', -1), ('l', 1)):
        still(a, f'leg_{side}', (0, none), (.45, (-74 if sx < 0 else 24, 0, 0)), (1.7, (-74 if sx < 0 else 24, 0, 0)), (2.1, none))
        still(a, f'shin_{side}', (0, none), (.45, (71 if sx < 0 else 62, 0, 0)), (1.7, (71 if sx < 0 else 62, 0, 0)), (2.1, none))
        still(a, f'arm_{side}', (0, none), (.12, (-60, 0, sx * -50)), (.5, (-34, 0, 0)), (1.7, (-38, 0, 0)), (2.1, (-8, 0, 0)), (2.5, none))
    for bone, way in (('chest_r', (-1.3, .2, 0)), ('chest_l', (1.4, -.6, 0)), ('head_top', (1.4, .7, 0))):
        still(a, bone, (0, tuple(v * 1.6 for v in way)), (.45, way), (1.6, way), (1.95, tuple(v * -.1 for v in way)), (2.1, none), channel='pos')

    a = r.anim('attack.swing', .8, 'hold_on_last_frame')
    still(a, 'torso', (0, none), (.32, (-6, 30, 0)), (.45, (12, -28, 0)), (.55, (12, -30, 0)), (.8, none))
    still(a, 'head', (0, none), (.32, (4, -28, 0)), (.45, (-6, 26, 0)), (.8, none))
    still(a, 'arm_r', (0, none), (.32, (-96, 34, 0)), (.45, (-74, -44, 0)), (.55, (-70, -50, 0)), (.8, none))
    still(a, 'arm_l', (0, none), (.32, (-24, 0, -14)), (.45, (22, 0, -20)), (.8, none))
    return r


CREATURES = {
    'bauble_hermit': dict(
        name='Bauble Hermit', rig=bauble_hermit,
        voice={'ambient': ('Bauble Hermit clicks', loan('entity.turtle.shamble', .7, 1.7)), 'hurt': ('Bauble Hermit hurts', loan('entity.turtle.hurt', .8, 1.5)), 'death': ('Bauble Hermit dies', loan('entity.turtle.death', .8, 1.5))},
        sounds={'ring': ('A bauble is tapped', loan('block.amethyst_block.resonate', .9, 1.0), loan('block.note_block.bell', .5, 1.0)), 'pop': ('Bauble Hermit pops out', loan('entity.item.pickup', .8, .6), loan('item.bottle.fill', .5, 1.4)),
                'tug': ('Bauble Hermit tugs', loan('entity.slime.squish_small', .7, .8)), 'scuttle': ('Bauble Hermit scuttles', loan('entity.turtle.shamble_baby', .8, 1.6))},
        loot=[drop('crab_claw', 0, 2)],
        egg=('#c08470', [('#ab6d5b', 6), ('#dfb3a0', 5)], ([
            '................', '................', '......cc........', '.....gggg.......', '....gwgggg......', '....gwgggg......', '....obbboo......', '....gggggg......', '.....gggg.......', '................',
            '.......k.k......', '................', '................', '................', '................', '................'], dict(g='#cda644', w='#eed79a', b='#d58c48', o='#c57c3c', c='#96742f', k='#231b1d')))),
    'the_shattered': dict(
        name='The Shattered', rig=the_shattered,
        voice={'ambient': ('The Shattered grates', loan('block.glass.hit', .5, .5), loan('block.amethyst_block.hit', .5, .5)), 'hurt': ('The Shattered cracks', loan('block.glass.break', .7, .8), loan('entity.stray.hurt', .4, .7)),
               'death': ('The Shattered falls apart', loan('block.glass.break', 1, .6), loan('entity.stray.death', .4, .6))},
        sounds={'crack': ('Glass cracks', loan('block.glass.hit', 1, .7), loan('block.amethyst_cluster.break', .5, .6)), 'shatter': ('Glass shatters', loan('block.glass.break', 1, .9)),
                'through': ('Somebody walks through a mirror', loan('block.amethyst_block.resonate', 1, 1.4)), 'step': ('Snow crunches', loan('block.snow.step', .8, .8)), 'cut': ('Glass is cut', loan('block.grindstone.use', .3, 1.8))},
        loot=[drop('minecraft:glass_pane', 0, 2), drop('green_ornament_glass', 0, 1), drop('glaziers_cutter', 1, 1, chance=.08)],
        spawns=(120, 1, 1), fear=8, tags=['frostbound:frost_legion'],
        egg=('#7486a0', [('#5f708a', 6), ('#b8c8d6', 6)], ([
            '................', '................', '.......d........', '......d.........', '......dd........', '........d.......', '.......d........', '.....ddd........', '...dd..d........', '.......dd.......',
            '.........d......', '........d.......', '........dd......', '................', '................', '................'], dict(d='#2c3648')))),
}


# ------------------------------------------------------------------------------------------------------ things
def drawn(rows, colors, seed):
    """A picture from sixteen rows of letters. Each letter is a ramp of its own, and its light comes from the upper left."""
    rng, img = np.random.default_rng(seed), np.zeros((16, 16, 4), np.uint8)
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c == '.':
                continue
            tones = colors[c.lower()]
            edge = sum(1 if 0 <= y + dy < 16 and 0 <= x + dx < 16 and rows[y + dy][x + dx] != '.' else 0 for dx, dy in ((1, 0), (0, 1))) - sum(
                1 if 0 <= y + dy < 16 and 0 <= x + dx < 16 and rows[y + dy][x + dx] != '.' else 0 for dx, dy in ((-1, 0), (0, -1)))
            k = len(tones) // 2 + edge * 1.1 + (1.3 if c.isupper() else 0) + rng.uniform(-.55, .55)
            img[y, x] = C(tones[int(np.clip(round(k), 0, len(tones) - 1))])
    return Image.fromarray(img)


CLAW = ['................', '.....ssss.......', '...ssSSSss......', '..sSSSSs.ss.....', '..sSSSs....ss...', '.sSSSSs...sSs...', '.sSSSSs..sSSs...', '.sSSSSSssSSSs...',
        '.sSSSSSSSSSSs...', '..sSSSSSSSSs....', '..ssSSSSSSss....', '...sssSSSss.....', '.....ssssjj.....', '.........jJjj...', '..........jJj...', '...........jj...']


def claw(cooked):
    if cooked:
        return drawn(CLAW, dict(s=ramp('#8f452f', '#b8603c', '#d07f50', '#e3a270', n=6), j=ramp('#c08a62', '#dcb28a', '#ecd0ae', n=5)), 31)
    return drawn(CLAW, dict(s=ramp('#7d5a5c', '#a07573', '#bd9189', '#d3ada1', n=6), j=ramp('#8d7470', '#b0958e', '#c9b1a8', n=5)), 31)


def cutter():
    """A small steel wheel in a brass head, on a handle of dark wood."""
    return drawn(['................', '...........ii...', '..........iIIi..', '..........iIbIi.', '.........bbIIi..', '.........bBbi...', '.........bBb....', '........wbb.....',
                  '.......wWw......', '......wWw.......', '.....wWw........', '....wWw.........', '...wWw..........', '..bBw...........', '..bb............', '................'],
                 dict(i=ramp('#6d7884', '#98a4ae', '#c3ccd2', '#e4e9eb', n=6), b=ramp('#7a5c34', '#a07c46', '#c6a263', n=5), w=ramp('#4b3528', '#664837', '#826049', n=5)), 47)


ITEMS = {
    'crab_claw': dict(name='Crab Claw', picture=lambda: claw(False), desc='Better cooked. Better still on the crab'),
    'cooked_crab_claw': dict(name='Cooked Crab Claw', picture=lambda: claw(True)),
    'glaziers_cutter': dict(name="Glazier's Cutter", picture=cutter, desc='Takes glass out in one piece. E. G. is scratched into the handle', handheld=True),
}
WORDS = {'entity.frostbound.hermit_bauble': 'Empty Bauble'}
SEEN = dict(id='fair_exchange', title='Fair Exchange', text='Watch two Bauble Hermits swap their baubles, and both of them look back', icon='gold_ornament_glass')
TESTS = {'wild_ornament_swap_bauble_gone': 1500, 'wild_ornament_swap_place_gone': 900, 'wild_ornament_ring_nobody': 400, 'wild_ornament_ring_floor_gone': 400,
         'wild_ornament_swap': 1500, 'wild_ornament_swap_no_way': 200, 'wild_ornament_swap_broken_off': 1500, 'wild_ornament_ring_hits': 400, 'wild_ornament_ring_way_out': 400, 'wild_ornament_ring_found_out': 700}


def make():
    for color, pair in BAUBLES.items():
        for one in (bauble_hermit(pair), hermit_shell(colors=pair)):
            one.bake()
            png(Image.fromarray(one.texture), 'entity', f'{one.name}_{color}')
            png(Image.fromarray(one.glow), 'entity', f'{one.name}_{color}_glowmask')
    hermit_shell().bake().export(ASSETS)
    for kind, where, ticks in (('smelting', '', 200), ('smoking', '_from_smoking', 100), ('campfire_cooking', '_from_campfire', 600)):
        write(f'{DATA}/frostbound/recipe/cooked_crab_claw{where}.json', {'type': 'minecraft:' + kind, 'category': 'food', 'ingredient': FB + 'crab_claw', 'result': {'id': FB + 'cooked_crab_claw'}, 'experience': 0.35,
                                                                        'cookingtime': ticks})
