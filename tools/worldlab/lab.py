"""Pieces of world made by tools/worldlab/lab.sh, as arrays: every block, what the game says about it, and who put it there.

A Lab is one world. Lab.volume(dim, low, high) is a box of it. Coordinates are those of the world, arrays are [x, y, z].
"""
import functools
import json
import os
import re
import zlib

import numpy as np

ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../.."))
WORLDS = os.path.join(ROOT, "run", "lab", "worlds")
OVER, NETHER, REALM = "minecraft:overworld", "minecraft:the_nether", "frostbound:santas_realm"
LOW = 1024                      # what the log adds to a height


def lines(path):
    if not os.path.exists(path):
        return []
    with open(path, encoding="utf-8") as f:
        return f.read().splitlines()


def turned(x, z, r):
    """A cell of a drawing turned by r quarters, as the game turns blocks."""
    return [(x, z), (-z, x), (-x, -z), (z, -x)][r]


class Lab:
    def __init__(self, name, home=None):
        self.name, self.home = name, os.path.join(home or WORLDS, name)
        self.folder = os.path.join(self.home, "lab")
        if not os.path.exists(os.path.join(self.folder, "done.txt")):
            raise ValueError(f"there is no finished world called {name}")
        self.seed = "".join(lines(self.path("seed.txt")))
        self.chunks = {}
        for line in lines(self.path("chunks.tsv")):
            dim, cx, cz, low, high, n, at, size = line.split("\t")
            self.chunks[dim, int(cx), int(cz)] = (int(low), int(high), int(n), int(at), int(size))
        rows = [json.loads(s) for s in lines(self.path("states.jsonl"))]
        self.states = [r["s"] for r in rows]
        self.short = np.array([re.sub(r"^[^:]*:|\[.*", "", s) for s in self.states], object)
        self.props = [r.get("p", {}) for r in rows]
        self.flags = [r["f"] for r in rows]
        self.sturdy = np.array([r["t"] for r in rows], np.uint8)
        self.glow = np.array([r.get("l", 0) for r in rows], np.uint8)
        self.shapes = [np.array(r["c"], float).reshape(-1, 6) for r in rows]
        self.biomes = lines(self.path("biomes.txt"))
        self.chains, self.labels = {}, {}
        for line in lines(self.path("who.tsv")):
            who, label, *frames = line.split("\t")
            self.chains[int(who)] = tuple(re.sub(r"^(?:[a-z_0-9]+\.)+", "", f) for f in frames)
            self.labels[int(who)] = re.sub(r"^.*?([a-z_0-9]+:[a-z_0-9/]+).*$", r"\1", label)
        self.runs = {0: ("?", None, 0, 0)}
        for line in lines(self.path("runs.tsv")):
            run, what, dim, cx, cz = line.split("\t")
            self.runs[int(run)] = (what, dim, int(cx), int(cz))
        self.run_names = np.array([self.runs[i][0] for i in range(len(self.runs))], object)
        self.specs = lines(self.path("specs.txt"))
        self.places = json.loads("".join(lines(self.path("places.json"))) or "[]")
        self.structures = [json.loads(s) for s in lines(self.path("structures.jsonl"))]
        self.towns = [t.split("\t") for t in lines(self.path("towns.tsv"))]
        self.sketches = Sketches(self)

    def path(self, name):
        return os.path.join(self.folder, name)

    def is_(self, letters):
        """For every state whether it has one of these flags (see Facts.states)."""
        return np.array([any(c in f for c in letters) for f in self.flags])

    def like(self, pattern):
        """For every state whether its name fits."""
        find = re.compile(pattern).search
        return np.array([bool(find(s)) for s in self.short])

    @functools.cached_property
    def solid(self):
        """Has something to bump into."""
        return np.array([len(s) > 0 for s in self.shapes])

    @functools.lru_cache(1200)
    def chunk(self, dim, cx, cz):
        low, high, n, at, size = self.chunks[dim, cx, cz]
        with open(self.path("chunks.bin"), "rb") as f:
            f.seek(at)
            raw = zlib.decompress(f.read(size))
        cells, out, spot = high * 256, {"low": low}, 0
        for key, kind, count, shape in (("ids", "<u2", cells, (high, 16, 16)), ("light", "u1", cells, (high, 16, 16)), ("biomes", "<u2", cells // 64, (high // 4, 4, 4))):
            out[key] = np.frombuffer(raw, kind, count, spot).reshape(shape).transpose(2, 0, 1)
            spot += count * np.dtype(kind).itemsize
        for key, kind in (("pos", "<i4"), ("who", "<i4"), ("run", "<i4"), ("order", "<i4"), ("before", "<u2"), ("after", "<u2")):
            out[key] = np.frombuffer(raw, kind, n, spot)
            spot += n * np.dtype(kind).itemsize
        return out

    def creatures(self, dim, low=None, high=None):
        return within(self._creatures, dim, low, high)

    def things(self, dim, low=None, high=None):
        return within(self._things, dim, low, high)

    @functools.cached_property
    def _creatures(self):
        return [json.loads(s) for s in lines(self.path("creatures.jsonl"))]

    @functools.cached_property
    def _things(self):
        return [json.loads(s) for s in lines(self.path("things.jsonl"))]

    @functools.cached_property
    def facts(self):
        out = []
        for line in lines(self.path("facts.tsv")):
            dim, x, y, z, what, state, then = (line.split("\t") + [""])[:7]
            out.append({"dim": dim, "at": [int(x), int(y), int(z)], "what": what, "state": state, "then": then})
        return out

    def place(self, name):
        for p in self.places:
            if p["name"] == name:
                return p
        near = [p for p in self.places if name.lower() in p["name"].lower()]
        if not near:
            raise ValueError(f"no place called {name}; there are: " + ", ".join(p["name"] for p in self.places))
        return near[0]

    def path_of(self, who, run=0):
        """Who placed it, outermost line first: 'Town.build:88 > House.hearth:291'."""
        chain = self.chains.get(int(who), ())
        what = self.labels.get(int(who)) or (self.runs.get(int(run), ("?",))[0] if not chain else "")
        return " > ".join(reversed(chain)) + (" " if chain and what else "") + (f"[{what}]" if what else "")

    def volume(self, dim, low, high):
        return Volume(self, dim, low, high)


def within(all_, dim, low, high):
    return [o for o in all_ if o["dim"] == dim and (low is None or all(low[i] <= o["at"][i] <= high[i] + 1 for i in range(3)))]


class Sketches:
    """The drawings of the big buildings: how each lies in the world, and the steps it was drawn in."""

    def __init__(self, lab):
        self.lab, self.index, self.lies = lab, {}, []
        for line in lines(lab.path("sketches.tsv")):
            number, kind, n, at, size = line.split("\t")
            self.index[int(number)] = (kind, int(n), int(at), int(size))
        votes = {}
        for line in lines(lab.path("stands.tsv")):
            number, dim, *spot = line.split("\t")
            x, y, z, wx, wy, wz = map(int, spot)
            for r in range(4):
                tx, tz = turned(x, z, r)
                key = (int(number), dim, r, wx - tx, wy - y, wz - tz)
                votes[key] = votes.get(key, 0) + 1
        for number in self.index:
            for dim in {k[1] for k in votes if k[0] == number}:
                best = sorted(((n, k) for k, n in votes.items() if k[:2] == (number, dim)), key=lambda e: -e[0])
                # the same drawing may stand in several spots
                for n, k in best:
                    if n >= max(4, best[0][0] * 0.5) and not any(l["id"] == number and l["dim"] == dim and max(abs(l["at"][i] - k[3 + i]) for i in range(3)) < 24 for l in self.lies):
                        self.lies.append({"id": number, "kind": self.index[number][0], "dim": dim, "turn": k[2], "at": k[3:], "votes": n})

    @functools.lru_cache(4)
    def steps(self, number):
        kind, n, at, size = self.index[number]
        with open(self.lab.path("sketches.bin"), "rb") as f:
            f.seek(at)
            raw = zlib.decompress(f.read(size))
        cell = np.frombuffer(raw, "<i4", n, 0)
        return {"x": (cell & 1023) - 512, "y": (cell >> 10 & 1023) - 512, "z": (cell >> 20 & 1023) - 512, "who": np.frombuffer(raw, "<i4", n, 4 * n),
                "before": np.frombuffer(raw, "<u2", n, 8 * n), "after": np.frombuffer(raw, "<u2", n, 10 * n)}

    def log(self, lie):
        """Every step of a drawing where it stands in the world."""
        s = self.steps(lie["id"])
        x, z = turned(s["x"], s["z"], lie["turn"])
        ax, ay, az = lie["at"]
        return {**s, "x": x + ax, "y": s["y"] + ay, "z": z + az}


class Volume:
    def __init__(self, lab, dim, low, high):
        self.lab, self.dim = lab, dim
        some = next(v for k, v in lab.chunks.items() if k[0] == dim)
        self.low = np.array([low[0], max(low[1], some[0]), low[2]])
        self.high = np.array([high[0], min(high[1], some[0] + some[1] - 1), high[2]])
        self.size = tuple(int(v) for v in self.high - self.low + 1)
        self.ids, self.light, self.made = np.zeros(self.size, np.uint16), np.full(self.size, 0xF0, np.uint8), np.zeros((self.size[0], self.size[2]), bool)
        parts = []
        for cx in range(self.low[0] >> 4, (self.high[0] >> 4) + 1):
            for cz in range(self.low[2] >> 4, (self.high[2] >> 4) + 1):
                if (dim, cx, cz) not in lab.chunks:
                    continue
                c, base = lab.chunk(dim, cx, cz), np.array([cx * 16, some[0], cz * 16])
                a, b = np.maximum(self.low, base), np.minimum(self.high, base + (15, some[1] - 1, 15)) + 1
                into, of = tuple(np.s_[a[i] - self.low[i]:b[i] - self.low[i]] for i in range(3)), tuple(np.s_[a[i] - base[i]:b[i] - base[i]] for i in range(3))
                self.ids[into], self.light[into] = c["ids"][of], c["light"][of]
                self.made[into[0], into[2]] = True
                pos = c["pos"]
                x, y, z = (pos & 15) + base[0], (pos >> 8) - LOW, (pos >> 4 & 15) + base[2]
                keep = (x >= self.low[0]) & (x <= self.high[0]) & (y >= self.low[1]) & (y <= self.high[1]) & (z >= self.low[2]) & (z <= self.high[2])
                cell = np.ravel_multi_index((x[keep] - self.low[0], y[keep] - self.low[1], z[keep] - self.low[2]), self.size)
                parts.append((cell, *(c[k][keep] for k in ("order", "who", "run", "before", "after"))))
        cell, order, who, run, before, after = (np.concatenate(p) for p in zip(*parts)) if parts else (np.zeros(0, int),) * 6
        by = np.lexsort((order, cell))
        self.log = {"cell": cell[by], "order": order[by], "who": who[by], "run": run[by], "before": before[by], "after": after[by]}
        self.last = np.full(self.size, -1, np.int64)                       # the row of the log that put the block there
        self.last.ravel()[self.log["cell"]] = np.arange(len(cell))         # rows are in order, so the last one stays

    # ---- where is what
    def cell(self, x, y, z):
        return x - self.low[0], y - self.low[1], z - self.low[2]

    def world(self, cells):
        """Places in the world of cells given as numbers or as an n x 3 list."""
        cells = np.asarray(cells)
        if cells.ndim == 1:
            cells = np.stack(np.unravel_index(cells, self.size), 1)
        return cells + self.low

    def inside(self, x, y, z):
        return all(self.low[i] <= v <= self.high[i] for i, v in enumerate((x, y, z)))

    # ---- who
    @functools.cached_property
    def drawn(self):
        """For cells that come from a drawing: the step of the drawing. Rows of one table for all drawings in this box: cell, who, before, after."""
        parts = []
        for lie in self.lab.sketches.lies:
            if lie["dim"] != self.dim:
                continue
            s = self.lab.sketches.log(lie)
            keep = np.ones(len(s["x"]), bool)
            for i, k in enumerate("xyz"):
                keep &= (s[k] >= self.low[i]) & (s[k] <= self.high[i])
            if keep.any():
                cell = np.ravel_multi_index((s["x"][keep] - self.low[0], s["y"][keep] - self.low[1], s["z"][keep] - self.low[2]), self.size)
                parts.append((cell, s["who"][keep], s["before"][keep], s["after"][keep], np.nonzero(keep)[0], np.full(int(keep.sum()), lie["id"])))
        if not parts:
            return {k: np.zeros(0, int) for k in ("cell", "who", "before", "after", "order", "sketch")}
        cell, who, before, after, order, sketch = (np.concatenate(p) for p in zip(*parts))
        by = np.lexsort((order, sketch, cell))
        return {"cell": cell[by], "who": who[by], "before": before[by], "after": after[by], "order": order[by], "sketch": sketch[by]}

    @functools.cached_property
    def maker(self):
        """For every cell the number of the chain of lines that put the last block (or the last air) there, -1 where nobody did."""
        out = np.where(self.last >= 0, self.log["who"][self.last] if len(self.log["who"]) else -1, -1)
        d = self.drawn
        if len(d["cell"]):
            step = np.full(self.size, -1, np.int64)
            step.ravel()[d["cell"]] = np.arange(len(d["cell"]))
            pieces = np.zeros(max(self.lab.chains, default=0) + 2, bool)
            for who, chain in self.lab.chains.items():
                pieces[who] = bool(chain) and re.match(r"(CastlePiece|IslePiece|Drawing|GiantGiftPiece)\.", chain[0]) is not None
            here = (step >= 0) & (out >= 0) & pieces[out]
            out = np.where(here, d["who"][step], out)
        return out

    @functools.cached_property
    def runs(self):
        return np.where(self.last >= 0, self.log["run"][self.last] if len(self.log["run"]) else 0, 0)

    @functools.cached_property
    def built(self):
        """Cells last touched by our own building code or by a template, not by the land and not by plants and ice that grow on it."""
        ours = np.zeros(max(self.lab.chains, default=0) + 2, bool)
        for who, chain in self.lab.chains.items():
            ours[who] = bool(chain or self.lab.labels[who]) and not is_growth(chain)
        return (self.maker >= 0) & ours[self.maker]

    def who(self, x, y, z):
        """The whole history of one cell, oldest first."""
        i, out = np.ravel_multi_index(self.cell(x, y, z), self.size), []
        d = self.drawn
        for row in np.nonzero(d["cell"] == i)[0]:
            out.append(f"  drawn  {self.lab.specs[d['before'][row]]} -> {self.lab.specs[d['after'][row]]}   {self.lab.path_of(d['who'][row])}")
        g = self.log
        for row in np.nonzero(g["cell"] == i)[0]:
            out.append(f"  placed {self.lab.states[g['before'][row]]} -> {self.lab.states[g['after'][row]]}   {self.lab.path_of(g['who'][row], g['run'][row])} ({self.lab.runs[int(g['run'][row])][0]})")
        return [f"{x},{y},{z} is {self.lab.states[self.ids[self.cell(x, y, z)]]}"] + (out or ["  nobody touched it: the land itself"])


GROWTH = re.compile(r"^(Firs|FirFeature|\w*Tree\w*|FrozenTree|BirchWoods|SnowDrift\w*|Icicle\w*|Reef|SweetWaters|\w*Lake\w*|\w*Spike\w*|\w*Patch\w*)\.|\.(pine|fir|tree|log|bush|boulder)s?:")


def is_growth(chain):
    """Trees and ice of our own: they are 'the land', not a building."""
    return bool(chain) and any(GROWTH.search(f) for f in chain) and not any(f.startswith(("House.", "Town.")) for f in chain)
