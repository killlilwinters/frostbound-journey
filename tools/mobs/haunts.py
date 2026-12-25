"""What does not lie still: the Buried, who dig themselves out behind somebody's back."""
import math

import numpy as np

from riglib import C, Rig, _around, _sample, mix, ramp

SKIN = ramp('#2f3e48', '#4c6472', '#738f9d', '#a3bac3', n=6)                                    # what the cold leaves of a face
RAG = ramp('#2c2a2c', '#454143', '#5f5956', n=5)
HAIR = ramp('#57656d', '#8998a0', '#bcc9ce', n=5)
RIME = ramp('#9db4bf', '#cadbe2', n=4)
ICE = ramp('#5b8fab', '#8dbdd3', '#c6e2ec', n=5)
PIT = '#0b0c0e'


# ------------------------------------------------------------------------------------------ arms that hold on
def standard(rot):
    """The rotation of a bone as a matrix, in the manner of riglib."""
    return _around((0, 0, 0), rot)[:3, :3]


def angles(m, near=(0, 0, 0)):
    """The bone rotation that belongs to a matrix, as close as possible to the one before, so that nothing spins between two keys."""
    b = math.asin(max(-1, min(1, -m[2, 0])))
    a, c = math.atan2(m[1, 0], m[0, 0]), math.atan2(m[2, 1], m[2, 2])
    best = None
    for x, y, z in ((-c, b, -a), (-c + math.pi, math.pi - b, -a + math.pi)):
        v = [math.degrees(t) for t in (x, y, z)]
        v = [t + 360 * round((n - t) / 360) for t, n in zip(v, near)]
        d = sum(abs(t - n) for t, n in zip(v, near))
        if best is None or d < best[0]:
            best = (d, v)
    return tuple(best[1])


def reach(aim, pole, upper, lower, near):
    """Shoulder and elbow for a wrist at `aim`, seen from the shoulder. The arm hangs along -Y when at rest and bends forward; the elbow points towards `pole`."""
    aim, pole = np.array(aim, float), np.array(pole, float)
    d = max(1e-3, min(np.linalg.norm(aim), (upper + lower) * .998))
    d = max(d, abs(upper - lower) + .5)
    to = aim / (np.linalg.norm(aim) + 1e-9)
    bend = math.pi - math.acos(max(-1, min(1, (upper ** 2 + lower ** 2 - d ** 2) / (2 * upper * lower))))
    end = np.array([0, -upper - lower * math.cos(bend), -lower * math.sin(bend)])          # the wrist, elbow bent forward, shoulder still at rest
    e1 = end / np.linalg.norm(end)
    elbow = np.array([0, -upper, 0.])
    e2 = elbow - e1 * (elbow @ e1)
    e2 = e2 / np.linalg.norm(e2) if np.linalg.norm(e2) > 1e-4 else np.array([0, 0, 1.])
    p2 = pole - to * (pole @ to)
    p2 = p2 / (np.linalg.norm(p2) + 1e-9)
    m = np.stack([to, p2, np.cross(to, p2)], 1) @ np.stack([e1, e2, np.cross(e1, e2)], 1).T
    return angles(m, near), math.degrees(bend)


def track(keys, t):
    """Keys with an easing of their own: (time, value[, 'snap' = fast at first | 'heave' = slow at first | 'line'])."""
    if t <= keys[0][0]:
        return np.array(keys[0][1], float)
    for a, b in zip(keys, keys[1:]):
        if t <= b[0]:
            f = (t - a[0]) / (b[0] - a[0])
            how = b[2] if len(b) > 2 else ''
            f = 1 - (1 - f) ** 3 if how == 'snap' else f ** 2.4 if how == 'heave' else f if how == 'line' else .5 - .5 * math.cos(math.pi * f)
            return np.array(a[1], float) + (np.array(b[1], float) - np.array(a[1], float)) * f
    return np.array(keys[-1][1], float)


# ------------------------------------------------------------------------------------------------- the Buried
UPPER, LOWER, SHOULDER, TORSO = 12, 13, (6.5, 19, 0), (0, 3, 0)


