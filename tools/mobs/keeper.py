"""The keeper of the seal in the cathedral: the Fallen Arch-Deacon, what the seal makes of him, and the statues that weep."""
from citadel import CLOTH, DIM, FROST, GLOW, PLATE, SHARD, SPIKE
from riglib import C, Rig, mix, ramp

ROBE = ramp('#0f1319', '#1a2129', '#28323c', '#3a4650', n=6)          # black wool with the winter in it
LINEN = ramp('#4a545d', '#6a7680', '#8b979f', '#a6b0b5', n=6)         # the alb underneath, never washed again
GOLD = ramp('#3a3222', '#5f5135', '#85734a', '#a8965f', n=5)          # thread that lost its shine
BRONZE = ramp('#2c2822', '#4e4437', '#706048', '#8e7d5a', n=6)
SKIN = ramp('#545e66', '#717d86', '#8d99a1', '#a5b0b6', n=6)
IRON = ramp('#22282f', '#3b444d', '#59646d', n=4)

STAR = ['...s...', '...s...', '..sgs..', 'ssgggss', '..sgs..', '...s...', '...s...']


def wool(f, fall=1.1):
    f.material(ROBE, grain=.75, fall=fall, streak=.7)


def old_ice(f):
    f.material(PLATE, grain=.75, fall=.9)
    for a in f.sides():
        if a.size and a.shape[0] > 2:
            a[0, :] = [f.pick(PLATE[4:]) for _ in range(a.shape[1])]


def shard(f):
    f.material(SHARD, grain=.55, fall=1.9)


def point(f):
    f.material(SHARD[3:], grain=.4, fall=.8)


def spike(bone, x, z, y, tall, wide, rot, share=None, mirror=False, fat=0.0):
    """A tapering icicle that stands on (x, y, z); a negative height lets it hang."""
    up = tall > 0
    tall = abs(tall)
    a, b = max(1, round(tall * .5)), max(1, round(tall * .3))
    pivot, w = (x, y, z), wide
    for i, (start, size) in enumerate(((0, a), (a, b), (a + b, max(1, tall - a - b)))):
        if i == 2 and wide == 1:
            break
        low = y + start - (.6 if i == 0 else 0) if up else y - start - size
        bone.cube((x - w / 2, low, z - w / 2), (w, size + (1 if i == 0 and up else 0), w), shard if w > 1 else point, rot=rot, pivot=pivot,
                  share=share and f'{share}{i}', mirror=mirror, inflate=fat - .08 * i)
        w = max(1, w - 1)


def orphrey(f, face='front', width=3, gap=9, start=2):
    """A band of dull gold down the middle of a robe, with a star every few pixels."""
    a = getattr(f, face)
    h, w = a.shape[:2]
    x0 = (w - width) // 2
    for y in range(h):
        for x in range(x0, x0 + width):
            if a[y, x, 3]:
                a[y, x] = f.pick(GOLD[1:3] if x in (x0, x0 + width - 1) else ROBE[1:3])
    for y in range(start, h - 3, gap):
        f.stamp(face, x0 - 1, y, ['..g..', '.ggg.', '..g..'] if width == 3 else ['.g.', 'ggg', '.g.'], {'g': GOLD[3]})


