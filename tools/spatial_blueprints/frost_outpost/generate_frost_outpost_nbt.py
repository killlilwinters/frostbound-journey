"""Frost Raider Outpost. Run with Python 3.13 -I. Coordinates are XYZ, north = -Z.

The switchback is drawn in fortress coordinates and split exactly at the skirt
seam. All interiors are explicit air, including both underground pieces.
"""
import gzip
import json
import math
import random
import struct
from collections import Counter
from functools import cache
from pathlib import Path

HERE = Path(__file__).resolve().parent
OUT = HERE.parents[2] / "src/main/resources/data/frostbound/structure/frost_outpost"
REG = json.loads((HERE.parent / "block_registry_26_4_1.json").read_text())["blocks"]
SHAFT = (17, -19, 25)
N, E, S, W = "north", "east", "south", "west"
DIR = {N: (0, -1), E: (1, 0), S: (0, 1), W: (-1, 0)}
AIR, ICE, BLUE = "air", "packed_ice", "blue_ice"
BRICK, TILE, BASE = "deepslate_bricks", "deepslate_tiles", "polished_deepslate"
CARVE, CRACK = "chiseled_deepslate", "cracked_deepslate_bricks"
PLANK, POST, XLOG, ZLOG = ("spruce_planks", "spruce_log axis=y",
                           "spruce_log axis=x", "spruce_log axis=z")
IRON, DARK, CYAN = "iron_block", "polished_blackstone", "cyan_concrete"
CHAIN, LIGHT, GRATE = "iron_chain axis=y", "soul_lantern hanging=true", "oxidized_copper_grate"
BARS_X, BARS_Z = "iron_bars west=true east=true", "iron_bars north=true south=true"
MARK = "structure_block mode=data"
SLAB = "deepslate_tile_slab type=bottom"
TABLES = {"frostbound:chests/outpost_" + t for t in ("barracks", "armory", "keep")}


def check(ok, *context):
    if not ok:
        raise ValueError(context)


def span(a, b):
    return range(a, b + 1)


@cache
def state(spec):
    name, *props = spec.split()
    name = "minecraft:" + name
    check(name in REG, "unknown block", name)
    entry = {"Name": name}
    if props:
        entry["Properties"] = dict(p.split("=") for p in props)
        for k, v in entry["Properties"].items():
            check(v in REG[name].get(k, []), "bad property", spec, REG[name])
    return entry


# Java structure NBT subset, as used by the toybox_candy generator.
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
        check(all(i == kind for i, _ in items), "mixed list")
        return 9, struct.pack(">Bi", kind, len(items)) + b"".join(b for _, b in items)
    data = bytearray()
    for k, v in value.items():
        kind, payload = tag(v)
        data.extend(bytes([kind]) + string(k) + payload)
    return 10, bytes(data) + b"\x00"


# what a bar does not hold on to, beside everything that is not a whole block by its name
OPEN = {"air","structure_block","cobweb","stone_pressure_plate","chest","barrel","snow","soul_campfire","campfire","candle","iron_door","lectern","anvil","brewing_stand","cauldron","decorated_pot","skeleton_skull"}


class Piece:
    def __init__(self, name, size, floor, offset, **notes):
        self.name, self.size, self.cells = "outpost_" + name, size, {}
        self.markers, self.loot, self.entities = [], [], {}
        self.info = dict(id="frostbound:frost_outpost/" + self.name, size=size, ground_y=floor,
                         ground_y_definition="top supporting block, feet at ground_y + 1",
                         offset_from_fortress=offset, markers=self.markers, loot=self.loot, **notes)
        self.rng = random.Random(5141)

    def put(self, x, y, z, s):
        check(0 <= x < self.size[0] and 0 <= y < self.size[1] and 0 <= z < self.size[2],
              self.name, "bounds", x, y, z, s)
        check((x, y, z) not in self.entities, self.name, "entity overwritten", x, y, z)
        state(s)
        self.cells[x, y, z] = s

    def get(self, x, y, z):
        return self.cells.get((x, y, z))

    def box(self, x1, y1, z1, x2, y2, z2, s):
        check(x1 <= x2 and y1 <= y2 and z1 <= z2, "inverted box", x1,y1,z1,x2,y2,z2)
        for x in span(x1, x2):
            for z in span(z1, z2):
                for y in span(y1, y2):
                    self.put(x, y, z, s)

    def mark(self, x, y, z, name, facing):
        check(facing in DIR and self.get(x,y,z) == AIR, "marker collision", name, x,y,z,self.get(x,y,z))
        self.put(x,y,z,MARK)
        self.entities[x,y,z] = dict(id="minecraft:structure_block", mode="DATA", metadata=name)
        self.markers.append(dict(name=name, pos=[x,y,z], facing=facing))

    def barrel(self, x, y, z, table, facing):
        table = "frostbound:chests/outpost_" + table
        check(table in TABLES and self.get(x,y,z) == AIR, "barrel", x,y,z,table)
        self.put(x,y,z,"barrel facing=" + facing)
        self.entities[x,y,z] = dict(id="minecraft:barrel", LootTable=table)
        self.loot.append(dict(pos=[x,y,z], facing=facing, LootTable=table))

    def lamp(self, x, y, z, length):
        for i in range(1, length + 1):
            self.put(x,y-i,z,CHAIN)
        self.put(x,y-length-1,z,LIGHT)

    def join_bars(self):
        """The template keeps the arms of its bars, and nothing looks at them again when it is placed. So they reach for what is really beside them, and never into a gap."""
        def holds(s):
            return s is not None and s.split()[0].split(":")[-1] not in OPEN and not any(k in s for k in ("torch","lantern","stairs","slab","fence","ladder","chain","trapdoor","carpet"))
        for (x,y,z),s in list(self.cells.items()):
            if s.startswith("iron_bars"):
                arms = [d for d,(dx,dz) in DIR.items() if holds(self.get(x+dx,y,z+dz))]
                self.cells[x,y,z] = " ".join(["iron_bars",*(d+"=true" for d in sorted(arms))])

    def encode(self):
        self.join_bars()
        palette = sorted(set(self.cells.values()))
        indices = {s:i for i,s in enumerate(palette)}
        blocks = []
        for p in sorted(self.cells, key=lambda p: (p[1], p[0], p[2])):
            block = dict(pos=list(p), state=indices[self.cells[p]])
            if p in self.entities:
                block["nbt"] = self.entities[p]
            blocks.append(block)
        root = dict(DataVersion=5141, size=list(self.size), palette=list(map(state, palette)),
                    blocks=blocks, entities=[])
        self.info.update(loot_tables=sorted({l["LootTable"] for l in self.loot}),
                         blocks=len(blocks), palette_size=len(palette))
        return gzip.compress(b"\x0a\x00\x00" + tag(root)[1], mtime=0)


