"""Who comes with the Legion when it marches on a village: the Rimehorn, which goes first, and the Lobber, which stays behind and throws."""
from legion import FROSTSKIN, ICE, RIME
from riglib import C, Rig, _smooth, ramp

HIDE = ramp('#38474f', '#5c6f79', '#8b9ea6', n=6)
HORN = ramp('#6f9fb4', '#a7cbd6', '#dceef1', n=5)
MANE = ramp('#64777f', '#9db0b6', '#d3dee0', n=5)
SNOW = ramp('#a9bbc2', '#c9d6da', '#e6edee', n=4)
EYES = {'W': '#f2ffff', 'c': '#5fe6ff'}


def patches(f, pal, amount, cell=4, faces=None):
    """Ice that has grown into the hide: a few large patches with soft edges, never single dots."""
    for name in faces or f.NAMES:
        a = getattr(f, name)
        h, w = a.shape[:2]
        if h < 3 or w < 3:
            continue
        n = _smooth(f.rng, h, w, cell) + .25 * f.rng.normal(0, 1, (h, w))
        for y in range(h):
            for x in range(w):
                over = n[y, x] - (1.5 - amount * 2.2)
                if over > 0 and a[y, x, 3]:
                    a[y, x] = C(pal[min(len(pal) - 1, int(over * 2.4) + (0 if name == 'bottom' else 1))])
    return f


def shard(bone, x, y, z, w, h, back, side, pal=ICE):
    """A crystal in two pieces, thinner at the top."""
    rot, pivot = (-back, 0, side), (x + w / 2, y, z + w / 2)
    low = max(2, round(h * .6))
    bone.cube((x, y - 1, z), (w, low + 1, w), lambda f: f.material(pal, grain=.45, fall=1.0), rot=rot, pivot=pivot)
    if w > 1:
        bone.cube((x + .5, y + low, z + .5), (w - 1, h - low, w - 1), lambda f: f.material(pal[1:], grain=.4, fall=1.2), rot=rot, pivot=pivot)


