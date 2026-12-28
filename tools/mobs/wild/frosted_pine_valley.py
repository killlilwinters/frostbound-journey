"""frosted_pine_valley: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py."""
from wildkit import *

LAND = 'frosted_pine_valley'

NO, WHOLE, GONE = (0, 0, 0), (1, 1, 1), (0, 0, 0)
HOLD = 'hold_on_last_frame'

# ----------------------------------------------------------------------------------------------------- fir hedgehog
NEEDLE = ramp('#24382d', '#304a3a', '#3f5e49', '#54765b', n=7)
SNOW = ramp('#c9d2d3', '#dde4e4', '#eef2f1', '#f8faf9', n=5)
FUR = ramp('#8a6a4b', '#a5835f', '#bf9d77', '#d6b893', n=6)
LIGHTS = {'amber': '#f2b75c', 'honey': '#f6d489', 'copper': '#e39a5e'}


def branches(f):
    """Fir, seen from above and from the side: needles hang from every edge, and the snow lies where they are thickest."""
    f.material(NEEDLE[1:6], grain=.8, fall=1.0)
    lie = riglib._smooth(f.rng, f.d, f.w, 3)
    for y in range(f.d):
        for x in range(f.w):
            t = .30 + lie[y, x] * .5
            if t > .1:
                f.top[y, x] = mix(f.top[y, x], f.pick(SNOW[1:]), min(.95, t + .25))
    for side in f.sides():
        w = side.shape[1]
        lie = riglib._smooth(f.rng, 1, w, 3)[0]
        for x in range(w):
            if lie[x] > -.1:
                side[0, x] = mix(side[0, x], f.pick(SNOW[1:4]), .8)
            if (x + int(lie[x] * 2)) % 3 == 1:
                side[-1, x] = 0
    f.bottom[:] = [[f.pick(NEEDLE[:3]) for _ in range(f.w)] for _ in range(f.d)]


def bulb(color):
    def paint(f):
        f.flat(LIGHTS[color])
        f.top[:] = mix(LIGHTS[color], '#fff3d6', .5)
        f.glow_all()
    return paint


def fir_hedgehog():
    """It has been taken for a very small tree so often that somebody has decorated it."""
    r = Rig('fir_hedgehog', 64, seed=907, visible=(2, 2))
    root = r.bone('root')
    body = root.bone('body', (0, 2, 0))
    for side, sx in (('r', -1), ('l', 1)):
        for end, z in (('f', -2.6), ('h', 3.4)):
            leg = root.bone(f'leg_{end}{side}', (sx * 2.4, 2.4, z))
            leg.cube((sx * 2.4 - 1, 0, z - 1.4), (2, 5, 2), lambda f: f.material(FUR[:3], grain=.5), mirror=sx > 0, share='leg')
    body.cube((-3.5, 1.5, -4.5), (7, 5, 10), lambda f: f.material(FUR[1:5], grain=.6, fall=.8))
    head = body.bone('head', (0, 4, -4))

    def face(f):
        f.material(FUR[2:], grain=.5, fall=.5)
        f.front[:, :] = [[f.pick(FUR[3:]) for _ in range(f.w)] for _ in range(f.h)]
        for side, x in ((f.right, 1), (f.left, 1)):
            side[1, x] = C('#1b1310')
        f.stamp('front', 0, 1, ['k...k'], dict(k='#1b1310'))
    head.cube((-2.5, 2, -7), (5, 4, 3), face)
    head.cube((-1.5, 2, -9), (3, 2, 2), lambda f: f.material(FUR[3:], grain=.4))
    nose = head.bone('nose', (0, 3.6, -9))
    nose.cube((-1, 3, -10), (2, 2, 1), lambda f: f.flat('#2a1d1a').stamp('front', 0, 0, ['l'], dict(l='#4b3a35')).stamp('top', 0, 0, ['l'], dict(l='#4b3a35')))
    for side, sx in (('r', -1), ('l', 1)):
        head.bone(f'ear_{side}', (sx * 2.4, 5.5, -5)).cube((sx * 2.4 - 1, 5, -5.4), (2, 2, 1), lambda f: f.material(FUR[1:4], grain=.4).stamp('front', 0, 1, ['p'], dict(p='#c9917c')), share='ear',
              mirror=sx > 0, inflate=.03)

    # the fir: three rounds of branches, leaning back a little
    coat = body.bone('coat', (0, 4, 1))
    coat.cube((-5.5, 4, -4.6), (11, 3, 12), branches)
    mid = coat.bone('mid', (0, 7, 1.4), (-4, 0, 0))
    mid.cube((-4.5, 6.6, -3), (9, 3, 9), branches)
    top = mid.bone('top', (0, 9.4, 1.6), (-4, 0, 0))
    top.cube((-3, 9.2, -1), (6, 3, 6), branches)
    tip = top.bone('tip', (0, 12, 2), (-5, 0, 0))
    tip.cube((-1.5, 11.8, .5), (3, 3, 3), branches)
    tip.cube((-.5, 14.6, 1.5), (1, 2, 1), lambda f: f.material(NEEDLE[2:5], grain=.5))
    for k, (bone, x, y, z, color) in enumerate(((coat, -6, 4.6, -2.6, 'amber'), (coat, 5, 4.4, 1.4, 'honey'), (coat, -5.9, 4.2, 4.4, 'copper'), (coat, 1.4, 4.4, 7, 'amber'),
                                               (mid, 4.1, 7, -1.6, 'copper'), (mid, -2.6, 7, -3.5, 'honey'), (mid, -5, 7, 2.4, 'amber'), (top, 2.6, 9.4, 1.2, 'amber'), (top, -1.6, 9.6, -1.5, 'copper'))):
        bone.bone(f'light_{k}', (x + .5, y + 1, z + .5)).cube((x, y, z), (1, 1, 1), bulb(color), share=f'bulb_{color}')

    # what it is at the bottom of a slope
    ball = root.bone('ball', (0, 6, 0))

    def snow(f):
        f.material(SNOW, grain=.8, fall=.8)
        for side in f.all():                                                              # needles in it, and a little of whatever lay on the way
            for y, x in zip(*np.nonzero(f.rng.random(side.shape[:2]) < .045)):
                side[y, x] = mix(side[y, x], f.pick(NEEDLE[3:6] + FUR[2:4]), .45)
    ball.cube((-5, 1, -5), (10, 10, 10), snow)
    ball.cube((-6, 2.5, -3.5), (12, 7, 7), snow)
    ball.cube((-4, 0, -4), (8, 12, 8), snow)
    ball.cube((-3, 2, -6), (6, 8, 12), snow)
    for k, (x, y, z, rot) in enumerate(((3, 10, -2, (0, 0, -34)), (-4.6, 9.4, 2, (0, 0, 40)), (-1, 10, 4, (40, 0, 0)))):                # some of it sticks out
        ball.cube((x, y, z), (2, 3, 1), lambda f: (f.material(NEEDLE[2:6], grain=.7), f.stamp('front', 0, 0, ['-.'], {}), f.stamp('back', 0, 0, ['.-'], {})), rot=rot, share='twig')
    glow = ball.bone('through', (0, 6, 0))                                                       # one light still burns in there
    glow.cube((3.4, 7, -5.2), (1, 1, 1), bulb('amber'), share='bulb_amber', inflate=.2)
    peep = root.bone('peep', (0, 5, -5.5))
    peep.cube((-1.5, 4, -7), (3, 2, 2), lambda f: f.material(FUR[3:], grain=.4))
    peep.cube((-1, 5, -8), (2, 2, 1), lambda f: f.flat('#2a1d1a').stamp('front', 0, 0, ['l'], dict(l='#4b3a35')), share='nose_out')
    for k, size in enumerate((4, 3, 4, 3, 3, 4)):                                                # what is left of the ball when it bursts
        lump = root.bone(f'lump_{k}', (0, size / 2, 0))
        lump.cube((-size / 2, 0, -size / 2), (size, size - 1, size), snow, share=f'lump_{size}')
    moves_of_the_hedgehog(r)
    return r


