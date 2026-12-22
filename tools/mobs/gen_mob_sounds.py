"""Mob audio: sleigh bells, war horn, wraith shriek, goblin cackle, ground slam and clockwork are synthesised here; the
everyday voices are vanilla sound events at another pitch.

    python -E -P tools/mobs/gen_mob_sounds.py      (needs numpy + soundfile; soundfile may live in the user site)

Writes OGG files to assets/frostbound/sounds/entity/ and tools/assets/sounds/mobs.json. Run gen_assets.py afterwards.
"""
import json
import os

import numpy as np
import soundfile as sf

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
OUT = os.path.join(ROOT, 'src/main/resources/assets/frostbound/sounds/entity')
SR = 32_000


def t_axis(seconds):
    return np.arange(int(seconds * SR)) / SR


def norm(x, peak=0.85):
    return x / (np.abs(x).max() + 1e-9) * peak


def fade(x, a=0.004, r=0.03):
    n, m = int(a * SR), int(r * SR)
    x = x.copy()
    x[:n] *= np.linspace(0, 1, n)
    x[-m:] *= np.linspace(1, 0, m)
    return x


def filtered(x, shape):
    spectrum = np.fft.rfft(x)
    return np.fft.irfft(spectrum * shape(np.fft.rfftfreq(len(x), 1 / SR)), len(x))


def band(centre, width):
    return lambda f: np.exp(-0.5 * ((f - centre) / width) ** 2)


def reverb(x, seconds=0.8, wet=0.35, seed=1, bright=3500):
    rng = np.random.default_rng(seed)
    n = int(seconds * SR)
    tail = rng.standard_normal(n) * np.exp(-np.linspace(0, 7, n))
    tail = filtered(tail, lambda f: 1 / (1 + (f / bright) ** 2))
    size = len(x) + n
    y = np.fft.irfft(np.fft.rfft(x, size) * np.fft.rfft(tail, size), size)
    dry = np.pad(x, (0, n))
    return dry * (1 - wet) + norm(y, np.abs(x).max()) * wet


def write(name, x, peak=0.85):
    path = os.path.join(OUT, name + '.ogg')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    sf.write(path, fade(norm(x, peak)).astype(np.float32), SR, format='OGG', subtype='VORBIS')


def bells(seed):
    """A strap of small brass jingles shaken two or three times."""
    rng, n = np.random.default_rng(seed), int(0.75 * SR)
    out = np.zeros(n + SR)
    for shake in np.cumsum(rng.uniform(0.11, 0.2, 3)) - 0.1:
        for _ in range(9):
            start = int((shake + rng.normal(0, 0.012)) * SR)
            t = t_axis(rng.uniform(0.18, 0.4))
            f0 = rng.uniform(2900, 4600)
            tone = sum(g * np.sin(2 * np.pi * f0 * r * t + rng.uniform(0, 6)) for r, g in ((1, 1), (1.51, .55), (2.13, .4), (2.74, .2)))
            start = max(0, start)
            out[start:start + len(t)] += tone * np.exp(-t * rng.uniform(14, 24)) * rng.uniform(0.4, 1)
    return reverb(out[:n], 0.4, 0.18, seed)


def war_horn(seed, f0=98.0):
    """A long low blast that swells, bends up a fifth and dies away over the snow."""
    t = t_axis(2.7)
    swell = np.clip(t / 0.35, 0, 1) ** 1.5 * np.clip((2.7 - t) / 0.7, 0, 1)
    bend = np.where(t < 1.15, 1.0, 1.0 + 0.5 * np.clip((t - 1.15) / 0.09, 0, 1))
    pitch = f0 * bend * (1 + 0.006 * np.sin(2 * np.pi * 5.2 * t) * np.clip(t - 0.5, 0, 1)) * (1 - 0.05 * np.exp(-t * 9))
    phase = 2 * np.pi * np.cumsum(pitch) / SR
    brass = sum(np.sin(k * phase + 0.2 * k) * k ** -(1.75 - 0.75 * swell) for k in range(1, 22))
    breath = filtered(np.random.default_rng(seed).standard_normal(len(t)), band(900, 500))
    return reverb((np.tanh(brass * 1.4) + 0.12 * norm(breath)) * swell, 1.6, 0.4, seed, 1800)


def shriek(seed):
    rng = np.random.default_rng(seed)
    t = t_axis(1.5)
    contour = 620 + 1150 * np.sin(np.pi * np.clip(t / 1.35, 0, 1)) ** 0.7 + 70 * np.sin(2 * np.pi * 11 * t) + 40 * np.sin(2 * np.pi * 27 * t)
    out = np.zeros(len(t))
    for detune, gain in ((1, 1), (1.493, .6), (0.747, .5), (2.02, .35)):
        ph = 2 * np.pi * np.cumsum(contour * detune * (1 + 0.004 * rng.standard_normal() )) / SR
        out += gain * np.sin(ph + 2.2 * np.sin(ph * 0.5))
    air = filtered(rng.standard_normal(len(t)), band(2600, 1300))
    env = np.clip(t / 0.12, 0, 1) * np.clip((1.5 - t) / 0.6, 0, 1) ** 1.4
    return reverb((norm(out) * 0.7 + norm(air) * 0.55) * env, 1.4, 0.45, seed, 4200)


