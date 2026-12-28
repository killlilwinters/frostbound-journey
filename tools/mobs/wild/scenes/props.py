"""What the scenes for Moblab need besides the creatures: somebody who walks up, looks, tugs, falls and laughs, and a piece of cloud that rains away and grows back.

    python tools/mobs/wild/scenes/props.py

Nothing of this is in the game. The models lie with the others because Moblab looks nowhere else; their names begin with scene_, so that a build can leave them out."""
import importlib
import math
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[2]))
from wildkit import *                                                                     # noqa: E402

HOLD = 'hold_on_last_frame'
NONE, FULL = (0, 0, 0), (1, 1, 1)
ROOT = pathlib.Path(__file__).resolve().parents[4]

SKIN = ramp('#a87a5c', '#c0906f', '#d2a583', '#deb596', n=6)
COAT = dict(a=ramp('#6b5526', '#806630', '#94773a', '#a68948', n=6), b=ramp('#4f3550', '#61425f', '#74526f', '#86637f', n=6))
WOOL = dict(a=ramp('#35513f', '#41614c', '#4f725a', '#5f8369', n=6), b=ramp('#9a6a2c', '#b07d38', '#c39048', '#d2a35d', n=6))
FUR = ramp('#a59a88', '#b9ae9b', '#cbc0ad', '#dad0bf', n=6)
LEGS = ramp('#3f3831', '#4d453c', '#5b5248', n=5)
BOOTS = ramp('#33261d', '#433227', '#544033', n=5)


# ------------------------------------------------------------------------------------------------------ somebody
def pose(**bones): return bones


