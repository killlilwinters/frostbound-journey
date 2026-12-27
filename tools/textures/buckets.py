"""What is in the filled buckets of the mod. The bucket itself is the game's own full one (item/water_bucket, the lower layer of the model), so all of them have the same metal;
these pictures cover its water and nothing else. Each liquid has its own color and one small thing that swims in it, so that nobody mixes them up.
    python -I tools/textures/buckets.py <client jar> out.png     shows all of them beside the game's
"""
from __future__ import annotations

import io
import os
import sys
import zipfile

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from surfaces import hx, pal  # noqa: E402

# Where the water is in the game's picture: rows 3 to 5. The digits are its five tones, dark at the edge of the metal and lightest in the middle.
WATER = {(4, 3): "01322110", (3, 4): "0344324230", (5, 5): "023320"}

LIQUIDS = {
    # name: the five tones, what else there is, and where it swims (in rows like those of the water; a dot leaves the liquid)
    "hot_cocoa": ("734527 8a5833 a2693f b87e50 cc976a", {"w": "fbf4ea", "s": "e2cfb9", "c": "dfbb92"}, ("...ww...", ".cc..ss...", "..c...")),      # a marshmallow, and a line of cream
    "chocolate": ("2f1a10 3f2417 50301f 63402b 7a5239", {"g": "9c7356"}, ("..g.....", "..gg......", "......")),                                      # dark, with a shine
    "caramel": ("9a5714 bd7620 d8932f e8ac46 f6c768", {"g": "ffe3a0"}, ("..gg....", "...g......", "......")),
    "syrup": ("8b2a58 a83c6d c65182 db6c98 eb8fb0", {"r": "7c2136", "p": "f9c3d5"}, ("..p..rr.", ".pp...r...", "......")),                              # a berry
    "peppermint_spring": ("3a9a86 58b8a4 7bcfbd 9fe0d1 c4f0e6", {"w": "f6fffc", "r": "cf5a5c"}, ("..w..wr.", ".ww..rw...", "...w..")),                      # foam, and a chip of the candy
    "pink_lemonade": ("bd7085 d58c9c e6a7b3 f0c0c8 f8d9dc", {"y": "f3d65f", "l": "fff2ae"}, ("....yyy.", "....yly...", "......")),                        # a slice of lemon
    "thermal_spring": ("2f8fa8 48a9bd 68c0cd 8bd2db aee3e7", {"w": "ffffff", "s": "e6f7f8"}, ("...ss.s.", "...wss....", "......")),                          # a little steam
    "cauldron_spring": ("1f5a3a 28704a 33875a 48a366 6fbb6c", {"b": "b7cf66", "g": "f0dc86"}, ("..b..g..", ".b....gb..", "..g...")),                          # bubbles
}


def liquid(name: str) -> Image.Image:
    tones, more, swims = LIQUIDS[name]
    colors = {str(k): c for k, c in enumerate(pal(tones))} | {k: hx(c) for k, c in more.items()}
    img = Image.new("RGBA", (16, 16))
    for ((x0, y), row), over in zip(WATER.items(), swims):
        assert len(row) == len(over), (name, over)
        for k, tone in enumerate(row):
            img.putpixel((x0 + k, y), colors[tone if over[k] == "." else over[k]])
    return img


def draw() -> dict[str, Image.Image]:
    return {f"{name}_bucket_liquid": liquid(name) for name in LIQUIDS}


if __name__ == "__main__":
    jar = zipfile.ZipFile(sys.argv[1])
    game = {n: Image.open(io.BytesIO(jar.read(f"assets/minecraft/textures/item/{n}.png"))).convert("RGBA") for n in ("bucket", "water_bucket", "lava_bucket", "milk_bucket")}
    pics = [*game.values(), *(Image.alpha_composite(game["water_bucket"], liquid(n)) for n in LIQUIDS)]
    z = 10
    sheet = Image.new("RGB", (4 * 18 * z, 3 * 18 * z), (139, 139, 139))
    for k, i in enumerate(pics):
        big = i.resize((16 * z, 16 * z), Image.NEAREST)
        sheet.paste(big, (k % 4 * 18 * z + z, k // 4 * 18 * z + z), big)
    small = Image.new("RGB", (len(pics) * 36 + 4, 40), (139, 139, 139))            # as large as in the inventory
    for k, i in enumerate(pics):
        i = i.resize((32, 32), Image.NEAREST)
        small.paste(i, (k * 36 + 4, 4), i)
    whole = Image.new("RGB", (sheet.width, sheet.height + 48), (139, 139, 139))
    whole.paste(sheet, (0, 0))
    whole.paste(small, (0, sheet.height + 4))
    whole.save(sys.argv[2])
