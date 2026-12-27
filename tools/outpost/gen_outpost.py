"""Run with Python -I, then run tools/assets/gen_assets.py to merge lang and tags."""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import mine

ROOT = HERE.parents[1]
DATA = ROOT / "src/main/resources/data/frostbound"
ART = ROOT / "src/main/resources/assets/frostbound"
NS = "frostbound:"
STRUCTURE = "frost_raider_outpost"
# Lands with room for a castle, chosen by hand: not the caves, the coast, the bog or the lands whose own ruins would stand in its way.
BIOMES = ["aurora_glacier", "candy_cane_canyon", "clockwork_frostwood_gorge", "frosted_pine_valley", "frozen_toybox_valley", "gift_tundra", "gingerbread_canyon",
          "midnight_astral_snowfield", "shattered_ornament_peaks", "starlight_tinsel_canopy", "sleigh_bell_woods", "candlelit_waxwood", "patchwork_downs",
          "stained_glass_cathedral_glade"]
BLOCKS = dict(outpost_vault_chest="Reinforced Glacial War Chest", vault_key_pedestal="Warden's Key Pedestal",
              ice_dart_trap="Ice Dart Trap", frost_spike_trap="Frost Spike Trap", ice_ballista="Ice Ballista",
              war_banner="Frost Raider War Banner", weapon_rack="Glacial Weapon Rack", mine_icicle="Icicle",
              cracked_glacial_wall="Cracked Glacial Wall", squall_emitter="Squall Emitter", outpost_sentry="Outpost Sentry")
WEAPONS = ["hearthfire_blade", "glacial_aegis", "frost_piercing_crossbow"]
TABLETS = {
    "hearth": ("The Last Watch", "Our hands froze to the haft. Only the hearth braziers in the King's hall could thaw the frostbite."),
    "pylons": ("The Three Chains", "Three pylons bind his shield. While even one stands, the King shrugs off nine tenths of every blow."),
    "embers": ("A Smith's Confession", "I quenched a red-hot blade in a legionnaire's heart. Even the oldest ice fears fire."),
    "nova": ("The Fallen Standard", "When the King raises his weapon, watch the floor. Jump the spreading nova or meet it behind your shield."),
}


