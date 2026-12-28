"""gift_tundra: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py."""
import math
from wildkit import *

LAND = 'gift_tundra'

NO, WHOLE, GONE = (0, 0, 0), (1, 1, 1), (0, 0, 0)
HOLD = 'hold_on_last_frame'

# ----------------------------------------------------------------------------------------------------- parcel goose
DOWN = ramp('#7d7267', '#978b7e', '#aea295', '#c3b8ab', n=7)                             # a greylag: warm gray, so that one sees it on snow
BELLY = ramp('#c9bfb3', '#ddd5ca', '#ebe5dc', n=5)
FLIGHT = ramp('#564e48', '#6b625a', '#7f756b', n=4)
BILL = ramp('#b8733f', '#cf8a50', '#dfa268', n=4)
GOLD = ramp('#a47c33', '#c49a49', '#dab766', '#e9cd8b', n=6)
PAPER = {'green': ramp('#3f6b4c', '#4f7f5c', '#64936d', n=5), 'plum': ramp('#6f3f58', '#86506b', '#9a657e', n=5), 'rust': ramp('#94503a', '#ab644a', '#bf7b5e', n=5)}


def feathers(f):
    """Rows of them, each with a pale edge, and pale underneath."""
    f.material(DOWN[1:6], grain=.55, fall=.6)
    for side in f.sides():
        h, w = side.shape[:2]
        for y in range(h):
            for x in range(w):
                if y % 3 == 2 and (x + y) % 4 != 0:
                    side[y, x] = mix(side[y, x], DOWN[6], .5)
                low = y / max(1, h - 1)
                if low > .55:
                    side[y, x] = mix(side[y, x], f.pick(BELLY), min(.9, (low - .55) * 2.4))
    f.bottom[:] = [[f.pick(BELLY[:3]) for _ in range(f.w)] for _ in range(f.d)]


def ribbon(f):
    f.material(GOLD[1:5], grain=.6, fall=.7)


def parcel_goose():
    """It comes from the yard behind the workshop, where everything that lays lays something useful."""
    r = Rig('parcel_goose', 64, seed=811)
    root = r.bone('root')
    body = root.bone('body', (0, 5, 1))
    body.cube((-4, 4, -5), (8, 7, 11), feathers)
    body.cube((-3, 5, -7), (6, 5, 2), feathers)
    tail = body.bone('tail', (0, 9, 5.5), (16, 0, 0))
    tail.cube((-3, 7, 5), (6, 3, 4), feathers)

    def fan(f):
        f.material(FLIGHT, grain=.6, fall=.4)
        for side in (f.top, f.bottom):
            side[0] = [f.pick(BELLY[1:3]) for _ in range(f.w)]
    tail.cube((-2, 8, 9), (4, 1, 2), fan)

    def wing(f):
        feathers(f)
        for name in ('right', 'left'):                                                    # the long ones, folded one over the other toward the tail
            side = getattr(f, name)
            for y in range(side.shape[0]):
                for x in range(side.shape[1]):
                    back = x if name == 'left' else side.shape[1] - 1 - x
                    if back + y * .8 > 7.4:
                        side[y, x] = mix(f.pick(FLIGHT), DOWN[5], .35 if (back + y) % 3 == 0 else 0)
                    elif y == side.shape[0] - 1:
                        side[y, x] = C(f.pick(DOWN[1:3]))
        f.back[:] = [[f.pick(FLIGHT[:2]) for _ in range(f.w)] for _ in range(f.h)]
        f.bottom[:] = [[f.pick(FLIGHT[1:3]) for _ in range(f.w)] for _ in range(f.d)]
    for side, sx in (('r', -1), ('l', 1)):
        body.bone(f'wing_{side}', (sx * 4, 11, -2)).cube((4 if sx > 0 else -5, 6, -4), (1, 5, 11), wing, mirror=sx > 0, share='wing')
        leg = root.bone(f'leg_{side}', (sx * 2, 4.5, 1))
        leg.cube((sx * 2 - .5, .5, .5), (1, 4, 1), lambda f: f.material(BILL[:3], grain=.4), share='leg')
        leg.cube((sx * 2 - 1.5, 0, -2), (3, 1, 3), lambda f: f.material(BILL[:3], grain=.5), share='foot')

    neck = body.bone('neck', (0, 9.5, -5.5))
    neck.cube((-1.5, 8.5, -7.5), (3, 9, 3), lambda f: f.material(DOWN[2:6], grain=.6, fall=.4, streak=.4))
    neck.cube((-2, 9.6, -8), (4, 1, 4), ribbon)                                            # somebody was fond of it once
    bow = neck.bone('bow', (0, 10.2, -8))
    bow.cube((-3, 9.2, -9), (2, 2, 1), ribbon, share='loop', inflate=.02)
    bow.cube((1, 9.2, -9), (2, 2, 1), ribbon, share='loop', mirror=True, inflate=.02)
    bow.cube((-1, 9.2, -9.2), (2, 2, 1), lambda f: f.material(GOLD[:3], grain=.4))
    bow.cube((-1.6, 6.6, -8.6), (1, 3, 1), ribbon, share='end', rot=(0, 0, 8))
    bow.cube((.6, 6.6, -8.6), (1, 3, 1), ribbon, share='end', rot=(0, 0, -8))
    head = neck.bone('head', (0, 16.5, -6))

    def face(f):
        f.material(DOWN[2:6], grain=.5, fall=.5)
        for side, x in ((f.right, f.d - 2), (f.left, 1)):
            side[1, x] = C('#1d1715')
            side[1, x - 1 if side is f.right else x + 1] = mix(side[1, x - 1], BELLY[4], .5)
        f.front[2:, :] = [[f.pick(BILL[:2]) for _ in range(f.w)] for _ in range(f.h - 2)]
    head.cube((-2, 15.5, -10), (4, 4, 5), face)

    def bill(f):
        f.material(BILL[1:], grain=.5, fall=.6)
        for side in (f.right, f.left):
            side[-1] = [f.pick(BILL[:1]) for _ in range(side.shape[1])]
        f.front[:] = C('#e3c7a4')
    head.cube((-1, 16.5, -13), (2, 1, 3), bill)
    jaw = head.bone('jaw', (0, 16.5, -9.6))
    jaw.cube((-1, 15.6, -12.6), (2, 1, 3), lambda f: f.material(BILL[:3], grain=.4), inflate=-.06)
    moves_of_the_goose(r)
    return r


def flap(a, *keys):
    """What hangs at +x opens outward with -z."""
    a.rot('wing_l', *[(t, (0, 0, -v)) for t, v in keys]).rot('wing_r', *[(t, (0, 0, v)) for t, v in keys])


# How it pulls at the bow: when, how far it leans, how far it is back, and where the bow is by then (up, and toward the goose). BOW_AT: where the bow is for a goose that stands in front of it
BOW_AT = 7.6, -14.6
PULL = (.32, 12, -.3, (0, 0)), (.46, 13, -.3, (0, 0)), (.68, 0, .5, (.7, 1.3)), (.9, 11, -.2, (.1, .1)), (1.08, 13, -.3, (0, 0)), (1.26, -5, 1.3, (1, 1.9)), (1.36, -9, 1.8, (1.2, 2.4))


def bill_at(lean, back, y, z):
    """How neck and head have to be bent for the tip of the bill to be there."""
    def bent(v, a): return v[0] * math.cos(math.radians(a)) + v[1] * math.sin(math.radians(a)), v[1] * math.cos(math.radians(a)) - v[0] * math.sin(math.radians(a))
    foot = bent((4.5, -6.5), lean)
    y, z = y - 5 - foot[0], z - 1 - back - foot[1]
    far = lambda n, h: math.dist([u + v for u, v in zip(bent((7, -.5), lean + n), bent((-.3, -6.6), lean + n + h))], (y, z))
    n, h = min(((n, h) for n in range(0, 121, 2) for h in range(-80, 41, 2)), key=lambda v: far(*v))
    n, h = min(((n + i / 5, h + j / 5) for i in range(-12, 13) for j in range(-12, 13)), key=lambda v: far(*v))
    assert far(n, h) < .1, (lean, back, y, z, far(n, h))
    return round(n, 1), round(h, 1)


