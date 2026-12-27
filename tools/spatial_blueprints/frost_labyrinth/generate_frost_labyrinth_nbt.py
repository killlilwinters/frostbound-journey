"""Build the Frostbound labyrinth kit with Python 3.13 -I and Pillow.

Coordinates are XYZ. North is -Z. The six-layer section is support at 0,
feet at 1, four clear blocks, roof at 5. Always snap adjacent marker cells,
including their Y difference. The outpost templates have an extra subfloor.
"""
import gzip
import json
import math
import random
import struct
from collections import Counter, deque
from io import BytesIO
from functools import cache
from pathlib import Path

HERE = Path(__file__).resolve().parent
OUT = HERE.parents[2] / "src/main/resources/data/frostbound/structure/frost_labyrinth"
REG = json.loads((HERE.parent / "block_registry_26_4_1.json").read_text())["blocks"]
N, E, S, W = "north", "east", "south", "west"
DIR = {N: (0, -1), E: (1, 0), S: (0, 1), W: (-1, 0)}
AIR, ICE, BLUE = "air", "packed_ice", "blue_ice"
# Old grey masonry, as in concept 17. Dark tiles only frame it.
BRICK, TILE, BASE = "stone_bricks", "deepslate_tiles", "stone_bricks"
CARVE, CRACK = "chiseled_stone_bricks", "cracked_stone_bricks"
IRON, DARK = "iron_block", "polished_blackstone"
CHAIN, LIGHT, GRATE = "iron_chain axis=y", "soul_lantern hanging=true", "oxidized_copper_grate"
BARS_X, BARS_Z = "iron_bars west=true east=true", "iron_bars north=true south=true"
MARK = "structure_block mode=data"
STONE, BROKEN, MOSS = "stone_bricks", "cracked_stone_bricks", "mossy_stone_bricks"
RUNE, WEB, PLATE = "frostbound:runic_deepslate", "cobweb", "stone_pressure_plate powered=false"
STAIR = "stone_brick_stairs facing=north"
TORCH = "soul_wall_torch facing="
LAMP = "soul_lantern"
CELL, SUPPLY = ("frostbound:chests/labyrinth_" + t for t in ("cell", "supply"))
PREVIEWS = HERE / "previews"
DIRECTIONS = tuple(DIR)


def check(ok, *context):
    if not ok:
        raise ValueError(context)


def span(a, b):
    return range(a, b + 1)


@cache
def state(spec):
    name, *props = spec.split()
    if ":" not in name:
        name = "minecraft:" + name
    check(name in REG, "unknown block", name)
    entry = {"Name": name}
    if props:
        entry["Properties"] = dict(p.split("=") for p in props)
        check(len(entry["Properties"]) == len(props), "duplicate property", spec)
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
    def __init__(self, name, weight, title, size=(9,6,9), **notes):
        self.name, self.size, self.title = name, size, title
        self.cells, self.entities, self.floor = {}, {}, {}
        self.markers, self.loot, self.ports = [], [], []
        self.info = dict(id="frostbound:frost_labyrinth/" + name, size=size,
                         ground_y=0, ground_y_definition="lower support block, walking surface and feet at Y=1",
                         joint_rule="Place connector cells face-adjacent at equal world Y. A flat tile starts one block above either outpost template origin.",
                         placement="underground", connectors=self.ports, markers=self.markers,
                         loot=self.loot, suggested_pool_weight=weight, **notes)
        self.rng = random.Random("5141/" + name)
        w,h,d = size
        self.box(0,0,0,w-1,h-1,d-1,"deepslate")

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

    def mark(self, x, y, z, name, facing, **details):
        check(facing in DIR and self.get(x,y,z) == AIR, "marker collision", name, x,y,z,self.get(x,y,z))
        self.put(x,y,z,MARK)
        self.entities[x,y,z] = dict(id="minecraft:structure_block", mode="DATA", metadata=name)
        self.markers.append(dict(name=name, pos=[x,y,z], facing=facing, **details))

    def loot_box(self, x, z, table):
        # The registry has no explicit chest properties. Its default faces north.
        block = "chest" if table == CELL else "barrel"
        check(table in (CELL, SUPPLY) and self.get(x,1,z) == AIR, "loot", x,z)
        self.put(x,1,z,block if block == "chest" else "barrel facing=north")
        self.entities[x,1,z] = dict(id="minecraft:" + block, LootTable=table)
        self.loot.append(dict(pos=[x,1,z], facing=N, LootTable=table))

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

    def hall(self, x1,z1,x2,z2, level=0):
        for x in span(x1,x2):
            for z in span(z1,z2):
                self.floor[x,z] = level

    def door(self, direction, offset=4, level=0):
        w,_,d = self.size
        x,z = {N:(offset,0), S:(offset,d-1), E:(w-1,offset), W:(0,offset)}[direction]
        dx,dz = DIR[direction]
        for i in (-1,0,1):
            self.floor[x+i*dz,z+i*dx] = level
        self.ports.append(dict(pos=[x,level+1,z],facing=direction,y=level+1))

    def excavate(self):
        """Line exposed rock and carve explicit air, leaving all other terrain sealed."""
        for (x,z),y in self.floor.items():
            top = self.size[1]-1
            if self.name == "corridor_stairs_down":
                # Raise the soffit over a descending step to clear the previous tread.
                top = max(y, self.floor.get((x,z-2),y)) + 5
            self.put(x,y,z,self.rng.choice((STONE,STONE,STONE,BROKEN,MOSS)))
            self.box(x,y+1,z,x,top-1,z,AIR)
            self.put(x,top,z,self.rng.choice((STONE,STONE,BROKEN,"tuff_bricks")) if (x+z)%4 else TILE)
            for dx,dz in DIR.values():
                a,b = x+dx,z+dz
                if (a,b) in self.floor or self.get(a,y,b) is None:
                    continue
                for k in span(y,top):
                    mat = self.rng.choice((STONE,STONE,STONE,BROKEN,MOSS))
                    if k == y+1:
                        mat = self.rng.choice((STONE,MOSS,MOSS,BROKEN))
                    self.put(a,k,b,mat)
        for port in self.ports:
            x,y,z = port["pos"]
            for i in (-1,0,1):
                dx,dz = DIR[port["facing"]]
                a,b = x+i*dz,z+i*dx
                self.put(a,y-1,b,BASE)
                self.box(a,y+4,b,a,self.size[1]-1,b,TILE)
            self.mark(x,y,z,"connector",port["facing"])

    def dress(self):
        """Blue torches facing each other along the walls, and cobwebs in the corners under the roof."""
        lit, masonry = [], (STONE,BROKEN,MOSS)
        w,_,d = self.size
        for (x,z),level in sorted(self.floor.items()):
            if x in (0,w-1) or z in (0,d-1):
                continue
            for facing,(dx,dz) in DIR.items():
                wall, torch, corner = (x-dx,z-dz), (x,level+3,z), (x,level+4,z)
                if wall in self.floor or self.get(*torch)!=AIR or self.get(*corner)!=AIR:
                    continue
                spaced = all(abs(x-a)+abs(z-c)>=4 or (x-a,z-c) in ((2*dx,2*dz),(-2*dx,-2*dz)) for a,c in lit)
                if spaced and self.get(wall[0],level+3,wall[1]) in masonry:
                    self.put(*torch,TORCH+facing)
                    lit.append((x,z))
                elif self.rng.random()<.13 and self.get(x,level+5,z) not in (AIR,None):
                    self.put(*corner,WEB)

    def niche(self,x,z,y,content):
        self.put(x,y,z,BASE)
        for i,s in enumerate(content,1):
            self.put(x,y+i,z,s)


