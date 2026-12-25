"""Compile the alpine and fair kits, roads, props and village registries. Python 3.13 -I."""
import gzip
import io
import json
import random
import struct
import sys
from functools import cache
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import market  # noqa: E402

DATA = HERE.parents[2] / "src/main/resources/data/frostbound"
WORLD = DATA / "worldgen"
V = "festive_village/"
A = "alpine_village/"
H = "holiday_fair/"
TREE = H + "village_square_tree"
FAIR = H + "holiday_fair_plaza"
SHOP = A + "winter_merchant_stall_house"
WORKS = A + "pyrotechnician_workshop"
STABLE = A + "reindeer_stable"
WELL = A + "village_well_cocoa"
FB = "frostbound:"
MC = "minecraft:"
EMPTY = MC + "empty"
DIR = dict(north=(0, -1), east=(1, 0), south=(0, 1), west=(-1, 0))
PIECES = {}
POOLS = {}


def save(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2) + "\n", encoding="utf8", newline="\n")


# The two source kits use only ASCII strings, ints, lists and compounds.
# Support doubles too, so a second compile accepts already populated templates.
def load_kit(path):
    f = io.BytesIO(gzip.decompress(path.read_bytes()))

    def number(fmt):
        return struct.unpack(">" + fmt, f.read(struct.calcsize(fmt)))[0]

    def read(t):
        if t == 3:
            return number("i")
        if t == 6:
            return number("d")
        if t == 8:
            return f.read(number("H")).decode("ascii")
        if t == 9:
            kind = number("B")
            return [read(kind) for _ in range(number("i"))]
        if t != 10:
            raise ValueError((path, "unexpected tag", t))
        result = {}
        while kind := number("B"):
            key = read(8)
            result[key] = read(kind)
        return result

    if f.read(3) != b"\x0a\0\0":
        raise ValueError(path)
    return read(10)


def tag(value):
    if isinstance(value, int):
        return 3, struct.pack(">i", value)
    if isinstance(value, float):
        return 6, struct.pack(">d", value)
    if isinstance(value, str):
        return 8, struct.pack(">H", len(value)) + value.encode("ascii")
    if isinstance(value, list):
        items = [tag(x) for x in value]
        kind = items[0][0] if items else 10
        if any(t != kind for t, _ in items):
            raise ValueError("mixed list")
        return 9, struct.pack(">Bi", kind, len(value)) + b"".join(b for _, b in items)
    out = bytearray()
    for key, item in value.items():
        kind, payload = tag(item)
        out.extend(bytes([kind]) + tag(key)[1] + payload)
    return 10, bytes(out) + b"\0"


class Piece:
    def __init__(self, name, size, *, road=False):
        self.name, self.size, self.road = name, size, road
        self.cells = {}
        self.entities = []
        PIECES[name] = self

    def put(self, pos, block, nbt=None, **props):
        if ":" not in block:
            block = MC + block
        self.cells[pos] = (block, tuple(sorted(props.items())), nbt)

    def link(self, pos, direction, pool=None, *, inlet=None, target=None, priority=0, final=MC+"air"):
        # Only the inlet can mate with a parent. It never grows back into it.
        ends = {"outskirts", "streets", "terminators"}
        target = target or ("street" if pool in ends else pool)
        if inlet in ends:
            inlet = "street"
        self.put(pos, "jigsaw", dict(
            id=MC+"jigsaw", joint="aligned", final_state=final,
            name=FB+V+inlet if inlet else EMPTY, target=FB+V+target if target else EMPTY,
            pool=FB+V+pool if pool else EMPTY,
            selection_priority=priority, placement_priority=priority,
        ), orientation=direction+"_up")

    def resident(self, pos):
        x, y, z = pos
        self.entities.append(dict(
            pos=[x+0.5, float(y), z+0.5], blockPos=list(pos),
            nbt=dict(id=MC+"villager", Age=0, VillagerData=dict(
                type=MC+"snow", profession=MC+"none", level=1))))

    def creature(self, pos, kind):
        x, y, z = pos
        self.entities.append(dict(pos=[x+0.5, float(y), z+0.5], blockPos=list(pos), nbt=dict(id=kind)))

    def free(self, x, y, z):
        return self.cells.get((x, y, z), ("minecraft:air",))[0] == MC+"air"

    def write(self):
        states = sorted({cell[:2] for cell in self.cells.values()})
        index = {key: i for i, key in enumerate(states)}
        palette = [dict(id=name, **({"properties": dict(props)} if props else {}))
                   for name, props in states]
        blocks = []
        for pos in sorted(self.cells, key=lambda p: (p[1], p[0], p[2])):
            cell = self.cells[pos]
            block = dict(pos=list(pos), state=index[cell[:2]])
            if cell[2]:
                block["nbt"] = cell[2]
            blocks.append(block)
        root = dict(DataVersion=5141, size=list(self.size), palette=palette,
                    blocks=blocks, entities=self.entities)
        path = DATA / "structure" / (self.name + ".nbt")
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(gzip.compress(b"\x0a\0\0" + tag(root)[1], mtime=0))


