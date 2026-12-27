"""Frost on the edges of the screen: small hard crystals the way the game draws its own in powder snow, one pixel wide, four steps of see-through, no blur.

A crystal is a stem in one of eight directions with needles at 45 degrees; it stops before it would touch the next one, so the glass between them stays clear.
"""
from __future__ import annotations

from random import Random

from PIL import Image

WAYS = [(1, 0), (1, 1), (0, 1), (-1, 1), (-1, 0), (-1, -1), (0, -1), (1, -1)]
STAR = ((0, -3), (0, -2), (0, 2), (0, 3), (-3, 0), (-2, 0), (2, 0), (3, 0), (-1, -1), (1, -1), (-1, 1), (1, 1), (-2, -2), (2, -2), (-2, 2), (2, 2))
CROSS = ((0, -1), (0, 1), (-1, 0), (1, 0))


class Pane:
    """What grows on one screen. Tones count from 1 (barely there) to 4 (the stem of a crystal)."""

    def __init__(self, width: int, height: int, seed: str):
        self.width, self.height, self.rng = width, height, Random(seed)
        self.tone: dict[tuple[int, int], int] = {}

    def inside(self, x: int, y: int) -> bool:
        return 0 <= x < self.width and 0 <= y < self.height

    def edge(self, x: int, y: int) -> int:
        return min(x, y, self.width - 1 - x, self.height - 1 - y)

    def corner(self, x: int, y: int) -> float:
        """0 in the corners, 1 in the middle of the upper and lower edge."""
        return min(1.0, (min(x, self.width - 1 - x) + min(y, self.height - 1 - y)) / (self.width / 2))

    def grow(self, x: int, y: int, way: int, length: int, needles: int, own: set | None = None) -> None:
        own = set() if own is None else own
        dx, dy = WAYS[way % 8]
        side, next_needle = self.rng.randrange(2), self.rng.choice((2, 3))
        for step in range(length):
            if not self.inside(x, y) or any((x + a, y + b) in self.tone and (x + a, y + b) not in own for a in (-1, 0, 1) for b in (-1, 0, 1)):
                return
            left = 1 - step / length
            self.tone[x, y] = (4 if left > 0.35 else 3) if needles else (3 if left > 0.5 else 2)
            own.add((x, y))
            if needles and step == next_needle:
                next_needle += self.rng.choice((3, 3, 4))
                reach = max(1, round(length * 0.42 * left + self.rng.choice((0, 0, 1))))
                for turn in (1, -1) if side else (-1, 1):
                    a, b = WAYS[(way + turn) % 8]
                    if self.rng.random() < 0.92:
                        self.grow(x + a, y + b, way + turn, reach, needles - 1 if reach > 8 else 0, own)
            x, y = x + dx, y + dy

    def crystals(self, reach, gap: int) -> None:
        """Crystals from every edge inward, the longest first; `reach` says how far they get at a place."""
        starts = [(x, y, way) for x in range(self.width) for y, way in ((0, 2), (self.height - 1, 6))] + [(x, y, way) for y in range(self.height) for x, way in ((0, 0), (self.width - 1, 4))]
        self.rng.shuffle(starts)
        for size in (1.0, 0.7, 0.45):
            for x, y, way in starts[:: max(1, round(gap * size))]:
                length = round(reach(self.corner(x, y)) * size * self.rng.uniform(0.7, 1.2))
                if length > 3 and self.rng.random() < length / 14 and (x, y) not in self.tone:
                    self.grow(x, y, way + self.rng.choice((-1, 0, 0, 1)), length, 2)

    def flakes(self, reach, count: int) -> None:
        """Single flakes and specks where the crystals end."""
        for i in range(count * 60):
            if count == 0:
                return
            x, y = self.rng.randrange(self.width), self.rng.randrange(self.height)
            limit = reach(self.corner(x, y))
            if not limit * 0.7 < self.edge(x, y) < limit * 1.35 + 3:
                continue
            shape = self.rng.choice((STAR, STAR, CROSS, (), (), ()))
            room = 5 if shape is STAR else 3
            if any((x + a, y + b) in self.tone for a in range(-room, room + 1) for b in range(-room, room + 1)):
                continue
            count -= 1
            for a, b in shape:
                self.tone[x + a, y + b] = 3 if abs(a) + abs(b) < 3 else 2
            self.tone[x, y] = 4 if shape else 2

    def rime(self, depth, tone: int = 1) -> None:
        """A thin skin of ice on the glass between the crystals, close to the edge."""
        grown = set(self.tone)
        for x in range(self.width):
            for y in range(self.height):
                if (x, y) not in grown and self.edge(x, y) < depth(self.corner(x, y)):
                    near = sum((x + a, y + b) in grown for a in (-1, 0, 1) for b in (-1, 0, 1))
                    if near or self.edge(x, y) < depth(self.corner(x, y)) * 0.4:
                        self.tone[x, y] = tone

    def image(self, colors: str, alphas: tuple[int, ...], tall: int = 1) -> Image.Image:
        """`tall` 2 draws every row twice: a square picture that is stretched over a wide screen gets square pixels that way (the game does the same)."""
        ink = [(*bytes.fromhex(color), alpha) for color, alpha in zip(colors.split(), alphas, strict=True)]
        image = Image.new("RGBA", (self.width, self.height))
        for (x, y), tone in self.tone.items():
            if self.inside(x, y):
                image.putpixel((x, y), ink[tone - 1])
        return image.resize((self.width, self.height * tall), Image.NEAREST)


def vignette() -> Image.Image:
    """Cold and blizzards: crystals in the corners, a low fringe along the edges."""
    pane = Pane(256, 128, "frost vignette")

    def reach(corner):
        return 5 + 36 * max(0.0, 1 - corner / 0.62) ** 1.2

    pane.crystals(reach, 7)
    pane.flakes(reach, 34)
    pane.rime(lambda corner: 2 + 16 * max(0.0, 1 - corner / 0.5))
    return pane.image("8fc4d6 a9d6e2 c2e4ec e6f6fa", (90, 165, 215, 245), tall=2)


def flash_freeze() -> Image.Image:
    """Frozen solid by an Ice Blaze: the crystals come in from every edge, bluer and much closer (concept 3)."""
    pane = Pane(256, 144, "flash freeze")

    def reach(corner):
        return 15 + 33 * max(0.0, 1 - corner / 0.8) ** 1.2

    pane.crystals(reach, 7)
    pane.flakes(reach, 36)
    pane.rime(lambda corner: 9 + 26 * max(0.0, 1 - corner / 0.6))
    return pane.image("74a3c6 95c6dc b9dfea e2f3fb", (105, 160, 200, 225))
