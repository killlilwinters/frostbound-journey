"""The sounds of the Aurora Light: the horn and the bell of the tower, the ship's timbers, the captain's pipe, and the ward on the lamp.

    python -E tools/soundscape/gen_isle.py [name ...]      (needs numpy + soundfile)

Synthesised like the rest of the soundscape. Writes OGG files to assets/frostbound/sounds/isle/ and tools/assets/sounds/isle.json. Run gen_assets.py afterwards.
"""
import json
import os
import sys

import numpy as np

import gen_soundscape as base
from gen_mob_sounds import SR, band, filtered, norm, reverb, t_axis

OUT = 'isle/'


def foghorn(seed):
    """A reed as long as a man, blown with compressed air: it takes a moment to find its note, holds it, and drops at the end with a grunt."""
    rng, long = np.random.default_rng(seed), 3.1 + 0.4 * (seed % 2)
    t = t_axis(long + 0.5)
    drop = np.clip((t - long + 0.55) / 0.12, 0, 1)
    f = 92 * (1 - 0.12 * np.exp(-t * 7)) * (1 - 0.34 * drop) * (1 + 0.003 * np.sin(2 * np.pi * 4.1 * t))
    ph = 2 * np.pi * np.cumsum(f) / SR
    reed = sum(np.sin(k * ph + 0.6 * k) / k ** 1.05 for k in range(1, 13))
    second = sum(np.sin(k * 1.494 * ph + 0.3 * k) / k ** 1.4 for k in range(1, 7))
    out = np.tanh(0.9 * reed + 0.35 * second) * (1 + 0.10 * np.sin(2 * np.pi * 23 * t))
    air = filtered(rng.standard_normal(len(t)), band(480, 330))
    env = np.clip(t / 0.22, 0, 1) ** 1.4 * np.clip((long + 0.12 - t) / 0.12, 0, 1)
    out = filtered(norm(out) + 0.06 * norm(air), lambda f: 1 / (1 + (f / 620) ** 2.2))
    return reverb(norm(out * env), 3.6, 0.42, seed, 900)


def fog_bell(seed):
    """A bell as big as a bucket, struck by its own clockwork: two strokes, with ice on the rim, so that it is a little dull."""
    rng, t = np.random.default_rng(seed), t_axis(5.2)
    out = np.zeros(len(t))
    for at, g in ((0.0, 1.0), (1.15, 0.86)):
        n = t_axis(5.2 - at)
        ring = sum(w * np.sin(2 * np.pi * 349 * h * (1 + rng.uniform(-.002, .002)) * n + rng.uniform(0, 6)) * np.exp(-n * d)
                   for h, w, d in ((0.5, .55, .75), (1, 1, 1.1), (1.183, .55, 1.4), (1.506, .4, 1.8), (2.0, .55, 2.3), (2.51, .16, 4), (2.66, .16, 4.4), (3.01, .14, 6), (4.17, .06, 9)))
        base.add(out, at, ring * np.clip(n / 0.003, 0, 1), g)
    out *= np.clip((5.2 - t) / 1.0, 0, 1)
    return reverb(norm(filtered(out, lambda f: 1 / (1 + (f / 1500) ** 3))), 2.6, 0.34, seed, 1400)


def hull(seed):
    """A ship of oak that is held by the ice and would like to go: long, low, with the hollow of the hold behind it."""
    rng, long = np.random.default_rng(seed), 1.8 + 0.5 * (seed % 3)
    t = t_axis(long + 0.7)
    push = np.sin(np.pi * np.clip(t / long, 0, 1)) ** 0.7
    rate = rng.uniform(9, 15) + rng.uniform(14, 28) * push * (1 + 0.35 * np.sin(2 * np.pi * rng.uniform(.5, .9) * t + rng.uniform(0, 6)))
    turns = np.floor(np.cumsum(rate) / SR)
    out = np.zeros(len(t))
    woods = [(rng.uniform(104, 138), 1.0, 34), (rng.uniform(205, 262), 0.7, 48), (rng.uniform(355, 440), 0.34, 72), (rng.uniform(590, 720), 0.12, 110)]
    for at in np.flatnonzero(np.diff(turns)) / SR:
        if at > long:
            break
        n = t_axis(0.15)
        slip = sum(g * np.sin(2 * np.pi * f * (1 + rng.uniform(-.015, .015) + 0.05 * at / long) * n) * np.exp(-n * d) for f, g, d in woods)
        base.add(out, at + rng.uniform(0, 0.006), slip, (0.3 + 0.7 * np.sin(np.pi * at / long)) * rng.uniform(0.6, 1.0))
    knock = t_axis(0.5)
    base.add(out, long * rng.uniform(0.75, 0.9), np.sin(2 * np.pi * np.cumsum(58 * (1 + 0.3 * np.exp(-knock * 20))) / SR) * np.exp(-knock * 11), 0.9)
    out = filtered(out, lambda f: 1 / (1 + (f / 800) ** 3)) * np.clip((long + 0.7 - t) / 0.4, 0, 1)
    return reverb(norm(out), 1.7, 0.32, seed, 900)


