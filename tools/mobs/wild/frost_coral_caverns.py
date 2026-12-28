"""frost_coral_caverns: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py.

The Chandelier Jellies hang up their own light. The Lure used to live under the harbor, where the ships' cooks threw it what was left over. Nobody has thrown anything down for a long time, so now it puts something out itself."""
from wildkit import *

LAND = 'frost_coral_caverns'
NONE, WHOLE, GONE = (0, 0, 0), (1, 1, 1), (0, 0, 0)


def keep(a, bone, *keys, channel='rot'):
    """Keys whose last one holds until the act is over."""
    keys = list(keys)
    if keys[-1][0] < a.length:
        keys.append((a.length, keys[-1][1]))
    return getattr(a, channel)(bone, *keys)


# -------------------------------------------------------------------------------------------------- chandelier jelly
BELL = ramp('#a06fb4', '#b58ccb', '#c9a8dc', '#dcc8ea', '#f1e6f4', n=7)
PEARL = ramp('#b7a3c6', '#d5c6dc', '#efe5ee', n=5)
FLAME = ramp('#e39a4e', '#f3bd6c', '#fbdc96', '#fff0c4', n=5)
ARMS = (45, 135, 225, 315)
HANGS = 74                                                                                # how far an arm hangs down when it is only a tentacle
FOLDED = 84                                                                               # and how far its candle is laid down then, so that it is only the tip of it
# where they are in the chandelier, in pixels, as Chandelier.java has it: how far out and how far below the crown the ring hangs, and how far below the crown the lowest one
RING_OUT, RING_DOWN, LOW_DOWN = 28, 20, 58


