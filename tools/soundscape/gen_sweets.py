"""The sounds of the sweet lands.

    python -E tools/soundscape/gen_sweets.py      (needs numpy + soundfile)

Synthesised like the rest of the soundscape. Writes OGG files to assets/frostbound/sounds/block/ and /entity/train/ and tools/assets/sounds/sweets.json. Run gen_assets.py afterwards.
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


def chug(seed):
    """One stroke of a small steam engine: a soft puff up the funnel, a knock of the rods, a tick of the rail joint."""
    rng, t = np.random.default_rng(seed), t_axis(0.42)
    puff = filtered(rng.standard_normal(len(t)), band(rng.uniform(420, 560), 340)) * np.clip(t / 0.012, 0, 1) * np.exp(-t * 15)
    low = np.sin(2 * np.pi * np.cumsum(78 * (1 + 0.5 * np.exp(-t * 40))) / SR) * np.exp(-t * 19)
    out = norm(puff) + 0.7 * low
    for at, f, g in ((0.0, 1150, 0.10), (0.11, 860, 0.08)):
        n = t_axis(0.42 - at)
        base.add(out, at, sum(np.sin(2 * np.pi * f * h * n + rng.uniform(0, 6)) * np.exp(-n * d) for h, d in ((1, 55), (2.76, 90))), g)
    out *= np.clip((0.42 - t) / 0.08, 0, 1)
    return reverb(norm(out), 0.5, 0.12, seed)


def whistle(seed):
    """A brass chime whistle of three notes, breathy, that rises into its pitch and sinks as the steam goes, with the mountains answering."""
    rng, long = np.random.default_rng(seed), 1.9
    t = t_axis(long + 0.4)
    open_ = np.clip(t / 0.07, 0, 1) * np.clip((long - t) / 0.28, 0, 1)
    bend = 1 - 0.09 * np.exp(-t * 26) - 0.10 * np.clip((t - long + 0.3) / 0.3, 0, 1) ** 1.6 + 0.0025 * np.sin(2 * np.pi * 5.3 * t)
    out = np.zeros(len(t))
    for f, g in ((466.2, 1.0), (554.4, 0.8), (698.5, 0.62)):
        phase = 2 * np.pi * np.cumsum(f * bend * (1 + rng.uniform(-.003, .003))) / SR
        out += g * (np.sin(phase) + 0.30 * np.sin(2 * phase + 0.7) + 0.16 * np.sin(3 * phase + 1.1) + 0.05 * np.sin(4 * phase))
    air = filtered(rng.standard_normal(len(t)), band(1500, 1100))
    out = (norm(out) + 0.13 * norm(air) * (1 + 0.6 * np.exp(-t * 9))) * open_
    return reverb(norm(out), 2.6, 0.34, seed)


def bell(seed):
    """The small brass bell on the boiler, swung three times."""
    rng, t = np.random.default_rng(seed), t_axis(2.4)
    out = np.zeros(len(t))
    for at, g in ((0.0, 1.0), (0.42, 0.8), (0.85, 0.62)):
        n = t_axis(2.4 - at)
        ring = sum(w * np.sin(2 * np.pi * 1046 * h * n + rng.uniform(0, 6)) * np.exp(-n * d) for h, w, d in ((0.5, .22, 2.4), (1, 1, 3.0), (1.19, .45, 3.6), (1.5, .28, 4.4), (2.0, .4, 5.0), (2.74, .16, 8), (3.9, .08, 13)))
        base.add(out, at, ring * np.clip(n / 0.002, 0, 1), g)
    out *= np.clip((2.4 - t) / 0.5, 0, 1)
    return reverb(norm(out), 1.2, 0.2, seed)


def creak(seed):
    """Heavy timber takes a load: the grain sticks and slips, faster as the beam bends, slower as it settles, and the hollow of the bridge answers."""
    rng, long = np.random.default_rng(seed), rng_long(seed)
    t = t_axis(long + 0.5)
    push = np.sin(np.pi * np.clip(t / long, 0, 1)) ** 0.8
    rate = rng.uniform(16, 24) + rng.uniform(26, 44) * push * (1 + 0.25 * np.sin(2 * np.pi * rng.uniform(1.1, 2.0) * t))
    turns = np.floor(np.cumsum(rate) / SR)
    out = np.zeros(len(t))
    woods = [(rng.uniform(205, 260), 1.0, 60), (rng.uniform(380, 470), 0.55, 85), (rng.uniform(640, 800), 0.28, 120)]
    for at in np.flatnonzero(np.diff(turns)) / SR:
        if at > long:
            break
        n = t_axis(0.09)
        slip = sum(g * np.sin(2 * np.pi * f * (1 + rng.uniform(-.02, .02)) * n) * np.exp(-n * d) for f, g, d in woods)
        base.add(out, at + rng.uniform(0, 0.004), slip, (0.35 + 0.65 * np.sin(np.pi * at / long)) * rng.uniform(0.6, 1.0))
    knock = t_axis(0.3)
    base.add(out, long * rng.uniform(0.8, 0.95), np.sin(2 * np.pi * 92 * knock) * np.exp(-knock * 22), 0.8)
    out = filtered(out, lambda f: 1 / (1 + (f / 1300) ** 3))
    out *= np.clip((long + 0.5 - t) / 0.3, 0, 1)
    return reverb(norm(out), 1.1, 0.22, seed)


def rng_long(seed):
    return 0.9 + 0.25 * (seed % 4)


FILES = {'block/pipe/thrum': (thrum, 3, 0.6), 'block/pipe/gurgle': (gurgle, 4, 0.4),
         'entity/train/chug': (chug, 4, 0.5), 'entity/train/whistle': (whistle, 2, 0.6), 'entity/train/bell': (bell, 2, 0.45),
         'block/trestle/creak': (creak, 4, 0.45)}
EVENTS = {'block.pipe.thrum': 'block/pipe/thrum', 'block.pipe.gurgle': 'block/pipe/gurgle',
          'entity.train.chug': 'entity/train/chug', 'entity.train.whistle': 'entity/train/whistle', 'entity.train.bell': 'entity/train/bell',
          'block.trestle.creak': 'block/trestle/creak'}

if __name__ == '__main__':
    for n, (name, (make, count, peak)) in enumerate(FILES.items()):
        for i in range(1, count + 1):
            base.mob.write(f'{name}{i}', make(12000 + 40 * n + i), peak)
    with open(os.path.join(base.ROOT, 'tools/assets/sounds/sweets.json'), 'w', encoding='utf8', newline='\n') as f:
        f.write(json.dumps({event: {'subtitle': 'subtitles.frostbound.' + event, 'sounds': [f'frostbound:{file}{i}' for i in range(1, FILES[file][1] + 1)]}
                            for event, file in EVENTS.items()}, indent=2) + '\n')
