"""The Sunken Frost-Archives, the Apothecary Greenhouse Bog and the Frozen Lantern Fjord: tables, models, loot, recipes, books and enchantments. tale_assets.py calls this."""
from __future__ import annotations

import os

from boxmodel import box
from books import book
import tale_assets_10_12 as later
from tale_assets_4_6 import GROUND, SIDES, plane

NS = "frostbound"
VIALS = ("red", "amber", "emerald", "cyan")
HERBS = ("hearth_sage", "ember_thyme", "glacier_mint")
POWER = ["minecraft:enchantment_power_provider"]
LOGS = ["minecraft:logs", "minecraft:logs_that_burn"]
title = lambda s: s.replace("_", " ").title()  # noqa: E731


def blocks(B, family, LEAF) -> list:
    wood = dict(tool="axe", tags=["minecraft:planks"], item_tags=["minecraft:planks"])
    return [
        # ---- Sunken Frost-Archives
        B("frosted_bookshelf", "Frosted Bookshelf", model="shelf", tool="axe", loot="books", tags=POWER, tex={"end": "minecraft:block/spruce_planks", "top": "frosted_bookshelf_top"}),
        B("mossy_archive_bookshelf", "Mossy Archive Bookshelf", model="shelf", loot="books", tags=POWER, tex={"end": "minecraft:block/mossy_stone_bricks", "top": "minecraft:block/mossy_stone_bricks"}),
        B("inscribed_storybook_block", "Inscribed Storybook Block", model="varied"),
        B("storybook_page", "Giant Storybook Page", model="page"),
        B("bound_pages", "Bound Pages", model="shelf", tool=None, tex={"end": "bound_pages_top", "top": "bound_pages_top"}),
        B("snow_dusted_flagstone", "Snow-Dusted Flagstone", model="varied", tags=GROUND),
        B("stacked_tomes", "Stacked Tomes", model="tomes", tool="axe", loot="tomes"),
        B("archive_brass_lantern", "Archive Brass Lantern", model="lantern", tags=[f"{NS}:mild_warmth_sources"]),
        # ---- Apothecary Greenhouse Bog
        B("verdigris_greenhouse_frame", "Verdigris Greenhouse Frame"),
        *family(B, "verdigris_greenhouse", "Verdigris Greenhouse", "verdigris_greenhouse_frame", "sl"),
        B("frosted_greenhouse_glass", "Frosted Greenhouse Glass", model="joined", tool=None, loot="silk:"),
        B("frosted_greenhouse_pane", "Frosted Greenhouse Pane", model="pane", tool=None, loot="silk:", tex={"pane": "frosted_greenhouse_glass", "edge": "frosted_greenhouse_pane_edge"}),
        *(B(herb, title(herb), model="cross", tool=None, tags=[f"{NS}:mild_warmth_sources"] if herb != "glacier_mint" else []) for herb in HERBS),
        *(B(f"{herb}_bush", f"Overgrown {title(herb)}", tool="hoe", loot=f"silk:{NS}:{herb}", tags=["minecraft:leaves", f"{NS}:mild_warmth_sources"], item_tags=["minecraft:leaves"]) for herb in HERBS[:2]),
        B("hanging_potion_chime", "Hanging Potion Chime", model="vial", tool=None),
        *(B(f"{c}_frostcap_block", f"{title(c)} Frostcap Block", model="shelf", tool="axe", tex={"end": "frostcap_gills", "top": f"{c}_frostcap_block"}) for c in ("red", "teal")),
        B("frostcap_stem", "Frostcap Stem", model="column", tool="axe"),
        B("bog_willow_log", "Bog Willow Log", model="column", tool="axe", tags=LOGS, item_tags=LOGS),
        B("frosted_willow_leaves", "Frosted Willow Leaves", **LEAF),
        B("frosted_willow_strand", "Frosted Willow Strand", model="strand", tool="hoe", loot="shears"),
        B("snow_dusted_cattail", "Snow-Dusted Cattail", model="tall_cross", tool=None, loot="lower"),
        B("mossy_bog_planks", "Mossy Bog Planks", **wood),
        *family(B, "mossy_bog", "Mossy Bog", "mossy_bog_planks", "slf", "axe"),
        B("cauldron_spring_water", "Cauldron Spring Water", model="fluid", tool=None, loot="none", item=False, tags=[f"{NS}:mild_warmth_sources"], tex={"particle": "cauldron_spring_still"}),
        # ---- Frozen Lantern Fjord
        B("fjord_slate", "Fjord Slate", model="varied", tags=GROUND),
        *family(B, "fjord_slate", "Fjord Slate", "fjord_slate", "slw"),
        B("rope_net_bridge", "Rope-Net Railing", model="net", tool=None),
        B("hanging_fishing_net", "Hanging Fishing Net", model="hung_net", tool=None, tags=["minecraft:climbable"]),
        B("frost_rimed_sail", "Frost-Rimed Sail", tool="hoe"),
        B("harbor_storm_lantern", "Harbor Storm Lantern", model="lantern", tags=[f"{NS}:mild_warmth_sources"]),
        B("lighthouse_beacon_block", "Lighthouse Lens", model="lens"),
    ]


