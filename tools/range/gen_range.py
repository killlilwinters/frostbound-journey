"""Pictures and definitions of what there is to win at the archery range: the Gulch Longbow and the candy cane arrows. Run with Python 3.13 (Pillow, numpy); no pixels of the game are copied."""
import json
import sys
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools/textures"))
import surfaces  # noqa: E402

ASSETS = ROOT / "src/main/resources/assets/frostbound"
DATA = ROOT / "src/main/resources/data"
FB = "frostbound:"

# The browns of the game's own bow, a little redder: cherry wood from somewhere else. The wrap is yarn.
LIMB = ("#2c1a10", "#4d2e1b", "#6f4526", "#8c5d33", "#a67744")
YARN = ("#6d1f1d", "#9e2f2a", "#b5463c")
GOLD = ("#a8792f", "#d2a64c")
STRING = ("#4c4842", "#57524a")
RED, CREAM = ("#7c2220", "#a8332d", "#bd4b40"), ("#bfb5a6", "#dcd4c6", "#efe9de")
RIBBON = ("#24402b", "#33593a", "#47704c")
SUGAR = ("#8fa6ab", "#c3d3d3", "#e9f1ee")
OAK = ("#281e0b", "#896727")


def rgb(c):
    return tuple(int(c[i:i + 2], 16) for i in (1, 3, 5)) + (255,)


def dot(im, x, y, c):
    if 0 <= x < im.width and 0 <= y < im.height:
        im.putpixel((x, y), rgb(c))


def line(im, a, b, colours):
    n = int(max(abs(a[0] - b[0]), abs(a[1] - b[1])))
    for i in range(n + 1):
        t = i / max(n, 1)
        dot(im, round(a[0] + (b[0] - a[0]) * t), round(a[1] + (b[1] - a[1]) * t), colours[i % len(colours)])


def longbow(pull=-1):
    """Reaches from corner to corner, with tips that bend back. {@code pull}: -1 at rest, then the three steps of drawing it."""
    im = Image.new("RGBA", (16, 16))
    k = max(pull, 0)
    top, foot = np.array([15 - (k > 0), 0 + k * 0.6]), np.array([0 + k * 0.6, 15 - (k > 0)])
    belly = np.array([1.2 - 0.5 * k, 1.2 - 0.5 * k])
    nock = (7.5, 7.5) if pull < 0 else (9.0 + 1.4 * k, 9.0 + 1.4 * k)
    for tip in (top, foot):
        line(im, tuple(tip), nock, STRING)
    seen = []
    for i in range(61):
        t = i / 60
        p = (1 - t) ** 2 * top + 2 * t * (1 - t) * belly + t ** 2 * foot
        q = (round(float(p[0])), round(float(p[1])))
        if q not in seen:
            seen.append(q)
    n = len(seen)
    for i, (x, y) in enumerate(seen):                                                            # the inner side lies in the shade
        for dx, dy in ((1, 0), (0, 1)):
            if (x + dx, y + dy) not in seen and 1 < i < n - 2:
                dot(im, x + dx, y + dy, LIMB[0] if abs(i - n / 2) > n * 0.32 else LIMB[1])
    for i, (x, y) in enumerate(seen):
        far = abs(i - (n - 1) / 2) / (n / 2)
        dot(im, x, y, LIMB[4] if 0.35 < far < 0.6 and i % 2 else LIMB[3] if far < 0.75 else LIMB[2])
        if far < 0.24:
            dot(im, x, y, YARN[2] if i % 2 else YARN[1])
            for dx, dy in ((1, 0), (0, 1)):
                if (x + dx, y + dy) not in seen:
                    dot(im, x + dx, y + dy, YARN[0])
        elif far < 0.38:
            dot(im, x, y, GOLD[1] if i < n / 2 else GOLD[0])
    for tip in (top, foot):
        dot(im, round(float(tip[0])), round(float(tip[1])), CREAM[1])                             # horn
    if pull >= 0:
        end = round(nock[0])
        for i in range(end - 7, end + 1):
            dot(im, i, i, OAK[1] if i % 2 else "#6d5120")
        for x, y, c in ((end - 9, end - 9, "#ffffff"), (end - 8, end - 9, "#d8d8d8"), (end - 9, end - 8, "#d8d8d8"), (end - 8, end - 8, "#969696")):
            dot(im, x, y, c)
    return im


