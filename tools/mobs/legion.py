"""The Ice Legion of the open Overworld: ice walker, ice archer, frost wraith, snowball goblin."""
from riglib import C, Rig, mix, ramp

ICE = ramp('#4a86a8', '#8fc9e2', '#e2f7ff', n=5)
RIME = ramp('#a9c4cf', '#d7e8ee', '#ffffff', n=4)
FROSTSKIN = ramp('#24413f', '#3f625d', '#5b8179', n=5)
EYE = {'W': '#f2ffff', 'c': '#5fe6ff', 'd': '#1fa9d6'}


def biped(r, arm_w=4, leg_w=4, y=12, h=12, shoulder=5, hip=2):
    """Vanilla-proportioned humanoid skeleton. Returns a dict of bones."""
    root = r.bone('root')
    body = root.bone('body', (0, y, 0))
    top = y + h
    b = dict(root=root, body=body, head=body.bone('head', (0, top, 0)))
    for s, sx in (('r', -1), ('l', 1)):
        b['arm_' + s] = body.bone('arm_' + s, (sx * shoulder, top - 2, 0))
        b['leg_' + s] = root.bone('leg_' + s, (sx * hip, y, 0))
        b['hand_' + s] = b['arm_' + s].bone('hand_item_' + s, (sx * (shoulder + arm_w / 2 - 1), top - 11, -1))
    return b


def biped_anims(r, breathe=1.2):
    a = r.anim('misc.idle', 3.0, True)
    a.wave('arm_r', (1.5, 0, 1.5), base=(0, 0, 2)).wave('arm_l', (-1.5, 0, -1.5), base=(0, 0, -2), phase=.1)
    a.wave('body', (breathe * .4, 0, 0)).wave('head', (breathe, 0, 0), phase=.25)
    a = r.anim('attack.swing', 0.5)
    a.rot('arm_r', (0, (0, 0, 0)), (.14, (-125, 0, 28)), (.27, (-35, -28, -10)), (.5, (0, 0, 0)))
    a.rot('arm_l', (0, (0, 0, 0)), (.14, (24, 0, 0)), (.27, (-18, 0, 0)), (.5, (0, 0, 0)))
    a.rot('body', (0, (0, 0, 0)), (.14, (-4, 18, 0)), (.27, (12, -22, 0)), (.5, (0, 0, 0)))


