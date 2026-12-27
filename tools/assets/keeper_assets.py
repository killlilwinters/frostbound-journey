"""The one cathedral of a world: the frozen land round it, the seal, the Spark and the things its keeper leaves behind. tale_assets.py calls this."""
from __future__ import annotations

import os

from boxmodel import box, boxes, turned
from tale_assets_4_6 import BRIGHT

NS = "frostbound"
WITHER = ["minecraft:wither_immune", "minecraft:dragon_immune"]


def blocks(B, family, LEAF) -> list:
    return [
        B("cursed_permafrost", "Cursed Permafrost", model="varied", tier="needs_diamond_tool", tags=WITHER + [f"{NS}:feature_ground"]),
        B("creeping_frost", "Creeping Frost", model="creeping", loot="silk:"),
        B("ice_bound_log", "Ice-Bound Log", model="column", loot="silk:", tags=["minecraft:logs"]),
        B("ice_bound_leaves", "Ice-Bound Leaves", loot="silk:", tags=["minecraft:leaves"]),
        B("rimed_husk", "Rimed Husk", model="cross", tool=None, loot="shears"),
        B("rimed_glass_pane", "Rimed Glass Pane", model="pane", tool=None, loot="silk:", tex={"pane": "rimed_glass", "edge": "rimed_glass_edge"}),
        B("frozen_lantern", "Frozen Lantern", model="lantern"),
        B("weathered_headstone", "Weathered Headstone", model="headstone"),
        B("bell_rope", "Bell Rope", model="rope", tool=None),
        B("seal_ice", "Ice of the Seal", model="seal", tool=None, loot="none", tags=WITHER),
        B("spire_anchor", "Heart of Ice", model="anchor", loot="none", tags=WITHER),
        B("spark_shrine", "Shrine of the Spark", model="spark_shrine", tool=None, loot="none", tags=WITHER),
    ]


ITEMS = [("ice_blaze_powder", "Ice Blaze Powder"), ("eye_of_the_solstice", "Eye of the Solstice")]
MODELS = ("headstone", "creeping", "seal", "anchor", "spark_shrine", "rope")
BARE = ["weathered_headstone", "seal_ice", "ice_bound_leaves"]

# What the stones of the churchyard say, one line each. HeadstoneBlock.EPITAPHS is their number.
EPITAPHS = [
    "Matthew Broom, who swept the square. It is still clean. Nobody knows how.", "Agnes Wick. She lit the candles. One of them has never gone out.", "Robin Slate, schoolmaster. He asked where the school had gone.", "Little Posy. She waved at everybody. Please wave back.",
    "The night watchman. All is well, he called, until it was not.", "Hester and Bram Cooper. Married in the old church, buried under the new one.", "A Dog. He waited at the gate. He still does.", "Hob the Carter. He drove our houses up the hill, one wall at a time.",
    "Widow Ansel. They took her roof for the north tower. She never asked for it back.", "Wat Slater, fell from the south spire. The spire was finished on time.",
    "Greta Bell, first ringer. She said the great one hummed when nobody touched it.", "Old Simeon. He said it would stop snowing. He was a patient man.", "Here lies the baker. The oven is still warm on quiet nights. (It is not.)",
    "Nan Fuller. Counted the mourners. Counted again.", "Three masons, one stone. They argued about the lettering.", "Father Lorne, who kept the door open. Nobody asked him to stop until the new one came.",
    "Tamsin Reed, age nine. She has the best view of the bells.", "Edmund Glazier. There is no blue in the west window. He said so to the end.", "Unknown traveler. He had a present with him. We kept it for him.",
    "Marta Oake. She left a candle in the window every night for forty years. It was seen.", "Wendel. He was cold.", "Here lies nobody. The stone was paid for in advance.",
    "Bess the Carthorse. Eleven hundred loads of stone.", "The last sexton but one. Dig deep, he used to say, the frost remembers.", "Alder and Ash, twins. One of them owes the other a nickel.",
    "Prudence Weir. The fountain was her idea.", "Simon Weir. The bill for the fountain was his.", "A Bishop. He came for the wine and stayed for good.", "Lena, who danced. The floor in the old parish church still creaks in three.",
    "Whoever reads this: go home before dusk."]

