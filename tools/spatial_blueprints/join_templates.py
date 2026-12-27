"""Joins the fences, panes, bars, walls and corner stairs of every structure template the way the game does.

The parts of a village are placed exactly as they are written down: the game does not look at their neighbours again. So a pane without its arms stays a thin post for good, a fence keeps an
arm toward a flower pot, and the corner of a roof stays a notch. This works out from the neighbours what each of them has to be. Run it last, after any generator; it changes nothing the second
time. The game test templates_joined compares every template with what the game itself says.

    python -I tools/spatial_blueprints/join_templates.py [--check] [folder or file ...]
"""
import gzip
import io
import os
import struct
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import fix_palette_26_4 as nbt

WAYS = {"north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0)}
BACK = {"north": "south", "south": "north", "west": "east", "east": "west"}
LEFT = {"north": "west", "west": "south", "south": "east", "east": "north"}
AIR = {"minecraft:air", "minecraft:cave_air", "minecraft:void_air", "minecraft:structure_void"}
# whatever has one of these in its name has no whole side to hold on to
THIN = ("_fence", "_wall", "_pane", "bars", "chain", "lantern", "torch", "candle", "carpet", "sign", "banner", "button", "lever", "rail", "ladder", "vine", "sapling", "flower", "tulip", "poppy", "fern", "bush",
        "pressure_plate", "plushie", "pot", "bell", "bed", "chest", "cauldron", "campfire", "anvil", "grindstone", "lectern", "head", "skull", "cake", "icicle", "string_light", "garland", "wreath", "bauble", "stocking",
        "hopper", "brewing", "stonecutter", "enchanting", "conduit", "rod", "web", "roots", "mushroom", "grass_plant", "short_grass", "daylight", "firework_rack", "clockwork_gear", "snowman", "jigsaw_", "water", "lava", "light")
WHOLE = ("mushroom_block", "mushroom_stem", "potato", "chiseled_bookshelf", "bedrock", "redstone_lamp", "sea_lantern", "jack_o_lantern", "glowstone", "lightning_block", "spotted", "_leaves", "holly_bush", "candlelit_glass", "composter", "_concrete", "_terracotta", "_wool", "_planks", "_bricks", "_block")
NEVER = ("minecraft:barrier", "minecraft:carved_pumpkin", "minecraft:jack_o_lantern", "minecraft:melon", "minecraft:pumpkin")          # Block.isExceptionForConnection, with vanilla's leaves and shulker boxes


def short(b):
    return b[0].split(":")[1]


def is_stairs(b):
    return b[0].endswith("_stairs")


def sturdy(b, side):
    """Whether the side of this block that looks that way is a whole one."""
    name, p = short(b), b[1]
    if b[0] in AIR or b[0] in OPEN:
        return False
    if name.endswith("_stairs"):
        shape, f = p.get("shape", "straight"), p.get("facing", "north")
        if side == f:
            return not shape.startswith("outer")
        return shape == "inner_left" and side == LEFT[f] or shape == "inner_right" and side == BACK[LEFT[f]]
    if name.endswith("_slab"):
        return p.get("type", "bottom") == "double"
    if name.endswith("_trapdoor"):
        return p.get("open") == "true" and side == BACK[p.get("facing", "north")]
    if name.endswith("_door"):
        f = p.get("facing", "north")
        if p.get("open") == "true":
            f = BACK[LEFT[f]] if p.get("hinge", "left") == "left" else LEFT[f]
        return side == BACK[f]
    if name.endswith("piston"):
        return p.get("extended") != "true" or side == BACK.get(p.get("facing"), "")
    if name == "snow":
        return p.get("layers") == "8"
    if any(w in name for w in WHOLE) and not name.endswith(("_wall", "_pane", "_fence")):
        return True
    return not any(w in name for w in THIN) and not name.endswith(("_plant", "crocus", "bellflower"))


OPEN = set()                   # blocks of ours that look whole by their name and are not; the test names them


def held(b, side):
    return sturdy(b, side) and b[0] not in NEVER and not (b[0].startswith("minecraft:") and b[0].endswith(("_leaves", "shulker_box")))


def gate(b, side):
    return b[0].endswith("_fence_gate") and (b[1].get("facing", "north") in ("north", "south")) != (side in ("north", "south"))


def fence(b, at):
    wood = "nether_brick" not in b[0]
    return {w: str(short(o).endswith("_fence") and ("nether_brick" not in o[0]) == wood or gate(o, w) or held(o, BACK[w])).lower() for w, o in at.items()}


def pane(b, at):
    return {w: str(short(o).endswith("_pane") or short(o).endswith("bars") or o[0].endswith("_wall") or held(o, BACK[w])).lower() for w, o in at.items()}


def covers(o, way):
    """Whether the underside of the block above lies on the whole arm of a wall that points that way, or on its post when there is no way."""
    name, p = short(o), o[1]
    if name.endswith("_slab"):
        return p.get("type", "bottom") != "top"
    if name.endswith("_stairs"):
        return p.get("half", "bottom") == "bottom"
    if name.endswith("_wall"):
        return p.get("up", "true") == "true" if way is None else p.get(way, "none") != "none"
    if name.endswith(("_fence", "_pane", "bars")):
        return way is not None and p.get(way, "false") == "true"
    return name != "snow" and all(sturdy(o, w) for w in WAYS)


def wall(b, at, above):
    arms = {w: ("tall" if covers(above, w) else "low") if o[0].endswith("_wall") or short(o).endswith(("_pane", "bars")) or gate(o, w) or held(o, BACK[w]) else "none" for w, o in at.items()}
    return arms


def post(arms, above):
    """Whether a wall has its thick post here, from its own arms and from what stands on it."""
    n, s, w, e = (arms[k] for k in ("north", "south", "west", "east"))
    if above[0].endswith("_wall") and above[1].get("up", "true") == "true":
        return "true"
    if n == s == w == e == "none" or (n == "none") != (s == "none") or (w == "none") != (e == "none"):
        return "true"
    if n == s == "tall" or w == e == "tall":
        return "false"
    name = short(above)
    on_top = any(k in name for k in ("torch", "sign", "banner", "tripwire", "pressure_plate", "cactus_flower"))                      # the tag wall_post_override
    return str(on_top or covers(above, None)).lower()


def corner(b, look):
    f, half = b[1].get("facing", "north"), b[1].get("half", "bottom")

    def free(way):
        o = look(way)
        return not is_stairs(o) or o[1].get("facing", "north") != f or o[1].get("half", "bottom") != half

    for kind, way in (("outer", f), ("inner", BACK[f])):
        o = look(way)
        if is_stairs(o) and o[1].get("half", "bottom") == half:
            g = o[1].get("facing", "north")
            if g not in (f, BACK[f]) and free(BACK[g] if kind == "outer" else g):
                return {"shape": f"{kind}_{'left' if g == LEFT[f] else 'right'}"}
    return {"shape": "straight"}


def join(cells):
    """{place: (name, properties)} of all that has to change."""
    changed = {}

    def look(p, way):
        q = tuple(a + b for a, b in zip(p, WAYS[way]))
        return changed.get(q) or cells.get(q)

    nothing = ("minecraft:air", {})
    up = lambda p: changed.get((p[0], p[1] + 1, p[2])) or cells.get((p[0], p[1] + 1, p[2])) or nothing
    for turn in range(3):                                                    # the corners first: a fence holds on to some of them; the walls last, and from above
        for p, b in sorted(cells.items(), key=lambda c: -c[0][1]) if turn == 2 else cells.items():
            name = short(b)
            if turn != (0 if is_stairs(b) else 2 if name.endswith("_wall") else 1):
                continue
            if turn == 2:
                near = {w: look(p, w) for w in WAYS}
                new = wall(b, {w: o or nothing for w, o in near.items()}, up(p))
                for w, o in near.items():
                    if o is None:
                        new[w] = b[1].get(w, "none")
                new["up"] = post(new, up(p))
            elif turn == 0:
                new = corner(b, lambda way: look(p, way) or nothing)
            elif name.endswith("_fence") or name.endswith("_pane") or name in ("iron_bars", "copper_bars") or name.endswith("copper_bars"):
                near = {w: look(p, w) for w in WAYS}
                new = (fence if name.endswith("_fence") else pane)(b, {w: o or nothing for w, o in near.items()})
                for w, o in near.items():                                    # beyond the edge stands another part of the village; what was thought of there stays
                    if o is None:
                        new[w] = b[1].get(w, "false")
            else:
                continue
            props = {**b[1], **new}
            if {**{k: "straight" if k == "shape" else "true" if k == "up" else "none" if turn == 2 else "false" for k in new}, **b[1]} != props:
                changed[p] = (b[0], props)
    return changed


def tree(value):
    t, v = value
    if t == 10:
        return {k: tree(x) for k, x in v}
    if t == 9:
        return [tree((v[0], x)) for x in v[1]]
    return v


def work(path, check):
    raw = io.BytesIO(gzip.open(path).read())
    kind = raw.read(1)[0]
    name = raw.read(struct.unpack(">H", raw.read(2))[0])
    root = nbt._read(raw, kind)
    parts = dict(root)
    if "palette" not in parts:
        return 0
    palette, blocks = parts["palette"][1][1], parts["blocks"][1][1]
    known = [(e["id"], e.get("properties", {})) for e in (tree((10, p)) for p in palette)]
    places = [dict(b) for b in blocks]
    cells = {tuple(b["pos"][1][1]): known[b["state"][1]] for b in places}
    changed = join(cells)
    if not changed or check:
        for p, (n, props) in sorted(changed.items()):
            print(f"  {os.path.basename(path)} {p}: {n} {props}")
        return len(changed)
    numbers = {(n, tuple(sorted(p.items()))): i for i, (n, p) in reversed(list(enumerate(known)))}
    for b, d in zip(blocks, places):
        new = changed.get(tuple(d["pos"][1][1]))
        if not new:
            continue
        key = (new[0], tuple(sorted(new[1].items())))
        if key not in numbers:
            numbers[key] = len(palette)
            palette.append([("id", (8, new[0])), ("properties", (10, [(k, (8, v)) for k, v in key[1]]))])
        for i, (k, v) in enumerate(b):
            if k == "state":
                b[i] = (k, (v[0], numbers[key]))
    out = io.BytesIO()
    out.write(bytes([kind]) + struct.pack(">H", len(name)) + name)
    nbt._write(out, kind, root)
    with gzip.GzipFile(path, "wb", mtime=0) as g:
        g.write(out.getvalue())
    return len(changed)


def main(args):
    check = "--check" in args
    files = []
    for t in [a for a in args if a != "--check"] or [nbt.DEFAULT]:
        files += [os.path.join(d, x) for d, _, names in os.walk(t) for x in names if x.endswith(".nbt")] if os.path.isdir(t) else [t]
    counts = {f: work(f, check) for f in sorted(files)}
    for f, n in counts.items():
        if n:
            print(f"{os.path.relpath(f, nbt.DEFAULT)}: {n}")
    print(f"{len(files)} templates, {sum(counts.values())} blocks {'to join' if check else 'joined'}")


if __name__ == "__main__":
    main(sys.argv[1:])
