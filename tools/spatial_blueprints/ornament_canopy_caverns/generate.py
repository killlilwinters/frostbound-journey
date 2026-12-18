"""Regenerate the 15 ornament, canopy and cavern templates with Python 3.13 -I."""
import gzip
import json
import math
import random
import struct
from pathlib import Path

HERE = Path(__file__).resolve().parent
OUT = HERE.parents[2] / "src/main/resources/data/frostbound/structure" / HERE.name
REGISTRY = json.loads((HERE.parent / "block_registry_26_4_1.json").read_text())["blocks"]
# The model-derived registry omits these two runtime properties (see its _note).
REGISTRY["minecraft:chest"].setdefault("facing", ["north", "south", "east", "west"])
REGISTRY["minecraft:spruce_leaves"].setdefault("persistent", ["true", "false"])
PEAKS = "shattered_ornament_peaks"
FOREST = "starlight_tinsel_canopy"
CAVES = "solstice_crystal_caverns"
LOOT = {"id": "minecraft:chest", "LootTable": "frostbound:chests/ornament_bauble"}
FACINGS = dict(up=(0, 1, 0), down=(0, -1, 0), north=(0, 0, -1),
               south=(0, 0, 1), west=(-1, 0, 0), east=(1, 0, 0))
LEAVES = {"spruce_leaves", "fairy_light_spruce_leaves", "ornament_spruce_leaves"}
VINES = ("gold_tinsel_vine", "silver_tinsel_vine")
FRUIT = "starlight_lantern_fruit"
DANGLING = {*VINES, FRUIT, "iron_chain", "star_lantern"}
GROUND = {"snow", "crystal_berry_bush", "aurora_moss_carpet", "chest"}
COLORS = ("ruby", "emerald", "ice", "gold")
TAU = math.tau


def crystal(color):
    return color + "_solstice_crystal_block"


def add(p, delta, sign=1):
    return tuple(a + sign*b for a, b in zip(p, delta))


def point(angle, distance):
    return round(math.cos(angle)*distance), round(math.sin(angle)*distance)


def disk(radius):
    for x in range(-int(radius), int(radius)+1):
        for z in range(-int(radius), int(radius)+1):
            if x*x + z*z <= radius*radius:
                yield x, z


def walk(a, b):
    """Face-adjacent steps on a line, with the log axis for each step."""
    p = list(a)
    steps = []
    for axis, (start, end) in enumerate(zip(a, b)):
        for i in range(abs(end-start)):
            steps.append(((i+.5)/abs(end-start), axis, 1 if end > start else -1))
    for _, axis, delta in sorted(steps):
        p[axis] += delta
        yield tuple(p), "xyz"[axis]


# Java NBT subset. All identifiers and property strings are ASCII.
TAGS = {int: 3, str: 8, list: 9, dict: 10}


def encode(value):
    if isinstance(value, int):
        return struct.pack(">i", value)
    if isinstance(value, str):
        data = value.encode("ascii")
        return struct.pack(">H", len(data)) + data
    if isinstance(value, list):
        kind = TAGS[type(value[0])] if value else 10
        return struct.pack(">Bi", kind, len(value)) + b"".join(map(encode, value))
    return b"".join(bytes([TAGS[type(v)]]) + encode(k) + encode(v)
                    for k, v in value.items()) + b"\0"


