"""The Frozen Nether's look: which vanilla textures turn cold, and how.

Nothing here is drawn. The game repaints its own textures while it loads them (dev.frostbound.client.Repaint), so the pixel art, the
contrast and the animations stay vanilla's and only the colours change; resource packs freeze too. This file holds the colour rules.

frozen.py                 writes the atlas files and repaints.json
frozen.py preview out.png [names...]   draws vanilla next to frozen, with the contrast (std) of both

A rule matches pixels by hue (degrees, may wrap past 360), saturation and brightness (`only`), and maps their brightness from `light` onto a colour ramp.
The first matching rule wins; pixels no rule matches stay as they are.
"""
import colorsys
import glob
import io
import json
import os
import re
import sys
import zipfile

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets")

ROCK = ["#353d47", "#4d5762", "#626d78", "#7a858f", "#949ea6"]
SLATE = ["#28323f", "#3b4859", "#53647a", "#72859a", "#9db0bf"]
PALE = ["#2c464d", "#476a71", "#69929a", "#93b9be", "#c2dcdd"]
CRYO = ["#2c7ba3", "#46a3c8", "#79cbe2", "#b3e6f3", "#ecfbff"]
ASH = ["#39393c", "#4e4f52", "#66686b", "#7f8285"]


def rule(ramp, light, hue=(0, 360), saturation=(0, 1), keep=0.0, only=(0, 1)):
    out = {"hue": list(hue), "saturation": list(saturation), "light": list(light), "ramp": ramp}
    if only != (0, 1):
        out["only"] = list(only)
    if keep:
        out["keep"] = keep
    return out


RED = (320, 30)
PALETTES = {
    "netherrack": [rule(ROCK, (0.09, 0.40), RED, (0.30, 1))],
    "ore": [rule(ROCK, (0.09, 0.40), RED, (0.42, 1)), rule(ROCK[2:] + ["#c3cbd0"], (0.30, 0.80), RED, (0.12, 0.42))],
    # nylium: the living skin is redder than the rock below it
    "crimson_nylium": [rule(["#36424f", "#465566", "#5a6b7d", "#768a9b"], (0.10, 0.36), RED, (0.72, 1)), rule(ROCK, (0.09, 0.40), RED, (0.25, 1))],
    "warped_nylium": [rule(["#476a71", "#5f868e", "#7da3a9", "#a3c5c8"], (0.16, 0.56), (55, 220), (0.15, 1)), rule(ROCK, (0.09, 0.40), RED, (0.25, 1))],
    "crimson": [rule(SLATE, (0.05, 0.42))],
    "crimson_wood": [rule(["#2c2f3a", "#464c5b", "#616779", "#7f8697"], (0.10, 0.42))],
    "crimson_plant": [rule(SLATE, (0.08, 0.50), RED), rule(CRYO, (0.35, 0.85), (30, 70))],
    "warped": [rule(PALE, (0.10, 0.62))],
    "warped_wood": [rule(["#2d4348", "#46646a", "#64888c", "#8aa9aa"], (0.14, 0.56))],
    "warped_plant": [rule(CRYO, (0.35, 0.85), (10, 70)), rule(PALE, (0.12, 0.66))],
    "stick": [rule(CRYO, (0.35, 0.85), (5, 40), (0.85, 1)), rule(PALE, (0.12, 0.66), (120, 220))],
    "glow": [rule(CRYO, (0.28, 0.90))],
    "shroomlight": [rule(["#5f97a5", "#86bcc5", "#b1dbde", "#e0f5f3"], (0.38, 0.86))],
    "magma": [rule(["#232a33", "#39434f", "#515d69"], (0.06, 0.30), (320, 11), (0, 1)), rule(["#5d4038", "#8d4f30", "#bb6c36", "#dda05c"], (0.26, 0.74))],
    "soul": [rule(ASH, (0.12, 0.38), keep=0.35)],
}
BLOCKS = {
    "netherrack": ["netherrack"],
    "ore": ["nether_quartz_ore", "nether_gold_ore"],
    "crimson_nylium": ["crimson_nylium", "crimson_nylium_side"],
    "warped_nylium": ["warped_nylium", "warped_nylium_side"],
    "crimson": ["nether_wart_block"],
    "crimson_wood": ["crimson_stem", "crimson_stem_top", "stripped_crimson_stem", "stripped_crimson_stem_top", "crimson_planks", "crimson_door_top",
                     "crimson_door_bottom", "crimson_trapdoor", "crimson_shelf", "crimson_sign", "crimson_hanging_sign"],
    "crimson_plant": ["crimson_fungus", "crimson_roots", "crimson_roots_pot", "weeping_vines", "weeping_vines_plant"],
    "warped": ["warped_wart_block"],
    "warped_wood": ["warped_stem", "warped_stem_top", "stripped_warped_stem", "stripped_warped_stem_top", "warped_planks", "warped_door_top",
                    "warped_door_bottom", "warped_trapdoor", "warped_shelf", "warped_sign", "warped_hanging_sign"],
    "warped_plant": ["warped_fungus", "warped_roots", "warped_roots_pot", "nether_sprouts", "twisting_vines", "twisting_vines_plant"],
    "glow": ["glowstone"], "shroomlight": ["shroomlight"], "magma": ["magma"], "soul": ["soul_sand", "soul_soil"],
}
ITEMS = {
    "glow": ["glowstone_dust"],
    "crimson_wood": ["crimson_door", "crimson_sign", "crimson_hanging_sign"],
    "warped_wood": ["warped_door", "warped_sign", "warped_hanging_sign"],
    "warped_plant": ["nether_sprouts"], "stick": ["warped_fungus_on_a_stick"],
}


