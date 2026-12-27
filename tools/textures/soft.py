"""How the game's own artists paint a surface, as a set of brushes.

Measured on their textures (see check_soft.py): no area of one flat colour, tones that lie close together, joints a little darker than the stone and never black,
moss and snow that keep the light and shade of what they grow on. Every brush here works on a sheet that joins itself on all sides.
"""
from __future__ import annotations

import random

import numpy as np
from PIL import Image

N = 16


def hx(h: str, a: int = 255):
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def pal(text: str, a: int = 255) -> list:
    return [hx(c, a) for c in text.split()]


def _rng(name: str) -> np.random.Generator:
    return np.random.default_rng(random.Random("frostbound::soft::" + name).getrandbits(63))


def noise(name: str, run: str = "h", size: tuple[int, int] = (N, N)) -> np.ndarray:
    """Even noise from -1 to 1 in small clumps that lean one way: h along the courses, v down the grain, d both, n single pixels. It has no light or dark side."""
    w = _rng(name).standard_normal(size)
    if run in "hd":
        w = w + 0.75 * np.roll(w, 1, 1) + (0.35 * np.roll(w, 2, 1) if run == "h" else 0)
    if run in "vd":
        w = w + 0.75 * np.roll(w, 1, 0) + (0.55 * np.roll(w, 2, 0) + 0.4 * np.roll(w, 3, 0) if run == "v" else 0)
    big = sum(np.roll(np.roll(w, a, 0), b, 1) for a in range(-3, 4) for b in range(-3, 4)) / 49      # take out what would show as a blotch in a field of blocks
    w = w - big
    order = np.argsort(np.argsort(w, axis=None)).reshape(size)
    return order / (order.size - 1) * 2 - 1


def tones(value: np.ndarray, ramp: list) -> Image.Image:
    """Values 0..1 to the colours of a ramp, dark to light."""
    pal = np.array([c[:3] for c in ramp], dtype=np.uint8)
    i = np.clip(np.round(value * (len(ramp) - 1)), 0, len(ramp) - 1).astype(int)
    return Image.fromarray(np.dstack([pal[i], np.full(i.shape, 255, np.uint8)]), "RGBA").copy()


def ramp(dark, light, n: int = 5, turn: float = 0.05) -> list:
    """Colours from dark to light. The dark end leans a little to violet and the light one to yellow, as daylight does."""
    a, b = np.array(dark[:3], float), np.array(light[:3], float)
    out = []
    for i in range(n):
        t = i / (n - 1)
        c = a + (b - a) * t
        lean = (t - 0.5) * 2 * turn * c.mean()
        c = c + np.array([0.35, 0.45, -0.8]) * lean
        out.append(tuple(int(v) for v in np.clip(np.round(c), 0, 255)) + (255,))
    return out


def courses(name: str, face: list, joint: list, rows: list[tuple[int, int, list[int]]], rough: float = 0.85, bevel: float = 1.0) -> tuple[Image.Image, np.ndarray]:
    """Dressed stone. `rows` are (first line, height with its joint, columns where an upright joint stands). Each stone is lit from above on the left, dim along its
    foot, and mottled in between; the joint has two tones. Returns the picture and the tone index of every pixel (-1 in a joint)."""
    mottle, fine = noise(name + ".mottle", "h"), noise(name + ".joint", "h")
    px = np.zeros((N, N, 3), np.uint8)
    index = np.full((N, N), -1)
    top = len(face) - 1
    pal, seam = np.array([c[:3] for c in face], np.uint8), np.array([c[:3] for c in joint], np.uint8)
    for y0, high, cols in rows:
        for y in range(y0, y0 + high):
            for x in range(N):
                yy = y % N
                if y == y0 + high - 1 or x in cols:
                    px[yy, x] = seam[1 if fine[yy, x] > 0.1 and x not in cols else 0]
                    continue
                left, right = (x - 1) % N in cols, (x + 1) % N in cols
                v = top * 0.56 - (y - y0) / max(1, high - 2) * 0.9 * bevel + mottle[yy, x] * rough * 1.25
                if y == y0:
                    v = top - 0.1 - (0.9 if mottle[yy, x] < -0.55 else 0) - (0 if bevel >= 1 else top * 0.3 * (1 - bevel))
                elif left:
                    v = max(v, top - 0.6 - (y - y0) * 0.35) if bevel > 0.5 else v + 0.6
                elif y == y0 + high - 2:
                    v = 0.2 + (0.6 if mottle[yy, x] > 0.5 else 0)
                elif right:
                    v -= 0.8
                index[yy, x] = int(np.clip(round(v), 0, top))
                px[yy, x] = pal[index[yy, x]]
    return Image.fromarray(np.dstack([px, np.full((N, N), 255, np.uint8)]), "RGBA").copy(), index