# ----------------------------------------------------------------------------------------------------- ice walker
def ice_walker():
    r = Rig('ice_walker', 64, seed=53)
    cloak = ramp('#7fa6ab', '#b4d0d2', '#ecf7f8', n=5)
    under = ramp('#1f5f62', '#2f8583', '#58aca3', n=4)
    pants = ramp('#2a2358', '#3d347d', '#5a4fa6', n=5)
    b = biped(r)

    def skull(f):
        f.material(FROSTSKIN, grain=.8, fall=.8)
        f.speckle([ICE[2], ICE[3]], .05)
        f.stamp('front', 0, 3, ['kddkkddk', 'dWWddWWd', 'dccddccd', '..k..k..', '.kkkkkk.'],
                {'k': '#122423', 'd': '#1a3331', **{k: EYE[k] for k in 'Wc'}}, glow='Wc')
    b['head'].cube((-4, 24, -4), (8, 8, 8), skull)

    def hood(f):
        f.material(cloak, grain=.9, fall=.7, streak=.3)
        f.bottom[:] = 0
        f.front[2:, 1:7] = 0
        f.front[1, 2:6] = 0
        for x in (0, 7):
            f.front[7, x] = 0
        f.tatter(2, faces=('right', 'left', 'back'), edge=ICE[3:])
    b['head'].cube((-4, 24, -4), (8, 8, 8), hood, inflate=.7)
    # Icicles hanging from the hood's brim
    b['head'].cube((-3, 29.4, -5), (6, 3, 0), lambda f: f.flat('#00000000').stamp('front', 0, 0, ['i.iI.i', 'I..i..', 'i.....'], {'i': ICE[3], 'I': ICE[4]})
                   .stamp('back', 0, 0, ['i.iI.i', 'I..i..', 'i.....'], {'i': ICE[2], 'I': ICE[3]}))

    def torso(f):
        f.material(under, grain=.8, fall=.8)
        f.speckle([ICE[2], ICE[4]], .06)
        f.rows(10, 12, pants[:2])
        f.stamp('front', 2, 4, ['.kk.', 'k..k', '.kk.', 'k..k'], {'k': '#174a4c'})
    b['body'].cube((-4, 12, -2), (8, 12, 4), torso)

    def drape(f):
        f.material(cloak, grain=.9, fall=.9, streak=.5)
        f.bottom[:] = 0
        f.front[4:, 3:5] = 0
        f.front[6:, 2:6] = 0
        f.tatter(5, edge=ICE[3:])
    b['body'].cube((-4, 12, -2), (8, 12, 4), drape, inflate=.55)
    cape = b['body'].bone('cape', (0, 24, 2.6), (5, 0, 0))
    cape.cube((-5, 6, 2.7), (10, 18, 1), lambda f: f.material(cloak, grain=.9, fall=1.4, streak=.8).tatter(8, edge=ICE[3:]))

    def arm(f):
        f.material(FROSTSKIN, grain=.8, fall=.7)
        f.rows(9, 12, ICE[1:4], jitter=0)
        f.speckle([ICE[2], ICE[4]], .10, rows=(4, 12))

    def sleeve(f):
        f.material(cloak, grain=.9, fall=.9, streak=.5)
        f.bottom[:] = 0
        f.tatter(3, edge=ICE[3:])
    for s, sx in (('r', -1), ('l', 1)):
        m = sx > 0
        b['arm_' + s].cube((4 if m else -8, 12, -2), (4, 12, 4), arm, mirror=m, share='arm')
        b['arm_' + s].cube((4 if m else -8, 17, -2), (4, 7, 4), sleeve, mirror=m, share='sleeve', inflate=.65)

        def leg(f):
            f.material(pants, grain=.7, fall=.9)
            f.stamp('front', 1, 4, ['kk'], {'k': pants[0]})
            f.rows(9, 12, ICE[1:5])
            f.rows(8, 9, [ICE[2], pants[3]])
            f.bottom[:] = C(ICE[1])
        b['leg_' + s].cube((0 if m else -4, 0, -2), (4, 12, 4), leg, mirror=m, share='leg', inflate=-.02)
    # Icicle spurs on one shoulder
    b['arm_l'].cube((5, 24.6, -1), (2, 3, 2), lambda f: f.material(ICE, grain=.6, fall=1.2))
    b['arm_l'].cube((7.2, 24.4, 0), (1, 2, 1), lambda f: f.material(ICE[2:], grain=.6))

    biped_anims(r)
    r.anims['misc.idle'].wave('cape', (3, 0, 1), cycles=2)
    a = r.anim('move.hunt', 1.0, True)           # weapon arm raised, free arm reaching while chasing
    a.wave('arm_r', (6, 0, 0), base=(-68, 0, 6)).wave('arm_l', (6, 0, 0), base=(-86, 0, -4), phase=.5)
    a.wave('cape', (9, 0, 2), base=(26, 0, 0), cycles=2).rot('body', (0, (7, 0, 0)), (1, (7, 0, 0)))
    return r


