"""Build the Frostbound citadel with Python 3.13 -I. North is the approach.
All design coordinates are in the assembled template, indexed from zero.
The pavement at y=8 replaces the cloud island's top block (world y=90).
"""
import gzip
import json
import math
import random
import struct
from functools import cache
from itertools import product
from pathlib import Path

HERE = Path(__file__).resolve().parent
OUT = HERE.parents[2] / "src/main/resources/data/frostbound/structure/citadel"
PREVIEWS = HERE / "previews"
REG = json.loads((HERE.parent / "block_registry_26_4_1.json").read_text())["blocks"]
PIECES = {
    "citadel_causeway_gate": ((0, 0, 0), (96, 64, 29)),
    "citadel_west_factory": ((0, 0, 29), (21, 64, 83)),
    "citadel_east_factory": ((75, 0, 29), (21, 64, 83)),
    "citadel_great_hall_core": ((21, 0, 29), (54, 64, 83)),
}
ARENA = ((31, 10, 53), (63, 29, 97))
SUPPLIES = "frostbound:chests/citadel_supplies"
C = 47
SIDES = (-1, 1)
BRASS, GOLD, PATINA = "brass_block", "gold_block", "waxed_oxidized_copper"
STONE, DARK, SLATE = "stone_bricks", "deepslate_bricks", "deepslate_tiles"
RUNE, LAMP, STAR = "runic_deepslate", "cryo_glowstone", "aurora_star_block"
LEAVES, CHAIN = "fairy_light_spruce_leaves", "iron_chain axis=y"
GLASS, SNOW = "light_blue_stained_glass", "snow_block"
COPPER = "waxed_cut_copper"
LOG = "spruce_log axis=y"
GIFTS = [s + "_gift_block" for s in ("red", "green", "blue", "gold")]
JEWELS = [s + "_ornament_glass" for s in ("red", "green", "blue", "gold")]
rng = random.Random(11552512)
cells, entities, anchors = {}, {}, {}


def check(ok, message):
    if not ok:
        raise ValueError(message)


@cache
def state(spec):
    name, *props = spec.split()
    block = "minecraft:" + name if "minecraft:" + name in REG else "frostbound:" + name
    check(block in REG, "unknown block " + spec)
    entry = {"Name": block}
    if props:
        values = dict(p.split("=") for p in props)
        check(len(values) == len(props), "duplicate property " + spec)
        for key, value in values.items():
            check(value in REG[block].get(key, ()), f"bad state {spec}, allowed {REG[block]}")
        entry["Properties"] = values
    return entry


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
        check(all(i == kind for i, _ in items), "mixed NBT list")
        return 9, struct.pack(">Bi", kind, len(items)) + b"".join(b for _, b in items)
    data = bytearray()
    for k, v in value.items():
        kind, payload = tag(v)
        data.extend(bytes([kind]) + string(k) + payload)
    return 10, bytes(data) + b"\x00"


def span(a, b):
    return range(min(a, b), max(a, b) + 1)


def volume(a, b):
    return product(*(span(i, j) for i, j in zip(a, b)))


def put(x, y, z, s):
    state(s)
    check(0 <= x < 96 and 0 <= y < 64 and 0 <= z < 112, (x, y, z, s))
    cells[x, y, z] = s


def box(x, y, z, u, v, w, s):
    for p in volume((x, y, z), (u, v, w)):
        put(*p, s)


def post(x, y, z, top, s):
    box(x, y, z, x, top, z, s)


def mark(name, x, y, z):
    p = x, y, z
    check(p not in entities and cells.get(p, "air") == "air", (name, p, cells.get(p)))
    put(*p, "structure_block mode=data")
    entities[p] = dict(id="minecraft:structure_block", mode="DATA", metadata=name)
    if name in ("courtyard_spawn", "nutcracker_sentinel"):
        anchors.setdefault(name + "s", []).append(p)
    else:
        check(name not in anchors, name)
        anchors[name] = p


def barrel(x, z, facing):
    put(x, 9, z, "barrel facing=" + facing)
    entities[x, 9, z] = dict(id="minecraft:barrel", LootTable=SUPPLIES)


def pipe(*points, twin=None):
    """Right-angle runs with spaced collars, oxidised knuckles and optional paired lines."""
    for a, b in zip(points, points[1:]):
        axis, = [i for i in range(3) if a[i] != b[i]]
        for i, p in enumerate(volume(a, b)):
            s = PATINA if p in (a, b) else BRASS if i % 6 == 2 else "brass_pipe axis=" + "xyz"[axis]
            put(*p, s)
    if twin:
        pipe(*(tuple(i+j for i, j in zip(p, twin)) for p in points))


def swag(x1, x2, y, z, drop=2):
    for x in span(x1, x2):
        h = y - round(drop * math.sin(math.pi * (x-x1)/(x2-x1)))
        put(x, h, z, LEAVES)
        if (x-x1) % 3 == 1:
            put(x, h-1, z, JEWELS[(x+y) % 4])


def wreath(x, y, z, r):
    for a, b in product(span(-r, r), repeat=2):
        if r-1.15 <= math.hypot(a, b) <= r+.35:
            put(x+a, y+b, z, "red_candy_block" if (a-b) % 5 == 2 else LEAVES)
    for a in (-1, 1):
        put(x+a, y-r, z-1, "red_wool")
        put(x+a, y-r-1, z, "red_wool")
    put(x, y-r, z-1, GOLD)
    put(x, y, z, STAR)


def gift(x, y, z, r, color):
    body = ("red_toy_planks", "green_wool", "blue_toy_planks", "peppermint_planks")[color]
    ribbon = (GOLD, "cream_toy_planks", "white_icing_block", "red_candy_block")[color]
    for i, j, k in product(span(-r, r), span(0, 2*r), span(-r, r)):
        put(x+i, y+j, z+k, ribbon if i == 0 or k == 0 else body)
    for side in SIDES:
        put(x+side, y+2*r+1, z, ribbon)
        put(x+side, y+2*r+2, z, ribbon)
    put(x, y+2*r+1, z, GIFTS[color])


def spire(x, base, z, radius, height):
    for i in range(height):
        r = round(radius * (1-i/height)**1.45)
        for a, b in product(span(-r, r), repeat=2):
            d = max(abs(a), abs(b), math.ceil((abs(a)+abs(b))*.70))
            if d <= r:
                s = PATINA if a*b == 0 or i in (1, height-3) else SLATE
                if i == 0:
                    s = BRASS
                put(x+a, base+i, z+b, s)
    put(x, base+height, z, GOLD)
    put(x, base+height+1, z, STAR)


