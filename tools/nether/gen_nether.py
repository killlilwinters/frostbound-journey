"""The Frozen Nether as data: vanilla's biomes, dimension type and fortress with cold fog, cold light, cold mobs and a frost pass on top.

Reads the originals from the game jar and changes only what the design asks for, so a new game version needs a rerun and nothing else.
Run with Python -I, then tools/assets/gen_assets.py to merge language, tags and sounds.
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import art  # noqa: E402
import frozen  # noqa: E402

ROOT = frozen.ROOT
RES = os.path.join(ROOT, "src", "main", "resources")
write = frozen.write
jar = frozen.jar()
FB = "frostbound:"
COLD_MOBS = {"minecraft:" + old: FB + new for old, new in {
    "blaze": "ice_blaze", "piglin": "ice_piglin", "piglin_brute": "ice_piglin_brute", "zombified_piglin": "zombified_ice_piglin", "ghast": "frost_ghast",
    "magma_cube": "cryo_slime", "fireball": "sleet_charge"}.items()}

# fog colour, falling particle and how much of it
BIOMES = {
    "nether_wastes": ("#6884a2", "minecraft:white_ash", 0.020),
    "crimson_forest": ("#5f7893", "minecraft:white_ash", 0.026),
    "warped_forest": ("#5a7d8c", "minecraft:snowflake", 0.006),
    "soul_sand_valley": ("#678292", "minecraft:white_ash", 0.030),
    "basalt_deltas": ("#7c90a6", "minecraft:white_ash", 0.118),
}


def vanilla(path):
    return json.loads(jar.read(f"data/minecraft/{path}.json"))


def swap(node):
    """Vanilla mob ids become their frozen counterparts, wherever a spawn list names them."""
    if isinstance(node, dict):
        return {swap(k): swap(v) for k, v in node.items()}
    if isinstance(node, list):
        return [swap(v) for v in node]
    return COLD_MOBS.get(node, node)


def biomes():
    for name, (fog, particle, density) in BIOMES.items():
        d = vanilla("worldgen/biome/" + name)
        a = d["attributes"]
        a["minecraft:visual/fog_color"] = fog
        a["minecraft:visual/ambient_particles"] = {"argument": [{"particle": {"type": particle}, "probability": density},
                                                                {"particle": {"type": "minecraft:snowflake"}, "probability": 0.0015}], "modifier": "append"}
        a["minecraft:audio/ambient_sounds"]["loop"] = FB + "ambient.frozen_nether.loop"
        spawns = "minecraft:gameplay/natural_mob_spawns"
        a[spawns] = swap(a[spawns])
        d["temperature"] = -0.5
        steps = [[f for f in step if f != "minecraft:patch_fire"] for step in d["features"]]
        d["features"] = steps + [[] for _ in range(10 - len(steps))] + [[FB + "frozen_nether_pass"]]
        write(f"{RES}/data/minecraft/worldgen/biome/{name}.json", d)


def dimension():
    d = vanilla("dimension_type/the_nether")
    d["attributes"].update({
        "minecraft:gameplay/snow_golem_melts": False,
        "minecraft:visual/ambient_light_color": "#525d69",
        "minecraft:visual/block_light_tint": "#d9e6f0",
        "minecraft:visual/fog_start_distance": 10.0,
        "minecraft:visual/fog_end_distance": 84.0,
    })
    write(f"{RES}/data/minecraft/dimension_type/the_nether.json", d)


def fortress():
    d = vanilla("worldgen/structure/fortress")
    d["spawn_overrides"] = swap(d["spawn_overrides"])
    write(f"{RES}/data/minecraft/worldgen/structure/fortress.json", d)


def frost_pass():
    write(f"{RES}/data/frostbound/worldgen/feature/frozen_nether_pass.json", {"type": FB + "frozen_nether_pass"})
    write(f"{RES}/data/frostbound/worldgen/placed_feature/frozen_nether_pass.json", {"feature": FB + "frozen_nether_pass", "placement": []})


def everfrost():
    """Same looks and drop as a vanilla icicle."""
    states = json.loads(jar.read("assets/minecraft/blockstates/icicle.json"))
    write(f"{RES}/assets/frostbound/blockstates/everfrost_icicle.json", states)
    write(f"{RES}/assets/frostbound/items/everfrost_icicle.json", {"model": {"type": "minecraft:model", "model": "minecraft:item/icicle"}})
    loot = vanilla("loot_table/blocks/icicle")
    loot["random_sequence"] = FB + "blocks/everfrost_icicle"
    write(f"{RES}/data/frostbound/loot_table/blocks/everfrost_icicle.json", loot)


MOBS = {"ice_blaze": "Ice Blaze", "frost_ghast": "Frost Ghast", "cryo_slime": "Cryo-Slime", "ice_piglin": "Ice Piglin",
        "ice_piglin_brute": "Ice Piglin Brute", "zombified_ice_piglin": "Zombified Ice Piglin"}
VOICES = {"ice_blaze": ("chimes", "cracks", "shatters"), "frost_ghast": ("weeps", "wails", "dies"), "cryo_slime": ("clinks", "cracks", "shatters"),
          "ice_piglin": ("snorts", "hurts", "dies"), "ice_piglin_brute": ("snorts", "hurts", "dies"), "zombified_ice_piglin": ("grunts", "hurts", "dies")}


def loot():
    """Vanilla's drops under the new names, so brewing, trading and frog lights go on working."""
    for old, new in COLD_MOBS.items():
        old, new = old.split(":")[1], new.split(":")[1]
        if new not in MOBS:
            continue
        table = swap(vanilla("loot_table/entities/" + old))
        table["random_sequence"] = FB + "entities/" + new
        if new == "frost_ghast":
            table["pools"].append({"rolls": 1, "entries": [{"type": "minecraft:item", "name": FB + "frost_charge", "modifier": [
                {"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 0, "max": 2}},
                {"type": "minecraft:enchanted_count_increase", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}, "enchantment": "minecraft:looting"}]}]})
        if new == "ice_blaze":                                     # what the Eye of the Solstice is made with
            table["pools"].append({"rolls": 1, "entries": [{"type": "minecraft:item", "name": FB + "ice_blaze_powder", "modifier": [
                {"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 0, "max": 2}},
                {"type": "minecraft:enchanted_count_increase", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}, "enchantment": "minecraft:looting"}]}]})
        write(f"{RES}/data/frostbound/loot_table/entities/{new}.json", table)


