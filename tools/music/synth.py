"""The orchestra behind the music of the lands: every instrument is synthesised here, from numpy alone.

A piece is written on a Mix: note by note, in beats, for instruments that are functions of (frequency, seconds, velocity, rng) and return mono or stereo arrays. Each
note goes to a bus of its own reverb. At the end the tail of the last bar is laid over the first one, so that a piece loops without a seam.
"""
from __future__ import annotations

import math

import numpy as np

SR = 44100
TAU = 2 * np.pi
_NAMES = {"C": 0, "D": 2, "E": 4, "F": 5, "G": 7, "A": 9, "B": 11}


def midi(name) -> float:
    """'F#4', 'Bb3' or a number."""
    if not isinstance(name, str):
        return name
    k = _NAMES[name[0]]
    rest = name[1:]
    while rest and rest[0] in "#b":
        k += 1 if rest[0] == "#" else -1
        rest = rest[1:]
    return 12 * (int(rest) + 1) + k


def hz(name) -> float:
    return 440.0 * 2 ** ((midi(name) - 69) / 12)


def notes(text: str) -> list[float]:
    return [midi(x) for x in text.split()]


def axis(seconds: float) -> np.ndarray:
    return np.arange(int(seconds * SR)) / SR


def fade(t: np.ndarray, attack: float, release: float, curve: float = 1.6) -> np.ndarray:
    """In over `attack`, out over the last `release` seconds, both rounded."""
    long = len(t) / SR
    up = np.clip(t / max(attack, 1e-4), 0, 1)
    down = np.clip((long - t) / max(release, 1e-4), 0, 1)
    return np.sin(up * np.pi / 2) ** curve * np.sin(down * np.pi / 2) ** curve


def shaped_noise(count: int, gain, rng) -> np.ndarray:
    """Noise whose spectrum follows gain(frequency)."""
    size = 1 << math.ceil(math.log2(max(count, 256)))
    spec = np.fft.rfft(rng.standard_normal(size))
    out = np.fft.irfft(spec * gain(np.fft.rfftfreq(size, 1 / SR)), size)[:count]
    return out / (np.sqrt(np.mean(out ** 2)) + 1e-12)


def bump(f, centre, width):
    return np.exp(-(np.log2(np.maximum(f, 1) / centre) / width) ** 2)


def slow(t: np.ndarray, rng, rate: float) -> np.ndarray:
    """A lazy random line between -1 and 1, for everything that is never quite the same: bow, breath, tape."""
    knots = max(4, int(len(t) / SR * rate) + 4)
    return np.interp(np.arange(len(t)) / SR * rate, np.arange(knots), rng.uniform(-1, 1, knots))


# --------------------------------------------------------------------------- tables
_SIZE = 4096
_GRID = np.arange(_SIZE) / _SIZE


