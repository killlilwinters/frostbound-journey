"""Draws grounds, kiosks and stalls with a random set of children, without the game and without writing any template.

Usage: look.py out.jpg view[,view...] piece[:seed] [piece[:seed] ...]      Views: high, front, low, back, or any of tools/castle/render.py
"""
import importlib.util
import random
import struct
import sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
sys.path[:0] = [str(HERE), str(ROOT / "tools/castle")]
WORK = ROOT / "build/castle"


def module(name, path):
    spec = importlib.util.spec_from_file_location(name, path)
    made = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(made)
    return made


def voxels(g, name, seed):
    """The piece and everything its inner connectors draw from the pools."""
    rng, cells = random.Random(seed), {}

    def place(piece, ax, ay, az, turn):
        w, _, d = piece.size
        later = []
        for (x, y, z), (block, props, nbt) in piece.cells.items():
            i, k = g.rotate(x, z, turn)
            if block == "minecraft:jigsaw":
                face = dict(props)["orientation"].split("_")[0]
                dx, dz = g.DIR[face]
                if nbt["pool"] != g.EMPTY and 0 <= x+dx < w and 0 <= z+dz < d:
                    later.append((x+dx, y, z+dz, face, nbt))
                block, props = nbt["final_state"].split("[")[0], ()
                if "[" in nbt["final_state"]:
                    props = tuple(p.split("=") for p in nbt["final_state"][:-1].split("[")[1].split(","))
            turned = []
            for key, value in props:
                order = list(g.DIR)
                if value in order:
                    value = order[(order.index(value)+turn) % 4]
                elif key in order:
                    key = order[(order.index(key)+turn) % 4]
                elif key == "axis" and turn % 2 and value != "y":
                    value = "z" if value == "x" else "x"
                turned.append((key, value))
            cells[ax+i, ay+y, az+k] = block, turned
        for x, y, z, face, nbt in later:
            choices = POOLS[nbt["pool"].split("/")[-1]]
            child = g.PIECES[rng.choices(list(choices), weights=list(choices.values()))[0]]
            (u, v, t), props = next((pos, dict(p)) for pos, (b, p, n) in child.cells.items() if b == "minecraft:jigsaw" and n["name"] == nbt["target"])
            order = list(g.DIR)
            angle = (turn + order.index(face) + 2 - order.index(props["orientation"].split("_")[0])) % 4
            i, k = g.rotate(x, z, turn)
            u, t = g.rotate(u, t, angle)
            place(child, ax+i-u, ay+y-v, az+k-t, angle)

    place(g.PIECES[name], 0, 0, 0, 0)
    return cells, g.PIECES[name].size


POOLS = {}


def dump(arg):
    g = module("generate", HERE / "generate.py")
    import market
    market.build(g.Piece)
    market.pools(lambda name, weights: POOLS.__setitem__(name, weights))
    name, _, seed = arg.partition(":")
    cells, (w, h, d) = voxels(g, "festive_village/"+name, seed)
    r, up = max(w, d) // 2 + 8, max(y for _, y, _ in cells) + 2
    palette, index = ["untouched", "air"], {}
    side = 2*r+1
    data = [0] * (side*side*(up+3))
    for (x, y, z), (block, props) in cells.items():
        spec = " ".join([block.removeprefix("minecraft:")] + [f"{k}={v}" for k, v in props if v != "false" or k in ("lit", "open")
                                                              or not block.endswith("string_lights") and k not in g.DIR])
        if spec == "air":
            n = 1
        else:
            n = index.get(spec)
            if n is None:
                n = index[spec] = len(palette)
                palette.append(spec)
        x, z = x - w//2 + r, z - d//2 + r
        if 0 <= x < side and 0 <= z < side:
            data[(x*side + z)*(up+3) + y+2] = n
    WORK.mkdir(parents=True, exist_ok=True)
    path = WORK / (arg.replace(":", "_") + ".bin")
    out = struct.pack(">5i", r, 2, up, 0, len(palette))
    for spec in palette:
        out += struct.pack(">H", len(spec)) + spec.encode()
    path.write_bytes(out + struct.pack(f">{len(data)}h", *data) + bytes(2*3*side*side))
    return str(path), max(w, d)


def main():
    import render
    from PIL import Image, ImageDraw
    out, views, names = sys.argv[1], sys.argv[2].split(","), sys.argv[3:]
    with ProcessPoolExecutor(3) as pool:
        paths = list(pool.map(dump, names))
        rows = list(pool.map(picture, [(p, size, views) for p, size in paths]))
    tiles = [t for row in rows for t in row]
    across = min(3, len(tiles))
    sheet = Image.new("RGB", (render.W*across, render.H*((len(tiles)+across-1)//across)))
    for i, tile in enumerate(tiles):
        ImageDraw.Draw(tile).text((8, 6), names[i // len(views)], fill=(255, 255, 255))
        sheet.paste(tile, (i % across * render.W, i // across * render.H))
    sheet.save(out, quality=88)
    print(out, sheet.size)


def picture(args):
    import render
    path, size, views = args
    s = size / 40
    render.VIEWS.update(high=(-150, 44*s+6, 26*s+5, 52, 2+2*s), front=(172, 34*s+8, 9*s+2, 56, 4*s+2), back=(20, 44*s+6, 26*s+5, 52, 2+2*s), low=(160, 24*s+6, 4*s+2, 66, 5*s+2))
    quads, colours, facing = render.scene(path)
    return [render.draw(quads, colours, facing, view) for view in views]


if __name__ == "__main__":
    main()