# mobs: "<new texture>": (vanilla texture, palette); the game registers each one as frostbound:textures/entity/nether/<new texture>.png
ENTITIES = {
    "ice_piglin": ("piglin/piglin", "piglin"), "ice_piglin_baby": ("piglin/piglin_baby", "piglin"),
    "ice_piglin_brute": ("piglin/piglin_brute", "piglin"),
    "zombified_ice_piglin": ("piglin/zombified_piglin", "zombified"), "zombified_ice_piglin_baby": ("piglin/zombified_piglin_baby", "zombified"),
    "frost_ghast": ("ghast/ghast", "ghast"), "frost_ghast_shooting": ("ghast/ghast_shooting", "ghast"),
    "cryo_slime": ("slime/magmacube", "slime"),
    "strider": ("strider/strider", "strider"), "strider_baby": ("strider/strider_baby", "strider"),
    "strider_cold": ("strider/strider_cold", "strider"), "strider_cold_baby": ("strider/strider_cold_baby", "strider"),
    "hoglin": ("hoglin/hoglin", "hoglin"), "hoglin_baby": ("hoglin/hoglin_baby", "hoglin"),
    "zoglin": ("hoglin/zoglin", "zoglin"), "zoglin_baby": ("hoglin/zoglin_baby", "zoglin"),
}
# spawn eggs: new item texture made from vanilla's
EGGS = {"ice_blaze": ("blaze", "blaze_egg"), "ice_piglin": ("piglin", "piglin_egg"), "ice_piglin_brute": ("piglin_brute", "piglin_egg"),
        "zombified_ice_piglin": ("zombified_piglin", "zombified"), "frost_ghast": ("ghast", "ghast"), "cryo_slime": ("magma_cube", "slime")}
FROSTBITTEN = ["#50636f", "#74898f", "#93a8b0", "#b3c5ca", "#d0dcdd"]
DULL = [rule(["#2b2630", "#453b46"], (0.08, 0.30), (335, 9), (0.55, 1), only=(0, 0.31)),              # nostrils and gums
        rule(["#2e2622", "#4b3b31", "#66523f"], (0.08, 0.31), (9, 36), (0.3, 1), only=(0, 0.36))]   # leather and cloth