ITEMS = [("cauldron_spring_bucket", "Bucket of Cauldron Spring Water")]
MODELS = ("page", "shelf", "tomes", "pane", "vial", "strand", "net", "hung_net", "lens")
BARE = ["lighthouse_beacon_block", "snow_dusted_flagstone", "storybook_page"]

# The lore of the lecterns. LoreBooks.java has the same list: name, title, author and number of pages.
LORE = {
    "pact": ("What I Saw at the Gate", "A Scribe in Hiding", [
        "I was copying maps in the gatehouse when the pillagers' captain came alone, without his banner. He knelt in the snow, and the snow answered him.",
        "It had a crown and a voice like a lake cracking. \"Bring me every star that falls, so that nobody else can build the door,\" it said, \"and my winter will not touch your fires.\" The captain bared his arm. Frost ran up it, and he smiled.",
        "They were men once, the raiders. Now their breath makes no cloud. If you meet one with blue eyes, do not offer him your hand."]),
    "vaults": ("Under the Stockades", "Prisoner No. 9", [
        "Every stockade is a lid. Below the yard there are stairs, and below the stairs they made us dig: corridor after corridor, so that nobody finds his way who was not shown.",
        "What they dig for shines like stars in the rock. What they rob they lock up at the heart of it, in a chest bound with ice. No pick opens it. I tried.",
        "The key hangs with the Warden. He does not sleep, but he is slow to turn. Bring a shield, bring a friend, and count the turnings on your way in."]),
    "clouds": ("The House Above the Weather", "Old Tale, Copied Thrice", [
        "Where the snow ends, upward, there is a house. Its windows are never dark. Whoever saw it said the same: it smelled of oranges and new wood.",
        "One door leads there from our side, framed in fallen stars, taller than a man on a horse. One stockade does not hold enough of them. Two may. Three will. But stars alone stay dark. Only the Spark of the house itself can light them, and then it opens like a rose of all colors.",
        "Every winter the house lends its Spark to the great abbey, for one night. This time it did not come home, and neither has anybody with a present. The lights up there still burn. But who lit them?"]),
    "warmth": ("On Keeping Warm", "Sister Emberly", [
        "Wool before leather, and fur over both. Wet feet undo all of it. A hot drink thaws what fire cannot reach in time.",
        "Read by candlelight. I have measured it: beside an open book and a flame the mind holds on to a good deal more, and the fingers stop aching.",
        "Under the burning waxwoods no ice creature sets foot. Between glass walls the wind cannot find you, be the roof ever so thin. Sleep under a quilt if anyone offers you one."]),
    "king": ("The King Who Was Cold", "Unsigned", [
        "There was a king who gave no gifts and got none. When he sat down to his feast the chairs stayed empty, and he told the fire to go out, since there was nobody to warm.",
        "The fire went out. So did the next, and the next, down to the great furnaces under the world, which now burn blue. He has been trying to feel something ever since.",
        "He took the one chair where everybody is welcome. He cannot bear a lit hearth. Whoever goes to him should light every brazier he finds, and strike while it burns."]),
    "herbs": ("Three Herbs of the Mire", "The Apothecary", [
        "Take the water of the green pools. It needs no wart, the roots have seen to that. Fill it into glass while it steams.",
        "Hearth sage makes the Elixir of Thaw: it breaks any ice on you at once and keeps the frost out for a while. Ember thyme makes the Tonic of Hearthfire, which puts heat into a blow.",
        "Glacier mint makes the Draft of Crisp Air. One runs, one leaps, and no ice will trip one. My greenhouse is open. Please close the door behind you, the sage dislikes a draft."]),
    "harbor": ("Log of the Marigold", "Her Last Captain", [
        "Third day in the ice. The Marigold leans on her neighbor like a tired horse. We have laid planks from deck to deck, and hung out every lantern we own.",
        "The cook swears there is light under us. I went to see. There is a crack beside the keel, and at the bottom of it colors move, rose and green, as if a reef were dreaming.",
        "We will let down a rope tomorrow. There is no other way in; the cliffs are whole. If the lantern at the lighthouse still turns, somebody has remembered us."]),
    "elegy": ("The Last Reader", "The Librarian", [
        "They asked me to save the books, so I carried them out into the wood, where fire would not follow. I did not think of the snow. It reads slowly, and it never gives anything back.",
        "Now the spruces hold up the shelves, and pages rise at dusk like moths. Take what you can carry. A book in a warm pocket is a library that got away."]),
    **later.LORE,
}