STAND = pose()
READY = pose(arm_r=(-62, -10, 0), arm_l=(-24, 0, 10), torso=(8, 14, 0), head=(-4, -12, 0), leg_r=(18, 0, 0), leg_l=(-20, 0, 0), hips=('y', -.8))
WOUND = pose(arm_r=(-148, 0, 10), arm_l=(-10, 0, 14), torso=(-8, 22, 0), head=(2, -18, 0), leg_r=(18, 0, 0), leg_l=(-20, 0, 0), hips=('y', -.6))
STRUCK = pose(arm_r=(-72, -18, 0), arm_l=(14, 0, 12), torso=(16, -14, 0), head=(-10, 12, 0), leg_r=(-14, 0, 0), leg_l=(20, 0, 0), hips=('y', -1))
TUG = pose(arm_r=(-86, -14, 0), arm_l=(-84, 22, 0), torso=(-8, 0, 0), head=(4, 0, 0), leg_r=(-26, 0, 0), leg_l=(8, 0, 0), hips=('y', -.8))
HEAVE = pose(arm_r=(-80, -16, 0), arm_l=(-78, 24, 0), torso=(-24, 5, 0), head=(14, -6, 5), leg_r=(-34, 0, 0), leg_l=(4, 0, 0), hips=('y', -2))
REEL = pose(arm_r=(-120, 0, 44), arm_l=(-96, 0, -52), torso=(-26, -10, -6), head=(-12, 14, 0), leg_r=(-34, 0, 0), leg_l=(16, 0, 0), hips=('y', -1.4))
LOW = pose(arm_r=(-58, -16, 0), arm_l=(-58, 16, 0), torso=(26, 0, 0), head=(-14, 0, 0), leg_r=(-10, 0, 0), leg_l=(16, 0, 0), hips=('y', -1))
LIFT = pose(arm_r=(-118, -12, 0), arm_l=(-118, 12, 0), torso=(-12, 0, 0), head=(-6, 0, 0), leg_r=(-14, 0, 0), leg_l=(12, 0, 0))
GRAB = pose(arm_r=(-96, 10, 0), arm_l=(-20, 0, -14), torso=(8, -16, 0), head=(-12, 14, 0), leg_r=(-10, 0, 0), leg_l=(12, 0, 0))
BENT = pose(arm_r=(-52, 0, 8), arm_l=(-52, 0, -8), torso=(34, 0, 0), head=(-12, 0, 0), leg_r=(-34, 0, 6), leg_l=(-34, 0, -6), hips=('y', -2.6))
SHAKE = pose(arm_r=(-52, 0, 8), arm_l=(-52, 0, -8), torso=(28, 0, 0), head=(-24, 0, 6), leg_r=(-34, 0, 6), leg_l=(-34, 0, -6), hips=('y', -2.2))
PICK = pose(arm_r=(-74, 6, 0), arm_l=(-30, 0, -8), torso=(58, 0, 0), head=(-16, 0, 0), leg_r=(-40, 0, 6), leg_l=(-40, 0, -6), hips=('y', -3.4))
LOOKS_AT_IT = pose(arm_r=(-84, -24, 0), torso=(-2, 0, 0), head=(26, -8, 0))
DOWN = pose(arm_r=(-10, 0, 26), arm_l=(-10, 0, -26), torso=(14, 0, 0), head=(44, 0, 0), leg_r=(8, 0, 4), leg_l=(-10, 0, -4), hips=('y', -.4))
SWAY = pose(arm_r=(-24, 0, 92), arm_l=(-10, 0, -70), torso=(6, 8, 12), head=(34, 8, 4), leg_r=(-12, 0, 10), leg_l=(6, 0, -6), hips=('y', -1))
YAWS = pose(arm_r=(-10, 0, 66), arm_l=(-30, 0, -96), torso=(-6, -8, -13), head=(30, -10, -4), leg_r=(10, 0, 6), leg_l=(-14, 0, -10), hips=('y', -1))
DROPS = pose(arm_r=(-150, 0, 30), arm_l=(-150, 0, -30), torso=(-10, 0, 0), head=(-16, 0, 0), leg_r=(-46, 0, 6), leg_l=(-30, 0, -6))
SITS = pose(arm_r=(-32, 0, 14), arm_l=(-32, 0, -14), torso=(4, 0, 0), head=(0, 0, 0), leg_r=(-84, 10, 0), leg_l=(-84, -10, 0), hips=('y', -10))
SITS_B = pose(arm_r=(-32, 0, 18), arm_l=(-32, 0, -18), torso=(0, 0, 0), head=(-10, 0, 0), leg_r=(-80, 12, 0), leg_l=(-88, -12, 0), hips=('y', -10))
PAYS = pose(arm_r=(-66, -20, 0), arm_l=(-32, 0, -18), torso=(20, 0, 0), head=(12, 0, 0), leg_r=(-84, 10, 0), leg_l=(-84, -10, 0), hips=('y', -10))
UP = pose(arm_r=(-140, -34, 0), torso=(-6, 0, 0), head=(-42, 0, 0))
PALM = pose(arm_r=(-140, -34, 0), arm_l=(-76, 14, 0), torso=(-6, 0, 0), head=(-34, 10, 0))
DUCKS = pose(arm_r=(-160, -30, 0), arm_l=(-160, 30, 0), torso=(14, 0, 0), head=(10, 0, 0), leg_r=(-16, 0, 0), leg_l=(10, 0, 0), hips=('y', -1))
WAVES = pose(arm_r=(-160, 0, 24), torso=(0, -6, 0), head=(-14, 8, 0))
WAVED = pose(arm_r=(-160, 0, -16), torso=(0, 2, 0), head=(-14, 4, 0))
BOWS = pose(torso=(20, 0, 0), head=(16, 0, 0))
PARTS = ('hips', 'torso', 'head', 'arm_r', 'arm_l', 'leg_r', 'leg_l')


