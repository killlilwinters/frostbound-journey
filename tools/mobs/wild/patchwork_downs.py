"""patchwork_downs: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py.

A lamb that is held together by one single thread, and the blanket eight people used to hold by the hem at the New Year's fair, with a ninth in the middle."""
import math

from wildkit import *

LAND = 'patchwork_downs'
HOLD = 'hold_on_last_frame'
NONE, FULL = (0, 0, 0), (1, 1, 1)

# The colors of the hills, washed a little paler. There is no blue among them, on purpose: snow lies on all of this.
OAT = ramp('#b3a27c', '#cbbb96', '#dccfae', '#eae0c6', n=7)
ROSE = ramp('#8f423d', '#ab5850', '#bd6d62', '#cb8377', n=7)
SAGE = ramp('#59703f', '#728a50', '#889d62', '#9eb079', n=7)
GOLD = ramp('#a57b38', '#c29748', '#d4ad60', '#e0c17c', n=7)
TWEED = ramp('#6d5744', '#866e58', '#9b846b', '#ad9880', n=7)
THREAD = ramp('#d8caa6', '#e8ddc0', '#f3ecd8', n=3)
CLOTHS = dict(o=OAT, r=ROSE, s=SAGE, g=GOLD, t=TWEED)


def knit(rng, tones, u, v, h):
    """One pixel of knitted cloth: rows of little v's one hardly sees, lighter above."""
    v_ = 0.45 if (u % 4 in (0, 3)) != (v % 3 == 1) else -0.35
    k = 3.1 + v_ + 1.3 * (.5 - v / max(1, h)) + rng.normal(0, .35)
    return C(tones[int(np.clip(round(k), 0, len(tones) - 1))])


def sewn(plan, seed, stitch=.12):
    """A piece of patchwork from a plan of letters, one for each pixel: knitted cloth, and wherever two patches meet a seam with a stitch on every other pixel."""
    rng = np.random.default_rng(seed)
    h, w = len(plan), len(plan[0])
    out = np.zeros((h, w, 4), np.uint8)
    for y in range(h):
        for x in range(w):
            cloth = CLOTHS[plan[y][x]]
            out[y, x] = knit(rng, cloth, x, y, h)
            left, up = x > 0 and plan[y][x - 1] != plan[y][x], y > 0 and plan[y - 1][x] != plan[y][x]
            if left or up:
                out[y, x] = mix(out[y, x], cloth[0], .35)
                if left and y % 3 == 1 or up and x % 3 == 1:
                    out[y, x] = mix(THREAD[1], cloth[3], stitch if cloth is not OAT else .0)
    return out


# ------------------------------------------------------------------------------------------------------ patchwork lamb
ROWS, DEEP = 7, 2                                                                         # rows of knitting from the shoulders to the tail, and how wide each is


