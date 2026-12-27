"""The Frost-Coral Caverns, the Stained-Glass Cathedral Glade and the Astral Observatory Peaks: tables, models, loot, recipes and chests. tale_assets.py calls this."""
from __future__ import annotations

import os

import camp_words
import ghost_words
import sweet_words
import tale_words
from boxmodel import box
from tale_assets_4_6 import BRIGHT, GROUND, SIDES, plane

NS = "frostbound"
HUES = ("cyan", "magenta", "pearl", "violet")
GLOWSTONES = (*HUES, "emerald", "ruby", "amber", "aurora_prismatic")
GLASS = ("ruby", "sapphire", "emerald", "gold", "amethyst", "rose_mosaic")
TINTS = ("ruby", "gold", "emerald", "sapphire", "amethyst")
title = lambda s: s.replace("_", " ").title()  # noqa: E731


def blocks(B, family, LEAF) -> list:
    warm = [f"{NS}:mild_warmth_sources"]
    return [
        # ---- Frost-Coral Caverns
        *(B(f"frost_coral_{h}", f"{title(h)} Frost-Coral Block", model="coral", loot=f"crop:{h}_frost_coral_shard:1:3") for h in HUES),
        *(B(f"frost_coral_{h}_fan", f"{title(h)} Frost-Coral Fan", model="cluster", tool=None, loot=f"crop:{h}_frost_coral_shard:1:1") for h in HUES),
        B("luminous_kelp_pillar", "Luminous Kelp Pillar", model="column"),
        B("luminous_kelp", "Luminous Kelp", model="lit_strand", tool=None),
        B("sea_pearl_icicle_cluster", "Sea-Pearl Icicle Cluster", model="lit_strand", tool=None, loot="pearl"),
        B("glacier_glass_ice", "Glacier Glass Ice", loot="silk:"),
        *(B(f"{h}_glowstone", f"{title(h)} Glowstone", model="lit_glass", tool=None) for h in GLOWSTONES),
        *(B(f"{h}_reef_lantern", f"{title(h)} Reef Lantern", model="lantern", tags=warm) for h in HUES),
        B("frost_coral_chandelier", "Frost-Coral Chandelier", model="chandelier", tool=None),
        *(B(f"{h}_prism_glass", f"{title(h)} Prism Glass", tool=None, loot="silk:") for h in HUES),
        # ---- Stained-Glass Cathedral Glade
        B("cathedral_mossy_ashlar", "Cathedral Mossy Ashlar", model="varied", tags=GROUND),
        *family(B, "cathedral_mossy_ashlar", "Cathedral Mossy Ashlar", "cathedral_mossy_ashlar", "slw"),
        B("soot_blackened_ashlar", "Soot-Blackened Ashlar", model="varied", tags=GROUND),
        *family(B, "soot_blackened_ashlar", "Soot-Blackened Ashlar", "soot_blackened_ashlar", "slw"),
        B("hooded_mourner", "Hooded Mourner", model="mourner", loot="lower"),
        B("carved_gothic_pillar", "Carved Gothic Pillar", model="column"),
        B("soot_blackened_pillar", "Soot-Blackened Pillar", model="column"),
        *(B(f"illuminated_stained_glass_{k}", f"Illuminated {title(k)} Stained Glass", model="lit_glass", tool=None, loot="silk:") for k in GLASS),
        B("stained_light_snow", "Stained-Light Snow", model="stained_light", tool="shovel"),
        B("crimson_frost_rose", "Crimson Frost-Rose", model="cross", tool=None, tags=["minecraft:small_flowers"], item_tags=["minecraft:small_flowers"]),
        B("tall_crimson_frost_rose", "Tall Crimson Frost-Rose", model="tall_cross", tool=None, loot="lower"),
        B("sanctuary_candle_shrine", "Sanctuary Candle Shrine", model="candle_shrine", tags=[f"{NS}:warmth_sources"]),
        # ---- Astral Observatory Peaks
        B("star_chart_tile", "Star-Chart Tile", model="star_chart", tags=[f"{NS}:star_mosaic"], item_tags=[f"{NS}:star_mosaic"]),
        B("gilded_constellation_tile", "Gilded Constellation Tile", model="varied", tags=[f"{NS}:star_mosaic"], item_tags=[f"{NS}:star_mosaic"]),
        B("weathered_brass_block", "Weathered Brass Block"),
        *family(B, "weathered_brass", "Weathered Brass", "weathered_brass_block", "sl"),
        B("observatory_lens_glass", "Observatory Lens Glass", model="joined", tool=None, loot="silk:"),
        B("copper_observatory_lamp", "Copper Observatory Lamp", model="lantern", tags=warm),
        B("celestial_star_crystal", "Celestial Star Crystal", model="cluster", loot="star"),
        B("brass_telescope", "Brass Telescope", model="telescope"),
    ]


ITEMS = [
    *((f"{h}_frost_coral_shard", f"{title(h)} Frost-Coral Shard") for h in HUES),
    ("prism_coral_core", "Prism Coral Core"),
    ("sea_pearl_core", "Sea Pearl Core"),
    ("abyssal_frost_charm", "Abyssal Frost Charm"),
    ("gilded_relic", "Gilded Relic"),
]
MODELS = ("mourner", "coral", "lit_strand", "chandelier", "stained_light", "candle_shrine", "star_chart", "telescope")
BARE = [*(f"frost_coral_{h}" for h in HUES), "luminous_kelp_pillar", "star_chart_tile", "gilded_constellation_tile"]

