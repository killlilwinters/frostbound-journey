"""Every land at the hours its own piece was not written for.

The sun changes what a land sounds like and not what it is: the tune stays, and so does the instrument that belongs there. What is dark at night is played in major
by day, chord by chord (`brighten`), quicker, higher and with less room around it. What is bright by day lies down at night. A morning opens upwards and stops
before it is finished; an evening is the second half of the tune, going down. Those two are short, because the sun is.
"""
from __future__ import annotations

import lands_new as new
import lands_old as old
import events
from hours import PIECES, at, brighten, chord, chords  # noqa: F401
from lands_new import UNDER, WALTZ, _bubble, _clink, _page, crackle, minor, part, up
from synth import midi

TWO_UP = (0, 1, 2, 3, 4, 5)


def shifted(cs, by):
    return [[p + by for p in c] for c in cs]


def only(tune, a, b):
    """A stretch of a tune, counted from its own beginning again."""
    return part(tune, a, b)


# =========================================================================== the birches: at home by day
_SILVER = "Chimes of the Silver Canopy"
_G = shifted(chords(UNDER), 5)                                                       # the waltz is written in D, this is G


@at("sleigh_bell_woods", "morning", new.sleigh_bell_woods, _SILVER, 28, 3, 84, (2.6, .25, 5.0), air=(.010, 500, 3000))
def _(m, g):
    m.hold("high", 0, [_G[0], _G[7]], 1, 12, long=4)
    m.roll("celesta", 1, [_G[0], _G[5], _G[7]], (0, None, 1, None, 2, None), .5, .8, 12, bus="far")
    m.roll("harp", 4, _G, TWO_UP, .5, .85)
    m.low("harp", 8, _G[4:], .8)
    m.tune("flute", 4, only(WALTZ, 0, 24), .9, 5, .2)
    m.hold("strings", 10, _G[6:], .75)
    m.tune("celesta", 12, only(WALTZ, 24, 48), .95, 17)
    m.tune("cello", 12, only(WALTZ, 24, 48), .55, -7, -.2)
    m.hold("high", 20, [_G[0], _G[10]], 1, 12, long=4)
    m.roll("celesta", 21, [_G[7], _G[0], _G[5], _G[0]], (0, None, 1, None, 3, None), .5, .6, 12, bus="far")
    m.pulse("sleigh", 4, 16, ((0, .3),), pan=.5, bus="far")


@at("sleigh_bell_woods", "evening", new.sleigh_bell_woods, _SILVER, 27, 3, 74, (2.8, .4, 5.5), air=(.010, 400, 2200))
def _(m, g):
    m.hold("soft", 0, _G[12:16], 1)
    m.roll("harp", 2, _G[14:16] + _G[8:] + _G[8:], (5, 3, 2, 1, 0, None), .5, .7)
    m.low("harp", 4, _G[8:] + _G[8:16], .8)
    m.tune("cello", 4, only(WALTZ, 24, 48), .9, -7, -.1)
    m.hold("soft", 4, _G[8:], .9)
    m.tune("box", 13, only(WALTZ, 24, 48), .7, 17, .2, "far")
    m.hold("strings", 12, _G[8:], .7, pick=(1, 2))
    m.hold("high", 20, [_G[7]], .9, 12, long=6)
    m.stars("glock", 8, _G[8:] + _G[8:], .7)


@at("sleigh_bell_woods", "night", new.sleigh_bell_woods, _SILVER, 52, 3, 72, (3.0, .4, 6.5), air=(.014, 350, 1900))
def _(m, g):
    m.hold("glass", 0, [_G[0], _G[1], _G[4], _G[7]], .9, 0, long=2)
    m.tune("box", 8, WALTZ, .85, 17, .1)
    m.low("harp", 8, _G, .65)
    m.roll("harp", 8, _G, (None, 1, 2), 1.0, .75)
    m.hold("glass", 8, _G, .6, pick=(1, 3))
    m.hold("soft", 25, _G, .95)
    m.low("harp", 25, _G, .75)
    m.roll("harp", 25, _G, (None, None, 2, 1, 3, None), .5, .55)
    m.tune("cello", 25, WALTZ, .75, -7, -.1)
    m.tune("flute", 33, only(WALTZ, 24, 48), .42, 5, .35, "far")
    m.stars("glock", 25, _G, .8)
    m.tune("box", 43, only(WALTZ, 36, 48), .6, 17, .1, "far", stretch=1.25)
    m.hold("ooh", 41, [_G[12], _G[14], _G[0]], .55, long=3)


# =========================================================================== the bellflowers: at home by night
_BLOOM = "Lullaby of the Frozen Bloom"


@at("bellflower_ice_meadow", "morning", new.bellflower_ice_meadow, _BLOOM, 19, 4, 72, (3.0, .28, 5.5))
def _(m, g):
    c, song = chords(g["rock"]), g["song"]
    m.hold("glass", 0, [c[0], c[1], c[2], c[3]], .9, 12)
    m.stars("glock", 0, c + c + c[:2], 1.6, 1)
    m.roll("harp", 3, [c[3]] + c + c[:4], (0, 1, 2, 3, 2, 1, None, None), .5, .85, 12)
    m.low("harp", 4, c + c[:4], .75, up=12)
    m.tune("flute", 4, only(song, 0, 16), 1, 0, .2)
    m.tune("oboe", 8, only(song, 16, 32), .8, 0, -.2)
    m.hold("strings", 8, c[4:] + c[:4], .7)
    m.tune("celesta", 12, only(song, 0, 16), .6, 12, .3, "far")
    m.hold("high", 14, [c[0]], 1, 12, long=3.5)


@at("bellflower_ice_meadow", "day", new.bellflower_ice_meadow, _BLOOM, 44, 4, 92, (2.2, .3, 4.0), (.45, .85))
def _(m, g):
    c, song, other = chords(g["rock"]), g["song"], chords(g["chords"])
    m.roll("harp", 0, c[:4], (0, 1, 2, 3, 4, 3, 2, 1), .5, .9, 12)
    m.stars("glock", 0, c * 5, 1, .8)
    for first, x in ((4, .9), (12, 1), (28, 1.05)):                                    # the meadow in the sun
        m.roll("harp", first, c, (0, 1, 2, 1, 3, 2, 1, 2), .5, .85 * x, 12)
        m.low("pizz", first, c, .85 * x, ((0, 0), (2, 5)))
    m.tune("flute", 4, song, 1, 0, .2)
    m.tune("clarinet", 12, song, .9, 0, -.1)
    m.tune("celesta", 12, [(x[0] + 1, *x[1:]) for x in song if x[1] >= 1.5], .5, 24, .4, "far")
    m.hold("strings", 12, c, .7)
    m.hold("strings", 20, other, .95, 0)                                               # a cloud goes over it
    m.tune("vibes", 20, [(0, 4, "Bb4"), (4, 4, "G4"), (8, 4, "Eb5"), (12, 4, "D5"), (16, 4, "D5"), (20, 4, "C5"), (24, 4, "G5"), (28, 4, "F5")], .9, 0, .2)
    m.roll("harp", 20, other, (0, 1, 2, None, 2, 1, None, None), .5, .7)
    m.tune("flute", 28, song, 1.05, 0, .2)
    m.tune("violin", 28, song, .55, 0, -.2)
    m.hold("strings", 28, c, .9)
    m.pulse("shaker", 12, 8, ((1, .10), (3, .13)), pan=.5)
    m.pulse("shaker", 28, 8, ((1, .10), (3, .13)), pan=.5)
    m.roll("harp", 36, c[:6], (0, 1, 2, 3, 4, 3, 2, 1), .5, .7, 12)
    m.tune("flute", 37, only(song, 0, 8), .6, 0, .3, "far")
    m.hold("strings", 36, [c[0], c[2], c[0]], .6, long=2)


@at("bellflower_ice_meadow", "evening", new.bellflower_ice_meadow, _BLOOM, 17, 4, 66, (2.8, .4, 5.5))
def _(m, g):
    c, song = chords(g["rock"]), g["song"]
    m.hold("soft", 0, [c[0], c[1]] + c, .95)
    m.low("felt", 2, c + c[4:], .8, up=0, ring=3.4)
    m.hits("felt", 2, c + c[4:], (1.5, 3), .8, long=1.6, pan=0)
    m.tune("clarinet", 2, song, .85, 0, .15)
    m.tune("glass", 10, only(song, 16, 32), .8, 12, -.2)
    m.hold("soft", 10, c[4:] + [c[0]], .8)
    m.stars("glock", 6, c, .8, .8)


# =========================================================================== the terraces: at home by day
_CASCADE = "Stillness of the Glass Cascade"


@at("snowglobe_terraces", "morning", new.snowglobe_terraces, _CASCADE, 18, 4, 72, (3.2, .2, 6.0))
def _(m, g):
    c, air = chords(g["fall"]), g["air"]
    m.hold("high", 0, [c[0], c[4]], 1, 12, pick=(1, 3), long=3)
    m.roll("harp", 1, [c[0], c[1], c[2]] + c + c[:4], (0, 1, 2, 3, 4, 5, None, None), .5, .85, whole=True, ring=5)
    m.tune("vibes", 4, only(air, 0, 16), .9, 0, .25)
    m.tune("flute", 8, only(air, 16, 32), .85, 0, .1)
    m.hold("strings", 7, [c[3]] + c[4:] + c[:3], .7, pick=(1, 2))
    m.tune("celesta", 12, only(air, 0, 12), .55, 12, -.3, "far")
    m.roll("celesta", 15, [c[0]], (0, 1, 2, 3, 4, 5, 6, 7), .5, .5, 12, bus="far")


@at("snowglobe_terraces", "evening", new.snowglobe_terraces, _CASCADE, 16, 4, 60, (3.4, .35, 6.5))
def _(m, g):
    c, air = chords(g["fall"]), g["air"]
    m.roll("harp", 0, c[4:] + c + c[4:], (5, 4, 3, 2, 1, 0, None, None), .5, .75, whole=True, ring=5)
    m.hold("strings", 0, c[4:] + c + c[4:], .8, pick=(0, 1), bright=.25)
    m.tune("clarinet", 4, only(air, 16, 32), .85, -12, .1)
    m.tune("dulcimer", 8, only(air, 16, 32), .6, 0, -.25)
    m.tune("cello", 8, only(air, 16, 32), .5, -12, -.1)
    m.stars("vibes", 4, c, .8, .7, 12)


@at("snowglobe_terraces", "night", new.snowglobe_terraces, _CASCADE, 28, 4, 54, (4.0, .3, 8.0), (.65, .6))
def _(m, g):
    c, air = chords(g["fall"]), g["air"]
    for first in (0, 8, 20):                                                           # the water is ice now, and drips
        m.roll("celesta", first, c, (5, None, None, 3, None, 1, None, None) if first != 8 else (None, 4, None, None, 2, None, 0, None), .5, .55, 0, whole=True, bus="far")
    m.hold("pad", 0, [c[0], c[2], c[4], c[6]] * 3 + [c[0], c[2]], .8, -0, pick=(0, 1, 2), long=2)
    m.tune("cello", 4, air, .7, -12, -.1)
    m.hold("soft", 12, c, .9, pick=(1, 2, 3))
    m.tune("glass", 14, only(WALTZ, 0, 12), .8, 7, .2, stretch=1.6)
    m.tune("vibes", 20, only(air, 0, 16), .55, 0, .3, "far")
    m.stars("glock", 0, c * 3 + c[:4], .7, .7, 12)


# =========================================================================== the waxwood: at home by night
_WAX = "Vigil of the Burning Wax"
_FIRE = chords(["D2 A2 D3 F3 A3", "D2 A2 D3 F3 A3", "C2 G2 C3 E3 G3", "Bb1 F2 Bb2 D3 F3"])


def _wax(m, seed_gain):
    m.lay(crackle(m.seconds, m.rng, 5), 0, seed_gain, bus="dry")


