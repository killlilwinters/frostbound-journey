"""glass_pipe_caramel_gorge: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py.

The Pipe Ferret worked for Valve Nine: it was sent through the pipes with a cord on its harness, and whatever was stuck in there came out in front of it. Nobody has sent it for a long time. It goes all the same. The Fitter is a
diving suit that hung on a hook in Pump House 13. Nobody was in it, and nobody is. But a frozen pipe has been leaking into it ever since, and there is pressure on it now."""
import math

from wildkit import *

LAND = 'glass_pipe_caramel_gorge'
none, whole, gone = (0, 0, 0), (1, 1, 1), (0, 0, 0)


def act(r, name, ticks, base, tracks, loop=False, hidden=()):
    """One act: `base` is the pose it holds, {bone: (rot, pos)}; `tracks` is {bone or bone.pos or bone.scale: [(second, value), ...]}, absolute. Whatever is `hidden` is scaled away."""
    end = ticks / 20
    a = r.anim(name, end, True if loop else 'hold_on_last_frame')
    for bone, (rot, pos) in base.items():
        if bone not in tracks:
            a.rot(bone, (0, rot), (end, rot))
        if bone + '.pos' not in tracks and any(pos):
            a.pos(bone, (0, pos), (end, pos))
    for key, keys in tracks.items():
        bone, _, channel = key.partition('.')
        keys = list(keys)
        if keys[-1][0] < end:
            keys.append((end, keys[-1][1]))
        getattr(a, channel or 'rot')(bone, *keys)
    for bone in hidden:
        if bone + '.scale' not in tracks:
            a.scale(bone, (0, gone), (end, gone))
    return a


BRASS = ramp('#7a6136', '#97793f', '#b59553', '#cfb274', n=6)
COPPER = ramp('#5d4030', '#7b5640', '#98704f', '#b18a64', '#c9a780', n=8)
RIME = ramp('#c9d2cf', '#dde4e0', '#f0f3ef', n=4)
LEATHER = ramp('#4a3626', '#624832', '#7a5c40', n=5)

# ---------------------------------------------------------------------------------------------------- pipe ferret
COAT = ramp('#8f7551', '#ab9068', '#c4aa80', '#d9c39c', '#e8d8b8', n=9)
SOCK = ramp('#3f3128', '#54433a', '#6b574b', n=6)
CREAM = ramp('#d8cbb2', '#e9dfca', '#f5eee0', n=5)
#: what one comes out covered with
STUFF = {'caramel': ramp('#8e5420', '#b0702c', '#cb8d3f', '#e0ab5f', '#efc98a', n=8), 'chocolate': ramp('#3a2419', '#4f3323', '#674531', '#7e5941', '#977057', n=8), 'berry': ramp('#5c1f3c', '#7d2f50', '#9c4467', '#b9627f', '#d28a9c', n=8),
         'nectar': ramp('#8d8a3e', '#a9a853', '#c3b562', '#d9b878', '#e7c79a', n=8), 'rime': ramp('#b3bebd', '#c6d0ce', '#d9e0dd', '#e9eeea', '#f6f8f4', n=8)}


def pipe_ferret(stuff=None, step=0):
    """`stuff` and `step`: what it has been through, and how much of that is still on it (2 all of it, 1 what the other one has left). The grain is the same in all of them."""
    r = Rig('pipe_ferret', 64, seed=1301, visible=(2, 2))
    drip = np.random.default_rng(17)
    runs = {(k, x): float(drip.random()) for k in range(6) for x in range(24)}

    def covered(f, salt=0, clean=False):
        if not step or clean:
            return
        tint = STUFF[stuff]
        rng = np.random.default_rng(1000 + salt)
        for k, name in enumerate(f.NAMES):
            a = getattr(f, name)
            h, w = a.shape[:2]
            for x in range(w):
                down = {2: (.62 + .7 * runs[k, x]) * h, 1: (.1 + .55 * runs[k, x]) * h}[step] if name not in ('top', 'bottom') else h
                for y in range(h):
                    keep = {2: .97, 1: .5}[step] if name == 'top' else {2: .3, 1: 0}[step] if name == 'bottom' else 1
                    if not a[y, x, 3] or y > down or rng.random() > keep:
                        continue
                    light = 5.6 - 2.6 * y / max(1, h) if name not in ('top', 'bottom') else 5.8
                    a[y, x] = C(tint[int(np.clip(round(light + rng.normal(0, .8)), 0, 7))])

    def fur(low=0.0, salt=0):
        def paint(f):
            f.material(COAT, grain=.95, fall=1.5, streak=.3)
            for a in f.sides():
                for y in range(f.h):
                    if y >= f.h * (1 - low):
                        for x in range(a.shape[1]):
                            a[y, x] = C(mix(a[y, x], f.pick(CREAM[:4]), .55))
            covered(f, salt)
        return paint

    def sock(f):
        f.material(SOCK, grain=.8, fall=.5)
        for a in f.sides():
            for x in range(a.shape[1]):
                a[0, x] = C(mix(a[0, x], f.pick(COAT[:4]), .6))
        covered(f, 40, clean=step == 1)

    root = r.bone('root')
    all_ = root.bone('ferret', (0, 4.5, 0))
    rear = all_.bone('rear', (0, 4.6, .5))
    rear.cube((-2.5, 2, -.2), (5, 5, 7), fur(.3, 1))
    front = all_.bone('front', (0, 4.6, .5))
    front.cube((-2.5, 2.2, -6.6), (5, 5, 7), fur(.35, 2), inflate=-.08)

    def strap(f):
        f.material(LEATHER, grain=.6, fall=.4)
        f.front[0, 0] = f.front[0, 5] = f.pick(BRASS[3:])
    front.cube((-3, 1.9, -3.6), (6, 6, 1), strap, inflate=-.1)
    front.cube((-3, 1.9, -1.2), (6, 6, 1), strap, inflate=-.1)
    front.cube((-1, 7.3, -3.2), (2, 1, 3), lambda f: f.material(LEATHER, grain=.5), inflate=-.12)
    front.cube((-.5, 7.7, -2.2), (1, 2, 1), lambda f: f.material(BRASS, grain=.5), inflate=-.05)        # the ring for the cord
    head = front.bone('head', (0, 5.4, -6.2))

    def face(f):
        fur(0, 3)(f)
        for a, inner in ((f.front, None), (f.right, 3), (f.left, 0)):                           # the mask, and a pale brow and chin
            h, w = a.shape[:2]
            for y in range(h):
                for x in range(w):
                    if inner is not None and abs(x - inner) > 1:
                        continue
                    if not (step == 2 and stuff != 'rime' and y < 2):
                        a[y, x] = f.pick(SOCK[2:5]) if y in (1, 2) else f.pick(CREAM[1:4])
        if step < 2:
            f.front[1, 2] = C(mix(f.front[1, 2], CREAM[2], .5))
    head.cube((-2.5, 3.8, -10), (5, 4, 4), face)

    def snout(f):
        f.material(CREAM, grain=.5, fall=.5)
        covered(f, 5, clean=step == 1)
        f.front[0, 1] = f.top[-1, 1] = C('#7a4a45')
        f.front[0, 0] = f.front[0, 2] = f.pick(CREAM[1:3])
    head.cube((-1.5, 3.7, -11.8), (3, 2, 2), snout)
    for side, sx in (('r', -1), ('l', 1)):
        head.bone(f'eye_{side}', (sx * 1.7, 6.1, -10)).cube((sx * 1.7 - .5, 5.6, -10.15), (1, 1, 1), lambda f: f.flat('#1f1814'), share='eye')
        head.bone(f'ear_{side}', (sx * 2.1, 7.4, -7.6)).cube((sx * 2.1 - 1, 7.1, -8), (2, 2, 1), lambda f: fur(0, 6)(f), share='ear')
    for name, x, z, bone in (('leg_fr', -1.7, -5, front), ('leg_fl', 1.7, -5, front), ('leg_hr', -1.7, 4.6, rear), ('leg_hl', 1.7, 4.6, rear)):
        leg = bone.bone(name, (x, 3, z))
        leg.cube((x - 1, 0, z - 1), (2, 4, 2), sock, share='leg', inflate=-.05)
        leg.cube((x - 1, 0, z - 2), (2, 1, 3), sock, share='toe', inflate=.04)

    def brush(f):
        """A bottle brush: longer hair on every second ring."""
        f.material(COAT[1:7], grain=1.0, fall=.8)
        for a in (f.top, f.bottom, f.left, f.right):
            h, w = a.shape[:2]
            for y in range(h):
                for x in range(w):
                    if (y if a is f.top or a is f.bottom else x) % 2 == 0:
                        a[y, x] = C(mix(a[y, x], SOCK[2], .5))
        covered(f, 7)
    tail = rear.bone('tail', (0, 5, 6.4))
    tail.cube((-1, 4, 6.2), (2, 2, 4), fur(0, 8), inflate=.07)
    second = tail.bone('tail_2', (0, 5, 9.8))
    second.cube((-1.5, 3.5, 9.6), (3, 3, 4), brush)
    second.cube((-2, 3, 10), (4, 4, 3), brush)
    third = second.bone('tail_3', (0, 5, 13.4))
    third.cube((-1.5, 3.5, 13.2), (3, 3, 4), brush, inflate=.17)
    third.cube((-2.5, 2.5, 13.4), (5, 5, 3), brush)
    third.cube((-1, 4, 17), (2, 2, 2), lambda f: (f.material(SOCK, grain=.7), covered(f, 9)))

    # the hatch in the pipe it goes in by, and the one it comes out of. They are drawn on the face of the block it stands before, 8 px from its middle, and half a block up
    def ring(f):
        f.material(BRASS, grain=.6, fall=.5)
    for name, z, out in (('hatch', -8, 1), ('hatch_back', 8, -1)):
        hatch = root.bone(name, (0, 7.5, z))
        near = z - .9 if out < 0 else z - .1
        for x, y, w, h, tag in ((-4, 10.5, 8, 2, 'bar'), (-4, 2.5, 8, 2, 'bar'), (-5, 3.5, 2, 8, 'post'), (3, 3.5, 2, 8, 'post')):
            hatch.cube((x, y, near), (w, h, 1), ring, share=tag, inflate=0 if tag == 'bar' else -.04)
        hatch.bone(name + '_dark', (0, 7.5, z)).cube((-3.5, 4, near + (-.35 if out > 0 else .35)), (7, 7, 1), lambda f: f.flat('#17120f'), share='dark', inflate=.03)
        lid = hatch.bone(name + '_lid', (-4.6, 7.5, z + .5 * out), (0, -118 * out, 0))
        lid.cube((-4.6, 4, near), (8, 7, 1), lambda f: (f.material(COPPER, grain=.7, fall=.5), [f.front.__setitem__((3, x), C(BRASS[3])) for x in (3, 4)]), share='lid', inflate=-.1)
    ferret_moves(r)
    return r


