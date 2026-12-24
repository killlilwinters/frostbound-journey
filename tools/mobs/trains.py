"""The festive locomotive. Run with python -I to write the model, the animations and the texture; `trains.py look <picture>` draws it instead."""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path[:0] = [HERE]
from riglib import C, Rig, ramp  # noqa: E402

IRON = ramp('#17181c', '#2b2d33', '#42454d', '#565a63', n=6)
DARK = ramp('#101114', '#1f2024', '#2f3137', n=5)
BRASS = ramp('#6d4a1c', '#a4752f', '#d0a04c', '#ecc777', n=6)
CAB = ramp('#4b2117', '#743527', '#944a36', '#ad6148', n=6)
COAL = ramp('#0c0c0e', '#1c1c20', '#33343b', n=5)
GREEN = ramp('#1d3a22', '#2d5633', '#457a48', n=5)
AMBER = '#ffd68a'


def wheel_face(f, faces):
    """A disc drawn on a square face, with its corners left out."""
    for name in faces:
        a = getattr(f, name)
        h, w = a.shape[:2]
        for y in range(h):
            for x in range(w):
                dx, dy = x - (w - 1) / 2, y - (h - 1) / 2
                d = (dx * dx + dy * dy) ** .5
                r = w / 2
                if d > r + .05:
                    a[y, x] = 0
                elif d > r - 1.15:
                    a[y, x] = C(IRON[4 if dy < 0 else 3])
                elif d < 1.2:
                    a[y, x] = C(BRASS[4])
                elif abs(dx) < .8 or abs(dy) < .8:
                    a[y, x] = C(CAB[3])
                else:
                    a[y, x] = C(DARK[0])