def spike(b, x, y, z, h, dx=0, dz=0):
    """Swept blue root and overlapping packed-ice tip."""
    b.box(x,y,z,x,y+h-1,z,BLUE if h <= 2 else ICE)
    b.put(x,y,z,BLUE)
    if (dx or dz) and h >= 3:
        if dx and dz:
            b.put(x+dx,y+h-2,z,ICE)
        b.box(x+dx,y+h-2,z+dz,x+dx,y+h,z+dz,ICE)


def standard(b, x, y, z, facing):
    # Long split-tail cloth behind the future skull-and-snowflake banner.
    dx,dz = DIR[facing]
    for u in (-1,0,1):
        for v in range(5 if u else 4):
            s = "black_wool" if u else "cyan_wool"
            b.put(x+dz*u,y-v,z+dx*u,s)
    b.put(x,y+1,z,XLOG if dz else ZLOG)
    b.mark(x+dx,y,z+dz,"war_banner",facing)


def ramparts(b):
    # The outer timber poles are individually capped. An unbroken inner
    # fighting walk joins the four flared tower galleries above the gate.
    for x0,z0,dx,dz,ax,az,beam,gate in (
            (0,7,0,-1,1,0,XLOG,True), (0,45,0,1,1,0,XLOG,False),
            (2,0,-1,0,0,1,ZLOG,False), (44,0,1,0,0,1,ZLOG,False)):
        for i in span(9 if ax else 11,37):
            if gate and 18 <= i <= 28:
                continue
            x,z = x0+ax*i,z0+az*i
            post = i%4 == 1
            for j in range(4):
                xx,zz = x-dx*j,z-dz*j
                if j < 3:
                    b.box(xx,7,zz,xx,9,zz,BRICK)
                    b.box(xx,10,zz,xx,13,zz,POST if post or not j else PLANK)
                elif post:
                    b.put(xx,13,zz,beam)
                b.put(xx,14,zz,beam if not j else PLANK)
            b.put(x,12,z,beam)
            b.put(x,15,z,TILE if post else SLAB)
            if post:
                b.box(x+dx,7,z+dz,x+dx,14,z+dz,POST)
                b.put(x+dx,11,z+dz,CARVE)
                spike(b,x,16,z,b.rng.randint(3,5),dx,dz)
            elif i%2:
                spike(b,x,16,z,b.rng.randint(1,3))
            if i%8 == 3:
                b.put(x+dx,14,z+dz,beam)
                b.lamp(x+dx,14,z+dz,2)
    # Counterweighted bridge over a split frozen moat.
    for x in span(10,36):
        for z in range(7):
            if abs(x-23) > 2:
                b.box(x,4,z,x,6,z,AIR)
                b.put(x,3,z,BLUE if (x+z)%5 else ICE)
                if abs(x-23) >= 5 and z in (2,4) and x%3 == 0:
                    spike(b,x,4,z,b.rng.randint(2,4))
            else:
                b.put(x,6,z,ZLOG if abs(x-23)==2 else PLANK)
                b.box(x,4,z,x,5,z,AIR)
                if z in (0,5):
                    b.put(x,5,z,XLOG)
    for d in (-1,1):
        x=23+d*2
        b.box(x,7,0,x,7,5,BARS_Z)
        for z in (0,5):
            b.box(x,7,z,x,8,z,POST)
            b.put(x,9,z,"soul_lantern")
        for z in range(1,6):
            b.box(x,7+z,z,x,8+z,z,CHAIN)
        x = 23+d*4
        b.box(x-1,7,6,x+1,14,10,BRICK)
        b.box(x,7,5,x,15,5,POST)
        b.put(x,13,5,CARVE)
        for j in (-1,1):
            b.box(x+j,7,5,x+j,10,5,BASE)
            spike(b,x+j,11,5,3)
        b.put(x,15,6,CARVE)
        spike(b,x,16,6,5,d,0)
        standard(b,x,14,4,N)
        b.put(x,15,11,ZLOG)
        b.lamp(x,15,11,3)
    b.box(18,13,6,28,14,10,TILE)
    b.box(18,14,7,28,14,9,PLANK)
    b.box(19,13,5,27,13,5,XLOG)
    for x in span(21,25):
        b.put(x,12,6,BARS_X)
        if x%2:
            b.put(x,11,6,"iron_bars")
        b.put(x,15,6,CARVE if x%2 else SLAB)
    for x in (21,25):
        b.box(x,7,6,x,11,10,POST)
    b.put(23,14,5,"soul_lantern")
    b.mark(23,15,8,"spawn_frost_pillager",N)


def tower(b,cx,cz):
    # Octagonal bases, timber arrow galleries, corbels and open siege decks.
    east = cx > 23
    front = cz < 23
    sx,sz = (1 if east else -1), (-1 if front else 1)
    for u in span(-5,5):
        for v in span(-5,5):
            x,z = cx+u,cz+v
            a,c = sorted((abs(u),abs(v)))
            if a+c > 8:
                continue
            if c <= 4 and a+c <= 6:
                edge = c == 4 or a+c == 6
                b.box(x,7,z,x,22,z,AIR)
                if edge:
                    post = a == 2 or a+c == 6
                    b.box(x,7,z,x,13,z,BRICK)
                    b.box(x,15,z,x,22,z,POST if post else PLANK)
                    if a == 0:
                        for y in (10,17):
                            b.box(x,y,z,x,y+2,z,BARS_X if u == 0 else BARS_Z)
                    if post:
                        for y in (9,13,20):
                            b.put(x,y,z,CARVE)
                    b.put(x,21,z,XLOG if abs(v)==4 else ZLOG)
                b.put(x,14,z,BASE if edge else PLANK)
            if c == 5 or a+c >= 7:
                if a == 2:
                    b.box(x,20,z,x,22,z,POST)
                b.put(x,22,z,TILE)
                b.put(x,23,z,BASE)
                b.put(x,24,z,SLAB if a%2 else BRICK)
            else:
                b.put(x,23,z,PLANK if a+c > 2 else DARK)
    # All openings face the courtyard or another wall walk.
    for y in (7,15):
        z = cz-4*sz
        center = cx+sx if y==15 else cx-sx
        b.box(center-1,y,z,center+1,y+3,z,AIR)
    x = cx-4*sx
    start = cz+1
    b.box(x,15,start,x,18,start+2,AIR)
    b.box(x,14,start,x,14,start+2,PLANK)
    # Leave the far wall intact on the return corners.
    b.box(x,7,cz-2,x,10,cz+2,BRICK)
    b.box(x+sx,15,start,x+sx,18,start+2,AIR)
    b.box(x+sx,14,start,x+sx,14,start+2,PLANK)
    x = cx+3*sx
    b.box(cx+4*sx,7,cz,cx+4*sx,23,cz,POST)
    b.box(x,7,cz,x,23,cz,"ladder facing=" + (W if east else E))
    for dx,dz in DIR.values():
        x,z = cx+dx*5,cz+dz*5
        for d in (-1,1):
            xx,zz=x+dz*2*d,z+dx*2*d
            spike(b,xx,25,zz,4 if d > 0 else 3)
            b.lamp(xx,21,zz,1)
        b.put(x,24,z,SLAB)
    for u in (-1,1):
        for v in (-1,1):
            x,z = cx+3*u,cz+3*v
            b.box(x,21,z,x,25,z,POST)
            b.put(x,24,z,CARVE)
            spike(b,x,26,z,5,u,v)
            b.put(cx+4*u,24,cz+4*v,ICE)
            b.put(cx+4*u,25,cz+4*v,BLUE)
    for y in (14,23):
        b.lamp(cx-2*sx,y,cz+2*sz,2)
    standard(b,cx,21,cz+5*sz,N if front else S)
    b.mark(cx,24,cz,"ice_ballista",N if front else S)
    b.mark(cx-2*sx,24,cz-2*sz,"spawn_frost_pillager",S if front else N)