def barter():
    """About every fourth ingot buys something for the winter on top of vanilla's goods."""
    def goods(name, weight, *modifiers):
        return {"type": "minecraft:item", "name": name, "weight": weight, **({"modifier": list(modifiers)} if modifiers else {})}

    def count(lo, hi):
        return {"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}

    cold = {"type": "minecraft:set_potion", "id": FB + "frost_resistance"}
    write(f"{RES}/data/frostbound/loot_table/gameplay/winter_barter.json", {"type": "minecraft:barter", "random_sequence": FB + "gameplay/winter_barter", "pools": [{
        "rolls": 1, "entries": [
            {"type": "minecraft:empty", "weight": 150},
            goods("minecraft:potion", 9, cold), goods("minecraft:splash_potion", 5, cold), goods(FB + "hot_cocoa_mug", 8),
            goods("minecraft:glowstone_dust", 14, count(3, 8)),
            goods("minecraft:book", 6, {"type": "minecraft:enchant_randomly", "options": FB + "snowshoes"}),
            goods(FB + "raw_aurora_star", 2)]}]})
    write(f"{RES}/data/frostbound/loot_modifiers/winter_barter.json", {"type": "neoforge:add_table", "table": FB + "gameplay/winter_barter",
          "condition": {"type": "neoforge:loot_table_id", "loot_table_id": "minecraft:gameplay/piglin_bartering"}})


def snowshoes():
    """Soul Speed's rules on snow and ice: the book form of the snowshoes (spec section 7)."""
    text = json.dumps(vanilla("enchantment/soul_speed")).replace("#minecraft:soul_speed_blocks", "#frostbound:snowshoe_surfaces")
    text = text.replace("minecraft:enchantment.soul_speed", "frostbound:enchantment.snowshoes").replace("minecraft:particle.soul_escape", "minecraft:block.snow.step")
    d = json.loads(text.replace('"minecraft:soul"', '"minecraft:snowflake"'))
    d["description"] = {"translate": "enchantment.frostbound.snowshoes"}
    d["exclusive_set"] = "minecraft:soul_speed"
    write(f"{RES}/data/frostbound/enchantment/snowshoes.json", d)


def advancements():
    """Those that ask for a mob the frozen Nether no longer has."""
    for name in ("nether/uneasy_alliance", "nether/return_to_sender", "nether/distract_piglin", "adventure/spyglass_at_ghast", "adventure/kill_all_mobs", "adventure/kill_a_mob"):
        write(f"{RES}/data/minecraft/advancement/{name}.json", swap(vanilla("advancement/" + name)))


def eggs():
    for old, new in COLD_MOBS.items():
        if new.split(":")[1] in MOBS:
            name = new.split(":")[1] + "_spawn_egg"
            write(f"{RES}/assets/frostbound/items/{name}.json", {"model": {"type": "minecraft:model", "model": f"frostbound:item/{name}"}})
            write(f"{RES}/assets/frostbound/models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"frostbound:item/{name}"}})
    write(f"{RES}/assets/frostbound/items/frost_charge.json", {"model": {"type": "minecraft:model", "model": "frostbound:item/frost_charge"}})
    write(f"{RES}/assets/frostbound/models/item/frost_charge.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "frostbound:item/frost_charge"}})


def fragments():
    lang = {"block.frostbound.everfrost_icicle": "Everfrost Icicle", "item.frostbound.frost_charge": "Frost Charge",
            "entity.frostbound.flash_bolt": "Flash Bolt", "entity.frostbound.sleet_charge": "Sleet Charge",
            "effect.frostbound.flash_freeze": "Flash Freeze", "enchantment.frostbound.snowshoes": "Snowshoes",
            "subtitles.frostbound.entity.ice_blaze.shoot": "Ice Blaze shoots", "subtitles.frostbound.entity.player.flash_freeze": "Someone freezes solid"}
    for mob, name in MOBS.items():
        lang["entity.frostbound." + mob] = name
        lang[f"item.frostbound.{mob}_spawn_egg"] = name + " Spawn Egg"
        lang.update({f"subtitles.frostbound.entity.{mob}.{kind}": f"{name} {verb}" for kind, verb in zip(("ambient", "hurt", "death"), VOICES[mob]) if verb})
    write(f"{ROOT}/tools/assets/lang/nether.json", lang)
    write(f"{RES}/data/neoforge/data_maps/entity_type/parrot_imitations.json", {"values": {
        FB + new.split(":")[1]: {"sound": "minecraft:entity.parrot.imitate." + old.split(":")[1]} for old, new in COLD_MOBS.items()
        if new.split(":")[1] in MOBS and "zombified" not in new}})
    nether = "minecraft:"
    write(f"{ROOT}/tools/assets/tags/nether.json", {
        "minecraft:mineable/pickaxe": [FB + "everfrost_icicle"],
        "entity_type|frostbound:chilling_touch": [FB + m for m in ("ice_piglin", "ice_piglin_brute", "zombified_ice_piglin", "cryo_slime")],
        "entity_type|minecraft:immune_to_freezing": [FB + m for m in MOBS],
        "entity_type|minecraft:powder_snow_walkable_mobs": [FB + m for m in ("ice_piglin", "ice_piglin_brute", "zombified_ice_piglin")],
        "entity_type|minecraft:fall_damage_immune": [FB + m for m in ("ice_blaze", "frost_ghast", "cryo_slime")],
        "entity_type|minecraft:zombies": [FB + "zombified_ice_piglin"],
        "entity_type|minecraft:non_controlling_rider": [FB + "cryo_slime"],
        "entity_type|minecraft:frog_food": [FB + "cryo_slime"],
        "entity_type|minecraft:redirectable_projectile": [FB + "sleet_charge"],
        "entity_type|minecraft:impact_projectiles": [FB + "sleet_charge", FB + "flash_bolt"],
        "enchantment|minecraft:tooltip_order": [FB + "snowshoes"],
        "enchantment|minecraft:treasure": [FB + "snowshoes"],
        "frostbound:frosts_over": [nether + b for b in ("netherrack", "crimson_nylium", "warped_nylium", "soul_sand", "soul_soil", "basalt", "smooth_basalt",
                                                        "blackstone", "gravel", "nether_quartz_ore", "nether_gold_ore", "nether_wart_block", "warped_wart_block")],
        "frostbound:frost_dusted_masonry": [nether + b for b in (
            "nether_bricks", "nether_brick_stairs", "nether_brick_slab", "polished_blackstone", "polished_blackstone_bricks", "cracked_polished_blackstone_bricks",
            "chiseled_polished_blackstone", "polished_blackstone_brick_stairs", "polished_blackstone_brick_slab", "blackstone_stairs", "blackstone_slab",
            "gilded_blackstone", "polished_basalt", "gold_block")],
    })


if __name__ == "__main__":
    frozen.main()
    art.save()
    biomes()
    dimension()
    fortress()
    loot()
    barter()
    snowshoes()
    advancements()
    eggs()
    frost_pass()
    everfrost()
    fragments()
