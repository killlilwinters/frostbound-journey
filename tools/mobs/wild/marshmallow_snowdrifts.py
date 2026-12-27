"""marshmallow_snowdrifts: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py.

A bear that toasts marshmallows at other people's fires, and the story that was told at one of them. All thirty-one who told it went home singing. The story stayed: nobody had finished it."""
import math

from wildkit import *

LAND = 'marshmallow_snowdrifts'
HOLD = 'hold_on_last_frame'
NONE, WHOLE = (0, 0, 0), (1, 1, 1)


def always(a, bone, size):
    """The same size from beginning to end."""
    return a.scale(bone, (0, size), (a.length, size))


def matrix(r, bone, pose):
    """Where a bone is in a pose, as riglib draws it."""
    b = r.by_name[bone]
    m = matrix(r, b.parent, pose) if b.parent else np.eye(4)
    p = tuple(pose.get(bone, ())) + (0,) * 6
    return m @ riglib._trans(p[3:6]) @ riglib._around(b.pivot, [b.rot[i] + p[i] for i in range(3)])


# ----------------------------------------------------------------------------------------------------- mallow bear
MALLOW = ramp('#cdbfb6', '#e3d8cf', '#f1e9e1', '#faf5ef', n=7)
TOAST = ramp('#94602f', '#b8803f', '#d29f62', '#e6c493', n=7)
CHAR = ramp('#17110e', '#2a201b', '#42332a', n=4)
SEAT = {'body': (-58, 0, 0, 0, -3, 0), 'neck': (52, 0, 0), 'head': (4, 0, 0), 'leg_hr': (-83, 17, 0, 0, -4.4, 1), 'leg_hl': (-83, -17, 0, 0, -4.4, 1), 'leg_fr': (-4, 0, 0), 'leg_fl': (30, 0, 14)}
STICK = 23                                                                                # from the paw to the middle of what is on it
FIRE = (0, 14, -31)                                                                       # over the fire, if it sits two blocks away from it


def toasted(f, deep=.5, over=True):
    """Marshmallow all round, and brown where the fire has been: on what is uppermost, with a soft edge, and nowhere evenly."""
    f.material(MALLOW, grain=.7, fall=1.0)
    lie = riglib._smooth(f.rng, f.d, f.w, 3)
    for y in range(f.d):
        for x in range(f.w):
            how = min(1, max(0, .72 + lie[y, x] * .32)) if over else 0
            f.top[y, x] = mix(f.top[y, x], f.pick(TOAST[2:6]), how)
            if over and lie[y, x] > .9:
                f.top[y, x] = mix(f.top[y, x], TOAST[0], .55)
    lie = riglib._smooth(f.rng, f.d, f.w, 3)
    f.bottom[:] = [[mix(MALLOW[-1], MALLOW[-3], min(1, max(0, .4 + lie[y, x] * .3))) for x in range(f.w)] for y in range(f.d)]      # when it sits this is its belly, and one sees it
    if over:
        for side in f.sides():
            edge = riglib._smooth(f.rng, 1, side.shape[1], 3)[0]
            for x in range(side.shape[1]):
                for y in range(side.shape[0]):
                    how = deep - y / max(4, f.h) + edge[x] * .12
                    if how > 0:
                        side[y, x] = mix(side[y, x], f.pick(TOAST[3:]), min(.85, how * 2.1))


def plain(f):
    toasted(f, over=False)


