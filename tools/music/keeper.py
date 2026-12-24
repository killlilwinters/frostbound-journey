"""The fight for the Solstice Spark, and the piece on the record its keeper leaves behind.

Built on the two tunes that Corvin's organ knows (lands_new.stained_glass_cathedral_glade): DIES, the old tune about the last day, and Bram's waltz, which he played for the
light every night for forty years. While he is still himself the chant goes in four over the clock that has begun to run again. In the middle he remembers, and there is only
the waltz on one soft stop. Then the seal opens him, and what comes out sings that waltz in minor, in three, with the chant for a bass: the two were always one piece.

    python -E tools/music/keeper.py check      looks for wrong notes without playing anything
"""
from __future__ import annotations

import numpy as np

from lands_new import WALTZ, minor, rooms, up, weather
from synth import VIOLIN, Mix, bell, choir, drum, glock, horn, midi, notes, organ, solo, strings, tick

TAIKO = dict(drop=0.45, decay=0.5, skin=0.35)
# the chant; its last note is short here, so that the chord under it may turn round and begin again
DIES = [(0, 1, "F4"), (1, 1, "E4"), (2, 1, "F4"), (3, 1, "D4"), (4, 1, "E4"), (5, 1, "C4"), (6, 1, "D4"), (7, 2, "D4"), (10, 1, "F4"), (11, 1, "F4"),
        (12, 1, "G4"), (13, 1, "F4"), (14, 1, "E4"), (15, 1, "D4"), (16, 1, "C4"), (17, 1, "E4"), (18, 1, "F4"), (19, 1, "E4"), (20, 1, "D4"), (21, 1, "D4")]
UNDER_DIES = ["D3 F3 A3 D4", "D3 F3 Bb3 D4", "C3 E3 G3 C4", "D3 F3 A3 D4", "D3 F3 A3 D4", "C3 F3 A3 C4", "D3 G3 Bb3 D4", "C#3 E3 A3 C#4", "C3 E3 A3 C4", "C3 F3 A3 C4", "Bb2 D3 G3 Bb3", "C#3 E3 A3 C#4"]
BASS_DIES = ["D2", "Bb1", "C2", "D2", "D2", "F2", "G2", "A1", "A1", "F2", "G2", "A1"]
# the same chant bent into three-four, so that it goes under the waltz: (beat, beats, bass, chord)
UNDER_WALTZ = [(0, 3, "F2", "D3 F3 A3 D4"), (3, 3, "E2", "C3 E3 G3 C4"), (6, 1, "F2", "D3 F3 A3 D4"), (7, 2, "D2", "D3 F3 A3 D4"), (9, 2, "E2", "C3 E3 A3 C4"), (11, 1, "C2", "C3 E3 A3 C4"),
               (12, 3, "D2", "D3 G3 Bb3 D4"), (15, 3, "D2", "D3 F3 A3 D4"), (18, 2, "C2", "C3 E3 G3 C4"), (20, 1, "A1", "C#3 E3 A3 C#4"), (21, 3, "D2", "D3 F3 A3 D4"),
               (24, 2, "G2", "C3 E3 G3 C4"), (26, 1, "F2", "D3 F3 A3 D4"), (27, 2, "E2", "C3 E3 A3 C4"), (29, 1, "D2", "D3 G3 Bb3 D4"), (30, 1, "D2", "D3 F3 A3 D4"), (31, 1, "D2", "D3 G3 Bb3 D4"),
               (32, 1, "D2", "D3 F3 Bb3 D4"), (33, 3, "F2", "C3 F3 A3 C4"), (36, 3, "E2", "C#3 E3 A3 C#4"), (39, 2, "D2", "D3 F3 A3 D4"), (41, 1, "D2", "D3 G3 Bb3 D4"),
               (42, 1, "A1", "D3 F3 A3 D4"), (43, 1, "G1", "D3 G3 Bb3 D4"), (44, 1, "A1", "C#3 E3 A3 C#4"), (45, 3, "D2", "D3 F3 A3 D4")]
PRAYER = [("D3", "F#3 A3 D4"), ("E3", "G3 B3"), ("F#3", "A3 D4"), ("A2", "E3 A3 C#4"), ("G2", "D3 G3 B3"), ("F#2", "D3 A3"), ("A2", "E3 G3 C#4"), ("D3", "F#3 A3 D4")]


