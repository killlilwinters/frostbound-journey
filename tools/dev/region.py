"""Reads saved chunks without the game: what a structure is made of and what stands where. For aiming the camera of a scene.

region.py <region folder> pieces <x> <z>                 every structure piece whose start chunk holds block x,z
region.py <region folder> map <x0,y,z0> <x1,z1>          one layer of blocks, a letter per kind
"""
import gzip
import io
import os
import struct
import sys
import zlib


class Nbt:
    def __init__(self, data):
        self.f = io.BytesIO(data)

    def num(self, fmt):
        return struct.unpack(">" + fmt, self.f.read(struct.calcsize(fmt)))[0]

    def text(self):
        return self.f.read(self.num("H")).decode("utf-8", "replace")

    def value(self, kind):
        if kind in (1, 2, 3, 4, 5, 6):
            return self.num(" bhiqfd"[kind])
        if kind == 8:
            return self.text()
        if kind in (7, 11, 12):
            size, fmt = self.num("i"), {7: "b", 11: "i", 12: "q"}[kind]
            return struct.unpack(f">{size}{fmt}", self.f.read(size * struct.calcsize(fmt)))
        if kind == 9:
            inner, size = self.num("b"), self.num("i")
            return [self.value(inner) for _ in range(size)]
        out = {}
        while (kind := self.num("b")) != 0:
            name = self.text()
            out[name] = self.value(kind)
        return out

    def root(self):
        kind = self.num("b")
        self.text()
        return self.value(kind)


def chunk(folder, cx, cz):
    path = os.path.join(folder, f"r.{cx >> 5}.{cz >> 5}.mca")
    if not os.path.exists(path):
        return None
    with open(path, "rb") as f:
        f.seek(4 * ((cx & 31) + (cz & 31) * 32))
        entry = struct.unpack(">I", f.read(4))[0]
        if not entry:
            return None
        f.seek((entry >> 8) * 4096)
        size, packing = struct.unpack(">IB", f.read(5))
        data = f.read(size - 1)
    return Nbt({1: gzip.decompress, 2: zlib.decompress, 3: bytes}[packing](data)).root()


class World:
    def __init__(self, folder):
        self.folder, self.cache = folder, {}

    def section(self, cx, cy, cz):
        if (cx, cz) not in self.cache:
            c = chunk(self.folder, cx, cz)
            self.cache[cx, cz] = {s["Y"]: s["block_states"] for s in c["sections"] if "block_states" in s} if c and "sections" in c else {}
        return self.cache[cx, cz].get(cy)

    def block(self, x, y, z):
        s = self.section(x >> 4, y >> 4, z >> 4)
        if s is None:
            return "?"
        palette = s["palette"]
        i = 0
        if "data" in s:
            bits = max(4, (len(palette) - 1).bit_length())
            at, per = (y & 15) * 256 + (z & 15) * 16 + (x & 15), 64 // bits
            i = (s["data"][at // per] & (1 << 64) - 1) >> at % per * bits & (1 << bits) - 1
        entry = palette[i]
        if isinstance(entry, dict):   # a plain name in a list of mixed entries is wrapped as {"": name}
            entry = entry.get("") or entry.get("id") or entry.get("Name")
        return entry.split(":")[1]


def main():
    folder, what, *args = sys.argv[1:]
    if what == "pieces":
        x, z = map(int, args)
        c = chunk(folder, x >> 4, z >> 4)
        for name, start in c["structures"]["starts"].items():
            print(name, len(start.get("Children", [])), "pieces")
            for p in start.get("Children", []):
                print(" ", p["id"], *p["BB"], "facing", p.get("O"), "deep", p.get("GD"), p.get("pool_element", {}).get("location", ""))
    else:
        (x0, y, z0), (x1, z1) = (map(int, a.split(",")) for a in args)
        world, letters = World(folder), {}
        for z in range(z0, z1 + 1):
            print("".join(" " if (b := world.block(x, y, z)) in ("air", "cave_air", "void_air") else letters.setdefault(b, chr(97 + len(letters) % 26)) for x in range(x0, x1 + 1)))
        print(letters)


if __name__ == "__main__":
    main()
