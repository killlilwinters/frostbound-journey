"""Generate the Alpine village kit with Python 3.13 -I and Pillow.

Local XYZ, south = +Z. Match holiday_fair: foundation Y0, surface Y1,
feet Y2. After placement remove DATA blocks and resolve their metadata.
"""
import gzip
import io
import json
import math
import random
import struct
from collections import Counter
from functools import cache
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

HERE = Path(__file__).resolve().parent
OUT = HERE.parents[2] / "src/main/resources/data/frostbound/structure/alpine_village"
REG = json.loads((HERE.parent / "block_registry_26_4_1.json").read_text())["blocks"]
DIR = dict(north=(0, -1), east=(1, 0), south=(0, 1), west=(-1, 0))
LIGHTS = "fairy_light_spruce_leaves"
BOUGHS = "ornament_spruce_leaves"
DATA = "structure_block mode=data"
FIRE = "campfire facing=south lit=true"
SNOW = "snow_block"


def require(ok, *details):
    if not ok:
        raise ValueError(details)


@cache
def state(spec):
    short, *props = spec.split()
    name = ("minecraft:" if "minecraft:" + short in REG else "frostbound:") + short
    require(name in REG, "unknown block", name)
    entry = {"Name": name}
    if props:
        parsed = dict(p.split("=") for p in props)
        require(len(parsed) == len(props), "duplicate property", spec)
        for k, v in parsed.items():
            require(v in REG[name].get(k, []), spec, REG[name])
        entry["Properties"] = parsed
    return entry


# Same Java NBT subset as toybox_candy. All strings in the structures are ASCII.
def string(s):
    return struct.pack(">H", len(s)) + s.encode("ascii")


def tag(value):
    if isinstance(value, int):
        return 3, struct.pack(">i", value)
    if isinstance(value, str):
        return 8, string(value)
    if isinstance(value, list):
        items = [tag(i) for i in value]
        kind = items[0][0] if items else 10
        require(all(i == kind for i, _ in items), "mixed list")
        return 9, struct.pack(">Bi", kind, len(items)) + b"".join(b for _, b in items)
    data = bytearray()
    for k, v in value.items():
        kind, payload = tag(v)
        data.extend(bytes([kind]) + string(k) + payload)
    return 10, bytes(data) + b"\x00"


def decode(data):
    stream = io.BytesIO(gzip.decompress(data))

    def num(fmt):
        return struct.unpack(">" + fmt, stream.read(struct.calcsize(fmt)))[0]

    def read(kind):
        if kind == 3:
            return num("i")
        if kind == 8:
            return stream.read(num("H")).decode("ascii")
        if kind == 9:
            item = num("B")
            return [read(item) for _ in range(num("i"))]
        require(kind == 10, "unexpected NBT tag", kind)
        result = {}
        while t := num("B"):
            key = read(8)
            result[key] = read(t)
        return result

    require(stream.read(3) == b"\x0a\x00\x00", "invalid root")
    root = read(10)
    require(not stream.read(), "trailing bytes")
    return root


def span(a, b):
    return range(a, b + 1)


SMALL_A = "alpine_cottage_small_a"
SMALL_B = "alpine_cottage_small_b"
MEDIUM_A = "alpine_cottage_medium_a"
MEDIUM_B = "alpine_cottage_medium_b"
CHALET = "alpine_chalet_large"
SHOP = "winter_merchant_stall_house"
WORKS = "pyrotechnician_workshop"
STABLE = "reindeer_stable"
WELL = "village_well_cocoa"
# XYZ bounds, primary profession, workstation, residents.
KIT = {
    SMALL_A: ((9, 10, 11), "toolsmith", "smithing_table", 1),
    SMALL_B: ((9, 10, 11), "cleric", "brewing_stand", 1),
    MEDIUM_A: ((11, 14, 13), "cartographer", "cartography_table", 2),
    MEDIUM_B: ((11, 14, 13), "librarian", "lectern", 2),
    CHALET: ((15, 17, 15), "shepherd", "loom", 3),
    SHOP: ((11, 10, 11), "butcher", "smoker", 1),
    WORKS: ((11, 12, 11), "fletcher", "fletching_table", 1),
    STABLE: ((15, 9, 11), "farmer", "composter", 1),
    "lamppost_a": ((3, 6, 3), None, None, 0),
    "lamppost_b": ((3, 6, 3), None, None, 0),
    "lamppost_c": ((3, 6, 3), None, None, 0),
    WELL: ((7, 6, 7), None, None, 0),
}
COTTAGE_LOOT = "frostbound:chests/village_cottage"
STABLE_LOOT = "frostbound:chests/village_stable"
FREE = ("air", DATA)