# ----------------------------------------------------------------------------------------------------- ice archer
def ice_archer():
    r = Rig('ice_archer', 64, seed=59)
    bone = ramp('#6f98ac', '#a9cfde', '#dcf3fb', n=5)
    dark = '#33556a'
    plate = ramp('#2f5f7c', '#5d9dbd', '#bfeaf9', n=5)
    b = biped(r, arm_w=2, leg_w=2)

    def skull(f):
        f.material(bone, grain=.7, fall=.6)
        f.stamp('front', 0, 2, ['........', '.kkk.kkk'[:8], '.WWk.kWW'[:8], '.kkkkkkk'[:8]], {'k': dark, 'W': '#f6ffff'})
        f.stamp('front', 0, 2, ['........', '.kkkkkk.', '.WWkkWW.', '.ckkkkc.', '...kk...', '.t.tt.t.'],
                {'k': dark, 'W': '#f6ffff', 'c': '#6fe9ff', 't': '#4d7b92'}, glow='Wc')
        f.speckle([ICE[4]], .05)
    b['head'].cube((-4, 24, -4), (8, 8, 8), skull)
    # A broken crown of ice shards
    for i, (x, z, h) in enumerate(((-3.6, -3, 3), (-1, -3.8, 2), (2.2, -3.2, 4), (2.6, 1, 2), (-3.4, 1.5, 2))):
        b['head'].cube((x, 31.6, z), (1, h, 1), lambda f: f.material(ICE[1:], grain=.5, fall=1.4), rot=((-1) ** i * 9, 0, (i - 2) * 7), pivot=(x, 32, z))

    def ribs(f):
        f.material(bone, grain=.6, fall=.5)
        for s in f.sides():
            for y in (2, 4, 6, 8):
                s[y + 1, :] = 0
        f.front[1:9, 3:5] = [[C(bone[3])] * 2] * 8
        f.back[1:12, 3:5] = [[C(bone[2])] * 2] * 11
        f.front[9:11, 1:7] = 0
        f.front[9:11, 3:5] = C(bone[2])
        f.right[9:11, :] = 0
        f.left[9:11, :] = 0
        f.back[9:11, 0:3] = 0
        f.back[9:11, 5:8] = 0
    b['body'].cube((-4, 12, -2), (8, 12, 4), ribs)

    def breast(f):
        f.material(plate, grain=.6, fall=.9)
        f.bottom[:] = 0
        f.front[5:, 0:2] = 0
        f.front[5:, 6:8] = 0
        f.back[6:, :] = 0
        f.right[4:, :] = 0
        f.left[4:, :] = 0
        f.stamp('front', 1, 1, ['h....h', '.h..h.', '..hh..', '..hh..'], {'h': plate[4]})
        f.tatter(1, faces=('front',))
    b['body'].cube((-4, 16, -2), (8, 8, 4), breast, inflate=.6)
    # Frozen core glowing behind the ribs
    b['body'].cube((-1, 18, -1), (2, 2, 2), lambda f: f.flat('#8df1ff').glow_all())

    def limb(f):
        f.material(bone, grain=.6, fall=.7)
        for s in f.sides():
            s[5, :] = C(bone[1])
        f.rows(f.h - 2, f.h, ICE[2:])
    for s, sx in (('r', -1), ('l', 1)):
        m = sx > 0
        b['arm_' + s].cube((4.4 if m else -6.4, 12, -1), (2, 12, 2), limb, mirror=m, share='limb')
        b['leg_' + s].cube((sx * 2 - 1, 0, -1), (2, 12, 2), limb, mirror=m, share='limb')
        b['arm_' + s].cube((3.9 if m else -7.9, 21.5, -2), (4, 3, 4), lambda f: f.plate(plate), mirror=m, share='pauldron')
        b['arm_' + s].cube((6 if m else -7, 24.3, -.5), (1, 3, 1), lambda f: f.material(ICE[1:], grain=.4, fall=1.4), mirror=m, share='spike')
        b['leg_' + s].cube((sx * 2 - 1, 5, -1), (2, 3, 2), lambda f: f.plate(plate), mirror=m, share='knee', inflate=.35)
    biped_anims(r)
    a = r.anim('attack.aim', 1.0, True)
    a.rot('arm_l', (0, (-92, 24, 0)), (1, (-92, 24, 0))).rot('arm_r', (0, (-88, -28, 0)), (1, (-88, -28, 0)))
    return r


