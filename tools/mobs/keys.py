"""Keys with weight, for clips in which something falls, strikes, sticks or rolls.

riglib eases every way from one key to the next in the same manner: softly off and softly in. A hammer that comes down like that brakes before it hits. Here each key says how it is reached,
and the clip is written as many short straight pieces, so that the game shows just that.
"""
import math

import numpy as np
from riglib import _around, _trans

STEP = .05
WAYS = {'soft': lambda f: .5 - .5 * math.cos(math.pi * f), 'fall': lambda f: f * f, 'stop': lambda f: 1 - (1 - f) ** 2, 'even': lambda f: f, 'jump': lambda f: 0 if f < 1 else 1}


def at(keys, t):
    """What the keys (time, value, how it is reached = 'soft') say at a time."""
    if t <= keys[0][0]:
        return tuple(keys[0][1])
    for a, b in zip(keys, keys[1:]):
        if t <= b[0]:
            f = WAYS[b[2] if len(b) > 2 else 'soft']((t - a[0]) / (b[0] - a[0]) if b[0] > a[0] else 1)
            return tuple(p + (q - p) * f for p, q in zip(a[1], b[1]))
    return tuple(keys[-1][1])


def sampled(a, bone, channel, of, more=()):
    """Writes a function of time into a clip, without the points that lie on a straight line anyway."""
    times = sorted({round(i * STEP, 4) for i in range(int(a.length / STEP + 1.001))} | {round(t, 4) for t in more if 0 <= t <= a.length} | {a.length})
    row = [(t, tuple(float(v) for v in of(t))) for t in times]
    near, keep, i = .002 if channel == 'scale' else .04, [row[0]], 0
    while i < len(row) - 1:
        j = i + 1
        while j + 1 < len(row):
            (t0, v0), (t1, v1) = row[i], row[j + 1]
            if any(abs(v0[k] + (v1[k] - v0[k]) * (t - t0) / (t1 - t0) - v[k]) > near for t, v in row[i + 1:j + 1] for k in range(3)):
                break
            j += 1
        keep.append(row[j])
        i = j
    a.dense = True
    return a._track(bone, channel, keep)


def rot(a, bone, *keys): return sampled(a, bone, 'rotation', lambda t: at(keys, t), [k[0] for k in keys])
def pos(a, bone, *keys): return sampled(a, bone, 'position', lambda t: at(keys, t), [k[0] for k in keys])
def scale(a, bone, *keys): return sampled(a, bone, 'scale', lambda t: at(keys, t), [k[0] for k in keys])


def places(rig, pose):
    """Where every bone is in a pose {bone: (rx, ry, rz, tx, ty, tz)}: its matrix."""
    out = {}
    for b in rig.bones:
        p = (tuple(pose.get(b.name, ())) + (0,) * 6)[:6]
        out[b.name] = (out[b.parent] if b.parent else np.eye(4)) @ _trans(p[3:]) @ _around(b.pivot, [b.rot[i] + p[i] for i in range(3)])
    return out


def spot(rig, pose, bone, point): return (places(rig, pose)[bone] @ np.array([*point, 1.]))[:3]


def solve(off, start, steps=40):
    """The numbers for which off(numbers) is as near to nothing as it gets."""
    x = np.array(start, float)
    for _ in range(steps):
        e = np.array(off(x), float)
        if np.abs(e).max() < 1e-3:
            break
        slope = np.stack([(np.array(off(x + d), float) - e) / .01 for d in np.eye(len(x)) * .01], 1)
        x -= np.clip(np.linalg.solve(slope.T @ slope + np.eye(len(x)) * 1e-4, slope.T @ e), -12, 12)
    return x
