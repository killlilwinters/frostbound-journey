"""The people of Santa's Citadel: the Frost King and his pylons, Santa Claus, and the workshop elves."""
from garrison import FUR, LEATHER, fur
from legion import biped, biped_anims
from riglib import C, Rig, mix, ramp

# Everything about the King is cold stone and old ice. Colours stay as dull as deepslate and packed ice in the shade.
FROST = ramp('#11151b', '#1f262f', '#313c49', '#46545f', n=6)
PLATE = ramp('#27405a', '#47698a', '#7199b8', '#abcddc', n=6)
SHARD = ramp('#4d7c98', '#8ab4c9', '#bddae4', '#e2f0f3', n=6)
SPIKE = ramp('#3d6690', '#6b98c4', '#93bade', '#c3daec', n=6)      # near vanilla's packed ice
CLOTH = ramp('#0f1720', '#1a2733', '#2a3c4b', n=5)
GLOW, DIM = '#9ddfe8', '#4f97a8'


def frost_king():
    """Three and a half blocks tall without the points of his crown."""
    r = Rig('frost_king', 128, seed=97, visible=(6, 6))
    root = r.bone('root')
    hips = root.bone('hips', (0, 21, 0))

    def stone(f, cracks=.0):
        f.material(FROST, grain=.7, fall=.7)
        f.speckle([PLATE[1], PLATE[2]], .05)
        if cracks:
            f.speckle([DIM], cracks)

    def ice(f):
        f.material(PLATE, grain=.75, fall=.9)
        for a in f.sides():                                 # a pale upper edge, as on a chipped block
            if a.size and a.shape[0] > 2:
                a[0, :] = [f.pick(PLATE[4:]) for _ in range(a.shape[1])]

    def shard(f):
        f.material(SHARD, grain=.55, fall=1.9)

    def point(f):
        f.material(SHARD[3:], grain=.4, fall=.8)

    def spike(bone, x, z, y, tall, wide, rot, share=None, mirror=False):
        """A tapering icicle that stands on (x, y, z): a thick root, a thinner middle and a needle."""
        a, b = max(1, round(tall * .45)), max(1, round(tall * .35))
        pivot = (x, y, z)
        bone.cube((x - wide / 2, y - 1, z - wide / 2), (wide, a + 1, wide), shard, rot=rot, pivot=pivot, share=share and share + 'a', mirror=mirror)
        n = max(1, wide - 1)
        bone.cube((x - n / 2, y + a, z - n / 2), (n, b, n), shard if n > 1 else point, rot=rot, pivot=pivot, share=share and share + 'b', mirror=mirror, inflate=-.12)
        if wide > 1:
            bone.cube((x - .5, y + a + b - .1, z - .5), (1, max(1, tall - a - b), 1), point, rot=rot, pivot=pivot, share=share and share + 'c', mirror=mirror, inflate=-.2)

    # ---- hips and skirt ----
    hips.cube((-5, 18, -2.8), (10, 5, 5), stone)
    hips.cube((-6, 20.5, -4.1), (12, 2, 8), lambda f: f.plate(PLATE))
    hips.cube((-2, 19.4, -4.7), (4, 4, 1), lambda f: f.plate(PLATE).stamp('front', 1, 1, ['g.', '.g'], {'g': DIM}))

    def tabard(f):
        f.material(CLOTH, grain=.8, fall=1.2, streak=.7).tatter(6, edge=SHARD[1:4])
        f.stamp('front', 3, 2, ['.i.i.', '..i..', '.iii.', '..i..', '.i.i.'], {'i': PLATE[2]})
    front = hips.bone('skirt_front', (0, 20, -4))
    front.cube((-5, 5, -4.4), (10, 15, 1), tabard)
    back = hips.bone('skirt_back', (0, 20, 4))
    back.cube((-6, 4, 3.4), (12, 16, 1), lambda f: f.material(CLOTH, grain=.8, fall=1.2, streak=.7).tatter(6, edge=SHARD[1:4]))
    for s, sx in (('r', -1), ('l', 1)):
        hips.cube((sx * 6.6 - 1.5, 12, -3.5), (3, 9, 7), ice, mirror=sx > 0, share='tasset', rot=(0, 0, sx * 9), pivot=(sx * 6, 21, 0))
        hips.cube((sx * 7.4 - 1, 16.5, -4), (2, 6, 8), ice, mirror=sx > 0, share='tasset2', rot=(0, 0, sx * 14), pivot=(sx * 6, 22, 0))

    # ---- chest ----
    torso = hips.bone('torso', (0, 23, 0))
    torso.cube((-5.5, 23, -3.5), (11, 7, 7), lambda f: stone(f, .02))

    def chest(f):
        stone(f)
        f.stamp('front', 6, 4, ['..k...', '.k.k..', '.kgk..', '..kgk.', '..kgk.', '...kk.', '..k...', '.k....'], {'k': FROST[0], 'g': DIM}, glow='g')
    torso.cube((-9, 29, -5), (18, 11, 10), chest)
    for s, sx in (('r', -1), ('l', 1)):
        m = sx > 0
        torso.cube((sx * 5.2 - 3.5, 31.5, -6.6), (7, 8, 2), ice, mirror=m, share='breast', rot=(6, sx * -10, sx * 5), pivot=(sx * 5, 36, -6))
        torso.cube((sx * 4.6 - 2.5, 26.5, -5), (5, 5, 2), ice, mirror=m, share='ribs', rot=(-5, sx * -8, sx * 4), pivot=(sx * 4.6, 30, -5))
        spike(torso, sx * 4.4, 3.6, 40, 9, 2, (-46, 0, sx * 16), 'dorsal', m)

    def pelt(f):
        fur(f)
        for a in f.all():                                    # old grey wolf rather than white ermine
            a[..., :3] = (a[..., :3] * .78 + 6).astype('uint8')
    torso.cube((-9.5, 37.5, -6), (19, 4, 12), pelt)
    torso.cube((-6, 40.5, -4.5), (12, 2, 9), pelt)
    cape = torso.bone('cape', (0, 39, 5.6), (5, 0, 0))
    cape.cube((-9, 4, 5.7), (18, 35, 1), lambda f: f.material(CLOTH, grain=.8, fall=1.6, streak=.9).tatter(11, edge=SHARD[2:]), inflate=-.03)

    # ---- head ----
    head = torso.bone('head', (0, 41, -1))

    def face(f):
        stone(f)
        # A mask of old ice with slits, no pupils: whatever looks out of it is not a person any more.
        f.stamp('front', 0, 0, [
            '.........',
            'aa.....aa',
            'aaaa.aaaa',
            'kkkkakkkk',
            'kkGGkGGkk',
            'kkkkakkkk',
            'aakkakkaa',
            'aaakkkaaa',
            '.akkkkka.',
            '..kkkkk..'], {'a': PLATE[2], 'k': FROST[0], 'G': GLOW}, glow='G')
        f.right[4:6, 6:] = f.left[4:6, :3] = C(FROST[0])
    head.cube((-4.5, 41, -5.5), (9, 10, 9), face)
    for sx in (-1, 1):
        head.cube((sx * 2.6 - 2.5, 47, -6.5), (5, 2, 3), ice, mirror=sx > 0, share='brow', rot=(0, 0, sx * -14), pivot=(sx * .4, 47.4, -5))                                            # heavy brow
    head.cube((-.5, 44, -6.2), (1, 4, 1), ice)                                             # nasal ridge
    for s, sx in (('r', -1), ('l', 1)):
        head.cube((sx * 4.3 - 1, 40.6, -5.9), (2, 6, 6), ice, mirror=sx > 0, share='cheek', rot=(0, 0, sx * -5), pivot=(sx * 4.3, 46, -3))
    # The beard hangs in icicles, longest in the middle.
    beard = head.bone('beard', (0, 42.5, -5.5))
    for i, (x, z, h, w) in enumerate(((-.3, -5.9, 11, 1), (-1.7, -5.6, 8, 1), (1.3, -5.7, 9, 1), (-3, -5.3, 5, 1), (2.8, -5.3, 6, 1), (-4.1, -4.9, 3, 1), (4, -4.9, 4, 1), (.6, -6.4, 6, 1))):
        a = round(h * .6)
        beard.cube((x - w / 2, 43 - a, z - w / 2), (w, a, w), lambda f: f.material(SHARD[1:], grain=.5, fall=-.9), rot=(-6, 0, x * 1.5), pivot=(x, 43, z))
        beard.cube((x - .5, 43 - h, z - .5), (1, h - a, 1), point, rot=(-6, 0, x * 1.5), pivot=(x, 43, z), inflate=-.15)
    # The crown is no goldsmith's work. It grew.
    head.cube((-5, 49.6, -6), (10, 2, 10), lambda f: (f.plate(PLATE), f.speckle([FROST[2]], .15)), inflate=.2)
    ring = ((0, -5.4, 17, 2, -10, 0), (-3.2, -5.2, 10, 1, -13, 12), (3.2, -5.2, 12, 1, -13, -10), (-5.2, -3, 13, 2, -6, 20), (5.2, -3, 11, 2, -6, -22),
            (-5.4, .6, 8, 1, 5, 26), (5.4, .6, 9, 1, 5, -25), (-4.4, 3.4, 13, 2, 17, 17), (4.4, 3.4, 10, 2, 17, -18), (0, 4.2, 14, 2, 20, 2))
    for x, z, h, w, rx, rz in ring:
        spike(head, x, z, 51, h, w, (-rx, 0, -rz))

    # ---- arms ----
    for s, sx in (('r', -1), ('l', 1)):
        m = sx > 0
        arm = torso.bone('arm_' + s, (sx * 11, 37, 0))
        arm.cube((sx * 12 - 2.5, 25, -2.5), (5, 13, 5), stone, mirror=m, share='arm')
        arm.cube((sx * 13 - 5, 35, -5.5), (10, 6, 11), ice, mirror=m, share='pauldron', rot=(0, 0, sx * -10), pivot=(sx * 11, 38, 0))
        arm.cube((sx * 14.4 - 3.5, 31.5, -5), (7, 5, 10), ice, mirror=m, share='pauldron2', rot=(0, 0, sx * -4), pivot=(sx * 11, 36, 0))
        for i, (x, z, h, w, rx, rz) in enumerate(((16, 0, 19, 3, 0, 30), (12.6, -3.6, 12, 2, -20, 13), (12.8, 3.6, 14, 2, 22, 15), (18, -3.4, 10, 2, -16, 52), (18, 3.4, 10, 2, 16, 55))):
            spike(arm, sx * x, z, 41 if x < 17 else 38.5, h, w, (-rx, 0, sx * rz), f'pike{i}', m)
        fore = arm.bone('forearm_' + s, (sx * 12, 26, 0))
        fore.cube((sx * 12 - 3, 15, -3), (6, 11, 6), lambda f: (ice(f), f.rows(9, 11, FROST[1:4])), mirror=m, share='bracer')
        fore.cube((sx * 12 - 3.5, 22, -3.5), (7, 3, 7), ice, mirror=m, share='cuff')
        spike(fore, sx * 13.4, 2, 24, 8, 2, (-52, 0, sx * 30), 'elbow', m)
        fore.cube((sx * 12 - 2.5, 11.5, -2.5), (5, 4, 5), lambda f: f.material(SHARD[:4], grain=.6, fall=.9), mirror=m, share='fist')
        for z in (-2, 0, 2):
            fore.cube((sx * 13.6 - .5, 9.4, z - .5), (1, 3, 1), lambda f: f.material(FROST[2:], grain=.5), mirror=m, share='claw', rot=(0, 0, sx * -12), pivot=(sx * 13.6, 12, z))

        leg = hips.bone('leg_' + s, (sx * 3.6, 20, 0))
        leg.cube((sx * 3.8 - 3, 10, -3), (6, 10, 6), stone, mirror=m, share='thigh')
        shin = leg.bone('shin_' + s, (sx * 3.8, 11, 0))
        shin.cube((sx * 3.8 - 3, 0, -2.8), (6, 11, 6), lambda f: (ice(f), f.rows(8, 11, FROST[1:4])), mirror=m, share='greave', inflate=.15)
        shin.cube((sx * 3.8 - 2, 9, -4.6), (4, 5, 2), ice, mirror=m, share='knee', rot=(-8, 0, 0), pivot=(sx * 3.8, 10, -4))
        shin.cube((sx * 3.8 - 3, 0, -6), (6, 3, 4), ice, mirror=m, share='foot')
        spike(shin, sx * 4.4, -3.4, 13, 5, 1, (24, 0, sx * 8), 'kneespike', m)

    # ---- the Scepter of Eternal Winter ----
    staff = r.by_name['forearm_r'].bone('scepter', (-12, 13.5, -.5))

    def shaft(f):
        f.material([mix(FROST[3], PLATE[1], t) for t in (0, .4, .7, 1)] + [PLATE[2]], grain=.7, fall=.5, streak=.5)
        for a in f.sides():                                  # rime creeps down from the horns
            for y in range(a.shape[0]):
                if y < 9 - 2 * f.rng.random() * 4:
                    a[y, int(f.rng.random() * a.shape[1])] = SHARD[2]
    staff.cube((-13, -4, -4.6), (2, 46, 2), shaft)
    for y, w in ((-5, 3), (10, 3), (17, 3), (40, 4)):
        staff.cube((-12 - w / 2, y + (.3 if w == 4 else 0), -3.6 - w / 2), (w, 2, w), lambda f: f.plate(PLATE), share=f'ferrule{w}')
    core = staff.bone('core', (-12, 47.5, -3.6))
    core.cube((-13.5, 45, -5.1), (3, 6, 3), lambda f: f.material([mix(DIM, GLOW, t) for t in (0, .3, .6)], grain=.6, fall=.4).glow_all())
    # Two horns of ice bend round the core and nearly meet above it.
    for sx, tall in ((-1, 1.0), (1, .8)):
        for x, y, w, h, rz in ((2.2, 42.4, 2, 5, 48), (5.2, 45.4, 2, 6, 8), (5.6, 50.4, 2, 5, -20), (3.9, 54.6, 1, 5, -36)):
            h = max(2, round(h * tall))
            staff.cube((-12 + sx * x - w / 2, 42 + (y - 42) * tall, -3.6 - w / 2), (w, h, w), shard if w > 1 else point, rot=(0, 0, sx * rz), pivot=(-12 + sx * x, 42 + (y - 42) * tall, -3.6))
        spike(staff, -12 + sx * 6, -3.6, 45, 5, 1, (0, 0, sx * 74))
    for dz, h, rx in ((-2, 8, 22), (2, 9, -24)):
        spike(staff, -12, -3.6 + dz, 42.6, h, 1, (rx, 0, 0))

    # ---- movement ----
    hold = dict(arm_r=(-14, 0, 8), forearm_r=(-24, 0, 0), scepter=(38, 0, -8), arm_l=(4, 0, -9), forearm_l=(-16, 0, 0))

    def still(a, length, *but):
        for bone, v in hold.items():
            if bone not in but:
                a.rot(bone, (0, v), (length, v))
        return a

    a = r.anim('misc.idle', 5.0, True)
    a.wave('torso', (1.4, 0, 0)).wave('head', (1.2, 2.5, 0), phase=.15).wave('cape', (3, 0, 1.2), cycles=2).wave('skirt_front', (2, 0, 0), cycles=2)
    a.wave('arm_r', (1.2, 0, .8), base=hold['arm_r']).wave('arm_l', (2, 0, 1.4), base=hold['arm_l'], phase=.1)
    a.rot('forearm_r', (0, hold['forearm_r']), (5, hold['forearm_r'])).rot('forearm_l', (0, hold['forearm_l']), (5, hold['forearm_l']))
    a.rot('scepter', (0, hold['scepter']), (5, hold['scepter']))

    # Both hands on the scepter, chin on the chest: he has been standing like this for days.
    a = r.anim('misc.dormant', 6.0, True)
    a.wave('torso', (.8, 0, 0), base=(9, 0, 0)).rot('head', (0, (24, 0, 0)), (6, (24, 0, 0))).wave('cape', (1.5, 0, .5), base=(-6, 0, 0))
    a.rot('arm_r', (0, (-46, -30, 6)), (6, (-46, -30, 6))).rot('forearm_r', (0, (-46, 0, 0)), (6, (-46, 0, 0))).rot('scepter', (0, (83, 0, 0)), (6, (83, 0, 0)))
    a.rot('arm_l', (0, (-46, 34, -6)), (6, (-46, 34, -6))).rot('forearm_l', (0, (-50, 0, 0)), (6, (-50, 0, 0)))

    a = r.anim('misc.awaken', 3.0)
    a.rot('torso', (0, (9, 0, 0)), (.9, (12, 0, 0)), (1.6, (-14, 0, 0)), (2.4, (-12, 0, 0)), (3, (0, 0, 0)))
    a.rot('head', (0, (24, 0, 0)), (.9, (20, 0, 0)), (1.5, (-26, 0, 0)), (2.4, (-22, 0, 0)), (3, (0, 0, 0)))
    a.rot('arm_r', (0, (-46, -30, 6)), (.9, (-50, -30, 6)), (1.6, (-30, 0, 62)), (2.4, (-30, 0, 66)), (3, hold['arm_r']))
    a.rot('forearm_r', (0, (-46, 0, 0)), (1.6, (-30, 0, 0)), (3, hold['forearm_r'])).rot('scepter', (0, (83, 0, 0)), (1.6, (50, 0, -40)), (3, hold['scepter']))
    a.rot('arm_l', (0, (-46, 34, -6)), (.9, (-50, 34, -6)), (1.6, (-30, 0, -70)), (2.4, (-30, 0, -74)), (3, hold['arm_l']))
    a.rot('forearm_l', (0, (-50, 0, 0)), (1.6, (-40, 0, 0)), (3, hold['forearm_l']))
    a.rot('cape', (0, (-6, 0, 0)), (1.6, (26, 0, 0)), (3, (0, 0, 0)))

    # Glacial Cleave: 0.9 s to see it coming, then the scepter goes round at waist height.
    a = still(r.anim('attack.cleave', 1.6), 1.6, 'arm_r', 'forearm_r', 'scepter', 'arm_l')
    a.rot('torso', (0, (0, 0, 0)), (.7, (-4, 58, 0)), (.9, (-2, 62, 0)), (1.1, (12, -58, 0)), (1.3, (10, -62, 0)), (1.6, (0, 0, 0)))
    a.rot('hips', (0, (0, 0, 0)), (.9, (0, 14, 0)), (1.1, (0, -16, 0)), (1.6, (0, 0, 0)))
    a.rot('arm_r', (0, hold['arm_r']), (.7, (-72, 20, 60)), (.9, (-76, 24, 66)), (1.1, (-82, -40, 4)), (1.3, (-78, -46, 0)), (1.6, hold['arm_r']))
    a.rot('forearm_r', (0, hold['forearm_r']), (.7, (-10, 0, 0)), (1.3, (-6, 0, 0)), (1.6, hold['forearm_r']))
    a.rot('scepter', (0, hold['scepter']), (.7, (72, 0, 0)), (.9, (78, 0, 0)), (1.1, (96, 0, 0)), (1.3, (92, 0, 0)), (1.6, hold['scepter']))
    a.rot('arm_l', (0, hold['arm_l']), (.9, (20, 0, -46)), (1.1, (10, 0, -60)), (1.6, hold['arm_l']))
    a.rot('cape', (0, (0, 0, 0)), (.9, (10, 0, -8)), (1.1, (26, 0, 14)), (1.6, (0, 0, 0)))

    # Permafrost Rupture: the butt of the scepter comes down through the carpet.
    a = still(r.anim('attack.rupture', 1.7), 1.7, 'arm_r', 'forearm_r', 'scepter', 'arm_l', 'forearm_l')
    a.rot('torso', (0, (0, 0, 0)), (.65, (-20, 0, 0)), (.85, (24, 0, 0)), (1.3, (26, 0, 0)), (1.7, (0, 0, 0)))
    a.rot('head', (0, (0, 0, 0)), (.65, (-14, 0, 0)), (.85, (10, 0, 0)), (1.7, (0, 0, 0)))
    a.rot('arm_r', (0, hold['arm_r']), (.65, (-158, -14, 0)), (.85, (-64, -26, 0)), (1.3, (-62, -26, 0)), (1.7, hold['arm_r']))
    a.rot('forearm_r', (0, hold['forearm_r']), (.65, (-24, 0, 0)), (.85, (-20, 0, 0)), (1.7, hold['forearm_r']))
    a.rot('scepter', (0, hold['scepter']), (.65, (150, 0, 0)), (.85, (62, 0, 0)), (1.3, (60, 0, 0)), (1.7, hold['scepter']))
    a.rot('arm_l', (0, hold['arm_l']), (.65, (-150, 24, 0)), (.85, (-62, 34, 0)), (1.3, (-60, 34, 0)), (1.7, hold['arm_l']))
    a.rot('forearm_l', (0, hold['forearm_l']), (.65, (-30, 0, 0)), (.85, (-30, 0, 0)), (1.7, hold['forearm_l']))

    # Calling the guard: an open arm toward the side doors.
    a = still(r.anim('attack.summon', 1.8), 1.8, 'arm_l', 'forearm_l', 'arm_r')
    a.rot('torso', (0, (0, 0, 0)), (.5, (-8, 0, 0)), (1.4, (-10, 0, 0)), (1.8, (0, 0, 0))).rot('head', (0, (0, 0, 0)), (.5, (-16, 0, 0)), (1.4, (-16, 0, 0)), (1.8, (0, 0, 0)))
    a.rot('arm_l', (0, hold['arm_l']), (.5, (-60, 0, -84)), (1.0, (-40, 0, -100)), (1.4, (-40, 0, -100)), (1.8, hold['arm_l']))
    a.rot('forearm_l', (0, hold['forearm_l']), (.5, (-30, 0, 0)), (1.4, (-8, 0, 0)), (1.8, hold['forearm_l']))
    a.rot('arm_r', (0, hold['arm_r']), (.5, (-34, 0, 26)), (1.4, (-34, 0, 28)), (1.8, hold['arm_r']))

    # Inside the Blizzard Shield he hangs a hand above the dais with the scepter held high.
    a = r.anim('misc.shield', 4.0, True)
    a.wave('root', (0, 1.2, 0), base=(0, 5, 0), channel='position').wave('torso', (2, 0, 0), base=(-8, 0, 0)).rot('head', (0, (-12, 0, 0)), (4, (-12, 0, 0)))
    a.wave('arm_r', (2, 0, 2), base=(-172, 0, 8)).rot('forearm_r', (0, (-8, 0, 0)), (4, (-8, 0, 0))).rot('scepter', (0, (176, 0, 0)), (4, (176, 0, 0)))
    a.wave('arm_l', (3, 0, 3), base=(-30, 0, -64)).rot('forearm_l', (0, (-34, 0, 0)), (4, (-34, 0, 0)))
    a.wave('cape', (8, 0, 4), base=(24, 0, 0), cycles=3).wave('skirt_front', (6, 0, 0), base=(-8, 0, 0), cycles=3)
    a.rot('leg_r', (0, (10, 0, 0)), (4, (10, 0, 0))).rot('leg_l', (0, (-6, 0, 0)), (4, (-6, 0, 0))).rot('shin_r', (0, (18, 0, 0)), (4, (18, 0, 0)))

    # Stunned: down on one knee, holding himself up on the scepter.
    a = r.anim('misc.stunned', 3.0, True)
    a.pos('root', (0, (0, -8, 0)), (3, (0, -8, 0))).wave('torso', (3, 0, 1), base=(30, 0, 0)).wave('head', (4, 0, 2), base=(22, 0, 0), phase=.2)
    a.rot('leg_r', (0, (-84, 0, 0)), (3, (-84, 0, 0))).rot('shin_r', (0, (84, 0, 0)), (3, (84, 0, 0)))
    a.rot('leg_l', (0, (18, 0, 0)), (3, (18, 0, 0))).rot('shin_l', (0, (64, 0, 0)), (3, (64, 0, 0)))
    a.rot('arm_r', (0, (-86, 0, 10)), (3, (-86, 0, 10))).rot('forearm_r', (0, (-30, 0, 0)), (3, (-30, 0, 0))).rot('scepter', (0, (86, 0, 0)), (3, (86, 0, 0)))
    a.wave('arm_l', (3, 0, 0), base=(-10, 0, -14)).rot('cape', (0, (-24, 0, 0)), (3, (-24, 0, 0)))

    # The blow after a Frost-Blink: fast, from above.
    a = still(r.anim('attack.slam', 1.1), 1.1, 'arm_r', 'forearm_r', 'scepter', 'arm_l')
    a.rot('torso', (0, (-16, 0, 0)), (.35, (-26, 0, 0)), (.5, (36, 0, 0)), (.8, (36, 0, 0)), (1.1, (0, 0, 0)))
    a.rot('arm_r', (0, (-150, 0, 0)), (.35, (-178, 0, 0)), (.5, (-60, 0, 0)), (.8, (-58, 0, 0)), (1.1, hold['arm_r']))
    a.rot('forearm_r', (0, (-20, 0, 0)), (.5, (-4, 0, 0)), (1.1, hold['forearm_r'])).rot('scepter', (0, (70, 0, 0)), (.35, (60, 0, 0)), (.5, (92, 0, 0)), (.8, (92, 0, 0)), (1.1, hold['scepter']))
    a.rot('arm_l', (0, (-120, 0, -20)), (.5, (-30, 0, -40)), (1.1, hold['arm_l'])).rot('cape', (0, (20, 0, 0)), (.35, (40, 0, 0)), (1.1, (0, 0, 0)))

    # Radial Ice Nova: he stamps, and the ring runs out from his foot.
    a = still(r.anim('attack.nova', 1.5), 1.5, 'arm_l', 'arm_r')
    a.rot('leg_l', (0, (0, 0, 0)), (.55, (-78, 0, 0)), (.75, (0, 0, 0)), (1.5, (0, 0, 0))).rot('shin_l', (0, (0, 0, 0)), (.55, (70, 0, 0)), (.75, (0, 0, 0)), (1.5, (0, 0, 0)))
    a.rot('torso', (0, (0, 0, 0)), (.55, (-12, 0, 0)), (.75, (20, 0, 0)), (1.1, (16, 0, 0)), (1.5, (0, 0, 0)))
    a.rot('arm_r', (0, hold['arm_r']), (.55, (-50, 0, 50)), (.75, (-20, 0, 58)), (1.5, hold['arm_r'])).rot('arm_l', (0, hold['arm_l']), (.55, (-50, 0, -60)), (.75, (-16, 0, -68)), (1.5, hold['arm_l']))
    a.rot('cape', (0, (0, 0, 0)), (.75, (34, 0, 0)), (1.5, (0, 0, 0)))

    # The end: he is lifted off the floor and breaks from the inside.
    a = r.anim('misc.death', 4.0)
    a.pos('root', (0, (0, 0, 0)), (1.2, (0, 14, 0)), (3.2, (0, 34, 0)), (4, (0, 36, 0)))
    a.rot('torso', (0, (20, 0, 0)), (1.2, (-22, 0, 0)), (3.2, (-34, 0, 0)), (4, (-34, 0, 0))).rot('head', (0, (20, 0, 0)), (1.2, (-34, 0, 0)), (4, (-44, 0, 0)))
    a.rot('arm_r', (0, hold['arm_r']), (1.2, (-10, 0, 76)), (3.2, (16, 0, 104)), (4, (16, 0, 104))).rot('arm_l', (0, hold['arm_l']), (1.2, (-10, 0, -76)), (3.2, (16, 0, -104)), (4, (16, 0, -104)))
    a.rot('leg_r', (0, (0, 0, 0)), (1.2, (12, 0, 4)), (4, (20, 0, 6))).rot('leg_l', (0, (0, 0, 0)), (1.2, (6, 0, -4)), (4, (12, 0, -6)))
    a.rot('cape', (0, (0, 0, 0)), (1.2, (40, 0, 0)), (4, (64, 0, 0)))
    return r



