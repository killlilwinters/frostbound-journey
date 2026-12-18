"""Regenerate the Toybox Valley and Candy Cane Canyon surface templates with Python 3.13.

Coordinates here are relative to the first air block. North (-Z) is the front.
Unspecified cells preserve the world. Only passages and open cargo spaces carve air.
"""
import gzip
import json
import math
import random
import struct
from pathlib import Path

HERE = Path(__file__).resolve().parent
OUT = HERE.parents[2] / "src/main/resources/data/frostbound/structure/toybox_candy"
REG = json.loads((HERE.parent / "block_registry_26_4_1.json").read_text())["blocks"]
# The blockstate dump cannot see the entity-rendered chest's facing property.
REG["minecraft:chest"].setdefault("facing", ["north", "south", "east", "west"])
DEPTH = 4
CARDINAL = ((1, 0), (-1, 0), (0, 1), (0, -1))
HANG = {"icicle", "iron_chain", "icing_drip", "lantern", "star_lantern", "ice_lantern"}
SURFACE = {"snow", "moss_carpet", "rail", "chest", "candy_cane_sprout",
           "peppermint_toadstool", "frosted_fern"}
ROCK = ("stone", "stone", "andesite", "tuff", "stone", "andesite")
GOLD = "gold_block"
BLACK = "polished_blackstone_bricks"
ICE = "packed_ice"
SNOW = "snow_block"
LEAF = "peppermint_leaves"
ICING = "white_icing_block"


def state(spec):
    name, *props = spec.split()
    block = "minecraft:" + name if "minecraft:" + name in REG else "frostbound:" + name
    assert block in REG, block
    entry = {"Name": block}
    if props:
        entry["Properties"] = dict(p.split("=") for p in props)
        for k, v in entry["Properties"].items():
            assert v in REG[block].get(k, []), (spec, REG[block])
    return entry


# This subset of Java NBT needs only ASCII strings, ints, lists and compounds.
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
        assert all(i == kind for i, _ in items)
        return 9, struct.pack(">Bi", kind, len(items)) + b"".join(b for _, b in items)
    data = bytearray()
    for k, v in value.items():
        kind, payload = tag(v)
        data.extend(bytes([kind]) + string(k) + payload)
    return 10, bytes(data) + b"\x00"


def span(a, b):
    return range(a, b + 1)


def full(s):
    name = s.split()[0]
    return (name != "air" and name not in HANG | SURFACE
            and not name.endswith(("_wall", "_slab", "_stairs", "_fence")))


