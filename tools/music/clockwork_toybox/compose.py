"""Clockwork Toybox: tin toys at night, on a bent axle. A minor, 112 beats a minute, until the spring gives out."""
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent))
from common import Song, finish, held, line, sounding, surge, words  # noqa: E402
from musiclib.voicing import voice_lead  # noqa: E402

BARS = 66
RUN_DOWN = [[0, 112], [4 * 42, 112], [4 * 42 + 0.01, 116], [4 * 58, 116], [4 * 60, 100], [4 * 62, 80], [4 * 64, 56], [4 * 65.5, 42]]
song = Song("Clockwork Toybox", bars=BARS, tempo=RUN_DOWN, tail_seconds=1.5, brief="A crooked march of wind-up toys with a tender middle")
for ident, bars, intent in (("key", 6, "the key turns, the wheels catch"), ("march", 16, "the crooked march, twice"), ("cartwheel", 8, "acrobats tumble down a circle of fifths"),
                            ("locket", 12, "a locket falls open: a small tune in the major"), ("parade", 16, "all the toys at once, a little too fast"), ("spring", 8, "the spring gives out")):
    song.section(ident, bars, intent)
song.project["style"] = {"primary": "orchestral/neoclassical", "borrow": {"timbre": "electronic/idm"}}
words(song, HERE,
      "Behind the bookcase stands a box that ivy has grown into. At night a key turns by itself: a mustard-yellow tin wagon rolls out on a bent axle, an olive soldier marches behind it with a crease down his felt hoodie, "
      "acrobats cartwheel and tumble, a tin tennis player serves and serves. Oil oozes from the spring. In the middle a locket falls open and plays its own small tune; then they all go round once more, too fast, until the spring runs out.",
      [{"level": "rhythm", "what": "the bent axle: the bass goes 3+3+2 and trips over itself every fourth bar", "where": "bass, bars 3-22 and 43-58"},
       {"level": "harmony", "what": "the oozing oil: an inner voice slides A, G sharp, G, F sharp under a still A minor", "where": "bars 7-10, 15-18, 43-46, 51-54"},
       {"level": "form", "what": "key, march, cartwheels, locket, parade, and the spring running out", "where": "all sections"},
       {"level": "melody", "what": "the cartwheels: broken chords that roll over their own top note", "where": "bars 23-30, and against the march in 43-58"}])

M = "Am AmMaj7/G# Am7/G Am6/F# Fmaj7 Dm6 E7 E7"
M2 = "Am AmMaj7/G# Am7/G Am6/F# Fmaj7 Bm7b5 E7 Am"
CHORDS = f"Am Am Am Am Am E7 {M} {M2} Dm7 G7 Cmaj7 Fmaj7 Bm7b5 E7 Am E7/G# Cmaj7 G/B Am7 Em7/G Fmaj7 C/E Dm7 G7sus4 Fmaj7 Fm6 C/G E7 {M} {M2} Am AmMaj7/G# Am7/G Am6/F# Fmaj7 E7 Am Am".split()
assert len(CHORDS) == BARS, len(CHORDS)
for bar, chord in enumerate(CHORDS, 1):
    song.harmony(bar, 1, chord)

tin = song.part("tin", "melody", **surge("nick_moritz/keys/marimba"), mix=dict(level_dbfs=-20, reverb_db=-19, pan=0.0))
toy = song.part("toy", "melody", **surge("bell_pluck"), mix=dict(level_dbfs=-25, reverb_db=-17, pan=0.12, highpass=250))
box = song.part("box", "melody", **surge("rare_earth/plucks/music_box"), mix=dict(level_dbfs=-21, reverb_db=-13, pan=-0.05))
harpsi = song.part("harpsi", "rhythm", **surge("john_valentine/keys/harpsichord"), mix=dict(level_dbfs=-29, reverb_db=-20, pan=-0.3, highpass=180, lowpass=7000))
bass = song.part("bass", "bass", **surge("fingered_bass"), mix=dict(level_dbfs=-22, reverb_db=-28, lowpass=2200))
oil = song.part("oil", "texture", **surge("juno_60_strings"), mix=dict(level_dbfs=-33, reverb_db=-15, highpass=150, lowpass=3200))
wheels = song.part("wheels", "countermelody", **surge("kinsey_dulcet/plucks/no_frills_harp_pluck"), mix=dict(level_dbfs=-27, reverb_db=-17, pan=0.35, highpass=250))
ticks = song.part("ticks", "drums", engine="drum_synth", kit={"style": "808"}, mix=dict(level_dbfs=-29, reverb_db=-20, pan=0.1))

MARCH = ("A4:.5 -:.5 E5^:.5 D#5:.5 E5:.5 -:.5 C5:.5 A4:.5 | G#4:.5 -:.5 E5^:.5 D#5:.5 E5:.5 -:.5 B4:1 | A4:.5 -:.5 E5^:.5 D#5:.5 E5:.5 -:.5 G5:.5 F#5:.5 | E5:1 C5:.5 A4:.5 F#4^:1.5 -:.5 | "
         "A4:.5 C5:.5 F5^:1 E5:.5 C5:.5 A4:1 | B4:.5 D5:.5 F5^:1 D5:1 B4:1 | G#4:.5 B4:.5 D5:.5 E5:.5 G#5^:1 E5:1 | B4:1 G#4:1 E4:1 -:1")
