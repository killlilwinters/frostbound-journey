"""Outpost garrison and labyrinth guardians: frost pillager, frost brute, undead ice men, labyrinth warden."""
from legion import EYE, FROSTSKIN, ICE, RIME, biped, biped_anims
from riglib import C, Rig, mix, ramp

IRON = ramp('#14171e', '#2c323d', '#59626f', n=5)
FUR = ramp('#7b7f86', '#b9bec4', '#eef1f4', n=5)
LEATHER = ramp('#2b1c14', '#4b3122', '#6b4a33', n=5)


def fur(f):
    f.material(FUR, grain=1.1, fall=.6, streak=.7)
    f.tatter(1, edge=FUR[3:])


# -------------------------------------------------------------------------------------------------- frost pillager
def frost_pillager():
    r = Rig('frost_pillager', 64, seed=71)
    skin = ramp('#6c7f88', '#93a7ae', '#b9c9cd', n=4)
    coat = ramp('#1a1f2b', '#2d3546', '#465168', n=5)
    b = biped(r)

    def face(f):
        f.material(skin, grain=.5, fall=.5)
        f.stamp('front', 0, 2, [
            'kk....kk',
            '.kkkkkk.',
            '.WcnnWc.'.replace('Wc', 'Wc', 1),
            'BBB..BBB',
            '.BBssBB.',
            '........',
            '.kkkkkk.'],
            {'k': '#2a333a', 'W': '#f1ffff', 'c': '#53dcf7', 'n': skin[1], 'B': '#2a62b0', 's': skin[0]}, glow='Wc')
        f.stamp('right', 5, 5, ['BBB'], {'B': '#2a62b0'}).stamp('left', 0, 5, ['BBB'], {'B': '#2a62b0'})
    b['head'].cube((-4, 24, -4), (8, 10, 8), face)
    b['head'].cube((-1, 24.6, -6), (2, 4, 2), lambda f: f.material(skin[1:], grain=.4))

    def helm(f):
        f.plate(IRON, rivet='#6fd4ee')
        f.bottom[:] = 0
        f.front[-1, 1:7] = 0
        f.stamp('front', 3, 0, ['ii', 'ii', 'ii'], {'i': IRON[4]})
    b['head'].cube((-4, 31, -4), (8, 4, 8), helm, inflate=.55)
    b['head'].cube((-.5, 28, -4.9), (1, 3, 1), lambda f: f.plate(IRON))                      # nasal bar
    b['head'].cube((-4, 31, -4), (8, 1, 8), lambda f: (fur(f)), inflate=.8)
    for s, sx in (('r', -1), ('l', 1)):
        m = sx > 0
        h = b['head'].bone('horn_' + s, (sx * 4.5, 33, 0), (0, 0, -sx * 12))

        def horn(f):
            f.material(ICE, grain=.5, fall=1.4)
        h.cube((4 if m else -7, 31.8, -1), (3, 2, 2), horn, mirror=m, share='h1')
        h.cube((6 if m else -8, 33, -1), (2, 4, 2), horn, mirror=m, share='h2')
        h.cube((6 if m else -7, 37, -.5), (1, 3, 1), lambda f: f.material(ICE[2:], grain=.3, fall=1), mirror=m, share='h3')

    def body(f):
        f.material(coat, grain=.6, fall=.6)
        f.stamp('front', 3, 0, ['ff'] * 12, {'f': FUR[2]})
        f.rows(8, 10, LEATHER[1:4])
        f.stamp('front', 3, 8, ['gg', 'gg'], {'g': '#7ddcf2'})
        for y in (2, 5):
            f.stamp('front', 1, y, ['ii..ii'], {'i': IRON[4]})
        f.stamp('back', 2, 2, ['..ii..', 'i.ii.i', '.iiii.', 'iiiiii', '.iiii.', 'i.ii.i'], {'i': '#8fdcf0'})   # snowflake crest
    b['body'].cube((-4, 12, -2), (8, 12, 4), body, inflate=.3)
    collar = b['body'].bone('collar', (0, 23, 0))
    collar.cube((-5, 21.6, -3), (10, 3, 6), fur, inflate=.2)

    def skirt(f):
        f.material(coat, grain=.6, fall=.9, streak=.3)
        f.rows(6, 9, FUR[1:4])
        f.front[:, 4:5] = 0
        f.tatter(1)
    b['body'].cube((-4, 4, -2.5), (8, 9, 5), skirt, inflate=.5)
    quiver = b['body'].bone('quiver', (0, 20, 3), (0, 0, 24))
    quiver.cube((-1.5, 13, 2.6), (3, 9, 3), lambda f: f.material(LEATHER, grain=.6).rows(1, 2, ['#7ddcf2']))
    quiver.cube((-1, 22, 3.1), (2, 2, 2), lambda f: f.flat('#8df1ff').glow_all())
    for s, sx in (('r', -1), ('l', 1)):
        m = sx > 0

        def arm(f):
            f.material(coat, grain=.6, fall=.7)
            f.rows(7, 9, FUR[1:4])
            f.rows(9, 12, LEATHER)
        b['arm_' + s].cube((4 if m else -8, 12, -2), (4, 12, 4), arm, mirror=m, share='arm', inflate=.12)

        def pad(f):
            f.plate(IRON, rivet='#6fd4ee')
        b['arm_' + s].cube((3.8 if m else -8.8, 21.4, -2.5), (5, 3, 5), pad, mirror=m, share='pad', inflate=.1)
        b['arm_' + s].cube((6 if m else -7, 24.6, -.5), (1, 2, 1), lambda f: f.material(ICE[1:], grain=.4), mirror=m, share='stud')

        def leg(f):
            f.material(ramp('#20242c', '#363d49', n=4), grain=.5)
            f.rows(5, 6, FUR[1:4])
            f.rows(6, 12, LEATHER[:4])
            f.front[8, 1:3] = C(IRON[4])
        b['leg_' + s].cube((0 if m else -4, 0, -2), (4, 12, 4), leg, mirror=m, share='leg')
    # War horn on the belt
    hornb = b['body'].bone('war_horn', (4.4, 12, 0), (0, 0, 18))
    hornb.cube((4.4, 8.5, -1), (2, 4, 2), lambda f: f.material(RIME, grain=.5).rows(0, 1, ['#8a6a2a']))
    hornb.cube((4.5, 6.5, -2.2), (2, 2, 2), lambda f: f.material(RIME, grain=.5).rows(1, 2, ['#8a6a2a']))
    biped_anims(r)
    a = r.anim('misc.idle', 3.0, True)               # the repeater always at the ready
    a.wave('arm_r', (2, 0, 0), base=(-44, -20, 0)).wave('arm_l', (2, 0, 0), base=(-52, 42, 0))
    a.wave('body', (.5, 0, 0)).wave('head', (1.2, 0, 0), phase=.25)
    a = r.anim('attack.aim', 1.0, True)
    a.rot('arm_r', (0, (-86, -14, 0)), (1, (-86, -14, 0))).rot('arm_l', (0, (-82, 34, 0)), (1, (-82, 34, 0)))
    a = r.anim('attack.reload', 1.4)
    a.rot('arm_r', (0, (-50, -34, 0)), (1.4, (-50, -34, 0)))
    a.rot('arm_l', (0, (-54, 40, 0)), (.35, (-70, 40, 0)), (.7, (-46, 40, 0)), (1.05, (-70, 40, 0)), (1.4, (-54, 40, 0)))
    a = r.anim('misc.horn', 2.0)
    a.rot('arm_l', (0, (0, 0, 0)), (.3, (-128, 44, 0)), (1.7, (-128, 44, 0)), (2, (0, 0, 0)))
    a.rot('head', (0, (0, 0, 0)), (.3, (-22, 0, 0)), (1.7, (-22, 0, 0)), (2, (0, 0, 0)))
    return r