class Piece:
    def __init__(self, name):
        self.name = name
        size, self.profession, self.station, self.residents = KIT[name]
        self.w, self.h, self.d = size
        self.cx, self.cz = self.w//2, self.d//2
        self.front = self.d-2
        self.timber = "dark_oak" if name in (SMALL_B, MEDIUM_A, WORKS, STABLE) else "spruce"
        self.log = self.timber+"_log"
        self.cells = {}
        self.markers = []
        self.floors = set()
        self.steps = set()
        self.box(0, 0, 0, self.w-1, 0, self.d-1, "stone_bricks")
        self.box(0, 1, 0, self.w-1, 1, self.d-1, SNOW)
        # Explicit walking air also clears snow and vegetation from the porch.
        self.box(0, 2, 0, self.w-1, 3, self.d-1, "air")
        if self.residents:
            self.box(1, 1, 1, self.w-2, 1, self.front, "cobblestone")
            self.floor(2, 2, self.w-3, self.front-1, 1)
            self.box(1, 2, 1, self.w-2, 5, self.front, "air")

    def get(self, x, y, z):
        return self.cells.get((x, y, z), "air")

    def put(self, x, y, z, spec):
        state(spec)
        require(self.get(x, y, z) != DATA, self.name, "covered marker", x, y, z)
        self.cells[x, y, z] = spec

    def box(self, x, y, z, x2, y2, z2, spec):
        for i in span(x, x2):
            for j in span(y, y2):
                for k in span(z, z2):
                    self.put(i, j, k, spec)

    def floor(self, x, z, x2, z2, y):
        self.box(x, y, z, x2, y, z2, "spruce_planks")
        self.floors.update((i, y+1, k) for i in span(x, x2) for k in span(z, z2))

    def mark(self, x, y, z, name, facing="south"):
        require(self.get(x, y, z) == "air" and facing in DIR, self.name, name, x, y, z)
        self.put(x, y, z, DATA)
        self.markers.append(dict(name=name, pos=[x, y, z], facing=facing))

    def entry(self, left, z, y=2, gate=False):
        for x, hinge in ((left, "left"), (left+1, "right")):
            if gate:
                self.put(x, y, z, "spruce_fence_gate facing=south")
                self.put(x, y+1, z, "air")
            else:
                for half, h in (("lower", y), ("upper", y+1)):
                    self.put(x, h, z, f"{self.timber}_door facing=north hinge={hinge} half={half}")
            if y == 2:
                self.put(x, 1, z, "spruce_planks")
                self.put(x, 1, z+1, "stone_bricks")
        if y == 2:
            self.mark(left, y, z+1, "building_entrance")

    def pendant(self, x, y, z, kind="lantern"):
        ceiling = next(h for h in range(y+1, self.h) if self.get(x, h, z) not in FREE)
        self.box(x, y+1, z, x, ceiling-1, z, "iron_chain axis=y")
        self.put(x, y, z, kind+" hanging=true")

    def bed(self, x, y, z, color):
        for dz, part in enumerate(("head", "foot")):
            self.put(x, y, z+dz, f"{color}_bed facing=north part={part}")

    def chimney(self, x, z):
        top = self.h-1
        self.box(x, 2, z, x, top-2, z, "cobblestone")
        facing = "west" if x == self.w-2 else "north" if z == self.front else "south"
        self.put(x, 2, z, "furnace facing="+facing)
        self.put(x, 4, z, "stone_bricks")
        self.put(x, top-2, z, "chiseled_stone_bricks")
        self.put(x, top-1, z, FIRE)
        # Recess the fire in a metal chimney pot, using the roof as one
        # of the sides wherever the pitch is high enough.
        for face,(dx,dz) in DIR.items():
            if self.get(x+dx, top-1, z+dz) == "air":
                self.put(x+dx, top-1, z+dz, "iron_trapdoor open=true facing="+face)
        self.mark(x, top, z, "chimney_smoke")

    def fences(self):
        # Set rail connections explicitly for known-shape template placement.
        for (x, y, z), spec in list(self.cells.items()):
            if spec.endswith("_fence"):
                for face, (dx, dz) in DIR.items():
                    other = self.get(x+dx, y, z+dz).split()[0]
                    if other.endswith(("_log", "_fence", "_fence_gate", "_planks")):
                        spec += " "+face+"=true"
                self.put(x, y, z, spec)

    def encode(self):
        self.fences()
        size = [max(axis)+1 for axis in zip(*self.cells)]
        check(self, size)
        specs = sorted(set(self.cells.values()))
        indices = {s: i for i, s in enumerate(specs)}
        meta = {tuple(m["pos"]): m["name"] for m in self.markers}
        blocks, loot, stations = [], [], []
        for p in sorted(self.cells, key=lambda p: (p[1], p[0], p[2])):
            spec = self.cells[p]
            short = spec.split()[0]
            block = dict(pos=list(p), state=indices[spec])
            if p in meta:
                block["nbt"] = dict(id="minecraft:structure_block", mode="DATA", metadata=meta[p])
            if short in ("barrel", "chest"):
                table = STABLE_LOOT if self.name == STABLE else COTTAGE_LOOT
                block["nbt"] = dict(id="minecraft:"+short, LootTable=table)
                loot.append(dict(pos=list(p), table=table))
            if short == self.station:
                stations.append(list(p))
            blocks.append(block)
        root = dict(DataVersion=5141, size=size, palette=list(map(state, specs)),
                    blocks=blocks, entities=[])
        data = gzip.compress(b"\x0a\x00\x00" + tag(root)[1], mtime=0)
        require(decode(data) == root, self.name, "NBT round trip")
        require(bool(loot) == bool(self.residents) and len(stations) == int(bool(self.station)),
                self.name, "missing loot or profession station")
        row = dict(id="frostbound:alpine_village/"+self.name, size=size, surface_y=1, feet_y=2,
                   markers=self.markers, profession=self.profession,
                   workstation="minecraft:"+self.station if self.station else None,
                   workstation_pos=stations[0] if stations else None,
                   loot_tables=sorted({item["table"] for item in loot}), containers=loot)
        return row, data


