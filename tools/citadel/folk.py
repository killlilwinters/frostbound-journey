"""Santa's royal shop, the elves' trays and everything the people of the Citadel say. Called by gen_citadel.py."""
FB, MC = "frostbound:", "minecraft:"
EMERALD, DIAMOND = MC + "emerald", MC + "diamond"
ICE, RUBY, GREEN, GOLD = (FB + c + "_solstice_shard" for c in ("ice", "ruby", "emerald", "gold"))


def stack(item, count=1, **components):
    out = {"id": item}
    if count > 1:
        out["count"] = count
    if components:
        out["components"] = {MC + k: v for k, v in components.items()}
    return out


def sell(item, count, price, coin=EMERALD, uses=8, also=None, name=None, **extra):
    """One offer: `price` coins (and maybe a second thing) for `count` of the item."""
    offer = {"wants": stack(coin, price), "gives": stack(item, count), "max_uses": uses, "xp": 2, "reputation_discount": 0}
    if also:
        offer["additional_wants"] = stack(*also)
    offer.update(extra)
    return name or item.split(":")[1], offer


def buy(item, count, emeralds=1, uses=12):
    return "buys_" + item.split(":")[1], {"wants": stack(item, count), "gives": stack(EMERALD, emeralds), "max_uses": uses, "xp": 2, "reputation_discount": 0}


def enchanted(item, price, coin, name=None, **levels):
    return sell(item, 1, price, coin, uses=2, name=name or "enchanted_" + item.split(":")[1],
                given_item_modifier=[{"type": MC + "set_enchantments", "enchantments": {MC + k: v for k, v in levels.items()}}])


def show(key, price, flight, *bursts):
    """A named rocket with several bursts: (shape, colours, fades, trail, twinkle)."""
    explosions = [{"shape": s, "colors": [int(c, 16) for c in colours], "fade_colors": [int(c, 16) for c in fades],
                   **({"has_trail": True} if trail else {}), **({"has_twinkle": True} if twinkle else {})} for s, colours, fades, trail, twinkle in bursts]
    name, offer = sell(MC + "firework_rocket", 8, price, uses=12, name=key)
    offer["gives"] = stack(MC + "firework_rocket", 8, fireworks={"flight_duration": flight, "explosions": explosions},
                           item_name={"translate": f"item.frostbound.firework.{key}"})
    return name, offer


SANTA = {
    "machines": (6, [
        sell(FB + "clockwork_block", 8, 5), sell(FB + "toy_conveyor", 8, 6), sell(FB + "brass_pipe", 8, 4), sell(FB + "steam_vent", 2, 4),
        sell(FB + "solstice_chandelier", 1, 6), sell(FB + "brass_block", 8, 6), sell(FB + "candlelit_glass", 16, 4),
        sell(FB + "hearth_brazier", 2, 5), sell(FB + "star_lantern", 4, 3), sell(FB + "waystone_bell", 1, 2, DIAMOND, uses=3)]),
    "hats": (5, [
        sell(FB + "santa_hat", 1, 3, uses=6), sell(FB + "elf_cap", 1, 3, uses=6), sell(FB + "red_pom_pom_beanie", 1, 2, uses=6),
        sell(FB + "woolen_ear_flap_hat", 1, 3, uses=6), sell(FB + "fur_trapper_hat", 1, 5, uses=6)]),
    "fireworks": (4, [
        show("candy_cane", 4, 2, ("large_ball", ["B3312C", "F0F0F0"], ["F0F0F0"], True, False), ("small_ball", ["F0F0F0"], ["B3312C"], False, True)),
        show("spruce_and_gold", 4, 2, ("large_ball", ["3B7A3B"], ["D8B45A"], False, False), ("star", ["E0B040"], ["F6EBC4"], True, False)),
        show("shattered_crown", 6, 3, ("burst", ["8FC3DA", "F0F0F0"], ["5C8FC4"], True, False), ("star", ["6FB9D6"], ["F0F0F0"], False, True),
             ("large_ball", ["3E6C93"], ["B7DCE8"], False, True)),
        show("aurora_midnight", 8, 3, ("large_ball", ["6FC7A4", "7CB9D6"], ["9A86C9"], True, True), ("large_ball", ["9A86C9", "C98FB4"], ["D9C48A"], True, True),
             ("star", ["D9C48A"], ["F6EBC4"], False, False), ("burst", ["F0F0F0"], ["6FC7A4"], False, True))]),
    "gear": (4, [
        enchanted(FB + "fur_lined_parka", 24, EMERALD, protection=4, unbreaking=3),
        enchanted(FB + "fur_lined_trousers", 22, EMERALD, protection=4, unbreaking=3),
        enchanted(FB + "fur_lined_boots", 20, EMERALD, protection=4, feather_falling=4, unbreaking=3),
        enchanted(FB + "snowshoes", 4, DIAMOND, unbreaking=3, mending=1),
        enchanted(FB + "hearthfire_blade", 10, DIAMOND, sharpness=4, looting=3, unbreaking=3),
        enchanted(FB + "crystalline_bow", 8, DIAMOND, power=4, unbreaking=3),
        enchanted(MC + "diamond_pickaxe", 12, DIAMOND, efficiency=4, fortune=3, unbreaking=3),
        sell(FB + "aurora_upgrade_smithing_template", 1, 5, DIAMOND, uses=2, also=(GOLD, 2))]),
    "crystals": (2, [buy(ICE, 2, 1), buy(RUBY, 2, 1), buy(GREEN, 2, 1), buy(GOLD, 2, 1)]),
}
ELVES = (7, [
    sell(FB + "gingerbread_cookie", 8, 1, uses=16), sell(FB + "hot_cocoa_mug", 2, 1, uses=16), sell(FB + "peppermint_bark", 6, 1, uses=16),
    sell(FB + "cloud_wool", 8, 2), sell(FB + "cloud_block", 16, 2), sell(FB + "aurora_moss_block", 8, 3), sell(FB + "festive_garland", 6, 2),
    sell(FB + "red_toy_planks", 16, 2), sell(FB + "blue_toy_planks", 16, 2), sell(FB + "yellow_toy_planks", 16, 2),
    sell(FB + "elf_gift_crate", 1, 4, uses=4), sell(FB + "reindeer_plushie", 1, 5, uses=3), sell(FB + "snowman_plushie", 1, 5, uses=3),
    sell(FB + "red_gift_block", 1, 6, uses=3), sell(FB + "clockwork_scrap", 4, 3), sell(FB + "star_lantern", 2, 2),
    buy(ICE, 2), buy(MC + "string", 16), buy(MC + "paper", 20)])