# ----------------------------------------------------------------------------------------------------- frost brute
def frost_brute():
    return brute(False)


def glacial_foreman():
    """The brute that holds the tempering wing: plates of ice all over him, which steam takes off, and an apron that was somebody else's."""
    return brute(True)


def brute(boss):
    r = Rig('glacial_foreman' if boss else 'frost_brute', 256 if boss else 128, seed=73, visible=(5, 5))
    hide = ramp('#2b4a5d', '#4a7790', '#7fb0c4', n=5)
    rock = ramp('#1b2735', '#33465a', '#5c7890', n=5)
    glow = {'c': '#58e2ff', 'W': '#eaffff'}
    root = r.bone('root')
    hips = root.bone('hips', (0, 16, 0))
    hips.cube((-7, 13, -4.5), (14, 6, 9), lambda f: f.material(IRON, grain=.5).rows(0, 2, LEATHER).stamp('front', 5, 1, ['cWWc', 'cWWc', '.cc.'], glow, glow='cW'))

    def loin(f):
        f.material(FUR, grain=1, fall=.9, streak=.8)
        f.tatter(4)
    hips.cube((-5, 5, -5.3), (10, 9, 1), loin)
    hips.cube((-5, 5, 4.3), (10, 9, 1), loin)
    torso = hips.bone('torso', (0, 18, 1))

    def chest(f):
        f.material(hide, grain=.8, fall=.8)
        # frozen muscle plates with glowing fissures
        f.stamp('front', 0, 1, [
            '....................',
            '..kkkkkkk..kkkkkkk..',
            '.k.......kk.......k.',
            '.k...c...kk....c..k.',
            '..k..cW..kk...Wc.k..',
            '...kkkcckkkkcckkk...',
            '......kc.WW.ck......',
            '.....k..cWWc..k.....',
            '.....k...cc...k.....',
            '......kkkkkkkk......'], {'k': hide[0], **glow}, glow='cW')
        f.stamp('back', 0, 2, ['...k......cc.....k..', '....k....cWc....k...', '.....k..cWc....k....', '......k.cc....k.....'],
                {'k': hide[0], **glow}, glow='cW')
        f.speckle([ICE[3], ICE[4]], .035)
    torso.cube((-10, 18, -6), (20, 15, 13), chest)

    def slab(f):
        f.material(rock, grain=.7, fall=.9)
        f.frost(RIME, .7, depth=3)
    torso.cube((-9, 30, 0), (18, 6, 8), slab)                      # hunched shoulder plate
    for x, y, z, w, h, rz, rx in ((-6, 35, 3, 3, 8, -10, 18), (0, 35, 4, 3, 11, 2, 24), (5, 35, 2, 2, 7, 14, 16), (-1.5, 30, 7, 2, 7, 0, 58)):
        torso.cube((x, y, z), (w, h, w), lambda f: f.material(ICE, grain=.6, fall=1.6), rot=(-rx, 0, rz), pivot=(x + w / 2, y, z + w / 2))
    head = torso.bone('head', (0, 31, -5))

    def face(f):
        f.material(hide, grain=.6, fall=.4)
        f.stamp('front', 0, 1, [
            'kkkkkkkkkk',
            '.kkk..kkk.',
            '.WWc..cWW.',
            '..k.kk.k..',
            '....kk....',
            '.kkkkkkkk.',
            '.tktktktk.'],
            {'k': hide[0], 't': '#e6f6fb', **glow}, glow='cW')
    head.cube((-5, 27, -13), (10, 9, 8), face)
    head.cube((-5, 33.5, -13), (10, 3, 8), lambda f: f.plate(IRON, rivet='#6fd4ee'), inflate=.35)
    for s, sx in (('r', -1), ('l', 1)):
        m = sx > 0
        head.cube((3 if m else -4, 26, -14.2), (1, 4, 1), lambda f: f.material(RIME, grain=.3), mirror=m, share='tusk')
        h = head.bone('horn_' + s, (sx * 5, 35, -9), (0, 0, -sx * 20))
        h.cube((5 if m else -9, 33.5, -10.5), (4, 3, 3), lambda f: f.material(ICE, grain=.6), mirror=m, share='h1')
        h.cube((7 if m else -9, 36, -10), (2, 6, 2), lambda f: f.material(ICE[1:], grain=.5, fall=1.4), mirror=m, share='h2')
        arm = torso.bone('arm_' + s, (sx * 10, 31, 0))

        def upper(f):
            f.material(hide, grain=.8, fall=.6)
        arm.cube((9.5 if m else -16.5, 18.7, -3.5), (7, 14, 7), upper, mirror=m, share='upper')
        arm.cube((8.7 if m else -17.7, 29.5, -4.5), (9, 5, 9), slab, mirror=m, share='pauldron')
        arm.cube((14 if m else -16, 34, -1), (2, 5, 2), lambda f: f.material(ICE, grain=.5, fall=1.5), mirror=m, share='pspike')
        fore = arm.bone('fore_' + s, (sx * 13, 20, 0))

        def gaunt(f):
            f.material(IRON, grain=.5, fall=.5)
            f.rows(0, 2, FUR[1:])
            f.rows(5, 6, ['#58e2ff', '#2fa5cc'])
            f.rows(8, 11, hide)
        fore.cube((9 if m else -17, 8.5, -4), (8, 11, 8), gaunt, mirror=m, share='gaunt')
        leg = root.bone('leg_' + s, (sx * 4, 15, 0))

        def lg(f):
            f.material(hide, grain=.7, fall=.9)
            f.rows(8, 10, FUR[1:4])
            f.rows(10, 15, rock)
            f.bottom[:] = C(rock[0])
        leg.cube((sx * 4 - 3.5, 0, -3.5), (7, 15, 7), lg, mirror=m, share='leg')

    hammer = r.by_name['fore_r'].bone('hammer', (-13, 10, 0), (0, 0, 0))
    hammer.cube((-14, 9, -20), (2, 2, 28), lambda f: f.material(LEATHER, grain=.6))

    def block(f):
        f.material(ICE, grain=.9, fall=.7)
        for s in f.all():
            h, w = s.shape[:2]
            if h > 4 and w > 4:
                s[0, :] = s[-1, :] = C(IRON[2])
                s[:, 0] = s[:, -1] = C(IRON[3])
                s[h // 2, 1:-1] = [f.pick(ICE[3:]) for _ in range(w - 2)]
        f.speckle('#ffffff', .04)
    hammer.cube((-19, 4.5, -28), (12, 11, 9), block)
    for x, y in ((-17.5, 6), (-11, 6), (-17.5, 12), (-11, 12)):
        hammer.cube((x, y, -30.5), (2, 2, 3), lambda f: f.material(ICE[2:], grain=.4, fall=1), share='hspike')

    if boss:
        glacial(r, hips, torso, head)
    a = r.anim('misc.idle', 3.6, True)
    a.wave('torso', (1.8, 0, 0), base=(4, 0, 0)).wave('head', (-1.5, 0, 0), base=(-4, 0, 0), phase=.1)
    a.wave('arm_l', (2, 0, 1), base=(-6, 0, -8)).wave('arm_r', (1.5, 0, 0), base=(10, 0, 6), phase=.2)
    a.rot('hammer', (0, (14, 0, 0)), (3.6, (14, 0, 0)))
    a = r.anim('misc.sleep', 4.0, True)                             # he has sat down where he stood, and the hammer lies beside him
    a.pos('root', (0, (0, -11.5, 0)), (4, (0, -11.5, 0)))
    a.rot('leg_l', (0, (-85, -14, 0)), (4, (-85, -14, 0))).rot('leg_r', (0, (-85, 14, 0)), (4, (-85, 14, 0)))
    a.wave('torso', (2.2, 0, 0), base=(24, 0, 0)).wave('head', (2.5, 0, 0), base=(26, 0, 7), phase=.12)
    a.wave('arm_l', (-2.2, 0, 0), base=(-39, 0, -5)).wave('arm_r', (-2.2, 0, 0), base=(-39, 0, 5))
    a.rot('fore_l', (0, (-50, 0, 0)), (4, (-50, 0, 0))).rot('fore_r', (0, (-50, 0, 0)), (4, (-50, 0, 0)))
    a.rot('hammer', (0, (61, 0, 0)), (4, (61, 0, 0)))
    a = r.anim('attack.swing', .9)
    a.rot('torso', (0, (4, 0, 0)), (.35, (-4, 46, 0)), (.52, (16, -50, 0)), (.9, (4, 0, 0)))
    a.rot('arm_r', (0, (10, 0, 6)), (.35, (-40, 50, 62)), (.52, (-70, -40, 10)), (.9, (10, 0, 6)))
    a.rot('hammer', (0, (14, 0, 0)), (.35, (10, 0, 0)), (.52, (0, 0, 0)), (.9, (14, 0, 0)))
    a = r.anim('attack.slam', 1.3)
    a.rot('torso', (0, (4, 0, 0)), (.55, (-26, 0, 0)), (.72, (46, 0, 0)), (.95, (46, 0, 0)), (1.3, (4, 0, 0)))
    a.rot('arm_r', (0, (10, 0, 6)), (.55, (-172, 0, 6)), (.72, (-74, 0, 0)), (.95, (-74, 0, 0)), (1.3, (10, 0, 6)))
    a.rot('arm_l', (0, (-6, 0, -8)), (.55, (-168, 0, -6)), (.72, (-70, 26, 0)), (.95, (-70, 26, 0)), (1.3, (-6, 0, -8)))
    a.rot('hammer', (0, (14, 0, 0)), (.55, (-20, 0, 0)), (.72, (22, 0, 0)), (.95, (22, 0, 0)), (1.3, (14, 0, 0)))
    a = r.anim('attack.throw', 1.0)
    a.rot('arm_l', (0, (-6, 0, -8)), (.4, (-196, 0, -14)), (.56, (-50, 14, 0)), (1, (-6, 0, -8)))
    a.rot('torso', (0, (4, 0, 0)), (.4, (-18, -26, 0)), (.56, (26, 24, 0)), (1, (4, 0, 0)))
    if boss:
        a = r.anim('attack.frost_slam', 2.2)                        # he draws himself up, holds it, and brings down the whole hammer
        a.rot('torso', (0, (4, 0, 0)), (.7, (-32, 0, 0)), (1.2, (-36, 0, 0)), (1.35, (52, 0, 0)), (1.8, (52, 0, 0)), (2.2, (4, 0, 0)))
        a.rot('arm_r', (0, (10, 0, 6)), (.7, (-176, 0, 10)), (1.2, (-184, 0, 10)), (1.35, (-74, 0, 0)), (1.8, (-74, 0, 0)), (2.2, (10, 0, 6)))
        a.rot('arm_l', (0, (-6, 0, -8)), (.7, (-172, 0, -10)), (1.2, (-180, 0, -10)), (1.35, (-70, 26, 0)), (1.8, (-70, 26, 0)), (2.2, (-6, 0, -8)))
        a.rot('hammer', (0, (14, 0, 0)), (.7, (-24, 0, 0)), (1.35, (22, 0, 0)), (1.8, (22, 0, 0)), (2.2, (14, 0, 0)))
        a.pos('root', (0, (0, 0, 0)), (1.1, (0, 0, 0)), (1.24, (0, 5, 0)), (1.35, (0, 0, 0)), (2.2, (0, 0, 0)))
        a = r.anim('misc.stagger', 1.6)                                        # the steam has him
        a.rot('torso', (0, (4, 0, 0)), (.25, (-22, 18, 0)), (.6, (-14, -16, 0)), (1.0, (20, 8, 0)), (1.6, (4, 0, 0)))
        a.rot('arm_l', (0, (-6, 0, -8)), (.25, (-120, 40, 0)), (1.0, (-120, 40, 0)), (1.6, (-6, 0, -8)))
        a.rot('arm_r', (0, (10, 0, 6)), (.25, (-20, 0, 50)), (1.0, (0, 0, 24)), (1.6, (10, 0, 6)))
    return r


def glacial(r, hips, torso, head):
    """What only the foreman wears. The bones whose names begin with `ice_` come and go."""
    clear = ramp('#5f9fc4', '#97cfe6', '#d7f1f9', n=6)

    def plate(f):
        f.material(clear, grain=.7, fall=1.1, streak=.3)
        for s in f.all():
            if s.shape[0] > 3 and s.shape[1] > 3:
                s[0, :] = C(clear[5])
                s[-1, :] = C(clear[0])

    def apron(f):
        f.material(ramp('#33211a', '#4b3024', '#664636', n=5), grain=.6, fall=.8, streak=.3)
        f.speckle(['#7a4a2c', '#2a1712'], .05)
        f.tatter(2)
    hips.cube((-6.5, 3, -6.6), (13, 13, 1), apron)
    torso.cube((-5.5, 18, -7.2), (11, 9, 1), lambda f: (f.material(ramp('#33211a', '#4b3024', '#664636', n=5), grain=.6, fall=.5, streak=.3), f.stamp('front', 0, 0, ['b.........b'], {'b': '#c79b4b'})))
    a = torso.bone('ice_torso', (0, 26, 0))
    a.cube((-10.6, 25.5, -7.8), (9, 7, 4), plate, rot=(0, 0, 4), pivot=(-6, 29, -6))
    a.cube((1.6, 25.5, -7.8), (9, 7, 4), plate, rot=(0, 0, -4), pivot=(6, 29, -6))
    a.cube((-8, 19, 6.2), (16, 11, 2), plate)
    for x, y, h, rz in ((-8.5, 33, 9, 16), (6.5, 33, 10, -14), (-2.5, 35, 13, 5), (2, 35, 9, -6)):
        a.cube((x, y, 2.5), (3, h, 3), lambda f: f.material(clear, grain=.6, fall=1.4), rot=(-22, 0, -rz), pivot=(x + 1.5, y, 4))
    b = head.bone('ice_head', (0, 33, -9))
    b.cube((-5.5, 34.6, -13.6), (11, 4, 9), plate, inflate=.2)
    for x, h in ((-4.5, 4), (-1, 6), (2.5, 4)):
        b.cube((x, 38.4, -11.5), (2, h, 2), lambda f: f.material(clear, grain=.5, fall=1.4), share=f'crest{h}')
    for s, sx in (('r', -1), ('l', 1)):
        m = sx > 0
        c = r.by_name['arm_' + s].bone('ice_arm_' + s, (sx * 13, 31, 0))
        c.cube((8.2 if m else -19.2, 31, -5.5), (11, 6, 11), plate, mirror=m, share='iceshoulder')
        c.cube((15 if m else -18, 36.5, -4), (3, 7, 3), lambda f: f.material(clear, grain=.5, fall=1.4), mirror=m, share='icespike')
        c.cube((11 if m else -14, 36.8, 1), (3, 5, 3), lambda f: f.material(clear, grain=.5, fall=1.4), mirror=m, share='icespike2')
        d = r.by_name['leg_' + s].bone('ice_leg_' + s, (sx * 4, 8, 0))
        d.cube((sx * 4 - 3, 1, -5), (6, 9, 2), plate, mirror=m, share='iceshin')


# ------------------------------------------------------------------------------------------ crypt zombie / skeleton
CORRODED = ramp('#1f2529', '#3a4448', '#66737a', n=5)
VERDIGRIS = ['#3f6a66', '#558a80']


def corroded(f):
    f.plate(CORRODED)
    f.speckle(VERDIGRIS, .10)
    f.speckle(ICE[2:], .08)


def crypt_armour(r, b, thin):
    """Permafrost breastplate, one ruined pauldron, icicles jutting from the shoulders."""
    def cuirass(f):
        corroded(f)
        f.stamp('front', 2, 2, ['k..k', '.kk.', '.kk.', 'k..k'], {'k': CORRODED[0]})
        f.stamp('front', 5, 6, ['--', '.-'], {})
        f.bottom[:] = 0
        f.tatter(1, faces=('front', 'back'))
    b['body'].cube((-4, 15, -2), (8, 9, 4), cuirass, inflate=.5)
    sh = b['body'].bone('icicles', (0, 24, 0))
    for x, h, rz in ((-6.5, 5, -26), (-4.6, 3, -12), (4.2, 6, 16), (6.4, 3, 34)):
        sh.cube((x - .5, 23.6, -.5), (2, h, 2) if h > 4 else (1, h, 1), lambda f: f.material(ICE, grain=.5, fall=1.6), rot=(6, 0, rz), pivot=(x, 23, 0))
    b['arm_r'].cube((-9, 20.6, -2.5), (5, 4, 5), corroded, inflate=.05)

    def helm(f):
        corroded(f)
        f.bottom[:] = 0
        f.front[3:, 1:7] = 0
        f.front[3:, 3:5] = [[C(CORRODED[1])] * 2] * (f.h - 3)
        f.stamp('left', 2, 0, ['---', '.--', '..-'], {})
        f.stamp('top', 5, 2, ['--', '--.', '-'], {})
    b['head'].cube((-4, 26, -4), (8, 6, 8), helm, inflate=.55)
    b['head'].cube((-1, 32.4, -4), (1, 3, 1), lambda f: f.material(ICE, grain=.4, fall=1.5))
    b['head'].cube((1.5, 32.4, 0), (1, 4, 1), lambda f: f.material(ICE, grain=.4, fall=1.5))


def undead_iceman():
    r = Rig('undead_iceman', 64, seed=79)
    dead = ramp('#3a4b46', '#5f7770', '#86a096', n=5)
    rag = ramp('#2a2a33', '#43434f', '#5e6070', n=4)
    b = biped(r)

    def face(f):
        f.material(dead, grain=.9, fall=.7)
        f.speckle(ICE[2:], .12)
        f.stamp('front', 0, 3, ['kkk..kkk', 'kWc..cWk', 'kkk..kkk', '...kk...', '.tkttkt.'],
                {'k': '#141c1f', 'W': '#d9fbff', 'c': '#3bbfe0', 't': '#c9d8d6'}, glow='Wc')
    b['head'].cube((-4, 24, -4), (8, 8, 8), face)

    def torso(f):
        f.material(rag, grain=.8, fall=.6)
        f.stamp('front', 2, 9, ['dd.d', '.ddd'], {'d': dead[2]})
        f.speckle(ICE[2:], .08)
    b['body'].cube((-4, 12, -2), (8, 12, 4), torso)
    for s, sx in (('r', -1), ('l', 1)):
        m = sx > 0

        def arm(f):
            f.material(dead, grain=.9, fall=.7)
            f.rows(0, 4, rag, jitter=2)
            f.speckle(ICE[2:], .14, rows=(5, 12))
        b['arm_' + s].cube((4 if m else -8, 12, -2), (4, 12, 4), arm, mirror=m, share='arm')

        def leg(f):
            f.material(rag, grain=.8, fall=.8)
            f.rows(8, 12, dead[:4], jitter=0)
            f.speckle(ICE[2:], .12, rows=(6, 12))
        b['leg_' + s].cube((0 if m else -4, 0, -2), (4, 12, 4), leg, mirror=m, share='leg', inflate=-.02)
        b['leg_' + s].cube((0 if m else -4, 3, -2), (4, 4, 4), corroded, mirror=m, share='greave', inflate=.33 if m else .37)
    crypt_armour(r, b, False)
    biped_anims(r)
    a = r.anim('move.hunt', 1.2, True)
    a.wave('arm_r', (5, 0, 0), base=(-84, 0, 4)).wave('arm_l', (5, 0, 0), base=(-76, 0, -4), phase=.4)
    a.wave('head', (0, 0, 5), base=(0, 0, 4))
    a = r.anim('misc.lurk', 4.0, True)             # slumped in the dark, waiting
    a.rot('body', (0, (14, 0, 0)), (4, (14, 0, 0))).wave('head', (2, 0, 3), base=(34, 0, 8))
    a.rot('arm_r', (0, (-12, 0, 0)), (4, (-12, 0, 0))).rot('arm_l', (0, (-12, 0, 0)), (4, (-12, 0, 0)))
    return r


def undead_ice_archer():
    r = Rig('undead_ice_archer', 64, seed=83)
    bone = ramp('#5b6468', '#8b979b', '#bfcbcd', n=5)
    b = biped(r, arm_w=2, leg_w=2)

    def skull(f):
        f.material(bone, grain=.8, fall=.7)
        f.speckle(ICE[2:], .10)
        f.stamp('front', 0, 3, ['.kkkkkk.', '.kWkkWk.', '.kkkkkk.', '...kk...', '.t.tt.t.', '.kkkkkk.'][:5],
                {'k': '#161d21', 'W': '#5fe6ff', 't': '#3f4a4e'}, glow='W')
    b['head'].cube((-4, 24, -4), (8, 8, 8), skull)

    def ribs(f):
        f.material(bone, grain=.7, fall=.5)
        for s in f.sides():
            for y in (3, 5, 7):
                s[y, :] = 0
        f.front[:, 3:5] = [[C(bone[3])] * 2] * 12
        f.back[:, 3:5] = [[C(bone[2])] * 2] * 12
        for s in (f.front, f.back):
            s[8:10, 0:3] = 0
            s[8:10, 5:8] = 0
        f.right[8:10, :] = 0
        f.left[8:10, :] = 0
    b['body'].cube((-4, 12, -2), (8, 12, 4), ribs)

    def limb(f):
        f.material(bone, grain=.7, fall=.7)
        f.speckle(ICE[2:], .16)
    for s, sx in (('r', -1), ('l', 1)):
        m = sx > 0
        b['arm_' + s].cube((4.4 if m else -6.4, 12, -1), (2, 12, 2), limb, mirror=m, share='limb')
        b['leg_' + s].cube((sx * 2 - 1, 0, -1), (2, 12, 2), limb, mirror=m, share='limb')
        b['leg_' + s].cube((sx * 2 - 1.5, 2, -1.5), (3, 5, 3), corroded, mirror=m, share='greave', inflate=.1)
    crypt_armour(r, b, True)
    biped_anims(r)
    a = r.anim('attack.aim', 1.0, True)
    a.rot('arm_l', (0, (-92, 24, 0)), (1, (-92, 24, 0))).rot('arm_r', (0, (-88, -28, 0)), (1, (-88, -28, 0)))
    return r


# ------------------------------------------------------------------------------------------------ labyrinth warden
def warden(name, seed, steel, trim, cloth, crown, lit, eye, keyed):
    r = Rig(name, 128, seed=seed, visible=(4, 4))
    glow = {'W': eye, 'c': lit}
    root = r.bone('root')
    hips = root.bone('hips', (0, 18, 0))

    def plate(f):
        f.plate(steel)
        f.speckle(ICE[2:], .03)
    hips.cube((-5, 16, -3), (10, 5, 6), lambda f: (plate(f), f.rows(0, 1, trim[1:3]), f.stamp('front', 4, 1, ['cc', 'cc'], glow, glow='c')))

    def tabard(f):
        f.material(cloth, grain=.6, fall=.9, streak=.5)
        f.stamp('front', 1, 1, ['i..i', '.ii.', 'iiii', '.ii.', 'i..i'], {'i': trim[2]})
        f.front[:, 0] = f.front[:, -1] = C(trim[0])
        f.tatter(3)
    hips.cube((-3, 5, -4), (6, 12, 1), tabard)
    hips.cube((-4, 6, 3), (8, 11, 1), lambda f: f.material(cloth, grain=.6, fall=.9, streak=.5).tatter(4))
    torso = hips.bone('torso', (0, 20, 0))

    def cuirass(f):
        plate(f)
        f.stamp('front', 0, 1, [
            '..tttttttt..',
            '.t...ii...t.',
            '.t.i.ii.i.t.',
            '.t..iiii..t.',
            '..t.iWWi.t..',
            '..t.iWWi.t..',
            '...tiiiit...',
            '...ti..it...',
            '....tttt....'], {'t': trim[0], 'i': trim[2], 'W': eye}, glow='W')
        f.stamp('back', 2, 2, ['tttttttt', '.t....t.', '..t..t..', '...tt...'], {'t': trim[0]})
    torso.cube((-6, 20, -3.5), (12, 12, 7), cuirass)
    cape = torso.bone('cape', (0, 31, 4), (6, 0, 0))
    cape.cube((-6, 6, 4), (12, 25, 1), lambda f: f.material(cloth, grain=.7, fall=1.4, streak=.8).tatter(8, edge=crown[3:]))
    torso.cube((-6.5, 29.5, -4), (13, 3, 9), fur, inflate=.25)

    head = torso.bone('head', (0, 32, 0))

    def helm(f):
        plate(f)
        f.stamp('front', 0, 1, [
            'tttttttt',
            'kkkkkkkk',
            'kWWkkWWk',
            'kkkttkkk',
            '...tt...',
            '.k.tt.k.',
            '.k.tt.k.',
            '.k.tt.k.'], {'k': '#070a0e', 't': trim[1], 'W': eye}, glow='W')
        f.right[2:4, 5:] = f.left[2:4, :3] = C('#070a0e')
    head.cube((-4, 32.5, -4), (8, 10, 8), helm)
    head.cube((-4, 40, -4), (8, 2, 8), lambda f: f.plate(trim if len(trim) > 3 else steel), inflate=.4)
    for i, (x, z, h) in enumerate(((-4, -4.3, 5), (-1, -4.6, 8), (2.2, -4.3, 5), (3.4, 0, 4), (-4.4, 0, 4), (-1, 3.4, 5))):
        head.cube((x, 41.5, z), (2 if h > 4 else 1, h, 1), lambda f: f.material(crown, grain=.4, fall=1.7), rot=(-8 if z < 0 else 10, 0, x * 3), pivot=(x + .5, 42, z))
    for s, sx in (('r', -1), ('l', 1)):
        m = sx > 0
        arm = torso.bone('arm_' + s, (sx * 7.5, 30, 0))
        arm.cube((sx * 8.4 - 3.5, 28, -4), (7, 5, 8), lambda f: (f.plate(steel, rivet=lit), f.rows(4, 5, trim[1:3])), mirror=m, share='pauldron')
        arm.cube((sx * 9.6 - 1, 32.5, -1), (2, 6, 2), lambda f: f.material(crown, grain=.5, fall=1.6), mirror=m, share='spike')
        arm.cube((sx * 8 - 2, 18, -2), (4, 11, 4), lambda f: f.material(steel[:4], grain=.5), mirror=m, share='arm')
        arm.cube((sx * 8 - 2.5, 16.5, -2.5), (5, 7, 5), lambda f: (plate(f), f.rows(0, 1, trim[1:3])), mirror=m, share='gauntlet')
        leg = hips.bone('leg_' + s, (sx * 2.8, 17, 0))
        leg.cube((sx * 2.8 - 2.5, 7, -2.5), (5, 10, 5), lambda f: (plate(f), f.rows(8, 10, steel[:2])), mirror=m, share='thigh')
        leg.cube((sx * 2.8 - 2.5, 0, -2.5), (5, 7, 5), lambda f: (plate(f), f.rows(0, 1, trim[1:3])), mirror=m, share='greave', inflate=.3)
        leg.cube((sx * 2.8 - 2.5, 0, -5), (5, 3, 3), plate, mirror=m, share='foot')

    # Glacial greatsword
    sw = r.by_name['arm_r'].bone('greatsword', (-8, 18, 0), (0, 0, 0))
    sw.cube((-9, 17, -3), (2, 2, 9), lambda f: f.material(LEATHER, grain=.5))
    sw.cube((-9, 16.5, 5.6), (2, 3, 2), lambda f: f.plate(steel, rivet=lit))
    sw.cube((-9.5, 12.5, -5), (3, 11, 2), lambda f: f.plate(steel))

    def blade(f):
        f.material(ICE, grain=.7, fall=.3)
        for s, tip_right in ((f.right, True), (f.left, False)):
            h, w = s.shape[:2]
            s[0, :] = s[-1, :] = C('#ffffff')
            s[h // 2, :] = [f.pick(ICE[:2]) for _ in range(w)]
            for k in range(3):                             # tapered tip
                cols = range(w - 3 + k, w) if tip_right else range(0, 3 - k)
                for x in cols:
                    s[k, x] = 0
                    s[h - 1 - k, x] = 0
            for x in range(3, w - 4, 5):
                s[h // 2 - 1, x] = C(lit)
                f.lit['right' if tip_right else 'left'][h // 2 - 1, x] = True
        f.front[:] = 0
        f.top[-3:] = 0
        f.bottom[-3:] = 0
    sw.cube((-8.5, 14.5, -31), (1, 7, 26), blade)

    # The Vault Key hanging from the belt
    k = hips.bone('key', (4.5, 18, -3.4))
    key = ramp('#8a5a14', '#f0bd3f', '#fff0a8', n=4)
    if keyed:
        k.cube((3.5, 14.5, -4), (3, 3, 1), lambda f: f.plate(key).stamp('front', 1, 1, ['-'], {}).stamp('back', 1, 1, ['-'], {}).glow_all())
        k.cube((4.5, 9.5, -4), (1, 5, 1), lambda f: f.material(key, grain=.3).glow_all())
        k.cube((5.5, 9.8, -4), (2, 1, 1), lambda f: f.flat(key[2]).glow_all(), share='tooth')
        k.cube((5.5, 11.6, -4), (2, 1, 1), lambda f: f.flat(key[2]).glow_all(), share='tooth')

    a = r.anim('misc.idle', 4.0, True)
    a.wave('torso', (1.2, 0, 0)).wave('head', (1, 3, 0), phase=.1).wave('cape', (3, 0, 1), cycles=2).wave('key', (8, 0, 8), cycles=2)
    a.rot('arm_r', (0, (8, 0, 6)), (4, (8, 0, 6))).rot('greatsword', (0, (20, 0, 0)), (4, (20, 0, 0))).wave('arm_l', (2, 0, 1), base=(0, 0, -5))
    a = r.anim('attack.swing', .75)
    a.rot('torso', (0, (0, 0, 0)), (.26, (-6, 44, 0)), (.42, (14, -50, 0)), (.75, (0, 0, 0)))
    a.rot('arm_r', (0, (8, 0, 6)), (.26, (-60, 30, 68)), (.42, (-76, -44, 8)), (.75, (8, 0, 6)))
    a.rot('greatsword', (0, (20, 0, 0)), (.26, (0, 0, 0)), (.42, (-6, 0, 0)), (.75, (20, 0, 0)))
    a = r.anim('attack.slam', 1.1)
    a.rot('torso', (0, (0, 0, 0)), (.45, (-20, 0, 0)), (.6, (34, 0, 0)), (.8, (34, 0, 0)), (1.1, (0, 0, 0)))
    a.rot('arm_r', (0, (8, 0, 6)), (.45, (-176, 0, 0)), (.6, (-66, 0, 0)), (.8, (-66, 0, 0)), (1.1, (8, 0, 6)))
    a.rot('arm_l', (0, (0, 0, -5)), (.45, (-168, 0, 0)), (.6, (-62, 30, 0)), (.8, (-62, 30, 0)), (1.1, (0, 0, -5)))
    a.rot('greatsword', (0, (20, 0, 0)), (.45, (-30, 0, 0)), (.6, (20, 0, 0)), (.8, (20, 0, 0)), (1.1, (20, 0, 0)))
    a = r.anim('misc.roar', 1.6)
    a.rot('arm_r', (0, (8, 0, 6)), (.4, (-20, 0, 60)), (1.2, (-20, 0, 64)), (1.6, (8, 0, 6)))
    a.rot('arm_l', (0, (0, 0, -5)), (.4, (-20, 0, -60)), (1.2, (-20, 0, -64)), (1.6, (0, 0, -5)))
    a.rot('head', (0, (0, 0, 0)), (.4, (-26, 0, 0)), (1.2, (-24, 0, 0)), (1.6, (0, 0, 0)))
    return r


def labyrinth_warden():
    return warden('labyrinth_warden', 89, ramp('#10151c', '#283341', '#4d6073', '#8aa5b8', n=6), ramp('#1f7d9c', '#53cfec', '#d4faff', n=4), ramp('#10202f', '#1d3850', '#2f5a78', n=5),
                  ICE, '#53e3ff', '#f2ffff', True)


def gilded_warden():
    """The same order of knights, long before the ice had them: the one who keeps the crypt beneath the abbey. Old gold, dark red cloth, and a light like a candle's."""
    gold = ramp('#2e2110', '#5d4620', '#8f6f36', '#c2a260', n=6)
    return warden('gilded_warden', 97, gold, ramp('#5e1c24', '#93343a', '#c98a7c', n=4), ramp('#1f0d12', '#43161f', '#6b2a34', n=5),
                  ramp('#6d5226', '#a98545', '#d2b472', '#efdcaa', n=5), '#ffc36a', '#fff0c8', False)


# ------------------------------------------------------------------------------------------------------ tallow mimic
def tallow_mimic():
    """A stump of candle wax that is not one. Asleep it has drawn in its arms and shut its eyes; three candles burn on its head either way."""
    r = Rig('tallow_mimic', 64, seed=103, visible=(3, 3))
    wax = ramp('#a88552', '#cdac74', '#e6cf9f', '#f5e8c8', n=6)
    dark = ramp('#2a1a10', '#4a2f1a', n=3)
    root = r.bone('root')
    body = root.bone('body', (0, 0, 0))

    def runs(f):
        f.material(wax, grain=.45, fall=.7, streak=.8)
        f.tatter(1)

    def face(f):
        runs(f)
        f.stamp('front', 2, 4, [
            '.kk....kk.',
            'kook..kook',
            '.kk....kk.',
            '..........',
            '...kkkk...',
            '..kk..kk..'], {'k': dark[1], 'o': '#ffb54a'}, glow='o')
    body.cube((-7, 0, -6), (14, 12, 12), face)
    body.cube((-6, 11.6, -5), (12, 3, 10), lambda f: runs(f))
    body.cube((-8, 0, -7), (16, 2, 14), lambda f: f.material(wax[1:4], grain=.4, fall=.3))                       # what has run down and set
    head = body.bone('candles', (0, 14, 0))
    for i, (x, z, h) in enumerate(((-4, -2, 5), (1, -3, 7), (0, 2, 4))):
        head.cube((x, 14, z), (3, h, 3), lambda f: f.material(wax[2:], grain=.3, fall=.9, streak=.6))
        head.cube((x + 1, 14 + h, z + 1), (1, 1, 1), lambda f: f.flat(dark[0]))
        head.cube((x + .5, 14.6 + h, z + .5), (2, 3, 2), lambda f: f.material(ramp('#ff9a2e', '#ffd268', '#fff4c8', n=4), grain=.3, fall=-1.2).glow_all())
    for s, sx in (('r', -1), ('l', 1)):
        m = sx > 0
        arm = body.bone('arm_' + s, (sx * 7, 9, 0))
        arm.cube((sx * 9 - 2, 2, -2.5), (4, 9, 5), runs, mirror=m, share='arm', inflate=-.03)
        arm.cube((sx * 9 - 2.5, -.5, -3), (5, 4, 6), lambda f: f.material(wax[1:5], grain=.5, fall=.5), mirror=m, share='fist')
    a = r.anim('misc.idle', 3.0, True)
    a.wave('body', (0, 0, 1.5)).wave('arm_r', (4, 0, 2), base=(0, 0, 6)).wave('arm_l', (4, 0, 2), phase=.5, base=(0, 0, -6))
    a = r.anim('move.walk', .9, True)
    a.wave('body', (3, 0, 7)).wave('arm_r', (24, 0, 0), base=(0, 0, 8)).wave('arm_l', (24, 0, 0), phase=.5, base=(0, 0, -8))
    a = r.anim('misc.lurk', 4.0, True)
    a.rot('arm_r', (0, (0, 0, 0)), (4, (0, 0, 0))).pos('arm_r', (0, (5, -2, 0)), (4, (5, -2, 0))).pos('arm_l', (0, (-5, -2, 0)), (4, (-5, -2, 0))).pos('body', (0, (0, -2.5, 0)), (4, (0, -2.5, 0)))
    a = r.anim('attack.swing', .7)
    a.rot('body', (0, (0, 0, 0)), (.25, (-14, 0, 0)), (.42, (22, 0, 0)), (.7, (0, 0, 0)))
    a.rot('arm_r', (0, (0, 0, 6)), (.25, (-150, 0, 10)), (.42, (-50, 0, 0)), (.7, (0, 0, 6))).rot('arm_l', (0, (0, 0, -6)), (.25, (-150, 0, -10)), (.42, (-50, 0, 0)), (.7, (0, 0, -6)))
    return r


ALL = [frost_pillager, frost_brute, glacial_foreman, undead_iceman, undead_ice_archer, labyrinth_warden, gilded_warden, tallow_mimic]
