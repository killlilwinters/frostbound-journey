"""The sounds of the sweet lands.

    python -E tools/soundscape/gen_sweets.py      (needs numpy + soundfile)

Synthesised like the rest of the soundscape. Writes OGG files to assets/frostbound/sounds/block/ and tools/assets/sounds/sweets.json. Run gen_assets.py afterwards.
"""
import json
import os

import numpy as np

import gen_soundscape as base
from gen_mob_sounds import SR, band, filtered, norm, reverb, t_axis


def thrum(seed):
    """A big piston somewhere behind the rock: it pushes, it draws back, and the copper of the pipe hums after it."""
    rng, t = np.random.default_rng(seed), t_axis(2.1)
    out = np.zeros(len(t))
    for at, weight, f in ((0.06, 1.0, 52), (0.62, 0.55, 44)):
        tail = t_axis(2.1 - at)
        swell = np.clip(tail / 0.05, 0, 1) ** 1.3 * np.exp(-tail * 4.6)
        fall = 2 * np.pi * np.cumsum(f * (1 + 0.55 * np.exp(-tail * 13))) / SR
        push = np.sin(fall) + 0.4 * np.sin(2 * fall + 0.4) + 0.16 * np.sin(3 * fall)
        hum = sum(g * np.sin(2 * np.pi * h * (1 + rng.uniform(-.006, .006)) * tail + rng.uniform(0, 6)) * np.exp(-tail * d) for h, g, d in ((131, .30, 3.4), (197, .20, 4.2), (311, .09, 6), (494, .04, 9)))
        air = filtered(rng.standard_normal(len(tail)), band(240, 130)) * np.exp(-tail * 7) * np.clip(tail / 0.03, 0, 1)
        base.add(out, at, push * swell + hum * np.clip(tail / 0.02, 0, 1) + 0.28 * norm(air), weight)
    out *= np.clip((2.1 - t) / 0.5, 0, 1)
    return reverb(norm(out), 1.3, 0.3, seed)


def gurgle(seed):
    """Something thick runs through a pipe: slow bubbles that rise in pitch as they close, over a soft rush."""
    rng, t = np.random.default_rng(seed), t_axis(1.8)
    out = np.zeros(len(t))
    for at in np.sort(rng.uniform(0.05, 1.35, 9)):
        n = t_axis(rng.uniform(0.09, 0.2))
        f = rng.uniform(150, 330) * (1 + rng.uniform(0.5, 1.1) * (n / n[-1]) ** 2)
        base.add(out, at, np.sin(2 * np.pi * np.cumsum(f) / SR) * np.clip(np.sin(np.pi * n / n[-1]), 0, 1) ** 1.5, rng.uniform(0.35, 1.0))
    rush = filtered(rng.standard_normal(len(t)), band(330, 190)) * (1 + 0.5 * np.sin(2 * np.pi * 1.7 * t + rng.uniform(0, 6)))
    out = norm(out) + 0.3 * norm(rush)
    out *= np.clip(t / 0.25, 0, 1) * np.clip((1.8 - t) / 0.4, 0, 1)
    return reverb(norm(filtered(out, lambda f: 1 / (1 + (f / 1100) ** 3))), 0.4, 0.15, seed)


FILES = {'block/pipe/thrum': (thrum, 3, 0.6), 'block/pipe/gurgle': (gurgle, 4, 0.4)}
EVENTS = {'block.pipe.thrum': 'block/pipe/thrum', 'block.pipe.gurgle': 'block/pipe/gurgle'}

if __name__ == '__main__':
    for n, (name, (make, count, peak)) in enumerate(FILES.items()):
        for i in range(1, count + 1):
            base.mob.write(f'{name}{i}', make(12000 + 40 * n + i), peak)
    with open(os.path.join(base.ROOT, 'tools/assets/sounds/sweets.json'), 'w', encoding='utf8', newline='\n') as f:
        f.write(json.dumps({event: {'subtitle': 'subtitles.frostbound.' + event, 'sounds': [f'frostbound:{file}{i}' for i in range(1, FILES[file][1] + 1)]}
                            for event, file in EVENTS.items()}, indent=2) + '\n')
