"""The raiders' gear: item icons, the war banner, and block models that borrow vanilla's own wood, stone and ice wherever they can.

Rules for the blocks: no outlines, few colors of nearly the same brightness, one texture pixel per model pixel.
Rules for the icons: 6 to 12 colors in clusters, light from the upper left, and a rim in the thing's own dark tone.
"""
import sys
from pathlib import Path
from random import Random
from PIL import Image, ImageDraw

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "assets"))
import chest  # noqa: E402
sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "textures"))
import surfaces  # noqa: E402
from boxmodel import SIDES, box, boxes, turned  # noqa: E402

INK, IRON, EDGE, FROST = "#2c333d", "#4a525b", "#747f87", "#a7b6bd"
DEEP, AZURE, MINT, WHITE = "#39505f", "#5a8ba8", "#98c8d4", "#dbe6e8"
OAK, GRAIN, BRASS, GOLD = "#4a3424", "#7c5a3b", "#a9803f", "#d3b46d"


def rgb(h):
    return tuple(int(h[i:i+2],16) for i in (1,3,5)) + (255,)


def drawn(rows, colors, size=16):
    """A picture from rows of letters; a dot stays empty."""
    im = Image.new("RGBA", (size,size))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != ".":
                im.putpixel((x,y), rgb(colors[c]))
    return im


# Cool gray stone: r and s are its rim, f is rime, g is cut into it, and h is the lower lip of a cut, where the light catches.
STONE = dict(r="#252b33", s="#3b424c", d="#454e59", a="#525b66", b="#6b7580", c="#87929c", g="#2f3640", h="#8f9ba6", f="#b9ced5")
# What is left of each slab, where its sign begins, and the sign: a flame over its hearth, three pylons, a sword, a wave that spreads from one blow.
TABLETS = {
    "hearth": ([
        "................",
        "...ssssss.......",
        "..sffccccs......",
        "..sfccbbbbs.....",
        ".sccbbbbbbbs....",
        ".scbbbbbbbbass..",
        ".scbbbbbbbbbbbs.",
        ".sbbbbbbbbbbbar.",
        "..sbbbbbbbbbbar.",
        "..sbbbbbbbbbbar.",
        ".sbbbbbbbbbbbar.",
        ".sbbbbbbbbbbaar.",
        ".saabbbbbaaaar..",
        ".rdddaaaaddddr..",
        "..rrdddddddrr...",
        "....rrrrrrr....."],
        (4,3), ["...g...", "..gg...", "..ggg..", ".gghgg.", ".gh.gg.", ".gg.gg.", "..ggg..", ".......", "ggggggg"]),
    "pylons": ([
        "................",
        "....ssss..sss...",
        "..ssffccsscccs..",
        "..sffcbbbbbbbbs.",
        "..sfcbbbbbbbbbr.",
        "..scbbbbbbbbbbr.",
        "..scbbbbbbbbbar.",
        "...sbbbbbbbbbar.",
        "...sbbbbbbbbbar.",
        "..scbbbbbbbbbar.",
        "..sbbbbbbbbbbar.",
        "..sbbbbbbbbaar..",
        "..sabbbbbbaar...",
        "..rdaaaaaddr....",
        "..rddddddrr.....",
        "...rrrrrr......."],
        (4,4), ["...g...", "...g...", "g..g..g", "g..g..g", "g..g..g", "g..g..g", ".......", "ggggggg"]),
    "embers": ([
        "................",
        ".......sssss....",
        ".sss.ssffcccs...",
        ".sfcsffcbbbbbs..",
        ".sfccccbbbbbbbs.",
        ".scbbbbbbbbbbar.",
        ".scbbbbbbbbbbar.",
        ".sbbbbbbbbbbar..",
        ".sbbbbbbbbbbar..",
        ".sabbbbbbbbbbar.",
        "..sabbbbbbbbbar.",
        "...sabbbbbbbbar.",
        "...rdabbbbbaaar.",
        "....rdaaaaaaddr.",
        "....rddddddddr..",
        ".....rrrrrrrr..."],
        (3,3), [".......gg", "......ggg", ".....ggg.", "g...ggg..", "gg.ggg...", ".gggg....", "..ggg....", ".gg.gg...", "gg...gg.."]),
    "nova": ([
        ".........sss....",
        ".....sssscccs...",
        "....sfcccbbbbs..",
        "...sffcbbbbbbbs.",
        "..sffcbbbbbbbar.",
        ".sffcbbbbbbbbar.",
        ".sfcbbbbbbbbbar.",
        ".scbbbbbbbbbar..",
        ".sbbbbbbbbbbar..",
        ".sbbbbbbbbbbbar.",
        ".sbbbbbbbbbbbar.",
        ".sabbbbbbbbbaar.",
        ".raaaabbbbaaadr.",
        ".rdddaaaaaddddr.",
        "..rrrddddddrrr..",
        ".....rrrrrr....."],
        (4,3), ["..ggg..", ".g...g.", "g..g..g", "g.ggg.g", "g..g..g", ".g...g.", "..ggg.."]),
}