def buried_one():
    r = Rig('buried_one', 64, seed=113, visible=(5, 5))
    root = r.bone('root')
    body = root.bone('body', (0, 0, 0))

    def rag(depth, a=255, fade=0):
        def paint(f):
            f.material(RAG, grain=.8, fall=1.2, streak=.9)
            f.tatter(depth)
            for face in f.sides():
                h = face.shape[0]
                for x in range(face.shape[1]):                                                       # the wet hem froze first
                    there = np.nonzero(face[:, x, 3])[0]
                    for y in there[max(0, len(there) - int(f.rng.integers(0, 4))):]:
                        face[y, x, :3] = f.pick(RIME[:3])[:3]
                for y in range(h):
                    k = a - fade * max(0, y / max(1, h - 1) - .2) / .8
                    face[y, :, 3] = np.where(face[y, :, 3] > 0, int(max(0, k)), 0)
        return paint

    # below the ribs there is more cloth than anything else, and further down not even that
    shroud = body.bone('shroud', (0, 3, 0))
    shroud.cube((-2.5, -9, -1.5), (5, 12, 3), rag(4, 225, 205), inflate=.35)
    for k, (x, z, w, long) in enumerate(((-5, -2.2, 4, 13), (0, -2.5, 4, 10), (-3, 2.4, 6, 14))):       # strips of a coat, longer than what is left of the legs
        shroud.cube((x, 5 - long, z), (w, long, 0), rag(6, 220, 190), rot=((-9 if z < 0 else 9), 0, 0), pivot=(x, 5, z))
    torso = body.bone('torso', TORSO)
    torso.cube((-2.5, 2, -1.5), (5, 8, 3), lambda f: f.material(SKIN[:4], grain=.7, fall=.8, streak=.2))

    def ribs(f):
        """Ribs under grey skin: a shadow below each, one tone darker than what is round it, and a soft light on top."""
        f.material(SKIN[1:5], grain=.35, fall=.8)
        def tone(a, y, x, k):
            a[y, x] = mix([int(v) for v in a[y, x]], SKIN[0] if k < 0 else SKIN[4], abs(k))
        for n, y in enumerate((2, 4, 6, 8)):
            for x in range(9):
                if x != 4:
                    tone(f.front, y, x, (-.75, -.6, -.5, -.4)[abs(x - 4) - 1])
                    tone(f.front, y - 1, x, .22)
            for side in (f.right, f.left):
                for x in range(5):
                    tone(side, y, x, -.45)
            for x in range(9):
                tone(f.back, y, x, -.35 if x != 4 else .5)
        for y in range(10):
            tone(f.front, y, 4, -.25 if y > 6 else .3)
            f.front[y] = [mix([int(v) for v in c], SKIN[0], .5 * max(0, y - 6) / 3) for c in f.front[y]]
    torso.cube((-4.5, 9, -2.5), (9, 10, 5), ribs)
    for k in range(4):
        torso.cube((-.5, 9.5 + 2.4 * k, 2.2), (1, 1, 1), lambda f: f.flat(SKIN[4]).material(SKIN[3:], grain=.3), share='spine')
    torso.cube((-7, 17.4, -1.8), (14, 2, 4), lambda f: f.material(SKIN[1:5], grain=.6, fall=.4).frost(RIME, .45, depth=2))
    torso.cube((-5, 6, -3), (10, 14, 6), lambda f: scarf(f), inflate=.15)                          # what is left of a coat, over one shoulder
    neck = torso.bone('neck', (0, 19, -.5))
    neck.cube((-1.5, 18.5, -1.6), (3, 5, 3), lambda f: f.material(SKIN[:4], grain=.6, streak=.6))
    head = neck.bone('head', (0, 23, -1))

    def skull(f):
        f.material(SKIN[1:], grain=.5, fall=.8)
        f.stamp('front', 0, 1, ['.ss.ss.', 'skk.kks', 'skk.kks', 'skk.kks', '.ss.ss.', '..sks..', 'skkkkks'],
                {'k': PIT, 's': mix(SKIN[1], SKIN[0], .6)})
        for side in (f.right, f.left):
            side[4:7, 2:5] = mix(SKIN[1], SKIN[0], .6)
        f.bottom[:] = C(mix(SKIN[0], PIT, .7))                                                       # the roof of the mouth, and the upper teeth round it
        f.bottom[6] = [C(mix(SKIN[-1], SKIN[-2], .5)) if x % 2 else C(mix(SKIN[1], SKIN[0], .6)) for x in range(7)]
        f.bottom[1:6:2, 0] = f.bottom[1:6:2, 6] = C(SKIN[-2])
    head.cube((-3.5, 23, -5), (7, 8, 7), skull)
    jaw = head.bone('jaw', (0, 25, -.5))

    def chin(f):
        """Bone like the skull's. Open, one looks down on it from above: a rim of gum and worn teeth round the hollow under the tongue, never a black slab."""
        f.material(SKIN[1:], grain=.5, fall=.8)
        gum, tooth, gap = C(mix(SKIN[2], SKIN[0], .35)), C(mix(SKIN[-1], SKIN[-2], .5)), C(mix(SKIN[1], SKIN[0], .6))
        for side in (f.front, f.right, f.left):
            side[0] = [gap if x % 2 else tooth for x in range(side.shape[1])]                      # the teeth, from outside
        f.front[2, 2:4] = SKIN[2]                                                                   # the cleft of the chin
        f.top[:] = gum
        rows = f.top.shape[0]                                                                       # the last row lies at the front
        f.top[rows - 1] = [tooth, gap, tooth, tooth, gap, tooth]
        for y in range(rows - 1):
            f.top[y, 0] = f.top[y, 5] = tooth if y % 2 else gap
        f.top[1:rows - 2, 2:4] = C(mix(SKIN[1], SKIN[0], .75))                                      # what is left of a tongue
        f.top[0, 1:5] = C(PIT)
    jaw.cube((-3, 20.6, -4.9), (6, 3, 5), chin)

    def sinew(f):
        f.material(SKIN[:4], grain=.7, fall=.5, streak=1.0)
        f.front[2:, 0] = f.back[2:, 0] = SKIN[1]
    for side in (-1, 1):                                                                            # what still holds it: lies in the skull until the jaw comes down
        jaw.cube((side * 2.4 - .5, 22.4, -2.6), (1, 5, 2), sinew, mirror=side > 0, share='sinew')
    for x, z, long in ((-2, -4.7, 3), (1.1, -4.8, 2), (2, -3.2, 2)):                                 # what ran down the chin is ice now
        jaw.cube((x, 20.8 - long, z), (1, long, 1), icicle, share=f'icicle{long}')
    head.cube((-2.5, 20.7, -1.9), (5, 4, 2), lambda f: f.material([mix(SKIN[0], PIT, k) for k in (.75, .5, .3)], grain=.6, fall=.8))      # the throat, seen only when it screams

    def hair(depth, gaps=()):
        def paint(f):
            f.material(HAIR, grain=.7, fall=1.0, streak=1.4)
            f.tatter(depth, edge=ICE[3:])
            for a in f.sides():                                                                      # the ends are frozen together
                for x in range(a.shape[1]):
                    there = np.nonzero(a[:, x, 3])[0]
                    for k, y in enumerate(there[::-1][:int(f.rng.integers(2, 6))]):
                        a[y, x, :3] = mix([int(v) for v in a[y, x]], ICE[3], .75 - .14 * k)[:3]
            for a in f.sides():
                for x in gaps:
                    if x < a.shape[1]:
                        a[3:, x, 3] = 0
        return paint
    head.cube((-4, 24, -4.6), (8, 8, 8), lambda f: cap(f), inflate=.1)
    fringe = head.bone('hair_f', (0, 31.5, -5))
    fringe.cube((-4, 16.5, -5.5), (8, 15, 0), hair(7, (2, 3, 4, 5)))
    fringe.cube((-1.5, 21, -5.8), (3, 10, 0), strands)
    for s, sx in (('r', -1), ('l', 1)):
        head.bone('hair_' + s, (sx * 4, 31, -1)).cube((sx * 4.8, 14, -4.4), (0, 17, 7), hair(7, (2,)), mirror=sx > 0)
    head.bone('hair_b', (0, 31, 3.5)).cube((-4, 11, 4.0), (8, 20, 0), hair(8, (4,)))

    for s, sx in (('r', -1), ('l', 1)):
        m = sx > 0
        at = SHOULDER[0]
        arm = torso.bone('arm_' + s, (sx * at, SHOULDER[1], 0))
        arm.cube((sx * at - 1, SHOULDER[1] - UPPER, -1), (2, UPPER + 1, 2), lambda f: f.material(SKIN[:5], grain=.6, fall=.6, streak=.4), mirror=m, share='upper')
        arm.cube((sx * at - 1.5, SHOULDER[1] - 8, -1.5), (3, 9, 3), rag(5), mirror=m, share='sleeve', inflate=.1)
        fore = arm.bone('fore_' + s, (sx * at, SHOULDER[1] - UPPER, 0))
        low = SHOULDER[1] - UPPER - LOWER

        def bones(f):
            f.material(SKIN[1:], grain=.5, fall=.7, streak=.5)
            f.front[2:9, 1] = SKIN[1]
        fore.cube((sx * at - 1, low, -1), (2, LOWER, 2), bones, mirror=m, share='fore', inflate=-.1)
        hand = fore.bone('hand_' + s, (sx * at, low, 0))
        hand.cube((sx * at - 1.5, low - 2.5, -1), (3, 3, 2), lambda f: f.material(SKIN[2:], grain=.5), mirror=m, share='palm')
        fingers = hand.bone('fingers_' + s, (sx * at, low - 2.5, 0))
        for k, (dx, long, lean) in enumerate(((-1.5, 5, -7), (-.5, 6, 0), (.5, 5, 7))):
            fingers.cube((sx * at + dx, low - 2.5 - long, -.5), (1, long, 1), lambda f: talon(f), mirror=m, share=f'finger{long}', rot=(0, 0, lean), pivot=(sx * at + dx + .5, low - 2.5, 0))
        hand.cube((sx * (at - 1.9) - .5, low - 4.6, -1), (1, 3, 1), lambda f: talon(f), mirror=m, share='thumb', rot=(0, 0, sx * 24), pivot=(sx * (at - 1.5), low - 1.8, 0))
    # Last of all, so that the body is seen through it: the ice it lay in. A lump over one shoulder, one at the hip, one round a wrist, and what grew out of its back
    lumps = torso.bone('ice_torso', TORSO)
    lumps.cube((2.6, 13.5, -3.4), (6, 5, 6), clear, rot=(7, 14, -11), pivot=(5.6, 16, -.4))
    lumps.cube((-5.4, 5, -2.8), (4, 6, 5), clear, rot=(-6, 9, 8), pivot=(-3.4, 8, -.3))
    for x, y, wide, long, pitch, lean in ((3.2, 15.6, 2, 6, 38, -20), (.6, 13.2, 2, 5, 58, -5), (-2.6, 15.8, 2, 5, 46, 17), (5.6, 14.6, 1, 4, 24, -38), (-.8, 9.6, 1, 4, 74, 6)):
        lumps.cube((x - wide / 2, y, 1.6), (wide, long, wide), shard, rot=(-pitch, 0, lean), pivot=(x, y, 2.2), share=f'shard{wide}{long}')
        if wide > 1:
            lumps.cube((x - .5, y + long - .3, 2.1), (1, 3, 1), shard, rot=(-pitch, 0, lean), pivot=(x, y, 2.2), share='tip')
    wrist = r.by_name['fore_r'].bone('ice_fore', (-SHOULDER[0], SHOULDER[1] - UPPER, 0))
    wrist.cube((-SHOULDER[0] - 1.5, SHOULDER[1] - UPPER - 9, -1.5), (3, 5, 3), clear, rot=(0, 24, 5), pivot=(-SHOULDER[0], SHOULDER[1] - UPPER - 6.5, 0))
    act(r)
    return r


