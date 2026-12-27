"""candy_cane_canyon: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py. The Cane Crane is the worked example for all lands."""
from wildkit import *

LAND = 'candy_cane_canyon'

RED, CREAM = ramp('#8f3138', '#ad4247', '#c25c5c', n=4), ramp('#dcd0c8', '#eee5dd', n=3)


def striped(f, first=0):
    """Candy cane all the way round, a slanting stripe every two pixels, as the game would paint it: no line around it, both colors broken."""
    for side, turn in ((f.front, 0), (f.right, 1), (f.back, 0), (f.left, 1)):
        for y in range(side.shape[0]):
            for x in range(side.shape[1]):
                side[y, x] = f.pick(RED[1:3] if (y + x + turn + first) // 2 % 2 else CREAM)
    for flat in (f.top, f.bottom):
        flat[:] = C(CREAM[1])


# ------------------------------------------------------------------------------------------------------ cane crane
def cane_crane():
    r = Rig('cane_crane', 64, seed=411)
    down = ramp('#c3b6b4', '#ddd2ce', '#efe8e3', '#f8f4f0', n=6)
    blush = ramp('#b98486', '#d1a3a2', '#e3c3bf', n=4)
    root = r.bone('root')
    body = root.bone('body', (0, 12, 1))

    def plumage(f):
        f.material(down, grain=.8, fall=1.3)
        for side in (f.left, f.right):                                                    # feathers lie in rows, one over the other
            for y in range(1, side.shape[0], 2):
                for x in range(side.shape[1]):
                    if (x + y // 2) % 3 == 0:
                        side[y, x] = C(f.pick(down[1:3]))
        f.bottom[:] = [[f.pick(down[:2]) for _ in range(f.w)] for _ in range(f.d)]
    body.cube((-3, 11, -4), (6, 6, 9), plumage)
    body.cube((-2, 12, -5), (4, 5, 1), plumage)
    tail = body.bone('tail', (0, 15, 5), (24, 0, 0))
    tail.cube((-2, 13, 4.6), (4, 2, 4), plumage)
    tail.cube((-1.5, 12.5, 8), (3, 2, 2), lambda f: f.material(blush, grain=.8))

    def wing(f):
        plumage(f)
        for side in (f.left, f.right, f.top, f.bottom):                                   # the long feathers at the end have been in the syrup
            back = side[:, -3:] if side is f.left else side[:, :3] if side is f.right else side[:3]
            for y in range(back.shape[0]):
                for x in range(back.shape[1]):
                    if f.rng.random() < .75:
                        back[y, x] = C(f.pick(blush[:3]))
        f.back[:] = [[f.pick(blush[:2]) for _ in range(f.w)] for _ in range(f.h)]
    for side, sx in (('r', -1), ('l', 1)):
        body.bone(f'wing_{side}', (sx * 3, 16.5, -2)).cube((3 if sx > 0 else -4, 11.7, -3), (1, 5, 9), wing, mirror=sx > 0, share='wing')
        leg = root.bone(f'leg_{side}', (sx * 1.5, 11.5, 1))
        leg.cube((sx * 1.5 - .5, 6, .5), (1, 6, 1), striped, share='thigh')
        shin = leg.bone(f'shin_{side}', (sx * 1.5, 6, 1))
        shin.cube((sx * 1.5 - .5, 0, .5), (1, 6, 1), lambda f: striped(f, 2), share='shin', inflate=-.04)
        shin.cube((sx * 1.5 - 1.5, 0, -1.5), (3, 1, 3), lambda f: f.material(RED[:3], grain=.6).stamp('top', 0, 1, ['-.-', '-.-'], {}).stamp('bottom', 0, 1, ['-.-', '-.-'], {}), share='foot', inflate=-.08)

    neck = body.bone('neck', (0, 15.5, -4), (10, 0, 0))
    neck.cube((-1, 14.5, -5.5), (2, 9, 2), plumage)
    head = neck.bone('head', (0, 23, -4.5), (-10, 0, 0))

    def face(f):
        f.material(down[2:], grain=.6, fall=.6)
        for side, x in ((f.right, 2), (f.left, 1)):                                       # small dark eyes, no whites
            side[1, x] = C('#241a1c')
        f.top[:, 1:-1] = [[f.pick(RED[:3]) for _ in range(f.w - 2)] for _ in range(f.d)]
    head.cube((-1.5, 22, -7), (3, 3, 4), face)
    head.bone('crest', (0, 25, -3.5), (-28, 0, 0)).cube((-.5, 24, -3.8), (1, 2, 2), lambda f: f.material(RED[:3], grain=.7))

    def beak(f):
        """A whole candy cane, the hook at the far end."""
        for side in (f.right, f.left, f.top, f.bottom):
            for y in range(side.shape[0]):
                for x in range(side.shape[1]):
                    side[y, x] = f.pick(RED[1:3] if ((x if side.shape[1] > 1 else y) // 2) % 2 else CREAM)
        f.front[:] = C(CREAM[1])
    head.cube((-.5, 22.6, -12), (1, 1, 5), beak)
    head.cube((-.5, 20.6, -12), (1, 2, 1), lambda f: f.material(RED[1:3], grain=.4), inflate=-.02)

    a = r.anim('misc.idle', 4.0, True)
    a.wave('neck', (2, 0, 0)).wave('head', (-2, 0, 0), phase=.05).wave('tail', (3, 0, 0), cycles=2, phase=.3)
    a.rot('wing_r', (0, (0, 0, 0)), (4, (0, 0, 0)))
    folded = {'leg_l': (-38, 0, 0), 'shin_l': (96, 0, 0)}
    a = r.anim('misc.stand', 2.0, 'hold_on_last_frame')                                   # one leg up, as cranes do, very pleased with itself
    for bone, turn in folded.items():
        a.rot(bone, (0, (0, 0, 0)), (.6, turn), (2, turn))
    a.rot('neck', (0, (0, 0, 0)), (.8, (-8, 0, 0)), (2, (-8, 0, 0))).rot('head', (0, (0, 0, 0)), (.8, (4, 0, 0)), (1.4, (4, 26, 0)), (2, (4, 0, 0)))
    a = r.anim('misc.tug', 3.0, 'hold_on_last_frame')                                     # the foot has frozen to the syrup. Three times it pulls, each time harder
    for bone, turn in folded.items():
        a.rot(bone, (0, turn), (3, turn))
    pulls = [(.3, .8), (1.1, 1.3), (1.9, 2.0)]
    lift, stretch, flap, bow = [(0, (0, 0, 0))], [(0, (1, 1, 1))], [(0, (0, 0, 0))], [(0, (-8, 0, 0))]
    for at, how in pulls:
        lift += [(at, (0, 0, 0)), (at + .35, (0, how, 0)), (at + .6, (0, 0, 0))]
        stretch += [(at, (1, 1, 1)), (at + .35, (1, 1 + how / 11.5, 1)), (at + .6, (1, 1, 1))]   # the foot stays where it is, so the leg gets longer
        flap += [(at, (0, 0, 0)), (at + .15, (0, 0, -70 * how / 2)), (at + .3, (0, 0, -10)), (at + .45, (0, 0, -70 * how / 2)), (at + .6, (0, 0, 0))]    # what hangs at +x opens outward with -z
        bow += [(at, (-8, 0, 0)), (at + .35, (-26, 0, 0)), (at + .6, (14, 0, 0))]
    for bone in ('body', 'leg_r', 'leg_l'):
        a.pos(bone, *lift, (3, (0, 0, 0)))
    a.scale('leg_r', *stretch, (3, (1, 1, 1))).rot('neck', *bow, (3, (30, 0, 0)))
    a.rot('head', (0, (4, 0, 0)), (2.5, (4, 0, 0)), (3, (24, 0, 0)))                      # and then it looks at the foot
    a.rot('wing_l', *flap, (3, (0, 0, 0))).rot('wing_r', *[(t, (x, y, -z)) for t, (x, y, z) in flap], (3, (0, 0, 0)))
    a = r.anim('misc.plop', 1.0, 'hold_on_last_frame')                                    # it comes off, and the crane sits down
    for bone, turn in folded.items():
        a.rot(bone, (0, turn), (.35, (-86, 0, 0) if bone == 'leg_l' else (8, 0, 0)), (1, (-86, 0, 0) if bone == 'leg_l' else (8, 0, 0)))
    a.rot('leg_r', (0, (0, 0, 0)), (.15, (-40, 0, 0)), (.35, (-86, 0, 0)), (1, (-86, 0, 0)))
    for bone in ('leg_r', 'leg_l'):
        a.pos(bone, (0, (0, 0, 0)), (.15, (0, 2, 1)), (.4, (0, -10, 1)), (1, (0, -10, 1)))
    a.pos('body', (0, (0, 0, 0)), (.15, (0, 3, 1)), (.4, (0, -11, 2)), (.5, (0, -10, 2)), (1, (0, -11, 2)))
    a.rot('body', (0, (0, 0, 0)), (.4, (-14, 0, 0)), (1, (-14, 0, 0)))
    a.rot('wing_l', (0, (0, 0, 0)), (.2, (0, 0, -95)), (.5, (0, 0, -60)), (1, (0, 0, 0))).rot('wing_r', (0, (0, 0, 0)), (.2, (0, 0, 95)), (.5, (0, 0, 60)), (1, (0, 0, 0)))
    a.rot('neck', (0, (30, 0, 0)), (.3, (-30, 0, 0)), (.7, (0, 0, 0)), (1, (0, 0, 0)))
    a = r.anim('misc.look', 2.5, 'hold_on_last_frame')                                    # has anybody seen that?
    for bone in ('leg_r', 'leg_l'):
        a.rot(bone, (0, (-86, 0, 0)), (1.9, (-86, 0, 0)), (2.5, (0, 0, 0)))
        a.pos(bone, (0, (0, -10, 1)), (1.9, (0, -10, 1)), (2.5, (0, 0, 0)))
    a.pos('body', (0, (0, -11, 2)), (1.9, (0, -11, 2)), (2.5, (0, 0, 0))).rot('body', (0, (-14, 0, 0)), (1.9, (-14, 0, 0)), (2.5, (0, 0, 0)))
    a.rot('head', (0, (0, 0, 0)), (.25, (0, 60, 0)), (.75, (0, 60, 0)), (1.05, (0, -60, 0)), (1.6, (0, -60, 0)), (1.9, (-6, 0, 0)), (2.5, (0, 0, 0)))
    a.rot('neck', (0, (0, 0, 0)), (1.6, (0, 0, 0)), (2.0, (-12, 0, 0)), (2.5, (0, 0, 0)))
    return r


# ------------------------------------------------------------------------------------------------------- crookback
FLEECE = ramp('#4c453f', '#675e55', '#857a6e', '#a39788', '#bdb2a2', n=8)
FELT = ramp('#332d2b', '#463e3a', '#5b514b', n=5)
FROZEN = ramp('#6c837e', '#93a8a1', '#bccac3', '#e1e9e4', n=6)
HOLLOW = ramp('#0d0f10', '#181b1c', '#252a2a', n=3)
OLD_RED, OLD_CREAM = ramp('#6f2f35', '#87404a', '#9b5556', n=4), ramp('#b9ac9c', '#cfc3b2', '#dfd5c6', n=4)          # a cane that has been out in every weather there was
NONE, WHOLE = (0, 0, 0), (1, 1, 1)
STOOP = 38                                                                                # how far his back is bent, in degrees
REACH = -45                                                                               # and how far the arm with the crook is held out in front of him


def fleece(f):
    """Wool that was wet when the frost came: it stands in clumps, dark between them."""
    f.material(FLEECE[1:6], grain=.8, fall=1.2, streak=.5)
    for side in f.sides():
        for y in range(1, side.shape[0]):
            for x in range(side.shape[1]):
                if (x * 2 + y * 3 + (y // 3)) % 7 == 0:
                    side[y, x] = mix(side[y, x], FLEECE[0], .38)


def snowed(f, much=.6, side_depth=1):
    """Snow as it lies: in patches with soft edges, thin where the cloth shows, and a rim of it that hangs over the edge."""
    lie = riglib._smooth(f.rng, f.d, f.w, 3)
    for y in range(f.d):
        for x in range(f.w):
            thick = lie[y, x] * .5 + much + .35 * (.5 - y / f.d)
            f.top[y, x] = mix(f.top[y, x], f.pick(FROZEN[3:5]), min(1, max(0, thick)))
    for side in f.sides():
        lie = riglib._smooth(f.rng, 1, side.shape[1], 3)[0]
        for x in range(side.shape[1]):
            for y in range(min(side_depth, f.h)):
                side[y, x] = mix(side[y, x], f.pick(FROZEN[2:4]), min(.9, max(.15, .45 + lie[x] * .4 - y * .25)))


def pale_ice(f, see_through=False):
    f.material(FROZEN[1:5], grain=.7, fall=.9)
    f.speckle(FROZEN[5], .07)
    if see_through:
        f.alpha(170)


def icicle(f):
    f.material(FROZEN[2:], grain=.5, fall=-1.1).alpha(205)


def old_cane(first=0):
    def paint(f):
        for side, turn in ((f.front, 0), (f.right, 1), (f.back, 0), (f.left, 1), (f.top, 0), (f.bottom, 0)):
            for y in range(side.shape[0]):
                for x in range(side.shape[1]):
                    side[y, x] = C(f.pick(OLD_RED if (y + x + turn + first) // 3 % 2 else OLD_CREAM))
        f.speckle(FROZEN[3:], .10)
    return paint


def flat_cane(first=0):
    """The same cane lying down: the stripes go round it, so here they count along its length."""
    def paint(f):
        for name in f.NAMES:
            side = getattr(f, name)
            for y in range(side.shape[0]):
                for x in range(side.shape[1]):
                    along = x if name in ('right', 'left') else y
                    side[y, x] = C(f.pick(OLD_RED if (along + first) // 3 % 2 else OLD_CREAM))
        f.speckle(FROZEN[3:], .10)
    return paint


def crookback():
    """He has herded cane trees for so long that he has grown like them: straight below, bent over at the top, and the head hangs down in front. When the cold came he had the youngest one
    under his coat. It is still there."""
    r = Rig('crookback', 128, seed=733, visible=(4, 4))
    root = r.bone('root')
    for side, sx in (('r', -1), ('l', 1)):
        leg = root.bone(f'leg_{side}', (sx * 2.6, 11, 1.5))
        leg.cube((sx * 2.6 - 1.5, 3, 0), (3, 8, 3), lambda f: f.material(FELT, grain=.7, fall=.8), mirror=sx > 0, share='shin')
        leg.cube((sx * 2.6 - 2, 0, -2), (4, 3, 5), lambda f: (f.material(FELT[:4], grain=.6, fall=.6), f.frost(FROZEN[2:5], .5, depth=1)), mirror=sx > 0, share='boot')
    body = root.bone('body', (0, 11, 2))

    def skirt(f):
        fleece(f)
        f.front[:, 5:7] = [[f.pick(FLEECE[:2]) for _ in range(2)] for _ in range(f.h)]              # where it is buttoned, had it buttons
        f.rows(f.h - 4, f.h, FROZEN[1:4], jitter=0)
        for side in f.sides():
            for x in range(side.shape[1]):
                side[f.h - 4:f.h - 4 + int(f.rng.integers(0, 3)), x] = C(f.pick(FLEECE[1:4]))
        f.tatter(2)
        f.bottom[:] = 0
    body.cube((-6, 6, -3), (12, 14, 9), skirt)
    for k, (x, z, long) in enumerate(((-5.5, -2.6, 4), (-2.4, -2.8, 3), (3.4, -2.8, 4), (5.5, 1, 3), (5.4, 5, 4), (.6, 5.6, 3), (-3.6, 5.6, 4), (-5.6, 2.4, 3))):
        body.cube((x - .5, 7.4 - long, z - .5), (1, long, 1), icicle, share=f'icicle_{long}', inflate=-.1)

    back = body.bone('back', (0, 19, 2), (STOOP, 0, 0))

    def coat(f):
        fleece(f)
        snowed(f, .5, 3)
        for y in range(1, 10):                                                             # the coat stands open, and behind it is ice, and in the ice
            for x in range(3, 9):
                edge = x in (3, 8)
                f.front[y, x] = C(f.pick(FLEECE[:2])) if edge else (*C(f.pick(FROZEN[1:4]))[:3], 120)
    young = back.bone('young', (0, 20, -1))                                                 # what he carries
    young.cube((-3, 21, .6), (6, 10.0, 1), lambda f: f.material(HOLLOW, grain=.6))

    def sprout(f):
        for side in f.sides():
            for y in range(side.shape[0]):
                side[y, :] = C(RED[2] if (y // 1) % 3 == 0 else CREAM[1])
        f.top[:] = f.bottom[:] = C(CREAM[1])
        f.glow_all()
    young.cube((.6, 22, -1.6), (1, 6, 1), sprout)
    young.cube((-1.4, 28, -1.6), (3, 1, 1), sprout)
    young.cube((-1.4, 26, -1.6), (1, 2, 1), sprout)
    back.bone('coat', (0, 19, 2)).cube((-6, 18, -3), (12, 14, 8), coat)                       # after what is inside: whatever one looks through has to be drawn last
    hump = back.bone('hump', (0, 27, 5))
    hump.cube((-5, 22, 4.5), (10, 9, 4), lambda f: (fleece(f), snowed(f, .9, 3), spread(f)))
    for k, (x, y, long, rx) in enumerate(((-3.5, 29.6, 4, -62), (-.4, 30.4, 6, -50), (2.8, 29.4, 4, -66), (-1.8, 25.6, 5, -84), (2, 25, 4, -92))):                 # rime grows against the wind
        spur = hump.bone(f'spur_{k}', (x, y, 8), (rx + 20, 0, (-10, 4, 12, -6, 9)[k]))
        spur.cube((x - .5, y, 7.5), (1, long, 1), icicle, share=f'spur_{long}', inflate=.12)

    head = back.bone('head', (0, 32, 0), (13 - STOOP, 0, 0))

    def hood(f):
        f.material(FELT[1:], grain=.7, fall=.9)
        f.front[1:, 1:-1] = [[f.pick(HOLLOW) for _ in range(f.w - 2)] for _ in range(f.h - 1)]
        f.stamp('front', 2, 3, ['e.e'], dict(e='#9fb7ae'), glow='e')
        f.stamp('front', 1, 6, ['i...i', 'iiiii'], dict(i=FROZEN[3]))
        f.bottom[:] = [[f.pick(HOLLOW) for _ in range(f.w)] for _ in range(f.d)]
    head.cube((-3.5, 27, -7.5), (7, 8, 7), hood)
    beard = head.bone('beard', (0, 28, -7))
    for k, (x, z, long) in enumerate(((-2.9, -6.9, 3), (-1.7, -7.3, 2), (2.7, -6.8, 4), (-2.8, -5.2, 2), (2.7, -4.6, 3))):
        beard.cube((x - .5, 28 - long, z - .5), (1, long, 1), icicle, share=f'beard_{long}', inflate=.1)
    hat = head.bone('hat', (0, 35, -4), (-3, 0, 4))

    hat.cube((-7.5, 34.4, -11.5), (15, 1, 14), lambda f: (f.material(FELT, grain=.7, fall=.4), snowed(f, .62)))
    hat.cube((-4, 35.3, -8), (8, 3, 8), lambda f: (f.material(FELT[1:], grain=.7, fall=.9), snowed(f, .8, 2)))
    hat.cube((-3, 38.2, -6), (6, 2, 6), lambda f: (f.material(FELT[1:], grain=.7, fall=.6), snowed(f, .85)))
    for k, (x, z, long) in enumerate(((-6.4, -11, 3), (-3.8, -11, 2), (4.6, -11, 3), (7, -7.4, 2), (7, -1.6, 3), (-7, -4.6, 3), (-7, .4, 2))):
        hat.cube((x - .5, 34.5 - long, z - .5), (1, long, 1), icicle, share=f'drop_{long}', inflate=-.1)

    def sleeve(f):
        fleece(f)
        f.rows(f.h - 2, f.h, FROZEN[1:4])
    for side, sx, held in (('r', -1, REACH - STOOP), ('l', 1, -12 - STOOP)):
        arm = back.bone(f'arm_{side}', (sx * 7.6, 30, 1), (held, 0, 0))
        arm.cube((sx * 7.6 - 2, 21, -1), (4, 11, 4), sleeve, mirror=sx > 0, share='sleeve', inflate=.05)
        arm.cube((sx * 7.6 - 1.5, 17, -.5), (3, 4, 3), pale_ice, mirror=sx > 0, share='hand')
        arm.cube((sx * 7.6 - 2, 17, -.9 - .6), (4, 1, 1), pale_ice, mirror=sx > 0, share='fingers')
        for k, (x, long) in enumerate(((-1.6, 3), (.2, 4), (1.6, 2))):
            arm.cube((sx * 7.6 + x - .5, 21.2 - long, 2.3), (1, long, 1), icicle, share=f'cuff_{long}', inflate=-.12)
    crook = r.by_name['arm_r'].bone('crook', (-7.6, 19, 1), (-REACH, 0, 0))
    giant_crook(crook, -7.6, 19 - GRIP, 1)
    moves_of_the_shepherd(r)
    return r


GRIP = 19                                                                                 # how far from its lower end he holds it


def spread(f):
    """Snow has settled on what is the upper side of a back bent like that."""
    lie = riglib._smooth(f.rng, f.h, f.w, 3)
    for y in range(f.h):
        for x in range(f.w):
            f.back[y, x] = mix(f.back[y, x], f.pick(FROZEN[3:5]), min(.95, max(0, 1 - y / 6 + lie[y, x] * .4)))
    f.bottom[:] = [[f.pick(FLEECE[2:4]) for _ in range(f.w)] for _ in range(f.d)]


def giant_crook(bone, x, y, z):
    """Upright, its foot at y, the hook to the front. It was a cane tree once. It fell in a storm, and he could not leave it lying there."""
    bone.cube((x - 1, y, z - 1), (2, 21, 2), old_cane(), share='shaft_low')
    bone.cube((x - 1, y + 21, z - 1), (2, 21, 2), old_cane(21), share='shaft_high')
    bone.cube((x - 1, y + 42, z - 11), (2, 2, 12), flat_cane(), share='bow')
    bone.cube((x - 1, y + 35, z - 11), (2, 7, 2), old_cane(1), share='hook')
    bone.cube((x - 1.5, y + 28, z - 1.5), (3, 6, 3), lambda f: pale_ice(f, True), share='collar')
    bone.cube((x - 1.5, y + 39, z - 1.5), (3, 4, 3), lambda f: pale_ice(f, True), share='knee')
    for k, (dz, long) in enumerate(((-3, 3), (-5.4, 5), (-7.6, 2))):
        bone.cube((x - .5, y + 42.2 - long, z + dz - .5), (1, long, 1), icicle, share=f'hang_{long}', inflate=-.1)


def moves_of_the_shepherd(r):
    """Everything is added to how he stands: back bent by STOOP, the right arm held out, the crook upright."""
    def act(name, long, loop='hold_on_last_frame', armed=True):
        a = r.anim(name, long, loop)
        return hold(a, 'crook', WHOLE if armed else NONE)

    a = act('misc.idle', 5.0, True)
    a.wave('back', (1.6, 0, 0)).wave('head', (2, 0, 0), phase=.1).wave('beard', (3, 0, 1), phase=.2).wave('arm_r', (-1.6, 0, 0)).wave('arm_l', (3, 0, 0), phase=.15)

    # the foot of the crook into somebody's ribs: an ordinary day's work
    a = act('attack.jab', .5)
    a.rot('back', (0, NONE), (.14, (-8, 12, 0)), (.24, (12, -14, 0)), (.5, NONE))
    a.rot('arm_r', (0, NONE), (.14, (26, 0, 0)), (.24, (-34, 0, 0)), (.5, NONE)).rot('crook', (0, NONE), (.14, (-50, 0, 0)), (.24, (-34, 0, 0)), (.5, NONE))

    # he straightens up as far as he can. The crook goes round over his head, slowly and then not slowly, and then it is gone
    a = act('attack.throw', 1.7)
    a.rot('back', (0, NONE), (.3, (-22, 0, 0)), (1.12, (-27, 0, 0)), (1.24, (-30, 0, 0)), (1.36, (13, 0, 0)), (1.5, (15, 0, 0)), (1.7, (4, 0, 0)))
    a.rot('head', (0, NONE), (.3, (16, 0, 0)), (1.24, (20, 0, 0)), (1.36, (-12, 0, 0)), (1.7, (-4, 0, 0)))
    a.rot('body', (0, NONE), (.3, (0, 10, 0)), (.6, (0, -6, 0)), (.9, (0, 10, 0)), (1.2, (0, 18, 0)), (1.36, (0, -14, 0)), (1.7, NONE))
    a.rot('arm_r', (0, NONE), (.32, (-112, 0, 0)), (.6, (-106, 0, 8)), (.85, (-112, 0, -4)), (1.05, (-106, 0, 8)), (1.22, (-128, 0, 0)), (1.34, (-18, 0, 0)), (1.5, (6, 0, 0)), (1.7, (-6, 0, 0)))
    a.rot('arm_l', (0, NONE), (.32, (-30, 0, -14)), (1.22, (-52, 0, -10)), (1.36, (40, 0, -20)), (1.7, (-10, 0, 0)))
    a.rot('crook', (0, NONE), (.32, (45, 0, 0)), (.75, (45, 230, 0)), (1.0, (45, 520, 0)), (1.22, (45, 720, 0)), (1.29, (45, 720, 0)), (1.7, (45, 720, 0)))
    a.scale('crook', (0, WHOLE), (1.29, WHOLE), (1.3, NONE), (1.7, NONE)).wave('beard', (9, 0, 4), cycles=3, steps=6)

    # hand over hand. There is no hurry: nobody has ever got away from him, they were trees
    a = act('misc.haul', 1.2, True, armed=False)
    a.wave('back', (7, 0, 0), base=(-12, 0, 0), cycles=2, steps=8).wave('body', (0, 7, 0), phase=.1).wave('head', (-5, 0, 0), base=(4, 0, 0), cycles=2, phase=.05, steps=8)
    a.wave('arm_r', (27, 0, 0), base=(8, 0, 0), phase=0).wave('arm_l', (27, 0, 0), base=(-34, 0, 0), phase=.5).wave('beard', (6, 0, 3), cycles=2, steps=8)

    # it is stuck, and he has only the end of the rope. Three times; at the third it comes, and he goes the other way
    a = act('misc.stuck', 3.6, armed=False)
    lean, arms, other = [(0, (4, 0, 0))], [(0, (-6, 0, 0))], [(0, (-10, 0, 0))]
    for t, how in ((.5, .7), (1.3, 1), (2.2, 1.5)):
        lean += [(t, (8, 0, 0)), (t + .22, (-15 * how, 0, 0)), (t + .4, (-13 * how, 0, 0)), (t + .55, (6, 0, 0))]
        arms += [(t, (-18, 0, 0)), (t + .22, (24 * how, 0, 0)), (t + .4, (22 * how, 0, 0)), (t + .55, (-14, 0, 0))]
        other += [(t, (-40, 0, 0)), (t + .22, (2 * how, 0, 0)), (t + .4, (0, 0, 0)), (t + .55, (-36, 0, 0))]
    lean[-1], arms[-1], other[-1] = (2.7, (-34, 0, 0)), (2.7, (52, 0, 10)), (2.7, (30, 0, -26))
    a.rot('back', *lean, (2.95, (-30, 0, 0)), (3.3, (4, 0, 0)), (3.6, NONE)).rot('arm_r', *arms, (3.0, (46, 0, 8)), (3.6, NONE)).rot('arm_l', *other, (3.0, (24, 0, -20)), (3.6, NONE))
    a.rot('body', (0, NONE), (2.6, NONE), (2.76, (-13, 0, 0)), (2.95, (-10, 0, 0)), (3.3, NONE), (3.6, NONE)).pos('body', (0, NONE), (2.6, NONE), (2.8, (0, -1, 2.5)), (3.3, NONE), (3.6, NONE))
    a.rot('leg_r', (0, NONE), (2.6, NONE), (2.76, (22, 0, 0)), (3.3, NONE), (3.6, NONE))
    a.rot('head', (0, NONE), (1.0, (-10, 0, 0)), (1.3, NONE), (1.9, (-10, 0, 0)), (2.2, NONE), (2.7, (22, 0, 0)), (3.6, NONE))

    # what he has fetched he taps on the head, as he did with every tree: that one is counted
    a = act('attack.count', .9)
    a.rot('back', (0, NONE), (.36, (-26, 0, 0)), (.42, (-26, 0, 0)), (.54, (12, 0, 0)), (.66, (11, 0, 0)), (.9, NONE))
    a.rot('arm_r', (0, NONE), (.36, (-74, 0, 0)), (.42, (-78, 0, 0)), (.54, (-14, 0, 0)), (.66, (-12, 0, 0)), (.9, NONE))
    a.rot('arm_l', (0, NONE), (.36, (-96, 0, 0)), (.42, (-100, 0, 0)), (.54, (-38, 0, 0)), (.9, NONE))
    a.rot('crook', (0, NONE), (.36, (16, 0, 0)), (.42, (12, 0, 0)), (.54, (86, 0, 0)), (.66, (84, 0, 0)), (.9, NONE))


def hold(a, bone, size):
    """The same size from beginning to end."""
    return a.scale(bone, (0, size), (a.length, size))


def flung_crook():
    """On its way, flat over the ground with the hook ahead, and the rope behind it as long as it has to be."""
    r = Rig('flung_crook', 128, seed=739, visible=(5, 1))
    root = r.bone('root')
    flat = root.bone('crook', (0, 2, 0))
    flat.cube((-1, 1, -10), (2, 2, 21), flat_cane(), share='shaft_a')
    flat.cube((-1, 1, 11), (2, 2, 21), flat_cane(21), share='shaft_b')
    flat.cube((-10, 1, -12), (11, 2, 2), old_cane(), share='bow')
    flat.cube((-10, 1, -10), (2, 2, 6), flat_cane(1), share='hook')
    flat.cube((-1.5, .5, -13), (3, 3, 4), lambda f: pale_ice(f, True), share='knee')
    flat.cube((-1.5, .5, 1), (3, 3, 6), lambda f: pale_ice(f, True), share='collar')
    rope = root.bone('rope', (0, 2, 31))                                                    # one block of it. It is drawn as long as the way to his hands is
    rope.cube((-.5, 1.5, 31), (1, 1, 16), lambda f: f.material(FLEECE[3:], grain=.9, fall=.5), inflate=-.1)
    a = r.anim('misc.idle', 1.0, True)
    a.rot('root', (0, NONE), (1, NONE))
    return r


THINGS = {'flung_crook': flung_crook}
def youngest():
    """What he had under his coat. It is a sprout like any other, and it still grows."""
    key, pool = 'item.frostbound.the_youngest', drop('candy_cane_sprout', 1, 1, chance=.08)
    pool['entries'][0]['modifier'] = [{'type': 'minecraft:set_name', 'target': 'item_name', 'name': {'translate': key}},
                                      {'type': 'minecraft:set_lore', 'mode': 'append', 'lore': [{'translate': key + '.lore', 'color': 'gray', 'italic': True}]}]
    return pool


BLANK = '................'
CREATURES = {
    'cane_crane': dict(
        name='Cane Crane', rig=cane_crane,
        voice={'ambient': ('Cane Crane clatters', loan('entity.parrot.ambient', .6, .55)), 'hurt': ('Cane Crane hurts', loan('entity.parrot.hurt', .8, .6)), 'death': ('Cane Crane dies', loan('entity.parrot.death', .8, .6))},
        sounds={'tug': ('Something is stuck', loan('block.honey_block.step', 1, .7)), 'plop': ('Something comes unstuck', loan('block.honey_block.break', 1, 1.3))},
        loot=[drop('minecraft:feather', 0, 2), drop('minecraft:chicken', 1, 1), drop('peppermint_bark', 0, 1)],
        egg=('#eae0da', [('#d9ccc6', 6), ('#f8f4f0', 5)], ([
            '................', '......rr........', '......rr........', '................', '.....k..........', '.....rcrcrcr....', '...........c....', '...........r....', '................',
            '................', '................', '......r..c......', '......c..r......', '......r..c......', '................', '................'], dict(r=RED[1], c=CREAM[1], k='#241a1c')))),
    'crookback': dict(
        name='Crookback', rig=crookback,
        voice={'ambient': ('Crookback mutters', loan('entity.bogged.ambient', .7, .55)), 'hurt': ('Crookback groans', loan('entity.husk.hurt', .7, .6), loan('block.glass.hit', .5, .8)),
                'death': ('Crookback has counted enough', loan('entity.husk.death', .8, .5))},
        sounds={'swing': ('A crook is swung', loan('entity.player.attack.sweep', .8, .6)), 'throw': ('A crook is thrown', loan('item.trident.throw', 1, .7)),
                'hook': ('A crook catches', loan('item.lead.tied', 1, .7), loan('item.trident.hit', .5, .8)),
                'haul': ('Rope is hauled in', loan('entity.fishing_bobber.retrieve', .7, .6)), 'scrape': ('Somebody is dragged', loan('entity.breeze.slide', .5, .8)),
                'count': ('Crookback counts', loan('entity.zombie.attack_wooden_door', .5, .7)),
                'stuck': ('A crook sticks fast', loan('item.trident.hit_ground', 1, .7)), 'tug': ('Crookback tugs', loan('entity.creaking.sway', 1, .8), loan('item.lead.tied', .6, .6)),
                'loose': ('A crook comes loose', loan('item.lead.break', .9, .9))},
        loot=[drop('candy_stick', 0, 2), drop('peppermint_bark', 0, 1), youngest()],
        egg=('#5e554c', [('#857a6e', 6), ('#463e3a', 5)], ([
            BLANK, '.....hhhhh......', '....hssssh......', '..hhhhhhhhhhh...', '....ddddd...c...', '....deded...r...', '....ddddd...c...', '.....i.i....r...', '............c...', '............r...',
            '.....cr.........', '.....r..........',
            '.....c..........', '...ii..i.ii.....', BLANK, BLANK], dict(h='#463e3a', s='#bccac3', d='#0d0f10', e='#9fb7ae', i='#93a8a1', r=OLD_RED[1], c=OLD_CREAM[1]))),
        spawns=(60, 1, 1), fear=10),
}
ITEMS = {}
WORDS = {'entity.frostbound.flung_crook': 'Flung Crook', 'item.frostbound.the_youngest': 'The Youngest', 'item.frostbound.the_youngest.lore': 'He had it under his coat'}
SEEN = dict(id='one_leg', title='One Leg', text='Watch a Cane Crane find out that syrup is colder than it looks', icon='cherry_syrup_ice')
TESTS = {'wild_candycane_crane': 900, 'wild_candycane_crane_no_way': 200, 'wild_candycane_crook_catches': 400, 'wild_candycane_crook_sticks': 400, 'wild_candycane_crook_misses': 400, 'wild_candycane_crook_let_go': 400,
         'wild_candycane_crook_dies': 400, 'wild_candycane_crook_ledge': 400}


def make():
    for rig in THINGS.values():
        rig().bake().export(ASSETS)