def flow(keys, t):
    """Through all the keys without stopping at any of them, and never beyond them."""
    if t <= keys[0][0]:
        return keys[0][1]
    if t >= keys[-1][0]:
        return keys[-1][1]
    slope = [(b[1] - a[1]) / (b[0] - a[0]) for a, b in zip(keys, keys[1:])]
    bend = [0] + [0 if u * v <= 0 else 2 * u * v / (u + v) for u, v in zip(slope, slope[1:])] + [0]
    k = next(k for k in range(len(slope)) if t <= keys[k + 1][0])
    long = keys[k + 1][0] - keys[k][0]
    u = (t - keys[k][0]) / long
    return (keys[k][1] * (1 + 2 * u) * (1 - u) ** 2 + bend[k] * long * u * (1 - u) ** 2 + keys[k + 1][1] * u * u * (3 - 2 * u) - bend[k + 1] * long * u * u * (1 - u))


def ride(a, legs, lean, at, size, kick):
    """The legs are no part of the body, so that it can wobble on them. Where it takes them along they go round with it: lean(t) in degrees, at(t) as (y, z), size(t); kick(leg, t) is what they do besides."""
    times = [round(k * .05, 2) for k in range(round(a.length / .05) + 1)]
    a.dense = True
    a.rot('body', *[(t, (lean(t), 0, 0)) for t in times]).pos('body', *[(t, (0, *at(t))) for t in times]).scale('body', *[(t, (size(t),) * 3) for t in times])
    for leg in legs:
        y, z = a.rig.by_name[leg].pivot[1] - 2, a.rig.by_name[leg].pivot[2]
        moved = []
        for t in times:
            u, k = np.radians(lean(t)), size(t)
            moved.append((t, (0, at(t)[0] + k * (y * np.cos(u) + z * np.sin(u)) - y, at(t)[1] + k * (z * np.cos(u) - y * np.sin(u)) - z)))
        a.pos(leg, *moved).rot(leg, *[(t, (lean(t) + kick(leg, t), 0, 0)) for t in times]).scale(leg, *[(t, (size(t),) * 3) for t in times])