def chain(f):
    """Iron links on a flat strip: seen edge on, then from the front, like the vanilla chain."""
    f.flat('#00000000')
    for face in ('front', 'back'):
        a = getattr(f, face)
        for y in range(a.shape[0]):
            k = y % 5
            if k < 2:
                a[y, a.shape[1] // 2] = f.pick(IRON)
            else:
                a[y, 0] = f.pick(IRON[1:])
                a[y, -1] = f.pick(IRON[:3])
                if k in (2, 4):
                    a[y, a.shape[1] // 2] = f.pick(IRON)


# ---------------------------------------------------------------------------------------------- the Fallen Arch-Deacon
def fallen_arch_deacon():
    """An illager half as tall again as any other, 3.5 blocks up to the points of his mitre."""
    r = Rig('fallen_arch_deacon', 128, seed=131, visible=(6, 6))
    root = r.bone('root')
    hips = root.bone('hips', (0, 21, 0))

    # ---- boots, alb and robe ----
    for s, sx in (('r', -1), ('l', 1)):
        leg = root.bone('leg_' + s, (sx * 3.6, 20, 0))
        leg.cube((sx * 3.6 - 2.5, 0, -3), (5, 18, 6), lambda f: f.material(ROBE[:4], grain=.7, fall=.8), mirror=sx > 0, share='boot')
        leg.cube((sx * 3.6 - 2.5, 0, -4.8), (5, 3, 2), lambda f: f.material(FROST[1:], grain=.6), mirror=sx > 0, share='toe', inflate=.12)

    def alb(f):
        f.material(LINEN, grain=.8, fall=1.4, streak=.8).tatter(3, edge=SHARD[2:])
        f.bottom[:] = 0
    hips.cube((-6.5, 2, -4.5), (13, 18, 9), alb)

    def skirt(f):
        wool(f)
        f.rows(f.h - 5, f.h - 4, GOLD[1:3])
        f.rows(f.h - 3, f.h - 2, GOLD[:2])
        f.tatter(3, edge=[ROBE[1], SHARD[1], SHARD[3]])
        f.bottom[:] = 0
        f.front[4:, 6:10] = 0                                              # open in front: the alb shows
        for y in range(4, f.h - 1):
            for x in (5, 10):
                if f.front[y, x, 3]:
                    f.front[y, x] = f.pick(GOLD[1:4])
    hips.cube((-8, 3.5, -5.5), (16, 17, 11), skirt)

    def stole(f):
        f.material(GOLD[:4], grain=.6, fall=.8, streak=.3)
        for a in (f.front, f.back):
            for y in range(a.shape[0]):
                a[y, 1] = f.pick(ROBE[1:4])
            for y in range(3, a.shape[0] - 3, 7):
                a[y, 1] = a[y + 1, 0] = a[y + 1, 1] = a[y + 1, 2] = a[y + 2, 1] = C(GOLD[4])
            for x in range(a.shape[1]):
                a[-1, x] = f.pick(SHARD[2:])
    for s, sx in (('r', -1), ('l', 1)):
        band = hips.bone('stole_' + s, (sx * 2.8, 21, -5.6))
        band.cube((sx * 2.9 - 1.5, 5 if sx < 0 else 7, -6.3), (3, 17 if sx < 0 else 15, 1), stole)

    # ---- chest, shoulders ----
    torso = hips.bone('torso', (0, 21, 0))

    def chest(f):
        wool(f, .8)
        orphrey(f, 'front', 3, 6, 1)
        orphrey(f, 'back', 3, 6, 1)
        f.rows(f.h - 2, f.h, GOLD[:3])
        f.speckle([SHARD[1]], .02)
    torso.cube((-7, 20.5, -5), (14, 14, 10), chest)

    def mantle(f):
        wool(f, 1.0)
        f.rows(f.h - 3, f.h - 2, GOLD[1:4])
        f.tatter(2, edge=[GOLD[1], GOLD[2], SHARD[2]])
        f.frost(SHARD[2:5], .25, depth=2)
        f.bottom[:] = 0
    torso.cube((-9, 28.5, -6), (18, 7, 12), mantle)
    torso.cube((-5.5, 34, -5.4), (11, 3, 11), lambda f: (wool(f, .4), f.rows(0, 1, GOLD[1:4])))
    # A brooch where the cope closes: the seal's own ice, still awake.
    torso.cube((-1.5, 31.6, -7), (3, 3, 1), lambda f: f.plate(BRONZE).stamp('front', 1, 1, ['g'], {'g': GLOW}, glow='g'))

    def cope(f):
        f.material(ROBE[1:], grain=.8, fall=1.5, streak=.9)
        for a in (f.front, f.back):
            for y in range(a.shape[0]):
                a[y, 0] = f.pick(GOLD[1:4])
                a[y, -1] = f.pick(GOLD[:3])
        f.stamp('back', 5, 6, ['....s....', '....s....', '...sgs...', '.s.sgs.s.', '..sgggs..', 'ssgg.ggss', '..sgggs..', '.s.sgs.s.', '...sgs...', '....s....', '....s....'],
                {'s': GOLD[1], 'g': GOLD[3]})
        f.tatter(8, edge=SHARD[1:5])
    cape = torso.bone('cape', (0, 35, 6), (4, 0, 0))
    cape.cube((-9.5, 1, 6.2), (19, 34, 1), cope)

    # The seal took him with its chains, and they are still round him.
    for i, (x, y, rz) in enumerate(((-1, 25.6, 24), (1, 24.6, -31))):
        torso.cube((x - 8.5, y, -5.5 - .12 * i), (17, 3, 0), lambda f: links(f), rot=(0, 0, rz), pivot=(x, y + 1.5, 0))

    # ---- head: every illager's face, drained ----
    head = torso.bone('head', (0, 36, 0))

    def face(f):
        f.material(SKIN, grain=.7, fall=.7)
        f.speckle([PLATE[2], PLATE[3]], .05)
        f.stamp('front', 0, 3, [
            '..........',
            'k........k',
            '.kkk..kkk.',
            '..kkkkkk..',
            '.dGGddGGd.',
            '.sddssdds.',
            '..s....s..'], {'k': FROST[1], 'd': SKIN[0], 's': SKIN[1], 'G': GLOW}, glow='G')
        f.stamp('front', 2, 10, ['.dddd.'], {'d': SKIN[0]})
        for a in (f.left, f.right):
            a[7:9, 3:5] = C(SKIN[1])
    head.cube((-5, 36, -5), (10, 12, 10), face)
    head.cube((-1.5, 37, -7.4), (3, 6, 3), lambda f: f.material(SKIN[1:], grain=.5, fall=1.2))
    for x, h in ((-3.4, 5), (-2.1, 7), (2.2, 8), (3.5, 4)):
        spike(head, x, -4.6, 36.6, -h, 1, (-4, 0, x * 1.2))
    # The stepped mitre: a band, a block, and two gables that stand apart.
    mitre = head.bone('mitre', (0, 46, 0))

    def band(f):
        f.material(GOLD, grain=.55, fall=.6)
        for a in f.sides():
            for x in range(1, a.shape[1], 3):
                a[1, x] = f.pick([PLATE[2], PLATE[3]])
    mitre.cube((-5.5, 45.5, -5.5), (11, 3, 11), band)

    def slate(f):
        f.material(FROST[1:], grain=.65, fall=.9)
        f.speckle([PLATE[1], PLATE[2]], .07)
        for name in ('front', 'back'):
            a = getattr(f, name)
            m = a.shape[1] // 2
            for y in range(a.shape[0]):
                for x in {m, a.shape[1] - 1 - m}:
                    a[y, x] = f.pick(GOLD[1:4])
    mitre.cube((-5, 48, -5), (10, 4, 10), slate)
    for z, sign in ((-5, -1), (2, 1)):
        gable = mitre.bone('gable_front' if sign < 0 else 'gable_back', (0, 51, z + 1.5), (sign * 5, 0, 0))
        gable.cube((-5.4, 51, z - .2), (11, 3, 3), lambda f: (slate(f), f.rows(0, 1, PLATE[3:])))
        gable.cube((-4, 54, z), (8, 3, 3), lambda f: (slate(f), f.rows(0, 1, PLATE[3:])))
        gable.cube((-2.5, 57, z + .2), (5, 3, 2), lambda f: (slate(f), f.rows(0, 1, PLATE[3:])))
        if sign < 0:                                                       # the back one lost its point
            gable.cube((-1, 60, z + .2), (2, 3, 2), lambda f: f.material(SHARD, grain=.5, fall=1.4))
            gable.cube((-1, 53.2, z - .9), (2, 2, 1), lambda f: f.flat(DIM).stamp('front', 0, 0, ['gG', 'Gg'], {'g': DIM, 'G': GLOW}, glow='gG'))
    for x, z, h, w, rx, rz in ((-4.6, 1.5, 8, 2, 8, 24), (4.8, -.5, 6, 2, -4, -30), (3, 3.6, 9, 2, 20, -12), (-5.6, -3, 5, 1, -10, 40)):
        spike(mitre, x, z, 47.5, h, w, (rx, 0, -rz))
    for sx in (-1, 1):
        tail = mitre.bone('lappet_' + ('r' if sx < 0 else 'l'), (sx * 2.6, 47, 5.4), (10, 0, sx * -3))
        tail.cube((sx * 2.6 - 1.5, 33, 5.6), (3, 14, 1), stole)

    # ---- arms: wide sleeves, small grey hands ----
    for s, sx in (('r', -1), ('l', 1)):
        m = sx > 0
        arm = torso.bone('arm_' + s, (sx * 9, 32.5, 0))
        arm.cube((sx * 9.8 - 3, 21, -3), (6, 13, 6), wool, mirror=m, share='arm')
        fore = arm.bone('forearm_' + s, (sx * 9.8, 22.5, 0))

        def sleeve(f):
            wool(f, 1.3)
            f.rows(f.h - 4, f.h - 2, GOLD[1:4])
            f.tatter(2, edge=[GOLD[0], SHARD[2]])
            f.bottom[:] = 0
        fore.cube((sx * 9.8 - 4, 12, -4), (8, 11, 8), sleeve, mirror=m, share='sleeve')
        fore.cube((sx * 9.8 - 2.5, 11, -2.5), (5, 8, 5), lambda f: f.material(LINEN[:4], grain=.7, fall=1.2), mirror=m, share='cuff')
        fore.cube((sx * 9.8 - 2, 7.5, -2), (4, 4, 4), lambda f: f.material(SKIN[:5], grain=.6, fall=.6), mirror=m, share='hand')
        loose = fore.bone('chain_' + s, (sx * 9.8, 12.5, 2.4))
        loose.cube((sx * 9.8 - 1.5, 1 if m else -2, 3), (3, 12 if m else 15, 0), chain)
        for i, (dx, dz, h, rx, rz) in enumerate(((2, 0, 6, 0, 36), (.6, 2.6, 5, 30, 20))):
            spike(arm, sx * (9.8 + dx), dz, 33.6, h, 2, (rx, 0, -sx * rz), f'shoulder{i}', m)

    # ---- the bell staff ----
    staff = r.by_name['forearm_r'].bone('staff', (-9.8, 9.5, 0))

    def shaft(f):
        f.material(BRONZE, grain=.7, fall=.5, streak=.5)
        for a in f.sides():
            for y in range(a.shape[0]):
                if y < 14 and f.rng.random() < .5 - y * .03:
                    a[y, int(f.rng.random() * a.shape[1])] = SHARD[2]
    staff.cube((-10.8, -7, -1), (2, 43, 2), shaft)
    for y, w in ((-8, 4), (4, 3), (15, 3), (33, 4)):
        staff.cube((-9.8 - w / 2, y, -w / 2), (w, 2, w), lambda f: f.plate(BRONZE), share=f'ring{w}')
    # A yoke like a little bell cote, with room for the bell to swing.
    staff.cube((-16.8, 35, -1.5), (14, 2, 3), lambda f: f.plate(BRONZE))
    for sx in (-1, 1):
        staff.cube((-9.8 + sx * 7 - 1, 36, -1), (2, 13, 2), lambda f: f.material(BRONZE, grain=.6, fall=.6), mirror=sx > 0, share='post')
        spike(staff, -9.8 + sx * 7, 0, 49.5, 6, 2, (0, 0, sx * 14), 'horn', sx > 0)
        spike(staff, -9.8 + sx * 5.4, 0, 35.4, -5, 1, (0, 0, 0), 'drip', sx > 0)
    staff.cube((-17.8, 48, -1.5), (16, 2, 3), lambda f: f.plate(BRONZE), inflate=.15)
    spike(staff, -9.8, 0, 50, 10, 3, (0, 0, 0))
    bell = staff.bone('bell', (-9.8, 48, 0))

    def bronze(f):
        f.material(BRONZE, grain=.6, fall=.9)
        f.speckle([mix(BRONZE[3], PLATE[3], .5)], .1)
    bell.cube((-10.8, 46.4, -1), (2, 2, 2), bronze)
    bell.cube((-12.3, 43.5, -2.5), (5, 3, 5), bronze)
    bell.cube((-13.3, 39, -3.5), (7, 5, 7), lambda f: (bronze(f), f.rows(3, 4, GOLD[2:]), f.stamp('front', 2, 0, ['.g.', 'gGg', '.g.'], {'g': DIM, 'G': GLOW}, glow='gG')))
    bell.cube((-14.3, 37.4, -4.5), (9, 2, 9), lambda f: (f.material(BRONZE[2:], grain=.5, fall=.8), f.frost(SHARD[2:5], .3, depth=1)))
    clapper = bell.bone('clapper', (-9.8, 41, 0))
    clapper.cube((-10.8, 36, -1), (2, 3, 2), lambda f: f.material(IRON, grain=.5).stamp('front', 0, 1, ['gg'], {'g': DIM}, glow='g'))

    # ---- the censer in his other hand ----
    censer = r.by_name['forearm_l'].bone('censer', (9.8, 8.5, 0))
    for i in range(2):
        censer.cube((8.3, -1.5, 0), (3, 10, 0), chain, rot=(0, i * 90, 0), pivot=(9.8, 0, 0), share='string')
    censer.cube((8.3, -3, -1.5), (3, 2, 3), lambda f: f.plate(BRONZE))

    def pot(f):
        f.material(BRONZE, grain=.6, fall=.8)
        for n in ('front', 'back', 'left', 'right'):
            f.stamp(n, 1, 1, ['g.g', '...', '.G.'], {'g': DIM, 'G': GLOW}, glow='gG')
    censer.cube((7.3, -8, -2.5), (5, 5, 5), pot)
    censer.cube((8.3, -9, -1.5), (3, 1, 3), lambda f: f.material(BRONZE[:4], grain=.5))

    deacon_anims(r)
    return r


def links(f):
    f.flat('#00000000')
    for face in ('front', 'back'):
        a = getattr(f, face)
        for x in range(a.shape[1]):
            k = x % 5
            if k < 2:
                a[1, x] = f.pick(IRON)
            else:
                a[0, x] = f.pick(IRON[1:])
                a[2, x] = f.pick(IRON[:3])
                if k in (2, 4):
                    a[1, x] = f.pick(IRON)


HOLD = dict(arm_r=(-12, 0, 28), forearm_r=(-28, 0, 0), staff=(40, 0, -36), arm_l=(-10, 0, -8), forearm_l=(-34, 0, 0), censer=(44, 0, 8))


def deacon_anims(r):
    def still(a, length, *but):
        for bone, v in HOLD.items():
            if bone not in but:
                a.rot(bone, (0, v), (length, v))
        return a

    def swing(a, length, at, size=46, bone='bell'):
        """The bell answers a blow: a few swings that die away."""
        keys = [(0, (0, 0, 0)), (at, (0, 0, 0))]
        t, k = at, 0
        while t + .16 < length:
            t += .16
            keys.append((t, (0, 0, size * (1 if k % 2 == 0 else -1) * .78 ** k)))
            k += 1
        keys.append((length, (0, 0, 0)))
        a.rot(bone, *keys)

    a = r.anim('misc.idle', 5.0, True)
    a.wave('torso', (1.2, 0, 0)).wave('head', (1.0, 3, 0), phase=.15).wave('cape', (2.4, 0, .8), cycles=2)
    a.wave('arm_r', (1, 0, .8), base=HOLD['arm_r']).wave('arm_l', (1.6, 0, 1.2), base=HOLD['arm_l'], phase=.1)
    a.rot('forearm_r', (0, HOLD['forearm_r']), (5, HOLD['forearm_r'])).rot('forearm_l', (0, HOLD['forearm_l']), (5, HOLD['forearm_l']))
    a.rot('staff', (0, HOLD['staff']), (5, HOLD['staff'])).wave('bell', (0, 0, 4), cycles=2)
    a.wave('censer', (7, 0, 3), base=HOLD['censer'], cycles=2).wave('chain_r', (4, 0, 3), cycles=2).wave('chain_l', (3, 0, 4), phase=.3, cycles=2)

    # On his knees with his back to the church, both hands on the staff. He has not stood up since that night.
    a = r.anim('misc.dormant', 6.0, True)
    a.pos('root', (0, (0, -9, 0)), (6, (0, -9, 0)))
    a.rot('leg_r', (0, (52, 0, 0)), (6, (52, 0, 0))).rot('leg_l', (0, (52, 0, 0)), (6, (52, 0, 0)))
    a.wave('torso', (.6, 0, 0), base=(12, 0, 0)).rot('head', (0, (30, 0, 0)), (6, (30, 0, 0))).wave('cape', (1, 0, .3), base=(-10, 0, 0))
    a.rot('arm_r', (0, (-52, -34, 6)), (6, (-52, -34, 6))).rot('forearm_r', (0, (-40, 0, 0)), (6, (-40, 0, 0))).rot('staff', (0, (80, 0, 0)), (6, (80, 0, 0)))
    a.rot('arm_l', (0, (-52, 40, -6)), (6, (-52, 40, -6))).rot('forearm_l', (0, (-44, 0, 0)), (6, (-44, 0, 0))).rot('censer', (0, (84, 0, 0)), (6, (84, 0, 0)))

    a = r.anim('misc.awaken', 4.0)
    a.pos('root', (0, (0, -9, 0)), (1.2, (0, -9, 0)), (2.6, (0, 0, 0)), (4, (0, 0, 0)))
    for s in 'rl':
        a.rot('leg_' + s, (0, (52, 0, 0)), (1.2, (52, 0, 0)), (2.6, (0, 0, 0)), (4, (0, 0, 0)))
    a.rot('torso', (0, (12, 0, 0)), (.5, (12, 7, 3)), (.8, (12, -7, -3)), (1.2, (18, 0, 0)), (2.6, (-6, 0, 0)), (3.3, (-14, 0, 0)), (4, (0, 0, 0)))
    a.rot('head', (0, (30, 0, 0)), (.5, (30, 16, 6)), (.8, (30, -16, -6)), (1.2, (24, 0, 0)), (2.6, (10, 0, 0)), (3.3, (-26, 0, 0)), (4, (0, 0, 0)))
    a.rot('arm_r', (0, (-52, -34, 6)), (1.2, (-56, -34, 6)), (2.6, (-24, 0, 14)), (3.3, (-20, 0, 58)), (4, HOLD['arm_r']))
    a.rot('forearm_r', (0, (-40, 0, 0)), (2.6, (-30, 0, 0)), (4, HOLD['forearm_r'])).rot('staff', (0, (80, 0, 0)), (1.2, (80, 0, 0)), (2.6, (54, 0, -10)), (3.3, (44, 0, -48)), (4, HOLD['staff']))
    a.rot('arm_l', (0, (-52, 40, -6)), (1.2, (-56, 40, -6)), (2.6, (-14, 0, -14)), (3.3, (-20, 0, -66)), (4, HOLD['arm_l']))
    a.rot('forearm_l', (0, (-44, 0, 0)), (2.6, (-34, 0, 0)), (4, HOLD['forearm_l'])).rot('censer', (0, (84, 0, 0)), (2.6, (48, 0, 0)), (3.3, (40, 0, 50)), (4, HOLD['censer']))
    a.rot('cape', (0, (-10, 0, 0)), (1.2, (-10, 0, 0)), (3.3, (28, 0, 0)), (4, (0, 0, 0)))
    swing(a, 4.0, 2.7)

    # The bell staff goes round at the height of a chest: a second to see it coming.
    a = still(r.anim('attack.sweep', 1.7), 1.7, 'arm_r', 'forearm_r', 'staff', 'arm_l')
    a.rot('torso', (0, (0, 0, 0)), (.75, (-3, 60, 0)), (.95, (-2, 66, 0)), (1.18, (12, -64, 0)), (1.4, (10, -70, 0)), (1.7, (0, 0, 0)))
    a.rot('hips', (0, (0, 0, 0)), (.95, (0, 16, 0)), (1.18, (0, -18, 0)), (1.7, (0, 0, 0)))
    a.rot('head', (0, (0, 0, 0)), (.95, (0, -50, 0)), (1.18, (0, 30, 0)), (1.7, (0, 0, 0)))
    a.rot('arm_r', (0, HOLD['arm_r']), (.75, (-74, 20, 62)), (.95, (-78, 24, 68)), (1.18, (-84, -42, 4)), (1.4, (-80, -48, 0)), (1.7, HOLD['arm_r']))
    a.rot('forearm_r', (0, HOLD['forearm_r']), (.75, (-10, 0, 0)), (1.4, (-6, 0, 0)), (1.7, HOLD['forearm_r']))
    a.rot('staff', (0, HOLD['staff']), (.75, (84, 0, 0)), (.95, (88, 0, 0)), (1.18, (96, 0, 0)), (1.4, (94, 0, 0)), (1.7, HOLD['staff']))
    a.rot('arm_l', (0, HOLD['arm_l']), (.95, (16, 0, -46)), (1.18, (6, 0, -58)), (1.7, HOLD['arm_l']))
    a.rot('cape', (0, (0, 0, 0)), (.95, (8, 0, -8)), (1.18, (26, 0, 16)), (1.7, (0, 0, 0)))
    swing(a, 1.7, 1.0)

    # The toll: up over his head with both hands, and down. The ring starts where the butt meets the floor.
    a = still(r.anim('attack.toll', 2.0), 2.0, 'arm_r', 'forearm_r', 'staff', 'arm_l', 'forearm_l', 'censer')
    a.rot('torso', (0, (0, 0, 0)), (.8, (-18, 0, 0)), (1.0, (18, 0, 0)), (1.6, (14, 0, 0)), (2.0, (0, 0, 0)))
    a.rot('head', (0, (0, 0, 0)), (.8, (-22, 0, 0)), (1.0, (6, 0, 0)), (2.0, (0, 0, 0)))
    a.rot('arm_r', (0, HOLD['arm_r']), (.8, (-150, -16, 0)), (1.0, (-56, -28, 0)), (1.6, (-54, -28, 0)), (2.0, HOLD['arm_r']))
    a.rot('forearm_r', (0, HOLD['forearm_r']), (.8, (-20, 0, 0)), (1.0, (-26, 0, 0)), (1.6, (-26, 0, 0)), (2.0, HOLD['forearm_r']))
    a.rot('staff', (0, HOLD['staff']), (.8, (164, 0, 0)), (1.0, (64, 0, 0)), (1.6, (68, 0, 0)), (2.0, HOLD['staff']))
    a.rot('arm_l', (0, HOLD['arm_l']), (.8, (-146, 26, 0)), (1.0, (-56, 34, 0)), (1.6, (-54, 34, 0)), (2.0, HOLD['arm_l']))
    a.rot('forearm_l', (0, HOLD['forearm_l']), (.8, (-26, 0, 0)), (1.0, (-30, 0, 0)), (2.0, HOLD['forearm_l']))
    a.rot('censer', (0, HOLD['censer']), (.8, (170, 0, 0)), (1.0, (60, 0, 0)), (1.3, (100, 0, 0)), (2.0, HOLD['censer']))
    a.rot('cape', (0, (0, 0, 0)), (.8, (14, 0, 0)), (1.0, (34, 0, 0)), (2.0, (0, 0, 0)))
    swing(a, 2.0, 1.0, 60)

    # Fissures: the staff is dragged from one side to the other along the floor.
    a = still(r.anim('attack.fissures', 1.9), 1.9, 'arm_r', 'forearm_r', 'staff', 'arm_l')
    a.rot('torso', (0, (0, 0, 0)), (.7, (10, 46, 6)), (1.0, (28, 0, 0)), (1.3, (22, -46, -6)), (1.9, (0, 0, 0)))
    a.rot('head', (0, (0, 0, 0)), (.7, (0, -36, 0)), (1.0, (-16, 0, 0)), (1.3, (-10, 34, 0)), (1.9, (0, 0, 0)))
    a.rot('arm_r', (0, HOLD['arm_r']), (.7, (-20, 0, 74)), (1.0, (-58, 0, 26)), (1.3, (-60, -30, 0)), (1.9, HOLD['arm_r']))
    a.rot('forearm_r', (0, HOLD['forearm_r']), (.7, (-14, 0, 0)), (1.3, (-8, 0, 0)), (1.9, HOLD['forearm_r']))
    a.rot('staff', (0, HOLD['staff']), (.7, (120, 0, 0)), (1.0, (124, 0, 0)), (1.3, (112, 0, 0)), (1.9, HOLD['staff']))
    a.rot('arm_l', (0, HOLD['arm_l']), (.7, (-30, 0, -20)), (1.0, (14, 0, -40)), (1.3, (20, 0, -50)), (1.9, HOLD['arm_l']))
    a.rot('cape', (0, (0, 0, 0)), (1.0, (20, 0, 10)), (1.3, (16, 0, -14)), (1.9, (0, 0, 0)))

    # The censer goes round twice on its chain and lets three embers of frost fly.
    a = still(r.anim('attack.censer', 1.9), 1.9, 'arm_l', 'forearm_l', 'censer')
    a.rot('arm_l', (0, HOLD['arm_l']), (.3, (-150, 0, -26)), (1.0, (-154, 0, -26)), (1.2, (-70, 20, 0)), (1.5, (-64, 20, 0)), (1.9, HOLD['arm_l']))
    a.rot('forearm_l', (0, HOLD['forearm_l']), (.3, (-16, 0, 0)), (1.2, (-6, 0, 0)), (1.9, HOLD['forearm_l']))
    a.rot('censer', (0, HOLD['censer']), (.3, (120, 0, 70)), (.5, (210, 0, 0)), (.7, (120, 0, -70)), (.9, (60, 0, 0)), (1.0, (110, 0, 70)), (1.2, (20, 0, 0)), (1.5, (96, 0, 0)), (1.9, HOLD['censer']))
    a.rot('torso', (0, (0, 0, 0)), (.3, (-10, -14, 0)), (1.0, (-14, -20, 0)), (1.2, (16, 16, 0)), (1.9, (0, 0, 0)))
    a.rot('head', (0, (0, 0, 0)), (1.0, (-4, 14, 0)), (1.2, (4, -10, 0)), (1.9, (0, 0, 0)))

    # The seal opens him: he is pulled off the floor by the chest while the arms and the head hang back.
    a = r.anim('misc.rend', 4.0)
    a.pos('root', (0, (0, 0, 0)), (.8, (0, -4, 0)), (1.8, (0, 12, 0)), (3.6, (0, 26, 0)), (4, (0, 27, 0)))
    a.rot('torso', (0, (16, 0, 0)), (.8, (32, 0, 0)), (1.8, (-26, 0, 0)), (2.4, (-30, 6, 4)), (2.8, (-34, -6, -4)), (3.6, (-40, 0, 0)), (4, (-40, 0, 0)))
    a.rot('head', (0, (10, 0, 0)), (.8, (28, 0, 0)), (1.8, (-40, 0, 0)), (2.4, (-44, 18, 0)), (2.8, (-44, -18, 0)), (4, (-52, 0, 0)))
    a.rot('arm_r', (0, HOLD['arm_r']), (.8, (-40, -10, 0)), (1.8, (24, 0, 70)), (4, (34, 0, 96))).rot('arm_l', (0, HOLD['arm_l']), (.8, (-46, 10, 0)), (1.8, (24, 0, -70)), (4, (34, 0, -96)))
    a.rot('forearm_r', (0, HOLD['forearm_r']), (1.8, (-10, 0, 0)), (4, (-4, 0, 0))).rot('forearm_l', (0, HOLD['forearm_l']), (1.8, (-10, 0, 0)), (4, (-4, 0, 0)))
    a.rot('staff', (0, HOLD['staff']), (1.8, (30, 0, -40)), (4, (10, 0, -60))).rot('censer', (0, HOLD['censer']), (1.8, (0, 0, 50)), (4, (-20, 0, 80)))
    a.rot('leg_r', (0, (0, 0, 0)), (.8, (-20, 0, 0)), (1.8, (20, 0, 4)), (4, (34, 0, 6))).rot('leg_l', (0, (0, 0, 0)), (.8, (14, 0, 0)), (1.8, (12, 0, -4)), (4, (22, 0, -6)))
    a.rot('cape', (0, (0, 0, 0)), (.8, (-8, 0, 0)), (1.8, (44, 0, 0)), (4, (70, 0, 0)))


# ------------------------------------------------------------------------------------------------------- the Seraph
FEATHER = ramp('#33567a', '#5583ab', '#83abca', '#aecbdd', '#cfe0ea', n=7)
EYE = ['.kkkk.', 'kbGGbk', 'kGkkGk', 'kbGGbk', '.kkkk.']


def glacial_seraph():
    """Six wings of ice on a square ring of eyes, and in the middle the black stones the seal was made of.

    Of the man only the cope is left: it hangs underneath and has nobody in it."""
    r = Rig('glacial_seraph', 128, seed=149, visible=(12, 9))
    root = r.bone('root')
    body = root.bone('body', (0, 40, 0))

    # ---- the ring ----
    ring = body.bone('ring', (0, 40, 0), (0, 0, 45))

    def eyes(faces, along):
        def paint(f):
            f.material(FEATHER[1:6], grain=.7, fall=.4)
            for name in faces:
                a = getattr(f, name)
                h, w = a.shape[:2]
                a[0, :] = [f.pick(FEATHER[5:]) for _ in range(w)]
                a[-1, :] = [f.pick(FEATHER[:2]) for _ in range(w)]
                a[:, 0] = [f.pick(FEATHER[4:]) for _ in range(h)]
                a[:, -1] = [f.pick(FEATHER[:2]) for _ in range(h)]
                n = w if along == 'x' else h
                for i, k in enumerate(range(4, n - 6, 8)):
                    x, y = (k, 1 + i % 2) if along == 'x' else (1 + i % 2, k)
                    lids = ['.ddd.', 'dGbGd', '.ddd.'] if i % 3 else ['.ddd.', 'dbGbd', '.ddd.']
                    f.stamp(name, x, y, lids, {'d': FEATHER[0], 'b': FROST[0], 'G': GLOW}, glow='G')
        return paint
    size, w = 44, 7
    h = size / 2
    for sy in (-1, 1):
        ring.cube((-h, 40 + sy * (h - w / 2) - w / 2, -3), (size, w, 6), eyes(('front', 'back', 'top' if sy > 0 else 'bottom'), 'x'))
    for sx in (-1, 1):
        ring.cube((sx * (h - w / 2) - w / 2, 40 - h + w, -3), (w, size - 2 * w, 6), eyes(('front', 'back', 'right' if sx < 0 else 'left'), 'y'), mirror=sx > 0)
    for i, (x, y, rz) in enumerate(((-h, h, 45), (h, h, -45), (h, -h, -135), (-h, -h, 135))):
        spike(ring, x * .96, 0, 40 + y * .96, 12 if i % 2 else 9, 4, (0, 0, -rz), None)

    # ---- the heart ----
    heart = body.bone('heart', (0, 40, 0))
    core = heart.bone('core', (0, 40, 0), (35, 0, 45))
    core.cube((-3.5, 36.5, -3.5), (7, 7, 7), lambda f: f.material([mix(DIM, GLOW, t) for t in (0, .35, .7, 1)], grain=.8, fall=.5).glow_all())

    def basalt(f):
        f.material([mix(c, '#131a2a', .35) for c in FROST[:5]], grain=.7, fall=.7)
        for n in ('front', 'left', 'right', 'back', 'top', 'bottom'):
            a = getattr(f, n)
            a[0, :] = [f.pick(FROST[3:5]) for _ in range(a.shape[1])]
        f.stamp('front', 1, 1, ['g...', '.g..', '.gg.', '...g'], {'g': DIM}, glow='g').stamp('back', 1, 1, ['...g', '.gg.', '.g..', 'g...'], {'g': DIM}, glow='g')
    stones = heart.bone('stones', (0, 40, 0))
    for i, (x, y, z) in enumerate(((0, 11, 0), (0, -11, 0), (-10, 5, 2), (10, 5, -2), (-10, -5, -2), (10, -5, 2), (0, 1, -9), (1, -1, 9))):
        stone = stones.bone(f'stone_{i}', (x, 40 + y, z), (12 * (i % 3 - 1), 18 * i, 10 * ((i * 2) % 3 - 1)))
        n = 6 if i % 2 else 5
        stone.cube((x - n / 2, 40 + y - n / 2, z - n / 2), (n, n, n), basalt, share=f'stone{n}')

    # ---- the empty cope and the chains, hanging down ----
    def rag(f):
        f.material(ROBE[1:], grain=.8, fall=1.4, streak=.9)
        for a in (f.front, f.back):
            for y in range(a.shape[0]):
                a[y, 0] = f.pick(GOLD[1:4])
        f.tatter(10, edge=SHARD[1:5])
    cope = body.bone('cope', (0, 32, 0))
    for i, (x, z, ry, tall, wide) in enumerate(((-5, 2, 24, 26, 9), (4.5, 2.4, -20, 23, 9), (0, -2.4, 4, 18, 8))):
        strip = cope.bone(f'rag_{i}', (x, 33, z), (0, ry, 0))
        strip.cube((x - wide / 2, 33 - tall, z), (wide, tall, 1), rag)
    for sx, n in ((-1, 19), (1, 15)):
        hang = cope.bone('chain_' + ('r' if sx < 0 else 'l'), (sx * 9, 33, 0))
        hang.cube((sx * 9 - 1.5, 33 - n, 0), (3, n, 0), chain)
        hang.cube((sx * 9 - 1.5, 33 - n, 0), (3, n, 0), chain, rot=(0, 90, 0), pivot=(sx * 9, 0, 0))

    # ---- six wings ----
    def plumes(rows, hem):
        """A flat fan of icicles: long pixels side by side, the light on one edge of each."""
        def paint(f):
            f.flat('#00000000')
            for face in ('front', 'back'):
                a = getattr(f, face)
                H, W = a.shape[:2]
                order = range(W) if face == 'front' else range(W - 1, -1, -1)   # both sides show the same outline
                for x, col in enumerate(order):
                    quill = x // 3
                    long = rows[quill % len(rows)]
                    n = int(H * long) - (x % 3 == 2) * 2 - (x % 3 == 0)
                    for y in range(max(2, min(H, n))):
                        t = y / H
                        k = 4.6 - 3.2 * t + (1 if x % 3 == 0 else -1.2 if x % 3 == 2 else 0) + NOISE[(x * 7 + y * 3) % len(NOISE)]
                        a[y, col] = FEATHER[int(max(0, min(6, round(k))))]
                    for y in range(max(2, min(H, n)) - hem, max(2, min(H, n))):
                        if y >= 0:
                            a[y, col] = FEATHER[6 if x % 3 == 0 else 5]
        return paint

    def bone_ice(f):
        f.material(FEATHER[2:], grain=.55, fall=1.0)
        f.speckle([FEATHER[1]], .06)
    for tier, (y, spread, scale, back) in enumerate(((52, 24, 1.0, 2.6), (42, -4, 1.06, 3.4), (31, -34, .8, 2.6))):
        inner_l, outer_l = round(28 * scale), round(34 * scale)
        for s, sx in (('r', -1), ('l', 1)):
            m = sx > 0
            x0 = sx * (17 if tier != 1 else 22)
            wing = body.bone(f'wing_{tier}_{s}', (x0, y, back), (0, sx * 14, sx * -spread))

            def lay(bone, start, length, thick, depth, name, paint, tall):
                x = start if m else start - length
                bone.cube((x, y - thick / 2, back - thick / 2), (length, thick, thick), bone_ice, mirror=m, share=f'{name}{tier}')
                bone.cube((x, y - tall, back + .1 + depth), (length, tall, 0), paint, mirror=m, share=f'{name}f{tier}')
            lay(wing, x0, inner_l, 4, 0, 'inner', plumes((.7, .82, .76, .9, .8, .95, .88), 2), round(20 * scale))
            hand = wing.bone(f'wing_{tier}_{s}_tip', (x0 + sx * inner_l, y, back), (0, sx * 10, sx * 26))
            lay(hand, x0 + sx * inner_l, outer_l, 3, .35, 'outer', plumes((1.0, .94, .98, .86, .9, .74, .78, .6, .64, .46, .4, .26), 2), round(23 * scale))
            # A second, shorter row of feathers in front gives the wing a body.
            wing.cube((x0 if m else x0 - inner_l, y - round(11 * scale), back - 1.2), (inner_l, round(11 * scale), 0), plumes((.8, .95, .7, 1.0, .86), 1), mirror=m, share=f'cover{tier}')
            hand.cube((x0 + sx * inner_l if m else x0 + sx * inner_l - outer_l, y - round(12 * scale), back - 1.0), (outer_l, round(12 * scale), 0), plumes((1.0, .84, .96, .74, .82, .6, .66, .5, .4, .3), 1), mirror=m, share=f'coverb{tier}')
            spike(hand, x0 + sx * (inner_l + outer_l - 1), back, y, 9, 2, (0, 0, sx * 76), f"claw{tier}", m, .1)
            spike(wing, x0 + sx * inner_l, back, y + 1, 7, 2, (0, 0, sx * 14), f'thumb{tier}', m)
    seraph_anims(r)
    return r


NOISE = (0, .4, -.3, .2, -.6, .1, .5, -.2, 0, -.4, .3, .6, -.1)


def seraph_anims(r):
    def wings(a, length, beat=(9, 13), base=0.0, cycles=1, ahead=0.0):
        """All six beat, the lower pairs a moment later. base > 0 folds them forward, ahead raises them."""
        for tier in range(3):
            for s, sx in (('r', -1), ('l', 1)):
                a.wave(f'wing_{tier}_{s}', (0, 0, sx * -beat[0]), base=(0, sx * -base, sx * -ahead), phase=-.09 * tier, cycles=cycles)
                a.wave(f'wing_{tier}_{s}_tip', (0, 0, sx * -beat[1]), base=(0, sx * -base * .6, 0), phase=-.09 * tier - .14, cycles=cycles)

    def drift(a, length, turns=1):
        a.rot('ring', (0, (0, 0, 0)), (length, (0, 0, 360 * turns))).rot('core', (0, (0, 0, 0)), (length, (0, 360, 0)))
        a.rot('stones', (0, (0, 0, 0)), (length, (0, -360, 0)))

    a = r.anim('misc.idle', 8.0, True)
    a.wave('root', (0, 2.2, 0), channel='position', cycles=2)
    wings(a, 8.0, cycles=2)
    drift(a, 8.0)
    a.wave('cope', (4, 0, 3), cycles=2)

    # Torn open: the wings unfold one pair after the other.
    a = r.anim('misc.unfold', 3.0)
    for tier in range(3):
        t = .3 + .4 * (2 - tier)
        for s, sx in (('r', -1), ('l', 1)):
            a.rot(f'wing_{tier}_{s}', (0, (0, sx * 66, sx * (40 - 20 * tier))), (t, (0, sx * 66, sx * (40 - 20 * tier))), (t + .7, (0, sx * -8, sx * -16)), (3, (0, 0, 0)))
            a.rot(f'wing_{tier}_{s}_tip', (0, (0, sx * 40, sx * 60)), (t, (0, sx * 40, sx * 60)), (t + .9, (0, 0, sx * -18)), (3, (0, 0, 0)))
    a.scale('ring', (0, (.1, .1, .1)), (.5, (.1, .1, .1)), (1.4, (1.12, 1.12, 1.12)), (1.8, (1, 1, 1)), (3, (1, 1, 1)))
    a.rot('ring', (0, (0, 0, -300)), (1.8, (0, 0, -20)), (3, (0, 0, 0)))
    a.scale('stones', (0, (.4, .4, .4)), (1.2, (1.3, 1.3, 1.3)), (1.8, (1, 1, 1)), (3, (1, 1, 1)))

    # The gaze: the ring stands still, every eye on you, and the stones draw together.
    a = r.anim('attack.gaze', 4.2)
    a.rot('ring', (0, (0, 0, 0)), (.9, (0, 0, 45)), (3.7, (0, 0, 45)), (4.2, (0, 0, 0)))
    a.scale('stones', (0, (1, 1, 1)), (.9, (.62, .62, .62)), (1.1, (1.25, 1.25, 1.25)), (3.6, (1.18, 1.18, 1.18)), (4.2, (1, 1, 1)))
    a.scale('core', (0, (1, 1, 1)), (.9, (.7, .7, .7)), (1.1, (1.5, 1.5, 1.5)), (3.6, (1.4, 1.4, 1.4)), (4.2, (1, 1, 1)))
    for tier in range(3):
        for s, sx in (('r', -1), ('l', 1)):
            a.rot(f'wing_{tier}_{s}', (0, (0, 0, 0)), (.9, (0, sx * 26, sx * -14)), (3.6, (0, sx * 30, sx * -18)), (4.2, (0, 0, 0)))
            a.rot(f'wing_{tier}_{s}_tip', (0, (0, 0, 0)), (.9, (0, sx * 16, sx * -20)), (3.6, (0, sx * 18, sx * -22)), (4.2, (0, 0, 0)))

    # Plumes: one huge beat upwards; the feathers fall a breath later.
    a = r.anim('attack.plumes', 2.0)
    a.pos('root', (0, (0, 0, 0)), (.5, (0, -5, 0)), (.9, (0, 9, 0)), (2, (0, 0, 0)))
    for tier in range(3):
        for s, sx in (('r', -1), ('l', 1)):
            a.rot(f'wing_{tier}_{s}', (0, (0, 0, 0)), (.5, (0, 0, sx * 30)), (.9, (0, 0, sx * -40)), (2, (0, 0, 0)))
            a.rot(f'wing_{tier}_{s}_tip', (0, (0, 0, 0)), (.5, (0, 0, sx * -26)), (.8, (0, 0, sx * 24)), (1.1, (0, 0, sx * -30)), (2, (0, 0, 0)))

    # The toll: the ring drops flat round the heart like the mouth of a bell, twice.
    a = r.anim('attack.toll', 3.0)
    a.rot('ring', (0, (0, 0, 0)), (.7, (80, 0, 0)), (.85, (90, 0, 0)), (1.5, (76, 0, 0)), (1.65, (90, 0, 0)), (2.3, (90, 0, 0)), (3, (0, 0, 0)))
    a.pos('ring', (0, (0, 0, 0)), (.7, (0, 14, 0)), (.85, (0, -14, 0)), (1.5, (0, 12, 0)), (1.65, (0, -14, 0)), (2.3, (0, -8, 0)), (3, (0, 0, 0)))
    for tier in range(3):
        for s, sx in (('r', -1), ('l', 1)):
            a.rot(f'wing_{tier}_{s}', (0, (0, 0, 0)), (.7, (0, 0, sx * -26)), (.85, (0, 0, sx * 14)), (1.5, (0, 0, sx * -26)), (1.65, (0, 0, sx * 14)), (3, (0, 0, 0)))

    # The dive: wings laid back, ring forward.
    a = r.anim('attack.dive', 1.6)
    a.rot('body', (0, (0, 0, 0)), (.55, (-24, 0, 0)), (.8, (40, 0, 0)), (1.2, (30, 0, 0)), (1.6, (0, 0, 0)))
    for tier in range(3):
        for s, sx in (('r', -1), ('l', 1)):
            a.rot(f'wing_{tier}_{s}', (0, (0, 0, 0)), (.55, (0, 0, sx * -30)), (.8, (0, sx * -44, sx * 10)), (1.2, (0, sx * -40, sx * 6)), (1.6, (0, 0, 0)))

    a = r.anim('attack.fissures', 1.8)
    a.pos('root', (0, (0, 0, 0)), (.7, (0, 8, 0)), (.95, (0, -10, 0)), (1.4, (0, -8, 0)), (1.8, (0, 0, 0)))
    a.rot('ring', (0, (0, 0, 0)), (.7, (0, 0, -90)), (.95, (0, 0, 90)), (1.8, (0, 0, 0)))
    for tier in range(3):
        for s, sx in (('r', -1), ('l', 1)):
            a.rot(f'wing_{tier}_{s}', (0, (0, 0, 0)), (.7, (0, 0, sx * -32)), (.95, (0, 0, sx * 30)), (1.4, (0, 0, sx * 26)), (1.8, (0, 0, 0)))

    # The end: the ring stops, the wings go limp one by one, and the stones fall out of the air.
    a = r.anim('misc.death', 4.5)
    a.rot('ring', (0, (0, 0, 0)), (.8, (0, 0, 200)), (1.4, (20, 0, 214)), (3.2, (74, 14, 220)), (4.5, (88, 14, 220)))
    a.pos('ring', (0, (0, 0, 0)), (1.4, (0, 3, 0)), (3.0, (0, -34, 0)), (4.5, (0, -36, 0)))
    a.pos('heart', (0, (0, 0, 0)), (1.4, (0, 4, 0)), (4.5, (0, 7, 0)))
    a.scale('core', (0, (1, 1, 1)), (1.0, (1.8, 1.8, 1.8)), (3.4, (.7, .7, .7)), (4.4, (.05, .05, .05)), (4.5, (.05, .05, .05)))
    a.scale('stones', (0, (1, 1, 1)), (1.0, (1.5, 1.5, 1.5)), (3.4, (1.9, 1.9, 1.9)), (4.5, (2.2, 2.2, 2.2)))
    for i in range(8):
        a.pos(f'stone_{i}', (0, (0, 0, 0)), (1.6 + .16 * i, (0, 0, 0)), (2.4 + .16 * i, (0, -20, 0)), (4.5, (0, -22, 0)))
    for tier in range(3):
        t = .9 + .5 * tier
        for s, sx in (('r', -1), ('l', 1)):
            a.rot(f'wing_{tier}_{s}', (0, (0, 0, 0)), (t, (0, 0, sx * -20)), (t + .9, (0, sx * 10, sx * 56)), (4.5, (0, sx * 12, sx * 62)))
            a.rot(f'wing_{tier}_{s}_tip', (0, (0, 0, 0)), (t, (0, 0, sx * -10)), (t + 1.0, (0, 0, sx * 26)), (4.5, (0, 0, sx * 30)))
    a.rot('cope', (0, (0, 0, 0)), (4.5, (0, 60, 0))).pos('cope', (0, (0, 0, 0)), (1.6, (0, 0, 0)), (3.4, (0, -24, 0)), (4.5, (0, -26, 0)))


# ------------------------------------------------------------------------------------------------ weeping frost statue
def weeping_frost_statue():
    """A chorister in the habit of the house, cut from cracked blue ice. No joint of it ever moves while it is seen."""
    r = Rig('weeping_frost_statue', 64, seed=163)
    ice = [mix(a, b, .35) for a, b in zip(SPIKE, FEATHER[1:])]
    dark = ramp('#1c2c3d', '#2e4860', n=3)
    root = r.bone('root')
    body = root.bone('body', (0, 12, 0))

    def skin(f):
        f.material(ice, grain=.85, fall=.9)
        for a in f.sides():                                  # cracks run down it, never across
            if a.shape[1] < 3 or a.shape[0] < 4:
                continue
            x = int(f.rng.integers(0, a.shape[1]))
            for y in range(int(f.rng.integers(0, 3)), a.shape[0]):
                if f.rng.random() < .66:
                    a[y, x] = f.pick([mix(dark[2], ice[1], .55), ice[0], ice[1]])
                x = int(min(a.shape[1] - 1, max(0, x + f.rng.integers(-1, 2))))

    def habit(f):
        skin(f)
        for a in f.sides():
            for x in range(1, a.shape[1], 3):
                for y in range(3, a.shape[0]):
                    if f.rng.random() < .8:
                        a[y, x] = f.pick(ice[:2])
        f.bottom[:] = 0
    body.cube((-4, 12, -3), (8, 12, 6), skin)
    body.cube((-4.4, 1, -3.4), (9, 14, 7), habit)
    root.cube((-5.5, 0, -4.5), (11, 1, 9), lambda f: (f.material(ice[2:], grain=.7), f.tatter(0)))
    for i, (x, z, h, rx, rz) in enumerate(((-4.6, -2.6, 5, -14, 18), (4.8, 1, 6, 8, -16), (1.6, 4, 4, 22, -4))):
        spike(root, x, z, .6, h, 2, (rx, 0, rz))
    head = body.bone('head', (0, 24, 0))

    def face(f):
        skin(f)
        f.stamp('front', 0, 0, [
            '........',
            '........',
            '.kk..kk.',
            '..kkkk..',
            '.dGddGd.',
            '.dgddgd.',
            '..g..g..',
            '..t..g..',
            '..t..t..',
            '........'], {'k': dark[0], 'd': dark[1], 'G': GLOW, 'g': DIM, 't': ice[5]}, glow='Gg')
    head.cube((-4, 24, -4), (8, 10, 8), face, inflate=-.03)                                      # as wide as the body, and bowed into it
    head.cube((-1, 25, -6), (2, 4, 2), lambda f: f.material(ice[1:], grain=.5, fall=.9))
    head.cube((-4, 24, -4), (8, 10, 8), lambda f: cowl(f, ice, dark), inflate=.6)
    for x, h in ((-1.6, 5), (1.8, 6), (-3, 3)):                # what ran down its face and froze there
        spike(head, x, -4.3, 27, -h, 1, (-3, 0, 0))
    for s, sx in (('r', -1), ('l', 1)):
        arm = body.bone('arm_' + s, (sx * 5.4, 22, 0))
        arm.cube((sx * 6 - 2, 14, -2), (4, 10, 4), skin, mirror=sx > 0, share='arm')
        arm.cube((sx * 6 - 2.5, 12.5, -2.5), (5, 5, 5), habit, mirror=sx > 0, share='sleeve')
        arm.cube((sx * 6 - 1.5, 10, -1.5), (3, 4, 3), lambda f: f.material(ice[1:], grain=.6, fall=.9), mirror=sx > 0, share='hand')
        for dx in (-1, 0, 1):
            arm.cube((sx * 6 + dx - .5, 7.6, -.5 - abs(dx) * .4), (1, 3, 1), point, mirror=sx > 0, share='finger')
        spike(arm, sx * 6.4, .6, 23, 4, 2, (6, 0, sx * -22), 'crust', sx > 0)

    # Poses, each a single frame: whoever turns round sees another one.
    def pose(name, **rot):
        a = r.anim('pose.' + name, 1.0, True)
        for bone in ('body', 'head', 'arm_r', 'arm_l'):
            v = rot.get(bone, (0, 0, 0))
            a.rot(bone, (0, v), (1, v))
    pose('weeping', body=(6, 0, 0), head=(16, 0, 0), arm_r=(-118, -34, 0), arm_l=(-118, 34, 0))
    pose('praying', body=(4, 0, 0), head=(20, 0, 0), arm_r=(-76, -34, 0), arm_l=(-76, 34, 0))
    pose('turning', body=(0, 10, 0), head=(-4, -46, 6), arm_r=(-10, 0, 8), arm_l=(-34, 0, -10))
    pose('reaching', body=(12, 0, 0), head=(-8, 0, 0), arm_r=(-92, 6, 4), arm_l=(-84, -8, -4))
    pose('one_arm', body=(10, -14, 0), head=(-10, 12, 8), arm_r=(-104, -10, 0), arm_l=(20, 0, -14))
    pose('over', body=(16, 0, 0), head=(6, 0, -10), arm_r=(-150, 14, 0), arm_l=(-138, -14, 0))
    return r


def cowl(f, ice, dark):
    f.material(ice[:5], grain=.7, fall=.8, streak=.4)
    f.bottom[:] = 0
    f.front[2:, 1:7] = 0
    f.front[1, 2:6] = 0
    for y in range(2, f.h):
        f.front[y, 0] = f.pick(dark)
        f.front[y, 7] = f.pick(dark)
    f.front[1, 1] = f.front[1, 6] = C(dark[1])
    f.front[0, :] = [f.pick(ice[4:]) for _ in range(8)]


ALL = [fallen_arch_deacon, glacial_seraph, weeping_frost_statue]
