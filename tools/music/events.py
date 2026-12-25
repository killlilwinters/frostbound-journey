"""Music that belongs to what happens and not to a land: the boss fights, a raid, the maze, the storm, the bazaar, the castle in the clouds and the open sea.

The Frost King's piece is KING (lands_old.py), Bram's waltz upside down. In its middle a music box plays eight bars of the waltz the right way up: that is what he heard
through the window on the night nobody asked him in. Then the storm closes over it.
"""
from __future__ import annotations

import numpy as np

import keeper
import shanty
from lands_new import UNDER, WALTZ, _whale, arc, broken, held, minor, part, rooms, up, weather
from lands_old import KING
from synth import (CELLO, VIOLIN, Mix, axis, bell, bump, celesta, choir, drum, felt, flute, glass, glock, horn, midi, music_box, notes, organ, pad, pluck, reed, shaker, shaped_noise, sleigh, solo,
                   strings, sub, tick, wind)

TAIKO = dict(drop=0.45, decay=0.5, skin=0.35)


def _motor(m, at, bars, chords, vel, step=0.5, low=True, bar=3):
    """Low strings that will not stand still."""
    for i in range(bars):
        ps = notes(chords[i % len(chords)])
        n = int(bar / step)
        for k in range(n):
            o = (0, 1, 0, 2, 0, 1, 0, 2)[k % 8]
            m.play(strings, ps[o] - (0 if low else -12), at + i * bar + k * step, step * 0.7, vel * (1.25 if k == 0 else 1.0 if k % 2 == 0 else 0.8), 0.9, -0.2 if k % 2 else 0.2, "hall", players=4, bright=0.6, attack=0.02, release=0.09)