def passage(name,weight,title,ways):
    b = Piece(name,weight,title)
    for direction in ways:
        b.door(direction)
        dx,dz = DIR[direction]
        for r in range(4):
            x,z = 4+dx*r,4+dz*r
            b.hall(x-1,z-1,x+1,z+1)
    b.excavate()
    return b


def straight(variant):
    titles = {"a":"Spinner's gallery","b":"Frozen spillway","c":"The cave-in"}
    b = passage("corridor_straight_"+variant,10,titles[variant],(N,S))
    for x in (2,6):
        for z in (1,7):
            b.box(x,1,z,x,4,z,BRICK)
            b.put(x,3,z,CARVE)
    if variant == "a":
        for x,z in ((2,2),(2,3),(2,4),(6,5),(6,6)):
            b.niche(x,z,0,[BARS_Z,WEB if z%2 else BARS_Z,WEB,WEB])
            b.put(1 if x==2 else 7,2,z,ICE)
        b.niche(2,6,0,[RUNE,LAMP,AIR,WEB])
        b.niche(6,3,0,[BROKEN,MOSS,WEB,WEB])
    elif variant == "b":
        for x in span(2,6):
            for z in span(1,7):
                if 1 <= z-(x-4) <= 6:
                    b.put(x,0,z,BLUE if (x+z)%4 else ICE)
        for x,center in ((2,3),(6,5)):
            for i,h in enumerate((1,3,4,2,1)):
                z = center+i-2
                b.box(x,1,z,x,h,z,ICE)
                b.put(x,1,z,BLUE)
            b.niche(x,8-center,0,[BLUE,BARS_Z,BARS_Z,RUNE])
        b.niche(2,6,0,[ICE,LAMP,AIR,WEB])
    else:
        for z,h in enumerate((1,2,3,1,2),2):
            b.box(1,1,z,2,4,z,AIR)
            b.box(1,1,z,1,h,z,"tuff")
            b.put(1,h+1,z,WEB if h==3 else "cobblestone")
            b.put(2,1,z,"cobbled_deepslate_slab" if h==1 else BROKEN)
            if h>1:
                b.put(2,2,z,"cobbled_deepslate_slab")
            b.put(0,2,z,ICE)
        b.niche(6,3,0,[RUNE,AIR,"soul_wall_torch facing=west",WEB])
        b.niche(6,6,0,[BLUE,ICE,WEB,WEB])
    return b


def junctions():
    c = passage("corridor_corner",18,"Blind elbow",(N,E))
    t = passage("corridor_t",12,"The fork",(N,E,S))
    cross = passage("corridor_cross",6,"Compass well",(N,E,S,W))
    for b in (c,t,cross):
        for x,z in ((2,2),(2,6),(6,2),(6,6)):
            b.box(x,1,z,x,4,z,TILE)
            b.put(x,2,z,CARVE)
            b.put(x,4,z,ICE if (x+z)==8 else BRICK)
        b.put(4,0,4,RUNE)
        for d in b.ports:
            dx,dz = DIR[d["facing"]]
            b.put(4+dx,0,4+dz,BLUE)
            b.put(4+dx*2,0,4+dz*2,GRATE)
    c.niche(2,4,0,[BLUE,ICE,LAMP,WEB])
    c.niche(4,6,0,[BROKEN,BARS_X,WEB,WEB])
    for z in (3,4,5):
        t.niche(2,z,0,[BRICK,BARS_Z,BARS_Z,WEB if z==3 else BARS_Z])
        t.put(1,2,z,ICE)
    t.niche(6,1,0,[RUNE,LAMP,AIR,WEB])
    cross.niche(2,7,0,[BASE,LAMP,AIR,WEB])
    cross.niche(6,1,0,[BLUE,ICE,BARS_Z,WEB])
    cap = Piece("end_cap",1,"Blind seal",pool="terminators")
    cap.door(N)
    cap.hall(3,0,5,1)
    cap.excavate()
    for x in (3,4,5):
        cap.niche(x,2,0,[TILE,RUNE if x==4 else ICE,CARVE,TILE])
    return c,t,cross,cap


def stairs():
    b = Piece("corridor_stairs_down",4,"The sunken flight",(9,10,9),vertical_drop=4)
    b.door(N,4,4)
    b.door(S)
    for z in range(9):
        b.hall(3,z,5,z,min(4,max(0,6-z)))
    b.excavate()
    for z in range(9):
        y = b.floor[4,z]
        if 2<=z<=5:
            b.box(3,y,z,5,y,z,STAIR)
        for x in (2,6):
            b.put(x,y+1,z,BLUE if z%3 else ICE)
            b.put(x,y+4,z,TILE)
            if z in (1,6):
                b.niche(x,z,y,[BRICK,RUNE,LAMP if (x==2)==(z==6) else WEB,TILE])
    return b