def write(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def data():
    lang = {"block.frostbound." + k: v for k, v in BLOCKS.items()}
    for name in WEAPONS + ["vault_key", "frost_raider_explorer_map"]:
        lang["item.frostbound." + name] = name.replace("_", " ").title().replace("Frost Piercing", "Frost-Piercing")
    lang.update({"tooltip.frostbound.vault_key": "Unlocks the Reinforced Glacial War Chest",
                 "message.frostbound.vault_locked": "Sealed by the Labyrinth Warden. A Vault Key is required."})
    for name, (title, story) in TABLETS.items():
        lang["item.frostbound.tablet_" + name] = "Outpost Tablet • " + title
        lang["lore.frostbound." + name] = story
    write(ROOT / "tools/assets/lang/outpost.json", lang)
    mobs = "ice_walker ice_archer frost_wraith frost_brute undead_iceman undead_ice_archer labyrinth_warden ice_blaze ice_piglin ice_piglin_brute frost_ghast cryo_slime zombified_ice_piglin frost_king"
    write(ROOT / "tools/assets/tags/outpost.json", {
        "minecraft:mineable/pickaxe": [NS + k for k in ("ice_dart_trap", "frost_spike_trap", "cracked_glacial_wall", "outpost_vault_chest")],
        "minecraft:mineable/axe": [NS + k for k in ("ice_ballista", "war_banner", "weapon_rack")],
        "item|minecraft:swords": [NS + WEAPONS[0]],
        "item|minecraft:clonable_maps": [NS + "frost_raider_explorer_map"],
        "item|minecraft:enchantable/crossbow": [NS + WEAPONS[2]],
        "entity_type|frostbound:ice_mobs": [dict(id=NS+m, required=False) for m in mobs.split()],
        "worldgen/structure|frostbound:on_frost_raider_maps": [NS + STRUCTURE],
        "worldgen/biome|frostbound:has_structure/" + STRUCTURE: [
            NS + biome for biome in BIOMES],
    })
    write(DATA / f"worldgen/structure/{STRUCTURE}.json",
          dict(type=NS+STRUCTURE, biomes="#frostbound:has_structure/"+STRUCTURE, step="top_layer_modification",
               spawn_overrides={}, terrain_adaptation="beard_thin"))
    write(DATA / f"worldgen/structure_set/{STRUCTURE}.json", dict(
        structures=[dict(structure=NS+STRUCTURE, weight=1)],
        placement=dict(type="minecraft:random_spread", spacing=50, separation=41, salt=53200473,
                       exclusion_zone=dict(other_set="frostbound:festive_village", chunk_count=7))))
    for name in ("layout", "loot", "vault", "traps"):
        write(DATA / f"test_instance/outpost_{name}.json", dict(type="minecraft:function", environment="minecraft:default",
              function=NS+"outpost_"+name, structure="minecraft:empty", max_ticks=1250 if name == "traps" else 100,
              setup_ticks=1, required=True))


def entry(name, lo=1, hi=1, potion=None):
    e = dict(type="minecraft:item", name=name if ":" in name else "minecraft:"+name)
    if hi > 1:
        e["modifier"] = dict(type="minecraft:set_count", count=dict(type="minecraft:uniform", min=lo, max=hi))
    if potion:
        e["modifier"] = dict(type="minecraft:set_potion", id=NS+potion)
    return e


def pool(*items, rolls=1):
    return dict(rolls=rolls, entries=[entry(i) if isinstance(i,str) else i for i in items])


def loot():
    tables = {
        "outpost_barracks": [pool(entry("bread",2,5), "leather", "iron_boots", "cooked_beef", "torch", rolls=4)],
        "outpost_armory": [pool("crossbow", "iron_chestplate", "shield"), pool(entry("arrow",6,16), entry("iron_ingot",1,4), rolls=3)],
        "outpost_keep": [pool(entry("emerald",2,5), "gold_ingot", "diamond", "golden_carrot", "book", rolls=4)],
        "labyrinth_cell": [pool("bone", "rotten_flesh", "iron_nugget", "chainmail_helmet", "gold_ingot", rolls=3)],
        "labyrinth_supply": [pool(entry("torch",4,10), entry("arrow",6,10), NS+"hot_cocoa_mug", "cooked_chicken", rolls=4)],
        "outpost_vault": [pool(*(NS+w for w in WEAPONS)), pool(entry("potion",potion="frost_resistance")),
                          pool(entry("potion",potion="long_frost_resistance")), pool(entry("golden_apple",2,4)),
                          pool("totem_of_undying"), pool(entry(NS+"aurora_star_ingot",2,4)),
                          pool("diamond_boots", "diamond_helmet", "diamond_leggings"), pool(NS+"music_disc_midnight_aurora"),
                          *(pool(NS+"tablet_"+t) for t in TABLETS)],
    }
    for name, pools in tables.items():
        write(DATA / f"loot_table/chests/{name}.json", dict(type="minecraft:chest", pools=pools, random_sequence=NS+"chests/"+name))
    for name in ("cracked_glacial_wall", "war_banner", "weapon_rack", "ice_ballista", "ice_dart_trap", "frost_spike_trap"):
        write(DATA / f"loot_table/blocks/{name}.json", dict(type="minecraft:block", pools=[pool(NS+name)]))
    write(DATA / "recipe/weapon_rack.json", dict(type="minecraft:crafting_shaped", category="misc", pattern=["I I","SSS","P P"],
           key=dict(I="minecraft:iron_ingot", S="minecraft:stick", P="minecraft:spruce_planks"), result=dict(id=NS+"weapon_rack")))


if __name__ == "__main__":
    data()
    loot()
    mine.descent()
    mine.drift()
    from art import paint
    paint(ART, BLOCKS, WEAPONS, TABLETS, write)
    import subprocess
    import sys
    from pathlib import Path
    subprocess.run([sys.executable, "-W", "ignore", str(Path(__file__).resolve().parents[1] / "mobs/fights.py"), "--mend"], check=True)              # no two faces in one plane
