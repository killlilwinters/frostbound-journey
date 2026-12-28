"""bellflower_ice_meadow: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py.

Two who live where the feast was to be: a bee that weighs more than the flower it wants, and a guest whose name is on no list."""
import math

from wildkit import *

LAND = 'bellflower_ice_meadow'
HOLD = 'hold_on_last_frame'
Z = (0, 0, 0)
SIDES = (('r', -1), ('l', 1))


# ------------------------------------------------------------------------------------------------------ muff bee
# How far down the stalk is when it has been carrying the bee for so many ticks: MuffBee.BEND in Java is the same table. It gives way in steps, and then it gives up.
BEND = ((0, 0), (5, .1), (12, .07), (18, .24), (25, .2), (31, .42), (36, .4), (44, 1))
TIP = 150                                                                                # degrees by which the top has turned over when the stalk is all the way down


def muff_bee():
    r = Rig('muff_bee', 64, seed=811, visible=(2, 2))
    fur = ramp('#8a5a38', '#a8724a', '#c08c60', '#d6a97d', n=7)
    band = ramp('#4d3022', '#63402d', '#7a5139', n=5)
    trim = ramp('#b9a890', '#d5c7af', '#e8ddc9', '#f3ebdb', n=6)
    skin = ramp('#4a3227', '#5d4234', '#725341', n=5)
    lining = ramp('#6d4450', '#835360', '#97666f', n=4)
    dark = ramp('#241a1a', '#33262a', n=3)
    root = r.bone('root')
    body = root.bone('body', (0, 6, 0))

    def tube(f):
        """Long fur, combed toward the back, with two dark bands in it: that much of it is bee."""
        f.material(fur, grain=.8, fall=1.5, streak=.4)
        for side in (f.left, f.right, f.top, f.bottom):
            along = side is f.top or side is f.bottom
            n, m = (side.shape[0], side.shape[1]) if along else (side.shape[1], side.shape[0])
            for i in range(n):
                for j in range(m):
                    front = n - 1 - i if along or side is f.right else i                 # how far from the front
                    if (front + (1 if f.rng.random() < .3 else 0)) % 5 in (2, 3) and 1 <= front <= n - 1:
                        at = (i, j) if along else (j, i)
                        side[at] = C(mix(side[at], f.pick(band), .82))
    body.cube((-4.5, 2.2, -5), (9, 8, 10), tube)

    def cuff(f, open_=True):
        """The trimming at both ends. It is so thick that the fur stands up in tufts."""
        f.material(trim, grain=.9, fall=1.5)
        for side in f.sides():
            for x in range(side.shape[1]):
                if f.rng.random() < .4:
                    side[-1, x] = f.pick(trim[:2])
        for side in (f.front, f.back) if open_ else ():                                   # what one sees of the lining is a dark hole with a colored rim
            h, w = side.shape[:2]
            for y in range(2, h - 2):
                for x in range(2, w - 2):
                    rim = min(y - 2, x - 2, h - 3 - y, w - 3 - x) == 0
                    side[y, x] = f.pick(lining) if rim else f.pick(dark)
    for end, z in (('f', -7), ('b', 4)):                                                  # two boxes across each other: a roll, not a board
        ring = body.bone(f'cuff_{end}', (0, 6, z + 2))
        ring.cube((-4.5, 1.2, z), (9, 10, 3), cuff, inflate=.02)
        ring.cube((-5.5, 2.2, z), (11, 8, 3), lambda f: cuff(f, False), inflate=-.06)
    body.bone('tail', (0, 6, 7)).cube((-2, 4.2, 6), (4, 4, 3), lambda f: f.material(band, grain=.6, fall=.8).rows(0, 1, fur[:3]))

    head = body.bone('head', (0, 6, -6.4))

    def face(f):
        f.material(skin, grain=.6, fall=.5)
        for y in (2, 3):                                                                  # two large dark eyes at the corners, with one pale hair over each
            f.front[y, 0] = f.front[y, -1] = C('#100c0c')
            f.right[y, -1] = f.left[y, 0] = C('#100c0c')
        f.front[2, 0] = f.front[2, -1] = C('#2b2128')
        f.front[1, :] = [f.pick(skin[2:]) for _ in range(f.w)]
        for x in (2, 3):                                                                  # a lighter muzzle
            f.front[3, x] = f.front[4, x] = f.pick(fur[1:4])
        f.top[-2:] = [[f.pick(fur[1:4]) for _ in range(f.w)] for _ in range(2)]
    head.cube((-3, 3.4, -9.4), (6, 5, 4), face)
    head.cube((-2, 8.2, -8.6), (4, 1, 3), lambda f: f.material(trim[1:5], grain=.7), inflate=-.1)     # a tuft
    for side, sx in SIDES:
        feeler = head.bone(f'feeler_{side}', (sx * 1.6, 8, -8.8), (-20, 0, sx * 16))
        feeler.cube((sx * 1.6 - .5, 8, -9.3), (1, 4, 1), lambda f: f.material(skin[1:4], grain=.4), mirror=sx > 0, share='feeler', inflate=-.18)
        end = feeler.bone(f'knob_{side}', (sx * 1.6, 11.8, -8.8), (48, 0, 0))
        end.cube((sx * 1.6 - .5, 11.4, -9.3), (1, 3, 1), lambda f: f.material(skin[2:], grain=.4), mirror=sx > 0, share='knob', inflate=-.04)
    tongue = head.bone('tongue', (0, 4, -9.2), (18, 0, 0))
    tongue.cube((-.5, 3.4, -13), (1, 1, 4), lambda f: f.material(ramp('#6b4034', '#8a5846', n=3), grain=.4), inflate=-.16)

    def leg(f):
        f.material(skin[:4], grain=.6, fall=.4)
        f.rows(0, 1, fur[:3])
    for row, z in (('f', -3), ('m', 0), ('h', 3)):
        for side, sx in SIDES:
            one = body.bone(f'leg_{row}{side}', (sx * 3, 2.6, z))
            one.cube((sx * 3 - 1, 0, z - 1), (2, 3, 2), leg, mirror=sx > 0, share='leg', inflate=-.08)

    def wing(f):
        """So thin that the snow is seen through it, and far too small."""
        ice = ramp('#a9bcc4', '#c6d5da', '#dfe9eb', n=5)
        for a in (f.top, f.bottom):
            h, w = a.shape[:2]
            for y in range(h):
                for x in range(w):
                    a[y, x] = (*C(f.pick(ice))[:3], 165)
                    if x == w // 2 or (x + y) % 5 == 0:
                        a[y, x] = (*C(ice[0])[:3], 205)                                   # veins
            a[0, 0] = a[0, w - 1] = a[h - 1, 0] = a[h - 1, w - 1] = 0
    for side, sx in SIDES:
        big = body.bone(f'wing_{side}', (sx * 2, 10.3, -2), (0, sx * 20, -sx * 24))
        big.cube((2 if sx > 0 else -8, 10.4, -3), (6, 0, 8), wing, share=f'wing_{side}')

    def dust(f):
        """What it has got on its nose from the flower: thick on the muzzle, and thinner and thinner toward the cheeks. One sees the face through it."""
        pale = ramp('#d3e4dc', '#e4efe7', '#eef6ee', n=4)
        for side in f.all():
            side[:] = 0
        for y in range(f.h):
            for x in range(f.w):
                far = math.hypot((x - 2.5) / 2.6, (y - 3.4) / 2.0)
                if far < 1.25:
                    f.front[y, x] = (*C(f.pick(pale))[:3], int(max(60, 225 - 130 * far)))
        for side, near in ((f.right, -1), (f.left, 0)):
            for y in (3, 4):
                side[y, near] = (*C(f.pick(pale))[:3], 80)
        f.bottom[:1] = [[(*C(f.pick(pale))[:3], 150) for _ in range(f.w)]]
    head.bone('dust', (0, 5.5, -8)).cube((-3, 3.4, -9.4), (6, 5, 3), dust, inflate=.1)

    # -------------------------------------------------------------------------------------------------- how it moves
    none, full = Z, (1, 1, 1)
    legs = [f'leg_{row}{side}' for row in 'fmh' for side in 'rl']

    def hidden(a, long, *but):
        for bone in ('tongue', 'dust'):
            if bone not in but:
                a.scale(bone, (0, none), (long, none))

    def buzz(a, frm, to, wide=62, per=.1):
        """Beats of both wings from one second to another. In between they lie on its back."""
        n = int(round((to - frm) / per * 2))
        for side, sx in SIDES:
            keys = [(0, Z), (frm, Z)] if frm > 0 else []
            keys += [(frm + per / 2 * k, (0, 0, -sx * (wide if k % 2 else -14))) for k in range(1 if frm > 0 else 0, n + 1)]
            if frm == 0 and to == a.length:                                             # it stops beating while it comes down, and the next clip goes on from there
                keys = [(t, (0, 0, v[2] * min(1, (to - t) / .15))) for t, v in keys]
            if to < a.length - .05:
                keys += [(to + .08, Z), (a.length, Z)]
            a.rot(f'wing_{side}', *keys)
        a.dense = True
        return a

    a = r.anim('misc.idle', 3.0, True)                                                    # it breathes like somebody who has come up four flights of stairs
    a.wave('body', (.035, .05, .02), base=(1, 1, 1), cycles=2, channel='scale').wave('head', (3, 0, 0), cycles=2, phase=.2).wave('tail', (6, 0, 0), cycles=2, phase=.4)
    for side, sx in SIDES:
        a.rot(f'feeler_{side}', (0, Z), (.9 + .1 * sx, Z), (1.05 + .1 * sx, (18, 0, 0)), (1.25 + .1 * sx, Z), (2.2, Z), (2.35, (-10, 0, sx * 8)), (2.6, Z), (3, Z))
        a.rot(f'wing_{side}', (0, Z), (1.6, Z), (1.65, (0, 0, -sx * 30)), (1.7, Z), (1.75, (0, 0, -sx * 24)), (1.8, Z), (3, Z))
    hidden(a, 3)

    a = r.anim('misc.heave', 1.8, HOLD)                                                   # up. No. Up. No. It squats, and thinks of something light
    a.pos('root', (0, Z), (.2, Z), (.38, (0, 3, 0)), (.55, Z), (.75, Z), (.98, (0, 5.5, 0)), (1.2, Z), (1.45, (0, 0, 0)), (1.8, (0, 1, 0)))
    a.scale('body', (0, full), (.15, (1.06, .9, 1.04)), (.35, (.97, 1.05, 1)), (.58, (1.1, .84, 1.06)), (.72, (1.03, .95, 1)), (.95, (.96, 1.06, 1)), (1.24, (1.14, .78, 1.08)), (1.42, (1.1, .84, 1.06)), (1.62, (1.08, .86, 1.05)), (1.8, (.96, 1.05, 1)))
    a.rot('body', (0, Z), (.38, (-8, 0, 0)), (.55, (5, 0, 0)), (.75, Z), (.98, (-6, 0, 9)), (1.2, (4, 0, -5)), (1.4, Z), (1.8, (-6, 0, 0)))
    a.rot('head', (0, (-14, 0, 0)), (.3, (-20, 0, 0)), (.6, (14, 0, 0)), (.8, (-18, 0, 0)), (1.24, (20, 0, 0)), (1.5, (24, 0, 0)), (1.8, (-10, 0, 0)))
    for k, one in enumerate(legs):
        a.rot(one, (0, Z), (.38, (24 if k % 2 else -20, 0, 0)), (.55, Z), (.75, Z), (.98, (-28 if k % 2 else 26, 0, 0)), (1.2, Z), (1.8, Z))
    for side, sx in SIDES:
        down = [(.1 + .05 * k, (0, 0, -sx * (58 if k % 2 else -12))) for k in range(8)] + [(.6, Z), (.66, Z)] + [(.7 + .05 * k, (0, 0, -sx * (66 if k % 2 else -14))) for k in range(9)] + [(1.24, (0, 0, -sx * 20)), (1.4, Z)]
        a.rot(f'wing_{side}', (0, Z), *down, *[(1.5 + .05 * k, (0, 0, -sx * (66 if k % 2 else -14))) for k in range(7)])
    hidden(a, 1.8)

    a = r.anim('misc.rise', 1.4, HOLD)                                                    # and there it goes, stern first
    a.rot('body', (0, (-6, 0, 0)), (.3, (-26, 0, 6)), (.6, (-18, 0, -8)), (.9, (-4, 0, 5)), (1.2, (8, 0, 0)), (1.4, Z))
    a.scale('body', (0, (.96, 1.05, 1)), (.4, (.98, 1.03, 1)), (1.25, full), (1.34, (1.12, .82, 1.06)), (1.4, (1.06, .92, 1.02)))
    a.rot('head', (0, (-10, 0, 0)), (.4, (8, 0, 0)), (.9, (26, 0, 0)), (1.4, (10, 0, 0)))
    for k, one in enumerate(legs):
        a.rot(one, (0, Z), (.3, (30, 0, 0)), (.55, (6, 0, 0)), (.85, (34 if k % 2 else 14, 0, 0)), (1.15, (-10, 0, 0)), (1.4, Z))
    buzz(a, 0, 1.4, 68)
    hidden(a, 1.4)

    a = r.anim('misc.perch', 1.7, HOLD)                                                   # it sits. It treads the place as a cat does, and lets out its breath
    a.scale('body', (0, (1.06, .92, 1.02)), (.12, (.98, 1.03, 1)), (.3, full), (1.1, full), (1.3, (.97, 1.05, .99)), (1.62, (1.08, .9, 1.04)), (1.7, (1.07, .91, 1.03)))
    a.rot('body', (0, Z), (.35, (0, 8, 4)), (.6, (0, -8, -4)), (.85, (0, 5, 3)), (1.05, Z), (1.7, Z))
    for k, one in enumerate(legs):
        a.rot(one, (0, Z), (.3 + .07 * (k % 2), (-22, 0, 0)), (.45 + .07 * (k % 2), Z), (.6 + .07 * (k % 2), (-20, 0, 0)), (.75 + .07 * (k % 2), Z), (1.7, Z))
    a.rot('head', (0, (10, 0, 0)), (.4, (30, 14, 0)), (.8, (30, -14, 0)), (1.1, (0, 0, 0)), (1.3, (-12, 0, 0)), (1.62, (8, 0, 0)), (1.7, (8, 0, 0)))
    for side, sx in SIDES:
        a.rot(f'wing_{side}', (0, Z), (.12, (0, 0, -sx * 14)), (.3, Z), (1.2, Z), (1.3, (0, 0, -sx * 12)), (1.7, Z))
        a.rot(f'feeler_{side}', (0, Z), (.5, (14, 0, 0)), (.9, (-6, 0, 0)), (1.3, (-16, 0, 0)), (1.7, (10, 0, 0)))
    hidden(a, 1.7)

    def turned(share):
        """How far its body goes along with the stalk."""
        return share * TIP * .55
    a = r.anim('misc.sink', 2.2, HOLD)                                                    # something creaks. It looks left, it looks right. Only then does it look down
    keys = [(t / 20, (turned(b), 0, 0)) for t, b in BEND]
    a.rot('root', *keys)
    a.rot('body', (0, Z), (.25, (0, 0, 4)), (.6, (0, 0, -4)), (.95, (-6, 0, 5)), (1.3, (-8, 0, -5)), (1.6, (-16, 0, 6)), (1.85, (-20, 0, -4)), (2.2, (-6, 0, 0)))
    a.scale('body', (0, (1.07, .91, 1.03)), (.5, full), (2.2, full))
    a.rot('head', (0, (8, 0, 0)), (.28, (0, 0, 0)), (.45, (-2, 38, 0)), (.7, (-2, 38, 0)), (.85, (-4, -40, 0)), (1.12, (-4, -40, 0)), (1.3, (-10, 0, 0)), (1.5, (-10, 0, 0)), (1.62, (38, 0, 0)), (1.8, (38, 0, 0)), (1.95, (-34, 0, 0)), (2.2, (-30, 0, 0)))
    for k, one in enumerate(legs):
        fore = one[4] == 'f'
        a.rot(one, (0, Z), (.9, Z), (1.3, (-14 if fore else 12, 0, 0)), (1.8, (-34 if fore else 30, 0, 0)), (2.2, (-46 if fore else 44, 0, 0)))
    for side, sx in SIDES:
        a.rot(f'feeler_{side}', (0, (10, 0, 0)), (.25, (-26, 0, 0)), (1.5, (-26, 0, 0)), (1.65, (24, 0, 0)), (1.9, (-60, 0, 0)), (2.2, (-70, 0, 0)))
        a.rot(f'wing_{side}', (0, Z), (1.65, Z), *[(1.7 + .05 * k, (0, 0, -sx * (72 if k % 2 else -14))) for k in range(10)], (2.2, (0, 0, -sx * 58)))   # too late
    hidden(a, 2.2)

    HULL = [(sx * x, y) for sx in (-1, 1) for x, y in ((5.5, 2.2), (5.5, 10.2), (4.5, 1.2), (4.5, 11.2))]            # what it is from the front: a roll of fur

    def lies(turn, legs=0.0):
        """How its root has to be moved when it has turned so far about its own length, so that it touches the ground and stays over one spot. legs is how much of them carries it."""
        c, s = math.cos(math.radians(turn)), math.sin(math.radians(turn))
        low = min(x * s + y * c for x, y in HULL + ([(3, 0), (-3, 0)] if legs else []))
        return (6.2 * s, -low, 0)

    a = r.anim('misc.roll', .7, HOLD)                                                     # over the bow: it hangs there for a moment, goes, and lands on its back
    a.rot('root', (0, (turned(1), 0, 0)), (.12, (88, 0, 0)), (.34, (142, 0, 0)), (.52, (190, 0, 0)), (.61, (174, 0, 0)), (.7, (180, 0, 0)))
    a.pos('root', (0, Z), (.12, (0, .6, 0)), (.34, (0, 8, 0)), (.52, (0, 11.2, 0)), (.61, (0, 12.4, 0)), (.7, (0, 11.2, 0)))
    a.scale('body', (0, full), (.5, full), (.55, (1.16, .8, 1.08)), (.64, (.97, 1.04, 1)), (.7, full))
    for k, one in enumerate(legs):
        fore = one[4] == 'f'
        a.rot(one, (0, (-46 if fore else 44, 0, 0)), (.14, (-58 if fore else 50, 0, 0)), (.36, (34 if k % 2 else -34, 0, 0)), (.54, (-40, 0, 0)), (.7, (20 if k % 2 else -10, 0, 0)))
    for side, sx in SIDES:
        a.rot(f'wing_{side}', (0, (0, 0, -sx * 58)), (.3, (0, 0, -sx * 40)), (.54, (0, 0, sx * 22)), (.7, (0, 0, sx * 10))).rot(f'feeler_{side}', (0, (-70, 0, 0)), (.2, (-50, 0, 0)), (.54, (96, 0, sx * 14)), (.7, (88, 0, sx * 14)))
    a.rot('head', (0, (-30, 0, 0)), (.34, (24, 0, 0)), (.54, (34, 0, 0)), (.7, (10, 0, 0)))
    a.scale('tongue', (0, none), (.7, none)).scale('dust', (0, none), (.1, none), (.35, full), (.7, full))             # that is where its nose has been

    a = r.anim('misc.lie', 2.6, HOLD)                                                     # on its back. Six legs, and not one of them has anything to say. Rock, and rock, and round
    rocks = ((0, 0), (.55, 0), (.8, 20), (1.05, -24), (1.3, 34), (1.58, -46), (1.84, 40), (1.98, 82), (2.08, 116), (2.2, 184), (2.3, 172), (2.42, 180), (2.6, 180))

    def rocked(t):
        return riglib._sample([(u, (v, 0, 0)) for u, v in rocks], t)[0]
    a.rot('root', *[(k * .02, (180, 0, rocked(k * .02))) for k in range(131)]).pos('root', *[(k * .02, lies(180 + rocked(k * .02), k * .02 > 2.1)) for k in range(131)])
    for k, one in enumerate(legs):                                                        # they row, and all to the same side when it wants to go over
        row = [(.1 + .11 * j, (36 * math.sin(j * 1.5 + k * 1.1), 0, 16 * math.sin(j * .9 + k))) for j in range(16)]
        a.rot(one, (0, (20 if k % 2 else -10, 0, 0)), *row, (1.98, (-20 if k % 2 else 24, 0, -20)), (2.16, (14 if k % 2 else -14, 0, 0)), (2.3, Z), (2.6, Z))
    a.rot('head', (0, (10, 0, 0)), (.25, (22, 0, 0)), (.45, (20, 26, 0)), (.7, (18, -22, 0)), (1.0, (12, 0, 0)), (1.58, (16, 0, 12)), (1.9, (20, 0, -16)), (2.2, (12, 0, 0)), (2.32, (-10, 0, 0)), (2.6, Z))
    for side, sx in SIDES:
        a.rot(f'wing_{side}', (0, (0, 0, sx * 10)), (1.84, (0, 0, sx * 10)), (2.1, (0, 0, -sx * 46)), (2.35, (0, 0, -sx * 6)), (2.6, Z))
        a.rot(f'feeler_{side}', (0, (88, 0, sx * 14)), (.6, (80, 0, sx * 20)), (1.2, (90, 0, sx * 10)), (1.84, (86, 0, sx * 14)), (2.16, (10, 0, 0)), (2.3, (-14, 0, 0)), (2.6, Z))
    a.scale('body', (0, full), (2.18, full), (2.25, (1.13, .82, 1.06)), (2.36, (.97, 1.04, 1)), (2.48, full), (2.6, full))
    a.scale('tongue', (0, none), (2.6, none)).scale('dust', (0, full), (2.6, full))
    a.dense = True
    for channels in a.tracks.values():                                                    # the others in between are eased all the same
        for channel, keys in channels.items():
            if len(keys) < 60 and len({v for t, v in keys}) > 1:
                channels[channel] = [(round(k * .05, 4), riglib._sample(keys, k * .05)) for k in range(53)]

    ROUND = (180, 0, 180)                                                                 # it has come up the wrong way round, with its nose to the flower
    a = r.anim('misc.stare', 2.3, HOLD)                                                   # it shakes itself, looks up to where it has been, and then sees what hangs before its nose
    a.rot('root', (0, ROUND), (2.3, ROUND))
    shake = [(.05 + .06 * k, (0, 0, (13 if k % 2 else -13) * (1 - k / 11))) for k in range(11)]
    a.rot('body', (0, Z), *shake, (.75, Z), (.95, (-16, 0, 0)), (1.35, (-16, 0, 0)), (1.6, Z), (2.3, Z))
    a.rot('head', (0, Z), *[(t, (0, 0, -z)) for t, (x, y, z) in shake], (.75, Z), (.95, (-24, 0, 0)), (1.35, (-24, 0, 0)), (1.65, (12, 0, 0)), (2.3, (12, 0, 0)))
    for side, sx in SIDES:
        a.rot(f'feeler_{side}', (0, Z), (.4, (0, 0, sx * 14)), (.75, Z), (1.65, Z), (1.8, (34, 0, 0)), (1.95, (22, 0, 0)), (2.3, (30, 0, 0)))    # they get there first
    a.scale('tongue', (0, none), (2.3, none)).scale('dust', (0, full), (2.3, full))

    a = r.anim('misc.sip', 3.0, HOLD)                                                     # so that was all there was to it. It does not say thank you
    a.rot('root', (0, ROUND), (2.4, ROUND), (2.401, (0, 180, 0)), (2.52, (0, 160, 0)), (2.7, (0, 60, 0)), (2.9, (0, -8, 0)), (3.0, Z))
    a.pos('root', (0, Z), (2.45, Z), (2.6, (0, 2, 0)), (2.75, (0, .5, 0)), (2.88, (0, 1.4, 0)), (3.0, Z))
    a.scale('tongue', (0, none), (.1, none), (.3, (1, 1, 1.05)), (2.05, (1, 1, 1.05)), (2.2, none), (3.0, none)).scale('dust', (0, full), (2.5, full), (2.8, none), (3.0, none))
    a.rot('body', (0, Z), (.3, (4, 0, 0)), (2.1, (4, 0, 0)), (2.3, (-8, 0, 0)), (2.5, Z), (2.56, (0, 0, 9)), (2.63, (0, 0, -9)), (2.7, (0, 0, 7)), (2.77, (0, 0, -5)), (2.85, Z), (3.0, Z))
    a.rot('head', (0, (12, 0, 0)), *[(.35 + .15 * k, (9 if k % 2 else 15, 0, 0)) for k in range(12)], (2.2, (-14, 0, 0)), (2.6, Z), (3.0, Z))
    a.rot('tail', (0, Z), *[(.35 + .15 * k, (16 if k % 2 else -8, 0, 0)) for k in range(12)], (2.3, Z), (3.0, Z))
    a.scale('body', (0, full), *[(.35 + .15 * k, ((1.02 + .006 * k,) * 2 + (1.01,)) if k % 2 else (1 + .006 * k,) * 3) for k in range(12)], (2.2, (1.1, 1.08, 1.03)), (2.6, full), (3.0, full))
    for side, sx in SIDES:
        a.rot(f'wing_{side}', (0, Z), *[(.4 + .3 * j + e, (0, 0, -sx * v)) for j in range(5) for e, v in ((0, 0), (.05, 26), (.1, 0))], (3.0, Z)).rot(f'feeler_{side}', (0, (30, 0, 0)), (2.1, (26, 0, 0)), (2.35, (-14, 0, 0)), (2.6, Z), (3.0, Z))
    return r


