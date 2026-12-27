"""The two compasses of the mod, built like the game's own: a round case seen from above and in front, with its lit lower wall, and a dial that lies flat in it.
Frame 0 points straight ahead, the others follow clockwise. Used by tale_textures_10_12.py (astrolabe) and tools/realm/generate.py (North Star)."""
from __future__ import annotations

import math

from PIL import Image

from surfaces import pal

FRAMES = 32
# a..f the metal from dark to light, n the dial
CASE = [
    "....bbeeddcb....",
    "..bbennnnnndbb..",
    ".bennnnnnnnnndb.",
    ".bnnnnnnnnnnnnb.",
    "bennnnnnnnnnnnda",
    "bfnnnnnnnnnnnnca",
    "bfennnnnnnnnndca",
    "bdffennnnnnedcba",
    ".bdeffeeeeeddca.",
    ".abdeeeddeddcba.",
    "..aabddeddcbaa..",
    "....aaaaaaaa....",
]
RING = [".......bb.......", "......bfdb......", "......ba.b......", "......bdca......"]
PIN = (8, 8)


def case(crown: list[str], metal: str, dial: str) -> Image.Image:
    tones = dict(zip("abcdefn", pal(metal + " " + dial)))
    img = Image.new("RGBA", (16, 16))
    for y, row in enumerate(crown + CASE):
        for x, ch in enumerate(row):
            if ch in tones:
                img.putpixel((x, y), tones[ch])
    return img


def dots(img: Image.Image, spots: str) -> None:
    """Single pixels, written as x,y,color."""
    for x, y, c in (s.split(",") for s in spots.split()):
        img.putpixel((int(x), int(y)), pal(c)[0])


def needle(img: Image.Image, k: int, head: str, tip: str, tail: str, pin: str) -> None:
    """One pixel wide. The dial is seen at a slant, so what points ahead or back is shorter than what points aside."""
    turn = k * math.tau / FRAMES
    for wide, high, colors in ((-3, -2, pal(tail)), (5, 3, pal(" ".join([head] * 4 + [tip])))):
        dx, dy = math.sin(turn) * wide, -math.cos(turn) * high
        n = max(1, round(max(abs(dx), abs(dy))))
        for i in range(1, n + 1):
            img.putpixel((round(PIN[0] + dx * i / n), round(PIN[1] + dy * i / n)), colors[min(len(colors), i) - 1])
    img.putpixel(PIN, pal(pin)[0])


def astrolabe(k: int) -> Image.Image:
    """Brass, with a ring to hang it by, and the rule turns over a small night sky."""
    img = case(RING, "3f2a10 6b4a1c 97702f bb9142 d6b15a f0d790", "222b52")
    dots(img, "4,6,5f70aa 11,6,8c9bd0 3,9,46548c 12,9,5f70aa 7,5,46548c 6,11,46548c")
    needle(img, k, "e9cd86", "f8efcc", "9a783c 7a5c30", "d6b15a")
    return img


def north_star(k: int) -> Image.Image:
    """Pale gold with a star of aurora metal at its head and a band of the same let into its foot."""
    img = case(["." * 16] * 4, "3a3524 6a5a34 978252 bba672 d8c795 f3e9c6", "22333f")
    dots(img, "7,2,f3e9c6 8,2,bba672 6,3,86cfc0 7,3,f3e9c6 8,3,a8e6d8 9,3,3f8a86 7,4,86cfc0 8,4,3f8a86 5,13,3f8a86 6,13,86cfc0 7,13,a8e6d8 8,13,86cfc0 9,13,86cfc0 10,13,3f8a86")
    needle(img, k, "86cfc0", "a8e6d8", "8577b4 665a94", "f3e9c6")
    return img