def traveler(name, kind):
    r = Rig(name, 64, seed=71 if kind == 'a' else 75, visible=(3, 3))
    coat, wool = COAT[kind], WOOL[kind]
    root = r.bone('root')
    hips = root.bone('hips', (0, 12, 0))
    for side, sx in (('r', -1), ('l', 1)):
        leg = hips.bone(f'leg_{side}', (sx * 2, 12, 0))
        leg.cube((sx * 2 - 2, 5, -2), (4, 7, 4), lambda f: f.material(LEGS, grain=.5, fall=.8), mirror=sx > 0, share='leg')
        leg.cube((sx * 2 - 2, 0, -2), (4, 5, 4), lambda f: f.material(BOOTS, grain=.5, fall=.7), inflate=.2, mirror=sx > 0, share='boot')
    torso = hips.bone('torso', (0, 12, 0))

    def coat_(f):
        f.material(coat, grain=.6, fall=.9)
        f.rows(f.h - 2, f.h, FUR[1:4], jitter=1)
        f.front[1:-2, 4] = [mix(p, coat[0], .5) for p in f.front[1:-2, 4]]
    torso.cube((-4, 11, -2), (8, 13, 4), coat_, inflate=.25)
    torso.cube((-4, 22, -2), (8, 2, 4), lambda f: f.material(wool, grain=.6, fall=.5), inflate=.7)
    for side, sx in (('r', -1), ('l', 1)):
        arm = torso.bone(f'arm_{side}', (sx * 6, 22, 0))

        def sleeve(f):
            f.material(coat, grain=.6, fall=.9)
            f.rows(f.h - 2, f.h, FUR[1:4], jitter=1)
        arm.cube((sx * 6 - 2, 15, -2), (4, 9, 4), sleeve, mirror=sx > 0, share='arm')
        arm.cube((sx * 6 - 2, 12, -2), (4, 3, 4), lambda f: f.material(wool, grain=.5, fall=.6), inflate=-.1, mirror=sx > 0, share='mitten')
        arm.bone(f'hand_{side}', (sx * 6, 13, -1))
    head = torso.bone('head', (0, 24, 0))

    def face(f):
        f.material(SKIN, grain=.4, fall=.5)
        for x in (1, 5):
            f.front[4, x:x + 2] = [C('#e8e2d8'), C('#3b2d26')] if x == 1 else [C('#3b2d26'), C('#e8e2d8')]
        f.front[5, 3:5] = [mix(p, SKIN[0], .5) for p in f.front[5, 3:5]]
        f.front[6, 3:5] = [mix(p, '#8a4f42', .6) for p in f.front[6, 3:5]]
        hair = ramp('#4a3424', '#5c4230', n=4) if kind == 'a' else ramp('#7a4a26', '#91602f', n=4)
        for side in (f.right, f.left, f.back):
            for y in range(0, 6 if side is f.back else 5):
                for x in range(side.shape[1]):
                    if side is f.back or (x > 2 if side is f.right else x < 5):
                        side[y, x] = f.pick(hair)
    head.cube((-4, 24, -4), (8, 8, 8), face)

    def cap(f):
        f.material(wool, grain=.7, fall=.6)
        f.rows(f.h - 1, f.h, FUR[1:4], jitter=1)
    head.cube((-4, 29, -4), (8, 4, 8), cap, inflate=.5)
    head.cube((-1.5, 33, -1.5), (3, 3, 3), lambda f: f.material(FUR, grain=.8, fall=.8), inflate=.1)

    def clip(what, length, loop, *keys):
        """From pose to pose, slowly out of each and slowly into the next. Every part stands in every clip, so that none jumps where one clip follows another."""
        a = r.anim('misc.' + what, length, True if loop else HOLD)
        track = {b: [] for b in PARTS}
        down = []
        for (t0, p0), (t1, p1) in zip(keys, keys[1:]):
            n = max(1, round((t1 - t0) / .05))
            for i in range(n + (t1 == keys[-1][0])):
                k = i / n
                s = k * k * (3 - 2 * k)
                t = t0 + (t1 - t0) * k
                for b in PARTS:
                    u, v = (q.get(b, NONE) if b != 'hips' else NONE for q in (p0, p1))
                    track[b].append((t, tuple(u[c] + (v[c] - u[c]) * s for c in range(3))))
                u, v = (q.get('hips', ('y', 0))[1] for q in (p0, p1))
                down.append((t, (0, u + (v - u) * s, 0)))
        for b in PARTS:
            if b != 'hips':
                a.rot(b, *track[b])
        a.pos('hips', *down)

    BREATH = pose(torso=(1.4, 0, 0), head=(-1.4, 0, 0), arm_r=(0, 0, 2), arm_l=(0, 0, -2))
    clip('idle', 3.0, True, (0, STAND), (1.5, BREATH), (3, STAND))
    clip('look', 2.6, False, (0, STAND), (.4, pose(head=(4, 42, 0), torso=(0, 10, 0))), (1.1, pose(head=(4, 42, 0), torso=(0, 10, 0))), (1.5, pose(head=(6, -40, 0), torso=(0, -10, 0))), (2.1, pose(head=(6, -40, 0), torso=(0, -10, 0))), (2.6, STAND))
    step = [pose(leg_r=(34 * s, 0, 0), leg_l=(-34 * s, 0, 0), arm_r=(-28 * s, 0, 2), arm_l=(28 * s, 0, -2), torso=(3, 4 * s, 0), hips=('y', -.7 * abs(s))) for s in (0, 1, 0, -1, 0)]
    clip('walk', .8, True, *[(.2 * k, p) for k, p in enumerate(step)])
    dash = [pose(leg_r=(52 * s, 0, 0), leg_l=(-52 * s, 0, 0), arm_r=(-60 * s - 20, 0, 6), arm_l=(60 * s - 20, 0, -6), torso=(14, 6 * s, 0), head=(-8, 0, 0), hips=('y', -1.2 * abs(s) + .6)) for s in (0, 1, 0, -1, 0)]
    clip('run', .6, True, *[(.15 * k, p) for k, p in enumerate(dash)])
    clip('ready', .5, False, (0, STAND), (.5, READY))
    clip('guard', 1.6, True, (0, READY), (.8, {**READY, 'arm_r': (-68, -12, 0), 'hips': ('y', -1.3), 'torso': (10, 10, 0)}), (1.6, READY))
    clip('strike', .4, False, (0, READY), (.2, WOUND), (.32, STRUCK), (.4, STRUCK))
    clip('tug', 1.0, True, (0, STRUCK), (.2, TUG), (.35, HEAVE), (.5, TUG), (.7, HEAVE), (.85, TUG), (1.0, STRUCK))
    clip('reel', 1.3, False, (0, STRUCK), (.18, REEL), (.4, {**REEL, 'arm_r': (-90, 0, 60), 'arm_l': (-120, 0, -34), 'torso': (-14, 12, 6)}), (.8, {**STAND, 'torso': (12, 0, 0), 'head': (-10, 0, 0), 'hips': ('y', -.8)}), (1.3, STAND))
    clip('lever', 2.4, False, (0, STAND), (.35, LOW), (.5, LOW), (.72, LIFT), (1.9, LIFT), (2.4, STAND))
    clip('grab', .8, False, (0, STAND), (.25, GRAB), (.4, GRAB), (.8, READY))
    clip('hit', .9, False, (0, READY), (.26, WOUND), (.38, STRUCK), (.5, STRUCK), (.9, READY))
    clip('lower', .7, False, (0, READY), (.7, STAND))
    clip('bow', 1.8, False, (0, STAND), (.5, BOWS), (1.1, BOWS), (1.8, STAND))
    ha = [(.5 + .14 * k, SHAKE if k % 2 else BENT) for k in range(11)]
    clip('laugh', 2.4, False, (0, STAND), *ha, (2.4, BENT))
    clip('bent', 1.6, True, (0, BENT), (.8, {**BENT, 'head': (-18, 6, 0)}), (1.6, BENT))
    clip('take', 2.4, False, (0, BENT), (.45, PICK), (.7, PICK), (1.3, LOOKS_AT_IT), (2.4, LOOKS_AT_IT))
    clip('startle', .6, False, (0, STAND), (.12, pose(head=(20, 0, 0), arm_r=(-20, 0, 34), arm_l=(-20, 0, -34), hips=('y', .8))), (.35, DOWN), (.6, DOWN))
    clip('watch', 1.6, True, (0, DOWN), (.4, {**DOWN, 'head': (42, 26, 0), 'torso': (14, 10, 0)}), (.8, DOWN), (1.2, {**DOWN, 'head': (42, -26, 0), 'torso': (14, -10, 0)}), (1.6, DOWN))
    clip('totter', .8, True, (0, DOWN), (.2, SWAY), (.4, DOWN), (.6, YAWS), (.8, DOWN))
    clip('drop', .7, False, (0, DOWN), (.2, DROPS), (.45, DROPS), (.7, SITS))
    clip('sit', 1.6, True, (0, SITS), (.8, SITS_B), (1.6, SITS))
    clip('peer', 2.4, False, (0, SITS), (.4, {**SITS, 'head': (30, 40, 0), 'torso': (6, 14, 0)}), (1.0, {**SITS, 'head': (30, 40, 0), 'torso': (6, 14, 0)}), (1.5, {**SITS, 'head': (30, -40, 0), 'torso': (6, -14, 0)}), (2.0, {**SITS, 'head': (30, -40, 0), 'torso': (6, -14, 0)}), (2.4, SITS))
    clip('pay', 1.6, False, (0, SITS), (.4, PAYS), (.9, PAYS), (1.6, SITS))
    clip('off', .7, False, (0, SITS), (.3, {**BENT, 'arm_r': (-70, 0, 40), 'arm_l': (-70, 0, -40)}), (.45, BENT), (.7, STAND))
    clip('up', .7, False, (0, STAND), (.7, UP))
    clip('gaze', 2.0, True, (0, UP), (1, {**UP, 'head': (-46, 6, 0)}), (2, UP))
    clip('palm', 1.2, False, (0, UP), (.6, PALM), (1.2, PALM))
    clip('soaked', 2.4, False, (0, PALM), (.5, PALM), (.7, DUCKS), (1.7, DUCKS), (2.0, pose(head=(10, 24, 0), torso=(6, 0, 0))), (2.1, pose(head=(10, -24, 0), torso=(6, 0, 0))), (2.2, pose(head=(6, 14, 0))), (2.4, STAND))
    clip('wave', 1.8, False, (0, STAND), (.35, WAVES), (.55, WAVED), (.75, WAVES), (.95, WAVED), (1.15, WAVES), (1.35, WAVED), (1.8, STAND))
    return r


