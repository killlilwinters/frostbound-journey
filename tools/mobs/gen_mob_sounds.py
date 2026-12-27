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


def goblin_ha(rng, f0, seconds, strength):
    """One "ha" out of the same small throat as the cackle: it starts with breath, opens and drops."""
    t = t_axis(seconds)
    f = f0 * (1.16 - 0.4 * t / t[-1]) * (1 + 0.012 * np.sin(2 * np.pi * 27 * t))
    ph = 2 * np.pi * np.cumsum(f) / SR
    voice = sum(np.sin(k * ph) / k ** 0.85 for k in range(1, 14))
    voice = filtered(voice, lambda fr: band(980, 260)(fr) + 0.75 * band(1750, 330)(fr) + 0.35 * band(2900, 420)(fr) + 0.3 * band(560, 180)(fr))
    breath = filtered(rng.standard_normal(len(t)), band(2100, 900)) * np.exp(-t * 26)
    return (norm(voice) * np.clip(np.sin(np.pi * t / t[-1]), 0, 1) ** 0.55 + 0.35 * norm(breath)) * strength


def goblin_laugh(seed):
    """It has hit somebody on the head: a snort that it cannot hold back, then a belly laugh in two breaths."""
    rng = np.random.default_rng(seed)
    n = int(0.16 * SR)
    snort = filtered(rng.standard_normal(n), band(1500, 700)) * np.sin(np.pi * np.linspace(0, 1, n)) ** 2
    parts, base = [norm(snort) * 0.4, np.zeros(int(0.05 * SR))], rng.uniform(395, 450)
    for breath, count in enumerate((rng.integers(5, 7), rng.integers(4, 6))):
        for i in range(count):
            rise = 1 + 0.09 * np.sin(np.pi * i / count) + 0.05 * breath
            parts += [goblin_ha(rng, base * rise, rng.uniform(0.095, 0.125), 1 - 0.07 * i), np.zeros(int(rng.uniform(0.04, 0.065) * SR))]
        if not breath:
            m = int(0.17 * SR)                                                                       # it has to breathe in
            parts += [norm(filtered(rng.standard_normal(m), band(2700, 800)) * np.linspace(0, 1, m) ** 2) * 0.22, np.zeros(int(0.03 * SR))]
    return np.concatenate(parts)


def goblin_giggle(seed):
    """What is still left of the laugh while it runs: three or four short ones, each softer than the last."""
    rng, parts = np.random.default_rng(seed), []
    base = rng.uniform(480, 545)
    for i in range(rng.integers(3, 5)):
        parts += [goblin_ha(rng, base * (1 - 0.035 * i), rng.uniform(0.07, 0.09), 0.8 ** i), np.zeros(int(rng.uniform(0.05, 0.085) * SR))]
    return np.concatenate(parts)


def goblin_gasp(seed):
    """Caught, or missed: a sharp breath in, and one small "oh"."""
    rng = np.random.default_rng(seed)
    n = int(0.2 * SR)
    k = np.linspace(0, 1, n)
    air = filtered(rng.standard_normal(n), band(1900, 700)) * k ** 1.5 * np.clip((1 - k) / 0.12, 0, 1)
    t = t_axis(0.19)
    f = rng.uniform(560, 620) * (1 - 0.3 * (t / t[-1]) ** 1.5)
    ph = 2 * np.pi * np.cumsum(f) / SR
    oh = sum(np.sin(k * ph) / k ** 1.1 for k in range(1, 10))
    oh = filtered(oh, lambda fr: band(620, 200)(fr) + 0.6 * band(1050, 240)(fr) + 0.15 * band(2700, 400)(fr))
    return np.concatenate([norm(air) * 0.55, np.zeros(int(0.03 * SR)), norm(oh) * np.clip(np.sin(np.pi * t / t[-1]), 0, 1) ** 0.7])


def snow_splat(seed):
    """Wet snow against a head: a dull thump without any ring to it, and the crumbs that come down after."""
    rng = np.random.default_rng(seed)
    t = t_axis(0.42)
    thump = np.sin(2 * np.pi * np.cumsum(74 + 95 * np.exp(-t * 55)) / SR) * np.exp(-t * 26)
    squash = filtered(rng.standard_normal(len(t)), lambda f: 1 / (1 + (f / 900) ** 3)) * np.exp(-t * 34)
    crunch = np.zeros(len(t))
    for _ in range(34):
        s, n = int(min(0.36, abs(rng.normal(0.012, 0.09))) * SR), int(rng.uniform(0.003, 0.014) * SR)
        if s + n < len(t):
            crunch[s:s + n] += rng.standard_normal(n) * np.exp(-np.linspace(0, 6, n)) * rng.uniform(0.2, 1) * np.exp(-s / SR * 7)
    crunch = filtered(crunch, band(1700, 1000))
    return np.tanh(1.4 * thump) + 0.75 * norm(squash) + 0.3 * norm(crunch)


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


