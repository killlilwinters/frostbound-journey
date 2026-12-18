"""Build a standalone browser viewer directly from the gzipped templates."""
import base64
import gzip
import json
from pathlib import Path
import struct

HERE = Path(__file__).resolve().parent
RES = HERE.parents[2] / "src/main/resources"
NBT = RES / "data/frostbound/structure" / HERE.name
ART = RES / "assets/frostbound/textures/block"


def read(stream, kind):
    if kind == 3:
        return struct.unpack(">i", stream.read(4))[0]
    if kind == 8:
        n = struct.unpack(">H", stream.read(2))[0]
        return stream.read(n).decode()
    if kind == 9:
        subtype = stream.read(1)[0]
        return [read(stream, subtype) for _ in range(read(stream, 3))]
    if kind == 10:
        obj = {}
        while subtype := stream.read(1)[0]:
            key = read(stream, 8)
            obj[key] = read(stream, subtype)
        return obj
    raise ValueError(f"Unexpected NBT type {kind}")


def model(info, images):
    name = info["id"].split("/")[-1]
    with gzip.open(NBT / (name+".nbt")) as stream:
        assert stream.read(3) == bytes([10, 0, 0])
        root = read(stream, 10)
        assert stream.read() == b""
    assert root["size"] == info["size"]
    palette = []
    for state in root["palette"]:
        namespace, block = state["Name"].split(":")
        palette.append([block, state.get("Properties", {})])
        if namespace == "frostbound":
            file = ART / (("aurora_moss_block" if block == "aurora_moss_carpet" else block)+".png")
            images[block] = base64.b64encode(file.read_bytes()).decode()
    # Three 5/6/5-bit coordinates and one palette byte per non-air block.
    data = bytearray()
    for b in root["blocks"]:
        if palette[b["state"]][0] == "air":
            continue
        x, y, z = b["pos"]
        data.extend(struct.pack(">HB", x << 11 | y << 5 | z, b["state"]))
    return dict(id=name, size=root["size"], palette=palette,
                data=base64.b64encode(data).decode(),
                anchor=info.get("ground_offset", -info.get("ceiling_offset", 0)))


def main():
    images = {}
    models = [model(info, images) for info in json.loads((HERE / "manifest.json").read_text())]
    page = (HERE / "viewer.html").read_text(encoding="utf-8-sig")
    page = page.replace("/*MODELS*/[]", json.dumps(models, separators=(",", ":")))
    page = page.replace("/*ART*/{}", json.dumps(images, separators=(",", ":")))
    output = HERE / "previews" / "gallery.html"
    output.parent.mkdir(exist_ok=True)
    output.write_text(page, encoding="utf-8")
    print(output, len(models), "models,", len(images), "textures,", output.stat().st_size, "bytes")


if __name__ == "__main__":
    main()