def overgrow(img: Image.Image, name: str, green: list, amount: float, near=None, keep: float = 0.0) -> Image.Image:
    """Moss, rime or snow that keeps the light and shade of what it lies on: it changes the colour and hardly the brightness, and its rim frays pixel by pixel.
    `near` weighs where it takes hold (0..1 per pixel); `amount` is the share of the face it covers; `keep` mixes the ground back in."""
    a = np.asarray(img.convert("RGBA")).astype(float)
    lum = a[..., :3] @ np.array([0.3, 0.59, 0.11])
    clump = noise(name + ".clump", "d") * 0.55
    seeds = _rng(name).random((N, N))
    blob = sum(np.roll(np.roll(seeds, p, 0), q, 1) * w for p, q, w in ((0, 0, 1), (0, 1, .8), (1, 0, .8), (0, -1, .8), (-1, 0, .8), (1, 1, .5), (-1, 1, .5), (0, 2, .5), (0, -2, .5)))
    blob = (np.argsort(np.argsort(blob, axis=None)).reshape(N, N) / (N * N - 1)) * 2 - 1
    hold = blob * 0.9 + clump + (0 if near is None else np.asarray(near) * 1.5)
    edge = np.quantile(hold, 1 - amount)
    pal = np.array([c[:3] for c in green], float)
    pl = pal @ np.array([0.3, 0.59, 0.11])
    wish = np.clip((lum - np.percentile(lum, 4)) / (np.ptp(np.percentile(lum, [4, 96])) + 1e-6), 0, 1)
    out = a.copy()
    for y in range(N):
        for x in range(N):
            d = hold[y, x] - edge
            if d < 0:
                continue
            i = int(np.clip(round(wish[y, x] * (len(pal) - 1)), 0, len(pal) - 1))
            c = pal[i]
            t = (0.55 if d < 0.10 else 1.0) * (1 - keep)
            out[y, x, :3] = a[y, x, :3] * (1 - t) + c * t
    del pl
    return Image.fromarray(np.clip(np.round(out), 0, 255).astype(np.uint8), "RGBA").copy()


def soften(img: Image.Image, name: str, grain: float = 3.0, feather: float = 0.16, run: str = "h", wrap: bool = True, count: int = 0) -> Image.Image:
    """Takes the poster look out of a finished picture: flat areas are broken into three to five close tones, and across a hard edge the two sides lean towards each other.
    `grain` is the size of the tones in L*; what is lively already is left alone."""
    a = np.asarray(img.convert("RGBA")).astype(float)
    h, w = a.shape[:2]
    rgb, solid = a[..., :3], a[..., 3] > 0
    if not solid.any():
        return img
    shift = (lambda m, p, q: np.roll(np.roll(m, p, 0), q, 1)) if wrap else (lambda m, p, q: _slide(m, p, q))
    same, lean, count_ = np.zeros((h, w)), np.zeros_like(rgb), np.zeros((h, w))
    for p in (-1, 0, 1):
        for q in (-1, 0, 1):
            if not (p or q):
                continue
            other, there = shift(rgb, p, q), shift(solid, p, q)
            d = np.sqrt((((rgb - other) * np.array([0.55, 0.77, 0.33])) ** 2).sum(-1))
            same += np.where(there, np.clip(1 - d / 9, 0, 1), 0.5)
            if not (p and q):
                ok = there & solid
                lean += np.where(ok[..., None], other - rgb, 0)
                count_ += ok
    rgb = rgb + feather * lean / np.maximum(count_, 1)[..., None]
    n = noise(name, run, (h, w))
    level = np.select([n < -0.80, n < -0.34, n < 0.34, n < 0.80], [-2, -1, 0, 1], 2)
    lum = rgb @ np.array([0.3, 0.59, 0.11])
    # a step of one L* is about 2.5 grey levels in the middle and more in the dark; keep it in proportion to the light there is
    unit = (6 + lum * 0.022 * 1.0) * 0 + np.clip(1.4 + lum * 0.008, 1.4, 3.2)
    room = np.where((level > 0) & (lum > 236), 0.35, 1.0)
    delta = level * grain * 0.5 * unit * np.clip(same / 8, 0, 1) * room
    rgb = rgb + delta[..., None] * np.array([1.0, 1.0, 0.86]) + np.where(delta < 0, -delta, 0)[..., None] * np.array([0, 0.0, 0.10])
    out = np.dstack([np.clip(np.round(rgb), 0, 255), a[..., 3]]).astype(np.uint8)
    pic = Image.fromarray(out, "RGBA").copy()
    if count and (a[..., 3] == 255).all():
        pic = pic.convert("RGB").quantize(count, method=Image.Quantize.MEDIANCUT, dither=Image.Dither.NONE).convert("RGBA")
    return pic


def _slide(m: np.ndarray, p: int, q: int) -> np.ndarray:
    """Like roll, but the border repeats: for a tile that is only a piece of a larger picture."""
    y, x = np.clip(np.arange(m.shape[0]) - p, 0, m.shape[0] - 1), np.clip(np.arange(m.shape[1]) - q, 0, m.shape[1] - 1)
    return m[np.ix_(y, x)] if m.ndim == 2 else m[y][:, x]