def ferret_moves(r):
    shut = ('hatch', 'hatch_back')
    SUNK = (0, 0, -3)                                                                           # a hatch that is not in use lies in the pipe, and comes out of it, and goes back into it
    IN = (0, 3, -9.5)                                                                           # up to the hips in it
    open_ = [(0, whole)]

    def play(name, ticks, tracks, loop=False, hatch=None, base=None):
        return act(r, name, ticks, base or {}, tracks, loop=loop, hidden=[h for h in shut if h != hatch])

    def tail(end, n, a=18, b=22, base=(0, 0, 0)):
        t1, t2 = [], []
        for k in range(n * 2 + 1):
            t, s = k * end / (n * 2), 1 if k % 2 else -1
            t1.append((t, (base[0], base[1] + a * s, base[2])))
            t2.append((t, (0, -b * s, 0)))
        t1[-1] = (end, t1[0][1]) if n else t1[-1]
        return {'tail': t1, 'tail_2': t2, 'tail_3': t2}

    STUCK = ((-24, 0, 0), (-14, 0, 0), (-10, 0, 0))

    def calm(tracks, end, to):
        """The tail comes to rest where the next act wants it."""
        for name, last in zip(('tail', 'tail_2', 'tail_3'), to):
            tracks[name] = [k for k in tracks[name] if k[0] < end - .3] + [(end, last)]
        return tracks

    a = r.anim('misc.idle', 4, True)
    a.wave('front', (1.5, 0, 0), cycles=2).wave('head', (2, 7, 0), phase=.2).wave('tail', (4, 12, 0), base=(12, 0, 0)).wave('tail_2', (0, 12, 0), base=(6, 0, 0), phase=.25).wave('tail_3', (0, 12, 0), base=(4, 0, 0), phase=.4)
    for ear, at in (('ear_r', 1.2), ('ear_l', 2.9)):
        a.rot(ear, (0, none), (at, none), (at + .08, (-24, 0, 0)), (at + .18, (8, 0, 0)), (at + .3, none), (4, none))
    for h in shut:
        a.scale(h, (0, gone), (4, gone))

    # there is a hatch here. It knows all of them. Up on its hind legs, nose along the wall, and the lid goes open
    play('pipe.sniff', 40, {
        'front': [(0, none), (.3, (-34, 0, 0)), (1.5, (-34, 0, 0)), (2, (-10, 0, 0))], 'head': [(0, none), (.3, (20, 0, 0)), (.55, (14, 16, 0)), (.85, (14, -16, 0)), (1.1, (26, 0, 0)), (1.25, (-6, 0, 0)), (1.6, (-6, 0, 0)), (2, (-4, 0, 0))],
        'leg_fr': [(0, none), (.3, (-28, 0, 0)), (1.0, (-28, 0, 0)), (1.12, (-60, 0, 0)), (1.3, (-28, 0, 0)), (2, (-6, 0, 0))], 'leg_fl': [(0, none), (.3, (-20, 0, 0)), (1.5, (-20, 0, 0)), (2, (-6, 0, 0))],
        'rear': [(0, none), (.3, (-6, 0, 0)), (1.5, (-6, 0, 0)), (2, none)], 'hatch.scale': [(0, gone), (.24, gone), (.25, whole)], 'hatch.pos': [(0, SUNK), (.25, SUNK), (.6, none)], 'hatch_lid': [(0, (0, 118, 0)), (1.1, (0, 118, 0)), (1.3, (0, -14, 0)), (1.45, (0, 6, 0)), (1.6, none)], **tail(2, 3, base=(12, 0, 0))}, hatch='hatch')
    # in it goes, and in it goes no farther
    kick = [(.9 + k * .1, (34 if k % 2 else -30, 0, 0)) for k in range(15)]
    kack = [(.9 + k * .1, (-30 if k % 2 else 34, 0, 0)) for k in range(15)]
    play('pipe.squeeze', 50, {
        'ferret.pos': [(0, none), (.15, (0, -.6, 1.4)), (.35, (0, 4, -5)), (.6, (0, 3, -7.4)), (.8, (0, 3, -9)), (1.1, (0, 3, -9.4)), (1.4, (0, 3, -9.2)), (2.5, IN)], 'ferret': [(0, none), (.2, (-14, 0, 0)), (.45, (6, 0, 0)), (.7, none)],
        'front.scale': [(0, whole), (.4, whole), (.7, (.86, .86, 1.1)), (2.5, (.9, .9, 1.06))], 'rear.scale': [(0, whole), (.8, whole), (1.0, (1.14, 1.12, .92)), (2.5, (1.12, 1.1, .94))],
        'rear': [(0, none), (.8, none), *[(.95 + k * .16, (0, 0, 9 if k % 2 else -9)) for k in range(9)], (2.5, none)], 'leg_hr': [(0, none), (.35, (60, 0, 0)), (.8, (40, 0, 0)), *kick, (2.5, (20, 0, 0))],
        'leg_hl': [(0, none), (.35, (60, 0, 0)), (.8, (40, 0, 0)), *kack, (2.5, (26, 0, 0))], 'leg_fr': [(0, none), (.3, (-70, 0, 0)), (2.5, (-70, 0, 0))], 'leg_fl': [(0, none), (.3, (-70, 0, 0)), (2.5, (-70, 0, 0))],
        'hatch.scale': open_, **calm(tail(2.5, 7, 26, 26, (12, 0, 0)), 2.5, STUCK)}, hatch='hatch')
    # it hangs there and waits for somebody to think of something. Now and then it kicks
    play('pipe.stuck', 40, {
        'ferret.pos': [(0, IN), (2, IN)], 'front.scale': [(0, (.9, .9, 1.06))], 'rear.scale': [(0, (1.12, 1.1, .94)), (.5, (1.16, 1.15, .93)), (1, (1.12, 1.1, .94)), (1.5, (1.16, 1.15, .93)), (2, (1.12, 1.1, .94))],
        'leg_hr': [(0, (20, 0, 0)), (1.2, (20, 0, 0)), (1.3, (-30, 0, 0)), (1.4, (30, 0, 0)), (1.5, (-30, 0, 0)), (1.7, (20, 0, 0)), (2, (20, 0, 0))], 'leg_hl': [(0, (26, 0, 0)), (1.25, (26, 0, 0)), (1.35, (-30, 0, 0)), (1.45, (30, 0, 0)), (1.6, (-20, 0, 0)), (1.75, (26, 0, 0)), (2, (26, 0, 0))],
        'leg_fr': [(0, (-70, 0, 0))], 'leg_fl': [(0, (-70, 0, 0))], 'hatch.scale': open_, 'tail': [(0, STUCK[0]), (.8, (-30, 8, 0)), (1.3, (10, -20, 0)), (1.5, (10, 20, 0)), (2, STUCK[0])], 'tail_2': [(0, STUCK[1]), (.9, (-18, 10, 0)), (1.4, (6, -16, 0)), (2, STUCK[1])], 'tail_3': [(0, STUCK[2]), (1, (-14, 12, 0)), (1.5, (4, -16, 0)), (2, STUCK[2])]}, loop=True, hatch='hatch')
    # three times at the tail. At the third, both of them let go of everything
    tugs = (.35, 1.05, 1.8)
    long_ = [(0, whole)]
    back = [(0, (0, 0, 0))]
    slip = [(0, IN)]
    for k, t in enumerate(tugs):
        s = 1.28 + k * .16
        long_ += [(t, (1, 1, 1.05)), (t + .22, (.9, .9, s)), (t + .42, (1.03, 1.03, 1))]
        back += [(t, (0, 0, 0)), (t + .22, (0, 0, 2.2 + k)), (t + .42, (0, 0, .4))]
        slip += [(t, IN), (t + .22, (0, 3, IN[2] + .8 + k * .5)), (t + .42, (0, 3, IN[2] + .1))]
    play('pipe.tugged', 54, {
        'ferret.pos': slip[:-1] + [(2.12, (0, 3, -7.6)), (2.3, (0, 3.4, -6.6)), (2.5, (0, 4, -3)), (2.7, (0, 4.6, 0))], 'tail.scale': long_[:-1] + [(2.12, (.88, .88, 1.6)), (2.45, (.88, .88, 1.6)), (2.6, whole)], 'tail': [(0, (4, 0, 0))], 'tail_2': [(0, none)], 'tail_3': [(0, none)],
        'front.scale': [(0, (.9, .9, 1.06)), (2.3, (.84, .84, 1.16)), (2.55, whole)], 'rear.scale': [(0, (1.12, 1.1, .94)), (2.3, (1.12, 1.1, .94)), (2.5, whole)],
        'leg_hr': [(0, (20, 0, 0)), *[(t + d, (v, 0, 0)) for t in tugs for d, v in ((0, 20), (.2, -46), (.4, 20))], (2.6, (60, 0, 0))], 'leg_hl': [(0, (26, 0, 0)), *[(t + d, (v, 0, 0)) for t in tugs for d, v in ((0, 26), (.2, -40), (.4, 26))], (2.6, (60, 0, 0))],
        'leg_fr': [(0, (-70, 0, 0))], 'leg_fl': [(0, (-70, 0, 0))], 'hatch.scale': open_}, hatch='hatch')
    dig = {'front': (6, 0, 0), 'rear': (-8, 0, 0)}
    play('pipe.pull', 54, {
        'ferret.pos': [(0, none), (.2, (0, 0, -1)), *[(t + d, v) for k, t in enumerate(tugs) for d, v in ((0, (0, 0, -1)), (.22, (0, -.8, 1.4 + k * .7)), (.42, (0, 0, -.6)))][:-1], (2.3, (0, -.8, 3.2)), (2.5, (0, 0, 5)), (2.7, (0, 1, 5))],
        'ferret': [(0, none), *[(t + d, v) for t in tugs for d, v in ((0, none), (.22, (13, 0, 0)), (.42, none))][:-1], (2.3, (14, 0, 0)), (2.6, (-24, 0, 0)), (2.7, (-40, 0, 0))],
        'head': [(0, none), (.2, (-30, 0, 0)), *[(t + d, v) for t in tugs for d, v in ((0, (-30, 0, 0)), (.22, (-36, 0, 6)), (.42, (-28, 0, -6)))][:-1], (2.4, (-36, 0, 0)), (2.7, (10, 0, 0))],
        'leg_fr': [(0, none), (.3, (-30, 0, 0)), (2.5, (-34, 0, 0)), (2.7, (-70, 0, 0))], 'leg_fl': [(0, none), (.3, (-24, 0, 0)), (2.5, (-34, 0, 0)), (2.7, (-70, 0, 0))], 'leg_hr': [(0, none), (.3, (-26, 0, 0)), (2.5, (-32, 0, 0)), (2.7, (40, 0, 0))], 'leg_hl': [(0, none), (.3, (-32, 0, 0)), (2.5, (-32, 0, 0)), (2.7, (40, 0, 0))],
        **tail(2.7, 6, 14, 16, (30, 0, 0))})
    # through the air, over and over, and down on the back, one behind the other. There they lie for a moment with all their legs in the air. Then they roll over and are on their feet again
    for name, ticks, start, lift, push, turns, fall, high, side in (('pipe.tumble', 46, 0, 4.6, 0, 1, .65, 9, 1), ('pipe.tumble_over', 52, -40, 1, 5, 2, .9, 21, -1)):
        end, full, down, up = ticks / 20, -360 * turns, -1.4, fall + 1.0
        air = [k / round(fall * 20) for k in range(round(fall * 20) + 1)]
        limp = lambda leg, at: [(fall, (leg, 0, 0)), (fall + .1, (leg * .2, 0, 0)), (fall + .22, (leg * .6, 0, 0)), (at, (leg * .5, 0, 0)), (at + .07, (leg * .5 - 34, 0, 0)), (at + .16, (leg * .5 + 14, 0, 0)), (at + .26, (leg * .5, 0, 0)), (up, (leg * .5, 0, 0)), (up + .3, none)]
        play(name, ticks, {
            'ferret': [*[(u * fall, (start + (full - start) * (u * 1.12 - .12 * u * u * u), 0, side * 180 * max(0, u - .35) ** 1.2 / .65 ** 1.2)) for u in air], (up - .25, (full, 0, side * 180)), (up - .1, (full, 0, side * 160)), (up + .02, (full, 0, side * 196)), (up + .28, (full, 0, side * 372)), (up + .4, (full, 0, side * 360))],
            'ferret.pos': [*[(u * fall, (0, lift + (down - lift) * u + 4 * high * u * (1 - u), push * (1 - u))) for u in air], (fall + .1, (0, 1.6, 0)), (fall + .2, (0, down, 0)), (fall + .27, (0, down + .7, 0)), (fall + .34, (0, down, 0)), (up, (0, down, 0)), (up + .16, (0, 1.2, 0)), (up + .3, (0, -.5, 0)), (up + .42, none)],
            'leg_fr': [(0, (-70, 0, 0)), *limp(-60, fall + .42)], 'leg_fl': [(0, (-70, 0, 0)), *limp(-66, fall + .5)], 'leg_hr': [(0, (40, 0, 0)), *limp(52, fall + .62)], 'leg_hl': [(0, (40, 0, 0)), *limp(46, fall + .46)],
            'head': [(0, (10, 0, 0) if turns == 2 else none), (fall * .5, (24, 0, 0)), (fall, (-20, 0, 0)), (fall + .12, (16, 0, 0)), (fall + .3, none), (up - .5, (0, 14, 0)), (up - .2, (0, -12, 0)), (up + .3, none)],
            'tail': [(0, (30, 14, 0) if turns == 2 else (4, 0, 0)), (fall * .6, (-30, 0, 0)), (fall + .06, (30, 0, 0)), (fall + .24, (-8, 0, 0)), (up - .3, (-8, 10, 0)), (up + .1, (10, -14, 0)), (end, none)], 'tail_2': [(0, none), (fall * .6, (-26, 0, 0)), (fall + .1, (26, 0, 0)), (fall + .3, none), (up + .16, (6, -14, 0)), (end, none)], 'tail_3': [(0, none), (fall * .6, (-24, 0, 0)), (fall + .14, (24, 0, 0)), (fall + .34, none), (up + .2, (4, -14, 0)), (end, none)],
            **({'hatch.scale': [(0, whole), (.8, whole), (.81, gone)], 'hatch.pos': [(0, none), (.45, none), (.75, SUNK)], 'hatch_lid': [(0, none), (.2, none), (.4, (0, 118, 0))]} if turns == 1 else {})}, hatch='hatch' if turns == 1 else None)
    # shaken from the nose to the tail, and then a look at the hatch, as if it had been the hatch's fault
    ripple = lambda off: [(0, none), (.15 + off, none), *[(.2 + off + k * .06, (0, 0, 24 if k % 2 else -24)) for k in range(9)], (.8 + off, none), (2, none)]
    play('pipe.shake', 40, {'head': [(0, none), *ripple(0)[2:-1], (1.2, (-10, 0, 20)), (1.7, (-10, 0, 20)), (2, none)], 'front': ripple(.08), 'rear': ripple(.2), 'tail': ripple(.32), 'tail_2': ripple(.38), 'tail_3': ripple(.44)})
    # from three steps away this time, flat as a letter
    play('pipe.dive', 16, {
        'ferret.pos': [(0, (0, 0, 0)), (.2, (0, -.8, 2.6)), (.36, (0, 5, -4)), (.5, (0, 3, -11)), (.62, (0, 3, -15.6)), (.8, (0, 3, -15.6))], 'ferret': [(0, none), (.2, (4, 0, 0)), (.34, (-16, 0, 0)), (.5, none)], 'ferret.scale': [(0, whole), (.2, (1.06, .86, .96)), (.36, (.8, .8, 1.16)), (.5, (.74, .74, .9)), (.62, (.66, .66, .36)), (.63, gone)],
        'leg_fr': [(0, none), (.3, (-80, 0, 0))], 'leg_fl': [(0, none), (.3, (-80, 0, 0))], 'leg_hr': [(0, none), (.2, (-30, 0, 0)), (.36, (76, 0, 0))], 'leg_hl': [(0, none), (.2, (-30, 0, 0)), (.36, (76, 0, 0))], 'tail': [(0, (10, 0, 0)), (.36, none)],
        'hatch.scale': [(0, gone), (.01, whole), (.79, whole), (.8, gone)], 'hatch.pos': [(0, SUNK), (.2, none), (.62, none), (.78, SUNK)]}, hatch='hatch')
    # and in there it runs: long, short, long, short
    play('pipe.run', 8, {
        'front': [(0, (12, 0, 0)), (.2, (-14, 0, 0)), (.4, (12, 0, 0))], 'rear': [(0, (-14, 0, 0)), (.2, (14, 0, 0)), (.4, (-14, 0, 0))], 'ferret.scale': [(0, (.86, .86, .84)), (.2, (.8, .8, 1.02)), (.4, (.86, .86, .84))], 'ferret.pos': [(0, (0, -.6, 0)), (.2, (0, .5, 0)), (.4, (0, -.6, 0))],
        'leg_fr': [(0, (40, 0, 0)), (.2, (-60, 0, 0)), (.4, (40, 0, 0))], 'leg_fl': [(0, (30, 0, 0)), (.2, (-66, 0, 0)), (.4, (30, 0, 0))], 'leg_hr': [(0, (-50, 0, 0)), (.2, (56, 0, 0)), (.4, (-50, 0, 0))], 'leg_hl': [(0, (-44, 0, 0)), (.2, (62, 0, 0)), (.4, (-44, 0, 0))],
        'tail': [(0, (4, 8, 0)), (.2, (-6, -8, 0)), (.4, (4, 8, 0))], 'tail_2': [(0, (0, -8, 0)), (.2, (0, 8, 0)), (.4, (0, -8, 0))]}, loop=True)
    # out of another one, on its belly
    play('pipe.out', 28, {
        'hatch_back.scale': [(0, whole), (1.3, whole), (1.31, gone)], 'hatch_back.pos': [(0, (0, 0, 3)), (.12, none), (1.08, none), (1.3, (0, 0, 3))], 'hatch_back_lid': [(0, (0, -118, 0)), (.14, (0, -118, 0)), (.24, (0, 20, 0)), (.4, none), (.85, none), (1.05, (0, -118, 0)), (1.4, (0, -118, 0))],
        'ferret.scale': [(0, gone), (.14, gone), (.15, (.66, .66, .36)), (.24, (.74, .74, .9)), (.36, (.84, .84, 1.12)), (.5, whole), (.58, (1.12, .8, 1)), (.75, whole)], 'ferret.pos': [(0, (0, 3, 14.5)), (.15, (0, 3, 14.5)), (.24, (0, 3.4, 6)), (.36, (0, 4, 4)), (.5, (0, -.4, 0)), (.75, (0, -.4, -3)), (1.1, (0, 0, -1.5)), (1.4, none)],
        'ferret': [(0, none), (.3, (-8, 0, 0)), (.42, (16, 0, 0)), (.54, none)], 'leg_fr': [(0, (-80, 0, 0)), (.5, (-84, 0, -20)), (.9, (-80, 0, -20)), (1.2, none)], 'leg_fl': [(0, (-80, 0, 0)), (.5, (-84, 0, 20)), (.9, (-80, 0, 20)), (1.2, none)],
        'leg_hr': [(0, (76, 0, 0)), (.9, (80, 0, 0)), (1.2, none)], 'leg_hl': [(0, (76, 0, 0)), (.9, (80, 0, 0)), (1.2, none)], 'head': [(0, none), (.5, (12, 0, 0)), (.62, (-22, 0, 0)), (1.0, (-14, 0, 0)), (1.4, none)], 'tail': [(0, none), (.5, (30, 0, 0)), (.7, (-10, 0, 0)), (1.0, (10, 0, 0))]}, hatch='hatch_back')
    # what is that on you. Hold still
    laps = [(0, none)]
    for k in range(6):
        laps += [(.3 + k * .4, (18, 10 if k % 2 else -8, 14 if k % 2 else -14)), (.5 + k * .4, (-14, 6 if k % 2 else -4, 4 if k % 2 else -4))]
    play('pipe.lick', 60, {'head': laps + [(2.8, none)], 'front': [(0, none), (.3, (-10, 0, 0)), (2.6, (-10, 0, 0)), (3, none)], 'front.pos': [(0, none), *[(.3 + k * .2, (0, .5 if k % 2 else 0, -.4 if k % 2 else 0)) for k in range(12)], (3, none)], 'leg_fr': [(0, none), (.4, (-50, 0, 0)), (2.5, (-50, 0, 0)), (3, none)], **tail(3, 5, 12, 12, (14, 0, 0))})
    play('pipe.licked', 60, {'head': [(0, none), (.3, (-16, 0, -16)), (.9, (-20, 0, -20)), (1.6, (-14, 0, 14)), (2.4, (-18, 0, 10)), (3, none)], 'front': [(0, none), (.4, (0, 0, -7)), (1.4, (0, 0, -9)), (1.7, (0, 0, 5)), (2.6, (0, 0, 6)), (3, none)], 'rear': [(0, none), (.5, (8, 0, 0)), (2.6, (8, 0, 0)), (3, none)],
                                 'eye_r.scale': [(0, whole), (.4, (1, .15, 1)), (2.5, (1, .15, 1)), (2.7, whole)], 'eye_l.scale': [(0, whole), (.4, (1, .15, 1)), (2.5, (1, .15, 1)), (2.7, whole)], **tail(3, 3, 8, 10, (20, 0, 0))})
    # nobody comes. Then it lets the air out, and it had been that all along
    play('pipe.exhale', 40, {
        'ferret.pos': [(0, IN), (.5, IN), (1.0, (0, 3, -8.8)), (1.3, (0, 3, -3)), (1.45, (0, 0, 1)), (1.7, none)], 'front.scale': [(0, (.9, .9, 1.06)), (.4, (.94, .96, 1.06)), (.9, (.8, .74, 1.04)), (1.3, (.86, .86, 1)), (1.7, whole)], 'rear.scale': [(0, (1.12, 1.1, .94)), (.4, (1.2, 1.18, .96)), (.9, (.84, .82, 1.04)), (1.3, (.9, .9, 1)), (1.7, whole)],
        'leg_hr': [(0, (20, 0, 0)), (.8, (10, 0, 0)), (1.1, (40, 0, 0)), (1.45, none)], 'leg_hl': [(0, (26, 0, 0)), (.8, (10, 0, 0)), (1.1, (40, 0, 0)), (1.45, none)], 'leg_fr': [(0, (-70, 0, 0)), (1.3, (-70, 0, 0)), (1.6, none)], 'leg_fl': [(0, (-70, 0, 0)), (1.3, (-70, 0, 0)), (1.6, none)],
        'head': [(0, none), (1.5, none), (1.7, (14, 0, 0)), (2, none)], 'tail': [(0, (-24, 0, 0)), (.5, (-34, 0, 0)), (1.0, (16, 0, 0))], 'hatch.scale': [(0, whole), (1.9, whole), (1.91, gone)], 'hatch.pos': [(0, none), (1.6, none), (1.88, SUNK)]}, hatch='hatch')