# =========================================================================== the Frost King
def boss_frost_king():
    """The Unnamed Guest. D minor, a waltz at the speed of a snowstorm."""
    m = Mix(288, 156, 61)
    r = rooms(161, 2.6, 0.25, 5.0, 0.48, 0.85)
    weather(m, 0.018, low=300, high=2200, gusts=0.2)
    ground = ["D2 A2 F2", "G2 D3 Bb2", "A2 E3 C3", "F2 C3 A2", "G2 D3 Bb2", "F2 C3 A2", "E2 Bb2 G2", "D2 A2 F2"]
    above = ["D3 A3 F4", "D3 G3 Bb3", "C3 E3 A3", "C3 F3 A3", "D3 G3 Bb3", "C3 F3 A3", "Bb2 E3 G3", "A2 D3 F3"]

    def beat(at, bars, v, busy=False):
        for i in range(bars):
            t = at + i * 3
            m.play(drum, 38, t, 1, 0.85 * v, 0.95, 0, "hall", **TAIKO)
            for k in (1, 2):
                m.play(drum, 45, t + k, 1, 0.40 * v, 0.9, 0.25 if k == 1 else -0.25, "hall", drop=0.3, decay=0.28, skin=0.4)
            if busy:
                for k in (0.5, 1.5, 2.5, 2.75):
                    m.play(drum, 57, t + k, 1, 0.24 * v, 0.8, -0.5 if k < 2 else 0.5, "hall", drop=0.2, decay=0.14, skin=0.6)
            if i % 4 == 3:
                for k in range(6):
                    m.play(drum, 50 - k, t + 1.5 + k * 0.25, 1, (0.3 + 0.08 * k) * v, 0.9, -0.5 + 0.2 * k, "hall", **TAIKO)

    # he is there before he is seen
    m.play(bell, "D2", 0, 10, 0.8, 0.9, 0, "far", decay=8)
    _motor(m, 0, 8, ["D2 A2 F2"] * 4 + ["D2 Bb2 F2", "D2 Bb2 G2", "D2 A2 E2", "D2 A2 C#2"], 0.42)
    beat(12, 4, 0.7)
    # first statement: horns and low strings
    _motor(m, 24, 16, ground, 0.50)
    beat(24, 16, 0.85)
    m.line(horn, KING, 24, 0.78, 1.0, 0, "hall", -12, hold=0.95, attack=0.04, release=0.3, bright=0.75, players=4)
    m.line(horn, KING, 48, 0.82, 1.0, 0, "hall", -12, hold=0.95, attack=0.04, release=0.3, bright=0.8, players=4)
    m.line(strings, KING, 48, 0.62, 0.95, 0.1, "hall", 0, hold=0.98, bright=0.8, attack=0.05, release=0.25)
    for i in range(8, 16):
        m.play(choir, above[i % 8], 24 + i * 3, 1.2, 0.42, 0.9, 0, "far", vowel="a", attack=0.05, release=0.6)
    # second: everything at once
    _motor(m, 72, 16, ground, 0.55, step=0.5, low=False)
    beat(72, 16, 1.0, True)
    for i in range(16):
        m.play(organ, above[i % 8], 72 + i * 3, 2.8, 0.34, 0.9, 0, "hall", ranks=(0.5, 1, 2), kind="principal", attack=0.04, release=0.35, wind=0.05)
        m.play(choir, above[i % 8], 72 + i * 3, 2.7, 0.50, 0.9, 0, "far", vowel="a", attack=0.12, release=0.6, voices=6)
    for rep in (72, 96):
        m.line(horn, KING, rep, 0.88, 1.0, -0.1, "hall", -12, hold=0.95, attack=0.03, release=0.3, bright=0.9, players=4)
        m.line(strings, KING, rep, 0.72, 0.95, 0.1, "hall", 12, hold=0.98, bright=0.85, attack=0.04, release=0.25)
    run = "D5 E5 F5 A5 G5 F5 E5 F5 D5 C5 A4 C5".split()
    for i in range(8):
        for k in range(12):
            m.play(solo, midi(run[(k + i) % 12]) + (0 if i % 2 else 2 if k % 5 == 4 else 0), 96 + i * 3 + k * 0.25, 0.22, 0.30, 0.8, 0.45, "hall", body=VIOLIN, bright=0.8, attack=0.015, release=0.07, cents=4)
    # through the window
    m.play(bell, "D3", 120, 8, 0.4, 0.9, 0.2, "far", decay=7)
    m.play(strings, "D5 A5", 120, 24, 0.10, 0.8, 0, "far", bright=0.9, attack=3, release=3, players=5)
    m.line(music_box, part(WALTZ, 0, 24), 120, 0.50, 1.0, 0.1, "hall", 12, hold=1.6)
    for i, (b, c) in enumerate(UNDER[:8]):
        m.play(music_box, midi(b) + 24, 120 + i * 3, 2, 0.20, 0.9, -0.2)
        m.play(celesta, notes(c)[-1] + 12, 121 + i * 3, 1.5, 0.10, 0.8, 0.3, "far")
    m.line(solo, [(0, 6, "D4"), (6, 6, "C4"), (12, 6, "Bb3"), (18, 6, "A3")], 120, 0.34, 0.9, -0.2, "far", slur=True, body=CELLO, bright=0.35)
    # and the storm closes over it
    swell = ["D2 A2 F2", "D2 A2 F2", "Eb2 Bb2 G2", "Eb2 Bb2 G2", "E2 Bb2 G2", "F2 C3 A2", "G2 D3 Bb2", "A2 E3 C#3"]
    for i, c in enumerate(swell):
        v = 0.25 + 0.05 * i
        _motor(m, 144 + i * 3, 1, [c], v)
        m.play(choir, up(c, 12), 144 + i * 3, 3.1, v * 0.9, 0.9, 0, "far", vowel="o" if i < 4 else "a", attack=0.4, release=0.8)
        for k in range(6 if i > 3 else 3):
            m.play(drum, 41, 144 + i * 3 + k * (0.5 if i > 3 else 1), 1, v * (0.7 + 0.08 * k), 0.9, -0.3 + 0.1 * k, "hall", **TAIKO)
        m.play(horn, notes(c)[1], 144 + i * 3, 2.9, v, 0.9, 0, "hall", attack=0.3, release=0.4, bright=0.4 + 0.06 * i, players=3)
    # third: he and the waltz, one after the other, bar against bar
    wide = minor(WALTZ)
    low = ["D2 A2 F2", "E2 Bb2 G2", "F2 D3 A2", "A2 E3 C#3", "G2 D3 Bb2", "F2 D3 A2", "A2 G2 E2", "D2 A2 F2"]
    hold_ = ["D3 F3 A3 D4", "E3 G3 Bb3 D4", "F3 A3 D4", "E3 A3 C#4", "D3 G3 Bb3", "D3 F3 A3", "E3 G3 C#4", "D3 F3 A3"]
    beat(168, 24, 1.05, True)
    for turn, (tune, bass, chord) in enumerate(((KING, ground, above), (part(wide, 0, 24), low, hold_), (KING, ground, above))):
        at = 168 + turn * 24
        _motor(m, at, 8, bass, 0.56)
        for i in range(8):
            m.play(organ, chord[i], at + i * 3, 2.8, 0.36, 0.9, 0, "hall", ranks=(0.5, 1, 2), kind="principal", attack=0.04, release=0.35, wind=0.05)
            m.play(choir, chord[i], at + i * 3, 2.7, 0.50, 0.9, 0, "far", vowel="a", attack=0.1, release=0.6, voices=6)
        m.line(horn, tune, at, 0.88, 1.0, -0.1, "hall", -12, hold=0.95, attack=0.03, release=0.3, bright=0.9, players=4)
        m.line(strings, tune, at, 0.74, 0.95, 0.1, "hall", 12, hold=0.98, bright=0.85, attack=0.04, release=0.25)
        if turn != 1:
            m.line(glock, tune, at, 0.22, 0.8, 0.4, "hall", 24)
    # what stays is the motor
    _motor(m, 240, 16, ["D2 A2 F2", "D2 A2 F2", "D2 Bb2 G2", "D2 A2 C#2"], 0.46)
    beat(240, 12, 0.75)
    held(m, horn, ["D3 A3", "D3 Bb3", "D3 A3", "C#3 A3"], 240, 6, 0.55, 0.9, "far", attack=0.3, release=0.8, bright=0.5, players=3)
    m.play(choir, "D3 A3 D4", 264, 12, 0.34, 0.9, 0, "far", vowel="o", attack=2, release=5)
    return m, r, -16.5