def cell(variant):
    b = Piece("dead_end_cell_"+variant,2,"Jailer's remnant" if variant=="a" else "Rime lockup")
    b.door(N)
    b.hall(3,1,5,3)
    b.hall(1,3,7,7)
    b.excavate()
    for x in (1,2,6,7):
        b.box(x,1,3,x,4,3,BARS_X if x in (1,7) else BRICK)
        if x in (2,6):
            b.put(x,2,3,CARVE)
            b.put(x,4,3,RUNE)
    b.box(3,5,3,5,5,3,DARK)
    for x in span(1,7):
        b.put(x,0,4,GRATE if x%2 else TILE)
    if variant=="a":
        b.box(1,1,5,1,1,7,"spruce_slab type=bottom")
        b.box(1,2,5,1,4,5,CHAIN)
        b.box(7,2,4,7,4,4,WEB)
        b.box(6,3,7,7,4,7,WEB)
        b.put(2,1,7,LAMP)
        b.loot_box(5,7,CELL)
    else:
        for z,h in enumerate((1,3,4,2),4):
            b.box(7,1,z,7,h,z,ICE)
            b.put(7,1,z,BLUE)
            b.put(6,0,z,BLUE)
        b.box(1,1,4,1,4,4,WEB)
        b.box(1,1,5,1,4,6,BARS_Z)
        b.lamp(6,5,7,2)
        b.loot_box(3,7,CELL)
    return b


def traps():
    darts = passage("trap_corridor_darts",4,"Crossfire",(N,S))
    spikes = passage("trap_corridor_spikes",4,"Teeth beneath the ice",(N,S))
    for b in (darts,spikes):
        for x in (2,6):
            b.niche(x,4,0,[TILE,CARVE,ICE,TILE])
            for z in (1,7):
                b.put(x,2,z,CRACK)
        b.niche(2,7,0,[BRICK,LAMP,AIR,WEB])
    for x,z,d in ((2,2,E),(6,6,W)):
        darts.niche(x,z,0,[DARK,AIR,RUNE,TILE])
        darts.put(4,1,z,PLATE)
        darts.mark(x,2,z,"ice_dart_trap",d,trigger=[4,1,z])
        darts.put(8-x,2,z,GRATE)
    # Restore a full support at the embedded marker when installing the trap.
    spikes.box(3,0,4,5,0,4,GRATE)
    spikes.put(4,0,4,AIR)
    spikes.mark(4,0,4,"frost_spike_trap",N,strip=[[x,1,4] for x in (3,4,5)],
                replacement="minecraft:oxidized_copper_grate")
    spikes.box(3,1,4,5,1,4,PLATE)
    for x in (2,6):
        spikes.put(x,1,4,RUNE)
    return darts,spikes


def chamber(name,title,height,weight,ports):
    b = Piece(name,weight,title,(18,height,18))
    b.hall(1,1,16,16)
    for d in ports:
        b.door(d,4 if d in (N,W) else 13)
    b.excavate()
    for x in (2,15):
        for z in (2,15):
            b.box(x,1,z,x,height-2,z,BRICK)
            b.put(x,2,z,CARVE)
            b.put(x,height-3,z,BLUE)
            b.put(x,height-2,z,RUNE)
            b.box(x,1,z,x,1,z,TILE)
    for a in (4,13):
        for i in span(1,16):
            for x,z in ((i,a),(a,i)):
                b.put(x,0,z,GRATE if i%4==0 else BASE)
    return b


def guard_room():
    b = chamber("guard_room","Watch barracks",7,2,(N,W,S))
    # A barred armoury with a raised grille over a three-wide entrance.
    for z in span(1,10):
        if z not in (4,5,6):
            b.box(11,1,z,11,5,z,BARS_Z)
        if z in (3,7,10):
            b.box(11,1,z,11,5,z,TILE)
            b.put(11,2,z,RUNE)
    b.box(11,5,4,11,5,6,BARS_Z)
    b.box(12,1,10,16,5,10,BARS_X)
    b.box(12,1,1,16,1,1,"spruce_slab type=bottom")
    b.box(16,3,6,16,5,9,WEB)
    b.loot_box(14,9,SUPPLY)
    b.loot_box(15,9,SUPPLY)
    b.lamp(13,6,2,1)
    for x in (2,7):
        for z in (9,13):
            b.box(x,1,z,x,5,z,BRICK)
            b.put(x,2,z,ICE)
            b.put(x,4,z,CARVE)
        b.box(x,5,10,x,5,12,TILE)
    for z in (9,13):
        b.box(3,5,z,6,5,z,TILE)
    b.box(1,1,10,1,1,12,"spruce_slab type=bottom")
    b.box(1,2,12,1,4,12,CHAIN)
    b.put(1,5,12,CHAIN)
    b.put(1,5,11,WEB)
    b.lamp(6,6,14,2)
    b.lamp(8,6,2,2)
    b.box(15,1,12,16,1,14,ICE)
    b.box(16,2,13,16,4,13,BLUE)
    for x,z,name,d in ((4,5,"spawn_ice_walker",N),(9,9,"spawn_frost_skeleton",W),
                       (13,13,"spawn_ice_walker",S),(14,5,"spawn_frost_skeleton",W)):
        b.mark(x,1,z,name,d)
    return b


def hub():
    b = chamber("hub_junction","The four winds",8,5,(N,E,S,W))
    # Four bent ice lines spiral around the sunken brazier foundation.
    for x in span(1,16):
        for z in span(1,16):
            a,c = sorted((abs(2*x-17),abs(2*z-17)))
            if a+c in (8,10,12):
                b.put(x,0,z,BLUE if a+c==10 else TILE)
            if a+c==14 and a in (1,7):
                b.put(x,0,z,RUNE)
    for i in range(4):
        def rot(x,z):
            for _ in range(i):
                x,z = 17-z,x
            return x,z
        for u in range(1,7):
            x,z = rot(6,u)
            b.put(x,0,z,ICE if u%3 else GRATE)
        x,z = rot(6,6)
        b.box(x,1,z,x,6,z,TILE)
        for y,s in enumerate((BRICK,BLUE,ICE,CARVE,RUNE,BRICK),1):
            b.put(x,y,z,s)
        x,z = rot(2,11)
        b.lamp(x,7,z,3)
        for u,h in enumerate((2,4,5,3,1),7):
            x,z = rot(1,u)
            b.box(x,1,z,x,h,z,ICE)
            b.put(x,1,z,BLUE)
            if u==7:
                b.put(x,h+1,z,WEB)
    b.box(8,1,8,9,1,9,DARK)
    b.put(8,1,8,RUNE)
    b.mark(8,2,8,"soul_brazier",N)
    for x,z in ((9,8),(8,9),(9,9)):
        b.put(x,2,z,"deepslate_tile_slab type=bottom")
    return b


