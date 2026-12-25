"""Blocks and items of the Cotton Candy Orchard: spun sugar, floss, paper stems, the sugar spinner. sweet_assets.py loads this and gen_assets.py writes everything."""
from __future__ import annotations

import os

from boxmodel import box

NS = "frostbound"
COLORS = (("pink", "Pink"), ("lilac", "Lilac"), ("lemon", "Lemon"))
MODELS = ("floss", "cone", "spinner")
SUGAR = f"#{NS}:cotton_candy"

# What stays bare when it snows. A crown under a white cap would no longer be pink.
BARE = [f"{c}_{k}" for c, _ in COLORS for k in ("cotton_candy", "floss")] + ["paper_stem", "sugar_spinner"]

ITEMS = [("cotton_candy_rips", "Cotton Candy Rips")]
LANG = {
    f"biome.{NS}.cotton_candy_orchard": "Cotton Candy Orchard",
    f"subtitles.{NS}.entity.raccoon.sad": "Raccoon misses something",
}


def blocks(B) -> list:
    n = lambda s: f"{NS}:{s}"  # noqa: E731
    return [
        *(B(f"{c}_cotton_candy", f"{name} Cotton Candy", model="varied", tool=None, item_tags=[n("cotton_candy")]) for c, name in COLORS),
        *(B(f"{c}_cotton_candy_cone", f"{name} Cotton Candy Cone", model="cone", tool=None, tags=["minecraft:saplings"], item_tags=["minecraft:saplings", n("raccoon_food")]) for c, name in COLORS),
        *(B(f"{c}_floss", f"{name} Floss", model="floss", tool=None) for c, name in COLORS),
        *(B(f"{c}_floss_strands", f"Hanging {name} Floss", model="hanging_icing", tool=None) for c, name in COLORS),
        B("paper_stem", "Paper Stem", model="column", tool="axe", tags=["minecraft:logs"]),
        B("sugar_spinner", "Sugar Spinner", model="spinner"),
        B("spun_ice", "Spun Ice", model="cross", tool=None, loot="none", item=False),
    ]


def model(b, g) -> str:
    m = os.path.join(g.ASSETS, "models", "block")
    put = lambda name, obj: g.w(os.path.join(m, name + ".json"), obj)  # noqa: E731
    bs, me, t = os.path.join(g.ASSETS, "blockstates", b.id + ".json"), g.ref(b.id), g.tex
    if b.model == "cone":
        put(b.id, {"parent": "minecraft:block/cross", "textures": {"cross": t(b.id)}})
        g.w(bs, g.single(b))
        return g.generated_item(b.id, f"{NS}:item/{b.id}")
    if b.model == "floss":                          # flat on the ground and turned four ways, like the game's own leaf litter
        put(b.id, {"ambientocclusion": False, "textures": {"particle": t(b.id), "floss": t(b.id)}, "elements": [
            {"from": [0, 0.25, 0], "to": [16, 0.25, 16], "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#floss"}, "down": {"uv": [0, 16, 16, 0], "texture": "#floss"}}}]})
        g.w(bs, {"variants": {"": [{"model": me} | ({"y": 90 * k} if k else {}) for k in range(4)]}})
        return g.generated_item(b.id, t(b.id))
    copper, foot = "minecraft:block/copper_block", t("sugar_spinner_foot")
    put(b.id, {"parent": "minecraft:block/block", "textures": {"particle": copper, "copper": copper, "foot": foot, "head": "minecraft:block/cut_copper"}, "elements": [
        box("foot", (3, 0, 3), (13, 3, 13), cull=("down",)), box("copper", (5, 3, 5), (11, 4, 11), faces=("north", "south", "west", "east")),
        box("copper", (1, 4, 1), (15, 6, 15)),
        box("copper", (1, 6, 1), (3, 13, 15), faces=("up", "north", "south", "west", "east")), box("copper", (13, 6, 1), (15, 13, 15), faces=("up", "north", "south", "west", "east")),
        box("copper", (3, 6, 1), (13, 13, 3), faces=("up", "north", "south")), box("copper", (3, 6, 13), (13, 13, 15), faces=("up", "north", "south")),
        box("head", (6, 6, 6), (10, 9, 10), faces=("up", "north", "south", "west", "east"))]})
    parts = [{"apply": {"model": me}}]
    sugar = {"textures": {"particle": copper, "sugar": "minecraft:block/white_concrete_powder"}}
    for n in (1, 2):
        put(f"{b.id}_sugar_{n}", sugar | {"elements": [box("sugar", (6.5, 9, 6.5), (9.5, 9 + n, 9.5), faces=("up", "north", "south", "west", "east"))]})
        parts.append({"when": {"stage": str(n)}, "apply": {"model": f"{me}_sugar_{n}"}})
    for c, _ in COLORS:
        sheet = lambda y, turn: {"from": [3, y, 3], "to": [13, y, 13], "faces": {d: {"uv": [3, 3, 13, 13] if d == "up" else [3, 13, 13, 3], "texture": "#thread", "rotation": turn} for d in ("up", "down")}}  # noqa: E731
        put(f"{b.id}_{c}_turning", {"ambientocclusion": False, "textures": {"particle": t(f"{c}_cotton_candy"), "thread": t(f"{c}_floss_turning")}, "elements": [sheet(9.6, 0), sheet(10.8, 90), sheet(12, 180)]})
        put(f"{b.id}_{c}_done", {"textures": {"particle": t(f"{c}_cotton_candy"), "candy": t(f"{c}_cotton_candy")}, "elements": [
            box("candy", (3.02, 6.02, 3.02), (12.98, 14, 12.98), faces=("up", "north", "south", "west", "east")), box("candy", (4.5, 14, 4.5), (11.5, 16, 11.5), faces=("up", "north", "south", "west", "east"))]})
        parts += [{"when": {"stage": "3", "flavor": c}, "apply": {"model": f"{me}_{c}_turning"}}, {"when": {"stage": "4", "flavor": c}, "apply": {"model": f"{me}_{c}_done"}}]
    g.w(bs, {"multipart": parts})
    return me