class Piece:
    """Build about x=z=0 and reserve symmetric bounds for rotation."""

    def __init__(self, name, seed, biome, offset, rarity, notes, placement="surface"):
        self.name = name
        self.rng = random.Random(seed)
        self.blocks = {}
        self.ceiling = placement == "cave_ceiling"
        self.offset = offset
        self.meta = dict(id=f"frostbound:{HERE.name}/{name}", size=None,
                         placement=placement, biome="frostbound:"+biome,
                         suggested_rarity_chunks=rarity, notes=notes)
        self.meta["ceiling_offset" if self.ceiling else "ground_offset"] = offset

    def put(self, p, block, **props):
        if block == "spruce_leaves":
            props["persistent"] = "true"
        self.blocks[p] = (block, tuple(sorted(props.items())))

    def at(self, p):
        return self.blocks.get(p, (None,))[0]

    def bud(self, p, color, facing):
        self.put(p, color+"_crystal_cluster", facing=facing, waterlogged="false")

    def snow(self, p):
        self.put(p, "snow", layers=self.rng.choice("111223"))

    def validate(self):
        # Accessories must never bridge disconnected solid masses.
        solid = {p for p, (b, _) in self.blocks.items()
                 if b not in DANGLING | GROUND | {"air"} and not b.endswith("_cluster")}
        h = self.meta["size"][1]
        layer = h-1 if self.ceiling else 0
        assert self.offset >= 3 and (0, layer, 0) in solid
        seen = {(0, layer, 0)}
        queue = list(seen)
        for p in queue:
            for delta in FACINGS.values():
                q = add(p, delta)
                if q in solid and q not in seen:
                    seen.add(q)
                    queue.append(q)
        assert seen == solid, (self.name, "detached", sorted(solid-seen)[:8])
        for p, (b, props) in self.blocks.items():
            above, below = add(p, FACINGS["up"]), add(p, FACINGS["down"])
            if b in DANGLING:
                if b in VINES or b == FRUIT:
                    assert self.at(above) in LEAVES or self.at(above) in VINES
                else:
                    assert above in seen or self.at(above) == "iron_chain"
            if b in GROUND:
                assert below in seen, (self.name, p, b)
                if b == "crystal_berry_bush":
                    assert self.at(below) in ("snow_block", "dirt")
            if b.endswith("_cluster"):
                support = add(p, FACINGS[dict(props)["facing"]], -1)
                assert support in seen and self.at(support).endswith("_crystal_block")
        if self.meta["biome"].endswith(FOREST):
            for kind in (*VINES, FRUIT):
                assert any(b == kind for b, _ in self.blocks.values())
            for (x, y, z), (b, _) in self.blocks.items():
                if b in VINES and self.at((x, y+1, z)) not in VINES:
                    length = 0
                    while self.at((x, y-length, z)) in VINES:
                        length += 1
                    assert 3 <= length <= 10

    def build(self):
        xs, ys, zs = zip(*self.blocks)
        dx, dz = max(map(abs, xs)), max(map(abs, zs))
        size = [2*dx+1, max(ys)+1, 2*dz+1]
        assert min(ys) == 0 and max(dx, dz) <= 15 and size[1] <= 48, (self.name, size)
        self.meta["size"] = size
        self.validate()
        palette, indices, blocks = [], {}, []
        # Place support blocks first, then attachments from top to bottom.
        def order(p):
            x, y, z = p
            b = self.at(p)
            return b in DANGLING | GROUND or b.endswith("_cluster"), -y, z, x

        for p in sorted(self.blocks, key=order):
            state = self.blocks[p]
            b, props = state
            if state not in indices:
                key = ("frostbound:" if "frostbound:"+b in REGISTRY else "minecraft:")+b
                schema = REGISTRY[key]
                for k, v in props:
                    assert v in schema[k], (key, k, v)
                entry = {"Name": key}
                if props:
                    entry["Properties"] = dict(props)
                indices[state] = len(palette)
                palette.append(entry)
            x, y, z = p
            block = dict(pos=[x+dx, y, z+dz], state=indices[state])
            if b == "chest":
                block["nbt"] = LOOT.copy()
            blocks.append(block)
        chests = [v for v in blocks if palette[v["state"]]["Name"] == "minecraft:chest"]
        assert len(chests) == int(self.name.startswith("geode_"))
        assert all(c["nbt"]["LootTable"] == LOOT["LootTable"] for c in chests)
        root = dict(DataVersion=5141, size=size, palette=palette, blocks=blocks, entities=[])
        data = gzip.compress(b"\x0a\0\0" + encode(root), compresslevel=9, mtime=0)
        print(f"{self.name:24} {'x'.join(map(str, size)):10} {self.offset:3} "
              f"{len(palette):6} {len(blocks):7} {len(chests):6}  PASS")
        return data



