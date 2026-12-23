"""The tools for playing a land's piece again at another hour of the day: see remixes.py for the arrangements themselves.

A land's own piece keeps its tunes and chords in local variables. `material` plays it on a deaf desk and takes them from there, so that every note of a tune is written
down once. `brighten` turns a tune and its chords from minor to major the way a player would do it: chord by chord, and never into a diminished one.
"""
from __future__ import annotations

import sys
import zlib
from itertools import combinations

import numpy as np

import lands_new
from lands_new import arc, rooms, up, weather
from synth import (CELLO, VIOLIN, Mix, bell, celesta, choir, drum, felt, flute, glass, glock, horn, marimba, midi, music_box, notes, organ, pad, pluck, reed, shaker, sleigh, solo, strings, sub, tick,
                   vibes)

HOURS = ("morning", "day", "evening", "night")

# name: (instrument, how, loudness of a tune, loudness of a chord, bus, whether it slurs)
V = {
    "harp": (pluck, dict(kind="harp"), .46, .22, "hall", False), "guitar": (pluck, dict(kind="guitar"), .46, .23, "hall", False), "lute": (pluck, dict(kind="lute"), .50, .24, "hall", False),
    "dulcimer": (pluck, dict(kind="dulcimer"), .50, .22, "hall", False), "pizz": (pluck, dict(kind="pizz"), .46, .27, "hall", False), "harpsichord": (pluck, dict(kind="harpsichord"), .34, .19, "hall", False),
    "bass": (pluck, dict(kind="bass"), .50, .46, "hall", False),
    "strings": (strings, dict(bright=.42, attack=.8, release=1.4), .42, .27, "hall", False), "soft": (strings, dict(bright=.28, attack=1.3, release=2.0, sordino=True), .32, .25, "hall", False),
    "high": (strings, dict(bright=.8, attack=2.4, release=3.0), .20, .12, "far", False),
    "cello": (solo, dict(body=CELLO, bright=.45, attack=.2), .54, .36, "hall", True), "violin": (solo, dict(body=VIOLIN, bright=.52, attack=.13), .50, .30, "hall", True),
    "fiddle": (solo, dict(body=VIOLIN, bright=.62, attack=.03, release=.12, cents=9, breath=.05), .50, .28, "hall", False),
    "flute": (flute, dict(breath=.15), .38, .20, "hall", False), "clarinet": (reed, dict(kind="clarinet", attack=.07), .42, .18, "hall", False), "oboe": (reed, dict(kind="oboe", attack=.07), .33, .14, "hall", False),
    "bassoon": (reed, dict(kind="bassoon"), .50, .22, "hall", False), "accordion": (reed, dict(kind="accordion", attack=.2, release=.4), .26, .14, "hall", False),
    "horn": (horn, dict(attack=.25, release=1.2, bright=.3, players=3), .48, .38, "far", False),
    "choir": (choir, dict(vowel="a", attack=.7, release=1.8), .34, .28, "far", False), "ooh": (choir, dict(vowel="u", attack=1.4, release=2.4), .32, .25, "far", False),
    "hum": (choir, dict(vowel="m", attack=.3, release=1.0), .40, .30, "far", False),
    "glass": (glass, {}, .24, .27, "far", False), "celesta": (celesta, {}, .42, .25, "hall", False), "box": (music_box, {}, .44, .20, "hall", False), "glock": (glock, {}, .18, .12, "far", False),
    "vibes": (vibes, {}, .34, .17, "hall", False), "marimba": (marimba, {}, .42, .21, "hall", False), "felt": (felt, {}, .45, .21, "hall", False), "bell": (bell, dict(decay=5), .22, .15, "far", False),
    "pad": (pad, dict(attack=3.2, release=4.2, bright=.32), .28, .27, "far", False), "sub": (sub, {}, .30, .28, "dry", False),
    "pipe": (organ, dict(ranks=(1,), kind="flute", attack=.16, release=.6, wind=.24, lean=5), .33, .24, "hall", False),
    "pipes": (organ, dict(ranks=(1, 2), kind="flute", attack=.4, release=1.0, wind=.15, lean=6), .33, .24, "hall", False),
    "principal": (organ, dict(ranks=(1, 2), kind="principal", attack=.14, release=.7, wind=.10), .26, .20, "hall", False),
    "pedal": (organ, dict(ranks=(1, 2), kind="flute", attack=1.0, release=1.6, wind=.16, lean=7), .38, .38, "hall", False),
}
DRUMS = {"shaker": shaker, "sleigh": sleigh, "tick": tick, "drum": drum}