def clear(f):
    """Ice one can look into: thin in the middle, lighter where it broke, with one crack."""
    f.material(ICE[1:4], grain=.5, fall=.4)
    for a in (*f.sides(), f.top, f.bottom):
        h, w = a.shape[:2]
        a[..., 3] = 128
        for y in range(h):
            for x in range(w):
                if min(x, y, w - 1 - x, h - 1 - y) == 0 and f.rng.random() < .8:
                    a[y, x] = (*C(ICE[4])[:3], 176)
        x = int(f.rng.integers(1, max(2, w - 1)))
        for y in range(1, h - 1):
            a[y, min(w - 1, max(0, x))] = (*C(RIME[-1])[:3], 170)
            x += int(f.rng.integers(-1, 2))


def shard(f):
    f.material(ICE, grain=.4, fall=-.9, streak=.5)
    f.alpha(214)
    f.top[..., :3] = C(ICE[4])[:3]


def icicle(f):
    f.material(ICE[2:], grain=.3, fall=-.5)
    f.alpha(222)


def strands(f):
    """Two single hairs over the face, no more."""
    f.material(HAIR[1:], grain=.5, fall=.8, streak=.6)
    for a in (f.front, f.back):
        a[:, 1, 3] = 0
        a[6:, 0 if a is f.front else 2, 3] = 0


