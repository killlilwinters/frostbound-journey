"""frozen_toybox_valley: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py."""
import math

from keys import at, pos, rot, sampled, scale
from riglib import _around
from wildkit import *

LAND = 'frozen_toybox_valley'

Z = (0, 0, 0)
YELLOW = ramp('#a5843b', '#bf9b48', '#d3b05b', '#e0c378', n=7)
WOOD = ramp('#7d6349', '#9a7d5e', '#b39473', '#c7ab8a', n=6)
RED = ramp('#74383a', '#8f484a', '#a55c5b', n=5)
GREEN = ramp('#45604f', '#597864', '#70907a', n=5)
BILL = ramp('#b0693a', '#c78149', '#d8995f', n=4)


def painted(f, tones, wood=WOOD, worn=.5, fall=1.3):
    """Painted wood that many hands have held: the grain shows through, and along the edges the paint is gone."""
    f.material(tones, grain=.7, fall=fall)
    for a in (*f.sides(), f.top):
        h, w = a.shape[:2]
        for y in range(h):                                                                # the grain runs along the board
            if f.rng.random() < .35:
                x0, long = int(f.rng.integers(0, w)), int(f.rng.integers(2, 6))
                for x in range(x0, min(w, x0 + long)):
                    a[y, x] = mix(a[y, x], tones[0], .4)
        for y in range(h):
            for x in range(w):
                edge = (y in (0, h - 1)) + (x in (0, w - 1))
                if edge and f.rng.random() < worn * .22 * edge:
                    a[y, x] = mix(a[y, x], f.pick(wood[2:]), .7)
    return f


# ------------------------------------------------------------------------------------------------ pull-along duck
STRING = 6                                                                                # how far a duckling keeps from whoever is before it
FIRST, NEXT = 17, 12                                                                      # from the middle of the duck to that of the first duckling, and from one to the next