def foundation():
    for x, z in product(range(96), span(15, 111)):
        # Scalloped shoulders, converging towards the bridge. Hollow coves in the underside.
        edge = abs(x-C)
        front = 15 + max(0, edge-24)*.58 + 1.6*math.cos(x*.46)
        back = 112 - max(0, edge-38)*.46
        if z < front or z > back:
            continue
        lip = min(z-front, back-z, x, 95-x)
        underside = max(0, round(5.6 - lip*.84 + math.sin(x*.52) + math.cos(z*.65)
                                  + 1.1*math.sin((x+z)*.33) + rng.uniform(-.45, .45)))
        post(x, min(7, underside), z, 7, "cloud_block")
        s = rng.choice([STONE]*7 + ["andesite", "cracked_stone_bricks", "polished_andesite"])
        if lip < 1.7:
            s = SNOW
        elif edge in (6, 17, 26) or z in (29, 47):
            s = DARK if (x+z) % 6 else LAMP
        elif z < 50 and edge < 20 and abs(edge+abs(z-38)-10) <= 1:
            s = "gold_veined_ice" if (x+z) % 2 else BRASS
        put(x, 8, z, s)
    for side in SIDES:
        for z in range(29, 49):
            if 36 <= z <= 40:
                continue
            x = C+side*24
            put(x, 9, z, DARK if z % 4 else RUNE)
            if z % 4 == 0:
                put(x, 10, z, "ice_lantern hanging=false")


def soldier(x, side):
    # Elevated open cabinet, velvet lining, boots, double-breasted uniform and peaked shako.
    box(x-5, 7, 17, x+5, 10, 26, DARK)
    box(x-4, 11, 18, x+4, 11, 25, BRASS)
    box(x-5, 11, 25, x+5, 27, 26, "bricks")
    box(x-4, 12, 24, x+4, 26, 24, "red_nether_bricks")
    for d in SIDES:
        post(x+5*d, 11, 19, 26, STONE)
        post(x+5*d, 11, 20, 26, DARK)
        for y in (12, 24, 26):
            put(x+5*d, y, 19, BRASS)
        box(x+d, 12, 19, x+d, 13, 22, "black_concrete")
        post(x+d, 14, 20, 16, "blue_toy_planks")
        post(x+d, 14, 21, 16, "blue_toy_planks")
        post(x+2*d, 17, 20, 19, "red_toy_planks")
        put(x+2*d, 20, 20, GOLD)
        put(x+2*d, 16, 20, "white_wool")
    box(x-1, 16, 20, x+1, 19, 22, "red_toy_planks")
    box(x-1, 16, 19, x+1, 16, 19, "black_concrete")
    for y in (16, 17, 18, 19):
        put(x, y, 19, GOLD)
    box(x-1, 20, 20, x+1, 22, 22, "stripped_birch_wood")
    for d in SIDES:
        put(x+d, 21, 20, "black_concrete")
        put(x+d, 20, 19, "dark_oak_planks")
        post(x+2*d, 20, 21, 22, "white_wool")
    put(x, 21, 19, "red_terracotta")
    put(x, 20, 19, "quartz_pillar")
    box(x-2, 22, 19, x+2, 22, 22, "black_concrete")
    box(x-1, 23, 20, x+1, 25, 22, "black_concrete")
    box(x-1, 23, 19, x+1, 23, 19, BRASS)
    put(x, 24, 19, STAR)
    post(x+side*3, 12, 20, 21, "candy_cane_block")
    put(x+side*3, 22, 20, LAMP)
    for i in range(5):
        box(x-6+i, 27+i, 18, x+6-i, 27+i, 27, PATINA if i % 2 else SLATE)
    mark("nutcracker_sentinel", x, 12, 19)


def gate_tower(x):
    for a, b in product(span(-5, 5), repeat=2):
        r = max(abs(a), abs(b), math.ceil((abs(a)+abs(b))*5/8))
        if r > 5:
            continue
        for y in range(8, 30):
            if r <= 3 and y not in (8, 18, 28):
                continue
            s = STONE if y < 14 or abs(a)+abs(b) == 8 else "bricks"
            if y in (12, 18, 19, 27, 28):
                s = BRASS if y == 19 else DARK
            if min(abs(a), abs(b)) <= 1 and y in (15, 16, 22, 23, 24, 25):
                s = "gold_ornament_glass" if a*b else LAMP
            put(x+a, y, 22+b, s)
    spire(x, 29, 22, 6, 11)
    wreath(x, 22, 16, 3)
    for side in SIDES:
        post(x+3*side, 11, 16, 18, "candy_cane_block")
        put(x+3*side, 19, 16, "star_lantern hanging=false")


def causeway():
    for z in range(24):
        for d in span(-5, 5):
            x = C+d
            h = min(z % 10, 10-z % 10)
            post(x, min(7, 3+round(4*math.sin(h*.314))), z, 7, DARK)
            put(x, 8, z, "polished_andesite" if abs(d) == 4 else STONE)
            if abs(d) == 5:
                put(x, 9, z, DARK)
                if z % 5 == 0:
                    put(x, 9, z, RUNE)
                    post(x, 10, z, 11, "dark_oak_fence")
                    put(x, 12, z, "lantern hanging=false")
                elif z < 16:
                    put(x, 10, z, "snow layers=2")
            if abs(d) in (3, 4) and z < 16 and rng.random() < .46:
                put(x, 9, z, "snow layers=1")
    for side in SIDES:
        gate_tower(C+11*side)
        soldier(C+22*side, side)
        box(C+27*side, 8, 26, C+42*side, 15, 28, "bricks")
        for d in span(27, 42):
            x = C+side*d
            put(x, 16, 26, DARK)
            if d % 3:
                put(x, 17, 26, STONE)
            if d % 5 == 2:
                post(x, 8, 25, 16, DARK)
                put(x, 17, 25, "ice_lantern hanging=false")
        swag(C+27*side, C+42*side, 15, 24)
    for d in span(-6, 6):
        bottom = 17 - max(0, abs(d)-2) if abs(d) <= 4 else 9
        box(C+d, bottom, 18, C+d, 22, 26, "bricks")
        box(C+d, bottom, 17, C+d, bottom+1, 17, STONE)
        if abs(d) == 5:
            post(C+d, 9, 17, 17, STONE)
        put(C+d, 22, 17, DARK)
        if d % 3:
            put(C+d, 23, 17, STONE)
    pipe((36, 25, 20), (58, 25, 20), twin=(0, 1, 0))
    for x in (42, 52):
        post(x, 23, 20, 25, BRASS)
        put(x, 27, 20, "steam_vent")
    swag(41, 53, 23, 16)
    wreath(C, 20, 15, 2)
    mark("cavalry_gate_origin", C, 9, 22)
    for x, z in ((35, 33), (59, 33), (40, 41), (54, 41), (32, 44), (62, 44)):
        mark("courtyard_spawn", x, 9, z)


