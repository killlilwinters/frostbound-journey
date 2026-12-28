"""apothecary_greenhouse_bog: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py.

The Tonic Toad carries a small greenhouse on its back, and whatever it eats comes up in there. The Bog Distiller was the still in the back room of The Remedy. It was left on a low flame when the lights went out, and it has got up
to see to itself. It still brews. For whom, it has forgotten."""
import math

from wildkit import *

LAND = 'apothecary_greenhouse_bog'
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


# ---------------------------------------------------------------------------------------------------- what both are made of
VERDIGRIS = ramp('#2f4f49', '#3d655c', '#50806f', '#6a9a86', '#8ab39d', n=8)
BRASS = ramp('#7a6136', '#97793f', '#b59553', '#cfb274', n=6)
COPPER = ramp('#54402f', '#6d523b', '#87684a', '#a0805c', '#b79b75', n=8)
MOSS = ramp('#3f5230', '#50663a', '#647c47', '#7b9356', n=7)
RIME = ramp('#c7d6d6', '#dbe6e4', '#eff4f2', n=4)
PANE = ramp('#a3c2bb', '#bcd4cd', '#d4e5df', '#e9f2ee', n=6)
SAGE, THYME, MINT = ramp('#8f7a2e', '#b2993c', '#cfb857', '#e2d181', n=8), ramp('#87402a', '#a95537', '#c4714a', '#d9936a', n=8), ramp('#357a72', '#4b978c', '#69b1a4', '#93ccbf', n=8)
HERBS = {'sage': SAGE, 'thyme': THYME, 'mint': MINT}
AMBER, TEAL, WARM = ramp('#a3661c', '#c5862b', '#dda646', '#efc676', n=6), ramp('#1f6b5e', '#2f8a78', '#4ba893', '#7bc7b1', n=6), ramp('#c46a4a', '#dc8a62', '#eeab80', '#f8cba4', n=6)


def dust(f, much=.4):
    """Rime that has settled: on what lies flat, and a little over its edge."""
    for y, x in zip(*np.nonzero(f.rng.random(f.top.shape[:2]) < much + .2)):
        if f.top[y, x, 3]:
            f.top[y, x] = C(mix(f.top[y, x], f.pick(RIME), .5))
    for a in f.sides():
        for x in range(a.shape[1]):
            if a[0, x, 3] and f.rng.random() < much:
                a[0, x] = C(mix(a[0, x], f.pick(RIME), .35))
    return f


def pane(f, thin=74, frame=None, bars=(), faces=('right', 'front', 'left', 'back', 'top', 'bottom')):
    """Glass one looks through, a little thicker toward its edge, with one soft streak of light; `frame` is the metal round it, `bars` the columns in which there is metal too."""
    for name in faces:
        a = getattr(f, name)
        h, w = a.shape[:2]
        for y in range(h):
            for x in range(w):
                edge = min(x, y, w - 1 - x, h - 1 - y)
                if frame is not None and (edge == 0 or x in bars):
                    a[y, x] = f.pick(frame[2:6] if y == 0 or x == 0 else frame[1:4])
                    continue
                light, alpha = 2.4 - 1.2 * y / max(1, h) + f.rng.normal(0, .35), thin + f.rng.normal(0, 5)
                if name not in ('top', 'bottom') and w > 4 and (x + y) % 9 in (3, 4) and y < h - 1:
                    light, alpha = light + 1.5, alpha + 40
                a[y, x] = (*PANE[int(np.clip(round(light), 0, 5))][:3], int(np.clip(alpha, 40, 200)))


def fluid(colors, alpha=205):
    def paint(f):
        f.material(colors, grain=.6, fall=.9, top=1.2)
        f.alpha(alpha)
    return paint


def shell(bone, boxes, paint):
    """Boxes that make one hollow thing: whatever of a box lies inside another one stays clear, so that one looks through one pane and never through two. paint(f, face, row, column, point) gives the color."""
    def within(p, who):
        return any(all(o[i] < p[i] < o[i] + s[i] for i in range(3)) for o, s in who)

    def skin(k):
        (ox, oy, oz), (w, h, d) = boxes[k]

        def fill(f):
            for name in f.NAMES:
                a = getattr(f, name)
                for row in range(a.shape[0]):
                    for col in range(a.shape[1]):
                        side, down = col + .5, row + .5
                        p, out = {'front': ((ox + side, oy + h - down, oz), (0, 0, -1)), 'back': ((ox + w - side, oy + h - down, oz + d), (0, 0, 1)), 'right': ((ox, oy + h - down, oz + d - side), (-1, 0, 0)),
                                  'left': ((ox + w, oy + h - down, oz + side), (1, 0, 0)), 'top': ((ox + side, oy + h, oz + d - down), (0, 1, 0)), 'bottom': ((ox + side, oy, oz + d - down), (0, -1, 0))}[name]
                        if within(tuple(p[i] + out[i] * .5 for i in range(3)), boxes) or within(tuple(p[i] - out[i] * .5 for i in range(3)), boxes[:k]):
                            continue
                        ink = paint(f, name, row, col, p)
                        if ink is not None:
                            a[row, col] = ink
        return fill
    for k, (origin, size) in enumerate(boxes):
        bone.cube(origin, size, skin(k))


# ---------------------------------------------------------------------------------------------------- tonic toad
HIDE = ramp('#3e4429', '#4f5733', '#626b40', '#777f50', '#8d9465', n=9)
BELLY = ramp('#8c8a62', '#a5a279', '#bbb893', '#cfccad', n=7)
WART = ramp('#6a5a38', '#7e6c45', n=3)
MAW = ramp('#6e4043', '#83504f', '#97625d', n=4)
TONGUE = ramp('#a8565a', '#c4716f', '#d68d86', n=4)
STEPS = 3