def table(f: float, amp, top: float = 15000.0, rng=None) -> np.ndarray:
    """One period with harmonics amp(k, k * f), cut off below `top`."""
    k = np.arange(1, max(2, min(120, int(top / f) + 1)))
    a = np.asarray(amp(k, k * f), dtype=float)
    phase = np.zeros(len(k)) if rng is None else rng.uniform(0, TAU, len(k))
    spec = np.zeros(_SIZE // 2 + 1, dtype=complex)
    spec[k] = a * np.exp(1j * (phase - np.pi / 2)) * _SIZE / 2
    return np.fft.irfft(spec, _SIZE)


def read(tab: np.ndarray, cycles: np.ndarray) -> np.ndarray:
    x = (cycles % 1.0) * _SIZE
    i = x.astype(np.int64)
    a = tab[i % _SIZE]
    return a + (tab[(i + 1) % _SIZE] - a) * (x - i)


def vibrato(t, rng, cents: float, rate: float, onset: float) -> np.ndarray:
    """Cycles per cycle: a multiplier for the frequency."""
    wave = np.sin(TAU * rate * t * (1 + 0.04 * slow(t, rng, 0.7)) + rng.uniform(0, TAU))
    return 2 ** ((cents * np.clip((t - onset * 0.4) / max(onset, 0.01), 0, 1) * wave + 3 * slow(t, rng, 1.3)) / 1200)


def spread(voices: list[np.ndarray], width: float = 0.8) -> np.ndarray:
    n = len(voices)
    out = np.zeros((2, len(voices[0])))
    for i, v in enumerate(voices):
        p = 0.5 if n == 1 else 0.5 + width * (i / (n - 1) - 0.5)
        out[0] += v * math.cos(p * math.pi / 2)
        out[1] += v * math.sin(p * math.pi / 2)
    return out / math.sqrt(n)


# --------------------------------------------------------------------------- bowed and blown
def _body(f, humps):
    return 0.25 + sum(g * bump(f, c, w) for c, w, g in humps)


VIOLIN = ((290, 0.35, 0.9), (460, 0.3, 0.8), (1100, 0.5, 0.7), (2700, 0.6, 0.8))
CELLO = ((110, 0.4, 0.8), (230, 0.4, 1.0), (520, 0.5, 0.7), (1500, 0.6, 0.45))


def strings(f, dur, vel, rng, players=6, bright=0.5, attack=0.55, release=0.9, body=None, sordino=False):
    """A section: every player a few cents off, with a vibrato of their own."""
    t = axis(dur + release)
    body = body or (CELLO if f < 200 else VIOLIN)
    edge = 900 + 5200 * bright * (0.4 + 0.6 * vel)
    amp = lambda k, x: k ** -1.05 * _body(x, body) / (1 + (x / (edge * (0.55 if sordino else 1))) ** 2.4)  # noqa: E731
    env = fade(t, attack, release) * (1 + 0.06 * slow(t, rng, 1.2))
    out = []
    for _ in range(players):
        tab = table(f, amp, 13000, rng)
        w = f * 2 ** (rng.normal(0, 4.5) / 1200) * vibrato(t, rng, rng.uniform(6, 13), rng.uniform(4.9, 6.1), 0.5)
        out.append(read(tab, np.cumsum(w) / SR + rng.random()) * np.roll(env, int(rng.uniform(0, 0.05) * SR)))
    hiss = shaped_noise(len(t), lambda x: bump(x, 3200, 0.9), rng) * 0.012 * env
    return spread(out) * vel + hiss * vel


def solo(f, dur, vel, rng, body=CELLO, bright=0.6, attack=0.16, release=0.45, slide=None, cents=14, breath=0.02):
    """One player and one bow. `slide`: the frequency it comes from."""
    t = axis(dur + release)
    edge = 1100 + 5200 * bright
    dark = table(f, lambda k, x: k ** -1.25 * _body(x, body) / (1 + (x / (edge * 0.45)) ** 2.5), 12000)
    light = table(f, lambda k, x: k ** -0.95 * _body(x, body) / (1 + (x / edge) ** 2.2), 14000)
    w = f * vibrato(t, rng, cents, rng.uniform(5.1, 5.8), 0.45)
    if slide:
        w *= 2 ** (math.log2(slide / f) * np.exp(-t / 0.055))
    c = np.cumsum(w) / SR
    swell = np.sin(np.clip(t / max(dur, 0.2), 0, 1) * np.pi) ** 0.6
    mix = np.clip(0.25 + 0.6 * swell * vel + 0.08 * slow(t, rng, 2), 0, 1)
    env = fade(t, attack, release) * (0.72 + 0.28 * swell)
    noise = shaped_noise(len(t), lambda x: bump(x, 2600, 1.0) + 0.4 * bump(x, 700, 0.8), rng) * breath
    return (read(dark, c) * (1 - mix) + read(light, c) * mix + noise) * env * vel


VOWELS = {
    "a": ((700, 0.16, 1.0), (1150, 0.16, 0.55), (2700, 0.16, 0.22), (3500, 0.2, 0.12)),
    "o": ((430, 0.18, 1.0), (820, 0.18, 0.50), (2600, 0.16, 0.12), (3300, 0.2, 0.06)),
    "u": ((330, 0.22, 1.0), (720, 0.2, 0.22), (2400, 0.18, 0.05)),
    "m": ((250, 0.3, 1.0), (1000, 0.25, 0.08), (2200, 0.2, 0.03)),
}


def choir(f, dur, vel, rng, vowel="a", voices=7, attack=0.7, release=1.2, air=0.05):
    """Wordless voices in a big room. The vowel is a set of formants that stays put while the note moves."""
    t = axis(dur + release)
    form = VOWELS[vowel]
    amp = lambda k, x: k ** -0.75 * (0.015 + sum(g * bump(x, c * (1.12 if f > 330 else 1), w) for c, w, g in form))  # noqa: E731
    env = fade(t, attack, release)
    out = []
    for _ in range(voices):
        w = f * 2 ** (rng.normal(0, 6) / 1200) * vibrato(t, rng, rng.uniform(12, 24), rng.uniform(4.7, 5.9), 0.9)
        late = int(rng.uniform(0, 0.12) * SR)
        out.append(read(table(f, amp, 9000, rng), np.cumsum(w) / SR + rng.random()) * np.concatenate([np.zeros(late), env])[:len(t)] * (1 + 0.12 * slow(t, rng, 2.2)))
    breath = shaped_noise(len(t), lambda x: sum(g * bump(x, c, w * 1.6) for c, w, g in form) + 0.15 * bump(x, 5200, 0.6), rng) * air * env
    return (spread(out, 0.95) + breath) * vel


def horn(f, dur, vel, rng, attack=0.14, release=0.5, bright=0.5, players=2):
    """Dark at the start, and brassy only when pushed."""
    t = axis(dur + release)
    dull = table(f, lambda k, x: k ** -1.7 * (0.5 + bump(x, 420, 0.8)) / (1 + (x / 700) ** 2), 6000)
    brass = table(f, lambda k, x: k ** -0.9 * (0.4 + bump(x, 480, 0.9)) / (1 + (x / (900 + 2600 * bright)) ** 2.4), 9000)
    env = fade(t, attack, release, 1.3)
    push = np.clip(env ** 2 * vel * (0.75 + 0.25 * np.sin(np.clip(t / max(dur, .2), 0, 1) * np.pi)), 0, 1)
    out = []
    for _ in range(players):
        c = np.cumsum(f * 2 ** (rng.normal(0, 3) / 1200) * vibrato(t, rng, 4, 4.6, 0.8)) / SR + rng.random()
        out.append((read(dull, c) * (1 - push * 0.8) + read(brass, c) * push * 0.8) * env)
    return spread(out, 0.4) * vel


def reed(f, dur, vel, rng, kind="clarinet", attack=0.05, release=0.18, cents=6):
    t = axis(dur + release)
    shapes = {
        "clarinet": lambda k, x: np.where(k % 2 == 1, 1.0, 0.10 + 0.25 * np.clip((x - 1500) / 1500, 0, 1)) * k ** -1.15 / (1 + (x / 2600) ** 2.2),
        "oboe": lambda k, x: k ** -0.5 * (0.12 + bump(x, 1050, 0.32) + 0.6 * bump(x, 2900, 0.3)) / (1 + (x / 5200) ** 3),
        "bassoon": lambda k, x: k ** -0.7 * (0.15 + bump(x, 460, 0.35) + 0.35 * bump(x, 1200, 0.35)) / (1 + (x / 2400) ** 2.5),
        "accordion": lambda k, x: k ** -0.75 * (0.5 + bump(x, 900, 0.8)) / (1 + (x / 3600) ** 2.4),
    }
    tab = table(f, shapes[kind], 11000)
    env = fade(t, attack, release, 1.2) * (1 + 0.05 * slow(t, rng, 3))
    if kind == "accordion":
        bellows = 0.85 + 0.15 * np.sin(np.clip(t / max(dur, .3), 0, 1) * np.pi)
        return spread([read(tab, np.cumsum(np.full(len(t), f * 2 ** (c / 1200))) / SR + rng.random()) * env * bellows for c in (-7, 0, 8)], 0.5) * vel
    c = np.cumsum(f * vibrato(t, rng, cents, 5.0, 0.4)) / SR
    air = shaped_noise(len(t), lambda x: bump(x, 2.5 * f, 0.8) + 0.2 * bump(x, 6000, 0.7), rng) * 0.02
    return (read(tab, c) + air) * env * vel


def flute(f, dur, vel, rng, attack=0.07, release=0.22, breath=0.10, cents=11):
    t = axis(dur + release)
    env = fade(t, attack, release, 1.1)
    c = np.cumsum(f * vibrato(t, rng, cents, 4.9, 0.5) * (1 - 0.012 * np.exp(-t / 0.04))) / SR
    tone = np.sin(TAU * c) + (0.22 + 0.12 * vel) * np.sin(2 * TAU * c + 0.4) + 0.09 * np.sin(3 * TAU * c + 1) + 0.025 * np.sin(4 * TAU * c)
    air = shaped_noise(len(t), lambda x: bump(x, 2 * f, 0.5) + 0.7 * bump(x, 5200, 0.8), rng) * breath * (1 + 1.6 * np.exp(-t / 0.05))
    return (tone * (1 + 0.10 * np.sin(TAU * 4.9 * t)) + air) * env * vel * 0.7


def glass(f, dur, vel, rng, attack=0.7, release=1.8):
    """A wet finger on the rim: a sine that takes its time, with the faintest rub."""
    t = axis(dur + release)
    env = fade(t, attack, release, 1.4) * (0.86 + 0.14 * np.sin(TAU * rng.uniform(0.5, 0.9) * t + rng.uniform(0, 6)))
    pair = [np.sin(TAU * np.cumsum(f * 2 ** (d / 1200) * np.ones(len(t))) / SR + rng.uniform(0, 6)) for d in (-1.6, 1.6)]
    rub = shaped_noise(len(t), lambda x: bump(x, 3 * f, 0.25), rng) * 0.012
    over = 0.10 * np.sin(TAU * 2.0 * f * t + 1) + 0.05 * np.sin(TAU * 3.01 * f * t)
    return np.stack([(pair[0] + over + rub) * env, (pair[1] + over + rub) * env]) * vel * 0.6


def organ(f, dur, vel, rng, ranks=(1, 2), kind="flute", attack=0.10, release=0.35, wind=0.10, lean=0.0):
    """Pipes: the wind is there before the tone, each rank speaks a little later than the one below it, and no pipe is perfectly steady.
    `ranks` are multiples of the written pitch (0.25 is a thirty-two foot stop), `lean` bends long notes a few cents down and back."""
    t = axis(dur + release)
    tone = {"flute": lambda k, x: np.where(k == 1, 1.0, np.where(k % 2 == 1, 0.42, 0.10)) * k ** -0.9 / (1 + (x / 2600) ** 2),
            "principal": lambda k, x: k ** -1.0 / (1 + (x / 4200) ** 2.2),
            "reed": lambda k, x: k ** -0.55 * (0.5 + bump(x, 700, 1.0)) / (1 + (x / 3000) ** 2.4),
            "string": lambda k, x: k ** -0.55 / (1 + (x / 5200) ** 2.6)}[kind]
    sag = 2 ** (lean * np.sin(np.clip(t / max(dur, 1), 0, 1) * np.pi) * -1 / 1200)
    out = []
    for i, r in enumerate(ranks):
        fr = f * r * 2 ** (rng.normal(0, 1.6) / 1200)
        late = 0.02 + 0.05 * i + 0.16 / max(1.0, fr / 60)
        env = np.clip((t - late * 0.5) / (attack + late), 0, 1) ** 1.3 * np.clip((dur + release - t) / release, 0, 1) ** 1.5
        w = fr * sag * (1 + 0.0007 * slow(t, rng, 1.1) + 0.0005 * np.sin(TAU * 5.4 * t + rng.uniform(0, 6)))
        body = read(table(fr, tone, 9000, rng), np.cumsum(w) / SR + rng.random()) * (1 + 0.03 * slow(t, rng, 2.5))
        chiff = np.sin(TAU * fr * 2.98 * t) * np.exp(-t * 26) * 0.18
        air = shaped_noise(len(t), lambda x: bump(x, 2.2 * fr, 0.7) + 0.5 * bump(x, 3400, 0.9), rng) * wind * (np.clip(t / 0.03, 0, 1) * (0.5 * np.exp(-t * 7) + 0.5 * env))
        out.append((body * env + chiff * np.clip(t / 0.004, 0, 1) + air) * (0.8 if r > 1 else 1.0))
    return spread(out, 0.6) * vel * math.sqrt(len(ranks)) / len(ranks) ** 0.5


def pad(f, dur, vel, rng, attack=2.5, release=3.5, bright=0.35, sweep=0.5):
    """Analogue swell: seven slow saws whose lid opens and closes again."""
    t = axis(dur + release)
    lo = table(f, lambda k, x: k ** -1.1 / (1 + (x / 420) ** 3), 6000)
    hi = table(f, lambda k, x: k ** -1.0 / (1 + (x / (900 + 4200 * bright)) ** 3), 12000)
    lid = np.clip(0.15 + sweep * np.sin(np.clip(t / (dur + release), 0, 1) * np.pi) ** 1.5 + 0.10 * slow(t, rng, 0.3), 0, 1)
    env = fade(t, attack, release, 1.4)
    out = []
    for k in range(7):
        c = np.cumsum(f * 2 ** ((k - 3) * 3.1 / 1200) * (1 + 0.0009 * slow(t, rng, 0.4))) / SR + rng.random()
        out.append((read(lo, c) * (1 - lid) + read(hi, c) * lid) * env)
    return spread(out, 1.0) * vel


def sub(f, dur, vel, rng, attack=1.8, release=2.5):
    t = axis(dur + release)
    w = f * (1 + 0.002 * slow(t, rng, 0.4))
    c = TAU * np.cumsum(w) / SR
    return (np.sin(c) + 0.16 * np.sin(2 * c) + 0.05 * np.sin(3 * c)) * fade(t, attack, release) * vel


# --------------------------------------------------------------------------- plucked and struck
def pluck(f, dur, vel, rng, kind="harp"):
    """String partials that die the faster the higher they are. kind: harp, guitar, lute, harpsichord, dulcimer, pizz, bass."""
    where, ring, bright, damp, pair = {"harp": (0.38, 3.4, 0.8, 0.9, 0), "guitar": (0.19, 2.6, 0.9, 1.3, 0), "lute": (0.14, 1.9, 1.1, 1.5, 3), "harpsichord": (0.11, 2.2, 1.5, 0.8, 2),
                                       "dulcimer": (0.16, 3.2, 1.3, 0.9, 5), "pizz": (0.24, 0.42, 0.8, 1.6, 0), "bass": (0.22, 1.1, 0.6, 1.6, 0)}[kind]
    ring *= (220 / max(f, 60)) ** 0.35
    long = min(max(dur + 0.4, 0.3), ring * 2.2) if kind != "pizz" else 0.9
    t = axis(long)
    out = np.zeros((2, len(t)))
    top = int(min(28 if kind == "harpsichord" else 20, 14000 / f))
    for d in ((-pair, pair) if pair else (0,)):
        for k in range(1, max(2, top)):
            fk = k * f * math.sqrt(1 + 0.00009 * k * k) * 2 ** (d / 1200)
            a = abs(math.sin(math.pi * k * where)) / k ** (1.55 - 0.42 * bright * (0.5 + 0.5 * vel))
            x = np.sin(TAU * fk * t + rng.uniform(0, 0.6)) * np.exp(-t * (1 / ring) * (1.6 + damp * 0.42 * k)) * a
            out[0] += x * (0.75 if d > 0 else 1)
            out[1] += x * (0.75 if d < 0 else 1)
    snap = shaped_noise(len(t), lambda x: bump(x, 2200 if kind != "harpsichord" else 4800, 1.0), rng) * np.exp(-t * 180) * (0.10 if kind in ("harpsichord", "dulcimer", "lute") else 0.05)
    end = np.clip((long - t) / 0.08, 0, 1) * np.clip(t / 0.0012, 0, 1)
    if dur + 0.4 < ring * 2.2 and kind not in ("harp", "dulcimer"):
        end *= np.exp(-np.clip(t - dur, 0, None) * 14)
    return (out + snap) * end * vel * 0.8


def struck(f, dur, vel, rng, modes, decay, click=0.02, tremolo=0.0):
    long = min(dur + decay * 1.6, decay * 2.6)
    t = axis(long)
    x = sum(g * np.sin(TAU * f * r * t + rng.uniform(0, 1.0)) * np.exp(-t / (decay * d)) for r, g, d in modes if f * r < 17000)
    if tremolo:
        x = x * (1 + tremolo * np.sin(TAU * 4.6 * t))
    x = x + shaped_noise(len(t), lambda y: bump(y, 5200, 1.0), rng) * np.exp(-t * 320) * click
    return x * np.clip(t / 0.0009, 0, 1) * np.clip((long - t) / 0.1, 0, 1) * vel


CELESTA = ((1, 1, 1), (2.0, 0.10, 0.7), (4.02, 0.22, 0.4), (9.6, 0.06, 0.12))
TINES = ((1, 1, 1), (2.0, 0.06, 0.8), (3.02, 0.05, 0.5), (6.27, 0.20, 0.28), (17.5, 0.05, 0.06))
GLOCK = ((1, 1, 1), (2.76, 0.30, 0.5), (5.40, 0.13, 0.25), (8.93, 0.05, 0.12))
VIBES = ((1, 1, 1), (4.0, 0.16, 0.35), (10.0, 0.04, 0.1))
WOODEN = ((1, 1, 1), (3.93, 0.24, 0.3), (9.3, 0.08, 0.1))
CAST = ((0.5, 0.55, 1.6), (1.0, 0.9, 1.0), (1.19, 0.65, 0.85), (1.5, 0.3, 0.6), (2.0, 0.8, 0.7), (2.51, 0.28, 0.4), (3.01, 0.22, 0.3), (4.1, 0.14, 0.2), (5.4, 0.08, 0.14))


def celesta(f, dur, vel, rng):
    return struck(f, dur, vel, rng, CELESTA, 1.5 * (520 / f) ** 0.3, 0.015)


def music_box(f, dur, vel, rng):
    x = struck(f, dur, vel, rng, TINES, 1.7 * (700 / f) ** 0.35, 0.03)
    return x


def glock(f, dur, vel, rng):
    return struck(f, dur, vel, rng, GLOCK, 1.9 * (1400 / f) ** 0.4, 0.02)


def vibes(f, dur, vel, rng):
    return struck(f, dur, vel, rng, VIBES, 2.8 * (440 / f) ** 0.3, 0.006, 0.16)


def marimba(f, dur, vel, rng):
    return struck(f, dur, vel, rng, WOODEN, 0.42 * (330 / f) ** 0.5, 0.012)


def bell(f, dur, vel, rng, decay=5.0):
    x = struck(f, dur, vel, rng, CAST, decay * (220 / f) ** 0.3, 0.02)
    y = struck(f * 1.0013, dur, vel, rng, CAST, decay * (220 / f) ** 0.3, 0.0)
    n = min(len(x), len(y))
    return np.stack([x[:n], y[:n]]) * 0.7


def felt(f, dur, vel, rng):
    """An upright with a strip of felt between hammer and string."""
    ring = 2.6 * (260 / f) ** 0.45
    t = axis(min(dur + 0.9, ring * 2.4))
    x = np.zeros(len(t))
    for k in range(1, int(min(12, 7000 / f)) + 1):
        fk = k * f * math.sqrt(1 + 0.0004 * k * k)
        a = k ** (-1.75 + 0.5 * vel)
        x += a * np.sin(TAU * fk * t + rng.uniform(0, 0.5)) * (0.7 * np.exp(-t / ring * (1.4 + 0.5 * k)) + 0.3 * np.exp(-t / ring * (0.45 + 0.2 * k)))
    thump = shaped_noise(len(t), lambda y: bump(y, 240, 0.8) + 0.2 * bump(y, 1500, 0.8), rng) * np.exp(-t * 60) * 0.10
    off = np.exp(-np.clip(t - dur, 0, None) * 7)
    return (x + thump) * off * np.clip(t / 0.004, 0, 1) * vel


# --------------------------------------------------------------------------- skins, clicks and weather
def drum(f, dur, vel, rng, drop=0.35, decay=0.55, skin=0.25):
    t = axis(decay * 4)
    c = TAU * np.cumsum(f * (1 + drop * np.exp(-t * 26))) / SR
    x = np.sin(c) * np.exp(-t / decay) + 0.35 * np.sin(1.59 * c) * np.exp(-t / decay * 2.2) + shaped_noise(len(t), lambda y: bump(y, 900, 1.2), rng) * np.exp(-t * 38) * skin
    return x * np.clip(t / 0.002, 0, 1) * vel


def shaker(f, dur, vel, rng, tone=7200, decay=0.05):
    t = axis(decay * 7)
    return shaped_noise(len(t), lambda y: bump(y, tone, 0.45), rng) * np.exp(-t / decay) * np.clip(t / 0.006, 0, 1) * vel * 0.5


def sleigh(f, dur, vel, rng):
    """A handful of small round bells, not one of them on the beat."""
    t = axis(0.7)
    x = np.zeros(len(t))
    for _ in range(9):
        at = int(abs(rng.normal(0, 0.022)) * SR)
        r = t[:len(t) - at]
        x[at:] += np.sin(TAU * rng.uniform(4300, 8200) * r + rng.uniform(0, 6)) * np.exp(-r * rng.uniform(9, 22)) * rng.uniform(0.4, 1)
    return x * vel * 0.2


def tick(f, dur, vel, rng, tone=2600):
    t = axis(0.12)
    return (np.sin(TAU * tone * t) * np.exp(-t * 130) + 0.6 * np.sin(TAU * tone * 2.7 * t) * np.exp(-t * 220) + shaped_noise(len(t), lambda y: bump(y, 4200, 0.8), rng) * np.exp(-t * 300) * 0.4) * vel * 0.6


def crackle(dur, rng, density=9.0):
    """Wax and wood: single sparks, some near, most far."""
    out = np.zeros((2, int(dur * SR)))
    for _ in range(int(dur * density)):
        at, long = int(rng.uniform(0, dur - 0.05) * SR), int(rng.uniform(0.002, 0.012) * SR)
        spark = rng.standard_normal(long) * np.exp(-np.arange(long) / long * 5) * rng.pareto(2.6) * 0.05
        p = rng.random()
        out[0, at:at + long] += spark * math.cos(p * math.pi / 2)
        out[1, at:at + long] += spark * math.sin(p * math.pi / 2)
    return np.clip(out, -0.6, 0.6)


def wind(dur, rng, low=260, high=1400, gusts=0.12, whistle=0.0):
    """Air that rises and falls and finds a crack now and then. Loops: its first and last seconds are the same air."""
    n = int(dur * SR)
    lap = int(3 * SR)
    t = np.arange(n + lap) / SR
    out = []
    for side in range(2):
        a, b = shaped_noise(n + lap, lambda x: bump(x, low, 0.9), rng), shaped_noise(n + lap, lambda x: bump(x, high, 0.7), rng)
        g = np.clip(0.5 + 0.5 * slow(t, rng, gusts) + 0.25 * slow(t, rng, gusts * 3), 0, 1.3)
        x = a * (0.35 + 0.65 * g) + b * 0.45 * g ** 2.2
        if whistle:
            f = 620 * 2 ** (0.5 * slow(t, rng, 0.25))
            x += whistle * np.sin(TAU * np.cumsum(f) / SR) * np.clip(g - 0.6, 0, 1) ** 2 * 2
        ramp = np.linspace(0, 1, lap)
        head = x[:lap] * np.sqrt(ramp) + x[n:n + lap] * np.sqrt(1 - ramp)
        out.append(np.concatenate([head, x[lap:n]]))
    return np.stack(out)


# --------------------------------------------------------------------------- rooms
def room(seconds: float, dark: float, rng, predelay=0.02, wide=1.0) -> np.ndarray:
    """The answer of a hall to a clap: noise in seven bands, the high ones gone long before the low. `dark` from 0 (stone and glass) to 1 (snow and cloth)."""
    n = int(seconds * 1.25 * SR)
    t = np.arange(n) / SR
    out = np.zeros((2, n + int(predelay * SR)))
    bands = [(90, 1.15), (220, 1.1), (520, 1.0), (1200, 0.85), (2700, 0.62), (5600, 0.38), (11000, 0.2)]
    freq = np.fft.rfftfreq(n, 1 / SR)
    common = rng.standard_normal(n)
    for side in range(2):
        spec = np.fft.rfft(rng.standard_normal(n) * wide + common * (1 - wide))
        x = np.zeros(n)
        for i, (c, share) in enumerate(bands):
            long = seconds * share * (1 - dark * 0.13 * i)
            gain = (1 - dark * 0.11 * i) * bump(freq, c, 0.85)
            x += np.fft.irfft(spec * gain, n) * np.exp(-6.9 * t / max(long, 0.08))
        x *= np.clip(t / 0.018, 0, 1) ** 0.7
        for _ in range(7):                                                      # the nearest walls
            at = int(rng.uniform(0.008, 0.075) * SR)
            x[at] += rng.choice((-1, 1)) * rng.uniform(1.5, 4) * (1 - at / SR * 6)
        out[side, int(predelay * SR):] = x
    return out / np.sqrt(np.sum(out ** 2) / 2)


def convolve(x: np.ndarray, ir: np.ndarray) -> np.ndarray:
    n = x.shape[1] + ir.shape[1]
    size = 1 << math.ceil(math.log2(n))
    return np.stack([np.fft.irfft(np.fft.rfft(x[c], size) * np.fft.rfft(ir[c], size), size)[:n] for c in range(2)])


# --------------------------------------------------------------------------- the desk
class Mix:
    """Time is in beats, `bpm` of them a minute. A piece is `beats` long and loops."""

    def __init__(self, beats: float, bpm: float, seed: int):
        self.spb, self.beats, self.rng = 60 / bpm, beats, np.random.default_rng(seed)
        self.n = int(round(beats * self.spb * SR))
        self.tail = 16 * SR
        self.buses: dict[str, np.ndarray] = {}

    @property
    def seconds(self) -> float:
        return self.n / SR

    def bus(self, name: str) -> np.ndarray:
        return self.buses.setdefault(name, np.zeros((2, self.n + self.tail), dtype=np.float64))

    def lay(self, sound: np.ndarray, beat: float, gain: float = 1.0, pan: float = 0.0, bus: str = "hall", late: float = 0.0) -> None:
        out = self.bus(bus)
        at = max(0, int((beat * self.spb + late) * SR))
        if sound.ndim == 1:
            a = (pan + 1) * math.pi / 4
            sound = np.stack([sound * math.cos(a), sound * math.sin(a)]) * 1.2
        elif pan:
            sound = sound * np.array([[min(1, 1 - pan)], [min(1, 1 + pan)]])
        m = min(sound.shape[1], out.shape[1] - at)
        if m > 0:
            out[:, at:at + m] += sound[:, :m] * gain

    def play(self, voice, note, beat: float, beats: float, vel: float = 0.7, gain: float = 1.0, pan: float = 0.0, bus: str = "hall", human: float = 0.008, **how) -> None:
        """One note or a chord ('D4 F#4 A4' or a list)."""
        pitches = notes(note) if isinstance(note, str) else list(note) if isinstance(note, (list, tuple)) else [note]
        for p in pitches:
            if p is None:
                continue
            v = float(np.clip(vel * self.rng.uniform(0.93, 1.06), 0.02, 1.2))
            self.lay(voice(hz(p), beats * self.spb, v, self.rng, **how), beat, gain, pan, bus, abs(self.rng.normal(0, human)))

    def line(self, voice, tune, beat: float, vel: float = 0.7, gain: float = 1.0, pan: float = 0.0, bus: str = "hall", shift: float = 0, stretch: float = 1.0, hold: float = 1.0, slur: bool = False, **how) -> None:
        """A tune as (beat, beats, note) or (beat, beats, note, accent). Phrases swell toward their highest note."""
        real = [x for x in tune if x[2] is not None]
        top, low = max(midi(x[2]) for x in real), min(midi(x[2]) for x in real)
        before = None
        for x in real:
            p = midi(x[2]) + shift
            rise = (midi(x[2]) - low) / max(1, top - low)
            v = vel * (0.84 + 0.22 * rise) * (x[3] if len(x) > 3 else 1)
            more = dict(how)
            if slur and before is not None and abs(before - p) <= 7:
                more["slide"] = hz(before)
            self.play(voice, p, beat + x[0] * stretch, x[1] * stretch * hold, v, gain, pan, bus, **more)
            before = p

    def finish(self, rooms: dict[str, tuple[np.ndarray, float, float]], loudness: float = -20.0) -> np.ndarray:
        """rooms: bus -> (impulse response, wet, dry). Lays the tail over the beginning and sets the level."""
        total = np.zeros((2, self.n + self.tail + 12 * SR))
        for name, x in self.buses.items():
            ir, wet, dry = rooms.get(name, rooms["hall"])
            total[:, :x.shape[1]] += x * dry
            if wet:
                y = convolve(x, ir) * wet
                m = min(y.shape[1], total.shape[1])
                total[:, :m] += y[:, :m]
        out = np.zeros((2, self.n))
        for at in range(0, total.shape[1], self.n):
            part = total[:, at:at + self.n]
            out[:, :part.shape[1]] += part
        # no rumble below what a speaker can do, nothing sharp on top
        size = out.shape[1]
        freq = np.fft.rfftfreq(size, 1 / SR)
        curve = 1 / np.sqrt(1 + (26 / np.maximum(freq, 1)) ** 6) / np.sqrt(1 + (freq / 15500) ** 8)
        out = np.stack([np.fft.irfft(np.fft.rfft(c) * curve, size) for c in out])
        out *= 10 ** ((loudness - lufs(out)) / 20)
        peak = np.max(np.abs(out))
        if peak > 0.84:                                                          # round the few highest peaks instead of pulling everything down
            knee = 0.62
            over = np.abs(out) > knee
            out[over] = np.sign(out[over]) * (knee + (0.89 - knee) * np.tanh((np.abs(out[over]) - knee) / (0.89 - knee)))
        return out


def lufs(x: np.ndarray) -> float:
    """Integrated loudness after ITU-R BS.1770, with its two gates."""
    size = x.shape[1]
    f = np.maximum(np.fft.rfftfreq(size, 1 / SR), 1e-3)
    shelf = 1 + (10 ** (4 / 20) - 1) / (1 + (1500 / f) ** 2.2)
    high = 1 / (1 + (38 / f) ** 2)
    y = np.stack([np.fft.irfft(np.fft.rfft(c) * shelf * high, size) for c in x])
    hop, win = int(0.1 * SR), int(0.4 * SR)
    power = np.cumsum(np.sum(y ** 2, axis=0))
    starts = np.arange(0, size - win, hop)
    blocks = (power[starts + win - 1] - power[starts]) / win
    loud = -0.691 + 10 * np.log10(blocks + 1e-12)
    kept = blocks[loud > -70]
    gate = -0.691 + 10 * np.log10(np.mean(kept) + 1e-12) - 10
    return float(-0.691 + 10 * np.log10(np.mean(blocks[loud > gate]) + 1e-12))