def compile_kit(row):
    name = row["id"].removeprefix(FB)
    raw = load_kit(DATA / "structure" / (name + ".nbt"))
    piece = Piece(name, raw["size"])
    put = piece.put
    for b in raw["blocks"]:
        s = raw["palette"][b["state"]]
        put(tuple(b["pos"]), s.get("id", s.get("Name")), b.get("nbt"),
            **s.get("properties", s.get("Properties", {})))

    for m in row["markers"]:
        pos = x, y, z = tuple(m["pos"])
        kind, face = m["name"], m["facing"]
        put(pos, "air")
        if kind == "street_exit":
            if name == TREE:
                pool = dict(north="fair", east="market_road", west="rocket_road", south="stable_road")[face]
                piece.link(pos, face, pool, priority=100 if pool == "fair" else 20)
            elif face == "south":
                piece.link(pos, face, inlet="fair")
            else:
                piece.link(pos, face, "promenade", priority=5)
        elif kind == "building_entrance":
            inlet = {SHOP: "merchant", WORKS: "workshop", STABLE: "stable"}.get(name, "homes")
            piece.link(pos, face, inlet=inlet)
        elif kind == "winter_villager":
            piece.resident({SHOP: (6, 2, 3), WORKS: (5, 2, 3)}.get(name, pos))
        elif kind == "fair_croupier":
            put(pos, FB+"croupier_podium", facing=face)
            piece.resident((4, 2, 15))
            piece.resident((35, 2, 16))
        elif kind in ("festive_snowman", "aurora_slot_machine"):
            put(pos, FB+kind, facing=face)
            put((x, y+1, z), "air")
        elif kind == "snowball_target":
            put(pos, FB+kind, facing=face, raised="false")
        elif kind == "gallery_bell":
            # Between shooting lanes. The inherited west end is too far from lane five.
            put((x, y-1, z), "lantern")
            put((29, 3, 9), FB+kind, facing="north")
        elif kind == "cocoa_cauldron":
            put((x, y-1, z), FB+kind)
        elif kind == "chimney_smoke":
            put((x, y-1, z), "campfire", facing="south", lit="true")
        elif kind == "reindeer_spawn":
            # No registered reindeer entity yet. Leave a little toy in each hay stall.
            put(pos, FB+"reindeer_plushie", facing="south")
        elif kind != "community_tree_star":  # already modelled below the marker
            raise ValueError((name, m))

    if name in (SHOP, WORKS):
        station = "winter_market_stall" if name == SHOP else "firework_workbench"
        put(tuple(row["workstation_pos"]), FB+station, facing="south")
        if name == WORKS:
            put((6, 2, 2), "crafting_table")  # avoid competing cartography POI
    elif name == TREE:
        put((17, 3, 4), FB+"cocoa_cauldron")  # northeast bonfire
    elif name == FAIR:
        # Two bunks against the inside walls of the staffed booths.
        for x, face, step in ((4, "west", 1), (36, "east", -1)):
            put((x, 2, 13), "red_bed", part="head", facing=face)
            put((x+step, 2, 13), "red_bed", part="foot", facing=face)
        for x, face in ((3, "east"), (37, "west")):
            for z, toy in ((23, "reindeer"), (27, "snowman")):
                put((x, 3, z), FB+toy+"_plushie", facing=face)
    elif name == WELL:
        piece.link((3, 2, 6), "south", inlet="well")
        put((3, 2, 5), FB+"cocoa_cauldron")
    elif name.startswith(A+"lamppost"):
        piece.link((1, 2, 2), "south", inlet="lights")
    if name not in (WORKS, STABLE):
        stockings(piece)