def recipes(shaped, shapeless) -> None:
    n = lambda s: f"{NS}:{s}"  # noqa: E731
    shapeless("cotton_candy_rips", [SUGAR], n("cotton_candy_rips"), 4)
    for c, _ in COLORS:
        shaped(f"{c}_cotton_candy_cone", ["C", "P"], {"C": n(f"{c}_cotton_candy"), "P": "minecraft:paper"}, n(f"{c}_cotton_candy_cone"))
        shaped(f"{c}_cotton_candy", ["FF", "FF"], {"F": n(f"{c}_floss")}, n(f"{c}_cotton_candy"))
        shaped(f"{c}_floss_strands", ["F", "F"], {"F": n(f"{c}_floss")}, n(f"{c}_floss_strands"), 2)
    shapeless("paper_from_paper_stem", [n("paper_stem")], "minecraft:paper", 2)
    shaped("sugar_spinner", ["C C", "CIC", "CRC"], {"C": "minecraft:copper_ingot", "I": "minecraft:iron_ingot", "R": "minecraft:redstone"}, n("sugar_spinner"))


def extras(g) -> None:
    """What a raccoon carries about and thinks is worth giving: whatever shines."""
    e, n, mc = g.item_entry, lambda s: f"{NS}:{s}", lambda s: f"minecraft:{s}"
    found = [e(mc("gold_nugget"), 12, 1, 4), e(mc("copper_nugget"), 12, 2, 6), e(mc("iron_nugget"), 10, 2, 5), e(mc("glass_bottle"), 7), e(mc("amethyst_shard"), 8, 1, 2), e(mc("emerald"), 6), e(mc("feather"), 6, 1, 3),
             e(mc("string"), 6, 1, 3), e(n("clockwork_gear"), 6), e(n("clockwork_scrap"), 6, 1, 2), e(n("small_red_lollipop"), 5), e(n("small_yellow_lollipop"), 5), e(n("ruby_solstice_shard"), 4), e(n("gold_solstice_shard"), 4),
             e(n("aurora_dust"), 5, 1, 2), e(mc("bell"), 1), e(mc("spyglass"), 1), e(mc("name_tag"), 2), e(mc("clock"), 1), e(mc("diamond"), 1)]
    g.w(os.path.join(g.DATA, NS, "loot_table", "gameplay", "raccoon_treasure.json"), {"type": "minecraft:gift", "pools": [{"rolls": 1, "entries": found}], "random_sequence": f"{NS}:gameplay/raccoon_treasure"})
