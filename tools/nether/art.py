"""The Frozen Nether's block art, painted from scratch at 16x16. Files go to assets/minecraft/textures/block so they replace the
red originals everywhere; hardness, drops and recipes are untouched.

Palette: ash-grey rock, frost-slate shadows, pale cyan light. Nothing here is bright red.
"""
import math
from random import Random

from PIL import Image

N = 16
ROCK = ["#2c333d", "#3a434e", "#4a5560", "#5b6772", "#6f7c87", "#8b98a2"]
FROST = ["#8fb3c6", "#b9d6e3", "#e2f3f9"]
CRYO = ["#12516f", "#1f86a8", "#3fc1dc", "#8eecf6", "#e6feff"]
SLATE = ["#2a3240", "#384355", "#49576c", "#5f7088", "#7d90a6", "#a4b6c6"]     # what crimson becomes
PALE = ["#23454f", "#2f6470", "#478893", "#6cb0b6", "#9ad3d3", "#cbf0ec"]       # what warped becomes


def rgb(h, a=255):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5)) + (a,)


def new(w=N, h=N):
    return Image.new("RGBA", (w, h))


def noise(rng, cell=4):
    """Tileable smooth noise in 0..1."""
    g = N // cell
    grid = [[rng.random() for _ in range(g)] for _ in range(g)]

    def at(x, y):
        gx, gy = x / cell, y / cell
        x0, y0 = int(gx) % g, int(gy) % g
        tx, ty = gx % 1, gy % 1
        tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
        top = grid[y0][x0] * (1 - tx) + grid[y0][(x0 + 1) % g] * tx
        low = grid[(y0 + 1) % g][x0] * (1 - tx) + grid[(y0 + 1) % g][(x0 + 1) % g] * tx
        return top * (1 - ty) + low * ty
    return at


def pick(ramp, v):
    return rgb(ramp[max(0, min(len(ramp) - 1, int(v * len(ramp))))])


def boulders(seed, ramp, count=9, top_light=0.34):
    """Lumpy volcanic rock: rounded clods lit from the upper left with dark seams between them."""
    rng = Random(seed)
    clods = [(rng.random() * N, rng.random() * N, 0.8 + rng.random() * 0.7) for _ in range(count)]
    im = new()
    for y in range(N):
        for x in range(N):
            best = []
            for cx, cy, r in clods:
                dx = (x - cx + N / 2) % N - N / 2
                dy = (y - cy + N / 2) % N - N / 2
                best.append((math.hypot(dx, dy) / r, dx, dy))
            best.sort()
            seam = best[1][0] - best[0][0]
            v = 0.48 - (best[0][1] + best[0][2]) * 0.055 * (top_light / 0.34)
            if seam < 0.75:
                v -= 0.26
            im.putpixel((x, y), pick(ramp, v + (rng.random() - 0.5) * 0.16))
    return im


def rime(im, seed, amount):
    """A dusting of frost caught on some upper edges."""
    rng = Random(seed)
    for _ in range(amount):
        x, y, n = rng.randrange(N), rng.randrange(N), rng.randrange(1, 4)
        for i in range(n):
            im.putpixel(((x + i) % N, y), rgb(FROST[rng.randrange(3) if i < n - 1 else 0]))
    return im


def netherrack():
    return rime(boulders(11, ROCK), 5, 7)


def ore(seed, ramp, slanted):
    im = boulders(11, ROCK)
    rng = Random(seed)
    spots = [(3, 3), (10, 2), (6, 7), (12, 9), (2, 11), (8, 13)]
    for x, y in spots:
        shape = [(0, 1), (1, 1), (1, 0), (2, 0), (2, -1)] if slanted else [(0, 0), (1, 0), (0, 1), (1, 1), (2, 1)]
        for i, (dx, dy) in enumerate(shape):
            if i == 4 and rng.random() < 0.4:
                continue
            px, py = (x + dx) % N, (y + dy) % N
            im.putpixel((px, py), rgb(ramp[2 if i < 2 else 1]))
            under = (px, (py + 1) % N)
            if (under[0] - x, under[1] - y) not in shape:
                im.putpixel(under, rgb(ramp[0]))
    return im


def glowstone():
    """Icy crystal clusters: bright facets in a dark blue matrix."""
    rng = Random(77)
    seeds = [(rng.random() * N, rng.random() * N) for _ in range(11)]
    im = new()
    for y in range(N):
        for x in range(N):
            d = sorted((math.hypot((x - a + 8) % N - 8, (y - b + 8) % N - 8), i, (x - a + 8) % N - 8, (y - b + 8) % N - 8) for i, (a, b) in enumerate(seeds))
            edge = d[1][0] - d[0][0]
            if edge < 0.7:
                c = CRYO[1] if (d[0][1] + d[1][1]) % 3 else CRYO[0]
            else:
                light = 2 + (d[0][2] + d[0][3] < 0) + (d[0][0] < 1.4)
                c = CRYO[min(4, light)]
            im.putpixel((x, y), rgb(c))
    return im


