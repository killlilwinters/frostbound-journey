"""The advancement tab "The Frostbound Journey". Run with Python -I, then run tools/assets/gen_assets.py for the texts.

Steps marked with None have no vanilla trigger: Java grants them (dev.frostbound.citadel.Advances).
"""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "src/main/resources/data/frostbound/advancement/story"
FB, MC = "frostbound:", "minecraft:"


def write(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


def player(**predicate):
    return {"type": MC + "entity_properties", "entity": "this", "predicate": {MC + k: v for k, v in predicate.items()}}


def has(item):
    return {"trigger": MC + "inventory_changed", "conditions": {"items": [{"items": FB + item}]}}


def finds(structure):
    return {"trigger": MC + "location", "conditions": {"player": player(location={"structures": FB + structure})}}


def goes(dimension):
    return {"trigger": MC + "changed_dimension", "conditions": {"to": dimension}}


def about(trigger, mob):
    return {"trigger": MC + trigger, "conditions": {"entity": player(entity_type=FB + mob)}}


WARM = {"trigger": MC + "location", "conditions": {"player": player(equipment={
    slot: {"items": FB + piece} for slot, piece in (("chest", "fur_lined_parka"), ("legs", "fur_lined_trousers"), ("feet", "fur_lined_boots"))})}}

# name: (parent, icon, frame, title, description, criterion)
STORY = {
    "root": (None, "santa_hat", "task", "The Frostbound Journey", "The sun is low, the snow is deep, and nobody has seen Santa for weeks", {"trigger": MC + "tick"}),
    "dressed_for_it": ("root", "fur_lined_parka", "task", "Dressed for It", "Wear a fur-lined parka, pants and boots", WARM),
    "first_skill": ("root", "solstice_star", "task", "What the Winter Teaches", "Open your inventory and spend your levels on a winter skill", None),
    "end_of_a_path": ("first_skill", "minecraft:spyglass", "goal", "Born in the Snow", "Learn the last skill of a path", None),
    "last_candle": ("end_of_a_path", "minecraft:red_candle", "goal", "Not Yet", "Be saved by your last candle", None),
    "village_lights": ("root", "winter_market_stall", "task", "Lights in the Snow", "Find a festive village", finds("festive_village")),
    "reindeer": ("village_lights", "snow_lichen", "task", "Not Just a Horse", "Win a reindeer's trust", about("tame_animal", "reindeer")),
    "sweet_talk": ("village_lights", "small_red_lollipop", "task", "Sweet Talk", "Give a village child a lollipop", None),
    "snowball_to_the_head": ("root", "minecraft:snowball", "task", "Heads Up", "Find out what goblins do when they are not fighting", None),
    "caught_prankster": ("snowball_to_the_head", "minecraft:lead", "goal", "Not So Fast", "Get hold of a goblin before the joke is over", None),
    "please_do_not_wash": ("root", "pink_cotton_candy", "task", "Please Do Not Wash", "Watch a raccoon carry its cotton candy to the water", None),
    "fair_trade": ("please_do_not_wash", "minecraft:golden_apple", "task", "Fair Trade", "Offer a raccoon cotton candy for whatever it has in its mouth", None),
    "raccoon_friend": ("please_do_not_wash", "cotton_candy_rips", "goal", "Eat It Now", "Hand a raccoon its supper until it believes you", None),
    "sugar_spinner": ("please_do_not_wash", "sugar_spinner", "task", "Light as Air", "Spin sugar into cotton candy", None),
    "hung_with_care": ("village_lights", "red_stocking", "task", "Hung with Care", "Hang a stocking near a fire, sleep in the same house, and look again in the morning", None),
    "giant_gift": ("root", "red_gift_block", "task", "It's the Thought That Counts", "Find a present big enough to walk into", finds("giant_gift")),
    "gulch_marksman": ("village_lights", "gulch_longbow", "goal", "Best Shot in the Gulch", "Shoot all three rounds at the archery range of Almond Gulch", None),
    "village_held": ("village_lights", "minecraft:shield", "challenge", "Not Tonight", "Hold a village against the march of the Frost Legion", None),
    "fallen_star": ("root", "raw_aurora_star", "task", "A Star Under Your Feet", "Dig up a raw Aurora Star", has("raw_aurora_star")),
    "sent_back": ("fallen_star", "minecraft:bone", "task", "Back Where You Came From", "Strike one of the Buried before it goes down by itself", None),
    "aurora_light": ("fallen_star", "spectral_lantern", "task", "Second Star to the Right", "Follow the light on the sea to the island it comes from", finds("aurora_lighthouse")),
    "last_watch": ("aurora_light", "captain_tricorn", "challenge", "The Last Watch", "Relieve Captain Frostbeard of his command", None),
    "outpost": ("fallen_star", "war_banner", "task", "Where the Smoke Rises", "Find a Frost Raider outpost", finds("frost_raider_outpost")),
    "warden": ("outpost", "vault_key", "goal", "The Key Was Never Lost", "Defeat the Labyrinth Warden", about("player_killed_entity", "labyrinth_warden")),
    "frozen_nether": ("fallen_star", "cryo_glowstone", "task", "When It Froze Over", "Step into the Nether and see what the winter left of it", goes(MC + "the_nether")),
    "north_star": ("warden", "north_star_compass", "task", "Follow the Star", "Hold the North Star Compass", has("north_star_compass")),
    "eye_of_the_solstice": ("frozen_nether", "eye_of_the_solstice", "task", "It Looks Back", "Throw an Eye of the Solstice and see where it wants to go", None),
    "first_chain": ("eye_of_the_solstice", "spire_anchor", "task", "Where a Bell Should Hang", "Break the heart of ice in one of the two spires", None),
    "last_lock": ("first_chain", "seal_ice", "task", "The Last Lock", "Break both chains of the seal in the great cathedral", None),
    "arch_deacon": ("last_lock", "cursed_mitre", "challenge", "The Service Is Over", "Defeat the Fallen Arch-Deacon", None),
    "thaw": ("arch_deacon", "ice_bound_leaves", "task", "Still Warm Inside", "Thaw somebody who has been waiting since the solstice", None),
    "keeper_of_the_spark": ("arch_deacon", "solstice_spark", "goal", "Keeper of the Spark", "Somebody has taken the Solstice Spark from the altar. It burns for everyone in this world", None),
    "above_the_weather": ("keeper_of_the_spark", "cloud_wool", "goal", "Above the Weather", "Reach Santa's Cloud Realm", goes(FB + "santas_realm")),
    "full_steam": ("above_the_weather", "pressure_valve", "task", "Three Good Turns", "Open the three wheels of the Confectionery Works and bring back the steam", None),
    "goblin_foreman": ("full_steam", "confectioners_brass_wrench", "task", "Under New Management", "Defeat the Goblin Foreman on the belts", None),
    "glacial_foreman": ("full_steam", "golden_confectioner_key", "goal", "Let Off Some Steam", "Defeat the Glacial Foreman in the tempering wing", None),
    "golden_vault": ("glacial_foreman", "golden_truffle", "task", "There Is No Trick to It", "Open the vault of the Confectionery Works", None),
    "sky_rail_express": ("golden_vault", "festive_locomotive", "goal", "No Tickets", "Send the Sky-Rail Express on its way to the Citadel", None),
    "great_hall": ("above_the_weather", "hearth_brazier", "task", "Somebody Is in His Chair", "Enter the Great Hall of the Workshop Citadel", None),
    "shattered_crown": ("great_hall", "ice_solstice_shard", "challenge", "Shattered Crown", "Defeat the Frost King", None),
    "santas_thanks": ("shattered_crown", "solstice_scepter", "goal", "On the Nice List", "Accept Santa's thanks and his blessing", None),
    "nutcracker": ("santas_thanks", "clockwork_heart", "goal", "Standing Orders", "Bring a Nutcracker Golem to life", about("summoned_entity", "nutcracker_golem")),
    "curse_broken": ("shattered_crown", "star_lantern", "challenge", "The Curse of Eternal Winter is broken! Santa is free!",
                     "Carry the news home to the Overworld", None),
}


def main():
    lang = {}
    for name, (parent, icon, frame, title, text, criterion) in STORY.items():
        key = f"advancement.frostbound.{name}"
        lang[key] = title
        lang[key + ".description"] = text
        display = {"icon": {"id": icon if ":" in icon else FB + icon}, "title": {"translate": key}, "description": {"translate": key + ".description"}, "frame": frame}
        if parent is None:
            display |= {"background": MC + "block/packed_ice", "show_toast": False, "announce_to_chat": False}
        entry = {"display": display, "criteria": {"done": criterion or {"trigger": MC + "impossible"}}}
        if parent:
            entry = {"parent": f"{FB}story/{parent}", **entry}
        if frame == "challenge":
            entry["rewards"] = {"experience": 100}
        write(OUT / f"{name}.json", entry)
    write(ROOT / "tools/assets/lang/story.json", lang)
    print(len(STORY), "story steps")


if __name__ == "__main__":
    main()
