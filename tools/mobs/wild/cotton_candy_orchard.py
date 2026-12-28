"""cotton_candy_orchard: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py.

A small one that cannot fly past a cotton candy tree without taking some of it along, and what is left of the best carder in Spindle Hollow's shed. There is no blue in this land, not even in the frost."""
import math

from wildkit import *

LAND = 'cotton_candy_orchard'
HOLD = 'hold_on_last_frame'
NONE, FULL = (0, 0, 0), (1, 1, 1)
SIDES = (('r', -1), ('l', 1))


def candy(flavor):
    """The tones of the very blocks the crowns are made of."""
    a = np.asarray(Image.open(f'{ASSETS}/textures/block/{flavor}_cotton_candy.png').convert('RGBA')).reshape(-1, 4)
    a = a[np.argsort(a[:, :3].astype(int).sum(1))]
    return [tuple(int(v) for v in a[int(q * (len(a) - 1))]) for q in (.05, .2, .4, .6, .8, .95)]


# ------------------------------------------------------------------------------------------------------ sugar glider
def sugar_glider():
    r = Rig('sugar_glider', 64, seed=709, visible=(2, 2))
    fur = ramp('#6f6468', '#8b7e81', '#a59899', '#bbb0ae', n=7)
    pale = ramp('#cdbfb4', '#e2d7cb', '#f0e8dd', n=5)
    dark = ramp('#40343c', '#54464e', '#695a61', n=4)
    skin = ramp('#b98d90', '#cfa6a5', '#dfbdb9', n=5)
    root = r.bone('root')
    body = root.bone('body', (0, 3, 2))

    def coat(f):
        f.material(fur, grain=1.05, fall=1.2, streak=.3)
        mid = f.w // 2
        for y in range(f.d):                                                              # one dark line from the nose to the tail
            f.top[y, mid] = f.pick(dark)
        f.bottom[:] = [[f.pick(pale[:4]) for _ in range(f.w)] for _ in range(f.d)]
        for a in (f.left, f.right):
            a[-1] = [f.pick(pale[:3]) if f.rng.random() < .7 else f.pick(fur[2:5]) for _ in range(a.shape[1])]
    body.cube((-2.5, 1.6, -4), (5, 4, 9), coat)

    def web(f):
        f.material(fur[1:5], grain=1.0)
        f.bottom[:] = [[f.pick(skin[1:]) for _ in range(f.w)] for _ in range(f.d)]
        for a in f.sides():
            a[:] = [[f.pick(pale[1:4]) for _ in line] for line in a]                       # a pale edge
        f.top[:, 0] = [f.pick(pale[1:4]) for _ in range(f.d)]
        f.top[0, :] = f.top[-1, :] = [mix(f.pick(fur[2:]), pale[1], .5) for _ in range(f.w)]
    for side, sx in SIDES:                                                                # the skin between its feet. On the ground it carries it folded up against its sides
        w = body.bone(f'web_{side}', (sx * 2.9, 5.2, 0), (0, 0, sx * 82))
        w.cube((sx * 5.3 - 2.5, 4.7, -3.5), (5, 1, 8), web, mirror=sx > 0, share='web', inflate=-.12)

    for name, sx, z, long in (('fr', -1, -2.8, 3), ('fl', 1, -2.8, 3), ('hr', -1, 3.4, 3), ('hl', 1, 3.4, 3)):
        leg = body.bone(f'leg_{name}', (sx * 2, 3, z))
        leg.cube((sx * 2.1 - .5, .9, z - .5), (1, 2, 1), lambda f: f.material(fur[1:5], grain=.6), inflate=.22)
        leg.cube((sx * 2.1 - .5, 0, z - 1.4), (1, 1, 2), lambda f: f.material(skin, grain=.5), inflate=.1)

    head = body.bone('head', (0, 4.4, -3.8))

    def face(f):
        f.material(fur[1:], grain=.9, fall=.5)
        f.stamp('front', 0, 0, ['..d..', '.pdp.', 'k.d.k', 'ppppp'], {'d': dark[2], 'p': pale[2], 'k': '#1f171b'})
        f.front[2, 1] = f.front[2, 3] = mix(pale[2], fur[4], .3)
        for a, x in ((f.right, 3), (f.left, 0)):                                          # eyes for the night: round the corner, and large
            a[2, x] = a[1, x] = C('#1f171b')
            a[1, x - 1 if a is f.right else x + 1] = mix(a[1, x], dark[2], .7)
            a[3, :] = [f.pick(pale[:4]) for _ in range(a.shape[1])]
        for y in range(f.d):
            f.top[y, 2] = f.pick(dark)
        f.bottom[:] = [[f.pick(pale[:4]) for _ in range(f.w)] for _ in range(f.d)]
    head.cube((-2.5, 3, -7.4), (5, 4, 4), face)
    head.cube((-1, 3, -8.3), (2, 2, 1), lambda f: f.material(pale[1:], grain=.5).stamp('front', 0, 0, ['nn'], {'n': '#7d565c'}), inflate=-.06)
    for side, sx in SIDES:
        ear = head.bone(f'ear_{side}', (sx * 1.8, 6.8, -5.2), (0, sx * -16, sx * 16))
        ear.cube((sx * 2 - 1, 6.7, -5.7), (2, 2, 1), lambda f: (f.material(fur[1:5], grain=.5), f.front.__setitem__((slice(1, 2), slice(None)), [[f.pick(skin[1:4]) for _ in range(2)]])),
                 mirror=sx > 0, share='ear', inflate=.12)

    # the tail, and what it turns into. Three kinds of sugar; the renderer shows the one that grows where it came from
    def brush(tones):
        return lambda f: f.material(tones, grain=.8, fall=.7, streak=.6)
    tail = body.bone('tail', (0, 4.4, 4.8))
    tail.cube((-1, 3.4, 4.6), (2, 2, 5), brush(fur[1:6]))
    t2 = tail.bone('tail_2', (0, 4.4, 9.4))
    t2.cube((-1, 3.4, 9.2), (2, 2, 5), brush(fur[:5]), inflate=.16)
    t3 = t2.bone('tail_3', (0, 4.4, 14))
    t3.cube((-1, 3.4, 13.8), (2, 2, 4), brush(dark), inflate=.05)

    def fluff(tones):
        def paint(f):
            for a in f.all():
                h, w = a.shape[:2]
                m = riglib._smooth(f.rng, h, w, 3) * 1.1 + riglib._smooth(f.rng, h, w, 2) * .4
                for y in range(h):
                    for x in range(w):
                        k = 2.6 + m[y, x] + (.8 * (.5 - y / max(1, h)) if a is not f.top and a is not f.bottom else .7 if a is f.top else -.8)
                        a[y, x] = C(tones[int(np.clip(round(k), 0, 5))])
        return paint
    for flavor in ('pink', 'lilac', 'lemon'):
        tones = candy(flavor)
        tail.bone(f'{flavor}_1', (0, 4.4, 7.4)).cube((-2, 2.4, 5.4), (4, 4, 5), fluff(tones), inflate=-.1)
        b = t2.bone(f'{flavor}_2', (0, 4.6, 12))
        b.cube((-3, 1.9, 9), (6, 6, 6), fluff(tones), inflate=.1)
        b.cube((-2, 7.4, 10), (4, 1, 4), fluff(tones))
        b.cube((-4, 3, 10.4), (8, 4, 4), fluff(tones), inflate=-.1)
        t3.bone(f'{flavor}_3', (0, 4.6, 16)).cube((-2.5, 2.2, 14.2), (5, 5, 5), fluff(tones), inflate=-.06)

    # -------------------------------------------------------------------------------------------------- how it moves
    def sugar(a, *keys):
        """How much of the tail is cotton candy: 0 nothing, 3 everything. It begins at the tip and is eaten from the tip."""
        for k in (1, 2, 3):
            line = [(t, (v, v, v)) for t, v in ((t, min(1.0, max(0.0, p - (3 - k)))) for t, p in keys)]
            a.scale(f'pink_{k}', *line)
            for other in ('lilac', 'lemon'):                                              # the renderer gives them the size of the pink one, if it is their turn
                a.scale(f'{other}_{k}', (0, NONE), (a.length, NONE))

    def cling(a, long, down=False):
        """On a trunk, with the bark under its belly."""
        turn = 90 if down else -90
        a.rot('root', (0, (turn, 0, 0)), (long, (turn, 0, 0))).pos('root', (0, (0, 5, 4) if down else (0, 6, -4)), (long, (0, 5, 4) if down else (0, 6, -4)))              # head down it has the bark behind it
    SPREAD = {'web_r': (0, 0, 84), 'web_l': (0, 0, -84), 'leg_fr': (-14, 0, 78), 'leg_fl': (-14, 0, -78), 'leg_hr': (14, 0, 78), 'leg_hl': (14, 0, -78)}
    legs = ('leg_fr', 'leg_fl', 'leg_hr', 'leg_hl')

    def sit(a, long, *but):
        for bone, turn in (('body', (-58, 0, 0)), ('head', (52, 0, 0)), ('leg_fr', (24, 0, 0)), ('leg_fl', (24, 0, 0)), ('leg_hr', (58, 0, 0)), ('leg_hl', (58, 0, 0)), ('tail', (50, 0, 0))):
            if bone not in but:
                a.rot(bone, (0, turn), (long, turn))
        a.pos('body', (0, (0, .6, 0)), (long, (0, .6, 0)))

    a = r.anim('misc.idle', 3.0, True)
    a.wave('body', (1, 0, 0)).wave('tail', (4, 6, 0)).wave('tail_2', (5, 6, 0), phase=.15).wave('tail_3', (6, 8, 0), phase=.3).wave('head', (2, 0, 0), phase=.1)
    a.rot('ear_r', (0, NONE), (1.5, NONE), (1.6, (0, 30, 0)), (1.7, NONE), (1.8, (0, 24, 0)), (1.9, NONE), (3, NONE))
    sugar(a, (0, 0), (3, 0))

    a = r.anim('misc.climb', .4, True)
    cling(a, .4)
    for bone, phase in (('leg_fr', 0), ('leg_hl', .1), ('leg_fl', .5), ('leg_hr', .6)):
        a.wave(bone, (30, 0, 0), phase=phase)
    a.wave('body', (0, 8, 0)).wave('tail', (0, 10, 0), base=(-6, 0, 0), phase=.3).wave('tail_2', (0, 10, 0), phase=.45)
    sugar(a, (0, 0), (.4, 0))

    a = r.anim('misc.peer', 1.6, HOLD)                                                    # over its shoulder. How far is that? The hindquarters are ready before the head is
    cling(a, 1.6)
    a.rot('head', (0, NONE), (.2, (-50, 0, 0)), (.4, (-62, 52, 0)), (.68, (-62, 52, 0)), (.85, (-62, -52, 0)), (1.08, (-62, -52, 0)), (1.22, (-30, 0, 0)), (1.6, (-20, 0, 0)))
    a.rot('body', (0, NONE), (.4, (0, 14, 0)), (.68, (0, 14, 0)), (.85, (0, -14, 0)), (1.05, (0, -10, 0)), *[(1.1 + .08 * k, (0, 9 if k % 2 else -9, 0)) for k in range(5)], (1.55, (4, 0, 0)), (1.6, (4, 0, 0)))
    a.rot('tail', (0, NONE), (.5, (-16, 10, 0)), (1.0, (-10, -10, 0)), (1.6, (-30, 0, 0)))
    sugar(a, (0, 0), (1.6, 0))

    # off, over its shoulder, and open. It goes on looking to where the bark was; it is its body that lies the other way round in the air: on its back and then half round, which is the way a cat falls
    LEVEL = (-180, 0, 180)
    a = r.anim('misc.leap', .6, HOLD)
    a.rot('root', (0, (-90, 0, 0)), (.18, (-84, 0, 0)), (.6, LEVEL)).pos('root', (0, (0, 6, -4)), (.18, (0, 4.8, -4.4)), (.34, (0, 5.6, -1)), (.6, (0, 3, 0)))
    for bone, turn in SPREAD.items():
        a.rot(bone, (0, NONE), (.18, (-26 if 'h' in bone else 0, 0, 0)), (.26, NONE), (.5, tuple(v * 1.12 for v in turn)), (.6, turn))
    a.rot('head', (0, (-20, 0, 0)), (.3, (-26, 0, 0)), (.6, (-6, 0, 0))).rot('tail', (0, (-30, 0, 0)), (.18, (-40, 0, 0)), (.36, (22, 0, 0)), (.6, (4, 0, 0)))
    sugar(a, (0, 0), (.6, 0))

    a = r.anim('misc.glide', 3.0, HOLD)                                                   # and what is that in the air? It is sweet
    a.pos('root', (0, (0, 3, 0)), (3, (0, 3, 0))).rot('root', (0, LEVEL), (3, LEVEL))
    for bone, turn in SPREAD.items():
        sign = 1 if bone.endswith('r') else -1
        a.rot(bone, *[(t, tuple(v + (-sign * w if i == 2 and 'web' in bone else 0) for i, v in enumerate(turn))) for t, w in [(.15 * k, 4 * math.sin(k * 1.9)) for k in range(21)]])
    a.rot('body', *[(.3 * k, (2 * math.sin(k), 0, 5 * math.sin(k * .8))) for k in range(11)])
    a.rot('head', (0, (-6, 0, 0)), (1.0, (-10, 0, 0)), (1.3, (-6, 22, 0)), (1.7, (-6, 22, 0)), (2.0, (-10, 0, 0)), (3, (-10, 0, 0)))
    a.rot('tail', *[(.2 * k, (4 + 6 * math.sin(k * 1.2), 7 * math.sin(k * .9), 0)) for k in range(16)]).rot('tail_2', *[(.2 * k, (5 * math.sin(k * 1.2 - 1), 8 * math.sin(k * .9 - 1), 0)) for k in range(16)])
    sugar(a, (0, 0), (.12, 0), (.45, .9), (.55, 1.0), (.8, 1.9), (.9, 2), (1.15, 2.9), (1.25, 3), (3, 3))

    a = r.anim('misc.catch', 1.2, HOLD)                                                   # it stands up against the air, and has it: flat against the paper. It slides a little. Then it turns round on the bark, head down
    a.rot('root', (0, LEVEL), (.26, (-262, 0, 180)), (.34, (-273, 0, 180)), (.5, (-270, 0, 180)), (.74, (-270, 0, 180)), (1.12, (-270, 0, 0)), (1.2, (-270, 0, 0)))
    a.pos('root', (0, (0, 3, 0)), (.26, (0, 6.6, 3.6)), (.32, (0, 7, 4)), (.52, (0, 5.6, 4)), (.74, (0, 6, 4)), (1.12, (0, 5, 4)), (1.2, (0, 5, 4)))
    for bone, turn in SPREAD.items():
        ways = [(.78 + .09 * k, (24 * (1 if (k + ('l' in bone[-1]) + ('h' in bone)) % 2 else -1), 0, 0)) for k in range(4)] if 'leg' in bone else []
        a.rot(bone, (0, turn), (.26, tuple(v * 1.1 for v in turn)), (.48, tuple(v * .5 for v in turn)), (.7, NONE), *ways, (1.2, NONE))
    a.rot('tail', (0, NONE), (.24, (-34, 0, 0)), (.4, (18, 0, 0)), (.58, (-14, 0, 0)), (.74, (-6, 0, 0)), (.92, (-6, 26, 0)), (1.2, (-14, 0, 0))).rot('tail_2', (0, NONE), (.3, (-30, 0, 0)), (.48, (14, 0, 0)), (.74, NONE), (.95, (0, 22, 0)), (1.2, NONE))
    a.rot('head', (0, (-10, 0, 0)), (.3, NONE), (.72, NONE), (.9, (-16, -30, 0)), (1.2, (-30, 0, 0)))
    a.scale('body', (0, FULL), (.26, FULL), (.32, (1.14, .8, 1.06)), (.46, (.98, 1.05, 1)), (.6, FULL), (1.2, FULL))
    sugar(a, (0, 3), (1.2, 3))

    a = r.anim('misc.descend', .4, True)                                                  # head first
    cling(a, .4, True)
    for bone, phase in (('leg_fr', 0), ('leg_hl', .1), ('leg_fl', .5), ('leg_hr', .6)):
        a.wave(bone, (30, 0, 0), phase=phase)
    a.wave('body', (0, 6, 0)).wave('tail', (0, 5, 0), base=(-14, 0, 0), phase=.3).rot('head', (0, (-30, 0, 0)), (.4, (-30, 0, 0)))
    sugar(a, (0, 3), (.4, 3))

    HUG = {'tail': (64, 0, 0), 'tail_2': (58, 0, 0), 'tail_3': (46, 0, 0)}                 # up behind it, and over its head like a parasol

    a = r.anim('misc.admire', 3.0, HOLD)                                                  # it has always been a beautiful tail
    sit(a, 3.0, 'head', 'tail', 'leg_fr', 'leg_fl')
    for bone, turn in HUG.items():
        a.rot(bone, (0, NONE), (.5, tuple(v * 1.12 for v in turn)), (.7, turn), (3, turn))
    a.rot('head', (0, (52, 0, 0)), (.5, (52, 0, 0)), (.8, (22, 30, 0)), (1.3, (22, 30, 0)), (1.6, (22, -30, 0)), (2.1, (22, -30, 0)), (2.35, (36, 0, 0)), (3, (32, 0, 0)))
    a.rot('leg_fr', (0, (24, 0, 0)), (2.2, (24, 0, 0)), (2.45, (-20, -30, 0)), (3, (-20, -30, 0))).rot('leg_fl', (0, (24, 0, 0)), (2.2, (24, 0, 0)), (2.45, (-20, 30, 0)), (3, (-20, 30, 0)))
    a.rot('body', (0, (-58, 0, 0)), (2.3, (-58, 0, 0)), (2.5, (-68, 0, 0)), (3, (-66, 0, 0)))
    sugar(a, (0, 3), (3, 3))

    a = r.anim('misc.robbed', 3.6, HOLD)                                                  # was there something? No. And there? No. It feels lighter
    sit(a, 3.6, 'head', 'tail', 'body', 'leg_fr', 'leg_fl')
    a.rot('leg_fr', (0, (-20, -30, 0)), (.5, (-20, -30, 0)), (.75, (24, 0, 0)), (3.6, (24, 0, 0))).rot('leg_fl', (0, (-20, 30, 0)), (.5, (-20, 30, 0)), (.75, (24, 0, 0)), (3.6, (24, 0, 0)))
    bites = (.7, 1.5, 2.3)
    a.rot('body', (0, (-66, 0, 0)), *[k for t in bites for k in ((t, (-64, 0, 0)), (t + .08, (-57, 0, 0)), (t + .25, (-64, 0, 0)))], (3.6, (-58, 0, 0)))
    a.rot('head', (0, (32, 0, 0)), (.8, (32, 0, 0)), (.95, (36, 62, 0)), (1.3, (36, 62, 0)), (1.5, (34, 0, 0)), (1.62, (34, 0, 0)), (1.76, (36, -62, 0)), (2.15, (36, -62, 0)), (2.3, (34, 0, 0)), (2.45, (28, 0, 0)), (2.8, (28, 0, 0)), (3.05, (74, 0, 0)), (3.6, (74, 0, 0)))
    for bone, turn in HUG.items():
        a.rot(bone, (0, turn), (.65, turn), (.75, tuple(v * .78 for v in turn)), (.95, turn), (1.45, turn), (1.55, tuple(v * .78 for v in turn)), (1.75, turn), (2.25, turn), (2.35, tuple(v * .7 for v in turn)),
              (2.7, tuple(v * .5 for v in turn)), (3.05, (56, 0, 0) if bone == 'tail' else NONE), (3.6, (50, 0, 0) if bone == 'tail' else NONE))
    sugar(a, (0, 3), (.68, 3), (.76, 2), (1.48, 2), (1.56, 1), (2.28, 1), (2.36, 0), (3.6, 0))

    a = r.anim('misc.outraged', 1.6, HOLD)                                                # it says so
    sit(a, 1.6, 'head', 'leg_fr', 'leg_fl', 'tail', 'body')
    a.rot('body', (0, (-58, 0, 0)), (.15, (-76, 0, 0)), *[(.25 + .1 * k, (-76, 0, 6 if k % 2 else -6)) for k in range(10)], (1.35, (-58, 0, 0)), (1.6, NONE))
    a.rot('head', (0, (74, 0, 0)), (.2, (40, 40, 0)), (.65, (40, 40, 0)), (.8, (40, -40, 0)), (1.2, (40, -40, 0)), (1.6, NONE))
    for leg, sx in (('leg_fr', -1), ('leg_fl', 1)):
        a.rot(leg, (0, (24, 0, 0)), *[(.2 + .1 * k, (-60 if (k + (sx > 0)) % 2 else 10, 0, 0)) for k in range(11)], (1.6, NONE))
    a.rot('tail', (0, (50, 0, 0)), (.2, (66, 0, 0)), (.4, (40, 0, 0)), (.6, (58, 0, 0)), (.8, (40, 0, 0)), (1.0, (58, 0, 0)), (1.6, NONE))
    sugar(a, (0, 0), (1.6, 0))

    a = r.anim('misc.nibble', 3.6, HOLD)                                                  # the other one: a bite, and it has been looking at the sky all the time
    a.rot('head', (0, NONE), (.5, (-10, 0, 0)), (.68, (-34, 0, 0)), (.78, (-8, 0, 0)), (.9, (-44, 24, 0)), (1.3, (-44, 24, 0)), (1.42, (-10, 0, 0)), (1.5, (-34, 0, 0)), (1.6, (-8, 0, 0)), (1.72, (-44, -24, 0)), (2.12, (-44, -24, 0)),
          (2.22, (-10, 0, 0)), (2.3, (-34, 0, 0)), (2.4, (-6, 0, 0)), *[(2.5 + .08 * k, (-4 if k % 2 else 5, 0, 0)) for k in range(11)], (3.6, (0, 0, 0)))
    a.pos('body', (0, NONE), (.55, NONE), (.68, (0, .4, -1.6)), (.85, NONE), (1.4, NONE), (1.5, (0, .4, -1.6)), (1.66, NONE), (2.2, NONE), (2.3, (0, .4, -1.8)), (2.5, NONE), (3.6, NONE))
    a.wave('tail', (6, 10, 0), cycles=3, steps=6)
    sugar(a, (0, 0), (3.6, 0))

    a = r.anim('misc.innocent', 1.6, HOLD)
    a.rot('head', (0, NONE), (.12, (-42, 0, 0)), (.6, (-42, 30, 0)), (1.1, (-42, -30, 0)), (1.35, (-10, 0, 0)), (1.6, NONE)).rot('body', (0, NONE), (1.6, NONE))
    a.rot('ear_r', (0, NONE), (.15, (0, 0, -30)), (1.3, (0, 0, -30)), (1.6, NONE)).rot('ear_l', (0, NONE), (.15, (0, 0, 30)), (1.3, (0, 0, 30)), (1.6, NONE))
    sugar(a, (0, 0), (1.6, 0))

    a = r.anim('misc.treat', 3.0, HOLD)                                                   # nobody there. Then it eats its tail itself
    sit(a, 3.0, 'head', 'tail', 'leg_fr', 'leg_fl')
    for bone, turn in HUG.items():
        a.rot(bone, (0, turn), (.4, tuple(v * 1.35 for v in turn)), (2.6, tuple(v * 1.35 for v in turn)), (3, NONE))
    a.rot('head', (0, (32, 0, 0)), (.4, (2, 0, 0)), *[(.5 + .1 * k, (8 if k % 2 else -4, 0, 0)) for k in range(20)], (2.7, (52, 0, 0)), (3, (52, 0, 0)))
    for leg, sx in (('leg_fr', -1), ('leg_fl', 1)):
        a.rot(leg, (0, (-20, sx * 30, 0)), (.4, (-110, sx * 10, 0)), (2.6, (-110, sx * 10, 0)), (3, (24, 0, 0)))
    sugar(a, (0, 3), (.5, 3), (1.2, 2), (1.9, 1), (2.6, 0), (3, 0))
    return r