# More books for LORE in tale_assets_7_9.py, in the same form
LORE = {
    **tale_words.LORE,
    **sweet_words.LORE,
    **camp_words.LORE,
    **ghost_words.LORE,
    "reef": ("Log of the Cormorant", "Her First Mate", [
        "The solstice bell had not finished ringing when the harbor froze, all of it, between one stroke and the next. Nine ships. We heard the ice take hold of the keels like a hand.",
        "Then it pulled. The Marigold was near the cliff and stayed. We went down through the dark, upright, sails and all, and nobody was so much as wet. It set us on the floor of a place with no sky.",
        "There are gardens here. They shine, and they ring when one walks among them. The hearts of the oldest hold every color at once. We have hung our lanterns by habit. We do not need them."]),
    "solstice": ("Tablet from Beneath the Altar", "The Last Sexton", [
        "On the longest night we opened all the doors, as we did every year, and lit one candle for each house in the valley. He came in among the others and sat down in the last row.",
        "We knew him. He was the king from the far north, whose own hall had grown so quiet. He asked us what the windows showed. We said: everybody who was ever welcome here. He looked for a long time and did not find himself.",
        "He did not go home. The Arch-Deacon sat down beside him, and they talked until the last bell. Then the candles leaned toward the altar and went out, all but those that stand on stone. Keep a shrine burning. He has never crossed a threshold that has one."]),
    "ledger": ("Customs Ledger, Volume IX", "Inspector Hale", [
        "21st. One sled of blue glass for the abbey windows, no duty. One crate of brass for the observatory. Nine casks marked HERRING that ticked. Seized. They were clocks.",
        "23rd. Found star shards in a cheese. The cheese belongs to Captain Wrasse, who says it was a present for me. The raiders inland pay him well for them. What do they want with so many stars?",
        "25th, the solstice. All hands off at noon for young Tobin's wedding. I have stamped his papers myself: ONE HEART, UNDECLARED, NO DUTY. Locking up at six. The water looks odd. It is not moving."]),
    "wrasse": ("To the Inspector, with Regards", "Captain Wrasse", [
        "My dear Hale, your men took my cheese. I enclose another. Kindly look inside before you slice it, the last fellow lost a tooth on a star.",
        "You ask what the raiders want with them. I never asked. They pay in old gold, and they do not blow on their hands in the cold. That last thing I do not like at all.",
        "After this load I am done with them. I mean to ask you for a license, and for the name of whoever made that wedding cake. Come around the point on solstice night. The gate will be open. I will be the one without a knife. W."]),
    "slate": ("The Slate of the Drowned Bell", "Mother Bream", [
        "Old Pell: 4 chowders, 11 ales, 1 window. The crew of the Cormorant: everything since Tuesday (Tobin pays after the wedding). Inspector Hale: 1 tea. Captain Wrasse: 1 tea, same table. Tell nobody.",
        "Solstice. Free supper for whoever is not at the wedding. Six tables full. The bell on the porch rang by itself at the stroke of six, and everybody went out to look. I am keeping the fire up until they come back in."]),
    "tides": ("The Harbormaster's Book", "Harbormaster Oake", [
        "High water 5:12, low water 11:40. Cormorant in her berth, Marigold in hers, seven more at anchor, all of them dressed with flags for the wedding.",
        "5:58. Sent the pilot boat back with Tobin, who had forgotten the ring. 6:00. The bell. The harbor has stopped. I do not know how else to write it. 6:01. There is frost on the inside of my window, in the shape of a hand.",
        "Morning. Where the Cormorant lay the ice is as smooth as a table. Lamps burn under it, going down in a row, quite calmly. We leave by the cliff stairs at noon. All lanterns stay lit. Somebody may need to find the way up."]),
    "tobin": ("Letters to Marigold", "Tobin", [
        "Marigold, I am alive, and so are we all, and I am late, and I am sorry. The ship went down like an elevator in a mine. We have air, coral to see by, and forty casks of herring.",
        "Day 9. The cook has made a stove of the anchor. We sing at six, so that we do not lose count. I have planted a garden of the blue ones that ring. It sounds like your father's bees, a little.",
        "Day 31. We are building a stair toward a light in the roof. If it is the moon, I know where I am. Should you read this before I reach you: the ring is in the eye of the whale, where nobody will look. Keep the candles lit. T."]),
    "stars": ("Notes from the Upper Terrace", "The Night Astronomer", [
        "Clear. Minus thirty. Coffee frozen in the pot. The great glass moves again since we warmed the bearings with lamps.",
        "It has become plain what the raiders are after. Wherever a stockade stands, a star has fallen beside it. Turn the eyepiece by night and the sky draws the way to the nearest in gold. They build nothing with the stars. They only see to it that nobody else does.",
        "Stand on the chart with a spyglass if your hands are too cold for the wheel; the instrument will understand. And look straight up once. There is a light at the top of everything that is not on any chart. It has windows."]),
}

SIGNS = {
    **tale_words.SIGNS,
    **ghost_words.SIGNS,
    "harbor.customs": ("HARBOR", "CUSTOMS", "Declare wool,", "glass & stars"),
    "harbor.seized": ("SEIZED GOODS", "", "(also: the", "broom closet)"),
    "harbor.barrier": ("HALT!", "Pay first.", "Complain", "afterward."),
    "harbor.tavern": ("", "The", "Drowned Bell", ""),
    "harbor.menu": ("Tonight:", "chowder", "Tomorrow:", "what is left"),
    "harbor.warehouse": ("NO SMOKING", "NO SLEEPING", "NO PIRATES", "(Wrasse!)"),
    "harbor.sails": ("Sails & Veils", "The bride's is", "almost done.", "Knock!"),
    "harbor.hull": ("Hull No. 12", "for T. & M.", "paid in full", "by all of us"),
    "harbor.fish": ("TODAY: cod", "TOMORROW: cod", "SOLSTICE:", "wedding, closed"),
    "harbor.home": ("Gone to see the", "ice. Soup is on", "the stove.", "J."),
    "cove.den": ("The Honest Den", "", "No customs men", "after dark"),
    "cove.keepout": ("NOT A COVE", "", "Nothing here.", "Turn around."),
    "fjord.captain_snow": ("Capt. Snow", "has the watch.", "Do not relieve", "him till spring"),
    "fjord.grave_1": ("Old Pell", "went out to", "look at the", "weather"),
    "fjord.grave_2": ("Here lies the", "left boot of", "Insp. Hale. The", "right escaped."),
    "fjord.grave_3": ("Nan Tarry", "never once", "lost at cards", ""),
    "fjord.grave_4": ("A sailor.", "He sang low", "and tipped", "well."),
    "fjord.way_1": ("HARBOR", "1 mile by ice", "7 miles by", "cliff"),
    "fjord.way_2": ("To the wedding:", "follow the", "lanterns", ""),
    "fjord.way_3": ("Thin ice.", "Thick skull?", "Go ahead.", "Harbormaster"),
    "parish.mile_1": ("To the Lights:", "you can hear", "the bells", "from here."),
    "parish.mile_2": ("To the Lights:", "a quarter hour.", "Follow the", "others."),
    "parish.mile_3": ("To the Lights:", "half an hour.", "Watch out for", "the children."),
    "parish.mile_4": ("To the Lights:", "one hour.", "Soup at", "Widow Ansel's"),
    "parish.old_church": ("The Old Church", "Open to all,", "rain included", ""),
    "parish.yard": ("BOUGHT:", "old doorsteps,", "lintels, walls.", "Ask for Osric"),
    "parish.water": ("Sweet water", "from the hills.", "For everybody.", "Turn it off!"),
    "parish.fountain": ("One coin,", "one wish.", "Please do not", "take them back"),
    "parish.walk": ("Walk slowly.", "You are", "expected", "either way."),
    "parish.vault": ("Watch your head.", "They did not.", "", ""),
    "parish.crypt_1": ("House of Weir", "They paid for", "the water", ""),
    "parish.crypt_2": ("House of Reed", "Bell founders", "All of them", "deaf"),
    "parish.crypt_3": ("The Fullers", "Together again", "as Nan insisted", ""),
    "parish.crypt_4": ("House of Oake", "Room for", "one more", ""),
    "abbey.gate": ("All are welcome", "", "Wipe your boots", "all the same."),
    "abbey.dusk": ("The gate shuts", "at dusk. It is", "not opened for", "knocking."),
    "abbey.count": ("Do not count", "the mourners.", "It is not the", "same twice."),
    "abbey.door": ("Enter singly.", "Leave by the", "door you came", "in by."),
    "abbey.banns": ("BANNS", "Marigold & Tobin", "Solstice night", "Bring candles"),
    "abbey.bell": ("Old Gregor", "rang once by", "himself, then", "lay down."),
    "abbey.supper": ("Supper at six.", "Seconds at", "half past. No", "thirds, Brother."),
    "abbey.silence": ("SILENCE", "(this means the", "goose, too)", ""),
    "abbey.garden": ("Take what heals.", "Leave the bees", "alone.", "Sr. Emberly"),
    "abbey.founder": ("She laid the", "first stone and", "left the door", "open."),
    "abbey.sexton": ("Knock loudly.", "I am only deaf", "on one side.", "The Sexton"),
    "abbey.hostel": ("Wedding guests:", "upstairs, please", "Horses:", "please not"),
    "abbey.ropes": ("Ring for joy,", "ring for sorrow.", "Not for him.", "The Ringers"),
    "abbey.clock": ("Stopped at six.", "DO NOT WIND", "It was not", "the clock."),
    "abbey.guests": ("Coats, canes", "and presents.", "Pick them up", "when you leave."),
    "abbey.confession": ("One at a time.", "He can hear you", "from the altar.", ""),
    "reef.garden": ("Tobin's garden", "They ring.", "Please do not", "step on Clara."),
    "reef.tally": ("Day 31", "214 steps done.", "How many more?", "Ask the moon."),
}