def shell(b):
    """Cut a timber frame to the pitch of the roof, with solid snow support."""
    name, w, d, f = b.name, b.w, b.d, b.front
    cross = name in (SMALL_B, MEDIUM_B, SHOP, STABLE)
    plaster = "calcite" if b.timber == "spruce" else "white_concrete"
    accent = "red_wool" if b.timber == "spruce" else "green_wool"
    eave = {MEDIUM_A: 7, MEDIUM_B: 7, CHALET: 9, STABLE: 5}.get(name, 5)
    peak = b.h-2 if name in (SMALL_A, SMALL_B, SHOP, STABLE) else b.h-3
    ridge = "dark_oak_log axis=" + ("x" if cross else "z")
    def pitch(x, z):
        run = min(z, d-1-z) if cross else min(x, w-1-x)
        if name == WORKS:
            # Twin unequal gables over the mixing room and the rocket rack.
            run = max(0, 4-abs(x-3), 3-abs(x-8))
        if name == SHOP:
            run = min(z, 8-z) if z <= 8 else 0
        if name == MEDIUM_B:
            run = min(run, 2+min(x, w-1-x))  # half hips
        return min(peak, eave+run)

    for x in range(w):
        for z in range(d):
            if name == SHOP and z > 7 and x > 4:
                continue
            h = pitch(x, z)
            end = z in (0, d-1) if not cross else x in (0, w-1)
            along = z if cross else x
            mid = 4 if name == SHOP else b.cz if cross else b.cx
            face = ("south" if along < mid else "north") if cross else (
                "east" if x < (3 if name == WORKS and x < 6 else 8 if name == WORKS else mid)
                else "west")
            # Plank subroof closes the diagonal gaps under the exposed stair trim.
            b.put(x, h-1, z, "dark_oak_planks")
            edge = end or h == eave or (x+z*3) % 7 == 0
            if h == peak:
                b.put(x, h, z, ridge)
            elif edge:
                b.put(x, h, z, b.timber+"_stairs facing="+face)
            else:
                b.put(x, h, z, "spruce_planks")
            if not end or h == peak:
                if (edge and h < peak) or ((2*x+z) % 4 == 1 and h < peak):
                    b.put(x, h+1, z, SNOW)
                else:
                    b.put(x, h+1, z, "snow layers="+str(2+(x*7+z*3) % 5))
            if h == eave and (x+z) % 3 != 1 and (x in (0,w-1) or z == 0):
                b.put(x, h-2, z, "icing_drip")

    # Each storey has a header, stone sill and paired lights between posts.
    for x in span(1, w-2):
        for z in span(1, f):
            side = x in (1, w-2)
            if not side and z not in (1, f):
                continue
            u, length = (z, f) if side else (x, w-2)
            post = u in (1, length) or (u % 4 == 1 and length-u >= 2)
            for y in range(2, pitch(x, z)-1):
                spec = plaster
                if y == 2:
                    spec = "stone_bricks"
                if y in (3, 4, 7, 8) and u % 4 in (2, 3):
                    # Clear panes towards the street and the garden to look out of; the others glow.
                    spec = "candlelit_glass" if side or y > 4 else "glass_pane"
                if y == 5 or (y == 6 and name == CHALET):
                    spec = b.log + (" axis=z" if side else " axis=x")
                if post:
                    spec = b.log
                b.put(x, y, z, spec)

    # Festoon, holly and scarlet bow stand proud of the main lintel.
    left = {SMALL_B: 3, SHOP: 2, WORKS: 3}.get(name, b.cx)
    b.entry(left, f, gate=name == STABLE)
    stop = 4 if name == SHOP else w-2
    for x in span(1, stop):
        b.put(x, 4, f+1, LIGHTS if x % 2 else BOUGHS)
        if not cross and pitch(x, f+1) >= 7 and x in (2, stop-1):
            b.put(x, 5, f+1, LIGHTS)
    for x in (left-1, left+2):
        if 0 < x <= stop:
            b.put(x, 5, f+1, LIGHTS)
    for x in (left, left+1):
        b.put(x, 4, f+1, "holly_bush")
        b.put(x, 5, f+1, "red_wool")
    for x in (left-1, left+2):
        if 0 < x <= stop:
            b.put(x, 4, f+1, "red_ornament_glass")
            b.put(x, 3, f+1, "star_lantern hanging=true")
    for x in (1, stop):
        if b.get(x, 3, f+1) == "air":
            b.put(x, 3, f+1, "ice_lantern hanging=true")
    for x in (0, w-1):
        for z in range(2, f, 3):
            if name == SHOP and z > 7:
                continue
            h = pitch(x, z)
            b.put(x, h-2, z, "icing_drip")
    if name != SHOP:
        b.mark(w-2, 2, f+1, "festive_snowman")
        b.put(w-2, 3, f+1, "air")
    # Inlaid runners leave both door leaves completely clear.
    for x in (left, left+1):
        for z in range(3, f):
            b.put(x, 1, z, accent if (z+1) % 4 else "white_wool")


def gable(b, center, top, z, radius):
    """A projecting, snow-capped triangular window with a luminous finial."""
    for x in span(center-radius, center+radius):
        y = top-abs(x-center)
        for j in span(top-radius, y-1):
            b.put(x, j, z, "candlelit_glass" if x != center else b.log)
        if x == center:
            b.put(x, y, z, "ochre_froglight")
        else:
            b.put(x, y, z, "dark_oak_stairs facing="+("east" if x < center else "west"))
        b.put(x, y+1, z, SNOW)


