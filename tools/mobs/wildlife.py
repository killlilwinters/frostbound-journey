"""Wildlife and defenders: reindeer, festive llama, festive snow golem, nutcracker golem, sled."""
import math

from riglib import C, Rig, mix, ramp

GOLD = ramp('#7a4a12', '#d9971f', '#ffe27a', n=5)
RED = ramp('#5e0d12', '#a81a1f', '#d93a34', n=5)
GREEN = ramp('#123d1e', '#1f6b32', '#3d9a4a', n=5)
WHITE = ramp('#b9c3cf', '#e6ecf2', '#ffffff', n=5)
BLACK = ramp('#0c0d12', '#1c1e27', '#343846', n=5)
STRAP = ramp('#4c1d12', '#8a3a22', '#a9512f', n=4)


# ------------------------------------------------------------------------------------------------------- reindeer
def reindeer():
    r = Rig('reindeer', 128, seed=11, visible=(3, 3))
    coat = ramp('#4f3626', '#7b5a44', '#93705a', n=5)
    pale = ramp('#a39d95', '#cfcac2', '#ece8e1', n=4)
    horn = ramp('#6f5a35', '#a48a57', '#c9b27e', n=4)
    hoof = ramp('#17120f', '#2a211c', n=3)

    def body(f):
        f.material(coat, grain=0.8, fall=0.9, streak=0.25)
        # Dappled winter flanks, pale belly and rump.
        for side in ('right', 'left'):
            a = getattr(f, side)
            for x, y in ((4, 2), (8, 3), (12, 2), (15, 4), (6, 5), (10, 5)):
                a[y, x] = mix(coat[-1], pale[1], 0.45)
            a[-2:, :] = [[f.pick(pale[:3]) for _ in range(a.shape[1])] for _ in range(2)]
            for x in range(a.shape[1]):
                if f.rng.random() < .55:
                    a[-3, x] = f.pick(pale[:2])
        f.bottom[:] = [[f.pick(pale[:2]) for _ in range(f.w)] for _ in range(f.d)]
        f.back[3:8, 3:7] = [[f.pick(pale[1:]) for _ in range(4)] for _ in range(5)]
        f.front[4:, 2:8] = [[f.pick(pale) for _ in range(6)] for _ in range(6)]

    root = r.bone('root')
    b = root.bone('body', (0, 16, 0))
    b.cube((-5, 11, -9), (10, 10, 18), body)
    b.cube((-3.5, 12, -11), (7, 7, 2), lambda f: f.material(pale, grain=0.9, fall=1.0, streak=0.6))
    tail = b.bone('tail', (0, 20, 9), (18, 0, 0))
    tail.cube((-1.5, 16, 9), (3, 5, 2), lambda f: f.material(coat, streak=.3).stamp('back', 0, 2, ['WWW', 'WWW', '.W.'], {'W': pale[-1]}))

    def leg(f):
        f.material(coat[:4], grain=0.6, fall=1.0, streak=0.2)
        f.rows(8, 9, pale[:3])
        f.rows(f.h - 2, f.h, hoof)
        f.bottom[:] = C(hoof[0])

    def haunch(f):
        f.material(coat, grain=0.7, fall=1.2, streak=0.25)
    for side, sx in (('r', -1), ('l', 1)):
        m = sx > 0
        fl = root.bone(f'leg_f{side}', (sx * 3, 13, -6.5))
        fl.cube((sx * 3 - 1.5, 0, -8), (3, 13, 3), leg, mirror=m, share='leg')
        hl = root.bone(f'leg_h{side}', (sx * 3, 14, 6))
        hl.cube((sx * 3 - 1.5, 0, 5.4), (3, 11, 3), leg, mirror=m, share='hleg')
        hl.cube((sx * 3.35 - 2, 9, 3.2), (4, 8, 6), haunch, mirror=m, share='haunch')

    neck = b.bone('neck', (0, 18, -7), (32, 0, 0))

    def neck_p(f):
        f.material(coat, grain=0.7, fall=-0.3, streak=0.4)
        f.front[2:, 1:4] = [[f.pick(pale) for _ in range(3)] for _ in range(f.h - 2)]
    neck.cube((-2.5, 16, -10), (5, 13, 5), neck_p)

    def collar(f):
        f.material(STRAP, grain=.4, fall=.3)
        f.top[:] = 0
        f.bottom[:] = 0
    col = neck.bone('collar', (0, 19, -8))
    col.cube((-2.5, 20, -10), (5, 2, 5), collar, inflate=0.35)

    def bell(f):
        f.plate(GOLD)
        for s in f.sides():
            s[-1, :] = C(GOLD[1])
        f.stamp('front', 0, 1, ['.h.'], {'h': '#fff3b8'})
        f.bottom[1, 1] = C('#3a2408')
    be = col.bone('bell', (0, 20, -11))
    be.cube((-1.5, 16.5, -12.5), (3, 3, 3), bell)
    be.cube((-1, 19.5, -12), (2, 1, 2), lambda f: f.plate(GOLD))
    be.cube((-.5, 15.6, -11.5), (1, 1, 1), lambda f: f.flat(GOLD[0]))

    head = neck.bone('head', (0, 28, -8), (-32, 0, 0))

    def skull(f):
        f.material(coat, grain=0.6, fall=0.5, streak=0.2)
        for s, col0 in (('right', 4), ('left', 1)):
            f.stamp(s, col0, 1, ['kk', 'kW'] if s == 'right' else ['kk', 'Wk'], {'k': '#120d0b', 'W': '#f4f0ea'})
            f.stamp(s, col0 - (1 if s == 'right' else 0), 3, ['ppp'], {'p': pale[1]})
        f.bottom[:] = [[f.pick(pale[:2]) for _ in range(f.w)] for _ in range(f.d)]
    head.cube((-3, 26, -13), (6, 6, 7), skull)

    def snout(f):
        f.material(coat[:4], grain=0.5, fall=0.2)
        f.rows(2, 4, pale[1:])
        f.bottom[:] = C(pale[1])
        f.front[:] = [[f.pick(coat[:2]) for _ in range(4)] for _ in range(4)]
        f.front[2:] = [[f.pick(pale[1:]) for _ in range(4)] for _ in range(2)]
        f.right[2, 1:4] = f.left[2, 0:3] = C('#5b4334')
    head.cube((-2, 26, -17), (4, 4, 4), snout)
    nb = head.bone('nose_black', (0, 29, -17))
    nb.cube((-1.5, 28.4, -17.6), (3, 2, 1), lambda f: f.material(ramp('#0d0a0a', '#2e2624', n=3), grain=.5))
    nr = head.bone('nose_red', (0, 29, -17))
    nr.cube((-1.5, 28.1, -18.6), (3, 3, 2), lambda f: f.material(ramp('#c40f10', '#ff3222', '#ff9a72', n=4), grain=.4, top=1).glow_all())

    def ear(f):
        f.material(coat, grain=.5)
        f.stamp('front', 1, 0, ['pp'], {'p': '#b98f7e'})
    for side, sx in (('r', -1), ('l', 1)):
        e = head.bone(f'ear_{side}', (sx * 3, 31, -8), (0, 0, -sx * 18))
        e.cube((sx * 3 if sx > 0 else -7, 30, -8.5), (4, 2, 1), ear, mirror=sx > 0, share='ear')

        # Branching antlers: main beam sweeping back and up, brow tine, three crown points.
        an = head.bone(f'antler_{side}', (sx * 1.5, 32, -8), (-8, 0, -sx * 14))

        def bone_p(f):
            f.material(horn, grain=0.7, fall=1.0, streak=.3)

        def tip(f):
            f.material(horn[1:], grain=0.4, fall=.8)
            for s in f.sides():
                s[0, :] = C('#e3d3a6')

        def bx(x, y, z, w, h, d, p, key):
            x0 = x if sx > 0 else -x - w
            an.cube((x0, y, z), (w, h, d), p, mirror=sx > 0, share='an_' + key)
        bx(.5, 31.5, -9, 2, 5, 2, bone_p, 'base')
        bx(1.5, 35, -11, 1, 1, 3, tip, 'brow')
        bx(1.5, 36, -12, 1, 4, 1, tip, 'browup')
        bx(1.5, 35.5, -8, 5, 2, 2, bone_p, 'beam')
        bx(5.5, 37, -8, 2, 6, 2, bone_p, 'main')
        bx(3, 37.5, -7.5, 1, 4, 1, tip, 't1')
        bx(6, 42, -10.5, 1, 1, 3, tip, 'fork')
        bx(6, 43, -10.5, 1, 4, 1, tip, 'forkup')
        bx(6, 43, -6.5, 1, 5, 1, tip, 'top')
        bx(7.5, 39.5, -7.5, 2, 1, 1, tip, 'out')
        bx(9, 40, -7.5, 1, 3, 1, tip, 'outup')

    # Saddle: hidden unless the reindeer wears one.
    leather = ramp('#4a2413', '#7d4223', '#a4622f', n=5)
    s = b.bone('saddle', (0, 21, 0))

    def blanket(f):
        f.material(RED, grain=.4, fall=.3)
        for side in ('right', 'left'):
            a = getattr(f, side)
            a[-1, :] = C(GOLD[3])
            a[-3, :] = [f.pick([GREEN[2], GREEN[3]]) for _ in range(a.shape[1])]
            a[:, 0] = a[:, -1] = C(GOLD[2])
            for x in range(1, a.shape[1] - 1, 3):
                a[2, x] = C('#ffffff')
        f.top[0, :] = f.top[-1, :] = C(GOLD[3])
        f.bottom[:] = 0
        f.front[:] = 0
        f.back[:] = 0
    s.cube((-5, 14, -5), (10, 7, 10), blanket, inflate=0.45)
    s.cube((-3.5, 21.4, -3.5), (7, 2, 7), lambda f: f.material(leather, grain=.5, fall=.5))
    s.cube((-2.5, 23, -3.7), (5, 2, 1), lambda f: f.plate(leather))
    s.cube((-3, 23, 2.7), (6, 2, 1), lambda f: f.plate(leather))
    for side, sx in (('r', -1), ('l', 1)):
        s.cube((sx * 5.6 - .5, 9.5, -1), (1, 5, 2), lambda f: f.material(STRAP).rows(3, 5, ['#8b93a1', '#c9d1dc']), mirror=sx > 0, share='stirrup')

    a = r.anim('misc.idle', 4.0, True)
    a.wave('neck', (1.6, 0, 0)).wave('tail', (4, 6, 0), cycles=2).wave('ear_l', (0, 0, 7), phase=.2, cycles=2)
    a.wave('ear_r', (0, 0, 7), phase=.6, cycles=1)
    a = r.anim('misc.graze', 5.0, False)
    a.rot('neck', (0, (0, 0, 0)), (.8, (72, 0, 0)), (4.2, (72, 0, 0)), (5, (0, 0, 0)))
    a.rot('head', (0, (0, 0, 0)), (.8, (-22, 0, 0)), (1.4, (-14, 0, 0)), (2.0, (-24, 0, 0)), (2.6, (-14, 0, 0)), (3.2, (-24, 0, 0)),
          (4.2, (-20, 0, 0)), (5, (0, 0, 0)))
    a = r.anim('move.leap', 0.6, 'hold_on_last_frame')
    for l in ('leg_fl', 'leg_fr'):
        a.rot(l, (0, (0, 0, 0)), (.25, (-62, 0, 0)), (.6, (-48, 0, 0)))
    for l in ('leg_hl', 'leg_hr'):
        a.rot(l, (0, (0, 0, 0)), (.25, (58, 0, 0)), (.6, (40, 0, 0)))
    a.rot('body', (0, (0, 0, 0)), (.25, (-12, 0, 0)), (.6, (-4, 0, 0)))
    a = r.anim('attack.rear', 0.7)
    a.rot('neck', (0, (0, 0, 0)), (.2, (-18, 0, 0)), (.38, (52, 0, 0)), (.7, (0, 0, 0)))
    a.rot('head', (0, (0, 0, 0)), (.38, (34, 0, 0)), (.7, (0, 0, 0)))
    a = r.anim('move.jingle', 0.5, True)
    a.wave('bell', (14, 0, 10), steps=8)
    return r


