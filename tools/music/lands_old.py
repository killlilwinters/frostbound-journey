"""The music of the first eleven lands. Played by synth.py like the rest.

These lands have no part in the wedding that waited, so Bram's waltz is not heard here. What two of them do hear, a long way off, is KING: the same waltz upside down,
as somebody remembers it who only ever heard it from outside, through a frozen window. It belongs to the Frost King and comes into its own in events.py.
"""
from __future__ import annotations

import numpy as np

from lands_new import _whale, arc, broken, held, part, rooms, up, weather
from synth import (CELLO, SR, VIOLIN, Mix, axis, bell, bump, celesta, choir, crackle, drum, felt, flute, glass, glock, horn, marimba, midi, music_box, notes, pad, pluck, reed, shaker, shaped_noise,
                   sleigh, solo, strings, sub, tick, vibes)

KING = [(0, 2, "A4"), (2, 1, "C5"), (3, 2, "Bb4"), (5, 1, "D5"), (6, 1, "C5"), (7, 1, "A4"), (8, 1, "E4"), (9, 3, "F4"),
        (12, 2, "G4"), (14, 1, "Bb4"), (15, 2, "A4"), (17, 1, "C5"), (18, 1, "D5"), (19, 1, "Bb4"), (20, 1, "E4"), (21, 3, "D4")]


# =========================================================================== candy
def candy_cane_canyon():
    """Sugar on the Wind. F major, a lazy swing. Wooden bars and plucked strings, a clarinet with a smile, and one minor chord in the middle, like the mint in the sweet."""
    m = Mix(208, 100, 21)
    r = rooms(121, 1.9, 0.3, 4.0, 0.42, 0.85)
    weather(m, 0.008, low=520, high=3000, gusts=0.10)
    A = [("F2", "A3 C4 G4"), ("D3", "F3 C4 A4"), ("Bb2", "D4 F4 A4"), ("C3", "E4 Bb4 D5"), ("F2", "A3 C4 G4"), ("A2", "C4 E4 G4"), ("Bb2", "Db4 F4 G4"), ("C3", "Bb3 E4 G4")]
    B = [("D3", "F4 A4 C5"), ("Bb2", "D4 F4 A4"), ("A2", "C4 F4 A4"), ("C3", "E4 G4 D5"), ("G2", "Bb3 D4 F4"), ("Db3", "F4 Ab4 C5"), ("C3", "F4 G4 Bb4"), ("C3", "E4 G4 Bb4")]
    tune = [(0, 1, "C5"), (1, .67, "A4"), (1.67, .33, "C5"), (2, 1.5, "F5"), (3.67, .33, "E5"), (4, 1, "D5"), (5, .67, "A4"), (5.67, .33, "D5"), (6, 2, "C5"),
            (8, 1, "Bb4"), (9, .67, "D5"), (9.67, .33, "F5"), (10, 1, "A5"), (11, 1, "G5"), (12, .67, "E5"), (12.67, .33, "F5"), (13, .67, "E5"), (13.67, .33, "D5"), (14, 2, "C5"),
            (16, 1, "C5"), (17, .67, "A4"), (17.67, .33, "C5"), (18, 1.5, "F5"), (19.67, .33, "G5"), (20, 1, "A5"), (21, .67, "G5"), (21.67, .33, "E5"), (22, 2, "C5"),
            (24, 1, "Db5"), (25, .67, "F5"), (25.67, .33, "G5"), (26, 1, "F5"), (27, 1, "Db5"), (28, .67, "C5"), (28.67, .33, "D5"), (29, .67, "E5"), (29.67, .33, "G5"), (30, 2, "F5")]
    dream = [(0, 3, "A5"), (3, 1, "G5"), (4, 2, "F5"), (6, 2, "D5"), (8, 3, "C5"), (11, 1, "F5"), (12, 4, "E5"), (16, 2, "D5"), (18, 1, "F5"), (19, 1, "G5"), (20, 3, "Ab5"), (23, 1, "F5"), (24, 2, "G5"), (26, 2, "F5"), (28, 3.6, "E5")]

    def stroll(at, chords, v, plain=False):
        for i, (b, c) in enumerate(chords):
            t, ps = at + i * 4, notes(c)
            m.play(pluck, b, t, 1.5, 0.50 * v, 0.9, -0.1, kind="bass")
            m.play(pluck, midi(b) + 7 if midi(b) < 48 else midi(b) - 5, t + 2, 1.2, 0.40 * v, 0.9, -0.1, kind="bass")
            for k in (1, 3):
                m.play(pluck, c, t + k, 0.7, 0.26 * v, 0.9, 0.3, kind="pizz")
            if not plain:
                for k, o in ((0, 0), (0.67, 1), (1.67, 2), (2, 1), (2.67, 0), (3.67, 2)):
                    m.play(marimba, ps[o], t + k, 0.6, 0.20 * v, 0.9, -0.35)
            m.play(sleigh, 70, t + 1, 1, 0.13 * v, 0.6, 0.5, "far")
            m.play(sleigh, 70, t + 3, 1, 0.18 * v, 0.6, 0.5, "far")

    for i, (b, c) in enumerate(A[:4]):
        broken(m, marimba, [c], i * 4, 4, (0, 1, 2, None, 1, 2, 3, None, 2, 1, 0, None), 1 / 3, 0.22 + 0.03 * i, 0.9, -0.3, swell=False)
        m.play(glock, notes(c)[-1] + 24, i * 4 + 2.67, 2, 0.12, 0.8, 0.5, "far")
    stroll(16, A, 0.85)
    m.line(celesta, tune, 16, 0.44, 1.0, 0.15, shift=12, hold=1.3)
    stroll(48, A, 1.0)
    m.line(reed, tune, 48, 0.44, 0.9, 0.12, kind="clarinet", hold=0.94)
    m.line(flute, [(3, .67, "A5"), (3.67, .33, "C6"), (7, .67, "F5"), (7.67, .33, "A5"), (15, .67, "G5"), (15.67, .33, "Bb5"), (22, 1, "E5"), (23, 1, "G5"), (30.67, .33, "C6"), (31, 1, "A5")], 48, 0.26, 0.8, 0.45, "far")
    for i, (b, c) in enumerate(B):                                                                     # the wind, and nobody chewing
        m.play(strings, c, 80 + i * 4, 4.2, 0.24 * arc((i + .5) / 8), 0.9, bright=0.35, attack=1.0, release=1.6, sordino=True)
        m.play(pluck, b, 80 + i * 4, 4, 0.36, 0.9, -0.2, kind="harp")
        for k, p in enumerate(notes(c)):
            m.play(pluck, p + 12, 80 + i * 4 + 1 + k * 0.67, 3, 0.18, 0.8, 0.25, kind="harp")
    m.line(vibes, dream, 80, 0.36, 1.0, 0.1, "hall", hold=1.3)
    stroll(112, A, 1.12)
    m.line(reed, tune, 112, 0.42, 0.9, 0.15, kind="clarinet", hold=0.94)
    m.line(celesta, tune, 112, 0.30, 0.9, -0.2, shift=12, hold=1.2)
    m.line(solo, [(0, 4, "A4"), (4, 4, "F4"), (8, 4, "D4"), (12, 4, "E4"), (16, 4, "C4"), (20, 4, "E4"), (24, 4, "F4"), (28, 2, "E4"), (30, 2, "A4")], 112, 0.34, 0.8, -0.3, slur=True, body=CELLO, bright=0.4)
    stroll(144, B, 0.6, plain=True)
    m.line(celesta, [(x[0] + 0.33, x[1], x[2]) for x in dream], 144, 0.26, 0.9, 0.2, "far", 12, hold=1.5)
    m.line(flute, dream, 144, 0.30, 0.9, 0.3, "far", breath=0.16)
    for i in range(8):
        b, c = A[i]
        v = 0.8 - 0.075 * i
        m.play(pluck, b, 176 + i * 4, 3, 0.40 * v, 0.9, -0.1, kind="bass")
        broken(m, marimba, [c], 176 + i * 4, 4, (0, 1, 2, None, 1, 2, 3, None, 2, 1, 0, None), 1 / 3, 0.24 * v, 0.9, -0.3, swell=False)
    m.line(celesta, part(tune, 16, 32), 184, 0.24, 0.9, 0.2, "far", 12, hold=1.6)
    return m, r, -20.5


