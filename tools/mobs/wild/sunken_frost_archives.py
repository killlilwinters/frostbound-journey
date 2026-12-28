"""sunken_frost_archives: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py.

One of them eats the books, and the other one would like to have them back."""
import functools

from wildkit import *

LAND = 'sunken_frost_archives'
HOLD = 'hold_on_last_frame'
Z = (0, 0, 0)
ON, OFF = (1, 1, 1), (.001, .001, .001)
SIDES = (('r', -1), ('l', 1))

PAGE = ramp('#b8a987', '#cfc2a0', '#e0d6b8', '#ece5cf', n=7)
BRASS = ramp('#5c4826', '#83683a', '#a98a50', '#c7aa6c', n=6)
OXBLOOD, MOSS = ramp('#4c2626', '#6a3634', '#824843', n=6), ramp('#35422c', '#4c5b3c', '#64734d', n=6)
OCHER, UMBER, PLUM = ramp('#6d5129', '#8d6d3a', '#a6864c', n=6), ramp('#3c2c20', '#56402e', '#6e543e', n=6), ramp('#40303c', '#584352', '#6f5767', n=6)


def leather(f, pal, faces=None, gilt=None):
    f.material(pal, grain=.7, fall=.8, faces=faces)
    if gilt:
        for name, rows in gilt.items():
            a = getattr(f, name)
            for y in rows:
                a[y, 1:-1] = [mix(BRASS[4], c, .35) for c in a[y, 1:-1]]


# -------------------------------------------------------------------------------------------------- things that change hands
def ease(u):
    u = min(1.0, max(0.0, u))
    return u * u * (3 - 2 * u)


def stands(a, bone, t):
    """Where a bone is at this moment of a clip, how it is turned and how large it is: everything above it counts."""
    m, chain, b = np.eye(4), [], a.rig.by_name[bone]
    while b:
        chain.append(b)
        b = a.rig.by_name.get(b.parent) if b.parent else None
    for b in reversed(chain):
        got = a.tracks.get(b.name, {})
        turn, move, size = (riglib._sample(got[k], t) if k in got else d for k, d in (('rotation', Z), ('position', Z), ('scale', ON)))
        big = np.diag([*size, 1.0])
        big[:3, 3] = [b.pivot[i] * (1 - size[i]) for i in range(3)]
        m = m @ riglib._trans(move) @ riglib._around(b.pivot, [b.rot[i] + turn[i] for i in range(3)]) @ big
    return m


def turn_of(m, near=Z):
    """The three angles of this turn, as riglib counts them, and of all that mean the same those that are nearest to the last ones."""
    x, y, z = (float(np.degrees(v)) for v in (-np.arctan2(m[2, 1], m[2, 2]), -np.arcsin(np.clip(m[2, 0], -1, 1)), -np.arctan2(m[1, 0], m[0, 0])))
    all_ = [tuple(v + 360 * round((n - v) / 360) for v, n in zip(way, near)) for way in ((x, y, z), (x + 180, 180 - y, z + 180))]
    return min(all_, key=lambda w: sum(abs(v - n) for v, n in zip(w, near)))


def between(a, b, u):
    """Part of the way from one turn to another, straight there."""
    d = a.T @ b
    much = np.arccos(np.clip((np.trace(d) - 1) / 2, -1, 1))
    if much < 1e-5:
        return b
    if much > np.pi - 1e-3:                                                                # half a turn: every way is as long, and this one goes over the top
        axis = np.linalg.eigh((d + d.T) / 2)[1][:, -1]
    else:
        axis = np.array([d[2, 1] - d[1, 2], d[0, 2] - d[2, 0], d[1, 0] - d[0, 1]]) / (2 * np.sin(much))
    k, w = np.array([[0, -axis[2], axis[1]], [axis[2], 0, -axis[0]], [-axis[1], axis[0], 0]]), much * u
    return a @ (np.eye(3) + np.sin(w) * k + (1 - np.cos(w)) * k @ k)


def fine(a, step=.05):
    """Eased as before, but written down in small steps, so that two things that move together stay together between the keys as well."""
    for channels in a.tracks.values():
        for what, keys in channels.items():
            grid = {round(k * step, 4) for k in range(int(round(a.length / step)) + 1)} if len(keys) < a.length / step * .8 else set()
            channels[what] = [(t, riglib._sample(keys, t)) for t in sorted({t for t, _ in keys} | grid)]
    a.dense = True
    return a


def carry(a, bone, grip, *legs, step=.05):
    """Takes a thing along. grip: the place on it by which it is held. legs: (from, until, one place, another place, how much higher in the middle): a place is a function of the time that says how the thing is turned and where
    its grip is, so it can be a mouth or a hand that moves itself. What it hangs from may move as it likes."""
    b = a.rig.by_name[bone]
    times = {round(k * step, 4) for k in range(int(round(a.length / step)) + 1)} | {t for leg in legs for t in leg[:2]}

    @functools.cache
    def held(t):
        t0, t1, one, two, high = next((leg for leg in legs if leg[0] <= t <= leg[1]), legs[0] if t < legs[0][0] else legs[-1])
        u = ease((t - t0) / (t1 - t0)) if t1 > t0 else 1
        (ra, pa), (rb, pb) = one(t), two(t)
        at = np.asarray(pa) + (np.asarray(pb) - np.asarray(pa)) * u + np.array([0, 4 * high * u * (1 - u), 0])
        up = np.linalg.inv(stands(a, b.parent, t)) if b.parent else np.eye(4)
        flat = up[:3, :3] @ between(ra, rb, u)
        flat = flat / np.linalg.norm(flat, axis=0)
        size = riglib._sample(a.tracks[bone]['scale'], t) if 'scale' in a.tracks.get(bone, {}) else ON
        return flat, tuple(float(v) for v in (up @ np.array([*at, 1]))[:3] - np.array(b.pivot) - flat @ (np.array(size) * (np.array(grip) - np.array(b.pivot))))
    while True:                                                                            # three angles can leap where the thing itself hardly turns. There it gets keys so close to each other that nobody sees what is between them
        turns, last = [], Z
        for t in sorted(times):
            last = turn_of(held(t)[0], last)
            turns.append((t, last))
        leaps = {round((t + n) / 2, 4) for (t, v), (n, w) in zip(turns, turns[1:]) if n - t > .002 and max(abs(p - q) for p, q in zip(v, w)) > 30}
        if not leaps - times:
            break
        times |= leaps
    plain = turn_of(held(turns[-1][0])[0])                                                 # and what comes next begins at nothing, not at a whole turn
    if max(abs(p - q) for p, q in zip(plain, last)) > 1:
        t = turns.pop()[0]
        turns += [(round(t - .002, 4), last), (round(t - .001, 4), plain), (t, plain)]
    a.rot(bone, *turns)
    a.pos(bone, *((t, held(t)[1]) for t in sorted(times)))


def there(turn, *at):
    return lambda t: (turn, np.array(at, float))


def turned(x=0, y=0, z=0): return riglib._around(Z, (x, y, z))[:3, :3]


# ------------------------------------------------------------------------------------------------------------ bookworm
SLOT = (0, 11.5, -20.8)                                                                    # where in the shelf the book stands: the middle of its back, from where the worm stands


