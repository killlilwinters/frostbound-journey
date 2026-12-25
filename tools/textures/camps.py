"""What the bands of the Frost Legion carry about with them, and what the ghost ship is made of."""
from __future__ import annotations

import numpy as np
from PIL import Image

import soft
from surfaces import hx, pal

N = 16


def hide(k: int, dark: str = "6a5c50", light: str = "a29486") -> Image.Image:
    """A pelt with the hair outward: grey brown, combed down by the weather, now and then a breath of rime. The tones lie as close together as in the game's wool."""
    name = f"rimed_hide_{k}"
    v = soft.slopes(name, 78 + 8 * k, 4.6, 2.2, 0.16, 0.55)
    y = np.mgrid[0:N, 0:N][0]
    v = v + 0.10 * np.cos((y + 3 * k) / 8 * 2 * np.pi)                                    # it lies in two soft folds
    v = np.argsort(np.argsort(v, axis=None)).reshape(N, N) / (N * N - 1)
    img = soft.spread(v, soft.ramp(hx(dark), hx(light), 6, 0.04), [0.8, 1.8, 2.6, 2.6, 1.6, 0.6])
    a = np.asarray(img).astype(float)
    rime = np.clip((soft.slopes(name + ".rime", 84, 4.0, 1.6, 0.1) - 0.88) / 0.12, 0, 1)[..., None] * 0.34
    a[..., :3] = a[..., :3] * (1 - rime) + np.array([206, 208, 208]) * rime
    return Image.fromarray(np.round(a).astype(np.uint8), "RGBA").copy()


def hanging_hide() -> Image.Image:
    """A pelt stretched to dry: the skin side out, legs and neck still to be seen in its outline."""
    img = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    rows = ["......xxxx......", "......xxxx......", "xx...xxxxxx...xx", "xxxxxxxxxxxxxxxx", ".xxxxxxxxxxxxxx.", "..xxxxxxxxxxxx..", "...xxxxxxxxxx...", "...xxxxxxxxxx...",
            "...xxxxxxxxxx...", "...xxxxxxxxxx...", "..xxxxxxxxxxxx..", ".xxxxxxxxxxxxxx.", "xxxxxxxxxxxxxxxx", "xxx..xxxxxx..xxx", ".x....xxxx....x.", ".......xx......."]
    v = soft.slopes("hanging_hide", 80, 5.0, 2.0, 0.12)
    skin = soft.spread(v, soft.ramp(hx("7d6350"), hx("bfa288"), 6, 0.04)).load()
    fur = soft.ramp(hx("5b4d42"), hx("8d7f70"), 4, 0.04)
    f = soft.noise("hanging_hide.rim", "n")
    px = img.load()
    solid = lambda x, y: 0 <= x < N and 0 <= y < N and rows[y][x] == "x"
    for y in range(N):
        for x in range(N):
            if not solid(x, y):
                continue
            rim = any(not solid(x + a, y + b) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            px[x, y] = fur[int(np.clip(1.5 + 1.6 * f[y, x], 0, 3))] if rim else skin[x, y]
    return img


def draw(blocks: dict[str, Image.Image]) -> None:
    for k in range(4):
        blocks["rimed_hide" + (f"_{k}" if k else "")] = hide(k)
    blocks["hanging_hide"] = blocks["hanging_hide_end"] = hanging_hide()


if __name__ == "__main__":
    import sys
    out: dict[str, Image.Image] = {}
    draw(out)
    sheet = Image.new("RGBA", (16 * 4 * 4 + 16, 64 * 4), (120, 140, 160, 255))
    rng = np.random.default_rng(3)
    for y in range(8):
        for x in range(8):
            sheet.paste(out[["rimed_hide", "rimed_hide_1", "rimed_hide_2", "rimed_hide_3"][rng.integers(0, 4)]], (x * 16, y * 16))
    for k in range(1, 4):
        sheet.paste(out[f"rimed_hide_{k}"].resize((64, 64), 0), (140, k * 70 - 70))
    sheet.alpha_composite(out["hanging_hide"].resize((64, 64), 0), (208, 0))
    sheet.resize((sheet.width * 3, sheet.height * 3), 0).save(sys.argv[1])