def chandelier_jelly():
    r = Rig('chandelier_jelly', 64, seed=877, visible=(6, 6))
    root = r.bone('root')
    body = root.bone('body', (0, 8, 0))

    def flame(f):
        f.material(FLAME[1:], grain=.5, fall=-1.4).glow_all()
    heart = body.bone('heart', (0, 8, 0))
    heart.cube((-1.5, 8, -1.5), (3, 3, 3), flame)
    heart.cube((-1, 11, -1), (2, 2, 2), lambda f: f.material(FLAME[2:], grain=.4, fall=-1).glow_all())

    def pearls(f):
        """A string of pearls: a light one, and then the thread."""
        for name in f.NAMES:
            a = getattr(f, name)
            for y in range(a.shape[0]):
                for x in range(a.shape[1]):
                    along = y if a.shape[0] > a.shape[1] else x
                    a[y, x] = C(f.pick(PEARL[3:] if along % 3 == 0 else PEARL[:3]))
    for k, yaw in enumerate(ARMS):
        turn = body.bone(f'turn_{k}', (0, 8, 0), (0, yaw, 0))
        arm = turn.bone(f'arm_{k}', (0, 8, -5), (HANGS, 0, 0))
        arm.cube((-.5, 7.5, -11), (1, 1, 6), pearls, share='arm')
        cup = arm.bone(f'cup_{k}', (0, 8, -10.8))
        cup.cube((-1, 7.4, -12), (2, 1, 2), lambda f: f.material(PEARL[1:], grain=.5), share='cup')
        cup.cube((-.5, 8.3, -11.5), (1, 2, 1), lambda f: f.material(PEARL[2:], grain=.4), share='candle', inflate=-.05)
        cup.bone(f'flame_{k}', (0, 10.2, -11)).cube((-.5, 10.2, -11.5), (1, 2, 1), flame, share='flame', inflate=.12)
    for k, (x, z, long) in enumerate(((-2.4, -1.4, 6), (1.8, -2.2, 5), (2.4, 1.6, 7), (-1.4, 2.4, 5))):
        strand = body.bone(f'strand_{k}', (x, 8, z))
        strand.cube((x - .5, 8 - long, z - .5), (1, long, 1), pearls, share=f'strand_{long}', inflate=-.1)
    # what joins it to the others. The ring reaches for the crown, the lowest one hangs by a long string
    link = body.bone('link', (0, 15.4, 0))
    far, up = RING_OUT - 3.0, RING_DOWN - 6.4
    pitch = np.degrees(np.arctan2(up, far))
    first = link.bone('link_a', (0, 15.4, 0), (-pitch + 24, 0, 0))
    half = int(round(np.hypot(up, far) / 2 / np.cos(np.radians(24))))
    first.cube((-.5, 14.9, -half), (1, 1, half), pearls, share='link')
    first.bone('link_b', (0, 15.4, -half), (-48, 0, 0)).cube((-.5, 14.9, -2 * half), (1, 1, half), pearls, share='link')
    cord = body.bone('cord', (0, 15.4, 0))
    for k in range(3):
        cord.cube((-.5, 15.4 + 17 * k, -.5), (1, 17, 1), pearls, share='cord')

    def bell(alpha, first):
        def paint(f):
            f.material(BELL[first:first + 4], grain=.8, fall=1.5)
            for side in f.sides():
                for x in range(side.shape[1]):
                    if side.shape[0] > 3:
                        side[-1, x] = C(mix(side[-1, x], BELL[0], .45))
                        if x % 3 == 1:                                                    # ribs, as jellies have them
                            for y in range(2, side.shape[0] - 1):
                                side[y, x] = C(mix(side[y, x], BELL[1], .35))
            for y in range(2, f.d - 2, 3):
                for x in range(2, f.w - 2, 3):
                    f.top[y, x] = C(mix(f.top[y, x], BELL[1], .5))
            f.alpha(alpha)
        return paint
    dome = body.bone('dome', (0, 8, 0))                                                    # last: whatever one looks through has to be drawn after what is behind it
    dome.cube((-6, 7.4, -6), (12, 2, 12), bell(172, 0))
    dome.cube((-5, 9.3, -5), (10, 4, 10), bell(158, 1))
    dome.cube((-3.5, 13.2, -3.5), (7, 2, 7), bell(176, 3))

    def arms(a, *keys, wag=0):
        """Degrees up from hanging: 74 is level."""
        for k in range(4):
            a.rot(f'arm_{k}', *[(t, (-v + (wag * (1 if k % 2 else -1) if 0 < t < a.length else 0), 0, 0)) for t, v in keys])
            a.rot(f'cup_{k}', *[(t, ((1 - v / HANGS) * FOLDED, 0, 0)) for t, v in keys])                  # the candle stands upright, or it would drip
        return a
    a = r.anim('misc.idle', 3.0, True)                                                     # a breath: narrow and high, wide and low
    a.wave('dome', (.06, -.07, .06), base=(1, 1, 1), channel='scale').wave('body', (0, .9, 0), phase=.2, channel='position')
    for k in range(4):
        a.wave(f'arm_{k}', (9, 0, 0), phase=.15 + .06 * k).wave(f'cup_{k}', (6, 0, 0), base=(FOLDED, 0, 0), phase=.3 + .06 * k)
        a.wave(f'strand_{k}', (6, 0, 5), phase=.2 * k)
    a = arms(r.anim('misc.spread', 1.2, 'hold_on_last_frame'), (0, 0), (.25, -8), (.8, 84), (1.0, 70), (1.2, 74))
    keep(a, 'dome', (0, WHOLE), (.25, (.9, 1.12, .9)), (.7, (1.08, .92, 1.08)), (1.2, WHOLE), channel='scale')
    a = r.anim('misc.hang', 4.0, True)
    for k in range(4):
        a.wave(f'arm_{k}', (2.5, 0, 0), base=(-74, 0, 0), phase=.25 * k)
        a.wave(f'strand_{k}', (4, 0, 3), phase=.2 * k)
    a.wave('dome', (.025, -.03, .025), base=(1, 1, 1), channel='scale', cycles=2)
    a = arms(r.anim('misc.flare', .8, 'hold_on_last_frame'), (0, 74), (.12, 62), (.3, 96), (.5, 68), (.8, 74))
    keep(a, 'dome', (0, WHOLE), (.12, (1.1, .84, 1.1)), (.32, (.92, 1.14, .92)), (.55, (1.03, .97, 1.03)), (.8, WHOLE), channel='scale')
    # everybody is lit but this one. It holds its breath, and once more, and lets its arms sink
    a = arms(r.anim('misc.dud', 2.4, 'hold_on_last_frame'), (0, 74), (.5, 86), (.62, 86), (.8, 60), (1.2, 92), (1.38, 92), (1.6, 40), (2.4, 34))
    keep(a, 'dome', (0, WHOLE), (.5, (.86, 1.18, .86)), (.62, (.86, 1.18, .86)), (.78, (1.08, .9, 1.08)), (1.2, (.8, 1.26, .8)), (1.38, (.8, 1.26, .8)), (1.6, (1.12, .8, 1.12)), (2.4, (1.07, .87, 1.07)), channel='scale')
    keep(a, 'heart', (0, NONE), (.4, NONE), (.5, (0, 0, 6)), (.6, (0, 0, -6)), (1.1, NONE), (1.2, (0, 0, 9)), (1.3, (0, 0, -9)), (1.4, NONE))
    # its neighbor has seen it. The arm on the left goes out, waits politely, and pokes
    a = arms(r.anim('misc.nudge', 1.4, 'hold_on_last_frame'), (0, 74), (1.4, 74))
    keep(a, 'body', (0, NONE), (.4, (0, 0, -9)), (.7, (0, 0, -9)), (.85, (0, 0, 20)), (.95, (0, 0, 16)), (1.4, NONE))
    keep(a, 'arm_3', (0, (-74, 0, 0)), (.4, (-50, 0, 0)), (.7, (-50, 0, 0)), (.83, (-92, 0, 0)), (.95, (-86, 0, 0)), (1.4, (-74, 0, 0)))
    keep(a, 'arm_3', (0, NONE), (.7, NONE), (.83, (0, 0, -5)), (.95, (0, 0, -4)), (1.4, NONE), channel='pos')
    a = arms(r.anim('misc.start', 1.2, 'hold_on_last_frame'), (0, 34), (.1, 22), (.36, 122), (.48, 112), (.7, 62), (.92, 80), (1.2, 74))        # it gathers itself, and then it is all the way up
    keep(a, 'body', (0, NONE), (.1, (0, -1, 0)), (.38, (0, 5, 0)), (.68, (0, -1.4, 0)), (.92, (0, .6, 0)), (1.2, NONE), channel='pos')
    keep(a, 'dome', (0, (1.07, .87, 1.07)), (.1, (1.12, .8, 1.12)), (.34, (.82, 1.3, .82)), (.6, (1.14, .84, 1.14)), (.85, (.96, 1.06, .96)), (1.2, WHOLE), channel='scale')
    a = arms(r.anim('misc.fold', 1.2, 'hold_on_last_frame'), (0, 74), (.3, 80), (.9, -6), (1.2, 0))
    keep(a, 'dome', (0, WHOLE), (.3, (.94, 1.08, .94)), (.8, (1.07, .92, 1.07)), (1.2, WHOLE), channel='scale')
    # beside all that: how bright it is, and what it holds on to
    lights = ['heart'] + [f'flame_{k}' for k in range(4)]
    for name, heart_, tips in (('light.dim', .62, 0), ('light.lit', 1.18, 1.25)):
        a = r.anim(name, 1.0, True)
        for bone in lights:
            size = heart_ if bone == 'heart' else tips
            a.wave(bone, (.04 * size, .08 * size, .04 * size), base=(size,) * 3, channel='scale', cycles=2, phase=.17 * lights.index(bone))
    for name, link_, cord_ in (('join.none', GONE, GONE), ('join.ring', WHOLE, GONE), ('join.low', GONE, WHOLE)):
        a = r.anim(name, .5, True)
        a.scale('link', (0, link_), (.5, link_)).scale('cord', (0, cord_), (.5, cord_))
    # and how it takes hold and lets go: the string grows up out of it, a little too far, and is drawn in again
    for name, bone, other, thin in (('join.ring', 'link', 'cord', .5), ('join.low', 'cord', 'link', 1)):
        up = r.anim(name + '_on', .6, 'hold_on_last_frame')
        up.scale(bone, (0, NONE), (.02, (thin, .04, .04 if thin < 1 else 1)), (.42, (1, 1.03, 1.03 if thin < 1 else 1)), (.6, WHOLE)).scale(other, (0, GONE), (.6, GONE))
        off = r.anim(name + '_off', .5, 'hold_on_last_frame')
        off.scale(bone, (0, WHOLE), (.1, WHOLE), (.48, (thin, .04, .04 if thin < 1 else 1)), (.5, NONE)).scale(other, (0, GONE), (.5, GONE))
    return r


