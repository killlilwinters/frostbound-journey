"""Everything that is sold, played or ridden in a village: stalls, kiosks, attractions, and the fairgrounds and market squares that hold them.

A ground is a free outline, never a plain square, with one landmark of its own. The stalls and games on it are not part of it: they come out of
pools through connectors inside the ground, so two fairs of the same kind still differ. Called by generate.py.

Local coordinates: foundation y 0, floor y 1, feet y 2, +z south. Stalls, kiosks and attractions look south; their connector is in front of them.
"""
import json
import math
import random
from functools import cache
from pathlib import Path

REG = json.loads((Path(__file__).resolve().parent.parent / "block_registry_26_4_1.json").read_text())["blocks"]
V = "festive_village/"
DIR = dict(north=(0, -1), east=(1, 0), south=(0, 1), west=(-1, 0))
BACK = dict(north="south", south="north", east="west", west="east")
LIT, BOUGH = "fairy_light_spruce_leaves", "ornament_spruce_leaves"
LAMP, FIRE, HANGING = "redstone_lamp lit=true", "campfire facing=south lit=true", "lantern hanging=true"
GARLAND = "frostbound:festive_garland[facing=south]"
THIN = ("air", "jigsaw", "snow", "_slab", "_stairs", "lantern", "_leaves", "_carpet", "candle", "_sign", "_trapdoor", "_banner", "string_lights", "garland",
        "_plushie", "snowman", "_shelf", "_chain", "cake", "campfire", "bell", "_lollipop", "_button", "cauldron", "_vine", "holly_bush", "poinsettia", "potted",
        "slot_machine", "gate", "snowball_target", "podium", "_rack")
SIZES = dict(stall=(5, 5), croupier=(7, 6), kiosk=(9, 9), game=(11, 9), sight=(11, 9))        # the room each of them needs
PIECE = None            # generate.Piece


@cache
def state(spec):
    short, *props = spec.split()
    name = short if ":" in short else ("minecraft:" if "minecraft:" + short in REG else "frostbound:") + short
    if name not in REG:
        raise ValueError(f"unknown block {name}")
    parsed = dict(p.split("=") for p in props)
    for key, value in parsed.items():
        if value not in REG[name].get(key, [value]):
            raise ValueError(f"{spec}: {REG[name]}")
    return name, parsed


def tangent(dx, dz):
    """The side of the compass that points from (dx, dz) to the middle."""
    return ("west" if dx > 0 else "east") if abs(dx) > abs(dz) else ("north" if dz > 0 else "south")