def geode(index):
    r, glass, jewel, accent, g, rarity = [
        (6, "green", "emerald", "gold", 3, 32),
        (9, "blue", "ice", "emerald", 3, 58),
        (12, "red", "ruby", "ice", 4, 96),
    ][index]
    s = Piece("geode_"+glass, 112+r, PEAKS, g, rarity,
              f"{2*r+1}-block {glass} bauble with a fractured south face, "
              f"{jewel} lining and one bauble chest.")
    rng = s.rng
    # The gilded equator carries a repeating chain of lozenges.
    band = r//3
    for x, z in disk(r+.4):
        for y in range(2*r+1):
            dy = y-r
            d = math.sqrt(x*x + dy*dy + z*z)
            if d > r+.4:
                continue
            p = x, y, z
            angle = math.atan2(x, z)/TAU
            u = abs((angle*(8+2*index)+.5) % 1 - .5)
            if d > r-.65:
                b = glass+"_ornament_glass"
                if abs(dy) == band or round(u*2*band)+abs(dy) == band-1:
                    b = "gold_ornament_glass"
                elif dy == 0 and u < .095:
                    b = "prism_crystal_block"
                elif abs(dy) > band+1 and u < .075:
                    b = "gold_ornament_glass"
            elif d > r-1.85 or y <= g-1:
                b = crystal(accent if (dy+round(3*u)) % 7 == 0 else jewel)
            else:
                b = "air"
            s.put(p, b)

    # Cut a skewed break with uneven teeth and a thin fissure above.
    for y in range(g, r+band+2):
        t = y-g
        width = max(0, round((r*.39)*(1-t/(r+band+1-g)))) + rng.choice([0, 0, 1])
        center = round(.32*t + math.sin(t*1.6))
        left, right = center-width, center+width
        if t < 4:
            left, right = min(-1, left), max(1, right)
        for x in range(left, right+1):
            for z in range(1, r+1):
                if s.at((x, y, z)) is not None or (abs(x) <= 1 and t < 3):
                    s.put((x, y, z), "air")
    # A level threshold over the buried rim. Leave the terrain outside it alone.
    for z in range(-1, r+1):
        for x in range(-1, 2):
            for y in range(g):
                p = x, y, z
                if s.at(p) in ("air", None):
                    s.put(p, "packed_ice" if y < g-1 else "gold_veined_ice")
            for y in range(g, g+3):
                s.put((x, y, z), "air")
    s.put((0, g-1, -1), "ornament_cap")
    s.put((0, g, -1), "chest", facing="south")

    # Fluted metal socket and a stepped eye with daylight through the center.
    top = 2*r
    collar = 2+index
    for h in range(3):
        for x, z in disk(collar+.2-(h == 2)):
            metal = "ornament_cap"
            if h == 1 and (x == 0 or z == 0) and abs(x+z) == collar:
                metal = "gold_block"
            s.put((x, top+h, z), metal)
    w = collar-1
    for h in range(2*w+2):
        a = w if 0 < h < 2*w+1 else max(1, w-1)
        for x in range(-a, a+1):
            if h in (0, 2*w+1) or abs(x) == w or (h in (1, 2*w) and abs(x) == max(1, a-1)):
                s.put((x, top+2+h, 0), "ornament_cap")
    # Hanging star at the hollow's zenith.
    y = max(y for y in range(top) if s.at((0, y, 0)) == "air")
    for i in range(index+1):
        s.put((0, y-i, 0), "iron_chain", axis="y")
    s.put((0, y-index-1, 0), "star_lantern", hanging="true")

    for (x, y, z), (b, _) in list(s.blocks.items()):
        if not b.endswith("_solstice_crystal_block") or rng.random() > .24:
            continue
        # Follow the dominant component of the inward normal.
        direction = max(FACINGS, key=lambda k: sum(a*b for a, b in
                        zip(FACINGS[k], (-x, r-y, -z))))
        q = add((x, y, z), FACINGS[direction])
        if s.at(q) == "air" and not (abs(q[0]) <= 1 and q[2] >= -1 and q[1] <= g+3):
            s.bud(q, rng.choice([jewel, jewel, accent, "gold"]), direction)
    for z in range(r+1):
        assert all(s.at((0, y, z)) == "air" for y in range(g, g+2))
    assert s.at((0, g+1, -1)) == "air"
    return s