class Build:
    def __init__(self, name, seed, rarity, note, candy=False):
        self.name = name
        self.r = random.Random(seed)
        self.cells = {}
        self.loot = {}
        self.rarity = rarity
        self.note = note
        self.biome = "candy_cane_canyon" if candy else "frozen_toybox_valley"

    def put(self, x, y, z, s):
        self.cells[x, y, z] = s

    def get(self, x, y, z):
        return self.cells.get((x, y, z), "air")

    def box(self, x1, y1, z1, x2, y2, z2, s):
        for x in span(x1, x2):
            for y in span(y1, y2):
                for z in span(z1, z2):
                    self.put(x, y, z, s)

    def chest(self, x, y, z, facing, table="toybox"):
        self.put(x, y, z, "chest facing=" + facing)
        self.put(x, y+1, z, "air")
        self.loot[x, y, z] = {"id": "minecraft:chest", "LootTable": "frostbound:chests/" + table}

    def lamp(self, x, y, z, length, lamp="lantern"):
        for i in range(1, length+1):
            self.put(x, y-i, z, "iron_chain axis=y")
        self.put(x, y-length-1, z, lamp + " hanging=true")

    def icicles(self, x, y, z, length):
        if not full(self.get(x, y, z)):
            return
        n = 0
        while n < length and y-n > 1 and self.get(x, y-n-1, z) == "air":
            n += 1
        for i in range(n):
            shape = ("tip" if i == n-1 else "frustum" if i == n-2 else
                     "base" if i == 0 else "middle")
            self.put(x, y-i-1, z, "icicle vertical_direction=down thickness=" + shape
                     + " attached=" + ("true" if i == 0 else "false"))

    def tops(self):
        tops = {}
        for (x, y, z), s in self.cells.items():
            if s != "air":
                tops[x, z] = max(y, tops.get((x, z), -DEPTH))
        return sorted((x, y, z) for (x, z), y in tops.items())

    def frost(self, chance=0.8, moss=0):
        for x, y, z in self.tops():
            s = self.get(x, y, z)
            if y < -1 or not full(s) or (x, y+1, z) in self.cells:
                continue
            roll = self.r.random()
            if roll < moss and s != SNOW:
                self.put(x, y+1, z, "moss_carpet")
            elif roll < chance:
                self.put(x, y+1, z, "snow layers=" + str(self.r.choice((1, 1, 2, 3))))

    def ground(self):
        for (x, y, z), s in list(self.cells.items()):
            if -DEPTH < y <= 0 and s != "air":
                for h in range(-DEPTH, y):
                    self.cells.setdefault((x, h, z), SNOW if h >= -2 else "stone")

    def validate(self):
        solid = set()
        chests = set()
        for (x, y, z), spec in self.cells.items():
            block = spec.split()[0]
            if block == "air":
                continue
            if block in HANG:
                above = self.get(x, y+1, z)
                assert (full(above) or (block == "icicle" and above.startswith("icicle"))
                        or (block not in ("icicle", "icing_drip") and above.startswith("iron_chain"))), (
                    self.name, x, y, z, spec, above)
            elif block in SURFACE:
                assert full(self.get(x, y-1, z)), (self.name, x, y, z, spec)
                if block == "chest":
                    chests.add((x, y, z))
                    assert self.loot[x, y, z]["LootTable"] and self.get(x, y+1, z) == "air"
                    dx, dz = dict(north=(0,-1), west=(-1,0))[spec.split("=")[1]]
                    assert all(self.get(x+dx, h, z+dz) == "air" for h in (y, y+1))
            else:
                solid.add((x, y, z))
        assert chests == self.loot.keys()
        stack = [p for p in solid if p[1] == -DEPTH]
        solid.difference_update(stack)
        while stack:
            x, y, z = stack.pop()
            for p in ((x-1,y,z), (x+1,y,z), (x,y-1,z), (x,y+1,z), (x,y,z-1), (x,y,z+1)):
                if p in solid:
                    stack.append(p)
                    solid.remove(p)
        assert not solid, (self.name, "detached", len(solid), sorted(solid)[:10])

    def encode(self):
        self.ground()
        self.validate()
        axes = list(zip(*self.cells))
        origin = list(map(min, axes))
        size = [max(a)-b+1 for a, b in zip(axes, origin)]
        assert origin[1] == -DEPTH and all(n <= m for n, m in zip(size, (31,48,31))), (self.name, size)
        palette = sorted(set(self.cells.values()))
        indices = {s: i for i, s in enumerate(palette)}
        blocks = []
        for p in sorted(self.cells, key=lambda p: (p[1], p[0], p[2])):
            block = {"pos": [a-b for a, b in zip(p, origin)], "state": indices[self.cells[p]]}
            if p in self.loot:
                block["nbt"] = self.loot[p]
            blocks.append(block)
        root = dict(DataVersion=5141, size=size, palette=list(map(state, palette)),
                    blocks=blocks, entities=[])
        raw = b"\x0a\x00\x00" + tag(root)[1]
        row = dict(id="frostbound:toybox_candy/" + self.name, size=size, ground_offset=DEPTH,
                   placement="surface", biome="frostbound:" + self.biome,
                   suggested_rarity_chunks=self.rarity, notes=self.note)
        print(f"{self.name:25} {'x'.join(map(str,size)):>10} {len(blocks):6} {len(palette):6}"
              f" {len(self.loot):6} {self.rarity:6}   PASS")
        return row, gzip.compress(raw, mtime=0)



