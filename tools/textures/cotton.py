"""The Cotton Candy Orchard: spun sugar, paper stems, floss and what is made of them. Loaded by gen_textures.py.

Spun sugar is wool's cousin, so it starts from the same thing: short soft threads one above the other. Only these are longer, they wander up and down, and light falls through them.
"""
from __future__ import annotations

import io
import math
import os
import zipfile

import numpy as np
from PIL import Image

import soft
from surfaces import pal

N = 16
CANDY = {
    "pink": pal("dc93b3 e6a6c1 eeb7ce f4c9db f9dce8"),
    "lilac": pal("b597cd c4a9da d1bbe5 ddcced ebe0f6"),
    "lemon": pal("dfc277 e8cf8c efdba2 f5e7bb faf2d6"),
}


def clear(size: int = N) -> Image.Image:
    return Image.new("RGBA", (size, size), (0, 0, 0, 0))


def blur(a: np.ndarray, sx: float, sy: float) -> np.ndarray:
    """Soft in both directions, round the edges of the sheet."""
    f = np.fft.fft2(a)
    kx, ky = np.meshgrid(np.fft.fftfreq(N), np.fft.fftfreq(N))
    return np.real(np.fft.ifft2(f * np.exp(-2 * (math.pi ** 2) * ((kx * sx) ** 2 + (ky * sy) ** 2))))


def unit(a: np.ndarray) -> np.ndarray:
    return (a - a.mean()) / a.std()


def even(v: np.ndarray) -> np.ndarray:
    return np.argsort(np.argsort(v, axis=None, kind="stable")).reshape(N, N) / (N * N - 1)


def threads(name: str, lump: float, thread: float, tilt: float = 0.3) -> np.ndarray:
    """0..1: soft lumps lit from above, and over them fine threads that follow their shape. Joins itself on all sides."""
    rng = soft._rng(name)
    seed = rng.standard_normal((N, N))
    lumps = unit(blur(seed, lump * 1.3, lump) - blur(seed, 3.4, 2.8))       # nothing so big that it would show as a pattern in a crown of these
    light = unit(np.roll(lumps, 1, 0) * -1 + np.roll(lumps, -1, 0) + tilt * (np.roll(lumps, -1, 1) - np.roll(lumps, 1, 1)))
    grain = rng.standard_normal((N, N))
    x, y = np.meshgrid(np.arange(N), np.arange(N))
    bend = np.round(lumps * 0.9).astype(int)                      # the threads go over the lumps
    fine = unit(blur(grain, 1.5, 0.35))[(y + bend) % N, x]
    return even(0.75 * light + 0.35 * lumps + thread * fine)


def candy(color: str, k: int = 0) -> Image.Image:
    return soft.spread(threads(f"cotton_candy_{color}{k}", 1.25, 1.6), CANDY[color], [0.04, 0.18, 0.46, 0.26, 0.06])


PAPER = pal("d2c2a2 dfd0b4 e9ddc6 f2e9d8 f9f4e8")


def paper(top: bool = False) -> Image.Image:
    """A sheet rolled up tight. The edge of it climbs round the stem, and on top one looks into the roll."""
    n = unit(blur(soft._rng("paper_stem").standard_normal((N, N)), 0.6, 1.8))
    img = clear()
    px = img.load()
    for y in range(N):
        for x in range(N):
            if top:
                dx, dy = x - 7.5, y - 7.5
                d = math.hypot(dx, dy) * 0.55 + max(abs(dx), abs(dy)) * 0.45
                turn = (d + math.atan2(dy, dx) / (2 * math.pi) * 2.6) % 2.6            # one line that runs inwards
                tone = 0 if d < 1.3 else 1 if turn < 0.9 else 3 if turn < 1.9 else 4
                if max(abs(dx), abs(dy)) > 7:
                    tone = 2
            else:
                edge = (x + y) % 16
                tone = 1 if edge == 0 else 4 if edge == 1 else 2 if edge in (15, 9) else 3 if edge in (2, 3, 10) else 2 + (n[y, x] > 0.1)
                if edge not in (0, 1) and n[y, x] < -1.1:
                    tone = 2
            px[x, y] = PAPER[tone]
    return img