# Base x,z, shaft height, tip displacement x,z, half-width and gem.
FANS = [
    [(0, 0, 22, 0, 0, 2.75, "ruby"), (-2, 0, 14, -7, 2, 1.85, "ruby"),
     (2, 1, 10, 4, 4, 1.4, "gold"), (1, -2, 16, 4, -4, 1.7, "ruby")],
    [(-2, 0, 17, -5, -2, 2.15, "emerald"), (1, 1, 14, 6, 3, 2, "emerald"),
     (0, -2, 12, 0, 0, 1.6, "ice"), (-1, 2, 8, -2, 4, 1.3, "emerald")],
    [(1, -1, 21, 5, -5, 2.55, "ice"), (-2, 1, 18, 0, 0, 2, "ice"),
     (0, 2, 11, 3, 6, 1.65, "ice"), (-3, -1, 8, -4, -2, 1.2, "gold"),
     (3, 0, 7, 4, 1, 1.15, "ice")],
    [(0, 0, 16, 0, 0, 2.1, "gold"), (-2, -1, 12, -6, -4, 1.6, "gold"),
     (2, -1, 13, 7, -3, 1.6, "gold"), (0, 2, 9, 0, 5, 1.5, "ruby")],
    [(-2, 0, 16, 0, 0, 2.25, "ice"), (2, 1, 12, 4, 3, 1.8, "ruby"),
     (-4, 1, 9, -4, 3, 1.45, "gold"), (2, -3, 14, 3, -4, 1.9, "emerald"),
     (0, 3, 7, -1, 4, 1.5, "emerald"), (-3, -2, 8, -3, -4, 1.3, "ruby")],
    [(-3, -1, 14, -5, -3, 2, "ruby"), (2, -1, 15, 4, -3, 2.25, "gold"),
     (0, 0, 11, 0, 0, 1.8, "emerald"), (-3, 2, 9, -3, 4, 1.4, "ice"),
     (3, 2, 8, 3, 3, 1.5, "ice"), (1, 4, 6, 0, 3, 1.15, "ruby")],
]


def spires(index):
    cave = index >= 4
    name = ("moss_"+("cascade", "arc")[index-4] if cave else "spires_"+COLORS[index])
    s = Piece(name, 510+index, CAVES if cave else PEAKS, 3,
              [19, 14, 20, 17, 12, 14][index],
              ("Mixed crystal garden on terraced aurora moss with berry pockets."
               if cave else f"Faceted {COLORS[index]} fan on snow and gold-veined ice."),
              "cave_floor" if cave else "surface")
    rng = s.rng
    radius = 9 if cave else 7
    surface = []
    for x, z in disk(radius+1):
        a = math.atan2(z, x)
        dist = math.hypot(x, z) + .66*math.sin(3*a+index) + .4*math.cos(5*a)
        if dist > radius:
            continue
        y = 2 + int(dist < radius*.72) + int(dist < radius*.39)
        surface.append((x, y, z))
        for h in range(y+1):
            if cave:
                b = "aurora_moss_block" if h >= y-1 else "deepslate"
            elif h == y and dist > 4 and rng.random() < .68:
                b = "snow_block"
            else:
                b = "gold_veined_ice" if (x+2*z-h) % 6 == 0 else "packed_ice"
            s.put((x, h, z), b)

    for x, z, height, dx, dz, width, color in FANS[index]:
        prev = x, 2, z
        for h in range(height):
            t = h/(height-1)
            cx, y, cz = x+round(dx*t), 3+h, z+round(dz*t)
            # Narrow longitudinal facets meet at a sharply bevelled point.
            w = width * min(1.15-.34*t, (1-t)*3.1)
            for u in range(-3, 4):
                for v in range(-3, 4):
                    if max(abs(u), abs(v), (abs(u)+abs(v))*.73) > w:
                        continue
                    b = crystal(color)
                    if h > 2 and (u == -int(width*.84) and v == 0) and w >= 1:
                        b = "prism_crystal_block"
                    s.put((cx+u, y, cz+v), b)
            # A lean in both axes can otherwise leave a diagonal gap at the tip.
            for p, _ in walk(prev, (cx, y, cz)):
                s.put(p, crystal(color))
            prev = cx, y, cz
        s.bud((cx, y+1, cz), color, "up")
    for p, (b, _) in list(s.blocks.items()):
        if not b.endswith("_solstice_crystal_block") or rng.random() > .08:
            continue
        direction = rng.choice(["west", "east", "north", "south", "up", "up"])
        q = add(p, FACINGS[direction])
        if s.at(q) is None:
            s.bud(q, b.split("_")[0], direction)

    rng.shuffle(surface)
    berries = []
    for x, y, z in surface:
        p = x, y+1, z
        if s.at(p) or s.at((x, y, z)).endswith("_crystal_block"):
            continue
        if cave:
            if len(berries) < 6 and all(math.hypot(x-u, z-v) >= 3 for u, v in berries):
                s.put((x, y, z), "dirt")
                s.put(p, "crystal_berry_bush")
                berries.append((x, z))
            elif rng.random() < .53:
                s.put(p, "aurora_moss_carpet")
        elif rng.random() < .76:
            if s.at((x, y, z)) == "packed_ice":
                s.put((x, y, z), "snow_block")
            s.snow(p)
    assert not cave or len(berries) == 6
    return s