def boss_arch_deacon():
    """The Keeper of the Seal. D minor, 132 to the minute."""
    m = Mix(264, 132, 71)
    r = rooms(171, 3.4, 0.25, 6.0, 0.55, 0.85)
    weather(m, 0.014, low=200, high=1200, gusts=0.12)
    great = dict(kind="principal", attack=0.02, release=0.18, wind=0.06)
    swell = dict(kind="principal", attack=0.05, release=0.45, wind=0.07)
    pedal = lambda p, at, long, v: m.play(organ, p, at, long, v, 1.0, 0, "hall", ranks=(0.5, 1, 2), kind="reed", attack=0.04, release=0.30, wind=0.06)  # noqa: E731
    anvil = lambda at, v, p="D5", side=0.3: m.play(bell, p, at, 1, v, 0.55, side, "hall", decay=0.45)  # noqa: E731

    def clock(at, beats, v):
        for k in range(beats):
            m.play(tick, "A5", at + k, 0.2, v * (1.0 if k % 2 == 0 else 0.7), 0.9, 0.35 if k % 2 else -0.35, "far", tone=1900 if k % 2 else 2300)

    def toccata(chord, at, beats, v, octave=12, turn=0):
        """Both hands full: the chord broken in sixteenths from the top, with the note beside it."""
        ps = [p + octave for p in notes(chord)]
        ps = sorted(ps + [ps[1] + 12])
        for k in range(int(beats * 4)):
            p = ps[(4, 2, 3, 1, 4, 3, 2, 3, 4, 1, 3, 2, 4, 2, 3, 4)[(k + turn) % 16]]
            m.play(organ, p, at + k * 0.25, 0.23, v * (1.15 if k % 4 == 0 else 0.92), 0.8, -0.25 if k % 2 else 0.25, "hall", ranks=(1, 2), kind="principal", attack=0.008, release=0.07, wind=0.03)

    def march(at, bars, v, busy):
        """In four: the weight on one and just before three."""
        for i in range(bars):
            t = at + i * 4
            for k, x in ((0, 1.0), (1.5, 0.6), (2, 0.85)):
                m.play(drum, 38 if k != 1.5 else 41, t + k, 1, 0.80 * v * x, 0.95, 0, "hall", **TAIKO)
            for k in (1, 3):
                m.play(drum, 47, t + k, 1, 0.42 * v, 0.9, 0.3 if k == 1 else -0.3, "hall", drop=0.25, decay=0.22, skin=0.6)
            if busy:
                for k in (0.5, 0.75, 2.5, 3.5, 3.75):
                    m.play(drum, 57, t + k, 1, 0.24 * v, 0.8, -0.5 if k < 2 else 0.5, "hall", drop=0.2, decay=0.12, skin=0.7)
                anvil(t + 1, 0.30 * v)
                anvil(t + 3, 0.34 * v, "A4", -0.3)

    def dance(at, bars, v):
        """In three, and every second bar trips over itself."""
        for i in range(bars):
            t = at + i * 3
            for k, x in (((0, 1.0), (1.5, 0.7)) if i % 2 else ((0, 1.0), (2, 0.6), (2.5, 0.7))):
                m.play(drum, 38, t + k, 1, 0.85 * v * x, 0.95, 0, "hall", **TAIKO)
            for k in (1, 2):
                m.play(drum, 47, t + k, 1, 0.40 * v, 0.9, 0.3 if k == 1 else -0.3, "hall", drop=0.25, decay=0.22, skin=0.6)
            for k in (0.5, 1.5, 1.75, 2.75):
                m.play(drum, 57, t + k, 1, 0.24 * v, 0.8, -0.5 if k < 1 else 0.5, "hall", drop=0.2, decay=0.12, skin=0.7)
            anvil(t, 0.32 * v, "D5" if i % 2 else "A4", 0.4 if i % 2 else -0.4)
            if i % 4 == 3:
                for k in range(6):
                    m.play(drum, 50 - k, t + 1.5 + k * 0.25, 1, (0.3 + 0.08 * k) * v, 0.9, -0.5 + 0.2 * k, "hall", **TAIKO)

    def driving(bass, at, beats, v):
        """Low strings in eighths: the bass, and the fifth above it now and then."""
        b = midi(bass) + (12 if midi(bass) < 33 else 0)
        for k in range(int(beats * 2)):
            m.play(strings, b + (0, 0, 7, 0, 0, 12, 7, 0)[k % 8], at + k * 0.5, 0.36, v * (1.2 if k % 2 == 0 else 0.85), 0.9, -0.2 if k % 2 else 0.2, "hall", players=4, bright=0.65, attack=0.012, release=0.08)

    # --- the clock has begun to run again (0)
    clock(0, 24, 0.55)
    for at, v in ((0, 0.80), (8, 0.62), (16, 0.70)):
        m.play(bell, "D2", at, 10, v, 0.95, 0, "far", decay=8)
    m.play(organ, "D2", 0, 24, 0.40, 0.9, 0, "hall", ranks=(0.5, 1), kind="flute", attack=1.2, release=0.5, wind=0.12, lean=4)
    m.line(choir, DIES[:8], 8, 0.42, 0.95, 0, "far", -12, hold=1.06, vowel="u", attack=0.16, release=0.5, voices=8)
    for k in range(16):
        m.play(drum, 38, 16 + k * 0.5, 1, 0.12 + 0.034 * k, 0.9, 0, "hall", **TAIKO)

    # --- the monks (24)
    march(24, 6, 0.80, False)
    clock(24, 24, 0.40)
    for i in range(12):
        at = 24 + i * 2
        driving(BASS_DIES[i], at, 2, 0.50)
        m.play(organ, UNDER_DIES[i], at, 0.35, 0.34, 0.9, 0, "hall", ranks=(1, 2), **great)
        m.play(organ, UNDER_DIES[i], at + 1.5, 0.35, 0.28, 0.9, 0, "hall", ranks=(1, 2), **great)
    m.line(choir, DIES, 24, 0.66, 1.0, -0.1, "far", -12, hold=1.03, vowel="o", attack=0.06, release=0.35, voices=9)
    m.line(choir, DIES, 24, 0.44, 0.95, 0.1, "hall", -24, hold=1.0, vowel="a", attack=0.06, release=0.3, voices=6)

    # --- and the organ (48)
    march(48, 6, 0.95, True)
    m.play(bell, "D3", 48, 8, 0.6, 0.9, 0, "far", decay=6)
    m.play(bell, "D3", 60, 8, 0.5, 0.9, 0, "far", decay=6)
    for i in range(12):
        at = 48 + i * 2
        pedal(BASS_DIES[i], at, 1.9, 0.50)
        toccata(UNDER_DIES[i], at, 2, 0.30, turn=i * 8)
        m.play(choir, UNDER_DIES[i], at, 1.8, 0.44, 0.9, 0, "far", vowel="a", attack=0.06, release=0.4, voices=6)
        driving(BASS_DIES[i], at, 2, 0.44)
    m.line(horn, DIES, 48, 0.84, 1.0, 0, "hall", -12, hold=0.96, attack=0.03, release=0.25, bright=0.8, players=4)
    m.line(strings, DIES, 48, 0.56, 0.95, 0.1, "hall", 0, hold=0.98, bright=0.8, attack=0.03, release=0.2)

    # --- his staff comes down, and every time the floor is a little higher (72)
    at = 72
    for root, beats in ((50, 4), (51, 4), (52, 4), (53, 2), (54, 2), (55, 2), (56, 2), (57, 4)):
        last = root == 57
        third = 4 if last else 3
        chord = [root, root + third, root + 7, root + 12]
        v = 0.70 + 0.03 * (root - 50)
        m.play(drum, 36, at, 1, 1.0 * v + 0.15, 1.0, 0, "hall", drop=0.55, decay=0.8, skin=0.4)
        m.play(bell, root, at, 5, 0.80 * v, 0.9, 0, "far", decay=4)
        m.play(organ, chord, at, 0.5 if not last else 3.2, 0.42 * v, 0.9, 0, "hall", ranks=(0.5, 1, 2), **swell)
        m.play(choir, [x + 12 for x in chord[:3]], at, 0.7 if not last else 3.2, 0.62 * v, 0.9, 0, "far", vowel="a", attack=0.03, release=0.6)
        head = [(0, third + 12), (0.5, 14), (1, third + 12), (1.5, 12)] if beats == 4 else [(0, third + 12), (0.5, 12)]
        if not last:
            for k, x in head:
                for voice, by, gain in ((horn, 0, 0.8), (strings, 0, 0.6), (strings, 12, 0.5)):
                    m.play(voice, root + x + by, at + (1 if beats == 4 else 0.75) + k, 0.42, gain * v, 0.95, 0.15 if by else -0.15, "hall", attack=0.02, release=0.12, bright=0.8)
            for k in range(4):
                m.play(drum, 50 - k, at + beats - 1 + k * 0.25, 1, (0.25 + 0.1 * k) * v, 0.9, -0.4 + 0.25 * k, "hall", **TAIKO)
        at += beats

    # --- forty years, every night, for the light (96)
    clock(97, 23, 0.30)
    for i, (b, c) in enumerate(PRAYER):
        t = 96 + i * 3
        m.play(organ, b, t, 3.05, 0.22, 0.9, 0, "far", ranks=(1,), kind="flute", attack=0.12, release=0.5, wind=0.14, lean=3)
        m.play(organ, c, t + 1, 1.9, 0.10, 0.9, 0, "far", ranks=(1,), kind="flute", attack=0.10, release=0.4, wind=0.12)
    m.line(organ, [x for x in WALTZ if x[0] < 21] + [(21, 2.2, "D5")], 96, 0.40, 1.0, 0.1, "hall", 0, hold=0.98, ranks=(1, 2), kind="flute", attack=0.05, release=0.28, wind=0.20)
    m.line(glock, [x for x in WALTZ if x[0] < 21], 96, 0.07, 0.8, 0.4, "far", 24)
    for k in range(24):                                                               # and something at the window
        m.play(solo, ("F5", "Bb5")[k % 2], 114 + k * 0.25, 0.2, 0.05 + 0.011 * k, 0.6, 0.4 if k % 2 else -0.4, "far", body=VIOLIN, bright=0.7, attack=0.03, release=0.1, cents=3)

    # --- the seal opens (120)
    pedal("D2", 120, 23, 0.34)
    for i, c in enumerate(("D3 A3 D4 F4", "Eb3 Bb3 D4 G4", "E3 Bb3 D4 G4", "F3 A3 D4 A4", "G3 Bb3 D4 Bb4", "G#3 B3 D4 F4 B4")):
        x = i / 5
        long = 4.1 if i < 5 else 3.0
        m.play(choir, c, 120 + i * 4, long, 0.24 + 0.36 * x, 0.95, 0, "far", vowel="u" if i < 2 else "o" if i < 4 else "a", attack=0.6 - 0.4 * x, release=0.7, voices=7)
        m.play(organ, c, 120 + i * 4, long, 0.12 + 0.24 * x, 0.9, 0, "hall", ranks=(1, 2), kind="string" if i < 3 else "principal", attack=0.3, release=0.4, wind=0.08)
        step = 0.25
        ps = notes(c)
        for k in range(int((4 if i < 5 else 3) / step)):
            m.play(strings, ps[-1 - k % 2] + 12, 120 + i * 4 + k * step, 0.2, 0.16 + 0.34 * x, 0.8, 0.35 if k % 2 else -0.35, "hall", players=3, bright=0.8, attack=0.012, release=0.06)
        hits = (1, 1, 2, 2, 4, 6)[i]
        for k in range(hits):
            m.play(bell, "D3" if k % 2 == 0 else "Ab3" if i > 2 else "A3", 120 + i * 4 + k * (4 if i < 5 else 3) / hits, 4, 0.42 + 0.34 * x, 0.8, -0.3 if k % 2 else 0.3, "far", decay=2.5)
    for k in range(46):
        x = k / 46
        m.play(drum, 41 if k % 4 else 38, 120 + 23 * x ** 0.72, 1, 0.16 + 0.66 * x ** 1.5, 0.9, 0.3 * np.sin(k), "hall", **TAIKO)

    # --- it sings (144) and goes on singing (192)
    tune = minor(WALTZ)
    for turn, at in enumerate((144, 192)):
        dance(at, 16, 1.0 + 0.06 * turn)
        m.play(bell, "D2", at, 10, 0.75, 0.95, 0, "far", decay=7)
        for i, (t, long, b, c) in enumerate(UNDER_WALTZ):
            pedal(b, at + t, long * 0.97, 0.52)
            driving(b, at + t, long, 0.42)
            toccata(c, at + t, long, 0.24 + 0.03 * turn, turn=int(t * 4))
            m.play(horn, b if midi(b) >= 33 else midi(b) + 12, at + t, long * 0.95, 0.62, 0.9, 0, "hall", attack=0.03, release=0.25, bright=0.7, players=3)
            if turn:
                m.play(organ, c, at + t, long * 0.97, 0.26, 0.9, 0, "hall", ranks=(1, 2), **swell)
                m.play(choir, c, at + t, long * 0.97, 0.36, 0.9, 0, "far", vowel="a", attack=0.05, release=0.4, voices=5)
        m.line(choir, tune, at, 0.74, 1.0, 0.1, "far", 0, hold=1.02, vowel="a", attack=0.07, release=0.45, voices=9)
        m.line(strings, tune, at, 0.62, 0.95, -0.1, "hall", 0 if turn == 0 else 12, hold=0.98, bright=0.85, attack=0.03, release=0.22)
        if turn:
            m.line(choir, tune, at, 0.40, 0.9, 0.2, "far", 12, hold=1.0, vowel="o", attack=0.08, release=0.5, voices=5)
            m.line(horn, tune, at, 0.66, 0.95, -0.1, "hall", -12, hold=0.96, attack=0.03, release=0.25, bright=0.85, players=3)

    # --- what is left is the chant and the clock (240)
    clock(240, 24, 0.50)
    march(240, 5, 0.66, False)
    m.play(bell, "D2", 240, 10, 0.8, 0.95, 0, "far", decay=8)
    for i in range(10):
        driving(BASS_DIES[i], 240 + i * 2, 2, 0.44 - 0.02 * i)
    m.line(choir, DIES, 240, 0.52, 0.95, -0.1, "far", -12, hold=1.05, vowel="o", attack=0.08, release=0.5, voices=9)
    m.play(organ, "D2 A2 D3", 260, 5, 0.24, 0.9, 0, "far", ranks=(0.5, 1), kind="flute", attack=0.5, release=2.0, wind=0.12)
    return m, r, -16.5