def tonic_toad(herb=None, step=0):
    """`herb` and `step`: how far the color of what it has eaten has come up, from the feet to the brow. The grain is the same in all of them, so that only the color moves."""
    r = Rig('tonic_toad', 128, seed=1201, visible=(3, 2))
    up = [-1, 4.4, 8.2, 99][step]

    def dyed(f, y0):
        if not step:
            return
        tint = HERBS[herb]
        for name in f.NAMES:
            a = getattr(f, name)
            for row in range(a.shape[0]):
                y = y0 + f.h if name == 'top' else y0 if name == 'bottom' else y0 + f.h - row - .5
                for col in range(a.shape[1]):
                    if not a[row, col, 3] or y > up + f.rng.normal(0, .8):
                        continue
                    light = (int(a[row, col, 0]) * 3 + int(a[row, col, 1]) * 5 + int(a[row, col, 2])) / 9
                    k = int(np.clip(round((light - 58) / 118 * 7), 0, 7))
                    a[row, col] = C(mix(a[row, col], tint[k], .84))

    def hide(y0, pale=0.0, warts=.1):
        """Mossy above, pale below; bumps in no order."""
        def paint(f):
            f.material(HIDE, grain=.95, fall=1.1, top=.9)
            for name in f.NAMES:
                a = getattr(f, name)
                for row in range(a.shape[0]):
                    low = 1.0 if name == 'bottom' else 0.0 if name == 'top' else np.clip((row - f.h * (1 - pale)) / 2 + .5, 0, 1)
                    for col in range(a.shape[1]):
                        if low > 0:
                            a[row, col] = C(mix(a[row, col], f.pick(BELLY[1:6]), float(low) * .85))
                        elif f.rng.random() < warts:
                            a[row, col] = C(mix(a[row, col], f.pick(WART), .55))
            dyed(f, y0)
        return paint

    root = r.bone('root')
    body = root.bone('body', (0, 2.5, 4))
    body.cube((-6, 1.6, -4), (12, 7, 11), hide(1.6, .35))
    body.cube((-5, 2.4, 6.4), (10, 5, 2), hide(2.4, .3))
    head = body.bone('head', (0, 5, -3.6))

    def maw(f, a):
        for y in range(a.shape[0]):
            for x in range(a.shape[1]):
                rim = min(x, a.shape[1] - 1 - x, y if a is f.bottom else a.shape[0] - 1 - y) == 0
                a[y, x] = C(mix(a[y, x], f.pick(MAW[1:]), .8)) if rim else f.pick(MAW)

    def crown(f):
        hide(4.6, 0, .07)(f)
        maw(f, f.bottom)
    head.cube((-5.5, 4.6, -9.6), (11, 4, 6), crown)

    def lips(f):
        hide(2, .75, 0)(f)
        for side in (f.right, f.front, f.left):                                             # the long line of its mouth
            for x in range(side.shape[1]):
                side[0, x] = C(mix(side[0, x], HIDE[0], .72))
        maw(f, f.top)
    jaw = head.bone('jaw', (0, 4.6, -4))
    jaw.cube((-5.5, 2, -9.6), (11, 3, 6), lips, inflate=-.06)

    def pouch(f):
        f.material(BELLY[2:], grain=.5, fall=.8)
        dyed(f, 1)
    sac = jaw.bone('sac', (0, 4.2, -7.4))
    sac.cube((-4, 1.2, -9.7), (8, 3, 4), pouch)                                             # round, when it is full: every box a little inside the one before
    sac.cube((-3, 1.25, -10.3), (6, 2, 5), pouch)
    sac.cube((-3, .6, -9.6), (6, 3, 4), pouch)

    def tongue(f):
        f.material(TONGUE, grain=.6)
    head.bone('tongue', (0, 4.8, -8.4)).cube((-1, 4.3, -20.4), (2, 1, 12), tongue)
    for side, sx in (('r', -1), ('l', 1)):
        eye = head.bone(f'eye_{side}', (sx * 3.6, 8.4, -6.6))

        def ball(f):
            hide(8, 0, .05)(f)
            for a in ((f.left if sx > 0 else f.right), f.front):                            # gold, and a slit that lies down
                h, w = a.shape[:2]
                for x in range(w):
                    a[1, x] = f.pick(BRASS[3:5])
                a[2, :] = a[1, :]
                a[1, 1 if a is f.front else slice(1, 3)] = C('#241f18')
                a[1, (0 if sx > 0 else 2) if a is f.front else 0] = f.pick(BRASS[2:4])
        eye.cube((sx * 3.6 - 1.5, 7.6, -8.2), (3, 3, 3), ball)
    for side, sx in (('r', -1), ('l', 1)):
        front = root.bone(f'arm_{side}', (sx * 5, 4, -3))
        front.cube((sx * 5.6 - 1.5, .6, -4.6), (3, 4, 3), hide(.6, .2), share=None, mirror=sx > 0)
        front.cube((sx * 6 - 2, 0, -7), (4, 1, 4), hide(0, 0, 0), mirror=sx > 0)
        back = root.bone(f'leg_{side}', (sx * 5.6, 3.4, 6))
        back.cube((sx * 6.6 - 2, 1, 1), (4, 5, 7), hide(1, .2), mirror=sx > 0)
        back.cube((sx * 7.2 - 2.5, 0, -1), (5, 1, 6), hide(0, 0, 0), mirror=sx > 0)

    # the greenhouse: a tray of moss, four walls of glass between posts, and a roof with a skylight on either side
    house = body.bone('house', (0, 8.4, 1.6))

    def tray(f):
        f.material(VERDIGRIS, grain=.8, fall=.8)
        for y in range(f.d):
            for x in range(f.w):
                if f.rng.random() < .75:
                    f.top[y, x] = f.pick(MOSS)
        for a in f.sides():
            for x in range(a.shape[1]):
                if f.rng.random() < .35:
                    a[0, x] = f.pick(MOSS)
    house.cube((-4.5, 8.3, -2.9), (9, 1, 9), tray)
    house.cube((-4, 9.3, -2.4), (8, 5, 8), lambda f: pane(f, frame=VERDIGRIS, bars=(4,), faces=('right', 'front', 'left', 'back')))
    for z in (-2.4, 4.6):                                                                  # the gables
        house.cube((-3, 14.3, z), (6, 1, 1), lambda f: f.material(VERDIGRIS[1:6], grain=.6), inflate=-.03)
        house.cube((-1.5, 15.2, z), (3, 1, 1), lambda f: f.material(VERDIGRIS[1:6], grain=.6), inflate=-.05)

    def light(f):
        pane(f, 84, frame=VERDIGRIS, bars=(4,), faces=('top',))
        f.bottom[:] = 0
        for a in f.sides():
            a[:] = [[f.pick(VERDIGRIS[2:6]) for _ in range(a.shape[1])] for _ in range(a.shape[0])]
        for x in range(f.w):                                                                # snow has slid down and stopped at the gutter
            if f.rng.random() < .4:
                f.top[-2, x] = f.pick(RIME)
    # a sheet lies along x before it is turned; its hinge is the ridge
    for side, sx in (('r', -1), ('l', 1)):
        roof = house.bone(f'roof_{side}', (0, 16.9, 1.6), (0, 0, sx * 32))
        roof.cube((0 if sx > 0 else -6, 16.4, -3.4), (6, 1, 10), light, inflate=-.02 if sx > 0 else -.04)
    house.cube((-1, 16.5, -3.9), (2, 1, 11), lambda f: f.material(VERDIGRIS[2:7], grain=.6))

    def leaves(tint, kind):
        def paint(f):
            rows = {'sage': ['l...l', 'Ll.lL', '.LsL.', 'l.s.l', '.lsl.'], 'thyme': ['b.b.b', '.b.b.', 'L.s.L', '.lsl.', '..s..'], 'mint': ['..l..', '.LsL.', 'l.s.l', 'lLsLl', '..s..']}[kind]
            key = dict(l=tint[5], L=tint[3], s=MOSS[2], b=tint[7])
            for face in ('front', 'back'):
                f.stamp(face, 0, 0, rows, key)
        return paint
    for kind, tint in HERBS.items():
        x, z, turn = {'sage': (-1.9, .2, 45), 'thyme': (1.9, .9, 38), 'mint': (-.3, 3.7, 52)}[kind]
        sprout = house.bone(kind, (x, 9.4, z))
        for way in (turn, turn - 90):
            sprout.cube((x - 2.5, 9.35, z), (5, 5, 0), leaves(tint, kind), rot=(0, way, 0), pivot=(x, 9.4, z))
    mist = house.bone('mist', (0, 9.4, 1.6))

    def breath(f):
        f.material(RIME, grain=.3)
        f.alpha(120)
    for k, (x, z) in enumerate(((-2.4, -.6), (1.6, .4), (-.8, 3.6), (2.2, 3.4), (-2.6, 2))):
        mist.bone(f'puff_{k}', (x, 9.8, z)).cube((x - .5, 9.4, z - .5), (1, 1, 1), breath, share='puff')
    toad_moves(r)
    return r