def moves_of_the_hedgehog(r):
    legs = ('leg_fr', 'leg_fl', 'leg_hr', 'leg_hl')

    def act(name, long, loop=HOLD, ball=False, peep=False):
        a = r.anim(name, long, loop)
        for bone, there in (('ball', ball), ('peep', peep), ('body', not ball), *((leg, not ball) for leg in legs), *((f'lump_{k}', False) for k in range(6))):
            a.scale(bone, (0, WHOLE if there else GONE), (long, WHOLE if there else GONE))
        return a

    a = act('misc.idle', 3.0, True)
    a.wave('nose', (0, 0, 0), channel='rotation').wave('nose', (0, .35, 0), cycles=5, steps=4, channel='position').wave('head', (3, 0, 0), phase=.1).wave('coat', (.8, 0, 0)).wave('tip', (0, 0, 2.5), phase=.2)

    # that is a long way down. One paw over the edge. It had not planned on this
    a = act('misc.edge', 2.4)
    a.rot('head', (0, NO), (.3, (26, 0, 0)), (.6, (26, 24, 0)), (.85, (26, -24, 0)), (1.05, (-14, 0, 0)), (1.3, (-10, 58, 0)), (1.6, (-10, 58, 0)), (1.85, (22, 0, 0)), (2.4, (28, 0, 0))).pos('head', (0, NO), (1.0, NO), (1.3, (0, -.6, -.9)), (2.4, (0, -.6, -.9)))
    a.rot('body', (0, NO), (.3, (8, 0, 0)), (.85, (10, 0, 0)), (1.05, (-6, 0, 0)), (1.6, (-4, 0, 0)), (1.9, (12, 0, 0)), (2.4, (17, 0, 0))).pos('body', (0, NO), (.3, (0, 0, -1)), (1.05, (0, 0, 1)),
          (1.9, (0, 0, -1.4)), (2.4, (0, .4, -2)))
    a.rot('leg_fr', (0, NO), (1.75, NO), (1.95, (-52, 0, 0)), (2.1, (-34, 0, 0)), (2.25, (-56, 0, 0)), (2.4, (-40, 0, 0)))
    a.rot('coat', (0, NO), (.35, (3, 0, 0)), (1.1, (-5, 0, 0)), (2.4, (6, 0, 0))).rot('tip', (0, NO), (.4, (10, 0, 0)), (1.12, (-14, 0, 0)), (1.4, NO), (2.4, (12, 0, 0)))

    # it rows with everything it has, and then it is too late: over its front paws, and round, and into the snow it takes along
    a = act('misc.topple', 1.1)
    lean = lambda t: flow([(0, 17), (.13, 23), (.25, 13), (.39, 25), (.5, 21), (.64, 48), (.78, 108), (.92, 168), (1.1, 205)], t)
    size = lambda t: flow([(0, 1), (.62, 1), (.8, .76), (.95, .5), (1.1, .34)], t)
    middle = [(.5, (8.1, -4.2)), (.66, (8.3, -5.6)), (.8, (6.4, -4.4)), (.95, (4.4, -2)), (1.1, (3.72, 0))]                       # of the whole tree, as (y, z)

    def at(t):
        u, k = np.radians(lean(t)), size(t)
        where = [flow([(when, v[i]) for when, v in middle], max(t, .5)) for i in (0, 1)]
        gone = where[0] - 2 - k * 5.5 * np.cos(u), where[1] + k * 5.5 * np.sin(u)
        stands = riglib._sample([(0, (.4, -2, 0)), (.5, (.8, -2.4, 0))], t)
        f = np.clip((t - .42) / .16, 0, 1)
        return tuple(stands[i] + (gone[i] - stands[i]) * f * f * (3 - 2 * f) for i in (0, 1))

    def rows(leg, t):
        late = {'leg_fr': 0, 'leg_fl': .5, 'leg_hr': .62, 'leg_hl': .12}[leg]
        return (-57 if leg == 'leg_fr' else 0) * max(0, 1 - t / .12) + 36 * min(1, t / .1) * max(0, min(1, (1.0 - t) / .3)) * np.sin(2 * np.pi * (t / .22 + late))
    ride(a, legs, lean, at, size, rows)
    times = [round(k * .05, 2) for k in range(23)]
    a.rot('head', *[(t, (flow([(0, 28), (.3, -16), (.5, -22), (.75, 40), (1.1, 60)], t), 0, 0)) for t in times]).pos('head', *[(t, (0, -.6, -.9)) for t in times]).rot('tip', *[(t, (flow([(0, 12), (.15, -10), (.3, 14), (.5, 20), (.75, -26), (1.1, -10)], t), 0, 0)) for t in times])
    grown = lambda t: 0 if t < .6 else flow([(.6, .12), (.76, .4), (.92, .62), (1.1, .62)], t)
    a.scale('ball', *[(t, (grown(t),) * 3) for t in times]).rot('ball', *[(t, (lean(t) - 205, 0, 0)) for t in times])
    a.pos('ball', *[(t, (0, flow([(when, v[0]) for when, v in middle], t) - 6, flow([(when, v[1]) for when, v in middle], t))) for t in times])

    # down. There is more of it every time round. How far it turns is not in here: that is as far as it gets
    a = act('misc.roll', 3.5, ball=True)
    grown = lambda t: .62 + .38 * min(1, t / 1.6)
    a.scale('ball', *[(t / 5, (grown(t / 5),) * 3) for t in range(18)], (3.5, WHOLE)).pos('ball', *[(t / 5, (0, 6 * grown(t / 5) - 6, 0)) for t in range(18)], (3.5, NO))
    a.dense = True
    r.anim('move.roll', 1.0, True).rot('ball', (0, NO), (1, (360, 0, 0)))                    # once round, for those who film it: the game counts for itself

    # it stops. For a while it is only a snowball that happens to lie there
    a = act('misc.rest', 1.8, ball=True)
    a.rot('ball', (0, NO), (.2, (14, 0, 0)), (.5, (-10, 0, 0)), (.8, (6, 0, 0)), (1.05, (-3, 0, 0)), (1.25, NO), (1.8, NO)).pos('ball', (0, NO), (.2, (0, 0, -1.4)), (.5, (0, 0, 1)), (.8, (0, 0, -.6)), (1.05, (0, 0, .3)), (1.25, NO), (1.8, NO))
    a.scale('ball', (0, WHOLE), (.1, (1.05, .94, 1.05)), (.3, WHOLE), (1.8, WHOLE))

    # a nose
    a = act('misc.nose', 2.6, ball=True, peep=True)
    a.pos('peep', (0, (0, 0, 3.4)), (.3, (0, 0, 3.4)), (.42, (0, 0, 1.4)), (.7, (0, 0, 1.4)), (.84, (0, 0, -.4)), (2.05, (0, 0, -.4)), (2.15, (0, 0, 2.6)), (2.6, (0, 0, 3.4)))
    a.rot('peep', (0, NO), (.9, NO), (1.05, (-14, 24, 0)), (1.18, (-4, 24, 0)), (1.3, (-14, 24, 0)), (1.5, (-14, -24, 0)), (1.62, (-4, -24, 0)), (1.74, (-14, -24, 0)), (1.95, NO), (2.6, NO))
    a.scale('ball', (0, WHOLE), (.3, WHOLE), (.4, (1.02, .98, 1.04)), (.55, WHOLE), (2.1, WHOLE), (2.25, (.92, 1.05, .92)), (2.35, (1.08, .94, 1.08)), (2.45, (.94, 1.04, .94)), (2.6, (1.1, 1.0, 1.1)))
    a.rot('ball', (0, NO), (2.1, NO), (2.2, (0, 0, 9)), (2.3, (0, 0, -10)), (2.4, (0, 0, 11)), (2.5, (0, 0, -11)), (2.6, NO))

    # and the rest of it, dizzy
    a = act('misc.burst', 2.4)
    a.scale('ball', (0, (1.1, 1, 1.1)), (.08, (1.24, 1.12, 1.24)), (.2, (1.0, .7, 1.0)), (.34, (.5, .22, .5)), (.42, GONE), (2.4, GONE)).pos('ball', (0, NO), (.08, (0, .6, 0)), (.34, (0, -4.6, 0)), (2.4, (0, -4.6, 0)))
    a.scale('body', (0, (.5, .5, .5)), (.06, (.6, .6, .6)), (.2, (1.12, 1.2, 1.12)), (.32, (.94, .9, .94)), (.44, WHOLE), (2.4, WHOLE)).pos('body', (0, (0, 1.4, 0)), (.06, (0, 2, 0)), (.2, (0, 5, 0)), (.34, (0, -.4, 0)),
          (.46, NO), (2.4, NO))
    for k, leg in enumerate(legs):                                                         # the legs last, and they reach the ground before it does
        a.scale(leg, (0, (.4, .1, .4)), (.08, (.5, .2, .5)), (.24, WHOLE), (2.4, WHOLE)).pos(leg, (0, (0, 1.4, 0)), (.06, (0, 2, 0)), (.2, (0, 4.4, 0)), (.32 + .02 * (k % 2), NO), (2.4, NO))
    for k in range(6):                                                                     # and the snow lies about for a while before the other snow has it
        round_, far, up = 2 * np.pi * (k + .3) / 6, 24 + k % 3 * 7, 34 + k % 2 * 16
        land = (up + (up * up + 2 * 190 * 4) ** .5) / 190
        flies = [(.06 + land * j / 6, (np.sin(round_) * far * land * j / 6, 4 + up * land * j / 6 - 95 * (land * j / 6) ** 2, np.cos(round_) * far * land * j / 6)) for j in range(7)]
        x, _, z = flies[-1][1]
        flies[-1] = (flies[-1][0], (x, 0, z))
        a.pos(f'lump_{k}', (0, (0, 4, 0)), *flies, (flies[-1][0] + .12, (x * 1.12, 0, z * 1.12)), (1.5 + k * .08, (x * 1.12, 0, z * 1.12)), (2.1 + k * .05, (x * 1.12, -1.5, z * 1.12)), (2.4, (x * 1.12, -1.5, z * 1.12)))
        a.rot(f'lump_{k}', (0, NO), (.06 + land, (150 if k % 2 else -120, 60 * k, 0)), (.18 + land, (180 if k % 2 else -180, 60 * k, 0)), (2.4, (180 if k % 2 else -180, 60 * k, 0)))
        a.scale(f'lump_{k}', (0, GONE), (.05, (.6, .6, .6)), (.14, WHOLE), (1.5 + k * .08, WHOLE), (2.1 + k * .05, (.5, .05, .5)), (2.36, GONE), (2.4, GONE))
    a.rot('coat', (0, NO), (.1, (0, 0, 12)), (.2, (0, 0, -13)), (.3, (0, 0, 11)), (.4, (0, 0, -8)), (.52, (0, 0, 4)), (.7, NO), (2.4, NO)).rot('tip', (0, NO), (.12, (0, 0, -30)), (.24, (0, 0, 30)),
          (.36, (0, 0, -24)), (.5, (0, 0, 14)), (.8, NO), (1.3, (0, 0, 14)), (1.8, (0, 0, -10)), (2.4, NO))
    a.rot('body', (0, NO), (.6, NO), (.9, (2, 0, 9)), (1.25, (0, 8, -11)), (1.55, (2, -6, 8)), (1.8, (0, 0, -5)), (2.05, NO), (2.4, NO))
    a.rot('head', (0, NO), (.6, NO), (.85, (-8, 14, 16)), (1.15, (6, -12, -18)), (1.45, (-8, 12, 16)), (1.7, (4, -8, -10)), (1.95, NO), (2.05, (0, 32, 0)), (2.15, (0, -32, 0)), (2.25, (0, 20, 0)), (2.4, NO))
    for leg, first in zip(legs, (.8, 1.1, 1.15, .85)):
        a.rot(leg, (0, NO), (first, NO), (first + .12, (-30, 0, 0)), (first + .24, NO), (first + .7, NO), (first + .82, (24, 0, 0)), (first + .94, NO), (2.4, NO))

    # it looks at whoever is there. It turns round, on short legs, and looks up to where it was. Again
    a = act('misc.again', 2.7)
    a.rot('head', (0, NO), (.22, (-4, 46, 0)), (.55, (-4, 46, 0)), (.75, (6, 0, 0)), (1.5, (4, 0, 0)), (1.75, (-34, 0, 0)), (2.15, (-34, 0, 0)), (2.4, (-24, 0, 0)), (2.7, NO))
    a.rot('body', (0, NO), (.22, (-3, 0, 0)), (.6, NO), (.72, (0, 0, 4)), (.88, (0, 0, -4)), (1.04, (0, 0, 4)), (1.2, (0, 0, -4)), (1.36, (0, 0, 3)), (1.52, NO), (1.75, (-12, 0, 0)), (2.15, (-12, 0, 0)), (2.3, (-2, 0, 0)), (2.7, NO))
    a.pos('body', (0, NO), (2.2, NO), (2.32, (0, 2.4, 0)), (2.43, NO), (2.52, (0, 1.2, 0)), (2.62, NO), (2.7, NO))
    for k, leg in enumerate(legs):
        late = (0, .16, .16, 0)[k]
        steps = [(t, v) for j in range(3) for t, v in ((.62 + late + j * .32, (0, 0, 0)), (.70 + late + j * .32, (0, 1.2, 0)), (.78 + late + j * .32, (0, 0, 0)))]
        a.pos(leg, (0, NO), *steps, (2.2, NO), (2.32, (0, 2.3, 0)), (2.43, NO), (2.52, (0, 1.1, 0)), (2.62, NO), (2.7, NO)).rot(leg, (0, NO), *[(t, (-v[1] * 18, 0, 0)) for t, v in steps], (2.7, NO))
    a.rot('tip', (0, NO), (.75, (0, 0, -9)), (1.1, (0, 0, 9)), (1.5, NO), (1.85, (9, 0, 0)), (2.36, (0, 0, 16)), (2.52, (0, 0, -12)), (2.7, NO))