def moves_of_the_goose(r):
    a = r.anim('misc.idle', 4.0, True)
    a.wave('neck', (2.5, 0, 0)).wave('head', (-2, 0, 0), phase=.06).wave('tail', (0, 5, 0), cycles=4, steps=6).wave('bow', (3, 0, 0), phase=.15)

    # here? It has a very close look. No.
    a = r.anim('misc.inspect', 2.4, HOLD)
    a.rot('neck', (0, NO), (.12, (-7, 0, 0)), (.62, (92, 0, 0)), (.88, (92, 15, 0)), (1.2, (92, -16, 0)), (1.32, (92, -13, 0)), (1.84, (-8, 0, 0)), (2.4, NO))
    a.rot('head', (0, NO), (.12, (-4, 0, 0)), (.62, (-38, 0, 0)), (1.2, (-33, 0, 0)), (1.32, (-34, 0, 0)), (1.8, (4, 0, 0)), (1.92, (4, 32, 0)), (2.05, (4, -32, 0)), (2.18, (4, 22, 0)), (2.29, (4, -9, 0)), (2.4, NO))
    a.rot('body', (0, NO), (.12, (-3, 0, 0)), (.66, (12, 0, 0)), (1.3, (12, 0, 0)), (1.86, (-4, 0, 0)), (2.4, NO)).rot('tail', (0, NO), (.62, (18, 0, 0)), (.9, (16, 7, 0)), (1.2, (18, -7, 0)), (1.86, (-5, 0, 0)), (2.4, NO))
    a.rot('bow', (0, NO), (.2, (10, 0, 0)), (.7, (-44, 0, 0)), (.9, (-36, 0, 0)), (1.35, (-40, 0, 0)), (1.92, (16, 0, 0)), (2.15, (-6, 0, 0)), (2.4, NO))

    # here. It treads the snow flat, right, left, right, left, and watches its feet. Then it has a look to both sides whether it is alone
    a = r.anim('misc.tread', 2.5, HOLD)
    for side, first in (('r', 0), ('l', .25)):
        keys, high = [(0, NO)], [(0, NO)]
        for k in range(2):
            t = first + k * .5
            keys += [(t + .02, NO), (t + .15, (-28, 0, 0)), (t + .25, NO)]
            high += [(t + .02, NO), (t + .15, (0, 1.7, 0)), (t + .25, NO)]
        a.rot(f'leg_{side}', *keys, (2.5, NO)).pos(f'leg_{side}', *high, (2.5, NO))
    a.rot('body', (0, NO), (.15, (2, 0, 6)), (.4, (2, 0, -6)), (.65, (2, 0, 6)), (.9, (2, 0, -6)), (1.2, NO), (2.5, NO)).pos('body', (0, NO), (.15, (0, .3, 0)), (.27, (0, -.5, 0)), (.4, (0, .3, 0)), (.52, (0, -.5, 0)), (.65, (0, .3, 0)),
          (.77, (0, -.5, 0)), (.9, (0, .3, 0)), (1.02, (0, -.5, 0)), (1.25, NO), (2.5, NO))
    a.rot('neck', (0, NO), (.4, (48, 5, 0)), (.65, (45, -5, 0)), (.95, (48, 4, 0)), (1.45, (-10, 0, 0)), (2.2, (-9, 0, 0)), (2.5, NO))
    a.rot('head', (0, NO), (.4, (20, 0, 0)), (.95, (20, 0, 0)), (1.32, (4, 0, 0)), (1.64, (4, 58, 0)), (1.74, (4, 60, 0)), (2.12, (4, -56, 0)), (2.22, (4, -58, 0)), (2.5, NO))
    a.rot('tail', (0, NO), (.3, (10, -8, 0)), (.55, (10, 9, 0)), (.8, (10, -8, 0)), (1.05, (10, 6, 0)), (1.4, NO), (1.75, (0, -6, 0)), (2.15, (0, 6, 0)), (2.5, NO))

    # it is a matter of concentration. At 1.5 there it is, and the goose rises from it
    a = r.anim('misc.lay', 2.4, HOLD)
    down = (0, -2.6, 0)
    a.pos('body', (0, NO), (.4, down), (.8, (0, -2.9, 0)), (1.42, (0, -3, 0)), (1.76, (0, 2.2, -1)), (1.94, (0, -.7, 0)), (2.12, (0, .2, 0)), (2.4, NO))
    a.rot('body', (0, NO), (.4, (-8, 0, 0)), (.6, (-10, 0, 2)), (.76, (-10, 0, -2)), (.92, (-11, 0, 2)), (1.08, (-12, 0, -3)), (1.24, (-13, 0, 3)), (1.42, (-14, 0, 0)), (1.74, (18, 0, 0)), (2.0, (5, 0, 0)), (2.4, NO))
    a.scale('body', (0, WHOLE), (.4, (1.04, .97, 1)), (1.4, (1.12, 1.06, 1.05)), (1.62, (.96, 1.02, .98)), (1.85, WHOLE), (2.4, WHOLE))
    a.rot('neck', (0, NO), (.4, (14, 0, 0)), (.8, (6, 0, 0)), (1.42, (-12, 0, 0)), (1.72, (-24, 0, 0)), (2.0, (5, 0, 0)), (2.4, NO))
    a.pos('neck', (0, NO), (.4, (0, -1.5, 0)), (1.4, (0, .4, 0)), (1.7, (0, .8, 0)), (2.0, NO), (2.4, NO))
    a.rot('head', (0, NO), (.4, (-6, 0, 0)), (1.42, (-26, 0, 0)), (1.7, (-32, 0, 0)), (2.0, (7, 0, 0)), (2.4, NO)).rot('jaw', (0, NO), (1.42, NO), (1.56, (30, 0, 0)), (1.84, (24, 0, 0)), (2.0, NO), (2.4, NO))
    a.rot('tail', (0, NO), (.4, (24, 0, 0)), (1.42, (46, 0, 0)), (1.68, (64, 0, 0)), (1.86, (30, 14, 0)), (1.98, (14, -14, 0)), (2.1, (6, 8, 0)), (2.4, NO))
    for leg in ('leg_r', 'leg_l'):
        a.pos(leg, (0, NO), (1.6, NO), (1.77, (0, 1.6, 0)), (1.93, NO), (2.4, NO)).scale(leg, (0, WHOLE), (.4, (1, .5, 1)), (1.42, (1, .5, 1)), (1.72, WHOLE), (2.4, WHOLE))
    flap(a, (0, 0), (.4, 16), (1.4, 24), (1.64, 82), (1.78, 34), (1.92, 58), (2.12, 0), (2.4, 0))

    # round to have a look at it. The way it goes is not in here, only its feet
    a = r.anim('misc.turn', 1.2, HOLD)
    for side, first in (('r', 0), ('l', .15)):
        keys, high = [(0, NO)], [(0, NO)]
        for k in range(4):
            t = first + k * .28
            if t + .24 < 1.2:
                keys += [(t + .02, NO), (t + .12, (-20, 14, 0)), (t + .22, NO)]
                high += [(t + .02, NO), (t + .12, (0, 1.4, 0)), (t + .22, NO)]
        a.rot(f'leg_{side}', *keys, (1.2, NO)).pos(f'leg_{side}', *high, (1.2, NO))
    a.rot('neck', (0, NO), (.4, (16, -14, 0)), (.9, (16, -8, 0)), (1.2, (8, 0, 0))).rot('head', (0, NO), (.4, (8, -40, 0)), (.9, (10, -20, 0)), (1.2, (6, 0, 0)))
    a.rot('body', (0, NO), (.2, (0, 0, 4)), (.45, (0, 0, -4)), (.7, (0, 0, 4)), (.95, (0, 0, -3)), (1.2, NO)).rot('tail', (0, NO), (.4, (0, 14, 0)), (1.2, NO))

    # its best so far
    a = r.anim('misc.pride', 1.8, HOLD)
    a.rot('body', (0, NO), (.2, (6, 0, 0)), (.5, (-24, 0, 0)), (1.2, (-24, 0, 0)), (1.5, (-4, 0, 0)), (1.8, NO)).pos('body', (0, NO), (.5, (0, 1, 1)), (1.2, (0, 1, 1)), (1.5, NO), (1.8, NO))
    a.rot('neck', (0, (8, 0, 0)), (.2, (22, 0, 0)), (.5, (2, 0, 0)), (1.2, (2, 0, 0)), (1.8, (6, 0, 0))).pos('neck', (0, NO), (.5, (0, 1.2, 0)), (1.2, (0, 1.2, 0)), (1.8, NO))
    a.rot('head', (0, (6, 0, 0)), (.2, (10, 0, 0)), (.5, (-24, 0, 0)), (1.2, (-24, 0, 0)), (1.8, NO)).rot('jaw', (0, NO), (.5, NO), (.58, (32, 0, 0)), (.76, (6, 0, 0)), (.86, (34, 0, 0)), (1.08, (30, 0, 0)),
          (1.2, NO), (1.8, NO))
    flap(a, (0, 0), (.2, -2), (.42, 104), (.58, 48), (.74, 108), (.9, 50), (1.06, 104), (1.24, 40), (1.45, 0), (1.8, 0))
    a.rot('tail', (0, NO), (.5, (34, 0, 0)), (.7, (34, 16, 0)), (.9, (34, -16, 0)), (1.1, (34, 14, 0)), (1.4, NO), (1.8, NO)).rot('bow', (0, NO), (.5, (-20, 0, 0)), (.8, (8, 0, 0)), (1.1, (-12, 0, 0)), (1.8, NO))

    # but there is something about the bow
    a = r.anim('misc.notice', 1.6, HOLD)
    a.rot('neck', (0, (6, 0, 0)), (.3, (34, 0, 0)), (.66, (36, 0, 12)), (.86, (36, 0, 12)), (1.22, (36, 0, -14)), (1.6, (36, 0, -14)))
    a.rot('head', (0, NO), (.3, (4, 0, 0)), (.42, (6, 0, 0)), (.66, (6, 0, 28)), (.88, (6, 0, 28)), (1.2, (6, 0, -34)), (1.6, (6, 0, -34)))
    a.rot('body', (0, NO), (.3, (6, 0, 0)), (1.6, (8, 0, 0))).rot('tail', (0, NO), (.3, (6, 0, 0)), (1.6, (-10, 0, 0)))

    # just a little. And a little more, with both feet against it. Then it slips, and the goose sits down. As long as the bill has hold of it, it is where the bow is: compare misc.tug of the parcel
    a = r.anim('misc.tug', 2.4, HOLD)
    lean, back = [(0, 8)] + [(t, x) for t, x, _, _ in PULL], [(0, NO)] + [(t, (0, 0, z)) for t, _, z, _ in PULL]
    bill = [(t, bill_at(x, z, BOW_AT[0] + y, BOW_AT[1] + d)) for t, x, z, (y, d) in PULL]
    a.rot('neck', (0, (36, 0, -14)), *[(t, (n, 0, 0)) for t, (n, _) in bill], (1.5, (-14, 0, 0)), (1.68, (-24, 0, 0)), (1.92, (16, 0, 0)), (2.4, (30, 0, 0)))
    a.rot('head', (0, (6, 0, -34)), *[(t, (h, 0, 0)) for t, (_, h) in bill], (1.5, (-16, 0, 0)), (1.68, (6, 0, 0)), (1.92, (16, 0, 0)), (2.4, (12, 0, 0)))
    a.rot('jaw', (0, NO), (.2, (26, 0, 0)), (.36, (5, 0, 0)), (1.36, (5, 0, 0)), (1.48, (28, 0, 0)), (1.9, NO), (2.4, NO))
    a.rot('body', *[(t, (x, 0, 0)) for t, x in lean], (1.54, (-32, 0, 0)), (1.7, (-24, 0, 0)), (2.05, (4, 0, 0)), (2.4, (6, 0, 0)))
    a.pos('body', *back, (1.52, (0, 1, 2.4)), (1.68, (0, -2.6, 3)), (1.8, (0, -2.2, 2.8)), (2.1, (0, 0, .4)), (2.4, NO))
    for leg in ('leg_r', 'leg_l'):
        a.rot(leg, (0, NO), (1.12, NO), (1.36, (-14, 0, 0)), (1.54, (-62, 0, 0)), (1.7, (-70, 0, 0)), (1.8, (-64, 0, 0)), (2.1, NO), (2.4, NO)).pos(leg, (0, NO), (1.36, NO), (1.54, (0, .2, 1.7)), (1.7, (0, -2.7, 2.6)), (1.8, (0, -2.4, 2.4)), (2.1, NO), (2.4, NO))
    flap(a, (0, 0), (.45, 0), (.66, 12), (.9, 0), (1.12, 4), (1.36, 22), (1.52, 88), (1.66, 48), (1.8, 66), (2.05, 0), (2.4, 0))
    a.rot('tail', (0, (-10, 0, 0)), (.45, (-6, 0, 0)), (.66, (8, 0, 0)), (.95, (-4, 0, 0)), (1.36, (12, 0, 0)), (1.55, (34, 0, 0)), (1.8, (24, 0, 0)), (2.1, (-12, 0, 0)), (2.4, (-14, 0, 0)))

    # it looks at that. It looks at whoever is there. It was never here
    a = r.anim('misc.snub', 2.3, HOLD)
    a.rot('neck', (0, (30, 0, 0)), (.4, (31, 0, 0)), (.8, (4, 0, 0)), (1.2, (4, 0, 0)), (1.6, (-12, 0, 0)), (1.95, (-12, 0, 0)), (2.3, NO))
    a.rot('head', (0, (12, 0, 0)), (.4, (12, 0, 0)), (.78, (4, 48, 0)), (.95, (4, 48, 7)), (1.2, (5, 48, 0)), (1.62, (-26, -30, 0)), (1.95, (-25, -30, 0)), (2.3, NO))
    a.rot('body', (0, (6, 0, 0)), (.4, (6, 0, 0)), (.8, NO), (1.2, (1, 0, 0)), (1.6, (-8, 0, 0)), (1.95, (-8, 0, 0)), (2.3, NO)).rot('tail', (0, (-14, 0, 0)), (1.2, (-6, 0, 0)), (1.56, (26, 0, 0)), (1.68, (26, 18, 0)),
          (1.8, (26, -18, 0)), (1.92, (26, 12, 0)), (2.3, NO))
    flap(a, (0, 0), (1.35, 0), (1.55, 28), (1.75, 0), (2.3, 0))


