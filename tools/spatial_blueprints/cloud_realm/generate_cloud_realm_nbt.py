"""Cloud Realm structure templates. Generate with Python 3.13 -I and Pillow.

Local XYZ, south = +Z. Y references are supporting blocks, DATA markers are
at feet height except chimney_smoke, one above the lit campfire. Skip DATA
on placement. Sparse exteriors allow the islands to merge into the clouds.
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
OUT = HERE.parents[2] / "src/main/resources/data/frostbound/structure/cloud_realm"
REG = json.loads((HERE.parent / "block_registry_26_4_1.json").read_text())["blocks"]
DIR = dict(north=(0, -1), east=(1, 0), south=(0, 1), west=(-1, 0))
LIGHTS = "fairy_light_spruce_leaves"
BOUGHS = "ornament_spruce_leaves"
COLORS = ("red", "blue", "green", "gold")
DATA = "structure_block mode=data"
FIRE = "campfire facing=south lit=true"
CLOUD = "cloud_block"
ICE = "white_icing_block"
RED = "red_candy_block"
WHITE = "white_candy_block"
STAR = "gold_solstice_crystal_block"
LOOT = "frostbound:chests/elf_cottage"
DECK = 4
EMPTY = ("air", DATA)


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


class Piece:
    def __init__(self, name, size, placement, **info):
        self.name = name
        self.size = list(size)
        self.info = dict(id="frostbound:cloud_realm/" + name, size=self.size,
                         placement=placement, **info)
        self.cells = {}
        self.markers = []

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

    def encode(self):
        size = self.size
        check(self)
        specs = sorted(set(self.cells.values()))
        indices = {s: i for i, s in enumerate(specs)}
        meta = {tuple(m["pos"]): m["name"] for m in self.markers}
        blocks = []
        for p in sorted(self.cells, key=lambda p: (p[1], p[0], p[2])):
            block = dict(pos=list(p), state=indices[self.cells[p]])
            if p in meta:
                block["nbt"] = dict(id="minecraft:structure_block", mode="DATA", metadata=meta[p])
            if self.cells[p] == "chest":
                block["nbt"] = dict(id="minecraft:chest", LootTable=LOOT)
            blocks.append(block)
        root = dict(DataVersion=5141, size=size, palette=list(map(state, specs)),
                    blocks=blocks, entities=[])
        data = gzip.compress(b"\x0a\x00\x00" + tag(root)[1], mtime=0)
        decoded = decode(data)
        require(decoded == root, "NBT round trip")
        containers = [block.get("nbt") for block in decoded["blocks"]
                      if decoded["palette"][block["state"]]["Name"] in
                      ("minecraft:chest", "minecraft:barrel")]
        require(containers == ([dict(id="minecraft:chest", LootTable=LOOT)]
                if self.name.startswith("elf_cottage_") else []), "loot table", self.name)
        return dict(self.info, markers=self.markers), data

def cloud(b, top, seed):
    """Overlapping lobes of different depths, each with a rounded underside."""
    w, _, d = b.size
    cx, cz = w//2, d//2
    rng = random.Random(5141 + seed)
    lobes = [(cx, cz, cx+0.12, cz+0.12, top)]
    for i in range(9):
        a = (i+rng.uniform(-0.24, 0.24))*math.tau/9
        lobes.append((cx+0.69*cx*math.cos(a), cz+0.67*cz*math.sin(a),
                      rng.uniform(0.38, 0.52)*cx, rng.uniform(0.4, 0.54)*cz,
                      rng.uniform(1.5, top+0.3)))
    for x in range(w):
        for z in range(d):
            depth = max(height * math.sqrt(max(0, 1-((x-i)/r)**2-((z-k)/s)**2))
                        for i, k, r, s, height in lobes)
            if depth > 0:
                b.box(x, max(0, top-round(depth)), z, x, top, z, CLOUD)
                if rng.random() < 0.58:
                    b.put(x, top+1, z, "snow layers=" + rng.choice("11123"))


def tuft(b, x, y, z, kind="frosted_fern"):
    if b.get(x, y-1, z) == "air":
        b.put(x, y-1, z, CLOUD)
    b.put(x, y, z, "icing_snow")
    b.put(x, y+1, z, kind)


# The eave line is traced west to east. Different pitches, a split ridge,
# swept-up ends and the little east-facing cross gables distinguish the shops.
# Depth, door X, chimney X, roof tile, trade, gable outline.
COTTAGES = (
    (11, 4, 7, "red_toy_planks", "The Ribbon House", (9,9,10,11,13,14,12,10,9)),
    (13, 7, 3, "blue_toy_planks", "Midnight Music", (9,10,12,14,13,11,10,10,9,9,10)),
    (11, 4, 8, "waxed_oxidized_copper", "Twins' Toyshop", (9,10,12,13,11,10,11,13,12,10,9)),
    (13, 6, 3, "chocolate_bricks", "The Cocoa Kettle", (10,9,10,11,12,14,12,10,9)),
    (13, 5, 9, "crimson_planks", "Starlight Bindery", (9,10,11,13,14,13,12,11,10,9,9)),
    (11, 8, 3, "dark_prismarine", "The Mint Clock", (10,9,9,10,11,12,13,14,12,10,9)),
)


def roof(b, index, tiles, profile, front):
    w = b.size[0]
    for x, peak in enumerate(profile, 1):
        for z in span(1, front+1):
            lip = z in (1, front+1)
            # Lift the gable tips and let the centre of the ridge settle.
            h = peak - int(peak >= 11 and 3 <= z <= front-1)
            edge = x in (1, w-2)
            if not lip and not edge:
                if z in (2, front):
                    b.box(x, 9, z, x, h-2, z, "cream_toy_planks" if index % 2 else
                          "gingerbread_stone")
                b.put(x, h-1, z, "dark_oak_planks")
            # Join the steep two-block steps with a chocolate fascia.
            if lip or edge:
                b.put(x, h-1, z, "chocolate_bricks")
            b.put(x, h, z, ICE if lip or edge else tiles)
            if lip and (x+index) % 2 == 0 or edge and z % 3 == 0:
                b.put(x, h-2, z, "icing_drip")
            if not lip and not edge:
                if peak >= 13 and (x+z) % 3 != 1:
                    b.put(x, h+1, z, "icing_snow")
                elif (3*x+z+index) % 5 == 0:
                    b.put(x, h+1, z, "snow layers=3")
    # The loft window projects through the front gable, above the canopy.
    for x in range(2, w-2):
        if profile[x-1] >= 13 and profile[x-1] > max(profile[x-2], profile[x]):
            b.put(x, 10, front, "ochre_froglight")
            b.put(x, 10, front+1, "gold_ornament_glass")
            b.put(x, 9, front+1, "brass_block")
            b.put(x, 11, front+1, "candy_cane_block")
            for dx in (-1, 1):
                b.put(x+dx, 10, front, "peppermint_log")
    if index in (1, 3, 4):
        # A side dormer looks along +X. Keep the skylight clear of the flue.
        z0 = front-3
        for dz in span(-2, 2):
            z = z0+dz
            h = 12-abs(dz)
            for x in span(w-4, w-2):
                b.box(x, 9, z, x, h-1, z, "peppermint_planks" if x == w-2 else tiles)
                b.put(x, h, z, ICE if x == w-2 else tiles)
        b.put(w-2, 10, z0, "gold_ornament_glass")
        b.put(w-3, 10, z0, "ochre_froglight")
        b.put(w-2, 11, z0, "brass_block")
        b.put(w-1, 9, z0, "holly_bush")
        b.put(w-1, 10, z0, "star_lantern")


def inside(b, index, door, flue, front):
    w = b.size[0]
    c = w//2
    # Mirrored alcoves shelter the elf behind a bookcase, out of the doorway.
    side = 1 if door <= c else -1
    nook = w-4 if side == 1 else 3
    desk = w-1-nook
    b.box(nook, 5, 5, nook, 6, 5, "bookshelf")
    b.put(nook, 5, 3, "toy_block_" + "abcd"[index % 4])
    b.put(nook, 6, 3, COLORS[index % 4] + "_gift_block")
    b.mark(nook, 5, 4, "workshop_elf", "west" if side == 1 else "east")
    b.put(desk, 5, 3, "crafting_table")
    b.put(desk, 6, 3, "lantern")
    b.put(desk, 5, 5, "chest")
    b.put(desk, 5, front-2, ("loom", "note_block", "smithing_table", "smoker",
                            "cartography_table", "jukebox")[index])
    b.put(desk, 5, front-1, "bookshelf")
    b.put(desk, 6, front-1, "toy_block_" + "bcda"[index % 4])
    b.put(nook, 5, front-1, COLORS[(index+2) % 4] + "_gift_block")
    b.put(flue, 5, 2, "furnace facing=south")
    b.box(2, 8, 5, w-3, 8, 5, "dark_oak_log axis=x")
    b.put(c, 7, 5, "lantern hanging=true")
    # Inlaid rug, flush under the spawn and supply routes.
    for x in span(c-1, c+1):
        for z in span(4, front-2):
            b.put(x, 4, z, "yellow_wool" if x == c and z % 2 else
                  ("red_wool", "blue_wool", "green_wool")[index%3])


def cottage(index):
    depth, door, flue, tiles, title, profile = COTTAGES[index]
    w = len(profile)+2
    front = depth-3
    b = Piece("elf_cottage_" + "abcdef"[index], (w, 16, depth), "island edge",
              floor_y=4, feet_y=5, title=title, loot_table=LOOT,
              align="Set floor flush with island top, south porch toward island interior.")
    cloud(b, 4, index)
    b.box(2, 3, 2, w-3, 3, front, CLOUD)
    b.box(2, 4, 2, w-3, 4, front, "spruce_planks")
    b.box(2, 5, 2, w-3, 8, front, "air")
    for x in span(2, w-3):
        for z in span(2, front):
            if x not in (2, w-3) and z not in (2, front):
                continue
            corner = x in (2, w-3) and z in (2, front)
            beam = "peppermint_log axis=" + ("x" if z in (2, front) else "z")
            b.put(x, 5, z, "gingerbread_stone")
            b.box(x, 6, z, x, 7, z, "gingerbread_bricks")
            b.put(x, 8, z, beam)
            if corner or (x in (2, w-3) and z == 5):
                b.box(x, 5, z, x, 8, z, "peppermint_log")
            elif x in (2, w-3) and z in (3, 4, front-2, front-1):
                b.box(x, 6, z, x, 7, z, "gold_ornament_glass")
            elif z == 2 and abs(x-w//2) <= 1:
                b.put(x, 6, z, "gold_ornament_glass")
    roof(b, index, tiles, profile, front)
    # Porch, open arch and alternating candy pillars.
    b.box(door-1, 3, front+1, door+1, 3, depth-1, CLOUD)
    b.box(door-1, 4, front+1, door+1, 4, depth-1, "peppermint_planks")
    b.box(door-1, 5, front+1, door+1, 7, depth-1, "air")
    b.box(door, 5, front, door, 7, front, "air")
    for x in (door-1, door+1):
        for y in span(5, 7):
            b.put(x, y, front+1, (RED, WHITE)[(y+index) % 2])
        b.put(x, 8, front+1, "candy_cane_block")
        if index % 2:
            b.put(x, 8, depth-1, ICE)
            b.put(x, 7, depth-1, "icing_drip")
    b.put(door, 8, front+1, "brass_block")
    b.put(door, 7, front+1, "star_lantern hanging=true")
    if index % 2:
        b.put(door, 8, depth-1, RED)
        b.put(door, 9, depth-1, "icing_snow")
    b.mark(door, 5, depth-1, "cottage_entrance", "south")
    # Window box and the sign of each trade.
    window = w-4 if door < w//2 else 3
    for x in (window, window + (1 if window == 3 else -1)):
        b.box(x, 6, front, x, 7, front, "gold_ornament_glass")
        b.put(x, 5, front+1, "holly_bush")
    b.put(window, 6, front+1, ("red_gift_block", "note_block", "toy_block_b",
                              "yellow_gumdrop_block", "bookshelf", "gold_ornament_glass")[index])
    b.put(window, 7, front+1, "lantern")
    for x, z, plant in ((1, 3, "frosted_fern"), (w-2, front, "frost_poinsettia"),
                        (window, depth-1, "frosted_fern")):
        tuft(b, x, 4, z, plant)
    inside(b, index, door, flue, front)
    # Kick the chimney one block sideways, then band the pot in brass.
    tip = flue + (-1 if flue < w//2 else 1)
    b.box(flue, 6, 2, flue, 11, 2, "gingerbread_bricks")
    b.put(flue, 11, 2, "brass_block")
    b.box(tip, 11, 2, tip, 12, 2, "gingerbread_bricks")
    b.put(tip, 13, 2, "brass_block")
    b.put(tip, 14, 2, FIRE)
    b.mark(tip, 15, 2, "chimney_smoke", "south")
    return b


BRIDGES = {"bridge_end_post": 4, "bridge_segment_4": 4,
           "bridge_segment_8": 8, "bridge_sag_segment_8": 8}


def bridge(name):
    n = BRIDGES[name]
    post = name == "bridge_end_post"
    sag = name == "bridge_sag_segment_8"
    b = Piece(name, (7, 11 if post else 8, n), "island edge" if post else "bridge chain",
              deck_y=DECK, feet_y=DECK+1, deck_x=[2, 3, 4], step_z=n,
              align="Chain along +Z, next origin at [0,0,step_z]. Skip both DATA cells.")
    for z in range(n):
        y = DECK - int(sag and 2 <= z <= 5)
        b.box(2, y, z, 4, y, z, "spruce_planks")
        b.box(2, y+1, z, 4, y+3, z, "air")
        if sag and z in (2, 5):
            b.box(2, y+1, z, 4, y+1, z, "spruce_stairs facing=" + ("north" if z == 2 else "south"))
        for x in (1, 5):
            b.put(x, y, z, "spruce_log axis=z")
            rail = "spruce_fence north=true south=true"
            b.put(x, y+1, z, rail)
            if sag and z in (2, 5):
                b.put(x, y+2, z, rail)
            if post and z == 1:
                b.box(x, y, z, x, 8, z, "spruce_log")
                b.put(x, 7, z, "candy_cane_block")
                b.put(x, 9, z, "brass_block")
                b.put(x, 10, z, "star_lantern")
    if post:
        # Span between the brass finial sockets, four clear blocks above the deck.
        for x in (2, 4):
            b.put(x, 9, 1, "iron_chain axis=x")
        b.put(3, 9, 1, "brass_block")
        b.put(3, 8, 1, "star_lantern hanging=true")
    for side, x in enumerate((1, 5)):
        outer = 0 if x == 1 else 6
        for flag, z in enumerate((1, 6) if n == 8 else (1,)):
            # Three shoulders on a chain, narrowing to a one-block wool tail.
            dye = ("red", "yellow", "light_blue", "lime")[side+flag*2]
            for k in span(z-1, z+1):
                b.put(outer, 4, k, dye+"_wool" if z == k else "iron_chain axis=z")
                b.put(outer, 5, k, dye+"_carpet")
        # Stagger pendants so the opposite side remains visible across the span.
        z = (3 if side else 2) if n == 4 else (4 if side else 3)
        b.box(x, 1, z, x, 2 if sag else 3, z, "iron_chain axis=y")
        b.put(x, 0, z, "star_lantern hanging=true")
    b.mark(3, 5, 0, "bridge_anchor", "north")
    b.mark(3, 5, n-1, "bridge_anchor", "south")
    return b


def arch():
    b = Piece("colossal_candy_cane_arch_cloud", (17, 22, 5), "island top", floor_y=2,
              align="Align cloud roots to island top, path passes through X=8 along Z.")
    # A tubular sweep along two straights and a semicircle. Stripe phase
    # follows arc length, with a helical offset across the tube section.
    for x in range(17):
        for z in range(5):
            u, v = x-8, z-2
            foot = math.hypot(abs(u)-6.5, v)
            if foot < 3.4:
                b.box(x, int(foot > 1.9), z, x, 2, z, CLOUD)
                if foot > 1.7:
                    b.put(x, 3, z, "snow layers=2")
            for y in span(3, 21):
                rise = y-13
                radial = math.hypot(u, max(0, rise))-6.5
                if math.hypot(radial, v) > 1.85:
                    continue
                arc = 6.5*math.atan2(max(0, rise), -u)
                length = arc + min(0, rise)*(-1 if u > 0 else 1)
                band = math.floor((length+0.72*v+0.57*radial)/2.7)
                b.put(x, y, z, (RED, WHITE)[band % 2])
    for x in (1, 15):
        tuft(b, x, 2, 4)
        b.put(x, 3, 0, "holly_bush")
        b.put(x, 4, 0, "star_lantern")
    # Suspended star and a pair of sugar drops.
    for x in (5, 11):
        h = max(y for y in range(14, 19) if b.get(x, y, 2) == "air")
        b.hanging(x, h-1, 2, "star_lantern")
    b.put(8, 17, 2, "iron_chain axis=y")
    for x, y in ((8, 16), (7, 15), (9, 15), (8, 14)):
        b.put(x, y, 2, STAR)
    b.put(8, 15, 2, "ochre_froglight")
    b.put(8, 15, 3, "gold_crystal_cluster facing=south")
    b.put(8, 15, 1, "gold_crystal_cluster facing=north")
    return b


def lamp(twin):
    b = Piece("peppermint_lamppost_" + ("b" if twin else "a"), (3, 7, 3),
              "island top", floor_y=0, align="Bury the cloud base flush with the island.")
    for dx, dz in DIR.values():
        b.put(1+dx, 0, 1+dz, CLOUD)
        b.put(1+dx, 1, 1+dz, "snow layers=2")
    b.put(1, 0, 1, "icing_snow")
    for y, block in enumerate(("brass_block", RED, WHITE, RED, "candy_cane_block"), 1):
        b.put(1, y, 1, block)
    for x in (0, 2):
        if twin:
            b.put(x, 5, 1, "peppermint_log axis=x")
            b.hanging(x, 3, 1, "star_lantern")
        else:
            b.put(x, 5, 1, "holly_bush")
            b.put(x, 6, 1, "snow layers=2")
    b.put(1, 6, 1, "gold_crystal_cluster facing=up" if twin else "star_lantern")
    return b


def grove():
    b = Piece("starlight_spruce_grove", (13, 18, 13), "island top", floor_y=3,
              align="Embed the mound to Y=3, clearing space above the island.")
    cloud(b, 3, 13)
    trees = [(6, 3, 16, 3), (3, 8, 13, 3), (10, 7, 12, 2), (7, 10, 9, 2)]
    for i, (cx, cz, crown, radius) in enumerate(trees):
        b.box(cx, 4, cz, cx, crown-1, cz, "spruce_log")
        for y in range(6 if crown > 10 else 5, crown):
            gap = crown-y
            r = min(radius, (gap+2)//3, 1+(gap-1)%3)
            if gap == 1:
                r = 0
            for u in span(-r, r):
                for v in span(-r, r):
                    if not 0 < math.hypot(u, v) <= r+0.27:
                        continue
                    x, z = cx+u, cz+v
                    if b.get(x, y, z) == "air":
                        b.put(x, y, z, LIGHTS if (x+2*z+y) % 4 == 0 else BOUGHS)
        b.put(cx, crown, cz, STAR)
        b.put(cx, crown+1, cz, "gold_crystal_cluster facing=up" if i % 2 == 0 else "star_lantern")
        for face, (dx, dz) in DIR.items():
            b.put(cx+dx, crown, cz+dz, "gold_crystal_cluster facing="+face)
    for (x, y, z), block in list(b.cells.items()):
        if block not in (BOUGHS, LIGHTS):
            continue
        if b.get(x, y+1, z) == "air" and (x+z+y) % 3 == 0:
            b.put(x, y+1, z, "snow layers=2")
        if b.get(x, y-1, z) == "air" and y >= 7 and (x+2*z+y) % 5 == 1:
            b.put(x, y-1, z, "starlight_lantern_fruit")
    for x, z in ((1, 6), (5, 10), (9, 9), (7, 6), (8, 2)):
        tuft(b, x, 3, z)
    return b


def check_cottage(b):
    w, h, d = b.size
    require(9 <= w <= 13 and 10 <= h <= 16 and b.info["floor_y"] == 4, "cottage scale")
    markers = {m["name"]: m for m in b.markers}
    x, y, z = markers["chimney_smoke"]["pos"]
    require(b.get(x, y-1, z) == FIRE and y == h-1, "smoke blocked")
    chests = [p for p, s in b.cells.items() if s == "chest"]
    require(len(chests) == 1, b.name, "supply count")
    x, y, z = chests[0]
    require(b.get(x, y+1, z) == "air", b.name, "chest lid")
    door, y0, entry = markers["cottage_entrance"]["pos"]
    require(entry == d-1 and y0 == 5 and markers["cottage_entrance"]["facing"] == "south",
            "porch alignment")
    # Restrict the search to the threshold and interior. A route around the
    # outside of a house should never compensate for a sealed doorway.
    inside = {(i, k) for i in range(3, w-3) for k in range(3, d-3)}
    route = inside | {(door, k) for k in span(d-3, entry)}
    walkable = {(i, k) for i, k in route if b.get(i, 4, k) not in EMPTY
                and all(b.get(i, h, k) in EMPTY for h in (5, 6))}
    queue = [(door, entry)]
    reached = set()
    while queue:
        i, k = queue.pop()
        if (i, k) in walkable-reached:
            reached.add((i, k))
            queue.extend((i+dx, k+dz) for dx, dz in DIR.values())
    elf = markers["workshop_elf"]
    ex, ey, ez = elf["pos"]
    require((ex, ez) in inside and ey == 5 and (ex, ez) in reached and reached == walkable,
            b.name, "unreachable floor", walkable-reached)
    require((x, z-1) in reached, b.name, "default chest face blocked")
    for (i, h, k), spec in b.cells.items():
        if spec in ("crafting_table", "chest"):
            require(any((i+dx, k+dz) in reached for dx, dz in DIR.values()), "blocked supplies")
    require(all(b.get(i, 3, k) == CLOUD for i, k in route), "cloud foundation")
    require(all(any(s.startswith(prefix) for s in b.cells.values()) for prefix in
                ("frosted_fern", "icing_drip", "bookshelf", "toy_block_", "lantern", "crafting_table")),
            b.name, "missing cottage detail")


def check(b):
    size = [max(axis)+1 for axis in zip(*b.cells)]
    require(size == b.size and all(min(a) == 0 for a in zip(*b.cells)), b.name, "bounds", size)
    cottage_piece = b.name.startswith("elf_cottage_")
    counts = (dict(bridge_anchor=2) if b.name in BRIDGES else
              dict(workshop_elf=1, chimney_smoke=1, cottage_entrance=1) if cottage_piece else {})
    require(Counter(m["name"] for m in b.markers) == counts, b.name, "marker counts")
    require({p for p, s in b.cells.items() if s == DATA} ==
            {tuple(m["pos"]) for m in b.markers}, "marker index")
    if cottage_piece:
        check_cottage(b)
    if b.name == "starlight_spruce_grove":
        require(sum(s == STAR for s in b.cells.values()) == 4, "tree crowns")
    if b.name == "colossal_candy_cane_arch_cloud":
        require(all(b.get(x, y, z) == "air" for x in range(7, 10) for y in range(3, 9)
                    for z in range(5)), "arch clearance")
    if b.name in BRIDGES:
        require(b.info["deck_y"] == 4 and b.info["step_z"] == BRIDGES[b.name], "deck reference")
        require([(m["pos"], m["facing"]) for m in b.markers] ==
                [([3, 5, 0], "north"), ([3, 5, b.size[2]-1], "south")], "bridge endpoints")
    solid = {p for p, s in b.cells.items() if s not in EMPTY}
    for (x, y, z), s in b.cells.items():
        state(s)
        key = s.split()[0]
        if "hanging=true" in s or key in ("icing_drip", "starlight_lantern_fruit") or s == "iron_chain axis=y":
            require((x, y+1, z) in solid, b.name, "unsupported pendant", x, y, z, s)
        if key in ("frosted_fern", "frost_poinsettia"):
            require(b.get(x, y-1, z) == "icing_snow", b.name, "plant substrate", x, y, z)
        if key.endswith("_carpet") or key == "snow" or s in ("lantern", "star_lantern", FIRE):
            require((x, y-1, z) in solid, b.name, "unsupported", x, y, z, s)
        if key == "gold_crystal_cluster":
            face = state(s)["Properties"]["facing"]
            dx, dz = DIR.get(face, (0, 0))
            require((x-dx, y-int(face == "up"), z-dz) in solid, b.name, "missing backing", s)
    queue = [min(solid)]
    while queue:
        x, y, z = queue.pop()
        if (x, y, z) in solid:
            solid.remove((x, y, z))
            queue.extend(((x-1,y,z), (x+1,y,z), (x,y-1,z), (x,y+1,z), (x,y,z-1), (x,y,z+1)))
    require(not solid, b.name, "detached blocks", len(solid), sorted(solid)[:12])


def chain(parts):
    length = sum(p.size[2] for p in parts)
    result = Piece("bridge_chain", (7, max(p.size[1] for p in parts), length), "bridge chain")
    start = 0
    for p in parts:
        for (x, y, z), s in p.cells.items():
            result.put(x, y, start+z, "air" if s == DATA else s)
        start += p.info["step_z"]
    # Half-block samples include the direction of each stair. Detect even
    # a single reversed step or a gap on the two outer walking lanes.
    for x in (2, 3, 4):
        previous = 4
        for z in range(length):
            h = next((y for y in (4, 3) if result.get(x, y, z) == "spruce_planks"), None)
            require(h is not None, "deck gap", x, z)
            step = result.get(x, h+1, z)
            offsets = {"air": (0, 0), "spruce_stairs facing=north": (1, 0.5),
                       "spruce_stairs facing=south": (0.5, 1)}
            require(step in offsets and all(result.get(x, i, z) == "air" for i in (h+2, h+3)),
                    "blocked deck", x, z)
            for offset in offsets[step]:
                require(abs(h+offset-previous) <= 0.5, "step too high", x, z)
                previous = h+offset
            for side in (1, 5):
                require(result.get(side, h+1, z).startswith(("spruce_fence", "spruce_log")),
                        "missing rail", x, z)
    return result


# Schematic previews from the exact same sparse cell map, with DATA hidden.
INK = "#102337"
IVORY = "#edf7ff"
AMBER = "#ffcb6c"
PAINT = {
    CLOUD: "ccecff", "snow": "f5fcff", "icing_snow": "fff4df", ICE: "fffcf2",
    "icing_drip": "fff9e9", "frosted_fern": "7de2e5", "frost_poinsettia": "df3751",
    "peppermint_log": "9a4940", "peppermint_planks": "ef9786", "spruce_log": "744129",
    "spruce_fence": "a6704d", "spruce_stairs": "ae7046", "spruce_planks": "bd8251",
    "dark_oak_log": "643e31", "dark_oak_planks": "583332", "gingerbread_bricks": "b25e32",
    "gingerbread_stone": "ce8044", "chocolate_bricks": "68362e", "crimson_planks": "983659",
    "red_toy_planks": "bf1e34", "blue_toy_planks": "285aaf", "cream_toy_planks": "ffe1a6",
    "waxed_oxidized_copper": "2ca596", "dark_prismarine": "1f6c6e",
    "blue_wool": "2650cd", "green_wool": "248260", "light_blue_wool": "40cfff",
    "red_wool": "f4344a", "lime_wool": "94ea43", "yellow_wool": "ffcb29",
    RED: "f33145", WHITE: "fff7ee", "candy_cane_block": "ed384e",
    "brass_block": "e2a245", "iron_chain": "65758a", "lantern": "ffb541",
    "star_lantern": "ffe266", STAR: "ffbf29", "gold_crystal_cluster": "ffe64f",
    "ochre_froglight": "fff0ab", "gold_ornament_glass": "ffca5f", "campfire": "ff691e",
    "holly_bush": "228160", LIGHTS: "198159", BOUGHS: "0b584b", "starlight_lantern_fruit": "ffcb42",
    "yellow_gumdrop_block": "ffc936", "toy_block_a": "eb9857", "toy_block_b": "55c5b9",
    "toy_block_c": "ef6557", "toy_block_d": "69bf65", "crafting_table": "945330",
    "furnace": "5b5460", "smoker": "766364", "bookshelf": "a16c40", "chest": "daa23d",
    "note_block": "7c342b", "jukebox": "835133", "cartography_table": "926f5c",
    "smithing_table": "70464a", "loom": "aa834e",
}
for dye, value in zip(COLORS, ("ff2e4e", "329dff", "4ad886", "ffce37")):
    PAINT[dye + "_gift_block"] = value
for dye in ("red", "yellow", "lime", "light_blue"):
    PAINT[dye+"_carpet"] = PAINT[dye+"_wool"]


@cache
def shade(spec, factor=1):
    color = PAINT[spec.split()[0]]
    return tuple(min(255, round(c*factor)) for c in bytes.fromhex(color))


@cache
def font(size):
    return ImageFont.load_default(size=size)


def title(b):
    return b.info.get("title", b.name.replace("_", " ").title())


def isometric(b):
    # South-east view of the doorways. Turn the bridge to see the sag in profile.
    bridge_view = b.name.startswith("bridge_")
    W, H = (2400, 1040) if b.name == "bridge_chain" else (1440, 1360)
    image = Image.new("RGB", (W, H), INK)
    draw = ImageDraw.Draw(image)
    for j in range(H):
        t = math.sin(math.pi*j/H)
        draw.line((0,j,W,j), (16+int(9*t),35+int(27*t),55+int(32*t)))
    rng = random.Random(411)
    for _ in range(295):
        x, y = rng.randrange(W), rng.randrange(H)
        r = rng.choice((1, 1, 2))
        draw.ellipse((x-r, y-r, x+r, y+r), fill="#60859c")
    a = math.radians(66 if bridge_view else 28)
    sa, ca = math.sin(a), math.cos(a)
    tilt = math.radians(19 if b.name in BRIDGES else 23)
    st, ct = math.sin(tilt), math.cos(tilt)

    def uv(x, y, z):
        return ca*x-sa*z, st*(sa*x+ca*z)-ct*y

    cells = [(p, s) for p, s in b.cells.items() if s not in EMPTY]
    corners = [uv(x+i, y+j, z+k) for (x,y,z), _ in cells for i in (0,1)
               for j in (0,1) for k in (0,1)]
    us, vs = zip(*corners)
    midu, midv = (min(us)+max(us))/2, (min(vs)+max(vs))/2
    scale = min((W-90)/(max(us)-min(us)), (H-95)/(max(vs)-min(vs)))

    def project(x, y, z):
        u, v = uv(x, y, z)
        return (W/2 + scale*(u-midu), H/2 + scale*(v-midv))

    def cuboid(x, y, z, w, h, d, s, light=1):
        top = [project(x+i*w, y+h, z+k*d) for i, k in ((0,0),(1,0),(1,1),(0,1))]
        low = [project(x+i*w, y, z+k*d) for i, k in ((0,0),(1,0),(1,1),(0,1))]
        for i, f in ((1, 0.64), (2, 0.84)):
            draw.polygon((top[i], top[i+1], low[i+1], low[i]), shade(s, light*f))
        draw.polygon(top, shade(s, light*1.05))

    for (x, y, z), s in sorted(cells, key=lambda item: sum(item[0])):
        k = s.split()[0]
        w = h = d = 1
        lift = 0
        if k == "snow":
            h = int(state(s)["Properties"]["layers"])/8
        elif k.endswith("_carpet"):
            h = 0.09
        elif k == "campfire":
            h = 0.5
        elif k == "iron_chain":
            w = 1 if "axis=x" in s else 0.14
            h = 1 if "axis=y" in s else 0.14
            d = 1 if "axis=z" in s else 0.14
            lift = (1-h)/2
        elif k.endswith("_fence"):
            w = d = 0.31
            for offset in (0.35, 0.76):
                cuboid(x+0.42, y+offset, z, 0.16, 0.18, 1, s)
        elif k.endswith("lantern") or k in ("icing_drip", "starlight_lantern_fruit"):
            w = d = 0.48
            h = 0.72
            if "hanging=true" in s or k in ("icing_drip", "starlight_lantern_fruit"):
                lift = 1-h
        elif k == "gold_crystal_cluster":
            w = h = d = 0.66
        elif k in ("frosted_fern", "frost_poinsettia"):
            w = d = 0.36
            h = 0.66
            for dx in (-0.25, 0.25):
                cuboid(x+0.41+dx, y, z+0.41, 0.18, 0.43, 0.18, k)
        elif k == "spruce_stairs":
            h = 0.5
        light = 0.96 + rng.random()*0.08
        if b.get(x, y+1, z) not in EMPTY and k in (CLOUD, "spruce_planks"):
            light *= 0.89
        cuboid(x+(1-w)/2, y+lift, z+(1-d)/2, w, h, d, s, light)
        if k.endswith("_gift_block") or k == "candy_cane_block":
            cuboid(x+0.39, y, z, 0.22, 1.01, 1, WHITE)
            cuboid(x, y, z+0.39, 1, 1.01, 0.22, WHITE if k == "candy_cane_block" else STAR)
        elif k == "campfire":
            cuboid(x+0.18, y+0.5, z+0.18, 0.64, 0.56, 0.64, "lantern", 1.2)
        elif k == "spruce_stairs":
            cuboid(x, y+0.5, z+(0.5 if "south" in s else 0), 1, 0.5, 0.5, s)
        elif k == "gold_ornament_glass":
            for i, j in ((0.5, 1), (1, 0.5)):
                px, py = project(x+i, y+0.50, z+j)
                r = scale*0.13
                draw.ellipse((px-r, py-r, px+r, py+r), "#ffefaf")
        elif k in (LIGHTS, BOUGHS):
            for i, j in ((0.5, 1), (1, 0.5)):
                px, py = project(x+i, y+0.48, z+j)
                r = scale*0.075
                hue = "#fff5a2" if k == LIGHTS else rng.choice(("#fc4566", "#5adbee", "#ffbc42"))
                draw.ellipse((px-r, py-r, px+r, py+r), hue)
    return image


def previews_for(pieces, combined, folder):
    # Six cottages, four landmarks, four kit pieces and a double-width bridge study.
    sheet = Image.new("RGB", (2030, 2150), INK)
    pen = ImageDraw.Draw(sheet)
    pen.text((40, 24), "THE FROSTBOUND JOURNEY     /     SANTA'S CLOUD REALM", AMBER, font(30))
    pen.text((1990, 41), "14 TEMPLATES     /     XYZ", IVORY, font(23), anchor="rm")
    order = [*pieces[:6], pieces[10], pieces[13], *pieces[6:10], *pieces[11:13], combined]
    for index, b in enumerate(order):
        view = isometric(b)
        x, y = 30+495*(index % 4), 92+510*(index//4)
        width = 975 if b == combined else 480
        thumb = view.copy()
        thumb.thumbnail((width, 418), Image.Resampling.LANCZOS)
        sheet.paste(thumb, (x+(width-thumb.width)//2, y+(418-thumb.height)//2))
        pen.text((x+12, y+425), title(b), IVORY, font(24))
        pen.text((x+12, y+459), b.name, "#9bcee4", font(17))
        dims = " x ".join(map(str, b.size))
        pen.text((x+width-12, y+459), dims, AMBER, font(17), anchor="ra")
        pen.line((x+10, y+495, x+width-10, y+495), "#426482", 2)
        framed = Image.new("RGB", (view.width, view.height+134), INK)
        framed.paste(view, (0, 134))
        draw = ImageDraw.Draw(framed)
        draw.text((48, 25), "THE FROSTBOUND JOURNEY    /    CLOUD REALM", AMBER, font(20))
        draw.text((46, 57), title(b), IVORY, font(45))
        draw.text((view.width-48, 82), f"{b.name}     /     {dims}", "#9bcee4", font(23), anchor="rm")
        framed.save(folder / ("bridge_chain.png" if b == combined else b.name+"_isometric.png"))
    sheet.save(folder / "contact_sheet.png")


def main():
    kit = [bridge(name) for name in BRIDGES]
    pieces = [cottage(i) for i in range(6)] + kit + [arch(), lamp(False), lamp(True), grove()]
    builds = [(b, *b.encode()) for b in pieces]
    for a in kit:
        for b in kit:
            chain((a, b))
    print("PASS all 16 ordered bridge joins, stairs, headroom and rails")
    combined = chain([*kit, kit[2], kit[0]])
    OUT.mkdir(parents=True, exist_ok=True)
    previews = HERE / "previews"
    previews.mkdir(exist_ok=True)
    previews_for(pieces, combined, previews)
    manifest = []
    for b, row, data in builds:
        manifest.append(row)
        (OUT / (b.name+".nbt")).write_bytes(data)
        print(b.name, b.size, len(b.cells), "cells,", len(b.markers), "markers,",
              len(data), "bytes - PASS registry, dimensions, markers, supports, routes, NBT")
    (HERE / "manifest.json").write_text(json.dumps(manifest, indent=2)+"\n", encoding="utf-8",
                                        newline="\n")


if __name__ == "__main__":
    try:
        main()
    except Exception as error:
        print("FAIL", error)
        raise