# --------------------------------------------------------------------------------------------------- hollow carolers
RIME = ramp('#75827f', '#9aa8a4', '#c0cbc7', '#dde5e2', n=6)
DEEP = ramp('#0b0d0e', '#14171a', '#1f2326', n=3)
SHEET = ramp('#a9a698', '#c3c0b2', '#d6d4c8', n=4)
VOICES = {                                                                                # coat, scarf, hat. The scarf has the color one hears its voice in
    'low': (ramp('#35332f', '#46433d', '#5a564e', '#6b675d', n=6), ramp('#4a5a4c', '#5f7060', '#788877', n=5), ramp('#232426', '#303234', '#414446', n=5)),
    'middle': (ramp('#3d343b', '#50444d', '#655761', '#786a74', n=6), ramp('#5b5366', '#71687d', '#8a8196', n=5), ramp('#433a42', '#554b54', '#685d67', n=5)),
    'high': (ramp('#3a3f3b', '#4c534d', '#616961', '#757e75', n=6), ramp('#6e6650', '#867d64', '#9f967c', n=5), ramp('#4d4a40', '#615d50', '#757163', n=5)),
}


def settled(f, much):
    """Rime in patches with soft edges, on top and a little over the rim."""
    lie = riglib._smooth(f.rng, max(1, f.d), f.w, 3)
    for y in range(f.d):
        for x in range(f.w):
            f.top[y, x] = mix(f.top[y, x], f.pick(RIME[1:4]), min(.85, max(0, much + lie[y, x] * .5)))
    for side in f.sides():
        lie = riglib._smooth(f.rng, 1, side.shape[1], 3)[0]
        for x in range(side.shape[1]):
            side[0, x] = mix(side[0, x], f.pick(RIME[1:3]), min(.7, max(.05, much * .6 + lie[x] * .5)))