def tablet(slab, corner, sign):
    """A broken piece of stone with a sign carved in it."""
    im = drawn(slab, STONE)
    cut = {(corner[0]+x, corner[1]+y) for y, row in enumerate(sign) for x, c in enumerate(row) if c == "g"}
    for at in cut:
        im.putpixel(at, rgb(STONE["g"]))
    for x, y in cut:
        if not cut & {(x-1,y+1), (x,y+1), (x+1,y+1)}:
            im.putpixel((x,y+1), rgb(STONE["h"]))
    return im


# Slim limbs of cold iron with a piece of ice where they meet, and a stock of dark spruce: broad and in two tones as far as the drawn string is held (12,12), and right behind that
# a slim, darker grip. The lower limb mirrors the upper one, so the light from the upper left falls right on both.
CROSSBOW = [
    "............mk..",
    "........dmllwk..",
    "......dmlmmmkk..",
    "...GGmlmkkkk....",
    "...GWgmk........",
    "..dmggLSK.......",
    "..mlmLLSLK......",
    ".dlmkSLDLSK.....",
    ".mmk.KLLDLSK....",
    ".lmk..KSLDLSK...",
    ".lmk...KSLDSK...",
    ".lmk....KSLSK...",
    "mwkk.....KKKDK..",
    "kkk.........KSK.",
    "............KDSK",
    ".............KK."]
CROSSBOW_COLORS = dict(k="#2f4f5e", d="#456c7e", m="#6590a4", l="#8fb4c2", w="#c0dbe1", K="#1d140d", S="#4a3323", L="#634732", D="#38261a", g="#3b8297", G="#6fbecb", W="#d5f3f3", a="#46535b", b="#66757d", c="#8c9ca3")
# The upper half of the string, from the limb to where it is held; the lower half mirrors it. It runs where the game's own crossbow has it.
STRINGS = {
    "standby": [(12, 3), (11, 4), (10, 5), (9, 6), (8, 7)],
    "pulling_0": [(12, 3), (12, 4), (11, 5), (10, 6), (10, 7), (9, 8), (9, 9)],
    "pulling_1": [(12, 3), (12, 4), (11, 5), (11, 6), (11, 7), (11, 8), (10, 9), (10, 10)],
    "pulling_2": [(12, y) for y in range(3, 13)],
}
BOLT = [
    "................",
    "................",
    "..wW............",
    "..Wii...........",
    "..ittT..........",
    "....TtT.........",
    ".....TtT........",
    "......TtT.......",
    ".......TtT......",
    "........TtT.....",
    ".........Tff....",
    "..........fi...."]
BOLT_COLORS = dict(w="#f0fafa", W="#cbe6ea", i="#7db9c6", t="#a08558", T="#6a5335", f="#b9ccd0")
ROCKET = [
    "YYr.............",
    "YRRRk...........",
    "rRoRRk..........",
    ".kRRYYk.........",
    "..kRYRRk........",
    "...kkRRk........",
    "....kRkt........",
    "......ktT.......",
    ".......tTt......",
    "........tTt.....",
    ".........tTt....",
    "..........tt...."]