class Build:
    def __init__(self, name, w, h, d):
        self.p = PIECE(V + name, (w, h, d))
        self.w, self.h, self.d = w, h, d
        self.rng = random.Random(name)
        self.inside, self.taken = set(), set()

    def set(self, x, y, z, spec, nbt=None):
        if not (0 <= x < self.w and 0 <= y < self.h and 0 <= z < self.d):
            raise ValueError(f"{self.p.name}: {spec} at {x, y, z} outside {self.w, self.h, self.d}")
        name, props = state(spec)
        self.p.put((x, y, z), name, nbt, **props)

    def box(self, x0, y0, z0, x1, y1, z1, spec):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1):
                    self.set(x, y, z, spec)

    def get(self, x, y, z):
        return self.p.cells.get((x, y, z), ("minecraft:air",))[0]

    def free(self, x, y, z):
        return self.get(x, y, z) == "minecraft:air"

    # Ground ---------------------------------------------------------------------------------------------------------

    def plot(self, floor="spruce_planks", high=0):
        """A full rectangular floor on a foundation, for whatever stands on its own."""
        self.box(0, 0, 0, self.w-1, 0, self.d-1, "stone_bricks")
        self.box(0, 1, 0, self.w-1, 1, self.d-1, floor)
        if high:
            self.box(0, 2, 0, self.w-1, high, self.d-1, "air")

    def ground(self, inside, path, high=7):
        """A floor of snow with trodden paths, wherever `inside` says. `path` is the distance from the middle of a path, 1 at its edge."""
        for x in range(self.w):
            for z in range(self.d):
                if not inside(x, z):
                    continue
                self.inside.add((x, z))
                self.set(x, 0, z, "stone_bricks")
                self.set(x, 1, z, "dirt_path" if path(x, z) + self.rng.uniform(-.1, .45) < 1 else "snow_block")
                for y in range(2, high+1):
                    self.set(x, y, z, "air")

    def rim(self):
        return [(x, z) for x, z in sorted(self.inside)
                if any((x+i, z+k) not in self.inside for i in (-1, 0, 1) for k in (-1, 0, 1))]

    def border(self, lamp, fence="spruce_fence", hedge=LIT):
        """Fences and hedges round the ground, with gaps, and a lamp every few steps. Leaves the paths alone."""
        cx, cz = (self.w-1) / 2, (self.d-1) / 2
        rim = sorted(self.rim(), key=lambda p: math.atan2(p[1]-cz, p[0]-cx))
        path = {p for p in self.inside if self.get(p[0], 1, p[1]) == "minecraft:dirt_path"}
        kinds = [self.rng.choice("ffhf-") for _ in range(len(rim) // 5 + 1)]
        for i, (x, z) in enumerate(rim):
            if not self.free(x, 2, z) or (x, z) in self.taken or any((x+a, z+b) in path for a in (-1, 0, 1) for b in (-1, 0, 1)) or self.exit(x, z):
                continue
            if i % 11 == 5:
                self.lamp(x, z, lamp)
            elif kinds[i // 5] == "f":
                self.set(x, 2, z, fence)
            elif kinds[i // 5] == "h":
                self.set(x, 2, z, hedge if i % 3 else "holly_bush")

    def exit(self, x, z):
        return any(pos[1] == 2 and abs(pos[0]-x) <= 2 and abs(pos[2]-z) <= 2 for pos, cell in self.p.cells.items() if cell[0] == "minecraft:jigsaw")

    def lamp(self, x, z, kind):
        if kind == "candy":
            for y in (2, 3, 4):
                self.set(x, y, z, ("red_candy_block", "white_candy_block")[y % 2])
            self.set(x, 5, z, "star_lantern")
        elif kind == "green":
            self.set(x, 2, z, "spruce_log")
            self.set(x, 3, z, "spruce_fence")
            self.set(x, 4, z, LIT)
            self.set(x, 5, z, "lantern")
        elif kind == "ice":
            self.set(x, 2, z, "snow_brick_wall")
            self.set(x, 3, z, "spruce_fence")
            self.set(x, 4, z, "spruce_fence")
            self.set(x, 5, z, "ice_lantern")
        else:
            self.set(x, 2, z, "stone_brick_wall")
            self.box(x, 3, z, x, 4, z, "dark_oak_fence")
            self.set(x, 5, z, "lantern")

    def festoon(self, x0, x1, z, y, every=3):
        """A chain of lanterns over a path, between two poles."""
        for x in (x0, x1):
            self.set(x, 2, z, "stone_bricks")
            self.box(x, 3, z, x, y, z, "spruce_log")
            self.set(x, y+1, z, LIT)
        for x in range(x0+1, x1):
            self.set(x, y, z, "iron_chain axis=x")
            if (x-x0) % every == every-1:
                self.set(x, y-1, z, ("star_lantern" if (x-x0) // every % 2 else "lantern") + " hanging=true")

    def socket(self, x, z, facing, pool, target=None, priority=6):
        self.p.link((x, 2, z), facing, pool, target=target or pool, priority=priority)
        wide, deep = SIZES[target or pool]
        dx, dz = DIR[facing]
        self.taken |= {(x + dx*k + dz*i, z + dz*k + dx*i) for k in range(1, deep+1) for i in range(-(wide//2), wide//2+1)}

    # Joinery --------------------------------------------------------------------------------------------------------

    def sign(self, x, y, z, *lines, facing="south"):
        text = dict(messages=[*lines, "", "", "", ""][:4])
        self.set(x, y, z, "spruce_wall_sign facing="+facing, dict(id="minecraft:sign", front_text=text, back_text=dict(messages=[""]*4), is_waxed=1))

    def shelf(self, x, y, z, items, facing="south"):
        goods = [dict(Slot=i, id=("minecraft:" if item in PLAIN else "frostbound:")+item, count=1) for i, item in enumerate(items) if item]
        self.set(x, y, z, f"spruce_shelf facing={facing} powered=false side_chain=unconnected", dict(id="minecraft:shelf", Items=goods))

    def cone(self, cx, cz, y, reach, paint, tip=1):
        """A round roof of stairs that climbs to the middle; `paint` gives the material for an angle."""
        for i in range(reach + 1 - tip):
            r = reach - i
            for x in range(math.floor(cx-r-1), math.ceil(cx+r+1)+1):
                for z in range(math.floor(cz-r-1), math.ceil(cz+r+1)+1):
                    dx, dz = x-cx, z-cz
                    if r-.5 < math.hypot(dx, dz) <= r+.5:
                        self.set(x, y+i, z, f"{paint(math.atan2(dz, dx))}_stairs facing={tangent(dx, dz)}")
        return y + reach + 1 - tip

    def tree(self, cx, cz, high, reach, base=2):
        """A decorated spruce: skirts that narrow upwards, bands of lights, glass baubles under the tips and a star."""
        self.box(cx, base, cz, cx, base+high-3, cz, "spruce_log")
        first = base + max(2, high // 7)
        tiers = max(3, high // 4)
        for y in range(first, base+high-1):
            t = (y-first) / (base+high-2-first)
            saw = (y-first) * tiers / (base+high-2-first) % 1
            r = reach * (1-t) * (1 - .38*saw) + .7
            for x in range(cx-reach-1, cx+reach+2):
                for z in range(cz-reach-1, cz+reach+2):
                    a = math.atan2(z-cz, x-cx)
                    if math.hypot(x-cx, z-cz) <= r + .3*math.cos(6*a+y) + self.rng.uniform(-.2, .2) and self.free(x, y, z):
                        self.set(x, y, z, LIT if math.sin(2*a+y*1.3) > .25 else BOUGH)
        for x in range(cx-reach-1, cx+reach+2):
            for z in range(cz-reach-1, cz+reach+2):
                low = next((y for y in range(first, base+high) if self.get(x, y, z).endswith("_leaves")), None)
                if low and low > base+1 and self.rng.random() < .22:
                    self.set(x, low-1, z, self.rng.choice(("red", "gold", "blue", "green", "pink", "white")) + "_ornament_glass")
        self.set(cx, base+high-2, cz, LIT)
        self.set(cx, base+high-1, cz, "gold_block")
        self.set(cx, base+high, cz, "star_lantern")

    def bench(self, x, z, facing, long=3):
        dx, dz = DIR[facing]
        for i in range(long):
            self.set(x+abs(dz)*i, 2, z+abs(dx)*i, "spruce_stairs facing="+BACK[facing])

    def bell(self, x, z):
        """The village bell in its own little frame: people gather here."""
        for i in (-1, 1):
            self.box(x+i, 2, z, x+i, 4, z, "stripped_spruce_log axis=y")
        self.box(x-1, 5, z, x+1, 5, z, "spruce_slab type=bottom")
        self.set(x, 4, z, "stripped_spruce_log axis=x")
        self.set(x, 3, z, "bell attachment=ceiling facing=north")

    def finish(self):
        """Joins fences and walls, which nothing does for a template."""
        solid = lambda x, y, z: not self.get(x, y, z).endswith(THIN)  # noqa: E731
        for (x, y, z), (name, props, nbt) in list(self.p.cells.items()):
            if not name.endswith(("_fence", "_wall")):
                continue
            kind = name[-5:]
            arms = {side: self.get(x+i, y, z+k).endswith(kind) or solid(x+i, y, z+k) for side, (i, k) in DIR.items()}
            if kind == "fence":
                self.p.put((x, y, z), name, nbt, **{side: str(on).lower() for side, on in arms.items()})
            else:
                self.p.put((x, y, z), name, nbt, up="true", **{side: "low" if on else "none" for side, on in arms.items()})


PLAIN = {"cookie", "bread", "pumpkin_pie", "baked_potato", "cooked_cod", "cooked_salmon", "honey_bottle", "firework_rocket", "firework_star", "red_wool", "candle", "red_candle",
         "white_candle", "lantern", "book", "spyglass", "clock", "painting", "leather_boots", "sweet_berries", "glow_berries", "apple", "sugar", "cocoa_beans", "milk_bucket",
         "emerald", "diamond", "gold_ingot", "music_disc_cat", "goat_horn", "bow", "snowball", "spruce_sapling", "wheat", "carrot", "music_disc_chirp"}


# Under a tree: a present, or now and then a porcelain angel. The processor list festive_village_tree decides and turns the angel; elsewhere no angel looks south.
SURPRISE = "porcelain_angel rotation=0"


# Stalls -------------------------------------------------------------------------------------------------------------

# group, awning, six things on the shelves, what stands on the counter, whether somebody keeps it
STALLS = dict(
    gingerbread=("food", "orange", ("gingerbread_cookie", "cookie", "gingerbread_cookie", "gingerbread_cookie", "pumpkin_pie", "gingerbread_cookie"),
                 ("cake bites=0", "gingerbread_bricks", "red_candle candles=3 lit=true"), True),
    sweets=("food", "pink", ("lollipop_red_swirl", "lollipop_blue_swirl", "lollipop_yellow_swirl", "small_pink_lollipop", "candy_stick", "small_green_lollipop"),
            ("red_gumdrop_block", "candy_cane_block", "yellow_gumdrop_block"), True),
    cocoa=("food", "brown", ("hot_cocoa_mug", "hot_cocoa_mug", "hot_cocoa_mug", "mulled_cider", "peppermint_bark", "mulled_cider"),
           ("candle candles=2 lit=true", "cocoa_cauldron", "chocolate_bricks"), False),
    chestnuts=("food", "yellow", ("roast_goose", "baked_potato", "bread", "roast_goose", "cooked_salmon", "baked_potato"),
               ("barrel facing=up", FIRE, "barrel facing=up"), True),
    toys=("gifts", "yellow", ("reindeer_plushie", "sled", "snowman_plushie", "toy_block_a", "clockwork_block", "toy_block_b"),
          ("reindeer_plushie facing=south", "toy_block_c", "snowman_plushie facing=south"), True),
    baubles=("gifts", "green", ("red_ornament_glass", "gold_ornament_glass", "blue_ornament_glass", "solstice_star", "porcelain_angel", "purple_ornament_glass"),
             ("red_ornament_glass", "porcelain_angel rotation=0", "gold_ornament_glass"), True),
    hats=("gifts", "red", ("santa_hat", "red_pom_pom_beanie", "elf_cap", "festive_scarf", "fur_trapper_hat", "fur_lined_boots"),
          ("red_wool", "white_wool", "green_wool"), True),
    presents=("gifts", "lime", ("party_popper", "sparkler", "party_popper", "music_disc_chirp", "winter_charm", "music_disc_cat"),
              ("red_gift_block", "gold_gift_block", "blue_gift_block"), False),
    candles=("craft", "purple", ("candle", "red_candle", "white_candle", "lantern", "ice_lantern", "lantern"),
             ("candle candles=4 lit=true", "red_candle candles=3 lit=true", "white_candle candles=4 lit=true"), False),
    rockets=("craft", "magenta", ("firework_rocket", "firework_star", "flare", "firework_rocket", "flare_gun", "firework_rocket"),
             ("firework_rack", "barrel facing=up", "tnt"), True),
    greenery=("craft", "green", ("holly_bush", "spruce_sapling", "frost_poinsettia", "festive_garland", "holly_bush", "spruce_sapling"),
              ("potted_spruce_sapling", BOUGH, "potted_spruce_sapling"), False),
    clocks=("craft", "cyan", ("clock", "clockwork_block", "spyglass", "clockwork_brass", "clock", "clockwork_scrap"),
            ("brass_block", "lantern", "clockwork_block"), True),
)


def awning(b, x0, x1, z, colour, other="white"):
    """A striped cloth from the ridge over the back wall down to a valance over the customers. Its back row lies at z."""
    for x in range(x0, x1+1):
        cloth = (colour if (x-x0) % 2 == 0 else other) + "_wool"
        b.set(x, 6, z, cloth + "_slab type=bottom")
        b.set(x, 5, z+1, cloth + "_stairs facing=north")
        b.set(x, 5, z+2, cloth + "_slab type=bottom")
        b.set(x, 4, z+2, cloth + "_slab type=top")


def stall(name, colour, goods, counter, keeper):
    b = Build("stall_"+name, 5, 7, 5)
    b.plot("spruce_planks", 5)
    b.box(0, 1, 4, 4, 1, 4, "dirt_path")
    # The frame: logs behind, fence posts in front, a boarded back wall with the shelves.
    for x in (0, 4):
        b.box(x, 2, 0, x, 5, 0, "spruce_log")
        b.set(x, 2, 1, "spruce_planks")
        b.set(x, 3, 1, "spruce_trapdoor facing=south half=bottom open=false")
        b.box(x, 2, 3, x, 4, 3, "spruce_fence")
        b.set(x, 5, 1, "spruce_slab type=top")
    b.box(1, 2, 0, 3, 5, 0, "spruce_planks")
    b.box(2, 3, 0, 2, 4, 0, "candlelit_glass")          # whoever comes from behind sees a lit window
    b.set(2, 2, 0, "stripped_spruce_log axis=x")
    b.box(0, 6, 0, 4, 6, 0, "spruce_stairs facing=south")
    b.box(1, 6, 1, 3, 6, 1, "spruce_slab type=bottom")
    awning(b, 0, 4, 2, colour)
    b.shelf(1, 4, 1, goods[:3])
    b.shelf(3, 4, 1, goods[3:])
    b.set(2, 5, 1, HANGING)
    # The counter, dressed with a garland.
    for x, ware in zip((1, 2, 3), counter):
        b.set(x, 2, 3, "barrel facing=up" if x == 2 and name != "cocoa" else "spruce_planks")
        b.set(x, 3, 3, ware)
        b.set(x, 2, 4, "festive_garland facing=south")
        b.set(x, 4, 3, "string_lights south=true north=false east=false west=false")
    if name == "cocoa":
        b.set(2, 2, 3, "cocoa_cauldron")
        b.set(2, 3, 3, "air")
    b.p.link((2, 2, 4), "south", inlet="stall", final=GARLAND)
    if keeper:
        b.p.resident((2, 2, 2))
    b.finish()


def croupier():
    """The booth where fair tokens are changed: the only stall every fair has. It has a bunk behind the counter."""
    b = Build("stall_croupier", 7, 8, 6)
    b.plot("dark_oak_planks", 6)
    b.box(0, 1, 5, 6, 1, 5, "dirt_path")
    for x in (0, 6):
        b.box(x, 2, 0, x, 5, 0, "dark_oak_log")
        b.box(x, 2, 1, x, 3, 2, "dark_oak_planks")
        b.box(x, 2, 4, x, 4, 4, "brass_block")
        b.set(x, 5, 4, LAMP)
        b.set(x, 6, 4, "star_lantern")
    b.box(1, 2, 0, 5, 5, 0, "red_toy_planks")
    for x in (2, 4):
        b.box(x, 3, 0, x, 4, 0, "candlelit_glass")
    b.set(3, 5, 0, "gold_block")
    b.box(0, 6, 0, 6, 6, 0, "dark_oak_stairs facing=south")
    b.box(0, 6, 1, 6, 6, 1, "dark_oak_slab type=bottom")
    b.box(0, 5, 1, 6, 5, 1, "air")
    for x in range(1, 6):
        cloth = ("red" if x % 2 else "yellow") + "_wool"
        b.set(x, 6, 2, cloth + "_slab type=bottom")
        b.set(x, 5, 3, cloth + "_stairs facing=north")
        b.set(x, 5, 4, cloth + "_slab type=bottom")
        b.set(x, 4, 4, cloth + "_slab type=top")
        b.set(x, 2, 4, "dark_oak_planks" if x % 2 else "gold_block")
        b.set(x, 2, 5, "festive_garland facing=south")
    for x in (0, 6):
        b.set(x, 6, 2, "dark_oak_slab type=bottom")
        b.set(x, 6, 3, "dark_oak_slab type=bottom")
        b.set(x, 5, 3, "dark_oak_planks")
    b.shelf(1, 4, 1, ("festive_fair_token", "festive_fair_token", "festive_fair_token"))
    b.shelf(5, 4, 1, ("gold_ingot", "solstice_star", "emerald"))
    b.set(3, 5, 1, HANGING)
    b.set(3, 2, 4, "croupier_podium facing=south")
    b.set(1, 3, 4, "candle candles=3 lit=true")
    b.set(5, 3, 4, "gold_gift_block")
    b.set(1, 2, 1, "red_bed part=head facing=west")
    b.set(2, 2, 1, "red_bed part=foot facing=west")
    b.set(5, 2, 1, "barrel facing=up")
    b.p.resident((3, 2, 3))
    b.p.link((3, 2, 5), "south", inlet="croupier")
    b.finish()


# Kiosks: one stands in the middle of a market ------------------------------------------------------------------------

def kiosk_slots():
    """Aurora Slots: a timber pavilion with a stepped gable, lamps in its corners, and prizes behind the machine."""
    b = Build("kiosk_slots", 9, 11, 8)
    b.plot("spruce_planks", 5)
    b.box(0, 1, 7, 8, 1, 7, "dirt_path")
    for x in (0, 8):
        for z in (0, 5):
            b.box(x, 2, z, x, 2, z, "stone_bricks")
            b.set(x, 3, z, "stone_brick_wall")
            b.set(x, 4, z, "spruce_fence")
            b.set(x, 5, z, LAMP)
        for z in range(1, 5):
            b.set(x, 2, z, "spruce_slab type=bottom" if 1 < z < 4 else "barrel facing=up")
    # The roof runs from side to side; the gable board stands in front of it like a shop sign.
    for z in range(0, 6):
        rise = min(z, 5-z)
        side = "facing=" + ("south" if z < 3 else "north")
        for x in range(0, 9):
            b.set(x, 6+rise, z, "spruce_stairs " + side)
            for y in range(6, 6+rise):
                if x in (0, 8):
                    b.set(x, y, z, "spruce_planks")
    for x in range(0, 9):
        b.set(x, 9, 2, "dark_oak_slab type=bottom")
        b.set(x, 9, 3, "dark_oak_slab type=bottom")
    for y, x0, x1 in ((6, 0, 8), (7, 1, 7), (8, 2, 6), (9, 3, 5)):
        b.box(x0, y, 6, x1, y, 6, "spruce_planks")
    b.set(4, 10, 6, "star_lantern")
    b.set(4, 7, 6, "aurora_star_block")
    b.box(1, 5, 5, 7, 5, 5, "stripped_spruce_log axis=x")
    for x in range(0, 9):
        b.set(x, 6, 7, "festive_garland facing=south")
        b.set(x, 5, 6, "string_lights south=true north=false east=false west=false")
    for x in range(1, 8):
        b.set(x, 5, 0, "string_lights south=false north=true east=false west=false")
    for z in range(1, 5):
        b.set(0, 5, z, "string_lights south=false north=false east=false west=true")
        b.set(8, 5, z, "string_lights south=false north=false east=true west=false")
    # The machine on its plinth, a wall of lamps and prizes behind it.
    b.box(2, 2, 2, 6, 5, 2, "dark_oak_planks")
    b.set(4, 2, 3, "brass_block")
    b.set(4, 3, 3, "aurora_slot_machine facing=south")
    b.set(4, 5, 3, HANGING)
    b.box(4, 6, 3, 4, 7, 3, "iron_chain axis=y")
    b.set(3, 3, 2, LAMP)
    b.set(5, 3, 2, LAMP)
    b.set(4, 4, 2, LAMP)
    b.shelf(3, 4, 3, ("diamond", "gold_ingot", "emerald"))
    b.shelf(5, 4, 3, ("hot_cocoa_mug", "solstice_star", "gingerbread_cookie"))
    b.box(2, 2, 5, 6, 2, 5, "spruce_planks")
    b.box(3, 1, 6, 5, 1, 6, LAMP)
    b.set(1, 2, 5, "jukebox")
    b.set(7, 2, 5, "jukebox")
    b.sign(4, 2, 6, *(dict(translate=f"sign.frostbound.fair.slots.{i}") for i in range(1, 5)))
    # At the back, cocoa for those who only watch.
    b.set(4, 2, 1, "cocoa_cauldron")
    b.shelf(3, 3, 1, ("empty_mug", "empty_mug", "hot_cocoa_mug"), "north")
    b.shelf(5, 3, 1, ("hot_cocoa_mug", "empty_mug", "empty_mug"), "north")
    for x in (3, 5):
        b.set(x, 4, 1, "festive_garland facing=north")
    b.p.link((4, 2, 7), "south", inlet="kiosk")
    b.finish()


def kiosk_cocoa():
    """A round cocoa house under a striped hood."""
    b = Build("kiosk_cocoa", 9, 13, 9)
    b.plot("snow_block", 5)
    for x in range(9):
        for z in range(9):
            r = math.hypot(x-4, z-4)
            if r < 4.6:
                b.set(x, 1, z, "spruce_planks" if r < 3.6 else "dirt_path")
            if 2.5 < r < 3.5 and abs(x-4) != 0 and abs(z-4) != 0:
                b.set(x, 2, z, "chocolate_bricks" if (x+z) % 2 else "spruce_planks")
                if abs(x-4) == abs(z-4):
                    b.box(x, 3, z, x, 5, z, "stripped_dark_oak_log axis=y")
                else:
                    b.set(x, 3, z, "candle candles=2 lit=true" if (x+z) % 4 < 2 else "white_icing_block")
    top = b.cone(4, 4, 6, 4, lambda a: "brown_wool" if int((a+math.pi)*8/math.pi) % 4 < 2 else "white_wool")
    b.box(4, top-1, 4, 4, top, 4, "chocolate_bricks")
    b.set(4, top+1, 4, "star_lantern")
    b.box(4, 6, 4, 4, top-2, 4, "iron_chain axis=y")
    b.set(4, 5, 4, HANGING)
    b.set(4, 2, 4, "cocoa_cauldron")
    for x, z in ((3, 4), (5, 4), (4, 3)):
        b.set(x, 2, z, "barrel facing=up")
    b.p.link((4, 2, 8), "south", inlet="kiosk")
    b.finish()


def kiosk_music():
    """A bandstand: three snowmen, a jukebox and a row of notes."""
    b = Build("kiosk_music", 9, 13, 8)
    b.plot("snow_block", 6)
    b.box(1, 1, 7, 7, 1, 7, "dirt_path")
    b.box(1, 2, 1, 7, 2, 5, "spruce_planks")
    b.box(3, 2, 6, 5, 2, 6, "spruce_stairs facing=north")
    for x in (1, 7):
        for z in (1, 5):
            b.box(x, 3, z, x, 6, z, "peppermint_log axis=y")
        for z in (2, 3, 4):
            b.set(x, 3, z, "spruce_fence")
    b.box(2, 3, 1, 6, 5, 1, "red_wool")
    b.box(1, 6, 1, 7, 6, 1, "spruce_planks")
    for x in (2, 4, 6):
        b.set(x, 3, 3, "festive_snowman facing=south")
        b.set(x, 3, 2, "note_block")
    b.set(3, 3, 2, "jukebox")
    b.set(5, 3, 2, LAMP)
    b.box(1, 6, 5, 7, 6, 5, "stripped_spruce_log axis=x")
    for x in range(1, 8):
        b.set(x, 6, 6, "festive_garland facing=south")
        if 1 < x < 7:
            b.set(x, 5, 5, "colored_string_lights south=true north=false east=false west=false")
    for i in range(3):
        for x in range(i, 9-i):
            for z in range(i, 7-i):
                if x in (i, 8-i) or z in (i, 6-i):
                    side = "south" if z == i else "north" if z == 6-i else "east" if x == i else "west"
                    b.set(x, 7+i, z, ("green" if (x+z) % 4 < 2 else "white") + f"_wool_stairs facing={side}")
    b.box(3, 10, 3, 5, 10, 3, "gold_block")
    b.set(4, 11, 3, "star_lantern")
    b.set(4, 6, 3, HANGING)
    b.box(4, 7, 3, 4, 9, 3, "iron_chain axis=y")
    b.p.link((4, 2, 7), "south", inlet="kiosk")
    b.finish()


# Games and sights: eleven wide, nine deep ----------------------------------------------------------------------------

def gallery():
    b = Build("game_gallery", 11, 9, 9)
    b.plot("blue_toy_planks", 6)
    b.box(0, 1, 7, 10, 1, 8, "dirt_path")
    b.box(0, 2, 0, 10, 5, 0, "light_blue_concrete")
    for x in (3, 5, 7):
        b.set(x, 3 if x == 5 else 4, 0, "snow_block")     # stars of snow on a winter sky, seen from both sides
    for x in (0, 10):
        b.box(x, 2, 0, x, 6, 0, "spruce_log")
        b.box(x, 2, 1, x, 3, 3, "spruce_planks")
        b.box(x, 2, 6, x, 5, 6, "spruce_fence")
        b.set(x, 6, 6, "ice_lantern")
    for x in range(0, 11):
        cloth = ("green" if x % 2 else "white") + "_wool"
        b.set(x, 7, 0, cloth + "_slab type=bottom")
        b.set(x, 6, 1, cloth + "_stairs facing=north")
        b.set(x, 6, 2, cloth + "_slab type=bottom")
        b.set(x, 5, 3, cloth + "_stairs facing=north")
        b.set(x, 5, 0, "spruce_planks")
        b.set(x, 6, 0, "spruce_planks")
    for i, x in enumerate((2, 4, 6, 8)):
        y = 3 + i % 2
        if y == 4:
            b.set(x, 3, 1, "spruce_fence")
        b.set(x, 2, 1, "spruce_planks")
        b.set(x, y, 1, "snowball_target facing=south raised=false")
        b.set(x+1 if x < 8 else 1, 5, 1, HANGING)
    b.box(1, 2, 6, 9, 2, 6, "spruce_planks")
    for x in (3, 7):
        b.set(x, 2, 6, "snow_block")
    b.set(5, 2, 6, "barrel facing=up")
    b.set(5, 3, 6, "gallery_bell facing=north")
    b.set(1, 3, 6, "reindeer_plushie facing=south")
    b.set(9, 3, 6, "snowman_plushie facing=south")
    b.p.link((5, 2, 8), "south", inlet="game")
    b.finish()


def striker():
    """The high striker: hit the pad with something heavy and watch the lamps climb to the bell."""
    b = Build("game_striker", 11, 13, 9)
    b.plot("snow_block", 6)
    b.box(2, 1, 1, 8, 1, 7, "spruce_planks")
    b.box(3, 1, 8, 7, 1, 8, "dirt_path")
    b.box(4, 2, 1, 6, 11, 1, "dark_oak_planks")
    for y in range(2, 11):
        for x in (4, 6):
            b.set(x, y, 2, ("red_candy_block", "white_candy_block")[y % 2])
    b.set(5, 2, 2, "spruce_log")
    b.box(5, 3, 2, 5, 9, 2, "redstone_lamp lit=false")
    b.set(5, 10, 2, "gold_block")
    b.set(5, 11, 2, "bell attachment=floor facing=south")
    b.set(4, 11, 2, "star_lantern")
    b.set(6, 11, 2, "star_lantern")
    b.box(4, 12, 1, 6, 12, 1, "dark_oak_slab type=bottom")
    b.set(5, 2, 3, "high_striker facing=south strength=0")
    for x, z in ((2, 2), (8, 2), (2, 3), (9, 4)):
        b.set(x, 2, z, "hay_block axis=x")
    b.set(2, 3, 2, "reindeer_plushie facing=south")
    b.set(8, 3, 2, "snowman_plushie facing=south")
    b.set(8, 2, 3, "barrel facing=up")
    b.set(1, 2, 4, "stripped_spruce_log axis=z")
    b.set(1, 2, 5, "stripped_spruce_log axis=z")
    for x in (1, 9):
        b.lamp(x, 7, "candy")
    b.p.link((5, 2, 8), "south", inlet="game")
    b.finish()


def arcade():
    b = Build("game_arcade", 11, 10, 9)
    b.plot("snow_block", 5)
    b.box(0, 1, 0, 10, 1, 5, "dark_oak_planks")
    b.box(1, 1, 6, 9, 1, 8, "dirt_path")
    b.box(0, 2, 0, 10, 5, 0, "dark_oak_planks")
    for x in (0, 5, 10):
        b.box(x, 2, 1, x, 5, 1, "brass_block")
        b.box(x, 2, 5, x, 5, 5, "dark_oak_log")
    for x in (0, 10):
        b.box(x, 2, 2, x, 2, 4, "dark_oak_planks")
    for x, paint in ((2, "red"), (8, "blue")):
        b.box(x-1, 2, 1, x+1, 5, 1, paint + "_toy_planks")
        b.set(x, 2, 2, "aurora_slot_machine facing=south")
        for i, y in ((-1, 3), (1, 3), (0, 4)):
            b.set(x+i, y, 1, "redstone_lamp lit=false")
        b.set(x, 1, 3, "red_wool")
        b.set(x, 1, 4, "red_wool")
        b.set(x, 5, 3, HANGING)
    b.shelf(5, 3, 2, ("festive_fair_token", "diamond", "festive_fair_token"))
    b.set(5, 2, 2, "barrel facing=up")
    b.box(0, 6, 0, 10, 6, 0, "dark_oak_stairs facing=south")
    b.box(0, 6, 1, 10, 6, 1, "dark_oak_planks")
    for x in range(0, 11):
        cloth = ("cyan" if x % 2 else "white") + "_wool"
        for z in (2, 3, 4):
            b.set(x, 6, z, cloth + "_slab type=bottom")
        b.set(x, 6, 5, "redstone_block" if x % 2 else "brass_block")
        b.set(x, 6, 6, LAMP if x % 2 else "gold_block")
        b.set(x, 5, 6, "string_lights south=true north=false east=false west=false")
    for y, x0, x1 in ((7, 2, 8), (8, 4, 6)):
        b.box(x0, y, 5, x1, y, 5, "dark_oak_planks")
    b.set(5, 7, 5, "aurora_star_block")
    b.set(5, 9, 5, "star_lantern")
    b.p.link((5, 2, 8), "south", inlet="game")
    b.finish()


def pen():
    """Reindeer to pet."""
    b = Build("sight_reindeer", 11, 7, 9)
    b.plot("snow_block", 5)
    b.box(3, 1, 8, 7, 1, 8, "dirt_path")
    for x in range(1, 10):
        for z in range(0, 7):
            if x in (1, 9) or z in (0, 6):
                b.set(x, 2, z, "spruce_fence")
            elif b.rng.random() < .4:
                b.set(x, 1, z, "dirt_path")
    b.set(5, 2, 6, "spruce_fence_gate facing=south open=false")
    b.box(2, 2, 1, 3, 2, 1, "hay_block axis=x")
    b.set(2, 3, 1, "hay_block axis=x")
    b.set(8, 2, 1, "water_cauldron level=3")
    # A lean-to over the hay.
    for x in (1, 5):
        b.box(x, 3, 0, x, 4, 0, "spruce_fence")
    b.box(1, 5, 0, 5, 5, 0, "spruce_stairs facing=south")
    b.box(1, 5, 1, 5, 5, 1, "spruce_slab type=top")
    b.box(1, 5, 2, 5, 5, 2, "spruce_slab type=bottom")
    b.set(4, 4, 1, HANGING)
    for x, z in ((5, 3), (7, 4)):
        b.p.creature((x, 2, z), "frostbound:reindeer")
    for x in (1, 9):
        b.set(x, 3, 6, "lantern")
    b.p.link((5, 2, 8), "south", inlet="sight")
    b.finish()


def fort():
    """A snowball fort that children have built and defend."""
    b = Build("sight_fort", 11, 9, 9)
    b.plot("snow_block", 6)
    for x in range(1, 10):
        for z in range(0, 7):
            if x in (1, 9) or z in (0, 6):
                tall = 3 if (x+z) % 2 else 4
                if (x, z) in ((1, 0), (9, 0), (1, 6), (9, 6)):
                    tall = 5
                if z == 6 and 4 <= x <= 6:
                    continue
                b.box(x, 2, z, x, tall, z, "snow_bricks")
    b.box(4, 4, 6, 6, 4, 6, "snow_bricks")
    b.set(4, 3, 6, "snow_brick_stairs facing=west half=top")
    b.set(6, 3, 6, "snow_brick_stairs facing=east half=top")
    b.set(5, 5, 6, "snow_brick_slab type=bottom")
    for x in (4, 6):
        b.box(x, 2, 6, x, 2, 6, "snow_bricks")
    for x in (1, 9):
        b.box(x, 6, 0, x, 7, 0, "spruce_fence")
        b.set(x, 8, 0, ("red" if x == 1 else "green") + "_wool_slab type=bottom")
        b.set(x, 6, 6, "ice_lantern")
    b.set(3, 2, 2, "festive_snowman facing=south")
    b.set(7, 2, 2, "festive_snowman facing=south")
    b.set(5, 2, 1, "chest facing=south", dict(id="minecraft:chest", LootTable="frostbound:chests/village_fort"))
    b.set(2, 2, 4, "snow_block")
    b.set(8, 2, 4, "snow_block")
    b.set(8, 2, 3, "snow_block")
    b.set(8, 3, 3, "snow layers=4")
    b.p.link((5, 2, 8), "south", inlet="sight")
    b.finish()


def theatre():
    """A toy theatre with a curtain and two rows of seats."""
    b = Build("sight_theatre", 11, 10, 9)
    b.plot("snow_block", 6)
    b.box(1, 1, 4, 9, 1, 8, "dirt_path")
    b.box(1, 2, 0, 9, 2, 2, "dark_oak_planks")
    b.box(1, 3, 0, 9, 6, 0, "blue_wool")
    for x, y in ((3, 6), (6, 5), (8, 6)):
        b.set(x, y, 0, "ochre_froglight")
    for x in (1, 9):
        b.box(x, 3, 2, x, 6, 2, "dark_oak_log")
        b.box(x, 3, 1, x, 6, 1, "red_wool")
    for x in (2, 8):
        b.box(x, 3, 1, x, 6, 1, "red_wool")
    for x in range(1, 10):
        b.set(x, 7, 2, "red_wool" if x % 2 else "yellow_wool")
        b.set(x, 7, 1, "dark_oak_slab type=bottom")
        b.set(x, 7, 0, "dark_oak_stairs facing=south")
        b.set(x, 2, 3, "festive_garland facing=south")
        if 1 < x < 9:
            b.set(x, 6, 2, ("red" if x % 2 else "yellow") + "_wool_slab type=top")
    b.box(3, 8, 2, 7, 8, 2, "dark_oak_planks")
    b.set(5, 8, 2, "gold_block")
    b.set(5, 9, 2, "star_lantern")
    b.set(4, 3, 1, "reindeer_plushie facing=south")
    b.set(6, 3, 1, "snowman_plushie facing=south")
    b.set(5, 3, 1, "red_gift_block")
    b.set(3, 3, 2, "lantern")
    b.set(7, 3, 2, "lantern")
    for x in (2, 6):
        b.bench(x, 6, "north")
    b.p.link((5, 2, 8), "south", inlet="sight")
    b.finish()


def fireside():
    """A big fire, logs to sit on, and cocoa from the pot."""
    b = Build("sight_fireside", 11, 7, 9)
    b.plot("snow_block", 5)
    for x in range(11):
        for z in range(9):
            r = math.hypot(x-5, z-4)
            if r < 4.4:
                b.set(x, 1, z, "dirt_path" if r > 1.6 else "stone_bricks")
    b.set(5, 2, 4, FIRE)
    for x, z in ((4, 4), (6, 4), (5, 3), (5, 5)):
        b.set(x, 2, z, "stone_brick_slab type=bottom")
    b.box(4, 2, 1, 6, 2, 1, "stripped_spruce_log axis=x")
    b.box(2, 2, 3, 2, 2, 5, "stripped_spruce_log axis=z")
    b.box(8, 2, 3, 8, 2, 5, "stripped_spruce_log axis=z")
    b.set(8, 2, 1, "cocoa_cauldron")
    b.set(9, 2, 1, "barrel facing=up")
    b.set(9, 3, 1, "lantern")
    b.set(1, 2, 1, "gold_gift_block")
    b.set(2, 2, 1, "red_gift_block")
    b.set(1, 2, 7, "festive_snowman facing=east")
    b.lamp(0, 4, "green")
    b.lamp(10, 4, "green")
    b.p.link((5, 2, 8), "south", inlet="sight")
    b.finish()


# Grounds --------------------------------------------------------------------------------------------------------------

def oval(cx, cz, rx, rz, power=2.4, wobble=.05):
    def inside(x, z):
        dx, dz = abs(x-cx) / (rx+.5), abs(z-cz) / (rz+.5)
        a = math.atan2(z-cz, x-cx)
        return (dx**power + dz**power) ** (1/power) <= 1 + wobble*math.sin(3*a+1) + wobble*.6*math.sin(5*a)
    return inside


def gates(b, *sides, pool="promenade"):
    """The way in from the south, and lanes that lead on from the other sides."""
    mid = {"north": (b.w//2, 0), "south": (b.w//2, b.d-1), "west": (0, b.d//2), "east": (b.w-1, b.d//2)}
    for side in sides:
        b.p.link((mid[side][0], 2, mid[side][1]), side, pool, priority=5)
    x, z = mid["south"]
    b.p.link((x, 2, z), "south", inlet="fair")


def spokes(b, *sides, r=2.6):
    """How far a point is from the straight ways to the middles of these sides."""
    cx, cz = b.w//2, b.d//2
    def path(x, z):
        ways = [9.]
        for side in sides:
            dx, dz = DIR[side]
            along = (x-cx)*dx + (z-cz)*dz
            ways.append(math.hypot(min(along, 0), (x-cx)*dz + (z-cz)*dx) / r)
        return min(ways)
    return path


def strips(b, *sides):
    cx, cz = b.w//2, b.d//2
    return lambda x, z: any(abs((x-cx)*DIR[s][1] + (z-cz)*DIR[s][0]) <= 3 and (x-cx)*DIR[s][0] + (z-cz)*DIR[s][1] >= 0 for s in sides)


def fair_lane():
    """A crooked market lane with a candle pyramid where it bends."""
    b = Build("fair_lane", 37, 18, 41)
    cz = 20
    mid = lambda z: 18 + 7*math.sin((z-cz) * math.pi / 20) * min(1, z/6, (40-z)/6)  # noqa: E731
    inside = lambda x, z: abs(x-mid(z)) <= 11.4 - 3*(min(z, 40-z) < 3) - 4.5*(min(z, 40-z) < 1) + .8*math.sin(z*.9)  # noqa: E731
    b.ground(lambda x, z: inside(x, z) and 0 <= x < 37, lambda x, z: min(abs(x-mid(z)) / 2.7, math.hypot(x-18, z-20) / 6.2))
    gates(b, "north")
    # Two storeys of candles and figures under a wheel that the warm air turns.
    for x in range(14, 23):
        for z in range(16, 25):
            r = math.hypot(x-18, z-20)
            if r < 3.4:
                b.set(x, 2, z, "stripped_spruce_log axis=y" if r > 2.6 else "spruce_planks")
                b.set(x, 6, z, "spruce_slab type=top" if r > 1.5 else "spruce_planks")
            if r < 2.3:
                b.set(x, 10, z, "spruce_slab type=top" if r > 1 else "spruce_planks")
    b.box(18, 3, 20, 18, 14, 20, "stripped_spruce_log axis=y")
    for i, (dx, dz) in enumerate(((2, 2), (-2, 2), (-2, -2), (2, -2))):
        b.box(18+dx, 3, 20+dz, 18+dx, 5, 20+dz, "spruce_fence")
        b.set(18+dx//2, 7, 20+dz//2, "candle candles=4 lit=true")
        b.box(18+dx//2, 7, 20+dz//2, 18+dx//2, 9, 20+dz//2, "spruce_fence")
    for i, (side, (dx, dz)) in enumerate(DIR.items()):
        b.set(18+dx*3, 3, 20+dz*3, "red_candle candles=4 lit=true")
        b.set(18+dx, 3, 20+dz, ("reindeer_plushie", "snowman_plushie")[i % 2] + " facing=" + side)
        b.set(18+dx*2, 7, 20+dz*2, "candle candles=3 lit=true")
        b.set(18+dx, 11, 20+dz, "red_candle candles=3 lit=true")
        for k in range(1, 5):
            b.set(18+dx*k, 14, 20+dz*k, "spruce_trapdoor half=bottom open=false facing="+side if k > 1 else "spruce_slab type=bottom")
    b.set(18, 15, 20, "gold_block")
    b.set(18, 16, 20, "star_lantern")
    # Stalls on both sides, each looking across the lane.
    pools = ("stall_food", "stall_gifts", "stall_craft")
    for i, (z, side) in enumerate(((35, "west"), (34, "east"), (28, "west"), (27, "east"), (13, "west"), (12, "east"), (6, "west"))):
        x = round(mid(z)) + (4 if side == "east" else -4)
        b.socket(x, z, side, pools[i % 3], "stall")
    b.socket(round(mid(5))+4, 5, "east", "croupier")
    for z in (24, 9):
        x = round(mid(z))
        b.festoon(x-4, x+4, z, 7)
    b.border("post")
    b.finish()


def fair_rink():
    """A pond to skate on, with a little island and the stalls round the shore."""
    b = Build("fair_rink", 41, 16, 41)
    sides = ("north", "east", "south", "west")
    pond = oval(20, 19, 11, 8, 2, .06)
    shore = lambda x, z: (abs(x-20)/11)**2 + (abs(z-19)/8)**2  # noqa: E731
    blob, strip = oval(20, 20, 19, 19, 2.6, .03), strips(b, *sides)
    b.ground(lambda x, z: blob(x, z) or strip(x, z), lambda x, z: min(spokes(b, *sides)(x, z), 1.05 - .3*(1.1 < shore(x, z) < 1.75)))
    gates(b, "north", "east", "west")
    for x in range(41):
        for z in range(41):
            if pond(x, z):
                b.set(x, 1, z, "mirror_ice")
            elif any(pond(x+i, z+k) for i in (-1, 0, 1) for k in (-1, 0, 1)):
                b.set(x, 1, z, "snow_block")
                if min(abs(x-20), abs(z-19)) > 1:
                    b.set(x, 2, z, "spruce_fence" if (x*3+z) % 9 else "snow_brick_wall")
    for x in range(17, 24):
        for z in range(16, 23):
            if math.hypot(x-20, z-19) < 2.6:
                b.set(x, 1, z, "snow_block")
    b.tree(20, 19, 12, 3)
    b.set(18, 2, 19, "red_gift_block")
    b.set(22, 2, 20, "blue_gift_block")
    b.set(21, 2, 17, SURPRISE)
    b.set(13, 2, 17, "festive_snowman facing=east")
    b.set(27, 2, 21, "festive_snowman facing=west")
    for x, z in ((9, 11), (31, 11), (9, 27), (31, 27)):
        b.lamp(x, z, "ice")
    b.bench(12, 29, "north")
    b.bench(26, 29, "north")
    b.socket(11, 32, "south", "stall_food", "stall")
    b.socket(29, 32, "south", "stall_gifts", "stall")
    b.socket(6, 13, "west", "stall_craft", "stall")
    b.socket(6, 26, "west", "stall_food", "stall")
    b.socket(34, 26, "east", "croupier")
    b.socket(34, 13, "east", "stall_gifts", "stall")
    b.socket(28, 10, "north", "games", "game")
    b.socket(12, 10, "north", "sights", "sight")
    b.border("ice")
    b.finish()


def fair_carousel():
    """A roundabout under a striped roof, and everything else in a ring round it."""
    b = Build("fair_carousel", 41, 18, 41)
    sides = ("north", "east", "south", "west")
    blob, strip = oval(20, 20, 19, 19, 2, .03), strips(b, *sides)
    ring = lambda x, z: abs(math.hypot(x-20, z-20) - 9.4) / 2.3  # noqa: E731
    b.ground(lambda x, z: blob(x, z) or strip(x, z), lambda x, z: min(spokes(b, *sides)(x, z), ring(x, z)))
    gates(b, "north", "east", "west")
    for x in range(13, 28):
        for z in range(13, 28):
            r, a = math.hypot(x-20, z-20), math.atan2(z-20, x-20)
            if r < 6.5:
                b.set(x, 2, z, ("red_candy_block" if int((a+math.pi)*6/math.pi) % 2 else "white_candy_block") if r > 5.4 else "spruce_planks")
            elif r < 7.5:
                b.set(x, 2, z, "spruce_slab type=bottom")
    # The drum in the middle, with mirrors and lamps.
    for y in range(3, 8):
        for x in range(19, 22):
            for z in range(19, 22):
                b.set(x, y, z, "gold_block" if (x-20)*(z-20) else (LAMP if y % 2 else "brass_block"))
    top = b.cone(20, 20, 8, 7, lambda a: "red_wool" if int((a+math.pi)*8/math.pi) % 2 else "white_wool", tip=2)
    for x in range(18, 23):
        for z in range(18, 23):
            if math.hypot(x-20, z-20) < 1.6:
                b.set(x, top, z, "gold_block" if x == 20 and z == 20 else "red_wool_slab type=bottom")
    b.set(20, top+1, 20, "gold_block")
    b.set(20, top+2, 20, "star_lantern")
    for i in range(8):
        a = i * math.pi / 4 + math.pi / 8
        x, z = 20 + round(6*math.cos(a)), 20 + round(6*math.sin(a))
        b.box(x, 3, z, x, 7, z, "candy_cane_block")
        # The mounts, one behind the other, each on its pole.
        a = i * math.pi / 4
        x, z = 20 + round(4*math.cos(a)), 20 + round(4*math.sin(a))
        ahead = max(DIR, key=lambda s: -math.sin(a)*DIR[s][0] + math.cos(a)*DIR[s][1])
        low = 3 + i % 2
        if low == 4:
            b.set(x, 3, z, "iron_chain axis=y")
        b.set(x, low, z, ("reindeer_plushie facing=" if i % 4 != 3 else "snowman_plushie facing=") + ahead)
        b.box(x, low+1, z, x, 8 if b.free(x, 8, z) else 7, z, "iron_chain axis=y")
    for x in range(12, 29):
        for z in range(12, 29):
            if 6.5 < math.hypot(x-20, z-20) <= 7.5 and b.free(x, 7, z):
                side = BACK[tangent(x-20, z-20)]
                b.set(x, 7, z, "string_lights " + " ".join(f"{s}={str(s == side).lower()}" for s in DIR))
    for x, z, side, pool in ((9, 13, "west", "stall_food"), (31, 13, "east", "stall_gifts"), (9, 27, "west", "stall_craft"), (31, 27, "east", "stall_food")):
        b.socket(x, z, side, pool, "stall")
    b.socket(13, 31, "south", "croupier")
    b.socket(27, 31, "south", "stall_gifts", "stall")
    b.socket(28, 9, "north", "games", "game")
    b.socket(12, 9, "north", "sights", "sight")
    b.border("candy")
    b.finish()


def fair_wheel():
    """The great wheel: it stands over the roofs and glows at night."""
    b = Build("fair_wheel", 41, 25, 39)
    sides = ("east", "south", "west")
    blob, strip = oval(20, 19, 19, 18, 3, .03), strips(b, *sides)
    b.ground(lambda x, z: blob(x, z) or strip(x, z), lambda x, z: min(spokes(b, *sides)(x, z), max(abs(x-20)/9, abs(z-14)/3.4), max(abs(x-20)/13, abs(z-21)/2.4)))
    gates(b, "east", "west")
    cx, cy, cz, r = 20, 13, 8, 9
    rim = [(x, y) for x in range(cx-r-1, cx+r+2) for y in range(cy-r-1, cy+r+2) if r-.5 <= math.hypot(x-cx, y-cy) < r+.5]
    for z in (cz-1, cz+1):
        for x, y in rim:
            part = int((math.atan2(y-cy, x-cx) + math.pi) * 12 / math.pi) % 2
            b.set(x, y, z, "red_candy_block" if part else "white_candy_block")
        for i in range(8):
            a = i * math.pi / 4
            for k in range(1, r):
                x, y = cx + round(k*math.cos(a)), cy + round(k*math.sin(a))
                b.set(x, y, z, "dark_oak_planks" if i % 2 else "dark_oak_log axis=" + ("x" if i % 4 == 0 else "y"))
        b.set(cx, cy, z, "brass_block")
    b.box(cx, cy, cz-3, cx, cy, cz+3, "stripped_dark_oak_log axis=z")
    for side in (-1, 1):            # the trestles
        for k in range(0, cy-1):
            for s in (-1, 1):
                b.set(cx + s*round(k*.42), cy-k, cz + side*3, "spruce_log")
        b.box(cx-3, 6, cz+side*3, cx+3, 6, cz+side*3, "spruce_log axis=x")
    paints = ("red", "gold", "green", "blue")
    for i in range(12):             # gondolas and lamps between the two rims
        a = i * math.pi / 6 + math.pi / 12
        x, y = cx + round(r*math.cos(a)), cy + round(r*math.sin(a))
        b.set(x, y, cz, "stripped_dark_oak_log axis=z")
        if i % 2:
            b.set(x, y-1, cz, "star_lantern hanging=true")
        elif y > 5:
            b.set(x, y-1, cz, "iron_chain axis=y")
            b.set(x, y-2, cz, paints[i//2 % 4] + "_gift_block")
        else:
            b.set(x, y-1, cz, paints[i//2 % 4] + "_gift_block")
    b.box(cx-3, 2, cz-1, cx+3, 2, cz+1, "spruce_planks")
    b.box(cx-3, 2, cz+2, cx+3, 2, cz+2, "spruce_stairs facing=north")
    for x in (cx-6, cx+6):
        b.lamp(x, cz+4, "candy")
    for x, side in ((8, "north"), (32, "north")):
        b.socket(x, 11, side, "stall_food" if x == 8 else "stall_gifts", "stall")
    b.socket(6, 27, "west", "stall_craft", "stall")
    b.socket(34, 27, "east", "stall_food", "stall")
    b.socket(29, 27, "south", "croupier")
    b.socket(11, 26, "south", "games", "game")
    b.border("candy")
    b.finish()


def fair_tent():
    """A big top: machines and tables inside, stalls along the way to it."""
    b = Build("fair_tent", 41, 21, 41)
    cx, cz = 20, 15
    sides = ("east", "south", "west")
    blob, strip = oval(20, 20, 19, 19, 2.2, .04), strips(b, *sides)
    b.ground(lambda x, z: blob(x, z) or strip(x, z), lambda x, z: min(spokes(b, *sides)(x, z), abs(math.hypot(x-cx, z-cz)-12.5) / 1.8))
    gates(b, "east", "west")
    stripe = lambda a: "red_wool" if int((a+math.pi)*10/math.pi) % 2 else "white_wool"  # noqa: E731
    for x in range(cx-11, cx+12):
        for z in range(cz-11, cz+12):
            r, a = math.hypot(x-cx, z-cz), math.atan2(z-cz, x-cx)
            if r <= 10.5:
                b.set(x, 1, z, "red_wool" if r < 3.5 or (abs(x-cx) < 2 and z > cz) else "spruce_planks")
            if 9.5 < r <= 10.5:
                door = abs(x-cx) < 2 and z > cz or abs(z-cz) < 2
                for y in range(2, 7):
                    if not door or y > 4:
                        b.set(x, y, z, stripe(a))
    top = b.cone(cx, cz, 7, 11, stripe, tip=2)
    for x in range(cx-1, cx+2):
        for z in range(cz-1, cz+2):
            b.set(x, top, z, "gold_block" if x == cx and z == cz else "white_wool_slab type=bottom")
    b.box(cx, 2, cz, cx, top-1, cz, "stripped_spruce_log axis=y")
    b.set(cx, top+1, cz, "star_lantern")
    for i in range(8):
        a = i * math.pi / 4 + math.pi / 8
        x, z = cx + round(8*math.cos(a)), cz + round(8*math.sin(a))
        b.box(x, 2, z, x, 9 if b.free(x, 9, z) else 8, z, "spruce_log")
        x, z = cx + round(5*math.cos(a)), cz + round(5*math.sin(a))
        y = next(y for y in range(8, 20) if not b.free(x, y, z))
        b.box(x, 8, z, x, y-1, z, "iron_chain axis=y")
        b.set(x, 7, z, HANGING)
    for side, (dx, dz) in DIR.items():
        b.set(cx+dx, 2, cz+dz, "spruce_stairs facing="+BACK[side])
        b.set(cx+dx, 5, cz+dz, LAMP)
        b.set(cx+dx, 6, cz+dz, "festive_garland facing="+side)
    # Three machines along the back, in front of a wall of lamps.
    for x in (cx-4, cx, cx+4):
        z = cz-8 if x == cx else cz-7
        b.box(x-1, 2, z-1, x+1, 4, z-1, "blue_toy_planks")
        b.set(x-1, 3, z-1, "redstone_lamp lit=false")
        b.set(x+1, 3, z-1, "redstone_lamp lit=false")
        b.set(x, 4, z-1, "redstone_lamp lit=false")
        b.set(x, 2, z, "aurora_slot_machine facing=south")
    for x in (cx-6, cx+5):
        b.set(x, 2, cz+4, "barrel facing=up")
        b.set(x+1, 2, cz+4, "hay_block axis=x")
        b.set(x, 3, cz+4, "candle candles=3 lit=true")
    b.set(cx-6, 2, cz-3, "cocoa_cauldron")
    b.set(cx+6, 2, cz-3, "jukebox")
    b.socket(13, 32, "south", "stall_food", "stall")
    b.socket(27, 32, "south", "croupier")
    b.socket(7, 25, "west", "stall_craft", "stall")
    b.socket(33, 25, "east", "stall_gifts", "stall")
    b.festoon(17, 23, 33, 7)
    b.border("candy", hedge=BOUGH)
    b.finish()


def market_square():
    """A village that lives round its market: the kiosk in the middle, the tree to one side."""
    b = Build("market_square", 39, 24, 39)
    sides = ("north", "east", "south", "west")
    blob, strip = oval(19, 19, 18, 18, 2.6, .04), strips(b, *sides)
    ring = lambda x, z: abs(max(abs(x-19), abs(z-19)*1.05) - 8) / 2.4  # noqa: E731
    b.ground(lambda x, z: blob(x, z) or strip(x, z), lambda x, z: min(spokes(b, *sides)(x, z), ring(x, z)))
    streets(b)
    b.socket(19, 24, "north", "kiosk", priority=9)
    b.tree(8, 8, 18, 5)
    for x, z, box in ((5, 11, "red"), (11, 10, "blue"), (8, 13, "gold"), (12, 7, "green")):
        b.set(x, 2, z, box + "_gift_block")
    b.set(10, 2, 12, SURPRISE)
    b.set(5, 2, 8, SURPRISE)
    b.bell(23, 28)
    b.socket(28, 9, "north", "stall_food", "stall")
    b.socket(30, 12, "east", "stall_gifts", "stall")
    b.socket(30, 27, "east", "stall_craft", "stall")
    b.socket(27, 30, "south", "stall_food", "stall")
    b.socket(12, 30, "south", "croupier")
    b.socket(8, 25, "west", "stall_gifts", "stall")
    b.bench(13, 27, "north")
    b.set(16, 2, 9, "festive_snowman facing=south")
    b.set(24, 2, 12, "festive_snowman facing=south")
    for x, z in ((13, 13), (25, 13), (13, 25), (25, 25)):
        b.lamp(x, z, "green")
    b.border("green")
    b.finish()


def high_street():
    """One long street with stalls on both sides, houses behind them, and the kiosk where it widens."""
    b = Build("high_street", 25, 24, 49)
    mid = 12
    width = lambda z: 8.6 + 3.2*math.exp(-((z-23)/8.)**2) + .5*math.sin(z*.8)  # noqa: E731
    doors = {(0, 9): "west", (24, 9): "east", (0, 40): "west", (24, 40): "east", (0, 24): "west", (24, 24): "east"}
    inside = lambda x, z: abs(x-mid) <= width(z) or any(abs(z-dz) <= 3 for _, dz in doors)  # noqa: E731
    def path(x, z):
        street = abs(x-mid) / 2.9 if abs(z-24) > 7 else max(0, abs(abs(x-mid)-6.6) / 2.1)
        return min([street, max(abs(x-mid)/7, abs(abs(z-24)-6)/2)] + [abs(z-dz)/1.9 for _, dz in doors])
    b.ground(inside, path)
    b.p.link((mid, 2, 0), "north", "fair", priority=100)
    b.p.link((mid, 2, 48), "south", "stable_road", priority=20)
    for (x, z), side in doors.items():
        b.p.link((x, 2, z), side, "homes" if z != 24 else "merchant" if side == "east" else "workshop", priority=30)
    b.socket(mid, 28, "north", "kiosk", priority=9)
    b.tree(mid, 9, 15, 4)
    for x, z, box in ((10, 10, "red_gift_block"), (13, 11, "gold_gift_block"), (14, 8, "green_gift_block"), (11, 11, SURPRISE), (10, 8, SURPRISE)):
        b.set(x, 2, z, box)
    pools = ("stall_food", "stall_gifts", "stall_craft")
    for i, (z, side) in enumerate(((32, "west"), (33, "east"), (15, "west"), (4, "east"), (4, "west"))):
        b.socket(mid + (4 if side == "east" else -4), z, side, pools[i % 3], "stall")
    b.socket(mid+4, 15, "east", "croupier")
    b.festoon(mid-4, mid+4, 36, 7)
    b.festoon(mid-4, mid+4, 44, 7)
    b.bell(mid, 31)
    for x in (4, 20):
        b.lamp(x, 20, "green")
        b.lamp(x, 29, "green")
    b.set(9, 2, 15, "festive_snowman facing=south")
    b.border("green")
    b.finish()


def streets(b):
    for side, pool in dict(north="fair", east="market_road", west="rocket_road", south="stable_road").items():
        x, z = {"north": (b.w//2, 0), "south": (b.w//2, b.d-1), "west": (0, b.d//2), "east": (b.w-1, b.d//2)}[side]
        b.p.link((x, 2, z), side, pool, priority=100 if pool == "fair" else 20)


def build(piece):
    global PIECE
    PIECE = piece
    for name, (_, *rest) in STALLS.items():
        stall(name, *rest)
    for make in (croupier, kiosk_slots, kiosk_cocoa, kiosk_music, gallery, striker, arcade, pen, fort, theatre, fireside,
                 fair_lane, fair_rink, fair_carousel, fair_wheel, fair_tent, market_square, high_street):
        make()


def pools(pool):
    """Weights: how often each kind turns up."""
    for group in ("food", "gifts", "craft"):
        pool("stall_"+group, {V+"stall_"+name: 1 for name, (g, *_) in STALLS.items() if g == group})
    pool("croupier", {V+"stall_croupier": 1})
    pool("kiosk", {V+"kiosk_slots": 3, V+"kiosk_cocoa": 1, V+"kiosk_music": 1})
    pool("games", {V+"game_gallery": 3, V+"game_striker": 3, V+"game_arcade": 2})
    pool("sights", {V+"sight_reindeer": 3, V+"sight_fort": 2, V+"sight_theatre": 2, V+"sight_fireside": 2})


FAIRS = {V+"fair_lane": 3, V+"fair_rink": 3, V+"fair_carousel": 3, V+"fair_wheel": 3, V+"fair_tent": 3}
SQUARES = {V+"market_square": 3, V+"high_street": 3}
# Pieces with a Christmas tree in them: what lies at the marked places under it is drawn anew for every village.
TREES = {"holiday_fair/village_square_tree", V+"market_square", V+"high_street", V+"fair_rink"}
