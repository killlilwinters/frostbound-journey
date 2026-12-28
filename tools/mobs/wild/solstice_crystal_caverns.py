"""solstice_crystal_caverns: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py.

The Geode Tortoise carries a whole crystal garden on its back and shows it to nobody but itself. The Prism is what hung in the middle of the great chandelier."""
from wildkit import *

LAND = 'solstice_crystal_caverns'
BLOCKS = f'{ASSETS}/textures/block'
KINDS = ('gold', 'ruby', 'emerald', 'ice')


def still(a, bone, *keys, channel='rot'):
    """Keys for something that is to stay as it is until the end of the act."""
    last = keys[-1]
    return getattr(a, channel)(bone, *keys, *([(a.length, last[1])] if last[0] < a.length else []))


# --------------------------------------------------------------------------------------------------- geode tortoise
ROCK = ramp('#3f434e', '#50555f', '#626772', '#757a83', n=7)
MOSS = ramp('#2f6660', '#3d7f73', '#569787', n=5)
SKIN = ramp('#5a5f52', '#6e7362', '#858a74', '#9b9f87', '#b0b299', n=7)


def geode_tortoise(kind='gold'):
    r = Rig('geode_tortoise', 64, seed=457)
    crystal = np.array(Image.open(f'{BLOCKS}/{kind}_solstice_crystal_block.png').convert('RGBA'))[:16, :16]           # the very crystal of the caverns, not one like it
    root = r.bone('root')
    body = root.bone('body', (0, 4, 0))

    def gem(f):
        """A piece out of the block, and lighter toward the point."""
        y0, x0 = f.rng.integers(0, 16, 2)
        for name in f.NAMES:
            a = getattr(f, name)
            for y in range(a.shape[0]):
                for x in range(a.shape[1]):
                    c = crystal[(y + y0) % 16, (x + x0 + 5 * f.NAMES.index(name)) % 16]
                    up = 0 if name in ('top', 'bottom') else .14 * (1 - y / max(1, a.shape[0] - 1))
                    a[y, x] = C(mix(c, '#fff6e2', up))
        f.glow_all()

    def stone(f):
        """Rough outside, like everything that is worth breaking open. The moss of the caves has got on to it."""
        f.material(ROCK, grain=1.25, fall=1.5)
        h, w = f.top.shape[:2]
        if h * w > 40:
            soft = riglib._smooth(f.rng, h, w, 4)
            for y in range(h):
                for x in range(w):
                    k = soft[y, x] + f.rng.normal(0, .25)
                    if k > .15:
                        f.top[y, x] = C(mix(f.top[y, x], f.pick(MOSS), float(np.clip(.35 + k * .5, 0, .92))))

    def lined(f):
        """Rock, and inside a coat of small crystals: only what is seen when it is open."""
        stone(f)

    # the lower half, a bowl
    body.cube((-7, 3, -7), (14, 4, 15), stone)
    body.cube((-6, 2, -6), (12, 2, 13), lambda f: f.material(ramp('#8a8470', '#a19a83', '#b5ae97', n=5), grain=.8, fall=.8))

    def bed(f):
        f.flat('#000000')
        gem(f)
        for y in range(f.d):                                                               # darker toward the wall
            for x in range(f.w):
                edge = min(x, f.w - 1 - x, y, f.d - 1 - y)
                if edge < 2:
                    f.top[y, x] = C(mix(f.top[y, x], ROCK[1], .55 - .25 * edge))
                    f.lit['top'][y, x] = False
    body.cube((-6, 6.2, -6), (12, 1, 13), bed)
    garden = body.bone('garden', (0, 7, 0))
    for k, (x, z, w, h, tx, tz) in enumerate(((-1.6, .6, 3, 4, 4, -6), (1.8, -1.8, 2, 4, -8, 16), (-3.8, -2.6, 2, 4, -10, -18), (2.6, 2.8, 2, 4, 14, 12), (-3.4, 3.8, 2, 3, 18, -14), (.2, -4.4, 1, 3, -22, 4), (4.4, .6, 1, 3, 4, 26), (-.2, 4.8, 1, 3, 24, 2))):
        one = garden.bone(f'gem_{k}', (x, 6.6, z), (tx, 0, tz))
        one.cube((x - w / 2, 6.4, z - w / 2), (w, h, w), gem)
        if w > 1:
            one.cube((x - w / 2 + .5, 6.4 + h, z - w / 2 + .5), (w - 1, 1, w - 1), gem)
        if w > 2:
            one.cube((x - .5, 7.4 + h, z - .5), (1, 1, 1), gem)
    # the upper half, a lid with its hinge at the back
    lid = body.bone('lid', (0, 7, 8))
    lid.cube((-7, 7, -7), (14, 3, 15), stone, inflate=.02)
    lid.cube((-6, 10, -6), (12, 2, 12), stone)
    lid.cube((-4, 12, -4), (8, 1, 8), stone)
    lid.bone('lining', (0, 7, 8)).cube((-6, 6.7, -6), (12, 1, 13), lambda f: (gem(f), [f.lit['bottom'].__setitem__((y, x), min(x, 11 - x, y, 12 - y) > 1) for y in range(13) for x in range(12)]))

    head = body.bone('neck', (0, 5, -6))
    head.cube((-1.5, 3.6, -10), (3, 3, 5), lambda f: f.material(SKIN[:5], grain=.8, fall=1))
    skull = head.bone('head', (0, 5.4, -9))

    def face(f):
        f.material(SKIN[1:], grain=.8, fall=1.2)
        for side, x in ((f.right, 3), (f.left, 1)):
            side[1, x] = C('#1f211d')
            side[0, x] = C(SKIN[6])
        for x in range(1, f.w - 1):                                                        # an old mouth, drawn down at both ends
            f.front[2, x] = C(mix(f.front[2, x], SKIN[0], .55))
        f.front[3, 0] = f.front[3, f.w - 1] = C(mix(SKIN[1], SKIN[0], .5))
    skull.cube((-2, 3.6, -13.6), (4, 4, 5), face)
    skull.cube((-1.5, 3.2, -14.2), (3, 2, 1), lambda f: f.material(SKIN[2:6], grain=.6))
    for name, x, z in (('leg_fr', -5, -5), ('leg_fl', 5, -5), ('leg_hr', -5, 5.6), ('leg_hl', 5, 5.6)):
        root.bone(name, (x, 4, z)).cube((x - 1.5, 0, z - 1.5), (3, 5, 3), lambda f: f.material(SKIN[:5], grain=1, fall=1.4).stamp('front', 0, 4, ['n.n'], dict(n=SKIN[6])), share='leg', mirror=x > 0)
    body.bone('tail', (0, 3.6, 7.6), (-16, 0, 0)).cube((-1, 2.6, 7.4), (2, 2, 3), lambda f: f.material(SKIN[:5], grain=.8))

    none = (0, 0, 0)
    LEGS = ('leg_fr', 'leg_fl', 'leg_hr', 'leg_hl')
    a = r.anim('misc.idle', 6.0, True)
    a.wave('neck', (2.5, 0, 0), phase=.1).wave('head', (-2, 7, 0), phase=.3).wave('tail', (0, 12, 0), cycles=2).wave('lid', (-.5, 0, 0), base=(-.5, 0, 0), cycles=2, phase=.6)

    def feet(a, bones, start, end, step=.36, high=22):
        for i, leg in enumerate(bones):
            keys, t, up = [(0, none), (start, none)], start + step / 2 * (i % 2), True
            while t < end - step / 2:
                keys.append((t + step / 2, (-high if up else 0, 0, 0)))
                up, t = not up, t + step / 2
            still(a, leg, *sorted(dict(keys + [(end, none)]).items()))
    a = r.anim('misc.gaze', 2.2, 'hold_on_last_frame')                                     # there is somebody in the ice. A handsome somebody
    still(a, 'neck', (0, none), (.5, (26, 0, 0)), (1.9, (28, 0, 0)), (2.2, (20, 0, 0)))
    still(a, 'head', (0, none), (.55, (30, 0, 0)), (.85, (30, 0, 0)), (1.05, (30, 0, 20)), (1.4, (30, 0, 20)), (1.6, (30, 0, -18)), (1.95, (30, 0, -18)), (2.2, (24, 0, 0)))
    a.pos('neck', (0, none), (.5, (0, 0, -1.6)), (2.2, (0, 0, -1.2)))
    still(a, 'tail', (0, none), (1.3, none), (1.5, (0, 24, 0)), (1.7, (0, -24, 0)), (1.9, (0, 24, 0)), (2.2, none))
    a = r.anim('misc.open', 2.4, 'hold_on_last_frame')                                     # it looks round first. Then the lid, slowly, for it is heavy and it is worth waiting for
    still(a, 'neck', (0, (20, 0, 0)), (.5, (-14, 0, 0)), (1.15, (-14, 0, 0)), (1.5, (4, 0, 0)), (2.0, (-22, 0, 0)), (2.4, (-20, 0, 0)))
    a.pos('neck', (0, (0, 0, -1.2)), (.5, none), (2.4, none))
    still(a, 'head', (0, (24, 0, 0)), (.42, (10, 0, 0)), (.72, (8, 34, 0)), (.86, (8, 34, 0)), (1.12, (8, -34, 0)), (1.25, (8, -34, 0)), (1.48, (10, 0, 0)), (2.1, (10, 0, 0)), (2.4, (6, 0, 0)))
    still(a, 'lid', (0, none), (1.35, none), (1.48, (1.5, 0, 0)), (1.6, (-9, 0, 0)), (1.72, (-7, 0, 0)), (2.15, (-72, 0, 0)), (2.26, (-66, 0, 0)), (2.4, (-68, 0, 0)))
    a.pos('body', (0, none), (1.35, none), (1.48, (0, -.9, 0)), (1.8, (0, .5, 0)), (2.4, (0, .4, 0)))
    still(a, 'tail', (0, none), (1.4, none), (1.6, (24, 0, 0)), (2.0, (-10, 0, 0)), (2.4, none))
    a = r.anim('misc.pose', 3.0, 'hold_on_last_frame')                                     # from the left. From the right. Yes
    still(a, 'root', (0, none), (.2, none), (.9, (0, 42, 0)), (1.35, (0, 42, 0)), (2.3, (0, -40, 0)), (2.65, (0, -40, 0)), (3.0, (0, -34, 0)))
    still(a, 'lid', (0, (-68, 0, 0)), (.55, (-62, 0, 0)), (.95, (-70, 0, 0)), (1.8, (-60, 0, 0)), (2.35, (-71, 0, 0)), (2.7, (-64, 0, 0)), (2.85, (-58, 0, 0)), (3.0, (-46, 0, 0)))
    still(a, 'neck', (0, (-20, 0, 0)), (.9, (-26, 0, 0)), (1.35, (-26, 0, 0)), (1.8, (-12, 0, 0)), (2.3, (-28, 0, 0)), (3.0, (-26, 0, 0)))
    still(a, 'head', (0, (6, 0, 0)), (.9, (30, -44, 0)), (1.15, (34, -44, 12)), (1.4, (30, -44, 0)), (2.3, (30, 44, 0)), (2.5, (34, 44, -12)), (3.0, (30, 40, 0)))
    a.pos('body', (0, (0, .4, 0)), (3.0, (0, .4, 0)))
    feet(a, LEGS, .2, .92), feet(a, (), 0, 0)
    for i, leg in enumerate(LEGS):                                                         # and round again for the other side
        first = a.tracks[leg]['rotation']
        again = [(1.4 + .18 * (i % 2) + .18 * k, (-22 if k % 2 else 0, 0, 0)) for k in range(5)]
        a.rot(leg, *[k for k in first if k[0] < 1.3], *again, (2.4, none), (3.0, none))
    a = r.anim('misc.clap', .6, 'hold_on_last_frame')                                      # it was heavier than it thought. It jumps, draws everything in while it is in the air, and what comes down is a stone on ice
    still(a, 'root', (0, (0, -34, 0)), (.6, (0, -34, 0)))
    still(a, 'lid', (0, (-46, 0, 0)), (.16, none), (.26, (-13, 0, 0)), (.36, none), (.44, (-4, 0, 0)), (.52, none))
    a.pos('body', (0, (0, .4, 0)), (.16, (0, -1.4, 0)), (.3, (0, 2.6, 0)), (.46, (0, -4, 0)), (.53, (0, -3.4, 0)), (.6, (0, -4, 0)))
    TUCK = {'leg_fr': (2, 1.6, 2.4), 'leg_fl': (-2, 1.6, 2.4), 'leg_hr': (2, 1.6, -2.4), 'leg_hl': (-2, 1.6, -2.4)}
    for leg, to in TUCK.items():
        a.pos(leg, (0, none), (.16, none), (.3, (0, 2, 0)), (.42, to), (.6, to))
        a.scale(leg, (0, (1, 1, 1)), (.28, (1, 1, 1)), (.44, (.8, .3, .8)), (.6, (.8, .3, .8)))
    still(a, 'neck', (0, (-26, 0, 0)), (.16, (-30, 0, 0)), (.3, none))
    still(a, 'head', (0, (30, 40, 0)), (.16, (0, 0, 0)))
    a.pos('neck', (0, none), (.18, none), (.32, (0, 0, 8.4)), (.6, (0, 0, 8.4)))
    still(a, 'tail', (0, none), (.2, (30, 0, 0)))
    a.pos('tail', (0, none), (.2, none), (.34, (0, 0, -3)), (.6, (0, 0, -3)))
    down = {'body': (0, -4, 0), 'neck': (0, 0, 8.4), 'tail': (0, 0, -3), **TUCK}
    a = r.anim('misc.slide', 2.2, 'hold_on_last_frame')                                    # frightened, it draws everything in. On ice that has consequences
    still(a, 'root', (0, (0, -34, 0)), (.1, (-5, -34, 3)), (.3, (3, -31, -4)), (.6, (-2, -24, 2)), (1.0, (0, -12, -1)), (1.8, none))         # it rocks before it goes. What turns as it slides is the creature itself, not its picture
    still(a, 'tail', (0, (30, 0, 0)), (2.2, (30, 0, 0)))
    still(a, 'lid', (0, none), (.12, (-3, 0, 0)), (.24, none), (.5, (-1.5, 0, 0)), (.62, none))
    for bone, to in down.items():
        a.pos(bone, (0, to), (2.2, to))
        if bone.startswith('leg'):
            a.scale(bone, (0, (.8, .3, .8)), (2.2, (.8, .3, .8)))
    a = r.anim('misc.peek', 3.4, 'hold_on_last_frame')                                     # where is this? The nose first, then the eyes, and the feet when it is sure
    a.pos('neck', (0, down['neck']), (.45, down['neck']), (.75, (0, 0, 5.6)), (1.0, (0, 0, 5.8)), (1.4, (0, 0, 3.0)), (2.3, (0, 0, 3.2)), (2.6, none), (3.4, none))
    still(a, 'neck', (0, none), (.45, none), (.75, (4, 0, 0)), (1.4, none), (2.6, (-8, 0, 0)), (3.0, (-5, 0, 0)), (3.4, none))
    still(a, 'head', (0, none), (.75, none), (.86, (4, 0, 0)), (.98, none), (1.4, none), (1.65, (0, 38, 0)), (1.85, (0, 38, 0)), (2.15, (0, -38, 0)), (2.35, (0, -38, 0)), (2.65, none), (3.0, (-8, 0, 0)), (3.4, none))
    still(a, 'lid', (0, none), (.4, none), (.75, (-4, 0, 0)), (1.0, (-3, 0, 0)), (1.4, (-5, 0, 0)), (2.4, (-3, 0, 0)), (2.7, none))
    a.pos('body', (0, down['body']), (2.35, down['body']), (2.72, (0, .6, 0)), (2.92, none), (3.4, none))
    still(a, 'body', (0, none), (2.35, none), (2.5, (0, 0, 3)), (2.68, (0, 0, -2)), (2.9, none))
    still(a, 'tail', (0, (30, 0, 0)), (2.4, (30, 0, 0)), (2.7, none), (2.9, (0, 20, 0)), (3.05, (0, -20, 0)), (3.2, (0, 12, 0)), (3.4, none))
    a.pos('tail', (0, down['tail']), (2.35, down['tail']), (2.6, none), (3.4, none))
    for i, leg in enumerate(LEGS):
        a.pos(leg, (0, TUCK[leg]), (2.25 + .07 * i, TUCK[leg]), (2.6 + .07 * i, none), (3.4, none))
        a.scale(leg, (0, (.8, .3, .8)), (2.25 + .07 * i, (.8, .3, .8)), (2.6 + .07 * i, (1, 1, 1)), (3.4, (1, 1, 1)))
    return r