ROCKET_COLORS = dict(r="#7e2b23", R="#a8453a", o="#c26452", k="#4b1c17", Y="#c49d55", t="#2b1f18", T="#6d5a40")


def crossbow(stage):
    """The states of the game's own crossbow: at rest, drawn in three steps, and loaded with an arrow or a rocket. Only the string and the load change from one to the next."""
    im = drawn(CROSSBOW, CROSSBOW_COLORS)
    for i, (x, y) in enumerate(STRINGS.get(stage, STRINGS["pulling_2"])):
        tone = "c" if x-y < 2 else "a" if i < 2 else "b"                            # dark at the limb, pale where it lies on the stock
        for at in ((x,y), (y,x)):
            im.putpixel(at, rgb(CROSSBOW_COLORS[tone]))
    if stage in ("arrow", "firework"):
        im.alpha_composite(drawn(BOLT, BOLT_COLORS) if stage == "arrow" else drawn(ROCKET, ROCKET_COLORS))
    return im


def crossbow_states(ref):
    """The item definition of the game's own crossbow, with our pictures in it."""
    return dict(type="minecraft:select", property="minecraft:charge_type",
                cases=[dict(when="arrow", model=ref("_arrow")), dict(when="rocket", model=ref("_firework"))],
                fallback=dict(type="minecraft:condition", property="minecraft:using_item", on_false=ref(""),
                              on_true=dict(type="minecraft:range_dispatch", property="minecraft:crossbow/pull",
                                           entries=[dict(threshold=0.58, model=ref("_pulling_1")), dict(threshold=1.0, model=ref("_pulling_2"))],
                                           fallback=ref("_pulling_0"))))


# A sheet like the game's filled map: the raiders' snow, their woods, a frozen river, and a red cross where they sit.
RAIDER_MAP = [
    "....tttttt......",
    ".tttPPPPPPttttt.",
    "tPPPpssssPPPPPt.",
    "tPsssssSspFFsPT.",
    "tpsFFsssSsfFFpT.",
    "tPFFfsssssffFPT.",
    ".tffsXXssXXfspT.",
    ".tpsssXXXXsssPT.",
    ".tPSsssXXsssspT.",
    ".tPSSsXXXXssspT.",
    "tPsSsXXssXXsFPT.",
    "tPbbSssssssFFPT.",
    "tpbbbbbssFfFfpT.",
    "tPPpPbbbbbffPPT.",
    ".TTTTPPppPPTTT..",
    ".....TTTTTT....."]
RAIDER_MAP_COLORS = dict(t="#8a7350", T="#5f4c38", P="#efe3c2", p="#cdb88c", s="#d3dad3", S="#aebdbc", F="#4f6b52", f="#374f40", X="#a32a24", b="#5b86a0")
# Two towers with roofs of ice and a gate, in the size and the black outline of the game's own markers.
OUTPOST_MARK = [
    ".kk..kk.",
    "kIikkIik",
    "kIikkIik",
    "kssSSssk",
    "kSssssSk",
    "kSsKKsSk",
    "kSsKKsSk",
    "kkkkkkkk"]
OUTPOST_MARK_COLORS = dict(k="#000000", I="#b9dde6", i="#6fa6bd", s="#7d8891", S="#565f69", K="#1d2229")


