"""Bake the local NBT and block models into an offline orbit viewer. Requires Pillow."""
import base64
import gzip
import io
import json
import math
import struct
import zipfile
from functools import lru_cache
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
RES = HERE.parents[2] / "src/main/resources"
JAR = Path.home() / ".gradle/caches/neoformruntime/artifacts/minecraft_26.4.1_client.jar"
CLIENT = zipfile.ZipFile(JAR)
MODELS = []
TILES = {}


def structure(path):
    f = io.BytesIO(gzip.decompress(path.read_bytes()))

    def number(fmt):
        return struct.unpack(">" + fmt, f.read(struct.calcsize(fmt)))[0]

    def read(t):
        if t == 3:
            return number("i")
        if t == 8:
            return f.read(number("H")).decode()
        if t == 9:
            inner = number("B")
            return [read(inner) for _ in range(number("i"))]
        if t == 10:
            result = {}
            while kind := number("B"):
                key = read(8)
                result[key] = read(kind)
            return result
        raise ValueError(t)

    assert f.read(3) == bytes([10, 0, 0])
    return read(10)


@lru_cache(None)
def resource(section, name, ext=".json"):
    ns, key = name.split(":") if ":" in name else ("minecraft", name)
    path = f"assets/{ns}/{section}/{key}{ext}"
    data = CLIENT.read(path) if ns == "minecraft" else (RES / path).read_bytes()
    return json.loads(data) if ext == ".json" else Image.open(io.BytesIO(data)).convert("RGBA")


def tile(key):
    if key not in TILES:
        image = resource("textures", key, ".png")
        # First animation frame; the built-in chest uses a separate entity atlas.
        if key == "entity/chest/normal":
            image = image.crop((14, 33, 28, 43)).transpose(Image.Transpose.FLIP_TOP_BOTTOM)
        else:
            image = image.crop((0, 0, image.width, image.width))
        TILES[key] = image.resize((16, 16), Image.Resampling.NEAREST)
    return list(TILES).index(key)


def turn(point, axis, angle, center=(8, 8, 8)):
    a = math.radians(angle)
    i, j = {"x":(1,2), "y":(2,0), "z":(0,1)}[axis]
    x, y = point[i]-center[i], point[j]-center[j]
    point[i] = center[i] + x*math.cos(a) - y*math.sin(a)
    point[j] = center[j] + x*math.sin(a) + y*math.cos(a)


def geometry(variant):
    if isinstance(variant, list):
        variant = variant[0]
    key = variant["model"]
    textures, elements = {}, None
    while key:
        data = resource("models", key)
        textures = {**data.get("textures", {}), **textures}
        if elements is None:
            elements = data.get("elements")
        key = data.get("parent")
    for el in elements or []:
        x, y, z = el["from"]
        X, Y, Z = el["to"]
        # Top-left, top-right and bottom-left in the unrotated UV plane.
        corners = {
            "north": ((X,Y,z),(x,Y,z),(X,y,z),(16-X,16-Y,16-x,16-y)),
            "south": ((x,Y,Z),(X,Y,Z),(x,y,Z),(x,16-Y,X,16-y)),
            "east": ((X,Y,Z),(X,Y,z),(X,y,Z),(16-Z,16-Y,16-z,16-y)),
            "west": ((x,Y,z),(x,Y,Z),(x,y,z),(z,16-Y,Z,16-y)),
            "up": ((x,Y,z),(X,Y,z),(x,Y,Z),(x,z,X,Z)),
            "down": ((x,y,Z),(X,y,Z),(x,y,z),(x,16-Z,X,16-z))
        }
        for side, face in el["faces"].items():
            a,b,c,uv = corners[side]
            tex = face["texture"]
            while tex.startswith("#"):
                tex = textures[tex[1:]]
            points = [list(a), list(b), list(c)]
            for p in points:
                if "rotation" in el:
                    rot = el["rotation"]
                    turn(p, rot["axis"], rot["angle"], rot["origin"])
                for ax in "xyz":
                    if ax in variant:
                        turn(p, ax, -variant[ax])
            yield [tile(tex), *[round(v/16, 5) for p in points for v in p],
                   *face.get("uv", uv), face.get("rotation", 0)]


@lru_cache(None)
def model(name, properties):
    props = {"axis": "y", "shape": "straight", "half": "bottom", **dict(properties)}
    if name == "minecraft:chest":
        faces = list(geometry({"model":"minecraft:block/oak_planks"}))
        for f in faces:
            f[0] = tile("entity/chest/normal")
            for i in range(1,10):
                f[i] = f[i]*0.875 + (0 if i%3 == 2 else 0.0625)
    else:
        state = resource("blockstates", name)
        variants = [p["apply"] for p in state.get("multipart", [])
                    if all(props.get(k)==v for k,v in p.get("when", {}).items())]
        for when, value in state.get("variants", {}).items():
            if all(props.get(k)==v for k,v in (s.split("=") for s in when.split(",") if s)):
                variants.append(value)
                break
        faces = [face for var in variants for face in geometry(var)]
    assert faces, (name, properties)
    full = len(faces)==6 and all(v in (0,1) for f in faces for v in f[1:10])
    glow = 1 if name.endswith("lantern") else 2 if name.endswith("shroomlight") else 0
    MODELS.append([int(full), glow, faces])
    return len(MODELS)-1


def bake(row):
    name = row["id"].split("/")[-1]
    root = structure(RES / "data/frostbound/structure/toybox_candy" / (name + ".nbt"))
    palette = root["palette"]
    cells = bytearray()
    for b in root["blocks"]:
        x,y,z = b["pos"]
        y -= row["ground_offset"]
        s = palette[b["state"]]
        if y < -1 or s["Name"] == "minecraft:air":
            continue
        idx = model(s["Name"], tuple(sorted(s.get("Properties", {}).items())))
        cells.extend((x, y+1, z, idx))
    return [name, root["size"], base64.b64encode(cells).decode()]


def main():
    scenes = [bake(row) for row in json.loads((HERE / "manifest.json").read_text())]
    atlas = Image.new("RGBA", (256, 16*math.ceil(len(TILES)/16)))
    for i, tex in enumerate(TILES.values()):
        atlas.paste(tex, (i%16*16, i//16*16))
    buf = io.BytesIO()
    atlas.save(buf, "PNG")
    data = json.dumps([scenes, MODELS, base64.b64encode(buf.getvalue()).decode()], separators=(",",":"))
    html = (HERE / "viewer.html").read_text(encoding="utf-8-sig").replace("/*SCENES*/",data)
    out = HERE / "previews" / "toybox_candy.html"
    out.parent.mkdir(exist_ok=True)
    out.write_text(html, encoding="utf-8")
    print(out, len(html), "bytes", len(MODELS), "models", len(TILES), "textures")


if __name__ == "__main__":
    main()