def trades(write, data):
    shelves = {f"santa_claus/{k}": v for k, v in SANTA.items()} | {"workshop_elf/goods": ELVES}
    for shelf, (amount, offers) in shelves.items():
        keys = [name for name, _ in offers]
        assert len(keys) == len(set(keys)) and amount <= len(keys), shelf
        for name, offer in offers:
            write(data / f"villager_trade/{shelf}/{name}.json", offer)
        write(data / f"trade_set/{shelf}.json", {"amount": amount, "trades": [f"{FB}{shelf}/{k}" for k in keys], "random_sequence": f"{FB}trade_set/{shelf}"})


# --------------------------------------------------------------------------------------------------------------- lines
def numbered(prefix, lines):
    return {f"{prefix}.{i}": line for i, line in enumerate(lines)}


PLEAS = [  # Santa in the ice, %s: the player
    "%s? Is that a real voice? Quietly now. He sleeps standing up.",
    "Those braziers were lit every night I worked here. The cold in this hall hates them.",
    "Four weeks to pack the sleigh, and he froze it in one breath.",
    "If the ice around me ever cracks, %s, stand back. It has been a long wait and I mean to run.",
    "My elves are hiding all over the Citadel. Be kind to them. They have been brave in very small shoes.",
]
GREETINGS = [
    "Good to see you, %s! Watch out for the conveyor, it bites mittens.",
    "%s! Come in, come in, you are letting the clouds in.",
    "There you are, %s. I checked the list twice. You are fine.",
    "Warm hands, %s? Good. That is all I ever wanted for anybody.",
    "Ho, ho, ho! The hero's own boots on my own carpet. Good day, %s.",
    "%s, tell me honestly: is the beard thawing evenly?",
    "The reindeer ask after you, %s. Mostly they ask after your pockets.",
    "Next year's list has your name on the first line, %s. I wrote it in ink.",
    "You carried the Spark home, %s? Keep it. We lent it out every winter, and it never came back any smaller.",
]
HATS = {  # %1$s: the player, %2$s: the hat
    "": "Now that is a proper hat, %1$s! A %2$s suits you.",
    ".santa_hat": "Ho, ho! For a moment I thought I had walked into a mirror, %1$s. Keep it. One of us should look the part.",
    ".elf_cap": "Careful with that cap, %1$s. The elves will hand you a hammer and a shift.",
    ".red_pom_pom_beanie": "Mrs. Claus knitted the first one of those, %1$s. She will be delighted it is still in fashion.",
    ".woolen_ear_flap_hat": "Ears covered, %1$s! Finally, someone who listens by not listening to the wind.",
    ".fur_trapper_hat": "%1$s, for one second I greeted your hat as an old bear I know.",
}
WHISPERS = [
    "Shh. Santa is still in the hall. The ice around his chair is older than it looks.",
    "The braziers in the Great Hall will still take a flame. We would do it ourselves, but he counts us.",
    "Stand by a burning brazier and the Hearthfire gets into your bones. Ice does not like you then.",
    "When he calls the storm, three pillars of ice rise at the walls. Break them and he falls to his knee.",
    "He lifts the staff in both hands, then the floor breaks open. Watch your feet, not his face.",
    "A ring of ice runs over the floor when he strikes it. Jump. My cousin did not jump.",
    "Every time he is hurt badly he leans on the cold a little more. Bring something hot to drink.",
    "He vanishes and comes down where you were. So be somewhere else.",
    "The Nutcrackers were built to guard Santa. If they hear his hall is in trouble, they will come.",
    "When his crown cracks, the whole hall goes dark. Do not stop then. That is when he is afraid.",
    "The abbey had our Spark for one night every winter. One year it did not come home. The next night, he did.",
]
CHEERS = [
    "He is out! He is really out! I cried into the glue pot.",
    "We are back to three shifts, and nobody has complained once.",
    "The conveyor sings again. Can you hear it? It is mostly screws.",
    "I saved a cookie for whoever broke that ice. Then I ate it. I am sorry.",
    "Santa laughed this morning and the windows shook. We had missed that.",
    "Tell them down there: the lights in the clouds are ours.",
]