def toad_moves(r):
    herbs = ('sage', 'thyme', 'mint')
    still = {'body': ((-7, 0, 0), none), 'head': ((5, 0, 0), none)}
    flat = (.9, .45, .8)

    def rising(a, end, cycles, high=3.6):
        """What is in the glass never stops: it goes up, and fades under the roof."""
        for k in range(5):
            keys, size, off = [], [], k / 5
            for j in range(cycles + 1):
                for t, y, s in ((0, 0, .1), (.15, high * .15, 1), (.8, high * .8, 1), (.999, high, .1)):
                    at = (j - off + t) / cycles * end
                    if 0 <= at <= end:
                        keys.append((at, ((math.sin(at * 3 + k)) * .3, y, 0)))
                        size.append((at, (s, s, s)))
            at0 = ((off) % 1) * high
            keys = [(0, (0, at0, 0))] + [q for q in keys if q[0] > .001] if keys[0][0] > .001 else keys
            size = [(0, whole)] + [q for q in size if q[0] > .001] if size[0][0] > .001 else size
            if keys[-1][0] < end - .001:
                keys.append((end, (0, at0, 0)))
                size.append((end, whole))
            a.pos(f'puff_{k}', *keys)
            a.scale(f'puff_{k}', *size)
        return a

    def play(name, ticks, tracks, loop=False, cycles=None):
        a = act(r, name, ticks, still, {'tongue.scale': [(0, (1, 1, .01))], 'sac.scale': [(0, flat)], **tracks}, loop=loop)
        return rising(a, ticks / 20, cycles or max(1, round(ticks / 40)))

    a = r.anim('misc.idle', 4, True)
    a.wave('body', (1, 0, 0), base=(-7, 0, 0)).wave('head', (1.2, 0, .8), base=(5, 0, 0), phase=.3)
    a.scale('tongue', (0, (1, 1, .01)), (4, (1, 1, .01)))
    a.scale('sac', *[(k * .25, (.9, .45 + (.16 if k % 2 else 0), .8 + (.1 if k % 2 else 0))) for k in range(17)])     # its throat never stands still
    for eye in ('eye_r', 'eye_l'):
        a.pos(eye, (0, none), (2.7, none), (2.8, (0, -1.5, 0)), (2.9, (0, -1.5, 0)), (3.05, none), (4, none))
    a.wave('roof_r', (0, 0, 1), cycles=2).wave('roof_l', (0, 0, -1), cycles=2, phase=.2)
    rising(a, 4, 2)

    # what the renderer does when a herb comes up in the glass. No act: only the scenes for Moblab put it on top of the others
    for kind in herbs:
        r.anim('glass.' + kind, 1, True).scale(kind, (0, (1.69, 2.04, 1.69)), (1, (1.69, 2.04, 1.69)))

    # it has seen something green. One eye first
    play('tonic.eye', 40, {
        'head': [(0, (5, 0, 0)), (.3, (8, -16, 6)), (.8, (8, -16, 6)), (1.05, (8, 16, -6)), (1.5, (8, 16, -6)), (1.75, (12, 0, 0)), (2, (12, 0, 0))],
        'body': [(0, (-7, 0, 0)), (1.6, (-7, 0, 0)), (2, (-1, 0, 0))], 'body.pos': [(0, none), (1.6, none), (2, (0, -.6, -1))]})
    # the tongue is there and back before one has seen it; the rest of the toad comes after
    play('tonic.lick', 22, {
        'head': [(0, (12, 0, 0)), (.2, (-10, 0, 0)), (.42, (6, 0, 0)), (.6, (5, 0, 0))], 'jaw': [(0, none), (.12, (30, 0, 0)), (.36, (30, 0, 0)), (.46, (0, 0, 0)), (.55, (6, 0, 0)), (.62, none)],
        'tongue.scale': [(0, (1, 1, .01)), (.14, (1, 1, .01)), (.2, whole), (.28, whole), (.36, (1, 1, .01))], 'body': [(0, (-1, 0, 0)), (.2, (2, 0, 0)), (.42, (-12, 0, 0)), (.7, (-7, 0, 0))],
        'body.pos': [(0, (0, -.6, -1)), (.2, (0, -.6, -2)), (.5, none)]})
    # smack, smack, and then it swallows. It needs its eyes for that
    chew = [(0, none)]
    for k in range(4):
        chew += [(.12 + k * .28, (9, 0, 2 if k % 2 else -2)), (.26 + k * .28, none)]
    down = [(0, none), (1.3, none), (1.42, (0, -2.4, 0)), (1.75, (0, -2.4, 0)), (1.95, (0, .3, 0)), (2.05, none)]
    play('tonic.chew', 44, {
        'jaw': chew, 'eye_r.pos': down, 'eye_l.pos': down, 'head': [(0, (5, 0, 0)), (.4, (3, 0, 4)), (.8, (3, 0, -4)), (1.2, (4, 0, 0)), (1.45, (12, 0, 0)), (1.75, (12, 0, 0)), (2.0, (2, 0, 0)), (2.2, (5, 0, 0))],
        'sac.scale': [(0, flat), (1.4, flat), (1.6, (1, .7, .95)), (1.9, flat)]})
    # hm
    play('tonic.consider', 50, {
        'head': [(0, (5, 0, 0)), (.4, (-4, 0, 13)), (1.1, (-4, 0, 13)), (1.4, (-4, 0, -9)), (1.9, (-4, 0, -9)), (2.1, (0, 0, 0)), (2.5, (0, 0, 0))],
        'eye_r.pos': [(0, none), (.5, (0, -.9, 0)), (1.2, (0, -.9, 0)), (1.4, none)], 'eye_l.pos': [(0, none), (1.4, none), (1.55, (0, -.9, 0)), (1.95, (0, -.9, 0)), (2.1, (0, .5, 0)), (2.5, none)],
        'body.pos': [(0, none), (2.0, none), (2.12, (0, .8, 0)), (2.25, none)]})
    # here it comes. The color goes up it, and the air stays in it
    swell = [(0, flat), (.5, (1, .7, 1)), (.7, (.95, .6, .95)), (1.2, (1.15, 1.05, 1.2)), (1.4, (1.08, .95, 1.1)), (2.0, (1.3, 1.55, 1.5)), (2.2, (1.26, 1.48, 1.44)), (2.5, (1.32, 1.72, 1.62))]
    wide = [(0, none), (1.2, (0, .4, 0)), (2.5, (0, .9, 0))]
    play('tonic.swell', 50, {
        'sac.scale': swell, 'head': [(0, none), (1.2, (-6, 0, 0)), (2.0, (-13, 0, 0)), (2.5, (-16, 0, 0))], 'body': [(0, (-7, 0, 0)), (1.2, (-10, 0, 0)), (2.5, (-16, 0, 0))],
        'body.scale': [(0, whole), (1.2, (1.03, 1.02, 1)), (2.0, (1.07, 1.04, 1.02)), (2.5, (1.09, 1.05, 1.02))], 'eye_r.pos': wide, 'eye_l.pos': wide,
        'house': [(0, none), (1.8, none), *[(1.9 + k * .1, (0, 0, 2.5 if k % 2 else -2.5)) for k in range(6)], (2.5, none)]}, cycles=3)
    # and out with it: it slides back a little, and the skylights fly open
    play('tonic.burp', 36, {
        'sac.scale': [(0, (1.32, 1.72, 1.62)), (.1, (1.34, 1.82, 1.7)), (.3, (.9, .5, .85)), (.45, (.8, .3, .7)), (.8, flat)], 'jaw': [(0, none), (.08, none), (.16, (31, 0, 0)), (.55, (27, 0, 0)), (.75, none)],
        'head': [(0, (-16, 0, 0)), (.08, (-20, 0, 0)), (.18, (-9, 0, 0)), (.55, (-10, 0, 0)), (.9, (5, 0, 0))], 'body': [(0, (-16, 0, 0)), (.08, (-18, 0, 0)), (.2, (-3, 0, 0)), (.6, (-6, 0, 0)), (.9, (-7, 0, 0))],
        'body.scale': [(0, (1.09, 1.05, 1.02)), (.2, (.97, .95, 1)), (.5, whole)], 'root.pos': [(0, none), (.12, none), (.3, (0, 0, 2.6)), (1.8, (0, 0, 2.6))],
        'roof_r': [(0, none), (.12, none), (.22, (0, 0, 74)), (.5, (0, 0, 58)), (.75, (0, 0, -3)), (.85, (0, 0, 7)), (.95, none)], 'roof_l': [(0, none), (.16, none), (.26, (0, 0, -66)), (.6, (0, 0, -50)), (.9, (0, 0, 3)), (1.0, (0, 0, -7)), (1.1, none)],
        'eye_r.pos': [(0, (0, .9, 0)), (.1, (0, -1.6, 0)), (.55, (0, -1.6, 0)), (.75, none)], 'eye_l.pos': [(0, (0, .9, 0)), (.1, (0, -1.6, 0)), (.55, (0, -1.6, 0)), (.75, none)]}, cycles=2)
    # who was that? And once more, very small
    play('tonic.hiccup', 60, {
        'root.pos': [(0, (0, 0, 2.6)), (1.7, (0, 0, 2.6)), (1.78, (0, 1.4, 2.6)), (1.88, (0, 0, 2.6)), (2.4, (0, 0, 2.6)), (2.9, none)],
        'head': [(0, (5, 0, 0)), (.3, (0, 30, 0)), (.75, (0, 30, 0)), (1.0, (0, -30, 0)), (1.45, (0, -30, 0)), (1.65, (4, 0, 0)), (1.78, (-12, 0, 0)), (1.95, (5, 0, 0)), (2.4, (9, 0, 0)), (3, (5, 0, 0))],
        'jaw': [(0, none), (1.72, none), (1.78, (16, 0, 0)), (1.92, none)], 'sac.scale': [(0, flat), (1.6, flat), (1.74, (1, .85, 1.05)), (1.86, flat)],
        'roof_r': [(0, none), (1.78, none), (1.86, (0, 0, 26)), (2.0, none)], 'roof_l': [(0, none), (1.8, none), (1.88, (0, 0, -20)), (2.04, none)],
        'eye_r.pos': [(0, none), (2.1, none), (2.3, (0, -1.7, 0)), (3, none)], 'eye_l.pos': [(0, none), (2.1, none), (2.3, (0, -1.7, 0)), (3, none)]}, cycles=2)