def shroomlight():
    rng = Random(8)
    n = noise(rng)
    im = new()
    for y in range(N):
        for x in range(N):
            v = n(x, y) * 0.8 + rng.random() * 0.25
            im.putpixel((x, y), rgb(["#3f7f97", "#5fa9bd", "#86cfdc", "#b4edf1", "#e8ffff"][min(4, int(v * 5))]))
    return im


def nylium(ramp, seed):
    rng = Random(seed)
    n = noise(rng)
    im = new()
    for y in range(N):
        for x in range(N):
            v = n(x, y) * 0.55 + rng.random() * 0.5
            im.putpixel((x, y), pick(ramp, v))
    return rime(im, seed + 1, 8)


def nylium_side(ramp, seed):
    im = netherrack()
    rng = Random(seed)
    for x in range(N):
        depth = 3 + rng.randrange(3)
        for y in range(depth):
            im.putpixel((x, y), pick(ramp, 0.75 - y * 0.13 + rng.random() * 0.2) if y else rgb(FROST[rng.randrange(3)]))
    return im


def wart(ramp, seed):
    rng = Random(seed)
    n = noise(rng, 2)
    im = new()
    for y in range(N):
        for x in range(N):
            im.putpixel((x, y), pick(ramp[:5], n(x, y) * 0.7 + 0.1 + (0.12 if (x + 2 * y) % 5 == 0 else 0)))
    for _ in range(5):
        x, y = rng.randrange(N), rng.randrange(N)
        im.putpixel((x, y), rgb(ramp[5]))
        im.putpixel((x, (y + 1) % N), rgb(ramp[1]))
    return im


def stem(bark, vein, seed):
    """Bark with slanting veins of cold light that pulse over five frames, like the original's crawling glow."""
    rng = Random(seed)
    base = [[pick(bark[:4], 0.35 + 0.5 * rng.random() * (0.6 + 0.4 * math.sin(x * 1.3))) for x in range(N)] for _ in range(N)]
    veins = {}
    for start in (1, 6, 11):
        x = start
        for y in range(N):
            veins[(x % N, y)] = (start * 3 + y) % 10
            if rng.random() < 0.55:
                x += 1
                veins[(x % N, y)] = (start * 3 + y) % 10
    im = new(N, N * 5)
    for f in range(5):
        for y in range(N):
            for x in range(N):
                c = base[y][x]
                if (x, y) in veins:
                    phase = (veins[(x, y)] - f * 2) % 10
                    c = rgb(vein[3 if phase < 2 else 2 if phase < 5 else 1])
                im.putpixel((x, f * N + y), c)
    return im


def stem_top(bark, wood, vein, seed):
    rng = Random(seed)
    im = new()
    for y in range(N):
        for x in range(N):
            ring = min(x, y, N - 1 - x, N - 1 - y)
            if ring == 0:
                c = vein[2] if rng.random() < 0.25 else bark[1 + rng.randrange(2)]
            else:
                c = wood[3 if ring % 2 else 2] if rng.random() < 0.9 else wood[1]
            im.putpixel((x, y), rgb(c))
    return im


def roots(ramp, seed, dense=6):
    rng = Random(seed)
    im = new()
    for i in range(dense):
        x = 2 + i * 12 / (dense - 1)
        lean = (x - 7.5) * 0.06
        height = 6 + rng.randrange(7)
        for j in range(height):
            px, py = int(x + lean * j + rng.choice((0, 0, 0.6))), N - 1 - j
            if 0 <= px < N:
                im.putpixel((px, py), pick(ramp, 0.2 + 0.75 * j / height))
                if j == height - 1 and px + 1 < N:
                    im.putpixel((px + 1, py), rgb(ramp[4]))
    return im


def fungus(cap, stalk, spots, wide):
    im = new()
    for y in range(9, N):
        for x in (7, 8):
            im.putpixel((x, y), rgb(stalk[2 if x == 7 else 1]))
    rows = [(6, 9), (4, 11), (3, 12), (3, 12)] if wide else [(6, 9), (5, 10), (4, 11), (3, 12)]
    top = 6
    for i, (a, b) in enumerate(rows):
        for x in range(a, b + 1):
            shade = 4 - i if x < 8 else 3 - i
            im.putpixel((x, top + i), rgb(cap[max(0, min(5, shade + 1))]))
    for x, y in spots:
        im.putpixel((x, y), rgb(CRYO[3]))
        im.putpixel((x + 1, y), rgb(CRYO[4]))
    for x in range(rows[0][0], rows[0][1] + 1):
        im.putpixel((x, top), rgb(FROST[2]))
    return im