def locomotive():
    r = Rig('festive_locomotive', 128, seed=271, visible=(4, 3))
    root = r.bone('root')
    iron = lambda f: f.material(IRON[1:5], grain=.45, fall=.5)  # noqa: E731

    # ---- frame
    root.cube((-6, 4, -16), (12, 3, 33), lambda f: f.material(DARK, grain=.4, fall=.3))
    root.cube((-7, 4.6, -17), (14, 2, 2), lambda f: f.material(CAB, grain=.4))                          # the buffer beam
    root.cube((-7, 4.6, 16), (14, 2, 2), lambda f: f.material(CAB, grain=.4))
    root.cube((-1, 4, 18), (2, 2, 2), lambda f: f.plate(BRASS))                                       # the coupling

    def bars(f):
        f.material(IRON[2:6], grain=.3, fall=.5)
        for name in ('front', 'left', 'right', 'top'):
            a = getattr(f, name)
            for x in range(1, a.shape[1], 2):
                a[:, x] = C(DARK[0])
    root.cube((-7, 1, -19), (14, 4, 2), bars)                                                         # the cowcatcher, in three steps
    root.cube((-5, 1, -21), (10, 3, 2), bars)
    root.cube((-3, 1, -23), (6, 2, 2), bars)
    for sx in (-1, 1):
        m = sx > 0
        root.cube((sx * 7.7 - 1.5, 3, -15), (3, 4, 6), lambda f: (f.plate(IRON), f.rows(1, 2, BRASS[2:5])), mirror=m, share='cylinder')
        root.cube((sx * 8 - 1, 7, -8), (2, 1, 12), lambda f: f.material(IRON[2:6], grain=.4), mirror=m, share='step')

    # ---- boiler: two boxes that make eight sides
    root.cube((-5, 7, -16), (10, 11, 19), iron)
    root.cube((-6, 8, -15.95), (12, 9, 19), iron)
    for z in (-15, -7, 1):
        root.cube((-5, 7, z), (10, 11, 1), lambda f: f.material(BRASS[1:5], grain=.4), inflate=.2, share='hoop1')
        root.cube((-6, 8, z + .05), (12, 9, 1), lambda f: f.material(BRASS[1:5], grain=.4), inflate=.2, share='hoop2')

    def door(f):
        f.material(IRON[1:4], grain=.3, fall=.4)
        f.stamp('front', 0, 0, ['.iiiiiiii.', 'iddddddddi', 'id......di', 'id......di', 'id......di', 'id......di', 'id......di', 'iddddddddi', '.iiiiiiii.'], {'i': IRON[4], 'd': DARK[1]})
    root.cube((-5, 8, -17), (10, 9, 1), door)
    root.cube((-2, 11, -19), (4, 4, 2), lambda f: (f.plate(BRASS), f.stamp('front', 1, 1, ['yy', 'yy'], {'y': AMBER}, glow='y')))        # the lamp

    def wreath(f):
        f.stamp('front', 0, 0, ['..ggGg..', '.gGgggG.', 'gg....gg', 'Gg....gG', 'gg....gg', 'gG....Gg', '.gGrrgg.', '..rRRr..'],
                {'g': GREEN[2], 'G': GREEN[3], 'r': '#8a2622', 'R': '#a9352c'})
        f.stamp('back', 0, 0, ['..ggGg..', '.gGgggG.', 'gg....gg', 'Gg....gG', 'gg....gg', 'gG....Gg', '.gGgggg.', '..gGgg..'], {'g': GREEN[1], 'G': GREEN[2]})
    root.cube((-4, 9, -18.2), (8, 8, 1), wreath)

    # ---- on top
    root.cube((-2, 18, -13), (4, 6, 4), lambda f: f.material(IRON[1:5], grain=.4))
    root.cube((-3, 23, -14), (6, 3, 6), lambda f: (f.plate(IRON), f.stamp('top', 1, 1, ['dddd'] * 4, {'d': '#08080a'}), f.rows(0, 1, BRASS[2:5])))
    root.cube((-2, 18, -5), (4, 2, 4), lambda f: f.plate(BRASS))
    root.cube((-1, 20, -4), (2, 1, 2), lambda f: f.plate(BRASS))
    root.cube((-3, 18, -2), (1, 4, 1), lambda f: f.material(IRON[2:6]), share='stand')
    root.cube((2, 18, -2), (1, 4, 1), lambda f: f.material(IRON[2:6]), share='stand')
    root.cube((-2, 21, -2), (4, 1, 1), lambda f: f.material(IRON[2:6]))
    bell = r.bone('bell', 'root', (0, 21.5, -1.5))
    bell.cube((-1, 18.4, -2.5), (2, 3, 2), lambda f: f.material(BRASS[2:], grain=.4))

    # ---- cab
    def wall(window=None, n=1):
        def paint(f):
            f.material(CAB, grain=.4, fall=.5)
            for name in ('front', 'back', 'left', 'right'):
                a = getattr(f, name)
                if a.shape[1] > 3:
                    a[0, :] = C(CAB[1])
                    a[-1, :] = C(CAB[0])
                    a[:, 0] = C(CAB[1])
                    a[:, -1] = C(CAB[1])
            for name, x in window or ():
                f.stamp(name, x, 2, ['bbbb', 'byyb', 'byyb', 'byYb', 'bbbb'], {'b': BRASS[2], 'y': '#f3b95f', 'Y': AMBER}, glow='yY')
        return paint
    cab = r.bone('cab', 'root', (0, 7, 3))
    cab.cube((-7, 7, 3), (14, 12, 1), wall([('front', 1), ('front', 9), ('back', 1), ('back', 9)]))
    for sx in (-1, 1):
        x = -7 if sx < 0 else 6
        cab.cube((x, 7, 4), (1, 12, 7), wall([('left', 2), ('right', 1)]), mirror=sx > 0, share='side')
        cab.cube((x, 7, 11), (1, 5, 5), wall(), mirror=sx > 0, share='low')
        cab.cube((x, 12, 15), (1, 7, 1), lambda f: f.material(CAB, grain=.3), mirror=sx > 0, share='post')
    cab.cube((-6, 7, 4), (12, 1, 12), lambda f: f.material(CAB[:4], grain=.4))
    cab.cube((-3, 8, 4), (6, 5, 1), lambda f: (f.plate(IRON), f.stamp('back', 2, 2, ['oo', 'Oo'], {'o': '#ef8a35', 'O': '#ffc062'}, glow='oO')))   # the fire door
    cab.cube((-8, 19, 1), (16, 1, 17), lambda f: (f.material(DARK, grain=.4, top=1.0), f.rows(0, 1, IRON[2:4])))
    cab.cube((-6, 20, 2), (12, 1, 15), lambda f: f.material(DARK, grain=.4, top=1.0))
    cab.cube((-6, 8, 12), (12, 3, 4), lambda f: (f.material(COAL, grain=1.2, fall=0, top=.6), f.speckle('#494c57', .08, faces=('top',))))

    # ---- wheels, and the rod that turns them
    for k, z in enumerate((-10, -1, 8)):
        for side, sx in (('r', -1), ('l', 1)):
            w = r.bone(f'wheel_{side}{k}', 'root', (0, 4, z))
            w.cube((sx * 6.35 - .5, 0, z - 4), (1, 8, 8), lambda f: wheel_face(f, ('left', 'right')), mirror=sx > 0, share='wheel')
    for side, sx in (('r', -1), ('l', 1)):
        rod = r.bone(f'rod_{side}', 'root', (0, 4, 0))
        rod.cube((sx * 7.45 - .5, 5.5, -11), (1, 1, 20), lambda f: f.material(BRASS[1:5], grain=.4), mirror=sx > 0, share='rod')

    import math
    a = r.anim('move.roll', 1.0, True)
    for b in list(r.by_name):
        if b.startswith('wheel'):
            a.rot(b, (0, (0, 0, 0)), (1, (360, 0, 0)))
        if b.startswith('rod'):
            a.pos(b, *[(k / 8, (0, 1.5 * math.cos(k * math.pi / 4) - 1.5, -1.5 * math.sin(k * math.pi / 4))) for k in range(9)])
    a = r.anim('misc.idle', 2.4, True)
    a.wave('bell', (4, 0, 0))
    a = r.anim('misc.bell', 1.6)
    a.rot('bell', (0, (0, 0, 0)), (.15, (38, 0, 0)), (.4, (-34, 0, 0)), (.65, (28, 0, 0)), (.9, (-20, 0, 0)), (1.2, (10, 0, 0)), (1.6, (0, 0, 0)))
    return r


if __name__ == '__main__':
    rig = locomotive().bake()
    for pair, area in rig.zfights().items():
        print('flicker', pair, area)
    if sys.argv[1:2] == ['look']:
        from PIL import Image
        views = [rig.render(yaw=y, pitch=p, scale=9, size=(520, 420)) for y, p in ((35, 18), (90, 6), (200, 24), (0, 5))]
        sheet = Image.new('RGB', (1040, 840))
        for k, v in enumerate(views):
            sheet.paste(v, (k % 2 * 520, k // 2 * 420))
        sheet.save(sys.argv[2])
    else:
        rig.export(os.path.abspath(os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'assets', 'frostbound')).replace('\\', '/'))
        from PIL import Image
        cold = rig.texture.copy()                                     # the same engine when the fire is out: dark panes, a dark lamp
        lit = rig.glow[..., 3] > 0
        cold[lit, :3] = (cold[lit, :3] * (0.27, 0.24, 0.26) + (10, 12, 17)).astype(cold.dtype)
        Image.fromarray(cold).save(os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'assets', 'frostbound', 'textures', 'entity', rig.name + '_cold.png'))
        print('locomotive written,', rig.tw, 'x', rig.th)
