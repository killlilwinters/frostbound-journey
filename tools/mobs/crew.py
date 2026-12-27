"""The crew of the ghost ship: a corsair, and Captain Frostbeard. They froze at their posts, and the cold has made them half see-through from the knees down."""
import numpy as np

from legion import FROSTSKIN, ICE, RIME, biped, biped_anims
from riglib import C, Rig, _smooth, ramp

SKIN = ramp('#3a5a5e', '#5f858a', '#88adb0', n=5)
COAT = ramp('#1b2a30', '#2c4249', '#46626a', n=6)
FELT = ramp('#161f25', '#25343b', '#3b5058', n=5)
SHIRT = ramp('#76888a', '#9fafae', '#c3cecb', n=5)
SASH = ramp('#4d4128', '#766540', '#9c8a5e', n=5)
BRASS = ramp('#5b4a26', '#8d7540', '#bda669', n=5)
HOSE = ramp('#252b30', '#3a444a', '#535f65', n=5)
BOOT = ramp('#1a1d20', '#2c3136', '#434b51', n=5)
SNOW = ramp('#a3b8bd', '#c3d3d5', '#e0eae9', n=4)
EYES = {'W': '#eefffd', 'c': '#62dfe0', 'k': '#16282b', 'd': '#24393c', 's': SKIN[1], 'l': SKIN[3]}


def fade(f, low, high=255, top=0, bottom=None):
    """From solid to mist, downward."""
    for name in ('right', 'front', 'left', 'back'):
        a = getattr(f, name)
        h = a.shape[0]
        for y in range(h):
            t = np.clip((y - top) / max(1, (bottom or h - 1) - top), 0, 1)
            a[y, :, 3] = np.where(a[y, :, 3] > 0, round(high + (low - high) * t), 0)
    f.bottom[..., 3] = np.where(f.bottom[..., 3] > 0, low, 0)


def settled(f):
    """Snow that has settled on top: one patch with a ragged rim, not flakes."""
    t = f.top
    h, w = t.shape[:2]
    n = _smooth(f.rng, h, w, 4) + .25 * f.rng.normal(0, 1, (h, w))
    for y in range(h):
        for x in range(w):
            edge = min(x, y, w - 1 - x, h - 1 - y)
            if n[y, x] + .35 * edge > .1:
                t[y, x] = C(SNOW[int(np.clip(1.4 + n[y, x], 0, 2))])


def tricorn(bone, y, grand=False):
    """Three sides of the brim are turned up; one corner points forward."""
    def felt(f):
        f.material(FELT, grain=.5, fall=.6)
        settled(f)

    def flap(f):
        f.material(FELT, grain=.5, fall=.5)
        for name in ('right', 'left', 'front', 'back'):
            a = getattr(f, name)
            if a.shape[1] > 2:
                for x in range(a.shape[1]):
                    a[0, x] = C(BRASS[2 + (x % 5 == 1)] if grand else SNOW[x * 7 % 3])
        f.top[:] = C(BRASS[3] if grand else SNOW[2])
    bone.cube((-4, y, -4), (8, 4, 8), felt, inflate=.35)
    bone.cube((-5, y - .6, -7), (10, 1, 12), lambda f: f.material(FELT, grain=.5, fall=0))
    high = 5 if grand else 4
    bone.cube((-7, y - .4, 4.4), (14, high, 1), flap, rot=(-14, 0, 0), pivot=(0, y, 5), share='flap_back')
    for sx in (-1, 1):
        bone.cube((sx * 6.2 - .5, y - .4, -9.2), (1, high, 15), flap, rot=(0, sx * 25, sx * -10), pivot=(sx * 6.2, y, 5), mirror=sx > 0, share='flap_side')