# ------------------------------------------------------------------------------------------------------------ carder
PLUM = ramp('#3e2b38', '#573d4d', '#704f61', '#896678', n=7)
WOOL = ramp('#6d6468', '#8a8083', '#a69a99', '#beb2ac', n=7)
FLAX = ramp('#b49f96', '#cdb9ab', '#e2d1c1', '#f0e4d6', n=7)
SUGAR = ramp('#a86f86', '#c78ea1', '#dfb1bd', '#f2d6da', n=6)
WOOD = ramp('#5b4a4c', '#75605d', '#8e776f', n=5)


def carder():
    r = Rig('carder', 64, seed=1213, visible=(3, 2))
    root = r.bone('root')

    def strands(tones, streak=1.3):
        """Combed, and combed again: every fiber lies the same way."""
        def paint(f):
            f.material(tones, grain=.45, fall=1.0, streak=streak)
        return paint

    for side, sx in SIDES:                                                                # long thin legs in stockings
        leg = root.bone(f'leg_{side}', (sx * 2, 15, 0))

        def stocking(f):
            f.material(WOOL[2:], grain=.5, fall=.6)
            for a in f.sides():
                for y in range(1, 14, 3):
                    a[y] = [mix(p, SUGAR[1], .45) for p in a[y]]
        leg.cube((sx * 2 - 1, 1, -1), (2, 14, 2), stocking, share='leg', inflate=-.06)
        leg.cube((sx * 2 - 1.5, 0, -2.6), (3, 2, 4), lambda f: f.material(PLUM[:4], grain=.5).frost(SUGAR[3:], .5, depth=1), share='clog')
    hips = root.bone('hips', (0, 16, 0))

    def skirt(f):
        f.material(PLUM[1:], grain=.5, fall=1.4, streak=.9)
        f.frost(SUGAR[2:], .55, depth=2)
        f.tatter(4)
    hips.cube((-4, 8, -2.5), (8, 10, 5), skirt, inflate=.3)

    def bib(f):
        f.material(FLAX[1:5], grain=.5, fall=1.2, streak=.5)
        for y in range(2, f.h - 2):
            f.front[y, 1] = f.front[y, f.w - 2] = mix(f.front[y, 1], PLUM[3], .28)
        for y in range(6, 10):                                                            # a pocket
            for x in range(1, 5):
                if y == 6 or x in (1, 4) or y == 9:
                    f.front[y, x] = mix(f.front[y, x], PLUM[2], .4)
        f.tatter(2)
    apron = hips.bone('apron', (0, 18, -2.8))
    apron.cube((-3, 5.6, -3.9), (6, 13, 1), bib)
    chest = hips.bone('chest', (0, 17.6, 0))

    def waistcoat(f):
        f.material(WOOL[:5], grain=.6, fall=.9)
        for y in range(f.h):
            f.front[y, 3] = mix(f.front[y, 3], PLUM[0], .55)
            if y % 3 == 1:
                f.front[y, 4] = C(FLAX[4])
        f.rows(f.h - 1, f.h, PLUM[1])
    chest.cube((-3.5, 17.8, -2), (7, 9, 4), waistcoat)

    def shawl(f):
        f.material(SUGAR[1:5], grain=.5, fall=.9)
        for a in f.sides():
            for x in range(a.shape[1]):
                if x % 2:
                    a[-1, x] = 0
                a[1, x] = mix(a[1, x], PLUM[3], .35 if x % 2 else .1)
    chest.cube((-5, 23.4, -2.8), (10, 4, 6), shawl)
    chest.cube((-1, 21.6, -3.4), (2, 3, 1), lambda f: f.material(SUGAR[1:4], grain=.6).tatter(1))      # knotted in front

    # the head: a bundle of flax on a stick, and what the hollows in it are nobody has asked
    head = chest.bone('head', (0, 27, 0))
    head.cube((-1, 26.4, -1), (2, 3, 2), lambda f: f.material(WOOD, grain=.7))

    def bundle(f):
        strands(FLAX[1:])(f)
        rows = ['......', '......', '......', '.o..o.', '.k..k.', '.k..k.', '.o..o.', '......']
        f.stamp('front', 0, 0, rows, {'k': PLUM[0], 'o': mix(FLAX[1], PLUM[1], .5)})
        f.front[4, 4] = mix(FLAX[2], PLUM[1], .35)                                        # a strand hangs over one of them
        f.front[3, 4] = f.pick(FLAX[4:])
    head.cube((-3, 28.6, -3), (6, 8, 6), bundle)

    def band(f):
        f.material(PLUM[2:6], grain=.5, fall=.2)
    head.cube((-3, 28.8, -3), (6, 1, 6), band, inflate=.3)
    head.cube((-2, 36.6, -2), (4, 1, 4), band)                                            # tied once more on top, and above that it stands apart like a sheaf
    wisp = head.bone('wisp', (0, 37.2, 0))
    wisp.cube((-1, 37.2, -1), (2, 4, 2), lambda f: (strands(FLAX[1:])(f), f.tatter(1)))
    for k, (x, z, lean, tall) in enumerate(((1, 0, 34, 5), (.7, .7, 44, 4), (0, 1, 30, 5), (-.7, .7, 46, 4), (-1, 0, 38, 5), (-.7, -.7, 40, 4), (0, -1, 36, 4), (.7, -.7, 48, 4))):
        stalk = wisp.bone(f'stalk_{k}', (x, 37.2, z), (-z * lean, 0, x * lean))
        stalk.cube((x - 1, 37, z - .5) if abs(z) > .8 else (x - .5, 37, z - 1) if abs(x) > .8 else (x - .5, 37, z - .5), (2, tall, 1) if abs(z) > .8 else (1, tall, 2) if abs(x) > .8 else (1, tall, 1),
                   lambda f: (strands(FLAX[2:])(f), f.tatter(2)))
    for side, sx in SIDES:                                                                # and it falls down on both sides, straight as rain
        lock = head.bone(f'lock_{side}', (sx * 3.2, 35, .5), (0, 0, sx * 5))
        lock.cube((sx * 3.5 - .5, 23.4, -1.5), (1, 12, 4), lambda f: (strands(FLAX[1:6], 1.6)(f), f.tatter(4)), mirror=sx > 0, share='lock')
    back = head.bone('lock_b', (0, 36, 3), (-4, 0, 0))
    back.cube((-3, 19, 2.8), (6, 17, 1), lambda f: (strands(FLAX[:6], 1.6)(f), f.tatter(5)))

    # the combs
    def paddle(f):
        f.material(WOOD, grain=.7, fall=.3)
        f.back[1:3] = [[mix(f.pick(WOOD), PLUM[1], .4) for _ in range(f.w)] for _ in range(2)]
        f.front[:] = [[mix(f.pick(PLUM[2:5]), WOOD[1], .35) for _ in range(f.w)] for _ in range(f.h)]
        f.frost(SUGAR[3:], .35, depth=1)
    for side, sx in SIDES:
        arm = chest.bone(f'arm_{side}', (sx * 4.8, 26, 0), (0, 0, sx * -7))
        arm.cube((sx * 4.8 - 1, 17, -1), (2, 10, 2), lambda f: f.material(WOOL[1:6], grain=.5, fall=.7), share='arm')
        fore = arm.bone(f'fore_{side}', (sx * 4.8, 17.6, 0), (-66, 0, 0))
        fore.cube((sx * 4.8 - 1, 9.6, -1), (2, 8, 2), lambda f: f.material(FLAX[:5], grain=.4, fall=.5).rows(0, 2, WOOL[2:5]), share='fore', inflate=-.12)
        comb = fore.bone(f'comb_{side}', (sx * 4.8, 10, 0), (0, sx * 78, 0))
        comb.cube((sx * 4.8 - .5, 5.4, -.5), (1, 5, 1), lambda f: f.material(WOOD, grain=.6), share='grip', inflate=.12)
        comb.cube((sx * 4.8 - 4, -2.4, -.5), (8, 8, 1), paddle, share='paddle')
        for i in range(4):
            for j in range(4):
                comb.cube((sx * 4.8 - 3.5 + 2 * i, -1.7 + 1.9 * j, -3), (1, 1, 3), lambda f: f.material(SUGAR[2:], grain=.5), share='tooth', inflate=-.2)
        if sx < 0:                                                                        # what it has wound up of you
            skein = comb.bone('skein', (sx * 4.8, 1.6, -1.6))
            skein.cube((sx * 4.8 - 3, -.4, -2.9), (6, 4, 3), lambda f: f.material(FLAX[3:] + SUGAR[3:5], grain=.9), inflate=.2)
            skein.cube((sx * 4.8 - 2, -.9, -3.5), (4, 5, 4), lambda f: f.material(FLAX[3:] + SUGAR[4:5], grain=.9))

    # -------------------------------------------------------------------------------------------------- how it moves
    def loose(a, cycles=1, amp=1.0):
        a.wave('wisp', (3 * amp, 0, 3 * amp), cycles=cycles)
        a.wave('lock_r', (2.5 * amp, 0, 0), phase=.1, cycles=cycles).wave('lock_l', (2.5 * amp, 0, 0), phase=.3, cycles=cycles).wave('lock_b', (3 * amp, 0, 0), phase=.5, cycles=cycles)

    def empty(a):
        a.scale('skein', (0, NONE), (a.length, NONE))

    a = r.anim('misc.idle', 4.0, True)                                                    # one comb over the other. There has been nothing between them for a long time
    a.wave('chest', (1.5, 0, 0)).wave('head', (2, 0, 3), phase=.2).wave('apron', (-2, 0, 0), phase=.4)
    a.rot('arm_r', *[(t, v) for t, v in ((0, (-14, 0, 0)), (.5, (-30, 0, 14)), (1.3, (6, 0, 14)), (1.8, (-14, 0, 0)), (2.4, (-30, 0, 14)), (3.2, (6, 0, 14)), (4, (-14, 0, 0)))])
    a.rot('arm_l', (0, (-12, 0, 0)), (.5, (-14, 0, -14)), (1.3, (-20, 0, -14)), (1.8, (-12, 0, 0)), (2.4, (-14, 0, -14)), (3.2, (-20, 0, -14)), (4, (-12, 0, 0)))
    loose(a)
    empty(a)

    a = r.anim('attack.comb', 1.3, HOLD)                                                  # both combs up, and drawn apart. One hears it a long way off
    a.rot('chest', (0, NONE), (.35, (-10, 0, 0)), (.95, (-14, 0, 0)), (1.3, (-18, 14, 0)))
    a.rot('head', (0, NONE), (.4, (12, 0, 0)), (.8, (12, 0, 24)), (1.3, (16, -14, 24)))
    a.rot('arm_r', (0, (-14, 0, 0)), (.4, (-104, 0, 20)), (.55, (-104, 0, 26)), (.95, (-112, 0, -16)), (1.3, (-128, 0, -8)))
    a.rot('arm_l', (0, (-12, 0, 0)), (.4, (-104, 0, -20)), (.55, (-104, 0, -26)), (.95, (-112, 0, 16)), (1.3, (-60, 0, 10)))
    a.rot('fore_r', (0, NONE), (.4, (20, 0, 0)), (1.3, (-10, 0, 0))).rot('fore_l', (0, NONE), (.4, (20, 0, 0)), (1.3, (10, 0, 0)))
    a.rot('leg_r', (0, NONE), (.9, NONE), (1.3, (-6, 0, 0))).rot('leg_l', (0, NONE), (.9, NONE), (1.3, (6, 0, 0)))
    loose(a, 2)
    empty(a)

    a = r.anim('attack.hook', .4, HOLD)                                                   # over, and into whatever stands there
    a.rot('chest', (0, (-18, 14, 0)), (.12, (26, -16, 0)), (.24, (30, -18, 0)), (.4, (-4, 0, 0)))
    a.rot('head', (0, (16, -14, 24)), (.12, (-14, 10, 0)), (.4, (-6, 0, 0)))
    a.rot('arm_r', (0, (-128, 0, -8)), (.12, (-58, 0, 6)), (.24, (-50, 0, 6)), (.4, (-52, 0, 4)))
    a.rot('arm_l', (0, (-60, 0, 10)), (.4, (-34, 0, -6))).rot('fore_r', (0, (-10, 0, 0)), (.12, (44, 0, 0)), (.24, (48, 0, 0)), (.4, (0, 0, 0))).rot('fore_l', (0, (10, 0, 0)), (.4, NONE))
    a.rot('leg_r', (0, (-6, 0, 0)), (.14, (-11, 0, 0)), (.4, (-14, 0, 0))).rot('leg_l', (0, (6, 0, 0)), (.14, (9, 0, 0)), (.4, (11, 0, 0)))
    a.pos('root', (0, NONE), (.14, (0, -1.2, 0)), (.4, (0, -.4, 0)))
    a.rot('lock_b', (0, NONE), (.14, (-24, 0, 0)), (.4, NONE)).rot('wisp', (0, NONE), (.12, (-16, 0, 0)), (.3, (10, 0, 0)), (.4, NONE))
    empty(a)

    a = r.anim('attack.wind', .8, True)                                                   # hand over hand. It leans back, as one does with a heavy fish
    a.rot('chest', *[(.1 * k, (-12 + 2 * math.sin(k * math.pi / 2), 8 * math.sin(k * math.pi / 4), 0)) for k in range(9)])
    a.rot('head', *[(.1 * k, (8, -8 * math.sin(k * math.pi / 4), 5 * math.sin(k * math.pi / 4))) for k in range(9)])
    for side, phase in (('r', 0), ('l', math.pi)):
        a.rot(f'arm_{side}', *[(.1 * k, (-44 - 26 * math.cos(k * math.pi / 4 + phase), 0, (1 if side == 'r' else -1) * 10)) for k in range(9)])
        a.rot(f'fore_{side}', *[(.1 * k, (6 - 34 * math.sin(k * math.pi / 4 + phase), 0, 0)) for k in range(9)])
    a.rot('leg_r', (0, (-22, 0, 0)), (.8, (-22, 0, 0))).rot('leg_l', (0, (16, 0, 0)), (.8, (16, 0, 0)))
    a.pos('root', (0, (0, -.6, 0)), (.8, (0, -.6, 0)))
    a.scale('skein', (0, (.7, .7, .7)), (.8, (.7, .7, .7)))                                    # the renderer lets it grow with what it has got
    a.rot('skein', *[(.1 * k, (0, 0, 0 if k == 8 else 45 * k)) for k in range(8)], (.799, (0, 0, 360)), (.8, NONE))
    loose(a)

    a = r.anim('attack.snap', .8, HOLD)                                                   # and suddenly nothing pulls against it
    a.rot('chest', (0, (-12, 0, 0)), (.14, (-34, 0, 0)), (.34, (-26, 0, 8)), (.6, (14, 0, 0)), (.8, NONE))
    a.rot('head', (0, (8, 0, 0)), (.14, (-26, 0, 0)), (.34, (-10, 0, 14)), (.6, (18, 0, 0)), (.8, NONE))
    a.rot('arm_r', (0, (-44, 0, 10)), (.14, (-130, 0, -34)), (.4, (-90, 0, -50)), (.8, (-14, 0, 0))).rot('arm_l', (0, (-44, 0, -10)), (.14, (-120, 0, 34)), (.4, (-90, 0, 50)), (.8, (-12, 0, 0)))
    a.rot('leg_r', (0, (-22, 0, 0)), (.16, (-34, 0, 0)), (.4, (10, 0, 0)), (.8, NONE)).rot('leg_l', (0, (16, 0, 0)), (.16, (12, 0, 0)), (.4, (-24, 0, 0)), (.8, NONE))
    a.pos('root', (0, (0, -.6, 0)), (.16, (0, 0, 2)), (.4, (0, 0, 3)), (.8, NONE))
    a.scale('skein', (0, FULL), (.2, (1.3, 1.3, 1.3)), (.26, NONE), (.8, NONE))
    loose(a, 2, 2)

    a = r.anim('attack.snarled', 2.5, HOLD)                                               # both combs have closed on each other. They are very good combs
    shut = lambda t, k=0.0: (t, (-46 + k, 0, 24))
    shut_l = lambda t, k=0.0: (t, (-46 + k, 0, -24))
    pulls = (.6, 1.1, 1.6)
    a.rot('chest', (0, (-4, 0, 0)), (.3, (18, 0, 0)), *[k for t in pulls for k in ((t, (18, 0, 0)), (t + .12, (-4, 0, 5)), (t + .3, (18, 0, 0)))], (2.1, (20, 0, 0)), (2.22, (-14, 0, 0)), (2.5, NONE))
    a.rot('head', (0, (-6, 0, 0)), (.3, (26, 0, 0)), *[k for t in pulls for k in ((t, (26, 0, 0)), (t + .12, (12, 0, -12)), (t + .3, (26, 0, 0)))], (2.1, (30, 0, 0)), (2.3, (-8, 0, 0)), (2.5, NONE))
    a.rot('arm_r', (0, (-52, 0, 4)), shut(.3), *[k for t in pulls for k in (shut(t), (t + .12, (-60, 0, 15)), shut(t + .3))], shut(2.1), (2.22, (-80, 0, -30)), (2.5, (-14, 0, 0)))
    a.rot('arm_l', (0, (-34, 0, -6)), shut_l(.3), *[k for t in pulls for k in (shut_l(t), (t + .12, (-60, 0, -15)), shut_l(t + .3))], shut_l(2.1), (2.22, (-80, 0, 30)), (2.5, (-12, 0, 0)))
    a.rot('leg_r', (0, (-16, 0, 0)), (.3, NONE), (2.5, NONE)).rot('leg_l', (0, (14, 0, 0)), (.3, NONE), (2.5, NONE))
    loose(a, 3, 1.4)
    empty(a)

    a = r.anim('attack.swipe', .7, HOLD)                                                  # the left one, across
    a.rot('chest', (0, NONE), (.22, (-4, -30, 0)), (.36, (10, 34, 0)), (.7, NONE)).rot('head', (0, NONE), (.22, (0, 22, 0)), (.36, (0, -26, 0)), (.7, NONE))
    a.rot('arm_l', (0, (-12, 0, 0)), (.22, (-86, 0, 46)), (.36, (-70, 0, -30)), (.7, (-12, 0, 0))).rot('arm_r', (0, (-14, 0, 0)), (.3, (6, 0, -12)), (.7, (-14, 0, 0)))
    a.rot('fore_l', (0, NONE), (.22, (10, 0, 0)), (.36, (46, 0, 0)), (.7, NONE))
    empty(a)
    return r