def arrow_item():
    """Laid out like the game's arrow: head at the upper right, feathers at the lower left. The shaft is a candy cane."""
    im = Image.new("RGBA", (16, 16))
    for i in range(7):                                                                            # two pixels of red, two of cream, and shade below
        x, y = 5 + i, 10 - i
        ramp = RED if i % 4 < 2 else CREAM
        dot(im, x, y, ramp[2])
        dot(im, x + 1, y, ramp[0] if ramp is RED else ramp[0])
    for x, y, c in ((12, 2, 1), (13, 2, 2), (14, 2, 0), (11, 3, 1), (12, 3, 2), (13, 3, 1), (14, 3, 0), (11, 4, 0), (12, 4, 1), (13, 4, 0), (12, 5, 1), (13, 5, 0), (12, 6, 0)):
        dot(im, x, y, SUGAR[c])
    for x, y, c in ((3, 11, 2), (4, 11, 1), (2, 12, 2), (3, 12, 1), (4, 12, 2), (5, 12, 0), (2, 13, 0), (3, 13, 2), (4, 13, 0), (3, 14, 0)):
        dot(im, x, y, RIBBON[c])
    dot(im, 5, 11, RED[0])
    return im


def arrow_sheet():
    """The sheet the flying arrow is wrapped in, laid out like the game's: the side, the same mirrored, and the cross of the feathers."""
    im = Image.new("RGBA", (32, 32))
    rows = ("fFf.............", ".fFf..........sS", "", ".fFf..........tt", "fFf.............")
    side = Image.new("RGBA", (16, 5))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != ".":
                dot(side, x, y, {"f": RIBBON[1], "F": RIBBON[2], "s": SUGAR[1], "S": SUGAR[2], "t": SUGAR[0]}[c])
    for x in range(16):
        dot(side, x, 2, (RED[1] if x % 4 < 2 else CREAM[1]) if x < 13 else SUGAR[min(x - 13, 2)])
    im.paste(side, (0, 0))
    im.paste(side.transpose(Image.Transpose.FLIP_LEFT_RIGHT), (16, 0))
    for ox in (0, 5):
        for i in range(5):
            dot(im, ox + i, 7, RIBBON[1] if i in (0, 4) else RIBBON[2])
            dot(im, ox + 2, 5 + i, RIBBON[1] if i in (0, 4) else RIBBON[2])
        dot(im, ox + 2, 7, RED[1])
    return im


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2) + "\n", encoding="utf-8", newline="\n")


def save(im, path):
    path.parent.mkdir(parents=True, exist_ok=True)
    im.save(path)


def flat(name, im, parent, **more):
    save(surfaces.calm(im, name), ASSETS / f"textures/item/{name}.png")
    write(ASSETS / f"models/item/{name}.json", {"parent": parent, "textures": {"layer0": FB + "item/" + name}} | more)


def model(name):
    return {"type": "minecraft:model", "model": FB + "item/" + name}


def main():
    flat("candy_cane_arrow", arrow_item(), "minecraft:item/generated")
    write(ASSETS / "items/candy_cane_arrow.json", {"model": model("candy_cane_arrow")})
    save(arrow_sheet(), ASSETS / "textures/entity/projectiles/candy_cane_arrow.png")
    name = "gulch_longbow"
    # a hand's breadth longer than an ordinary bow, whoever holds it
    hold = {"rotation": [-80, 260, -40], "translation": [-1, -2, 2.5], "scale": [1.08, 1.08, 1.08]}
    first = {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.8, 0.8, 0.8]}
    flat(name, longbow(), "minecraft:item/bow", display={
        "thirdperson_righthand": hold, "thirdperson_lefthand": hold | {"rotation": [-80, -280, 40]},
        "firstperson_righthand": first, "firstperson_lefthand": first | {"rotation": [0, 90, -25]}})
    for i in range(3):
        flat(f"{name}_pulling_{i}", longbow(i), FB + "item/" + name)
    # drawn after thirty ticks, not after twenty
    write(ASSETS / f"items/{name}.json", {"model": {
        "type": "minecraft:condition", "property": "minecraft:using_item", "on_false": model(name),
        "on_true": {"type": "minecraft:range_dispatch", "property": "minecraft:use_duration", "scale": 0.0333333,
                    "entries": [{"threshold": 0.65, "model": model(name + "_pulling_1")}, {"threshold": 0.9, "model": model(name + "_pulling_2")}], "fallback": model(name + "_pulling_0")}}})
    write(DATA / "minecraft/tags/item/arrows.json", {"values": [FB + "candy_cane_arrow"]})
    print("the longbow and the candy cane arrow")


if __name__ == "__main__":
    main()
