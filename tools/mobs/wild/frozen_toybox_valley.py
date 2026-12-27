"""frozen_toybox_valley: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py."""
import math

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
    a = r.anim('misc.count', 2.0, 'hold_on_last_frame')                                    # looks over its shoulder: one, two, three. Each of them answers with a jump
    a.rot('body', (0, Z), (.3, (0, 16, 0)), (1.6, (0, 16, 0)), (2.0, (6, 0, 0)))
    a.rot('head', (0, Z), (.3, (0, 104, 0)), (.5, (12, 104, 0)), (.62, (0, 104, 0)), (.85, (12, 100, 0)), (.97, (0, 100, 0)), (1.2, (12, 96, 0)), (1.32, (0, 96, 0)), (1.6, (-4, 96, 0)), (1.85, (8, 0, 0)),
            (2.0, (12, 0, 0)))
    a.rot('jaw', (0, Z), *[p for t in (.45, .8, 1.15) for p in ((t, Z), (t + .08, (24, 0, 0)), (t + .18, Z))], (2.0, Z))
    a.rot('tail', (0, Z), (1.6, Z), (1.7, (0, 22, 0)), (1.8, (0, -22, 0)), (1.9, (0, 18, 0)), (2.0, Z))
    for k in ducks:
        t = .55 + .35 * k
        a.pos(f'duckling_{k}', (0, Z), (t, Z), (t + .12, (0, 3 + k, 0)), (t + .24, Z), (2.0, Z))
        a.rot(f'duckling_head_{k}', (0, Z), (t, Z), (t + .1, (-26, 0, 0)), (t + .3, Z), (2.0, Z))

    a = r.anim('misc.dash', 1.2, 'hold_on_last_frame')                                     # head down and off
    a.rot('body', (0, (6, 0, 0)), (.15, (-9, 0, 0)), (.4, (4, 0, 0)), (1.2, (6, 0, 0))).rot('head', (0, (12, 0, 0)), (.2, (22, 0, 0)), (1.2, (16, 0, 0)))
    a.rot('tail', (0, Z), (.2, (-20, 0, 0)), (1.2, (-14, 0, 0)))
    flap = [(i * .1, (0, 0, 0 if i % 2 else -52)) for i in range(13)]
    a.rot('wing_l', *flap).rot('wing_r', *[(t, (0, 0, -v[2])) for t, v in flap])
    for k in ducks:
        a.rot(f'duckling_body_{k}', (0, Z), *[(.2 + i * .14, (0, 0, (7 if (i + k) % 2 else -7))) for i in range(7)], (1.2, Z))
        a.rot(f'duckling_head_{k}', (0, Z), (.2 + .06 * k, (-22, 0, 0)), (1.2, (-14, 0, 0)))

    a = r.anim('misc.brake', .8, 'hold_on_last_frame')                                     # there is the end. The wheels stand still, the duck does not
    a.rot('body', (0, (6, 0, 0)), (.12, (20, 0, 0)), (.6, (16, 0, 0)), (.8, (12, 0, 0))).rot('head', (0, (16, 0, 0)), (.14, (-34, 0, 0)), (.8, (-26, 0, 0)))
    a.rot('jaw', (0, Z), (.12, (30, 0, 0)), (.8, (26, 0, 0)))
    a.rot('wing_l', (0, Z), (.12, (0, 0, -84)), (.8, (0, -14, -74))).rot('wing_r', (0, Z), (.12, (0, 0, 84)), (.8, (0, 14, 74)))
    a.rot('root', (0, Z), (.3, (0, 7, 0)), (.55, (0, -6, 0)), (.8, Z))
    for k in ducks:
        a.rot(f'duckling_head_{k}', (0, (-14, 0, 0)), (.3, (-30, 0, 0)), (.8, (-30, 0, 0)))
        a.pos(f'duckling_{k}', (0, Z), (.8, (0, 0, -1.4 * (k + 1))))

    # one runs into the other, and the last one flies over all of them and sits on its mother's back
    def hits(k):
        return .16 + .22 * k
    ONTOP = (0, 9.2, -(FIRST + 2 * NEXT) + 1.5)
    CLOSE = [(0, 0, -6.4), (0, 0, -11.6)]
    a = r.anim('misc.pileup', 1.8, 'hold_on_last_frame')
    for k in (0, 1):
        t = hits(k)
        a.pos(f'duckling_{k}', (0, (0, 0, -1.4 * (k + 1))), (t, CLOSE[k]), (t + .12, tuple(v * .92 for v in CLOSE[k])), (t + .24, CLOSE[k]), (1.8, CLOSE[k]))
        a.rot(f'duckling_body_{k}', (0, Z), (t, (0, 0, 0)), (t + .08, (24, 0, 0)), (t + .22, (-6, 0, 0)), (t + .32, Z), (1.8, Z))
        a.rot(f'duckling_head_{k}', (0, (-30, 0, 0)), (t, (-20, 0, 0)), (t + .08, (30, 0, 0)), (t + .3, (0, 34 - 68 * k, 0)), (1.8, (-22, 20 - 40 * k, 0)))
        a.scale(f'string_{k}', (0, (1, 1, 1)), (hits(k), (1, 1, .15)), (1.8, (1, 1, .15)))
        if k:
            a.pos(f'string_{k}', (0, (0, 0, -1.4)), (t, CLOSE[0]), (1.8, CLOSE[0]))
    t = hits(2)
    a.pos('duckling_2', (0, (0, 0, -4.2)), (t, (0, 0, -15)), (t + .22, (0, 15, -26)), (t + .42, (0, 15, -35)), (t + .58, ONTOP), (t + .68, (0, 10.4, ONTOP[2])), (t + .78, ONTOP), (1.8, ONTOP))
    a.rot('duckling_2', (0, Z), (t, Z), (t + .12, (-34, 0, 0)), (t + .36, (12, 90, 0)), (t + .58, (0, 180, 0)), (1.8, (0, 180, 0)))                      # the wrong way round
    a.rot('duckling_head_2', (0, (-30, 0, 0)), (t + .58, (-20, 0, 0)), (t + .66, (24, 0, 0)), (t + .84, Z), (1.8, Z))
    a.pos('string_2', (0, (0, 0, -2.8)), (t, CLOSE[1]), (1.8, CLOSE[1]))
    a.scale('string_2', (0, (1, 1, 1)), (t, (1, 1, .3)), (t + .05, (0, 0, 0)), (1.8, (0, 0, 0)))
    land = t + .58
    jolts = [(hits(k), v) for k, v in ((0, 9), (1, 6))]
    a.rot('body', (0, (12, 0, 0)), *[p for at, v in jolts for p in ((at, (4, 0, 0)), (at + .07, (-v, 0, 0)), (at + .18, (3, 0, 0)))], (land, Z), (land + .08, (-10, 0, 0)), (land + .24, (2, 0, 0)), (1.8, Z))
    a.pos('body', (0, Z), (land, Z), (land + .07, (0, -.7, 0)), (land + .2, Z), (1.8, Z))
    a.rot('head', (0, (-26, 0, 0)), *[p for at, v in jolts for p in ((at, (-18, 0, 0)), (at + .08, (-v * 3, 0, 0)))], (land, (-4, 0, 0)), (land + .1, (18, 0, 0)), (land + .3, Z), (1.8, Z))
    a.rot('jaw', (0, (26, 0, 0)), (.3, (10, 0, 0)), (land + .08, (28, 0, 0)), (land + .3, Z), (1.8, Z))
    a.rot('wing_l', (0, (0, -14, -74)), (.5, (0, 0, -30)), (land + .1, (0, 0, -60)), (1.6, Z), (1.8, Z)).rot('wing_r', (0, (0, 14, 74)), (.5, (0, 0, 30)), (land + .1, (0, 0, 60)), (1.6, Z), (1.8, Z))

    # a long look at each other. Then everybody goes back to his place as if it had been meant that way
    a = r.anim('misc.sort', 3.4, 'hold_on_last_frame')
    a.rot('head', (0, Z), (.35, Z), (.8, (-20, 138, 0)), (1.6, (-20, 138, 0)), (1.72, (-6, 138, 0)), (1.9, (-20, 138, 0)), (2.3, (-24, 0, 0)), (3.4, (-10, 0, 0)))
    a.rot('jaw', (0, Z), (1.66, Z), (1.74, (26, 0, 0)), (1.86, Z), (3.4, Z))
    a.rot('duckling_head_2', (0, Z), (.9, Z), (1.1, (-26, 0, 0)), (1.8, (-26, 0, 0)), (1.95, (22, 0, 0)), (2.3, Z), (3.4, Z))
    a.pos('duckling_2', (0, ONTOP), (1.9, ONTOP), (2.12, (0, 14, -26)), (2.42, (0, 2, -14)), (2.52, (0, 0, -12)), (2.62, (0, 1.2, -9)), (2.76, (0, 0, -6)), (3.1, Z), (3.4, Z))
    a.rot('duckling_2', (0, (0, 180, 0)), (1.9, (0, 180, 0)), (2.42, (0, 360, 0)), (3.4, (0, 360, 0)))
    for k in (0, 1):
        at = 2.0 + .1 * (1 - k)
        a.pos(f'duckling_{k}', (0, CLOSE[k]), (at, CLOSE[k]), (at + .5, Z), (3.4, Z))
        a.rot(f'duckling_head_{k}', (0, (-22, 20 - 40 * k, 0)), (1.9, (-22, 20 - 40 * k, 0)), (2.2, Z), (3.4, Z))
        a.scale(f'string_{k}', (0, (1, 1, .15)), (at, (1, 1, .15)), (at + .5, (1, 1, 1)), (3.4, (1, 1, 1)))
    a.pos('string_1', (0, CLOSE[0]), (2.1, CLOSE[0]), (2.6, Z), (3.4, Z))
    a.scale('string_2', (0, (0, 0, 0)), (2.7, (0, 0, 0)), (2.76, (1, 1, .5)), (3.1, (1, 1, 1)), (3.4, (1, 1, 1)))
    a.rot('body', (0, Z), (2.3, Z), (2.4, (0, 0, 6)), (2.5, (0, 0, -6)), (2.6, (0, 0, 5)), (2.7, (0, 0, -3)), (2.85, Z), (3.4, Z))                      # settles its feathers
    a.rot('tail', (0, Z), (2.4, Z), (2.5, (0, 26, 0)), (2.6, (0, -26, 0)), (2.7, (0, 20, 0)), (2.85, Z), (3.4, Z))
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
    for name, at, turn, tone in (('m', (0, h0 + 6.6, -.5), (34, 0, 0), PLUM), ('r', (-2.8, h0 + 6, .5), (0, 0, 52), STRAW), ('l', (2.8, h0 + 6, .5), (0, 0, -52), PLUM)):
        horn = head.bone(f'horn_{name}', at, turn)
        x, y, z = at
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

    LOW, NONE, FULL = (0, -6, 0), (0, 0, 0), (1, 1, 1)
    OPEN = (-118, 0, 0)
    a = r.anim('misc.idle', 2.4, True)                                                    # out, and never quite still
    a.rot('lid', (0, OPEN), (2.4, OPEN))
    a.wave('neck', (4, 0, 6)).wave('bust', (-5, 6, -8), phase=.12).wave('head', (6, 0, 9), phase=.3).wave('arm_r', (12, 0, 4), phase=.4).wave('arm_l', (-12, 0, 4), phase=.4)
    for name in 'mrl':
        a.wave(f'horn_{name}', (5, 0, 5), phase=.5)
    spring(a, (0, 0), (2.4, 0))
    a = r.anim('misc.shut', 2.0, True)
    a.pos('root', (0, LOW), (2, LOW)).scale('neck', (0, NONE), (2, NONE)).rot('lid', (0, Z), (2, Z))

    a = r.anim('attack.hush', 1.2, 'hold_on_last_frame')                                  # not a sound. The box draws itself together
    a.pos('root', (0, LOW), (.3, (0, -4.4, 0)), (.9, (0, -3, 0)), (1.2, (0, -5, 0))).scale('neck', (0, NONE), (1.2, NONE))
    a.scale('box', (0, FULL), (.3, (1.02, .98, 1.02)), (.9, (1.05, .9, 1.05)), (1.2, (1.09, .8, 1.09)))
    a.rot('lid', (0, Z), (.12, (-7, 0, 0)), (.3, Z), (1.2, Z))
    a.rot('box', (0, Z), *[(.3 + i * .06, (0, 0, (1.6 if i % 2 else -1.6) * (i / 15))) for i in range(15)], (1.2, Z))

    a = r.anim('attack.pop', 1.6, 'hold_on_last_frame')
    up = 13
    a.pos('root', (0, (0, -5, 0)), (.08, (0, 1.5, 0)), (.2, Z), (1.6, Z)).scale('box', (0, (1.09, .8, 1.09)), (.08, (.95, 1.1, .95)), (.22, FULL), (1.6, FULL))
    a.rot('lid', (0, Z), (.06, (-136, 0, 0)), (.16, (-106, 0, 0)), (.28, OPEN), (1.6, OPEN))
    a.scale('neck', (0, (.5, .1, .5)), (.05, FULL), (1.6, FULL))
    a.pos('neck', (0, (0, 4, 0)), (.07, (0, up, 0)), (.55, (0, up, 0)), (.9, Z), (1.6, Z))
    a.rot('neck', (0, (86, 0, 0)), (.55, (88, 0, 0)), (.75, (40, 0, 0)), (.95, (-26, 0, 0)), (1.15, (14, 0, 0)), (1.35, (-7, 0, 0)), (1.6, Z))
    spring(a, (0, -10), (.05, 0), (.15, long_), (.24, long_ * .93), (.32, long_), (.5, long_ * .9), (.72, long_ * .2), (.88, -4), (1.05, 5), (1.25, -2), (1.6, 0))
    a.rot('head', (0, (-60, 0, 0)), (.15, (-84, 0, 0)), (.5, (-70, 0, 0)), (.9, (20, 0, 0)), (1.15, (-14, 0, 0)), (1.6, Z))
    for name, sx in (('r', -1), ('l', 1)):
        a.rot(f'arm_{name}', (0, Z), (.12, (0, 0, sx * -10)), (.2, (-150, 0, sx * -24)), (.5, (-130, 0, sx * -30)), (.95, (40, 0, sx * -40)), (1.2, (-24, 0, 0)), (1.6, Z))
    for name in 'mrl':
        a.rot(f'horn_{name}', (0, (30, 0, 0)), (.14, (52, 0, 0)), (.26, (-50, 0, 0)), (.6, (20, 0, 0)), (1.0, (-24, 0, 0)), (1.6, Z))

    def out(a, end):
        a.rot('lid', (0, OPEN), (end, OPEN))
        return a
    a = out(r.anim('attack.lash', 1.0, 'hold_on_last_frame'), 1.0)                        # leans back as far as it goes, and lets go of itself
    a.rot('neck', (0, Z), (.3, (-34, 0, 0)), (.36, (-36, 0, 0)), (.45, (62, 0, 0)), (.6, (50, 0, 0)), (.8, (-10, 0, 0)), (1.0, Z))
    a.pos('neck', (0, Z), (.36, Z), (.45, (0, 9, 0)), (.62, (0, 9, 0)), (.82, Z), (1.0, Z))                                   # over the rim, not through it
    spring(a, (0, 0), (.3, -5), (.36, -5), (.45, 16), (.6, 10), (.8, -2), (1.0, 0))
    a.rot('head', (0, Z), (.3, (30, 0, 0)), (.45, (-56, 0, 0)), (.6, (-30, 0, 0)), (.8, (12, 0, 0)), (1.0, Z))
    for name, sx in (('r', -1), ('l', 1)):
        a.rot(f'arm_{name}', (0, Z), (.3, (30, 0, sx * -20)), (.47, (-120, 0, sx * -10)), (.7, (30, 0, 0)), (1.0, Z))
    a = out(r.anim('misc.hop', .8, 'hold_on_last_frame'), .8)                             # it has no feet. The whole box jumps, and the spring comes after
    a.scale('box', (0, FULL), (.16, (1.08, .82, 1.08)), (.26, (.95, 1.08, .95)), (.5, FULL), (.58, (1.07, .86, 1.07)), (.7, FULL), (.8, FULL))
    a.rot('neck', (0, Z), (.16, (12, 0, 0)), (.34, (-22, 0, 0)), (.58, (26, 0, 0)), (.8, Z))
    spring(a, (0, 0), (.16, -6), (.32, 7), (.58, -7), (.72, 3), (.8, 0))
    a.rot('head', (0, Z), (.2, (-14, 0, 0)), (.4, (20, 0, 0)), (.6, (-24, 0, 0)), (.8, Z))

    a = r.anim('misc.shutting', 1.4, 'hold_on_last_frame')                                # back in, the lid on top, and the snow closes round it
    a.rot('neck', (0, Z), (.3, (-10, 0, 0)), (.7, Z), (1.4, Z)).scale('neck', (0, FULL), (.3, (1, 1.05, 1)), (.72, (.8, .3, .8)), (.76, NONE), (1.4, NONE))
    spring(a, (0, 0), (.3, 5), (.72, -14), (1.4, -14))
    a.rot('lid', (0, OPEN), (.5, OPEN), (.78, (4, 0, 0)), (.84, (-9, 0, 0)), (.92, Z), (1.4, Z))
    a.pos('root', (0, Z), (.8, Z), (.95, (0, -1, 0)), (1.4, LOW))
    a.rot('box', (0, Z), (.9, Z), (1.0, (0, 0, 3)), (1.1, (0, 0, -3)), (1.2, (0, 0, 2)), (1.4, Z))

    a = r.anim('misc.limp', 6.0, 'hold_on_last_frame')                                    # somebody has turned the crank all the way back. There is no spring left in it
    a.pos('root', (0, LOW), (.3, Z), (6, Z)).rot('lid', (0, Z), (.4, (-30, 0, 0)), (.7, (-96, 0, 0)), (.9, OPEN), (6, OPEN))
    a.scale('neck', (0, NONE), (.35, NONE), (.5, (.8, .5, .8)), (.8, FULL), (6, FULL))
    a.pos('neck', (0, Z), (.8, (0, 10, 0)), (6, (0, 10, 0)))
    a.rot('neck', (0, Z), (.8, (8, 0, 0)), (1.3, (106, 0, 0)), (1.6, (94, 0, 0)), (1.9, (100, 0, 0)), (6, (100, 0, 0)))
    spring(a, (0, -8), (.8, -6), (1.3, -3), (1.6, -7), (6, -6))
    a.rot('bust', (0, Z), (1.3, (34, 0, 0)), (1.6, (22, 0, 0)), (1.9, (26, 0, 0)), (3.2, (26, 0, 5)), (4.6, (26, 0, -5)), (6, (26, 0, 0)))
    a.rot('head', (0, Z), (1.3, (40, 0, 0)), (1.6, (14, 0, 0)), (1.9, (24, 0, 0)), (6, (24, 0, 0)))
    for name, sx in (('r', -1), ('l', 1)):
        a.rot(f'arm_{name}', (0, Z), (1.3, (-100, 0, 0)), (1.7, (-184, 0, 0)), (2.0, (-172, 0, 0)), (6, (-174, 0, 0)))  # the hands lie on the snow, not under it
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
        'wild_toybox_unwound': 500}


def make():
    """The rest of it, punched in gold."""
    write(f'{DATA}/frostbound/recipe/music_disc_from_unfinished_tune.json', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['SSS', 'STS', 'SSS'], 'key': {'S': 'minecraft:gold_nugget', 'T': FB + 'unfinished_tune'},
        'result': {'id': FB + 'music_disc_clockwork_toybox', 'count': 1}})