def upper_floor(b):
    chalet = b.name == CHALET
    deck, end = (6, b.front-3) if chalet else (5, 5)
    b.floor(2, 2, b.w-3, end, deck)
    b.box(2, deck+1, 2, b.w-3, deck+2, end, "air")
    # A straight flight with a full landing on both ends and a protected void.
    sx = 3 if chalet else (4 if b.name == MEDIUM_A else b.w-5)
    for n in range(deck-1):
        z, y = 5+n, deck-n
        b.box(sx, 2, z, sx, y-1, z, "dark_oak_planks")
        b.box(sx, y+1, z, sx, deck+2, z, "air")
        b.put(sx, y, z, "spruce_stairs facing=north")
        b.floors.discard((sx, deck+1, z))
        b.steps.add((sx, y+1, z))
        if chalet:
            for x in (sx-1, sx+1):
                b.put(x, deck+1, z, "spruce_fence")
    if not chalet:
        for x in span(2, b.w-3):
            if x != sx:
                b.put(x, deck+1, end, "spruce_fence")
        bx = 7 if sx == 4 else 3
        b.bed(bx, deck+1, 2, "green")
        b.put(b.cx, deck+1, 2, "bookshelf")
        b.put(b.cx, deck+2, 2, "lantern")
        b.mark(b.cx, deck+1, 3, "winter_villager")
        b.pendant(b.cx, deck+3, 4, "star_lantern")
    else:
        # Recess the upper facade to leave three walkable rows behind the rail.
        b.floor(1, end+1, b.w-2, b.front+1, deck)
        b.box(2, deck+1, end+1, b.w-3, 9, b.front+1, "air")
        for x in span(1, b.w-2):
            b.put(x, deck, b.front+1, "dark_oak_log axis=x")
            b.put(x, deck+1, b.front+1, "dark_oak_fence")
            for y in span(deck+1, 10):
                b.put(x, y, end+1, b.log if x % 3 == 1 else
                      "candlelit_glass" if y <= 8 else "calcite")
            if x in (1, b.w-2):
                for z in span(end+1, b.front+1):
                    b.put(x, deck+1, z, "dark_oak_fence")
            if x in (2, 5, 9, 12):
                b.put(x, deck+1, b.front+1, LIGHTS)
                b.put(x, deck+2, b.front+1, "star_lantern")
        b.entry(b.cx, end+1, deck+1)
        for x, color in ((8, "blue"), (10, "red")):
            b.bed(x, deck+1, 2, color)
            b.mark(x, deck+1, 5, "winter_villager")
        b.put(9, 7, 2, "bookshelf")
        b.put(9, 8, 2, "lantern")
        b.box(6, 6, 4, 8, 6, 11, "red_wool")
        b.box(11, 7, 8, 11, 7, 10, "dark_oak_stairs facing=east")
        b.put(9, 7, 9, "spruce_slab type=top")
        b.put(9, 8, 9, "cake")
        b.pendant(7, 10, 7, "star_lantern")
        gable(b, 7, 13, b.front+1, 3)


def home(name):
    b = Piece(name)
    shell(b)
    f, r = b.front, b.w-3
    if name in (MEDIUM_A, MEDIUM_B, CHALET):
        upper_floor(b)
    # A stove and counter on the north wall. Bed, night lamp and workbench
    # face into the central aisle, clear of the staircase and the front door.
    flue = {SMALL_A: (7, 3), SMALL_B: (6, 9), MEDIUM_B: (2, 2)}.get(name, (r, 2))
    b.chimney(*flue)
    bed_x = r if name in (SMALL_B, MEDIUM_B) else 2
    b.bed(bed_x, 2, 3, "red" if bed_x == 2 else "blue")
    b.put(bed_x, 2, 2, "bookshelf")
    b.put(bed_x, 3, 2, "lantern")
    b.put(b.cx, 2, 2, "crafting_table")
    b.put(b.cx+1, 2, 2, "chest")
    b.put(r, 2, f-2, b.station+(" facing=west" if b.station in ("lectern", "loom") else ""))
    b.put(2, 2, f-1, "dark_oak_stairs facing=west")
    b.put(2, 2, f-2, "spruce_slab type=top")
    b.put(2, 3, f-2, "red_candle candles=3 lit=true")
    b.mark(b.cx, 2, 4, "winter_villager")
    b.pendant(b.cx, 4, f-2)
    if name == SMALL_A:
        gable(b, 4, 8, f+1, 2)
        b.put(r, 2, 4, "anvil facing=west")
        b.put(0, 2, 4, "spruce_log axis=z")
        b.put(0, 2, 5, "spruce_log axis=z")
    elif name == SMALL_B:
        # Transverse ridge, projecting apothecary oriel and stained potion shelf.
        for z in span(4, 6):
            b.put(8, 2, z, "dark_oak_planks")
            b.put(8, 3, z, "green_ornament_glass")
            b.put(8, 4, z, "dark_oak_slab type=top")
            b.put(8, 5, z, "snow layers=3")
        b.put(2, 2, 4, "water_cauldron level=3")
        b.put(2, 2, 5, "bookshelf")
        b.put(2, 3, 5, "potted_red_mushroom")
        gable(b, 4, 7, f+1, 1)
    elif name == MEDIUM_A:
        gable(b, 5, 10, f+1, 3)
        for x in (2, 8):
            b.box(x, 2, 8, x, 3, 8, "bookshelf")
            b.put(x, 4, 8, "lantern")
        b.put(6, 2, 7, "spruce_slab type=top")
        b.put(7, 2, 7, "spruce_stairs facing=east")
    elif name == MEDIUM_B:
        for center in (3, 7):
            for z in span(f-1, f+1):
                gable(b, center, 9, z, 1)
        for z in (6, 7, 8):
            b.box(2, 2, z, 2, 3, z, "bookshelf")
        b.put(4, 2, 7, "dark_oak_slab type=top")
        b.put(4, 3, 7, "lantern")
        b.put(5, 2, 7, "spruce_stairs facing=east")
    elif name == CHALET:
        for x in (2, 12):
            b.box(x, 2, f+1, x, 5, f+1, "dark_oak_log")
            b.pendant(x, 4, 6)
        for z in (6, 7, 8, 9):
            b.put(9, 2, z, "dark_oak_slab type=top")
            for x, face in ((8, "west"), (10, "east")):
                b.put(x, 2, z, "spruce_stairs facing="+face)
        b.put(9, 3, 6, "green_candle candles=2 lit=true")
        b.put(9, 3, 8, "cake")
        b.box(12, 2, 6, 12, 3, 9, "bookshelf")
        b.put(12, 4, 8, "porcelain_angel rotation=4")
        b.put(12, 2, 10, "barrel facing=west")
        b.pendant(9, 5, 7)
    return b


