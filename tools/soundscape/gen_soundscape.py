"""The sounds of the places: deep snow underfoot, a steam vent, clockwork wheels, the outpost padlock, the voice of an Ice Blaze.

    python -E -P tools/soundscape/gen_soundscape.py      (needs numpy + soundfile)

Everything is synthesised here, at the loudness of the vanilla sounds it stands beside (a vanilla snow step peaks near 0.2). Writes OGG files to assets/frostbound/sounds/{block,entity/ice_blaze}/ and
tools/assets/sounds/soundscape.json. Run tools/nether/gen_sounds.py before it if that changed, and gen_assets.py afterwards.
"""
import json
import os
import sys

import numpy as np

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
sys.path.insert(0, os.path.join(ROOT, 'tools/mobs'))
import gen_mob_sounds as mob  # noqa: E402
from gen_mob_sounds import SR, band, filtered, norm, reverb, t_axis  # noqa: E402

mob.OUT = os.path.join(ROOT, 'src/main/resources/assets/frostbound/sounds')


def add(out, at, piece, gain=1.0):
    i = max(0, int(at * SR))
    piece = piece[:max(0, len(out) - i)]
    out[i:i + len(piece)] += piece * gain


def hump(t, centre, width):
    return np.exp(-0.5 * ((t - centre) / width) ** 2)


def crunch(seed):
    """A boot goes into cold, settled snow: hundreds of grains break under the heel, then under the toe, over a soft thump."""
    rng, t = np.random.default_rng(seed), t_axis(0.42)
    heel, toe = 0.07 + rng.uniform(-.01, .01), 0.2 + rng.uniform(-.02, .02)
    out = np.zeros(len(t))
    for centre, width, grains, weight in ((heel, 0.018, 190, 1.0), (toe, 0.025, 210, 0.7)):
        for at in np.abs(rng.normal(centre, width, grains)):
            n = int(rng.uniform(0.0008, 0.0042) * SR)
            add(out, at, rng.standard_normal(n) * np.hanning(n), weight * rng.lognormal(-0.5, 0.6))
    out = filtered(out, lambda f: np.clip((f - 160) / 420, 0, 1) / (1 + (f / 1500) ** 2.2))
    # Packed snow creaks a little where the grains slide over each other.
    f = rng.uniform(640, 860) * (1 + 0.22 * (t - heel) / 0.2 + 0.03 * np.cumsum(rng.standard_normal(len(t))) / np.sqrt(len(t)))
    creak = np.sign(np.sin(2 * np.pi * np.cumsum(f) / SR)) * hump(t, toe - 0.02, 0.045)
    creak = filtered(creak * (0.6 + 0.4 * rng.standard_normal(len(t))), band(1150, 450))
    thump = np.sin(2 * np.pi * np.cumsum(62 + 60 * np.exp(-t * 40)) / SR) * hump(t, heel + 0.01, 0.028)
    return norm(out) + 0.12 * norm(creak) + 0.3 * thump


def hiss(seed):
    """Pressure lets go through a brass lip: a chuff, a rush of steam, a sputter when it runs dry."""
    rng, seconds = np.random.default_rng(seed), rng_seconds(seed)
    t = t_axis(seconds)
    env = np.clip(t / 0.035, 0, 1) * np.exp(-t * 2.6 / seconds) * np.clip((seconds - t) / 0.35, 0, 1)
    rush = filtered(rng.standard_normal(len(t)), lambda f: np.clip((f - 900) / 2600, 0, 1) / (1 + (f / 9000) ** 4))
    body = filtered(rng.standard_normal(len(t)), band(620, 260))
    flutter = 1 + 0.35 * filtered(rng.standard_normal(len(t)), lambda f: (f < 24) * 1.0) / 0.03
    sputter = np.ones(len(t))
    late = t > seconds * 0.62
    sputter[late] = (np.sin(2 * np.pi * np.cumsum(rng.uniform(16, 22) - 9 * (t[late] - seconds * 0.62)) / SR) > -0.2) * 1.0
    sputter = filtered(sputter, lambda f: (f < 180) * 1.0)
    chuff = norm(body) * np.exp(-t * 16) * 0.7
    whistle = np.sin(2 * np.pi * np.cumsum(2350 - 260 * t) / SR) * hump(t, 0.12, 0.09) * 0.05
    return reverb(norm(rush * np.clip(flutter, 0.4, 1.6)) * env * sputter + chuff + whistle, 0.35, 0.12, seed)


def rng_seconds(seed):
    return float(np.random.default_rng(seed + 900).uniform(1.0, 1.5))