def corsair():
    r = Rig('frost_corsair', 64, seed=307)
    b = biped(r)

    def face(f):
        f.material(SKIN, grain=.6, fall=.7)
        f.stamp('front', 0, 2, ['ddddsddd', 'kkkk.kkk', 'kWck.kcW', '.kk..kk.', '...dd...', '.dkkkkd.'], EYES, glow='Wc')      # one socket is wider than the other
        f.stamp('right', 5, 4, ['d', 'd'], EYES).stamp('left', 2, 4, ['d', 'd'], EYES)
    b['head'].cube((-4, 24, -4), (8, 8, 8), face)

    def cloth(f):                                                                      # a kerchief under the hat, tied behind
        f.material(SASH, grain=.5, fall=.4)
        f.front[2:] = 0
        for name in ('right', 'left', 'back'):
            getattr(f, name)[3:] = 0
        f.bottom[:] = 0
    b['head'].cube((-4, 24, -4), (8, 8, 8), cloth, inflate=.25)
    b['head'].cube((-1, 24.5, 4), (2, 5, 1), lambda f: f.material(SASH, grain=.5, fall=.8).tatter(2))
    tricorn(b['head'], 31)
    b['head'].cube((-3, 21.6, -4.2), (6, 3, 0), lambda f: (f.flat('#00000000'), f.stamp('front', 0, 0, ['iiIiiI', 'i.Ii.i', '..i...'], {'i': ICE[2], 'I': SNOW[2]}),
                                                           f.stamp('back', 0, 0, ['IiiIii', 'i.iI.i', '...i..'], {'i': ICE[2], 'I': SNOW[2]})))       # his breath has frozen to his chin

    def trunk(f):
        f.material(SHIRT, grain=.6, fall=.8)
        f.stamp('front', 2, 1, ['.kk.', '.kk.', '..k.'], {'k': SKIN[1]})
        f.rows(9, 12, HOSE)
    b['body'].cube((-4, 12, -2), (8, 12, 4), trunk)

    def coat(f):
        f.material(COAT, grain=.6, fall=.9, streak=.3)
        f.front[:, 3:5] = 0
        f.front[4:, 2:6] = 0
        f.bottom[:] = 0
        for y in (2, 5, 8):
            f.stamp('front', 1 if y > 2 else 2, y, ['b'], {'b': BRASS[3]}).stamp('front', 6 if y > 2 else 5, y, ['b'], {'b': BRASS[3]})
    b['body'].cube((-4, 12, -2), (8, 12, 4), coat, inflate=.4)
    b['body'].cube((-4, 13, -2), (8, 2, 4), lambda f: f.material(SASH, grain=.6, fall=.4).stamp('front', 5, 0, ['bb', 'bb'], {'b': BRASS[2]}), inflate=.6)

    def tails(f):
        f.material(COAT, grain=.6, fall=1.1, streak=.5)
        f.top[:] = 0
        f.bottom[:] = 0
        f.front[:] = 0
        f.right[:, 3:] = 0
        f.left[:, :2] = 0
        f.tatter(5, edge=ICE[1:3])
        fade(f, 120, top=4)
    coat_tail = b['body'].bone('cape', (0, 13, 1.5), (6, 0, 0))
    coat_tail.cube((-4, 2, -2), (8, 11, 5), tails, inflate=.45)

    def arm(f):
        f.material(COAT, grain=.6, fall=.8, streak=.3)
        f.rows(8, 10, FELT[1:4])
        f.stamp('right', 1, 8, ['b'], {'b': BRASS[3]}).stamp('left', 2, 8, ['b'], {'b': BRASS[3]})
        f.rows(10, 12, SKIN[1:4])
        f.bottom[:] = C(SKIN[1])
    for s, sx in (('r', -1), ('l', 1)):
        m = sx > 0
        b['arm_' + s].cube((4 if m else -8, 12, -2), (4, 12, 4), arm, mirror=m, share='arm', inflate=.1)
        b['arm_' + s].cube((3.7 if m else -8.7, 22, -2.5), (5, 2, 5), lambda f: f.material(COAT[1:], grain=.5, fall=.4).frost(SNOW, .7, depth=1), mirror=m, share='shoulder', inflate=.05)

        def leg(f):
            f.material(HOSE, grain=.6, fall=.8)
            f.rows(5, 6, BOOT[2:])
            f.rows(6, 12, BOOT)
            f.stamp('front', 1, 8, ['i.'], {'i': ICE[2]})
            f.bottom[:] = C(BOOT[0])
            fade(f, 96, top=4)
        b['leg_' + s].cube((0 if m else -4, 0, -2), (4, 12, 4), leg, mirror=m, share='leg', inflate=-.02)
    biped_anims(r, breathe=.6)
    r.anims['misc.idle'].wave('cape', (4, 0, 1.5), base=(4, 0, 0), cycles=2, phase=.2)
    a = r.anim('move.hunt', 1.0, True)                                                  # the blade over the shoulder, the other hand out for balance
    a.wave('arm_r', (7, 0, 0), base=(-104, 0, 14)).wave('arm_l', (6, 0, 4), base=(-22, 0, -24), phase=.5)
    a.wave('cape', (10, 0, 3), base=(28, 0, 0), cycles=2).rot('body', (0, (8, 0, 0)), (1, (8, 0, 0))).rot('head', (0, (-6, 0, 0)), (1, (-6, 0, 0)))
    a = r.anim('attack.aim', 1.0, True)
    a.rot('arm_r', (0, (-86, -14, 0)), (1, (-86, -14, 0))).rot('arm_l', (0, (-82, 34, 0)), (1, (-82, 34, 0))).wave('cape', (3, 0, 1), base=(4, 0, 0))
    a = r.anim('attack.reload', 1.4)
    a.rot('arm_r', (0, (-50, -34, 0)), (1.4, (-50, -34, 0)))
    a.rot('arm_l', (0, (-54, 40, 0)), (.35, (-70, 40, 0)), (.7, (-46, 40, 0)), (1.05, (-70, 40, 0)), (1.4, (-54, 40, 0)))
    return r