def patchwork_lamb():
    r = Rig('patchwork_lamb', 64, seed=611, visible=(2, 2))
    root = r.bone('root')
    body = root.bone('body', (0, 8, 0))
    w, h, d = 9, 9, ROWS * DEEP
    # from the tail to the shoulders, and from the shoulders to the tail
    flank_r = sewn(['oooosssssooooo', 'oooosssssooooo', 'ggggsssssorrrr', 'ggggsssssorrrr', 'ggggooooorrrrr', 'ggggoootttrrrr', 'oooooootttoooo', 'oooooootttoooo', 'oooooootttoooo'], 31)
    flank_l = sewn(['gggggooooooooo', 'gggggooooooosss', 'gggggooooooosss', 'ggggoooooooosss', 'ooooooooooooosss', 'ttttooooooooooo', 'ttttooooooooooo', 'ttttoooooogggoo', 'oooooooooogggoo'], 58)
    back = sewn(['ooorrrroo', 'ooorrrroo', 'sssrrrroo', 'sssrrrooo', 'sssooogggg', 'sssooogggg', 'ooooooggg', 'ooootttgg', 'rrrotttoo', 'rrrotttoo', 'rrrooooss', 'rrrooooss', 'ooooooooo', 'ooooooooo'], 77)
    chest = sewn(['ooooooooo', 'ossssoooo', 'ossssoooo', 'ossssoooo', 'oooooottt', 'ggoooottt', 'ggoooottt', 'ggooooooo', 'ooooooooo'], 12)
    rump = sewn(['ooooooooo', 'oooootttt', 'rrroootttt', 'rrroootttt', 'rrroooooo', 'oooooggoo', 'oooooggoo', 'osssooooo', 'osssooooo'], 13)

    def row(k):
        def paint(f):
            f.material(OAT[1:6], grain=.6)
            f.right[:] = flank_r[:, d - DEEP * (k + 1):d - DEEP * k]                      # from back to front
            f.left[:] = flank_l[:, DEEP * k:DEEP * (k + 1)]
            f.top[:] = back[d - DEEP * (k + 1):d - DEEP * k]
            for a in (f.front, f.back):                                                   # the edge of a row: loops
                a[:] = [[mix(p, OAT[0], .75 if x % 2 else .45) for x, p in enumerate(line)] for line in a]
            if k == 0:
                f.front[:] = chest
            if k == ROWS - 1:
                f.back[:] = rump
            f.bottom[:] = [[f.pick(OAT[1:4]) for _ in range(f.w)] for _ in range(f.d)]
        return paint
    for k in range(ROWS):                                                                 # every other row stands out by a thread's breadth
        z = -6 + DEEP * k
        body.bone(f'row_{k}', (0, 7.4, z + 1)).cube((-4.5, 4.4, z), (w, h, DEEP), row(k), inflate=.02 if k % 2 else .16)

    def bare(f):
        f.material(OAT[2:], grain=.5, fall=1)
    root.bone('core', (0, 7, 0)).cube((-2.5, 4.6, -4.5), (5, 5, 11), bare)                # what is under all of it

    def patch(f):
        """The one patch that will not stay where it belongs."""
        f.material(ROSE[2:], grain=.5, fall=.6)
        for a in f.all():
            hh, ww = a.shape[:2]
            if hh < 4 or ww < 4:
                a[:] = [[mix(p, ROSE[0], .3) for p in line] for line in a]
                continue
            for y in range(hh):
                for x in range(ww):
                    if x in (0, ww - 1) or y in (0, hh - 1):
                        a[y, x] = mix(THREAD[1], ROSE[4], .1) if (x + y) % 2 == 1 else mix(a[y, x], ROSE[0], .3)
    right = body.bone('patch_right', (4.4, 8.9, .5))
    right.cube((4.0, 6.4, -2), (1, 5, 5), patch)

    tail = body.bone('tail', (0, 12, 7.8), (14, 0, 0))
    tail.cube((-1, 8.2, 7.3), (2, 4, 2), lambda f: f.material(OAT[1:], grain=.7, fall=1.2).rows(1, 2, SAGE[2:4]))

    for name, x, z, cloth in (('fr', -2.5, -3.6, SAGE), ('fl', 2.5, -3.6, OAT), ('hr', -2.5, 5, OAT), ('hl', 2.5, 5, GOLD)):
        def shank(f, cloth=cloth):
            f.material(cloth[1:], grain=.6, fall=.8)
            f.rows(4, 5, TWEED[:3])                                                       # a felt sole
            for a in f.sides():
                a[2, ::2] = [mix(THREAD[1], cloth[3], .3) for _ in a[2, ::2]]
        root.bone(f'leg_{name}', (x, 5, z)).cube((x - 1, 0, z - 1), (2, 5, 2), shank)

    head = root.bone('head', (0, 11.6, -5))

    def face(f):
        f.material(OAT[2:], grain=.45, fall=.8)
        for side, x in ((f.right, 3), (f.left, 1)):
            side[2, x] = C('#3b2c25')
        f.front[2, 0] = f.front[2, 4] = C('#3b2c25')                                      # two buttons, right at the corner
        f.bottom[:] = [[f.pick(OAT[1:4]) for _ in range(f.w)] for _ in range(f.d)]
        for side in (f.right, f.left):                                                    # the seam where the face was sewn on
            x = 0 if side is f.right else 4
            side[:, x] = [mix(side[y, x], TWEED[1], .5 if y % 2 else .15) for y in range(f.h)]
    head.cube((-2.5, 9.6, -9.6), (5, 6, 5), face)

    def muzzle(f):
        f.material(OAT[3:], grain=.4, fall=.6)
        f.front[0, 1] = C('#a5776a')                                                      # a nose of three stitches
        f.front[1, 1] = mix(OAT[4], '#a5776a', .55)
    head.cube((-1.5, 9.6, -11.4), (3, 3, 2), muzzle, inflate=-.04)

    def fleece(f):
        f.material(OAT[3:], grain=.9, fall=.9)
        for a in f.all():
            for y in range(a.shape[0]):
                for x in range(a.shape[1]):
                    if (x + 2 * y) % 4 == 0:
                        a[y, x] = mix(a[y, x], OAT[1], .3)
    tuft = head.bone('tuft', (0, 15, -7))
    tuft.cube((-3, 13.9, -8.3), (6, 3, 4), fleece, inflate=.22)                           # pulled down over the ears like a cap
    tuft.cube((-1.5, 14.6, -9.8), (3, 2, 2), fleece, inflate=.1)
    for side, sx, cloth in (('r', -1, ROSE), ('l', 1, SAGE)):
        def flap(f, cloth=cloth):
            f.material(cloth[1:], grain=.5, fall=.9)
            f.back[:] = [[f.pick(OAT[2:5]) for _ in range(f.w)] for _ in range(f.h)]
            f.front[0, 1::2] = [mix(THREAD[1], cloth[3], .3) for _ in f.front[0, 1::2]]
        ear = head.bone(f'ear_{side}', (sx * 2.4, 13.4, -7), (0, 0, sx * 20))
        ear.cube((sx * 4.6 - 2.5, 12, -7.5), (5, 2, 1), flap, mirror=sx > 0)
    wrong = head.bone('patch_wrong', (1.5, 12.6, -9.6))                                    # over one eye and round the corner of its cheek
    wrong.cube((-1.5, 10.6, -10.1), (4, 4, 1), patch)
    wrong.cube((2.02, 10.6, -10.1), (1, 4, 4), patch, inflate=-.02)

    # -------------------------------------------------------------------------------------------------- how it moves
    SMALL = .5

    def wound(a, *keys, tail_=True):
        """How much of it has come off at which time: 0 is all of it there, 1 is a very small lamb."""
        def at(p):
            return lambda k: float(np.clip(ROWS - k - p * ROWS, 0, 1))                       # the row at the tail goes first
        fine = []
        for (t0, p0), (t1, p1) in zip(keys, keys[1:]):
            n = max(1, int(round(abs(p1 - p0) * ROWS * 2)))
            fine += [(t0 + (t1 - t0) * i / n, p0 + (p1 - p0) * i / n) for i in range(n)]
        fine.append(keys[-1])
        for k in range(ROWS):
            line = []
            for t, p in fine:
                s = at(p)(k)
                line.append((t, (0, 0, 0) if s <= 0 else (.6 + .4 * s, .6 + .4 * s, 1)))
            a.scale(f'row_{k}', *line)
        a.scale('patch_right', *[(t, FULL if at(p)(3) > .4 and at(p)(4) > 0 else NONE) for t, p in fine])
        a.scale('root', *[(t, (1 - (1 - SMALL) * p,) * 3) for t, p in fine])
        a.scale('head', *[(t, (1 + .22 * p,) * 3) for t, p in fine])                      # the smaller a lamb, the bigger its head
        a.pos('tail', *[(t, (0, -2.6 * min(1, p * 3), -1.6 * min(1, p * 3))) for t, p in fine])

    def usual(a, long, wrong_=False):
        a.scale('patch_wrong', (0, FULL if wrong_ else NONE), (long, FULL if wrong_ else NONE))
        if wrong_:
            a.scale('patch_right', (0, NONE), (long, NONE))

    def idle(name, wrong_):
        a = r.anim(name, 4.0, True)
        a.wave('body', (0, 0, .8)).wave('head', (2.2, 0, 0), phase=.1).wave('ear_r', (0, 0, 3), phase=.3).wave('ear_l', (0, 0, 3), phase=.8)
        a.rot('tail', (0, NONE), (2.4, NONE), (2.5, (0, 0, 22)), (2.6, (0, 0, -22)), (2.7, (0, 0, 20)), (2.8, (0, 0, -16)), (2.95, NONE), (4, NONE))
        usual(a, 4, wrong_)
    idle('misc.idle', False)
    idle('misc.idle_wrong', True)

    a = r.anim('misc.snag', 1.2, HOLD)                                                    # something holds it for a moment. Then it does not
    a.rot('body', (0, NONE), (.2, (3, 0, 0)), (.35, (-6, 5, 0)), (.55, (4, 0, 0)), (.8, NONE), (1.2, NONE)).pos('root', (0, NONE), (.2, (0, 0, -1.4)), (.35, (0, 0, .6)), (.55, (0, 0, -1)), (.8, NONE), (1.2, NONE))
    a.rot('head', (0, NONE), (.2, (8, 0, 0)), (.38, (-16, 0, 0)), (.6, (-4, 26, 0)), (.95, (-4, 26, 0)), (1.15, NONE), (1.2, NONE))
    a.rot('ear_r', (0, NONE), (.4, (0, 0, 34)), (.7, NONE), (1.2, NONE)).rot('ear_l', (0, NONE), (.4, (0, 0, -34)), (.7, NONE), (1.2, NONE))
    for leg, turn in (('fr', -10), ('fl', 12), ('hr', 14), ('hl', -8)):
        a.rot(f'leg_{leg}', (0, NONE), (.35, (turn, 0, 0)), (.8, NONE), (1.2, NONE))
    usual(a, 1.2)

    a = r.anim('misc.unravel', 5.0, HOLD)                                                 # it goes its way. One row, and one more
    wound(a, (0, 0), (.3, 0), (4.7, 1), (5.0, 1))
    a.rot('body', *[(.25 * k, (0, (3 - .1 * k) * (1 if k % 2 else -1), 0)) for k in range(21)])
    a.rot('head', (0, NONE), (1.2, (4, -10, 0)), (2.4, (-8, 6, 0)), (3.6, (2, 12, 0)), (4.4, (-10, 0, 0)), (5, NONE))
    usual(a, 5)

    a = r.anim('misc.notice', 3.0, HOLD)                                                  # a draft. It looks at its left side, at its right side, at the thread. At you
    wound(a, (0, 1), (3.0, 1))
    a.rot('head', (0, NONE), (.35, NONE), (.5, (-14, 0, 0)), (.75, (10, 58, 0)), (1.05, (10, 58, 0)), (1.25, (10, -58, 0)), (1.55, (10, -58, 0)), (1.7, (24, -72, 0)), (2.05, (24, -72, 0)), (2.2, (-8, 0, 0)), (3.0, (-8, 0, 0)))
    a.rot('ear_r', (0, NONE), (.5, (0, 0, 30)), (.8, NONE), (2.2, NONE), (2.3, (0, 0, 62)), (3, (0, 0, 58))).rot('ear_l', (0, NONE), (.5, (0, 0, -30)), (.8, NONE), (2.2, NONE), (2.3, (0, 0, -62)), (3, (0, 0, -58)))
    a.pos('body', (0, NONE), (3, NONE))
    a.pos('root', (0, NONE), (2.15, NONE), (2.27, (0, 2.6, 0)), (2.4, NONE), (3, NONE)).rot('tail', (0, NONE), (2.2, NONE), (2.3, (60, 0, 0)), (3, (52, 0, 0)))
    usual(a, 3)

    a = r.anim('misc.rewind', 4.5, HOLD)                                                  # backward, very fast, and turning a little with every row
    wound(a, (0, 1), (.15, 1), (4.35, 0), (4.5, 0))
    a.rot('body', *[(.15 * k, (0, 0, 7 * (1 if k % 2 else -1) if 0 < k < 30 else 0)) for k in range(31)])
    a.rot('head', (0, (-8, 0, 0)), (.3, (12, 30, 0)), (1.6, (12, 26, 0)), (1.9, (12, -30, 0)), (3.4, (12, -26, 0)), (3.8, NONE), (4.5, NONE))
    a.rot('ear_r', (0, (0, 0, 58)), (.4, (0, 0, 10)), (4.5, NONE)).rot('ear_l', (0, (0, 0, -58)), (.4, (0, 0, -10)), (4.5, NONE)).rot('tail', (0, (52, 0, 0)), (.35, (52, 0, 0)), (.8, (20, 0, 0)), (4.2, (20, 0, 0)), (4.5, NONE))
    usual(a, 4.5)

    a = r.anim('misc.wrong', 3.0, HOLD)                                                   # a good shake, and everything is where it was. Nearly
    shake = [(.1 + .09 * k, (0, 0, 16 * (1 if k % 2 else -1) * (1 - k / 12))) for k in range(9)]
    a.rot('body', (0, NONE), *shake, (.95, NONE), (3, NONE)).rot('tail', (0, NONE), *[(t + .04, (0, 0, -1.6 * z)) for t, (x, y, z) in shake], (1, NONE), (3, NONE))
    a.rot('head', (0, NONE), *[(t + .03, (6, 0, -1.4 * z)) for t, (x, y, z) in shake], (.98, (-6, 0, 0)), (1.35, (-6, 0, 0)), (1.6, (8, 56, 0)), (2.0, (8, 56, 0)), (2.2, (0, 0, 0)), (2.5, (0, 0, 14)), (3, (0, 0, 14)))
    a.rot('ear_r', (0, NONE), *[(t + .05, (0, 0, 30 if z > 0 else 0)) for t, (x, y, z) in shake], (1, NONE), (2.3, NONE), (2.45, (0, 0, 24)), (3, (0, 0, 20)))
    a.rot('ear_l', (0, NONE), *[(t + .05, (0, 0, -30 if z < 0 else 0)) for t, (x, y, z) in shake], (1, NONE), (3, NONE))
    a.scale('patch_right', (0, FULL), (.5, FULL), (.54, NONE), (3, NONE)).scale('patch_wrong', (0, NONE), (.78, NONE), (.86, (1.25, 1.25, 1.25)), (.98, FULL), (3, FULL))

    a = r.anim('misc.mended', 2.0, HOLD)                                                  # somebody has helped. Everything at once, and it did not even hurt
    wound(a, (0, 1), (.2, 1), (1.1, 0), (2.0, 0))
    a.pos('root', (0, NONE), (.2, NONE), (.4, (0, 2, 0)), (.55, NONE), (.75, (0, 2.6, 0)), (.92, NONE), (1.1, (0, 5, 0)), (1.32, NONE), (1.45, (0, 2.4, 0)), (1.6, NONE), (2, NONE))
    a.rot('body', (0, NONE), (.4, (-8, 0, 6)), (.75, (-8, 0, -6)), (1.1, (-14, 0, 0)), (1.32, (6, 0, 0)), (1.5, NONE), (2, NONE))
    a.rot('head', (0, NONE), (.3, (-10, 0, 0)), (1.1, (-24, 0, 0)), (1.35, (10, 0, 0)), (1.6, (-6, 0, 10)), (2, NONE))
    a.rot('ear_r', (0, NONE), (1.05, NONE), (1.2, (0, 0, 70)), (1.4, NONE), (2, NONE)).rot('ear_l', (0, NONE), (1.05, NONE), (1.2, (0, 0, -70)), (1.4, NONE), (2, NONE))
    a.rot('tail', (0, NONE), *[(.3 + .1 * k, (0, 0, 24 * (1 if k % 2 else -1))) for k in range(15)], (2, NONE))
    usual(a, 2)
    return r


