"""The machines of the Confectionery Works: table, models and recipes. sweet_assets.py takes them in."""
from __future__ import annotations

import json
import os

from boxmodel import box, turned as tilt

NS = "frostbound"
SIDES = ("north", "east", "south", "west")
DIAMOND = "needs_diamond_tool"
MODELS = ("pressure_valve", "vault_lock", "dispatch_lever", "sweet_conveyor")


def blocks(B) -> list:
    return [
        B("tempered_chocolate_bricks", "Tempered Chocolate Bricks", tier=DIAMOND),
        B("sweet_conveyor", "Sweets Conveyor", model="sweet_conveyor"),
        B("pressure_valve", "Copper Pressure Valve", model="pressure_valve", tier="needs_iron_tool"),
        B("steam_shutter", "Steam Shutter", tier=DIAMOND),
        B("vault_plate", "Vault Plate", tier=DIAMOND),
        B("vault_rib", "Vault Rib", tier=DIAMOND),
        B("vault_lock", "Confectioner's Vault Lock", model="vault_lock", tier=DIAMOND, loot="none", item=False),
        B("dispatch_lever", "Sky-Rail Dispatch Lever", model="dispatch_lever", loot="none", item=False),
        B("confectioner_treasury_chest", "Confectioner's Treasury Chest", model="unseen", tex={"particle": "vault_rib"}, loot="none", item=False),
    ]


LANG = {
    "message.frostbound.works.vault": "Locked. It wants a golden key.",
    "message.frostbound.works.lever.mended": "The switch moves again.",
    "message.frostbound.works.lever.broken": "The handle has come off. A brass wrench would mend it.",
    "message.frostbound.works.valve": "Wheels open: %s of %s",
    "message.frostbound.works.steam": "Full steam! Behind the boilers a shutter goes up.",
    "message.frostbound.works.thawed": "The ice lets go, and the great spout runs again.",
    "message.frostbound.works.goblins": "The belts belong to the Works again.",
    "message.frostbound.works.express": "The Sky-Rail is running. All aboard!",
    "message.frostbound.works.here": "The train is standing right there.",
    "message.frostbound.works.called": "You ring for the train.",
    "message.frostbound.works.armour": "The ice on him turns everything aside. Steam might not care.",
    "entity.frostbound.nettie_nougat": "Nettie Nougat",
    "frostbound.nettie.steam.0": "Somebody with arms! Good. Nettie Nougat, forewoman. We have no steam. There are three wheels in the boiler house, through the brick passage. Three good turns each.",
    "frostbound.nettie.steam.1": "One wheel is down in the pit, beside the furnace. Two are up on the galleries. They are frozen fast, so mean it.",
    "frostbound.nettie.steam.2": "When all three are open, the shutter behind the boilers goes up by itself. Mind the belts after that. We have goblins.",
    "frostbound.nettie.goblins": "The goblins have my good wrench. Their foreman runs about on the belts with it, as if he had ever mended anything in his life.",
    "frostbound.nettie.frozen.0": "Behind that door is the tempering wing. The cold came in there, through the pipes, at eight minutes to twelve. Something very big came with it, and stayed.",
    "frostbound.nettie.frozen.1": "He wears ice like other people wear an apron. Steam takes it off him. There are taps along the walls: open one while he stands beside it.",
    "frostbound.nettie.frozen.2": "Take a skewer, warm your hands, and come back in here whenever you are cold. Nothing made of ice lasts long beside my ovens.",
    "frostbound.nettie.spare_key": "You beat him? And the key is gone? Then take mine. And not a word to the counting house. They think that there is only one.",
    "frostbound.nettie.vault": "The vault is at the far end of the tempering wing. The lock sits in the middle of the door. There is no trick to it. We thought that would confuse people.",
    "frostbound.nettie.spare_wrench": "No wrench? Here, the old one. It squeaks, but it has mended that switch eleven times.",
    "frostbound.nettie.roof": "One thing is left: the switch on the roof, up the stairs behind the vault. Mend it with the wrench, pull it, and stand back. The old engine has waited as long as we have.",
    "frostbound.nettie.done.0": "Do you hear that? In. And out. Thirteen seconds. I had forgotten how loud it is.",
    "frostbound.nettie.done.1": "The cocoa is on its way to the Citadel. When the old man is home again, tell him that the night shift says good morning.",
    "frostbound.nettie.done.2": "The Express goes to the Citadel gate and back, all day long. No tickets. We tried tickets once, and the collector ate them.",
    "frostbound.nettie.done.3": "My cousin Hal has written. He has sold somebody this factory. I wrote back that he should come and show them around himself.",
}