def mallow_bear():
    r = Rig('mallow_bear', 128, seed=1501, visible=(4, 3))
    root = r.bone('root')
    body = root.bone('body', (0, 8, 7))
    body.cube((-8, 5, -1), (16, 14, 13), lambda f: toasted(f, .55))
    body.cube((-7, 5.6, -11), (14, 12, 11), lambda f: toasted(f, .5))

    def bib(f):
        """The breast is the softest of it."""
        f.material(MALLOW[2:], grain=.6, fall=.8)
    body.cube((-5, 5, -12), (10, 8, 1), bib)
    body.bone('tail', (0, 14, 12), (-14, 0, 0)).cube((-2, 12, 11.4), (4, 4, 3), lambda f: toasted(f, .4))
    head = body.bone('neck', (0, 13, -10.5)).bone('head')

    def face(f):
        toasted(f, .42)
        for x in (1, 8):                                                                  # small, dark, far apart
            f.front[3, x] = C('#2a1c15')
            f.front[4, x] = C('#38271d')
        for x in (2, 7):
            f.front[4, x] = mix(f.front[4, x], MALLOW[1], .5)
    head.cube((-5, 9.4, -18), (10, 9, 8), face)

    def muzzle(f):
        f.material(MALLOW[3:], grain=.5, fall=.7)
        f.front[0, 1:4] = [C('#4a3226'), C('#59402f'), C('#4a3226')]
        f.front[1, 2] = C('#3c281f')
        f.front[2, 2] = mix(MALLOW[1], TOAST[1], .4)
        f.top[-1, 1:4] = C('#59402f')
        f.top[:-1] = [[mix(f.pick(MALLOW[3:]), TOAST[4], .35) for _ in range(f.w)] for _ in range(f.d - 1)]
    head.cube((-2.5, 9.9, -21), (5, 4, 3), muzzle)
    jaw = head.bone('jaw', (0, 10.2, -18))
    jaw.cube((-2, 9.1, -20.4), (4, 1, 3), lambda f: f.material(MALLOW[1:5], grain=.5))
    for side, sx in (('r', -1), ('l', 1)):
        def ear(f):
            f.material(TOAST[2:6], grain=.7, fall=.6)
            f.front[1:, 1:-1] = [[mix(f.pick(MALLOW[2:5]), '#d8a99a', .45) for _ in range(f.w - 2)] for _ in range(f.h - 1)]
        head.bone(f'ear_{side}', (sx * 4, 17.6, -14)).cube((sx * 4 - 2, 16.8, -14.5), (4, 3, 2), ear, mirror=sx > 0, share='ear')

        def paw(f):
            plain(f)
            for x in range(1, f.w, 2):                                                   # toes, only just
                f.front[-1, x] = mix(f.front[-1, x], TOAST[1], .4)
            f.bottom[1:-1, 1:-1] = [[mix(f.pick(MALLOW[1:3]), '#b98a78', .5) for _ in range(f.w - 2)] for _ in range(f.d - 2)]
        fore = body.bone(f'leg_f{side}', (sx * 4.8, 9.5, -7.5))
        fore.cube((sx * 4.8 - 2.5, 0, -10), (5, 10, 5), paw, mirror=sx > 0, share='fore', inflate=.06)
        hind = root.bone(f'leg_h{side}', (sx * 5, 8, 7))
        hind.cube((sx * 5 - 3, 0, 3.6), (6, 9, 7), paw, mirror=sx > 0, share='hind', inflate=.04)

    # a stick from under the next pine, and what is on it. The paw holds it in the middle of itself
    stick = r.by_name['leg_fr'].bone('stick', (-4.8, 1.6, -7.5))
    slide = stick.bone('slide', (-4.8, 1.6, -7.5))
    spin = slide.bone('spin', (-4.8, 1.6, -7.5))
    spin.cube((-5.3, 1.1, -7.5 - STICK - 3), (1, 1, STICK + 5), lambda f: f.material(ramp('#4c3727', '#6b4f38', '#866748', n=5), grain=.9, fall=.4), inflate=-.12)
    tip = (-4.8, 1.6, -7.5 - STICK)

    def puff(pal, spots=None):
        def paint(f):
            f.material(pal, grain=.6, fall=.5)
            if spots:
                f.speckle(spots, .16)
        return paint
    for name, paint, size in (('white', puff(MALLOW[3:]), 0), ('gold', puff(TOAST[4:], [MALLOW[4], TOAST[3]]), .05), ('brown', puff(TOAST[1:5], [TOAST[0], TOAST[5]]), .1), ('black', puff(CHAR, ['#5a463a', '#120d0b']), -.25)):
        spin.bone(name, tip).cube((tip[0] - 2, tip[1] - 2, tip[2] - 2), (4, 4, 4), paint, inflate=size)
    flame = slide.bone('flame', tip)

    def fire(f):
        for a in (f.front, f.back):
            for x, high in enumerate((3, 6, 8, 7, 4)):
                for y in range(high):
                    row = f.h - 1 - y
                    a[row, x] = C('#ffe9a0' if y < high * .35 else '#fbb040' if y < high * .7 else '#e0702c')
        f.glow_all()
    for k in range(2):
        flame.bone(f'tongue_{k}', tip, (0, 45 + 90 * k, 0)).cube((tip[0] - 2.5, tip[1] - 1.5, tip[2] + .01), (5, 8, 0), fire, share='tongue')
    moves_of_the_bear(r)
    return r