# -------------------------------------------------------------------------------------------------- festive llama
def festive_llama():
    r = Rig('festive_llama', 128, seed=23)
    wool = ramp('#a8987a', '#d8caa9', '#f3ead2', n=5)
    skin = ramp('#8d7a5c', '#b9a582', n=3)

    def fleece(f):
        f.material(wool, grain=1.0, fall=.9)
        f.speckle([wool[0], wool[1]], .06)

    def head_p(f):
        fleece(f)
        f.stamp('front', 0, 3, ['kW....Wk', 'kk....kk'], {'k': '#1a1411', 'W': '#fbf7ee'})
        f.stamp('right', 5, 3, ['k'], {'k': '#1a1411'})
        f.stamp('left', 0, 3, ['k'], {'k': '#1a1411'})

    def snout(f):
        f.material(wool[1:4], grain=.5)
        f.stamp('front', 0, 0, ['.kk.', '.nn.', 'dddd'], {'k': '#3a2a22', 'n': '#5a4236', 'd': skin[0]})
    root = r.bone('root')
    b = root.bone('body', (0, 15, 0))
    b.cube((-6, 11, -8), (12, 10, 18), fleece)
    tail = b.bone('tail', (0, 19, 10), (20, 0, 0))
    tail.cube((-2, 15, 9.5), (4, 5, 2), fleece)

    def leg(f):
        f.material(wool[:4], grain=.8, fall=1.0)
        f.rows(f.h - 2, f.h, ['#6d5a42', '#7d694d'])
    for side, sx in (('r', -1), ('l', 1)):
        for fr, z in (('f', -6), ('h', 6)):
            bn = root.bone(f'leg_{fr}{side}', (sx * 3.5, 12, z))
            bn.cube((sx * 3.4 - 2, 0, z - 1.8), (4, 13, 4), leg, mirror=sx > 0, share='leg')

    neck = b.bone('neck', (0, 19, -7), (6, 0, 0))
    neck.cube((-3.5, 17, -11), (7, 14, 6), fleece)
    head = neck.bone('head', (0, 30, -8), (-6, 0, 0))
    head.cube((-4, 28, -12), (8, 8, 6), head_p)
    head.cube((-2, 29, -16), (4, 4, 4), snout)

    def ear(f):
        fleece(f)
        f.stamp('front', 1, 1, ['p', 'p', 'p'], {'p': '#cfa18c'})
    for side, sx in (('r', -1), ('l', 1)):
        e = head.bone(f'ear_{side}', (sx * 2.5, 36, -8), (0, 0, -sx * 4))
        e.cube((sx * 2.5 - 1.5, 36, -9), (3, 4, 2), ear, mirror=sx > 0, share='ear')
        # Brass cheek bells on a red cord.
        bl = head.bone(f'cheek_bell_{side}', (sx * 4.3, 31, -9))
        bl.cube((sx * 4.3 - .5, 29.5, -9.5), (1, 1, 1), lambda f: f.flat(RED[3]), share='cord')
        bl.cube((sx * 4.3 - 1, 27.5, -10), (2, 2, 2), lambda f: f.plate(GOLD), share='bell')

    # Halter band with a holly sprig on the brow.
    def halter(f):
        f.material(GREEN, grain=.4, fall=0)
        for s in f.sides():
            for x in range(0, s.shape[1], 3):
                s[0, x] = C(RED[3])
            s[1, 1::3] = C(GOLD[3])
        f.top[:] = 0
        f.bottom[:] = 0
    head.cube((-4, 33, -12), (8, 2, 6), halter, inflate=.3)
    head.cube((-1.5, 34, -13.1), (3, 3, 1), lambda f: f.flat('#00000000').stamp('front', 0, 0, ['g.g', 'grg', '.r.'],
              {'g': GREEN[3], 'r': '#e8352c'}).stamp('back', 0, 0, ['g.g', 'ggg'], {'g': GREEN[2]}))

    # Knitted scarf ring and hanging tails around the neck.
    def knit(f):
        for s in f.sides():
            h, w = s.shape[:2]
            for y in range(h):
                for x in range(w):
                    band = (y + (x // 2) % 2) % 4
                    s[y, x] = f.pick({0: GREEN[1:4], 1: GREEN[2:5], 2: RED[2:5], 3: GOLD[2:4]}[band])
        f.top[:] = C(GREEN[2])
        f.bottom[:] = C(GREEN[1])
    scarf = neck.bone('scarf', (0, 21, -8))
    scarf.cube((-3.5, 19, -11), (7, 4, 6), knit, inflate=.6)

    def tail_p(f):
        for s in f.sides():
            for y in range(s.shape[0]):
                pal = [GREEN[1:4], RED[2:5], GOLD[2:4], GREEN[2:4]][(y // 2) % 4]
                for x in range(s.shape[1]):
                    s[y, x] = f.pick(pal)
            s[-1, ::2] = 0
    scarf.cube((-2.5, 12, -12.2), (2, 8, 1), tail_p, share='tail1')
    scarf.cube((.5, 14, -12.2), (2, 8, 1), tail_p, share='tail1')

    # Holiday blanket with a fringed edge.
    def blanket(f):
        for s in (f.right, f.left):
            h, w = s.shape[:2]
            for y in range(h):
                for x in range(w):
                    s[y, x] = f.pick(GREEN[1:4])
            s[:, 0] = s[:, -1] = C(GOLD[3])
            s[:, 1] = s[:, -2] = [f.pick(RED[2:4]) for _ in range(h)]
            s[-2, :] = C(GOLD[3])
            s[-3, :] = [f.pick(RED[1:4]) for _ in range(w)]
            s[-1, ::2] = 0
            s[-1, 1::2] = [f.pick([GREEN[3], GOLD[3]]) for _ in range(len(s[-1, 1::2]))]
            for x in range(3, w - 3, 3):
                s[2, x] = C(WHITE[4])
                s[3, x - 1] = s[3, x] = s[3, x + 1 if x + 1 < w else x] = C(WHITE[3])
                s[4, x] = C(WHITE[4])
        t = f.top
        for y in range(t.shape[0]):
            for x in range(t.shape[1]):
                t[y, x] = f.pick(GREEN[2:5])
        t[0] = t[-1] = C(GOLD[3])
        t[1] = t[-2] = [f.pick(RED[2:5]) for _ in range(t.shape[1])]
        f.front[:] = 0
        f.back[:] = 0
        f.bottom[:] = 0
    b.bone('blanket', (0, 21, 0)).cube((-6, 13, -6), (12, 8, 13), blanket, inflate=.5)

    wood = ramp('#4a2f18', '#7a5230', '#9a6d42', n=5)

    def pack(f):
        f.plate(wood)
        for s in f.sides():
            s[3, :] = C(wood[0])
        for side in ('right', 'left'):
            f.stamp(side, f.d // 2 - 1, 2, ['gg', 'gG', 'gg'], {'g': GOLD[3], 'G': GOLD[0]})
    p = b.bone('packs', (0, 18, 3))
    p.cube((-9.2, 12.5, -1), (3, 8, 8), pack, share='pack')
    p.cube((6.2, 12.5, -1), (3, 8, 8), pack, share='pack', mirror=True)

    def gift(col, rib):
        def paint(f):
            f.material(col, grain=.4, fall=.4)
            for s in f.sides():
                s[:, s.shape[1] // 2 - 1:s.shape[1] // 2 + 1] = C(rib)
            f.top[f.d // 2 - 1:f.d // 2 + 1, :] = C(rib)
            f.top[:, f.w // 2 - 1:f.w // 2 + 1] = C(rib)
        return paint
    p.cube((-4, 21.5, 0), (6, 4, 6), gift(RED, GOLD[3]))
    p.cube((-2, 25.5, 1), (4, 3, 4), gift(ramp('#1c3f86', '#2f66c4', '#5b93ea', n=5), '#f2f6ff'))

    a = r.anim('misc.idle', 4.0, True)
    a.wave('neck', (1.3, 0, 0)).wave('ear_l', (0, 0, 6), cycles=2).wave('ear_r', (0, 0, 6), phase=.4)
    a.wave('tail', (3, 7, 0), cycles=2).wave('cheek_bell_l', (0, 0, 5), cycles=2).wave('cheek_bell_r', (0, 0, 5), phase=.3, cycles=2)
    a = r.anim('attack.spit', .5)
    a.rot('neck', (0, (0, 0, 0)), (.15, (-16, 0, 0)), (.3, (14, 0, 0)), (.5, (0, 0, 0)))
    return r


# --------------------------------------------------------------------------------------------- festive snow golem
def festive_snow_golem():
    r = Rig('festive_snow_golem', 64, seed=31)
    snow = ramp('#a9bdd2', '#dbe7f2', '#ffffff', n=5)
    twig = ramp('#3b2616', '#5f4127', '#7b5a37', n=4)

    def ball(f):
        f.material(snow, grain=.7, fall=1.0, top=1.2)

    def belly(f):
        ball(f)
        f.stamp('front', 4, 2, ['kk', 'kK', '..', '..', 'kk', 'kK'], {'k': '#15171d', 'K': '#3d424f'})
    root = r.bone('root')
    base = root.bone('base', (0, 0, 0))
    base.cube((-6, 0, -6), (12, 11, 12), ball)
    mid = base.bone('mid', (0, 11, 0))
    mid.cube((-5, 10.5, -5), (10, 9, 10), belly)
    head = mid.bone('head', (0, 19.5, 0))

    def face(f):
        ball(f)
        f.stamp('front', 0, 0, ['........', '.kk..kk.', '.kw..kw.', '........', '........', '.k....k.', '..kkkk..'],
                {'k': '#15171d', 'w': '#ffffff'})
    head.cube((-4, 19, -4), (8, 8, 8), face)
    head.cube((-1, 22, -8), (2, 2, 4), lambda f: f.material(ramp('#b4500f', '#ec7a1c', '#ffa23e', n=4), grain=.4))
    # Rosy cheeks
    head.cube((-4, 20.7, -4.15), (2, 1, 0), lambda f: f.flat('#f0a6a6'), share='cheek')
    head.cube((2, 20.7, -4.15), (2, 1, 0), lambda f: f.flat('#f0a6a6'), share='cheek')

    def brim(f):
        f.material(BLACK, grain=.4, top=.8)
    hat = head.bone('hat', (0, 27, 0), (0, 0, 5))
    hat.cube((-5.5, 26.6, -5.5), (11, 1, 11), brim)

    def crown(f):
        f.material(BLACK, grain=.4, top=.8)
        f.rows(4, 6, RED[2:5])
        f.stamp('front', 2, 3, ['.gg.', 'gRRg', '.gg.'], {'g': GREEN[3], 'R': '#f04a3c'})
    hat.cube((-3.5, 27.6, -3.5), (7, 6, 7), crown)

    def scarf(f):
        for s in f.sides():
            for x in range(s.shape[1]):
                for y in range(s.shape[0]):
                    s[y, x] = f.pick(RED[2:5] if (x // 2) % 2 else WHITE[2:5])
        f.top[:] = C(RED[2])
        f.bottom[:] = C(RED[0])
    sc = mid.bone('scarf', (0, 18.5, 0))
    sc.cube((-4.5, 17.8, -4.5), (9, 2, 9), scarf, inflate=.8)
    sc.cube((1.5, 11.5, -6.2), (3, 7, 1), scarf)
    for side, sx in (('r', -1), ('l', 1)):
        arm = mid.bone(f'arm_{side}', (sx * 5, 17, 0), (0, 0, -sx * 32))

        def st(f):
            f.material(twig, grain=.7)

        def bx(x, y, z, w, h, d, key):
            arm.cube((x if sx > 0 else -x - w, y, z), (w, h, d), st, mirror=sx > 0, share='tw' + key)
        bx(4.5, 16.5, -.5, 9, 1, 1, 'a')
        bx(11, 17.5, -.5, 1, 3, 1, 'b')
        bx(9.5, 14.5, -.5, 1, 2, 1, 'c')

        def mitten(f):
            f.material(GREEN, grain=.4)
            f.rows(0, 1, WHITE[2:])
        arm.cube((13 if sx > 0 else -16, 15.5, -1.5), (3, 3, 3), mitten, mirror=sx > 0, share='mitt')
    a = r.anim('misc.idle', 3.0, True)
    a.wave('mid', (0, 0, 1.5)).wave('head', (0, 0, -2), phase=.1).wave('arm_l', (0, 0, 5), phase=.2).wave('arm_r', (0, 0, 5), phase=.7)
    a = r.anim('attack.throw', 0.35)
    a.rot('arm_r', (0, (0, 0, 0)), (.1, (0, -50, 40)), (.2, (0, 70, 0)), (.35, (0, 0, 0)))
    a.rot('mid', (0, (0, 0, 0)), (.1, (0, 18, 0)), (.2, (0, -22, 0)), (.35, (0, 0, 0)))
    return r


# ----------------------------------------------------------------------------------------------- nutcracker golem
def nutcracker_golem():
    r = Rig('nutcracker_golem', 128, seed=41, visible=(4, 5))
    skin = ramp('#b98a63', '#e3b88d', '#f4d3ab', n=4)
    coat = ramp('#6d0f14', '#b01d20', '#dc3a31', n=5)
    navy = ramp('#12142b', '#1f2348', '#343a6b', n=5)
    boot = ramp('#08090d', '#15171f', '#2f3340', n=5)
    brass = ramp('#6d4310', '#c98a22', '#ffe07c', n=5)

    root = r.bone('root')
    hip = root.bone('hips', (0, 18, 0))

    def pelvis(f):
        f.material(navy, grain=.4)
        f.rows(0, 2, brass[1:4])
        f.stamp('front', f.w // 2 - 2, 0, ['GGGG', 'GddG'], {'G': brass[4], 'd': brass[0]})
    hip.cube((-5.5, 17, -3.5), (11, 4, 7), pelvis, inflate=.12)
    for side, sx in (('r', -1), ('l', 1)):
        leg = hip.bone(f'leg_{side}', (sx * 3, 18, 0))

        def thigh(f):
            f.material(navy, grain=.5, fall=.8)
            col = f.left if sx > 0 else f.right
            for fc in (f.right, f.left):
                fc[:, f.d // 2 - 1] = C(brass[3])
        leg.cube((sx * 3 - 2.5, 7, -2.5), (5, 11, 5), thigh, mirror=sx > 0, share='thigh')

        def boot_p(f):
            f.material(boot, grain=.4, fall=.6, top=1)
            f.rows(0, 1, brass[2:4])
            f.rows(f.h - 1, f.h, boot[:1])
            f.front[2:5, 1] = C(boot[4])
        leg.cube((sx * 3 - 3, 0, -3), (6, 7, 6), boot_p, mirror=sx > 0, share='boot')
        leg.cube((sx * 3 - 3, 0, -5), (6, 3, 2), lambda f: f.material(boot, grain=.4, top=1.2), mirror=sx > 0, share='toe')

    torso = hip.bone('torso', (0, 20, 0))

    def coat_p(f):
        f.material(coat, grain=.45, fall=.7)
        h = f.h
        for i, y in enumerate((2, 5, 8, 11)):      # gold frogging across the chest
            f.stamp('front', 2, y, ['GgggWWgggG'[:10]], {'G': brass[4], 'g': brass[2], 'W': brass[4]})
        f.front[:, 6:8] = [[C(brass[1 + (y % 2)]) for _ in range(2)] for y in range(h)]
        for y in (2, 5, 8, 11):
            f.front[y, 6:8] = C('#fff1b0')
        # White cross belts on the back
        for y in range(h):
            x = int(1 + y * (f.w - 3) / (h - 1))
            f.back[y, x:x + 2] = C(WHITE[3])
            f.back[y, f.w - 2 - x:f.w - x] = C(WHITE[2])
        for fc in (f.right, f.left):
            fc[-1, :] = C(brass[2])
    torso.cube((-7, 20, -4), (14, 14, 8), coat_p)
    # coat tails
    torso.cube((-6, 15, 3.3), (12, 6, 1), lambda f: f.material(coat, grain=.4).stamp('back', 0, 5, ['G' * 12], {'G': brass[3]}))

    # wind-up key in the back
    key = torso.bone('key', (0, 28, 4))
    key.cube((-1, 27, 4), (2, 2, 3), lambda f: f.plate(brass))
    key.cube((-5, 25.5, 7), (4, 5, 1), lambda f: f.plate(brass).stamp('front', 1, 1, ['--', '--', '--'], {}).stamp('back', 1, 1, ['--', '--', '--'], {}), share='wing')
    key.cube((1, 25.5, 7), (4, 5, 1), lambda f: None, share='wing', mirror=True)

    head = torso.bone('head', (0, 34, 0))

    def collar(f):
        f.material(brass, grain=.4)
    head.cube((-3.5, 33.5, -3.5), (7, 2, 7), collar)

    def face(f):
        f.material(skin, grain=.35, fall=.3)
        f.back[:] = [[f.pick(WHITE[1:4]) for _ in range(f.w)] for _ in range(f.h)]
        for s, cut in ((f.right, slice(0, 5)), (f.left, slice(4, 9))):
            s[:, cut] = [[f.pick(WHITE[1:4]) for _ in range(5)] for _ in range(f.h)]
        f.stamp('front', 0, 0, [
            '..........',
            '.WWW..WWW.',
            '.wkb..bkw.',
            '.wkb..bkw.',
            'rr..ss..rr',
            '.HHHssHHH.',
            'HhhHHHHhhH'],
            {'W': '#e9edf2', 'w': '#ffffff', 'k': '#101216', 'b': '#2f6fc4', 'r': '#e58b78', 's': '#cf9a72', 'H': '#2a1b12', 'h': '#4a3222'})
    head.cube((-5, 37.5, -4.5), (10, 7, 9), face)
    head.cube((-1, 38.6, -6), (2, 3, 2), lambda f: f.material(skin[1:], grain=.3))

    # The cracking jaw, painted with teeth, and a white beard below it.
    jaw = head.bone('jaw', (0, 37.5, 3))

    def jaw_p(f):
        f.material(skin, grain=.3)
        f.stamp('front', 1, 0, ['tTtTtTtT', 'mmmmmmmm'], {'t': '#ffffff', 'T': '#dfe5ec', 'm': '#8c2320'})
    jaw.cube((-5, 34.5, -4.4), (10, 3, 8), jaw_p, inflate=-.05)
    jaw.cube((-4, 28.5, -5.4), (8, 7, 1), lambda f: f.material(WHITE, grain=.7, streak=.7).tatter(3))

    # Shako
    hat = head.bone('hat', (0, 44.5, 0))

    def shako(f):
        f.material(BLACK, grain=.45, fall=.4, top=.9)
        f.rows(f.h - 2, f.h, brass[2:5])
        f.rows(0, 1, brass[1:4])
        f.stamp('front', 3, 3, ['.GG.', 'GrrG', 'GrrG', '.GG.', '..G.'], {'G': brass[4], 'r': '#e33a2f'})
        for x in range(f.w):               # looped gold cord
            y = 3 + int(round(2.2 * abs(math.sin(x / (f.w - 1) * math.pi))))
            if f.front[y, x][0] < 90:
                f.front[y, x] = C(brass[3])
    hat.cube((-5, 44, -5), (10, 11, 10), shako, inflate=.15)
    hat.cube((-5, 44, -8), (10, 1, 3), lambda f: f.material(BLACK, grain=.3, top=1.4))
    hat.cube((-1.5, 53, -6.5), (3, 6, 3), lambda f: f.material(ramp('#b9c3cf', '#ffffff', n=4), grain=.8, streak=.5).rows(4, 6, coat[2:5]))

    for side, sx in (('r', -1), ('l', 1)):
        arm = torso.bone(f'arm_{side}', (sx * 9, 32, 0))

        def ep(f):
            f.plate(brass)
            for s in f.sides():
                s[-1, ::2] = 0
        arm.cube((sx * 9.5 - 3.5, 32, -3.5), (7, 4, 7), ep, mirror=sx > 0, share='epaulette')

        def sleeve(f):
            f.material(coat, grain=.45, fall=.8)
            f.rows(8, 9, brass[2:4])
            f.rows(9, 11, WHITE[1:4])
        arm.cube((sx * 9.5 - 2.5, 21, -2.5), (5, 11, 5), sleeve, mirror=sx > 0, share='sleeve')
        arm.cube((sx * 9.5 - 2.5, 17, -2.5), (5, 4, 5), lambda f: f.material(WHITE, grain=.4), mirror=sx > 0, share='glove', inflate=.1)

    # Candy-striped halberd held in the right hand.
    hal = r.by_name['arm_r'].bone('halberd', (-9.5, 19, 0), (0, 0, 0))

    def pole(f):
        for s in f.sides():
            for y in range(s.shape[0]):
                for x in range(s.shape[1]):
                    s[y, x] = f.pick(RED[2:5] if ((y + x) // 3) % 2 else WHITE[2:5])
        f.top[:] = f.bottom[:] = C(brass[3])
    hal.cube((-12, 3, -5), (2, 48, 2), pole)
    steel = ramp('#5e6a7a', '#a9b6c6', '#eef4fb', n=5)

    def blade(f):
        f.material(steel, grain=.4, fall=.3)
        for s, front in ((f.right, True), (f.left, False)):
            h, w = s.shape[:2]
            for y in range(h):
                cut = abs(y - h // 2) // 2
                for x in range(w):
                    dist = x if front else w - 1 - x
                    # right face: column 0 is the back edge (pole side is at +Z)
                    k = (w - 1 - dist)
                    if k < cut:
                        s[y, x] = 0
                    elif k == cut:
                        s[y, x] = C('#ffffff')
        f.stamp('right', 4, 4, ['GG', 'GG'], {'G': brass[3]})
        f.stamp('left', 1, 4, ['GG', 'GG'], {'G': brass[3]})
        for s in (f.front, f.back, f.top, f.bottom):
            s[:] = 0
    hal.cube((-11, 40, -12), (0, 10, 7), blade)
    hal.cube((-11.5, 41, -5.6), (1, 8, 3), lambda f: f.plate(brass))
    hal.cube((-11, 42, -3), (0, 6, 5), lambda f: [f.material(steel, grain=.3), f.stamp('right', 0, 0, ['---..', '--...', '-....', '-....', '--...', '---..'], {}),
                                                   f.stamp('left', 0, 0, ['..---', '...--', '....-', '....-', '...--', '..---'], {})])
    hal.cube((-11.5, 51, -4.5), (1, 6, 1), lambda f: f.material(steel, grain=.3, fall=1))

    a = r.anim('misc.idle', 4.0, True)
    a.wave('torso', (0.8, 0, 0)).wave('head', (0, 5, 0), phase=.1).wave('jaw', (3, 0, 0), base=(3, 0, 0), cycles=2)
    a.rot('key', (0, (0, 0, 0)), (4, (0, 0, 360)))
    a.rot('arm_r', (0, (-14, 0, 3)), (2, (-12, 0, 4)), (4, (-14, 0, 3))).wave('arm_l', (2, 0, 1), base=(0, 0, 3))
    a.rot('halberd', (0, (14, 0, -3)), (4, (14, 0, -3)))
    a = r.anim('attack.swing', 0.8)
    a.rot('torso', (0, (0, 0, 0)), (.28, (-6, 42, 0)), (.44, (14, -48, 0)), (.8, (0, 0, 0)))
    a.rot('arm_r', (0, (-14, 0, 3)), (.28, (-70, 30, 50)), (.44, (-78, -40, 0)), (.8, (-14, 0, 3)))
    a.rot('halberd', (0, (14, 0, -3)), (.28, (70, 0, 0)), (.44, (96, 0, 0)), (.8, (14, 0, -3)))
    a.rot('jaw', (0, (0, 0, 0)), (.3, (28, 0, 0)), (.46, (0, 0, 0)))
    a = r.anim('attack.slam', 1.0)
    a.rot('torso', (0, (0, 0, 0)), (.4, (-18, 0, 0)), (.56, (30, 0, 0)), (1, (0, 0, 0)))
    a.rot('arm_r', (0, (-14, 0, 3)), (.4, (-168, 0, 0)), (.56, (-62, 0, 0)), (.75, (-62, 0, 0)), (1, (-14, 0, 3)))
    a.rot('arm_l', (0, (0, 0, 3)), (.4, (-160, 0, 0)), (.56, (-58, 24, 0)), (.75, (-58, 24, 0)), (1, (0, 0, 3)))
    a.rot('halberd', (0, (14, 0, -3)), (.4, (60, 0, 0)), (.56, (88, 0, 0)), (.75, (88, 0, 0)), (1, (14, 0, -3)))
    a = r.anim('misc.salute', 1.6)
    a.rot('arm_l', (0, (0, 0, 3)), (.3, (-150, 0, 20)), (1.2, (-150, 0, 20)), (1.6, (0, 0, 3)))
    return r


# ----------------------------------------------------------------------------------------------------------- sled
def sled():
    r = Rig('sled', 128, seed=97)
    wood = ramp('#5a3216', '#8b5529', '#b87b41', n=5)
    root = r.bone('root')
    for side, sx in (('r', -1), ('l', 1)):
        m = sx > 0
        x = sx * 8 - 1
        root.cube((x, 0, -14), (2, 1, 28), lambda f: f.plate(ramp('#6a7482', '#c4ccd6', '#f3f7fb', n=5)), mirror=m, share='runner')
        root.cube((x, 1, -14), (2, 2, 28), lambda f: f.material(RED, grain=.5), mirror=m, share='rail')
        root.cube((x, 1, -17), (2, 3, 3), lambda f: f.material(RED, grain=.5), mirror=m, share='curl1')      # curled runner tips
        root.cube((x, 4, -19), (2, 4, 2), lambda f: f.material(RED, grain=.5), mirror=m, share='curl2')
        root.cube((x, 8, -18), (2, 2, 3), lambda f: f.plate(GOLD), mirror=m, share='curl3')
        for z in (-9, 0, 9):
            root.cube((x, 3, z - 1), (2, 4, 2), lambda f: f.plate(GOLD), mirror=m, share='post')
        root.cube((sx * 10 - 1, 8, -10), (2, 5, 22), lambda f: (f.material(wood, grain=.6, fall=.6), f.rows(0, 1, GOLD[2:5]),
                  f.stamp('left' if m else 'right', 3, 2, ['h..h..h..h..h..h'], {'h': GOLD[3]})), mirror=m, share='side')

    def deck(f):
        f.material(wood, grain=.7, fall=.3)
        for x in range(3, f.w, 4):
            f.top[:, x] = C(wood[0])
    root.cube((-9, 7, -12), (18, 2, 24), deck)
    root.cube((-9, 9, 10), (18, 9, 2), lambda f: (f.material(wood, grain=.6), f.rows(0, 1, GOLD[2:5]),
              f.stamp('back', 6, 2, ['..gg..', 'g.gg.g', '.gGGg.', '.gGGg.', 'g.gg.g', '..gg..'], {'g': GOLD[3], 'G': '#ffffff'})))
    root.cube((-7, 9, 3), (14, 4, 7), lambda f: f.material(RED, grain=.6, top=1.2))
    root.cube((-7, 9, -8), (14, 3, 6), lambda f: f.material(GREEN, grain=.6, top=1.2))
    lantern = root.bone('lantern', (0, 12, -12))
    lantern.cube((-9, 9, -13), (18, 3, 1), lambda f: (f.material(wood, grain=.6), f.rows(0, 1, GOLD[2:5])))
    lantern.cube((-1.5, 12, -13.5), (3, 4, 3), lambda f: (f.plate(GOLD), [f.stamp(s, 1, 1, ['y', 'y'], {'y': '#ffe9a0'}, glow='y') for s in ('front', 'left', 'right', 'back')]))
    a = r.anim('misc.idle', 2.0, True)
    a.wave('lantern', (0, 0, .6))
    return r


ALL = [sled, reindeer, festive_llama, festive_snow_golem, nutcracker_golem]