def merchant():
    b = Piece(SHOP)
    shell(b)
    # Fold the living room back from the street for a covered market counter.
    b.box(5, 2, 7, 9, 5, 9, "air")
    b.box(5, 2, 7, 9, 4, 7, "calcite")
    b.box(5, 2, 8, 5, 4, 9, b.log)
    b.box(7, 3, 7, 8, 3, 7, "glass_pane")
    for y, half in ((2, "lower"), (3, "upper")):
        b.put(6, y, 7, "spruce_door facing=north half="+half)
    b.box(5, 5, 7, 9, 5, 7, "dark_oak_log axis=x")
    b.box(5, 1, 8, 9, 1, 9, "spruce_planks")
    for x in span(5, 10):
        red = x % 2 == 0
        for z in span(8, 10):
            b.put(x, 5 if z == 8 else 4, z, "red_wool" if red else "white_wool")
        if red:
            b.put(x, 3, 10, "red_wool_slab type=top")
    for x in (5, 10):
        b.box(x, 2, 10, x, 4, 10, "dark_oak_log")
        b.put(x, 5, 10, LIGHTS)
        b.put(x, 6, 10, "star_lantern")
    for x, stock in enumerate(("cake", "gold_gift_block", "red_gift_block", "lantern"), 6):
        b.put(x, 2, 9, "gingerbread_bricks" if x != 8 else "barrel facing=south")
        b.put(x, 3, 9, stock)
    b.mark(0, 2, 10, "festive_snowman")
    b.chimney(8, 1)
    b.bed(2, 2, 2, "green")
    b.put(2, 2, 4, "dark_oak_stairs facing=west")
    b.put(6, 2, 2, "smoker facing=south")
    b.put(7, 2, 2, "crafting_table")
    b.put(8, 2, 5, "chest")
    b.mark(4, 2, 5, "winter_villager")
    b.pendant(5, 4, 4)
    return b


def workshop():
    b = Piece(WORKS)
    shell(b)
    b.chimney(9, 3)
    b.bed(8, 2, 2, "blue")
    b.mark(5, 2, 5, "winter_villager")
    b.put(4, 2, 2, "crafting_table")
    b.put(5, 2, 2, "fletching_table")
    b.put(6, 2, 2, "cartography_table")
    b.put(2, 2, 5, "barrel facing=east")
    b.put(2, 2, 6, "chest")
    b.put(8, 2, 6, "dark_oak_stairs facing=east")
    b.pendant(4, 4, 6, "star_lantern")
    b.put(4, 3, 2, "lantern")
    # Festival rocket rack: striped charges, brass bands and coloured tips.
    for x, z, color, h in ((6, 10, "purple", 7), (7, 10, "red", 9), (8, 10, "green", 8)):
        b.box(x, 2, z, x, 3, z, "dark_oak_log")
        for y in range(4, h):
            b.put(x, y, z, color+"_wool" if y % 2 else "white_wool")
        b.put(x, h, z, "brass_block")
        b.put(x, h+1, z, color+"_ornament_glass")
    b.box(6, 2, 7, 8, 2, 7, "spruce_slab type=top")
    for x, color in enumerate(("purple", "red", "green"), 6):
        b.put(x, 3, 7, color+"_candle candles=3")
    return b


def stable():
    b = Piece(STABLE)
    shell(b)
    # Break up the long side with three open-front stalls and a hayloft.
    b.box(2, 2, 9, 6, 3, 9, "air")
    b.box(9, 2, 9, 12, 3, 9, "air")
    for x in (2, 3, 4, 5, 6, 9, 10, 11, 12):
        b.put(x, 2, 9, "spruce_fence")
        if x in (5, 9):
            b.box(x, 2, 9, x, 4, 9, b.log)
    for x in (5, 9):
        b.box(x, 2, 2, x, 2, 5, "spruce_fence")
    for x in (3, 7, 11):
        b.box(x-1, 1, 2, x+1, 1, 4, "hay_block")
        b.box(x-1, 2, 5, x+1, 2, 5, "spruce_fence")
        b.put(x, 2, 5, "spruce_fence_gate facing=south")
        b.mark(x, 2, 3, "reindeer_spawn")
        b.put(x, 4, 1, LIGHTS)
        b.pendant(x, 5, 5)
    b.chimney(12, 1)
    b.bed(2, 2, 6, "green")
    b.put(2, 2, 8, "barrel facing=east")
    b.put(12, 2, 6, "composter")
    b.box(12, 2, 7, 12, 2, 8, "hay_block axis=x")
    b.put(12, 3, 8, "hay_block")
    for x in (5, 9):
        b.put(x, 2, 6, "water_cauldron level=3")
    b.mark(6, 2, 7, "winter_villager")
    return b


def lamp(name):
    b = Piece(name)
    b.put(1, 1, 1, "chiseled_stone_bricks")
    if name == "lamppost_a":
        b.box(1, 2, 1, 1, 3, 1, "spruce_fence")
        b.put(1, 4, 1, LIGHTS)
        b.put(1, 5, 1, "star_lantern")
        for x in (0, 2):
            b.put(x, 2, 1, "holly_bush")
    elif name == "lamppost_b":
        b.box(1, 2, 1, 1, 3, 1, "dark_oak_log")
        b.box(0, 4, 1, 2, 4, 1, "dark_oak_log axis=x")
        for x in (0, 2):
            b.put(x, 3, 1, "ice_lantern hanging=true")
            b.put(x, 5, 1, "snow layers=3")
        b.put(1, 5, 1, LIGHTS)
    else:
        b.put(1, 2, 1, "candy_cane_block")
        b.put(1, 3, 1, "brass_block")
        b.put(1, 4, 1, "ochre_froglight")
        b.put(1, 5, 1, "red_wool")
        for dx, dz in DIR.values():
            b.put(1+dx, 4, 1+dz, "gold_ornament_glass")
            b.put(1+dx, 5, 1+dz, "red_wool_slab")
    return b


