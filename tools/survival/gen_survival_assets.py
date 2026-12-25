"""Art and data for the M3 survival systems: winter gear, comfort food, blizzard particles, warmth HUD.

    python -I tools/survival/gen_survival_assets.py

Writes (all deterministic):
  textures/item/<gear and food>.png            16x16 item icons
  textures/entity/equipment/humanoid[_leggings]/<asset>.png   armour layers (UVs follow vanilla leather/diamond)
  equipment/<asset>.json                       equipment asset definitions
  textures/particle/blizzard_flake_*.png, wind_streak_*.png + particles/*.json
  textures/gui/sprites/hud/heart_frost.png, thermometer.png, textures/misc/frost_vignette.png
  textures/mob_effect/frost_resistance.png, cozy_regeneration.png       18x18 status icons
  data/frostbound/data_maps/item/insulation.json, warming_food.json

Vanilla textures are read from the Minecraft client jar for UV layout and shading only.
"""
from __future__ import annotations

import io
import json
import math
import os
import random
import sys
import zipfile

from PIL import Image, ImageDraw, ImageFilter

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "textures"))
import surfaces  # noqa: E402

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "frostbound")
DATA = os.path.join(ROOT, "src", "main", "resources", "data", "frostbound")
JAR = os.path.join(os.path.expanduser("~"), ".gradle", "caches", "neoformruntime", "artifacts", "minecraft_26.4.1_client.jar")

_jar = zipfile.ZipFile(JAR)


def vanilla(path: str) -> Image.Image:
    return Image.open(io.BytesIO(_jar.read("assets/minecraft/textures/" + path))).convert("RGBA")


def hx(h: str, a: int = 255) -> tuple[int, int, int, int]:
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def lerp(c1, c2, t):
    return tuple(int(round(c1[i] + (c2[i] - c1[i]) * t)) for i in range(4))


def ramp(stops: list[str], t: float):
    t = max(0.0, min(1.0, t))
    seg = t * (len(stops) - 1)
    i = min(int(seg), len(stops) - 2)
    return lerp(hx(stops[i]), hx(stops[i + 1]), seg - i)


def save(img: Image.Image, *parts: str) -> None:
    path = os.path.join(ASSETS, *parts)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    if parts[1] == "item" or "equipment" in parts:
        img = surfaces.calm(img, parts[-1][:-4])
    img.save(path)


def write_json(path: str, obj) -> None:
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2)
        f.write("\n")


def from_mask(rows: list[str], colors: dict[str, str]) -> Image.Image:
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != "." and ch in colors:
                px[x, y] = hx(colors[ch])
    return img


def recolor(img: Image.Image, stops: list[str], vertical: list[str] | None = None, gain: float = 1.0) -> Image.Image:
    """Map luminance to a colour ramp; optionally blend a top-to-bottom hue ramp (for the aurora shimmer)."""
    out = img.copy()
    px = out.load()
    w, h = out.size
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
            c = ramp(stops, min(1.0, lum * gain))
            if vertical:
                tint = ramp(vertical, y / max(1, h - 1))
                c = lerp(c, (tint[0], tint[1], tint[2], c[3]), 0.62 * (0.35 + lum))
            px[x, y] = (c[0], c[1], c[2], a)
    return out