PALETTES.update({
    "piglin": [rule(FROSTBITTEN, (0.32, 0.80), (0, 37), (0.2, 1), only=(0.31, 1))] + DULL,
    "zombified": [rule(FROSTBITTEN[:4], (0.36, 0.72), (335, 36), (0.15, 1), only=(0.36, 1)), rule(["#2f4a50", "#47676c", "#668a8c"], (0.2, 0.6), (60, 130), (0.2, 1))] + DULL,
    "ghast": [rule(["#1b6f8f", "#4fb7cf", "#b8f0f4"], (0.05, 0.5), RED, (0.5, 1)), rule(["#46525c", "#8fa3ae", "#cfdde3", "#eef6f8"], (0.25, 0.98), only=(0.2, 1))],
    "slime": [rule(["#2a7f98", "#5fbccb", "#c6f1f1"], (0.32, 0.85), (5, 60), (0.4, 1), only=(0.3, 1)), rule(["#1d2833", "#2f3f4d", "#4d6373", "#6f8896"], (0.02, 0.17))],
    "strider": [rule(["#2e3945", "#4a5b6b", "#6b8092", "#94a8b5"], (0.12, 0.48), (270, 20), (0.15, 1))],
    "hoglin": [rule(FROSTBITTEN, (0.34, 0.78), (335, 38), (0.2, 1), only=(0.3, 1))],
    "zoglin": [rule(FROSTBITTEN, (0.34, 0.78), (335, 38), (0.12, 1), only=(0.3, 1)), rule(["#2f4a50", "#47676c", "#668a8c"], (0.2, 0.6), (60, 130), (0.2, 1))],
})


PALETTES.update({
    "blaze_egg": [rule(["#1d2f5c", "#2b6f9e", "#4fabc8", "#a3dde4", "#eaf8f8"], (0.08, 0.86))],
    "piglin_egg": PALETTES["piglin"][:1] + [rule(["#3f505b", "#66798a"], (0.1, 0.35), (320, 20), (0.2, 1), only=(0, 0.35))],
})


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def light_of(r, g, b):
    return (0.299 * r + 0.587 * g + 0.114 * b) / 255


def repaint(pixel, rules):
    r, g, b, a = pixel
    if a == 0:
        return pixel
    h, s, _ = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
    h *= 360
    for q in rules:
        lo, hi = q["hue"]
        if not (lo <= h <= hi if lo <= hi else h >= lo or h <= hi) or not q["saturation"][0] <= s <= q["saturation"][1]:
            continue
        lowest, highest = q.get("only", (0, 1))
        if not lowest <= light_of(r, g, b) <= highest:
            continue
        ramp = [rgb(c) for c in q["ramp"]]
        dark, bright = q["light"]
        at = min(1, max(0, (light_of(r, g, b) - dark) / (bright - dark))) * (len(ramp) - 1)
        i = min(len(ramp) - 2, int(at))
        keep = q.get("keep", 0)
        return tuple(round((p + (n - p) * (at - i)) * (1 - keep) + o * keep) for p, n, o in zip(ramp[i], ramp[i + 1], (r, g, b))) + (a,)
    return pixel


def lay_over(base, overlay):
    """Overlay pixels replace the skin; an almost invisible one (alpha 1) erases it."""
    out = base.copy()
    for y in range(base.height):
        for x in range(base.width):
            p = overlay.getpixel((x, y))
            if p[3]:
                out.putpixel((x, y), p if p[3] > 1 else (0, 0, 0, 0))
    return out


def entities():
    """repaints.json, read by dev.frostbound.client.Repaints: texture to provide -> texture to repaint, palette and overlay."""
    textures = {}
    for name, (source, palette) in ENTITIES.items():
        mine = "ice" in name or "frost" in name or "cryo" in name
        entry = {"from": f"minecraft:textures/entity/{source}.png", "palette": palette}
        if os.path.exists(os.path.join(ASSETS, "frostbound", "textures", "entity", "nether", name + "_overlay.png")):
            entry["overlay"] = f"frostbound:textures/entity/nether/{name}_overlay.png"
        textures[f"frostbound:textures/entity/nether/{name}.png" if mine else entry["from"]] = entry
    return {"palettes": {p: PALETTES[p] for p in dict.fromkeys(p for _, p in ENTITIES.values())}, "textures": textures}


def sources(folder, groups):
    names = {n for group in groups.values() for n in group}
    return [{"type": "frostbound:repainted", "palettes": {p: PALETTES[p] for p in groups},
             "textures": {f"minecraft:{folder}/{n}": p for p, group in groups.items() for n in sorted(group)}}] if names else []


def egg_source():
    return [{"type": "frostbound:repainted", "palettes": {p: PALETTES[p] for p in dict.fromkeys(p for _, p in EGGS.values())},
             "textures": {f"frostbound:item/{n}_spawn_egg": {"from": f"minecraft:item/{old}_spawn_egg", "palette": p} for n, (old, p) in EGGS.items()}}]


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        text = json.dumps(data, indent=2)
        f.write(re.sub(r"\[\s+([^\[\]{}]{0,140}?)\s+\]", lambda m: "[" + re.sub(r"\s*\n\s*", " ", m.group(1)) + "]", text) + "\n")