def tooth(seed, large):
    """One tooth drops into the next wheel. Small wheels tick; a large one lands with some weight and rings in its spokes."""
    rng, t = np.random.default_rng(seed), t_axis(0.5 if large else 0.2)
    f = rng.uniform(330, 390) if large else rng.uniform(1150, 1400)
    modes = ((1, 1, 26), (2.76, .55, 40), (5.4, .3, 65), (8.93, .12, 90)) if large else ((1, 1, 75), (2.4, .5, 110), (4.1, .3, 150))
    metal = sum(g * np.sin(2 * np.pi * f * r * t + rng.uniform(0, 6)) * np.exp(-t * d) for r, g, d in modes)
    knock = filtered(rng.standard_normal(len(t)), band(240 if large else 850, 130 if large else 400)) * np.exp(-t * (48 if large else 130))
    click = rng.standard_normal(len(t)) * np.exp(-t * 700)
    out = norm(metal) * 0.75 + norm(knock) * (0.9 if large else 0.6) + click * 0.25
    # The wheel behind it follows a moment later.
    late = np.zeros(len(t))
    add(late, 0.052 if large else 0.03, out, 0.35)
    return reverb(out + late, 0.6 if large else 0.3, 0.2, seed, 2600)


def padlock(seed):
    """A key as long as a hand turns twice, the shackle drops, and the chain runs out over stone."""
    rng = np.random.default_rng(seed)
    out = np.zeros(int(2.5 * SR))

    def iron(f, seconds, decay, gain, at):
        t = t_axis(seconds)
        ring = sum(g * np.sin(2 * np.pi * f * r * (1 + rng.normal(0, .004)) * t + rng.uniform(0, 6)) * np.exp(-t * decay * d)
                   for r, g, d in ((1, 1, 1), (1.58, .7, 1.2), (2.24, .6, 1.5), (3.37, .4, 2.1), (4.9, .22, 3)))
        add(out, at, norm(ring) + 0.5 * rng.standard_normal(len(t)) * np.exp(-t * 320), gain)

    for at in (0.02, 0.09, 0.15):                                                             # wards passing
        iron(rng.uniform(1500, 1900), 0.09, 60, 0.2, at)
    iron(410, 0.35, 22, 0.55, 0.27)                                                           # first turn
    iron(330, 0.4, 20, 0.7, 0.52)                                                             # second turn
    iron(158, 0.9, 7.5, 1.3, 0.74)                                                            # the shackle lets go
    t = t_axis(0.6)
    add(out, 0.75, np.sin(2 * np.pi * np.cumsum(48 + 60 * np.exp(-t * 28)) / SR) * np.exp(-t * 11), 1.4)
    at, step = 0.98, 0.085                                                                    # links over the edge, faster and faster
    while at < 1.72:
        iron(rng.uniform(900, 1700), 0.12, 38, rng.uniform(0.18, 0.4), at)
        at += step * rng.uniform(0.7, 1.3)
        step = max(0.03, step * 0.92)
    t = t_axis(0.5)
    add(out, 1.76, filtered(rng.standard_normal(len(t)), band(180, 110)) / 0.1 * np.exp(-t * 16), 0.18)      # the heap lands on stone
    iron(240, 0.5, 14, 0.5, 1.76)
    return reverb(out, 1.3, 0.24, seed, 2200)


def grind(seed):
    """Two slabs of stone drag apart on an iron rail."""
    rng, t = np.random.default_rng(seed), t_axis(1.15)
    rough = filtered(rng.standard_normal(len(t)), lambda f: 1 / (1 + (f / 420) ** 2) * (f > 45))
    stick = 0.45 + 0.55 * np.clip(filtered(rng.standard_normal(len(t)), lambda f: ((f > 5) & (f < 30)) * 1.0) / 0.035, -0.6, 1.6)
    grit = np.zeros(len(t))
    for at in rng.uniform(0, 1.05, 260):
        n = int(rng.uniform(0.001, 0.005) * SR)
        add(grit, at, rng.standard_normal(n) * np.hanning(n), rng.lognormal(-1, 0.7))
    rail = sum(np.sin(2 * np.pi * f * t + p) for f, p in ((523, 0), (787, 2), (1191, 4))) * filtered(rng.standard_normal(len(t)), lambda f: (f < 40) * 1.0)
    env = np.clip(t / 0.06, 0, 1) * np.clip((1.15 - t) / 0.3, 0, 1)
    return reverb((norm(rough) * stick + 0.3 * norm(filtered(grit, band(1700, 1000))) + 0.07 * norm(rail)) * env, 0.9, 0.22, seed, 1800)


def glass(rng, f, seconds, decay):
    """A thin rod of ice, struck: inharmonic like a free bar, beating slightly."""
    t = t_axis(seconds)
    return sum(g * 0.5 * (np.sin(2 * np.pi * f * r * t) + np.sin(2 * np.pi * f * r * 1.0021 * t + 1)) * np.exp(-t * decay * d)
               for r, g, d in ((1, 1, 1), (2.756, .42, 1.7), (5.404, .16, 3)))


