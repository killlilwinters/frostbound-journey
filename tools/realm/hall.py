"""Cuts Astra's Great Workshop Hall (floor, inner walls, furniture and ceiling, nothing outside) out of the old Citadel template
and stores it as text for `castle/SantaCitadel`, which builds the new castle around it.

    python -I tools/realm/hall.py
Format: size and origin, palette size, palette, then one run-length line per column (x, then z), bottom to top: `count*id`.
"""
import gzip
import io
import os
import struct
import sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
sys.path.insert(0, os.path.join(ROOT, "tools", "spatial_blueprints"))
import fix_palette_26_4 as nbt  # noqa: E402

SOURCE = os.path.join(ROOT, "tools", "realm", "great_hall_core.nbt")
OUT = os.path.join(ROOT, "src", "main", "resources", "data", "frostbound", "citadel", "hall.txt")
TEMPLATE_AT = (-26, 82, -27)          # where the old layout put the template
X0, X1, Y0, Y1, Z0, Z1 = -25, 25, 90, 130, -6, 55
SHIFT = (0, -90, -4)                  # to the citadel's own coordinates


def read(path):
    f = io.BytesIO(gzip.open(path).read())
    kind = f.read(1)[0]
    f.read(struct.unpack(">H", f.read(2))[0])
    return {k: v for k, v in nbt._read(f, kind)}


def plain(tag):
    return {k: v[1] for k, v in tag}


def spec(entry):
    e = plain(entry)
    name = e["id"].removeprefix("minecraft:")
    props = " ".join(f"{k}={v[1]}" for k, v in sorted(e.get("properties", [])))
    return "air" if name in ("structure_block", "structure_void") else (name + " " + props).strip()


def main():
    root = read(SOURCE)
    palette = [spec(e) for e in root["palette"][1][1]]
    grid = {}
    for block in root["blocks"][1][1]:
        b = plain(block)
        x, y, z = (p + o for p, o in zip(b["pos"][1], TEMPLATE_AT))
        grid[x, y, z] = palette[b["state"]]
    # The roof line of an ordinary bay; whatever rises above it belongs to the old outside.
    top = {x: max((y for y in range(Y0, 140) if grid.get((x, y, 20), "air").startswith("deepslate_tiles")), default=113) for x in range(X0, X1 + 1)}
    used, lines = ["air"], []
    for x in range(X0, X1 + 1):
        for z in range(Z0, Z1 + 1):
            runs = []
            for y in range(Y0, Y1 + 1):
                s = grid.get((x, y, z), "air") if y <= top[x] else None
                if s is not None and s not in used:
                    used.append(s)
                i = -1 if s is None else used.index(s)
                if runs and runs[-1][1] == i:
                    runs[-1][0] += 1
                else:
                    runs.append([1, i])
            lines.append(" ".join(f"{n}*{i}" for n, i in runs))
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    head = [f"{X1 - X0 + 1} {Y1 - Y0 + 1} {Z1 - Z0 + 1} {X0 + SHIFT[0]} {Y0 + SHIFT[1]} {Z0 + SHIFT[2]}", str(len(used))]
    with open(OUT, "w", encoding="utf8", newline="\n") as f:
        f.write("\n".join(head + used + lines) + "\n")
    print(OUT, len(used), "blocks,", os.path.getsize(OUT) // 1024, "KB", {x: top[x] - 90 for x in (0, 12, 24, 25)})


if __name__ == "__main__":
    main()
