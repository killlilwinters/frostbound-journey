"""The scream of the Buried One: a sound of its own, apart from the bells, the blow and the violin, so that the moment of the face can move without anything being lost.

    python -E -P tools/haunt/scream.py             writes the chosen take into the game
    python -E -P tools/haunt/scream.py --listen    writes all four takes to run/show/screams, alone and over the bells

The game starts the file when the face is there (BuriedOne.Way, "scream"), so moving the face needs no new file. Only the end hangs on the time in between: the voice goes dull when the body
is pulled under ("sinks"). Both times are read from BuriedOne.java, so run this again when their distance has changed.

What it is made of, all CC0 (public domain), to be changed and passed on freely:
    voices/demonic_woman.mp3   "Demonic Woman Scream" by nick121087, https://freesound.org/people/nick121087/sounds/333832/
    voices/ahhh.mp3            "ahhh" by UncleSigmund, https://freesound.org/people/UncleSigmund/sounds/30988/   (only in the takes that were not chosen)
    docs/spec/addon4_sounds/   the user's own two sounds, untouched. The game has copies: ding_boom_mono is bells.ogg, ding_boom_scream_mono is quick_bells.ogg
"""
import os
import re
import sys

import numpy as np
import soundfile as sf

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
HERE = os.path.dirname(os.path.abspath(__file__))
GAME = os.path.join(ROOT, 'src/main/resources/assets/frostbound/sounds/entity/buried_one/scream.ogg')
SR = 44100
CHOSEN = 'the_woman'               # by the user, 2026-12-26: "the most terrifying"

way = re.search(r'SCREAM\("rise.scream", new int\[\] \{[^}]*\}, (\d+), (\d+), (\d+), (\d+)\)', open(os.path.join(ROOT, 'src/main/java/dev/frostbound/haunt/BuriedOne.java'), encoding='utf-8').read())
FACE, SINKS = int(way[2]) / 20, int(way[3]) / 20
rng = np.random.default_rng(1224)


