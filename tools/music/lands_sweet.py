"""The music of the nine sweet lands and of the Confectionery Works, every land at every hour.

One tune runs through all of them as well: the one the night shift of the Works whistles (docs/spec/AM10_stories.md). It has eight bars, a sour note in the seventh that
everybody waits for, and begins with four notes that sound like a wheel being turned: G E G C. The Works play it with everything they have. Each land remembers only the
beginning of it, because the cocoa comes from there: the valley hums it, the trains whistle it, the springs spit it out, the glade has almost forgotten it.

A tune is (beat, beats, note); chords are "bass | the rest", one to a bar.
"""
from __future__ import annotations

import zlib

import numpy as np

import synth
from hours import Take
from lands_new import part, rooms, weather
from synth import SR, axis, bump, fade, midi, notes, shaped_noise

COCOA = [(0, 1, "G4"), (1, .5, "E4"), (1.5, .5, "G4"), (2, 1, "C5"), (3, .5, "B4"), (3.5, .5, "A4"), (4, 1.5, "G4"), (5.5, .5, "E4"), (6, 1, "D4"), (7, 1, "E4"),
         (8, 1, "F4"), (9, .5, "A4"), (9.5, .5, "C5"), (10, 1, "D5"), (11, .5, "C5"), (11.5, .5, "A4"), (12, 1.5, "B4"), (13.5, .5, "G4"), (14, 1, "A4"), (15, 1, "B4"),
         (16, 1, "C5"), (17, .5, "G4"), (17.5, .5, "C5"), (18, 1, "E5"), (19, .5, "D5"), (19.5, .5, "C5"), (20, 1.5, "A4"), (21.5, .5, "C5"), (22, 1, "F5"), (23, 1, "E5"),
         (24, 1, "D5"), (25, .5, "C5"), (25.5, .5, "D5"), (26, 1.5, "Ab4"), (27.5, .5, "G4"), (28, 3, "C5")]
WHEEL = [(0, 1, "G4"), (1, .5, "E4"), (1.5, .5, "G4"), (2, 2, "C5")]                     # its first four notes

PIECES: dict = {}
HOURLY: list[str] = []


# ------------------------------------------------------------------------------------------------ tools
def bars(text: str, by: float = 0) -> list[list[float]]:
    """"C3 | E3 G3 C4, F2 | ..." : one chord to a bar, the bass first."""
    return [[p + by for p in notes(x.replace("|", " "))] for x in text.split(",")]


def lift(tune, by):
    return [(x[0], x[1], midi(x[2]) + by, *x[3:]) for x in tune]


def swing(tune, much=.12):
    """The second half of every beat comes late."""
    return [(x[0] + (much if abs(x[0] % 1 - .5) < .01 else 0), *x[1:]) for x in tune]


def steam(f, dur, vel, rng, attack=.35, tone=3600, wide=1.1):
    """A valve that opens and closes again."""
    t = axis(dur)
    return shaped_noise(len(t), lambda y: bump(y, tone, wide), rng) * fade(t, attack * dur, dur * (1 - attack), 2.0) * vel * .22


def brush(f, dur, vel, rng, decay=.09):
    """Wire on a snare drum."""
    t = axis(decay * 6)
    return shaped_noise(len(t), lambda y: bump(y, 2300, 1.3), rng) * np.exp(-t / decay) * np.clip(t / .003, 0, 1) * vel * .42