def king_voice(seed, seconds=2.4, base=41.0, lift=20.0, air_level=0.35):
    """A chest as big as a cellar under a glacier: a very low throat, grinding ice on top."""
    rng = np.random.default_rng(seed)
    t = t_axis(seconds)
    arc = np.sin(np.pi * np.clip(t / (seconds * 0.85), 0, 1))
    ph = 2 * np.pi * np.cumsum(base + lift * arc + 3 * rng.standard_normal(len(t)).cumsum() / 200) / SR
    throat = np.tanh(2.4 * sum(np.sin(k * ph) / k ** 0.9 for k in range(1, 34))) * (0.75 + 0.25 * np.sin(2 * np.pi * 17 * t + 2 * arc))
    throat = filtered(throat, lambda f: 0.9 * band(70, 40)(f) + band(260, 110)(f) + 0.6 * band(620, 190)(f) + 0.25 * band(1900, 500)(f))
    grind = filtered(rng.standard_normal(len(t)), band(3100, 900)) * (rng.random(len(t)) ** 6)
    grind = filtered(grind, lambda f: (f > 900) * 1.0)
    env = np.clip(t / 0.18, 0, 1) * np.clip((seconds - t) / (seconds * 0.45), 0, 1)
    return reverb((norm(throat) + air_level * norm(grind)) * env, 2.2, 0.42, seed, 1700)


def king_roar(seed):
    return king_voice(seed, 2.9, 52.0, 46.0, 0.45)


def king_breath(seed):
    rng = np.random.default_rng(seed)
    t = t_axis(2.6)
    air = filtered(rng.standard_normal(len(t)), lambda f: band(480, 170)(f) + 0.5 * band(1250, 300)(f)) * np.sin(np.pi * t / 2.6) ** 1.6
    return norm(air) * 0.6 + king_voice(seed, 2.0, 34.0, 6.0, 0.1)[:len(t)] * 0.5


def strain(seed):
    """Thick ice about to give: groans that slide down, then a run of ticks that hurries."""
    rng = np.random.default_rng(seed)
    t = t_axis(0.95)
    out = np.zeros(len(t))
    for _ in range(3):
        f = rng.uniform(170, 320) * (1 - 0.35 * t / 0.95)
        ph = 2 * np.pi * np.cumsum(f) / SR
        out += np.sin(ph + 1.8 * np.sin(ph * 1.41)) * np.sin(np.pi * t / 0.95) ** 0.7
    out = norm(out) * 0.7
    at, gap = 0.05, 0.13
    while at < 0.92:
        n = int(0.012 * SR)
        i = int(at * SR)
        out[i:i + n] += rng.standard_normal(len(out[i:i + n])) * np.exp(-np.linspace(0, 6, n))[:len(out[i:i + n])] * 0.8
        at, gap = at + gap, max(0.018, gap * 0.84)
    return reverb(filtered(out, lambda f: (f > 110) * 1.0), 0.9, 0.35, seed, 4200)


def blink(seed):
    """Wind sucked in, a snap, and nothing where he stood."""
    rng = np.random.default_rng(seed)
    t = t_axis(0.7)
    rush = filtered(rng.standard_normal(len(t)), band(1500, 800)) * np.where(t < 0.42, (t / 0.42) ** 3, np.exp(-(t - 0.42) * 22))
    snap = np.where(t >= 0.42, np.sin(2 * np.pi * (1900 - 1200 * np.clip((t - 0.42) / 0.1, 0, 1)) * t) * np.exp(-np.clip(t - 0.42, 0, 9) * 26), 0)
    return reverb(norm(rush) + 0.5 * snap, 1.1, 0.4, seed, 5200)


