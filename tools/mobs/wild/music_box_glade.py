"""music_box_glade: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py.

Two who know the tune: a band in which one always comes in too late, and a dancer who cannot stop as long as it plays."""
import math

from wildkit import *

LAND = 'music_box_glade'
HOLD = 'hold_on_last_frame'
Z = (0, 0, 0)
ON, OFF = (1, 1, 1), (.001, .001, .001)
SIDES = (('r', -1), ('l', 1))


# ------------------------------------------------------------------------------------------------------ what goes from hand to hand
def frame(r, pose, bone):
    """Where a bone is, with everything it hangs from, as a matrix. pose is what Anim.pose gives."""
    b = r.by_name[bone]
    p = pose.get(bone, (0,) * 6)
    return (frame(r, pose, b.parent) if b.parent else np.eye(4)) @ riglib._trans(p[3:]) @ riglib._around(b.pivot, [b.rot[i] + p[i] for i in range(3)])


def put(r, pose, bone, want, near=Z):
    """How a bone has to be moved and turned to be where the matrix says: (rotation, position). Of all the angles that mean the same it takes those next to the last ones."""
    b = r.by_name[bone]
    m = np.linalg.inv(frame(r, pose, b.parent)) @ want
    y = math.asin(max(-1, min(1, -m[2, 0])))
    x, z = math.atan2(-m[2, 1], m[2, 2]), math.atan2(-m[1, 0], m[0, 0])
    best = None
    for one in ((x, y, z), (x + math.pi, math.pi - y, z + math.pi)):
        turn = [math.degrees(v) - b.rot[i] for i, v in enumerate(one)]
        turn = tuple(v - 360 * round((v - near[i]) / 360) for i, v in enumerate(turn))
        off = sum(abs(v - near[i]) for i, v in enumerate(turn))
        if best is None or off < best[0]:
            best = off, turn
    pivot = np.array(b.pivot, float)
    return best[1], tuple(m[:3, 3] - pivot + m[:3, :3] @ pivot)


def fine(a, step=.05):
    """Writes every track down in small steps, eased as before, so that others can be made to follow it exactly."""
    n = round(a.length / step)
    for tracks in a.tracks.values():
        for channel, keys in tracks.items():
            if channel != 'scale' and len(set(v for t, v in keys)) > 1:
                tracks[channel] = [(round(a.length * k / n, 4), riglib._sample(keys, a.length * k / n)) for k in range(n + 1)]
    a.dense = True
    return [round(a.length * k / n, 4) for k in range(n + 1)]


def soft(t):
    t = max(0, min(1, t))
    return t * t * (3 - 2 * t)


def between(p, q, t):
    return tuple(a + (b - a) * t for a, b in zip(p, q))


# ------------------------------------------------------------------------------------------------------ fiddle cricket
GEAR = ('fiddle', 'bow', 'fiddle_back', 'triangle', 'beater', 'triangle_back')