def load(f):
    a, r = sf.read(f); a = a if a.ndim == 1 else a.mean(1)
    if r != SR:                   # through the spectrum, so nothing folds back
        n = int(round(len(a) * SR / r)); F = np.fft.rfft(a); G = np.zeros(n // 2 + 1, complex); k = min(len(F), len(G)); G[:k] = F[:k]
        a = np.fft.irfft(G, n) * n / len(a)
    return a / np.abs(a).max()

def filt(x, shape): return np.fft.irfft(np.fft.rfft(x) * shape(np.fft.rfftfreq(len(x), 1 / SR)), len(x))
def low(fc, o=2): return lambda f: 1 / np.sqrt(1 + (f / fc) ** (2 * o))
def high(fc, o=2): return lambda f: (f / fc) ** o / np.sqrt(1 + (f / fc) ** (2 * o))
def conv(x, h): n = len(x) + len(h); return np.fft.irfft(np.fft.rfft(x, n) * np.fft.rfft(h, n), n)
def rms(x): return np.sqrt((x ** 2).mean())

def play(x, rate):
    """Plays x at a speed that changes: rate has one number for each sample that comes out."""
    n = len(x); up = np.fft.irfft(np.fft.rfft(x), 4 * n) * 4
    at = np.cumsum(rate) - rate[0]; at = at[at < n - 2]
    return np.interp(at * 4, np.arange(4 * n), up)

def hall(seconds, cut=5200, seed=0):
    """An empty, cold place: the high tones die first, the low ones hang on."""
    r = np.random.default_rng(seed); n = int(seconds * SR); t = np.arange(n) / SR; out = np.zeros(n)
    for lo, hi, life in ((120, 500, 1.0), (500, 1500, .85), (1500, 3500, .6), (3500, cut, .35)):
        out += filt(r.standard_normal(n), lambda f: high(lo, 4)(f) * low(hi, 4)(f)) * np.exp(-6.9 * t / (seconds * life))
    out[:int(.012 * SR)] *= np.linspace(0, 1, int(.012 * SR))
    return np.concatenate([np.zeros(int(.028 * SR)), out]) / np.sqrt((out ** 2).sum())

def put(out, x, at, gain=1.0):
    i = int(at * SR); x = x[:max(0, len(out) - i)]; out[i:i + len(x)] += gain * x

def edges(x, a, r):
    x = x.copy(); n, m = int(a * SR), int(r * SR); x[:n] *= np.sin(np.linspace(0, np.pi / 2, n)) ** 2; x[-m:] *= np.cos(np.linspace(0, np.pi / 2, m)) ** 2; return x

def even(x, amount=.6, window=.05):
    """Evens out the loudness, so the slow start of a recording becomes a burst."""
    n = int(window * SR); e = np.sqrt(np.convolve(x ** 2, np.hanning(n) / np.hanning(n).sum(), 'same')) + .02; return x * (e.max() / e) ** amount

def dragged(x, start=FACE):
    """From the moment the body is pulled under, the voice sinks and goes dull, as if earth closed over it."""
    t = start + np.arange(len(x)) / SR; k = np.clip((t - SINKS + .15) / .55, 0, 1) ** 1.5
    return x * (1 - k) + filt(x, low(420, 3)) * k * .9

def falling(n, base, depth=.45, start=FACE, wobble=.0):
    t = start + np.arange(n) / SR; k = np.clip((t - SINKS + .2) / .9, 0, 1) ** 1.4
    return base * (1 - depth * k) * (1 + wobble * np.sin(2 * np.pi * 5.6 * t) * np.clip((t - start) / .4, 0, 1))

woman, ahhh = (filt(load(os.path.join(HERE, 'voices', f + '.mp3')), high(180)) for f in ('demonic_woman', 'ahhh'))
base, r = sf.read(os.path.join(ROOT, 'docs/spec/addon4_sounds/ding_boom_scream_mono.ogg'))
assert r == SR
L = len(base)


def voice(src, a, b, rate, depth=.45, attack=.02, wobble=.0, level=.6):
    x = src[int(a * SR):int(b * SR)]; x = play(x, falling(int(3.2 * SR), rate, depth, wobble=wobble)); x = dragged(edges(even(x, level), attack, .12)); return np.pad(x, (0, int(3.3 * SR) - len(x)))

def one():      # a woman's voice, close, then far down a frozen hall
    s = np.zeros(L); v = voice(woman, .62, 2.62, .90); put(s, v, FACE - .02); put(s, conv(v, hall(2.6, seed=1)), FACE - .02, .55); return s

def two():      # it is drawn in backwards before it breaks out, with something deeper under it
    s = np.zeros(L); v = voice(woman, .70, 2.62, .84, wobble=.012); deep = voice(woman, .55, 2.62, .56, depth=.3, attack=.12)
    swell = conv(v[:int(.55 * SR)][::-1], hall(1.3, seed=2))[::-1]; swell = swell[-int(.62 * SR):]; swell *= np.linspace(0, 1, len(swell)) ** 1.6
    put(s, swell / np.abs(swell).max() * 1.0, FACE - .62); put(s, v, FACE - .02); put(s, deep, FACE - .02, .5)
    put(s, conv(v + .5 * deep, hall(3.4, 4200, 3)), FACE - .02, .7); return s

def three():    # thin and icy: the voice rings in ice before it reaches you
    s = np.zeros(L); v = voice(ahhh, .10, 2.35, .98, depth=.35, attack=.012, wobble=.015, level=.45); t = np.arange(int(1.1 * SR)) / SR
    ice = sum(g * np.sin(2 * np.pi * f * t + p) * np.exp(-t / d) for f, g, d, p in ((1310, .8, .30, 0), (1873, 1, .26, 1), (2637, .9, .22, 2), (3412, .7, .17, 3), (4481, .5, .13, 4), (5790, .35, .10, 5)))
    ring = conv(v, ice); ring *= rms(v) / rms(ring[:len(v)]); air = filt(rng.standard_normal(len(v)), lambda f: np.exp(-.5 * ((f - 3300) / 1300) ** 2)); e = np.convolve(np.abs(v), np.ones(900) / 900, 'same'); air *= e / rms(air)
    x = np.zeros(len(ring)); x[:len(v)] += .62 * filt(v, high(500)) + .28 * air; x += .55 * ring
    put(s, x, FACE - .015); put(s, conv(x, hall(3.0, 7500, 4)), FACE - .015, .6); return s

def four():     # not one of them but many, all at once
    s = np.zeros(L)
    for src, a, b, rate, late, g in ((woman, .66, 2.62, .92, 0, 1), (ahhh, .12, 2.3, .80, .045, .75), (woman, .9, 2.62, 1.13, .10, .6), (ahhh, .16, 2.3, .61, .02, .8), (woman, .5, 2.62, .70, .16, .7), (ahhh, .2, 2.3, 1.09, .23, .35)):
        v = voice(src, a, b, rate, wobble=.01); put(s, v, FACE - .02 + late, g)
    return s + np.pad(conv(s, hall(3.2, 4600, 5)) * .6, (0, L))[:L]

def soft(x):   # only what sticks out is rounded off
    return np.where(np.abs(x) > .6, np.sign(x) * (.6 + .29 * np.tanh((np.abs(x) - .6) / .29)), x)


def save(path, x):
    x, m = x.copy(), int(.25 * SR)
    x[-m:] *= np.linspace(1, 0, m)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    sf.write(path, x.astype(np.float32), SR, format='OGG', subtype='VORBIS')


TAKES = {'the_woman': one, 'drawn_breath': two, 'voice_of_ice': three, 'the_many': four}


def take(name):
    s = TAKES[name]()[:L]
    s = np.pad(s, (0, L - len(s)))
    return s * .23 / rms(s[int(FACE * SR):int((FACE + .9) * SR)])


if __name__ == '__main__':
    if '--listen' in sys.argv:
        for i, name in enumerate(TAKES, 1):
            s, path = take(name), os.path.join(ROOT, 'run/show/screams', f'{i}_{name}')
            save(path + '_alone.ogg', soft(s))
            save(path + '_full.ogg', base + soft(s))
    else:
        s = soft(take(CHOSEN)[int((FACE - .02) * SR):])
        s[:32] *= np.linspace(0, 1, 32)
        save(GAME, s)
        print('scream.ogg: %.2f s, from the face at %.2f s; goes under after %.2f s' % (len(s) / SR, FACE, SINKS - FACE))