def talon(f):
    """A finger that ends in a claw of ice."""
    f.material(SKIN[2:], grain=.4, fall=.5)
    for a in f.sides():
        n = min(3, a.shape[0] - 1)
        for k in range(n):
            a[-1 - k] = (*mix(ICE[3], ICE[1], k / 3)[:3], 226)
    f.bottom[:] = C(ICE[4])


def scarf(f):
    """A coat that has mostly rotted away: whole on the left shoulder, a few strips across the ribs."""
    f.material(RAG, grain=.8, fall=1.0, streak=.8)
    h, w = f.front.shape[:2]
    for x in range(w):
        for y in range(h):
            if y > 3 + (x - 2) * 1.5 + f.rng.integers(-1, 2):
                f.front[y, x, 3] = 0
            if y > 3 + (w - 1 - x) * 1.4 + 2 + f.rng.integers(-1, 2):
                f.back[y, x, 3] = 0
    f.right[2:, :, 3] = 0
    f.tatter(3, faces=('left',))
    f.bottom[..., 3] = 0


def cap(f):
    """Hair down to the brow and round the back of the skull."""
    f.material(HAIR, grain=.6, fall=.9, streak=1.1)
    f.front[2:, 1:7] = 0
    for x in (0, 7):
        f.front[5:, x] = 0
    f.bottom[..., 3] = 0