def keep(b):
    # Great hall, sleeping loft and armoury. Paired stair flights climb
    # along opposite side walls so defenders can circulate around the void.
    b.box(14,6,25,32,25,41,BRICK)
    b.box(15,7,26,31,25,40,AIR)
    for y in (6,13,20,26):
        b.box(14,y,25,32,y,41,PLANK)
        for x in (14,32):
            b.box(x,y,25,x,y,41,ZLOG)
        for z in (25,41):
            b.box(14,y,z,32,y,z,XLOG)
    for x in (14,18,20,26,28,32):
        for z in (25,41):
            b.box(x,7,z,x,26,z,POST)
            for y in (7,12,19,25):
                b.put(x,y,z,CARVE)
    for d in (-1,1):
        x=23+d*9
        for z in (29,33,37):
            b.box(x,7,z,x,26,z,POST)
            for y in (9,15,22):
                b.box(x,y,z-2,x,y+2,z-2,BARS_Z)
            b.box(x+d,7,z,x+d,13,z,BASE)
            spike(b,x+d,14,z,4,d,0)
        for y in (9,15,22):
            for z in (25,41):
                b.box(23+d*7,y,z,23+d*7,y+2,z,BARS_X)
        for z in (24,41):
            x=23+8*d
            b.box(x,7,z,x,23,z,POST)
            b.box(x,7,z,x,10,z,BASE)
            for y in (13,20,24):
                b.put(x,y,z,CARVE)
            spike(b,x,25,z,6,d,0)
        x=23+d*4
        b.box(x,7,24,x,21,24,BASE)
        b.box(x,7,23,x,11,23,TILE)
        spike(b,x,12,23,3)
        standard(b,x,20,23,N)
        b.put(23+d*6,20,24,ZLOG)
        b.lamp(23+d*6,20,24,5)
        for y in (13,20,26):
            b.lamp(23+d*3,y,28,1)
            b.lamp(23+d*3,y,38,1)
    b.box(21,7,25,25,11,25,AIR)
    b.box(20,12,24,26,12,24,XLOG)
    b.box(21,14,25,25,17,25,AIR)
    b.box(20,13,22,26,13,24,ZLOG)
    for x in (20,26):
        b.box(x,13,22,x,15,22,POST)
        b.put(x,16,22,"soul_lantern")
    b.box(21,14,22,25,14,22,"spruce_fence west=true east=true")
    b.mark(23,14,23,"spawn_frost_pillager",N)
    for x,y,d in ((15,6,1),(29,13,-1)):
        for i in range(7):
            z=33+d*(i-3)
            b.box(x,y+1+i,z,x+2,y+7,z,AIR)
            b.box(x,y+1+i,z,x+2,y+1+i,z,"spruce_stairs facing=" + (S if d==1 else N))
            if i:
                b.box(x,y+i,z,x+2,y+i,z,XLOG)
    # Sleeping platforms, mess bench, armour stands reserved for rack models.
    for z in (28,38):
        for x in (16,18):
            b.put(x,14,z,"cyan_bed facing=west part=head")
            b.put(x+1,14,z,"cyan_bed facing=west part=foot")
    for x in (21,25):
        b.barrel(x,14,40,"barracks",N)
        b.barrel(x,21,40,"armory",N)
    b.box(22,14,32,24,14,34,"spruce_slab type=top")
    for x in (21,25):
        b.box(x,14,32,x,14,34,"spruce_stairs facing=" + (W if x==21 else E))
    for z in (29,33,37):
        b.mark(15,21,z,"weapon_rack",E)
    b.put(17,21,27,"smithing_table")
    b.put(19,21,27,"anvil")
    b.box(22,21,31,24,21,35,DARK)
    b.box(23,21,32,23,21,34,GRATE)
    for x in (16,30):
        b.barrel(x,7,39,"keep",N)
        b.put(x,7,27,"crafting_table")
    b.mark(27,7,31,"spawn_frost_pillager",N)
    # Steep slate gable. Snow collects on the windward ribs and the ridge
    # ends curl into horns above a bone mask with two glowing eyes.
    for u in span(-10,10):
        x = 23+u
        y = 36-abs(u)
        for z in span(23,42):
            edge = z in (23,24,41,42)
            if z in (25,41) and y > 26:
                b.box(x,26,z,x,y-1,z,PLANK if u%4 else POST)
            b.box(x,y-1,z,x,y,z,TILE if not edge else DARK)
            if abs(u) > 0:
                b.put(x,y,z,"deepslate_tile_stairs facing=" + (E if u<0 else W))
            if z in (23,29,36,42):
                b.put(x,y,z,ICE if abs(u)%4 else BLUE)
                b.put(x,y+1,z,"snow layers=2")
        if abs(u) in (0,9):
            for z in (23,42):
                spike(b,x,y+1,z,4 if not u else 6,0,-1 if z==23 else 1)
    for z in span(25,41):
        b.put(23,37,z,BASE if z%4 else ICE)
    for d in (-1,1):
        for i in range(4):
            x=23+d*(6+i)
            b.box(x,26+i,22,x,28+i,22,ICE)
        spike(b,23+9*d,31,22,4,d,0)
    mask = ("  #####  "," ####### ","#########","#..###..#","##*#.#*##"," ###.### ","  # # #  ")
    for j,line in enumerate(mask):
        for i,s in enumerate(line):
            if s!=" ":
                b.put(19+i,31-j,22,{"#":"bone_block axis=y",".":DARK,"*":"sea_lantern"}[s])
    b.box(22,27,23,24,30,24,DARK)
    b.box(17,26,22,19,26,22,ICE)
    b.box(27,26,22,29,26,22,ICE)
    for x in (17,29):
        b.put(x,26,23,ZLOG)
    b.mark(23,38,33,"squall_emitter",N)


