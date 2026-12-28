"""Exercise the public MCP endpoint. All generated files stay in run/moblab."""
import base64
from concurrent.futures import ThreadPoolExecutor
import http.client
import json
from pathlib import Path
from statistics import median
import struct
import subprocess
import sys
import tempfile
import time
import zlib

import moblab as lab

OUT = lab.ROOT / "run/moblab"
SERIAL = "--serial" in sys.argv


def picture(tool="picture", **args):
    text, image = lab.call(tool, **args)
    path = Path(text["text"].splitlines()[-1])
    assert path.parent == Path(args.get("root", lab.ROOT)) / "run/moblab"
    data = base64.b64decode(image["data"], validate=True)
    assert data.startswith(b"\x89PNG\r\n\x1a\n") and path.is_file()
    if len(data) == path.stat().st_size:
        assert data == path.read_bytes()
    return text["text"], data


def reject(tool, **args):
    try:
        lab.call(tool, **args)
    except RuntimeError:
        return
    raise AssertionError(f"Expected rejection: {tool} {args}")


def isolation():
    with tempfile.TemporaryDirectory(dir=OUT) as directory:
        root = Path(directory)
        rel = "src/main/resources/assets/frostbound"
        geo = "geckolib/models/entity/raccoon.geo.json"
        texture = "textures/entity/raccoon.png"
        for file in (geo, texture):
            target = root / rel / file
            target.parent.mkdir(parents=True)
            target.write_bytes((lab.ROOT / rel / file).read_bytes())
        args = dict(root=str(root), mob="raccoon", size=128, animation="rest")
        before = picture(**args)[1]
        model = root / rel / geo
        data = json.loads(model.read_bytes())
        cube = data["minecraft:geometry"][0]["bones"][1]["cubes"][0]
        cube["uv"] = [100, 99]
        model.write_text(json.dumps(data))
        after = picture(**args)[1]
        assert before != after
        assert "UV outside" in lab.call("check", mob="raccoon", root=str(root))[0]["text"]
        assert before == picture(mob="raccoon", animation="rest", size=128)[1]
        model.write_text("{")
        reject("picture", **args)

        # Local child overrides its parent's two hand displays with right only.
        models = root / rel / "models/item"
        models.mkdir(parents=True)
        held = models / "test.json"
        parent = {"parent": "minecraft:item/handheld", "textures": {"layer0": "minecraft:item/iron_sword"}}
        held.write_text(json.dumps(parent))

        def render(hand):
            actor = {"player": True, hand: "frostbound:test"}
            return picture("scene", root=str(root), scene=json.dumps({"actors": [actor]}),
                           frames=1, size=128, view="side")[1]

        before = [render(hand) for hand in ("item", "offhand")]
        parent["display"] = {"thirdperson_righthand": {"translation": [0, 6, 2], "rotation": [0, -90, 20]}}
        held.write_text(json.dumps(parent))
        after = [render(hand) for hand in ("item", "offhand")]
        assert all(a != b for a, b in zip(before, after))
        parent["display"]["thirdperson_lefthand"] = {"rotation": [0, 90, 60]}
        held.write_text(json.dumps(parent))
        assert render("item") == after[0] and render("offhand") != after[1]


def routing():
    def scene(block, key, **extra):
        actor = dict(mob="raccoon", at=[-.5, 0, .5], keys=[key], **extra)
        data = dict(duration=4, blocks=[block], actors=[actor])
        return picture("scene", scene=json.dumps(data), size=96, frames=2)[0]

    tree = picture("scene", scene="tools/moblab/wash.json", size=128, frames=3)[0]
    assert "arrived" in tree and "Overlap" not in tree
    sealed = picture("scene", scene="tools/moblab/sealed.json", size=96, frames=2)[0]
    assert "gave up" in sealed and "Overlap" not in sealed
    wall = dict(block="spruce_log", at=[0, 0, 0], size=[1, 2, 1])
    assert "Overlap raccoon with spruce_log" in scene(wall, dict(t=1, at=[1.5, 0, .5]))
    key = dict(t=0, walk_to=[1.5, 0, .5], then={"animation": "beg"})
    assert "gave up after" in scene(wall, dict(key, patience=.2, then={"animation": "unreachable"}))
    assert "arrived" in scene(wall, key)
    water = dict(block="water", at=[0, -1, 0])
    assert "arrived after 1.67" in scene(water, key, swims=True)
    assert "arrived after 1.67" not in scene(water, key)
    assert "Overlap" not in scene(dict(block="snow_block", at=[0, 0, 0]), dict(t=0, walk_to=[.5, 1, .5]))