def well():
    b = Piece(WELL)
    for x in span(1, 5):
        for z in span(1, 5):
            r = max(abs(x-3), abs(z-3))
            if r == 2:
                b.put(x, 1, z, "stone_bricks")
            else:
                b.put(x, 1, z, "packed_ice")
                b.put(x, 2, z, "stone_brick_slab" if r else "blue_ice")
    for x in (1, 5):
        b.box(x, 2, 3, x, 4, 3, "spruce_log")
        b.put(x, 2, 4, "chocolate_bricks")
        b.put(x, 3, 4, "lantern")
        b.put(x, 2, 2, "holly_bush")
    for x in span(1, 5):
        for z in span(1, 5):
            if abs(x-3)+abs(z-3) > 3:
                continue
            h = 5 if x == 3 else 4
            b.put(x, h, z, "dark_oak_log axis=z" if x == 3 else
                  "spruce_stairs facing="+("east" if x < 3 else "west"))
            if x != 3:
                b.put(x, h+1, z, SNOW)
    b.box(2, 4, 3, 4, 4, 3, "dark_oak_log axis=x")
    b.put(3, 3, 3, "iron_chain axis=y")
    b.put(3, 4, 5, LIGHTS)
    b.put(3, 3, 5, "star_lantern hanging=true")
    b.put(3, 2, 5, "water_cauldron level=3")
    b.mark(6, 2, 5, "festive_snowman")
    return b


def routes(b):
    """Flood usable floor cells, passing through operable timber doors/gates.

    Only the flight can change elevation. The extra clearance over its lower
    tread is checked on every rise, in both directions. Never shortcut via
    furniture, a window, a roof, an outside ledge or the top of a fence.
    """
    def passable(x, y, z):
        spec = b.get(x, y, z)
        return spec in FREE or spec.split()[0].endswith(("_door", "_fence_gate"))

    def clear(x, y, z):
        return passable(x, y, z) and passable(x, y+1, z)

    entry = next(m for m in b.markers if m["name"] == "building_entrance")
    start = tuple(entry["pos"])
    left, y, z = start
    require(entry["facing"] == "south" and y == 2 and z == b.d-1, b.name, "street", entry)
    candidates = set(b.floors) | b.steps
    for x in (left, left+1):
        for k in (z, z-1, z-2):
            require(clear(x, y, k) and b.get(x, 1, k) not in FREE, b.name, "entrance", x, k)
            if k == z-1:
                require(b.get(x, 2, k).split()[0].endswith(("_door", "_fence_gate")),
                        b.name, "missing entry door", x)
            else:
                require(b.get(x, 2, k) in FREE and b.get(x, 3, k) == "air", b.name, "landing")
            candidates.add((x, y, k))
    free = set()
    for x, y, z in candidates:
        if passable(x, y, z):
            require(clear(x, y, z), b.name, "low ceiling", x, y, z, b.get(x, y+1, z))
            require(b.get(x, y-1, z) not in FREE, b.name, "missing floor", x, y, z)
            free.add((x, y, z))
    reached = set()
    stack = [start]
    while stack:
        p = x, y, z = stack.pop()
        if p not in free or p in reached:
            continue
        reached.add(p)
        for dx, dz in DIR.values():
            for dy in (-1, 0, 1):
                q = x+dx, y+dy, z+dz
                if dy:
                    high, low = (p, q) if dy < 0 else (q, p)
                    if (high not in b.steps or high[2]+1 != low[2] or
                            not passable(low[0], low[1]+2, low[2])):
                        continue
                stack.append(q)
    require(free == reached, b.name, "unreachable floor", sorted(free-reached))
    require(b.steps <= reached, b.name, "stairs blocked")
    for m in b.markers:
        if m["name"] in ("winter_villager", "reindeer_spawn"):
            require(tuple(m["pos"]) in reached, b.name, "spawn off route", m)
    for (x, y, z), spec in b.cells.items():
        kind = spec.split()[0]
        if (kind in ("chest", "barrel", "crafting_table", "cartography_table", b.station)
                or "part=head" in spec):
            require(any((x+i,y,z+k) in reached for i,k in DIR.values()),
                    b.name, "unusable", spec, x, y, z)
            if kind == "chest":
                require(b.get(x, y+1, z) == "air", b.name, "chest lid")
    return len(reached)


def check(b, size):
    require(tuple(size) == KIT[b.name][0] and all(min(a) == 0 for a in zip(*b.cells)),
            b.name, "bounds", size)
    expected = Counter()
    if b.residents:
        expected.update(building_entrance=1, winter_villager=b.residents, chimney_smoke=1,
                        festive_snowman=1)
        if b.name == STABLE:
            expected.update(reindeer_spawn=3)
        require(sum("part=head" in s for s in b.cells.values()) == b.residents, b.name, "beds")
        require(all(any(s.split()[0] == kind for s in b.cells.values())
                    for kind in ("snow", SNOW, LIGHTS, "holly_bush", "icing_drip", "lantern")),
                b.name, "seasonal detail missing")
    elif b.name == WELL:
        expected.update(festive_snowman=1)
    require(Counter(m["name"] for m in b.markers) == expected, b.name, "marker counts")
    require({p for p,s in b.cells.items() if s == DATA} ==
            {tuple(m["pos"]) for m in b.markers}, b.name, "marker index")
    for m in b.markers:
        x, y, z = m["pos"]
        if m["name"] == "chimney_smoke":
            require(b.get(x, y-1, z) == FIRE and y == b.h-1, b.name, "flue", m)
        else:
            require(b.get(x, y-1, z) not in FREE and b.get(x, y+1, z) == "air",
                    b.name, "marker clearance", m)
        if m["name"] == "reindeer_spawn":
            require(all(b.get(i, j, k) in FREE for i in span(x-1, x+1)
                        for j in span(y, y+2) for k in span(z-1, z+1)), b.name, "pen", m)
    for (x, y, z), spec in b.cells.items():
        above = b.get(x, y+1, z)
        if spec.startswith(("iron_chain", "icing_drip")) or "hanging=true" in spec:
            require(above not in FREE, b.name, "unsupported hanging block", spec, x, y, z)
        if spec.startswith("snow "):
            below = b.get(x, y-1, z)
            require(below not in FREE and "_stairs" not in below, b.name, "snow", x, y, z)
        if "half=lower" in spec:
            require(above == spec.replace("lower", "upper"), b.name, "door pair")
        if "part=head" in spec:
            require(b.get(x, y, z+1) == spec.replace("head", "foot"), b.name, "bed pair")
    solid = {p for p,s in b.cells.items() if s not in FREE}
    stack = [p for p in solid if p[1] == 0]
    while stack:
        p = x, y, z = stack.pop()
        if p in solid:
            solid.remove(p)
            stack.extend((x+i, y, z+k) for i,k in DIR.values())
            stack.extend(((x, y+1, z), (x, y-1, z)))
    require(not solid, b.name, "detached blocks", sorted(solid)[:15])
    if b.residents:
        routes(b)