# ------------------------------------------------------------------------------------------------------------ pylon
def permafrost_pylon():
    """A shard of old ice, sharp at both ends, with four plates of rune-cut stone circling it."""
    r = Rig('permafrost_pylon', 64, seed=101, visible=(3, 3))
    root = r.bone('root')
    crystal = root.bone('crystal', (0, 19, 0), (0, 0, 7))

    def ice(f):
        f.material(SPIKE[:5], grain=.6, fall=1.3)
        f.speckle([PLATE[1], PLATE[2]], .1)

    def heart(f):
        f.material(SPIKE[1:], grain=.6, fall=.5)
        for n, rows in (('front', ['..G..', '.GG..', '.G...', '.GG..', '..GG.', '...G.', '..GG.', '..G..']), ('back', ['...G.', '..GG.', '..G..', '.GG..', '.G...', '.GG..', '..G..', '..G..']),
                        ('left', ['.G...', '.GG..', '..G..', '..GG.', '...G.', '..GG.', '..G..', '.GG..']), ('right', ['..G..', '..GG.', '...G.', '..GG.', '..G..', '.GG..', '.G...', '.G...'])):
            f.stamp(n, 1, 3, rows, {'G': GLOW}, glow='G')
    crystal.cube((-4, 12, -4), (8, 14, 8), heart)
    for y, h, w in ((26, 5, 6), (31, 4, 4), (35, 4, 2)):
        crystal.cube((-w / 2, y - .1, -w / 2), (w, h, w), ice if w > 2 else lambda f: f.material(SPIKE[3:], grain=.4))
    for y, h, w in ((7, 5, 6), (3, 4, 4), (0, 3, 2)):
        crystal.cube((-w / 2, y + .1, -w / 2), (w, h, w), ice if w > 2 else lambda f: f.material(SPIKE[3:], grain=.4))
    for i, (x, z, y, h, rx, rz) in enumerate(((4, 1, 21, 8, 0, -34), (-4, -1, 17, 9, 0, 36), (1, -4, 23, 7, 32, 0), (-1, 4, 15, 8, -30, 0))):
        crystal.cube((x - 1, y, z - 1), (2, h, 2), ice, rot=(rx, 0, rz), pivot=(x, y, z))
    ring = root.bone('ring', (0, 19, 0), (10, 0, -6))

    def rune(f):
        f.material(FROST, grain=.7, fall=.5)
        f.stamp('front', 1, 1, ['g..g', '.gg.', '.gg.', 'g..g'], {'g': DIM}, glow='g').stamp('back', 1, 1, ['.gg.', 'g..g', 'g..g', '.gg.'], {'g': DIM}, glow='g')
    for i in range(4):
        plate = ring.bone(f'rune_{i}', (0, 19, 0), (0, i * 90, 0))
        plate.cube((-3, 16 + i % 2 * 2, -11), (6, 6, 1), rune, share='rune')
    a = r.anim('misc.idle', 8.0, True)
    a.wave('root', (0, 1.6, 0), channel='position', cycles=2)
    a.rot('crystal', (0, (0, 0, 0)), (8, (0, 360, 0))).rot('ring', (0, (0, 0, 0)), (8, (0, -720, 0)))
    for i in range(4):
        a.wave(f'rune_{i}', (0, 1.2, 0), phase=i / 4, channel='position', cycles=2)
    return r