# --------------------------------------------------------------------------------------------------- frost wraith
def frost_wraith():
    r = Rig('frost_wraith', 64, seed=61, visible=(3, 4))
    robe = ramp('#4f8898', '#86bfca', '#d3f1f5', n=5)
    root = r.bone('root')
    body = root.bone('body', (0, 24, 0))
    head = body.bone('head', (0, 24, 0))

    def ragged(f, depth, a=205):
        f.material(robe, grain=.9, fall=1.4, streak=.8)
        f.tatter(depth, edge=RIME)
        f.alpha(a)

    def hood(f):
        f.material(robe, grain=.8, fall=.5, streak=.4)
        f.bottom[:] = 0
        f.front[2:, 1:7] = 0
        f.front[1, 2:6] = 0
        f.alpha(225)
    head.cube((-4, 24, -4), (8, 8, 8), hood, inflate=.8)

    head.cube((-3, 24.5, -3.4), (6, 7, 6), lambda f: (f.flat('#0b2230'), f.stamp('front', 0, 1, [
        '......', '.k..k.', 'WW..WW', 'cW..Wc', '.d..d.', '..dd..'], {'k': '#123a4d', 'W': '#eaffff', 'c': '#4fe0ff', 'd': '#17556d'}, glow='Wc')))
    head.cube((-3, 31.6, 0.2), (6, 3, 5), lambda f: ragged(f, 0, 225), rot=(-24, 0, 0), pivot=(0, 32, 2))   # hood peak

    body.cube((-4, 14, -2.5), (8, 11, 5), lambda f: ragged(f, 4), inflate=.4)
    body.cube((-5.5, 21, -3), (11, 4, 6), lambda f: ragged(f, 3, 225))                                    # mantle
    sk = body.bone('skirt', (0, 16, 0))
    sk.cube((-3.5, 6, -2), (7, 11, 4), lambda f: ragged(f, 5, 185), inflate=.25)
    tl = sk.bone('tail', (0, 9, 0))
    tl.cube((-2.5, -1, -1), (5, 11, 2), lambda f: ragged(f, 7, 160))
    tl2 = tl.bone('tail2', (0, 1, 0))
    tl2.cube((-1, -7, 0), (3, 9, 0), lambda f: ragged(f, 7, 130))
    for s, sx in (('r', -1), ('l', 1)):
        m = sx > 0
        arm = body.bone('arm_' + s, (sx * 5, 23, 0), (-24, 0, -sx * 26))
        arm.cube((4.5 if m else -8.5, 12, -2.5), (4, 12, 5), lambda f: ragged(f, 6, 210), mirror=m, share='arm')

        def hand(f):
            f.material(ICE, grain=.6, fall=1.0)
            f.stamp('front', 0, 1, ['.-.', '.-.'], {}).stamp('back', 0, 1, ['.-.', '.-.'], {})
        arm.cube((5 if m else -8, 9.5, -1.5), (3, 3, 3), hand, mirror=m, share='hand')
    # Orbiting ice slivers
    orb = body.bone('slivers', (0, 18, 0))
    for i, (x, y, z) in enumerate(((-8, 20, -4), (8, 14, 3), (-6, 10, 6), (7, 25, -5))):
        orb.cube((x, y, z), (1, 3, 1), lambda f: f.material(ICE[2:], grain=.4).glow_all(), rot=(20, 30 * i, 25), pivot=(x, y, z), share='sliver')
    a = r.anim('misc.idle', 4.0, True)
    a.wave('body', (0, .9, 0), channel='position', cycles=1).wave('skirt', (7, 0, 2), base=(9, 0, 0))
    a.wave('tail', (11, 0, 4), base=(8, 0, 0), phase=-.12).wave('tail2', (16, 0, 6), base=(8, 0, 0), phase=-.24)
    a.wave('arm_r', (6, 0, 6), phase=.2).wave('arm_l', (6, 0, -6), phase=.3)
    a.rot('slivers', (0, (0, 0, 0)), (4, (0, 360, 0)))
    a = r.anim('move.fly', 2.0, True)
    a.rot('body', (0, (20, 0, 0)), (2, (20, 0, 0))).wave('skirt', (9, 0, 3), base=(20, 0, 0), cycles=1)
    a.wave('tail', (13, 0, 5), base=(18, 0, 0), phase=-.12).wave('tail2', (18, 0, 7), base=(14, 0, 0), phase=-.24)
    a.rot('head', (0, (-16, 0, 0)), (2, (-16, 0, 0))).rot('slivers', (0, (0, 0, 0)), (2, (0, 360, 0)))
    a = r.anim('attack.shriek', 1.1)
    a.rot('arm_r', (0, (0, 0, 0)), (.3, (-52, 0, 62)), (.85, (-60, 0, 70)), (1.1, (0, 0, 0)))
    a.rot('arm_l', (0, (0, 0, 0)), (.3, (-52, 0, -62)), (.85, (-60, 0, -70)), (1.1, (0, 0, 0)))
    a.rot('head', (0, (0, 0, 0)), (.3, (-24, 0, 0)), (.5, (-20, 0, 8)), (.7, (-20, 0, -8)), (.85, (-18, 0, 0)), (1.1, (0, 0, 0)))
    a = r.anim('attack.swing', .5)
    a.rot('arm_r', (0, (0, 0, 0)), (.15, (-100, 0, 30)), (.3, (-30, -30, 0)), (.5, (0, 0, 0)))
    a.rot('arm_l', (0, (0, 0, 0)), (.15, (-100, 0, -30)), (.3, (-30, 30, 0)), (.5, (0, 0, 0)))
    return r


BRASS_TONE = ramp('#6d4b20', '#a97c37', '#dcb768', n=5)


# ------------------------------------------------------------------------------------------------ snowball goblin
def snowball_goblin():
    return goblin(False)


def goblin_foreman():
    """The one who shouts. He has helped himself to a waistcoat, a hard hat, a whistle and the wrench of the works."""
    return goblin(True)