# ---------------------------------------------------------------------------------------------------- bog distiller
IRON = ramp('#262a29', '#343a38', '#454c49', '#59615d', n=7)
PEAT = ramp('#4f6358', '#667c6e', '#829789', '#a0b3a5', '#c0cec2', n=8)


def bog_distiller():
    r = Rig('bog_distiller', 128, seed=1229, visible=(4, 4))

    def pot(f):
        """Copper that has stood in the wet for years; the rime has come down from the rim."""
        f.material(COPPER, grain=.85, fall=1.6, top=1.2)
        for a in f.sides():
            h, w = a.shape[:2]
            for x in range(w):
                for y in range(h):
                    if f.rng.random() < .12 + .3 * y / h:
                        a[y, x] = C(mix(a[y, x], f.pick(VERDIGRIS[2:6]), .55))
        dust(f, .5)

    def ice(alpha=214):
        """Bog water: brown and green in it, and light only at its edges."""
        def paint(f):
            f.material(PEAT, grain=.8, fall=1.5, top=1.5)
            for a in f.sides():
                for x in range(a.shape[1]):
                    a[0, x] = C(mix(a[0, x], f.pick(RIME), .4))
            f.alpha(alpha)
        return paint

    def iron(f):
        f.material(IRON, grain=.7, fall=.9)
        dust(f, .15)

    root = r.bone('root')
    torso = root.bone('torso', (0, 10, 0))
    torso.cube((-6, 10, -5), (12, 9, 10), pot)
    torso.cube((-5, 10.2, -6), (10, 8, 12), pot, inflate=.05)
    torso.cube((-4, 8.4, -4), (8, 2, 8), pot)

    def door(f):
        """The fire door. What burns behind it now gives light and no warmth."""
        f.material(IRON[1:], grain=.6, fall=.5)
        for y in range(1, 4):
            for x in range(1, f.w - 1):
                deep = C('#1d2422') if x % 2 == 1 else IRON[4]
                f.front[y, x] = deep
                if x % 2 == 1 and y >= 2:
                    f.front[y, x] = C(mix('#7fb7a4', '#b9dccb', float(f.rng.random())))
                    f.lit['front'][y, x] = True
    torso.cube((-3.5, 11, -6.7), (7, 5, 1), door)
    for x in (-5, 2):                                                                       # hinges of brass
        torso.cube((x - .02 if x < 0 else x + 1.02, 12, -6.9), (2, 1, 1), lambda f: f.material(BRASS, grain=.5))
    torso.cube((-5.5, 18.6, -5.5), (11, 1, 11), lambda f: dust(f.material(BRASS, grain=.6, fall=.4), .3))
    torso.cube((-11, 17.2, -2), (22, 1, 5), lambda f: dust(f.material(COPPER[1:], grain=.6), .4))        # the yoke the two bottles stand on

    # the glass in the middle: it is empty, unless it is not
    bulb = torso.bone('bulb', (0, 19.6, 0))

    def clear(f, face, row, col, p):
        rib = abs(p[0]) < .9 and abs(p[2]) > 3 or abs(p[2]) < .9 and abs(p[0]) > 3
        if rib or p[1] < 22.2 and abs(p[1] - 21.5) < .6:
            return f.pick(BRASS[1:5])
        a = getattr(f, face)
        light, alpha = 3 + (p[1] - 21) * .2 + f.rng.normal(0, .35), 34 + (p[1] - 21) * 3 + f.rng.normal(0, 4)
        if face not in ('top', 'bottom') and (col - row * .5) % 8 < 1.4 and 0 < row < a.shape[0] - 1:
            light, alpha = light + 1.4, alpha + 50
        return (*PANE[int(np.clip(round(light), 0, 5))][:3], int(np.clip(alpha, 30, 190)))
    boxes = [((-3, 19.6, -3), (6, 2, 6))]
    y = 21.6
    for half, high in ((4, 1), (5, 5), (4, 1)):
        for w, d in ((half, half - 1), (half - 1, half)):
            boxes.append(((-w, y, -d), (2 * w, high, 2 * d)))
        y += high
    shell(bulb, boxes, clear)
    bulb.cube((-3, 28.5, -3), (6, 2, 6), pot)
    essence = bulb.bone('essence', (0, 22, 0))
    essence.cube((-3.5, 21.9, -3.5), (7, 5, 7), fluid(WARM, 158))
    swirl = bulb.bone('swirl', (0, 24, 0))
    for k, (x, y_, z) in enumerate(((-2.6, 22.6, 1.2), (2.2, 23.6, -1.6), (.6, 24.8, 2.4), (-1.6, 25.4, -2.2), (2.5, 22.4, 2))):
        swirl.cube((x - .5, y_, z - .5), (1, 1, 1), lambda f: f.material(WARM[3:], grain=.4), share='spark')

    # the long beak of the helm, and what drips from it
    def spout(f):
        f.material(COPPER, grain=.7, fall=1.2, top=1)
        for face in f.sides() + [f.top]:
            for y, x in zip(*np.nonzero(f.rng.random(face.shape[:2]) < .3)):
                face[y, x] = C(mix(face[y, x], f.pick(VERDIGRIS[2:6]), .6))

    beak = bulb.bone('beak', (0, 28.4, -2), (34, 0, 0))
    beak.cube((-2.5, 25.9, -7), (5, 5, 5), spout)
    beak.cube((-3, 25.4, -4.4), (6, 6, 1), lambda f: f.material(BRASS, grain=.5))
    tip = beak.bone('tip', (0, 28.4, -7))
    tip.cube((-2, 26.4, -11), (4, 4, 5), spout)
    tip.cube((-1.5, 26.9, -14.6), (3, 3, 4), spout)
    tip.cube((-1, 27.4, -17.6), (2, 2, 3), spout)
    tip.cube((-2, 26.4, -11.4), (4, 4, 1), lambda f: f.material(BRASS, grain=.5), inflate=.2)
    drip = tip.bone('drip', (0, 27.6, -17), (-40, 0, 0))
    drip.cube((-.5, 24.8, -17.4), (1, 3, 1), ice(200))

    # two bottles, and there is always something going on in them
    for side, sx, what in (('a', -1, AMBER), ('b', 1, TEAL)):
        glass = torso.bone(f'bottle_{side}', (sx * 8.2, 18.2, .5))
        glass.cube((sx * 8.2 - 2.5, 18.2, -2), (5, 7, 5), lambda f: pane(f, 50, frame=VERDIGRIS))
        glass.cube((sx * 8.2 - 1, 25.2, -.5), (2, 1, 2), lambda f: f.material(BRASS, grain=.5))
        glass.bone(f'level_{side}', (sx * 8.2, 18.8, .5)).cube((sx * 8.2 - 2, 18.7, -1.5), (4, 5, 4), fluid(what, 196), inflate=-.1)
        for k, (x, z) in enumerate(((-.9, -.6), (.8, .9), (.2, -1))):
            glass.bone(f'rise_{side}{k}', (sx * 8.2 + x, 19.5, .5 + z)).cube((sx * 8.2 + x - .5, 19, z), (1, 1, 1), lambda f, w=what: f.material(w[3:], grain=.4), share='bead_' + side)
    for side, sx in (('r', -1), ('l', 1)):
        arm = torso.bone(f'arm_{side}', (sx * 8.4, 17.2, .5))
        arm.cube((sx * 8.4 - 1.5, 10, -1), (3, 7, 3), ice(), share='upper', mirror=sx > 0, inflate=-.04)
        fore = arm.bone(f'fore_{side}', (sx * 8.4, 10.4, .5))
        fore.cube((sx * 8.4 - 1.5, 4, -1), (3, 7, 3), ice(), share='fore', mirror=sx > 0, inflate=.06)
        fore.cube((sx * 8.4 - 2, 2.2, -1.5), (4, 2, 4), ice(226), share='palm', mirror=sx > 0)
        for x, z, long_ in ((-1.6, -1.2, 2), (.6, -1.4, 3), (-.8, 1.2, 2)):                 # fingers that have run down and stayed
            fore.cube((sx * 8.4 + x, 2.4 - long_, z), (1, long_, 1), ice(200))
    hand = r.by_name['fore_r'].bone('hand', (-8.4, 2.4, .5))
    for name, what in (('dram_a', AMBER), ('dram_b', TEAL)):
        dram = hand.bone(name, (-8.4, 1.6, .5))
        flask(dram, (-8.4 if what is AMBER else -8.33, -2.6, .5), what)
    # the iron stand it was put on: three legs, and it walks like one who has never needed to
    for name, x, z, turn in (('leg_r', -4.6, -3.4, 38), ('leg_l', 4.6, -3.4, -38), ('leg_b', 0, 4.8, 180)):
        leg = root.bone(name, (x, 10, z))
        leg.cube((x - 1, 0, z - 1), (2, 11, 2), iron, share='leg')
        leg.cube((x - 1.5, 0, z - 1.5), (3, 1, 3), iron, share='foot')
        leg.cube((x - 1.5, 8, z - 1.5), (3, 2, 3), lambda f: f.material(BRASS, grain=.5), share='knee')
    distiller_moves(r)
    return r