# =========================================================================== everything else with a name of its own
def boss_beast():
    """Winter Bares Its Teeth. C minor, four-four, all fists."""
    m = Mix(192, 132, 62)
    r = rooms(162, 1.9, 0.35, 4.0, 0.4, 0.9)
    riff = [(0, .5, "C2"), (.5, .5, "C2"), (1.5, .5, "Eb2"), (2, .5, "C2"), (2.75, .25, "F#2"), (3, .5, "G2"), (3.5, .5, "Eb2")]
    late = [(0, .5, "Ab1"), (.5, .5, "Ab1"), (1.5, .5, "C2"), (2, .5, "Ab1"), (2.75, .25, "D2"), (3, .5, "Eb2"), (3.5, .5, "B1")]
    chords = ["C3 G3 C4 Eb4", "C3 G3 C4 Eb4", "Ab2 Eb3 C4 Eb4", "G2 D3 B3 D4"]
    call = [(0, 1.5, "C4"), (1.5, .5, "D4"), (2, 1, "Eb4"), (3, 1, "G4"), (4, 3, "F#4"), (7, 1, "Eb4"), (8, 1.5, "C4"), (9.5, .5, "Eb4"), (10, 2, "Ab4"), (12, 2, "G4"), (14, 1, "F4"), (15, 1, "D4")]
    for bar in range(48):
        at, sect = bar * 4, bar // 8
        v = (0.62, 0.85, 1.0, 0.55, 1.0, 0.8)[sect]
        for x in (late if bar % 4 in (2, 3) else riff):
            m.play(strings, x[2], at + x[0], x[1] * 0.8, 0.72 * v, 0.95, -0.15, "hall", players=5, bright=0.7, attack=0.015, release=0.08)
            m.play(horn, midi(x[2]) + 12, at + x[0], x[1] * 0.7, 0.46 * v, 0.9, 0.2, "hall", attack=0.02, release=0.1, bright=0.6, players=2)
        if sect != 3 or bar % 2 == 0:
            for k, x in ((0, 1.0), (1.5, 0.6), (2, 0.8), (3, 0.9), (3.5, 0.5)):
                m.play(drum, 36, at + k, 1, 0.85 * v * x, 0.95, 0, "hall", **TAIKO)
            for k in range(8):
                m.play(drum, 60, at + k * 0.5, 1, (0.26 if k % 2 else 0.14) * v, 0.8, 0.45 if k % 4 < 2 else -0.45, "hall", drop=0.15, decay=0.11, skin=0.7)
        if sect in (1, 2, 4):
            m.play(choir, chords[bar % 4], at, 0.7, 0.46 * v, 0.9, 0, "far", vowel="a", attack=0.03, release=0.6)
            m.play(strings, up(chords[bar % 4], 12), at, 3.8, 0.24 * v, 0.9, 0, "hall", bright=0.6, attack=0.2, release=0.5)
    for at, v, octave in ((32, 0.75, 0), (48, 0.8, 0), (64, 0.85, 0), (80, 0.9, 0), (128, 0.9, 0), (144, 0.95, 0)):
        m.line(horn, call, at, v, 1.0, 0, "hall", octave, hold=0.94, attack=0.03, release=0.25, bright=0.85, players=4)
        if at in (64, 80, 128, 144):
            m.line(strings, call, at, v * 0.75, 0.95, 0.15, "hall", 12, hold=0.98, bright=0.8, attack=0.04, release=0.2)
    for i in range(8):                                                                                 # it circles
        m.play(solo, ("G4", "Ab4", "G4", "F#4")[i % 4], 96 + i * 4, 3.6, 0.34, 0.9, 0.3, "far", body=VIOLIN, bright=0.6, attack=0.4, release=0.5)
        m.play(solo, ("C4", "C4", "Bb3", "C4")[i % 4], 96 + i * 4, 3.6, 0.30, 0.9, -0.3, "far", body=CELLO, bright=0.6, attack=0.4, release=0.5)
    for k in range(16):
        m.play(drum, 48 - k // 3, 124 + k * 0.25, 1, 0.25 + 0.04 * k, 0.9, -0.6 + 0.08 * k, "hall", **TAIKO)
    return m, r, -17


# =========================================================================== raid
def raid():
    """Drums on the Ridge. E phrygian. Hide and wood, horns made of horn, and a step that comes nearer."""
    m = Mix(192, 118, 63)
    r = rooms(163, 1.8, 0.4, 4.5, 0.42, 0.88)
    pattern = ((0, 1.0, 38), (0.75, 0.45, 45), (1, 0.7, 45), (1.75, 0.4, 50), (2, 0.9, 38), (2.5, 0.5, 45), (3, 0.75, 45), (3.5, 0.45, 50), (3.75, 0.5, 50))
    drone = ["E2 B2", "E2 B2", "F2 C3", "E2 B2", "G2 D3", "F2 C3", "D2 A2", "E2 B2"]
    song = [(0, 3, "E3"), (3, 1, "F3"), (4, 2, "G3"), (6, 2, "F3"), (8, 3, "A3"), (11, 1, "G3"), (12, 4, "E3"), (16, 3, "B3"), (19, 1, "A3"), (20, 2, "G3"), (22, 2, "A3"), (24, 2, "F3"), (26, 2, "D3"), (28, 4, "E3")]
    for bar in range(48):
        at = bar * 4
        v = (0.55, 0.8, 0.95, 0.65, 1.0, 0.8)[bar // 8]
        for k, x, p in pattern:
            if v > 0.6 or k in (0, 2, 3):
                m.play(drum, p, at + k, 1, 0.80 * v * x, 0.95, {38: 0, 45: -0.35, 50: 0.4}[p], "hall", **TAIKO)
        if bar % 2 == 0:
            m.play(shaker, 70, at + 1, 1, 0.22 * v, 0.7, 0.5, "far", tone=3200, decay=0.16)                       # chains
        if bar >= 4:
            for k in (0, 1.5, 3):
                m.play(strings, drone[bar % 8], at + k, 0.9, 0.42 * v, 0.9, -0.2, "hall", players=4, bright=0.45, attack=0.03, release=0.15)
        if bar % 8 == 7:
            for k in range(8):
                m.play(drum, 45, at + 2 + k * 0.25, 1, 0.3 + 0.07 * k, 0.9, -0.4 + 0.1 * k, "hall", **TAIKO)
    for at, c, long in ((0, "E2 B2", 6), (8, "E2 B2 E3", 7), (96, "E2 B2", 7), (104, "F2 C3", 7), (112, "D2 A2", 7), (120, "E2 B2 E3", 7)):
        m.play(horn, c, at, long, 0.72, 0.95, 0, "far", attack=0.25, release=1.2, bright=0.7, players=3)
    for at, v in ((32, 0.7), (64, 0.8), (128, 0.85), (160, 0.7)):
        m.line(horn, song, at, v, 0.95, 0.05, "hall", 0, hold=0.94, attack=0.05, release=0.3, bright=0.6, players=4)
        if at in (64, 128):
            m.line(choir, song, at, v * 0.6, 0.95, 0, "far", 0, hold=1.0, vowel="o", attack=0.08, release=0.5, voices=8)
            m.line(solo, song, at, 0.40, 0.8, 0.35, "hall", 24, slur=True, body=VIOLIN, bright=0.65, attack=0.06)
    return m, r, -18


# =========================================================================== labyrinth
def labyrinth():
    """The Walls Have Moved. Nothing that could be hummed. A heart, a drip, a chord that is a semitone wide, and somebody else's footsteps."""
    m = Mix(120, 60, 64)
    r = rooms(164, 4.0, 0.3, 8.0, 0.7, 0.55, 1.05, 0.08)
    weather(m, 0.030, low=140, high=620, gusts=0.08, whistle=0.015)
    for i, c in enumerate(("C2 F#2", "C2 G2 Db3", "B1 F2", "C2 F#2 G2", "Bb1 E2", "C2 G2 Ab2", "B1 F2 F#2", "C2 F#2")):
        m.play(pad, c, i * 15, 15, 0.36, 0.8, 0, "far", attack=5, release=6, bright=0.18, sweep=0.35)
        m.play(sub, notes(c)[0] - 12 if notes(c)[0] > 35 else notes(c)[0], i * 15 + 1, 12, 0.42, 0.85, 0, "dry", attack=4, release=5)
    for b in range(0, 120, 2):
        v = 0.34 * arc(b / 120, 0.6, 0.35)
        m.play(drum, 40, b, 1, v, 0.95, 0, "hall", drop=0.3, decay=0.5, skin=0.05)
        m.play(drum, 40, b + 0.36, 1, v * 0.6, 0.95, 0, "hall", drop=0.3, decay=0.45, skin=0.04)
    for at, c, long in ((10, "B4 C5", 9), (27, "F#5 G5", 8), (44, "E4 F4 B4", 10), (63, "C5 Db5", 9), (79, "G5 Ab5 D6", 9), (98, "B4 C5 F#5", 10)):
        m.play(glass, c, at, long, 0.26, 0.8, 0.2, "far", attack=4, release=4)
        for k in range(int(long * 4)):
            m.play(strings, notes(c)[k % 2] + 12, at + k * 0.25, 0.2, 0.09 * np.sin((k + 1) / (long * 4 + 1) * np.pi), 0.8, 0.5 if k % 2 else -0.5, "far", players=2, bright=0.9, attack=0.03, release=0.1)
    for k in range(34):
        m.play(tick, 60, m.rng.uniform(0, 119), 0.1, m.rng.uniform(0.10, 0.28), 0.8, m.rng.uniform(-0.9, 0.9), "far", tone=m.rng.uniform(900, 1700))
    for start, pan in ((18, -0.7), (52, 0.7), (87, -0.6)):                                              # six steps, and none after them
        for k in range(6):
            m.play(drum, 52, start + k * 0.72, 1, 0.16 + 0.03 * k, 0.9, pan * (1 - k / 7), "far", drop=0.2, decay=0.12, skin=0.9)
    for at, p in ((5, "F#5"), (33, "C6"), (57, "G5"), (74, "C#6"), (108, "F5")):
        m.play(celesta, p, at, 3, 0.22, 0.8, 0.4, "far")
        m.play(celesta, midi(p) - 6, at + 0.4, 3, 0.14, 0.8, -0.4, "far")
    for at, a, b, long in ((36, 70, 58, 5), (92, 62, 74, 5)):
        _whale(m, at, a, b, long, 0.4, 0.1)
    return m, r, -23


# =========================================================================== storm
def whiteout():
    """Whiteout. Lies over the music of the land when a blizzard blows at night: low strings, voices half a step apart, a harmonic like ice on a wire."""
    m = Mix(80, 60, 65)
    r = rooms(165, 4.0, 0.3, 8.0, 0.7, 0.5, 1.05, 0.1)
    for i, c in enumerate(("D2 A2 E3", "Eb2 Bb2 D3", "D2 A2 F3", "C2 G2 Eb3", "D2 A2 E3")):
        m.play(pad, c, i * 16, 16, 0.38, 0.8, 0, "far", attack=5, release=6, bright=0.25, sweep=0.6)
        m.play(strings, notes(c)[:2], i * 16, 16, 0.34, 0.9, 0, "hall", bright=0.3, attack=3, release=4)
        m.play(sub, notes(c)[0], i * 16, 14, 0.40, 0.85, 0, "dry", attack=3, release=4)
    for at, c, v, vowel in ((4, "D4 Eb4", 0.26, "u"), (18, "A3 Bb3 D4", 0.32, "o"), (33, "D4 E4 F4", 0.34, "o"), (50, "C4 Db4 G4", 0.32, "u"), (64, "D4 Eb4 A4", 0.28, "u")):
        m.play(choir, c, at, 9, v, 0.9, 0, "far", vowel=vowel, attack=3.5, release=4.5, voices=8)
    for at, p, long in ((9, "A6", 7), (27, "Bb6", 6), (43, "E7", 6), (58, "A6", 8)):
        m.play(solo, p, at, long, 0.10, 0.8, 0.4, "far", body=VIOLIN, bright=0.9, attack=2.5, release=3, cents=5)
    for b in range(0, 80, 8):
        m.play(drum, 36, b, 1, 0.40, 0.95, 0, "far", drop=0.3, decay=1.2, skin=0.05)
    return m, r, -23


# =========================================================================== bazaar
def bazaar():
    """Lanterns at the Bazaar. D mixolydian, two in a bar. Fiddle, squeeze-box, a drum with bells on it, and nobody quite sober enough for the last note."""
    m = Mix(256, 132, 66)
    r = rooms(166, 0.9, 0.5, 2.2, 0.26, 0.95)
    A = ["D", "D", "C", "G", "D", "D", "C", "D"]
    B = ["G", "D", "C", "G", "G", "D", "Am", "A"]
    shape = {"D": ("D3", "A3 D4 F#4"), "C": ("C3", "G3 C4 E4"), "G": ("G2", "G3 B3 D4"), "Am": ("A2", "A3 C4 E4"), "A": ("A2", "A3 C#4 E4")}
    reel = [(0, 1, "D5"), (1, .5, "A4"), (1.5, .5, "B4"), (2, 1, "D5"), (3, 1, "E5"), (4, 1, "F#5"), (5, .5, "E5"), (5.5, .5, "D5"), (6, 1, "B4"), (7, 1, "A4"), (8, 1, "G4"), (9, .5, "A4"), (9.5, .5, "B4"), (10, 1, "C5"), (11, 1, "E5"), (12, 1, "D5"), (13, .5, "C5"), (13.5, .5, "B4"), (14, 2, "G4"),
            (16, 1, "D5"), (17, .5, "A4"), (17.5, .5, "B4"), (18, 1, "D5"), (19, 1, "E5"), (20, 1, "F#5"), (21, .5, "G5"), (21.5, .5, "F#5"), (22, 1, "E5"), (23, 1, "D5"), (24, 1, "E5"), (25, .5, "D5"), (25.5, .5, "C5"), (26, 1, "G4"), (27, 1, "E5"), (28, 3.5, "D5")]
    turn_ = [(0, 1.5, "B4"), (1.5, .5, "D5"), (2, 2, "G5"), (4, 1, "F#5"), (5, 1, "E5"), (6, 2, "D5"), (8, 1.5, "C5"), (9.5, .5, "E5"), (10, 2, "G5"), (12, 1, "D5"), (13, .5, "C5"), (13.5, .5, "B4"), (14, 2, "G4"),
             (16, 1.5, "B4"), (17.5, .5, "D5"), (18, 2, "G5"), (20, 1, "A5"), (21, 1, "F#5"), (22, 2, "D5"), (24, 1, "C5"), (25, 1, "E5"), (26, 1, "A5"), (27, 1, "G5"), (28, 1, "E5"), (29, 1, "C#5"), (30, 2, "A4")]
    form = (("A", 0), ("A", 1), ("B", 1), ("A", 2), ("B", 2), ("B", 3), ("A", 3), ("A", 0))
    for s, (name, full) in enumerate(form):
        for i, c in enumerate(A if name == "A" else B):
            b, body = shape[c]
            at = s * 32 + i * 4
            for k in (0, 2):
                m.play(pluck, midi(b) if k == 0 else midi(b) + 7, at + k, 1.2, 0.50, 0.9, 0.1, kind="bass")
            for k in (0, 1, 2, 3):
                m.play(pluck, body, at + k + 0.5, 0.4, 0.26, 0.9, -0.3, kind="lute")
            if full:
                m.play(reed, body, at, 3.7, 0.16, 0.8, 0.35, kind="accordion", attack=0.06, release=0.12)
            for k in range(8):
                m.play(shaker, 70, at + k * 0.5, 1, (0.16 if k % 4 == 2 else 0.07), 0.8, 0.4, tone=6800, decay=0.05)
            for k, v in ((0, 0.42), (1.5, 0.22), (2, 0.34), (3, 0.18), (3.5, 0.2)):
                if full:
                    m.play(drum, 50, at + k, 1, v, 0.8, -0.1, decay=0.16, skin=0.4)
            if full >= 2 and i % 2:
                m.play(sleigh, 70, at + 3, 1, 0.25, 0.6, -0.5)
        tune = reel if name == "A" else turn_
        at = s * 32
        if full == 0:
            m.line(pluck, tune, at, 0.50, 0.95, 0.2, kind="dulcimer")
        else:
            m.line(solo, tune, at, 0.52, 0.9, 0.12, body=VIOLIN, bright=0.65, attack=0.025, release=0.10, cents=9, breath=0.05, slur=False)
        if full >= 2:
            m.line(flute, tune, at, 0.30, 0.8, 0.4, shift=12, hold=0.85, breath=0.16, attack=0.03)
        if full == 3:
            m.line(reed, tune, at, 0.26, 0.8, -0.3, shift=0, kind="accordion", hold=0.9, attack=0.03)
    return m, r, -20


# =========================================================================== the castle in the clouds
def santas_realm():
    """The Castle above the Weather. F major, broad. Bells under the feet, a choir in the towers, and in the third strain an empty chair."""
    m = Mix(168, 76, 67)
    r = rooms(167, 3.6, 0.2, 7.0, 0.62, 0.7)
    prog = ["F2 C3 A3 F4", "C3 G3 E4 G4", "D3 A3 F4 A4", "Bb2 F3 D4 F4", "F2 C3 A3 C4", "G2 D3 Bb3 D4", "C3 G3 Bb3 E4", "C3 G3 C4 E4"]
    hymn = [(0, 2, "C5"), (2, 1, "A4"), (3, 1, "C5"), (4, 3, "E5"), (7, 1, "D5"), (8, 2, "F5"), (10, 1, "E5"), (11, 1, "C5"), (12, 4, "D5"), (16, 2, "C5"), (18, 1, "A4"), (19, 1, "F4"), (20, 2, "G4"), (22, 1, "Bb4"), (23, 1, "D5"), (24, 3, "C5"), (27, 1, "Bb4"), (28, 4, "G4")]
    close = hymn[:-3] + [(24, 2, "E5"), (26, 1, "G5"), (27, 1, "E5"), (28, 4, "F5")]
    dim = ["D3 A3 F4", "A2 E3 C4", "Bb2 F3 D4", "F2 C3 A3", "G2 D3 Bb3", "D3 A3 F4", "E3 Bb3 G4", "C3 G3 E4"]
    chair = [(0, 3, "A4"), (3, 1, "F4"), (4, 3, "E4"), (7, 1, "C4"), (8, 2, "D4"), (10, 2, "F4"), (12, 4, "C4"), (16, 2, "Bb4"), (18, 2, "D5"), (20, 3, "A4"), (23, 1, "F4"), (24, 2, "G4"), (26, 2, "Bb4"), (28, 4, "G4")]
    for i in range(4):
        m.play(bell, ("F3", "C4", "A3", "C4")[i], i * 2, 6, 0.24, 0.8, -0.4 + 0.25 * i, "far", decay=5)
    held(m, choir, ["F3 C4 A4", "G3 C4 E4"], 0, 4, 0.30, 0.9, "far", 1, vowel="u", attack=1.5, release=2.5)
    for s, v in ((0, 0.6), (1, 0.8), (3, 1.0), (4, 0.7)):
        at = 8 + s * 32
        for i, c in enumerate(prog):
            m.play(strings, c, at + i * 4, 4.2, 0.42 * v, 0.95, 0, "hall", bright=0.35 + 0.15 * v, attack=0.6, release=1.2)
            broken(m, pluck, [" ".join(c.split()[1:])], at + i * 4, 4, (0, 1, 2, 3, 4, 3, 2, 1), 0.5, 0.24 * v, 0.9, 0.2, ring=3, swell=False, kind="harp")
            if s in (1, 3):
                m.play(choir, up(c, 0)[1:], at + i * 4, 4.1, 0.32 * v, 0.9, 0, "far", vowel="a" if s == 3 else "o", attack=0.6, release=1.4, voices=6)
            if i % 2 == 0:
                m.play(sleigh, 70, at + i * 4, 1, 0.30 * v, 0.6, 0.5, "far")
    m.line(celesta, hymn, 8, 0.44, 1.0, 0.1, "hall", 12, hold=1.4)
    m.line(horn, close, 40, 0.60, 0.95, 0, "far", 0, hold=0.98, attack=0.12, release=0.8, bright=0.45, players=4)
    for i, c in enumerate(dim):
        m.play(strings, c, 72 + i * 4, 4.2, 0.24, 0.9, 0, "far", bright=0.25, attack=1.0, release=1.6, sordino=True)
        m.play(felt, notes(c)[0], 72 + i * 4, 3.6, 0.32, 0.9, -0.2)
    m.line(solo, chair, 72, 0.52, 0.95, -0.1, slur=True, body=CELLO, bright=0.42, attack=0.2)
    m.line(horn, close, 104, 0.80, 0.95, 0, "far", 0, hold=0.98, attack=0.08, release=0.8, bright=0.65, players=4)
    m.line(strings, close, 104, 0.52, 0.95, 0.1, "hall", 12, hold=1.03, bright=0.6, attack=0.14, release=0.5)
    m.line(glock, close, 104, 0.20, 0.8, 0.45, "hall", 24)
    for i in range(8):
        m.play(drum, 41, 104 + i * 4, 1, 0.40, 0.9, 0, "far", decay=1.2, skin=0.08)
        m.play(bell, ("F3", "C3", "D3", "Bb2", "F3", "G2", "C3", "C3")[i], 104 + i * 4, 4, 0.22, 0.8, -0.3 if i % 2 else 0.3, "far", decay=4)
    m.line(celesta, hymn[:-1] + [(28, 4, "A4")], 136, 0.34, 0.95, 0.1, "far", 12, hold=1.5)
    return m, r, -20


# =========================================================================== the sea
def frozen_sea():
    """Nothing but Water. E minor, one long swell after another. A concertina on a deck nobody is on."""
    m = Mix(128, 58, 68)
    r = rooms(168, 3.4, 0.4, 7.5, 0.6, 0.65)
    weather(m, 0.055, low=190, high=900, gusts=0.11)
    prog = ["E2 B2 G3 F#4", "C2 G2 E3 B3", "G2 D3 B3 F#4", "D2 A2 F#3 E4", "A2 E3 C4 G4", "E2 B2 G3 D4", "C2 G2 E3 D4", "B1 F#2 D3 A3"]
    for i in range(16):
        c = prog[i % 8]
        m.play(strings, c, i * 8, 8.4, 0.30 * arc((i + .5) / 16, 0.6, 0.55), 0.95, 0, "hall", bright=0.25, attack=3.2, release=3.4)
        m.play(sub, notes(c)[0], i * 8, 7, 0.30, 0.8, 0, "dry", attack=2.5, release=3)
        for k in range(6):
            m.play(pluck, notes(c)[(k * 2 + 1) % 4] + 12, i * 8 + 1 + k * 0.9, 3, 0.15, 0.8, -0.5 + 0.2 * k, "far", kind="harp")
    air = [(0, 3, "E4"), (3, 1, "G4"), (4, 4, "B4"), (8, 3, "G4"), (11, 1, "E4"), (12, 4, "D4"), (16, 2, "B4"), (18, 2, "D5"), (20, 3, "A4"), (23, 1, "F#4"), (24, 8, "F#4"),
           (32, 3, "C5"), (35, 1, "B4"), (36, 4, "A4"), (40, 3, "B4"), (43, 1, "G4"), (44, 4, "E4"), (48, 2, "G4"), (50, 2, "E4"), (52, 3, "D4"), (55, 1, "E4"), (56, 7, "F#4")]
    m.line(reed, air, 16, 0.26, 0.9, 0.25, "far", 0, kind="accordion", attack=0.35, release=0.8, hold=1.0)
    m.line(solo, part(air, 0, 32), 80, 0.44, 0.95, -0.1, "hall", -12, slur=True, body=CELLO, bright=0.4, attack=0.25)
    for at in (6, 38, 70, 102):                                                                      # a buoy
        for k in range(3):
            m.play(bell, "E4", at + k * 1.7 + m.rng.uniform(0, 0.4), 4, 0.12 - 0.025 * k, 0.8, 0.6, "far", decay=3.5)
    m.play(horn, "E2 B2", 60, 6, 0.40, 0.9, -0.4, "far", attack=1.0, release=2.5, bright=0.2, players=2)
    m.play(horn, "E2 B2", 118, 6, 0.32, 0.9, 0.5, "far", attack=1.0, release=2.5, bright=0.15, players=2)
    for at, a, b, long in ((28, 120, 88, 6), (112, 98, 131, 6)):
        _whale(m, at, a, b, long, 0.24, 0.5)
    return m, r, -21.5


PIECES = keeper.PIECES | shanty.PIECES | {
    "boss_frost_king": ("The Unnamed Guest", boss_frost_king),
    "boss_beast": ("Winter Bares Its Teeth", boss_beast),
    "raid": ("Drums on the Ridge", raid),
    "labyrinth": ("The Walls Have Moved", labyrinth),
    "whiteout": ("Whiteout", whiteout),
    "bazaar": ("Lanterns at the Bazaar", bazaar),
    "santas_realm": ("The Castle above the Weather", santas_realm),
    "frozen_sea": ("Nothing but Water", frozen_sea),
}