def items():
    for key, parts in TABLETS.items():
        yield "tablet_"+key, tablet(*parts)
    yield "frost_raider_explorer_map", drawn(RAIDER_MAP, RAIDER_MAP_COLORS)
    yield "frost_piercing_crossbow", crossbow("standby")
    for stage in ("pulling_0", "pulling_1", "pulling_2", "arrow", "firework"):
        yield "frost_piercing_crossbow_"+stage, crossbow(stage)
    for key in ("vault_key","glacial_aegis","hearthfire_blade"):
        im = Image.new("RGBA", (16,16))
        d = ImageDraw.Draw(im)
        if key == "vault_key":
            d.line((1,14,10,5), OAK, 4)
            d.line((1,13,10,4), GOLD, 2)
            for x in (2,5):
                d.line((x,14-x,x+2,16-x), BRASS, 2)
            for r, col in enumerate((INK, EDGE, WHITE, DEEP, MINT)):
                d.polygon([(11,r),(15-r,4),(11,8-r),(7+r,4)], col)
            d.rectangle((10,3,12,5), MINT)
            d.point((11,4), WHITE)
        elif key == "glacial_aegis":
            for i,c in enumerate((INK, FROST, IRON, DEEP)):
                d.polygon([(1+i,2+i),(7,i),(14-i,2+i),(13-i,10),(7,15-i),(2+i,10)],c)
            d.line((7,2,7,13), MINT, 2)
            d.line((3,4,12,10), AZURE, 2)
            d.line((3,10,12,4), AZURE, 2)
            d.polygon([(7,3),(11,7),(7,11),(4,7)], WHITE, MINT)
            d.line((7,6,7,8), AZURE)
            for x in (2,13):
                d.point((x,3), WHITE)
        else:
            d.line((1,14,6,9), INK, 4)
            d.line((1,14,6,9), GRAIN, 2)
            d.polygon([(4,9),(11,2),(15,0),(14,5),(7,12)], INK)
            d.polygon([(5,9),(12,2),(14,1),(13,5),(7,11)], "#bd5630")
            d.line((5,9,13,1), GOLD)
            d.line((7,9,12,4), "#d68b40")
            d.line((2,7,8,13), INK, 4)
            d.line((2,7,8,13), BRASS, 2)
            d.rectangle((4,9,6,11), GOLD, "#a94f2f")
            d.rectangle((0,13,2,15), GOLD, BRASS)
        yield key, im


def smooth(rng, cell):
    """Tiling noise in 0..1 on a 16 px tile."""
    g = 16 // cell
    grid = [[rng.random() for _ in range(g)] for _ in range(g)]
    def at(x, y):
        gx, gy = x / cell, y / cell
        tx, ty = gx % 1, gy % 1
        a = grid[int(gy) % g][int(gx) % g] * (1 - tx) + grid[int(gy) % g][(int(gx) + 1) % g] * tx
        b = grid[(int(gy) + 1) % g][int(gx) % g] * (1 - tx) + grid[(int(gy) + 1) % g][(int(gx) + 1) % g] * tx
        return a * (1 - ty) + b * ty
    return at


def worn_iron():
    """The grey of the war chest as a tile, for bolts, blades and brackets."""
    ramp = [rgb(c) for c in ("#69706f", "#747b7b", "#7f8786", "#8a9291", "#969e9c")]
    im, rng = Image.new("RGBA", (16,16)), Random(41)
    big, small = smooth(rng, 8), smooth(rng, 2)
    for y in range(16):
        for x in range(16):
            im.putpixel((x,y), ramp[max(0, min(4, int(2.5 + (big(x,y) - 0.5) * 2.6 + (small(x,y) - 0.5) * 2.2)))])
    return im


CRACKS = [[[(4,0),(5,3),(4,5),(7,8),(6,11),(8,13),(8,15)], [(7,8),(10,7),(12,4),(15,3)], [(6,11),(3,12),(0,14)]],
          [[(0,5),(3,6),(5,9),(9,9),(11,12),(15,13)], [(9,9),(10,5),(8,2)]],
          [[(12,0),(11,4),(8,6),(8,9),(4,11),(3,15)], [(8,9),(12,11)]]]


