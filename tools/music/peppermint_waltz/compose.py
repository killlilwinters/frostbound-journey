"""Peppermint Waltz: a music box in an attic. F major, 3/4, 120 beats a minute, wound down at the end."""
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent))
from common import Song, finish, held, line, sounding, surge, words  # noqa: E402
from musiclib.voicing import voice_lead  # noqa: E402

BARS = 84
# The spring runs down over the last twelve bars.
WIND_DOWN = [[0, 116], [3 * 4, 120], [3 * 72, 120], [3 * 76, 104], [3 * 79, 84], [3 * 81, 62], [3 * 83, 48]]
song = Song("Peppermint Waltz", bars=BARS, tempo=WIND_DOWN, meter=(3, 4), tail_seconds=3, brief="A small music box waltz with plucked bass and jingles")
for ident, bars, intent in (("winding", 4, "the box is wound and starts"), ("dance", 16, "the tune"), ("frown", 16, "the same steps in the minor, an arch that falls"),
                            ("again", 16, "the tune with a second voice"), ("smile", 20, "the arch of the minor turned over, in the major"), ("rundown", 12, "the box alone, slower and slower")):
    song.section(ident, bars, intent)
song.project["style"] = {"primary": "orchestral/classical-era", "borrow": {"timbre": "electronic/ambient"}}
words(song, HERE,
      "In the attic stands a cardboard theatre. A paper pufferfish with a painted frown and a button for a navel waltzes with a mop; popcorn jumps in a pan on its trivet and a pinwheel turns in the steam. "
      "A cicada shell winds the music box, water ticks down a little aqueduct of gutters, and when the dance is done someone turns the fish upside down: the frown, flat as a pancake, is a smile. Then the spring runs out.",
      [{"level": "melody", "what": "the pinwheel: a turn in eighths before each leap", "where": "music box, bars 5-20 and 37-52"},
       {"level": "form", "what": "the frown turned over: the minor section's arch comes back upside down in the major", "where": "bars 21-36 against 53-68"},
       {"level": "rhythm", "what": "popcorn: single high plucks off the beat, more of them as the pan gets hot", "where": "pops, bars 29-72"},
       {"level": "sounds", "what": "a music box, a paper-dry plucked bass, marimba and small jingles", "where": "all sections"}])

A = "F F C7/E C7 Gm7 C7 F F/A Bb Bdim7 F/C D7 Gm7 C7 F F"
FROWN = "Dm A7/C# Dm D7 Gm C7 F A7 Dm G7/B C7/Bb F/A Bb Gm6 A7 C7"
SMILE = "F Dm7 Gm7 C7 Am7 D7 Gm7 C7 F F7/Eb Bb/D Bbm/Db F/C C7 F F F7/Eb Bb/D C7 F"
CHORDS = f"F C7 F C7 {A} {FROWN} {A} {SMILE} F F C7/E C7 Gm7 C7 F F Bb C7 F F".split()
assert len(CHORDS) == BARS
for bar, chord in enumerate(CHORDS, 1):
    song.harmony(bar, 1, chord)

box = song.part("box", "melody", **surge("rare_earth/plucks/music_box"), mix=dict(level_dbfs=-20, reverb_db=-15, pan=0.0))
second = song.part("second", "countermelody", **surge("nick_moritz/keys/marimba"), mix=dict(level_dbfs=-25, reverb_db=-17, pan=0.3))
bass = song.part("bass", "bass", **surge("fingered_bass"), mix=dict(level_dbfs=-21.5, reverb_db=-26, lowpass=1800))
pluck = song.part("pluck", "rhythm", **surge("kinsey_dulcet/plucks/no_frills_harp_pluck"), mix=dict(level_dbfs=-26.5, reverb_db=-16, pan=-0.25, highpass=160))
glass = song.part("glass", "melody", **surge("fantasy_bell"), mix=dict(level_dbfs=-27, reverb_db=-12, pan=0.15, highpass=300))
pops = song.part("pops", "effect", **surge("bell_pluck"), mix=dict(level_dbfs=-32, reverb_db=-14, pan=-0.5, highpass=500))
warm = song.part("warm", "texture", **surge("juno_60_strings"), mix=dict(level_dbfs=-32, reverb_db=-14, highpass=200, lowpass=5000))
jingles = song.part("jingles", "drums", engine="drum_synth", kit={"style": "909"}, mix=dict(level_dbfs=-36, reverb_db=-16, pan=0.4, highpass=2500))