def flask(bone, at, what):
    """What it throws: a round flask with a short neck, stopped with a rag."""
    x, y, z = at
    bone.cube((x - 2.5, y, z - 2.5), (5, 4, 5), lambda f: pane(f, 78, frame=None))
    bone.cube((x - 2, y + .3, z - 2), (4, 3, 4), fluid(what, 214), inflate=-.04)
    bone.cube((x - 1.5, y + 4, z - 1.5), (3, 1, 3), lambda f: f.material(BRASS, grain=.5), inflate=-.02)


def distiller_moves(r):
    HOLD = {'torso': ((6, 0, 0), none), 'arm_r': ((-16, 0, 7), none), 'arm_l': ((-16, 0, -7), none), 'fore_r': ((-34, 0, 0), none), 'fore_l': ((-34, 0, 0), none), 'leg_r': ((-7, 0, 5), none), 'leg_l': ((-7, 0, -5), none), 'leg_b': ((9, 0, 0), none)}
    empty, low = (1, .02, 1), (1, .55, 1)

    def bubbles(a, end, cycles, busy=1.0):
        for side in 'ab':
            for k in range(3):
                keys, size, off = [], [], (k / 3 + (.17 if side == 'b' else 0)) % 1
                n = max(1, round(cycles * (1 + .3 * k)))
                for j in range(-1, n + 1):
                    for t, y, s in ((0, 0, .1), (.12, .5, .9), (.86, 3.4, 1), (.98, 3.8, .1)):
                        at = (j + off + t) / n * end
                        if 0 <= at <= end:
                            keys.append((at, (math.sin(at * 5 + k) * .3 * busy, y, 0)))
                            size.append((at, (s, s, s)))
                first, last = keys[0], keys[-1]
                if first[0] > .001:
                    keys.insert(0, (0, last[1]))
                    size.insert(0, (0, size[-1][1]))
                if last[0] < end - .001:
                    keys.append((end, keys[0][1]))
                    size.append((end, size[0][1]))
                a.pos(f'rise_{side}{k}', *keys).scale(f'rise_{side}{k}', *size)
        return a

    def play(name, ticks, tracks, loop=False, cycles=None, full=False, drams=()):
        a = act(r, name, ticks, HOLD, {**({} if full else {'essence.scale': [(0, gone)], 'swirl.scale': [(0, gone)]}), **tracks}, loop=loop, hidden=[d for d in ('dram_a', 'dram_b') if d not in drams])
        return bubbles(a, ticks / 20, cycles or max(1, round(ticks / 26)))

    def idle(name, full):
        a = r.anim(name, 4, True)
        a.wave('torso', (1.2, 0, 1), base=(6, 0, 0)).wave('beak', (2.2, 3, 0), phase=.3).wave('tip', (2.6, 0, 0), phase=.55).wave('bulb', (.6, 0, .8), phase=.2)
        for bone in ('arm_r', 'arm_l', 'fore_r', 'fore_l'):
            a.wave(bone, (2, 0, 1), base=HOLD[bone][0], phase=.2 if bone[-1] == 'r' else .6)
        for bone in ('leg_r', 'leg_l', 'leg_b'):
            a.rot(bone, (0, HOLD[bone][0]), (4, HOLD[bone][0]))
        a.pos('drip', (0, none), (4, none)).scale('drip', (0, (1, .8, 1)), (2.6, (1, 1.2, 1)), (2.7, (1, .8, 1)), (4, (1, .8, 1)))
        a.wave('level_a', (0, .03, 0), base=(1, .97, 1), channel='scale', cycles=2).wave('level_b', (0, .03, 0), base=(1, .97, 1), channel='scale', cycles=2, phase=.4)
        if full:
            a.wave('essence', (0, .05, 0), base=(1, .94, 1), channel='scale', cycles=3).rot('swirl', (0, none), (4, (0, 720, 0))).wave('swirl', (0, .7, 0), channel='position', cycles=2)
        else:
            a.scale('essence', (0, gone), (4, gone)).scale('swirl', (0, gone), (4, gone))
        for d in ('dram_a', 'dram_b'):
            a.scale(d, (0, gone), (4, gone))
        bubbles(a, 4, 3)
    idle('misc.idle', False)
    idle('misc.laden', True)

    # it draws a measure from one of the two, holds it up against the light, and throws. The bottle it comes from sinks
    for side, sign, name in (('a', 1, 'draught.amber'), ('b', -1, 'draught.teal')):
        dram, reach = f'dram_{side}', (-150, 0, 14) if side == 'a' else (-128, -46, 0)
        play(name, 38, {
            'torso': [(0, (6, 0, 0)), (.3, (2, 10 * sign, 5 * sign)), (.7, (2, 10 * sign, 5 * sign)), (.95, (-10, 22, 0)), (1.18, (-15, 28, 0)), (1.3, (6, -6, 0)), (1.44, (25, -24, 0)), (1.56, (23, -20, 0)), (1.9, (6, 0, 0))],
            'arm_r': [(0, (-16, 0, 7)), (.3, reach), (.65, reach), (.95, (-172, 0, 16)), (1.18, (-196, 0, 18)), (1.3, (-138, 0, 8)), (1.44, (-58, 0, 0)), (1.58, (-40, 0, 0)), (1.9, (-16, 0, 7))],
            'fore_r': [(0, (-34, 0, 0)), (.3, (-46, 0, 0)), (.65, (-46, 0, 0)), (.95, (-30, 0, 0)), (1.18, (-54, 0, 0)), (1.3, (-14, 0, 0)), (1.44, (-4, 0, 0)), (1.9, (-34, 0, 0))],
            'beak': [(0, none), (.35, (-4, 26 * sign, 0)), (.7, (-4, 26 * sign, 0)), (1.0, (-14, 0, 0)), (1.2, (-16, 0, 0)), (1.42, (14, 0, 0)), (1.9, none)], 'tip': [(0, none), (1.2, (-10, 0, 0)), (1.46, (16, 0, 0)), (1.66, (-5, 0, 0)), (1.9, none)],
            f'{dram}.scale': [(0, gone), (.42, gone), (.5, (.6, .6, .6)), (.62, whole), (1.299, whole), (1.3, gone)], f'level_{side}.scale': [(0, whole), (.4, whole), (.65, low), (1.3, low), (1.9, (1, .9, 1))],
            'leg_b': [(0, (9, 0, 0)), (1.2, (4, 0, 0)), (1.42, (20, 0, 0)), (1.9, (9, 0, 0))]}, drams=(dram,), cycles=2)
    # somebody's warmth comes in by the beak. The glass fills
    play('draught.draw', 40, {
        'beak': [(0, none), (.2, (-26, 0, 0)), (1.6, (-22, 0, 0)), (2, none)], 'tip': [(0, none), (.2, (-26, 0, 0)), (1.6, (-22, 0, 0)), (2, none)], 'torso': [(0, (6, 0, 0)), (.25, (-8, 0, 0)), (1.6, (-10, 0, 0)), (2, (6, 0, 0))],
        'arm_r': [(0, (-16, 0, 7)), (.3, (-60, 0, 38)), (1.6, (-66, 0, 42)), (2, (-16, 0, 7))], 'arm_l': [(0, (-16, 0, -7)), (.3, (-60, 0, -38)), (1.6, (-66, 0, -42)), (2, (-16, 0, -7))],
        'essence.scale': [(0, empty), (.3, empty), (1.5, (1, .9, 1)), (1.7, (1, 1.02, 1)), (2, (1, .95, 1))], 'swirl.scale': [(0, gone), (.6, gone), (.9, whole)], 'swirl': [(0, none), (2, (0, 720, 0))],
        'bulb': [(0, none), *[(.3 + k * .15, (0, 0, 2 if k % 2 else -2)) for k in range(9)], (1.7, none)]}, full=True)
    # and it drinks it. That takes a while, and one can see how much is left
    play('draught.drink', 60, {
        'torso': [(0, (6, 0, 0)), (.4, (-18, 0, 0)), (2.5, (-22, 0, 0)), (3, (6, 0, 0))], 'beak': [(0, none), (.4, (-34, 0, 0)), (2.5, (-38, 0, 0)), (3, none)], 'tip': [(0, none), (.4, (-20, 0, 0)), (2.5, (-24, 0, 0)), (3, none)],
        'arm_r': [(0, (-16, 0, 7)), (.4, (-148, 0, -14)), (2.5, (-148, 0, -14)), (3, (-16, 0, 7))], 'arm_l': [(0, (-16, 0, -7)), (.4, (-148, 0, 14)), (2.5, (-148, 0, 14)), (3, (-16, 0, -7))],
        'essence.scale': [(0, (1, .95, 1)), (.6, (1, .95, 1)), (1.0, (1, .7, 1)), (1.2, (1, .7, 1)), (1.6, (1, .42, 1)), (1.8, (1, .42, 1)), (2.3, (1, .02, 1)), (2.4, gone)], 'swirl.scale': [(0, whole), (1.6, whole), (2.2, gone)], 'swirl': [(0, none), (3, (0, 1080, 0))],
        'bulb.scale': [(0, whole), (1.0, (.97, 1.02, .97)), (1.2, whole), (1.6, (.97, 1.02, .97)), (1.8, whole), (2.3, (.97, 1.02, .97)), (2.5, whole)]}, full=True)
    # somebody has got at the glass: it all runs out again
    play('draught.spill', 50, {
        'torso': [(0, (6, 0, 0)), (.12, (28, 0, 10)), (.4, (20, 0, -8)), (.8, (24, 0, 5)), (1.6, (22, 0, -3)), (2.2, (22, 0, 0)), (2.5, (6, 0, 0))], 'beak': [(0, none), (.12, (30, 0, 14)), (.4, (18, 0, -10)), (1.0, (22, 0, 0)), (2.1, (22, 0, 0)), (2.5, none)],
        'arm_r': [(0, (-16, 0, 7)), (.15, (-120, 0, 60)), (.5, (-172, 0, -26)), (2.0, (-172, 0, -26)), (2.5, (-16, 0, 7))], 'arm_l': [(0, (-16, 0, -7)), (.15, (-120, 0, -60)), (.55, (-168, 0, 26)), (2.0, (-168, 0, 26)), (2.5, (-16, 0, -7))],
        'essence.scale': [(0, (1, .95, 1)), (.1, (1.06, 1.05, 1.06)), (.7, (1, .02, 1)), (.75, gone)], 'swirl.scale': [(0, whole), (.3, (1.4, 1.4, 1.4)), (.6, gone)],
        'root.pos': [(0, none), (.12, (0, 0, -1.4)), (.5, (0, 0, -1.4)), (2.5, none)]}, full=True)
    # its own medicine
    shudder = [(.5 + k * .1, (14 + (5 if k % 2 else -5), 0, 7 if k % 2 else -7)) for k in range(18)]
    play('draught.boil', 60, {
        'torso': [(0, (6, 0, 0)), (.15, (-16, 0, 0)), (.4, (16, 0, 0)), *shudder, (2.5, (18, 0, 0)), (3, (6, 0, 0))], 'torso.scale': [(0, whole), (.3, (1.06, 1.04, 1.06)), (1.2, (.97, 1, .97)), (2.2, (1.04, 1.02, 1.04)), (3, whole)],
        'beak': [(0, none), (.2, (-40, 0, 0)), (.5, (20, 0, 0)), *[(t + .06, (10 - x * .5, 0, -z * 1.3)) for t, (x, _, z) in shudder], (2.6, (22, 0, 0)), (3, none)],
        'arm_r': [(0, (-16, 0, 7)), (.2, (-60, 0, 80)), (.6, (-20, 0, 50)), *[(t + .05, (-20, 0, 46 + z)) for t, (_, _, z) in shudder], (3, (-16, 0, 7))], 'arm_l': [(0, (-16, 0, -7)), (.2, (-60, 0, -80)), (.6, (-20, 0, -50)), *[(t + .05, (-20, 0, -46 + z)) for t, (_, _, z) in shudder], (3, (-16, 0, -7))],
        'root.pos': [(0, none), (.15, (0, 2, 0)), (.35, (0, -.4, 0)), (3, none)]}, cycles=6)
    play('attack.ladle', 18, {
        'torso': [(0, (6, 0, 0)), (.26, (-8, -26, 0)), (.4, (16, 20, 0)), (.52, (22, 30, 0)), (.64, (20, 26, 0)), (.9, (6, 0, 0))], 'arm_l': [(0, (-16, 0, -7)), (.26, (-150, 0, -22)), (.4, (-102, 14, 0)), (.52, (-52, 20, 0)), (.64, (-44, 20, 0)), (.9, (-16, 0, -7))],
        'fore_l': [(0, (-34, 0, 0)), (.26, (-54, 0, 0)), (.4, (-6, 0, 0)), (.55, (-4, 0, 0)), (.9, (-34, 0, 0))], 'root.pos': [(0, none), (.26, (0, 0, 1.4)), (.4, (0, 0, -6)), (.56, (0, 0, -6)), (.9, none)],
        'leg_r': [(0, (-7, 0, 5)), (.26, (4, 0, 5)), (.4, (-30, 0, 5)), (.6, (-28, 0, 5)), (.9, (-7, 0, 5))], 'leg_b': [(0, (9, 0, 0)), (.4, (26, 0, 0)), (.6, (24, 0, 0)), (.9, (9, 0, 0))], 'beak': [(0, none), (.3, (-12, 0, 0)), (.46, (14, 0, 0)), (.9, none)]})