def fiddle_cricket():
    r = Rig('fiddle_cricket', 64, seed=23, visible=(2, 2))
    shell = ramp('#2e3527', '#454e36', '#5d6746', '#77805a', n=6)
    wing = ramp('#33291f', '#4b3d2c', '#64523a', '#7d6a4c', n=6)
    cream = ramp('#978a6a', '#b6a985', '#cdc2a0', n=5)
    limb = ramp('#3a3524', '#544d34', '#706846', n=4)
    wood = ramp('#4a2c1b', '#6f4427', '#8f5c35', '#a97447', n=6)
    steel = ramp('#5b666b', '#8b979b', '#b6c0c2', n=4)
    rime = ramp('#b5c3c4', '#d8e0df', n=3)
    root = r.bone('root')
    body = root.bone('body', (0, 4, 0))

    def segments(f):
        """A waistcoat, one would think. It is its belly."""
        f.material(shell[:4], grain=.6, fall=.8)
        for y in range(f.h):
            f.front[y, :] = [f.pick(cream[2:] if y % 2 == 0 else cream[:3]) for _ in range(f.w)]
        f.front[:, 0] = f.front[:, -1] = [f.pick(shell[2:4]) for _ in range(f.h)]
    body.cube((-2, 3, -1.5), (4, 4, 4), segments)
    body.cube((-1.5, 1.6, .6), (3, 3, 3), lambda f: f.material(shell[:4], grain=.6, fall=.8), inflate=-.1)

    def collar(f):
        f.material(shell[1:], grain=.7, fall=.9)
        f.front[1:, 1:-1] = [[f.pick(cream[1:]) for _ in range(f.w - 2)] for _ in range(f.h - 1)]
        f.speckle(rime, .18, faces=['top'])
    body.cube((-2.5, 6, -2), (5, 4, 4), collar)

    def tailcoat(f):
        f.material(wing, grain=.6, fall=1.2, streak=.5)
        for y in range(1, f.h, 3):
            f.back[y, 1:-1] = C(mix(wing[1], wing[2], .5))
        f.back[-1, 0 if f.w < 3 else 2] = 0
    for side, sx in SIDES:
        w = body.bone(f'wing_{side}', (sx * 1.2, 9.8, 2.2), (6, 0, sx * -5))
        w.cube((-3 if sx < 0 else 0, 1, 2.05 if sx < 0 else 2.15), (3, 9, 1), tailcoat, mirror=sx > 0, share='wing', inflate=-.05)

    head = body.bone('head', (0, 10, -.3))

    def face(f):
        f.material(shell[1:], grain=.6, fall=.7)
        f.front[2:, 1:4] = [[f.pick(cream[1:4]) for _ in range(3)] for _ in range(2)]
        f.front[3, 2] = C(cream[0])
    head.cube((-2.5, 10, -3), (5, 4, 4), face, inflate=.06)

    def eye(f):
        f.flat('#15140f')
        for a in (f.front, f.left, f.right):
            a[0, 0] = C('#4b4a3a')
        f.front[0, 0] = C('#b9bca6')
    for side, sx in SIDES:
        head.cube((-3.1 if sx < 0 else 1.1, 11.2, -3.3), (2, 2, 2), eye, share='eye', inflate=-.05)
        feeler = head.bone(f'feeler_{side}', (sx * 1.2, 13.6, -2), (16, 0, sx * 16))
        feeler.cube((sx * 1.2 - .5, 13.4, -2.5), (1, 6, 1), lambda f: f.material(limb, grain=.4), share='feeler', inflate=-.3)
        tip = feeler.bone(f'tip_{side}', (sx * 1.2, 19, -2), (-52, 0, sx * 10))
        tip.cube((sx * 1.2 - .5, 18.7, -2.5), (1, 6, 1), lambda f: f.material(limb, grain=.4), share='feeler', inflate=-.33)

    for side, sx in SIDES:
        thigh = root.bone(f'thigh_{side}', (sx * 2.4, 4.7, 1), (-36, 0, sx * 9))

        def ham(f):
            f.material(shell[1:], grain=.6, fall=-.6)
            for a in (f.left, f.right):
                for y in range(1, f.h, 2):
                    a[y, 0] = C(limb[1])
        thigh.cube((-3.6 if sx < 0 else 1.6, 4.1, 0), (2, 8, 2), ham, mirror=sx > 0, share='thigh', inflate=-.05)
        shin = thigh.bone(f'shin_{side}', (sx * 2.6, 11.7, 1), (27, 0, sx * -9))
        shin.cube((sx * 2.6 - .5, 1.9, .5), (1, 10, 1), lambda f: f.material(limb, grain=.6), share='shin', inflate=-.12)
        shin.cube((sx * 2.6 - .5, 1.6, -1.6), (1, 1, 3), lambda f: f.material(limb[:3], grain=.4), share='foot', inflate=-.05)
        leg = root.bone(f'leg_{side}', (sx * 1.5, 4, -.8))
        leg.cube((sx * 1.5 - .5, 0, -1.3), (1, 4, 1), lambda f: f.material(limb, grain=.6), share='leg', inflate=-.05)
        arm = body.bone(f'arm_{side}', (sx * 2.7, 8.8, -1.2))
        arm.cube((sx * 2.9 - .5, 5.2, -1.7), (1, 4, 1), lambda f: f.material(limb[1:], grain=.6), share='arm', inflate=-.03)
        fore = arm.bone(f'fore_{side}', (sx * 2.9, 5.4, -1.2))
        fore.cube((sx * 2.9 - .5, 1.8, -1.7), (1, 4, 1), lambda f: f.material(limb[1:], grain=.6), share='fore', inflate=-.1)

    def varnish(f):
        f.material(wood[1:5], grain=.5, fall=.7)
        f.top[:, 0] = f.top[:, -1] = C(wood[1])

    def violin(bone, x, y, z):
        """Lying on its back with its neck to the front, its chin end at z."""
        bone.cube((x - 1.5, y, z - 2), (3, 1, 2), varnish, share='bout')
        bone.cube((x - 1, y, z - 3), (2, 1, 1), varnish, share='waist')
        bone.cube((x - 1.5, y, z - 5), (3, 1, 2), varnish, share='bout')
        bone.cube((x - .5, y + .35, z - 8), (1, 1, 4), lambda f: f.material(ramp('#1d1713', '#3a2c22', n=3), grain=.3), share='neck', inflate=-.12)
        bone.cube((x - .5, y + .5, z - 9), (1, 1, 1), lambda f: f.flat(wood[1]), share='scroll', inflate=.05)
    violin(body.bone('fiddle', (1.4, 9.4, -2), (-6, -30, -12)), 1.4, 9.2, -1.6)
    violin(body.bone('fiddle_back', (0, 9, 4.2), (96, 0, 14)), 0, 9.2, 9)
    bow = body.bone('bow', (-1.6, 10.6, -6.4), (0, 60, 0)).bone('stick', (-1.6, 10.6, -6.4))                # it lies across the strings, and the hand goes along with it
    bow.cube((-2.1, 10.1, -7.4), (1, 1, 10), lambda f: f.material(ramp('#5a4632', '#8a7455', '#c5b795', n=4), grain=.3), inflate=-.33)

    def ring(f):
        f.flat('#00000000')
        art = ['..s..', '.s.s.', '.s.s.', 's...s', 'sss.s']
        for a in (f.front, f.back):
            for y, row in enumerate(art):
                for x, ch in enumerate(row):
                    if ch == 's':
                        a[y, x] = f.pick(steel[1:])
        f.top[:, 2] = f.bottom[:, :3] = C(steel[1])
    r.by_name['fore_l'].bone('triangle', (2.9, 2, -1.2)).cube((.4, -3.2, -1.7), (5, 5, 1), ring, inflate=-.25, share='ring')
    body.bone('triangle_back', (0, 8, 3.7), (0, 0, 8)).cube((-2.5, 3.4, 3.4), (5, 5, 1), ring, inflate=-.25, share='ring')
    r.by_name['fore_r'].bone('beater', (-2.9, 2, -1.2)).cube((-3.4, 1.4, -5), (1, 1, 5), lambda f: f.material(steel, grain=.3), inflate=-.3)

    # -------------------------------------------------------------------------------------------------- how it moves
    CHIN = {'arm_l': (-35, -24, -31), 'fore_l': (-96, 18, 0), 'arm_r': (-72, 2, 34), 'fore_r': (-75, -6, 0), 'head': (6, 0, -14)}
    STROKE = {'out': ((-76, 10, 19), (-57, -9, 0), (0, 0, -1.6)), 'mid': (CHIN['arm_r'], CHIN['fore_r'], Z), 'in': ((-78, -15, 32), (-80, -3, 0), (0, 0, 1.6)), 'off': ((-84, 6, 30), (-68, -2, 0), Z)}
    HANG = {'arm_l': (-14, 0, -8), 'fore_l': (-34, 0, 0), 'arm_r': (-14, 0, 8), 'fore_r': (-34, 0, 0)}
    HIGH = {'arm_l': (-122, -16, 21), 'fore_l': (-44, 0, 0), 'arm_r': (-26, -33, 18), 'fore_r': (-60, 0, 0), 'beater': (0, -29, 0)}      # beside its head, where everybody can see it
    HIT = {'arm_r': (-51, -29, 29), 'fore_r': (-81, 0, 0), 'beater': (29, -59, 0)}        # the beater ends at the lower corner of the triangle
    BACK = {'arm_r': (-4, -24, 31), 'fore_r': (-57, 0, 0), 'beater': (-20, -24, 0)}

    def gear(a, *shown):
        """What it has in its hands and on its back."""
        for g in GEAR:
            v = ON if g in shown else OFF
            a.scale(g, (0, v), (a.length, v))

    def swap(a, t, before, after):
        for g in GEAR:
            v, w = (ON if g in before else OFF), (ON if g in after else OFF)
            a.scale(g, (0, v), (t, v), (t + .04, w), (a.length, w))

    def hold(a, pose, *but):
        for bone, turn in pose.items():
            if bone not in but:
                a.rot(bone, (0, turn), (a.length, turn))

    def bowing(a, *keys):
        """(time, where the hand is): out, mid or in along the strings, or off them."""
        for bone, k in (('arm_r', 0), ('fore_r', 1)):
            a.rot(bone, *[(t, STROKE[w][k]) for t, w in keys])
        a.pos('stick', *[(t, STROKE[w][2]) for t, w in keys]).pos('bow', *[(t, (0, 1.3, 0) if w == 'off' else Z) for t, w in keys])

    def follows(a, what, hand, back, ref, home, away):
        """From one second on (home) the hand has it from its place on the back, at ref it is where it is played. For the way there (home < ref) and for the way back."""
        steps = fine(a)
        at = a.pose(ref)
        held = np.linalg.inv(frame(r, at, hand)) @ frame(r, {**at, what: (0,) * 6}, what)
        turn, keys = Z, []
        for t in sorted(steps, key=lambda t: abs(t - ref)):                               # from where it is played outward, so that no angle jumps
            if not min(home, ref) <= t <= max(home, ref):
                continue
            pose = a.pose(t)
            turn, pos = put(r, pose, what, frame(r, pose, hand) @ held, turn)
            if back:
                there = put(r, pose, what, frame(r, pose, back) @ away, turn)
                share = soft(abs(t - ref) / abs(home - ref) * 1.25 - .25)
                turn, pos = between(turn, there[0], share), between(pos, there[1], share)
            keys.append((t, turn, pos))
        old = a.tracks[what].get('position', [])
        a.rot(what, *[(t, v) for t, v, p in keys]).pos(what, *[(t, p) for t, v, p in keys], *[k for k in old if not min(home, ref) <= k[0] <= max(home, ref)])

    def hangs(a, swing=lambda t: 0, home=None, until=None):
        """The triangle hangs straight down from the hand whatever the arm does, and swings by so many degrees. From home on it comes from the back, or is put there, and until says when it is free."""
        steps = fine(a) if home is not None or not a.loop is True else [a.length * k / 24 for k in range(25)]
        turn, rots, poses = (90, 0, 0), [], []
        for t in sorted(steps, key=lambda t: abs(t - (until or 0))):
            pose = a.pose(t)
            hand = frame(r, pose, 'fore_l') @ np.array([*r.by_name['triangle'].pivot, 1])
            pivot = r.by_name['triangle'].pivot
            turn, pos = put(r, pose, 'triangle', riglib._trans(hand[:3] - np.array(pivot)) @ riglib._around(pivot, (0, 0, swing(t))), turn)
            if home is not None and min(home, until) <= t <= max(home, until):
                there = put(r, pose, 'triangle', frame(r, pose, 'triangle_back') @ BEHIND['triangle'], turn)
                share = soft(abs(t - until) / abs(home - until))
                turn, pos = between(turn, there[0], share), between(pos, there[1], share)
            elif home is not None and (t < home < until or t > home > until):
                continue
            rots.append((t, turn))
            poses.append((t, pos))
        a.rot('triangle', *rots).pos('triangle', *poses)

    BEHIND = {'fiddle': riglib._trans((-1.4, 0, 10.6)), 'triangle': riglib._trans((-2.9, 6.6, 5.1))}                 # from the same thing in the hand to the one on the back, as they are painted

    def feelers(a, amp=5, cycles=1):
        for k, (side, sx) in enumerate(SIDES):
            a.wave(f'feeler_{side}', (amp, 0, 3), phase=.3 * k, cycles=cycles).wave(f'tip_{side}', (amp, 0, 0), phase=.3 * k + .2, cycles=cycles)

    PLAYS, WAITS = ('fiddle', 'bow'), ('triangle', 'beater')
    for name, back in (('misc.idle', 'fiddle_back'), ('misc.idle_late', 'triangle_back')):
        a = r.anim(name, 3.0, True)
        gear(a, back)
        hold(a, HANG)
        feelers(a)
        a.wave('body', (1, 0, 1)).wave('head', (2, 0, 2), phase=.2)
    a = r.anim('move.walk', .5, True)                                                     # for the scenes in Moblab. In the game CricketRenderer lets it hop, by as much as it moves
    gear(a, 'fiddle_back')
    hold(a, {**HANG, 'body': (10, 0, 0), 'head': (-8, 0, 0)})
    a.pos('root', (0, Z), (.12, (0, 2.6, 0)), (.25, (0, 3.2, 0)), (.38, (0, 2.6, 0)), (.5, Z))
    for side, sx in SIDES:
        a.rot(f'thigh_{side}', (0, Z), (.25, (-28, 0, 0)), (.5, Z)).rot(f'shin_{side}', (0, Z), (.25, (56, 0, 0)), (.5, Z)).rot(f'leg_{side}', (0, Z), (.25, (28, 0, 0)), (.5, Z)).rot(f'feeler_{side}', (0, (20, 0, 0)), (.25, (-8, 0, 0)), (.5, (20, 0, 0)))
    for name, back in (('misc.wait', 'fiddle_back'), ('misc.wait_late', 'triangle_back')):      # it is there. Where are the others
        a = r.anim(name, 2.0, True)
        gear(a, back)
        hold(a, HANG)
        feelers(a, 8, 2)
        a.rot('head', (0, Z), (.3, (0, 34, 0)), (.8, (0, 34, 0)), (1.1, (0, -34, 0)), (1.7, (0, -34, 0)), (2.0, Z)).wave('leg_r', (0, 0, 0))
    a = r.anim('misc.tune', 2.0, HOLD)                                                    # out with it, under the chin, and two scrapes that hurt
    swap(a, .3, ('fiddle_back',), PLAYS)
    a.scale('bow', (0, OFF), (.3, OFF), (.45, ON), (2, ON))
    a.rot('arm_l', (0, HANG['arm_l']), (.28, (60, 0, -20)), (.6, CHIN['arm_l']), (2, CHIN['arm_l'])).rot('fore_l', (0, HANG['fore_l']), (.28, (-70, 0, 0)), (.6, CHIN['fore_l']), (2, CHIN['fore_l']))
    bowing(a, (.6, 'mid'), (.9, 'out'), (1.2, 'in'), (1.45, 'out'), (1.7, 'mid'), (2, 'mid'))
    for bone, back in (('arm_r', (60, 0, 20)), ('fore_r', (-60, 0, 0))):
        a.rot(bone, (0, HANG[bone]), (.28, back), *a.tracks[bone]['rotation'])
    a.rot('head', (0, Z), (.3, (10, -20, 0)), (.65, CHIN['head']), (1.0, (6, 0, -20)), (1.8, CHIN['head']), (1.9, (-8, 0, -14)), (2, CHIN['head'])).rot('body', (0, Z), (.3, (10, 0, 0)), (.6, Z), (1.8, Z), (1.88, (-8, 0, 0)), (2, Z))
    follows(a, 'fiddle', 'fore_l', 'fiddle_back', .6, .3, BEHIND['fiddle'])
    follows(a, 'bow', 'fore_r', None, .6, .3, None)
    a = r.anim('misc.play', 2.4, True)                                                    # two bars of three
    gear(a, *PLAYS)
    hold(a, CHIN, 'arm_r', 'fore_r', 'head')
    bowing(a, *[(k * .4, 'out' if k % 2 else 'in') for k in range(7)])
    a.wave('body', (2, 0, 7)).wave('head', (2, 0, 5), base=CHIN['head'], phase=.1)
    a.pos('root', *[p for k in range(6) for p in ((k * .4, (0, 0, 0)), (k * .4 + .2, (0, .5 if k % 3 else .9, 0)))], (2.4, Z))
    feelers(a, 9, 2)
    a = r.anim('misc.play_second', 2.4, True)                                             # not on one. On two, and on three: short, and off the strings again
    gear(a, *PLAYS)
    hold(a, CHIN, 'arm_r', 'fore_r', 'head')
    bowing(a, *[(bar * 1.2 + t, w) for bar in range(2) for t, w in ((0, 'off'), (.3, 'off'), (.4, 'mid'), (.52, 'in'), (.66, 'off'), (.8, 'mid'), (.92, 'in'), (1.08, 'off'))], (2.4, 'off'))
    a.wave('body', (1.5, 5, 3), phase=.5).wave('head', (3, 0, 3), base=CHIN['head'], cycles=2, phase=.4)
    a.pos('root', *[p for bar in range(2) for p in ((bar * 1.2, Z), (bar * 1.2 + .38, Z), (bar * 1.2 + .5, (0, .7, 0)), (bar * 1.2 + .68, Z), (bar * 1.2 + .78, Z), (bar * 1.2 + .9, (0, .7, 0)), (bar * 1.2 + 1.08, Z))], (2.4, Z))
    feelers(a, 7, 4)
    a = r.anim('misc.play_bass', 2.4, True)                                               # one, and as long as the bow is
    gear(a, *PLAYS)
    hold(a, CHIN, 'arm_r', 'fore_r', 'head', 'body')
    bowing(a, *[(bar * 1.2 + t, w) for bar in range(2) for t, w in ((0, 'in'), (.4, 'mid'), (.8, 'out'), (.95, 'off'), (1.1, 'off'))], (2.4, 'in'))
    a.rot('body', *[(bar * 1.2 + t, v) for bar in range(2) for t, v in ((0, (9, 0, 0)), (.3, (5, 0, 5 - 10 * bar)), (.8, (-3, 0, 6 - 12 * bar)), (1.08, (-4, 0, 0)))], (2.4, (9, 0, 0)))
    a.rot('head', *[(bar * 1.2 + t, v) for bar in range(2) for t, v in ((0, (14, 0, -14)), (.8, (-2, 0, -18)), (1.08, (-3, 0, -14)))], (2.4, (14, 0, -14)))
    feelers(a, 12, 1)
    a = r.anim('misc.look', 3.8, HOLD)                                                    # the bow comes off the strings. Well?
    gear(a, *PLAYS)
    hold(a, CHIN, 'arm_r', 'fore_r', 'head')
    bowing(a, (0, 'in'), (.3, 'in'), (.6, 'off'), (3.8, 'off'))
    a.rot('body', (0, Z), (.5, Z), (.9, (12, 0, 0)), (2, (14, 0, 0)), (2.7, (12.4, 0, 1)), (3.3, (14.6, 0, 0)), (3.8, (14, 0, 0))).rot('head', (0, CHIN['head']), (.5, Z), (.9, (4, 0, 8)), (1.5, (4, 0, 8)), (1.7, (8, 0, -6)), (2.2, (8, 0, -6)), (2.5, (4, 0, 8)), (3.8, (4, 0, 8)))
    for side, sx in SIDES:
        a.rot(f'feeler_{side}', (0, Z), (.6 + .06 * sx, (34, 0, 0)), (1.6 + .2 * sx, (36, 0, 0)), (1.72 + .2 * sx, (20, 0, sx * 10)), (1.9 + .2 * sx, (37, 0, 0)), (2.9 - .25 * sx, (37, 0, 0)), (3.0 - .25 * sx, (24, 0, sx * 8)), (3.2 - .25 * sx, (38, 0, 0)), (3.8, (38, 0, 0)))
    a = r.anim('misc.last', 1.2, HOLD)                                                    # and once more, with relief
    gear(a, *PLAYS)
    hold(a, CHIN, 'arm_r', 'fore_r', 'head')
    bowing(a, (0, 'off'), (.3, 'out'), (.42, 'in'), (.8, 'out'), (.95, 'off'), (1.2, 'off'))
    a.rot('body', (0, Z), (.3, (-6, 0, 0)), (.42, (10, 0, 0)), (.8, (6, 0, 0)), (1.2, (-6, 0, 0))).rot('head', (0, CHIN['head']), (.42, (14, 0, -14)), (.9, (-14, 0, -10)), (1.2, (-14, 0, -10)))
    bend = ((0, Z), (.25, Z), (.6, (46, 0, 0)), (1.15, (46, 0, 0)), (1.5, Z))
    a = r.anim('misc.bow', 2.4, HOLD)                                                     # thank you, thank you. And away with it
    swap(a, 1.95, PLAYS, ('fiddle_back',))
    a.rot('body', *bend, (2.4, Z)).rot('head', (0, (-14, 0, -10)), (.25, Z), (.6, (14, 0, 0)), (1.15, (14, 0, 0)), (1.5, Z), (2.4, Z))
    bowing(a, (0, 'off'), (1.6, 'off'), (1.9, 'off'))
    for bone, back in (('arm_r', (60, 0, 20)), ('fore_r', (-60, 0, 0))):
        a.rot(bone, *a.tracks[bone]['rotation'][:2], (1.95, back), (2.4, HANG[bone]))
    a.rot('arm_l', (0, CHIN['arm_l']), (1.6, CHIN['arm_l']), (1.95, (60, 0, -20)), (2.4, HANG['arm_l'])).rot('fore_l', (0, CHIN['fore_l']), (1.6, CHIN['fore_l']), (1.95, (-70, 0, 0)), (2.4, HANG['fore_l']))
    a.scale('bow', (0, ON), (1.8, ON), (1.95, OFF), (2.4, OFF))
    follows(a, 'fiddle', 'fore_l', 'fiddle_back', 1.6, 1.95, BEHIND['fiddle'])
    follows(a, 'bow', 'fore_r', None, 1.6, 1.95, None)
    a = r.anim('misc.hush', 2.0, True)                                                    # not a sound. Only the feelers
    gear(a, *PLAYS)
    hold(a, {**CHIN, 'body': (16, 0, 0), 'head': (-18, 0, 0)})
    a.pos('root', (0, (0, -.5, 0)), (2, (0, -.5, 0)))
    feelers(a, 14, 3)

    a = r.anim('misc.tune_late', 2.0, HOLD)
    swap(a, .3, ('triangle_back',), WAITS)
    a.scale('beater', (0, OFF), (.3, OFF), (.45, ON), (2, ON))
    for bone, sx in (('arm_l', -1), ('arm_r', 1)):
        a.rot(bone, (0, HANG[bone]), (.28, (60, 0, sx * 20)), (.7, HIGH[bone]), (2, HIGH[bone]))
        fore = bone.replace('arm', 'fore')
        a.rot(fore, (0, HANG[fore]), (.28, (-65, 0, 0)), (.7, HIGH[fore]), (2, HIGH[fore]))
    a.rot('beater', (0, HIGH['beater']), (2, HIGH['beater'])).rot('head', (0, Z), (.3, (10, 20, 0)), (.65, (-10, -16, 0)), (1.3, (-10, -16, 0)), (1.6, Z), (2, Z))       # is it hanging straight?
    hangs(a, lambda t: 26 * math.exp(-1.6 * max(0, t - .6)) * math.sin(9 * max(0, t - .6)), .3, .7)
    a = r.anim('misc.count', 2.4, True)                                                   # one two three, two two three
    gear(a, *WAITS)
    hold(a, HIGH, 'fore_r')
    a.rot('fore_r', *[p for k in range(6) for p in ((k * .4, (-54, 0, 0)), (k * .4 + .12, (-64 if k % 3 else -74, 0, 0)))], (2.4, (-54, 0, 0)))
    a.rot('head', *[p for k in range(6) for p in ((k * .4, Z), (k * .4 + .12, (8 if k % 3 else 14, 0, 0)))], (2.4, Z))
    hangs(a, lambda t: 3 * math.sin(2 * math.pi * t / 1.2))
    feelers(a, 5, 2)
    a = r.anim('misc.dream', 2.4, True)                                                   # four two three. Look, a snowflake
    gear(a, *WAITS)
    DREAMS = {'arm_l': (-52, 0, -10), 'fore_l': (-28, 0, 0), 'arm_r': (-10, 0, 8), 'fore_r': (-20, 0, 0), 'beater': (30, 0, 0)}
    hold(a, DREAMS)
    a.wave('body', (2, 0, 5), base=(-4, 0, 0)).wave('head', (4, 8, 6), base=(-26, -24, 10), phase=.1)
    hangs(a, lambda t: 7 * math.sin(2 * math.pi * t / 2.4 + 1))
    for side, sx in SIDES:
        a.rot(f'feeler_{side}', (0, (-20, 0, sx * 20)), (1.2, (-26, 0, sx * 26)), (2.4, (-20, 0, sx * 20)))
    a = r.anim('misc.start', .8, HOLD)                                                    # everybody is looking at it
    gear(a, *WAITS)
    a.rot('head', (0, (-26, -24, 10)), (.12, (-26, -24, 10)), (.22, (6, 0, 0)), (.38, (6, 40, 0)), (.55, (6, -34, 0)), (.72, (0, 0, 0)), (.8, Z)).pos('root', (0, Z), (.1, (0, -.6, 0)), (.24, (0, 3.2, 0)), (.38, Z), (.8, Z))
    for bone, up in (('arm_l', (-150, -6, -14)), ('fore_l', (-10, 0, 0)), ('arm_r', (-60, 0, 34)), ('fore_r', (-30, 0, 0)), ('beater', (0, 0, 0))):
        a.rot(bone, (0, DREAMS[bone]), (.12, DREAMS[bone]), (.28, up), (.6, HIGH[bone]), (.8, HIGH[bone]))
    hangs(a, lambda t: 7 * math.sin(1) * (1 - soft(t / .2)) + 40 * math.exp(-4 * max(0, t - .2)) * math.sin(14 * max(0, t - .2)))
    for side, sx in SIDES:
        a.rot(f'feeler_{side}', (0, (-20, 0, sx * 20)), (.14, (-20, 0, sx * 20)), (.24, (0, 0, -sx * 14)), (.8, Z))
    a = r.anim('misc.ting', 1.6, HOLD)                                                    # ting
    gear(a, *WAITS)
    hold(a, HIGH, 'arm_r', 'fore_r', 'beater')
    for bone in ('arm_r', 'fore_r', 'beater'):
        a.rot(bone, (0, HIGH[bone]), (.28, BACK[bone]), (.4, HIT[bone]), (.56, between(HIT[bone], BACK[bone], .7)), (.85, HIGH[bone]), (1.6, HIGH[bone]))
    a.rot('head', (0, Z), (.28, (-8, 10, 0)), (.4, (12, 6, 0)), (.55, (0, 6, 0)), (.9, (0, 6, 0)), (1.05, (-22, 0, 0)), (1.6, (-24, 0, 0))).rot('body', (0, Z), (.28, (-4, 6, 0)), (.4, (6, -6, 0)), (.55, Z), (.9, Z), (1.05, (-10, 0, 0)), (1.6, (-10, 0, 0)))     # and very proud of it
    hangs(a, lambda t: 34 * math.exp(-1.7 * max(0, t - .4)) * math.sin(11 * max(0, t - .4)))
    left = 34 * math.exp(-1.7 * 1.2)
    for side, sx in SIDES:
        a.rot(f'feeler_{side}', (0, Z), (.4, (-10, 0, 0)), (.5, (24, 0, sx * 8)), (.8, Z), (1.05, (-14, 0, sx * 6)), (1.6, (-10, 0, sx * 6)))
    a = r.anim('misc.proud', 1.2, HOLD)
    gear(a, *WAITS)
    hold(a, HIGH, 'arm_r')
    a.rot('head', (0, (-24, 0, 0)), (.35, (-28, 12, 0)), (.75, (-28, -12, 0)), (1.2, (-24, 0, 0))).rot('body', (0, (-10, 0, 0)), (.5, (-13, 0, 0)), (1.2, (-10, 0, 0))).rot('arm_r', (0, HIGH['arm_r']), (.4, (-10, 0, 26)), (1.2, (-10, 0, 26)))
    hangs(a, lambda t: left * math.exp(-1.7 * t) * math.sin(11 * (t + 1.2)))
    for side, sx in SIDES:
        a.rot(f'feeler_{side}', (0, (-10, 0, sx * 6)), (.5, (4, 0, sx * 10)), (1.2, (-10, 0, sx * 6)))
    a = r.anim('misc.bow_late', 3.6, HOLD)                                                # oh. Now?
    swap(a, 3.2, WAITS, ('triangle_back',))
    a.scale('beater', (0, ON), (3.05, ON), (3.2, OFF), (3.6, OFF))
    a.rot('body', (0, (-10, 0, 0)), (.9, (-10, 0, 0)), (1.1, Z), *[(t + 1.4, v) for t, v in bend[1:]], (3.6, Z))
    a.rot('head', (0, (-24, 0, 0)), (.8, (-24, 0, 0)), (1.0, (0, 30, 0)), (1.35, (0, -30, 0)), (1.6, Z), (2.0, (14, 0, 0)), (2.55, (14, 0, 0)), (2.9, Z), (3.6, Z))
    a.rot('arm_l', (0, HIGH['arm_l']), (1.6, HIGH['arm_l']), (2.0, (-24, 0, -84)), (2.6, (-24, 0, -84)), (3.2, (60, 0, -20)), (3.6, HANG['arm_l'])).rot('fore_l', (0, HIGH['fore_l']), (2.0, (-10, 0, 0)), (2.6, (-10, 0, 0)), (3.2, (-65, 0, 0)), (3.6, HANG['fore_l']))
    a.rot('arm_r', (0, (-10, 0, 26)), (1.6, (-10, 0, 26)), (2.0, (-30, 60, 0)), (2.6, (-30, 60, 0)), (3.2, (60, 0, 20)), (3.6, HANG['arm_r'])).rot('fore_r', (0, HIGH['fore_r']), (3.2, (-65, 0, 0)), (3.6, HANG['fore_r'])).rot('beater', (0, HIGH['beater']), (3.6, HIGH['beater']))
    hangs(a, lambda t: 14 * math.exp(-2 * max(0, t - 1.9)) * math.sin(9 * max(0, t - 1.9)), 3.2, 2.75)
    a = r.anim('misc.hush_late', 2.0, True)
    gear(a, *WAITS)
    hold(a, {**HIGH, 'arm_l': (-100, 0, 10), 'body': (16, 0, 0), 'head': (-18, 0, 0)})
    a.pos('root', (0, (0, -.5, 0)), (2, (0, -.5, 0)))
    hangs(a)
    feelers(a, 14, 3)
    return r