LANG = {
    **{f"sign.frostbound.{key}.{k + 1}": line for key, lines in SIGNS.items() for k, line in enumerate(lines)},
    "item.frostbound.tobins_ring": "Tobin's Ring",
    "block.frostbound.solstice_crystal.splintered": "It splinters. Only a silken touch brings a crystal home whole.",
    "item.frostbound.astrolabe_compass": "Astrolabe Compass",
    "item.frostbound.astrolabe_compass.outpost": "Pointing to the nearest raider outpost",
    "item.frostbound.astrolabe_compass.village": "Pointing to the nearest festive village",
    "item.frostbound.astrolabe_compass.home": "Pointing home",
    "item.frostbound.astrolabe_compass.lost": "The rule turns and finds nothing",
    "item.frostbound.astrolabe_compass.desc": "Use it to choose where it points",
    "item.frostbound.abyssal_frost_charm.desc": "Breath and clear sight under water, and a firm step on any ice",
    "item.frostbound.gilded_relic.desc": "Creatures of ice strike its bearer less hard",
    "block.frostbound.brass_telescope.day": "Only the sun is out. Come back at night.",
    "block.frostbound.brass_telescope.found": "The stars line up toward an outpost, about %s blocks away",
    "block.frostbound.brass_telescope.sky": "The stars point straight up",
}


