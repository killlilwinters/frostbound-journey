"""Faces of the sweet lands and the Confectionery Works: mint turf, marshmallow, chocolate rock, rock candy, pipes, ribbon and sugar cloud.

Everything is painted with the brushes of soft.py; see surfaces.py for the rules. BLOCKS maps a texture name to the function that draws it, SHEETS holds the liquids (still, flow).
    python sweets.py out.png [name part]     lays the textures out three by three, as they lie in the world
"""
from __future__ import annotations

import json
import os
import sys
import zipfile
from typing import Callable

import numpy as np
from PIL import Image, ImageDraw

from soft import N, _rng, courses, dust, noise, overgrow, plate, ramp, slopes, soften, spread
from surfaces import hx, ice, pal


def blend(a, b, t: float):
    return tuple(round(v + (w - v) * t) for v, w in zip(a[:3], b[:3])) + (255,)


def clear() -> Image.Image:
    return Image.new("RGBA", (N, N))


# --------------------------------------------------------------------------- ground
MINT = pal("688875 759881 83a890 93b79f a7c8b1 c3ddcc")


def mint_top() -> Image.Image:
    """Turf like the game's: short blades that lean every way, with a crystal of sugar here and there."""
    v = (noise("mint_turf", "d") + 1) / 2 * 0.7 + 0.3 * (noise("mint_turf.b", "n") + 1) / 2
    v = np.argsort(np.argsort(v, axis=None)).reshape(N, N) / (N * N - 1)
    return spread(v, MINT, [0.16, 0.24, 0.26, 0.19, 0.11, 0.04])


def mint_overhang() -> Image.Image:
    """What hangs over the earth on the side of the turf. The earth itself is the game's own."""
    img, top = clear(), mint_top()
    px, tp = img.load(), top.load()
    for x, deep in enumerate((3, 4, 3, 2, 3, 5, 4, 3, 2, 3, 4, 3, 3, 5, 3, 2)):
        for y in range(deep):
            px[x, y] = tp[x, y] if y < deep - 1 else blend(tp[x, y], hx("4f8f76"), 0.45)
    return img


def tuft(name: str, colours: list, blades: int, berries: str | None = None, tall: int = 13) -> Image.Image:
    img = clear()
    px, rng = img.load(), _rng(name)
    for k in range(blades):
        foot = 7.5 + (k - (blades - 1) / 2) * 0.75
        lean, high = (k - (blades - 1) / 2) * 0.42 + rng.uniform(-0.2, 0.2), int(tall - abs(k - (blades - 1) / 2) * 1.1 + rng.integers(-1, 2))
        for i in range(high):
            t = i / max(1, high - 1)
            x, y = round(foot + lean * i * (0.35 + 0.65 * t)), 15 - i
            if 0 <= x < N and 0 <= y < N:
                px[x, y] = colours[min(len(colours) - 1, int(t * len(colours) * 0.9 + rng.uniform(0, 0.8)))]
        if berries and k % 2 == 0:
            x, y = round(foot + lean * high), 15 - high
            for a, b, c in ((0, 0, 1.0), (1, 0, 0.82), (0, 1, 0.82), (1, 1, 0.66)):
                if 0 <= x + a < N and 0 <= y + b < N:
                    px[x + a, y + b] = tuple(round(v * c) for v in hx(berries)[:3]) + (255,)
    return img


# --------------------------------------------------------------------------- marshmallow and biscuit
TOAST = pal("e6dcd0 ece3d8 f2ebe2 f7f3ec fcfaf6"), pal("bd8850 ca9860 d8ac76 e4c092 eed4ae")


def pillow(name: str, colours: list, toast: list | None = None, even: bool = False) -> Image.Image:
    """A cushion: no pattern, only light that falls over its shoulder, and a breath of shade where it meets the next one."""
    y, x = np.mgrid[0:N, 0:N]
    rim = np.minimum.reduce([x, y, 15 - x, 15 - y])
    v = slopes(name, 20, 6.5, 1.4, 0.08, 0.9) * 0.55 + 0.45 * np.clip(rim / 3, 0, 1) - 0.12 * ((x == 15) | (y == 15)) + 0.05 * (1 - (x + y) / 30)
    v = np.argsort(np.argsort(v, axis=None)).reshape(N, N) / (N * N - 1)
    img = spread(v, colours, [0.10, 0.17, 0.27, 0.28, 0.18])
    if toast:                                                                                      # browned over the fire: deepest at the top, gone half way down
        a, w = np.asarray(img).astype(float), slopes(name + ".toast", 60, 5.5, 1.3, 0.10, 0.9)
        heat = np.clip(1.05 - y / 9.5 + (w - 0.5) * 0.75, 0, 1) if not even else np.clip(0.80 + (w - 0.5) * 0.42, 0, 1)
        brown = np.array([c[:3] for c in toast], float)[np.clip(np.round((1 - heat) * (len(toast) - 1) + (0.5 - v) * 1.2), 0, len(toast) - 1).astype(int)]
        t = np.clip(heat * 1.5, 0, 0.92)[..., None]
        a[..., :3] = a[..., :3] * (1 - t) + brown * t
        img = Image.fromarray(np.round(a).astype(np.uint8), "RGBA").copy()
    return img


def graham() -> Image.Image:
    """Biscuit as it comes from the baker: a fine crumb and rows of small holes from the docker's needles."""
    img = spread(slopes("graham_wafer_stone", 8, 4.4, 1.5, 0.20, 0.8), ramp(hx("b37a3a"), hx("d8a562"), 6, 0.04))
    px = img.load()
    for j, y in enumerate((2, 7, 12)):
        for x in range(2 if j % 2 == 0 else 5, 18, 6):
            px[x % N, y] = blend(px[x % N, y], hx("7a4c1e"), 0.62)
            px[x % N, (y + 1) % N] = blend(px[x % N, (y + 1) % N], hx("f0cc8c"), 0.42)
    return img