LANG = {
    **{f"epitaph.frostbound.{k + 1}": line for k, line in enumerate(EPITAPHS)},
    "epitaph.frostbound.blank": "Nothing is carved on it yet",
    "item.frostbound.solstice_spark": "Solstice Spark",
    "item.frostbound.solstice_spark.desc": "Opens the way between the house above the clouds and the world. It is not used up, and it is not lost",
    "item.frostbound.arch_deacons_bell_staff": "Arch-Deacon's Bell Staff",
    "item.frostbound.arch_deacons_bell_staff.desc": "Use it to toll: a ring of frost runs out over the floor",
    "item.frostbound.cursed_mitre": "Cursed Miter",
    "item.frostbound.cursed_mitre.desc": "The Legion takes its wearer for one of its own, from a few steps away",
    "item.frostbound.eye_of_the_solstice.desc": "Throw it and follow: it looks for the light that is locked away",
    "item.frostbound.eye_of_the_solstice.lost": "The eye turns and finds nothing. The light it looks for is not in this world",
    "entity.frostbound.eye_of_the_solstice": "Eye of the Solstice",
    "frostbound.seal.one": "\u00a7bA chain breaks. Somewhere in the other tower a heart of ice begins to beat faster.",
    "frostbound.seal.none": "\u00a7bThe last chain is gone. The seal falls. Something at the altar gets up from its knees.",
    "frostbound.spark.guarded": "The seal burns with cold. Two chains hold it, one from each tower",
    "frostbound.spark.taken": "The Spark is yours. The place over the altar does not grow darker",
    "frostbound.spark.share": "Hold an Aurora Star Ingot to the light and it will take the fire",
    "frostbound.ice_bound.cold": "It is frozen through. No flame in the world warms it while the seal holds",
    "frostbound.ice_bound.held": "It is frozen through. Something warm might wake it",
    "frostbound.keeper.title": "THE FALLEN ARCH-DEACON \u2014 KEEPER OF THE SEAL",
    "frostbound.keeper.seraph": "THE GLACIAL SERAPH \u2014 THE SEAL UNBOUND",
    "frostbound.keeper.wakes": "\u00a7bArch-Deacon Corvin: \u00a77\u00a7o\u201cThe service is not over. Nobody leaves.\u201d",
    "frostbound.keeper.rends": "\u00a77\u00a7oThe seal takes back what it lent him.",
    "frostbound.keeper.falls": "\u00a7eSomewhere far above, a door that was shut for a long time stands ajar.",
}


# --------------------------------------------------------------------------- models
DIRS = ("north", "east", "south", "west", "up", "down")
TIP = {"north": "down", "down": "south", "south": "up", "up": "north", "east": "east", "west": "west"}            # x: 90
TURN = {"north": "east", "east": "south", "south": "west", "west": "north", "up": "up", "down": "down"}           # y: 90
LIE = {"down": (0, 0), "up": (180, 0), "south": (90, 0), "west": (90, 90), "north": (90, 180), "east": (90, 270)}