# ---------------------------------------------------------------------------------------------------- a puddle
FOAM = ramp('#b9cba0', '#cfdcb8', '#e2ebd0', '#f1f5e6', n=5)


def bog_draught(what=AMBER):
    """In the air a flask, on the ground nine pieces of a puddle: each of them lies on the block under it, so that nothing hangs over an edge."""
    r = Rig('bog_draught', 256, seed=1277, visible=(4, 2))
    root = r.bone('root')
    flask(root.bone('flask', (0, 2, 0)), (0, 0, 0), what)
    pool = root.bone('pool')

    def lie(cx, cz):
        def paint(f):
            for y in range(16):
                for x in range(16):
                    wx, wz = cx * 16 + x - 7.5, cz * 16 + (15 - y) - 7.5                    # the top of a box has its back edge first
                    turn = math.atan2(wz, wx)
                    rim = 21 + 1.6 * math.sin(turn * 3 + 1) + 1.1 * math.sin(turn * 7)
                    far = math.hypot(wx, wz)
                    if far > rim:
                        continue
                    v = 2.4 + math.sin(wx * .32 + math.sin(wz * .21) * 1.7) * 1.1 + f.rng.normal(0, .45) + (.9 if rim - far < 1.4 else 0)
                    f.top[y, x] = (*what[int(np.clip(round(v), 0, 5))][:3], 214 if rim - far < 1.4 else 178)
        return paint
    for k in range(9):
        cx, cz = k % 3 - 1, k // 3 - 1
        cell = pool.bone(f'cell_{k}', (cx * 16, 0, cz * 16))
        cell.cube((cx * 16 - 8, 0, cz * 16 - 8), (16, 1, 16), lie(cx, cz), inflate=-.02)
        rng = np.random.default_rng(40 + k)
        for j in range(2):
            x, z = cx * 9 + float(rng.uniform(-4, 4)), cz * 9 + float(rng.uniform(-4, 4))
            cell.bone(f'bead_{k}{j}', (x, .6, z)).cube((x - 1, .2, z - 1), (2, 2, 2), lambda f: f.material(what[2:], grain=.5).alpha(190), share='bead')
            x, z = cx * 10 + float(rng.uniform(-5, 5)), cz * 10 + float(rng.uniform(-5, 5))
            size = (4, 3, 5)[(k * 2 + j) % 3]
            cell.bone(f'foam_{k}{j}', (x, .4, z)).cube((x - size / 2, .28 + k * .013 + j * .13, z - size / 2), (size, size - 1, size), lambda f: f.material(FOAM, grain=.6, fall=.8).alpha(232), share=f'foam{size}')
    beads, foams = [f'bead_{k}{j}' for k in range(9) for j in range(2)], [f'foam_{k}{j}' for k in range(9) for j in range(2)]
    a = r.anim('puddle.fly', .7, True)
    a.rot('flask', (0, none), (.7, (-360, 0, 0))).scale('pool', (0, gone), (.7, gone))
    a = r.anim('puddle.land', .5, 'hold_on_last_frame')
    a.scale('flask', (0, gone), (.5, gone)).scale('pool', (0, (.2, 1, .2)), (.16, (.86, 1, .86)), (.28, (1.05, 1, 1.05)), (.5, whole))
    for one in beads + foams:
        a.scale(one, (0, gone), (.5, gone))

    def live(name, end, quick, froth):
        a = r.anim(name, end, True if not froth else 'hold_on_last_frame')
        a.scale('flask', (0, gone), (end, gone))
        for i, one in enumerate(beads):                                                      # it comes up, stands, and is not there any more
            off = (i * .37) % 1
            keys = [(0, gone)]
            for j in range(quick):
                t = (j + off * .55) * end / quick
                keys += [(t + .01, gone), (t + end / quick * .22, (.9, .9, .9)), (t + end / quick * .36, (1.1, .8, 1.1)), (t + end / quick * .4, gone)]
            a.scale(one, *[k for k in keys if k[0] <= end], (end + .0001, gone)) if keys[-1][0] < end else a.scale(one, *keys)
        for i, one in enumerate(foams):
            if not froth:
                a.scale(one, (0, gone), (end, gone))
                continue
            start = .05 + ((i * .29) % 1) * end * .45
            a.scale(one, (0, gone), (start, gone), (start + .2, (.6, .5, .6)), (end * .8, (1.15, 1.3, 1.15)), (end, (1.3, 1.6, 1.3)))
        return a
    live('misc.idle', 3, 2, False)
    live('puddle.react', 1.3, 3, True)
    a = r.anim('puddle.dry', 1, 'hold_on_last_frame')
    a.scale('flask', (0, gone), (1, gone)).scale('pool', (0, whole), (1, (.1, 1, .1)))
    for one in beads + foams:
        a.scale(one, (0, gone), (1, gone))
    return r