def warden():
    b = Piece("warden_wing",1,"The Warden's oath",(27,12,27),
              pool="objective",min_per_labyrinth=1,max_per_labyrinth=1,
              notes="Reserve one objective terminus. The lifted portcullis leaves a 3 x 4 passage.")
    b.door(N,13)
    b.hall(12,1,14,4)
    b.hall(1,5,25,25)
    b.excavate()
    # Recessed portcullis and counterweights. The bottom teeth stop above head height.
    b.box(11,1,1,15,10,2,BRICK)
    b.box(12,1,1,14,4,2,AIR)
    for x in (11,15):
        b.box(x,1,3,x,10,4,TILE)
        b.put(x,3,3,RUNE)
        b.box(x,3,5,x,9,5,CHAIN)
        b.put(x,2,5,IRON)
        b.put(x,10,5,BRICK)
    b.box(12,5,4,14,9,4,BARS_X)
    b.box(12,10,4,14,10,4,TILE)
    b.box(12,9,4,14,9,4,DARK)
    for s in (-1,1):
        for a in range(3,12):
            x = 13+s*a
            b.box(x,1,4,x,9,4,TILE)
            if a%4:
                b.box(x,2,4,x,6,4,BARS_X)
                b.box(x,2,3,x,6,3,BLUE if a%2 else ICE)
            else:
                b.put(x,3,4,RUNE)
        for z in (8,14,20):
            x = 13+s*7
            b.box(x,1,z,x,10,z,BRICK)
            for y in (1,8,9):
                b.box(x-1,y,z-1,x+1,y,z+1,TILE)
            for y in (2,7):
                for dx,dz in DIR.values():
                    b.put(x+dx,y,z+dz,CARVE)
            b.box(x-s,3,z,x-s,6,z,BLUE)
            b.put(x-s,4,z,RUNE)
            b.lamp(x-s*3,10,z,3)
            for r in range(7):
                y = 10-max(0,r-4)
                b.box(13+s*r,y,z,13+s*r,10,z,BRICK if r%2 else TILE)
            for dz,h in enumerate((3,5,7,6,4),-2):
                edge = 13+s*12
                b.box(edge,1,z+dz,edge,h,z+dz,ICE if dz else BLUE)
                b.box(edge-s,1,z+dz,edge-s,h-1,z+dz,BARS_Z)
        for z in (6,11,17,23):
            x = 13+s*10
            b.box(x,7,z,x,10,z,CHAIN)
            b.box(x+s,8,z,x+s,10,z,WEB)
        for z in span(5,24):
            b.put(13+s*3,0,z,GRATE if z%3 else RUNE)
            b.put(13+s*4,0,z,TILE)
    # Snowflake on the arena floor, interrupted by the dark central approach.
    for x in span(8,18):
        for z in span(7,18):
            a,c = abs(x-13),abs(z-13)
            if a+c==6 or (a==c and a<=3):
                b.put(x,0,z,BLUE)
            elif a==0 or c==0:
                b.put(x,0,z,ICE if (a+c)%3 else RUNE)
    b.mark(13,1,13,"labyrinth_warden_spawn",N)
    for z,y in ((18,1),(19,2)):
        b.hall(9,z,17,24,y)
        b.box(9,1,z,17,y,24,BRICK)
        b.box(10,y,z,16,y,z,"deepslate_tile_stairs facing=south")
        for x in (9,17):
            b.put(x,y+1,z,BLUE)
    for x in (9,17):
        b.box(x,3,20,x,3,24,TILE)
        b.put(x,4,21,LAMP)
        b.put(x,4,24,ICE)
    b.box(12,2,21,14,2,23,DARK)
    b.put(13,3,22,RUNE)
    b.mark(13,4,22,"vault_key_pedestal",N)
    # The key silhouette reads across the chamber from the entry throat.
    sigil = ("..###..",".##.##.",".#...#.",".##.##.","..###..","...#...","...###.","...#...","...##..")
    for row,line in enumerate(sigil):
        for col,symbol in enumerate(line):
            b.put(10+col,10-row,25,ICE if symbol=="#" else DARK)
    for x in (8,18):
        b.box(x,1,25,x,9,25,BLUE)
        b.put(x,6,25,RUNE)
    return b


def decode(data):
    """Read the outpost's structure subset and round-trip our own serialized files."""
    stream = BytesIO(gzip.decompress(data))
    def number(fmt):
        return struct.unpack(">"+fmt, stream.read(struct.calcsize(">"+fmt)))[0]
    def read(kind):
        if kind==3:
            return number("i")
        if kind==8:
            return stream.read(number("H")).decode("ascii")
        if kind==9:
            child, count = number("B"),number("i")
            return [read(child) for _ in range(count)]
        check(kind==10,"unexpected NBT tag",kind)
        obj = {}
        while (child:=number("B")):
            key = read(8)
            obj[key] = read(child)
        return obj
    check(number("B")==10 and read(8)=="","root")
    root = read(10)
    check(root["DataVersion"]==5141 and not stream.read(),"version or trailing data")
    return root


REQUIRED = {
    "guard_room":dict(spawn_frost_skeleton=2,spawn_ice_walker=2),
    "warden_wing":dict(labyrinth_warden_spawn=1,vault_key_pedestal=1),
    "hub_junction":dict(soul_brazier=1),
    "trap_corridor_darts":dict(ice_dart_trap=2),
    "trap_corridor_spikes":dict(frost_spike_trap=1),
}


def check_face(get,port,marker=MARK):
    x,y,z = port["pos"]
    dx,dz = DIR[port["facing"]]
    for i in (-1,0,1):
        a,c = x+i*dz,z+i*dx
        for j in range(4):
            expected = marker if i==0 and j==0 else AIR
            check(get(a,y+j,c)==expected,"joint obstruction",port,i,j)
        check(get(a,y-1,c) not in (None,AIR,marker),"joint support",port)


def flood(nodes,start):
    parents = {start:None}
    todo = deque([start])
    while todo:
        x,z = todo.popleft()
        for dx,dz in DIR.values():
            q = x+dx,z+dz
            if q in nodes and q not in parents and abs(nodes[x,z]-nodes[q])<=1:
                parents[q] = x,z
                todo.append(q)
    return parents