# ------------------------------------------------------------------------------------------------------- ice fissure
def ice_fissure():
    """A crack that glows in the floor, and the cluster of ice that bursts out of it."""
    r = Rig('ice_fissure', 64, seed=103, visible=(1, 1))
    root = r.bone('root')
    crack = root.bone('crack', (0, 0, 0))

    def split(f):
        f.flat('#00000000')
        rows = ['................', '.......gg.......', '......g..g......', '..g...G...g.....', '...gg.G....gg...', '.....gGG.....g..', '......WGg.......', '...ggGWWg.......',
                '..g...GWWGgg....', '........WG..g...', '.......GGg...g..', '..g...gG..g.....', '...ggg.G...g....', '.......Gg.......', '........g.......', '................']
        f.stamp('top', 0, 0, rows, {'g': mix(PLATE[1], DIM, .5), 'G': DIM, 'W': GLOW}, glow='gGW')
    crack.cube((-8, .35, -8), (16, 0, 16), split)
    spikes = root.bone('spikes', (0, 0, 0))

    def shard(f):
        f.material(SPIKE, grain=.6, fall=1.8)
    for i, (x, z, h, w, rx, rz) in enumerate(((0, 0, 19, 4, 3, -4), (4, 2, 13, 3, -14, -22), (-4, 1, 14, 3, -8, 24), (1, -4, 11, 3, 24, -6), (-2, 5, 10, 2, -26, 8), (6, -3, 8, 2, 18, -34), (-6, -4, 8, 2, 20, 32))):
        low = round(h * .55)
        spikes.cube((x - w / 2, -1, z - w / 2), (w, low + 1, w), shard, rot=(rx, 0, rz), pivot=(x, 0, z))
        n = w - 1
        spikes.cube((x - n / 2, low - .1, z - n / 2), (n, h - low, n), lambda f: f.material(SPIKE[2:], grain=.5, fall=1.2), rot=(rx, 0, rz), pivot=(x, 0, z), inflate=-.1)
        if w > 2:
            spikes.cube((x - .5, h - .3, z - .5), (1, 3, 1), lambda f: f.material(SPIKE[3:], grain=.4), rot=(rx, 0, rz), pivot=(x, 0, z))
    a = r.anim('misc.crack', 1.2)
    a.scale('crack', (0, (.15, 1, .15)), (.25, (1, 1, 1)), (1.2, (1.1, 1, 1.1))).scale('spikes', (0, (0, 0, 0)), (1.2, (0, 0, 0)))
    a = r.anim('misc.rise', 1.1)
    a.scale('crack', (0, (1.1, 1, 1.1)), (.8, (1, 1, 1)), (1.1, (.1, 1, .1)))
    a.scale('spikes', (0, (.7, .05, .7)), (.1, (1.05, 1.15, 1.05)), (.2, (1, 1, 1)), (.8, (1, 1, 1)), (1.1, (.8, .02, .8)))
    return r


