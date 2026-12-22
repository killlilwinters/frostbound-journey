"""Midnight Aurora: a slow walk home under green light. D major, 66 beats a minute."""
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent))
from common import Song, finish, held, line, sounding, surge, words  # noqa: E402
from musiclib.voicing import voice_lead  # noqa: E402

song = Song("Midnight Aurora", bars=40, tempo=66, tail_seconds=9, brief="Slow ambient record for a snowy night: glass bells, choir, harp and one held thread")
for ident, bars, intent in (("street", 4, "the thread and a breath of choir"), ("walk", 8, "the tune, low and alone"), ("birdbath", 8, "borrowed from the minor: ice over dark water"),
                            ("sky", 12, "the light opens"), ("home", 8, "the tune again, and the thread let go")):
    song.section(ident, bars, intent)
song.project["style"] = "electronic/ambient"
words(song, HERE,
      "After the party someone in a hoodie pushes a scooter home through the slush with a square of fudge in the pocket. A vent on a roof breathes warm air. Over it the aurora hangs like linen "
      "that a silkworm is still weaving, one green warp thread held from edge to edge; it dips a fin into the frozen birdbath, where a beetle sleeps under the ice and a fishing bob has stopped mid-float.",
      [{"level": "harmony", "what": "the warp thread: one A held through every chord, a different degree each time, let go once near the end", "where": "bars 1-37"},
       {"level": "rhythm", "what": "the scooter: a push and two glides, on 1, 2 and a half and 4", "where": "electric piano, bars 5-12 and 21-36"},
       {"level": "form", "what": "the walk: street, birdbath, open sky, home", "where": "all sections"},
       {"level": "sounds", "what": "linen is the choir, ice the glass bell, the woven warp the harp", "where": "all sections"}])

CHORDS = ("Dadd9 Dadd9 Gmaj9 Dadd9 | Dmaj9 F#m7 Bm9 Bm9/A Gmaj9 D/F# Em11 A7sus4 | Bbmaj7 F/A Gm9 Dm7/F Bbmaj7 C6/9 A7sus4 A7 | "
          "Dmaj9 A/C# Bm9 F#m7/A Gmaj9 D/F# Em9 A7sus4 Gmaj9 A/G F#m7 Bm9 | Gmaj9 D/F# Em11 A7sus4 Dmaj9 Gm6/D Dadd9 Dadd9").replace("|", "").split()
for bar, chord in enumerate(CHORDS, 1):
    song.harmony(bar, 1, chord)
BASS = "D D G D  D F# B A G F# E A  Bb A G F Bb C A A  D C# B A G F# E A G G F# B  G F# E A D D D D".split()
low = {"D": 38, "C#": 37, "C": 36, "E": 40, "F": 41, "F#": 42, "G": 43, "A": 33, "Bb": 34, "B": 35}

bells = song.part("bells", "melody", **surge("fantasy_bell"), mix=dict(level_dbfs=-20, reverb_db=-9.5, pan=0.0))
choir = song.part("choir", "texture", **surge("factory/pads/synth_choir_mw_o_ah"), mix=dict(level_dbfs=-29, reverb_db=-9.5, highpass=160))
ground = song.part("ground", "bass", **surge("moody_pad"), mix=dict(level_dbfs=-25, reverb_db=-24, lowpass=900))
thread = song.part("thread", "harmony", engine="synth", synth={"oscillators": [{"wave": "sine", "level": 1.0}, {"wave": "triangle", "level": 0.25, "octave": 1}],
                                                              "amp": {"attack": 1.4, "decay": 0.5, "sustain": 0.9, "release": 2.5}},
                   mix=dict(level_dbfs=-33, reverb_db=-10, pan=0.15))
keys = song.part("keys", "rhythm", **surge("soft_suitcase"), mix=dict(level_dbfs=-26, reverb_db=-13, pan=-0.2, space="hall"))
harp = song.part("harp", "harmony", **surge("dan_maurer/plucks/comb_harp"), mix=dict(level_dbfs=-28, reverb_db=-9.5, pan=0.25, highpass=180))
glints = song.part("glints", "effect", **surge("rare_earth/plucks/music_box"), mix=dict(level_dbfs=-31, reverb_db=-6, pan=-0.35, highpass=400))

# ---- the tune
line(bells, 5, "-:1 A4:1 E5^:1.5 D5:.5 | C#5:2.5 A4:.5 C#5:1 | D5:3 C#5:1 | F#5^:3 -:1 | -:1 A4:1 D5:1.5 B4:.5 | A4:2.5 F#4:.5 A4:1 | G4:1 A4:1 B4:2 | A4:3 -:1", 66)
line(bells, 13, "D5:1.5 F5:.5 A5^:2 | G5:.5 F5:.5 C5:2.5 -:.5 | Bb4:1.5 D5:.5 F5:2 | E5:.5 D5:.5 A4:2.5 -:.5 | D5:1.5 F5:.5 A5^:1 F5:1 | E5:3 -:1 | D5:2 E5:2 | C#5:3 A4:1", 58)
line(bells, 21, "A4:1 E5^:1.5 D5:.5 F#5:1 | E5:3 C#5:.5 D5:.5 | F#5:1 B5^:2 A5:1 | A5:1.5 F#5:.5 C#5:2 | D5:1 A5^:1.5 G5:.5 B5:1 | A5:3 F#5:.5 A5:.5 | F#5:1.5 G5:.5 E5:1 B4:1 | D5:2 E5:2 | "
              "D5:1 B5^:1.5 A5:.5 D6^:1 | C#6^:3 A5:.5 B5:.5 | C#6:1.5 A5:.5 F#5:1 E5:1 | D5:4", 78)