def dark_bark() -> Image.Image:
    return spread(slopes("dark_chocolate_log", 90, 4.2, 2.8, 0.12, 0.6), ramp(hx("2f1c13"), hx("57372a"), 6, 0.03), [0.14, 0.24, 0.27, 0.20, 0.11, 0.04])


def rings(name: str, bark: str, dark: str, light: str) -> Image.Image:
    colours = ramp(hx(dark), hx(light), 5, 0.03)
    n = noise(name, "d")
    img = clear()
    px = img.load()
    for y in range(N):
        for x in range(N):
            r = max(abs(x - 7.5), abs(y - 7.5))
            if r > 7:
                px[x, y] = blend(hx(bark), hx("000000"), 0.10 * (n[y, x] < 0))
            else:
                px[x, y] = colours[int(np.clip(round((3.4 if int(r) % 2 else 1.9) + n[y, x] * 0.7 - (1 if r > 6 else 0)), 0, 4))]
    return img


def boards(name: str, dark: str, light: str, seam: str) -> Image.Image:
    grain, colours = slopes(name, 0, 4.4, 3.2, 0.14, 0.7), ramp(hx(dark), hx(light), 6, 0.03)
    img = spread(grain, colours)
    px = img.load()
    for row, cut in ((3, 11), (7, 4), (11, 14), (15, 7)):
        for x in range(N):
            px[x, row] = blend(px[x, row], hx(seam), 0.72 if noise(name + ".seam")[row, x] > -0.5 else 0.5)
            px[x, (row + 1) % N] = blend(px[x, (row + 1) % N], hx("ffffff"), 0.05)
        for y in range(row - 3, row):
            px[cut, y] = blend(px[cut, y], hx(seam), 0.55)
    return img


NEEDLES = (((3, 0, 3), (2, 1, 2), (1, 2, 1), (0, 3, 0), (2, 2, 0)), ((0, 0, 3), (1, 1, 2), (2, 2, 1), (3, 3, 0), (0, 1, 0)), ((1, 0, 3), (1, 1, 2), (0, 2, 1), (0, 3, 0), (1, 2, 0)),
           ((0, 0, 2), (1, 1, 2), (1, 2, 1), (2, 3, 0)), ((0, 1, 2), (1, 0, 3), (2, 1, 1), (3, 2, 0), (1, 1, 1)))


def needles(name: str, colours: list, gaps: int) -> Image.Image:
    img, rng = clear(), _rng(name)
    px = img.load()
    spots: list = []
    for _ in range(600):
        x, y = (int(v) for v in rng.integers(0, N, 2))
        if all(np.hypot((x - a + 8) % N - 8, (y - b + 8) % N - 8) >= 2.8 for a, b in spots):
            spots.append((x, y))

    def lay(x, y):
        for dx, dy, tone in NEEDLES[int(rng.integers(0, len(NEEDLES)))]:
            px[(x + dx) % N, (y + dy) % N] = colours[tone]
    for spot in spots:
        lay(*spot)
    while len(open_ := [(x, y) for y in range(N) for x in range(N) if not px[x, y][3]]) > gaps:
        x, y = max(open_, key=lambda c: sum(not px[(c[0] + i) % N, (c[1] + j) % N][3] for i in (-1, 0, 1) for j in (-1, 0, 1)))
        lay(x - 1, y - 1)
    return img


def star_blossom(glow: bool) -> Image.Image:
    """Dark spruce, and in it five-armed blossoms that burn like candles. The glow is a sheet of its own."""
    base = needles("star_blossom", pal("20382a 2b4a36 38604a 4a7659"), 34)
    img = clear() if glow else base
    px = img.load()
    for cx, cy, big in ((4, 4, 1), (12, 10, 1), (11, 2, 0), (3, 12, 0)):
        arms = ((0, 0, "fff4cc"), (1, 0, "ffd978"), (-1, 0, "ffd978"), (0, 1, "ffd978"), (0, -1, "ffe39a")) + \
               (((2, 0, "eeb040"), (-2, 0, "eeb040"), (0, 2, "e0a038"), (0, -2, "f4bd50"), (1, 1, "d99632"), (-1, -1, "eeb040"), (1, -1, "eeb040"), (-1, 1, "d99632")) if big else ())
        for dx, dy, c in arms:
            px[(cx + dx) % N, (cy + dy) % N] = hx(c)
    return img


# --------------------------------------------------------------------------- the badlands
def stratum(name: str, dark: str, light: str, turn: float = 0.03) -> Image.Image:
    """Rock that set in layers: soft lines along the bed, tones as close as in the game's terracotta."""
    return spread(slopes(name, 0, 4.8, 3.4, 0.12, 0.6), ramp(hx(dark), hx(light), 6, turn))


def inlay(img: Image.Image, rows: str, colours: dict) -> Image.Image:
    """Puts small things into a stone, written down pixel by pixel. A dot leaves the stone as it is, an s is the shade a thing throws on it."""
    px = img.load()
    for y, row in enumerate(rows.split()):
        for x, ch in enumerate(row):
            if ch == "s":
                px[x, y] = tuple(round(c * 0.72) for c in px[x, y][:3]) + (255,)
            elif ch != ".":
                px[x, y] = blend(px[x, y], hx(colours[ch]), 0.88)
    return img