# =========================================================================== ornaments
def shattered_ornament_peaks():
    """Splinters of Light. E minor, five to the bar. Figures that break off before they are finished, a violin that walks between them and tries not to touch anything."""
    m = Mix(200, 92, 22)
    r = rooms(122, 3.6, 0.12, 7.5, 0.6, 0.7)
    weather(m, 0.016, low=420, high=2600, gusts=0.12)
    prog = [("E2", "B3 F#4 G4 D5"), ("C3", "E4 G4 B4 F#5"), ("B2", "D4 G4 B4 D5"), ("D3", "F#4 A4 D5 G5"), ("E2", "B3 E4 G4 F#5"), ("A2", "C4 E4 G4 B4"), ("C3", "E4 G4 C5 D5"), ("B2", "D#4 F#4 A4 E5")]
    for bar in range(40):
        b, c = prog[bar % 8]
        at, ps = bar * 5, notes(c)
        loud = arc(bar / 39, 0.62, 0.4)
        whole = (0, 1, 2, 3, 5, 4, 6, 3, 2, 5)
        cut = (4, 7, 5, 10, 3, 8, 6, 9)[(bar * 3) % 8]                                               # how far this one gets
        for k in range(cut):
            o = whole[k] if bar % 2 else whole[(k * 3 + 1) % 10]
            m.play(glock if bar % 3 == 0 else celesta, ps[o % 4] + 12 * (o // 4) + 12, at + k * 0.5, 1.5, 0.30 * loud * (1 - 0.04 * k), 0.8, (-0.6, 0.6, -0.2, 0.3, 0)[k % 5], "hall" if k < cut - 1 else "far")
        m.play(sub, midi(b) - 12 if midi(b) > 45 else b, at, 4.4, 0.24 * loud, 0.8, 0, "dry", attack=0.8, release=1.6)
        if bar % 2 == 0:
            m.play(glass, [ps[1] + 12, ps[3] + 12], at, 8.5, 0.20, 0.7, 0.3 if bar % 4 else -0.3, "far", attack=2.0, release=3.0)
        if 8 <= bar < 36:
            m.play(pluck, b, at, 3, 0.40 * loud, 0.9, -0.25, kind="harp")
            m.play(pluck, midi(b) + 12, at + 3, 2, 0.28 * loud, 0.9, -0.25, kind="harp")
        if 16 <= bar < 34:
            for k in range(20):                                                                       # strings that shiver
                m.play(strings, ps[k % 2 + 1] + 12, at + k * 0.25, 0.2, 0.09 * loud, 0.7, 0.5 if k % 2 else -0.5, "far", players=2, bright=0.9, attack=0.03, release=0.12)
    walk = [(0, 3, "B4"), (3, 2, "D5"), (5, 4, "F#5"), (9, 1, "E5"), (10, 3, "D5"), (13, 2, "G5"), (15, 5, "A5"), (20, 3, "G5"), (23, 1, "F#5"), (24, 1, "E5"), (25, 3, "C5"), (28, 2, "E5"), (30, 3, "D5"), (33, 2, "C5"), (35, 4.6, "B4")]
    m.line(solo, walk, 40, 0.42, 0.9, 0.15, "hall", slur=True, body=VIOLIN, bright=0.6, attack=0.18)
    m.line(solo, walk, 80, 0.40, 0.8, 0.25, "far", 12, slur=True, body=VIOLIN, bright=0.75, attack=0.22)
    m.line(solo, [(0, 5, "E3"), (5, 5, "G3"), (10, 5, "B3"), (15, 5, "F#3"), (20, 5, "G3"), (25, 5, "E3"), (30, 5, "G3"), (35, 5, "D#3")], 80, 0.46, 0.9, -0.2, slur=True, body=CELLO, bright=0.45)
    held(m, horn, ["E3 B3", "C3 G3", "B2 G3", "D3 A3", "E3 B3", "A2 E3", "C3 G3", "B2 F#3"], 120, 5, 0.42, 0.9, "far", attack=0.8, release=1.6, bright=0.35, players=3)
    held(m, strings, ["B3 G4 E5", "C4 G4 E5", "B3 G4 D5", "A3 F#4 D5", "B3 G4 E5", "C4 E4 A4", "G3 E4 C5", "A3 D#4 B4"], 120, 5, 0.40, 0.9, "hall", bright=0.5, attack=0.8, release=1.4)
    m.line(solo, walk, 120, 0.56, 0.9, 0.1, "hall", 12, slur=True, body=VIOLIN, bright=0.65, attack=0.12)
    m.line(glass, part(walk, 0, 20), 168, 0.22, 0.8, 0.2, "far", 12)
    for at in (37, 77, 117, 159, 188):                                                                  # one comes down
        for k in range(9):
            m.play(glock, m.rng.choice(notes("E6 F#6 G6 B6 D7 E7")), at + k * 0.11 + m.rng.uniform(0, 0.08), 0.6, 0.22 * 0.85 ** k, 0.8, m.rng.uniform(-0.8, 0.8), "hall")
    return m, r, -20.5


# =========================================================================== gingerbread
def gingerbread_canyon():
    """Cinnamon Hour. B flat, a jazz waltz with its shoes off. Felt piano, bass, a brush on a snare, clarinet, and strings like steam from a cup."""
    m = Mix(198, 98, 23)
    r = rooms(123, 1.1, 0.55, 2.4, 0.30, 0.95)
    prog = [("Bb2", "D3 F3 A3 C4"), ("G2", "F3 Bb3 D4"), ("C2", "Eb3 G3 Bb3 D4"), ("F2", "Eb3 G3 A3 D4"), ("D2", "F3 A3 C4 E4"), ("G2", "F3 Ab3 B3 D4"), ("C2", "Eb3 G3 Bb3 D4"), ("F2", "Eb3 G3 Bb3 C4"),
            ("Bb2", "D3 Ab3 C4 F4"), ("Eb2", "D3 G3 Bb3 F4"), ("Eb2", "C3 Gb3 Bb3 F4"), ("D2", "C3 F3 A3 E4"), ("Db2", "E3 G3 Bb3 Db4"), ("C2", "Eb3 G3 Bb3 D4"), ("F2", "Eb3 A3 D4"), ("Bb2", "D3 F3 G3 C4")]
    tune = [(0, 1.67, "F4"), (1.67, .33, "G4"), (2, 1, "A4"), (3, 2, "Bb4"), (5, 1, "D5"), (6, 1.67, "C5"), (7.67, .33, "Bb4"), (8, 1, "G4"), (9, 2.6, "A4"),
            (12, 1.67, "A4"), (13.67, .33, "C5"), (14, 1, "E5"), (15, 1, "D5"), (16, 1, "B4"), (17, 1, "Ab4"), (18, 2, "G4"), (20, 1, "Eb4"), (21, 2.6, "F4"),
            (24, 1.67, "F4"), (25.67, .33, "Ab4"), (26, 1, "D5"), (27, 2, "D5"), (29, 1, "Bb4"), (30, 1.67, "C5"), (31.67, .33, "Bb4"), (32, 1, "Gb4"), (33, 3, "A4"),
            (36, 1, "Bb4"), (37, 1, "G4"), (38, 1, "E4"), (39, 1.67, "Eb4"), (40.67, .33, "G4"), (41, 1, "Bb4"), (42, 1.67, "D5"), (43.67, .33, "C5"), (44, 1, "A4"), (45, 2.6, "Bb4")]
    idle = [(1, .67, "D5"), (1.67, .33, "F5"), (2, 1, "A5"), (4, 1, "G5"), (5, .67, "F5"), (5.67, .33, "D5"), (7, .67, "Eb5"), (7.67, .33, "G5"), (8, 1, "Bb5"), (9, 2, "A5"), (13, .67, "C5"), (13.67, .33, "E5"), (14, 1, "G5"), (15, 1, "F5"), (16, .67, "D5"), (16.67, .33, "B4"), (17, 1, "Ab4"),
            (19, .67, "G4"), (19.67, .33, "Bb4"), (20, 1, "D5"), (21, 2, "C5"), (25, .67, "F5"), (25.67, .33, "Ab5"), (26, 1, "C6"), (27, 2, "Bb5"), (30, 1, "Gb5"), (31, .67, "F5"), (31.67, .33, "Eb5"), (32, 1, "C5"), (33, 2, "E5"),
            (37, .67, "Db5"), (37.67, .33, "Bb4"), (38, 1, "G4"), (40, .67, "G4"), (40.67, .33, "Bb4"), (41, 1, "Eb5"), (42, 1, "D5"), (43, 1, "A4"), (44, 1, "G4"), (45, 2.6, "F4")]
    for turn in range(4):
        for i, (b, c) in enumerate(prog):
            at = 3 + turn * 48 + i * 3
            ps = notes(c)
            soft = (0.75, 1.0, 0.8, 1.0)[turn] * (1 if turn < 3 or i < 8 else 1 - 0.05 * (i - 7))
            m.play(pluck, midi(b) + (12 if midi(b) < 40 else 0), at, 2.2, 0.55 * soft, 1.0, 0.05, kind="bass")
            if i % 2:
                m.play(pluck, midi(b) + (19 if midi(b) < 40 else 7), at + 2, 0.9, 0.36 * soft, 1.0, 0.05, kind="bass")
            for k, v in ((1, 0.24), (1.67 if i % 4 == 2 else 2, 0.18)):
                m.play(felt, ps, at + k, 0.9 if k == 1 else 0.7, v * soft, 0.9, -0.2)
            for k, v in ((0, 0.05), (1, 0.10), (1.67, 0.05), (2, 0.09)):                                 # the brush
                m.play(shaker, 70, at + k, 1, v * soft, 0.8, 0.3, tone=4200, decay=0.09)
            if turn >= 2:
                m.play(strings, up(c, 12)[1:], at, 3.1, 0.13 * soft, 0.9, 0, "far", bright=0.25, attack=0.9, release=1.4, sordino=True)
    m.line(felt, tune, 3, 0.46, 1.0, 0.1, hold=1.05)
    m.line(reed, tune, 51, 0.40, 0.9, 0.15, kind="clarinet", hold=0.97, attack=0.06)
    m.line(vibes, idle, 99, 0.36, 0.9, 0.2, "hall", hold=1.3)
    m.line(reed, tune, 147, 0.38, 0.9, 0.2, "hall", kind="clarinet", hold=0.97)
    m.line(felt, [(x[0], x[1], midi(x[2]) + 12) for x in part(idle, 0, 36)], 147, 0.18, 0.9, -0.25)
    m.play(felt, "A4", 1.67, 0.3, 0.3)
    m.play(felt, "C5", 2, 0.9, 0.3)
    return m, r, -20.5


# =========================================================================== clockwork
def clockwork_frostwood_gorge():
    """Teeth and Steam. C sharp minor, seven to the bar. A machine under the ice that nobody has switched off; brass that walks round it with a lamp."""
    m = Mix(448, 200, 24)                                                                            # beats are eighths
    r = rooms(124, 2.6, 0.35, 5.5, 0.5, 0.8)
    prog = [("C#2", "C#3 G#3 C#4 E4"), ("C#2", "C#3 G#3 D#4 E4"), ("A1", "C#3 A3 C#4 E4"), ("A1", "C#3 A3 B3 E4"), ("F#1", "C#3 F#3 A3 C#4"), ("F#1", "C#3 F#3 A3 E4"), ("G#1", "C3 G#3 D#4 F#4"), ("G#1", "C3 G#3 A3 D#4")]
    for bar in range(64):
        b, c = prog[bar % 8]
        at, ps = bar * 7, notes(c)
        hush = 40 <= bar < 48
        v = 0.5 if hush else arc(bar / 63, 0.55, 0.55) if bar < 60 else 0.55 - 0.08 * (bar - 60)
        for k in range(7):
            m.play(tick, 60, at + k, 0.1, (0.17 if k in (0, 3, 5) else 0.09) * (0.8 + 0.2 * v), 0.5, 0.5 if k % 2 else -0.5, "hall", tone=(1900, 2700, 2700, 2100, 2700, 2300, 2700)[k])
        if not hush:
            for k, o in enumerate((0, 2, 1, 3, 1, 2, 1)):
                m.play(marimba, ps[o], at + k, 0.8, (0.34 if k in (0, 3, 5) else 0.22) * v, 0.95, -0.35 + 0.1 * k)
        if bar >= 4:
            m.play(drum, 38, at, 1, 0.62 * v, 0.9, 0, "hall", decay=0.32, skin=0.3)
            if not hush:
                m.play(drum, 45, at + 3, 1, 0.34 * v, 0.9, -0.2, "hall", decay=0.2, skin=0.4)
                m.play(drum, 45, at + 5, 1, 0.30 * v, 0.9, 0.2, "hall", decay=0.2, skin=0.4)
        if bar >= 8 and not hush:
            m.play(pluck, midi(b) + 12, at, 2.6, 0.50 * v, 0.9, 0.1, kind="bass")
            m.play(pluck, midi(b) + 24, at + 5, 1.6, 0.34 * v, 0.9, 0.1, kind="bass")
        if bar % 4 == 3:                                                                                # steam
            t = axis(1.6)
            m.lay(shaped_noise(len(t), lambda f: bump(f, 3400, 0.9) + 0.4 * bump(f, 900, 0.8), m.rng) * np.clip(t / 0.05, 0, 1) * np.exp(-t * 2.4), at + 5, 0.055 * (0.6 + v), m.rng.uniform(-0.7, 0.7), "far")
    walk = [(0, 3, "G#3"), (3, 2, "C#4"), (5, 2, "D#4"), (7, 3, "E4"), (10, 2, "D#4"), (12, 2, "C#4"), (14, 5, "C#4"), (19, 2, "B3"), (21, 3, "A3"), (24, 4, "E3"), (28, 3, "F#3"), (31, 2, "A3"), (33, 2, "C#4"), (35, 3, "F#4"), (38, 2, "E4"), (40, 2, "C#4"), (42, 5, "D#4"), (47, 2, "C#4"), (49, 6.5, "C4")]
    wide = [(0, 7, "C#4"), (7, 5, "E4"), (12, 2, "D#4"), (14, 7, "A3"), (21, 5, "B3"), (26, 2, "C#4"), (28, 7, "F#4"), (35, 5, "A4"), (40, 2, "G#4"), (42, 7, "D#4"), (49, 6.5, "F#4")]
    m.line(reed, walk, 56, 0.56, 0.95, -0.12, kind="bassoon", hold=0.9)
    m.line(reed, walk, 112, 0.52, 0.95, -0.12, kind="bassoon", hold=0.9)
    m.line(reed, [(x[0], x[1], midi(x[2]) + 12) for x in walk], 112, 0.28, 0.8, 0.3, kind="clarinet", hold=0.9)
    for turn, v in ((168, 0.55), (224, 0.66)):
        m.line(horn, wide, turn, v, 0.95, 0, "far", hold=0.97, attack=0.12, release=0.7, bright=0.5, players=4)
        held(m, strings, ["G#3 C#4 E4", "E3 A3 C#4", "F#3 A3 C#4", "G#3 C4 D#4"], turn, 14, v * 0.62, 0.9, "hall", 0.3, bright=0.45, attack=0.8, release=1.0)
    m.line(solo, [(x[0], x[1], midi(x[2]) + 12) for x in wide], 224, 0.36, 0.85, 0.25, slur=True, body=VIOLIN, bright=0.55)
    held(m, glass, ["G#4 D#5", "E4 B4", "C#5 A5", "C5 G#5"], 280, 14, 0.24, 0.8, "far", 3, attack=3, release=5)                    # someone has opened a door and listens
    for k, p in enumerate("E6 C#6 G#5 D#6 B5 A5 E6 C6".split()):
        m.play(music_box, p, 283 + k * 6.5, 3, 0.24, 0.8, 0.4 if k % 2 else -0.4, "far")
    m.line(reed, walk, 336, 0.54, 0.95, -0.12, kind="bassoon", hold=0.9)
    m.line(horn, wide, 336, 0.50, 0.9, 0, "far", hold=0.97, attack=0.12, release=0.7, bright=0.45, players=3)
    held(m, strings, ["G#3 C#4 E4", "E3 A3 C#4", "F#3 A3 C#4", "G#3 C4 D#4"], 336, 14, 0.36, 0.9, "hall", 0.3, bright=0.4, attack=0.8, release=1.0)
    m.line(reed, part(walk, 0, 28), 392, 0.40, 0.9, -0.12, kind="bassoon", hold=0.9)
    return m, r, -20


# =========================================================================== tinsel
def starlight_tinsel_canopy():
    """Under the Tinsel. E major, late. One violin, and everything above it glitters without a sound of its own."""
    m = Mix(128, 60, 25)
    r = rooms(125, 3.0, 0.3, 6.5, 0.6, 0.7)
    prog = ["E2 B2 G#3 F#4", "C#3 G#3 D#4 E4", "A2 E3 C#4 B4", "B2 F#3 C#4 E4", "G#2 D#3 B3 F#4", "A2 E3 C#4 G#4", "F#2 C#3 A3 G#4", "B2 F#3 A3 E4"]
    for i in range(32):
        c = notes(prog[i % 8])
        at = i * 4
        m.play(pad, c, at, 4.4, 0.24 * arc((i + .5) / 32, 0.66, 0.6), 0.75, 0, "far", attack=1.8, release=2.8, bright=0.3)
        m.play(pluck, c[0] + (12 if c[0] < 43 else 0), at, 4, 0.34, 0.9, -0.25, kind="harp")
        for k, o in enumerate((1, 2, 3, 2, 1)):
            m.play(pluck, c[o] + (12 if o == 1 else 0), at + 0.75 + k * 0.65, 3, 0.17, 0.85, -0.15 + 0.1 * k, kind="harp")
        for _ in range(3):                                                                             # the glitter
            m.play(glock if m.rng.random() < 0.6 else celesta, float(m.rng.choice(c[1:])) + 24, at + m.rng.uniform(0, 4), 1, m.rng.uniform(0.05, 0.14), 0.8, m.rng.uniform(-0.9, 0.9), "far")
        if i % 4 == 2:
            for k in range(14):
                m.play(shaker, 70, at + 1 + k * 0.13, 1, 0.05 * np.sin((k + 1) / 15 * np.pi), 0.7, -0.6 + k * 0.09, "far", tone=9500, decay=0.09)
    song = [(0, 3, "B4"), (3, 1, "F#5"), (4, 2.5, "E5"), (6.5, .5, "D#5"), (7, 1, "C#5"), (8, 3, "C#5"), (11, 1, "E5"), (12, 4, "F#5"), (16, 2, "D#5"), (18, 1, "B4"), (19, 1, "G#4"), (20, 3, "A4"), (23, 1, "B4"), (24, 2, "C#5"), (26, 1, "E5"), (27, 1, "A5"), (28, 3.8, "F#5")]
    m.line(solo, song, 32, 0.50, 0.95, 0.1, slur=True, body=VIOLIN, bright=0.5, attack=0.2)
    m.line(solo, [(0, 4, "G#3"), (4, 4, "E3"), (8, 3, "E3"), (11, 1, "G#3"), (12, 4, "F#3"), (16, 3, "D#4"), (19, 1, "C#4"), (20, 4, "C#4"), (24, 2, "A3"), (26, 2, "C#4"), (28, 4, "B3")], 64, 0.50, 0.95, -0.15, slur=True, body=CELLO, bright=0.42, attack=0.25)
    m.line(celesta, [(x[0] + 0.02, x[1], x[2]) for x in song], 64, 0.26, 0.9, 0.25, "hall", 12, hold=1.4)
    m.line(solo, part(song, 0, 32), 96, 0.42, 0.9, 0.15, "far", 12, slur=True, body=VIOLIN, bright=0.6, attack=0.3)
    held(m, choir, ["G#4 B4", "G#4 E5", "A4 E5", "F#4 B4", "F#4 B4", "E4 A4", "A4 C#5", "F#4 B4"], 96, 4, 0.20, 0.9, "far", 0.5, vowel="u", attack=1.4, release=2.2)
    held(m, strings, ["G#4 B4 E5", "G#4 C#5 E5", "A4 C#5 E5", "F#4 B4 E5", "F#4 B4 D#5", "E4 A4 C#5", "F#4 A4 C#5", "F#4 B4 E5"], 64, 4, 0.18, 0.9, "far", 0.5, bright=0.4, attack=1.4, release=2.0, sordino=True)
    return m, r, -21


# =========================================================================== midnight
def midnight_astral_snowfield():
    """Snow for Nobody. F sharp minor. Two notes on a piano, then a long look at the sky. Far out somebody blows a tune into a horn, upside down, and does not expect an answer."""
    m = Mix(108, 50, 26)
    r = rooms(126, 4.5, 0.5, 9.0, 0.75, 0.5, 1.05, 0.08)
    weather(m, 0.022, low=260, high=1500, gusts=0.07)
    chords = ["F#2 C#3 A3 G#4", "D2 A2 F#3 E4", "B1 F#2 D3 C#4", "E2 B2 G#3 A3", "F#2 C#3 A3 B3", "D2 A2 F#3 C#4", "G2 D3 B3 F#4", "C#2 G#2 F#3 B3", "C#2 G#2 F3 B3"]
    for i, c in enumerate(chords):
        m.play(pad, c, i * 12, 12.5, 0.30, 0.8, 0, "far", attack=4.5, release=6.0, bright=0.22, sweep=0.45)
        m.play(sub, notes(c)[0] - (12 if notes(c)[0] > 35 else 0), i * 12 + 0.5, 10, 0.30, 0.8, 0, "dry", attack=4, release=5)
    steps = [(3, "C#5"), (4.5, "G#4"), (9, "A4"), (15, "F#5"), (16.5, "E5"), (21, "C#5"), (27, "D5"), (28.5, "C#5"), (30, "F#4"), (39, "G#4"), (40, "B4"), (41.5, "E5"), (63, "E5"), (64.5, "C#5"), (69, "F#5"), (75, "D5"), (76, "B4"), (77.5, "F#4"), (88, "G#4"), (89.5, "B4"), (99, "F4"), (100.5, "G#4"), (102, "C#5")]
    for k, (at, p) in enumerate(steps):
        m.play(felt, p, at, 4, 0.36 if k % 3 == 0 else 0.28, 1.0, 0.1 if k % 2 else -0.1)
        if k % 3 == 0:
            m.play(felt, midi(p) - 24, at + 0.02, 5, 0.22, 1.0, -0.2)
    m.line(horn, KING[:8], 44, 0.40, 0.9, 0.25, "far", 4 - 12, stretch=1.45, hold=0.97, attack=0.5, release=1.8, bright=0.18, players=2)
    m.line(horn, KING[8:], 78 - 12 * 1.45, 0.34, 0.9, 0.25, "far", 4 - 12, stretch=1.45, hold=0.97, attack=0.5, release=1.8, bright=0.18, players=2)
    held(m, strings, ["C#6 F#6", "A5 E6", "D6 F#6", "B5 G#6"], 48, 12, 0.09, 0.8, "far", 2, bright=0.9, attack=4, release=5, players=4)
    for _ in range(26):
        m.play(celesta, m.rng.choice(notes("C#7 F#6 G#6 A6 E6 B6")), m.rng.uniform(0, 104), 1, m.rng.uniform(0.04, 0.10), 0.8, m.rng.uniform(-0.9, 0.9), "far")
    return m, r, -22


# =========================================================================== toybox
def frozen_toybox_valley():
    """What the Toys Remember. G minor, a march for soldiers of tin. In the middle, in E flat, the room they stood in. Afterwards the springs run down one by one."""
    m = Mix(192, 90, 27)
    r = rooms(127, 1.7, 0.4, 4.2, 0.42, 0.85)
    march = [(0, .75, "D5"), (.75, .25, "D5"), (1, 1, "G5"), (2, .75, "F#5"), (2.75, .25, "G5"), (3, 1, "A5"), (4, .75, "Bb5"), (4.75, .25, "A5"), (5, 1, "G5"), (6, 2, "D5"), (8, .75, "Eb5"), (8.75, .25, "D5"), (9, 1, "C5"), (10, .75, "G5"), (10.75, .25, "F5"), (11, 1, "Eb5"),
             (12, 1, "D5"), (13, 1, "C5"), (14, 2, "A4"), (16, .75, "D5"), (16.75, .25, "D5"), (17, 1, "G5"), (18, .75, "A5"), (18.75, .25, "Bb5"), (19, 1, "D6"), (20, 1, "Bb5"), (21, 1, "G5"), (22, 2, "Eb5"), (24, 1, "C5"), (25, .5, "Eb5"), (25.5, .5, "G5"), (26, 1, "F#5"), (27, 1, "A5"), (28, 3, "G5")]
    under = [("G2", "G3 Bb3 D4"), ("G2", "G3 Bb3 D4"), ("C3", "G3 C4 Eb4"), ("D3", "F#3 C4 D4"), ("G2", "G3 Bb3 D4"), ("Eb3", "G3 Bb3 Eb4"), None, ("G2", "G3 Bb3 D4")]
    trio = [(0, 2, "G4"), (2, 1, "Bb4"), (3, 1, "Eb5"), (4, 3, "D5"), (7, 1, "Bb4"), (8, 2, "C5"), (10, 1, "Eb5"), (11, 1, "G5"), (12, 4, "D5"), (16, 2, "C5"), (18, 1, "Ab4"), (19, 1, "C5"), (20, 2, "Bb4"), (22, 2, "G4"), (24, 1, "Ab4"), (25, 1, "C5"), (26, 1, "Eb5"), (27, 1, "F5"), (28, 3.8, "D5")]
    room_ = [("Eb2", "Bb3 Eb4 G4"), ("D2", "Bb3 D4 F4"), ("C3", "G3 C4 Eb4"), ("G2", "G3 Bb3 D4"), ("Ab2", "Ab3 C4 Eb4"), ("G2", "Bb3 Eb4 G4"), ("F2", "Ab3 C4 Eb4"), ("Bb2", "Ab3 Bb3 D4 F4")]

    def feet(at, v, bars=8, slack=0.0):
        for i in range(bars):
            t = at + i * 4
            for k, (b, c) in enumerate([under[i % 8]] * 2 if under[i % 8] else [("C3", "G3 C4 Eb4"), ("D3", "F#3 C4 D4")]):
                m.play(reed, midi(b) - (0 if k == 0 or under[i % 8] is None else 5), t + k * 2 + slack * i, 0.8, 0.40 * v, 0.9, -0.2, kind="bassoon")
                m.play(pluck, c, t + k * 2 + 1 + slack * i, 0.6, 0.26 * v, 0.9, 0.2, kind="pizz")
                for j, x in ((0, .30), (1, .16), (1.5, .11), (1.75, .13)):                                        # a drum the size of a teacup
                    m.play(drum, 74, t + k * 2 + j + slack * i, 1, x * v, 0.6, 0.35, "hall", drop=0.1, decay=0.05, skin=1.1)

    feet(0, 0.55, 2)
    feet(8, 0.75)
    m.line(music_box, march, 8, 0.44, 1.0, 0.1, shift=12.10, hold=1.3)
    feet(40, 1.0)
    m.line(flute, march, 40, 0.36, 0.9, 0.2, shift=12, hold=0.82, breath=0.12)
    m.line(reed, march, 40, 0.30, 0.8, -0.2, shift=0, kind="clarinet", hold=0.85)
    for i, (b, c) in enumerate(room_ * 2):                                                                        # the room, warm
        at = 72 + i * 4
        m.play(felt, midi(b) + (12 if midi(b) < 40 else 0), at, 3.7, 0.36, 1.0, -0.2)
        for k in range(3):
            m.play(felt, c, at + 1 + k, 0.95, 0.17, 1.0, 0)
        m.play(strings, c, at, 4.2, 0.22 + 0.14 * (i >= 8), 0.9, 0, "hall", bright=0.35, attack=0.8, release=1.4, sordino=i < 8)
    m.line(felt, trio, 72, 0.44, 1.0, 0.1, shift=12, hold=1.05)
    m.line(solo, trio, 104, 0.56, 0.95, 0.1, slur=True, body=VIOLIN, bright=0.45, attack=0.14)
    m.line(solo, [(0, 4, "Eb3"), (4, 4, "F3"), (8, 4, "G3"), (12, 4, "Bb3"), (16, 4, "Ab3"), (20, 4, "G3"), (24, 4, "F3"), (28, 4, "F3")], 104, 0.40, 0.9, -0.25, slur=True, body=CELLO, bright=0.4)
    feet(136, 0.85)
    m.line(music_box, march, 136, 0.44, 1.0, 0.1, shift=12.10, hold=1.3)
    m.line(flute, part(march, 0, 16), 136, 0.28, 0.9, 0.25, "far", 12, hold=0.82)
    t = 168.0
    for i, x in enumerate(march[:21]):                                                                         # and they stop
        m.play(music_box, midi(x[2]) + 12.10, t, 2, 0.40 - 0.013 * i, 1.0, 0.1)
        if x[1] >= 1 and i < 14:
            m.play(drum, 74, t, 1, 0.16, 0.6, 0.35, "hall", drop=0.1, decay=0.05, skin=1.1)
        t += x[1] * (1 + 0.05 * i) * 0.72
    return m, r, -20.5


# =========================================================================== tundra
def gift_tundra():
    """Long Way Home. D major. White as far as one can see, a horn that knows the way, a guitar for company, and at the top of the last rise the lights."""
    m = Mix(160, 72, 28)
    r = rooms(128, 2.8, 0.35, 5.5, 0.5, 0.8)
    weather(m, 0.014, low=360, high=2000, gusts=0.10)
    A = [("D2", "A3 D4 F#4"), ("F#2", "A3 D4 E4"), ("G2", "B3 D4 G4"), ("A2", "A3 D4 E4"), ("B2", "B3 D4 F#4"), ("G2", "B3 D4 A4"), ("E2", "B3 D4 G4"), ("A2", "A3 C#4 E4")]
    B = [("B2", "B3 D4 F#4"), ("A2", "A3 C#4 E4"), ("G2", "G3 B3 D4"), ("F#2", "A3 D4 F#4"), ("E2", "G3 B3 E4"), ("F#2", "A3 C#4 F#4"), ("G2", "B3 D4 G4"), ("A2", "A3 D4 E4")]
    way = [(0, 2, "D4"), (2, 1, "A4"), (3, 1, "F#4"), (4, 3, "E4"), (7, 1, "F#4"), (8, 2, "G4"), (10, 1, "B4"), (11, 1, "D5"), (12, 4, "A4"), (16, 2, "B4"), (18, 1, "F#4"), (19, 1, "D4"), (20, 2, "G4"), (22, 1, "A4"), (23, 1, "B4"), (24, 2, "G4"), (26, 1, "F#4"), (27, 1, "D4"), (28, 3.8, "E4")]
    home = way[:-3] + [(26, 1, "A4"), (27, 1, "C#5"), (28, 3.8, "D5")]
    far = [(0, 3, "F#5"), (3, 1, "D5"), (4, 3, "E5"), (7, 1, "C#5"), (8, 2, "D5"), (10, 2, "B4"), (12, 4, "A4"), (16, 2, "G4"), (18, 1, "B4"), (19, 1, "E5"), (20, 2, "C#5"), (22, 1, "A4"), (23, 1, "F#4"), (24, 1, "G4"), (25, 1, "B4"), (26, 2, "D5"), (28, 4, "E5")]

    def guitar(at, chords, v):
        for i, (b, c) in enumerate(chords):
            ps = [midi(b), *notes(c)]
            m.play(pluck, ps[0], at + i * 4, 3.5, 0.46 * v, 0.9, -0.2, kind="guitar")
            for k, o in enumerate((2, 1, 3, 2, 1, 3, 2)):
                m.play(pluck, ps[o], at + i * 4 + 0.5 + k * 0.5, 2, (0.28 if k == 3 else 0.21) * v, 0.9, -0.1, kind="guitar")

    held(m, strings, ["D3 A3 D4 A4", "D3 A3 E4 A4"], 0, 8, 0.24, 0.9, "far", 1.5, bright=0.3, attack=2.5, release=3.0)
    guitar(8, A[:2], 0.7)
    guitar(16, A, 0.85)
    m.line(horn, way, 16, 0.50, 0.95, 0.05, "far", hold=0.98, attack=0.16, release=0.9, bright=0.3, players=2)
    guitar(48, A, 1.0)
    m.line(flute, home, 48, 0.38, 0.9, 0.2, "hall", 12, breath=0.14)
    held(m, strings, [c for _, c in A], 48, 4, 0.22, 0.9, "hall", 0.3, bright=0.3, attack=1.2, release=1.6)
    held(m, strings, [f"{b} {c}" for b, c in B], 80, 4, 0.38, 0.95, "hall", 0.3, bright=0.4, attack=0.9, release=1.4)
    m.line(solo, far, 80, 0.52, 0.9, 0.12, slur=True, body=VIOLIN, bright=0.5, attack=0.14)
    m.line(solo, [(0, 4, "D4"), (4, 4, "C#4"), (8, 4, "B3"), (12, 4, "D4"), (16, 4, "B3"), (20, 4, "A3"), (24, 4, "B3"), (28, 4, "C#4")], 80, 0.40, 0.9, -0.2, slur=True, body=CELLO, bright=0.45)
    guitar(112, A, 1.0)
    held(m, strings, [f"{b} {c}" for b, c in A], 112, 4, 0.46, 0.95, "hall", 0.3, bright=0.5, attack=0.7, release=1.3)
    m.line(horn, home, 112, 0.66, 0.95, 0, "far", hold=0.98, attack=0.12, release=0.9, bright=0.5, players=4)
    m.line(strings, home, 112, 0.42, 0.9, 0.1, "hall", 12, hold=1.03, bright=0.55, attack=0.18, release=0.6)
    for at in (112, 120, 128, 136):
        m.play(drum, 38, at, 1, 0.42, 0.9, 0, "far", decay=1.1, skin=0.08)
        m.play(sleigh, 70, at + 2, 1, 0.30, 0.6, 0.4, "far")
    held(m, strings, ["D3 A3 D4 F#4 A4", "G2 D3 B3 D4 A4", "D3 A3 D4 E4 A4"], 144, 5.33, 0.24, 0.9, "far", 1.5, bright=0.3, attack=1.6, release=3.0)
    m.line(flute, [(0, 2, "D5"), (2, 1, "A5"), (3, 1, "F#5"), (4, 6, "E5")], 146, 0.24, 0.9, 0.25, "far", breath=0.18)
    return m, r, -20


# =========================================================================== aurora
def aurora_glacier():
    """Green Fire over Blue Ice. No beat; chords that change by thirds, as the light does. Voices without words, harps drawn like curtains, and the ice turning over in its sleep."""
    m = Mix(112, 54, 29)
    r = rooms(129, 6.0, 0.25, 11.0, 0.8, 0.4, 1.1, 0.06)
    weather(m, 0.012, low=300, high=2200, gusts=0.06)
    sky = ["C3 G3 D4 F#4 B4", "E3 B3 F#4 G#4 D#5", "Ab2 Eb3 Bb3 D4 G4", "C3 G3 E4 F#4 B4", "A2 E3 B3 C#4 G#4", "F2 C3 G3 B3 E4", "Db3 Ab3 Eb4 G4 C5", "G2 D3 A3 B3 F#4"]
    for i, c in enumerate(sky):
        at, ps = i * 14, notes(c)
        m.play(pad, c, at, 14, 0.30, 0.75, 0, "far", attack=5.0, release=6.5, bright=0.42, sweep=0.75)
        m.play(sub, ps[0] - 12, at + 1, 11, 0.36, 0.8, 0, "dry", attack=4, release=5)
        m.play(choir, ps[2:], at + 3, 9, 0.26 * arc((i + .5) / 8, 0.6, 0.6), 0.9, 0, "far", vowel="u" if i % 2 else "o", attack=3.5, release=5.0, voices=7)
        run = [p + 12 * o for o in (0, 1, 2) for p in ps[1:]]                                                    # a curtain drawn from one side of the sky to the other
        for turn, back in ((5.0, False), (10.0, True)):
            row = run[::-1] if back else run
            for k, p in enumerate(row):
                m.play(pluck, p, at + turn + k * 0.16 + 0.004 * k * k, 3, 0.10 + 0.10 * np.sin(k / len(row) * np.pi), 0.8, (-0.8 + 1.6 * k / len(row)) * (-1 if back else 1), "far", kind="harp")
    song = [(0, 6, "B4"), (6, 4, "F#5"), (10, 4, "D5"), (14, 7, "G#5"), (21, 5, "D#5"), (28, 6, "D5"), (34, 3, "Bb4"), (37, 5, "G5"), (42, 8, "F#5"), (50, 4, "E5")]
    m.line(choir, song, 14, 0.34, 0.9, 0.1, "far", 0, hold=1.05, vowel="a", attack=1.4, release=2.6, voices=6)
    m.line(choir, song, 14, 0.18, 0.8, -0.2, "far", 12, hold=1.05, vowel="u", attack=1.8, release=2.6, voices=5)
    m.line(solo, [(0, 6, "C#5"), (6, 5, "E5"), (11, 3, "B4"), (14, 7, "C5"), (21, 4, "G4"), (25, 3, "B4"), (28, 8, "Eb5"), (36, 4, "C5"), (42, 8, "D5"), (50, 4, "B4")], 56, 0.34, 0.8, 0.2, "far", slur=True, body=VIOLIN, bright=0.6, attack=0.7, release=1.6)
    for at, a, b, long, v, pan in ((10, 58, 41, 5, 0.40, -0.5), (39, 49, 62, 4.5, 0.34, 0.6), (72, 65, 44, 6, 0.38, 0.2), (97, 52, 39, 5, 0.36, -0.6)):
        _whale(m, at, a, b, long, v, pan)
    for _ in range(40):
        i = int(m.rng.integers(0, 8))
        m.play(glock, float(m.rng.choice(notes(sky[i])[2:])) + 24, i * 14 + m.rng.uniform(1, 13), 1, m.rng.uniform(0.04, 0.10), 0.8, m.rng.uniform(-0.9, 0.9), "far")
    return m, r, -21


# =========================================================================== pines
def frosted_pine_valley():
    """Evening in the Pines. E dorian, three-four; the tune could be four hundred years old and is not. Guitar, fiddle, a few men who hum because they do not know the words."""
    m = Mix(204, 92, 30)
    r = rooms(130, 1.9, 0.5, 4.2, 0.42, 0.85)
    weather(m, 0.012, low=300, high=1700, gusts=0.10)
    prog = [("E2", "B3 E4 G4"), ("E2", "B3 E4 G4"), ("D3", "A3 D4 F#4"), ("D3", "A3 D4 F#4"), ("G2", "B3 D4 G4"), ("D3", "A3 D4 F#4"), ("A2", "A3 C#4 E4"), ("A2", "A3 D4 E4"),
            ("E2", "B3 E4 G4"), ("G2", "B3 D4 G4"), ("D3", "A3 D4 F#4"), ("B2", "B3 D4 F#4"), ("C3", "G3 C4 E4"), ("D3", "A3 D4 F#4"), ("E2", "B3 E4 G4"), ("E2", "B3 E4 F#4")]
    carol = [(0, 2, "E4"), (2, 1, "G4"), (3, 2, "B4"), (5, 1, "A4"), (6, 1, "F#4"), (7, 1, "G4"), (8, 1, "A4"), (9, 3, "D4"), (12, 2, "G4"), (14, 1, "B4"), (15, 2, "D5"), (17, 1, "B4"), (18, 1, "C#5"), (19, 1, "B4"), (20, 1, "A4"), (21, 3, "E5"),
             (24, 2, "E5"), (26, 1, "D5"), (27, 2, "B4"), (29, 1, "G4"), (30, 1, "A4"), (31, 1, "B4"), (32, 1, "A4"), (33, 3, "F#4"), (36, 2, "G4"), (38, 1, "E4"), (39, 1, "F#4"), (40, 1, "A4"), (41, 1, "F#4"), (42, 5.6, "E4")]
    alto = [(0, 3, "B3"), (3, 3, "E4"), (6, 3, "D4"), (9, 3, "A3"), (12, 3, "D4"), (15, 3, "F#4"), (18, 3, "E4"), (21, 3, "A4"), (24, 3, "G4"), (27, 3, "D4"), (30, 3, "F#4"), (33, 3, "D4"), (36, 3, "E4"), (39, 3, "D4"), (42, 5.6, "B3")]
    for turn in range(4):
        for i, (b, c) in enumerate(prog):
            at = 6 + turn * 48 + i * 3
            ps = notes(c)
            v = (0.8, 0.95, 0.75, 1.0)[turn]
            m.play(pluck, b, at, 2.8, 0.46 * v, 0.9, -0.2, kind="guitar")
            for k, o in ((0.5, 0), (1, 1), (1.5, 2), (2, 1), (2.5, 0)):
                m.play(pluck, ps[o], at + k, 1.6, (0.26 if k == 1 else 0.19) * v, 0.9, -0.1, kind="guitar")
            if turn in (1, 3):
                m.play(pluck, midi(b) - (12 if midi(b) > 46 else 0), at, 2, 0.40, 0.9, 0.1, kind="bass")
            if turn == 2:
                m.play(choir, up(c, -12), at, 3.2, 0.30, 0.9, 0, "far", vowel="m", attack=0.5, release=1.0, voices=6)
            if turn == 3:
                m.play(strings, c, at, 3.2, 0.28 * arc((i + .5) / 16, 0.6), 0.9, 0, "hall", bright=0.35, attack=0.7, release=1.2)
    for k, p in enumerate(notes("E2 B3 E4 G4 B4 E5")):
        m.play(pluck, p, 0.5 + k * 0.14, 4, 0.34, 0.9, -0.2, kind="guitar")
    m.line(pluck, [(0, 1, "G4"), (1, 1, "F#4"), (2, 1, "D4")], 3, 0.32, 0.9, -0.1, kind="guitar")
    m.line(flute, carol, 6, 0.36, 0.9, 0.2, "hall", 12, breath=0.18, hold=0.96)
    m.line(solo, carol, 54, 0.54, 0.95, 0.12, slur=True, body=VIOLIN, bright=0.5, attack=0.10, breath=0.04)
    m.line(solo, alto, 54, 0.34, 0.9, -0.25, slur=True, body=CELLO, bright=0.4)
    m.line(choir, carol, 102, 0.42, 0.95, 0, "far", -12, hold=1.04, vowel="m", attack=0.18, release=0.7, voices=7)
    m.line(solo, carol, 150, 0.50, 0.9, 0.15, slur=True, body=VIOLIN, bright=0.55, attack=0.10, breath=0.04)
    m.line(flute, alto, 150, 0.26, 0.8, 0.35, "far", 12, breath=0.16)
    m.line(solo, alto, 150, 0.36, 0.9, -0.25, shift=-12, slur=True, body=CELLO, bright=0.4)
    m.play(strings, "E3 B3 F#4", 195, 7, 0.18, 0.9, 0, "far", bright=0.25, attack=1.5, release=3)
    return m, r, -20.5


# =========================================================================== crystal river
def solstice_crystal_caverns():
    """The River Under the Mountain. B flat minor that keeps finding its way into D flat major. The harp is the water and never stops; the cello is whoever walks beside it; the stars are in the stone."""
    m = Mix(144, 66, 31)
    r = rooms(131, 5.0, 0.2, 9.0, 0.7, 0.55, 1.05, 0.1)
    dark = [("Bb1", "F3 Bb3 Db4 C5"), ("Gb2", "Db3 Bb3 F4 Bb4"), ("Db2", "Ab3 Db4 F4 Ab4"), ("C2", "Ab3 C4 Eb4 Ab4"), ("Eb2", "Gb3 Bb3 F4 Bb4"), ("Gb2", "Gb3 Bb3 Db4 F4"), ("Ab1", "Eb3 Ab3 Db4 Eb4"), ("Ab1", "Eb3 Ab3 C4 Eb4")]
    light = [("Db2", "Ab3 Db4 F4 Ab4"), ("F2", "A3 C4 F4 A4"), ("Bb1", "F3 Bb3 Db4 F4"), ("Gb2", "Gb3 Bb3 Db4 F4"), ("Eb2", "Gb3 Bb3 Eb4 Gb4"), ("F2", "Ab3 Db4 F4 Ab4"), ("Gb2", "Gb3 Bb3 Eb4 Gb4"), ("Ab1", "Eb3 Ab3 C4 Gb4")]
    road = dark[:4] + dark + light + dark + light
    for i, (b, c) in enumerate(road):
        at, ps = i * 4, notes(c)
        v = arc((i + .5) / 36, 0.72, 0.55)
        for k in range(12):                                                                                   # the water
            o = (0, 1, 2, 3, 2, 1, 0, 2, 1, 3, 2, 1)[k] if i % 2 else (0, 2, 1, 3, 2, 1, 0, 1, 2, 3, 1, 2)[k]
            m.play(pluck, ps[o], at + k / 3, 1.6, (0.25 if k % 6 == 0 else 0.17) * v, 0.9, -0.45 + 0.9 * (k / 11), "hall", kind="harp")
        m.play(sub, midi(b) + (0 if midi(b) > 34 else 12), at, 3.8, 0.28 * v, 0.8, 0, "dry", attack=0.8, release=1.4)
        m.play(strings, [midi(b) + 12, midi(b) + 19], at, 4.2, 0.24 * v, 0.9, -0.1, "hall", bright=0.2, attack=1.0, release=1.6)
        for _ in range(2):                                                                                    # the stars
            m.play(glock if m.rng.random() < .5 else vibes, float(m.rng.choice(ps[1:])) + (24 if m.rng.random() < .7 else 12), at + m.rng.uniform(0, 4), 2, m.rng.uniform(0.06, 0.13), 0.8, m.rng.uniform(-0.9, 0.9), "far")
    walk = [(0, 3, "Db4"), (3, 1, "C4"), (4, 2, "Bb3"), (6, 2, "F4"), (8, 3, "Ab4"), (11, 1, "F4"), (12, 4, "Eb4"), (16, 2, "Gb4"), (18, 1, "F4"), (19, 1, "Eb4"), (20, 2, "Db4"), (22, 2, "Bb3"), (24, 3, "Eb4"), (27, 1, "Db4"), (28, 4, "C4")]
    open_ = [(0, 3, "F4"), (3, 1, "Ab4"), (4, 3, "A4"), (7, 1, "C5"), (8, 3, "Db5"), (11, 1, "C5"), (12, 4, "Bb4"), (16, 2, "Gb4"), (18, 2, "Bb4"), (20, 3, "Ab4"), (23, 1, "F4"), (24, 2, "Eb4"), (26, 2, "Gb4"), (28, 4, "Eb4")]
    m.line(solo, walk, 16, 0.58, 0.95, -0.05, slur=True, body=CELLO, bright=0.45, attack=0.2, breath=0.03)
    m.line(solo, open_, 48, 0.60, 0.95, -0.05, slur=True, body=CELLO, bright=0.5, attack=0.18, breath=0.03)
    held(m, choir, ["F4 Ab4", "F4 A4", "F4 Bb4", "F4 Bb4", "Gb4 Bb4", "F4 Ab4", "Gb4 Bb4", "Gb4 C5"], 48, 4, 0.26, 0.9, "far", 0.5, vowel="u", attack=1.4, release=2.4)
    m.line(solo, walk, 80, 0.46, 0.9, 0.2, "far", 12, slur=True, body=VIOLIN, bright=0.5, attack=0.2)
    m.line(choir, open_, 112, 0.36, 0.9, 0.1, "far", 12, hold=1.05, vowel="a", attack=0.8, release=1.8, voices=6)
    m.line(solo, open_, 112, 0.54, 0.9, -0.1, slur=True, body=CELLO, bright=0.45, attack=0.2)
    held(m, choir, ["Db4 F4 Ab4", "C4 F4 A4", "Db4 F4 Bb4", "Db4 Gb4 Bb4", "Bb3 Eb4 Gb4", "Db4 F4 Ab4", "Bb3 Eb4 Gb4", "C4 Eb4 Ab4"], 112, 4, 0.34, 0.9, "far", 0.5, vowel="o", attack=1.0, release=2.0)
    return m, r, -20.5


PIECES = {
    "candy_cane_canyon": ("Sugar on the Wind", candy_cane_canyon),
    "shattered_ornament_peaks": ("Splinters of Light", shattered_ornament_peaks),
    "gingerbread_canyon": ("Cinnamon Hour", gingerbread_canyon),
    "clockwork_frostwood_gorge": ("Teeth and Steam", clockwork_frostwood_gorge),
    "starlight_tinsel_canopy": ("Under the Tinsel", starlight_tinsel_canopy),
    "midnight_astral_snowfield": ("Snow for Nobody", midnight_astral_snowfield),
    "frozen_toybox_valley": ("What the Toys Remember", frozen_toybox_valley),
    "gift_tundra": ("Long Way Home", gift_tundra),
    "aurora_glacier": ("Green Fire over Blue Ice", aurora_glacier),
    "frosted_pine_valley": ("Evening in the Pines", frosted_pine_valley),
    "solstice_crystal_caverns": ("The River Under the Mountain", solstice_crystal_caverns),
}