def clearance(b):
    """Erode by a 3x3 footprint before flooding. Extend through each face
    with the matching flat approach. Only removable DATA and plates are open.
    The highest support in the footprint sets the four-block headroom test.
    """
    w,h,d = b.size
    pads,targets = {},[]
    for port in b.ports:
        x,y,z = port["pos"]
        dx,dz = DIR[port["facing"]]
        targets.append((x,z))
        for i in (-1,0,1):
            pads[x+dx+i*dz,z+dz+i*dx] = y-1
    for m in b.markers:
        x,y,z = m["pos"]
        if "spawn" in m["name"]:
            targets.append((x,z))
    if b.name=="warden_wing":
        targets.append((13,20))
    if b.name.startswith("dead_end"):
        targets.append((4,5))
    if b.name=="end_cap":
        # Termination pocket is two blocks deep.
        check(all(b.get(x,y,1)==AIR for y in range(1,5) for x in (3,4,5)), "cap throat")
    routes = {}
    levels = b.floor | pads
    for (x,z),level in b.floor.items():
        square = [(a,c) for a in span(x-1,x+1) for c in span(z-1,z+1)]
        if not all(q in levels for q in square):
            continue
        peak = max(levels[q] for q in square)
        if any(levels[q]!=level for q in square) and not any(
                "stairs" in (b.get(a,levels[a,c],c) or "") for a,c in square):
            continue
        if all((a,c) in pads or (
                b.get(a,levels[a,c],c) not in (AIR,None) and
                all(b.get(a,j,c) in (AIR,MARK,PLATE) or b.get(a,j,c).startswith(TORCH) or (b.get(a,j,c)==WEB and j==levels[a,c]+4)
                    for j in span(levels[a,c]+1,peak+4))) for a,c in square):
            routes[x,z] = level
    check(targets[0] in routes,b.name,"blocked entrance")
    seen = flood(routes,targets[0])
    check(set(targets)<=seen.keys(),b.name,"unreachable",set(targets)-seen.keys())
    for item in b.loot:
        x,_,z = item["pos"]
        check(any(abs(a-x)<=1 and c==z-2 for a,c in seen),b.name,"loot approach",item)
    return {q:routes[q] for q in seen}


def validate(b,data):
    w,h,d = b.size
    root = decode(data)
    check(w%9==d%9==0 and list(b.size)==root["size"],b.name,"grid")
    check(len(root["blocks"])==len(b.cells)==w*h*d,b.name,"incomplete tile")
    for block in root["blocks"]:
        p = tuple(block["pos"])
        check(root["palette"][block["state"]]==state(b.cells[p])
              and block.get("nbt")==b.entities.get(p),b.name,"round trip",p)
    count = Counter(m["name"] for m in b.markers)
    check(count==dict(connector=len(b.ports),**REQUIRED.get(b.name,{})),b.name,count)
    check(len(b.entities)==len(b.markers)+len(b.loot),b.name,"entities")
    openings = set()
    for port in b.ports:
        x,y,z = port["pos"]
        direction = port["facing"]
        dx,dz = DIR[direction]
        check((x+dx in (-1,w) or z+dz in (-1,d)) and (x if dz else z)%9==4
              and port["y"]==y and dict(name="connector",pos=[x,y,z],facing=direction)
              in b.markers,b.name,"off-grid port",port)
        check_face(b.get,port)
        for i in (-1,0,1):
            for j in range(4):
                openings.add((x+i*dz,y+j,z+i*dx))
    for (x,y,z),s in b.cells.items():
        if x in (0,w-1) or z in (0,d-1) or y==h-1:
            check((s in (AIR,MARK))==((x,y,z) in openings),b.name,"envelope",x,y,z,s)
        if s in (LAMP,LIGHT,CHAIN):
            neighbor = b.get(x,y-1 if s==LAMP else y+1,z)
            check(neighbor not in (AIR,MARK,None,WEB),b.name,"loose fixture",x,y,z)
        if s==STAIR:
            check(b.get(x,y-1,z+1) in (STAIR,STONE,BROKEN,MOSS,TILE)
                  and b.floor[x,z-1] in (y,y+1),"stair transition",x,y,z)
    if b.name=="corridor_stairs_down":
        check([p["y"] for p in b.ports]==[5,1] and
              all(b.get(x,6-z,z)==STAIR for x in (3,4,5) for z in span(2,5)),"descent")
    for m in b.markers:
        x,y,z = m["pos"]
        name = m["name"]
        check(b.get(x,y,z)==MARK and b.entities[x,y,z]==
              dict(id="minecraft:structure_block",mode="DATA",metadata=name),b.name,"DATA",m)
        if name=="ice_dart_trap":
            dx,dz = DIR[m["facing"]]
            check(m["trigger"]==[x+2*dx,y-1,z+2*dz] and b.get(*m["trigger"])==PLATE
                  and all(b.get(x+i*dx,y,z+i*dz)==AIR for i in (1,2,3)), "dart",m)
        elif name=="frost_spike_trap":
            check(y==0 and m["strip"]==[[x+i,1,z] for i in (-1,0,1)]
                  and all(b.get(*p)==PLATE for p in m["strip"]), "spikes",m)
            state(m["replacement"])
        else:
            check(b.get(x,y-1,z) not in (AIR,None,MARK) and b.get(x,y+1,z)==AIR,"marker",m)
    for l in b.loot:
        x,y,z = l["pos"]
        check(b.get(x,y+1,z)==b.get(x,y,z-1)==AIR and
              b.entities[x,y,z]["LootTable"]==l["LootTable"],"loot",l)
    check([l["LootTable"] for l in b.loot]==([CELL] if b.name.startswith("dead_end")
          else [SUPPLY,SUPPLY] if b.name=="guard_room" else []),b.name,"loot tables")
    b.routes = clearance(b)
    print("PASS",b.name,b.size,len(data),"bytes",len(b.ports),"ports",len(b.routes),"path centers")


def build():
    pieces = [straight(v) for v in "abc"]+list(junctions())+[stairs(),cell("a"),cell("b"),
           *traps(),guard_room(),hub(),warden()]
    for piece in pieces:
        if piece.name != "end_cap":
            piece.dress()
    return pieces