def almond() -> Image.Image:
    """Slivers of almond in biscuit-coloured rock, each with a bit of its brown skin left. No two lie alike."""
    img = spread((noise("toasted_almond_rock", "d") + 1) / 2 * 0.6 + 0.2 + 0.2 * slopes("toasted_almond_rock", 8, 6.0, 1.2, 0.12, 0.8), ramp(hx("b99769"), hx("d3b78b"), 6))
    return inlay(img, """
        ................
        ..aab...........
        .baabc......bb..
        ..bcc......baac.
        ...........bacc.
        ......ab....cc..
        .....aac........
        .....bc.........
        b............aab
        a..........bbaac
        c...bb.....ccc..
        ...baac.........
        ...ccc..........
        .........aab....
        ........baabc...
        .........ccc....
    """, {"a": "ead6ae", "b": "c79a63", "c": "7e5230"})


def truffle_ore() -> Image.Image:
    """Clumps of gold leaf in the fudge, as large and as different from each other as the ones in the game's own ores."""
    return inlay(stratum("dark_fudge_terracotta", "4a2c20", "65402f"), """
        ..........23....
        ..213....2124...
        .31224...4345...
        .42345....5s....
        ..545s........23
        ...s...32....214
        ......3124...435
        ......4235....s.
        3......54s......
        24......s.......
        45..23.....23...
        s..3124...2124..
        ...4345...3245..
        ....5s....45s...
        ........34.s....
        ........4s......
    """, {"1": "fff0a0", "2": "f8d250", "3": "e8ae36", "4": "c0822b", "5": "8a5820"})


# --------------------------------------------------------------------------- the springs
ROCK_CANDY = {"mint": pal("63bda4 74c9b0 86d4bd 99dfca b4ebda d4f6ea"), "white": pal("b9ccd4 c6d7dd d3e1e6 dfeaee ebf3f5 f8fcfd"), "pink": pal("cf6f8c d8819b e194ab eaa9bc f2c2d0 fae0e7")}


def rock_candy(tone: str) -> Image.Image:
    """Boiled sugar that grew in facets: broad planes, each of one light, that meet along a paler edge."""
    name, colours = "rock_candy_" + tone, ROCK_CANDY[tone]
    steep, flat = slopes("rock_candy.a", 63, 5.6, 1.7, 0.02, 0.55), slopes("rock_candy.b", -27, 5.2, 1.5, 0.02, 0.55)      # one crystal habit, three flavours
    plane = np.round(steep * 2) + np.round(flat * 1.6)                                              # each facet has one light
    edge = (plane != np.roll(plane, 1, 1)) | (plane != np.roll(plane, 1, 0))
    v = plane / plane.max() * 3.0 + 0.5 + noise(name, "d") * 0.5 + edge * (plane >= np.roll(plane, 1, 1)) * 0.95
    img = clear()
    px = img.load()
    for y in range(N):
        for x in range(N):
            px[x, y] = colours[int(np.clip(round(v[y, x]), 0, 4 if (x * 7 + y * 3) % 5 else 5))]
    return img


def peppermint(k: int = 0) -> Image.Image:
    """Swirls of red and white that run through stone: broad slanting bands whose edges have bled into each other."""
    red, white = ramp(hx("a23a46"), hx("c05a63"), 4, 0.02), ramp(hx("d9cfc8"), hx("f2ece6"), 4, 0.02)
    n, m = noise("peppermint_stone", "d"), slopes("peppermint_stone", 45, 5, 2.4, 0.1)
    img = clear()
    px = img.load()
    for y in range(N):
        for x in range(N):
            s = (x + y + 0.7 * np.sin((x - y) * np.pi / 8)) % 8
            t = min(abs(s - 0.0), abs(s - 8), abs(s - 4.0))
            c = (red if s < 4 else white)[int(np.clip(round(m[y, x] * 3), 0, 3))]
            if t < 0.55:
                c = blend(red[2], white[1], 0.45 + 0.25 * n[y, x])
            px[x, y] = c
    return img


def vent_top() -> Image.Image:
    img = peppermint()
    px, n = img.load(), noise("vent", "n")
    for y in range(N):
        for x in range(N):
            r = np.hypot(x - 7.5, y - 7.5) + n[y, x] * 0.35
            if r < 3.2:
                px[x, y] = blend(hx("16211f"), hx("2c4a45"), max(0, r / 3.2) ** 2)
            elif r < 4.6:
                px[x, y] = blend(px[x, y], hx("4a2a2c"), 0.55 if x + y > 15 else 0.35)
            elif r < 5.9:
                px[x, y] = blend(px[x, y], hx("ffffff"), 0.35)
    return img


# --------------------------------------------------------------------------- pipes
COPPER = pal("7a3f2c 8f4d37 a35b42 b5694d c67a5c d68d6e e3a284 efb99c")


def joint() -> Image.Image:
    img = plate("copper_pipe_joint", COPPER, wave=6.5)
    px = img.load()
    for x, y in ((2, 2), (12, 2), (2, 12), (12, 12)):
        px[x, y], px[x + 1, y], px[x, y + 1], px[x + 1, y + 1] = COPPER[7], COPPER[6], COPPER[5], COPPER[1]
    return img


def band() -> Image.Image:
    """The rim that holds the glass: used for the frame of a pipe."""
    return spread(slopes("copper_band", 0, 5, 3, 0.08), COPPER[1:7])


def pipe_glass(across: bool) -> Image.Image:
    """One pane: thin pale lead all round, two or three gleams, and nothing else in the way of what flows behind it."""
    img = clear()
    px = img.load()
    for i in range(N):
        a = 150 if i % 5 else 185
        px[i, 0] = px[0, i] = (226, 238, 240, a)
        px[i, 15] = px[15, i] = (150, 172, 178, a)
    for x, y, long in ((3, 6, 4), (5, 7, 3), (10, 12, 3)):
        for i in range(long):
            px[x + i, y - i] = (240, 250, 252, 105 if long > 3 else 70)
    return img