def moves_of_the_bear(r):
    THINGS = ('white', 'gold', 'brown', 'black')

    def aim(pose, target, slide=0):
        """How the stick has to be turned in the paw so that what is on it is at this place; and how far it has to be pushed through the paw for that."""
        hand = matrix(r, 'leg_fr', pose)
        at = (hand @ np.array([*r.by_name['stick'].pivot, 1]))[:3]
        to = np.array(target, float) - at
        far = np.linalg.norm(to)
        d = hand[:3, :3].T @ (to / far)
        return (math.degrees(math.asin(-d[1])), math.degrees(math.atan2(-d[0], -d[2])), 0), (0, 0, STICK - far)

    def act(name, long, shown=None, loop=HOLD):
        a = r.anim(name, long, loop)
        for t in THINGS:
            if shown is None or t != shown:
                always(a, t, NONE)
        always(a, 'flame', NONE)
        if shown is None:
            always(a, 'stick', NONE)
        return a

    def play(a, keys):
        """Whole poses at their times; the stick is aimed anew in each of them. (time, what differs from sitting, where the tip is)"""
        tracks = {}
        last = {}
        for t, change, target in keys:
            pose = {**SEAT, **change}
            if target is not None:
                last['stick'], last['slide'] = aim(pose, target)
            for b, p in pose.items():
                p = tuple(p) + (0,) * (6 - len(p))
                tracks.setdefault(b, []).append((t, p[:3], p[3:]))
            if last:
                tracks.setdefault('stick', []).append((t, last['stick'], NONE))
                tracks.setdefault('slide', []).append((t, NONE, last['slide']))
        for b, rows in tracks.items():
            a.rot(b, *[(t, rot) for t, rot, _ in rows])
            if any(any(p) for _, _, p in rows):
                a.pos(b, *[(t, p) for t, _, p in rows])
        return a

    a = act('misc.idle', 4.0, loop=True)
    a.wave('body', (.8, 0, 0)).wave('head', (1.6, 0, 1.2), phase=.15).wave('tail', (4, 0, 0), cycles=2)
    a.rot('ear_r', (0, NONE), (2.4, NONE), (2.5, (-16, 0, 0)), (2.65, NONE), (4, NONE))

    # it lets itself down backward, slowly, and then all at once
    a = act('misc.sit', 1.5)
    mid = {b: tuple(v * .35 for v in p) for b, p in SEAT.items()}
    for b, p in SEAT.items():
        p, m = tuple(p) + (0,) * (6 - len(p)), tuple(mid[b]) + (0,) * (6 - len(p))
        over = tuple(v * 1.08 for v in p[:3])
        a.rot(b, (0, NONE), (.55, m[:3]), (.85, over), (1.0, tuple(v * .95 for v in p[:3])), (1.15, p[:3]), (1.5, p[:3]))
        a.pos(b, (0, NONE), (.55, m[3:]), (.85, p[3:]), (.95, (p[3], p[4] + (1.2 if b == 'body' else 0), p[5])), (1.08, p[3:]), (1.5, p[3:]))
    a.scale('body', (0, WHOLE), (.8, WHOLE), (.9, (1.07, .95, 1.03)), (1.05, (.98, 1.02, 1)), (1.2, WHOLE), (1.5, WHOLE))

    SIDE, NEAR = (-15, 13, -10), (-1, 19, -17)
    REACH = {'leg_fr': (-6, 0, 0)}
    # the stick out of the snow beside it, a marshmallow from behind its back, and one on the other
    a = act('misc.ready', 1.6, 'white')
    play(a, [(0, {}, (-14, 3, -12)), (.3, {'leg_fr': (52, 0, 26), 'body': (-52, 0, 9, 0, -3, 0), 'head': (0, 34, 0)}, (-17, 2, -13)), (.45, {'leg_fr': (50, 0, 26), 'body': (-52, 0, 9, 0, -3, 0), 'head': (0, 34, 0)}, (-17, 2, -13)),
             (.8, {'leg_fr': (-4, 0, 16), 'leg_fl': (64, 0, -20), 'head': (4, -20, 0)}, (-2, 19, -25)), (1.0, {'leg_fr': (-4, 0, 6), 'leg_fl': (-24, 16, -8), 'head': (0, 0, 0)}, (1, 20, -23)),
             (1.12, {'leg_fr': (2, 0, 6), 'leg_fl': (-26, 24, -8), 'head': (4, 0, 0)}, (1, 20, -21)), (1.3, {'leg_fr': (-6, 0, 0), 'leg_fl': (6, 0, 6)}, (0, 17, -27)), (1.6, REACH, FIRE)])
    a.scale('stick', (0, NONE), (.38, NONE), (.42, WHOLE), (1.6, WHOLE)).scale('white', (0, NONE), (1.05, NONE), (1.1, (1.25, 1.25, .7)), (1.22, WHOLE), (1.6, WHOLE))

    def turning(a, stops, full):
        """The stick goes round. The bear counts."""
        a.rot('spin', *[(t, (0, 0, full * t / a.length)) for t in stops])

    def breathe(a, base=(-58, 0, 0)):
        a.wave('body', (1.0, 0, 0), base=base, cycles=2, steps=6)
        a.pos('body', (0, SEAT['body'][3:]), (a.length, SEAT['body'][3:]))

    # white, cream, gold. It has never once looked away. Now it does, only for a moment, because somebody is there
    a = act('misc.toast', 4.0)
    play(a, [(0, REACH, FIRE), (.8, {**REACH, 'head': (8, 0, 0)}, (0, 14.3, -31)), (1.6, {**REACH, 'head': (12, 0, 5)}, FIRE), (2.4, {**REACH, 'head': (14, 0, -4)}, (0, 13.7, -31)), (2.7, {**REACH, 'head': (12, 0, 0)}, FIRE),
             (2.95, {**REACH, 'head': (-6, -48, 0)}, FIRE), (4, {**REACH, 'head': (-6, -52, 6)}, (0, 13, -31))])
    turning(a, [0, 1, 2, 2.8, 4], 500)
    a.scale('white', (0, WHOLE), (1.25, WHOLE), (1.3, NONE), (4, NONE)).scale('gold', (0, NONE), (1.24, NONE), (1.28, WHOLE), (2.5, WHOLE), (2.55, NONE), (4, NONE)).scale('brown', (0, NONE), (2.49, NONE), (2.53, WHOLE), (4, WHOLE))
    a.scale('flame', (0, NONE), (3.2, NONE), (3.3, (.5, .4, .5)), (3.5, (.7, .8, .7)), (3.6, (.6, .65, .6)), (3.8, (1, 1.05, 1)), (4, (.95, .95, .95)))
    always(a, 'stick', WHOLE)

    def flicker(a, start=0, end=None, size=1.0):
        end = end if end is not None else a.length
        keys, t, k = [], start, 0
        while t < end:
            keys.append((t, (size * (1, .92, 1.05)[k % 3], size * (1, 1.16, .88, 1.08)[k % 4], size * (1, .92, 1.05)[k % 3])))
            t, k = t + .13, k + 1
        return keys

    # it turns back. It looks at that. It goes on looking at that
    a = act('misc.alight', 2.0)
    play(a, [(0, {**REACH, 'head': (-6, -52, 6)}, (0, 13, -31)), (.35, {**REACH, 'head': (4, 0, 0)}, FIRE), (.5, {**REACH, 'head': (-4, 0, 0), 'leg_fl': (12, 0, 20)}, (0, 15, -31)), (1.55, {**REACH, 'head': (-4, 0, 0), 'leg_fl': (12, 0, 20)}, (0, 15, -31)),
             (1.75, {**REACH, 'head': (-4, 0, 13)}, (0, 15, -30)), (2, {'leg_fr': (-14, 0, 4), 'head': (-2, 0, 4)}, (-1, 18, -24))])
    a.scale('brown', (0, WHOLE), (1.0, WHOLE), (1.05, NONE), (2, NONE)).scale('black', (0, NONE), (.99, NONE), (1.03, WHOLE), (2, WHOLE))
    a.scale('flame', *flicker(a), (2, (1.1, 1.1, 1.1)))
    always(a, 'stick', WHOLE)
    a.rot('ear_r', (0, NONE), (.4, NONE), (.55, (-24, 0, 0)), (1.7, (-20, 0, 0)), (2, NONE)).rot('ear_l', (0, NONE), (.4, NONE), (.55, (-24, 0, 0)), (1.7, (-20, 0, 0)), (2, NONE))

    # once, which feeds it; and once with everything there is
    a = act('misc.blow', 2.0, 'black')
    play(a, [(0, {'leg_fr': (-14, 0, 4), 'head': (-2, 0, 4)}, (-1, 18, -24)), (.3, {'leg_fr': (-14, 0, 4), 'head': (-10, 0, 0), 'body': (-62, 0, 0, 0, -3, 0)}, NEAR), (.45, {'leg_fr': (-14, 0, 4), 'head': (8, 0, 0), 'body': (-54, 0, 0, 0, -3, 0)}, (-1, 18.6, -19)),
             (.7, {'leg_fr': (-14, 0, 4), 'head': (0, 0, 0)}, NEAR), (1.2, {'leg_fr': (-10, 0, 4), 'head': (-18, 0, 0), 'body': (-68, 0, 0, 0, -3, 0)}, (-1, 19, -18)), (1.35, {'leg_fr': (-14, 0, 4), 'head': (12, 0, 0), 'body': (-49, 0, 0, 0, -3, 0)}, (-1, 17, -21)),
             (1.65, {'leg_fr': (-14, 0, 4), 'head': (12, 0, 0), 'body': (-50, 0, 0, 0, -3, 0)}, (-1, 17, -21)), (2, {'leg_fr': (-14, 0, 4), 'head': (2, 0, 0)}, (-1, 19, -19))])
    a.scale('body', (0, WHOLE), (.3, (1.03, 1.02, 1.03)), (.45, WHOLE), (.7, WHOLE), (1.2, (1.1, 1.05, 1.08)), (1.4, (.97, .99, .97)), (1.7, WHOLE), (2, WHOLE))
    a.scale('flame', *flicker(a, 0, .42), (.5, (1.5, 1.6, 1.5)), *flicker(a, .7, 1.3, 1.25), (1.42, (.6, .3, .6)), (1.5, NONE), (2, NONE))
    always(a, 'stick', WHOLE)
    a.rot('jaw', (0, NONE), (.25, (10, 0, 0)), (.42, (16, 0, 0)), (.6, NONE), (1.1, (12, 0, 0)), (1.35, (20, 0, 0)), (1.65, (14, 0, 0)), (1.8, NONE), (2, NONE))

    # one side of it. The other side of it
    a = act('misc.regard', 1.5, 'black')
    HELD = {'leg_fr': (-14, 0, 4)}
    play(a, [(0, {**HELD, 'head': (2, 0, 0)}, (-1, 19, -19)), (.25, {**HELD, 'head': (0, 0, 15)}, (-1, 20, -19)), (.6, {**HELD, 'head': (0, 0, 15)}, (-1, 20, -19)), (.8, {**HELD, 'head': (0, 0, -15)}, (-1, 20, -19)), (1.1, {**HELD, 'head': (0, 0, -15)}, (-1, 20, -19)),
             (1.3, {**HELD, 'head': (10, 0, 0), 'body': (-54, 0, 0, 0, -3.4, 0)}, (-1, 19, -19)), (1.5, {**HELD, 'head': (4, 0, 0)}, (-1, 19, -18))])
    a.rot('spin', (0, NONE), (.65, NONE), (.9, (0, 0, 180)), (1.5, (0, 0, 180)))
    always(a, 'stick', WHOLE)

    # all the same
    a = act('misc.eat', 2.2, 'black')
    play(a, [(0, {**HELD, 'head': (4, 0, 0)}, (-1, 19, -18)), (.25, {'leg_fr': (-20, 0, 26), 'head': (-4, 0, 0)}, (0, 19.4, -11.5)), (.4, {'leg_fr': (-20, 0, 30), 'head': (4, 0, 0)}, (0, 19, -10)), (.6, {'leg_fr': (-10, 0, 44), 'head': (2, 14, 0)}, (-9, 18, -12)),
             (.9, {'leg_fr': (10, 0, 30), 'head': (2, 0, 0)}, (-16, 8, -14)), (1.7, {'leg_fr': (10, 0, 30), 'head': (2, 0, 0)}, (-16, 6, -14)), (1.95, {'leg_fr': (10, 0, 26), 'head': (12, 0, 0)}, (-16, 4, -14)), (2.2, {'leg_fr': (6, 0, 20)}, (-16, 3, -14))])
    a.scale('black', (0, WHOLE), (.42, WHOLE), (.46, NONE), (2.2, NONE)).scale('stick', (0, WHOLE), (1.9, WHOLE), (2.05, NONE), (2.2, NONE))
    chew = [(.5, NONE)]
    for k in range(6):
        chew += [(.62 + .2 * k, (17, 0, 0)), (.72 + .2 * k, NONE)]
    a.rot('jaw', (0, NONE), (.22, (30, 0, 0)), (.38, (26, 0, 0)), *chew, (2.2, NONE))

    # and up again, the way a hill would get up
    a = act('misc.up', 1.2)
    for b, p in SEAT.items():
        p = tuple(p) + (0,) * (6 - len(p))
        a.rot(b, (0, p[:3]), (.3, tuple(v * 1.06 for v in p[:3])), (.85, tuple(v * -.05 for v in p[:3])), (1.2, NONE)).pos(b, (0, p[3:]), (.3, p[3:]), (.85, NONE), (1.2, NONE))

    # for somebody else it does not look away, not even once
    a = act('misc.tend', 4.0)
    play(a, [(0, REACH, FIRE), (.8, {**REACH, 'head': (10, 0, 0)}, (0, 15, -31)), (1.6, {**REACH, 'head': (16, 0, 6)}, (0, 15.6, -31)), (2.4, {**REACH, 'head': (16, 0, -6)}, (0, 15, -31)), (3.2, {**REACH, 'head': (16, 0, 3)}, (0, 15.6, -31)), (4, {**REACH, 'head': (10, 0, 0)}, (0, 16, -30))])
    turning(a, [0, 1, 2, 3, 4], 720)
    a.scale('white', (0, WHOLE), (1.6, WHOLE), (1.65, NONE), (4, NONE)).scale('gold', (0, NONE), (1.59, NONE), (1.63, WHOLE), (4, WHOLE))
    always(a, 'stick', WHOLE)
    # there
    a = act('misc.offer', 2.4)
    OUT = {'leg_fr': (-12, 0, 40), 'head': (0, 40, 0), 'body': (-56, 0, 5, 0, -3, 0)}
    play(a, [(0, {**REACH, 'head': (10, 0, 0)}, (0, 16, -30)), (.4, {'leg_fr': (-14, 0, 6), 'head': (4, 0, 0)}, (-1, 20, -21)), (.6, {'leg_fr': (-14, 0, 6), 'head': (6, 0, 10)}, (-1, 20, -20)), (1.0, OUT, (-26, 15, -16)), (1.5, OUT, (-26, 15.4, -16)),
             (1.75, {**OUT, 'head': (12, 40, 0)}, (-25, 13, -16)), (2.0, {'leg_fr': (10, 0, 26), 'head': (-4, 40, 0)}, (-18, 5, -14)), (2.4, {'leg_fr': (6, 0, 20)}, (-16, 3, -14))])
    a.scale('gold', (0, WHOLE), (1.3, WHOLE), (1.36, NONE), (2.4, NONE)).scale('stick', (0, WHOLE), (2.1, WHOLE), (2.25, NONE), (2.4, NONE))