def pull_along_duck():
    r = Rig('pull_along_duck', 64, seed=590, visible=(6, 2))
    root = r.bone('root')
    body = root.bone('body', (0, 3, 3))

    def plume(f):
        painted(f, YELLOW)
        for side in (f.left, f.right):                                                    # feathers, painted on with three strokes
            h, w = side.shape[:2]
            for k in range(3):
                x = (w - 4 - k * 2) if side is f.left else 3 + k * 2
                for y in range(2 + k, min(h - 1, 5 + k)):
                    if 0 <= x < w:
                        side[y, x] = mix(side[y, x], YELLOW[0], .35)

    def board(f):
        painted(f, GREEN, worn=.9, fall=.6)
    body.cube((-3, 2, -6), (6, 1, 12), board)
    body.cube((-3, 3, -5), (6, 5, 10), plume)
    body.cube((-2.5, 8, -2), (5, 1, 6), lambda f: painted(f, YELLOW[2:]))
    tail = body.bone('tail', (0, 7, 4.6), (28, 0, 0))
    tail.cube((-2, 6, 4.4), (4, 2, 3), lambda f: painted(f, YELLOW))
    body.cube((-2, 8, -5), (4, 2, 3), lambda f: painted(f, YELLOW[1:]), inflate=-.04)
    collar = body.bone('collar', (0, 9.6, -3.6))
    collar.cube((-2, 9.2, -5.4), (4, 1, 4), lambda f: painted(f, RED, worn=.7), inflate=.22)
    head = body.bone('head', (0, 10, -3.6))

    def face(f):
        painted(f, YELLOW[1:], fall=.8)
        for side, x in ((f.right, 3), (f.left, 1)):
            side[1, x] = C('#2a221c')
            side[2, x] = mix(side[2, x], BILL[1], .3)                                      # a cheek somebody has painted on
    head.cube((-2.5, 10, -6.4), (5, 5, 5), face)
    head.cube((-1.5, 11, -9.4), (3, 1, 3), lambda f: painted(f, BILL, worn=.6, fall=.3))
    jaw = head.bone('jaw', (0, 11, -6.4))
    jaw.cube((-1.5, 10.2, -8.6), (3, 1, 3), lambda f: painted(f, BILL[:3], worn=.3, fall=.3), inflate=-.12)
    head.cube((-.5, 14.6, -4.4), (1, 2, 1), lambda f: painted(f, YELLOW[1:], worn=.2), rot=(-24, 0, 0), pivot=(0, 15, -4))
    for side, sx in (('r', -1), ('l', 1)):
        wing = body.bone(f'wing_{side}', (sx * 3, 7.6, -1.5))
        wing.cube((3 if sx > 0 else -4, 4, -3), (1, 4, 7), plume, mirror=sx > 0, share='wing')

    def wheel(f, tones=RED):
        """Turned from one piece. A notch and a nail, so that one can see it turn."""
        painted(f, tones, worn=.5, fall=0)
        for a in (f.left, f.right):
            h, w = a.shape[:2]
            a[0, 0] = a[0, -1] = a[-1, 0] = a[-1, -1] = 0
            a[0, w // 2] = C(f.pick(WOOD[3:]))
            a[h // 2, w // 2] = C('#6f6a63')
        for a in (f.front, f.back, f.top, f.bottom):
            a[:] = [[f.pick(tones[:3]) for _ in range(a.shape[1])] for _ in range(a.shape[0])]
    for k, (side, sx, z) in enumerate((('fr', -1, -4), ('fl', 1, -4), ('hr', -1, 4), ('hl', 1, 4))):
        w = root.bone(f'wheel_{side}', (sx * 3.8, 2, z))
        for turn in (0, 45):                                                              # two squares make something round
            w.cube((3.2 if sx > 0 else -4.2, .5, z - 1.5), (1, 3, 3), wheel, mirror=sx > 0, share='wheel', rot=(turn, 0, 0), pivot=(sx * 3.8, 2, z), inflate=.08 if turn else .2)
    for z in (-4, 4):
        root.cube((-3, 1.5, z - .5), (6, 1, 1), lambda f: painted(f, WOOD, worn=0), share='axle', inflate=-.2)

    # three small ones, each on a string to the one before it
    for k in range(3):
        z = FIRST + k * NEXT
        hook = 6 if k == 0 else z - NEXT + 3                                              # where the string is tied: at the board of whoever goes before
        line = root.bone(f'string_{k}', (0, 2.4, hook))
        line.cube((-.5, 1.9, hook), (1, 1, z - 3 - hook), lambda f: f.material(ramp('#8f8371', '#b5a992', '#cfc5b0', n=4), grain=.8, fall=0), inflate=-.32)
        d = root.bone(f'duckling_{k}', (0, 0, z))
        b = d.bone(f'duckling_body_{k}', (0, 2, z + 1))
        b.cube((-2, 1.4, z - 3), (4, 1, 6), lambda f: painted(f, [GREEN, RED, WOOD][k], worn=.9, fall=.5), inflate=-.03)
        b.cube((-2, 2.4, z - 2.5), (4, 3, 5), lambda f: painted(f, YELLOW[2:]))
        b.cube((-1, 3.8, z + 2), (2, 1, 2), lambda f: painted(f, YELLOW[2:], worn=.2))
        h = b.bone(f'duckling_head_{k}', (0, 5.2, z - 1.2))

        def small(f):
            painted(f, YELLOW[2:], fall=.6)
            for side, x in ((f.right, 1), (f.left, 1)):
                side[1, x] = C('#2a221c')
        h.cube((-1.5, 5.2, z - 3), (3, 3, 3), small)
        h.cube((-1, 5.6, z - 4.6), (2, 1, 2), lambda f: painted(f, BILL, worn=.3, fall=.2), inflate=-.08)
        for n, (sx, dz) in enumerate(((-1, -1.8), (1, -1.8), (-1, 1.8), (1, 1.8))):
            w = d.bone(f'duckling_wheel_{k}{n}', (sx * 2.5, 1, z + dz))
            w.cube((2 if sx > 0 else -3, 0, z + dz - 1), (1, 2, 2), lambda f: painted(f, RED if k != 1 else GREEN, worn=.4, fall=0), inflate=-.02)

    long = 3.2
    a = r.anim('misc.idle', long, True)
    a.wave('head', (1.6, 0, 0)).wave('tail', (0, 9, 0), cycles=2).wave('jaw', (0, 0, 0))
    for k in range(3):
        a.wave(f'duckling_head_{k}', (3, 10, 0), phase=.3 * k, cycles=1 + k % 2)

    ducks = range(3)
    HOOK, TIED = 3, 2.4

    def row(a, *how):
        """Where the three are, for each (keys of its place, keys of how it is turned). Their wheels roll as far as they go, and the strings are always tied to whom they are tied: both are reckoned from that."""
        def place(k, t): return at(how[k][0], t), at(how[k][1], t)

        def hook(k, t, end):
            (x, y, z), (rx, ry, _) = place(k, t)
            p = _around((0, 2, 0), (rx, ry, 0))[:3, :3] @ np.array([0, TIED - 2, end * HOOK])
            return np.array([x, y + 2, z + FIRST + k * NEXT]) + p
        for k in ducks:
            when = [q[0] for keys in how[k] for q in keys]
            sampled(a, f'duckling_{k}', 'position', lambda t: place(k, t)[0], when)
            sampled(a, f'duckling_{k}', 'rotation', lambda t: place(k, t)[1], when)
            ways, roll = [0.], 0.
            for i in range(1, int(a.length * 100 + 1.5)):                                 # a wheel two units across: one radian to a unit
                (_, y0, z0), (_, y1, z1) = place(k, (i - 1) / 100)[0], place(k, i / 100)[0]
                roll += (z0 - z1) * 57.3 * (1 if max(y0, y1) < .3 else .4)
                ways.append(roll)
            for n in range(4):
                sampled(a, f'duckling_wheel_{k}{n}', 'rotation', lambda t: (ways[min(len(ways) - 1, round(t * 100))], 0, 0), when)

            def way(t):
                tied = np.array([0, TIED, 6.]) if k == 0 else hook(k - 1, t, 1)
                return tied, hook(k, t, -1) - tied
            turned = np.degrees(np.unwrap([math.atan2(*way(i / 100)[1][[0, 2]]) for i in range(int(a.length * 100 + 1.5))]))    # never the long way round

            def string(t):
                tied, to = way(t)
                far = max(.05, float(np.linalg.norm(to)))
                return tied - (0, TIED, 6 if k == 0 else FIRST + (k - 1) * NEXT + HOOK), (math.degrees(math.asin(to[1] / far)), float(turned[min(len(turned) - 1, round(t * 100))]), 0), (1, 1, far / (FIRST - HOOK - 6 if k == 0 else NEXT - 2 * HOOK))
            for n, what in enumerate(('position', 'rotation', 'scale')):
                sampled(a, f'string_{k}', what, lambda t: string(t)[n], when + ([q[0] for keys in how[k - 1] for q in keys] if k else []))
    STILL = ((0, Z),)

    a = r.anim('misc.count', 2.0, 'hold_on_last_frame')                                   # looks over its shoulder: one, two, three. Each of them answers with a jump
    rot(a, 'body', (0, Z), (.08, (0, -3, 0)), (.32, (0, 18, 0)), (.42, (0, 16, 0)), (1.6, (0, 16, 0)), (2.0, (6, 0, 0)))
    rot(a, 'head', (0, Z), (.06, (4, -8, 0)), (.3, (-4, 108, 0)), (.42, (0, 104, 0)), (.5, (12, 104, 0)), (.62, (0, 104, 0)), (.85, (12, 100, 0)), (.97, (0, 100, 0)), (1.2, (12, 96, 0)), (1.32, (0, 96, 0)), (1.56, (-6, 96, 0)), (1.86, (10, -6, 0)),
        (2.0, (12, 0, 0)))
    rot(a, 'jaw', (0, Z), *[p for t in (.45, .8, 1.15) for p in ((t, Z), (t + .08, (24, 0, 0)), (t + .18, Z))], (2.0, Z))
    rot(a, 'tail', (0, Z), (1.6, Z), (1.7, (0, 22, 0)), (1.8, (0, -22, 0)), (1.9, (0, 18, 0)), (2.0, Z))
    hops = []
    for k in ducks:
        t = .55 + .35 * k
        hops.append((((0, Z), (t, Z), (t + .11, (0, 3 + k, 0), 'stop'), (t + .22, Z, 'fall'), (t + .29, (0, .8, 0), 'stop'), (t + .36, Z, 'fall')), ((0, Z), (t, Z), (t + .08, (-10, 0, 0)), (t + .22, (4, 0, 0)), (t + .3, Z))))
        rot(a, f'duckling_head_{k}', (0, Z), (t - .08, (10, 0, 0)), (t + .1, (-26, 0, 0)), (t + .22, (12, 0, 0)), (t + .34, Z), (2.0, Z))
    row(a, *hops)

    a = r.anim('misc.dash', 1.2, 'hold_on_last_frame')                                    # head down and off. The wings go by the wheels (see ToyboxLooks), here they are only held higher
    rot(a, 'body', (0, (6, 0, 0)), (.14, (-11, 0, 0), 'stop'), (.4, (5, 0, 0)), (.7, (7, 0, 0)), (1.2, (6, 0, 0)))
    rot(a, 'head', (0, (12, 0, 0)), (.14, (4, 0, 0)), (.3, (24, 0, 0)), (.7, (14, 0, 0)), (1.2, (16, 0, 0)))
    rot(a, 'tail', (0, Z), (.2, (-20, 0, 0)), (.6, (-12, 0, 0)), (1.2, (-14, 0, 0)))
    for side, sx in (('l', -1), ('r', 1)):
        rot(a, f'wing_{side}', (0, Z), (.12, (0, 0, sx * 4)), (.3, (0, 0, sx * 16)), (1.2, (0, 0, sx * 14)))
    for k in ducks:
        rot(a, f'duckling_body_{k}', (0, Z), (.16 + .05 * k, Z), (.22 + .05 * k, (-12, 0, 0), 'stop'), *[(.34 + .05 * k + i * .12, (0, 0, (7 if (i + k) % 2 else -7))) for i in range(6)], (1.2, Z))
        rot(a, f'duckling_head_{k}', (0, Z), (.16 + .05 * k, Z), (.24 + .05 * k, (-28, 0, 0), 'stop'), (.5 + .05 * k, (-10, 0, 0)), (1.2, (-14, 0, 0)))

    a = r.anim('misc.brake', .8, 'hold_on_last_frame')                                    # there is the end. She leans against it with all she has, and slews. Behind her nobody has a brake
    NEARER = [-2.2, -3.4, -4.4]
    rot(a, 'body', (0, (6, 0, 0)), (.18, (21, 0, 0), 'stop'), (.32, (17, 0, 0)), (.6, (16, 0, 0)), (.8, (12, 0, 0)))
    rot(a, 'head', (0, (16, 0, 0)), (.06, (20, 0, 0)), (.24, (-36, 0, 0)), (.36, (-30, 0, 0)), (.8, (-26, 0, 0)))
    rot(a, 'jaw', (0, Z), (.08, Z), (.2, (32, 0, 0)), (.8, (26, 0, 0)))
    rot(a, 'tail', (0, (-14, 0, 0)), (.2, (-34, 0, 0)), (.5, (-20, 0, 0)), (.8, Z))
    for side, sx in (('l', -1), ('r', 1)):
        rot(a, f'wing_{side}', (0, (0, 0, sx * 14)), (.05, (0, 0, sx * 10)), (.24, (0, 0, sx * 56), 'stop'), (.5, (0, sx * 8, sx * 48)), (.8, (0, sx * 14, sx * 64)))
    rot(a, 'root', (0, Z), (.1, Z), (.3, (0, 8, 0)), (.55, (0, -7, 0)), (.72, (0, 2, 0)), (.8, Z))
    for k in ducks:
        rot(a, f'duckling_head_{k}', (0, (-14, 0, 0)), (.12, (-14, 0, 0)), (.34, (-32, 0, 0)), (.8, (-30, 0, 0)))
    row(a, *[(((0, Z), (.12, Z), (.8, (0, 0, NEARER[k]), 'fall')), STILL) for k in ducks])

    # one runs into the other, and the last one flies over all of them and sits on its mother's back
    def hits(k):
        return .12 + .22 * k
    ONTOP = (0, 9.2, -(FIRST + 2 * NEXT) + 3)
    CLOSE = [(0, 0, -6.4), (0, 0, -11.6)]
    BUMPS = [(0, 0, -6.9), (0, 0, -12.3)]
    a = r.anim('misc.pileup', 1.8, 'hold_on_last_frame')
    places_ = []
    for k in (0, 1):
        t = hits(k)
        again = ((hits(1), (0, 0, -6.2)), (hits(1) + .06, (0, 0, -6.9))) if k == 0 else ()    # pushed once more from behind
        places_.append((((0, (0, 0, NEARER[k])), (t, BUMPS[k], 'even'), (t + .12, tuple(v * .92 for v in CLOSE[k]), 'stop'), *again, ((hits(1) if k == 0 else t) + .24, CLOSE[k])), STILL))
        rot(a, f'duckling_body_{k}', (0, Z), (t, Z), (t + .07, (26, 0, 0), 'stop'), (t + .2, (-7, 0, 0)), (t + .32, Z), (1.8, Z))
        rot(a, f'duckling_head_{k}', (0, (-30, 0, 0)), (t, (-20, 0, 0)), (t + .08, (32, 0, 0), 'stop'), (t + .3, (0, 34 - 68 * k, 0)), (.95, (-10, 24 - 48 * k, 0)), (1.3, (-24, 22 - 44 * k, 0)), (1.8, (-22, 20 - 40 * k, 0)))
    t, land = .6, 1.18
    places_.append((((0, (0, 0, NEARER[2])), (t, (0, 0, -16.6), 'even'), (t + .3, (0, 16.5, -29), 'stop'), (land, ONTOP, 'fall'), (land + .1, (0, 11, ONTOP[2]), 'stop'), (land + .2, ONTOP, 'fall')),
                    ((0, Z), (t, Z), (t + .12, (-34, 0, 0)), (t + .36, (12, 90, 0)), (land, (0, 180, 0)))))                                          # the wrong way round
    row(a, *places_)
    rot(a, 'duckling_head_2', (0, (-30, 0, 0)), (t, (-24, 0, 0)), (t + .3, (-34, 0, 0)), (land, (-20, 0, 0)), (land + .08, (26, 0, 0), 'stop'), (land + .28, (-6, 0, 0)), (land + .4, Z), (1.8, Z))
    jolts = [(hits(k), v) for k, v in ((0, 9), (1, 6))]
    rot(a, 'body', (0, (12, 0, 0)), *[p for at_, v in jolts for p in ((at_, (5, 0, 0)), (at_ + .07, (-v, 0, 0), 'stop'), (at_ + .18, (3, 0, 0)))], (land, Z), (land + .08, (-11, 0, 0), 'stop'), (land + .26, (3, 0, 0)), (land + .4, Z), (1.8, Z))
    pos(a, 'body', (0, Z), (land, Z), (land + .07, (0, -.7, 0), 'stop'), (land + .2, (0, .2, 0)), (land + .3, Z), (1.8, Z))
    rot(a, 'head', (0, (-26, 0, 0)), *[p for at_, v in jolts for p in ((at_, (-18, 0, 0)), (at_ + .08, (-v * 3, 0, 0), 'stop'))], (.7, (-20, 0, 0)), (1.0, (-30, 0, 0)), (land, (-14, 0, 0)), (land + .1, (20, 0, 0), 'stop'), (land + .34, (-3, 0, 0)), (land + .46, Z), (1.8, Z))
    rot(a, 'jaw', (0, (26, 0, 0)), (.3, (10, 0, 0)), (land, (6, 0, 0)), (land + .08, (28, 0, 0)), (land + .3, Z), (1.8, Z))
    for side, sx in (('l', -1), ('r', 1)):
        rot(a, f'wing_{side}', (0, (0, sx * 14, sx * 64)), (.5, (0, 0, sx * 30)), (land, (0, 0, sx * 22)), (land + .1, (0, 0, sx * 62), 'stop'), (land + .34, (0, 0, sx * 18)), (1.7, Z), (1.8, Z))

    # a long look at each other. Then everybody goes back to his place as if it had been meant that way
    a = r.anim('misc.sort', 3.4, 'hold_on_last_frame')
    rot(a, 'head', (0, Z), (.3, Z), (.38, (3, -8, 0)), (.76, (-12, 114, 0)), (.86, (-10, 110, 0)), (1.6, (-10, 110, 0)), (1.72, (4, 108, 0)), (1.9, (-10, 110, 0)), (2.0, (-10, 110, 0)), (2.4, (-26, -4, 0)), (2.55, (-24, 0, 0)), (3.05, (-22, 0, 0)), (3.4, Z))
    rot(a, 'jaw', (0, Z), (1.66, Z), (1.74, (26, 0, 0)), (1.86, Z), (3.4, Z))
    rot(a, 'duckling_head_2', (0, Z), (.9, Z), (1.1, (-26, 0, 0)), (1.8, (-26, 0, 0)), (1.95, (22, 0, 0)), (2.2, (-14, 0, 0)), (2.44, (24, 0, 0)), (2.7, Z), (3.4, Z))
    back = []
    for k in (0, 1):                                                                      # the last one jumps down first, or there would be no room for it
        t = 2.42 - .16 * k
        back.append((((0, CLOSE[k]), (t, CLOSE[k]), (t + .55, (0, 0, .5)), (t + .7, Z)), STILL))
        rot(a, f'duckling_head_{k}', (0, (-22, 20 - 40 * k, 0)), (1.8, (-22, 20 - 40 * k, 0)), (2.0, (8, 0, 0)), (t + .2, (-10, 0, 0)), (t + .6, (6, 0, 0)), (t + .8, Z), (3.4, Z))
    back.append((((0, ONTOP), (1.9, ONTOP), (1.98, (0, 8.6, ONTOP[2])), (2.16, (0, 15, -25), 'stop'), (2.4, (0, 0, -5), 'fall'), (2.48, (0, 1.6, -3.4), 'stop'), (2.56, (0, 0, -2), 'fall'), (2.8, Z, 'stop')),
                 ((0, (0, 180, 0)), (1.98, (8, 180, 0)), (2.12, (-24, 230, 0)), (2.4, (6, 360, 0)), (2.56, (0, 360, 0)))))
    row(a, *back)
    rot(a, 'body', (0, Z), (1.9, Z), (1.98, (-5, 0, 0)), (2.12, (3, 0, 0)), (2.3, Z), (2.6, Z), (2.7, (0, 0, 7)), (2.8, (0, 0, -7)), (2.9, (0, 0, 5)), (3.0, (0, 0, -3)), (3.12, Z), (3.4, Z))                      # settles its feathers
    rot(a, 'tail', (0, Z), (2.66, Z), (2.76, (0, 26, 0)), (2.86, (0, -26, 0)), (2.96, (0, 20, 0)), (3.12, Z), (3.4, Z))
    for side, sx in (('l', -1), ('r', 1)):
        rot(a, f'wing_{side}', (0, Z), (2.6, Z), (2.7, (0, 0, sx * 20)), (2.8, (0, 0, sx * 6)), (2.9, (0, 0, sx * 14)), (3.1, Z), (3.4, Z))
    return r


# -------------------------------------------------------------------------------------------- jack-in-the-drift
PLUM = ramp('#5d4b57', '#77616f', '#8f7986', '#a693a0', n=7)
STRAW = ramp('#6f6550', '#877b63', '#a09378', n=5)
BLEACHED = ramp('#6c665f', '#8a837a', '#a7a096', n=6)
ICE = ramp('#5f8fa8', '#8ab8cb', '#b6d6e0', '#d8ebef', n=6)
RIME = ramp('#b3c8cf', '#d3e2e6', '#ecf4f5', n=4)
SNOW = ramp('#d6e2ea', '#e8f0f4', '#f8fbfc', n=4)
DARK = ramp('#15181b', '#1f2427', '#2b3134', n=4)
COILS, COIL = 15, 1.15
NOTES, NOTED = 22, 12                                                                     # how long the tune is (SONG in DriftJack), and how much of it the film hears
REACH = 6.5                                                                               # blocks from the middle of the box to where the head arrives


def jack_in_the_drift():
    r = Rig('jack_in_the_drift', 128, seed=77, visible=(14, 5))
    root = r.bone('root')
    box = root.bone('box', (0, 0, 0))

    def side(f):
        """Lozenges, once in two colors. The sun has taken one and the frost the other; what is left are two shades of the same."""
        f.material(PLUM, grain=.7, fall=1.0)
        for a in f.sides():
            h, w = a.shape[:2]
            if w < 4:
                continue
            for y in range(h):
                for x in range(w):
                    if (abs((x + .5) % 6 - 3) + abs((y + 1.5) % 8 - 4) * .75) < 2.1:
                        a[y, x] = mix(a[y, x], STRAW[2], .5)
            for x in range(w):                                                            # rime climbs up from the snow it stands in
                for y in range(h - int(f.rng.integers(1, 4)), h):
                    a[y, x] = mix(a[y, x], f.pick(RIME), .75)
    box.cube((-7, 0, -7), (14, 11, 1), side)
    box.cube((-7, 0, 6), (14, 11, 1), side)
    for sx in (-1, 1):
        box.cube((6 if sx > 0 else -7, 0, -6), (1, 11, 12), side, mirror=sx > 0, share='wall', inflate=-.02)
    box.cube((-6, .4, -6), (12, 1, 12), lambda f: f.material(DARK, grain=.6))
    for x, z in ((-7.4, -7.4), (5.4, -7.4), (-7.4, 5.4), (5.4, 5.4)):
        box.cube((x, 0, z), (2, 11, 2), lambda f: f.material(BLEACHED, grain=.8, fall=.9, streak=.6).rows(9, 11, RIME, jitter=0), share='post', inflate=.04)

    lid = box.bone('lid', (0, 11.2, 7))

    def top(f):
        f.material(BLEACHED, grain=.8, fall=.6)
        f.bottom[1:-1, 1:-1] = [[f.pick(DARK) for _ in range(f.w - 2)] for _ in range(f.d - 2)]
    lid.cube((-7.5, 11.1, -7.5), (15, 2, 15), top)

    def drift(f):
        f.material(SNOW, grain=.6, fall=.9)
        for a in f.sides():                                                               # it does not end in a straight line
            for x in range(a.shape[1]):
                if a.shape[0] > 1 and f.rng.random() < .4:
                    a[-1, x] = 0
    lid.cube((-7, 13, -6.6), (14, 2, 13), drift, inflate=.1)
    lid.cube((-5, 15, -3), (9, 1, 8), drift)
    lid.cube((-2, 16, 0), (5, 1, 4), drift)

    crank = box.bone('crank', (7.4, 8, 0))
    crank.cube((7.4, 7.5, -.5), (2, 1, 1), lambda f: f.material(ramp('#565149', '#77705f', n=3), grain=.5), inflate=-.02)
    crank.cube((8.6, 7.5, -.5), (1, 5, 1), lambda f: f.material(ramp('#565149', '#77705f', n=3), grain=.5), inflate=.06)
    crank.cube((9.4, 11.3, -.5), (3, 1, 1), lambda f: f.material(WOOD, grain=.6), inflate=.12)

    # what is inside: a spring of ice, and on it what is left of the jack
    neck = box.bone('neck', (0, 3, 0))

    def ring(f):
        f.material(ICE, grain=.5, fall=.4)
        f.alpha(228)
        for a in (f.top, f.bottom):
            a[1:-1, 1:-1] = 0
    for k in range(COILS):
        y = 3 + k * COIL
        c = neck.bone(f'coil_{k}', (0, y + .5, 0))
        c.cube((-3, y, -3), (6, 1, 6), ring, share='coil', inflate=-.02 if k % 2 else .04)
    bust = neck.bone('bust', (0, 3 + COILS * COIL, 0))
    b0 = 3 + COILS * COIL

    def motley(f):
        f.material(PLUM, grain=.8, fall=1.2, streak=.4)
        for a in (f.front, f.back):
            w = a.shape[1]
            half = a[:, :w // 2] if a is f.front else a[:, w // 2:]
            for y in range(half.shape[0]):
                for x in range(half.shape[1]):
                    half[y, x] = mix(half[y, x], STRAW[2], .55)
        f.frost(RIME, .35, depth=2)

    def spikes(f):
        """The ruff has frozen into teeth that point down."""
        f.material(ICE[2:], grain=.4, fall=.5)
        for a in f.sides():
            for x in range(a.shape[1]):
                if x % 3 == 0:
                    a[1:, x] = 0
                elif x % 3 == 1:
                    a[2:, x] = 0
        f.bottom[:] = 0
        f.alpha(225)
    bust.cube((-4.5, b0 + 3.6, -4.5), (9, 3, 9), spikes)
    bust.cube((-3, b0, -2.5), (6, 6, 5), motley, inflate=-.06)
    for name, sx in (('r', -1), ('l', 1)):
        arm = bust.bone(f'arm_{name}', (sx * 3.8, b0 + 5, 0), (0, 0, sx * -8))
        arm.cube((sx * 4 - 1, b0 - 4, -1), (2, 9, 2), motley, mirror=sx > 0, share='sleeve')
        for dx, long in ((-.5, 4), (.5, 3)):                                              # nothing comes out of the sleeves but this
            arm.cube((sx * 4 + dx - .5, b0 - 4 - long, -.5), (1, long, 1), lambda f: f.material(ICE[2:], grain=.4, fall=-.6).alpha(220), share=f'finger{long}', inflate=-.12)
    head = bust.bone('head', (0, b0 + 6.4, 0))
    h0 = b0 + 6.4

    def hollow(f):
        f.material(DARK, grain=.5, fall=.3)
        f.stamp('front', 1, 2, ['e..e'], {'e': '#9fc4cd'}, glow='e')
    head.cube((-3, h0 + .2, -2.6), (6, 6, 5), hollow)

    def hood(f):
        motley(f)
        f.front[2:-1, 1:-1] = 0
        f.front[1, 2:-2] = 0
        f.bottom[:] = [[f.pick(PLUM[:3]) for _ in range(f.w)] for _ in range(f.d)]
        for x in range(1, f.w - 1):                                                       # icicles along the brim, some of them long
            if f.front[1 if 2 <= x < f.w - 2 else 2, x, 3] == 0:
                for y in range(1 if 2 <= x < f.w - 2 else 2, (2, 3, 2, 4, 2)[x % 5]):
                    f.front[y, x] = f.pick(ICE[3:])
    head.cube((-3.5, h0, -3.5), (7, 7, 7), hood, inflate=.05)
    for name, place, turned, tone in (('m', (0, h0 + 6.6, -.5), (34, 0, 0), PLUM), ('r', (-2.8, h0 + 6, .5), (0, 0, 52), STRAW), ('l', (2.8, h0 + 6, .5), (0, 0, -52), PLUM)):
        horn = head.bone(f'horn_{name}', place, turned)
        x, y, z = place
        horn.cube((x - 1.5, y - .6, z - 1.5), (3, 4, 3), lambda f, tone=tone: f.material(tone, grain=.8, fall=.8, streak=.4), share=f'horn_{name}')
        end = horn.bone(f'horn_end_{name}', (x, y + 3.2, z), (46, 0, 0) if name == 'm' else (0, 0, 58 if name == 'r' else -58))
        end.cube((x - 1, y + 2.8, z - 1), (2, 4, 2), lambda f, tone=tone: f.material(tone, grain=.8, fall=-.6, streak=.4), share=f'horn_end_{name}')
        end.cube((x - .5, y + 6.6, z - .5), (1, 3, 1), lambda f: f.material(ICE[2:], grain=.4, fall=.6).alpha(222), share='horn_ice', inflate=-.05)                 # where the bells were

    long_ = REACH * 16 - (h0 + 3 - 3)                                                     # how much longer the spring has to get for the head to be there

    def slant(k, more):
        """The farther a spring is pulled out, the steeper its turns stand, so that each still reaches the next."""
        lean = min(58, 6 + math.degrees(math.asin(min(.8, max(0, more) / COILS / 8.5)))) * (1 if k % 2 else -1)
        return (lean * .7, 0, lean * .7)

    def spring(a, *keys):
        """(time, how much longer, how thick): the turns share it out among themselves, the bust gets all of it."""
        for k in range(COILS):
            a.pos(f'coil_{k}', *[(t, (0, more * k / COILS, 0)) for t, more, *_ in keys])
            a.rot(f'coil_{k}', *[(t, slant(k, more)) for t, more, *_ in keys])
        a.pos('bust', *[(t, (0, more, 0)) for t, more, *_ in keys])

    def pulled(a, *keys, sway=lambda t, u: (0, 0)):
        """The same with weight (see keys.py), and the turns between the box and the bust may swing or hang: sway(time, how far along) -> to the side, to the back."""
        when = [k[0] for k in keys]

        def turn(k, t):
            (more,), (x, z) = at(keys, t), sway(t, k / COILS)
            return x, more * k / COILS, z
        for k in range(COILS):
            sampled(a, f'coil_{k}', 'position', lambda t: turn(k, t), when)
            sampled(a, f'coil_{k}', 'rotation', lambda t: slant(k, at(keys, t)[0]), when)
        sampled(a, 'bust', 'position', lambda t: (0, at(keys, t)[0], 0), when)

    LOW, NONE, FULL = (0, -6, 0), (0, 0, 0), (1, 1, 1)
    OPEN = (-118, 0, 0)
    BOTH = (('r', -1), ('l', 1))
    a = r.anim('misc.idle', 2.4, True)                                                    # out, and never quite still
    a.rot('lid', (0, OPEN), (2.4, OPEN))
    a.wave('neck', (4, 0, 6)).wave('bust', (-5, 6, -8), phase=.12).wave('head', (6, 0, 9), phase=.3).wave('arm_r', (12, 0, 4), phase=.4).wave('arm_l', (-12, 0, 4), phase=.4)
    for name in 'mrl':
        a.wave(f'horn_{name}', (5, 0, 5), phase=.5)
    spring(a, (0, 0), (2.4, 0))
    a = r.anim('misc.shut', 2.0, True)
    a.pos('root', (0, LOW), (2, LOW)).scale('neck', (0, NONE), (2, NONE)).rot('lid', (0, Z), (2, Z))

    # For films only: in the game the crank goes by the tune, and the tune by somebody's steps. The last notes, a quarter of a second each, and what it does when the spring is let go
    a = r.anim('misc.tune', NOTED * .25, 'hold_on_last_frame')
    rot(a, 'crank', (0, ((NOTES - NOTED) * 45, 0, 0)), *[p for k in range(NOTED) for p in ((k * .25 + .001, ((NOTES - NOTED + k) * 45, 0, 0)), (k * .25 + .16, ((NOTES - NOTED + k + 1) * 45, 0, 0), 'stop'))], (a.length, (NOTES * 45, 0, 0)))
    rot(a, 'lid', (0, Z), *[p for k in range(NOTED) for p in ((k * .25 + .001, Z), (k * .25 + .04, (-11, 0, 0), 'stop'), (k * .25 + .16, Z, 'fall'))], (a.length, Z))
    a = r.anim('misc.unwinding', .6, 'hold_on_last_frame')
    rot(a, 'crank', (0, (NOTES * 45, 0, 0)), (.6, Z, 'stop'))
    a = r.anim('misc.turned_back', 1.35, 'hold_on_last_frame')                            # three times half round, by somebody's hand
    rot(a, 'crank', (0, Z), *[p for k in range(3) for p in ((k * .45 + .001, (-180 * k, 0, 0)), (k * .45 + .3, (-180 * (k + 1), 0, 0)))], (1.35, (-540, 0, 0)))

    a = r.anim('attack.hush', 1.2, 'hold_on_last_frame')                                  # not a sound. The box draws itself together, and everything on it that is loose begins to tremble
    pos(a, 'root', (0, LOW), (.12, (0, -5.4, 0)), (.24, LOW), (.4, LOW), (.85, (0, -3.4, 0)), (1.12, (0, -5.6, 0)), (1.2, (0, -5.8, 0)))
    scale(a, 'neck', (0, NONE), (1.2, NONE))
    scale(a, 'box', (0, FULL), (.4, FULL), (.85, (.96, 1.07, .96)), (1.12, (1.09, .8, 1.09), 'fall'), (1.2, (1.1, .78, 1.1)))
    tremble = [(.35 + i * .05, max(0, min(1, i / 13))) for i in range(17)]
    rot(a, 'box', (0, Z), (.35, Z), *[(t, (0, 0, (3 if i % 2 else -3) * v)) for i, (t, v) in enumerate(tremble)], (1.2, Z))
    rot(a, 'lid', (0, Z), (.05, (-9, 0, 0), 'stop'), (.13, Z, 'fall'), (.35, Z), *[(t, ((-12 if i % 2 else -1) * v, 0, 0)) for i, (t, v) in enumerate(tremble)], (1.2, Z))
    rot(a, 'crank', (0, Z), (.35, Z), *[(t, ((14 if i % 2 else -14) * v, 0, 0)) for i, (t, v) in enumerate(tremble)], (1.2, Z))

    # the lid flies up, the bust is out, and then it is there: on the fifth tick, as the game has it
    a = r.anim('attack.pop', 1.6, 'hold_on_last_frame')
    up, there = 13, .25
    pos(a, 'root', (0, (0, -5.8, 0)), (.1, (0, 1.8, 0), 'stop'), (.24, Z, 'fall'), (1.6, Z))
    scale(a, 'box', (0, (1.1, .78, 1.1)), (.09, (.93, 1.13, .93)), (.24, (1.05, .92, 1.05)), (.36, FULL), (1.6, FULL))
    kick = ((0, Z), (.12, Z), (.27, (-9, 0, 0), 'stop'), (.42, Z, 'fall'), (.5, (-3, 0, 0), 'stop'), (.58, Z, 'fall'), (.85, Z), (.98, (5, 0, 0), 'stop'), (1.12, Z, 'fall'), (1.6, Z))
    rot(a, 'box', *kick)                                                                  # it kicks, but that does not spoil its aim
    rot(a, 'lid', (0, Z), (.04, (-30, 0, 0), 'even'), (.12, (-140, 0, 0), 'stop'), (.26, (-104, 0, 0)), (.38, (-124, 0, 0)), (.5, OPEN), (.86, OPEN), (.98, (-144, 0, 0), 'stop'), (1.16, OPEN), (1.6, OPEN))
    scale(a, 'neck', (0, (.5, .1, .5)), (.07, FULL, 'stop'), (1.6, FULL))
    pos(a, 'neck', (0, (0, 4, 0)), (.1, (0, up, 0), 'stop'), (.66, (0, up, 0)), (.95, Z), (1.6, Z))
    lean = ((0, (16, 0, 0)), (.08, (34, 0, 0)), (.16, (84, 0, 0)), (there, (87, 0, 0)), (.6, (90, 0, 0)), (.8, (44, 0, 0)), (.98, (-24, 0, 0), 'stop'), (1.18, (14, 0, 0)), (1.38, (-7, 0, 0)), (1.6, Z))
    sampled(a, 'neck', 'rotation', lambda t: (at(lean, t)[0] - at(kick, t)[0], 0, 0), [k[0] for k in lean + kick])
    pulled(a, (0, (-10,)), (.08, (-3,), 'stop'), (.13, (long_ * .16,), 'fall'), (there, (long_,), 'even'), (.33, (long_ * .93,)), (.41, (long_ * .99,)), (.5, (long_ * .95,)), (.64, (long_ * .86,)), (.86, (long_ * .12,)), (.97, (-4,), 'stop'), (1.12, (5,)), (1.3, (-2,)), (1.6, (0,)),
           sway=lambda t, u: (3.2 * math.sin(2 * math.pi * (1.5 * u - 5 * (t - there))) * math.sin(math.pi * u) * max(0, 1 - (t - there) / .5) * (t > there - .05),
                              -5 * 4 * u * (1 - u) * max(0, math.sin(math.pi * min(1, max(0, (t - .28) / .52))))))                                                                      # it swings, and then it begins to hang
    rot(a, 'head', (0, (-10, 0, 0)), (.1, (-40, 0, 0)), (.2, (-86, 0, 0)), (there + .02, (-60, 0, 0), 'stop'), (.36, (-92, 0, 0)), (.6, (-70, 0, 0)), (.95, (22, 0, 0)), (1.18, (-14, 0, 0)), (1.6, Z))
    for name, sx in BOTH:
        rot(a, f'arm_{name}', (0, Z), (.08, (0, 0, sx * -6)), (.2, (-60, 0, sx * -16)), (there + .03, (-164, 0, sx * -22), 'stop'), (.4, (-128, 0, sx * -30)), (.6, (-120, 0, sx * -30)), (.95, (40, 0, sx * -40)), (1.2, (-24, 0, 0)), (1.6, Z))
    for name in 'mrl':
        rot(a, f'horn_{name}', (0, (30, 0, 0)), (.14, (52, 0, 0)), (.3, (-50, 0, 0)), (.44, (30, 0, 0)), (.64, (-10, 0, 0)), (1.0, (-24, 0, 0)), (1.25, (12, 0, 0)), (1.6, Z))

    def out(a, end, *pushed):
        rot(a, 'lid', (0, OPEN), *pushed, (end, OPEN))                                    # whoever leans back pushes it open farther
        return a
    a = out(r.anim('attack.lash', 1.0, 'hold_on_last_frame'), 1.0, (.06, OPEN), (.26, (-150, 0, 0)), (.38, (-154, 0, 0)), (.56, (-110, 0, 0)), (.7, OPEN), (.82, (-130, 0, 0)))    # leans back as far as it goes, and lets go of itself
    rot(a, 'neck', (0, Z), (.26, (-34, 0, 0)), (.34, (-38, 0, 0)), (.45, (64, 0, 0), 'fall'), (.52, (70, 0, 0), 'stop'), (.62, (54, 0, 0)), (.82, (-10, 0, 0)), (.92, (4, 0, 0)), (1.0, Z))
    pos(a, 'neck', (0, Z), (.34, Z), (.41, (0, 9, 0), 'stop'), (.62, (0, 9, 0)), (.82, Z), (1.0, Z))                           # over the rim, not through it
    pulled(a, (0, (0,)), (.26, (-5,)), (.34, (-6,)), (.45, (11,), 'fall'), (.52, (12.5,), 'stop'), (.62, (7,)), (.82, (-3,)), (.92, (1.5,)), (1.0, (0,)))
    rot(a, 'box', (0, Z), (.3, (-3, 0, 0)), (.4, Z), (.5, (7, 0, 0), 'stop'), (.66, Z, 'fall'), (1.0, Z))
    rot(a, 'head', (0, Z), (.26, (30, 0, 0)), (.38, (20, 0, 0)), (.47, (-60, 0, 0)), (.62, (-30, 0, 0)), (.82, (14, 0, 0)), (1.0, Z))
    for name, sx in BOTH:
        rot(a, f'arm_{name}', (0, Z), (.3, (48, 0, sx * -26)), (.38, (30, 0, sx * -26)), (.47, (-138, 0, sx * -8)), (.56, (-96, 0, sx * -10)), (.76, (30, 0, 0)), (1.0, Z))
    for name in 'mrl':
        rot(a, f'horn_{name}', (0, Z), (.3, (-24, 0, 0)), (.44, (30, 0, 0)), (.56, (-46, 0, 0)), (.8, (18, 0, 0)), (1.0, Z))

    # it has no feet. The whole box jumps, and the spring comes after. Off the ground on the fourth tick, down again on the sixteenth
    a = out(r.anim('misc.hop', 1.0, 'hold_on_last_frame'), 1.0, (.2, OPEN), (.34, (-148, 0, 0)), (.5, (-144, 0, 0)), (.74, (-112, 0, 0)), (.88, (-132, 0, 0)))
    scale(a, 'box', (0, FULL), (.17, (1.1, .78, 1.1)), (.26, (.93, 1.12, .93), 'stop'), (.42, FULL), (.78, (.97, 1.05, .97)), (.84, (1.1, .8, 1.1), 'stop'), (.93, (.99, 1.03, .99)), (1.0, FULL))
    rot(a, 'box', (0, Z), (.18, Z), (.34, (-13, 0, 0), 'stop'), (.6, (4, 0, 0)), (.78, (9, 0, 0)), (.85, Z), (1.0, Z))
    rot(a, 'neck', (0, Z), (.17, (13, 0, 0)), (.36, (-24, 0, 0)), (.62, (-6, 0, 0)), (.86, (30, 0, 0), 'stop'), (1.0, Z))
    pulled(a, (0, (0,)), (.17, (-6,)), (.34, (8,), 'stop'), (.6, (4,)), (.76, (6,)), (.87, (-8,), 'stop'), (.95, (3,)), (1.0, (0,)))
    rot(a, 'head', (0, Z), (.2, (-14, 0, 0)), (.42, (22, 0, 0)), (.76, (6, 0, 0)), (.88, (-26, 0, 0), 'stop'), (1.0, Z))
    for name, sx in BOTH:
        rot(a, f'arm_{name}', (0, Z), (.17, (10, 0, 0)), (.4, (0, 0, sx * -12)), (.7, (0, 0, sx * 58)), (.9, (0, 0, sx * -8), 'stop'), (1.0, Z))
    for name in 'mrl':
        rot(a, f'horn_{name}', (0, Z), (.3, (24, 0, 0)), (.7, (-34, 0, 0)), (.9, (26, 0, 0)), (1.0, Z))

    a = r.anim('misc.shutting', 1.4, 'hold_on_last_frame')                                # back in, the lid on top, and the snow closes round it
    rot(a, 'neck', (0, Z), (.3, (-10, 0, 0)), (.6, Z), (1.4, Z))
    scale(a, 'neck', (0, FULL), (.3, (1, 1.05, 1)), (.66, (.8, .3, .8), 'fall'), (.72, NONE), (1.4, NONE))
    pulled(a, (0, (0,)), (.3, (5,)), (.66, (-14,), 'fall'), (1.4, (-14,)))
    for name, sx in BOTH:
        rot(a, f'arm_{name}', (0, Z), (.3, (0, 0, sx * -10)), (.6, (-170, 0, 0)), (1.4, (-170, 0, 0)))
    rot(a, 'lid', (0, OPEN), (.46, (-126, 0, 0)), (.75, Z, 'fall'), (.83, (-12, 0, 0), 'stop'), (.91, Z, 'fall'), (1.4, Z))
    pos(a, 'root', (0, Z), (.75, Z), (.79, (0, -.6, 0), 'stop'), (.92, (0, -.6, 0)), (1.4, LOW))
    rot(a, 'box', (0, Z), (.9, Z), *[(.96 + i * .08, (0, 0, (3 if i % 2 else -3) * (1 - i / 6))) for i in range(6)], (1.4, Z))

    a = r.anim('misc.limp', 6.0, 'hold_on_last_frame')                                    # somebody has turned the crank all the way back. There is no spring left in it
    pos(a, 'root', (0, LOW), (.3, (0, .4, 0)), (.4, Z), (6, Z))
    rot(a, 'lid', (0, Z), (.22, (-14, 0, 0)), (.38, (-60, 0, 0)), (.56, (-128, 0, 0), 'fall'), (.68, (-112, 0, 0), 'stop'), (.8, OPEN), (6, OPEN))
    scale(a, 'neck', (0, NONE), (.44, NONE), (.58, (.8, .4, .8)), (.86, FULL), (6, FULL))
    pos(a, 'neck', (0, Z), (.8, (0, 10, 0)), (6, (0, 10, 0)))
    rot(a, 'neck', (0, Z), (.8, (6, 0, 0)), (.95, (12, 0, 0)), (1.35, (97, 0, 0), 'fall'), (1.5, (86, 0, 0), 'stop'), (1.65, (96, 0, 0), 'fall'), (1.8, (94, 0, 0)), (6, (94, 0, 0)))
    pulled(a, (0, (-8,)), (.8, (-4,)), (1.35, (-2,)), (1.5, (-7,)), (1.7, (-5,)), (1.9, (-6,)), (6, (-6,)))
    rot(a, 'bust', (0, Z), (.9, (-6, 0, 0)), (1.38, (36, 0, 0)), (1.56, (18, 0, 0)), (1.76, (28, 0, 0)), (1.95, (26, 0, 0)), (3.2, (26, 0, 5)), (4.6, (26, 0, -5)), (6, (26, 0, 0)))
    rot(a, 'head', (0, Z), (.9, (18, 0, 0)), (1.4, (12, 0, 0)), (1.6, (-8, 0, 0)), (1.85, (6, 0, 0)), (4.0, (6, 0, 0)), (4.2, (-22, 0, 0)), (4.5, (-18, 0, 0)), (4.8, (6, 0, 0)), (6, (6, 0, 0)))              # once it tries
    for name, sx in BOTH:
        rot(a, f'arm_{name}', (0, Z), (.95, (-20, 0, 0)), (1.4, (-100, 0, 0)), (1.7, (-184, 0, 0)), (2.0, (-172, 0, 0)), (6, (-174, 0, 0)))                                                        # the hands lie on the snow, not under it

    # and then it gathers itself up, a pull at a time, and closes the lid behind it
    a = r.anim('misc.slinking', 1.8, 'hold_on_last_frame')
    rot(a, 'neck', (0, (94, 0, 0)), (.25, (72, 0, 0)), (.35, (76, 0, 0)), (.6, (40, 0, 0)), (.7, (45, 0, 0)), (.95, Z), (1.8, Z))
    pos(a, 'neck', (0, (0, 10, 0)), (.6, (0, 10, 0)), (1.0, Z), (1.8, Z))
    pulled(a, (0, (-6,)), (.25, (-2,)), (.35, (-6,)), (.6, (-3,)), (.7, (-7,)), (1.2, (-14,)), (1.8, (-14,)))
    scale(a, 'neck', (0, FULL), (.9, FULL), (1.16, (.8, .3, .8), 'fall'), (1.2, NONE), (1.8, NONE))
    rot(a, 'bust', (0, (26, 0, 0)), (.25, (14, 0, -6)), (.6, (10, 0, 6)), (.95, Z), (1.8, Z))
    rot(a, 'head', (0, (6, 0, 0)), (.25, (26, 0, 0)), (.6, (30, 0, 0)), (.95, (24, 0, 0)), (1.8, (24, 0, 0)))
    for name, sx in BOTH:
        rot(a, f'arm_{name}', (0, (-174, 0, 0)), (.95, (-172, 0, sx * -6)), (1.8, (-172, 0, 0)))
    rot(a, 'lid', (0, OPEN), (1.0, (-124, 0, 0)), (1.3, Z, 'fall'), (1.37, (-8, 0, 0), 'stop'), (1.44, Z, 'fall'), (1.8, Z))
    pos(a, 'root', (0, Z), (1.3, Z), (1.8, LOW))
    return r


CREATURES = {
    'pull_along_duck': dict(
        name='Pull-Along Duck', rig=pull_along_duck,
        voice={'ambient': ('Pull-Along Duck clacks', loan('block.wooden_button.click_on', .5, .8), loan('block.wooden_button.click_off', .5, .9)), 'hurt': ('Pull-Along Duck hurts', loan('block.wood.hit', 1, 1.3)),
               'death': ('Pull-Along Duck falls apart', loan('block.wood.break', 1, 1.2))},
        sounds={'quack': ('Pull-Along Duck counts', loan('block.note_block.didgeridoo', .5, 1.7)), 'peep': ('Duckling answers', loan('block.note_block.flute', .35, 1.9)),
                'roll': ('Wooden wheels rattle', loan('block.wood.step', .5, 1.5)), 'brake': ('Something brakes too late', loan('block.grindstone.use', .35, 1.7)),
                'bump': ('Wood runs into wood', loan('block.wood.place', 1, 1.3))},
        loot=[drop('yellow_toy_planks', 0, 1), drop('minecraft:string', 0, 2), drop('minecraft:feather', 0, 1)],
        egg=('#d3b05b', [('#bf9b48', 6), ('#e0c378', 5)], ([
            '................', '................', '................', '................', '......k.........', '....oo..........', '....oo..........', '................', '....rrrrrr......',
            '................', '................', '....r.....r.....', '...rrr...rrr....', '....r.....r.....', '................', '................'], dict(r='#8f484a', o='#c78149', k='#2a221c')))),
    'jack_in_the_drift': dict(
        name='Jack-in-the-Drift', rig=jack_in_the_drift,
        voice={'ambient': ('Jack-in-the-Drift creaks', loan('block.wooden_trapdoor.open', .3, .5)), 'hurt': ('Jack-in-the-Drift hurts', loan('block.glass.hit', 1, .7), loan('block.wood.hit', 1, .7)),
               'death': ('Jack-in-the-Drift falls silent', loan('block.glass.break', 1, .6))},
        sounds={'note': ('A tune under the snow', loan('block.note_block.chime', .8, 1)), 'back': ('A crank turns back', loan('block.note_block.hat', .6, .6)),
                'hush': ('The tune stops', loan('block.wooden_trapdoor.close', .8, .6)), 'pop': ('Something springs', loan('entity.slime.jump', 1.3, .6), loan('entity.slime.jump', 1.3, .7)),
                'lash': ('Jack-in-the-Drift lashes out', loan('entity.breeze.whirl', .6, .7)), 'hop': ('A box jumps', loan('block.wood.fall', 1, .7)), 'shut': ('A lid falls shut', loan('block.barrel.close', .9, .6)),
                'limp': ('A spring goes slack', loan('entity.slime.squish', 1, .5))},
        spawns=(40, 1, 1), fear=8,
        loot=[drop('minecraft:ice', 0, 1), drop('minecraft:string', 0, 2), drop('minecraft:gold_nugget', 0, 3), drop('unfinished_tune', 1, 1, chance=.08)],
        egg=('#7d6875', [('#66525f', 6), ('#a09378', 4)], ([
            '................', '................', '................', '......ssss......', '.....ssssss.....', '....bbbbbbbb....', '....d.d.d.d.....', '................', '............m...',
            '.............m..', '............m...', '................', '................', '................', '................', '................'], dict(s='#e8f0f4', b='#8a837a', d='#5f8fa8', m='#77705f')))),
}


def unfinished_tune():
    """A strip of punched paper, rolled up at one end."""
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    key = dict(k='#6e5f49', d='#a8977a', m='#c4b494', b='#d8cbae', l='#e8dfc9', o='#5d4f3e', i='#a9cbd8', w='#dcebf0')
    rows = ['................', '..kkkk..........', '.kbllmkkk.......', '.klmdmkllkkk....', '.klkdmkblllbkk..', '.kldmmkbolbllbk.', '.kbmdmkbbbobbbk.', '..kbbdkbobbbobk.', '..kbbmkmbbobbbk.',
            '...kbbkmobbbmbk.', '...kbmkmmbmmbmk.',
            '....kbkdmommmik.', '....kmkkdmmmiwk.', '.....kk.kkdmiik.', '..........kkkk..', '................']
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != '.':
                img.putpixel((x, y), C(key[c]))
    return img


ITEMS = {'unfinished_tune': dict(name='Unfinished Tune', picture=unfinished_tune, desc='The last hole was never punched')}
WORDS = {}
SEEN = dict(id='no_brakes', title='No Brakes', text='Watch a Pull-Along Duck stop, and her ducklings not', icon='yellow_toy_planks')
TESTS = {'wild_toybox_duck': 900, 'wild_toybox_duck_no_way': 200, 'wild_toybox_tune': 500, 'wild_toybox_still': 400, 'wild_toybox_spring': 300, 'wild_toybox_aside': 300, 'wild_toybox_wall': 300,
        'wild_toybox_unwound': 500, 'wild_toybox_back_under': 600}


def make():
    """The rest of it, punched in gold."""
    write(f'{DATA}/frostbound/recipe/music_disc_from_unfinished_tune.json', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['SSS', 'STS', 'SSS'], 'key': {'S': 'minecraft:gold_nugget', 'T': FB + 'unfinished_tune'},
        'result': {'id': FB + 'music_disc_clockwork_toybox', 'count': 1}})