# These lie open in one place only. Whoever wants to read them has to go there. LoreBooks.any() leaves them out as well.
AT_THE_ABBEY = {"corvin_1", "corvin_2", "corvin_3", "sexton", "stone", "emberly", "march_orders", "dig_tally", "last_watch", "keepers_log", "keepers_last_page", "frostbeards_log"}

NARROW = {**dict.fromkeys("!',.:;i|", 2), **dict.fromkeys("`l", 3), **dict.fromkeys(' "()*I[]t{}', 4), **dict.fromkeys("<>fk", 5), **dict.fromkeys("@~", 7)}


def lines(page: str) -> int:
    """How many lines a page takes up in the game's own letters. A book shows 14 of 114 pixels each and leaves out the rest."""
    count = 0
    for part in page.split("\n"):
        count, x = count + 1, 0
        for word in part.split(" "):
            wide = sum(NARROW.get(c, 6) for c in word)
            if x and x + 4 + wide > 114:
                count, x = count + 1, wide
            else:
                x += (4 if x else 0) + wide
    return count


for _name, (_, _, _pages) in LORE.items():
    for _k, _page in enumerate(_pages):
        assert lines(_page) <= 14, f"{_name}, page {_k + 1}: {lines(_page)} lines, a book shows 14"

LANG = {
    **{f"book.frostbound.{name}.{part}": said for name, (heading, author, _) in LORE.items() for part, said in (("title", heading), ("author", author))},
    **{f"book.frostbound.{name}.{k + 1}": page for name, (_, _, pages) in LORE.items() for k, page in enumerate(pages)},
    "fluid_type.frostbound.cauldron_spring_water": "Cauldron Spring Water",
    "effect.frostbound.focused_mind": "Focused Mind",
    "effect.frostbound.thaw": "Thaw",
    "effect.frostbound.crisp_air": "Crisp Air",
    "subtitles.frostbound.block.potion_chime.clink": "Glass vials clink",
    "enchantment.frostbound.frost_ward": "Frost-Ward",
    "enchantment.frostbound.hearthfire": "Hearthfire",
    **{f"item.minecraft.{container}.effect.{potion}": prefix + name for potion, name in (
        ("thaw", "Elixir of Thaw"), ("hearthfire", "Tonic of Hearthfire"), ("crisp_air", "Draft of Crisp Air"))
        for container, prefix in (("potion", ""), ("splash_potion", "Splash "), ("lingering_potion", "Lingering "))},
    "item.minecraft.tipped_arrow.effect.thaw": "Arrow of Thaw",
    "item.minecraft.tipped_arrow.effect.hearthfire": "Arrow of Hearthfire",
    "item.minecraft.tipped_arrow.effect.crisp_air": "Arrow of Crisp Air",
}