def jar():
    return zipfile.ZipFile(glob.glob(os.path.join(ROOT, "build", "moddev", "artifacts", "minecraft-patched-*-merged.jar"))[0])


def preview_mobs(out):
    from PIL import Image, ImageDraw
    z = jar()
    sheet = Image.new("RGB", (3 * 900, (len(ENTITIES) + 2) // 3 * 460), (70, 78, 88))
    d = ImageDraw.Draw(sheet)
    for i, (n, (source, palette)) in enumerate(ENTITIES.items()):
        a = Image.open(io.BytesIO(z.read(f"assets/minecraft/textures/entity/{source}.png"))).convert("RGBA")
        b = Image.new("RGBA", a.size)
        b.putdata([repaint(p, PALETTES[palette]) for p in a.getdata()])
        overlay = os.path.join(ASSETS, "frostbound", "textures", "entity", "nether", n + "_overlay.png")
        if os.path.exists(overlay):
            b = lay_over(b, Image.open(overlay).convert("RGBA"))
        x, y = i % 3 * 900, i // 3 * 460
        for j, im in enumerate((a, b)):
            k = min(445 / im.width, 440 / im.height)
            big = im.resize((int(im.width * k), int(im.height * k)), Image.NEAREST)
            sheet.paste(big, (x + 2 + j * 448, y + 16), big)
        d.text((x + 4, y + 2), f"{n} {a.size}", fill=(255, 255, 255))
    sheet.save(out)


def preview(out, only):
    from PIL import Image, ImageDraw
    z = jar()
    cells = []
    for folder, groups in (("block", BLOCKS), ("item", ITEMS)):
        for palette, names in groups.items():
            for n in names:
                if only and not any(o in n for o in only):
                    continue
                im = Image.open(io.BytesIO(z.read(f"assets/minecraft/textures/{folder}/{n}.png"))).convert("RGBA")
                im = im.crop((0, 0, im.width, min(im.height, im.width)))
                new = Image.new("RGBA", im.size)
                new.putdata([repaint(p, PALETTES[palette]) for p in im.getdata()])
                cells.append((n, im, new))
    for n, (old, palette) in EGGS.items():
        if not only or any(o in n + "_egg" for o in only):
            im = Image.open(io.BytesIO(z.read(f"assets/minecraft/textures/item/{old}_spawn_egg.png"))).convert("RGBA")
            new = Image.new("RGBA", im.size)
            new.putdata([repaint(p, PALETTES[palette]) for p in im.getdata()])
            cells.append((n, im, new))
    cols, w = 6, 300
    sheet = Image.new("RGB", (cols * w, (len(cells) + cols - 1) // cols * 164), (70, 78, 88))
    d = ImageDraw.Draw(sheet)

    def std(im):
        v = [light_of(*p[:3]) * 255 for p in im.getdata() if p[3] > 0]
        m = sum(v) / len(v)
        return (sum((x - m) ** 2 for x in v) / len(v)) ** 0.5

    for i, (n, a, b) in enumerate(cells):
        x, y = i % cols * w, i // cols * 164
        for j, im in enumerate((a, b)):
            big = im.resize((144, 144), Image.NEAREST)
            sheet.paste(big, (x + 2 + j * 146, y + 16), big)
        d.text((x + 4, y + 2), f"{n}  {std(a):.0f} > {std(b):.0f}", fill=(255, 255, 255))
    sheet.save(out)


def main():
    write(os.path.join(ASSETS, "minecraft", "atlases", "blocks.json"), {"sources": sources("block", BLOCKS)})
    write(os.path.join(ASSETS, "minecraft", "atlases", "items.json"), {"sources": sources("item", ITEMS) + egg_source()})
    write(os.path.join(ASSETS, "frostbound", "repaints.json"), entities())


if __name__ == "__main__":
    if sys.argv[1:2] == ["preview"]:
        preview(sys.argv[2], sys.argv[3:])
    elif sys.argv[1:2] == ["mobs"]:
        preview_mobs(sys.argv[2])
    else:
        main()