def stockings(piece):
    """One on the chimney breast above the fire, and one round the corner for whoever came second."""
    for (x, y, z), (block, props, _) in list(piece.cells.items()):
        if block != MC+"furnace":
            continue
        face = dict(props)["facing"]
        i, k = DIR[face]
        hooks = [((x+i, y+1, z+k), face)] + [((x+a, y+1, z+b), side) for side, (a, b) in DIR.items() if a*i+b*k == 0]
        for (pos, side), color in zip([h for h in hooks if h[0] in piece.cells and piece.free(*h[0])], ("red", "green")):
            piece.put(pos, FB+color+"_stocking", facing=side)


def string_lights(piece, block):
    """Lights along the eaves and up the gables, at the outer edge of whatever wooden roof looks out into the open."""
    w, h, d = piece.size
    free = lambda pos: piece.cells.get(pos, (MC+"air",))[0] in (MC+"air", FB+"icicle", FB+"icing_drip", MC+"icicle")  # noqa: E731
    roof = lambda pos: piece.cells.get(pos, ("",))[0].endswith(("_planks", "_stairs", "_slab", "_log"))  # noqa: E731
    hung = {}
    for x in range(w):
        for z in range(d):
            for y in range(3, h-1):
                if not free((x, y, z)) or not roof((x, y+1, z)) or piece.cells.get((x, y-1, z), ("",))[0] == FB+"festive_snowman":
                    continue
                if not any(not free((x+i, y, z+k)) for i in (-1, 0, 1) for k in (-1, 0, 1)):
                    continue            # nothing but a high ceiling
                sides = [side for side, (i, k) in DIR.items() if free((x+i, y+1, z+k))
                         and all(free((x+i*n, y, z+k*n)) for n in range(1, max(w, d)))]
                if sides:
                    hung[x, y, z] = {side: "true" if side in sides else "false" for side in DIR}
    for pos, sides in hung.items():
        piece.put(pos, block, **sides)
    print("lights", piece.name, len(hung))


def base(name, w, d, height, road=False):
    p = Piece(V+name, (w, height, d), road=road)
    for x in range(w):
        for z in range(d):
            if not road:
                p.put((x, 0, z), "stone_bricks")
            floor = 0 if road else 1
            p.put((x, floor, z), "snow_block")
            for y in range(floor+1, floor+4):
                p.put((x, y, z), "air")
    return p


def props():
    for name in ("snowman", "gift_pile", "bonfire", "hay", "sled"):
        p = base(name, 5, 5, 5)
        p.link((2, 2, 4), "south", inlet=name)
        put = p.put
        if name == "snowman":
            put((2, 2, 2), FB+"festive_snowman", facing="south")
            for x in (1, 3):
                put((x, 2, 1), FB+"holly_bush")
            put((3, 2, 3), FB+"ice_lantern")
        if name == "gift_pile":
            for i, (x, y, z) in enumerate(((1,2,2), (2,2,2), (3,2,2), (2,2,3), (2,3,2))):
                put((x, y, z), FB+("red", "blue", "green", "red", "gold")[i]+"_gift_block")
            put((1, 3, 2), "lantern")
        if name == "bonfire":
            for x in range(1, 4):
                for z in range(1, 4):
                    put((x, 1, z), "stone_bricks")
                    put((x, 2, z), "stone_brick_slab")
            put((2, 2, 2), "campfire", facing="south", lit="true")
        if name == "hay":
            for x in range(1, 4):
                put((x, 2, 1), "hay_block", axis="x")
            put((1, 3, 1), "hay_block")
            put((1, 2, 2), "hay_block", axis="z")
            put((2, 3, 1), "lantern")
            put((3, 2, 2), "water_cauldron", level="3")
        if name == "sled":
            for x in (1, 3):
                put((x, 2, 0), "dark_oak_stairs", facing="north")
                for z in range(1, 4):
                    put((x, 2, z), "dark_oak_planks")
            for x in range(1, 4):
                put((x, 3, 3), "spruce_stairs", facing="south")
                put((x, 3, 2), "red_wool_slab")
            put((2, 3, 1), FB+"green_gift_block")
            put((2, 2, 1), "spruce_slab", type="top")
            for x in (1, 3):
                put((x, 3, 1), FB+"brass_block")