# -------------------------------------------------------------------------------------------------------- rimehorn
def rimehorn():
    r = Rig('rimehorn', 128, seed=211, visible=(5, 4))
    root = r.bone('root')
    body = root.bone('body', (0, 26, 6))

    def hide(f):
        f.material(HIDE, grain=.6, fall=.9, streak=.15)
        patches(f, ICE, .36, cell=5)
        f.frost(SNOW, .5, depth=2)
    body.cube((-11, 18, -12), (22, 19, 17), hide)
    body.cube((-8, 18, 4), (16, 15, 17), hide)
    body.cube((-9, 36, -10), (18, 4, 13), lambda f: f.material(MANE, grain=.6, fall=.8, streak=.4).frost(SNOW, .9, depth=2))

    def mane(f):
        f.material(MANE, grain=.6, fall=1.3, streak=.55)
        f.top[:] = 0
        f.bottom[:] = 0
        f.tatter(6, edge=ICE[2:4])
    body.cube((-11, 10, -12), (22, 14, 17), mane, inflate=.6)
    body.cube((-8, 12, 4), (16, 10, 17), mane, inflate=.5)
    # The ridge: it leans backward and is highest over the shoulders
    for at in ((-7, 39, -7, 4, 10, 26, -18), (2.5, 39, -8, 4, 13, 20, 10), (-2.5, 39, -5, 3, 9, 30, -5), (6, 38, -2, 3, 8, 36, 24), (-6.5, 38, 0, 3, 7, 44, -12), (-1, 39, 0, 4, 9, 42, 3),
               (-2, 32, 7, 4, 7, 48, 5), (2.5, 32, 11, 3, 6, 50, 12), (-4.5, 32, 13, 3, 5, 54, -10), (-.5, 32, 17, 2, 4, 58, 4)):
        shard(body, *at)
    tail = body.bone('tail', (0, 31, 21.5), (14, 0, 0))
    tail.cube((-1.5, 19, 21), (3, 12, 2), lambda f: f.material(MANE, grain=.8, fall=1, streak=.7).tatter(3, edge=ICE[2:4]))

    neck = body.bone('neck', (0, 30, -10))
    neck.cube((-6, 20, -17), (12, 14, 8), lambda f: f.material(MANE, grain=.6, fall=1, streak=.5))
    head = neck.bone('head', (0, 29, -14))

    def skull(f):
        f.material(HIDE, grain=.5, fall=.7, streak=.1)
        patches(f, ICE, .24, faces=('right', 'left', 'top'), cell=5)
        dark = {'k': HIDE[0], 'd': '#26343b', **EYES}
        f.stamp('front', 0, 3, ['dddddddddddddd', 'dddddddddddddd', 'dkkkkd..dkkkkd', 'dcWkkd..dkkWcd', '.dddd....dddd.'], dark, glow='cW')
        f.stamp('right', 11, 5, ['dd', 'dk', 'dd'], dark).stamp('left', 0, 5, ['dd', 'kd', 'dd'], dark)
    head.cube((-7, 21, -28), (14, 14, 13), skull)
    head.cube((-7, 31, -29), (14, 4, 4), lambda f: f.material(MANE, grain=.5, fall=1, streak=.3).frost(SNOW, .7, depth=2), inflate=.4)     # the brow hangs over the eyes

    def muzzle(f):
        f.material(ramp('#26323a', '#3c4b54', '#57676f', n=5), grain=.6, fall=.7)
        f.stamp('front', 0, 1, ['........', '.nn..nn.', '.nn..nn.'], {'n': '#141c21'})
        f.frost(SNOW[:2], .3, depth=1)
    head.cube((-4, 21, -34), (8, 8, 6), muzzle)
    jaw = head.bone('jaw', (0, 22, -16))

    def chin(f):
        f.material(HIDE[:4], grain=.6, fall=.6)
        f.bottom[:] = C(HIDE[0])
    jaw.cube((-5, 18, -31), (10, 3, 14), chin)
    jaw.cube((-4.5, 11, -30), (9, 8, 6), lambda f: mane(f), inflate=.1)                                             # the beard
    for sx in (-1, 1):                                                                                             # two teeth that stand up past the lip
        jaw.cube((3.2 if sx > 0 else -5.2, 20.4, -31.4), (2, 4, 2), lambda f: f.material(RIME, grain=.3, fall=.6), mirror=sx > 0, share='tooth')

    def horn(f):
        f.material(HORN, grain=.35, fall=.7)
        for name in ('right', 'left', 'top', 'bottom', 'front', 'back'):                                            # rings of growth, across the horn
            a = getattr(f, name)
            along = 1 if f.d >= max(f.w, f.h) and name in ('right', 'left') else 0
            for i in range(1, a.shape[along], 3):
                line = a[:, i] if along else a[i, :]
                line[..., :3] = (line[..., :3] * .84).astype('uint8')
    for s, sx in (('r', -1), ('l', 1)):
        m = sx > 0
        h = head.bone('horn_' + s, (sx * 7, 32, -21))
        for key, (x, y, z), size in (('a', (6, 30, -25), (6, 6, 6)), ('b', (10, 29.5, -23), (6, 7, 13)), ('c', (10.8, 19, -15), (5, 11, 6)), ('d', (11.5, 17, -24), (4, 5, 10)),
                                     ('e', (12, 18.5, -29), (3, 3, 5))):
            h.cube((x if m else -x - size[0], y, z), size, horn, mirror=m, share='horn_' + key)

    def leg(f):
        f.material(HIDE, grain=.6, fall=.8, streak=.15)
        f.bottom[:] = C(HIDE[0])

    def shag(f):
        mane(f)

    def foot(f):
        f.material(ICE[:4], grain=.6, fall=.6)
        f.frost(SNOW, .5, depth=1)
        f.bottom[:] = C(ICE[0])
    for s, x, z in (('fr', -7.5, -6), ('fl', 7.5, -6), ('hr', -5.5, 16), ('hl', 5.5, 16)):
        m, front = x > 0, s[0] == 'f'
        b = root.bone('leg_' + s, (x, 20, z))
        b.cube((x - 4, 0, z - 4), (8, 20, 8), leg, mirror=m, share='leg')
        b.cube((x - 4, 0, z - 4), (8, 7, 8), foot, mirror=m, share='foot', inflate=.6)
        b.cube((x - 4, 7, z - 4), (8, 13, 8), shag, mirror=m, share='shag', inflate=.55 if front else .5)

    a = r.anim('misc.idle', 4.0, True)
    a.wave('body', (.5, 0, 0)).wave('neck', (1.6, 0, 0), base=(6, 0, 0), phase=.12).wave('jaw', (1.5, 0, 0), base=(2, 0, 0), phase=.3).wave('tail', (3, 0, 5), cycles=2)
    a = r.anim('move.charge', .5, True)                                                                            # head down, all of it behind the horns
    a.wave('neck', (3, 0, 0), base=(34, 0, 0)).wave('head', (2, 0, 0), base=(-4, 0, 0), phase=.2).wave('body', (3.5, 0, 0), base=(4, 0, 0), phase=.4).rot('tail', (0, (50, 0, 0)), (.5, (50, 0, 0)))
    a = r.anim('misc.stunned', 1.6, True)                                                                          # it does not know where it is
    a.wave('neck', (2, 9, 0), base=(26, 0, 0)).wave('head', (0, 5, 7), base=(8, 0, 0), phase=.2).wave('jaw', (4, 0, 0), base=(14, 0, 0)).wave('body', (0, 0, 2.2))
    a = r.anim('attack.butt', .7)
    a.rot('neck', (0, (6, 0, 0)), (.2, (30, 0, 0)), (.34, (-30, 0, 0)), (.7, (6, 0, 0))).pos('neck', (0, (0, 0, 0)), (.2, (0, 0, 3)), (.34, (0, 1, -5)), (.7, (0, 0, 0)))
    a.rot('jaw', (0, (2, 0, 0)), (.3, (22, 0, 0)), (.7, (2, 0, 0)))
    a = r.anim('attack.paw', 1.2)                                                                                  # what everybody should get out of the way of
    a.rot('neck', (0, (6, 0, 0)), (.25, (36, 0, 0)), (1.2, (36, 0, 0)))
    a.rot('leg_fr', (0, (0, 0, 0)), (.2, (-26, 0, 0)), (.4, (30, 0, 0)), (.6, (-26, 0, 0)), (.8, (30, 0, 0)), (1.0, (0, 0, 0)), (1.2, (0, 0, 0)))
    a.rot('body', (0, (0, 0, 0)), (.25, (4, 0, 0)), (1.2, (4, 0, 0)))
    a = r.anim('attack.roar', 1.3)
    a.rot('neck', (0, (6, 0, 0)), (.3, (-26, 0, 0)), (.5, (-22, 6, 0)), (.7, (-24, -6, 0)), (.95, (-22, 4, 0)), (1.3, (6, 0, 0)))
    a.rot('jaw', (0, (2, 0, 0)), (.3, (44, 0, 0)), (.95, (40, 0, 0)), (1.3, (2, 0, 0)))
    return r