# --------------------------------------------------------------------------------------- how they come up
def act(r):
    """Both ways up. The hands are fixed to the ground and the arms follow, so the body really pulls itself out."""
    step = .05

    def bake(name, length, root, lean, look, jaw, hands, grip, extra=None):
        """root: height of the body; lean, look: rotations of torso and head; hands: where each wrist is, seen from the middle of the hole."""
        a = r.anim(name, length)
        a.dense = True
        keys, before = {}, {'r': ((0, 0, 0)), 'l': ((0, 0, 0))}
        for i in range(int(round(length / step)) + 1):
            t = i * step
            up, tilt, turned = track(root, t), track(lean, t), track(look, t)
            keys.setdefault(('root', 'pos'), []).append((t, tuple(up)))
            keys.setdefault(('torso', 'rot'), []).append((t, tuple(tilt)))
            keys.setdefault(('neck', 'rot'), []).append((t, tuple(turned * .35)))
            keys.setdefault(('head', 'rot'), []).append((t, tuple(turned * .65)))
            drop = float(track(jaw, t)[0])
            keys.setdefault(('jaw', 'rot'), []).append((t, (drop * .5, 0, 0)))                       # it comes off its hinge: down and forward more than round, or it would sink into the chest
            keys.setdefault(('jaw', 'pos'), []).append((t, (0, -drop * .05, -drop * .03)))
            m = _around(TORSO, tilt)
            m[:3, 3] += up
            for s, sx in (('r', -1), ('l', 1)):
                shoulder = (m @ np.array([sx * SHOULDER[0], SHOULDER[1], 0, 1]))[:3]
                aim = track(hands[s], t) * np.array([sx, 1, 1])
                to = m[:3, :3].T @ (aim - shoulder)
                rot, bend = reach(to, m[:3, :3].T @ np.array([sx * .9, .7, .5]), UPPER, LOWER, before[s])
                before[s] = rot
                keys.setdefault(('arm_' + s, 'rot'), []).append((t, rot))
                keys.setdefault(('fore_' + s, 'rot'), []).append((t, (-bend, 0, 0)))
                # the hand lies flat when it holds the ground and hangs when it does not
                g = track(grip[s], t)
                now = m[:3, :3] @ standard(rot) @ standard((-bend, 0, 0))
                flat = standard((-96, 0, -sx * 14))                                              # palm down, fingers forward
                hold = angles(now.T @ flat)
                keys.setdefault(('hand_' + s, 'rot'), []).append((t, tuple(g[0] * h for h in hold)))
                keys.setdefault(('fingers_' + s, 'rot'), []).append((t, (g[1], 0, 0)))
            lag = track(lean, max(0, t - .12)) - tilt
            swing = track(look, max(0, t - .12)) - turned
            for bone, sign in (('hair_f', 1), ('hair_b', 1), ('hair_r', 1), ('hair_l', 1)):
                rest = -(tilt[0] + turned[0])                                                      # hair hangs straight down whatever the head does
                x = rest * (.85 if bone != 'hair_b' else 1) + lag[0] + swing[0]
                x = min(x, 2) if bone == 'hair_b' and False else x
                if bone == 'hair_f':
                    x = min(x, 4)                                                                    # never into the face
                elif bone == 'hair_b':
                    x = max(x, -4)
                keys.setdefault((bone, 'rot'), []).append((t, (x if bone in ('hair_f', 'hair_b') else x * .8, 0, -(turned[2] * .6) + swing[2])))
        for (bone, kind), v in keys.items():
            (a.rot if kind == 'rot' else a.pos)(bone, *v)
        for bone, kind, v in extra or ():
            (a.rot if kind == 'rot' else a.pos)(bone, *v)

    deep, hid = -44, (6, -30, -2)
    # three slow bells, the blow at 1.3, a long rumble
    bake('rise.ding', 5.2,
         root=[(0, (0, deep, 0)), (.85, (0, deep + 2, 0)), (1.0, (0, -27, 0), 'snap'), (1.24, (0, -29, 0)), (1.38, (0, 5, -1), 'heave'), (1.55, (0, 2, 0)), (2.4, (0, 3, -1)), (3.3, (0, 3.5, -2)), (3.7, (0, 4, -2)),
               (3.84, (0, -5, 0), 'heave'), (4.15, (0, -6, 0)), (4.3, (0, -22, 0), 'heave'), (4.55, (0, -24, 0)), (4.95, (0, deep, 0), 'heave'), (5.2, (0, deep, 0))],
         lean=[(0, (4, 0, 0)), (.9, (14, 0, 0)), (1.24, (20, 0, 0)), (1.38, (-14, 0, 0), 'heave'), (1.62, (30, 0, 0)), (1.95, (26, 0, 0)), (2.6, (12, 0, 5)), (3.3, (18, 0, -5)), (3.7, (22, 0, -3)), (3.84, (-10, 0, 0), 'snap'),
               (4.15, (8, 0, 0)), (4.3, (18, 0, 0)), (5.2, (10, 0, 0))],
         look=[(0, (24, 0, 0)), (.9, (30, 0, 0)), (1.3, (34, 0, 0)), (1.42, (-20, 0, 0), 'snap'), (1.64, (42, 0, 0)), (1.98, (40, 0, 0)), (2.08, (18, 0, 26), 'snap'), (2.3, (17, 0, 27)), (2.38, (-14, 0, 14), 'snap'), (2.62, (-14, 0, 13)),
               (2.7, (-14, 0, -20), 'snap'), (3.2, (-16, 0, -22)), (3.7, (-20, 0, -18)), (3.86, (-34, 0, 6), 'snap'), (4.3, (-46, 0, 0)), (5.2, (-60, 0, 0))],
         jaw=[(0, (4,)), (1.3, (4,)), (1.42, (26,), 'snap'), (1.7, (8,)), (2.4, (10,)), (3.3, (46,)), (3.7, (50,)), (3.9, (58,), 'snap'), (5.2, (30,))],
         hands={'r': [(0, (5, -30, -1)), (.05, (5, -16, -1)), (.17, (5, 12, -2), 'snap'), (.26, (6, 13, -3)), (.36, (8, .6, -8), 'heave'), (.8, (8, .6, -7.4)), (1.3, (8, .6, -7)), (2.3, (8, .6, -7)), (2.62, (8.4, 6, -8)), (3.5, (9, 19, -21)),
                      (3.72, (8.5, 21, -24)), (3.9, (7, 9, -13), 'snap'), (4.02, (8, .6, -11), 'heave'), (4.3, (8, .6, -10)), (4.62, (7.4, .6, -5), 'line'), (4.8, (7, 5, -3)), (5.0, (6, -14, -1), 'heave'), (5.2, (6, -30, -1))],
                'l': [(0, (5, -30, -1)), (.45, (5, -16, -1)), (.57, (5, 11, -2), 'snap'), (.66, (6, 12, -3)), (.76, (9, .6, -6), 'heave'), (1.3, (9, .6, -5.4)), (3.7, (9, .6, -5.4)), (4.0, (9, .6, -6)), (4.3, (9, .6, -7)), (4.7, (8, .6, -4), 'line'),
                      (4.86, (7, -14, -1), 'heave'), (5.2, (6, -30, -1))]},
         grip={'r': [(0, (0, 0)), (.17, (0, 24)), (.26, (0, -30)), (.36, (1, 14), 'heave'), (.5, (1, -12)), (1.3, (1, -16)), (2.3, (1, -10)), (2.62, (.15, 20)), (3.5, (.35, -24)), (3.72, (.35, 14)), (4.02, (1, 6)), (4.62, (1, -26)), (4.8, (0, -40)), (5.2, (0, -10))],
               'l': [(0, (0, 0)), (.57, (0, 24)), (.66, (0, -30)), (.76, (1, 14), 'heave'), (.9, (1, -12)), (1.3, (1, -16)), (3.7, (1, -14)), (4.7, (1, -28)), (4.86, (0, -30)), (5.2, (0, 0))]})
    # three quick bells, the blow at 0.7, and at 1.7 it screams
    shake = [(1.72 + .05 * k, (-26 + 4 * (k % 2), 0, 11 if k % 2 else -11), 'line') for k in range(17)]
    bake('rise.scream', 5.0,
         root=[(0, (0, deep, 0)), (.42, (0, deep + 2, 0)), (.55, (0, -26, 0), 'snap'), (.64, (0, -29, 0)), (.76, (0, 6, -1), 'heave'), (.95, (0, 1, 0)), (1.55, (0, 0, 0)), (1.74, (0, 7, -4), 'snap'), (2.55, (0, 8, -5)), (2.75, (0, 4, -2)), (3.2, (0, 3, -1)),
               (3.34, (0, -7, 0), 'heave'), (3.7, (0, -8, 0)), (3.85, (0, -23, 0), 'heave'), (4.1, (0, -25, 0)), (4.5, (0, deep, 0), 'heave'), (5.0, (0, deep, 0))],
         lean=[(0, (4, 0, 0)), (.5, (14, 0, 0)), (.64, (20, 0, 0)), (.76, (-16, 0, 0), 'heave'), (1.0, (34, 0, 0)), (1.5, (38, 0, 0)), (1.74, (-6, 0, 0), 'snap'), (2.1, (14, 0, 0)), (2.55, (18, 0, 0)), (2.9, (26, 0, 0)), (3.2, (24, 0, 0)), (3.34, (-10, 0, 0), 'snap'),
               (3.7, (8, 0, 0)), (5.0, (10, 0, 0))],
         look=[(0, (24, 0, 0)), (.6, (34, 0, 0)), (.78, (-22, 0, 0), 'snap'), (1.0, (44, 0, 0)), (1.34, (42, 0, 0)), (1.42, (24, 0, 24), 'snap'), (1.6, (24, 0, 25)), *shake, (2.62, (-16, 0, 0)), (2.9, (14, 0, 0)), (3.2, (8, 0, 8)), (3.36, (-34, 0, 0), 'snap'),
               (3.85, (-46, 0, 0)), (5.0, (-60, 0, 0))],
         jaw=[(0, (4,)), (.7, (4,)), (.8, (24,), 'snap'), (1.1, (6,)), (1.62, (6,)), (1.74, (62,), 'snap'), (2.55, (66,)), (2.75, (12,), 'snap'), (3.25, (10,)), (3.4, (52,), 'snap'), (5.0, (30,))],
         hands={'r': [(0, (5, -30, -1)), (.03, (5, -16, -1)), (.12, (5, 12, -2), 'snap'), (.17, (6, 12, -3)), (.25, (8, .6, -8), 'heave'), (.7, (8, .6, -7)), (1.55, (8, .6, -7)), (1.76, (17, 30, -11), 'snap'), (2.55, (18, 31, -13)), (2.85, (9, 5, -10)),
                      (3.0, (8, .6, -10), 'heave'), (3.7, (8, .6, -10)), (4.05, (7.4, .6, -5), 'line'), (4.2, (7, 5, -3)), (4.42, (6, -14, -1), 'heave'), (5.0, (6, -30, -1))],
                'l': [(0, (5, -30, -1)), (.24, (5, -16, -1)), (.33, (5, 11, -2), 'snap'), (.38, (6, 11, -3)), (.46, (9, .6, -6), 'heave'), (.7, (9, .6, -5.4)), (1.55, (9, .6, -5.4)), (1.78, (17, 28, -9), 'snap'), (2.55, (18, 30, -12)), (2.9, (10, 5, -8)),
                      (3.08, (9, .6, -7), 'heave'), (3.7, (9, .6, -7)), (4.15, (8, .6, -4), 'line'), (4.3, (7, -14, -1), 'heave'), (5.0, (6, -30, -1))]},
         grip={'r': [(0, (0, 0)), (.12, (0, 24)), (.17, (0, -30)), (.25, (1, 14), 'heave'), (.4, (1, -14)), (1.55, (1, -16)), (1.76, (.2, 34), 'snap'), (2.55, (.2, -26)), (3.0, (1, 6)), (4.05, (1, -26)), (4.2, (0, -40)), (5.0, (0, -10))],
               'l': [(0, (0, 0)), (.33, (0, 24)), (.38, (0, -30)), (.46, (1, 14), 'heave'), (.6, (1, -14)), (1.55, (1, -16)), (1.78, (.2, 34), 'snap'), (2.55, (.2, -26)), (3.08, (1, 6)), (4.15, (1, -28)), (4.3, (0, -30)), (5.0, (0, 0))]})
    # struck: it folds over the blow and is gone
    bake('rise.struck', 1.1,
         root=[(0, (0, 3, 0)), (.1, (0, 5, 3), 'snap'), (.3, (0, 1, 2)), (.62, (0, -24, 0), 'heave'), (.95, (0, deep, 0)), (1.1, (0, deep, 0))],
         lean=[(0, (14, 0, 0)), (.1, (-30, 0, 8), 'snap'), (.35, (-12, 0, 4)), (.62, (10, 0, 0)), (1.1, (10, 0, 0))],
         look=[(0, (0, 0, 0)), (.1, (-44, 0, 14), 'snap'), (.5, (-50, 0, 0)), (1.1, (-60, 0, 0))],
         jaw=[(0, (20,)), (.1, (60,), 'snap'), (1.1, (40,))],
         hands={'r': [(0, (9, 10, -9)), (.12, (15, 26, -6), 'snap'), (.4, (11, 22, -8)), (.75, (7, 6, -4)), (1.0, (6, -20, -1), 'heave'), (1.1, (6, -30, -1))],
                'l': [(0, (9, 6, -7)), (.12, (15, 24, -4), 'snap'), (.4, (12, 24, -7)), (.8, (7, 8, -4)), (1.05, (6, -20, -1), 'heave'), (1.1, (6, -30, -1))]},
         grip={'r': [(0, (.3, 0)), (.12, (0, 40), 'snap'), (.75, (0, -20)), (1.1, (0, 0))], 'l': [(0, (.3, 0)), (.12, (0, 40), 'snap'), (.8, (0, -20)), (1.1, (0, 0))]})