PIECES = {"boss_arch_deacon": ("The Keeper of the Seal", boss_arch_deacon)}


def check() -> None:
    """Seconds two long notes a semitone apart sound together, and where; how many notes there are; whether anything lies outside what its instrument can do."""
    import synth
    log = []

    def note(self, voice, what, beat, beats, vel=0.7, gain=1.0, pan=0.0, bus="hall", human=0.0, **how):
        for p in notes(what) if isinstance(what, str) else list(what) if isinstance(what, (list, tuple)) else [what]:
            log.append((voice.__name__, float(midi(p)), beat, beats, vel * gain))

    synth.Mix.play, synth.Mix.lay = note, lambda *a, **k: None
    mix, _, _ = boss_arch_deacon()
    pitched = sorted((x for x in log if x[0] not in ("drum", "tick", "bell")), key=lambda x: x[2])
    print(len(log), "notes in", round(mix.seconds, 1), "s; last ends", max(x[2] + x[3] for x in log), "of", mix.beats)
    rubs = {}
    for i, a in enumerate(pitched):
        for b in pitched[i + 1:]:
            if b[2] >= a[2] + a[3] - 0.2:
                break
            apart = round(abs(a[1] - b[1]))
            over = min(a[2] + a[3], b[2] + b[3]) - b[2]
            if apart % 12 in (1, 11) and apart <= 25 and over > 0.7:
                rubs.setdefault(int(b[2]), set()).add((a[0], round(a[1]), b[0], round(b[1]), round(over, 1)))
    for at, found in sorted(rubs.items()):
        print(at, sorted(found)[:4])
    span = {}
    for v, p, *_ in log:
        lo, hi = span.get(v, (200, 0))
        span[v] = (min(lo, p), max(hi, p))
    print(span)


if __name__ == "__main__":
    import sys
    if sys.argv[1:] == ["check"]:
        check()
    else:
        import render
        print(render.play("boss_arch_deacon"))