MARCH2 = ("A4:.5 -:.5 E5^:.5 D#5:.5 E5:.5 -:.5 C5:.5 A4:.5 | G#4:.5 -:.5 E5^:.5 D#5:.5 E5:.5 -:.5 G#5:1 | A5:.5 -:.5 E5^:.5 D#5:.5 E5:.5 -:.5 G5:.5 F#5:.5 | E5:1 C5:.5 A4:.5 F#5^:1.5 -:.5 | "
          "A5:.5 G5:.5 F5^:1 E5:.5 C5:.5 A4:1 | D5:.5 F5:.5 A5^:1 F5:1 D5:1 | B4:.5 D5:.5 G#5^:.5 F5:.5 E5:1 G#4:1 | A4:1 E5:.5 E5:.5 A5^:1 -:1")
line(tin, 7, MARCH, 78, gate=0.7)
line(tin, 15, MARCH2, 82, gate=0.7)
line(toy, 15, MARCH2, 62, shift=12, gate=0.6)
line(tin, 43, MARCH, 88, gate=0.65)
line(tin, 51, MARCH2, 92, gate=0.65)
line(toy, 43, MARCH, 70, shift=12, gate=0.6)
line(toy, 51, MARCH2, 76, shift=12, gate=0.6)

# ---- cartwheels: the chord rolls over its own top note
WHEEL = ("A5:.5 F5:.5 D5:.5 F5:.5 A5^:1 C6:1 | B5:.5 G5:.5 D5:.5 G5:.5 B5^:1 D5:1 | G5:.5 E5:.5 C5:.5 E5:.5 G5^:1 B5:1 | A5:.5 F5:.5 C5:.5 F5:.5 A5^:1 E5:1 | "
         "F5:.5 D5:.5 B4:.5 D5:.5 F5^:1 A5:1 | E5:.5 D5:.5 B4:.5 D5:.5 G#5^:1 B5:1 | C6:.5 A5:.5 E5:.5 A5:.5 C6^:1 B5:.5 A5:.5 | G#5:1 E5:1 B4:1 -:1")
line(toy, 23, WHEEL, 78, gate=0.75)
ANSWERS = "-:2 D5:.5 A4:.5 F4:1 | -:2 B4:.5 G4:.5 D4:1 | -:2 E5:.5 C5:.5 G4:1 | -:2 C5:.5 A4:.5 F4:1 | -:2 D5:.5 B4:.5 F4:1 | -:2 B4:.5 G#4:.5 E4:1 | -:2 E5:.5 C5:.5 A4:1 | -:3 B4:.5 E4:.5"
line(tin, 23, ANSWERS, 54, gate=0.7)

# ---- the locket
line(box, 31, "G4:1 E5^:2 D5:1 | B4:2 D5:2 | C5:1 A5^:2 G5:1 | G5:1 E5:3 | F5:1 A5:1 C6^:1 A5:1 | G5:2 E5:1 C5:1 | F5:1.5 E5:.5 D5:1 A4:1 | C5:2 D5:2 | A5:1 C6^:2 A5:1 | Ab5:1 C6:2 D6^:1 | C6:2 G5:1 E5:1 | D5:1 B4:1 G#4:1 E4:1", 68)
# ---- the spring gives out: the march in the box, dropping notes
line(box, 59, "A4:.5 -:.5 E5^:.5 D#5:.5 E5:.5 -:.5 C5:.5 A4:.5 | G#4:.5 -:.5 E5:.5 D#5:.5 E5:1 B4:1 | A4:.5 -:.5 E5:.5 D#5:.5 E5:1 -:1 | E5:1 C5:1 F#4:2 | A4:1 F5^:1 E5:1 C5:1 | B4:1 G#4:1 E4:2 | A4:4 | -:4", 64)
box.note(66, 2, "E6", 2, velocity=50)

low = {"A": 33, "G#": 32, "G": 31, "F#": 30, "F": 29, "E": 28, "D": 38, "B": 35, "C": 36}
def root(chord):
    head = chord.split("/")[-1] if "/" in chord else chord
    return low[head[:2] if head[1:2] == "#" else head[0]]


def other(chord, bass_note):
    """The bass's second note: the fifth of the chord, or its root where the fifth is in the bass already."""
    head = chord.split("/")[0]
    pc = {"A": 9, "G#": 8, "G": 7, "F#": 6, "F": 5, "E": 4, "D": 2, "B": 11, "C": 0}[head[:2] if head[1:2] == "#" else head[0]]
    want = (pc + (6 if "b5" in head else 7)) % 12
    if want == bass_note % 12:
        want = pc
    return next(p for p in range(bass_note - 4, bass_note + 8) if p % 12 == want)