def drip(f):
    f.material(RIME[2:], grain=.5, fall=-1.0).alpha(205)


def hollow_caroler(voice='low'):
    """Every year they went from house to house. This time they were called in to warm themselves, and hung their coats on the fence. The coats have gone on without them."""
    r = Rig('hollow_caroler', 64, seed=953, visible=(3, 3))
    wool, scarf, felt = VOICES[voice]
    root = r.bone('root')
    body = root.bone('body', (0, 1, 0))

    def coat(low):
        def paint(f):
            f.material(wool[1:], grain=.75, fall=1.0, streak=.4)
            mid = f.w // 2
            f.front[:, mid] = [mix(f.front[y, mid], wool[0], .8) for y in range(f.h)]
            for y in range(2, f.h, 4):
                f.front[y, mid - 1] = C(f.pick(RIME[1:3]))
            lie = riglib._smooth(f.rng, 1, f.back.shape[1], 2)[0]
            for x in range(f.w):                                                              # nobody has done it up behind. There is nobody behind it
                if 1 <= x < f.w - 1:
                    f.back[:, x] = 0
            if low:
                for side in f.sides():
                    w = side.shape[1]
                    climb = riglib._smooth(f.rng, 1, w, 3)[0]
                    for x in range(w):
                        for k in range(int(max(0, 2.4 + climb[x] * 1.8))):
                            if side[f.h - 1 - k, x, 3]:
                                side[f.h - 1 - k, x] = mix(side[f.h - 1 - k, x], f.pick(RIME[1:4]), .85 - .2 * k)
                f.top[:] = f.bottom[:] = 0
            else:
                f.bottom[:] = 0
                for y in range(f.d):
                    for x in range(f.w):
                        f.top[y, x] = mix(f.pick(wool[1:4]), f.pick(RIME[2:5]), .55 if f.rng.random() < .6 else .1)
                        if f.w // 2 - 3 <= x <= f.w // 2 + 2 and 1 <= y <= f.d - 2:
                            f.top[y, x] = 0
        return paint

    def lining(f):
        """What one sees from behind: the inside of a coat."""
        f.material(DEEP, grain=.6, fall=-.5)
        f.speckle(RIME[0], .03)
        f.back[:] = f.top[:] = f.bottom[:] = 0
    body.cube((-6, 0, -4.5), (12, 12, 9), coat(True))
    body.cube((-6, 0, -4.5), (12, 12, 9), lining, inflate=-.25)
    chest = body.bone('chest', (0, 12, 0))
    chest.cube((-5, 8.6, -3.5), (10, 14, 7), coat(False))
    chest.cube((-5, 8.6, -3.5), (10, 14, 7), lining, inflate=-.25)

    def shawl(f):
        f.material(scarf, grain=.6, fall=.8)
        for side in f.sides():
            for x in range(side.shape[1]):
                if x % 3 == 0:
                    side[:, x] = [mix(side[y, x], scarf[0], .45) for y in range(side.shape[0])]
        f.top[2:-2, 2:-2] = f.bottom[2:-2, 2:-2] = 0
    neck = chest.bone('scarf', (0, 22, 0))
    neck.cube((-4.5, 21.4, -4.5), (9, 3, 9), shawl)
    for k, (x, long, z) in enumerate(((1, 9, -4.7), (-1.4, 6, -5))):
        neck.bone(f'tail_{k}', (x + 1, 22, z)).cube((x, 22.4 - long, z), (2, long, 1), lambda f: (f.material(scarf, grain=.6, fall=.7), f.stamp('front', 0, f.h - 1, ['-.'], {}), f.stamp('back', 0, f.h - 1, ['.-'], {})))

    head = chest.bone('head', (0, 24, 0))

    def mask(f):
        """The breath of the last carol, frozen where it stood. One looks through its mouth and sees the sky."""
        f.material(RIME[1:5], grain=.7, fall=.9)
        for side in (f.front, f.back):
            side[2, 1:3] = side[2, 5:7] = 0
            side[3, 1:3] = [mix(side[3, x], RIME[0], .7) for x in (1, 2)]
            side[3, 5:7] = [mix(side[3, x], RIME[0], .7) for x in (5, 6)]
        f.bottom[:] = 0
        f.alpha(232)
    head.cube((-4, 26.6, -4), (8, 5, 1), mask)
    head.cube((-4, 23.6, -4), (2, 3, 1), lambda f: f.material(RIME[1:4], grain=.7).alpha(232), share='cheek')
    head.cube((2, 23.6, -4), (2, 3, 1), lambda f: f.material(RIME[1:4], grain=.7).alpha(232), share='cheek', mirror=True)
    jaw = head.bone('jaw', (0, 25.4, -3.5))
    jaw.cube((-2, 23.6, -4), (4, 3, 1), lambda f: (f.material(RIME[1:4], grain=.6), f.stamp('front', 0, 0, ['.dd.'], dict(d=DEEP[1])), f.alpha(232)))
    for side, sx in (('r', -1), ('l', 1)):
        head.cube((-4 if sx < 0 else 3, 23.6, -3), (1, 8, 5), lambda f: (f.material(RIME[:4], grain=.7, fall=.9), torn(f), f.alpha(232)), mirror=sx > 0, share='temple', inflate=-.03)
    for k, (x, z, long) in enumerate(((-3.4, -4, 3), (-1.4, -4.2, 4), (1.6, -4.2, 5), (3.4, -4, 3))):
        head.cube((x - .5, 23.9 - long, z - .5), (1, long, 1), drip, share=f'breath_{long}', inflate=-.08)

    def of(which, paint):
        """Three hats in one model; the skin of each voice has only its own."""
        return paint if which == voice else (lambda f: None)

    def hatter(f):
        f.material(felt, grain=.6, fall=.7)
        settled(f, .5)

    def band(f):
        hatter(f)
        f.rows(f.h - 2, f.h, scarf[1:4])
    hat = head.bone('hat', (0, 31, 0))
    hat.cube((-6, 31, -6), (12, 1, 11), of('low', hatter), inflate=.02)
    hat.cube((-3.5, 31.9, -4), (7, 8, 7), of('low', band))
    hat.cube((-5, 24.6, -4.4), (10, 8, 8), of('middle', lambda f: (hatter(f), bonnet(f))))                    # a bonnet, open before and behind
    hat.cube((-5.5, 31.2, -7), (11, 2, 4), of('middle', band))
    hat.cube((-4.5, 30.6, -4.5), (9, 3, 8), of('high', band))                                          # a knitted one that has slipped
    knit = hat.bone('knit', (0, 33, 0), (-10, 0, 12))
    knit.cube((-3, 32.6, -3), (6, 4, 6), of('high', hatter))
    knit.cube((-1.5, 36, -1.5), (3, 3, 3), of('high', lambda f: f.material(RIME[:4], grain=.7)))

    for side, sx in (('r', -1), ('l', 1)):
        arm = chest.bone(f'arm_{side}', (sx * 6.4, 21, 0), (-46, sx * 12, 0))

        def sleeve(f):
            f.material(wool[1:], grain=.75, fall=.9, streak=.3)
            f.rows(f.h - 1, f.h, RIME[1:4])
            f.bottom[1:-1, 1:-1] = [[C(DEEP[0])] * (f.w - 2)] * (f.d - 2)
        arm.cube((sx * 6.4 - 2, 12, -2), (4, 11, 4), sleeve, mirror=sx > 0, share='sleeve')
        arm.cube((sx * 6.4 - 1.5, 9.4, -1.5), (3, 3, 3), lambda f: f.material(scarf[:4], grain=.5, fall=.6), mirror=sx > 0, share='mitten')
    book = chest.bone('book', (0, 14.6, -10), (-34, 0, 0))

    def page(left):
        def paint(f):
            f.material(SHEET, grain=.5, fall=.4)
            for y in range(1, f.d - 1, 2):                                                        # staves, and here and there a note
                for x in range(1, f.w - 1):
                    f.top[y, x] = mix(f.top[y, x], '#6d6a60', .45)
            for y, x in ((1, 2), (3, 4), (5, 1 if left else 3), (7, 3)):
                if y < f.d and x < f.w:
                    f.top[y, x] = C('#4a4740')
            f.top[0] = [mix(f.top[0, x], RIME[3], .6) for x in range(f.w)]
        return paint
    book.bone('page_r', (0, 14, -10), (0, 0, 9)).cube((-6, 14, -14), (6, 1, 8), page(True))
    book.bone('page_l', (0, 14, -10), (0, 0, -9)).cube((0, 14, -14), (6, 1, 8), page(False))
    moves_of_the_choir(r)
    return r