def goose_parcel(wrap='green'):
    """As big as a goose can manage. The bow is never quite straight."""
    r = Rig('goose_parcel', 32, seed=823, visible=(1, 1))
    paper = PAPER[wrap]

    def wrapped(f):
        f.material(paper, grain=.55, fall=.7)
        for side in f.sides():                                                            # a thread of gold in the paper, and the ribbon that goes round
            for y in range(side.shape[0]):
                for x in range(side.shape[1]):
                    if (x + y * 2) % 5 == 0:
                        side[y, x] = mix(side[y, x], paper[4], .55)
            mid = side.shape[1] // 2
            side[:, mid - 1:mid + 1] = [[f.pick(GOLD[1:4]) for _ in range(2)] for _ in range(side.shape[0])]
    root = r.bone('root')
    box = root.bone('box', (0, 0, 0))
    box.cube((-3, 0, -3), (6, 4, 6), wrapped)

    def cover(f):
        wrapped(f)
        f.top[3:5, :] = [[f.pick(GOLD[2:5]) for _ in range(f.w)] for _ in range(2)]
        f.top[:, 3:5] = [[f.pick(GOLD[2:5]) for _ in range(2)] for _ in range(f.d)]
        f.bottom[:] = [[f.pick(paper[:2]) for _ in range(f.w)] for _ in range(f.d)]
    lid = box.bone('lid', (0, 4, 3))
    lid.cube((-4, 3.9, -4), (8, 2, 8), cover)
    knot = lid.bone('bow', (0, 5.8, 0), (0, 0, 13))                                          # not quite
    knot.cube((-1, 5.6, -1), (2, 2, 2), lambda f: f.material(GOLD[:4], grain=.5))
    for side, sx, tilt in (('r', -1, 18), ('l', 1, -10)):
        loop = knot.bone(f'loop_{side}', (sx, 6.4, 0), (0, 0, tilt))
        loop.cube((-4 if sx < 0 else 1, 5.7, -1), (3, 2, 2), ribbon, share='loop', mirror=sx > 0, inflate=.02)
    a = r.anim('misc.idle', 1.0, True)
    a.rot('root', (0, NO), (1, NO))
    a = r.anim('misc.land', .9, HOLD)                                                     # out from under the tail (the goose is at +z), and there it is
    a.scale('box', (0, (.2, .2, .2)), (.16, (.66, .8, .72)), (.3, (.95, 1.08, .95)), (.4, (1.14, .8, 1.14)), (.54, (.95, 1.07, .95)), (.7, (1.02, .98, 1.02)), (.9, WHOLE))
    a.pos('box', (0, (0, 3.4, 8)), (.16, (0, 3, 4)), (.34, NO), (.9, NO)).rot('box', (0, (-24, 0, 0)), (.2, (-12, 0, 0)), (.38, NO), (.9, NO))
    a.rot('bow', (0, (-40, 0, 0)), (.3, (-14, 0, 0)), (.44, (8, 0, 14)), (.62, (0, 0, -7)), (.78, (0, 0, 3)), (.9, NO))
    a = r.anim('misc.tug', 2.4, HOLD)                                                     # goes with the goose's own misc.tug, to the tick: as long as the bill has hold of the bow, it is where the bill is
    a.pos('bow', (0, NO), *[(t, (0, *way)) for t, _, _, way in PULL], (1.5, NO), (2.4, NO)).scale('bow', (0, WHOLE), (.46, WHOLE), (.68, (1, 1.2, 1)), (.9, WHOLE), (1.08, WHOLE), (1.36, (.94, 1.35, 1)), (1.5, WHOLE), (2.4, WHOLE))
    a.rot('bow', (0, NO), (.46, NO), (.68, (-14, 0, -10)), (.9, (0, 0, -6)), (1.08, (0, 0, -6)), (1.36, (-30, 0, -24)), (1.54, (14, 0, -54)), (1.72, (-5, 0, -32)), (1.9, (2, 0, -44)), (2.4, (0, 0, -40)))
    a.rot('loop_r', (0, NO), (1.36, NO), (1.56, (0, 0, 60)), (1.76, (0, 0, 42)), (2.4, (0, 0, 48))).rot('loop_l', (0, NO), (1.36, NO), (1.56, (0, 0, -22)), (1.76, (0, 0, -12)), (2.4, (0, 0, -16)))
    a.rot('box', (0, NO), (.46, NO), (.68, (-4, 0, 0)), (.86, NO), (1.12, NO), (1.36, (-8, 0, 0)), (1.5, (3, 0, 0)), (1.64, NO), (2.4, NO))
    a = r.anim('misc.spoiled', 1.0, True)                                                 # and so it stays
    a.rot('bow', (0, (0, 0, -40)), (1, (0, 0, -40))).rot('loop_r', (0, (0, 0, 48)), (1, (0, 0, 48))).rot('loop_l', (0, (0, 0, -16)), (1, (0, 0, -16)))
    a = r.anim('misc.open', .6, HOLD)
    a.rot('lid', (0, NO), (.12, (6, 0, 0)), (.3, (-118, 0, 0)), (.4, (-104, 0, 0)), (.6, (-110, 0, 0))).scale('box', (0, WHOLE), (.12, (1.08, .88, 1.08)), (.28, (.94, 1.14, .94)), (.42, WHOLE), (.6, (.5, .02, .5)))                             # empty paper: it falls in on itself
    return r