@at("candlelit_waxwood", "morning", new.candlelit_waxwood, _WAX, 19, 4, 76, (2.0, .5, 4.0))
def _(m, g):
    c, tale = brighten(_FIRE, "D", g["tale"])
    _wax(m, .5)
    m.hold("soft", 0, [c[0], c[2]], 1, 12, long=2)
    m.roll("lute", 2, c * 4, (0, 1, 2, 3, 2, 1, None, None), .5, .8, 12)
    m.tune("flute", 4, only(tale, 0, 16), .9, 0, .2)
    m.tune("clarinet", 8, only(tale, 16, 32), .8, 0, -.15)
    m.low("harp", 4, c * 3, .8, up=12)
    m.hold("strings", 8, c + c, .7, 12, pick=(1, 2, 3))
    m.stars("glock", 4, c * 3, .8, 1, 24)
    m.hold("high", 14, [c[0]], .9, 24, pick=(3, 4), long=4)


@at("candlelit_waxwood", "day", new.candlelit_waxwood, _WAX, 40, 4, 90, (1.7, .45, 3.4), (.42, .88))
def _(m, g):
    c, tale = brighten(_FIRE, "D", g["tale"])
    _wax(m, .55)
    m.roll("lute", 0, c, (0, 1, 2, 3, 2, 3, 1, 2), .5, .8, 12)
    for first in (4, 12, 20, 28):                                                      # honey, and the light through it
        m.roll("lute" if first != 20 else "harp", first, c + c, (0, 2, 1, 3, 2, 3, 1, 2), .5, .85, 12)
        if first != 20:
            m.low("pizz", first, c + c, .85, ((0, 0), (2, 5)), 12)
            m.pulse("drum", first, 8, ((0, .16), (2.5, .08)), pitch=82, decay=.25, skin=.2)
    m.tune("clarinet", 4, tale, .95, 0, .15)
    m.tune("lute", 12, tale, .95, 0, -.15)
    m.tune("flute", 12, [(x[0] + .5, x[1], x[2]) for x in tale if x[1] >= 1.5], .7, 12, .35, "far")
    m.hold("strings", 12, c + c, .7, 12, pick=(1, 2, 3))
    m.tune("violin", 20, only(WALTZ, 0, 24), .7, 0, .1)
    m.hold("soft", 20, c + c, .9, 12, pick=(1, 2, 3))
    m.tune("flute", 28, tale, .95, 12, .2)
    m.tune("clarinet", 28, tale, .6, 0, -.2)
    m.hold("strings", 28, c + c, .95, 12, pick=(0, 1, 2, 3))
    m.roll("lute", 36, c, (0, 1, 2, 3, 2, None, None, None), .5, .6, 12)
    m.stars("glock", 4, c * 8, .6, .9, 24)


@at("candlelit_waxwood", "evening", new.candlelit_waxwood, _WAX, 18, 4, 72, (1.9, .6, 4.0))
def _(m, g):
    tale = g["tale"]
    _wax(m, .8)
    m.roll("harp", 0, _FIRE * 4, (3, 2, 1, 2, 0, 2, 1, None), .5, .7, 12)
    m.hold("horn", 2, [_FIRE[2], _FIRE[0], _FIRE[2], _FIRE[0]], .7, pick=(0, 1), long=2)
    m.tune("cello", 4, tale, .85, 0, -.1)
    m.tune("lute", 8, only(tale, 16, 32), .75, 0, .2)
    m.hold("soft", 8, _FIRE + _FIRE, .9, 12, pick=(1, 2, 3))
    m.tune("harp", 12, only(tale, 24, 32), .6, 12, .3, "far", stretch=1.4)


# =========================================================================== the organ glade: at home by night, and an organ at every hour
_ORGAN = "The Organ in the Pines"
_PIPES = ((5.5, .6, 7.0), (.95, .16))


@at("music_box_glade", "morning", new.music_box_glade, _ORGAN, 21, 3, 58, *_PIPES, air=(.024, 260, 1500))
def _(m, g):
    u = chords(UNDER)
    for k, (b, long, p) in enumerate(((0, 9, "D4"), (3, 9, "A4"), (6, 8, "D5"), (9, 6, "F#5"))):         # one pipe wakes the next
        m.note("pipe", p, b, long, .8, -.3 + .2 * k, attack=.8, release=1.6)
    m.hold("pedal", 4, [u[0], u[4], u[6], u[0]], .7, 0, pick=(0,), long=3)
    m.tune("pipe", 5, only(WALTZ, 0, 24), .95, 12, .1)
    m.hold("pipes", 5, u[:8], .75, 0, pick=(1, 3))
    m.tune("pipe", 13, only(WALTZ, 36, 48), .8, 12, .2)
    m.hold("pipes", 13, u[12:], .8, 0)
    m.hold("pipe", 17, [u[7]], .7, 12, long=3)


@at("music_box_glade", "day", new.music_box_glade, _ORGAN, 42, 3, 72, (4.2, .45, 6.0), (.85, .3), air=(.018, 320, 1900))
def _(m, g):
    u = chords(UNDER)
    m.hold("pipe", 0, [u[0], u[7]], .8, 12, long=2)
    m.tune("pipe", 4, WALTZ, 1, 12, .1)                                                # the waltz in its own key, on one small pipe
    m.hold("pipes", 4, u, .7, pick=(1, 2, 3))
    m.hold("pedal", 4, u, .55, pick=(0,))
    m.tune("principal", 21, WALTZ, .85, 0, 0)                                          # and as they play it when the doors are open
    m.hold("pipes", 21, u, .85, pick=(1, 2, 3))
    m.hold("pedal", 21, u, .75, pick=(0,))
    m.tune("pipe", 21, [(1, 2, "F#5"), (4, 2, "G5"), (7, 2, "F#5"), (10, 2, "E5"), (13, 2, "D5"), (16, 2, "D5"), (19, 2, "E5"), (22, 2, "F#5"),
                        (25, 2, "G5"), (28, 2, "G5"), (31, 2, "B5"), (34, 2, "B5"), (37, 2, "A5"), (40, 2, "G5"), (43, 2, "G5"), (46, 2, "A5")], .55, 12, .35)
    m.hold("pipe", 38, [u[0]], .7, 12, long=3)


@at("music_box_glade", "evening", new.music_box_glade, _ORGAN, 19, 3, 52, *_PIPES, air=(.028, 220, 1100))
def _(m, g):
    low, u = minor(WALTZ), chords(["D2 A3 D4 F4", "G2 G3 Bb3 D4", "A2 A3 D4 F4", "A2 G3 C#4 E4"])
    m.hold("pedal", 0, [u[0], u[1], u[0], u[1], u[2]], .85, pick=(0,), long=3)
    m.hold("pipes", 1, [u[0], u[0]], .7, long=1)
    m.tune("pipe", 3, only(low, 24, 36), .95, 0, .1)
    m.hold("pipes", 3, [u[0], u[1]], .65, pick=(1, 2), long=2)
    m.tune("pipe", 8, only(low, 36, 48), .95, 12, .15)
    m.hold("pipes", 8, [u[3], u[0]], .7, long=2)
    m.hold("pipes", 13, [chord("D2 A3 D4 F#4")], .75, long=4, attack=1.2, release=2.0)                       # the last light: one chord in major


# =========================================================================== the quilts: at home by day
_QUILT = "Stitches in the Snow"


def _quilt(g, names):
    return [chord(g["shape"][n]) for n in names]


@at("patchwork_downs", "morning", new.patchwork_downs, _QUILT, 24, 6, 142, (1.6, .4, 3.2), (.4, .85))
def _(m, g):
    A, B = _quilt(g, g["prog"]), _quilt(g, ["C", "D", "G"])
    m.roll("guitar", 0, [A[0], A[1], A[0], A[1]], (0, None, 1, None, 2, None), 1, .8)
    m.hold("high", 0, [A[0]], .9, 24, pick=(1, 3), long=4)
    m.tune("flute", 4, g["tune"], .85, 0, .2)
    m.roll("guitar", 4, A, (0, 1, 2, 1, 3, 2), 1, .85)
    m.low("guitar", 4, A, .7)
    m.tune("oboe", 12, g["answer"], .8, 0, -.25)
    m.tune("flute", 12, only(g["tune"], 24, 48), .6, 0, .3, "far")
    m.roll("harp", 12, A + B[:3], (0, 1, 2, 3, 2, 1), 1, .7)
    m.low("guitar", 12, A + B[:3], .7)
    m.hold("strings", 12, A + B[:3], .55)
    m.stars("glock", 12, A, .7, .8)


@at("patchwork_downs", "evening", new.patchwork_downs, _QUILT, 21, 6, 126, (1.7, .5, 3.4), (.42, .85))
def _(m, g):
    A = _quilt(g, g["prog"])
    m.roll("guitar", 0, A[6:] + A + A + A[6:], (3, 2, 1, 2, 0, 1), 1, .8)
    m.low("guitar", 2, A + A, .75)
    m.tune("accordion", 2, g["answer"], .85, 0, -.2)
    m.tune("cello", 10, g["tune"], .8, -12, .1)
    m.tune("clarinet", 10, g["answer"], .5, 0, -.25)
    m.hold("soft", 10, A, .75)
    m.hold("soft", 18, [A[0]], .8, long=2)


@at("patchwork_downs", "night", new.patchwork_downs, _QUILT, 36, 6, 112, (2.4, .5, 5.0), air=(.010, 320, 1700))
def _(m, g):
    A, B = _quilt(g, g["prog"]), _quilt(g, g["second"])
    m.hold("soft", 0, [A[0], A[1]], .9, long=2)
    m.roll("felt", 2, A[6:] + A, (0, None, 2, None, 1, None), 1, .8, ring=3)           # rocked to sleep
    m.low("felt", 4, A, .55, ring=5)
    m.tune("box", 4, g["tune"], .75, 12, .15)
    m.hold("hum", 12, B, .8, -0, pick=(1, 2, 3))
    m.roll("harp", 12, B, (0, 1, 2, 3, 2, 1), 1, .55)
    m.low("harp", 12, B, .7)
    m.tune("clarinet", 12, g["side"], .55, -12, -.1)
    m.roll("felt", 20, A, (0, None, 2, None, 1, None), 1, .8, ring=3)
    m.low("felt", 20, A, .55, ring=5)
    m.hold("soft", 20, A, .9)
    m.tune("felt", 20, g["tune"], .8, 12, .1)
    m.tune("cello", 20, g["answer"], .45, -12, -.2)
    m.tune("box", 29, only(g["tune"], 24, 48), .5, 12, .2, "far", stretch=1.35)
    m.hold("soft", 28, [A[1], A[6], A[0]], .8, long=2)
    m.stars("glock", 4, A + B + A, .6, .7)


# =========================================================================== the archives: at home by night
_PAGES = "Elegy of the Buried Pages"


@at("sunken_frost_archives", "morning", new.sunken_frost_archives, _PAGES, 17, 4, 66, (2.8, .35, 5.2))
def _(m, g):
    c, end, side = brighten(chords(g["prog"]), "B", g["end"], g["counter"])
    m.hold("high", 0, [c[0]], .9, 12, pick=(1, 3), long=4)
    m.roll("harp", 1, [c[0], c[4]] + c + c[4:], (0, 1, 2, 3, 4, 3, None, None), .5, .8)
    m.low("felt", 3, c + c[4:], .75, ring=3.6)
    m.tune("felt", 3, only(end, 0, 16), .85, 12, .1)
    m.tune("cello", 7, only(end, 16, 32), .8, 0, -.1)
    m.tune("flute", 11, only(side, 16, 32), .7, 0, .25)
    m.hold("strings", 7, c[4:] + c[4:], .7)
    for b in (6, 31, 52):
        _page(m, b, .13, .4)