def spruce(index):
    name, width, top, tiers, rarity = [
        ("spire", 2, 32, [(15, 8), (19, 7), (23, 5), (27, 3)], 8),
        ("parasol", 3, 36, [(19, 11), (23, 10), (27, 7), (31, 4)], 12),
        ("cascade", 3, 37, [(15, 7), (21, 10), (26, 9), (30, 6), (34, 4)], 15),
    ][index]
    s = Piece("tinsel_"+name, 800+index, FOREST, 3, rarity,
              f"{width}x{width} redwood trunk, {len(tiers)} drooping whorls, "
              "gold and silver strands with lantern fruit.")
    rng = s.rng
    # Long dark vertical seams interrupted by intermittent strips of pale bark.
    for x in range(2-width, 2):
        for z in range(2-width, 2):
            bark = rng.choice(["dark_oak_log", "spruce_log", "spruce_log"])
            for y in range(top-2):
                if y > top-9 and (x or z):
                    break
                if y % 5 == 0 and rng.random() < .4:
                    bark = rng.choice(["spruce_log", "dark_oak_log"])
                b = "stripped_"+bark if rng.random() < .083 else bark
                s.put((x, y, z), b, axis="y")

    for i in range(8):
        angle = TAU*i/8 + rng.uniform(-.19, .19)
        length = rng.randint(4, 6)+index//2
        end = point(angle, length)
        for (x, _, z), axis in walk((0, 0, 0), (end[0], 0, end[1])):
            t = math.hypot(x, z)/length
            ridge = 3 + round((1-t)**2 * (6+index))
            for h in range(ridge+1):
                if not s.at((x, h, z)):
                    s.put((x, h, z), "dark_oak_log" if h < ridge else "spruce_log",
                          axis=axis if h == ridge else "y")

    def tuft(p, radius):
        for x, z in disk(radius):
            dist = math.hypot(x, z)
            high = int(dist < radius*.82)
            low = -int(dist < radius*.7)
            if dist > radius*.82 and rng.random() < .18:
                low = -rng.randint(1, 2)
            for dy in range(low, high+1):
                q = add(p, (x, dy, z))
                if s.at(q) is None:
                    b = rng.choices(["spruce_leaves", "fairy_light_spruce_leaves",
                                     "ornament_spruce_leaves"], [89, 8, 3])[0]
                    s.put(q, b)

    # Offset successive whorls so the lower boughs peek through the gaps.
    for tier, (y, reach) in enumerate(tiers):
        count = 5 + reach//2
        for i in range(count):
            a = TAU*i/count + tier*2.4 + rng.uniform(-.11, .11)
            length = reach+rng.choice([-1, 0, 0, 1])
            h = y+rng.choice([-1, 0, 0, 1])
            prev = (0, h, 0)
            for step in range(1, length+1):
                t = step/length
                x, z = point(a + .12*math.sin(t*math.pi), step)
                p = (x, h + round(math.sin(t*math.pi)-2*t**3), z)
                for q, axis in walk(prev, p):
                    if s.at(q) is None or s.at(q) in LEAVES:
                        s.put(q, "spruce_log", axis=axis)
                if step >= max(2, length//3):
                    tuft(p, 1.55 + .95*math.sin(t*math.pi))
                prev = p
            tuft(add(prev, (0, -1, 0)), 1.2)
        tuft((0, y+1, 0), 2.6)
    for y in range(top-5, top+1):
        tuft((0, y, 0), .45+(top-y)*.53)

    # Choose exposed undersides. Maintain gaps between cascades and leave
    # clear space for players below the lowest lanterns.
    underside = []
    tops = {}
    for (x, y, z), (b, _) in s.blocks.items():
        if b in LEAVES:
            tops[x, z] = max(tops.get((x, z), 0), y)
            if x*x+z*z >= 12 and not s.at((x, y-1, z)):
                underside.append((x, y, z))
    rng.shuffle(underside)
    anchors = []
    for x, y, z in underside:
        if any(abs(y-h) < 7 and (x-u)**2+(z-v)**2 < 6 for u, h, v in anchors):
            continue
        room = 0
        while room < 11 and y-room > 6 and not s.at((x, y-room-1, z)):
            room += 1
        if not room:
            continue
        if room >= 4 and rng.random() < .78:
            vine = VINES[(len(anchors)+index) % 2]
            length = rng.randint(3, min(10, room-1))
            for k in range(1, length+1):
                s.put((x, y-k, z), vine)
            if rng.random() < .6:
                s.put((x, y-length-1, z), FRUIT)
        elif rng.random() < .6:
            s.put((x, y-1, z), FRUIT)
        else:
            continue
        anchors.append((x, y, z))
    for (x, z), y in tops.items():
        if not s.at((x, y+1, z)) and rng.random() < .74:
            s.snow((x, y+1, z))
    return s


def chandelier(index):
    name, height, radius, count, colors = [
        ("frost", 9, 3, 5, ["ice", "gold", "ice", "emerald"]),
        ("rose", 12, 4, 6, ["ruby", "gold", "ruby", "ice"]),
        ("aurora", 16, 6, 9, ["gold", "ice", "emerald", "ruby"]),
    ][index]
    s = Piece("chandelier_"+name, 910+index, CAVES, 3, [7, 11, 16][index],
              "Calcite and deepslate socket with tiered crystal pendants and a luminous heart.",
              "cave_ceiling")
    roof = height-3
    for x, z in disk(radius+.65):
        for y in range(roof, height):
            vein = (x+z*2+y) % 5 < 2
            s.put((x, y, z), "calcite" if vein else "deepslate")

    def drop(x, z, start, end, width, color):
        for y in range(start, end, -1):
            w = width * min(1, (y-end-1)/max(1, start-end-2)*1.6)
            for u, v in disk(w):
                block = crystal(color)
                if y == start and not (u or v):
                    block = "cryo_glowstone"
                elif y == end+2 and not (u or v):
                    block = "prism_crystal_block"
                s.put((x+u, y, z+v), block)
        s.bud((x, end, z), color, "down")

    # Scalloped fringe of short points around a longer, offset inner tier.
    for i in range(count):
        x, z = point(TAU*i/count + index*.41, radius-.3)
        drop(x, z, roof-1, roof-3-index-i%2, 1.05, colors[(i+1) % 4])
    if index:
        for i in range(4):
            x, z = point(TAU*i/4+.74, 1.9+index*.42)
            drop(x, z, roof-1, 2+i%2, 1.45, colors[(i+2) % 4])
    drop(0, 0, roof-1, 0, 1.5+index*.46, colors[0])
    for y in range(2, roof-1):
        s.put((0, y, 0), "cryo_glowstone" if y % 2 else "prism_crystal_block")
    for direction in ("east", "west", "north", "south"):
        for y in range(2, roof-1):
            q = add((0, y, 0), FACINGS[direction])
            if s.at(q) is None:
                s.bud(q, colors[1], direction)
                break
    return s


def main():
    pieces = ([geode(i) for i in range(3)] + [spires(i) for i in range(4)]
              + [spruce(i) for i in range(3)] + [chandelier(i) for i in range(3)]
              + [spires(i) for i in (4, 5)])
    print("Template                 Size       Off States  Blocks Chests  Checks")
    outputs = {s.name: s.build() for s in pieces}
    assert len(outputs) == 15
    OUT.mkdir(parents=True, exist_ok=True)
    for name, data in outputs.items():
        (OUT / (name+".nbt")).write_bytes(data)
    (HERE / "manifest.json").write_text(json.dumps([s.meta for s in pieces], indent=2)
                                        +"\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    main()