def nova(seed):
    """A heavy blow, then ice tearing outward across the floor."""
    rng = np.random.default_rng(seed)
    t = t_axis(1.9)
    thump = np.sin(2 * np.pi * np.cumsum(30 + 90 * np.exp(-t * 14)) / SR) * np.exp(-t * 4.5)
    tear = np.zeros(len(t))
    for _ in range(170):
        at = rng.uniform(0.04, 1.5)
        i, n = int(at * SR), int(rng.uniform(0.006, 0.05) * SR)
        if i + n < len(t):
            f = rng.uniform(1400, 5200)
            grain = np.sin(2 * np.pi * f * np.arange(n) / SR) * 0.5 + rng.standard_normal(n) * 0.6
            tear[i:i + n] += grain * np.exp(-np.linspace(0, 6, n)) * (1 - at / 1.7) * rng.uniform(0.3, 1)
    return reverb(np.tanh(1.6 * thump) + 0.55 * norm(tear), 1.4, 0.3, seed, 4500)


def glassfall(seed):
    """A block of clear ice the size of a door coming apart."""
    rng = np.random.default_rng(seed)
    out = np.zeros(int(2.0 * SR))
    burst = rng.standard_normal(int(0.18 * SR)) * np.exp(-np.linspace(0, 8, int(0.18 * SR)))
    out[:len(burst)] += filtered(burst, lambda f: (f > 500) * 1.0) * 1.2
    for _ in range(80):
        at = abs(rng.normal(0, 0.45))
        t = t_axis(rng.uniform(0.08, 0.5))
        f = rng.uniform(1500, 6800)
        ping = (np.sin(2 * np.pi * f * t) + 0.4 * np.sin(2 * np.pi * f * 1.73 * t)) * np.exp(-t * rng.uniform(14, 40))
        i = int(at * SR)
        ping = ping[:max(0, len(out) - i)]
        out[i:i + len(ping)] += ping * rng.uniform(0.05, 0.35) * np.exp(-at * 1.6)
    return reverb(out, 1.6, 0.35, seed, 6000)


def fanfare(seed):
    """Three trumpets and a horn: the Nutcrackers are at the gate."""
    rng = np.random.default_rng(seed)
    notes = [(0.0, 0.16, 0), (0.18, 0.16, 0), (0.36, 0.16, 0), (0.54, 0.5, 5), (1.08, 0.22, 4), (1.32, 0.22, 5), (1.56, 1.25, 7)]
    out = np.zeros(int(3.1 * SR))
    for voice, (shift, gain, late) in enumerate(((0, 1.0, 0.0), (-5, .7, .012), (-8, .6, .02), (-20, .7, .03))):
        for start, length, step in notes:
            t = t_axis(length + 0.12)
            f0 = 466.16 * 2 ** ((step + shift) / 12) * (1 + rng.uniform(-.0025, .0025))
            env = np.clip(t / 0.03, 0, 1) * np.where(t < length, 1 - 0.18 * t / length, np.clip((length + 0.12 - t) / 0.12, 0, 1) * 0.82)
            ph = 2 * np.pi * f0 * t + 0.05 * np.sin(2 * np.pi * 5.6 * t) * np.clip(t - 0.25, 0, 1)
            tone = sum(np.sin(k * ph) * k ** -(2.1 - 1.15 * env) for k in range(1, 18))
            i = int((start + late) * SR)
            out[i:i + len(t)] += tone * env * gain
    return reverb(np.tanh(norm(out) * 1.3), 2.0, 0.34, seed, 3200)


def chimes(seed):
    """Tubular bells falling through a pentatonic scale."""
    rng = np.random.default_rng(seed)
    out = np.zeros(int(4.2 * SR))
    for i, step in enumerate((12, 9, 7, 4, 2, 0)):
        t = t_axis(2.6)
        f0 = 392.0 * 2 ** (step / 12)
        tone = sum(g * np.sin(2 * np.pi * f0 * r * t + rng.uniform(0, 6)) * np.exp(-t * d) for r, g, d in ((1, 1, 1.5), (2.0, .55, 2.2), (2.99, .4, 3.2), (4.16, .22, 5.0), (5.43, .14, 7.0)))
        tone += 0.25 * rng.standard_normal(len(t)) * np.exp(-t * 260)
        at = int((0.02 + i * 0.16) * SR)
        out[at:at + len(t)] += tone[:len(out) - at] * (0.7 + 0.06 * i)
    return reverb(out, 2.0, 0.35, seed, 5200)