@at("sunken_frost_archives", "day", new.sunken_frost_archives, _PAGES, 36, 4, 78, (2.3, .35, 4.2), (.48, .8))
def _(m, g):
    c, read, end, side = brighten(chords(g["prog"]), "B", g["read"], g["end"], g["counter"])
    m.roll("harp", 0, c[:2], (0, 1, 2, 3, 4, 3, 2, 1), .5, .85)
    for first in (2, 10, 26):                                                          # somebody has opened the shutters
        m.roll("harp", first, c, (0, 1, 2, 1, 3, 2, 1, 2), .5, .85)
        m.low("pizz", first, c, .8, ((0, 0), (2, 5)))
    m.tune("clarinet", 2, read, .9, 0, .1)
    m.tune("cello", 10, end, .85, 0, -.1)
    m.tune("flute", 10, side, .75, 0, .3)
    m.hold("strings", 10, c, .75)
    m.roll("harpsichord", 18, c, (0, 1, 2, 1, 3, 2, 1, 2), .5, .8)
    m.low("felt", 18, c, .75, ring=3.6)
    m.tune("felt", 18, read, .8, 12, .15)
    m.tune("violin", 26, end, .85, 12, .1)
    m.tune("cello", 26, [(x[0], x[1], x[2]) for x in side], .5, -12, -.25)
    m.hold("strings", 26, c, .95)
    m.hold("strings", 34, [c[0]], .7, long=2)
    m.stars("celesta", 10, c + c + c, .8, .6)
    for b in (3, 24, 47, 70, 98, 121, 139):
        _page(m, b, .12, -.4 if b % 2 else .5)


@at("sunken_frost_archives", "evening", new.sunken_frost_archives, _PAGES, 16, 4, 60, (2.8, .5, 5.2))
def _(m, g):
    c = chords(g["prog"])
    m.roll("harpsichord", 0, c[4:] + c + c[4:], (0, None, 1, None, 2, None, 1, None), .5, .8)
    m.low("felt", 0, c[4:] + c + c[4:], .7, ring=3.6)
    m.tune("cello", 4, only(g["end"], 16, 32), .85, 0, -.1)
    m.tune("flute", 8, only(g["counter"], 16, 32), .55, -12, .25, "far")
    m.tune("felt", 8, only(g["end"], 16, 32), .7, 12, .1)
    m.hold("soft", 6, c[2:] + c[4:], .85)
    for b in (2, 21, 37, 50, 60):
        _page(m, b, .15, .3 if b % 2 else -.5)


# =========================================================================== the bog: at home by night
_THAW = "Tincture & Thaw"


def _simmer(m, count, a, b):
    for k in range(count):
        t = m.rng.uniform(a, b)
        (_clink if k % 4 == 0 else _bubble)(m, t, m.rng.uniform(.05, .14), m.rng.uniform(-.8, .8))


@at("apothecary_greenhouse_bog", "morning", new.apothecary_greenhouse_bog, _THAW, 22, 4, 84, (1.6, .4, 3.0), (.4, .88))
def _(m, g):
    c, mutter, doubt = brighten(chords(g["prog"]), "C", g["mutter"], g["doubt"])
    m.roll("marimba", 0, [c[0], c[1], c[0], c[3]] + c + c, (0, None, 1, 2, None, 1, None, 0, 2, None, 1, None), 1 / 3, .8)
    m.tune("clarinet", 4, mutter, .85, 12, .1, hold=.9)
    m.low("pizz", 4, c + c, .8, ((0, 0),))
    m.tune("oboe", 12, doubt, .75, 0, .25, hold=.92)
    m.tune("bassoon", 12, mutter, .75, 0, -.15, hold=.86)
    m.hold("strings", 12, c, .55)
    m.roll("celesta", 20, [c[0]], (0, 1, 2, 3, 4, 5), .5, .6, 12, bus="far")
    _simmer(m, 24, 0, 82)


@at("apothecary_greenhouse_bog", "day", new.apothecary_greenhouse_bog, _THAW, 46, 4, 104, (1.2, .45, 2.6), (.33, .9))
def _(m, g):
    c, mutter, doubt = brighten(chords(g["prog"]), "C", g["mutter"], g["doubt"])
    m.roll("marimba", 0, c[:2], (0, 1, 2, 0, 1, 2, 3, 1, 2, 0, 1, 2), 1 / 3, .8)
    for turn, first in enumerate((2, 10, 18, 26, 34)):                                  # everything is in flower and some of it bites
        m.low("pizz", first, c, .9, ((0, 0), (2, 5)))
        m.hits("pizz", first, c, (1, 3), .85, long=.5)
        if turn != 2:
            m.roll("marimba", first, c, (0, 1, 2, 0, 3, 2, 0, 1, 2, 0, 1, 2), 1 / 3, .8 + .05 * turn, pan=-.3)
        if turn in (1, 4):
            m.hold("accordion", first, c, .75)
        if turn > 1:
            m.pulse("shaker", first, 8, ((0, .06), (1, .11), (2, .06), (3, .12)), pan=.4)
    m.tune("clarinet", 2, mutter, .95, 12, .1, hold=.88)
    m.tune("bassoon", 10, mutter, .95, 0, -.15, hold=.86)
    m.tune("clarinet", 10, doubt, .85, 0, .25, hold=.9)
    m.tune("flute", 18, doubt, .85, 12, .2, hold=.92)
    m.roll("harp", 18, c, (0, 1, 2, 3, 2, 1, 0, 1), .5, .8)
    m.hold("strings", 18, c, .6)
    m.tune("celesta", 26, mutter, .75, 24, .3)
    m.tune("bassoon", 26, doubt, .6, -12, -.2)
    m.tune("clarinet", 34, mutter, .9, 12, .15, hold=.88)
    m.tune("bassoon", 34, mutter, .85, 0, -.15, hold=.86)
    m.tune("flute", 34, doubt, .7, 12, .35, hold=.9)
    m.roll("marimba", 42, [c[0], c[1], c[0]], (0, 1, 2, 0, 1, 2, 3, 1, 2, None, 0, None), 1 / 3, .65)
    _simmer(m, 34, 0, 180)


@at("apothecary_greenhouse_bog", "evening", new.apothecary_greenhouse_bog, _THAW, 20, 4, 78, (1.8, .55, 3.4))
def _(m, g):
    c = chords(g["prog"])
    m.low("pizz", 0, [c[0], c[1]] + c + c, .8, ((0, 0), (2, 5)))
    m.tune("bassoon", 2, g["mutter"], .85, 0, -.15, hold=.88)
    m.roll("marimba", 2, c + c, (0, None, None, 2, None, 1, None, None, 0, None, 1, None), 1 / 3, .75, pan=-.3)
    m.tune("clarinet", 10, g["doubt"], .7, 0, .2)
    m.hold("accordion", 6, c[4:] + c, .7)
    m.hold("soft", 10, c, .6)
    _simmer(m, 26, 0, 76)


# =========================================================================== the fjord: at home by night
_SOUND = "Adrift in the Pale Sound"
_TIDE = chords(["D2 D3 A3 F4", "C2 C3 G3 E4", "Bb1 Bb2 F3 D4", "G2 D3 Bb3 G4", "D2 D3 A3 F4", "Bb1 Bb2 F3 D4", "G2 D3 Bb3 G4", "A2 E3 C#4 A4"])
_FIDDLE = chords(["D2 D3 A3 F4", "F2 F3 C4 A4", "Bb1 Bb2 F3 D4", "C2 C3 G3 E4", "D2 D3 A3 F4", "Bb1 Bb2 F3 D4", "G2 D3 Bb3 G4", "A2 E3 C#4 A4"])


@at("frozen_lantern_fjord", "morning", new.frozen_lantern_fjord, _SOUND, 17, 4, 66, (3.0, .3, 6.0), air=(.040, 260, 1300))
def _(m, g):
    c, slow = brighten(_TIDE, "D", g["lament"])
    m.hold("horn", 0, [c[0], c[6]], .8, 0, pick=(1, 2), long=2)
    m.hold("high", 1, [c[0]], .9, 24, pick=(1, 3), long=3)
    m.roll("harp", 4, c + c[4:], (0, 1, 2, 3, 2, 1, None, None), .5, .85, 0, whole=False, ring=4)
    m.tune("cello", 4, only(slow, 0, 16), .9, 0, -.1)
    m.tune("violin", 8, only(slow, 16, 32), .85, 12, .15)
    m.hold("strings", 6, c[2:] + c[4:], .85)
    m.low("harp", 4, c + c[4:], .8)
    m.tune("flute", 12, [(0, 3, "A4"), (3, 1, "B4"), (4, 4, "D5"), (8, 2, "B4"), (10, 2, "D5"), (12, 6, "E5")], .65, 0, .3, "far")
    m.note("bell", "D4", 2, 6, .6, .6)
    m.note("bell", "D4", 34, 6, .5, .6)


@at("frozen_lantern_fjord", "day", new.frozen_lantern_fjord, _SOUND, 40, 4, 86, (1.9, .35, 4.2), (.42, .85), air=(.030, 300, 1500))
def _(m, g):
    c, slow = brighten(_TIDE, "D", g["lament"])
    f, reel = brighten(_FIDDLE, "D", g["fiddle"])
    m.hold("horn", 0, [c[0], c[1]], .9, 0, pick=(1, 2), long=2)
    m.roll("guitar", 2, [f[0], f[3]], (0, 2, 1, 2, 0, 2, 1, 2), .5, .8)
    for first, cs in ((4, f), (12, f), (20, c), (28, f)):                              # the boats go out
        m.roll("guitar", first, cs, (0, 2, 1, 2, 0, 2, 1, 2), .5, .9)
        m.low("guitar", first, cs, .85, ((0, 12), (2, 5)))
        m.pulse("drum", first, 8, ((0, .30), (1.5, .12), (2, .20), (3.5, .10)), pitch=52, pan=-.1, decay=.2, skin=.3)
    m.tune("fiddle", 4, reel, .9, 0, .12)
    m.tune("fiddle", 12, reel, .9, 0, .12)
    m.tune("flute", 12, reel, .6, 12, .35)
    m.hold("accordion", 12, f, .9)
    m.tune("horn", 20, slow, .95, 0, 0)
    m.hold("strings", 20, c, .95)
    m.tune("violin", 20, [(0, 4, "D5"), (4, 4, "C5"), (8, 4, "D5"), (12, 4, "B4"), (16, 4, "A4"), (20, 4, "B4"), (24, 4, "D5"), (28, 4, "C#5")], .6, 0, .2)
    m.tune("fiddle", 28, reel, .9, 0, .12)
    m.tune("cello", 28, slow, .6, 0, -.25)
    m.hold("strings", 28, f, .85)
    m.hold("accordion", 28, f, .8)
    m.hold("horn", 36, [c[0], c[0]], .7, 0, pick=(1, 2), long=2)
    m.roll("guitar", 36, [f[0], f[3], f[0]], (0, 2, 1, 2, 0, 2, 1, None), .5, .65)
    for b in (1, 79, 145):
        m.note("bell", "D4", b, 6, .55, .6)


@at("frozen_lantern_fjord", "evening", new.frozen_lantern_fjord, _SOUND, 16, 4, 60, (3.4, .4, 6.5), air=(.045, 230, 1100))
def _(m, g):
    m.hold("horn", 0, [_TIDE[0], _TIDE[6]], .8, 0, pick=(1, 2), long=2)
    m.hold("soft", 2, _TIDE[6:] + _TIDE + _TIDE[4:], .95)
    m.tune("accordion", 4, only(g["fiddle"], 16, 32), .8, 0, .2)
    m.roll("harp", 4, _FIDDLE[4:] + _TIDE[4:] + _TIDE[4:], (3, 2, 1, 2, 0, None, None, None), .5, .7)
    m.tune("cello", 8, only(g["lament"], 16, 32), .85, 0, -.1)
    for b in (2, 30, 54):
        m.note("bell", "D4", b, 6, .6, .6)


