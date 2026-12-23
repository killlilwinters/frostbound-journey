"""The music of the twelve fairy-tale lands. Every piece is written here note by note and played by synth.py.

One tune runs through all of them: the waltz that Bram the toymaker built into a music box for a wedding that never took place (docs/spec/AM9_stories.md). Its
nineteenth note is a C natural in D major, "a little sad, as if somebody were waiting for the next note". Each land remembers it in its own way: the birches in full,
the fjord in minor and very slowly, the reef only as single drops, the abbey as a prayer, the peaks hardly at all.
"""
from __future__ import annotations

import numpy as np

from synth import (CELLO, SR, VIOLIN, Mix, axis, bell, bump, celesta, choir, crackle, drum, felt, flute, glass, glock, horn,  marimba, midi, music_box, notes, organ, pad, pluck, reed, room, shaker,
                   shaped_noise, sleigh, solo, strings, sub, tick, vibes, wind)

WALTZ = [(0, 2, "A4"), (2, 1, "F#4"), (3, 2, "G4"), (5, 1, "E4"), (6, 1, "F#4"), (7, 1, "A4"), (8, 1, "D5"), (9, 3, "C#5"),
         (12, 2, "B4"), (14, 1, "G4"), (15, 2, "A4"), (17, 1, "F#4"), (18, 1, "E4"), (19, 1, "G4"), (20, 1, "C#5"), (21, 3, "D5"),
         (24, 2, "E5"), (26, 1, "D5"), (27, 2, "C5", 0.86), (29, 1, "B4"), (30, 1, "A4"), (31, 1, "B4"), (32, 1, "D5"), (33, 3, "F#5"),
         (36, 2, "E5"), (38, 1, "C#5"), (39, 2, "D5"), (41, 1, "B4"), (42, 1, "A4"), (43, 1, "B4"), (44, 1, "C#5"), (45, 3, "D5")]
# bass and chord of each of its sixteen bars
UNDER = [("D3", "F#3 A3 D4"), ("E3", "G3 B3 D4"), ("F#3", "A3 D4"), ("A2", "E3 A3 C#4"), ("G2", "D3 G3 B3"), ("F#2", "D3 A3 D4"), ("A2", "G3 C#4 E4"), ("D3", "F#3 A3 D4"),
         ("B2", "D3 G3 B3"), ("C3", "E3 G3 C4"), ("G2", "D3 G3 B3"), ("B2", "D3 F#3 B3"), ("A2", "E3 A3 C#4"), ("G2", "D3 G3 B3"), ("A2", "E3 G3 C#4"), ("D3", "F#3 A3 D4")]


def minor(tune):
    """The same tune in the parallel minor. The leading note before the last step home stays sharp."""
    low = {6: -1, 11: -1, 1: -1}
    out = []
    for i, x in enumerate(tune):
        p = midi(x[2])
        lead = p % 12 == 1 and i + 1 < len(tune) and midi(tune[i + 1][2]) % 12 == 2
        out.append((x[0], x[1], p + (0 if lead else low.get(int(p % 12), 0)), *x[3:]))
    return out


def part(tune, start, end):
    return [(x[0] - start, *x[1:]) for x in tune if start <= x[0] < end]


def up(chord, by):
    return [midi(x) + by for x in (chord.split() if isinstance(chord, str) else chord)]


def arc(x, top=0.5, low=0.55):
    """A swell over 0..1 with its height at `top`."""
    x = x / top if x < top else (1 - x) / (1 - top)
    return low + (1 - low) * np.sin(np.clip(x, 0, 1) * np.pi / 2)