def smokestack(x, z, top):
    # Corbelled brick flue, helical garland and open smoke channel.
    ring = [(2, 0), (2, 1), (1, 2), (0, 2), (-1, 2), (-2, 1),
            (-2, 0), (-2, -1), (-1, -2), (0, -2), (1, -2), (2, -1)]
    for y in span(20, top):
        for a, b in ring:
            put(x+a, y, z+b, DARK if y in (top-1, top-4, 32) else "bricks")
        if y in (top, top-3, 30):
            for a, b in product(span(-3, 3), repeat=2):
                if max(abs(a), abs(b)) >= 2 and abs(a)+abs(b) <= 4:
                    put(x+a, y, z+b, BRASS if y != top else DARK)
        if 32 <= y < top-4:
            for k in range(3):
                a, b = ring[(2*y+k) % 12]
                u, v = a+int(a/2), b+int(b/2)
                put(x+u, y, z+v, LEAVES if k != 1 or y % 2 else JEWELS[(y//2) % 4])
    box(x-1, top-1, z-1, x+1, top, z+1, "air")
    box(x-1, top-2, z-1, x+1, top-2, z+1, DARK)
    put(x, top-1, z, "campfire lit=true facing=north")


def boiler(x, z, side):
    for a, b in product(span(-2, 2), repeat=2):
        if abs(a)+abs(b) > 3:
            continue
        for y in span(9, 16):
            s = BRASS if y in (10, 14, 16) else COPPER
            if y in (11, 12) and (a == 0 or b == 0):
                s = "shroomlight"
            put(x+a, y, z+b, s)
    for d in (-1, 0, 1):
        put(x-side*2, 9, z+d, "blast_furnace facing=" + ("east" if side < 0 else "west"))
    pipe((x, 17, z), (x, 19, z), (x+4*side, 19, z))
    put(x, 20, z, "steam_vent")
    put(x-side*2, 13, z, "redstone_block")


def belt(x, z1, z2, y, variant):
    for z in span(z1, z2):
        for d in (-1, 0, 1):
            put(x+d, y, z, "black_concrete" if d == 0 else BRASS if z % 4 == 0 else SLATE)
            if z % 4 == 0:
                post(x+d, 9, z, y-1, "polished_blackstone")
        if z % 3 == 1:
            put(x, y+1, z, GIFTS[(z+variant) % 4])
        elif z % 5 == 0:
            put(x, y+1, z, "toy_block_" + "abcd"[(z+variant) % 4])


def factory(side):
    mid = C+36*side

    def X(d):
        return mid+side*d

    # Parallel nave with three glazed sawtooth monitors along the ridge.
    for z in span(30, 105):
        frame = (z-30) % 8 == 0 or z == 105
        for d in span(-9, 9):
            x = X(d)
            put(x, 8, z, DARK if d in (-7, 0, 7) else "spruce_planks" if abs(d) > 1 else STONE)
            if (z-30) % 8 == 0:
                put(x, 8, z, BRASS if d % 4 == 0 else DARK)
            rise = round((9-abs(d))*.78)
            roof = 25+rise
            if z in (30, 105) or abs(d) == 9:
                for y in span(9, roof):
                    s = STONE if y < 12 else "bricks"
                    if y in (12, 19, 24):
                        s = DARK
                    a = abs(d) if z in (30, 105) else abs((z-30) % 8 - 4)
                    if a <= 2 and (13 <= y <= 17-a or 20 <= y <= 23-a):
                        s = BRASS if a == 0 else "gold_ornament_glass"
                    put(x, y, z, s)
            if frame:
                put(x, roof-1, z, "spruce_log axis=x")
                if abs(d) >= 8:
                    post(x, 9, z, 24, LOG)
                if abs(d) > 5:
                    put(x, 18+abs(d)-6, z, "spruce_log axis=x")
            s = PATINA if frame or abs(d) == 9 else SLATE
            if abs(d) < 3 and 2 <= (z-30) % 8 <= 6:
                s = GLASS
            put(x, roof, z, s)
            if d == 0:
                put(x, roof+1, z, BRASS)
        if frame:
            box(X(-8), 22, z, X(8), 22, z, "spruce_log axis=x")
            for d in (-4, 4):
                post(X(d), 19, z, 21, CHAIN)
                put(X(d), 18, z, "star_lantern hanging=true")
        for d in SIDES:
            put(X(d*10), 24, z, PATINA)
    for d in (-8, -4, 4, 8):
        post(X(d), 9, 29, 25, DARK)
        for y in (12, 19, 24):
            put(X(d), y, 29, BRASS)
    swag(mid-8, mid+8, 25, 29)
    wreath(mid, 17, 29, 3)
    for d in span(-8, 8):
        put(X(d), 26+round((9-abs(d))*.78), 30, SNOW)
    # A split trunk leaves the boiler room, drops through the cloud and returns above the eave.
    pipe((X(10), 1, 34), (X(10), 16, 34), (X(10), 16, 60),
         (X(10), 21, 60), (X(10), 21, 92), (X(10), 2, 92), twin=(side, 0, 0))
    for z in (42, 66, 83):
        y = 16 if z == 42 else 21
        pipe((X(10), y, z), (X(10), 28, z), (X(8), 28, z))
        put(X(10), 29, z, "steam_vent")
    for z, top, d in ((50, 44, 4), (74, 49, 4), (97, 45, -3)):
        smokestack(X(d), z, top+side)
    for z in (50, 74, 96):
        boiler(X(5), z, side)
    for z1, z2 in ((34, 44), (55, 68), (80, 90)):
        belt(X(4), z1, z2, 10, side)
    for z in (45, 59, 84, 98):
        for i, s in enumerate(("crafting_table", "smithing_table", "spruce_planks",
                               "cartography_table", "crafting_table")):
            put(X(-7), 9, z+i, s)
            put(X(-8), 9, z+i, "peppermint_planks")
            put(X(-8), 10, z+i, "toy_block_" + "abcd"[(z+i+side) % 4] if i < 4 else "lantern hanging=false")
        barrel(X(-7), z-1, "west" if side == 1 else "east")
    for i, z in enumerate((33, 53, 69, 93)):
        gift(X(-5), 9, z, 2, (i+side) % 4)
        gift(X(-5), 16, z, 1, (i+1+side) % 4)
        post(X(-8), 9, z, 14, GIFTS[(i+2) % 4])
    # Infeed hoists feed both long glazed conveyors.
    for z, y in ((33, 18), (44, 21)):
        post(X(-5), 13 if z == 33 else 9, z, y-1, "copper_grate")
        box(X(-9), y, z-1, X(-5), y, z+1, DARK)
        box(X(-9), y+1, z-1, X(-5), y+3, z+1, "air")
        for d in (-8, -5):
            put(X(d), y+1, z, GIFTS[(z+d) % 4])
    # Five-wide factory entrances and cross aisle to the transept.
    box(X(-11), 9, 36, X(-8), 15, 40, "air")
    box(X(-11), 9, 37, X(-8), 16, 39, "air")
    for z in (35, 41):
        post(X(-10), 9, z, 16, STONE)
        put(X(-10), 17, z, BRASS)
    box(X(-10), 16, 36, X(-10), 16, 40, "spruce_log axis=z")


def skybridges():
    for z, y in ((33, 18), (44, 21)):
        for x in span(20, 74):
            rib = (x-20) % 6 == 0
            for d in span(-2, 2):
                put(x, y, z+d, BRASS if rib else "black_concrete" if d == 0 else DARK)
                put(x, y+4+(d == 0), z+d, PATINA if rib else GLASS)
                if abs(d) == 2:
                    post(x, y+1, z+d, y+3, BRASS if rib else "glass")
                    if rib:
                        put(x, y-1, z+d, LAMP)
            if (x-20) % 3 == 1:
                put(x, y+1, z, GIFTS[(x+z) % 4])
                if x % 2:
                    put(x, y+2, z, GIFTS[(x+z+1) % 4])
            if rib:
                put(x, y+4, z, BRASS)
        for side in SIDES:
            for i in span(0, 6):
                x = C+side*(26-i)
                post(x, y-7+i, z, y-1, "spruce_log axis=x")
        pipe((20, y-2, z+1), (74, y-2, z+1))


def chandelier(x, z, roof):
    post(x, 25, z, roof, CHAIN)
    put(x, 24, z, BRASS)
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        put(x+dx, 24, z+dz, "iron_chain axis=" + ("x" if dx else "z"))
        put(x+dx*2, 24, z+dz*2, "iron_block")
        put(x+dx*2, 23, z+dz*2, "ice_solstice_crystal_block")
        put(x+dx*2, 22, z+dz*2, "ice_lantern hanging=true")
    put(x, 23, z, "gold_solstice_crystal_block")
    put(x, 22, z, LAMP)
    put(x, 21, z, "star_lantern hanging=true")


def hall_shell():
    for x, z in product(span(22, 72), span(50, 111)):
        a = abs(x-C)
        # Concentric marquetry, brass aisle borders, periodic recessed light strips.
        s = "spruce_planks" if (a//4 + z//4) % 2 else "dark_oak_planks"
        if a in (4, 16, 22) or z in (52, 98):
            s = BRASS if (a+z) % 6 else LAMP
        if a == 0 or a == 3:
            s = "red_wool"
        if 6 <= a <= 14 and abs(a-10)+abs((z-55) % 10-5) == 4:
            s = "stripped_spruce_log axis=z"
        put(x, 8, z, s)
        if a <= 3 and z <= 98:
            put(x, 9, z, "red_carpet")
        rib = z in (50, 52, 62, 72, 82, 92, 101, 110, 111)
        roof = 30 + round((25-a)*.62)
        if a == 25 or z in (50, 111):
            for y in span(9, roof):
                mat = STONE if y <= 13 else "bricks"
                if y in (14, 23, 28, 29):
                    mat = DARK
                # Tall pointed stained-glass lancets, with a ruby diamond at the crown.
                off = abs((z-52) % 10-5) if a == 25 else abs(a % 10-5)
                if off < 3 and 16 <= y <= 27-2*off:
                    mat = JEWELS[(z//10+x//10) % 4] if off else "gold_veined_ice"
                    if abs(y-23)+off == 2:
                        mat = "ruby_solstice_crystal_block"
                put(x, y, z, mat)
        put(x, roof, z, PATINA if rib else SLATE)
        if a == 0:
            put(x, roof+1, z, BRASS if z % 5 else STAR)
        if a in (7, 8, 9) and 3 <= (z-52) % 10 <= 7:
            put(x, roof, z, GLASS)
        if rib:
            # Deep paired hammer beams with stone springers and a clear span over the nave.
            h = 29 + round((24-a)*.60)
            post(x, h, z, roof-1, "spruce_log axis=x")
            if a >= 19:
                post(x, 20+(25-a), z, 21+(25-a), "dark_oak_log axis=x")
            if a in (19, 24):
                post(x, 21+(25-a), z, h, LOG)
            if a == 18:
                put(x, h-1, z, BRASS)
            if a == 0:
                post(x, roof-6, z, roof, LOG)
                put(x, roof-7, z, LAMP)
    for side in SIDES:
        for d in (17, 23):
            box(C+d*side, 30, 51, C+d*side, 30, 110, "spruce_log axis=z")
        for z in (52, 62, 72, 82, 92, 101, 110):
            for d in (23, 24):
                x = C+side*d
                post(x, 9, z, 29, LOG)
                for y in (9, 14, 20, 28):
                    put(x, y, z, STONE if y <= 14 else BRASS)
            x = C+26*side
            post(x, 9, z, 30, DARK)
            put(x, 31, z, PATINA)
        for z in (57, 67, 77, 87, 97, 106):
            chandelier(C+19*side, z, 33)
        # Raised wooden gallery, open inner edge with low curb at beam stations.
        box(C+17*side, 14, 60, C+24*side, 14, 96, "spruce_planks")
        box(C+17*side, 14, 60, C+17*side, 14, 96, "dark_oak_log axis=z")
        for z in (62, 71, 83, 93):
            x = C+22*side
            post(x, 9, z, 13, STONE)
            box(x, 13, z, C+17*side, 13, z, "spruce_log axis=x")
            put(C+17*side, 14, z, BRASS)
            put(C+17*side, 15, z, "stone_brick_slab type=bottom")
        for i in range(6):
            for d in span(18, 21):
                x = C+side*d
                if i:
                    post(x, 9, 54+i, 8+i, DARK)
                put(x, 9+i, 54+i, "spruce_stairs facing=south half=bottom")
        # Alcoves below the gallery and two full-height gift towers by the apse.
        for i, z in enumerate((63, 72, 84, 91)):
            gift(C+21*side, 9, z, 1, (i+side) % 4)
        gift(C+21*side, 9, 101, 3, 1+side)
        gift(C+21*side, 18, 101, 2, 2+side)
        gift(C+20*side, 9, 108, 2, 2-side)
        # Covered passage through the factory wall into the gallery undercroft.
        box(C+24*side, 8, 76, C+28*side, 8, 80, STONE)
        box(C+24*side, 9, 76, C+28*side, 13, 80, "air")
        box(C+25*side, 14, 76, C+28*side, 14, 80, "spruce_log axis=z")
        for z in (75, 81):
            box(C+25*side, 9, z, C+27*side, 13, z, STONE)


def pedestal(name, x, z, stone):
    box(x-1, 9, z-1, x+1, 9, z+1, RUNE)
    put(x, 10, z, stone)
    mark(name, x, 11, z)


def dais():
    for side, label in zip(SIDES, ("left", "right")):
        pedestal("brazier_"+label, C+18*side, 75, BRASS)
        pedestal("pylon_"+str(1 if side == -1 else 2), C+18*side, 66, "gold_veined_ice")
    pedestal("pylon_3", 58, 99, "gold_veined_ice")
    mark("frost_king_spawn", 42, 9, 98)
    for i in range(5):
        z = 99+i
        for d in span(-4, 4):
            if i:
                post(C+d, 9, z, 8+i, DARK)
            put(C+d, 9+i, z, "stone_brick_stairs facing=south half=bottom")
        for side in SIDES:
            post(C+side*5, 9, z, 9+i, RUNE)
            put(C+side*5, 10+i, z, BRASS if i % 2 else LAMP)
    box(39, 9, 104, 55, 13, 110, DARK)
    box(40, 13, 104, 54, 13, 110, "red_wool")
    # Unoccupied 5x6x5 seat: crimson cushion below, arms to either side and back behind.
    box(44, 13, 104, 50, 13, 110, GOLD)
    box(45, 13, 105, 49, 13, 109, "red_wool")
    for d in span(-4, 4):
        h = 23-abs(d)
        post(C+d, 14, 110, h, "red_wool" if abs(d) < 3 else "red_nether_bricks")
        put(C+d, h+1, 110, GOLD)
        if abs(d) <= 3:
            put(C+d, 20+abs(d)//2, 109, GOLD)
    for side in SIDES:
        x = C+3*side
        box(x, 14, 105, x, 15, 109, "red_wool")
        box(x, 16, 105, x, 16, 109, GOLD)
        post(x, 14, 105, 17, GOLD)
        put(x, 18, 105, "ruby_solstice_crystal_block")
        post(C+5*side, 14, 108, 25, "candy_cane_block")
        put(C+5*side, 26, 108, STAR)
    put(C, 22, 109, STAR)
    swag(42, 52, 25, 108)
    mark("santa_cage_origin", C, 14, 107)


def clocktower():
    # Tall arched archivolt, a pair of octagonal gear houses and flanking pinnacles.
    for d in span(-10, 10):
        x = C+d
        h = 21-abs(d) if abs(d) < 6 else 9
        box(x, h, 48, x, 53, 50, "bricks")
        if abs(d) < 6:
            box(x, 9, 48, x, h-1, 50, "air")
            if abs(d) <= 3:
                put(x, 9, 50, "red_carpet")
            post(x, h, 47, h+1, STONE)
        elif abs(d) == 6:
            post(x, 9, 47, 17, STONE)
        if abs(d) in (7, 10):
            post(x, 9, 47, 32, DARK)
            for y in (10, 17, 24, 31):
                put(x, y, 47, BRASS)
        if abs(d) in (9, 10):
            box(x, 33, 47, x, 53, 59, DARK if abs(d) == 10 else "bricks")
        box(x, 47, 59, x, 53, 59, "bricks")
        box(x, 53, 47, x, 53, 59, BRASS)
        for z in (47, 48, 49, 50):
            put(x, 32, z, PATINA)
        # Alpine hipped cap with stepped copper ribs and snow ridgeline.
        for z in span(46, 60):
            rise = min(10-abs(d), 7-abs(z-53))
            put(x, 54+rise, z, PATINA if abs(d) == abs(z-53)+3 else SLATE)
    post(C, 61, 53, 62, GOLD)
    put(C, 63, 53, STAR)
    for side, diameter in zip(SIDES, (5, 7)):
        x = C+side*16
        for d in span(-5, 5):
            h = 38-abs(d)//2
            box(x+d, 9, 48, x+d, h, 50, "bricks")
            box(x+d, 15, 51, x+d, h, 52, "bricks")
            if abs(d) == 5:
                post(x+d, 9, 47, h, DARK)
            if abs(d) < 3:
                post(x+d, 12, 47, 18-abs(d), "gold_ornament_glass")
            for y in (11, 20, 25, 35):
                put(x+d, y, 47, BRASS if y == 25 else DARK)
        spire(x, 37, 51, 6, 11)
        pipe((x-4*side, 12, 47), (x-4*side, 23, 47), (x+4*side, 23, 47),
             (x+4*side, 36, 47))
        put(x+4*side, 37, 47, "steam_vent")
        r = diameter//2
        for a, b in product(span(-r-1, r+1), repeat=2):
            if max(abs(a), abs(b)) == r+1:
                put(x+a, 30+b, 47, BRASS if a*b == 0 else PATINA)
            else:
                box(x+a, 30+b, 47, x+a, 30+b, 49, "air")
                put(x+a, 30+b, 50, RUNE if a == 0 or b == 0 else SLATE)
        mark("clockwork_gear_"+str(diameter), x, 30, 48)
        spire(C+side*10, 52, 50, 3, 7)
        wreath(C+side*8, 21, 46, 2)
    # Illuminated porcelain dial. A long hand at XI and a short hand just shy of XII.
    for a, b in product(span(-10, 10), repeat=2):
        r = math.hypot(a, b)
        if r > 10.25:
            continue
        s = BRASS if r > 9.45 else DARK if r > 8.7 else GOLD if r > 8 else "smooth_quartz"
        if r < 8 and (a+b) % 5 == 0:
            s = "sea_lantern"
        put(C+a, 43+b, 47, s)
    for i in range(12):
        angle = math.pi*i/6
        for r in ((7, 8) if i % 3 == 0 else (7,)):
            put(C+round(math.sin(angle)*r), 43+round(math.cos(angle)*r), 46, SLATE)
    for a, b in ((0, 0), (-1, 1), (-1, 2), (-2, 3), (-2, 4), (-3, 5), (-3, 6),
                 (0, 1), (0, 2), (0, 3), (0, 4), (0, 5)):
        put(C+a, 43+b, 46, "black_concrete")
    put(C, 43, 45, "ruby_solstice_crystal_block")
    swag(37, 57, 32, 46, 3)
    wreath(C, 25, 46, 3)


def clerestory():
    # Four pairs of cross gables bring light into the timber roof between the trusses.
    for side in SIDES:
        for z in (57, 67, 87, 97):
            for dz in span(-4, 4):
                cap = 39-abs(dz)
                for a in span(11, 23):
                    x = C+side*a
                    roof = 30+round((25-a)*.62)
                    if cap <= roof:
                        continue
                    if a == 23 or abs(dz) == 4:
                        post(x, roof, z+dz, cap-1, LOG if abs(dz) in (0, 4) else "bricks")
                        if a == 23 and abs(dz) in (1, 2):
                            post(x, 32, z+dz, cap-2, "gold_ornament_glass")
                    else:
                        put(x, roof, z+dz, "air")
                    put(x, cap, z+dz, PATINA if a in (15, 23) else SLATE)
                put(C+24*side, cap, z+dz, SNOW)
            post(C+19*side, 34, z, 38, CHAIN)
            post(C+23*side, 40, z, 41, BRASS)
            put(C+23*side, 42, z, STAR)
    # Rose window over the throne and a smaller lantern spire on the apse ridge.
    for u, v in product(span(-8, 8), repeat=2):
        radius = math.hypot(u, v)
        if radius <= 8:
            s = JEWELS[(abs(u)+abs(v)) % 4]
            if radius > 7 or abs(u) == abs(v) or not u*v:
                s = BRASS
            elif abs(radius-5) < .55 or radius < 2:
                s = LAMP
            put(C+u, 35+v, 111, s)
    for u, v in product(span(-3, 3), repeat=2):
        r = max(abs(u), abs(v))
        if r == 3 and abs(u)+abs(v) < 6:
            post(C+u, 44, 103+v, 49, DARK)
            post(C+u, 50, 103+v, 52, LOG if abs(u)+abs(v) == 5 else "gold_ornament_glass")
    post(C, 47, 103, 52, "shroomlight")
    spire(C, 53, 103, 4, 7)


def finish():
    # Seal the hips where the bell room intersects the pitched nave roof.
    for d in span(-10, 10):
        y = 30+round((25-abs(d))*.62)
        if y < 46:
            post(C+d, y+1, 59, 46, "bricks")
        if abs(d) == 10:
            box(C+d, y, 51, C+d, 46, 58, DARK)
    for side in SIDES:
        for z in (62, 72, 82, 92, 101):
            x = C+side*23
            for dz in SIDES:
                post(x, 23, z+dz, 27, "gold_tinsel_vine" if dz == 1 else "silver_tinsel_vine")
                put(x, 28, z+dz, LEAVES)
        # Copper service riser on the front elevation of each workshop.
        x = C+side*36
        pipe((x+side*6, 7, 29), (x+side*6, 21, 29), (x-side*6, 21, 29),
             (x-side*6, 24, 29))
        put(x-side*6, 25, 29, "steam_vent")
    # Thin windblown caps on upward-facing roof surfaces.
    tops = {}
    for (x, y, z), s in cells.items():
        if s != "air":
            tops[x, z] = max(y, tops.get((x, z), 0))
    for (x, z), y in sorted(tops.items()):
        if y < 16 or y >= 63 or cells[x, y, z] not in (DARK, SLATE, PATINA, STONE, "bricks"):
            continue
        drift = math.sin(x*.58 + z*.26) + math.cos(z*.31-x*.15)
        if rng.random() < .56 + .27*drift:
            put(x, y+1, z, "snow layers=" + str(2 if drift > 1 else 1))
    # Explicitly carve all occupied interiors and the approach above the paving.
    # Keep the unbuilt sky and the open chasm outside the bridge untouched.
    for (x, z), top in tops.items():
        if (x, 8, z) in cells:
            for y in range(9, max(14, top)):
                cells.setdefault((x, y, z), "air")


def inside(p, offset, size):
    return all(o <= i < o+n for i, o, n in zip(p, offset, size))


def partition():
    result = {name: [] for name in PIECES}
    owner = {}
    for name, (o, size) in PIECES.items():
        check(max(size) <= 96 and o[1] == 0 and size[1] == 64, (name, o, size))
        for x, z in product(range(o[0], o[0]+size[0]), range(o[2], o[2]+size[2])):
            check((x, z) not in owner, ("overlap", name, x, z))
            owner[x, z] = name
    check(set(owner) == set(product(range(96), range(112))), "incomplete footprint")
    for p in cells:
        name = owner[p[0], p[2]]
        check(inside(p, *PIECES[name]), (name, p))
        result[name].append(p)
    print("PASS  four disjoint bounding boxes cover 96 x 64 x 112")
    return result


def clear(p):
    return cells.get(p, "air") == "air"


def check_path(x1, x2, z1, z2, y, height=4):
    # y is the supporting block. The runtime consumes DATA triggers before movement.
    for x, z in product(span(x1, x2), span(z1, z2)):
        check(not clear((x, y, z)), ("missing footing", x, y, z))
        for h in range(y+1, y+height+1):
            p = x, h, z
            s = cells.get(p, "air")
            walkable = h == y+1 and (s in ("snow layers=1", "red_carpet") or
                                     entities.get(p, {}).get("metadata") == "cavalry_gate_origin")
            check(s == "air" or walkable, ("path blocked", p, s))


def sight(a, b):
    # Cross every intervening voxel boundary in order, sampling the open intervals.
    cuts = {0., 1.}
    for u, v in zip(a, b):
        cuts.update((i+.5)/abs(v-u) for i in range(abs(v-u)))
    ts = sorted(cuts)
    for lo, hi in zip(ts, ts[1:]):
        p = tuple(round(i+(j-i)*(lo+hi)/2) for i, j in zip(a, b))
        check(p == b or clear(p), ("sightline", a, b, p, cells.get(p)))


def validate():
    for s in set(cells.values()):
        state(s)
    check(all(cells[p] == "structure_block mode=data" if "metadata" in n else
              cells[p].startswith("barrel ") for p, n in entities.items()), "overwritten block entity")
    check(sum("LootTable" in n for n in entities.values()) == 8, "missing barrel")
    for p, n in entities.items():
        if "metadata" in n:
            name = n["metadata"]
            check(anchors.get(name) == p or p in anchors.get(name+"s", []), (p, n))
    print("PASS  registry names, properties, values and block entities")
    for x, z in product(span(31, 63), span(53, 97)):
        check(not clear((x, 8, z)), ("floor", x, z))
        s = cells.get((x, 9, z))
        check(s == ("red_carpet" if abs(x-C) <= 3 else "air"), ("combat floor", x, z, s))
    for p in volume(*ARENA):
        check(cells.get(p) == "air", ("arena", p, cells.get(p)))
    print("PASS  33 x 20 x 45 explicit air, continuous floor and seven-wide carpet")
    check_path(43, 51, 0, 97, 8)
    check_path(43, 51, 98, 98, 8)
    for i in range(5):
        check_path(43, 51, 99+i, 99+i, 9+i)
    check_path(45, 49, 104, 104, 13)
    for side in SIDES:
        x = C+36*side
        check_path(C, x, 37, 39, 8)
        check_path(x-1, x+1, 37, 101, 8)
        check_path(C, x, 77, 79, 8)
        check_path(C, C+21*side, 51, 53, 8)
        for i in range(6):
            check_path(C+18*side, C+21*side, 54+i, 54+i, 9+i)
        check_path(C+18*side, C+21*side, 60, 96, 14)
        for z in span(60, 96):
            sight((C+18*side, 16, z), (C, 10, z))
    print("PASS  9-wide causeway, gate, hall and dais stairs, 3x4 wing routes, twin +6 galleries and bows")
    for i in (1, 2, 3):
        sight((C, 10, 75), anchors["pylon_"+str(i)])
    print("PASS  3/3 unobstructed pylon rays from (47,10,75)")
    for name, extent in (("santa_cage_origin", (2, 5, 2)), ("clockwork_gear_5", (2, 2, 1)),
                         ("clockwork_gear_7", (3, 3, 1))):
        x, y, z = anchors[name]
        dx, dy, dz = extent
        for p in volume((x-dx, y if name.startswith("santa") else y-dy, z-dz),
                        (x+dx, y+dy, z+dz)):
            check(p == (x, y, z) or cells.get(p) == "air", ("clearance", name, p, cells.get(p)))
    print("PASS  reserved cage 5x6x5 and recessed gear shafts 5x5x3 and 7x7x3")


def encode(name, points):
    offset, size = PIECES[name]
    palette = sorted({cells[p] for p in points})
    ids = {s: i for i, s in enumerate(palette)}
    blocks = []
    for p in sorted(points, key=lambda q: (q[1], q[0], q[2])):
        block = dict(pos=[v-o for v, o in zip(p, offset)], state=ids[cells[p]])
        if p in entities:
            block["nbt"] = entities[p]
        blocks.append(block)
    root = dict(DataVersion=5141, size=list(size), palette=list(map(state, palette)),
                blocks=blocks, entities=[])
    raw = b"\x0a\x00\x00" + tag(root)[1]
    data = gzip.compress(raw, compresslevel=6, mtime=0)
    check(gzip.decompress(data) == raw, name)
    (OUT / (name+".nbt")).write_bytes(data)
    print(f"PASS  {name}  {len(blocks):,} cells, {len(palette)} states, {len(data):,} bytes")


# Palette for orthographic inspection. Thin snow layers are shorter than full voxels.
@cache
def colour(spec):
    name = spec.split()[0]
    for key, rgb in (
        ("structure_block", "ff6791"), ("cloud_block", "c7e0f3"), ("snow", "f2fbff"),
        ("ice_lantern", "88edff"), ("lantern", "ffd873"), ("campfire", "ff9443"),
        ("aurora_star", "ffea95"), ("glowstone", "a1f9ff"), ("shroomlight", "ffbb53"),
        ("chain", "4c5260"), ("bars", "525662"), ("fairy", "197553"),
        ("red_nether", "782f3b"), ("red_", "c72e41"), ("green_", "229755"),
        ("blue_toy", "3476bd"), ("blue_gift", "4087cd"), ("blue_ornament", "3684bc"),
        ("ruby_", "df2641"), ("candy_cane", "ef5d60"), ("cream", "ffdfa2"),
        ("gold_veined", "b4d4ec"), ("gold", "ffbf43"), ("yellow", "ffb539"),
        ("brass", "d69843"), ("oxidized", "36877d"), ("copper", "c76d41"),
        ("dark_oak", "57362b"), ("spruce", "8e5735"), ("barrel", "ad743c"),
        ("crafting", "bc803a"), ("birch", "e8bc80"), ("terracotta", "d58e6c"),
        ("glass", "8dd0e1"), ("ice", "85e2fa"), ("tinsel", "d5e3fa"),
        ("black", "222334"), ("runic", "474259"), ("deepslate_tiles", "31435c"),
        ("deepslate", "495268"), ("stone", "9096a4"), ("andesite", "9fa5b2"),
        ("bricks", "af5041"), ("peppermint", "f6bbc0"), ("toy_block", "ffc74f"),
        ("furnace", "504646"), ("smithing", "62372d"), ("cartography", "b48860"),
    ):
        if key in name:
            return tuple(bytes.fromhex(rgb))
    return (236, 232, 217)


def shade(rgb, m):
    return tuple(min(255, round(c*m)) for c in rgb)


def caption(draw, xy, s, size, fill="#ebf6ff"):
    from PIL import ImageFont
    try:
        font = ImageFont.truetype("C:/Windows/Fonts/consolab.ttf", size)
    except OSError:
        font = ImageFont.load_default(size=size)
    draw.text(xy, s, font=font, fill=fill)


def iso(name, points, offset, size):
    from PIL import Image, ImageDraw
    voxels = {p: cells[p] for p in points if cells[p] != "air"}
    # Orthographic axonometry looking from the front-right. The face order is monotone
    # in +X, +Y and -Z so hidden faces can be discarded before rasterization.
    u, v, h = 10, 6, 10
    def project(x, y, z):
        return (x*u+z*v, x*3-z*5-y*h)
    def corners(x, y, z):
        px, py = project(x, y, z)
        return [(px, py), (px+u, py+3), (px+u+v, py-2), (px+v, py-5)]
    coords = [project(*p) for p in voxels]
    left, right = min(a for a, b in coords), max(a for a, b in coords)
    top, bottom = min(b for a, b in coords), max(b for a, b in coords)
    w, height = max(930, right-left+136), bottom-top+194
    image = Image.new("RGB", (w, height))
    draw = ImageDraw.Draw(image, "RGBA")
    for y in range(height):
        t = y/height
        draw.line((0, y, w, y), fill=(round(13+18*t), round(27+29*t), round(46+35*t)))
    ox, oy = (w-(right+left))//2-8, 118-top
    def face(poly, rgb):
        draw.polygon([(x+ox, y+oy) for x, y in poly], fill=(*rgb, alpha))
    for x, y, z in sorted(voxels, key=lambda p: p[0]+p[1]-p[2]):
        s = voxels[x, y, z]
        alpha = 68 if s == "glass" else 130 if s == GLASS else 255
        up = (x, y+1, z)
        east = (x+1, y, z)
        front = (x, y, z-1)
        if all(p in voxels for p in (up, east, front)):
            continue
        rgb = colour(s)
        light = .94 + ((73*x+7*y+37*z) % 13)/100
        if "glass" in s and (x+y+z) % 6 == 0:
            light *= 1.18
        a, b, c, d = corners(x, y, z)
        lift = 2 if s.startswith("snow ") else 1 if s == "red_carpet" else h
        A, B, D, E = [(i, j-lift) for i, j in (a, b, c, d)]
        if east not in voxels:
            face([b, c, D, B], shade(rgb, light*(.52 if (x+1, y+1, z) in voxels else .68)))
        if front not in voxels:
            face([a, b, B, A], shade(rgb, light*(.71 if (x, y+1, z-1) in voxels else .92)))
        if up not in voxels:
            face([A, B, D, E], shade(rgb, light*1.12))
    title = name.removeprefix("citadel_").replace("_", " ").upper()
    caption(draw, (34, 22), "THE FROSTBOUND JOURNEY   /   " + title, 25)
    caption(draw, (35, 57), "  x  ".join(map(str, size))+"     OFFSET  "+str(offset), 17, "#f1c46f")
    image.save(PREVIEWS / (name+".png"))


def plan():
    from PIL import Image, ImageDraw
    image = Image.new("RGB", (1210, 1200), "#102139")
    draw = ImageDraw.Draw(image)
    caption(draw, (38, 25), "GREAT WORKSHOP HALL   /   FLOOR PLAN", 30)
    caption(draw, (40, 71), "NORTH   /   ENTRY AT TOP     +Z DOWN     1 TILE = 1 BLOCK", 17, "#a6cbdc")
    unit = 16
    def pos(x, z):
        return 46+(x-21)*unit, 128+(z-47)*unit
    def rect(x1, z1, x2, z2):
        u, v = pos(x2+1, z2+1)
        return (*pos(x1, z1), u-1, v-1)
    for x, z in product(span(21, 74), span(47, 111)):
        floor = 13 if 39 <= x <= 55 and z >= 104 else 8
        y = next((h for h in range(13, floor-1, -1) if not clear((x, h, z))), floor)
        s = cells.get((x, y, z), "air")
        if 18 <= abs(x-C) <= 21 and 54 <= z <= 59:
            s = "spruce_stairs"
        rgb = colour(s)
        if 17 <= abs(x-C) <= 24 and 60 <= z <= 96:
            rgb = tuple((i+j)//2 for i, j in zip(rgb, (41, 119, 152)))
        draw.rectangle(rect(x, z, x, z), fill=rgb, outline=shade(rgb, .82))
    for side in SIDES:
        x = C+17*side
        draw.rectangle(rect(min(x, x+7*side), 60, max(x, x+7*side), 96), outline="#76d2fa", width=3)
        for z in range(54, 60):
            a = C+side*18
            draw.rectangle(rect(min(a, a+3*side), z, max(a, a+3*side), z), outline="#ffda8e", width=2)
    draw.rectangle(rect(31, 53, 63, 97), outline="#9aefc7", width=3)
    draw.rectangle(rect(45, 105, 49, 109), outline="#ffd764", width=4)
    caption(draw, (939, 140), "33 x 45 FLOOR", 21, "#9aefc7")
    caption(draw, (939, 178), "20 HIGH CLEAR", 19)
    caption(draw, (939, 238), "GALLERY +6", 21, "#76d2fa")
    caption(draw, (939, 278), "STAIRS / CAGE", 21, "#ffda8e")
    for i, (key, label) in enumerate((("pylon_1", "Pylon 1"), ("pylon_2", "Pylon 2"),
                                      ("pylon_3", "Pylon 3"), ("brazier_left", "West brazier"),
                                      ("brazier_right", "East brazier"), ("frost_king_spawn", "Frost King"),
                                      ("santa_cage_origin", "Santa"))):
        x, y, z = anchors[key]
        u, v = pos(x, z)
        draw.ellipse((u-6, v-6, u+22, v+22), fill="#0b1725", outline="#ffdc93", width=2)
        caption(draw, (u+3, v-2), str(i+1), 16)
        caption(draw, (939, 382+i*75), f"{i+1}  {label}", 19)
        caption(draw, (971, 406+i*75), f"({x}, {y}, {z})", 16, "#a6cbdc")
    for z in (50, 53, 60, 75, 90, 97, 104, 111):
        caption(draw, (6, pos(21, z)[1]), str(z), 14, "#a6cbdc")
    image.save(PREVIEWS / "great_hall_floor_plan.png")


def main():
    foundation()
    causeway()
    for side in SIDES:
        factory(side)
    skybridges()
    hall_shell()
    dais()
    clocktower()
    clerestory()
    finish()
    validate()
    parts = partition()
    manifest = dict(
        data_version=5141, size=[96, 64, 112], ground_offset=8, courtyard_world_y=90,
        origin_world_y=82, facing="north", coordinates="XYZ from the NW bottom corner, +Z towards throne",
        pieces={name: dict(id="frostbound:citadel/"+name, offset=o, size=size)
                for name, (o, size) in PIECES.items()},
        anchors=anchors, arena_clear_volume=dict(min=ARENA[0], max_inclusive=ARENA[1], size=[33, 20, 45]),
        floor_y=8, carpet_y=9, balcony_y=14, throne_platform_y=13,
        markers=[dict(metadata=n["metadata"], pos=p) for p, n in entities.items() if "metadata" in n],
        loot_tables=[SUPPLIES], barrels=[p for p, n in entities.items() if "LootTable" in n],
        notes=["Consume DATA markers before play. Gear faces lie in XY and face north.",
               "The reserved cage extends two blocks to either side of the bottom centre in X and Z.",
               "The seat is below the cage and its arms and back frame the outside."])
    OUT.mkdir(parents=True, exist_ok=True)
    PREVIEWS.mkdir(parents=True, exist_ok=True)
    for name, points in parts.items():
        encode(name, points)
    (HERE / "citadel_anchors.json").write_text(json.dumps(manifest, indent=2)+"\n", encoding="utf-8", newline="\n")
    iso("citadel_assembled", cells, (0, 0, 0), (96, 64, 112))
    for name, points in parts.items():
        iso(name, points, *PIECES[name])
    plan()
    print("PASS  manifest, 5 isometric views and hall floor plan")


if __name__ == "__main__":
    try:
        main()
    except Exception as error:
        print("FAIL ", error)
        raise