# =========================================================================== the abbey glade: at home by night
_DIES = "Dies Irae in Frost"
_NAVE = chords(["D2 D3 A3 F4", "C2 C3 A3 E4", "Bb1 Bb2 F3 D4", "C2 C3 G3 E4", "G1 G2 D3 Bb3", "A1 A2 E3 D4", "A1 A2 E3 C#4", "D2 D3 A3 F4"])
_HYMN = [(0, 2, "F4"), (2, 2, "E4"), (4, 2, "F4"), (6, 2, "D4"), (8, 2, "E4"), (10, 2, "C4"), (12, 2, "D4"), (14, 4, "D4"), (18, 2, "F4"), (20, 2, "G4"), (22, 2, "F4"), (24, 2, "E4"), (26, 2, "D4"), (28, 4, "D4")]


@at("stained_glass_cathedral_glade", "morning", new.stained_glass_cathedral_glade, _DIES, 14, 4, 52, (5.0, .25, 8.0), (.75, .5), air=(.014, 220, 900))
def _(m, g):
    c = chords(["D2 D3 A3 F#4", "G2 D3 B3 G4", "D2 D3 A3 F#4", "A2 E3 C#4 A4", "B2 D3 B3 F#4", "G2 D3 B3 G4", "A2 E3 C#4 A4", "D2 D3 A3 F#4"])
    m.note("bell", "D4", 0, 10, 1.2, 0, decay=8)
    m.hold("glass", 1, [c[0], c[1]], .9, 12)
    m.hold("pipes", 3, c, .8)
    m.tune("ooh", 3, [(0, 3, "A4"), (3, 1, "B4"), (4, 4, "D5"), (8, 3, "F#5"), (11, 1, "E5"), (12, 4, "E5"), (16, 3, "D5"), (19, 1, "F#5"), (20, 4, "G5"), (24, 3, "E5"), (27, 1, "C#5"), (28, 5, "D5")], .95, 0, .1, attack=.6)
    m.roll("harp", 5, c[2:], (0, 1, 2, 3, 4, 5, None, None), .5, .7, bus="far", ring=5)
    m.hold("pedal", 5, c[2:], .6, pick=(0,))
    m.stars("glock", 2, c + c[:2], 1.2, 1)                                             # colours on the floor
    m.hold("high", 10, [c[0]], .8, 12, pick=(1, 3), long=3)


@at("stained_glass_cathedral_glade", "day", new.stained_glass_cathedral_glade, _DIES, 28, 4, 60, (4.4, .25, 7.0), (.65, .6), air=(.012, 240, 1000))
def _(m, g):
    # the oldest tune about the last day, in major: at noon nobody is afraid of it
    c = chords(["D2 D3 A3 F#4", "B1 B2 F#3 D4", "A1 A2 E3 C#4", "G1 G2 D3 B3", "D2 D3 A3 F#4", "E2 E3 B3 G4", "A1 A2 E3 C#4", "D2 D3 A3 F#4"])
    hymn = [(x[0], x[1], midi(x[2]) + (midi(x[2]) % 12 in (5, 0))) for x in _HYMN]
    m.note("bell", "D4", 0, 10, 1.1, 0, decay=7)
    m.roll("harp", 1, [c[0]], TWO_UP, .5, .8, bus="far", ring=5)
    m.hold("pipes", 2, c, .85)
    m.hold("pedal", 2, c, .55, pick=(0,), up=12)
    m.tune("choir", 2, hymn, .85, 0, 0, attack=.3)
    m.stars("glock", 2, c * 3, 1.2, .9)
    m.roll("harp", 10, c, (0, 1, 2, 3, 4, 3, 2, 1), .5, .9, ring=4)                    # the windows
    m.hold("strings", 10, c, .85, 12)
    m.tune("violin", 10, [(0, 3, "A4"), (3, 1, "D5"), (4, 3, "F#5"), (7, 1, "D5"), (8, 3, "E5"), (11, 1, "C#5"), (12, 4, "B4"), (16, 2, "A4"), (18, 2, "F#5"), (20, 3, "G5"), (23, 1, "B5"), (24, 3, "A5"), (27, 1, "C#5"), (28, 4, "D5")], .75, 0, .15)
    m.low("harp", 10, c, .7, up=12)
    m.tune("choir", 18, hymn, .95, 0, 0, attack=.25)
    m.tune("ooh", 18, [(0, 4, "A4"), (4, 4, "B4"), (8, 4, "A4"), (12, 4, "G4"), (16, 4, "A4"), (20, 4, "B4"), (24, 4, "A4"), (28, 4, "A4")], .7, 0, .3)
    m.hold("principal", 18, c, .95)
    m.hold("pedal", 18, c, .8, pick=(0,), up=12)
    m.hold("strings", 18, c, .8, 12)
    m.note("bell", "D4", 104, 10, .9, 0, decay=7)


@at("stained_glass_cathedral_glade", "evening", new.stained_glass_cathedral_glade, _DIES, 14, 4, 50, (5.5, .3, 9.0), (.8, .45), air=(.020, 180, 800))
def _(m, g):
    m.note("bell", "D3", 0, 10, 1.6, 0, decay=9)
    m.hold("pedal", 1, [_NAVE[0], _NAVE[2], _NAVE[4], _NAVE[6], _NAVE[0]], .8, 12, pick=(0,), long=2)
    m.hold("pipes", 2, _NAVE, .7)
    m.tune("hum", 2, [(x[0], x[1], midi(x[2]) - 12) for x in _HYMN], .95, 0, -.1)
    m.tune("pipe", 6, only(minor(WALTZ), 0, 12), .6, 12, .2, "far", stretch=1.25)
    m.hold("ooh", 6, _NAVE[4:], .7, 12, pick=(2, 3))
    m.note("bell", "D3", 44, 10, 1.3, 0, decay=9)


# =========================================================================== the peaks: at home by night
_COLD = "The Infinite Cold"
_DAYLIGHT = chords(["D2 A2 F#3 E4", "G2 D3 B3 F#4", "A2 E3 B3 C#4", "B2 F#3 D4 A4", "G2 D3 A3 B3", "E2 B2 G3 F#4", "A2 E3 A3 D4", "D2 A2 E3 F#4"])


@at("astral_observatory_peaks", "morning", new.astral_observatory_peaks, _COLD, 14, 4, 52, (5.0, .3, 9.0), (.7, .45), air=(.012, 360, 2400))
def _(m, g):
    c = _DAYLIGHT
    m.hold("pad", 0, [c[4], c[0], c[2], c[0]], .9, 0, long=3)
    m.hold("high", 2, [c[0], c[6]], 1, 24, pick=(1, 2), long=5)
    m.tune("horn", 3, [(0, 6, "A3"), (6, 2, "D4"), (8, 7, "E4"), (16, 5, "D4"), (21, 2, "F#4"), (23, 9, "A4")], .8, 0, .1)
    m.roll("harp", 6, [c[2], c[2], c[2], c[0], c[0], c[7]], (0, 1, 2, 3, 4, 5, 6, None), .5, .7, 0, bus="far", ring=5)
    m.stars("celesta", 0, c + c[:5], 1.4, .7)
    m.tune("flute", 11, [(0, 2, "A5"), (2, 1, "F#5"), (3, 2, "G5"), (5, 1, "E5"), (6, 5, "F#5")], .5, 0, .3, "far")


@at("astral_observatory_peaks", "day", new.astral_observatory_peaks, _COLD, 26, 4, 56, (4.2, .3, 8.0), (.62, .55), air=(.016, 380, 2600))
def _(m, g):
    c = _DAYLIGHT                                                                       # by day the instruments are covered and one can see for a hundred miles
    m.hold("pad", 0, [c[0], c[1]] + c + c, .8, 0)
    m.roll("harp", 1, [c[1]] + c + c + c, (0, 1, 2, 3, 5, 3, 2, 1), .5, .8, 0, ring=4)
    m.low("harp", 2, c + c + c, .7)
    m.tune("flute", 2, [(0, 3, "A4"), (3, 1, "D5"), (4, 4, "F#5"), (8, 3, "E5"), (11, 1, "C#5"), (12, 4, "D5"), (16, 3, "B4"), (19, 1, "D5"), (20, 4, "G5"), (24, 3, "F#5"), (27, 1, "E5"), (28, 4, "A4")], .85, 0, .2)
    m.tune("horn", 10, [(0, 4, "D4"), (4, 4, "B3"), (8, 6, "E4"), (14, 2, "D4"), (16, 4, "D4"), (20, 4, "B3"), (24, 4, "A3"), (28, 4, "A3")], .8, 0, -.1)
    m.hold("strings", 10, c + c, .85)
    m.tune("celesta", 10, only(WALTZ, 0, 24), .55, 12, .3, "far", stretch=1.33)
    m.tune("violin", 18, [(0, 3, "A4"), (3, 1, "D5"), (4, 4, "F#5"), (8, 3, "E5"), (11, 1, "A5"), (12, 4, "B5"), (16, 3, "B5"), (19, 1, "A5"), (20, 4, "G5"), (24, 3, "F#5"), (27, 1, "E5"), (28, 4, "D5")], .8, 0, .1)
    m.hold("horn", 18, c, .6, 12, pick=(0, 1))
    m.stars("glock", 0, c * 3, .8, .9)


@at("astral_observatory_peaks", "evening", new.astral_observatory_peaks, _COLD, 13, 4, 48, (6.0, .35, 11.0), (.75, .4), air=(.012, 320, 2200))
def _(m, g):
    c = chords(["G1 D2 A2 E3 F#4", "D2 A2 E3 B3", "E2 B2 F#3 D4", "A1 E2 B2 E3 A3"])
    m.hold("pad", 0, c, .95, 0, pick=(0, 1, 2, 3, 4), long=3)
    m.low("sub", 0, [c[0]], 1, up=0, ring=10)
    m.tune("horn", 2, [(0, 7, "D4"), (8, 7, "A3"), (24, 8, "B3")], .75, 0, .1)
    m.tune("glass", 4, only(WALTZ, 0, 12), .9, 12, .3, stretch=1.3)
    m.stars("celesta", 1, [c[0]] * 2 + [c[1]] * 3 + [c[2]] * 3 + [c[3]] * 3, 1.3, .7, 36)
    m.hold("ooh", 6, [c[2], c[3]], .7, 12, pick=(2, 3), long=3)


# =========================================================================== the candy canyon: at home by day
_SUGAR = "Sugar on the Wind"


@at("candy_cane_canyon", "morning", old.candy_cane_canyon, _SUGAR, 22, 4, 88, (2.0, .3, 4.2), (.45, .85))
def _(m, g):
    A, B = chords(g["A"]), chords(g["B"])
    m.roll("celesta", 0, A[:4], (0, None, 1, None, 2, None, None, 3, None, None, None, None), 1 / 3, .8, 12)
    m.hold("high", 0, [A[0]], .9, 12, pick=(1, 3), long=4)
    m.roll("marimba", 2, A[2:4] + A + A, (0, 1, 2, None, 1, 2, 3, None, 2, 1, 0, None), 1 / 3, .8, pan=-.3)
    m.tune("flute", 4, g["tune"], .85, 0, .15)
    m.low("pizz", 8, A[4:] + A, .8, ((0, 0), (2, 5)))
    m.tune("clarinet", 12, only(g["tune"], 0, 24), .85, 0, -.1, hold=.95)
    m.tune("celesta", 12, only(g["tune"], 0, 24), .5, 12, .3)
    m.hold("strings", 12, A, .6)
    m.roll("celesta", 20, [A[0]], (0, 1, 2, 3, 4, 5, None, None, None, None, None, None), 1 / 3, .6, 12, bus="far")
    m.pulse("sleigh", 8, 12, ((1, .10), (3, .15)), pan=.5, bus="far")


