"""spun_sugar_cloud_reefs: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py.

The sheep the shearers have mistaken for a cloud, and the ferry that used to go between the islands before there were bridges."""
import math

from wildkit import *

LAND = 'spun_sugar_cloud_reefs'
HOLD = 'hold_on_last_frame'
NONE, FULL = (0, 0, 0), (1, 1, 1)

CLOUD = ramp('#cfd5df', '#dfe4eb', '#ebeff4', '#f5f7fa', n=7)
STORM = ramp('#5f6470', '#737885', '#878c98', '#9da1ab', n=7)
SKIN = ramp('#a3907f', '#b8a593', '#cbb9a7', '#d9cab9', n=6)
WISP = ramp('#e3e7ee', '#f0f3f7', '#fafbfd', n=4)


# ------------------------------------------------------------------------------------------------------ cloud sheep
def cloud_sheep():
    r = Rig('cloud_sheep', 128, seed=411, visible=(3, 4))
    root = r.bone('root')
    body = root.bone('body', (0, 10, 0))

    def puff(tones):
        def paint(f):
            f.material(tones[1:], grain=1.0, fall=1.5, top=1.1)
            for a in f.sides():                                                           # heaps upon heaps, each with a little light on its upper edge
                h, w = a.shape[:2]
                for y in range(1, h):
                    for x in range(w):
                        if (x // 3 + y // 3) % 2 == 0 and y % 3 == 0:
                            a[y, x] = mix(a[y, x], tones[-1], .35)
                        elif y % 3 == 2:
                            a[y, x] = mix(a[y, x], tones[0], .16)
        return paint
    core = body.bone('core', (0, 10, 0)).cube((-3, 7, -6), (6, 5, 12), lambda f: f.material(SKIN, grain=.5, fall=.8), inflate=-.07)
    core.cube((-2, 9, -9), (4, 4, 4), lambda f: f.material(SKIN, grain=.5, fall=.8), inflate=-.12)                                # its neck: one sees it when the wool is off
    # a cloud is a heap of heaps. Every one of them can turn dark by itself
    HEAPS = dict(mid=((-5, 6, -6), (10, 9, 12)), top=((-4, 14, -4), (8, 3, 8)), right=((-7, 8, -4), (3, 6, 8)), left=((4, 8, -4), (3, 6, 8)), rear=((-4, 8, 5.4), (8, 6, 3)), neck=((-4, 10, -8), (8, 6, 3)))
    fleece = body.bone('fleece', (0, 10, 0))
    storm = body.bone('storm', (0, 10, 0))
    for k, (at, size) in HEAPS.items():
        middle = tuple(at[i] + size[i] / 2 for i in range(3))
        fleece.bone('heap_' + k, middle).cube(at, size, puff(CLOUD), inflate={'mid': 0, 'top': .1, 'right': .05, 'left': .05, 'rear': .08, 'neck': .14}[k])
        storm.bone('dark_' + k, middle).cube(at, size, puff(STORM), inflate={'mid': .5, 'top': .62, 'right': .56, 'left': .56, 'rear': .6, 'neck': .68}[k])
    body.bone('tail', (0, 12, 8), (20, 0, 0)).cube((-1.5, 9.4, 7.4), (3, 3, 3), puff(CLOUD), inflate=.1)

    for name, x, z in (('fr', -2.6, -4), ('fl', 2.6, -4), ('hr', -2.45, 4), ('hl', 2.45, 4)):
        def shank(f):
            f.material(SKIN, grain=.5, fall=.9)
            for a in f.sides():
                a[-1] = [mix(p, '#6f6157', .6) for p in a[-1]]
        root.bone(f'leg_{name}', (x, 7, z)).cube((x - 1, 0, z - 1), (2, 8, 2), shank)

    nape = body.bone('nape', (0, 13.4, -7.4))                                              # however round it gets, its face looks out of it
    head = nape.bone('head', (0, 13.4, -7.4))

    def face(f):
        f.material(SKIN[1:], grain=.4, fall=.8)
        f.right[2, 4] = f.left[2, 1] = C('#3a302c')
        f.front[2, 0] = f.front[2, 4] = C('#3a302c')
        f.front[4, 2] = C('#8d6f68')
        f.front[5, 1:4] = [mix(p, '#8d6f68', .35) for p in f.front[5, 1:4]]
    head.cube((-2.5, 9.6, -12.6), (5, 6, 6), face)
    cap = head.bone('cap', (0, 15.4, -9.4))
    cap.cube((-3, 14.2, -11.6), (6, 3, 5), puff(CLOUD), inflate=.12)
    head.bone('dark_cap', (0, 15.4, -9.4)).cube((-3, 14.2, -11.6), (6, 3, 5), puff(STORM), inflate=.5)
    for side, sx in (('r', -1), ('l', 1)):
        head.bone(f'ear_{side}', (sx * 2.4, 13.6, -8.6), (0, 0, sx * 14)).cube((sx * 4 - 1.5, 12.8, -9.2), (3, 2, 1), lambda f: f.material(SKIN, grain=.4, fall=.7), mirror=sx > 0, share='ear')
    head.bone('wisp', (0, 10, -13)).cube((-2, 8.4, -14.6), (4, 3, 3), puff(WISP + WISP[-1:]), inflate=-.1)

    drops = root.bone('rain', (0, 8, 0))
    spots = [(-4, -5), (1, -6), (5, -3), (-5, 1), (0, -1), (4, 2), (-2, 4), (3, 6), (-4, 7), (0, 3)]

    def drop_(f):
        f.material(ramp('#7f9fae', '#a5c1cc', '#c8dce3', n=4), grain=.4, fall=-.8)
        f.alpha(170)
    for k, (x, z) in enumerate(spots):
        drops.bone(f'drop_{k}', (x, 6, z)).cube((x - .5, 5, z - .5), (1, 2, 1), drop_, inflate=-.14, share='drop')

    # -------------------------------------------------------------------------------------------------- how it moves
    LIGHT = [k for k in HEAPS]
    THIN = .66

    def state(a, size, dark, wisp=None, rain=None):
        """size: (time, how large the cloud on it is); dark: (time, how much of it has turned gray, 0 to 1); one heap after the other"""
        a.scale('fleece', *[(t, (s, s * (1.0 if s < 1 else 1 - (s - 1) * .1), s if s < 1 else 1 + (s - 1) * .7)) for t, s in size])
        a.scale('storm', *a.tracks['fleece']['scale'])
        a.pos('nape', *[(t, (0, 1.4 * max(0, s - 1), -7.4 * max(0, s - 1))) for t, s in size])
        a.scale('tail', *[(t, (s ** .5,) * 3) for t, s in size]).pos('tail', *[(t, (0, -1.2 * max(0, 1 - s), -6.6 * max(0, 1 - s))) for t, s in size])   # it sits on the body and not on the wool
        order = ['top', 'mid', 'left', 'right', 'rear', 'neck', 'cap']
        n = len(order)
        for k, name in enumerate(order):
            line = []
            fine = []
            for (t0, d0), (t1, d1) in zip(dark, dark[1:]):
                m = max(1, int(round(abs(d1 - d0) * 14)))
                fine += [(t0 + (t1 - t0) * i / m, d0 + (d1 - d0) * i / m) for i in range(m)]
            fine.append(dark[-1])
            for t, d in fine:
                p = float(np.clip(d * n - k, 0, 1))
                line.append((t, NONE if p <= 0 else (.72 + .28 * p,) * 3))
            a.scale('dark_' + name, *line)
        a.scale('wisp', *(wisp or [(0, NONE), (a.length, NONE)]))
        a.scale('rain', *(rain or [(0, NONE), (a.length, NONE)]))

    def idle(name, size):
        a = r.anim(name, 4.0, True)
        a.wave('body', (0, 0, .9)).wave('head', (2.5, 0, 0), phase=.15).wave('ear_r', (0, 0, 4), phase=.3).wave('ear_l', (0, 0, -4), phase=.3)
        a.wave('heap_top', (.02, .05, .02), base=FULL, channel='scale').wave('heap_right', (.05, .03, .03), base=FULL, phase=.3, channel='scale').wave('heap_left', (.05, .03, .03), base=FULL, phase=.7, channel='scale')
        state(a, [(0, size), (4, size)], [(0, 0), (4, 0)])
    idle('misc.idle', 1.0)
    idle('misc.idle_small', THIN)

    a = r.anim('misc.graze', 3.4, HOLD)                                                   # there is enough of it everywhere
    bites = (.3, 1.3, 2.3)
    head_, wisp = [(0, NONE)], [(0, NONE)]
    for t in bites:
        head_ += [(t, (62, 0, 0)), (t + .1, (56, 0, 0)), (t + .2, (64, 0, 0)), (t + .34, (52, 6, 0)), (t + .44, (34, 3, 0)), (t + .56, (6, 0, 0)), (t + .66, (10, 0, 5)), (t + .76, (4, 0, -5)), (t + .86, (8, 0, 4))]
        wisp += [(t + .19, NONE), (t + .2, FULL), (t + .45, FULL), (t + .8, NONE)]
    a.rot('head', *head_, (3.4, NONE)).pos('head', (0, NONE), *[p for t in bites for p in ((t, (0, -3, 0)), (t + .34, (0, -3, 0)), (t + .56, NONE), (t + .86, NONE))], (3.4, NONE))
    state(a, [(0, 1), (.9, 1), (1.05, 1.14), (1.15, 1.09), (1.9, 1.09), (2.05, 1.24), (2.15, 1.18), (2.9, 1.18), (3.05, 1.36), (3.18, 1.28), (3.4, 1.28)], [(0, 0), (3.4, 0)], wisp=wisp + [(3.4, NONE)])

    a = r.anim('misc.swell', 2.4, HOLD)                                                   # something in it is not right. It listens to itself
    a.rot('head', (0, NONE), (.4, NONE), (.55, (-8, 0, 0)), (.9, (-8, 0, 0)), (1.1, (6, 34, 0)), (1.6, (6, 34, 0)), (1.75, (2, -4, 0)), (2.4, (-6, 0, 0))).pos('head', (0, NONE), (.9, NONE), (1.1, (0, 0, -1.6)), (1.6, (0, 0, -1.6)), (2.2, NONE), (2.4, NONE))
    a.rot('ear_r', (0, NONE), (.5, (0, 0, 26)), (1.7, (0, 0, 26)), (2.4, (0, 0, 8))).rot('ear_l', (0, NONE), (.5, (0, 0, -26)), (1.7, (0, 0, -26)), (2.4, (0, 0, -8)))
    a.rot('body', (0, NONE), *[(.5 + .1 * k, (0, 0, 2.4 * (1 if k % 2 else -1))) for k in range(6)], (1.2, NONE), *[(1.7 + .08 * k, (0, 0, 3 * (1 if k % 2 else -1))) for k in range(6)], (2.4, NONE))
    for leg, x in (('fr', 9), ('hr', 9), ('fl', -9), ('hl', -9)):
        a.rot(f'leg_{leg}', (0, NONE), (1.2, NONE), (2.2, (0, 0, x)), (2.4, (0, 0, x)))
    state(a, [(0, 1.28), (.5, 1.28), (2.2, 1.52), (2.4, 1.5)], [(0, 0), (.4, 0), (2.3, 1), (2.4, 1)])

    def dangling(a, *keys):
        for k, leg in enumerate(('fr', 'hl', 'fl', 'hr')):
            a.rot(f'leg_{leg}', *[(t, (s * (1 if k < 2 else -1), 0, side * (1 if leg[1] == 'r' else -1))) for t, s, side in keys])

    a = r.anim('misc.rise', 2.6, HOLD)                                                    # the ground goes away
    for leg, late, side in (('fr', 0, 1), ('hl', .3, -1), ('fl', math.pi, -1), ('hr', math.pi + .3, 1)):            # it goes on walking for a while, only that there is nothing there; and then it gives that up
        last = 4 if leg in ('fr', 'hl') else -4
        a.rot(f'leg_{leg}', (0, (0, 0, 9 * side)), (.4, (0, 0, 6 * side)), *[(t, (27 * min(1, (t - .4) / .3) * (1 - max(0, t - 1.4) / .95) * math.sin(2 * math.pi * (t - .4) / .66 + late), 0, 3 * side)) for t in [.5 + .08 * k for k in range(22)]], (2.4, (last * .5, 0, 0)), (2.6, (last, 0, 0)))
    a.rot('head', (0, (-6, 0, 0)), (.5, (-6, 0, 0)), (.7, (44, 0, 0)), (1.3, (44, 0, 0)), (1.45, (40, 30, 0)), (1.75, (40, -30, 0)), (2.1, (-10, 0, 0)), (2.6, (-10, 0, 0)))
    a.rot('body', (0, NONE), (.4, (0, 0, 4)), (.9, (3, 0, -5)), (1.5, (-3, 0, 5)), (2.1, (2, 0, -3)), (2.6, NONE))
    a.rot('ear_r', (0, (0, 0, 8)), (.6, (0, 0, -20)), (2.6, (0, 0, -10))).rot('ear_l', (0, (0, 0, -8)), (.6, (0, 0, 20)), (2.6, (0, 0, 10)))
    state(a, [(0, 1.5), (2.6, 1.54)], [(0, 1), (2.6, 1)])

    LONG = 4.4
    a = r.anim('misc.rain', LONG, HOLD)                                                   # so that was it
    a.rot('body', (0, NONE), (.12, (0, 0, 7)), (.24, (0, 0, -7)), (.36, NONE), (1.6, (2, 0, 3)), (2.8, (-2, 0, -3)), (LONG, NONE))
    a.rot('head', (0, (-10, 0, 0)), (.12, (-26, 0, 0)), (.4, (-6, 0, 0)), (1.2, (30, 0, 0)), (2.6, (34, 0, 0)), (3.2, (8, 0, 0)), (LONG, (4, 0, 0)))
    a.rot('ear_r', (0, (0, 0, -10)), (.2, (0, 0, 14)), (.5, NONE), (LONG, NONE)).rot('ear_l', (0, (0, 0, 10)), (.2, (0, 0, -14)), (.5, NONE), (LONG, NONE))
    dangling(a, (0, 4, 0), (.12, 20, 4), (.4, -6, 0), (1.6, 8, 0), (2.8, -8, 0), (LONG, 0, 0))
    state(a, [(0, 1.54), (.12, 1.66), (.3, 1.5), (3.9, THIN * .94), (LONG, THIN)], [(0, 1), (.5, 1), (4.0, 0), (LONG, 0)], rain=[(0, NONE), (.12, NONE), (.4, FULL), (3.5, FULL), (3.92, NONE), (LONG, NONE)])
    for k in range(len(spots)):                                                           # each falls as long as it takes, and then the next one
        line, t, one = [(0, NONE)], .15 + .037 * k * 2, .42 + .02 * (k % 4)
        while t + one < 4.0:
            line += [(t, (0, 3, 0)), (t + one, (0, -44, 0)), (t + one + .01, (0, 3, 0))]
            t += one + .02
        a.pos(f'drop_{k}', *line, (LONG, (0, 3, 0)))

    a = r.anim('misc.landed', 2.6, HOLD)                                                  # and nobody is to say a word about it
    a.pos('root', (0, NONE), (.1, (0, -1, 0)), (.26, (0, .8, 0)), (.4, NONE), (2.6, NONE))
    shake = [(.56 + .08 * k + .002 * k * k, 1 if k % 2 else -1, math.sin(math.pi * (k + 1.4) / 13)) for k in range(11)]        # wet through: it begins small, and dies away more slowly than it came
    a.rot('body', (0, NONE), (.5, NONE), *[(t, (0, 0, 13 * s * m)) for t, s, m in shake], (1.68, NONE), (2.6, NONE))
    a.rot('head', (0, (4, 0, 0)), (.12, (18, 0, 0)), (.44, NONE), *[(t + .03, (4, 0, -20 * s * m)) for t, s, m in shake], (1.7, NONE), (1.84, (-4, 40, 0)), (2.04, (-4, 40, 0)), (2.2, (-4, -40, 0)), (2.4, (-4, -40, 0)), (2.6, NONE))
    a.rot('ear_r', (0, NONE), *[(t + .05, (0, 0, 34 if s > 0 else -6)) for t, s, m in shake], (1.72, NONE), (2.6, NONE)).rot('ear_l', (0, NONE), *[(t + .05, (0, 0, -34 if s < 0 else 6)) for t, s, m in shake], (1.72, NONE), (2.6, NONE))
    for leg, x in (('fr', -26), ('fl', -20), ('hr', 24), ('hl', 28)):
        a.rot(f'leg_{leg}', (0, NONE), (.12, (x * .8, 0, 0)), (.4, NONE), (2.6, NONE))
    state(a, [(0, THIN), (.08, THIN * 1.1), (.3, THIN), (1.0, THIN * 1.12), (1.4, THIN), (2.6, THIN)], [(0, 0), (2.6, 0)])
    return r


# ------------------------------------------------------------------------------------------------------ thunderray
BACK = ramp('#39424d', '#47515d', '#56616d', '#66727d', n=7)
BELLY = ramp('#77828a', '#8d979d', '#a3acb0', '#b6bdbf', n=6)
HOAR = ramp('#8fa7b0', '#adc1c7', '#c8d7da', '#e0eae9', n=6)
PLANK = ramp('#5c4632', '#745a40', '#8c7052', '#a18565', n=6)
BRASS = ramp('#65502b', '#8a6d38', '#a98a4c', n=5)
BOLT = ['#c9b98a', '#e2d6a8']


def hide(rng, w, d, k=0):
    """Its back: like the underside of a thundercloud, in long drifts from the head to the tail."""
    v = 1.6 * riglib._smooth(rng, d, w, 7) + .5 * rng.normal(0, 1, (d, w)) * .6
    return np.array(BACK, np.uint8)[np.clip(np.rint(3 + v), 0, 6).astype(int)]


def thunderray():
    r = Rig('thunderray', 128, seed=733, visible=(8, 4))
    root = r.bone('root')
    body = root.bone('body', (0, 4, 0))

    def skin(edge=0, glow=(), lead=False):
        """edge: so many pixels of rime along the outer side; lead: rime along the front edge as well"""
        def paint(f):
            f.material(BACK[1:], grain=.8, fall=.8)
            f.top[:] = hide(f.rng, f.w, f.d)
            f.bottom[:] = np.array(BELLY, np.uint8)[np.clip(np.rint(2.5 + 1.2 * riglib._smooth(f.rng, f.d, f.w, 5) + f.rng.normal(0, .5, (f.d, f.w))), 0, 5).astype(int)]
            for a in f.sides():
                a[-1] = [mix(p, BELLY[1], .55) for p in a[-1]]
            for x, z in glow:                                                             # what is left of the lightning in it
                f.bottom[z, x] = C(BOLT[1])
                f.lit['bottom'][z, x] = True
            if edge:
                for a in (f.top, f.bottom):
                    for z in range(f.d):
                        n = edge + int(f.rng.integers(-1, 2))
                        for x in range(max(0, f.w - n), f.w):
                            a[z, x] = f.pick(HOAR[1:5]) if x > f.w - n else mix(a[z, x], HOAR[3], .5)
                f.left[:] = [[f.pick(HOAR[1:5]) for _ in range(f.d)] for _ in range(f.h)]
            if lead:
                for x in range(f.w):
                    f.top[-1, x] = f.pick(HOAR[2:])
                    if f.rng.random() < .5:
                        f.top[-2, x] = mix(f.top[-2, x], HOAR[3], .6)
                f.front[0] = [f.pick(HOAR[2:]) for _ in range(f.w)]
        return paint
    body.cube((-9, 1, -17), (18, 5, 32), skin(glow=[(5, 8), (12, 8), (4, 14), (13, 14), (6, 20), (11, 20)]))
    body.cube((-6, 5.6, -13), (12, 2, 24), skin())

    def head_p(f):
        skin()(f)
        dark = C('#1b2026')
        f.right[1:3, 3:5] = dark                                                          # where its eyes have been
        f.left[1:3, 3:5] = dark
        f.front[2:4, 2:-2] = [[mix(dark, BACK[0], .3) for _ in range(f.w - 4)] for _ in range(2)]
    head = body.bone('head', (0, 4, -16))
    head.cube((-7, 1.4, -24), (14, 4, 8), head_p)
    for side, sx in (('r', -1), ('l', 1)):                                                # two lobes that used to fan the wind into its mouth
        lobe = head.bone(f'lobe_{side}', (sx * 5.6, 3.4, -23.4))
        lobe.cube((sx * 5.6 - 1.5, 2, -31), (3, 2, 9), skin(lead=True), mirror=sx > 0, share='lobe')

    for side, sx in (('r', -1), ('l', 1)):
        m = sx < 0
        at = lambda x, w: x if sx > 0 else -x - w
        inner = body.bone(f'wing_{side}', (sx * 8, 4, 0))
        inner.cube((at(8, 13), 1.8, -14), (13, 3, 26), skin(lead=True, glow=[(4, 9), (9, 13)]), mirror=m, share='inner')
        mid = inner.bone(f'mid_{side}', (sx * 20.6, 3.6, 0))
        mid.cube((at(20.4, 11), 2.3, -10), (11, 2, 18), skin(lead=True, glow=[(5, 9)]), mirror=m, share='mid')
        tip = mid.bone(f'tip_{side}', (sx * 31, 3.4, 0))
        tip.cube((at(31, 8), 2.7, -5), (8, 1, 10), skin(edge=4, lead=True), mirror=m, share='tip')

        def icicle(f):
            f.material(HOAR[1:], grain=.6, fall=-.8)
            f.alpha(190)
        for of, x, z, long in ((inner, 12, 11.4, 4), (inner, 17, 11.2, 3), (mid, 23, 7.2, 4), (mid, 28, 7, 2), (tip, 33.5, 4.2, 3)):
            of.cube((sx * x - 1, 3.2 - long, z - 1), (2, long, 2), icicle, inflate=-.25)
            of.cube((sx * x - .5, .6 - long, z - .5), (1, 3, 1), icicle, inflate=-.08)

    # The bench. It was bolted to its harness, and there is room for one
    seat = body.bone('bench', (0, 7.4, 1))

    def board(f):
        f.material(PLANK, grain=.6, fall=.7, top=.9)
        for a in (f.top, f.front, f.back):
            a[:, ::5] = [[mix(p, PLANK[0], .6) for p in line] for line in a[:, ::5]]
        f.frost(HOAR[2:5], .12, depth=1)
    seat.cube((-6, 9.6, 1), (12, 1, 6), board)
    for x in (-5.5, 4.5):
        seat.cube((x, 7, 2), (1, 3, 1), lambda f: f.material(BRASS, grain=.4, fall=.8), share='post')
        seat.cube((x, 7, 5), (1, 8, 1), lambda f: f.material(BRASS, grain=.4, fall=.8), share='tall')
    seat.cube((-6, 13, 5.2), (12, 2, 1), board, inflate=.08)
    body.bone('strap').cube((-9, .8, -7), (18, 7, 3), lambda f: f.material(ramp('#33291f', '#463829', '#574736', n=4), grain=.5).stamp('top', 8, 1, ['gg'], {'g': BRASS[3]}), inflate=.22)

    prev, parent = None, body
    for k, (z, w, long) in enumerate(((14.6, 4, 12), (26, 3, 12), (37.4, 2, 12))):
        seg = parent.bone(f'tail_{k}', (0, 3.6, z))
        seg.cube((-w / 2, 3.4 - w / 2, z), (w, w, long), skin(), inflate=-.08 * k)
        parent = seg
    barb = parent.bone('barb', (0, 3.4, 49))

    def spike(f):
        f.material(HOAR[1:], grain=.6, fall=.4)
        f.alpha(205)
    barb.cube((-1.5, 1.9, 48.4), (3, 3, 5), spike, inflate=-.2)
    barb.cube((-1, 2.4, 53), (2, 2, 4), spike, inflate=-.24)
    barb.cube((-.5, 2.9, 56.4), (1, 1, 3), spike, inflate=-.16)

    # -------------------------------------------------------------------------------------------------- how it moves
    def flap(a, high, cycles=1, base=0, late=.16):
        for side, s in (('r', 1), ('l', -1)):
            a.wave(f'wing_{side}', (0, 0, s * high), base=(0, 0, s * base), cycles=cycles).wave(f'mid_{side}', (0, 0, s * high * .9), base=(0, 0, s * base), phase=-late, cycles=cycles)
            a.wave(f'tip_{side}', (0, 0, s * high * 1.1), base=(0, 0, s * base), phase=-late * 2, cycles=cycles)

    def trail(a, much, cycles=1, up=0):
        for k in range(3):
            a.wave(f'tail_{k}', (much * .5, much, 0), base=(up, 0, 0), phase=-.14 * k - .1, cycles=cycles)

    a = r.anim('misc.idle', 2.8, True)
    flap(a, 15)
    trail(a, 7)
    a.wave('body', (2.5, 0, 0), phase=.25).wave('lobe_r', (0, 7, 0)).wave('lobe_l', (0, -7, 0))

    def beat(high, much):
        """How it holds its wings and its tail at the beginning of a clip of which that is the beat."""
        out = {f'tail_{k}': tuple(v * math.sin(2 * math.pi * (-.14 * k - .1)) for v in (much * .5, much, 0)) for k in range(3)}
        for side, s in (('r', 1), ('l', -1)):
            out |= {f'mid_{side}': (0, 0, s * high * .9 * math.sin(-2 * math.pi * .16)), f'tip_{side}': (0, 0, s * high * 1.1 * math.sin(-4 * math.pi * .16))}
        return out
    SWIMS = beat(15, 7)

    def between(a, first, last, quick=.2):
        """A clip that is played once begins as what was before it has ended, and ends as what comes after it begins: nothing jumps."""
        for bone in {**first, **last}:
            keys = list(a.tracks.get(bone, {}).get('rotation', [(0, NONE), (quick, NONE), (a.length - quick, NONE), (a.length, NONE)]))
            if bone in first:
                keys[0] = (0, first[bone])
            if bone in last:
                keys[-1] = (a.length, last[bone])
            a.rot(bone, *keys)

    a = r.anim('attack.shadow', 1.4, True)
    flap(a, 19)
    trail(a, 9)
    a.rot('head', (0, (-4, 0, 0)), (1.4, (-4, 0, 0)))

    a = r.anim('attack.rain', .8, True)                                                   # pressed against the cloud from below, and shaking
    held = beat(20, 0)                                                                    # its wings lie against it like two hands
    for side, s in (('r', 1), ('l', -1)):
        a.wave(f'wing_{side}', (0, 0, s * 4), cycles=2)
        for part, late in (('mid', .16), ('tip', .32)):
            a.wave(f'{part}_{side}', (0, 0, s * 4), base=held[f'{part}_{side}'], phase=-late, cycles=2)
    trail(a, 6, cycles=1, up=2)
    a.wave('body', (0, 0, 1.2), cycles=4)

    a = r.anim('attack.carry', 1.6, True)
    flap(a, 24)
    trail(a, 10)
    a.wave('root', (0, 1.6, 0), channel='position', phase=.5)

    a = r.anim('attack.set_down', 1.0, HOLD)                                              # end of the line
    a.rot('root', (0, NONE), (.35, (0, 0, -6)), (.6, (0, 0, 30)), (.8, (0, 0, 26)), (1, NONE))
    for side, s in (('r', 1), ('l', -1)):
        a.rot(f'wing_{side}', (0, NONE), (.35, (0, 0, s * 22)), (.7, (0, 0, s * -14)), (1, NONE))
    a.rot('tail_0', (0, NONE), (.6, (-14, 0, 0)), (1, NONE))

    LIES = {f'{part}_{side}': (0, 0, s * (-4 if part == 'wing' else -3)) for part in ('wing', 'mid') for side, s in (('r', 1), ('l', -1))} | {'tail_0': (-3, 0, 0)}
    between(a, beat(24, 10), LIES)

    a = r.anim('misc.stranded', 1.6, True)                                                # a ray on dry land
    for side, s in (('r', 1), ('l', -1)):
        a.rot(f'wing_{side}', (0, (0, 0, s * -4)), (.3, (0, 0, s * 16)), (.45, (0, 0, s * -5)), (.6, (0, 0, s * 9)), (.72, (0, 0, s * -4)), (1.6, (0, 0, s * -4)))
        a.rot(f'mid_{side}', (0, (0, 0, s * -3)), (.36, (0, 0, s * 18)), (.5, (0, 0, s * -3)), (.66, (0, 0, s * 10)), (.8, (0, 0, s * -3)), (1.6, (0, 0, s * -3)))
    a.rot('tail_0', (0, (-3, 0, 0)), (.3, (-3, 24, 0)), (.7, (-3, -22, 0)), (1.1, (-3, 6, 0)), (1.6, (-3, 0, 0))).rot('tail_1', (0, NONE), (.4, (0, 30, 0)), (.8, (0, -28, 0)), (1.6, NONE))
    a.rot('head', (0, (3, 0, 0)), (.3, (-10, 0, 0)), (.5, (3, 0, 0)), (1.6, (3, 0, 0)))

    a = r.anim('attack.lash', 1.5, HOLD)                                                  # the tail comes up through the floor, stands for a moment, and comes down
    a.rot('tail_0', (0, NONE), (.4, (-46, 0, 0)), (1.0, (-50, 0, 0)), (1.12, (-10, 0, 0)), (1.5, NONE)).rot('tail_1', (0, NONE), (.4, (-30, 0, 0)), (.6, (-34, 0, 8)), (.8, (-34, 0, -8)), (1.0, (-46, 0, 0)), (1.12, (24, 0, 0)), (1.5, NONE))
    a.rot('tail_2', (0, NONE), (.45, (-10, 0, 0)), (.65, (-14, 0, 14)), (.85, (-14, 0, -14)), (1.0, (-50, 0, 0)), (1.14, (40, 0, 0)), (1.5, NONE))
    for side, s in (('r', 1), ('l', -1)):
        a.rot(f'wing_{side}', (0, NONE), (.4, (0, 0, s * -12)), (1.0, (0, 0, s * -12)), (1.14, (0, 0, s * 12)), (1.5, NONE))
    between(a, beat(19, 9), SWIMS)

    a = r.anim('misc.breach', 2.4, HOLD)                                                  # it used to do that when there were people waiting
    a.rot('root', (0, NONE), (.16, (-34, 0, 0)), (.5, (-38, 0, 0)), (1.2, (0, 0, 14)), (1.9, (40, 0, 0)), (2.2, (44, 0, 0)), (2.4, NONE))
    for side, s in (('r', 1), ('l', -1)):
        a.rot(f'wing_{side}', (0, NONE), (.16, (0, 0, s * -20)), (.4, (0, 0, s * -28)), (.9, (0, 0, s * 26)), (1.5, (0, 0, s * 20)), (2.1, (0, 0, s * -10)), (2.4, NONE))
        a.rot(f'mid_{side}', (0, (0, 0, s * -10)), (.5, (0, 0, s * -20)), (1.0, (0, 0, s * 22)), (1.6, (0, 0, s * 16)), (2.4, NONE))
    a.rot('tail_0', (0, (16, 0, 0)), (.6, (18, 0, 0)), (1.3, (-8, 0, 0)), (2.0, (-22, 0, 0)), (2.4, NONE)).rot('tail_1', (0, (12, 0, 0)), (.7, (16, 0, 0)), (1.4, (-4, 0, 0)), (2.1, (-20, 0, 0)), (2.4, NONE))
    between(a, SWIMS, SWIMS)

    a = r.anim('attack.flinch', .9, HOLD)
    a.rot('root', (0, NONE), (.12, (16, 0, 14)), (.35, (10, 0, -10)), (.9, NONE))
    for side, s in (('r', 1), ('l', -1)):
        a.rot(f'wing_{side}', (0, NONE), (.12, (0, 0, s * 34)), (.4, (0, 0, s * -12)), (.9, NONE)).rot(f'tip_{side}', (0, NONE), (.16, (0, 0, s * 40)), (.9, NONE))
    between(a, beat(20, 6), SWIMS)
    return r


def outline():
    """What one sees of it when it is underneath: 64 pixels square, the head up. Dark, and darker where it is thick."""
    q = np.zeros((80, 80), float)
    y, x = np.mgrid[0:80, 0:80] + .5
    x -= 40
    z = y - 34                                                                            # negative is ahead
    q = np.maximum(q, (np.abs(x) < 9) & (z > -24) & (z < 15))
    for a, b, front, back in ((8, 21, -14, 12), (20, 31, -10, 8), (30, 39, -5, 5)):
        q = np.maximum(q, (np.abs(x) >= a) & (np.abs(x) < b) & (z > front) & (z < back))
    q = np.maximum(q, (np.abs(np.abs(x) - 5.6) < 1.6) & (z > -31) & (z <= -23))
    q = np.maximum(q, (np.abs(x) < 1.8) & (z >= 14) & (z < 46)).astype(float)
    soft = sum(np.roll(np.roll(q, dx, 1), dy, 0) for dx in (-1, 0, 1) for dy in (-1, 0, 1)) / 9
    out = np.zeros((80, 80, 4), np.uint8)
    out[..., :3] = C('#2b3140')[:3]
    out[..., 3] = np.clip(np.rint(soft * 4) / 4 * 132, 0, 132).astype(np.uint8)
    return out


def keepsake(key, item, chance):
    """Something that tells who it was: a thing of the game with a name of its own and a line below it."""
    pool = drop(item, 1, 1, chance=chance)
    pool['entries'][0]['modifier'] = [{'type': 'minecraft:set_name', 'target': 'item_name', 'name': {'translate': key}},
                                      {'type': 'minecraft:set_lore', 'mode': 'append', 'lore': [{'translate': key + '.lore', 'color': 'gray', 'italic': True}]}]
    return pool


B = '................'
CREATURES = {
    'cloud_sheep': dict(
        name='Cloud Sheep', rig=cloud_sheep,
        voice={'ambient': ('Cloud Sheep bleats', loan('entity.sheep.ambient', .8, 1.35)), 'hurt': ('Cloud Sheep bleats', loan('entity.sheep.hurt', .8, 1.35)), 'death': ('Cloud Sheep dies', loan('entity.sheep.death', .8, 1.35))},
        sounds={'graze': ('Cloud Sheep eats of the ground', loan('entity.llama.eat', .8, .9), loan('block.wool.break', .6, 1.3)), 'rumble': ('It thunders in a sheep', loan('entity.lightning_bolt.thunder', .12, 1.6)),
                'rise': ('Cloud Sheep goes up', loan('entity.breeze.slide', .4, .8)), 'rain': ('Cloud Sheep rains', loan('weather.rain', .5, 1.4)), 'landed': ('Cloud Sheep is down again', loan('block.wool.fall', 1, 1.2))},
        loot=[drop('cloud_wool', 1, 1), drop('minecraft:mutton', 1, 2)],
        egg=('#e6eaf0', [('#d3d9e2', 6), ('#f8fafc', 5)], ([
            B, B, B, '.....wwwww......', '...wwwwwwwww....', '..wwwggwwwwww...', '..wggggggwwww...', '..gggggggggww...', '..ggggggggffff..', '...gggggggfkfk..', '....ggggg.ffpf..', '......d....ff...', '....d...d.......', '......d.........', B, B],
            dict(w='#fbfcfe', g='#878c98', f='#cbb9a7', k='#3a302c', p='#8d6f68', d='#8fb4c2')))),
    'thunderray': dict(
        name='Thunderray', rig=thunderray,
        voice={'ambient': ('Thunderray hums', loan('entity.phantom.ambient', .8, .45)), 'hurt': ('Thunderray flinches', loan('entity.phantom.hurt', .9, .55)), 'death': ('Thunderray sinks', loan('entity.phantom.death', 1, .5))},
        sounds={'thunder': ('It thunders under the ground', loan('entity.lightning_bolt.thunder', .3, .6)), 'pour': ('The ground rains away', loan('weather.rain', .8, 1)),
                'catch': ('Somebody sits on a Thunderray', loan('entity.phantom.swoop', 1, .7)), 'shock': ('It crackles', loan('entity.bee.sting', .8, .5), loan('block.redstone_torch.burnout', .8, 1.2)),
                'lash': ('A tail comes through the floor', loan('entity.player.attack.sweep', 1, .6)), 'flinch': ('Thunderray flinches', loan('entity.phantom.hurt', 1, .8)),
                'stranded': ('Thunderray beats its wings', loan('entity.cod.flop', 1.2, .5)), 'breach': ('Thunderray leaps', loan('entity.phantom.flap', 1.4, .5), loan('block.wool.break', 1.2, .5)),
                'fare': ('A fare is paid', loan('block.bell.use', .7, 1.7)), 'regrow': ('A cloud closes', loan('block.wool.place', .7, .8))},
        loot=[drop('minecraft:phantom_membrane', 0, 1), drop('aurora_dust', 0, 1), keepsake('item.frostbound.ferry_ticket', 'minecraft:paper', .08)],
        egg=('#56616d', [('#47515d', 6), ('#6a7681', 5)], ([
            B, B, '......s..s......', '......s..s......', '.....ssssss.....', '....sskssksss...', '..sssssssssssss.', '.hsssssbbsssssh.', '.hhssssbbssssshh', '...sssssssssss..', '.....ssssss.....', '.......ss.......', '.......s........', '........s.......', '........h.......', B],
            dict(s='#8d979d', k='#1b2026', h='#e0eae9', b='#a18565'))),
        spawns=(38, 1, 1), fear=16),
}
ITEMS = {}
WORDS = {'message.frostbound.on_the_ray': 'Passengers are requested to pay in coin', 'item.frostbound.ferry_ticket': 'Ferry Ticket', 'item.frostbound.ferry_ticket.lore': 'One way, one gold nugget. Room for one'}
SEEN = [dict(id='that_one_was_a_sheep', title='That One Was a Sheep', text='Watch a gray cloud rain itself white', icon='cloud_wool'),
        dict(id='room_for_one', title='Room for One', text='Pay a Thunderray its fare', icon='minecraft:gold_nugget')]
TESTS = {'wild_reefs_sheep': 900, 'wild_reefs_sheep_edge': 400, 'wild_reefs_sheep_lost': 400, 'wild_reefs_sheep_shorn': 400, 'wild_reefs_come': 400,
         'wild_reefs_ray': 1200, 'wild_reefs_ray_leaves_alone': 700, 'wild_reefs_ray_built': 700, 'wild_reefs_ray_thin': 700, 'wild_reefs_ray_dies_raining': 700,
         'wild_reefs_ray_dies_carrying': 700, 'wild_reefs_ray_unloaded': 700, 'wild_reefs_ray_friend': 700, 'wild_reefs_ray_two': 700, 'wild_reefs_ray_fare': 700,
         'wild_reefs_ray_logout': 700, 'wild_reefs_ray_filled': 700, 'wild_reefs_ray_down_there': 700,
         'wild_reefs_sheep_dug_away': 900, 'wild_reefs_sheep_hit': 600, 'wild_reefs_ray_floor': 400, 'wild_reefs_ray_lash_floor': 400, 'wild_reefs_ray_nobody': 700, 'wild_reefs_ray_rider_gone': 700}


def make():
    png(Image.fromarray(outline()), 'misc', 'thunderray_shadow')