# --------------------------------------------------------------------------- models
def model(b, g) -> str | None:
    m, bs = os.path.join(g.ASSETS, "models", "block"), os.path.join(g.ASSETS, "blockstates", b.id + ".json")
    put = lambda name, obj: g.w(os.path.join(m, name + ".json"), obj)  # noqa: E731
    me = g.ref(b.id)
    t = lambda name: name if ":" in name else g.tex(name)  # noqa: E731
    shape = lambda textures, elements, **more: {"parent": "minecraft:block/block", "textures": {"particle": next(iter(textures.values())), **textures}, "elements": elements, **more}  # noqa: E731
    turn = lambda name, k: {"model": name, "y": 90 * k} if k else {"model": name}  # noqa: E731
    gui = lambda size, up=0: {"display": {"gui": {"rotation": [30, 225, 0], "translation": [0, up, 0], "scale": [size, size, size]}}}  # noqa: E731

    if b.model == "shelf":
        put(b.id, {"parent": "minecraft:block/cube_bottom_top", "textures": {"top": t(b.tex["top"]), "bottom": t(b.tex["end"]), "side": t(b.id)}})
        g.w(bs, g.single(b))
        return me
    if b.model == "page":
        # one slanting sheet over a wedge of cut leaves; the wedge between two pieces is never drawn
        slant = {"from": [0, 8, 0], "to": [16, 8, 16], "rotation": {"origin": [8, 8, 8], "axis": "x", "angle": 45, "rescale": True}, "shade_direction_override": "up",
                 "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#page"}}}
        body = {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {
            "west": {"uv": [0, 0, 16, 16], "texture": "#edge", "cullface": "west"}, "east": {"uv": [16, 0, 0, 16], "texture": "#edge", "cullface": "east"},
            "north": {"uv": [0, 0, 16, 16], "texture": "#back", "cullface": "north"}, "down": {"uv": [0, 0, 16, 16], "texture": "#back", "cullface": "down"}}}
        for part in range(41):
            put(f"{b.id}_{part}", shape({"page": t(f"{b.id}_{part}"), "edge": t("bound_pages_slope"), "back": t("bound_pages")}, [slant, body]))
        g.w(bs, {"variants": {f"facing={d},part={part}": turn(f"{me}_{part}", k) for part in range(41) for k, d in enumerate(SIDES)}})
        return me + "_9"
    if b.model == "tomes":
        # each book: cover, pages set back on three sides, cover; every next one lies a little differently
        def book(cover: int, y: int, x0: int, z0: int, x1: int, z1: int, spine: str) -> list[dict]:
            v = 4 * cover
            top = lambda: {"uv": [0, v + 1, 12, v + 3], "texture": "#books"}  # noqa: E731
            edge = {"uv": [1, v, 11, v + 1], "texture": "#books"}
            leaf = {"uv": [12, v, 16, v + 1], "texture": "#books"}
            back = {"uv": [0, v + 1, 11, v + 2], "texture": "#books"}
            lid = lambda a, c: {"from": [x0, a, z0], "to": [x1, c, z1], "faces": {"up": top(), "down": top(), **{d: edge for d in SIDES}}}  # noqa: E731
            i = {d: int(d != spine) for d in SIDES}
            pages = {"from": [x0 + i["west"], y + 0.75, z0 + i["north"]], "to": [x1 - i["east"], y + 2.25, z1 - i["south"]],
                     "faces": {d: back if d == spine else leaf for d in SIDES}}
            return [lid(y, y + 0.75), lid(y + 2.25, y + 3), pages]
        stack = [book(0, 0, 3, 4, 13, 12, "north"), book(1, 3, 4, 3, 12, 13, "west"), book(2, 6, 3, 5, 12, 12, "south"), book(3, 9, 5, 4, 12, 12, "east")]          # never blue on red: with the leaves above that would be a flag
        for n in range(1, 5):
            put(f"{b.id}_{n}", shape({"books": t(b.id)}, [e for one in stack[:n] for e in one]))
        g.w(bs, {"variants": {f"books={n},facing={d}": turn(f"{me}_{n}", k) for n in range(1, 5) for k, d in enumerate(SIDES)}})
        return g.generated_item(b.id, f"{NS}:item/{b.id}")
    if b.model == "pane":
        tx = {"pane": t(b.tex["pane"]), "edge": t(b.tex["edge"])}
        for part in ("post", "side", "side_alt", "noside", "noside_alt"):
            put(f"{b.id}_{part}", {"parent": f"minecraft:block/template_glass_pane_{part}", "textures": tx})
        a = lambda part, d, on, y=0: {"apply": {"model": f"{me}_{part}"} | ({"y": y} if y else {}), "when": {d: on}}  # noqa: E731
        g.w(bs, {"multipart": [{"apply": {"model": me + "_post"}}, a("side", "north", "true"), a("side", "east", "true", 90), a("side_alt", "south", "true"), a("side_alt", "west", "true", 90),
                               a("noside", "north", "false"), a("noside_alt", "east", "false"), a("noside_alt", "south", "false", 90), a("noside", "west", "false", 270)]})
        return g.generated_item(b.id, tx["pane"])
    if b.model == "vial":
        for name in VIALS:
            glass = lambda e: e | {"light_emission": 9}  # noqa: E731
            cork = {d: {"uv": [12, 0, 15, 2], "texture": "#vial"} for d in ("up", *SIDES)}
            put(f"{b.id}_{name}", shape({"vial": t(f"{b.id}_{name}"), "chain": "minecraft:block/iron_chain"}, [
                {"from": [6.5, 11, 8], "to": [9.5, 16, 8], "shade_direction_override": "up", "faces": {d: {"uv": [0, 0, 3, 5], "texture": "#chain"} for d in ("north", "south")}},
                {"from": [8, 11, 6.5], "to": [8, 16, 9.5], "shade_direction_override": "up", "faces": {d: {"uv": [3, 0, 6, 5], "texture": "#chain"} for d in ("west", "east")}},
                {"from": [6.5, 9, 6.5], "to": [9.5, 11, 9.5], "faces": cork},
                glass(box("vial", (6, 7, 6), (10, 9, 10))), glass(box("vial", (5, 1, 5), (11, 7, 11)))]))
        g.w(bs, {"variants": {f"vial={name}": {"model": f"{me}_{name}"} for name in VIALS}})
        return g.generated_item(b.id, f"{NS}:item/{b.id}")
    if b.model == "strand":
        put(b.id, {"parent": "minecraft:block/cross", "textures": {"cross": t(b.id)}})
        put(b.id + "_end", {"parent": "minecraft:block/cross", "textures": {"cross": t(b.id + "_end")}})
        g.w(bs, {"variants": {"tip=false": {"model": me}, "tip=true": {"model": me + "_end"}}})
        return g.generated_item(b.id, t(b.id + "_end"))
    if b.model == "net":
        # a railing of rope: thin sheets that meet in the middle, a whole one where it stands alone
        put(b.id, {"ambientocclusion": False} | shape({"net": t(b.id)}, [plane("net", "z", 8, (0, 16), shade_direction_override="up")]))
        put(b.id + "_side", {"ambientocclusion": False} | shape({"net": t(b.id)}, [plane("net", "x", 8, (0, 16), (0, 8), shade_direction_override="up")]))
        g.w(bs, {"multipart": [{"apply": {"model": me}, "when": {d: "false" for d in SIDES}}] + [{"apply": turn(me + "_side", k), "when": {d: "true"}} for k, d in enumerate(SIDES)]})
        return g.generated_item(b.id, t(b.id))
    if b.model == "hung_net":
        for suffix in ("", "_end"):
            put(b.id + suffix, {"ambientocclusion": False} | shape({"net": t(b.id + suffix)}, [plane("net", "z", 8, (0, 16), shade_direction_override="up")]))
        g.w(bs, {"variants": {f"axis={axis},tip={tip}": {"model": me + ("_end" if tip == "true" else "")} | ({"y": 90} if axis == "z" else {}) for axis in "xz" for tip in ("false", "true")}})
        return g.generated_item(b.id, t(b.id + "_end"))
    if b.model == "lens":
        cube = g.glowing_cube(t(b.id), 15)
        cube["textures"]["top"] = t(b.id + "_top")
        for d in ("up", "down"):
            cube["elements"][0]["faces"][d]["texture"] = "#top"
        cube["elements"][0]["shade_direction_override"] = "up"
        put(b.id, cube)
        g.w(bs, g.single(b))
        return me
    return None