def cracked_ice(index):
    """Packed ice that has started to give way: the same pale blue with slanting glints, and hairlines only one shade deeper."""
    ramp = [rgb(c) for c in ("#7ba3f3", "#84acf8", "#90b6fb", "#9ec1fd", "#c2d8fe")]
    im, rng = Image.new("RGBA", (16,16)), Random(60 + index)
    soft = smooth(rng, 8)
    for y in range(16):
        for x in range(16):
            band = (x + y + index * 3) % 8                                           # streaks slant upwards, the way they do on packed ice
            v = 1.5 + (soft(x,y) - 0.5) * 1.6 + (0.9 if band in (2,3) else 0.3 if band == 4 else -0.4) + rng.uniform(-0.35, 0.35)
            if band == 3 and (x * 3 + y + index) % 11 < 3:
                v = 4
            im.putpixel((x,y), ramp[max(0, min(4, round(v)))])
    lines = Image.new("L", (16,16))
    d = ImageDraw.Draw(lines)
    for path in CRACKS[index]:
        d.line(path, 255)
    for y in range(16):
        for x in range(16):
            if lines.getpixel((x,y)):
                im.putpixel((x,y), rgb("#658bdb" if rng.random() < 0.7 else "#7097e6"))
            elif x and y and lines.getpixel((x-1,y-1)) and rng.random() < 0.5:
                im.putpixel((x,y), ramp[3])
    return im


BANNER = """
hh................hh
hhh..............hhh
ihhh............hhhi
ihhh............hhhi
.ihhh..........hhhi.
.iihh..........hhii.
..ihhh........hhhi..
..iihh........hhii..
...ihhh......hhhi...
...iihh......hhii...
....ihhwwwwwwhhi....
....iihwwwwwwhii....
.....iwwwwwwwwi.....
.....wwwwwwwwww.....
.....wwwwwwwwww.....
.....swwwwwwwws.....
.....seewwwwees.....
.....seeewweees.....
.....sswwwwwwss.....
......swwoowws......
..b....wwowww....b..
.bbb...wwwwww...bbb.
..bbb..s.ww.s..bbb..
...bbb........bbb...
.....bbb....bbb.....
.......bbbbbb.......
.......bbbbbb.......
.....bbb....bbb.....
...bbb........bbb...
..bbb..........bbb..
.bbb............bbb.
..b..............b..
""".split()
INKS = dict(h="#83b3c3", i="#648fa4", w="#c6cbce", s="#a3abb1", e="#2f3b47", o="#46535f", b="#b4bbc0")


def banner():
    """The raiders' colours after concept 24, one pixel to a pixel: faded slate cloth, a plain skull with empty sockets under two horns of
    frost, thin crossed bones and a rimed hem in rags. Nothing is outlined, and nothing looks back at you."""
    im, rng = Image.new("RGBA", (32,48)), Random(24)
    hem = [43,43,44,42,40,38,38,40,42,45,46,46,44,41,39,38,40,42,44,44]
    fold = [0.98,1.03,1.05,1.02,0.98,0.95,0.96,1.0,1.04,1.05,1.02,0.98,0.95,0.94,0.97,1.01,1.04,1.03,0.99,0.96]
    cloth, low, rime = rgb("#40556a"), rgb("#4c738a"), rgb("#86b9c8")
    for x in range(20):
        for y in range(hem[x]):
            down = max(0, min(1, (y - 18) / 14))
            c = [cloth[i] + (low[i] - cloth[i]) * down for i in range(3)]
            near = hem[x] - y                                                       # rime climbs the rags from the hem
            if near < 11:
                t = (1 - near / 11) ** 0.8
                c = [c[i] + (rime[i] - c[i]) * t for i in range(3)]
            f = fold[x] * rng.choice((0.965, 1, 1, 1.03))
            im.putpixel((x,y), tuple(int(v * f) for v in c) + (255,))
    for y, row in enumerate(BANNER):
        for x, key in enumerate(row):
            if key != ".":
                f = fold[x] * rng.choice((0.96, 1, 1, 1.02))
                im.putpixel((x, y + 1), tuple(min(255, int(v * f)) for v in rgb(INKS[key])[:3]) + (255,))
    return im


def icicles(seed):
    """A cluster of icicles hanging from the top edge: glassy core, bright left rim, dark right rim, a drip of light at the tip."""
    rng = Random(seed)
    im = Image.new("RGBA", (16,16))
    for cx, length, half in rng.sample([(3,9,1.6),(7,15,2.4),(12,11,1.9),(10,6,1.2),(5,5,1.1)], 4):
        length -= rng.randrange(3)
        for y in range(length):
            w = half * (1 - y / length) ** 0.75
            for x in range(16):
                d = x - cx
                if abs(d) <= w + 0.2:
                    c = "#eafcff" if d <= -w + 0.7 else "#6fb4dc" if d >= w - 0.5 else "#a9dcf2" if (y + x) % 5 else "#cdf1fb"
                    im.putpixel((x,y), tuple(int(c[i:i+2],16) for i in (1,3,5)) + (255,))
        im.putpixel((cx, length - 1), (244,255,255,255))
    for x in range(16):
        if rng.random() < 0.8:
            im.putpixel((x,0), (222,246,255,255))
    return im


