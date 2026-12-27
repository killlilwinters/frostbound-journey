"""Lays every full block's texture out as it lies in the world and measures how well it joins its neighbours.

Usage: check_tiles.py [sheet prefix]. Prints what fails and exits with 1; with a prefix it also draws contact sheets of every block.

A block fails when its seams stand out: the step across the edge to the next block (any of its textures, turned as its block state allows) is much larger than
the steps between pixels inside it. Blocks with a frame are meant to show it and are listed in FRAMED. A cube that is turned at random fails at once unless its
texture looks the same from every side: its strokes would run every way.
"""
import glob
import json
import os
import random
import sys

import numpy as np
from PIL import Image, ImageDraw

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
A = os.path.join(ROOT, "src/main/resources/assets/frostbound")
# Boxes, panes, masonry, machines and what wears a cap of snow: the edge is part of the design.
FRAMED = ("_gift_block", "_glass", "ornament_cap", "_bricks", "_planks", "toy_", "santa_ice_cage", "candlelit", "brass_block", "clockwork_block", "workshop", "runic_",
          "glazed_", "alphabet", "holiday_pumpkin", "icing_snow_side", "clock", "vent", "pipe", "crate", "wafer", "gumdrop_button", "chocolate", "_tiles", "star_block",
          "carved_terrace_stone", "tuning_stone", "bookshelf", "greenhouse_frame", "ashlar", "flagstone", "star_chart_tile", "storybook_page", "bound_pages_slope",
          "copper_pump", "sugar_grass_side", "toasted_marshmallow_block")
CUBES = ("cube_all", "cube_column", "cube_bottom_top", "cube", "cube_top", "cube_column_horizontal", "leaves")


def load(name: str) -> np.ndarray | None:
    path = os.path.join(A, "textures", name.split(":")[-1] + ".png")
    if not name.startswith("frostbound:") or not os.path.exists(path):
        return None
    im = Image.open(path).convert("RGBA")
    return np.asarray(im.crop((0, 0, im.width, im.width)), dtype=float)


def cube_textures(model: str) -> list[str]:
    """The side and top textures of a model that fills its block, or nothing."""
    path = os.path.join(A, "models", model.split(":")[-1] + ".json")
    if not os.path.exists(path):
        return []
    m = json.load(open(path, encoding="utf8"))
    t = m.get("textures", {})
    full = m.get("parent", "").split("/")[-1] in CUBES or any(e["from"] == [0, 0, 0] and e["to"] == [16, 16, 16] for e in m.get("elements", []))
    return [v for k, v in t.items() if k != "particle" and isinstance(v, str)] if full else []


def seam(a: np.ndarray, b: np.ndarray, down: bool) -> tuple[float, float]:
    """The mean step from a into its neighbour b, and the mean step between rows inside a."""
    flat = lambda p: p[..., :3] * (p[..., 3:] / 255)  # noqa: E731
    a, b = flat(a), flat(b)
    if not down:
        a, b = a.transpose(1, 0, 2), b.transpose(1, 0, 2)
    return float(np.abs(a[-1] - b[0]).mean()), float(np.abs(np.diff(a, axis=0)).mean())


def main() -> int:
    bad, shown = [], []
    for path in sorted(glob.glob(os.path.join(A, "blockstates", "*.json"))):
        name = os.path.basename(path)[:-5]
        for key, var in json.load(open(path, encoding="utf8")).get("variants", {}).items():
            many = var if isinstance(var, list) else [var]
            faces = [cube_textures(v["model"]) if "model" in v else [] for v in many]                 # models of our own (joined glass, by year) are looked at elsewhere
            if not all(faces):
                continue
            turned = len({(v.get("x", 0), v.get("y", 0)) for v in many}) > 1
            for slot in range(len(faces[0])):
                tiles = [t for t in (load(f[min(slot, len(f) - 1)]) for f in faces) if t is not None]
                if not tiles or any(s[0] == faces[0][slot] for s in shown):
                    continue
                shown.append((faces[0][slot], tiles, turned))
                if turned and any(np.abs(t - np.rot90(t)).mean() > 6 for t in tiles):
                    bad.append(f"{name}: turned at random, but its texture has a direction")
                if any(part in faces[0][slot] for part in FRAMED):
                    continue
                for down in (True, False):
                    pairs = [seam(a, b, down) for a in tiles for b in tiles]
                    step, inner = max(p[0] for p in pairs), np.mean([p[1] for p in pairs])
                    if step > 2.2 * inner + 5:
                        bad.append(f"{faces[0][slot].split('/')[-1]}: seam {'below' if down else 'beside'} {step:.0f}, inside {inner:.0f}")
            break
    print(f"{len(shown)} textures of full blocks, {len(bad)} complaints")
    print("\n".join(bad))
    if len(sys.argv) > 1:
        rng, per, cell = random.Random(1), 24, 320
        for page in range(0, len(shown), per):
            sheet = Image.new("RGB", (6 * cell, 4 * (cell + 14)), (24, 26, 34))
            pen = ImageDraw.Draw(sheet)
            for i, (name, tiles, turned) in enumerate(shown[page:page + per]):
                w = tiles[0].shape[0]
                field = Image.new("RGB", (w * 5, w * 5), (70, 80, 100))
                for x in range(5):
                    for y in range(5):
                        t = Image.fromarray(np.rot90(rng.choice(tiles), rng.randrange(4) if turned else 0).astype("uint8"))
                        field.paste(t, (x * w, y * w), t)
                at = (i % 6 * cell, i // 6 * (cell + 14))
                sheet.paste(field.resize((cell - 4, cell - 4), Image.NEAREST), (at[0], at[1] + 14))
                pen.text((at[0] + 2, at[1] + 1), name.split("/")[-1] + (" (turned)" if turned else ""), fill=(230, 230, 230))
            sheet.save(f"{sys.argv[1]}_{page // per}.png")
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
