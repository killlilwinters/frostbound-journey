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
    "dressed_for_it": ("root", "fur_lined_parka", "task", "Dressed for It", "Wear a fur-lined parka, trousers and boots", WARM),
    "village_lights": ("root", "winter_market_stall", "task", "Lights in the Snow", "Find a festive village", finds("festive_village")),
    "reindeer": ("village_lights", "snow_lichen", "task", "Not Just a Horse", "Win a reindeer's trust", about("tame_animal", "reindeer")),
    "fallen_star": ("root", "raw_aurora_star", "task", "A Star Under Your Feet", "Dig up a raw Aurora Star", has("raw_aurora_star")),
    "outpost": ("fallen_star", "war_banner", "task", "Where the Smoke Rises", "Find a Frost Raider outpost", finds("frost_raider_outpost")),
    "warden": ("outpost", "vault_key", "goal", "The Key Was Never Lost", "Defeat the Labyrinth Warden", about("player_killed_entity", "labyrinth_warden")),
    "frozen_nether": ("fallen_star", "cryo_glowstone", "task", "When It Froze Over", "Step into the Nether and see what the winter left of it", goes(MC + "the_nether")),
    "north_star": ("warden", "north_star_compass", "task", "Follow the Star", "Hold the North Star Compass", has("north_star_compass")),
    "above_the_weather": ("north_star", "cloud_wool", "goal", "Above the Weather", "Reach Santa's Cloud Realm", goes(FB + "santas_realm")),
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
        display = {"icon": {"id": FB + icon}, "title": {"translate": key}, "description": {"translate": key + ".description"}, "frame": frame}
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