# --------------------------------------------------------------------------- loot kinds
def loot(b, g):
    me = f"{NS}:{b.id}"
    if b.loot == "books":                                                       # like any bookshelf: whole with silk touch, else its books
        return [{"entries": [{"type": "minecraft:alternatives", "children": [
            {"type": "minecraft:item", "condition": "minecraft:tool/can_silk_touch", "name": me},
            {"type": "minecraft:item", "name": "minecraft:book", "modifier": [{"type": "minecraft:set_count", "count": 3}, {"type": "minecraft:explosion_decay"}]}]}], "rolls": 1}]
    if b.loot == "tomes":
        return [{"entries": [{"type": "minecraft:item", "name": me, "modifier": [
            *({"type": "minecraft:set_count", "count": n, "condition": {"type": "minecraft:match_block", "blocks": me, "state": {"books": str(n)}}} for n in (2, 3, 4)),
            {"type": "minecraft:explosion_decay"}]}], "rolls": 1}]
    if b.loot == "lower":
        return [{"condition": {"type": "minecraft:match_block", "blocks": me, "state": {"half": "lower"}}, "entries": [{"type": "minecraft:item", "name": me}], "rolls": 1}]
    return None


# --------------------------------------------------------------------------- recipes
def recipes(shaped, shapeless, cook, cut, mix, shapes) -> None:
    n = lambda s: f"{NS}:{s}"  # noqa: E731
    shaped("frosted_bookshelf", ["PPP", "BBB", "PSP"], {"P": "#minecraft:planks", "B": "minecraft:book", "S": "minecraft:snowball"}, n("frosted_bookshelf"))
    shaped("mossy_archive_bookshelf", ["PPP", "BBB", "PPP"], {"P": "minecraft:mossy_stone_bricks", "B": "minecraft:book"}, n("mossy_archive_bookshelf"))
    shaped("inscribed_storybook_block", ["PPP", "PCP", "PPP"], {"P": "minecraft:paper", "C": "minecraft:calcite"}, n("inscribed_storybook_block"), 2)
    shaped("bound_pages", ["PP", "PP"], {"P": "minecraft:paper"}, n("bound_pages"), cat="misc")
    shaped("storybook_page", ["  I", " IB", "IBB"], {"I": "minecraft:paper", "B": n("bound_pages")}, n("storybook_page"), 6, cat="misc")
    shaped("snow_dusted_flagstone", ["SB", "BS"], {"S": "minecraft:stone_bricks", "B": "minecraft:snowball"}, n("snow_dusted_flagstone"), 2)
    shapeless("stacked_tomes", ["minecraft:book"], n("stacked_tomes"), 2)
    shaped("archive_brass_lantern", ["NCN", "NTN", "NNN"], {"N": "minecraft:copper_nugget", "C": "minecraft:iron_chain", "T": "minecraft:torch"}, n("archive_brass_lantern"), cat="misc")

    shaped("verdigris_greenhouse_frame", ["CIC", "I I", "CIC"], {"C": "minecraft:copper_ingot", "I": "minecraft:iron_ingot"}, n("verdigris_greenhouse_frame"), 12)
    shapes("verdigris_greenhouse", "verdigris_greenhouse_frame", "sl")
    shaped("frosted_greenhouse_glass", ["GGG", "GSG", "GGG"], {"G": "minecraft:glass", "S": "minecraft:snowball"}, n("frosted_greenhouse_glass"), 8)
    shaped("frosted_greenhouse_pane", ["GGG", "GGG"], {"G": n("frosted_greenhouse_glass")}, n("frosted_greenhouse_pane"), 16, cat="misc")
    shaped("hanging_potion_chime", ["C", "B", "G"], {"C": "minecraft:iron_chain", "B": "minecraft:glass_bottle", "G": "minecraft:glowstone_dust"}, n("hanging_potion_chime"), 2, "misc")
    shapeless("spruce_planks_from_bog_willow_log", [n("bog_willow_log")], "minecraft:spruce_planks", 4, "building", "planks")
    shapeless("mossy_bog_planks", ["minecraft:spruce_planks", "minecraft:spruce_planks", "minecraft:spruce_planks", "minecraft:spruce_planks", "minecraft:vine"], n("mossy_bog_planks"), 4, group="planks", cat="building")
    shapes("mossy_bog", "mossy_bog_planks", "slf")
    for colour, dye in (("red", "red"), ("teal", "cyan")):
        shapeless(f"{dye}_dye_from_frostcap", [n(f"{colour}_frostcap_block")], f"minecraft:{dye}_dye", 1, "misc", group=f"{dye}_dye")

    shapes("fjord_slate", "fjord_slate", "slw")
    for kind, k in (("stairs", 1), ("slab", 2), ("wall", 1)):
        cut(f"fjord_slate_{kind}_from_fjord_slate_stonecutting", n("fjord_slate"), n(f"fjord_slate_{kind}"), k)
    shaped("rope_net_bridge", ["SSS", "S S", "SSS"], {"S": "minecraft:string"}, n("rope_net_bridge"), 8, cat="misc")
    shaped("hanging_fishing_net", ["SSS", "SSS", " K "], {"S": "minecraft:string", "K": "minecraft:stick"}, n("hanging_fishing_net"), 4, cat="misc")
    shaped("frost_rimed_sail", ["WW", "WW"], {"W": "minecraft:white_wool"}, n("frost_rimed_sail"), 4)
    shaped("harbor_storm_lantern", ["NCN", "GTG", "NCN"], {"N": "minecraft:iron_nugget", "C": "minecraft:copper_ingot", "G": "minecraft:glass", "T": "minecraft:torch"}, n("harbor_storm_lantern"), 2, cat="misc")
    shaped("lighthouse_beacon_block", ["GCG", "PLP", "GCG"], {"G": "minecraft:glass", "C": "minecraft:gold_ingot", "P": "minecraft:prismarine_crystals", "L": n("harbor_storm_lantern")},
           n("lighthouse_beacon_block"), 1, "misc")

    for herb, plain, long in zip(HERBS, ("thaw", "hearthfire", "crisp_air"), (None, "long_hearthfire", "long_crisp_air")):
        kinds = [plain, long] if long else [plain]
        for container in ("potion", "splash_potion", "lingering_potion"):
            mix(container, "minecraft:awkward", n(herb), n(plain))
            if long:
                mix(container, n(plain), "minecraft:redstone", n(long))
        for p in kinds:
            mix("potion", n(p), "minecraft:gunpowder", n(p), "splash_potion")
            mix("splash_potion", n(p), "minecraft:dragon_breath", n(p), "lingering_potion")