# Diagram colours and shapes only. Render the actual template, hiding DATA.
INK, IVORY, AMBER = "#102337", "#edf7ff", "#ffcb6c"
PAINT = {
    SNOW:"e7f2ff", "snow":"f9fcff", "stone_bricks":"8292a1", "stone_brick_slab":"99aaba",
    "chiseled_stone_bricks":"65788a", "cobblestone":"72808e", "spruce_log":"724433",
    "spruce_door":"bc7746", "spruce_planks":"a96e45", "spruce_fence":"875137",
    "spruce_fence_gate":"ac734a", "spruce_stairs":"a36342", "spruce_slab":"a96e45",
    "dark_oak_planks":"583638", "dark_oak_fence":"5f3e35", "dark_oak_log":"4d3230",
    "dark_oak_stairs":"57312b", "dark_oak_slab":"5b4032", "dark_oak_door":"94502e",
    "calcite":"f4e8d8", "white_concrete":"f4f1e9", "candlelit_glass":"ffcc64", "glass_pane":"cfe4ea",
    "ochre_froglight":"fff4ac", "lantern":"ffb541", "star_lantern":"ffe266",
    "ice_lantern":"8deeff", "icing_drip":"bce4ff", "iron_chain":"465472",
    "red_wool":"ce2443", "green_wool":"19704b", "white_wool":"fff2dc",
    "red_wool_slab":"d42d4c", "purple_wool":"7a3fa8", "holly_bush":"23754c",
    LIGHTS:"1b7559", BOUGHS:"114c41", "chest":"b26d32", "barrel":"97512e",
    "brass_block":"df9a41", "candy_cane_block":"ee3751", "campfire":"f27531",
    "packed_ice":"7dbde4", "blue_ice":"4596d4", "chocolate_bricks":"683b36",
    "gingerbread_bricks":"bd6d38", "water_cauldron":"474456", "furnace":"606071",
    "anvil":"525266", "brewing_stand":"a07952", "porcelain_angel":"ecebe7", "potted_red_mushroom":"b73428",
    "bookshelf":"a46a42", "crafting_table":"b17d50", "cake":"fff0cc",
    "lectern":"99633b", "loom":"d2a376", "fletching_table":"cea579",
    "cartography_table":"966243", "smithing_table":"4b3f48", "smoker":"755048",
    "composter":"905534", "hay_block":"e8b043", "iron_trapdoor":"8899a9",
}
for dye, color in zip(("red","green","blue","gold","purple"), ("ea354c","28a365","4395f4","ffbe35","8a4fd0")):
    for suffix in ("_ornament_glass", "_gift_block", "_bed", "_candle"):
        PAINT[dye+suffix] = color


@cache
def shade(kind, factor):
    return tuple(min(255, round(c*factor)) for c in bytes.fromhex(PAINT[kind]))


@cache
def font(size):
    return ImageFont.load_default(size=size)


def title(b):
    return b.name.replace("_", " ").title()


def dimension(b):
    return f"{b.w} x {b.h} x {b.d}"