@at("candy_cane_canyon", "evening", old.candy_cane_canyon, _SUGAR, 20, 4, 78, (2.2, .4, 4.6), (.5, .8))
def _(m, g):
    A, B = chords(g["A"]), chords(g["B"])
    m.hold("soft", 0, B[6:], .8)
    m.tune("vibes", 2, g["dream"], .95, 0, .1)
    m.hold("soft", 2, B, .9)
    m.roll("harp", 2, B + B, (3, 2, 1, 2, 0, 1), 2 / 3, .8)
    m.low("harp", 2, B + B, .8)
    m.tune("clarinet", 10, only(g["dream"], 0, 32), .7, -12, -.1)
    m.tune("celesta", 10, [(x[0] + .33, *x[1:]) for x in g["dream"]], .45, 12, .3, "far")
    m.hold("soft", 18, [A[0]], .8, long=2)


@at("candy_cane_canyon", "night", old.candy_cane_canyon, _SUGAR, 34, 4, 68, (3.0, .4, 6.0), air=(.008, 420, 2400))
def _(m, g):
    A, B = chords(g["A"]), chords(g["B"])                                              # some of the lollipops glow, and this is what they hum
    m.hold("glass", 0, [A[0], A[2]], .8, 0, long=2)
    m.tune("box", 4, g["tune"], .8, 12, .1)
    m.roll("harp", 4, A, (0, None, 2, None, 1, None), 2 / 3, .7)
    m.low("harp", 4, A, .7)
    m.hold("soft", 4, A, .6)
    m.hold("ooh", 12, B, .75)
    m.tune("celesta", 12, g["dream"], .6, 0, .2, "far")
    m.roll("harp", 12, B, (0, 1, 2, 3, 2, 1), 2 / 3, .6)
    m.tune("felt", 20, g["tune"], .8, 0, .1)
    m.low("felt", 20, A, .6, ring=3.6)
    m.hits("felt", 20, A, (1, 3), .6, long=1.2, pan=-.1)
    m.hold("soft", 20, A, .85)
    m.tune("box", 28, only(g["tune"], 16, 32), .6, 12, .2, "far", stretch=1.4)
    m.hold("glass", 28, [A[4], A[6], A[0]], .8, 0, long=2)
    m.stars("glock", 2, A * 4, .8, .8, 24)


# =========================================================================== the ornament peaks: at home by night
_SPLINTERS = "Splinters of Light"
_SUN = chords(["G2 D3 B3 D4 G4", "D2 A3 D4 F#4 A4", "E2 B3 D4 G4 B4", "D2 A3 D4 F#4 A4", "C2 G3 C4 E4 G4", "A2 E3 A3 C4 E4", "B2 G3 B3 D4 G4", "G2 D3 G3 B3 D4"])


@at("shattered_ornament_peaks", "morning", old.shattered_ornament_peaks, _SPLINTERS, 16, 5, 82, (3.4, .12, 6.5), air=(.012, 460, 2800))
def _(m, g):
    m.hold("high", 0, [_SUN[0], _SUN[4]], 1, 12, pick=(2, 4), long=4)
    m.roll("celesta", 1, [_SUN[0], _SUN[1], _SUN[6]] + _SUN + _SUN[:4], (0, 1, 2, 3, 4, None, None, None, None, None), .5, .8, 12)
    m.tune("violin", 4, only(g["walk"], 0, 20), .75, 0, .15)
    m.tune("flute", 8, only(g["walk"], 20, 40), .85, 0, -.1)
    m.low("harp", 4, _SUN + _SUN[:4], .85, ((0, 0), (3, 12)))
    m.hold("strings", 8, _SUN[4:] + _SUN[:4], .7)
    m.tune("glass", 12, only(g["walk"], 0, 15), .8, 12, .3)
    m.stars("glock", 0, _SUN + _SUN, 1, 1.1, 24)


@at("shattered_ornament_peaks", "day", old.shattered_ornament_peaks, _SPLINTERS, 40, 5, 110, (2.6, .15, 5.0), (.5, .8), air=(.010, 480, 2800))
def _(m, g):
    walk = g["walk"]
    m.roll("celesta", 0, _SUN[:4], (0, 1, 2, 3, 4, 5, 4, 3, 2, 1), .5, .8, 12)
    for first, x in ((4, .8), (12, .9), (28, 1)):                                      # the sun is on them and they are only glass
        m.roll("harp", first, _SUN, (0, 1, 2, 3, 2, 3, 1, 2, 3, 1), .5, .85 * x)
        m.low("pizz", first, _SUN, .9 * x, ((0, 0), (3, 5)))
        m.roll("glock", first, _SUN, (None, None, None, None, 3, None, 4, None, 2, None), .5, 1.1 * x, 12)
    m.tune("violin", 4, walk, .85, 0, .15)
    m.tune("flute", 12, walk, .95, 0, .2)
    m.tune("clarinet", 12, [(0, 5, "G4"), (5, 5, "F#4"), (10, 5, "G4"), (15, 5, "D4"), (20, 5, "E4"), (25, 5, "C4"), (30, 5, "D4"), (35, 5, "B3")], .7, 0, -.2)
    m.hold("strings", 12, _SUN, .7)
    m.hold("strings", 20, _SUN, .95)
    m.tune("horn", 20, walk, .8, -12, 0)
    m.roll("celesta", 20, _SUN, (0, 2, 1, 3, 2, 4, 3, 5, 4, 2), .5, .7, 12, pan=.3)
    m.tune("violin", 28, walk, .95, 12, .1)
    m.tune("flute", 28, walk, .6, 0, .3)
    m.hold("strings", 28, _SUN, .95)
    m.roll("celesta", 36, [_SUN[0], _SUN[4], _SUN[0]], (0, 1, 2, 3, 4, 5, None, None, None, None), .5, .7, 12)
    m.hold("high", 36, [_SUN[0]], .9, 12, pick=(2, 4), long=3)


@at("shattered_ornament_peaks", "evening", old.shattered_ornament_peaks, _SPLINTERS, 15, 5, 76, (3.6, .2, 7.0), air=(.014, 400, 2400))
def _(m, g):
    c = chords(g["prog"])
    m.roll("celesta", 0, c[4:] + c + c[4:7], (5, 3, 2, 1, 0, None, None, None, None, None), .5, .75, 0)
    m.tune("cello", 4, only(g["walk"], 20, 40), .85, -12, -.1)
    m.tune("violin", 8, only(g["walk"], 20, 40), .6, 0, .2, "far")
    m.hold("soft", 2, c[6:] + c + c[4:7], .85)
    m.low("harp", 4, c[4:] + c[4:] + c[4:7], .75)
    m.stars("glock", 2, c + c[:4], .7, .9, 12)


# =========================================================================== gingerbread: at home by day
_CINNAMON = "Cinnamon Hour"


@at("gingerbread_canyon", "morning", old.gingerbread_canyon, _CINNAMON, 28, 3, 86, (1.3, .5, 2.6), (.33, .92))
def _(m, g):
    c = chords(g["prog"])
    m.roll("felt", 0, c[:2], (0, 1, 2, 3, None, None), .5, .8)
    m.tune("felt", 2, only(g["tune"], 0, 24), .95, 0, .1, hold=1.05)
    m.low("felt", 2, c[:8], .6, up=0, ring=2.8)
    m.hits("felt", 2, c[:8], (1, 2), .75, pan=-.15)
    m.low("bass", 10, c, .85, up=12, ring=2.2)
    m.hits("felt", 10, c, (1, 2), .85, pan=-.15)
    m.tune("clarinet", 10, only(g["tune"], 24, 48), .9, 0, .15, hold=.97)
    m.tune("vibes", 18, only(g["idle"], 24, 48), .75, 0, .2)
    m.hold("soft", 10, c, .5, 12)
    m.pulse("shaker", 10, 16, ((0, .05), (1, .10), (2, .09)), tone=4200, decay=.09)


@at("gingerbread_canyon", "evening", old.gingerbread_canyon, _CINNAMON, 27, 3, 78, (1.4, .6, 3.0), (.36, .9))
def _(m, g):
    c = chords(g["prog"])
    m.low("bass", 0, c[14:] + c + c[8:], .8, up=12, ring=2.4)
    m.hits("felt", 0, c[14:] + c + c[8:], (1, 2), .75, pan=-.15)
    m.tune("clarinet", 2, only(g["tune"], 0, 48), .85, 0, .15, hold=.98)
    m.hold("soft", 10, c[8:] + c[8:], .75, 12, bus="far")
    m.tune("felt", 18, only(g["idle"], 24, 48), .55, 0, .2)
    m.pulse("shaker", 2, 22, ((0, .04), (1, .08), (2, .07)), tone=3800, decay=.1)


@at("gingerbread_canyon", "night", old.gingerbread_canyon, _CINNAMON, 38, 3, 62, (2.0, .6, 4.5), (.45, .85))
def _(m, g):
    c = chords(g["prog"])                                                              # the oven is still warm, and one person cannot sleep
    m.low("felt", 0, c[14:] + c, .6, ring=2.9)
    m.roll("felt", 0, c[14:] + c, (None, 0, 1, 2, 3, None), .5, .7)
    m.tune("felt", 2, g["tune"], .8, 12, .1, hold=1.1)
    m.hold("soft", 10, c[8:], .7, 12, bus="far")
    m.tune("cello", 18, g["tune"], .7, -12, -.1)
    m.low("harp", 18, c, .7)
    m.roll("harp", 18, c, (None, 0, 1, 2, 3, None), .5, .7, pan=.2)
    m.hold("soft", 18, c, .8, 12)
    m.tune("vibes", 18, only(g["idle"], 0, 48), .4, 0, .3, "far")
    m.tune("box", 34, only(g["tune"], 36, 41), .5, 24, .2, "far", stretch=1.6)
    m.hold("soft", 34, [c[0]], .6, 12, long=3)


# =========================================================================== the gorge: at home by night
_TEETH = "Teeth and Steam"


def _works(m, first, bars, x=1.0):
    m.pulse("tick", first, bars, tuple((k, .15 if k in (0, 3, 5) else .08) for k in range(7)), x, pan=.4, tone=2500)


@at("clockwork_frostwood_gorge", "morning", old.clockwork_frostwood_gorge, _TEETH, 26, 7, 176, (2.4, .3, 4.8), (.48, .8))
def _(m, g):
    c, walk = brighten(chords(g["prog"]), "C#", g["walk"], bar=7)
    _works(m, 0, 26, .7)
    m.roll("marimba", 2, c[:2] + c + c + c[:4], (0, None, 1, None, 2, None, 1), 1, .75, pan=-.3)      # it is wound up for the day
    m.hold("high", 0, [c[0]], .9, 24, pick=(1, 3), long=4)
    m.tune("clarinet", 4, walk, .85, 12, .1, hold=.92)
    m.low("pizz", 8, c[4:] + c + c[:4], .85, ((0, 24), (5, 24)))
    m.tune("bassoon", 12, walk, .75, 0, -.15, hold=.9)
    m.tune("flute", 12, walk, .6, 24, .3, hold=.9)
    m.hold("strings", 12, c, .6)
    m.roll("celesta", 22, c[:2], (0, 1, 2, 3, 2, 1, 0), 1, .6, 12, bus="far")


@at("clockwork_frostwood_gorge", "day", old.clockwork_frostwood_gorge, _TEETH, 56, 7, 216, (1.8, .35, 4.0), (.4, .86))
def _(m, g):
    c, walk, wide = brighten(chords(g["prog"]), "C#", g["walk"], g["wide"], bar=7)
    _works(m, 0, 56, .8)
    for i, first in enumerate((0, 8, 16, 24, 32, 40, 48)):                              # and every wheel of it shines
        n = 8
        m.roll("marimba", first, c[:n], (0, 2, 1, 3, 1, 2, 1), 1, (.7, .85, .9, .8, .9, 1, .6)[i], pan=-.3)
        if i > 0:
            m.low("pizz", first, c, .9, ((0, 24), (3, 24), (5, 24)))
        if 0 < i < 6 and i != 3:
            m.pulse("drum", first, 8, ((0, .32), (3, .16), (5, .14)), pitch=46, pan=-.1, decay=.2, skin=.35)
    m.tune("clarinet", 8, walk, .95, 12, .1, hold=.9)
    m.tune("bassoon", 16, walk, .9, 0, -.12, hold=.9)
    m.tune("flute", 16, walk, .8, 24, .3, hold=.88)
    m.tune("horn", 24, wide, .8, 0, 0, attack=.15)
    m.hold("strings", 24, c, .85)
    m.roll("celesta", 24, c, (0, 1, 2, 3, 2, 1, 2), 1, .7, 12, pan=.3)
    m.tune("horn", 32, wide, .95, 0, 0, attack=.12)
    m.tune("clarinet", 32, walk, .7, 12, .2, hold=.9)
    m.hold("strings", 32, c, .95)
    m.tune("violin", 40, wide, .9, 12, .15)
    m.tune("flute", 40, walk, .75, 24, .3, hold=.88)
    m.tune("bassoon", 40, walk, .85, 0, -.12, hold=.9)
    m.hold("strings", 40, c, .95)
    m.tune("box", 48, only(walk, 0, 28), .7, 24, .2)
    m.hold("strings", 48, c, .55)