# ---------------------------------------------------------------------------------------------------- the fitter
CANVAS = ramp('#5a4d35', '#706145', '#887757', '#a08f6c', '#b7a785', n=9)
LEAD = ramp('#33363a', '#454a4d', '#5b6163', '#767d7d', n=7)
RUST = ramp('#5e2c22', '#7a3b2c', '#96503b', '#b06a50', n=7)
DIAL = ramp('#ded3b8', '#ebe3cd', '#f5f0e0', n=4)
GREEN, OCHRE, RED = '#6f9160', '#cf9f45', '#a8442f'


def the_fitter():
    r = Rig('the_fitter', 128, seed=1327, visible=(4, 4))

    def settle(f, much=.4):
        """Rime where it has had time to settle."""
        for y, x in zip(*np.nonzero(f.rng.random(f.top.shape[:2]) < much + .15)):
            if f.top[y, x, 3]:
                f.top[y, x] = C(mix(f.top[y, x], f.pick(RIME), .5))
        for a in f.sides():
            for x in range(a.shape[1]):
                if a[0, x, 3] and f.rng.random() < much:
                    a[0, x] = C(mix(a[0, x], f.pick(RIME), .4))
        return f

    def cloth(f):
        """Three layers of canvas with rubber between; it has folds where it bends."""
        f.material(CANVAS, grain=.75, fall=1.4, top=.8)
        for a in f.sides():
            h, w = a.shape[:2]
            for y in range(2, h, 3):
                x0 = int(f.rng.integers(0, max(1, w - 2)))
                for x in range(x0, min(w, x0 + int(f.rng.integers(2, 5)))):
                    a[y, x] = C(mix(a[y, x], CANVAS[1], .5))
        settle(f, .22)

    def copper(f):
        f.material(COPPER, grain=.7, fall=1.3, top=1.2)
        settle(f, .35)

    def lead(f):
        f.material(LEAD, grain=.7, fall=.8)
        settle(f, .2)

    def brass(f):
        f.material(BRASS, grain=.6, fall=.5)

    root = r.bone('root')
    for side, sx in (('r', -1), ('l', 1)):
        leg = root.bone(f'leg_{side}', (sx * 3.2, 11.5, 0))
        leg.cube((sx * 3.2 - 2.5, 3.5, -2.5), (5, 8, 5), cloth, share='leg', mirror=sx > 0, inflate=.1 if sx > 0 else .06)
        leg.cube((sx * 3.2 - 2.5, 0, -4.2), (5, 3, 7), lead, share='boot', mirror=sx > 0, inflate=.2)
        leg.cube((sx * 3.2 - 3, 3, -3), (6, 1, 6), lambda f: f.material(LEATHER, grain=.6), share='cuff', inflate=-.05)
    torso = root.bone('torso', (0, 11.5, 0))
    torso.cube((-6, 10.8, -4), (12, 11, 8), cloth)
    torso.cube((-6, 11.6, -4), (12, 1, 8), lambda f: f.material(LEATHER, grain=.6), inflate=.3)                    # the belt, with lead on it
    for x in (-5, 2):
        torso.cube((x, 11, -5), (3, 2, 1), lead, share='weight')

    def yoke(f):
        copper(f)
        for a in f.sides():
            for x in range(1, a.shape[1], 3):
                a[1, x] = f.pick(BRASS[3:])
    torso.cube((-6.5, 20.4, -4.5), (13, 3, 9), yoke)
    torso.cube((-4.5, 23, -4), (9, 1, 8), brass)

    # the helmet. There is a window in it, and behind the window there is the back of the helmet
    head = torso.bone('head', (0, 23.6, 0))

    def helmet(f):
        copper(f)
        f.front[2:7, 2:8] = 0
        for a in (f.left, f.right):                                                             # a small round window on either side, long blind
            for y in range(3, 6):
                for x in range(4, 7):
                    a[y, x] = C(mix('#2a2622', '#3b3630', float(f.rng.random())))
            for x in range(3, 8):
                a[2, x] = a[6, x] = f.pick(BRASS[1:5])
            for y in range(3, 6):
                a[y, 3] = a[y, 7] = f.pick(BRASS[1:5])
        for a in f.sides():
            for y in (0, f.h - 1):
                for x in (0, a.shape[1] - 1):
                    a[y, x] = C(mix(a[y, x], COPPER[1], .5))
    head.cube((-5, 23.8, -5), (10, 9, 10), helmet)
    head.cube((-4, 32.6, -4), (8, 1, 8), copper)
    head.cube((-1, 33.4, -1), (2, 1, 2), brass)

    def empty(f):
        """Dark, and water that has frozen in it as high as it came."""
        f.flat('#1d1a17')
        for y in range(f.h):
            for x in range(f.w):
                f.front[y, x] = C(mix('#1d1a17', '#2f2a25', float(f.rng.random())))
                if y >= f.h - 3 + (x % 5 == 2):
                    f.front[y, x] = C(mix('#7f938d', '#b9c8c1', float(f.rng.random()) * .8 + (.2 if y == f.h - 3 else 0)))
    head.cube((-4, 24.8, -3.6), (8, 7, 6), empty)

    def window(f):
        for y in range(5):
            for x in range(6):
                f.front[y, x] = (*RIME[int(np.clip(round(1.5 + f.rng.normal(0, .5)), 0, 3))][:3], 150 if (x + y) in (3, 4) else 58 if 0 < x < 5 and 0 < y < 4 else 120)
    head.cube((-3, 25.8, -4.8), (6, 5, 1), window)
    for x, y, w, h, tag in ((-4, 30.5, 8, 1, 'sill'), (-4, 25, 8, 1, 'sill'), (-4, 26, 1, 5, 'jamb'), (3, 26, 1, 5, 'jamb')):
        head.cube((x, y, -5.7), (w, h, 1), brass, share=tag, inflate=.05 if tag == 'sill' else 0)
    for x in (-1, 1):                                                                          # two bars before it
        head.cube((x - .5, 26, -5.6), (1, 5, 1), brass, share='jamb', inflate=-.15)

    # the gauge
    gauge = torso.bone('gauge', (0, 16.6, -4))
    gauge.cube((-3.5, 13.1, -5), (7, 7, 1), brass, inflate=.1)

    def dial(f):
        for y in range(7):
            for x in range(7):
                dx, dy = x - 3, 3 - y
                far, turn = math.hypot(dx, dy), math.degrees(math.atan2(dx, dy))                 # clockwise from the top, as one sees it
                c = f.pick(DIAL)
                if far > 3.4:
                    c = f.pick(BRASS[2:5])
                elif far > 2.1 and abs(turn) < 150:
                    c = mix(GREEN if turn < 0 else OCHRE if turn < 60 else RED, f.pick(DIAL), .12 + .12 * float(f.rng.random()))
                f.front[y, x] = C(c)
        for a in (f.top, f.bottom, f.left, f.right):
            a[:] = [[f.pick(BRASS[1:4]) for _ in range(a.shape[1])] for _ in range(a.shape[0])]
    gauge.cube((-3.5, 13.1, -5.4), (7, 7, 1), dial)
    needle = gauge.bone('needle', (0, 16.6, -5.6), (0, 0, -125))
    needle.cube((-.5, 16.1, -5.75), (1, 4, 1), lambda f: f.flat('#2b2420'), inflate=-.12)

    # the wheel on its back: rust red, and as big as a plate, so that one sees it
    valve = torso.bone('valve', (0, 16.6, 4))
    valve.cube((-1, 15.6, 3.6), (2, 2, 4), brass)
    valve.cube((-2, 14.6, 3.8), (4, 4, 1), copper)
    wheel = valve.bone('wheel', (0, 16.6, 7))

    def rust(f):
        f.material(RUST, grain=.8, fall=.7)
        settle(f, .15)
    for x, y, w, h, tag in ((-3, 20.1, 6, 2, 'rim'), (-3, 11.1, 6, 2, 'rim'), (-5.5, 13.6, 2, 6, 'felly'), (3.5, 13.6, 2, 6, 'felly')):
        wheel.cube((x, y, 6), (w, h, 2), rust, share=tag)
    for x, y in ((-4.5, 19), (2.5, 19), (-4.5, 12.2), (2.5, 12.2)):
        wheel.cube((x, y, 6), (2, 2, 2), rust, share='corner', inflate=-.08)
    wheel.cube((-4, 16.1, 6.5), (8, 1, 1), rust, share='spoke', inflate=.05)
    wheel.cube((-.5, 12.6, 6.5), (1, 8, 1), rust, share='spoke_up')
    wheel.cube((-1, 15.6, 6.9), (2, 2, 1), brass, inflate=.1)
    for x in (-4.6, 3.6):                                                                      # what leads from there up into the helmet
        torso.cube((x, 14.6, 3.4), (1, 8, 2), lambda f: f.material(LEATHER, grain=.6, fall=.4), share='hose')
        torso.cube((x, 14.6, 3.7), (1, 1, 1), brass, share='nut', inflate=.2)

    for side, sx in (('r', -1), ('l', 1)):
        arm = torso.bone(f'arm_{side}', (sx * 7.8, 21, 0))
        arm.cube((sx * 8.2 - 2, 15, -2.2), (4, 7, 4), cloth, share='upper', mirror=sx > 0)
        fore = arm.bone(f'fore_{side}', (sx * 8.2, 15.4, -.2))
        fore.cube((sx * 8.2 - 2, 9.6, -2.2), (4, 6, 4), cloth, share='fore', mirror=sx > 0, inflate=.19)
        fore.cube((sx * 8.2 - 2, 9, -2.2), (4, 1, 4), brass, share='wrist', inflate=.3)
        fore.cube((sx * 8.2 - 1.5, 6.6, -1.7), (3, 3, 3), lambda f: f.material(LEATHER[1:], grain=.6, fall=.6), share='fist', inflate=.15)
        for x, z, long_ in ((-1.6, 1, 2), (.9, .4, 3)):                                          # it has been dripping from the elbow
            arm.cube((sx * (8.2 + x) - .5, 15.4 - long_, z + .9), (1, long_, 1), lambda f: f.material(RIME, grain=.4, fall=1.2), share=f'icicle_{long_}', inflate=-.1)
    wrench = r.by_name['fore_r'].bone('wrench', (-8.2, 8, -.2))
    wrench.cube((-8.7, 7.2, -12.6), (1, 2, 15), lead, inflate=.02)
    wrench.cube((-9.2, 6.2, -16.4), (2, 4, 4), lead)
    wrench.cube((-9.2, 9.2, -19), (2, 1, 3), lead)
    wrench.cube((-9.2, 6.2, -18.4), (2, 1, 2), lead, inflate=-.03)
    wrench.cube((-9.2, 5.4, -14.6), (2, 1, 2), rust, inflate=.05)

    # where it comes out: neck, cuffs, belt
    def steam(f):
        f.material(RIME, grain=.4, fall=.3)
        f.alpha(150)
    for k, (bone, x, y, z) in enumerate((('torso', -5.5, 23.4, -3), ('torso', 5.5, 23.4, -3), ('torso', -5.5, 23.4, 3), ('torso', 5.5, 23.4, 3), ('torso', -6.6, 14, -2), ('torso', 6.6, 14, -2), ('torso', -6.4, 14, 3), ('torso', 6.4, 14, 3))):
        size = 4
        r.by_name[bone].bone(f'steam_{k}', (x, y, z)).cube((x - size / 2, y - size / 2 + k * .02, z - size / 2), (size, size, size), steam, share='steam')
    fitter_moves(r)
    return r


