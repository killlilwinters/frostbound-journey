"""Measures how soft a texture is and holds ours against the game's own.

    python check_soft.py <client.jar> [name part]          prints every block texture of ours that is harder than anything of its kind in the game
    python check_soft.py <client.jar> --van <name> ...     prints the numbers of the game's textures
    python check_soft.py <client.jar> --sheet out.png <a> <b> ...   lays textures side by side as they lie in the world ("mc:stone_bricks" or our own names)

What makes a texture look like an eight-bit game: large areas of one single colour, and hard steps between them. The game's artists do neither: hardly two pixels in
a brick are the same, the greys lie close together, joints are a little darker and not black, moss and snow fade in pixel by pixel. In numbers, on L* (0..100):

  flat     share of pixels whose four neighbours all have the very same colour
  patch    the largest area of one colour, in pixels
  step     the mean step between neighbours
  jump     the step that only one pair in twenty exceeds
  range    from the darkest twentieth to the lightest
  tones    how many colours there are
"""
import io
import os
import sys
import zipfile

import numpy as np
from PIL import Image, ImageDraw

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
OURS = os.path.join(ROOT, "src/main/resources/assets/frostbound/textures/block")


def lab(rgb: np.ndarray) -> np.ndarray:
    c = rgb.astype(float) / 255
    c = np.where(c > 0.04045, ((c + 0.055) / 1.055) ** 2.4, c / 12.92)
    xyz = c @ np.array([[0.4124, 0.2126, 0.0193], [0.3576, 0.7152, 0.1192], [0.1805, 0.0722, 0.9505]]) / np.array([0.9505, 1, 1.089])
    f = np.where(xyz > 0.008856, np.cbrt(xyz), 7.787 * xyz + 16 / 116)
    return np.stack([116 * f[..., 1] - 16, 500 * (f[..., 0] - f[..., 1]), 200 * (f[..., 1] - f[..., 2])], axis=-1)


def measure(im: Image.Image) -> dict | None:
    im = im.convert("RGBA")
    w = im.width
    a = np.asarray(im.crop((0, 0, w, w)))
    if (a[..., 3] < 250).mean() > 0.02:                                   # plants, panes and flames are another matter
        return None
    c = a[..., :3]
    code = c[..., 0].astype(int) << 16 | c[..., 1].astype(int) << 8 | c[..., 2]
    x = lab(c)
    dx, dy = np.linalg.norm(x - np.roll(x, -1, 1), axis=-1), np.linalg.norm(x - np.roll(x, -1, 0), axis=-1)
    steps = np.concatenate([dx.ravel(), dy.ravel()])
    same = (code == np.roll(code, 1, 0)) & (code == np.roll(code, -1, 0)) & (code == np.roll(code, 1, 1)) & (code == np.roll(code, -1, 1))
    seen, best = np.zeros(code.shape, bool), 0
    for i in range(w):
        for j in range(w):
            if seen[i, j]:
                continue
            todo, n = [(i, j)], 0
            seen[i, j] = True
            while todo:
                p, q = todo.pop()
                n += 1
                for u, v in ((p + 1, q), (p - 1, q), (p, q + 1), (p, q - 1)):
                    if 0 <= u < w and 0 <= v < w and not seen[u, v] and code[u, v] == code[i, j]:
                        seen[u, v] = True
                        todo.append((u, v))
            best = max(best, n)
    L = x[..., 0]
    return {"flat": same.mean(), "patch": best * 256 / w / w, "step": steps.mean(), "jump": np.percentile(steps, 95), "range": np.percentile(L, 95) - np.percentile(L, 5), "tones": len(np.unique(code)), "L": L.mean(),
            "chroma": np.hypot(x[..., 1], x[..., 2]).mean()}


def line(name: str, m: dict) -> str:
    return f"{name:40s} flat {m['flat']:.2f}  patch {m['patch']:4.0f}  step {m['step']:5.1f}  jump {m['jump']:5.1f}  range {m['range']:5.1f}  tones {m['tones']:3d}  L {m['L']:3.0f}  chroma {m['chroma']:3.0f}"


def main() -> None:
    jar = zipfile.ZipFile(sys.argv[1])
    path = "assets/minecraft/textures/block/"
    van = lambda n: Image.open(io.BytesIO(jar.read(path + n + ".png")))  # noqa: E731
    args = sys.argv[2:]
    if args and args[0] == "--van":
        for n in args[1:]:
            m = measure(van(n))
            print(line("mc:" + n, m) if m else f"mc:{n} see-through")
        return
    if args and args[0] == "--sheet":
        size, across = 3, 4
        names = args[2:]
        cell = 16 * size * across
        cols = min(len(names), 6)
        rows = (len(names) + cols - 1) // cols
        sheet = Image.new("RGB", (cols * (cell + 6), rows * (cell + 18)), (24, 24, 26))
        for i, n in enumerate(names):
            im = van(n[3:]) if n.startswith("mc:") else Image.open(os.path.join(OURS, n + ".png"))
            im = im.convert("RGBA").crop((0, 0, im.width, im.width)).resize((16, 16), Image.NEAREST)
            field = Image.new("RGBA", (16 * across, 16 * across), (120, 160, 220, 255))
            for y in range(across):
                for x in range(across):
                    other = im
                    if not n.startswith("mc:") and os.path.exists(os.path.join(OURS, n + "_1.png")):
                        k = (x * 7 + y * 5 + x * y) % 4
                        f = os.path.join(OURS, n + (f"_{k}" if k else "") + ".png")
                        other = Image.open(f).convert("RGBA") if os.path.exists(f) else im
                    field.alpha_composite(other.crop((0, 0, 16, 16)), (x * 16, y * 16))
            at = (i % cols * (cell + 6), i // cols * (cell + 18))
            sheet.paste(field.resize((cell, cell), Image.NEAREST).convert("RGB"), (at[0], at[1] + 14))
            ImageDraw.Draw(sheet).text((at[0] + 2, at[1] + 1), n, fill=(255, 200, 120) if n.startswith("mc:") else (200, 220, 255))
        sheet.save(args[1])
        return
    part = args[0] if args else ""
    game = {}
    for f in jar.namelist():
        if f.startswith(path) and f.endswith(".png"):
            try:
                m = measure(Image.open(io.BytesIO(jar.read(f))))
            except Exception:
                continue
            if m:
                game[f[len(path):-4]] = m
    keys = ("flat", "patch", "step", "jump", "range", "tones")
    print("the game:", len(game), "textures")
    for k in keys:
        v = np.array([m[k] for m in game.values()])
        print(f"  {k:6s}", " ".join(f"{q}%={np.percentile(v, q):.2f}" for q in (5, 25, 50, 75, 90, 95)))
    rows = []
    for f in sorted(os.listdir(OURS)):
        if f.endswith(".png") and part in f:
            m = measure(Image.open(os.path.join(OURS, f)))
            if m:
                rows.append((f[:-4], m))
    print("ours:", len(rows))
    for k in keys:
        v = np.array([m[k] for _, m in rows])
        print(f"  {k:6s}", " ".join(f"{q}%={np.percentile(v, q):.2f}" for q in (5, 25, 50, 75, 90, 95)))
    for n, m in rows:
        print(line(n, m))


if __name__ == "__main__":
    main()