def torn(f):
    for side in (f.right, f.left):
        w = side.shape[1]
        for y in range(side.shape[0]):
            back = int(f.rng.integers(0, 3))
            for k in range(back):
                side[y, k if side is f.right else w - 1 - k] = 0
    f.back[:] = 0


def bonnet(f):
    f.back[1:-1, 1:-1] = 0
    f.front[:, :] = 0
    f.bottom[:] = 0


def moves_of_the_choir(r):
    a = r.anim('misc.idle', 4.0, True)
    a.wave('body', (0, 0, 1.4)).wave('chest', (1.6, 0, 0), phase=.1).wave('head', (0, 0, 3), phase=.2).wave('tail_0', (4, 0, 0), base=(-7, 0, 0), phase=.3).wave('tail_1', (4, 0, 0), base=(-8, 0, 0),
          phase=.42).wave('book', (2, 0, 0), phase=.15)

    # the song book is a heavy one
    a = r.anim('attack.slap', .5, HOLD)
    a.rot('chest', (0, NO), (.16, (-16, 0, 0)), (.28, (26, 0, 0)), (.5, NO)).rot('book', (0, NO), (.16, (-40, 0, 0)), (.28, (60, 0, 0)), (.5, NO)).rot('arm_r', (0, NO), (.16, (-50, 0, 0)), (.28, (14, 0, 0)),
          (.5, NO)).rot('arm_l', (0, NO), (.16, (-50, 0, 0)), (.28, (14, 0, 0)), (.5, NO))
    a.rot('page_r', (0, NO), (.16, (0, 0, -80)), (.34, (0, 0, -80)), (.5, NO)).rot('page_l', (0, NO), (.16, (0, 0, 80)), (.34, (0, 0, 80)), (.5, NO)).pos('book', (0, NO), (.16, (0, 7, 2)), (.28, (0, 0, -4)), (.5, NO))

    # they turn the page, all three of them, and straighten up
    a = r.anim('misc.page', 1.2, HOLD)
    a.rot('head', (0, NO), (.2, (22, 0, 0)), (.7, (22, 0, 0)), (.95, (-8, 0, 0)), (1.2, (-4, 0, 0))).rot('chest', (0, NO), (.2, (8, 0, 0)), (.7, (8, 0, 0)), (.95, (-6, 0, 0)), (1.2, (-3, 0, 0)))
    a.rot('page_l', (0, NO), (.3, NO), (.5, (0, 0, 60)), (.62, (0, 0, -6)), (.75, NO), (1.2, NO)).rot('arm_l', (0, NO), (.25, (-8, 0, 0)), (.45, (-20, 34, 0)), (.65, (-4, 0, 0)), (1.2, NO)).rot('book', (0, NO),
          (.7, NO), (1.0, (-10, 0, 0)), (1.2, (-10, 0, 0)))
    a.pos('chest', (0, NO), (.7, (0, -.5, 0)), (1.0, (0, .8, 0)), (1.2, (0, .6, 0)))

    # its turn. The mouth opens and does not close again. The coat fills
    a = r.anim('attack.sing', 4.0, HOLD)
    a.rot('jaw', (0, NO), (.16, (0, 0, 0)), (.4, (0, 0, 0)), (4, (0, 0, 0))).pos('jaw', (0, NO), (.14, (0, .4, 0)), (.34, (0, -2.6, 0)), (4, (0, -2.6, 0)))
    a.rot('head', (0, (-4, 0, 0)), (.14, (6, 0, 0)), (.4, (-20, 0, 0)), (1.2, (-20, 0, 4)), (2.0, (-22, 0, -4)), (2.8, (-20, 0, 4)), (4, (-22, 0, -3)))
    a.rot('chest', (0, (-3, 0, 0)), (.14, (6, 0, 0)), (.4, (-9, 0, 0)), (4, (-10, 0, 0))).pos('chest', (0, (0, .6, 0)), (.4, (0, 1, 0)), (4, (0, 1, 0)))
    shake = [(0, WHOLE), (.14, (.94, .98, .94)), (.4, (1.12, 1.02, 1.12))] + [(.5 + k * .1, (1.12 + (.025 if k % 2 else 0),) + (1.02,) + (1.12 + (.025 if k % 2 else 0),)) for k in range(35)] + [(4, (1.12, 1.02, 1.12))]
    a.scale('body', *shake).rot('book', (0, (-10, 0, 0)), (.4, (-16, 0, 0)), (4, (-16, 0, 0)))
    a.rot('tail_0', (0, NO), (.4, (-30, 0, 0)), (1, (-22, 0, 5)), (1.6, (-30, 0, -5)), (2.4, (-24, 0, 5)), (4, (-30, 0, 0))).rot('tail_1', (0, NO), (.45, (-38, 0, 0)), (1.1, (-28, 0, -5)), (1.8, (-36, 0, 5)),
          (2.6, (-28, 0, -4)), (4, (-34, 0, 0)))
    a.rot('hat', (0, NO), (.4, (-5, 0, 0)), (4, (-6, 0, 0)))

    # the chord
    a = r.anim('attack.chord', 1.4, HOLD)
    a.pos('jaw', (0, (0, -2.6, 0)), (.26, (0, -1.2, 0)), (.42, (0, -3.6, 0)), (.8, (0, -3.2, 0)), (1.05, NO), (1.4, NO))
    a.scale('body', (0, (1.12, 1.02, 1.12)), (.28, (1.26, 1.05, 1.26)), (.5, (.86, .98, .86)), (.72, (.9, .94, .9)), (1.4, WHOLE))
    a.rot('chest', (0, (-10, 0, 0)), (.28, (-24, 0, 0)), (.5, (24, 0, 0)), (.7, (20, 0, 0)), (.86, (22, 0, 0)), (1.4, NO)).rot('head', (0, (-22, 0, -3)), (.28, (-32, 0, 0)), (.48, (-8, 0, 0)), (.72, (16, 0, 0)), (.92, (18, 0, 0)),
          (1.4, NO)).pos('chest', (0, (0, 1, 0)), (.28, (0, 1.2, 1)), (.5, (0, 0, -1.6)), (.9, (0, 0, -1)), (1.4, NO))
    a.rot('tail_0', (0, (-30, 0, 0)), (.3, (-14, 0, 6)), (.56, (-62, 0, 0)), (.86, (-16, 0, -5)), (1.12, (4, 0, 3)), (1.4, NO)).rot('tail_1', (0, (-34, 0, 0)), (.32, (-18, 0, -6)), (.62, (-70, 0, 0)), (.94, (-18, 0, 5)),
          (1.2, (5, 0, 0)), (1.4, NO)).rot('hat', (0, (-6, 0, 0)), (.3, (-14, 0, 0)), (.54, (12, 0, 0)), (.8, (-3, 0, 0)), (1.0, NO), (1.4, NO))
    a.rot('book', (0, (-16, 0, 0)), (.28, (-32, 0, 0)), (.52, (16, 0, 0)), (.9, (8, 0, 0)), (1.4, NO)).rot('arm_r', (0, NO), (.28, (-10, 0, 0)), (.5, (12, 0, 8)), (.9, (6, 0, 4)), (1.4, NO)).rot('arm_l', (0, NO), (.28, (-10, 0, 0)), (.5,
          (12, 0, -8)), (.9, (6, 0, -4)), (1.4, NO))

    # out of tune: a coat that nobody wears
    a = r.anim('misc.silenced', 3.0, HOLD)
    a.pos('jaw', (0, (0, -2.6, 0)), (.1, NO), (3, NO)).scale('body', (0, (1.12, 1.02, 1.12)), (.12, (1.0, 1.05, 1)), (.4, (1.14, .62, 1.1)), (.52, (1.1, .68, 1.08)), (.66, (1.14, .63, 1.1)),
          (2.2, (1.14, .63, 1.1)), (2.6, (.96, 1.06, .96)), (2.8, WHOLE), (3, WHOLE))
    a.rot('chest', (0, (-10, 0, 0)), (.12, (-18, 0, 0)), (.4, (44, 0, 6)), (.6, (38, 0, 6)), (2.2, (42, 0, 6)), (2.6, (-8, 0, 0)), (3, NO)).rot('head', (0, (-22, 0, 0)), (.12, (-30, 0, 0)), (.42, (34, 0, -8)),
          (.62, (24, 0, -8)), (2.2, (30, 0, -8)), (2.6, (-12, 0, 0)), (3, NO))
    a.rot('arm_r', (0, NO), (.4, (4, 0, 2)), (2.2, (4, 0, 2)), (2.6, NO), (3, NO)).rot('arm_l', (0, NO), (.45, (6, 0, -2)), (2.2, (6, 0, -2)), (2.6, NO), (3, NO)).rot('hat', (0, NO), (.45, (16, 0, 9)),
          (.6, (6, 0, 7)), (2.2, (8, 0, 7)), (2.6, NO), (3, NO))
    a.pos('book', (0, NO), (.4, (0, 1, 1)), (3, NO)).rot('book', (0, (-16, 0, 0)), (.4, (8, 0, 0)), (2.2, (8, 0, 0)), (2.7, NO), (3, NO))

    # the only one left. It sings its part, and waits for the next voice, and there is none. It looks to where they stood
    a = r.anim('misc.alone', 4.5, HOLD)
    a.pos('jaw', (0, NO), (.3, NO), (.5, (0, -2, 0)), (1.3, (0, -2, 0)), (1.5, NO), (4.5, NO)).rot('chest', (0, NO), (.5, (-7, 0, 0)), (1.3, (-7, 0, 0)), (1.6, NO), (3.4, NO), (3.6, (14, 0, 0)),
          (4.0, (18, 0, 0)), (4.5, NO))
    a.rot('head', (0, NO), (.5, (-16, 0, 0)), (1.3, (-16, 0, 0)), (1.6, NO), (1.9, (0, 64, 0)), (2.4, (0, 64, 0)), (2.7, (0, -64, 0)), (3.2, (0, -64, 0)), (3.6, (24, 0, 0)), (4.1, (28, 0, 0)), (4.5, NO))
    a.scale('body', (0, WHOLE), (.5, (1.08, 1.01, 1.08)), (1.3, (1.08, 1.01, 1.08)), (1.6, WHOLE), (3.5, WHOLE), (3.7, (1.03, .9, 1.03)), (4.1, (1.03, .9, 1.03)), (4.5, WHOLE)).rot('book', (0, NO), (3.4, NO),
          (3.7, (30, 0, 0)), (4.1, (30, 0, 0)), (4.5, NO))