def carded_thread():
    """What it pulls out of somebody, for those who look at the scene without the game (Moblab): from the middle of the model, where they stand, five blocks along x to the combs. In the game OrchardLooks draws it."""
    r = Rig('carded_thread', 64, seed=17, visible=(3, 1))
    root = r.bone('root')
    tones = [FLAX[3:6], FLAX[2:5], SUGAR[2:5], SUGAR[3:]]
    paint = lambda k: lambda f: f.material(tones[k % 4], grain=.4)
    for coil in range(5):                                                                 # and a few times round them
        b = root.bone(f'coil_{coil}', (0, 12 + 1.7 * coil, 0), (4 * math.sin(coil * 2), 0, 5 * math.cos(coil * 1.7)))
        y = 12 + 1.7 * coil
        for k, (x, z, w, d) in enumerate(((-5.4, -3.5, 1, 7), (4.4, -3.5, 1, 7), (-5.4, -4.4, 11, 1), (-5.4, 3.4, 11, 1))):
            b.cube((x, y, z), (w, 1, d), paint(coil + k), inflate=-.2 - .01 * k)
    line = root.bone('line', (5, 14, 0))
    for k in range(13):
        line.cube((5 + 5 * k, 14 + .7 * k, -.5), (6, 1, 1), paint(k // 2), inflate=-.2, share=f'c{k // 2 % 4}', rot=(0, 0, -8), pivot=(5 + 5 * k, 14 + .7 * k, 0))
    r.anim('misc.idle', 1, True).wave('line', (0, 1.5, 0)).scale('root', (0, FULL), (1, FULL))
    a = r.anim('misc.wind', 3.0, HOLD)
    a.rot('root', (0, NONE), (3, NONE))
    for coil in range(5):
        t = .6 + .5 * (4 - coil)
        a.scale(f'coil_{coil}', (0, FULL), (t, FULL), (t + .02, NONE if coil else FULL), (3, NONE if coil else FULL))
    return r


def carding_comb():
    """One of the two, seen from its teeth."""
    rng = np.random.default_rng(88)
    out = np.zeros((16, 16, 4), np.uint8)
    pick = lambda tones: C(tones[int(rng.integers(len(tones)))])
    for k in range(5):                                                                    # the grip
        out[14 - k, 1 + k] = pick(WOOD[1:4])
        out[14 - k, 2 + k] = pick(WOOD[:3])
    for y in range(1, 11):
        for x in range(5, 15):
            u, v = (x - y) , (x + y)
            if abs(x - 9.5) + abs(y - 5.5) < 6.2:
                out[y, x] = pick(WOOD[2:5] if v < 14 else WOOD[:3] if v > 17 else WOOD[1:4])
    for y in range(2, 10):
        for x in range(6, 14):
            if (x + y) % 2 == 0 and x % 2 == 0 and abs(x - 9.5) + abs(y - 5.5) < 5:
                out[y, x] = C(SUGAR[5])
                out[y + 1, x] = C(SUGAR[2])
    out[4, 9] = out[5, 10] = out[6, 11] = C(FLAX[5])                                      # and there is still something in it
    out[5, 9] = out[6, 10] = C(FLAX[3])
    return Image.fromarray(out)


CREATURES = {
    'sugar_glider': dict(
        name='Sugar Glider', rig=sugar_glider,
        voice={'ambient': ('Sugar Glider chirps', loan('entity.bat.ambient', .25, .8), loan('entity.fox.sniff', .5, 1.8)), 'hurt': ('Sugar Glider hurts', loan('entity.fox.hurt', .5, 1.8)), 'death': ('Sugar Glider dies', loan('entity.fox.death', .5, 1.8))},
        sounds={'climb': ('Small claws climb', loan('block.bamboo_wood.step', .6, 1.6)), 'leap': ('Something leaps', loan('entity.goat.long_jump', .4, 1.7)), 'spin': ('Sugar is spun', loan('block.wool.place', .7, 1.4)),
                'catch': ('Something lands on paper', loan('block.bamboo_wood.hit', .8, 1.4)), 'nibble': ('Somebody nibbles', loan('entity.fox.eat', .7, 1.4)), 'scold': ('Sugar Glider scolds', loan('entity.fox.screech', .3, 1.9))},
        loot=[drop('cotton_candy_rips', 0, 2)],
        egg=('#a59899', [('#8b7e81', 5), ('#bbb0ae', 4)], ([
            '................', '.......d........', '.......d........', '.......d........', '................', '.....k...k......', '.....k...k......', '................', '.....ppppp......', '....ppnnppp.....',
            '....pppppp......', '................', '......ccc.......', '.....cclcc......', '......ccc.......', '................'], dict(d='#54464e', k='#1f171b', p='#e2d7cb', n='#7d565c', c='#e6a6c1', l='#f3c9da')))),
    'carder': dict(
        name='Carder', rig=carder,
        voice={'ambient': ('Carder hums', loan('entity.witch.ambient', .5, .55)), 'hurt': ('Carder groans', loan('entity.witch.hurt', .7, .6)), 'death': ('Carder has no knots left', loan('entity.witch.death', .8, .55), loan('block.wool.break', 1, .6))},
        sounds={'comb': ('Combs are drawn apart', loan('item.brush.brushing.generic', 1, .7), loan('item.armor.equip_chain', .5, 1.3)), 'swing': ('A comb is swung', loan('entity.player.attack.sweep', .7, .7)),
                'hook': ('A comb catches', loan('item.trident.hit', .5, .8), loan('block.wool.break', 1, 1.2)), 'wind': ('Thread is wound up', loan('entity.fishing_bobber.retrieve', .7, .7)), 'snap': ('A thread tears', loan('item.lead.break', 1, 1)),
                'twang': ('A thread twangs', loan('item.crossbow.quick_charge_1', .8, 1.5)), 'snarl': ('Combs catch in each other', loan('item.armor.equip_chain', 1, .7)), 'top': ('Somebody spins', loan('entity.breeze.whirl', .7, 1.3))},
        loot=[drop('cotton_candy_rips', 0, 3), drop('minecraft:string', 1, 3), drop('carding_comb', 1, 1, chance=.1)],
        egg=('#e2d1c1', [('#cdb9ab', 6), ('#f0e4d6', 5)], ([
            '................', '.......ff.......', '......pppp......', '.......ff.......', '................', '.....o...o......', '.....k...k......', '.....k...k......', '................', '...pppppppppp...', '....sssssssss...',
            '....s.s.s.s.s...', '................', '................', '................', '................'], dict(f='#f0e4d6', p='#573d4d', o='#a5948e', k='#3e2b38', s='#dfb1bd'))),
        spawns=(130, 1, 1), fear=8),
}
ITEMS = {'carding_comb': dict(name='Carding Comb', picture=carding_comb, desc='Combs a block of wool back into four pieces of string', handheld=True)}
WORDS = {'entity.frostbound.carded_thread': 'Carded Thread'}
SEEN = dict(id='spun_on_the_way', title='Spun on the Way', text='Watch a Sugar Glider arrive with more tail than it left with', icon='cotton_candy_rips')
TESTS = {'wild_orchard_glides': 900, 'wild_orchard_glides_no_line': 200, 'wild_orchard_one_tree': 200, 'wild_orchard_robbed': 1200, 'wild_orchard_tree_felled': 700, 'wild_orchard_spun': 500, 'wild_orchard_stands_still': 500,
         'wild_orchard_steps_aside': 400, 'wild_orchard_cut': 400, 'wild_orchard_friend': 400, 'wild_orchard_keys': 500, 'wild_orchard_dies': 400, 'wild_orchard_ledge': 500,
         'wild_orchard_admirer_hurt': 1200, 'wild_orchard_robbed_hurt': 1200, 'wild_orchard_thief_hurt': 1200, 'wild_orchard_by_hand': 1200, 'wild_orchard_stem_cut': 700}


def make():
    """The thread for the scenes in Moblab, and what one makes with the comb: it stays in the grid."""
    carded_thread().bake().export(ASSETS)
    write(f'{DATA}/frostbound/recipe/string_from_carding.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': ['frostbound:carding_comb', '#minecraft:wool'],
                                                               'result': {'id': 'minecraft:string', 'count': 4}})