# --------------------------------------------------------------------------------------------------------- lobber
def lobber():
    r = Rig('lobber', 128, seed=223, visible=(4, 3))
    rags = ramp('#3a3430', '#5a5049', '#7d7067', n=5)
    root = r.bone('root')
    hips = root.bone('body', (0, 11, 0), (12, 0, 0))

    def trunk(f):
        f.material(FROSTSKIN, grain=.8, fall=.8)
        f.rows(8, 13, rags, jitter=2)
        patches(f, ICE, .25)
    hips.cube((-5, 10, -3), (10, 13, 6), trunk)
    hips.cube((-5, 7, -3), (10, 5, 6), lambda f: (f.material(rags, grain=.8, fall=.8, streak=.5), f.tatter(3), f.top.fill(0), f.bottom.fill(0)), inflate=.4)
    # What the arm is made of goes all the way across its back
    hips.cube((-9, 17, -2), (12, 8, 7), lambda f: f.material(ICE, grain=.55, fall=1).frost(SNOW, .7, depth=2))
    for at in ((-7, 25, 0, 4, 9, 24, -14), (-2.5, 25, 1, 3, 6, 34, 8), (-10.5, 24, 0, 3, 7, 16, -40)):
        shard(hips, *at)

    head = hips.bone('head', (2, 22, -2))

    def face(f):
        f.material(FROSTSKIN, grain=.7, fall=.6)
        patches(f, ICE, .3, faces=('right', 'top', 'back'))
        f.stamp('front', 0, 2, ['kkkddkkk', 'dkcddcWd', '.dddddd.', '........', '..kkkk..', '.kddddk.'], {'k': '#1b2f2f', 'd': '#22393a', **EYES}, glow='cW')
    head.cube((-2, 21, -9), (8, 8, 8), face)

    def cap(f):
        f.material(rags, grain=.8, fall=.8, streak=.3)
        f.bottom[:] = 0
        f.tatter(2, edge=ICE[3:])
    head.cube((-2, 26, -9), (8, 3, 8), cap, inflate=.45)

    arm = hips.bone('arm_r', (-8, 21, 1))
    arm.cube((-12, 12, -3), (7, 11, 7), lambda f: f.material(ICE, grain=.55, fall=.8))
    fore = arm.bone('fore_r', (-9, 13, 0))

    def glacier(f):
        f.material(ICE, grain=.6, fall=1)
        f.frost(SNOW, .5, depth=2)
        f.bottom[:] = C(ICE[1])
    fore.cube((-14, 1, -5), (10, 13, 10), glacier)
    for x in (-13.8, -10.5, -7.2):                                                                                  # three fingers, as thick as posts: a scoop
        fore.cube((x, .4, -13), (3, 3, 9), lambda f: f.material(ICE, grain=.45, fall=.8), share='finger')
        fore.cube((x, 2.6, -14.4), (3, 4, 2), lambda f: f.material(ICE[1:], grain=.45, fall=.8), share='tip')
    lump = fore.bone('lump', (-9, 3.4, -8.5))
    lump.cube((-12.5, 3.4, -12.3), (7, 7, 7), lambda f: f.material(ramp('#8dbdd2', '#b4d9e6', '#dcf0f5', n=5), grain=.6, fall=.6).frost(SNOW[2:], .5, depth=1))

    def thin(f):
        f.material(FROSTSKIN, grain=.8, fall=.7)
        f.rows(8, 11, ICE[1:4])
    hips.bone('arm_l', (6, 21, 0)).cube((5, 11, -1.5), (3, 11, 3), thin)

    def shank(f):
        f.material(rags, grain=.8, fall=.9, streak=.3)
        f.rows(7, 11, ICE[1:4], jitter=0)
        f.bottom[:] = C(ICE[1])
    for s, sx in (('r', -1), ('l', 1)):
        root.bone('leg_' + s, (sx * 2.6, 11, 0)).cube((sx * 2.6 - 2, 0, -2), (4, 11, 4), shank, mirror=sx > 0, share='leg')

    a = r.anim('misc.idle', 3.4, True)
    a.wave('body', (1.4, 0, 0)).wave('head', (1.5, 0, 2), base=(-10, 0, 4), phase=.2).wave('arm_r', (1.6, 0, 0), base=(-8, 0, 2)).wave('fore_r', (1, 0, 0), base=(-6, 0, 0), phase=.1)
    a.wave('arm_l', (3, 0, 2), base=(4, 0, -6), phase=.4)
    a = r.anim('attack.lob', 1.5)
    a.rot('body', (0, (0, 0, 0)), (.55, (-26, -34, 0)), (.75, (-28, -36, 0)), (.92, (34, 26, 0)), (1.1, (34, 22, 0)), (1.5, (0, 0, 0)))
    a.rot('arm_r', (0, (-8, 0, 2)), (.55, (-168, 0, 10)), (.75, (-176, 0, 12)), (.92, (-62, 0, 0)), (1.1, (-46, 0, 0)), (1.5, (-8, 0, 2)))
    a.rot('fore_r', (0, (-6, 0, 0)), (.55, (-46, 0, 0)), (.75, (-52, 0, 0)), (.92, (-4, 0, 0)), (1.5, (-6, 0, 0)))
    a.rot('head', (0, (-10, 0, 4)), (.55, (10, 30, 0)), (.92, (-20, -18, 0)), (1.5, (-10, 0, 4)))
    a.scale('lump', (0, (1, 1, 1)), (.9, (1, 1, 1)), (.92, (0, 0, 0)), (1.5, (0, 0, 0)))
    a = r.anim('misc.regrow', 1.2)
    a.scale('lump', (0, (0, 0, 0)), (.3, (.25, .25, .25)), (1.2, (1, 1, 1)))
    a = r.anim('attack.club', .8)                                                                                  # too close: the whole arm, sideways
    a.rot('body', (0, (0, 0, 0)), (.3, (0, -40, 0)), (.46, (14, 44, 0)), (.8, (0, 0, 0)))
    a.rot('arm_r', (0, (-8, 0, 2)), (.3, (-30, 0, 60)), (.46, (-78, 0, 10)), (.8, (-8, 0, 2)))
    return r


ALL = (rimehorn, lobber)