def pump() -> Image.Image:
    """The joint with a round grille in the middle, through which it drinks."""
    img = joint()
    px = img.load()
    for y in range(N):
        for x in range(N):
            r = np.hypot(x - 7.5, y - 7.5)
            if r < 5.3:
                px[x, y] = COPPER[6 if x + y < 14 else 1] if r > 4.2 else hx("2c1b17") if x % 2 else COPPER[3 if x + y < 15 else 2]
    return img


def exhaust() -> Image.Image:
    """The chimney of a pipe: upright slats with the dark of the shaft between them, held by two hoops."""
    img = spread(slopes("steam_exhaust_vent", 90, 5, 3, 0.08), COPPER[2:7])
    px = img.load()
    for y in range(N):
        for x in range(N):
            if y in (0, 1, 13, 14, 15):
                px[x, y] = COPPER[6 if y in (0, 13) else 2 if y in (1, 15) else 4]
            elif x % 4 == 1:
                px[x, y] = hx("2f1d18")
            elif x % 4 == 2:
                px[x, y] = blend(px[x, y], hx("4a2a20"), 0.55)
            elif x % 4 == 0:
                px[x, y] = blend(px[x, y], COPPER[7], 0.35)
    return img


def exhaust_top() -> Image.Image:
    img = joint()
    px = img.load()
    for y in range(3, 13):
        for x in range(3, 13):
            px[x, y] = COPPER[6 if y % 3 == 0 else 3] if y % 3 != 2 else hx("241512")
    return img


def rime() -> Image.Image:
    """Frost that has crept over the glass from its edges. In the middle one still sees that nothing moves behind it."""
    y, x = np.mgrid[0:N, 0:N]
    edge = np.minimum.reduce([x, y, 15 - x, 15 - y])
    v = edge * 0.11 + 0.32 * (noise("pipe_rime", "n") + 1) / 2 + 0.10 * noise("pipe_rime.b", "d")
    img = clear()
    px = img.load()
    for j in range(N):
        for i in range(N):
            if v[j, i] < 0.62:
                px[i, j] = blend(hx("f4fafc"), hx("a9cbdc"), float(np.clip(v[j, i] * 1.4, 0, 1)))[:3] + (int(np.clip(245 - v[j, i] * 210, 90, 240)),)
    return img


# --------------------------------------------------------------------------- timber, ribbon and cloud
def beam_end() -> Image.Image:
    return rings("trestle_spruce_beam_top", "4c341f", "6b4c2d", "8a663f")


def beam() -> Image.Image:
    img = spread(slopes("trestle_spruce_beam", 90, 4.0, 3.4, 0.12, 0.6), ramp(hx("4c341f"), hx("7a5836"), 6, 0.04))
    px = img.load()
    for y in range(N):
        px[0, y] = blend(px[0, y], hx("9a7549"), 0.4)
        px[15, y] = blend(px[15, y], hx("2e1e12"), 0.45)
    for x, y in ((3, 3), (11, 11)):                                                                # the heads of the bolts
        for a, b, c in ((0, 0, "8d9294"), (1, 0, "6c7173"), (0, 1, "6c7173"), (1, 1, "45494c")):
            px[x + a, y + b] = hx(c)
    return img


