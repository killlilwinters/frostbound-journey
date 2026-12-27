"""Walks through a saved world without the game and lists what a player would call broken: panes and fences that do not join, stairs and ladders that end
under a ceiling, doors into a wall or over a drop, chests that cannot open, fires and furnaces walled in, lanterns, carpets and signs with nothing to hold on to.

scan_world.py <world>/dimensions/<ns>/<dim>/region [--only r.2.2.mca,r.0.1.mca] [--kinds pane,stairs] [--part 0/3] [--seconds 55] [--show 6] [--structures-only]
Every line: kind, how many, then examples with position and the structure (and piece) they belong to.
"""
import argparse
import collections
import os
import re
import struct
import sys
import time

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from region import chunk  # noqa: E402

DIRS = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}
# a block in its default state is saved as a bare name, so what is missing has to be filled in
DEFAULTS = [(re.compile(r"(_pane|bars|_fence)$"), dict.fromkeys(DIRS, "false")), (re.compile(r"_stairs$"), {"facing": "north", "half": "bottom"}), (re.compile(r"_door$"), {"facing": "north", "half": "lower"}),
            (re.compile(r"(chest|furnace|smoker|barrel|lectern|loom|stonecutter|bookshelf|dispenser|dropper)$"), {"facing": "north"}), (re.compile(r"_bed$"), {"facing": "north", "part": "foot"}),
            (re.compile(r"lantern$"), {"hanging": "false"}), (re.compile(r"^snow$"), {"layers": "1"}), (re.compile(r"wall_(torch|sign|banner|fan|head|skull)$"), {"facing": "north"}),
            (re.compile(r"leaves$"), {"persistent": "false", "distance": "7"})]
SOLID = re.compile(r"planks$|bricks$|_log$|_wood$|^stone$|cobblestone$|deepslate$|_tiles$|polished_|smooth_|plaster|ashlar$|_glass$|^glass$|timber$|sandstone$|terracotta$|concrete$")
AIR = {"air", "cave_air", "void_air", "structure_void", "light"}
# things a player walks through or that take no room; everything else that is not listed as thin counts as solid
SOFT = re.compile(r"air$|^light$|water|lava|carpet|torch|_sign|banner|button|pressure_plate|^snow$|rail$|short_grass|tall_grass|fern|flower|tulip|_door$|vine|web|lichen|tripwire|lever|redstone_wire|"
                  r"sapling|mushroom$|roots|bush|dust|puddle|pages|petal|shards$|frost_plant|sprout|string_lights|bunting|curtain|_page|strand|yarn|drip|footprint|creeping|cobweb|fire$|item_frame|ladder|"
                  r"candle|lantern|chain|bell|garland|wreath|stocking|icicle|pebbles|grass|berries|cookie_crumb|ornament|hanging|lollipop|tomes|mug|bottle|star_chart|tapestry|net$|wick|gate$|frost_layer|_snow_layer|icing_snow")
THIN = re.compile(r"pane|bars|fence|_wall$|slab|stairs|trapdoor|chest|bed$|anvil|cauldron|campfire|lectern|pot$|head$|skull|grindstone|stonecutter|hopper|scaffold|conduit|rod$|pipe|brewing|enchanting|cake|"
                  r"statue|gift|toy|cushion|crate|rack|target|shelf|angel|gear|dripstone|bamboo|amethyst|cluster|_bud|egg|coral|kelp|seagrass|azalea|leaves|farmland|path|soul_sand|honey|barrier|vault|spawner|"
                  r"cocoa|crop|wheat|stem|sled|striker|machine|clock|telescope|headstone|mourner|brazier|lamp|fan|sensor|sherd|decorated|piston|observer|cactus|glass|ice$|dirt_path|froglight|pumpkin|melon")


