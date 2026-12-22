"""Upgrades structure-template palettes to the Minecraft 26.4 (DataVersion 5141) block-state format.

26.4 reads palette entries as {"id": ..., "properties": {...}}; the legacy keys "Name"/"Properties" are only
translated by the datafixer for templates whose DataVersion is older. A template stamped 5141 but written
with legacy keys therefore loads every block as air. This rewrites the keys in place, preserving every
other tag and its exact type. Idempotent.

    python -I tools/spatial_blueprints/fix_palette_26_4.py [dir_or_file ...]
    (default: src/main/resources/data/frostbound/structure)
"""
from __future__ import annotations

import gzip
import io
import os
import struct
import sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
DEFAULT = os.path.join(ROOT, "src", "main", "resources", "data", "frostbound", "structure")

# Tags are kept as (type, value); compounds as list[(name, (type, value))] to preserve order.


def _read(f: io.BytesIO, t: int):
    if t == 1: return struct.unpack(">b", f.read(1))[0]
    if t == 2: return struct.unpack(">h", f.read(2))[0]
    if t == 3: return struct.unpack(">i", f.read(4))[0]
    if t == 4: return struct.unpack(">q", f.read(8))[0]
    if t == 5: return struct.unpack(">f", f.read(4))[0]
    if t == 6: return struct.unpack(">d", f.read(8))[0]
    if t == 7:
        n = struct.unpack(">i", f.read(4))[0]; return f.read(n)
    if t == 8:
        n = struct.unpack(">H", f.read(2))[0]; return f.read(n).decode("utf-8")
    if t == 9:
        et = f.read(1)[0]; n = struct.unpack(">i", f.read(4))[0]
        return et, [_read(f, et) for _ in range(n)]
    if t == 10:
        out = []
        while True:
            ct = f.read(1)[0]
            if ct == 0: return out
            n = struct.unpack(">H", f.read(2))[0]; name = f.read(n).decode("utf-8")
            out.append((name, (ct, _read(f, ct))))
    if t == 11:
        n = struct.unpack(">i", f.read(4))[0]; return list(struct.unpack(f">{n}i", f.read(4 * n)))
    if t == 12:
        n = struct.unpack(">i", f.read(4))[0]; return list(struct.unpack(f">{n}q", f.read(8 * n)))
    raise ValueError(f"bad tag {t}")


def _write(f: io.BytesIO, t: int, v) -> None:
    if t == 1: f.write(struct.pack(">b", v))
    elif t == 2: f.write(struct.pack(">h", v))
    elif t == 3: f.write(struct.pack(">i", v))
    elif t == 4: f.write(struct.pack(">q", v))
    elif t == 5: f.write(struct.pack(">f", v))
    elif t == 6: f.write(struct.pack(">d", v))
    elif t == 7: f.write(struct.pack(">i", len(v))); f.write(v)
    elif t == 8:
        b = v.encode("utf-8"); f.write(struct.pack(">H", len(b))); f.write(b)
    elif t == 9:
        et, items = v
        f.write(bytes([et if items else (et or 0)])); f.write(struct.pack(">i", len(items)))
        for it in items: _write(f, et, it)
    elif t == 10:
        for name, (ct, cv) in v:
            f.write(bytes([ct])); b = name.encode("utf-8"); f.write(struct.pack(">H", len(b))); f.write(b)
            _write(f, ct, cv)
        f.write(b"\x00")
    elif t == 11: f.write(struct.pack(">i", len(v))); f.write(struct.pack(f">{len(v)}i", *v))
    elif t == 12: f.write(struct.pack(">i", len(v))); f.write(struct.pack(f">{len(v)}q", *v))
    else: raise ValueError(f"bad tag {t}")


RENAME = {"Name": "id", "Properties": "properties"}
BLOCKS = {"minecraft:icicle": "frostbound:everfrost_icicle"}   # vanilla's longer icicles fall as soon as a lamp stands near them


def fix_entry(entry: list) -> int:
    changed = 0
    for i, (name, val) in enumerate(entry):
        if name in RENAME:
            entry[i] = (RENAME[name], val)
            changed += 1
        if name in ("id", "Name") and val[1] in BLOCKS:
            entry[i] = ("id", (val[0], BLOCKS[val[1]]))
            changed += 1
    return changed


def fix_file(path: str) -> int:
    raw = gzip.open(path).read()
    f = io.BytesIO(raw)
    rt = f.read(1)[0]
    n = struct.unpack(">H", f.read(2))[0]
    rname = f.read(n).decode("utf-8")
    root = _read(f, rt)
    changed = 0
    for name, (t, v) in root:
        if name == "palette" and t == 9:
            for entry in v[1]: changed += fix_entry(entry)
        elif name == "palettes" and t == 9:  # multi-palette templates
            for pal in v[1]:
                for entry in pal[1]: changed += fix_entry(entry)
    if changed:
        out = io.BytesIO()
        out.write(bytes([rt])); b = rname.encode("utf-8"); out.write(struct.pack(">H", len(b))); out.write(b)
        _write(out, rt, root)
        with gzip.GzipFile(path, "wb", mtime=0) as g:  # mtime=0 keeps output deterministic
            g.write(out.getvalue())
    return changed


def main(argv: list[str]) -> None:
    targets = argv or [DEFAULT]
    files = []
    for t in targets:
        if os.path.isdir(t):
            for d, _, names in os.walk(t):
                files += [os.path.join(d, x) for x in names if x.endswith(".nbt")]
        else:
            files.append(t)
    fixed = 0
    for p in sorted(files):
        if fix_file(p):
            fixed += 1
    print(f"checked {len(files)} templates, upgraded {fixed} palettes to the 26.4 id/properties format")


if __name__ == "__main__":
    main(sys.argv[1:])