def pipe(seed):
    """All hands: the bosun's pipe goes from its low note to its high one, trills there and slides away. It has been under water, and something answers it."""
    rng = np.random.default_rng(seed)
    points = [(0, 2480), (.42, 2500), (.52, 3380), (1.35, 3420), (1.5, 2520), (1.72, 2500), (1.8, 3400), (2.25, 3440), (2.6, 2150)]
    end = 2.7
    t = t_axis(end)
    f = np.interp(t, [p[0] for p in points], [p[1] for p in points])
    trill = np.where((t > .75) & (t < 1.35) | (t > 1.95) & (t < 2.3), 1.0, 0.0)
    f = f * (1 - 0.045 * trill * (0.5 + 0.5 * np.sign(np.sin(2 * np.pi * 15 * t)))) * (1 + 0.004 * np.sin(2 * np.pi * 6 * t))
    f = np.convolve(f, np.ones(240) / 240, 'same')
    f[:240], f[-240:] = f[240], f[-241]
    ph = 2 * np.pi * np.cumsum(f) / SR
    air = filtered(rng.standard_normal(len(t)), band(3000, 800))
    gate = 1 - 0.85 * np.exp(-((t - 1.61) / 0.035) ** 2)
    env = np.clip(t / 0.03, 0, 1) * np.clip((end - t) / 0.35, 0, 1) * gate
    tone = np.sin(ph) + 0.10 * np.sin(2 * ph) + 0.32 * np.sin(ph * 0.503 + 1)
    out = np.zeros(int((end + 1.0) * SR))
    base.add(out, 0, (norm(tone) + 0.14 * norm(air)) * env, 1.0)
    base.add(out, 0.62, norm(filtered(np.sin(ph * 0.5), band(1400, 600))) * env, 0.20)
    return reverb(norm(out), 2.4, 0.38, seed, 3600)


def rush(seed):
    """Fog that is in a hurry: a breath that comes from one side, passes, and closes."""
    rng, t = np.random.default_rng(seed), t_axis(0.95)
    x = rng.standard_normal(len(t))
    out = np.zeros(len(t))
    for k in range(12):
        c = 260 * 1.28 ** k
        centre = 0.16 + 0.32 * k / 12
        out += filtered(x, band(c, c * 0.22)) * np.exp(-0.5 * ((t - centre) / 0.11) ** 2) * (1.0 - 0.055 * k)
    low = np.sin(2 * np.pi * np.cumsum(70 + 90 * np.exp(-((t - .3) / .12) ** 2)) / SR) * np.exp(-0.5 * ((t - .34) / .13) ** 2)
    return reverb(norm(out) + 0.35 * low, 1.1, 0.28, seed, 2200)


def glass(rng, long, notes, decay):
    t = t_axis(long)
    out = np.zeros(len(t))
    for at, f, g in notes:
        n = t_axis(long - at)
        base.add(out, at, sum(w * np.sin(2 * np.pi * f * h * n + rng.uniform(0, 6)) * np.exp(-n * d * decay) for h, w, d in ((1, 1, 1), (2.32, .32, 1.8), (4.25, .12, 3), (6.6, .05, 5))) * np.clip(n / 0.002, 0, 1), g)
    return out * np.clip((long - t) / 0.4, 0, 1)


def ward(seed):
    """Somebody touches the ice round the star. It rings, and it does not give."""
    rng = np.random.default_rng(seed)
    out = glass(rng, 1.8, [(0, rng.choice([587.3, 622.3, 659.3]), 1), (0.03, 880, .45), (0.07, 1318.5, .3)], 3.0)
    knock = t_axis(0.16)
    base.add(out, 0, filtered(np.random.default_rng(seed).standard_normal(len(knock)), band(900, 500)) * np.exp(-knock * 60), 0.02)
    return reverb(norm(out), 1.6, 0.35, seed, 4200)


