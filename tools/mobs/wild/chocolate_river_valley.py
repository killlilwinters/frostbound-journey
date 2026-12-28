"""chocolate_river_valley: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py.

The Truffle Pig has a nose for what lies under the snow and none for what happens next. The Unset is the figure the tasting house casts for every solstice. It was poured at a quarter to twelve."""
import math

from wildkit import *

LAND = 'chocolate_river_valley'
NONE, WHOLE, GONE = (0, 0, 0), (1, 1, 1), (0, 0, 0)
COCOA = ramp('#3f2116', '#532d1d', '#683b27', '#7e4b32', '#96613f', n=9)
SHINE = ramp('#a8714b', '#c79468', '#e2bb91', n=4)


def keep(a, bone, *keys, channel='rot'):
    """Keys whose last one holds until the act is over."""
    keys = list(keys)
    if keys[-1][0] < a.length:
        keys.append((a.length, keys[-1][1]))
    return getattr(a, channel)(bone, *keys)


def glossy(f, pal=COCOA[2:7], lights=1.0):
    """Chocolate that has just been poured: smooth, and the sky lies in it in long soft streaks along the upper edges."""
    f.material(pal, grain=.45, fall=1.5)
    for side in f.sides():
        h, w = side.shape[:2]
        if h < 3 or w < 3:
            continue
        for _ in range(max(1, w // 4)):
            x, y, long = int(f.rng.integers(0, w - 1)), int(f.rng.integers(0, max(1, h // 2))), int(f.rng.integers(2, max(3, w // 2 + 1)))
            for k in range(long):
                if x + k < w:
                    side[y, x + k] = C(mix(side[y, x + k], SHINE[2 if 0 < k < long - 1 else 1], .6 * lights))
    h, w = f.top.shape[:2]
    lie = riglib._smooth(f.rng, h, w, 4)
    for y in range(h):
        for x in range(w):
            if lie[y, x] > .35:
                f.top[y, x] = C(mix(f.top[y, x], SHINE[1], min(.6, .8 * (lie[y, x] - .2)) * lights))


# ------------------------------------------------------------------------------------------------------- truffle pig
WOOL = ramp('#b98b5a', '#cda06d', '#deb685', '#ebcb9f', '#f5dfbd', n=8)
SKIN = ramp('#7a4c3c', '#935f4b', '#a8735b', n=5)
TRUFFLE = ramp('#2e1d18', '#443029', '#5b443a', '#76604f', n=6)
SHELL = ('coat_back', 'coat_front', 'coat_head', 'coat_ear_r', 'coat_ear_l', 'coat_fr', 'coat_fl', 'coat_hr', 'coat_hl')
LEGS = ('leg_fr', 'leg_fl', 'leg_hr', 'leg_hl')
NOSE = -17.5
# where the pieces of the shell sit before it bursts, and where they go (pixels, and pixels a second)
SHARDS = [((-4, 14.6, 5), (-17, 132, 34)), ((4, 14.6, 5), (22, 150, 28)), ((0, 15, 0), (6, 172, -8)), ((-4, 14.6, -3), (-30, 140, -10)), ((4, 14.6, -3), (31, 128, -14)), ((-6.4, 9, 4), (-44, 92, 14)), ((6.4, 9, 4), (46, 84, 10)),
          ((-6.4, 9, -3), (-40, 104, -16)), ((6.4, 9, -3), (42, 98, -20)), ((0, 11, 8.4), (-6, 96, 46)), ((-3, 14.4, -9), (-26, 150, -26)), ((3, 14.4, -9), (24, 160, -22))]


def truffle_pig():
    r = Rig('truffle_pig', 128, seed=523)
    root = r.bone('root')
    body = root.bone('body', (0, 9, 0))

    def wool(f):
        """Curls: each a light hook over a darker hollow, in rows that do not line up."""
        f.material(WOOL[2:7], grain=.8, fall=1.7)
        for a in (*f.sides(), f.top):
            h, w = a.shape[:2]
            for y in range(1, h, 3):
                for x in range((y // 3) % 2 * 2, w, 4):
                    if y < h and x + 1 < w and f.rng.random() < .8:
                        a[y, x], a[y, x + 1] = C(mix(a[y, x], WOOL[7], .75)), C(mix(a[y, x + 1], WOOL[7], .5))
                        if y + 1 < h:
                            a[y + 1, x + 1], a[y + 1, x] = C(mix(a[y + 1, x + 1], WOOL[0], .75)), C(mix(a[y + 1, x], WOOL[0], .35))
        f.bottom[:] = [[f.pick(WOOL[:3]) for _ in range(f.w)] for _ in range(f.d)]
    body.cube((-5.5, 5, -6), (11, 9, 14), wool)
    body.cube((-4.5, 13.6, -5), (9, 1, 11), wool)
    for k, (x, z, w) in enumerate(((-6, -3, 4), (-6, 3, 3), (5, -4, 3), (5, 1, 4))):          # tufts at the sides, so that it is not a loaf
        body.cube((x, 5.4 + k % 2, z), (1, 6, w), wool, share=f'tuft_{w}')
    tail = body.bone('tail', (0, 12, 8))
    tail.cube((-.5, 11, 7.8), (1, 1, 2), lambda f: f.material(SKIN[1:], grain=.5), inflate=.1)
    tail.cube((-.5, 11.8, 9), (1, 2, 1), lambda f: f.material(SKIN[1:], grain=.5), inflate=.06)
    tail.cube((.5, 13, 9), (1, 1, 1), lambda f: f.material(WOOL[4:], grain=.5), inflate=.2)
    head = body.bone('head', (0, 10, -6))

    def face(f):
        wool(f)
        for y in range(2, f.h):                                                            # the wool leaves the face free
            for x in range(1, f.w - 1):
                if 1 < x < f.w - 2 or 2 < y < f.h - 1:
                    f.front[y, x] = C(mix(f.pick(SKIN[2:]), WOOL[3], .3 if y < 4 else .1))
        for side, x in ((f.right, f.d - 1), (f.left, 0)):
            side[2, x] = C('#20130f')
        for x in (0, f.w - 1):
            f.front[2, x] = C('#20130f')
    head.cube((-4, 6, -12), (8, 8, 7), face)
    fringe = head.bone('fringe', (0, 14, -11))
    fringe.cube((-3, 12.6, -12.7), (6, 2, 3), wool, inflate=.05)
    snout = head.bone('snout', (0, 8.5, -12))

    def nose(f):
        f.material(SKIN[1:], grain=.6, fall=.7)
        for x in (1, f.w - 2):
            f.front[1, x] = C('#3b221b')
        f.front[0] = [mix(p, SKIN[4], .5) for p in f.front[0]]
    snout.cube((-2.5, 6.6, -15.4), (5, 4, 4), nose)
    for side, sx in (('r', -1), ('l', 1)):
        ear = head.bone(f'ear_{side}', (sx * 3.6, 13.6, -8), (24, 0, sx * 20))
        ear.cube((2.4 if sx > 0 else -6.4, 13, -11.6), (4, 1, 5), lambda f: (f.material(SKIN[1:], grain=.7, fall=.4), f.speckle(WOOL[3:6], .3, faces=('top',))), share='ear', mirror=sx > 0)
        ear.bone(f'coat_ear_{side}', (sx * 4.4, 13.5, -9)).cube((2.4 if sx > 0 else -6.4, 13, -11.6), (4, 1, 5), glossy, share='coat_ear', mirror=sx > 0, inflate=.42)

    def shank(f):
        f.material(WOOL[2:6], grain=.8, fall=1)
        f.rows(f.h - 3, f.h - 1, SKIN[1:4])
        f.rows(f.h - 1, f.h, ramp('#40261d', '#533328', n=2))
        f.bottom[:] = C('#40261d')
    for name, x, z in (('fr', -3.4, -4), ('fl', 3.4, -4), ('hr', -3.4, 5.6), ('hl', 3.4, 5.6)):
        leg = root.bone(f'leg_{name}', (x, 6, z))
        leg.cube((x - 1.5, 0, z - 1.5), (3, 6, 3), shank, share='leg', mirror=x > 0, inflate=-.03)
        leg.bone(f'coat_{name}', (x, 3, z)).cube((x - 1.5, 0, z - 1.5), (3, 6, 3), glossy, share='coat_leg', mirror=x > 0, inflate=.4)
    # the coat. It comes off in pieces, so it is made of pieces
    body.bone('coat_back', (0, 9.5, 4)).cube((-6, 5, 1), (12, 10, 7), glossy, inflate=.5)
    body.bone('coat_front', (0, 9.5, -3)).cube((-6, 5, -6), (12, 10, 7), glossy, inflate=.48)

    def mask(f):
        glossy(f)
        for x in (1, f.w - 2):                                                             # it has kept its eyes shut and then opened them
            f.front[3, x] = 0
        f.right[3, f.d - 2] = f.left[3, 1] = 0
    coat_head = head.bone('coat_head', (0, 10, -9))
    coat_head.cube((-4, 6, -12), (8, 8, 7), mask, inflate=.52)
    coat_head.cube((-2.5, 6.6, -15.4), (5, 4, 4), lambda f: (glossy(f), [f.front.__setitem__((1, x), C(COCOA[0])) for x in (1, 3)]), inflate=.4)
    for k, (at, _) in enumerate(SHARDS):                                                     # it bursts into more pieces than it was put on in, and they lie about for a while
        r.bone(f'shard_{k}', None, at).cube((at[0] - 2, at[1] - .5, at[2] - 2.5), (4, 1, 5), glossy, share='coat_ear', inflate=.1)
    truffle = r.bone('truffle', None, (0, 0, NOSE))                                          # not on it: it lies there whatever the pig does

    def lump(f):
        f.material(TRUFFLE[1:], grain=1.1, fall=1.2)
    truffle.cube((-1.5, 0, NOSE - 1.5), (3, 3, 3), lump, inflate=.02)
    truffle.cube((-2, .5, NOSE - .6), (2, 2, 2), lump, inflate=.06)
    truffle.cube((.4, .2, NOSE - 1.9), (2, 2, 2), lump, inflate=.03)
    moves_of_the_pig(r)
    return r


def moves_of_the_pig(r):
    def act(name, long, loop='hold_on_last_frame', coated=False, found=False):
        a = r.anim(name, long, loop)
        for bone in SHELL:
            a.scale(bone, (0, WHOLE if coated else GONE), (long, WHOLE if coated else GONE))
        a.scale('truffle', (0, WHOLE if found else GONE), (long, WHOLE if found else GONE))
        for k in range(len(SHARDS)): a.scale(f'shard_{k}', (0, GONE), (long, GONE))
        return a
    a = act('misc.idle', 4.0, True)
    a.wave('body', (0, .25, 0), channel='position').wave('head', (2.5, 0, 0), phase=.1).wave('ear_r', (0, 0, 4), cycles=2, phase=.2).wave('ear_l', (0, 0, -4), cycles=2, phase=.3).wave('tail', (0, 14, 0), cycles=4, steps=6)
    a.wave('snout', (0, 0, 4), cycles=4, steps=6)

    # there is something. There. No, there. It digs with the nose, and backward with the feet
    a = act('misc.dig', 3.4)
    a.scale('truffle', (0, GONE), (2.5, GONE), (2.6, WHOLE), (3.4, WHOLE)).pos('truffle', (0, (0, -4, 0)), (2.7, (0, -4, 0)), (2.98, (0, 5, 0)), (3.2, NONE), (3.28, (0, .8, 0)), (3.36, NONE), (3.4, NONE))
    keep(a, 'truffle', (0, (-70, 0, 30)), (2.7, (-70, 0, 30)), (3.2, NONE))
    sniff = [(0, NONE), (.3, (34, -14, 0)), (.55, (30, -10, 0)), (.8, (34, 12, 0)), (1.05, (30, 8, 0)), (1.25, (38, 0, 0))]
    for k in range(6):
        sniff += [(1.4 + .22 * k, (46, 0, (5, -5)[k % 2])), (1.51 + .22 * k, (32, 0, 0))]
    keep(a, 'head', *sniff, (2.72, (50, 0, 0)), (2.9, (6, 0, 0)), (3.4, (16, 0, 0)))
    keep(a, 'body', (0, NONE), (.3, (7, 0, 0)), (1.25, (9, 0, 0)), (2.72, (12, 0, 0)), (2.9, (-6, 0, 0)), (3.1, NONE))
    keep(a, 'leg_fr', (0, NONE), (1.4, NONE), *[(1.4 + .22 * k + .11 * j, ((-34, 26)[j], 0, 0)) for k in range(6) for j in range(2)], (2.8, NONE))
    keep(a, 'leg_fl', (0, NONE), (1.5, NONE), *[(1.5 + .22 * k + .11 * j, ((-34, 26)[j], 0, 0)) for k in range(5) for j in range(2)], (2.8, NONE))
    a.wave('tail', (0, 24, 0), cycles=9, steps=4)
    keep(a, 'ear_r', (0, NONE), (2.72, (10, 0, 0)), (2.9, (-34, 0, 0)), (3.2, (6, 0, 0)), (3.4, NONE))
    keep(a, 'ear_l', (0, NONE), (2.72, (10, 0, 0)), (2.9, (-34, 0, 0)), (3.2, (6, 0, 0)), (3.4, NONE))

    # such a day calls for a bath. Over it goes, and once the other way
    a = act('misc.roll', 4.0, found=True)                                                  # it gathers itself, lets itself fall, and gets up again with much less of a hurry
    side, back = (-4, 6, 0), (-7, 14, 0)
    keep(a, 'root', (0, NONE), (.35, (0, 0, -9)), (.6, (0, 0, -11)), (1.0, (0, 0, 97)), (1.1, (0, 0, 86)), (1.2, (0, 0, 93)), (1.65, (0, 0, 174)), (2.05, (0, 0, 198)), (2.4, (0, 0, 160)), (2.75, (0, 0, 190)), (3.15, (0, 0, 92)), (3.3, (0, 0, 86)),
         (3.72, (0, 0, -7)), (3.88, (0, 0, 2.5)), (4.0, NONE))
    keep(a, 'root', (0, NONE), (.6, NONE), (1.0, side), (1.1, (-4, 7.2, 0)), (1.2, side), (1.65, back), (2.75, back), (3.15, side), (3.3, side), (3.72, NONE), channel='pos')     # the river is on its right
    keep(a, 'body', (0, NONE), (.35, (0, 0, 0)), (.55, (7, 0, 0)), (.8, (-6, 0, 0)), (1.2, NONE), (3.3, NONE), (3.55, (6, 0, 0)), (3.8, (-3, 0, 0)), (4.0, NONE))
    keep(a, 'body', (0, NONE), (.55, (0, -1.6, 0)), (.75, NONE), (3.72, NONE), (3.82, (0, -.9, 0)), (3.95, NONE), channel='pos')
    for k, leg in enumerate(LEGS):
        keep(a, leg, (0, NONE), (.55, ((8, 8, -8, -8)[k], 0, 0)), (.95, (-20 if k < 2 else 20, 0, 0)), *[(1.3 + .17 * j, ((-38, 34)[(j + k) % 2], 0, 0)) for j in range(9)], (3.15, (14 if k % 2 else -14, 0, 0)), (3.7, NONE))
    for k, bone in enumerate(SHELL):
        a.scale(bone, (0, GONE), (1.2 + .15 * k, GONE), (1.5 + .15 * k, WHOLE), (4.0, WHOLE))
    keep(a, 'head', (0, (16, 0, 0)), (.35, (6, 10, 0)), (.6, (10, 0, 0)), (.95, (-14, 0, 0)), (1.8, (-24, 14, 0)), (2.5, (-24, -14, 0)), (3.15, (-6, 0, 0)), (3.7, (8, 0, 0)), (4.0, NONE))
    a.wave('tail', (0, 20, 0), cycles=7, steps=4)

    # it stands very straight, for it knows how it looks. Then it remembers the truffle, and by now it is chocolate
    a = act('misc.set', 4.2, coated=True, found=True)
    keep(a, 'head', (0, NONE), (.4, (-20, 0, 0)), (1.0, (-18, 0, 0)), (1.5, (-18, 0, 0)), (1.75, (-10, 0, 0)), (1.82, (-11, 0, 0)), *[(t + d, (-11 + v, 0, 0)) for t in (2.4, 3.1, 3.7) for d, v in ((0, 0), (.14, 5), (.45, 0))], (4.2, (-11, 0, 0)))
    keep(a, 'body', (0, NONE), (.4, (-4, 0, 0)), (1.75, (-3, 0, 0)), (4.2, (-3, 0, 0)))
    shake, still = [(0, NONE), (2.3, NONE)], []
    for t, how in ((2.4, .5), (3.1, .8), (3.7, 1.2)):
        shake += [(t + .07 * k, (0, 0, how * (1 if k % 2 else -1) * 3)) for k in range(6)] + [(t + .46, NONE)]
    keep(a, 'root', *shake)
    keep(a, 'tail', (0, NONE), (.6, (0, 13, 0)), (1.2, (0, -13, 0)), (1.75, NONE), *[(t + .12 * k, (0, (26, -26)[k % 2], 0)) for t in (2.4, 3.1, 3.7) for k in range(3)], (4.2, NONE))      # the tail is the only thing that was not in it
    keep(a, 'leg_fr', (0, NONE), (.4, (4, 0, 0)), (4.2, (4, 0, 0)))

    # and out
    a = act('misc.crack', 2.4, found=True)
    a.dense = True
    for bone in SHELL: a.scale(bone, (0, WHOLE), (.22, (1.05, 1.05, 1.05)), (.28, (1.09, 1.09, 1.09)), (.3, GONE), (2.4, GONE))
    for k, ((x, y, z), (vx, vy, vz)) in enumerate(SHARDS):
        g = 512                                                                                # they fall as everything falls in the game, land, hop once, lie there, and the ground takes them
        lands = (vy + math.sqrt(vy * vy + 2 * g * (y - .6))) / g
        way = [(.28 + lands * j / 7, (vx * lands * j / 7, vy * lands * j / 7 - g / 2 * (lands * j / 7) ** 2, vz * lands * j / 7)) for j in range(8)]
        end, (ex, ey, ez) = way[-1]
        way += [(end + .07, (ex + vx * .03, ey + 1.6, ez + vz * .03)), (end + .15, (ex + vx * .05, ey, ez + vz * .05)), (1.95 + .02 * k, (ex + vx * .05, ey, ez + vz * .05)), (2.15 + .02 * k, (ex + vx * .05, ey - 1.6, ez + vz * .05))]
        a.pos(f'shard_{k}', (0, NONE), *way, (2.4, way[-1][1]))
        whole = 360 * (1 if vz > 0 else -1)
        a.rot(f'shard_{k}', (0, NONE), (.28, NONE), (end, (whole, k * 77 % 180 - 90, 0)), (2.4, (whole, k * 77 % 180 - 90, 0)))
        big = 1.15 + .13 * (k % 4)
        a.scale(f'shard_{k}', (0, GONE), (.24, GONE), (.29, (big, 1, big)), (2.16 + .02 * k, (big, 1, big)), (2.4, GONE))
    keep(a, 'body', (0, (-3, 0, 0)), (.24, (6, 0, 0)), (.36, (-9, 0, 0)), (.55, NONE), *[(.7 + .08 * k, (0, 0, (9, -9)[k % 2])) for k in range(7)], (1.35, NONE), (2.4, NONE))
    keep(a, 'head', (0, (-11, 0, 0)), (.24, (14, 0, 0)), (.36, (-24, 0, 0)), (.6, NONE), *[(.74 + .08 * k, (0, 0, (-14, 14)[k % 2])) for k in range(7)], (1.4, NONE), (1.6, (12, 26, 0)), (1.85, (12, 26, 0)), (2.1, (14, -14, 0)), (2.4, (10, 0, 0)))
    keep(a, 'ear_r', (0, NONE), (.66, NONE), *[(.78 + .08 * k, (0, 0, (-46, 30)[k % 2])) for k in range(6)], (1.45, NONE))
    keep(a, 'ear_l', (0, NONE), (.66, NONE), *[(.78 + .08 * k, (0, 0, (-30, 46)[k % 2])) for k in range(6)], (1.45, NONE))

    # with its eyes shut, or it would be, if one could see it
    a = act('misc.eat', 2.2, found=True)
    a.scale('truffle', (0, WHOLE), (.46, WHOLE), (.58, GONE), (2.2, GONE))
    keep(a, 'head', (0, (10, 0, 0)), (.45, (44, 0, 0)), (.6, (44, 0, 0)), (.95, (-14, 0, 0)), *[(1.05 + .13 * k, (-14 + 5 * (k % 2), 0, 0)) for k in range(7)], (2.2, NONE))
    keep(a, 'body', (0, NONE), (.45, (9, 0, 0)), (.95, NONE))
    keep(a, 'snout', (0, NONE), (.95, NONE), *[(1.05 + .13 * k, (0, 0, (8, -8)[k % 2])) for k in range(7)], (2.2, NONE))
    a.wave('tail', (0, 26, 0), cycles=6, steps=4)

    # it was here. It was here a moment ago
    a = act('misc.robbed', 3.0)
    keep(a, 'head', (0, (10, 0, 0)), (.4, (40, 0, 0)), (.8, (40, 0, 0)), (1.1, (36, 28, 0)), (1.4, (36, 28, 0)), (1.7, (36, -28, 0)), (2.0, (36, -28, 0)), (2.4, (-16, 0, 0)), (3.0, (-14, 0, 0)))
    keep(a, 'body', (0, NONE), (2.35, NONE), (2.7, (-22, 0, 0)), (3.0, (-22, 0, 0)))
    for leg in LEGS[2:]:                                                                   # it sits down
        keep(a, leg, (0, NONE), (2.35, NONE), (2.7, (-70, 0, 0)))
        keep(a, leg, (0, NONE), (2.35, NONE), (2.7, (0, -4.4, 0)), channel='pos')
    keep(a, 'body', (0, NONE), (2.35, NONE), (2.7, (0, -3, 1)), channel='pos')
    for side in 'rl':
        keep(a, f'ear_{side}', (0, NONE), (.8, (-20, 0, 0)), (2.35, (-20, 0, 0)), (2.7, (26, 0, 0)))


# --------------------------------------------------------------------------------------------------------- the unset
BLOOM = ramp('#8f7f77', '#ab9c94', '#c6bab2', '#ddd5ce', n=6)
FROZEN = ramp('#9db4b4', '#c3d3d1', '#e3ebe8', n=5)
HOLLOW = ramp('#150b08', '#22130e', n=3)
IRON = ramp('#25282c', '#3a3f45', '#565c63', n=5)
FIGURE = ('skirt', 'torso')
POOLS = ('pool', 'pool_b')


def the_unset():
    r = Rig('the_unset', 128, seed=641, visible=(5, 3))
    root = r.bone('root')
    figure = root.bone('figure', (0, 0, 0))

    def seam(f):
        """Where the two halves of the mold met, on both sides, a line that somebody would have scraped off in the morning."""
        for side in (f.right, f.left):
            x = side.shape[1] // 2
            for y in range(side.shape[0]):
                side[y, x] = C(mix(side[y, x], SHINE[0], .45))
                if x + 1 < side.shape[1]:
                    side[y, x + 1] = C(mix(side[y, x + 1], COCOA[0], .35))

    def robe(f):
        glossy(f)
        for x in range(1, f.w, 4):                                                          # folds, cast and not sewn
            for face in (f.front, f.back):
                for y in range(1, f.h):
                    face[y, x] = C(mix(face[y, x], COCOA[0], .32))
                    if x + 1 < f.w:
                        face[y, x + 1] = C(mix(face[y, x + 1], SHINE[0], .22))
        seam(f)
    skirt = figure.bone('skirt', (0, 0, 0))
    skirt.cube((-9, 0, -8), (18, 4, 16), robe)
    skirt.cube((-7.5, 3.8, -6.5), (15, 6, 13), robe)
    torso = skirt.bone('torso', (0, 9, 0))
    torso.cube((-6.5, 9, -4.5), (13, 11, 9), robe)
    torso.cube((-7.5, 17, -5), (15, 4, 10), lambda f: (glossy(f), seam(f)))                    # a collar over the shoulders
    head = torso.bone('head', (0, 21, 0))

    def face(f):
        glossy(f, COCOA[3:8])
        for x0 in (1, 5):
            for y in (3, 4):
                for x in (x0, x0 + 1):
                    f.front[y, x] = C(f.pick(HOLLOW))
        f.front[2, 1:7] = [mix(p, COCOA[1], .5) for p in f.front[2, 1:7]]
        f.front[5, 3:5] = [mix(p, SHINE[1], .5) for p in f.front[5, 3:5]]
        seam(f)
    head.cube((-4, 20.6, -4.5), (8, 8, 8), face)
    head.cube((-3.5, 17.4, -5.8), (7, 5, 3), lambda f: (glossy(f, COCOA[2:6]), [f.front.__setitem__((slice(None), x), [C(mix(p, COCOA[0], .3)) for p in f.front[:, x]]) for x in (1, 3, 5)]))      # beard
    head.cube((-6, 27, -6.5), (12, 2, 12), lambda f: (glossy(f), seam(f)))                      # a wide hat, as watchmen wear them
    head.cube((-4, 28.8, -4.5), (8, 3, 8), lambda f: (glossy(f), seam(f)), inflate=-.1)
    for side, sx in (('r', -1), ('l', 1)):
        arm = torso.bone(f'arm_{side}', (sx * 8.6, 19, 0), (0, 0, 0))
        arm.cube((7.2 if sx > 0 else -11.2, 8, -2.5), (4, 12, 5), lambda f: (glossy(f), f.rows(f.h - 3, f.h - 2, COCOA[1])), share='arm', mirror=sx > 0)
        arm.cube((7.7 if sx > 0 else -10.7, 5.6, -2), (3, 3, 4), lambda f: glossy(f, COCOA[3:8]), share='hand', mirror=sx > 0)
    # bloom: what chocolate gets when it has been too cold for it, and rime where it would have settled on anybody

    def bloom(much, rime_=0.0):
        def paint(f):
            for name in f.NAMES:
                a = getattr(f, name)
                h, w = a.shape[:2]
                if not h or not w:
                    continue
                lie = riglib._smooth(f.rng, h, w, 4)
                for y in range(h):
                    for x in range(w):
                        v = much + lie[y, x] * .5 + f.rng.normal(0, .12)
                        c = f.pick(BLOOM[:4])
                        if name == 'top' and rime_ or rime_ and y < 2 and f.rng.random() < rime_ - y * .3:
                            c, v = f.pick(FROZEN[1:]), .9
                        a[y, x] = (*C(c)[:3], int(np.clip(v, 0, .86) * 255)) if v > .16 else 0
        return paint
    cold = [(skirt, (-9, 0, -8), (18, 4, 16), .5, 0), (skirt, (-7.5, 3.8, -6.5), (15, 6, 13), .46, 0), (torso, (-6.5, 9, -4.5), (13, 11, 9), .46, 0), (torso, (-7.5, 17, -5), (15, 4, 10), .5, .8),
            (head, (-4, 20.6, -4.5), (8, 8, 8), .3, 0), (head, (-6, 27, -6.5), (12, 2, 12), .5, .8)]
    chill = {}
    for k, (bone, at, size, much, rime_) in enumerate(cold):
        if bone.name not in chill:
            chill[bone.name] = bone.bone('cold_' + bone.name, bone.pivot)

        def on(f, much=much, rime_=rime_, k=k):
            bloom(much, rime_)(f)
            if k == 4:
                f.front[2:6, 1:7] = 0
        chill[bone.name].cube(at, size, on, inflate=.14)
    for k, (x, z, long) in enumerate(((-5.6, -6, 3), (5.4, -6.1, 4), (-5.7, 1, 2), (5.6, 3, 3), (2.4, 5.2, 3))):        # from the brim
        chill['head'].cube((x - .5, 27.2 - long, z - .5), (1, long, 1), lambda f: f.material(FROZEN, grain=.5, fall=-1).alpha(205), share=f'ice_{long}')
    for side, sx in (('r', -1), ('l', 1)):
        cuff = r.by_name[f'arm_{side}'].bone(f'cold_arm_{side}', (sx * 8.6, 19, 0))
        cuff.cube((7.2 if sx > 0 else -11.2, 8, -2.5), (4, 12, 5), bloom(.48, .8), share='cold_arm', mirror=sx > 0, inflate=.13)
        for x, z, long in ((sx * 9.6, -1.4, 3), (sx * 8.4, 1.2, 2)):
            cuff.cube((x - .5, 5.8 - long, z - .5), (1, long, 1), lambda f: f.material(FROZEN, grain=.5, fall=-1).alpha(205), share=f'ice_{long}')
    # drops: only while it runs. They are flat and lie on what they run over
    wet = figure.bone('wet', (0, 0, 0))
    for x, y, long in ((-6, 0, 3), (-1.6, 0, 5), (4.4, 0, 4)):
        for z, name in ((-8.6, 'a'), (7.6, 'b')):
            wet.cube((x, y, z), (2, long, 1), lambda f: glossy(f, COCOA[4:8]), share=f'run_{long}', inflate=.03)
    wet.cube((-10.4, .1, -9.4), (21, 1, 19), lambda f: glossy(f, COCOA[3:8]), inflate=-.04)

    # what it is when it is nothing else
    pool = root.bone('pool', (0, 0, 0))
    pool.cube((-9, 0, -12), (18, 1, 24), lambda f: glossy(f, COCOA[3:8], 1.2), inflate=-.02)
    pool.cube((-12, 0, -8), (24, 1, 17), lambda f: glossy(f, COCOA[3:8], 1.2), inflate=-.1)
    pool.cube((-6, .8, -7), (12, 1, 13), lambda f: glossy(f, COCOA[4:9], 1.3))
    pool.cube((-9.6, .7, -2), (7, 1, 7), lambda f: glossy(f, COCOA[4:9], 1.3))
    crust = root.bone('crust', (0, 0, 0))                                                    # and that puddle, set
    crust.cube((-9, 0, -12), (18, 1, 24), bloom(.5), inflate=.1)
    crust.cube((-12, 0, -8), (24, 1, 17), bloom(.5), inflate=.04)
    crust.cube((-6, .8, -7), (12, 1, 13), bloom(.54), inflate=.18)
    crust.cube((-9.6, .7, -2), (7, 1, 7), bloom(.5), inflate=.56)
    # the lantern was real. It was to be put into his hand, and burn there for one night
    lantern = root.bone('lantern', (-9.2, 6, -2))

    def cage(f):
        f.material(IRON[1:], grain=.7, fall=1)
        for side in f.sides():
            side[1:-1, 1:-1] = [[C(f.pick(ramp('#4c585c', '#66757a', n=3))) for _ in range(side.shape[1] - 2)] for _ in range(side.shape[0] - 2)]
    lantern.cube((-11.7, -.6, -4.5), (5, 6, 5), cage)
    lantern.cube((-10.7, 5.2, -3.5), (3, 1, 3), lambda f: f.material(IRON, grain=.6))
    lantern.cube((-9.7, 6, -2.5), (1, 1, 1), lambda f: f.material(IRON, grain=.6), inflate=.06)
    moves_of_the_unset(r)
    return r


HAND = (0, 2.4, 0)                                                                           # the lantern hangs clear of the ground when he stands


def moves_of_the_unset(r):
    cold = [b for b in r.by_name if b.startswith('cold_')]
    HOLD = 'hold_on_last_frame'
    TALL, FLAT, SAGS = WHOLE, (1.25, .03, 1.25), (1.07, .86, 1.07)

    def act(name, long, loop, figure=None, wet=None, chilled=None, pool=GONE, crust=GONE, lamp=HAND):
        a = r.anim(name, long, loop)
        for bone, size in (('figure', figure), ('wet', wet), ('pool', pool), ('crust', crust), *((b, chilled) for b in cold)):
            if size is not None:
                a.scale(bone, (0, size), (long, size))
        if lamp is not None:
            a.pos('lantern', (0, lamp), (long, lamp))
        return a
    # set: upright, one stiff piece. It does not breathe. It ticks a little, as things do that get colder
    a = act('misc.cold', 5.0, True, TALL, GONE, WHOLE)
    a.rot('head', (0, NONE), (3.0, NONE), (3.06, (0, 5, 0)), (4.4, (0, 5, 0)), (4.46, NONE), (5, NONE))
    # unset: everything hangs, and slowly goes on hanging
    a = act('misc.idle', 4.0, True, SAGS, WHOLE, GONE, lamp=(0, .8, 0))
    a.wave('figure', (.02, -.03, .02), base=SAGS, channel='scale').wave('torso', (3, 0, 2.5), base=(9, 0, 0)).wave('head', (3, 0, -4), base=(12, 0, 5), phase=.12)
    a.wave('arm_r', (4, 0, 0), base=(-9, 0, 3), phase=.2).wave('arm_l', (4, 0, 0), base=(-9, 0, -3), phase=.35).wave('lantern', (4, 0, 3), phase=.3)
    a.wave('arm_l', (0, -1, 0), base=(0, -1.2, 0), channel='position', phase=.35)
    # it lets go of its shape. The hat is the last to go under
    a = act('attack.sink', 1.3, HOLD, None, None, GONE, None, GONE, None)
    a.scale('figure', (0, SAGS), (.25, (1.0, .97, 1.0)), (.7, (1.2, .5, 1.2)), (1.05, (1.28, .1, 1.28)), (1.12, FLAT), (1.14, GONE), (1.3, GONE)).scale('wet', (0, WHOLE), (.8, WHOLE), (.9, GONE), (1.3, GONE))
    a.scale('pool', (0, GONE), (.3, GONE), (.34, (.55, 1, .55)), (1.05, (1.12, 1, 1.12)), (1.3, WHOLE))
    keep(a, 'torso', (0, (9, 0, 0)), (.25, (-6, 0, 0)), (.8, (24, 0, 8))), keep(a, 'head', (0, (12, 0, 5)), (.25, (-14, 0, 0)), (.8, (20, 0, 10)))
    # the lantern stays outside until there is nothing left to be outside of, and then it swims in
    a.pos('lantern', (0, (0, .8, 0)), (.25, (0, 2, 0)), (.7, (-3.4, .5, -1)), (.95, (-3, .9, -1)), (1.3, (9.2, 2.1, 2))).rot('lantern', (0, NONE), (.3, (0, 0, -9)), (.75, (0, 0, 12)), (1.0, (0, 0, -7)), (1.3, (0, 0, 15)))
    AFLOAT = (9.2, 2.1, 2)
    a = act('misc.flow', 1.0, True, GONE, GONE, GONE, None, GONE, AFLOAT)                       # a lantern goes over the snow all by itself
    a.wave('pool', (.05, 0, -.07), base=(.95, 1, 1.06), channel='scale', cycles=1).rot('lantern', *[(k / 12, (7 * np.sin(k / 12 * 6.2832), 0, 9 + 6 * np.cos(k / 12 * 6.2832))) for k in range(13)])
    # wide, and wider. It loses its shine from the edge inward
    a = act('attack.spread', 1.4, HOLD, GONE, GONE, GONE, None, None, None)
    a.scale('pool', (0, WHOLE), (.2, (.9, 1.5, .9)), (.6, (1.9, 1, 1.9)), (1.0, (2.4, 1, 2.4)), (1.2, (2.35, 1.1, 2.35)), (1.4, (2.35, 1.06, 2.35))).scale('crust', (0, GONE), (.82, GONE), (.84, (.2, 1, .2)), (1.22, (2.36, 1.2, 2.36)), (1.4, (2.36, 1.14, 2.36)))
    a.pos('lantern', (0, AFLOAT), (.2, (9.2, 3.4, 2)), (.6, AFLOAT), (1.4, AFLOAT)).rot('lantern', (0, (0, 0, 15)), (.2, (0, 0, -8)), (.7, (0, 0, 15)), (1.0, (0, 0, 11)), (1.4, (0, 0, 11)))
    # out of the hard plate he comes up, cold, in jerks: it is no longer running, it is being pushed. First the plate has to be drawn in, from however wide it is
    def rise(name, wide):
        a = act(name, 1.5, HOLD, None, GONE, WHOLE, None, None, None)
        a.scale('figure', (0, GONE), (.4, GONE), (.44, (1.12, .05, 1.12)), (.66, (1.05, .42, 1.05)), (.76, (1.05, .4, 1.05)), (.95, (1.02, .8, 1.02)), (1.05, (1.02, .78, 1.02)), (1.24, (1, 1.04, 1)), (1.34, TALL), (1.5, TALL))
        flat = [(0, wide), (.1, wide), (.55, 1.2), (.75, 1.17), (.95, .9), (1.05, .88), (1.26, .4)]
        a.scale('pool', *[(t, (w, 1.06 - .4 * (t > .9), w)) for t, w in flat], (1.3, GONE), (1.5, GONE)).scale('crust', *[(t, (w * 1.005, 1.14 - .4 * (t > .9), w * 1.005)) for t, w in flat], (1.3, GONE), (1.5, GONE))
        a.pos('lantern', (0, AFLOAT), (.15, AFLOAT), (.5, (-2.6, 1.6, -1)), (.95, (-1, 1.4, 0)), (1.24, (0, 3, 0)), (1.36, HAND), (1.5, HAND)).rot('lantern', (0, (0, 0, 11)), (.5, (0, 0, -6)), (.95, NONE), (1.25, (0, 0, -9)), (1.38, (0, 0, 4)), (1.5, NONE))
    rise('attack.rise', 2.35)
    rise('misc.unstick', 1.25)
    # back into shape without anybody in it
    a = act('misc.gather', 1.4, HOLD, None, None, GONE, None, GONE, None)
    a.scale('figure', (0, GONE), (.1, GONE), (.12, FLAT), (.6, (1.2, .5, 1.2)), (1.0, (1.02, .95, 1.02)), (1.2, (1.1, .8, 1.1)), (1.4, SAGS)).scale('wet', (0, GONE), (.6, GONE), (.7, WHOLE), (1.4, WHOLE))
    a.scale('pool', (0, WHOLE), (.6, (1.1, 1, 1.1)), (1.0, (.8, .8, .8)), (1.04, GONE), (1.4, GONE))
    a.pos('lantern', (0, AFLOAT), (.35, (-3, 1.4, -1)), (1.0, (-.6, 1.4, 0)), (1.4, (0, .8, 0))).rot('lantern', (0, (0, 0, 15)), (.4, (0, 0, -8)), (1.0, (0, 0, 5)), (1.4, NONE))
    # it has set in the wrong moment: a plate, with a lantern standing on it. It strains
    def stuck(name, *wide):
        a = act(name, 3.0, HOLD, GONE, GONE, GONE, None, None, AFLOAT)
        a.scale('pool', *[(t, (w, 1.1, w)) for t, w in wide]).scale('crust', *[(t, (w * 1.005, 1.14, w * 1.005)) for t, w in wide])
        pulls = [(t + .06 * k, k, how) for t, how in ((.5, 1), (1.3, 1.4), (2.2, 2)) for k in range(6)]
        keep(a, 'root', (0, NONE), *[(t, (0, (1.8, -1.8)[k % 2] * how, 0)) for t, k, how in pulls], (3.0, NONE))
        keep(a, 'lantern', (0, (0, 0, 11)), *[(t, (0, 0, 11 + (4, -4)[k % 2] * how)) for t, k, how in pulls], (3.0, (0, 0, 11)))
    stuck('misc.stuck', (0, 1.02), (.12, 1.25), (3.0, 1.25))
    stuck('misc.stuck_wide', (0, 2.35), (.5, 2.35), (.86, 1.95), (1.3, 1.95), (1.66, 1.6), (2.2, 1.6), (2.6, 1.25), (3.0, 1.25))      # with every pull it comes in a little
    # the cold lets go of him, from the hat down, and everything that was upright remembers that it is soft
    a = act('misc.thaw', 1.3, HOLD, None, None, None, GONE, GONE, None)
    a.scale('figure', (0, TALL), (.18, (.99, 1.03, .99)), (.75, (1.12, .78, 1.12)), (1.0, (1.03, .92, 1.03)), (1.3, SAGS)).scale('wet', (0, GONE), (.55, GONE), (.95, WHOLE), (1.3, WHOLE))
    for k, bone in enumerate(('cold_head', 'cold_arm_r', 'cold_torso', 'cold_arm_l', 'cold_skirt')):
        a.scale(bone, (0, WHOLE), (.14 + .14 * k, WHOLE), (.32 + .14 * k, (.9, .8, .9)), (.36 + .14 * k, GONE), (1.3, GONE))
    keep(a, 'torso', (0, NONE), (.2, (-3, 0, 0)), (.78, (17, 0, 4)), (1.05, (6, 0, -1)), (1.3, (9, 0, 0))), keep(a, 'head', (0, NONE), (.25, (-4, 0, 0)), (.85, (25, 0, 9)), (1.1, (8, 0, 3)), (1.3, (12, 0, 5)))
    keep(a, 'arm_r', (0, NONE), (.4, (4, 0, 0)), (.9, (-16, 0, 6)), (1.3, (-9, 0, 3))), keep(a, 'arm_l', (0, NONE), (.3, (4, 0, 0)), (.8, (-15, 0, -6)), (1.3, (-9, 0, -3)))
    a.pos('lantern', (0, HAND), (.75, (-1, .3, 0)), (1.3, (0, .8, 0))).rot('lantern', (0, NONE), (.6, (0, 0, 9)), (.95, (0, 0, -6)), (1.3, NONE))
    # too warm. It has no bones, and now it has not even manners
    def melt(name, low):
        a = act(name, 3.3, HOLD, None, None, GONE, None, GONE, None)
        if low:                                                                               # it was a puddle: it boils up, and gets no farther than that at first
            a.scale('figure', (0, GONE), (.2, GONE), (.22, FLAT), (.7, (1.3, .3, 1.3)), (.9, (1.34, .22, 1.34)), (1.25, (1.22, .44, 1.22)), (1.8, (1.18, .5, 1.18)), (2.4, (1.24, .4, 1.24)), (3.0, (1.1, .74, 1.1)), (3.3, SAGS))
            a.scale('wet', (0, GONE), (.7, GONE), (1.1, WHOLE), (3.3, WHOLE)).scale('pool', (0, (1, 1, 1)), (.3, (1.12, 1.3, 1.12)), (.6, (1.1, .8, 1.1)), (2.4, (1.24, .8, 1.24)), (3.0, (.9, .8, .9)), (3.2, (.7, .8, .7)), (3.22, GONE), (3.3, GONE))
            a.pos('lantern', (0, AFLOAT), (.5, (-3.4, 1, -1)), (1.2, (-3, .6, 0)), (2.4, (-3, .4, 0)), (3.3, (0, .8, 0))).rot('lantern', (0, (0, 0, 11)), (.5, (0, 0, -8)), (1.2, NONE), (3.3, NONE))
        else:                                                                                 # he feels it coming, draws himself up once more, and shivers
            a.scale('figure', (0, SAGS), (.24, (1.02, .97, 1.02)), (.42, (1.03, .95, 1.03)), (.85, (1.17, .6, 1.17)), (1.25, (1.22, .44, 1.22)), (1.8, (1.18, .5, 1.18)), (2.4, (1.24, .4, 1.24)), (3.0, (1.1, .74, 1.1)), (3.3, SAGS))
            a.scale('wet', (0, WHOLE), (3.3, WHOLE)).scale('pool', (0, GONE), (.45, GONE), (.5, (.7, .8, .7)), (1.25, (1.2, .8, 1.2)), (2.4, (1.24, .8, 1.24)), (3.0, (.9, .8, .9)), (3.2, (.7, .8, .7)), (3.22, GONE), (3.3, GONE))
            a.rot('figure', (0, NONE), *[(.16 + .05 * k, (0, 0, (1.6, -1.6)[k % 2])) for k in range(7)], (.55, NONE), (3.3, NONE))
            a.pos('lantern', (0, (0, .8, 0)), (.3, (0, 1.8, 0)), (.9, (-3, .5, 0)), (2.4, (-3, .4, 0)), (3.3, (0, .8, 0)))
        up = (9, 0, 0), (12, 0, 5)
        keep(a, 'torso', (0, up[0]), (.3, (0, 0, 0)), (1.2, (26, 0, 9)), (1.8, (20, 0, -8)), (2.4, (28, 0, 8)), (3.3, up[0])), keep(a, 'head', (0, up[1]), (.3, (-6, 0, 0)), (1.2, (24, 0, 14)), (1.8, (20, 0, -12)), (2.4, (26, 0, 12)), (3.3, up[1]))
    melt('misc.melt', False)
    melt('misc.melt_flat', True)
    # one stiff arm goes up until there is no more up. It ticks. Then all of him comes down
    a = act('attack.smash', 1.6, HOLD, TALL, GONE, WHOLE)
    keep(a, 'arm_l', (0, NONE), (.2, (-50, 0, 0)), (.32, (-48, 0, 0)), (.55, (-112, 0, 0)), (.66, (-110, 0, 0)), (.88, (-162, 0, 0)), (1.0, (-164, 0, 0)), (1.12, (-42, 0, 0)), (1.2, (-46, 0, 0)), (1.6, NONE))
    keep(a, 'figure', (0, NONE), (.88, (-8, 0, 0)), (1.0, (-9, 0, 0)), (1.12, (13, 0, 0)), (1.25, (10, 0, 0)), (1.6, NONE))
    keep(a, 'lantern', (0, NONE), (.88, (-10, 0, 0)), (1.12, (24, 0, 0)), (1.35, (-10, 0, 0)), (1.6, NONE))
    # and when it is soft it slaps, with an arm that is longer than it was
    a = act('attack.slap', .9, HOLD, SAGS, WHOLE, GONE, lamp=(0, .8, 0))
    keep(a, 'torso', (0, (9, 0, 0)), (.35, (4, 34, 0)), (.5, (16, -30, 0)), (.62, (16, -34, 0)), (.9, (9, 0, 0)))
    keep(a, 'arm_l', (0, (-9, 0, -3)), (.35, (20, 0, -44)), (.5, (-84, 0, -8)), (.62, (-70, 0, 0)), (.9, (-9, 0, -3)))
    keep(a, 'arm_l', (0, WHOLE), (.35, (.95, 1.1, .95)), (.5, (.85, 1.5, .85)), (.65, (.95, 1.15, .95)), (.9, WHOLE), channel='scale')


def chocolate_cast():
    """What somebody stands in, up to the knees. It is hollow in the middle, and there are legs in it."""
    r = Rig('chocolate_cast', 64, seed=647, visible=(2, 2))
    root = r.bone('root')

    def dull(f):
        f.material(COCOA[2:6], grain=.8, fall=1.2)
        for a in f.all():
            lie = riglib._smooth(f.rng, *a.shape[:2], 3)
            for y in range(a.shape[0]):
                for x in range(a.shape[1]):
                    if lie[y, x] > .1:
                        a[y, x] = C(mix(a[y, x], f.pick(BLOOM[:3]), float(min(.55, lie[y, x] * .6))))
    whole = root.bone('whole', (0, 0, 0))
    whole.cube((-7, 0, -7), (14, 3, 14), dull)
    whole.cube((-5.5, 2.8, -5), (11, 4, 10), dull)
    whole.cube((-4.6, 6.6, -4), (9, 2, 8), dull)
    for k, (x, z, w) in enumerate(((-9, -3, 3), (6, -5, 3), (-3, 6, 3), (1, -9, 3))):
        whole.cube((x, 0, z), (w, 1, 4), dull, share='lip', inflate=-.03)
    cracks = root.bone('cracks', (0, 0, 0))

    def crack(f):
        for a in f.sides():
            h, w = a.shape[:2]
            for x0 in range(2, w, 5):
                x = x0
                for y in range(h):
                    a[y, min(w - 1, max(0, x))] = C(HOLLOW[1])
                    x += int(f.rng.integers(-1, 2))
        x = f.w // 2
        for y in range(f.d):
            f.top[y, min(f.w - 1, max(0, x))] = C(HOLLOW[1])
            x += int(f.rng.integers(-1, 2))
    cracks.cube((-7, 0, -7), (14, 3, 14), crack, inflate=.08)
    cracks.cube((-5.5, 2.8, -5), (11, 4, 10), crack, inflate=.08)
    for name, long, much in (('misc.idle', 1.0, GONE), ('misc.cracked', 1.0, WHOLE)):
        a = r.anim(name, long, True)
        a.scale('cracks', (0, much), (long, much))
    a = r.anim('misc.form', .4, 'hold_on_last_frame')
    a.scale('whole', (0, (1.3, .1, 1.3)), (.25, (.95, 1.12, .95)), (.4, WHOLE)).scale('cracks', (0, GONE), (.4, GONE))
    return r


THINGS = {'chocolate_cast': chocolate_cast}


# ------------------------------------------------------------------------------------------------------------ things
def truffle_picture():
    rows = ['................', '................', '................', '......bbbb......', '....bbccdcb.....', '...bccddccbb....', '...bcdedcbcbb...', '..bccddcbccdb...', '..bbccbbccdcba..', '..abcbbcccccba..', '..abbccbbccba...', '...abbcbbcbba...', '....aabbbbaa....', '......aaaa......', '................', '................']
    key = dict(a=TRUFFLE[0], b=TRUFFLE[1], c=TRUFFLE[3], d=TRUFFLE[4], e=TRUFFLE[5])
    im = Image.new('RGBA', (16, 16))
    for y, line in enumerate(rows):
        for x, ch in enumerate(line):
            if ch != '.':
                im.putpixel((x, y), C(key[ch]))
    return im


def his_lantern():
    key, pool = 'item.frostbound.unlit_lantern', drop('minecraft:lantern', 1, 1, chance=.08)
    pool['entries'][0]['modifier'] = [{'type': 'minecraft:set_name', 'target': 'item_name', 'name': {'translate': key}},
                                      {'type': 'minecraft:set_lore', 'mode': 'append', 'lore': [{'translate': key + '.lore', 'color': 'gray', 'italic': True}]}]
    return pool


BLANK = '................'
CREATURES = {
    'truffle_pig': dict(
        name='Truffle Pig', rig=truffle_pig,
        voice={'ambient': ('Truffle Pig snuffles', loan('entity.pig.ambient', .7, .8)), 'hurt': ('Truffle Pig hurts', loan('entity.pig.hurt', .8, .85)), 'death': ('Truffle Pig dies', loan('entity.pig.death', .8, .85))},
        sounds={'sniff': ('Something is sniffed at', loan('entity.sniffer.sniffing', .7, 1.3)), 'dig': ('Snow is dug up', loan('entity.sniffer.digging', .6, 1.2)), 'find': ('A truffle turns up', loan('entity.item.pickup', .6, .7)),
                'roll': ('Something rolls in chocolate', loan('block.honey_block.slide', 1, .8)), 'strain': ('Chocolate creaks', loan('block.nether_wart.break', .7, .5)), 'grunt': ('Truffle Pig cannot open its mouth', loan('entity.pig.ambient', .4, .55)),
                'crack': ('Chocolate cracks', loan('block.decorated_pot.shatter', .8, .9)), 'eat': ('Truffle Pig eats', loan('entity.generic.eat', .8, .8)), 'robbed': ('Truffle Pig is disappointed', loan('entity.pig.ambient', .8, .6))},
        loot=[drop('minecraft:porkchop', 1, 2), drop('snow_truffle', 0, 1)],
        egg=('#deb685', [('#cda06d', 6), ('#f5dfbd', 5)], ([
            BLANK, BLANK, BLANK, BLANK, '...ee....ee.....', '...eewwwwee.....', '....wwwwww......', '....kwsswk......', '....ssssss......', '....snssns......', '....ssssss......', '.....ssss.......', BLANK, BLANK, BLANK, BLANK],
            dict(e=SKIN[1], w=WOOL[6], s=SKIN[3], n='#3b221b', k='#20130f')))),
    'the_unset': dict(
        name='Unset', rig=the_unset,
        voice={'ambient': ('Chocolate drips', loan('block.honey_block.slide', .5, .6)), 'hurt': ('Unset gives way', loan('entity.slime.hurt', .7, .6)), 'death': ('Unset falls apart', loan('block.decorated_pot.shatter', .9, .6))},
        sounds={'sink': ('Something loses its shape', loan('block.honey_block.fall', 1.1, .5)), 'flow': ('A lantern slides over the snow', loan('block.honey_block.slide', .6, .9), loan('block.lantern.hit', .5, .8)),
                'spread': ('Chocolate spreads', loan('block.honey_block.place', 1.1, .6)), 'set': ('Chocolate sets', loan('block.packed_mud.place', 1.2, .5)), 'rise': ('Somebody is unmolded', loan('block.packed_mud.break', 1, .6)),
                'chip': ('Chocolate chips', loan('block.packed_mud.hit', 1, .9)), 'raise': ('Something stiff is raised', loan('block.nether_wart.break', .8, .4)), 'smash': ('Something hard comes down', loan('entity.zombie.attack_wooden_door', .7, .7)),
                'slap': ('Unset slaps', loan('entity.slime.attack', .8, .7)), 'melt': ('Chocolate melts', loan('block.lava.pop', .8, .6)), 'crumble': ('A cast breaks', loan('block.decorated_pot.break', 1, .8)), 'step': ('Something squelches', loan('block.honey_block.step', .6, .7))},
        loot=[drop('cocoa_ingot', 0, 2), drop('minecraft:cocoa_beans', 0, 2), his_lantern()],
        egg=('#683b27', [('#532d1d', 6), ('#96613f', 5)], ([
            BLANK, BLANK, '.....cccccc.....', '...cclccccccc...', '.....cddcdd.....', '.....cddcdd.....', '.....cclccc.....', '...clcccccclc...', '..cclcbbbbclcc..', '..cc.cbbbbc.cc..', '..iii.cccc..cc..', '..iwi.clcc......', '..iiilccccc.....', '....cclccccc....', BLANK, BLANK],
            dict(c=COCOA[6], l=SHINE[1], d=HOLLOW[0], b=COCOA[3], i=IRON[1], w='#8b999c'))),
        spawns=(110, 1, 1), fear=9),
}
ITEMS = {'snow_truffle': dict(name='Snow Truffle', picture=truffle_picture, desc='Found by somebody with a better nose')}
WORDS = {'item.frostbound.unlit_lantern': 'Unlit Lantern', 'item.frostbound.unlit_lantern.lore': 'It was to burn for one night, in his hand', 'entity.frostbound.chocolate_cast': 'Chocolate Cast'}
SEEN = [dict(id='well_set', title='Well Set', text='Watch a Truffle Pig wait for its bath to wear off', icon='chocolate_bucket'),
        dict(id='finders_keepers', title='Finders, Keepers', text='Take a truffle from under the nose of a pig that cannot do anything about it', icon='snow_truffle')]
TESTS = {'wild_chocolate_pig': 900, 'wild_chocolate_pig_no_river': 400, 'wild_chocolate_pig_robbed': 800, 'wild_chocolate_unset_casts': 600, 'wild_chocolate_unset_misses': 400,
         'wild_chocolate_unset_snowball': 400, 'wild_chocolate_unset_fire': 400, 'wild_chocolate_unset_seeps': 400, 'wild_chocolate_unset_powder_snow': 400, 'wild_chocolate_unset_pickaxe': 400, 'wild_chocolate_cast_opens': 400,
         'wild_chocolate_unset_dies': 400,
         'wild_chocolate_pig_dug_away': 500, 'wild_chocolate_pig_drained': 600, 'wild_chocolate_unset_softens': 600}


def make():
    for rig in THINGS.values():
        rig().bake().export(ASSETS)
    write(f'{DATA}/frostbound/recipe/truffle_shard_from_snow_truffle.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': ['frostbound:snow_truffle', 'minecraft:cocoa_beans'],
                                                                           'result': {'id': 'frostbound:truffle_shard', 'count': 2}})
