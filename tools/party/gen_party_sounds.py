"""Bells, ticks and a bang for New Year's Eve, all synthesised here.

    python -E -P tools/party/gen_party_sounds.py      (needs numpy + soundfile)

Writes OGG files to assets/frostbound/sounds/party/ and tools/assets/sounds/party.json. Run gen_assets.py afterwards.
"""
import json
import os
import sys

import numpy as np

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
sys.path.insert(0, os.path.join(ROOT, 'tools/mobs'))
import gen_mob_sounds as mob  # noqa: E402
from gen_mob_sounds import SR, band, filtered, norm, reverb, t_axis  # noqa: E402

mob.OUT = os.path.join(ROOT, 'src/main/resources/assets/frostbound/sounds/party')
# The partials of a cast church bell: hum, prime, minor third, fifth, nominal and the bright ones above.
PARTIALS = ((0.5, .55, 0.45), (1.0, 1.0, 0.8), (1.19, .75, 1.0), (1.5, .35, 1.4), (2.0, .85, 1.5), (2.51, .3, 2.4), (2.66, .25, 2.6), (3.01, .25, 3.2), (4.17, .16, 4.6), (5.43, .1, 6.5))


def bell(f0, seconds, decay, seed, strike=0.5):
    rng, t = np.random.default_rng(seed), t_axis(seconds)
    out = np.zeros(len(t))
    for ratio, gain, speed in PARTIALS:
        # Two almost equal modes per partial beat against each other, which is what makes a bell shimmer.
        for spread in (-0.0011, 0.0013):
            out += gain * 0.5 * np.sin(2 * np.pi * f0 * ratio * (1 + spread * rng.uniform(0.6, 1.4)) * t + rng.uniform(0, 6.28)) * np.exp(-t * speed * decay)
    clang = filtered(rng.standard_normal(len(t)), band(f0 * 6, f0 * 2.5)) * np.exp(-t * 55)
    return norm(out) + strike * norm(clang) * 0.4


def toll(seed):
    return reverb(bell(196.0, 3.6, 0.85, seed), 1.6, 0.25, seed, 2600)


def peal(seed):
    """Six bells rung down the scale again and again, a little out of step."""
    rng, seconds = np.random.default_rng(seed), 9.0
    out = np.zeros(int((seconds + 3) * SR))
    scale = [2 ** (s / 12) * 293.66 for s in (12, 11, 9, 7, 5, 4, 2, 0)]
    at, n = 0.0, 0
    while at < seconds - 1.2:
        f = scale[n % len(scale)]
        ring = bell(f, 2.6, 1.3, seed + n, 0.35) * rng.uniform(0.75, 1.0)
        i = int((at + abs(rng.normal(0, 0.012))) * SR)
        out[i:i + len(ring)] += ring
        n += 1
        at += 0.27 if n % len(scale) else 0.42
    deep = bell(146.83, 3.6, 0.8, seed + 99)
    for start in (0.0, 2.3, 4.6, 6.9):
        i = int(start * SR)
        out[i:i + len(deep)] += deep * 1.1
    return reverb(out, 1.6, 0.25, seed, 3200)


def tick(seed, high=True):
    rng, t = np.random.default_rng(seed), t_axis(0.16)
    f = 1750 if high else 1320
    wood = np.sin(2 * np.pi * f * t) * np.exp(-t * 95) + 0.6 * np.sin(2 * np.pi * f * 2.42 * t) * np.exp(-t * 150)
    knock = filtered(rng.standard_normal(len(t)), band(700, 320)) * np.exp(-t * 120)
    return reverb(norm(wood) + 0.8 * norm(knock), 0.15, 0.12, seed)


def pop(seed):
    """A small charge in a paper tube, then the paper streamers rustling out of it."""
    rng, t = np.random.default_rng(seed), t_axis(0.9)
    bang = np.tanh(3 * rng.standard_normal(len(t)) * np.exp(-t * 75)) + 1.4 * np.sin(2 * np.pi * np.cumsum(90 + 420 * np.exp(-t * 60)) / SR) * np.exp(-t * 38)
    rustle = np.zeros(len(t))
    for _ in range(46):
        i, n = int((0.03 + rng.exponential(0.16)) * SR), int(rng.uniform(0.004, 0.016) * SR)
        if i + n < len(t):
            rustle[i:i + n] += rng.standard_normal(n) * np.hanning(n) * rng.uniform(0.2, 1)
    rustle = filtered(rustle, lambda f: np.clip((f - 2200) / 2500, 0, 1))
    return reverb(norm(bang) + 0.28 * norm(rustle) * np.exp(-t * 2.5), 0.5, 0.18, seed)


SONGS = ('midnight_aurora', 'peppermint_waltz', 'clockwork_toybox', 'dies_irae_in_frost', 'the_infinite_cold', 'waltz_of_the_clockwork_pines', 'the_keeper_of_the_seal', 'symphony_of_cocoa_and_brass')


def main():
    for i in (1, 2):
        mob.write(f'toll{i}', toll(i))
        mob.write(f'tick{i}', tick(i, i == 1), 0.6)
    mob.write('peal', peal(7))
    for i in (1, 2, 3):
        mob.write(f'pop{i}', pop(i))

    def event(name, files, **extra):
        return {name: {**({} if name.startswith('music') else {'subtitle': 'subtitles.frostbound.' + name}), 'sounds': [{'name': 'frostbound:party/' + f, **extra} if extra else 'frostbound:party/' + f for f in files]}}
    sounds = {**event('block.countdown_clock.toll', ['toll1', 'toll2']), **event('block.countdown_clock.peal', ['peal']),
              **event('block.countdown_clock.tick', ['tick1', 'tick2']), **event('item.party_popper.pop', ['pop1', 'pop2', 'pop3'])}
    for song in SONGS:
        sounds['music_disc.' + song] = {'sounds': [{'name': 'frostbound:records/' + song, 'stream': True}]}
    with open(os.path.join(ROOT, 'tools/assets/sounds/party.json'), 'w', encoding='utf8', newline='\n') as f:
        f.write(json.dumps(sounds, indent=2) + '\n')
    print('party sounds written')


if __name__ == '__main__':
    main()