voices = voice_lead(CHORDS, voices=3, low=52, high=70, start=[57, 60, 64], against=sounding(song, tin, box))
for bar, chord in enumerate(CHORDS, 1):
    r, tones = root(chord), voices[bar - 1]
    fifth = other(chord, r)
    marching = 3 <= bar <= 22 or 43 <= bar <= 58
    if marching:                                              # 3 + 3 + 2, and a stumble
        bass.note(bar, 1, r + 12, 0.75, velocity=84)
        if bar % 4 == 2:
            bass.note(bar, 2.75, fifth + 12, 0.5, velocity=74)
            bass.note(bar, 4.25, r + 12, 0.5, velocity=66)
        else:
            bass.note(bar, 2.5, fifth + 12, 0.75, velocity=76)
            bass.note(bar, 4, r + 12, 0.5, velocity=72)
            if bar % 2:
                bass.note(bar, 4.5, fifth + 12 if bar % 4 == 1 else r + 14 if r + 14 != 47 else r + 12, 0.5, velocity=60)
        if bar >= 5:
            for beat in (2, 4) if bar % 4 != 2 else (2, 3.5, 4.5):
                broken = bar >= 43 and beat == 4               # in the parade the second chord rattles apart
                for i, p in enumerate(tones):
                    harpsi.note(bar, beat + (0.25 * i if broken else 0), p, 0.25 if broken else 0.4, velocity=64 + 2 * i + (6 if bar >= 43 else 0))
    elif 23 <= bar <= 30:
        bass.note(bar, 1, r + 12, 1.5, velocity=76)
        bass.note(bar, 3, fifth + 12, 1, velocity=68)
        for beat in (1.5, 2.5, 3.5, 4.5):
            harpsi.note(bar, beat, tones[int(beat * 2) % 3], 0.4, velocity=56)
    elif 31 <= bar <= 42:
        bass.note(bar, 1, r + 12, 3, velocity=62)
        for beat, step, beats in ((1.5, 0, 1), (2, 1, 1), (2.5, 2, 1), (3.5, 1, 1), (4, 2, 1)) if bar % 4 != 2 else ((1.5, 0, 1.5), (2.5, 2, 2), (4, 1, 1)):
            wheels.note(bar, beat, tones[step], beats, velocity=56 - (4 if step == 1 else 0))
    elif 59 <= bar <= 64:
        bass.note(bar, 1, r + 12, 1.5, velocity=70 - 3 * (bar - 59))
        if bar < 62:
            for p in tones:
                harpsi.note(bar, 3, p, 0.4, velocity=52 - 4 * (bar - 59))

held(oil, voices, [b for b in range(7, 65) if not 23 <= b <= 30], lambda bar: 54 if 31 <= bar <= 42 else 60 if bar < 43 else 68, breaks=(15, 31, 39, 43, 51, 59))

# ---- the acrobats against the parade
for bar in range(43, 59):
    if bar % 4 == 2:
        continue
    tones = voices[bar - 1]
    roll = [tones[2] + 12, tones[1] + 12, tones[0] + 12, tones[1] + 12]
    start = 1 if bar % 2 else 3
    for i, p in enumerate(roll):
        wheels.note(bar, start + i * 0.5, p, 0.5, velocity=66 - i * 3)

# ---- tick, tock; the ratchet of the key
for i in range(12):
    ticks.note(1 + i // 8, 1 + (i % 8) * 0.5, 37, 0.25, velocity=50 + i * 3)
for i in range(3):
    ticks.note(2, 3 + i * 0.25, 37, 0.25, velocity=72)
for bar in range(3, 63):
    quiet, busy = 31 <= bar <= 42, 43 <= bar <= 58
    for beat in (1, 2, 3, 4):
        if quiet and beat in (2, 4) and bar % 2:
            continue
        ticks.note(bar, beat, 37 if beat % 2 else 42, 0.25, velocity=(50 if quiet else 70 if beat % 2 else 60) - (max(0, bar - 58) * 6))
        if not quiet and bar >= 7 and bar < 59:
            ticks.note(bar, beat + 0.5, 70, 0.25, velocity=44 if beat % 2 else 38)
    if (7 <= bar <= 22 or busy) and bar % 4 != 2:
        ticks.note(bar, 1, 36, 0.5, velocity=66 if not busy else 78)
        ticks.note(bar, 2.5, 36, 0.5, velocity=54 if not busy else 66)
    if busy and bar % 8 == 2:
        for i in range(4):
            ticks.note(bar, 4 + i * 0.25, 37, 0.25, velocity=56 + 8 * i)

song.project["plan"] = {
    "identity": "a march on a bent axle, its harmony oozing down by semitones",
    "high_point": {"section": "parade", "means": "march, its octave, cartwheels and strings together, four beats a minute faster"},
    "sections": [{"section": "key"}, {"section": "march", "leads": "tin"}, {"section": "cartwheel", "leads": "toy", "answers": ["tin"], "differs": "the circle of fifths, no march bass"},
                 {"section": "locket", "leads": "box", "dynamics": "softer", "differs": "C major, broken chords, half the ticking"},
                 {"section": "parade", "leads": "tin", "dynamics": "louder", "differs": "everything together and faster"},
                 {"section": "spring", "leads": "box", "dynamics": "softer", "differs": "the march in the music box, slowing until it stops"}]}
finish(song, HERE)