# ------------------------------------------------------------------------------------------------------ cloud that rains away
def columns():
    """As Thunderray.plan does it: three deep in the middle, then two, then one; the outermost first, each from the top."""
    out = []
    for ring in range(4):
        for x in range(-ring, ring + 1):
            for z in range(-ring, ring + 1):
                if max(abs(x), abs(z)) == ring and abs(x) + abs(z) <= 5:
                    out = [(x, y, z) for y in range(0, -min(3, 4 - ring), -1)] + out
    return out


def cloud(rains=1.5, back=10.0, long=16.0):
    """The blocks that go: from the first second on, and again from {@code back} on."""
    skin = np.array(Image.open(ROOT / 'src/main/resources/assets/frostbound/textures/block/cloud_block.png').convert('RGBA'))[:16, :16]
    r = Rig('scene_cloud', 64, seed=3, visible=(6, 6))
    root = r.bone('root')
    a = r.anim('misc.rain', long, HOLD)
    still = r.anim('misc.idle', 1.0, True)
    all_ = columns()

    def block(f):
        for face in f.all():
            face[:] = skin
    for k, (x, y, z) in enumerate(all_):
        b = f'b{k}'
        root.bone(b, (16 * x, 16 * y - 8, 16 * z)).cube((16 * x - 8, 16 * y - 16, 16 * z - 8), (16, 16, 16), block, share='block')
        t, u = rains * k / len(all_), back + (len(all_) - 1 - k) * .05
        a.scale(b, (0, FULL), (t + .001, FULL), (t + .16, NONE), (u, NONE), (u + .2, FULL), (long, FULL))
        a.pos(b, (0, NONE), (t + .001, NONE), (t + .16, (0, -9, 0)), (t + .2, NONE), (long, NONE))
        still.scale(b, (0, FULL), (1, FULL))
    return r


