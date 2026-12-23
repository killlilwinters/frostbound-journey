"""Offline structural, registry and placement checks for the compiled village. Stdlib only."""
import gzip
import io
import json
import struct
import sys
import zipfile
from collections import Counter, defaultdict
from functools import cache
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
RES = ROOT / "src/main/resources"
DATA = RES / "data/frostbound"
WORLD = DATA / "worldgen"
JAR = Path.home() / ".gradle/caches/neoformruntime/artifacts/minecraft_26.4.1_client.jar"
FB, MC = "frostbound:", "minecraft:"
BASE = FB + "festive_village/"
EMPTY, AIR = MC+"empty", MC+"air"
DIR = {"north": (0, -1), "east": (1, 0), "south": (0, 1), "west": (-1, 0)}


def check(test, *info):
    if not test:
        raise ValueError(" ".join(map(str, info)))


def read_nbt(path):
    stream = io.BytesIO(gzip.decompress(path.read_bytes()))

    def num(fmt):
        return struct.unpack(">"+fmt, stream.read(struct.calcsize(fmt)))[0]

    def read(t):
        if t == 3:
            return num("i")
        if t == 6:
            return num("d")
        if t == 8:
            return stream.read(num("H")).decode("ascii")
        if t == 9:
            kind = num("B")
            return [read(kind) for _ in range(num("i"))]
        check(t == 10, path, "unexpected NBT tag", t)
        compound = {}
        while child := num("B"):
            key = read(8)
            check(key not in compound, path, "duplicate key", key)
            compound[key] = read(child)
        return compound

    check(stream.read(3) == b"\x0a\0\0", path, "invalid root")
    root = read(10)
    check(not stream.read() and root["DataVersion"] == 5141, path, "version or trailing data")
    return root


def local(path):
    return json.loads(path.read_text(encoding="utf8"))