def road(name, length, inlet, onward, lots):
    rng = random.Random(name)
    # Like village/snowy/streets, terrain_matching places y=0 at the top solid
    # block. Keep the three middle columns free from lights and street furniture.
    p = base(name, 5, length, 5, road=True)
    lamp, post, trim = {
        "market_road": (FB+"star_lantern", FB+"candy_cane_block", FB+"red_candy_block"),
        "rocket_road": (FB+"ice_lantern", "dark_oak_fence", FB+"blue_toy_planks"),
        "stable_road": ("lantern", "spruce_log", "stripped_spruce_log"),
        "promenade": (FB+"star_lantern", FB+"brass_block", FB+"peppermint_planks"),
        "well_lane": (FB+"ice_lantern", "spruce_fence", "dark_oak_planks"),
        "hearth_lane": ("lantern", "dark_oak_log", FB+"gingerbread_bricks"),
    }.get(name, (FB+"star_lantern", "spruce_fence", "spruce_planks"))
    for x in range(1, 4):               # trodden in the middle, snowed over at the sides
        for z in range(length):
            if rng.random() < (.9 if x == 2 else .6):
                p.put((x, 0, z), "dirt_path")
    p.link((2, 1, length-1), "south", inlet=inlet)
    if onward:
        p.link((2, 1, 0), "north", onward, priority=4)
    for x, direction in ((0, "west"), (4, "east")):
        for z in range(length):
            p.put((x, 0, z), trim if z % 5 else "ochre_froglight")
        for z in (2, length-3) if length > 6 else (2,):
            p.put((x, 1, z), post)
            p.put((x, 2, z), "spruce_fence")
            p.put((x, 3, z), FB+"fairy_light_spruce_leaves")
            p.put((x, 4, z), lamp)
        if length >= 19:
            for z in range(length//2-1, length//2+2):
                if all(side != direction or abs(length-1-offset-z) > 1 for side, offset, _ in lots):
                    p.put((x, 1, z), FB+"holly_bush" if z % 2 else FB+"fairy_light_spruce_leaves")
        for side, offset, pool in lots:
            if side == direction:
                z = length-1-offset
                for i in (-1, 0, 1):
                    p.put((x, 0, z+i), "snow_block")
                priority = 15 if pool in ("merchant", "workshop", "stable") else 8
                p.link((x, 1, z), side, pool, priority=priority,
                       target="stall" if pool.startswith("stall_") else {"games": "game", "sights": "sight"}.get(pool))
    if not onward:
        p.put((2, 1, 0), FB+"holly_bush")
        p.put((1, 1, 0), FB+"red_gift_block")
        p.put((3, 1, 0), FB+"blue_gift_block")


def roads():
    # Distances are measured from the end touching the parent. Reserve room
    # for the widest chalet (15) on both sides of the fair's 41-block frontage.
    for name, side, job, accessory in (
        ("market_road", "east", "merchant", "gift_pile"),
        ("rocket_road", "west", "workshop", "bonfire"),
        ("stable_road", "east", "stable", "hay"),
    ):
        other = "west" if side == "east" else "east"
        road(name, 25, name, "streets", [
            (side, 15, job), (other, 16, "homes"),
            (side, 4, accessory), (other, 5, "lights")])
    road("promenade", 19, "promenade", "terminators",
         [("east", 10, "sled"), ("west", 10, "snowman"),
          ("east", 5, "lights"), ("west", 15, "lights")])
    road("cottage_lane", 17, "streets", "outskirts",
         [("east", 8, "homes"), ("west", 8, "homes")])
    road("well_lane", 17, "streets", "outskirts",
         [("west", 8, "well"), ("east", 8, "homes"),
          ("west", 13, "lights")])
    road("hearth_lane", 17, "streets", "outskirts",
         [("east", 5, "bonfire"), ("east", 12, "gift_pile"), ("west", 8, "homes")])
    road("market_row", 21, "streets", "outskirts",
         [("west", 4, "stall_food"), ("east", 4, "stall_gifts"), ("west", 11, "stall_craft"),
          ("east", 11, "stall_food"), ("west", 17, "stall_gifts"), ("east", 17, "lights")])
    road("orchard_end", 17, "outskirts", "terminators",
         [("west", 8, "homes"), ("east", 8, "snowman")])
    road("short_end", 7, "outskirts", None, [("east", 3, "lights")])
    road("terminus", 5, "terminators", None, [])


def pool(name, weighted, fallback=None):
    elements = []
    for path, weight in weighted.items():
        road_piece = PIECES[path].road
        element = dict(element_type=MC+"single_pool_element", location=FB+path,
                       processors=FB+"festive_village_street" if road_piece else FB+"festive_village_tree" if path in market.TREES else {"processors": []},
                       projection="terrain_matching" if road_piece else "rigid")
        elements.append(dict(element=element, weight=weight))
    data = dict(elements=elements, fallback=FB+V+fallback if fallback else EMPTY)
    POOLS[FB+V+name] = data
    save(WORLD / "template_pool" / V / (name+".json"), data)


def registries():
    market.pools(pool)
    pool("square", {TREE: 3, **market.SQUARES})
    pool("fair", {FAIR: 2, **market.FAIRS})
    for name, path in dict(merchant=SHOP, workshop=WORKS,
                           stable=STABLE, well=WELL).items():
        pool(name, {path: 1})
    for name in ("market_road", "rocket_road", "stable_road", "promenade",
                 "snowman", "bonfire", "gift_pile", "hay", "sled"):
        pool(name, {V+name: 1})
    pool("lights", {A+"lamppost_"+k: 1 for k in "abc"})
    pool("homes", {k: 1 if "chalet" in k else 2 for k in PIECES if k.startswith(A+"alpine_")})
    pool("streets", {V+"cottage_lane": 3, V+"well_lane": 2, V+"hearth_lane": 1, V+"market_row": 2}, "terminators")
    pool("outskirts", {V+"orchard_end": 2, V+"short_end": 3}, "terminators")
    pool("terminators", {V+"terminus": 1})
    village = FB+"festive_village"
    save(DATA / "tags/worldgen/biome/has_structure/festive_village.json", dict(
        values=[FB+b for b in ("gift_tundra", "frosted_pine_valley", "midnight_astral_snowfield", "frozen_toybox_valley",
                                "sleigh_bell_woods", "bellflower_ice_meadow", "music_box_glade", "patchwork_downs")]))
    # The square has one more foundation layer than a vanilla meeting point.
    save(WORLD / "structure/festive_village.json", dict(
        type=FB+"stilt_village", biomes="#frostbound:has_structure/festive_village",
        max_distance_from_center=96,
        size=6, spawn_overrides={}, start_pool=FB+V+"square",
        step="surface_structures", terrain_adaptation="beard_thin"))
    save(WORLD / "structure_set/festive_village.json", dict(
        placement=dict(type=MC+"random_spread", salt=10387312, separation=9, spacing=23),
        structures=[dict(structure=village, weight=1)]))
    rules = [dict(input_predicate=dict(block=MC+floor, predicate_type=MC+"block_match"),
                  location_predicate=dict(block=MC+b, predicate_type=MC+"block_match"),
                  output_state=MC+"spruce_planks") for floor in ("snow_block", "dirt_path") for b in ("water", "ice")]
    save(WORLD / "processor_list/festive_village_street.json",
         dict(processors=[dict(processor_type=MC+"rule", rules=rules)]))
    save(WORLD / "processor_list/festive_village_tree.json", dict(processors=[dict(processor_type=MC+"rule", rules=under_the_tree())]))


def under_the_tree(angel=.35):
    """The first rule that agrees wins, so every chance is the one that is left after those before it."""
    look = lambda r: {"id": FB+"porcelain_angel", "properties": {"rotation": str(r)}}  # noqa: E731
    draws = [(FB+c+"_gift_block", (1-angel)/4) for c in ("red", "blue", "green", "gold")] + [(look(r), angel/16) for r in range(16)]
    rules, left = [], 1.
    for state, share in draws:
        rules.append(dict(input_predicate=dict(block_state=look(0), predicate_type=MC+"random_blockstate_match", probability=round(min(1, share/left), 6)),
                          location_predicate=dict(predicate_type=MC+"always_true"), output_state=state))
        left -= share
    rules[-1]["input_predicate"]["probability"] = 1.
    return rules


def loot(name, items):
    entries = []
    for item, weight, maximum in items:
        entry = dict(type=MC+"item", name=item, weight=weight)
        if maximum > 1:
            entry["modifier"] = dict(type=MC+"set_count", count=dict(type=MC+"uniform", min=1, max=maximum))
        entries.append(entry)
    key = "chests/village_"+name
    save(DATA / "loot_table" / (key+".json"), dict(
        type=MC+"chest", pools=[dict(entries=entries, rolls=dict(type=MC+"uniform", min=2, max=4))],
        random_sequence=FB+key))


def inventory():
    """Index the compiled states, after resolving the source manifests' markers."""
    states = set()
    templates = {}
    for name, piece in PIECES.items():
        for block, properties, _ in piece.cells.values():
            args = ",".join(f"{k}={v}" for k, v in properties)
            states.add(f"{block}[{args}]" if args else block)
        templates["structure/"+name+".nbt"] = {
            "pools": sorted(pool for pool, data in POOLS.items()
                            if any(item["element"]["location"] == FB+name for item in data["elements"])),
            "villagers": len(piece.entities),
            "jigsaws": sum(block == MC+"jigsaw" for block, _, _ in piece.cells.values()),
        }
    save(HERE / "manifest.json", dict(templates=templates, block_states=sorted(states)))


def generate():
    for kit in (A, H):
        for row in json.loads((HERE.parent / kit / "manifest.json").read_text()):
            compile_kit(row)
    for name, piece in list(PIECES.items()):
        if piece.size[1] > 6 and name != TREE:
            string_lights(piece, FB+("colored_string_lights" if name in (WORKS, STABLE) else "string_lights"))
    props()
    roads()
    market.build(Piece)
    for name, piece in PIECES.items():
        if name == TREE or name.endswith(("market_square", "high_street")):
            guard(piece)
    for piece in PIECES.values():
        piece.write()
    registries()
    inventory()
    loot("cottage", [(MC+"bread", 9, 3), (MC+"potato", 6, 4), (MC+"coal", 5, 3),
                     (MC+"sweet_berries", 6, 4), (MC+"emerald", 2, 1),
                     (FB+"gingerbread_cookie", 6, 3), (FB+"hot_cocoa_mug", 3, 1),
                     (FB+"mulled_cider", 2, 1), (FB+"red_pom_pom_beanie", 1, 1)])
    loot("stable", [(MC+"wheat", 10, 6), (MC+"carrot", 9, 4), (MC+"apple", 6, 3),
                    (MC+"leather", 5, 2), (MC+"lead", 2, 1), (MC+"saddle", 1, 1),
                    (FB+"gingerbread_cookie", 4, 2), (FB+"hot_cocoa_mug", 2, 1)])
    loot("fort", [(MC+"snowball", 10, 8), (FB+"snowball_grenade", 6, 3), (FB+"candy_stick", 5, 3),
                  (FB+"peppermint_bark", 4, 2), (FB+"red_pom_pom_beanie", 1, 1), (FB+"festive_scarf", 1, 1)])
    print(f"{len(PIECES)} templates, {len(POOLS)} pools, 2 loot tables")


# Deterministic schematic views. Use the real jigsaw positions, including the
# off-centre doors, and the same weighted choices as the generated pools.
def assemble():
    rng = random.Random(5141)
    layout = []

    def place(piece, ax, az, turn):
        layout.append((piece, ax, az, turn))
        for (x, _, z), (_, props, nbt) in piece.cells.items():
            if not nbt or nbt.get("pool", EMPTY) == EMPTY:
                continue
            face = dict(props)["orientation"].split("_")[0]
            dx, dz = DIR[face]
            x, z = rotate(x+dx, z+dz, turn)
            choices = POOLS[nbt["pool"]]["elements"]
            choice = rng.choices(choices, weights=[c["weight"] for c in choices])[0]
            child = PIECES[choice["element"]["location"].removeprefix(FB)]
            for (u, _, v), (_, child_props, data) in child.cells.items():
                if data and data.get("name") == nbt["target"]:
                    inlet = dict(child_props)["orientation"].split("_")[0]
                    angle = (turn+list(DIR).index(face)+2-list(DIR).index(inlet)) % 4
                    u, v = rotate(u, v, angle)
                    place(child, ax+x-u, az+z-v, angle)
                    break

    place(PIECES[TREE], -11, -11, 0)
    return layout


def guard(piece):
    """The nutcracker that every village has from the first day. He stands as near to the middle of the square as there is room for him: three blocks wide and four high."""
    w, _, d = piece.size
    spots = sorted((abs(x - w // 2) + abs(z - d // 2), x, z) for x in range(4, w - 4) for z in range(4, d - 4)
                   if all(not piece.free(x+i, 1, z+k) and all(piece.free(x+i, y, z+k) for y in range(2, 6)) for i in (-1, 0, 1) for k in (-1, 0, 1)))
    _, x, z = spots[0]
    piece.creature((x, 2, z), FB+"nutcracker_golem")
    print("the nutcracker of", piece.name, "stands at", x, z)


def rotate(x, z, turns):
    for _ in range(turns):
        x, z = -z, x
    return x, z


INK, SKY, GOLD = "#0c1e30", "#e6f6ff", "#ffcb71"
COLORS = {
    "snow_block": "d8edff", "snow": "ffffff", "calcite": "f6e7cf", "cocoa_cauldron": "9d452a",
    "ice_lantern": "95faff", "sea_lantern": "94fcfc", "star_lantern": "ffe571",
    "lantern": "ffb43c", "ochre_froglight": "ffe78c", "redstone_lamp": "ffc149",
    "fairy_light": "27a37c", "ornament_spruce": "136454", "holly": "278856",
    "stone": "8597aa", "iron": "687887", "spruce": "a86c44", "dark_oak": "653b32",
    "campfire": "ff803f", "brass": "f1a542", "hay": "ffbd54", "copper": "dc835c",
    "blue": "3583ea", "gold": "ffcd4c", "red": "ec3650", "green": "37b576",
    "white": "fff3e0", "icing": "fffcf0", "peppermint": "ffaaaa", "ice": "8dcdff",
    "glass": "ffdc73", "aurora": "51ffee", "candy_cane": "e64849", "banner": "d53144",
}


@cache
def font(size, bold=False):
    try:
        return ImageFont.truetype("segoeuib.ttf" if bold else "segoeui.ttf", size)
    except OSError:
        return ImageFont.load_default(size=size)


@cache
def shades(block):
    color = next((value for k, value in COLORS.items() if k in block), "995837")
    rgb = bytes.fromhex(color)
    return [tuple(round(b*f) for b in rgb) for f in (0.83, 0.63, 1)]


def voxels(layout):
    cells = {}
    for piece, ax, az, turn in layout:
        for (x, y, z), (name, props, _) in piece.cells.items():
            if name in (MC+"air", MC+"jigsaw"):
                continue
            i, k = rotate(x, z, turn)
            cells[ax+i, y+int(piece.road), az+k] = name.split(":")[1], dict(props)
    return cells


def iso(draw, layout, box):
    cells = voxels(layout)
    def project(x, y, z):
        return x-z, 0.55*(x+z)-y
    xx, yy = zip(*(project(*pos) for pos in cells))
    x0, y0, x1, y1 = box
    scale = min((x1-x0)/(max(xx)-min(xx)+2), (y1-y0)/(max(yy)-min(yy)+2.5))
    ox = (x0+x1-scale*(min(xx)+max(xx)))/2
    oy = (y0+y1-scale*(min(yy)+max(yy)))/2
    def screen(x, y, z):
        u, v = project(x,y,z)
        return round(ox+scale*u), round(oy+scale*v)

    def cube(x,y,z,block,r=.5,height=1):
        left, right, top = shades(block)
        a,b,c,d = [screen(x+i,y+height,z+k) for i,k in ((-r,r),(r,r),(r,-r),(-r,-r))]
        e,f,g = [screen(x+i,y,z+k) for i,k in ((-r,r),(r,r),(r,-r))]
        draw.polygon((a,b,f,e), left)
        draw.polygon((b,c,g,f), right)
        draw.polygon((a,b,c,d), top)

    for x,y,z in sorted(cells, key=lambda p: (sum(p), p[1])):
        block, props = cells[x,y,z]
        if block == "festive_snowman":
            cube(x,y,z,"snow",.42,.76)
            cube(x,y+.76,z,"red",.35,.14)
            cube(x,y+.90,z,"snow",.32,.49)
            cube(x,y+1.39,z,"red",.33,.18)
            continue
        r, h = .5, 1
        if block == "snow":
            h = int(props.get("layers", 1))/8
        if block.endswith("slab"):
            h = .5
            if props.get("type") == "top":
                y += .5
        if block.endswith(("fence","chain","vine","drip")):
            r = .16
        if block.endswith("lantern") and block != "sea_lantern":
            r, h = .31, .77
        if block == "campfire":
            r, h = .42, .62
        cube(x,y,z,block,r,h)
    return screen


def previews():
    folder = HERE / "previews"
    folder.mkdir(exist_ok=True)
    sheet = Image.new("RGB", (2240, 1630), INK)
    draw = ImageDraw.Draw(sheet)
    draw.text((42, 24), "FESTIVE VILLAGE    /    STRUCTURE KIT", font=font(38, True), fill=SKY)
    draw.text((2190, 36), f"{len(PIECES)} PIECES      /      X × Y × Z    IN BLOCKS", font=font(21, True),
              fill=GOLD, anchor="ra")
    ordered = [FAIR, TREE, SHOP, WORKS, STABLE]
    ordered += [k for k in PIECES if k.startswith(A+"alpine_")] + [WELL]
    ordered += [k for k, p in PIECES.items() if p.road]
    ordered += [k for k in PIECES if k not in ordered]
    index = 0
    for name in ordered:
        piece = PIECES[name]
        x, y = 40+360*(index%6), 106+298*(index//6)
        span = 2 if name == FAIR else 1
        end = x+360*span-12
        draw.rounded_rectangle((x,y,end,y+285), radius=16, fill="#152f46")
        iso(draw, [(piece,0,0,0)], (x+8,y+9,end-8,y+220))
        title = name.split("/")[-1].replace("alpine_", "").replace("_", " ").title()
        draw.text((x+16,y+223), title, fill=SKY, font=font(20,True))
        draw.text((x+16,y+251), " × ".join(map(str,piece.size)), fill=GOLD, font=font(17))
        index += span
    sheet.save(folder / "pieces.png")

    layout = assemble()
    scene = Image.new("RGB", (2400, 1590), INK)
    draw = ImageDraw.Draw(scene)
    draw.text((62, 36), "FESTIVE VILLAGE", fill=SKY, font=font(55, True))
    draw.text((66, 112), "THE FROSTBOUND JOURNEY     /     FLAT GROUND STUDY", fill=GOLD, font=font(22, True))
    count = sum(len(p.entities) for p, *_ in layout)
    draw.text((2330, 65), f"{len(layout)} pieces    /    {count} villagers", fill=SKY,
              font=font(29), anchor="ra")
    draw.line((64,170,2336,170), fill="#305068", width=2)
    screen = iso(draw, layout, (72,218,2328,1500))
    labels = {TREE: "Community tree", FAIR: "Holiday fair", SHOP: "Winter merchant",
              WORKS: "Firework workshop", STABLE: "Reindeer stable"}
    for piece, ax, az, turn in layout:
        if piece.name not in labels:
            continue
        w, h, d = piece.size
        i, k = rotate(w//2,d//2,turn)
        x,y = screen(ax+i,h,az+k)
        draw.ellipse((x-19,y-19,x+19,y+19), fill=GOLD, outline=INK, width=3)
        draw.text((x,y-1), str(list(labels).index(piece.name)+1), font=font(22,True), fill=INK, anchor="mm")
    for i,label in enumerate(labels.values()):
        x = 75+465*i
        draw.text((x,1519), f"0{i+1}", font=font(26,True), fill=GOLD)
        draw.text((x+53,1519), label, font=font(26), fill=SKY)
    scene.save(folder / "layout.png")


if __name__ == "__main__":
    generate()
    previews()