def shadow():
    """What one sees of the ray on the ground: the picture that ReefsLooks lays over it in the game."""
    outline = importlib.import_module('wild.spun_sugar_cloud_reefs').outline
    r = Rig('scene_shadow', 320, seed=1, visible=(6, 1))
    r.bone('root').cube((-40, .3, -34), (80, 0, 80), lambda f: f.top.__setitem__(slice(None), outline()[::-1]))
    r.anim('misc.idle', 1.0, True).scale('root', (0, FULL), (1, FULL))
    return r


def sweet():
    """The candy stick the stoat brings: a block has no picture of its own that a hand could hold in Moblab."""
    KNIT = importlib.import_module('wild.santas_realm').KNIT['red'][3:]
    r = Rig('scene_sweet', 16, seed=2, visible=(1, 1))

    def stripes(f):
        f.material(ramp('#d8d0c4', '#efe9df', n=4), grain=.4)
        for a in f.all():
            for y in range(a.shape[0]):
                for x in range(a.shape[1]):
                    if (x + y) % 3 == 0:
                        a[y, x] = f.pick(KNIT)
    r.bone('root').cube((-2, 0, -.5), (4, 1, 1), stripes, inflate=.2)
    r.anim('misc.idle', 1.0, True).scale('root', (0, FULL), (1, FULL))
    return r


if __name__ == '__main__':
    for rig in (traveler('scene_traveler', 'a'), traveler('scene_friend', 'b'), cloud(), shadow(), sweet()):
        rig.bake().export(ASSETS)
        print(rig.name, sum(len(b.cubes) for b in rig.bones), 'cubes')