MATERIALS = dict(wood="minecraft:block/spruce_planks", post="minecraft:block/stripped_spruce_log", log="minecraft:block/stripped_spruce_log_top",
                 dark="minecraft:block/dark_oak_planks", iron="frostbound:block/worn_iron", steel="minecraft:block/anvil",
                 ice="minecraft:block/packed_ice", deep="minecraft:block/blue_ice", brick="minecraft:block/deepslate_bricks",
                 tile="minecraft:block/deepslate_tiles", string="minecraft:block/white_wool", banner="frostbound:block/war_banner")


def model(*elements, particle="wood", **extra):
    """A block model from boxmodel elements. Only the materials it uses end up in it."""
    flat = [e for item in elements for e in (item if isinstance(item, list) else [item])]
    used = {f["texture"][1:] for e in flat for f in e["faces"].values()}
    return dict(parent="minecraft:block/block", textures=dict(particle=MATERIALS[particle], **{k: MATERIALS[k] for k in sorted(used)}),
                elements=flat, **extra)


def banner_model():
    cloth = {"from":[-2,-16,13.5], "to":[18,30,13.5], "faces":dict(north=dict(uv=[0,0,10,15.334], texture="#banner"),
                                                                 south=dict(uv=[10,0,0,15.334], texture="#banner"))}
    return model(boxes("post", (-4,29,12), (20,31,14), east="log", west="log"), cloth, box("steel", (0,28,13), (2,32,16)), box("steel", (14,28,13), (16,32,16)),
                 display=dict(gui=dict(rotation=[0,180,0], translation=[0,-3,0], scale=[0.32]*3), fixed=dict(rotation=[0,0,0], translation=[0,-3,0], scale=[0.4]*3),
                              **{f"firstperson_{hand}hand": dict(rotation=[0,150,0], translation=[0,2,-2], scale=[0.26]*3) for hand in ("right", "left")}))


def rack_models():
    """Concept 8: a trough and two rails between squat posts. The weapons themselves are drawn by the game."""
    frame = [box("wood", (0,0,7), (16,2,15)), box("wood", (0,2,6), (16,4,8)), box("post", (0,9,13), (16,12,15))]
    def post(x):
        return [box("post", (x,0,11), (x+3,13,16), up="log"), box("post", (x,0,5), (x+3,5,11), up="log")]
    return dict(weapon_rack=model(*frame), weapon_rack_post_left=model(post(13)), weapon_rack_post_right=model(post(0)),
                weapon_rack_inventory=model(*frame, post(13), post(0)) | dict(parent="minecraft:block/thin_block"))


def flatten(items):
    return [e for item in items for e in (item if isinstance(item, list) else [item])]


def raised(element, by):
    e = dict(element)
    for key in ("from", "to"):
        e[key] = [e[key][0], e[key][1] + by, e[key][2]]
    if "rotation" in e:
        o = e["rotation"]["origin"]
        e["rotation"] = dict(e["rotation"], origin=[o[0], o[1] + by, o[2]])
    return e