def chests(e, lore) -> dict[str, list]:
    """What the Works keep in their barrels and in the great chest. The share is weighed out once for everybody who has helped."""
    n = lambda s: f"{NS}:{s}"  # noqa: E731
    mc = lambda s: f"minecraft:{s}"  # noqa: E731
    return {
        "works_pantry": [(3, 6, [e(mc("cocoa_beans"), 12, 5, 16), e(mc("sugar"), 11, 4, 14), e(n("cocoa_ingot"), 9, 2, 6), e(n("marshmallow"), 9, 3, 9), e(n("graham_wafer"), 7, 3, 9), e(n("peppermint_essence"), 5, 1, 4), e(n("chocolate_bucket"), 5),
                                 e(n("caramel_bucket"), 4), e(n("crystallized_sugar_shard"), 7, 2, 7), e(n("hot_cocoa_mug"), 8, 1, 3), e(mc("bucket"), 4), e(n("gingerbread_cookie"), 8, 3, 9)]), (0, 1, [e(n("golden_truffle"), 5), e(mc("diamond"), 2, 1, 2)])],
        "works_office": [(3, 5, [e(mc("paper"), 10, 4, 12), e(mc("clock"), 5), e(mc("emerald"), 9, 2, 8), e(mc("gold_ingot"), 7, 2, 6), e(mc("book"), 7, 1, 3), e(mc("map"), 4), e(n("festive_scarf"), 7), e(n("hot_cocoa_mug"), 8, 1, 2), e(n("santa_hat"), 3),
                                 e(mc("candle"), 7, 1, 4)]), (0, 1, [lore("works_shift"), lore("works_ledger"), e(n("golden_truffle"), 3), e(n("music_disc_clockwork_toybox"), 1)])],
        "works_ovens": [(1, 1, [e(n("marshmallow_skewer"), 1, 6, 10)]), (4, 6, [e(n("toasted_marshmallow_skewer"), 12, 2, 5), e(n("hot_cocoa_mug"), 12, 2, 4), e(n("campfire_smore"), 9, 1, 3), e(n("gingerbread_cookie"), 9, 4, 10), e(mc("bread"), 8, 3, 7),
                                                                                e(mc("charcoal"), 6, 3, 9), e(n("golden_truffle"), 4, 1, 2), e(mc("golden_apple"), 2)])],
        "works_tools": [(4, 7, [e(mc("iron_ingot"), 11, 3, 10), e(mc("copper_ingot"), 11, 4, 14), e(n("glass_fluid_pipe"), 9, 4, 12), e(n("copper_pipe_joint"), 8, 2, 6), e(n("copper_pipe_valve"), 5, 1, 3), e(mc("redstone"), 8, 4, 12),
                                e(n("sweet_conveyor"), 7, 3, 9), e(mc("iron_chain"), 7, 2, 6), e(mc("powered_rail"), 5, 2, 8), e(mc("iron_pickaxe"), 3)]), (0, 1, [e(mc("diamond"), 3, 1, 3), e(n("brass_block"), 4, 1, 3)])],
        "works_treasury": [(1, 1, [e(n("candy_cane_battleaxe"), 1)]), (1, 1, [e(n("candy_cane_pickaxe"), 1)]), (1, 1, [e(n("golden_truffle"), 1, 6, 10)]), (1, 1, [e(n("glass_fluid_pipe"), 1, 24, 48)]),
                           (1, 1, [e(n("chocolate_bucket"), 1)]), (1, 1, [e(n("caramel_bucket"), 1)]), (1, 1, [e(n("gold_gift_block"), 1, 2, 4)]),
                           (3, 5, [e(n("cocoa_ingot"), 10, 6, 16), e(mc("gold_block"), 6, 1, 3), e(n("copper_pipe_valve"), 5, 2, 5), e(n("truffle_shard"), 7, 4, 10), e(n("brass_block"), 5, 3, 8), e(mc("golden_apple"), 4, 1, 2)])],
        "works_treasury_share": [(1, 1, [e(n("golden_truffle"), 1, 4, 6)]), (1, 1, [e(n("cocoa_ingot"), 1, 4, 9)]), (1, 1, [e(n("gold_gift_block"), 1, 1, 2)]),
                                 (2, 3, [e(mc("gold_ingot"), 9, 4, 11), e(mc("diamond"), 6, 1, 3), e(mc("emerald"), 8, 4, 12), e(mc("experience_bottle"), 6, 3, 8), e(n("rainbow_nectar"), 6, 1, 2), e(mc("enchanted_golden_apple"), 1)])],
    }