# --------------------------------------------------------------------------- enchantments
def enchantments(g) -> None:
    """Frost-Ward for armour and Hearthfire for blades. WarmthManager knows the first one as well."""
    d = os.path.join(g.DATA, NS, "enchantment")
    line = lambda base, more: {"type": "minecraft:linear", "base": base, "per_level_above_first": more}  # noqa: E731
    g.w(os.path.join(d, "frost_ward.json"), {
        "anvil_cost": 2, "description": {"translate": "enchantment.frostbound.frost_ward"},
        "effects": {"minecraft:damage_protection": [{"effect": {"type": "minecraft:add", "value": line(2.0, 2.0)}, "requirements": {
            "type": "minecraft:damage_source_properties", "predicate": {"tags": [
                {"expected": True, "id": "#minecraft:is_freezing"}, {"expected": False, "id": "#minecraft:bypasses_invulnerability"}]}}}]},
        "exclusive_set": "#minecraft:exclusive_set/armor", "max_cost": line(18, 8), "max_level": 4, "min_cost": line(10, 8), "slots": ["armor"],
        "supported_items": "#minecraft:enchantable/armor", "weight": 4})
    g.w(os.path.join(d, "hearthfire.json"), {
        "anvil_cost": 2, "description": {"translate": "enchantment.frostbound.hearthfire"},
        "effects": {"minecraft:damage": [{"effect": {"type": "minecraft:add", "value": line(2.5, 2.5)}, "requirements": {
            "type": "minecraft:entity_properties", "entity": "this", "predicate": {"minecraft:entity_type": f"#{NS}:ice_mobs"}}}]},
        "exclusive_set": "#minecraft:exclusive_set/damage", "max_cost": line(25, 8), "max_level": 5, "min_cost": line(5, 8),
        "primary_items": "#minecraft:enchantable/melee_weapon", "slots": ["mainhand"], "supported_items": "#minecraft:enchantable/weapon", "weight": 4})