# ---- the tune, with its pinwheel turn
TUNE = ("C5:.5 D5:.5 E5:.5 F5:.5 A5^:1 | A5:2 G5:1 | G5:.5 F5:.5 E5:.5 F5:.5 G5^:1 | Bb5:2 -:1 | Bb5:.5 A5:.5 G5:.5 A5:.5 Bb5^:1 | D6:1 C6:1 E5:1 | F5:1 A5:1 C6^:1 | C6:2 -:1 | "
        "D6:.5 C6:.5 Bb5:.5 C6:.5 D6^:1 | Ab5:1 B5:1 D6:1 | C6:1.5 A5:.5 F5:1 | F#5:1 A5:1 C6^:1 | Bb5:1 A5:.5 G5:.5 D5:1 | E5:1 G5:.5 F5:.5 E5:1 | F5^:2 C5:1 | F5:1 -:2")
line(box, 1, "-:3 | -:3 | C5:1 F5:1 A5:1 | G5:1 E5:1 -:1", 62, 3)
line(box, 5, TUNE, 74, 3)
line(box, 37, TUNE, 78, 3)
# The frown: up and over, down again.
line(second, 21, "D5:1 F5:.5 A5^:.5 F5:1 | E5:2 C#5:1 | D5:1 F5:.5 A5:.5 D6^:1 | C6:2 F#5:1 | Bb5:1 D6^:.5 Bb5:.5 G5:1 | Bb5:1 G5:.5 E5:.5 C5:1 | A5:2 C5:1 | C#5:1 E5:1 G5:1 | "
                 "D5:1 F5:.5 A5^:.5 F5:1 | D5:1 F5:.5 G5:.5 B5^:1 | C6:1 Bb5:1 G5:1 | A5:2 F5:1 | D5:1 F5:.5 Bb5^:.5 F5:1 | E5:1 G5:1 Bb5:1 | A5:1.5 G5:.5 E5:1 | G5:1 E5:1 C5:1", 76, 3)
# The smile: the same steps, down and up.
SMILING = ("A5:1 F5:.5 C5^:.5 F5:1 | A5:2 C6:1 | Bb5:1 G5:.5 D5^:.5 G5:1 | Bb5:2 D6:1 | C6:1 A5:.5 E5^:.5 A5:1 | C6:2 D6:1 | D6:1 Bb5:.5 G5^:.5 Bb5:1 | E6^:1.5 D6:.5 C6:1 | "
           "A5:1 F5:.5 C5^:.5 F5:1 | A5:1 C6:1 Eb6^:1 | D6:2 Bb5:1 | Db6:2 Bb5:1 | C6:1 A5:.5 F5:.5 A5:1 | G5:1 Bb5:.5 A5:.5 G5:1 | F5:1 A5:1 C6:1 | F6^:2 C6:1 | "
           "Eb6:1 C6:.5 A5:.5 C6:1 | D6:1 Bb5:.5 F5:.5 Bb5:1 | E6^:1 D6:.5 C6:.5 G5:1 | F5:2 -:1")
line(box, 53, SMILING, 82, 3)
line(glass, 53, SMILING, 66, 3)
# The spring runs out in the middle of the tune.
line(box, 73, "C5:.5 D5:.5 E5:.5 F5:.5 A5^:1 | A5:2 G5:1 | G5:.5 F5:.5 E5:.5 F5:.5 G5:1 | Bb5:2 -:1 | Bb5:.5 A5:.5 G5:.5 A5:.5 Bb5:1 | D6:1 C6:1 E5:1 | F5:1 A5:1 C6:1 | C6:3 | D6:1 Bb5:1 F5:1 | E5:1 G5:2 | F5:3 | -:3", 66, 3)
glass.note(84, 1, "F6", 2, velocity=58)

# ---- the second voice when the tune comes back, moving where the tune rests
line(second, 37, "F4:3 | C5:1 Bb4:1 A4:1 | G4:3 | E4:1 G4:1 Bb4:1 | D5:3 | Bb4:1 A4:1 G4:1 | A4:2 C5:1 | F4:1 A4:.5 Bb4:.5 C5:1 | F4:3 | F4:1.5 G4:.5 Ab4:1 | A4:2 C5:1 | D5:1 C5:1 A4:1 | G4:3 | Bb4:2 G4:1 | A4:1 Bb4:.5 A4:.5 G4:1 | A4:1 C5:1 F5:1", 62, 3)
line(second, 53, "F4:3 | D5:1 C5:.5 A4:.5 F4:1 | D4:3 | E5:1 C5:.5 Bb4:.5 G4:1 | E4:3 | F#4:1 A4:.5 C5:.5 D5:1 | G4:3 | G4:1 Bb4:1 E5:1 | F4:3 | F4:1 A4:.5 C5:.5 F5:1 | F4:1 Bb4:1 D5:1 | F4:1 Bb4:1 Db5:1 | F4:3 | E4:1 G4:1 Bb4:1 | "
                 "A4:1 F4:.5 A4:.5 C5:1 | A4:1 F4:1 C4:1 | F4:1 A4:1 Eb5:1 | F4:1 Bb4:1 D5:1 | E4:1 G4:1 Bb4:1 | A4:2 -:1", 64, 3)