def signal_mast() -> Image.Image:
    """Red and white bands painted on a round post, worn a little. Only the middle four columns are ever seen from the side."""
    red, white = pal("7c2325 96302e a93a37 b94a43"), pal("b3aaa0 cdc4b9 ddd5cb e9e3da")
    v = (noise("striped_rail_signal", "n") + 1) / 2
    img = clear()
    px = img.load()
    for y in range(N):
        for x in range(N):
            across = (x - 6) % 4
            tone = {0: 2, 1: 3, 2: 2, 3: 0}[across] - (v[y, x] < 0.25)
            px[x, y] = (red if y // 4 % 2 == 0 else white)[max(0, min(3, tone))]
    return img


def signal_lamp(colours: str) -> Image.Image:
    """Lit glass behind an iron frame with a bar across, brightest a little above the middle."""
    glow, iron = pal(colours), pal("2b2926 3a3733 4a4640")
    v = noise("signal_lamp", "d") * 0.10
    img = clear()
    px = img.load()
    for y in range(N):
        for x in range(N):
            if x in (3, 12) or y in (4, 11) or x < 3 or x > 12:
                px[x, y] = iron[2 if x == 3 or y == 4 else 0 if x == 12 or y == 11 else 1]
            else:
                far = np.hypot((x - 7.5) / 5.2, (y - 7.2) / 4.4)
                px[x, y] = glow[int(np.clip((1.05 - far + v[y % N, x % N]) * len(glow), 0, len(glow) - 1))]
    for y in range(5, 11):
        px[7, y], px[8, y] = blend(px[7, y], hx("3a3733"), 0.72), blend(px[8, y], hx("3a3733"), 0.72)
    return img


def signal_cap() -> Image.Image:
    return spread((noise("signal_cap", "n") + 1) / 2, pal("2b2926 35322e 3f3b36 4a4640"), [0.2, 0.35, 0.3, 0.15])


def tunnel_dark() -> Image.Image:
    """Almost nothing: a dark that is a little bluer in some places than in others."""
    return spread((noise("rail_portal", "d") + 1) / 2, pal("050609 07090d 0a0c12 0d1018"), [0.3, 0.34, 0.24, 0.12])


def ribbon() -> Image.Image:
    """Satin, folded into a cushion as big as a block: it takes the light the way the game's block of gold does, in broad slanting bands, only warmer and softer, and a seam runs round it."""
    gold = pal("cf9a30 dca437 e8b43f f0c24a f6d05a fadd7a fdeba6")
    y, x = np.mgrid[0:N, 0:N]
    fold = np.sin((x + y) * 0.62 + 0.5) * 0.5 + np.sin((x + y) * 0.27 - 0.6 + 0.10 * (x - y)) * 0.75
    v = 3.1 + 1.25 * fold + 0.45 * noise("golden_ribbon_block", "n")
    v += np.where((x + y) < 9, 0.5, 0) - np.where((x + y) > 23, 0.6, 0)
    v = np.clip(np.round(v), 1, 5).astype(int)
    v[0, :], v[:, 0] = 4, 4                                                                   # the edge turned to the light, and the one turned away from it
    v[-1, :], v[:, -1] = 0, 0
    v[0, -1] = v[-1, 0] = 2
    v[1, 1:4] = v[2, 1] = v[3, 1] = 6
    img = clear()
    px = img.load()
    for j in range(N):
        for i in range(N):
            px[i, j] = gold[v[j, i]]
    return img


def sugar_cloud(name: str, colours: list) -> Image.Image:
    """Spun sugar: threads that curl, the same light everywhere, so an island of it has no seams."""
    v = 0.6 * slopes(name, 25, 4.4, 1.5, 0.12, 0.9) + 0.4 * slopes(name + ".b", 115, 4.8, 1.3, 0.1, 0.9)
    v = np.argsort(np.argsort(v, axis=None)).reshape(N, N) / (N * N - 1)
    return spread(v, colours)


def star_bell() -> Image.Image:
    v = slopes("hanging_star_bell", 45, 5.4, 1.6, 0.10, 0.8)
    img = spread(v, pal("d99a34 e8b048 f4c65e fbd97c ffe9a4 fff6d0"), [0.10, 0.20, 0.27, 0.23, 0.14, 0.06])
    px = img.load()
    for i in range(N):
        px[i, 15] = blend(px[i, 15], hx("a8701e"), 0.35)
        px[15, i] = blend(px[15, i], hx("a8701e"), 0.35)
    return img


def icing_vine(tip: bool) -> Image.Image:
    """Sugar lace that has run off a branch and set in threads."""
    img = clear()
    px, n = img.load(), noise("icing_vines", "n")
    white = pal("cfd8e2 dfe6ed edf2f6 fbfdfe")
    for x0, sway, end in ((2, 0.8, 11), (5, 1.1, 15), (8, 0.7, 13), (11, 1.2, 15), (13, 0.8, 9)):
        for y in range(N):
            if tip and y > end:
                break
            x = int(round(x0 + sway * np.sin(y * np.pi / 8 + x0)))
            px[x % N, y] = white[int(np.clip(round(1.7 + n[y, x % N] * 1.4), 0, 3))]
            if y % 8 in (2, 3) and (not tip or y < end - 1):
                px[(x + 1) % N, y] = white[1 if y % 8 == 3 else 2]
            if y % 8 == (5 if x0 % 2 else 0) and not (tip and y > end - 2):
                for i in range(1, 3):
                    px[(x + i) % N, (y + i // 2) % N] = white[2]
    return img


def ribbon_vine() -> Image.Image:
    """An emerald stalk with a gold ribbon wound round it; it joins itself above and below."""
    img = clear()
    px = img.load()
    green, gold = pal("2f7d4e 3f9a61 57b878 86d79a"), pal("b9812a dca63c f4cb62 fff0b0")
    for y in range(N):
        s = np.sin(y * np.pi / 8)
        x = 7.5 + 1.2 * np.sin(y * np.pi / 8 + 1.0)
        for i, c in ((0, 2), (1, 1), (-1, 3)):
            px[int(round(x + i)), y] = green[c]
        r = 7.5 + 4.4 * np.sin(y * np.pi / 8)
        front = np.cos(y * np.pi / 8) > 0
        if front or abs(s) > 0.55:
            for i, c in ((0, 2 if front else 0), (1, 1 if front else 0)):
                px[int(round(r + i)), y] = gold[c]
    for x, y, d in ((4, 5, -1), (11, 13, 1)):                                                      # leaves
        for i, c in enumerate((1, 2, 3)):
            px[x + d * i, y - i // 2] = green[c]
            px[x + d * i, y - i // 2 + 1] = green[max(0, c - 1)]
    return img


# --------------------------------------------------------------------------- liquids
def liquid(name: str, colours: list, alpha: int = 255, streak: float = 0.0, frames: int = 32, size: int = 32) -> tuple[Image.Image, Image.Image]:
    """Something thick that turns over slowly: soft folds that bend round each other. `streak` draws cream into the folds. Joins itself on all sides and in time."""
    rng = _rng(name + ".liquid")

    def field(size: int, down: int):
        waves = []
        # on the spot no direction may win, and nothing be as long as the tile: a pool would show it as rows
        still = [(1, 2), (2, 1), (-1, 2), (-2, 1), (2, 2), (-2, 2), (3, 0), (0, 3), (3, 1), (-1, 3), (1, 3), (-3, 1), (3, 2), (-2, 3), (2, 3), (-3, 2)]
        for k in range(16):
            kx, ky = (int(rng.integers(-3, 4)), int(rng.integers(-2, 3))) if down else still[k]
            if kx == ky == 0 or down and kx * kx + ky * ky < 2:
                kx, ky = 2, 1
            waves.append((kx * size // 16, ky * size // 16 if not down else max(-1, min(1, ky)) * size // 16, int(rng.integers(-2, 3)), rng.uniform(0, 2 * np.pi), rng.uniform(0.5, 1) / np.hypot(kx, ky) if down else rng.uniform(0.8, 1)))
        y, x = np.mgrid[0:size, 0:size]

        def at(t: float) -> np.ndarray:
            out = np.zeros((size, size))
            for kx, ky, w, p, a in waves:
                out += a * np.cos(2 * np.pi * (kx * x + ky * y) / size + p + 2 * np.pi * (w * t - down * ky * t * 2))
            return out
        a0 = at
        return a0

    def sheet(size: int, down: int) -> Image.Image:
        a, b = field(size, down), field(size, down)
        cols = np.array([c[:3] for c in colours], float)
        out = Image.new("RGBA", (size, size * frames))
        first = np.stack([a(f / frames) for f in range(frames)])
        fold = np.stack([b(f / frames) for f in range(frames)])
        rank = np.argsort(np.argsort(first, axis=None)).reshape(first.shape) / (first.size - 1)
        grain = noise(name + ".grain", "h", (size, size)) * 0.05
        for f in range(frames):
            v = np.clip(rank[f] + grain, 0, 1)
            i = np.clip((0.12 + 0.76 * v) * (len(cols) - (2 if streak else 1)), 0, len(cols) - 1).round().astype(int)
            rgb = cols[i]
            if streak:
                line = np.clip(1 - np.abs(fold[f]) / (streak * fold.std()), 0, 1) * (rank[f] > 0.35)
                rgb = rgb + (cols[-1] - rgb) * (line * 0.55)[..., None]
            out.paste(Image.fromarray(np.dstack([np.clip(np.round(rgb), 0, 255), np.full((size, size), alpha)]).astype(np.uint8), "RGBA"), (0, f * size))
        return out
    return sheet(16, 0), sheet(size, 1)


# What runs in the pipes: name -> colours, opacity, share of cream in the folds. The new year makes the same liquid warmer and quicker.
PIPED = {
    "chocolate": ("4a2818 5a331e 6d4128 7f4f32 93603e c99a74", 255, 0.22), "caramel": ("cf7618 e08d25 ec a132 f5b548 fcca68 fff0b4".replace("ec a132", "eca132"), 255, 0.32),
    "berry_syrup": ("cf3f80 dd5590 ea70a4 f38ab7 faa9cb ffe0ec", 255, 0.24), "steam": ("b9c4c8 c9d2d5 d8dfe1 e5eaeb f0f3f4 ffffff", 205, 0.2),
}


def piped(name: str, bright: bool) -> tuple[Image.Image, Image.Image]:
    """Two sheets of 16 pixels: one turns over on the spot (bends, ends), one runs along a straight pipe."""
    if name == "rainbow_nectar":
        still = rainbow()[0]
        a = np.asarray(still).copy()
        run = np.concatenate([np.roll(a[f * 16:f * 16 + 16], f % 16, axis=0) for f in range(32)])
        return tuple(Image.fromarray(lift(x, 1.06 if bright else 0.94), "RGBA") for x in (a, run))
    colours, alpha, streak = PIPED[name]
    still, run = liquid("pipe_" + name, pal(colours), alpha, streak), liquid("pipe_" + name, pal(colours), alpha, streak, size=16)
    return tuple(Image.fromarray(lift(np.asarray(x).copy(), 1.10 if bright else 0.95), "RGBA") for x in (still[0], run[1]))


def lift(a: np.ndarray, by: float) -> np.ndarray:
    a[..., :3] = np.clip(a[..., :3].astype(float) * by, 0, 255).round().astype(np.uint8)
    return a


SHEETS: dict[str, Callable] = {
    "liquid_chocolate": lambda: liquid("liquid_chocolate", pal("5a3422 603926 663e2a 6c432e 734a33 a27a5c"), 255, 0.16),
    "liquid_caramel": lambda: liquid("liquid_caramel", pal("d08128 d5882c dc9134 e39b3d e9a64a f6c878"), 255, 0.16),
    "berry_syrup": lambda: liquid("berry_syrup", pal("c93e78 d64f86 e26496 ec7ba7 f596ba fcc4d8"), 205, 0.2),
    "rainbow_nectar": lambda: rainbow(),
    "peppermint_spring_water": lambda: liquid("peppermint_spring_water", pal("56bfab 5fc7b3 6bcfbc 79d6c5 88decf bdeee3"), 175, 0.14),
    "pink_lemonade": lambda: liquid("pink_lemonade", pal("dd9aa8 e3a6b0 e9b3ba eec0c4 f2cdce fae6e2"), 165, 0.14),
    "white_chocolate": lambda: liquid("white_chocolate", pal("dccbaa e4d5b7 ebdec4 f1e7d1 f6eede fffaf0"), 255, 0.15),
}


def rainbow() -> tuple[Image.Image, Image.Image]:
    """Aurora in a bottle: bands of pastel light that drift through one another."""
    def sheet(size: int) -> Image.Image:
        out, y0, x0 = Image.new("RGBA", (size, size * 32)), *np.mgrid[0:size, 0:size]
        for f in range(32):
            t = f / 32
            h = (x0 + y0) / size + t + 0.10 * np.sin(2 * np.pi * (x0 / size * 2 - t)) + 0.06 * np.sin(2 * np.pi * (y0 / size * 2 + t * 2))
            rgb = 0.5 + 0.5 * np.cos(2 * np.pi * (h[..., None] + np.array([0.0, 0.36, 0.66])))
            rgb = 0.58 + 0.38 * rgb + 0.05 * noise("rainbow", "d", (size, size))[..., None]
            out.paste(Image.fromarray(np.dstack([np.clip(rgb * 255, 0, 255), np.full((size, size), 235)]).astype(np.uint8), "RGBA"), (0, f * size))
        return out
    return sheet(16), sheet(32)


# --------------------------------------------------------------------------- small things on the ground
def pebble() -> Image.Image:
    return spread(slopes("chocolate_pebbles", 30, 5, 1.4, 0.12), pal("4b2c1c 5d3a26 704a33 835a40 9a7053"))


def river_frost(sides: str) -> Image.Image:
    """Frost on dark water: a thin milky skin with longer needles in it, thickest at the bank, that frays towards the open sides (north, east, south, west)."""
    y, x = np.mgrid[0:N, 0:N]
    away = np.full((N, N), 99.0)
    for side, d in zip(sides, (y, N - 1 - x, N - 1 - y, x)):
        if side == "1":
            away = np.minimum(away, d)
    cloud, needle = noise("river_frost", "d"), noise("river_frost.b", "n")
    needles = slopes("river_frost.c", 28, 4, 3.0, 0.16)
    v = np.clip(0.52 + 0.22 * cloud + 0.10 * needle + 0.16 * (needles - 0.5), 0, 0.999)
    img = spread(v, pal("c9d8de d5e1e5 dfe8eb e8eff0 f1f5f5"))
    a = 0.60 + 0.16 * cloud + 0.10 * (needles - 0.5)
    fray = away - 2.6 - 2.4 * cloud - 1.3 * needle                                                 # below nothing is open river
    a = np.where(fray < 0, 0, a * np.clip(0.45 + fray * 0.16, 0, 1))
    px = np.asarray(img).copy()
    px[..., 3] = np.clip(np.round(a * 255 / 12) * 12, 0, 230).astype(np.uint8)
    return Image.fromarray(px, "RGBA").copy()


def mug_side() -> Image.Image:
    """Red glaze with a knitted band of cream, dark at the foot."""
    img = spread((noise("cocoa_mug", "d") + 1) / 2 * 0.6 + np.linspace(0.4, 0, N)[:, None], pal("8c2a30 9f3338 b03f45 bf5055"))
    px = img.load()
    for x in range(N):
        px[x, 12 + x % 2] = hx("e8dccd")
        px[x, 13 - x % 2] = blend(px[x, 13 - x % 2], hx("d9b8ac"), 0.5)
    return img


def mug_top(full: bool) -> Image.Image:
    v = (noise("cocoa_mug_top", "d") + 1) / 2
    img = spread(v, pal("5a3320 6b3f28 7c4d33") if full else pal("5f1c21 6d2328 7a2b30"))
    if full:
        px = img.load()
        for x, y in ((6, 7), (7, 7), (6, 8), (7, 8), (9, 9), (9, 6)):
            px[x, y] = hx("f3ebe4") if x < 9 else hx("e6d8cd")
    return img


def crocus() -> Image.Image:
    """Three cups of gold that opened in the snow, one of them still half shut."""
    img = clear()
    px = img.load()
    leaf, gold = pal("4f7d4c 6c9a5c 8fb978"), pal("c98a1c e3a92e f4c64c fde08a fff6cf")
    for foot, high, lean, wide in ((4, 6, -0.18, 1), (8, 9, 0.05, 2), (12, 5, 0.2, 1)):
        for i in range(high):
            px[min(15, max(0, round(foot + lean * i))), 15 - i] = leaf[min(2, i // 2)]
        x, y = round(foot + lean * high), 15 - high
        for dy in range(4 if wide == 2 else 3):
            for dx in range(-wide, wide + 1):
                if dy == 0 and (dx + wide) % 2:
                    continue
                if abs(dx) == wide and dy == (3 if wide == 2 else 2):
                    continue
                if 0 <= x + dx < N:
                    px[x + dx, y + dy - 2] = gold[4 if dx == 0 and dy == 1 else 3 if dy == 0 else 2 if dx <= 0 else 1 if dy < 3 else 0]
        for i in (1, 3):
            for d in (-1, 1):
                if 0 <= foot + d * (1 + i // 3) < N:
                    px[foot + d * (1 + i // 3), 15 - i + (0 if i == 1 else 1)] = leaf[1]
    return img


def crystal_tuft() -> Image.Image:
    from sweet_items import cluster
    return cluster(pal("5e9fc4 86bfdb a9d7ea c6e7f3 e0f4fa ffffff"))


TUNNEL = {"cyan": "2e8ea6 4bb4c6 79d3dc a5e8ea cbf6f4 ffffff", "violet": "6a4aa6 8a68c4 ab8cdc c8b0ec e2d3f8 ffffff", "gold": "b98526 d6a53c ecc260 f7da90 fdebbd ffffff"}


def tunnel_crystal(hue: str) -> Image.Image:
    from sweet_items import cluster
    return cluster(pal(TUNNEL[hue]))


BLOCKS: dict[str, Callable[[], Image.Image]] = {
    "mint_sugar_grass": mint_top, "mint_sugar_grass_side": mint_overhang,
    "mint_tuft": lambda: tuft("mint_tuft", pal("587f6c 6e9480 88ac97 adc9b9"), 7), "sugar_berry_tuft": lambda: tuft("sugar_berry_tuft", pal("6fa98e 8cc0a5 b3d9c4 dff0e6"), 6, "d8506a", 11),
    "marshmallow_block": lambda: pillow("marshmallow", pal("e6dfe0 eee8e8 f4f0ef f9f6f5 fefdfc")), "pink_marshmallow_block": lambda: pillow("pink_marshmallow", pal("e3bdc7 eac9d1 f0d5db f5e0e4 faeaed")),
    "toasted_marshmallow_block": lambda: pillow("toasted_marshmallow", *TOAST), "toasted_marshmallow_block_top": lambda: pillow("toasted_marshmallow_top", *TOAST, True),
    "graham_wafer_stone": graham, "dark_chocolate_log": dark_bark, "dark_chocolate_log_top": lambda: rings("dark_chocolate_log_top", "3a2419", "5b3a2a", "8a614a"),
    "dark_chocolate_planks": lambda: boards("dark_chocolate_planks", "4d3022", "6e4a37", "2c1a12"),
    "cocoa_pine_leaves": lambda: needles("cocoa_pine_leaves", pal("38241a 4c3325 624434 7d5b47"), 40), "star_blossom_leaves": lambda: star_blossom(False), "star_blossom_leaves_glow": lambda: star_blossom(True),
    "dark_fudge_terracotta": lambda: stratum("dark_fudge_terracotta", "4a2c20", "65402f"), "milk_chocolate_stone": lambda: stratum("milk_chocolate_stone", "7a4c33", "966448"),
    "butterscotch_band_block": lambda: stratum("butterscotch_band_block", "c07f2e", "dba04a"), "white_chocolate_strata": lambda: stratum("white_chocolate_strata", "dbcaa8", "f0e4ca"),
    "toasted_almond_rock": almond, "golden_truffle_ore": truffle_ore,
    **{f"{t}_rock_candy": (lambda t=t: rock_candy(t)) for t in ROCK_CANDY},
    "peppermint_stone": peppermint, "geyser_vent_block_top": vent_top,
    "copper_pipe_joint": joint, "copper_pump_joint": pump, "steam_exhaust_vent": exhaust, "steam_exhaust_vent_top": exhaust_top, "pipe_rime": rime, "copper_band": band, "glass_fluid_pipe": lambda: pipe_glass(False),
    "striped_rail_signal_mast": signal_mast, "striped_rail_signal_amber": lambda: signal_lamp("8f4a12 b8691c dc9130 f3b850 fbd98a fff1c4"), "striped_rail_signal_green": lambda: signal_lamp("1b5a35 27814a 3daa63 66cb84 9fe4ad d8f7d8"),
    "striped_rail_signal_cap": signal_cap, "rail_portal": tunnel_dark,
    "trestle_spruce_beam": beam, "trestle_spruce_beam_top": beam_end, "chocolate_pebbles": pebble, **{f"river_frost_{k}": (lambda s=s: river_frost(s)) for k, s in enumerate(("0000", "1000", "1100", "1010", "1110", "1111"))}, "golden_snow_crocus": crocus, "frost_crystal_tuft": crystal_tuft,
    **{f"aurora_tunnel_crystal_{hue}": (lambda hue=hue: tunnel_crystal(hue)) for hue in TUNNEL}, "golden_ribbon_block": ribbon, "ribbon_vine": ribbon_vine, "icing_vines_end": lambda: icing_vine(True), "icing_vines": lambda: icing_vine(False),
    "cotton_candy_cloud_pink": lambda: sugar_cloud("cotton_candy_pink", pal("e9b3c8 efc0d2 f4cddb f8dae5 fce8ef")), "cotton_candy_cloud_cyan": lambda: sugar_cloud("cotton_candy_cyan", pal("a4d9e2 b3e1e8 c3e9ee d3f0f4 e4f7f9")),
    "hanging_star_bell": star_bell, "cocoa_mug": mug_side, "cocoa_mug_full": lambda: mug_top(True), "cocoa_mug_empty": lambda: mug_top(False),
}


def draw(blocks: dict, save: Callable, out: str, jar: str) -> None:
    """Called by gen_textures.py."""
    import sweet_items
    import ornaments
    import works
    for name, how in (BLOCKS | works.BLOCKS | ornaments.BLOCKS).items():
        blocks[name] = how()
    for name, ramp_ in sweet_items.CLUSTERS.items():
        blocks[name] = sweet_items.cluster(ramp_)

    def moving(name: str, img: Image.Image, ticks: int) -> None:
        path = os.path.join(out, "block", name + ".png")
        img.save(path)
        with open(path + ".mcmeta", "w", encoding="utf-8", newline="\n") as f:
            json.dump({"animation": {"frametime": ticks}}, f, indent=2)
            f.write("\n")
    moving("sweet_belt", works.belt(), 2)
    pace = {"liquid_chocolate": (4, 2), "liquid_caramel": (5, 3), "white_chocolate": (4, 2)}
    for name, how in SHEETS.items():
        for kind, img, ticks in zip(("still", "flow"), how(), pace.get(name, (3, 1))):
            moving(f"{name}_{kind}", img, ticks)
    for name in (*PIPED, "rainbow_nectar"):
        for bright in (False, True):
            for kind, img in zip(("", "_run"), piped(name, bright)):
                moving(f"pipe_{name}{kind}{'_bright' if bright else ''}", img, 2 if bright else 5)
    with zipfile.ZipFile(jar) as z:
        for name, img in sweet_items.items(z).items():
            save(img, "item", name)


def main(out: str, part: str = "") -> None:
    shown = [(n, f()) for n, f in BLOCKS.items() if part in n] + [(n, f()[0].crop((0, 0, 16, 16))) for n, f in SHEETS.items() if part in n]
    z, cols = 3, 9
    cell = N * 3 * z
    sheet = Image.new("RGB", (cols * (cell + 8), -(-len(shown) // cols) * (cell + 22)), (96, 104, 112))
    pen = ImageDraw.Draw(sheet)
    for k, (name, img) in enumerate(shown):
        x, y = k % cols * (cell + 8), k // cols * (cell + 22)
        tile = Image.new("RGBA", (N * 3, N * 3), (120, 140, 160, 255))
        plant = (np.asarray(img)[..., 3] == 0).mean() > 0.3
        for i in range(3):
            for j in range(3):
                if not plant or i == 1:
                    tile.alpha_composite(img, (i * N, j * N)) if not plant or j == 1 or "vine" in name else None
        sheet.paste(tile.convert("RGB").resize((cell, cell), Image.NEAREST), (x, y))
        pen.text((x + 2, y + cell + 4), name[:26], fill=(255, 255, 255))
    sheet.save(out)
    print(len(shown), "textures")


if __name__ == "__main__":
    main(*sys.argv[1:])