# ---------------------------------------------------------------------------------------------------- things
def honey_drops():
    """A flat tin with the lid off. Half of them are still there."""
    rng, img = np.random.default_rng(8), np.zeros((16, 16, 4), np.uint8)
    for y in range(4, 13):
        for x in range(2, 14):
            if (x in (2, 13)) and y in (4, 12):
                continue
            rim = y in (4, 12) or x in (2, 13)
            img[y, x] = C(BRASS[int(np.clip(round((4.4 if y < 6 or x == 2 else 2.4) + rng.normal(0, .5)), 0, 5))]) if rim else C(mix('#5e4c33', '#74603f', float(rng.random())))
    for x, y, v in ((4, 6, 0), (7, 5, 1), (10, 7, 0), (4, 9, 1), (7, 9, 0)):
        for dx in range(3):
            for dy in range(2):
                img[y + dy, x + dx] = C(AMBER[int(np.clip(4 - dy * 1.4 - dx * .6 + v * .5 + rng.normal(0, .3), 0, 5))])
        img[y, x] = C(mix(AMBER[5], '#ffffff', .35))
    for x in range(3, 13):
        img[13, x] = C(BRASS[int(rng.integers(0, 2))])
    return Image.fromarray(img)


def distilled_icon():
    """An empty glass, and the last of it going up the spout."""
    img = np.zeros((18, 18, 4), np.uint8)
    rng = np.random.default_rng(4)
    for y in range(6, 16):
        for x in range(2, 13):
            far = math.hypot(x - 7, y - 11)
            if far < 4.8:
                img[y, x] = (*PANE[int(np.clip(round(2.5 + (11 - y) * .3 + (1 if far > 3.8 else 0) + rng.normal(0, .3)), 0, 5))][:3], 240 if far > 3.8 else 130)
    for x in range(4, 11):
        img[14, x] = C(WARM[2])
    for x, y in ((6, 6), (7, 6), (8, 6), (6, 5), (7, 5), (8, 5), (8, 4), (9, 4), (10, 4), (11, 4), (12, 5), (13, 5), (14, 6), (14, 7)):
        img[y, x] = C(BRASS[int(rng.integers(2, 5))])
    for x, y in ((15, 9), (14, 11), (15, 13)):
        img[y, x] = C(WARM[4])
        img[y + 1, x] = C(WARM[2])
    return Image.fromarray(img)