# ------------------------------------------------------------------------------------------------------------- Santa
# Wool and fur as a village dyer would make them: madder red, sheep white, boot black.
RED = ramp('#561b1b', '#7a2a27', '#93382f', n=5)
SHEEP = ramp('#a3a49f', '#cbcbc4', '#e3e2db', n=5)
SKIN = ramp('#8f624d', '#b2836a', '#c69a80', n=5)
BOOT = ramp('#16130f', '#2a231c', '#3d342a', n=5)
BUCKLE = ramp('#7d6330', '#a98a48', '#c9ac66', n=4)


def wool(pal, **kw):
    return lambda f: f.material(pal, grain=.7, fall=.8, streak=.35, **kw)


def sheep(f):
    f.material(SHEEP, grain=1.0, fall=.4)


def santa_claus():
    r = Rig('santa_claus', 128, seed=107, visible=(4, 4))
    root = r.bone('root')
    body = root.bone('body', (0, 10, 0))
    for s, sx in (('r', -1), ('l', 1)):
        m = sx > 0
        x = .5 + sx * 2.7
        leg = root.bone('leg_' + s, (x, 10, 0))
        leg.cube((x - 2.5, 0, -2.5), (5, 10, 5), wool(RED), mirror=m, share='leg')
        leg.cube((x - 2.5, 0, -2.5), (5, 5, 5), lambda f: f.material(BOOT, grain=.6, fall=.7).rows(0, 1, SHEEP[1:4]), mirror=m, share='boot', inflate=.18)
        leg.cube((x - 2.5, 0, -4.6), (5, 3, 2), lambda f: f.material(BOOT, grain=.6, fall=.7), mirror=m, share='toe', inflate=.14)

    def coat(f):
        f.material(RED, grain=.7, fall=.7, streak=.3)
        f.stamp('front', 5, 0, ['w'] * 13, {'w': SHEEP[2]}).stamp('front', 6, 0, ['w'] * 13, {'w': SHEEP[3]})
        for y in (3, 6):
            f.stamp('front', 4, y, ['b'], {'b': BUCKLE[1]})
    body.cube((-5.5, 10, -4), (12, 13, 8), coat)
    body.cube((-5, 11, -5), (11, 8, 2), lambda f: (f.material(RED, grain=.7, fall=.5, streak=.3), f.stamp('front', 5, 0, ['wW'] * 8, {'w': SHEEP[2], 'W': SHEEP[3]})))      # the belly
    body.cube((-5.5, 5.5, -4), (12, 5, 8), lambda f: (f.material(RED, grain=.7, fall=.6, streak=.4), f.rows(3, 5, SHEEP[1:4]), f.stamp('front', 5, 0, ['wW'] * 5, {'w': SHEEP[2], 'W': SHEEP[3]})), inflate=.4)
    body.cube((-5.5, 10.2, -4), (12, 2, 8), lambda f: f.material(BOOT, grain=.5, fall=.3), inflate=.55)
    body.cube((-5, 10.2, -5), (11, 2, 2), lambda f: f.material(BOOT, grain=.5, fall=.3), inflate=.45)
    body.cube((-1, 9.6, -5.9), (3, 3, 1), lambda f: f.plate(BUCKLE).stamp('front', 1, 1, ['k'], {'k': BOOT[1]}))
    body.cube((-6.5, 19.5, -4.5), (14, 4, 9), lambda f: (f.material(RED, grain=.7, fall=.5, streak=.3), f.rows(3, 4, SHEEP[1:4])), inflate=.1)                      # shoulder cape
    body.cube((-4, 22.6, -4), (9, 2, 8), sheep, inflate=.3)

    head = body.bone('head', (.5, 24, 0))

    def face(f):
        f.material(SKIN, grain=.55, fall=.4)
        f.stamp('front', 0, 3, ['.ww..ww.', '........'[:8], '.eb..be.', 'r......r'], {'w': SHEEP[3], 'e': '#d9d9d2', 'b': '#3f5468', 'r': mix(SKIN[2], '#a8584a', .5)})
        for n in ('left', 'right', 'back'):
            a = getattr(f, n)
            keep = range(a.shape[1]) if n == 'back' else range(3, a.shape[1]) if n == 'left' else range(0, a.shape[1] - 3)
            for y in range(1, a.shape[0]):
                for x in keep:
                    a[y, x] = f.pick(SHEEP[1:4])
    head.cube((-3.5, 24, -4), (8, 9, 8), face)
    head.cube((-.5, 26, -6), (2, 3, 2), lambda f: f.material([mix(c, C('#a8584a'), .3) for c in SKIN[1:]], grain=.4, fall=.5))
    head.cube((-4, 17.5, -5.2), (9, 9, 3), lambda f: f.material(SHEEP, grain=.9, fall=.7, streak=.8).tatter(4))
    head.cube((-2.5, 16, -5.6), (6, 9, 1), lambda f: f.material(SHEEP[1:], grain=.9, fall=.6, streak=.8).tatter(3))
    head.cube((-3.5, 25, -6), (3, 2, 1), lambda f: f.material(SHEEP[2:], grain=.7), rot=(0, 0, 12), pivot=(-.5, 26, -5.5), share='tash')
    head.cube((1.5, 25, -6), (3, 2, 1), lambda f: f.material(SHEEP[2:], grain=.7), rot=(0, 0, -12), pivot=(1.5, 26, -5.5), share='tash', mirror=True)
    head.cube((-4, 31.5, -4.5), (9, 3, 9), sheep, inflate=.3)
    head.cube((-3.5, 34.6, -4), (8, 3, 8), wool(RED))
    tip = head.bone('hat_tip', (.5, 37, 0), (-8, 0, 24))
    tip.cube((-2.5, 36.6, -3), (6, 4, 6), wool(RED))
    tail = tip.bone('hat_tail', (.5, 40, 0), (-6, 0, 46))
    tail.cube((-1, 39.6, -1.5), (3, 5, 3), wool(RED))
    tail.cube((-1.5, 44, -2), (4, 4, 4), sheep, inflate=-.3)

    for s, sx in (('r', -1), ('l', 1)):
        m = sx > 0
        x = .5 + sx * 7.8
        arm = body.bone('arm_' + s, (.5 + sx * 7, 21.5, 0))
        arm.cube((x - 2, 12, -2), (4, 11, 4), wool(RED), mirror=m, share='arm', inflate=.25)
        arm.cube((x - 2, 11.6, -2), (4, 2, 4), sheep, mirror=m, share='cuff', inflate=.7)
        arm.cube((x - 2, 9, -2), (4, 3, 4), lambda f: f.material(ramp('#1f3324', '#2f4a33', '#3f5f42', n=4), grain=.6, fall=.4), mirror=m, share='mitten')

    a = r.anim('misc.idle', 4.0, True)
    a.wave('body', (.8, 0, 0)).wave('head', (1.5, 2, 0), phase=.2).wave('arm_r', (1.5, 0, 1.2), base=(0, 0, 4)).wave('arm_l', (1.5, 0, 1.2), base=(0, 0, -4), phase=.1).wave('hat_tail', (0, 0, 4), phase=.3)
    # In the ice: arms wrapped round himself, shivering, looking up now and then.
    a = r.anim('misc.captive', 6.0, True)
    a.wave('body', (0, .9, .5), base=(6, 0, 0), cycles=24, steps=4)
    a.rot('head', (0, (14, 0, 0)), (2.6, (16, 6, 0)), (3.2, (-8, -10, 0)), (4.6, (-10, 8, 0)), (5.2, (14, 0, 0)), (6, (14, 0, 0)))
    a.rot('arm_r', (0, (-58, -42, 0)), (6, (-58, -42, 0))).rot('arm_l', (0, (-50, 42, 0)), (6, (-50, 42, 0)))
    a = r.anim('misc.wave', 2.2)
    a.rot('arm_r', (0, (0, 0, 4)), (.35, (-172, 0, 24)), (.65, (-172, 0, 2)), (.95, (-172, 0, 30)), (1.25, (-172, 0, 2)), (1.55, (-172, 0, 26)), (1.8, (-160, 0, 14)), (2.2, (0, 0, 4)))
    a.rot('head', (0, (0, 0, 0)), (.35, (-6, 0, 6)), (1.7, (-6, 0, 6)), (2.2, (0, 0, 0))).rot('body', (0, (0, 0, 0)), (.35, (-3, 0, 3)), (1.7, (-3, 0, 3)), (2.2, (0, 0, 0)))
    a = r.anim('misc.give', 1.6)
    a.rot('arm_r', (0, (0, 0, 4)), (.35, (-20, 0, 10)), (.6, (-84, -8, 0)), (1.2, (-80, -8, 0)), (1.6, (0, 0, 4))).rot('arm_l', (0, (0, 0, -4)), (.35, (-20, 0, -10)), (.6, (-84, 8, 0)), (1.2, (-80, 8, 0)), (1.6, (0, 0, -4)))
    a.rot('body', (0, (0, 0, 0)), (.35, (-4, 0, 0)), (.6, (9, 0, 0)), (1.2, (8, 0, 0)), (1.6, (0, 0, 0)))
    return r