def bookworm():
    """It has read so much that it shows: from behind it could stand on any shelf. The spectacles are not its own."""
    r = Rig('bookworm', 64, seed=88, visible=(3, 2))
    skin = ramp('#b3a77c', '#cabf94', '#dbd2ab', '#e8e1c4', n=7)
    root = r.bone('root')

    def soft(f):
        f.material(skin, grain=.6, fall=1.1)

    def volume(pal):
        """A book lying on its fore edge, its spine up. In front and behind one sees the pages."""
        def paint(f):
            leather(f, pal)
            for a in (f.front, f.back):
                a[1:, 1:-1] = [[f.pick(PAGE[1:5]) for _ in range(f.w - 2)] for _ in range(f.h - 1)]
            for x in (1, f.w - 2):                                                        # two gilt bands across the spine
                f.top[:, x] = [mix(BRASS[4], c, .3) for c in f.top[:, x]]
            for a in (f.left, f.right):
                a[-1, :] = [mix(c, pal[0], .4) for c in a[-1, :]]
        return paint

    segs = {}
    def seg(name, parent, z, pal, h, legs=True):
        b = parent.bone(name, (0, 2.4, z + 1.5))
        b.cube((-2.5, .8, z), (5, h, 3), volume(pal), inflate=.02 * (len(segs) % 2))
        b.cube((-2, 1, z - .9), (4, 4, 1), soft, share='joint')
        if legs:
            for _, sx in SIDES:
                b.cube((sx * 1.5 - .5, 0, z + 1), (1, 1, 1), lambda f: f.material(skin[:3], grain=.4), share='foot', inflate=.1)
        segs[name] = b
        return b
    s3 = seg('seg_3', root, -1.5, OCHER, 6)
    s2 = seg('seg_2', s3, -5.3, MOSS, 5)
    s1 = seg('seg_1', s2, -9.1, OXBLOOD, 6, legs=False)
    s4 = seg('seg_4', s3, 2.3, PLUM, 5)
    s5 = seg('seg_5', s4, 6.1, UMBER, 4)
    ribbon = s5.bone('ribbon', (0, 3.4, 9), (-18, 0, 0))                                     # it has kept its place
    ribbon.cube((-.5, 2.9, 8.9), (1, 1, 4), lambda f: f.material(OXBLOOD[2:], grain=.5), inflate=-.2)
    end = ribbon.bone('ribbon_end', (0, 3.4, 12.6), (-30, 0, 0))
    end.cube((-.5, 2.9, 12.5), (1, 1, 3), lambda f: f.material(OXBLOOD[2:], grain=.5), inflate=-.22)
    for side, sx in SIDES:
        arm = s1.bone(f'arm_{side}', (sx * 2, 2.6, -8.6))
        arm.cube((sx * 2 - .5, .2, -9.6), (1, 3, 1), lambda f: f.material(skin[1:5], grain=.5), share='arm', inflate=.06)

    head = s1.bone('head', (0, 3.6, -9.6))

    def face(f):
        soft(f)
        for x in (1, 4):
            f.front[2, x] = C('#241c18')
            f.front[1, x] = mix(C(skin[-1]), C('#ffffff'), .4)
        f.front[4, 2:4] = [mix(c, skin[0], .8) for c in f.front[4, 2:4]]
        f.top[:, 2:4] = [[mix(c, skin[2], .5) for c in row] for row in f.top[:, 2:4]]
    head.cube((-3, 1.4, -14), (6, 6, 5), face, inflate=.05)
    for side, sx in SIDES:                                                                # two teeth, and a great deal behind them
        head.bone(f'tooth_{side}', (sx * .5, 2.6, -13.6)).cube((sx * .5 - .5, 1.5, -14.6), (1, 1, 1), lambda f: f.material(PAGE[4:], grain=.3), share='tooth', inflate=-.1)
    specs = head.bone('spectacles', (0, 5, -14))

    def wire(f):
        f.material(BRASS[2:5], grain=.5)
    for side, sx in SIDES:
        x = sx * 1.75
        for y in (2.9, 5.7):
            specs.cube((x - 2, y, -15), (4, 1, 1), wire, share='rim', inflate=-.3)
        for dx in (-1.4, 1.4):
            specs.cube((x + dx - .5, 2.8, -15), (1, 4, 1), wire, share='side', inflate=-.32)
        specs.cube((sx * 3.3 - .5, 4.6, -14.7), (1, 1, 4), wire, share='temple', inflate=-.3)

    # What it reads: two covers on one spine, and in each of them half of the pages. And the hole it leaves in the shelf
    root.bone('gap', (0, SLOT[1], SLOT[2])).cube((-1, SLOT[1] - 3.5, SLOT[2] - .78), (2, 7, 1), lambda f: f.material(UMBER[:2] + [C('#2a1e17')], grain=.5, fall=.6), inflate=-.2)
    book = root.bone('book', (0, 0, -17))
    for side, sx in SIDES:
        half = book.bone(f'half_{side}', (0, 2, -17))
        half.cube((-5 if sx < 0 else 0, .1, -20.5), (5, 1, 7), lambda f: leather(f, MOSS), share='cover', inflate=-.2)

        def sheet(f):
            f.material(PAGE[2:], grain=.5, fall=.2)
            for y in range(1, f.d - 1):
                for x in range(1, f.w - 1):
                    if y % 2 and f.rng.random() < .8:
                        f.top[y, x] = mix(f.top[y, x], UMBER[2], .42)
        for k in range(4):
            half.bone(f'page_{side}{k}', (0, .5 + .32 * k, -17)).cube((-4.4 if sx < 0 else .4, .32 + .32 * k, -20), (4, 1, 6), sheet, share='sheet', inflate=-.33)

    def back(f):
        leather(f, MOSS)
        for a in (f.right, f.left):
            a[:, 1] = a[:, -2] = [mix(BRASS[4], c, .3) for c in a[:, 1]]
    book.bone('spine', (0, .3, -17)).cube((-.8, .1, -20.5), (1, 4, 7), back, inflate=-.2)

    # -------------------------------------------------------------------------------------------------- how it moves
    PARTS = ('seg_1', 'seg_2', 'seg_3', 'seg_4', 'seg_5')
    THIN, EMPTY = (1, .58, 1), (1, .3, 1)                                                 # a book that is shut, and one without any pages
    REACH = -9.0                                                                          # so far it comes forward to take hold of it
    REAR = {'seg_3': (-14, 0, 0), 'seg_2': (-34, 0, 0), 'seg_1': (-28, 0, 0), 'head': (58, 0, 0), 'seg_4': (14, 0, 0)}

    def props(a, *keys, gap=(), long=None):
        """keys: (time, is there a book?). Without any there is none, and no hole in the shelf."""
        for bone, ks in (('book', keys), ('gap', gap)):
            a.scale(bone, *(step(ks) or [(0, OFF)]), (a.length, ON if ks and ks[-1][1] else OFF))
        return a

    def step(ks):
        out = []
        for t, on in ks:
            if out:
                out.append((t - .001, out[-1][1]))
            out.append((t, ON if on else OFF))
        return out

    def cover(a, *keys):
        """(time, how far it is shut: 1 is shut), and the back of the book goes with it: open it lies underneath, in the ground"""
        a.rot('half_r', *[(t, (0, 0, 180 * k)) for t, k in keys]).rot('spine', *[(t, (0, 0, 90 * (1 - k))) for t, k in keys])

    BACK = (-.6, 2, -14.5)                                                                # it takes a book by the lower end of its back
    UPRIGHT = np.array([[0, 1, 0], [0, 0, -1], [-1, 0, 0]], float)                         # as it stands in a shelf, its back to whoever looks at it

    LOW = SLOT[1] - 2.5

    def mouth(a):
        def at(t):
            m = stands(a, 'head', t)
            turn = m[:3, :3] / np.linalg.norm(m[:3, :3], axis=0)
            return turn @ UPRIGHT, (m @ np.array([0, 2.0, -14.9, 1]))[:3]
        return at

    def pose(a, which, *keys):
        """(time, how much of it)"""
        for bone, v in which.items():
            a.rot(bone, *[(t, tuple(c * k for c in v)) for t, k in keys])

    def ribbons(a, cycles=1):
        a.wave('ribbon', (3, 9, 0), cycles=cycles).wave('ribbon_end', (3, 12, 0), phase=-.2, cycles=cycles)

    a = props(r.anim('misc.idle', 4.0, True))
    ribbons(a)
    a.wave('seg_1', (2, 2, 0)).wave('seg_2', (-1.5, 1, 0), phase=.1)
    a.rot('head', (0, Z), (1.4, (0, 14, 0)), (2.0, (0, 14, 0)), (2.3, (-8, 0, 0)), (2.9, (-8, 0, 0)), (3.2, Z), (4, Z))
    a.rot('spectacles', (0, Z), (2.3, Z), (2.45, (8, 0, 0)), (2.9, (8, 0, 0)), (3.05, Z), (4, Z)).rot('arm_r', (0, Z), (2.3, Z), (2.45, (-60, 0, 0)), (2.9, (-60, 0, 0)), (3.2, Z), (4, Z))

    # It gets up in front of the shelf and reads what stands on the spines. No. No. Oh
    a = props(r.anim('misc.browse', 2.4, HOLD))
    pose(a, {k: v for k, v in REAR.items() if k not in ('head', 'seg_1')}, (0, 0), (.4, 1.05), (.5, 1), (2.4, 1))
    a.pos('root', (0, Z), (.4, (0, 0, -6)), (2.4, (0, 0, -6)))
    a.rot('seg_1', (0, Z), (.4, (-28, 0, 0)), (.7, (-28, 16, 0)), (1.15, (-28, 14, 0)), (1.4, (-28, -14, 0)), (1.75, (-28, -14, 0)), (1.9, (-24, -4, 0)), (2.4, (-24, -4, 0)))
    a.rot('head', (0, Z), (.4, (58, 0, 0)), (.7, (54, 18, 0)), (.9, (48, 18, 0)), (1.05, (60, 18, 0)), (1.4, (54, -16, 0)), (1.58, (48, -16, 0)), (1.7, (58, -16, 0)), (1.88, (54, -4, 0)), (1.96, (66, -4, 0)), (2.4, (58, -4, 0)))
    a.rot('spectacles', (0, Z), (1.96, Z), (2.04, (10, 0, 0)), (2.2, (10, 0, 0)), (2.3, Z), (2.4, Z)).rot('arm_r', (0, Z), (1.8, (-20, 0, 0)), (2.02, (-86, 0, 0)), (2.25, (-86, 0, 0)), (2.4, (-60, 0, 0))).rot('arm_l', (0, Z), (.5, (-20, 0, 0)), (2.4, (-60, 0, 0)))

    # It takes hold of it and pulls. It does not come. It pulls again. Down with it, and open
    TALL = {k: v for k, v in REAR.items() if k not in ('head', 'seg_1')}
    a = r.anim('misc.take', 2.4, HOLD)
    pose(a, TALL, (0, 1), (.22, 1), (.42, 1.06), (.55, 1), (.82, 1.2), (1.35, .25), (1.7, 0), (2.4, 0))
    a.pos('root', (0, (0, 0, -6)), (.22, (0, 0, REACH)), (.42, (0, 0, REACH + .7)), (.55, (0, 0, REACH)), (.8, (0, 0, -2.5)), (1.35, (0, 0, 1)), (2.4, Z))
    a.rot('seg_1', (0, (-24, -4, 0)), (.22, (-24, 0, 0)), (.42, (-27, 0, 0)), (.55, (-24, 0, 0)), (.82, (-31, 0, 0)), (1.35, (-6, 0, 0)), (1.7, (1, 0, 0)), (2.0, (-6, 0, 0)), (2.4, Z))
    a.rot('head', (0, (58, -4, 0)), (.22, (56, 0, 0)), (.42, (50, 0, 0)), (.55, (57, 0, 0)), (.82, (46, 0, 0)), (1.35, (18, 0, 0)), (1.5, (16, 0, 0)), (1.68, (16, 9, 0)), (1.95, (2, -14, 0)), (2.15, (6, -6, 0)), (2.4, (10, 0, 0)))
    for side, sx in SIDES:
        a.rot(f'arm_{side}', (0, (-60, 0, 0)), (.22, (-92, 0, 0)), (.82, (-84, 0, 0)), (1.35, (-60, 0, 0)), *(((1.62, (-30, 0, 0)), (1.8, (-88, 26, 0)), (2.0, (-40, -20, 0))) if sx < 0 else ()), (2.4, Z))
    cover(a, (0, 1), (1.6, 1), (1.78, .55), (1.96, -.03), (2.06, .05), (2.16, 0), (2.4, 0))
    a.scale('book', (0, THIN), (1.6, THIN), (1.96, ON), (2.4, ON)).scale('gap', (0, OFF), (.6, OFF), (.601, ON), (2.4, ON))
    ribbons(a)
    a.wave('ribbon', (5, 12, 0), cycles=2)
    fine(a)
    shelf, floor = there(UPRIGHT, SLOT[0], LOW, SLOT[2] - .15), there(turned(), BACK[0], BACK[1] * THIN[1], BACK[2])
    carry(a, 'book', BACK, (0, .22, shelf, shelf, 0), (.22, .42, shelf, lambda t: (UPRIGHT, np.array([SLOT[0], LOW, SLOT[2] + .5])), 0), (.42, .55, lambda t: (UPRIGHT, np.array([SLOT[0], LOW, SLOT[2] + .5])), shelf, 0),
          (.55, .75, shelf, mouth(a), 0), (.75, 1.1, mouth(a), mouth(a), 0), (1.1, 1.5, mouth(a), floor, 0), (1.5, 1.6, floor, floor, .5), (1.6, 1.96, floor, there(turned(), *BACK), 0), (1.96, 2.4, there(turned(), *BACK), there(turned(), *BACK), 0))

    # Left page, right page. One sees each of them on its way
    a = props(r.anim('misc.eat', 3.6, HOLD), (0, True), gap=((0, True),))
    cover(a, (0, 0), (3.6, 0))
    bites, turn, nod, chew = [(.35 + .38 * k) for k in range(8)], [(0, Z)], [(0, (10, 0, 0))], [(0, Z)]
    for k, t in enumerate(bites):
        sx = 1 if k % 2 else -1
        turn += [(t - .14, (-17, -17 * sx, 0)), (t, (-9, -15 * sx, 0)), (t + .14, (-15, -15 * sx, 0))]
        nod += [(t - .16, (-2, -10 * sx, 0)), (t, (24, -10 * sx, 0)), (t + .14, (-4, -10 * sx, 9 * sx))]
        side, layer = ('l' if sx > 0 else 'r'), 3 - k // 2
        # it lifts the page by its corner, the page stands up, and in it goes from the edge to the back of the book
        a.rot(f'page_{side}{layer}', (0, Z), (max(.01, t - .2), Z), (t + .02, (0, 0, -34 * sx)), (t + .2, (0, 0, -62 * sx)), (3.6, (0, 0, -62 * sx)))
        a.scale(f'page_{side}{layer}', (0, ON), (t - .02, ON), (t + .07, (.7, 1, .9)), (t + .14, (.4, 1, .7)), (t + .22, OFF), (3.6, OFF))
        for n in range(4):
            chew += [(t + .08 * n, (0, -.5 if n % 2 else 0, 0))]
    a.rot('seg_1', *turn, (3.35, (-14, 0, 0)), (3.6, Z)).rot('head', *nod, (3.35, (12, 0, 0)), (3.6, (4, 0, 0))).pos('tooth_l', *sorted(dict(chew).items()), (3.6, Z)).pos('tooth_r', *sorted(dict(chew).items()), (3.6, Z))
    for n, bone in enumerate(PARTS):                                                      # a lump goes through it from the front to the back, and every time a little of it stays
        ks = [(0, ON)]
        for k, t in enumerate(bites):
            at, base = t + .14 + .09 * n, 1 + .016 * (k + 1)
            if at + .1 < 3.55 and at > ks[-1][0] + .03:
                ks += [(at, (base + .1, base + .08, 1)), (at + .12, (base, base, 1))]
        a.scale(bone, *ks, (3.6, (1.12, 1.12, 1)))
    ribbons(a, 2)

    FAT = (1.12, 1.12, 1)

    def fat(a, *but):
        for bone in PARTS:
            if bone not in but:
                a.scale(bone, (0, FAT), (a.length, FAT))
        for side, _ in SIDES:
            for k in range(4):
                a.scale(f'page_{side}{k}', (0, OFF), (a.length, OFF))
        return a

    # only the covers are left. They go back where they came from, it pushes them in with its nose, and nobody has seen anything
    a = fat(r.anim('misc.put_back', 2.6, HOLD))
    pose(a, TALL, (0, 0), (.35, .1), (.62, .05), (1.1, 1.15), (1.25, 1), (1.62, 1.04), (1.9, .62), (2.25, .45), (2.6, 0))
    a.pos('root', (0, Z), (.62, (0, 0, -1)), (1.05, (0, 0, -2)), (1.32, (0, 0, REACH + 1)), (1.45, (0, 0, REACH - 1.2)), (1.6, (0, 0, -4)), (2.15, (0, 0, -4)), (2.6, Z))
    a.rot('seg_1', (0, Z), (.3, (-8, 0, 0)), (.62, (6, 0, 0)), (1.05, (-26, 0, 0)), (1.32, (-24, 0, 0)), (1.6, (-26, 0, 0)), (1.8, (-15, 14, 0)), (1.96, (-13, 14, 0)), (2.14, (-9, -14, 0)), (2.32, (-7, -14, 0)), (2.6, Z))
    a.rot('head', (0, (4, 0, 0)), (.3, (0, 8, 0)), (.62, (13, 0, 0)), (1.05, (50, 0, 0)), (1.32, (56, 0, 0)), (1.45, (60, 0, 0)), (1.6, (56, 0, 0)), (1.8, (32, 34, 0)), (1.96, (28, 34, 0)), (2.14, (20, -34, 0)), (2.32, (15, -34, 0)), (2.6, Z))
    for side, sx in SIDES:
        a.rot(f'arm_{side}', (0, Z), *(((.1, (-70, -20, 0)), (.3, (-40, 24, 0))) if sx < 0 else ()), (.62, (-50, 0, 0)), (1.05, (-84, 0, 0)), (1.45, (-94, 0, 0)), (1.7, (-20, 0, 0)), (2.6, Z))
    cover(a, (0, 0), (.08, 0), (.24, .5), (.38, 1), (2.6, 1))
    a.scale('book', (0, ON), (.12, ON), (.38, EMPTY), (1.6, EMPTY), (1.601, OFF), (2.6, OFF)).scale('gap', (0, ON), (1.44, ON), (1.441, OFF), (2.6, OFF))
    ribbons(a, 2)
    fine(a)
    flat = there(turned(), BACK[0], BACK[1] * EMPTY[1], BACK[2])
    carry(a, 'book', BACK, (0, .38, there(turned(), *BACK), flat, .8), (.38, .62, flat, flat, 0), (.62, .85, flat, mouth(a), 0), (.85, 1.12, mouth(a), mouth(a), 0), (1.12, 1.34, mouth(a), there(UPRIGHT, SLOT[0], LOW, SLOT[2] + 1.2), 0),
          (1.34, 1.45, there(UPRIGHT, SLOT[0], LOW, SLOT[2] + 1.2), there(UPRIGHT, SLOT[0], LOW, SLOT[2] - .3), 0), (1.45, 2.6, there(UPRIGHT, SLOT[0], LOW, SLOT[2] - .3), there(UPRIGHT, SLOT[0], LOW, SLOT[2] - .3), 0))

    # And then. It holds its breath. It does not help
    a = fat(props(r.anim('misc.hiccup', 3.2, HOLD)), *PARTS)
    jumps, up, nod, slip = ((.55, .8), (1.45, 1.1), (2.45, 1.9)), [(0, Z)], [(0, Z)], [(0, Z)]
    for t, how in jumps:
        up += [(t - .06, (0, 0, 0)), (t + .07, (0, 1.5 * how, 0)), (t + .2, Z)]
        nod += [(t - .22, (8, 0, 0)), (t - .04, (14, 0, 0)), (t + .06, (-22 * how, 0, 0)), (t + .3, (-6, 0, 0)), (t + .45, Z)]
        slip += [(t, slip[-1][1]), (t + .1, (0, -.45 * how, -.3 * how)), (t + .3, (0, -.5 * how, -.3 * how))]
    a.pos('root', *up, (3.2, Z)).rot('head', *nod, (3.2, (-16, 0, 0))).pos('spectacles', *slip, (3.2, slip[-1][1]))
    for n, bone in enumerate(PARTS):
        ks, size = [(0, FAT)], 1.12
        for k, (t, how) in enumerate(jumps):
            ks += [(t - .2, (size + .05, size + .05, 1)), (t - .02 + .02 * n, (size + .1, size + .1, 1))]
            size -= .04
            ks += [(t + .1 + .02 * n, (size - .1, size - .06, 1)), (t + .3, (size, size, 1))]
        a.scale(bone, *ks, (3.2, ON))
    a.rot('seg_1', (0, Z), (2.2, (-4, 0, 0)), (2.5, (-24, 0, 0)), (2.8, (-10, 0, 0)), (3.2, (-14, 0, 0))).rot('ribbon', (0, Z), *[(t + d, (v * how, 0, 0)) for t, how in jumps for d, v in ((0, 0), (.1, 34), (.3, -10), (.45, 0))], (3.2, Z))
    for side, sx in SIDES:
        a.rot(f'arm_{side}', (0, Z), *[(t + d, (v * how, 0, 0)) for t, how in jumps for d, v in ((-.1, -20), (.08, -50), (.35, 0))], (3.2, Z))

    # It pushes its spectacles up and reads what it has said
    a = props(r.anim('misc.read', 3.0, HOLD))
    pose(a, {k: v for k, v in REAR.items() if k not in ('head', 'seg_1')}, (0, 0), (.4, .7), (2.5, .7), (3.0, 0))
    a.rot('seg_1', (0, (-14, 0, 0)), (.4, (-24, 0, 0)), (2.5, (-24, 0, 0)), (3.0, Z)).rot('head', (0, (-16, 0, 0)), (.45, (16, 0, 0)), (.7, (12, 24, 0)), (1.0, (10, 10, 0)), (1.3, (10, -8, 0)), (1.6, (12, -24, 0)), (1.8, (12, 0, 12)), (2.05, (12, 0, 12)), (2.45, (36, 0, 0)), (2.65, (28, 0, 0)), (3.0, Z))
    a.pos('spectacles', (0, (0, -.95, -.57)), (.45, (0, -.95, -.57)), (.6, (0, .2, 0)), (.7, Z), (3.0, Z)).rot('arm_r', (0, Z), (.35, (-86, 0, 0)), (.65, (-94, 0, 0)), (.9, (-20, 0, 0)), (3.0, Z)).rot('arm_l', (0, Z), (.5, (-20, 0, 0)), (3.0, Z))
    ribbons(a, 2)
    return r