# ------------------------------------------------------------------------------------------------------ sackbearer
SHADE = ramp('#1f2227', '#2b2f35', '#393e45', '#4a5057', n=7)                            # what is left of a coat when all the color has gone home with somebody else
BURLAP = ramp('#3b342c', '#51483c', '#6a5f50', '#857864', n=7)
RIME = ramp('#75827f', '#9aa8a4', '#c0cbc7', '#dde5e2', n=6)
TRIM = ramp('#3f474a', '#59635f', '#76827f', '#98a5a1', n=6)                          # and what is left of its trimmings
DEEP = ramp('#08090a', '#101214', '#191c1e', n=3)
LEAN, ELBOW = 21, -122


def cloth(f):
    f.material(SHADE[1:6], grain=.75, fall=1.2, streak=.45)


def settled(f, much=.6, depth=1):
    """Rime as it lies on somebody who has been out for a long time."""
    lie = riglib._smooth(f.rng, max(1, f.d), f.w, 3)
    for y in range(f.d):
        for x in range(f.w):
            f.top[y, x] = mix(f.top[y, x], f.pick(TRIM[2:] + RIME[2:4]), min(1, max(0, much + lie[y, x] * .4)))
    for side in f.sides():
        lie = riglib._smooth(f.rng, 1, side.shape[1], 3)[0]
        for x in range(side.shape[1]):
            for y in range(min(depth, f.h)):
                side[y, x] = mix(side[y, x], f.pick(TRIM[1:5]), min(.85, max(.1, much * .8 + lie[x] * .4 - y * .25)))


def crust(f):
    """Where there was white fur there is rime."""
    f.material(TRIM[1:], grain=.9, fall=1.0)
    f.speckle(RIME[3:5], .10, faces=('top',))


def drip(f):
    f.material(RIME[2:], grain=.5, fall=-1.0).alpha(205)


def burlap(f):
    f.material(BURLAP[1:6], grain=.6, fall=1.3)
    for side in f.sides() + [f.top, f.bottom]:                                            # threads over and under
        for y in range(side.shape[0]):
            for x in range(side.shape[1]):
                if (x + y) % 2 == 0:
                    side[y, x] = mix(side[y, x], BURLAP[1], .16)


