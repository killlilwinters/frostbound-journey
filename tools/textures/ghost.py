"""What the ghost ship is made of: pale timber with a cold light in it, sails one can see through, portholes, lamps. And the cradle that holds the star in the Aurora Light."""
from __future__ import annotations

import numpy as np
from PIL import Image

import soft
from surfaces import hx

N = 16
WOOD = (hx("7f9f9d"), hx("cfe2dd"))


def planks(k: int) -> Image.Image:
    """Four boards like the game's own, bleached nearly white; the seams keep some of the sea."""
    name = f"spectral_planks_{k}"
    v = soft.slopes(name, 0, 4.4, 3.4, 0.14, 0.7)
    img = soft.spread(v, soft.ramp(*WOOD, 7, 0.02), [0.5, 1.4, 2.4, 2.8, 2.2, 1.2, 0.5])
    a = np.asarray(img).astype(float)
    seam, n = np.array([92, 128, 130.0]), soft.noise(name + ".seam", "h")
    cuts = ((3, 11), (7, 4), (11, 14), (15, 7))
    ends = {0: (0, 2), 1: (1,), 2: (3, 1), 3: (2,)}[k]          # a board in two rows out of four ends here: more of them would look like bricks
    for i, (row, cut) in enumerate(cuts):
        t = np.where(n[row] > -0.5, 0.62, 0.42)[:, None]
        a[row, :, :3] = a[row, :, :3] * (1 - t) + seam * t
        a[(row + 1) % N, :, :3] = a[(row + 1) % N, :, :3] * 0.93 + 255 * 0.07
        if i in ends:
            a[row - 3:row, (cut + 5 * k) % N, :3] = a[row - 3:row, (cut + 5 * k) % N, :3] * 0.55 + seam * 0.45
    return Image.fromarray(np.round(a).astype(np.uint8), "RGBA").copy()


def bark() -> Image.Image:
    return soft.spread(soft.slopes("spectral_log", 90, 4.0, 3.0, 0.12, 0.6), soft.ramp(hx("7b9a99"), hx("d8e8e2"), 7, 0.02), [0.6, 1.4, 2.2, 2.6, 2.2, 1.4, 0.6])


def rings() -> Image.Image:
    colours, n = soft.ramp(hx("8aa9a6"), hx("d4e6e0"), 6, 0.02), soft.noise("spectral_rings", "d")
    img = Image.new("RGBA", (N, N))
    px = img.load()
    for y in range(N):
        for x in range(N):
            r = max(abs(x - 7.5), abs(y - 7.5))
            v = 0.6 + 0.5 * n[y, x] if r > 7 else (4.0 if int(r) % 2 else 2.4) + 0.8 * n[y, x]
            px[x, y] = colours[int(np.clip(round(v), 0, 5))]
    return img


def sail(k: int) -> Image.Image:
    """Cloth that has been under water for two winters: it hangs in upright folds, thinner on their crests, and what is behind it shines through."""
    v = soft.slopes(f"spectral_sail_{k}", 90, 5.2, 3.2, 0.10, 0.5)
    img = soft.spread(v, soft.ramp(hx("2f8a90"), hx("86d6cf"), 7, 0.02), [0.7, 1.5, 2.3, 2.6, 2.1, 1.3, 0.6])
    a = np.asarray(img).astype(float)
    a[..., 3] = np.round(178 - 44 * v)
    weave = soft.noise(f"spectral_sail_weave_{k}", "n")
    a[..., :3] = np.clip(a[..., :3] * (1 + 0.018 * weave[..., None]), 0, 255)
    return Image.fromarray(np.round(a).astype(np.uint8), "RGBA").copy()


# The five pieces of joined glass, see JoinedGlassModel: nobody beside or above it, somebody beside it, above it, both but nobody across the corner, all three.
JOINED = {"": (0, 0, 0), "_beside": (1, 0, 0), "_above": (0, 1, 0), "_corner": (1, 1, 1), "_open": (1, 1, 0)}


def window(beside: int = 0, above: int = 0, corner: int = 0) -> Image.Image:
    """A porthole: a ring of old bronze let into the boards, and thick glass in it that glimmers and that one can see through. Portholes side by side or on top of each other become one long one."""
    a = np.asarray(planks(1)).astype(float).copy()
    ring = soft.ramp(hx("4c6f6c"), hx("93b8ae"), 5, 0.02)
    glow = soft.ramp(hx("52bdb4"), hx("bdf3e6"), 6, 0.02)
    n = soft.noise("spectral_window", "d")
    for y in range(N):
        for x in range(N):
            dx, dy = 0 if beside else abs(x - 7.5), 0 if above else abs(y - 7.5)
            d = np.hypot(dx, dy)
            if corner:                                                                  # the boards reach in from the corner that is missing
                d = 8.6 - np.hypot(min(x, N - 1 - x), min(y, N - 1 - y))
            if d < 5.4:
                shade = 2.9 - (d > 4.5) * 1.1 + 0.6 * n[y, x] - 0.10 * (y - 7.5) * (not above)
                a[y, x, :3] = glow[int(np.clip(round(shade), 0, 5))][:3]
                a[y, x, 3] = 118 + 26 * (d > 4.5) + 5 * n[y, x]
                if beside and x == 0 or above and y == 0:                               # a thin bar where two of them meet
                    a[y, x] = [*ring[2][:3], 215]
            elif d < 6.9:
                a[y, x, :3] = ring[int(np.clip(round(2 - 0.20 * (dx and x - 7.5) - 0.20 * (dy and y - 7.5) + 0.8 * n[y, x]), 0, 4))][:3]
    rivets = [] if corner else [(7, 1), (8, 1), (7, 14), (8, 14)] * (not above) + [(1, 7), (1, 8), (14, 7), (14, 8)] * (not beside)
    for x, y in rivets:
        a[y, x, :3] = a[y, x, :3] * 0.8 + 30
    return Image.fromarray(np.round(np.clip(a, 0, 255)).astype(np.uint8), "RGBA").copy()