# ============================================================================================== item icons
def icons() -> dict[str, Image.Image]:
    out: dict[str, Image.Image] = {}
    out["red_pom_pom_beanie"] = from_mask([
        "................",
        "......ww........",
        ".....wWWw.......",
        "......ww........",
        ".....rrrr.......",
        "...rrRrrRrr.....",
        "..rRrrRrrRrr....",
        "..rrRrrRrrRr....",
        ".rRrrRrrRrrRr...",
        ".rrRrrRrrRrrr...",
        ".wwwwwwwwwwww...",
        ".WwWwWwWwWwWw...",
        ".wwwwwwwwwwww...",
        "................",
        "................",
        "................",
    ], {"r": "c8202f", "R": "e33b47", "w": "e9e4dc", "W": "ffffff"})
    out["santa_hat"] = from_mask([
        "................",
        "...........ww...",
        "..........wWWw..",
        "..........wWWw..",
        "........rr.ww...",
        ".......rRrr.....",
        "......rRrrr.....",
        ".....rRrrrr.....",
        "....rRrrrrrr....",
        "...rRrrrrrrrr...",
        "..rRrrrrrrrrrd..",
        ".wwWwwWwwWwwWw..",
        ".WwwwWwwwWwwww..",
        ".wwwWwwWwwwWww..",
        "................",
        "................",
    ], {"r": "c8202f", "R": "e64553", "d": "8e1420", "w": "e9e4dc", "W": "ffffff"})
    out["fur_trapper_hat"] = from_mask([
        "................",
        "................",
        ".....bbbbbb.....",
        "....bBbbbbBb....",
        "...bbbbbbbbbb...",
        "...bBbbbbbbBb...",
        "..ffFfffFfffFf..",
        "..fFffFffFffff..",
        "..ff........ff..",
        "..fF........Ff..",
        "..ff........ff..",
        "..fF........Ff..",
        "...f........f...",
        "................",
        "................",
        "................",
    ], {"b": "6b4426", "B": "8a5a34", "f": "e8dcc2", "F": "c9b28c"})
    out["elf_cap"] = from_mask([
        "................",
        "............yY..",
        "...........gyy..",
        "..........gG....",
        ".........gGg....",
        "........gGgg....",
        ".......gGggg....",
        "......gGgggg....",
        ".....gGggggg....",
        "....gGgggggg....",
        "...rRrRrRrRrr...",
        "...rrrrrrrrrr...",
        "....r.r..r.r....",
        "................",
        "................",
        "................",
    ], {"g": "1f8a3c", "G": "38b356", "r": "c8202f", "R": "e64553", "y": "f2c230", "Y": "fff0a0"})
    out["woolen_ear_flap_hat"] = from_mask([
        "................",
        ".......ww.......",
        ".....bbbbbb.....",
        "....bBbbbbBb....",
        "...wwwwwwwwww...",
        "...bbBbbbBbbb...",
        "...bBbbbBbbBb...",
        "...wWwWwWwWww...",
        "...bb......bb...",
        "...bB......Bb...",
        "...bb......bb...",
        "....w......w....",
        "....w......w....",
        "....W......W....",
        "................",
        "................",
    ], {"b": "2f5fb8", "B": "4b7fd8", "w": "e9e4dc", "W": "ffffff"})
    out["fur_lined_parka"] = from_mask([
        "................",
        "....ffffffff....",
        "..bbfFffffFfbb..",
        ".bbBbbbtbbbbBbb.",
        ".bBbbbbtbbbbbBb.",
        ".bbb.bbtbbb.bbb.",
        ".bBb.bbgbbb.bBb.",
        ".bbb.bbtbbb.bbb.",
        ".fff.bbtbbb.fff.",
        ".....bbgbbb.....",
        ".....bbtbbb.....",
        ".....bbtbbb.....",
        ".....ffffff.....",
        ".....FfFfFf.....",
        "................",
        "................",
    ], {"b": "7a4a2a", "B": "98603a", "f": "efe6d2", "F": "cdbb98", "t": "4a2a16", "g": "f2c230"})
    out["fur_lined_trousers"] = from_mask([
        "................",
        "....bbbbbbbb....",
        "....bBbbbbBb....",
        "....bbbttbbb....",
        "....bbb..bbb....",
        "....bBb..bBb....",
        "....bbb..bbb....",
        "....bbb..bbb....",
        "....bBb..bBb....",
        "....bbb..bbb....",
        "....fff..fff....",
        "....FfF..FfF....",
        "................",
        "................",
        "................",
        "................",
    ], {"b": "5b4636", "B": "77604c", "t": "3a2a1e", "f": "efe6d2", "F": "cdbb98"})
    out["fur_lined_boots"] = from_mask([
        "................",
        "................",
        "................",
        "................",
        "..ffff...ffff...",
        "..FfFf...FfFf...",
        "..bbbb...bbbb...",
        "..bBbb...bBbb...",
        "..bbbb...bbbb...",
        "..bbbbbb.bbbbbb.",
        "..bBbbbb.bBbbbb.",
        "..dddddd.dddddd.",
        "................",
        "................",
        "................",
        "................",
    ], {"b": "6b4426", "B": "8a5a34", "d": "3a2414", "f": "efe6d2", "F": "cdbb98"})
    out["snowshoes"] = from_mask([
        "................",
        "....wwww........",
        "...wsSsSw.......",
        "..wSsSsSsw......",
        "..wsSsSsSw......",
        "..wSsSsSsw.wwww.",
        "..wsSlSsSwwsSsSw",
        "..wSsllsSwSsSsSw",
        "...wsSsSwwsSlSsw",
        "...wSsSsw.wsllSw",
        "....wsSw..wSsSsw",
        ".....ww...wsSsSw",
        "...........wSsw.",
        "............ww..",
        "................",
        "................",
    ], {"w": "8a5a34", "s": "d9cfb8", "S": "b8ab8e", "l": "5a3a22"})

    aurora_ramp = ["120a2e", "28307e", "2f8fc0", "6ff0d0", "e8fff8"]
    shimmer = ["5ff0b0", "6fb0ff", "c070ff"]
    for piece in ("helmet", "chestplate", "leggings", "boots"):
        base = vanilla(f"item/diamond_{piece}.png")
        out[f"aurora_infused_{piece}"] = recolor(base, aurora_ramp, shimmer, gain=1.05)
    template = vanilla("item/netherite_upgrade_smithing_template.png")
    out["aurora_upgrade_smithing_template"] = recolor(template, ["101a2e", "23406e", "3fa4c0", "a8f4ec", "ffffff"], shimmer, 1.15)

    out["gingerbread_cookie"] = from_mask([
        "......####......",
        ".....#oooo#.....",
        "....#o+oooo#....",
        "....#oxooox#....",
        "....#oo@@oo#....",
        ".####oooooo####.",
        "#o@ooooRooooo@o#",
        "#oo@oooRoooo@oo#",
        ".###oooooooo###.",
        "....#ooGooo#....",
        "....#oooooo#....",
        "...#ooo##ooo#...",
        "...#@@o##o@@#...",
        "..#ooo#..#ooo#..",
        "..#oo#....#oo#..",
        "...##......##...",
    ], {"#": "622a26", "o": "db7c37", "+": "ffbd71", "x": "231626", "@": "fff7df", "R": "e22241", "G": "00834e"})
    out["roast_goose"] = from_mask([
        "................",
        "................",
        "............cc..",
        "....hhhh....cCc.",
        "..hhHHHhhh..cC..",
        ".hHHHhhhhhhgg...",
        ".hHhhhhhhhggd...",
        "hhhhhgghhggggd..",
        "ghhhggHhhgggdd..",
        "gghhghHhggggd...",
        ".gggghhggggdd.r.",
        "l.dggggggddd.rrl",
        "Llpdddddddppllr.",
        ".Ppppppppppppp..",
        "..PPPPPPPPPPP...",
        "................",
    ], {"h": "b8692f", "H": "d08a48", "g": "9c5424", "d": "743a18", "c": "ebe4d6", "C": "c9bfae", "p": "d8dae2", "P": "9a9eae", "l": "4c7a3f",
        "L": "38602f", "r": "b23440"})
    out["mulled_cider"] = from_mask([
        "................",
        "......kk........",
        "......kk...s....",
        ".....gkkg..s....",
        ".....g..g..s....",
        "....g....g.s....",
        "...gaaaaaag.....",
        "...gaAaaoag.....",
        "...gaaaoOog.....",
        "...gaaaaoag.....",
        "...gaaaaaag.....",
        "....gaaaag......",
        ".....gggg.......",
        "................",
        "................",
        "................",
    ], {"g": "cfe7ef", "k": "8a5a34", "a": "b8561c", "A": "e08a3a", "o": "f29a1e", "O": "ffd060", "s": "7a3a1a"})
    out["winter_charm"] = winter_charm()
    return out