def fortress():
    b = Piece("fortress",(47,42,48),6,(0,0,0),placement="surface",
              suggested_terrain_adaptation="beard_thin", ground_offset=6,
              shaft_offset=SHAFT, entrance=[23,7,0], reinforced_hatch=[20,6,34],
              notes="Place grade flush with snow-bearing ground. Rotate the shaft offset with the keep.")
    # Reserve the whole siege field against terrain and trees.
    b.box(0,7,0,46,41,47,AIR)
    for x in range(47):
        for z in range(48):
            radius = max(abs(x-23),abs(z-24))
            if (z<3 or z>45) and (x<2 or x>44):
                continue
            for y in range(6):
                b.put(x,y,z,b.rng.choice(("stone","deepslate","deepslate",ICE) if radius>19
                                         else ("stone","deepslate","stone","tuff")))
            s = b.rng.choice((BRICK,BASE,CRACK,"cobblestone","gravel"))
            if abs(x-23)<3:
                s = BASE if abs(x-23)<2 else TILE
            elif radius>19:
                s = ICE if b.rng.random()<0.3 else BRICK
            b.put(x,6,z,s)
    ramparts(b)
    for z in (7,41):
        for x in (5,41):
            tower(b,x,z)
    keep(b)
    # Keep the middle lane clear. Paired, staggered mantlets create flanking
    # options without shutting down the gate-to-balcony line of fire.
    for d in (-1,1):
        x = 23+d*9
        for z in (14 if d<0 else 16,21 if d<0 else 22):
            b.box(x-1,7,z,x+1,7,z,XLOG)
            for i in (-1,1):
                b.put(x+i,8,z,POST)
            b.put(x,8,z,"spruce_slab type=bottom")
            b.put(x+d,9,z,"soul_lantern")
        x = 23+d*15
        for z in (19,30):
            b.box(x-1,7,z-1,x+1,7,z+1,TILE)
            b.put(x,8,z,"soul_campfire")
            for i,j in DIR.values():
                b.put(x+i,8,z+j,"iron_bars")
        b.mark(23+d*6,7,17,"spawn_ice_walker",N)
        b.mark(23+d*12,7,25,"spawn_frost_pillager",N)
        b.mark(23+d*16,7,35,"spawn_ice_walker",N)
        b.mark(23+d*13,16,19,"squall_emitter",W if d>0 else E)
    b.mark(23,7,21,"spawn_frost_brute_gatekeeper",N)
    for x in span(5,41):
        for z in span(11,40):
            if (abs(x-23)>12 and b.rng.random()<.38 and b.get(x,7,z)==AIR
                    and b.get(x,6,z) in (BRICK,BASE,CRACK,"cobblestone","gravel")
                    and not (x in (4,5,6,40,41,42) or z in (40,41,42) or (x in (7,39) and (z<=14 or z>=34)))):
                b.put(x,7,z,"snow layers=1")
    return b


def descent(f):
    b = Piece("keep_shaft",(15,19,17),1,SHAFT,placement="underground",
              suggested_terrain_adaptation="none", vertical_drop=24,
              notes="Place directly under the skirt. The top six steps and hatch are part of the fortress.")
    b.box(0,0,0,14,18,16,BRICK)
    b.box(1,1,1,13,18,15,AIR)
    b.box(1,1,1,13,1,15,BASE)
    for x in (0,14):
        for z in (1,5,9,13,15):
            b.box(x,2,z,x,18,z,POST)
            for y in (4,10,16):
                b.put(x,y,z,CARVE)
    for y in (5,11,17):
        for z in (0,16):
            b.box(1,y,z,13,y,z,XLOG)
        for x in (0,14):
            b.box(x,y,1,x,y,15,ZLOG)
        for z in (3,10,14):
            b.put(1,y,z,"soul_wall_torch facing=east")
    for x,z in ((1,1),(2,1),(1,2),(1,15),(2,15),(9,8),(9,9)):
        b.put(x,17,z,"cobweb")
    # A central barred well keeps the descending flights visible across it.
    b.box(8,2,5,8,18,11,BARS_Z)
    for z in (5,8,11):
        b.box(8,2,z,8,18,z,POST)
        for y in (4,10,16):
            b.put(9,y,z,"soul_wall_torch facing=east")
    for z in (5,11):
        b.box(10,2,z,10,18,z,POST)
    for x in (2,12):
        b.box(x,2,15,x,18,15,POST)
    # (x,y,z) in the route denotes the upper surface block, including stairs.
    # Landing squares have the same width as the stairs at every corner.
    route = []
    def draw(x,y,z,s):
        if y>=0:
            f.put(x,y,z,s)
        else:
            b.put(x-SHAFT[0],y-SHAFT[1],z-SHAFT[2],s)

    def step(x,y,z,direction=None):
        # The high half must be flush with the previous tread or landing.
        if direction:
            y += 1
        route.append((x,y,z,direction))
        wood = direction in (E,W,S) and y<0
        s = (("spruce_stairs" if wood else "deepslate_brick_stairs") +
             " facing=" + direction) if direction else PLANK if y>-18 else BASE
        draw(x,y,z,s)
        if y>-18:
            draw(x,y-1,z,(ZLOG if direction in (E,W) else XLOG) if wood else TILE)
        for h in span(y+1,y+5):
            draw(x,h,z,AIR)

    for x in span(22,24):
        for z in span(31,36):
            step(x,36-z,z,N)
        for z in span(37,39):
            step(x,0,z)
        for z in span(26,28):
            step(x,-14,z)
        for z in span(29,32):
            step(x,14-z,z,N)
        for z in span(33,41):
            step(x,-18,z)
    for x in span(25,27):
        for z in span(37,39):
            step(x,24-x,z,W)
        for z in span(26,28):
            step(x,x-39,z,E)
    for x in span(28,30):
        for z in span(37,39):
            step(x,-3,z)
        for z in span(29,36):
            step(x,z-40,z,S)
        for z in span(26,28):
            step(x,-11,z)
    for x,z,y in ((30,39,-3),(30,26,-11),(22,26,-14),(25,39,-1)):
        for h in range(-17,y-1):
            draw(x,h,z,POST if h%5 else CARVE)
    for x in (21,25):
        f.box(x,6,30,x,6,36,TILE)
        f.box(x,7,31,x,7,36,BARS_Z)
        for z in (31,36):
            f.put(x,7,z,CARVE)
            f.put(x,8,z,"soul_lantern")
    for y in span(-17,5):
        draw(19,y,34,POST)
        draw(20,y,34,"ladder facing=east")
    f.put(20,6,34,"iron_trapdoor half=top facing=east open=false")
    f.put(19,6,34,IRON)
    f.put(19,7,34,"lever face=floor facing=east powered=false")
    for z in (33,35):
        f.put(20,6,z,CARVE)
    b.mark(6,2,16,"labyrinth_connector",S)
    return b,route