def lang():
    out = {
        "entity.frostbound.frost_king": "The Frost King", "frostbound.king.title": "THE FROST KING — WINTER SOVEREIGN",
        "entity.frostbound.permafrost_pylon": "Permafrost Pylon", "entity.frostbound.ice_fissure": "Permafrost Rupture", "entity.frostbound.frost_nova": "Ice Nova",
        "entity.frostbound.santa_claus": "Santa Claus", "entity.frostbound.workshop_elf": "Workshop Elf", "entity.frostbound.solstice_star": "Solstice Star",
        "item.frostbound.frost_king_spawn_egg": "Frost King Spawn Egg", "item.frostbound.santa_claus_spawn_egg": "Santa Claus Spawn Egg",
        "item.frostbound.workshop_elf_spawn_egg": "Workshop Elf Spawn Egg",
        "item.frostbound.solstice_scepter": "Scepter of the Solstice", "item.frostbound.solstice_star": "Solstice Star",
        "item.frostbound.solstice_scepter.stars": "Use: throws three aurora stars",
        "item.frostbound.solstice_scepter.sky": "Sneak and use toward the sky: breaks up a storm",
        "item.frostbound.solstice_scepter.calm": "There is no storm above you to break",
        "item.frostbound.firework.candy_cane": "Candy Cane Rocket", "item.frostbound.firework.spruce_and_gold": "Spruce and Gold Rocket",
        "item.frostbound.firework.shattered_crown": "Shattered Crown Rocket", "item.frostbound.firework.aurora_midnight": "Aurora Midnight Rocket",
        "block.frostbound.frost_crack": "Frost Crack",
        "effect.frostbound.hearthfire": "Hearthfire", "effect.frostbound.santas_blessing": "Santa's Blessing",
        "frostbound.king.cavalry": "Trumpets at the gate! The Nutcrackers have come to fight for Santa",
        "frostbound.king.blizzard": "The Frost King draws the storm around him. Break the pylons!",
        "frostbound.king.stunned": "The storm breaks. He is down, strike now!",
        "frostbound.santa.thanks": "%s. You climbed into the clouds for an old man in a red coat. Take these, with my blessing. It keeps the cold off, and it does not wear out.",
        "frostbound.elf.treat": "Here, quick, before anyone sees: %s. You look half frozen.",
        "frostbound.elf.treat.free": "On the house: %s! Everything is on the house today. Santa said so.",
        "frostbound.liberation.news": "The Curse of Eternal Winter is broken! Santa is free!",
        "frostbound.liberation.hero": "Hero of the New Year: everything is a little cheaper for you",
    }
    out |= numbered("frostbound.santa.plea", PLEAS) | numbered("frostbound.santa.greeting", GREETINGS)
    out |= numbered("frostbound.elf.whisper", WHISPERS) | numbered("frostbound.elf.cheer", CHEERS)
    out |= {"frostbound.santa.hat" + k: v for k, v in HATS.items()}
    out |= {"subtitles.frostbound." + k: v for k, v in {
        "entity.frost_king.ambient": "Frost King breathes", "entity.frost_king.hurt": "Frost King cracks", "entity.frost_king.death": "Frost King shatters",
        "entity.frost_king.warn": "Ice strains", "entity.frost_king.roar": "Frost King roars", "entity.frost_king.blink": "Frost King vanishes",
        "entity.frost_king.nova": "Ice rushes outward", "entity.permafrost_pylon.shatter": "Pylon shatters", "event.citadel.fanfare": "Trumpets sound",
        "event.citadel.chimes": "Chimes ring", "entity.santa_claus.ambient": "Santa hums", "entity.santa_claus.hurt": "Santa grunts",
        "entity.santa_claus.death": "Santa sighs", "entity.santa_claus.laugh": "Santa laughs", "entity.workshop_elf.ambient": "Elf mutters",
        "entity.workshop_elf.hurt": "Elf yelps", "entity.workshop_elf.death": "Elf dies", "item.solstice_scepter.shoot": "Stars fly",
        "entity.solstice_star.burst": "Star bursts"}.items()}
    return out