def ho_ho_ho(seed):
    """A round old laugh, a third lower each time."""
    rng, parts = np.random.default_rng(seed), []
    base = rng.uniform(112, 122)
    for i in range(3 + seed % 2):
        t = t_axis(0.34 if i < 2 else 0.42)
        f = base * (1 - 0.07 * i) * (1.1 - 0.2 * t / t[-1]) * (1 + 0.012 * np.sin(2 * np.pi * 6 * t))
        ph = 2 * np.pi * np.cumsum(f) / SR
        voice = sum(np.sin(k * ph) / k ** 0.85 for k in range(1, 30))
        voice = filtered(voice, lambda fr: band(430, 110)(fr) + 0.75 * band(800, 130)(fr) + 0.16 * band(2500, 350)(fr) + 0.35 * band(120, 60)(fr))
        breath = filtered(rng.standard_normal(len(t)), band(1100, 600)) * np.exp(-t * 26)
        env = np.clip(t / 0.045, 0, 1) * np.clip((t[-1] - t) / 0.16, 0, 1) ** 0.8
        parts += [norm(voice) * env + norm(breath) * 0.35, np.zeros(int(0.05 * SR))]
    return reverb(np.concatenate(parts), 0.7, 0.16, seed, 2600)


def hum(seed):
    """Santa humming two bars to himself."""
    rng = np.random.default_rng(seed)
    tune = ([0, 4, 7, 5, 4], [7, 5, 4, 2, 0], [0, 0, 5, 4, 2])[seed % 3]
    parts = []
    for i, step in enumerate(tune):
        t = t_axis(0.3 if i < 4 else 0.6)
        ph = 2 * np.pi * 130.8 * 2 ** (step / 12) * t + 0.12 * np.sin(2 * np.pi * 5.4 * t)
        voice = sum(np.sin(k * ph) / k ** 1.5 for k in range(1, 12))
        parts.append(norm(filtered(voice, lambda fr: band(230, 130)(fr) + 0.2 * band(900, 200)(fr))) * np.clip(t / 0.05, 0, 1) * np.clip((t[-1] - t) / 0.07, 0, 1))
    return reverb(np.concatenate(parts), 0.6, 0.15, seed, 2200)


def star_shot(seed):
    rng = np.random.default_rng(seed)
    out = np.zeros(int(1.1 * SR))
    for i in range(3):
        t = t_axis(0.7)
        f = 880 * 2 ** ((i * 4 + rng.uniform(-.1, .1)) / 12) * (1 + 0.5 * np.exp(-t * 16))
        tone = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * 7) + 0.3 * np.sin(4 * np.pi * np.cumsum(f) / SR) * np.exp(-t * 12)
        at = int(i * 0.05 * SR)
        out[at:at + len(t)] += tone
    t = t_axis(1.1)
    return reverb(norm(out) + 0.2 * norm(filtered(rng.standard_normal(len(t)), band(5000, 1500))) * np.exp(-t * 9), 0.9, 0.3, seed, 6500)