class World:
    def __init__(self, folder):
        self.folder, self.cache, self.ids = folder, collections.OrderedDict(), {}
        self.names, self.props = [], []

    def state(self, entry):
        if isinstance(entry, str):
            name, props = entry, {}
        else:
            name, props = entry.get("") or entry.get("id") or entry.get("Name"), entry.get("properties") or entry.get("Properties") or {}
        key = (name, tuple(sorted(props.items())))
        if key not in self.ids:
            self.ids[key] = len(self.names)
            self.names.append(name.split(":")[1])
            self.props.append({k: v for rule, values in DEFAULTS if rule.search(name) and not (name.startswith("frostbound:") and name.endswith("leaves")) for k, v in values.items()} | props)
        return self.ids[key]

    def column(self, cx, cz):
        """(blocks[y, z, x] from y -64 up, the chunk's structures) or None"""
        if (cx, cz) in self.cache:
            self.cache.move_to_end((cx, cz))
            return self.cache[cx, cz]
        c = chunk(self.folder, cx, cz)
        out = None
        if c and c.get("status", c.get("Status", "")).endswith("full"):
            blocks = np.full((384, 16, 16), self.state("minecraft:air"), np.int32)
            for s in c["sections"]:
                b = s.get("block_states")
                if not b or not -4 <= s["Y"] < 20:
                    continue
                palette = np.array([self.state(e) for e in b["palette"]], np.int32)
                y = (s["Y"] + 4) * 16
                if "data" not in b:
                    blocks[y:y + 16] = palette[0]
                    continue
                bits = max(4, (len(palette) - 1).bit_length())
                longs = np.array(b["data"], np.int64).astype(np.uint64)
                shifts = (np.arange(64 // bits) * bits).astype(np.uint64)
                cells = ((longs[:, None] >> shifts) & np.uint64((1 << bits) - 1)).reshape(-1)[:4096]
                blocks[y:y + 16] = palette[cells.astype(np.int64)].reshape(16, 16, 16)
            land = {s["Y"]: s["biomes"]["palette"][0].split(":")[1] for s in c["sections"] if s.get("biomes") and isinstance(s["biomes"]["palette"][0], str)}
            out = blocks, c.get("structures", {}), land
        self.cache[cx, cz] = out
        if len(self.cache) > 90:
            self.cache.popitem(last=False)
        return out

    def at(self, x, y, z):
        c = self.column(x >> 4, z >> 4) if -64 <= y < 320 else None
        return None if c is None else int(c[0][y + 64, z & 15, x & 15])


def main():
    p = argparse.ArgumentParser()
    p.add_argument("folder")
    p.add_argument("--only", default="")
    p.add_argument("--part", default="0/1", help="2/3: the third third of the region files, for running several at once")
    p.add_argument("--kinds", default="")
    p.add_argument("--seconds", type=float, default=55)
    p.add_argument("--show", type=int, default=6)
    p.add_argument("--structures-only", action="store_true")
    a = p.parse_args()
    w, started = World(a.folder), time.time()
    found, seen = collections.defaultdict(list), 0
    pieces = []

    def name(s):
        return "?" if s is None else w.names[s]

    def props(s):
        return {} if s is None else w.props[s]

    def soft(s):       # room for a body
        return s is not None and bool(SOFT.search(w.names[s])) and not re.search(r"_block$|bricks|planks", w.names[s])

    def full(s):       # certainly a whole solid block
        return s is not None and not soft(s) and not THIN.search(w.names[s])

    def air(s):
        return s is not None and w.names[s] in AIR

    def add(kind, x, y, z, text=""):
        found[kind].append((x, y, z, text))

    def check(x, y, z, s):
        n, q = w.names[s], w.props[s]
        if re.search(r"(glass_pane|bars|_pane)$", n) or n.endswith("_fence"):
            fence = n.endswith("_fence")
            for d, (dx, dz) in DIRS.items():
                o = w.at(x + dx, y, z + dz)
                if o is None or d not in q:
                    continue
                m, joined = w.names[o], q[d] == "true"
                same = m.endswith("_fence") if fence else bool(re.search(r"(_pane|bars|_wall)$", m))
                if not joined and same:
                    add("pane or fence not joined to its neighbor", x, y, z, f"{n} {d} of it {m}")
                elif not joined and SOLID.search(m):
                    add("pane or fence not joined to a solid block", x, y, z, f"{n} {d} of it {m}")
                elif joined and air(o):
                    add("pane or fence reaches into the air", x, y, z, f"{n} {d}")
        elif n.endswith("_stairs") and q.get("half") == "bottom":
            dx, dz = DIRS[q["facing"]]
            below = w.at(x - dx, y - 1, z - dz)
            if below is not None and name(below).endswith("_stairs") and props(below).get("facing") == q["facing"]:
                return                                                # not the first step
            steps = [(x, y, z)]
            while True:
                X, Y, Z = steps[-1][0] + dx, steps[-1][1] + 1, steps[-1][2] + dz
                o = w.at(X, Y, Z)
                if o is None or not name(o).endswith("_stairs") or props(o).get("facing") != q["facing"] or props(o).get("half") != "bottom":
                    break
                steps.append((X, Y, Z))
            if len(steps) < 3 or not all(soft(w.at(x, y + i, z)) for i in (1, 2)):
                return
            for i, (X, Y, Z) in enumerate(steps):
                over = [w.at(X, Y + k, Z) for k in (1, 2)]
                if any(full(o) or (o is not None and re.search(r"slab$", name(o))) for o in over):
                    add("stairs under a ceiling", X, Y, Z, f"{n} step {i + 1} of {len(steps)}, over it {name(over[0])}, {name(over[1])}")
                    return
            X, Y, Z = steps[-1][0] + dx, steps[-1][1] + 1, steps[-1][2] + dz
            ahead = [w.at(X, Y + k, Z) for k in (0, 1)]
            sides = [w.at(steps[-1][0] + ex, Y + k, steps[-1][2] + ez) for ex, ez in DIRS.values() if (ex, ez) != (-dx, -dz) for k in (0, 1)]
            if any(full(o) for o in ahead) and not any(soft(sides[i]) and soft(sides[i + 1]) for i in range(0, len(sides), 2)):
                add("stairs end at a wall", X, Y, Z, f"{n} {len(steps)} steps, ahead {name(ahead[0])}, {name(ahead[1])}")
            elif air(ahead[0]) and all(air(w.at(X, Y - k, Z)) for k in (1, 2, 3)) and len(steps) >= 4:
                add("stairs end over a drop", X, Y, Z, f"{n} {len(steps)} steps")
        elif n.endswith("ladder"):
            over = w.at(x, y + 1, z)
            if name(over).endswith("ladder"):
                return
            if full(over) or name(over).endswith("slab"):
                exits = [(ex, ez) for ex, ez in DIRS.values() if soft(w.at(x + ex, y, z + ez)) and not air(w.at(x + ex, y - 1, z + ez))]
                if not exits:
                    add("ladder ends under a ceiling", x, y, z, f"over it {name(over)}")
        elif n.endswith("_door") and q.get("half") == "lower" and q.get("facing") in DIRS:
            if not name(w.at(x, y + 1, z)).endswith("_door"):
                add("half a door", x, y, z, n)
            dx, dz = DIRS[q["facing"]]
            for side in (1, -1):
                o, up, floor = w.at(x + dx * side, y, z + dz * side), w.at(x + dx * side, y + 1, z + dz * side), w.at(x + dx * side, y - 1, z + dz * side)
                if o is None:
                    continue
                if full(o) or full(up) or (not soft(o) and not re.search(r"slab|stairs|path|snow", name(o))):
                    add("door blocked", x, y, z, f"{n} {'front' if side > 0 else 'back'}: {name(o)}, {name(up)}")
                elif air(o) and air(floor) and air(w.at(x + dx * side, y - 2, z + dz * side)):
                    add("door over a drop", x, y, z, n)
        elif n in ("campfire", "soul_campfire", "fire", "soul_fire") or "hearth" in n and "candle" not in n:
            around = [w.at(x + dx, y, z + dz) for dx, dz in DIRS.values()]
            if all(full(o) for o in around) and not all(air(w.at(x, y + k, z)) for k in (1, 2, 3)):
                add("fire walled in on all sides", x, y, z, f"{n}: {', '.join(map(name, around))}")
        elif n in ("furnace", "blast_furnace", "smoker", "chest", "trapped_chest", "barrel", "lectern", "loom", "stonecutter", "chiseled_bookshelf", "dispenser", "dropper") or n.endswith("_chest"):
            f = q.get("facing")
            if f in DIRS:
                dx, dz = DIRS[f]
                o = w.at(x + dx, y, z + dz)
                if full(o):
                    add("furniture faces a wall", x, y, z, f"{n} faces {name(o)}")
            if n.endswith("chest") and full(w.at(x, y + 1, z)):
                add("chest cannot open", x, y, z, f"{n} under {name(w.at(x, y + 1, z))}")
        elif n.endswith("_bed") and "part" in q and q.get("facing") in DIRS:
            dx, dz = DIRS[q["facing"]]
            side = 1 if q["part"] == "foot" else -1
            o = w.at(x + dx * side, y, z + dz * side)
            if o is not None and not name(o).endswith("_bed"):
                add("half a bed", x, y, z, f"{n} {q['part']} next to {name(o)}")
        elif n.endswith("lantern") and n not in ("sea_lantern", "jack_o_lantern", "floating_lantern"):
            o = w.at(x, y + 1 if q["hanging"] == "true" else y - 1, z)
            if air(o):
                add("lantern holds on to nothing", x, y, z, f"{n} hanging={q['hanging']}")
        elif n.endswith("carpet") or n == "snow" and q.get("layers") != "8":
            if air(w.at(x, y - 1, z)):
                add("lies on nothing", x, y, z, n)
        elif re.search(r"wall_(torch|sign|banner|fan|head|skull)$|_wall_(sign|banner)$", n) and q.get("facing") in DIRS:
            dx, dz = DIRS[q["facing"]]
            if air(w.at(x - dx, y, z - dz)):
                add("hangs on nothing", x, y, z, n)
        elif n.endswith("leaves") and q.get("persistent") == "false" and q.get("distance") == "7":
            add("leaves that will decay", x, y, z, n)
        elif q.get("waterlogged") == "false" and name(w.at(x, y + 1, z)) == "water" and sum(name(w.at(x + dx, y, z + dz)) == "water" for dx, dz in DIRS.values()) >= 2:
            add("dry block under water", x, y, z, n)

    interesting = re.compile(r"pane$|bars$|fence$|stairs$|ladder$|door$|campfire$|fire$|hearth|furnace$|smoker$|chest$|barrel$|lectern$|loom$|stonecutter$|bookshelf$|dispenser$|dropper$|bed$|lantern$|carpet$|^snow$|"
                             r"wall_(torch|sign|banner|fan|head|skull)$|leaves$")
    files = [f for f in a.only.split(",") if f] or sorted((f for f in os.listdir(a.folder) if f.endswith(".mca") and os.path.getsize(os.path.join(a.folder, f)) >= 8192), key=lambda f: -os.path.getsize(os.path.join(a.folder, f)))
    part, parts = map(int, a.part.split("/"))
    files = files[part::parts]
    looked, cut = np.zeros(0, bool), False
    for f in files:
        rx, rz = map(int, f.split(".")[1:3])
        with open(os.path.join(a.folder, f), "rb") as h:
            table = struct.unpack(">1024I", h.read(4096))
        for i, entry in enumerate(table):
            if not entry:
                continue
            if time.time() - started > a.seconds:
                cut = True
                break
            cx, cz = rx * 32 + i % 32, rz * 32 + i // 32
            c = w.column(cx, cz)
            if c is None:
                continue
            blocks, structures, _ = c
            for kind, s in structures.get("starts", {}).items():
                for child in s.get("Children", []):
                    if "BB" in child:
                        pieces.append((kind.split(":")[-1], child.get("id", "").split(":")[-1], child["BB"], child.get("O"), child.get("pool_element", {}).get("location", "") if isinstance(child.get("pool_element"), dict) else ""))
            if a.structures_only and not structures.get("References"):
                continue
            seen += 1
            while len(looked) < len(w.names):
                k = len(looked)
                looked = np.append(looked, bool(interesting.search(w.names[k])) or w.props[k].get("waterlogged") == "false")
            for y, z, x in np.argwhere(looked[blocks]):
                check(int(x) + cx * 16, int(y) - 64, int(z) + cz * 16, int(blocks[y, z, x]))
        if cut:
            break

    def owner(x, y, z):
        best = None
        for kind, piece, b, facing, where in pieces:
            if b[0] <= x <= b[3] and b[1] <= y <= b[4] and b[2] <= z <= b[5]:
                size = (b[3] - b[0] + 1) * (b[4] - b[1] + 1) * (b[5] - b[2] + 1)
                if best is None or size < best[0]:
                    best = size, f"{kind} {where or piece} +{x - b[0]},{y - b[1]},{z - b[2]} facing {facing}"
        c = w.column(x >> 4, z >> 4)
        return best[1] if best else "in the land " + (c[2].get(y >> 4, "?") if c else "?")

    print(f"{seen} chunks in {time.time() - started:.0f} s{' (stopped by --seconds, not the whole world)' if cut else ''}")
    for kind in sorted(found, key=lambda k: -len(found[k])):
        if a.kinds and not any(k in kind for k in a.kinds.split(",")):
            continue
        groups = collections.defaultdict(list)
        for x, y, z, text in found[kind]:
            groups[owner(x, y, z).split(" +")[0]].append((x, y, z, text))
        print(f"\n== {kind}: {len(found[kind])}")
        for g, hits in sorted(groups.items(), key=lambda e: -len(e[1])):
            print(f"  {len(hits):5} {g}")
            for x, y, z, text in hits[:: max(1, len(hits) // a.show)][:a.show]:
                o = owner(x, y, z)
                print(f"          {x} {y} {z}  {text}  [{o.split(' +')[1] if ' +' in o else ''}]")


if __name__ == "__main__":
    main()