# --------------------------------------------------------------------------------------------------------- prism
CLEAR = ramp('#4f6f88', '#7494aa', '#9cb9c9', '#c4d9e1', '#e8f1f3', n=9)
BRASS = ramp('#6b5330', '#8a6d3d', '#a98a50', '#c4a869', n=6)
# what is left of the white light behind it. Three colors that have nothing to do with a flag
SPLIT = {'a': '#e3bd68', 'b': '#7fc79a', 'c': '#a98bd0'}


def clear(alpha=150, tint=None, much=.0, down=1.6):
    """Old clear ice: light collects at the edges and sinks into the middle, and there is a cloud in it."""
    def paint(f):
        for name in f.NAMES:
            a = getattr(f, name)
            h, w = a.shape[:2]
            if not h or not w:
                continue
            cloud = riglib._smooth(f.rng, h, w, 3)
            for y in range(h):
                for x in range(w):
                    edge = min(x, w - 1 - x, y, h - 1 - y)
                    v = 3.6 + (1.7 if edge == 0 else .5 if edge == 1 else 0) + cloud[y, x] * .9 + f.rng.normal(0, .3) + down * (.5 - y / max(1, h - 1)) * (name not in ('top', 'bottom'))
                    ink = C(CLEAR[int(np.clip(round(v), 0, 8))])
                    if tint:
                        ink = mix(ink, tint, much)
                    a[y, x] = (*ink[:3], int(np.clip(alpha + (46 if edge == 0 else 0) + cloud[y, x] * 12, 60, 246)))
    return paint