def winter_charm() -> Image.Image:
    """A gold-rimmed ice medallion with a white snowflake, hung on a red cord."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    cord, cord_hi = hx("9e1b2a"), hx("d8343f")
    for i, (x, y) in enumerate([(2, 0), (3, 1), (3, 2), (4, 3), (5, 4), (6, 5), (13, 0), (12, 1), (12, 2), (11, 3), (10, 4), (9, 5)]):
        px[x, y] = cord_hi if i % 3 == 0 else cord
    cx, cy, r = 7.5, 10.0, 4.6
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            if d <= r - 1.2:
                px[x, y] = lerp(hx("bfefff"), hx("4a9fd8"), min(1.0, (x - cx + y - cy + 5) / 10))
            elif d <= r:
                px[x, y] = hx("ffd257") if (x + y) % 3 else hx("b07a1e")
    px[7, 5], px[8, 5] = hx("ffd257"), hx("b07a1e")  # bail
    for x, y in [(7, 7), (8, 7), (7, 8), (8, 8), (7, 9), (8, 9), (7, 10), (8, 10), (7, 11), (8, 11), (7, 12), (8, 12),
                 (5, 8), (6, 9), (10, 8), (9, 9), (5, 12), (6, 11), (10, 12), (9, 11)]:
        px[x, y] = hx("ffffff")
    px[5, 10], px[10, 10] = hx("ffffff"), hx("ffffff")
    return img


def mob_effects() -> None:
    """18x18 status icons for the inventory and the top-right effect list."""
    frost = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    px = frost.load()
    for k in range(6):
        ang = math.pi / 2 + k * math.pi / 3
        dx, dy = math.cos(ang), -math.sin(ang)
        for i in range(0, 33):
            t = i / 4
            x, y = round(8.5 + dx * t), round(8.5 + dy * t)
            px[x, y] = hx("e9fbff") if t < 6 else hx("8fe3ff")
        for side in (-1, 1):  # V branches two thirds out
            bx, by = 8.5 + dx * 5, 8.5 + dy * 5
            ba = ang + side * math.pi / 4
            for i in range(1, 9):
                t = i / 4
                x, y = round(bx + math.cos(ba) * t), round(by - math.sin(ba) * t)
                if 0 <= x < 18 and 0 <= y < 18:
                    px[x, y] = hx("bdf1ff")
    outline = frost.copy()
    op, fp = outline.load(), frost.load()
    for y in range(18):
        for x in range(18):
            if fp[x, y][3] == 0 and any(0 <= x + a < 18 and 0 <= y + b < 18 and fp[x + a, y + b][3] > 0
                                        for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                op[x, y] = hx("1d3d63")
    px = outline.load()
    px[8, 8], px[9, 9], px[8, 9], px[9, 8] = (hx("ffffff"),) * 4
    save(outline, "textures", "mob_effect", "frost_resistance.png")

    cozy = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    px = cozy.load()
    rim, mug, mug_hi, cocoa = hx("3a1d12"), hx("b8562a"), hx("e07a3c"), hx("6b3416")
    for y in range(8, 16):
        for x in range(3, 12):
            edge = x in (3, 11) or y == 15
            px[x, y] = rim if edge else (mug_hi if x == 5 else mug)
    for x in range(4, 11):
        px[x, 8] = cocoa
    px[4, 8], px[10, 8] = hx("f2d6b0"), hx("f2d6b0")
    for x, y in [(12, 10), (13, 10), (14, 11), (14, 12), (13, 13), (12, 13)]:
        px[x, y] = rim
    for i, (x, y) in enumerate([(5, 6), (6, 5), (5, 4), (6, 3), (8, 6), (9, 5), (8, 4), (9, 3), (9, 2)]):
        px[x, y] = hx("ffffff", 200 if i % 2 else 140)
    for x, y in [(12, 2), (14, 2), (11, 3), (12, 3), (13, 3), (14, 3), (15, 3), (12, 4), (13, 4), (14, 4), (13, 5)]:
        px[x, y] = hx("ff4d6d")
    px[12, 3] = hx("ffb3c1")
    save(cozy, "textures", "mob_effect", "cozy_regeneration.png")


# ============================================================================================== armour layers
HEAD_SIDES = [(0, 8), (8, 8), (16, 8), (24, 8)]          # right, front, left, back (8x8 each)
HEAD_TOP = (8, 0)


def blank() -> Image.Image:
    return Image.new("RGBA", (64, 32), (0, 0, 0, 0))


def fill_rect(img, x, y, w, h, color_fn):
    px = img.load()
    for yy in range(y, y + h):
        for xx in range(x, x + w):
            c = color_fn(xx - x, yy - y)
            if c is not None:
                px[xx, yy] = c


def hat_layer(main: str, light: str, brim: str, brim_light: str, rows: int = 5, brim_rows: int = 1,
              pom: str | None = None, pom_at: tuple[int, int] = (3, 3), flaps: str | None = None,
              stripe_row: int | None = None, stripe: str | None = None) -> Image.Image:
    img = blank()
    rnd = random.Random(main + brim)

    def knit(dx, dy):
        base = lerp(hx(main), hx(light), 0.55) if dx % 3 == 1 else hx(main)
        return lerp(base, (0, 0, 0, 255), 0.08 * rnd.random())

    for sx, sy in HEAD_SIDES:
        fill_rect(img, sx, sy, 8, rows, knit)
        if stripe_row is not None and stripe:
            fill_rect(img, sx, sy + stripe_row, 8, 1, lambda dx, dy: hx(stripe))
        fill_rect(img, sx, sy + rows, 8, brim_rows, lambda dx, dy: hx(brim_light) if (dx + dy) % 2 else hx(brim))
    fill_rect(img, *HEAD_TOP, 8, 8, knit)
    if flaps:
        # ear flaps on the right and left faces, hanging past the brim to the jaw
        for sx in (0, 16):
            fill_rect(img, sx + 2, 8 + rows, 4, 8 - rows, lambda dx, dy: hx(flaps) if dy < 8 - rows - 1 else hx(brim_light))
    if pom:
        px = img.load()
        tx, ty = HEAD_TOP
        for dx, dy in [(0, 0), (1, 0), (0, 1), (1, 1)]:
            px[tx + pom_at[0] + dx, ty + pom_at[1] + dy] = hx(pom)
    return img


def tint_layer(base: Image.Image, stops: list[str], keep: set[tuple[int, int, int, int]] | None = None,
               vertical: list[str] | None = None, gain: float = 1.0) -> Image.Image:
    return recolor(base, stops, vertical, gain)


def region_mask(img: Image.Image, keep_regions: list[tuple[int, int, int, int]]) -> Image.Image:
    """Clear every pixel outside the given (x, y, w, h) regions."""
    out = blank()
    for x, y, w, h in keep_regions:
        out.paste(img.crop((x, y, x + w, y + h)), (x, y))
    return out


def fur_layers() -> tuple[Image.Image, Image.Image, Image.Image]:
    leather = vanilla("entity/equipment/humanoid/leather.png")
    leggings = vanilla("entity/equipment/humanoid_leggings/leather.png")
    brown = ["2e1a0e", "5a3520", "7a4a2a", "a06a40", "c89060"]
    fur = ["8c7a5c", "cdbb98", "efe6d2", "fffaf0"]

    parka = region_mask(tint_layer(leather, brown), [(16, 16, 40, 16)])   # body + arms only
    px = parka.load()
    for x in range(16, 56):
        for y in (30, 31):                       # hem and cuffs
            if px[x, y][3]:
                px[x, y] = ramp(fur, 0.55 + 0.35 * ((x + y) % 2))
    for x in range(20, 28):                      # collar on the front, top of the back
        if px[x, 20][3]:
            px[x, 20] = ramp(fur, 0.7)
    for x in range(32, 40):
        if px[x, 20][3]:
            px[x, 20] = ramp(fur, 0.6)
    for y in range(21, 30):                      # placket with gold toggles
        if px[24, y][3]:
            px[24, y] = hx("3a2212")
            if y % 3 == 0:
                px[23, y] = hx("f2c230")

    boots = region_mask(tint_layer(leather, brown), [(0, 16, 16, 16)])
    bx = boots.load()
    top = min((y for y in range(16, 32) for x in range(16) if y >= 20 and bx[x, y][3]), default=26)
    for x in range(0, 16):
        for y in (top, top + 1):
            if bx[x, y][3]:
                bx[x, y] = ramp(fur, 0.6 + 0.3 * ((x + y) % 2))
    humanoid = Image.alpha_composite(parka, boots)

    trousers = tint_layer(leggings, ["231912", "3e2e22", "5b4636", "77604c", "9a8068"])
    tx = trousers.load()
    for x in range(64):
        for y in (30, 31):
            if tx[x, y][3] and x < 16:
                tx[x, y] = ramp(fur, 0.6 + 0.3 * ((x + y) % 2))
    return humanoid, trousers, boots


def snowshoe_layer() -> Image.Image:
    leather = vanilla("entity/equipment/humanoid/leather.png")
    shoes = region_mask(tint_layer(leather, ["3a2414", "6b4426", "8a5a34", "b07a48"]), [(0, 16, 16, 16)])
    px = shoes.load()
    for x in range(8, 12):                       # the sole: woven rawhide on a wooden frame
        for y in range(16, 20):
            px[x, y] = hx("8a5a34") if x in (8, 11) or y in (16, 19) else (hx("d9cfb8") if (x + y) % 2 else hx("b8ab8e"))
    for x in range(0, 16):                       # lacing across the instep
        for y in range(26, 32):
            if px[x, y][3] and (x + y) % 3 == 0:
                px[x, y] = hx("d9cfb8")
    return shoes


def aurora_layers() -> tuple[Image.Image, Image.Image]:
    stops = ["120a2e", "28307e", "2f8fc0", "6ff0d0", "e8fff8"]
    shimmer = ["5ff0b0", "6fb0ff", "c070ff"]
    hum = tint_layer(vanilla("entity/equipment/humanoid/diamond.png"), stops, vertical=shimmer, gain=1.05)
    leg = tint_layer(vanilla("entity/equipment/humanoid_leggings/diamond.png"), stops, vertical=shimmer, gain=1.05)
    for img in (hum, leg):                       # thin gold trim along the edges of each face
        px = img.load()
        w, h = img.size
        src = img.copy().load()
        for y in range(h):
            for x in range(w):
                if not src[x, y][3]:
                    continue
                # gold piping along the top and bottom edge of every face
                edge = any(not (0 <= y + dy < h) or not src[x, y + dy][3] for dy in (1, -1))
                if edge:
                    px[x, y] = hx("f2c230") if (x // 2) % 3 else hx("b07a12")
    return hum, leg


# ============================================================================================== particles, HUD
def particles() -> None:
    flakes = [
        ["..W..", ".WwW.", "WwWwW", ".WwW.", "..W.."],
        ["W...W", ".W.W.", "..W..", ".W.W.", "W...W"],
        [".W.", "WWW", ".W."],
        ["..W...", "W.W.W.", ".WWW..", "WWWWWW", ".WWW..", "W.W.W."],
    ]
    names = []
    for i, rows in enumerate(flakes):
        img = Image.new("RGBA", (8, 8), (0, 0, 0, 0))
        px = img.load()
        oy = (8 - len(rows)) // 2
        for y, row in enumerate(rows):
            ox = (8 - len(row)) // 2
            for x, ch in enumerate(row):
                if ch == "W":
                    px[ox + x, oy + y] = (255, 255, 255, 240)
                elif ch == "w":
                    px[ox + x, oy + y] = (210, 236, 255, 220)
        save(img, "textures", "particle", f"blizzard_flake_{i}.png")
        names.append(f"frostbound:blizzard_flake_{i}")
    write_json(os.path.join(ASSETS, "particles", "blizzard_flake.json"), {"textures": names})

    names = []
    for i in range(2):
        img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        px = img.load()
        y = 7 + i
        for x in range(16):
            a = int(200 * math.sin(math.pi * x / 15) ** 0.8)
            px[x, y] = (255, 255, 255, a)
            if 3 < x < 12:
                px[x, y + (1 if i == 0 else -1)] = (230, 244, 255, a // 3)
        save(img, "textures", "particle", f"wind_streak_{i}.png")
        names.append(f"frostbound:wind_streak_{i}")
    write_json(os.path.join(ASSETS, "particles", "wind_streak.json"), {"textures": names})


def hud() -> None:
    heart = vanilla("gui/sprites/hud/heart/full.png")
    frost = Image.new("RGBA", heart.size, (0, 0, 0, 0))
    hp, fp = heart.load(), frost.load()
    rnd = random.Random("heart_frost")
    for y in range(heart.size[1]):
        for x in range(heart.size[0]):
            if hp[x, y][3] == 0:
                continue
            edge = any(not (0 <= x + dx < 9 and 0 <= y + dy < 9) or hp[x + dx, y + dy][3] == 0
                       for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            if edge:
                fp[x, y] = (220, 244, 255, 235)
            elif (x * 3 + y * 5) % 7 == 0 or rnd.random() < 0.25:
                fp[x, y] = (170, 226, 255, 170)
            else:
                fp[x, y] = (120, 196, 240, 80)
    save(frost, "textures", "gui", "sprites", "hud", "heart_frost.png")

    t = Image.new("RGBA", (7, 13), (0, 0, 0, 0))
    px = t.load()
    glass, rim, tick = (235, 244, 255, 255), (60, 72, 96, 255), (200, 210, 225, 255)
    for y in range(0, 9):
        px[2, y] = rim
        px[4, y] = rim
    px[3, 0] = rim
    for x, y in [(1, 9), (1, 10), (1, 11), (5, 9), (5, 10), (5, 11), (2, 12), (3, 12), (4, 12), (2, 8), (4, 8)]:
        px[x, y] = rim
    for y in (2, 4, 6):
        px[5, y] = tick
    px[3, 1] = (0, 0, 0, 0)
    px[2, 1] = glass
    save(t, "textures", "gui", "sprites", "hud", "thermometer.png")

    # frost vignette: crystalline rime that gathers at the screen edges and leaves the middle clear.
    # The texture is stretched over the whole screen, so every fern stays within the outer ~12%.
    size = 512
    rnd = random.Random("frost_vignette")
    base = Image.new("L", (size, size), 0)
    bp = base.load()
    for y in range(size):
        for x in range(size):
            nx, ny = (x - size / 2) / (size / 2), (y - size / 2) / (size / 2)
            d = (abs(nx) ** 4 + abs(ny) ** 4) ** 0.25
            v = max(0.0, (d - 0.8) / 0.2)
            bp[x, y] = int(215 * min(1.0, v ** 1.8))
    draw = ImageDraw.Draw(base)
    for _ in range(320):  # short frost ferns growing inward from the edges
        side = rnd.randrange(4)
        s = rnd.random() * size
        x, y = [(s, 0), (size - 1, s), (s, size - 1), (0, s)][side]
        ang = [math.pi / 2, math.pi, -math.pi / 2, 0][side] + rnd.uniform(-0.6, 0.6)
        length = int(rnd.uniform(10, 40))
        for step in range(length):
            nx2, ny2 = x + math.cos(ang) * 1.5, y + math.sin(ang) * 1.5
            fade = 1.0 - step / length
            draw.line([(x, y), (nx2, ny2)], fill=int(90 + 140 * fade), width=1)
            if step % 5 == 2 and step < length - 3:
                for sgn in (-1, 1):
                    ba = ang + sgn * 0.85
                    reach = 3 + 5 * fade
                    draw.line([(nx2, ny2), (nx2 + math.cos(ba) * reach, ny2 + math.sin(ba) * reach)],
                              fill=int(70 + 120 * fade), width=1)
            x, y = nx2, ny2
            ang += rnd.uniform(-0.12, 0.12)
    base = base.filter(ImageFilter.GaussianBlur(0.7))
    vig = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    vp, bp = vig.load(), base.load()
    for y in range(size):
        for x in range(size):
            a = bp[x, y]
            if a:
                vp[x, y] = (232, 246, 255, min(235, a))
    save(vig, "textures", "misc", "frost_vignette.png")


# ============================================================================================== data
INSULATION = {
    "minecraft:leather_helmet": 2, "minecraft:leather_chestplate": 3, "minecraft:leather_leggings": 2,
    "minecraft:leather_boots": 1, "minecraft:carved_pumpkin": 1,
    "frostbound:red_pom_pom_beanie": 4, "frostbound:santa_hat": 5, "frostbound:fur_trapper_hat": 6,
    "frostbound:elf_cap": 3, "frostbound:woolen_ear_flap_hat": 5,
    "frostbound:fur_lined_parka": 7, "frostbound:fur_lined_trousers": 4, "frostbound:fur_lined_boots": 3,
    "frostbound:snowshoes": 2, "frostbound:captain_tricorn": 6,
    "frostbound:aurora_infused_helmet": 5, "frostbound:aurora_infused_chestplate": 7,
    "frostbound:aurora_infused_leggings": 5, "frostbound:aurora_infused_boots": 3,
}
WARMING_FOOD = {
    "frostbound:hot_cocoa_mug": 35, "frostbound:mulled_cider": 30, "frostbound:roast_goose": 20,
    "frostbound:peppermint_bark": 10, "frostbound:gingerbread_cookie": 5,
    "minecraft:mushroom_stew": 10, "minecraft:rabbit_stew": 15, "minecraft:beetroot_soup": 10,
    "minecraft:suspicious_stew": 8, "minecraft:baked_potato": 4, "minecraft:honey_bottle": 6, "minecraft:cooked_porkchop": 3,
    "frostbound:marshmallow": 2, "frostbound:toasted_marshmallow_skewer": 20, "frostbound:campfire_smore": 100, "frostbound:caramel_apple": 12, "frostbound:golden_truffle": 40,
    "frostbound:rainbow_nectar": 15, "frostbound:sugar_rush_elixir": 10, "frostbound:mint_rush_tonic": 10, "frostbound:chocolate_bucket": 100, "frostbound:syrup_bucket": 40,
}


def data() -> None:
    write_json(os.path.join(DATA, "data_maps", "item", "insulation.json"), {"values": INSULATION})
    write_json(os.path.join(DATA, "data_maps", "item", "warming_food.json"), {"values": WARMING_FOOD})


def equipment(name: str, leggings: bool) -> None:
    layers = {"humanoid": [{"texture": f"frostbound:{name}"}]}
    if leggings:
        layers["humanoid_leggings"] = [{"texture": f"frostbound:{name}"}]
    write_json(os.path.join(ASSETS, "equipment", name + ".json"), {"layers": layers})


def main() -> None:
    for name, img in icons().items():
        save(img, "textures", "item", name + ".png")

    hats = {
        "red_pom_pom_beanie": hat_layer("c8202f", "e33b47", "e9e4dc", "ffffff", rows=4, brim_rows=2, pom="ffffff"),
        "santa_hat": hat_layer("c8202f", "e64553", "e9e4dc", "ffffff", rows=5, brim_rows=1, pom="ffffff", pom_at=(5, 5)),
        "fur_trapper_hat": hat_layer("6b4426", "8a5a34", "e8dcc2", "c9b28c", rows=4, brim_rows=1, flaps="e8dcc2"),
        "elf_cap": hat_layer("1f8a3c", "38b356", "c8202f", "e64553", rows=5, brim_rows=1, pom="f2c230", pom_at=(3, 3)),
        "woolen_ear_flap_hat": hat_layer("2f5fb8", "4b7fd8", "e9e4dc", "ffffff", rows=4, brim_rows=1, flaps="2f5fb8",
                                         stripe_row=2, stripe="e9e4dc", pom="ffffff"),
    }
    for name, img in hats.items():
        save(img, "textures", "entity", "equipment", "humanoid", name + ".png")
        equipment(name, False)

    fur_h, fur_l, _ = fur_layers()
    save(fur_h, "textures", "entity", "equipment", "humanoid", "fur_lined.png")
    save(fur_l, "textures", "entity", "equipment", "humanoid_leggings", "fur_lined.png")
    equipment("fur_lined", True)
    save(snowshoe_layer(), "textures", "entity", "equipment", "humanoid", "snowshoes.png")
    equipment("snowshoes", False)
    au_h, au_l = aurora_layers()
    save(au_h, "textures", "entity", "equipment", "humanoid", "aurora_infused.png")
    save(au_l, "textures", "entity", "equipment", "humanoid_leggings", "aurora_infused.png")
    equipment("aurora_infused", True)

    particles()
    hud()
    mob_effects()
    data()
    print("survival assets written")


if __name__ == "__main__":
    main()