def wisps(name: str, color: str, many: int, long: tuple[int, int]) -> Image.Image:
    """Threads that have blown together on the ground: short curls, thick in the middle and gone at the ends."""
    rng = soft._rng(name + color)
    img = clear()
    px = img.load()
    tones = CANDY[color]
    for _ in range(many):
        x, y, a = rng.uniform(0, N), rng.uniform(0, N), rng.uniform(0, 2 * math.pi)
        curl, n = rng.uniform(-0.42, 0.42), int(rng.integers(*long))
        for k in range(n):
            mid = 1 - abs(2 * k / (n - 1) - 1)
            px[int(x) % N, int(y) % N] = tones[int(np.clip(round(1.1 + 1.9 * mid + rng.uniform(-0.5, 0.9)), 1, 4))]
            if mid > 0.75:
                px[int(x) % N, int(y + 1) % N] = tones[int(np.clip(round(0.6 + 1.4 * mid), 0, 3))]
            x, y, a = x + math.cos(a), y + math.sin(a) * 0.8, a + curl
    return img


def strands(color: str, tip: bool) -> Image.Image:
    """What the wind has pulled out of a crown: a few loose threads that hang and curl, never two alike."""
    img = clear()
    px, tones = img.load(), CANDY[color]
    n = unit(blur(soft._rng("strands" + color).standard_normal((N, N)), 0.5, 1.4))
    for x0, sway, wave, start, end, light in ((3.0, 1.0, 1, 0.4, 9, 1), (6.4, 1.5, 1, 2.2, 14, 2), (8.8, 0.9, 2, 4.4, 11, 3), (12.2, 1.3, 1, 5.3, 13, 2)):
        for y in range(N):
            if tip and y > end:
                break
            x = x0 + sway * math.sin(2 * math.pi * wave * y / N + start)
            tone = int(np.clip(round(light + n[y, int(x) % N] * 0.8), 0, 4))
            px[int(x) % N, y] = tones[tone]
            if (y + int(x0)) % 5 < 2 and not (tip and y > end - 2):                    # it is never the same thickness for long
                px[int(x + 1) % N, y] = tones[max(0, tone - 1)]
    return img


PUFF = ("....3443....", "..34443322..", ".3444333222.", ".4443333322.", "344333322221", "343333222221", "333322222211", ".2322222111.", "..21221110..", "....2111....")


def cone(color: str) -> Image.Image:
    """As one buys it at a fair: a cloud, and under it a paper cone. Put into the ground it grows."""
    img = clear()
    px, tones = img.load(), CANDY[color]
    for y, (a, b) in enumerate(((5, 10), (6, 9), (6, 9), (6, 9), (7, 8), (7, 8)), 10):
        for x in range(a, b + 1):
            px[x, y] = PAPER[3 if x == a else 1 if x == b else 4 if (x + y) % 5 == 0 else 2]
    for y, row in enumerate(PUFF, 1):
        for x, c in enumerate(row, 2):
            if c != ".":
                px[x, y] = tones[int(c)]
    # threads run across it, so that it is spun and not poured
    for x, y, t in ((5, 3, 2), (6, 3, 2), (7, 4, 4), (8, 4, 4), (9, 4, 3), (4, 6, 2), (5, 6, 2), (6, 7, 4), (7, 7, 3), (10, 6, 3), (11, 5, 3), (9, 8, 3), (5, 8, 1), (3, 5, 2), (10, 3, 3), (8, 9, 2)):
        px[x, y] = tones[t]
    return img