def make():
    base = tonic_toad().bake()
    for herb in HERBS:
        for step in range(1, STEPS + 1):
            other = tonic_toad(herb, step).bake()
            assert other.texture.shape == base.texture.shape
            png(Image.fromarray(other.texture), 'entity', f'tonic_toad_{herb}_{step}')
    bog_draught(AMBER).bake().export(ASSETS)
    png(Image.fromarray(bog_draught(TEAL).bake().texture), 'entity', 'bog_draught_teal')
    png(distilled_icon(), 'mob_effect', 'distilled')


CREATURES = {
    'tonic_toad': dict(
        name='Tonic Toad', rig=tonic_toad,
        voice={'ambient': ('Tonic Toad creaks', loan('entity.frog.ambient', .7, .6)), 'hurt': ('Tonic Toad hurts', loan('entity.frog.hurt', .8, .65)), 'death': ('Tonic Toad dies', loan('entity.frog.death', .8, .65))},
        sounds={'lick': ('A tongue is there and back', loan('entity.frog.tongue', 1, .8)), 'chew': ('Tonic Toad chews', loan('entity.frog.eat', .5, .8), loan('entity.generic.eat', .3, .7)), 'swallow': ('Tonic Toad swallows', loan('entity.generic.drink', .5, .6)),
                'consider': ('Tonic Toad considers', loan('entity.frog.ambient', .4, .45)), 'swell': ('Tonic Toad swells', loan('entity.puffer_fish.blow_up', .7, .6)), 'burp': ('Tonic Toad burps', loan('entity.player.burp', 1, .55), loan('entity.frog.long_jump', .6, .5)),
                'roof': ('A small skylight shuts', loan('block.copper_trapdoor.close', .5, 1.6)), 'hiccup': ('Tonic Toad hiccups', loan('entity.player.burp', .4, 1.5))},
        loot=[drop('minecraft:slime_ball', 0, 1), drop('hearth_sage', 0, 1)],
        egg=('#626b40', [('#4f5733', 7), ('#8d9465', 4)], ([
            '................', '................', '................', '......vvvv......', '.....vgGGgv.....', '....vgmGGmgv....', '....vgGmmGgv....', '....vmmmmmmv....', '................', '...yy......yy...',
            '...kk......kk...', '................', '...llllllllll...', '................', '................', '................'], dict(v=VERDIGRIS[5], g=PANE[3], G=PANE[4], m=MINT[4], y=BRASS[4], k='#241f18', l=HIDE[1])))),
    'bog_distiller': dict(
        name='Bog Distiller', rig=bog_distiller,
        voice={'ambient': ('Bog Distiller bubbles', loan('block.brewing_stand.brew', .7, .6), loan('block.bubble_column.upwards_ambient', .5, .7)), 'hurt': ('Bog Distiller clanks', loan('block.copper.hit', 1, .6), loan('block.glass.hit', .8, .7)),
               'death': ('Bog Distiller goes out', loan('block.copper.break', 1, .5), loan('block.fire.extinguish', .5, .7))},
        sounds={'tap': ('Bog Distiller draws a measure', loan('item.bottle.fill', .9, .7)), 'throw': ('A flask flies', loan('entity.splash_potion.throw', .9, .7)), 'splash': ('A flask breaks', loan('entity.splash_potion.break', .9, .8)),
                'fizz': ('Two drafts meet', loan('block.brewing_stand.brew', 1.2, 1.6), loan('block.fire.extinguish', .4, 1.6)), 'burst': ('Froth goes up', loan('block.bubble_column.upwards_inside', 1.2, .8), loan('entity.generic.splash', .8, .8)),
                'draw': ('Something is drawn off', loan('block.bubble_column.whirlpool_inside', 1, 1.3)), 'drink': ('Bog Distiller drinks', loan('entity.generic.drink', 1, .45)), 'crack': ('The glass cracks', loan('block.glass.hit', 1, 1.1)),
                'spill': ('The glass breaks, and it all comes back', loan('block.glass.break', 1, .8), loan('block.amethyst_block.chime', 1, .8)), 'boil': ('Bog Distiller boils over', loan('block.lava.extinguish', .8, .7), loan('block.brewing_stand.brew', 1.2, .5)),
                'step': ('Iron legs tread', loan('block.iron.step', .6, .8))},
        loot=[drop('minecraft:glass_bottle', 0, 2), drop('minecraft:copper_ingot', 0, 1), drop('honey_drops', 1, 1, chance=.08)],
        spawns=(110, 1, 1), fear=8, tags=['minecraft:undead', 'frostbound:frost_legion'],
        egg=('#985f43', [('#7c4c37', 6), ('#6a9a86', 5)], ([
            '................', '......cccc......', '.....cgGGgcc....', '....cgGGGGg.cc..', '....cgwwwwg..c..', '.aa.cwwwwwwc.tt.', '.aa..cwwwwc..tt.', '.aabbbbbbbbbbtt.', '...cccccccccc...', '...ccnnnnnncc...',
            '...ccnlnlnncc...', '...ccnnnnnncc...', '....cccccccc....', '...i...ii...i...', '..i....ii....i..', '................'], dict(c=COPPER[4], g=PANE[2], G=PANE[4], w=WARM[3], a=AMBER[3], t=TEAL[3], b=BRASS[3], n=IRON[2], l='#b9dccb', i=IRON[1])))),
}
ITEMS = {'honey_drops': dict(name='Honey Drops', picture=honey_drops, desc='Coughs, chills. Paid in honey, made of honey')}
WORDS = {'entity.frostbound.bog_draught': 'Draft', 'effect.frostbound.distilled': 'Distilled', 'message.frostbound.tonic_toad.full': 'It has had enough for today'}
SEEN = [dict(id='bless_you', title='Bless You', text='Stay with a Tonic Toad until it has made up its mind about an herb', icon='hearth_sage'),
        dict(id='own_medicine', title='Its Own Medicine', text='Let a Bog Distiller stand where its two drafts meet', icon='honey_drops')]
TESTS = {'wild_apothecary_tonic': 2600, 'wild_apothecary_tonic_no_way': 200, 'wild_apothecary_tonic_picked': 500, 'wild_apothecary_tonic_by_hand': 1200, 'wild_apothecary_draught': 1200, 'wild_apothecary_draught_between': 100, 'wild_apothecary_draught_ladle': 200, 'wild_apothecary_draught_aside': 700,
         'wild_apothecary_draught_one': 400, 'wild_apothecary_draught_glass': 700, 'wild_apothecary_draught_front': 800, 'wild_apothecary_draught_dies': 2000, 'wild_apothecary_draught_own': 1600, 'wild_apothecary_draught_edge': 200, 'wild_apothecary_tonic_given_back': 600, 'wild_apothecary_draught_no_ground': 300}