line(bells, 33, "-:1 A4:1 D5:1.5 B4:.5 | A4:2.5 F#4:.5 A4:1 | G4:1 A4:1 B4:2 | A4:1.5 D5:.5 E5:2 | F#5^:4 | E5:1.5 D5:.5 Bb4:2 | A4:4 | -:4", 60)

# ---- the ground, one breath a bar
for bar, name in enumerate(BASS, 1):
    quiet = 13 <= bar <= 20 or bar <= 4
    ground.note(bar, 1, low[name], 4 if bar < 40 else 4, velocity=54 if quiet else 64)
    if 21 <= bar <= 32:
        ground.note(bar, 1, low[name] + 12, 4, velocity=32)

# ---- linen: four voices that move as little as they can
voices = voice_lead(CHORDS, voices=4, low=54, high=76, start=[57, 62, 64, 66], against=sounding(song, bells))
held(choir, voices, range(1, 41), lambda bar: 54 if bar <= 12 else 44 if bar <= 20 else 70 if bar <= 32 else 54, breaks=(5, 13, 21, 29, 33))

# ---- the thread
for bar, beats in ((1, 16), (5, 32), (13, 32), (21, 48), (33, 20)):
    thread.note(bar, 1, "A4" if bar not in (13, 21) else "A5", beats, velocity=70 if bar != 13 else 52)
    if bar == 21:
        thread.note(bar, 1, "A4", beats, velocity=62)
thread.note(39, 1, "A4", 8, velocity=60)

# ---- the scooter: a push, two glides
for bar in list(range(5, 13)) + list(range(21, 37)):
    tones = voices[bar - 1]
    push, rest = 70 if bar >= 21 else 62, bar in (12, 28, 36)
    keys.note(bar, 1, tones[0], 1.5, velocity=push)
    keys.note(bar, 1, tones[2], 1.5, velocity=push - 8)
    keys.note(bar, 2.5, tones[1], 1.5, velocity=push - 14)
    if not rest:
        keys.note(bar, 4, tones[3], 1, velocity=push - 12)
        if bar % 2 == 0:
            keys.note(bar, 4.5, tones[1], 0.5, velocity=push - 20)

# ---- the weaving: the harp climbs the chord and comes back by another way each bar
FIGURES = ((0, 1, 2, 3, 4, 3, 2, 1), (0, 2, 1, 3, 2, 4, 3, 5), (4, 3, 2, 1, 0, 1, 2, 3), (0, 1, 3, 2, 4, 5, 4, 2))
for bar in range(21, 37):
    tones = voices[bar - 1]
    ladder = [*tones, tones[0] + 12, tones[1] + 12]
    thin = bar >= 33
    for i, step in enumerate(FIGURES[bar % 4]):
        if thin and i % 2:
            continue
        harp.note(bar, 1 + i * 0.5, ladder[step], 1.0 if not thin else 1.5, velocity=(70 if i % 4 == 0 else 60) - (10 if thin else 0))
for bar in range(13, 21):                                      # drips into the birdbath
    tones = voices[bar - 1]
    for beat, step in (((1, 3), (3.5, 1)) if bar % 2 else ((2, 2), (4.5, 0))):
        harp.note(bar, beat, tones[step] + 12, 1.5 if beat < 4 else 0.5, velocity=50)

# ---- glints of frost, off the beat and never twice in one place
for bar, beat, pitch in ((1, 3, "F#6"), (2, 2.5, "E6"), (3, 4, "D6"), (4, 2, "A6"), (4, 3.5, "F#6"), (8, 4, "D6"), (12, 3, "E6"), (12, 4.5, "D6"), (13, 4, "D6"), (14, 4.5, "A5"),
                         (15, 4, "D6"), (16, 4.5, "F6"), (18, 4, "D6"), (18, 4.5, "G6"), (20, 4.5, "E6"), (22, 4.5, "A6"), (24, 3.5, "C#6"), (26, 2.5, "D6"), (28, 4, "A6"),
                         (30, 2, "E6"), (30, 3, "A6"), (32, 2, "F#6"), (32, 3.5, "A6"), (36, 4.5, "E6"), (37, 3, "A6"), (39, 3, "F#6"), (40, 1, "D6"), (40, 2.5, "A6")):
    glints.note(bar, beat, pitch, 1.5, velocity=60)

song.project["plan"] = {
    "identity": "one A held through all the harmony, and a tune that leaps a fifth and leans back",
    "high_point": {"section": "sky", "means": "the tune an octave up reaching D6 in bar 29, harp and keys running, choir louder"},
    "sections": [{"section": "street", "sounds": ["thread", "choir", "ground", "glints"]},
                 {"section": "walk", "leads": "bells", "differs": "the tune and the scooter's keys enter"},
                 {"section": "birdbath", "leads": "bells", "dynamics": "softer", "differs": "chords borrowed from D minor; keys stop, the harp drips"},
                 {"section": "sky", "leads": "bells", "register": {"bells": "higher"}, "dynamics": "louder", "differs": "the harp weaves in eighths"},
                 {"section": "home", "leads": "bells", "dynamics": "softer", "differs": "the walk's tune over a new bass; the thread stops for one bar"}]}
finish(song, HERE)