def chant(seed):
    """One voice alone in a church too large for it: a line of plainsong, no words left, over a hum a fifth below."""
    rng = np.random.default_rng(seed)
    line = ([0, 0, 2, 3, 2, 0], [3, 2, 0, -2, 0], [0, -2, -4, -2, 0, 0])[seed % 3]
    beats = [0.55, 0.4, 0.45, 0.8, 0.45, 1.3][-len(line):]
    steps = np.concatenate([np.full(int(b * SR), s, float) for b, s in zip(beats, line)])
    glide = filtered(np.pad(steps, (SR // 2, SR // 2), 'edge'), lambda f: 1 / (1 + (f / 7) ** 4))[SR // 2:-SR // 2]            # the voice slides into every note
    t = np.arange(len(glide)) / SR
    end = t[-1]
    def sing(root, gain):
        pitch = root * 2 ** (glide / 12) * (1 + 0.007 * np.sin(2 * np.pi * 4.7 * t + rng.uniform(0, 6)) + 0.002 * rng.standard_normal(len(t)).cumsum() / 120)
        ph = 2 * np.pi * np.cumsum(pitch) / SR
        voice = sum(np.sin(k * ph) / k ** 0.95 for k in range(1, 30))
        return gain * norm(filtered(voice, lambda f: 0.6 * band(130, 60)(f) + band(390, 90)(f) + 0.5 * band(720, 120)(f) + 0.12 * band(2500, 300)(f)))
    breath = filtered(rng.standard_normal(len(t)), band(700, 350)) * 0.02
    env = np.clip(t / 0.3, 0, 1) * np.clip((end - t) / 0.9, 0, 1)
    return reverb((sing(98.0, 1.0) + sing(65.4, 0.45) + breath) * env, 3.2, 0.62, seed, 1500)


def weep(seed):
    """Quiet crying, far down a stone passage: three or four short breaths that catch, then a long one going out."""
    rng, parts = np.random.default_rng(seed), []
    base = rng.uniform(330, 390)
    for i in range(3 + seed % 2):
        last = i == 2 + seed % 2
        t = t_axis(rng.uniform(0.16, 0.24) if not last else 1.1)
        fall = np.exp(-t * (3.2 if not last else 1.1))
        f = base * (0.82 + 0.3 * fall) * (1 + 0.02 * np.sin(2 * np.pi * 8.5 * t))
        ph = 2 * np.pi * np.cumsum(f) / SR
        voice = filtered(sum(np.sin(k * ph) / k ** 1.3 for k in range(1, 12)), lambda fr: band(520, 160)(fr) + 0.5 * band(1050, 200)(fr) + 0.15 * band(2700, 400)(fr))
        air = filtered(rng.standard_normal(len(t)), band(1900, 800))
        env = np.clip(t / 0.03, 0, 1) * np.clip((t[-1] - t) / (0.08 if not last else 0.7), 0, 1)
        parts += [(norm(voice) * 0.8 + norm(air) * 0.3) * env * (1 - 0.1 * i), np.zeros(int(rng.uniform(0.09, 0.2) * SR))]
    return reverb(np.concatenate(parts), 2.4, 0.6, seed, 2400)


def pea_whistle(seed):
    """A brass whistle with a pea in it: two short blasts and a long one, a little breathless."""
    rng, parts = np.random.default_rng(seed), []
    for length in ((0.13, 0.13, 0.5), (0.1, 0.55))[seed % 2]:
        t = t_axis(length)
        pea = 0.5 + 0.5 * np.sin(2 * np.pi * 34 * t + rng.uniform(0, 6))
        f = 2050 + 130 * pea - 260 * np.exp(-t * 40)
        ph = 2 * np.pi * np.cumsum(f) / SR
        tone = np.sin(ph) + 0.45 * np.sin(ph * 1.18) + 0.12 * np.sin(2 * ph)
        air = filtered(rng.standard_normal(len(t)), band(2600, 900))
        env = np.clip(t / 0.012, 0, 1) * np.clip((t[-1] - t) / 0.04, 0, 1) * (0.55 + 0.45 * pea)
        parts += [(norm(tone) * 0.8 + norm(air) * 0.18) * env, np.zeros(int(0.07 * SR))]
    return reverb(np.concatenate(parts), 0.9, 0.25, seed, 4200)


def bellow(seed):
    """A shaggy animal the size of a cart: the voice comes up from the chest, breaks in the middle and goes out in a snort."""
    rng = np.random.default_rng(seed)
    end = 2.0 + 0.2 * (seed % 3)
    t = t_axis(end)
    arc = np.sin(np.pi * np.clip(t / (end * 0.8), 0, 1)) ** 0.8
    pitch = 58 + 52 * arc + 4 * rng.standard_normal(len(t)).cumsum() / 200
    ph = 2 * np.pi * np.cumsum(pitch) / SR
    rough = 1 + 0.35 * np.sin(0.5 * ph) * np.clip((t - 0.35 * end) / 0.3, 0, 1)                    # the octave below creeps in
    voice = np.tanh(2.2 * sum(np.sin(k * ph) / k ** 0.85 for k in range(1, 30))) * rough
    voice = filtered(voice, lambda f: 0.7 * band(110, 50)(f) + band(300, 100)(f) + 0.7 * band(640, 150)(f) + 0.3 * band(1350, 300)(f))
    air = filtered(rng.standard_normal(len(t)), lambda f: band(700, 300)(f) + 0.4 * band(1900, 600)(f))
    snort = np.where(t > end - 0.42, np.exp(-np.clip(t - end + 0.42, 0, 9) * 9), 0.0)
    env = np.clip(t / 0.16, 0, 1) * np.clip((end - 0.3 - t) / 0.55, 0, 1)
    return reverb(norm(voice) * env + 0.16 * norm(air) * env + 0.3 * norm(air) * snort, 1.7, 0.36, seed, 1900)


def far_horn(seed):
    """The horn that calls them together, beyond the next ridge: two long low tones, and what the snow leaves of them."""
    rng = np.random.default_rng(seed)
    end = 5.2
    t = t_axis(end)
    out = np.zeros(len(t))
    for start, length, f0 in ((0.0, 1.9, 73.4), (2.0, 2.8, 98.0 if seed % 2 else 87.3)):
        s = np.clip(t - start, 0, length)
        on = (t >= start) & (t < start + length)
        swell = np.clip(s / 0.5, 0, 1) ** 1.4 * np.clip((length - s) / 0.9, 0, 1) * on
        pitch = f0 * (1 - 0.045 * np.exp(-s * 6)) * (1 + 0.005 * np.sin(2 * np.pi * 4.6 * s) * np.clip(s - 0.7, 0, 1))
        ph = 2 * np.pi * np.cumsum(pitch) / SR
        out += np.tanh(1.3 * sum(np.sin(k * ph + 0.3 * k) * k ** -(1.9 - 0.8 * swell) for k in range(1, 16))) * swell
    wind = filtered(rng.standard_normal(len(t)), band(500, 260)) * np.sin(np.pi * t / end)
    far = filtered(norm(out) + 0.05 * norm(wind), lambda f: 1 / (1 + (f / 850) ** 2))
    return reverb(far, 3.0, 0.55, seed, 1100)


def war_drums(seed):
    """Large skins beaten slowly by people who have a long way to go. One hears the blow late and the ground first."""
    rng = np.random.default_rng(seed)
    end = 6.0
    out = np.zeros(int((end + 1.2) * SR))
    beats = ([0, 1.5, 2.0, 3.0, 4.5, 5.0], [0, 1.0, 1.5, 3.0, 4.0, 4.25, 4.5])[seed % 2]
    for b in beats:
        strong = b in (0, 3.0)
        for man in range(3):                                                                                     # never quite together
            t = t_axis(1.1)
            f0 = (52, 61, 70)[man] * rng.uniform(0.985, 1.015)
            skin = np.sin(2 * np.pi * np.cumsum(f0 * (1 + 0.7 * np.exp(-t * 30))) / SR) * np.exp(-t * (4.2 + man)) + 0.35 * np.sin(2 * np.pi * f0 * 1.59 * t) * np.exp(-t * 9)
            hit = filtered(rng.standard_normal(len(t)), band(420, 220)) * np.exp(-t * 60)
            i = int((b + 0.02 + abs(rng.normal(0, 0.014))) * SR)
            out[i:i + len(t)] += (np.tanh(1.6 * skin) + 0.12 * norm(hit)) * (1.0 if strong else 0.62) * (1 - 0.2 * man)
    return reverb(filtered(out, lambda f: 1 / (1 + (f / 700) ** 2)), 1.8, 0.32, seed, 900)


SYNTH = {'rimehorn/bellow': (bellow, 3, 0.95), 'raid/horn': (far_horn, 2, 0.9), 'raid/drums': (war_drums, 2, 0.9),
         'fallen_arch_deacon/chant': (chant, 3, 0.8), 'weeping_frost_statue/weep': (weep, 4, 0.6), 'reindeer/bells': (bells, 3, 0.7), 'frost_pillager/horn': (war_horn, 1, 0.95), 'frost_wraith/shriek': (shriek, 2, 0.8),
         'frost_wraith/whisper': (whisper, 3, 0.6), 'snowball_goblin/cackle': (cackle, 4, 0.7),
         'snowball_goblin/laugh': (goblin_laugh, 3, 0.75), 'snowball_goblin/giggle': (goblin_giggle, 4, 0.6), 'snowball_goblin/gasp': (goblin_gasp, 2, 0.6), 'packed_snowball/splat': (snow_splat, 3, 0.85), 'frost_brute/slam': (slam, 2, 0.95),
         'goblin_foreman/whistle': (pea_whistle, 2, 0.6), 'nutcracker_golem/clockwork': (clockwork, 2, 0.6), 'labyrinth_warden/roar': (roar, 2, 0.95), 'sled/glide': (glide, 2, 0.5),
         'frost_king/roar': (king_roar, 2, 0.95), 'frost_king/voice': (king_voice, 3, 0.85), 'frost_king/breath': (king_breath, 2, 0.6),
         'frost_king/strain': (strain, 3, 0.85), 'frost_king/blink': (blink, 2, 0.8), 'frost_king/nova': (nova, 2, 0.95),
         'permafrost_pylon/shatter': (glassfall, 2, 0.9), 'citadel/fanfare': (fanfare, 1, 0.8), 'citadel/chimes': (chimes, 1, 0.7),
         'santa_claus/laugh': (ho_ho_ho, 3, 0.8), 'santa_claus/hum': (hum, 3, 0.5), 'solstice_star/shoot': (star_shot, 2, 0.6)}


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
    'snowball_goblin.laugh': ours('snowball_goblin/laugh'), 'snowball_goblin.giggle': ours('snowball_goblin/giggle'), 'snowball_goblin.gasp': ours('snowball_goblin/gasp'),
    'snowball_goblin.scoop': vanilla('block.snow.break', 0.85, 0.8), 'packed_snowball.splat': ours('packed_snowball/splat'),
    'frost_pillager.ambient': vanilla('entity.pillager.ambient', 0.72), 'frost_pillager.hurt': vanilla('entity.vindicator.hurt', 0.8), 'frost_pillager.death': vanilla('entity.vindicator.death', 0.76),
    'frost_pillager.horn': ours('frost_pillager/horn'), 'frost_pillager.shoot': vanilla('item.crossbow.shoot', 0.8),
    'frost_brute.ambient': vanilla('entity.ravager.ambient', 0.75), 'frost_brute.hurt': vanilla('entity.ravager.hurt', 0.75), 'frost_brute.death': vanilla('entity.ravager.death', 0.7),
    'frost_brute.slam': ours('frost_brute/slam'), 'frost_brute.swing': vanilla('item.trident.throw', 0.55),
    'goblin_foreman.ambient': [dict(s, pitch=0.78) for s in ours('snowball_goblin/cackle')], 'goblin_foreman.hurt': vanilla('entity.vex.hurt', 0.75), 'goblin_foreman.death': vanilla('entity.vex.death', 0.65),
    'goblin_foreman.whistle': ours('goblin_foreman/whistle'),
    'glacial_foreman.ambient': vanilla('entity.ravager.ambient', 0.6), 'glacial_foreman.hurt': vanilla('entity.ravager.hurt', 0.62), 'glacial_foreman.death': vanilla('entity.ravager.death', 0.55) + vanilla('block.glass.break', 0.5),
    'glacial_foreman.armour': vanilla('block.packed_ice.hit', 0.55), 'glacial_foreman.bare': ours('permafrost_pylon/shatter'), 'glacial_foreman.freeze': vanilla('block.powder_snow.place', 0.5) + vanilla('block.packed_ice.place', 0.6),
    'rimehorn.ambient': vanilla('entity.ravager.ambient', 0.66, 0.9), 'rimehorn.hurt': vanilla('entity.ravager.hurt', 0.68), 'rimehorn.death': vanilla('entity.ravager.death', 0.62) + ours('rimehorn/bellow', 0.9, 0.72),
    'rimehorn.bellow': ours('rimehorn/bellow'),
    'lobber.ambient': vanilla('entity.drowned.ambient', 0.6, 0.9), 'lobber.hurt': vanilla('entity.drowned.hurt', 0.65), 'lobber.death': vanilla('entity.drowned.death', 0.6) + vanilla('block.packed_ice.break', 0.6),
    'frost_corsair.ambient': vanilla('entity.drowned.ambient', 0.85, 0.7) + vanilla('entity.vindicator.ambient', 0.72, 0.7), 'frost_corsair.hurt': vanilla('entity.vindicator.hurt', 0.72) + vanilla('entity.drowned.hurt', 0.85),
    'frost_corsair.death': vanilla('entity.drowned.death', 0.75) + vanilla('entity.vindicator.death', 0.68),
    'frost_pirate_captain.ambient': vanilla('entity.vindicator.celebrate', 0.55, 0.9) + vanilla('entity.vindicator.ambient', 0.55, 0.9), 'frost_pirate_captain.hurt': vanilla('entity.vindicator.hurt', 0.58),
    'frost_pirate_captain.death': vanilla('entity.vindicator.death', 0.5),
    'undead_iceman.ambient': vanilla('entity.husk.ambient', 0.62, 0.7), 'undead_iceman.hurt': vanilla('entity.husk.hurt', 0.7), 'undead_iceman.death': vanilla('entity.husk.death', 0.66),
    'undead_ice_archer.ambient': vanilla('entity.bogged.ambient', 0.75), 'undead_ice_archer.hurt': vanilla('entity.bogged.hurt', 0.8), 'undead_ice_archer.death': vanilla('entity.bogged.death', 0.75),
    'labyrinth_warden.ambient': vanilla('entity.piglin_brute.ambient', 0.5), 'labyrinth_warden.hurt': vanilla('entity.iron_golem.damage', 0.7, 0.8), 'labyrinth_warden.death': ours('labyrinth_warden/roar', 1.0, 0.75),
    'labyrinth_warden.roar': ours('labyrinth_warden/roar'),
    'gilded_warden.ambient': vanilla('block.chain.step', 0.5, 0.6), 'gilded_warden.hurt': vanilla('entity.iron_golem.damage', 0.9, 0.8), 'gilded_warden.death': vanilla('block.bell.use', 0.5, 1.0),
    'raccoon.ambient': vanilla('entity.fox.ambient', 0.78, 0.7) + vanilla('entity.fox.sniff', 0.9, 0.9), 'raccoon.hurt': vanilla('entity.fox.hurt', 0.82), 'raccoon.death': vanilla('entity.fox.death', 0.8),
    'raccoon.sad': vanilla('entity.panda.worried_ambient', 1.45, 0.8),
    'rime_weaver.ambient': vanilla('entity.spider.ambient', 1.25, 0.8) + vanilla('block.packed_ice.hit', 1.6, 0.5), 'rime_weaver.hurt': vanilla('entity.spider.hurt', 1.2), 'rime_weaver.death': vanilla('entity.spider.death', 1.15) + vanilla('block.glass.break', 0.9, 0.7),
    'gift_mimic.ambient': vanilla('entity.vex.ambient', 0.45, 0.6) + vanilla('block.packed_ice.hit', 0.5, 0.7), 'gift_mimic.hurt': vanilla('block.packed_ice.break', 0.8, 0.9), 'gift_mimic.death': vanilla('block.packed_ice.break', 0.55, 1.0) + vanilla('block.wool.break', 0.6, 1.0),
    'tallow_mimic.ambient': vanilla('block.honey_block.slide', 0.6, 0.7), 'tallow_mimic.hurt': vanilla('block.honey_block.break', 0.7), 'tallow_mimic.death': vanilla('block.honey_block.break', 0.5),
    'frost_king.ambient': ours('frost_king/breath'), 'frost_king.hurt': vanilla('block.packed_ice.break', 0.6, 1.0) + ours('frost_king/voice', 0.6, 1.25),
    'frost_king.death': ours('frost_king/roar', 1.0, 0.75), 'frost_king.warn': ours('frost_king/strain'), 'frost_king.roar': ours('frost_king/roar'),
    'frost_king.blink': ours('frost_king/blink'), 'frost_king.nova': ours('frost_king/nova'), 'permafrost_pylon.shatter': ours('permafrost_pylon/shatter'),
    'santa_claus.ambient': ours('santa_claus/hum', 0.7), 'santa_claus.hurt': vanilla('entity.villager.hurt', 0.7), 'santa_claus.death': vanilla('entity.villager.death', 0.7),
    'santa_claus.laugh': ours('santa_claus/laugh'),
    'workshop_elf.ambient': vanilla('entity.villager.ambient', 1.55, 0.7), 'workshop_elf.hurt': vanilla('entity.villager.hurt', 1.6), 'workshop_elf.death': vanilla('entity.villager.death', 1.6),
    'fallen_arch_deacon.ambient': ours('fallen_arch_deacon/chant'), 'fallen_arch_deacon.hurt': vanilla('entity.vindicator.hurt', 0.55) + vanilla('block.packed_ice.break', 0.7, 1.0),
    'fallen_arch_deacon.death': ours('frost_king/roar', 0.9, 1.15),
    'weeping_frost_statue.ambient': ours('weeping_frost_statue/weep', 0.7), 'weeping_frost_statue.hurt': vanilla('block.packed_ice.hit', 0.8, 1.0), 'weeping_frost_statue.death': vanilla('block.glass.break', 0.6, 1.0),
    'solstice_star.burst': vanilla('entity.firework_rocket.twinkle', 1.3, 0.8) + ours('solstice_star/shoot', 0.5, 0.7),
    'ice_chunk.shatter': vanilla('block.glass.break', 0.55, 1.0), 'sled.glide': ours('sled/glide'),
}


def main():
    for name, (make, count, peak) in SYNTH.items():
        for i in range(count):
            write(f'{name}{i + 1}', make(900 + 37 * i + len(name)), peak)
    fragment = {'entity.' + k: {'subtitle': 'subtitles.frostbound.entity.' + k, 'sounds': v} for k, v in EVENTS.items()}
    for k, v in {'event.raid.horn': ours('raid/horn'), 'event.raid.drums': ours('raid/drums'), 'event.citadel.fanfare': ours('citadel/fanfare'), 'event.citadel.chimes': ours('citadel/chimes'), 'item.solstice_scepter.shoot': ours('solstice_star/shoot')}.items():
        fragment[k] = {'subtitle': 'subtitles.frostbound.' + k, 'sounds': v}
    path = os.path.join(ROOT, 'tools/assets/sounds/mobs.json')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf8', newline='\n') as f:
        json.dump(fragment, f, indent=2)
        f.write('\n')
    print(len(fragment), 'mob sound events')


if __name__ == '__main__':
    main()
