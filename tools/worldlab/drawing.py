"""The rules for one drawing of tools/castle/preview.sh, without a world and without the game: what floats, what nobody can get to.

  python tools/worldlab/drawing.py build/castle/WORKS.bin [world for the shapes] [-17,1,-32 -19,32,-32 ...]

With one place it lists what cannot be reached from there, with more of them whether the others can. The world only lends the shapes of the blocks.
"""
import json
import os
import re
import struct
import sys

import numpy as np

import lab as L
import rules


def load(path):
    """The palette and the cells [x, y, z] of a drawing (0 was never touched), the corner it starts at, and how high the land is in each column."""
    data = open(path, "rb").read()
    r, down, up, kind, n = struct.unpack_from(">5i", data)
    at, names = 20, []
    for _ in range(n):
        size = struct.unpack_from(">H", data, at)[0]
        names.append(data[at + 2:at + 2 + size].decode())
        at += 2 + size
    w, h = 2 * r + 1, down + up + 1
    low, high = np.frombuffer(data, ">i2", 2 * w * w, at + 2 * w * w * h).astype(int).reshape(2, w, w)
    land = np.clip(0, low, high) if kind < 100 else np.zeros((w, w), int)                     # an outpost shapes the land around it
    return names, np.frombuffer(data, ">i2", w * w * h, at).astype(int).reshape(w, w, h).transpose(0, 2, 1), (-r, -down, -r), land


class Shapes(L.Lab):
    """Only what a world says about its blocks."""

    def __init__(self, name):
        rows = [json.loads(s) for s in L.lines(os.path.join(L.WORLDS, name, "lab", "states.jsonl"))]
        self.states = [r["s"] for r in rows]
        self.short = np.array([re.sub(r"^[^:]*:|\[.*", "", s) for s in self.states], object)
        self.props, self.flags = [r.get("p", {}) for r in rows], [r["f"] for r in rows]
        self.sturdy = np.array([r["t"] for r in rows], np.uint8)
        self.shapes = [np.array(r["c"], float).reshape(-1, 6) for r in rows]
        self.chains, self.labels, self.runs = {}, {}, {0: ("?", None, 0, 0)}


class Drawn:
    """Looks to the rules like a box of a world."""

    def __init__(self, lab, path):
        names, cells, low, land = load(path)
        self.lab, self.dim, self.low, self.size, self.missing = lab, "drawing", np.array(low), cells.shape, []
        by = {}
        for i, s in enumerate(lab.short):
            by.setdefault(s, []).append(i)
        find = np.zeros(max(len(names), 1), np.uint16)
        for i, spec in enumerate(names):
            name, *props = re.split(r"[ ,\[\]]+", re.sub(r"^[^:= ]*:", "", spec.strip()))
            want = dict(p.split("=", 1) for p in props if "=" in p)
            some = by.get(name)
            if not some:
                self.missing.append(name)
                some = by["stone"]
            find[i] = max(some, key=lambda s: (sum(lab.props[s].get(k) == v for k, v in want.items()), lab.props[s].get("waterlogged") != "true"))
        box = np.nonzero(cells)                                     # only what was drawn, with a little air around it
        a, b = [max(int(i.min()) - 3, 0) for i in box], [int(i.max()) + 4 for i in box]
        a[1] = min(a[1], -low[1] - 1)
        cells = cells[a[0]:b[0], a[1]:b[1], a[2]:b[2]]
        low, land = tuple(low[i] + a[i] for i in range(3)), land[a[0]:b[0], a[2]:b[2]]
        self.low, self.size = np.array(low), cells.shape
        self.ids = np.where(cells > 0, find[np.clip(cells, 0, len(names) - 1)], 0).astype(np.uint16)
        under = np.arange(self.size[1])[None, :, None] + low[1] <= land[:, None, :]
        self.ids = np.where(under & (cells == 0), by["stone"][0], self.ids).astype(np.uint16)
        self.built, self.made = cells != 0, np.ones((self.size[0], self.size[2]), bool)
        full = np.array([len(s) > 0 for s in lab.shapes])[self.ids]
        open_ = np.cumsum(full[:, ::-1], 1)[:, ::-1] == 0
        self.light = np.where(open_, 15 << 4, 0).astype(np.uint8)
        self.maker = np.full(self.size, -1)
        self.runs = np.zeros(self.size, int)

    cell, world, inside = L.Volume.cell, L.Volume.world, L.Volume.inside


def main():
    path, *more = sys.argv[1:]
    name = more.pop(0) if more and "," not in more[0] else "m1"
    v = Drawn(Shapes(name), path)
    v.missing = [m for m in v.missing if m != "untouched"]
    if v.missing:
        print("not in that world, taken for stone:", ", ".join(sorted(set(v.missing))))
    spots = [tuple(map(int, s.split(","))) for s in more]
    if spots:
        w = rules.Walk(v)
        able = np.argwhere(w.ok)
        first = able[np.abs(able - np.array(v.cell(*spots[0]))).sum(1).argmin()]         # the nearest place one can stand
        print("from", *(first + v.low))
        seen = w.reach(np.array([np.ravel_multi_index(first, v.size)])).reshape(v.size)
        if len(spots) == 1:
            lost = np.nonzero((w.ok & ~seen & ~w.swims & ((v.light >> 4) < 14)).ravel())[0]
            clump = rules.groups(lost, v.size)
            rows = [(int(n), v.world(lost[clump == i])) for i, n in enumerate(np.bincount(clump)) if n >= 12]
            print(f"{int(seen.sum())} places can be reached; not:")
            for n, at in sorted(rows, key=lambda r: -r[0]):
                print(f"  {n:4} places from {at.min(0).tolist()} to {at.max(0).tolist()}")
        for s in spots[1:]:
            x, y, z = v.cell(*s)
            near = seen[x - 1:x + 2, y - 1:y + 2, z - 1:z + 2].any()
            high = [int(k + v.low[1]) for k in np.nonzero(seen[x - 4:x + 5, :, z - 4:z + 5].any((0, 2)))[0]]
            print(s, "can be reached" if near else f"CANNOT be reached; near it one gets to the heights {high[0] if high else '-'} to {high[-1] if high else '-'}")
        return
    for rule in (rules.floating, rules.out_of_reach, rules.stairs_to_nowhere):
        for f in sorted(rule(v), key=lambda f: -f.weight):
            print("!" * f.weight, f.rule + ":", f.text, "at", ",".join(map(str, f.at)), f"x{f.count}")


if __name__ == "__main__":
    main()
