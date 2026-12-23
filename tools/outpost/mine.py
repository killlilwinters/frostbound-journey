"""A sealed lower drift and timber winze. Sparse shell keeps the surrounding rock intact."""
import gzip
import itertools
import math
import random
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools/spatial_blueprints/frost_outpost"))
from generate_frost_outpost_nbt import tag

OUT = ROOT / "src/main/resources/data/frostbound/structure/frost_outpost"


def save(name, size, cells):
    specs = sorted(set(cells.values()))
    palette = []
    for spec in specs:
        block, *props = spec.split()
        entry = {"id": block if ":" in block else "minecraft:" + block}
        if props:
            entry["properties"] = dict(p.split("=") for p in props)
        palette.append(entry)
    blocks = []
    for pos in sorted(cells, key=lambda p: (p[1], p[0], p[2])):
        assert all(0 <= n < limit for n, limit in zip(pos, size)), pos
        blocks.append(dict(pos=list(pos), state=specs.index(cells[pos])))
    root = dict(DataVersion=5141, size=list(size), blocks=blocks, entities=[], palette=palette)
    (OUT / (name + ".nbt")).write_bytes(gzip.compress(b"\x0a\x00\x00" + tag(root)[1], mtime=0))


def descent():
    cells = {}
    for z in range(7):
        for x in range(7):
            for y in range(27):
                if x in (0, 6) or y in (0, 26) or z == 6:
                    s = "packed_ice" if (x + y + z) % 5 else "blue_ice"
                elif z == 5 and 3 <= y <= 22:
                    s = "ladder facing=north"
                elif y <= 2 or (y == 21 and z < 5):
                    s = "spruce_planks"
                elif z == 0 and 7 <= y < 21:
                    s = "deepslate_bricks"
                elif x in (1, 5) and z in (1, 4):
                    s = "spruce_log"
                elif x in (1, 5) and z == 3 and y % 6 == 2:
                    s = "ochre_froglight"
                else:
                    s = "air"
                cells[x, y, z] = s
    save("mine_descent", [7, 27, 7], cells)


def drift():
    rng = random.Random(5141)
    cells = {}
    # Overlapping lobes are joined by three narrow galleries and a long tramway.
    lobes = [(19, 10, 10, 8), (9, 25, 7, 9), (31, 29, 7, 8), (21, 42, 8, 5)]
    for z in range(2, 51):
        for x in range(1, 40):
            depth = max(1 - ((x-cx)/rx)**2 - ((z-cz)/rz)**2 for cx, cz, rx, rz in lobes)
            height = int(4 + 5*math.sqrt(max(0, depth)) + rng.random()*1.8) if depth > rng.uniform(-.08, .08) else 0
            if (abs(x-20) <= 2 and z >= 9) or (8 <= x <= 32 and abs(z-26) <= 2):
                height = max(height, 5)
            if height:
                for y in range(3, 3+height):
                    cells[x, y, z] = "air"
    shell = {}
    for x, y, z in cells:
        for dx, dy, dz in [(1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)]:
            pos = x+dx, y+dy, z+dz
            if pos not in cells and pos[2] < 51:
                shell[pos] = rng.choice(["stone", "deepslate", "tuff", "packed_ice", "packed_ice", "blue_ice"])
    # Pockets of cold light, so the ice glows here and there and the ore seams catch the eye.
    glow = random.Random(26)
    for pos in sorted(shell):
        if glow.randrange(34) == 0:
            shell[pos] = "frostbound:cryo_glowstone"
    cells.update(shell)
    for (x, y, z), block in shell.items():
        if y > 7 and cells.get((x,y-1,z)) == "air" and abs(x-20) > 2:
            if rng.randrange(8) == 0:
                cells[x,y-1,z] = "frostbound:mine_icicle"
            elif rng.randrange(20) == 0:
                cells[x,y-1,z] = "cobweb"
    for z in range(9, 51):
        cells[20,2,z] = "spruce_planks"
        if z not in (13, 14, 28, 40):
            cells[20,3,z] = "rail shape=north_south"
    for z in (11, 17, 22, 31, 37, 44, 49):
        for x in (18, 22):
            for y in range(3, 7):
                cells[x,y,z] = "spruce_log"
            cells[x,6,z+1] = "spruce_planks"
        for x in range(18, 23):
            cells[x,7,z] = "spruce_log axis=x"
        cells[19,6,z] = "soul_lantern hanging=true"
        cells[21,6,z] = "cobweb"
    for x in (7, 14, 26, 32):
        for z in (24, 28):
            for y in range(3, 7):
                cells[x,y,z] = "spruce_log"
        for z in range(24,29):
            cells[x,7,z] = "spruce_log axis=z"
        cells[x,6,27] = "soul_lantern hanging=true"
    # Three massive veins and three small ones. Each spreads from its heart over the open rock: along the wall, round corners, onto the floor.
    grain = random.Random(31)
    open_air = {"air", "cobweb", "frostbound:mine_icicle"}
    touching = [d for d in itertools.product((-1, 0, 1), repeat=3) if 0 < sum(map(abs, d)) < 3]
    face = {p for p in shell if 2 <= p[1] <= 7 and abs(p[0] - 20) > 2 and any(
        cells.get((p[0]+dx, p[1]+dy, p[2]+dz)) in open_air for dx, dy, dz in [(1,0,0),(-1,0,0),(0,1,0),(0,0,1),(0,0,-1)])}
    for i, ((x, z), size) in enumerate(zip([(12, 10), (26, 11), (5, 21), (12, 31), (35, 31), (16, 42)], [9, 3, 9, 3, 9, 3])):
        heart = min((p for p in face if p[1] == 4), key=lambda p: ((p[0]-x)**2 + (p[2]-z)**2, p))
        cost = {p: math.dist(p, heart) + 1.1 * abs(p[1]-4) * (p[1] < 3 or p[1] > 5) + 0.5 * grain.random() for p in sorted(face)}
        vein = {heart}
        while len(vein) < size:
            vein.add(min((q for p in vein for d in touching if (q := (p[0]+d[0], p[1]+d[1], p[2]+d[2])) in face and q not in vein), key=cost.get))
        for p in vein:
            cells[p] = "frostbound:" + ("deepslate_" if i % 3 else "") + "aurora_star_ore"
        face -= vein
    assert sum(s.endswith("aurora_star_ore") for s in cells.values()) == 36           # four blocks' worth; see tools/balance/stars.py
    save("glacial_mine", [41, 15, 51], cells)


if __name__ == "__main__":
    descent()
    drift()