def broken(m, voice, chords, at, bar, order, step, vel=0.5, gain=1.0, pan=0.0, bus="hall", ring=2.0, swell=True, **how):
    """Chord by chord, one note after the other. `order` picks the notes of the chord, counting on into the next octave."""
    for i, c in enumerate(chords):
        ps = notes(c) if isinstance(c, str) else c
        for k, o in enumerate(order):
            if o is None:
                continue
            p = ps[o % len(ps)] + 12 * (o // len(ps))
            v = vel * (0.82 + 0.18 * np.sin((k + 0.5) / len(order) * np.pi)) * (arc((i + 0.5) / len(chords)) if swell else 1)
            m.play(voice, p, at + i * bar + k * step, step * ring, v, gain, pan + 0.12 * ((k % 3) - 1), bus, **how)


def held(m, voice, chords, at, bar, vel=0.4, gain=1.0, bus="hall", overlap=0.35, pan=0.0, **how):
    for i, c in enumerate(chords):
        m.play(voice, c, at + i * bar, bar + overlap, vel * arc((i + 0.5) / len(chords), low=0.7), gain, pan, bus, **how)


def weather(m, gain, **how):
    x = wind(m.seconds, m.rng, **how)
    out = m.bus("dry")
    n = min(x.shape[1], m.n)
    out[:, :n] += x[:, :n] * gain


def rooms(seed, hall=2.6, dark=0.35, far=5.0, wet=0.55, dry=0.75, far_wet=0.95, far_dry=0.15):
    rng = np.random.default_rng(seed)
    return {"hall": (room(hall, dark, rng), wet, dry), "far": (room(far, dark + 0.1, rng, 0.045), far_wet, far_dry), "dry": (room(0.3, 0.5, rng), 0, 1.0)}


# =========================================================================== 1
def sleigh_bell_woods():
    """Chimes of the Silver Canopy. G major, three-four. Wind chimes, then the waltz: celesta first, a cello under it the second time, high strings to end."""
    m = Mix(186, 96, 1)
    r = rooms(101, 2.4, 0.25, 4.2)
    s = 5                                                                       # the waltz is written in D, this is G
    weather(m, 0.012, low=500, high=3200, gusts=0.10)
    ladder = ["G4 B4 D5 A5", "E4 B4 D5 G5", "C5 E5 G5 B5", "D5 F#5 A5 C6"]
    for i in range(4):
        broken(m, celesta, [ladder[i]], i * 6, 6, (0, 1, 2, 3, None, 5, 4, 2, None, 3, 1, None), 0.5, 0.30, 0.8, bus="far", ring=3, swell=False)
    held(m, strings, ["G5 D6", "B5 E6", "C6 G6", "A5 D6"], 0, 6, 0.10, 0.9, "far", bright=0.8, attack=2.0, release=2.4)
    for i in range(16):                                                          # first time: celesta, harp
        b, c = UNDER[i]
        at = 24 + i * 3
        m.play(pluck, midi(b) + s, at, 3, 0.42, 0.9, -0.25, kind="harp")
        for k in (1, 2):
            m.play(pluck, up(c, s), at + k, 1.6, 0.20, 0.8, -0.1, kind="harp")
        if i % 2 == 0:
            m.play(sleigh, 70, at, 1, 0.35, 0.5, 0.5, "far")
    m.line(celesta, WALTZ, 24, 0.46, 1.0, 0.1, "hall", s + 12, hold=1.4)
    for i in range(16):                                                          # second time: the cello has it, the section swells
        b, c = UNDER[i]
        at = 72 + i * 3
        m.play(pluck, midi(b) + s, at, 3, 0.50, 0.9, -0.3, kind="harp")
        for k, p in enumerate(up(c, s + 12)):
            m.play(pluck, p, at + 0.5 + k * 0.5, 2, 0.24, 0.8, 0.25, kind="harp")
        m.play(strings, up(c, s), at, 3.1, 0.20 + 0.16 * arc(i / 15, 0.72, 0.2), 0.85, 0, "hall", bright=0.45, attack=0.5, release=0.8)
        m.play(sleigh, 70, at, 1, 0.45, 0.5, 0.5, "far")
        if i % 4 == 3:
            m.play(glock, up(c, s + 24)[-1], at + 1, 2, 0.16, 0.7, -0.5, "far")
    m.line(solo, WALTZ, 72, 0.62, 1.0, -0.12, "hall", s - 12, slur=True, body=CELLO, bright=0.5)
    m.line(flute, part(WALTZ, 24, 48), 96, 0.24, 0.8, 0.35, "hall", s, breath=0.14)
    for i, (b, c) in enumerate(UNDER[12:] + UNDER[12:16]):                        # and lets it go
        at = 120 + i * 3
        m.play(strings, up(c, s + 12), at, 3.2, 0.20 * (1 - i / 12), 0.9, 0, "far", bright=0.6, attack=1.0, release=2.0)
    m.line(celesta, part(WALTZ, 36, 48), 126, 0.34, 0.9, 0.1, "far", s + 12, hold=1.6)
    held(m, strings, ["G5 D6 G6", "C6 E6 B6", "B5 D6 A6", "G5 D6 B6"], 144, 9, 0.12, 0.9, "far", bright=0.9, attack=3.0, release=3.5)
    for i in range(7):
        broken(m, celesta, [ladder[(i * 3) % 4]], 148 + i * 5, 5, (3, 1, None, 2, None, 0), 0.75, 0.22 - 0.014 * i, 0.8, bus="far", ring=3, swell=False)
    for t in (24, 72, 120, 150):
        m.play(sleigh, 70, t, 1, 0.6, 0.6, -0.4, "far")
    return m, r, -20.5


# =========================================================================== 2
def bellflower_ice_meadow():
    """Lullaby of the Frozen Bloom. E flat, very slow. Glass, a felt piano that hesitates, a flute from the other side of the valley."""
    m = Mix(124, 62, 2)
    r = rooms(102, 3.0, 0.3, 6.0, 0.6, 0.7)
    chords = ["Eb4 Bb4 F5", "C4 G4 Eb5", "Ab3 Eb4 C5", "Bb3 F4 D5", "Eb4 G4 D5", "F4 A4 C5", "Ab3 Eb4 G4 C5", "Bb3 F4 Ab4 D5"]
    held(m, glass, chords[:4], 0, 4, 0.30, 0.8, "far", 1.0)
    rock = [("Eb3", "Bb3 G4"), ("C3", "G3 Eb4"), ("Ab2", "Eb3 C4"), ("Bb2", "F3 D4"), ("Eb3", "Bb3 G4"), ("F3", "C4 A4"), ("Ab2", "Eb3 C4 G4"), ("Bb2", "F3 Ab3 D4")]
    song = [(0, 1.5, "Bb4"), (1.5, 0.5, "C5"), (2, 2, "G4"), (4, 1.5, "Eb5"), (5.5, 0.5, "D5"), (6, 2, "C5"), (8, 1, "C5"), (9, 1, "Eb5"), (10, 1.5, "G5"), (11.5, 0.5, "F5"), (12, 3.5, "D5"),
            (16, 1.5, "Bb4"), (17.5, 0.5, "C5"), (18, 2, "G5"), (20, 1.5, "F5"), (21.5, 0.5, "Eb5"), (22, 2, "A4"), (24, 1, "C5"), (25, 1, "Bb4"), (26, 1, "Ab4"), (27, 1, "G4"), (28, 3.8, "F4")]
    for turn in range(3):
        at = 16 + turn * 32
        if turn == 2:
            break
        for i, (b, c) in enumerate(rock):
            m.play(felt, b, at + i * 4, 3.6, 0.42, 1.0, -0.2)
            for k, p in enumerate(notes(c)):
                m.play(felt, p, at + i * 4 + 1 + k * 0.5, 2.6, 0.26, 1.0, -0.05)
                m.play(felt, p, at + i * 4 + 3, 1.2, 0.17, 1.0, 0.05)
        if turn == 0:
            m.line(felt, song, at, 0.50, 1.0, 0.12, hold=1.1)
        else:
            m.line(flute, song, at, 0.42, 1.0, 0.3, "far", breath=0.16)
            held(m, strings, [up(c, 0) for _, c in rock], at, 4, 0.30, 0.8, bright=0.35, attack=1.2, release=1.6, sordino=True)
            m.line(glass, [(0, 8, "Bb5"), (8, 8, "G5"), (16, 8, "D6"), (24, 8, "C6")], at, 0.22, 0.7, -0.3, "far")
    # her tune, in four-four and hardly there; then the drops go on falling
    m.line(felt, [(x[0] * 1.0, x[1], x[2]) for x in part(WALTZ, 24, 36)], 82, 0.34, 1.0, 0.1, shift=1, stretch=1.15, hold=1.3)
    held(m, glass, ["Eb4 Bb4 G5", "Db4 Ab4 F5", "Ab3 Eb4 C5", "Eb4 Bb4 D5", "C4 G4 Bb4", "Ab3 Eb4 C5", "Eb4 Bb4 F5"], 80, 6, 0.32, 0.8, "far", 1.5)
    for k in range(46):
        at = 6 + k * 2.5 + m.rng.uniform(-0.6, 0.6)
        i = int(at // 4) % 8
        m.play(glock, m.rng.choice(up(chords[i], 24)[:3]), at % 122, 1, m.rng.uniform(0.05, 0.15), 0.8, m.rng.uniform(-0.8, 0.8), "far")
    return m, r, -21


# =========================================================================== 3
def snowglobe_terraces():
    """Stillness of the Glass Cascade. A lydian. A harp that keeps falling without ever getting down, dulcimer, vibraphone, low reeds, cellos in one long bow."""
    m = Mix(132, 66, 3)
    r = rooms(103, 3.4, 0.22, 6.5, 0.6, 0.65)
    fall = ["A3 E4 A4 B4 E5 G#5", "F#3 C#4 F#4 A4 E5 G#5", "D3 A3 E4 F#4 C#5 G#5", "E3 B3 E4 F#4 B4 D#5", "A3 E4 G#4 B4 C#5 E5", "D3 A3 D#4 F#4 A4 E5", "F#3 C#4 E4 G#4 B4 D#5", "E3 B3 D#4 F#4 A4 C#5"]
    for turn in range(4):
        order = (5, 4, 3, 2, 1, 0, 2, 4) if turn % 2 == 0 else (5, 3, 4, 2, 3, 1, 2, 0)
        broken(m, pluck, fall, turn * 32, 4, order, 0.5, (0.30, 0.38, 0.42, 0.28)[turn], 0.85, 0.2, ring=5, kind="harp")
        for i in range(8):
            m.play(pluck, notes(fall[i])[0] - 12, turn * 32 + i * 4, 4, 0.34, 0.8, -0.3, kind="harp")
    air = [(0, 3, "E5"), (3, 1, "D#5"), (4, 2, "C#5"), (6, 2, "B4"), (8, 3, "F#5"), (11, 1, "E5"), (12, 4, "B4"), (16, 3, "G#5"), (19, 1, "F#5"), (20, 2, "E5"), (22, 2, "D#5"), (24, 2, "C#5"), (26, 2, "E5"), (28, 4, "B4")]
    m.line(pluck, air, 32, 0.52, 0.9, -0.25, kind="dulcimer")
    for x in air:                                                                  # the hammers fall back once or twice on the long notes
        if x[1] >= 3:
            for k, v in ((1, 0.20), (1.5, 0.14), (1.75, 0.10)):
                m.play(pluck, midi(x[2]), 32 + x[0] + k, 1, v, 0.9, -0.25, kind="dulcimer")
    m.line(reed, air, 64, 0.36, 0.9, 0.18, "hall", -12, kind="clarinet", attack=0.12)
    m.line(reed, part(air, 16, 32), 80, 0.24, 0.8, -0.2, "far", 0, kind="oboe", attack=0.1)
    held(m, strings, ["A2 E3 C#4", "F#2 C#3 A3", "D3 A3 F#4", "E3 B3 G#4", "A2 E3 B3", "D3 A3 F#4", "F#2 C#3 G#3", "E2 B2 F#3"], 64, 4, 0.36, 0.95, bright=0.3, attack=1.6, release=2.0)
    held(m, strings, ["A3 E4", "D3 A3 D#4", "F#3 C#4 E4", "E3 B3 E4"], 96, 8, 0.28, 0.9, bright=0.28, attack=2.5, release=3.0)
    m.line(vibes, part(WALTZ, 0, 24), 100, 0.32, 0.9, 0.3, "far", 7, stretch=1.3, hold=2)
    for i in range(16):
        m.play(vibes, notes(fall[i % 8])[4] + 12, i * 8 + 3, 4, 0.13, 0.8, -0.45 if i % 2 else 0.45, "far")
    return m, r, -20.5


# =========================================================================== 4
def candlelit_waxwood():
    """Vigil of the Burning Wax. D dorian. A low figure in the violas that goes round like people round a fire, a lute, brass like smoke, and wax that cracks."""
    m = Mix(136, 72, 4)
    r = rooms(104, 1.9, 0.6, 4.0, 0.5, 0.8)
    m.lay(crackle(m.seconds, m.rng, 7), 0, 0.9, bus="dry")
    round_ = ["D3 A3 F3 A3 E3 A3 F3 A3", "D3 A3 F3 A3 G3 A3 E3 A3", "C3 G3 E3 G3 D3 G3 E3 G3", "Bb2 F3 D3 F3 C3 F3 D3 F3"]
    root = ["D2 A2", "D2 A2", "C2 G2", "Bb1 F2"]
    for bar in range(34):
        c = bar % 4 if bar < 28 else 0
        v = 0.34 * arc(bar / 33, 0.6, 0.5)
        for k, p in enumerate(notes(round_[c])):
            m.play(solo, p + (12 if k % 2 else 0) * 0, bar * 4 + k * 0.5, 0.42, v * (1.15 if k == 0 else 0.85), 0.75, -0.35 if k % 2 else 0.3, "hall", body=CELLO, bright=0.35, attack=0.05, release=0.14, cents=5)
        if bar % 2 == 0 and bar >= 4:
            m.play(horn, root[c], bar * 4, 7.4, 0.32, 0.9, 0, "far", attack=1.6, release=2.0, bright=0.2)
        if bar >= 2:
            m.play(drum, 58, bar * 4, 1, 0.20, 0.8, 0, "hall", decay=0.35, skin=0.12)
            m.play(drum, 82, bar * 4 + 2.5, 1, 0.09, 0.8, 0.2, "hall", decay=0.2, skin=0.2)
    tale = [(0, 1.5, "A4"), (1.5, 0.5, "G4"), (2, 1, "F4"), (3, 1, "E4"), (4, 2.5, "D4"), (6.5, 0.5, "E4"), (7, 1, "F4"), (8, 1.5, "G4"), (9.5, 0.5, "E4"), (10, 1, "C4"), (11, 1, "E4"), (12, 3.5, "D4"),
            (16, 1.5, "A4"), (17.5, 0.5, "B4"), (18, 1, "C5"), (19, 1, "B4"), (20, 1.5, "A4"), (21.5, 0.5, "G4"), (22, 2, "F4"), (24, 1, "E4"), (25, 0.5, "F4"), (25.5, 0.5, "G4"), (26, 1, "E4"), (27, 1, "C4"), (28, 3.5, "D4")]
    m.line(pluck, tale, 16, 0.52, 0.9, 0.22, kind="lute", hold=1.4)
    m.line(solo, tale, 56, 0.50, 0.9, -0.1, slur=True, body=CELLO, bright=0.45)
    m.line(pluck, [(x[0] + 0.5, x[1], midi(x[2]) + 12) for x in tale if x[1] >= 1.5], 56, 0.26, 0.8, 0.45, kind="harp")
    held(m, strings, ["D3 A3 F4", "F3 C4 A4", "C3 G3 E4", "D3 A3 F4"], 56, 8, 0.22, 0.8, bright=0.25, attack=1.5, release=2.0, sordino=True)
    m.line(pluck, minor(part(WALTZ, 0, 24)), 92, 0.42, 0.9, 0.2, kind="lute", hold=1.5)                  # somebody at the fire knows the tune
    for at, p in ((14, "A5"), (30, "F5"), (46, "E5"), (54, "A5"), (70, "C6"), (88, "D6"), (104, "A5"), (118, "F5"), (128, "D6")):
        m.play(glock, p, at, 2, 0.12, 0.8, 0.5 if at % 4 else -0.5, "far")
    return m, r, -21


# =========================================================================== 5
def music_box_glade():
    """The Organ in the Pines. Nothing but an organ, a long way off between the trees, and the air that goes through it. D minor, open fifths, and most of all the pauses."""
    m = Mix(108, 48, 5)
    rng = np.random.default_rng(105)
    r = {"hall": (room(6.5, 0.75, rng, 0.06), 1.0, 0.10), "near": (room(5.0, 0.6, rng, 0.03), 0.9, 0.22), "dry": (room(0.3, 0.5, rng), 0.35, 0.8)}
    weather(m, 0.030, low=210, high=1100, gusts=0.09, whistle=0.012)
    for i, (at, long, p) in enumerate(((0, 14, "D2"), (15, 11, "D2"), (27, 13, "Bb1"), (42, 14, "G1"), (57, 12, "A1"), (70, 15, "D2"), (87, 16, "D2"))):
        m.play(organ, p, at, long, 0.40, 0.9, 0, "hall", ranks=(1, 2), attack=1.2, release=1.6, wind=0.20, lean=9)
    slow_ = [(4, 7, "D4 A4"), (15, 5, "D4 F4 A4"), (21, 4, "C4 G4"), (27, 6, "D4 F4"), (34, 6, "Bb3 F4 A4"), (42, 7, "Bb3 D4 G4"), (50, 5, "G3 D4 E4"), (57, 5, "A3 E4"), (63, 5, "A3 C#4 E4 G4"), (70, 6, "D4 F4 A4"), (87, 8, "D4 A4")]
    for at, long, c in slow_:
        m.play(organ, c, at, long, 0.30, 0.9, 0, "hall", ranks=(1,), kind="flute", attack=0.5, release=1.0, wind=0.16, lean=7)
    # the waltz, much too slow to dance to, on one narrow pipe after another
    voice = minor(WALTZ)
    for start, end, at, stretch, shift in ((0, 12, 15, 1.0, 12), (12, 24, 28, 1.05, 12), (24, 36, 43, 1.05, 0), (36, 48, 58, 1.0, 12)):
        for x in part(voice, start, end):
            m.play(organ, midi(x[2]) + shift, at + x[0] * stretch, x[1] * stretch * 0.98, 0.34 * (0.9 if len(x) < 4 else 1.0), 0.9, 0.12, "near", ranks=(1,), kind="flute", attack=0.16, release=0.5, wind=0.26, lean=5)
    for at, long, p in ((74, 5, "A5"), (80, 5, "G5"), (88, 9, "F5"), (98, 7, "A5")):                              # an answer from farther still
        m.play(organ, p, at, long, 0.16, 0.9, -0.3, "hall", ranks=(1,), attack=0.7, release=1.6, wind=0.42, lean=14)
    return m, r, -22


def clockwork_pines():
    """Waltz of the Clockwork Pines: what Bram's box plays when somebody winds it, and what the players of the school would have made of it. D major."""
    m = Mix(201, 126, 55)
    r = rooms(155, 1.6, 0.3, 3.2, 0.42, 0.85)
    for b in range(201):                                                                                             # the works
        m.play(tick, 60, b, 0.1, 0.10 if b % 3 else 0.17, 0.5, 0.4 if b % 2 else -0.4, "hall", tone=2400 if b % 2 else 2900)
    m.line(music_box, WALTZ, 6, 0.50, 1.0, 0.1, shift=12, hold=1.5)
    for i, (b, c) in enumerate(UNDER):
        m.play(music_box, midi(b) + 24, 6 + i * 3, 2, 0.22, 0.9, -0.2)
        m.play(music_box, up(c, 12)[0], 6 + i * 3 + 1, 1.4, 0.13, 0.9, -0.05)
        m.play(music_box, up(c, 12)[-1], 6 + i * 3 + 2, 1.4, 0.13, 0.9, 0.05)
    for turn in (1, 2):
        at0 = 6 + turn * 54
        for i, (b, c) in enumerate(UNDER):
            at = at0 + i * 3
            m.play(pluck, midi(b), at, 1, 0.52, 0.9, -0.3, kind="pizz")
            for k in (1, 2):
                m.play(pluck, up(c, 12), at + k, 1, 0.27, 0.8, 0.25, kind="pizz")
            m.play(organ, up(c, 0), at, 2.8, 0.13 if turn == 1 else 0.18, 0.8, 0, "far", ranks=(1, 2), attack=0.08, release=0.3, wind=0.08)
            m.play(shaker, 70, at + 1, 1, 0.10, 0.5, 0.5)
            m.play(shaker, 70, at + 2, 1, 0.08, 0.5, 0.5)
        m.line(music_box, WALTZ, at0, 0.46, 1.0, 0.1, shift=12, hold=1.5)
        if turn == 2:
            m.line(strings, [(x[0], x[1], x[2]) for x in WALTZ], at0, 0.44, 0.9, 0, hold=1.05, bright=0.6, attack=0.18, release=0.5)
            m.line(solo, [(0, 6, "F#4"), (6, 3, "A4"), (9, 3, "E4"), (12, 6, "D4"), (18, 3, "C#4"), (21, 3, "D4"), (24, 3, "G4"), (27, 3, "E4"), (30, 3, "D4"), (33, 3, "D5"), (36, 3, "A4"), (39, 3, "G4"), (42, 3, "E4"), (45, 3, "F#4")],
                   at0, 0.40, 0.8, -0.25, slur=True, body=CELLO, bright=0.45)
    # the spring runs down
    t = 168.0
    for i, x in enumerate(WALTZ[:19]):
        late = 1 + 0.045 * i
        m.play(music_box, midi(x[2]) + 12, t, 2, 0.42 - 0.012 * i, 1.0, 0.1)
        t += x[1] * late * 0.62
    return m, r, -19.5


# =========================================================================== 6
def patchwork_downs():
    """Stitches in the Snow. G major, six-eight. Guitar, a wooden flute and an oboe who finish each other's sentences, a squeeze of accordion, a bass that bounces."""
    m = Mix(204, 172, 6)                                                             # beats are eighths
    r = rooms(106, 1.3, 0.45, 2.6, 0.32, 0.9)
    prog = ["G", "C", "G", "D", "Em", "C", "D", "G"]
    shape = {"G": ("G2", "D3 G3 B3 D4"), "C": ("C3", "E3 G3 C4 E4"), "D": ("D3", "A3 D4 F#4 A4"), "Em": ("E2", "B2 G3 B3 E4"), "Am": ("A2", "E3 A3 C4 E4"), "F": ("F2", "C3 F3 A3 C4")}
    tune = [(0, 2, "D5"), (2, 1, "B4"), (3, 1, "G4"), (4, 1, "A4"), (5, 1, "B4"), (6, 2, "C5"), (8, 1, "E5"), (9, 3, "G5"), (12, 2, "D5"), (14, 1, "B4"), (15, 1, "D5"), (16, 1, "C5"), (17, 1, "B4"), (18, 5, "A4"),
            (24, 2, "G5"), (26, 1, "F#5"), (27, 1, "E5"), (28, 1, "D5"), (29, 1, "B4"), (30, 2, "C5"), (32, 1, "B4"), (33, 2, "A4"), (35, 1, "G4"), (36, 1, "F#4"), (37, 1, "G4"), (38, 1, "A4"), (39, 1, "D5"), (40, 1, "C5"), (41, 1, "A4"), (42, 5, "G4")]
    answer = [(0, 5, "B4"), (6, 3, "G4"), (9, 3, "E4"), (12, 5, "G4"), (18, 3, "F#4"), (21, 1, "A4"), (22, 1, "B4"), (23, 1, "C5"), (24, 5, "B4"), (30, 3, "E4"), (33, 3, "F#4"), (36, 5, "D4"), (42, 5, "B3")]
    second = ["Em", "C", "G", "D", "Em", "Am", "F", "D"]
    side = [(0, 3, "E5"), (3, 2, "G5"), (5, 1, "F#5"), (6, 5, "E5"), (12, 3, "D5"), (15, 2, "B4"), (17, 1, "C5"), (18, 5, "D5"), (24, 3, "E5"), (27, 2, "B5"), (29, 1, "A5"), (30, 3, "G5"), (33, 3, "E5"), (36, 5, "F5"), (42, 3, "F#5"), (45, 1, "E5"), (46, 1, "D5"), (47, 1, "A4")]
    at = 0
    for name, chords, lead in (("in", prog[:2], ()), ("A", prog, ("flute",)), ("A2", prog, ("flute", "oboe")), ("B", second, ("oboe",)), ("A3", prog, ("flute", "oboe", "all"))):
        for i, c in enumerate(chords):
            b, body = shape[c]
            t = at + i * 6
            ps = notes(body)
            m.play(pluck, b, t, 3, 0.50, 0.9, -0.2, kind="guitar")
            for k, o in ((1, 1), (2, 2), (3, 0), (4, 2), (5, 3)):
                m.play(pluck, ps[o], t + k, 2, 0.30 if k != 3 else 0.36, 0.9, -0.15, kind="guitar")
            if name != "in":
                m.play(pluck, midi(b) - (0 if midi(b) < 45 else 12), t, 2, 0.55, 0.9, 0.1, kind="bass")
                m.play(pluck, midi(ps[0]) - 12 if ps[0] > 50 else ps[0], t + 3, 1.4, 0.40, 0.9, 0.1, kind="bass")
                for k in (0, 2, 3, 5):
                    m.play(shaker, 70, t + k, 1, 0.13 if k in (0, 3) else 0.07, 0.6, 0.35, tone=5200, decay=0.07)
            if name in ("A2", "B", "A3"):
                m.play(reed, body, t, 5.6, 0.14, 0.7, 0.3, kind="accordion", attack=0.25, release=0.35)
        if "flute" in lead:
            m.line(flute, tune, at, 0.46, 0.9, 0.2, hold=0.92, breath=0.13)
        if "oboe" in lead:
            m.line(reed, side if name == "B" else answer, at, 0.36, 0.8, -0.3, hold=0.95, kind="oboe")
        if "all" in lead:
            m.line(solo, tune, at, 0.30, 0.8, 0.0, shift=-12, body=VIOLIN, bright=0.5, attack=0.07, slur=True)
        at += len(chords) * 6
    assert at == 204
    return m, r, -20


# =========================================================================== 7
def _page(m, at, gain, pan):
    """A leaf turned over, somewhere behind the shelves."""
    t = axis(0.55)
    x = shaped_noise(len(t), lambda f: bump(f, 2600, 1.1) + 0.5 * bump(f, 6200, 0.7), m.rng) * np.exp(-((t - 0.16) / 0.10) ** 2) + shaped_noise(len(t), lambda f: bump(f, 900, 0.8), m.rng) * np.exp(-((t - 0.34) / 0.05) ** 2) * 0.5
    m.lay(x, at, gain, pan, "far")


def sunken_frost_archives():
    """Elegy of the Buried Pages. B minor. A cello reads aloud; a harpsichord turns the pages; a violin remembers another ending."""
    m = Mix(128, 60, 7)
    r = rooms(107, 2.8, 0.45, 5.2, 0.55, 0.75)
    prog = [("B2", "F#3 B3 D4"), ("G2", "D3 B3 D4"), ("E3", "B3 E4 G4"), ("F#2", "C#4 E4 A#3"), ("B2", "F#3 B3 D4"), ("A2", "E3 A3 C#4"), ("G2", "D3 G3 B3"), ("F#2", "C#3 F#3 A#3")]
    read = [(0, 3, "F#4"), (3, 1, "E4"), (4, 2, "D4"), (6, 2, "B3"), (8, 2.5, "G4"), (10.5, 0.5, "F#4"), (11, 1, "E4"), (12, 3.5, "C#4"), (16, 2, "D4"), (18, 1, "F#4"), (19, 1, "B4"), (20, 3, "A4"), (23, 1, "G4"), (24, 2, "F#4"), (26, 1, "E4"), (27, 1, "D4"), (28, 4, "C#4")]
    end = read[:-1] + [(28, 1.5, "C#4"), (29.5, 0.5, "A#3"), (30, 2, "B3")]
    counter = [(2, 2, "D5"), (4, 4, "B4"), (8, 3, "E5"), (11, 1, "D5"), (12, 4, "A#4"), (16, 3, "F#5"), (19, 1, "E5"), (20, 2, "C#5"), (22, 2, "E5"), (24, 3, "D5"), (27, 1, "B4"), (28, 4, "F#4")]
    for turn in range(4):
        for i, (b, c) in enumerate(prog):
            at, ps = turn * 32 + i * 4, notes(c)
            if turn != 1:
                for k, o in enumerate((0, 1, 2, 1, 3, 2, 1, 2)):
                    m.play(pluck, ps[o % 3] + 12 * (o // 3), at + k * 0.5, 0.9, 0.20 + 0.04 * (k == 0), 0.6, 0.35, kind="harpsichord")
            m.play(felt, b, at, 3.6, 0.34, 0.9, -0.25)
            if turn in (1, 3):
                m.play(felt, c, at + 2, 1.8, 0.20, 0.9, -0.15)
            if turn >= 2:
                m.play(strings, c, at, 4.2, 0.20 * arc((turn - 2 + i / 8) / 2, 0.6, 0.5), 0.8, bright=0.25, attack=1.2, release=1.6, sordino=True)
    m.line(solo, read, 32, 0.60, 1.0, -0.1, slur=True, body=CELLO, bright=0.45, breath=0.03)
    m.line(solo, end, 64, 0.62, 1.0, -0.1, slur=True, body=CELLO, bright=0.5, breath=0.03)
    m.line(solo, counter, 64, 0.32, 0.8, 0.3, slur=True, body=VIOLIN, bright=0.45, attack=0.25)
    m.line(flute, minor(part(WALTZ, 24, 48)), 100, 0.26, 0.8, 0.25, "far", -3, breath=0.24)
    m.line(solo, [(0, 4, "B3"), (4, 4, "G3"), (8, 4, "E3"), (12, 4, "F#3"), (16, 8, "B2")], 96, 0.44, 0.9, -0.1, slur=True, body=CELLO, bright=0.35)
    for at in (3, 14, 27, 47, 61, 79, 92, 108, 121):
        _page(m, at + m.rng.uniform(-1, 1), m.rng.uniform(0.10, 0.2), m.rng.uniform(-0.7, 0.7))
    return m, r, -20.5


# =========================================================================== 8
def _clink(m, at, vel, pan):
    m.play(glock, m.rng.choice(notes("G6 Bb6 C7 Eb7")), at, 0.4, vel, 0.7, pan, "hall")


def _bubble(m, at, vel, pan):
    t = axis(0.13)
    f = m.rng.uniform(260, 620)
    m.lay(np.sin(2 * np.pi * np.cumsum(f * (1 + 1.6 * t / 0.13)) / SR) * np.exp(-t * 26) * np.clip(t / 0.006, 0, 1) * vel, at, 0.5, pan, "hall")


def apothecary_greenhouse_bog():
    """Tincture & Thaw. C minor with a crooked second. A bassoon mutters the recipe, a clarinet doubts it, the marimba simmers."""
    m = Mix(144, 92, 8)
    r = rooms(108, 1.4, 0.5, 2.8, 0.36, 0.88)
    prog = [("C3", "Eb4 G4 C5"), ("Db3", "F4 Ab4 Db5"), ("C3", "Eb4 G4 C5"), ("G2", "F4 B3 D4"), ("Ab2", "C4 Eb4 Ab4"), ("Eb3", "G4 Bb4 Eb5"), ("D3", "F4 Ab4 C5"), ("G2", "F4 B3 D5")]
    mutter = [(0, 0.67, "C3"), (0.67, 0.33, "D3"), (1, 1, "Eb3"), (2, 0.67, "G3"), (2.67, 0.33, "F#3"), (3, 1, "G3"), (4, 0.67, "Ab3"), (4.67, 0.33, "G3"), (5, 1, "F3"), (6, 1.8, "Db3"), (8, 0.67, "C3"), (8.67, 0.33, "D3"), (9, 1, "Eb3"), (10, 0.67, "C4"),
              (10.67, 0.33, "B3"), (11, 1, "C4"), (12, 0.67, "B3"), (12.67, 0.33, "Ab3"), (13, 1, "F3"), (14, 1.8, "G3"), (16, 1, "Eb3"), (17, 1, "Ab3"), (18, 0.67, "C4"), (18.67, 0.33, "Bb3"), (19, 1, "Ab3"), (20, 1, "G3"), (21, 1, "Bb3"), (22, 1.8, "Eb3"),
              (24, 0.67, "D3"), (24.67, 0.33, "F3"), (25, 1, "Ab3"), (26, 0.67, "C4"), (26.67, 0.33, "B3"), (27, 1, "D3"), (28, 2, "G3"), (30, 1.8, "C3")]
    doubt = [(2, 0.67, "G4"), (2.67, 0.33, "Ab4"), (3, 1, "G4"), (6, 0.67, "F4"), (6.67, 0.33, "E4"), (7, 1, "F4"), (10, 0.67, "Eb5"), (10.67, 0.33, "D5"), (11, 1, "C5"), (14, 0.33, "B4"), (14.33, 0.33, "C5"), (14.67, 0.33, "D5"), (15, 1, "B4"), (16, 2, "C5"), (18, 2, "Ab4"), (20, 2, "Bb4"),
             (22, 1, "G4"), (23, 1, "Bb4"), (24, 2, "Ab4"), (26, 1, "F4"), (27, 1, "Ab4"), (28, 1, "G4"), (29, 1, "F4"), (30, 1.8, "Eb4")]
    for turn in range(4):
        for i, (b, c) in enumerate(prog):
            at, ps = 8 + turn * 32 + i * 4, notes(c)
            m.play(pluck, midi(b) - 12 if midi(b) > 47 else b, at, 1, 0.55, 0.9, -0.1, kind="pizz")
            m.play(pluck, midi(b) - 5 if midi(b) > 47 else midi(b) + 7, at + 2, 1, 0.42, 0.9, -0.1, kind="pizz")
            for k in (1, 3):
                m.play(pluck, c, at + k, 0.6, 0.26, 0.8, 0.3, kind="pizz")
            if turn != 2:
                for k in range(12):                                                       # triplets, simmering
                    if m.rng.random() < 0.86:
                        m.play(marimba, ps[(k * 2 + i) % 3] + (12 if k % 5 == 4 else 0), at + k / 3, 0.4, 0.20 + 0.07 * (k % 3 == 0), 0.9, -0.4)
            if turn in (1, 3):
                m.play(reed, c, at, 3.7, 0.10 * arc((i + 1) / 8), 0.7, 0.35, kind="accordion", attack=0.7, release=0.6)
            if turn >= 2 and i % 2:
                for k in range(4):
                    m.play(celesta, ps[k % 3] + 24, at + 2 + k * 0.33, 1, 0.16, 0.8, 0.5, "far")
    m.line(reed, mutter, 8, 0.56, 1.0, -0.15, kind="bassoon", hold=0.86)
    m.line(reed, doubt, 40, 0.42, 0.9, 0.25, kind="clarinet", hold=0.9)
    m.line(reed, mutter, 40, 0.48, 0.9, -0.15, kind="bassoon", hold=0.86)
    m.line(reed, [(x[0], x[1], x[2]) for x in part(minor(WALTZ), 0, 24)], 76, 0.40, 0.9, 0.2, shift=-2, stretch=1.0, kind="clarinet")
    m.line(reed, mutter, 104, 0.56, 1.0, -0.15, kind="bassoon", hold=0.86)
    m.line(reed, doubt, 104, 0.34, 0.9, 0.25, shift=0, kind="clarinet", hold=0.9)
    for k in range(60):
        at = m.rng.uniform(0, 143)
        (_clink if k % 5 == 0 else _bubble)(m, at, m.rng.uniform(0.05, 0.16), m.rng.uniform(-0.8, 0.8))
    return m, r, -20.5


# =========================================================================== 9
def frozen_lantern_fjord():
    """Adrift in the Pale Sound. D minor. Horns that call like ships in fog and are not answered; a cello, then a fiddle; a heartbeat under the ice."""
    m = Mix(128, 54, 9)
    r = rooms(109, 4.0, 0.4, 7.0, 0.7, 0.6)
    weather(m, 0.050, low=230, high=1000, gusts=0.10, whistle=0.02)
    for at, c, long in ((0, "D2 A2", 6), (8, "D2 A2", 6), (16, "Bb1 F2", 6), (24, "C2 G2", 6), (56, "D2 A2 D3", 7), (88, "G1 D2", 7), (96, "Bb1 F2 D3", 7), (112, "D2 A2", 8), (120, "D2 A2", 6)):
        m.play(horn, c, at, long, 0.55, 0.9, 0, "far", attack=0.9, release=2.2, bright=0.28, players=3)
    for b in range(4, 124, 4):
        v = 0.42 * arc(b / 124, 0.62, 0.35)
        m.play(drum, 44, b, 1, v, 1.0, 0, "far", decay=0.9, skin=0.10)
        m.play(drum, 44, b + 0.75, 1, v * 0.55, 1.0, 0, "far", decay=0.8, skin=0.06)
    lament = [(0, 3, "A3"), (3, 1, "F3"), (4, 3, "G3"), (7, 1, "E3"), (8, 1.5, "F3"), (9.5, 0.5, "G3"), (10, 2, "A3"), (12, 4, "D3"), (16, 3, "D4"), (19, 1, "C4"), (20, 3, "Bb3"), (23, 1, "A3"), (24, 2, "G3"), (26, 1, "F3"), (27, 1, "E3"), (28, 4, "D3")]
    held(m, strings, ["D3 A3 F4", "C3 G3 E4", "Bb2 F3 D4", "G2 D3 Bb3", "D3 A3 F4", "Bb2 F3 D4", "G2 D3 Bb3", "A2 E3 C#4"], 32, 4, 0.30, 0.9, "hall", bright=0.3, attack=1.6, release=2.2)
    m.line(solo, lament, 32, 0.66, 1.0, -0.15, slur=True, body=CELLO, bright=0.5, breath=0.04)
    held(m, strings, ["D3 A3 F4 D5", "F3 C4 A4", "Bb2 F3 D4 Bb4", "C3 G3 E4", "D3 A3 F4 D5", "Bb2 F3 D4 F4", "G2 D3 Bb3 G4", "A2 E3 C#4 A4"], 64, 4, 0.48, 0.95, "hall", bright=0.45, attack=1.2, release=2.0)
    fiddle = [(0, 1.5, "A4"), (1.5, 0.5, "G4"), (2, 1, "F4"), (3, 1, "A4"), (4, 2.5, "C5"), (6.5, 0.5, "A4"), (7, 1, "G4"), (8, 1, "F4"), (9, 0.5, "G4"), (9.5, 0.5, "A4"), (10, 2, "Bb4"), (12, 1.5, "G4"), (13.5, 0.5, "E4"), (14, 2, "G4"),
              (16, 1.5, "D5"), (17.5, 0.5, "C5"), (18, 1, "A4"), (19, 1, "F4"), (20, 1.5, "F5"), (21.5, 0.5, "E5"), (22, 2, "D5"), (24, 1, "Bb4"), (25, 1, "D5"), (26, 1, "G4"), (27, 1, "Bb4"), (28, 2, "A4"), (30, 2, "C#5")]
    m.line(solo, fiddle, 64, 0.62, 0.9, 0.2, slur=True, body=VIOLIN, bright=0.55, attack=0.09, breath=0.05)
    m.line(solo, [(x[0], x[1], midi(x[2]) - 0) for x in ((0, 8, "D4"), (8, 8, "D4"), (16, 8, "D4"), (24, 8, "A3"))], 64, 0.22, 0.8, 0.28, body=VIOLIN, bright=0.35)          # its lowest string goes on sounding
    held(m, choir, ["A3 D4 F4", "Bb3 D4 F4", "G3 Bb3 D4", "A3 C#4 E4"], 80, 4, 0.42, 0.9, "far", vowel="o", attack=1.5, release=2.4)
    m.line(solo, minor(part(WALTZ, 0, 24)), 98, 0.42, 0.9, -0.1, "far", -12, stretch=1.0, slur=True, body=CELLO, bright=0.3)
    held(m, choir, ["D4 A4", "D4 F4 A4", "Bb3 F4", "D4 A4"], 96, 7, 0.24, 0.9, "far", vowel="u", attack=2.5, release=3.0)
    return m, r, -20


# =========================================================================== 10
def _whale(m, at, f0, f1, dur, vel, pan):
    t = axis(dur)
    x = np.clip(t / dur, 0, 1)
    f = f0 * (f1 / f0) ** (0.5 - 0.5 * np.cos(np.pi * x)) * (1 + 0.012 * np.sin(2 * np.pi * 5.2 * t) * x)
    c = 2 * np.pi * np.cumsum(f) / SR
    y = (np.sin(c) + 0.35 * np.sin(2 * c + 0.4) + 0.12 * np.sin(3 * c)) * np.sin(np.pi * x) ** 1.4
    m.lay(y * vel, at, 0.6, pan, "far")


def frost_coral_caverns():
    """Cathedral of the Sunken Reef. E lydian, without a beat. Drops of celesta in endless water, glass, harp harmonics, and something very large that sings far away."""
    m = Mix(110, 46, 10)
    r = rooms(110, 6.0, 0.35, 11.0, 0.85, 0.35, 1.1, 0.05)
    held(m, pad, ["E3 B3 F#4", "C#3 G#3 E4", "A2 E3 B3 G#4", "F#3 C#4 A#4", "E3 B3 D#4 G#4", "G#2 D#3 B3 F#4", "A2 E3 C#4 G#4", "B2 F#3 E4"], 0, 13.75, 0.30, 0.7, "far", 3.0, attack=5.0, release=6.0, bright=0.3)
    for i, p in enumerate(("E1", "C#1", "A1", "F#1", "E1", "G#1", "A1", "B1")):
        m.play(sub, p, i * 13.75 + 1, 9, 0.42, 0.8, 0, "dry", attack=4, release=5)
    drops = [(2, "B5"), (3, "F#5"), (4.5, "G#5"), (9, "E6"), (10, "D#6"), (12.5, "B5"), (17, "G#5"), (18.5, "C#6"), (19, "D#6"), (24, "B5"), (30, "E6"), (31, "G#6"), (33, "F#6"), (38, "D#6"), (43, "A#5"), (44, "C#6"), (45, "E6"), (47, "F#6"), (51, "B5"),
             (57, "G#5"), (58, "B5"), (59.5, "D#6"), (61, "F#6"), (66, "E6"), (72, "D#6"), (73.5, "B5"), (75, "F#5"), (84, "G#6"), (85, "E6"), (86.5, "C#6"), (88, "B5"), (94, "F#6"), (97, "D#6"), (99, "B5"), (104, "E6")]
    for k, (at, p) in enumerate(drops):
        m.play(celesta, p, at, 3, 0.30 if k % 3 else 0.38, 0.8, (-0.6, 0.1, 0.6)[k % 3], "far")
        m.play(celesta, midi(p) - 12, at + 0.75, 3, 0.10, 0.8, (0.6, -0.3, -0.6)[k % 3], "far")                       # and its echo
    tune = part(WALTZ, 0, 24)                                                                                     # the waltz as somebody hums it who is counting the days
    for x in tune:
        m.play(glass, midi(x[2]) + 14, 40 + x[0] * 1.5, x[1] * 1.5, 0.22, 0.7, 0.2, "far")
    for at, c in ((6, "E4 B4 G#5"), (20, "C#4 G#4 E5"), (34, "A3 E4 B4"), (48, "F#4 C#5 A#5"), (62, "E4 B4 G#5"), (77, "D#4 B4 F#5"), (90, "C#4 G#4 E5"), (103, "B3 F#4 E5")):
        for k, p in enumerate(notes(c)):
            m.play(pluck, p + 12, at + k * 0.6, 4, 0.22, 0.7, -0.4 + 0.4 * k, "far", kind="harp")
    for at, p in ((14, "E4"), (41, "F#4"), (69, "B3"), (96, "E4")):
        m.play(bell, p, at, 6, 0.13, 0.7, 0.3, "far", decay=6)
    for at, a, b, long, v, pan in ((7, 92, 138, 5.5, 0.30, -0.6), (27, 164, 104, 6.5, 0.26, 0.5), (55, 82, 123, 6, 0.32, 0.4), (63, 146, 98, 5, 0.20, -0.7), (82, 110, 165, 7, 0.28, -0.2), (100, 123, 78, 6.5, 0.26, 0.6)):
        _whale(m, at, a, b, long, v, pan)
    held(m, choir, ["B4 E5", "G#4 C#5", "A4 E5", "A#4 F#5"], 55, 13.75, 0.16, 0.7, "far", 2.0, vowel="u", attack=5, release=6)
    return m, r, -21.5


# =========================================================================== 11
DIES = [(0, 1, "F4"), (1, 1, "E4"), (2, 1, "F4"), (3, 1, "D4"), (4, 1, "E4"), (5, 1, "C4"), (6, 1, "D4"), (7, 2, "D4"),
        (10, 1, "F4"), (11, 1, "F4"), (12, 1, "G4"), (13, 1, "F4"), (14, 1, "E4"), (15, 1, "D4"), (16, 1, "C4"), (17, 1, "E4"), (18, 1, "F4"), (19, 1, "E4"), (20, 1, "D4"), (21, 2.5, "D4")]


def stained_glass_cathedral_glade():
    """Dies Irae in Frost. D minor. The oldest tune about the last day, sung very low by men; an organ whose lowest pipes are felt before they are heard; then the whole
    weight of it at once, and nothing, and one bell. The waltz comes through a single time, in the organ, as a prayer."""
    m = Mix(152, 52, 11)
    rng = np.random.default_rng(111)
    r = {"hall": (room(5.5, 0.25, rng, 0.03), 0.8, 0.55), "far": (room(9.0, 0.3, rng, 0.06), 1.05, 0.12), "dry": (room(0.3, 0.5, rng), 0.2, 0.9)}
    weather(m, 0.020, low=170, high=700, gusts=0.08)
    pedal = lambda p, at, long, v: m.play(organ, p, at, long, v, 1.0, 0, "hall", ranks=(0.5, 1, 2), kind="flute", attack=0.8, release=1.6, wind=0.12, lean=4)  # noqa: E731
    full = lambda c, at, long, v: m.play(organ, c, at, long, v, 0.9, 0, "hall", ranks=(1, 2, 4), kind="principal", attack=0.10, release=0.9, wind=0.09)  # noqa: E731
    m.play(bell, "D3", 0, 10, 0.55, 0.9, 0, "far", decay=9)
    pedal("D2", 3, 21, 0.42)
    m.line(choir, DIES, 6, 0.50, 0.95, -0.1, "far", -12, hold=1.08, vowel="o", attack=0.25, release=0.7, voices=9)
    m.line(choir, DIES, 6, 0.34, 0.9, 0.15, "far", -24, hold=1.08, vowel="u", attack=0.3, release=0.8, voices=6)
    # a second verse, with a voice far above that has no words
    for at, p, long in ((32, "D2", 7.6), (40, "Bb1", 3.8), (44, "C2", 3.8), (48, "G1", 3.8), (52, "A1", 7)):
        pedal(p, at, long, 0.50)
    for at, c, long in ((32, "D3 A3 F4", 3.9), (36, "C3 A3 E4", 3.9), (40, "Bb2 F3 D4", 3.9), (44, "C3 G3 E4", 3.9), (48, "G2 D3 Bb3", 3.9), (52, "A2 E3 A3 D4", 3.4), (56, "A2 E3 A3 C#4", 3.4)):
        m.play(organ, c, at, long, 0.30, 0.9, 0, "far", ranks=(1, 2), kind="string", attack=0.4, release=1.0, wind=0.10)
    m.line(choir, DIES[:8], 32, 0.46, 0.9, -0.1, "far", -12, hold=1.08, vowel="a", attack=0.2, release=0.7, voices=8)
    m.line(choir, [(0, 4, "A4"), (4, 4, "C5"), (8, 3, "D5"), (11, 1, "E5"), (12, 4, "G5"), (16, 4, "F5"), (20, 3, "E5"), (23, 1, "D5"), (24, 4.5, "C#5")], 32, 0.36, 0.95, 0.1, "far", hold=1.05, slur=False, vowel="a", attack=0.7, release=1.8, voices=6)
    # the strings begin to shiver
    for k in range(64):
        x = k / 64
        c = ("D5", "F5", "Bb4", "A4")[k // 16]
        m.play(solo, c, 44 + k * 0.25, 0.2, 0.10 + 0.34 * x ** 1.6, 0.5, 0.4 if k % 2 else -0.4, "far", body=VIOLIN, bright=0.7, attack=0.03, release=0.10, cents=3)
        m.play(solo, midi(c) - 5 if k < 48 else midi(c) - 4, 44 + k * 0.25 + 0.03, 0.2, 0.08 + 0.30 * x ** 1.6, 0.5, -0.2 if k % 2 else 0.2, "far", body=VIOLIN, bright=0.7, attack=0.03, release=0.10, cents=3)
    # everything
    weight = [("D1", "D3 A3 D4 F4 A4 D5"), ("D1", "D3 A3 C4 F4 A4 C5"), ("Bb0", "D3 Bb3 D4 F4 Bb4 D5"), ("C1", "C3 G3 C4 E4 G4 E5"), ("F1", "F3 A3 C4 F4 A4 F5"), ("G1", "D3 G3 Bb3 D4 G4 D5"), ("A0", "E3 A3 D4 E4 A4 E5"), ("A0", "E3 A3 C#4 E4 A4 C#5")]
    for i, (b, c) in enumerate(weight):
        at = 60 + i * 3
        v = 0.42 + 0.10 * (i / 7)
        pedal(midi(b) + 12, at, 3.1, 0.62)
        full(c, at, 3.02, v)
        m.play(choir, up(c, 0)[1:5], at, 3.1, 0.52, 0.9, 0, "far", vowel="a", attack=0.12, release=0.9, voices=6)
        m.play(strings, up(c, 0)[2:], at, 3.05, 0.42, 0.7, 0, "hall", bright=0.7, attack=0.15, release=0.7)
        m.play(drum, 41, at, 1, 0.55, 0.9, 0, "far", decay=1.3, skin=0.12)
        if i % 2:
            m.play(drum, 41, at + 2, 1, 0.32, 0.9, 0, "far", decay=1.1, skin=0.10)
    m.line(choir, [(0, 3, "A5"), (3, 3, "A5"), (6, 2, "Bb5"), (8, 1, "A5"), (9, 3, "G5"), (12, 3, "A5"), (15, 3, "Bb5"), (18, 3, "A5"), (21, 3.4, "A5")], 60, 0.44, 0.9, 0, "far", hold=1.03, vowel="a", attack=0.3, release=1.4, voices=7)
    # silence; the bell; a door that closes somewhere
    m.play(bell, "D2", 90, 12, 0.70, 0.95, 0, "far", decay=11)
    # and the prayer
    pedal("D2", 98, 24, 0.30)
    for i, c in enumerate(("D3 A3", "C3 G3", "D3 F3 A3", "A2 E3 A3", "G2 D3 Bb3", "D3 F3 A3", "A2 G3 C#4", "D3 A3")):
        m.play(organ, c, 100 + i * 3, 3.2, 0.20, 0.9, 0, "far", ranks=(1,), kind="flute", attack=0.4, release=0.9, wind=0.16, lean=4)
    m.line(organ, minor(part(WALTZ, 0, 24)), 100, 0.30, 0.95, 0.1, "far", 12, hold=1.0, ranks=(1,), kind="flute", attack=0.15, release=0.6, wind=0.24)
    m.line(choir, DIES[:8], 128, 0.34, 0.95, -0.1, "far", -12, stretch=1.2, hold=1.08, vowel="m", attack=0.4, release=1.2, voices=9)
    m.play(choir, "D3 A3 F4 A4", 139, 7, 0.24, 0.9, 0, "far", vowel="u", attack=2.5, release=3.5)
    pedal("D2", 126, 18, 0.36)
    return m, r, -18.5


# =========================================================================== 12
def astral_observatory_peaks():
    """The Infinite Cold. No key to speak of, only fifths one above the other. It breathes about once in twenty seconds. Now and then a light, now and then a horn, and once,
    very high and very far, the first bar of a waltz."""
    m = Mix(120, 42, 12)
    r = rooms(112, 7.0, 0.35, 13.0, 0.8, 0.35, 1.1, 0.06)
    weather(m, 0.012, low=320, high=2400, gusts=0.06)
    breaths = [(0, "D2 A2 E3 B3"), (15, "B1 F#2 C#3 A3"), (30, "G1 D2 A2 E3 F#4"), (45, "D2 A2 E3 C#4"), (60, "E2 B2 F#3 D4"), (75, "C2 G2 D3 A3 E4"), (90, "G1 D2 A2 B3 F#4"), (105, "A1 E2 B2 E3 A3")]
    for at, c in breaths:
        m.play(pad, c, at, 12.5, 0.34, 0.75, 0, "far", attack=6.5, release=7.0, bright=0.30, sweep=0.7)
        m.play(sub, notes(c)[0] - 12 if notes(c)[0] > 33 else notes(c)[0], at + 1, 11, 0.34, 0.8, 0, "dry", attack=6, release=6)
    sky = "E6 B5 F#6 A6 D6 C#6 B6 E7 A5 F#7".split()
    at = 5.0
    k = 0
    while at < 116:                                                                                     # starlight, at no interval one could count
        for j in range(int(m.rng.integers(1, 4))):
            p = midi(sky[(k * 3 + j * 2) % len(sky)])
            m.play(celesta if k % 3 else glass, p if k % 3 else p - 12, at + j * m.rng.uniform(0.35, 0.9), 2.5, m.rng.uniform(0.10, 0.22), 0.8, m.rng.uniform(-0.85, 0.85), "far")
        k += 1
        at += m.rng.uniform(2.6, 6.8)
    for at, c, long, v in ((24, "A3 E4", 6, 0.30), (52, "D3 A3", 7, 0.34), (54, "E4", 5, 0.26), (82, "G3 D4", 7, 0.36), (98, "A3 E4", 6, 0.26)):
        m.play(horn, c, at, long, v, 0.8, 0.1, "far", attack=2.2, release=3.5, bright=0.22, players=3)
    for at, c, long in ((34, "E6 B6", 9), (62, "B5 F#6", 9), (84, "D6 A6", 10), (86, "E6", 8)):
        m.play(strings, c, at, long, 0.15, 0.8, -0.1, "far", bright=0.7, attack=4.0, release=5.0, players=5)
    held(m, choir, ["E4 B4", "D4 A4 E5"], 75, 15, 0.16, 0.8, "far", 2, vowel="u", attack=6, release=7, voices=8)
    m.line(glass, part(WALTZ, 0, 12), 106, 0.16, 0.8, 0.3, "far", 12, stretch=1.0)
    return m, r, -22


PIECES = {
    "sleigh_bell_woods": ("Chimes of the Silver Canopy", sleigh_bell_woods),
    "bellflower_ice_meadow": ("Lullaby of the Frozen Bloom", bellflower_ice_meadow),
    "snowglobe_terraces": ("Stillness of the Glass Cascade", snowglobe_terraces),
    "candlelit_waxwood": ("Vigil of the Burning Wax", candlelit_waxwood),
    "music_box_glade": ("The Organ in the Pines", music_box_glade),
    "patchwork_downs": ("Stitches in the Snow", patchwork_downs),
    "sunken_frost_archives": ("Elegy of the Buried Pages", sunken_frost_archives),
    "apothecary_greenhouse_bog": ("Tincture & Thaw", apothecary_greenhouse_bog),
    "frozen_lantern_fjord": ("Adrift in the Pale Sound", frozen_lantern_fjord),
    "frost_coral_caverns": ("Cathedral of the Sunken Reef", frost_coral_caverns),
    "stained_glass_cathedral_glade": ("Dies Irae in Frost", stained_glass_cathedral_glade),
    "astral_observatory_peaks": ("The Infinite Cold", astral_observatory_peaks),
    "clockwork_pines": ("Waltz of the Clockwork Pines", clockwork_pines),
}
