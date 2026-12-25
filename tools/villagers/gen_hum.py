"""The voice in which villagers hum: a note with the mouth closed, through the nose, at two heights so that nobody has to be stretched far.

    python -E tools/villagers/gen_hum.py      (needs numpy + soundfile)

Synthesised from scratch. The strengths of its overtones follow what one measures in a person who hums; no sound of the game is copied. Writes OGG files to assets/frostbound/sounds/entity/villager/ and
tools/assets/sounds/villagers.json. Run gen_assets.py afterwards. The Java side (VillageLife) knows which notes these are: 50 and 60 on a keyboard.
"""
import json
import os
import sys

import numpy as np

sys.path[:0] = [os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', d) for d in ('soundscape', 'mobs')]
import gen_soundscape as base  # noqa: E402
from gen_mob_sounds import SR, band, filtered, norm, reverb, t_axis  # noqa: E402

NOTES = {'low': 50, 'high': 60}


def hum(key, seed):
    rng, t = np.random.default_rng(seed), t_axis(1.0)
    f0 = 440 * 2 ** ((key - 69) / 12)
    scoop = 1 - 0.07 * np.exp(-t / 0.035)                                                  # it slides up to the note, as somebody does who hums to himself
    shake = 1 + 0.006 * np.sin(2 * np.pi * (4.8 + 0.5 * rng.random()) * t + rng.uniform(0, 6)) * np.clip((t - 0.18) / 0.25, 0, 1)
    ph = 2 * np.pi * np.cumsum(f0 * scoop * shake) / SR
    voice = sum(np.sin(k * ph + rng.uniform(0, 6)) / k ** 0.9 for k in range(1, int(4200 / f0)))
    nose = rng.uniform(0.92, 1.08)
    # the long room behind the nose rings low; above it there is a hole, and two weak hills
    voice = filtered(voice, lambda f: band(250 * nose, 110)(f) + 0.10 * band(620 * nose, 120)(f) + 0.17 * band(1050 * nose, 160)(f) + 0.07 * band(2150 * nose, 300)(f))
    air = filtered(rng.standard_normal(len(t)), band(900, 500))
    env = np.clip(t / 0.05, 0, 1) ** 0.8 * np.where(t < 0.34, 1, np.exp(-(t - 0.34) / 0.17)) * np.clip((1.0 - t) / 0.08, 0, 1)
    return reverb((norm(voice) + 0.025 * norm(air)) * env, 0.5, 0.1, seed, 2400)


if __name__ == '__main__':
    out = {}
    for name, key in NOTES.items():
        for i in range(1, 4):
            base.mob.write(f'entity/villager/hum_{name}{i}', hum(key, 9100 + 10 * key + i), 0.62)
        out[f'entity.villager.hum_{name}'] = {'subtitle': 'subtitles.frostbound.entity.villager.hum', 'sounds': [f'frostbound:entity/villager/hum_{name}{i}' for i in range(1, 4)]}
    with open(os.path.join(base.ROOT, 'tools/assets/sounds/villagers.json'), 'w', encoding='utf8', newline='\n') as f:
        f.write(json.dumps(out, indent=2) + '\n')