# ----------------------------------------------------------------------------------------------------- the tall tale
SMOKE = ramp('#29262f', '#3a3642', '#4e4957', '#67616f', n=7)
ASH = ramp('#77727e', '#a09ba5', '#cbc7cd', n=5)
COAL = ramp('#121013', '#221e22', '#3a3438', n=4)
TELLINGS = 7                                                                              # so many times it has been told: so many coats it wears, one out of the other, and so many pieces has an arm
STEP = 7.5                                                                                # how far each of them comes out of the one before when it is at its tallest. As in TallTale.java
DRAG = 52                                                                                 # as long as it is small its arms are much too long, and trail behind it


def scribbled(f, dark=0, thin=235):
    """Smoke that froze where it stood, put down in strokes, as one draws with the end of a burnt stick."""
    f.material(SMOKE[max(0, 1 - dark):6 - dark], grain=.85, fall=.8, streak=.75)
    for side in f.sides():
        h, w = side.shape[:2]
        for _ in range(max(1, w // 3)):                                                   # a stroke that has gone wrong, beside the others
            x, y, lean = int(f.rng.integers(0, w)), int(f.rng.integers(0, max(1, h // 2))), int(f.rng.integers(-1, 2))
            for k in range(int(f.rng.integers(3, 6))):
                if y + k < h:
                    xx = min(w - 1, max(0, x + (lean if k > 2 else 0)))
                    side[y + k, xx] = mix(side[y + k, xx], SMOKE[6], .5)
    f.alpha(thin)


def frayed(f, rime=True, deep=3, dark=0):
    scribbled(f, dark)
    f.tatter(deep)
    for side in f.sides():                                                                # it thins out toward the hem
        for y in range(max(0, f.h - 4), f.h):
            side[y, :, 3] = np.where(side[y, :, 3] > 0, (225, 205, 175, 140)[y - max(0, f.h - 4)], 0)
        if rime:
            lie = riglib._smooth(f.rng, 1, side.shape[1], 2)[0]
            for x in range(side.shape[1]):
                side[0, x] = (*mix(side[0, x], f.pick(ASH[1:4]), min(.5, max(.0, .2 + lie[x] * .3)))[:3], 235)
    if rime:
        f.top[:] = [[(*mix(f.pick(SMOKE[2:5]), f.pick(ASH[1:4]), .3)[:3], 235) for _ in range(f.w)] for _ in range(f.d)]
    f.bottom[:] = 0


def rising(f):
    """And at the top it is still smoke."""
    f.material(SMOKE[2:6], grain=.5, fall=-.5, streak=.5)
    for side in f.sides():
        h = side.shape[0]
        for y in range(h):
            side[y, :, 3] = int(90 + 140 * y / max(1, h - 1))
        for x in range(side.shape[1]):
            side[:int(f.rng.integers(0, 3)), x, 3] = 0
    f.top[:] = 0
    f.bottom[:] = 0


def tall_tale():
    """Drawn small. Everything else is that its pieces come out of one another."""
    r = Rig('tall_tale', 64, seed=1511, visible=(5, 6))
    root = r.bone('root')
    at, last = 0, root
    for k, (w, d) in enumerate(((11, 9), (10, 8), (10, 7), (8, 7), (9, 6), (7, 5), (6, 5))):
        seg = last.bone(f'told_{k}', (0, at + 1, 0), ((0, 0, 0), (0, 5, 1.5), (0, -7, -2), (0, 6, 1), (0, 4, 2.5), (0, -9, -3), (0, 3, 1))[k])
        if k % 2:                                                                         # nobody agreed how wide it was
            seg.cube((-w / 2 + .5, at, -d / 2), (w - 1, 10, d), lambda f: frayed(f, deep=4))
        else:
            seg.cube((-w / 2, at, -d / 2), (w, 10, d), lambda f: frayed(f, deep=4 if k else 1, rime=k == 6))
        for sx, sz, long, out in (((1, .3, 9, 13), (-1, -.4, 7, 17)), ((-1, .5, 8, 15), (1, -.2, 6, 21)))[k % 2]:                      # and where it was told badly, a strand has come loose
            if 0 < k < 6:
                seg.cube((sx * (w / 2 - .4) - .5, at + 9 - long, sz * d - 1.5), (1, long, 3), lambda f: frayed(f, deep=5, rime=False, dark=1), rot=(0, 0, -sx * out), pivot=(sx * w / 2, at + 9, 0), share=f'strand_{long}', inflate=-.1)
        last, at = seg, at + .6
    top = at - .6 + 10
    for side, sx in (('r', -1), ('l', 1)):
        joint = last.bone(f'arm_{side}', (sx * 3.4, top - 1.5, 0), (DRAG, 0, -sx * 9))
        limb, y = joint, top
        for k in range(TELLINGS):
            wide = 3 if k < 2 else 2
            limb = limb.bone(f'arm_{side}{k}', (sx * 4, y - 1, 0))
            limb.cube((sx * 4 - wide / 2, y - 8, -wide / 2), (wide, 8, wide), lambda f: scribbled(f, 0, 240), mirror=sx > 0, share=f'arm_{wide}', inflate=.12 - .06 * k)
            y -= .15
        hand = limb.bone(f'hand_{side}', (sx * 4, y - 7.6, 0))
        hand.cube((sx * 4 - 1.5, y - 9.4, -1.5), (3, 2, 3), lambda f: scribbled(f, 1, 245), mirror=sx > 0, share='palm')
        for k, (lean, long) in enumerate(((-34, 5), (-12, 7), (9, 7), (31, 6))):          # sticks, spread like the rays round a drawn sun
            hand.bone(f'finger_{side}{k}', (sx * 4, y - 8.6, -.4), (-8, 0, lean)).cube((sx * 4 - .5, y - 9 - long, -.9), (1, long, 1), lambda f: f.material(COAL, grain=.8, fall=.5, streak=.4), share=f'finger_{long}', inflate=-.06)

    neck = last.bone('neck', (0, top, 0))
    head = neck.bone('head', (0, top, 0), (0, 0, -7))

    def face(f):
        scribbled(f, 1, 250)
        f.top[:] = [[mix(f.pick(SMOKE[2:5]), f.pick(ASH[1:4]), .4) for _ in range(f.w)] for _ in range(f.d)]
        f.stamp('front', 1, 2, ['.....d.', 'dd...dd', 'de..de.', 'dd..dd.', 'd......'], {'d': '#17141b', 'e': '#d8b98c'}, glow='e')          # one eye higher than the other, and larger: it was drawn in the dark
        for x in range(f.w):                                                              # strokes round and round, as one fills in a head
            for y in (1, 6):
                if f.rng.random() < .6:
                    f.front[y, x] = mix(f.front[y, x], SMOKE[6], .4)
    head.cube((-4, top - .6, -4), (8, 8, 7), face)
    plume = head
    for k, (x, z, w, long, rz) in enumerate(((-.6, .4, 5, 5, 9), (-.2, .6, 3, 5, -21), (.2, .6, 2, 6, 17))):      # it goes up from there, crooked, as smoke goes up from a wick
        plume = plume.bone(f'plume_{k}', (x, top + 7.2 + 4.2 * k, z), (-7, 14, rz))
        plume.cube((x - w / 2, top + 7 + 4.2 * k, z - w / 2), (w, long, w), rising)
    side_strand = head.bone('plume_l', (2.8, top + 7, 1), (6, 0, 24))
    side_strand.cube((1.8, top + 6.8, 0), (2, 4, 2), rising)
    moves_of_the_tale(r)
    return r


def moves_of_the_tale(r):
    def act(name, long, loop=HOLD):
        return r.anim(name, long, loop)

    # for pictures: the game does this by how long nobody has looked
    a = act('size.full', 1.0)
    grow(a, 1, 1.0)
    a = act('size.half', 1.0)
    grow(a, .5, 1.0)

    a = act('misc.idle', 6.0, True)                                                       # it stands as smoke stands when there is no wind
    for k in range(1, TELLINGS):
        a.wave(f'told_{k}', (.9, 0, 1.5), phase=.09 * k)
    for k in range(3):
        a.wave(f'plume_{k}', (3, 5, 7), phase=.2 * k, cycles=2)
    a.wave('plume_l', (4, 0, 7), phase=.5, cycles=2)
    a.wave('head', (2, 5, 3), phase=.6).wave('arm_r', (2, 0, 1.2), phase=.3).wave('arm_l', (2, 0, -1.2), phase=.55)
    for side in 'rl':
        for k in range(4):
            a.wave(f'finger_{side}{k}', (5, 0, 2), phase=.12 * k, cycles=2, steps=6)

    a = act('attack.swat', .9)                                                            # an arm goes up, and up, and comes down across
    a.rot('arm_r', (0, NONE), (.42, (-120, 0, 30)), (.5, (-124, 0, 30)), (.62, (-52, -40, 0)), (.72, (-34, -56, 0)), (.9, NONE))
    for k in range(1, TELLINGS):
        a.rot(f'told_{k}', (0, NONE), (.45, (-3, 4, 1)), (.64, (5, -6, -1)), (.9, NONE))
    a.rot('head', (0, NONE), (.45, (0, 0, -14)), (.64, (12, 0, 8)), (.9, NONE))

    # both hands on the ground, and the arms go on from there
    LAID = {'arm_r': (-10, 0, 0), 'arm_l': (-10, 0, 0), 'hand_r': (-74, 0, 0), 'hand_l': (-74, 0, 0), 'head': (16, 0, 10)}
    a = act('attack.lay', 1.2)
    for b, p in LAID.items():
        if b.startswith('arm'):
            sx = -1 if b.endswith('r') else 1
            a.rot(b, (0, NONE), (.4, (-60, 0, -sx * 34)), (.62, (-66, 0, -sx * 38)), (.9, p), (1.2, p))
        else:
            a.rot(b, (0, NONE), (.4, (30, 0, 0)) if b.startswith('hand') else (.4, (-14, 0, -6)), (.62, (30, 0, 0)) if b.startswith('hand') else (.62, (-14, 0, -6)), (.95, p), (1.2, p))
    for k in range(1, TELLINGS):
        a.rot(f'told_{k}', (0, NONE), (.45, (-3, 0, 0)), (.62, (-3, 0, 0)), (.92, (4, 0, 0)), (1.2, (3.4, 0, 0)))
    a = act('attack.creep', 2.0, True)
    for b, p in LAID.items():
        a.wave(b, (3, 0, 2) if not b.startswith('hand') else (4, 0, 0), base=p, phase=.5 if b.endswith('l') else 0)
    for k in range(1, TELLINGS):
        a.wave(f'told_{k}', (.8, 0, 1), base=(3.4, 0, 0), phase=.08 * k)
    a = act('attack.hold', 1.0, True)                                                     # hand over hand
    for b, p in LAID.items():
        a.wave(b, (13, 0, 0) if b.startswith('arm') else (8, 0, 0), base=p, phase=.5 if b.endswith('l') else 0)
    for k in range(1, TELLINGS):
        a.wave(f'told_{k}', (1.4, 0, 1.4), base=(1.4, 0, 0), phase=.06 * k)

    a = act('attack.over', 1.2)                                                           # and then it was dark
    for k in range(1, TELLINGS):
        a.rot(f'told_{k}', (0, (2, 0, 0)), (.3, (-3, 0, 0)), (.62, (13, 0, 0)), (.85, (13, 0, 0)), (1.2, NONE))
    for b, sx in (('arm_r', -1), ('arm_l', 1)):
        a.rot(b, (0, (-10, 0, 0)), (.3, (-70, 0, -sx * 50)), (.62, (-128, 0, sx * 6)), (.85, (-124, 0, sx * 8)), (1.2, NONE))
    a.rot('head', (0, (16, 0, 10)), (.3, (-10, 0, 0)), (.62, (24, 0, 0)), (.85, (24, 0, 0)), (1.2, NONE))

    a = act('misc.burnt', 2.6)                                                            # there was light
    shake = [(1.0 + .1 * k, (0, 0, 2.4 if k % 2 else -2.4)) for k in range(10)]
    for k in range(1, TELLINGS):
        a.rot(f'told_{k}', (0, (3, 0, 0)), (.16, (-8, 0, 0)), (.5, (-5, 0, 0)), (.9, (3, 0, 0)), *[(t, (3, 0, z * (.4 + .1 * k))) for t, (_, _, z) in shake], (2.2, (3, 0, 0)), (2.6, NONE))
    for b, sx in (('arm_r', -1), ('arm_l', 1)):
        a.rot(b, (0, (-10, 0, 0)), (.16, (-60, 0, -sx * 60)), (.5, (-140, 0, -sx * 20)), (.8, (-132, 0, sx * 14)), (2.1, (-130, 0, sx * 14)), (2.6, NONE))
    a.rot('head', (0, NONE), (.16, (-30, 0, 0)), (.5, (-10, 0, 0)), (.9, (28, 0, 0)), (2.1, (30, 0, 0)), (2.6, NONE))


def grow(a, much, at):
    for k in range(1, TELLINGS):
        a.pos(f'told_{k}', (0, (0, STEP * much, 0)), (at, (0, STEP * much, 0)))
    for side in 'rl':
        a.rot(f'arm_{side}', (0, (-DRAG * min(1, much * 2), 0, 0)), (at, (-DRAG * min(1, much * 2), 0, 0)))
        for k in range(1, TELLINGS):
            a.pos(f'arm_{side}{k}', (0, (0, -STEP * much, 0)), (at, (0, -STEP * much, 0)))


BLANK = '................'


def last_mug():
    key, pool = 'item.frostbound.the_last_mug', drop('hot_cocoa_mug', 1, 1, chance=.08)
    pool['entries'][0]['modifier'] = [{'type': 'minecraft:set_name', 'target': 'item_name', 'name': {'translate': key}},
                                      {'type': 'minecraft:set_lore', 'mode': 'append', 'lore': [{'translate': key + '.lore', 'color': 'gray', 'italic': True}]}]
    return pool


CREATURES = {
    'mallow_bear': dict(
        name='Mallow Bear', rig=mallow_bear,
        voice={'ambient': ('Mallow Bear hums', loan('entity.panda.ambient', .7, .7)), 'hurt': ('Mallow Bear hurts', loan('entity.polar_bear.hurt', .6, 1.15)), 'death': ('Mallow Bear dies', loan('entity.polar_bear.death', .6, 1.15))},
        sounds={'sit': ('Something heavy sits down', loan('block.snow.fall', 1, .6), loan('block.wool.fall', .8, .5)), 'stick': ('A stick is drawn from the snow', loan('block.snow.break', .7, 1.2)),
                'squish': ('A marshmallow is put on a stick', loan('block.honey_block.place', .6, 1.4)), 'sizzle': ('A marshmallow turns', loan('block.campfire.crackle', .7, 1.3)),
                'catch': ('A marshmallow catches fire', loan('item.firecharge.use', .4, 1.5)), 'blow': ('Mallow Bear blows', loan('entity.horse.breathe', 1, .6)),
                'out': ('A marshmallow goes out', loan('block.fire.extinguish', .5, 1.4)), 'chew': ('Mallow Bear eats it all the same', loan('entity.panda.eat', .8, .8)),
                'offer': ('Mallow Bear gives something away', loan('entity.panda.ambient', .8, 1.0))},
        loot=[drop('marshmallow', 1, 3), drop('toasted_marshmallow_skewer', 1, 1, chance=.1)],
        egg=('#f1e9e1', [('#d29f62', 6), ('#fbf7f1', 5)], ([
            BLANK, '...tt.....tt....', '...ttt...ttt....', '....wwwwwww.....', '....wkwwwkw.....', '....wwnnnww.....', '....wwnknww.....', '.....wwwww......', BLANK, BLANK, '............bb..', '...........bbk..', '..........sbk...', '.........s......', BLANK, BLANK],
            dict(t='#c08a4e', w='#fbf7f1', k='#2a211d', n='#e6d3bd', b='#4b3428', s='#8a6544')))),
    'tall_tale': dict(
        name='The Tall Tale', rig=tall_tale,
        voice={'ambient': ('A story goes on', loan('entity.creaking.ambient', .7, .5)), 'hurt': ('A story is interrupted', loan('entity.breeze.hurt', .7, .5), loan('block.wool.break', .8, .6)),
               'death': ('The end', loan('entity.breeze.death', .8, .5), loan('block.fire.extinguish', .6, .7))},
        sounds={'longer': ('The story gets longer', loan('block.creaking_heart.idle', 1, .6), loan('entity.creaking.sway', .8, .6)), 'shorter': ('The story gets shorter', loan('entity.breeze.deflate', .7, .8)),
                'swat': ('A long arm swings', loan('entity.player.attack.sweep', .8, .6)), 'lay': ('Arms are laid on the ground', loan('entity.creaking.activate', .8, .5)),
                'creep': ('A shadow creeps', loan('block.sculk.spread', .9, .5)), 'grab': ('A shadow has somebody', loan('item.armor.equip_leather', 1, .5), loan('entity.creaking.attack', .7, .6)),
                'dark': ('And then it was dark', loan('entity.warden.sonic_charge', .5, .7), loan('block.fire.extinguish', .7, .6)), 'burnt': ('There was light', loan('entity.breeze.hurt', .9, .4), loan('item.firecharge.use', .6, .8))},
        loot=[drop('minecraft:charcoal', 0, 2), drop('minecraft:stick', 0, 1), last_mug()],
        egg=('#3a3642', [('#4e4957', 6), ('#29262f', 5)], ([
            '......s.........', '.......s........', '......ss........', '.....dddddd.....', '.....dddddd.....', '.....dedded.....', '.....dddddd.....', '......dddd......', '....dddddddd....', '....d.dddd.d....', '...dd.dddd.dd...', '...d..dddd..d...', '..k.k.d.dd.k.k..',
            BLANK, BLANK, BLANK], dict(s='#77727e', d='#231f29', e='#e6c999', k='#17141b'))),
        spawns=(55, 1, 1), fear=10),
}
ITEMS = {}
WORDS = {'item.frostbound.the_last_mug': 'The Last Mug', 'item.frostbound.the_last_mug.lore': 'It was never emptied, so the story went on', 'entity.frostbound.long_arms': 'Long Arms'}
SEEN = [dict(id='black_otis', title='Black: Otis', text='Watch a Mallow Bear toast a marshmallow, look away for a moment, and eat it all the same', icon='campfire_smore'),
        dict(id='golden_brown', title='Golden Brown: 20 Seconds', text='Bring a Mallow Bear by a fire a marshmallow, and get it back', icon='toasted_marshmallow_skewer')]
TESTS = {'wild_marshmallow_bear': 900, 'wild_marshmallow_bear_no_fire': 200, 'wild_marshmallow_bear_goes_out': 500, 'wild_marshmallow_bear_guest': 700, 'wild_marshmallow_bear_guest_hurt': 500,
         'wild_marshmallow_tale_grows': 400, 'wild_marshmallow_tale_light': 500, 'wild_marshmallow_tale_catches': 500, 'wild_marshmallow_tale_torch': 500, 'wild_marshmallow_tale_seen': 500, 'wild_marshmallow_tale_friend': 500,
         'wild_marshmallow_tale_let_go': 500, 'wild_marshmallow_tale_step': 500}


def arms_picture():
    """Above: a piece of arm, which has no beginning. Below: the hand, fingers down. As a shadow is: dark in the middle, and at the edges not quite."""
    rng = np.random.default_rng(1511)
    a = np.zeros((32, 16, 4), np.uint8)

    def dab(x, y, strong):
        if 0 <= x < 16 and 0 <= y < 32:
            c = SMOKE[int(rng.integers(0, 2))]
            old = a[y, x, 3]
            a[y, x] = (*[int(v) for v in C(c)[:3]], max(int(old), int(strong)))
    for y in range(16):
        for x in range(16):
            off = abs(x - 7.5)
            dab(x, y, 235 if off < 4 else 205 if off < 5.5 + rng.random() else 120 if off < 6.6 + rng.random() else 0)
    for y in range(16, 24):                                                               # half as wide here: a hand is drawn on twice the width. The wrist, and then the palm
        half = 2.6 if y < 18 else 3.4 if y < 19 else 4.4
        for x in range(16):
            off = abs(x - 7.5)
            dab(x, y, 235 if off < half else 120 if off < half + .9 else 0)
    for x0, x1, y1 in ((4, .6, 28), (6, 4.6, 31), (9, 10, 31), (11, 14, 29)):              # long fingers, spread, and thin only at the end
        for k in range(50):
            t = k / 49
            x, y = x0 + (x1 - x0) * t, 22 + (y1 - 22) * t
            dab(int(round(x)), int(y), 235)
            dab(int(round(x)) + 1, int(y), 235 if t < .75 else 90)
    for k in range(5):                                                                    # and the thumb
        dab(3 - k // 2, 19 + k // 2, 235)
    return Image.fromarray(a, 'RGBA')


def make():
    arms_picture().save(ASSETS + '/textures/entity/long_arms.png')
    night = f'{DATA}/frostbound/test_environment/wild_marshmallow.json'
    write(night, {'type': 'minecraft:all_of', 'definitions': [{'type': 'minecraft:clock_time', 'clock': 'minecraft:overworld', 'time': 18000}]})
