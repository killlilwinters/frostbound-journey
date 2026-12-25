"""How wide words are in the letters of the game: the drawn ones first, Unifont for everything they lack, as assets/minecraft/font/default.json has it.
The jar of the client is looked for where NeoForge keeps it; Unifont lies among the downloaded assets."""
from __future__ import annotations

import glob
import io
import json
import os
import zipfile
from functools import lru_cache

from PIL import Image

HOME = os.path.expanduser("~/.gradle/caches/neoformruntime")


def jar() -> zipfile.ZipFile:
    return zipfile.ZipFile(sorted(glob.glob(HOME + "/artifacts/minecraft_*_client.jar"))[-1])


@lru_cache
def index() -> dict:
    with open(sorted(glob.glob(HOME + "/assets/indexes/*.json"))[-1], encoding="utf-8") as f:
        return json.load(f)["objects"]


def asset(name: str) -> bytes:
    """One of the files the launcher downloads, such as minecraft/lang/uk_ua.json."""
    code = index()[name]["hash"]
    with open(f"{HOME}/assets/objects/{code[:2]}/{code}", "rb") as f:
        return f.read()


@lru_cache
def drawn() -> dict[str, int]:
    wide: dict[str, int] = {" ": 4, "\u200c": 0}
    with jar() as z:
        for font in json.loads(z.read("assets/minecraft/font/include/default.json"))["providers"]:
            if font["type"] != "bitmap":
                continue
            sheet = Image.open(io.BytesIO(z.read("assets/minecraft/textures/" + font["file"].split(":")[1]))).convert("RGBA").getchannel("A")
            rows = font["chars"]
            w, h = sheet.width // len(rows[0]), sheet.height // len(rows)
            scale = font.get("height", 8) / h
            for y, row in enumerate(rows):
                for x, letter in enumerate(row):
                    if letter == "\0" or letter in wide:
                        continue
                    box = sheet.crop((x * w, y * h, x * w + w, y * h + h)).getbbox()
                    wide[letter] = int(0.5 + (box[2] if box else 0) * scale) + 1
    return wide


@lru_cache
def unifont() -> tuple[dict[int, str], list[tuple[int, int, int, int]]]:
    font = next(p for p in json.loads(asset("minecraft/font/include/unifont.json"))["providers"] if p["type"] == "unihex" and not p.get("filter"))
    code = lambda s: ord(s)  # noqa: E731
    exceptions = [(code(o["from"]), code(o["to"]), o["left"], o["right"]) for o in font.get("size_overrides", [])]
    glyphs = {}
    with zipfile.ZipFile(io.BytesIO(asset("minecraft/" + font["hex_file"].split(":")[1]))) as z:
        for name in z.namelist():
            if name.endswith(".hex"):
                for line in z.read(name).decode().splitlines():
                    number, _, bits = line.partition(":")
                    glyphs[int(number, 16)] = bits
    return glyphs, exceptions


@lru_cache(maxsize=None)
def letter(c: str) -> int | None:
    """The room one letter takes up, or None when the game has no such letter."""
    if c in drawn():
        return drawn()[c]
    glyphs, exceptions = unifont()
    bits = glyphs.get(ord(c))
    if bits is None:
        return None
    for first, last, left, right in exceptions:
        if first <= ord(c) <= last:
            return (right - left + 1) // 2 + 1
    size = len(bits) // 16
    ink = 0
    for k in range(16):
        ink |= int(bits[k * size:k * size + size], 16)
    if not ink:
        return size * 4 // 2 + 1
    left = size * 4 - ink.bit_length()
    right = size * 4 - 1 - ((ink & -ink).bit_length() - 1)
    return (right - left + 1) // 2 + 1


def width(text: str) -> int:
    total, skip = 0, False
    for c in text:
        if skip:
            skip = False
        elif c == "\u00a7":
            skip = True
        else:
            total += letter(c) or 6
    return total


def lines(text: str, room: int) -> list[str]:
    """Broken into lines the way the game does it: after a space, or inside a word when there is none."""
    out = []
    for part in text.split("\n"):
        start = 0
        while True:
            x, space, k = 0, -1, start
            while k < len(part):
                x += letter(part[k]) or 6
                if part[k] == " ":
                    space = k
                if x > room and part[k] != " ":
                    break
                k += 1
            if k >= len(part):
                out.append(part[start:])
                break
            if space >= start:
                out.append(part[start:space])
                start = space + 1
            else:
                k = max(k, start + 1)
                out.append(part[start:k])
                start = k
    return out