def goblin(boss):
    r = Rig('goblin_foreman' if boss else 'snowball_goblin', 64, seed=67, visible=(2, 2))
    skin = ramp('#1f5a8f', '#3a86c2', '#74b9e6', n=5)
    cloth = ramp('#4a3320', '#73512f', '#94703f', n=4)
    red = ramp('#7c1015', '#c02322', '#ea4a3c', n=5)
    white = ramp('#c5ced8', '#ffffff', n=4)
    root = r.bone('root')
    body = root.bone('body', (0, 5, 0))

    def belly(f):
        f.material(skin, grain=.6, fall=.6)
        f.rows(3, 5, cloth)
        f.stamp('front', 1, 0, ['.pp.', 'pppp', 'pppp'], {'p': skin[4]})
        f.stamp('front', 2, 3, ['gg'], {'g': '#e8b93a'})
    body.cube((-3, 4, -2), (6, 5, 4), belly)
    body.cube((-3, 2.6, -2), (6, 2, 4), lambda f: f.material(cloth, grain=.6).tatter(1), inflate=.25)
    if boss:
        def waistcoat(f):
            f.material(ramp('#3a1c1f', '#5a2b2c', '#78403a', n=5), grain=.6, fall=.6, streak=.2)
            f.stamp('front', 2, 0, ['ss', 'ss', '.b', '..', '.b'], {'s': '#cfc4a8', 'b': BRASS_TONE[3]})
        body.cube((-3, 5, -2), (6, 4, 4), waistcoat, inflate=.4)
        whistle = body.bone('whistle', (0, 8.4, -2.4))
        whistle.cube((-.5, 5.6, -3.2), (1, 1, 1), lambda f: f.plate(BRASS_TONE), inflate=.15)
    # A sack of stolen goods
    sack = body.bone('sack', (0, 8, 2))
    sack.cube((-2.5, 4.5, 2), (5, 5, 4), lambda f: f.material(ramp('#6d5230', '#a5834f', '#c9a970', n=5), grain=.8).stamp('back', 1, 2, ['rr.', '.rr'], {'r': '#7c5c35'}))
    sack.cube((-1, 9.3, 3), (2, 1, 2), lambda f: f.flat('#8a2a20'))
    head = body.bone('head', (0, 9, 0))

    def face(f):
        f.material(skin, grain=.6, fall=.5)
        f.stamp('front', 0, 1, [
            'kk....kk',
            'YYk..kYY',
            'YbY..YbY',
            '........',
            '.kkkkkk.',
            '.wkwkwk.'],
            {'k': '#12304d', 'Y': '#ffe95a', 'b': '#10141c', 'w': '#ffffff'}, glow='Y')
    head.cube((-4, 9, -3.5), (8, 7, 7), face)
    head.cube((-1, 11, -6), (2, 2, 3), lambda f: f.material(skin[1:], grain=.5).stamp('front', 0, 0, ['', 'kk'], {'k': skin[0]}))
    for s, sx in (('r', -1), ('l', 1)):
        m = sx > 0
        ear = head.bone('ear_' + s, (sx * 4, 13, 0), (0, -sx * 18, sx * -14))

        def ear_p(f):
            f.material(skin, grain=.5)
            f.stamp('front', 0, 0, ['-----'[:0]], {})
        ear.cube((4 if m else -8, 12, -.5), (4, 3, 1), ear_p, mirror=m, share='ear1')
        ear.cube((8 if m else -11, 13, -.5), (3, 1, 1), ear_p, mirror=m, share='ear2')
        arm = body.bone('arm_' + s, (sx * 3.5, 8, 0))

        def arm_p(f):
            f.material(skin, grain=.5, fall=.7)
            f.rows(5, 7, red[1:4])
        arm.cube((3 if m else -5, 2, -1), (2, 7, 2), arm_p, mirror=m, share='arm')
        leg = root.bone('leg_' + s, (sx * 1.5, 4, 0))

        def leg_p(f):
            f.material(skin, grain=.5, fall=.7)
            f.rows(2, 4, cloth[1:])
        leg.cube((sx * 1.5 - 1, 0, -1), (2, 4, 2), leg_p, mirror=m, share='leg')
        leg.cube((sx * 1.5 - 1, 0, -3), (2, 1, 2), lambda f: f.material(cloth, grain=.4), mirror=m, share='foot')
    if boss:
        wrench = r.by_name['arm_l'].bone('wrench', (4, 2.6, 0), (-112, 0, 0))
        wrench.cube((3.5, -5.4, -.5), (1, 9, 1), lambda f: f.plate(BRASS_TONE), inflate=.1)
        wrench.cube((3, -7.4, -.5), (2, 2, 1), lambda f: f.plate(BRASS_TONE), inflate=.15)
        for z in (2.4, 4.6):
            wrench.cube((z, -9, -.5), (1, 2, 1), lambda f: f.plate(BRASS_TONE), inflate=.1, share='jaw')
    snow = r.by_name['arm_r'].bone('snowball', (-4, 2, 0))
    snow.cube((-5.6, .2, -1.6), (3, 3, 3), lambda f: f.material(ramp('#c3d6e6', '#ffffff', n=4), grain=.6))

    hat = head.bone('hat', (0, 15.5, 0))
    if boss:
        shell = ramp('#8a6a2b', '#b8913f', '#d2b063', n=5)
        hat.cube((-4, 14.6, -3.5), (8, 1, 7), lambda f: f.material(shell, grain=.4), inflate=.9)
        hat.cube((-4, 15.4, -3.5), (8, 3, 7), lambda f: f.material(shell, grain=.4, fall=.5), inflate=.35)
        hat.cube((-3, 18.5, -2.5), (6, 1, 5), lambda f: f.material(shell[1:], grain=.4), inflate=.3)
        hat.cube((-.5, 15.6, -4), (1, 4, 8), lambda f: f.material(shell[2:], grain=.3), inflate=.1)
        hat.cube((-1, 16, -5), (2, 2, 1), lambda f: f.plate(BRASS_TONE))
        return motions(r, boss)
    hat.cube((-4, 15, -3.5), (8, 2, 7), lambda f: f.material(white, grain=.8), inflate=.45)
    hat.cube((-3, 17.3, -2.5), (6, 3, 5), lambda f: f.material(red, grain=.5, fall=.8))
    h2 = hat.bone('hat_tip', (0, 20, 0), (0, 0, 26))
    h2.cube((-2, 19.8, -1.5), (4, 3, 3), lambda f: f.material(red, grain=.5, fall=.8))
    h3 = h2.bone('hat_tail', (0, 22.4, 0), (0, 0, 38))
    h3.cube((-1, 22.2, -1), (2, 3, 2), lambda f: f.material(red, grain=.5, fall=.8))
    h3.cube((-1.5, 24.8, -1.5), (3, 3, 3), lambda f: f.material(white, grain=.8))
    return motions(r, boss)