def outpost(name,pos,facing):
    info = json.loads((HERE.parent/"frost_outpost/manifest.json").read_text())
    item = next(t for t in info if t["id"].endswith("/"+name))
    port = dict(name="labyrinth_connector",pos=pos,facing=facing)
    check(port in item["markers"],"outpost connector changed",name)
    root = decode((OUT.parent/"frost_outpost"/(name+".nbt")).read_bytes())
    check(root["size"]==item["size"],"outpost size",name)
    cells = {}
    for block in root["blocks"]:
        q = tuple(block["pos"])
        spec = root["palette"][block["state"]]
        cells[q] = spec["Name"].removeprefix("minecraft:")
        if q==tuple(pos):
            check(block["nbt"]["mode"]=="DATA" and block["nbt"]["metadata"]==port["name"]
                  and spec==state(MARK),"outpost DATA",name)
    check_face(lambda x,y,z:cells.get((x,y,z)),port,"structure_block")
    return item["size"],cells,port


def assembly(kit):
    # X/Z are grid cells, clockwise turns about the square, Y relative to the first tile.
    layout = [
        ("corridor_straight_a",0,0,0,0), ("hub_junction",0,1,0,0),
        ("trap_corridor_darts",-1,1,1,0), ("corridor_corner",-2,1,0,0),
        ("dead_end_cell_a",-2,0,2,0), ("corridor_cross",2,2,0,0),
        ("dead_end_cell_b",2,1,2,0), ("corridor_corner",2,3,3,0),
        ("corridor_t",1,3,0,0), ("corridor_straight_c",1,4,0,0),
        ("corridor_straight_b",3,2,1,0), ("guard_room",4,2,0,0),
        ("end_cap",4,1,2,0), ("corridor_stairs_down",5,4,0,-4),
        ("trap_corridor_spikes",5,5,0,-4), ("warden_wing",4,6,0,-4)]
    check({row[0] for row in layout}==kit.keys() and
          sum(row[0]=="warden_wing" for row in layout)==1,"sample coverage")
    joints,terrain,routes,boxes,sites = {},{},{},[],{}
    def bounds(name,x,z,w,d):
        for _,a,c,u,v in boxes:
            check(x+w<=a or a+u<=x or z+d<=c or c+v<=z,"overlap",name)
        boxes.append((name,x,z,w,d))
    for name,gx,gz,turns,y in layout:
        b = kit[name]
        w,_,d = b.size
        bounds(name,gx*9,gz*9,w,d)
        def world(x,z):
            for _ in range(turns):
                x,z = w-1-z,x
            return gx*9+x,gz*9+z
        for x in range(w):
            for z in range(d):
                level = b.floor.get((x,z),0)
                floor = b.get(x,level,z)
                if (x,z) not in b.floor or b.get(x,level+1,z) not in (AIR,MARK,PLATE):
                    floor = "rock"
                terrain[world(x,z)] = floor
        for q,level in b.routes.items():
            routes[world(*q)] = y+level
        for m in b.markers:
            x,h,z = m["pos"]
            a,c = world(x,z)
            if m["name"]=="connector":
                joints[a,h+y,c] = DIRECTIONS[(DIRECTIONS.index(m["facing"])+turns)%4]
            else:
                sites.setdefault(m["name"],[]).append((a,c))
        for l in b.loot:
            x,_,z = l["pos"]
            sites.setdefault("loot",[]).append(world(x,z))
    for name,pos,direction,x0,z0 in (("outpost_keep_shaft",[6,2,16],S,-2,-17),
                                     ("outpost_vault_chamber",[11,2,0],N,2,45)):
        (w,_,d),cells,port = outpost(name,pos,direction)
        bounds(name,x0,z0,w,d)
        for x in range(w):
            for z in range(d):
                level = 1 if direction==S else min(4,max(1,z-12))
                free = cells[x,level+1,z] in (AIR,"structure_block")
                terrain[x0+x,z0+z] = cells[x,level,z] if free else "rock"
        q = x0+pos[0],z0+pos[2]
        sites[name] = [q]
        routes[q] = 0
        joints[q[0],pos[1]-1,q[1]] = port["facing"]
    for (x,y,z),direction in joints.items():
        dx,dz = DIR[direction]
        check(joints.get((x+dx,y,z+dz))==DIRECTIONS[(DIRECTIONS.index(direction)+2)%4],
              "unpaired opening",x,y,z,direction)
        check(routes[x,z]==y-1,"threshold",x,y,z)
    start = sites["outpost_keep_shaft"][0]
    goal = sites["outpost_vault_chamber"][0]
    key = sites["vault_key_pedestal"][0]
    approach = key[0],key[1]-2
    parents = flood(routes,approach)
    check(len(routes)==len(parents),"assembly disconnected")
    def trace(p):
        path = []
        while p is not None:
            path.append(p)
            p = parents[p]
        return path
    print("PASS outpost NBT, 3 x 4 joints,",len(joints)//2,
          "mated pairs, shaft to key to vault, all pieces connected")
    return terrain,boxes,sites,trace(start),trace(goal)[::-1]


COLORS = {
    TILE:"333949", DARK:"292a39", CARVE:"798193", "tuff_bricks":"6a7076", "deepslate":"40485a", ICE:"a4dcff", BLUE:"428ff2", GRATE:"46aca8",
    IRON:"cad4e2", WEB:"d1e1ed", "iron_bars":"9bacbf", "iron_chain":"8593a7",
    "cobblestone":"828594", "barrel":"bb7840", "chest":"d79b54", "spruce_slab":"80563c",
    LAMP:"6cffff", "soul_wall_torch":"44f5ff", STONE:"858a98", BROKEN:"747889",
    MOSS:"586c66", RUNE:"197d91", "tuff":"61666a", "stone_pressure_plate":"bec2c8",
    "cobbled_deepslate_slab":"525969", "deepslate_tile_slab":"373e55",
    "deepslate_tile_stairs":"464e60", "stone_brick_stairs":"71798b"}
WHITE, PALE, AQUA, GOLD, RED = "#edf6ff","#99b4cc","#61e5ef","#ffcf74","#ff7f72"


def tint(rgb,factor):
    return tuple(min(255,round(channel*factor)) for channel in rgb)


@cache
def font(size):
    from PIL import ImageFont
    try:
        return ImageFont.truetype("C:/Windows/Fonts/consolab.ttf",size)
    except OSError:
        return ImageFont.load_default(size=size)


