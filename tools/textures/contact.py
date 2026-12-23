"""Contact sheets of all block textures, two by two as they join in the world: contact.py <out folder> [name part ...]"""
import os
import sys

from PIL import Image, ImageDraw

D = os.path.join(os.path.dirname(__file__), "..", "..", "src/main/resources/assets/frostbound/textures/block")
out, parts = sys.argv[1], sys.argv[2:]
names = [f[:-4] for f in sorted(os.listdir(D)) if f.endswith(".png") and (not parts or any(p in f for p in parts))]
names = [n for n in names if parts or not (n.startswith(("storybook_page_", "star_chart_tile_", "star_chart_lines_")) or n[-2:] in ("_2", "_3"))]
cell, cols, rows = 96, 16, 10
for s in range(0, len(names), cols * rows):
    part = names[s:s + cols * rows]
    sheet = Image.new("RGB", (cols * (cell + 4), ((len(part) + cols - 1) // cols) * (cell + 14)), (24, 24, 26))
    d = ImageDraw.Draw(sheet)
    for i, n in enumerate(part):
        im = Image.open(os.path.join(D, n + ".png")).convert("RGBA")
        im = im.crop((0, 0, im.width, min(im.height, im.width)))
        im = im.resize((cell // 2, cell // 2), Image.NEAREST) if im.width <= 48 else im.resize((cell // 2, cell // 2))
        field = Image.new("RGBA", (cell, cell), (96, 110, 130, 255))
        for a in (0, 1):
            for b in (0, 1):
                field.alpha_composite(im, (a * cell // 2, b * cell // 2))
        x, y = i % cols * (cell + 4), i // cols * (cell + 14)
        sheet.paste(field.convert("RGB"), (x, y + 11))
        d.text((x + 1, y), n[:16] if len(n) < 17 else n[:9] + "~" + n[-6:], fill=(220, 220, 220))
    sheet.save(os.path.join(out, f"contact_{s // (cols * rows)}.png"))
print(len(names))