def bent_frostbell():
    """The flower for those who look at the scene without the game (Moblab). In the game FrostbellStalk bends the very picture of the block, whichever flower it is."""
    r = Rig('bent_frostbell', 64, seed=5)
    picture = np.asarray(Image.open(f'{ASSETS}/textures/block/frostbell.png').convert('RGBA'))
    bone, n = r.bone('root'), 8
    for k in range(n):
        bone = bone.bone(f's{k}', (0, 2 * k, 0))
        for turn in (45, -45):
            def paint(f, k=k):
                f.front[:] = picture[14 - 2 * k:16 - 2 * k]
            bone.cube((-8, 2 * k, 0), (16, 2, 0), paint, share=f'k{k}{turn}', rot=(0, turn, 0), pivot=(0, 2 * k, 0))
    def bent(a, keys):
        for k in range(n):
            a.rot(f's{k}', *[(t, (b * TIP * 16 / 13 / n * (.5 if k == 0 else 1), 0, 0)) for t, b in keys])        # chords of the same arc: the stalk ends 13 pixels up it, and there it has turned over by TIP
    bent(r.anim('misc.idle', 1, True), [(0, 0), (1, 0)])
    bent(r.anim('misc.sink', 2.2, HOLD), [(t / 20, b) for t, b in BEND])
    a = r.anim('misc.snap', 2.5, HOLD)
    bent(a, [(k * .05, math.exp(-k / 9) * math.cos(k * .75)) for k in range(51)])
    a.dense = True
    return r