# --------------------------------------------------------------------------------------------------------- the overdue
FROZEN = ramp('#5f7f86', '#819fa4', '#a7bfc0', '#cbdad8', n=7)
RIME = ramp('#b2c2c2', '#d2dcda', '#e9eeeb', n=4)
CLOTH = ramp('#2b2b27', '#3a3a34', '#4a4a42', '#5a5a50', n=7)
HOLLOW = ramp('#0f0f0d', '#1e1d19', n=3)


def clear(f):
    f.material(FROZEN[1:], grain=.6, fall=.9)
    f.alpha(222)


def the_overdue():
    """Room three, books not returned. He would not leave his desk before the last of them had come back, and then the cold came up through the floor. He has taken the desk along."""
    r = Rig('the_overdue', 128, seed=303, visible=(5, 4))
    root = r.bone('root')
    body = root.bone('body', (0, 4, 0))

    def floe(f):
        clear(f)
        f.frost(RIME, .4, depth=1)
    # From the knees down he is one with the floor of his office. He takes it with him when he goes.
    base = root.bone('base')
    base.cube((-6, 0, -4.5), (12, 3, 10), floe)
    base.cube((-5, 2.9, -3.7), (10, 2, 8), floe)
    for x, z, h in ((-7.2, -2, 2), (5.4, 2.6, 3), (-4.2, 4.6, 2), (4.4, -5.6, 1)):
        base.cube((x, 0, z), (2, h, 2), floe, share=f'lump_{h}', inflate=.1)

    def cloth(f):
        f.material(CLOTH[1:6], grain=.7, fall=1.0, streak=.25)

    def gown(f):
        cloth(f)
        for a in f.sides():
            for x in range(1, a.shape[1], 3):
                a[3:, x] = [mix(c, CLOTH[0], .45) for c in a[3:, x]]
            for x in range(a.shape[1]):                                                   # where it stands in the ice, the ice has climbed up in it
                n = int(f.rng.integers(1, 5))
                for y in range(a.shape[0] - n, a.shape[0]):
                    a[y, x] = mix(a[y, x], f.pick(RIME[:3]), .35 + .5 * (y - a.shape[0] + n) / n)
        f.bottom[:] = 0
    body.cube((-4.5, 4, -3), (9, 13, 6), gown, inflate=.15)
    torso = body.bone('torso', (0, 16, 0), (14, 0, 0))

    def waistcoat(f):
        cloth(f)
        for y in range(f.h):
            half = 1 + min(2, (f.h - y) // 4)
            f.front[y, 4 - half + 0:5 + half] = [f.pick(PAGE[1:4]) if y < 5 else f.pick(UMBER[2:5]) for _ in range(1 + 2 * half)]
        for y in range(6, f.h, 2):
            f.front[y, 4] = C(BRASS[3])
        for y in range(0, 5):
            f.front[y, 4] = C(f.pick(MOSS[1:4]))                                          # his tie
    torso.cube((-4.5, 16, -2.5), (9, 11, 5), waistcoat)
    torso.cube((-5.5, 24.2, -3), (11, 3, 6), lambda f: (cloth(f), f.frost(RIME, .5, depth=2), f.front.__setitem__((slice(None), slice(4, 7)), 0)), inflate=.1)

    head = torso.bone('head', (0, 27, -1), (-8, 0, 0))

    def face(f):
        f.material(FROZEN[1:6], grain=.6, fall=.8)
        f.front[2, 1:6] = [f.pick(FROZEN[:2]) for _ in range(5)]
        for x in (1, 4):
            f.front[3, x:x + 2] = C(HOLLOW[1])
            f.front[4, x:x + 2] = C(HOLLOW[0])
        f.front[6, 2:5] = C(f.pick(FROZEN[:2]))
        for a in (f.left, f.right):
            a[3:5, 3] = C(FROZEN[1])
    head.cube((-3.5, 26.4, -5), (7, 8, 7), face)
    head.cube((-.5, 29, -5.8), (1, 2, 1), clear, inflate=.05)
    for x, h in ((-1.6, 2), (-.2, 4), (1.1, 3)):                                           # a thin beard of icicles, straight down from his chin
        head.cube((x, 26.8 - h, -4.8), (1, h, 1), clear, share=f'chin_{h}', inflate=-.14)

    def shade(f):
        f.material(MOSS[1:5], grain=.5, fall=.4)
    head.cube((-4, 31.6, -5.5), (8, 2, 8), lambda f: (shade(f), f.top.__setitem__(slice(None), 0), f.bottom.__setitem__(slice(None), 0)), inflate=.05)
    visor = head.bone('visor', (0, 32, -5.4), (16, 0, 0))
    visor.cube((-4, 31.4, -9.4), (8, 1, 4), lambda f: (shade(f), f.alpha(205)), inflate=-.05)

    # On his back: everything that has come back too late
    pile = torso.bone('pile', (0, 17, 2.4), (-4, 0, 0))
    y, fallen = 14.5, []
    for k, (w, h, d, x, z, pal, turn) in enumerate(((10, 3, 7, 0, 3, OXBLOOD, 3), (9, 2, 7, .6, 3.2, OCHER, -7), (10, 3, 6, -.4, 3, MOSS, 5), (8, 2, 7, .8, 3, PLUM, -4), (9, 3, 6, -.5, 3.4, UMBER, 9), (8, 2, 6, .3, 3.2, OXBLOOD, -10), (7, 3, 6, -.6, 3, OCHER, 6))):
        def tome(f, pal=pal, top=k == 6):
            leather(f, pal)
            for a in (f.left, f.right, f.front):                                          # its spine is to the back
                a[1 if f.h > 2 else 0:f.h - 1 if f.h > 2 else f.h, :] = [[f.pick(PAGE[1:5]) for _ in range(a.shape[1])] for _ in range(f.h - 2 if f.h > 2 else f.h)]
            f.back[:, 2] = f.back[:, -3] = [mix(BRASS[3], c, .3) for c in f.back[:, 2]]
            if top:
                f.frost(RIME, .8, depth=2)
        b = pile.bone(f'tome_{k}', (x, y, z + d / 2), (0, turn, 0))
        b.cube((x - w / 2, y, z), (w, h, d), tome, inflate=.03 * (k % 2), share=f'tome_{k}')
        fallen.append((x, y, z, w, h, d))
        y += h
    cord = ramp('#6c5b3d', '#8f7a54', '#ab9669', n=4)
    string = pile.bone('string', (0, 14, 6))
    string.cube((-.5, 14, 10.2), (1, 19, 1), lambda f: f.material(cord, grain=.5), inflate=-.1)
    for x, z, h in ((-3.2, 9.4, 3), (2.4, 9.6, 2), (3.6, 4, 2)):
        string.cube((x, 14.7 - h, z - .6), (1, h, 1), clear, share=f'chin_{h}', inflate=-.14)

    # The desk hangs from his neck, and it has frozen to him
    tray = torso.bone('tray', (0, 16, -2.5), (-14, 0, 0))
    wood = ramp('#3f3024', '#584434', '#705846', n=6)
    tray.cube((-7, 15, -10.5), (14, 1, 8), lambda f: f.material(wood, grain=.7, fall=.3))
    tray.cube((-7, 15.9, -11), (14, 1, 1), lambda f: f.material(wood[2:], grain=.5), inflate=-.1)
    for side, sx in SIDES:
        tray.cube((sx * 6.5 - .5, 15.9, -10.2), (1, 1, 7), lambda f: f.material(wood[2:], grain=.5), share='edge', inflate=-.12)
        tray.cube((sx * 5 - .5, 15.8, -3.4), (1, 9, 1), lambda f: f.material(UMBER, grain=.5), share='strap', inflate=-.15, rot=(-14, 0, sx * 8), pivot=(sx * 5, 16, -3))
    for x, z, h in ((-6.4, -9.8, 3), (-3, -10, 2), (2.6, -10, 4), (5.6, -9.4, 3), (5.4, -5, 2)):
        tray.cube((x, 15.2 - h, z), (1, h, 1), clear, share=f'chin_{h}', inflate=-.12)
    ledger = tray.bone('ledger', (0, 16.2, -6.5), (0, 0, 0))

    def lines(f):
        f.material(PAGE[2:], grain=.5, fall=.2)
        for yy in range(1, f.d - 1, 2):
            for xx in range(1, f.w - 1):
                if f.rng.random() < .8:
                    f.top[yy, xx] = mix(f.top[yy, xx], UMBER[1], .5)
        f.top[:, -1] = [mix(c, UMBER[2], .3) for c in f.top[:, -1]]
    for side, sx in SIDES:
        leaf = ledger.bone(f'leaf_{side}', (0, 17.15, -6.5))
        leaf.cube((-4.7 if sx < 0 else -.3, 15.9, -9.5), (5, 1, 6), lambda f: leather(f, OXBLOOD), inflate=-.2, share='leaf')
        leaf.cube((-4.2 if sx < 0 else -.2, 16.35, -9), (4, 1, 5), lines, inflate=-.2 if sx < 0 else -.19, share='lines')
    tray.cube((5, 16, -5.6), (1, 2, 1), lambda f: f.material(HOLLOW + UMBER[:2], grain=.4), inflate=.25)                      # the ink. It is frozen, too

    def sleeve(f):
        cloth(f)
        f.rows(f.h - 5, f.h - 4, MOSS[1:4])                                               # garters: no ink on his cuffs in forty years
        f.rows(f.h - 2, f.h, PAGE[1:4])
    for side, sx in SIDES:
        arm = torso.bone(f'arm_{side}', (sx * 5.8, 26, 0), (-24, 0, sx * -4))
        arm.cube((sx * 6.2 - 1.5, 18, -1.5), (3, 9, 3), sleeve, mirror=sx > 0, share='sleeve', inflate=.08)
        fore = arm.bone(f'fore_{side}', (sx * 6.2, 18.6, 0), (-52, sx * -8, 0))
        fore.cube((sx * 6.2 - 1, 13, -1), (2, 6, 2), clear, mirror=sx > 0, share='fore', inflate=.08)
        fore.cube((sx * 6.2 - 1.5, 11, -1.5), (3, 3, 3), clear, mirror=sx > 0, share='hand', inflate=-.1)

    # A feather longer than his arm, from a goose nobody has met
    quill = r.by_name['fore_r'].bone('quill', (-6.2, 12.2, -.6), (62, 0, -14))

    def feather(f):
        f.material(RIME[:3], grain=.6)
        for a in (f.left, f.right):
            for yy in range(3, f.h, 5):
                a[yy, :] = [mix(c, CLOTH[4], .3) for c in a[yy, :]]
            for yy, xx in ((0, 0), (0, 2), (1, 0), (f.h - 1, 2), (6, 2), (11, 0)):
                a[yy, xx] = 0
        f.top[:] = f.bottom[:] = 0
    quill.cube((-6.7, 12, -2.1), (1, 15, 3), feather, inflate=-.4)
    quill.cube((-6.7, 6.5, -1.1), (1, 20, 1), lambda f: (f.material(PAGE[1:4], grain=.4), f.rows(f.h - 2, f.h, HOLLOW + UMBER[:1])), inflate=-.3)

    # And the stamp
    stamp = r.by_name['fore_l'].bone('stamp', (6.2, 12, 0), (76, 0, 4))
    stamp.cube((5.7, 9, -.5), (1, 5, 1), lambda f: f.material(wood[2:], grain=.5), inflate=.2)
    stamp.cube((4.2, 7.4, -1.5), (4, 2, 3), lambda f: (f.material(wood[1:], grain=.5), f.rows(1, 2, OXBLOOD[2:5]), f.bottom.__setitem__(slice(None), C(OXBLOOD[2]))))
    # A book that comes back; and those on his back once more, for when they fall down
    brought = torso.bone('brought', (0, 20, -14))

    def lent(f):
        leather(f, MOSS)
        for a in (f.left, f.front, f.back):
            a[:, 1 if a is not f.left else 0:] = [[f.pick(PAGE[1:5]) for _ in range(a.shape[1] - (a is not f.left))] for _ in range(f.h)]
        f.top[:, 0] = [mix(BRASS[4], c, .3) for c in f.top[:, 0]]
    brought.cube((-2.5, 19, -17.5), (5, 2, 7), lent, inflate=-.05)
    for k, (x, y, z, w, h, d) in enumerate(fallen):
        root.bone(f'fallen_{k}', (x, y, z + d / 2)).cube((x - w / 2, y, z), (w, h, d), None, inflate=.03 * (k % 2), share=f'tome_{k}')
    moves_of_the_overdue(r)
    for a in r.anims.values():                                                            # none of that is there, unless somebody has said so
        for b in ('brought', *(f'fallen_{k}' for k in range(7))):
            if 'scale' not in a.tracks.get(b, {}):
                a.scale(b, (0, OFF), (a.length, OFF))
    return r


def moves_of_the_overdue(r):
    TOMES = [f'tome_{k}' for k in range(7)]

    def sway(a, how=1.0, cycles=1):
        """The higher up, the later."""
        for k, b in enumerate(TOMES):
            a.wave(b, (0, 0, .5 * how), phase=-.05 * k, cycles=cycles, steps=8)

    ON_THE_PAGE = ((-8, 33, -27), (-57, 35, 19), (34, -8, 16))                                # the stamp stands on the ledger

    a = r.anim('misc.idle', 5.0, True)
    a.wave('torso', (1.2, 0, 0)).wave('head', (1.5, 0, 0), phase=.1).wave('arm_l', (1.5, 0, 0), phase=.2)
    sway(a)
    a.rot('arm_r', (0, Z), (1.0, Z), *[(1.1 + .16 * k, (3 if k % 2 else -2, 5 - 2.2 * k, 0)) for k in range(6)], (2.4, Z), (5, Z)).rot('quill', (0, Z), (1.0, Z), *[(1.1 + .16 * k, (8 if k % 2 else -6, 0, 6)) for k in range(6)], (2.4, Z), (5, Z))

    # with the stamp, on the knuckles
    a = r.anim('attack.rap', .7, HOLD)
    a.rot('arm_l', (0, Z), (.22, (-86, 0, -10)), (.34, (-20, 16, 0)), (.44, (-24, 16, 0)), (.7, Z)).rot('fore_l', (0, Z), (.22, (-14, 0, 0)), (.34, (30, 0, 0)), (.7, Z)).rot('torso', (0, Z), (.22, (-10, 14, 0)), (.34, (14, -14, 0)), (.7, Z)).rot('head', (0, Z), (.22, (6, -12, 0)), (.34, (-10, 10, 0)), (.7, Z))

    # The pen comes out of the ink, right up over his head, and writes it there, letter by letter. It scratches
    UP = (-112, 6, 0)
    a = r.anim('attack.write', 2.0, HOLD)
    strokes = [(.62 + .098 * k, (UP[0] + (7 if k % 2 else -8), 34 - 5.7 * k, 0)) for k in range(13)]
    a.rot('arm_r', (0, Z), (.14, (9, 20, 0)), (.24, (6, 20, 0)), (.4, (-52, 30, 0)), *strokes, (1.9, (-108, -36, 0)), (2.0, (-100, -36, 0))).rot('fore_r', (0, Z), (.2, (-8, 0, 0)), (.55, (34, 0, 0)), (2.0, (34, 0, 0)))
    a.rot('quill', (0, Z), (.14, (-24, 0, 0)), (.24, (-20, 0, 0)), (.58, (-76, 0, 0)), *[(t, (-76 + (9 if k % 2 else -9), 0, 0)) for k, (t, _) in enumerate(strokes) if k], (2.0, (-76, 0, 0)))
    a.rot('torso', (0, Z), (.16, (7, -6, 0)), (.55, (-22, -8, 0)), (1.85, (-22, 9, 0)), (2.0, (-20, 9, 0))).rot('head', (0, Z), (.16, (12, -10, 0)), (.55, (-16, -20, 0)), (1.85, (-16, 20, 0)), (1.95, (-6, 0, 0)), (2.0, (-6, 0, 0))).rot('arm_l', (0, Z), (.4, (-6, 0, 0)), (2.0, (-6, 0, 0)))
    sway(a, 3, 2)

    def demand(name, arm, fore, stamp, torso, head, extra, low=0):
        """What is wanted stands over him, and he shows it as well: not everybody reads."""
        a = r.anim(name, 2.6, HOLD)
        a.rot('arm_r', (0, (-100, -36, 0)), (.38, (6, 0, 0)), (.5, (2, 0, 0)), (2.6, (6, 0, 0))).rot('fore_r', (0, (34, 0, 0)), (.35, Z), (2.6, Z)).rot('quill', (0, (-76, 0, 0)), (.4, Z), (2.6, Z))
        a.rot('arm_l', (0, (-6, 0, 0)), *extra['arm'], (2.6, arm)).rot('fore_l', (0, Z), (.3, fore), *extra['fore'], (2.6, fore)).rot('stamp', (0, Z), (.3, stamp), (2.6, stamp))
        a.rot('torso', (0, (-20, 9, 0)), *extra.get('torso', ((.45, torso),)), (2.6, torso)).rot('head', (0, (-6, 0, 0)), (.45, head), (1.2, head), (1.35, (head[0] + 5, head[1], 6)), (2.4, (head[0] + 5, head[1], 6)), (2.6, head))
        if low:                                                                           # the ice holds him by the knees. He goes down in it as far as he can, and stays down there until time is up
            a.pos('body', (0, Z), *extra['body'], (2.6, (0, -low, 0)))
        sway(a, 2 if low else 1, 1)
        return a
    # down with you. And farther down. And stay there
    down, bows, sinks = [(.2, (-104, 0, 0))], [], []
    for k, t in enumerate((.32, 1.0, 1.68)):
        down += [(t, (-108, 0, 0)), (t + .3, (-14, 0, 0)), (t + .4, (-24, 0, 0)), (t + .5, (-20, 0, 0))]
        deep = (3.2, 4.6, 5.4)[k]
        bows += [(t, ((-14, 0, 0), (12, 0, 0), (15, 0, 0))[k]), (t + .32, ((20, 0, 0), (24, 0, 0), (26, 0, 0))[k]), (t + .5, ((16, 0, 0), (19, 0, 0), (21, 0, 0))[k])]
        sinks += [(t, (0, -(0, 2.4, 3.9)[k], 0)), (t + .32, (0, -deep, 0)), (t + .5, (0, -deep + .6, 0))]
    demand('attack.kneel', (-20, 0, 0), (40, 0, 0), (-20, 0, 0), (20, 0, 0), (-12, 0, 0), dict(arm=down, fore=[], torso=bows, body=sinks), low=5)
    # one arm straight out, and it does not move at all
    demand('attack.still', (-68, 0, 0), (48, 0, 0), (-76, 0, 0), (-12, 0, 0), (0, 0, 0), dict(arm=[(.24, (-78, 0, 0)), (.36, (-68, 0, 0))], fore=[]))
    # away with you, away, away
    off = [(t, v) for k in range(5) for t, v in ((.34 + .42 * k, (-62 - k, 34, 0)), (.56 + .42 * k, (-58 - k, -46, 0)))]
    demand('attack.run', (-60, -44, 0), (40, 0, 0), (-30, 0, 0), (-4, 0, 0), (-4, 0, 0), dict(arm=off, fore=[], torso=[(t, (-4, v[1] * .22, 0)) for t, v in off]))

    # it goes into the book, with everything he has, and everything he has jumps
    a = r.anim('attack.stamp', 1.2, HOLD)
    a.rot('arm_l', (0, (-40, 0, 0)), (.22, (-122, 14, 0)), (.31, (-130, 14, 0)), (.38, (-96, 20, -8)), (.47, ON_THE_PAGE[0]), (.8, ON_THE_PAGE[0]), (.94, (-34, 24, -14)), (1.2, Z))
    a.rot('fore_l', (0, (40, 0, 0)), (.22, (-10, 0, 0)), (.31, (-14, 0, 0)), (.47, ON_THE_PAGE[1]), (.8, ON_THE_PAGE[1]), (.94, (-40, 20, 10)), (1.2, Z)).rot('stamp', (0, Z), (.3, Z), (.47, ON_THE_PAGE[2]), (.8, ON_THE_PAGE[2]), (1.2, Z))
    a.rot('torso', (0, Z), (.24, (-19, 0, 0)), (.31, (-23, 0, 0)), (.47, (17, 0, 0)), (.56, (9, 0, 0)), (.66, (14, 0, 0)), (.8, (12, 0, 0)), (1.2, Z)).rot('head', (0, Z), (.24, (12, 0, 0)), (.31, (15, 0, 0)), (.47, (6, 0, 0)), (.56, (24, 0, 0)), (.68, (12, 0, 0)), (.85, (14, 0, 0)), (1.2, Z))
    a.pos('body', (0, (0, -.5, 0)), (.3, (0, .4, 0)), (.47, (0, -1.4, 0)), (.58, (0, .3, 0)), (.7, (0, -.3, 0)), (.85, Z), (1.2, Z))
    a.rot('tray', (0, Z), (.46, Z), (.51, (6, 0, 0)), (.6, (-3.5, 0, 0)), (.7, (2, 0, 0)), (.8, Z), (1.2, Z)).rot('ledger', (0, Z), (.46, Z), (.53, (0, 0, 5)), (.62, (0, 0, -3)), (.72, (0, 0, 1)), (.8, Z), (1.2, Z)).pos('ledger', (0, Z), (.46, Z), (.55, (0, .7, 0)), (.64, Z), (.7, (0, .25, 0)), (.76, Z), (1.2, Z))
    for side, sx in SIDES:                                                                # the pages fly up at both ends
        a.rot(f'leaf_{side}', (0, Z), (.46, Z), (.54, (0, 0, -13 * sx)), (.68, (0, 0, 2 * sx)), (.78, Z), (1.2, Z))
    a.rot('arm_r', (0, (6, 0, 0)), (.31, (-6, 0, 10)), (.49, (10, 0, 16)), (.7, (2, 0, 4)), (1.2, Z))
    for k, b in enumerate(TOMES):
        late = .012 * k
        a.pos(b, (0, Z), (.47 + late, Z), (.56 + late, (0, .35 + .2 * k, 0)), (.67 + late, Z), (.74 + late, (0, .1 + .06 * k, 0)), (.81 + late, Z), (1.2, Z)).rot(b, (0, Z), (.47 + late, Z), (.6 + late, (0, 0, .7 if k % 2 else -.7)), (.8 + late, Z), (1.2, Z))

    # everybody has done as they were told. There is nothing to write down. It is almost worse
    a = r.anim('misc.nothing', 1.6, HOLD)
    a.rot('torso', (0, Z), (.4, (12, 0, 0)), (1.3, (14, 0, 0)), (1.6, Z)).rot('head', (0, Z), (.3, (14, -14, 0)), (.6, (14, -14, 0)), (.8, (14, 14, 0)), (1.0, (14, 14, 0)), (1.2, (24, 0, 0)), (1.6, Z)).rot('arm_l', (0, (-40, 0, 0)), (.5, (10, 0, 0)), (1.6, Z)).rot('fore_l', (0, (40, 0, 0)), (.5, Z), (1.6, Z))
    sway(a, 2, 1)

    # A blot. He looks at the pen, he shakes it, he looks for the blotting paper, and nothing of it can be put right
    a = r.anim('misc.blot', 2.8, HOLD)
    a.rot('torso', (0, (-20, 0, 0)), (.12, (-30, 0, 0)), (.35, (8, 0, 0)), (2.4, (14, 0, 0)), (2.8, Z)).rot('head', (0, (-10, 0, 0)), (.12, (-24, 0, 0)), (.4, (4, 30, 0)), (.9, (4, 30, 0)), (1.2, (20, 0, 0)), *[(1.3 + .18 * k, (20, 16 if k % 2 else -16, 0)) for k in range(6)], (2.4, (20, 0, 0)), (2.8, Z))
    a.rot('arm_r', (0, (-110, 0, 0)), (.12, (-130, 0, 16)), (.4, (-34, 0, 0)), *[(.5 + .09 * k, (-34 + (16 if k % 2 else -12), 0, 0)) for k in range(6)], (1.1, (-20, 0, 0)), (2.8, Z)).rot('fore_r', (0, (34, 0, 0)), (.4, (-20, 0, 0)), (1.1, Z), (2.8, Z)).rot('quill', (0, (-76, 0, 0)), (.4, (-30, 0, 0)), (1.1, Z), (2.8, Z))
    a.rot('arm_l', (0, Z), (.3, (-30, 0, -26)), (1.1, ON_THE_PAGE[0]), *[(1.25 + .2 * k, (ON_THE_PAGE[0][0] - (14 if k % 2 else 0), 33, -27)) for k in range(6)], (2.4, ON_THE_PAGE[0]), (2.8, Z)).rot('fore_l', (0, Z), (.3, Z), (1.1, ON_THE_PAGE[1]), (2.4, ON_THE_PAGE[1]), (2.8, Z)).rot('stamp', (0, Z), (.3, Z), (1.1, ON_THE_PAGE[2]), (2.4, ON_THE_PAGE[2]), (2.8, Z))
    for k, b in enumerate(TOMES):
        a.rot(b, (0, Z), (.12, (0, 0, .4 * k)), (.35, (0, 0, -.9 * k)), (.6, (0, 0, .7 * k)), (.85, (0, 0, -.4 * k)), (1.1, Z), (2.8, Z))

    HOPES = {'arm_r': (-46, -14, 0), 'fore_r': (30, 0, 0), 'arm_l': (-46, 14, 0), 'fore_l': (30, 0, 0), 'torso': (12, 0, 0), 'head': (-10, 0, 0)}

    # Somebody holds a book. He has seen it. He holds out both his hands and does not dare to move
    a = r.anim('misc.hopes', 2.0, True)
    for b, v in HOPES.items():
        a.wave(b, {'head': (1.5, 0, 3)}.get(b, (2.2, 0, 0)), base=v, phase=.0 if b == 'torso' else .15)
    a.wave('visor', (-4, 0, 0), base=(-6, 0, 0))
    sway(a, 1, 1)

    # Somebody has brought one back. He takes it with both hands. He looks at the date. He stamps it, softly, and lays it to the others on his back, where it belongs
    a = r.anim('misc.returned', 3.0, HOLD)
    a.rot('torso', (0, HOPES['torso']), (.22, (15, 0, 0)), (.6, (3, 0, 0)), (1.0, (6, 0, 0)), (1.25, (10, 0, 0)), (1.5, (8, 0, 0)), (1.95, (-6, -16, 0)), (2.3, (-4, -14, 0)), (2.65, (7, 0, 0)), (3.0, Z))
    a.rot('head', (0, HOPES['head']), (.3, (-4, 0, 0)), (.62, (18, 0, 0)), (.95, (20, 0, 8)), (1.3, (18, 0, 0)), (1.6, (6, 0, 0)), (2.0, (0, -28, 0)), (2.3, (2, -26, 0)), (2.65, (16, 0, 0)), (3.0, Z))
    a.rot('arm_r', (0, HOPES['arm_r']), (.22, (-50, -16, 0)), (.62, (-30, -20, 0)), (1.0, (-22, -26, 0)), (1.3, (-22, -26, 0)), (1.55, (-28, -22, 0)), (1.8, (-104, -6, 14)), (2.05, (-164, 6, 16)), (2.3, (-160, 16, 12)), (2.62, (-60, 0, 8)), (3.0, Z))
    a.rot('fore_r', (0, HOPES['fore_r']), (.62, (-10, 0, 0)), (1.0, (-4, 0, 0)), (1.55, (-8, 0, 0)), (2.05, (-30, 0, 0)), (2.3, (-44, 0, 0)), (2.62, (-10, 0, 0)), (3.0, Z))
    a.rot('arm_l', (0, HOPES['arm_l']), (.22, (-50, 16, 0)), (.62, (-28, 16, 0)), (.95, (-46, 24, -14)), (1.1, (-58, 26, -16)), (1.25, ON_THE_PAGE[0]), (1.45, ON_THE_PAGE[0]), (1.7, (-22, 16, -8)), (3.0, Z)).rot('fore_l', (0, HOPES['fore_l']), (.62, Z), (1.0, (-40, 20, 10)), (1.25, ON_THE_PAGE[1]), (1.45, ON_THE_PAGE[1]), (1.8, Z), (3.0, Z)).rot('stamp', (0, Z), (.8, Z), (1.25, ON_THE_PAGE[2]), (1.45, ON_THE_PAGE[2]), (1.9, Z), (3.0, Z))
    for k, b in enumerate(TOMES):                                                         # those above it make room for it
        a.pos(b, (0, Z), (1.95, Z), (2.12, (0, 1.9 if k > 4 else 0, 0)), (2.34, (0, 1.9 if k > 4 else 0, 0)), (2.44, (0, -.1, 0)), (2.52, Z), (3.0, Z)).rot(b, (0, Z), (2.05, Z), (2.2, (0, 0, .5 * k)), (2.44, (0, 0, -.35 * k)), (2.7, (0, 0, .15 * k)), (3.0, Z))
    a.scale('brought', (0, ON), (2.36, ON), (2.361, OFF), (3.0, OFF))
    fine(a)

    def palm(side, *off):
        x = -6.2 if side == 'r' else 6.2

        def at(t):
            m = stands(a, f'fore_{side}', t)
            return (m @ np.array([x + off[0], 12 + off[1], off[2], 1]))[:3]
        return at

    def frame(bone):
        def at(t):
            m = stands(a, bone, t)[:3, :3]
            return m / np.linalg.norm(m, axis=0)
        return at

    def on(bone, turn, *at):
        return lambda t: (frame(bone)(t) @ turn, (stands(a, bone, t) @ np.array([*at, 1]))[:3])
    hands = lambda t: (turned(24), (palm('r', 0, 0, -1)(t) + palm('l', 0, 0, -1)(t)) / 2 + np.array([0, .8, -1.5]))
    right = lambda t: (frame('fore_r')(t) @ turned(-90), palm('r', 1.2, -1.6, -1)(t))
    page, beside, inside = on('tray', turned(0, 6), .3, 18.4, -6.3), on('pile', turned(0, 0, 0), -8.5, 26.4, 5.5), on('pile', turned(0, 0, 0), -.5, 26, 6.4)
    carry(a, 'brought', (0, 20, -14), (0, .22, there(turned(8), 0, 19.5, -23), hands, 0), (.22, .75, hands, hands, 0), (.75, 1.0, hands, page, 0), (1.0, 1.52, page, page, 0), (1.52, 1.72, page, right, 0), (1.72, 1.98, right, right, 0), (1.98, 2.14, right, beside, 0),
          (2.14, 2.36, beside, inside, 0), (2.36, 3.0, inside, inside, 0))

    # The last one. He shuts the ledger and lays his hand on it. He lifts a hat he is not wearing. The cord gives, and what he has carried all that time falls off his back, a book at a time. What is left is a coat, and then not even that
    a = r.anim('misc.closed', 4.4, HOLD)
    a.rot('torso', (0, Z), (.5, (10, 6, 0)), (.95, (12, -4, 0)), (1.3, (4, 0, 0)), (1.75, (-8, 0, 0)), (2.0, (-8, 0, 0)), (2.5, (20, 0, 0)), (2.9, (15, 0, 0)), (3.35, (4, 0, 0)), (3.95, (30, 0, 0)), (4.4, (34, 0, 0)))
    a.rot('head', (0, Z), (.5, (20, 0, 0)), (1.25, (22, 0, 0)), (1.75, (-10, 0, 0)), (2.0, (-10, 0, 0)), (2.5, (22, 0, 0)), (2.9, (16, 0, 0)), (3.35, (-14, 0, 0)), (3.95, (28, 0, 0)), (4.4, (34, 0, 0)))
    a.rot('arm_r', (0, Z), (.3, (-18, -34, 0)), (.55, (-34, -4, 0)), (.8, (-20, 22, 0)), (1.25, (-14, 16, 0)), (1.75, (-138, 8, 6)), (2.0, (-140, 8, 6)), (2.5, (-52, 0, 34)), (2.8, (-34, 0, 26)), (3.35, (2, 0, 10)), (4.4, (4, 0, 14)))
    a.rot('fore_r', (0, Z), (.55, (-20, 0, 0)), (.8, (-26, 0, 0)), (1.25, (-24, 0, 0)), (1.75, (-46, 0, 0)), (2.0, (-46, 0, 0)), (2.5, (-6, 0, 0)), (3.35, Z), (4.4, Z))
    a.rot('arm_l', (0, Z), (.35, (-26, 24, -12)), (.8, (-20, 26, -16)), (1.3, (-16, 22, -12)), (1.8, (4, 0, -4)), (3.35, (6, 0, -8)), (4.4, (10, 0, -8))).rot('fore_l', (0, Z), (.35, (-24, 10, 6)), (1.3, (-24, 10, 6)), (1.8, Z), (4.4, Z))
    # his right hand takes the page by its edge and turns the whole half over
    a.rot('leaf_r', (0, Z), (.3, Z), (.42, (0, 0, 24)), (.62, (0, 0, 104)), (.78, (0, 0, 180)), (.86, (0, 0, 170)), (.94, (0, 0, 180)), (4.4, (0, 0, 180))).pos('ledger', (0, Z), (.76, Z), (.86, (0, .35, 0)), (.94, Z), (4.4, Z)).rot('tray', (0, Z), (.77, Z), (.84, (3, 0, 0)), (.96, Z), (4.4, Z))
    # a coat with nobody in it comes down
    a.scale('body', (0, ON), (3.35, ON), (3.55, (1.02, .94, 1.02)), (3.95, (1.14, .2, 1.18)), (4.05, (1.1, .24, 1.14)), (4.4, (1.16, .14, 1.2)))
    for k, b in enumerate(TOMES):
        a.rot(b, (0, Z), (1.75, Z), (1.95, (0, 0, .5 * k)), (2.2, (0, 0, -.6 * k)), (2.45, (0, 0, .3 * k)), (4.4, (0, 0, .3 * k)))
    a.rot('string', (0, Z), (1.9, Z), (2.05, (0, 0, 14)), (2.3, (-8, 0, 60)), (4.4, (-8, 0, 60))).pos('string', (0, Z), (2.0, Z), (2.45, (6, -22, 6)), (4.4, (6, -22, 6))).scale('string', (0, ON), (2.44, ON), (2.46, OFF), (4.4, OFF))
    falls = [(2.2 + .13 * (6 - k), 2.2 + .13 * (6 - k) + .3 + .022 * k) for k in range(7)]
    for k, b in enumerate(TOMES):
        t0, t1 = falls[k]
        a.scale(b, (0, ON), (t0, ON), (t0 + .001, OFF), (4.4, OFF)).scale(f'fallen_{k}', (0, OFF), (t0 - .001, OFF), (t0, ON), (4.4, ON))
    fine(a)
    for k, b in enumerate(TOMES):
        t0, t1 = falls[k]
        bone, box = r.by_name[f'fallen_{k}'], r.by_name[b].cubes[0]
        (x, y, z), h = bone.pivot, box.size[1]
        sx = -1 if k % 2 else 1
        rests = (sx * (2.5 + 1.4 * (k % 3)), (0, 0, 0, 0, 3.1, 0, 2.1)[k] + .02 * k, 12.5 + (0, 3, 9, 6, 1.5, 11, 7)[k])
        was, turn = on(b, turned(), x, y, z), turned(0, 34 * sx + 23 * k)
        down, hop = there(turn, *rests), there(turned(0, 34 * sx + 23 * k + 9 * sx), rests[0] + .8 * sx, rests[1], rests[2] + 1.2)
        carry(a, f'fallen_{k}', (x, y, z), (0, t0, was, was, 0), (t0, t1, lambda t, w=was(t0): w, down, 1.8), (t1, t1 + .16, down, hop, 1.3), (t1 + .16, 4.4, hop, hop, 0))


def _named(pool, key):
    pool['entries'][0]['modifier'] = [{'type': 'minecraft:set_name', 'name': {'translate': f'item.frostbound.{key}'}, 'target': 'item_name'},
                                      {'type': 'minecraft:set_lore', 'lore': [{'translate': f'item.frostbound.{key}.lore', 'color': 'gray', 'italic': True}], 'mode': 'replace_all'}]
    return pool


CREATURES = {
    'bookworm': dict(
        name='Bookworm', rig=bookworm,
        voice={'ambient': ('Bookworm mumbles', loan('entity.silverfish.ambient', .3, .7)), 'hurt': ('Bookworm hurts', loan('entity.silverfish.hurt', .5, .8)), 'death': ('Bookworm closes', loan('entity.silverfish.death', .5, .7), loan('item.book.put', 1, .8))},
        sounds={'hum': ('Bookworm considers', loan('entity.villager.ambient', .25, 1.9)), 'pull': ('A book is taken out', loan('block.chiseled_bookshelf.pickup', 1, 1)), 'open': ('A book is opened', loan('item.book.page_turn', 1, .8)),
                'bite': ('Bookworm eats a page', loan('item.book.page_turn', .6, 1.6), loan('entity.generic.eat', .25, 1.7)), 'put': ('A book is put back', loan('block.chiseled_bookshelf.insert', 1, 1.1)), 'hiccup': ('Bookworm hiccups', loan('entity.frog.tongue', .7, 1.7)),
                'letter': ('A letter gets out', loan('block.amethyst_block.chime', .8, 1.3)), 'adjust': ('Spectacles are pushed up', loan('item.spyglass.use', .6, 1.8))},
        loot=[drop('minecraft:paper', 0, 2), drop('minecraft:book', 1, 1, chance=.06)],
        egg=('#dbd2ab', [('#e8e1c4', 6), ('#b3a77c', 4)], ([
            '................', '................', '................', '......ssss......', '.....ssssss.....', '....bbb.bbb.....', '....bkbbbkb.....', '....bbb.bbb.....', '.....ssssss.....', '.....orrrro.....', '.....orrrro.....', '.....ommmmo.....',
            '......mmmm......', '................', '................', '................'], dict(s='#e8e1c4', b='#a98a50', k='#241c18', r='#6a3634', m='#4c5b3c', o='#cfc2a0')))),
    'the_overdue': dict(
        name='The Overdue', rig=the_overdue,
        voice={'ambient': ('Pages are counted', loan('item.book.page_turn', .7, .5)), 'hurt': ('The Overdue cracks', loan('block.glass.hit', .8, .6)), 'death': ('The Overdue is closed', loan('block.glass.break', .8, .5), loan('item.book.put', 1, .5))},
        sounds={'dip': ('A pen is dipped', loan('item.bottle.fill', .4, 1.6)), 'scratch': ('A pen scratches', loan('ui.cartography_table.take_result', .6, 1.5)), 'kneel': ('Three notes go down', loan('block.note_block.bass', 1.2, 1)), 'still': ('One long note', loan('block.note_block.flute', 1.2, 1)),
                'run': ('Three notes go up', loan('block.note_block.xylophone', 1.2, 1)), 'tick': ('Time runs out', loan('block.note_block.hat', .7, 1)), 'obeyed': ('You are let off', loan('block.note_block.bell', .5, 1.5)), 'stamp': ('A stamp comes down', loan('block.anvil.land', .35, 1.4), loan('item.book.put', 1, .6)),
                'fined': ('You are fined', loan('block.note_block.didgeridoo', .7, .6)), 'burst': ('A letter bursts', loan('block.amethyst_block.break', 1, .8)), 'blot': ('Ink runs', loan('entity.squid.squirt', .7, .8)), 'returned': ('A book is returned', loan('block.chiseled_bookshelf.insert.enchanted', 1, 1)),
                'hopes': ('Somebody hopes', loan('entity.villager.ambient', .4, .55)), 'thud': ('A book falls down', loan('item.book.put', .9, .6), loan('block.wood.fall', .5, .9)),
                'closed': ('An account is closed', loan('block.enchantment_table.use', .8, .7)), 'slide': ('Ice scrapes over stone', loan('block.glass.step', .35, .5))},
        loot=[drop('minecraft:paper', 0, 2), drop('minecraft:ink_sac', 0, 1), _named(drop('minecraft:paper', 1, 1, chance=.08), 'last_reminder'), drop('minecraft:writable_book', 1, 1, chance=.05)],
        egg=('#4a4a42', [('#5a5a50', 6), ('#3a3a34', 4)], ([
            '.....rrrrr......', '....oooooo......', '.....mmmmm......', '...gggggggg.....', '..gggggggg......', '....iiiiii......', '....ikiiki......', '....iiiiii......', '.....pppp...w...', '....uuuuuu.ww...', '....uuyuu..w....', '..dddddddddw....',
            '..dppppppd......', '...iiiiii.......', '................', '................'], dict(r='#6a3634', o='#8d6d3a', m='#4c5b3c', g='#64734d', i='#a7bfc0', k='#0f0f0d', p='#cfc2a0', u='#56402e', y='#a98a50', d='#705846', w='#d2dcda'))),
        spawns=(100, 1, 1), fear=8, tags=['frostbound:frost_legion']),
}
ITEMS = {}
WORDS = {
    'item.frostbound.last_reminder': 'Last Reminder', 'item.frostbound.last_reminder.lore': 'One cookbook, lent to the harbor. He has crossed out "last" four times.',
    'entity.frostbound.written_word': 'Written Word',
    # what the clerk writes: one short word each, in capitals
    'wild.frostbound.overdue.kneel': 'KNEEL', 'wild.frostbound.overdue.still': 'STILL', 'wild.frostbound.overdue.run': 'RUN',
    'wild.frostbound.overdue.fined': 'Fined. Unpaid: %s', 'wild.frostbound.overdue.paid': 'Let off. Unpaid: %s', 'wild.frostbound.overdue.settled': 'Returned. Nothing unpaid.',
    # what comes out of a Bookworm: short words, in capitals
    'wild.frostbound.bookworm.word.1': 'JAM', 'wild.frostbound.bookworm.word.2': 'SOUP', 'wild.frostbound.bookworm.word.3': 'OOPS', 'wild.frostbound.bookworm.word.4': 'TEA', 'wild.frostbound.bookworm.word.5': 'GOOSE', 'wild.frostbound.bookworm.word.6': 'MOON',
    'item.frostbound.nibbled_page': 'Nibbled Page',
    'item.frostbound.nibbled_page.1': '"... and the harbor sent for a cookbook, and gave a herring as security ..."',
    'item.frostbound.nibbled_page.2': '"... births: one. Deaths: none. Weddings: one, the date to follow ..."',
    'item.frostbound.nibbled_page.3': '"... carried the last cart out into the wood, where fire would not follow ..."',
    'item.frostbound.nibbled_page.4': '"... Room Three asks again for all books lent before the frost. Nobody has the heart to tell him ..."',
    'item.frostbound.nibbled_page.5': '"... it was not the moths. Moths do not put the covers back ..."',
    'item.frostbound.nibbled_page.6': '"... found: one pair of spectacles, on the lower shelf. Nobody has asked for them ..."',
}
SEEN = dict(id='loose_letters', title='Food for Thought', text='Watch a Bookworm finish a book and hiccup', icon='stacked_tomes')
TESTS = {'wild_archives_worm': 1000, 'wild_archives_worm_no_way': 200, 'wild_archives_worm_hurt': 700, 'wild_archives_words': 900, 'wild_archives_fine': 300, 'wild_archives_struck': 300, 'wild_archives_blot': 300, 'wild_archives_wall': 300,
         'wild_archives_book': 900, 'wild_archives_hopes': 400, 'wild_archives_dies': 400, 'wild_archives_unloaded': 400, 'wild_archives_worm_no_floor': 1000, 'wild_archives_got_away': 300}