TURN = 22       # one turn of the switchback. OutpostLayout puts one or two of these on top of the shaft where the land falls away


def deeper():
    """One more turn of the same stairs, so that the labyrinth can lie deeper. It begins and ends the way the top of the shaft does."""
    b = Piece("keep_shaft_turn",(15,TURN,17),0,(SHAFT[0],-TURN,SHAFT[2]),placement="underground",
              suggested_terrain_adaptation="none", vertical_drop=TURN,
              notes="Between the skirt and keep_shaft, which then moves down by as much.")
    top = TURN-1
    b.box(0,0,0,14,top,16,BRICK)
    b.box(1,0,1,13,top,15,AIR)
    for x in (0,14):
        for z in (1,5,9,13,15):
            b.box(x,0,z,x,top,z,POST)
            for y in (4,10,16):
                b.put(x,y,z,CARVE)
    for y in (5,11,17):
        for z in (0,16):
            b.box(1,y,z,13,y,z,XLOG)
        for x in (0,14):
            b.box(x,y,1,x,y,15,ZLOG)
        for z in (3,14):
            b.put(1,y,z,"soul_wall_torch facing=east")
    b.box(8,0,5,8,top,11,BARS_Z)
    for z in (5,8,11):
        b.box(8,0,z,8,top,z,POST)
        for y in (4,10,16):
            b.put(9,y,z,"soul_wall_torch facing=east")
    for z in (5,11):
        b.box(10,0,z,10,top,z,POST)
    b.box(2,0,9,2,top,9,POST)
    b.box(3,0,9,3,top,9,"ladder facing=east")
    route = []

    def step(x,y,z,direction=None):
        y += bool(direction)
        route.append((x,y,z,direction))
        if not 0 <= y+TURN <= top:
            return                                  # the skirt or the shaft below has this one
        wood = direction in (E,W,S)
        b.put(x-SHAFT[0],y+TURN,z-SHAFT[2],(("spruce_stairs" if wood else "deepslate_brick_stairs") + " facing=" + direction) if direction else PLANK)
        if y+TURN > 0:
            b.put(x-SHAFT[0],y+TURN-1,z-SHAFT[2],(ZLOG if direction in (E,W) else XLOG) if wood else TILE)

    for x in span(25,27):
        for z in span(37,39):
            step(x,24-x,z,W)
            step(x,24-x-TURN,z,W)
        for z in span(26,28):
            step(x,x-39,z,E)
    for x in span(28,30):
        for z in span(37,39):
            step(x,-3,z)
        for z in span(29,36):
            step(x,z-40,z,S)
        for z in span(26,28):
            step(x,-11,z)
    for x in span(22,24):
        for z in span(26,28):
            step(x,-14,z)
        for z in span(29,36):
            step(x,14-z,z,N)
        for z in span(37,39):
            step(x,-TURN,z)
    for x,z,y in ((30,39,-3),(30,26,-11),(22,26,-14)):      # posts in the corners, as far down as they are in nobody's way
        for h in range(max(y-TURN+6,-TURN),y-1):
            b.put(x-SHAFT[0],h+TURN,z-SHAFT[2],POST if h%5 else CARVE)
    # Four blocks of air over every tread, across both seams as well.
    treads = {}
    for x,y,z,_ in route:
        treads.setdefault((x-SHAFT[0],z-SHAFT[2]),set()).add(y+TURN)
    for (x,z),levels in treads.items():
        for y in levels | {l-TURN for l in levels} | {l+TURN for l in levels}:
            for h in span(y+1,y+4):
                if 0 <= h <= top:
                    check(b.get(x,h,z)==AIR,"head room",x,h,z,b.get(x,h,z))
    return b


def knight(b,cx,d):
    # Mirrored sentinels. A long downward-pointing sword rests against
    # each outside pauldron. The face is recessed below a raised visor.
    z=18
    b.box(cx-2,1,z-2,cx+2,1,z+2,TILE)
    b.box(cx-1,2,z-1,cx+1,2,z+1,ICE)
    for i in (-1,1):
        x=cx+i
        b.box(x,3,z-1,x,3,z,BASE)
        b.box(x,4,z,x,5,z,BLUE)
        b.put(x,4,z-1,CARVE)
        b.box(cx+2*i,6,z,cx+2*i,7,z,IRON)
        b.box(cx+2*i,7,z-1,cx+2*i,8,z,ICE)
        b.put(cx+2*i,6,z-1,BASE)
        b.put(cx+i,10,z,ICE)
    b.box(cx-1,5,z,cx+1,8,z+1,TILE)
    b.box(cx-1,6,z-1,cx+1,7,z-1,ICE)
    b.put(cx,7,z-1,"sea_lantern")
    b.put(cx,6,z-1,CYAN)
    b.box(cx-1,8,z-1,cx+1,8,z-1,IRON)
    b.box(cx-1,9,z,cx+1,10,z,BASE)
    b.box(cx-1,9,z-1,cx+1,9,z-1,DARK)
    b.put(cx,9,z-1,"light_blue_stained_glass")
    b.box(cx-1,10,z-1,cx+1,10,z-1,IRON)
    b.put(cx,11,z,BLUE)
    for i in (-1,1):
        b.box(cx+2*i,9,z,cx+2*i,10,z,ICE)
    x=cx+2*d
    b.box(x,2,z-2,x,5,z-2,IRON)
    b.box(x-1,6,z-2,x+1,6,z-2,DARK)
    b.put(x,6,z-2,CARVE)
    b.put(x,7,z-2,CHAIN)
    b.put(x,8,z-2,BLUE)


STONE, SHOT, ROUGH = "stone_bricks", "cracked_stone_bricks", "stone"
BENCH = "crafting_table"


