"""santas_realm: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py.

A stoat that goes into a stocking for whatever has been forgotten in the toe, and a guard of the Citadel who had a walnut between his teeth when the ice came."""
import math

from wildkit import *

LAND = 'santas_realm'
HOLD = 'hold_on_last_frame'
NONE, FULL = (0, 0, 0), (1, 1, 1)

ERMINE = ramp('#b9b2a6', '#d6d0c5', '#e8e4db', '#f4f1ea', n=7)
TIP = ramp('#1f1b1c', '#2c2728', '#3a3435', n=4)
KNIT = dict(red=ramp('#7f2723', '#932b27', '#a2342e', '#b14239', n=6), green=ramp('#2c4c34', '#355a3b', '#3f6645', '#4b7550', n=6))
WOOL = ramp('#b9b0a0', '#d0c7b7', '#ded6c8', '#e9e2d6', n=6)


# ------------------------------------------------------------------------------------------------------ stocking stoat
HEIGHTS = (0, 1, 2)                                                                       # how many blocks above the floor the stocking hangs
SOCK = ('sock',)


def stocking_stoat(knit='red'):
    r = Rig('stocking_stoat', 64, seed=317, visible=(3, 4))
    root = r.bone('root')
    stoat = root.bone('stoat', (0, 3, 0))

    def fur(f, dark=0.0):
        f.material(ERMINE[1:], grain=.55, fall=1.0, streak=.25)
        f.bottom[:] = [[f.pick(ERMINE[2:5]) for _ in range(f.w)] for _ in range(f.d)]
    body = stoat.bone('body', (0, 3.4, 1.5))
    body.cube((-1.5, 2, -.5), (3, 3, 6), fur, inflate=.1)
    chest = body.bone('chest', (0, 3.4, 0))
    chest.cube((-1.5, 2, -5.5), (3, 3, 6), fur, inflate=-.06)

    tail = body.bone('tail', (0, 4, 5.2), (16, 0, 0))
    tail.cube((-1, 3.2, 5), (2, 2, 4), fur, inflate=-.22)
    end = tail.bone('tail_end', (0, 4.2, 8.8))

    def tip(f):
        f.material(TIP, grain=.7, fall=.6)
        f.front[:] = [[f.pick(TIP[1:]) for _ in range(f.w)] for _ in range(f.h)]
        for s, near in ((f.right, f.d - 1), (f.left, 0)):                                 # where the black begins it is mixed with white hairs
            s[:, near] = [mix(ERMINE[2], TIP[2], .35 if y % 2 else .75) for y in range(f.h)]
        f.top[-1, :] = [mix(ERMINE[3], TIP[2], .5) for _ in range(f.w)]
    end.cube((-1, 3.2, 8.4), (2, 2, 4), tip, inflate=.06)

    for name, x, z, of in (('fr', -1, -4.4, chest), ('fl', 1, -4.4, chest), ('hr', -1, 4, body), ('hl', 1, 4, body)):
        def paw(f):
            f.material(ERMINE[1:6], grain=.4, fall=.8)
            for a in f.sides():
                a[-1] = [mix(p, ERMINE[0], .45) for p in a[-1]]
        of.bone(f'leg_{name}', (x, 2.6, z)).cube((x - .5 - (.4 if x < 0 else -.4), 0, z - .8), (1, 3, 2 if name[0] == 'h' else 1), paw, inflate=.12)

    head = chest.bone('head', (0, 4.2, -5))

    def face(f):
        f.material(ERMINE[3:], grain=.35, fall=.6)
        f.right[1, 3] = f.left[1, 0] = C('#2a2120')
        f.front[1, 0] = f.front[1, 3] = C('#2a2120')
        f.bottom[:] = [[f.pick(ERMINE[2:5]) for _ in range(f.w)] for _ in range(f.d)]
    head.cube((-2, 3, -8.6), (4, 4, 4), face)

    def muzzle(f):
        f.material(ERMINE[3:], grain=.3, fall=.8)
        f.front[0, :] = C('#b48a84')
        f.front[1, :] = [mix(ERMINE[3], '#b48a84', .12) for _ in range(2)]
    head.cube((-1, 3, -10), (2, 2, 2), muzzle, inflate=.02)
    for side, sx in (('r', -1), ('l', 1)):
        def ear(f):
            f.material(ERMINE[2:], grain=.3)
            f.front[:] = [[mix(p, '#c7a9a0', .55) for p in line] for line in f.front]
        head.bone(f'ear_{side}', (sx * 1.6, 6.8, -6)).cube((sx * 1.7 - 1, 6.4, -6.6), (2, 2, 1), ear, inflate=-.15)

    # what has been lying in the toe since last year. Only one of them is ever to be seen
    held = head.bone('prize', (0, 3.4, -10.4))

    def sweet(f):
        f.material(ramp('#d8d0c4', '#efe9df', n=4), grain=.4)
        for a in f.all():
            h, w = a.shape[:2]
            for y in range(h):
                for x in range(w):
                    if (x + y) % 3 == 0:
                        a[y, x] = f.pick(KNIT['red'][3:])
    held.bone('prize_candy', (0, 3.4, -10.8)).cube((-2, 2.6, -11.6), (4, 1, 1), sweet, inflate=.2)
    held.bone('prize_coin', (0, 3.4, -10.8)).cube((-1.5, 2, -10.9), (3, 3, 1), lambda f: f.material(ramp('#a8741e', '#d9a834', '#f2d469', n=5), grain=.4, fall=.8).stamp('front', 1, 1, ['d'], {'d': '#b98426'}), inflate=-.12)
    held.bone('prize_walnut', (0, 3.4, -10.8)).cube((-1.5, 2, -12.4), (3, 3, 3), walnut_shell, inflate=-.2)

    # the stocking as it stands on its foot. It is as large as the one on the wall, only that there is somebody in it
    sock = root.bone('sock', (0, 0, 0))
    yarn = KNIT[knit]

    def knitted(f):
        f.material(yarn[1:], grain=.45, fall=.7)
        for a in f.sides():
            for y in range(a.shape[0]):
                for x in range(a.shape[1]):
                    if y % 2:
                        a[y, x] = mix(a[y, x], yarn[0], .28)
                    if (x + y // 2) % 3 == 0:
                        a[y, x] = mix(a[y, x], yarn[5], .16)

    def white(f):
        f.material(WOOL, grain=.7, fall=.8)
    foot = sock.bone('foot', (0, 2, 1))
    foot.cube((-2.5, 0, -5), (5, 4, 7), knitted)
    foot.cube((-2.5, 0, 1.6), (5, 4, 1), white, inflate=.12)
    toe = foot.bone('toe', (0, 2, -5))
    toe.cube((-2.5, 0, -7), (5, 4, 2), white, inflate=.1)
    leg = sock.bone('shaft', (0, 4, 0))
    leg.cube((-2.5, 3.8, -2.4), (5, 7, 5), knitted, inflate=-.06)

    def cuff(f):
        white(f)
        f.top[1:-1, 1:-1] = [[mix(yarn[0], '#2a1716', .45) for _ in range(f.w - 2)] for _ in range(f.d - 2)]
    leg.bone('cuff', (0, 10.5, 0)).cube((-3.5, 10.4, -3.4), (7, 3, 7), cuff)
    lump = sock.bone('lump', (0, 5, 0))                                                   # somebody who does not know where the front is
    lump.cube((-3, 3.4, -3), (6, 3, 6), knitted)

    peep = root.bone('peep', (0, 11, 0))                                                  # the tail out of the cuff, or the head out of the toe, when the rest is not to be seen
    pt = peep.bone('peep_tail', (0, 11, .5))
    pt.cube((-1, 11, -.5), (2, 5, 2), fur, inflate=-.22)
    pte = pt.bone('peep_tip', (0, 15.6, .5))
    pte.cube((-1, 15.4, -.5), (2, 4, 2), lambda f: f.material(TIP, grain=.7, fall=-.6), inflate=.06)

    # -------------------------------------------------------------------------------------------------- how it moves
    def show(a, *keys, stoat=None, sock=None, peep=None, lump=None, prize=None):
        """Which of its parts there are when: each a list of (time, seen)."""
        for bone, seen in (('stoat', stoat), ('sock', sock), ('peep_tail', peep), ('lump', lump), ('prize', prize)):
            seen = seen or [(0, bone == 'stoat')]
            line = []
            for k, (t, on) in enumerate(seen):
                if k:
                    line.append((t - .001, FULL if seen[k - 1][1] else NONE))
                line.append((t, FULL if on else NONE))
            line.append((max(a.length, line[-1][0] + .001), line[-1][1]))
            a.scale(bone, *line)
        for bone in ('prize_coin', 'prize_walnut'):                                       # the renderer changes them round
            a.scale(bone, (0, NONE), (a.length, NONE))

    a = r.anim('misc.idle', 5.0, True)
    a.wave('tail', (3, 12, 0), cycles=1).wave('tail_end', (-4, -14, 0), cycles=1)
    a.rot('head', (0, NONE), (.9, NONE), (1.05, (-6, 34, 0)), (1.7, (-6, 34, 0)), (1.85, (-10, -30, 0)), (2.6, (-10, -30, 0)), (2.8, NONE), (3.4, NONE), (3.5, (10, 0, 0)), (3.6, (4, 0, 0)), (3.7, (11, 0, 0)), (3.8, (4, 0, 0)), (3.95, NONE), (5, NONE))
    a.rot('chest', (0, NONE), (.9, NONE), (1.05, (-8, 0, 0)), (2.6, (-8, 0, 0)), (2.85, NONE), (5, NONE))
    a.rot('ear_r', (0, NONE), (1.9, NONE), (1.96, (0, 0, 16)), (2.05, NONE), (5, NONE)).rot('ear_l', (0, NONE), (4.3, NONE), (4.36, (0, 0, -16)), (4.45, NONE), (5, NONE))
    show(a)

    # upright like a peg, and the nose goes round in circles
    UP = -68

    def upright(a, *keys):
        """keys: (time, how upright from 0 to 1). The hind feet stay where they are."""
        a.rot('body', *[(t, (UP * k, 0, 0)) for t, k in keys]).pos('body', *[(t, (0, 1.2 * k, 1.6 * k)) for t, k in keys])
        a.rot('leg_hr', *[(t, (-UP * k, 0, 0)) for t, k in keys]).rot('leg_hl', *[(t, (-UP * k, 0, 0)) for t, k in keys])
        a.rot('leg_fr', *[(t, (62 * k, 0, 0)) for t, k in keys]).rot('leg_fl', *[(t, (58 * k, 0, 0)) for t, k in keys])
        a.rot('tail', *[(t, (52 * k, 0, 0)) for t, k in keys])

    a = r.anim('misc.sniff', 1.6, HOLD)
    upright(a, (0, 0), (.3, 0), (.5, 1.06), (.62, 1), (1.12, 1), (1.36, .45), (1.52, 0), (1.6, 0))     # and down again: nobody leaps from the tips of their toes
    a.pos('stoat', (0, NONE), (1.4, NONE), (1.6, (0, -.4, .6)))
    a.rot('head', (0, NONE), (.12, (14, 0, 0)), (.2, (4, 0, 0)), (.3, (12, 0, 0)), (.5, (54, 0, 0)), *[(.62 + .08 * k, (34 + (6 if k % 2 else -4), 9 * math.sin(k * .9), 0)) for k in range(7)], (1.2, (20, 0, 0)), (1.5, (-32, 0, 0)), (1.6, (-34, 0, 0)))
    a.rot('ear_r', (0, NONE), (.5, (0, 0, 12)), (1.6, (0, 0, 12))).rot('ear_l', (0, NONE), (.5, (0, 0, -12)), (1.6, (0, 0, -12)))
    a.rot('tail_end', (0, NONE), (1.3, NONE), (1.42, (0, 24, 0)), (1.54, (0, -20, 0)), (1.6, NONE))
    show(a)

    WALL = -9.6                                                                           # so far before it hangs the stocking, seen from where it stands
    for h in HEIGHTS:
        a = r.anim(f'misc.leap_{h}', 1.5, HOLD)
        top, up = 16 * h + 13, 16 * h + 21
        a.pos('stoat', (0, (0, -.4, .6)), (.1, (0, -.8, 1.3)), (.18, (0, -.8, 1.3)), (.3, (0, up * .62, WALL * .25)), (.46, (0, up, WALL * .85)), (.56, (0, up - 2, WALL)), (.72, (0, top - 8, WALL)), (1.5, (0, top - 8, WALL)))
        a.rot('stoat', (0, NONE), (.1, (6, 0, 0)), (.18, (10, 0, 0)), (.3, (-74, 0, 0)), (.46, (10, 0, 0)), (.58, (92, 0, 0)), (1.5, (92, 0, 0)))
        a.rot('body', (0, NONE), (.05, (0, 7, 0)), (.1, (0, -7, 0)), (.15, (0, 5, 0)), (.2, NONE), (1.5, NONE)).rot('head', (0, (-34, 0, 0)), (.18, (-34, 0, 0)), (.32, NONE), (1.5, NONE))
        a.rot('ear_r', (0, (0, 0, 12)), (.2, NONE), (1.5, NONE)).rot('ear_l', (0, (0, 0, -12)), (.2, NONE), (1.5, NONE))
        a.rot('tail', (0, NONE), (.16, (10, 0, 0)), (.3, (30, 0, 0)), (.5, (-30, 0, 0)), (.7, NONE), (1.5, NONE))
        for leg, sw in (('hr', 26), ('hl', -26)):
            a.rot(f'leg_{leg}', (0, NONE), (.18, (-26, 0, 0)), (.32, (50, 0, 0)), (.54, (sw, 0, 0)), (.6, (-sw, 0, 0)), (.66, (sw, 0, 0)), (.72, (-sw, 0, 0)), (1.5, NONE))
        a.rot('leg_fr', (0, NONE), (.16, NONE), (.3, (-70, 0, 0)), (.6, (-80, 0, 0)), (1.5, (-80, 0, 0))).rot('leg_fl', (0, NONE), (.16, NONE), (.3, (-70, 0, 0)), (.6, (-80, 0, 0)), (1.5, (-80, 0, 0)))
        # and down comes the stocking, with its foot along the wall as it hung there
        fall = 16 * h + 1
        a.pos('sock', (0, (0, fall, WALL + 1)), (.72, (0, fall, WALL + 1)), (.8, (0, fall + 1, WALL + 1)), (.8 + .07 * (h + 1), (0, 0, WALL * .5)), (1.12, (0, 2.2, WALL * .2)), (1.22, NONE), (1.5, NONE))
        a.rot('sock', (0, (0, 90, 0)), (.72, (0, 90, 0)), (.78, (0, 90, 9)), (.8 + .07 * (h + 1), (0, 60, 0)), (1.2, NONE), (1.28, (0, 0, 5)), (1.36, (0, 0, -3)), (1.5, NONE))
        a.pos('peep', (0, NONE), (1.5, NONE)).rot('peep_tail', (0, NONE), (1.2, (0, 0, -20)), (1.3, (0, 0, 22)), (1.5, NONE))
        a.scale('shaft', (0, FULL), (.72, FULL), (.78, (1, 1.12, 1)), (1.05, (1, 1, 1)), (1.22, (1.1, .84, 1.1)), (1.34, FULL), (1.5, FULL))
        # the tail rides along with it
        track = a.tracks['sock']['position']
        a.pos('peep', *track)
        show(a, stoat=[(0, True), (.72, False)], sock=[(0, False), (.72, True)], peep=[(0, False), (.72, True)])

    def inside(a, **more):
        show(a, **{**dict(stoat=[(0, False)], sock=[(0, True)], peep=[(0, True)]), **more})

    def ride(a, *keys):
        """The stocking and the tail that looks out of it go up and down together. keys: (time, up, squash, lean, sideways)"""
        for b in ('sock', 'peep'):
            a.pos(b, *[(t, (0, u, 0)) for t, u, q, lean, side in keys]).rot(b, *[(t, (lean, 0, side)) for t, u, q, lean, side in keys])
            a.scale(b, *[(t, (2 - q if q < 1 else 1 - (q - 1) * .5, q, 2 - q if q < 1 else 1 - (q - 1) * .5)) for t, u, q, lean, side in keys])
    # the pivot of what looks out of it is the ground, like the stocking's
    peep.pivot = (0, 0, 0)

    a = r.anim('misc.sock_idle', 1.6, True)                                               # where is everybody
    ride(a, (0, 0, 1, 0, 0), (.4, 0, 1.03, 0, 7), (.8, 0, 1, 0, 0), (1.2, 0, 1.03, 0, -7), (1.6, 0, 1, 0, 0))
    a.wave('peep_tail', (0, 0, 22), cycles=2).wave('peep_tip', (0, 0, -20), cycles=2)
    a.scale('lump', (0, NONE), (1.6, NONE))
    inside(a)

    a = r.anim('misc.sock_hop', .6, True)                                                 # a stocking with a tail
    ride(a, (0, 0, 1, 0, 0), (.07, 0, 1.1, 6, 0), (.26, 4.6, 1.06, -3, 0), (.44, 0, .92, -5, 0), (.52, 0, .82, 0, 0), (.6, 0, 1, 0, 0))
    a.rot('peep_tail', (0, NONE), (.12, (32, 0, 0)), (.32, (-14, 0, 0)), (.46, (-22, 0, 0)), (.6, NONE)).rot('peep_tip', (0, NONE), (.17, (32, 0, 0)), (.38, (-26, 0, 0)), (.6, NONE))
    a.rot('toe', (0, NONE), (.26, (16, 0, 0)), (.44, NONE), (.52, (-12, 0, 0)), (.6, NONE))
    inside(a)

    LIES = (86, 0, 0)                                                                     # on its back: the toe up and the cuff behind
    a = r.anim('misc.bump', 1.3, HOLD)
    keys = [(0, 0, 1, 0, 0), (.05, 0, .84, 0, 0), (.12, 0, 1.1, 6, 0), (.22, 5, 1.04, 4, 0), (.3, 3.4, .74, 10, 0), (.42, 1.6, .95, -14, 3), (.58, 0, 1.06, -30, -4), (.72, 0, 1.0, -16, 4), (.9, 0, 1, -34, 0)]
    ride(a, *keys, (1.1, 0, 1, -88, 0), (1.18, 1.0, 1, -80, 0), (1.3, 0, 1, -88, 0))
    for b in ('sock', 'peep'):
        a.pos(b, (0, NONE), (.22, (0, 5, -4)), (.3, (0, 3.4, -5)), (.42, (0, 1.6, -2)), (.58, NONE), (.9, NONE), (1.1, (0, 2.6, 2)), (1.18, (0, 3.4, 2)), (1.3, (0, 2.6, 2)))
    a.rot('peep_tail', (0, NONE), (.3, (-50, 0, 0)), (.45, (30, 0, 0)), (.6, (-20, 0, 30)), (.75, (0, 0, -30)), (.9, (0, 0, 20)), (1.1, (30, 0, 0)), (1.3, (-10, 0, 0)))
    inside(a)

    def lying(a, long):
        for b in ('sock', 'peep'):
            a.pos(b, (0, (0, 2.6, 2)), (long, (0, 2.6, 2))).rot(b, (0, (-88, 0, 0)), (long, (-88, 0, 0)))

    # The tail goes in. Something goes up, turns round, and comes down again
    a = r.anim('misc.lost', 2.8, HOLD)
    lying(a, 2.8)
    a.pos('peep_tail', (0, NONE), (.35, (0, -1.5, 0)), (.42, (0, -1, 0)), (.62, (0, -9, 0)), (2.8, (0, -9, 0))).rot('peep_tail', (0, (-10, 0, 0)), (.2, (0, 0, 24)), (.35, (0, 0, -18)), (.5, NONE), (2.8, NONE))
    a.pos('lump', (0, (0, 3, 0)), (.7, (0, 3, 0)), (1.0, (0, 0, 0)), (1.2, (0, -2.2, 0)), (1.35, (0, -2, -2)), (1.5, (0, 1.2, 0)), (1.75, (0, 3.6, 0)), (1.95, (0, 3.6, 0)), (2.2, (0, -2, 0)), (2.45, (0, -2.6, -3)), (2.8, (0, -2.6, -3)))
    a.rot('lump', (0, NONE), (.7, NONE), (1, (0, 24, 0)), (1.3, (0, -20, 0)), (1.6, (0, 26, 0)), (1.95, (0, -30, 0)), (2.1, (0, 30, 0)), (2.45, NONE), (2.8, NONE))
    a.rot('shaft', (0, NONE), (.7, NONE), (.95, (0, 0, 10)), (1.25, (0, 0, -9)), (1.6, (0, 0, 9)), (1.9, (0, 0, -10)), (2.2, NONE), (2.8, NONE)).rot('foot', (0, NONE), (1.1, NONE), (1.3, (-10, 0, 0)), (1.6, NONE), (2.3, NONE), (2.5, (-9, 0, 0)), (2.62, (6, 0, 0)), (2.8, NONE))
    a.scale('toe', (0, FULL), (2.35, FULL), (2.45, (1, 1, 1.3)), (2.55, FULL), (2.65, (1, 1, 1.4)), (2.8, (1, 1, 1.2)))
    show(a, stoat=[(0, False)], sock=[(0, True)], peep=[(0, True), (.62, False)])
    a.scale('lump', (0, NONE), (.62, NONE), (.75, (.9, .9, .9)), (2.4, (.9, .9, .9)), (2.75, (.7, .7, .7)), (2.8, (.7, .7, .7)))

    # The stocking lies on its back, so that the toe is up. That is where the head comes out: straight up, like out of a chimney
    HEAD_OUT = (0, 7.4, 6.0)

    def out_at_the_toe(a, *keys):
        """keys: (time, how far out from 0 to 1, turn)"""
        a.pos('stoat', *[(t, (HEAD_OUT[0], HEAD_OUT[1] * k - 9 * (1 - k) + 1.4, HEAD_OUT[2] - 1.2)) for t, k, turn in keys])
        a.rot('stoat', *[(t, (-88, 0, turn)) for t, k, turn in keys])

    a = r.anim('misc.wrong_end', 2.8, HOLD)
    lying(a, 2.8)
    out_at_the_toe(a, (0, 0, 0), (.12, .55, 0), (.24, .4, 0), (.4, 1.06, 0), (.5, 1, 0), (2.8, 1, 0))
    a.rot('head', (0, (70, 0, 0)), (.4, (84, 0, 0)), (.75, (84, 0, 0)), (.86, (78, 46, 0)), (1.15, (78, 46, 0)), (1.27, (78, -46, 0)), (1.55, (78, -46, 0)), (1.66, (84, 0, 0)), (1.95, (84, 0, 0)), (2.02, (70, 0, 0)), (2.1, (90, 0, 0)), (2.3, (90, 0, 0)), (2.42, (112, 0, 0)), (2.8, (112, 0, 0)))
    a.rot('ear_r', (0, NONE), (2.0, NONE), (2.08, (0, 0, 28)), (2.8, (0, 0, 20))).rot('ear_l', (0, NONE), (2.0, NONE), (2.08, (0, 0, -28)), (2.8, (0, 0, -20)))
    for leg in ('fr', 'fl'):
        a.rot(f'leg_{leg}', (0, (80, 0, 0)), (.4, (80, 0, 0)), (.6, (-50, 0, 0)), (2.8, (-50, 0, 0)))
    a.scale('toe', (0, (1, 1, 1.2)), (.1, (1.12, 1.12, .5)), (.4, (1.16, 1.16, .4)), (2.8, (1.16, 1.16, .4)))
    # and now it sees whose tail that is, back there
    a.pos('peep_tail', (0, (0, -9, 0)), (1.6, (0, -9, 0)), (1.85, NONE), (2.8, NONE)).rot('peep_tail', (0, NONE), (1.85, (0, 0, 0)), (1.95, (0, 0, 20)), (2.05, NONE), (2.4, NONE), (2.5, (0, 0, -26)), (2.62, (0, 0, 26)), (2.8, NONE))
    show(a, stoat=[(0, True)], sock=[(0, True)], peep=[(0, False), (1.6, True)], prize=[(0, True)])
    a.scale('body', (0, FULL), (2.8, FULL)).scale('tail', (0, NONE), (2.8, NONE)).scale('leg_hr', (0, NONE), (2.8, NONE)).scale('leg_hl', (0, NONE), (2.8, NONE))

    # In the teeth, by the middle and across, as a dog carries a stick that is too long for it: the toe looks back on one side and the cuff sweeps the floor on the other
    ACROSS = dict(pos=(-6.3, 4.2, -12.4), rot=(0, 180, 94))
    a = r.anim('misc.wriggle', 2.7, HOLD)                                                 # out with it, a good shake, and the stocking is thrown up, turned over and caught
    out_, is_out = .7, 1.7                                                                # STEPS_OUT and IS_OUT of the Java: the creature itself goes half a block ahead, and what one sees stays where it is

    def off(t): return 8 * min(1, max(0, (t - out_) / (is_out - out_)))
    def lies(*keys): return [(t, (0, 2.6, 2 + off(t))) for t in keys]
    for b in ('sock', 'peep'):
        a.pos(b, *lies(0, out_, is_out, 2.0), *([(2.16, (0, 12, 7)), (2.3, (-2, 15, -2)), (2.42, (-5, 11, -10)), (2.52, (-6.3, 3.6, -12.4)), (2.6, (-6.3, 4.6, -12.4)), (2.7, ACROSS['pos'])] if b == 'sock' else [(2.7, (0, 2.6, 10))]))
        a.rot(b, (0, (-88, 0, 0)), (2.0, (-88, 0, 0)), *([(2.16, (-60, 40, 10)), (2.3, (-28, 110, 46)), (2.42, (-6, 170, 80)), (2.52, (0, 180, 102)), (2.6, (0, 180, 90)), (2.7, ACROSS['rot'])] if b == 'sock' else [(2.7, (-88, 0, 0))]))
    base = HEAD_OUT[1] + 1.4
    a.pos('stoat', (0, (0, base, 4.8)), (.12, (.6, base + .6, 4.8)), (.24, (-.6, base + 1.6, 4.8)), (.36, (.6, base + 2.4, 4.6)), (.5, (0, base + 6, 2)), (.58, (0, base + 5, -2.4)), (.66, (0, base + .6, -6)), (.75, (0, 0, -8 + off(.75))),
          (.82, (0, -.5, -8 + off(.82))), (.9, (0, 0, -8 + off(.9))), (1.58, (0, 0, -8 + off(1.58))), (1.68, (0, 1.4, 0)), (1.8, (0, 0, 0)), (1.96, (0, -.4, .6)), (2.06, (0, 0, -.6)), (2.16, (0, .6, 0)), (2.28, (0, 1.6, 0)), (2.4, NONE), (2.52, (0, -.6, 0)), (2.62, NONE), (2.7, NONE))
    a.rot('stoat', (0, (-88, 0, 0)), (.12, (-88, 0, 9)), (.24, (-88, 0, -9)), (.36, (-88, 0, 9)), (.5, (-60, 0, 0)), (.66, (20, 0, 0)), (.8, NONE), (1.56, NONE), (1.68, (0, 88, 0)), (1.8, (0, 172, 0)), (2.08, (0, 172, 0)), (2.24, (0, 84, 0)), (2.38, (0, 0, 0)), (2.7, NONE))
    a.rot('head', (0, (112, 0, 0)), (.2, (84, 0, 0)), (.5, (40, 0, 0)), (.8, (12, 0, 0)), (.9, NONE), *[(.98 + .06 * k, (0, 0, 26 * (1 if k % 2 else -1) * (1 - k / 11))) for k in range(9)], (1.52, NONE), (1.6, (0, 34, 0)), (1.8, NONE), (1.92, (26, 0, 0)), (2.0, (22, 0, 0)), (2.12, (-40, 0, 0)), (2.4, (-34, 0, 0)), (2.52, (10, 0, 0)), (2.62, (-12, 0, 0)), (2.7, (-8, 0, 0)))
    a.rot('body', (0, NONE), (.92, NONE), *[(1.0 + .06 * k, (0, 0, 15 * (1 if k % 2 else -1) * (1 - k / 11))) for k in range(9)], (1.56, NONE), (2.7, NONE))
    a.rot('leg_fr', (0, (-50, 0, 0)), (.5, (-50, 0, 0)), (.8, NONE), (2.7, NONE)).rot('leg_fl', (0, (-50, 0, 0)), (.5, (-50, 0, 0)), (.8, NONE), (2.7, NONE))
    a.rot('ear_r', (0, (0, 0, 20)), (.6, NONE), (2.7, NONE)).rot('ear_l', (0, (0, 0, -20)), (.6, NONE), (2.7, NONE)).rot('tail', (0, NONE), (1.6, NONE), (1.72, (0, 30, 0)), (1.9, (20, 0, 0)), (2.24, (10, -34, 0)), (2.5, (26, 0, 0)), (2.7, (20, 0, 0)))
    a.scale('toe', (0, (1.16, 1.16, .4)), (.5, (1.16, 1.16, .4)), (.62, FULL), (2.7, FULL))
    for b in ('tail', 'leg_hr', 'leg_hl'):
        a.scale(b, (0, NONE), (.36, NONE), (.42, FULL), (2.7, FULL))
    a.pos('peep_tail', (0, NONE), (.2, (0, -6, 0)), (.3, (0, -9, 0)), (2.7, (0, -9, 0)))
    show(a, stoat=[(0, True)], sock=[(0, True)], peep=[(0, True), (.3, False)], prize=[(0, True), (1.56, False)])                    # into its cheek with it, it needs its mouth

    # It goes back to its place. One is not a thief
    a = r.anim('misc.drag', .8, True)
    x, y, z = ACROSS['pos']
    a.pos('sock', (0, (x, y, z)), (.2, (x, y + .7, z)), (.4, (x, y, z)), (.6, (x, y + .7, z)), (.8, (x, y, z))).rot('sock', (0, ACROSS['rot']), (.2, (0, 183, 97)), (.4, ACROSS['rot']), (.6, (0, 177, 91)), (.8, ACROSS['rot']))
    a.rot('head', (0, (-8, 0, 0)), (.2, (-13, 0, 3)), (.4, (-8, 0, 0)), (.6, (-13, 0, -3)), (.8, (-8, 0, 0))).rot('tail', (0, (20, 0, 0)), (.4, (26, 8, 0)), (.8, (20, 0, 0)))
    show(a, stoat=[(0, True)], sock=[(0, True)])

    for h in HEIGHTS:
        a = r.anim(f'misc.hang_{h}', 1.2, HOLD)
        up, hook = 16 * h + 6, (0, 16 * h + 1, WALL + 1)
        falls = .3 * math.sqrt(up / 22)                                                   # as fast as anything falls from there
        down = .58 + falls
        a.pos('stoat', (0, NONE), (.12, (0, -.8, 1.5)), (.2, (0, -.8, 1.5)), (.32, (0, up * .7, WALL * .16)), (.42, (0, up, WALL * .3)), (.52, (0, up + .6, WALL * .34)), (.58, (0, up, WALL * .3)),
              *[(.58 + falls * u, (0, up * (1 - u * u), WALL * .3 * (1 - u))) for u in (.4, .7, 1)], (down + .07, (0, -.8, 0)), (down + .18, NONE), (1.2, NONE))
        a.rot('stoat', (0, NONE), (.18, (12, 0, 0)), (.32, (-66, 0, 0)), (.42, (-72, 0, 0)), (.56, (-62, 0, 0)), (down - .04, (8, 0, 0)), (down + .12, NONE), (1.2, NONE))
        a.rot('leg_fr', (0, NONE), (.2, NONE), (.36, (-70, 0, 0)), (.56, (-60, 0, 0)), (down, NONE), (1.2, NONE)).rot('leg_fl', (0, NONE), (.2, NONE), (.36, (-54, 0, 0)), (.56, (-72, 0, 0)), (down, NONE), (1.2, NONE))
        a.rot('tail', (0, (20, 0, 0)), (.2, NONE), (.4, (-24, 0, 0)), (down, (34, 0, 0)), (1.15, NONE), (1.2, NONE)).rot('head', (0, (-8, 0, 0)), (.2, (-20, 0, 0)), (.42, (24, 0, 0)), (.56, (10, 0, 0)), (down, (6, 0, 0)), (down + .2, (-34, 0, 0)), (1.2, (-34, 0, 0)))
        a.pos('sock', (0, ACROSS['pos']), (.2, (x, y - .8, z + 1.5)), (.32, (x * .6, y + up * .75, z + 1.5)), (.44, hook), (1.2, hook)).rot('sock', (0, ACROSS['rot']), (.2, ACROSS['rot']), (.32, (0, 140, 50)), (.44, (0, 90, 0)), (.5, (0, 90, 7)), (1.2, (0, 90, 0)))
        show(a, stoat=[(0, True)], sock=[(0, True), (.5, False)])

    a = r.anim('misc.hung', 1.0, True)                                                    # only for the scenes in Moblab, whose blocks cannot come and go: the stocking as it hangs on its nail
    a.pos('sock', (0, (0, 17, WALL + 1)), (1, (0, 17, WALL + 1))).rot('sock', (0, (0, 90, 0)), (1, (0, 90, 0)))
    show(a, stoat=[(0, False)], sock=[(0, True)])

    a = r.anim('misc.admire', 2.6, HOLD)                                                  # sits up and looks at it from all sides
    upright(a, (0, 0), (.28, 1.05), (.4, 1), (1.95, 1), (2.3, .45), (2.5, 0), (2.6, 0))
    a.rot('head', (0, (-34, 0, 0)), (.3, (60, 0, 0)), (.7, (62, 0, 16)), (1.0, (62, 0, 16)), (1.2, (62, 0, -16)), (1.5, (62, 0, -16)), (1.7, (74, 0, 0)), (1.95, (74, 0, 0)), (2.45, NONE), (2.6, (-6, 0, 0)))
    a.rot('leg_fr', (0, NONE), (.35, (20, 0, 0)), (.8, (14, 0, 0)), (1.2, (26, 0, 0)), (1.95, (20, 0, 0)), (2.45, NONE), (2.6, NONE)).rot('leg_fl', (0, NONE), (.35, (20, 0, 0)), (.8, (26, 0, 0)), (1.2, (14, 0, 0)), (1.95, (20, 0, 0)), (2.45, NONE), (2.6, NONE))
    show(a, prize=[(0, False), (.3, True)])

    a = r.anim('misc.carry', 5.0, True)                                                   # its nose is full
    a.wave('tail', (3, 12, 0), cycles=2).wave('tail_end', (-4, -14, 0), cycles=2).rot('head', (0, (-6, 0, 0)), (5, (-6, 0, 0)))
    show(a, prize=[(0, True)])

    a = r.anim('misc.give', 1.8, HOLD)                                                    # it lays it down, and pushes it a little nearer with its nose
    a.rot('chest', (0, NONE), (.3, (14, 0, 0)), (.9, (14, 0, 0)), (1.2, (8, 0, 0)), (1.45, NONE), (1.8, NONE)).rot('head', (0, (-6, 0, 0)), (.3, (22, 0, 0)), (.55, (22, 0, 0)), (.7, (10, 0, 0)), (.85, (26, 0, 0)), (1.05, (26, 0, 0)), (1.3, (-24, 0, 0)), (1.6, (-24, 0, 0)), (1.8, NONE))
    a.pos('chest', (0, NONE), (.7, NONE), (.85, (0, 0, -1)), (1.05, (0, 0, -1)), (1.3, NONE), (1.8, NONE))
    show(a, prize=[(0, True), (.5, False)])
    return r


NUT = ramp('#6e4a2b', '#8b6239', '#a67a4a', '#bd9360', n=6)


def walnut_shell(f):
    """Two halves and a seam, and furrows that run from one end to the other."""
    f.material(NUT[1:], grain=.8, fall=.9)
    for a in f.sides():
        h, w = a.shape[:2]
        for y in range(h):
            for x in range(w):
                if (x * 2 + y) % 5 == 0:
                    a[y, x] = mix(a[y, x], NUT[0], .5)
    f.front[:, f.w // 2] = [mix(p, NUT[0], .7) for p in f.front[:, f.w // 2]]


# ------------------------------------------------------------------------------------------------------ rimecracker
# He belongs to the same regiment as those in red, only that he stood in the corridor before the kitchens, and there one wears green.
COAT = dict(ice=ramp('#22362c', '#2c4437', '#375243', '#456250', n=6), warm=ramp('#1f4030', '#2a543d', '#35694b', '#457d5b', n=6))
BREECHES = dict(ice=ramp('#7d7565', '#938a77', '#a69d89', n=5), warm=ramp('#a08c66', '#bba67c', '#cfbc93', n=5))
LEATHER = dict(ice=ramp('#231d1a', '#2f2823', '#3d342d', n=5), warm=ramp('#2a1f18', '#3b2b20', '#4e3a2a', n=5))
WOODEN = dict(ice=ramp('#7c6a57', '#907c67', '#a38e78', n=5), warm=ramp('#b0845a', '#cb9f72', '#deb88c', n=5))
BRASS = dict(ice=ramp('#5a4a2c', '#7a6538', '#978049', n=5), warm=ramp('#7a5218', '#b98a30', '#e6bf5c', n=5))
BEARD = ramp('#aaa79c', '#c1beb2', '#d3d0c5', '#e2dfd5', n=6)
RIME = ramp('#93abb0', '#afc3c5', '#c9d8d8', '#dfe9e7', n=6)
ICE = ramp('#6f8d96', '#88a5ac', '#a4bdc1', '#c0d3d4', n=6)


def nutcracker(name, frozen):
    kind = 'ice' if frozen else 'warm'
    coat, breeches, leather, wood, brass = (p[kind] for p in (COAT, BREECHES, LEATHER, WOODEN, BRASS))
    r = Rig(name, 128, seed=823, visible=(4, 4))
    root = r.bone('root')
    hips = root.bone('hips', (0, 13, 0))

    def dusted(f, much=.4, deep=2):
        """Rime from above. Whoever has been let out of the ice has none."""
        if frozen:
            f.frost(RIME[1:5], much, depth=deep)

    for side, sx in (('r', -1), ('l', 1)):
        leg = hips.bone(f'leg_{side}', (sx * 2.5, 13, 0))

        def shin(f):
            f.material(breeches, grain=.5, fall=.8)
            f.rows(f.h - 1, f.h, breeches[:2])
        leg.cube((sx * 2.5 - 2, 6, -2), (4, 7, 4), shin, mirror=sx > 0, share='shin')

        def boot(f):
            f.material(leather, grain=.5, fall=.6, top=.9)
            f.rows(0, 1, brass[1:3])
            f.rows(f.h - 1, f.h, leather[:1])
            dusted(f, .1, 1)
        leg.cube((sx * 2.5 - 2.5, 0, -2.5), (5, 6, 5), boot, mirror=sx > 0, share='boot')
        leg.cube((sx * 2.5 - 2.5, 0, -4.5), (5, 2, 2), lambda f: f.material(leather, grain=.5, top=1.1), mirror=sx > 0, share='toe')

    torso = hips.bone('torso', (0, 13, 0))

    def tunic(f):
        f.material(coat, grain=.5, fall=.9)
        for y in (2, 5, 8):                                                               # three rows of cord, and the buttons they are looped over
            f.front[y, 1:f.w - 1] = [mix(coat[3], brass[2], .75) for _ in range(f.w - 2)]
            f.front[y, 4] = f.front[y, 5] = brass[4]
            f.front[y, 1] = f.front[y, f.w - 2] = brass[3]
        f.rows(f.h - 2, f.h, leather[1:4])
        f.front[f.h - 2, 4:6] = brass[3]
        f.front[f.h - 1, 4:6] = brass[2]
        dusted(f)
    torso.cube((-5, 12, -3), (10, 13, 6), tunic)

    def skirt(f):
        f.material(coat, grain=.5, fall=.8)
        f.rows(f.h - 1, f.h, brass[1:3])
    torso.cube((-5, 9, -3), (10, 4, 6), skirt, inflate=.3)

    for side, sx in (('r', -1), ('l', 1)):
        arm = torso.bone(f'arm_{side}', (sx * 6.5, 23.5, 0))

        def sleeve(f):
            f.material(coat, grain=.5, fall=.9)
            f.rows(f.h - 3, f.h - 2, brass[1:4])
        arm.cube((sx * 6.5 - 1.5, 14, -2), (3, 10, 4), sleeve, mirror=sx > 0, share='sleeve')
        arm.cube((sx * 6.5 - 1.5, 11.5, -2), (3, 3, 4), lambda f: f.material(wood, grain=.4, fall=.6), mirror=sx > 0, share='hand', inflate=-.06)

        def epaulette(f):
            f.material(brass, grain=.5, fall=.8)
            for a in f.sides():
                a[-1, ::2] = [mix(p, brass[0], .7) for p in a[-1, ::2]]
            dusted(f, .6, 1)
        arm.cube((sx * 6.5 - 2.5, 23, -2.5), (5, 2, 5), epaulette, mirror=sx > 0, share='epaulette')

    head = torso.bone('head', (0, 25, 0))
    head.cube((-3.5, 24.6, -2.5), (7, 2, 5), lambda f: f.material(brass, grain=.4))        # the collar

    def skull(f):
        f.material(wood, grain=.4, fall=.5)
        f.back[:] = [[f.pick(BEARD[1:5]) for _ in range(f.w)] for _ in range(f.h)]
        for s, cut in ((f.right, slice(0, 5)), (f.left, slice(3, 8))):
            s[:, cut] = [[f.pick(BEARD[1:5]) for _ in range(5)] for _ in range(f.h)]
        dark, brow = C('#17191b'), wood[0]
        if frozen:                                                                        # two holes in which nobody is at home
            for x in (1, 7):
                f.front[1, x:x + 2] = dark
                f.front[2, x:x + 2] = mix(dark, wood[0], .2)
            f.front[0, 1:3] = f.front[0, 7:9] = mix(brow, dark, .3)
        else:
            f.front[1, 2] = f.front[1, 7] = C('#2a1d15')
            f.front[2, 2] = f.front[2, 7] = C('#2a1d15')
            f.front[0, 1:4] = f.front[0, 6:9] = [mix('#4a3324', wood[1], .2) for _ in range(3)]
            f.front[3, 1:3] = f.front[3, 7:9] = mix(wood[3], '#c98a6a', .5)
        dusted(f, .3, 1)
    head.cube((-5, 31, -4), (10, 5, 8), skull)
    head.cube((-1, 31.4, -5.6), (2, 3, 2), lambda f: f.material(wood[1:], grain=.3, fall=.8))   # a nose

    def upper(f):                                                                         # a moustache that is carved, and the upper row of teeth
        f.material(ramp('#33261c', '#463526', '#56432f', n=5), grain=.5, fall=.6)
        if frozen:
            f.frost(RIME[1:4], .3, depth=1)
        f.front[-1, 1:-1] = [mix('#cfc9b8', '#8c8674', .25 if x % 2 else 0) for x in range(f.w - 2)]
    head.cube((-5, 29, -4.4), (10, 2, 7), upper, inflate=.02)

    def throat(f):
        f.flat('#1c1512')
        f.speckle('#271d18', .4)
    head.cube((-4, 26, .2), (8, 6, 3), throat)
    nut = head.bone('nut', (0, 28, -1.6))
    nut.cube((-1.5, 26.6, -2.9), (3, 3, 3), walnut_shell, inflate=-.1)

    # It goes from the teeth down to the chest, and is as wide as the whole head. That is what he was made for
    jaw = head.bone('jaw', (0, 29, 2.6))

    def plank(f):
        f.material(wood, grain=.45, fall=.7)
        f.top[:] = [[mix('#241a15', wood[0], .15) for _ in range(f.w)] for _ in range(f.d)]
        f.top[-2:, 1:-1] = [[mix('#cfc9b8', '#8c8674', .25 if x % 2 else 0) for x in range(f.w - 2)] for _ in range(2)]
        f.front[0, 1:-1] = [mix('#cfc9b8', '#8c8674', .3 if x % 2 else .05) for x in range(f.w - 2)]
        for s in (f.right, f.left):
            s[:, f.d // 2:] = [[mix(p, wood[0], .25) for p in line] for line in s[:, f.d // 2:]] if s is f.right else s[:, f.d // 2:]
    jaw.cube((-5, 25, -4.6), (10, 4, 7), plank, inflate=-.04)

    def beard(f):
        f.material(BEARD, grain=.7, fall=.9, streak=.6)
        f.tatter(2)
        dusted(f, .1, 1)
    jaw.cube((-4, 18, -5.4), (8, 8, 2), beard)
    jaw.bone('bite', (0, 29.4, -4))                                                        # here he has it

    hat = head.bone('hat', (0, 36, 0))

    def shako(f):
        f.material(leather, grain=.5, fall=.5, top=.8)
        f.rows(f.h - 1, f.h, brass[1:4])
        f.rows(0, 1, brass[1:3])
        f.stamp('front', 3, 2, ['.gg.', 'gGGg', 'gGGg', '.gg.'], {'G': brass[4], 'g': brass[2]})
        dusted(f, .6, 2)
    hat.cube((-4.5, 35.6, -4.5), (9, 8, 9), shako)
    hat.cube((-4.5, 35.7, -6.8), (9, 1, 3), lambda f: f.material(leather, grain=.4, top=1.3), inflate=-.02)

    # The lever. Up, and the mouth is open; down, and something breaks
    lever = head.bone('lever', (0, 29.5, 4.2))

    def handle(f):
        f.material(wood, grain=.5, fall=.5)
        if not frozen:
            return
        f.speckle(RIME[3], .06)
    lever.cube((-1.5, 28, 3.6), (3, 3, 3), lambda f: f.material(brass, grain=.5, fall=.6))
    lever.cube((-1.5, 17, 4.4), (3, 12, 1), handle)
    lever.cube((-2, 11, 4.4), (4, 7, 1), handle, inflate=.12)                             # a board that gets wider, so that one's whole hand fits on it

    if frozen:
        def ice(f):
            f.material(ICE[1:], grain=.8, fall=.9, top=1)
            for a in f.all():                                                             # light where it is thick, and streaks in it
                h, w = a.shape[:2]
                for y in range(h):
                    for x in range(w):
                        a[y, x, 3] = 118 + int(26 * ((x + y) % 5 == 0)) + int(40 * (y == 0))
            f.bottom[..., 3] = 96

        def drop_(f):
            f.material(ICE[2:], grain=.6, fall=-.8)
            f.alpha(168)

        def icicle(of, x, y, z, long):
            """Two boxes, the lower one thinner by half and turned on its edge: a point, whichever way one looks at it."""
            of.cube((x - 1, y - long, z - 1), (2, long, 2), drop_, inflate=-.2)
            of.cube((x - .5, y - long - 2, z - .5), (1, 3, 1), drop_, inflate=-.06)
        # what he stands in, in three pieces. Each of them comes off at a blow
        right, left, breast = (torso.bone(f'ice_{k}', (x, 20, 0)) for k, x in ((0, -6), (1, 6), (2, 0)))
        right.cube((-9.4, 6, -3.4), (5, 20, 7), ice, inflate=.1)
        left.cube((4, 15.4, -3.4), (5, 10, 7), ice, inflate=.1)
        breast.cube((-4.4, 11.4, -4.2), (9, 9, 8), ice)
        for of, x, y, z, long in ((right, -7.6, 6, -1.8, 2), (right, -6.2, 6, 1.6, 1), (left, 7.2, 15.4, -1.6, 4), (left, 5.8, 15.4, 1.8, 2), (breast, -2.4, 11.4, -3, 2), (breast, 2.2, 11.4, -2.8, 3)):
            icicle(of, x, y, z, long)
        cap = hat.bone('ice_hat', (0, 43, 0))
        cap.cube((-4, 43.2, -4), (8, 2, 8), ice, inflate=.3)
        cap.cube((-2, 45, -3), (5, 1, 5), ice, inflate=.1)
        for x, z, long in ((-4.2, -5, 2), (4, -5.4, 1)):
            icicle(hat.bone(f'drip_{long}', (x, 36, z)), x, 35.8, z, long)

    # -------------------------------------------------------------------------------------------------- how he moves
    OPEN, WIDE = 104, 9                                                                   # the lever up, the jaw down: the one is always as far as the other

    def mouth(a, *keys):
        """keys: (time, how wide from 0 to 1)"""
        a.rot('jaw', *[(t, (WIDE * k, 0, 0)) for t, k in keys]).pos('jaw', *[(t, (0, -5.4 * k, -1.4 * k)) for t, k in keys]).rot('lever', *[(t, (OPEN * k, 0, 0)) for t, k in keys])
    return r, mouth


def shut(t0, n, step, least, much):
    """A lever that has been standing in the ice goes up in jerks. Each one holds for a moment."""
    keys = [(t0, 0)]
    for k in range(n):
        t = t0 + step * (k + 1)
        keys += [(t - .05, k / n), (t, (k + 1) / n + .05), (t + .06, (k + 1) / n)]
    return keys


def rimecracker():
    r, mouth = nutcracker('rimecracker', True)
    a = r.anim('misc.idle', 6.0, True)                                                    # nothing. Then the lever twitches
    a.wave('torso', (.5, 0, 0)).rot('head', (0, NONE), (2.4, NONE), (2.5, (0, 5, 0)), (4.6, (0, 5, 0)), (4.7, NONE), (6, NONE))
    mouth(a, (0, 0), (3.2, 0), (3.26, .12), (3.36, .03), (3.44, .1), (3.6, 0), (6, 0))

    a = r.anim('attack.raise', 1.2, HOLD)
    mouth(a, *shut(.05, 5, .21, 0, 1), (1.2, 1))
    a.rot('torso', (0, NONE), (.3, (-3, 0, 0)), (.7, (-6, 0, 0)), (1.04, (-9, 0, 0)), (1.2, (10, 0, 0))).rot('arm_r', (0, NONE), (1.04, NONE), (1.2, (-4, 0, 0)))
    a.rot('head', (0, NONE), *[(.05 + .21 * (k + 1), (-1.5 * (k + 1), 3 * (1 if k % 2 else -1), 0)) for k in range(5)], (1.2, (-12, 0, 0)))

    a = r.anim('attack.gape', 1.0, True)                                                  # this is how he comes
    mouth(a, (0, 1), (.25, .96), (.5, 1), (.75, .96), (1, 1))
    a.rot('torso', (0, (10, 0, 0)), (1, (10, 0, 0))).rot('head', (0, (-12, 0, 0)), (1, (-12, 0, 0)))
    a.rot('arm_r', (0, (-4, 0, 0)), (1, (-4, 0, 0)))

    a = r.anim('attack.snap', .5, HOLD)
    mouth(a, (0, 1), (.05, 1.07), (.1, .7), (.15, 0), (.2, .07), (.27, 0), (.5, 0))
    a.rot('torso', (0, (10, 0, 0)), (.05, (4, 0, 0)), (.13, (24, 0, 0)), (.24, (16, 0, 0)), (.5, (12, 0, 0))).rot('head', (0, (-12, 0, 0)), (.13, (2, 0, 0)), (.24, (-4, 0, 0)), (.5, (-4, 0, 0)))

    a = r.anim('attack.shut', 1.9, HOLD)                                                  # nothing between his teeth but his teeth. Now
    mouth(a, (0, 0), (.4, 0), (.46, .06), (.56, 0), (.8, 0), (.86, .08), (.96, 0), (1.2, 0), (1.26, .08), (1.36, 0), (1.9, 0))
    a.rot('torso', (0, (12, 0, 0)), (1.5, (12, 0, 0)), (1.9, NONE)).rot('head', (0, (-4, 0, 0)), (.46, (-9, 0, 0)), (.56, (-4, 0, 0)), (.86, (-10, 0, 0)), (.96, (-4, 0, 0)), (1.26, (-10, 0, 0)), (1.36, (-4, 0, 0)), (1.9, NONE))

    a = r.anim('attack.crack', .7, HOLD)                                                  # a blow on closed teeth
    mouth(a, (0, 0), (.08, .16), (.2, 0), (.7, 0))
    a.rot('torso', (0, (12, 0, 0)), (.08, (-14, 0, 6)), (.24, (-8, 0, -4)), (.45, (-3, 0, 2)), (.7, NONE)).rot('head', (0, (-4, 0, 0)), (.08, (-20, 14, 0)), (.3, (-6, -8, 0)), (.7, NONE))

    a = r.anim('attack.catch', .8, HOLD)                                                  # he has it, and turns it out of one's hand
    mouth(a, (0, 1), (.05, .84), (.15, .1), (.21, .22), (.28, .14), (.8, .14))
    a.rot('torso', (0, (10, 0, 0)), (.1, (16, 0, 0)), (.3, (4, 34, 0)), (.42, (2, 38, 0)), (.7, NONE), (.8, NONE)).rot('head', (0, (-12, 0, 0)), (.1, NONE), (.3, (-6, 26, -14)), (.45, (-6, 28, -14)), (.75, NONE), (.8, NONE))

    a = r.anim('misc.hold', 2.0, True)
    mouth(a, (0, .14), (2, .14))
    a.wave('head', (0, 4, 2)).wave('torso', (.6, 0, 0), phase=.3)

    a = r.anim('attack.chop', 1.5, HOLD)                                                  # it was not made for this, and neither was he
    mouth(a, (0, .14), (1.5, .14))
    # He lifts the point of it over his shoulder, steps in, and lets it come down across: the head falls over to the other side, and the rest of him goes after it
    a.rot('torso', (0, NONE), (.4, (-9, -18, -5)), (.78, (-12, -24, -8)), (.86, (-6, -16, -4)), (.95, (12, 6, 5)), (1.04, (18, 18, 8)), (1.2, (16, 20, 7)), (1.5, NONE))
    a.rot('head', (0, NONE), (.4, (-6, -14, 22)), (.7, (-10, -18, 28)), (.78, (-10, -20, 30)), (.86, (-4, -12, 16)), (.95, (10, 8, -14)), (1.04, (14, 14, -22)), (1.2, (12, 14, -19)), (1.5, NONE))
    a.rot('leg_r', (0, NONE), (.6, (6, 0, 0)), (.78, (-20, 0, 0)), (.95, (-16, 0, 0)), (1.2, (-14, 0, 0)), (1.5, NONE)).rot('leg_l', (0, NONE), (.6, NONE), (.95, (14, 0, 0)), (1.2, (12, 0, 0)), (1.5, NONE))
    a.rot('arm_r', (0, NONE), (.5, (16, 0, 0)), (.8, (20, 0, 0)), (1.0, (-24, 0, 0)), (1.2, (-18, 0, 0)), (1.5, NONE)).rot('arm_l', (0, NONE), (.5, (-14, 0, 0)), (.8, (-18, 0, 0)), (1.0, (16, 0, 0)), (1.2, (12, 0, 0)), (1.5, NONE))

    a = r.anim('attack.spit', .8, HOLD)                                                   # out, and the lever goes up by itself
    mouth(a, (0, .14), (.1, .3), (.18, 1.1), (.26, 1), (.55, .9), (.8, 0))
    a.rot('torso', (0, NONE), (.14, (-8, 0, 0)), (.24, (10, 0, 0)), (.5, (4, 0, 0)), (.8, NONE)).rot('head', (0, NONE), (.14, (-10, 0, 0)), (.24, (12, 0, 0)), (.8, NONE))

    a = r.anim('attack.jam', 3.0, HOLD)                                                   # there is something between them that does not give
    mouth(a, (0, 1), (.06, .5), (.4, .5), (.46, .42), (.52, .5), (.8, .5), (.86, .4), (.92, .5), (1.2, .5), (1.26, .4), (1.32, .5), (1.4, .4), (1.46, .5), (1.54, .4), (1.6, .5), (2.4, .5), (2.5, 1), (2.7, 1), (3.0, 0))
    a.rot('head', (0, (-12, 0, 0)), (.08, NONE), (.8, NONE), *[(.9 + .1 * k, (4, 20 * (1 if k % 2 else -1), 0)) for k in range(8)], (1.8, NONE), (2.2, (10, 0, 0)), (2.5, (-14, 0, 0)), (3, NONE))
    a.rot('torso', (0, (10, 0, 0)), (.08, (14, 0, 0)), (1.8, (6, 0, 0)), (2.3, (12, 0, 0)), (3, NONE))
    a.rot('arm_r', (0, NONE), (.9, NONE), (1.0, (-14, 0, 0)), (1.2, (-6, 0, 0)), (1.4, (-14, 0, 0)), (2.2, NONE), (3, NONE))

    a = r.anim('misc.pulled', 2.2, HOLD)                                                  # somebody has pulled the lever, and somebody pulled it for him for a hundred years
    mouth(a, (0, .14), (.08, .5), (.2, 1.1), (.3, 1), (1.66, 1), (1.76, .9), (1.88, .5), (2.0, 0), (2.06, .08), (2.13, 0), (2.2, 0))
    a.rot('torso', (0, NONE), (.16, (-14, 0, 0)), (.4, (-9, 0, 0)), (1.8, (-9, 0, 0)), (2.2, NONE)).rot('head', (0, NONE), (.16, (-16, 0, 0)), (.4, (-10, 0, 0)), (1.8, (-10, 0, 0)), (2.2, NONE))

    a = r.anim('misc.two_off', 1.0, True)                                                 # only for the scene in Moblab: what the renderer leaves away after two blows on his teeth
    for piece in ('ice_0', 'ice_1', 'ice_hat'):
        a.scale(piece, (0, NONE), (1, NONE))

    a = r.anim('attack.butt', .8, HOLD)
    a.rot('torso', (0, NONE), (.24, (-16, 0, 0)), (.36, (28, 0, 0)), (.5, (24, 0, 0)), (.8, NONE)).rot('head', (0, NONE), (.24, (-14, 0, 0)), (.36, (18, 0, 0)), (.8, NONE))
    mouth(a, (0, 0), (.8, 0))
    return r


def thawed_guard():
    """The same one, an ice age later. Whoever he was cracking that nut for has long gone to bed. There is somebody else."""
    r, mouth = nutcracker('thawed_guard', False)
    body = r.by_name
    palm = body['arm_r'].bone('kernel', (-6.5, 11.5, 0))

    def halves(f):
        f.material(ramp('#b98c56', '#d1a870', '#e3c391', n=5), grain=.8, fall=.6)
    palm.cube((-8.4, 10.2, -1.6), (2, 1, 3), halves, inflate=.1)
    palm.cube((-6.2, 10.2, -1.4), (2, 1, 3), halves, inflate=.06)
    a = r.anim('misc.idle', 4.0, True)
    a.wave('torso', (.8, 0, 0)).wave('head', (0, 3, 0), phase=.1)
    mouth(a, (0, 0), (4, 0))
    a.scale('nut', (0, NONE), (4, NONE)).scale('kernel', (0, NONE), (4, NONE))

    a = r.anim('misc.thanks', 9.4, HOLD)
    # The ice falls. He looks at one hand and at the other one: they move
    a.rot('arm_r', (0, NONE), (.8, NONE), (1.3, (-66, 0, 0)), (2.0, (-66, 0, 0)), (2.3, (-20, 0, 0)), (3.0, NONE), (4.4, NONE), (5.0, (-72, 0, 0)), (6.5, (-72, 0, 0)), (6.8, NONE), (7.05, (-118, -38, 6)), (8.4, (-118, -38, 6)), (8.8, NONE), (9.4, NONE))
    a.rot('arm_l', (0, NONE), (1.5, NONE), (1.9, (-60, 0, 0)), (2.5, (-60, 0, 0)), (2.9, NONE), (9.4, NONE))
    a.rot('head', (0, (10, 0, 0)), (.8, (10, 0, 0)), (1.2, (22, 24, 0)), (1.7, (22, 24, 0)), (2.0, (22, -22, 0)), (2.5, (22, -22, 0)), (2.9, (-4, 0, 0)), (3.3, (-4, 0, 0)), (3.7, NONE), (4.3, NONE), (4.6, (20, 16, 0)), (5.0, (0, 0, 0)), (6.0, (4, 0, 0)), (6.5, NONE), (7.05, (-6, 0, 0)), (8.4, (-6, 0, 0)), (8.8, NONE), (9.4, NONE))
    a.rot('torso', (0, (8, 0, 0)), (.9, (8, 0, 0)), (1.4, NONE), (4.4, NONE), (5.0, (12, 0, 0)), (6.4, (12, 0, 0)), (6.8, (-3, 0, 0)), (8.6, (-3, 0, 0)), (9, NONE), (9.4, NONE))
    # There is something in his mouth. There has been all the time. One knows how this goes: up, and down
    mouth(a, (0, .06), (2.9, .06), (3.3, .75), (3.62, .8), (3.7, 0), (3.78, .1), (3.86, 0), (9.4, 0))
    a.scale('nut', (0, FULL), (3.7, FULL), (3.72, NONE), (9.4, NONE)).scale('kernel', (0, NONE), (4.5, NONE), (4.62, FULL), (6.3, FULL), (6.35, NONE), (9.4, NONE))

    a = r.anim('misc.march', .8, True)                                                    # his post is up there
    swing = 34
    a.rot('leg_r', (0, (-swing, 0, 0)), (.4, (swing, 0, 0)), (.8, (-swing, 0, 0))).rot('leg_l', (0, (swing, 0, 0)), (.4, (-swing, 0, 0)), (.8, (swing, 0, 0)))
    a.rot('arm_r', (0, (30, 0, 0)), (.4, (-46, 0, 0)), (.8, (30, 0, 0))).rot('arm_l', (0, (-46, 0, 0)), (.4, (30, 0, 0)), (.8, (-46, 0, 0)))
    a.pos('root', (0, NONE), (.2, (0, .8, 0)), (.4, NONE), (.6, (0, .8, 0)), (.8, NONE)).rot('head', (0, (-3, 0, 0)), (.8, (-3, 0, 0)))
    mouth(a, (0, 0), (.8, 0))
    a.scale('nut', (0, NONE), (.8, NONE)).scale('kernel', (0, NONE), (.8, NONE))
    return r


# ------------------------------------------------------------------------------------------------------ what there is of them
SHELL = ramp('#6f4c2c', '#8a6238', '#a67b4a', '#c0965f', n=6)
KERNEL = ramp('#a67c46', '#c49a60', '#dcb980', '#ecd3a2', n=6)


def picture(rows, tones, seed):
    """Letters and what they are painted with: a ramp, brighter toward the upper left."""
    rng, img = np.random.default_rng(seed), np.zeros((16, 16, 4), np.uint8)
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != '.':
                tone = tones[c]
                k = (len(tone) - 1) * (.5 + (14 - x - y) * .035) + rng.normal(0, .55)
                img[y, x] = C(tone[int(np.clip(round(k), 0, len(tone) - 1))])
    return Image.fromarray(img)


def walnut_icon():
    return picture(['................', '................', '................', '......ss........', '....ssssss......', '...ssssssdss....', '...sssdssdsss...', '..ssdssssdssss..', '..sssssssdsdss..', '..sssdsssdssss..', '...ssssdsdsss...',
                    '...sssssdssds...', '....sssssdss....', '......ssss......', '................', '................'], dict(s=SHELL, d=SHELL[:2]), 7)


def halves_icon():
    return picture(['................', '................', '................', '...sss..........', '..skkks.........', '.skkdkks........', '.skdkkks..sss...', '.skkdkks.skkks..', '.skkkdks.kkdkks.', '..skdks.skdkkks.', '...sss..skkdkks.', '........skkkdks.',
                    '.........skdks..', '..........sss...', '................', '................'], dict(s=SHELL, k=KERNEL, d=KERNEL[:2]), 11)


FELT, PLATE, SHINE = LEATHER['warm'], BRASS['warm'], BRASS['warm'][3:]


def cap_icon():
    return picture(['................', '................', '...bbbbbbbbb....', '...fffffffff....', '...fffffffff....', '...ffffggfff....', '...fffgGGgff....', '...fffgGGgff....', '...ffffggfff....', '...fffffffff....', '...fffffffff....', '...bbbbbbbbb....',
                    '..vvvvvvvvvvv...', '.vvvvvvvvvvvv...', '................', '................'], dict(b=PLATE, f=FELT, g=PLATE[:3], G=SHINE, v=FELT[2:]), 3)


def cap_skin():
    """All of the cap on one picture, 32 pixels square: the front, a side, the top, the peak."""
    rng, img = np.random.default_rng(19), np.zeros((32, 32, 4), np.uint8)

    def fill(x0, y0, w, h, tone, fall=0.0):
        for y in range(h):
            for x in range(w):
                img[y0 + y, x0 + x] = C(tone[int(np.clip(round((len(tone) - 1) * .5 + (.5 - y / h) * fall + rng.normal(0, .6)), 0, len(tone) - 1))])
    fill(0, 0, 9, 8, FELT, 1)
    fill(9, 0, 9, 8, FELT, 1)
    fill(18, 0, 9, 9, FELT[1:])
    fill(0, 9, 9, 3, FELT[2:])
    for x0 in (0, 9):
        fill(x0, 0, 9, 1, PLATE[1:3])
        fill(x0, 7, 9, 1, PLATE[1:4])
    for y, row in enumerate(('.gg.', 'gGGg', 'gGGg', '.gg.')):
        for x, c in enumerate(row):
            if c != '.':
                img[2 + y, 3 + x] = C(PLATE[4] if c == 'G' else PLATE[2])
    return Image.fromarray(img)


def cap_model():
    """It sits on a head: one pixel of a head is 1.6 of a model, and the head ends at 14.4."""
    def box(a, b, faces):
        return {'from': a, 'to': b, 'faces': {side: {'uv': [v / 2 for v in uv], 'texture': '#cap'} for side, uv in faces.items()}}
    side, top = [9, 0, 18, 8], [18, 0, 27, 9]
    return {'textures': {'cap': FB + 'item/thankful_nutcrackers_cap_worn', 'particle': FB + 'item/thankful_nutcrackers_cap_worn'}, 'elements': [
        box([1.0, 12.6, 1.0], [15.0, 25.0, 15.0], {'north': [0, 0, 9, 8], 'south': side, 'east': side, 'west': side, 'up': top, 'down': top}),
        box([1.2, 12.7, -2.4], [14.8, 14.1, 1.0], {'north': [0, 11, 9, 12], 'east': [0, 11, 2, 12], 'west': [0, 11, 2, 12], 'up': [0, 9, 9, 12], 'down': [0, 9, 9, 12]})]}


def keepsake(key, item, chance):
    """Something that tells who it was: a thing of the game with a name of its own and a line below it."""
    pool = drop(item, 1, 1, chance=chance)
    pool['entries'][0]['modifier'] = [{'type': 'minecraft:set_name', 'target': 'item_name', 'name': {'translate': key}},
                                      {'type': 'minecraft:set_lore', 'mode': 'append', 'lore': [{'translate': key + '.lore', 'color': 'gray', 'italic': True}]}]
    return pool


B = '................'
CREATURES = {
    'stocking_stoat': dict(
        name='Stocking Stoat', rig=stocking_stoat,
        voice={'ambient': ('Stocking Stoat chatters', loan('entity.fox.ambient', .5, 1.9)), 'hurt': ('Stocking Stoat squeaks', loan('entity.rabbit.hurt', .8, 1.3)), 'death': ('Stocking Stoat dies', loan('entity.rabbit.death', .8, 1.3))},
        sounds={'sniff': ('Something is smelled', loan('entity.fox.sniff', 1, 1.3)), 'leap': ('Stocking Stoat leaps', loan('entity.rabbit.jump', 1, 1.1)), 'hop': ('A stocking hops', loan('block.wool.step', 1, 1.2)),
                'bump': ('A stocking bumps into something', loan('block.wool.hit', 1.2, .8), loan('entity.rabbit.hurt', .4, 1.7)), 'lost': ('Somebody is looking for the way out', loan('block.wool.place', .8, 1.2)),
                'out': ('Somebody comes out at the wrong end', loan('item.bundle.remove_one', 1.2, .9)), 'give': ('Stocking Stoat gives something away', loan('item.bundle.drop_contents', .7, 1.4))},
        loot=[drop('minecraft:string', 0, 1), drop('candy_stick', 1, 1, chance=.1)],
        egg=('#efeae0', [('#ddd6ca', 6), ('#fbf8f2', 5)], ([
            B, B, '....w...w.......', '....ww.ww.......', '....wwwww.......', '....wkwkw.......', '....wwpww.......', '...iiiiiiii.....', '...iiiiiiii.....', '....rrrrrr......', '....rrrrrr......', '....rrrrrrrr....', '....rrrrrrrrr...', '.....rrrrrrrr...', B, B],
            dict(w='#fffdf8', k='#1f1a1b', p='#c79a94', i='#dcd3c4', r='#a2342e')))),
    'rimecracker': dict(
        name='Rimecracker', rig=rimecracker,
        voice={'ambient': ('Rimecracker creaks', loan('entity.creaking.twitch', .6, .7)), 'hurt': ('Rimecracker cracks', loan('entity.skeleton.hurt', .7, .6), loan('block.glass.hit', 1, .6)),
               'death': ('Ice falls', loan('block.glass.break', 1, .5))},
        sounds={'creak': ('A lever creaks', loan('block.wooden_door.open', .8, .6), loan('entity.creaking.sway', .8, .6)), 'snap': ('Teeth meet', loan('entity.evoker_fangs.attack', .9, .7)),
                'seize': ('Rimecracker has a blade between his teeth', loan('item.shield.block', 1, .7)), 'crack': ('Something hard is cracked', loan('entity.turtle.egg_crack', 1.4, .7), loan('block.glass.break', .7, .8)),
                'grind': ('Wood grinds on something hard', loan('block.grindstone.use', .5, .7)), 'spit': ('Rimecracker lets go', loan('item.trident.hit_ground', 1, .8)),
                'lever': ('A lever is pulled', loan('block.wooden_trapdoor.open', 1.2, .6)), 'chop': ('A blade is swung', loan('entity.player.attack.sweep', 1, .7)),
                'thaw': ('The ice comes off', loan('block.glass.break', 1.2, .7), loan('block.amethyst_block.chime', 1.4, .8)), 'march': ('Somebody goes home', loan('block.wood.step', .8, .9))},
        loot=[drop('clockwork_scrap', 0, 2), drop('minecraft:stick', 0, 1), keepsake('item.frostbound.kitchen_order', 'minecraft:paper', .06)],
        egg=('#3f5a4b', [('#33493d', 6), ('#567263', 5)], ([
            B, B, '.....kkkkk......', '.....kgGgk......', '.....kkkkk......', '....kkkkkkk.....', '.....wwwww......', '.....eweew......', '.....wwwww......', '.....dtdtd......', '.....dtdtd......', '.....bbbbb......', '......bbb.......', B, B, B],
            dict(k='#2f2823', g='#7a6538', G='#b39a5c', w='#a38e78', e='#1c2024', d='#161a1d', t='#e2dfd5', b='#d3d0c5'))),
        spawns=(40, 1, 1), fear=12),
}
ITEMS = {
    'walnut': dict(name='Walnut', picture=walnut_icon, desc='Ask a nutcracker'),
    'walnut_halves': dict(name='Walnut Halves', picture=halves_icon),
}
WORDS = {'entity.frostbound.thawed_guard': 'Nutcracker', 'message.frostbound.blade_bitten': 'It is between his teeth: pull the lever on his back',
         'item.frostbound.thankful_nutcrackers_cap': "Thankful Nutcracker's Cap", 'item.frostbound.thankful_nutcrackers_cap.desc': 'Whoever wears it can crack walnuts',
         'item.frostbound.kitchen_order': 'A Kitchen Order', 'item.frostbound.kitchen_order.lore': 'One walnut, please. No hurry'}
SEEN = [dict(id='wrong_end', title='The Wrong End', text='Hang up a stocking and watch a Stocking Stoat come out at the toe', icon='red_stocking'),
        dict(id='at_ease', title='At Ease', text='Free the one who stands in the ice', icon='walnut')]
TESTS = {'wild_realm_stoat': 1500, 'wild_realm_stoat_no_stocking': 400, 'wild_realm_stoat_taken_down': 600, 'wild_realm_stoat_hurt': 600, 'wild_realm_stoat_gives': 600,
         'wild_realm_where': 400, 'wild_realm_bitten': 400, 'wild_realm_shut': 400, 'wild_realm_attack': 400, 'wild_realm_chops': 600,
         'wild_realm_hard': 400, 'wild_realm_thrown': 400, 'wild_realm_thaws': 600, 'wild_realm_owner_dies': 400, 'wild_realm_owner_leaves': 400,
         'wild_realm_let_fall': 400, 'wild_realm_unloaded': 400, 'wild_realm_two': 400, 'wild_realm_full_pockets': 400,
         'wild_realm_stoat_sniffs_nothing': 600, 'wild_realm_stoat_friend_leaves': 600, 'wild_realm_stoat_wall_gone': 900, 'wild_realm_nobody': 400, 'wild_realm_nut_back': 400}


def make():
    thawed_guard().bake().export(ASSETS)
    png(Image.fromarray(stocking_stoat('green').bake().texture), 'entity', 'stocking_stoat_green')
    cap = 'thankful_nutcrackers_cap'
    png(cap_icon(), 'item', cap)
    png(cap_skin(), 'item', cap + '_worn')
    write(f'{ASSETS}/models/item/{cap}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': FB + 'item/' + cap}})
    write(f'{ASSETS}/models/item/{cap}_worn.json', cap_model())
    write(f'{ASSETS}/items/{cap}.json', {'model': {'type': 'minecraft:select', 'property': 'minecraft:display_context', 'cases': [{'when': 'head', 'model': {'type': 'minecraft:model', 'model': FB + f'item/{cap}_worn'}}],
                                                   'fallback': {'type': 'minecraft:model', 'model': FB + 'item/' + cap}}})
    write(f'{DATA}/frostbound/tags/item/hard_to_crack.json', {'replace': False, 'values': [
        'minecraft:cobblestone', 'minecraft:stone', 'minecraft:deepslate', 'minecraft:cobbled_deepslate', 'minecraft:blackstone', 'minecraft:obsidian', 'minecraft:crying_obsidian', 'minecraft:flint', 'minecraft:anvil', 'minecraft:chipped_anvil',
        'minecraft:damaged_anvil', 'minecraft:heavy_core', 'minecraft:iron_ingot', 'minecraft:iron_block', 'minecraft:netherite_ingot', 'minecraft:diamond', FB + 'mint_rock_candy', FB + 'pink_rock_candy', FB + 'white_rock_candy',
        FB + 'clockwork_brass']})