def big_sack(f):
    burlap(f)
    settled(f, .5, 2)
    for side in (f.back, f.left, f.right):                                                # frost climbs up from below, a patch, a seam
        h, w = side.shape[:2]
        climb = riglib._smooth(f.rng, 1, w, 4)[0]
        for x in range(w):
            for k in range(int(max(0, 2.2 + climb[x] * 1.6))):
                side[h - 1 - k, x] = mix(side[h - 1 - k, x], f.pick(RIME[1:4]), .75 - k * .2)
    patch = f.back[4:10, 3:9]
    for y in range(patch.shape[0]):
        for x in range(patch.shape[1]):
            edge = y in (0, 5) or x in (0, 5)
            patch[y, x] = C(f.pick(BURLAP[4:6])) if not edge else mix(patch[y, x], BURLAP[0], .7 if (x + y) % 2 else .2)
    for y in range(f.h):
        f.left[y, f.d // 2] = mix(f.left[y, f.d // 2], BURLAP[0], .7 if y % 3 else .1)


def sackbearer():
    """On the last night somebody's shadow went ahead of him with the sack, from door to door, as it did every year. He never came after. The cold has got up in it since."""
    r = Rig('sackbearer', 128, seed=857, visible=(5, 4))
    root = r.bone('root')
    for side, sx in (('r', -1), ('l', 1)):
        leg = root.bone(f'leg_{side}', (sx * 3.6, 12, .5))
        leg.cube((sx * 3.6 - 2, 4, -1.5), (4, 8, 4), cloth, mirror=sx > 0, share='shin')
        leg.cube((sx * 3.6 - 2.5, 0, -4), (5, 4, 7), lambda f: (f.material(SHADE[:4], grain=.6, fall=.8), settled(f, .25, 1)), mirror=sx > 0, share='boot')
    body = root.bone('body', (0, 14, 0))

    def skirt(f):
        cloth(f)
        mid = f.w // 2
        for y in range(f.h):                                                              # the edge of the coat, once trimmed
            for x in (mid - 1, mid):
                f.front[y, x] = mix(f.front[y, x], f.pick(TRIM[:4]), .7 if f.rng.random() < .8 else .15)
        f.rows(f.h - 3, f.h, TRIM[1:5])
        for side in f.sides():
            for x in range(side.shape[1]):
                side[f.h - 3, x] = mix(SHADE[3], side[f.h - 3, x], float(f.rng.random()) * .8)
        f.tatter(2)
        f.bottom[:] = 0
    body.cube((-7, 3, -5), (14, 15, 10), skirt)
    for k, (x, z, long) in enumerate(((-6.4, -4.6, 3), (-3.4, -4.7, 2), (3.8, -4.7, 3), (6.4, -2, 2), (6.4, 3, 3), (2, 4.6, 2), (-4, 4.6, 3), (-6.4, 1, 2))):
        body.cube((x - .5, 4.6 - long, z - .5), (1, long, 1), drip, share=f'hem_{long}', inflate=-.12)
    torso = body.bone('torso', (0, 17, 0), (LEAN, 0, 0))

    def coat(f):
        cloth(f)
        settled(f, .55, 2)
        mid = f.w // 2
        for y in range(f.h):
            for x in (mid - 1, mid):
                f.front[y, x] = mix(f.front[y, x], f.pick(TRIM[:4]), .7 if f.rng.random() < .8 else .15)
        for side in f.sides():                                                            # the belt
            side[f.h - 3:f.h - 1] = [[f.pick(DEEP[1:]) for _ in range(side.shape[1])] for _ in range(2)]
    torso.cube((-7.5, 16, -5.5), (15, 13, 11), coat)
    torso.cube((-5.5, 28.6, -4.5), (11, 2, 9), lambda f: (crust(f)))                        # the collar

    head = torso.bone('head', (0, 30, -2), (-LEAN + 5, 0, 0))

    def hood(f):
        cloth(f)
        f.front[1:, 1:-1] = [[f.pick(DEEP) for _ in range(f.w - 2)] for _ in range(f.h - 1)]
        f.stamp('front', 2, 3, ['e..e'], dict(e='#93a19b'), glow='e')
        f.bottom[:] = [[f.pick(DEEP) for _ in range(f.w)] for _ in range(f.d)]
    head.cube((-4, 29, -7.5), (8, 8, 8), hood)
    beard = head.bone('beard', (0, 31, -7.5))                                               # a beard of ice. It has never been combed
    beard.cube((-3.5, 28, -8.6), (7, 4, 1), lambda f: f.material(RIME[1:], grain=.7, fall=.8).stamp('front', 0, 0, ['--...--'], {}).alpha(225))
    for k, (x, z, long) in enumerate(((-2.8, -8.3, 4), (-1.3, -8.5, 7), (.4, -8.5, 9), (1.9, -8.4, 6), (-3.3, -7.2, 2), (3.3, -7.2, 3))):
        beard.cube((x - .5, 28.4 - long, z - .5), (1, long, 1), drip, share=f'beard_{long}', inflate=.12)
    head.cube((-4.5, 35.6, -8), (9, 2, 9), crust)
    cap = head.bone('cap', (0, 37, -3), (-14, 0, 6))
    cap.cube((-3.5, 37, -6.5), (7, 3, 7), lambda f: (cloth(f), settled(f, .3)))
    limp = cap.bone('limp', (0, 39, -1), (-74, 0, 14))
    limp.cube((-2, 38.6, -3), (4, 6, 4), cloth)
    end = limp.bone('end', (0, 44, -1), (-52, 0, 4))
    end.cube((-1.5, 43.4, -2.4), (3, 5, 3), cloth)
    end.cube((-2, 48, -3), (4, 4, 4), crust)

    for side, sx in (('r', -1), ('l', 1)):
        arm = torso.bone(f'arm_{side}', (sx * 8.8, 27.5, 0), (-20 if sx < 0 else -6, 0, -sx * -3))
        arm.cube((sx * 8.8 - 2.5, 19.5, -2.5), (5, 10, 5), lambda f: (cloth(f), settled(f, .5, 2)), mirror=sx > 0, share='sleeve')
        fore = arm.bone(f'fore_{side}', (sx * 8.8, 20.5, 0), (ELBOW if sx < 0 else -22, 0, 0))
        fore.cube((sx * 8.8 - 2, 13, -2), (4, 8, 4), cloth, mirror=sx > 0, share='fore')
        fore.cube((sx * 8.8 - 2.5, 12, -2.5), (5, 2, 5), crust, share='cuff')
        fore.cube((sx * 8.8 - 2, 8.4, -2), (4, 4, 4), lambda f: f.material(SHADE[:3], grain=.6, fall=.6), mirror=sx > 0, share='mitten')
        fore.cube((sx * 8.8 - (2.9 if sx > 0 else -1.9), 10, -1), (1, 2, 2), lambda f: f.material(SHADE[:3], grain=.6), share='thumb')

    sack = torso.bone('sack', (-8.8, 29.6, -7))
    sack.cube((-10.3, 29.6, -10), (3, 3, 17), burlap)
    sack.cube((-10.8, 29.2, -8.6), (4, 4, 3), lambda f: f.material(BURLAP[:3], grain=.6))        # where it is gathered
    bag = sack.bone('bag', (-6, 30, 6), (-LEAN + 3, 0, 0))
    bag.cube((-10, 24, 5.4), (9, 7, 8), burlap)
    bag.cube((-11, 9, 5.8), (17, 16, 12), big_sack)
    bag.cube((-12, 5.6, 6.6), (19, 9, 12), lambda f: big_sack_low(f))
    for k, (x, y, z) in enumerate(((-3.6, 12.6, 14.6), (-9.6, 15, 12.6), (3, 9.8, 13.8))):        # whoever is in there has knees
        bag.bone(f'kick_{k}', (x + 1.5, y + 1.5, 13)).cube((x, y, z), (4, 4, 3), burlap, share='kick')
    for k, (x, y, z, turn) in enumerate(((-7.4, 14, 17.84, 24), (-1.6, 16.6, 17.84, -18), (2.6, 11.4, 17.84, 12))):
        slit = bag.bone(f'slit_{k}', (x + 1, y + 3, z), (0, 0, turn))
        slit.cube((x, y, z - .4), (2, 6, 1), lambda f: (f.material(DEEP, grain=.5), f.stamp('back', 0, 0, ['b.', '..', '.b', '..', 'b.', '.b'], dict(b=BURLAP[5]))), share='slit')

    maw = torso.bone('maw', (0, 19, -9), (-LEAN, 0, 0))                                          # the same sack from its other side
    dark = lambda f: (f.material(DEEP, grain=.7), f.speckle(BURLAP[0], .10))

    def wall(inner):
        def paint(f):
            burlap(f)
            face = getattr(f, inner)
            h, w = face.shape[:2]
            for y in range(h):
                for x in range(w):
                    face[y, x] = C(f.pick(DEEP + [BURLAP[0]]))
        return paint
    maw.cube((-9, 3, -12), (18, 20, 1), lambda f: (big_sack_flat(f), dark_front(f)))
    maw.cube((-10, 3, -21), (1, 20, 10), wall('left'), share='wall_r')
    maw.cube((9, 3, -21), (1, 20, 10), wall('right'), share='wall_l')
    maw.cube((-10, 23, -21), (20, 1, 10), wall('bottom'))
    maw.cube((-10, 2, -21), (20, 1, 10), wall('top'))
    roll = lambda f: (f.material(BURLAP[3:], grain=.6, fall=.6), f.speckle(RIME[2:4], .14))
    maw.cube((-11, 22.6, -22), (22, 2, 2), roll, share='roll')
    maw.cube((-11, 1.4, -22), (22, 2, 2), roll, share='roll')
    maw.cube((-11, 3.4, -22), (2, 19, 2), roll, share='rim')
    maw.cube((9, 3.4, -22), (2, 19, 2), roll, share='rim')
    moves_of_the_shadow(r)
    return r


def big_sack_low(f):
    burlap(f)
    for side in f.sides():
        h, w = side.shape[:2]
        climb = riglib._smooth(f.rng, 1, w, 4)[0]
        for x in range(w):
            for k in range(int(max(1, 3 + climb[x] * 2))):
                side[h - 1 - k, x] = mix(side[h - 1 - k, x], f.pick(RIME[1:4]), .8 - k * .17)
    f.top[:] = [[mix(f.pick(BURLAP[4:6]), RIME[3], .35 * float(f.rng.random())) for _ in range(f.w)] for _ in range(f.d)]


def big_sack_flat(f):
    burlap(f)


def dark_front(f):
    """What one sees who looks in. Right at the back there is the corner of something wrapped."""
    h, w = f.front.shape[:2]
    for y in range(h):
        for x in range(w):
            f.front[y, x] = C(f.pick(DEEP))
    f.stamp('front', 3, h - 6, ['ppgpp', 'ppgpp', 'ggggg', 'ppgpp', 'ppgpp', 'ppgpp'], dict(p='#241d22', g='#3a3222'))
    f.stamp('front', 10, h - 4, ['qqgqqq', 'gggggg', 'qqgqqq', 'qqgqqq'], dict(q='#1c2420', g='#332e20'))


def moves_of_the_shadow(r):
    def act(name, long, loop=HOLD, carried=True):
        """Always either the sack or its open mouth, and nothing cut unless the renderer says so."""
        a = r.anim(name, long, loop)
        for k in range(3):
            a.scale(f'slit_{k}', (0, GONE), (long, GONE))
        a.scale('sack', (0, WHOLE if carried else GONE), (long, WHOLE if carried else GONE)).scale('maw', (0, GONE if carried else WHOLE), (long, GONE if carried else WHOLE))
        return a

    def fist(arm, fore):
        """Where the right hand is, as the torso sees it, with these two bones turned by so much."""
        m = np.eye(4)
        for name, turn in (('arm_r', arm), ('fore_r', fore)):
            bone = r.by_name[name]
            m = m @ riglib._around(bone.pivot, [bone.rot[i] + turn[i] for i in range(3)])
        return (m @ np.array([-8.8, 10.4, 0, 1]))[:3]

    def held(a, arm, fore):
        """The sack is in the right hand, wherever that goes. So that it stays there the whole clip is written down in small steps."""
        a.rot('arm_r', *arm).rot('fore_r', *fore)
        rest = fist(NO, NO)
        steps = sorted({round(k * .05, 4) for k in range(int(a.length / .05) + 1)} | {a.length} | {t for ways in a.tracks.values() for keys in ways.values() for t, _ in keys})
        for ways in a.tracks.values():
            for what, keys in ways.items():
                ways[what] = [(t, tuple(round(v, 2) for v in riglib._sample(keys, t))) for t in steps if keys[0][0] <= t] if len({v for _, v in keys}) > 1 else keys
        a.pos('sack', *[(t, tuple(round(float(v), 2) for v in fist(riglib._sample(arm, t), riglib._sample(fore, t)) - rest)) for t in steps])
        a.dense = True

    # Over the head with it: the neck goes round the fist, half round, and the bag at the end of the neck as well, a little later, so that in front of him it hangs again.
    # There it gives way from in front, and the open mouth comes out of it, at the same place and as big. BACK is how far the bag then lies behind the mouth, flat.
    OVER, BACK = (180, 0, 0), (0, 0, -11.5)

    a = act('misc.idle', 5.0, True)
    a.wave('torso', (1.5, 0, 0)).wave('head', (1.6, 0, 0), phase=.12).wave('beard', (2, 0, 0), phase=.2).wave('arm_l', (2.5, 0, 0), phase=.15).wave('sack', (1.2, 0, .8), phase=.08).wave('limp', (0, 0, 3), phase=.3)

    # the sack is also something one can hit people with
    a = act('attack.swat', .6)
    a.rot('torso', (0, NO), (.18, (-10, 26, 0)), (.32, (14, -34, 0)), (.42, (12, -30, 0)), (.6, NO))
    a.rot('arm_l', (0, NO), (.18, (20, 0, -16)), (.32, (-88, 14, -10)), (.42, (-76, 10, -8)), (.6, NO)).rot('sack', (0, NO), (.18, (0, 4, 0)), (.34, (4, -12, 0)), (.6, NO))
    a.rot('head', (0, NO), (.18, (0, -20, 0)), (.32, (-6, 28, 0)), (.6, NO))

    # it comes off the shoulder, over his head, and hangs before him. Then he opens it, and holds it so that one can see how much room there is
    a = act('attack.open', 1.8)
    a.rot('torso', (0, NO), (.26, (-15, -6, 0)), (.42, (-12, 0, 0)), (.66, (7, 4, 0)), (.8, (5, 0, 0)), (.98, (-3, 0, 0)), (1.2, (2, 0, 0)), (1.6, (-7, 0, 0)), (1.8, (-10, 0, 0)))
    a.rot('head', (0, NO), (.26, (12, 6, 0)), (.66, (-14, 0, 0)), (.84, (2, 0, 0)), (1.2, (2, 0, 0)), (1.36, (2, 0, 16)), (1.62, (4, 0, 16)), (1.8, (6, 0, 8)))
    a.rot('sack', (0, NO), (.24, (-12, 0, 0)), (.44, (84, 0, 0)), (.64, (168, 0, 0)), (.8, (176, 0, 0)), (.95, OVER), (1.8, OVER))
    a.rot('bag', (0, NO), (.26, (-10, 0, 0)), (.46, (48, 0, 0)), (.64, (92, 0, 0)), (.82, (192, 0, 0)), (.97, (175, 0, 0)), (1.1, OVER), (1.8, OVER))
    a.pos('bag', (0, NO), (.98, NO), (1.28, BACK), (1.8, BACK)).scale('bag', (0, WHOLE), (.3, (1.03, .97, 1.03)), (.48, (.95, 1.06, .95)), (.68, (1.02, 1, 1.02)), (.8, (1.06, .94, 1.06)), (.94, WHOLE), (1.28, (.92, .86, .08)), (1.8, (.92, .86, .08)))
    a.scale('sack', (0, WHOLE), (1.12, WHOLE), (1.3, (.7, .7, .2)), (1.34, GONE), (1.8, GONE))
    a.rot('arm_l', (0, NO), (.26, (10, 0, -10)), (.46, (-70, 0, -10)), (.7, (-74, 14, -2)), (.95, (-60, 12, -6)), (1.3, (-62, 8, -14)), (1.8, (-66, 10, -16))).rot('fore_l', (0, NO), (.46, (-30, 0, 0)), (.95, (-34, 0, 0)), (1.3, (-10, 0, 0)), (1.8, (-8, 0, 0)))
    a.scale('maw', (0, GONE), (.98, GONE), (.99, (.74, .8, .06)), (1.28, (1.03, 1.02, .95)), (1.42, WHOLE), (1.6, (1.03, 1.03, 1)), (1.8, (1.06, 1.05, .92)))
    a.rot('maw', (0, NO), (1.1, NO), (1.26, (-5, 0, 0)), (1.4, (0, 0, 3)), (1.54, (0, 0, -3)), (1.68, NO), (1.8, (8, 0, 0))).rot('beard', (0, NO), (.28, (-14, 0, 0)), (.68, (18, 0, 0)), (.95, (-4, 0, 0)), (1.15, NO), (1.8, NO))
    a.rot('limp', (0, NO), (.28, (16, 0, 0)), (.68, (-34, 0, 0)), (.95, (10, 0, 0)), (1.2, NO), (1.8, NO)).pos('body', (0, NO), (.26, (0, -1.6, .4)), (.44, (0, .8, 0)), (.7, (0, -1.2, 0)), (.95, NO), (1.6, (0, -.6, 1.5)), (1.8, (0, -1, 2.4)))
    a.rot('leg_r', (0, NO), (1.5, NO), (1.8, (16, 0, 0))).rot('leg_l', (0, NO), (1.5, NO), (1.8, (-10, 0, 0)))
    held(a, [(0, NO), (.26, (14, 0, 0)), (.46, (-44, 0, 0)), (.66, (-58, 0, 0)), (.84, (-52, 0, 0)), (1.02, (-38, 0, 0)), (1.3, (-48, -8, 14)), (1.8, (-52, -10, 16))],
         [(0, NO), (.26, (-6, 0, 0)), (.46, (44, 0, 0)), (.66, (36, 0, 0)), (.84, (30, 0, 0)), (1.02, (22, 0, 0)), (1.3, (86, 0, 0)), (1.8, (88, 0, 0))])

    # one long step, and down over whoever is there
    a = act('attack.lunge', .7, carried=False)
    a.rot('torso', (0, (-10, 0, 0)), (.16, (30, 0, 0)), (.34, (34, 0, 0)), (.5, (-6, 0, 0)), (.7, (-12, 0, 0))).pos('body', (0, (0, -1, 2.4)), (.16, (0, -2, -2)), (.34, (0, -2.4, -2)), (.52, NO), (.7, NO))
    a.rot('head', (0, (6, 0, 8)), (.16, (-22, 0, 0)), (.34, (-20, 0, 0)), (.7, (8, 0, 0)))
    for side, sx in (('r', 1), ('l', -1)):
        up, bend = (-52, -62)[side == 'l'] - 4, (88, -8)[side == 'l']
        a.rot(f'arm_{side}', (0, (up, -10 * sx, 16 * sx)), (.16, (up - 14, -4 * sx, 8 * sx)), (.34, (up + 10, 6 * sx, -4 * sx)), (.52, (up - 6, 4 * sx, 0)), (.7, (up - 2, 4 * sx, 0))).rot(f'fore_{side}',
              (0, (bend, 0, 0)), (.7, (bend, 0, 0)))
    a.rot('maw', (0, (8, 0, 0)), (.16, (20, 0, 0)), (.34, (34, 0, 0)), (.44, (-10, 0, 0)), (.54, (-58, 0, 0)), (.7, (-62, 0, 0))).scale('maw', (0, (1.06, 1.05, .92)), (.16, (1.06, 1.06, 1.06)),
          (.36, (1.04, 1.04, 1.1)), (.52, (.72, .74, 1)), (.7, (.64, .7, 1)))
    a.rot('leg_r', (0, (16, 0, 0)), (.16, (-48, 0, 0)), (.34, (-40, 0, 0)), (.7, NO)).rot('leg_l', (0, (-10, 0, 0)), (.16, (40, 0, 0)), (.34, (42, 0, 0)), (.7, NO)).rot('limp', (0, NO), (.2, (30, 0, 0)),
          (.42, (-30, 0, 0)), (.7, NO))

    # he lets it hang from the fist, goes down under it, and over the shoulder with it. It is heavier than it was
    a = act('misc.sling', 1.0)
    a.rot('maw', (0, (-62, 0, 0)), (.24, (-14, 0, 0)), (1.0, (-14, 0, 0))).scale('maw', (0, (.64, .7, 1)), (.24, (.74, .8, .06)), (.25, GONE), (1.0, GONE))
    a.scale('sack', (0, GONE), (.01, (.7, .7, .2)), (.16, WHOLE), (1.0, WHOLE))
    a.rot('sack', (0, OVER), (.34, (184, 0, 0)), (.56, (96, 0, 0)), (.74, (-10, 0, 0)), (.86, (6, 0, 0)), (1.0, (3, 0, 0)))
    a.rot('bag', (0, OVER), (.36, (190, 0, 0)), (.58, (120, 0, 0)), (.78, (-8, 0, 0)), (.9, (4, 0, 0)), (1.0, NO))
    a.pos('bag', (0, BACK), (.24, NO), (1.0, NO)).scale('bag', (0, (.6, .6, .08)), (.24, (1.04, 1, 1.02)), (.36, (1.12, .98, 1.12)), (.58, (1, 1.12, 1)), (.78, (1.16, .88, 1.16)), (.9, (1.02, 1.1, 1.04)), (1.0, (1.08, 1.04, 1.08)))
    a.rot('torso', (0, (-12, 0, 0)), (.2, (0, 0, 0)), (.38, (6, -4, 0)), (.56, (-12, 0, 0)), (.78, (22, 0, 0)), (.9, (12, 0, 0)), (1.0, (12, 0, 0))).pos('body', (0, NO), (.36, (0, -1.2, 0)), (.56, (0, .6, 0)), (.78, (0, -2.6, 0)), (.9, (0, -.8, 0)), (1.0, (0, -1, 0)))
    a.rot('arm_l', (0, (-68, -4, 0)), (.3, (-66, 12, -4)), (.56, (-80, 0, -6)), (.8, (-36, 0, -8)), (1.0, (-24, 0, -6))).rot('fore_l', (0, (-8, 0, 0)), (.3, (-34, 0, 0)), (.8, (-40, 0, 0)), (1.0, (-30, 0, 0)))
    a.rot('head', (0, (8, 0, 0)), (.36, (-8, 0, 0)), (.56, (10, 0, 0)), (.8, (-22, 0, 0)), (1.0, (-14, 0, 0))).rot('limp', (0, NO), (.38, (-20, 0, 0)), (.6, (20, 0, 0)), (.82, (30, 0, 0)), (1.0, (10, 0, 0)))
    a.rot('beard', (0, NO), (.4, (14, 0, 0)), (.6, (-14, 0, 0)), (.84, (16, 0, 0)), (1.0, (6, 0, 0)))
    held(a, [(0, (-58, 4, 0)), (.2, (-40, 0, 0)), (.38, (-52, 0, 0)), (.56, (-52, 0, 0)), (.78, (6, 0, 0)), (1.0, NO)], [(0, (88, 0, 0)), (.2, (24, 0, 0)), (.38, (30, 0, 0)), (.56, (48, 0, 0)), (.78, (-4, 0, 0)), (1.0, NO)])

    # both hands on it, bent under it, as fast as it goes. It kicks
    a = act('misc.carry', 1.2, True)
    a.wave('torso', (3, 0, 0), base=(12, 0, 0), cycles=2, steps=8).wave('head', (-3, 0, 0), base=(-14, 0, 0), cycles=2, steps=8).wave('beard', (8, 0, 0), base=(6, 0, 0), cycles=2, steps=8, phase=.2)
    a.wave('sack', (0, 0, 2.5), base=(3, 0, 0), phase=.1).wave('limp', (12, 0, 6), base=(10, 0, 0), cycles=2, steps=8, phase=.3)
    a.rot('arm_l', (0, (-24, 0, -6)), (1.2, (-24, 0, -6))).rot('fore_l', (0, (-30, 0, 0)), (1.2, (-30, 0, 0))).pos('body', (0, (0, -1, 0)), (1.2, (0, -1, 0)))
    a.scale('bag', (0, (1.08, 1.04, 1.08)), (.2, (1.12, 1, 1.1)), (.5, (1.05, 1.08, 1.06)), (.8, (1.12, 1.0, 1.12)), (1.2, (1.08, 1.04, 1.08)))
    a.pos('kick_0', (0, NO), (.12, (0, 0, 2.6)), (.24, NO), (1.2, NO)).pos('kick_1', (0, NO), (.42, NO), (.52, (-1.4, 0, 2.6)), (.68, NO), (1.2, NO)).pos('kick_2', (0, NO), (.76, NO), (.86, (1, 0, 2.8)),
          (1.0, NO), (1.2, NO))

    # nobody in it. He looks, and then he looks again, shakes it, and puts it back
    a = act('misc.miss', 2.6)
    a.scale('maw', (0, (.64, .7, 1)), (.4, (.8, .86, 1)), (1.5, (.8, .86, 1)), (1.76, (.74, .8, .06)), (1.77, GONE), (2.6, GONE)).rot('maw', (0, (-62, 0, 0)), (.4, (-96, 0, 0)), (.8, (-96, 0, 0)),
          (.92, (-96, 0, 9)), (1.05, (-96, 0, -9)), (1.18, (-96, 0, 9)), (1.3, (-96, 0, 0)), (1.5, (-90, 0, 0)), (1.76, (-14, 0, 0)), (2.6, (-14, 0, 0)))
    a.scale('sack', (0, GONE), (1.5, GONE), (1.52, (.7, .7, .2)), (1.68, WHOLE), (2.6, WHOLE))
    a.rot('sack', (0, OVER), (1.8, OVER), (2.02, (92, 0, 0)), (2.22, (-10, 0, 0)), (2.36, (5, 0, 0)), (2.6, NO)).rot('bag', (0, OVER), (1.82, (188, 0, 0)), (2.04, (104, 0, 0)), (2.26, (-9, 0, 0)), (2.4, (4, 0, 0)), (2.6, NO))
    a.pos('bag', (0, BACK), (1.5, BACK), (1.76, NO), (2.6, NO)).scale('bag', (0, (.7, .7, .08)), (1.5, (.7, .7, .08)), (1.76, WHOLE), (2.04, (.95, 1.06, .95)), (2.24, (1.05, .95, 1.05)), (2.4, WHOLE), (2.6, WHOLE))
    a.rot('torso', (0, (-12, 0, 0)), (.4, (6, 0, 0)), (1.5, (6, 0, 0)), (1.8, (1, 0, 0)), (2.02, (-12, 0, 0)), (2.26, (12, 0, 0)), (2.6, NO)).rot('head', (0, (8, 0, 0)), (.4, (30, 0, 0)), (.72, (30, 0, 0)), (.92, (6, 0, 0)),
          (1.08, (6, 0, 0)), (1.34, (38, 0, 12)), (1.6, (38, 0, 12)), (1.95, NO), (2.24, (-10, 0, 0)), (2.6, NO))
    a.rot('arm_l', (0, (-68, -4, 0)), (.4, (-66, -4, 0)), (1.5, (-66, -4, 0)), (1.8, (-62, 10, -4)), (2.06, (-70, 0, -6)), (2.4, NO), (2.6, NO)).rot('fore_l', (0, (-8, 0, 0)), (1.6, (-8, 0, 0)), (2.0, (-30, 0, 0)), (2.5, NO), (2.6, NO))
    a.pos('body', (0, NO), (1.8, (0, -.6, 0)), (2.02, (0, .6, 0)), (2.26, (0, -1.4, 0)), (2.6, NO))
    held(a, [(0, (-58, 4, 0)), (.4, (-56, 4, 0)), (1.5, (-56, 4, 0)), (1.76, (-46, 0, 0)), (2.02, (-46, 0, 0)), (2.26, (4, 0, 0)), (2.6, NO)], [(0, (88, 0, 0)), (1.5, (88, 0, 0)), (1.76, (28, 0, 0)), (2.02, (46, 0, 0)), (2.26, NO), (2.6, NO)])

    # far enough. Over the head with it, upside down, and out with whoever it is. He shakes it, and takes it back
    a = act('misc.tip', 1.7)
    HEAD = (152, 0, 0)
    a.rot('torso', (0, (12, 0, 0)), (.2, (0, 0, 0)), (.38, (-10, 0, 0)), (.62, (28, 0, 0)), (.74, (20, 0, 0)), (.86, (29, 0, 0)), (.97, (21, 0, 0)), (1.08, (27, 0, 0)), (1.36, (-8, 0, 0)), (1.56, (6, 0, 0)), (1.7, NO))
    a.rot('head', (0, (-14, 0, 0)), (.36, (8, 0, 0)), (.62, (0, 0, 0)), (1.1, (10, 0, 0)), (1.4, (4, 0, 0)), (1.7, NO))
    a.rot('sack', (0, (3, 0, 0)), (.18, (-10, 0, 0)), (.42, (80, 0, 0)), (.62, HEAD), (.74, (138, 0, 0)), (.86, (158, 0, 0)), (.97, (140, 0, 0)), (1.08, (150, 0, 0)), (1.18, (146, 0, 0)), (1.4, (70, 0, 0)), (1.58, (-6, 0, 0)), (1.7, NO))
    a.rot('bag', (0, NO), (.2, (-8, 0, 0)), (.44, (46, 0, 0)), (.66, (56, 0, 0)), (.78, (34, 0, 0)), (.9, (52, 0, 0)), (1.0, (36, 0, 0)), (1.12, (46, 0, 0)), (1.42, (62, 0, 0)), (1.6, (-5, 0, 0)), (1.7, NO))
    a.scale('bag', (0, (1.08, 1.04, 1.08)), (.4, (1.06, 1.12, 1.06)), (.58, (1.12, 1.02, 1.12)), (.72, (.8, 1.06, .8)), (.86, (.88, 1.0, .88)), (.98, (.8, 1.05, .8)), (1.2, (.9, 1, .9)), (1.7, WHOLE))
    a.rot('arm_l', (0, (-24, 0, -6)), (.2, (-20, 0, -10)), (.44, (-104, 0, -6)), (.62, (-112, 10, 0)), (1.12, (-108, 10, 0)), (1.42, (-50, 0, -6)), (1.7, NO)).rot('fore_l', (0, (-30, 0, 0)), (.6, (-20, 0, 0)), (1.12, (-20, 0, 0)), (1.7, NO))
    a.pos('body', (0, (0, -1, 0)), (.2, (0, -2, 0)), (.4, (0, .6, 0)), (.62, (0, -1.6, 0)), (1.1, (0, -1, 0)), (1.38, (0, .4, 0)), (1.6, (0, -1, 0)), (1.7, NO))
    a.rot('limp', (0, (10, 0, 0)), (.4, (20, 0, 0)), (.64, (-30, 0, 0)), (.8, (-8, 0, 0)), (.94, (-22, 0, 0)), (1.2, (-6, 0, 0)), (1.4, (18, 0, 0)), (1.7, NO)).rot('beard', (0, (6, 0, 0)), (.4, (-10, 0, 0)), (.64, (18, 0, 0)), (1.1, (8, 0, 0)), (1.7, NO))
    held(a, [(0, NO), (.2, (10, 0, 0)), (.42, (-46, 0, 0)), (.62, (-34, 0, 0)), (1.1, (-32, 0, 0)), (1.38, (-46, 0, 0)), (1.6, (4, 0, 0)), (1.7, NO)], [(0, NO), (.2, NO), (.42, (44, 0, 0)), (.62, (44, 0, 0)), (1.1, (42, 0, 0)), (1.38, (44, 0, 0)), (1.6, NO), (1.7, NO)])

    # cut open. He goes the other way than he meant to
    a = act('misc.burst', 1.8)
    a.scale('bag', (0, (1.08, 1.04, 1.08)), (.08, (1.3, 1.1, 1.3)), (.24, (.7, .94, .56)), (1.3, (.72, .94, .58)), (1.8, WHOLE))
    a.rot('torso', (0, (12, 0, 0)), (.14, (38, 0, 0)), (.4, (44, 0, 6)), (.7, (30, 0, -8)), (1.0, (24, -30, 0)), (1.3, (20, -30, 0)), (1.8, NO)).pos('body', (0, NO), (.2, (0, -1.6, -2)), (.6, (0, -2, -2)),
          (1.3, (0, -.6, 0)), (1.8, NO))
    a.rot('head', (0, (-14, 0, 0)), (.14, (-30, 0, 0)), (.6, (10, 0, 0)), (1.0, (6, -52, 0)), (1.35, (6, -52, 0)), (1.8, NO)).rot('sack', (0, (3, 0, 0)), (.2, (-10, 0, 0)), (.5, (6, 0, 4)), (1.8, NO))
    a.rot('arm_l', (0, (-24, 0, -6)), (.16, (-60, 0, -50)), (.5, (-20, 0, -30)), (1.0, (-30, 0, -8)), (1.8, NO)).rot('fore_l', (0, (-30, 0, 0)), (.3, (-10, 0, 0)), (1.8, NO))
    a.rot('leg_r', (0, NO), (.2, (-34, 0, 0)), (.7, (-14, 0, 0)), (1.2, NO), (1.8, NO)).rot('leg_l', (0, NO), (.2, (26, 0, 0)), (.8, (10, 0, 0)), (1.2, NO), (1.8, NO))


THINGS = {'goose_parcel': goose_parcel}



def keepsake(key, item, chance):
    """Something that tells who it was: a thing of the game with a name of its own and a line below it."""
    pool = drop(item, 1, 1, chance=chance)
    pool['entries'][0]['modifier'] = [{'type': 'minecraft:set_name', 'target': 'item_name', 'name': {'translate': key}},
                                      {'type': 'minecraft:set_lore', 'mode': 'append', 'lore': [{'translate': key + '.lore', 'color': 'gray', 'italic': True}]}]
    return pool


B = '................'
CREATURES = {
    'parcel_goose': dict(
        name='Parcel Goose', rig=parcel_goose,
        voice={'ambient': ('Parcel Goose honks', loan('entity.parrot.imitate.ravager', .35, 1.7), loan('entity.chicken.ambient', .7, .6)), 'hurt': ('Parcel Goose hurts', loan('entity.chicken.hurt', .9, .6)),
               'death': ('Parcel Goose dies', loan('entity.chicken.death', .9, .6))},
        sounds={'mutter': ('Parcel Goose mutters', loan('entity.chicken.ambient', .8, .55)), 'tread': ('Snow is trodden flat', loan('block.snow.step', 1, 1.1)),
                'lay': ('A parcel is laid', loan('entity.chicken.egg', 1, .7)), 'pride': ('Parcel Goose is proud', loan('entity.chicken.ambient', 1, .75)),
                'tug': ('A bow is tugged at', loan('item.lead.tied', .8, 1.4)), 'huff': ('Parcel Goose huffs', loan('entity.llama.spit', .5, 1.2)), 'unwrap': ('Paper tears', loan('item.book.page_turn', 1.2, .7))},
        loot=[drop('minecraft:feather', 1, 2), drop('minecraft:chicken', 1, 1), keepsake('item.frostbound.spare_bow', 'minecraft:string', .08)],
        egg=('#b9afa3', [('#a1968a', 6), ('#d4ccc2', 5)], ([
            B, B, '......gggg......', '......gkgg......', '......ggooo.....', '......gg........', '......gg........', '....yy.yy.......', '.....yyy........', '....y...y.......', B, B, B, B, B, B],
            dict(g='#cfc6bb', k='#1f1a18', o='#c98a4b', y='#c2a052')))),
    'sackbearer': dict(
        name='Sackbearer', rig=sackbearer,
        voice={'ambient': ('Sackbearer breathes', loan('entity.creaking.ambient', .8, .6)), 'hurt': ('Sackbearer groans', loan('entity.husk.hurt', .7, .5), loan('block.wool.break', .8, .6)),
               'death': ('Sackbearer has carried enough', loan('entity.husk.death', .8, .45))},
        sounds={'untie': ('A sack is opened', loan('item.bundle.remove_one', 1.2, .5), loan('entity.creaking.sway', .8, .5)), 'catch': ('A sack is closed', loan('item.bundle.insert', 1.4, .5)),
                'kick': ('Somebody kicks in a sack', loan('block.wool.hit', 1.2, .6)), 'rip': ('Cloth tears', loan('block.wool.break', 1.2, 1.3), loan('entity.sheep.shear', .6, .7)),
                'tip': ('A sack is emptied', loan('item.bundle.drop_contents', 1.2, .5)), 'miss': ('Sackbearer looks into an empty sack', loan('entity.creaking.twitch', 1, .6)),
                'take': ('Sackbearer takes a present', loan('item.bundle.insert', 1.2, .8))},
        loot=[drop('minecraft:string', 0, 2), drop('minecraft:leather', 0, 1), drop('red_gift_block', 1, 1, chance=.08), keepsake('item.frostbound.long_list', 'minecraft:paper', .05)],
        egg=('#343941', [('#4a515a', 6), ('#282c33', 5)], ([
            B, B, '......cccc......', '.....cccccc.....', '.....ffffff.....', '.....dedded.....', '.....dbbbbd.....', '......bbbb......', '......bbbb......', '.......bb.......', '.....ss.........', '....ssss........',
            '....ssss........', '.....ss.........', B, B], dict(c='#2b3038', f='#8d9693', d='#0c0e10', e='#a3b3ab', b='#b9c4c0', s='#7a6a55'))),
        spawns=(90, 1, 1), fear=10),
}
ITEMS = {}
WORDS = {'entity.frostbound.goose_parcel': 'Goose Parcel', 'message.frostbound.in_the_sack': 'Strike the cloth',
         'item.frostbound.spare_bow': 'Spare Bow', 'item.frostbound.spare_bow.lore': 'It had practiced', 'item.frostbound.long_list': 'A Long List', 'item.frostbound.long_list.lore': 'Checked once'}
SEEN = dict(id='wrapped_with_care', title='Wrapped with Care', text='Watch a Parcel Goose find fault with its own parcel', icon='green_gift_block')
TESTS = {'wild_tundra_goose': 1500, 'wild_tundra_goose_no_way': 200, 'wild_tundra_goose_enough': 200, 'wild_tundra_goose_robbed': 1500, 'wild_tundra_goose_kicked': 1500, 'wild_tundra_goose_dug': 1200,
         'wild_tundra_sack_falls': 400, 'wild_tundra_sack_nobody': 400, 'wild_tundra_parcel': 200, 'wild_tundra_sack_carries': 400, 'wild_tundra_sack_tosses': 400,
      'wild_tundra_sack_misses': 400,
         'wild_tundra_sack_torn': 400, 'wild_tundra_sack_cut': 400, 'wild_tundra_sack_dies': 400, 'wild_tundra_sack_leaves': 400, 'wild_tundra_sack_unloaded': 400, 'wild_tundra_sack_ledge': 600,
               'wild_tundra_sack_present': 600,
         'wild_tundra_sack_sneaking': 400}


# ----------------------------------------------------------------------------------------------------- inside the sack
def inside(tears, w=192, h=108):
    """What somebody sees who is in it: coarse cloth with a little light behind it, dark at the edges, the corner of a parcel below. Each tear is a slit one can look out of."""
    rng = np.random.default_rng(1207)
    dark, light = np.array(C('#17120e')[:3], float), np.array(C('#4b3d2e')[:3], float)
    y, x = np.mgrid[0:h, 0:w]
    far = np.hypot((x - w / 2) / (w / 2), (y - h * .46) / (h / 2))
    lie = riglib._smooth(rng, h, w, 14) * .16 + riglib._smooth(rng, h, w, 5) * .07
    weave = np.where((x // 2 + y // 2) % 2 == 0, .05, -.05) + rng.normal(0, .035, (h, w)) + np.where(y % 6 == 0, -.05, 0)
    t = np.clip(.62 - far * .55 + lie + weave, 0, 1)
    img = np.zeros((h, w, 4), np.uint8)
    img[..., :3] = dark + (light - dark) * t[..., None]
    img[..., 3] = np.clip(236 + far * 24, 0, 255)
    for _ in range(150):                                                                     # where the threads lie apart
        px, py = rng.integers(8, w - 8), rng.integers(6, h - 12)
        img[py, px, 3] = 120
    for k, (cx, cy, size, tone) in enumerate(((26, 104, 30, '#4a2a27'), (64, 110, 22, '#2f3c31'), (168, 106, 34, '#463a26'))):   # he has been here before
        lean = (x - cx) * (.16 if k % 2 else -.12)
        box = (np.abs(x - cx) < size / 2) & (y > cy - size * .62 + lean)
        shade = np.clip(.75 + riglib._smooth(rng, h, w, 6) * .2 - (y - cy + size * .6) / size * .4, .3, 1)
        img[box, :3] = (np.array(C(tone)[:3], float) * shade[..., None])[box]
        band = box & (np.abs(x - cx - lean * .3) < 2)
        img[band, :3] = (np.array(C('#6a5836')[:3], float) * shade[..., None])[band]
        img[box, 3] = 252
    slits = [((104, 12), (76, 60), 3.4), ((58, 14), (38, 52), 2.6), ((150, 22), (126, 66), 3.0), ((22, 34), (32, 82), 2.8)]     # as if with a claw
    for (ax, ay), (bx, by), wide in slits[:tears]:
        length = np.hypot(bx - ax, by - ay)
        along = ((x - ax) * (bx - ax) + (y - ay) * (by - ay)) / length ** 2
        off = np.abs((x - ax) * (by - ay) - (y - ay) * (bx - ax)) / length
        gap = np.where((along > 0) & (along < 1), np.sin(np.pi * np.clip(along, 0, 1)) * wide * (1 + .12 * tears) + rng.normal(0, .5, (h, w)), -1)
        edge = (off < gap + 1.6) & (gap > 0)
        img[edge, :3] = np.clip(img[edge, :3] * 1.5 + 14, 0, 255)                             # frayed, and the light catches it
        img[(off < gap) & (gap > 0), 3] = 0
    return Image.fromarray(img)


def make():
    for rig in THINGS.values():
        rig().bake().export(ASSETS)
    for wrap in PAPER:
        png(Image.fromarray(goose_parcel(wrap).bake().texture), 'entity', f'goose_parcel_{wrap}')
    for tears in range(5):
        png(inside(tears), 'misc', f'in_the_sack_{tears}')

    def one(item, lo, hi, weight):
        entry = {'type': 'minecraft:item', 'name': item if ':' in item else FB + item, 'weight': weight}
        if hi > 1:
            entry['modifier'] = [{'type': 'minecraft:set_count', 'count': uniform(lo, hi)}]
        return entry
    write(f'{DATA}/frostbound/loot_table/goose_parcel.json', {'type': 'minecraft:gift', 'random_sequence': FB + 'goose_parcel', 'pools': [
        {'rolls': 1, 'entries': [one('gingerbread_cookie', 1, 2, 20), one('peppermint_bark', 1, 2, 18), one('candy_stick', 1, 1, 14), one('minecraft:sweet_berries', 2, 4, 14), one('minecraft:candle', 1, 1, 10),
                                 one('minecraft:gold_nugget', 1, 3, 10), one('minecraft:string', 1, 2, 8), one('brass_sleigh_bell', 1, 1, 4)]},
        {'rolls': 1, 'entries': [one('minecraft:paper', 1, 1, 1)]}]})