def crackle(rng, seconds, count, gain=1.0):
    out = np.zeros(int(seconds * SR))
    for at in rng.uniform(0, seconds - 0.02, count):
        n = int(rng.uniform(0.0005, 0.003) * SR)
        add(out, at, rng.standard_normal(n) * np.exp(-np.linspace(0, 5, n)), gain * rng.lognormal(-0.8, 0.8))
    return filtered(out, lambda f: np.clip((f - 1400) / 1800, 0, 1))


ICE = [1174.7 * 2 ** (s / 12) for s in (0, 1, 5, 7, 8, 12, 13)]                               # cold and unfriendly: a minor second against the root


def blaze_breath(seed):
    """Its icicles touch as they turn round the core. Under them the core breathes, slowly."""
    rng, t = np.random.default_rng(seed), t_axis(2.0)
    out = np.zeros(len(t))
    at = 0.05
    while at < 1.35:
        add(out, at, glass(rng, rng.choice(ICE) * rng.choice([1, 2]), 0.7, rng.uniform(5, 9)), rng.uniform(0.12, 0.4))
        at += rng.exponential(0.12) + 0.03
    air = filtered(rng.standard_normal(len(t)), band(520, 200)) + 0.5 * filtered(rng.standard_normal(len(t)), band(1350, 330))
    breath = norm(air) * (0.5 - 0.5 * np.cos(2 * np.pi * np.clip(t / 1.7, 0, 1))) ** 1.4
    return reverb(norm(out) * 0.62 + breath * 0.5 + 0.3 * norm(crackle(rng, 2.0, 70)), 1.1, 0.3, seed, 5200)


def blaze_hurt(seed):
    rng = np.random.default_rng(seed)
    out = np.zeros(int(0.8 * SR))
    t = t_axis(0.12)
    add(out, 0, filtered(rng.standard_normal(len(t)), lambda f: (f > 700) * 1.0) * np.exp(-t * 60), 1.6)
    for i in range(5):
        add(out, abs(rng.normal(0.02, 0.03)), glass(rng, ICE[rng.integers(len(ICE))] * rng.choice([1, 1.5]), 0.5, 11), rng.uniform(0.25, 0.5))
    return reverb(norm(out) + 0.35 * norm(crackle(rng, 0.8, 60)) * np.exp(-t_axis(0.8) * 6), 0.7, 0.25, seed, 5200)


def blaze_death(seed):
    """The ring of rods falls out of the air, each lower than the one before, and the breath goes out."""
    rng, t = np.random.default_rng(seed), t_axis(2.2)
    out = mob.glassfall(seed)[:len(t)] * 0.7
    for i, f in enumerate(sorted(ICE, reverse=True)):
        add(out, 0.06 + i * 0.13, glass(rng, f * 0.75, 0.9, 5), 0.32)
    air = norm(filtered(rng.standard_normal(len(t)), band(430, 170))) * np.exp(-t * 2.2) * 0.45
    return reverb(out + air, 1.3, 0.3, seed, 4600)


FILES = {
    'block/deep_snow/crunch': (crunch, 6, 0.36), 'block/steam_vent/hiss': (hiss, 3, 0.75),
    'block/clockwork_gear/small': (lambda s: tooth(s, False), 3, 0.7), 'block/clockwork_gear/large': (lambda s: tooth(s, True), 3, 0.85),
    'block/outpost_vault/padlock': (padlock, 1, 0.95), 'block/outpost_vault/grind': (grind, 2, 0.8),
    'entity/ice_blaze/breath': (blaze_breath, 4, 0.75), 'entity/ice_blaze/hurt': (blaze_hurt, 3, 0.85), 'entity/ice_blaze/death': (blaze_death, 1, 0.9),
}
EVENTS = {
    'block.deep_snow.step': 'block/deep_snow/crunch', 'block.steam_vent.hiss': 'block/steam_vent/hiss',
    'block.clockwork_gear.tick': 'block/clockwork_gear/small', 'block.clockwork_gear.clack': 'block/clockwork_gear/large',
    'block.outpost_vault.unlock': 'block/outpost_vault/padlock', 'block.outpost_vault.grind': 'block/outpost_vault/grind',
    'entity.ice_blaze.ambient': 'entity/ice_blaze/breath', 'entity.ice_blaze.hurt': 'entity/ice_blaze/hurt', 'entity.ice_blaze.death': 'entity/ice_blaze/death',
}


def main():
    for n, (name, (make, count, peak)) in enumerate(FILES.items()):
        for i in range(1, count + 1):
            mob.write(f'{name}{i}', make(4000 + 40 * n + i), peak)
    sounds = {event: {'subtitle': 'subtitles.frostbound.' + event, 'sounds': [f'frostbound:{file}{i}' for i in range(1, FILES[file][1] + 1)]}
              for event, file in EVENTS.items()}
    with open(os.path.join(ROOT, 'tools/assets/sounds/soundscape.json'), 'w', encoding='utf8', newline='\n') as f:
        f.write(json.dumps(sounds, indent=2) + '\n')
    print(len(sounds), 'events')


if __name__ == '__main__':
    main()
