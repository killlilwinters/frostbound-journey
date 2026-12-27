"""Proves the rules: a little made-up world with one mistake for every rule, and a sound house in which nothing may be found.  python tools/worldlab/selftest.py"""
import json
import os
import shutil
import sys
import tempfile
import zlib

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import numpy as np  # noqa: E402

import lab as labs  # noqa: E402
import rules  # noqa: E402

FULL, SLAB = [0, 0, 0, 16, 16, 16], [0, 0, 0, 16, 8, 16]
STATES = [  # name, flags, collision boxes
    ("minecraft:air", "ar", []), ("minecraft:stone", "Foq", FULL), ("minecraft:oak_planks", "Foq", FULL), ("minecraft:oak_stairs[facing=east,half=bottom]", "o", SLAB + [8, 8, 0, 16, 16, 16]),
    ("minecraft:ladder[facing=north]", "cn", [0, 0, 13, 16, 16, 16]), ("minecraft:oak_door[facing=north,half=lower]", "dn", [0, 0, 13, 16, 16, 16]), ("minecraft:oak_door[facing=north,half=upper]", "dn", [0, 0, 13, 16, 16, 16]),
    ("minecraft:barrel[facing=up]", "Foqe", FULL), ("minecraft:campfire[lit=true]", "e", [0, 0, 0, 16, 7, 16]), ("minecraft:water[level=0]", "Wr", []), ("minecraft:spruce_log[axis=y]", "Foql", FULL), ("minecraft:lantern[hanging=false]", "n", [5, 0, 5, 11, 9, 11]), ("minecraft:lava[level=0]", "Lr", []),
]
ID = {s[0].split("[")[0].split(":")[1]: i for i, s in reversed(list(enumerate(STATES)))}
ID["door_top"] = 6
LOW, HIGH, SIDE = 0, 48, 64