def hanging_vine(ramp, seed, tip):
    rng = Random(seed)
    im = new()
    for sx in (3, 11):
        x = sx
        for y in range(6 + (sx == 3) if tip else N):
            for w in range(3 - (tip and y > 3)):
                im.putpixel(((x + w) % N, y), rgb(ramp[1 + (w + y) % 3]))
            if not tip:
                if rng.random() < 0.4:
                    x = max(1, min(12, x + rng.choice((-1, 1))))
                if rng.random() < 0.22:
                    side = x - 1 if rng.random() < 0.5 else x + 3
                    if 0 <= side < N:
                        im.putpixel((side, y), rgb(CRYO[3]))
                        im.putpixel((side, min(N - 1, y + 1)), rgb(CRYO[2]))
    return im


def climbing_vine(ramp, seed, tip):
    rng = Random(seed)
    im = new()
    for y in range(2 if tip else 0, N):
        x = 7 + 2.2 * math.sin((y + seed) * 0.42)
        for w in range(3):
            im.putpixel((int(x) + w - 1, y), rgb(ramp[2 + (w == 0) + (y % 4 == 0)]))
        if y % 5 == 2:
            side = int(x) + (2 if (y // 5) % 2 else -2)
            im.putpixel((side, y), rgb(ramp[5]))
            im.putpixel((side + (1 if side > x else -1), max(0, y - 1)), rgb(ramp[4]))
    return im


def sprouts():
    rng = Random(3)
    im = new()
    for x in range(1, N - 1, 2):
        for j in range(2 + rng.randrange(4)):
            im.putpixel((x, N - 1 - j), rgb(PALE[2 + min(3, j)]))
    return im


def magma():
    """Cooled crust. The cracks still glow, but only as a choked ember; three slow frames."""
    im = new(N, N * 3)
    rock = boulders(23, ["#1d2229", "#2a313a", "#38414b", "#48525d", "#5b6671"])
    rng = Random(9)
    seeds = [(rng.random() * N, rng.random() * N) for _ in range(6)]
    for f in range(3):
        for y in range(N):
            for x in range(N):
                d = sorted(math.hypot((x - a + 8) % N - 8, (y - b + 8) % N - 8) for a, b in seeds)
                c = rock.getpixel((x, y))
                if d[1] - d[0] < 0.75:
                    c = rgb(["#8a3b1c", "#b85522", "#d97a2c"][min(2, (f + (x + y) // 5) % 3)])
                elif d[1] - d[0] < 1.4:
                    c = rgb("#41282a")
                im.putpixel((x, f * N + y), c)
    return im


def textures():
    """name -> image. Animated sheets keep the vanilla frame counts, so vanilla's .mcmeta files still fit."""
    yield "netherrack", netherrack()
    yield "nether_quartz_ore", ore(31, ["#59636e", "#cfe0e8", "#f7fdff"], True)
    yield "nether_gold_ore", ore(32, ["#7a5a1e", "#e5a52f", "#ffe27a"], False)
    yield "glowstone", glowstone()
    yield "shroomlight", shroomlight()
    yield "magma", magma()
    for wood, ramp, seed in (("crimson", SLATE, 40), ("warped", PALE, 60)):
        yield f"{wood}_nylium", nylium(ramp, seed)
        yield f"{wood}_nylium_side", nylium_side(ramp, seed + 3)
        yield f"{wood}_stem", stem(["#262b36", "#323a48", "#404b5c", "#526073"], CRYO if wood == "warped" else SLATE[2:], seed + 5)
        yield f"{wood}_stem_top", stem_top(["#262b36", "#323a48", "#404b5c"], SLATE if wood == "crimson" else PALE, CRYO, seed + 6)
    yield "nether_wart_block", wart(SLATE, 71)
    yield "warped_wart_block", wart(PALE, 72)
    yield "crimson_roots", roots(SLATE, 81)
    yield "crimson_roots_pot", roots(SLATE, 82, 4)
    yield "warped_roots", roots(PALE, 83)
    yield "warped_roots_pot", roots(PALE, 84, 4)
    yield "crimson_fungus", fungus(SLATE, ["#6d5f58", "#8a7a70", "#a89a8e"], [(5, 8), (9, 7)], False)
    yield "warped_fungus", fungus(PALE, ["#4b4250", "#5f5566", "#77707f"], [(4, 8), (9, 7)], True)
    yield "weeping_vines_plant", hanging_vine(SLATE, 91, False)
    yield "weeping_vines", hanging_vine(SLATE, 91, True)
    yield "twisting_vines_plant", climbing_vine(PALE, 2, False)
    yield "twisting_vines", climbing_vine(PALE, 2, True)
    yield "nether_sprouts", sprouts()
