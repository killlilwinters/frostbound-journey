"""The sounds of the fairy-tale biomes.

    python -E -P tools/soundscape/gen_tales.py      (needs numpy + soundfile)

Synthesised like the rest of the soundscape. Writes OGG files to assets/frostbound/sounds/block/ and tools/assets/sounds/tales.json. Run gen_assets.py afterwards.
"""
import json
import os

import numpy as np

import gen_soundscape as base
from gen_mob_sounds import SR, norm, reverb, t_axis


def sleigh_bell(seed):
    """A small cast bell with a loose clapper: one clear stroke, a lighter one as it swings back, a glassy ring that fades in the cold air."""
    rng, t = np.random.default_rng(seed), t_axis(1.7)
    out = np.zeros(len(t))
    f = 1174.7 * (1 + rng.uniform(-.004, .004))
    for at, weight in ((0.0, 1.0), (rng.uniform(0.17, 0.24), 0.42), (rng.uniform(0.42, 0.52), 0.16)):
        tail = t_axis(1.7 - at)
        ring = sum(g * np.sin(2 * np.pi * f * r * (1 + rng.uniform(-.002, .002)) * tail + rng.uniform(0, 6)) * np.exp(-tail * d)
                   for r, g, d in ((0.5, .16, 3.2), (1, 1, 3.6), (1.004, .5, 3.9), (2.02, .42, 6.5), (2.74, .22, 9), (4.07, .10, 15), (5.6, .05, 24)))
        tap = rng.standard_normal(len(tail)) * np.exp(-tail * 900) * 0.10
        base.add(out, at, ring + tap, weight)
    out *= np.clip((1.7 - t) / 0.3, 0, 1) * np.clip(t / 0.0015, 0, 1)
    return reverb(norm(out), 0.5, 0.16, seed)


def organ_pipe(seed):
    """One stopped flue pipe out in the open: the wind finds the mouth first, then the tone settles, and breath goes on through all of it."""
    rng, long = np.random.default_rng(seed), 3.4
    t = t_axis(long)
    f = 196.0 * (1 + rng.uniform(-.002, .002))
    drift = 1 + 0.0012 * np.sin(2 * np.pi * 0.7 * t + rng.uniform(0, 6)) + 0.0008 * np.sin(2 * np.pi * 2.3 * t)
    phase = 2 * np.pi * np.cumsum(f * drift) / SR
    swell = np.clip(t / 0.16, 0, 1) ** 1.4 * np.clip((long - 0.5 - t) / 0.9, 0, 1) ** 1.2
    tone = sum(g * np.sin(phase * n + rng.uniform(0, 6)) * np.clip(t / (0.05 + 0.03 * n), 0, 1) for n, g in ((1, 1), (2, .16), (3, .34), (4, .05), (5, .10), (7, .03)))
    noise = rng.standard_normal(len(t))
    spec = np.fft.rfft(noise)
    freq = np.fft.rfftfreq(len(t), 1 / SR)
    air = np.fft.irfft(spec * (np.exp(-((freq - 3.1 * f) / (1.6 * f)) ** 2) + 0.35 * np.exp(-((freq - 9 * f) / (5 * f)) ** 2)), len(t))
    air /= np.max(np.abs(air))
    chiff = np.sin(phase * 3.02) * np.exp(-t * 22) * 0.35
    out = tone * swell + chiff * np.clip(t / 0.004, 0, 1) + air * 0.20 * (swell + 0.7 * np.exp(-t * 9) * np.clip(t / 0.01, 0, 1))
    return reverb(norm(out), 1.6, 0.34, seed)


def note_chime(seed):
    """A cut crystal on a hook, struck by the wind: thin, high and glassy, with a little shimmer in its tail."""
    rng, t = np.random.default_rng(seed), t_axis(1.9)
    f = 1046.5
    out = sum(g * np.sin(2 * np.pi * f * r * (1 + rng.uniform(-.0015, .0015)) * t + rng.uniform(0, 6)) * np.exp(-t * d)
              for r, g, d in ((1, 1, 3.0), (1.003, .45, 3.2), (2.76, .34, 5.5), (5.40, .13, 10), (8.93, .05, 17)))
    out *= np.clip(t / 0.0012, 0, 1) * np.clip((1.9 - t) / 0.4, 0, 1) * (1 + 0.12 * np.sin(2 * np.pi * 5.5 * t))
    return reverb(norm(out), 0.9, 0.22, seed)


def potion_chime(seed):
    """Two or three small bottles that swing together: short, dull at the bottom where the liquid is, bright at the neck."""
    rng, t = np.random.default_rng(seed), t_axis(0.8)
    out = np.zeros(len(t))
    for k, at in enumerate(np.cumsum([0.0, rng.uniform(0.05, 0.11), rng.uniform(0.08, 0.2)])):
        tail = t_axis(0.8 - at)
        f = rng.choice([1660, 1865, 2093, 2349]) * (1 + rng.uniform(-.01, .01))
        ring = sum(g * np.sin(2 * np.pi * f * r * tail + rng.uniform(0, 6)) * np.exp(-tail * d) for r, g, d in ((1, 1, 17), (1.52, .4, 24), (2.31, .3, 34), (0.42, .25, 40)))
        base.add(out, at, ring + rng.standard_normal(len(tail)) * np.exp(-tail * 700) * 0.12, (1.0, 0.7, 0.4)[k])
    out *= np.clip(t / 0.0008, 0, 1) * np.clip((0.8 - t) / 0.15, 0, 1)
    return reverb(norm(out), 0.35, 0.14, seed)


FILES = {'block/sleigh_bell/chime': (sleigh_bell, 3, 0.42), 'block/organ_pipe/tone': (organ_pipe, 2, 0.5), 'block/note_chime/ring': (note_chime, 2, 0.4),
         'block/potion_chime/clink': (potion_chime, 3, 0.34)}
EVENTS = {'block.sleigh_bell.chime': 'block/sleigh_bell/chime', 'block.organ_pipe.tone': 'block/organ_pipe/tone', 'block.note_chime.ring': 'block/note_chime/ring',
          'block.potion_chime.clink': 'block/potion_chime/clink'}

if __name__ == '__main__':
    for n, (name, (make, count, peak)) in enumerate(FILES.items()):
        for i in range(1, count + 1):
            base.mob.write(f'{name}{i}', make(9000 + 40 * n + i), peak)
    with open(os.path.join(base.ROOT, 'tools/assets/sounds/tales.json'), 'w', encoding='utf8', newline='\n') as f:
        f.write(json.dumps({event: {'subtitle': 'subtitles.frostbound.' + event, 'sounds': [f'frostbound:{file}{i}' for i in range(1, FILES[file][1] + 1)]}
                            for event, file in EVENTS.items()}, indent=2) + '\n')