def animation():
    message, _ = picture("film", mob="frost_brute", animation="slam", size=136, fps=6, frames=3)
    path = Path(next(line.split(".apng")[0] + ".apng" for line in message.splitlines() if ".apng" in line))
    assert path.parent == OUT
    data, count, offset = path.read_bytes(), 0, 8
    frames = []
    while offset < len(data):
        length, kind = struct.unpack_from(">I4s", data, offset)
        chunk = data[offset + 8:offset + 8 + length]
        assert zlib.crc32(kind + chunk) == struct.unpack_from(">I", data, offset + 8 + length)[0]
        if kind == b"acTL":
            count = struct.unpack_from(">I", chunk)[0]
        if kind == b"fcTL":
            frames.append(bytearray())
        if kind in (b"IDAT", b"fdAT"):
            frames[-1].extend(chunk[4:] if kind == b"fdAT" else chunk)
        offset += length + 12
    assert len(frames) == count == 8
    decoded = [zlib.decompress(frame) for frame in frames]
    assert len(set(decoded)) > 3 and all(len(frame) == 136 * (136 * 4 + 1) for frame in decoded)


def timed(i, sheet=False):
    start = time.perf_counter()
    if sheet:
        lab.call("sheet", mob="frost_king", animation="slam", frames=6, angles="front,side", size=288)
    else:
        lab.call("picture", mob="frost_king", yaw=30+i, time=i*.1, size=320 if SERIAL else 640)
    return round(1000 * (time.perf_counter() - start))


def main():
    start = time.perf_counter()
    subprocess.run([*lab.java(), "-Xmx96m", "moblab.PlayerTest", str(lab.ROOT)], check=True)
    lab.start()
    assert lab.running()
    conn = http.client.HTTPConnection(lab.HOST, lab.PORT, timeout=10)
    conn.request("POST", "/mcp", "{}", {"Origin": "https://example.invalid", "Content-Type": "application/json"})
    assert conn.getresponse().status == 403
    conn.close()
    assert lab.post({"jsonrpc": "2.0", "method": "notifications/initialized"}) is None
    tools = lab.post({"jsonrpc": "2.0", "method": "tools/list", "id": 1})["result"]["tools"]
    assert len(tools) == 9 and all("root" in t["inputSchema"]["required"] for t in tools)
    names = lab.call("list")[0]["text"].splitlines()
    assert len(names) >= 36 and all(" bones " in line for line in names)
    reject("picture", mob="../test")
    reject("picture", root=".", mob="raccoon")
    reject("scene", scene="../outside.json")
    reject("sheet", mob="raccoon", frames=500)
    isolation()
    routing()
    animation()
    picture("texture", mob="raccoon")
    picture("sheet", mob="goblin_foreman", ref="HEAD", size=128)
    picture(mob="raccoon", item="cookie", dark=True, size=160)
    picture(mob="rime_weaver,frost_king", player=True, grid=True, size=256)
    size = 320 if SERIAL else 640
    assert "texel" in lab.call("pick", mob="raccoon", size=size, x=size//2, y=size//2)[0]["text"]
    for i in range(4):
        timed(i)
    single = [timed(i) for i in range(10)]
    timed(0, True)
    sheets = [timed(i, True) for i in range(4)]
    timings = [(f"{size} px", single), ("12 tiles", sheets)]
    if not SERIAL:
        with ThreadPoolExecutor(5) as pool:
            timings.append(("5 clients", list(pool.map(timed, range(15)))))
    for tag, values in timings:
        print(f"{tag}: median {median(values):.1f} ms, range {min(values)}-{max(values)} ms")
    print(f"Passed with {len(names)} rigs in {time.perf_counter() - start:.1f} s")


if __name__ == "__main__":
    main()