def slopes(name: str, angle: float = 45, wave: float = 5.0, stretch: float = 2.6, rough: float = 0.10, loose: float = 0.45) -> np.ndarray:
    """A sheet of small slopes that catch the light, as in the game's ice, copper and basalt: soft bands `wave` pixels apart that run at `angle` (45 is up to the right,
    0 along the courses, 90 down) and are `stretch` times as long as they are wide. `loose` lets them
    break up and wander; under 0.4 they look like cord. Evenly spread from 0 to 1, joins itself, and has no blotch larger than a band."""
    rng = _rng(name + ".slopes")
    a = np.deg2rad(angle)
    dx, dy = np.cos(a), -np.sin(a)                                        # along the band; y runs down
    y, x = np.mgrid[0:N, 0:N]
    out = np.zeros((N, N))
    for kx in range(-7, 8):
        for ky in range(0, 8):
            if (ky == 0 and kx <= 0) or kx * kx + ky * ky < 4:
                continue
            along, across = abs(kx * dx + ky * dy), abs(-kx * dy + ky * dx)
            k = 16 / wave
            w = np.exp(-((across - k) / (loose * k)) ** 2) * np.exp(-(along * stretch / (0.95 * k)) ** 2) + 0.12 * loose * np.exp(-((np.hypot(kx, ky) - 1.7 * k) / k) ** 2)
            out += w * rng.uniform(0.6, 1.4) * np.cos(2 * np.pi * (kx * x + ky * y) / N + rng.uniform(0, 2 * np.pi))
    out = out / out.std() + rough * rng.standard_normal((N, N)) * 2
    return np.argsort(np.argsort(out, axis=None)).reshape(N, N) / (N * N - 1)


def spread(value: np.ndarray, colours: list, shares: list[float] | None = None) -> Image.Image:
    """Lays colours, dark to light, over an even field. `shares` says how much of the face each takes; without it the middle ones take most."""
    n = len(colours)
    shares = shares or [np.exp(-((i - (n - 1) * 0.45) / (n * 0.33)) ** 2) for i in range(n)]
    edges = np.cumsum(shares) / sum(shares)
    pal = np.array([c for c in colours], dtype=np.uint8)
    return Image.fromarray(pal[np.searchsorted(edges, np.clip(value, 0, 1 - 1e-9), side="right").clip(0, n - 1)], "RGBA").copy()


def dust(img: Image.Image, name: str, light: list, amount: float, near=None) -> Image.Image:
    """Snow that lies thin: at its rim the ground shows through, only its heart is white. `light` runs from the first breath of rime to clean snow."""
    a = np.asarray(img.convert("RGBA")).astype(float)
    hold = slopes(name + ".drift", 8, 5.5, 1.5, 0.12) + (0 if near is None else np.asarray(near)) + 0.10 * noise(name + ".flake", "n")
    d = (hold - np.quantile(hold, 1 - amount)) / (np.ptp(hold) + 1e-9)
    pal = np.array([c[:3] for c in light], float)
    out = a.copy()
    far = d.max() + 1e-9
    for y in range(N):
        for x in range(N):
            if d[y, x] > 0:
                t = d[y, x] / far
                i = min(len(pal) - 1, int(t * len(pal) * 1.15))
                out[y, x, :3] = a[y, x, :3] * (0.45 if i == 0 else 0.15 if i == 1 else 0) + pal[i] * (0.55 if i == 0 else 0.85 if i == 1 else 1)
    return Image.fromarray(np.clip(np.round(out), 0, 255).astype(np.uint8), "RGBA").copy()


def plate(name: str, colours: list, frame: bool = True, angle: float = 45, wave: float = 6.0) -> Image.Image:
    """A sheet of metal: slopes that fall from the upper left to the lower right, a lit edge above and on the left, a dim one below and on the right."""
    v = slopes(name, angle, wave, 2.4, 0.06)
    y, x = np.mgrid[0:N, 0:N]
    v = np.clip(v * 0.72 + 0.28 * (1 - (x + y) / 30), 0, 1)
    v = np.argsort(np.argsort(v, axis=None)).reshape(N, N) / (N * N - 1)
    top = len(colours) - 1
    img = spread(v, colours[1:top], None)
    if frame:
        px = img.load()
        f = noise(name + ".rim", "d")
        for i in range(N):
            px[i, 0] = colours[top - (f[0, i] < -0.2)]
            px[0, i] = colours[top - (f[i, 0] < 0.1)]
        for i in range(N):
            px[i, N - 1] = colours[0 if f[N - 1, i] < 0.2 else 1]
            px[N - 1, i] = colours[0 if f[i, N - 1] < 0.2 else 1]
        px[N - 1, 0] = colours[2]
        px[0, N - 1] = colours[2]
    return img