# --------------------------------------------------------------------------- chests
def volume(e, name: str) -> dict:
    return e("minecraft:written_book", 1, extra=[{"type": "minecraft:set_components", "components": book(name, len(LORE[name][2]))}])


def chests(e, chest, ench) -> dict[str, list]:
    n = lambda s: f"{NS}:{s}"  # noqa: E731
    lore = [volume(e, name) for name in LORE if name not in AT_THE_ABBEY]
    winter = [{"type": "minecraft:enchant_randomly", "options": [n("snowshoes"), n("frost_ward"), n("hearthfire")]}]
    potion = lambda which, weight: e("minecraft:potion", weight, extra=[{"type": "minecraft:set_potion", "id": which}])  # noqa: E731
    return {
        "archive_cache": [(1, 2, [e("minecraft:book", 6, extra=winter), e("minecraft:book", 8, extra=ench)]),
                          (3, 5, [e("minecraft:paper", 12, 3, 9), e("minecraft:ink_sac", 9, 2, 5), e("minecraft:book", 10, 2, 5), e("minecraft:lapis_lazuli", 9, 4, 12), e("minecraft:feather", 6, 2, 4),
                                  e("minecraft:candle", 6, 1, 4), e(n("stacked_tomes"), 6, 2, 5), e("minecraft:experience_bottle", 5, 2, 5), e("minecraft:map", 3), e(n("archive_brass_lantern"), 5, 1, 2)]),
                          (1, 1, lore),
                          (0, 1, [e(n(f"music_disc_{d}"), 1) for d in ("midnight_aurora", "peppermint_waltz", "clockwork_toybox")] + [e("minecraft:gold_ingot", 9, 1, 4), e("minecraft:diamond", 3, 1, 2)])],
        "study_vault": [(2, 3, [e("minecraft:book", 5, extra=winter), e("minecraft:book", 7, extra=ench)]),
                        (4, 6, [e("minecraft:lapis_lazuli", 10, 6, 16), e("minecraft:experience_bottle", 8, 3, 8), e("minecraft:gold_ingot", 8, 2, 6), e("minecraft:iron_ingot", 8, 3, 8), e("minecraft:diamond", 3, 1, 3),
                                e(n("raw_aurora_star"), 4, 1, 2), e("minecraft:obsidian", 4, 2, 4), e("minecraft:golden_apple", 2), e("minecraft:writable_book", 4)]),
                        (1, 1, lore)],
        "apothecary_chest": [(2, 4, [e(n(h), 8, 2, 5) for h in HERBS] + [e("minecraft:glass_bottle", 9, 2, 6), e("minecraft:blaze_powder", 5, 1, 3), e("minecraft:redstone", 7, 2, 7),
                                                                       e("minecraft:gunpowder", 5, 1, 4), e(n("crystal_berries"), 6, 2, 5)]),
                             (1, 2, [potion(n("thaw"), 6), potion(n("hearthfire"), 5), potion(n("crisp_air"), 6), potion("minecraft:healing", 5), potion(n("frost_resistance"), 5)]),
                             (0, 1, [e("minecraft:golden_carrot", 5, 1, 3), e("minecraft:emerald", 7, 1, 4), e("minecraft:brewing_stand", 4), e(n("frostcap_mushroom"), 6, 2, 4),
                                     e("minecraft:nether_wart", 5, 2, 4)])],
        "ship_cabin": [(1, 2, [e("minecraft:spyglass", 6), e("minecraft:compass", 8), e("minecraft:clock", 5), e("minecraft:map", 6), e("minecraft:fishing_rod", 8, extra=ench)]),
                       (3, 5, [e("minecraft:gold_ingot", 9, 2, 6), e("minecraft:iron_ingot", 10, 2, 7), e("minecraft:emerald", 7, 1, 5), e(n("mulled_cider"), 9, 1, 3), e("minecraft:paper", 7, 2, 6),
                               e(n("harbor_storm_lantern"), 7, 1, 2), e("minecraft:diamond", 2, 1, 2), e("minecraft:name_tag", 3), e("minecraft:leather_boots", 5, extra=ench), e(n("fur_lined_parka"), 3)]),
                       (1, 1, [e("minecraft:buried_treasure_map", 5, extra=[
                           {"type": "minecraft:exploration_map", "decoration": "minecraft:red_x", "destination": "#minecraft:on_treasure_maps", "skip_existing_chunks": False, "zoom": 1},
                           {"type": "minecraft:filtered", "item_filter": {"predicates": {"minecraft:map_id": {}}}, "on_fail": {"type": "minecraft:discard"}}]),
                               e(n("aurora_light_chart"), 5, extra=[{"type": "minecraft:exploration_map", "decoration": n("aurora_light"), "destination": "#frostbound:aurora_lighthouses", "search_radius": 8, "skip_existing_chunks": False, "zoom": 3},
                           {"type": "minecraft:filtered", "item_filter": {"predicates": {"minecraft:map_id": {}}}, "on_fail": {"type": "minecraft:discard"}}]),
                               e("minecraft:heart_of_the_sea", 1), e("minecraft:golden_apple", 2)])],
        "ship_hold": [(4, 7, [e("minecraft:cod", 10, 4, 12), e("minecraft:cooked_salmon", 10, 3, 8), e("minecraft:dried_kelp", 6, 4, 10), e("minecraft:string", 8, 3, 8), e("minecraft:spruce_planks", 6, 6, 16),
                              e("minecraft:coal", 9, 3, 10), e(n("mulled_cider"), 7, 1, 3), e(n("hanging_fishing_net"), 6, 2, 5), e("minecraft:arrow", 6, 4, 14), e("minecraft:iron_nugget", 8, 5, 15),
                              e("minecraft:gunpowder", 5, 2, 6)])],
        "lighthouse_keeper": [(3, 5, [e(n("harbor_storm_lantern"), 9, 1, 3), e("minecraft:spyglass", 5), e("minecraft:copper_ingot", 8, 3, 9), e("minecraft:glass", 6, 3, 8), e("minecraft:prismarine_crystals", 6, 2, 5),
                                      e("minecraft:bread", 8, 2, 5), e(n("hot_cocoa_mug"), 8), e("minecraft:honeycomb", 5, 2, 5), e("minecraft:gold_ingot", 6, 1, 4)]),
                              (0, 1, [e(n("music_disc_midnight_aurora"), 2), e("minecraft:golden_apple", 2), e("minecraft:crossbow", 5, extra=ench), e("minecraft:trident", 1)]),
                              (1, 1, [e(n("aurora_light_chart"), 3, extra=[{"type": "minecraft:exploration_map", "decoration": n("aurora_light"), "destination": "#frostbound:aurora_lighthouses", "search_radius": 8, "skip_existing_chunks": False, "zoom": 3},
                           {"type": "minecraft:filtered", "item_filter": {"predicates": {"minecraft:map_id": {}}}, "on_fail": {"type": "minecraft:discard"}}]), e("minecraft:paper", 2, 1, 3)])],
    }