def ballista():
    """A heavy crossbow on a turning post, in three parts: the foot stays, the fork on it turns, and the bow tilts in the fork about the pin at y 12.
    It aims north, the bow is swept back and strung."""
    foot = [boxes("wood", (1,0,1), (15,2,15)), box("post", (5,2,5), (11,8,11))]
    mount = [box("steel", (4,7,4.5), (12,9,11.5)), box("steel", (4,9,6), (5.8,12.8,10)), box("steel", (10.2,9,6), (12,12.8,10)), box("iron", (3.4,11.2,7.2), (12.6,12.6,8.8))]      # the string passes over it
    bow = [raised(e, 2) for e in flatten([
                boxes("dark", (6,9,-4), (10,12,20)), boxes("post", (7,12,-5), (9,13,15)), box("steel", (5,9,16), (11,13,18)),
                box("post", (5,10,-5), (11,13,-1)), box("post", (-3,10,-3), (5,12,0)), box("post", (11,10,-3), (19,12,0)),
                box("post", (-8,10,0), (-3,12,3)), box("post", (19,10,0), (24,12,3)), box("iron", (-9,9,2), (-7,13,4)), box("iron", (23,9,2), (25,13,4)),
                turned(box("string", (-8,11,3), (8,11.5,3.5)), "y", -22.5, (-8,11,3)), turned(box("string", (8,11,3), (24,11.5,3.5)), "y", 22.5, (24,11,3)),
                boxes("post", (7.5,13,-8), (8.5,14,12)), box("ice", (7,12.5,-12), (9,14.5,-8)), box("deep", (7.5,13,-14), (8.5,14,-12)),
                box("iron", (2,9,12), (6,10,13)), box("iron", (10,9,12), (14,10,13))])]
    return [flatten(foot), mount, bow]


def ballista_models():
    parts = ballista()
    return dict(ice_ballista_mount=model(*parts[1]), ice_ballista_bow=model(*parts[2]), ice_ballista_inventory=model(*flatten(parts)))


def fixtures():
    spikes = [box("deep", (x,16,z), (x+2,22,z+2)) for x in (3,7,11) for z in (3,7,11)] + \
             [box("ice", (x,22,z), (x+1,27,z+1)) for x in (3,8,12) for z in (4,7,12)]
    plate = [box("brick", (0,0,0), (16,15,16)), box("tile", (0,15,0), (16,16,16))]
    holes = [dict(box("steel", (x,16,z), (x+2,16.05,z+2), faces=("up",))) for x in (3,7,11) for z in (3,7,11)]
    return {
        "ice_ballista": [model(*ballista()[0])], "war_banner": [banner_model()],
        # both traps are ordinary masonry until you look closely
        "ice_dart_trap": [model(box("brick", (0,0,0), (16,16,16), cull=SIDES), box("steel", (4,4,-0.5), (12,12,0), faces=("north","east","west","up","down")),
                                box("deep", (6,6,-1), (10,10,-0.5), faces=("north","east","west","up","down")), particle="brick")],
        "frost_spike_trap": [model(*plate, holes, particle="tile"), model(*plate, holes, spikes, particle="tile")],
        "vault_key_pedestal": [model(box("brick", (1,0,1), (15,4,15)), box("tile", (3,4,3), (13,10,13)), box("brick", (2,10,2), (14,13,14)),
                                     box("ice", (4,13,4), (12,14,12)), box("iron", (7,14,7), (9,19,9)), box("iron", (6,19,7), (10,22,9)),
                                     box("iron", (9,15,7.5), (11,16,8.5)), particle="brick")],
    }