# ------------------------------------------------------------------------------------------------------ frozen prima
def frozen_prima():
    r = Rig('frozen_prima', 128, seed=41, visible=(3, 3))
    brass = ramp('#2f2a1f', '#4a4029', '#685938', '#85744b', '#9c8b60', n=8)
    green = ramp('#4a5140', '#5d6750', '#717d62', n=4)
    wood = ramp('#42352c', '#5d4c3e', '#786452', '#8f7a65', n=6)
    paint = ramp('#9d9286', '#bdb3a5', '#d3cabb', n=5)
    cloth = ramp('#262e33', '#353f45', '#475359', '#5b686d', n=6)
    ice = ramp('#51707f', '#7596a4', '#9cbac4', '#c5d9de', n=6)
    rime = ramp('#aebfc5', '#cbd8db', '#e4ecec', n=4)
    hole = ramp('#0f0d0c', '#1d1815', n=3)
    root = r.bone('root')
    base = root.bone('base')

    def metal(f, tarnish=.12):
        f.material(brass[1:7], grain=.5, fall=1.1)
        f.speckle(green, tarnish)

    def clear(f):
        f.material(ice[1:], grain=.6, fall=.9)
        f.alpha(215)
    # The base: round as far as boxes go, and what has frozen to it.
    for x, w, d, y in ((-7, 14, 8, 0), (-4, 8, 14, .05), (-6, 12, 12, -.05)):
        base.cube((-w / 2, y, -d / 2), (w, 3, d), lambda f: metal(f, .16) or f.frost(rime, .45, depth=1))
    for x, z, w, h, d in ((-7.6, -3, 4, 2, 5), (3.4, 1.5, 4, 3, 4), (-3, 4.6, 5, 2, 3), (2, -7, 5, 1, 3)):
        base.cube((x, 0, z), (w, h, d), clear, inflate=.15)

    def tines(f):
        """The comb: every tine a little shorter than the last, and some of them gone."""
        f.material(ramp('#59605f', '#7f8886', '#a3aba6', n=4), grain=.4, fall=.6)
        for a in (f.front, f.back):
            for x in range(f.w):
                if x % 2:
                    a[:f.h - 2, x] = 0
                elif x == 4:
                    a[:3, x] = 0
        f.top[:, 1::2] = 0
    comb = base.bone('comb', (0, 3, -6.4), (6, 0, 0))
    comb.cube((-3.5, 3, -6.9), (7, 5, 1), tines, inflate=-.2)
    comb.cube((-4, 2.6, -7.2), (8, 2, 2), lambda f: metal(f), inflate=-.1)

    fig = root.bone('figure', (0, 3, 0))
    drum = fig.bone('drum', (0, 3, 0))

    def cylinder(f):
        """Under the skirt. In rows and columns the pins of a tune stand out of it."""
        f.material(brass[1:7], grain=.5, fall=1.0)
        for a in f.sides():
            h, w = a.shape[:2]
            for y in range(1, h - 1, 2):
                for x in range(w):
                    if f.rng.random() < .2:
                        a[y, x] = C(brass[6])
                        a[y + 1, x] = C(brass[2])
            a[0, :] = a[h - 1, :] = [f.pick(brass[2:4]) for _ in range(w)]
        f.speckle(green, .08)
        f.frost(rime, .12, depth=2)
    for w, d in ((8, 8), (10, 6), (6, 10)):
        drum.cube((-w / 2, 3.6, -d / 2), (w, 9, d), cylinder)
    for w, d, y in ((9, 9, 3.1), (11, 7, 3.15), (7, 11, 3.05)):
        drum.cube((-w / 2, y, -d / 2), (w, 2, d), lambda f: metal(f, .16))
    for w, d, y in ((7, 7, 12.2), (5, 5, 13.1)):
        drum.cube((-w / 2, y, -d / 2), (w, 1, d), lambda f: metal(f, .1))
    for x, y, z in ((-5.5, 6, -2), (-5.5, 9, 1), (4.5, 7, 1), (4.5, 10, -2), (-2, 6, -5.5), (1, 9, -5.5), (-1, 7, 4.5), (1.5, 10, 4.5), (-1.5, 11, -5.5)):
        drum.cube((x, y, z), (1, 1, 1), lambda f: f.flat(brass[7]), share='pin', inflate=-.2)

    def tulle(f):
        """What the moths and the frost have left of it."""
        gauze = ramp('#5c6164', '#7a8185', '#989fa2', '#b3bcbe', n=6)
        f.material(gauze[1:], grain=.8, fall=.5)
        for a in (f.top, f.bottom):                                                       # the front edge is the hem: row 0 is at her waist
            for x in range(f.w):
                a[:, x] = [C(mix(tuple(c), gauze[0], .35)) if x % 3 == 0 else tuple(c) for c in a[:, x]]
                cut = int(f.rng.integers(0, 3)) if f.rng.random() < .7 else 0
                if cut:
                    a[f.d - cut:, x] = 0
        f.bottom[:] = f.top[:]
        f.front[:] = f.left[:, 1:3] = f.right[:, -3:-1] = f.left[:, :1] = f.right[:, -1:] = 0
        f.alpha(236)
    for k in range(8):
        fig.cube((-3.5, 12.6, -10), (7, 1, 7), tulle, inflate=-.3 - .02 * (k % 2), rot=(26 if k % 2 else 19, 45 * k, 0), pivot=(0, 12.8 + .1 * (k % 2), 0), share=f'tulle{k % 3}')

    body = fig.bone('body', (0, 14, 0))

    def bodice(f):
        """Painted on once, buttoned to the chin. The paint has come off in places."""
        f.material(cloth, grain=.6, fall=.9, streak=.2)
        for a in f.sides():
            for y in range(a.shape[0]):
                for x in range(a.shape[1]):
                    if f.rng.random() < .1:
                        a[y, x] = f.pick(wood[1:4])
        if f.w >= 5:
            for y in range(1, f.h, 2):
                f.front[y, f.w // 2] = C(brass[6])
    body.cube((-2.5, 13.6, -2), (5, 4, 4), bodice)
    body.cube((-3, 17, -2), (6, 5, 4), bodice)
    body.cube((-2, 21.6, -1.5), (4, 2, 3), lambda f: bodice(f) or f.rows(0, 1, paint[2:]))                  # the collar, and it is a high one
    head = body.bone('head', (0, 23, 0), (0, 0, 7))

    def face(f):
        f.material(paint, grain=.5, fall=.7)
        dark = ramp('#33291f', '#493b2d', '#5f4e3c', n=4)
        f.top[:] = [[f.pick(dark) for _ in range(f.w)] for _ in range(f.d)]
        f.back[:] = [[f.pick(dark) for _ in range(f.w)] for _ in range(f.h)]
        for a, near in ((f.right, -1), (f.left, 0)):
            for y in range(f.h):
                for x in range(f.d):
                    front = f.d - 1 - x if near else x
                    if y < 2 or front > 1 + (y > 3):
                        a[y, x] = f.pick(dark)
        f.front[0, :] = [f.pick(dark) for _ in range(f.w)]
        f.front[1, 0] = f.front[1, -1] = f.pick(dark)
        f.front[2, 1] = C('#6e655b')                                                      # one eye has worn away to a line, and the other one has fallen in
        f.front[3, 1] = C('#54493f')
        f.front[2:4, 3:5] = [[C(hole[1]), C(hole[2])], [C(hole[0]), C(hole[1])]]
        f.front[1, 3] = f.front[4, 3] = f.front[5, 2] = f.front[4, 4] = C('#3b2f27')     # and from there it has cracked
        f.front[5, 1] = C('#8a6f62')
        f.left[2, 0] = f.left[3, 1] = f.left[4, 1] = C(hole[2])
    head.cube((-2.5, 23, -2.5), (5, 6, 5), face)
    head.cube((-1.5, 27.6, .8), (3, 3, 3), lambda f: f.material(ramp('#33291f', '#493b2d', '#5f4e3c', n=4), grain=.6, fall=.6).speckle(rime, .25, faces=['top']))
    head.cube((-2.5, 28.3, -1.2), (5, 1, 1), lambda f: metal(f, .3), inflate=.12)          # a band, once gilded

    for side, sx in SIDES:
        arm = body.bone(f'arm_{side}', (sx * 3.8, 21, 0))
        arm.cube((-5 if sx < 0 else 3, 15.4, -1), (2, 6, 2), bodice, mirror=sx > 0, share='upper', inflate=.12)
        fore = arm.bone(f'fore_{side}', (sx * 4, 15.8, 0))
        fore.cube((-5 if sx < 0 else 3, 10.4, -1), (2, 6, 2), lambda f: bodice(f) or f.rows(f.h - 1, f.h, brass[4:6]), mirror=sx > 0, share='fore')
        hand = fore.bone(f'hand_{side}', (sx * 4, 10.6, 0))
        hand.cube((-5 if sx < 0 else 3, 7.8, -1), (2, 3, 2), lambda f: f.material(paint[:4], grain=.5, fall=.8), mirror=sx > 0, share='hand', inflate=-.2)
        if sx > 0:                                                                       # one sleeve has an icicle where the sleeve hangs down
            arm.cube((3.6, 13, .6), (1, 3, 1), clear, inflate=-.12)

    key = body.bone('key', (0, 18, 2))
    key.cube((-.5, 17.5, 1.6), (1, 1, 4), lambda f: metal(f, .1), inflate=.1)

    def loop(f):
        metal(f, .25)
        for a in (f.front, f.back):
            a[1:3, 1:3] = 0
            a[0, 0] = a[3, 0] = a[0, -1] = a[3, -1] = 0
    key.cube((-4, 16, 5), (4, 4, 1), loop)
    key.cube((0, 16, 5.02), (4, 4, 1), loop)

    # -------------------------------------------------------------------------------------------------- how it moves
    def both(arm, fore):
        return {'arm_r': arm, 'fore_r': fore, 'arm_l': (arm[0], -arm[1], -arm[2]), 'fore_l': (fore[0], -fore[1], -fore[2])}
    LOW, RING, WIDE = both((-4, 15, 22), (-88, -54, 0)), both((1, 34, 163), (-51, 29, 0)), both((12, -3, 93), (-43, 3, 0))        # round before her, round above her, and out
    WIDE.update({k: RING[k] for k in ('arm_r', 'fore_r')})                                # one up, one out
    LIMP = {'arm_r': (-26, 0, 4), 'fore_r': (-6, 0, 0), 'arm_l': (-26, 0, -4), 'fore_l': (-6, 0, 0)}
    SLUMP, NOD = (30, 0, 6), (34, 0, 12)
    LIMBS = tuple(LOW)

    def hold(a, pose):
        for bone, turn in pose.items():
            a.rot(bone, (0, turn), (a.length, turn))

    def go(a, *keys):
        """(time, pose) ..."""
        for limb in LIMBS:
            a.rot(limb, *[(t, pose[limb]) for t, pose in keys])

    def part(p, q, t):
        return {k: tuple(p[k][i] + (q[k][i] - p[k][i]) * t for i in range(3)) for k in p}

    a = r.anim('misc.idle', 4.0, True)                                                    # wound up, and waiting. Her head goes on in little jerks
    hold(a, LOW)
    a.rot('head', (0, Z), (.9, Z), (.95, (0, 14, 0)), (1.9, (0, 14, 0)), (1.95, (0, 14, -10)), (2.9, (0, 14, -10)), (2.95, (0, -8, -10)), (3.6, (0, -8, -10)), (3.65, Z), (4, Z))
    a.rot('figure', (0, Z), (1.95, Z), (2.0, (0, 5, 0)), (3.9, (0, 5, 0)), (3.95, Z), (4, Z)).wave('key', (0, 0, 2))
    a = r.anim('misc.unwound', 4.0, True)
    hold(a, LIMP)
    a.wave('body', (1, 0, .6), base=SLUMP).wave('head', (1.4, 0, 1), base=NOD, phase=.2)
    a = r.anim('attack.start', 1.2, HOLD)                                                 # three jerks against the spring, each a little farther, and there it is held, trembling, until it lets go
    go(a, (0, LOW), (.18, LOW), (.24, part(LOW, RING, .4)), (.5, part(LOW, RING, .4)), (.56, part(LOW, RING, .75)), (.82, part(LOW, RING, .75)), (.9, RING), (1.2, RING))
    a.rot('figure', (0, Z), (.2, Z), (.26, (0, -14, 0)), (.5, (0, -14, 0)), (.56, (0, -30, 0)), (.82, (0, -30, 0)), (.9, (0, -48, 0)), *[(.95 + .05 * k, (0, -50 - k + (1.5 if k % 2 else -1.5), 0)) for k in range(6)])
    a.rot('body', (0, Z), (.9, (-6, 0, 0)), (1.2, (-8, 0, 0))).rot('head', (0, Z), (.24, (0, 14, 0)), (.56, (0, 30, 0)), (.9, (0, 46, 0)), (1.2, (0, 48, 0)))
    a.rot('key', (0, Z), (.18, Z), (.26, (0, 0, 24)), (.5, (0, 0, 20)), (.58, (0, 0, 46)), (.82, (0, 0, 42)), (.92, (0, 0, 66)), (1.2, (0, 0, 60)))
    a = r.anim('attack.spin', 6.5, HOLD)                                                  # arms out: this is how far she gets. After five seconds the tune gets lower, and so do her arms
    n = 130
    turns = [720 * k / 20 if k <= 100 else 3600 + 720 * (1 - (1 - (k - 100) / 30) ** 1.5) for k in range(n + 1)]
    late = [max(0, (k - 100) / 30) for k in range(n + 1)]
    a.rot('figure', *[(k / 20, (0, v, 0)) for k, v in enumerate(turns)]).rot('key', *[(k / 20, (0, 0, -v)) for k, v in enumerate(turns)])
    go(a, *[(k / 20, part(WIDE, LOW, late[k] ** 1.6) if k > 7 else part(RING, WIDE, (k / 7) ** 2 * (3 - 2 * k / 7))) for k in range(n + 1)])               # the turning opens her arm, she does not throw it out
    leans = [(3 * math.sin(math.pi * k / 10), 3 * math.sin(math.pi * k / 10 + .6)) for k in range(n + 1)]                    # like a top: a little at first, and more when it gets slower
    a.rot('body', *[(k / 20, (u * (1 - late[k]) + 6 * late[k], 0, v * (1 - late[k]))) for k, (u, v) in enumerate(leans)])
    a.rot('head', *[(k / 20, (-4 + 12 * late[k], 0, 2 * math.sin(math.pi * k / 10) * (1 - late[k]) + 4 * late[k])) for k in range(n + 1)])
    a.rot('root', *[(k / 20, (2.2 * w * math.sin(k * .55), 0, 2.2 * w * math.cos(k * .55))) for k in range(n + 1) for w in (math.sin(math.pi * late[k]) if late[k] < 1 else 0,)])
    a.dense = True
    a = r.anim('attack.down', 3.5, HOLD)                                                  # and then there is nothing left in her
    go(a, (0, LOW), (.12, LOW), (.4, part(LOW, LIMP, 1.35)), (.6, part(LOW, LIMP, .85)), (.8, LIMP), *[(.8 + .35 * k, {b: (v[0] + 9 * math.exp(-.45 * k) * (-1) ** k * (1 if b[-1] == 'r' else .7) * (b[:3] == 'arm'), v[1], v[2]) for b, v in LIMP.items()}) for k in range(1, 7)], (3.5, LIMP))
    a.rot('body', (0, (6, 0, 0)), (.12, (6, 0, 0)), (.4, (38, 0, 8)), (.6, (26, 0, 5)), (.8, SLUMP), (1.6, (32, 0, 6.5)), (1.68, (34, 0, 7)), (2.3, (31, 0, 5.5)), (3.0, (31.5, 0, 6.4)), (3.5, SLUMP)).rot('head', (0, (8, 0, 4)), (.2, (0, 0, 0)), (.5, (46, 0, 14)), (.7, (28, 0, 10)), (.9, NOD), (1.62, NOD), (1.75, (43, 0, 14)), (2.0, (37, 0, 12)), (3.0, (35, 0, 11)), (3.5, NOD))
    a.rot('key', (0, Z), (.3, (0, 0, -30)), (.5, (0, 0, 8)), (.7, Z), (3.5, Z))
    clicks = (.4, .9, 1.4, 1.9)
    a = r.anim('attack.wind', 2.2, HOLD)                                                  # nobody turns the key. It turns
    keys, up, nod, arms, fig_ = [(0, Z)], [(0, SLUMP)], [(0, NOD)], [(0, LIMP)], [(0, Z)]
    for k, t in enumerate(clicks):
        q0, q1 = k / 4, (k + 1) / 4
        keys += [(t - .3, (0, 0, 180 * k)), (t, (0, 0, 180 * k + 192)), (t + .06, (0, 0, 180 * (k + 1)))]
        up += [(t - .06, tuple(v * (1 - q0) for v in SLUMP)), (t, tuple(v * (1 - q1) - (4 if i == 0 else 0) for i, v in enumerate(SLUMP))), (t + .1, tuple(v * (1 - q1) for v in SLUMP))]
        nod += [(t - .03, tuple(v * (1 - q0) for v in NOD)), (t + .03, tuple(v * (1 - q1) for v in NOD))]
        arms += [(t - .06, part(LIMP, LOW, q0)), (t, part(LIMP, LOW, q1))]
        fig_ += [(t - .1, Z), (t, (0, 4 if k % 2 else -4, 0)), (t + .08, Z)]
    a.rot('key', *keys, (2.2, (0, 0, 720))).rot('body', *up, (2.2, Z)).rot('head', *nod, (2.2, Z)).rot('figure', *fig_, (2.2, Z))
    go(a, *arms, (2.2, LOW))
    a = r.anim('attack.rattle', 2.5, HOLD)                                                # something in there has slipped, and the key runs back
    a.rot('key', *[(k * .05, (0, 0, -1440 * (1 - (1 - min(1, k / 26)) ** 2))) for k in range(51)])
    shake = [(k * .05, (3 * (-1) ** k * max(0, 1 - k / 26), 0, 7 * (-1) ** k * max(0, 1 - k / 26))) for k in range(51)]
    a.rot('body', *[(t, (18 + v[0] + 12 * min(1, t / 1.3), 0, v[2] + 6 * min(1, t / 1.3))) for t, v in shake]).rot('head', *[(t, (NOD[0] * (.5 + .5 * min(1, t)) - v[0] * 2, 0, NOD[2] * (.5 + .5 * min(1, t)) - v[2] * 1.5)) for t, v in shake])
    go(a, *[(t, {k: (LIMP[k][0] + v[0] * 4, 0, LIMP[k][2] + v[2] * 2) for k in LIMP}) for t, v in shake])
    a.dense = True
    a = r.anim('attack.chop', .7, HOLD)                                                   # half a turn with one arm out
    side = {**LOW, 'arm_r': (12, -3, 93), 'fore_r': (-20, 3, 0)}
    go(a, (0, LOW), (.2, side), (.45, side), (.7, LOW))
    a.rot('figure', (0, Z), (.22, (0, 62, 0)), (.4, (0, -88, 0)), (.5, (0, -80, 0)), (.7, Z)).rot('head', (0, Z), (.22, (0, -40, 0)), (.4, (0, 60, 0)), (.7, Z))
    return r


CREATURES = {
    'fiddle_cricket': dict(
        name='Fiddle Cricket', rig=fiddle_cricket,
        voice={'ambient': ('Fiddle Cricket chirps', loan('block.firefly_bush.idle', .7, 1.3)), 'hurt': ('Fiddle Cricket hurts', loan('entity.silverfish.hurt', .5, 1.6)), 'death': ('Fiddle Cricket dies', loan('entity.silverfish.death', .5, 1.6))},
        sounds={'melody': ('Fiddle Crickets play', loan('block.note_block.guitar', .55, 1)), 'second': ('Fiddle Crickets play', loan('block.note_block.flute', .3, 1)), 'bass': ('Fiddle Crickets play', loan('block.note_block.bass', .5, 1)),
                'scrape': ('A fiddle is tuned', loan('entity.item_frame.rotate_item', .7, 1.8)), 'ting': ('Ting', loan('block.note_block.bell', .9, 1)), 'startle': ('Fiddle Cricket wakes up', loan('entity.silverfish.step', 1, 1.8)),
                'hop': ('Fiddle Cricket hops', loan('block.wool.step', .25, 1.7))},
        loot=[drop('minecraft:string', 0, 1), drop('minecraft:resin_clump', 1, 1, chance=.05)],
        egg=('#5d6746', [('#77805a', 6), ('#454e36', 4)], ([
            '....f......f....', '.....f....f.....', '......f..f......', '................', '....kkssssk.....', '....kksccskk....', '.....sccccs.....', '......cccc......', '....wwwwwww.....', '...wwwwwwwwnnnn.', '....wwwwwww.....', '......bb........',
            '.....bb.........', '................', '................', '................'], dict(f='#3a3524', k='#15140f', s='#454e36', c='#cdc2a0', w='#8f5c35', n='#1d1713', b='#c5b795')))),
    'frozen_prima': dict(
        name='Frozen Prima', rig=frozen_prima,
        voice={'ambient': ('A spring creaks', loan('block.chain.step', .5, .6)), 'hurt': ('Frozen Prima cracks', loan('block.copper.hit', .9, .8)), 'death': ('Frozen Prima falls to pieces', loan('block.copper_bulb.break', 1, .6))},
        sounds={'pluck': ('A music box plays', loan('block.note_block.chime', .7, 1)), 'click': ('A key clicks', loan('block.wooden_button.click_on', .9, .7)), 'whirl': ('Something begins to turn', loan('item.trident.riptide_1', .35, .7)),
                'thrown_back': ('A blow is thrown back', loan('block.anvil.place', .35, 1.7)), 'run_down': ('A music box runs down', loan('block.note_block.didgeridoo', .5, .6)), 'jam': ('Clockwork jams', loan('block.grindstone.use', .5, 1.3)),
                'rattle': ('A spring runs back', loan('item.crossbow.loading_middle', 1, .6)), 'glide': ('Brass scrapes over ice', loan('block.grindstone.use', .1, .6))},
        loot=[drop('clockwork_scrap', 0, 2), drop('tuning_pin', 0, 2), drop('clockwork_scrap', 1, 1, chance=.08), drop('music_disc_waltz_of_the_clockwork_pines', 1, 1, chance=.025)],
        egg=('#685938', [('#85744b', 6), ('#4a4029', 4)], ([
            '.......hh.......', '......hhhh......', '......pppo......', '......pkpo......', '......pppp......', '.......cc.......', '....cccccccc....', '....c.cccc.c....', '......cccc......', '...ggggggggg....', '..ggggggggggg...', '.....bybyb......',
            '.....ybyby......', '....iiiiiii.....', '................', '................'], dict(h='#493b2d', p='#bdb3a5', o='#1d1815', k='#54493f', c='#475359', g='#989fa2', b='#4a4029', y='#9c8b60', i='#9cbac4'))),
        spawns=(90, 1, 1), fear=8, tags=['frostbound:frost_legion']),
}
_key = CREATURES['frozen_prima']['loot'][2]['entries'][0]
_rosin = CREATURES['fiddle_cricket']['loot'][1]['entries'][0]
for _one, _name in ((_key, 'primas_key'), (_rosin, 'rosin')):
    _one['modifier'] = [{'type': 'minecraft:set_name', 'name': {'translate': f'item.frostbound.{_name}'}, 'target': 'item_name'},
                        {'type': 'minecraft:set_lore', 'lore': [{'translate': f'item.frostbound.{_name}.lore', 'color': 'gray', 'italic': True}], 'mode': 'replace_all'}]
ITEMS = {}
WORDS = {'item.frostbound.primas_key': "Prima's Key", 'item.frostbound.primas_key.lore': 'Filed smooth. Somebody did not want her wound again.', 'item.frostbound.rosin': 'Rosin', 'item.frostbound.rosin.lore': 'For the bow. Smells of pine.'}
SEEN = dict(id='ting', title='Ting', text='Listen to a band of Fiddle Crickets until the very last note', icon='tuning_pin')
TESTS = {'wild_musicbox_concert': 1200, 'wild_musicbox_concert_no_way': 200, 'wild_musicbox_concert_hurt': 900, 'wild_musicbox_concert_hush': 900, 'wild_musicbox_concert_missing': 700,
         'wild_musicbox_prima': 700, 'wild_musicbox_prima_miss': 400, 'wild_musicbox_prima_no_way': 200, 'wild_musicbox_prima_throws_back': 300, 'wild_musicbox_prima_arrow': 300, 'wild_musicbox_prima_run_down': 500,
         'wild_musicbox_prima_wound': 400, 'wild_musicbox_prima_wall': 400, 'wild_musicbox_prima_edge': 500}