def vault():
    """The strongroom of concept 8: grey stone bricks with ice grown through them, a low ceiling, and the chest on two steps in the middle."""
    b = Piece("vault_chamber",(23,14,27),1,None,placement="underground",
              suggested_terrain_adaptation="none",
              notes="Variable labyrinth length. For a straight run of L intervening blocks use [12,-19,42+L].",
              chest_cells=[[10,5,21],[11,5,21],[12,5,21]], breach_direction=[0,0,1])
    rng = b.rng
    def masonry():
        return SHOT if rng.random() < .07 else ROUGH if rng.random() < .05 else STONE
    for x in span(0,22):
        for y in span(0,13):
            for z in span(0,26):
                b.put(x,y,z,masonry())
    # A short, narrow passage first, so that the room behind it opens up.
    b.box(9,2,1,13,6,6,AIR)
    for z in (2,5):
        for x in (9,13):
            b.box(x,2,z,x,6,z,STONE)
        b.box(9,6,z,13,6,z,STONE)
    b.put(11,5,2,LIGHT.replace("soul_",""))
    for x in span(10,12):
        b.put(x,2,6,"stone_brick_stairs facing=south")
    for x in (9,13):
        b.put(x,2,6,STONE)
    b.box(5,3,7,17,8,24,AIR)
    # Ice has pushed through walls, floor and ceiling in blunt, stepped patches.
    def grow(seeds, axis, at):
        for u,v,ru,rv in seeds:
            for i in span(-ru,ru):
                for j in span(-rv,rv):
                    if abs(i)/(ru+.6)+abs(j)/(rv+.6) < 1.15 and rng.random() < .93:
                        p = {"x":(at,v+j,u+i), "z":(u+i,v+j,at), "y":(u+i,at,v+j)}[axis]
                        if b.get(*p) in (STONE,SHOT,ROUGH):
                            b.put(*p,ICE)
    grow([(9,7,1,1),(14,8,2,1),(17,4,1,1),(22,6,2,2)],"x",4)
    grow([(8,4,1,2),(12,8,1,1),(16,7,2,1),(22,5,2,2)],"x",18)
    grow([(6,7,1,2),(16,7,1,2),(14,4,1,1),(8,8,1,0)],"z",25)
    grow([(7,9,1,1),(14,12,1,1),(8,15,1,1),(14,18,1,1),(9,21,1,1),(15,22,1,1)],"y",9)
    # Buttresses divide the side walls into bays. The last two are solid ice, as in the picture.
    for z in (10,15,20):
        for x,d in ((5,1),(17,-1)):
            b.box(x,3,z,x,8,z,STONE)
            b.put(x,3,z,"chiseled_stone_bricks" if z == 15 else STONE)
            b.put(x+d,8,z,"stone_brick_stairs half=top facing="+(W if d>0 else E))
    for x in (6,16):
        b.box(x,3,24,x,8,24,ICE)
    # Shallow ribs across the ceiling.
    for z in (10,15,20):
        for x in span(7,15):
            b.put(x,8,z,"stone_brick_slab type=top")
    # Floor: an ice runner to the steps, with two arms reaching round the dais.
    for z in span(7,24):
        for x in span(5,17):
            a = abs(x-11)
            arm = 13 <= z <= 19 and abs(a-(z-12)) <= 1
            if a <= (1 if z > 8 else 0) or arm or (z > 21 and a > 4 and rng.random() < .6):
                b.put(x,2,z,ICE)
    b.box(8,3,18,14,3,24,STONE)
    b.box(9,4,19,13,4,24,STONE)
    b.put(11,3,18,ICE)
    b.box(11,4,19,11,4,22,ICE)
    b.box(10,4,24,12,4,24,ICE)
    b.mark(11,5,21,"outpost_vault_chest",N)
    # Lanterns on long chains to either side of the chest, and a small one by each door bay.
    for x in (7,15):
        b.lamp(x,9,22,2)
        b.put(x,7,22,CHAIN)
        b.put(x,6,22,"lantern hanging=true")
        b.put(x,8,8,"lantern hanging=true")
    # The raiders' plunder: racks of blades, then crates and barrels under snow.
    def pile(d, cells):
        for x,y,z,s in cells:
            b.put(11+d*(x-11),y,z,s)
    for d in (-1,1):
        f = E if d < 0 else W
        for z in (12,13):
            b.mark(11+d*6,3,z,"weapon_rack",f)
        pile(d,[(17,3,16,"barrel facing="+f),(17,4,16,"barrel facing=up"),(17,5,16,"snow layers=2"),
                (17,3,17,"barrel facing=up"),(17,4,17,"snow layers=1"),(16,3,17,"barrel facing="+f),(16,4,17,"snow layers=2"),
                (17,3,18,"spruce_planks"),(17,4,18,"spruce_slab type=bottom"),(17,3,22,"barrel facing=up"),(17,4,22,"snow layers=1")])
        pile(d,[(17,3,8,"barrel facing=up"),(17,4,8,"snow layers=1"),(17,3,9,"spruce_planks")] if d < 0 else
               [(17,3,8,BENCH),(17,3,9,"barrel facing=up"),(17,4,9,"snow layers=2")])
        b.barrel(11+d*6,3,21,"armory",f)
        b.put(11+d*6,4,21,"snow layers=1")
        b.mark(11+d*4,3,17,"spawn_frost_skeleton",N)
        b.mark(11+d*4,3,23,"spawn_undead_iceman",N)
    b.put(5,8,23,"cobweb")
    b.put(17,8,11,"cobweb")
    # Behind the dais the wall is one more patch of ice. The game adds its cracks, and the way down to the mine behind them.
    for x in span(9,13):
        for y in span(4,9):
            if abs(x-11) < 2 or (y+x)%3:
                b.put(x,y,25,ICE)
    b.mark(11,5,24,"cavern_breach",S)
    b.box(10,2,0,12,5,0,AIR)
    b.box(9,2,1,13,5,1,AIR)
    b.mark(11,2,0,"labyrinth_connector",N)
    return b