@at("clockwork_frostwood_gorge", "evening", old.clockwork_frostwood_gorge, _TEETH, 24, 7, 160, (2.8, .4, 6.0), (.52, .78))
def _(m, g):
    c = chords(g["prog"])
    _works(m, 0, 24, .75)
    m.hold("soft", 0, [c[6], c[0], c[2], c[4], c[6], c[0], c[2], c[4], c[6], c[0], c[0], c[0]], .9, long=2)
    m.roll("marimba", 0, (c + c + c)[:24], (0, None, None, 1, None, 2, None), 1, .7, pan=-.3)
    m.tune("horn", 4, only(g["wide"], 28, 55.5), .75, 0, 0)
    m.tune("bassoon", 8, only(g["walk"], 28, 55.5), .8, 0, -.12, hold=.92)
    m.tune("box", 14, only(g["walk"], 28, 55.5), .55, 24, .2, "far", stretch=1.1)
    m.low("sub", 0, [c[0]], .8, ring=12, up=0)


# =========================================================================== the tinsel canopy: at home by night
_TINSEL = "Under the Tinsel"


@at("starlight_tinsel_canopy", "morning", old.starlight_tinsel_canopy, _TINSEL, 18, 4, 72, (2.8, .25, 5.5))
def _(m, g):
    c, song = chords(g["prog"]), g["song"]
    m.hold("high", 0, [c[0], c[4]], 1, 24, pick=(1, 2), long=3)
    m.roll("harp", 1, [c[0], c[3], c[3]] + c + c[:4], (0, 1, 2, 3, 4, 5, None, None), .5, .85, 0, ring=4)
    m.tune("flute", 4, only(song, 0, 16), .9, 0, .15)
    m.tune("violin", 8, only(song, 16, 32), .8, 0, -.1)
    m.tune("clarinet", 8, [(0, 4, "B3"), (4, 4, "C#4"), (8, 4, "A3"), (12, 4, "A3")], .7, 0, -.2)
    m.hold("strings", 6, c[2:] + c[:4], .7)
    m.tune("celesta", 12, only(song, 0, 16), .5, 12, .3, "far")
    m.stars("glock", 0, c + c[:8], 1.6, .8, 24)


@at("starlight_tinsel_canopy", "day", old.starlight_tinsel_canopy, _TINSEL, 40, 4, 86, (2.0, .3, 4.2), (.45, .82))
def _(m, g):
    c, song = chords(g["prog"]), g["song"]
    under = [(0, 4, "G#4"), (4, 3, "G#4"), (7, 1, "E4"), (8, 4, "E4"), (12, 4, "C#4"), (16, 4, "B3"), (20, 4, "C#4"), (24, 4, "A3"), (28, 4, "B3")]
    m.roll("harp", 0, c[:2] + c[:2], (0, 1, 2, 3, 4, 3, 2, 1), .5, .85)
    for first, x in ((4, .85), (12, .95), (20, .8), (28, 1)):                          # paper stars turning in the draught
        m.roll("harp", first, c, (0, 1, 2, 3, 2, 3, 1, 2), .5, .85 * x)
        m.low("pizz", first, c, .85 * x, ((0, 12), (2, 12)))
        m.stars("glock", first, c, 1.2, .8, 24)
    m.tune("flute", 4, song, .95, 0, .15)
    m.tune("clarinet", 12, song, .85, 0, .1)
    m.tune("cello", 12, under, .5, 0, -.2)
    m.hold("strings", 12, c, .65)
    m.tune("celesta", 20, song, .85, 12, .2)
    m.hold("strings", 20, c, .75)
    m.tune("oboe", 20, under, .7, 0, -.2)
    m.tune("violin", 28, song, .9, 0, .1)
    m.tune("flute", 28, song, .55, 12, .3)
    m.hold("strings", 28, c, .95)
    m.pulse("shaker", 12, 24, ((1, .06), (3, .09)), pan=.5, tone=8500)
    m.roll("harp", 36, c[:2], (0, 1, 2, 3, 4, 5, None, None), .5, .7)
    m.hold("strings", 36, [c[0]], .6, long=3)


@at("starlight_tinsel_canopy", "evening", old.starlight_tinsel_canopy, _TINSEL, 16, 4, 62, (3.0, .4, 6.0))
def _(m, g):
    c, song = chords(g["prog"]), g["song"]
    m.hold("soft", 0, c[4:] + c + c[4:], .95)
    m.low("harp", 0, c[4:] + c + c[4:], .8)
    m.roll("harp", 0, c[4:] + c + c[4:], (None, 3, 2, 1, 2, 0, None, None), .5, .65)
    m.tune("cello", 4, only(song, 16, 32), .85, -12, -.1)
    m.tune("clarinet", 8, only(song, 16, 32), .7, 0, .15)
    m.stars("glock", 4, c + c[4:], 1, .8, 24)


# =========================================================================== the midnight snowfield: at home by night
_NOBODY = "Snow for Nobody"
_PALE = chords(["D2 A2 F#3 E4", "A1 E2 C#3 B3", "B1 F#2 D3 C#4", "E2 B2 G#3 F#4", "F#2 C#3 A3 E4", "D2 A2 F#3 C#4", "G2 D3 B3 F#4", "A1 E2 B2 C#4 E4"])


@at("midnight_astral_snowfield", "morning", old.midnight_astral_snowfield, _NOBODY, 16, 4, 58, (4.0, .4, 8.0), (.68, .55), air=(.018, 320, 1900))
def _(m, g):
    m.hold("pad", 0, [_PALE[0], _PALE[2], _PALE[5], _PALE[7]], .9, 0, pick=(0, 1, 2, 3), long=4)
    m.tune("felt", 2, [(0, 1.5, "F#4"), (1.5, 5, "A4"), (8, 1.5, "D5"), (9.5, 5, "C#5"), (16, 1.5, "B4"), (17.5, 1.5, "D5"), (19, 5, "F#5"), (28, 1.5, "E5"), (29.5, 1.5, "C#5"), (31, 4, "A4")], .8, 0, .05)
    m.hold("high", 4, [_PALE[0], _PALE[5]], 1, 24, pick=(2, 3), long=5)
    m.tune("flute", 8, [(0, 5, "A4"), (6, 2, "C#5"), (8, 6, "E5"), (16, 3, "F#5"), (19, 1, "E5"), (20, 8, "C#5")], .6, 0, .3, "far")
    m.stars("celesta", 0, _PALE + _PALE, .9, .5, 24)


@at("midnight_astral_snowfield", "day", old.midnight_astral_snowfield, _NOBODY, 28, 4, 62, (3.4, .4, 7.0), (.6, .65), air=(.020, 340, 2000))
def _(m, g):
    # a pale sun, and one's own footprints
    two = [c for c in _PALE for _ in (0, 1)]
    m.hold("pad", 0, _PALE[:2] + _PALE + _PALE[:4], .75, 0, pick=(0, 1, 2, 3), long=2)
    m.tune("felt", 2, [(0, 1.5, "F#4"), (1.5, 2, "A4"), (4, 1.5, "D5"), (5.5, 2, "C#5"), (8, 1.5, "E5"), (9.5, 1, "C#5"), (10.5, 4, "A4"), (16, 1.5, "D5"), (17.5, 2, "F#5"), (20, 1.5, "E5"), (21.5, 2, "D5"), (24, 1.5, "B4"), (25.5, 5, "G#4")], .9, 0, .05)
    m.low("felt", 4, two + two[:8], .6, up=12, ring=3.8)
    m.roll("harp", 4, two + two[:8], (None, 0, 1, 2, 1, None, None, None), .5, .7, 12)
    m.tune("flute", 12, [(0, 3, "A4"), (3, 1, "C#5"), (4, 4, "E5"), (8, 3, "F#5"), (11, 1, "E5"), (12, 4, "C#5"), (16, 3, "D5"), (19, 1, "B4"), (20, 4, "D5"), (24, 3, "C#5"), (27, 1, "E5"), (28, 6, "A5")], .75, 0, .25)
    m.hold("strings", 12, two[8:] + two[:4], .7, 0)
    m.tune("horn", 20, [(0, 4, "F#3"), (4, 4, "A3"), (8, 4, "C#4"), (12, 8, "B3")], .7, 0, -.1)
    m.tune("celesta", 20, [(0, 1.5, "F#5"), (1.5, 2, "A5"), (4, 1.5, "D6"), (5.5, 2, "C#6"), (8, 1.5, "E6"), (9.5, 1, "C#6"), (10.5, 4, "A5")], .6, 0, .2, "far")
    m.stars("celesta", 0, two + two[:12], .6, .45, 24)


@at("midnight_astral_snowfield", "evening", old.midnight_astral_snowfield, _NOBODY, 14, 4, 52, (4.4, .5, 9.0), (.72, .5), air=(.022, 280, 1600))
def _(m, g):
    c = chords(g["chords"])
    m.hold("pad", 0, [_PALE[0], c[1], c[5], c[0]], .95, 0, pick=(0, 1, 2, 3), long=3)
    m.tune("felt", 1, [(0, 1.5, "F#5"), (1.5, 6, "E5"), (10, 1.5, "D5"), (11.5, 6, "C#5"), (24, 1.5, "A4"), (25.5, 1.5, "F#4"), (27, 6, "G#4"), (38, 1.5, "C#5"), (39.5, 6, "G#4")], .8, 0, .05)
    m.tune("horn", 5, old.KING[:8], .7, 4 - 12, .25, stretch=1.35, attack=.5, bright=.18)
    m.hold("high", 6, [c[0]], .8, 24, pick=(2, 3), long=5)
    m.stars("celesta", 2, [_PALE[0]] * 4 + [c[1]] * 4 + [c[0]] * 3, .8, .5, 24)


# =========================================================================== the toybox: at home by night
_TOYS = "What the Toys Remember"


def _feet(g):
    cs = chords([u if u else ("C3", "G3 C4 Eb4") for u in g["under"]])
    cs[6] = chord("D3 F#3 C4 D4")
    return cs


@at("frozen_toybox_valley", "morning", old.frozen_toybox_valley, _TOYS, 21, 4, 84, (1.9, .35, 4.0), (.44, .85))
def _(m, g):
    c, march = brighten(_feet(g), "G", g["march"])
    m.hits("pizz", 0, [c[0], c[0]], (0, 2), .7)
    m.tune("celesta", 2, only(march, 0, 16), .8, 12, .1)                               # the first one to open its eyes
    m.low("pizz", 2, c + c, .75, ((0, 0), (2, 5)))
    m.hits("pizz", 2, c + c, (1, 3), .8)
    m.tune("flute", 6, only(march, 16, 32), .8, 0, .2, hold=.9)
    m.tune("clarinet", 10, march, .8, 0, -.1, hold=.9)
    m.tune("celesta", 10, march, .55, 12, .25)
    m.hold("strings", 10, c, .55)
    m.pulse("drum", 10, 8, ((0, .22), (1, .10), (2, .18), (3, .08)), pitch=74, drop=.1, decay=.05, skin=1.1)
    m.roll("celesta", 18, [c[0], c[0]], (0, 1, 2, 3, None, None, None, None), .5, .6, 12, bus="far")


