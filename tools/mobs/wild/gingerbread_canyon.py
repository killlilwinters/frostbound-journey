"""gingerbread_canyon: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py."""
from wildkit import *

LAND = 'gingerbread_canyon'

BAKED = ramp('#8a4f22', '#b06d2f', '#cf8d40', '#e2ab59', '#f0cb84', n=8)
CRUMB = ramp('#deb268', '#eec987', '#f7dfab', n=5)
COCOA = ramp('#3d2115', '#54301f', '#6d422b', '#855838', n=5)
BUTTER = ramp('#dfa945', '#efc565', '#f9e08f', n=5)


# --------------------------------------------------------------------------------------------------- waffle golem
def waffle_golem():
    """A waffle that stands on its edge. The iron has left three pockets by three; two of them have eyes at the bottom, and one is where the cocoa goes. The grid is a box of its own around the slab,
    open where the pockets
    are, so that they are really deep. The two upper corners can come off."""
    r = Rig('waffle_golem', 64, seed=523, visible=(2, 2))
    root = r.bone('root')
    body = root.bone('body', (0, 3, 0))

    def grid(col, row, cut=(), open_=()):
        """The ridges. col and row: where this piece begins in the whole waffle; cut: the sides on which it has been broken off; open_: where it only ever touches the next piece, which has a side there already."""
        def paint(f):
            f.material(BAKED[4:7], grain=.8, fall=.5)
            for side, turned in ((f.front, False), (f.back, True)):
                for y in range(f.h):
                    for x in range(f.w):
                        gx, gy = col + (f.w - 1 - x if turned else x), row + y
                        if gx % 4 and gy % 4:
                            side[y, x] = 0
                        elif gx % 4 == 0 and gy % 4 == 0:
                            side[y, x] = C(f.pick(BAKED[4:6]))                             # where two ridges meet the iron was hottest
                        elif gy % 4 == 0:
                            side[y, x] = C(f.pick(BAKED[5:8]))                             # light from above
            for side in (f.left, f.right):                                                # the seam where the two halves of the iron met
                side[:, f.d // 2] = [f.pick(BAKED[2:4]) for _ in range(f.h)]
            for side in cut:
                a = getattr(f, side)
                a[:] = [[f.pick(CRUMB) for _ in range(a.shape[1])] for _ in range(a.shape[0])]
                f.speckle(BAKED[5], .12, faces=[side])
                rim = (a[:, 0], a[:, -1]) if side in ('left', 'right') else (a[0], a[-1])            # seen through the pockets of a whole waffle this is only the side of a ridge
                for line in rim:
                    line[:] = C(BAKED[2])
            for side in open_:
                getattr(f, side)[:] = 0
        return paint

    def floor(col, row, more=None, cut=()):
        """What lies at the bottom of the pockets, in the shadow of the ridges."""
        def paint(f):
            f.material(BAKED[2:5], grain=.8, fall=.3)
            for side, turned in ((f.front, False), (f.back, True)):
                for y in range(f.h):
                    for x in range(f.w):
                        gx, gy = (col + (f.w - 1 - x if turned else x)) % 4, (row + y) % 4
                        if gx == 0 or gy == 0:
                            side[y, x] = C(f.pick(BAKED[0:2]))
                        elif gy == 1:
                            side[y, x] = C(f.pick(BAKED[1:3]))
                        elif gy == 3:
                            side[y, x] = C(f.pick(BAKED[3:5]))
            for side in cut:
                a = getattr(f, side)
                a[:] = [[f.pick(CRUMB) for _ in range(a.shape[1])] for _ in range(a.shape[0])]
            if more:
                more(f)
        return paint

    def face(f):
        """The slab begins one row above the eyes."""
        for x in (3, 9):
            f.front[1:3, x] = C('#24150f')
        for y in range(5, 8):                                                             # it has never owned a napkin
            for x in range(5, 8):
                f.front[y, x] = C(f.pick([COCOA[0:2], COCOA[1:3], COCOA[2:4]][y - 5]))

    body.cube((-6.5, 3, -2.5), (13, 9, 5), grid(0, 4, ('top',)))
    body.cube((-6.5, 3, -1.5), (13, 9, 3), floor(0, 4, face, ('top',)), inflate=-.03)
    body.cube((-2.5, 12, -2.5), (5, 4, 5), grid(4, 0, ('left', 'right'), ('bottom',)))
    body.cube((-2.5, 12, -1.5), (5, 4, 3), floor(4, 0, cut=('left', 'right')), inflate=-.03)
    for side, x, col, inner in (('r', -6.5, 0, 'left'), ('l', 2.5, 9, 'right')):
        corner = body.bone(f'corner_{side}', (x + 2, 13, 0))
        corner.cube((x, 12, -2.5), (4, 4, 5), grid(col, 0, open_=(inner, 'bottom')))
        corner.cube((x, 12, -1.5), (4, 4, 3), floor(col, 0, cut=(inner, 'bottom')), inflate=-.03)

    pat = body.bone('butter', (0, 16, 0), (0, 12, 0))
    pat.cube((-2, 15.9, -1.5), (4, 2, 3), lambda f: f.material(BUTTER[1:], grain=.6, fall=.9))
    drip = body.bone('drip', (0, 16, 0))                                                    # it has begun to melt, once, on a warmer day
    drip.cube((-1, 15.2, -3), (3, 1, 5), lambda f: f.material(BUTTER[1:4], grain=.6, fall=.4), inflate=-.1)
    drip.cube((0, 12.4, -3), (1, 3, 1), lambda f: f.material(BUTTER[1:4], grain=.6, fall=.6), inflate=-.12)

    def roll(f):
        """A rolled wafer, dipped in chocolate at the end."""
        f.material(BAKED[3:7], grain=.6, fall=.5)
        for k, side in enumerate((f.front, f.left, f.back, f.right)):
            for y in range(side.shape[0]):
                for x in range(side.shape[1]):
                    if (y * 2 + x + k * 2) % 8 < 2:
                        side[y, x] = C(mix(side[y, x], BAKED[1], .55))
        f.rows(f.h - 3, f.h, COCOA[1:4], jitter=0)
        for side in f.sides():
            for x in range(side.shape[1]):
                if f.rng.random() < .4:
                    side[f.h - 4, x] = C(f.pick(COCOA[2:4]))
        f.bottom[:] = [[f.pick(COCOA[0:2]) for _ in range(f.w)] for _ in range(f.d)]

    def foot(f):
        f.material(BAKED[3:6], grain=.6, fall=.4)
        f.rows(1, f.h, COCOA[1:4])
        f.bottom[:] = [[f.pick(COCOA[0:2]) for _ in range(f.w)] for _ in range(f.d)]

    def morsel(wet, first):
        """Half of a corner, as it sits in the hand: one pocket, broken in two."""
        def paint(f):
            tones = COCOA[1:4] if wet else BAKED[4:7]
            f.material(tones, grain=.7, fall=.6)
            for side in (f.front, f.back):
                side[(0 if first else 1), 1:3] = C(COCOA[0] if wet else BAKED[2])
            if not wet:
                f.top[:] = [[f.pick(CRUMB) for _ in range(f.w)] for _ in range(f.d)]
        return paint
    for side, sx in (('r', -1), ('l', 1)):
        arm = body.bone(f'arm_{side}', (sx * 7.6, 10, 0))
        arm.cube((sx * 7.6 - 1, 2.5, -1), (2, 8, 2), roll, mirror=sx > 0, share='arm')
        piece = arm.bone(f'piece_{side}', (sx * 7.6, 3, 0))
        piece.cube((sx * 7.6 - 2, 1, -1.5), (4, 2, 3), morsel(False, True), share='dry')
        piece.bone(f'raw_{side}', (sx * 7.6, 1, 0)).cube((sx * 7.6 - 2, -1, -1.5), (4, 2, 3), morsel(False, False), share='raw', inflate=-.02)
        soaked = piece.bone(f'soaked_{side}', (sx * 7.6, 1, 0))
        soaked.cube((sx * 7.6 - 2, -1, -1.5), (4, 2, 3), morsel(True, False), share='wet', inflate=-.04)
        root.bone(f'leg_{side}', (sx * 3, 3, 0)).cube((sx * 3 - 1.5, 0, -1.5), (3, 3, 3), foot, mirror=sx > 0, share='leg')
    moves_of_the_golem(r)
    return r


NONE, WHOLE = (0, 0, 0), (1, 1, 1)
GONE = 1.15                                                                               # when the first corner comes off, in seconds of misc.snap
BOW = (52, 0, 0)


def hold(a, bone, size):
    """The same size from beginning to end."""
    return a.scale(bone, (0, size), (a.length, size))


def frame(r, bone, pose, upto=None):
    """Where a bone is, with everything it hangs on, as a matrix; upto: seen from this bone. riglib's own signs."""
    b, m = r.by_name[bone], np.eye(4)
    while b is not None and b.name != upto:
        p = list(pose.get(b.name, ())) + [0] * 6
        m = riglib._trans(p[3:6]) @ riglib._around(b.pivot, [b.rot[k] + p[k] for k in range(3)]) @ m
        b = r.by_name[b.parent] if b.parent else None
    return m


def torn(r, a, side, grip, off, there, *before):
    """The corner goes with the hand that has hold of it since `grip`: it comes off at `off` and is where the morsel is going to be at `there`, when the one takes the place of the other.
    before: how far it has been bent until then, as (second, degrees)."""
    corner, arm, sx = r.by_name[f'corner_{side}'], f'arm_{side}', -1 if side == 'r' else 1
    now, held = frame(r, arm, a.pose(there), 'body'), frame(r, arm, a.pose(grip), 'body')
    m = now[:3, :3] @ held[:3, :3].T
    turn = tuple(map(float, (-np.degrees(np.arctan2(m[2, 1], m[2, 2])), np.degrees(np.arcsin(np.clip(-m[2, 0], -1, 1))), -np.degrees(np.arctan2(m[1, 0], m[0, 0])))))
    assert np.allclose(riglib._around((0, 0, 0), turn)[:3, :3], m, atol=1e-6)
    middle, morsel = np.array((sx * 4.5, 14, 0)), (now @ [sx * 7.6, 1, 0, 1])[:3]
    way = morsel - corner.pivot - m @ (middle - corner.pivot)
    last = before[-1][1] if before else 0
    a.rot(corner.name, (0, NONE), *[(t, (0, 0, sx * w)) for t, w in before], (off, (0, 0, sx * last)), (there, turn), (a.length, turn))
    a.pos(corner.name, (0, NONE), (off, NONE), (there, tuple(map(float, way))), (a.length, tuple(map(float, way))))
    a.scale(corner.name, (0, WHOLE), (off, WHOLE), (there - .001, (1, 1, .7)), (there, NONE), (a.length, NONE))


def lets_go(r, a, bone, hangs, off, deep):
    """What is soaked gets long, lets go, and falls straight down, as fast as things fall, whatever the arm does."""
    keys = [(0, NONE), (off, NONE)]
    for k in range(1, 9):
        t, fallen = off + k * .025, 16 * .04 * (k * .5) ** 2
        turned = frame(r, r.by_name[bone].parent, a.pose(t))[:3, :3]
        keys.append((t, tuple(float(v) for v in turned.T @ (0, -min(fallen, deep), 0))))
        if fallen >= deep:
            break
    a.scale(bone, (0, NONE), (.499, NONE), (.5, WHOLE), (hangs, WHOLE), (off - .02, (.8, 1.7, .85)), (off + .04, WHOLE), (t, WHOLE), (t + .001, NONE), (a.length, NONE))
    return a.pos(bone, *keys, (a.length, keys[-1][1]))


def moves_of_the_golem(r):
    """The scene, in seven acts. Whatever has come off stays off until misc.grow."""
    def act(name, long, off='', bite=(0, 0), wet=(0, 0), raw=(0, 0)):
        """off: the corners that are missing all the way through; bite and wet: what the right and the left hand hold, and whether its lower half is soaked; raw: not yet."""
        a = r.anim(name, long, True if name == 'misc.idle' else 'hold_on_last_frame')
        for k, side in enumerate('rl'):
            a.scale(f'corner_{side}', *[(t, NONE if side in off else WHOLE) for t in (0, long)])
            a.scale(f'piece_{side}', *[(t, WHOLE if bite[k] else NONE) for t in (0, long)])
            a.scale(f'soaked_{side}', *[(t, WHOLE if wet[k] else NONE) for t in (0, long)])
            a.scale(f'raw_{side}', *[(t, WHOLE if raw[k] else NONE) for t in (0, long)])
        return a

    def switch(a, bone, *when):
        """There one moment and gone the next, or the other way round. when: (second, there or not)"""
        keys, now = [], None
        for t, there in when:
            if now is not None:
                keys.append((t - .001, WHOLE if now else NONE))
            keys.append((t, WHOLE if there else NONE))
            now = there
        return a.scale(bone, *keys, (a.length, WHOLE if now else NONE))

    a = act('misc.idle', 4.0)
    a.wave('body', (0, 0, 1.2)).wave('arm_r', (0, 0, 3), base=(0, 0, 4), phase=.1).wave('arm_l', (0, 0, -3), base=(0, 0, -4), phase=.1).wave('butter', (0, 2, 0), phase=.3)

    # it has found cocoa. It leans over and smells it, twice, and makes sure that it is alone with it
    a = act('misc.sniff', 1.7)
    a.rot('body', (0, NONE), (.35, (24, 0, 0)), (.5, (20, 0, 0)), (.65, (27, 0, 0)), (.8, (22, 0, 0)), (1.05, (-3, 0, 0)), (1.2, (0, 24, 0)), (1.36, (0, 24, 0)), (1.54, (0, -20, 0)), (1.7, NONE))
    a.pos('butter', (0, NONE), (.42, NONE), (.6, (0, 0, -.8)), (.95, (0, 0, -.8)), (1.2, NONE), (1.7, NONE))
    for side, sx in (('r', 1), ('l', -1)):
        a.rot(f'arm_{side}', (0, (0, 0, sx * 4)), (.35, (22, 0, sx * 14)), (.8, (26, 0, sx * 14)), (1.1, (-6, 0, sx * 6)), (1.7, (0, 0, sx * 4)))

    # it takes itself by the corner. Once, twice, and off
    up, grip = (-143, 0, 31), (-150, 0, 38)
    a = act('misc.snap', 1.8, raw=(1, 0))
    a.rot('arm_r', (0, (0, 0, 4)), (.12, (12, 0, 8)), (.42, up), (.55, up), (.66, (-128, 0, 20)), (.78, up), (.88, up), (.98, (-124, 0, 16)), (1.06, grip), (GONE, (-122, 0, 6)), (1.3, (-96, 0, -4)),
          (1.5, (-84, -14, 0)), (1.8, (-84, -14, 0)))
    a.rot('body', (0, NONE), (.42, (0, 0, 3)), (.55, (0, 0, 3)), (.66, (0, 0, -6)), (.78, (0, 0, 3)), (.88, (0, 0, 4)), (.98, (0, 0, -9)), (1.06, (0, 0, -9)), (GONE + .1, (0, 0, 11)), (1.36, (0, 0, -3)), (1.5, NONE),
          (1.8, (7, 0, 0)))
    a.rot('leg_l', (0, NONE), (1.06, NONE), (GONE + .1, (0, 0, -16)), (1.4, NONE), (1.8, NONE))
    a.rot('arm_l', (0, (0, 0, -4)), (.98, (0, 0, -8)), (GONE + .1, (0, 0, -52)), (1.4, (0, 0, -10)), (1.8, (0, 0, -4)))
    a.pos('butter', (0, NONE), (1.1, NONE), (GONE + .12, (1.1, 0, 0)), (1.5, NONE), (1.8, NONE)).rot('butter', (0, NONE), (1.1, NONE), (1.28, (0, 18, 0)), (1.8, NONE))
    torn(r, a, 'r', 1.06, 1.1, 1.2, (.55, 0), (.66, 7), (.78, 3), (.88, 3), (.98, 13), (1.06, 6))
    switch(a, 'piece_r', (0, False), (1.2, True))

    # into the cocoa with it. One does not hurry such a thing. One should have
    low, high = (-86, 0, 0), (-92, 0, 0)
    a = act('misc.dip', 3.2, off='r', bite=(1, 0), wet=(1, 0))
    a.rot('body', (0, (7, 0, 0)), (.1, (-4, 0, 0)), (.55, BOW), (.9, (48, 0, 0)), (1.15, BOW), (1.4, (49, 0, 0)), (1.65, BOW), (2.0, BOW), (2.35, (28, 0, 0)), (3.2, (30, 0, 0)))
    a.rot('arm_r', (0, (-84, -14, 0)), (.1, (-96, -8, 0)), (.55, low), (.9, (-92, 0, 0)), (1.15, low), (1.4, (-92, 0, 0)), (1.65, low), (2.0, low), (2.35, high), (2.62, high), (2.7, (-101, 0, 0)), (2.86, (-90, 0, 0)), (3.2, (-90, 0, 0)))
    a.rot('arm_l', (0, (0, 0, -4)), (.55, (30, 0, -22)), (2.0, (30, 0, -22)), (2.35, (8, 0, -8)), (3.2, (-4, 0, -4)))
    a.pos('butter', (0, NONE), (.45, NONE), (.75, (0, 0, -1.2)), (1.9, (0, 0, -1.2)), (2.6, (0, 0, -.4)), (3.2, (0, 0, -.4)))
    a.rot('soaked_r', (0, NONE), (2.2, NONE), (2.62, (52, 0, 0)), (2.8, (70, 0, 24)), (3.2, (70, 0, 24)))             # it hangs down before it goes
    lets_go(r, a, 'soaked_r', 2.25, 2.62, 11)
    switch(a, 'raw_r', (0, True), (.5, False))

    # it looks at where the corner was. It looks at the cocoa. There is a good second in which nothing happens
    a = act('misc.stare', 2.1, off='r', bite=(1, 0))
    a.rot('body', (0, (30, 0, 0)), (.55, (30, 0, 0)), (.8, (22, 0, 0)), (1.15, (22, 0, 0)), (1.4, (40, 0, 0)), (1.75, (40, 0, 0)), (1.9, (-7, 0, 0)), (2.1, NONE))
    a.rot('arm_r', (0, (-90, 0, 0)), (.55, (-90, 0, 0)), (.8, (-84, -20, 0)), (1.15, (-84, -20, 0)), (1.4, (-38, 0, 4)), (1.75, (-38, 0, 4)), (1.92, (-18, 0, 10)), (2.1, (-10, 0, 6)))
    a.rot('arm_l', (0, (-4, 0, -4)), (1.15, (-4, 0, -4)), (1.4, (-36, 0, -4)), (1.75, (-36, 0, -4)), (1.95, (10, 0, -18)), (2.1, (0, 0, -4)))
    a.scale('body', (0, WHOLE), (1.2, WHOLE), (1.5, (1.03, .93, 1)), (1.75, (1.03, .93, 1)), (1.9, (.98, 1.05, 1)), (2.1, WHOLE))
    a.pos('butter', (0, (0, 0, -.4)), (1.4, (0, 0, -1)), (1.8, (0, 0, -1)), (2.1, NONE))

    # there is another corner. This time it knows how it is done: in, and out
    a = act('misc.again', 1.9, off='r', bite=(1, 0))
    a.rot('arm_l', (0, (0, 0, -4)), (.25, (-143, 0, -31)), (.34, (-150, 0, -38)), (.42, (-120, 0, -4)), (.6, (-70, 0, 0)), (.85, (-96, 0, 0)), (.95, low), (1.05, low),
          (1.18, (-60, 0, 0)), (1.4, (-84, 22, 0)), (1.9, (-76, 22, 0)))
    a.rot('body', (0, NONE), (.25, (0, 0, -4)), (.34, (0, 0, 8)), (.46, (0, 0, -9)), (.6, NONE), (.92, BOW), (1.05, BOW), (1.2, (6, 0, 0)), (1.32, (-8, 0, 0)), (1.5, NONE), (1.9, (6, 0, 0)))
    a.rot('arm_r', (0, (-10, 0, 6)), (.92, (24, 0, 26)), (1.3, (-20, 0, 12)), (1.9, (-10, 0, 6)))
    a.pos('butter', (0, NONE), (.95, NONE), (1.1, (0, 0, -1.1)), (1.3, (0, 0, .7)), (1.6, NONE), (1.9, NONE))
    torn(r, a, 'l', .34, .36, .45, (.25, 0), (.34, 8))
    switch(a, 'piece_l', (0, False), (.45, True))
    switch(a, 'raw_l', (0, True), (.98, False))
    switch(a, 'soaked_l', (0, False), (.98, True))

    # and that is what it was all about. Two bites for the soft half, which cannot wait, and one for the dry one in the other hand
    a = act('misc.eat', 2.3, off='rl', bite=(1, 1), wet=(0, 1))
    mouth = (-66, 60, 0)
    bites = (.35, .75, 1.15)
    chew, reach = [(0, (6, 0, 0))], [(0, (-76, 22, 0)), (.3, mouth)]
    for t in bites[:2]:
        reach += [(t, mouth), (t + .14, (-74, 40, 0))]
    for t in bites:
        chew += [(t - .08, (-4, 0, 0)), (t, (9, 0, 0)), (t + .16, (0, 0, 0))]
    a.rot('body', *chew, (1.5, (0, 0, 8)), (1.7, (0, 0, -8)), (1.9, (0, 0, 7)), (2.1, (0, 0, -4)), (2.3, NONE))
    a.rot('arm_l', *reach, (1.15, (-20, 10, -8)), (1.5, (10, 0, -26)), (1.7, (10, 0, -8)), (1.9, (10, 0, -26)), (2.3, (0, 0, -4)))
    a.rot('arm_r', (0, (-10, 0, 6)), (.72, (-10, 0, 6)), (1.06, (-66, -60, 0)), (1.17, (-66, -60, 0)), (1.5, (10, 0, 8)), (1.7, (10, 0, 26)), (1.9, (10, 0, 8)), (2.3, (0, 0, 4)))
    switch(a, 'soaked_l', (0, True), (.35, False))
    switch(a, 'piece_l', (0, True), (.75, False))
    switch(a, 'piece_r', (0, True), (1.15, False))
    a.rot('butter', (0, NONE), (1.4, NONE), (1.6, (0, -14, 0)), (1.8, (0, 14, 0)), (2.0, (0, -10, 0)), (2.3, NONE))

    # nothing a warm waffle cannot get over: it holds its breath, and they are back, first the one and then the other
    a = act('misc.grow', 1.6, off='rl')
    a.scale('body', (0, WHOLE), (.35, (1.05, .92, 1.05)), (.5, (.97, 1.05, 1)), (.65, WHOLE), (.8, (1.04, .94, 1.04)), (.92, (.98, 1.04, 1)), (1.1, WHOLE), (1.6, WHOLE))
    a.rot('body', (0, NONE), (.45, NONE), (.55, (0, 0, 5)), (.7, NONE), (.88, NONE), (.98, (0, 0, -5)), (1.15, NONE), (1.6, NONE))
    for side, sx, t in (('r', 1, .42), ('l', -1, .85)):
        a.scale(f'corner_{side}', (0, NONE), (t, NONE), (t + .12, (1.3, 1.3, 1.15)), (t + .22, (.94, .94, .97)), (t + .32, WHOLE), (1.6, WHOLE))
        a.rot(f'arm_{side}', (0, (0, 0, sx * 4)), (.35, (0, 0, sx * 26)), (1.1, (0, 0, sx * 26)), (1.25, (0, 0, sx * 2)), (1.6, (0, 0, sx * 4)))

    a = act('misc.mend', .6)                                                              # the same when it has not been its own idea
    a.scale('body', (0, WHOLE), (.16, (1.05, .92, 1.05)), (.28, (.97, 1.06, 1)), (.44, WHOLE), (.6, WHOLE))


# ------------------------------------------------------------------------------------------------------ stale man
STALE = ramp('#4a3226', '#614435', '#785846', '#8f6d57', '#a5846c', n=8)
ICE = ramp('#7f9ea6', '#a3bec2', '#c6d9d9', '#e4eeec', n=6)
ICING = ramp('#a1978a', '#bdb5a8', '#d2ccc0', n=4)
PIT = ramp('#130d0b', '#1f1512', '#2c1e19', n=3)
LIMBS = ('head', 'arm_r', 'arm_l', 'leg_r', 'leg_l')


def dough(f):
    """Gingerbread that has been hard for longer than anybody can remember: pores, hairlines, and rime wherever something can lie."""
    f.material(STALE[2:7], grain=.9, fall=1.0)
    f.speckle(STALE[1], .05)
    f.speckle(STALE[7], .04)
    f.back[:] = [[mix(p, STALE[1], .35) for p in line] for line in f.back]                  # the side it lay on in the oven


def clear(f):
    """What the frost has put in the place of what has crumbled away. One can see through it."""
    f.material(ICE[1:5], grain=.7, fall=.9)
    f.speckle(ICE[5], .08)
    f.alpha(178)


def spill(f, side, cells, tones=ICING):
    for x, y in cells:
        getattr(f, side)[y, x] = C(f.pick(tones))


def rime(f, much=.5, depth=2):
    f.frost(ICE[3:], much, depth=depth)


def stale_man():
    """Cut out with a cutter and never fetched. It is as flat as it was on the tray, its arms stand out to the sides, and what has broken off it in a hundred winters is ice now."""
    r = Rig('stale_man', 128, seed=619, visible=(3, 3))
    root = r.bone('root')
    board = root.bone('board', (0, 0, 0))                                                    # all that stands up; the heap does not
    torso = board.bone('torso', (0, 10, 0))

    def chest(f):
        dough(f)
        for y, x in ((0, 1), (1, 1), (2, 1), (4, 1), (5, 1), (6, 1), (7, 1), (2, 8), (3, 8), (4, 8), (6, 8)):              # there was a line of icing all round once
            f.front[y, x] = C(f.pick(ICING))
        f.stamp('front', 4, 1, ['bb', 'Bb'], dict(b='#6f5a2c', B='#5a4722'))                                          # a gumdrop, dull with age
        f.stamp('front', 4, 5, ['pp', 'dp'], dict(p=PIT[1], d=PIT[2]))                                                # and where the second one was
        for x, y in ((9, 3), (8, 4), (7, 4), (6, 5), (6, 6), (7, 7)):                                                  # a crack, and what keeps it together
            f.front[y, x] = C(f.pick(ICE[1:4]))
        rime(f, .3)
    torso.cube((-5, 10, -2), (10, 9, 4), chest)
    torso.cube((-4, 9, -2), (8, 1, 4), dough)

    head = torso.bone('head', (0, 19, 0))

    def skull(f):
        dough(f)
        f.stamp('front', 0, 1, ['.PP...PP..', '.PP...PP..', '.pp...pp..'], dict(P=PIT[0], p=PIT[2]))                      # the raisins fell out long ago
        spill(f, 'front', ((3, 5), (4, 4), (5, 4), (9, 0), (9, 1), (9, 2), (9, 3), (0, 1), (0, 2), (0, 3)))
    head.cube((-5, 20, -2), (10, 6, 4), skull, inflate=.05)
    head.cube((-4, 19, -2), (8, 1, 4), dough, inflate=.03)
    head.cube((-1, 26, -2), (5, 1, 4), lambda f: (dough(f), rime(f, .9, 1)))
    head.cube((0, 27, -2), (3, 1, 4), lambda f: (dough(f), rime(f, .9, 1)))
    head.cube((-4, 26, -1.5), (3, 1, 3), clear)                                             # somebody has broken a piece off the top, or the wind has
    head.cube((-3, 27, -1), (3, 1, 2), clear)

    def stretch(f):
        dough(f)
        f.top[:] = [[f.pick(ICE[3:] if f.rng.random() < .6 else STALE[4:7]) for _ in range(f.w)] for _ in range(f.d)]
        for x in range(0 if f.w == 5 else 1, f.w):
            if x != 3:
                f.front[1, x] = C(f.pick(ICING[:3]))
    for side, sx in (('r', -1), ('l', 1)):
        arm = torso.bone(f'arm_{side}', (sx * 5, 16.5, 0))
        near, far = (5 if sx > 0 else -10), (10 if sx > 0 else -15)
        arm.cube((near, 14, -2), (5, 5, 4), stretch, share=f'arm_{side}', inflate=.04)
        arm.cube((far, 14, -2), (5, 5, 4), clear if sx < 0 else stretch, share=f'hand_{side}', inflate=.07)
        arm.cube((sx * 15.5 - .5, 15, -2), (1, 3, 4), clear if sx < 0 else dough, share=f'tip_{side}', inflate=.1)
        for k, (x, long) in enumerate(((7, 2), (9, 3), (12, 4), (14, 2)) if sx > 0 else ((6, 2), (8, 4), (11, 2), (13, 3))):          # what ran down has frozen as it hung
            arm.cube((sx * x - .5, 14 - long, (-1, .3, -.6, .5)[k] - .5), (1, long, 1), lambda f: f.material(ICE[2:], grain=.5, fall=-1.2).alpha(205), share=f'icicle_{long}', inflate=-.14)
        leg = board.bone(f'leg_{side}', (sx * 2.6, 10, 0), (0, 0, -sx * 7))
        leg.cube((sx * 2.8 - 2.5, 1, -2), (5, 9, 4), lambda f: (dough(f), spill(f, 'front', ((1, 6), (2, 6), (4, 6), (0, 7)))), share='leg_' + side, inflate=.05)
        leg.cube((sx * 2.8 - 3, .2, -2), (6, 2, 4), clear if sx > 0 else dough, share='foot_' + side)

    heap = root.bone('heap', (0, 0, 0))                                                      # what runs is this: the middle of it. The rest are things of their own (stale_crumb)
    for k, (x, z, w, h, d, turn) in enumerate(((-3.6, -2.4, 5, 3, 4, 18), (.4, -3, 4, 2, 5, -24), (-1.8, .6, 6, 4, 4, -9), (2, 1, 3, 3, 3, 33), (-2, -1, 4, 5, 3, 12))):
        bit = heap.bone(f'bit_{k}', (x + w / 2, 0, z + d / 2), (0, turn, 0))
        bit.cube((x, .1, z), (w, h, d), (lambda f: (dough(f), rime(f, .4, 1))) if k != 3 else clear)
    moves_of_the_stale_man(r)
    return r


def moves_of_the_stale_man(r):
    whole = ('torso', 'leg_r', 'leg_l')

    def act(name, long, loop='hold_on_last_frame', heap=False):
        a = r.anim(name, long, loop)
        for bone in whole:
            hold(a, bone, NONE if heap else WHOLE)
        hold(a, 'heap', WHOLE if heap else NONE)
        return a

    # stiff: it does not sway, it only creaks. Every few seconds the head slips a little and is put back
    a = act('misc.idle', 5.0, True)
    a.rot('head', (0, NONE), (2.6, NONE), (2.7, (0, 0, 9)), (4.0, (0, 0, 9)), (4.12, NONE), (5, NONE))
    a.wave('arm_r', (0, 0, 1.5), base=(0, 0, -9), cycles=1).wave('arm_l', (0, 0, -1.5), base=(0, 0, 9), cycles=1, phase=.1)

    # an arm like a board
    a = act('attack.slap', .5)
    a.rot('torso', (0, NONE), (.14, (0, 26, 0)), (.24, (4, -34, 0)), (.5, NONE))
    a.rot('arm_r', (0, (0, 0, -9)), (.14, (0, 22, 6)), (.24, (0, -72, -6)), (.32, (0, -76, -6)), (.5, (0, 0, -9)))
    a.rot('arm_l', (0, (0, 0, 9)), (.24, (0, 14, 14)), (.5, (0, 0, 9)))

    # it stands still. It cracks from top to bottom. And then there is only a heap
    a = act('attack.crumble', 1.4)
    shiver = [(t, ((1.4 if k % 2 else -1.4) * (.4 + t), 0, (1.8 if k % 3 else -1.8) * (.4 + t))) for k, t in enumerate(np.arange(.1, .94, .07))]
    a.rot('torso', (0, NONE), *shiver, (1.0, NONE), (1.25, (16, 0, 4)), (1.4, (24, 0, 6)))
    a.rot('head', (0, NONE), (.3, NONE), (.36, (0, 0, 13)), (.62, (0, 0, 13)), (.68, (0, 0, 24)), (.95, (0, 0, 24)), (1.15, (24, 0, 70)), (1.4, (30, 0, 90)))
    a.pos('head', (0, NONE), (.95, NONE), (1.12, (4, -1, -2)), (1.3, (7, -12, -3)), (1.4, (7, -13, -3)))
    a.rot('arm_r', (0, (0, 0, -9)), (.5, (0, 0, -9)), (.56, (0, 0, -30)), (.95, (0, 0, -32)), (1.2, (0, 0, -88)), (1.4, (0, 0, -90)))
    a.rot('arm_l', (0, (0, 0, 9)), (.74, (0, 0, 9)), (.8, (0, 0, 40)), (.95, (0, 0, 42)), (1.2, (0, 0, 88)), (1.4, (0, 0, 90)))
    a.pos('torso', (0, NONE), (.98, NONE), (1.15, (0, -2, 0)), (1.32, (0, -10, 0)), (1.4, (0, -11, 0)))
    a.rot('leg_r', (0, NONE), (.95, NONE), (1.25, (0, 0, 55)), (1.4, (0, 0, 60))).rot('leg_l', (0, NONE), (.95, NONE), (1.25, (0, 0, -55)), (1.4, (0, 0, -60)))
    a.pos('leg_r', (0, NONE), (1.0, NONE), (1.3, (0, -4.5, 0)), (1.4, (0, -5, 0))).pos('leg_l', (0, NONE), (1.0, NONE), (1.3, (0, -4.5, 0)), (1.4, (0, -5, 0)))
    for bone in whole:
        a.scale(bone, (0, WHOLE), (1.12, WHOLE), (1.34, (.3, .3, .4)), (1.38, NONE), (1.4, NONE))
    a.scale('heap', (0, NONE), (1.06, NONE), (1.28, (1.2, .75, 1.2)), (1.4, WHOLE))

    # the heap runs: every piece of it hops by itself
    a = act('misc.run', .4, True, heap=True)
    for k in range(5):
        a.wave(f'bit_{k}', (0, 1.7, 0), base=(0, 1.7, 0), phase=k * .23, channel='position', steps=8)
        a.wave(f'bit_{k}', (24, 0, 18), phase=k * .23 + .2, steps=8)

    # it lies there and waits for the rest, and does not lie quite still
    a = act('misc.gather', .8, True, heap=True)
    lying = (-90, 0, 0), (0, 2.1, -6)                                                       # so that nothing has to come down from above when it is seen again
    a.rot('board', (0, lying[0]), (.8, lying[0])).pos('board', (0, lying[1]), (.8, lying[1]))
    for k in range(5):
        a.wave(f'bit_{k}', (0, .35, 0), base=(0, .35, 0), phase=k * .23, channel='position', steps=8)
        a.wave(f'bit_{k}', (5, 0, 4), phase=k * .23 + .2, steps=8)

    # the heap comes apart into a man who lies on his back. He gets up without bending anything, puts his head right, and then the arms go wide open
    a = act('attack.rise', 1.6)
    a.scale('heap', (0, WHOLE), (.14, (1.08, .85, 1.08)), (.42, (1.15, .3, 1.15)), (.5, NONE), (1.6, NONE))
    board = lambda t: -90 * (1 - min(1, max(0, (t - .56) / .44)) ** 2 * (3 - 2 * min(1, max(0, (t - .56) / .44))))          # degrees
    times = [round(.55 + .05 * k, 2) for k in range(10)]
    a.rot('board', (0, lying[0]), *[(t, (board(t), 0, 0)) for t in times], (1.07, (5, 0, 0)), (1.16, (-1.5, 0, 0)), (1.24, NONE), (1.6, NONE))
    a.pos('board', (0, lying[1]), *[(t, (0, 2.1 * float(np.sin(np.radians(-board(t)))), board(t) / 15)) for t in times], (1.6, NONE))
    for bone in whole:
        a.scale(bone, (0, (.45, .45, .8)), (.3, WHOLE), (1.6, WHOLE))
    a.pos('torso', (0, (0, -8, 0)), (.1, (0, -8, 0)), (.34, (0, .8, 0)), (.44, NONE), (1.6, NONE)).rot('torso', (0, NONE), (1.22, NONE), (1.5, (-11, 0, 0)), (1.6, (-11, 0, 0)))
    a.pos('head', (0, (0, -9, 0)), (.18, (0, -9, 0)), (.42, (0, 1, 0)), (.5, NONE), (1.6, NONE))
    a.rot('head', (0, (0, 0, 40)), (.18, (0, 0, 40)), (.42, (0, 0, 26)), (1.1, (0, 0, 26)), (1.17, (0, 0, -4)), (1.24, NONE), (1.6, (6, 0, 0)))
    for side, sx, t in (('r', 1, .14), ('l', -1, .2)):
        a.pos(f'arm_{side}', (0, (sx * 9, 0, 0)), (t, (sx * 9, 0, 0)), (t + .24, (-sx * .8, 0, 0)), (t + .32, NONE), (1.6, NONE))
        a.rot(f'arm_{side}', (0, (0, 0, -sx * 34)), (t, (0, 0, -sx * 34)), (t + .28, (0, 0, -sx * 9)), (1.24, (0, 0, -sx * 9)), (1.48, (0, sx * 35, sx * 11)), (1.6, (0, sx * 32, sx * 10)))
        a.pos(f'leg_{side}', (0, (sx * 1.6, 3, 0)), (.08, (sx * 1.6, 3, 0)), (.32, NONE), (1.6, NONE))

    # it has waited so long for somebody. It draws back a little, comes, and does not let go at once
    a = act('attack.embrace', 1.2)
    a.rot('torso', (0, (-11, 0, 0)), (.12, (-18, 0, 0)), (.4, (16, 0, 0)), (.58, (12, 0, 0)), (.75, (15, 0, 0)), (.92, (-5, 0, 0)), (1.2, NONE))
    a.rot('head', (0, (6, 0, 0)), (.12, (-4, 0, 0)), (.4, (10, 0, 6)), (.58, (12, 0, 16)), (.75, (12, 0, 16)), (.95, (-4, 0, 0)), (1.2, NONE))
    for side, sx in (('r', 1), ('l', -1)):
        a.rot(f'arm_{side}', (0, (0, sx * 32, sx * 10)), (.13, (0, sx * 46, sx * 12)), (.4, (0, -sx * 80, sx * 2)), (.58, (0, -sx * 87, sx * 2)), (.75, (0, -sx * 80, sx * 2)), (.92, (0, sx * 14, sx * 4)),
              (1.2, (0, 0, -sx * 9)))


def stale_crumb():
    """A piece of it, on its way. Only one of the three is ever seen: what was the head, an arm or a leg."""
    r = Rig('stale_crumb', 64, seed=631, visible=(1, 1))
    root = r.bone('root')
    hop = root.bone('hop', (0, 0, 0))

    def lump(kind, *boxes):
        whole = hop.bone(kind, (0, 2, 0))
        for k, (x, y, z, w, h, d, how) in enumerate(boxes):
            whole.cube((x, y, z), (w, h, d), how, inflate=.01 * k)

    def eyes(f):
        dough(f)
        f.stamp('front', 0, 1, ['PP..PP', 'pp..pp'], dict(P=PIT[0], p=PIT[2]))
        rime(f, .4, 1)
    lump('head', (-3, 0, -2, 6, 5, 4, eyes), (-2, 5, -1.5, 3, 1, 3, clear))
    lump('arm', (-1.5, 0, -4, 3, 3, 4, dough), (-1.5, .4, 0, 3, 3, 4, clear))
    lump('leg', (-2, 0, -3, 4, 3, 5, dough), (-1.5, 2.4, -1, 3, 2, 3, lambda f: (dough(f), rime(f, .7, 1))))
    for kind, sway in (('head', (0, 0, 24)), ('arm', (22, 0, 0)), ('leg', (-18, 0, 8))):
        a = r.anim('misc.' + kind, .4, True)
        a.wave('hop', (0, 1.4, 0), base=(0, 1.4, 0), channel='position', steps=8).wave(kind, sway, phase=.2, steps=8)
        for other in ('head', 'arm', 'leg'):
            hold(a, other, WHOLE if other == kind else NONE)
    return r


THINGS = {'stale_crumb': stale_crumb}


# ------------------------------------------------------------------------------------------------------------ items
def waffle_picture():
    """The same three pockets by three, with what is left of the butter."""
    f = riglib.Faces(13, 13, 1, np.random.default_rng(97))
    f.material(BAKED[4:7], grain=.8, fall=.9)
    a = f.front
    for y in range(13):
        for x in range(13):
            gx, gy = x % 4, y % 4
            if gx and gy:
                a[y, x] = C(f.pick(BAKED[1:3] if gy == 1 or gx == 1 else BAKED[3:5]))
            elif y == 12 or x == 12:
                a[y, x] = C(f.pick(BAKED[2:4]))
    for y, x in ((0, 0), (0, 12), (12, 0), (12, 12)):
        a[y, x] = 0
    for y, line in enumerate(('.BBB.', 'BbbbB', 'bbbbo', '.ooo.')):
        for x, ch in enumerate(line):
            if ch != '.':
                a[4 + y, 5 + x] = C({'B': BUTTER[4], 'b': BUTTER[3], 'o': BUTTER[1]}[ch])
    a[8, 7] = a[9, 7] = a[8, 9] = C(BUTTER[2])
    img = np.zeros((16, 16, 4), np.uint8)
    img[2:15, 1:14] = a
    return Image.fromarray(img)


def crumbs_picture():
    rng, img = np.random.default_rng(61), np.zeros((16, 16, 4), np.uint8)
    for x, y, rows in ((2, 7, ['.##..', '####.', '#####', '.###.']), (8, 4, ['.###', '####', '####', '.##.']), (7, 10, ['..##.', '#####', '#####', '.###.']), (3, 3, ['.#', '##']), (13, 9, ['#.', '##']), (4, 13, ['##'])):
        for j, line in enumerate(rows):
            for i, ch in enumerate(line):
                if ch == '#':
                    light = 5.4 - 1.5 * j - .35 * i + rng.normal(0, .7)
                    img[y + j, x + i] = C(STALE[int(np.clip(round(light), 0, 7))])
    for x, y in ((3, 7), (4, 7), (9, 4), (10, 4), (9, 10)):                                 # there is still rime on it
        img[y, x] = C(ICE[3 + (x + y) % 2])
    return Image.fromarray(img)


def note(item, key, chance):
    """Something quite ordinary with a name on it, and a line that tells where it comes from. Rare."""
    pool = drop(item, 1, 1, chance=chance)
    pool['entries'][0]['modifier'] = [{'type': 'minecraft:set_name', 'target': 'item_name', 'name': {'translate': key}},
                                      {'type': 'minecraft:set_lore', 'mode': 'append', 'lore': [{'translate': key + '.lore', 'color': 'gray', 'italic': True}]}]
    return pool


BLANK = '................'
CREATURES = {
    'waffle_golem': dict(
        name='Waffle Golem', rig=waffle_golem,
        voice={'ambient': ('Waffle Golem crackles', loan('block.packed_mud.step', .7, 1.5), loan('entity.strider.ambient', .25, 1.7)), 'hurt': ('Waffle Golem crumbles', loan('block.packed_mud.break', .9, 1.4)),
               'death': ('Waffle Golem falls to pieces', loan('block.packed_mud.break', 1, 1.0))},
        sounds={'sniff': ('Waffle Golem sniffs', loan('entity.fox.sniff', .8, .8)), 'creak': ('Something crisp bends', loan('item.crossbow.loading_middle', .5, 1.4)),
                'snap': ('Something crisp breaks', loan('entity.turtle.egg_crack', 1, .8)), 'dip': ('Something is dipped', loan('entity.generic.splash', .3, 1.6)),
                'plop': ('Something falls into the cocoa', loan('entity.generic.splash', .6, 1.1), loan('entity.axolotl.splash', .7, .8)), 'sigh': ('Waffle Golem sighs', loan('entity.panda.pre_sneeze', .8, .7)),
                'munch': ('Waffle Golem eats', loan('entity.generic.eat', .8, 1.1)), 'hum': ('Waffle Golem is content', loan('entity.strider.happy', .7, 1.5)),
                'grow': ('Something rises', loan('entity.slime.jump_small', .5, 1.5))},
        loot=[drop('waffle', 1, 2), drop('minecraft:sugar', 0, 1)],
        egg=('#cf8d40', [('#e2ab59', 5), ('#b06d2f', 4)], ([
            BLANK, '......bbbb......', '.....bBBBBb.....', '.......b........', '....r..b..r.....', '....r.....r.....', '..rrrrrrrrrrrr..', '....rk....rk....', '....rk....rk....', '....r.....r.....', '..rrrrrrrrrrrr..',
            '....r.mmm.r.....', '....r.mmm.r.....', BLANK, BLANK, BLANK], dict(b='#efc565', B='#f9e08f', r='#ecc27a', k='#24150f', m='#54301f')))),
    'stale_man': dict(
        name='Stale Man', rig=stale_man,
        voice={'ambient': ('Stale Man creaks', loan('block.packed_mud.step', .9, .5), loan('entity.parched.ambient', .4, .6)), 'hurt': ('Stale Man cracks', loan('block.packed_mud.break', 1, .7)),
               'death': ('Stale Man turns to dust', loan('block.suspicious_gravel.break', 1, .6), loan('block.packed_mud.break', 1, .5))},
        sounds={'crack': ('Something dry cracks', loan('entity.turtle.egg_crack', 1, .5), loan('block.packed_mud.break', .9, .6)), 'collapse': ('Stale Man falls apart', loan('block.suspicious_gravel.break', 1.2, .7)),
                'patter': ('Crumbs run', loan('block.suspicious_gravel.step', .9, 1.5)), 'crunch': ('A crumb is stamped on', loan('block.packed_mud.break', 1, 1.3)),
                'click': ('Pieces join', loan('block.packed_mud.place', 1, .8)),
                'open': ('Stale Man opens its arms', loan('block.barrel.open', .8, .6)), 'embrace': ('Stale Man embraces', loan('entity.evoker_fangs.attack', .7, .6))},
        loot=[drop('stale_crumbs', 0, 2), note('minecraft:paper', 'item.frostbound.place_card', .05)],
        egg=('#6b4d3c', [('#785846', 6), ('#8f6d57', 4)], ([
            BLANK, '......iiii......', '....iiI..ii.....', BLANK, '................', '....kk....kk....', '....kk....kk....', '....dd....dd....', BLANK, '.....w..ww......',
            '...w......w.....', BLANK, '.......a........', '.....i..........',
            '................', BLANK], dict(i='#c6d9d9', I='#e4eeec', k='#130d0b', d='#2c1e19', w='#bdb5a8', a='#6f5a2c'))),
        spawns=(120, 1, 2), fear=8),
}
ITEMS = {
    'waffle': dict(name='Waffle', picture=waffle_picture),
    'stale_crumbs': dict(name='Stale Crumbs', picture=crumbs_picture),
}
WORDS = {'entity.frostbound.stale_crumb': 'Stale Crumb', 'item.frostbound.place_card': 'Place Card', 'item.frostbound.place_card.lore': 'For whoever comes late'}
SEEN = dict(id='a_moment_too_long', title='A Moment Too Long', text='Be there when a Waffle Golem dips itself into the cocoa', icon='waffle')
TESTS = {'wild_gingerbread_golem': 900, 'wild_gingerbread_golem_no_way': 200, 'wild_gingerbread_golem_shears': 300,
         'wild_gingerbread_stale': 500, 'wild_gingerbread_stale_other_side': 500, 'wild_gingerbread_stale_both_sides': 500, 'wild_gingerbread_stale_stamped': 500, 'wild_gingerbread_stale_steps_aside': 500,
         'wild_gingerbread_stale_dies': 300,
         'wild_gingerbread_golem_bank': 900, 'wild_gingerbread_golem_mend': 300, 'wild_gingerbread_stale_ledge': 200, 'wild_gingerbread_stale_falls': 500}


def make():
    for rig in THINGS.values():
        rig().bake().export(ASSETS)
    recipe = 'gingerbread_bricks_from_stale_crumbs'                                         # it is as hard as brick by now, so
    write(f'{DATA}/frostbound/recipe/{recipe}.json', {'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['##', '##'], 'key': {'#': FB + 'stale_crumbs'},
          'result': {'id': FB + 'gingerbread_bricks', 'count': 2}})
    write(f'{DATA}/frostbound/advancement/recipes/building_blocks/{recipe}.json', {
        'parent': 'minecraft:recipes/root',
        'criteria': {'has_the_recipe': {'trigger': 'minecraft:recipe_unlocked', 'conditions': {'recipes': FB + recipe}},
                     'has_stale_crumbs': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': FB + 'stale_crumbs'}]}}},
        'requirements': [['has_the_recipe', 'has_stale_crumbs']], 'rewards': {'recipes': [FB + recipe]}})
