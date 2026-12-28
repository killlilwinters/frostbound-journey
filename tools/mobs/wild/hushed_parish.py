"""hushed_parish: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py."""
from wildkit import *

LAND = 'hushed_parish'
NO, WHOLE, HOLD = (0, 0, 0), (1, 1, 1), 'hold_on_last_frame'
RIME = ramp('#8b999e', '#acb9bb', '#c9d3d2', '#e0e6e4', n=5)
VOID = ramp('#0c0d10', '#15171b', '#1f2226', n=3)

# ------------------------------------------------------------------------------------------------------ sexton crow
JET = ramp('#22242a', '#2d3038', '#393d47', '#474c57', n=6)
SHAWL = ramp('#6f7272', '#858886', '#9a9c98', '#adafa9', n=6)
HORN = ramp('#26262a', '#34353a', '#45464b', n=4)
CRAPE = ramp('#2b2028', '#3a2c37', '#4a3a46', n=3)


def feathers(pal, row=2):
    """They lie in rows, one over the other, and each row is a little darker at its edge."""
    def paint(f):
        f.material(pal[1:], grain=.7, fall=1.0, streak=.2)
        for side in (f.left, f.right, f.top, f.back):
            for y in range(side.shape[0]):
                for x in range(side.shape[1]):
                    if y % row == row - 1 and (x + y // row) % 3 != 2:
                        side[y, x] = mix(side[y, x], pal[0], .45)
    return paint


def sexton_crow():
    """A hooded crow: black head, gray shawl, as if it had dressed for it. It has tied a piece of crape round its neck. The sexton had one like that."""
    r = Rig('sexton_crow', 64, seed=1403)
    root = r.bone('root')
    body = root.bone('body', (0, 5, 1))
    trunk = body.bone('trunk', (0, 6, 1), (-16, 0, 0))
    trunk.cube((-2.5, 3.6, -3.6), (5, 5, 8), feathers(SHAWL))
    trunk.cube((-2, 3.2, -4.2), (4, 4, 2), feathers(SHAWL[1:]))
    tail = trunk.bone('tail', (0, 7, 4), (4, 0, 0))
    tail.cube((-2, 6, 3.4), (4, 1, 6), feathers(JET, 3))
    tail.cube((-1.5, 5.4, 3.2), (3, 1, 4), feathers(JET, 3))
    for side, sx in (('r', -1), ('l', 1)):
        wing = trunk.bone(f'wing_{side}', (sx * 2.5, 8.4, -2.6))
        wing.cube((sx * 3 - .5, 3.8, -3), (1, 5, 7), feathers(JET), mirror=sx > 0, share='wing')
        wing.bone(f'pinion_{side}', (sx * 3, 8, 4)).cube((sx * 2.8 - .5, 5.4, 3.6), (1, 3, 4), feathers(JET), mirror=sx > 0, share='pinion')
        leg = root.bone(f'leg_{side}', (sx * 1.4, 4.4, 1.4))
        leg.cube((sx * 1.4 - 1, 2.6, .4), (2, 2, 2), feathers(SHAWL), share='breeches', inflate=-.05)
        leg.cube((sx * 1.4 - .5, .2, .9), (1, 3, 1), lambda f: f.material(HORN, grain=.5), share='shank', inflate=-.05)
        leg.cube((sx * 1.4 - 1.5, 0, -1.4), (3, 1, 4), toes, share='toes', inflate=-.12)
    neck = trunk.bone('neck', (0, 7.4, -2.8), (10, 0, 0))
    neck.cube((-1.5, 6.4, -4.8), (3, 5, 3), feathers(JET))
    crape = neck.bone('crape', (0, 8, -3.4))
    crape.cube((-2, 7.2, -5.2), (4, 1, 4), lambda f: f.material(CRAPE, grain=.6), inflate=.12)
    for k, (x, long) in enumerate(((-1.3, 4), (.5, 3))):
        end = crape.bone(f'ribbon_{k}', (x, 7.8, -5.4), (6, 0, -7 + 16 * k))
        end.cube((x - .5, 7.8 - long, -5.95), (1, long, 1), lambda f: f.material(CRAPE, grain=.7), share=f'ribbon_{long}', inflate=-.2)
    head = neck.bone('head', (0, 10.6, -3.4), (6, 0, 0))

    def face(f):
        feathers(JET)(f)
        for side, x in ((f.right, 2), (f.left, 1)):                                       # they are gray and rather wise
            side[1, x] = C('#0f1013')
            side[1, x + (1 if side is f.right else -1)] = mix(JET[4], '#8e8f8d', .5)
    head.cube((-2, 9.6, -6.6), (4, 4, 4), face)
    head.cube((-1.5, 13.1, -5.8), (3, 1, 3), feathers(JET))
    head.cube((-1, 11, -10.4), (2, 2, 4), lambda f: (f.material(HORN[1:], grain=.5), f.front.__setitem__((1, slice(None)), C(HORN[0]))))
    jaw = head.bone('jaw', (0, 11, -6.6))
    jaw.cube((-.5, 10.3, -9.8), (1, 1, 3), lambda f: f.material(HORN[:3], grain=.4))
    head.bone('hand_item_r', (0, 10.6, -10.2), (0, 90, 0))                                # here it carries what it has found
    head.bone('hand_item_l', (0, 10.6, -10.2), (0, 90, 0))                                # stays empty, but whoever draws held things asks for it
    snow = head.bone('snow', (0, 14, -4.6))
    snow.cube((-2.5, 13.7, -7), (5, 2, 5), lambda f: f.material(RIME[2:], grain=.6, fall=.8))
    snow.cube((-1.5, 15.4, -6), (3, 1, 3), lambda f: f.material(RIME[2:], grain=.6))
    moves_of_the_crow(r)
    return r


def toes(f):
    for y, line in enumerate(('.t.', '.t.', 'ttt', 't.t')):                               # row 0 is behind
        for x, ch in enumerate(line):
            if ch == 't':
                f.top[y, x] = f.bottom[y, x] = C(f.pick(HORN[1:]))
    f.top[3, 1] = f.bottom[3, 1] = C(HORN[0])                                             # dark between the toes, not a hole
    f.front[:] = [[C(HORN[1]), C(HORN[0]), C(HORN[1])]]
    f.back[:] = [[(0, 0, 0, 0), C(HORN[1]), (0, 0, 0, 0)]]


def moves_of_the_crow(r):
    def act(name, long, loop=HOLD, snow=()):
        a = r.anim(name, long, loop)
        a.scale('snow', *(snow or ((0, NO), (long, NO))))
        return a
    a = act('misc.idle', 4.0, True)
    a.wave('trunk', (1.4, 0, 0)).wave('tail', (3, 0, 0), phase=.2).wave('ribbon_0', (5, 0, 2), phase=.1).wave('ribbon_1', (5, 0, -2), phase=.25)
    a.rot('head', (0, NO), (1.2, NO), (1.35, (0, 26, 8)), (2.1, (0, 26, 8)), (2.25, (0, -18, -6)), (3.0, (0, -18, -6)), (3.15, NO), (4, NO))

    # one eye first. Then the beak, once, twice, and the third time there is something
    a = act('misc.dig', 3.2)
    a.rot('neck', (0, NO), (.2, (30, 0, 0)), (.8, (30, 0, 0)), (.95, (-16, 0, 0)), (1.08, (74, 0, 0)), (1.2, (26, 0, 0)), (1.34, (76, 0, 0)), (1.46, (20, 0, 0)), (1.62, (80, 0, 0)), (1.9, (80, 0, 0)), (2.0, (66, 0, 0)), (2.12, (83, 0, 0)),
          (2.48, (-22, 0, 0)), (2.7, (-6, 0, 0)), (3.2, NO))
    a.rot('trunk', (0, NO), (.2, (10, 0, 0)), (.95, (-4, 0, 0)), (1.08, (30, 0, 0)), (1.2, (18, 0, 0)), (1.34, (32, 0, 0)), (1.46, (16, 0, 0)), (1.62, (36, 0, 0)), (2.12, (38, 0, 0)), (2.5, (-16, 0, 0)), (2.8, NO), (3.2, NO))
    a.rot('head', (0, NO), (.2, (0, 40, 24)), (.5, (0, 40, 24)), (.62, (0, -36, -20)), (.82, (0, -36, -20)), (.95, NO), (2.5, NO), (2.66, (-6, 0, 14)), (2.86, (-6, 0, 14)), (3.02, (-4, 0, -8)), (3.2, NO))
    a.rot('tail', (0, NO), (.95, NO), (1.08, (-24, 0, 0)), (1.62, (-28, 0, 0)), (2.12, (-34, 0, 0)), (2.54, (20, 0, 0)), (2.85, NO), (3.2, NO))
    for side, sx in (('r', 1), ('l', -1)):
        a.rot(f'wing_{side}', (0, NO), (1.9, NO), (2.02, (0, 0, sx * 24)), (2.14, (0, 0, sx * 8)), (2.4, (0, 0, sx * 52)), (2.54, (0, 0, sx * 20)), (2.66, (0, 0, sx * 34)), (2.9, NO), (3.2, NO))

    # down with it, gently. It is not a thing one drops
    a = act('misc.lay', 2.0)
    a.rot('trunk', (0, NO), (.7, (26, 0, 0)), (1.2, (28, 0, 0)), (1.8, NO), (2, NO)).rot('neck', (0, NO), (.7, (60, 0, 0)), (.95, (66, 0, 0)), (1.2, (66, 0, 0)), (1.8, NO), (2, NO))
    a.rot('jaw', (0, NO), (.95, NO), (1.08, (24, 0, 0)), (1.3, (24, 0, 0)), (1.5, NO), (2, NO)).rot('tail', (0, NO), (.7, (-20, 0, 0)), (1.2, (-20, 0, 0)), (1.8, NO), (2, NO))

    # it does not lie straight. From the left, from the right; a push with the beak, half an inch. Now
    a = act('misc.tidy', 3.0)
    a.rot('head', (0, NO), (.15, (6, 0, 26)), (.6, (6, 0, 26)), (.78, (6, 0, -26)), (1.2, (6, 0, -26)), (1.4, NO), (2.1, NO), (2.3, (4, 0, 20)), (2.7, (4, 0, 20)), (3, NO))
    a.rot('neck', (0, NO), (.15, (16, 0, 0)), (1.2, (16, 0, 0)), (1.5, (62, 18, 0)), (1.62, (65, -8, 0)), (1.76, (65, -8, 0)), (2.1, (10, 0, 0)), (2.7, (10, 0, 0)), (3, NO))
    a.rot('trunk', (0, NO), (1.2, (4, 0, 0)), (1.5, (28, 0, 0)), (1.76, (28, 0, 0)), (2.1, NO), (3, NO)).rot('tail', (0, NO), (1.3, NO), (1.5, (-20, 0, 0)), (1.76, (-20, 0, 0)), (2.1, NO), (3, NO))

    LOW, HANG = (34, 52, -26), -86                                                        # trunk, neck and head at the bottom of it: the beak is just over what lies there. HANG: the ribbons hang straight down
    # and a bow. In the middle of it the snow comes down from the stone. It has decided not to notice
    a = act('misc.bow', 4.4, snow=((0, NO), (2.12, NO), (2.18, (.5, .2, .5)), (2.34, (1.06, .8, 1.06)), (2.46, WHOLE), (4.4, WHOLE)))
    low = [(2.16, 0), (2.28, 8), (2.46, -2), (2.6, 0), (3.1, 1.6), (3.6, -.6), (4.0, 1)]
    a.rot('trunk', (0, NO), (.5, (-10, 0, 0)), (1.3, (LOW[0], 0, 0)), *[(t, (LOW[0] + d * .4, 0, 0)) for t, d in low], (4.4, (LOW[0], 0, 0))).rot('neck', (0, NO), (.5, (-12, 0, 0)), (1.4, (LOW[1], 0, 0)), *[(t, (LOW[1] + d, 0, 0)) for t, d in low], (4.4, (LOW[1], 0, 0)))
    a.rot('head', (0, NO), (1.5, (LOW[2], 0, 0)), (4.4, (LOW[2], 0, 0))).rot('tail', (0, NO), (.5, (8, 0, 0)), (1.4, (-14, 0, 0)), (2.7, (-14, 0, 0)), (2.85, (-14, 14, 0)), (3.0, (-14, -14, 0)), (3.15, (-14, 0, 0)), (4.4, (-14, 0, 0)))
    for side, sx in (('r', 1), ('l', -1)):
        a.rot(f'wing_{side}', (0, NO), (.5, (0, 0, sx * 10)), (1.2, (0, sx * 12, sx * 30)), (3.9, (0, sx * 12, sx * 28)), (4.4, (0, sx * 12, sx * 28)))
    a.rot('ribbon_0', (0, NO), (.5, (14, 0, 0)), (1.35, (HANG + 26, 0, 0)), (1.6, (HANG - 10, 0, 0)), (1.9, (HANG, 0, 0)), (4.4, (HANG, 0, 0))).rot('ribbon_1', (0, NO), (.5, (10, 0, 0)), (1.4, (HANG + 30, 0, 0)), (1.7, (HANG - 12, 0, 0)), (2.0, (HANG, 0, 0)), (4.4, (HANG, 0, 0)))

    # up again, with all of it on its head. Then, quickly
    a = act('misc.shake', 2.6, snow=((0, WHOLE), (1.72, WHOLE), (1.88, (.8, .6, .8)), (2.06, NO), (2.6, NO)))
    a.pos('snow', (0, NO), (1.68, NO), (1.8, (1, .4, 0)), (1.9, (-1.4, .5, 0)), (2.06, (1.6, .2, 0)), (2.6, NO)).rot('snow', (0, NO), (1.68, NO), (1.8, (0, 0, -8)), (1.9, (0, 0, 14)), (2.06, (0, 0, -18)), (2.6, NO))
    a.rot('trunk', (0, (LOW[0], 0, 0)), (.8, NO), (1.6, NO), *[(1.7 + .08 * k, (0, 12 if k % 2 else -12, 0)) for k in range(6)], (2.3, NO), (2.6, NO)).rot('neck', (0, (LOW[1], 0, 0)), (.85, (-6, 0, 0)), (1.6, (-6, 0, 0)), (2.6, NO))
    a.rot('head', (0, (LOW[2], 0, 0)), (.75, NO), (.9, NO), (1.02, (0, 58, 0)), (1.2, (0, 58, 0)), (1.36, (0, -52, 0)), (1.5, (0, -52, 0)), (1.64, NO), *[(1.7 + .08 * k, (0, -30 if k % 2 else 30, 14 if k % 2 else -14)) for k in range(6)], (2.3, NO), (2.6, NO))
    a.rot('tail', (0, (-14, 0, 0)), (.7, NO), (1.6, NO), *[(1.7 + .08 * k, (0, -20 if k % 2 else 20, 0)) for k in range(6)], (2.3, NO), (2.6, NO))
    for side, sx in (('r', 1), ('l', -1)):
        a.rot(f'wing_{side}', (0, (0, sx * 12, sx * 28)), (.7, NO), (1.6, NO), (1.75, (0, 0, sx * 30)), (2.1, (0, 0, sx * 22)), (2.35, NO), (2.6, NO))
        a.rot(f'ribbon_{0 if sx > 0 else 1}', (0, (HANG, 0, 0)), (.8, (14, 0, 0)), (1.1, NO), (1.6, NO), (1.8, (-40, 0, 20)), (2.0, (-30, 0, -20)), (2.4, NO), (2.6, NO))
    # from one who has bowed to another
    a = act('misc.nod', 1.4)
    a.rot('neck', (0, NO), (.3, (-8, 0, 0)), (.6, (40, 0, 0)), (.95, (40, 0, 0)), (1.25, NO), (1.4, NO)).rot('trunk', (0, NO), (.3, (-4, 0, 0)), (.6, (14, 0, 0)), (.95, (14, 0, 0)), (1.25, NO), (1.4, NO))

    # there is no stone here. Then it is kept for later: in with it, snow over it, a foot on it. Has anybody seen where?
    a = act('misc.bury', 5.0)
    pat = [(2.5, -46), (2.66, 4), (2.82, -46), (2.98, 4)]
    a.rot('neck', (0, NO), (.4, (76, 0, 0)), (.9, (80, 0, 0)), (1.2, (30, 0, 0)), (1.36, (66, 26, 0)), (1.52, (64, -20, 0)), (1.7, (66, 26, 0)), (1.86, (64, -20, 0)), (2.2, (22, 0, 0)), (3.1, (22, 0, 0)), (3.3, (-14, 0, 0)), (4.6, (-14, 0, 0)), (5, NO))
    a.rot('trunk', (0, NO), (.4, (34, 0, 0)), (.9, (36, 0, 0)), (1.2, (22, 0, 0)), (1.86, (26, 0, 0)), (2.2, (-4, 0, 0)), (3.1, (-4, 0, 0)), (3.3, NO), (5, NO)).rot('jaw', (0, NO), (.7, NO), (.8, (24, 0, 0)), (1.1, NO), (5, NO))
    a.rot('leg_r', (0, NO), (2.3, NO), *[(t, (x, 0, 0)) for t, x in pat], (3.1, NO), (5, NO)).pos('leg_r', (0, NO), (2.3, NO), *[(t, (0, 1.4 if x < 0 else 0, 0)) for t, x in pat], (3.1, NO), (5, NO))
    a.rot('head', (0, NO), (3.3, NO), (3.42, (0, 62, 0)), (3.85, (0, 62, 0)), (3.97, (0, -62, 0)), (4.4, (0, -62, 0)), (4.6, NO), (5, NO))
    a.rot('tail', (0, NO), (.4, (-24, 0, 0)), (1.86, (-20, 0, 0)), (2.2, NO), (5, NO))


# -------------------------------------------------------------------------------------------------- the pallbearers
ROBES = [ramp('#2f2f35', '#3e3e45', '#4f4f56', '#606066', n=7), ramp('#333131', '#434040', '#545150', '#656260', n=7), ramp('#2d3233', '#3c4243', '#4c5353', '#5d6463', n=7), ramp('#322f36', '#423e47', '#524e58', '#635f69', n=7)]
ICE = ramp('#5f7f8a', '#7c9ca5', '#9db9bf', '#c0d4d6', '#dde8e7', n=7)
SILVER = ramp('#5f6260', '#83867f', '#a5a79d', n=4)
SLOTS = [(-9, -13), (9, -13), (-9, 13), (9, 13)]                                          # front right, front left, back right, back left; SLOTS in Pallbearers.java


def cloth(pal, hem=False, snowy=.5):
    """Cloth that has been wet and then frozen: deep folds from top to bottom, rime on whatever is on top and along the hem."""
    def paint(f):
        f.material(pal[1:6], grain=.55, fall=1.1, streak=1.1)
        lie = riglib._smooth(f.rng, f.d, f.w, 3)
        for y in range(f.d):
            for x in range(f.w):
                f.top[y, x] = mix(f.top[y, x], f.pick(RIME[1:4]), float(np.clip(snowy + lie[y, x] * .4, 0, .85)))
        for side in f.sides():
            h, w = side.shape[:2]
            low = riglib._smooth(f.rng, 1, w, 2)[0]
            for x in range(w):
                if snowy > .3 and f.rng.random() < .6:
                    side[0, x] = mix(side[0, x], f.pick(RIME[1:3]), .5)
                for y in range(h):
                    if hem and y > h - 4 + low[x]:
                        side[y, x] = mix(side[y, x], f.pick(RIME[1:4]), .22 + .16 * (y - h + 4))
        if hem:
            f.tatter(1)
            f.bottom[:] = 0
    return paint


def cowl(pal):
    def paint(f):
        cloth(pal, snowy=.7)(f)
        f.front[2:, 1:-1] = [[C(f.pick(VOID)) for _ in range(f.w - 2)] for _ in range(f.h - 2)]
        f.front[1, 2:-2] = [C(VOID[2])] * (f.w - 4)
        f.bottom[:] = [[C(f.pick(VOID)) for _ in range(f.w)] for _ in range(f.d)]
    return paint


def cold_ice(alpha=205, light=0):
    def paint(f):
        f.material(ICE[1 + light:6 + (light > 0)], grain=.8, fall=.8)
        f.alpha(alpha)
    return paint


def casket(f):
    """One sees that nobody is in it."""
    f.material(ICE[2:6], grain=.7, fall=.7).alpha(150)
    for side in f.sides():
        h, w = side.shape[:2]
        side[0, :] = [(*C(f.pick(ICE[4:6]))[:3], 215) for _ in range(w)]
        side[-1, :] = [(*C(f.pick(ICE[1:3]))[:3], 215) for _ in range(w)]
    for side in (f.left, f.right):                                                        # three handles of silver ice
        w = side.shape[1]
        for x in range(4, w - 3, 8):
            side[3, x:x + 3] = [C(f.pick(SILVER[1:])) for _ in range(len(side[3, x:x + 3]))]
    f.bottom[:] = [[(*C(f.pick(ICE[1:3]))[:3], 225) for _ in range(f.w)] for _ in range(f.d)]
    f.top[:] = 0


def lid_paint(f):
    f.material(ICE[3:], grain=.7, fall=.5).alpha(222)
    lie = riglib._smooth(f.rng, f.d, f.w, 3)
    for y in range(f.d):
        for x in range(f.w):
            if lie[y, x] > .1:
                f.top[y, x] = (*mix(f.top[y, x], f.pick(RIME[2:]), .7)[:3], 245)
    f.bottom[:] = [[(*C(f.pick(ICE[1:4]))[:3], 225) for _ in range(f.w)] for _ in range(f.d)]


def pallbearers():
    """They were carved to hold up a tomb: four figures of the same mason, and not one of them has a face. The frost has burst the stone out of them and left the cloth."""
    r = Rig('pallbearers', 128, seed=1404, visible=(5, 4))
    root = r.bone('root')
    coffin = root.bone('coffin', (0, 21, 0))
    for k, (x, z) in enumerate(SLOTS):
        one, inner = root.bone(f'bearer_{k}', (x, 0, z)), -1 if x > 0 else 1              # inner: where the coffin is
        pal = ROBES[k]
        for side, sx in (('r', -1), ('l', 1)):
            foot = one.bone(f'foot_{k}{side}', (x + sx * 2, 6, z))
            foot.cube((x + sx * 2 - 1.5, 0, z - 4.6), (3, 2, 5), cloth(pal, snowy=.8), share=f'foot_{k}')
        gown = one.bone(f'gown_{k}', (x, 13, z))
        gown.cube((x - 4, .4, z - 3.5), (8, 13, 7), cloth(pal, True, 0), inflate=.12)
        chest = one.bone(f'chest_{k}', (x, 12, z))
        chest.cube((x - 4, 12, z - 3), (8, 9, 6), cloth(pal, snowy=.6))
        chest.cube((x - 3.5, 10.4, z - 3.4), (7, 2, 7), cloth(pal, snowy=0), inflate=.1)   # a cord round the middle
        arm = chest.bone(f'hold_{k}', (x + inner * 3.4, 18, z - 2))
        arm.cube((x + inner * 3.4 - 1.5, 12, z - 6), (3, 3, 5), cloth(pal, snowy=.2), share=f'elbow_{k}', inflate=-.04)
        arm.cube((x + inner * 3.4 - 1.5, 13.4, z - 7), (3, 5, 3), cloth(pal, snowy=0), share=f'cuff_{k}', inflate=.05)
        arm.cube((x + inner * 3.4 - 1, 18, z - 6.5), (2, 3, 2), cold_ice(), share='palm', inflate=-.05)
        arm.cube((x + inner * 4.4 - 1, 20.2, z - 6.9), (2, 1, 3), cold_ice(), share='grip')
        other = chest.bone(f'arm_{k}', (x - inner * 4, 19.5, z), (-8, 0, inner * -5))
        other.cube((x - inner * 5 - 1.5, 11, z - 1.8), (3, 9, 4), cloth(pal, snowy=.5), share=f'sleeve_{k}')
        other.cube((x - inner * 5 - 1, 8.4, z - .8), (2, 3, 2), cold_ice(), share='fist')
        if k == 0:                                                                        # the first of them has the bell
            bell = other.bone('bell', (x - inner * 5, 9, z))
            bell.cube((x - inner * 5 - .5, 7.6, z - .3), (1, 2, 1), lambda f: f.material(SILVER[:2], grain=.4))
            bell.cube((x - inner * 5 - 1.5, 5.4, z - 1.3), (3, 3, 3), lambda f: f.material(SILVER, grain=.6, fall=.8), inflate=-.1)
            bell.cube((x - inner * 5 - 2, 4.6, z - 1.8), (4, 1, 4), lambda f: f.material(SILVER, grain=.6), inflate=-.12)
        head = chest.bone(f'head_{k}', (x - inner * .6, 20.5, z), (14, 0, inner * -4))
        head.cube((x - inner * .6 - 3.5, 20, z - 4.4), (7, 8, 7), cowl(pal))
        head.cube((x - inner * .6 - 2.5, 26.6, z - 2.2), (5, 2, 5), cloth(pal, snowy=.8))
        for j, (dx, long) in enumerate(((-2.2, 3), (.2, 5), (2.1, 2))):                   # what was a breath
            head.cube((x - inner * .6 + dx - .5, 20.8 - long, z - 4.2), (1, long, 1), cold_ice(200, 1), share=f'breath_{long}', inflate=-.14)
        chest.cube((x - 4.5, 17.4, z - 3.6), (9, 4, 7), cloth(pal, snowy=.75), inflate=.05)  # the cape of the cowl lies on the shoulders
    coffin.cube((-5, 21, -21), (10, 7, 14), casket)
    coffin.cube((-6, 21.02, -7), (12, 7, 12), casket)
    coffin.cube((-4.5, 21, 5), (9, 7, 16), casket)
    lid = coffin.bone('lid', (0, 28, 21))
    lid.cube((-5.5, 28, -21.5), (11, 2, 15), lid_paint)
    lid.cube((-6.5, 28.02, -7), (13, 2, 12), lid_paint)
    lid.cube((-5, 28, 5), (10, 2, 16.0), lid_paint)
    lid.cube((-1, 29.6, -17), (2, 1, 30), lambda f: f.material(SILVER, grain=.6))          # a plain cross, no name
    lid.cube((-4, 29.6, -9), (8, 1, 2), lambda f: f.material(SILVER, grain=.6), inflate=.03)
    for k, (x, z, long) in enumerate(((-4.6, -18, 3), (4.4, -15, 4), (-5.6, -2, 4), (5.6, 2, 3), (-4.1, 11, 3), (4.1, 17, 5))):
        coffin.cube((x - .5, 21.2 - long, z - .5), (1, long, 1), cold_ice(200, 1), share=f'drip_{long}', inflate=-.12)
    # cold hands
    for k, (x, y, turn, long) in enumerate(((-3, 23.4, 8, 22), (3, 23.4, -8, 22), (-1.2, 25.6, 3, 27), (1.6, 22.4, -4, 26))):
        reach = coffin.bone(f'reach_{k}', (x, y, -16), (0, turn, 0))
        reach.cube((x - 1, y - 1, -16 - long + 6), (2, 2, long), cold_ice(215), share=f'forearm_{long}', inflate=-.1 - .02 * k)
        wrist = reach.bone(f'wrist_{k}', (x, y, -10 - long), (6, 0, 0))
        wrist.cube((x - 1.5, y - 1, -13 - long), (3, 2, 3), cold_ice(225), share='hand')
        for j, (dx, far) in enumerate(((-1.6, 4), (-.5, 5), (.6, 4))):
            finger = wrist.bone(f'finger_{k}{j}', (x + dx + .5, y, -13 - long), (10, 0, 0))
            finger.cube((x + dx, y - .5, -13 - long - far), (1, 1, far), cold_ice(225, 1), share=f'finger_{far}', inflate=-.08)
        thumb = wrist.bone(f'thumb_{k}', (x + (1.6 if k % 2 == 0 else -1.6), y, -11 - long), (0, 40 if k % 2 else -40, 0))
        thumb.cube((x + (1.6 if k % 2 == 0 else -1.6) - .5, y - .5, -14 - long), (1, 1, 3), cold_ice(225, 1), share='thumb', inflate=-.08)
    moves_of_the_pallbearers(r)
    return r


def moves_of_the_pallbearers(r):
    def act(name, long, loop=HOLD, hands=()):
        a = r.anim(name, long, loop)
        for k in range(4):
            a.scale(f'reach_{k}', *(hands or ((0, NO), (long, NO))))
        return a

    def all_(a, bone, *keys, lag=.03, side=False, only=range(4)):
        """The same for each of them, a hair later from one to the next: four men, not one machine."""
        for k in only:
            s = (-1 if k % 2 else 1) if side else 1
            a.rot(f'{bone}_{k}', *[(t if t == 0 or t == keys[-1][0] else min(t + lag * k, keys[-1][0] - .001 * (4 - k)), (x, y * s, z * s)) for t, (x, y, z) in keys])

    def kneel(a, who, *keys):
        """keys: (second, how far down 0 to 1). The gown folds up under them."""
        for k in who:
            a.pos(f'bearer_{k}', *[(t, (0, -6 * d, 0)) for t, d in keys]).scale(f'gown_{k}', *[(t, (1 + .12 * d, 1 - .46 * d, 1 + .3 * d)) for t, d in keys])
            for side in 'rl':
                a.pos(f'foot_{k}{side}', *[(t, (0, 6 * d, 3 * d)) for t, d in keys])

    a = act('misc.idle', 4.0, True)
    for k in range(4):
        a.wave(f'chest_{k}', (1.2, 0, 0), phase=.07 * k).wave(f'head_{k}', (2.4, 0, 1), phase=.1 + .09 * k).wave(f'arm_{k}', (2, 0, 0), phase=.2 + .1 * k)
    a.wave('coffin', (0, .25, 0), channel='position').wave('bell', (7, 0, 3), phase=.3)

    # one stroke of the bell. They stand still, and draw back what they carry
    a = act('attack.knell', 1.5)
    a.rot('arm_0', (0, NO), (.18, (-58, 0, 0)), (.34, (-20, 0, 0)), (.5, (-52, 0, 0)), (.8, (-30, 0, 0)), (1.2, (-26, 0, 0)), (1.5, (12, 0, 0))).rot('bell', (0, NO), (.18, (40, 0, 0)), (.32, (-46, 0, 0)), (.5, (38, 0, 0)), (.66, (-24, 0, 0)), (.85, (12, 0, 0)), (1.5, NO))
    all_(a, 'head', (0, NO), (.3, (-4, 0, 0)), (.5, (-16, 0, 0)), (1.5, (-20, 0, 0)))
    all_(a, 'chest', (0, NO), (.5, NO), (1.05, (-15, 0, 0)), (1.18, (-16, 0, 0)), (1.5, (15, 0, 0)))                      # lean back, and into it: when it says run they are already falling forward
    a.pos('coffin', (0, NO), (.5, NO), (1.05, (0, .7, 6)), (1.2, (0, .8, 6.5)), (1.5, (0, 0, -1))).rot('coffin', (0, NO), (.5, NO), (1.1, (-3, 0, 0)), (1.25, (-3, 0, 0)), (1.5, (1, 0, 0)))
    for k in range(4):
        a.rot(f'gown_{k}', (0, NO), (1.2, NO), (1.5, (9, 0, 0)))
        a.rot(f'foot_{k}{"rl"[k % 2]}', (0, NO), (1.16 + .02 * k, NO), (1.5, (30, 0, 0)))
    a.rot('lid', (0, NO), (.98, NO), (1.05, (-3, 0, 0)), (1.12, NO), (1.18, (-4, 0, 0)), (1.26, NO), (1.5, NO))                                 # something knocks

    a = act('attack.ram', .5, True)
    for k in range(4):
        a.wave(f'chest_{k}', (4, 0, 0), base=(24, 0, 0), phase=.12 * k, steps=8).wave(f'head_{k}', (3, 0, 0), base=(-20, 0, 0), phase=.12 * k, steps=8).wave(f'arm_{k}', (12, 0, 0), base=(34, 0, 0), phase=.25 * k, steps=8)
        a.wave(f'gown_{k}', (7, 0, 0), base=(13, 0, 0), phase=.5 * (k % 2), cycles=2, steps=6)
        for side, off in (('r', 0), ('l', .5)):
            a.wave(f'foot_{k}{side}', (58, 0, 0), base=(8, 0, 0), phase=off + .25 * k, cycles=2, steps=8).wave(f'foot_{k}{side}', (0, 1.3, 0), base=(0, 1.1, 0), phase=off + .25 * k + .25, channel='position', cycles=2, steps=8)
    a.wave('coffin', (0, .5, 0), base=(0, -.2, -4), channel='position', cycles=2, steps=6).wave('coffin', (1.2, 0, .8), base=(1, 0, 0), cycles=1).wave('lid', (-1.2, 0, 0), base=(-1.2, 0, 0), cycles=2, steps=6)

    # those in front go down on their knees, and the lid flies up like the lid of a piano
    down = ((0, 0), (.22, 1), (.7, 1))
    a = act('attack.open', .7, hands=((0, NO), (.4, NO), (.7, (1, 1, .35))))
    kneel(a, (0, 1), *down)
    a.rot('arm_0', (0, (34, 0, 0)), (.22, (-40, 0, 0)), (.7, (-38, 0, 0)))
    a.pos('coffin', (0, (0, -.2, -4)), (.22, (0, -3.6, 2)), (.7, (0, -3.4, 2))).rot('coffin', (0, NO), (.22, (13, 0, 0)), (.3, (10, 0, 0)), (.7, (11, 0, 0)))
    a.rot('lid', (0, NO), (.2, NO), (.36, (-46, 0, 0)), (.46, (-34, 0, 0)), (.56, (-40, 0, 0)), (.7, (-38, 0, 0)))
    all_(a, 'chest', (0, (24, 0, 0)), (.22, (6, 0, 0)), (.7, (4, 0, 0)))
    all_(a, 'head', (0, (-20, 0, 0)), (.3, (24, 0, 0)), (.7, (22, 0, 0)))

    a = act('attack.grasp', 3.0, hands=((0, (1, 1, .35)), (.38, (1, 1, 1.04)), (.5, WHOLE), (2.7, WHOLE), (3.0, (1, 1, .6))))
    kneel(a, (0, 1), (0, 1), (3, 1))
    a.rot('arm_0', (0, (-38, 0, 0)), (3, (-38, 0, 0)))
    a.pos('coffin', (0, (0, -3.4, 2)), (3, (0, -3.4, 2))).rot('coffin', (0, (11, 0, 0)), (3, (11, 0, 0)))
    a.rot('lid', (0, (-38, 0, 0)), (.2, (-44, 0, 0)), (1, (-40, 0, 0)), (2, (-43, 0, 0)), (3, (-40, 0, 0)))
    for k in range(4):
        keys = [(0, NO)] + [(.2 + .28 * j, ((4 if (j + k) % 2 else -5), (6 if (j + k) % 3 else -7), 0)) for j in range(10)] + [(3, NO)]
        a.rot(f'reach_{k}', *keys)
        for j in range(3):
            a.rot(f'finger_{k}{j}', (0, (-18, 0, 0)), *[(.25 + .3 * i + .03 * j, ((38 if (i + k) % 2 else -14), 0, 0)) for i in range(9)], (3, (30, 0, 0)))
    all_(a, 'head', (0, (22, 0, 0)), (1.5, (26, 0, 0)), (3, (22, 0, 0)))
    all_(a, 'chest', (0, (4, 0, 0)), (3, (4, 0, 0)))

    a = act('attack.close', 1.1, hands=((0, (1, 1, .6)), (.26, (1, 1, .06)), (.3, NO), (1.1, NO)))
    kneel(a, (0, 1), (0, 1), (.46, 1), (1.0, 0), (1.1, 0))
    a.rot('arm_0', (0, (-38, 0, 0)), (.46, (-38, 0, 0)), (1.0, NO), (1.1, NO))
    a.rot('lid', (0, (-40, 0, 0)), (.08, (-41, 0, 0)), (.15, (-34, 0, 0)), (.22, (-22, 0, 0)), (.3, NO), (.36, (-1.6, 0, 0)), (.42, NO), (1.1, NO)).pos('coffin', (0, (0, -3.4, 2)), (.28, (0, -3.4, 2)), (.34, (0, -4, 2)), (.48, (0, -3.4, 2)), (1.0, NO), (1.1, NO)).rot('coffin', (0, (11, 0, 0)), (.46, (11, 0, 0)), (1.0, NO), (1.1, NO))
    all_(a, 'head', (0, (22, 0, 0)), (.4, (22, 0, 0)), (1.1, NO))
    all_(a, 'chest', (0, (4, 0, 0)), (.3, (4, 0, 0)), (.4, (10, 0, 0)), (1.1, NO))

    # stone, wood, a headstone: whatever it was, it has not given way
    a = act('misc.crash', 2.8)
    a.pos('coffin', (0, (0, -.2, -4)), (.1, (0, 1, 5)), (.3, (0, -1, 3)), (2.2, (0, -1, 3)), (2.8, NO)).rot('coffin', (0, NO), (.1, (-9, 3, 4)), (.3, (3, 2, 6)), (.7, (1, 2, 4)), (1.4, (3, 2, 6)), (2.2, (1, 2, 4)), (2.8, NO))
    a.rot('lid', (0, NO), (.12, (-16, 0, 0)), (.24, NO), (.32, (-6, 0, 0)), (.4, NO), (2.8, NO))
    all_(a, 'chest', (0, (24, 0, 0)), (.12, (-24, 0, 6)), (.34, (16, 0, 9)), (.8, (10, 0, 5)), (1.5, (18, 0, 9)), (2.2, (10, 0, 5)), (2.8, NO), side=True)
    all_(a, 'head', (0, (-20, 0, 0)), (.12, (-30, 0, 0)), (.34, (30, 0, 12)), (.9, (22, 0, -8)), (1.6, (32, 0, 12)), (2.2, (20, 0, 0)), (2.8, NO), side=True)
    all_(a, 'arm', (0, (34, 0, 0)), (.12, (-60, 0, 0)), (.4, (10, 0, 0)), (2.8, NO))

    a = r.anim('attack.nudge', .7, HOLD)
    a.pos('coffin', (0, NO), (.24, (0, .4, 4)), (.36, (0, -.4, -6)), (.7, NO)).rot('coffin', (0, NO), (.24, (-2, 0, 0)), (.36, (3, 0, 0)), (.7, NO))
    for k in range(4):
        a.scale(f'reach_{k}', (0, NO), (.7, NO))
    all_(a, 'chest', (0, NO), (.24, (-10, 0, 0)), (.36, (12, 0, 0)), (.7, NO), lag=.01)

    # two cannot carry it. They let it down, or it falls, and they stay with it
    low = -15.6
    a = act('misc.drop', 1.4)
    kneel(a, range(4), (0, 0), (.5, 0), (.9, 1), (1.4, 1))
    a.rot('arm_0', (0, NO), (.4, (-60, 0, 0)), (.9, (-66, 0, 0)), (1.4, (-66, 0, 0)))
    a.pos('coffin', (0, NO), (.36, (0, low, 0)), (.44, (0, low + 1.4, 0)), (.54, (0, low, 0)), (1.4, (0, low, 0))).rot('coffin', (0, NO), (.2, (4, 0, 7)), (.36, (0, 0, 2)), (.44, (0, 0, -2)), (.54, NO), (1.4, NO))
    a.rot('lid', (0, NO), (.36, NO), (.46, (-12, 0, 0)), (.56, NO), (1.4, NO))
    all_(a, 'chest', (0, NO), (.3, (22, 0, 0)), (.9, (26, 0, 18)), (1.4, (28, 0, 16)), side=True, lag=0)
    all_(a, 'head', (0, NO), (.4, (30, 0, 0)), (1.4, (30, 0, 8)), side=True, lag=0)
    a = act('misc.wake', 4.0, True)                                                       # a wake is what one keeps
    kneel(a, range(4), (0, 1), (4, 1))
    a.rot('arm_0', (0, (-66, 0, 0)), (4, (-66, 0, 0)))
    a.pos('coffin', (0, (0, low, 0)), (4, (0, low, 0)))
    for k in range(4):
        s = -1 if k % 2 else 1
        a.wave(f'chest_{k}', (3, 0, 0), base=(28, 0, 16 * s), phase=.13 * k).wave(f'head_{k}', (3, 0, 0), base=(30, 0, 8 * s), phase=.1 + .13 * k)
    # only its hands are still of use
    a = act('attack.last', 3.4, hands=((0, NO), (.7, NO), (.9, (1, 1, .4)), (1.1, WHOLE), (2.9, WHOLE), (3.1, (1, 1, .2)), (3.2, NO), (3.4, NO)))
    kneel(a, range(4), (0, 1), (3.4, 1))
    a.rot('arm_0', (0, (-66, 0, 0)), (3.4, (-66, 0, 0)))
    a.pos('coffin', (0, (0, low, 0)), (3.4, (0, low, 0))).rot('lid', (0, NO), (.2, (-5, 0, 0)), (.28, NO), (.45, (-6, 0, 0)), (.53, NO), (.8, NO), (.95, (-38, 0, 0)), (2.95, (-34, 0, 0)), (3.12, NO), (3.4, NO))
    for k in range(4):
        s = -1 if k % 2 else 1
        a.rot(f'chest_{k}', (0, (28, 0, 16 * s)), (3.4, (28, 0, 16 * s))).rot(f'head_{k}', (0, (30, 0, 8 * s)), (3.4, (30, 0, 8 * s)))
        a.rot(f'reach_{k}', *[(0, NO)] + [(1.1 + .28 * j, ((3 if (j + k) % 2 else -5), (6 if (j + k) % 3 else -7), 0)) for j in range(6)] + [(3.4, NO)])


def cold_grasp():
    """What one has round the ankles."""
    r = Rig('cold_grasp', 64, seed=1405)
    root = r.bone('root')
    for k, (turn, tall, lean) in enumerate(((14, 4, -30), (112, 2, -16), (196, 5, -36), (283, 3, -22))):     # they come up out of the snow, one higher than the other
        arm = root.bone(f'arm_{k}', (0, 0, 0), (0, turn, 0))
        hand = arm.bone(f'hand_{k}', (0, 0, -6.6), (lean, 0, 6 if k % 2 else -8))
        hand.cube((-1, -2, -7.6), (2, tall + 2, 2), cold_ice(215), share=f'wrist_{tall}', inflate=-.12)
        palm = hand.bone(f'palm_{k}', (0, tall, -6.6), (-22, 0, 0))
        palm.cube((-1.5, tall - .4, -7.5), (3, 3, 2), cold_ice(225), share='hand', inflate=-.05)
        for j, (dx, far, bend) in enumerate(((-1.75, 2, 34), (-.5, 3, 20), (.75, 2, 48))):
            one = palm.bone(f'finger_{k}{j}', (dx + .5, tall + 2.4, -6.5), (bend, 0, (-9, 0, 9)[j]))
            one.cube((dx, tall + 2.2, -7), (1, far, 1), cold_ice(225, 1), share=f'finger_{far}', inflate=-.12)
            tip = one.bone(f'tip_{k}{j}', (dx + .5, tall + 2.2 + far, -6.5), (52, 0, 0))
            tip.cube((dx, tall + 2.1 + far, -7), (1, 2, 1), cold_ice(225, 1), share='tip', inflate=-.16)
        side = 1 if k % 2 else -1
        thumb = palm.bone(f'thumb_{k}', (side * 1.4, tall + .6, -6.5), (38, 0, side * -52))
        thumb.cube((side * 1.4 - .5, tall + .4, -7), (1, 3, 1), cold_ice(225, 1), share='thumb', inflate=-.14)
    a = r.anim('misc.idle', .8, True)
    for k in range(4):
        a.wave(f'hand_{k}', (3, 0, 3), phase=.25 * k)
        for j in range(3):
            a.wave(f'finger_{k}{j}', (9, 0, 0), phase=.25 * k + .12 * j)
    a = r.anim('misc.rise', .4, HOLD)                                                      # up out of the snow, open, and then round the ankle
    for k in range(4):
        late = .04 * k
        a.pos(f'arm_{k}', (0, (0, -11, 0)), (late + .01, (0, -11, 0)), (late + .2, (0, .8, 0)), (.4, NO)).rot(f'palm_{k}', (0, (34, 0, 0)), (late + .2, (34, 0, 0)), (.4, NO))
        for j in range(3):
            a.rot(f'finger_{k}{j}', (0, (-40, 0, 0)), (late + .2, (-40, 0, 0)), (.4, NO))
    return r


B = '................'
CREATURES = {
    'sexton_crow': dict(
        name='Sexton Crow', rig=sexton_crow,
        voice={'ambient': ('Sexton Crow clears its throat', loan('entity.parrot.imitate.vindicator', .35, .6)), 'hurt': ('Sexton Crow hurts', loan('entity.parrot.hurt', .8, .55)), 'death': ('Sexton Crow dies', loan('entity.parrot.death', .8, .55))},
        sounds={'peck': ('A beak digs in the snow', loan('block.snow.break', .7, 1.4)), 'find': ('Sexton Crow has found something', loan('item.bundle.remove_one', .8, .9), loan('block.snow.break', 1, .9)),
                'lay': ('Something small is laid down', loan('item.bundle.drop_contents', .5, 1.2)), 'push': ('Something is put straight', loan('block.gravel.step', .4, 1.5)), 'plop': ('Snow slides off a headstone', loan('block.snow.fall', 1.4, .8)),
                'shake': ('Feathers are shaken', loan('entity.wolf.shake', .5, 1.5)), 'bow': ('Feathers rustle', loan('entity.parrot.fly', .5, .6)), 'pat': ('Snow is patted down', loan('block.snow.place', .8, 1.3))},
        loot=[drop('minecraft:feather', 0, 2), drop('minecraft:charcoal', 0, 1)],
        egg=('#85888a', [('#2d3038', 9), ('#9a9c98', 4)], ([
            B, B, '.....jjj........', '....jjjjj.......', '..hhjkjjj.......', '.hhhjjjjj.......', '.....jjjcc......', '.....cccsss.....', '.....csssjjj....', '.....ssssjjjj...', '......sssjjjjj..', '.......sssjj.jj.', '.......h.h......', '......hh.hh.....', B, B],
            dict(j='#2d3038', h='#45464b', k='#b9bbb6', c='#4a3a46', s='#9a9c98')))),
    'pallbearers': dict(
        name='The Pallbearers', rig=pallbearers,
        voice={'ambient': ('Heavy cloth drags over snow', loan('item.armor.equip_leather', .7, .4), loan('block.snow.step', .8, .5)), 'hurt': ('Frozen cloth tears', loan('block.glass.hit', .8, .6), loan('block.wool.hit', 1, .6)),
               'death': ('A lid closes', loan('block.chest.close', 1, .5), loan('block.glass.break', .7, .5))},
        sounds={'knell': ('A bell tolls once', loan('block.bell.use', 1.2, .6)), 'run': ('The Pallbearers run', loan('entity.iron_golem.step', .6, .5), loan('block.snow.step', 1.2, .6)), 'crash': ('Ice strikes stone', loan('block.glass.break', 1, .5), loan('entity.iron_golem.attack', .8, .5)),
                'open': ('A lid flies open', loan('block.chest.open', 1.2, .5), loan('entity.player.hurt_freeze', .5, .6)), 'hands': ('Cold hands reach out', loan('entity.breeze.inhale', .8, .5)), 'hold': ('Cold hands hold on', loan('entity.player.hurt_freeze', .8, .6)),
                'let_go': ('Cold hands let go', loan('block.glass.break', .7, 1.2)), 'close': ('A lid falls shut', loan('block.chest.close', 1.2, .5)), 'fall': ('One of the Pallbearers falls', loan('block.glass.break', 1, .6), loan('block.wool.break', 1.4, .5)),
                'drag': ('A corner drags through the snow', loan('block.gravel.hit', .8, .5)), 'drop': ('A coffin of ice comes down', loan('block.packed_mud.fall', 1.4, .5), loan('block.glass.hit', 1.2, .5)), 'step': ('Four walk in step', loan('block.snow.step', .7, .6))},
        loot=[drop('minecraft:black_wool', 0, 2), drop('minecraft:packed_ice', 0, 2)],
        egg=('#3e3e45', [('#4f4f56', 7), ('#2f2f35', 6), ('#9db9bf', 3)], ([
            B, B, B, '...ii.....ii....', '..iIIIIIIIIIIi..', '..iiiiiiiiiiii..', '.hhiiiiiiiiiihh.', '.hhhhiiiiiihhhh.', '.hddh......hddh.', '.hddh......hddh.', '.rrrr......rrrr.', '.rrrrr....rrrrr.', '.rrrr......rrrr.', '.rrrr......rrrr.', B, B],
            dict(i='#9db9bf', I='#dde8e7', h='#606066', d='#0c0d10', r='#43434a'))),
        spawns=(50, 1, 1), fear=12),
}


def named(key, item, chance):
    """Something ordinary with a name of its own. It turns up now and then."""
    pool = drop(item, 1, 1, chance=chance)
    pool['entries'][0]['modifier'] = [{'type': 'minecraft:set_name', 'target': 'item_name', 'name': {'translate': key}}, {'type': 'minecraft:set_lore', 'mode': 'append', 'lore': [{'translate': key + '.lore', 'color': 'gray', 'italic': True}]}]
    return pool


BELL = 'item.frostbound.passing_bell'
CREATURES['pallbearers']['loot'].append(named(BELL, 'minecraft:bell', .06))
ITEMS = {}
WORDS = {BELL: 'Passing Bell', BELL + '.lore': 'It has rung for everybody but them', 'entity.frostbound.cold_grasp': 'Cold Hands'}
TESTS = {'wild_parish_crow_grave': 1500, 'wild_parish_crow_nods': 1200, 'wild_parish_crow_no_grave': 600, 'wild_parish_crow_hurt': 900, 'wild_parish_crow_stone_gone': 900, 'wild_parish_pall_holds': 600, 'wild_parish_pall_misses': 500, 'wild_parish_pall_crash': 500,
         'wild_parish_pall_friend': 500, 'wild_parish_pall_free': 500, 'wild_parish_pall_dies': 500, 'wild_parish_pall_fall': 500, 'wild_parish_pall_ledge': 600, 'wild_parish_pall_round': 900,
         'wild_parish_crow_stone_gone_early': 900, 'wild_parish_crow_gift_gone': 900, 'wild_parish_crow_nods_to_nobody': 1200, 'wild_parish_pall_nobody': 500, 'wild_parish_pall_danger': 500}
SEEN = dict(id='with_all_respect', title='With All Respect', text='Watch a Sexton Crow bow before a grave, whatever happens to it', icon='weathered_headstone')


def make():
    cold_grasp().bake().export(ASSETS)