@at("frozen_toybox_valley", "day", old.frozen_toybox_valley, _TOYS, 50, 4, 106, (1.4, .4, 3.4), (.36, .9))
def _(m, g):
    c, march = brighten(_feet(g), "G", g["march"])
    room_, trio = chords(g["room_"]), g["trio"]
    m.pulse("drum", 0, 2, ((0, .30), (1, .16), (1.5, .11), (1.75, .13), (2, .28), (3, .16), (3.5, .12)), pitch=74, drop=.1, decay=.05, skin=1.1)
    for first, x in ((2, .85), (10, .95), (34, 1.05)):                                 # a parade, since the sun is out
        m.low("bassoon", first, c, .85 * x, ((0, 0), (2, 5)), ring=.8)
        m.low("pizz", first, c, .8 * x, ((0, 0), (2, 5)))
        m.hits("pizz", first, c, (1, 3), .9 * x, long=.5)
        m.pulse("drum", first, 8, ((0, .30), (1, .16), (1.5, .11), (1.75, .13), (2, .28), (3, .16), (3.5, .12)), x, pitch=74, drop=.1, decay=.05, skin=1.1)
    m.tune("flute", 2, march, .95, 12, .2, hold=.82)
    m.tune("clarinet", 10, march, .95, 0, -.15, hold=.85)
    m.tune("celesta", 10, march, .75, 12, .2)
    m.tune("flute", 10, [(4, 1, "D6"), (5, 1, "B5"), (6, 2, "G5"), (12, 1, "F#5"), (13, 1, "E5"), (14, 2, "D5"), (20, 1, "D6"), (21, 1, "B5"), (22, 2, "G5"), (28, 3, "B5")], .55, 0, .4)
    m.hold("strings", 18, room_ + room_, .8)                                           # the room they stood in, with the curtains open
    m.low("harp", 18, room_ + room_, .8, up=12)
    m.roll("harp", 18, room_ + room_, (0, 1, 2, 1, 0, 1, 2, 1), .5, .7, 12)
    m.tune("violin", 18, trio, .9, 0, .1)
    m.tune("oboe", 26, trio, .7, 0, -.2)
    m.tune("celesta", 26, trio, .5, 12, .3)
    m.tune("flute", 34, march, .9, 12, .2, hold=.82)
    m.tune("clarinet", 34, march, .8, 0, -.15, hold=.85)
    m.tune("horn", 34, march, .55, -12, 0, attack=.05, release=.3, hold=.85)
    m.hold("strings", 34, c, .7)
    m.tune("celesta", 42, march, .65, 12, .15)
    m.hits("pizz", 42, c, (0, 2), .6)


@at("frozen_toybox_valley", "evening", old.frozen_toybox_valley, _TOYS, 18, 4, 74, (2.0, .45, 4.6), (.48, .82))
def _(m, g):
    room_, trio = chords(g["room_"]), g["trio"]
    m.hold("soft", 0, room_[6:] + room_ + room_, .9)                                   # they are put back on the shelf
    m.low("felt", 2, room_ + room_[:6], .65, up=12, ring=3.7)
    m.hits("felt", 2, room_ + room_[:6], (1, 2, 3), .7, pan=0)
    m.tune("felt", 2, trio, .85, 12, .1)
    m.tune("box", 10, only(trio, 0, 24), .65, 12.1, .2, "far", stretch=1.1)
    m.tune("cello", 10, only(trio, 0, 24), .5, -12, -.15)


# =========================================================================== the tundra: at home by day
_HOME = "Long Way Home"


@at("gift_tundra", "morning", old.gift_tundra, _HOME, 18, 4, 74, (2.6, .3, 5.0), (.5, .8), air=(.012, 380, 2100))
def _(m, g):
    A = chords(g["A"])
    m.hold("high", 0, [A[0], A[2]], 1, 12, pick=(1, 3), long=3)
    m.roll("guitar", 2, A[:2] + A + A[:5], (1, 0, 2, 1, 0, 2, 1, None), .5, .85)
    m.low("guitar", 4, A + A[:5], .85)
    m.tune("flute", 4, only(g["way"], 0, 16), .9, 12, .2)
    m.tune("horn", 8, only(g["way"], 16, 32), .8, 0, 0)
    m.tune("violin", 12, only(g["far"], 0, 16), .75, 0, .1)
    m.hold("strings", 8, A[4:] + A[:5], .75)
    m.stars("glock", 4, A + A[:4], .7, .8)


@at("gift_tundra", "evening", old.gift_tundra, _HOME, 17, 4, 64, (2.8, .4, 5.5), air=(.014, 340, 1900))
def _(m, g):
    A, B = chords(g["A"]), chords(g["B"])
    m.hold("soft", 0, B[6:] + B + A[:4], .9)
    m.roll("guitar", 2, B + A[:4], (2, 1, 0, 1, 2, 1, 0, None), .5, .75)
    m.low("guitar", 2, B + A[:4], .8)
    m.tune("cello", 2, g["far"], .85, -12, -.1)
    m.tune("clarinet", 10, only(g["way"], 0, 14), .75, 0, .15)
    m.hold("soft", 14, [A[0]], .8, long=3)


@at("gift_tundra", "night", old.gift_tundra, _HOME, 30, 4, 58, (3.4, .45, 7.0), (.6, .65), air=(.020, 280, 1600))
def _(m, g):
    A, B = chords(g["A"]), chords(g["B"])                                              # the lights are a good deal nearer than they were
    m.hold("soft", 0, [A[0], A[2]], .85, long=2)
    m.roll("harp", 4, A, (1, 0, 2, None, 1, None, None, None), .5, .7)
    m.low("harp", 4, A, .75)
    m.tune("felt", 4, g["way"], .8, 12, .1)
    m.hold("hum", 12, B, .8)
    m.tune("cello", 12, g["far"], .65, -12, -.1)
    m.roll("harp", 12, B, (2, 1, 0, None, 1, None, None, None), .5, .6)
    m.hold("soft", 20, A, .95)
    m.tune("horn", 20, g["home"], .7, 0, .1, bright=.2)
    m.low("harp", 20, A, .75)
    m.tune("box", 28, only(g["way"], 0, 7), .5, 24, .2, "far", stretch=1.1)
    m.hold("soft", 28, [A[0]], .75, long=2)
    m.stars("glock", 4, A + B + A, .8, .7)


# =========================================================================== the glacier: at home by night
_FIRE_OVER = "Green Fire over Blue Ice"


@at("aurora_glacier", "morning", old.aurora_glacier, _FIRE_OVER, 14, 4, 54, (5.0, .22, 9.0), (.72, .48), air=(.012, 340, 2300))
def _(m, g):
    c = chords(g["sky"])
    m.hold("pad", 0, [c[0], c[7], c[3], c[0]], .85, 0, pick=(0, 1, 2, 3, 4), long=3)
    m.hold("high", 2, [c[0], c[3]], 1, 12, pick=(3, 4), long=5)
    m.tune("flute", 3, [(0, 4, "B4"), (4, 2, "D5"), (6, 5, "F#5"), (12, 3, "G5"), (15, 1, "E5"), (16, 5, "B4"), (24, 3, "D5"), (27, 5, "F#5")], .7, 0, .2)
    m.roll("harp", 3, [c[7]] * 3 + [c[3]] * 3 + [c[0]] * 3, (0, 1, 2, 3, 4, 5, 6, 7, None, None, None, None), .25, .7, 0, bus="far", ring=8)
    m.stars("glock", 0, [c[0]] * 3 + [c[7]] * 3 + [c[3]] * 3 + [c[0]] * 4, 1.3, .8, 24)


@at("aurora_glacier", "day", old.aurora_glacier, _FIRE_OVER, 28, 4, 60, (4.0, .22, 8.0), (.6, .6), air=(.012, 360, 2400))
def _(m, g):
    # the fire is out, and one sees what it stood over: blue, all the way down
    c = chords(g["sky"])
    song = g["song"]
    long_ = [x for x in c for _ in range(4)][:28]
    m.hold("pad", 0, c[:7], .7, 0, pick=(0, 1, 2, 3, 4), long=4)
    for bar in range(0, 28):
        ps = long_[bar]
        m.roll("harp", bar, [ps], (0, 1, 2, 3, 4, 5, 6, 7, 6, 5, 4, 3, 2, 1, None, None) if bar % 2 else (0, None, 1, None, 2, None, 3, None, 2, None, 1, None, 0, None, None, None), .25, .75, 0, ring=6, swell=False)
    m.low("harp", 0, long_, .7, up=12)
    m.tune("flute", 3.5, song, .85, 0, .2)
    m.tune("glass", 3.5, song, .55, 12, -.3)
    m.tune("cello", 14, [(0, 4, "G3"), (4, 4, "B3"), (8, 4, "E4"), (12, 4, "C4"), (16, 4, "E4"), (20, 4, "C#4"), (24, 4, "B3"), (28, 4, "G#3"), (32, 4, "G3"), (36, 4, "B3"), (40, 4, "C4"), (44, 4, "E4")], .5, 0, -.15)
    m.hold("strings", 12, c[3:7], .7, 0, long=4)
    m.stars("glock", 0, long_, 1.2, .8, 24)


@at("aurora_glacier", "evening", old.aurora_glacier, _FIRE_OVER, 13, 4, 50, (5.5, .28, 10.0), (.76, .44), air=(.012, 300, 2100))
def _(m, g):
    c = chords(g["sky"])
    m.hold("pad", 0, [c[4], c[5], c[6], c[7]], .9, 0, pick=(0, 1, 2, 3, 4), long=3)
    m.hold("ooh", 1, [c[4], c[5], c[6], c[7]], .75, 0, pick=(2, 3, 4), long=3)
    m.tune("violin", 3, [(0, 5, "E5"), (5, 3, "B4"), (8, 4, "G4"), (12, 5, "G#4"), (17, 3, "C5"), (20, 4, "Eb5"), (24, 5, "D5"), (29, 7, "B4")], .55, 0, .2, "far", attack=.5)
    m.roll("harp", 1, [c[4]] * 2 + [c[5]] * 3 + [c[6]] * 3 + [c[7]] * 3, (7, 6, 5, 4, 3, 2, 1, 0, None, None, None, None, None, None, None, None), .25, .7, 0, bus="far", ring=8)


# =========================================================================== the pines: at home in the evening
_PINES = "Evening in the Pines"
_NOON = chords(["C3 G3 C4 E4", "G2 D3 B3 D4", "D3 A3 D4 F#4", "G2 D3 G3 B3", "G2 D3 B3 D4", "B2 G3 B3 D4", "A2 E3 A3 C#4", "C#3 E3 A3 E4",
                "C3 G3 C4 E4", "G2 D3 G3 B3", "D3 A3 D4 F#4", "B2 F#3 B3 D4", "C3 G3 C4 E4", "D3 A3 D4 F#4", "E3 B3 E4 G4", "E3 B3 D4 G4"])


@at("frosted_pine_valley", "morning", old.frosted_pine_valley, "Morning in the Pines", 28, 3, 86, (2.0, .35, 4.2), (.45, .84), air=(.010, 380, 2200))
def _(m, g):
    m.hold("high", 0, [_NOON[4]], .9, 12, pick=(1, 3), long=6)
    m.roll("guitar", 2, [_NOON[4], _NOON[2]] + _NOON + _NOON[:6], (0, 1, 2, 1, None, None), .5, .8)
    m.low("guitar", 4, _NOON + _NOON[:6], .8)
    m.tune("flute", 4, only(g["carol"], 0, 24), .9, 12, .2)
    m.tune("clarinet", 12, only(g["carol"], 24, 48), .85, 0, -.1)
    m.tune("flute", 12, [(0, 3, "G5"), (3, 3, "D5"), (6, 3, "F#5"), (9, 3, "D5"), (12, 3, "E5"), (15, 3, "F#5"), (18, 5, "G5")], .5, 0, .3, "far")
    m.hold("strings", 10, _NOON[6:], .7)
    m.tune("celesta", 20, only(g["carol"], 0, 15), .6, 12, .25, "far")
    m.stars("glock", 4, _NOON, .5, .8)