def isometric(b):
    width, height = 1500, 1200
    pic = Image.new("RGB", (width, height), INK)
    draw = ImageDraw.Draw(pic)
    rng = random.Random(5141)
    for y in range(height):
        t = math.sin(math.pi*y/height)
        draw.line((0, y, width, y), (16+int(11*t), 35+int(22*t), 55+int(27*t)))
    for _ in range(235):
        x, y = rng.randrange(width), rng.randrange(height)
        draw.ellipse((x-1,y-1,x+2,y+2), "#54748c")
    cells = [(p, s) for p,s in b.cells.items() if s not in FREE]
    # Look toward the south facade from the southeast. Fit the projected
    # bounds, allowing the roof peak to use the margins above the corners.
    def uv(x, y, z):
        return .866*x-.5*z, .25*x+.433*z-.866*y
    points = [uv(x+i, y+j, z+k) for (x,y,z),_ in cells
              for i,j,k in ((0,1,0),(1,0,1),(1,0,0),(0,0,1))]
    u,v = zip(*points)
    scale = min(1350/(max(u)-min(u)), 1080/(max(v)-min(v)))
    def proj(x,y,z):
        px,py = uv(x,y,z)
        return width/2+scale*(px-(max_u+min_u)/2), height/2+scale*(py-(max_v+min_v)/2)
    max_u, min_u, max_v, min_v = max(u), min(u), max(v), min(v)

    def block(x,y,z,w,h,d,kind,light=1):
        top = [proj(x+i*w, y+h, z+k*d) for i,k in ((0,0),(1,0),(1,1),(0,1))]
        low = [proj(x+i*w, y, z+k*d) for i,k in ((0,0),(1,0),(1,1),(0,1))]
        for i,f in ((1,.64),(2,.86)):
            draw.polygon((top[i],top[i+1],low[i+1],low[i]), shade(kind, light*f))
        draw.polygon(top, shade(kind, light*1.06))

    for (x,y,z), spec in sorted(cells, key=lambda pair: sum(pair[0])):
        k = spec.split()[0]
        w = h = d = 1
        light = round(rng.uniform(.95,1.04),2)
        if k.endswith("_slab") or k in ("campfire", "cake") or k.endswith("_bed"):
            h = .5
        elif k == "snow":
            h = int(spec[-1])/8
        elif k == "iron_chain":
            w = d = .14
        elif k == "icing_drip":
            w = d = .34
            h = .75
        elif k.endswith("lantern"):
            w = d = .55
            h = .74
            light = 1.2
        elif k.endswith("_stairs"):
            block(x,y,z,1,.5,1,k,light)
            face = spec.split("facing=")[1].split()[0]
            dx,dz = DIR[face]
            block(x+max(0,dx)*.5,y+.5,z+max(0,dz)*.5,1-abs(dx)*.5,.5,1-abs(dz)*.5,k,light)
            continue
        elif k == "iron_trapdoor":
            dx,dz = DIR[spec.split("facing=")[1]]
            block(x+.82*max(0,-dx), y, z+.82*max(0,-dz),
                  1-.82*abs(dx), 1, 1-.82*abs(dz), k)
            continue
        elif k.endswith("_door"):
            block(x,y,z+.81,1,1,.19,k,light)
            block(x,y+.11,z+1,1,.09,.02,"dark_oak_log")
            if "lower" in spec:
                block(x+(.77 if "left" in spec else .1),y+.75,z+1,.14,.14,.05,"brass_block")
            continue
        elif k.endswith("_fence"):
            w = d = .28
            for face,(dx,dz) in DIR.items():
                if face+"=true" in spec:
                    for offset in (.35,.75):
                        block(x+.41+min(0,dx)*.41,y+offset,z+.41+min(0,dz)*.41,
                              .18+abs(dx)*.41,.16,.18+abs(dz)*.41,k)
        elif k.endswith("_fence_gate"):
            d = .2
            h = .82
        elif k.endswith("_candle") or k == "potted_red_mushroom":
            w = h = d = .42
        if y == 1 and b.get(x,2,z) not in FREE:
            light *= .84
        raised = "hanging=true" in spec or "type=top" in spec or k == "icing_drip"
        block(x+(1-w)/2,y+(1-h if raised else 0),z+(1-d)/2,w,h,d,k,light)
        if k in (LIGHTS, BOUGHS, "holly_bush"):
            for t in (.22,.51,.8):
                for i,j in ((t,1),(1,t)):
                    px,py = proj(x+i,y+.55+.16*math.cos(7*t),z+j)
                    radius = scale*.066
                    color = "#fee579" if k == LIGHTS else "#ff3955" if k == "holly_bush" else "#ffad52"
                    draw.ellipse((px-radius,py-radius,px+radius,py+radius), color)
        elif k == "campfire":
            block(x+.18,y+.5,z+.18,.64,.55,.64,"lantern",1.22)
        elif k in ("candlelit_glass", "glass_pane"):
            for dx,dz in ((1,0),(0,1)):
                block(x+dx,y+.45,z+dz,1-.98*dx,.08,1-.98*dz,b.log)
                block(x+dx+.46*dz,y,z+dz+.46*dx,.08,1,.08,b.log)
        elif k.endswith("_gift_block") or k == "candy_cane_block":
            block(x+.4,y,z,.2,1.01,1,"white_wool")
            block(x,y,z+.4,1,1.01,.2,"white_wool")
    return pic


def render(pieces, previews):
    sheet = Image.new("RGB", (1536, 1940), INK)
    pen = ImageDraw.Draw(sheet)
    pen.text((42,28), "THE FROSTBOUND JOURNEY    /    STRUCTURE KIT", AMBER, font(17))
    pen.text((40,55), "Festive Alpine Village", IVORY, font(40))
    pen.text((1496,78), "12 TEMPLATES    /    SOUTH-EAST", "#9bcee4", font(19), anchor="rm")
    for i,b in enumerate(pieces):
        art = isometric(b)
        card = Image.new("RGB", (1500,1330), INK)
        card.paste(art,(0,130))
        draw = ImageDraw.Draw(card)
        draw.text((52,29), "THE FROSTBOUND JOURNEY    /    ALPINE VILLAGE", AMBER, font(21))
        draw.text((50,62), title(b), IVORY, font(43))
        draw.text((1448,86), dimension(b)+"    /    SOUTH-EAST", "#9bcee4", font(23), anchor="rm")
        card.save(previews / (b.name+"_isometric.png"))
        x, y = 36+492*(i%3), 130+448*(i//3)
        sheet.paste(art.resize((480,384),Image.Resampling.LANCZOS), (x,y))
        pen.text((x+8,y+399), title(b), IVORY, font(20))
        pen.text((x+472,y+401), dimension(b), AMBER, font(17), anchor="ra")
    sheet.save(previews / "contact_sheet.png")


def main():
    pieces = [home(name) for name in (SMALL_A, SMALL_B, MEDIUM_A, MEDIUM_B, CHALET)]
    pieces.extend((merchant(), workshop(), stable()))
    pieces.extend(lamp("lamppost_"+suffix) for suffix in "abc")
    pieces.append(well())
    require([b.name for b in pieces] == list(KIT), "incomplete kit")
    builds, errors = [], []
    for b in pieces:
        try:
            builds.append((b, *b.encode()))
        except ValueError as error:
            errors.append(str(error))
    if errors:
        raise ValueError("\n".join(errors))
    OUT.mkdir(parents=True, exist_ok=True)
    previews = HERE / "previews"
    previews.mkdir(exist_ok=True)
    render(pieces, previews)
    for b, row, data in builds:
        (OUT / (b.name+".nbt")).write_bytes(data)
        print(b.name, row["size"], len(b.markers), "markers,", len(data),
              "bytes - PASS registry, size, markers, supports, routes, NBT")
    (HERE / "manifest.json").write_text(json.dumps([r for b,r,data in builds], indent=2)+"\n",
                                        encoding="utf-8", newline="\n")


if __name__ == "__main__":
    try:
        main()
    except Exception as error:
        print("FAIL", error)
        raise