def whisper(seed):
    rng = np.random.default_rng(seed)
    t = t_axis(1.7)
    noise = rng.standard_normal(len(t))
    out = sum(filtered(noise, band(f, w)) * (0.5 + 0.5 * np.sin(2 * np.pi * r * t + p)) * g
              for f, w, r, p, g in ((420, 60, 1.3, 0, 1), (780, 90, 1.9, 2, .8), (1500, 180, 2.7, 4, .6), (2900, 420, 5.3, 1, .35)))
    return reverb(out * np.clip(np.sin(np.pi * t / 1.7), 0, 1) ** 1.2, 1.0, 0.4, seed)


def cackle(seed):
    """Quick rising "heh-heh-heh" out of a very small throat."""
    rng, parts = np.random.default_rng(seed), []
    base = rng.uniform(430, 520)
    for i in range(rng.integers(4, 7)):
        t = t_axis(rng.uniform(0.075, 0.1))
        f = base * (1 + 0.07 * i) * (1.18 - 0.45 * t / t[-1])
        ph = 2 * np.pi * np.cumsum(f) / SR
        voice = sum(np.sin(k * ph) / k ** 0.8 for k in range(1, 14))
        voice = filtered(voice, lambda fr: band(1150, 260)(fr) + 0.8 * band(2650, 380)(fr) + 0.25 * band(600, 200)(fr))
        breath = filtered(rng.standard_normal(len(t)), band(2400, 900)) * 0.25
        parts += [(norm(voice) + norm(breath) * 0.3) * np.clip(np.sin(np.pi * t / t[-1]), 0, 1) ** 0.6 * (1 - 0.06 * i), np.zeros(int(rng.uniform(0.035, 0.06) * SR))]
    return np.concatenate(parts)


def slam(seed):
    rng = np.random.default_rng(seed)
    t = t_axis(1.1)
    thump = np.sin(2 * np.pi * np.cumsum(34 + 85 * np.exp(-t * 16)) / SR) * np.exp(-t * 5.5)
    crack = np.zeros(len(t))
    for _ in range(38):
        s, n = int(abs(rng.normal(0, 0.16)) * SR), int(rng.uniform(0.004, 0.03) * SR)
        if s + n < len(t):
            crack[s:s + n] += rng.standard_normal(n) * np.exp(-np.linspace(0, 7, n)) * rng.uniform(0.2, 1)
    crack = filtered(crack, lambda f: (f > 1100) * 1.0 + 0.1)
    rumble = filtered(rng.standard_normal(len(t)), band(110, 60)) * np.exp(-t * 3.6)
    return reverb(np.tanh(1.5 * thump) + 0.5 * norm(crack) + 0.5 * norm(rumble), 0.7, 0.2, seed)


def clockwork(seed):
    rng = np.random.default_rng(seed)
    out = np.zeros(int(1.0 * SR))
    at = 0.02
    while at < 0.85:
        t = t_axis(0.05)
        f = rng.uniform(2300, 2700)
        click = (np.sin(2 * np.pi * f * t) + 0.6 * np.sin(2 * np.pi * f * 1.62 * t)) * np.exp(-t * 130) + rng.standard_normal(len(t)) * np.exp(-t * 400) * 0.6
        i = int(at * SR)
        out[i:i + len(t)] += click * rng.uniform(0.7, 1)
        at += 0.062 - 0.02 * at
    return out


def roar(seed):
    rng = np.random.default_rng(seed)
    t = t_axis(1.7)
    pitch = 62 + 34 * np.sin(np.pi * np.clip(t / 1.5, 0, 1)) + 5 * rng.standard_normal(len(t)).cumsum() / 180
    ph = 2 * np.pi * np.cumsum(pitch) / SR
    growl = np.tanh(3 * sum(np.sin(k * ph) / k for k in range(1, 26))) * (0.7 + 0.3 * np.sin(2 * np.pi * 23 * t))
    growl = filtered(growl, lambda f: band(330, 160)(f) + 0.7 * band(850, 260)(f) + 0.35 * band(2200, 600)(f) + 0.5 * band(90, 50)(f))
    air = filtered(rng.standard_normal(len(t)), band(1500, 900))
    env = np.clip(t / 0.1, 0, 1) * np.clip((1.7 - t) / 0.7, 0, 1)
    return reverb((norm(growl) + 0.3 * norm(air)) * env, 1.5, 0.35, seed, 2200)


def glide(seed):
    rng = np.random.default_rng(seed)
    t = t_axis(0.9)
    noise = rng.standard_normal(len(t))
    return (filtered(noise, band(3200, 1500)) + 0.6 * filtered(noise, band(700, 250))) * np.clip(np.sin(np.pi * t / 0.9), 0, 1) ** 1.2