# ------------------------------------------------------------------------------------------------------ the last dance
TURN = 1.5                                                                               # three beats, one turn: LastDance.TURN


def last_dance():
    r = Rig('last_dance', 128, seed=1893, visible=(3, 4))
    cloth = ramp('#2d2b35', '#3b3844', '#4b4754', '#605b67', n=7)
    vest = ramp('#4a4837', '#5f5c46', '#747057', n=5)
    linen = ramp('#7f8b90', '#a2adb0', '#c3cccd', n=5)
    ice = ramp('#51707f', '#7596a4', '#9cbac4', '#c5d9de', n=6)
    rime = ramp('#aebfc5', '#cbd8db', '#e4ecec', n=4)
    hollow = ramp('#0d1217', '#19222a', n=3)
    root = r.bone('root')

    def coat(f, thick=2):
        """Good cloth, brushed for the evening, and stiff with rime where the snow has lain on it."""
        f.material(cloth, grain=.7, fall=1.3, streak=.35)
        f.frost(rime, .3, depth=thick)
        for a in f.sides():
            for y in range(a.shape[0]):
                for x in range(a.shape[1]):
                    if f.rng.random() < .05:
                        a[y, x] = C(mix(a[y, x], rime[1], .4))

    def clear(f):
        f.material(ice, grain=.6, fall=1.2, streak=.2)
        f.alpha(225)

    def drip(f):
        f.material(ice[2:], grain=.4, fall=-.6)
        f.alpha(215)

    def hang(bone, x, y, z, long):
        """Two boxes make a point that hangs down from y."""
        half = long // 2
        bone.cube((x - .5, y - (long - half), z - .5), (1, long - half, 1), drip, share=f'drip_{long - half}', inflate=-.02)
        bone.cube((x - .5, y - long, z - .5), (1, half, 1), drip, share=f'tip_{half}', inflate=-.22)

    for side, sx in SIDES:
        leg = root.bone(f'leg_{side}', (sx * 1.9, 13, 0))
        leg.cube((sx * 1.9 - 1.5, 2, -1.5), (3, 11, 3), lambda f: f.material(cloth[:5], grain=.6, fall=1.1, streak=.4), mirror=sx > 0, share='leg')

        def shoe(f):
            f.material(cloth[:3], grain=.4, fall=.6)
            f.top[:3] = [[f.pick(ice[1:3]) for _ in range(f.w)] for _ in range(3)]
        leg.cube((sx * 1.9 - 1.5, 0, -3.5), (3, 2, 5), shoe, mirror=sx > 0, share='shoe', inflate=.08)
    body = root.bone('body', (0, 13, 0))

    def chest(f):
        coat(f)
        h = f.h
        for y in range(h):                                                                # shirt, waistcoat, and the lapels over both
            open_ = max(1, 3 - y // 3)
            for x in range(4 - open_, 4 + open_):
                f.front[y, x] = f.pick(linen[1:4]) if y < 5 and abs(x - 3.5) < 2.5 - y * .4 else f.pick(vest)
            for x in (3 - open_, 4 + open_):
                if 0 <= x < f.w:
                    f.front[y, x] = f.pick(cloth[4:])
        f.front[6, 3] = f.front[8, 3] = C('#a19b80')                                      # two buttons
    body.cube((-4, 13, -2.5), (8, 12, 5), chest)
    body.cube((-1, 23.2, -3), (2, 1, 1), lambda f: f.material(linen[2:], grain=.4), inflate=.06)           # the bow tie
    body.cube((1.6, 20.6, -3.1), (2, 2, 1), lambda f: f.material(ramp('#56737a', '#86a5a8', n=4), grain=.8).stamp('front', 0, 1, ['g.'], {'g': '#4c5f50'}), inflate=-.1)    # a frostbell, picked on the way
    body.cube((-4.5, 23.6, -3), (9, 2, 6), lambda f: coat(f, 1))                                          # shoulders, with snow on them that nobody has brushed off
    collar = body.bone('collar', (0, 25, 0))

    def stiff(f):
        f.material(linen, grain=.4, fall=.7)
        f.top[:] = f.bottom[:] = 0
        f.front[:, 2:-2] = 0
        f.front[0, 1] = f.front[0, -2] = 0
    collar.cube((-3, 25, -2.6), (6, 3, 5), stiff, inflate=.12)

    for side, sx in SIDES:                                                                # the tails of the coat, down to the calves, frayed, with ice at the hem
        tail = body.bone(f'tail_{side}', (sx * 2, 15, 1.6), (4, 0, sx * 2))

        def hem(f):
            coat(f, 1)
            f.tatter(3, faces=('front', 'back', 'left', 'right'))
            f.bottom[:] = 0
        tail.cube((-4.2 if sx < 0 else .2, 3, 1.2 if sx < 0 else 1.28), (4, 12, 2), hem, inflate=.1)
        hang(tail, sx * 3.2, 5.6, 2.2, 5)
        hang(tail, sx * 1.1, 6, 2.3, 4)
    body.cube((-4, 11, -2.5), (8, 3, 5), lambda f: f.material(cloth, grain=.7, fall=1.3, streak=.35), inflate=.1)

    def sleeve(f):
        coat(f, 2)

    def cuff(f):
        f.material(cloth[1:6], grain=.7, fall=1, streak=.3)
        f.rows(f.h - 1, f.h, linen[2:])

    def glove(f):
        f.material(linen[1:], grain=.5, fall=.8)
        f.front[-1, 1] = f.back[-1, 1] = C(linen[0])
    for side, sx in SIDES:
        arm = body.bone(f'arm_{side}', (sx * 5.4, 23.6, 0))
        arm.cube((sx * 5.6 - 1.5, 18, -1.5), (3, 7, 3), sleeve, mirror=sx > 0, share='upper', inflate=.06)
        fore = arm.bone(f'fore_{side}', (sx * 5.6, 18.4, 0))
        fore.cube((sx * 5.6 - 1.5, 13, -1.5), (3, 6, 3), cuff, mirror=sx > 0, share='fore', inflate=-.1)
        hand = fore.bone(f'hand_{side}', (sx * 5.6, 13, 0))
        hand.cube((sx * 5.6 - 1, 9.8, -1.5), (2, 3, 3), glove, mirror=sx > 0, share='hand', inflate=.04)
        for k, z in enumerate((-1.1, 0, 1.1)):                                            # three fingers of ice have come through the gloves
            hand.cube((sx * 5.6 - .5, 7.6 + .4 * (k % 2), z - .5), (1, 3, 1), lambda f: f.material(ice[2:], grain=.4, fall=-.5), share='finger', inflate=-.12)
        hang(arm, sx * 5.8, 18.6, 1.4, 4)

    head = body.bone('head', (0, 26, 0))

    def face(f):
        """Clear ice, a little too narrow. Where the eyes would be it has not frozen through."""
        f.material(ice[1:], grain=.6, fall=1.1, streak=.3)
        for x in (1, 4):
            f.front[3, x], f.front[4, x] = C(hollow[1]), C(hollow[0])
            f.front[2, x] = C(ice[1])
        for y in (5, 6):
            f.front[y, 0] = f.front[y, -1] = f.pick(ice[:2])
        f.alpha(238)
    head.cube((-3, 26, -3), (6, 8, 6), face)
    hat = head.bone('hat', (0, 33, 0), (-5, 0, 4))

    def silk(f):
        f.material(cloth[1:6], grain=.6, fall=1.1, streak=.5)
        f.frost(rime, .5, depth=2)

    def band(f):
        silk(f)
        f.rows(f.h - 2, f.h, vest[:4])
    hat.cube((-5, 33, -5), (10, 1, 10), lambda f: silk(f) or f.speckle(rime, .45, faces=['top']))
    hat.cube((-3.5, 34, -3.5), (7, 8, 7), band)
    for x, z, long in ((-3.9, -4.4, 3), (-2.3, -4.5, 5), (-.6, -4.4, 4), (1.1, -4.5, 6), (2.7, -4.4, 3), (4.3, -3.6, 5), (4.4, 0, 3), (-4.4, -2, 6), (-4.4, 2.4, 4), (2, 4.4, 5), (-2, 4.4, 3)):
        hang(hat, x, 33.3, z, long)                                                       # and from the brim hangs what one sees instead of a face

    # -------------------------------------------------------------------------------------------------- how it moves
    # One hand out, at the height of somebody's hand. The other one behind its back, as is proper.
    OUT = {'arm_r': (-74, -14, 0), 'fore_r': (-10, -0, 0), 'hand_r': (8, 0, 0), 'arm_l': (34, 0, -6), 'fore_l': (-30, 0, 62), 'hand_l': (0, 0, 24)}
    DOWN = {'arm_r': (4, -0, 3), 'fore_r': (-8, -0, 0), 'hand_r': Z, 'arm_l': OUT['arm_l'], 'fore_l': OUT['fore_l'], 'hand_l': OUT['hand_l']}

    def hold(a, pose, *but):
        for bone, turn in pose.items():
            if bone not in but:
                a.rot(bone, (0, turn), (a.length, turn))

    def steps(a, bars, wide=1.0, path=None):
        """ONE, two, three: a long step and down, then two short ones, up on the toes. The coat rises, the shoes stay on the snow."""
        rise, legs = [], {'leg_r': [], 'leg_l': []}
        for bar in range(bars):
            t = bar * TURN
            rise += [(t, (0, -.2, 0)), (t + .3, (0, -.4, 0)), (t + .7, (0, .9 * wide, 0)), (t + 1.15, (0, 1.3 * wide, 0))]
            first, second = ('leg_r', 'leg_l') if bar % 2 == 0 else ('leg_l', 'leg_r')
            legs[first] += [(t, (-4 * wide, 0, 0)), (t + .22, (-28 * wide, 0, 0)), (t + .5, (6 * wide, 0, 0)), (t + .8, (10 * wide, 0, 0)), (t + 1.05, (-12 * wide, 0, 0)), (t + 1.3, (0, 0, 0))]
            legs[second] += [(t, (0, 0, 0)), (t + .22, (22 * wide, 0, 0)), (t + .55, (8 * wide, 0, 0)), (t + .75, (-16 * wide, 0, 0)), (t + 1.0, (4 * wide, 0, 0)), (t + 1.3, (-2 * wide, 0, 0))]
        a.pos('body', *rise, (a.length, rise[0][1]))
        for leg, keys in legs.items():
            keys = keys + [(a.length, keys[0][1])]
            a.rot(leg, *[(a.length * k / 60, riglib._sample(keys, a.length * k / 60)) for k in range(61)])
        ground = []
        for k in range(61):                                                               # and as low as the lower shoe wants it
            t, low = a.length * k / 60, 99
            for leg in legs:
                lean = math.radians(a.tracks[leg]['rotation'][k][1][0])
                low = min(low, *[13 - 13 * math.cos(lean) - z * math.sin(lean) for z in (-3.5, 1.5)])
            x, z = path(t) if path else (0, 0)
            ground.append((t, (x, -low, z)))
        a.pos('root', *ground)

    a = r.anim('misc.idle', 4.0, True)                                                    # it stands there with its hand out, and nobody takes it
    hold(a, OUT, 'arm_r')
    a.wave('body', (.8, 0, .8)).wave('head', (1.2, 0, 1), phase=.2).wave('arm_r', (1.6, 0, 0), base=OUT['arm_r'], phase=.3).wave('tail_r', (1.6, 0, 0), phase=.4).wave('tail_l', (1.6, 0, 0), phase=.5)
    a = r.anim('misc.alone', 2 * TURN, True)                                              # the last waltz, with nobody: half a turn with the long step, hardly any with the short ones, and round a small circle
    hold(a, OUT)

    def round_(t):
        bar, t = divmod(t / TURN, 1)
        return 180 * (bar + .62 * (.5 - .5 * math.cos(math.pi * min(1, t / .36))) + .38 * (t - math.sin(4 * math.pi * t) / (4 * math.pi)))

    def circle(t):
        u = math.radians(round_(t))
        return 5 * (math.cos(u) - 1), -5 * math.sin(u)
    steps(a, 2, .9, circle)
    a.rot('root', *[(TURN * k / 30, (0, round_(min(TURN * k / 30, 2 * TURN - 1e-9)) if k < 60 else 360, 0)) for k in range(61)])
    a.wave('body', (2, 0, 4)).wave('head', (0, -8, 3), phase=.05).wave('tail_r', (6, 0, 3), base=(14, 0, 5), cycles=2, phase=-.1).wave('tail_l', (6, 0, 3), base=(14, 0, -5), cycles=2, phase=.15)

    a = r.anim('attack.bow', 1.5, HOLD)                                                   # heels together. Down, further than one can. And the hand
    a.rot('body', (0, Z), (.12, (-7, 0, 0)), (.55, (52, 0, 0)), (.7, (47, 0, 0)), (1.05, (47, 0, 0)), (1.3, (-4, 0, 0)), (1.5, Z))
    a.rot('head', (0, Z), (.12, (-8, 0, 0)), (.55, (16, 0, 0)), (.72, (18, 0, 0)), (1.0, (-46, 0, 0)), (1.12, (-48, 0, 0)), (1.42, Z), (1.5, Z))     # it looks up before it comes up
    hold(a, OUT, 'arm_r', 'fore_r')
    a.rot('arm_r', (0, OUT['arm_r']), (.2, (-40, -0, 50)), (.55, (-96, -20, 0)), (1.05, (-100, -14, 0)), (1.3, (-84, -10, 0)), (1.5, (-88, -8, 0))).rot('fore_r', (0, OUT['fore_r']), (.2, (-60, 0, 0)), (.55, (-4, 0, 0)), (1.5, Z))
    for side, sx in SIDES:
        a.rot(f'tail_{side}', (0, (12, 0, 0)), (.55, (-40, 0, 0)), (.75, (-50, 0, 0)), (1.05, (-46, 0, 0)), (1.35, (8, 0, 0)), (1.5, Z))
    a = r.anim('attack.reach', .8, HOLD)                                                  # its feet do not move
    a.rot('body', (0, Z), (.14, (17, 0, 0)), (.8, (15, 0, 0))).rot('head', (0, Z), (.14, (-14, 0, 0)), (.8, (-12, 0, 0)))
    hold(a, OUT, 'arm_r', 'fore_r', 'hand_r')
    a.rot('arm_r', (0, (-88, -8, 0)), (.14, (-104, -12, 0)), (.8, (-104, -12, 0))).rot('fore_r', (0, Z), (.8, Z)).rot('hand_r', (0, (8, 0, 0)), (.14, (30, 0, 0)), (.8, (30, 0, 0)))
    for side, sx in SIDES:
        a.rot(f'tail_{side}', (0, Z), (.2, (48, 0, sx * 6)), (.5, (40, 0, sx * 4)), (.8, (46, 0, sx * 6))).rot(f'leg_{side}', (0, Z), (.14, (12 if sx > 0 else -12, 0, 0)), (.8, (12 if sx > 0 else -12, 0, 0)))
    a = r.anim('attack.waltz', 2 * TURN, True)                                            # at arm's length
    GRIP = {**OUT, 'arm_r': (-82, -24, 0), 'fore_r': (-4, -6, 0), 'hand_r': (26, 0, 0)}
    hold(a, GRIP, 'arm_r')
    steps(a, 2)
    a.wave('arm_r', (2.5, 0, 0), base=GRIP['arm_r'], cycles=2, phase=.3).wave('body', (1.5, 0, 4), base=(-4, 0, 0)).wave('head', (0, 0, 4), base=(4, 0, 0), phase=.08)
    a.wave('tail_r', (6, 0, 4), base=(26, 0, 9), cycles=2).wave('tail_l', (6, 0, 4), base=(26, 0, -9), cycles=2, phase=.3)
    a = r.anim('attack.miss', 2.0, HOLD)                                                  # a hand closes on nothing. It looks at the hand. It goes one step on with nobody
    a.rot('body', (0, (15, 0, 0)), (.18, (34, 0, 0)), (.5, (20, 0, 0)), (.8, (8, 0, 0)), (1.6, (8, 0, 0)), (2.0, Z))
    hold(a, OUT, 'arm_r', 'fore_r', 'hand_r')
    a.rot('arm_r', (0, (-104, -12, 0)), (.12, (-96, -0, 0)), (.3, (-84, -34, 0)), (.75, (-66, -26, 0)), (1.6, (-66, -26, 0)), (2.0, OUT['arm_r'])).rot('fore_r', (0, Z), (.3, (-30, 0, 0)), (.75, (-52, 20, 0)), (1.6, (-52, 20, 0)), (2.0, OUT['fore_r']))
    a.rot('hand_r', (0, (30, 0, 0)), (.1, (66, 0, 0)), (.75, (66, 0, 0)), (1.0, (20, 0, 0)), (1.15, (60, 0, 0)), (1.3, (20, 0, 0)), (2.0, OUT['hand_r']))
    a.rot('head', (0, (-12, 0, 0)), (.3, (-20, 0, 0)), (.7, (26, 18, 0)), (1.55, (26, 18, 6)), (2.0, Z))
    for side, sx in SIDES:
        a.rot(f'tail_{side}', (0, (46, 0, 0)), (.25, (-24, 0, 0)), (.55, (14, 0, 0)), (.85, (-6, 0, 0)), (1.2, Z), (2.0, Z)).rot(f'leg_{side}', (0, (12 * sx, 0, 0)), (.2, (-22 * sx, 0, 0)), (.8, (-6 * sx, 0, 0)), (2.0, Z))
    a = r.anim('attack.freed', 2.5, HOLD)                                                 # it staggers, puts itself in order, and bows to whoever has cut in. It takes its time over that
    a.rot('body', (0, (-4, 0, 0)), (.15, (-24, 0, 14)), (.4, (-14, 0, -12)), (.65, (6, 0, 4)), (.85, Z), (1.2, (44, 0, 0)), (2.05, (47, 0, 0)), (2.35, (-3, 0, 0)), (2.5, Z))
    a.rot('head', (0, Z), (.15, (-20, 0, -14)), (.5, (12, 0, 10)), (.85, Z), (1.2, (20, 0, 0)), (2.05, (24, 0, 0)), (2.5, Z))
    a.pos('root', (0, Z), (.15, (0, 0, 3)), (.4, (0, 0, 5)), (.85, (0, 0, 3)), (1.2, Z), (2.5, Z))
    a.rot('arm_r', (0, GRIP['arm_r']), (.12, (-128, 20, 20)), (.4, (-60, -0, 40)), (.8, (4, -0, 6)), (1.2, (-56, -60, 0)), (2.05, (-56, -60, 0)), (2.5, OUT['arm_r'])).rot('fore_r', (0, GRIP['fore_r']), (.12, (-40, 0, 0)), (.8, (-8, 0, 0)), (1.2, (-40, 40, 0)), (2.05, (-40, 40, 0)), (2.5, OUT['fore_r']))
    a.rot('hand_r', (0, (26, 0, 0)), (.1, (-30, 0, 0)), (.8, Z), (2.5, OUT['hand_r']))
    a.rot('arm_l', (0, OUT['arm_l']), (.15, (-20, 0, -40)), (.5, (10, 0, -26)), (.9, OUT['arm_l']), (2.5, OUT['arm_l'])).rot('fore_l', (0, OUT['fore_l']), (.15, (-20, 0, 0)), (.9, OUT['fore_l']), (2.5, OUT['fore_l'])).rot('hand_l', (0, OUT['hand_l']), (2.5, OUT['hand_l']))
    for side, sx in SIDES:
        a.rot(f'leg_{side}', (0, Z), (.15, (20 if sx > 0 else -14, 0, 0)), (.4, (-10 if sx > 0 else 22, 0, 0)), (.8, Z), (2.5, Z)).rot(f'tail_{side}', (0, (26, 0, 0)), (.2, (-20, 0, 0)), (.5, (24, 0, 0)), (.85, Z), (1.25, (-42, 0, 0)), (2.05, (-40, 0, 0)), (2.4, (6, 0, 0)), (2.5, Z))
    a = r.anim('attack.thank', 1.8, HOLD)                                                 # thank you for the dance
    a.rot('body', (0, (-4, 0, 0)), (.3, Z), (.75, (40, 0, 0)), (1.3, (40, 0, 0)), (1.7, Z), (1.8, Z)).rot('head', (0, Z), (.75, (18, 0, 0)), (1.3, (18, 0, 0)), (1.8, Z))
    hold(a, OUT, 'arm_r', 'fore_r', 'hand_r')
    a.rot('arm_r', (0, GRIP['arm_r']), (.3, (-50, -0, 30)), (.75, (-56, -60, 0)), (1.3, (-56, -60, 0)), (1.8, OUT['arm_r'])).rot('fore_r', (0, GRIP['fore_r']), (.75, (-40, 40, 0)), (1.3, (-40, 40, 0)), (1.8, OUT['fore_r'])).rot('hand_r', (0, (26, 0, 0)), (.2, Z), (1.8, OUT['hand_r']))
    for side, sx in SIDES:
        a.rot(f'tail_{side}', (0, (26, 0, 0)), (.3, Z), (.8, (-38, 0, 0)), (1.3, (-36, 0, 0)), (1.7, (5, 0, 0)), (1.8, Z))
    a = r.anim('attack.slap', .8, HOLD)                                                   # one does not refuse
    a.rot('arm_r', (0, OUT['arm_r']), (.22, (-70, 56, 20)), (.36, (-84, -64, 0)), (.5, (-80, -70, 0)), (.8, OUT['arm_r'])).rot('fore_r', (0, OUT['fore_r']), (.22, (-40, 0, 0)), (.36, Z), (.8, OUT['fore_r']))
    a.rot('body', (0, Z), (.22, (-4, 22, 0)), (.36, (8, -26, 0)), (.5, (8, -28, 0)), (.8, Z)).rot('head', (0, Z), (.22, (0, -16, 0)), (.36, (0, 20, 0)), (.8, Z))
    hold(a, OUT, 'arm_r', 'fore_r')
    return r


CREATURES = {
    'muff_bee': dict(
        name='Muff Bee', rig=muff_bee,
        voice={'ambient': ('Muff Bee hums', loan('entity.bee.loop', .3, .7)), 'hurt': ('Muff Bee hurts', loan('entity.bee.hurt', .7, .8)), 'death': ('Muff Bee dies', loan('entity.bee.death', .7, .8))},
        sounds={'buzz': ('Muff Bee toils', loan('entity.bee.loop_aggressive', .5, .75)), 'puff': ('Muff Bee is out of breath', loan('entity.puffer_fish.blow_out', .4, 1.2)), 'sip': ('Muff Bee drinks', loan('item.honey_bottle.drink', .6, 1.3)),
                'content': ('Muff Bee is content', loan('entity.bee.pollinate', .9, .8)), 'creak': ('A stalk gives way', loan('block.bamboo.step', .7, .6)), 'ring': ('A frostbell rings', loan('block.note_block.bell', .7, 1.2))},
        loot=[drop('minecraft:honeycomb', 0, 2), drop('minecraft:brown_wool', 0, 1), drop('luminous_bellflower_petals', 1, 1, chance=.08)],
        egg=('#6f5136', [('#8a6847', 6), ('#503823', 4)], ([
            '................', '................', '................', '......f..f......', '.......ff.......', '................', '....w.cccc.w....', '...wwcccccc.....', '...ww.kcck.w....', '......cccc......', '.....yyyyyy.....', '.....bbbbbb.....',
            '......yyyy......', '................', '................', '................'], dict(f='#3a2819', w='#c6d9dd', c='#d9c9a8', k='#17100e', y='#c79a45', b='#3f2d20')))),
    'last_dance': dict(
        name='The Last Dance', rig=last_dance,
        voice={'ambient': ('Somebody hums a waltz', loan('entity.evoker.ambient', .25, .55)), 'hurt': ('Thin ice cracks', loan('block.glass.hit', .9, .8)), 'death': ('The Last Dance is over', loan('block.glass.break', 1, .7))},
        sounds={'beat': ('A heel marks the beat', loan('block.note_block.hat', .8, .8)), 'bass': ('A waltz begins its bar', loan('block.note_block.bass', .9, 1)), 'waltz': ('A waltz goes on', loan('block.note_block.chime', .6, 1)),
                'glide': ('Something glides over the snow', loan('block.powder_snow.step', 1, .6)), 'clutch': ('A cold hand closes', loan('block.glass.place', 1, .6)), 'slip': ('A hand slips', loan('block.glass.hit', 1, 1.4))},
        loot=[drop('minecraft:paper', 0, 2), drop('minecraft:gold_nugget', 0, 2), drop('minecraft:paper', 1, 1, chance=.06)],
        egg=('#3d3a47', [('#4e4a59', 7), ('#282631', 4)], ([
            '................', '.....rrsrr......', '.....sssss......', '.....sssss......', '.....vvvvv......', '...ssssssss.....', '....i.ii.i......', '....ikiiki......', '....ikiiki......', '.....iiii.......', '......ll........', '.....svvs.......',
            '.....svvs.......', '................', '................', '................'], dict(r='#d3dedf', s='#1d1b24', v='#747057', i='#9cbac4', k='#0d1217', l='#c3cccd'))),
        spawns=(100, 1, 1), fear=8, tags=['frostbound:frost_legion']),
}
_card = CREATURES['last_dance']['loot'][-1]['entries'][0]
_card['modifier'] = [{'type': 'minecraft:set_name', 'name': {'translate': 'item.frostbound.dance_card'}, 'target': 'item_name'},
                     {'type': 'minecraft:set_lore', 'lore': [{'translate': 'item.frostbound.dance_card.lore', 'color': 'gray', 'italic': True}], 'mode': 'replace_all'}]
ITEMS = {}
WORDS = {'entity.frostbound.frostbell_stalk': 'Bent Frostbell', 'item.frostbound.dance_card': 'Dance Card', 'item.frostbound.dance_card.lore': 'Twelve waltzes. Nobody has signed for any of them.'}
SEEN = dict(id='the_lowest_flower', title='The Lowest Flower', text='Watch a Muff Bee try for the highest one', icon='frostbell')
TESTS = {'wild_bellflower_bee': 900, 'wild_bellflower_bee_no_way': 200, 'wild_bellflower_bee_dies': 700, 'wild_bellflower_bee_unloaded': 700, 'wild_bellflower_bee_picked': 700,
         'wild_bellflower_dance': 500, 'wild_bellflower_dance_miss': 300, 'wild_bellflower_dance_no_floor': 300, 'wild_bellflower_dance_no_way': 300, 'wild_bellflower_dance_dies': 400, 'wild_bellflower_dance_unloaded': 400,
         'wild_bellflower_dance_friend': 400, 'wild_bellflower_dance_player': 500}


def make():
    """The flower with somebody on it, for the scenes in Moblab only. The game bends whatever flower really stands there."""
    bent_frostbell().bake().export(ASSETS)