# --------------------------------------------------------------------------- models
def model(b, g) -> str | None:
    m, bs = os.path.join(g.ASSETS, "models", "block"), os.path.join(g.ASSETS, "blockstates", b.id + ".json")
    put = lambda name, obj: g.w(os.path.join(m, name + ".json"), obj)  # noqa: E731
    me, t = g.ref(b.id), g.tex
    shape = lambda textures, elements, **more: {"parent": "minecraft:block/block", "textures": {"particle": next(iter(textures.values())), **textures}, "elements": elements, **more}  # noqa: E731
    turn = lambda name, k: {"model": name, "y": 90 * k} if k else {"model": name}  # noqa: E731

    if b.model == "mourner":
        # a robe in heavy folds, sleeves folded into each other, and a hood round a darkness; the second pair of models stands an eighth of a circle further round
        lower = [box("robe", (2, 0, 2), (14, 2, 14), cull=("down",)), box("robe", (3, 2, 3), (13, 16, 13))]
        upper = [box("robe", (3, 0, 4), (13, 5, 13)), box("robe", (2, 1, 8), (4, 6, 14)), box("robe", (12, 1, 8), (14, 6, 14)), box("robe", (4, 1, 12), (12, 5, 15)),
                 box("robe", (4, 5, 3), (12, 13, 11), south="void"), box("robe", (3, 6, 2), (4, 14, 12)), box("robe", (12, 6, 2), (13, 14, 12)), box("robe", (4, 13, 2), (12, 15, 12)), box("robe", (5, 12, 1), (11, 14, 2))]
        for half, parts in (("lower", lower), ("upper", upper)):
            for eighth in (0, 1):
                turned = [e | {"rotation": {"origin": [8, 0, 8], "axis": "y", "angle": -45}} for e in parts] if eighth else parts
                put(f"{b.id}_{half}_{eighth}", shape({"robe": t("mourner_robe"), "void": t("mourner_void")}, turned))
        g.w(bs, {"variants": {f"half={half},turn={k}": turn(f"{me}_{half}_{k % 2}", k // 2) for half in ("lower", "upper") for k in range(8)}})
        put(b.id + "_whole", shape({"robe": t("mourner_robe"), "void": t("mourner_void")}, lower + [e | {"from": [e["from"][0], e["from"][1] + 16, e["from"][2]], "to": [e["to"][0], e["to"][1] + 16, e["to"][2]]} for e in upper])
            | {"display": {"gui": {"rotation": [20, 25, 0], "translation": [0, -4, 0], "scale": [0.5, 0.5, 0.5]}, "ground": {"translation": [0, 2, 0], "scale": [0.3, 0.3, 0.3]},
                           "thirdperson_righthand": {"rotation": [60, 45, 0], "translation": [0, 2, 2], "scale": [0.3, 0.3, 0.3]}, "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [0.3, 0.3, 0.3]}}})
        return me + "_whole"
    if b.model == "coral":
        put(b.id, g.glowing_cube(t(b.id), 13))
        g.w(bs, g.single(b))
        return me
    if b.model == "lit_strand":
        # two crossed sheets that glow a little by themselves: enough to be seen in the dark, never as bright as a lamp
        end, glow = ("_tip", 9) if "kelp" in b.id else ("_end", 5)
        for suffix in ("", end):
            sheets = [{"from": [0.8, 0, 8], "to": [15.2, 16, 8], "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": a, "rescale": True}, "light_emission": glow, "shade_direction_override": "up",
                       "faces": {d: {"uv": [0, 0, 16, 16], "texture": "#cross"} for d in ("north", "south")}} for a in (45, -45)]
            put(b.id + suffix, {"ambientocclusion": False, "textures": {"particle": t(b.id + suffix), "cross": t(b.id + suffix)}, "elements": sheets})
        g.w(bs, {"variants": {"tip=false": {"model": me}, "tip=true": {"model": me + end}}})
        return g.generated_item(b.id, t(b.id + end))
    if b.model == "chandelier":
        # a stem, a crown of two crossed arms with a bowl at every end, a crystal standing in each bowl, and a drop of pearl in the middle
        glow = lambda e: e | {"light_emission": 12}  # noqa: E731
        parts = [box("metal", (7, 12, 7), (9, 16, 9)), box("metal", (6, 10, 6), (10, 12, 10)), box("metal", (1, 9, 7), (15, 10, 9)), box("metal", (7, 9, 1), (9, 10, 15)),
                 glow(box("pearl", (6, 5, 6), (10, 9, 10))), glow(box("pearl", (7, 2, 7), (9, 5, 9)))]
        for hue, x, z in (("cyan", 0, 6), ("magenta", 12, 6), ("violet", 6, 0), ("pearl", 6, 12)):
            parts += [box("metal", (x, 8, z), (x + 4, 9, z + 4)), glow(box(hue, (x + 1, 10, z + 1), (x + 3, 13, z + 3))), glow(box(hue, (x + 1, 6, z + 1), (x + 3, 8, z + 3)))]
        put(b.id, shape({"metal": t("chandelier_metal"), **{h: t(f"frost_coral_{h}") for h in HUES}}, parts))
        g.w(bs, g.single(b))
        return me
    if b.model == "stained_light":
        for tint in TINTS:
            sheet = box("light", (0, 0, 0), (16, 1, 16), cull=("down", "north", "south", "west", "east"))
            put(f"{b.id}_{tint}", shape({"light": t(f"{b.id}_{tint}")}, [sheet | {"light_emission": 6}]) | {"parent": "minecraft:block/thin_block"})
        g.w(bs, {"variants": {f"tint={tint}": {"model": f"{me}_{tint}"} for tint in TINTS}})
        return me + "_ruby"
    if b.model == "candle_shrine":
        # CandleShrineBlock.WICKS has the places of these flames
        parts, cold = [[box("stone", (0, 0, 0), (16, 4, 16), cull=("down",)), box("stone", (2, 4, 2), (14, 8, 14)), box("wax", (3, 8, 3), (13, 9, 13))] for _ in range(2)]
        for (cx, cz, wide, high) in ((8, 7, 4, 7), (4, 6, 2, 3), (12, 5, 2, 4), (5, 12, 2, 1), (11, 11, 2, 2)):
            x, z, top = cx - wide // 2, cz - wide // 2, 9 + high
            uv = [6, 9, 10, 16]
            cold += [box("wax", (x, 9, z), (x + wide, top, z + wide)), box("wick", (cx - 0.3, top, cz - 0.3), (cx + 0.3, top + 0.9, cz + 0.3))]
            parts += [box("wax", (x, 9, z), (x + wide, top, z + wide)), plane("flame", "z", cz, (top, top + 7), (cx - 2, cx + 2), uv, **BRIGHT), plane("flame", "x", cx, (top, top + 7), (cz - 2, cz + 2), uv, **BRIGHT)]
        put(b.id, shape({"stone": t("cathedral_mossy_ashlar"), "wax": t("shrine_wax"), "flame": t("taper_flame")}, parts))
        put(b.id + "_out", shape({"stone": t("cathedral_mossy_ashlar"), "wax": t("shrine_wax"), "wick": "minecraft:block/black_concrete_powder"}, cold))
        g.w(bs, {"variants": {"lit=true": {"model": me}, "lit=false": {"model": f"{me}_out"}}})
        return me
    if b.model == "star_chart":
        for part in range(16):
            side = {"uv": [0, 0, 16, 16], "texture": "#side"}
            cube = {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#chart", "cullface": "up"}, **{d: side | {"cullface": d} for d in ("down", *SIDES)}}}
            shine = {"from": [0, 0, 0], "to": [16, 16, 16], "light_emission": 13, "shade_direction_override": "up", "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#lines", "cullface": "up"}}}
            put(f"{b.id}_{part}", shape({"side": t("star_chart_side"), "chart": t(f"{b.id}_{part}"), "lines": t(f"star_chart_lines_{part}")}, [cube, shine]))
        g.w(bs, {"variants": {f"part={part}": {"model": f"{me}_{part}"} for part in range(16)}})
        return me + "_6"
    if b.model == "telescope":
        tilt = {"rotation": {"origin": [8, 9, 8], "axis": "x", "angle": 35}}
        parts = [box("brass", (4, 0, 4), (12, 1, 12), cull=("down",)), box("brass", (7, 1, 7), (9, 7, 9)), box("brass", (4, 6, 7), (5, 12, 9)), box("brass", (11, 6, 7), (12, 12, 9)), box("brass", (4, 5, 7), (12, 6, 9)),
                 box("brass", (5, 7, 0), (11, 13, 5), north="lens") | tilt, box("brass", (5, 7, 5), (11, 13, 11)) | tilt, box("brass", (6, 8, 11), (10, 12, 15)) | tilt, box("brass", (5, 7, 15), (11, 13, 16), south="eye") | tilt]
        put(b.id, shape({"brass": t("weathered_brass_block"), "lens": t("observatory_lens_glass"), "eye": t("telescope_eyepiece")}, parts))
        g.w(bs, {"variants": {f"facing={d}": turn(me, k) for k, d in enumerate(SIDES)}})
        return me
    return None


# --------------------------------------------------------------------------- loot kinds
def loot(b, g):
    me = f"{NS}:{b.id}"
    whole = {"condition": g.SHEARS_OR_SILK, "entries": [{"type": "minecraft:item", "name": me}], "rolls": 1}
    if b.loot == "pearl":
        return [whole, {"entries": [{"type": "minecraft:item", "name": f"{NS}:pearl_frost_coral_shard", "modifier": [
                    {"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 0, "max": 2}}, {"type": "minecraft:explosion_decay"}]}], "rolls": 1},
                {"entries": [{"type": "minecraft:item", "name": f"{NS}:sea_pearl_core", "condition": {
                    "type": "minecraft:table_bonus", "enchantment": "minecraft:fortune", "chances": [0.06, 0.08, 0.1, 0.14]}}], "rolls": 1}]
    if b.loot == "star":
        return [{"entries": [{"type": "minecraft:alternatives", "children": [
            {"type": "minecraft:item", "condition": "minecraft:tool/can_silk_touch", "name": me},
            {"type": "minecraft:item", "name": "minecraft:glowstone_dust", "modifier": [{"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1, "max": 3}}, {"type": "minecraft:explosion_decay"}]}]}], "rolls": 1}]
    return None


# --------------------------------------------------------------------------- recipes
def recipes(shaped, shapeless, cook, cut, mix, shapes) -> None:
    n = lambda s: f"{NS}:{s}"  # noqa: E731
    shard = lambda h: n(f"{h}_frost_coral_shard")  # noqa: E731
    for h in HUES:
        shapeless(f"{h}_glowstone", [shard(h)] * 4 + ["minecraft:glowstone"], n(f"{h}_glowstone"), group="coral_glowstone", cat="building")
        shaped(f"{h}_reef_lantern", ["NSN", "SGS", "NNN"], {"N": "minecraft:iron_nugget", "S": shard(h), "G": "minecraft:glowstone_dust"}, n(f"{h}_reef_lantern"), 2, group="reef_lantern", cat="misc")
        shaped(f"{h}_prism_glass", ["GGG", "GSG", "GGG"], {"G": "minecraft:glass", "S": shard(h)}, n(f"{h}_prism_glass"), 8, group="prism_glass")
        shaped(f"frost_coral_{h}", ["SS", "SS"], {"S": shard(h)}, n(f"frost_coral_{h}"), group="frost_coral")
    for name, hue, dye in (("emerald", "cyan", "green"), ("ruby", "magenta", "red"), ("amber", "pearl", "orange")):
        shapeless(f"{name}_glowstone", [shard(hue)] * 4 + ["minecraft:glowstone", f"minecraft:{dye}_dye"], n(f"{name}_glowstone"), group="coral_glowstone", cat="building")
    shaped("aurora_prismatic_glowstone", [" C ", "MAP", " V "], {"C": shard("cyan"), "M": shard("magenta"), "P": shard("pearl"), "V": shard("violet"), "A": n("raw_aurora_star")}, n("aurora_prismatic_glowstone"), 4, group="aurora_prismatic_glowstone")
    shaped("aurora_prismatic_glowstone_from_core", ["GGG", "GPG", "GGG"], {"G": "minecraft:glowstone", "P": n("prism_coral_core")}, n("aurora_prismatic_glowstone"), 8, group="aurora_prismatic_glowstone")
    shaped("frost_coral_chandelier", ["NIN", "CPM", "VGV"], {"N": "minecraft:iron_nugget", "I": "minecraft:iron_chain", "C": shard("cyan"), "P": shard("pearl"), "M": shard("magenta"), "V": shard("violet"), "G": "minecraft:glowstone"},
           n("frost_coral_chandelier"), cat="misc")
    shaped("abyssal_frost_charm", [" S ", "CPM", "VSV"], {"S": "minecraft:string", "C": shard("cyan"), "M": shard("magenta"), "V": shard("violet"), "P": n("sea_pearl_core")}, n("abyssal_frost_charm"), 1, "equipment")
    shaped("luminous_kelp_pillar", ["K", "K"], {"K": n("luminous_kelp")}, n("luminous_kelp_pillar"))

    shaped("cathedral_mossy_ashlar", ["BM", "MB"], {"B": "minecraft:stone_bricks", "M": "minecraft:mossy_cobblestone"}, n("cathedral_mossy_ashlar"), 4)
    shapes("cathedral_mossy_ashlar", "cathedral_mossy_ashlar", "slw")
    for kind, k in (("stairs", 1), ("slab", 2), ("wall", 1)):
        cut(f"cathedral_mossy_ashlar_{kind}_from_cathedral_mossy_ashlar_stonecutting", n("cathedral_mossy_ashlar"), n(f"cathedral_mossy_ashlar_{kind}"), k)
    cut("carved_gothic_pillar_from_cathedral_mossy_ashlar_stonecutting", n("cathedral_mossy_ashlar"), n("carved_gothic_pillar"), 1)
    shapeless("soot_blackened_ashlar", [n("cathedral_mossy_ashlar")] * 4 + ["#minecraft:coals"], n("soot_blackened_ashlar"), 4, "building")
    shapes("soot_blackened_ashlar", "soot_blackened_ashlar", "slw")
    shaped("soot_blackened_pillar", ["A", "A"], {"A": n("soot_blackened_ashlar")}, n("soot_blackened_pillar"), 2)
    cut("soot_blackened_pillar_from_soot_blackened_ashlar_stonecutting", n("soot_blackened_ashlar"), n("soot_blackened_pillar"), 1)
    for kind, k in (("stairs", 1), ("slab", 2), ("wall", 1)):
        cut(f"soot_blackened_ashlar_{kind}_from_soot_blackened_ashlar_stonecutting", n("soot_blackened_ashlar"), n(f"soot_blackened_ashlar_{kind}"), k)
    cut("hooded_mourner_from_soot_blackened_ashlar_stonecutting", n("soot_blackened_ashlar"), n("hooded_mourner"), 1)
    shaped("carved_gothic_pillar", ["A", "A"], {"A": n("cathedral_mossy_ashlar")}, n("carved_gothic_pillar"), 2)
    for name, dye in (("ruby", "red"), ("sapphire", "blue"), ("emerald", "green"), ("gold", "yellow"), ("amethyst", "purple")):
        shaped(f"illuminated_stained_glass_{name}", ["GNG", "DSD", "GNG"], {"G": "minecraft:glass", "N": "minecraft:iron_nugget", "D": f"minecraft:{dye}_dye", "S": "minecraft:glowstone_dust"},
               n(f"illuminated_stained_glass_{name}"), 4, group="illuminated_stained_glass")
    shaped("illuminated_stained_glass_rose_mosaic", ["GRG", "BSY", "GPG"], {"G": "minecraft:glass", "R": "minecraft:red_dye", "B": "minecraft:blue_dye", "Y": "minecraft:yellow_dye", "P": "minecraft:purple_dye", "S": "minecraft:glowstone_dust"},
           n("illuminated_stained_glass_rose_mosaic"), 4, group="illuminated_stained_glass")
    shaped("stained_light_snow", ["G", "S"], {"G": n("illuminated_stained_glass_ruby"), "S": "minecraft:snow_block"}, n("stained_light_snow"), 6)
    shaped("sanctuary_candle_shrine", ["CCC", "AHA"], {"C": "minecraft:candle", "A": n("cathedral_mossy_ashlar"), "H": n("enchanted_beeswax")}, n("sanctuary_candle_shrine"), cat="misc")
    shapeless("red_dye_from_crimson_frost_rose", [n("crimson_frost_rose")], "minecraft:red_dye", 1, "misc", group="red_dye")
    shapeless("red_dye_from_tall_crimson_frost_rose", [n("tall_crimson_frost_rose")], "minecraft:red_dye", 2, "misc", group="red_dye")

    shaped("star_chart_tile", ["NLN", "LTL", "NLN"], {"N": "minecraft:gold_nugget", "L": "minecraft:lapis_lazuli", "T": "minecraft:deepslate_tiles"}, n("star_chart_tile"), 4)
    shaped("gilded_constellation_tile", ["NNN", "NTN", "NNN"], {"N": "minecraft:gold_nugget", "T": n("star_chart_tile")}, n("gilded_constellation_tile"), 2)
    shaped("weathered_brass_block", ["CNC", "NCN", "CNC"], {"C": "minecraft:copper_ingot", "N": "minecraft:gold_nugget"}, n("weathered_brass_block"), 8)
    shapes("weathered_brass", "weathered_brass_block", "sl")
    for kind, k in (("stairs", 1), ("slab", 2)):
        cut(f"weathered_brass_{kind}_from_weathered_brass_block_stonecutting", n("weathered_brass_block"), n(f"weathered_brass_{kind}"), k)
    shaped("observatory_lens_glass", ["GAG", "AGA", "GAG"], {"G": "minecraft:glass", "A": "minecraft:amethyst_shard"}, n("observatory_lens_glass"), 5)
    shaped("copper_observatory_lamp", ["NCN", "CTC", "NCN"], {"N": "minecraft:gold_nugget", "C": "minecraft:copper_ingot", "T": "minecraft:torch"}, n("copper_observatory_lamp"), 2, cat="misc")
    shaped("brass_telescope", ["LBB", " B ", "S S"], {"L": n("observatory_lens_glass"), "B": n("weathered_brass_block"), "S": "minecraft:stick"}, n("brass_telescope"), cat="misc")
    shaped("astrolabe_compass", [" B ", "TCT", " B "], {"B": n("weathered_brass_block"), "T": n("star_chart_tile"), "C": "minecraft:compass"}, n("astrolabe_compass"), 1, "equipment")


def extras(g) -> None:
    """The thirty-two positions of the astrolabe's rule."""
    frames = [g.generated_item(f"astrolabe_compass_{k:02d}", f"{NS}:item/astrolabe_compass_{k:02d}") for k in range(32)]
    entries = [{"threshold": max(0, k - 0.5), "model": {"type": "minecraft:model", "model": frame}} for k, frame in enumerate(frames)]
    entries.append({"threshold": 31.5, "model": entries[0]["model"]})
    g.w(os.path.join(g.ASSETS, "items", "astrolabe_compass.json"), {"model": {"type": "minecraft:range_dispatch", "property": "minecraft:compass", "target": "lodestone", "scale": 32, "entries": entries}})


# --------------------------------------------------------------------------- chests
def chests(e, chest, ench, lore) -> dict[str, list]:
    n = lambda s: f"{NS}:{s}"  # noqa: E731
    scroll = lambda *names: [{"type": "minecraft:set_components", "components": {"minecraft:recipes": [n(x) for x in names]}}]  # noqa: E731
    return {
        "post_letters": [(2, 5, [e("minecraft:paper", 12, 2, 8), e("minecraft:ink_sac", 6, 1, 4), e("minecraft:feather", 7, 1, 4), e("minecraft:writable_book", 5), e("minecraft:map", 4), e("minecraft:emerald", 6, 1, 3), e("minecraft:gold_nugget", 6, 2, 8)]),
                         (1, 1, [lore("post"), e("minecraft:paper", 1, 1, 3)])],
        "post_parcels": [(3, 5, [e(n("red_gift_block"), 3), e(n("gingerbread_cookie"), 8, 3, 8), e(n("festive_scarf"), 5), e(n("santa_hat"), 4), e("minecraft:clock", 4), e(n("peppermint_bark"), 7, 2, 6), e("minecraft:emerald", 7, 1, 5), e("minecraft:leather", 7, 2, 6),
                                 e(n("brass_sleigh_bell"), 7, 1, 3), e("minecraft:lead", 5, 1, 2), e("minecraft:golden_carrot", 5, 1, 4), e("minecraft:honey_bottle", 6, 1, 3)])],
        "foundry_store": [(3, 5, [e(n("brass_sleigh_bell"), 9, 2, 5), e("minecraft:gold_ingot", 8, 2, 6), e("minecraft:copper_ingot", 10, 5, 14), e("minecraft:coal", 9, 4, 12), e("minecraft:bell", 3), e(n("weathered_brass_block"), 6, 1, 4), e("minecraft:iron_ingot", 8, 2, 7)])],
        "honey_store": [(3, 6, [e("minecraft:honey_bottle", 12, 2, 5), e("minecraft:honeycomb", 10, 2, 6), e("minecraft:wheat", 8, 4, 12), e("minecraft:bread", 8, 2, 6), e("minecraft:egg", 6, 2, 8), e("minecraft:sugar", 7, 2, 8), e(n("luminous_bellflower_petals"), 6, 1, 4),
                                e("minecraft:pumpkin_pie", 6, 1, 3), e("minecraft:shears", 4), e("minecraft:honey_block", 4, 1, 2)])],
        "bride_chest": [(1, 1, [lore("feast")]), (3, 5, [e("minecraft:white_wool", 8, 3, 9), e(n("luminous_bellflower_petals"), 8, 2, 6), e("minecraft:gold_nugget", 7, 3, 12), e("minecraft:emerald", 6, 1, 4), e("minecraft:golden_apple", 3), e("minecraft:diamond", 2),
                                                         e(n("charm_of_the_bloom"), 2), e("minecraft:honey_bottle", 7, 1, 3), e(n("festive_scarf"), 5)])],
        "bath_store": [(3, 5, [e(n("bottled_spring_steam"), 9, 1, 3), e("minecraft:honey_bottle", 7, 1, 3), e(n("hot_cocoa_mug"), 8, 1, 2), e("minecraft:white_carpet", 7, 2, 8), e("minecraft:candle", 8, 1, 5), e("minecraft:emerald", 7, 1, 4), e("minecraft:cooked_salmon", 8, 2, 5),
                               e("minecraft:gold_ingot", 5, 1, 4), e(n("glacier_mint"), 6, 1, 4)])],
        "chandler_store": [(1, 1, [lore("candles"), e(n("enchanted_beeswax"), 3, 2, 5)]),
                           (3, 5, [e("minecraft:candle", 10, 3, 9), e("minecraft:honeycomb", 9, 2, 7), e("minecraft:string", 8, 3, 9), e(n("enchanted_beeswax"), 7, 1, 4), e(n("stormproof_wax_lantern"), 6, 1, 3), e("minecraft:gold_nugget", 7, 3, 12), e("minecraft:emerald", 6, 1, 4),
                                   e(n("everburning_hearth_candle"), 3)])],
        "toymaker_store": [(3, 5, [e("minecraft:note_block", 6, 1, 3), e(n("clockwork_scrap"), 9, 2, 6), e(n("music_box_cylinder"), 6, 1, 4), e(n("tuning_pin"), 6, 2, 5), e("minecraft:gold_nugget", 7, 3, 12), e("minecraft:redstone", 7, 2, 8), e("minecraft:emerald", 6, 1, 4),
                                   e("minecraft:amethyst_shard", 6, 1, 5)]),
                           (0, 1, [e(n("music_disc_waltz_of_the_clockwork_pines"), 3)] + [e(n(f"music_disc_{d}"), 1) for d in ("midnight_aurora", "peppermint_waltz", "clockwork_toybox")]
                            + [e("minecraft:jukebox", 2)])],
        "quilter_store": [(3, 6, [e(n("thermal_knit_yarn"), 9, 1, 4), e("minecraft:white_wool", 9, 3, 9), e("minecraft:red_dye", 6, 2, 6), e("minecraft:blue_dye", 6, 2, 6), e("minecraft:yellow_dye", 6, 2, 6), e("minecraft:string", 8, 3, 9), e("minecraft:shears", 5),
                                  e(n("festive_scarf"), 5), e(n("woolen_bunting"), 6, 2, 6), e("minecraft:emerald", 6, 1, 4), e(n("quilted_tapestry"), 3)])],
        "customs_office": [(1, 1, [lore("ledger")]),
                           (3, 5, [e("minecraft:paper", 10, 3, 9), e("minecraft:ink_sac", 8, 2, 5), e("minecraft:emerald", 9, 2, 6), e("minecraft:gold_nugget", 8, 5, 16), e("minecraft:gold_ingot", 6, 1, 4), e("minecraft:map", 5),
                                   e("minecraft:compass", 5), e("minecraft:writable_book", 5), e("minecraft:iron_ingot", 7, 2, 5)])],
        "smuggled_goods": [(3, 5, [e("minecraft:clock", 9, 1, 3), e(n("raw_aurora_star"), 5, 1, 2), e("minecraft:honey_bottle", 6, 1, 3), e("minecraft:gunpowder", 7, 2, 6), e("minecraft:emerald", 6, 1, 4), e("minecraft:gold_ingot", 6, 1, 4),
                                   e(n("mulled_cider"), 8, 1, 4), e("minecraft:firework_rocket", 6, 3, 9)])],
        "harbor_store": [(3, 6, [e("minecraft:string", 9, 4, 12), e("minecraft:spruce_planks", 8, 8, 24), e(n("frost_rimed_sail"), 7, 3, 8), e(n("rope_net_bridge"), 6, 3, 8), e("minecraft:iron_ingot", 8, 2, 6), e("minecraft:coal", 9, 4, 12),
                                 e("minecraft:honeycomb", 5, 1, 4), e(n("harbor_storm_lantern"), 6, 1, 3), e("minecraft:lead", 5, 1, 2), e("minecraft:copper_ingot", 8, 3, 9)]),
                         (0, 1, [e("minecraft:iron_axe", 5, extra=ench), e("minecraft:shears", 5), e("minecraft:diamond", 1)])],
        "tavern_cellar": [(1, 1, [lore("slate"), lore("tides")]),
                          (4, 6, [e(n("mulled_cider"), 12, 2, 5), e("minecraft:bread", 9, 3, 8), e("minecraft:cooked_cod", 9, 3, 8), e("minecraft:rabbit_stew", 6), e("minecraft:pumpkin_pie", 7, 1, 4), e("minecraft:golden_carrot", 4, 1, 4),
                                  e("minecraft:emerald", 6, 1, 4), e("minecraft:glass_bottle", 7, 2, 6), e(n("gingerbread_cookie"), 8, 3, 9)])],
        "sailor_trunk": [(2, 4, [e("minecraft:leather_boots", 5, extra=ench), e("minecraft:leather_chestplate", 4, extra=ench), e(n("festive_scarf"), 5), e("minecraft:string", 8, 2, 6), e("minecraft:gold_nugget", 8, 3, 12), e("minecraft:bread", 8, 1, 4),
                                 e(n("mulled_cider"), 7, 1, 2), e("minecraft:spyglass", 3), e("minecraft:fishing_rod", 6), e("minecraft:paper", 7, 1, 4), e("minecraft:emerald", 5, 1, 3), e(n("woolen_ear_flap_hat"), 3)])],
        "smuggler_cache": [(1, 1, [lore("wrasse"), e("minecraft:gold_block", 1), e("minecraft:golden_apple", 2, 1, 2)]),
                           (4, 6, [e(n("raw_aurora_star"), 8, 1, 3), e("minecraft:gold_ingot", 9, 3, 9), e("minecraft:emerald", 8, 3, 9), e("minecraft:diamond", 4, 1, 3), e("minecraft:gunpowder", 7, 3, 9), e("minecraft:ender_pearl", 5, 1, 4),
                                   e(n("mulled_cider"), 7, 1, 4), e("minecraft:experience_bottle", 6, 2, 6)]),
                           (0, 1, [e("minecraft:crossbow", 4, extra=ench), e("minecraft:diamond_sword", 2, extra=ench), e("minecraft:trident", 1)])],
        "whale_eye": [(1, 1, [e("minecraft:gold_nugget", 1, extra=[{"type": "minecraft:set_components", "components": {
                          "minecraft:item_name": {"translate": "item.frostbound.tobins_ring"}, "minecraft:enchantment_glint_override": True, "minecraft:max_stack_size": 1}}])]),
                      (1, 2, [e(n("sea_pearl_core"), 3), e(n("prism_coral_core"), 2), e("minecraft:heart_of_the_sea", 1)])],
        "sunken_cabin": [(1, 1, [e("minecraft:heart_of_the_sea", 3), e(n("prism_coral_core"), 4), e("minecraft:trident", 3, extra=ench), e("minecraft:diamond_sword", 2, extra=ench)]),
                         (3, 5, [e("minecraft:diamond", 5, 1, 3), e("minecraft:gold_ingot", 9, 3, 8), e("minecraft:emerald", 7, 2, 6), e("minecraft:nautilus_shell", 5, 1, 3), e("minecraft:prismarine_crystals", 8, 2, 6),
                                 e(n("sea_pearl_core"), 3), e(n("cyan_frost_coral_shard"), 7, 2, 6), e(n("violet_frost_coral_shard"), 7, 2, 6)]),
                         (1, 1, [lore("reef")])],
        "sunken_hold": [(3, 6, [e("minecraft:iron_ingot", 9, 2, 6), e("minecraft:prismarine_shard", 8, 3, 8), e("minecraft:string", 7, 3, 7), e("minecraft:dried_kelp_block", 6, 1, 4), e("minecraft:lapis_lazuli", 7, 4, 10),
                                e(n("magenta_frost_coral_shard"), 8, 2, 5), e(n("pearl_frost_coral_shard"), 8, 2, 5), e("minecraft:gunpowder", 5, 2, 6), e("minecraft:gold_nugget", 7, 4, 14), e("minecraft:cooked_cod", 8, 3, 8)])],
        "reliquary": [(1, 1, [e("minecraft:totem_of_undying", 1)]),
                      (1, 1, [e(n("music_disc_dies_irae_in_frost"), 1)]),
                      (2, 2, [e(n("gilded_relic"), 3), e("minecraft:golden_chestplate", 3, extra=ench), e("minecraft:diamond_sword", 4, extra=ench), e("minecraft:diamond_helmet", 3, extra=ench), e("minecraft:diamond_boots", 3, extra=ench),
                              e("minecraft:mace", 1)]),
                      (3, 5, [e("minecraft:gold_ingot", 9, 4, 10), e("minecraft:gold_block", 3, 1, 2), e("minecraft:golden_apple", 5, 1, 3), e("minecraft:emerald", 7, 3, 8), e("minecraft:diamond", 5, 1, 4), e(n("raw_aurora_star"), 5, 1, 3),
                              e("minecraft:experience_bottle", 7, 4, 10)]),
                      (1, 1, [lore("solstice")])],
        # the land before the cathedral: a little of what people had in the house, a little of what they hid, and what they took with them
        "household": [(0, 2, [e("minecraft:stick", 8, 1, 5), e("minecraft:string", 7, 1, 3), e("minecraft:coal", 7, 1, 3), e("minecraft:potato", 7, 1, 3), e("minecraft:carrot", 6, 1, 3), e("minecraft:apple", 5, 1, 2), e("minecraft:wheat", 6, 1, 4), e("minecraft:bread", 5),
                             e("minecraft:paper", 5, 1, 3), e("minecraft:candle", 5, 1, 2), e("minecraft:iron_nugget", 5, 1, 4), e("minecraft:cod", 4, 1, 2), e("minecraft:snowball", 6, 1, 4), e(n("gingerbread_cookie"), 4, 1, 2)])],
        "parish_ruin": [(1, 3, [e("minecraft:candle", 9, 1, 3), e("minecraft:bread", 9, 1, 3), e("minecraft:stick", 6, 1, 4), e("minecraft:coal", 9, 1, 5), e("minecraft:string", 7, 1, 4), e("minecraft:iron_nugget", 9, 2, 8), e("minecraft:gold_nugget", 6, 1, 5),
                                e("minecraft:brick", 6, 1, 4), e("minecraft:potato", 6, 1, 4), e("minecraft:apple", 6, 1, 3), e("minecraft:leather", 5, 1, 2), e("minecraft:bowl", 4), e("minecraft:emerald", 2), e(n("gingerbread_cookie"), 6, 1, 4)])],
        "parish_cellar": [(3, 5, [e("minecraft:baked_potato", 9, 2, 6), e("minecraft:honey_bottle", 6, 1, 2), e("minecraft:coal", 9, 3, 9), e("minecraft:iron_ingot", 8, 1, 4), e("minecraft:torch", 8, 2, 8), e("minecraft:emerald", 6, 1, 3), e(n("hot_cocoa_mug"), 6),
                                  e("minecraft:pumpkin_pie", 6, 1, 3), e("minecraft:gold_nugget", 7, 3, 10), e("minecraft:arrow", 7, 3, 12), e("minecraft:white_wool", 5, 1, 4), e(n("festive_scarf"), 4), e("minecraft:lapis_lazuli", 5, 2, 6)]),
                          (0, 1, [e("minecraft:iron_pickaxe", 5, extra=ench), e("minecraft:leather_boots", 5, extra=ench), e("minecraft:book", 4, extra=ench), e("minecraft:golden_apple", 2), e("minecraft:shears", 4)])],
        "parish_crypt": [(3, 5, [e("minecraft:gold_ingot", 8, 1, 4), e("minecraft:candle", 8, 1, 4), e("minecraft:bone", 9, 2, 6), e("minecraft:emerald", 7, 1, 4), e("minecraft:iron_ingot", 8, 2, 5), e("minecraft:amethyst_shard", 6, 1, 4), e("minecraft:experience_bottle", 6, 1, 4),
                                 e("minecraft:clock", 4), e("minecraft:golden_carrot", 6, 1, 4), e(n("ice_blaze_powder"), 3, 1, 2), e(n("raw_aurora_star"), 1)]),
                         (1, 1, [e("minecraft:book", 8, extra=ench), e("minecraft:iron_sword", 7, extra=ench), e("minecraft:golden_helmet", 5, extra=ench), e("minecraft:bow", 6, extra=ench), e("minecraft:golden_apple", 4), e("minecraft:diamond", 3)])],
        "abbey_store": [(3, 6, [e("minecraft:candle", 10, 2, 6), e("minecraft:honey_bottle", 7, 1, 3), e("minecraft:honeycomb", 7, 1, 4), e("minecraft:bread", 9, 2, 6), e("minecraft:pumpkin_pie", 6, 1, 3), e("minecraft:book", 7, 1, 3),
                                e("minecraft:gold_nugget", 7, 3, 12), e("minecraft:string", 7, 2, 6), e("minecraft:emerald", 5, 1, 3), e(n("hearth_sage"), 6, 1, 4), e(n("festive_scarf"), 4), e("minecraft:lantern", 6, 1, 2)]),
                        (0, 1, [e("minecraft:golden_apple", 2), e("minecraft:book", 4, extra=ench), e("minecraft:diamond", 1), e("minecraft:iron_shovel", 5, extra=ench)])],
        "altar": [(1, 1, [e("minecraft:knowledge_book", 1, extra=scroll("sanctuary_candle_shrine", "illuminated_stained_glass_ruby", "illuminated_stained_glass_sapphire", "illuminated_stained_glass_emerald",
                                                                         "illuminated_stained_glass_gold", "illuminated_stained_glass_amethyst", "illuminated_stained_glass_rose_mosaic", "stained_light_snow"))]),
                  (2, 4, [e("minecraft:candle", 9, 2, 6), e("minecraft:honeycomb", 7, 1, 4), e("minecraft:glowstone_dust", 7, 3, 9), e("minecraft:gold_nugget", 8, 4, 12), e(n("enchanted_beeswax"), 7, 1, 4), e("minecraft:book", 4, extra=ench)]),
                  (0, 1, [lore("solstice")])],
        "astronomer_chest": [(1, 2, [e("minecraft:spyglass", 8), e(n("astrolabe_compass"), 2), e("minecraft:clock", 5), e("minecraft:bow", 5, extra=ench), e("minecraft:crossbow", 5, extra=ench)]),
                             (3, 5, [e("minecraft:gold_ingot", 9, 2, 6), e("minecraft:copper_ingot", 9, 4, 12), e(n("weathered_brass_block"), 7, 2, 6), e(n("raw_aurora_star"), 5, 1, 2), e("minecraft:amethyst_shard", 7, 2, 6),
                                     e(n("hot_cocoa_mug"), 8), e("minecraft:lapis_lazuli", 6, 4, 10), e("minecraft:map", 5), e(n("observatory_lens_glass"), 5, 1, 4), e("minecraft:diamond", 2, 1, 2)]),
                             (1, 1, [e(n("music_disc_the_infinite_cold"), 1)]),
                             (0, 1, [lore("stars")])],
    }