def felt() -> Image.Image:
    """Dark wool felt that the salt has dulled."""
    return soft.spread(soft.slopes("tricorn_felt", 30, 4.2, 3.0, 0.16, 0.7), soft.ramp(hx("1b262c"), hx("35474f"), 6, 0.02), [0.8, 1.8, 2.6, 2.4, 1.4, 0.5])


def plume() -> Image.Image:
    return soft.spread(soft.slopes("tricorn_plume", 80, 4.6, 2.6, 0.12, 0.7), soft.ramp(hx("aebfc4"), hx("eef5f4"), 6, 0.02), [0.4, 1.2, 2.2, 2.8, 2.2, 1.0])


CHART = (
    "....kkk.........",
    "..kkppfkk...kkk.",
    "kkppppfpwkkkpppk",
    "kpsspsfsspfpppsk",
    "kpssssfssswfpssk",
    "kpppssfsswwsfssk",
    "kpssssfslwwlsssk",
    "kpspssfssLLssssk",
    "kpssssfssLLsspsk",
    "kpppssfssLLsfppk",
    "kpsspsfsccccfssk",
    "kpssssfsssssfssk",
    "kppsssfsspssfspk",
    "kppkkkfsssspfkk.",
    "kkk..kkkppkkk...",
    ".......kkk......")


def chart() -> Image.Image:
    """A sea chart, folded twice, and on it one tower with a light."""
    n, key = soft.noise("aurora_light_chart", "d"), {"k": "5b4a38", "p": "d9cba6", "f": "b39f78", "s": "8fb3b0", "l": "e6fff5", "w": "bfe3d6", "L": "a5564a", "c": "6b7a78"}
    img = Image.new("RGBA", (N, N))
    for y, row in enumerate(CHART):
        for x, c in enumerate(row):
            if c != ".":
                g = 1 + (0.05 * float(n[y, x]) if c in "psk" else 0)
                img.putpixel((x, y), tuple(int(np.clip(v * g, 0, 255)) for v in hx(key[c])[:3]) + (255,))
    return img


MARK = (
    "................",
    "..r....w....r...",
    "...rr.www.rr....",
    "....rwwwwwr.....",
    "...wwwwYwwww....",
    "....rwwwwwr.....",
    "...rrkkkkkrr....",
    "..r..kPPpk..r...",
    ".....kRRrk......",
    ".....kPPpk......",
    ".....kRRrk......",
    ".....kPPpk......",
    "....kkRRrkk.....",
    "...kgggggGGk....",
    "..kgggGGgggGk...",
    "..kkkkkkkkkkk...")


def mark() -> Image.Image:
    """And how a map shows it."""
    key = {"k": "22303a", "w": "a9f2e2", "Y": "ffffff", "r": "7fd6cc", "P": "e4e2da", "p": "b9bcb8", "R": "a8473f", "r2": "7e3632", "g": "7d8a8c", "G": "5f6c70"}
    img = Image.new("RGBA", (N, N))
    for y, row in enumerate(MARK):
        for x, c in enumerate(row):
            if c != ".":
                img.putpixel((x, y), hx(key["r2" if c == "r" and y in (8, 10, 12) else c])[:3] + (255,))
    return img


def draw(blocks: dict[str, Image.Image]) -> None:
    from gen_textures import lantern_sheet
    for k in range(4):
        blocks["spectral_planks" + (f"_{k}" if k else "")] = planks(k)
        blocks["spectral_sail" + (f"_{k}" if k else "")] = sail(k)
    blocks["spectral_log"], blocks["spectral_log_top"] = bark(), rings()
    for name, sides in JOINED.items():
        blocks["spectral_window" + name] = window(*sides)
    blocks["tricorn_felt"], blocks["tricorn_plume"] = felt(), plume()
    blocks["spectral_lantern"] = lantern_sheet("7d9f9b", "a4ece0", "f0fffa")


if __name__ == "__main__":
    import sys
    out: dict[str, Image.Image] = {}
    draw(out)
    rng = np.random.default_rng(4)
    sheet = Image.new("RGBA", (16 * 22, 16 * 8), (46, 66, 88, 255))
    for y in range(8):
        for x in range(8):
            k = rng.integers(0, 4)
            sheet.paste(out["spectral_planks" + (f"_{k}" if k else "")], (x * 16, y * 16))
            k = rng.integers(0, 4)
            sheet.alpha_composite(out["spectral_sail" + (f"_{k}" if k else "")], (136 + x * 16, y * 16))
    for y in range(3):
        sheet.paste(out["spectral_log"], (272, y * 16))
        sheet.paste(out["spectral_log_top"], (292, y * 16))
        sheet.paste(out["spectral_window"], (312, y * 16))
    sheet.paste(out["spectral_window"].resize((64, 64), 0), (280, 56))
    sheet.resize((sheet.width * 4, sheet.height * 4), 0).save(sys.argv[1])