SYNTH = {'reindeer/bells': (bells, 3, 0.7), 'frost_pillager/horn': (war_horn, 1, 0.95), 'frost_wraith/shriek': (shriek, 2, 0.8),
         'frost_wraith/whisper': (whisper, 3, 0.6), 'snowball_goblin/cackle': (cackle, 4, 0.7), 'frost_brute/slam': (slam, 2, 0.95),
         'nutcracker_golem/clockwork': (clockwork, 2, 0.6), 'labyrinth_warden/roar': (roar, 2, 0.95), 'sled/glide': (glide, 2, 0.5)}


def ours(name, volume=1.0, pitch=1.0):
    return [{'name': f'frostbound:entity/{name}{i + 1}', 'volume': volume, 'pitch': pitch} for i in range(SYNTH[name][1])]


def vanilla(event, pitch=1.0, volume=1.0):
    return [{'name': 'minecraft:' + event, 'type': 'event', 'pitch': pitch, 'volume': volume}]


EVENTS = {
    'reindeer.ambient': vanilla('entity.goat.ambient', 0.62, 0.7), 'reindeer.hurt': vanilla('entity.goat.hurt', 0.65), 'reindeer.death': vanilla('entity.goat.death', 0.62),
    'reindeer.bells': ours('reindeer/bells'),
    'nutcracker_golem.ambient': ours('nutcracker_golem/clockwork', 0.6), 'nutcracker_golem.hurt': vanilla('entity.iron_golem.hurt', 1.35),
    'nutcracker_golem.death': vanilla('entity.iron_golem.death', 1.2), 'nutcracker_golem.wind': ours('nutcracker_golem/clockwork'),
    'ice_walker.ambient': vanilla('entity.frostbite.ambient', 0.75), 'ice_walker.hurt': vanilla('entity.frostbite.hurt', 0.8), 'ice_walker.death': vanilla('entity.frostbite.death', 0.78),
    'ice_archer.ambient': vanilla('entity.stray.ambient', 1.15), 'ice_archer.hurt': vanilla('entity.stray.hurt', 1.15), 'ice_archer.death': vanilla('entity.stray.death', 1.1),
    'frost_wraith.ambient': ours('frost_wraith/whisper'), 'frost_wraith.hurt': vanilla('entity.phantom.hurt', 0.7), 'frost_wraith.death': ours('frost_wraith/shriek', 0.8, 0.7),
    'frost_wraith.shriek': ours('frost_wraith/shriek'),
    'snowball_goblin.ambient': ours('snowball_goblin/cackle'), 'snowball_goblin.hurt': vanilla('entity.vex.hurt', 0.95), 'snowball_goblin.death': vanilla('entity.vex.death', 0.85),
    'frost_pillager.ambient': vanilla('entity.pillager.ambient', 0.72), 'frost_pillager.hurt': vanilla('entity.vindicator.hurt', 0.8), 'frost_pillager.death': vanilla('entity.vindicator.death', 0.76),
    'frost_pillager.horn': ours('frost_pillager/horn'), 'frost_pillager.shoot': vanilla('item.crossbow.shoot', 0.8),
    'frost_brute.ambient': vanilla('entity.ravager.ambient', 0.75), 'frost_brute.hurt': vanilla('entity.ravager.hurt', 0.75), 'frost_brute.death': vanilla('entity.ravager.death', 0.7),
    'frost_brute.slam': ours('frost_brute/slam'), 'frost_brute.swing': vanilla('item.trident.throw', 0.55),
    'undead_iceman.ambient': vanilla('entity.husk.ambient', 0.62, 0.7), 'undead_iceman.hurt': vanilla('entity.husk.hurt', 0.7), 'undead_iceman.death': vanilla('entity.husk.death', 0.66),
    'undead_ice_archer.ambient': vanilla('entity.bogged.ambient', 0.75), 'undead_ice_archer.hurt': vanilla('entity.bogged.hurt', 0.8), 'undead_ice_archer.death': vanilla('entity.bogged.death', 0.75),
    'labyrinth_warden.ambient': vanilla('entity.piglin_brute.ambient', 0.5), 'labyrinth_warden.hurt': vanilla('entity.iron_golem.damage', 0.7, 0.8), 'labyrinth_warden.death': ours('labyrinth_warden/roar', 1.0, 0.75),
    'labyrinth_warden.roar': ours('labyrinth_warden/roar'),
    'ice_chunk.shatter': vanilla('block.glass.break', 0.55, 1.0), 'sled.glide': ours('sled/glide'),
}


def main():
    for name, (make, count, peak) in SYNTH.items():
        for i in range(count):
            write(f'{name}{i + 1}', make(900 + 37 * i + len(name)), peak)
    fragment = {'entity.' + k: {'subtitle': 'subtitles.frostbound.entity.' + k, 'sounds': v} for k, v in EVENTS.items()}
    path = os.path.join(ROOT, 'tools/assets/sounds/mobs.json')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf8', newline='\n') as f:
        json.dump(fragment, f, indent=2)
        f.write('\n')
    print(len(fragment), 'mob sound events')


if __name__ == '__main__':
    main()