def validate(f,s,v,route):
    for b, required in (
            (f,dict(ice_ballista=4,war_banner=8,squall_emitter=3,spawn_frost_pillager=9,
                    spawn_ice_walker=4,spawn_frost_brute_gatekeeper=1,weapon_rack=3)),
            (s,dict(labyrinth_connector=1)),
            (v,dict(labyrinth_connector=1,outpost_vault_chest=1,
                    cavern_breach=1,weapon_rack=4,spawn_frost_skeleton=2,spawn_undead_iceman=2))):
        check(Counter(m["name"] for m in b.markers)==required,b.name,"missing marker")
        check(len(b.entities)==len(b.markers)+len(b.loot),b.name,"entity count")
        if b != f:
            check(len(b.cells)==math.prod(b.size), b.name,"incomplete carving")
        for m in b.markers:
            x,y,z=m["pos"]
            name=m["name"]
            if name.startswith("spawn_") or name in ("ice_ballista","weapon_rack","outpost_vault_chest"):
                check(b.get(x,y-1,z) not in (AIR,None,MARK),name,"floor",x,y,z)
                check(b.get(x,y+1,z)==AIR,name,"head",x,y,z)
            if name=="labyrinth_connector":
                for i in (-1,0,1):
                    for j in range(4):
                        check(b.get(x+i,y+j,z)==(MARK if not i and not j else AIR),b.name,"connector")
            if name=="ice_ballista":
                dx,dz=DIR[m["facing"]]
                for i in range(1,6):
                    check(b.get(x+i*dx,y+1,z+i*dz)==AIR,"blocked aim",m)
        for l in b.loot:
            x,y,z=l["pos"]
            dx,dz=DIR[l["facing"]]
            check(b.get(x,y-1,z) not in (None,AIR) and b.get(x+dx,y,z+dz)==AIR,"loot access",l)
        # Detect isolated hanging details or ornaments. Markers never carry weight.
        solid = {p for p,t in b.cells.items() if t not in (AIR,MARK)}
        stack = [p for p in solid if p[1]==0]
        solid.difference_update(stack)
        while stack:
            x,y,z = stack.pop()
            for p in ((x+1,y,z),(x-1,y,z),(x,y+1,z),(x,y-1,z),(x,y,z-1),(x,y,z+1)):
                if p in solid:
                    stack.append(p)
                    solid.remove(p)
        check(not solid,b.name,"detached",len(solid),sorted(solid)[:15])
        for (x,y,z),spec in b.cells.items():
            if spec.endswith("lantern hanging=true") and b != v:
                check(b.get(x,y+1,z)==CHAIN, b.name,"lamp",x,y,z)
            if spec.startswith("ladder"):
                dx,dz=DIR[spec.split("=")[1]]
                check(b.get(x-dx,y,z-dz)==POST,b.name,"ladder",x,y,z)
        print("PASS",b.name,b.size,"registry, bounds, loot, markers, fixtures")

    # Temporarily close the bridge to detect any unintended entrance.
    seen = {(23,17)}
    todo = list(seen)
    while todo:
        x,z = todo.pop()
        check(0 < x < 46 and 0 < z < 47,"perimeter leak",x,z)
        for dx,dz in DIR.values():
            a,c = x+dx,z+dz
            if (a,c) in seen or (c==7 and 22<=a<=24):
                continue
            if f.get(a,8,c) in (AIR,MARK):
                seen.add((a,c))
                todo.append((a,c))
    for x0 in (6,40):
        for z0,dz in ((11,1),(37,-1)):
            for x in span(x0-1,x0+1):
                for y in span(7,10):
                    for j in range(4):
                        z = z0+j*dz
                        check(f.get(x,y,z) in (AIR,MARK),"tower doorway",x,y,z,f.get(x,y,z))
    for i in span(9,37):
        for j in range(3):
            for x,z in ((i,8+j),(i,42+j),(3+j,i),(41+j,i)):
                if z<11 and x in (3,4,5,41,42,43):
                    continue
                check(f.get(x,14,z) not in (AIR,None), "missing wall walk",x,z)
                for y in span(15,18):
                    check(f.get(x,y,z) in (AIR,MARK),"wall walk",x,y,z,f.get(x,y,z))
    check({l["LootTable"] for l in f.loot}==TABLES,"loot tables")
    for x in (9,10,11,12,13):
        for y in (5,6,7):
            check(v.get(x,y,21)==(MARK if (x,y)==(11,5) else AIR),"chest clearance")
    for z in range(20):
        y=1 if z<6 else 2 if z<18 else z-15
        for x in span(10,12):
            for h in span(y+1,y+3):
                lamp=(x,h,z)==(11,5,2)
                check(lamp or z==6 and h==2 or v.get(x,h,z)==(MARK if (x,h,z)==(11,2,0) else AIR),"vault path",x,h,z)
    def world(x,y,z):
        return f.get(x,y,z) if y>=0 else s.get(x-SHAFT[0],y-SHAFT[1],z-SHAFT[2])
    check(SHAFT[1]+s.size[1]==0 and SHAFT[1]+s.info["ground_y"]==6-24,"seam")
    for y in span(-17,5):
        check(world(20,y,34)=="ladder facing=east","ladder seam",y)
    for z in range(31):
        for x in span(22,24):
            route.append((x,6,z,None))
    levels = {(x,y,z):d for x,y,z,d in route}
    for x,y,z,d in route:
        if d:
            dx,dz=DIR[d]
            # The higher neighbor is flat at this Y or another stair one
            # block up. The lower neighbour must always be at Y - 1.
            check(((x+dx,y,z+dz) in levels and levels[x+dx,y,z+dz] is None)
                  or levels.get((x+dx,y+1,z+dz))==d,"high transition",x,y,z)
            check((x-dx,y-1,z-dz) in levels,"low transition",x,y,z)
        floor=world(x,y,z)
        check(floor not in (AIR,None,MARK) and (not d or floor.endswith("facing="+d)),
              "floor",x,y,z,floor)
        for h in span(y+1,y+4):
            marker=(x,h,z) in ((23,7,21),(23,-17,41))
            check(world(x,h,z)==(MARK if marker else AIR),"clearance",x,h,z,world(x,h,z))
    print("PASS perimeter sealed except drawbridge, wall walks, tower doors and stair transitions")
    print("PASS 3x4 bridge, gate, keep, switchbacks, shaft seam, connectors and vault approach")
    print("PASS 24-block descent, two-cell chest reservation and all loot tables")


def tint(rgb, factor):
    return tuple(min(255, round(channel*factor)) for channel in rgb)