def chimes(m, beat, down=False, x=1.0, base=84, count=11, over=1.6):
    """Somebody runs a finger along the wind chimes."""
    steps = [0, 2, 4, 7, 9]
    for k in range(count):
        i = count - 1 - k if down else k
        m.play(synth.glock, base + 12 * (i // 5) + steps[i % 5], beat + k * over / count, 1.5, .10 * x * (1 - .4 * k / count), .8, -.6 + 1.2 * k / count, "far")


def run(m, name, beat, cs, step=.125, x=1.0, down=False, octaves=2):
    """The notes of a chord as one quick sweep."""
    ps = sorted({p + 12 * o for p in cs[1:] for o in range(octaves)}, reverse=down)
    for k, p in enumerate(ps):
        m.note(name, p, beat + k * step, 1.2, x * (.5 + .5 * k / len(ps)), pan=-.4 + .8 * k / len(ps))


def tremble(m, first, cs, x=1.0, step=.25, pick=(1, 2), up=0, pan=.3):
    """Violas that shiver: the same two or three notes, bowed very fast, close to the bridge."""
    for i, c in enumerate(cs):
        for k in range(int(m.bar / step)):
            for j in pick:
                if j < len(c):
                    m.play(synth.solo, c[j] + up, (first + i) * m.bar + k * step, step * 1.1, .13 * x * (.75 + .25 * np.sin((i + k * step / m.bar) * np.pi / 2) ** 2), .8, pan * (1 if j % 2 else -1),
                           "far", body=synth.VIOLIN, bright=.85, attack=.02, release=.06, cents=4)


def strum(m, name, first, cs, beats, x=1.0, late=.035):
    """Down strokes and up strokes: (beat, loudness), a negative one goes up."""
    for i, c in enumerate(cs):
        for b, v in beats:
            ps = c[1:] if v > 0 else c[:0:-1]
            for k, p in enumerate(ps):
                m.note(name, p, (first + i) * m.bar + b + k * late, 1.4, .5 * abs(v) * x, pan=-.25)


def at(land: str, title: str, hour: str | None, count: float, bar: int, bpm: float, hall=(2.6, .35, 5.0), wet=(.55, .75), loud=None, air=None):
    """Writes the arrangement below it into the book. No hour: the land's own piece, played whenever there is no other."""
    def book(arrange):
        def write():
            seed = zlib.crc32(f"{land} {hour}".encode()) % 100000
            m = Take(count, bar, bpm, seed)
            if air:
                weather(m, air[0], low=air[1], high=air[2], gusts=.08)
            arrange(m)
            return m, rooms(seed + 1, *hall, *wet), loud or {None: -20.5, "morning": -22, "day": -20.5, "evening": -22, "night": -22.5}[hour]
        name = f"{land}_{hour}" if hour else land
        PIECES[name] = (f"{title} ({hour.capitalize()})" if hour else title, write)
        if hour:
            HOURLY.append(name)
        return arrange
    return book


# =========================================================================== 1  the chocolate valley: six-eight, F major
RIVER = [(0, 1, "A4"), (1, .5, "Bb4"), (1.5, 1, "C5"), (2.5, .5, "A4"), (3, 1, "F5"), (4, .5, "E5"), (4.5, 1.5, "D5"), (6, 1, "C5"), (7, .5, "Bb4"), (7.5, 1, "A4"), (8.5, .5, "G4"), (9, 2.5, "A4"), (11.5, .5, "C5"),
         (12, 1, "D5"), (13, .5, "C5"), (13.5, 1, "Bb4"), (14.5, .5, "A4"), (15, 1, "G4"), (16, .5, "A4"), (16.5, 1.5, "Bb4"), (18, 1, "A4"), (19, .5, "G4"), (19.5, 1, "F4"), (20.5, .5, "A4"), (21, 2.5, "G4"), (23.5, .5, "C5"),
         (24, 1, "F5"), (25, .5, "E5"), (25.5, 1, "F5"), (26.5, .5, "G5"), (27, 1, "A5"), (28, .5, "G5"), (28.5, 1.5, "E5"), (30, 1, "F5"), (31, .5, "E5"), (31.5, 1, "D5"), (32.5, .5, "C5"), (33, 1.5, "D5"), (34.5, 1, "Bb4"), (35.5, .5, "D5"),
         (36, 1, "C5"), (37, .5, "A4"), (37.5, 1, "Bb4"), (38.5, .5, "G4"), (39, 1, "A4"), (40, .5, "F4"), (40.5, 1.5, "D5"), (42, 1, "C5"), (43, .5, "Bb4"), (43.5, 1, "G4"), (44.5, .5, "E4"), (45, 3, "F4")]
BANKS = bars("F2 | C3 F3 A3, Bb2 | D3 F3 A3, A2 | C3 F3 A3, D3 | F3 A3 C4, Bb2 | D3 F3 Bb3, G2 | D3 F3 Bb3, D3 | F3 A3 C4, C3 | F3 G3 C4, "
             "F2 | C3 F3 A3, A2 | E3 G3 C#4, D3 | F3 A3 D4, G2 | D3 F3 Bb3, C3 | F3 A3 C4, D3 | F3 A3 C4, C3 | E3 G3 Bb3, F2 | C3 F3 A3")
_BANK, _RIPPLE = "Banks of the Warm River", (0, 1, 2, 3, 4, 5)


@at("chocolate_river_valley", _BANK, None, 52, 3, 88, (2.4, .3, 4.6), air=(.008, 400, 2400))
def _(m):
    m.roll("celesta", 0, BANKS[:4], (5, 4, 3, 2, 1, 0), .5, .8, 12, bus="far")
    m.hold("strings", 0, BANKS[:4], .6)
    m.tune("flute", 2, lift(WHEEL, 5), .5, 0, .4, "far", stretch=1.0)
    m.low("harp", 4, BANKS, 1, ((0, 0), (1.5, 5)))
    m.roll("harp", 4, BANKS, (None, 0, 1, None, 1, 2), .5, .8, 12)
    m.tune("flute", 4, RIVER, 1.0, 0, .3)
    m.hold("strings", 8, BANKS[4:], .75)
    m.pulse("sleigh", 4, 16, ((0, .5), (1.5, .25)), .8, .55, "far")
    m.roll("celesta", 12, BANKS[8:], (None, 3, 4, 5, 4, 3), .5, .55, 12, pan=-.3, bus="far")
    # the clarinet answers, and the two of them go on together
    m.low("harp", 20, BANKS, 1, ((0, 0), (1.5, 5)))
    m.low("cello", 20, BANKS, .45)
    m.tune("clarinet", 20, part(RIVER, 0, 24), 1.05, -12, -.2)
    m.tune("flute", 24, [(x[0], x[1], midi(x[2]) + (4 if midi(x[2]) % 12 in (5, 10, 0) else 3)) for x in part(RIVER, 12, 24)], .5, 0, .4)
    m.hold("strings", 20, BANKS, .95, 0)
    m.tune("violin", 28, part(RIVER, 24, 48), 1.0, 0, .05)
    m.tune("clarinet", 28, part(RIVER, 24, 48), .55, -12, -.35)
    m.roll("harp", 28, BANKS[8:], _RIPPLE, .5, 1.0, 0)
    m.roll("celesta", 20, BANKS, (None, None, 5, 4, 3, None), .5, .5, 12, pan=.3, bus="far")
    m.pulse("sleigh", 20, 16, ((0, .7), (1.5, .35)), .9, .55, "far")
    # down to the water again
    m.roll("celesta", 36, BANKS[8:] + BANKS[:4], (5, 4, 3, 2, 1, 0), .5, .75, 12, bus="far")
    m.tune("flute", 36, part(RIVER, 36, 48), .6, 0, .35, "far")
    m.tune("clarinet", 40, part(RIVER, 12, 24), .6, -12, -.25)
    m.hold("soft", 36, BANKS[8:] + BANKS[12:], 1.0)
    m.low("harp", 36, BANKS[8:] + BANKS[12:], .8)
    m.tune("glock", 48, lift(WHEEL, 5), .6, 12, .3, stretch=1.5)


@at("chocolate_river_valley", _BANK, "morning", 28, 3, 92, (2.4, .28, 4.6), air=(.009, 500, 3000))
def _(m):
    m.hold("high", 0, [BANKS[0], BANKS[4]], .9, 12, long=2)
    m.roll("celesta", 0, BANKS[:4], (0, None, 2, None, 4, None), .5, .7, 12, bus="far")
    m.roll("harp", 4, BANKS, _RIPPLE, .5, .75)
    m.low("harp", 4, BANKS, .7)
    m.tune("flute", 4, part(RIVER, 0, 24), .9, 0, .25)
    m.tune("clarinet", 12, part(RIVER, 24, 48), .85, -12, -.2)
    m.tune("flute", 12, part(RIVER, 24, 36), .45, 0, .4, "far")
    m.hold("strings", 8, BANKS[4:], .7)
    m.hold("high", 20, [BANKS[8], BANKS[0]], .9, 12, long=4)
    m.roll("celesta", 20, BANKS[8:12] + BANKS[12:14] + BANKS[14:], (0, 2, 3, None, 5, None), .5, .6, 12, bus="far")
    m.pulse("sleigh", 8, 12, ((0, .4),), .8, .5, "far")
    chimes(m, 76)


@at("chocolate_river_valley", _BANK, "evening", 28, 3, 76, (2.7, .4, 5.4), air=(.009, 350, 2000))
def _(m):
    m.hold("soft", 0, BANKS[12:], .9)
    m.roll("harp", 2, BANKS[14:] + BANKS, (5, 3, 2, 1, 0, None), .5, .65)
    m.tune("clarinet", 4, part(RIVER, 24, 48), .85, -12, -.1)
    m.hold("strings", 4, BANKS[8:], .7)
    m.low("cello", 4, BANKS[8:], .5)
    m.tune("celesta", 12, part(RIVER, 24, 48), .7, 0, .25, "far")
    m.tune("cello", 12, part(RIVER, 24, 48), .5, -12, -.2)
    m.hold("soft", 12, BANKS[8:], .9)
    m.low("harp", 12, BANKS[8:], .8)
    m.roll("harp", 20, BANKS[:4] + BANKS[12:], (None, 5, None, 3, None, 1), .5, .55, 12)
    m.hold("soft", 20, BANKS[:4] + BANKS[12:], .8)
    m.tune("glock", 21, lift(WHEEL, 5), .5, 12, .4, stretch=1.5)


@at("chocolate_river_valley", _BANK, "night", 44, 3, 66, (3.0, .42, 6.2), air=(.012, 320, 1800))
def _(m):
    m.hold("glass", 0, BANKS[:4], .7)
    m.roll("celesta", 0, BANKS[:4], (5, None, 3, None, 1, None), .5, .55, 12, bus="far")
    m.low("harp", 4, BANKS, .65)
    m.roll("harp", 4, BANKS, (None, None, 1, None, 2, None), .5, .6)
    m.tune("felt", 4, RIVER, .85, 0, .1)
    m.hold("soft", 8, BANKS[4:], .7)
    m.stars("glock", 4, BANKS, .5)
    m.hold("hum", 20, BANKS, .55, 0, (1, 2))
    m.low("harp", 20, BANKS, .7)
    m.roll("celesta", 20, BANKS, (None, 4, None, 3, None, 2), .5, .45, 12, bus="far")
    m.tune("clarinet", 20, part(RIVER, 0, 24), .55, -12, -.2, "far")
    m.tune("felt", 28, part(RIVER, 24, 48), .8, 0, .1)
    m.hold("soft", 28, BANKS[8:], .8)
    m.hold("glass", 36, BANKS[:4] + BANKS[12:], .7)
    m.tune("box", 37, lift(WHEEL, 5), .55, 12, .25, "far", stretch=1.6)
    m.tune("felt", 40, part(RIVER, 36, 48), .5, 0, .1, "far")


# =========================================================================== 2  the pipe gorge: four-four, D minor that means it
GOLD = [(0, 1.5, "D5"), (1.5, .5, "E5"), (2, 2, "F5"), (4, 1, "E5"), (5, 1, "D5"), (6, 2, "A4"), (8, 1.5, "B4"), (9.5, .5, "C5"), (10, 1, "D5"), (11, 1, "G5"), (12, 3.5, "E5"),
        (16, 1.5, "F5"), (17.5, .5, "G5"), (18, 2, "A5"), (20, 1, "G5"), (21, 1, "F5"), (22, 2, "C5"), (24, 1.5, "D5"), (25.5, .5, "F5"), (26, 1, "E5"), (27, 1, "C#5"), (28, 3.5, "D5"),
        (32, 1, "A5"), (33, .5, "G5"), (33.5, .5, "F5"), (34, 2, "C5"), (36, 1, "D5"), (37, 1, "F5"), (38, 2, "Bb5"), (40, 1, "A5"), (41, 1, "G5"), (42, 1, "F5"), (43, 1, "E5"), (44, 3, "F5"), (47, 1, "E5"),
        (48, 1.5, "D5"), (49.5, .5, "E5"), (50, 1, "F5"), (51, 1, "A5"), (52, 1.5, "G5"), (53.5, .5, "F5"), (54, 2, "E5"), (56, 1, "F5"), (57, 1, "D5"), (58, 1, "E5"), (59, 1, "C#5"), (60, 4, "D5")]
PIPES = bars("D3 | F3 A3 D4, C3 | E3 G3 D4, B2 | D3 G3 B3, C3 | G3 C4 E4, Bb2 | F3 Bb3 D4, F2 | C3 F3 A3, A2 | E3 G3 C#4, D3 | F3 A3 D4, "
             "F2 | C3 F3 A3, Bb2 | F3 Bb3 D4, C3 | E3 G3 C4, D3 | F3 A3 D4, Bb2 | D3 F3 A3, C3 | E3 G3 C4, A2 | E3 G3 C#4, D3 | F#3 A3 D4")
_PUMP, _TURN = "Conduits of Liquid Gold", (0, 2, 1, 3, 2, 1, 4, 2)


def _pump(m, first, count, x=1.0):
    """Two strokes of a pump, the rods over it, and a valve every other bar."""
    m.pulse("drum", first, count, ((0, .8), (2, .55)), .55 * x, 0, pitch=43, decay=.35, skin=.2)
    m.pulse("tick", first, count, ((.5, .5), (1, .8), (1.5, .4), (2.5, .5), (3, .9), (3.5, .6)), .22 * x, .45)
    for i in range(0, count, 2):
        m.play(steam, 60, (first + i) * m.bar + 3, 1.1, .32 * x, .8, -.5, "hall")


@at("glass_pipe_caramel_gorge", _PUMP, None, 60, 4, 116, (2.2, .3, 5.2), air=(.010, 220, 1300))
def _(m):
    _pump(m, 0, 58)
    m.roll("marimba", 0, PIPES[:4], _TURN, .5, 1.0, 12, ring=1.4)
    m.low("bass", 2, PIPES[2:4], .8, ((0, 0), (2, 5)))
    # the tune, first low in the horns
    m.roll("marimba", 4, PIPES, _TURN, .5, .95, 12, ring=1.4)
    m.hits("pizz", 4, PIPES, (0, 1.5, 3), .8)
    m.low("bass", 4, PIPES, .95, ((0, 0), (1.5, 0), (2, 5), (3.5, 0)))
    m.tune("horn", 4, part(GOLD, 0, 32), 1.05, -12, -.15, "hall")
    m.tune("flute", 12, part(GOLD, 32, 64), .95, 0, .3)
    m.tune("glock", 12, part(GOLD, 32, 48), .5, 12, .4)
    m.hold("strings", 12, PIPES[8:], .75)
    # a place where only the pipes are heard
    for i, c in enumerate(PIPES[:4]):
        run(m, "glass", (20 + i) * 4, c, .25, .9, i % 2 == 1)
        run(m, "vibes", (20 + i) * 4 + 1, c, .25, .8, i % 2 == 0)
    m.roll("marimba", 20, PIPES[:4], (0, None, 1, None, 2, None, 1, None), .5, .8, 12)
    m.low("bass", 22, PIPES[2:4], .8, ((0, 0), (2, 5)))
    # and then in the violins, over the whole gorge
    for k, beat in enumerate((0, .5, 1, 1.5, 2, 2.5, 3, 3.5)):
        m.hits("cello", 24, PIPES, (beat,), .34 if k % 2 else .46, 0, .3, -.3 if k % 2 else .1)
    m.roll("marimba", 24, PIPES, _TURN, .5, .75, 12, ring=1.2, pan=.35)
    m.low("bass", 24, PIPES, 1.05, ((0, 0), (1.5, 0), (2, 5), (3.5, 0)))
    m.tune("strings", 24, GOLD, 1.25, 0, .05, attack=.12, release=.35, bright=.62)
    m.tune("violin", 24, GOLD, .7, 0, .1)
    m.tune("flute", 32, part(GOLD, 32, 64), .6, 12, .35)
    m.hold("horn", 24, PIPES[:8], .5)
    m.tune("horn", 32, part(GOLD, 32, 64), .75, -12, -.2)
    m.pulse("drum", 32, 8, ((0, .8), (1.5, .5), (2, .7), (3, .5), (3.5, .6)), .4, -.2, pitch=62, decay=.2, skin=.5)
    # the pressure falls
    m.roll("marimba", 40, PIPES[:8] + PIPES[12:], _TURN, .5, .8, 12, ring=1.6)
    m.low("bass", 40, PIPES[:8] + PIPES[12:], .8, ((0, 0), (2, 5)))
    m.tune("horn", 42, lift(WHEEL, 2), .8, -12, -.2, "far", stretch=2)
    m.tune("clarinet", 44, part(GOLD, 16, 32), .7, -12, .2)
    m.hold("strings", 44, PIPES[4:8] + PIPES[12:], .6)
    m.roll("marimba", 52, PIPES[:4] + PIPES[:4], (0, None, 1, None, 2, None, 1, None), .5, .75, 12)
    m.tune("flute", 53, lift(WHEEL, 2), .45, 0, .4, "far", stretch=2)


@at("glass_pipe_caramel_gorge", _PUMP, "morning", 28, 4, 108, (2.3, .28, 5.2), air=(.010, 240, 1500))
def _(m):
    m.hold("high", 0, [PIPES[8], PIPES[9]], .8, 12, long=2)
    m.roll("marimba", 1, PIPES[8:11], (0, None, 1, None, 2, None, 3, None), .5, .7, 12)
    _pump(m, 4, 20, .7)
    m.roll("marimba", 4, PIPES[8:] + PIPES[8:], _TURN, .5, .8, 12, ring=1.4)
    m.low("bass", 4, PIPES[8:] + PIPES[8:], .8, ((0, 0), (2, 5)))
    m.tune("flute", 4, part(GOLD, 32, 64), .85, 0, .25)
    m.tune("horn", 12, part(GOLD, 32, 64), .85, -12, -.15)
    m.tune("flute", 12, part(GOLD, 32, 48), .5, 0, .35, "far")
    m.hold("strings", 12, PIPES[8:], .75)
    m.hold("strings", 20, [PIPES[15], PIPES[9], PIPES[10], PIPES[15]], .7)
    m.roll("marimba", 20, [PIPES[15], PIPES[9], PIPES[10], PIPES[15]], (0, 1, 2, 3, None, 2, None, 1), .5, .7, 12)
    m.tune("glock", 21, lift(WHEEL, 2), .5, 12, .3, stretch=1.5)
    m.hold("high", 24, [PIPES[15]], .9, 12, long=3)
    chimes(m, 98)


@at("glass_pipe_caramel_gorge", _PUMP, "evening", 28, 4, 96, (2.6, .4, 5.8), air=(.010, 200, 1100))
def _(m):
    m.hold("soft", 0, PIPES[12:], .9)
    m.roll("vibes", 0, PIPES[12:], (0, None, 2, None, 1, None, 3, None), .5, .7, 12)
    m.roll("marimba", 4, PIPES[8:] + PIPES[:8], (0, None, 1, None, 3, None, 2, None), .5, .8, 12, ring=2)
    m.low("bass", 4, PIPES[8:] + PIPES[:8], .75, ((0, 0), (2, 5)))
    m.tune("clarinet", 4, part(GOLD, 32, 64), .9, -12, -.15)
    m.hold("strings", 4, PIPES[8:], .6)
    m.tune("cello", 12, part(GOLD, 0, 32), .75, -12, -.1)
    m.tune("vibes", 12, part(GOLD, 0, 32), .5, 0, .3, "far")
    m.hold("soft", 12, PIPES[:8], .9)
    m.pulse("drum", 4, 16, ((0, .7), (2, .4)), .3, 0, pitch=43, decay=.35, skin=.15)
    for i in (5, 9, 13, 17):
        m.play(steam, 60, i * 4 + 2, 2.0, .22, .8, .4, "far")
    m.hold("soft", 20, PIPES[4:8] + [PIPES[15]] * 2, .8)
    m.roll("vibes", 20, PIPES[4:8] + [PIPES[15]] * 2, (3, None, 2, None, 1, None, 0, None), .5, .6, 12)
    m.tune("horn", 24, lift(WHEEL, 2), .55, -12, 0, "far", stretch=2.4)


@at("glass_pipe_caramel_gorge", _PUMP, "night", 44, 4, 84, (3.0, .42, 6.5), air=(.013, 180, 1000))
def _(m):
    deep = PIPES[:7] + [PIPES[7]]
    m.hold("pad", 0, [PIPES[0], PIPES[4]], .8, long=2)
    m.roll("glass", 0, PIPES[:4], (0, None, None, 1, None, None, 2, None), .5, .7, 12, ring=4)
    m.pulse("drum", 2, 40, ((0, .7), (2, .35)), .26, 0, "far", pitch=41, decay=.5, skin=.1)
    m.roll("vibes", 4, PIPES, (0, None, 1, None, 2, None, None, None), .5, .7, 12, ring=3)
    m.low("cello", 4, PIPES, .5)
    m.tune("clarinet", 4, part(GOLD, 0, 32), .75, -12, -.1)
    m.tune("vibes", 12, part(GOLD, 32, 64), .75, 0, .25)
    m.hold("soft", 12, PIPES[8:], .8)
    for i in range(3, 42, 5):
        m.play(steam, 60, i * 4 + 1, 2.6, .16, .8, .6 if i % 2 else -.6, "far")
    m.hold("hum", 20, deep, .5, 0, (1, 2))
    m.roll("marimba", 20, deep, (0, None, 1, None, 3, None, 1, None), .5, .55, 0, ring=2)
    m.low("cello", 20, deep, .5)
    m.tune("horn", 21, lift(WHEEL, 2), .5, -12, -.2, "far", stretch=2)
    m.tune("cello", 28, part(GOLD, 32, 64), .75, -12, -.1)
    m.hold("soft", 28, PIPES[8:], .9)
    m.roll("glass", 28, PIPES[8:], (None, 1, None, 2, None, 3, None, None), .5, .5, 12, ring=4)
    m.low("harp", 28, PIPES[8:], .7)
    m.hold("pad", 36, [PIPES[0], PIPES[4], PIPES[5], PIPES[15]], .8, long=2)
    m.roll("vibes", 36, [PIPES[0], PIPES[0], PIPES[4], PIPES[4], PIPES[5], PIPES[6], PIPES[7], PIPES[7]], (0, None, 1, None, 2, None, None, None), .5, .55, 12, ring=3)
    m.tune("vibes", 38, lift(WHEEL, 2), .45, 0, .3, "far", stretch=3)


# =========================================================================== 3  the marshmallow basin: a bouncing G major
SOFT = [(0, .5, "D4"), (.5, .5, "G4"), (1, 1, "B4"), (2.5, .5, "A4"), (3, 1, "G4"), (4, 1, "A4"), (5.5, .5, "B4"), (6, 1.5, "D5"), (8, .5, "E5"), (8.5, .5, "D5"), (9, 1, "B4"), (10.5, .5, "G4"), (11, 1, "A4"),
        (12, 2.5, "B4"), (15, .5, "D4"), (15.5, .5, "E4"), (16, 1, "G4"), (17.5, .5, "A4"), (18, 1, "B4"), (19, 1, "C5"), (20, 1, "D5"), (21.5, .5, "C5"), (22, 1, "B4"), (23, 1, "G4"),
        (24, .5, "A4"), (24.5, .5, "B4"), (25, 1, "C5"), (26.5, .5, "B4"), (27, 1, "F#4"), (28, 3, "G4"),
        (32, 1, "E5"), (33.5, .5, "D5"), (34, 1, "C5"), (35, 1, "E5"), (36, 1, "D5"), (37.5, .5, "B4"), (38, 2, "G4"), (40, 1, "C5"), (41.5, .5, "B4"), (42, 1, "A4"), (43, 1, "C5"), (44, 3, "B4"), (47.5, .5, "D5"),
        (48, 1, "E5"), (49.5, .5, "D5"), (50, 1, "C5"), (51, 1, "A4"), (52, 1, "G4"), (53.5, .5, "A4"), (54, 2, "C5"), (56, .5, "B4"), (56.5, .5, "C5"), (57, 1, "D5"), (58.5, .5, "A4"), (59, 1, "F#4"), (60, 3.5, "G4")]
SOFT = swing(SOFT)
HEARTH = bars("G2 | D3 G3 B3, D3 | F#3 A3 D4, C3 | E3 G3 C4, G2 | D3 G3 B3, E3 | G3 B3 D4, B2 | D3 G3 B3, D3 | F#3 A3 C4, G2 | D3 G3 B3, "
              "C3 | E3 G3 C4, B2 | D3 G3 B3, A2 | E3 G3 C4, E3 | G#3 B3 D4, A2 | E3 A3 C4, C3 | Eb3 G3 A3, D3 | F#3 A3 C4, G2 | D3 G3 B3")
_LAND, _HOP = "Soft Landing by the Hearth", ((0, 0), (2, 5))
_STRUM = ((0, .8), (1, .45), (1.62, -.4), (2, .7), (3, .45), (3.62, -.45))


@at("marshmallow_snowdrifts", _LAND, None, 48, 4, 106, (1.7, .5, 3.6), (.45, .85), air=(.007, 350, 1800))
def _(m):
    m.hits("pizz", 0, HEARTH[:4], (1, 3), 1.0)
    m.low("bass", 0, HEARTH[:4], 1, _HOP)
    m.pulse("shaker", 2, 44, ((0, .3), (.62, .2), (1, .6), (1.62, .25), (2, .3), (2.62, .2), (3, .6), (3.62, .3)), .5, .4)
    m.tune("glock", 2, lift(WHEEL, -5), .6, 24, .4)
    m.tune("marimba", 4, SOFT, 1.15, 0, .1)
    m.hits("pizz", 4, HEARTH, (1, 3), .85)
    m.low("bass", 4, HEARTH, 1, _HOP)
    strum(m, "guitar", 12, HEARTH[8:], _STRUM, .8)
    m.tune("clarinet", 20, part(SOFT, 0, 32), 1.05, 0, -.15)
    strum(m, "guitar", 20, HEARTH, _STRUM, 1.0)
    m.low("bass", 20, HEARTH, 1, _HOP)
    m.hits("pizz", 20, HEARTH, (1.62, 3.62), .6, 12)
    m.tune("marimba", 28, part(SOFT, 32, 64), 1.0, 0, .2)
    m.tune("clarinet", 28, [(x[0], x[1], midi(x[2]) - (3 if midi(x[2]) % 12 in (0, 7, 2) else 4)) for x in part(SOFT, 32, 64)], .6, 0, -.25)
    m.hold("strings", 28, HEARTH[8:], .5)
    m.stars("glock", 20, HEARTH, 1.2)
    # everybody laughs, and sits down again
    m.tune("bassoon", 36, lift(part(SOFT, 0, 16), -12), .8, 0, -.2)
    m.hits("pizz", 36, HEARTH[:4], (1, 2, 3), .8, 12)
    m.low("bass", 36, HEARTH[:8], .95, _HOP)
    m.tune("clarinet", 40, part(SOFT, 16, 32), .8, 0, .1)
    strum(m, "guitar", 40, HEARTH[4:8] + HEARTH[14:], ((0, .7), (2, .5)), .8)
    m.tune("marimba", 44, lift(WHEEL, -5), .7, 12, .2, stretch=1.5)
    m.low("bass", 44, [HEARTH[14], HEARTH[15], HEARTH[2], HEARTH[15]], .8)


@at("marshmallow_snowdrifts", _LAND, "morning", 26, 4, 100, (1.8, .45, 3.8), (.45, .85), air=(.008, 400, 2200))
def _(m):
    m.hold("high", 0, [HEARTH[8], HEARTH[0]], .7, 12, long=2)
    strum(m, "guitar", 1, HEARTH[1:4], ((0, .7), (2, .5)), .8)
    m.tune("clarinet", 4, part(SOFT, 0, 32), .85, 0, -.1)
    m.low("bass", 4, HEARTH, .85, _HOP)
    strum(m, "guitar", 4, HEARTH, ((0, .7), (1.62, -.35), (2, .55), (3.62, -.35)), .8)
    m.tune("marimba", 12, part(SOFT, 32, 64), .9, 0, .2)
    m.hits("pizz", 12, HEARTH[8:], (1, 3), .7)
    m.stars("glock", 8, HEARTH[4:], .8)
    m.hold("strings", 16, HEARTH[12:], .5)
    strum(m, "guitar", 20, [HEARTH[2], HEARTH[1], HEARTH[2], HEARTH[0]], ((0, .7), (2, .4)), .7)
    m.tune("glock", 20, lift(WHEEL, -5), .6, 24, .3, stretch=1.5)
    m.hold("high", 22, [HEARTH[2], HEARTH[0]], .7, 12, long=2)


@at("marshmallow_snowdrifts", _LAND, "evening", 26, 4, 88, (1.8, .55, 4.0), (.45, .85), air=(.007, 300, 1600))
def _(m):
    strum(m, "guitar", 0, HEARTH[12:], ((0, .8), (2, .5)), .9)
    m.tune("cello", 4, part(SOFT, 32, 64), .75, -12, -.1)
    strum(m, "guitar", 4, HEARTH[8:], ((0, .7), (1, .35), (2, .6), (3, .35)), .85)
    m.low("bass", 4, HEARTH[8:] + HEARTH[:8], .8, _HOP)
    m.tune("clarinet", 12, part(SOFT, 0, 32), .8, 0, .1)
    strum(m, "guitar", 12, HEARTH[:8], ((0, .7), (2, .5)), .8)
    m.hold("soft", 12, HEARTH[:8], .7)
    m.tune("felt", 20, part(SOFT, 48, 64), .7, 0, .15)
    m.hold("soft", 20, HEARTH[12:], .7)
    m.low("harp", 20, HEARTH[12:], .7)
    strum(m, "guitar", 24, [HEARTH[2], HEARTH[0]], ((0, .5),), .8)


@at("marshmallow_snowdrifts", _LAND, "night", 40, 4, 74, (2.2, .55, 4.8), (.5, .8), air=(.010, 280, 1400))
def _(m):
    m.hold("soft", 0, HEARTH[:4], .6)
    m.roll("guitar", 0, HEARTH[:4], (0, 1, 2, 3, 2, 1, None, None), .5, .7)
    m.tune("felt", 4, SOFT, .85, 0, .1)
    m.low("harp", 4, HEARTH, .65)
    m.roll("guitar", 4, HEARTH, (None, 1, 2, None, None, 1, 2, None), .5, .6)
    m.hold("soft", 12, HEARTH[8:], .75)
    m.stars("glock", 4, HEARTH, .5)
    m.tune("box", 20, part(SOFT, 0, 32), .7, 12, .15, "far")
    m.hold("hum", 20, HEARTH[:8], .5, 0, (1, 2))
    m.low("harp", 20, HEARTH[:8], .65)
    m.tune("cello", 28, part(SOFT, 32, 64), .6, -12, -.15)
    m.hold("soft", 28, HEARTH[8:], .8)
    m.roll("guitar", 28, HEARTH[8:], (0, None, 2, None, 1, None, 3, None), .5, .55)
    m.low("harp", 28, HEARTH[8:], .6)
    m.roll("guitar", 36, [HEARTH[2], HEARTH[0]] * 2, (0, 1, 2, 3, 2, 1, None, None), .5, .55)
    m.tune("box", 36, lift(WHEEL, -5), .5, 24, .2, "far", stretch=2)


# =========================================================================== 4  the pass: a train in E minor that comes out of the tunnel in G
RAILS = [(0, 3, "E4"), (3, 1, "B4"), (4, 2, "A4"), (6, 1, "G4"), (7, 1, "F#4"), (8, 3, "G4"), (11, 1, "D5"), (12, 3, "B4"), (15, 1, "C5"), (16, 3, "D5"), (19, 1, "E5"), (20, 2, "D5"), (22, 1, "C5"), (23, 1, "B4"),
         (24, 2, "A4"), (26, 1, "B4"), (27, 1, "C5"), (28, 4, "B4"), (32, 3, "E5"), (35, 1, "F#5"), (36, 2, "G5"), (38, 1, "F#5"), (39, 1, "E5"), (40, 3, "D5"), (43, 1, "B4"), (44, 3, "G4"), (47, 1, "A4"),
         (48, 2, "B4"), (50, 1, "C5"), (51, 1, "D5"), (52, 2, "E5"), (54, 1, "D5"), (55, 1, "C5"), (56, 3, "B4"), (59, 1, "F#4"), (60, 4, "G4")]
TIES = bars("E2 | B2 E3 G3, D3 | F#3 A3 D4, C3 | E3 G3 C4, G2 | D3 G3 B3, G2 | D3 G3 B3, C3 | E3 G3 C4, A2 | E3 A3 C4, B2 | F#3 B3 D#4, "
            "C3 | E3 G3 C4, E3 | G3 B3 E4, G2 | D3 G3 B3, E3 | G3 B3 E4, G2 | D3 G3 B3, A2 | E3 A3 C4, D3 | F#3 A3 C4, G2 | D3 G3 B3")
_RIDE = "The Midnight Express Through the Pines"


def _wheels(m, first, cs, x=1.0, step=.5):
    """Low strings that run like wheels over the joints of the track: long, short, short."""
    for i, c in enumerate(cs):
        for k in range(int(4 / step)):
            strong = k % 4 == 0
            p = c[0] + (12 if k % 4 == 3 else 7 if k % 4 == 2 and any((q - c[0]) % 12 == 7 for q in c) else 0)
            m.play(synth.solo, p, (first + i) * 4 + k * step, step * .8, (.42 if strong else .27) * x, .85, -.3 if k % 2 else -.1, "hall", body=synth.CELLO, bright=.5, attack=.02, release=.08, cents=4)


def _joints(m, first, count, x=1.0):
    for i in range(count):
        for b, v in ((0, .5), (.5, .25), (.75, .3), (1, .7), (1.5, .25), (2, .45), (2.5, .25), (2.75, .3), (3, .75), (3.5, .35)):
            m.play(brush, 60, (first + i) * 4 + b, .4, v * .42 * x, .8, .3, "hall")


def _whistle(m, beat, x=1.0, bus="far", pan=-.5):
    """Three pipes and a little steam, a long way off: a long call, a short one, and a longer one that sinks."""
    for at_, long, by in ((0, 1.8, 0), (2.1, .6, 0), (2.9, 3.0, 0)):
        for p in ("E5", "G5", "B5"):
            m.play(synth.organ, midi(p) + by, beat + at_, long, .13 * x, .9, pan, bus, ranks=(1, 2), kind="flute", attack=.12, release=.5, wind=.5, lean=14)


@at("toy_train_alpine_pass", _RIDE, None, 60, 4, 126, (2.6, .32, 5.6), air=(.012, 300, 1900))
def _(m):
    _whistle(m, 0)
    m.hold("strings", 0, [TIES[0], TIES[2]], .5, long=2)
    _wheels(m, 2, [TIES[0]] * 2, .6)
    _joints(m, 2, 54, .8)
    _wheels(m, 4, TIES, .85)
    m.low("bass", 4, TIES, .7)
    m.tune("horn", 4, part(RAILS, 0, 32), 1.0, 0, -.1, "hall")
    m.roll("celesta", 4, TIES[:8], (None, 2, None, 4, None, 3, None, 5), .5, .6, 12, pan=.35)
    m.hold("strings", 8, TIES[4:], .7)
    m.tune("violin", 12, part(RAILS, 32, 64), 1.0, 0, .1)
    m.tune("strings", 12, part(RAILS, 32, 64), .8, 0, .1, attack=.15, release=.5, bright=.55)
    m.roll("celesta", 12, TIES[8:], (3, 4, 5, 4, 3, 4, 5, 6), .5, .5, 12, pan=.35)
    m.pulse("sleigh", 4, 16, ((0, .5), (1, .3), (2, .5), (3, .3)), .7, .5, "far")
    # over the trestle: nothing underneath, only bells
    m.hold("high", 20, [TIES[0], TIES[2]], .9, 12, long=2)
    m.roll("celesta", 20, TIES[:4], (0, 1, 2, 3, 4, 3, 2, 1), .5, .7, 12, bus="far")
    m.note("bell", midi("E5"), 80, 4, .7)
    m.note("bell", midi("B4"), 88, 4, .7)
    _whistle(m, 84, .8, pan=.4)
    # and the valley opens
    _wheels(m, 24, TIES, 1.0)
    m.low("bass", 24, TIES, .9, ((0, 0), (2, 5)))
    m.tune("horn", 24, RAILS, 1.0, 0, -.2, "hall")
    m.tune("strings", 24, RAILS, 1.15, 12, .1, attack=.12, release=.4, bright=.6)
    m.hold("strings", 24, TIES, .8)
    m.roll("celesta", 24, TIES, (3, 4, 5, 4, 3, 4, 5, 6), .5, .5, 12, pan=.4)
    m.tune("glock", 32, part(RAILS, 32, 64), .7, 12, .4)
    m.pulse("drum", 24, 16, ((0, .8), (2, .5)), .5, 0, pitch=45, decay=.5, skin=.2)
    m.pulse("sleigh", 24, 16, ((0, .6), (1, .4), (2, .6), (3, .4)), .9, .5, "far")
    for i in (24, 28, 32, 36):
        m.note("bell", TIES[i - 24][1] + 24, i * 4, 3, .6, .4)
    # away between the trees
    _wheels(m, 40, TIES[8:] + TIES[8:12], .7)
    m.tune("horn", 40, part(RAILS, 48, 64), .7, 0, -.3, "far")
    m.tune("clarinet", 44, part(RAILS, 32, 48), .7, -12, .15)
    m.hold("soft", 40, TIES[8:] + TIES[8:12], .9)
    m.roll("celesta", 44, TIES[12:] + TIES[8:12], (None, 2, None, 4, None, 3, None, 5), .5, .5, 12, pan=.35, bus="far")
    _wheels(m, 52, [TIES[0]] * 4, .45)
    _whistle(m, 212, .7)
    m.tune("celesta", 54, lift(WHEEL, -5), .5, 12, .2, "far", stretch=2)


@at("toy_train_alpine_pass", _RIDE, "morning", 28, 4, 112, (2.6, .28, 5.6), air=(.012, 380, 2400))
def _(m):
    m.hold("high", 0, [TIES[12], TIES[8]], .9, 12, long=2)
    _whistle(m, 5, .7)
    _joints(m, 4, 18, .5)
    _wheels(m, 4, TIES[8:] + TIES[8:], .6)
    m.tune("flute", 4, part(RAILS, 32, 64), .8, 0, .25)
    m.roll("celesta", 4, TIES[8:], (None, 2, None, 4, None, 3, None, 5), .5, .5, 12, pan=-.3)
    m.tune("horn", 12, part(RAILS, 32, 64), .85, 0, -.1)
    m.hold("strings", 12, TIES[8:], .75)
    m.tune("flute", 16, part(RAILS, 48, 64), .5, 12, .3, "far")
    m.hold("strings", 20, [TIES[15], TIES[8], TIES[14], TIES[15]], .7)
    m.roll("harp", 20, [TIES[15], TIES[8], TIES[14], TIES[15]], (0, 1, 2, 3, 4, 5, None, None), .5, .7)
    m.hold("high", 24, [TIES[8], TIES[15]], .8, 12, long=2)
    m.tune("glock", 24, lift(WHEEL, -5), .5, 24, .3, stretch=1.5)


@at("toy_train_alpine_pass", _RIDE, "day", 52, 4, 120, (2.4, .3, 5.0), air=(.010, 380, 2300))
def _(m):
    home = TIES[8:] + TIES[8:]
    m.roll("harp", 0, TIES[8:12], (0, 1, 2, 3, 4, 3, 2, 1), .5, .8)
    _joints(m, 2, 46, .65)
    _wheels(m, 4, home, .7)
    m.tune("flute", 4, part(RAILS, 32, 64), .95, 0, .25)
    m.hits("pizz", 4, home, (1, 3), .6)
    m.tune("fiddle", 12, part(RAILS, 32, 64), .75, 0, -.1)
    m.tune("flute", 12, part(RAILS, 32, 64), .5, 12, .35)
    m.hold("strings", 12, TIES[8:], .65)
    m.roll("celesta", 12, TIES[8:], (3, 4, 5, 4, 3, 4, 5, 6), .5, .45, 12, pan=.35)
    m.roll("harp", 20, TIES[4:8], (0, 1, 2, 3, 4, 3, 2, 1), .5, .8)
    m.tune("clarinet", 20, part(RAILS, 16, 32), .8, 0, -.15)
    _whistle(m, 86, .6)
    _wheels(m, 24, TIES[8:] + TIES[8:], .85)
    m.low("bass", 24, home, .8, ((0, 0), (2, 5)))
    m.tune("horn", 24, part(RAILS, 32, 64), .95, 0, -.15, "hall")
    m.tune("strings", 32, part(RAILS, 32, 64), 1.1, 12, .1, attack=.12, release=.4, bright=.6)
    m.tune("horn", 32, part(RAILS, 32, 64), .7, 0, -.2)
    m.hold("strings", 24, home, .7)
    m.pulse("sleigh", 24, 16, ((0, .5), (1, .3), (2, .5), (3, .3)), .8, .5, "far")
    m.roll("harp", 40, TIES[8:] + [TIES[15]] * 2, (0, 1, 2, 3, 4, 3, 2, 1), .5, .7)
    m.tune("flute", 40, part(RAILS, 48, 64), .7, 0, .25)
    m.tune("glock", 45, lift(WHEEL, -5), .5, 24, .3, stretch=1.5)
    m.hold("soft", 40, TIES[8:], .8)
    _whistle(m, 192, .6, pan=.5)


@at("toy_train_alpine_pass", _RIDE, "evening", 28, 4, 92, (2.8, .4, 6.0), air=(.012, 280, 1600))
def _(m):
    m.hold("soft", 0, TIES[12:], .9)
    _whistle(m, 2, .6, pan=.5)
    _wheels(m, 4, TIES[8:] + TIES[:8], .45)
    m.tune("clarinet", 4, part(RAILS, 32, 64), .85, -12, -.1)
    m.hold("strings", 4, TIES[8:], .6)
    m.tune("horn", 12, part(RAILS, 0, 32), .6, 0, 0, "far")
    m.tune("cello", 12, part(RAILS, 0, 32), .7, -12, -.15)
    m.hold("soft", 12, TIES[:8], .9)
    m.roll("celesta", 8, TIES[12:] + TIES[:8], (None, None, 4, None, 3, None, 2, None), .5, .45, 12, pan=.35, bus="far")
    m.hold("soft", 20, TIES[12:] + [TIES[2], TIES[3]], .8)
    m.roll("harp", 20, TIES[12:] + [TIES[2], TIES[3]], (5, 4, 3, 2, 1, 0, None, None), .5, .6)
    m.tune("glock", 24, lift(WHEEL, -5), .4, 24, .3, stretch=2)


# =========================================================================== 5  the badlands: D, with the seventh left low
MESA = [(0, 2, "D4"), (2, 1, "A4"), (3, 1, "G4"), (4, 3, "F#4"), (7, 1, "E4"), (8, 2, "D4"), (10, 1, "E4"), (11, 1, "F#4"), (12, 4, "A4"), (16, 2, "B4"), (18, 1, "D5"), (19, 1, "C5"), (20, 3, "A4"), (23, 1, "G4"),
        (24, 2, "F#4"), (26, 1, "G4"), (27, 1, "E4"), (28, 4, "D4"), (32, 2, "F#5"), (34, 1, "E5"), (35, 1, "D5"), (36, 3, "E5"), (39, 1, "C5"), (40, 2, "D5"), (42, 1, "B4"), (43, 1, "G4"), (44, 4, "A4"),
        (48, 2, "B4"), (50, 1, "C5"), (51, 1, "D5"), (52, 2, "E5"), (54, 1, "D5"), (55, 1, "A4"), (56, 2, "C5"), (58, 1, "B4"), (59, 1, "G4"), (60, 4, "A4")]
SANDS = bars("D3 | F#3 A3 D4, D3 | A3 D4 F#4, G2 | D3 G3 B3, A2 | E3 A3 C#4, G2 | D3 G3 B3, A2 | E3 A3 C4, D3 | F#3 A3 D4, D3 | F#3 A3 D4, "
             "B2 | F#3 B3 D4, C3 | E3 G3 C4, G2 | D3 G3 B3, D3 | F#3 A3 D4, G2 | D3 G3 B3, A2 | E3 A3 C4, C3 | E3 G3 C4, D3 | F#3 A3 D4")
_AMBER, _TWELVE = "Amber Canyons of the Solstice", (0, 2, 1, 3, 2, 4, 3, 1)


def _twelve(m, first, cs, x=1.0, order=_TWELVE, step=.5):
    """A guitar with twelve strings: every note has its octave a hair behind it."""
    m.roll("guitar", first, cs, order, step, .95 * x, 0, ring=4, pan=-.2)
    m.roll("dulcimer", first, cs, order, step, .32 * x, 12, ring=3, pan=.05)


@at("praline_caramel_badlands", _AMBER, None, 48, 4, 92, (2.2, .35, 5.6), air=(.012, 260, 1500))
def _(m):
    _twelve(m, 0, SANDS[:4])
    chimes(m, 8, True)
    _twelve(m, 4, SANDS)
    m.low("bass", 4, SANDS, .8)
    m.tune("horn", 4, part(MESA, 0, 32), 1.0, 0, 0, "far")
    m.tune("oboe", 12, part(MESA, 32, 64), .9, 0, .2)
    m.hold("strings", 8, SANDS[4:], .7)
    m.roll("marimba", 12, SANDS[8:], (0, None, None, 1, None, None, 2, None), .5, .7)
    m.pulse("shaker", 8, 32, ((0, .5), (1, .3), (1.5, .3), (2, .5), (3, .3), (3.5, .35)), .45, .45)
    # mandolin alone on a rock
    m.tune("dulcimer", 20, part(MESA, 16, 32), .8, 12, .2)
    _twelve(m, 20, SANDS[4:8], .8)
    chimes(m, 94)
    # the whole canyon
    _twelve(m, 24, SANDS, .9)
    m.low("bass", 24, SANDS, 1, ((0, 0), (2, 5)))
    m.tune("strings", 24, MESA, 1.2, 12, .1, attack=.3, release=.6, bright=.55)
    m.tune("horn", 24, MESA, 1.0, 0, -.1, "hall")
    m.hold("strings", 24, SANDS, .85)
    m.hold("horn", 32, SANDS[8:], .55, 0, (1, 2))
    m.roll("marimba", 24, SANDS, (0, None, None, 1, None, None, 2, None), .5, .7)
    m.pulse("drum", 24, 16, ((0, .8), (1.5, .35), (2, .5)), .45, 0, pitch=48, decay=.5, skin=.2)
    for i in (28, 32, 36):
        chimes(m, i * 4 - 2)
    _twelve(m, 40, SANDS[:4] + SANDS[12:], .8)
    m.low("bass", 40, SANDS[:4] + SANDS[12:], .7)
    m.tune("oboe", 40, part(MESA, 0, 16), .7, 0, .2, "far")
    m.tune("dulcimer", 45, lift(WHEEL, 2), .5, 0, .3, stretch=1.5)
    m.hold("soft", 40, SANDS[:4] + SANDS[12:], .8)


@at("praline_caramel_badlands", _AMBER, "morning", 26, 4, 88, (2.3, .3, 5.6), air=(.012, 300, 1900))
def _(m):
    m.hold("high", 0, [SANDS[0], SANDS[2]], .9, 12, long=2)
    _twelve(m, 1, SANDS[1:4], .7, (0, None, 1, None, 2, None, 3, None))
    m.tune("horn", 4, part(MESA, 0, 32), .8, 0, -.1, "far")
    _twelve(m, 4, SANDS, .85)
    m.low("bass", 4, SANDS, .7)
    m.hold("strings", 8, SANDS[4:], .7)
    m.tune("oboe", 12, part(MESA, 32, 64), .85, 0, .2)
    m.tune("strings", 16, part(MESA, 48, 64), .7, 0, 0, attack=.4, release=.8)
    _twelve(m, 20, [SANDS[4], SANDS[2], SANDS[3], SANDS[0]], .7)
    m.hold("high", 20, [SANDS[2], SANDS[0]], .9, 12, long=3)
    chimes(m, 88)


@at("praline_caramel_badlands", _AMBER, "evening", 26, 4, 76, (2.4, .42, 6.0), air=(.012, 230, 1300))
def _(m):
    _twelve(m, 0, SANDS[12:], .8)
    m.hold("soft", 0, SANDS[12:], .7)
    m.tune("cello", 4, part(MESA, 32, 64), .85, -12, -.1)
    _twelve(m, 4, SANDS[8:] + SANDS[:8], .75, (0, None, 2, 1, None, 3, 2, None))
    m.low("bass", 4, SANDS[8:] + SANDS[:8], .7)
    m.hold("strings", 4, SANDS[8:], .6)
    m.tune("dulcimer", 12, part(MESA, 0, 32), .75, 0, .2)
    m.hold("soft", 12, SANDS[:8], .9)
    m.tune("horn", 16, part(MESA, 16, 32), .5, 0, 0, "far")
    _twelve(m, 20, SANDS[6:8] + SANDS[2:4], .6, (3, None, 2, None, 1, None, 0, None))
    m.hold("soft", 20, SANDS[6:8] + SANDS[2:4], .7)
    chimes(m, 92, True, .8)


@at("praline_caramel_badlands", _AMBER, "night", 40, 4, 66, (3.0, .4, 6.8), air=(.015, 220, 1200))
def _(m):
    low = [SANDS[5] if i in (3,) else c for i, c in enumerate(SANDS[:8])]                # A minor instead of A: the cold side of the tune
    m.hold("pad", 0, [SANDS[0], SANDS[2]], .7, long=2)
    _twelve(m, 0, SANDS[:4], .5, (0, None, None, 1, None, None, 2, None))
    m.tune("dulcimer", 4, part(MESA, 0, 32), .8, 0, .15)
    _twelve(m, 4, low, .6, (0, None, 1, None, 2, None, None, None))
    m.tune("oboe", 12, part(MESA, 32, 64), .65, 0, .3, "far")
    _twelve(m, 12, SANDS[8:], .6, (0, None, 1, None, 2, None, 1, None))
    m.hold("soft", 12, SANDS[8:], .8)
    m.low("cello", 12, SANDS[8:], .4)
    m.stars("glass", 4, SANDS, .4, .5, 12)
    m.hold("hum", 20, low, .55, 0, (1, 2))
    m.tune("cello", 20, part(MESA, 0, 32), .7, -12, -.1)
    m.roll("harp", 20, low, (0, None, 2, None, 1, None, 3, None), .5, .6)
    m.tune("guitar", 28, part(MESA, 48, 64), .85, 0, 0)
    _twelve(m, 28, SANDS[12:], .55, (0, None, 1, None, 2, None, None, None))
    m.hold("soft", 28, SANDS[12:] + SANDS[:4], .8)
    _twelve(m, 32, SANDS[:4] + [SANDS[4], SANDS[2], SANDS[0], SANDS[0]], .5, (0, None, None, 1, None, None, 2, None))
    m.tune("dulcimer", 35, lift(WHEEL, 2), .45, 0, .3, "far", stretch=2)


# =========================================================================== 6  the springs: A major, quick, cold and clear
MINT = [(0, .5, "E5"), (.5, .5, "A5"), (1, 1, "G#5"), (2, .5, "E5"), (2.5, .5, "F#5"), (3, 1, "C#5"), (4, 1.5, "D5"), (5.5, .5, "E5"), (6, 2, "F#5"), (8, .5, "E5"), (8.5, .5, "A5"), (9, 1, "B5"), (10, .5, "G#5"), (10.5, .5, "A5"), (11, 1, "E5"),
        (12, 3.5, "F#5"), (16, 1, "D5"), (17, .5, "E5"), (17.5, .5, "F#5"), (18, 1, "A5"), (19, 1, "F#5"), (20, 1.5, "E5"), (21.5, .5, "C#5"), (22, 2, "E5"), (24, 1, "F#5"), (25, .5, "E5"), (25.5, .5, "D5"), (26, 1, "E5"), (27, 1, "B4"), (28, 4, "A4")]
VENTS = bars("A2 | E3 A3 C#4, D3 | F#3 A3 D4, C#3 | E3 G#3 B3, D3 | F#3 A3 C#4, B2 | F#3 A3 D4, A2 | E3 A3 C#4, E3 | G#3 B3 D4, A2 | E3 A3 C#4")
DEEP = bars("F#2 | C#3 F#3 A3, D3 | F#3 A3 D4, B2 | F#3 B3 D4, C#3 | E3 G#3 C#4, F#2 | C#3 F#3 A3, D3 | F#3 A3 D4, E3 | F#3 B3 E4, E3 | G#3 B3 E4")      # what goes on underground
_ERUPT, _SPARK = "Eruption of the Mint Springs", (0, 1, 2, 3, 4, 5, 4, 2)


def _burst(m, beat, c, x=1.0):
    """Up it goes, and comes down as ice."""
    m.play(steam, 60, beat - 1.5, 5.0, .55 * x, .8, 0, "hall", attack=.30, tone=2600, wide=1.6)
    run(m, "harp", beat - 1, c, .1, 1.0 * x, octaves=3)
    run(m, "glock", beat, c, .17, 1.2 * x, True, 3)
    m.note("flute", c[-1] + 12, beat, 2.5, .7 * x, .2)


@at("peppermint_geyser_springs", _ERUPT, None, 66, 4, 132, (2.4, .22, 5.0), air=(.010, 420, 3000))
def _(m):
    m.roll("glass", 0, VENTS[:4], _SPARK, .5, .8, 12, ring=1.6, whole=False)
    m.roll("vibes", 2, VENTS[2:4], _SPARK, .5, .6, 12, pan=.3)
    for turn, first in ((0, 4), (1, 12)):
        m.roll("glass", first, VENTS, _SPARK, .5, .6, 12, ring=1.6)
        for k, b in enumerate((0, .5, 1.5, 2, 3, 3.5)):
            m.hits("fiddle", first, VENTS, (b,), .34 if k % 3 else .5, 0, .25, .3 if k % 2 else -.2)
        m.low("bass", first, VENTS, .85, ((0, 0), (1.5, 0), (3, 5)))
        m.tune("flute" if turn == 0 else "violin", first, MINT, 1.0, 0, .2 if turn == 0 else -.1)
        m.pulse("tick", first, 8, ((0, .7), (1, .5), (1.5, .4), (2, .7), (3, .5), (3.5, .5)), .3, .4)
    m.tune("glock", 12, MINT, .5, 12, .4)
    m.hold("strings", 12, VENTS, .55)
    # underground: it gathers
    m.low("sub", 20, DEEP, 1.0)
    m.hold("strings", 20, DEEP, .7)
    m.roll("marimba", 20, DEEP, (0, None, 1, None, 2, None, 1, None), .5, .8, 0)
    m.tune("clarinet", 20, lift(WHEEL, -3), .8, 0, -.2, stretch=2)
    m.tune("clarinet", 24, lift(WHEEL, 0), .9, 0, -.2, stretch=2)
    m.pulse("drum", 20, 6, ((0, .6), (2, .4)), .45, 0, pitch=43, decay=.5, skin=.1)
    m.pulse("drum", 26, 2, tuple((k * .5, .35 + .05 * k) for k in range(8)), .55, 0, pitch=50, decay=.25, skin=.4)
    m.play(steam, 60, 100, 12, .5, .8, 0, "hall", attack=.9, tone=1800, wide=1.5)
    # and there it is
    for turn, first in ((0, 28), (1, 36)):
        _burst(m, first * 4, VENTS[0])
        m.roll("glass", first, VENTS, _SPARK, .5, .7, 12, ring=1.6)
        m.roll("vibes", first, VENTS, (3, 4, 5, 6, 7, 6, 5, 4), .5, .45, 0, pan=.35)
        for k, b in enumerate((0, .5, 1.5, 2, 3, 3.5)):
            m.hits("strings", first, VENTS, (b,), .55 if k % 3 else .8, 0, .25, .2 if k % 2 else -.2)
        m.low("bass", first, VENTS, 1.0, ((0, 0), (1.5, 0), (2, 5), (3.5, 0)))
        m.tune("violin", first, MINT, 1.0, 0, 0)
        m.tune("flute", first, MINT, .7, 12 if turn else 0, .3)
        m.pulse("drum", first, 8, ((0, .8), (1.5, .4), (2, .6), (3.5, .4)), .5, 0, pitch=50, decay=.3, skin=.3)
        m.pulse("sleigh", first, 8, ((0, .5), (1, .4), (2, .5), (3, .4)), .8, .5, "far")
    m.tune("horn", 36, [(0, 4, "A3"), (4, 4, "D4"), (8, 4, "E4"), (12, 4, "F#4"), (16, 4, "D4"), (20, 4, "E4"), (24, 4, "D4"), (28, 4, "C#4")], .8, 0, -.2, "hall")
    # drops
    _burst(m, 176, VENTS[1], .6)
    drops = [VENTS[1], VENTS[0], VENTS[1], VENTS[0]] + DEEP[4:] + VENTS[4:] + VENTS[:4]
    m.roll("glass", 44, drops, (0, None, 2, None, 4, None, 1, None), .5, .6, 12, ring=3)
    m.stars("glock", 44, drops, 1.5, .9)
    m.hold("soft", 44, drops, .7)
    m.tune("flute", 52, part(MINT, 16, 32), .6, 0, .3, "far")
    m.tune("vibes", 56, part(MINT, 0, 16), .6, 0, -.2)
    m.low("harp", 48, drops[4:], .6)


@at("peppermint_geyser_springs", _ERUPT, "morning", 32, 4, 120, (2.4, .2, 5.0), air=(.010, 480, 3400))
def _(m):
    m.hold("high", 0, [VENTS[0], VENTS[1]], .9, 12, long=2)
    m.roll("glass", 1, VENTS[1:4], (0, None, 2, None, 4, None, 5, None), .5, .7, 12)
    m.roll("harp", 4, VENTS + VENTS, _SPARK, .5, .65)
    m.low("bass", 4, VENTS + VENTS, .65, ((0, 0), (3, 5)))
    m.tune("flute", 4, MINT, .9, 0, .2)
    m.tune("vibes", 12, MINT, .8, 0, -.2)
    m.tune("flute", 16, part(MINT, 16, 32), .5, 12, .3, "far")
    m.hold("strings", 12, VENTS, .65)
    _burst(m, 80, VENTS[0], .7)
    m.hold("strings", 20, [VENTS[0], VENTS[1], VENTS[4], VENTS[6]], .8)
    m.roll("harp", 20, [VENTS[0], VENTS[1], VENTS[4], VENTS[6]], _SPARK, .5, .7)
    m.tune("glock", 24, lift(WHEEL, -3), .6, 12, .3, stretch=2)
    m.hold("high", 24, [VENTS[0], VENTS[1], VENTS[0]], .8, 12, long=2)
    m.stars("glock", 24, VENTS[:4], .8, .8)


@at("peppermint_geyser_springs", _ERUPT, "evening", 28, 4, 100, (2.7, .32, 5.8), air=(.011, 380, 2200))
def _(m):
    m.hold("soft", 0, DEEP[4:], .8)
    m.roll("vibes", 0, DEEP[4:], (0, None, 2, None, 1, None, 3, None), .5, .7, 12)
    m.tune("clarinet", 4, MINT, .85, -12, -.1)
    m.roll("harp", 4, VENTS, (0, None, 1, 2, None, 3, 2, None), .5, .7)
    m.low("harp", 4, VENTS + DEEP, .8)
    m.hold("soft", 12, DEEP, .9)
    m.tune("flute", 12, part(MINT, 16, 32), .6, 0, .3, "far")
    m.tune("vibes", 16, part(MINT, 16, 32), .7, 0, .1)
    _burst(m, 80, VENTS[1], .4)
    m.hold("strings", 20, [VENTS[1], VENTS[0], VENTS[1], VENTS[0]], .6)
    m.stars("glock", 20, [VENTS[1], VENTS[0]] * 3, 1.2, .8)
    m.roll("harp", 20, [VENTS[1], VENTS[0]] * 3, (5, 4, 3, 2, 1, 0, None, None), .5, .55)
    m.tune("glass", 23, lift(WHEEL, -3), .8, 12, .2, stretch=2)


@at("peppermint_geyser_springs", _ERUPT, "night", 44, 4, 84, (3.2, .3, 6.8), air=(.013, 340, 2000))
def _(m):
    m.hold("pad", 0, [DEEP[0], DEEP[1]], .8, long=2)
    m.stars("glass", 0, DEEP[:4], 1.5, .7, 12)
    m.roll("glass", 4, DEEP + VENTS, (0, None, 2, None, None, 1, None, 3), .5, .65, 12, ring=4)
    m.low("sub", 4, DEEP + VENTS, .8)
    m.tune("vibes", 4, [(x[0], x[1], x[2]) for x in lift(MINT, -12)], .8, 0, .1)
    m.hold("soft", 12, VENTS, .7)
    m.tune("flute", 12, MINT, .5, 0, .3, "far")
    for beat, c in ((78, DEEP[0]), (142, VENTS[0])):
        _burst(m, beat, c, .45)
    m.stars("glock", 19, [DEEP[0]] * 3, 2, .8)
    m.hold("ooh", 22, DEEP, .6)
    m.roll("harp", 22, DEEP, (0, None, 2, None, 1, None, 3, None), .5, .55)
    m.tune("vibes", 24, lift(WHEEL, -3), .6, 0, -.2, stretch=2)
    m.tune("clarinet", 30, part(MINT, 16, 32), .6, -12, -.1)
    m.hold("soft", 30, VENTS[4:], .8)
    m.low("harp", 30, VENTS[4:], .7)
    m.stars("glock", 35, [VENTS[0], VENTS[1], VENTS[0], VENTS[1]], 1.5, .7)
    m.hold("pad", 34, [VENTS[0], VENTS[1], DEEP[0], DEEP[1], DEEP[0]], .7, long=2)


# =========================================================================== 7  the glade: E major, and hardly any time at all
GRACE = [(0, 3, "G#4"), (3, 1, "B4"), (4, 4, "E5"), (8, 2, "D#5"), (10, 2, "C#5"), (12, 4, "B4"), (16, 3, "A4"), (19, 1, "B4"), (20, 2, "C#5"), (22, 2, "E5"), (24, 3, "F#5"), (27, 1, "E5"), (28, 4, "D#5"),
         (32, 3, "G#5"), (35, 1, "F#5"), (36, 4, "E5"), (40, 2, "C#5"), (42, 2, "E5"), (44, 4, "B4"), (48, 3, "C#5"), (51, 1, "B4"), (52, 2, "A4"), (54, 2, "G#4"), (56, 4, "F#4"), (60, 4, "E4")]
SKY = bars("E3 | B3 D#4 G#4, C#3 | G#3 B3 E4, A2 | E3 G#3 C#4, B2 | F#3 B3 E4, F#2 | C#3 A3 E4, A2 | E3 A3 C#4, B2 | F#3 A3 E4, B2 | F#3 B3 D#4, "
           "C#3 | G#3 B3 E4, A2 | E3 G#3 C#4, F#2 | C#3 E3 A3, G#2 | D#3 B3 F#4, A2 | E3 G#3 C#4, F#2 | C#3 A3 E4, B2 | F#3 A3 E4, E2 | B2 G#3 B3")
_TOUCH = "Where the Sky Touches Snow"


@at("heaven_touched_solstice_glade", _TOUCH, None, 38, 4, 60, (3.6, .28, 7.0), (.65, .65), air=(.008, 400, 2200))
def _(m):
    m.hold("ooh", 0, SKY[:4], .8)
    m.stars("bell", 0, SKY[:4], .6, .5, 12)
    m.roll("celesta", 2, SKY[2:4], (0, None, 1, None, 2, None, 3, None), .5, .6, 12, bus="far")
    m.tune("violin", 4, part(GRACE, 0, 32), .85, 0, .1)
    m.hold("strings", 4, SKY[:8], .8, attack=1.4, release=2.0)
    m.roll("harp", 4, SKY[:8], (0, 1, 2, 3, 4, 5, 4, 2), .5, .7)
    m.low("cello", 4, SKY[:8], .4)
    m.hold("choir", 8, SKY[4:8], .5)
    # the light comes down
    m.tune("choir", 12, part(GRACE, 32, 64), .9, 0, 0)
    m.tune("strings", 12, part(GRACE, 32, 64), 1.0, 0, .1, attack=.6, release=1.0)
    m.hold("choir", 12, SKY[8:], .8)
    m.hold("strings", 12, SKY[8:], .9, attack=1.0, release=1.8)
    m.hold("horn", 12, SKY[8:], .6, 0, (1, 2))
    m.roll("harp", 12, SKY[8:], (0, 1, 2, 3, 4, 5, 6, 7), .5, .9)
    m.low("sub", 12, SKY[8:], .7)
    m.low("cello", 12, SKY[8:], .5)
    m.roll("celesta", 12, SKY[8:], (None, 5, None, 4, None, 3, None, 5), .5, .5, 12, pan=.35, bus="far")
    for i in (12, 14, 16, 18):
        m.note("bell", SKY[i - 4][2] + 24, i * 4, 4, .55, .3)
    # once more, by one voice, and it stays there
    m.tune("felt", 20, part(GRACE, 0, 32), .8, 0, .1)
    m.hold("soft", 20, SKY[:8], .9)
    m.hold("ooh", 20, SKY[:8], .5, 12, (1, 2))
    m.low("harp", 20, SKY[:8], .7)
    m.tune("cello", 28, part(GRACE, 32, 64), .7, -12, -.1)
    m.hold("soft", 28, SKY[8:], 1.0)
    m.hold("choir", 28, SKY[8:], .5)
    m.roll("harp", 28, SKY[8:], (0, None, 2, None, 4, None, 3, None), .5, .7)
    m.tune("celesta", 34, lift(WHEEL, -8), .45, 12, .3, "far", stretch=2)
    m.hold("ooh", 36, [SKY[2], SKY[0]], .7)
    m.stars("bell", 34, [SKY[0]] * 4, .8, .5, 12)


@at("heaven_touched_solstice_glade", _TOUCH, "morning", 17, 4, 63, (3.4, .24, 6.6), (.62, .68), air=(.008, 460, 2800))
def _(m):
    m.hold("high", 0, [SKY[0], SKY[2]], .9, 12, long=2)
    m.roll("harp", 1, SKY[1:4], (0, 1, 2, 3, 4, 5, None, None), .5, .6)
    m.tune("flute", 4, part(GRACE, 0, 32), .8, 0, .15)
    m.hold("strings", 4, SKY[:8], .75, attack=1.2, release=1.8)
    m.roll("harp", 4, SKY[:8], (0, 1, 2, 3, 4, 5, 4, 2), .5, .65)
    m.hold("choir", 8, SKY[4:8], .55)
    m.tune("violin", 8, part(GRACE, 16, 32), .5, 0, -.1)
    m.hold("choir", 12, [SKY[8], SKY[9], SKY[15]], .6)
    m.hold("strings", 12, [SKY[8], SKY[9], SKY[15]], .7)
    m.roll("celesta", 12, [SKY[8], SKY[9], SKY[15], SKY[15]], (0, None, 2, None, 4, None, 5, None), .5, .55, 12, bus="far")
    m.stars("bell", 12, [SKY[8], SKY[9], SKY[0], SKY[0]], .8, .5, 12)


@at("heaven_touched_solstice_glade", _TOUCH, "evening", 17, 4, 58, (3.6, .32, 7.2), (.65, .65), air=(.009, 360, 1900))
def _(m):
    m.hold("soft", 0, SKY[4:7], .9)
    m.roll("harp", 0, SKY[4:7], (5, None, 4, None, 2, None, 1, None), .5, .6)
    m.tune("cello", 3, part(GRACE, 32, 64), .8, -12, -.1)
    m.hold("soft", 3, SKY[8:], .9)
    m.hold("ooh", 3, SKY[8:], .55)
    m.roll("harp", 3, SKY[8:], (0, None, 2, None, 4, None, 3, None), .5, .65)
    m.tune("celesta", 7, part(GRACE, 48, 64), .5, 12, .3, "far")
    m.hold("choir", 11, [SKY[2], SKY[1], SKY[2], SKY[15]], .6)
    m.hold("strings", 11, [SKY[2], SKY[1], SKY[2], SKY[15]], .6, attack=1.4)
    m.tune("felt", 11, part(GRACE, 0, 8), .6, 0, .1)
    m.stars("bell", 11, [SKY[2], SKY[1], SKY[2], SKY[0]], .8, .5, 12)


@at("heaven_touched_solstice_glade", _TOUCH, "night", 32, 4, 56, (4.0, .3, 7.6), (.68, .6), air=(.010, 340, 1800))
def _(m):
    m.hold("ooh", 0, SKY[:4], .8)
    m.hold("pad", 0, [SKY[0], SKY[2]], .7, long=2)
    m.stars("glass", 0, SKY[:4], .8, .5, 12)
    m.tune("felt", 4, part(GRACE, 0, 32), .8, 0, .05)
    m.hold("soft", 4, SKY[:8], .8)
    m.low("harp", 4, SKY[:8], .6)
    m.tune("choir", 12, part(GRACE, 32, 64), .7, 0, 0)
    m.hold("ooh", 12, SKY[8:], .8)
    m.hold("soft", 12, SKY[8:], .9)
    m.roll("harp", 12, SKY[8:], (0, None, 1, None, 2, None, 4, None), .5, .6)
    m.low("sub", 12, SKY[8:], .6)
    m.stars("bell", 12, SKY[8:], .5, .5, 12)
    m.tune("box", 20, part(GRACE, 0, 32), .55, 12, .2, "far")
    m.hold("glass", 20, SKY[:8], .6)
    m.hold("hum", 20, SKY[:8], .5, 0, (1, 2))
    m.hold("ooh", 28, [SKY[2], SKY[13], SKY[14], SKY[15]], .7)
    m.hold("soft", 28, [SKY[2], SKY[13], SKY[14], SKY[15]], .7)
    m.tune("felt", 28, part(GRACE, 48, 64), .5, 0, .1, "far")


# =========================================================================== 8  the cloud reefs: A flat, three-four, nothing touches the ground
DRIFT = [(0, 2, "Eb5"), (2, 1, "C5"), (3, 3, "Bb4"), (6, 1, "C5"), (7, 1, "Eb5"), (8, 1, "F5"), (9, 3, "Eb5"), (12, 2, "Ab5"), (14, 1, "G5"), (15, 2, "Eb5"), (17, 1, "C5"), (18, 1, "Db5"), (19, 1, "C5"), (20, 1, "Ab4"), (21, 3, "Bb4"),
         (24, 2, "C5"), (26, 1, "Db5"), (27, 2, "Eb5"), (29, 1, "G5"), (30, 2, "F5"), (32, 1, "D5"), (33, 3, "Eb5"), (36, 1, "F5"), (37, 1, "Eb5"), (38, 1, "C5"), (39, 2, "Db5"), (41, 1, "Bb4"), (42, 1, "C5"), (43, 1, "Bb4"), (44, 1, "G4"), (45, 3, "Ab4")]
SUGAR = bars("Ab2 | Eb3 G3 C4, G2 | Eb3 Bb3 Eb4, F2 | C3 Ab3 Eb4, Eb3 | G3 Bb3 Eb4, Db3 | F3 Ab3 C4, C3 | G3 Bb3 Eb4, Db3 | F3 Ab3 Db4, Eb3 | G3 Bb3 Db4, "
             "F2 | C3 Ab3 C4, C3 | G3 Bb3 Eb4, Bb2 | F3 Ab3 D4, Eb3 | G3 Bb3 Eb4, Db3 | F3 Ab3 C4, Bb2 | F3 Ab3 Db4, Eb3 | G3 Bb3 Db4, Ab2 | Eb3 Ab3 C4")
_SPUN, _FLOAT = "Archipelago of Spun Sugar", (0, 1, 2, 3, 4, 5)


@at("spun_sugar_cloud_reefs", _SPUN, None, 70, 3, 116, (3.0, .2, 6.2), (.6, .7), air=(.012, 380, 2400))
def _(m):
    m.hold("pad", 0, [SUGAR[0], SUGAR[4]], .8, long=2)
    m.roll("celesta", 0, SUGAR[:4], (0, 1, 2, 3, 4, 5), .5, .75, 12, bus="far")
    chimes(m, 9)
    m.roll("harp", 4, SUGAR, _FLOAT, .5, .8, 0)
    m.low("harp", 4, SUGAR, .8)
    m.tune("flute", 4, DRIFT, .95, 0, .25)
    m.hold("pad", 4, SUGAR[::2], .7, long=2)
    m.roll("celesta", 12, SUGAR[8:], (None, 5, 4, None, 3, None), .5, .55, 12, pan=-.3, bus="far")
    m.hold("pad", 20, SUGAR[::2], .7, long=2)
    m.roll("harp", 20, SUGAR, _FLOAT, .5, .85)
    m.low("cello", 20, SUGAR, .4)
    m.tune("violin", 20, DRIFT, 1.0, 0, -.1)
    m.hold("strings", 24, SUGAR[4:], .7)
    m.tune("flute", 28, part(DRIFT, 24, 48), .55, 12, .35)
    m.stars("glock", 20, SUGAR, 1, .9)
    # between two islands: only air
    m.hold("high", 36, [SUGAR[4], SUGAR[0]], .9, 12, long=3)
    m.roll("celesta", 36, [SUGAR[4], SUGAR[5], SUGAR[6], SUGAR[0], SUGAR[1], SUGAR[2]], (5, 4, 3, 2, 1, 0), .5, .65, 12, bus="far")
    chimes(m, 108)
    chimes(m, 118, True)
    # and up again, everybody
    m.roll("harp", 42, SUGAR, _FLOAT, .5, .9)
    m.roll("celesta", 42, SUGAR, (3, 4, 5, 6, 5, 4), .5, .5, 12, pan=.35, bus="far")
    m.tune("violin", 42, DRIFT, .9, 0, -.1)
    m.tune("strings", 42, DRIFT, 1.0, 0, .1, attack=.3, release=.7)
    m.tune("flute", 42, DRIFT, .6, 12, .3)
    m.hold("strings", 42, SUGAR, .9)
    m.hold("ooh", 50, SUGAR[8:], .6)
    m.low("bass", 42, SUGAR, .8, ((0, 0), (2, 5)))
    m.pulse("sleigh", 42, 16, ((0, .5),), .8, .5, "far")
    m.roll("celesta", 58, SUGAR[12:] + SUGAR[:4] + SUGAR[12:], (0, 1, 2, 3, 4, 5), .5, .6, 12, bus="far")
    m.hold("pad", 58, (SUGAR[12:] + SUGAR[:4] + SUGAR[12:])[::2], .7, long=2)
    m.tune("flute", 58, part(DRIFT, 36, 48), .6, 0, .3, "far")
    m.tune("violin", 62, part(DRIFT, 0, 12), .55, 0, -.2, "far")
    m.tune("glock", 66, lift(WHEEL, -4), .5, 12, .3, stretch=1.5)


@at("spun_sugar_cloud_reefs", _SPUN, "morning", 36, 3, 112, (2.9, .18, 6.0), (.6, .7), air=(.012, 440, 3000))
def _(m):
    m.hold("high", 0, [SUGAR[0], SUGAR[4]], .9, 12, long=2)
    m.roll("celesta", 1, SUGAR[1:4], (0, None, 2, None, 4, None), .5, .7, 12, bus="far")
    m.tune("flute", 4, part(DRIFT, 0, 24), .85, 0, .2)
    m.roll("harp", 4, SUGAR, _FLOAT, .5, .75)
    m.low("harp", 4, SUGAR, .7)
    m.tune("violin", 12, part(DRIFT, 24, 48), .85, 0, -.1)
    m.hold("strings", 12, SUGAR[8:], .65)
    m.stars("glock", 8, SUGAR[4:], .9, .8)
    m.tune("flute", 20, part(DRIFT, 0, 24), .75, 12, .25)
    m.roll("harp", 20, SUGAR[:8], _FLOAT, .5, .75)
    m.hold("strings", 20, SUGAR[:8], .75)
    m.hold("high", 28, [SUGAR[4], SUGAR[0]], .9, 12, long=4)
    m.roll("celesta", 28, SUGAR[4:8] + [SUGAR[0]] * 3, (0, 1, 2, 3, 4, 5), .5, .5, 12, bus="far")
    chimes(m, 98)


@at("spun_sugar_cloud_reefs", _SPUN, "evening", 34, 3, 92, (3.2, .28, 6.6), (.62, .68), air=(.013, 340, 2000))
def _(m):
    m.hold("pad", 0, [SUGAR[12], SUGAR[14]], .8, long=2)
    m.roll("harp", 0, SUGAR[12:], (5, 4, 3, 2, 1, 0), .5, .65)
    m.tune("violin", 4, part(DRIFT, 24, 48), .8, -12, -.1)
    m.roll("harp", 4, SUGAR[8:], (0, None, 2, None, 1, None), .5, .7)
    m.hold("soft", 4, SUGAR[8:], .8)
    m.low("harp", 4, SUGAR[8:] + SUGAR, .7)
    m.tune("celesta", 12, part(DRIFT, 0, 24), .7, 0, .2)
    m.hold("pad", 12, SUGAR[:8:2], .7, long=2)
    m.tune("flute", 20, part(DRIFT, 24, 48), .65, 0, .3, "far")
    m.tune("cello", 20, part(DRIFT, 24, 48), .5, -12, -.2)
    m.hold("soft", 20, SUGAR[8:], .9)
    m.roll("celesta", 20, SUGAR[8:], (None, 4, None, 3, None, 2), .5, .45, 12, bus="far")
    m.hold("pad", 28, [SUGAR[4], SUGAR[0], SUGAR[0]], .7, long=2)
    m.roll("harp", 28, [SUGAR[4], SUGAR[4], SUGAR[0], SUGAR[0]], (5, None, 3, None, 1, None), .5, .5, 12)
    chimes(m, 88, True, .8)


@at("spun_sugar_cloud_reefs", _SPUN, "night", 54, 3, 78, (3.6, .28, 7.4), (.66, .62), air=(.015, 320, 1800))
def _(m):
    m.hold("pad", 0, [SUGAR[0], SUGAR[4]], .9, long=2)
    m.stars("glass", 0, SUGAR[:4], 1, .6, 12)
    m.tune("celesta", 4, DRIFT, .8, 0, .1)
    m.hold("pad", 4, SUGAR[::2], .8, long=2)
    m.low("harp", 4, SUGAR, .6)
    m.roll("harp", 4, SUGAR, (None, None, 1, None, 2, None), .5, .5)
    m.hold("ooh", 20, SUGAR, .55)
    m.tune("violin", 20, DRIFT, .6, 0, -.1, "far")
    m.roll("harp", 20, SUGAR, (0, None, 2, None, 4, None), .5, .55)
    m.hold("soft", 28, SUGAR[8:], .8)
    m.low("sub", 20, SUGAR, .5)
    m.stars("glock", 20, SUGAR, .7, .7)
    m.hold("pad", 36, [SUGAR[4], SUGAR[0], SUGAR[4], SUGAR[0]], .8, long=2)
    m.roll("celesta", 36, [SUGAR[4], SUGAR[4], SUGAR[0], SUGAR[0]] * 2, (5, None, 3, None, 1, None), .5, .55, 12, bus="far")
    m.tune("box", 44, part(DRIFT, 24, 48), .55, 12, .2, "far")
    m.hold("soft", 44, SUGAR[8:], .7)
    m.low("harp", 44, SUGAR[8:], .5)
    m.tune("glock", 51, lift(WHEEL, -4), .4, 12, .3, stretch=1.5)


# =========================================================================== 9  the cotton candy orchard: D major, five beats to the bar, a waltz that was built a little crooked
SPIN = [(0, 1, "A4"), (1, .5, "F#4"), (1.5, .5, "A4"), (2, 1, "D5"), (3, 1, "E5"), (4, 1, "F#5"), (5, 1.5, "D5"), (6.5, .5, "E5"), (7, 1, "F#5"), (8, 1, "B4"), (9, 1, "D5"),
        (10, 1, "B4"), (11, .5, "A4"), (11.5, .5, "B4"), (12, 1, "D5"), (13, 1, "F#5"), (14, 1, "G5"), (15, 3, "E5"), (18, 1, "C#5"), (19, 1, "A4"),
        (20, 1, "A4"), (21, .5, "F#4"), (21.5, .5, "A4"), (22, 1, "D5"), (23, 1, "F#5"), (24, 1, "A5"), (25, 1.5, "G#5"), (26.5, .5, "F#5"), (27, 1, "E5"), (28, 1, "D5"), (29, 1, "B4"),
        (30, 2, "Bb4"), (32, 1, "D5"), (33, 1, "E5"), (34, 1, "G5"), (35, 2, "F#5"), (37, 1, "E5"), (38, 2, "C#5"),
        (40, 1, "D5"), (41, 1, "B4"), (42, 1, "D5"), (43, 2, "G5"), (45, 1, "F#5"), (46, 1, "C#5"), (47, 1, "E5"), (48, 2, "A4"),
        (50, 1, "G4"), (51, .5, "B4"), (51.5, .5, "D5"), (52, 1, "E5"), (53, 1, "G5"), (54, 1, "F#5"), (55, 3, "E5"), (58, 1, "C#5"), (59, 1, "E5"),
        (60, 2, "F#5"), (62, 1, "E5"), (63, 1, "C#5"), (64, 1, "A#4"), (65, 2, "B4"), (67, 1, "D5"), (68, 2, "F#5"),
        (70, 1, "G5"), (71, .5, "F#5"), (71.5, .5, "E5"), (72, 1, "D5"), (73, 2, "Bb4"), (75, 1, "A4"), (76, .5, "F#4"), (76.5, .5, "A4"), (77, 3, "D5")]
FLOSS = bars("D3 | A3 D4 F#4, B2 | A3 D4 F#4, G2 | B3 D4 F#4, A2 | A3 C#4 E4, D3 | A3 D4 F#4, G#2 | B3 D4 E4, G2 | Bb3 D4 E4, A2 | G3 C#4 E4, "
             "G2 | B3 D4 F#4, F#2 | A3 C#4 E4, E2 | G3 B3 D4, A2 | G3 C#4 E4, A#2 | F#3 C#4 E4, B2 | F#3 B3 D4, Bb2 | G3 D4 E4, D3 | F#3 A3 D4")
# out along the thread and back, three beats and then two
_CLOUD, _WHIRL, _THIN, _STEP = "Wind Me a Cloud", (0, 1, 2, 3, 2, 1, 0, 2, 3, 2), (0, None, 1, None, 2, None, 3, None, 2, None), ((0, 0), (3, 5))


def _key(m, beat, turns=3, x=1.0, pan=.25):
    """Somebody winds the box: a handful of clicks, the hand takes a new hold, and the spring gets stiffer each time."""
    for k in range(turns):
        for j in range(7 - k):
            m.play(synth.tick, 60, beat + k * 1.9 + j * (.13 + .03 * k), .2, .10 * x * (1 - .06 * j), .6, pan, "hall", tone=1500 + 130 * k + 25 * j)


def _run_down(tune, beats, over):
    """A spring that is nearly done: what takes `beats` as written takes `over` more, and most of that at the end."""
    def late(b):
        return b + over * (b / beats) ** 3
    return [(late(b), late(b + d) - late(b), p) for b, d, p in tune]


@at("cotton_candy_orchard", _CLOUD, None, 56, 5, 128, (2.6, .24, 5.6), (.58, .72), air=(.009, 420, 2600))
def _(m):
    _key(m, .5)
    m.hold("glass", 1, [FLOSS[0]] * 3, .7)
    m.roll("box", 2, [FLOSS[0]] * 2, _THIN, .5, .7, 12)
    # the box alone, and somebody humming along on a glass
    m.tune("box", 4, SPIN, 1.0, 12, .15)
    m.low("harp", 4, FLOSS, .75, _STEP)
    m.roll("harp", 8, FLOSS[4:], _THIN, .5, .6)
    m.hold("glass", 8, FLOSS[4:], .55)
    m.stars("glock", 12, FLOSS[8:], .6, .7)
    # now the great one turns as well
    m.roll("harp", 20, FLOSS, _WHIRL, .5, .85)
    m.low("pizz", 20, FLOSS, .9, ((0, 0), (2, 5), (3, 0)))
    m.tune("flute", 20, SPIN, 1.0, 0, .2)
    m.hold("soft", 20, FLOSS, .7)
    m.roll("celesta", 20, FLOSS, (None, None, None, 5, 4, None, None, None, 4, 5), .5, .55, 12, pan=-.35, bus="far")
    m.tune("box", 28, part(SPIN, 40, 80), .6, 12, -.2, "far")
    m.tune("clarinet", 28, part(SPIN, 40, 80), .5, -12, -.3)
    m.pulse("shaker", 20, 16, ((0, .5), (2, .3), (3, .45)), .7, -.4, "far")
    run(m, "harp", 138, FLOSS[7], .1, .5)
    run(m, "harp", 178, FLOSS[15], .1, .5)
    # and the spring runs down
    m.tune("box", 36, _run_down(part(SPIN, 0, 20), 20, 11), .9, 12, .1)
    m.hold("glass", 36, [FLOSS[0], FLOSS[1], FLOSS[2], FLOSS[2], FLOSS[3], FLOSS[3]], .55)
    _key(m, 213.5)
    m.hold("glass", 42, [FLOSS[7]] * 2, .7)
    # it goes again, better than before
    m.tune("box", 44, part(SPIN, 40, 80), .95, 12, .15)
    m.tune("violin", 44, part(SPIN, 40, 80), .6, 0, -.2, "far")
    m.roll("harp", 44, FLOSS[8:], _WHIRL, .5, .8)
    m.low("harp", 44, FLOSS[8:], .75, _STEP)
    m.hold("soft", 44, FLOSS[8:], .75)
    m.roll("celesta", 52, [FLOSS[0], FLOSS[2], FLOSS[0], FLOSS[0]], _THIN, .5, .5, 12, bus="far")
    m.hold("glass", 52, [FLOSS[0], FLOSS[2], FLOSS[0], FLOSS[0]], .6)
    m.tune("glock", 54, lift(WHEEL, 2), .5, 12, .3, stretch=1.5)


@at("cotton_candy_orchard", _CLOUD, "morning", 28, 5, 122, (2.5, .2, 5.4), (.58, .72), air=(.010, 480, 3200))
def _(m):
    # the dew is still on it: everything is thin, and a little sticky
    m.hold("glass", 0, [FLOSS[0], FLOSS[2]], .7, 12, long=2)
    m.roll("celesta", 1, [FLOSS[0]] * 3, _THIN, .5, .6, 12, bus="far")
    m.tune("celesta", 4, part(SPIN, 0, 40), .75, 0, .1)
    m.roll("harp", 4, FLOSS[:8], _THIN, .5, .65)
    m.low("harp", 4, FLOSS, .65, _STEP)
    m.hold("glass", 8, FLOSS[4:8], .5)
    m.tune("flute", 12, part(SPIN, 40, 80), .85, 0, .25)
    m.roll("harp", 12, FLOSS[8:], _WHIRL, .5, .7)
    m.hold("soft", 12, FLOSS[8:], .6)
    m.stars("glock", 12, FLOSS[8:], .8, .7)
    m.tune("box", 20, part(SPIN, 0, 20), .7, 12, -.1)
    m.roll("harp", 20, FLOSS[:4], _THIN, .5, .6)
    m.hold("glass", 24, [FLOSS[2], FLOSS[7]], .6, long=2)
    _key(m, 131, 2, .8)


@at("cotton_candy_orchard", _CLOUD, "evening", 28, 5, 104, (2.8, .32, 6.0), (.62, .68), air=(.010, 340, 2000))
def _(m):
    # Old Dizzy is let go cold, and the threads settle
    m.hold("soft", 0, [FLOSS[8], FLOSS[15]], .7, long=2)
    m.roll("harp", 1, [FLOSS[8], FLOSS[15], FLOSS[15]], (3, None, 2, None, 1, None, 0, None, None, None), .5, .6)
    m.tune("clarinet", 4, part(SPIN, 0, 40), .7, -12, -.15)
    m.roll("harp", 4, FLOSS, _THIN, .5, .65)
    m.low("harp", 4, FLOSS, .7, _STEP)
    m.hold("soft", 4, FLOSS, .75)
    m.tune("violin", 12, part(SPIN, 40, 80), .75, 0, -.1)
    m.roll("celesta", 12, FLOSS[8:], (None, None, None, 4, None, None, 3, None, None, None), .5, .45, 12, bus="far")
    m.tune("box", 20, _run_down(part(SPIN, 0, 20), 20, 12), .75, 12, .15)
    m.hold("glass", 20, [FLOSS[0], FLOSS[1], FLOSS[2], FLOSS[2], FLOSS[3], FLOSS[3], FLOSS[0]], .6)


@at("cotton_candy_orchard", _CLOUD, "night", 42, 5, 84, (3.4, .3, 7.0), (.66, .62), air=(.013, 320, 1800))
def _(m):
    # nobody turns the handle: the wind does, now and then
    m.hold("pad", 0, [FLOSS[0], FLOSS[2]], .8, long=2)
    m.stars("glass", 0, [FLOSS[0], FLOSS[0], FLOSS[2], FLOSS[2]], 1, .55, 12)
    m.tune("glass", 4, part(SPIN, 0, 40), .95, 0, .05)
    m.hold("pad", 4, FLOSS[:8:2], .7, long=2)
    m.low("harp", 4, FLOSS, .6)
    m.roll("harp", 4, FLOSS, (None, None, 1, None, None, None, 2, None, None, None), .5, .5)
    m.tune("box", 12, part(SPIN, 40, 80), .6, 12, .2, "far")
    m.hold("ooh", 12, FLOSS[8:], .5)
    m.hold("soft", 12, FLOSS[8:], .6)
    m.stars("glock", 20, [FLOSS[0], FLOSS[2]], .8, .6)
    m.hold("pad", 20, [FLOSS[0], FLOSS[2]], .7, long=1)
    m.tune("felt", 22, part(SPIN, 0, 40), .7, 0, -.1)
    m.roll("harp", 22, FLOSS[:8], (0, None, None, 2, None, None, 1, None, None, None), .5, .55)
    m.hold("glass", 22, FLOSS[:8], .5)
    m.low("sub", 22, FLOSS[:8], .5)
    m.tune("box", 30, _run_down(part(SPIN, 40, 60), 20, 14), .5, 12, .15, "far")
    m.hold("pad", 30, [FLOSS[8], FLOSS[9], FLOSS[10], FLOSS[10], FLOSS[11], FLOSS[11], FLOSS[11]], .7)
    m.hold("glass", 38, [FLOSS[7], FLOSS[7], FLOSS[0], FLOSS[0]], .55)
    m.tune("glock", 40, lift(WHEEL, 2), .35, 12, .3, stretch=1.5)


# =========================================================================== the Works: the tune itself
FLOOR = bars("C3 | E3 G3 C4, C3 | E3 G3 A3, F2 | C3 F3 A3, G2 | D3 F3 B3, C3 | E3 G3 C4, F2 | C3 F3 A3, F2 | C3 F3 Ab3, C3 | E3 G3 C4")
# the other half: the conveyors go round a corner
BELTS = bars("A2 | E3 A3 C4, E3 | G3 B3 E4, F2 | C3 F3 A3, C3 | E3 G3 C4, D3 | F3 A3 D4, G2 | D3 F3 B3, Ab2 | Eb3 Ab3 C4, G2 | D3 F3 B3")
CORNER = [(0, .5, "A4"), (.5, .5, "C5"), (1, 1, "E5"), (2, 1, "C5"), (3, 1, "A4"), (4, .5, "G4"), (4.5, .5, "B4"), (5, 1, "E5"), (6, 2, "B4"), (8, .5, "A4"), (8.5, .5, "C5"), (9, 1, "F5"), (10, 1, "E5"), (11, 1, "C5"), (12, 3, "G4"), (15, 1, "E4"),
          (16, 1.5, "F4"), (17.5, .5, "A4"), (18, 1, "D5"), (19, 1, "F5"), (20, 1.5, "E5"), (21.5, .5, "D5"), (22, 1, "B4"), (23, 1, "G4"), (24, 1.5, "Eb5"), (25.5, .5, "C5"), (26, 1, "Ab4"), (27, 1, "C5"), (28, 2, "B4"), (30, .5, "D5"), (30.5, .5, "B4"), (31, 1, "G4")]
SWUNG, ROUND = swing(COCOA), swing(CORNER)
_SYMPHONY = "Symphony of Cocoa & Brass"


def _clockwork(m, first, count, x=1.0):
    """Ticks on every half beat, a cog that sticks once in two bars, and a valve that sighs when the bar is over."""
    m.pulse("tick", first, count, ((0, 1), (.62, .5), (1, .8), (1.62, .5), (2, 1), (2.62, .5), (3, .8), (3.62, .6)), .24 * x, .4)
    m.pulse("shaker", first, count, ((1, .8), (3, .9)), .5 * x, -.35, tone=5200, decay=.07)
    for i in range(1, count, 2):
        m.play(steam, 60, (first + i) * 4 + 2.6, 1.3, .30 * x, .8, -.45, "hall", attack=.2)


@at("confectionery_works", _SYMPHONY, None, 62, 4, 112, (1.9, .4, 4.2), (.48, .82), -20)
def _(m):
    _clockwork(m, 0, 60)
    m.low("bassoon", 0, FLOOR[:4], .8, ((0, 0), (1, 5), (2, 0), (3, 5)))
    m.hits("marimba", 2, FLOOR[2:4], (1, 3), .9, 12)
    # the night shift begins: bassoon and pizzicato
    m.tune("bassoon", 4, lift(SWUNG, -12), 1.05, 0, -.15)
    m.hits("pizz", 4, FLOOR, (1, 3), .9)
    m.low("bass", 4, FLOOR, 1, ((0, 0), (2, 5)))
    m.roll("celesta", 8, FLOOR[4:], (None, 3, None, 5, None, 4, None, 3), .5, .55, 12, pan=.35, bus="far")
    # the belts start: marimba, and the horns push
    m.tune("marimba", 12, SWUNG, 1.1, 12, .15)
    m.tune("clarinet", 12, SWUNG, .75, 0, -.2)
    m.hits("horn", 12, FLOOR, (0, 1.62, 2), .5, 0, .35, -.1, )
    m.low("bass", 12, FLOOR, 1, ((0, 0), (1, 5), (2, 0), (3, 5)))
    m.hits("pizz", 12, FLOOR, (1, 3), .8, 12)
    m.tune("flute", 20, ROUND, 1.0, 0, .25)
    m.tune("bassoon", 20, lift(ROUND, -24), .5, 0, -.25)
    m.hits("pizz", 20, BELTS, (0, 1, 2, 3), .7)
    m.low("bass", 20, BELTS, 1, ((0, 0), (2, 5)))
    m.roll("marimba", 20, BELTS, (0, 1, 2, 1, 3, 2, 1, 2), .5, .7, 0, ring=1.2, pan=-.3)
    # the great melody: every window is lit
    m.tune("strings", 28, COCOA, 1.3, 12, .05, attack=.14, release=.5, bright=.6)
    m.tune("violin", 28, COCOA, .7, 12, .1)
    m.hold("strings", 28, FLOOR, .9)
    m.hold("horn", 28, FLOOR, .7, 0, (1, 2))
    m.roll("harp", 28, FLOOR, (0, 1, 2, 3, 4, 5, 4, 2), .5, .8)
    m.low("bass", 28, FLOOR, 1.1, ((0, 0), (1.62, 0), (2, 5), (3.62, 0)))
    m.pulse("drum", 28, 16, ((0, .8), (2, .55)), .5, 0, pitch=46, decay=.4, skin=.25)
    m.tune("strings", 36, CORNER, 1.15, 0, .05, attack=.14, release=.5, bright=.6)
    m.tune("horn", 36, lift(CORNER, -12), .8, 0, -.15, "hall")
    m.tune("glock", 36, CORNER, .6, 12, .4)
    m.hold("strings", 36, BELTS, .8)
    m.low("bass", 36, BELTS, 1.1, ((0, 0), (2, 5)))
    m.roll("celesta", 36, BELTS, (3, 4, 5, 4, 3, 4, 5, 6), .5, .5, 12, pan=.35)
    chimes(m, 142)
    # once more with everything, a tone higher, as they all do before the whistle goes
    up2 = [[p + 2 for p in c] for c in FLOOR]
    m.tune("strings", 44, lift(COCOA, 2), 1.3, 12, .05, attack=.12, release=.5, bright=.65)
    m.tune("marimba", 44, lift(SWUNG, 2), .9, 12, .25)
    m.tune("horn", 44, lift(COCOA, -10), .95, 0, -.2, "hall")
    m.hold("strings", 44, up2, .9)
    m.low("bass", 44, up2, 1.1, ((0, 0), (1, 5), (2, 0), (3, 5)))
    m.hits("pizz", 44, up2, (1, 3), .9, 12)
    m.pulse("drum", 44, 8, ((0, .8), (1.62, .4), (2, .6), (3.62, .4)), .5, 0, pitch=46, decay=.4, skin=.25)
    m.pulse("sleigh", 44, 8, ((0, .5), (1, .4), (2, .5), (3, .4)), .8, .5, "far")
    # and somebody whistles it on the way home
    m.tune("flute", 53, part(SWUNG, 0, 16), .7, 0, .3)
    m.low("bassoon", 52, [FLOOR[0]] + FLOOR[:4], .7, ((0, 0), (1, 5), (2, 0), (3, 5)))
    m.hits("pizz", 53, FLOOR[:4], (1, 3), .7)
    m.tune("celesta", 57, part(SWUNG, 16, 32), .7, 12, .2, "far")
    m.low("bassoon", 57, FLOOR[4:], .6, ((0, 0), (2, 5)))


@at("confectionery_works_frozen", "Eight Minutes to Twelve", None, 44, 4, 72, (3.0, .25, 6.4), (.62, .68), -22, air=(.016, 200, 1500))
def _(m):
    low = {4: -1, 9: -1, 11: -1}                                                          # C minor: E, A and B go down
    cold = [(x[0], x[1], midi(x[2]) + low.get(int(midi(x[2])) % 12, 0)) for x in COCOA]
    ice = bars("C3 | Eb3 G3 C4, C3 | Eb3 G3 Ab3, F2 | C3 F3 Ab3, G2 | D3 F3 Bb3, C3 | Eb3 G3 C4, F2 | C3 F3 Ab3, Db3 | F3 Ab3 Db4, C3 | Eb3 G3 C4")
    deep = [[c[0] - 12, c[0] - 5] for c in ice]
    # the clock that stopped: it tries, and tries again
    for i in range(44):
        for b, v in ((0, 1), (1, .55), (2, .8)) if i % 4 != 3 else ((0, 1), (.5, .5)):
            m.play(synth.tick, 60, i * 4 + b, .4, .26 * v, .8, .4 if b % 2 else -.1, "far", tone=1900)
    m.hold("horn", 0, [ice[0], ice[0]], .55, -12, (0, 2), long=2, attack=2.0, release=2.5, bright=.15)
    tremble(m, 0, [ice[0]] * 4, .7)
    m.stars("glass", 0, [ice[0]] * 4, 1, .5, 12)
    for first in (4, 20, 32):
        tremble(m, first, ice, .9 if first != 20 else 1.1)
        for i, c in enumerate(deep):
            m.play(synth.horn, c[0] + 12, (first + i) * 4, 4.3, .26, .9, -.2, "far", attack=1.2, release=1.6, bright=.18, players=4)
            m.play(synth.sub, c[0] + 12, (first + i) * 4, 4.2, .24, .9, 0, "dry")
    m.tune("celesta", 4, cold, .75, 12, .15, "far")
    m.tune("bassoon", 12, part(cold, 0, 16), .55, -12, -.2, "far", stretch=2)
    tremble(m, 12, [ice[0], ice[0], ice[1], ice[1], ice[2], ice[2], ice[3], ice[3]], .6, pick=(1, 3), up=12)
    m.hold("sub", 12, [ice[0], ice[2]], .8, 0, (0,), long=4)
    m.tune("glass", 20, cold, 1.0, 12, -.1)
    m.tune("cello", 20, cold, .55, -12, .1)
    # something big walks about in there
    for beat in (50, 53, 57, 61, 116, 119, 123, 126.5):
        m.play(synth.drum, 38, beat, 1, .55, .9, -.1, "far", drop=.5, decay=.7, skin=.15)
        m.play(synth.shaker, 60, beat + .02, 1, .22, .7, .2, "far", tone=5200, decay=.12)
    m.hold("choir", 28, [ice[5], ice[6], ice[6], ice[0]], .4, 0, (1, 2))
    tremble(m, 28, [ice[5], ice[6], ice[6], ice[0]], 1.0, pick=(1, 2, 3))
    m.tune("celesta", 32, part(cold, 0, 24), .55, 12, .25, "far")
    m.hold("horn", 40, [ice[0], ice[0]], .45, -12, (0, 2), long=2, attack=2.0, release=2.5, bright=.15)
    tremble(m, 40, [ice[0]] * 4, .55)
    m.tune("glass", 41, [(x[0], x[1], x[2]) for x in lift(WHEEL, 0)][:3], .6, 12, .3, stretch=2)              # and stops before the last note