def fitter_moves(r):
    HOLD = {'torso': ((7, 0, 0), none), 'head': ((-4, 0, 0), none), 'arm_r': ((-14, 0, 9), none), 'arm_l': ((-8, 0, -11), none), 'fore_r': ((-26, 0, 0), none), 'fore_l': ((-22, 0, 0), none), 'leg_r': ((0, 5, 2), none), 'leg_l': ((0, -5, -2), none)}
    puffs = [f'steam_{k}' for k in range(8)]
    OUT = [(-9, 5, -7), (9, 5, -7), (-9, 5, 7), (9, 5, 7), (-13, 0, -8), (13, 0, -8), (-12, 0, 8), (12, 0, 8)]
    FULL = (0, 0, 246)

    def play(name, ticks, tracks, loop=False):
        return act(r, name, ticks, HOLD, tracks, loop=loop, hidden=puffs)

    def hiss(end, n, size):
        """Little ones, out of one seam and then another."""
        t = {}
        for k, one in enumerate(puffs):
            s, p, off = [(0, gone)], [(0, none)], (k * .37) % 1
            for j in range(n):
                a = (j + off * .6) * end / n
                q = tuple(v * .45 for v in OUT[k])
                s += [(a + .02, gone), (a + end / n * .16, (size, size, size)), (a + end / n * .38, (size * 1.5, size * 1.5, size * 1.5)), (a + end / n * .4, gone)]
                p += [(a + .02, none), (a + end / n * .38, q), (a + end / n * .4, none)]
            t[one + '.scale'], t[one + '.pos'] = [v for v in s if v[0] < end] + [(end, gone)], [v for v in p if v[0] < end] + [(end, none)]
        return t

    a = r.anim('misc.idle', 4, True)
    a.wave('torso', (1.2, 0, 1.2), base=HOLD['torso'][0]).wave('torso', (.012, .008, .02), base=(1, 1, 1), cycles=2, channel='scale').wave('head', (2, 5, 0), base=HOLD['head'][0], phase=.2)
    for b in ('arm_r', 'arm_l', 'fore_r', 'fore_l'):
        a.wave(b, (2.4, 0, 1.4), base=HOLD[b][0], phase=.3 if b[-1] == 'r' else .55)
    for b in ('leg_r', 'leg_l'):
        a.rot(b, (0, HOLD[b][0]), (4, HOLD[b][0]))
    a.wave('needle', (0, 0, 3), cycles=5)
    for b in puffs:
        a.scale(b, (0, gone), (4, gone))

    # what the renderer does while there is pressure on it. No act: only the scenes for Moblab put it on top of the others
    a = r.anim('gauge.full', 1, True)
    a.rot('needle', (0, FULL), (1, FULL))
    r.anim('gauge.needle', 1, True).rot('needle', (0, FULL), (1, FULL))
    a.scale('torso', (0, (1.11, 1, 1.165)), (1, (1.11, 1, 1.165)))

    # far back over the shoulder; then a step, and all of it goes into the blow: shoulder, arm and wrench are one line when it lands, and it carries the suit round with it
    play('wrench.swing', 22, {
        'torso': [(0, (7, 0, 0)), (.14, (12, 8, 0)), (.42, (-10, 30, 4)), (.55, (20, -26, 0)), (.7, (26, -44, -3)), (.86, (22, -38, 0)), (1.1, (7, 0, 0))], 'head': [(0, (-4, 0, 0)), (.42, (6, -26, 0)), (.55, (-14, 22, 0)), (.7, (-16, 36, 0)), (1.1, (-4, 0, 0))],
        'arm_r': [(0, (-14, 0, 9)), (.14, (4, 0, 16)), (.42, (-168, 0, 20)), (.55, (-92, -6, 0)), (.7, (-34, -24, 0)), (.86, (-30, -20, 0)), (1.1, (-14, 0, 9))], 'arm_l': [(0, (-8, 0, -11)), (.42, (-44, 0, -20)), (.55, (26, 0, -28)), (.72, (34, 0, -30)), (1.1, (-8, 0, -11))],
        'fore_r': [(0, (-26, 0, 0)), (.42, (-46, 0, 0)), (.55, (-4, 0, 0)), (.8, (-10, 0, 0)), (1.1, (-26, 0, 0))], 'wrench': [(0, none), (.42, (-14, 0, 0)), (.55, (74, 0, 0)), (.7, (32, 0, 0)), (.86, (30, 0, 0)), (1.1, none)],
        'root.pos': [(0, none), (.42, (0, 0, 1.6)), (.55, (0, -.4, -4)), (.8, (0, 0, -3.4)), (1.1, none)], 'leg_r': [(0, (0, 5, 2)), (.42, (18, 5, 2)), (.55, (-26, 5, 2)), (.8, (-22, 5, 2)), (1.1, (0, 5, 2))], 'leg_l': [(0, (0, -5, -2)), (.42, (-8, -5, -2)), (.55, (22, -5, -2)), (.8, (20, -5, -2)), (1.1, (0, -5, -2))]})
    # it is too much. It props itself up on the wrench, holds its helmet with the other hand, and everybody can see where the needle is. Then it gets too round to hold on to anything
    shake = lambda t: min(1, max(0, (t - .3) / 1.4)) * 4.5
    ticks = [k * .05 for k in range(1, 40)]
    play('steam.strain', 40, {
        'torso': [(0, (7, 0, 0)), (.3, (26, 6, 0)), *[(t, (26 - t * 12 if t < 1.3 else 10.4 - (t - 1.3) * 23, 6 * (1 - t / 2), shake(t) * (1 if round(t * 20) % 2 else -1))) for t in ticks if t > .32], (2, (-6, 0, 0))], 'torso.scale': [(0, whole), (.5, (1.08, 1.03, 1.12)), (.7, (1.05, 1.02, 1.08)), (1.1, (1.15, 1.05, 1.22)), (1.3, (1.12, 1.04, 1.17)), (2, (1.27, 1.08, 1.38))],
        'arm_r': [(0, (-14, 0, 9)), (.3, (-34, 6, 10)), (1.25, (-26, 4, 14)), (1.6, (-22, 0, 50)), (2, (-16, 0, 74))], 'arm_l': [(0, (-8, 0, -11)), (.35, (-128, -6, -22)), (1.2, (-122, -4, -30)), (1.55, (-60, 0, -62)), (2, (-16, 0, -74))],
        'fore_r': [(0, (-26, 0, 0)), (.3, (-14, 0, 0)), (1.3, (-12, 0, 0)), (2, (-8, 0, 0))], 'fore_l': [(0, (-22, 0, 0)), (.35, (-40, 0, 34)), (1.2, (-40, 0, 34)), (1.6, (-14, 0, 0)), (2, (-8, 0, 0))], 'wrench': [(0, none), (.3, (48, 0, 0)), (1.25, (50, 0, 0)), (1.6, (66, 0, 0)), (2, (70, 0, 0))],
        'arm_r.scale': [(0, whole), (2, (1.2, 1, 1.2))], 'arm_l.scale': [(0, whole), (2, (1.2, 1, 1.2))], 'head': [(0, (-4, 0, 0)), (.3, (14, 0, 0)), *[(t, (14 - t * 14, 0, -1.4 * shake(t) * (1 if round(t * 20) % 2 else -1))) for t in ticks if t > .32], (2, (-14, 0, 0))],
        'needle': [(0, none), *[(t, (0, 0, 7 if round(t * 20) % 2 else -7)) for t in ticks], (2, none)], 'wheel': [(0, none), *[(t, (0, 0, 2 * shake(t) * (1 if round(t * 20) % 2 else -1))) for t in ticks], (2, none)],
        'leg_r': [(0, (0, 5, 2)), (.3, (-6, 16, 8)), (2, (-6, 16, 8))], 'leg_l': [(0, (0, -5, -2)), (.3, (6, -16, -8)), (2, (6, -16, -8))], **hiss(2, 3, .5)})
    burst = {}
    for k, one in enumerate(puffs):
        burst[one + '.scale'] = [(0, gone), (.02, (.8, .8, .8)), (.2, (2.6, 2.4, 2.6)), (.5, (3.6, 3, 3.6)), (.8, (2, 1.6, 2)), (.95, gone)]
        burst[one + '.pos'] = [(0, none), (.2, tuple(v * 1.3 for v in OUT[k])), (.5, tuple(v * 2.3 for v in OUT[k])), (.95, tuple(v * 2.8 for v in OUT[k]))]
    play('steam.burst', 20, {
        'torso': [(0, (-6, 0, 0)), (.08, (-14, 0, 0)), (.4, (-8, 0, 3)), (.7, (4, 0, -3)), (1, (18, 0, 0))], 'torso.scale': [(0, (1.27, 1.08, 1.38)), (.06, (1.36, 1.1, 1.48)), (.3, (.98, .99, .96)), (1, (.86, .95, .8))], 'head': [(0, (-14, 0, 0)), (.1, (-28, 0, 0)), (.6, (4, 0, 0)), (1, (26, 0, 0))],
        'arm_r': [(0, (-16, 0, 74)), (.08, (-16, 0, 98)), (.46, (-14, 0, 60)), (1, (-10, 0, 6))], 'arm_l': [(0, (-16, 0, -74)), (.1, (-16, 0, -94)), (.56, (-14, 0, -64)), (1, (-10, 0, -6))], 'wrench': [(0, (70, 0, 0)), (.1, (52, 0, 0)), (.5, (66, 0, 0)), (1, (24, 0, 0))], 'arm_r.scale': [(0, (1.2, 1, 1.2)), (.3, whole), (1, (.86, 1, .86))], 'arm_l.scale': [(0, (1.2, 1, 1.2)), (.3, whole), (1, (.86, 1, .86))],
        'fore_r': [(0, (-8, 0, 0)), (1, (-10, 0, 0))], 'fore_l': [(0, (-8, 0, 0)), (1, (-10, 0, 0))], 'root.pos': [(0, none), (.08, (0, 1.6, 0)), (.24, none)], 'leg_r': [(0, (-6, 16, 8))], 'leg_l': [(0, (6, -16, -8))], **burst})
    # nothing left in it. A suit on two legs
    slack = (1, .95, .8)
    play('steam.drained', 40, {
        'torso': [(0, (18, 0, 0)), (.4, (34, 0, 4)), (.9, (30, 0, -4)), (1.4, (32, 0, 0)), (1.75, (4, 0, 0)), (2, (7, 0, 0))], 'torso.scale': [(0, (.86, .95, .8)), (1.35, (.86, .95, .8)), (1.6, (1.08, 1.03, 1.1)), (1.8, whole)], 'head': [(0, (26, 0, 0)), (.4, (36, 0, 14)), (.9, (34, 0, -12)), (1.4, (32, 0, 0)), (1.7, (-14, 0, 0)), (2, (-4, 0, 0))],
        'arm_r': [(0, (-10, 0, 6)), (.4, (-34, 0, 4)), (.9, (-26, 0, 8)), (1.4, (-32, 0, 4)), (1.8, (-14, 0, 9))], 'arm_l': [(0, (-10, 0, -6)), (.4, (-34, 0, -4)), (.9, (-26, 0, -8)), (1.4, (-32, 0, -4)), (1.8, (-8, 0, -11))], 'arm_r.scale': [(0, (.86, 1, .86)), (1.35, (.86, 1, .86)), (1.7, whole)], 'arm_l.scale': [(0, (.86, 1, .86)), (1.35, (.86, 1, .86)), (1.7, whole)],
        'fore_r': [(0, (-10, 0, 0)), (1.4, (-6, 0, 0)), (1.8, (-26, 0, 0))], 'wrench': [(0, (24, 0, 0)), (.4, (20, 0, 0)), (.9, (24, 0, 0)), (1.4, (21, 0, 0)), (1.85, none)], 'fore_l': [(0, (-10, 0, 0)), (1.4, (-6, 0, 0)), (1.8, (-22, 0, 0))], 'leg_r': [(0, (-6, 16, 8)), (1.5, (-6, 16, 8)), (2, (0, 5, 2))], 'leg_l': [(0, (6, -16, -8)), (1.5, (6, -16, -8)), (2, (0, -5, -2))]})
    # somebody has turned the wheel. All of it comes out behind, and the suit goes the other way
    jet = {}
    for k in range(4):
        one = f'steam_{k}'
        keys, size = [(0, (OUT[k][0] * -.4, -8, 6 if k < 2 else 2))], [(0, gone)]
        for j in range(5):
            t = .03 + j * .14 + k * .03
            start = (-(-5.5, 5.5, -5.5, 5.5)[k], -6.8, 11 if k < 2 else 5)
            keys += [(t, start), (t + .1, (start[0] * 1.4, start[1] + (k - 1.5) * 2, start[2] + 16))]
            size += [(t, (.5, .5, .5)), (t + .1, (2.2, 2.2, 2.2)), (t + .11, gone)]
        jet[one + '.pos'], jet[one + '.scale'] = [v for v in keys if v[0] < .8], [v for v in size if v[0] < .8] + [(.8, gone)]
    play('steam.jet', 16, {
        'torso': [(0, (7, 0, 0)), (.1, (-24, 0, 0)), (.3, (10, 0, 6)), (.6, (16, 0, -6)), (.8, (10, 0, 0))], 'torso.scale': [(0, whole), (.08, (1.2, 1.06, 1.26)), (.8, (.9, .96, .84))], 'head': [(0, (-4, 0, 0)), (.12, (-34, 0, 0)), (.5, (-20, 0, 0)), (.8, (-26, 0, 0))],
        'arm_r': [(0, (-14, 0, 9)), (.15, (30, 0, 40)), (.35, (-150, 0, 30)), (.55, (-60, 0, 80)), (.8, (-160, 0, 20))], 'arm_l': [(0, (-8, 0, -11)), (.15, (30, 0, -40)), (.3, (-60, 0, -80)), (.5, (-150, 0, -30)), (.8, (-160, 0, -20))], 'leg_r': [(0, (0, 5, 2)), (.2, (-50, 5, 2)), (.4, (40, 5, 2)), (.6, (-40, 5, 2)), (.8, (20, 0, 4))], 'leg_l': [(0, (0, -5, -2)), (.2, (40, -5, -2)), (.4, (-50, -5, -2)), (.6, (40, -5, -2)), (.8, (24, 0, -4))],
        'root': [(0, none), (.35, (10, 0, 0)), (.55, (30, 0, 0)), (.8, (86, 0, 0))], 'root.pos': [(0, none), (.35, (0, 2, 0)), (.55, (0, 3, 2)), (.8, (0, 4.6, 10))], 'wrench': [(0, none), (.2, (40, 0, 0)), (.4, (-20, 0, 0)), (.6, (50, 0, 0)), (.8, (74, 0, 0))], 'wheel': [(0, none), (.3, (0, 0, 420)), (.8, (0, 0, 720))], **jet})
    # on its face. It takes an empty suit a while to get up
    lie, low = (86, 0, 0), (0, 4.6, 10)
    play('steam.tipped', 80, {
        'root': [(0, lie), (.1, (90, 0, 0)), (.2, (84, 0, 0)), (.3, lie), (2.6, lie), (2.95, (70, 0, 0)), (3.2, (74, 0, 0)), (3.65, (26, 0, 0)), (4, none)], 'root.pos': [(0, low), (.1, (0, 4, 10)), (.2, (0, 5.6, 10)), (.3, low), (2.6, low), (2.95, (0, 6.4, 8.6)), (3.2, (0, 5.4, 9)), (3.65, (0, 3.4, 3.6)), (4, none)], 'torso': [(0, (10, 0, 0)), (.3, (4, 0, 0)), (1.2, (4, 0, 3)), (1.5, (-8, 0, -3)), (1.8, (4, 0, 0)), (2.3, (-10, 0, 3)), (2.6, (4, 0, 0)), (3.2, (-14, 0, 0)), (4, (7, 0, 0))],
        'torso.scale': [(0, (.9, .96, .84)), (3.2, (.9, .96, .84)), (3.7, whole)], 'head': [(0, (-26, 0, 0)), (.2, (-10, 0, 0)), (1.0, (-10, 20, 0)), (1.6, (-24, -20, 0)), (2.4, (-10, 14, 0)), (3.1, (-34, 0, 0)), (4, (-4, 0, 0))],
        'arm_r': [(0, (-160, 0, 20)), (.2, (-150, 0, 34)), (1.1, (-150, 0, 34)), (1.3, (-140, 0, 60)), (1.6, (-156, 0, 30)), (2.8, (-150, 0, 34)), (3.3, (-84, 0, 14)), (4, (-14, 0, 9))], 'arm_l': [(0, (-160, 0, -20)), (.2, (-150, 0, -34)), (1.5, (-150, 0, -34)), (1.8, (-138, 0, -62)), (2.1, (-156, 0, -30)), (2.8, (-150, 0, -34)), (3.3, (-84, 0, -14)), (4, (-8, 0, -11))],
        'fore_r': [(0, (-6, 0, 0)), (3.0, (-6, 0, 0)), (4, (-26, 0, 0))], 'fore_l': [(0, (-6, 0, 0)), (3.0, (-6, 0, 0)), (4, (-22, 0, 0))], 'wrench': [(0, (74, 0, 0)), (3.2, (74, 0, 0)), (3.9, none)],
        'leg_r': [(0, (20, 0, 4)), (.3, (3, 0, 4)), (1.3, (3, 0, 4)), (1.45, (34, 0, 4)), (1.65, (3, 0, 4)), (2.9, (3, 0, 4)), (3.4, (-50, 0, 2)), (4, (0, 5, 2))], 'leg_l': [(0, (24, 0, -4)), (.3, (3, 0, -4)), (1.7, (3, 0, -4)), (1.85, (34, 0, -4)), (2.05, (3, 0, -4)), (2.9, (3, 0, -4)), (3.5, (-20, 0, -2)), (4, (0, -5, -2))],
        'wheel': [(0, none), (.35, (0, 0, 190)), (1.7, (0, 0, 360))]})