def chord(x) -> list[float]:
    """("E2", "B3 E4 G4"), "E2 B3 E4 G4" or a list: the bass comes first."""
    if isinstance(x, tuple):
        return [midi(x[0]), *up(x[1], 0)]
    return notes(x) if isinstance(x, str) else list(x)


def chords(xs) -> list[list[float]]:
    return [chord(x) for x in xs]


class Take(Mix):
    """A desk that counts in bars and knows how each instrument is usually played."""

    def __init__(self, bars: float, bar: int, bpm: float, seed: int):
        super().__init__(bars * bar, bpm, seed)
        self.bar = bar

    def hold(self, name, first, cs, x=1.0, up=0, pick=None, long=1, pan=0.0, over=.35, **how):
        """Long chords. `pick`: which of their notes, 0 is the bass; all but the bass if nothing is said."""
        fn, kw, _, back, room_, _ = V[name]
        bus, how = how.pop("bus", room_), {**kw, **how}
        for i, c in enumerate(cs):
            self.play(fn, [c[k] + up for k in (pick if pick is not None else range(1, len(c))) if k < len(c)], (first + i * long) * self.bar, long * self.bar + over,
                      back * x * arc((i + .5) / len(cs), low=.72), .9, pan, bus, **how)

    def roll(self, name, first, cs, order, step=.5, x=1.0, up=0, ring=3.0, pan=0.0, bus=None, whole=False, swell=True):
        """One note after the other; an order that counts past the last note goes on in the next octave."""
        fn, kw, _, back, room_, _ = V[name]
        for i, c in enumerate(cs):
            ps = c if whole else c[1:]
            for k, o in enumerate(order):
                if o is None or k * step >= self.bar:
                    continue
                v = back * x * (.82 + .18 * np.sin((k + .5) / len(order) * np.pi)) * (arc((i + .5) / len(cs), low=.65) if swell else 1)
                self.play(fn, ps[o % len(ps)] + 12 * (o // len(ps)) + up, (first + i) * self.bar + k * step, step * ring, v, .9, pan + .12 * (k % 3 - 1), bus or room_, **kw)

    def low(self, name, first, cs, x=1.0, beats=((0, 0),), up=0, ring=None):
        """The bass: (beat, step above it), where 5 is the fifth of the chord."""
        fn, kw, lead, back, bus, _ = V[name]
        for i, c in enumerate(cs):
            for b, s in beats:
                s = (7 if any((p - c[0]) % 12 == 7 for p in c) else 12) if s == 5 else s
                self.play(fn, c[0] + s + up, (first + i) * self.bar + b, ring or max(1.0, self.bar / len(beats)), max(lead * .85, back) * x * (1 if b == 0 else .78), .9, -.15, bus, **kw)

    def hits(self, name, first, cs, beats, x=1.0, up=0, long=.8, pan=.2):
        fn, kw, _, back, bus, _ = V[name]
        for i, c in enumerate(cs):
            for b in beats:
                self.play(fn, [p + up for p in c[1:]], (first + i) * self.bar + b, long, back * x, .9, pan, bus, **kw)

    def tune(self, name, first, tune, x=1.0, up=0, pan=.1, bus=None, **how):
        fn, kw, lead, _, room_, slur = V[name]
        ringing = name in ("harp", "dulcimer", "celesta", "box", "glock", "vibes", "felt", "lute", "guitar", "bell")
        how = {"hold": 1.35 if ringing else 1.0, **how}
        self.line(fn, tune, first * self.bar, lead * x, .95, pan, bus or room_, up, slur=slur, **{**kw, **how})

    def stars(self, name, first, cs, each=1.0, x=1.0, up=24, bus="far"):
        """Single notes of the chord, high up, at no particular moment."""
        fn, kw, _, back, _, _ = V[name]
        for i, c in enumerate(cs):
            for _ in range(int(each) + (self.rng.random() < each % 1)):
                self.play(fn, float(self.rng.choice(c[1:])) + up, (first + i + self.rng.uniform(0, .95)) * self.bar, 1.5, back * x * self.rng.uniform(.55, 1.1), .8, self.rng.uniform(-.85, .85), bus, **kw)

    def note(self, name, p, beat, beats, x=1.0, pan=0.0, **how):
        fn, kw, lead, _, room_, _ = V[name]
        self.play(fn, p, beat, beats, lead * x, .9, pan, how.pop("bus", room_), **{**kw, **how})

    def pulse(self, kind, first, bars, pattern, x=1.0, pan=.3, bus="hall", pitch=70, **how):
        for i in range(bars):
            for b, v in pattern:
                self.play(DRUMS[kind], pitch, (first + i) * self.bar + b, .5, v * x, .7, pan, bus, **how)


# ------------------------------------------------------------------------------------------------ minor and major
def _plain(c) -> bool:
    """Whether a chord, read from its bass, has a perfect fifth (or none) and a proper third."""
    s = {int(round(p - c[0])) % 12 for p in c}
    return not (s & {6, 8} and 7 not in s) and not ({3, 4} <= s)


def brighten(cs, key, *tunes, bar=4):
    """From minor to major on the same keynote. Returns the chords, then the tunes, which must start with the first chord and may go round more than once."""
    k = int(midi(key + "4")) % 12
    third, sixth, seventh = (k + 3) % 12, (k + 8) % 12, (k + 10) % 12
    out, raised = [], []
    for c in cs:
        there = [d for d in (third, sixth, seventh) if any(int(round(p)) % 12 == d for p in c)]
        best = ()
        for n in range(len(there), -1, -1):
            fits = [s for s in combinations(there, n) if _plain([p + (int(round(p)) % 12 in s) for p in c])]
            if fits:
                best = fits[0]
                break
        out.append([p + (int(round(p)) % 12 in best) for p in c])
        raised.append({third, sixth} - (set(there) - set(best)) | set(best))
    done = [out]
    for t in tunes:
        new = []
        for x in t:
            p = midi(x[2])
            change = raised[int(x[0] // bar) % len(cs)]
            new.append((x[0], x[1], p + (int(round(p)) % 12 in change), *x[3:]))
        done.append(new)
    return done if tunes else out


# ------------------------------------------------------------------------------------------------ the tunes of a piece
class _Deaf(Mix):
    def __init__(self, beats, bpm, seed):
        super().__init__(1, bpm, seed)
        self.beats, self.n = beats, 1

    def play(self, *a, **k): pass
    def lay(self, *a, **k): pass


_known: dict = {}


def material(write) -> dict:
    if write not in _known:
        module, caught = sys.modules[write.__module__], {}
        kept = {k: getattr(module, k) for k in ("Mix", "weather", "rooms", "room", "crackle") if hasattr(module, k)}

        def watch(frame, event, _):
            if event == "return" and frame.f_code is write.__code__:
                caught.update(frame.f_locals)
        try:
            for k in kept:
                setattr(module, k, _Deaf if k == "Mix" else lambda *a, **b: None)
            sys.setprofile(watch)
            write()
        finally:
            sys.setprofile(None)
            for k, v in kept.items():
                setattr(module, k, v)
        _known[write] = caught
    return _known[write]


# ------------------------------------------------------------------------------------------------ the book
PIECES: dict = {}


def at(land: str, hour: str, home, title: str, bars: float, bar: int, bpm: float, hall=(2.6, .35, 5.0), wet=(.55, .75), loud=None, air=None):
    """Writes the arrangement below it into the book. `home` is the land's own piece; `air` the wind as (gain, low, high)."""
    def book(arrange):
        def write():
            seed = zlib.crc32(f"{land} {hour}".encode()) % 100000
            m = Take(bars, bar, bpm, seed)
            if air:
                weather(m, air[0], low=air[1], high=air[2], gusts=.08)
            arrange(m, material(home))
            return m, rooms(seed + 1, *hall, *wet), loud or {"morning": -22, "day": -20.5, "evening": -22, "night": -22.5}[hour]
        PIECES[f"{land}_{hour}"] = (f"{title} ({hour.capitalize()})", write)
        return arrange
    return book
