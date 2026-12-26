"""Build the two level village centres. Run with Python 3.13 -I and Pillow.

All coordinates are local XYZ, +Z south. Foundation 0, walking blocks 1, feet 2.
DATA positions are replaced/cleared by village placement, never by this writer.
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
OUT = HERE.parents[2] / "src/main/resources/data/frostbound/structure/holiday_fair"
REG = json.loads((HERE.parent / "block_registry_26_4_1.json").read_text())["blocks"]
DIR = dict(north=(0, -1), east=(1, 0), south=(0, 1), west=(-1, 0))
LIGHTS = "fairy_light_spruce_leaves"
BOUGHS = "ornament_spruce_leaves"
COLORS = ("red", "blue", "green", "gold")
DATA = "structure_block mode=data"
LAMP = "redstone_lamp lit=true"
FIRE = "campfire facing=south lit=true"
SNOW = "snow_block"
GOLD = "gold_block"
PLAZA = "holiday_fair_plaza"
TREE = "village_square_tree"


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


class Square:
    def __init__(self, name, n):
        self.name = name
        self.n = n
        self.cells = {}
        self.markers = []
        self.access = []
        self.box(0, 0, 0, n-1, 0, n-1, "stone_bricks")
        self.box(0, 1, 0, n-1, 1, n-1, SNOW)
        # Clear the walking volume explicitly, including the air above every machine.
        self.box(0, 2, 0, n-1, 4, n-1, "air")

    def get(self, x, y, z):
        return self.cells.get((x, y, z), "air")

    def put(self, x, y, z, s):
        state(s)
        require(self.get(x, y, z) != DATA, "covered marker", (x, y, z), s)
        self.cells[x, y, z] = s

    def box(self, x, y, z, x2, y2, z2, s):
        for i in span(x, x2):
            for j in span(y, y2):
                for k in span(z, z2):
                    self.put(i, j, k, s)

    def mark(self, x, y, z, name, facing):
        require(self.get(x, y, z) == "air" and facing in DIR, "marker", name, x, y, z)
        self.put(x, y, z, DATA)
        self.markers.append(dict(name=name, pos=[x, y, z], facing=facing))

    def hanging(self, x, y, z, kind="lantern"):
        self.put(x, y+1, z, "iron_chain axis=y")
        self.put(x, y, z, kind + " hanging=true")

    def perimeter(self):
        c = self.n // 2
        for facing, (dx, dz) in DIR.items():
            x0, z0 = c + c*dx, c + c*dz
            self.mark(x0, 2, z0, "street_exit", facing)
            for u in span(-c, c-1):
                x, z = x0 + u*dz, z0 - u*dx
                if abs(u) >= 2:
                    if abs(u) == 2:
                        for y in span(2, 6):
                            self.put(x, y, z, ("red_candy_block", "white_candy_block")[y % 2])
                        self.put(x, 7, z, "lantern")
                    elif abs(u) in (c, c-6, c-12):
                        self.box(x, 2, z, x, 4, z, "spruce_log")
                        self.put(x, 5, z, "star_lantern")
                    else:
                        axis = "east=true west=true" if dz else "north=true south=true"
                        self.put(x, 2, z, "spruce_fence " + axis)
                if abs(u) <= 2:
                    self.put(x, 6, z, "dark_oak_log axis=" + ("x" if dz else "z"))
                    if abs(u) == 1:
                        self.put(x, 7, z, LIGHTS)
            self.put(x0, 5, z0, "star_lantern hanging=true")
            self.put(x0, 7, z0, "candy_cane_block")
            self.put(x0, 8, z0, "snow layers=2")

    def check(self, size):
        expected = {PLAZA: ([41, 15, 41], dict(aurora_slot_machine=4, gallery_bell=1,
                    snowball_target=5, cocoa_cauldron=1, fair_croupier=1, street_exit=4)),
                    TREE: ([23, 32, 23], dict(community_tree_star=1, festive_snowman=4,
                    street_exit=4))}[self.name]
        require(size == expected[0] and all(min(a) == 0 for a in zip(*self.cells)), "bounds", size)
        require(Counter(m["name"] for m in self.markers) == expected[1], "marker counts")
        require({p for p, s in self.cells.items() if s == DATA} ==
                {tuple(m["pos"]) for m in self.markers}, "marker index")
        require({m["facing"] for m in self.markers if m["name"] == "street_exit"} == set(DIR),
                "missing side")
        solid = {p for p, s in self.cells.items() if s not in ("air", DATA)}
        stack = [p for p in solid if p[1] == 0]
        solid.difference_update(stack)
        while stack:
            x, y, z = stack.pop()
            for p in ((x-1,y,z), (x+1,y,z), (x,y-1,z), (x,y+1,z), (x,y,z-1), (x,y,z+1)):
                if p in solid:
                    solid.remove(p)
                    stack.append(p)
        require(not solid, "detached blocks", len(solid), sorted(solid)[:16])
        for (x, y, z), s in self.cells.items():
            above = self.get(x, y+1, z)
            if "hanging=true" in s or s.startswith("iron_chain") or s.endswith("_vine"):
                require(y >= 5 and above not in ("air", DATA), "unsupported or low", x, y, z, s)
        for m in self.markers:
            x, y, z = m["pos"]
            dx, dz = DIR[m["facing"]]
            if m["name"] == "street_exit":
                c = self.n // 2
                require((x, y, z) == (c+c*dx, 2, c+c*dz), "edge", m)
                for offset in (-1, 0, 1):
                    for depth in range(4):
                        i, k = x+dz*offset-dx*depth, z-dx*offset-dz*depth
                        require(self.get(i, 1, k) == SNOW and
                                all((i, h, k) == (x, y, z) or self.get(i, h, k) == "air"
                                    for h in (2, 3, 4)), "exit blocked", m, i, k)
                self.access.append((x, z))
            elif m["name"] in ("aurora_slot_machine", "fair_croupier", "festive_snowman"):
                require(self.cells[x, y+1, z] == "air", "headroom", m)
                if m["name"] == "aurora_slot_machine":
                    require(self.get(x+1, y+1, z).startswith("lever face=wall facing=south")
                            and self.get(x+1, y+1, z-1) == "note_block"
                            and self.get(x+1, y+2, z-1) == "air"
                            and self.get(x+2, y+1, z-1) == "redstone_lamp lit=false", "lever", m)
                    self.access.append((x+dx, z+dz))
                elif m["name"] == "fair_croupier":
                    self.access.append((x-dx, z-dz))
            elif m["name"] == "gallery_bell":
                require(self.get(x, y-1, z).startswith("bell "), "bell", m)
            elif m["name"] == "community_tree_star":
                require(self.get(x, y-3, z) == "ochre_froglight", "star", m)
            elif m["name"] == "cocoa_cauldron":
                require(self.get(x, y-1, z) == "water_cauldron level=3" and
                        self.get(x, y-2, z) == FIRE, "hearth")
            elif m["name"] == "snowball_target":
                require(all(self.get(x, h, k) == "air" for k in span(z+1, 11)
                            for h in (3, 4)), "blocked throwing lane", m)

        # Flood-fill 2x2 footprints with three blocks of headroom after DATA resolution.
        free = {(x, z) for x in range(self.n) for z in range(self.n)
                if all(self.get(x, h, z) == "air" for h in (2, 3, 4))}
        # A spawned villager can move. Its feet cell is part of the two-wide booth.
        free.update(tuple(m["pos"][::2]) for m in self.markers
                    if m["name"] in ("street_exit", "fair_croupier"))
        def footprint(x, z):
            return {(x, z), (x+1, z), (x, z+1), (x+1, z+1)}
        valid = {(x, z) for x, z in free if footprint(x, z) <= free}
        queue = [(self.n//2, 0)]
        reached = set()
        while queue:
            x, z = queue.pop()
            if (x, z) in valid:
                valid.remove((x, z))
                reached.update(footprint(x, z))
                queue.extend((x+i, z+k) for i, k in DIR.values())
        require(set(self.access) <= reached, "unreachable", set(self.access)-reached)

    def encode(self):
        size = [max(axis)+1 for axis in zip(*self.cells)]
        self.check(size)
        specs = sorted(set(self.cells.values()))
        indices = {s: i for i, s in enumerate(specs)}
        meta = {tuple(m["pos"]): m["name"] for m in self.markers}
        blocks = []
        for p in sorted(self.cells, key=lambda p: (p[1], p[0], p[2])):
            block = dict(pos=list(p), state=indices[self.cells[p]])
            if p in meta:
                block["nbt"] = dict(id="minecraft:structure_block", mode="DATA", metadata=meta[p])
            blocks.append(block)
        root = dict(DataVersion=5141, size=size, palette=list(map(state, specs)),
                    blocks=blocks, entities=[])
        data = gzip.compress(b"\x0a\x00\x00" + tag(root)[1], mtime=0)
        require(decode(data) == root, "NBT round trip")
        row = dict(id="frostbound:holiday_fair/" + self.name, size=size, surface_y=1,
                   feet_y=2, markers=self.markers)
        if self.name == PLAZA:
            row["cocoa_cauldron_offset_from_marker"] = [0, -1, 0]
            row["gallery_bell_offset_from_marker"] = [0, -1, 0]
        else:
            row["star_center_offset_from_marker"] = [0, -3, 0]
        return row, data


def pavilion(b):
    # A gabled arcade with a projecting marquee and a glazed jackpot vault.
    b.box(3, 1, 2, 17, 1, 10, "spruce_planks")
    b.box(3, 2, 2, 17, 8, 2, "blue_toy_planks")
    for x in (3, 17):
        b.box(x, 2, 2, x, 5, 6, "dark_oak_planks")
        for z in (2, 6, 9):
            b.box(x, 2, z, x, 7, z, "spruce_log")
            b.put(x, 5, z, "brass_block")
        b.box(x, 6, 2, x, 6, 9, "dark_oak_log axis=z")
        b.hanging(x, 5, 10, "star_lantern")
    for x in span(2, 18):
        for z in span(1, 10):
            h = 7 + min(3, z-1, 10-z)
            edge = x in (2, 18) or z in (1, 10)
            if h > 7:
                b.put(x, h-1, z, "dark_oak_planks")
            b.put(x, h, z, "dark_oak_planks" if edge else
                  ("cyan_concrete" if x % 4 else "waxed_cut_copper"))
            if z in (4, 7) or (x+z) % 5 == 0:
                b.put(x, h+1, z, "snow layers=2")
        b.put(x, 6, 9, "dark_oak_log axis=x")
        if x % 2 == 0:
            b.put(x, 7, 9, "redstone_block")
            b.put(x, 7, 10, LAMP)
        else:
            b.put(x, 7, 10, "brass_block")
    # A row of four. The unpowered lamp beside each note is switched
    # via the note block. The independently powered marquee stays lit on updates.
    b.box(4, 2, 5, 16, 5, 5, "dark_oak_planks")
    for i, x in enumerate((5, 8, 11, 14)):
        b.box(x-1, 2, 6, x-1, 4, 6, "brass_block")
        b.put(x-1, 3, 6, "redstone_lamp lit=false")
        b.put(x, 2, 6, COLORS[i] + "_toy_planks" if i < 2 else "peppermint_planks")
        b.put(x, 3, 6, COLORS[i] + "_ornament_glass")
        b.put(x, 4, 5, "redstone_block")
        b.put(x, 4, 6, LAMP)
        b.put(x+1, 2, 6, GOLD)
        b.put(x+1, 3, 6, "note_block")
        b.mark(x, 2, 7, "aurora_slot_machine", "south")
        b.put(x+1, 3, 7, "lever face=wall facing=south powered=false")
        b.put(x, 1, 8, "red_wool")
        b.put(x, 1, 9, "red_wool")
    b.put(16, 2, 6, "brass_block")
    b.put(16, 3, 6, "redstone_lamp lit=false")
    b.put(16, 4, 6, "brass_block")
    b.put(4, 3, 5, "redstone_block")
    b.put(4, 3, 6, LAMP)
    b.box(9, 5, 6, 11, 5, 6, "brass_block")
    b.put(10, 5, 6, GOLD)
    b.put(10, 6, 6, "aurora_star_block")
    b.put(10, 6, 5, "sea_lantern")
    b.put(10, 6, 7, "glass")
    b.put(10, 7, 6, "glass")
    for x in (9, 11):
        b.put(x, 6, 6, "glass")
    for x in (4, 16):
        b.put(x, 5, 6, "gold_gift_block")
        b.put(x, 6, 6, "star_lantern")
    # The beam above the aisle steps up over the sightline to the prize.
    b.box(8, 6, 9, 12, 6, 9, "air")
    for i, row in enumerate(("....*....", "...+*+...", "..+***+..", "+*******+",
                             ".++***++.", "++++*++++", "+++++++++")):
        for j, symbol in enumerate(row):
            if symbol != ".":
                x, y = 6+j, 14-i
                b.put(x, y, 9, "blue_toy_planks")
                b.put(x, y, 10, ("ochre_froglight" if (x+y) % 2 else GOLD)
                      if symbol == "*" else ("brass_block" if i == 6 else "cyan_concrete"))


def gallery(b):
    b.box(23, 1, 2, 37, 1, 9, "blue_toy_planks")
    b.box(23, 2, 2, 37, 6, 2, "spruce_planks")
    b.box(24, 2, 3, 36, 5, 3, "light_blue_concrete")
    for x in (23, 37):
        for z in (2, 9):
            b.box(x, 2, z, x, 6, z, "spruce_log")
        b.box(x, 2, 3, x, 3, 8, "spruce_planks")
        b.box(x, 6, 2, x, 6, 9, "dark_oak_log axis=z")
        b.hanging(x, 5, 10, "ice_lantern")
    for x in span(22, 38):
        for z in span(1, 10):
            h = 7 + min(2, z-1, 10-z)
            if h > 7:
                b.put(x, h-1, z, "spruce_planks")
            b.put(x, h, z, "green_wool" if x % 2 == 0 else "white_wool")
        b.put(x, 6, 9, "dark_oak_log axis=x")
        if x % 2 == 0:
            b.put(x, 6, 10, "green_wool")
    for i, x in enumerate(range(24, 37, 3)):
        y = 3 + i % 2
        b.put(x, y, 3, "air")
        b.mark(x, y, 3, "snowball_target", "south")
        b.put(x, 5, 3, "sea_lantern")
        b.put(x, 1, 9, "white_candy_block")
        b.access.append((x, 10))
    for x in (25, 28, 32, 35):
        b.put(x, 4, 3, "target")
    b.box(24, 2, 9, 36, 2, 9, "spruce_planks")
    for x in (24, 27, 30, 33, 36):
        b.put(x, 2, 9, "cream_toy_planks")
    b.put(23, 2, 10, "barrel facing=up")
    b.put(23, 3, 10, "bell attachment=floor facing=south")
    b.mark(23, 4, 10, "gallery_bell", "south")
    for x in span(-2, 2):
        for y in span(-2, 2):
            r = max(abs(x), abs(y))
            if abs(x)+abs(y) < 4:
                b.put(30+x, 10+y, 10, "red_candy_block" if r != 1 else "white_candy_block")
    for x in (26, 34):
        b.put(x, 8, 10, "green_banner")


def stall(b, x, z, facing, color, stock):
    # Local u runs along the counter, v extends away from the customer.
    dx, dz = DIR[facing]
    def put(u, y, v, spec):
        b.put(x+dz*u-dx*v, y, z-dx*u-dz*v, spec)
    b.access.append((x+dx, z+dz))
    for u in span(-3, 3):
        for v in span(-1, 4):
            h = 6 + min(v+1, 4-v)
            if h > 6:
                put(u, h-1, v, "spruce_planks")
            put(u, h, v, color + "_wool" if u % 2 else "white_wool")
        if u % 2:
            put(u, 5, -1, color + "_wool")
        put(u, 5, 0, "dark_oak_log axis=" + ("x" if dz else "z"))
        if abs(u) == 3:
            for y in span(2, 6):
                for v in (0, 3):
                    put(u, y, v, "spruce_log")
            put(u, 7, -1, color + "_banner")
            continue
        for v in span(0, 3):
            put(u, 1, v, "spruce_planks")
        put(u, 2, 0, ("yellow" if color == "green" else color) + "_toy_planks" if u % 2 else "cream_toy_planks")
        put(u, 2, 3, "peppermint_planks")
        put(u, 5, 3, "spruce_planks")
        if u % 2 == 0:
            put(u, 3, 3, stock[u//2+1])
    put(-2, 3, 0, "lantern")
    put(2, 3, 0, stock[1])
    put(0, 6, -1, "candy_cane_block")
    if stock[1] == "brass_block":
        b.mark(x-dx, 2, z-dz, "fair_croupier", facing)
        put(0, 3, 0, "polished_blackstone_slab")


def bench(b, x, z, facing):
    dx, dz = DIR[facing]
    back = next(k for k, v in DIR.items() if v == (-dx, -dz))
    for i in span(-2, 2):
        b.put(x+dz*i, 2, z-dx*i, "dark_oak_slab" if abs(i) == 2 else
              "spruce_stairs facing=" + back)
    b.access.append((x+dx, z+dz))


def hearth(b):
    for x in span(16, 24):
        for z in span(24, 30):
            r = math.hypot(x-20, z-27)
            if r <= 3.5:
                b.put(x, 1, z, "gingerbread_bricks" if r < 2.5 else "waxed_cut_copper")
            if 0 < r < 1.5:
                b.put(x, 2, z, "waxed_cut_copper_slab" if x == 20 or z == 27
                      else "waxed_cut_copper")
    b.put(20, 2, 27, FIRE)
    b.put(20, 3, 27, "water_cauldron level=3")
    b.mark(20, 4, 27, "cocoa_cauldron", "south")
    for dx, dz in DIR.values():
        b.access.append((20+dx*2, 27+dz*2))
    for x in (16, 24):
        b.box(x, 2, 27, x, 5, 27, "spruce_log")
        b.put(x, 6, 27, "waxed_cut_copper")
        b.put(x, 7, 27, "lantern")
        b.put(x, 2, 26, "barrel facing=up")
        b.put(x, 2, 28, "chocolate_bricks")
        b.put(x, 3, 28, "white_icing_block")
    # Leave the chimney open between the two arms.
    for x in (17, 18, 22, 23):
        b.put(x, 6, 27, "dark_oak_log axis=x")
        if x in (18, 22):
            b.put(x, 5, 27, "star_lantern hanging=true")


def fair():
    b = Square(PLAZA, 41)
    b.perimeter()
    for x in span(1, 39):
        for z in span(1, 39):
            u, v = sorted((abs(x-20), abs(z-20)))
            if u == 2 and v >= 7:
                b.put(x, 1, z, "spruce_planks" if v % 4 else "ochre_froglight")
            if 6 <= math.hypot(u, v) < 7:
                b.put(x, 1, z, "blue_toy_planks" if u else GOLD)
            if (u == 0 and v <= 5) or (u == v and v <= 3) or (u, v) in ((1, 3), (1, 4)):
                b.put(x, 1, z, "sea_lantern" if v in (0, 5) else "packed_ice")
    pavilion(b)
    gallery(b)
    stall(b, 6, 15, "east", "red", ("gold_gift_block", "brass_block", GOLD))
    stall(b, 34, 15, "west", "red", ("red_gift_block", "blue_gift_block", "green_gift_block"))
    stall(b, 6, 25, "east", "yellow", ("toy_block_a", "toy_block_b", "toy_block_c"))
    stall(b, 34, 25, "west", "green", ("gold_ornament_glass", "ice_lantern", "red_ornament_glass"))
    stall(b, 10, 34, "north", "red", ("candy_cane_block", "red_gumdrop_block", "icing_snow"))
    stall(b, 30, 34, "north", "red", ("holly_bush", "green_gift_block", "star_lantern"))
    hearth(b)
    for x, facing in ((11, "east"), (29, "west")):
        for z in (16, 24):
            bench(b, x, z, facing)
        for z in (13, 27):
            b.box(x, 2, z, x, 5, z, "dark_oak_log")
            b.put(x, 6, z, LIGHTS)
            b.put(x, 7, z, "lantern")
            b.put(x, 2, z+(-1 if z == 13 else 1), "holly_bush")
    for x in (4, 36):
        for z in (32, 36):
            b.box(x, 2, z, x, 5, z, "spruce_log")
            b.put(x, 6, z, "star_lantern")
            for dx, dz in DIR.values():
                b.put(x+dx, 2, z+dz, "holly_bush" if dx else BOUGHS)
    # Festoon crossing the southern approach between two candy standards.
    for x in span(14, 26):
        h = 7 + abs(x-20)//3
        b.put(x, h, 33, LIGHTS if x % 2 else BOUGHS)
        if abs(x-20) in (3, 6):
            b.put(x, h-1, 33, LIGHTS)
        if x in (14, 26):
            for y in span(2, h):
                b.put(x, y, 33, "candy_cane_block" if y % 2 else "peppermint_planks")
            b.put(x, h+1, 33, "lantern")
        elif x % 4 == 0:
            b.hanging(x, h-2, 33, "star_lantern")
    return b


def fir(b):
    rng = random.Random(5141)
    b.box(10, 2, 10, 12, 13, 12, "spruce_log")
    b.box(11, 14, 11, 11, 25, 11, "spruce_log")
    # Each skirt has its own branch tips. Vary the phase to stagger the tiers.
    radii = (7.7, 7.0, 6.0, 4.3, 6.6, 5.8, 4.8, 3.4, 5.4, 4.6, 3.4,
             4.3, 3.5, 2.6, 3.2, 2.6, 1.6, 1.2, 0.5)
    for y, radius in enumerate(radii, 7):
        for u in span(-8, 8):
            for v in span(-8, 8):
                a = math.atan2(v, u)
                reach = radius + 0.48*math.cos(8*a + y//4) + rng.uniform(-0.32, 0.32)
                if math.hypot(u, v) <= reach and b.get(11+u, y, 11+v) == "air":
                    # Broad alternating spirals of warm and coloured lights.
                    band = math.sin(2*a + y*1.5)
                    b.put(11+u, y, 11+v, LIGHTS if band > 0.12 else BOUGHS)
    # Trace the exposed lower lip of each skirt. Hang baubles and tinsel from
    # real foliage. A minimum gap keeps the coloured ornaments legible.
    for y, count in ((7, 12), (11, 10), (15, 8), (18, 7), (21, 5)):
        rim = [(x, z) for (x, h, z), s in b.cells.items() if h == y
               and s in (LIGHTS, BOUGHS) and b.get(x, h-1, z) == "air"
               and b.get(x, h-2, z) == "air"]
        for i in range(2*count):
            a = i*math.pi/count + y*0.29
            if not rim:
                break
            x, z = min(rim, key=lambda p: math.hypot(p[0]-11-9*math.cos(a),
                                                      p[1]-11-9*math.sin(a)))
            rim.remove((x, z))
            if i % 2:
                kind = ("silver", "gold")[i//2 % 2] + "_tinsel_vine"
                b.put(x, y-1, z, kind)
                if i % 4 == 1:
                    b.put(x, y-2, z, kind)
            else:
                b.put(x, y-1, z, "ornament_cap")
                b.put(x, y-2, z, COLORS[(i//2+y) % 4] + "_ornament_glass")
    # A four-sided golden star, with a marker above the visible finial.
    for d in span(-2, 2):
        for h in span(-2, 2):
            if abs(d)+abs(h) <= 2:
                s = GOLD if abs(d)+abs(h) == 1 else "ochre_froglight"
                b.put(11+d, 28+h, 11, s)
                b.put(11, 28+h, 11+d, s)
    b.mark(11, 31, 11, "community_tree_star", "south")


def tree_square():
    b = Square(TREE, 23)
    b.perimeter()
    # The village bell hangs in the south gateway: villagers meet here, and the fireworks go up round it.
    b.put(11, 5, 22, "bell attachment=ceiling facing=north")
    for u in span(-10, 10):
        for v in span(-10, 10):
            r = math.hypot(u, v)
            if r <= 4.2:
                b.put(11+u, 1, 11+v, "peppermint_planks" if r < 3.5 else "red_candy_block")
            elif 5.9 <= r <= 6.7 and min(abs(u), abs(v)) > 1:
                b.put(11+u, 1, 11+v, "spruce_planks")
            elif min(abs(u), abs(v)) == 2 and r >= 7:
                b.put(11+u, 1, 11+v, "ochre_froglight" if r < 9 else "spruce_planks")
    for i, (face, (dx, dz)) in enumerate(DIR.items()):
        for j, (u, v) in enumerate(((-2, 2), (-1, 2), (0, 2), (1, 2), (-1, 3), (0, 3))):
            x, z = 11+v*dx+u*dz, 11+v*dz-u*dx
            # The processor list festive_village_tree makes a present of this, or leaves an angel there.
            b.put(x, 2, z, "porcelain_angel rotation=0" if j == 4 and i % 2 == 0 else COLORS[(j+i) % 4] + "_gift_block")
            if j in (i % 3, 3):
                b.put(x, 3, z, COLORS[(j+i+2) % 4] + "_gift_block")
        b.access.append((11+4*dx, 11+4*dz))
        # Clockwise around the edge, clear of through traffic.
        x, z = 11-8*dx+3*dz, 11-8*dz-3*dx
        b.mark(x, 2, z, "festive_snowman", face)
        b.put(x+dz, 2, z-dx, "holly_bush")
        x, z = 11+6*dx+7*dz, 11+6*dz-7*dx
        for u in span(-1, 1):
            for v in span(-1, 1):
                b.put(x+u, 1, z+v, "stone_bricks")
                b.put(x+u, 2, z+v, "stone_brick_slab" if u or v else FIRE)
        b.access.append((x-2*dx, z-2*dz))
        bench(b, x+4*dx, z+4*dz, list(DIR)[(i+2) % 4])
    fir(b)
    return b


# Schematic colours and simplified geometry. Both views use the same voxel map
# as the NBT. DATA is visible only in the plan, so it never obscures a prop.
PAINT = {
    SNOW:"e4f2ff", "snow":"ffffff", "stone_bricks":"70859b", "stone_brick_slab":"9db0bd",
    "packed_ice":"80c9f6", "spruce_planks":"aa7249", "spruce_log":"744129",
    "spruce_fence":"935633", "spruce_stairs":"ae7046", "dark_oak_log":"4e3040",
    "dark_oak_planks":"633e37", "dark_oak_slab":"6e4531", "green_wool":"2f7a3c", "yellow_wool":"f2c23a",
    "white_wool":"fff5de", "red_wool":"cc203d", "blue_toy_planks":"265599",
    "cream_toy_planks":"ffe1a6", "red_toy_planks":"b32338", "yellow_toy_planks":"e0ae3c", "peppermint_planks":"ffada8",
    "red_candy_block":"ed3242", "white_candy_block":"fff6ee", "candy_cane_block":"ef425b",
    "brass_block":"d99536", GOLD:"ffcd36", "iron_chain":"495b78", "lantern":"ffb541",
    "star_lantern":"ffe266", "ice_lantern":"7cefff", "sea_lantern":"c2ffff",
    "ochre_froglight":"fff0a0", "redstone_block":"9c2439", "redstone_lamp":"ffad35",
    "note_block":"7c342b", "cyan_concrete":"077d85", "light_blue_concrete":"6cafdf",
    "waxed_cut_copper":"ca6e45", "waxed_cut_copper_slab":"ec9556", "gingerbread_bricks":"96513d",
    "chocolate_bricks":"5f3122", "barrel":"a1653b", "campfire":"ff691e",
    "polished_blackstone_slab":"333744", "holly_bush":"228160", "water_cauldron":"5f3831",
    LIGHTS:"197552", BOUGHS:"0b5646", "silver_tinsel_vine":"e4f6ff", "gold_tinsel_vine":"ffcb42",
    "red_banner":"e43142", "green_banner":"2f7a3c", "yellow_banner":"f2c23a", "ornament_cap":"c69851", "glass":"b2edef",
    "bell":"ffb031", "lever":"76869c", "target":"ff8762", "aurora_star_block":"63fff5",
    "red_gumdrop_block":"e23655", "white_icing_block":"fff6f0", "icing_snow":"fff4da",
    "porcelain_angel":"ecebe7", "toy_block_a":"eb9857", "toy_block_b":"55c5b9", "toy_block_c":"ef6557",
}
for dye, value in zip(COLORS, ("ff2e4e", "329dff", "4ad886", "ffce37")):
    for suffix in ("_gift_block", "_ornament_glass"):
        PAINT[dye + suffix] = value
TITLES = {PLAZA: "Holiday Fair Plaza", TREE: "Village Square Tree"}
INK = "#102337"
IVORY = "#edf7ff"
AMBER = "#ffcb6c"


@cache
def shade(spec, factor=1):
    key = spec.split()[0]
    color = "6a4140" if "lit=false" in spec else PAINT[key]
    return tuple(min(255, round(c*factor)) for c in bytes.fromhex(color))


@cache
def font(size):
    return ImageFont.load_default(size=size)


def header(draw, b, mode, width):
    draw.text((48, 32), "THE FROSTBOUND JOURNEY    /    VILLAGE CENTRES", AMBER, font(19))
    draw.text((46, 61), TITLES[b.name], IVORY, font(45))
    draw.text((width-48, 83), mode, "#9bcee4", font(20), anchor="rm")


def isometric(b, path):
    # Oblique azimuth keeps the pavilion facade readable. Each visible voxel
    # has three shaded faces, with narrower sections for posts and ornaments.
    W = 1600
    high = max(y for x, y, z in b.cells)
    scale = min(1470/(1.366*b.n), 1340/(0.866*high+0.683*b.n))
    H = round(200 + scale*(0.866*high+0.683*b.n))
    image = Image.new("RGB", (W, H), INK)
    draw = ImageDraw.Draw(image)
    for j in range(H):
        t = math.sin(math.pi*j/H)
        draw.line((0,j,W,j), (16+int(10*t),35+int(23*t),55+int(26*t)))
    rng = random.Random(411)
    for _ in range(250):
        x, y = rng.randrange(W), rng.randrange(130, H)
        r = rng.choice((1, 1, 2))
        draw.ellipse((x-r, y-r, x+r, y+r), fill="#60859c")
    header(draw, b, "BLOCK STUDY     /     SOUTH-EAST", W)

    def project(x, y, z):
        return (W/2 + scale*(0.866*x-0.5*z-0.183*b.n),
                H-55 + scale*(0.25*x+0.433*z-0.683*b.n-0.866*y))

    def cuboid(x, y, z, w, h, d, s, light):
        top = [project(x+i*w, y+h, z+k*d) for i, k in ((0,0),(1,0),(1,1),(0,1))]
        low = [project(x+i*w, y, z+k*d) for i, k in ((0,0),(1,0),(1,1),(0,1))]
        for i, f in ((1, 0.61), (2, 0.81)):
            draw.polygon((top[i], top[i+1], low[i+1], low[i]), shade(s, light*f))
        draw.polygon(top, shade(s, light*1.05))

    cells = [(p, s) for p, s in b.cells.items() if s not in ("air", DATA)]
    for (x, y, z), s in sorted(cells, key=lambda item: sum(item[0])):
        k = s.split()[0]
        w = h = d = 1
        if k.endswith("_slab") or k == "campfire":
            h = 0.5
        elif k == "snow":
            h = 0.23
        elif k.endswith("_vine") or k == "iron_chain":
            w = d = 0.18
        elif k == "ornament_cap":
            w = d = 0.35
        elif k.endswith("_fence"):
            w = d = 0.32
            if "east" in s:
                w = 1
            else:
                d = 1
            h = 0.76
        elif k.endswith("lantern") and k != "sea_lantern" or k in ("bell", "lever"):
            w = d = 0.52
            h = 0.76
        elif k.endswith("_banner"):
            d = 0.15
            h = 1.55
        elif k.endswith("_stairs"):
            h = 0.68
        light = 0.96 + rng.random()*0.08
        if y == 1 and any(b.get(x-i, 2, z-j) not in ("air", DATA)
                          for i, j in ((0, 0), (0, 1), (1, 0), (1, 1))):
            light = 0.79
        if y == 1 and b.name == TREE and math.hypot(x-11, z-11) < 7:
            light *= 0.88
        cuboid(x+(1-w)/2, y+(1-h if "hanging=true" in s else 0), z+(1-d)/2,
               w, h, d, s, light)
        if k.endswith("_gift_block") or k == "candy_cane_block":
            cuboid(x+0.39, y, z, 0.22, 1.01, 1, "white_wool", 1)
            cuboid(x, y, z+0.39, 1, 1.01, 0.22, GOLD, 1)
        elif k == "campfire":
            cuboid(x+0.18, y+0.5, z+0.18, 0.64, 0.56, 0.64, "lantern", 1.2)
        elif k in (LIGHTS, BOUGHS):
            for i, j in ((0.5, 1), (1, 0.5)):
                px, py = project(x+i, y+0.48, z+j)
                r = scale*0.075
                hue = "#fff5a2" if k == LIGHTS else rng.choice(("#fc4566", "#5adbee", "#ffbc42"))
                draw.ellipse((px-r, py-r, px+r, py+r), hue)
    image.save(path)


def plan(b, path):
    W, H = 1510, 1150
    image = Image.new("RGB", (W, H), INK)
    draw = ImageDraw.Draw(image)
    header(draw, b, "WALKING PLAN     /     NORTH UP", W)
    unit = 943 // b.n
    left, top = 52, 157
    for x in range(b.n):
        for z in range(b.n):
            s = next(b.get(x, y, z) for y in (3, 2, 1) if b.get(x, y, z) not in ("air", DATA))
            i, j = left+x*unit, top+z*unit
            draw.rectangle((i,j,i+unit-1,j+unit-1), shade(s), outline=shade(s, 0.91))
        if x % 5 == 0 or x == b.n-1 and x % 5 > 1:
            draw.text((left+(x+0.5)*unit, top-16), str(x), IVORY, font(15), anchor="mm")
            draw.text((left-22, top+(x+0.5)*unit), str(x), IVORY, font(15), anchor="mm")
    labels = dict(aurora_slot_machine="Aurora Slots", snowball_target="Snowball target",
                  gallery_bell="Gallery bell", fair_croupier="Token booth", cocoa_cauldron="Cocoa pot",
                  community_tree_star="Tree star", festive_snowman="Festive snowman",
                  street_exit="Street exit")
    counts = Counter(m["name"] for m in b.markers)
    keys = [name for name in labels if counts[name]]
    def pin(name, x, y, radius):
        idx = keys.index(name)
        color = ("#ac2146", "#185aaf", "#724aa0", "#923814", "#17684b", "#253954")[idx]
        draw.ellipse((x-radius,y-radius,x+radius,y+radius), color, IVORY, 2)
        draw.text((x,y-1), str(idx+1), IVORY, font(round(radius*1.25)), anchor="mm")
    for m in b.markers:
        x, _, z = m["pos"]
        pin(m["name"], left+(x+0.5)*unit, top+(z+0.5)*unit, min(16, unit//2))
    x0 = 1050
    draw.text((x0, 165), "DATA MARKERS", AMBER, font(21))
    for i, name in enumerate(keys):
        y = 232+60*i
        pin(name, x0+16, y, 17)
        draw.text((x0+53,y), labels[name], IVORY, font(24), anchor="lm")
        draw.text((1440,y), str(counts[name]), AMBER, font(24), anchor="rm")
    draw.line((x0,605,1440,605), "#385972", 2)
    draw.text((x0, 648), "LOCAL COORDINATES", AMBER, font(21))
    lines = [f"{b.n} x {b.n} blocks", "East +X     South +Z", "Surface Y 1     Feet Y 2",
             "Cut above Y 3", "Markers projected from all heights"]
    for i, line in enumerate(lines):
        draw.text((x0, 710+45*i), line, IVORY, font(22))
    image.save(path)


def main():
    builds = [(b, *b.encode()) for b in (fair(), tree_square())]
    OUT.mkdir(parents=True, exist_ok=True)
    previews = HERE / "previews"
    previews.mkdir(exist_ok=True)
    manifest = []
    for b, row, data in builds:
        manifest.append(row)
        (OUT / (b.name+".nbt")).write_bytes(data)
        isometric(b, previews / (b.name+"_isometric.png"))
        plan(b, previews / (b.name+"_plan.png"))
        print(b.name, row["size"], len(b.cells), "cells,", len(b.markers), "markers,",
              len(data), "bytes - PASS registry, dimensions, markers, supports, gates, routes, NBT")
    (HERE / "manifest.json").write_text(json.dumps(manifest, indent=2)+"\n", encoding="utf-8",
                                        newline="\n")


if __name__ == "__main__":
    try:
        main()
    except Exception as error:
        print("FAIL", error)
        raise