def paint(root, blocks, weapons, tablets, write):
    def save(folder, name, im):
        path = root / f"textures/{folder}/{name}.png"
        path.parent.mkdir(exist_ok=True, parents=True)
        (surfaces.finish(im, name) if folder == "block" else im).save(path)
    def ref(path):
        return {"type":"minecraft:model", "model":"frostbound:"+path}

    for name, im in items():
        save("item",name,im)
        parent = "minecraft:item/handheld" if name == weapons[0] else "minecraft:item/generated"
        if name.startswith(weapons[2]):
            parent = "minecraft:item/crossbow" if name == weapons[2] else "frostbound:item/"+weapons[2]
        model = dict(parent=parent, textures=dict(layer0="frostbound:item/"+name))
        write(root / f"models/item/{name}.json", model)
        if name.startswith(weapons[2]+"_"):                                         # a state, not an item of its own
            continue
        obj = crossbow_states(lambda state: ref("item/"+name+state)) if name == weapons[2] else ref("item/"+name)
        if name == "glacial_aegis":
            display = {f"firstperson_{side}hand":dict(rotation=[0,0,0], translation=[-6,4,1], scale=[1.25]*3)
                       for side in ("left","right")}
            write(root / f"models/item/{name}_blocking.json", dict(model, display=display))
            obj = dict(type="minecraft:condition", property="minecraft:using_item",
                       on_true=ref("item/"+name+"_blocking"), on_false=obj)
        write(root / f"items/{name}.json",dict(model=obj))
    save("map/decorations", "frost_raider_outpost", drawn(OUTPOST_MARK, OUTPOST_MARK_COLORS, 8))
    chest.export(root)
    save("block", "worn_iron", worn_iron())
    save("block", "war_banner", banner())
    for i in range(3):
        save("block", f"cracked_glacial_wall_{i}", cracked_ice(i))
        for flip in ("", "_mirrored"):
            write(root / f"models/block/cracked_glacial_wall_{i}{flip}.json", dict(parent=f"minecraft:block/cube{flip}_all",
                  textures=dict(all=f"frostbound:block/cracked_glacial_wall_{i}")))
    write(root / "blockstates/cracked_glacial_wall.json", dict(variants={"": [
        dict(model=f"frostbound:block/cracked_glacial_wall_{i}{flip}") for i in range(3) for flip in ("", "_mirrored")]}))
    for i, seed in enumerate((4, 11, 23)):
        save("block", f"icicle_{i}", icicles(seed))
        write(root / f"models/block/icicle_{i}.json", dict(parent="minecraft:block/cross", textures=dict(cross=f"frostbound:block/icicle_{i}")))
    write(root / "blockstates/mine_icicle.json", dict(variants={"": [dict(model=f"frostbound:block/icicle_{i}") for i in range(3)]}))
    # drawn by a renderer or not at all: the model only names the particles
    for name, particle in (("outpost_vault_chest", "steel"), ("squall_emitter", "ice"), ("outpost_sentry", "ice")):
        write(root / f"models/block/{name}.json", dict(textures=dict(particle=MATERIALS[particle])))
        write(root / f"blockstates/{name}.json", dict(variants={"": dict(model="frostbound:block/"+name)}))
    facings = list(enumerate(("north","east","south","west")))
    for name, m in rack_models().items():
        write(root / f"models/block/{name}.json", m)
    parts = []
    for i, d in facings:
        parts.append(dict(when=dict(facing=d), apply=dict(model="frostbound:block/weapon_rack", y=i*90)))
        for side in ("left","right"):
            parts.append(dict(when={"facing":d, side:"false"}, apply=dict(model=f"frostbound:block/weapon_rack_post_{side}", y=i*90)))
    write(root / "blockstates/weapon_rack.json", dict(multipart=parts))
    for name, states in fixtures().items():
        for suffix, m in zip(("", "_extended"), states):
            write(root / f"models/block/{name}{suffix}.json", m)
        write(root / f"blockstates/{name}.json", dict(variants={
            f"facing={d},phase={phase}": dict(model="frostbound:block/"+name+("_extended" if len(states) > 1 and phase == 1 else ""), y=i*90)
            for i, d in facings for phase in range(4)}))
    # the ballista in the hand is all three parts, and the two that move are drawn by its renderer
    for name, m in ballista_models().items():
        write(root / f"models/block/{name}.json", m)
        if name != "ice_ballista_inventory":
            write(root / f"items/{name}.json", dict(model=ref("block/" + name)))
    for name, item in dict(weapon_rack="weapon_rack_inventory", cracked_glacial_wall="cracked_glacial_wall_0", war_banner="war_banner",
                           ice_ballista="ice_ballista_inventory", ice_dart_trap="ice_dart_trap", frost_spike_trap="frost_spike_trap").items():
        write(root / f"items/{name}.json", dict(model=ref("block/"+item)))
    known = {"outpost_vault_chest", "squall_emitter", "outpost_sentry", "mine_icicle", "cracked_glacial_wall", "weapon_rack", *fixtures()}
    assert known == set(blocks), known ^ set(blocks)
