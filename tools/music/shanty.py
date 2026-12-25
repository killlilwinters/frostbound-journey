"""Eight Bells under Ice: what the crew of the ghost ship sings while it stands its watch, and what is heard when the captain draws his cutlass.

One tune in six-eight, sixteen bars long. A concertina has it alone, a fiddle takes it over, then the men sing it to their own boots. In the middle the fog comes: the tune goes at
half its pace on a low string, with the bosun's pipe above it, and out of that it breaks loose once more with everything at once. Eight bells begin it and end it.

    python -E tools/music/shanty.py check      looks for wrong notes without playing anything
"""
from __future__ import annotations

import numpy as np

from lands_new import rooms, weather
from synth import CELLO, VIOLIN, Mix, bell, choir, drum, flute, horn, midi, notes, reed, shaker, solo, strings

BAR = 6                                                                          # a beat is an eighth
AIR = [(0, 2, "D4"), (2, 1, "E4"), (3, 2, "F4"), (5, 1, "G4"), (6, 3, "A4"), (9, 2, "A4"), (11, 1, "G4"), (12, 2, "F4"), (14, 1, "G4"), (15, 2, "F4"), (17, 1, "D4"), (18, 3, "E4"), (21, 3, "C4"),
       (24, 2, "D4"), (26, 1, "E4"), (27, 2, "F4"), (29, 1, "G4"), (30, 2, "A4"), (32, 1, "Bb4"), (33, 2, "A4"), (35, 1, "F4"), (36, 2, "G4"), (38, 1, "F4"), (39, 2, "E4"), (41, 1, "C#4"), (42, 5, "D4")]
CHORUS = [(48, 3, "D5"), (51, 2, "D5"), (53, 1, "C5"), (54, 2, "Bb4"), (56, 1, "A4"), (57, 3, "Bb4"), (60, 3, "C5"), (63, 2, "C5"), (65, 1, "Bb4"), (66, 2, "A4"), (68, 1, "G4"), (69, 3, "A4"),
          (72, 2, "Bb4"), (74, 1, "A4"), (75, 2, "G4"), (77, 1, "Bb4"), (78, 2, "A4"), (80, 1, "G4"), (81, 2, "F4"), (83, 1, "D4"), (84, 2, "E4"), (86, 1, "F4"), (87, 2, "E4"), (89, 1, "C#4"), (90, 5, "D4")]
TUNE = AIR + CHORUS
D, F, B, C, G, A = ("D2", "D3 F3 A3"), ("F2", "C3 F3 A3"), ("Bb1", "D3 F3 Bb3"), ("C2", "C3 E3 G3"), ("G1", "D3 G3 Bb3"), ("A1", "C#3 E3 A3")
HALVES = [D, D, D, D, B, B, C, C, D, D, D, F, G, A, D, D, D, D, G, G, C, C, F, F, G, G, D, D, A, A, D, D]                        # one for every half bar
BOOT = dict(drop=0.3, decay=0.16, skin=0.9)
BIG = dict(drop=0.45, decay=0.5, skin=0.35)