def ring(key: str, cx: float, cy: float, z: float, r: float, turn: float, thick: float = 1.0, deep: float = 1.0) -> list:
    """An eight-sided hand wheel with four spokes, seen from the north, turned by 0, 22.5, 45 or 67.5 degrees."""
    out, half = [], r * 0.4142
    base = {0: 0, 22.5: 22.5, 45: 45, 67.5: -22.5}[turn]
    for more in (0, 45 if base <= 0 else -45):
        for a, b in (((cx - half, cy + r - thick), (cx + half, cy + r)), ((cx - half, cy - r), (cx + half, cy - r + thick)),
                     ((cx - r, cy - half), (cx - r + thick, cy + half)), ((cx + r - thick, cy - half), (cx + r, cy + half))):
            e = box(key, (a[0], a[1], z), (b[0], b[1], z + deep))
            if base + more:
                tilt(e, "z", base + more, (cx, cy, z))
            out.append(e)
    for a, b in (((cx - r + thick, cy - 0.5), (cx + r - thick, cy + 0.5)), ((cx - 0.5, cy - r + thick), (cx + 0.5, cy + r - thick))):
        e = box(key, (a[0], a[1], z + 0.2), (b[0], b[1], z + deep - 0.2))
        out.append(tilt(e, "z", base, (cx, cy, z)) if base else e)
    out.append(box(key, (cx - 1.5, cy - 1.5, z - 0.5), (cx + 1.5, cy + 1.5, z + deep + 0.5)))
    return out


