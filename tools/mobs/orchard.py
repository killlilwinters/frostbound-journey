"""Two who live in the cotton candy orchard: a raccoon that never learns, and what the drum spun on the night there was frost in it."""
import math

import numpy as np

import riglib
from riglib import C, Rig, ramp


def mix(a, b, t):
    """riglib's, for pixels read back out of a face: those are bytes, and bytes run over."""
    return riglib.mix(tuple(int(v) for v in C(a)), tuple(int(v) for v in C(b)), t)


CANDY = {'pink': ramp('#dc93b3', '#eeb7ce', '#f9dce8', n=5), 'lilac': ramp('#ad95d0', '#cab8e5', '#e7ddf6', n=5), 'lemon': ramp('#dfc277', '#efdba2', '#faf2d6', n=5)}


# -------------------------------------------------------------------------------------------------------- raccoon
def raccoon():
    r = Rig('raccoon', 64, seed=307, visible=(2, 2))
    fur = ramp('#5a5558', '#7b7679', '#9b9698', '#b8b4b3', n=6)
    pale = ramp('#c2bcb6', '#ddd8d1', '#efebe4', n=4)
    dark = ramp('#221f24', '#322e34', '#46414a', n=4)
    root = r.bone('root')
    body = root.bone('body', (0, 5, 4))

    def coat(f):
        f.material(fur, grain=.8, fall=1.5, streak=.35)
        for side in (f.left, f.right):                                                   # guard hairs, darker along the back
            side[0, :] = [f.pick(fur[:3]) for _ in range(side.shape[1])]
        f.top[:, 2:-2] = [[f.pick(fur[:3]) for _ in range(f.w - 4)] for _ in range(f.d)]
        f.bottom[:] = [[f.pick(pale[:2]) for _ in range(f.w)] for _ in range(f.d)]
    body.cube((-3.5, 3.5, -5), (7, 7, 10), coat)
    body.cube((-3, 10, -2.5), (6, 1, 7), lambda f: f.material(fur[:4], grain=.8, streak=.3))

    def sock(f):
        f.material(fur[:4], grain=.6, fall=.8)
        f.rows(2, f.h, dark[:3])
        f.bottom[:] = C(dark[0])
    for side, sx in (('r', -1), ('l', 1)):
        fl = body.bone(f'leg_f{side}', (sx * 2.2, 4.5, -3.5))
        fl.cube((sx * 2.2 - 1, 0, -4.5), (2, 5, 2), sock, mirror=sx > 0, share='fore')
        fl.cube((sx * 2.2 - 1, 0, -5.5), (2, 1, 1), lambda f: f.material(dark, grain=.5), mirror=sx > 0, share='paw')
        hl = root.bone(f'leg_h{side}', (sx * 2.3, 4.5, 3))
        hl.cube((sx * 2.3 - 1, 0, 2), (2, 5, 2), sock, mirror=sx > 0, share='hind')
        hl.cube((sx * 2.5 - 1.5, 2.6, .8), (3, 4, 4), lambda f: f.material(fur[1:5], grain=.7, fall=1.1), mirror=sx > 0, share='haunch')

    head = body.bone('head', (0, 9, -5))

    def skull(f):
        f.material(fur[1:], grain=.6, fall=.4)
        f.stamp('front', 0, 0, ['g.gdg.g',
                                'pppdppp',
                                'dkdpdkd',
                                'dddpddd',
                                'pddpddp',
                                'ppppppp'], {'d': dark[1], 'k': '#0b0a0c', 'p': pale[2], 'g': fur[2]})
        f.front[2, 0] = f.front[2, 6] = C('#d9d4cb')                                     # what light there is catches the eye from the side
        for side, cols in ((f.right, (3, 4)), (f.left, (0, 1))):
            for x in cols:
                side[2:5, x] = [C(f.pick(dark[1:3])) for _ in range(3)]
            side[5, :] = [f.pick(pale[:2]) for _ in range(side.shape[1])]
        f.bottom[:] = [[f.pick(pale[:3]) for _ in range(f.w)] for _ in range(f.d)]
    head.cube((-3.5, 6.5, -10), (7, 6, 5), skull, inflate=-.03)

    def cheek(f):
        f.material(pale, grain=.6, fall=.7)
        f.front[:2] = [[f.pick(dark[1:3]) for _ in range(f.w)] for _ in range(2)]
        for side in (f.left, f.right):
            side[:2] = [[f.pick(dark[1:3]) for _ in range(side.shape[1])] for _ in range(2)]
            side[2:, -1 if side is f.left else 0] = [f.pick(fur[2:]) for _ in range(f.h - 2)]
        f.top[:] = [[f.pick(dark[1:]) for _ in range(f.w)] for _ in range(f.d)]
    for sx in (-1, 1):
        head.cube((3.5 if sx > 0 else -4.5, 6.8, -9), (1, 4, 3), cheek, mirror=sx > 0, share='cheek')

    def snout(f):
        f.material(pale, grain=.5, fall=.5)
        f.top[:, 1] = [f.pick(dark[1:3]) for _ in range(f.d)]
        f.stamp('front', 0, 0, ['.n.', '...'], {'n': '#0f0d10'})
        f.stamp('front', 0, 1, ['.m.'], {'m': pale[0]})
    head.cube((-1.5, 6.6, -12), (3, 2, 2), snout)
    head.cube((-.5, 8.2, -12.4), (1, 1, 1), lambda f: f.flat('#141216'))
    for side, sx in (('r', -1), ('l', 1)):
        ear = head.bone(f'ear_{side}', (sx * 2.5, 12.3, -7.5), (0, 0, -sx * 14))
        ear.cube((sx * 2.6 - 1.5, 12, -8), (3, 2, 1), lambda f: f.material(pale, grain=.4).stamp('front', 1, 0, ['g', 'd'], {'g': fur[1], 'd': dark[1]}), mirror=sx > 0, share='ear')

    # the tail: dark rings and light ones by turns, and the last one dark
    tail = body.bone('tail', (0, 8.5, 4.5), (24, 0, 0))

    def ring(lo, hi):
        def paint(f):
            f.material(fur[2:], grain=.6, fall=.5)
            z = np.arange(lo, hi)
            band = (z // 2) % 2 == 1
            for k in range(f.d):
                if band[k]:
                    f.top[f.d - 1 - k] = f.bottom[k] = [f.pick(dark[1:]) for _ in range(f.w)]
                    f.left[:, k] = f.right[:, f.d - 1 - k] = [f.pick(dark[1:]) for _ in range(f.h)]
            if hi == 12:
                f.back[:] = [[f.pick(dark[1:]) for _ in range(f.w)] for _ in range(f.h)]
        return paint
    tail.cube((-1.5, 7, 4.5), (3, 3, 3), ring(0, 3))
    end = tail.bone('tail_end', (0, 8.5, 7.5), (10, 0, 0))
    end.cube((-2, 6.5, 7.5), (4, 4, 9), ring(3, 12))

    head.bone('mouth', (0, 7, -12))                                                      # whatever else it has found hangs here
    # what it has found. It is carried in front of the nose, and held in both paws for as long as there is any of it
    candy = head.bone('candy', (0, 7, -13))
    for k, (color, tones) in enumerate(CANDY.items()):                                     # only one of them is ever seen
        puff = candy.bone(f'candy_{color}', (0, 7, -13))
        puff.cube((-2.5, 4.5, -15.5), (5, 4, 4), lambda f, tones=tones: f.material(tones, grain=.9, fall=1.2), inflate=.05 * k + .16)
        puff.cube((-1.5, 3.9, -16), (3, 5, 5), lambda f, tones=tones: f.material(tones, grain=.9, fall=1.2), inflate=.05 * k + .31)

    a = r.anim('misc.idle', 3.0, True)
    a.wave('tail', (3, 9, 0)).wave('tail_end', (3, 7, 0), phase=.15).wave('head', (1.2, 0, 0), phase=.3).wave('ear_l', (0, 0, 5), cycles=2, phase=.2).wave('ear_r', (0, 0, 5), phase=.6)
    up = -52
    for name, long, loop in (('misc.wash', 3.2, 'hold_on_last_frame'), ('misc.search', 2.8, 'hold_on_last_frame'), ('misc.look', 2.6, 'hold_on_last_frame'), ('misc.beg', 2.0, True)):
        a = r.anim(name, long, loop)
        a.rot('body', (0, (up, 0, 0)), (long, (up, 0, 0)))
        a.pos('body', (0, (0, -.6, 1)), (long, (0, -.6, 1)))
        a.rot('tail', (0, (30, 0, 0)), (long, (30, 0, 0)))
        if name == 'misc.wash':                                                          # both hands, round and round, as if it could be got clean
            a.wave('head', (3, 0, 3), base=(63, 0, 0), cycles=2, steps=6)
            for side, sx in (('r', -1), ('l', 1)):
                a.wave(f'leg_f{side}', (11, 6, 0), base=(-4, sx * 20, 0), phase=.0 if sx < 0 else .5, cycles=5, steps=6)
            a.wave('candy', (.6, .3, 0), base=(0, -4.8, 2.4), cycles=5, steps=6, channel='position')
            a.scale('candy', (0, (1, 1, 1)), (.5, (.96, .96, .96)), (1.4, (.7, .7, .7)), (2.1, (.4, .4, .4)), (2.5, (.12, .12, .12)), (2.6, (0, 0, 0)), (3.2, (0, 0, 0)))
        elif name == 'misc.search':                                                      # it must have slipped out of its paws. It feels about for it in the water, left and right
            a.rot('head', (0, (66, 0, 0)), (.4, (74, 22, 0)), (1.0, (74, 22, 0)), (1.3, (74, -22, 0)), (2.0, (74, -22, 0)), (2.3, (70, 0, 0)), (2.8, (62, 0, 0)))
            a.rot('leg_fr', (0, (-4, -20, 0)), (.4, (30, 12, 0)), (.7, (22, 26, 0)), (1.0, (30, 12, 0)), (1.3, (2, -10, 0)), (2.3, (2, -10, 0)), (2.8, (-20, -16, 0)))
            a.rot('leg_fl', (0, (-4, 20, 0)), (.4, (2, 10, 0)), (1.3, (30, -12, 0)), (1.65, (22, -26, 0)), (2.0, (30, -12, 0)), (2.3, (2, 10, 0)), (2.8, (-20, 16, 0)))
        elif name == 'misc.look':                                                        # it is gone. It looks into one paw, into the other one, and at whoever is standing there
            for side, sx in (('r', -1), ('l', 1)):
                a.rot(f'leg_f{side}', (0, (-20, sx * 16, 0)), (.4, (-34, -sx * 6, 0)), (long, (-34, -sx * 6, 0)))
            a.rot('head', (0, (62, 0, 0)), (.5, (66, 0, 0)), (.7, (64, 16, 0)), (1.2, (64, 16, 0)), (1.4, (64, -16, 0)), (1.9, (64, -16, 0)), (2.2, (46, 0, 8)), (2.6, (46, 0, 8)))
        else:
            for side, sx in (('r', -1), ('l', 1)):
                a.wave(f'leg_f{side}', (8, 0, 0), base=(-46, -sx * 4, 0), phase=.0 if sx < 0 else .2, cycles=2)
            a.rot('head', (0, (40, 0, 0)), (1, (40, 0, 7)), (2, (40, 0, 0)))
    return r


# ---------------------------------------------------------------------------------------------------- rime weaver
FAN = (58, 21, -19, -55)                                                                  # how far each pair of legs points forward
LIFT = (30, 21, 23, 33)


def rime_weaver():
    r = Rig('rime_weaver', 128, seed=331, visible=(3, 2))
    ice = ramp('#2c4a5e', '#4c7488', '#7fa9b8', '#b9d8de', n=6)
    deep = ramp('#0a1118', '#15222d', '#24384a', n=4)
    thread = ramp('#8fb3c3', '#bcd6de', '#dcecee', '#f4fafa', n=5)
    iron = ramp('#1d2126', '#343b42', '#59636b', n=4)
    root = r.bone('root')
    body = root.bone('body', (0, 9, 0))

    def shell(f):
        f.material(ice[:5], grain=.8, fall=1.5)
        f.speckle([ice[5]], .05)
        f.bottom[:] = [[f.pick(deep[1:]) for _ in range(f.w)] for _ in range(f.d)]
    body.cube((-3, 6.5, -3), (6, 5, 6), shell)
    head = body.bone('head', (0, 9, -3))

    def face(f):
        shell(f)
        # sockets, and nothing in them. Two are large, four are small
        f.stamp('front', 0, 0, ['.o..o.', '......', 'OO..OO', 'OO..OO', '.o..o.'], {'O': '#05080c', 'o': '#0b141c'})
        f.stamp('front', 0, 2, ['e....e'], {'e': '#16303d'})
    head.cube((-3, 6.5, -8), (6, 5, 5), face, inflate=-.03)
    for i, (x, y, z, h, rx) in enumerate(((-1.9, 11, -6, 3, -18), (.9, 11, -5.4, 4, -26), (-.5, 11, -4.2, 5, -34))):      # rime that grew out of the skull
        spur = head.bone(f'spur_{i}', (x + .5, y, z + .5), (rx, 0, (-1, 1, 0)[i] * 14))
        spur.cube((x, y, z), (1, h, 1), lambda f: f.material(ice[2:], grain=.6, fall=-1.4), share=f'spur{h}', inflate=-.08)
    for side, sx in (('r', -1), ('l', 1)):
        jaw = head.bone(f'jaw_{side}', (sx * 1.4, 7, -8), (16, 0, sx * 9))
        jaw.cube((sx * 1.4 - 1, 5, -9), (2, 3, 2), lambda f: f.material(ice[1:4], grain=.6), mirror=sx > 0, share='jaw')
        jaw.cube((sx * 1.4 - .5, 1.6, -8.5), (1, 4, 1), lambda f: f.material(ice[2:], grain=.5, fall=-1.2), mirror=sx > 0, share='fang', inflate=-.05)

    # the spindle: an iron rod, a disc of dark ice at each end, and as much thread as it could hold, thickest in the middle
    spindle = body.bone('spindle', (0, 9, 3), (-12, 0, 0))
    spindle.cube((-.5, 8.5, 2.5), (1, 1, 22), lambda f: f.material(iron, grain=.6))

    def disc(f):
        f.material(ice[:4], grain=.7, fall=1)
        for a in (f.front, f.back):
            for y, x in ((0, 0), (0, -1), (-1, 0), (-1, -1)):
                a[y, x] = 0
            a[0, 1:-1] = [f.pick(ice[3:5]) for _ in range(f.w - 2)]
    spindle.cube((-4.5, 4.5, 4), (9, 9, 1), disc)
    spindle.cube((-3.5, 5.5, 20), (7, 7, 1), disc)

    def wound(f):
        """One turn beside the next; here and there a colored one, from before the frost."""
        f.material(thread, grain=.5, fall=1.3)
        tint = [CANDY['lemon'][1], CANDY['lilac'][1]]
        for z in range(f.d):
            low = z % 2
            hue = tint[f.rng.integers(2)] if f.rng.random() < .16 else None
            for a, at in ((f.top, f.d - 1 - z), (f.bottom, z)):
                for x in range(f.w):
                    a[at, x] = mix(a[at, x], hue or thread[0], .5 if hue else .45 if low else 0)
            for a, at in ((f.left, z), (f.right, f.d - 1 - z)):
                for y in range(f.h):
                    a[y, at] = mix(a[y, at], hue or thread[0], .5 if hue else .45 if low else 0)
    for z, d, w in ((5, 2, 5), (7, 3, 7), (10, 5, 8), (15, 3, 6), (18, 2, 4)):
        spindle.cube((-w / 2, 9 - w / 2, z), (w, w, d), wound)
    for i, (x, y, z, h, rz) in enumerate(((-2.8, 5.6, 8, 4, 8), (1.6, 5.2, 11.5, 5, -6), (-.6, 6.2, 16, 3, 3))):              # loose ends, frozen as they hung
        end = spindle.bone(f'end_{i}', (x + .5, y, z), (0, 0, rz))
        end.cube((x, y - h, z), (1, h, 1), lambda f: f.material(thread[1:], grain=.6, fall=-.6), share=f'end{h}', inflate=-.2)

    # eight legs, thin as needles, spread as wide as they go: up from the body and then a long way out and down. The hip turns them out like a fan, the thigh lifts, and every tip touches the ground
    for k in range(4):
        z = -2.7 + k * 1.8
        down = math.degrees(math.asin((9 + 9.7 * math.sin(math.radians(LIFT[k]))) / 17.3))
        for side, sx in (('r', -1), ('l', 1)):
            hip = body.bone(f'leg_{k}{side}', (sx * 2.5, 9, z), (0, sx * -FAN[k], 0))
            thigh = hip.bone(f'thigh_{k}{side}', (sx * 2.5, 9, z), (0, 0, sx * -LIFT[k]))
            thigh.cube((2.5 if sx > 0 else -12.5, 8.5, z - .5), (10, 1, 1), lambda f: f.material(ice[1:5], grain=.7), mirror=sx > 0, share='thigh', inflate=.02 * k)
            knee = thigh.bone(f'knee_{k}{side}', (sx * 12.2, 9, z), (0, 0, sx * (LIFT[k] + down)))
            knee.cube((11.7 if sx > 0 else -26.7, 8.5, z - .5), (15, 1, 1), lambda f: f.material(ice[2:], grain=.7), mirror=sx > 0, share='shin', inflate=-.06)
            knee.cube((26.2 if sx > 0 else -29.2, 8.5, z - .5), (3, 1, 1), lambda f: f.material(thread[2:], grain=.4), mirror=sx > 0, share='tip', inflate=-.22)

    # the thread it comes down on. It reaches up into whatever it is tied to
    line = root.bone('thread', (0, 26, 0))
    for k in range(7):
        line.cube((-.5, 28 + 15.4 * k, -.5), (1, 16, 1), lambda f: f.material(thread[1:], grain=.8, fall=0), share='line', inflate=-.3)

    a = r.anim('misc.idle', 2.4, True)
    a.wave('spindle', (2.5, 0, 0)).wave('jaw_l', (0, 0, 7), cycles=3).wave('jaw_r', (0, 0, -7), cycles=3)
    a = r.anim('misc.hang', 4.0, True)                                                    # head down, legs drawn in, turning a little
    a.rot('root', (0, (0, -14, 0)), (2, (0, 14, 0)), (4, (0, -14, 0)))
    a.rot('body', (0, (84, 0, 0)), (4, (84, 0, 0)))
    a.pos('body', (0, (0, 6, 0)), (4, (0, 6, 0)))
    a.rot('spindle', (0, (18, 0, 0)), (4, (18, 0, 0)))                                    # straight up, in line with the thread
    for k in range(4):
        for side, sx in (('r', -1), ('l', 1)):
            a.wave(f'thigh_{k}{side}', (0, 0, 3), base=(0, 0, sx * -(26 + 5 * k)), phase=.1 * k, cycles=2)
            a.rot(f'knee_{k}{side}', (0, (0, 0, sx * 40)), (4, (0, 0, sx * 40)))
    a = r.anim('attack.bite', .4)
    a.rot('head', (0, (0, 0, 0)), (.12, (-24, 0, 0)), (.22, (22, 0, 0)), (.4, (0, 0, 0)))
    a.pos('body', (0, (0, 0, 0)), (.12, (0, .5, 1.5)), (.22, (0, 0, -3)), (.4, (0, 0, 0)))
    a = r.anim('attack.spit', .7)                                                         # the spindle comes over its head, as a hand throws a line
    a.rot('spindle', (0, (0, 0, 0)), (.3, (64, 0, 0)), (.42, (88, 0, 0)), (.7, (0, 0, 0)))
    a.rot('body', (0, (0, 0, 0)), (.3, (10, 0, 0)), (.7, (0, 0, 0)))
    return r


ALL = [raccoon, rime_weaver]
