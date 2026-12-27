"""Pictures of the houses that the game test town_houses has built, without the game. See photo.py for what is drawn and how.

FROSTBOUND_HOUSES=C:/.../run/houses tools/dev/gradlew_locked.sh runGameTestServer -Ptests=frostbound:town_houses
house_pictures.py <that folder> <list of shots> <out folder> [--size 960x540] [--fov 70]
  a shot is one line:  name  lot  x,y,z  x,y,z  [cut]     where the camera stands and what it looks at, counted from the ground block in the middle of the lot;
                                                          with a cut, everything from that height up is left out
house_pictures.py <that folder> --floor <lot> <y> [<y> ...]     prints layers of a lot as letters
"""
import argparse
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import photo
import region

LOW, HIGH = 88, 136            # the heights that are written down
GROUND = 100


def read(path):
    with open(path, encoding="utf8") as f:
        palette = f.readline().rstrip("\n").split("\t")
        return palette, np.loadtxt(f, dtype=np.int64).reshape(HIGH - LOW, 64, 64)          # y, z, x


def entry(text):
    name, _, props = text.partition("[")
    return {"Name": name, "Properties": dict(pair.split("=") for pair in props.rstrip("]").split(",")) if props else {}}


class Lot:
    """Pretends to be a folder of saved chunks. The middle of the lot is at 0, 100, 0."""

    def __init__(self, path):
        names, self.ids = read(path)
        self.palette = [entry(n) for n in names]

    def chunk(self, _, cx, cz):
        if not (-2 <= cx < 2 and -2 <= cz < 2):
            return None
        out = []
        for sy in range(LOW >> 4, (HIGH >> 4) + 1):
            part = np.zeros((16, 16, 16), np.int64)
            air = next((i for i, p in enumerate(self.palette) if p["Name"] == "minecraft:air"), 0)
            part[:] = air
            for y in range(16):
                if LOW <= sy * 16 + y < HIGH:
                    part[y] = self.ids[sy * 16 + y - LOW, (cz + 2) * 16:(cz + 3) * 16, (cx + 2) * 16:(cx + 3) * 16]
            bits = max(4, (len(self.palette) - 1).bit_length())
            per = 64 // bits
            flat = part.ravel().astype(np.uint64)
            flat = np.concatenate([flat, np.zeros(-len(flat) % per, np.uint64)]).reshape(-1, per)
            longs = np.bitwise_or.reduce(flat << (np.arange(per, dtype=np.uint64) * np.uint64(bits)), axis=1).view(np.int64)
            out.append({"Y": sy, "block_states": {"palette": self.palette, "data": longs}})
        return {"sections": out, "status": "minecraft:full"}


def floor(folder, lot, heights):
    names, ids = read(os.path.join(folder, lot + ".txt"))
    letters, free = {}, iter("ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789@#$%&*+=?<>/|!")
    for y in heights:
        print("y", y)
        layer = ids[y + GROUND - LOW]
        used = np.argwhere(layer != next((i for i, n in enumerate(names) if n == "minecraft:air"), 0))
        (z0, x0), (z1, x1) = used.min(0), used.max(0)
        print("     x from", x0 - 32)
        for z in range(z0, z1 + 1):
            print(f"{z - 32:4d} " + "".join("." if names[i] == "minecraft:air" else letters.setdefault(names[i], None) or letters.__setitem__(names[i], next(free, "~")) or letters[names[i]] for i in layer[z, x0:x1 + 1]))
    print(*(f"{v} {k}" for k, v in letters.items()), sep="\n")


def main():
    if len(sys.argv) > 3 and sys.argv[2] == "--floor":
        return floor(sys.argv[1], sys.argv[3], map(int, sys.argv[4:]))
    ap = argparse.ArgumentParser()
    ap.add_argument("folder"), ap.add_argument("shots"), ap.add_argument("out"), ap.add_argument("--size", default="960x540"), ap.add_argument("--fov", type=float, default=70)
    a = ap.parse_args()
    width, height = map(int, a.size.split("x"))
    os.makedirs(a.out, exist_ok=True)
    assets, scenes = photo.Assets(), {}
    for line in open(a.shots, encoding="utf8"):
        if not line.strip() or line.startswith("#"):
            continue
        name, lot, eye, look, *cut = line.split()
        cut = int(cut[0]) + GROUND if cut else None
        if (lot, cut) not in scenes:
            region.chunk = Lot(os.path.join(a.folder, lot + ".txt")).chunk
            scenes = {(lot, cut): photo.Scene("", (-32, 80, -32), (31, 143, 31), assets, cut)}
        eye, look = ([float(v) + (GROUND if i == 1 else 0) for i, v in enumerate(p.split(","))] for p in (eye, look))
        scenes[lot, cut].shoot(eye, look, width, height, a.fov, 90, False).save(os.path.join(a.out, name + ".png"))
        print(name, flush=True)


if __name__ == "__main__":
    main()