# ------------------------------------------------------------------------------------------------------ the coverlet
N, TILE = 6, 8                                                                            # so many pieces to a side, each half a block wide: the whole is three blocks square
RIM = ramp('#7f8d92', '#a5b3b6', '#c9d4d5', '#e6edec', n=6)
ICE = ramp('#5b7884', '#7d9ca6', '#a4bfc5', '#cadde0', n=6)
SNOW = ramp('#dfe8ea', '#eaf1f1', '#f5f9f8', n=4)


def coverlet():
    r = Rig('coverlet', 128, seed=937, visible=(4, 3))
    root = r.bone('root')
    side = N * TILE

    def meadow():
        """The top of it. The very patches of the hills, only that they are a quarter too small, that none of them is dark blue, and that the snow on them ends in front of a seam that goes all the way round."""
        rng = np.random.default_rng(937)
        turf = {k: np.asarray(Image.open(f'{ASSETS}/textures/block/quilted_turf_{k}.png').convert('RGBA')) for k in ('red', 'green', 'cream', 'gold')}
        names, patch = list(turf), 12
        lay = [['green', 'cream', 'gold', 'green'], ['gold', 'green', 'red', 'cream'], ['cream', 'red', 'green', 'gold'], ['green', 'gold', 'cream', 'red']]
        out = np.zeros((side, side, 4), np.uint8)
        drift = riglib._smooth(rng, side, side, 9) + .35 * riglib._smooth(rng, side, side, 4)
        for y in range(side):
            for x in range(side):
                u, v = x % patch, y % patch
                tone = turf[lay[y // patch][x // patch]]
                px = tone[v if v < 8 else v + 4, u if u < 8 else u + 4]
                off = min(x, y, side - 1 - x, side - 1 - y)
                px = mix(px, '#cfd9da', .10 + .05 * float(rng.random()))                   # it has been lying out here for a while
                snow = drift[y, x] + min(off - 5, 9) * .16
                if off > 4 and snow > .34:
                    px = SNOW[int(np.clip(round(1.6 + drift[y, x] * .6 + rng.normal(0, .4)), 0, 3))]
                elif off > 4 and snow > -.12:
                    px = mix(px, SNOW[1], .62 if snow > .1 else .34)
                if off in (1, 2):                                                          # and this is the seam
                    along = (x if min(y, side - 1 - y) <= 2 else y) % 6
                    px = mix(THREAD[1], '#b9a77f', .15 * along) if off == 1 and along < 4 else mix(px, '#3a3326', .22)
                elif off == 0:
                    px = mix(px, '#3a3326', .18)
                out[y, x] = px
        return out
    top = meadow()

    def under(f):                                                                         # the lining, quilted in squares
        f.material(TWEED[1:5], grain=.5)
        for y in range(f.d):
            for x in range(f.w):
                if x % 8 == 4 and y % 4 < 2 or y % 8 == 4 and x % 4 < 2:
                    f.bottom[y, x] = mix(f.bottom[y, x], THREAD[1], .5)

    cloth = root.bone('cloth')
    for i in range(N):
        for j in range(N):
            x, z = -side / 2 + TILE * i, -side / 2 + TILE * j

            def paint(f, i=i, j=j):
                under(f)
                a = top[side - TILE * (j + 1):side - TILE * j, TILE * i:TILE * (i + 1)]
                f.top[:] = a
                for s_, line, hem in ((f.front, a[-1], j == 0), (f.back, a[0][::-1], j == N - 1), (f.left, a[::-1, -1], i == N - 1), (f.right, a[:, 0], i == 0)):
                    s_[0] = [mix(p, '#2f2a20', .12) if hem else p for p in line]
                    s_[1] = [mix(p, TWEED[1], .55) if hem else p for p in line]
                    if not hem:                                                            # where two pieces bend away from each other one looks at cloth, not into a crack
                        s_[2] = line
            cloth.bone(f't{i}{j}', (x + TILE / 2, 2.6, z + TILE / 2)).cube((x, -.4, z), (TILE, 3, TILE), paint)

    def stake(f):
        f.material(ICE, grain=.9, fall=-1.2)
        f.frost(RIM[3:], .5, depth=2)
    for name, sx, sz in (('nr', -1, -1), ('nl', 1, -1), ('fr', -1, 1), ('fl', 1, 1)):       # what holds the corners now
        x, z = sx * 22.4, sz * 22.4
        arm = root.bone(f'stake_{name}', (x, 0, z), (sz * -6, 0, sx * -6))
        arm.cube((x - 1.5, -1, z - 1.5), (3, 9, 3), stake, share='stake')
        arm.cube((x - 1, 7.6, z - 1), (2, 6, 2), stake, share='stake2')
        arm.cube((x - 2, 9.4, z - 2), (4, 2, 4), lambda f: f.material(TWEED[1:6], grain=.7), share='knot')      # the corner is knotted round it

    def face(w, h, seed):
        plan = [['gsor'[(x // 6 + 2 * (y // 6) + seed) % 4] for x in range(w)] for y in range(h)]
        return sewn(plan, 400 + seed)

    # rolled up: this is how it gets about
    roll = root.bone('roll', (0, 6.4, 0))

    def rolled(k):
        def paint(f):
            f.material(TWEED[1:5], grain=.6)
            for n_, s_ in enumerate((f.top, f.bottom)):
                s_[:] = face(22, 5, k + 4 * n_)[:, ::1]
                for y in range(5):
                    for x in range(22):
                        if f.rng.random() < .16:
                            s_[y, x] = mix(s_[y, x], SNOW[2], .6)
                    s_[y, 0] = s_[y, 21] = mix(s_[y, 2], '#3a3326', .3)
                    s_[y, 1] = s_[y, 20] = C(THREAD[1]) if y < 3 else mix(s_[y, 2], '#3a3326', .15)
            for s_ in (f.left, f.right):                                                  # the turns, one inside the other
                for y in range(12):
                    for x in range(5):
                        far = math.hypot(x - 2, y - 5.5)
                        s_[y, x] = f.pick(TWEED[1:3]) if far % 2.6 < 1.1 else f.pick(OAT[2:5])
        return paint
    for k in range(4):                                                                    # four boards crossed: a roll with eight sides
        roll.cube((-11, .4, -2.5), (22, 12, 5), rolled(k), rot=(45 * k, 0, 0), pivot=(0, 6.4, 0), inflate=-.05 * k)
    flap = roll.bone('flap', (0, 12, 2), (-14, 0, 0))
    flap.cube((-9, 11.6, 1.6), (18, 1, 6), lambda f: (f.material(TWEED[1:5], grain=.6), f.top.__setitem__(slice(None), face(18, 6, 2)), f.frost(SNOW, .5, depth=1)))
    for k, (x, long) in enumerate(((-7, 3), (-2, 4), (3, 2), (6.5, 4))):                    # it has not been dry for a long time
        flap.cube((x - .5, 11.8 - long, 6.4), (1, long, 1), lambda f: f.material(ICE[2:], grain=.6, fall=-1), inflate=-.12)

    # folded in: four sides stand up round somebody and are tied at the neck
    bundle = root.bone('bundle')
    for name, turn in (('front', 0), ('left', 90), ('back', 180), ('right', 270)):
        wide = 18 if name in ('front', 'back') else 14
        hinge = bundle.bone(f'turn_{name}', (0, 0, 0), (0, turn, 0))
        wall = hinge.bone(f'wall_{name}', (0, .5, -8))

        def cloth_(f, wide=wide, turn=turn):
            f.material(TWEED[1:5], grain=.6)
            f.front[:] = face(wide, 18, turn // 90)
            for y in range(18):
                for x in range(wide):
                    if f.rng.random() < .10 + .02 * max(0, 6 - y):
                        f.front[y, x] = mix(f.front[y, x], SNOW[2], .6)
            f.back[:] = [[f.pick(OAT[1:4]) for _ in range(wide)] for _ in range(18)]
        wall.cube((-wide / 2, .3, -9), (wide, 18, 2), cloth_)
        lid = wall.bone(f'lid_{name}', (0, 18, -8))
        lid.cube((-wide / 2 + 1, 17.6, -8.7), (wide - 2, 6, 1), lambda f, wide=wide: (f.material(TWEED[1:5], grain=.6), f.front.__setitem__(slice(None), face(wide - 2, 6, 1 + turn // 90))))
    cord = bundle.bone('cord', (0, 17, 0))
    for sx, sz, w, d_ in ((0, -1, 20, 1), (0, 1, 20, 1), (-1, 0, 1, 18), (1, 0, 1, 18)):
        cord.cube((sx * 9.6 - w / 2, 16.2, sz * 9.6 - d_ / 2), (w, 1, d_), lambda f: f.material(THREAD, grain=.9), inflate=.1)

    # -------------------------------------------------------------------------------------------------- how it moves
    half = side / 2

    def field(a, times, height, there=lambda x, z, t: 1.0, over=None):
        """The cloth is a surface: every piece lies in it, turned as the surface is at that place, and drawn out a little so that no gap opens. It is as good as one piece."""
        for i in range(N):
            for j in range(N):
                x, z = -half + TILE * (i + .5), -half + TILE * (j + .5)
                pos, rot, size = [], [], []
                for t in times:
                    y = height(x, z, t)
                    gx = (height(x + 4, z, t) - height(x - 4, z, t)) / 8
                    gz = (height(x, z + 4, t) - height(x, z - 4, t)) / 8
                    on = there(x, z, t)                                                    # how much of the piece there is; what is missing has been taken from its far side
                    bow = min(.05, .5 * (abs(gx) + abs(gz))) + min(.08, .35 * abs(height(x + 4, z, t) + height(x - 4, z, t) - 2 * y) / 8 + .35 * abs(height(x, z + 4, t) + height(x, z - 4, t) - 2 * y) / 8)
                    dx, dy, rz = over(x, z, t) if over else NONE
                    pos.append((t, (dx, y + dy, -(1 - on) * TILE / 2)))
                    rot.append((t, (math.degrees(math.atan(gz)), 0, rz - math.degrees(math.atan(gx)))))
                    now = (math.hypot(1, gx) + bow, 1, max(.001, (math.hypot(1, gz) + bow) * on))
                    was = size[-1][1] if size else None
                    if on <= 0 and (was is None or was == NONE):
                        now = NONE
                    elif was == NONE:                                                      # it comes out as a line, and goes as one
                        size.append((size[-1][0] + .002, (now[0], 1, .001)))
                    size.append((t, now))
                    if on <= 0 and now != NONE:
                        size.append((t + .002, NONE))
                pos, rot, size = thin(pos, .06), thin(rot, .8), thin(size, .012)
                still = lambda keys, rest: all(max(abs(v - w) for v, w in zip(k[1], rest)) < 1e-3 for k in keys)
                b = f't{i}{j}'
                if not still(pos, NONE):
                    a.pos(b, *pos)
                if not still(rot, NONE):
                    a.rot(b, *rot)
                if not still(size, FULL):
                    a.scale(b, *size)
        a.dense = True

    def hidden(a, long, *bones):
        for b in bones:
            a.scale(b, (0, NONE), (long, NONE))

    STAKES = ('stake_nr', 'stake_nl', 'stake_fr', 'stake_fl')

    def smooth(v):
        v = max(0.0, min(1.0, v))
        return v * v * (3 - 2 * v)

    def curve(keys):
        def at(t):
            if t <= keys[0][0]:
                return keys[0][1]
            for (t0, v0), (t1, v1) in zip(keys, keys[1:]):
                if t <= t1:
                    return v0 + (v1 - v0) * smooth((t - t0) / (t1 - t0))
            return keys[-1][1]
        return at

    def corner(x, z):
        """1 at the corners, nothing in the middle, and between two corners the hem hangs through. Flat pieces only fit together without a step on a surface that has no twist: all of them are sums of something along x and something along z."""
        return ((x / half) ** 2 + (z / half) ** 2) / 2

    def middle(x, z):
        return max(0.0, 1 - ((x / half) ** 2 + (z / half) ** 2))

    def held_up(a, long, corners, bulge, times):
        c, m = curve(corners), curve(bulge)
        field(a, times, lambda x, z, t: 10.5 * c(t) * corner(x, z) + m(t) * middle(x, z))
        for s_ in STAKES:
            a.scale(s_, *[(t, (max(.001, min(1, c(t) * 2)), max(.001, c(t)), max(.001, min(1, c(t) * 2))) if c(t) > .02 else NONE) for t in times])
    every = lambda long, step=.1: [round(k * step, 3) for k in range(int(round(long / step)) + 1)]

    a = r.anim('misc.idle', 6.0, True)                                                    # a piece of meadow. Once in a while it breathes
    field(a, every(6, .3), lambda x, z, t: .9 * math.sin(math.pi * min(1, max(0, (t - 3.3) / 2.1))) ** 2 * middle(x, z) if abs(x) < half and abs(z) < half else 0)
    hidden(a, 6, 'roll', 'bundle', *STAKES)

    a = r.anim('attack.tense', .9, HOLD)                                                  # the hem comes up, by jerks
    held_up(a, .9, [(0, 0), (.15, .3), (.25, .26), (.42, .62), (.52, .57), (.75, 1), (.9, .96)], [(0, 0), (.9, 0)], every(.9, .05))
    hidden(a, .9, 'roll', 'bundle')

    for name, long, high in (('attack.throw', .8, 13), ('attack.throw_high', .95, 15), ('attack.throw_higher', 1.1, 17)):      # through, and up. Each time higher than the last time
        a = r.anim(name, long, HOLD)
        held_up(a, long, [(0, .96), (.2, .72), (.3, 1.12), (.48, .94), (.62, 1.0), (long, .96)], [(0, 0), (.2, 0), (.32, high), (.44, 5), (.54, 8), (.68, 1), (long, 0)], every(long, .05))
        hidden(a, long, 'roll', 'bundle')

    def gathered(a, *keys):
        """All of the cloth drawn in to the foot of the bundle, or let out of it again: 1 is spread out, 0 is no wider than what stands in the middle."""
        a.scale('cloth', *[(t, NONE if p is None else (.36 + .64 * p, .6 + .4 * p, .36 + .64 * p)) for t, p in keys])

    a = r.anim('attack.fold', .8, HOLD)                                                   # the hem closes over whoever is in it: the cloth runs in to the middle from all sides and stands up there
    c = curve([(0, .96), (.4, 2.0)])
    field(a, every(.8, .05), lambda x, z, t: 10.5 * c(t) * corner(x, z))
    gathered(a, (0, 1), (.16, 1), (.46, 0), (.5, None), (.8, None))
    for s_ in STAKES:
        a.scale(s_, (0, FULL), (.1, FULL), (.28, (.7, .1, .7)), (.32, NONE), (.8, NONE))
    a.scale('bundle', (0, NONE), (.16, NONE), (.17, (.5, .1, .5)), (.42, (1.02, .96, 1.02)), (.5, FULL), (.8, FULL))
    for k, name in enumerate(('front', 'back', 'left', 'right')):
        a.rot(f'wall_{name}', (0, (78, 0, 0)), (.17, (78, 0, 0)), (.44 + .04 * k, (-6, 0, 0)), (.56 + .04 * k, (0, 0, 0)), (.8, NONE))
        a.rot(f'lid_{name}', (0, NONE), (.44, NONE), (.62 + .03 * k, (-66, 0, 0)), (.8, (-58, 0, 0)))
    a.scale('cord', (0, NONE), (.55, NONE), (.6, (1.2, 1, 1.2)), (.72, (.98, 1, .98)), (.8, FULL))
    hidden(a, .8, 'roll')

    a = r.anim('attack.held', 1.0, True)                                                  # whoever is in there does not like it
    hidden(a, 1, 'roll', 'cloth', *STAKES)
    a.scale('bundle', (0, FULL), (.3, (1.05, .95, 1.05)), (.48, (.86, 1.08, .86)), (.6, (1.06, .96, 1.06)), (.74, (.98, 1.02, .98)), (1, FULL))            # it breathes in, and squeezes: that is when it hurts
    a.rot('bundle', (0, NONE), (.12, (0, 0, 5)), (.3, (4, 0, -4)), (.48, NONE), (.6, (-6, 0, 4)), (.76, (4, 0, -5)), (.9, (-1, 0, 2)), (1, NONE))
    for k, name in enumerate(('front', 'back', 'left', 'right')):                             # and somebody pushes from inside, now here and now there
        kick = [(0, NONE), (.05 + .06 * k, NONE), (.13 + .06 * k, (11, 0, 0)), (.24 + .06 * k, (1, 0, 0)), (.48, (-3, 0, 0)), (.58 + .05 * (3 - k), (9, 0, 0)), (.72 + .05 * (3 - k), NONE), (1, NONE)]
        a.rot(f'wall_{name}', *kick).rot(f'lid_{name}', (0, (-58, 0, 0)), (.3, (-50, 0, 0)), (.48, (-68, 0, 0)), (.62, (-48, 0, 0)), (1, (-58, 0, 0)))

    a = r.anim('attack.open', .7, HOLD)                                                   # it falls open
    hidden(a, .7, 'roll')
    a.scale('bundle', (0, FULL), (.12, FULL), (.46, (.6, .1, .6)), (.48, NONE), (.7, NONE)).scale('cord', (0, FULL), (.06, (1.3, 1, 1.3)), (.1, NONE), (.7, NONE))
    for k, name in enumerate(('front', 'back', 'left', 'right')):
        a.rot(f'wall_{name}', (0, NONE), (.1, (-6, 0, 0)), (.42, (80, 0, 0)), (.7, (80, 0, 0))).rot(f'lid_{name}', (0, (-58, 0, 0)), (.2, NONE), (.7, NONE))
    c = curve([(0, 2.0), (.12, 2.0), (.55, .8), (.7, .96)])                                  # the corners are still tied. They let go in what comes next
    field(a, every(.7, .05), lambda x, z, t: 10.5 * c(t) * corner(x, z))
    gathered(a, (0, None), (.1, None), (.12, 0), (.5, 1.03), (.6, 1), (.7, 1))
    for s_ in STAKES:
        a.scale(s_, (0, NONE), (.22, NONE), (.26, (.7, .1, .7)), (.5, (1, 1.08, 1)), (.6, FULL), (.7, FULL))

    def crumpled(x, z):
        """As one leaves a blanket in the morning."""
        return 5.4 * math.exp(-((x - 5) / 13) ** 2) + 3.6 * math.exp(-((z + 6) / 14) ** 2) - .9

    a = r.anim('attack.limp', 2.6, HOLD)                                                  # nobody in it. It lies there as it fell, and then it pulls itself straight
    c, m = curve([(0, .96), (.12, 1.02), (.42, 0)]), curve([(0, 0), (.12, 0), (.42, 1.2), (.56, 1), (1.9, 1), (2.05, 1.15), (2.5, 0), (2.6, 0)])
    field(a, every(2.6, .05), lambda x, z, t: 10.5 * c(t) * corner(x, z) + m(t) * crumpled(x, z))
    for s_ in STAKES:
        a.scale(s_, (0, FULL), (.14, FULL), (.46, (.7, .1, .7)), (.5, NONE), (2.6, NONE))
    hidden(a, 2.6, 'roll', 'bundle')

    def folded(turn, late):
        """The two sides laid over onto the middle, turn(t) from 0 to 1, the one on top of the other."""
        def over(x, z, t):
            if abs(x) < 8:
                return NONE
            far, way, k = abs(x) - 8, 1 if x > 0 else -1, turn(t if x < 0 else t + late)
            a_ = math.radians(179.5 * k)
            return way * (8 + far * math.cos(a_)) - x, far * math.sin(a_) + (3.12 if x > 0 else .06) * k, -way * math.degrees(a_)
        return over

    a = r.anim('misc.roll_up', 1.2, HOLD)                                                 # the sides in, and then from the far hem to the near one
    left = lambda z, edge: max(0.0, min(1.0, (edge - (z - TILE / 2)) / TILE))
    edge = curve([(0, half + 2), (.3, half + 2), (.95, -half)])
    field(a, every(1.2, .05), lambda x, z, t: 0, lambda x, z, t: left(z, edge(t)), folded(lambda t: smooth(t / .3), -.06))
    a.pos('roll', (0, (0, -4, half)), (.3, (0, -4, half)), (.95, (0, 0, -half + 5)), (1.05, (0, 1.5, -5)), (1.14, (0, 0, 0)), (1.2, NONE))
    a.rot('roll', (0, NONE), (.3, NONE), (.95, (-560, 0, 0)), (1.14, (-720, 0, 0)), (1.2, (-720, 0, 0))).scale('roll', (0, NONE), (.24, NONE), (.25, (.7, .04, .04)), (.42, (.74, .34, .34)), (.95, FULL), (1.2, FULL))
    a.scale('cloth', (0, FULL), (.97, FULL), (.98, NONE), (1.2, NONE))
    hidden(a, 1.2, 'bundle', *STAKES)

    a = r.anim('misc.roll_out', .9, HOLD)
    edge = curve([(0, -half), (.18, -half + 3), (.52, half + 1)])
    field(a, every(.9, .05), lambda x, z, t: 2.4 * middle(x, z) * math.sin(math.pi * min(1, max(0, (t - .7) / .2))), lambda x, z, t: left(z, edge(t)), folded(lambda t: 1 - smooth((t - .5) / .28), .06))
    a.scale('cloth', (0, NONE), (.17, NONE), (.18, FULL), (.9, FULL)).pos('roll', (0, NONE), (.18, (0, 0, -half + 6)), (.52, (0, -2, half)), (.9, (0, -2, half))).rot('roll', (0, NONE), (.18, (-90, 0, 0)), (.52, (470, 0, 0)), (.9, (470, 0, 0)))
    a.scale('roll', (0, FULL), (.18, FULL), (.46, (.74, .34, .34)), (.57, (.7, .04, .04)), (.58, NONE), (.9, NONE))
    hidden(a, .9, 'bundle', *STAKES)

    a = r.anim('misc.rolled', 2.0, True)                                                  # it lies on its loose end. The renderer turns it when it rolls
    hidden(a, 2, 'cloth', 'bundle', *STAKES)
    a.wave('flap', (5, 0, 0))

    a = r.anim('attack.bump', .7, HOLD)                                                   # over somebody's feet
    hidden(a, .7, 'cloth', 'bundle', *STAKES)
    a.rot('root', (0, NONE), (.7, NONE)).pos('root', (0, NONE), (.18, (0, 0, 5)), (.36, (0, 7, -6)), (.5, (0, 0, -3)), (.7, NONE)).rot('roll', (0, NONE), (.18, (50, 0, 0)), (.5, (-360, 0, 0)), (.7, (-360, 0, 0)))
    return r


def thin(keys, slack):
    """Leaves out every key that lies on the line between its neighbors anyway."""
    keep, k = [keys[0]], 0
    while k < len(keys) - 1:
        end = len(keys) - 1
        while end > k + 1:
            (t0, a), (t1, b) = keys[k], keys[end]
            if all(abs(v[i] - (a[i] + (b[i] - a[i]) * (t - t0) / (t1 - t0))) <= slack for t, v in keys[k + 1:end] for i in range(3)):
                break
            end -= 1
        k = end
        keep.append((keys[k][0], tuple(round(v, 2) for v in keys[k][1])))
    return keep


def wool(*tones):
    """An item entry: so many of the yarn of the hills."""
    return drop('thermal_knit_yarn', *tones)


def tossing_blanket():
    """It has been one all the time."""
    key, pool = 'item.frostbound.tossing_blanket', drop('quilted_tapestry', 1, 1, chance=.08)
    pool['entries'][0]['modifier'] = [{'type': 'minecraft:set_name', 'target': 'item_name', 'name': {'translate': key}},
                                      {'type': 'minecraft:set_lore', 'mode': 'append', 'lore': [{'translate': key + '.lore', 'color': 'gray', 'italic': True}]}]
    return pool


CREATURES = {
    'patchwork_lamb': dict(
        name='Patchwork Lamb', rig=patchwork_lamb,
        voice={'ambient': ('Patchwork Lamb bleats', loan('entity.sheep.ambient', .6, 1.5)), 'hurt': ('Patchwork Lamb hurts', loan('entity.sheep.hurt', .7, 1.5)), 'death': ('Patchwork Lamb comes apart', loan('entity.sheep.death', .6, 1.5), loan('block.wool.break', 1, .8))},
        sounds={'snag': ('A thread catches', loan('block.wool.break', 1, 1.5)), 'unravel': ('Something unravels', loan('item.lead.break', .4, 1.5), loan('block.wool.step', .8, 1.6)),
                'notice': ('Patchwork Lamb notices a draft', loan('entity.sheep.ambient', .8, 1.2)), 'wind': ('Yarn is wound up', loan('entity.fishing_bobber.retrieve', .5, 1.4)),
                'shake': ('Patchwork Lamb shakes itself', loan('entity.wolf.shake', .5, 1.4)), 'mend': ('Patchwork Lamb is whole again', loan('ui.loom.take_result', 1, 1.2))},
        loot=[wool(1, 2), drop('minecraft:string', 0, 2)],
        egg=('#d3c6a4', [('#aa675d', 5), ('#7b8a5c', 4)], ([
            '................', '................', '................', '......ss........', '.....s..s.......', '.....s...s......', '......ssss......', '................', '................', '.....k....k.....',
            '................', '.......nn.......', '................', '................', '................', '................'], dict(s='#efe3c4', k='#33291f', n='#8d6f55')))),
    'coverlet': dict(
        name='Coverlet', rig=coverlet,
        voice={'ambient': ('Coverlet rustles', loan('block.wool.step', .9, .6)), 'hurt': ('Coverlet tears', loan('block.wool.break', 1, .7)), 'death': ('Coverlet falls apart', loan('block.wool.break', 1.2, .5), loan('item.lead.break', .8, .6))},
        sounds={'tense': ('A hem is pulled tight', loan('item.crossbow.loading_middle', 1, .7), loan('entity.creaking.sway', .7, .8)), 'throw': ('Somebody is tossed', loan('entity.breeze.jump', .8, .8), loan('entity.ender_dragon.flap', .5, 1.3)),
                'fold': ('A blanket closes', loan('item.bundle.insert', 1, .6), loan('item.armor.equip_leather', 1, .7)), 'limp': ('A blanket goes limp', loan('block.wool.fall', 1.2, .6)),
                'spread': ('Cloth is spread', loan('item.armor.equip_leather', .8, .6)), 'bump': ('Something soft bumps into somebody', loan('block.wool.hit', 1.4, .6)), 'cut': ('A seam is cut', loan('entity.sheep.shear', 1, .8))},
        loot=[wool(1, 3), drop('minecraft:string', 1, 3), tossing_blanket()],
        egg=('#7b8a5c', [('#b8924e', 6), ('#aa675d', 5)], ([
            '................', '................', '.....s.s.s......', '....s.www.s.....', '......wwwww.....', '...s.wwwwww.s...', '.....wwwwww.....', '...s..wwwww.s...', '....swwwww......', '...s..www...s...',
            '................', '....s.s.s.s.....', '................', '................', '................', '................'], dict(s='#efe3c4', w='#eef4f4'))),
        spawns=(45, 1, 1), fear=8),
}
ITEMS = {}
WORDS = {'item.frostbound.tossing_blanket': 'Tossing Blanket', 'item.frostbound.tossing_blanket.lore': 'Eight to the hem and one in the middle'}
SEEN = dict(id='loose_thread', title='Loose Thread', text='Watch a Patchwork Lamb come undone and pull itself together', icon='thermal_knit_yarn')
TESTS = {'wild_patchwork_lamb': 900, 'wild_patchwork_lamb_no_way': 200, 'wild_patchwork_lamb_helped': 600, 'wild_patchwork_lamb_bush_gone': 600, 'wild_patchwork_lies_ahead': 500, 'wild_patchwork_tossed': 700, 'wild_patchwork_ceiling': 500,
         'wild_patchwork_stepped_off': 400, 'wild_patchwork_steers_aside': 400, 'wild_patchwork_corner': 400, 'wild_patchwork_friend': 500, 'wild_patchwork_shears': 400, 'wild_patchwork_dies': 500, 'wild_patchwork_not_level': 200,
         'wild_patchwork_dug_away': 300,
         'wild_patchwork_lamb_hurt': 600, 'wild_patchwork_rests': 500}
