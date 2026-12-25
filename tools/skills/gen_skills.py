"""The window of the winter skills: vanilla's grey panel, and in it a night over snowy hills that stays quiet behind the icons."""
import math, pathlib, random, sys
from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parents[2]
OUT = ROOT / 'src/main/resources/assets/frostbound/textures/gui/winter_skills.png'
W, H = 176, 166
X, Y, IW, IH = 8, 18, 160, 120          # the picture inside its sunken edge

def mix(a, b, t): return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))

def panel(size=(W, H)):
    """The grey of every vanilla container: a black line with cut corners, white light from the upper left, dark grey below."""
    im = Image.new('RGBA', (256, 256)); p = im.load(); w, h = size
    for y in range(h):
        for x in range(w):
            d = [x, y, w - 1 - x, h - 1 - y]                       # left, top, right, bottom
            c = min(d[0], d[2]) + min(d[1], d[3])
            if c < 2: continue
            if min(d) == 0 or c == 2: col = (0, 0, 0)
            elif d[0] <= 2 and d[3] > 2 and d[1] > 0 or d[1] <= 2 and d[2] > 2: col = (255, 255, 255)
            elif d[2] <= 2 or d[3] <= 2: col = (85, 85, 85)
            else: col = (198, 198, 198)
            p[x, y] = (*col, 255)
    return im

def smooth(rng, n, step):
    """Soft hills: random heights, joined with a cosine."""
    knots = [rng.random() for _ in range(n // step + 3)]
    out = []
    for i in range(n):
        k, t = divmod(i, step); t = (1 - math.cos(math.pi * t / step)) / 2
        out.append(knots[k] * (1 - t) + knots[k + 1] * t)
    return out

BAYER = [[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]

def ramp(cols, t, x, y):
    """A band of a few colours, the step between two of them broken up a little, the way a painter of pixels does it."""
    t = max(0, min(0.9999, t)) * (len(cols) - 1); i = int(t)
    return cols[i + 1] if (t - i - 0.5) * 2.2 + 0.5 > (BAYER[y % 4][x % 4] + 0.5) / 16 else cols[i]

def night(seed=5):
    rng = random.Random(seed)
    im = Image.new('RGB', (IW, IH)); p = im.load()
    sky = [(25, 30, 56), (29, 35, 64), (34, 41, 73), (39, 48, 82), (45, 56, 91), (52, 65, 99)]
    curtain = smooth(rng, IW, 23)
    for x in range(IW):
        low = 30 + curtain[x] * 20
        for y in range(IH):
            col = ramp(sky, y / 92, x, y)
            up = low - y                                              # an aurora hangs here, hardly brighter than the sky
            if 0 < up < 34:
                glow = min(1, up / 10) * (1 - up / 34) * (0.26 + 0.07 * math.sin(x * 0.4 + curtain[x] * 6))
                col = mix(col, mix((86, 168, 150), (112, 120, 176), up / 34), max(0, glow))
            p[x, y] = col
    for _ in range(46):
        x, y = rng.randrange(IW), int(rng.random() ** 1.5 * 78)
        p[x, y] = mix(p[x, y], (222, 228, 245), rng.choice((.25, .35, .35, .6)))
    ridges = [(78, 12, 31, (57, 70, 105), (64, 78, 114)), (89, 12, 26, (72, 87, 124), (81, 97, 135)), (101, 10, 37, (93, 109, 147), (104, 121, 158))]
    for n, (base, high, step, shade, light) in enumerate(ridges):
        line = smooth(rng, IW, step)
        tops = [round(base - high * line[x]) for x in range(IW)]
        for x in range(IW):
            for y in range(max(0, tops[x]), IH):
                deep = y - tops[x]
                p[x, y] = light if deep < 2 else ramp([light, shade], (deep - 1) / 13, x, y)
        x = rng.randrange(4, 12)
        while x < IW - 4:                                             # firs in loose groups
            for _ in range(rng.choice((1, 2, 3, 3))):
                if x >= IW - 3: break
                fir(p, x, tops[x] + 1, 6 + 3 * n + rng.randrange(3), mix((27, 36, 58), (38, 52, 74), n / 2), light)
                x += 4 + n + rng.randrange(3)
            x += rng.randrange(12, 26)
    return im

def fir(p, x, foot, high, col, snow):
    for i in range(high):
        half = (i % 3 + i // 3 + 1) // 2 + (i > high * .5)
        for dx in range(-half, half + 1):
            q, r = x + dx, foot - high + i
            if 0 <= q < IW and 0 <= r < IH: p[q, r] = mix(col, snow, .45) if dx == -half and i % 3 == 1 else col

def fabric():
    """The other way: a block of the game, repeated and darkened, as behind the advancements."""
    tile = Image.open(ROOT / 'src/main/resources/assets/frostbound/textures/block/indigo_snow_block.png').convert('RGB').crop((0, 0, 16, 16))
    im = Image.new('RGB', (IW, IH))
    for x in range(0, IW, 16):
        for y in range(0, IH, 16): im.paste(tile, (x, y))
    return im.point(lambda v: round(v * .72))

def window(inside):
    im = panel(); p = im.load()
    for x in range(X - 1, X + IW + 1):
        p[x, Y - 1] = (55, 55, 55, 255); p[x, Y + IH] = (255, 255, 255, 255)
    for y in range(Y - 1, Y + IH + 1):
        p[X - 1, y] = (55, 55, 55, 255); p[X + IW, y] = (255, 255, 255, 255)
    p[X + IW, Y - 1] = p[X - 1, Y + IH] = (139, 139, 139, 255)
    im.paste(inside, (X, Y))
    return im

if __name__ == '__main__':
    if len(sys.argv) > 1:
        out = pathlib.Path(sys.argv[1]); out.mkdir(parents=True, exist_ok=True)
        window(night()).save(out / 'night.png'); window(fabric()).save(out / 'fabric.png')
    else:
        OUT.parent.mkdir(parents=True, exist_ok=True); window(night()).save(OUT); print('wrote', OUT.relative_to(ROOT))