class World:
    def __init__(self):
        self.ids, self.log, self.who, self.order = np.zeros((SIDE, HIGH, SIDE), int), [], {"": 0}, 0
        self.ids[:, :10] = ID["stone"]
        self.names = {0: ("", [])}

    def by(self, *chain):
        key = "|".join(chain)
        if key not in self.who:
            self.who[key] = len(self.who)
            self.names[self.who[key]] = ("", list(reversed(chain)))
        return self.who[key]

    def set(self, x, y, z, what, who, run=1):
        self.order += 1
        before, self.ids[x, y, z] = self.ids[x, y, z], ID[what]
        if before != ID[what] or what == "air" and who:
            self.log.append((x, y, z, before, ID[what], who, run, self.order))

    def house(self, x, z, who, run=1, y=10):
        """Seven by seven with a door in the north, a barrel and a roof."""
        for i in range(7):
            for k in range(7):
                self.set(x + i, y - 1, z + k, "oak_planks", who, run)
                self.set(x + i, y + 4, z + k, "oak_planks", who, run)
                for j in range(4):
                    self.set(x + i, y + j, z + k, "oak_planks" if i in (0, 6) or k in (0, 6) else "air", who, run)
        self.set(x + 3, y, z, "oak_door", who, run)
        self.set(x + 3, y + 1, z, "door_top", who, run)
        self.set(x + 1, y, z + 5, "barrel", who, run)

    def save(self, folder, facts=(), creatures=(), things=(), structures=(), skip=()):
        os.makedirs(folder)
        write = lambda name, rows: open(os.path.join(folder, name), "w", encoding="utf-8").write("".join(r + "\n" for r in rows))
        light, top = np.full((SIDE, HIGH, SIDE), 0, np.uint8), np.zeros((SIDE, SIDE), int)
        full = np.array(["F" in s[1] for s in STATES])[self.ids]
        for y in range(HIGH):
            light[:, y] = np.where(full[:, y:].any(1), 0, 0xF0)
        index = []
        with open(os.path.join(folder, "chunks.bin"), "wb") as f:
            for cx in range(SIDE // 16):
                for cz in range(SIDE // 16):
                    if (cx, cz) in skip:
                        continue
                    part = np.s_[cx * 16:cx * 16 + 16, :, cz * 16:cz * 16 + 16]
                    rows = [r for r in self.log if r[0] >> 4 == cx and r[2] >> 4 == cz]
                    raw = self.ids[part].transpose(1, 2, 0).astype("<u2").tobytes() + light[part].transpose(1, 2, 0).tobytes() + np.zeros(HIGH * 4, "<u2").tobytes()
                    raw += np.array([(r[0] & 15) | (r[2] & 15) << 4 | r[1] + labs.LOW << 8 for r in rows], "<i4").tobytes()
                    raw += b"".join(np.array([r[i] for r in rows], "<i4").tobytes() for i in (5, 6, 7)) + b"".join(np.array([r[i] for r in rows], "<u2").tobytes() for i in (3, 4))
                    packed = zlib.compress(raw)
                    index.append(f"{labs.OVER}\t{cx}\t{cz}\t{LOW}\t{HIGH}\t{len(rows)}\t{f.tell()}\t{len(packed)}")
                    f.write(packed)
        write("chunks.tsv", index)
        write("states.jsonl", [json.dumps({"i": i, "s": s, "f": f, "t": 63 if "F" in f else 0, "c": c, "p": dict(p.split("=") for p in s.split("[")[1][:-1].split(",")) if "[" in s else {}}) for i, (s, f, c) in enumerate(STATES)])
        write("who.tsv", ["\t".join([str(i), label, *chain]) for i, (label, chain) in self.names.items() if i])
        write("runs.tsv", [f"1\tfrostbound:town\t{labs.OVER}\t0\t0", f"2\tminecraft:trees\t{labs.OVER}\t0\t0"])
        write("places.json", [json.dumps([{"name": "all", "kind": "box", "dim": labs.OVER, "middle": [32, 10, 32], "box": [0, 0, 0, SIDE - 1, HIGH - 1, SIDE - 1]}])])
        write("facts.tsv", ["\t".join([labs.OVER, *map(str, f)]) for f in facts])
        write("creatures.jsonl", [json.dumps({"dim": labs.OVER, **c}) for c in creatures])
        write("things.jsonl", [json.dumps({"dim": labs.OVER, **t}) for t in things])
        write("structures.jsonl", [json.dumps({"id": i, "dim": labs.OVER, "box": b, "pieces": [{"type": "x", "what": f"Single[Left[{i}]]", "box": b}]}) for i, b in structures])
        write("done.txt", ["done"])


def main():
    home, failed = tempfile.mkdtemp(prefix="worldlab_"), []
    whole = lambda name: labs.Lab(name, home).volume(labs.OVER, (0, 0, 0), (SIDE - 1, HIGH - 1, SIDE - 1))

    def expect(name, found, rule, want):
        hit = [f.text for f in found if f.rule == rule]
        good = bool(hit) == want if want in (True, False) else any(want in t for t in hit)
        print("ok  " if good else "FAIL", name, "|", "; ".join(hit)[:170])
        if not good:
            failed.append(name)

    try:
        w = World()
        w.house(20, 20, w.by("Town.build:1", "House.walls:5"))
        w.set(24, 10, 24, "campfire", w.by("Town.build:1", "House.hearth:9"))
        w.save(os.path.join(home, "sound", "lab"), structures=[("frostbound:labyrinth/deep", [40, 2, 40, 50, 7, 50])])
        found = rules.check(whole("sound"), all_=True)
        for r in rules.RULES:
            expect(f"a sound house, {r}", found, r, False)

        w = World()
        a, b = w.by("Town.build:1", "House.walls:5"), w.by("Town.build:2", "Tent.cloth:7")
        w.house(20, 20, a)
        for i in range(4):                                      # a tent right through the house, over its barrel
            for k in range(6):
                w.set(18 + i, 10, 22 + k, "spruce_log", b)
        for x, y in ((40, 14), (41, 14), (42, 15)):             # hangs in the air
            w.set(x, y, 40, "oak_planks", a)
        w.house(40, 20, a)                                      # a house without a way in, and a tree grown into it
        w.set(43, 10, 20, "oak_planks", a), w.set(43, 11, 20, "oak_planks", a)
        t = w.by()
        for y in range(10, 13):
            w.set(43, y, 24, "spruce_log", t, 2)
        for i in range(5):                                      # stairs against a ceiling
            w.set(5 + i, 10 + i, 5, "oak_stairs", a)
            for y in range(10, 10 + i):
                w.set(5 + i, y, 5, "oak_planks", a)
            w.set(5 + i, 16, 5, "oak_planks", a)
        w.set(9, 15, 5, "oak_planks", a)
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):       # a walled-in fire
            w.set(8 + dx, 10, 50 + dz, "stone", a)
        w.set(8, 10, 50, "campfire", a)
        w.house(5, 20, a)                                       # a door against a rock
        w.set(8, 10, 19, "stone", b), w.set(8, 11, 19, "stone", b)
        w.set(30, 12, 50, "stone", a), w.set(30, 11, 50, "stone", a), w.set(30, 10, 50, "stone", a), w.set(30, 13, 50, "water", a)
        w.set(50, 10, 50, "lantern", a)
        for x in range(52, 60):                                 # a dungeon that stands on the grass instead of under it
            for z in range(52, 60):
                for y in range(10, 15):
                    w.set(x, y, z, "stone" if x in (52, 59) or z in (52, 59) or y in (10, 14) else "air", a)
        w.save(os.path.join(home, "broken", "lab"), facts=[(50, 10, 50, "falls off", STATES[11][0], "")], creatures=[{"id": "minecraft:villager", "at": [21.5, 10, 24.5], "stuck": True}],
               things=[{"id": "minecraft:barrel", "at": [41, 10, 25], "loot": "frostbound:chests/none", "missing": True}], structures=[("frostbound:labyrinth/bare", [52, 10, 52, 59, 14, 59])])
        found = rules.check(whole("broken"), all_=True)
        for name, rule, want in (("a tent through a house", "built_into", "Tent.cloth:7 builds over Town.build:1 > House.walls:5"), ("its barrel is gone", "built_into", "barrel"), ("a tree in a room", "grown_into", "spruce_log"), ("a lantern on nothing", "game_disagrees", "lantern falls off"),
                                 ("a villager in a wall", "creatures", "villager"), ("loot that does not exist", "things", "none"), ("planks in the air", "floating", "3 blocks"), ("a room without a door", "out_of_reach", "closed room"),
                                 ("stairs into the ceiling", "stairs_to_nowhere", "oak_planks"), ("a walled-in fire", "fire_walled_in", True), ("a rock at the door", "doors_shut_in", "stone"), ("water on a post", "spills", "water"), ("a dungeon out in the open", "laid_bare", "labyrinth/bare")):
            expect(name, found, rule, want)

        def route(name, v, start, goal, want):
            walk = rules.Walk(v)
            seen = walk.reach(walk.outside() if start is None else np.array([np.ravel_multi_index(start, v.size)]))
            good = bool(seen[np.ravel_multi_index(goal, v.size)]) == want
            print("ok  " if good else "FAIL", name)
            if not good:
                failed.append(name)

        w = World()                                             # what the second review found: things that used to slip through
        a = w.by("Town.build:1", "House.walls:5")
        for x, y, z in ((20, 10, 20), (21, 11, 20)):            # a post and a lamp at its edge
            w.set(x, y, z, "oak_planks" if y == 10 else "lantern", a)
        w.house(40, 40, a), w.set(43, 10, 40, "oak_planks", a), w.set(43, 11, 40, "oak_planks", a)      # a barrel behind one wall of a house without a door
        for x in range(4, 9):                                   # a moat of lava, too wide to jump, right across
            for z in range(SIDE):
                w.set(x, 9, z, "lava", a), w.set(x, 8, z, "stone", a)
        for x in (30, 33):
            for z in (10, 13):
                w.set(x, 10, z, "oak_planks", a)
        for x in range(29, 35):                                 # a roof that starts beside the posts, not on them
            for z in range(9, 15):
                if x in (29, 34) or z in (9, 14):
                    w.set(x, 11, z, "oak_planks", a)
        for x, z in ((29, 11), (30, 9), (34, 12), (33, 14)):
            w.set(x, 12, z, "oak_planks", a)
        for y in range(12, 16):
            w.set(50, y, 30, "oak_planks", w.by("Town.build:1", "House.raise:3", "Brush.footing:219"))
        w.save(os.path.join(home, "review", "lab"), skip=[(3, 0)])
        v = whole("review")
        found = rules.check(v, all_=True)
        expect("a lamp that holds on by an edge", found, "floating", "lantern touches the rest only with a corner")
        expect("a roof over its posts, one block too high", found, "floating", "24 blocks hold on to the rest only by corners")
        expect("a footing that ends too soon", found, "short_legs", "oak_planks that should reach the ground")
        expect("a barrel behind a wall", found, "out_of_reach", "nobody can get to barrel")
        route("one walks over the grass", v, (20, 10, 30), (30, 10, 30), True)
        route("nobody walks through lava", v, (2, 10, 30), (20, 10, 30), False)
        route("nobody walks where nothing was recorded", v, (40, 10, 5), (50, 10, 5), False)
    finally:
        shutil.rmtree(home)
    print("all good" if not failed else f"{len(failed)} FAILED")
    sys.exit(bool(failed))


if __name__ == "__main__":
    main()