def previews(f,s,v):
    from PIL import Image, ImageDraw, ImageFont
    directory=HERE / "previews"
    directory.mkdir(exist_ok=True)
    colors = {BRICK:"50596b", TILE:"333949", DARK:"292a39", BASE:"687288",
              CARVE:"798193", CRACK:"454956", "deepslate":"474953",
              ICE:"a4dcff", BLUE:"428ff2", CYAN:"108696", GRATE:"46aca8",
              "black_wool":"1d202c", "cyan_wool":"088699", "iron_block":"cad4e2",
              "bone_block":"ece8d8", "light_blue_stained_glass":"54d2fd",
              "sea_lantern":"a6fffa", "cobweb":"c4cbd8", "iron_bars":"8c9aaa",
              "iron_chain":"8593a7", "gravel":"89838d", "stone":"777988",
              "cobblestone":"828594", "barrel":"bb7840", "cyan_bed":"168195",
              "spruce_log":"573f35", PLANK:"96684a", "soul_lantern":"6cffff",
              "snow":"e3f2ff", "soul_wall_torch":"44f5ff", "soul_campfire":"40edff"}
    def font(size):
        try:
            return ImageFont.truetype("C:/Windows/Fonts/consolab.ttf",size)
        except OSError:
            return ImageFont.load_default(size=size)

    def render(name,title,subtitle,cells,ratio=1,angle=.5):
        # Orthographic projection, camera looking across the north and east
        # faces. Thin fittings are rendered separately from full blocks.
        cells={p:t for p,t in cells.items() if t not in (AIR,MARK)}
        c,sn=math.cos(math.atan(ratio)),math.sin(math.atan(ratio))
        cy=math.sqrt(1-angle**2)
        def project(x,y,z):
            return c*x+sn*z,angle*(sn*x-c*z)-cy*y
        pts=[project(*p) for p in cells]
        left,top=map(min,zip(*pts))
        right,base=map(max,zip(*pts))
        w,h=3000,2600
        scale=min((w-320)/(right-left+2),(h-460)/(base-top+2))
        def point(x,y,z):
            u,t=project(x,y,z)
            return (round(w/2+(u-(left+right)/2)*scale),
                    round(h/2+120+(t-(top+base)/2)*scale))
        image=Image.new("RGB",(w,h))
        draw=ImageDraw.Draw(image)
        for k in range(h):
            draw.line((0,k,w,k),fill=(10+k*11//h,19+k*19//h,34+k*25//h))
        draw.text((105,62),"FROSTBOUND   /   "+title,font=font(69),fill="#ecf7ff")
        draw.text((110,155),subtitle,font=font(38),fill="#84dcec")
        draw.line((110,238,w-110,238),fill="#366477",width=3)
        def shape(x,y,z,rx,ry,rz,col,opaque):
            corners=[point(x+i*rx,y+ry,z+j*rz) for i,j in ((0,0),(1,0),(1,1),(0,1))]
            a,b,c1,d=corners
            ba=point(x,y,z)
            bb=point(x+rx,y,z)
            bc=point(x+rx,y,z+rz)
            for poly,bright,neighbor in (((a,b,bb,ba),.86,(x,y,z-1)),((b,c1,bc,bb),.62,(x+1,y,z)),
                                         (corners,1.15,(x,y+1,z))):
                if opaque and neighbor in full:
                    continue
                draw.polygon(poly,fill=tint(col,bright),outline=tint(col,bright*.82))
        def solid(spec):
            return not spec.split()[0].endswith(("chain","bars","ladder","torch","lantern","slab",
                                                  "stairs","snow","fence","trapdoor","bed","lever"))
        full={p for p,t in cells.items() if solid(t)}
        for (x,y,z),spec in sorted(cells.items(),key=lambda item:sum((item[0][0],item[0][1],-item[0][2]))):
            block=spec.split()[0]
            col=colors.get(block,"80563c" if "spruce" in block or block=="ladder" else "505664")
            color=tuple(bytes.fromhex(col))
            color=tint(color,.95+((x*47+y*31+z*19)%13)/120)
            if (x,y,z) in full:
                shape(x,y,z,1,1,1,color,True)
            elif block.endswith("_stairs"):
                shape(x,y,z,1,.5,1,color,False)
                dx,dz=DIR[spec.split("facing=")[1].split()[0]]
                shape(x+max(0,dx)*.5,y+.5,z+max(0,dz)*.5,1-abs(dx)*.5,.5,1-abs(dz)*.5,color,False)
            elif block=="iron_bars" or "fence" in block or block=="ladder":
                shape(x+.4,y,z+.4,.2,1,.2,color,False)
                for i in (.2,.7):
                    if "north=true" in spec:
                        shape(x+.4,y+i,z,.2,.12,1,color,False)
                    else:
                        shape(x,y+i,z+.4,1,.12,.2,color,False)
            elif block.endswith(("chain","lantern","torch","lever")):
                width=.49 if "lantern" in block else .15
                shape(x+.5-width/2,y,z+.5-width/2,width,1,width,color,False)
            else:
                shape(x,y,z,1,.18 if block=="snow" else .5,1,color,False)
        image.resize((w//2,h//2),Image.Resampling.LANCZOS).save(directory/(name+".png"))

    render(f.name,"RAIDER OUTPOST","01    FORTRESS    /    47 x 42 x 48    /    NORTH GATE",f.cells,.62)
    render(s.name,"KEEP SHAFT","02    SWITCHBACK    /    15 x 19 x 17    /    SOUTH EXIT",
           {(x,y,z):t for (x,y,z),t in s.cells.items() if (x<14 and z>0) or y<=1},.83,.69)
    render(v.name,"GLACIAL VAULT","03    GUARDIAN HALL    /    23 x 14 x 27    /    ROOF REMOVED",
           {(x,y,z):t for (x,y,z),t in v.cells.items()
            if y<=1 or (z>=1 and x<21 and y<12 and (z>15 or y<8))},.48,.56)
    joined={(x,y,z):t for (x,y,z),t in f.cells.items() if x<=23}
    joined.update({(x+SHAFT[0],y+SHAFT[1],z+SHAFT[2]):t
                   for (x,y,z),t in s.cells.items() if x<=6 and z>0})
    render("fortress_over_shaft","EAST SECTION","04    CUT AT X = 23    /    GRADE +6    /    LABYRINTH -18",
           joined,2.8,.36)
    print("PASS four PNG previews")


def main():
    f = fortress()
    s,route = descent(f)
    v = vault()
    validate(f,s,v,route)
    pieces = [f,s,v,deeper()]
    encoded = [b.encode() for b in pieces]
    OUT.mkdir(parents=True,exist_ok=True)
    for b,data in zip(pieces,encoded):
        if b is f:
            continue    # the game grows its own castles now (RaiderCastle.java); the fortress is still drawn to check the shaft seam
        (OUT/(b.name+".nbt")).write_bytes(data)
        print(b.name,len(data),"gzip bytes",len(b.cells),"blocks",len(b.markers),"markers")
    (HERE/"manifest.json").write_text(json.dumps([b.info for b in pieces],indent=2)+"\n",
                                      encoding="utf-8",newline="\n")
    previews(f,s,v)


if __name__ == "__main__":
    try:
        main()
    except Exception as error:
        print("FAIL",error)
        raise