def motions(r, boss):
    a = r.anim('misc.idle', 1.6, True)
    a.wave('head', (0, 0, 5)).wave('ear_r', (0, 0, 9), cycles=2).wave('ear_l', (0, 0, -9), cycles=2)
    if not boss:
        a.wave('hat_tail', (0, 0, 10), phase=.2)
    a.wave('body', (0, .35, 0), channel='position', cycles=2)
    a = r.anim('attack.throw', .45)
    a.rot('arm_r', (0, (0, 0, 0)), (.15, (-190, 0, 20)), (.26, (-45, 0, -10)), (.45, (0, 0, 0)))
    a.rot('body', (0, (0, 0, 0)), (.15, (-14, 14, 0)), (.26, (18, -14, 0)), (.45, (0, 0, 0)))
    a = r.anim('misc.cackle', 1.0)
    a.rot('head', (0, (0, 0, 0)), (.15, (-26, 0, 0)), (.3, (-12, 0, 0)), (.45, (-26, 0, 0)), (.6, (-12, 0, 0)), (.75, (-24, 0, 0)), (1, (0, 0, 0)))
    a.rot('arm_l', (0, (0, 0, 0)), (.2, (-60, 40, 0)), (.8, (-60, 40, 0)), (1, (0, 0, 0)))
    if boss:
        a = r.anim('attack.volley', 1.0)
        a.rot('arm_r', (0, (0, 0, 0)), *[p for k in range(3) for p in ((.12 + k * .3, (-190, 0, 20)), (.24 + k * .3, (-45, 0, -10)))], (1, (0, 0, 0)))
        a.rot('body', (0, (0, 0, 0)), (.12, (-12, 14, 0)), (.24, (16, -14, 0)), (.42, (-8, 14, 0)), (.54, (16, -14, 0)), (.72, (-8, 14, 0)), (.84, (18, -14, 0)), (1, (0, 0, 0)))
        a = r.anim('misc.whistle', 1.4)
        a.rot('arm_r', (0, (0, 0, 0)), (.2, (-118, -34, 0)), (1.2, (-118, -34, 0)), (1.4, (0, 0, 0)))
        a.rot('head', (0, (0, 0, 0)), (.2, (-14, 0, 0)), (1.2, (-20, 0, 0)), (1.4, (0, 0, 0)))
        a.rot('arm_l', (0, (0, 0, 0)), (.3, (-130, 0, -20)), (.6, (-100, 0, -20)), (.9, (-130, 0, -20)), (1.2, (-100, 0, -20)), (1.4, (0, 0, 0)))
    else:
        prank(r)
    return r