# ---- one, two, three
ROOTS = {"C": 36, "C#": 37, "Db": 37, "D": 38, "Eb": 39, "E": 40, "F": 41, "F#": 42, "G": 43, "A": 45, "Bb": 46, "B": 47}
def root(chord):
    name = chord.split("/")[-1] if "/" in chord else chord[:2] if chord[1:2] in ("b", "#") else chord[0]
    return ROOTS[name]


voices = voice_lead(CHORDS, voices=3, low=53, high=70, start=[57, 60, 65], against=sounding(song, box, second, beats_in_bar=3))
for bar, chord in enumerate(CHORDS, 1):
    if bar > 80:
        break
    low, tones = root(chord), voices[bar - 1]
    lively = 53 <= bar <= 72
    if bar == 1:
        continue
    bass.note(bar, 1, low, 1 if bar % 2 or lively else 1.5, velocity=78 if bar % 4 == 1 else 70)
    if lively and bar % 4 == 0:                                # a walk into the next line
        step = root(CHORDS[bar]) if bar < BARS else low
        bass.note(bar, 3, step + (2 if step + 2 <= 48 and step != low + 2 else -1), 1, velocity=62)
    if bar <= 72 or bar % 2 == 1:
        soft = 12 if bar > 72 else 0
        breath = bar % 8 == 0 and bar <= 72                    # the dancer stops for a moment at the end of a line
        if 37 <= bar <= 52:                                    # the second time round the hand rolls the chord
            steps = ((2, (0, 1), 56), (2.5, (2,), 54), *(() if breath else ((3, (1, 2), 50),)))
        else:
            steps = ((2, (0, 1, 2), 58), *(() if breath else ((3, (1, 2) if bar % 2 else (0, 2), 52),)))
        for beat, which, touch in steps:
            for i in which:
                pluck.note(bar, beat, tones[i], 0.5, velocity=touch + (4 if i == 2 else 0) - soft)

held(warm, voices, range(21, 73), lambda bar: 52 if bar < 37 else 58 if bar < 53 else 66, beats_in_bar=3, breaks=(29, 37, 45, 53, 61, 69))

# ---- popcorn: first a few, then a panful
PAN = ((29, 2.5), (31, 1.5), (32, 3.5), (34, 2.5), (35, 3.5), (36, 1.5), (36, 2.5), (36, 3.5), (40, 3.5), (44, 2.5), (44, 3.5), (48, 1.5), (50, 2.5), (52, 1.5), (52, 2.5), (52, 3.5),
       (54, 3.5), (56, 2.5), (56, 3.5), (58, 3.5), (60, 1.5), (60, 3.5), (62, 2.5), (63, 1.5), (63, 3.5), (64, 2.5), (66, 1.5), (66, 3.5), (68, 2.5), (68, 3.5), (69, 1.5), (70, 2.5), (71, 1.5), (71, 2.5), (71, 3.5))
for i, (bar, beat) in enumerate(PAN):
    tones = sorted(p % 12 for p in voices[bar - 1])
    pops.note(bar, beat, 84 + tones[(i * 2 + bar) % len(tones)], 0.5, velocity=60 + (i * 7) % 18)

# ---- jingles on two and three, and a shake into each new dance
for bar in range(5, 73):
    if 21 <= bar <= 28:
        continue
    jingles.note(bar, 2, 70, 0.5, velocity=62)
    jingles.note(bar, 3, 70, 0.5, velocity=52)
    if bar in (20, 36, 52, 60, 68, 72):
        for i in range(3):
            jingles.note(bar, 3.25 + i * 0.25, 70, 0.25, velocity=50 + i * 8)

song.project["plan"] = {
    "identity": "a turn in eighths and a leap; a minor arch that returns upside down in the major",
    "high_point": {"section": "smile", "means": "box and glass in unison up to F6, strings and popcorn under them"},
    "sections": [{"section": "winding"}, {"section": "dance", "leads": "box"},
                 {"section": "frown", "leads": "second", "differs": "the marimba leads in D minor, without jingles at first"},
                 {"section": "again", "leads": "box", "answers": ["second"], "differs": "the marimba answers where the tune rests"},
                 {"section": "smile", "leads": "box", "dynamics": "louder", "differs": "the frown turned over in F major, doubled by glass"},
                 {"section": "rundown", "leads": "box", "dynamics": "softer", "differs": "the box alone over a thinning bass, slowing to a stop"}]}
finish(song, HERE)