def plate(bone, x, y, z, letter):
    """One lens of the old chandelier, cut to a point above and below."""
    look = clear(158, SPLIT[letter], .42)
    bone.cube((x - 2.5, y - 4, z - .5), (5, 8, 1), look)
    for top in (True, False):
        bone.cube((x - 1.5, y + 4 if top else y - 6, z - .5), (3, 2, 1), look, inflate=-.02)
        bone.cube((x - .5, y + 6 if top else y - 7, z - .5), (1, 1, 1), look, inflate=-.04)


def prism():
    r = Rig('prism', 64, seed=461, visible=(3, 3))
    root = r.bone('root')
    body = root.bone('body', (0, 17, 0))
    core = body.bone('core', (0, 17, 0))
    core.bone('tilt', (0, 17, 0), (35.26, 0, 0)).bone('cut', (0, 17, 0), (0, 0, 45)).cube((-4, 13, -4), (8, 8, 8), clear(134))
    body.bone('hollow', (0, 17, 0)).cube((-2.5, 14.5, -2.5), (5, 5, 5), lambda f: f.material(ramp('#1d2833', '#2a3947', '#3a4c5c', n=5), grain=.7, fall=1))     # where the light was
    heart = body.bone('heart', (0, 17, 0))
    heart.cube((-3, 14, -3), (6, 6, 6), lambda f: f.material(ramp('#c9dcdf', '#f3f7f0', n=4), grain=.6).glow_all())
    orbit = body.bone('orbit', (0, 17, 0))
    for k, letter in enumerate('abc'):
        arm = orbit.bone(f'arm_{letter}', (0, 17, 0), (0, 120 * k, 0))
        plate(arm.bone(f'facet_{letter}', (0, 17, -9), (-9, 0, 0)), 0, 17, -9, letter)
    # it used to hang from something
    cap = body.bone('cap', (0, 24, 0))
    cap.cube((-2, 22.4, -2), (4, 2, 4), lambda f: f.material(BRASS, grain=.8, fall=1))
    cap.cube((-1.5, 24.2, -.5), (3, 3, 1), lambda f: f.material(BRASS[1:], grain=.6).stamp('front', 1, 1, ['-'], {}).stamp('back', 1, 1, ['-'], {}))
    link = cap
    for k, (y, turn) in enumerate(((26.4, 62), (29.2, 74), (32, 36))):                      # and the chain it hung on, which has not held
        link = link.bone(f'link_{k}', (0, y, 0), (0, 0, turn))
        flat = k % 2 == 0
        link.cube((-.5 if flat else -1, y - .4, -1 if flat else -.5), (1 if flat else 2, 3, 2 if flat else 1), lambda f: f.material(BRASS[:5], grain=.9), inflate=-.12)
    link = body                                                                            # icicles. The one in the middle can strike
    for k, (w, h, y, sway) in enumerate(((3, 4, 7.4, 0), (2, 4, 3.6, 5), (1, 4, -.2, 6))):
        link = link.bone(f'tail_{k}', (0, y + h, 0), (sway, 30 * (k > 0), 0))
        link.cube((-w / 2, y, -w / 2), (w, h, w), clear(166 + 8 * k, down=3), inflate=-.03 * k)
    for k, (x, z, w, h, top, lean, side) in enumerate(((-3.4, .8, 2, 4, 14, 4, 9), (3.2, 1.6, 2, 3, 13.6, 7, -11), (.6, -3.4, 2, 3, 13.4, -10, 3), (-.8, 3.6, 1, 4, 13.6, 12, 4), (1.9, -1.6, 1, 5, 12, -4, -6), (-2, -1.8, 1, 4, 12.4, -7, 7))):
        one = body.bone(f'drip_{k}', (x, top, z), (lean, 0, side))
        one.cube((x - w / 2, top - h, z - w / 2), (w, h, w), clear(164, down=3))
        if w == 2:
            one.cube((x - .5, top - h - 3, z - .5), (1, 3, 1), clear(178, down=3), inflate=-.03)

    none = (0, 0, 0)
    a = r.anim('misc.idle', 8.0, True)
    a.wave('body', (0, 1.1, 0), channel='position', cycles=2).rot('orbit', (0, none), (8, (0, 360, 0))).rot('core', (0, none), (8, (0, -360, 0)))
    for k, letter in enumerate('abc'):
        a.wave(f'facet_{letter}', (7, 0, 5), cycles=2, phase=k / 3).wave(f'arm_{letter}', (0, 1.2, 0), cycles=2, phase=k / 3, channel='position')
    for k in range(3):
        a.wave(f'tail_{k}', (3 + 2 * k, 0, 3 + 2 * k), cycles=2, phase=-.12 * k)
    a.wave('link_0', (4, 0, 5), cycles=3).wave('link_1', (0, 0, 8), cycles=3, phase=-.15).wave('link_2', (0, 0, 12), cycles=3, phase=-.3)

    a.scale('heart', (0, none), (8, none))

    # From .35 on the three lenses are things of their own (Zigzag.java). They leave from the end of their arms, a block from the heart and at 120 degrees, and to there they come home at .4 of misc.gather
    OUT, FULL = (0, 1, -7), (1, 1, 1)
    a = r.anim('misc.focus', 1.8, 'hold_on_last_frame')                                     # it draws its lenses in, lets go of them, the corner turns toward you, and the white in it grows
    a.rot('orbit', (0, none), (.14, (0, -24, 0)), (.35, (0, 120, 0)), (1.8, (0, 120, 0)))
    for letter in 'abc':
        a.pos(f'facet_{letter}', (0, none), (.14, (0, 0, 2.4)), (.35, OUT), (1.8, OUT))
        a.scale(f'facet_{letter}', (0, FULL), (.36, FULL), (.4, none), (1.8, none))
    a.rot('core', (0, none), (.5, (0, -90, 0)), (1.0, (0, -405, 0)), (1.8, (0, -405, 0)))
    still(a, 'heart', (0, none), (.4, none), (.8, (.42, .42, .42)), (1.05, (.66, .66, .66)), (1.25, (.56, .56, .56)), (1.8, (.98, .98, .98)), channel='scale')
    still(a, 'body', (0, none), (.14, (0, -.6, .6)), (.36, (0, .6, 0)), (.75, (0, 2, 0)), (1.8, (0, 2.6, 2)), channel='pos')
    still(a, 'body', (0, none), (.14, (6, 0, 0)), (.75, (-10, 0, 0)), (1.8, (-12, 0, 0)))
    for k in range(3):
        still(a, f'tail_{k}', (0, none), (.7 + .08 * k, (-7 + 3 * k, 0, 0)), (1.8, (-9 + 5 * k, 0, 0)))
    a = r.anim('misc.burn', 1.8, 'hold_on_last_frame')
    for letter in 'abc':
        a.scale(f'facet_{letter}', (0, none), (1.8, none)).pos(f'facet_{letter}', (0, OUT), (1.8, OUT))
    a.rot('core', (0, (0, -405, 0)), (1.8, (0, -405, 0))).rot('orbit', (0, (0, 120, 0)), (1.8, (0, 120, 0)))
    a.scale('heart', (0, (.98, .98, .98)), (.1, (1.2, 1.2, 1.2)), *[(.1 + .1 * k, (1.08 + .08 * (k % 2),) * 3) for k in range(1, 15)], (1.8, none))
    still(a, 'body', (0, (0, 2.6, 2)), (.1, (0, 2.6, 5)), (.35, (0, 2.4, 3.4)), (1.5, (0, 2.2, 3.4)), (1.8, none), channel='pos')
    still(a, 'body', (0, (-12, 0, 0)), (.1, (-22, 0, 0)), (.35, (-14, 0, 0)), (1.5, (-14, 0, 0)), (1.8, none))
    for k in range(3):
        still(a, f'tail_{k}', (0, (-9 + 5 * k, 0, 0)), (.12, (10 + 6 * k, 0, 0)), (.4, (4 + 3 * k, 0, 0)), (1.8, none))
    a = r.anim('misc.gather', 1.2, 'hold_on_last_frame')                                    # and it has them again
    a.scale('heart', (0, none), (1.2, none))
    a.rot('orbit', (0, (0, 120, 0)), (.4, (0, 120, 0)), (1.2, (0, 360, 0))).rot('core', (0, (0, -405, 0)), (.45, (0, -412, 0)), (1.2, (0, -360, 0)))
    still(a, 'body', (0, none), (.4, (0, .8, 0)), (.75, (0, -1.2, 0)), (1.0, (0, .4, 0)), (1.2, none), channel='pos')
    for letter in 'abc':
        a.scale(f'facet_{letter}', (0, none), (.36, none), (.4, FULL), (1.2, FULL)).pos(f'facet_{letter}', (0, OUT), (.4, OUT), (.8, (0, 0, 1)), (1.2, none))
    for k in range(3):
        still(a, f'tail_{k}', (0, none), (.75, (6 + 3 * k, 0, 0)), (1.0, (-3 - k, 0, 0)), (1.2, none))
    a = r.anim('misc.dazed', 3.0, 'hold_on_last_frame')                                     # its own light has come back to it
    still(a, 'body', (0, none), (.1, (0, 2, 3)), (.45, (0, -9, 0)), (.55, (0, -7.6, 0)), (.66, (0, -9, 0)), (2.3, (0, -9, 0)), (2.8, (0, 1, 0)), (3.0, none), channel='pos')
    still(a, 'body', (0, none), (.1, (-26, 0, 0)), (.45, (20, 0, 52)), (.66, (16, 0, 60)), (2.0, (16, 0, 60)), (2.15, (16, 0, 54)), (2.3, (16, 0, 62)), (2.8, none))
    still(a, 'orbit', (0, none), (.45, (0, 0, 0)), (.8, (24, 0, 0)), (2.3, (24, 0, 0)), (2.9, none))
    for letter, turn in (('a', 40), ('b', -30), ('c', 55)):                                # they have fled into it, and fall out of it when it hits the ground
        still(a, f'facet_{letter}', (0, none), (.45, (turn * 1.6, 0, turn)), (.62, (turn, 0, turn / 2)), (.74, (turn * .8, 0, turn / 2)), (2.3, (turn * .8, 0, turn / 2)), (2.9, none))
        still(a, f'facet_{letter}', (0, (0, 0, 9)), (.4, (0, 0, 8)), (.62, (0, 0, 1.6)), (.74, (0, 0, 2.5)), (2.3, (0, 0, 2.5)), (2.9, none), channel='pos')
        a.scale(f'facet_{letter}', (0, none), (.4, none), (.55, FULL), (3.0, FULL))
    for k in range(3):
        still(a, f'tail_{k}', (0, none), (.45, (14, 0, -12)), (2.3, (14, 0, -12)), (2.9, none))
    a.scale('heart', (0, (1, 1, 1)), (.1, (1.3, 1.3, 1.3)), (.4, none), (3.0, none))
    a = r.anim('attack.flick', .7, 'hold_on_last_frame')
    a.scale('heart', (0, none), (.7, none))    # too near: it strikes with what hangs below it
    still(a, 'body', (0, none), (.26, (26, 0, 0)), (.38, (-40, 0, 0)), (.5, (-34, 0, 0)), (.7, none))
    for k in range(3):
        still(a, f'tail_{k}', (0, none), (.26, (9 + 3 * k, 0, 0)), (.38, (-10 - 4 * k, 0, 0)), (.5, (-18 - 4 * k, 0, 0)), (.7, none))
    return r