def boss_captain():
    """The captain's piece. D minor, a dotted quarter at 92."""
    m = Mix(576, 276, 83)
    r = rooms(191, 2.6, 0.24, 5.0, 0.55, 0.88)
    weather(m, 0.020, low=220, high=1500, gusts=0.10)

    def ship_bell(at, v):
        """Eight bells: four times two."""
        for pair in range(4):
            for k in (0, 1.6):
                m.play(bell, "A4", at + pair * 6 + k, 5, v * (1 if k == 0 else 0.8), 0.7, 0.35, "far", decay=1.8)

    def boots(at, bars, v, full=False):
        """Twelve pairs of them on a deck of oak: down on the one, half as hard on the four."""
        for i in range(bars):
            t = at + i * BAR
            for k, x in ((0, 1.0), (3, 0.62)):
                for side, late in ((-0.45, 0.0), (0.4, 0.05), (0.0, 0.10)):
                    m.play(drum, 45 + 3 * side, t + k + late, 1, 0.50 * v * x, 0.8, side, "hall", **BOOT)
            if full:
                m.play(drum, 38, t, 1, 0.85 * v, 0.95, 0, "hall", **BIG)
                m.play(drum, 41, t + 3, 1, 0.55 * v, 0.95, 0, "hall", **BIG)
                if i % 4 == 3:
                    for k in range(5):
                        m.play(drum, 50 - 2 * k, t + 3.5 + 0.5 * k, 1, (0.26 + 0.09 * k) * v, 0.9, -0.4 + 0.2 * k, "hall", **BIG)
            for k in (2, 5) if full else ():
                m.play(shaker, 60, t + k, 0.3, 0.20 * v, 0.7, 0.5 if k == 2 else -0.5, "hall")

    def under(at, v, bass=True, chug=True, pads=None, halves=HALVES, long=3):
        for i, (b, c) in enumerate(halves):
            t = at + i * long
            if bass:
                m.play(strings, midi(b) + 12 if midi(b) < 36 else b, t, long * 0.62, 0.62 * v, 0.95, 0, "hall", players=4, bright=0.55, attack=0.02, release=0.12)
            if chug:                                                                  # the off-beats, short, from the middle strings
                for k in (1, 2):
                    m.play(strings, c, t + k, 0.5, 0.30 * v * (1 if k == 2 else 0.8), 0.85, -0.3 if k == 1 else 0.3, "hall", players=3, bright=0.6, attack=0.012, release=0.07)
            if pads:
                m.play(choir, c, t, long * 0.98, 0.34 * v, 0.9, 0, "far", vowel=pads, attack=0.10, release=0.35, voices=5)

    def squeeze(tune, at, v, shift=0, stretch=1.0):
        m.line(reed, tune, at, v, 0.9, -0.2, "hall", shift, stretch, kind="accordion", attack=0.03, release=0.10, hold=0.93)

    def fiddle(tune, at, v, shift=12, pan=0.25):
        m.line(solo, tune, at, v, 0.95, pan, "hall", shift, slur=True, body=VIOLIN, bright=0.75, attack=0.035, release=0.10, hold=0.96, cents=10)

    def reel(at, v):
        """The second fiddle runs in eighths, round and round the chord."""
        for i, (_, c) in enumerate(HALVES):
            p = [x + 24 for x in notes(c)]
            order = ((2, 1, 0), (1, 2, 1), (0, 1, 2), (2, 0, 1))[i % 4]
            for k in range(3):
                m.play(solo, p[order[k]], at + i * 3 + k, 0.8, v * (1.1 if k == 0 else 0.85), 0.8, -0.4, "hall", body=VIOLIN, bright=0.8, attack=0.015, release=0.06, cents=4)

    # --- eight bells (0)
    ship_bell(0, 0.42)
    m.play(reed, "D2 A2", 0, 46, 0.20, 0.9, -0.2, "hall", kind="accordion", attack=2.0, release=0.6)
    m.play(choir, "D2 A2", 24, 23, 0.22, 0.9, 0, "far", vowel="m", attack=1.5, release=1.0, voices=7)
    boots(24, 4, 0.55)

    # --- one of them has a concertina (48)
    boots(48, 16, 0.62)
    squeeze(TUNE, 48, 0.42)
    for i, (b, c) in enumerate(HALVES):
        if i % 2 == 0 or HALVES[i - 1] is not HALVES[i]:
            long = 3 if i % 2 or HALVES[i + 1] is not HALVES[i] else 6
            m.play(reed, c, 48 + i * 3, long * 0.92, 0.12, 0.8, -0.2, "hall", kind="accordion", attack=0.05, release=0.12)
            if i >= 16:
                m.play(choir, midi(b) + 12, 48 + i * 3, long * 0.96, 0.34, 0.9, 0.1, "far", vowel="m", attack=0.12, release=0.4, voices=6)

    # --- and one a fiddle (144)
    boots(144, 16, 0.78, True)
    under(144, 0.80)
    fiddle(TUNE, 144, 0.46)
    m.line(choir, CHORUS, 144, 0.52, 0.95, -0.1, "far", -12, hold=1.0, vowel="o", attack=0.05, release=0.25, voices=8)
    m.line(reed, AIR, 144, 0.20, 0.8, -0.4, "hall", 0, kind="accordion", attack=0.03, release=0.10, hold=0.9)

    # --- all hands (240)
    boots(240, 16, 1.0, True)
    under(240, 1.0, pads="a")
    m.play(bell, "D3", 240, 12, 0.55, 0.9, 0, "far", decay=5)
    m.play(bell, "D3", 288, 12, 0.60, 0.9, 0, "far", decay=5)
    m.line(choir, TUNE, 240, 0.74, 1.0, 0.0, "far", -12, hold=1.0, vowel="a", attack=0.04, release=0.25, voices=9)
    m.line(choir, TUNE, 240, 0.40, 0.9, 0.1, "hall", 0, hold=0.98, vowel="o", attack=0.04, release=0.22, voices=5)
    m.line(horn, TUNE, 240, 0.62, 0.95, -0.15, "hall", -12, hold=0.94, attack=0.03, release=0.18, bright=0.75, players=3)
    fiddle(TUNE, 240, 0.34)

    # --- the fog comes (336): sixteen bars for eight
    slow = HALVES[:16]
    for i, (b, c) in enumerate(slow):
        t = 336 + i * 6
        x = i / 15
        m.play(strings, c, t, 5.9, 0.20 + 0.10 * x, 0.9, 0, "far", players=5, bright=0.3, attack=0.5, release=0.8, sordino=True)
        m.play(strings, midi(b) + 12 if midi(b) < 36 else b, t, 5.8, 0.34, 0.9, 0, "hall", players=3, bright=0.3, attack=0.3, release=0.5)
        ps = notes(c)
        for k in range(12):                                                           # cold hands on the second fiddle
            m.play(strings, ps[1 + k % 2] + 12, t + k * 0.5, 0.4, 0.05 + 0.15 * x, 0.8, 0.4 if k % 2 else -0.4, "hall", players=2, bright=0.7, attack=0.012, release=0.06)
    m.line(solo, AIR, 336, 0.52, 1.0, -0.1, "hall", -12, 2.0, slur=True, body=CELLO, bright=0.45, attack=0.12, release=0.4)
    for at in (354, 402):                                                             # the bosun's pipe, a long way off
        for k, long, p in ((0, 2, "A6"), (2, 5, "D7"), (7.5, 1.5, "A6"), (9, 3, "D7")):
            m.play(flute, p, at + k, long * 0.95, 0.12, 0.8, 0.5, "far", attack=0.04, release=0.3, breath=0.2, cents=18)
    m.play(bell, "D2", 336, 20, 0.7, 0.95, 0, "far", decay=7)
    m.play(bell, "D2", 384, 20, 0.6, 0.95, 0, "far", decay=7)
    for k in range(48):
        x = k / 48
        m.play(drum, 41 if k % 3 else 38, 384 + k, 1, 0.08 + 0.62 * x ** 1.7, 0.9, 0.3 * np.sin(k), "hall", **BIG)

    # --- and out of it (432)
    boots(432, 16, 1.05, True)
    under(432, 1.05, pads="a")
    reel(432, 0.30)
    for at in (432, 456, 480, 504):
        m.play(bell, "D3", at, 10, 0.55, 0.9, 0.2, "far", decay=4)
    m.line(choir, TUNE, 432, 0.78, 1.0, 0.0, "far", -12, hold=1.0, vowel="a", attack=0.04, release=0.25, voices=9)
    m.line(choir, CHORUS, 432, 0.46, 0.9, 0.2, "far", 0, hold=0.98, vowel="a", attack=0.04, release=0.25, voices=6)
    m.line(horn, TUNE, 432, 0.72, 0.95, -0.15, "hall", -12, hold=0.94, attack=0.03, release=0.18, bright=0.85, players=4)
    m.line(reed, TUNE, 432, 0.34, 0.85, -0.4, "hall", 0, kind="accordion", attack=0.02, release=0.08, hold=0.9)
    fiddle(TUNE, 432, 0.44)

    # --- eight bells, and the next watch (528)
    boots(528, 4, 0.7)
    m.play(drum, 38, 528, 1, 0.95, 1.0, 0, "hall", **BIG)
    ship_bell(534, 0.40)
    m.play(reed, "D2 A2 D3", 528, 47, 0.22, 0.9, -0.2, "hall", kind="accordion", attack=0.2, release=1.0)
    squeeze([(0, 2, "G4"), (2, 1, "F4"), (3, 2, "E4"), (5, 1, "C#4"), (6, 12, "D4")], 546, 0.26)
    return m, r, -17.0


PIECES = {"boss_captain": ("Eight Bells under Ice", boss_captain)}


if __name__ == "__main__":
    import sys
    if sys.argv[1:] == ["check"]:
        import keeper
        keeper.boss_arch_deacon = boss_captain
        keeper.check()
    else:
        import render
        print(render.play("boss_captain"))