# ---------------------------------------------------------------------------------------------------------- the lure
DEEP = ramp('#24474f', '#335f67', '#4a7f84', '#6da3a3', '#9cc8c2', '#cfe7de', n=9)
MAW = ramp('#080d0f', '#0f191c', '#1a2a2e', n=4)
GLIM = '#a9e0cf'
DOWN = -17.6                                                                               # how deep it lies when it waits
GAPE = -58


def the_lure():
    r = Rig('the_lure', 128, seed=911, visible=(5, 3))
    root = r.bone('root')
    body = root.bone('body', (0, 0, 8))

    def hide(f):
        """Old ice from far below: clouded, scratched lengthwise, paler where the light has reached it."""
        f.material(DEEP[1:7], grain=1.0, fall=1.6)
        for side in f.sides():
            for _ in range(max(1, side.shape[0] * side.shape[1] // 34)):
                y, x = int(f.rng.integers(1, max(2, side.shape[0]))), int(f.rng.integers(0, side.shape[1]))
                for k in range(int(f.rng.integers(2, 5))):
                    if x + k < side.shape[1] and y < side.shape[0]:
                        side[y, x + k] = C(mix(side[y, x + k], DEEP[7], .38))
        f.speckle(DEEP[7], .035, faces=('top',))

    def rime(f, much=.5):
        lie = riglib._smooth(f.rng, f.d, f.w, 4)
        for y in range(f.d):
            for x in range(f.w):
                f.top[y, x] = mix(f.top[y, x], f.pick(DEEP[6:]), float(np.clip(much + lie[y, x] * .45, 0, .85)))

    def thorn(f):
        f.material(DEEP[5:], grain=.5, fall=-1.1).alpha(214)

    def dark(f, *faces):
        for name in faces:
            a = getattr(f, name)
            for y in range(a.shape[0]):
                for x in range(a.shape[1]):
                    a[y, x] = C(f.pick(MAW))

    # the lower jaw is a trough
    jaw = body.bone('jaw', (0, 3, 8))
    jaw.cube((-13, 0, -14), (26, 5, 22), lambda f: (hide(f), dark(f, 'top'), rimmed(f)))

    def rimmed(f):
        for y in range(f.d):
            for x in range(f.w):
                edge = min(x, f.w - 1 - x, f.d - 1 - y)
                if edge < 2:
                    f.top[y, x] = C(mix(DEEP[3], f.top[y, x], edge * .45))
    for k, (x, z, long) in enumerate(((-11.5, -12.8, 5), (-8.2, -13, 3), (-5, -13.1, 6), (-1.6, -13, 4), (2, -13.1, 5), (5.4, -13, 5), (8.4, -13.1, 3), (11.6, -12.6, 4),
                                      (-12, -8.6, 3), (12, -8.2, 5), (-12, -4.4, 5), (12, -4, 3), (-12, 0, 3), (12, .4, 4))):
        jaw.cube((x - .5, 4.6, z - .5), (1, long, 1), thorn, share=f'low_{long}', inflate=.16)
        jaw.cube((x - 1, 4.4, z - 1), (2, 2, 2), thorn, share='gum', inflate=-.1)
    gullet = body.bone('gullet', (0, 5, 8))
    gullet.cube((-10, 4.8, 2), (20, 9, 5), lambda f: (dark(f, *f.NAMES), deep(f)))

    def deep(f):
        """Far down in it there is a light, and that is all there is in it."""
        h, w = f.front.shape[:2]
        for y in range(h):
            for x in range(w):
                d = np.hypot((x - (w - 1) / 2) / 3.6, (y - (h - 1) / 2) / 1.9)
                if d < 1.5:
                    f.front[y, x] = C(mix(GLIM, MAW[1], min(1, .35 + d * .5)))
                    f.lit['front'][y, x] = d < 1
    hump = body.bone('hump', (0, 4, 8))
    hump.cube((-10, 0, 7), (20, 13, 9), lambda f: (hide(f), rime(f, .4)))
    hump.cube((-7, 0, 15.8), (14, 9, 8), hide)
    tail = hump.bone('tail', (0, 4, 23.5))
    tail.cube((-3, 0, 23.4), (6, 6, 5), hide)
    tail.cube((-.5, 0, 28), (1, 11, 7), lambda f: (thorn(f), notched(f)))

    def notched(f):
        for side in (f.right, f.left):
            back = side if side is f.left else side[:, ::-1]
            for x in range(back.shape[1]):
                back[:max(0, 5 - x) if x < 5 else (x - 4), x] = 0
    for side, sx in (('r', -1), ('l', 1)):
        fin = body.bone(f'fin_{side}', (sx * 12.6, 3, 3), (0, 0, sx * -14))
        fin.cube((12.4 if sx > 0 else -20.4, 2.4, 0), (8, 1, 9), thorn, share='fin', mirror=sx > 0)

    # the upper jaw is most of the head
    skull = body.bone('skull', (0, 6, 9))

    def brow(f):
        hide(f)
        rime(f)
        dark(f, 'bottom')
        for x0 in (3, f.w - 7):                                                           # two holes where eyes were. It never needed them down there
            for y in range(3, 7):
                for x in range(x0, x0 + 4):
                    corner = (y in (3, 6)) and (x in (x0, x0 + 3))
                    if not corner:
                        f.front[y, x] = C(f.pick(MAW))
            f.front[5, x0 + (2 if x0 == 3 else 1)] = C(GLIM)
            f.lit['front'][5, x0 + (2 if x0 == 3 else 1)] = True
        f.front[-1] = [mix(f.front[-1, x], DEEP[7], .4) for x in range(f.w)]
    skull.cube((-13, 5.6, -13), (26, 9, 21), brow, inflate=-.06)
    skull.cube((-9, 14.4, -7), (18, 2, 15), lambda f: (hide(f), rime(f, .6)))
    for k, (x, z, long) in enumerate(((-10, -12, 5), (-6.6, -12.2, 3), (-3.2, -12.1, 5), (.4, -12.2, 6), (3.8, -12.1, 3), (7, -12.2, 5), (10.2, -12, 3), (-12, -10.4, 4), (12, -10.2, 3), (-12, -6.4, 3), (12, -6, 5),
                                      (-12, -2.2, 5), (12, -2, 3))):
        skull.cube((x - .5, 6.2 - long, z - .5), (1, long, 1), thorn, share=f'high_{long}', inflate=.14)
    for k, (z, long, lean) in enumerate(((-3.6, 4, 12), (.6, 6, 18), (4.8, 5, 26))):         # the back fin: the tips are all there is of it above the ice
        spine = skull.bone(f'spine_{k}', (0, 16, z), (-lean, 0, 0))
        spine.cube((-.5, 15.6, z - .5), (1, long, 1), thorn, share=f'spine_{long}', inflate=.2)
        spine.cube((-1, 15.6, z - 1), (2, 2, 2), thorn, share='foot', inflate=-.05)
    # the rod, the thread and what hangs on it
    rod = skull.bone('rod', (0, 16, -5), (6, 0, 0))

    def old_rod(f):
        f.material(DEEP[2:6], grain=.7, fall=-.8)
    rod.cube((-1, 15.6, -6), (2, 6, 2), old_rod)
    rod.cube((-.5, 21.4, -5.6), (1, 6, 1), old_rod, inflate=.1)
    tip = rod.bone('tip', (0, 27.4, -5), (0, 0, 0))
    tip.cube((-.5, 26.6, -14.5), (1, 1, 10), old_rod, inflate=.06)
    thread = tip.bone('thread', (0, 27, -14))
    thread.cube((-.5, 24, -14.5), (1, 3, 1), lambda f: f.material(DEEP[6:], grain=.4), inflate=-.24)
    thread.cube((-.5, 19, -14.5), (1, 4, 1), lambda f: f.material(DEEP[6:], grain=.4), inflate=-.3)       # and on under the lamp, down to what hangs there
    bait = thread.bone('bait', (0, 21, -14))
    lamp = thread.bone('lamp', (0, 23.5, -14))
    lamp.cube((-1, 22.6, -15), (2, 2, 2), lambda f: f.material(ramp('#7fc4b4', '#b7e8d6', '#e2f7ea', n=4), grain=.5, fall=-.8).alpha(210).glow_all())
    moves_of_the_lure(r)
    return r


def moves_of_the_lure(r):
    def at(a, *deep):
        return keep(a, 'body', *[(t, (0, y, 0)) for t, y in deep], channel='pos')
    # it stands out of the ice, mouth shut
    a = r.anim('misc.idle', 4.0, True)
    a.wave('skull', (-2, 0, 0), base=(-3, 0, 0)).wave('tail', (0, 9, 0), cycles=2).wave('fin_r', (0, 0, 5), phase=.2).wave('fin_l', (0, 0, -5), phase=.2).wave('thread', (5, 0, 5), phase=.3).wave('rod', (2, 0, 0), phase=.1)
    # nothing is here. Somebody has lost something. Every now and then the ice breathes, and then the thread moves
    a = r.anim('misc.lurk', 6.0, True)
    a.pos('body', (0, (0, DOWN, 0)), (4.2, (0, DOWN, 0)), (4.8, (0, DOWN + .7, 0)), (5.4, (0, DOWN, 0)), (6, (0, DOWN, 0)))
    a.wave('thread', (3, 0, 4), cycles=2).wave('rod', (1, 0, 0), phase=.2)
    a.rot('skull', (0, NONE), (4.2, NONE), (4.8, (-2, 0, 0)), (5.4, NONE), (6, NONE))
    # on its way to another place: the back fin and the rod cut through the ice
    a = r.anim('misc.swim', 1.0, True)
    a.wave('body', (0, .5, 0), base=(0, DOWN + .6, 0), channel='position').wave('body', (0, 5, 0)).wave('tail', (0, 22, 0), phase=.3).wave('rod', (3, 0, 4), base=(-24, 0, 0), phase=.2).wave('thread', (10, 0, 9), base=(52, 0, 0), phase=.35)
    # it comes up, and it opens
    a = r.anim('attack.open', 1.2, 'hold_on_last_frame')
    at(a, (0, DOWN), (.2, DOWN - .6), (.55, .8), (.75, 0), (1.2, 0))
    keep(a, 'skull', (0, NONE), (.3, NONE), (.62, (-22, 0, 0)), (.75, (-14, 0, 0)), (1.12, (GAPE - 6, 0, 0)), (1.2, (GAPE, 0, 0)))
    keep(a, 'jaw', (0, NONE), (.75, NONE), (1.12, (9, 0, 0)), (1.2, (7, 0, 0)))
    keep(a, 'rod', (0, NONE), (.4, (-26, 0, 0)), (.75, (10, 0, 0)), (1.2, (28, 0, 0)))
    keep(a, 'thread', (0, NONE), (.4, (30, 0, 0)), (.75, (-24, 0, 0)), (1.2, (50, 0, 0)))
    # the breath. The whole head trembles, and what hangs loose goes toward the mouth
    a = r.anim('attack.inhale', 1.0, True)
    a.wave('skull', (1.8, 0, .8), base=(GAPE, 0, 0), cycles=4, steps=6).wave('jaw', (1.2, 0, 0), base=(7, 0, 0), cycles=4, steps=6, phase=.3)
    a.wave('hump', (.035, .05, .02), base=(1.05, 1.08, 1), channel='scale', cycles=1).wave('rod', (3, 0, 0), base=(28, 0, 0), cycles=3, steps=6).wave('thread', (6, 0, 6), base=(52, 0, 0), cycles=4, steps=6)
    a.wave('tail', (0, 6, 0), cycles=2)
    # wider still, until they are all the way in; and shut. One sees them go down
    a = r.anim('attack.chomp', .8, 'hold_on_last_frame')
    keep(a, 'skull', (0, (GAPE, 0, 0)), (.16, (GAPE - 9, 0, 0)), (.28, (GAPE - 9, 0, 0)), (.41, (-5, 0, 0)), (.47, (1, 0, 0)), (.58, (-9, 0, 0)), (.68, (-1, 0, 0)), (.8, (-4, 0, 0)))
    keep(a, 'jaw', (0, (7, 0, 0)), (.28, (10, 0, 0)), (.41, (-3, 0, 0)), (.55, (3, 0, 0)), (.8, NONE))
    keep(a, 'body', (0, NONE), (.16, (-4, 0, 0)), (.41, (6, 0, 0)), (.55, (-2, 0, 0)), (.8, NONE))
    keep(a, 'hump', (0, (1.05, 1.08, 1)), (.41, WHOLE), (.6, (1.16, 1.24, 1.08)), (.8, (1.1, 1.14, 1.04)), channel='scale')
    keep(a, 'rod', (0, (28, 0, 0)), (.16, (38, 0, 0)), (.41, (-22, 0, 0)), (.56, (18, 0, 0)), (.68, (-4, 0, 0)), (.8, (4, 0, 0)))
    keep(a, 'thread', (0, (52, 0, 0)), (.3, (60, 0, 0)), (.46, (-40, 0, 0)), (.62, (26, 0, 0)), (.8, (-8, 0, 0)))
    keep(a, 'tail', (0, NONE), (.41, (0, 24, 0)), (.6, (0, -18, 0)), (.8, NONE))
    # it was not what it wanted: it thinks about it, it gathers, and out
    a = r.anim('attack.spit', .9, 'hold_on_last_frame')
    keep(a, 'skull', (0, (-4, 0, 0)), (.12, (-9, 0, 0)), (.24, (3, 0, 0)), (.32, (3, 0, 0)), (.42, (GAPE - 14, 0, 0)), (.6, (GAPE - 4, 0, 0)), (.9, (-42, 0, 0)))
    keep(a, 'jaw', (0, NONE), (.32, (-3, 0, 0)), (.42, (10, 0, 0)), (.9, (3, 0, 0)))
    keep(a, 'body', (0, NONE), (.3, (13, 0, 0)), (.42, (-15, 0, 0)), (.65, (-4, 0, 0)), (.9, NONE))
    keep(a, 'hump', (0, (1.1, 1.14, 1.04)), (.3, (1.2, 1.3, 1.1)), (.45, (.9, .8, .95)), (.65, (1.04, 1.05, 1)), (.9, WHOLE), channel='scale')
    keep(a, 'rod', (0, (4, 0, 0)), (.3, (-24, 0, 0)), (.45, (34, 0, 0)), (.7, (-8, 0, 0)), (.9, (6, 0, 0)))
    keep(a, 'thread', (0, (-8, 0, 0)), (.3, (24, 0, 0)), (.45, (-56, 0, 0)), (.7, (24, 0, 0)), (.9, NONE))
    # out of breath: the head sinks, comes up a little with every gasp
    a = r.anim('misc.gasp', 3.0, 'hold_on_last_frame')
    keep(a, 'skull', (0, (-42, 0, 0)), (.5, (-16, 0, 0)), (.9, (-30, 0, 0)), (1.4, (-13, 0, 0)), (1.8, (-25, 0, 0)), (2.3, (-9, 0, 0)), (2.6, (-15, 0, 0)), (3.0, (-3, 0, 0)))
    keep(a, 'body', (0, NONE), (.5, (4, 0, 3)), (1.4, (5, 0, -3)), (2.3, (3, 0, 2)), (3, NONE))
    keep(a, 'jaw', (0, (3, 0, 0)), (.5, NONE), (.9, (3, 0, 0)), (1.4, NONE), (1.8, (3, 0, 0)), (2.3, NONE), (3, NONE))
    keep(a, 'hump', (0, WHOLE), (.5, (1.04, .92, 1.02)), (.9, (.98, 1.07, 1)), (1.4, (1.03, .93, 1.02)), (1.8, (.98, 1.05, 1)), (2.3, (1.02, .95, 1)), (3, WHOLE), channel='scale')
    keep(a, 'rod', (0, (6, 0, 0)), (.6, (30, 0, 0)), (1.4, (38, 0, 0)), (2.3, (32, 0, 0)), (3, NONE))
    # something is stuck in it that it cannot spit out
    a = r.anim('misc.choke', 3.2, 'hold_on_last_frame')
    lid, back = [(0, (GAPE, 0, 0))], [(0, NONE)]
    for t in (.3, .85, 1.4, 2.1):
        lid += [(t, (-12, 0, 0)), (t + .16, (-44, 0, 0)), (t + .3, (-20, 0, 0))]
        back += [(t, (7, 0, 0)), (t + .16, (-9, 0, 5 if len(back) % 2 else -5)), (t + .3, NONE)]
    keep(a, 'skull', *lid, (2.8, (-6, 0, 0)), (3.2, (-3, 0, 0)))
    keep(a, 'body', *back)
    keep(a, 'rod', (0, (28, 0, 0)), (.3, (-20, 0, 0)), (.85, (30, 0, 0)), (1.4, (-20, 0, 0)), (2.1, (30, 0, 0)), (2.6, NONE))
    # this is what it had been waiting for. It chews, with care, and its light goes up once
    a = r.anim('misc.fed', 3.0, 'hold_on_last_frame')
    keep(a, 'skull', (0, (GAPE, 0, 0)), (.3, (-2, 0, 0)), (.6, (-15, 0, 0)), (.85, (-2, 0, 0)), (1.15, (-13, 0, 0)), (1.4, (-2, 0, 0)), (1.75, (-10, 0, 0)), (2.0, NONE))
    keep(a, 'jaw', (0, (7, 0, 0)), (.3, NONE))
    at(a, (0, 0), (2.0, 0), (2.9, DOWN))
    keep(a, 'lamp', (0, WHOLE), (1.4, WHOLE), (1.7, (1.7, 1.7, 1.7)), (2.2, WHOLE), channel='scale')
    keep(a, 'rod', (0, (28, 0, 0)), (.4, NONE), (1.7, (-14, 0, 0)), (2.2, NONE))
    a = r.anim('misc.sink', 1.0, 'hold_on_last_frame')
    at(a, (0, 0), (.25, 1.6), (.45, 0), (.9, DOWN - .8), (1.0, DOWN))
    keep(a, 'body', (0, NONE), (.25, (-3, 0, 0)), (.6, (5, 0, 3)), (.9, NONE), (1, NONE))
    keep(a, 'skull', (0, (-3, 0, 0)), (.3, (-9, 0, 0)), (.6, NONE), (1, NONE))
    keep(a, 'rod', (0, NONE), (.3, (10, 0, 0)), (.7, (-20, 0, 0)), (1.0, (-12, 0, 0)))
    # whoever comes too near
    a = r.anim('attack.snap', .8, 'hold_on_last_frame')
    keep(a, 'skull', (0, (-3, 0, 0)), (.3, (-46, 0, 0)), (.38, (-46, 0, 0)), (.48, (3, 0, 0)), (.6, (-3, 0, 0)))
    keep(a, 'body', (0, NONE), (.3, (-7, 0, 0)), (.48, (6, 0, 0)), (.8, NONE))


# ------------------------------------------------------------------------------------------------------------ things
def jelly_cup():
    """A piece of a bell, quivering, with the last of its light in it."""
    rows = ['................', '................', '.....hhhhh......', '....hllllmh.....', '...hlllmmmmh....', '...llmmyymmm....', '..hlmmyffymmd...', '..llmmyffymmd...', '..lmmmmyymmmd...', '..mmmmmmmmmdd...', '..mmdmmmdmmdd...',
            '...ddmmddmdd....', '...e.dd.e.d.....', '...e..e.e.......', '......e.........', '................']
    key = dict(h=BELL[6], l=BELL[5], m=BELL[4], d=BELL[2], e=BELL[1], y=FLAME[2], f=FLAME[4])
    im = Image.new('RGBA', (16, 16))
    for y, line in enumerate(rows):
        for x, ch in enumerate(line):
            if ch != '.':
                im.putpixel((x, y), C(key[ch]))
    return im


def dinner_bell():
    """The cook rang it over the side before he emptied the bucket. It hung on a hook in the throat of whoever kept it."""
    key, pool = 'item.frostbound.dinner_bell', drop('minecraft:bell', 1, 1, chance=.06)
    pool['entries'][0]['modifier'] = [{'type': 'minecraft:set_name', 'target': 'item_name', 'name': {'translate': key}},
                                      {'type': 'minecraft:set_lore', 'mode': 'append', 'lore': [{'translate': key + '.lore', 'color': 'gray', 'italic': True}]}]
    return pool


BLANK = '................'
CREATURES = {
    'chandelier_jelly': dict(
        name='Chandelier Jelly', rig=chandelier_jelly,
        voice={'ambient': ('Chandelier Jelly tinkles', loan('block.amethyst_block.chime', .5, 1.5)), 'hurt': ('Chandelier Jelly hurts', loan('entity.squid.hurt', .5, 1.7), loan('block.amethyst_block.hit', .8, 1.5)),
               'death': ('Chandelier Jelly goes out', loan('block.candle.extinguish', 1, .8))},
        sounds={'spread': ('Pearls are strung', loan('block.amethyst_block.step', .8, 1.4)), 'light': ('Chandelier Jelly lights up', loan('block.note_block.bell', .8)), 'try': ('Something will not light', loan('item.flintandsteel.use', .4, 1.6)),
                'nudge': ('Somebody is poked', loan('entity.slime.squish_small', .7, 1.4)), 'out': ('A light goes out', loan('block.candle.extinguish', .8, 1.2)), 'bounce': ('Somebody bounces', loan('block.slime_block.fall', .7, 1.3)),
                'tone': ('Chandelier Jelly rings', loan('block.note_block.chime', .8))},
        loot=[drop('reef_jelly', 0, 2), drop('pearl_frost_coral_shard', 0, 1)],
        egg=('#c5bbd8', [('#aa9ec4', 6), ('#efeaf3', 5)], ([
            BLANK, BLANK, '......ww........', '....wwwwww......', '...wwwyywww.....', '...wwyffyww.....', '..y.wyffyw.y....', '..p..p..p..p....', '..pppp..pppp....', '.....p..p.......', '.....p..p.......', '........p.......', BLANK, BLANK, BLANK, BLANK],
            dict(w=BELL[5], y=FLAME[1], f=FLAME[4], p=BELL[0])))),
    'the_lure': dict(
        name='Lure', rig=the_lure,
        voice={'ambient': ('The ground breathes', loan('entity.breeze.idle_ground', .35, .5)), 'hurt': ('Lure groans', loan('entity.elder_guardian.hurt_land', .5, .8), loan('block.glass.hit', .6, .7)),
               'death': ('Lure lets go', loan('entity.elder_guardian.death_land', .6, .8))},
        sounds={'open': ('The ground opens', loan('block.glass.break', 1, .5)), 'inhale': ('Something breathes in', loan('entity.breeze.inhale', 1.4, .6)), 'chomp': ('A mouth shuts', loan('entity.evoker_fangs.attack', 1, .7)),
                'spit': ('Something is spat out', loan('entity.llama.spit', 1.2, .6)), 'gasp': ('Lure gasps', loan('entity.breeze.shoot', .5, .5)), 'choke': ('Lure chokes', loan('entity.camel.eat', 1, .5)),
                'fed': ('Lure eats up', loan('entity.generic.eat', 1, .6)), 'content': ('Lure is content', loan('entity.elder_guardian.ambient_land', .4, .7)), 'swim': ('Something moves under the ground', loan('block.powder_snow.step', 1, .5)),
                'sink': ('The ground closes', loan('block.powder_snow.place', 1, .6)), 'snap': ('Lure snaps', loan('entity.evoker_fangs.attack', .8, 1.1))},
        loot=[drop('minecraft:cod', 0, 2), drop('cyan_frost_coral_shard', 0, 2), dinner_bell()],
        egg=('#3d6c73', [('#335f67', 6), ('#6da3a3', 5)], ([
            BLANK, '.....rrrrr......', '.....r...r......', '.....r...g......', '..iiiiiiiii.....', '.iddiiiiiddi....', '.idgiiiiigdi....', '.iiiiiiiiiii....', '.tktktktktkt....', '.kkkkkkkkkkk....', '.ktktktktktk....', '.iiiiiiiiiii....', '..iiiiiiiii.....', BLANK, BLANK, BLANK],
            dict(r=DEEP[5], g='#e2f7ea', i=DEEP[4], d=MAW[1], k=MAW[0], t=DEEP[8]))),
        spawns=(45, 1, 1), fear=8),
}
ITEMS = {'reef_jelly': dict(name='Reef Jelly', picture=jelly_cup, desc='Lights up whoever has eaten it, from the inside')}
WORDS = {'item.frostbound.dinner_bell': 'Dinner Bell', 'item.frostbound.dinner_bell.lore': 'The cook rang it over the side, and then he emptied the bucket'}
SEEN = [dict(id='house_lights', title='House Lights', text='Stand under Chandelier Jellies when the last one finally lights', icon='frost_coral_chandelier'),
        dict(id='leftovers', title='Leftovers', text='Throw a Lure something to eat', icon='minecraft:cod')]
TESTS = {'wild_coral_chandelier': 1300, 'wild_coral_chandelier_four': 1300, 'wild_coral_chandelier_alone': 100, 'wild_coral_chandelier_low': 100, 'wild_coral_chandelier_hurt': 800, 'wild_coral_jelly_bounces': 400,
         'wild_coral_lure_catches': 600, 'wild_coral_lure_guest': 900, 'wild_coral_lure_no_way': 200, 'wild_coral_lure_cover': 400, 'wild_coral_lure_behind': 400, 'wild_coral_lure_fed': 400, 'wild_coral_lure_chokes': 400, 'wild_coral_lure_ledge': 400,
         'wild_coral_lure_dies': 400, 'wild_coral_lure_place': 400,
         'wild_coral_chandelier_ground_gone': 800, 'wild_coral_lure_unloaded': 400, 'wild_coral_lure_stands_still': 400, 'wild_coral_lure_taken_away': 400, 'wild_coral_lure_leaves': 400, 'wild_coral_lure_prey_gone': 400}