def page(title,subtitle,index,w=2400,h=2000):
    from PIL import Image, ImageDraw
    image = Image.new("RGB",(w,h))
    draw = ImageDraw.Draw(image)
    for k in range(h):
        draw.line((0,k,w,k),fill=(10+k*9//h,19+k*17//h,34+k*21//h))
    draw.text((92,56),"FROSTBOUND    /    LABYRINTH    +    "+index,font=font(34),fill=AQUA)
    draw.text((86,110),title.upper(),font=font(76),fill=WHITE)
    draw.text((w-92,147),subtitle,font=font(34),fill=PALE,anchor="rm")
    draw.line((92,220,w-92,220),fill="#36576c",width=3)
    return image,draw


def save(image,name):
    from PIL import Image
    path = PREVIEWS/(name+".png")
    image.resize((image.width//2,image.height//2),Image.Resampling.LANCZOS).save(path,compress_level=3)
    with Image.open(path) as png:
        png.verify()


def cutaway(b,index):
    """Look southwest through the two near walls. Clip the rock along the
    excavation rather than rendering a featureless solid square of deepslate.
    """
    w,h,d = b.size
    image,draw = page(b.title,f"{w} x {h} x {d}    /    {len(b.ports)} JOINTS",f"{index:02}")
    cut = {}
    for (x,y,z),spec in b.cells.items():
        if spec in (AIR,MARK) or y==h-1:
            continue
        if (x,z) in b.floor:
            level = b.floor[x,z]
            if b.name=="corridor_stairs_down" and y>level+4:
                continue
            if b.name=="warden_wing" and ((z<5 and y>4) or (y>=8 and z<24)):
                continue
            if b.name in ("guard_room","hub_junction") and y>4 and spec not in (CHAIN,LIGHT):
                continue
        else:
            neighbors = [(dx,dz) for dx,dz in DIR.values() if (x+dx,z+dz) in b.floor]
            if not neighbors:
                continue
            level = min(b.floor[x+u,z+v] for u,v in neighbors)
            if y>level+4 and not (b.name=="warden_wing" and z==26):
                continue
            if all(dx<0 or dz>0 for dx,dz in neighbors) and y>level:
                if spec.split()[0] not in (WEB,LAMP,"soul_wall_torch","cobbled_deepslate_slab"):
                    continue
                if spec.split()[0] in (LAMP,"cobbled_deepslate_slab") and y>level+1:
                    cut[x,y-1,z] = b.get(x,y-1,z)
        cut[x,y,z] = spec
    # Look uphill so the high landing cannot hide the stair treads.
    uphill = b.name=="corridor_stairs_down"
    if uphill:
        cut = {(x,y,d-1-z):s.replace("facing=north","facing=south")
               for (x,y,z),s in cut.items()}
    angle = .68 if w>9 else .64
    def project(x,y,z):
        return (x+z)*.7071,(x-z)*angle*.7071-y*math.sqrt(1-angle**2)
    pts = [project(x+i,y+j,z+k) for x,y,z in cut for i in (0,1)
           for j in (0,1) for k in (0,1)]
    left,top = map(min,zip(*pts))
    right,base = map(max,zip(*pts))
    scale = min(2060/(right-left),1470/(base-top))
    def point(x,y,z):
        u,v = project(x,y,z)
        return round(1200+(u-(left+right)/2)*scale),round(1040+(v-(top+base)/2)*scale)
    def box(x,y,z,rx,ry,rz,col):
        a,c,e,f = [point(x+i*rx,y+ry,z+j*rz) for i,j in ((0,0),(1,0),(1,1),(0,1))]
        r,s,t = point(x,y,z),point(x+rx,y,z),point(x+rx,y,z+rz)
        for poly,light in (((a,c,s,r),.80),((c,e,t,s),.60),((a,c,e,f),1.13)):
            draw.polygon(poly,fill=tint(col,light),outline=tint(col,light*.76),width=2)
    for (x,y,z),spec in sorted(cut.items(),key=lambda it:it[0][0]+it[0][1]-it[0][2]):
        k = spec.split()[0]
        col = tint(bytes.fromhex(COLORS[k]),.95+((x*47+y*31+z*19)%13)/120)
        def shape(a,c,e,u,v,r,color=col):
            box(x+a,y+c,z+e,u,v,r,color)
        if k.endswith("_stairs"):
            shape(0,0,0,1,.5,1)
            shape(0,.5,.5 if "south" in spec else 0,1,.5,.5)
        elif k=="iron_bars":
            for i in (.2,.75):
                if "east" in spec:
                    shape(i,0,.45,.09,1,.1)
                    shape(0,i,.45,1,.08,.1)
                else:
                    shape(.45,0,i,.1,1,.09)
                    shape(.45,i,0,.1,.08,1)
        elif k==WEB:
            center = point(x+.5,y+.5,z+.5)
            spokes = [point(x+i,y+j,z+.5) for i,j in
                      ((0,0),(.5,.1),(1,0),(1,.5),(1,1),(.5,.9),(0,1),(0,.5))]
            for q in spokes:
                draw.line([center,q],fill=col,width=max(2,round(scale*.025)))
            for f in (.42,.75):
                ring = [(round(a*f+center[0]*(1-f)),round(c*f+center[1]*(1-f))) for a,c in spokes]
                draw.line(ring+ring[:1],fill=col,width=2)
        elif k in (LAMP,"iron_chain","soul_wall_torch"):
            shape(.43,0,.43,.14,1,.14,(67,87,110))
            if k!="iron_chain":
                shape(.26,.2,.26,.48,.56,.48)
                shape(.32,.76,.32,.36,.12,.36,(45,72,93))
        elif k.endswith("_slab"):
            shape(0,0,0,1,.5,1)
        elif spec==PLATE:
            shape(.05,0,.05,.9,.08,.9)
        elif k in ("barrel","chest"):
            shape(.03,0,.03,.94,.87,.94)
            shape(.03,.52,.01,.94,.1,.97,(61,56,56))
            shape(.43,.42,0,.14,.26,.06,(249,210,130))
        else:
            shape(0,0,0,1,1,1)
            if k==RUNE:
                draw.line([point(x+u,y+1,z+v) for u,v in
                           ((.25,.5),(.5,.2),(.75,.5),(.5,.8),(.25,.5))],fill=AQUA,width=4)
            elif k==GRATE:
                for a in (.25,.5,.75):
                    for u,v,r,s in ((a,0,a,1),(0,a,1,a)):
                        draw.line([point(x+u,y+1,z+v),point(x+r,y+1,z+s)],fill="#245160",width=3)
    for m in b.markers:
        x,y,z = m["pos"]
        name = m["name"]
        color = AQUA if name=="connector" else RED if "trap" in name or "spawn" in name else GOLD
        u,v = point(x+.5,max(y,1)+.25,d-z-.5 if uphill else z+.5)
        radius = 17 if color==AQUA else 19
        draw.polygon([(u-radius,v),(u,v-radius),(u+radius,v),(u,v+radius)],
                     fill=color,outline="#0a2030",width=4)
    draw.line((92,1840,2308,1840),fill="#36576c",width=3)
    draw.text((92,1890),b.name.upper(),font=font(38),fill=WHITE)
    for x,title,color in ((1120,"JOINT",AQUA),(1450,"TRAP / SPAWN",RED),(1950,"OBJECTIVE",GOLD)):
        draw.ellipse((x,1903,x+21,1924),fill=color)
        draw.text((x+40,1890),title,font=font(34),fill=color)
    save(image,b.name)


def plan(terrain,boxes,sites,outbound,escort):
    image,draw = page("The key route","NORTH UP    /    9-BLOCK GRID","PLAN",2400,2320)
    scale = 19
    def pt(x,z):
        return round(530+scale*x),round(646+scale*z)
    def center(q):
        return pt(q[0]+.5,q[1]+.5)
    for x in range(-18,64,9):
        draw.line((pt(x,-18),pt(x,81)),fill="#1d354a",width=2)
    for z in range(-18,82,9):
        draw.line((pt(-18,z),pt(63,z)),fill="#1d354a",width=2)
    for (x,z),s in terrain.items():
        col = {"rock":"#21364b",BLUE:"#2d76a8",ICE:"#97ccef",GRATE:"#428189",
               RUNE:"#59cbd8"}.get(s,"#637b92")
        draw.rectangle((pt(x,z),pt(x+1,z+1)),fill=col)
    for name,x,z,w,d in boxes:
        draw.rectangle((pt(x,z),pt(x+w,z+d)),outline="#486079",width=2)
    for path,color in ((outbound,AQUA),(escort,GOLD)):
        # Keep both directions visible on the shared leg of the escort route.
        points = []
        for i,q in enumerate(path):
            x,z = center(q)
            a,c = path[max(0,i-1)]
            u,v = path[min(len(path)-1,i+1)]
            points.append((x-7*((v>c)-(v<c)),z+7*((u>a)-(u<a))))
        draw.line(points,fill="#142331",width=14,joint="curve")
        draw.line(points,fill=color,width=7,joint="curve")
        for i in range(5,len(points)-1,10):
            x,z = points[i]
            a,c = points[i-1]
            u,v = (x-a)*.6,(z-c)*.6
            draw.polygon([(x+u,z+v),(x-u+v,z-v-u),(x-u-v,z-v+u)],fill=color)
    for name,points in sites.items():
        color = RED if "trap" in name or "spawn" in name else GOLD if name in (
                "vault_key_pedestal","loot","outpost_vault_chamber") else AQUA
        for p in points:
            x,z = center(p)
            r = 13 if name!="loot" else 9
            draw.polygon([(x-r,z),(x,z-r),(x+r,z),(x,z+r)],fill=color,outline="#132338",width=3)
    def label(x,z,text,color=WHITE):
        draw.text(pt(x,z),text,font=font(35),fill=color,anchor="mm")
    label(4,-19.5,"KEEP SHAFT",AQUA)
    label(-13.5,-1.8,"CELL A")
    label(22.5,7.2,"CELL B")
    label(-4.5,20,"DARTS",RED)
    label(-2.5,25,"HUB")
    label(40.5,7.2,"SEAL")
    label(50,15.5,"GUARD ROOM")
    label(40,40.5,"DROP 4")
    label(40,49.5,"SPIKES",RED)
    label(13.5,74.5,"VAULT CHAMBER",GOLD)
    label(49.5,83.5,"WARDEN WING")
    draw.line((1810,315,1810,2185),fill="#36576c",width=3)
    for i,(title,lines,color) in enumerate((
            ("01  DESCEND",["Keep shaft to hub","Floor at -18"],AQUA),
            ("02  FIGHT",["Pass the guards","Descend 4 blocks","Defeat the Warden"],AQUA),
            ("03  ESCORT",["Collect the key","Return via the fork","Enter the vault"],GOLD))):
        y = 385+i*430
        draw.text((1870,y),title,font=font(43),fill=color)
        for j,line in enumerate(lines):
            draw.text((1870,y+90+56*j),line,font=font(34),fill=WHITE)
    for i,(color,title) in enumerate(((AQUA,"To the Warden"),(GOLD,"Key escort"),
                                      (RED,"Traps and spawns"))):
        y = 1760+i*86
        draw.line((1870,y,1930,y),fill=color,width=8)
        draw.text((1960,y),title,font=font(33),fill=PALE,anchor="lm")
    draw.line((1870,2110,1870+9*scale,2110),fill=WHITE,width=5)
    draw.text((1870,2140),"9 blocks",font=font(31),fill=PALE)
    save(image,"sample_layout")


def main():
    pieces = build()
    encoded = {}
    for b in pieces:
        data = b.encode()
        validate(b,data)
        encoded[b.name] = data
    kit = {b.name:b for b in pieces}
    layout = assembly(kit)
    OUT.mkdir(parents=True,exist_ok=True)
    for name,data in encoded.items():
        (OUT/(name+".nbt")).write_bytes(data)
    (HERE/"manifest.json").write_text(json.dumps([b.info for b in pieces],indent=2)+"\n",
                                       encoding="utf-8",newline="\n")
    PREVIEWS.mkdir(exist_ok=True)
    plan(*layout)
    for i,b in enumerate(pieces,1):
        cutaway(b,i)
    print("PASS",len(pieces),"NBT tiles, registry, loot, markers, 3 x 4 clearance, cutaways and plan")


if __name__ == "__main__":
    try:
        main()
    except Exception as error:
        print("FAIL",error)
        raise