def captain():
    r = Rig('frost_pirate_captain', 128, seed=311, visible=(4, 4))
    coat_, gold = ramp('#17262c', '#27424a', '#43676f', n=6), BRASS
    root = r.bone('root')
    body = root.bone('body', (0, 16, 0))
    head = body.bone('head', (0, 32, -.5))

    def face(f):
        f.material(SKIN, grain=.6, fall=.7)
        f.stamp('front', 0, 2, ['dddddddd', 'kkkddkkk', 'kWck.cWk', 'dkkl.kkd', '...ll...'], EYES, glow='Wc')
        f.stamp('right', 4, 3, ['dd', '.d', '.d'], EYES).stamp('left', 2, 3, ['dd', 'd.', 'd.'], EYES)
    head.cube((-4, 32, -4), (8, 9, 8), face)
    head.cube((-1, 34.6, -5.4), (2, 3, 2), lambda f: f.material(SKIN[1:], grain=.4))
    tricorn(head, 40, grand=True)
    head.cube((3.4, 42, -1), (1, 9, 4), lambda f: f.material(RIME[:3], grain=.5, fall=1.2, streak=.5).tatter(1), rot=(-38, 0, 14), pivot=(3.4, 42, 0))         # a feather, frozen as it blew

    # The beard: icicles, long in the middle and at the lip
    def beard(f):
        f.material(ICE[1:], grain=.5, fall=-1.0, streak=.9)
        f.frost(SNOW, .8, depth=2)
        f.tatter(5, edge=RIME[1:])
    jaw = head.bone('jaw', (0, 33.5, -3))
    jaw.cube((-4, 25, -5.2), (8, 10, 3), beard, inflate=.25)
    jaw.cube((-2.5, 20.5, -6), (5, 9, 2), lambda f: f.material(ICE[1:], grain=.5, fall=-1.0, streak=.9).tatter(4, edge=RIME[1:]), inflate=.1)
    for x, h in ((-3.4, 4), (2.4, 5), (-1, 6)):
        jaw.cube((x, 20.5 - h + (6 if abs(x) > 2 else 1.5), -5.4), (1, h, 1), lambda f: f.material(ICE[2:], grain=.4, fall=1), share=f'drop{h}')
    for sx in (-1, 1):                                                                   # whiskers down the cheeks
        jaw.cube((3.3 if sx > 0 else -5.3, 29, -3.5), (2, 7, 5), beard, mirror=sx > 0, share='whisker')

    def trunk(f):
        f.material(SHIRT, grain=.6, fall=.8)
        f.stamp('front', 4, 1, ['iiii', '.ii.', '.ii.'], {'i': SNOW[2]})
        f.rows(11, 16, HOSE)
    body.cube((-5, 16, -3), (10, 16, 6), trunk)

    def coat(f):
        f.material(coat_, grain=.6, fall=.9, streak=.3)
        f.front[:, 4:6] = 0
        f.front[5:, 3:7] = 0
        f.bottom[:] = 0
        for y in (1, 4, 7, 10):
            x = 2 if y > 4 else 3
            f.stamp('front', x, y, ['b'], {'b': gold[3]}).stamp('front', 9 - x, y, ['b'], {'b': gold[3]})
        for name in ('right', 'left', 'back'):                                          # hoarfrost on the seams
            f.stamp(name, 0, 0, ['i.iii.ii.i'[:getattr(f, name).shape[1]]], {'i': SNOW[1]})
    body.cube((-5, 16, -3), (10, 16, 6), coat, inflate=.45)
    body.cube((-6.5, 29, -4), (13, 4, 8), lambda f: f.material(COAT, grain=.5, fall=.6).frost(SNOW, .8, depth=2), inflate=.1)                              # a cape of felt over the shoulders
    body.cube((-5, 17.5, -3), (10, 3, 6), lambda f: f.material(ramp('#24201c', '#3b342c', '#554b3e', n=5), grain=.5, fall=.3).stamp('front', 4, 0, ['bbb', 'b.b', 'bbb'], {'b': gold[3]}), inflate=.65)
    strap = ramp('#2a241e', '#463c31', '#62543f', n=4)
    body.cube((-1, 15.5, -4.4), (2, 18, 9), lambda f: (f.material(strap, grain=.5, fall=.2), f.right.fill(0), f.left.fill(0), f.top.fill(0), f.bottom.fill(0)), rot=(0, 0, 34), pivot=(0, 25, 0))
    whistle = body.bone('whistle', (-2, 27, -4))
    whistle.cube((-3, 24, -4.6), (1, 3, 1), lambda f: f.material(gold[1:], grain=.4))

    def skirt(f):
        f.material(coat_, grain=.6, fall=1.1, streak=.5)
        f.top[:] = 0
        f.bottom[:] = 0
        f.front[:, 3:7] = 0
        for x in (2, 7):
            f.front[:, x] = np.where(f.front[:, x] > 0, C(gold[2]), 0)
        f.tatter(5, edge=ICE[1:3])
        fade(f, 110, top=7)
    tail = body.bone('cape', (0, 18, 1), (3, 0, 0))
    tail.cube((-5, 3, -3), (10, 15, 7), skirt, inflate=.8)

    def sleeve(f):
        f.material(coat_, grain=.6, fall=.8, streak=.3)
        f.frost(SNOW, .4, depth=2)
        f.rows(14, 16, SKIN[1:4])
        f.bottom[:] = C(SKIN[1])

    def cuff(f):
        f.material(FELT, grain=.5, fall=.4)
        f.rows(0, 1, gold[2:4])
        f.stamp('right', 2, 2, ['b.b'], {'b': gold[3]}).stamp('left', 2, 2, ['b.b'], {'b': gold[3]})

    def epaulet(f):
        f.material(gold[:4], grain=.5, fall=.6)
        f.frost(SNOW, .6, depth=1)
        f.tatter(1)
    for s, sx in (('r', -1), ('l', 1)):
        m = sx > 0
        arm = body.bone('arm_' + s, (sx * 6.5, 30, 0))
        arm.cube((5 if m else -10, 16, -2.5), (5, 16, 5), sleeve, mirror=m, share='sleeve')
        arm.cube((5 if m else -10, 17.6, -2.5), (5, 4, 5), cuff, mirror=m, share='cuff', inflate=.55)
        arm.cube((5 if m else -11, 31, -3), (6, 2, 6), epaulet, mirror=m, share='epaulet', inflate=.15)
        arm.bone('hand_item_' + s, (sx * 7.5, 17, -1))
        leg = root.bone('leg_' + s, (sx * 2.6, 16, 0))

        def shank(f):
            f.material(HOSE, grain=.6, fall=.8)
            f.rows(7, 9, FELT[2:])
            f.rows(9, 16, BOOT)
            f.stamp('front', 1, 12, ['ii.'], {'i': ICE[2]})
            f.bottom[:] = C(BOOT[0])
            fade(f, 80, top=7)
        leg.cube((.1 if m else -5.1, 0, -2.5), (5, 16, 5), shank, mirror=m, share='shank')

        def fold(f):
            f.material(BOOT[1:], grain=.5, fall=.3)
            f.frost(SNOW, .4, depth=1)
            f.alpha(225)
        leg.cube((.1 if m else -5.1, 6.6, -2.5), (5, 3, 5), fold, mirror=m, share='fold', inflate=.3)

    a = r.anim('misc.idle', 4.0, True)                                                   # one hand on the belt, the blade hanging
    a.wave('body', (.6, 0, 0)).wave('head', (1.2, 2, 0), phase=.2).wave('jaw', (1.2, 0, 0), phase=.35)
    a.wave('arm_r', (1.5, 0, 1), base=(-8, 0, 6)).wave('arm_l', (1.0, 0, 1), base=(8, 30, -22), phase=.1).wave('cape', (4, 0, 1.5), base=(3, 0, 0), cycles=2)
    a = r.anim('move.hunt', 1.2, True)
    a.wave('arm_r', (5, 0, 0), base=(-34, 0, 18)).wave('arm_l', (8, 0, 3), base=(-6, 0, -12), phase=.5).wave('cape', (9, 0, 2), base=(24, 0, 0), cycles=2)
    a.rot('body', (0, (7, 0, 0)), (1.2, (7, 0, 0))).rot('head', (0, (-6, 0, 0)), (1.2, (-6, 0, 0)))
    a = r.anim('attack.cleave', 1.1)                                                     # wide, from right to left, with the whole body behind it. Lands at .6
    a.rot('body', (0, (0, 0, 0)), (.42, (-6, 48, 0)), (.52, (-6, 50, 0)), (.64, (14, -44, 0)), (.8, (12, -48, 0)), (1.1, (0, 0, 0)))
    a.rot('arm_r', (0, (-8, 0, 6)), (.42, (-96, 0, 74)), (.52, (-98, 0, 78)), (.64, (-82, -26, 6)), (.8, (-66, -40, 0)), (1.1, (-8, 0, 6)))
    a.rot('arm_l', (0, (8, 30, -22)), (.42, (-40, 20, -10)), (.64, (30, 0, -50)), (1.1, (8, 30, -22)))
    a.rot('head', (0, (0, 0, 0)), (.45, (4, -40, 0)), (.64, (-4, 34, 0)), (1.1, (0, 0, 0)))
    a = r.anim('attack.lunge', .8)                                                       # out of the fog. Lands at .3
    a.rot('body', (0, (10, 30, 0)), (.18, (4, 40, 0)), (.3, (26, -20, 0)), (.5, (24, -20, 0)), (.8, (0, 0, 0))).pos('body', (0, (0, 0, 0)), (.3, (0, -2, -5)), (.5, (0, -2, -5)), (.8, (0, 0, 0)))
    a.rot('arm_r', (0, (30, 0, 20)), (.18, (44, 0, 24)), (.3, (-98, -8, 0)), (.5, (-94, -8, 0)), (.8, (-8, 0, 6)))
    a.rot('hand_item_r', (0, (0, 0, 0)), (.18, (0, 0, 0)), (.3, (72, 0, 0)), (.5, (72, 0, 0)), (.8, (0, 0, 0)))              # point first
    a.rot('leg_r', (0, (0, 0, 0)), (.3, (34, 0, 0)), (.5, (34, 0, 0)), (.8, (0, 0, 0))).rot('leg_l', (0, (0, 0, 0)), (.3, (-38, 0, 0)), (.5, (-38, 0, 0)), (.8, (0, 0, 0)))
    a = r.anim('attack.broadside', 1.5)                                                  # both hands on the hilt, over the head, into the floor. Lands at .8
    a.rot('arm_r', (0, (-8, 0, 6)), (.5, (-172, -12, 4)), (.68, (-176, -12, 4)), (.8, (-52, -14, 0)), (1.15, (-50, -14, 0)), (1.5, (-8, 0, 6)))
    a.rot('arm_l', (0, (8, 30, -22)), (.5, (-168, 22, -4)), (.68, (-172, 22, -4)), (.8, (-54, 30, 0)), (1.15, (-52, 30, 0)), (1.5, (8, 30, -22)))
    a.rot('body', (0, (0, 0, 0)), (.5, (-18, 0, 0)), (.68, (-20, 0, 0)), (.8, (40, 0, 0)), (1.15, (38, 0, 0)), (1.5, (0, 0, 0)))
    a.rot('head', (0, (0, 0, 0)), (.5, (12, 0, 0)), (.8, (-30, 0, 0)), (1.15, (-28, 0, 0)), (1.5, (0, 0, 0)))
    a = r.anim('misc.whistle', 1.8)                                                      # the pipe that hangs on his chest
    a.rot('arm_l', (0, (8, 30, -22)), (.3, (-124, 46, 0)), (1.5, (-126, 46, 0)), (1.8, (8, 30, -22)))
    a.rot('head', (0, (0, 0, 0)), (.3, (-18, 0, 0)), (.8, (-22, 10, 0)), (1.2, (-22, -10, 0)), (1.5, (-18, 0, 0)), (1.8, (0, 0, 0)))
    a.rot('body', (0, (0, 0, 0)), (.3, (-8, 0, 0)), (1.5, (-8, 0, 0)), (1.8, (0, 0, 0))).rot('arm_r', (0, (-8, 0, 6)), (.4, (10, 0, 30)), (1.5, (10, 0, 30)), (1.8, (-8, 0, 6)))
    a = r.anim('misc.fog', .3)                                                           # he folds up and is gone
    a.scale('body', (0, (1, 1, 1)), (.18, (1.15, .8, 1.15)), (.3, (.6, .05, .6))).rot('body', (0, (0, 0, 0)), (.3, (0, 120, 0)))
    a = r.anim('misc.unfog', .3)
    a.scale('body', (0, (.6, .05, .6)), (.12, (1.15, .8, 1.15)), (.3, (1, 1, 1))).rot('body', (0, (0, -120, 0)), (.3, (0, 0, 0)))
    return r


ALL = (corsair, captain)