def prank(r):
    """The snowball to the back of the head, from the first step on tiptoe to the last laugh. The hand is empty until the snowball is made and again once it is thrown.
    The renderer moves the legs and turns the head on top of this. The head is wider than the shoulders, so an arm goes up beside it, never straight up; the arms are left alone (SnowballGoblin.armsBusy). Times have to fit the ones in PrankGoal."""
    none, whole = (.01, .01, .01), (1, 1, 1)

    def empty(a):
        a.scale('snowball', (0, none), (a.length, none))
        return a

    # On tiptoe, paws up in front of the chest, ears flat
    a = empty(r.anim('prank.sneak', .9, True))
    a.wave('body', (2, 0, 5), base=(24, 0, 0)).wave('body', (0, .3, 0), base=(0, -.9, 0), channel='position', cycles=2)
    a.wave('head', (0, 0, -4), base=(-20, 0, 0))
    a.wave('arm_r', (9, 0, 0), base=(-84, 0, 6)).wave('arm_l', (-9, 0, 0), base=(-84, 0, -6))
    a.wave('ear_r', (0, 0, 3), base=(0, 0, -16)).wave('ear_l', (0, 0, -3), base=(0, 0, 16)).wave('hat_tail', (0, 0, 12), phase=.2)

    # Leans out sideways, looks, leans a little further
    a = empty(r.anim('prank.peek', 1.8, True))
    a.wave('body', (0, 0, 5), base=(14, 0, 21)).wave('body', (.4, 0, 0), base=(-1.4, -.6, 0), channel='position')
    a.wave('head', (0, 5, -4), base=(-10, 0, -10))
    a.wave('arm_r', (4, 0, 0), base=(-24, 0, 26)).wave('arm_l', (0, 0, 3), base=(-80, 0, -10))
    a.wave('ear_r', (0, 0, 8), cycles=2).wave('ear_l', (0, 0, -8), cycles=2).wave('hat_tail', (0, 0, 8), phase=.3)

    # Down into the snow with one hand, up with a handful, two pats
    a = r.anim('prank.scoop', 1.0, 'hold_on_last_frame')
    a.rot('body', (0, (14, 0, 0)), (.3, (46, -10, 0)), (.5, (46, 8, 0)), (.7, (12, 0, 0)), (1, (8, 0, 0)))
    a.pos('body', (0, (0, -.6, 0)), (.3, (0, -1.5, 0)), (.5, (0, -1.5, 0)), (.7, (0, -.5, 0)), (1, (0, -.4, 0)))
    a.rot('head', (0, (-8, 0, 0)), (.3, (-14, 0, 0)), (.5, (-14, 0, 0)), (.7, (8, 8, 0)), (1, (4, 6, 0)))
    a.rot('arm_r', (0, (-30, 0, 12)), (.3, (-66, 0, 14)), (.5, (-84, 0, -2)), (.7, (-78, 0, 2)), (1, (-78, 0, 2)))
    a.rot('arm_l', (0, (-30, 0, -12)), (.3, (-6, 0, -26)), (.5, (-10, 0, -26)), (.7, (-74, 0, -14)), (.78, (-76, 0, 0)), (.85, (-74, 0, -14)), (.92, (-76, 0, 0)), (1, (-74, 0, -14)))
    a.scale('snowball', (0, none), (.38, none), (.5, (.7, .7, .7)), (.78, (.8, .8, .8)), (.92, whole), (1, whole))

    # A wind-up like a pitcher's: one foot off the ground, the arm far back, a breath, and away with it
    a = r.anim('prank.throw', 1.2, 'hold_on_last_frame')
    a.rot('body', (0, (4, 0, 0)), (.3, (-16, 26, 0)), (.62, (-20, 30, 0)), (.76, (22, -22, 0)), (.92, (28, -26, 0)), (1.2, (10, -6, 0)))
    a.rot('head', (0, (-2, 0, 0)), (.3, (12, -24, 0)), (.62, (14, -28, 0)), (.76, (-14, 20, 0)), (1.2, (-6, 6, 0)))
    a.rot('arm_r', (0, (-60, 0, 8)), (.3, (34, 0, 112)), (.62, (46, 0, 116)), (.75, (-74, 12, 24)), (.88, (-40, -14, 4)), (1.2, (-14, 0, 8)))
    a.rot('arm_l', (0, (-40, 0, -8)), (.3, (-70, -22, -8)), (.62, (-72, -26, -8)), (.8, (18, 0, -30)), (1.2, (0, 0, -12)))
    a.rot('leg_l', (0, (0, 0, 0)), (.3, (-44, 0, 0)), (.6, (-48, 0, 0)), (.74, (-14, 0, 0)), (1.2, (0, 0, 0)))
    a.scale('snowball', (0, whole), (.74, whole), (.75, none), (1.2, none))

    # Points with one hand, holds its belly with the other, and shakes
    a = empty(r.anim('prank.laugh', 2.4, 'hold_on_last_frame'))
    beat = [.3 + .2 * k for k in range(10)]
    a.rot('body', (0, (0, 0, 0)), (.18, (12, 0, 0)), *[(t, (-12 if k % 2 else 4, 0, 4 if k % 4 < 2 else -4)) for k, t in enumerate(beat)], (2.4, (0, 0, 0)))
    a.pos('body', (0, (0, 0, 0)), *[(t, (0, .5 if k % 2 else -.3, 0)) for k, t in enumerate(beat)], (2.4, (0, 0, 0)))
    a.rot('head', (0, (0, 0, 0)), (.18, (6, 0, 0)), *[(t, (-24 if k % 2 else -10, 0, -6 if k % 4 < 2 else 6)) for k, t in enumerate(beat)], (2.4, (-6, 0, 0)))
    a.rot('arm_r', (0, (0, 0, 0)), (.2, (-80, 14, 4)), *[(t, (-92 if k % 2 else -78, 16, 4)) for k, t in enumerate(beat)], (2.4, (-56, 0, 6)))
    a.rot('arm_l', (0, (0, 0, 0)), (.25, (-62, 0, -4)), (2.1, (-62, 0, -4)), (2.4, (-20, 0, -8)))
    a.rot('hat_tail', (0, (0, 0, 0)), *[(t, (0, 0, 16 if k % 2 else -10)) for k, t in enumerate(beat)], (2.4, (0, 0, 0)))

    # Both arms in the air, head back, all of it bobbing
    a = empty(r.anim('prank.run', .6, True))
    a.wave('body', (0, 0, 8), base=(12, 0, 0)).wave('body', (0, .5, 0), base=(0, .4, 0), channel='position', cycles=2)
    a.wave('head', (7, 0, -7), base=(-18, 0, 0))
    a.wave('arm_r', (20, 0, 0), base=(-120, 62, 10)).wave('arm_l', (-20, 0, 0), base=(-120, -62, -10))
    a.wave('ear_r', (0, 0, 14), cycles=2).wave('ear_l', (0, 0, -14), cycles=2).wave('hat_tip', (0, 0, 8), phase=.25).wave('hat_tail', (0, 0, 16), phase=.4)

    # A jump, then one hand, then the other: it was there a moment ago
    a = empty(r.anim('prank.startled', 1.7, 'hold_on_last_frame'))
    a.pos('root', (0, (0, 0, 0)), (.1, (0, 2.2, 0)), (.22, (0, 0, 0)), (1.7, (0, 0, 0)))
    a.rot('body', (0, (0, 0, 0)), (.1, (-14, 0, 0)), (.3, (0, 0, 0)), (1.7, (4, 0, 0)))
    a.rot('head', (0, (0, 0, 0)), (.1, (-18, 0, 0)), (.42, (20, 16, 0)), (.75, (22, 16, 0)), (.95, (22, -16, 0)), (1.3, (22, -16, 0)), (1.5, (-8, 0, 0)), (1.7, (-8, 0, 0)))
    a.rot('arm_r', (0, (0, 0, 0)), (.1, (-60, 0, 74)), (.4, (-54, 8, 8)), (.75, (-60, 8, 8)), (1.3, (-50, 8, 8)), (1.5, (-30, 0, 40)), (1.7, (-20, 0, 24)))
    a.rot('arm_l', (0, (0, 0, 0)), (.1, (-60, 0, -74)), (.4, (-50, -8, -8)), (.75, (-50, -8, -8)), (1.3, (-60, -8, -8)), (1.5, (-30, 0, -40)), (1.7, (-20, 0, -24)))
    a.rot('ear_r', (0, (0, 0, 0)), (.1, (0, 0, 26)), (.5, (0, 0, -10)), (1.7, (0, 0, -10))).rot('ear_l', (0, (0, 0, 0)), (.1, (0, 0, -26)), (.5, (0, 0, 10)), (1.7, (0, 0, 10)))
    a.rot('hat_tail', (0, (0, 0, 0)), (.12, (0, 0, -30)), (.4, (0, 0, 14)), (.7, (0, 0, 0)), (1.7, (0, 0, 0)))


ALL = [ice_walker, ice_archer, frost_wraith, snowball_goblin, goblin_foreman]