def model(b, g, put, bs, me, t, turned) -> str:
    if b.model == "pressure_valve":
        for n, turn in enumerate((0, 22.5, 45, 67.5)):
            parts = [box("copper", (2, 0, 12), (14, 14, 16), cull=("south",)), box("band", (3, 2, 11), (13, 10, 12), faces=("up", "down", "north", "east", "west")),
                     box("band", (7, 5, 7), (9, 7, 11), faces=("up", "down", "east", "west")),
                     {"from": [4, 8, 10], "to": [12, 16, 11], "faces": {"north": {"uv": [0, 0, 8, 8], "texture": "#gauge"}, **{s: {"uv": [0, 0, 8, 1] if s in ("up", "down") else [0, 0, 1, 8], "texture": "#band"} for s in ("up", "down", "east", "west")}}},
                     box("band", (5, 9, 11), (11, 15, 13), faces=("up", "east", "west"))]
            parts += ring("wheel", 8, 6, 6, 6, turn)
            if n == 0:                                                                             # frozen fast
                parts += [box("ice", (1, 0, 8), (5, 3, 13)), box("ice", (2, 3, 7), (4, 5, 12)), box("ice", (10, 1, 5), (13, 4, 9)), box("ice", (11, 0, 9), (15, 6, 13)), box("ice", (12, -2, 10), (14, 0, 12)), box("ice", (2, -3, 9), (3, 0, 10))]
            put(f"{b.id}_{n}", {"parent": "minecraft:block/block", "textures": {"particle": t("copper_pipe_joint"), "copper": t("copper_pipe_joint"), "band": t("copper_band"), "wheel": "minecraft:block/red_terracotta",
                                                                                 "gauge": t(f"pressure_gauge_{n}")} | ({"ice": "minecraft:block/packed_ice"} if n == 0 else {}), "elements": parts})
        g.w(bs, {"variants": {f"facing={d},turns={n}": turned(f"{me}_{n}", d) for d in SIDES for n in range(4)}})
        return me + "_3"
    if b.model == "vault_lock":
        rim = ("north", "up", "down", "east", "west")
        put(b.id, {"parent": "minecraft:block/block", "textures": {"particle": t("vault_rib"), "rib": t("vault_rib"), "dial": t("vault_dial")}, "elements": [
            box("rib", (0, 0, 0), (16, 16, 16), cull=("south", "up", "down", "east", "west")),
            box("dial", (4, 12, -2), (12, 14, 0), faces=rim), box("dial", (2, 4, -2), (14, 12, 0), faces=rim), box("dial", (4, 2, -2), (12, 4, 0), faces=rim)]})
        g.w(bs, {"variants": {f"facing={d}": turned(me, d) for d in SIDES}})
        return me
    if b.model == "dispatch_lever":
        tex = {"particle": t("weathered_brass_block"), "brass": t("weathered_brass_block"), "iron": t("sweet_conveyor_frame"), "grip": "minecraft:block/red_terracotta", "rod": t("worn_iron")}
        foot = [box("iron", (2, 0, 3), (14, 2, 13), cull=("down",)), box("brass", (4, 2, 4), (12, 9, 12), faces=("up", "north", "south", "east", "west")), box("iron", (5, 9, 5), (7, 11, 11)), box("iron", (9, 9, 5), (11, 11, 11))]
        for name, lean in (("broken", None), ("ready", -45), ("sent", 45)):
            parts = [dict(p) for p in foot]
            if lean is None:                                                                       # the handle lies where it fell
                parts += [box("rod", (7, 9, 7), (9, 12, 9)), box("rod", (0, 0, 14), (9, 1, 15)), box("grip", (9, 0, 13.5), (13, 2, 15.5))]
            else:
                parts += [tilt(box("rod", (7.5, 8, 7.5), (8.5, 20, 8.5)), "x", lean, (8, 9, 8)), tilt(box("grip", (7, 20, 7), (9, 25, 9)), "x", lean, (8, 9, 8))]
            put(f"{b.id}_{name}", {"parent": "minecraft:block/block", "textures": tex, "elements": parts})
        g.w(bs, {"variants": {f"facing={d},mended={str(m).lower()},powered={str(p).lower()}": turned(f"{me}_{'broken' if not m else 'sent' if p else 'ready'}", d) for d in SIDES for m in (True, False) for p in (True, False)}})
        return me + "_ready"
    # the belts of the Citadel, in dark iron and liquorice
    src = json.load(open(os.path.join(g.ASSETS, "models", "block", "toy_conveyor.json"), encoding="utf-8"))
    put(b.id, src | {"textures": {"particle": t("sweet_conveyor_frame"), "belt": t("sweet_belt"), "rail": t("weathered_brass_block"), "frame": t("sweet_conveyor_frame"), "end": t("sweet_belt")}})
    g.w(bs, {"variants": {f"facing={d}": turned(me, d) for d in SIDES}})
    return me


def recipes(shaped, shapeless) -> None:
    n = lambda s: f"{NS}:{s}"  # noqa: E731
    shaped("tempered_chocolate_bricks", ["CBC", "BIB", "CBC"], {"C": n("cocoa_ingot"), "B": n("chocolate_bricks"), "I": "minecraft:iron_ingot"}, n("tempered_chocolate_bricks"), 8)
    shaped("sweet_conveyor", ["DDD", "IRI"], {"D": "minecraft:dried_kelp", "I": "minecraft:iron_ingot", "R": "minecraft:redstone"}, n("sweet_conveyor"), 6)
    shaped("pressure_valve", ["NIN", "ICI", "NIN"], {"N": "minecraft:copper_nugget", "I": "minecraft:copper_ingot", "C": n("copper_pipe_valve")}, n("pressure_valve"))
    shaped("steam_shutter", ["III", "BBB", "III"], {"I": "minecraft:iron_ingot", "B": "minecraft:iron_bars"}, n("steam_shutter"), 6)
    shaped("vault_plate", ["I#I", "#I#", "I#I"], {"I": "minecraft:iron_ingot", "#": "minecraft:polished_deepslate"}, n("vault_plate"), 8)
    shaped("vault_rib", ["###", "#P#", "###"], {"#": n("brass_block"), "P": n("vault_plate")}, n("vault_rib"), 8)