# ---------------------------------------------------------------------------------------------------- things
def pressure_gauge():
    """The needle still trembles a little."""
    rng, img = np.random.default_rng(5), np.zeros((16, 16, 4), np.uint8)
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, 6.5 - y
            far, turn = math.hypot(dx, dy), math.degrees(math.atan2(dx, dy))
            if far < 6.4:
                img[y, x] = C(BRASS[int(np.clip(round(2.6 + (dy - dx) * .28 + rng.normal(0, .4)), 0, 5))])
            if far < 4.9:
                img[y, x] = C(DIAL[int(np.clip(round(2 + dy * .2 + rng.normal(0, .4)), 0, 3))])
                if far > 3.3 and abs(turn) < 140:
                    img[y, x] = C(mix(GREEN if turn < 0 else OCHRE if turn < 62 else RED, DIAL[1], .15))
    for x, y in ((7, 7), (8, 6), (9, 5), (10, 4)):
        img[y, x] = C('#2b2420')
    for y in (13, 14, 15):
        for x in (6, 7, 8, 9):
            if y != 13 or x in (7, 8):
                img[y, x] = C(COPPER[int(np.clip(5 - (x - 6) + rng.normal(0, .3), 0, 7))])
    return Image.fromarray(img)


def make():
    base = pipe_ferret().bake()
    for stuff in STUFF:
        for step in (1, 2):
            other = pipe_ferret(stuff, step).bake()
            assert other.texture.shape == base.texture.shape
            png(Image.fromarray(other.texture), 'entity', f'pipe_ferret_{stuff}_{step}')
    write(f'{DATA}/frostbound/recipe/pressure_valve_from_gauge.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [FB + 'pressure_gauge', 'minecraft:lever', 'minecraft:copper_ingot', 'minecraft:copper_ingot'], 'result': {'id': FB + 'pressure_valve', 'count': 1}})


CREATURES = {
    'pipe_ferret': dict(
        name='Pipe Ferret', rig=pipe_ferret,
        voice={'ambient': ('Pipe Ferret chatters', loan('entity.fox.ambient', .5, 1.7)), 'hurt': ('Pipe Ferret hurts', loan('entity.fox.hurt', .7, 1.5)), 'death': ('Pipe Ferret dies', loan('entity.fox.death', .7, 1.5))},
        sounds={'sniff': ('Pipe Ferret sniffs', loan('entity.fox.sniff', .9, 1.4)), 'hatch': ('A hatch opens', loan('block.copper_trapdoor.open', .7, 1.4)), 'squeeze': ('Something is a tight fit', loan('entity.armadillo.roll', .7, 1.2)),
                'stuck': ('Pipe Ferret complains', loan('entity.fox.screech', .25, 1.8)), 'kick': ('Small feet drum on copper', loan('block.copper.hit', .4, 1.7)), 'tug': ('Pipe Ferret pulls', loan('entity.leash_knot.place', .8, 1.2), loan('entity.fox.aggro', .3, 1.6)),
                'pop': ('Something comes loose', loan('entity.chicken.egg', 1.2, .6), loan('item.bottle.fill', .5, 1.7)), 'thump': ('Two ferrets land', loan('entity.rabbit.jump', 1, .6)), 'shake': ('Pipe Ferret shakes itself', loan('entity.wolf.shake', .4, 1.6)),
                'run': ('Claws patter in a pipe', loan('block.copper.step', .5, 1.9)), 'out': ('Pipe Ferret comes out somewhere else', loan('entity.puffer_fish.blow_out', .7, 1.3)), 'lick': ('Pipe Ferret licks', loan('entity.fox.eat', .5, 1.4)),
                'sigh': ('Pipe Ferret breathes out', loan('entity.puffer_fish.blow_out', .6, .8))},
        loot=[drop('minecraft:string', 0, 1)],
        egg=('#c4aa80', [('#ab9068', 7), ('#e8d8b8', 4)], ([
            '................', '................', '................', '...c........c...', '...cc......cc...', '....cccccccc....', '....cssccssc....', '....csksskSc....', '....wwssssww....', '.....wwwwww.....',
            '......wnnw......', '................', '....llllllll....', '.......bb.......', '................', '................'], dict(c=COAT[7], s=SOCK[2], k='#1f1814', S=SOCK[2], w=CREAM[2], n='#7a4a45', l=LEATHER[2], b=BRASS[4])))),
    'the_fitter': dict(
        name='The Fitter', rig=the_fitter,
        voice={'ambient': ('The Fitter hisses', loan('block.fire.extinguish', .15, .6), loan('block.copper.hit', .4, .6)), 'hurt': ('The Fitter dents', loan('block.copper.hit', 1, .7), loan('item.armor.equip_leather', .8, .7)),
               'death': ('The Fitter goes slack', loan('entity.puffer_fish.blow_out', 1, .5), loan('block.copper.break', .8, .6))},
        sounds={'step': ('Lead boots tread', loan('block.copper.step', .7, .6)), 'swing': ('A pipe wrench swings', loan('entity.player.attack.sweep', .8, .7)), 'whistle': ('The Fitter begins to whistle', loan('block.fire.extinguish', .4, 1.8)),
                'strain': ('Seams creak', loan('block.copper_trapdoor.open', 1, .5), loan('entity.armadillo.roll', .8, .6)), 'burst': ('The Fitter lets off steam', loan('block.fire.extinguish', 1.4, .6), loan('entity.breeze.wind_burst', .8, .7)),
                'valve': ('The valve flies open', loan('block.iron_trapdoor.open', 1, .8), loan('block.fire.extinguish', 1.2, 1.1)), 'fall': ('The Fitter falls on its face', loan('block.copper.fall', 1.2, .5), loan('item.armor.equip_leather', 1, .5)),
                'fill': ('The Fitter fills up again', loan('entity.puffer_fish.blow_up', .7, .5))},
        loot=[drop('minecraft:copper_ingot', 0, 2), drop('minecraft:copper_nugget', 1, 4), drop('pressure_gauge', 1, 1, chance=.1)],
        spawns=(100, 1, 1), fear=8, tags=['minecraft:undead', 'frostbound:frost_legion'],
        egg=('#887757', [('#706145', 7), ('#a08f6c', 5)], ([
            '................', '.....cccccc.....', '....cCCCCCCc....', '....cbbbbbbc....', '....cbkkkkbc....', '....cbkkkkbc....', '....cbiiiibc....', '....cbbbbbbc....', '...cccccccccc...', '................',
            '.....bbbbbb.....', '.....bggorb.....', '.....bdnnrb.....', '.....bbbbbb.....', '................', '................'], dict(c=COPPER[4], C=COPPER[6], b=BRASS[4], k='#241f1b', i='#a9bab2', g=GREEN, o=OCHRE, r=RED, d=DIAL[2], n='#2b2420')))),
}
ITEMS = {'pressure_gauge': dict(name='Pressure Gauge', picture=pressure_gauge, desc='Stamped on the back: Pump House 13')}
WORDS = {}
SEEN = [dict(id='tight_fit', title='A Tight Fit', text='Watch a Pipe Ferret go in by one hatch and come out by another', icon='glass_fluid_pipe'),
        dict(id='off_steam', title='Letting Off Steam', text='Turn the valve on the back of the Fitter while the needle is in the red', icon='pressure_gauge')]
TESTS = {'wild_caramel_ferret_two': 2600, 'wild_caramel_ferret_alone': 1600, 'wild_caramel_ferret_pulled': 1400, 'wild_caramel_ferret_apart': 200, 'wild_caramel_ferret_back': 1600, 'wild_caramel_ferret_broken': 1400, 'wild_caramel_ferret_saved': 1400,
         'wild_caramel_ferret_hurt': 1200, 'wild_caramel_fitter_burst': 400, 'wild_caramel_fitter_reach': 200, 'wild_caramel_fitter_away': 300, 'wild_caramel_fitter_cover': 300, 'wild_caramel_fitter_valve': 400, 'wild_caramel_fitter_early': 200, 'wild_caramel_fitter_edge': 600,
         'wild_caramel_fitter_dies': 200, 'wild_caramel_ferret_helper_hurt': 1200, 'wild_caramel_ferret_no_ground': 2600}