def prism_facet(letter='a'):
    r = Rig('prism_facet', 32, seed=463)
    plate(r.bone('root').bone('facet', (0, 7, 0)), 0, 7, 0, letter)
    a = r.anim('misc.idle', 3.0, True)
    a.wave('facet', (0, 0, 7), phase=.2).wave('facet', (0, .7, 0), channel='position')
    a = r.anim('misc.struck', .5, 'hold_on_last_frame')                                     # somebody has turned it
    a.rot('facet', (0, (0, 0, 0)), (.25, (0, 0, 200)), (.5, (0, 0, 180)))
    return r


CREATURES = {
    'geode_tortoise': dict(
        name='Geode Tortoise', rig=geode_tortoise,
        voice={'ambient': ('Geode Tortoise grumbles', loan('entity.turtle.ambient_land', .8, .6)), 'hurt': ('Geode Tortoise hurts', loan('entity.turtle.hurt', .9, .7)), 'death': ('Geode Tortoise dies', loan('entity.turtle.death', .9, .7))},
        sounds={'creak': ('Something heavy opens', loan('block.barrel.open', .7, .5), loan('block.grindstone.use', .25, .6)), 'glitter': ('Crystals chime', loan('block.amethyst_block.chime', 1.0, 1.2)),
                'clap': ('A shell slams shut', loan('block.chest.close', .9, .6), loan('block.deepslate.break', .9, .8)), 'slide': ('Something slides over the ice', loan('block.grindstone.use', .3, 1.7))},
        loot=[],
        egg=('#626772', [('#50555f', 7), ('#3d7f73', 6)], ([
            '................', '................', '................', '................', '.....wgg........', '....gggwgg......', '...ggwggggg.....', '...hhghhghh.....', '................',
            '................', '................', '................', '................', '................', '................', '................'], dict(g='#d9a648', w='#f4dfa6', h='#a87a30')))),
    'prism': dict(
        name='Prism', rig=prism,
        voice={'ambient': ('Prism hums', loan('block.beacon.ambient', .5, 1.5), loan('block.amethyst_block.resonate', .5, .6)), 'hurt': ('Prism cracks', loan('block.amethyst_cluster.hit', 1, .7), loan('block.glass.hit', .7, 1.2)),
               'death': ('Prism goes out', loan('block.amethyst_cluster.break', 1, .6), loan('block.beacon.deactivate', .5, 1.5))},
        sounds={'focus': ('Light gathers', loan('block.beacon.activate', .7, 1.6)), 'beam': ('Light strikes a crystal', loan('block.amethyst_block.hit', 1, 1.5), loan('block.beacon.power_select', .3, 1.9)),
                'turn': ('A lens is turned', loan('block.amethyst_block.chime', 1, 1.5)), 'fail': ('Light goes astray', loan('block.beacon.deactivate', .7, 1.3))},
        loot=[drop('minecraft:prismarine_crystals', 0, 2), drop('ice_solstice_shard', 0, 1), drop('chandelier_lens', 1, 1, chance=.06)],
        spawns=(60, 1, 1), fear=8, tags=['frostbound:frost_legion', 'minecraft:fall_damage_immune'],
        egg=('#7e9cb0', [('#67879c', 6), ('#c2d8e2', 6)], ([
            '................', '................', '................', '.......b........', '......bbb.......', '................', '...a...d...c....', '...a..ddd..c....', '...a...d...c....', '................',
            '.......w........', '.......w........', '................', '................', '................', '................'], dict(b='#a98a50', a=SPLIT['a'], d=SPLIT['b'], c=SPLIT['c'], w='#e8f1f3')))),
}