ALL = [buried_one]


if __name__ == '__main__':
    # haunts.py <out.png> <animation> <t> [t ...] [@yaw,pitch] : the rig at these moments, cut off where the ground is
    import sys
    from PIL import Image
    out, name, rest = sys.argv[1], sys.argv[2], sys.argv[3:]
    yaw, pitch = (float(v) for v in next((a[1:] for a in rest if a[0] == '@'), '28,14').split(','))
    rig = buried_one().bake()
    world = rig.world
    def above(pose=None, hide=()):
        return [(np.maximum(q, [-99, 0, -99]) if (q[:, 1].min() < 0 < q[:, 1].max()) else q, n, c) for q, n, c in world(pose, hide) if q[:, 1].max() > 0]
    rig.world = above
    shots = []
    for t in (float(a) for a in rest if a[0] != '@'):
        pose = {b: list(v) for b, v in rig.anims[name].pose(t).items()}
        try:
            img = rig.render(yaw, pitch, 6, pose, size=(300, 330), centre=(0, 20, 0))
        except ValueError:
            img = Image.new('RGB', (300, 330), (120, 138, 158))
        shots.append(img)
    cols = min(6, len(shots))
    sheet = Image.new('RGB', (cols * 304, (len(shots) + cols - 1) // cols * 334), (60, 60, 60))
    for i, s in enumerate(shots):
        sheet.paste(s, (i % cols * 304, i // cols * 334))
    sheet.save(out)
    for pair, area in rig.zfights().items():
        print('z-fight', area, pair)
    print(rig.tw, rig.th)