def crag(b):
    # A tilted cliff face follows the shako and back, with a secondary broken pinnacle.
    for x in span(-10, 10):
        for z in span(-1, 20):
            edge = abs(x + 1.5*math.sin(z/3))
            summit = max(24-1.3*abs(x+3), 17-1.9*abs(x-5))
            top = math.floor(min(summit, (z-1.9)*1.9, (20.6-z)*4.8,
                                 (10.6-edge)*3.6) + b.r.uniform(-1.2, 1.2))
            if top < -1:
                continue
            for y in span(-DEPTH, top):
                vein = 1.6*math.sin(y/4) + x
                s = b.r.choice(ROCK)
                if y == top:
                    s = SNOW
                elif (abs(vein+5) < 1.35 or abs(vein-5) < 0.9) and y > 3 and z < 0.54*y+5:
                    s = ICE
                elif (y + x//3) % 7 == 2:
                    s = "tuff"
                b.put(x, y, z, s)


def drift(b, cx, cz, rx, rz, high):
    for x in span(cx-rx, cx+rx):
        for z in span(cz-rz, cz+rz):
            d = ((x-cx)/rx)**2 + ((z-cz)/rz)**2
            if d < 1:
                top = math.floor(high*(1-d) + b.r.uniform(-0.6, 0.45))
                b.box(x, -1, z, x, top, z, SNOW)


def soldier(pose):
    lean, down, sunk = (pose == p for p in ("leaning", "toppled", "sunken"))
    b = Build("nutcracker_" + pose, 811+len(pose), 95 if lean else 84, {
        "leaning": "Seated against a freestanding cliff with a 28-degree lean. Cache in the split left hip.",
        "toppled": "Face up in a drift with the shako rolled to one side. Cache inside the torn belt.",
        "sunken": "Waist-deep with a snapped sabre raised. Cache behind the cracked left flank."
    }[pose])
    if lean:
        crag(b)
        drift(b, -5, 4, 5, 5, 3)
        drift(b, 4, -5, 4, 5, 1.6)
    elif down:
        drift(b, -2, 17, 7, 6, 2.4)
        drift(b, 4, 5, 5, 5, 1.8)
        drift(b, 10, 17, 6, 6, 2.2)
    else:
        drift(b, 2, 1, 7, 6, 2.2)
        drift(b, -5, 3, 4, 4, 2.5)

    def world(x, h, z):
        if lean:
            return x, h-6, z + round(0.53*(h-7))
        if down:
            return x, -z, h
        return x, h-9, z

    def carve(x, h, z, s):
        p = world(x, h, z)
        if p[1] >= -DEPTH:
            b.put(*p, s)

    def round_row(h, rx, rz, material, cut=1, cx=0):
        for x in span(-rx, rx):
            for z in span(-rz, rz):
                if abs(x)+abs(z) <= rx+rz-cut:
                    carve(cx+x, h, z, material)

    # Split boots, lap and knee bands. Rotate the seated legs out towards the viewer.
    for side in (-1, 1):
        for h in range(8):
            s = (BLACK if h < 3 else GOLD if h == 3 else
                 "stripped_spruce_log axis=z" if lean and h in (4, 5) else "blue_concrete")
            for dx in span(-1, 1):
                for z in span(-3 if h < 2 else -1, 1):
                    if abs(dx) == 1 and z == -3:
                        continue
                    x = side*2 + dx
                    if lean:
                        b.put(x, 1-z, h-8, s)
                    else:
                        carve(x, h, z, s)
        if lean:
            b.box(side*2-1, 0, -9, side*2+1, 2, -9, "polished_blackstone")
            b.put(side*2, 3, -9, "polished_blackstone_brick_stairs facing=south half=bottom")
            b.put(side*2, 4, -8, "blackstone_slab type=bottom")
            b.box(side*2-1, 1, -2, side*2+1, 2, 0, "blue_terracotta")

    for h in span(7, 16):
        round_row(h, 3, 2, BLACK if h == 9 else "red_concrete")
        for side in (-1, 1):
            if h != 9:
                carve(side*3, h, -1, "red_terracotta")
            if h >= 10:
                x = abs(h-13)
                carve(side*x, h, -2 if x < 3 else -1, "quartz_bricks")
                if h in (11, 13, 15):
                    carve(side*(1 if h != 13 else 2), h, -2, GOLD)
        if h == 9:
            for x in (-1, 0, 1):
                carve(x, h, -3, GOLD if x else "brass_block")
    # Turned wooden sleeves, verdigris cuffs and gilt epaulettes.
    for side in (-1, 1):
        for h in span(7, 16):
            if sunk and side == 1 and h < 14:
                continue
            s = ("stripped_birch_log axis=y" if h < 9 else "prismarine_bricks" if h < 11
                 else GOLD if h in (11, 16) else "red_wool" if h >= 14
                 else "stripped_dark_oak_log axis=" + ("z" if down else "y"))
            round_row(h, 1, 1, s, 0 if h in (10, 15, 16) else 1, 5*side)
            if h in (10, 16):
                carve(5*side, h, -2, GOLD)
        if not down:
            carve(5*side, 17, 0, "cut_sandstone_slab type=bottom")
            carve(6*side, 16, -2, "brass_block")
            carve(6*side, 16, -3, GOLD)
    if sunk:
        # Bent elbow, mitten, basket hilt and a jagged blade with a dull spine.
        b.box(6, 5, -1, 8, 6, 1, "red_terracotta")
        b.box(7, 6, -1, 8, 9, 1, "red_concrete")
        b.box(7, 9, -1, 8, 9, 1, "prismarine_bricks")
        b.box(7, 10, -1, 8, 10, 1, GOLD)
        b.box(7, 11, -1, 8, 12, 0, "smooth_sandstone")
        b.put(7, 11, -2, "sandstone_stairs facing=south")
        b.box(8, 10, -2, 8, 12, -2, "dark_oak_fence")
        b.put(8, 9, -2, GOLD)
        b.box(6, 13, -2, 10, 13, -2, GOLD)
        b.put(10, 12, -2, "brass_block")
        b.put(6, 14, -2, "brass_block")
        for h in range(14, 20):
            x = 8 + (h >= 17)
            b.put(x, h, -2, "iron_block")
            if h != 19:
                b.put(x+1, h, -2, "polished_andesite")
        b.put(9, 20, -2, "andesite_stairs facing=west")

    # Carved face and side curls. The protruding jaw has its own pivots, teeth and beard.
    for h in span(17, 22):
        round_row(h, 3, 3, "smooth_sandstone", 1)
        for side in (-1, 1):
            for z in span(-1, 2):
                carve(3*side, h, z, "calcite" if h % 2 else "diorite")
            if h in (18, 20, 21):
                carve(4*side, h, 0, "polished_diorite")
            carve(3*side, h, -2, "stripped_oak_log axis=y")
            if h in (19, 20):
                carve(side*2, h, -3, "pink_terracotta" if h == 19 else "white_concrete")
                carve(side*3, h, -2, "pink_terracotta")
            if h in (20, 21):
                carve(side, h, -3, "blue_terracotta" if h == 21 else "black_concrete")
            if h == 22:
                for dx in (1, 2):
                    carve(side*dx, h, -3, "dark_oak_planks")
        if h in (19, 20, 21):
            carve(0, h, -4, "stripped_birch_log axis=y")
    for x in span(-2, 2):
        carve(x, 17, -3, "red_terracotta")
        carve(x, 18, -4, "polished_blackstone" if abs(x) < 2 else BLACK)
        if abs(x) <= 1:
            carve(x, 17, -4, "quartz_pillar axis=y")
            carve(x, 16, -4, "red_wool")
            for h in span(13 + abs(x), 15):
                carve(x, h, -4, "calcite" if x == 0 else "diorite")
                carve(x, h, -3, "polished_diorite")
            carve(x, 16, -3, "dark_oak_planks")
        else:
            carve(x, 17, -4, "dark_oak_planks")
            carve(x, 16, -3, "brass_block")
    for side in (-1, 1):
        carve(3*side, 18, -3, "blackstone")
        carve(3*side, 19, -3, "polished_blackstone_brick_stairs facing=" + ("east" if side > 0 else "west"))
        carve(2*side, 18, -3, "blackstone")
        carve(2*side, 19, -4, "blackstone_slab type=bottom")
        carve(2*side, 16, -2, "prismarine_bricks")

    def hat(x, h, z, s):
        if down:
            b.put(8+h-23, 1-z, 16+x, s)
        else:
            carve(x, h, z, s)

    for h in span(23, 28):
        radius = 4 if h in (23, 28) else 3
        for x in span(-radius, radius):
            for z in span(-radius, radius):
                if abs(x)+abs(z) <= radius*2 - (2 if radius == 4 else 1):
                    s = GOLD if h == 25 and (z > -3 or abs(x) >= 2) else BLACK
                    if down and h == 23 and x < -1 and z > -2:
                        continue
                    hat(x, h, z, s)
        if h == 23:
            for x in span(-3, 3):
                hat(x, h, -4, "polished_blackstone")
                if abs(x) < 3:
                    hat(x, h, -5, BLACK)
        if h in (24, 25):
            for x in span(-2, 2):
                if (abs(x) < 2) == (h == 24):
                    hat(x, h, -3, GOLD)
    for h in span(25, 28):
        hat(0, h, -4, GOLD if h != 27 else "brass_block")
    for x, h in [(0,29), (1,29), (1,30), (2,30), (2,29)]:
        hat(x, h, -3, "red_wool")
    hat(0, 29, -4, GOLD)
    if lean:
        hat(2, 30, -2, "red_wool")
    hat(2, 31, -3, "white_wool")

    # Scars in the painted surfaces, leaving facial features and insignia legible.
    for (x, y, z), s in list(b.cells.items()):
        if s in ("red_concrete", "red_wool", "blue_concrete", BLACK):
            worn = b.r.random()
            if worn < 0.026:
                b.put(x, y, z, b.r.choice(("cracked_stone_bricks", "mossy_stone_bricks", "moss_block")))
            elif worn < 0.125:
                b.put(x, y, z, "cracked_polished_blackstone_bricks" if s == BLACK else
                      "blue_terracotta" if s == "blue_concrete" else "red_terracotta")
    if down:
        # Riven neck and a loose shoulder pin beside the fallen crown.
        for x in (-2, 0, 1):
            b.put(x, 0, 23, "stripped_oak_log axis=z")
        b.put(6, 0, 18, "brass_block")
        for z in (12, 13, 14):
            b.icicles(8, 3, z, 1 + z%2)
        for side in (-1, 1):
            b.put(side, 4, 13, "polished_diorite")
            b.icicles(side, 4, 13, 2)
            b.put(6*side, 2, 16, "brass_block")
            b.put(6*side, 2, 15, GOLD)
            b.icicles(6*side, 2, 15, 1)
    else:
        for x, h, z, n in [(-2,23,-5,3), (2,23,-5,2), (3,23,-4,1),
                            (0,13,-4,3), (-1,14,-4,2), (5,10,-2,3), (-5,10,-2,2),
                            (-6,16,-3,3), (6,16,-3,2)]:
            b.icicles(*world(x,h,z), n)
    if lean:
        for x, z, s in [(-6,-6,"toy_block_a"),(-5,-6,"toy_block_b"),(6,-3,"toy_block_c"),
                        (6,-4,"toy_block_d"),(5,-4,"red_gift_block")]:
            b.put(x, 0, z, s)
        b.put(-6, 1, -6, "toy_block_c")
    # Offset crack through the damaged flank. Carve from the outside to the lid.
    z = 9 if down else 0 if lean else 1
    b.box(-9, 0, z, -2, 1, z, "air")
    b.box(-6, 2, z, -4, 2, z, "air")
    b.box(-8, 0, z-1, -6, 1, z-1, "air")
    b.box(-9, -1, z, -2, -1, z, "cracked_stone_bricks")
    b.put(-3, 0, z+1, "mossy_stone_bricks")
    b.put(-4, 0, z-1, "moss_block")
    if lean:
        b.put(-5, 0, -1, "mossy_stone_bricks")
    b.chest(-2, 0, z, "west")
    b.frost(0.32 if down else 0.78, 0.075)
    return b



def arch(index):
    span_x, radius, tube, rise, pitch, rarity = [
        (14, 5, 2.06, 4, 6.8, 15), (22, 8.65, 2.46, 5, 8.5, 23), (30, 12, 3.05, 6, 10, 38)
    ][index]
    b = Build(f"candy_cane_arch_{span_x}", 246+index, rarity,
              f"Striped {span_x}-block arch between buried gingerbread footings. Chain lamp at the crown.", True)
    # Sweep a circular section along two straight stems and a half circle.
    # Arc length and polar angle in the moving normal plane give a continuous helix.
    for x in span(-span_x//2, span_x//2):
        for y in span(-DEPTH, math.ceil(rise+radius+tube)):
            if y < rise:
                radial = abs(x)-radius
                distance = y if x < 0 else 2*rise+math.pi*radius-y
            else:
                radial = math.hypot(x, y-rise)-radius
                distance = rise+radius*math.atan2(y-rise, -x)
            for z in span(-3, 3):
                if radial**2+z*z > tube*tube:
                    continue
                phase = (distance/pitch + math.atan2(z, radial)/math.tau) % 1
                s = ("candy_cane_block" if min(abs(phase-0.5), phase, 1-phase) < 0.08
                     else "red_candy_block" if phase < 0.5 else "white_candy_block")
                b.put(x, y, z, s)
    for side in (-1, 1):
        cx = side*round(radius)
        for x in span(cx-3, cx+3):
            for z in span(-3, 3):
                if abs(x) > span_x//2 or math.hypot(cx-x,z) > tube+0.93:
                    continue
                if b.get(x, 0, z) == "air":
                    b.box(x, -DEPTH, z, x, -2, z, "gingerbread_stone")
                    b.put(x, -1, z, "icing_snow")
                    if (x, z) == (cx, 3*side):
                        b.put(x, 0, z, "candy_cane_sprout")
                    elif b.r.random() < 0.24:
                        b.put(x, 0, z, "peppermint_toadstool")
    for x, y, z in b.tops():
        if y >= rise+radius*0.55 and abs(z) < tube and b.r.random() < 0.84:
            b.put(x, y+1, z, ICING)
    apex = min(y for x,y,z in b.cells if x == z == 0)
    b.lamp(0, apex, 0, 1+index)
    for (x,y,z), s in list(b.cells.items()):
        if y < rise or not full(s) or abs(x) >= radius or (x == z == 0):
            continue
        if b.get(x,y-1,z) == "air" and b.r.random() < 0.29:
            b.put(x,y-1,z,"icing_drip")
    b.frost(0.92)
    return b


def pine(index):
    height, width, tiers, rarity = [
        (16, 1, [(6,4), (9,3), (12,2), (14,1)], 6),
        (22, 2, [(7,5), (10,4), (13,4), (16,3), (19,2)], 10),
        (28, 2, [(8,6), (12,5), (15,5), (18,4), (21,3), (24,2), (26,1)], 16)
    ][index]
    b = Build(f"peppermint_pine_{height}", 540+index, rarity,
              f"{height}-block pine with a {width}x{width} trunk, draped boughs and suspended lanterns.", True)
    c = (width-1)/2
    trunk = "peppermint_log axis=y"
    b.box(0, -DEPTH, 0, width-1, height-3, width-1, trunk)
    lamps = []
    for i, (dx,dz) in enumerate(CARDINAL):
        x0, z0 = (width-1 if dx > 0 else 0), (width-1 if dz > 0 else 0)
        axis = "x" if dx else "z"
        for k in range(1, 3+(i+index)%2):
            x, z = x0+dx*k, z0+dz*k
            b.box(x, -DEPTH, z, x, 2-k, z, trunk)
            b.put(x, 2-k, z, "stripped_peppermint_log axis=" + axis)
            if k == 2:
                b.put(x+dz, -1, z+dx, "icing_snow")
                b.put(x+dz, 0, z+dx, ("frosted_fern", "peppermint_toadstool")[i%2])
        for j, (h, r) in enumerate(tiers):
            for k in range(1, max(2, r)):
                x, z = x0+dx*k, z0+dz*k
                b.put(x, h, z, "peppermint_log axis=" + axis)
            if j == 0 and i in (0, 3, 1) and (i != 1 or index > 0):
                lamps.append((x, z, 1+(i+index)%2))
    for j, (h, r) in enumerate(tiers):
        angle = b.r.uniform(0, math.tau)
        for x in span(-r-1, r+width):
            for z in span(-r-1, r+width):
                d = math.hypot(x-c, z-c)
                a = math.atan2(z-c, x-c)
                edge = r+c+0.32 + 0.55*math.cos(6*a+angle) + 0.26*math.sin(3*a-angle)
                if d > edge:
                    continue
                fringe = d > r+c-1.1
                bottom = h - int(fringe) - int(fringe and r > 2 and math.cos(6*a+angle) > 0.45)
                top = h + (1 if d < edge*0.73 else 0) + (1 if r >= 3 and d < edge*0.41 else 0)
                for y in span(bottom, top):
                    b.cells.setdefault((x,y,z), LEAF)
                if b.r.random() < 0.44 and b.get(x,top+1,z) == "air":
                    b.put(x, top+1, z, ICING)
    b.box(0, height-3, 0, 0, height-2, 0, LEAF)
    b.put(0, height-1, 0, ICING)
    for i, (x,z,length) in enumerate(lamps):
        y = min(y for u,y,v in b.cells if (x,z) == (u,v) and y >= 3)
        b.put(x, y, z, "peppermint_log axis=" + ("x" if x else "z"))
        b.lamp(x, y, z, min(length,y-2), ("lantern","star_lantern","ice_lantern")[i])
    # Finish the stepped shelves, including ledges under the next tier.
    for (x,y,z), s in list(b.cells.items()):
        if s in (ICING,LEAF) and b.get(x,y+1,z) == "air" and b.r.random() < 0.76:
            b.put(x, y+1, z, "snow layers=" + str(b.r.randint(1,3)))
        if s == LEAF and y >= 4 and b.get(x,y-1,z) == "air" and b.r.random() < 0.055:
            b.put(x, y-1, z, "icing_drip")
    return b



def track(b, start, end):
    for z in span(start, end):
        for x in span(-1, 1):
            b.box(x, -DEPTH, z, x, -2, z, b.r.choice(ROCK))
            s = "stripped_spruce_log axis=x" if z%2 == 0 else "cobblestone"
            b.put(x, -1, z, s)
            b.box(x, 0, z, x, 2, z, "air")
        b.put(0, 0, z, "rail shape=north_south")


def portal():
    b = Build("toybox_tunnel", 431, 46,
              "Snow-covered outcrop enclosing a boarded railway cutting. Delivery chest under the east beam.")
    for x in span(-11,11):
        for z in span(-5,14):
            d = ((x-1.3*math.sin(z/2))/11)**2 + ((z-5)/9.5)**2
            top = math.floor(11.6*(1-d) + 0.9*math.sin(x*1.6+z/2) + b.r.uniform(-0.7,0.7))
            if top < -1:
                continue
            for y in span(-DEPTH,top):
                s = b.r.choice(ROCK)
                if y == top:
                    s = SNOW
                elif y > 0 and y > top-3 and abs(x+math.sin(z)) > 5 and z < 4:
                    s = ICE
                elif y > 0 and (x+2*z+y//3)%9 == 2:
                    s = "tuff"
                b.put(x,y,z,s)
    # Recess the blocked passage. Keep the approach clear on rising ground.
    b.box(-3,0,-9,3,5,4,"air")
    b.box(-4,0,-6,4,7,-1,"air")
    b.box(-3,0,5,3,6,6,"stone")
    track(b,-13,3)
    for side in (-1, 1):
        x = 4*side
        b.box(x,-DEPTH,-1,x,0,1,"stone_bricks")
        b.box(x,1,0,x,6,1,"spruce_log axis=y")
        b.box(x,6,-1,x,6,2,"oak_log axis=z")
        b.put(x, 1,-1,"mossy_stone_brick_wall up=true")
        b.put(x, 5,-1,"spruce_stairs facing=south half=top")
        b.box(3*side, 0, 3, 3*side, 5, 3, "stripped_oak_log axis=y")
        b.box(3*side, 5, 0, 3*side, 5, 2, "spruce_log axis=z")
        b.put(3*side,4,0,"dark_oak_stairs half=top facing=" + ("east" if side == 1 else "west"))
        b.box(5*side,-1,-2,5*side,1,0,ICE)
        b.put(5*side,2,-1,"packed_ice_brick_slab type=bottom")
        b.put(3*side,0,0,ICE)
        b.put(3*side,1,0,"packed_ice_brick_stairs facing=south")
        b.box(2*side,-1,-4,2*side,-1,3,"andesite")
    b.box(-3,6,0,3,6,1,"spruce_log axis=x")
    b.box(-4,7,0,4,7,1,SNOW)
    b.box(-1,6,-1,1,6,-1,ICE)
    b.put(0,7,-1,SNOW)
    b.box(-3,5,-1,-2,5,-1,"spruce_log axis=x")
    b.lamp(-3,5,-1,1)
    for x, z, n in [(-2,0,2),(-1,-1,3),(0,-1,1),(1,-1,2),(2,0,3),(3,1,2),(-1,2,2)]:
        b.icicles(x, 6 if b.get(x,5,z) == "air" else 5, z, n)
    # The planks are nailed to two uprights in front of a dark rock recess.
    b.box(-2,0,4,2,5,4,"deepslate")
    for x in (-2,2):
        b.box(x,0,3,x,5,3,"dark_oak_log axis=y")
    for h in (0,1,3,4,5):
        b.box(-2,h,3,2,h,3,"spruce_planks" if h%2 else "oak_planks")
    for x in span(-2,2):
        b.put(x,2+x,2,"stripped_oak_log axis=x")
        b.put(x,2-x,2,"stripped_oak_log axis=x")
    b.put(0,2,2,"brass_block")
    b.put(0,2,3,"dark_oak_log axis=z")
    b.box(2,0,-2,3,2,-1,"air")
    b.put(3,-1,-1,"spruce_planks")
    b.chest(3,0,-1,"north","toy_delivery")
    b.put(2,0,0,"toy_block_d")
    b.frost()
    return b


def wreck():
    b = Build("toybox_derailment", 991, 53,
              "A listing locomotive, overturned alphabet wagon and split gift carriage across a snowbound track.")
    drift(b, 5, 8, 6, 8, 1.8)
    drift(b,-4,16, 6, 7, 1.8)
    drift(b, 2,25, 6, 5, 1.5)
    track(b,0,30)
    # Locomotive leans to starboard. Successive tiers shift, exposing the running board.
    # Coordinates are relative to the boiler at the level of the driving axles.
    def engine(x,y,z,s):
        b.put(2+x+(y+1)//3, y, z, s)

    def axle(cx,z):
        b.box(cx-2,0,z,cx+2,0,z,"black_concrete")
        for side in (-1,1):
            x = cx+2*side
            for dy,dz in [(0,-1),(1,0),(0,1)]:
                b.put(x,dy,z+dz,"polished_blackstone")
            b.put(x,0,z,"chiseled_polished_blackstone")
            b.put(x+side,0,z,"brass_block")
            b.put(x,1,z-1,"blackstone_stairs facing=south")
            b.put(x,1,z+1,"blackstone_stairs facing=north")
    for z in (4,8):
        axle(2,z)
    for x in span(-2,2):
        for z in span(2,11):
            engine(x,1,z,"red_toy_planks" if abs(x) < 2 else "yellow_toy_planks")
        # Projecting stair-stepped V plough and brass buffers.
        engine(x,0,abs(x),"red_nether_brick_stairs facing=south")
        engine(x,0,abs(x)+1,"red_toy_planks")
        engine(x,1,1+abs(x)//2,"brass_block" if abs(x) == 2 else "red_toy_planks")
    for z in span(2,7):
        for y in span(2,4):
            width = 2 if y == 3 else 1
            for x in span(-width,width):
                s = "brass_block" if z in (3,7) else "red_toy_planks"
                engine(x,y,z,BLACK if z == 2 else s)
    engine(0,3,1,"shroomlight")
    engine(0,4,1,"polished_blackstone_slab type=bottom")
    engine(0,4,6,GOLD)
    engine(0,5,6,"brass_block")
    engine(0,5,3,"polished_blackstone")
    engine(0,6,3,"polished_blackstone")
    for x in span(-1,1):
        engine(x,7,3,"blackstone")
        engine(x,7,4,"blackstone")
    engine(0,7,3,"coal_block")
    # Open-sided cab with broken roof corner and painted number panels.
    for z in span(8,11):
        for x in span(-2,2):
            engine(x,2,z,"blue_toy_planks")
            for y in (3,4,5):
                post = abs(x)==2 and z in (8,11)
                engine(x,y,z,"cream_toy_planks" if post else "air")
            if (x,z) != (2,11):
                engine(x,6,z,"red_toy_planks")
        for side in (-1,1):
            engine(3*side,6,z,"dark_oak_slab type=bottom")
    for side in (-1,1):
        engine(2*side,2,9,"toy_block_a")
        for z in (8,11):
            engine(2*side+1,4,z,"cream_toy_planks")
        engine(2*side,5,9,"yellow_toy_planks")
        engine(2*side,5,10,"yellow_toy_planks")
    engine(0,3,10,"spruce_stairs facing=north")
    b.box(1,1,12,2,1,12,"blackstone")
    # First car rolled through 90 degrees. Its axles point up, roof points west.
    for z in span(13,20):
        b.box(-3,-1,z,-3,2,z,"blue_toy_planks")
        b.box(-6,-1,z,-4,-1,z,"yellow_toy_planks")
        b.box(-6,2,z,-4,2,z,"cream_toy_planks")
        if z in (13,20):
            b.box(-6,0,z,-4,1,z,"blue_toy_planks")
        else:
            b.box(-6,0,z,-4,1,z,"air")
            b.put(-5,2,z,"toy_block_" + "abcd"[(z-14)%4])
    for z in (14,19):
        b.box(-2,-1,z,-2,3,z,"stripped_dark_oak_log axis=y")
        for dx,dz in CARDINAL:
            b.put(-2+dx,3,z+dz,"polished_blackstone")
        b.put(-2,3,z,"brass_block")
        b.put(-4,0,z,"toy_block_c")
    # Second car still straddles the track. One side has burst and presents spill out.
    for z in (23,28):
        axle(0,z)
    b.box(-2,1,22,2,1,29,"red_toy_planks")
    for z in span(22,29):
        for side in (-1,1):
            if side == 1 and 24 <= z <= 26:
                continue
            b.put(2*side,2,z,"yellow_toy_planks")
            b.put(2*side,3,z,"red_toy_planks")
            if z in (22,29):
                b.box(-2,2,z,2,3,z,"red_toy_planks")
                b.put(2*side,3,z,"toy_block_b")
    for i,(x,z) in enumerate([(-1,23),(0,23),(0,24),(1,24),(-1,26),(1,27),(0,28)]):
        b.put(x,2,z,("blue_gift_block","red_gift_block","green_gift_block","gold_gift_block")[i%4])
    b.put(0,3,23,"gold_gift_block")
    for x,z,s in [(-7,15,"toy_block_a"),(-8,17,"toy_block_b"),(-7,18,"toy_block_d"),
                  (4,24,"blue_gift_block"),(5,26,"red_gift_block"),(3,25,"gold_gift_block"),
                  (6,13,"toy_block_c"),(-3,7,"toy_block_d")]:
        b.put(x,0,z,s)
    b.frost(0.59)
    return b


def main():
    print("template                        size blocks states chests rarity   validation")
    builds = [soldier(p) for p in ("leaning","toppled","sunken")]
    builds.extend(arch(i) for i in range(3))
    builds.extend(pine(i) for i in range(3))
    builds.extend([portal(), wreck()])
    encoded = [b.encode() for b in builds]
    OUT.mkdir(parents=True, exist_ok=True)
    for b, (_, data) in zip(builds, encoded):
        (OUT / (b.name + ".nbt")).write_bytes(data)
    (HERE / "manifest.json").write_text(json.dumps([m for m,_ in encoded], indent=2) + "\n",
                                        encoding="utf-8", newline="\n")


if __name__ == "__main__":
    main()