def lens():
    """A drop of cut glass from a chandelier, still in its brass."""
    rows = ['................', '.......b........', '......b.b.......', '.......b........', '......bbb.......', '.....glllg......', '....gllllmg.....', '....gllmmmg.....', '...gllmmmhhg....', '...glmmmhhhg....', '...glmmhhhhg....',
            '....gmmhhhg.....', '....gmhhhhg.....', '.....ghhhg......', '......ggg.......', '................']
    rng, img = np.random.default_rng(83), np.zeros((16, 16, 4), np.uint8)
    tones = dict(b=BRASS[1:5], g=CLEAR[3:6], l=[mix(c, SPLIT['a'], .45) for c in CLEAR[5:8]], m=[mix(c, SPLIT['b'], .4) for c in CLEAR[5:8]], h=[mix(c, SPLIT['c'], .45) for c in CLEAR[4:7]])
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != '.':
                of = tones[c]
                img[y, x] = C(of[int(np.clip(rng.normal((1 - (x + y) / 26) * len(of), .55), 0, len(of) - 1))])
    img[7, 5] = img[6, 6] = C(CLEAR[-1])
    return Image.fromarray(img)


ITEMS = {'chandelier_lens': dict(name='Chandelier Lens', picture=lens, desc='It still looks for the light it used to break')}
WORDS = {'entity.frostbound.prism_facet': 'Lens', 'entity.frostbound.prism_ray': 'Light'}
SEEN = dict(id='inner_values', title='Inner Values', text='Be there when a Geode Tortoise opens up in front of the mirror', icon='gold_solstice_shard')
TESTS = {'wild_crystal_mirror_gone': 900, 'wild_crystal_light_nobody': 300,
         'wild_crystal_mirror': 1200, 'wild_crystal_mirror_no_way': 200, 'wild_crystal_robbed': 700, 'wild_crystal_light_hits': 300, 'wild_crystal_light_between': 300, 'wild_crystal_light_cut': 300, 'wild_crystal_light_turned': 300,
         'wild_crystal_light_dies': 300}


def make():
    for kind in KINDS:
        one = geode_tortoise(kind).bake()
        png(Image.fromarray(one.texture), 'entity', f'geode_tortoise_{kind}')
        png(Image.fromarray(one.glow), 'entity', f'geode_tortoise_{kind}_glowmask')
    for letter in SPLIT:
        one = prism_facet(letter).bake()
        png(Image.fromarray(one.texture), 'entity', f'prism_facet_{letter}')
        png(Image.fromarray(one.glow), 'entity', f'prism_facet_{letter}_glowmask')
    prism_facet().bake().export(ASSETS)
    write(f'{DATA}/frostbound/recipe/spyglass_from_chandelier_lens.json', {'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': ['L', 'C', 'C'],
                                                                          'key': {'L': FB + 'chandelier_lens', 'C': 'minecraft:copper_ingot'}, 'result': {'id': 'minecraft:spyglass', 'count': 1}})