@at("frosted_pine_valley", "day", old.frosted_pine_valley, "Daylight in the Pines", 64, 3, 108, (1.5, .42, 3.4), (.36, .88), air=(.008, 400, 2200))
def _(m, g):
    carol = g["carol"]
    high = [(0, 3, "G4"), (3, 3, "D4"), (6, 3, "D4"), (9, 3, "B3"), (12, 3, "D4"), (15, 3, "G4"), (18, 3, "E4"), (21, 3, "C#5"), (24, 3, "G4"), (27, 3, "D4"), (30, 3, "F#4"), (33, 3, "D4"), (36, 3, "E4"), (39, 3, "D4"), (42, 5.6, "B3")]
    m.roll("guitar", 0, [_NOON[4], _NOON[2], _NOON[4], _NOON[2]], (0, 1, 2, 1, 2, 1), .5, .85)
    m.low("guitar", 0, [_NOON[4], _NOON[2], _NOON[4], _NOON[2]], .8)
    for turn, first in enumerate((4, 20, 44)):                                         # the axe is sharp and the snow holds
        m.roll("guitar", first, _NOON, (0, 1, 2, 1, 2, 1), .5, .9)
        m.low("guitar", first, _NOON, .9)
        if turn:
            m.low("bass", first, _NOON, .75, ring=2)
            m.pulse("shaker", first, 16, ((0, .07), (1, .11), (2, .08)), tone=5600, decay=.06, pan=.4)
            m.hold("strings", first, _NOON, .6 + .2 * turn)
    m.tune("flute", 4, carol, .95, 12, .2)
    m.tune("fiddle", 20, carol, .85, 0, .12)
    m.tune("clarinet", 20, high, .7, 0, -.25)
    m.roll("harp", 36, _NOON[8:], (0, 1, 2, 3, 2, 1), .5, .8)                          # over the ridge
    m.low("harp", 36, _NOON[8:], .8)
    m.tune("horn", 36, only(carol, 24, 48), .85, 0, 0)
    m.hold("strings", 36, _NOON[8:], .85)
    m.tune("fiddle", 44, carol, .9, 12, .12)
    m.tune("flute", 44, carol, .65, 12, .3)
    m.tune("cello", 44, high, .6, -12, -.2)
    m.pulse("drum", 44, 16, ((0, .24), (2, .10)), pitch=54, pan=-.1, decay=.2, skin=.25)
    m.roll("guitar", 60, [_NOON[4], _NOON[2], _NOON[4]], (0, 1, 2, 1, None, None), .5, .65)


@at("frosted_pine_valley", "night", old.frosted_pine_valley, "Night in the Pines", 40, 3, 68, (2.8, .5, 6.0), (.55, .75), air=(.020, 280, 1500))
def _(m, g):
    c, carol = chords(g["prog"]), g["carol"]
    m.hold("hum", 0, [c[0], c[2]], .7, -12, long=2)
    m.roll("harp", 4, c, (None, 0, None, 1, None, 2), .5, .65)                          # the fire has burnt down
    m.low("harp", 4, c, .75)
    m.tune("felt", 4, carol, .8, 12, .1)
    m.hold("soft", 12, c[8:], .7)
    m.hold("hum", 20, c, .85, -12)
    m.tune("cello", 20, carol, .75, -12, -.1)
    m.low("harp", 20, c, .75)
    m.tune("flute", 28, only(carol, 24, 48), .45, 0, .35, "far", breath=.24)
    m.tune("box", 36, only(carol, 0, 9), .55, 24, .2, "far", stretch=1.2)
    m.hold("soft", 36, [c[0]], .7, long=3)
    m.stars("glock", 4, c + c, .5, .7)


# =========================================================================== the sea: at home by night
_WATER = "Nothing but Water"
_CALM = chords(["C2 G2 E3 B3", "C2 G2 E3 G3", "G2 D3 B3 D4", "G2 D3 G3 B3", "G2 D3 B3 G4", "D2 A2 F#3 D4", "D2 A2 F#3 A3", "D2 A2 D3 F#3",
                "A2 E3 C4 E4", "A2 E3 A3 C4", "E2 B2 G3 B3", "E2 B2 G3 E4", "C2 G2 E3 G3", "G2 D3 B3 D4", "D2 A2 F#3 A3", "D2 A2 D3 F#3"])


@at("frozen_sea", "morning", events.frozen_sea, _WATER, 18, 4, 68, (3.0, .3, 6.0), (.55, .7), air=(.045, 230, 1200))
def _(m, g):
    m.hold("strings", 0, [_CALM[0], _CALM[2]], .8, long=2, attack=2.0, release=2.4)
    m.roll("harp", 2, _CALM[2:4] + _CALM[:8] + _CALM[12:16], (0, 1, 2, 3, 4, 3, 2, None), .5, .75, 12, ring=4)
    m.tune("flute", 4, only(g["air"], 0, 32), .85, 0, .15)
    m.hold("strings", 4, _CALM[:8], .8, 0)
    m.tune("accordion", 12, only(g["air"], 48, 63), .8, 0, -.2)
    m.hold("strings", 12, _CALM[12:16], .75)
    m.hold("high", 14, [_CALM[2]], .9, 24, pick=(1, 2), long=3)
    m.note("bell", "D4", 6, 5, .55, .6, decay=3.5)
    m.note("bell", "D4", 40, 5, .5, .6, decay=3.5)


@at("frozen_sea", "day", events.frozen_sea, _WATER, 38, 4, 80, (2.4, .35, 5.0), (.48, .8), air=(.038, 260, 1300))
def _(m, g):
    air = g["air"]
    m.hold("horn", 0, [_CALM[2]], .7, 0, pick=(0, 1), long=2)
    m.roll("harp", 0, [_CALM[2], _CALM[5]] + _CALM + _CALM, (0, 1, 2, 3, 4, 3, 2, 1), .5, .8, 12, ring=4)       # small waves, all of them going the same way
    m.low("harp", 2, _CALM + _CALM, .85, up=0)
    m.tune("accordion", 2, air, .95, 0, .2)
    m.hold("strings", 6, _CALM[4:], .75)
    m.tune("violin", 18, air, .85, 0, .1)
    m.tune("flute", 18, [(x[0], x[1], x[2]) for x in only(air, 0, 32)], .5, 12, .3, "far")
    m.tune("horn", 26, only(air, 32, 63), .65, -12, -.1)
    m.hold("strings", 18, _CALM, .95)
    m.roll("harp", 34, [_CALM[2], _CALM[5], _CALM[2]], (0, 1, 2, 3, 4, None, None, None), .5, .65, 12, ring=4)
    m.hold("strings", 34, [_CALM[2]], .65, long=3)
    m.note("bell", "D4", 5, 5, .5, .6, decay=3.5)
    m.note("bell", "D4", 71, 5, .45, .6, decay=3.5)


@at("frozen_sea", "evening", events.frozen_sea, _WATER, 15, 4, 58, (3.2, .4, 7.0), (.58, .68), air=(.050, 200, 1000))
def _(m, g):
    c = chords(["A2 E3 C4 E4", "E2 B2 G3 B3", "C2 G2 E3 G3", "D2 A2 F#3 A3"])
    m.hold("strings", 0, [_CALM[4]], .7, long=2, attack=2)
    m.hold("strings", 2, c + [chord("E2 B2 G3 D4"), chord("E2 B2 G3 B3")], .9, long=2, attack=2.2, release=2.6, bright=.28)
    m.tune("accordion", 2, only(g["air"], 32, 63), .85, 0, .2)
    m.tune("cello", 7, [(0, 3, "B3"), (3, 1, "G3"), (4, 4, "E3"), (8, 4, "G3"), (12, 4, "F#3"), (16, 8, "E3")], .7, 0, -.15)
    m.hold("horn", 11, [chord("E2 B2 E3")], .7, pick=(0, 1), long=3)
    m.note("bell", "E4", 26, 5, .55, .6, decay=3.5)


# =========================================================================== the bazaar: at home by day
_LANTERNS = "Lanterns at the Bazaar"


def _stalls(g, key):
    return [chord(g["shape"][n]) for n in g[key]]


@at("bazaar", "morning", events.bazaar, _LANTERNS, 24, 4, 100, (1.3, .45, 2.8), (.33, .92))
def _(m, g):
    A, B = _stalls(g, "A"), _stalls(g, "B")
    m.roll("lute", 0, [A[0]] * 2 + A[:2], (0, None, 1, None, 2, None, 1, None), .5, .8)        # the shutters go up one after the other
    m.tune("dulcimer", 4, g["reel"], .8, 0, .2)
    m.roll("lute", 4, A, (0, 1, 2, 1, 0, 1, 2, 1), .5, .8, pan=-.2)
    m.low("bass", 8, A[4:] + B, .8, ((0, 0), (2, 5)))
    m.tune("flute", 12, g["turn_"], .85, 0, .15, hold=.94)
    m.hits("lute", 12, B, (.5, 1.5, 2.5, 3.5), .8, long=.4, pan=-.3)
    m.hold("accordion", 12, B, .7)
    m.pulse("shaker", 12, 8, tuple((k * .5, .10 if k % 4 == 2 else .05) for k in range(8)), pan=.4)
    m.tune("dulcimer", 20, only(g["reel"], 0, 14), .6, 0, .2)
    m.low("bass", 20, A[:3], .7)


@at("bazaar", "evening", events.bazaar, _LANTERNS, 26, 4, 104, (1.2, .5, 2.6), (.32, .93))
def _(m, g):
    A, B = _stalls(g, "A"), _stalls(g, "B")
    m.low("bass", 0, A[:2] + B + A + B, .85, ((0, 0), (2, 5)))
    m.hits("lute", 0, A[:2] + B + A + B, (1, 3), .8, long=.5, pan=-.3)
    m.hold("accordion", 2, B + A + B, .85)
    m.tune("clarinet", 2, g["turn_"], .85, 0, .1, hold=.95)
    m.tune("fiddle", 10, g["reel"], .75, 0, .15)
    m.tune("accordion", 18, g["turn_"], .9, 0, -.2, attack=.05)
    m.tune("violin", 18, g["turn_"], .5, 0, .2)
    m.pulse("drum", 10, 16, ((0, .26), (2, .18), (3.5, .08)), pitch=50, pan=-.1, decay=.16, skin=.35)


@at("bazaar", "night", events.bazaar, _LANTERNS, 32, 4, 70, (1.8, .55, 4.0), (.42, .87), air=(.012, 300, 1600))
def _(m, g):
    A, B = _stalls(g, "A"), _stalls(g, "B")                                            # one lantern left on, for the cat
    m.roll("harp", 0, [A[0], A[2]], (0, None, 1, None, 2, None, None, None), .5, .7)
    m.tune("accordion", 2, g["turn_"], .8, 0, .15)
    m.roll("lute", 2, B, (0, None, 1, None, 2, None, 1, None), .5, .65, pan=-.2)
    m.low("lute", 2, B, .65)
    m.hold("soft", 10, A, .8)
    m.tune("box", 10, g["reel"], .7, 12, .15)
    m.low("harp", 10, A, .7)
    m.tune("cello", 18, g["turn_"], .7, -12, -.1)
    m.hold("soft", 18, B, .85)
    m.roll("harp", 18, B, (0, None, 1, None, 2, None, 1, None), .5, .65)
    m.low("harp", 18, B, .7)
    m.tune("box", 26, only(g["turn_"], 0, 8), .55, 12, .2, "far", stretch=1.4)
    m.hold("soft", 26, [A[2], A[0]], .75, long=2.5)
    m.stars("glock", 4, B + A + B, .4, .7)