def sheet():
    """What they sing from. It is written for three."""
    key, pool = 'item.frostbound.last_carol', drop('minecraft:paper', 1, 1, chance=.06)
    pool['entries'][0]['modifier'] = [{'type': 'minecraft:set_name', 'target': 'item_name', 'name': {'translate': key}},
                                      {'type': 'minecraft:set_lore', 'mode': 'append', 'lore': [{'translate': key + '.lore', 'color': 'gray', 'italic': True}]}]
    return pool


B = '................'
CREATURES = {
    'fir_hedgehog': dict(
        name='Fir Hedgehog', rig=fir_hedgehog,
        voice={'ambient': ('Fir Hedgehog snuffles', loan('entity.fox.sniff', .7, 1.2)), 'hurt': ('Fir Hedgehog hurts', loan('entity.armadillo.hurt', .8, 1.2)),
              'death': ('Fir Hedgehog dies', loan('entity.armadillo.death', .8, 1.2))},
        sounds={'sniff': ('Fir Hedgehog sniffs', loan('entity.fox.sniff', .9, 1)), 'whoops': ('Fir Hedgehog slips', loan('entity.armadillo.hurt', .7, 1.4)), 'roll': ('A snowball rolls', loan('block.snow.step', 1, .8)),
                'thump': ('A snowball stops', loan('block.snow.place', 1.2, .6)), 'out': ('A snowball bursts', loan('block.snow.break', 1.3, .8), loan('entity.snowball.throw', .6, .7)),
                'again': ('Fir Hedgehog has seen nobody', loan('entity.fox.ambient', .5, 1.5))},
        loot=[drop('minecraft:stick', 0, 2), drop('minecraft:sweet_berries', 0, 2), drop('string_lights', 1, 1, chance=.08)],
        egg=('#3a5243', [('#2c4034', 6), ('#58785f', 6)], ([
            B, '.......g........', '......sgg.......', '.....ggggs......', '.....gagg.......', '....ssgggg......', '...gggghgss.....', '...gaggggggg....', '..sssggggagss...', '....ffffff......',
                  '....fkffkf......', '.....ffff.......',
            '......nn........', B, B, B], dict(g='#3f5e49', s='#dfe6e5', a='#f2b75c', h='#e39a5e', f='#bf9d77', k='#1b1310', n='#241714')))),
    'hollow_caroler': dict(
        name='Hollow Caroler', rig=hollow_caroler,
        voice={'ambient': ('Hollow Caroler hums', loan('entity.breeze.idle_ground', .5, .5)), 'hurt': ('Hollow Caroler cracks', loan('block.glass.hit', .8, .7), loan('block.wool.hit', .8, .7)),
               'death': ('A coat falls empty', loan('block.glass.break', .7, .6), loan('block.wool.break', 1, .5))},
        sounds={'page': ('Hollow Carolers look for the place', loan('item.book.page_turn', 1.2, .7)), 'low': ('The low voice begins', loan('block.note_block.didgeridoo', 1.6, .75)),
                'middle': ('The middle voice joins in', loan('block.note_block.flute', 1.6, .75)), 'high': ('The high voice joins in', loan('block.note_block.flute', 1.6, 1.12)),
                'chord': ('A chord hits', loan('entity.illusioner.cast_spell', 1, .7), loan('block.bell.resonate', .8, .6)),
                      'silenced': ('A caroler loses its place', loan('block.glass.hit', 1, .5), loan('item.book.put', 1.2, .6)),
                'alone': ('Hollow Caroler waits for the others', loan('block.note_block.flute', .7, .6)), 'crack': ('Ice cracks', loan('block.glass.break', .6, .8))},
        loot=[drop('minecraft:string', 0, 1), drop('minecraft:paper', 0, 1), sheet()],
        egg=('#4d4a44', [('#5f5b53', 6), ('#3b3935', 5)], ([
            B, B, '......hhhh......', '......hhhh......', '......gggg......', '....hhhhhhhh....', '.....iiiiii.....', '.....idiidi.....', '.....iiiiii.....', '......iddi......', '.....ggggg......',
                  '.......ggg......', '....pppppppp....',
            '....plplplpp....', B, B], dict(h='#2b2d2c', g='#5f7360', i='#a9b8b4', d='#14181a', p='#cfc6b2', l='#5d564a'))),
        spawns=(48, 1, 1), fear=10),
}
ITEMS = {}
WORDS = {'item.frostbound.last_carol': 'The Last Carol', 'item.frostbound.last_carol.lore': 'For three voices'}
SEEN = dict(id='nobody_saw_that', title='Nobody Saw That', text='Be there when a snowball at the foot of a slope puts out its nose', icon='string_lights')
TESTS = {'wild_pine_roll': 1500, 'wild_pine_roll_flat': 200, 'wild_pine_roll_no_way': 200, 'wild_pine_roll_blocked': 1500, 'wild_pine_roll_dug': 700, 'wild_pine_carol_left': 500, 'wild_pine_carol_places': 700, 'wild_pine_carol_near': 500,
      'wild_pine_carol_chord': 500, 'wild_pine_carol_cover': 500,
         'wild_pine_carol_dumb': 500, 'wild_pine_carol_bell': 500, 'wild_pine_carol_two': 500, 'wild_pine_carol_alone': 500, 'wild_pine_carol_three_come': 100}


def make():
    for voice in VOICES:
        png(Image.fromarray(hollow_caroler(voice).bake().texture), 'entity', f'hollow_caroler_{voice}')