def ward_gone(seed):
    """The ice breaks all round the tower, and what falls rings on every step."""
    rng = np.random.default_rng(seed)
    notes = [(abs(rng.normal(0, .05)) if i < 9 else rng.uniform(.1, 1.9), 523.3 * 2 ** (rng.choice([0, 2, 4, 7, 9, 12, 14, 16, 19, 21, 24, 28]) / 12), rng.uniform(.25, 1) * (1 if i < 9 else .55)) for i in range(38)]
    out = glass(rng, 3.4, notes, 5.0)
    t = t_axis(3.4)
    crack = filtered(rng.standard_normal(len(t)), band(1900, 1500)) * np.exp(-t * 16)
    boom = np.sin(2 * np.pi * np.cumsum(46 * (1 + 1.2 * np.exp(-t * 14))) / SR) * np.exp(-t * 3.4)
    return reverb(norm(out) + 0.55 * norm(crack) + 0.6 * boom, 2.6, 0.32, seed, 4200)


def glow(rng, long, chord, env, glide):
    t = t_axis(long)
    out = np.zeros(len(t))
    for i, f in enumerate(chord):
        for d in (-.0035, 0, .004):
            ph = 2 * np.pi * np.cumsum(f * (1 + d) * glide) / SR + rng.uniform(0, 6)
            out += (np.sin(ph) + 0.22 * np.sin(2 * ph) + 0.08 * np.sin(3 * ph)) * (0.8 + 0.2 * np.sin(2 * np.pi * rng.uniform(.3, .9) * t + i)) / (1 + 0.25 * i)
    return norm(out) * env(t)


def lamp_lit(seed):
    """Light comes on over the whole sea: a low chord swells and opens upward."""
    rng = np.random.default_rng(seed)
    out = glow(rng, 4.6, (110, 220, 329.6, 440, 554.4, 659.3), lambda t: np.clip(t / 1.1, 0, 1) ** 1.6 * np.clip((4.6 - t) / 2.6, 0, 1), 1 - 0.12 * np.exp(-t_axis(4.6) * 2.6))
    out += 0.35 * norm(glass(rng, 4.6, [(0.75 + 0.11 * i, f, .9 - .1 * i) for i, f in enumerate((880, 1108.7, 1318.5, 1760, 2217.5))], 1.6))
    return reverb(norm(out), 3.0, 0.4, seed, 3400)


def lamp_out(seed):
    """And goes out: the same chord sinks, and the last of it is a hum."""
    rng = np.random.default_rng(seed)
    t = t_axis(3.8)
    out = glow(rng, 3.8, (110, 220, 329.6, 440, 523.3), lambda t: np.clip(t / 0.02, 0, 1) * np.exp(-t * 1.15) * np.clip((3.8 - t) / 1.4, 0, 1), 0.5 + 0.5 * np.exp(-t * 1.05))
    thud = np.sin(2 * np.pi * np.cumsum(52 * (1 + np.exp(-t * 18))) / SR) * np.exp(-t * 5)
    return reverb(norm(out) + 0.5 * thud, 2.6, 0.36, seed, 2200)


FILES = {'foghorn': (foghorn, 2, 0.9), 'fog_bell': (fog_bell, 2, 0.7), 'hull': (hull, 4, 0.6), 'pipe': (pipe, 2, 0.7), 'rush': (rush, 3, 0.7), 'ward': (ward, 3, 0.55), 'ward_gone': (ward_gone, 1, 0.9),
         'lamp_lit': (lamp_lit, 1, 0.85), 'lamp_out': (lamp_out, 1, 0.85)}
EVENTS = {'ambient.lighthouse.horn': 'foghorn', 'ambient.lighthouse.bell': 'fog_bell', 'ambient.lighthouse.hull': 'hull', 'entity.frost_pirate_captain.whistle': 'pipe', 'entity.frost_pirate_captain.dash': 'rush',
          'block.aurora_lamp.ward': 'ward', 'block.aurora_lamp.ward_gone': 'ward_gone', 'block.aurora_lamp.lit': 'lamp_lit', 'block.aurora_lamp.out': 'lamp_out'}

if __name__ == '__main__':
    for n, (name, (make, count, peak)) in enumerate(FILES.items()):
        if len(sys.argv) > 1 and name not in sys.argv[1:]:
            continue
        for i in range(1, count + 1):
            base.mob.write(f'{OUT}{name}{i}', make(15000 + 40 * n + i), peak)
    with open(os.path.join(base.ROOT, 'tools/assets/sounds/isle.json'), 'w', encoding='utf8', newline='\n') as f:
        f.write(json.dumps({event: {'subtitle': 'subtitles.frostbound.' + event, 'sounds': [f'frostbound:isle/{file}{i}' for i in range(1, FILES[file][1] + 1)]} for event, file in EVENTS.items()}, indent=2) + '\n')