# ------------------------------------------------------------------------------------------------------------- elves
COATS = (ramp('#22351f', '#35502f', '#48683d', n=5), RED, ramp('#25384d', '#365270', '#4c6c8a', n=5), ramp('#3a241b', '#57382a', '#714c39', n=5))


def workshop_elf(coat=0):
    """Knee-high to a villager, with a villager's nose. Three coats: spruce green, madder red, slate blue; a fourth, brown with an apron, belongs to Nettie Nougat."""
    r = Rig('workshop_elf', 64, seed=109, visible=(2, 2))
    cloth, trim = COATS[coat], (BUCKLE, SHEEP, BUCKLE, SHEEP)[coat]
    hose = ramp('#8f8d84', '#bdbab0', n=4)
    apron = ramp('#4a3320', '#66492f', '#7d5c3e', n=4)
    root = r.bone('root')
    body = root.bone('body', (0, 6, 0))
    for s, sx in (('r', -1), ('l', 1)):
        m = sx > 0
        leg = root.bone('leg_' + s, (sx * 1.6, 6, 0))

        def stocking(f):
            f.material(hose, grain=.5, fall=.5)
            for y in (0, 2, 4):
                f.rows(y, y + 1, cloth[2:4])
        leg.cube((sx * 1.6 - 1.5, 0, -1.5), (3, 6, 3), stocking, mirror=m, share='leg')
        leg.cube((sx * 1.6 - 1.5, 0, -3), (3, 2, 5), lambda f: f.material(apron, grain=.5, fall=.5), mirror=m, share='shoe', inflate=.15)
        leg.cube((sx * 1.6 - .5, 1.2, -4.4), (1, 2, 1), lambda f: f.material(apron, grain=.5), mirror=m, share='curl')

    def tunic(f):
        f.material(cloth, grain=.7, fall=.7, streak=.3)
        f.rows(5, 6, apron[:2]).stamp('front', 3, 5, ['b'], {'b': BUCKLE[2]})
        if coat == 3:
            f.stamp('front', 1, 1, ['.aba.', 'aabaa', 'baaab', 'aabaa', '.....', 'aaaaa'], {'a': '#cdbfa2', 'b': '#bfb093'})
    body.cube((-3.5, 6, -2), (7, 7, 4), tunic)
    body.cube((-3.5, 4, -2), (7, 3, 4), lambda f: f.material(cloth, grain=.7, fall=.5, streak=.4).tatter(2, edge=trim[1:]), inflate=.35)
    body.cube((-4, 11.4, -2.5), (8, 2, 5), lambda f: f.material(cloth[1:], grain=.6).tatter(1, edge=trim[1:]), inflate=.2)
    head = body.bone('head', (0, 13, 0))

    def face(f):
        f.material(SKIN, grain=.5, fall=.4)
        f.stamp('front', 0, 1, ['hhhhhhh', 'h.....h', '.kk.kk.', '.eg.ge.'], {'h': '#5b4330', 'k': '#5b4330', 'e': '#d9d9d2', 'g': '#4b6a45'})
        for n in ('left', 'right', 'back'):
            f.rows(0, 4 if n == 'back' else 3, ['#5b4330', '#4c3726', '#6a4f3a'], faces=(n,))
    head.cube((-3.5, 13, -3), (7, 7, 6), face)
    head.cube((-1, 13.6, -5), (2, 3, 2), lambda f: f.material(SKIN[1:], grain=.4, fall=.6))
    for s, sx in (('r', -1), ('l', 1)):
        ear = head.bone('ear_' + s, (sx * 3.4, 16, .5), (0, sx * 24, sx * 16))
        ear.cube((3.4 if sx > 0 else -6.4, 15, 0), (3, 2, 1), lambda f: f.material(SKIN, grain=.5), mirror=sx > 0, share='ear')
        ear.cube((6.2 if sx > 0 else -8.2, 15.6, 0), (2, 1, 1), lambda f: f.material(SKIN, grain=.5), mirror=sx > 0, share='eartip', inflate=-.1)
        arm = body.bone('arm_' + s, (sx * 4.5, 12, 0))
        arm.cube((3.5 if sx > 0 else -5.5, 6, -1), (2, 7, 2), lambda f: (f.material(cloth, grain=.7, fall=.6, streak=.3), f.rows(5, 7, SKIN[1:4])), mirror=sx > 0, share='arm', inflate=.2)
    hat = head.bone('hat', (0, 19, 0))
    hat.cube((-3.5, 18.6, -3), (7, 2, 6), lambda f: f.material(trim if coat in (1, 3) else cloth[2:], grain=.8), inflate=.45)
    hat.cube((-2.5, 20.8, -2), (5, 3, 4), wool(cloth))
    tip = hat.bone('hat_tip', (0, 23.4, 0), (10, 0, -20))
    tip.cube((-1.5, 23.2, -1), (3, 3, 2), wool(cloth))
    end = tip.bone('hat_end', (0, 26, 0), (14, 0, -34))
    end.cube((-.5, 25.8, -.5), (1, 3, 1), wool(cloth))
    end.cube((-1, 28.4, -1), (2, 2, 2), lambda f: f.plate(BUCKLE), inflate=-.1)
    a = r.anim('misc.idle', 3.0, True)
    a.wave('body', (1, 0, 0)).wave('head', (1.5, 3, 2), phase=.2).wave('arm_r', (2, 0, 2), base=(0, 0, 3)).wave('arm_l', (2, 0, 2), base=(0, 0, -3), phase=.1).wave('hat_end', (0, 0, 7), phase=.3)
    a = r.anim('misc.wave', 1.6)
    a.rot('arm_r', (0, (0, 0, 3)), (.2, (-170, 0, 26)), (.45, (-170, 0, 0)), (.7, (-170, 0, 30)), (.95, (-170, 0, 0)), (1.2, (-170, 0, 24)), (1.6, (0, 0, 3)))
    a.pos('root', (0, (0, 0, 0)), (.2, (0, 1.2, 0)), (.35, (0, 0, 0)), (.55, (0, 1.2, 0)), (.7, (0, 0, 0)), (1.6, (0, 0, 0)))
    return r


ALL = [frost_king, permafrost_pylon, ice_fissure, santa_claus, workshop_elf]