class Validator:
    def __init__(self, jar):
        self.jar = jar
        self.pools = {}
        self.templates = {}
        self.joints = defaultdict(list)
        self.tables = set()
        self.blocks = set()
        self.stats = Counter()

    def json_file(self, kind, name, folder="data"):
        ns, path = name.split(":")
        check(ns in ("minecraft", "frostbound") and path, name)
        key = f"{folder}/{ns}/{kind}/{path}.json"
        if ns == "minecraft":
            check(key in self.jar.NameToInfo, "missing in client jar", key)
            return json.loads(self.jar.read(key))
        return local(RES / key)

    @cache
    def properties(self, name):
        data = self.json_file("blockstates", name, "assets")
        values = defaultdict(set)

        def collect(condition):
            for key, value in condition.items():
                if key in ("AND", "OR"):
                    for part in value:
                        collect(part)
                else:
                    values[key].update(value.split("|"))

        for variant in data.get("variants", {}):
            if variant:
                collect(dict(item.split("=") for item in variant.split(",")))
        for part in data.get("multipart", []):
            collect(part.get("when", {}))
        return values

    def state(self, s):
        check(set(s) in ({"id"}, {"id", "properties"}), "bad 26.4 palette", s)
        name = s["id"]
        check(name != MC+"structure_block", "structure marker", s)
        allowed = self.properties(name)
        for k, v in s.get("properties", {}).items():
            check(v in allowed.get(k, ()), "unknown property or value", name, k, v)
        self.blocks.add(name)

    def loot(self, name):
        if name in self.tables:
            return
        self.tables.add(name)
        data = self.json_file("loot_table", name)
        for pool in data["pools"]:
            for entry in pool["entries"]:
                if entry["type"] == MC+"item":
                    self.json_file("items", entry["name"], "assets")
                elif entry["type"] == MC+"loot_table":
                    self.loot(entry["value"])

    def template(self, name, road):
        if name in self.templates:
            return
        check(name.startswith(FB), "unexpected template", name)
        root = read_nbt(DATA / "structure" / (name[len(FB):]+".nbt"))
        w, h, d = root["size"]
        self.templates[name] = (w, d)
        for s in root["palette"]:
            self.state(s)
        cells = {}
        points = defaultdict(list)
        feet = 1 if road else 2
        for b in root["blocks"]:
            p = x, y, z = tuple(b["pos"])
            check(p not in cells and 0 <= x < w and 0 <= y < h and 0 <= z < d, name, p)
            check(0 <= b["state"] < len(root["palette"]), name, "state index", p)
            s = root["palette"][b["state"]]
            block = cells[p] = s["id"]
            nbt = b.get("nbt", {})
            check(nbt.get("mode") != "DATA" and nbt.get("id") != MC+"structure_block", name, p)
            if "LootTable" in nbt:
                self.loot(nbt["LootTable"])
            if block == MC+"jigsaw":
                face, up = s["properties"]["orientation"].split("_")
                dx, dz = DIR[face]
                check(up == "up" and nbt["id"] == block and nbt["joint"] == "aligned" and
                      nbt["final_state"] == AIR and y == feet and
                      not (0 <= x+dx < w and 0 <= z+dz < d), name, p, "invalid jigsaw")
                self.joints[name].append((p, face, nbt))
                cells[p] = AIR
            elif block.startswith(FB):
                points[block[len(FB):]].append((p, s.get("properties", {})))
        # Full footprint including foundation, even beneath doors and jigsaws.
        for x in range(w):
            for z in range(d):
                for y in range(feet):
                    check(cells.get((x,y,z), AIR) not in (AIR, MC+"structure_void", MC+"cave_air",
                                                         MC+"void_air", MC+"water"),
                          name, "missing floor or foundation", (x,y,z))
        for (x, y, z), _, _ in self.joints[name]:
            check(cells.get((x,y+1,z)) == AIR, name, "blocked connector", (x,y,z))
        for (x, y, z), _ in points["festive_snowman"]:
            check(cells.get((x,y+1,z)) == AIR, name, "snowman clearance", (x,y,z))

        residents = set()
        for e in root["entities"]:
            x, y, z = e["blockPos"]
            check(e["nbt"]["id"] == MC+"villager" and
                  e["nbt"]["VillagerData"] == dict(type=MC+"snow", profession=MC+"none", level=1)
                  and e["pos"] == [x+0.5, y, z+0.5] and all(type(v) is float for v in e["pos"]),
                  name, "villager data", e)
            check(cells.get((x,y-1,z), AIR) != AIR and cells.get((x,y,z)) == AIR and
                  cells.get((x,y+1,z)) == AIR, name, "blocked spawn", e)
            residents.add((x,y,z))
        check(len(residents) == len(root["entities"]), name, "duplicate resident")
        for pool, job in (("merchant", "winter_market_stall"), ("workshop", "firework_workbench"),
                          ("fair", "croupier_podium")):
            if any(j["name"] == BASE+pool for _, _, j in self.joints[name]):
                check(len(points[job]) == 1, name, "missing workstation", job)
                (x,y,z), _ = points[job][0]
                check(any((x+dx,y,z+dz) in residents for dx,dz in DIR.values()), name, job, "unattended")
        if name.endswith("/holiday_fair_plaza"):
            check(len(residents) == 2 and len(points["aurora_slot_machine"]) == 4 and
                  len(points["snowball_target"]) == 5 and len(points["gallery_bell"]) == 1 and
                  points["reindeer_plushie"] and points["snowman_plushie"], name, "fair fixtures")
            (x,y,z), state = points["gallery_bell"][0]
            dx,dz = DIR[state["facing"]]
            for (i,j,k), target in points["snowball_target"]:
                check(1 <= (i-x)*dx+(k-z)*dz <= 16 and abs((i-x)*dz-(k-z)*dx) <= 8 and
                      abs(j-y) <= 4 and target["raised"] == "false", name, "gallery", (i,j,k))
        if name.startswith(FB+"holiday_fair/"):
            check(len(points["cocoa_cauldron"]) == 1, name, "missing cocoa")
        self.stats.update(blocks=len(cells), residents=len(residents), columns=w*d,
                          joints=len(self.joints[name]))

    def pool(self, key):
        if key in self.pools:
            return
        data = self.pools[key] = self.json_file("worldgen/template_pool", key)
        self.pool(data["fallback"])
        for entry in data["elements"]:
            e = entry["element"]
            check(entry["weight"] > 0 and e["element_type"] == MC+"single_pool_element" and
                  e["projection"] in ("terrain_matching", "rigid"), key, entry)
            processors = e["processors"]
            if isinstance(processors, str):
                processors = self.json_file("worldgen/processor_list", processors)
            for processor in processors["processors"]:
                for rule in processor["rules"]:
                    for part in ("input_predicate", "location_predicate"):
                        self.state({"id": rule[part]["block"]})
                    self.state({"id": rule["output_state"]})
            self.template(e["location"], e["projection"] == "terrain_matching")

    def options(self, pool):
        return [e["element"]["location"] for e in self.pools[pool]["elements"]]

    def graph(self, start):
        self.pool(start)
        pending = self.options(start)
        seen = set()
        while pending:
            name = pending.pop()
            if name in seen:
                continue
            seen.add(name)
            for p, _, j in self.joints[name]:
                key = j["pool"]
                self.pool(key)
                if key == EMPTY:
                    check(j["target"] == EMPTY and j["name"] != EMPTY, name, p, "invalid inlet")
                    continue
                visited = set()
                while key != EMPTY:
                    check(key not in visited, "fallback cycle", key)
                    visited.add(key)
                    choices = self.options(key)
                    check(choices, "no pieces", key)
                    for child in choices:
                        check(any(k["name"] == j["target"] for _, _, k in self.joints[child]),
                              name, p, "unmatched target", j["target"], key, child)
                        pending.append(child)
                    key = self.pools[key]["fallback"]
        check(seen == set(self.templates), "unreachable templates")
        for path in (WORLD / "template_pool/festive_village").glob("*.json"):
            check(BASE+path.stem in self.pools, "unreachable pool", path)
        for kit in ("alpine_village", "holiday_fair", "festive_village"):
            for p in (DATA / "structure" / kit).glob("*.nbt"):
                check(FB+kit+"/"+p.stem in seen, "unused template", p)

    def footprint(self, name, origin, rotation, depth):
        # All normal choices, including the widest house. Alternatives at the same
        # connector are mutually exclusive. Sibling subtrees must never overlap.
        def world(x, z):
            for _ in range(rotation):
                x, z = -z, x
            return x+origin[0], z+origin[1]

        w, d = self.templates[name]
        area = {world(x, z) for x in range(w) for z in range(d)}
        for (x, _, z), face, link in self.joints[name]:
            if link["pool"] == EMPTY:
                continue
            check(depth > 0, name, "exceeds jigsaw depth")
            dx, dz = DIR[face]
            tx, tz = world(x+dx, z+dz)
            branch = set()
            for child in self.options(link["pool"]):
                (u, _, v), side, _ = next(k for k in self.joints[child] if k[2]["name"] == link["target"])
                turns = (rotation + list(DIR).index(face)+2-list(DIR).index(side)) % 4
                for _ in range(turns):
                    u, v = -v, u
                occupied = self.footprint(child, (tx-u,tz-v), turns, depth-1)
                check(area.isdisjoint(occupied), name, "lot collision", child, sorted(area & occupied)[:3])
                branch.update(occupied)
            area.update(branch)
        return area

    def run(self):
        structure = local(WORLD / "structure/festive_village.json")
        placement = local(WORLD / "structure_set/festive_village.json")
        check(placement["structures"] == [{"structure": FB+"festive_village", "weight": 1}], "structure set")
        check(structure["biomes"] == "#frostbound:has_structure/festive_village", "biome tag")
        biomes = self.json_file("tags/worldgen/biome", structure["biomes"][1:])["values"]
        check(set(biomes) == {FB+b for b in ("gift_tundra","frosted_pine_valley","midnight_astral_snowfield","frozen_toybox_valley")},
              "wrong biomes", biomes)
        for b in biomes:
            self.json_file("worldgen/biome", b)
        start = structure["start_pool"]
        self.graph(start)
        square, = self.options(start)
        check(square == FB+"holiday_fair/village_square_tree" and
              self.options(BASE+"fair") == [FB+"holiday_fair/holiday_fair_plaza"] and
              max(self.joints[square], key=lambda j: j[2]["selection_priority"])[2]["pool"] == BASE+"fair",
              "square and priority fair connection required")
        w, d = self.templates[square]
        radius = max(abs(n) for p in self.footprint(square, (-(w//2), -(d//2)), 0, structure["size"]) for n in p)
        check(radius < structure["max_distance_from_center"], "village too large", radius)
        print(f"PASS {len(self.pools)-1} pools + minecraft:empty, {len(self.templates)} templates, "
              f"{self.stats['joints']} jigsaws, {len(self.tables)} loot tables")
        print(f"PASS {len(self.blocks)} block IDs and properties, {self.stats['blocks']} cells, "
              f"{self.stats['columns']} supported columns, {self.stats['residents']} villager spawns")
        print(f"PASS square, fair, gallery, workstations, biome tag, all primary lot choices collision-free "
              f"(radius {radius}, limit {structure['max_distance_from_center']})")


if __name__ == "__main__":
    with zipfile.ZipFile(sys.argv[1] if len(sys.argv) > 1 else JAR) as jar:
        Validator(jar).run()