def rips() -> Image.Image:
    """A handful, pulled off: dense in the middle, and loose threads on both sides where it gave way."""
    img = clear()
    px, tones, rng = img.load(), CANDY["pink"], soft._rng("rips6")
    for y in range(3, 13):
        up = (y - 7.5) / 5.2
        half = 5.4 * math.sqrt(max(0.0, 1 - up * up))
        left, right = half + rng.uniform(0.2, 2.6) * (y % 2), half + rng.uniform(0.2, 2.6) * ((y + 1) % 2)
        for x in range(16):
            d = x - 7.5 - (7.5 - y) * 0.35                            # it leans
            if -left <= d <= right:
                light = 2.3 - up * 1.3 - d * 0.10 + (0.7 if (y * 3 + int(d + 9) // 3) % 4 == 0 else 0) - (0.8 if (y * 5 + int(d + 8) // 4) % 7 == 0 else 0)
                ramp = CANDY["lilac"] if d > 1.5 and up < -0.15 else tones
                px[x, y] = ramp[int(np.clip(round(light), 0, 4))]
    return img


def spun_ice(jar: str) -> Image.Image:
    """Frost that was spun like sugar. The game's own web, only of ice."""
    with zipfile.ZipFile(jar) as z:
        web = np.asarray(Image.open(io.BytesIO(z.read("assets/minecraft/textures/block/cobweb.png"))).convert("RGBA")).astype(float)
    out, light = clear(), web[..., :3].mean(2)
    px, on = out.load(), web[..., 3] > 0
    lo, hi = light[on].min(), light[on].max()
    ice = pal("9fc3d6 b7d6e4 d0e6ef e6f3f8")
    for y, x in zip(*np.nonzero(on)):
        px[int(x), int(y)] = ice[int(round((light[y, x] - lo) / max(1, hi - lo) * 3))]
    return out


def turning(color: str, frames: int = 8) -> Image.Image:
    """Threads that fly round the head of the spinner, frame above frame. They are thick near the head and thin where they have just been drawn out."""
    y, x = np.mgrid[0:N, 0:N] - 7.5
    r, a = np.hypot(x, y), np.arctan2(y, x) / (2 * math.pi)
    sheet, tones, rough = Image.new("RGBA", (N, N * frames), (0, 0, 0, 0)), CANDY[color], soft._rng("turning" + color).uniform(0, 1, (9, 24))
    for f in range(frames):
        around = (a - f / frames - r * 0.045) % 1                                  # each thread trails a little behind the one inside of it
        v = rough[np.clip(r, 0, 8).astype(int), (around * 24).astype(int) % 24]
        px = sheet.load()
        for j, i in zip(*np.nonzero((r > 1.6) & (r < 5.6) & (v > 0.18 + r * 0.075))):
            px[int(i), int(j) + f * N] = tones[int(np.clip(v[j, i] * 5, 1, 4))]
    return sheet


def foot() -> Image.Image:
    """Awning stripes in pink and cream round the foot of the spinner, a little worn."""
    n = unit(blur(soft._rng("spinner_foot").standard_normal((N, N)), 1.1, 1.1))
    img = clear()
    px = img.load()
    for y in range(N):
        for x in range(N):
            px[x, y] = (CANDY["pink"][1 + (n[y, x] > 0.2)] if x // 2 % 2 else PAPER[3 + (n[y, x] > 0.9)]) if y < 14 else PAPER[1]
    return img


BLOCKS = {
    **{f"{c}_cotton_candy" + (f"_{k}" if k else ""): (lambda c=c, k=k: candy(c, k)) for c in CANDY for k in range(4)},
    **{f"{c}_floss": (lambda c=c: wisps("floss2", c, 12, (4, 9))) for c in CANDY},
    **{f"{c}_floss_strands": (lambda c=c: strands(c, False)) for c in CANDY},
    **{f"{c}_floss_strands_end": (lambda c=c: strands(c, True)) for c in CANDY},
    **{f"{c}_cotton_candy_cone": (lambda c=c: cone(c)) for c in CANDY},
    "sugar_spinner_foot": foot, "paper_stem": paper, "paper_stem_top": lambda: paper(True),
}
ITEMS = {"cotton_candy_rips": rips, **{f"{c}_cotton_candy_cone": (lambda c=c: cone(c)) for c in CANDY}}


def draw(blocks: dict, save, jar: str, out: str) -> None:
    """Called by gen_textures.py."""
    for name, how in BLOCKS.items():
        blocks[name] = how()
    blocks["spun_ice"] = spun_ice(jar)
    for name, how in ITEMS.items():
        save(how(), "item", name)
    for c in CANDY:
        path = os.path.join(out, "block", f"{c}_floss_turning.png")
        turning(c).save(path)
        with open(path + ".mcmeta", "w", encoding="utf-8", newline="\n") as f:
            f.write('{\n  "animation": {}\n}\n')


if __name__ == "__main__":                      # a sheet to look at: python cotton.py out.png client.jar
    import sys
    every = {n: f() for n, f in (BLOCKS | ITEMS).items()} | {"spun_ice": spun_ice(sys.argv[2])} | {c + "t": turning(c).crop((0, 0, 16, 16)) for c in CANDY}
    z, cols = 6, 10
    sheet = Image.new("RGB", (cols * (16 * z + 8), -(-len(every) // cols) * (16 * z + 8)), (110, 130, 118))
    for k, im in enumerate(every.values()):
        sheet.paste(im.resize((16 * z, 16 * z), 0), (k % cols * (16 * z + 8), k // cols * (16 * z + 8)), im.resize((16 * z, 16 * z), 0))
    sheet.save(sys.argv[1])
