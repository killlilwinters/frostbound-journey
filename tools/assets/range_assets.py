"""The archery range of Almond Gulch: figures on hinges, the bell on the counter, texts. sweet_assets.py takes them in."""
from __future__ import annotations

import os

NS = "frostbound"
MODELS = ("range_target", "range_bell")
FIGURES = ("wolf", "raider", "golem")


def blocks(B) -> list:
    return [B("range_target", "Range Target", model="range_target", tool="axe"), B("range_bell", "Range Bell", model="range_bell")]


LANG = {
    f"item.{NS}.gulch_longbow": "Gulch Longbow",
    f"item.{NS}.gulch_longbow.desc": "Takes its time, then shoots straight",
    f"item.{NS}.candy_cane_arrow": "Candy Cane Arrow",
    f"item.{NS}.candy_cane_arrow.desc": "Sticks to whoever it hits: slow and weak for a while",
    f"entity.{NS}.candy_cane_arrow": "Candy Cane Arrow",
    f"range.{NS}.bells": "Round One: Bells",
    f"range.{NS}.bells.rule": "They stand still. %s of %s, in forty-five seconds",
    f"range.{NS}.rails": "Round Two: Rails",
    f"range.{NS}.rails.rule": "They ride along the beam. %s of %s",
    f"range.{NS}.coyotes": "Round Three: Coyotes",
    f"range.{NS}.coyotes.rule": "Two seconds each, anywhere. %s of %s",
    f"range.{NS}.score_time": "%s   %s of %s   %s s",
    f"range.{NS}.score": "%s   hit %s of %s   (%s in all)",
    f"range.{NS}.points": "%s points",
    f"range.{NS}.busy": "Somebody is shooting. Wait for the bell.",
    f"range.{NS}.few": "There is not enough to shoot at. The bell needs four targets that can be seen from here.",
    f"range.{NS}.given_up": "The bell ends the round.",
    f"range.{NS}.away": "Nobody at the counter. The round is over.",
    f"range.{NS}.failed": "%s: %s hit out of %s. It takes %s. Ring again when your arm has rested.",
    f"range.{NS}.won": "%s has shot the whole course at the range, with %s points!",
}


def board(who: str, picture, lying: bool) -> list:
    """The figure sawn out: painted in front, bare boards behind, two pixels thick, at the front edge of its block, on a hinge. Lying down it is the same board, tipped over backward."""
    alpha, runs = picture.load(), []
    for y in range(16):
        x = 0
        while x < 16:
            if not alpha[x, y][3]:
                x += 1
                continue
            a = x
            while x < 16 and alpha[x, y][3]:
                x += 1
            same = next((r for r in runs if r[0] == a and r[1] == x and r[3] == y), None)
            if same:
                same[3] = y + 1
            else:
                runs.append([a, x, y, y + 1])
    out = []
    for a, b, y0, y1 in runs:
        def paint(*uv):
            return {"uv": list(uv), "texture": "#sheet"}

        out.append({"from": [16 - b, 16 - y1, 0], "to": [16 - a, 16 - y0, 2], "faces": {
            "north": paint(a, y0, b, y1), "south": {"uv": [16 - b, y0, 16 - a, y1], "texture": "#wood"}, "east": paint(a, y0, a + 1, y1), "west": paint(b - 1, y0, b, y1),
            "up": paint(a, y0, b, y0 + 1), "down": paint(a, y1 - 1, b, y1)}})
    if lying:
        for e in out:
            e["rotation"] = {"origin": [8, 1, 2], "axis": "x", "angle": 84}
    wood = {"texture": "#wood"}
    for x in (4, 10):                                                                                # two battens that hold the hinge
        out.append({"from": [x, 0, 2], "to": [x + 2, 1, 14], "faces": {"up": wood | {"uv": [2, 2, 4, 14]}, "down": wood | {"uv": [2, 2, 4, 14]}, "south": wood | {"uv": [2, 0, 4, 1]},
                                                                      "north": wood | {"uv": [2, 0, 4, 1]}, "east": wood | {"uv": [2, 5, 14, 6]}, "west": wood | {"uv": [2, 5, 14, 6]}}})
    return out


def block(frm, to, tex) -> dict:
    x0, y0, z0, x1, y1, z1 = *frm, *to
    f = {"north": (16 - x1, 16 - y1, 16 - x0, 16 - y0), "south": (x0, 16 - y1, x1, 16 - y0), "west": (z0, 16 - y1, z1, 16 - y0), "east": (16 - z1, 16 - y1, 16 - z0, 16 - y0), "up": (x0, z0, x1, z1), "down": (x0, 16 - z1, x1, 16 - z0)}
    return {"from": list(frm), "to": list(to), "faces": {side: {"uv": list(uv), "texture": "#" + tex} for side, uv in f.items()}}


BELL = [block((3, 0, 4), (13, 1, 12), "foot"), block((3, 1, 7), (5, 11, 9), "post"), block((11, 1, 7), (13, 11, 9), "post"), block((5, 9, 7), (11, 11, 9), "post"),
        block((7, 8, 7), (9, 9, 9), "brass"), block((6, 4, 6), (10, 8, 10), "brass"), block((5, 3, 5), (11, 4, 11), "brass"), block((7.5, 2, 7.5), (8.5, 3, 8.5), "post")]


def model(b, g) -> str:
    from PIL import Image

    models, states, turn = os.path.join(g.ASSETS, "models", "block"), os.path.join(g.ASSETS, "blockstates", b.id + ".json"), [{} if not i else {"y": 90 * i} for i in range(4)]
    ways = list(zip(("north", "east", "south", "west"), turn))
    if b.id == "range_bell":
        g.w(os.path.join(models, "range_bell.json"), {"parent": "minecraft:block/thin_block", "textures": {"foot": "minecraft:block/spruce_planks", "post": "minecraft:block/stripped_dark_oak_log", "brass": f"{NS}:block/brass_block",
                                                                                                "particle": f"{NS}:block/brass_block"}, "elements": BELL})
        g.w(states, {"variants": {f"facing={d}": {"model": f"{NS}:block/range_bell"} | y for d, y in ways}})
        return f"{NS}:block/range_bell"
    for who in FIGURES:
        sheet = f"{NS}:block/range_target_{who}"
        with Image.open(os.path.join(g.ASSETS, "textures", "block", f"range_target_{who}.png")) as pic:
            pic = pic.convert("RGBA")
        for lying in (False, True):
            g.w(os.path.join(models, f"range_target_{who}{'_down' if lying else ''}.json"), {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": {"sheet": sheet, "wood": "minecraft:block/spruce_planks", "particle": "minecraft:block/spruce_planks"},
                                                                                            "elements": board(who, pic, lying)})
    g.w(states, {"variants": {f"down={str(lying).lower()},facing={d},figure={i}": {"model": f"{NS}:block/range_target_{who}{'_down' if lying else ''}"} | y
                              for i, who in enumerate(FIGURES) for lying in (False, True) for d, y in ways}})
    return g.generated_item(b.id, f"{NS}:block/range_target_wolf")


def recipes(shaped) -> None:
    n = lambda s: f"{NS}:{s}"  # noqa: E731
    shaped("range_target", ["HP", "RP"], {"H": "minecraft:white_dye", "P": "#minecraft:planks", "R": "minecraft:red_dye"}, n("range_target"), 3, cat="misc")
    shaped("range_bell", ["LGL", " N ", "SSS"], {"L": "minecraft:stick", "G": "minecraft:gold_ingot", "N": "minecraft:note_block", "S": "#minecraft:wooden_slabs"}, n("range_bell"), cat="misc")