def _carried(d: str, x: int, y: int) -> str:
    for _ in range(x // 90):
        d = TIP[d]
    for _ in range(y // 90):
        d = TURN[d]
    return d


def star() -> list[dict]:
    """The Solstice Spark: a star of eight points in a ring of gold, white where the light is. It was made to be carried in front of a procession."""
    lit = lambda e: e | {"light_emission": 15}  # noqa: E731
    mid = (8, 8, 8)
    out = [lit(box("light", (6, 6, 6), (10, 10, 10))), lit(turned(box("light", (6.2, 6.2, 6.2), (9.8, 9.8, 9.8)), "z", 45, mid)), lit(turned(box("light", (6.1, 6.1, 6.1), (9.9, 9.9, 9.9)), "y", 45, mid))]
    for k in range(4):                                                      # the long points
        for w, a, b, tex in ((1.5, 10, 12.5, "gold"), (1.0, 12.5, 15, "gold"), (0.5, 15, 17.5, "light")):
            out.append(lit(turned(box(tex, (8 - w, a, 8 - w), (8 + w, b, 8 + w)), "z", 90 * k, mid)))
        for w, a, b, tex in ((1.0, 9.6, 12, "gold"), (0.5, 12, 14, "light")):   # and the short ones between them
            out.append(lit(turned(box(tex, (8 - w, a, 8 - w), (8 + w, b, 8 + w)), "z", 90 * k + 45, mid)))
    for z0, z1 in ((10, 12), (4, 6)):
        out += [lit(box("gold", (7, 7, z0), (9, 9, z1))), lit(box("light", (7.5, 7.5, z1 if z0 > 8 else z0 - 1.6), (8.5, 8.5, z1 + 1.6 if z0 > 8 else z0)))]
    for k in range(8):                                                      # the ring
        out.append(turned(box("gold", (5.6, 12.6, 7.4), (10.4, 13.4, 8.6)), "z", 45 * k + 22.5, mid))
    return out


def staff() -> list[dict]:
    """His staff at two thirds of its size: a bell cote on a pole, with the ice of that night on it."""
    metal = lambda a, b: box("bronze", a, b)  # noqa: E731
    out = boxes("bronze", (7.25, -15, 7.25), (8.75, 14, 8.75))
    out += [metal((6.8, y, 6.8), (9.2, y + 1.3, 9.2)) for y in (-16, -7, 1, 12.6)]
    out += [metal((2.6, 14, 6.9), (13.4, 15.4, 9.1)), metal((2.6, 15.4, 7.2), (4.2, 24, 8.8)), metal((11.8, 15.4, 7.2), (13.4, 24, 8.8)), metal((2, 24, 6.9), (14, 25.4, 9.1))]
    out += [metal((7.2, 22.6, 7.2), (8.8, 24, 8.8)), metal((6.3, 20.6, 6.3), (9.7, 22.6, 9.7)), metal((5.6, 17.6, 5.6), (10.4, 20.6, 10.4)), box("gold", (5, 16.6, 5), (11, 17.6, 11)),
            box("light", (7.3, 15.8, 7.3), (8.7, 16.6, 8.7)) | {"light_emission": 12}]
    for x, w, h, lean in ((8, 2.2, 4.0, 0), (3.2, 1.5, 2.6, 14), (12.8, 1.5, 2.6, -14)):
        out += [turned(box("ice", (x - w / 2, 25.4, 8 - w / 2), (x + w / 2, 25.4 + h, 8 + w / 2)), "z", lean, (x, 25.4, 8)),
                turned(box("ice", (x - w / 4, 25.4 + h, 8 - w / 4), (x + w / 4, 25.4 + h * 1.6, 8 + w / 4)), "z", lean, (x, 25.4, 8))]
    out += [box("ice", (x - 0.4, 14 - h, 7.6), (x + 0.4, 14, 8.4)) for x, h in ((4, 2.4), (12.2, 1.6), (10.4, 1.1))]
    return out


def mitre() -> list[dict]:
    """The stepped mitre: a band, a block and two gables that stand apart. Sixteen units are ten pixels of a player's head."""
    out = [box("gold", (0.8, 10.6, 0.8), (15.2, 14.8, 15.2)), box("slate", (1.6, 14.8, 1.6), (14.4, 20, 14.4))]
    for z0, lean, whole in ((1.2, 5, True), (10.6, -5, False)):
        origin, z1 = (8, 20, z0 + 2.1), z0 + 4.2
        steps = [(1.0, 15.0, 19.6, 23.4), (3.2, 12.8, 23.4, 27.0), (5.2, 10.8, 27.0, 30.2)][:3 if whole else 2]
        for i, (x0, x1, y0, y1) in enumerate(steps):
            d = 0.25 * i
            out.append(turned(box("slate", (x0, y0, z0 + d), (x1, y1, z1 - d)), "x", lean, origin))
            out.append(turned(box("gold", (7.2, y0 + 0.02, z0 + d - 0.3), (8.8, y1, z1 - d + 0.3)), "x", lean, origin))
            out.append(turned(box("ice", (x0 - 0.15, y1 - 0.7, z0 + d - 0.15), (x1 + 0.15, y1 + 0.1, z1 - d + 0.15)), "x", lean, origin))
    out.append(turned(box("light", (7, 21.4, 0.5), (9, 23.4, 1.2)), "x", 5, (8, 20, 3.3)) | {"light_emission": 14})
    out += [turned(box("ice", (7, 26.8, 11.6), (9, 30.6, 13.6)), "x", -5, (8, 20, 12.7)), turned(box("ice", (1.0, 14, 9.2), (3.2, 22, 11.4)), "z", 24, (2, 14, 10)),
            turned(box("ice", (13.2, 14, 6.4), (15, 20.5, 8.2)), "z", -28, (14, 14, 7)), turned(box("ice", (11.8, 14, 13), (13.6, 23, 14.8)), "x", 18, (12, 14, 14))]
    for x in (2.4, 10):                                                     # the two bands that hang down behind
        out += [turned(box("gold", (x, -1.4, 15.2), (x + 3.6, 13, 16)), "x", 8, (8, 13, 15.6)), turned(box("slate", (x + 1.1, -1.0, 15.1), (x + 2.5, 13, 16.1)), "x", 8, (8, 13, 15.6))]
    return out


def model(b, g) -> str | None:
    m, bs = os.path.join(g.ASSETS, "models", "block"), os.path.join(g.ASSETS, "blockstates", b.id + ".json")
    put = lambda name, obj: g.w(os.path.join(m, name + ".json"), obj)  # noqa: E731
    me, t = g.ref(b.id), g.tex
    shape = lambda textures, elements, **more: {"parent": "minecraft:block/block", "textures": {"particle": next(iter(textures.values())), **textures}, "elements": elements, **more}  # noqa: E731
    if b.model == "creeping":
        sheet = lambda key, k: {"from": [0, 0.2, 0], "to": [16, 0.2, 16], **BRIGHT, "faces": {"up": {"uv": [0, 0, 16, 16], "texture": key, "rotation": 90 * k}}}  # noqa: E731
        for k, d in enumerate(DIRS[:4]):
            for i in range(3):
                put(f"{b.id}_{d}_{i}", {"ambientocclusion": False, "textures": {"particle": t(b.id + "_knot"), "arm": t(f"{b.id}_{i}")}, "elements": [sheet("#arm", k)]})
        put(b.id + "_knot", {"ambientocclusion": False, "textures": {"particle": t(b.id + "_knot"), "knot": t(b.id + "_knot")}, "elements": [sheet("#knot", 0)]})
        parts = []
        for on, (x, y) in LIE.items():
            spun = lambda name, x=x, y=y: {"model": f"{me}_{name}"} | ({"x": x} if x else {}) | ({"y": y} if y else {})  # noqa: E731
            parts.append({"apply": spun("knot"), "when": {"facing": on}})
            for d in DIRS:
                base = next((a for a in DIRS[:4] if _carried(a, x, y) == d), None)
                if base:
                    parts.append({"apply": [spun(f"{base}_{i}") for i in range(3)], "when": {"facing": on, d: "true"}})
        g.w(bs, {"multipart": parts})
        return g.generated_item(b.id, f"{NS}:item/{b.id}")
    if b.model == "headstone":
        # four ways to cut a gravestone; its face looks north
        for k in range(4):
            stone = lambda a, z, k=k: box("stone", a, z, north=f"face_{k}")  # noqa: E731
            foot, tx = box("stone", (1, 0, 4), (15, 2, 12), cull=("down",)), {"stone": t("headstone"), f"face_{k}": t(f"headstone_face_{k}")}
            put(f"{b.id}_{k}", shape(tx, (
                [foot, stone((2, 2, 6), (14, 13, 10)), stone((3, 13, 6), (13, 14, 10)), stone((5, 14, 6), (11, 15, 10))],
                [box("stone", (3, 0, 4), (13, 3, 12), cull=("down",)), stone((6, 3, 6.5), (10, 16, 9.5)), stone((2, 8.5, 6.5), (6, 12, 9.5)), stone((10, 8.5, 6.5), (14, 12, 9.5))],
                [turned(stone(a, z), "x", 8, (8, 0, 8)) for a, z in (((2, -0.8, 6), (14, 10, 10)), ((3, 10, 6), (13, 11, 10)), ((5, 11, 6), (11, 12, 10)))],
                [foot, stone((2, 2, 6), (14, 6, 10)), stone((2, 6, 6), (11, 9, 10)), stone((2, 9, 6), (7, 11, 10)), turned(box("stone", (5, 0, 0.2), (13, 2.5, 4)), "y", 14, (9, 0, 2.5))])[k]))
        g.w(bs, {"variants": {f"cut={k},facing={d}": {"model": f"{me}_{k}"} | ({"y": y} if y else {}) for k in range(4) for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
        return f"{me}_0"
    if b.model == "seal":
        names = [b.id + (f"_{k}" if k else "") for k in range(4)]
        for name in names:
            put(name, g.glowing_cube(t(name), 10))
        g.w(bs, {"variants": {"": [{"model": g.ref(name), "weight": w} for name, w in zip(names, (9, 1, 9, 1))]}})
        return me
    if b.model == "anchor":
        # a lump of clear ice that has grown round something, with a light in it that beats
        mid, tx = (8, 8, 8), {"ice": t("spire_anchor_ice"), "heart": t("spire_anchor_heart"), "shard": t("relic_ice")}
        glow = lambda e, n=15: e | {"light_emission": n}  # noqa: E731
        parts = [glow(box("heart", (5.5, 4.5, 5.5), (10.5, 11.5, 10.5))), glow(turned(box("heart", (6, 5, 6), (10, 11, 10)), "y", 45, mid))]
        parts += [glow(box("ice", (2, 1, 2), (14, 14, 14)), 7), glow(turned(box("ice", (2.6, 0, 2.6), (13.4, 15, 13.4)), "y", 45, mid), 7)]
        for (x, y, z), (w, h), axis, a in (((8, 13, 8), (4, 9), "z", 0), ((4, 11, 5), (3, 9), "z", 32), ((12, 11, 10), (3, 8), "z", -36), ((10, 11, 4), (3, 7), "x", -34), ((6, 11, 12), (3, 8), "x", 30),
                                           ((3, 5, 9), (3, 9), "z", 82), ((13, 4, 6), (3, 8), "z", -78), ((8, 5, 13), (3, 8), "x", 80), ((7, 6, 3), (2, 8), "x", -84), ((5, 1, 6), (3, 6), "z", 160), ((11, 1, 10), (2, 7), "z", 196)):
            for i, (width, y0, y1) in enumerate(((w, 0, h * .55), (w - 1, h * .55, h * .85), (max(.6, w - 2), h * .85, h * 1.1))):
                parts.append(glow(turned(box("shard", (x - width / 2, y + y0, z - width / 2), (x + width / 2, y + y1, z + width / 2)), axis, a, (x, y, z)), 4))
        put(b.id, shape(tx, parts))
        g.w(bs, g.single(b))
        return me
    if b.model == "rope":
        tx = {"rope": t("bell_rope"), "wool": t("bell_rope_grip")}
        whole = lambda y0, y1: box("rope", (7, y0, 7), (9, y1, 9), cull=())  # noqa: E731
        put(f"{b.id}_rope", shape(tx, [whole(0, 16)]))
        put(f"{b.id}_grip", shape(tx, [whole(0, 16), box("wool", (6, 1.5, 6), (10, 14.5, 10)), box("wool", (6.5, 0.5, 6.5), (9.5, 15.5, 9.5))]))
        put(f"{b.id}_tail", shape(tx, [whole(8, 16), box("rope", (6.3, 6, 6.3), (9.7, 9, 9.7)), box("rope", (6.8, 4.6, 6.8), (9.2, 6, 9.2))]))
        g.w(bs, {"variants": {f"part={p}": {"model": f"{me}_{p}"} for p in ("rope", "grip", "tail")}})
        return g.generated_item(b.id, f"{NS}:item/{b.id}")
    if b.model == "spark_shrine":
        mid = (8, 8, 8)
        tx = {"gold": t("relic_gold"), "stone": "minecraft:block/polished_blackstone", "slate": t("relic_slate"), "light": t("relic_light")}
        parts = [box("stone", (1, 0, 1), (15, 2, 15), cull=("down",)), box("gold", (2, 2, 2), (14, 3, 14)), box("slate", (4, 3, 4), (12, 5, 12)), turned(box("gold", (5, 5, 5), (11, 6, 11)), "y", 45, mid),
                 box("gold", (6.5, 5, 6.5), (9.5, 8, 9.5)), box("gold", (4, 8, 4), (12, 9, 12)), box("light", (5, 9, 5), (11, 9.4, 11)) | {"light_emission": 15}]
        for k in range(4):
            for a, c in (((7, 8, 1.6), (9, 10.5, 4)), ((7.2, 10.5, 0.8), (8.8, 13, 2.4)), ((7.4, 13, 1.4), (8.6, 14.6, 2.6))):       # four claws, one on each side
                parts.append(turned(box("gold", a, c), "y", 90 * k, mid))
        put(b.id, shape(tx, parts))
        g.w(bs, g.single(b))
        return me
    return None


def loot(b, g):
    return None


def recipes(shaped, shapeless, cook, cut, mix, shapes) -> None:
    n = lambda s: f"{NS}:{s}"  # noqa: E731
    shapeless("eye_of_the_solstice", [n("raw_aurora_star"), n("ice_blaze_powder")], n("eye_of_the_solstice"), 2, "misc")
    cut("weathered_headstone_from_mossy_stone_bricks_stonecutting", "minecraft:mossy_stone_bricks", n("weathered_headstone"), 1)
    shaped("bell_rope", ["S", "W", "S"], {"S": "minecraft:string", "W": "minecraft:red_wool"}, n("bell_rope"), 3, cat="misc")
    shaped("rimed_glass_pane", ["PPP", "PSP", "PPP"], {"P": "minecraft:glass_pane", "S": "minecraft:snowball"}, n("rimed_glass_pane"), 8, cat="misc")


def extras(g) -> None:
    """The things that are models and not pictures."""
    tx = {k: g.tex("relic_" + k) for k in ("gold", "light", "slate", "bronze", "ice")}

    def write(name: str, elements: list[dict], display: dict, hand: bool = False) -> None:
        used = sorted({f["texture"][1:] for e in elements for f in e["faces"].values()})
        g.w(os.path.join(g.ASSETS, "models", "item", name + ".json"), {"textures": {"particle": tx[used[0]], **{k: tx[k] for k in used}}, "elements": elements, "gui_light": "front" if not hand else "side", "display": display})
        g.w(os.path.join(g.ASSETS, "items", name + ".json"), {"model": {"type": "minecraft:model", "model": f"{NS}:item/{name}"}})
    pose = lambda r=(0, 0, 0), t=(0, 0, 0), s=1.0: {"rotation": list(r), "translation": list(t), "scale": [s, s, s]}  # noqa: E731
    write("solstice_spark", star(), {
        "gui": pose((0, 0, 0), (0, 0, 0), 0.86), "ground": pose((0, 0, 0), (0, 3, 0), 0.55), "fixed": pose((0, 180, 0), (0, 0, 0), 1.0), "head": pose((0, 0, 0), (0, 13, 0), 0.8),
        "thirdperson_righthand": pose((0, 90, 0), (0, 4, 1), 0.6), "thirdperson_lefthand": pose((0, 90, 0), (0, 4, 1), 0.6),
        "firstperson_righthand": pose((0, -78, 0), (1.2, 4.2, -2), 0.34), "firstperson_lefthand": pose((0, -78, 0), (1.2, 4.2, -2), 0.34)})
    write("arch_deacons_bell_staff", staff(), {
        "gui": pose((25, 20, -42), (-1.6, -1.6, 0), 0.40), "ground": pose((90, 0, 0), (0, 2, 0), 0.6), "fixed": pose((0, 180, -45), (0, 0, 0), 0.55),
        "thirdperson_righthand": pose((0, 90, 0), (0, 5, 1), 1.0), "thirdperson_lefthand": pose((0, 90, 0), (0, 5, 1), 1.0),
        "firstperson_righthand": pose((-12, 78, 10), (3.2, 0.2, -3.5), 0.42), "firstperson_lefthand": pose((-12, 78, 10), (3.2, 0.2, -3.5), 0.42)}, True)
    write("cursed_mitre", mitre(), {
        "gui": pose((12, 205, 0), (0, -4.2, 0), 0.56), "ground": pose((0, 0, 0), (0, 0, 0), 0.4), "fixed": pose((0, 0, 0), (0, -4, 0), 0.6), "head": pose(),
        "thirdperson_righthand": pose((60, 180, 0), (0, 1, 0), 0.4), "thirdperson_lefthand": pose((60, 180, 0), (0, 1, 0), 0.4),
        "firstperson_righthand": pose((0, 200, 0), (1, 2, -1), 0.3), "firstperson_lefthand": pose((0, 200, 0), (1, 2, -1), 0.3)}, True)
