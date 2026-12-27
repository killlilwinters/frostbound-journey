"""sleigh_bell_woods: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py.

Two who belonged to the winter post: an owl that carries letters and cannot help itself, and two hounds that have been pulling nothing since the 25th."""
import math

from wildkit import *

LAND = 'sleigh_bell_woods'
HOLD = 'hold_on_last_frame'

LEATHER, BRASS = ramp('#4a3020', '#66452d', '#83603f', n=4), ramp('#7d5f2a', '#a8853f', '#cfae62', n=4)
PAPER = ramp('#cfc3a8', '#e2d8c0', '#efe8d6', n=4)


# ------------------------------------------------------------------------------------------------------ postal owl
def postal_owl():
    r = Rig('postal_owl', 64, seed=601, visible=(2, 2))
    down = ramp('#5a4230', '#795a3f', '#967353', '#b3926f', n=6)
    breast = ramp('#b39c7f', '#c9b498', '#dcccb3', n=4)
    disc = ramp('#cdbfa8', '#e6dac6', '#f4ecdf', n=4)
    root = r.bone('root')
    body = root.bone('body', (0, 2.5, 0), (4, 0, 0))

    def barred(f):
        f.material(down, grain=.8, fall=1.1)
        for side in (f.left, f.right, f.back, f.top):                                      # rows of feathers, each with a pale edge, no two the same
            for y in range(side.shape[0]):
                for x in range(side.shape[1]):
                    if (x + 2 * (y % 3)) % 4 == 0 and f.rng.random() < .55:
                        side[y, x] = C(mix(side[y, x], breast[1], .4))
        for y in range(f.h):
            for x in range(f.w):
                f.front[y, x] = C(f.pick(breast))
                if x % 2 == y // 2 % 2 and f.rng.random() < .5:                            # short brown strokes down the breast
                    f.front[y, x] = C(mix(f.front[y, x], down[1], .5))
        f.bottom[:] = [[f.pick(breast[:3]) for _ in range(f.w)] for _ in range(f.d)]

    def strapped(f):
        barred(f)
        for x in range(f.w):                                                              # the strap of the post, from its left shoulder down to the bag
            y = int(round(x * .8))
            f.front[y, f.w - 1 - x] = C(f.pick(LEATHER[1:]))
            f.back[y, x] = C(f.pick(LEATHER[1:]))
        f.top[:, f.w - 1] = [f.pick(LEATHER[1:]) for _ in range(f.d)]
    body.cube((-3.5, 2, -3), (7, 8, 6), strapped)
    body.cube((-3, 1.2, -2.5), (6, 1, 5), lambda f: f.material(breast[:3], grain=.7))

    bag = body.bone('bag', (-3.6, 5, 0), (0, 0, -4))

    def satchel(f):
        f.material(LEATHER, grain=.6, fall=.9)
        f.right[:2] = [[f.pick(LEATHER[2:]) for _ in range(f.d)] for _ in range(2)]        # the flap, and a button
        f.right[2, 2] = C(BRASS[2])
    bag.cube((-5.6, 1.4, -2.4), (2, 4, 5), satchel)
    bag.cube((-5.1, 5.1, -1.2), (1, 1, 3), lambda f: f.material(PAPER, grain=.5), inflate=-.1)      # the rest of the round

    for side, sx in (('r', -1), ('l', 1)):
        wing = body.bone(f'wing_{side}', (sx * 3.5, 9, -1))

        def feathers(f):
            barred(f)
            for a in (f.left, f.right):
                for x in range(a.shape[1]):
                    a[-2:, x] = [C(f.pick(down[:3])) for _ in range(2)]
            f.front[:] = [[f.pick(down[2:5]) for _ in range(f.w)] for _ in range(f.h)]
        wing.cube((3.5 if sx > 0 else -4.5, 2.6, -2.4), (1, 7, 6), feathers, mirror=sx > 0, share='wing', inflate=.05)
        leg = root.bone(f'leg_{side}', (sx * 1.6, 2.6, -.4))
        leg.cube((sx * 1.6 - 1, .6, -1.4), (2, 2, 2), lambda f: f.material(breast[:3], grain=.7), mirror=sx > 0, share='trousers', inflate=.05)
        leg.cube((sx * 1.6 - 1, 0, -2.6), (2, 1, 3), lambda f: f.material(ramp('#3b332e', '#574b42', n=3), grain=.6).stamp('top', 0, 2, ['.-'], {}), mirror=sx > 0, share='foot', inflate=-.06)
    tail = body.bone('tail', (0, 3.4, 3), (34, 0, 0))
    tail.cube((-2, -.6, 2.4), (4, 5, 1), barred)

    head = body.bone('head', (0, 9.6, -.2), (-4, 0, 0))

    def face(f):
        barred(f)
        f.front[:] = [[f.pick(disc[1:]) for _ in range(f.w)] for _ in range(f.h)]
        f.stamp('front', 0, 0, ['ddd.d.ddd',
                                'd...d...d',
                                '....d....',
                                '.kk...kk.',
                                '.kk...kk.',
                                'd.......d',
                                'dd.....dd'], {'d': down[2], 'k': '#1a1411'})
        for x in (1, 6):
            f.front[3, x] = C('#5d3a1c')                                                  # dark eyes, with a little brown where the light is
        for y, x in ((2, 1), (2, 7), (5, 2), (5, 6), (2, 3), (2, 5)):                     # the rays of the disc
            f.front[y, x] = C(mix(disc[0], down[3], .4))
        f.top[:, 3:6] = [[f.pick(down[:3]) for _ in range(3)] for _ in range(f.d)]
    head.cube((-4.5, 9.6, -4), (9, 7, 7), face)
    head.cube((-.5, 10.8, -5), (1, 2, 1), lambda f: f.material(ramp('#6e5a33', '#93793f', '#b59a5c', n=3), grain=.4, fall=1.2), inflate=.02)
    for side, sx in (('r', -1), ('l', 1)):                                                # two tufts at the corners: they say what the face does not
        head.bone(f'tuft_{side}', (sx * 3.4, 16.2, -2.6), (0, 0, -sx * 24)).cube((sx * 3.4 - 1, 16, -3.4), (2, 2, 1), lambda f: f.material(down[:4], grain=.6), mirror=sx > 0, share='tuft')

    def staring(f):
        f.flat('#7c5524')                                                                  # nothing but iris, and in the middle of it one small dark point
        f.front[:] = [[C(f.pick(['#c08a3c', '#cf9c4b'])) for _ in range(3)] for _ in range(3)]
        f.front[2] = C('#a8752f')
        f.front[1, 1] = C('#17110d')
    head.bone('wide', (0, 13, -4)).cube((-4, 11.5, -4.4), (3, 3, 1), staring, share='stare').cube((1, 11.5, -4.4), (3, 3, 1), staring, share='stare')
    head.bone('lids', (0, 13.9, -4)).cube((-4, 13, -4.3), (3, 1, 1), lambda f: f.material(disc[:2], grain=.4), share='lid', inflate=-.05).cube((1, 13, -4.3), (3, 1, 1), lambda f: f.material(disc[:2], grain=.4), share='lid', inflate=-.05)

    # the letter. Closed it is held in one foot; opened it stands in front of the beak
    post = root.bone('post', (0, 5, -6.5))

    def envelope(f):
        f.material(PAPER, grain=.5, fall=.4)
        for a in (f.front, f.back):
            for x in range(3):
                a[x // 2, 2 - x] = a[x // 2, 3 + x] = C(PAPER[0])
        f.front[1:3, 2:4] = C('#8d3a34')
        f.front[1, 2] = C('#a9524a')
    post.bone('closed', (0, 5, -6.5)).cube((-3, 3, -7), (6, 4, 1), envelope, inflate=-.25)

    def outside(f):
        f.material(PAPER, grain=.4, fall=.3)
        f.front[4] = f.back[4] = [C(PAPER[0]) for _ in range(f.w)]                        # the fold
        f.front[3, 3:5] = C('#8d3a34')                                                    # half of the seal
        for y, n in ((1, 5), (2, 6), (3, 4), (5, 6), (6, 5), (7, 3)):                     # and on the inside what it is all about
            for x in range(1, 1 + n):
                if f.rng.random() < .85:
                    f.back[y, x] = C(mix(PAPER[1], '#54473c', .55))
    opened = post.bone('opened', (0, 2, -6.5), (-8, 0, 0))
    opened.cube((-4, 1.6, -7), (8, 9, 1), outside, inflate=-.3)

    # -------------------------------------------------------------------------------------------------- how it moves
    none, full = (0, 0, 0), (1, 1, 1)

    def shown(a, long, *but):
        for bone in ('closed', 'opened', 'wide'):
            if bone not in but:
                a.scale(bone, (0, none), (long, none))
    a = r.anim('misc.idle', 5.0, True)
    a.wave('body', (1.2, 0, 0)).wave('tail', (4, 0, 0), phase=.2).rot('head', (0, none), (1.4, none), (1.6, (0, 0, 14)), (2.6, (0, 0, 14)), (2.8, none), (5, none))
    a.scale('lids', (0, none), (3.5, none), (3.56, full), (3.66, full), (3.74, none), (5, none))
    for side, sx in (('r', -1), ('l', 1)):
        a.rot(f'tuft_{side}', (0, none), (1.5, none), (1.7, (0, 0, sx * 12)), (2.6, (0, 0, sx * 12)), (2.9, none), (5, none))
    shown(a, 5)
    a = r.anim('misc.fly', .5, True)
    a.rot('body', (0, (44, 0, 0)), (.5, (44, 0, 0))).rot('head', (0, (-44, 0, 0)), (.5, (-44, 0, 0))).rot('tail', (0, (-24, 0, 0)), (.5, (-24, 0, 0)))
    for side, sx in (('r', -1), ('l', 1)):
        a.rot(f'wing_{side}', (0, (0, 0, -sx * 146)), (.18, (-14, 0, -sx * 40)), (.27, (-6, 0, -sx * 44)), (.5, (0, 0, -sx * 146))).rot(f'leg_{side}', (0, (58, 0, 0)), (.5, (58, 0, 0)))
    a.pos('root', (0, (0, 0, 0)), (.2, (0, 1.2, 0)), (.5, (0, 0, 0)))
    a.scale('lids', (0, none), (.5, none))
    shown(a, .5)

    a = r.anim('misc.watch', 3.2, HOLD)                                                   # nobody on the left. Nobody on the right. Nobody behind, and it can look there without turning round
    a.rot('head', (0, none), (.2, (0, 82, 0)), (.7, (0, 82, 0)), (.95, (0, -82, 0)), (1.4, (0, -82, 0)), (1.55, none), (1.75, none), (2.05, (0, 178, 0)), (2.55, (0, 178, 0)), (2.85, none), (3.2, none))
    a.rot('body', (0, none), (1.65, none), (1.8, (0, -7, 0)), (2.1, (0, 9, 0)), (2.6, (0, 9, 0)), (2.9, none), (3.2, none))
    a.scale('lids', (0, none), (1.55, none), (1.62, full), (1.7, full), (1.78, none), (2.9, none), (2.97, full), (3.05, full), (3.12, none), (3.2, none))
    shown(a, 3.2)

    HELD = (-70, -14, 0)                                                                  # its right foot, up in front of it
    RIM = (0, -1.5, -1.5)                                                                 # it looks over the edge, and its chin stays on this side of the paper
    a = r.anim('misc.open', 1.8, HOLD)                                                    # out of the bag, and with the beak under the seal
    a.rot('leg_r', (0, none), (.25, (-20, 60, 0)), (.55, (-24, 60, 0)), (.85, HELD), (1.8, HELD)).pos('leg_r', (0, none), (.55, (-1, 1.6, 0)), (.85, (.6, 1.8, -1.6)), (1.8, (.6, 1.8, -1.6)))
    a.rot('head', (0, none), (.25, (30, 50, 0)), (.55, (36, 50, 0)), (.85, (26, 0, 0)), (1.0, (34, 0, 0)), (1.12, (6, 0, 16)), (1.25, (30, 0, 0)), (1.37, (2, 0, -14)), (1.6, (8, 0, 0)), (1.8, (10, 0, 0)))
    a.rot('body', (0, none), (.3, (0, 0, -5)), (.9, (0, 0, 5)), (1.8, (0, 0, 4))).rot('bag', (0, none), (.3, (0, 0, -16)), (.6, (0, 0, -12)), (.8, none), (1.8, none))
    a.pos('closed', (0, (-5, 0, 6)), (.55, (-5, 0, 6)), (.85, none), (1.8, none)).rot('closed', (0, (0, 70, 0)), (.55, (0, 70, 0)), (.85, none), (1.8, none))
    a.scale('closed', (0, none), (.42, none), (.56, full), (1.36, full), (1.42, none), (1.8, none)).scale('opened', (0, none), (1.35, none), (1.37, (1, .08, 1)), (1.62, (1, 1.06, 1)), (1.8, full)).scale('wide', (0, none), (1.8, none)).scale('lids', (0, none), (1.8, none))
    a.pos('opened', (0, RIM), (1.8, RIM))

    a = r.anim('misc.read', 3.4, HOLD)                                                    # line by line, and with every line a little faster
    lines, t = [(0, (10, 0, 0))], .15
    for k, long in enumerate((.72, .62, .5, .38, .28, .2)):
        lines += [(t, (9 + 2 * k, 24, 0)), (t + long, (9 + 2 * k, -24, 0))]
        t += long + .06
    a.rot('head', *lines, (3.4, (24, 0, 0)))
    a.rot('leg_r', (0, HELD), (3.4, HELD)).pos('leg_r', (0, (.6, 1.8, -1.6)), (3.4, (.6, 1.8, -1.6))).rot('body', (0, (0, 0, 4)), (2.2, (0, 0, 4)), (3.4, (10, 0, 4)))
    a.scale('body', (0, full), (1.8, full), (3.4, (1.08, 1.02, 1.08)))                    # its feathers begin to rise
    for side, sx in (('r', -1), ('l', 1)):
        a.rot(f'tuft_{side}', (0, none), (1.4, none), (3.2, (0, 0, sx * 34)), (3.4, (0, 0, sx * 36)))
    a.pos('opened', (0, RIM), (3.4, RIM))
    a.scale('opened', (0, full), (3.4, full)).scale('closed', (0, none), (3.4, none)).scale('wide', (0, none), (2.9, none), (3.2, (.8, .7, 1)), (3.4, (.9, .8, 1))).scale('lids', (0, none), (3.4, none))

    a = r.anim('misc.shock', 1.8, HOLD)                                                   # NO.
    a.scale('body', (0, (1.08, 1.02, 1.08)), (.1, (.92, 1.12, .92)), (.22, (1.42, 1.14, 1.42)), (1.4, (1.38, 1.12, 1.38)), (1.8, (1.05, 1, 1.05)))
    a.scale('head', (0, full), (.22, (.8, .92, .8)), (1.4, (.8, .92, .8)), (1.8, full))
    a.pos('root', (0, none), (.08, (0, -.4, 0)), (.24, (0, 4.4, 0)), (.42, none), (1.8, none))
    a.rot('head', (0, (24, 0, 0)), (.2, (-16, 0, 0)), (.9, (-8, 0, 0)), (1.1, (18, 0, 0)), (1.3, (18, 0, 0)), (1.45, (-6, 0, 0)), (1.8, none))     # once more: does it really say that? It does
    for side, sx in (('r', -1), ('l', 1)):
        a.rot(f'wing_{side}', (0, none), (.2, (0, 0, -sx * 74)), (.34, (0, 0, -sx * 50)), (1.35, (0, 0, -sx * 54)), (1.8, none))
        a.rot(f'tuft_{side}', (0, (0, 0, sx * 36)), (.16, (0, 0, sx * 44)), (1.4, (0, 0, sx * 44)), (1.8, none))
    a.rot('leg_r', (0, HELD), (1.8, HELD)).pos('leg_r', (0, (.6, 1.8, -1.6)), (1.8, (.6, 1.8, -1.6)))
    a.scale('wide', (0, (.9, .8, 1)), (.12, (1.04, 1.04, 1)), (1.4, (1.04, 1.04, 1)), (1.6, none), (1.8, none)).scale('opened', (0, full), (1.8, full)).scale('closed', (0, none), (1.8, none)).scale('lids', (0, none), (1.8, none))
    a.pos('opened', (0, RIM), (.24, (0, -2.4, -1)), (.6, (0, -2.4, -1)), (1.05, none), (1.35, none), (1.5, (0, -1.6, -1)), (1.8, (0, -1, 0)))

    a = r.anim('misc.seal', 2.8, HOLD)                                                    # fold it, put it down, stamp on it until it is as good as new
    a.scale('opened', (0, full), (.18, (1, .5, 1)), (.32, (1, .08, 1)), (.34, none), (2.8, none)).scale('closed', (0, none), (.28, none), (.36, full), (2.3, full), (2.42, none), (2.8, none))
    a.pos('opened', (0, (0, -1, 0)), (2.8, (0, -1, 0)))
    a.pos('closed', (0, none), (.4, none), (.6, (0, -4.6, 2)), (1.62, (0, -4.6, 2)), (1.95, (0, 0, 1)), (2.2, (-5, 0, 6)), (2.8, (-5, 0, 6))).rot('closed', (0, none), (.4, none), (.6, (-90, 0, 0)), (1.62, (-90, 0, 0)), (1.95, none), (2.2, (0, 70, 0)), (2.8, (0, 70, 0)))
    stamps = [(.72, 1.0), (.98, 1.3), (1.24, 1.7)]
    lift, tread = [(0, (.6, 1.8, -1.6)), (.55, (.4, .6, -2.4))], [(0, HELD), (.55, none)]
    hop = [(0, none), (.6, none)]
    for at, how in stamps:                                                                # each time harder
        lift += [(at, (.4, 1.6 + how, -2.6)), (at + .1, (.4, .8, -2.6))]
        tread += [(at, (-26, 0, 0)), (at + .1, none)]
        hop += [(at, (-8 * how, 0, 0)), (at + .1, (9 * how, 0, 0)), (at + .2, (2, 0, 0))]
    a.pos('leg_r', *lift, (1.62, (.4, .8, -2.6)), (1.9, (.6, 1.8, -1.6)), (2.2, (-1, 1.6, 0)), (2.5, none), (2.8, none)).rot('leg_r', *tread, (1.62, none), (1.9, HELD), (2.2, (-24, 60, 0)), (2.5, none), (2.8, none))
    a.rot('body', *hop, (1.6, none), (2.2, (0, 0, -5)), (2.5, none), (2.8, none))
    a.rot('head', (0, none), (.6, (30, 0, 0)), (1.55, (34, 0, 0)), (1.9, (20, 0, 0)), (2.2, (34, 50, 0)), (2.45, (-26, -34, 0)), (2.8, (-26, -34, 0)))     # and then it looks at the sky. What a fine sky
    a.rot('bag', (0, none), (2.1, none), (2.25, (0, 0, -16)), (2.4, none), (2.8, none))
    a.scale('wide', (0, none), (2.8, none)).scale('lids', (0, none), (2.5, none), (2.56, full), (2.66, full), (2.74, none), (2.8, none))

    IN_BAG, TURNED, FRONT = (-5, 0, 6), (0, 70, 0), (.6, 1.8, -1.6)
    OUT_OF_BAG = dict(leg=[(0, none), (.2, (-20, 60, 0)), (.45, (-24, 60, 0)), (.7, HELD)], foot=[(0, none), (.45, (-1, 1.6, 0)), (.7, FRONT)], at=[(0, IN_BAG), (.45, IN_BAG), (.7, none)], turned=[(0, TURNED), (.45, TURNED), (.7, none)],
                      seen=[(0, none), (.34, none), (.46, full)], head=[(0, (-26, -34, 0)), (.2, (30, 50, 0)), (.45, (36, 50, 0))])
    a = r.anim('misc.address', 3.0, HOLD)                                                 # wait. It has not looked at the address yet. It looks at the letter; at you; at the letter; at you
    a.rot('leg_r', *OUT_OF_BAG['leg'], (2.4, HELD), (2.62, (-24, 60, 0)), (2.85, none), (3, none)).pos('leg_r', *OUT_OF_BAG['foot'], (2.4, FRONT), (2.62, (-1, 1.6, 0)), (2.85, none), (3, none))
    a.pos('closed', *OUT_OF_BAG['at'], (2.4, none), (2.62, IN_BAG), (3, IN_BAG)).rot('closed', *OUT_OF_BAG['turned'], (2.4, none), (2.62, TURNED), (3, TURNED)).scale('closed', *OUT_OF_BAG['seen'], (2.6, full), (2.7, none), (3, none))
    a.rot('head', *OUT_OF_BAG['head'], (.72, (30, 0, 0)), (1.1, (32, 0, 0)), (1.24, (-8, 0, 0)), (1.6, (-8, 0, 16)), (1.74, (34, 0, 0)), (1.98, (34, 0, 0)), (2.08, (-14, 0, 0)), (2.4, (-14, 0, 0)), (2.6, (20, 40, 0)), (2.8, (-6, 0, 0)), (3, none))
    a.rot('body', (0, none), (.25, (0, 0, -5)), (.7, (0, 0, 4)), (1.98, (0, 0, 4)), (2.08, (-7, 0, 0)), (2.4, (-7, 0, 0)), (2.7, none), (3, none)).scale('body', (0, full), (1.98, full), (2.1, (1.14, 1.06, 1.14)), (2.4, (1.12, 1.05, 1.12)), (2.7, full), (3, full))
    a.rot('bag', (0, none), (.25, (0, 0, -16)), (.5, (0, 0, -12)), (.7, none), (2.5, none), (2.65, (0, 0, -16)), (2.85, none), (3, none))
    for side, sx in (('r', -1), ('l', 1)):
        a.rot(f'tuft_{side}', (0, none), (1.2, none), (1.3, (0, 0, sx * 14)), (1.98, (0, 0, sx * 14)), (2.08, (0, 0, sx * 42)), (2.45, (0, 0, sx * 42)), (2.8, none), (3, none))
    a.scale('wide', (0, none), (1.98, none), (2.08, full), (2.4, full), (2.52, none), (3, none)).scale('opened', (0, none), (3, none))
    a.scale('lids', (0, none), (1.3, none), (1.36, full), (1.44, full), (1.5, none), (3, none))

    a = r.anim('misc.deliver', 3.3, HOLD)                                                 # so it is yours. It bows, holds it out, lets go of it, salutes; and the seal? The seal has always been like that
    OUT, REACH = (0, -.4, -2.2), (.6, 1.4, -3.4)
    a.rot('leg_r', *OUT_OF_BAG['leg'], (1.8, HELD), (2.05, none), (3.3, none)).pos('leg_r', *OUT_OF_BAG['foot'], (1.0, FRONT), (1.3, REACH), (1.8, REACH), (2.05, none), (3.3, none))
    a.pos('closed', *OUT_OF_BAG['at'], (1.0, none), (1.3, OUT), (3.3, OUT)).rot('closed', *OUT_OF_BAG['turned'], (1.0, none), (1.3, (-22, 0, 0)), (3.3, (-22, 0, 0))).scale('closed', *OUT_OF_BAG['seen'], (1.73, full), (1.76, none), (3.3, none))
    a.rot('body', (0, none), (.25, (0, 0, -5)), (.7, none), (1.0, none), (1.3, (17, 0, 0)), (1.85, (17, 0, 0)), (2.1, (-4, 0, 0)), (2.7, (-4, 0, 0)), (2.9, none), (3.3, none))
    a.rot('head', (0, none), *OUT_OF_BAG['head'][1:], (.75, (-6, 0, 0)), (1.0, (-6, 0, 0)), (1.3, (-24, 0, 0)), (1.85, (-24, 0, 0)), (2.1, (-4, 0, 9)), (2.7, (-4, 0, 9)), (2.92, (-26, -44, 0)), (3.3, (-26, -44, 0)))
    a.rot('wing_r', (0, none), (1.95, none), (2.14, (-136, 0, 4)), (2.55, (-136, 0, 4)), (2.68, (-100, 0, -20)), (2.85, none), (3.3, none)).rot('bag', (0, none), (.25, (0, 0, -16)), (.5, (0, 0, -12)), (.7, none), (3.3, none))
    for side, sx in (('r', -1), ('l', 1)):
        a.rot(f'tuft_{side}', (0, none), (1.0, none), (1.3, (0, 0, sx * 20)), (1.9, (0, 0, sx * 20)), (2.1, (0, 0, -sx * 6)), (2.7, (0, 0, -sx * 6)), (2.9, none), (3.3, none))
    a.scale('wide', (0, none), (3.3, none)).scale('opened', (0, none), (3.3, none)).scale('lids', (0, none), (2.95, none), (3.0, full), (3.08, full), (3.14, none), (3.3, none))
    return r


# ------------------------------------------------------------------------------------------------------ traces
def trace_hound():
    r = Rig('trace_hound', 64, seed=631, visible=(3, 2))
    ice = ramp('#4a6577', '#6f90a2', '#9fbfcb', '#d0e4e9', n=6)
    dark = ramp('#121c26', '#22323f', '#36495a', n=4)
    rime = ramp('#b9d2da', '#dce9ec', '#f1f7f7', n=4)
    root = r.bone('root')
    body = root.bone('body', (0, 12, 1))

    def spine(f):
        f.material(dark, grain=.7)

    def clear(f):
        """Ice one can look into. The ribs are thicker, so they are whiter."""
        f.material(ice[1:5], grain=.8, fall=.7)
        f.alpha(105)
        for side in (f.left, f.right):
            for x in range(1, side.shape[1], 2):
                bend = 0
                for y in range(side.shape[0]):
                    bend = min(1, y // 4)
                    if x + bend < side.shape[1]:
                        side[y, x + bend] = C(mix(f.pick(ice[3:]), rime[1], .3))
        f.top[:] = [[f.pick(rime[:3]) for _ in range(f.w)] for _ in range(f.d)]
    body.cube((-3, 8, -6), (6, 7, 8), clear)
    body.cube((-1, 12.4, -5.4), (2, 2, 13), spine)
    heart = body.bone('heart', (0, 12.4, -2))                                              # there is a bell where it should be

    def bell(f):
        f.material(BRASS, grain=.5, fall=.9)
        f.bottom[:] = C('#2b2214')
    heart.cube((-1.5, 9, -3.5), (3, 3, 3), bell)
    heart.cube((-.5, 11.8, -2.5), (1, 1, 1), lambda f: f.flat(BRASS[0]), inflate=.02)

    def waist(f):
        f.material(ice[:4], grain=.8, fall=.8)
        f.top[:] = [[f.pick(rime[:3]) for _ in range(f.w)] for _ in range(f.d)]
    body.cube((-2, 10, 1.8), (4, 4, 3), waist)
    hips = body.bone('hips', (0, 12.5, 5))
    hips.cube((-2.5, 9, 4.6), (5, 5, 4), waist)
    for k, (z, h, lean) in enumerate(((-5, 3, 22), (-3, 4, 30), (-1, 3, 36), (1.4, 2, 40), (5.4, 2, 34))):      # rime that has grown along its back, blown to one side by the running
        body.bone(f'spike_{k}', (0, 14.6, z), (lean, 0, (6, -7, 5, -6, 4)[k])).cube((-.5, 14.4, z - .5), (1, h, 1), lambda f: f.material(ice[2:], grain=.6, fall=-1.3), share=f'spike{h}', inflate=.02)

    def girth(f):
        for side in (f.front, f.back, f.left, f.right, f.top):
            side[:] = [[f.pick(LEATHER) for _ in range(side.shape[1])] for _ in range(side.shape[0])]
        f.bottom[:] = [[f.pick(LEATHER[:2]) for _ in range(f.w)] for _ in range(f.d)]
        for side in (f.left, f.right):                                                     # the ring the trace is tied to
            side[4, 0] = side[4, 1] = C(BRASS[2])
            side[5, 0], side[5, 1] = C(BRASS[1]), C(BRASS[0])
        f.front[:, :], f.back[:, :] = 0, 0
        f.front[0], f.back[0], f.front[-1], f.back[-1] = (C(LEATHER[1]),) * 4
        f.front[:, 0] = f.front[:, -1] = f.back[:, 0] = f.back[:, -1] = C(LEATHER[1])
    body.cube((-3, 8, -.4), (6, 7, 2), girth, inflate=.22)

    neck = body.bone('neck', (0, 13, -5), (-8, 0, 0))
    neck.cube((-2, 10.6, -9), (4, 5, 5), waist)
    neck.cube((-2.5, 10, -7.6), (5, 6, 2), lambda f: f.material(LEATHER, grain=.7).stamp('front', 2, 5, ['b'], {'b': BRASS[2]}), inflate=.06)
    head = neck.bone('head', (0, 14.4, -8.6), (14, 0, 0))

    def skull(f):
        f.material(ice[1:], grain=.8, fall=.9)
        f.top[:] = [[f.pick(rime[:3]) for _ in range(f.w)] for _ in range(f.d)]
        f.stamp('front', 0, 1, ['O...O'], {'O': dark[0]})                                 # sockets, and nothing in them
        for side, x in ((f.right, 4), (f.left, 0)):
            side[1, x], side[2, x] = C(dark[0]), C(dark[1])
    head.cube((-2.5, 12.6, -13.4), (5, 4, 5), skull)

    def muzzle(f):
        f.material(ice[2:], grain=.7, fall=.6)
        for side in (f.left, f.right):                                                     # a row of points, some of them missing
            for x in range(side.shape[1]):
                side[-1, x] = C(rime[3] if x % 2 else dark[1])
        f.front[0, 1] = C(dark[1])
    head.cube((-1.5, 13, -17), (3, 2, 4), muzzle)
    jaw = head.bone('jaw', (0, 13, -13), (10, 0, 0))
    jaw.cube((-1, 12, -16.4), (2, 1, 4), lambda f: f.material(ice[1:4], grain=.6), inflate=.04)
    for side, sx in (('r', -1), ('l', 1)):
        head.bone(f'ear_{side}', (sx * 1.8, 16.2, -9.6), (38, 0, -sx * 14)).cube((sx * 1.8 - .5, 16, -10.4), (1, 3, 2), lambda f: f.material(ice[2:], grain=.6, fall=-.9), mirror=sx > 0, share='ear')
        for end, z, bone in (('f', -4.4, body), ('h', 6.4, hips)):
            leg = bone.bone(f'leg_{end}{side}', (sx * 2, 10.5, z))
            leg.cube((sx * 2 - 1, 5, z - 1), (2, 6, 2), lambda f: f.material(ice[1:5], grain=.8, fall=.9), mirror=sx > 0, share='thigh', inflate=.12 if end == 'f' else .16)
            shin = leg.bone(f'shin_{end}{side}', (sx * 2, 5.4, z))
            shin.cube((sx * 2 - .5, .8, z - .5), (1, 5, 1), lambda f: f.material(ice[2:], grain=.7, fall=-.6), mirror=sx > 0, share='shin', inflate=.12 if end == 'f' else .15)
            shin.cube((sx * 2 - 1, 0, z - 1.8), (2, 1, 2), lambda f: f.material(rime, grain=.5), mirror=sx > 0, share='paw', inflate=-.04)
    tail = hips.bone('tail', (0, 13, 8.2), (-28, 0, 0))
    tail.cube((-.5, 12.4, 8), (1, 1, 5), lambda f: f.material(ice[2:], grain=.7))
    for k, (z, h) in enumerate(((8.8, 2), (10.4, 3), (12, 2))):                            # what was hair is icicles now, and they hang down
        tail.bone(f'hair_{k}', (0, 12.6, z + .5), (28, 0, 0)).cube((-.5, 12.6 - h, z), (1, h, 1), lambda f: f.material(ice[3:], grain=.5, fall=-1), share=f'hair{h}', inflate=-.12)

    none = (0, 0, 0)
    a = r.anim('misc.idle', 3.0, True)                                                    # it stands in the harness and waits for the whip
    a.wave('body', (.8, 0, 0)).wave('neck', (3, 0, 0), base=(10, 0, 0), phase=.1).wave('tail', (0, 4, 0)).wave('heart', (3, 0, 5), phase=.3).wave('jaw', (3, 0, 0), base=(4, 0, 0), cycles=2)
    a.rot('ear_r', (0, none), (1.9, none), (2.0, (-22, 0, 0)), (2.2, none), (3, none))
    a = r.anim('attack.bite', .5, HOLD)
    a.rot('neck', (0, none), (.15, (-20, 0, 0)), (.27, (22, 0, 0)), (.5, none)).rot('jaw', (0, none), (.15, (34, 0, 0)), (.27, (0, 0, 0)), (.5, none)).pos('body', (0, none), (.15, (0, .4, 1.4)), (.27, (0, 0, -3)), (.5, none))
    a = r.anim('attack.brace', 1.4, HOLD)                                                 # down in front, and not a sound. Even the bell inside has stopped
    a.rot('body', (0, none), (.4, (15, 0, 0)), (1.2, (17, 0, 0)), (1.4, (20, 0, 0))).pos('body', (0, none), (.4, (0, -2.6, 1)), (1.2, (0, -3, 2)), (1.4, (0, -3.2, 3)))
    a.rot('neck', (0, (10, 0, 0)), (.4, (18, 0, 0)), (1.4, (14, 0, 0))).rot('head', (0, none), (.4, (-34, 0, 0)), (1.4, (-36, 0, 0))).rot('jaw', (0, (4, 0, 0)), (.3, (-6, 0, 0)), (1.4, (-6, 0, 0)))
    for side in 'rl':
        a.rot(f'leg_f{side}', (0, none), (.4, (12, 0, 0)), (1.4, (8, 0, 0))).rot(f'shin_f{side}', (0, none), (.4, (-87, 0, 0)), (1.4, (-93, 0, 0)))
        a.rot(f'leg_h{side}', (0, none), (.4, (-26, 0, 0)), (1.0, (-26, 0, 0)), (1.1, (-34, 0, 0)), (1.2, (-26, 0, 0)), (1.4, (-30, 0, 0))).rot(f'shin_h{side}', (0, none), (.4, (12, 0, 0)), (1.4, (14, 0, 0)))
        a.rot(f'ear_{side}', (0, none), (.3, (24, 0, 0)), (1.4, (26, 0, 0)))
    a.rot('heart', (0, none), (1.4, none)).rot('tail', (0, none), (.4, (-20, 0, 0)), (1.4, (-24, 0, 0)))
    a = r.anim('attack.run', .4, True)                                                    # a gallop: stretched, and gathered
    a.pos('body', (0, (0, -1.4, 0)), (.1, (0, .6, 0)), (.2, (0, 1, 0)), (.3, (0, -1, 0)), (.4, (0, -1.4, 0))).rot('body', (0, (6, 0, 0)), (.12, (-5, 0, 0)), (.27, (7, 0, 0)), (.4, (6, 0, 0)))
    a.rot('hips', (0, (-16, 0, 0)), (.15, (8, 0, 0)), (.4, (-16, 0, 0))).rot('neck', (0, (18, 0, 0)), (.15, (26, 0, 0)), (.4, (18, 0, 0))).rot('head', (0, (-22, 0, 0)), (.15, (-28, 0, 0)), (.4, (-22, 0, 0)))
    for side, late in (('r', 0), ('l', .06)):
        a.wave(f'leg_f{side}', (56, 0, 0), base=(-6, 0, 0), phase=.75 - late).wave(f'shin_f{side}', (30, 0, 0), base=(30, 0, 0), phase=.95 - late)
        a.wave(f'leg_h{side}', (54, 0, 0), base=(4, 0, 0), phase=.25 - late).wave(f'shin_h{side}', (24, 0, 0), base=(24, 0, 0), phase=.45 - late)
        a.rot(f'ear_{side}', (0, (30, 0, 0)), (.4, (30, 0, 0)))
    a.rot('tail', (0, (34, 0, 0)), (.2, (22, 0, 0)), (.4, (34, 0, 0))).wave('heart', (20, 0, 0)).rot('jaw', (0, (16, 0, 0)), (.4, (16, 0, 0)))
    a = r.anim('attack.stunned', 3.0, HOLD)                                               # the rope was round a tree. They have never understood the rope
    a.rot('body', (0, none), (.12, (-20, 0, 0)), (.3, (6, 0, 24)), (.5, (2, 0, 18)), (2.3, (2, 0, 18)), (2.7, (0, 0, -4)), (3, none)).pos('body', (0, none), (.12, (0, 2, 3)), (.3, (0, -5.6, 0)), (2.3, (0, -5.6, 0)), (2.7, (0, -.3, 0)), (3, none))
    a.rot('head', (0, none), (.12, (-40, 0, 0)), (.35, (28, 0, 0)), *[(.7 + .2 * k, (20, 0, 16 if k % 2 else -16)) for k in range(7)], (2.3, (10, 0, 0)), (2.45, (0, 0, 24)), (2.55, (0, 0, -24)), (2.65, (0, 0, 20)), (3, none))
    for side, sx in (('r', -1), ('l', 1)):
        for end, turn in (('f', -72 if side == 'r' else -90), ('h', 58 if side == 'r' else 74)):                                         # all four go their own ways
            a.rot(f'leg_{end}{side}', (0, none), (.12, (-30, 0, 0)), (.32, (turn, 0, -sx * 22)), (2.3, (turn, 0, -sx * 22)), (2.75, none), (3, none)).rot(f'shin_{end}{side}', (0, none), (.32, (14 if end == 'f' else -10, 0, 0)), (2.3, (14 if end == 'f' else -10, 0, 0)), (2.75, none), (3, none))
    a.wave('heart', (0, 0, 26), cycles=5)
    a = r.anim('attack.howl', 2.0, HOLD)                                                  # for the one that is not there any more
    a.rot('neck', (0, (10, 0, 0)), (.5, (-34, 0, 0)), (1.6, (-36, 0, 0)), (2, none)).rot('head', (0, none), (.5, (-34, 0, 0)), (1.6, (-38, 0, 0)), (2, none)).rot('jaw', (0, none), (.5, (24, 0, 0)), (1.6, (26, 0, 0)), (1.8, none), (2, none))
    a.rot('body', (0, none), (.5, (-6, 0, 0)), (1.6, (-6, 0, 0)), (2, none)).rot('ear_l', (0, none), (.5, (24, 0, 0)), (2, none)).rot('ear_r', (0, none), (.5, (24, 0, 0)), (2, none))
    return r


CREATURES = {
    'postal_owl': dict(
        name='Postal Owl', rig=postal_owl,
        voice={'ambient': ('Postal Owl clears its throat', loan('entity.parrot.ambient', .5, .5)), 'hurt': ('Postal Owl hurts', loan('entity.parrot.hurt', .8, .7)), 'death': ('Postal Owl dies', loan('entity.parrot.death', .8, .7))},
        sounds={'open': ('A seal breaks', loan('item.book.page_turn', 1, 1.3)), 'line': ('Paper rustles', loan('item.book.page_turn', .35, 1.6)), 'shock': ('Postal Owl is shocked', loan('entity.parrot.imitate.ghast', .7, 1.3)),
                'stamp': ('Something is sealed again', loan('ui.cartography_table.take_result', 1, .8)), 'flap': ('Wings beat', loan('entity.parrot.fly', .5, .7)),
                'yours': ('Postal Owl has read the address', loan('entity.parrot.imitate.ghast', .4, 1.7)), 'handed': ('A letter is delivered', loan('item.bundle.remove_one', 1, .9))},
        loot=[drop('minecraft:feather', 0, 2), drop('minecraft:chicken', 0, 1), drop('minecraft:paper', 1, 1, chance=.25)],
        egg=('#7a6552', [('#97816a', 7), ('#5b4a3c', 5)], ([
            '................', '................', '.....d....d.....', '.....dd..dd.....', '....ddpddpdd....', '....pppppppp....', '....pkkppkkp....', '....pkkbbkkp....', '.....ppbbpp.....', '...l............', '....l.wwwwww....',
            '.....lwwRRww....', '......wwRRww....', '......wwwwww....', '................', '................'], dict(d='#5b4a3c', p='#dccfba', k='#1a1411', b='#93793f', l='#66452d', w='#efe8d6', R='#8d3a34')))),
    'trace_hound': dict(
        name='Trace Hound', rig=trace_hound,
        voice={'ambient': ('Harness bells jingle', own('block/sleigh_bell/chime2', .5, .7)), 'hurt': ('Trace Hound cracks', loan('block.glass.hit', .9, .8)), 'death': ('Trace Hound shatters', loan('block.glass.break', 1, .8))},
        sounds={'jingle': ('Harness bells jingle', own('block/sleigh_bell/chime1', .35, .8), own('block/sleigh_bell/chime3', .35, .75)), 'hush': ('All bells fall silent', loan('block.bell.resonate', .25, .5)), 'run': ('A rope hums', loan('entity.arrow.shoot', .8, .5)),
                'trip': ('A rope takes somebody off their feet', loan('entity.leash_knot.break', 1, .6)), 'snag': ('A rope catches on something', loan('entity.leash_knot.place', 1, .5)), 'howl': ('Trace Hound howls', loan('entity.wolf.howl', .8, .8))},
        loot=[drop('minecraft:leather', 0, 1), drop('minecraft:string', 0, 2), drop('brass_sleigh_bell', 1, 1, chance=.08)],
        spawns=(45, 1, 1), fear=8,
        egg=('#6f90a2', [('#9fbfcb', 7), ('#4a6577', 5)], ([
            '................', '.....w....w.....', '.....ww..ww.....', '.....iiiiii.....', '.....oiiiio.....', '.....OoiioO.....', '......iiii......', '......iooi......', '......wiiw......', '................', '....llllllll....',
            '.......bb.......', '......bBBb......', '......bBBb......', '.......kk.......', '................'], dict(w='#dce9ec', i='#9fbfcb', o='#22323f', O='#121c26', l='#66452d', b='#a8853f', B='#cfae62', k='#2b2214')))),
}


def named(pool, key, lines=0):
    """A thing that has belonged to somebody has a name, and sometimes a line."""
    first = pool['entries'][0]
    name = {'type': 'minecraft:set_name', 'name': {'translate': 'item.frostbound.' + key}, 'target': 'item_name'}
    lore = [{'type': 'minecraft:set_lore', 'lore': [{'translate': f'item.frostbound.{key}.{k + 1}', 'color': 'gray', 'italic': True}], 'mode': 'replace_all'} for k in range(lines)]
    pool['entries'] = [{**first, 'modifier': [name, line]} for line in lore]


named(CREATURES['postal_owl']['loot'][-1], 'letter_sealed_twice', 6)
named(CREATURES['trace_hound']['loot'][-1], 'bell_of_the_north_route', 1)
ITEMS = {}
WORDS = {
    'item.frostbound.letter_sealed_twice': 'A Letter, Sealed Twice',
    'item.frostbound.letter_sealed_twice.1': 'To the Harbor Master: I have counted the barrels as well. I got nine.',
    'item.frostbound.letter_sealed_twice.2': 'To Mr. Hale: It was a clock. Please send back the door.',
    'item.frostbound.letter_sealed_twice.3': 'To Aunt Ida: You are down as a yes. Do not ask.',
    'item.frostbound.letter_sealed_twice.4': 'To the Abbey: We regret what the goose did.',
    'item.frostbound.letter_sealed_twice.5': 'To the Beekeeper: I meant every word. I should have signed it.',
    'item.frostbound.letter_sealed_twice.6': 'To the Postmistress: Somebody is reading these.',
    'item.frostbound.owl_post.1': 'Delivered by owl. The seal is a little crooked.',
    'item.frostbound.owl_post.gift': 'Map to Something Big with a Bow',
    'message.frostbound.owl_post': 'It is addressed to you',
    'advancement.frostbound.return_to_sender': 'Return to Sender',
    'advancement.frostbound.return_to_sender.description': 'Be handed your own mail by the owl that has just read it',
    'item.frostbound.bell_of_the_north_route': 'Bell of the North Route',
    'item.frostbound.bell_of_the_north_route.1': 'One for every driver who came home. This one was cast too early.',
}
SEEN = dict(id='secrecy_of_the_post', title='Secrecy of the Post', text='Watch a Postal Owl read what was not addressed to it', icon='minecraft:paper')
TESTS = {'wild_sleighbell_owl': 1200, 'wild_sleighbell_owl_no_way': 200, 'wild_sleighbell_owl_watched': 900, 'wild_sleighbell_owl_post': 900, 'wild_sleighbell_owl_post_late': 900, 'wild_sleighbell_owl_post_table': 200, 'wild_sleighbell_hounds': 500, 'wild_sleighbell_hounds_no_way': 200, 'wild_sleighbell_hounds_jump': 500,
         'wild_sleighbell_hounds_snag': 500, 'wild_sleighbell_hounds_widow': 500, 'wild_sleighbell_fallen': 100}


def make():
    """The trace itself: two strands of leather twisted round each other. The game draws it between the two of them."""
    rng = np.random.default_rng(811)
    pixels = np.zeros((16, 16, 4), np.uint8)
    for y in range(16):
        for x in range(16):
            twist = (x + y) % 4
            pixels[y, x] = C(mix(LEATHER[(0, 1, 2, 1)[twist]], LEATHER[int(rng.integers(3))], .3))
    png(Image.fromarray(pixels), 'entity', 'trace_rope')

    # what is in the letter: a map to something that is not too far away. If there is nothing of the kind around here the table gives nothing at all. The Cathedral is not on any map: that one everybody has to find by themselves
    def way(table, weight):
        return {'type': 'minecraft:loot_table', 'value': FB + table, 'weight': weight}
    crooked = {'type': 'minecraft:set_lore', 'lore': [{'translate': 'item.frostbound.owl_post.1', 'color': 'gray', 'italic': True}], 'mode': 'append'}
    write(f'{DATA}/frostbound/loot_table/owl_post.json', {'type': 'minecraft:chest', 'pools': [{'rolls': 1, 'modifier': crooked, 'entries': [
        way('gifts/map_village', 3), way('gifts/map_camp', 3), way('gifts/map_outpost', 2), way('gifts/map_light', 2), way('owl_post_gift', 2)]}], 'random_sequence': FB + 'owl_post'})
    write(f'{DATA}/frostbound/loot_table/owl_post_gift.json', {'type': 'minecraft:chest', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'minecraft:filled_map', 'modifier': [
        {'type': 'minecraft:exploration_map', 'decoration': 'minecraft:red_x', 'destination': FB + 'giant_gift', 'search_radius': 4, 'skip_existing_chunks': False, 'zoom': 1},
        {'type': 'minecraft:set_name', 'name': {'translate': 'item.frostbound.owl_post.gift'}, 'target': 'item_name'},
        {'type': 'minecraft:filtered', 'item_filter': {'predicates': {'minecraft:map_id': {}}}, 'on_fail': {'type': 'minecraft:discard'}}]}]}], 'random_sequence': FB + 'owl_post_gift'})
    write(f'{DATA}/frostbound/advancement/story/return_to_sender.json', {
        'parent': FB + 'story/secrecy_of_the_post', 'display': {'icon': {'id': 'minecraft:filled_map'}, 'title': {'translate': 'advancement.frostbound.return_to_sender'}, 'description': {'translate': 'advancement.frostbound.return_to_sender.description'}},
        'criteria': {'done': {'trigger': 'minecraft:impossible'}}})
