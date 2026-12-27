"""Generate everything the mob module needs on disk. Run with python -I; then run tools/assets/gen_assets.py.

  rigs      geckolib models, animations, textures and glow masks for all creatures and the sled
  items     textures, models and item definitions, spawn eggs, block models, projectiles, the Chilled icon
  data      entity and block loot, recipes, biome modifiers, lichen patches, villager fear distances
  arena     the barrier box used by MobGameTests
  fragments tools/assets/lang/mobs.json and tools/assets/tags/mobs.json
"""
import gzip
import json
import os
import struct
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path[:0] = [HERE, os.path.join(HERE, '..', 'textures')]
import art  # noqa: E402
import surfaces  # noqa: E402
from PIL import Image  # noqa: E402
from preview import rigs  # noqa: E402

ROOT = os.path.abspath(os.path.join(HERE, '..', '..'))
RES = os.path.join(ROOT, 'src', 'main', 'resources')
ASSETS = os.path.join(RES, 'assets', 'frostbound').replace('\\', '/')
DATA = os.path.join(RES, 'data').replace('\\', '/')
FB = 'frostbound:'


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf8', newline='\n') as f:
        json.dump(obj, f, indent=2)
        f.write('\n')


def png(img, *path):
    out = '/'.join((ASSETS, 'textures') + path) + '.png'
    os.makedirs(os.path.dirname(out), exist_ok=True)
    img.save(out)


# --------------------------------------------------------------------------------------------------------------- items
def model(name):
    return {'type': 'minecraft:model', 'model': FB + 'item/' + name}


def flat(name, img, parent='minecraft:item/generated'):
    png(surfaces.calm(img, name), 'item', name)
    write(f'{ASSETS}/models/item/{name}.json', {'parent': parent, 'textures': {'layer0': FB + 'item/' + name}})


def simple(name, img, parent='minecraft:item/generated'):
    flat(name, img, parent)
    write(f'{ASSETS}/items/{name}.json', {'model': model(name)})


def bow():
    name = 'crystalline_bow'
    flat(name, art.crystalline_bow(), 'minecraft:item/bow')
    for i in range(3):
        flat(f'{name}_pulling_{i}', art.crystalline_bow(i), FB + 'item/' + name)
    write(f'{ASSETS}/items/{name}.json', {'model': {
        'type': 'minecraft:condition', 'property': 'minecraft:using_item', 'on_false': model(name),
        'on_true': {'type': 'minecraft:range_dispatch', 'property': 'minecraft:use_duration', 'scale': 0.05,
                    'entries': [{'threshold': 0.65, 'model': model(name + '_pulling_1')}, {'threshold': 0.9, 'model': model(name + '_pulling_2')}],
                    'fallback': model(name + '_pulling_0')}}})


def crossbow():
    name = 'frost_repeater'
    flat(name, art.frost_repeater(), 'minecraft:item/crossbow')
    for stage in ('pulling_0', 'pulling_1', 'pulling_2', 'arrow', 'firework'):
        flat(f'{name}_{stage}', art.frost_repeater(stage), FB + 'item/' + name)
    write(f'{ASSETS}/items/{name}.json', {'model': {
        'type': 'minecraft:select', 'property': 'minecraft:charge_type',
        'cases': [{'when': 'arrow', 'model': model(name + '_arrow')}, {'when': 'rocket', 'model': model(name + '_firework')}],
        'fallback': {'type': 'minecraft:condition', 'property': 'minecraft:using_item', 'on_false': model(name),
                     'on_true': {'type': 'minecraft:range_dispatch', 'property': 'minecraft:crossbow/pull',
                                 'entries': [{'threshold': 0.58, 'model': model(name + '_pulling_1')},
                                             {'threshold': 1.0, 'model': model(name + '_pulling_2')}],
                                 'fallback': model(name + '_pulling_0')}}}})


def items():
    simple('icicle_blade', art.icicle_blade(), 'minecraft:item/handheld')
    simple('rimed_cutlass', art.rimed_cutlass(), 'minecraft:item/handheld')
    simple('glacial_cutlass', art.glacial_cutlass(), 'minecraft:item/handheld')
    bow()
    crossbow()
    for name in ('snowball_grenade', 'festive_scarf', 'clockwork_heart', 'clockwork_heart_blueprint'):
        simple(name, getattr(art, name)())
    simple('sled', art.sled_item())
    for mob, spec in art.EGGS.items():
        simple(mob + '_spawn_egg', art.egg(mob, *spec))
    png(art.frost_arrow(), 'entity', 'projectiles', 'frost_arrow')
    png(art.frost_bolt(), 'entity', 'projectiles', 'frost_bolt')
    png(art.chilled_icon(), 'mob_effect', 'chilled')
    for stage in range(3):
        png(art.snow_splat(stage), 'entity', 'player', f'snow_splat_{stage}')


# -------------------------------------------------------------------------------------------------------------- blocks
def box(a, b, tex, uv=None):
    faces = {}
    for side in ('north', 'east', 'south', 'west', 'up', 'down'):
        w = b[2] - a[2] if side in ('east', 'west') else b[0] - a[0]
        h = b[2] - a[2] if side in ('up', 'down') else b[1] - a[1]
        faces[side] = {'uv': uv or [0, 0, min(16, w), min(16, h)], 'texture': tex}
    return {'from': list(a), 'to': list(b), 'faces': faces}


def blocks():
    for part in ('side', 'front', 'top', 'bottom'):
        png(getattr(art, 'pumpkin_' + part)(), 'block', 'holiday_pumpkin_' + part)
    png(art.hat_cloth(True), 'block', 'holiday_hat_red')
    png(art.hat_cloth(False), 'block', 'holiday_hat_trim')
    cube = box((0, 0, 0), (16, 16, 16), '#side')
    for side, face in cube['faces'].items():
        face['cullface'] = side
    cube['faces']['north']['texture'], cube['faces']['up']['texture'], cube['faces']['down']['texture'] = '#front', '#top', '#bottom'
    pumpkin = {'parent': 'minecraft:block/block',
               'textures': {k: FB + 'block/' + v for k, v in {
                   'side': 'holiday_pumpkin_side', 'front': 'holiday_pumpkin_front', 'top': 'holiday_pumpkin_top',
                   'bottom': 'holiday_pumpkin_bottom', 'red': 'holiday_hat_red', 'trim': 'holiday_hat_trim',
                   'particle': 'holiday_pumpkin_side'}.items()},
               'elements': [cube, box((3, 16, 3), (13, 18, 13), '#trim'), box((4, 18, 4), (12, 22, 12), '#red'),
                            box((6, 22, 5), (12, 25, 11), '#red'), box((9, 23, 6), (14, 26, 10), '#red'),
                            box((13, 20, 6.5), (16, 23, 9.5), '#trim')]}
    write(f'{ASSETS}/models/block/carved_holiday_pumpkin.json', pumpkin)
    ref = FB + 'block/carved_holiday_pumpkin'
    write(f'{ASSETS}/blockstates/carved_holiday_pumpkin.json', {'variants': {
        'facing=north': {'model': ref}, 'facing=east': {'model': ref, 'y': 90},
        'facing=south': {'model': ref, 'y': 180}, 'facing=west': {'model': ref, 'y': 270}}})
    write(f'{ASSETS}/items/carved_holiday_pumpkin.json', {'model': {'type': 'minecraft:model', 'model': ref}})
    for name, img in (('frost_shards', art.frost_shards()), ('snow_lichen', art.snow_lichen())):
        png(img, 'block', name)
        write(f'{ASSETS}/models/block/{name}.json', {'parent': 'minecraft:block/cross', 'textures': {'cross': FB + 'block/' + name}})
        write(f'{ASSETS}/blockstates/{name}.json', {'variants': {'': {'model': FB + 'block/' + name}}})
    write(f'{ASSETS}/models/item/snow_lichen.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': FB + 'block/snow_lichen'}})
    write(f'{ASSETS}/items/snow_lichen.json', {'model': model('snow_lichen')})
    write(f'{ASSETS}/models/block/reindeer_glow.json', {'textures': {'particle': 'minecraft:item/glowstone_dust'}})
    write(f'{ASSETS}/blockstates/reindeer_glow.json', {'variants': {'': {'model': FB + 'block/reindeer_glow'}}})


# ---------------------------------------------------------------------------------------------------------------- loot
def uniform(lo, hi):
    return {'type': 'minecraft:uniform', 'min': lo, 'max': hi}


def drop(item, lo, hi, looting=1, player=False, chance=None):
    """One pool. With `chance`, a rare drop that needs a player's hand and gets likelier with Looting."""
    pool = {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': item if ':' in item else FB + item}]}
    mods = []
    if (lo, hi) != (1, 1):
        mods.append({'type': 'minecraft:set_count', 'count': uniform(lo, hi)})
    if chance is None and looting:
        mods.append({'type': 'minecraft:enchanted_count_increase', 'count': uniform(0, looting), 'enchantment': 'minecraft:looting'})
    if mods:
        pool['entries'][0]['modifier'] = mods
    conditions = []
    if player or chance is not None:
        conditions.append({'type': 'minecraft:killed_by_player'})
    if chance is not None:
        conditions.append({'type': 'minecraft:random_chance_with_enchanted_bonus', 'enchantment': 'minecraft:looting',
                           'unenchanted_chance': chance,
                           'enchanted_chance': {'type': 'minecraft:linear', 'base': chance * 1.4, 'per_level_above_first': chance * 0.4}})
    if conditions:
        pool['condition'] = conditions[0] if len(conditions) == 1 else {'type': 'minecraft:all_of', 'terms': conditions}
    return pool


LOOT = {
    'reindeer': [drop('minecraft:leather', 1, 2)],
    'festive_llama': [drop('minecraft:leather', 0, 2), drop('minecraft:red_wool', 0, 1, 0)],
    'festive_snow_golem': [drop('minecraft:snowball', 3, 12, 0), drop('minecraft:coal', 0, 2, 0)],
    'nutcracker_golem': [drop('clockwork_scrap', 2, 5, 0), drop('minecraft:gold_nugget', 3, 9, 0)],
    'ice_walker': [drop('minecraft:rotten_flesh', 0, 1), drop('minecraft:ice', 0, 1), drop('ice_solstice_shard', 1, 1, chance=0.06)],
    'ice_archer': [drop('minecraft:arrow', 0, 2), drop('minecraft:bone', 0, 2), drop('ice_solstice_shard', 1, 1, chance=0.06)],
    'frost_wraith': [drop('minecraft:snowball', 1, 3), drop('minecraft:phantom_membrane', 0, 1, player=True),
                     drop('ice_solstice_shard', 1, 1, chance=0.25)],
    'snowball_goblin': [drop('minecraft:snowball', 1, 4), drop('gingerbread_cookie', 0, 2), drop('peppermint_bark', 0, 1),
                        drop('snowball_grenade', 1, 2, chance=0.2), drop('festive_fair_token', 1, 1, chance=0.06)],
    'goblin_foreman': [drop('confectioners_brass_wrench', 1, 1, 0), drop('golden_truffle', 1, 2, 0), drop('minecraft:gold_nugget', 4, 12), drop('snowball_grenade', 2, 5, 0), drop('festive_fair_token', 2, 4, 0)],
    'glacial_foreman': [drop('golden_confectioner_key', 1, 1, 0), drop('minecraft:blue_ice', 1, 3), drop('minecraft:diamond', 1, 3, 0), drop('raw_aurora_star', 1, 2, 0), drop('cocoa_ingot', 3, 7, 0)],
    'frost_pillager': [drop('minecraft:arrow', 0, 3), drop('minecraft:iron_nugget', 0, 4), drop('minecraft:emerald', 0, 1, player=True)],
    'frost_brute': [drop('minecraft:packed_ice', 1, 3), drop('minecraft:iron_ingot', 0, 2), drop('raw_aurora_star', 1, 1, chance=0.15)],
    'rimehorn': [drop('minecraft:beef', 2, 5), drop('minecraft:leather', 1, 4), drop('minecraft:blue_ice', 1, 2), drop('raw_aurora_star', 1, 1, chance=0.25)],
    'lobber': [drop('minecraft:packed_ice', 1, 4), drop('minecraft:rotten_flesh', 0, 2), drop('ice_solstice_shard', 1, 1, chance=0.12)],
    'frost_corsair': [drop('minecraft:gold_nugget', 1, 5), drop('minecraft:string', 0, 2), drop('ice_solstice_shard', 1, 1, chance=0.1), drop('minecraft:emerald', 1, 1, chance=0.05)],
    'frost_pirate_captain': [drop('glacial_cutlass', 1, 1, 0), drop('captain_tricorn', 1, 1, 0), drop('music_disc_eight_bells_under_ice', 1, 1, 0), drop('raw_aurora_star', 2, 4, 0), drop('minecraft:diamond', 2, 5, 0), drop('minecraft:gold_ingot', 6, 14, 0),
                             drop('ice_solstice_shard', 3, 6, 0), drop('sea_pearl_core', 1, 2, 0)],
    'buried_one': [drop('aurora_dust', 1, 2, chance=0.35), drop('minecraft:bone', 0, 1)],
    'undead_iceman': [drop('minecraft:rotten_flesh', 0, 2), drop('minecraft:bone', 0, 1), drop('minecraft:iron_ingot', 1, 1, chance=0.04)],
    'undead_ice_archer': [drop('minecraft:arrow', 0, 2), drop('minecraft:bone', 0, 2)],
    'frost_king': [drop('ice_solstice_shard', 6, 12, 0), drop('ruby_solstice_shard', 4, 8, 0), drop('emerald_solstice_shard', 4, 8, 0),
                   drop('gold_solstice_shard', 4, 8, 0), drop('raw_aurora_star', 4, 8, 0), drop('clockwork_heart', 1, 2, 0),
                   drop('minecraft:diamond', 4, 8, 0), drop('gold_gift_block', 2, 3, 0)],
    'workshop_elf': [drop('gingerbread_cookie', 0, 2, 0)],
    'labyrinth_warden': [drop('vault_key', 1, 1, 0), drop('minecraft:iron_ingot', 2, 5), drop('raw_aurora_star', 1, 2, 0), drop('ice_solstice_shard', 1, 3)],
    'gilded_warden': [drop('minecraft:gold_ingot', 6, 14), drop('gilded_relic', 1, 1, chance=0.5), drop('minecraft:diamond', 1, 3), drop('raw_aurora_star', 1, 2, 0)],
    'fallen_arch_deacon': [drop('arch_deacons_bell_staff', 1, 1, 0), drop('cursed_mitre', 1, 1, 0), drop('music_disc_the_keeper_of_the_seal', 1, 1, 0), drop('raw_aurora_star', 3, 5, 0), drop('gilded_relic', 1, 2, 0),
                           drop('ice_solstice_shard', 4, 8, 0), drop('gold_solstice_shard', 3, 6, 0), drop('minecraft:diamond', 2, 5, 0), drop('minecraft:gold_ingot', 5, 12, 0)],
    'weeping_frost_statue': [drop('minecraft:packed_ice', 0, 2), drop('ice_solstice_shard', 0, 1), drop('minecraft:ghast_tear', 1, 1, chance=0.08)],
    'tin_sentry': [drop('minecraft:iron_nugget', 2, 6), drop('clockwork_scrap', 0, 1)],
    'gift_mimic': [drop('minecraft:paper', 1, 3), drop('minecraft:packed_ice', 0, 2), drop('golden_ribbon_block', 1, 1, chance=0.25), drop('ice_solstice_shard', 1, 1, chance=0.2)],
    'raccoon': [drop('minecraft:sugar', 0, 1)],
    'rime_weaver': [drop('minecraft:string', 0, 2), drop('minecraft:ice', 0, 1), drop('minecraft:spider_eye', 0, 1, player=True), drop('ice_solstice_shard', 1, 1, chance=0.06)],
    'tallow_mimic': [drop('enchanted_beeswax', 1, 4), drop('minecraft:honeycomb', 0, 3), drop('minecraft:candle', 1, 3), drop('stormproof_wax_lantern', 1, 1, chance=0.15)],
}


def loot():
    for mob, pools in LOOT.items():
        write(f'{DATA}/frostbound/loot_table/entities/{mob}.json',
              {'type': 'minecraft:entity', 'pools': pools, 'random_sequence': FB + 'entities/' + mob})
    entry = {'type': 'minecraft:item', 'name': FB + 'carved_holiday_pumpkin'}
    write(f'{DATA}/frostbound/loot_table/blocks/carved_holiday_pumpkin.json', {
        'type': 'minecraft:block', 'pools': [{'condition': {'type': 'minecraft:survives_explosion'}, 'entries': [entry], 'rolls': 1}],
        'random_sequence': FB + 'blocks/carved_holiday_pumpkin'})
    write(f'{DATA}/frostbound/loot_table/blocks/snow_lichen.json', {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': FB + 'snow_lichen',
                                            'modifier': [{'type': 'minecraft:set_count', 'count': uniform(1, 2)}]}]}],
        'random_sequence': FB + 'blocks/snow_lichen'})


def pranks():
    """What a goblin has in its pockets when it is caught at a prank, and what its snowball does to a head: the same on every difficulty."""
    def entry(item, weight, lo=1, hi=1):
        e = {'type': 'minecraft:item', 'name': item if ':' in item else FB + item, 'weight': weight}
        return e if hi == 1 else {**e, 'modifier': [{'type': 'minecraft:set_count', 'count': uniform(lo, hi)}]}

    write(f'{DATA}/frostbound/loot_table/gameplay/goblin_caught.json', {'type': 'minecraft:gift', 'random_sequence': FB + 'gameplay/goblin_caught', 'pools': [
        {'rolls': 1, 'entries': [entry('minecraft:snowball', 1, 2, 5)]},
        {'rolls': 1, 'entries': [                                # half the time only snow; else something that was not its own, and rarely something worth the chase
            {'type': 'minecraft:empty', 'weight': 48}, entry('gingerbread_cookie', 8, 1, 2), entry('peppermint_bark', 6), entry('small_red_lollipop', 5), entry('clockwork_scrap', 6), entry('minecraft:gold_nugget', 7, 1, 3),
            entry('minecraft:feather', 3), entry('minecraft:string', 3), entry('minecraft:spyglass', 1), entry('sparkler', 4), entry('snowball_grenade', 5), entry('festive_fair_token', 3), entry('red_pom_pom_beanie', 1)]}]})
    write(f'{DATA}/frostbound/damage_type/snowball_to_the_head.json', {'message_id': 'thrown', 'scaling': 'never', 'exhaustion': 0.0})


# ------------------------------------------------------------------------------------------------------------- recipes
def shaped(name, pattern, key, count=1, category='equipment'):
    result = {'id': FB + name, **({'count': count} if count > 1 else {})}
    write(f'{DATA}/frostbound/recipe/{name}.json',
          {'type': 'minecraft:crafting_shaped', 'category': category, 'key': key, 'pattern': pattern, 'result': result})


def recipes():
    ice, stick, string = FB + 'ice_solstice_shard', 'minecraft:stick', 'minecraft:string'
    shaped('icicle_blade', ['I', 'I', '#'], {'I': ice, '#': 'minecraft:iron_ingot'})
    shaped('crystalline_bow', [' IS', '#BS', ' IS'], {'I': ice, 'S': string, 'B': 'minecraft:bow', '#': 'minecraft:packed_ice'})
    shaped('snowball_grenade', ['SSS', 'SGS', 'SSS'], {'S': 'minecraft:snowball', 'G': 'minecraft:gunpowder'}, 3)
    shaped('festive_scarf', ['RGR', '  R'], {'R': 'minecraft:red_wool', 'G': 'minecraft:green_wool'}, category='misc')
    shaped('sled', ['L  ', 'PPP', 'I I'], {'L': 'minecraft:lantern', 'P': '#minecraft:planks', 'I': 'minecraft:iron_ingot'}, category='misc')
    shaped('clockwork_heart', ['GCG', 'CBC', 'GCG'],
           {'G': 'minecraft:gold_ingot', 'C': FB + 'clockwork_scrap', 'B': FB + 'clockwork_heart_blueprint'}, category='misc')
    write(f'{DATA}/frostbound/recipe/carved_holiday_pumpkin.json', {
        'type': 'minecraft:crafting_shapeless', 'category': 'building',
        'ingredients': ['minecraft:carved_pumpkin', 'minecraft:torch', 'minecraft:red_wool', 'minecraft:snowball'],
        'result': {'id': FB + 'carved_holiday_pumpkin'}})


# --------------------------------------------------------------------------------------------------------------- world
def spawns(name, biomes, *entries):
    write(f'{DATA}/frostbound/neoforge/biome_modifier/{name}.json', {
        'type': 'neoforge:add_spawns', 'biomes': biomes,
        'spawners': [{'type': FB + mob, 'weight': weight,
                      'count': lo if lo == hi else {'type': 'minecraft:uniform', 'min_inclusive': lo, 'max_inclusive': hi}}
                     for mob, weight, lo, hi in entries]})


def world():
    spawns('reindeer_herds', [FB + 'gift_tundra', FB + 'frosted_pine_valley', FB + 'sleigh_bell_woods', FB + 'bellflower_ice_meadow'], ('reindeer', 36, 4, 8), ('festive_llama', 10, 2, 4))
    spawns('reindeer_strays', [FB + 'aurora_glacier', FB + 'midnight_astral_snowfield', FB + 'starlight_tinsel_canopy', FB + 'music_box_glade', FB + 'patchwork_downs',
                               'minecraft:snowy_plains', 'minecraft:snowy_taiga'], ('reindeer', 4, 2, 4))
    spawns('frost_legion', '#frostbound:legion_country', ('ice_walker', 200, 2, 4), ('ice_archer', 100, 1, 2), ('frost_wraith', 30, 1, 1))
    spawns('gift_mimics', [FB + 'gift_tundra', FB + 'frozen_toybox_valley', FB + 'frosted_pine_valley', FB + 'sleigh_bell_woods', FB + 'candy_cane_canyon', FB + 'patchwork_downs'], ('gift_mimic', 12, 1, 1))
    spawns('raccoons', FB + 'cotton_candy_orchard', ('raccoon', 26, 2, 4))
    spawns('rime_weavers', FB + 'cotton_candy_orchard', ('rime_weaver', 110, 1, 2))
    spawns('snowball_goblins', '#frostbound:goblin_haunts', ('snowball_goblin', 30, 1, 3))
    write(f'{DATA}/frostbound/worldgen/feature/snow_lichen.json', {'type': 'minecraft:simple_block', 'to_place': {'id': FB + 'snow_lichen'}})
    offset = {axis: {'type': 'minecraft:trapezoid', 'min': -r, 'max': r, 'plateau': 0} for axis, r in (('x', 6), ('y', 2), ('z', 6))}
    write(f'{DATA}/frostbound/worldgen/placed_feature/snow_lichen_patches.json', {
        'feature': FB + 'snow_lichen',
        'placement': [{'type': 'minecraft:rarity_filter', 'chance': 5}, {'type': 'minecraft:in_square'},
                      {'type': 'minecraft:heightmap', 'heightmap': 'WORLD_SURFACE_WG'}, {'type': 'minecraft:biome'},
                      {'type': 'minecraft:count', 'count': 14}, {'type': 'minecraft:offset', **offset},
                      {'type': 'minecraft:block_predicate_filter', 'predicate': {'type': 'minecraft:all_of', 'predicates': [
                          {'type': 'minecraft:matching_block_tag', 'tag': 'minecraft:air'},
                          {'type': 'minecraft:matching_block_tag', 'tag': FB + 'supports_frost_plants', 'offset': [0, -1, 0]}]}}]})
    write(f'{DATA}/frostbound/neoforge/biome_modifier/snow_lichen.json', {
        'type': 'neoforge:add_features', 'biomes': [FB + 'gift_tundra', FB + 'frosted_pine_valley', FB + 'aurora_glacier'],
        'features': FB + 'snow_lichen_patches', 'step': 'vegetal_decoration'})
    fear = dict(ice_walker=9, ice_archer=15, frost_wraith=12, snowball_goblin=6, frost_pillager=15, frost_brute=14, undead_iceman=8,
                undead_ice_archer=15, rimehorn=14, lobber=16, frost_corsair=12, frost_pirate_captain=16, goblin_foreman=8, glacial_foreman=14, labyrinth_warden=14, gilded_warden=14, tallow_mimic=6, gift_mimic=6, tin_sentry=8, rime_weaver=8, weeping_frost_statue=10, fallen_arch_deacon=20)
    write(f'{DATA}/neoforge/data_maps/entity_type/acceptable_villager_distances.json', {
        'values': {FB + mob: {'acceptable_villager_distance': float(d)} for mob, d in fear.items()}})


# ----------------------------------------------------------------------------------------------------------- fragments
MOBS = {
    'reindeer': 'Reindeer', 'festive_llama': 'Festive Llama', 'festive_snow_golem': 'Festive Snow Golem',
    'nutcracker_golem': 'Nutcracker Golem', 'ice_walker': 'Ice Walker', 'ice_archer': 'Ice Archer', 'frost_wraith': 'Frost Wraith',
    'snowball_goblin': 'Snowball Goblin', 'frost_pillager': 'Frost-Sworn Pillager', 'frost_brute': 'Frost Brute',
    'goblin_foreman': 'Goblin Foreman', 'glacial_foreman': 'Glacial Foreman',
    'rimehorn': 'Rimehorn', 'lobber': 'Lobber', 'buried_one': 'Buried One',
    'frost_corsair': 'Frost Corsair', 'frost_pirate_captain': 'Captain Frostbeard',
    'undead_iceman': 'Undead Ice Man', 'undead_ice_archer': 'Undead Ice Archer', 'labyrinth_warden': 'Labyrinth Warden',
    'gilded_warden': 'Gilded Frost Warden', 'tallow_mimic': 'Tallow Mimic', 'gift_mimic': 'Gift Mimic', 'runaway_parcel': 'Runaway Parcel', 'tin_sentry': 'Tin Sentry', 'raccoon': 'Raccoon', 'rime_weaver': 'Rime Weaver', 'fallen_arch_deacon': 'Fallen Arch-Deacon', 'weeping_frost_statue': 'Weeping Frost Statue'}
VOICE = {  # ambient, hurt, death
    'reindeer': ('Reindeer grunts', 'Reindeer hurts', 'Reindeer dies'), 'nutcracker_golem': ('Nutcracker ticks', 'Nutcracker cracks', 'Nutcracker winds down'),
    'ice_walker': ('Ice Walker groans', 'Ice Walker hurts', 'Ice Walker shatters'), 'ice_archer': ('Ice Archer rattles', 'Ice Archer hurts', 'Ice Archer shatters'),
    'frost_wraith': ('Frost Wraith whispers', 'Frost Wraith hurts', 'Frost Wraith fades'),
    'snowball_goblin': ('Snowball Goblin cackles', 'Snowball Goblin yelps', 'Snowball Goblin dies'),
    'frost_pillager': ('Frost-Sworn Pillager mutters', 'Frost-Sworn Pillager hurts', 'Frost-Sworn Pillager dies'),
    'frost_brute': ('Frost Brute rumbles', 'Frost Brute hurts', 'Frost Brute collapses'),
    'goblin_foreman': ('Goblin Foreman gives orders', 'Goblin Foreman yelps', 'Goblin Foreman clocks out'),
    'glacial_foreman': ('Glacial Foreman rumbles', 'Glacial Foreman hurts', 'Glacial Foreman breaks apart'),
    'rimehorn': ('Rimehorn snorts', 'Rimehorn hurts', 'Rimehorn collapses'), 'lobber': ('Lobber groans', 'Lobber hurts', 'Lobber shatters'),
    'frost_corsair': ('Frost Corsair mutters', 'Frost Corsair hurts', 'Frost Corsair goes down'),
    'frost_pirate_captain': ('Captain Frostbeard laughs', 'Captain Frostbeard is hit', 'Captain Frostbeard goes down with his ship'),
    'undead_iceman': ('Something thaws', 'Undead Ice Man hurts', 'Undead Ice Man dies'),
    'undead_ice_archer': ('Frozen bones creak', 'Undead Ice Archer hurts', 'Undead Ice Archer dies'),
    'labyrinth_warden': ('Labyrinth Warden breathes', 'Labyrinth Warden is hit', 'Labyrinth Warden falls'),
    'gilded_warden': ('Old armor settles', 'Gilded Warden is hit', 'Gilded Warden kneels down'), 'raccoon': ('Raccoon chitters', 'Raccoon hurts', 'Raccoon dies'), 'rime_weaver': ('Rime Weaver clicks', 'Rime Weaver hurts', 'Rime Weaver breaks apart'), 'gift_mimic': ('Paper rustles', 'Gift Mimic cracks', 'Gift Mimic falls to pieces'), 'tallow_mimic': ('Wax bubbles', 'Tallow Mimic squelches', 'Tallow Mimic melts'),
    'fallen_arch_deacon': ('Somebody chants alone', 'Arch-Deacon is hit', 'A last bell dies away'), 'weeping_frost_statue': ('Somebody weeps', 'Statue chips', 'Statue shatters')}
SET_PIECES = {
    'goblin_foreman.whistle': 'Whistle blows', 'glacial_foreman.armour': 'Blow glances off ice', 'glacial_foreman.bare': 'Ice armor bursts', 'glacial_foreman.freeze': 'Ice armor grows back',
    'reindeer.bells': 'Sleigh bells jingle', 'frost_wraith.shriek': 'Frost Wraith shrieks', 'frost_pillager.horn': 'War horn sounds',
    'frost_pillager.shoot': 'Frost Bolt fired', 'frost_brute.slam': 'Ground cracks', 'frost_brute.swing': 'Something heavy swings',
    'rimehorn.bellow': 'Rimehorn bellows', 'labyrinth_warden.roar': 'Labyrinth Warden roars', 'ice_chunk.shatter': 'Ice shatters', 'nutcracker_golem.wind': 'Clockwork winds',
    'sled.glide': 'Sled glides',
    'snowball_goblin.scoop': 'Snow is packed', 'snowball_goblin.laugh': 'Snowball Goblin laughs at someone', 'snowball_goblin.giggle': 'Giggling grows fainter',
    'snowball_goblin.gasp': 'Snowball Goblin gasps', 'packed_snowball.splat': 'Snowball meets head'}


def fragments():
    lang = {'entity.frostbound.' + k: v for k, v in MOBS.items()}
    lang.update({f'item.frostbound.{k}_spawn_egg': v + ' Spawn Egg' for k, v in MOBS.items()})
    lang.update({'entity.frostbound.' + k: v for k, v in {
        'frost_arrow': 'Freezing Arrow', 'frost_bolt': 'Frost Bolt', 'packed_snowball': 'Packed Snowball', 'ice_chunk': 'Ice Boulder', 'lobbed_ice': 'Lump of Ice',
        'snowball_grenade': 'Snowball Grenade', 'sled': 'Sled'}.items()})
    lang.update({'item.frostbound.' + k: v for k, v in {
        'icicle_blade': 'Icicle Blade', 'rimed_cutlass': 'Rimed Cutlass', 'glacial_cutlass': 'Glacial Cutlass',
        'glacial_cutlass.desc': 'Whoever fells somebody with it is at the next one before he knows', 'captain_tricorn': "Captain's Frost-Tricorn",
        'captain_tricorn.desc': 'The sea is no colder than the air, and boats and swimmers go faster', 'crystalline_bow': 'Crystalline Bow', 'frost_repeater': 'Frost Repeater',
        'snowball_grenade': 'Snowball Grenade', 'festive_scarf': 'Festive Scarf',
        'festive_scarf.desc': 'Tie it around a Snow Golem',
        'clockwork_heart': 'Clockwork Heart', 'clockwork_heart.desc': 'Set it into an iron body with a holiday pumpkin head',
        'clockwork_heart_blueprint': 'Clockwork Heart Blueprint', 'clockwork_heart_blueprint.desc': 'Santa\'s own drawing. Crafting never uses it up',
        'sled': 'Sled'}.items()})
    lang['entity.frostbound.frost_pirate_captain.title'] = 'Captain Frostbeard, Spectral Scourge'
    lang.update({'block.frostbound.carved_holiday_pumpkin': 'Carved Holiday Pumpkin', 'block.frostbound.snow_lichen': 'Snow Lichen',
                 'block.frostbound.frost_shards': 'Frost Shards', 'block.frostbound.reindeer_glow': 'Reindeer Glow',
                 'effect.frostbound.chilled': 'Chilled'})
    for mob, lines in VOICE.items():
        for kind, text in zip(('ambient', 'hurt', 'death'), lines):
            lang[f'subtitles.frostbound.entity.{mob}.{kind}'] = text
    lang.update({'subtitles.frostbound.entity.' + k: v for k, v in SET_PIECES.items()})
    lang.update({'subtitles.frostbound.event.raid.horn': 'A horn, far off', 'subtitles.frostbound.event.raid.drums': 'Drums in the snow'})
    write(f'{ROOT}/tools/assets/lang/mobs.json', lang)

    people = [FB + m for m in ('frost_king', 'permafrost_pylon', 'santa_claus', 'workshop_elf')]
    legion = [FB + m for m in ('ice_walker', 'ice_archer', 'frost_wraith', 'frost_pillager', 'frost_brute', 'glacial_foreman', 'rimehorn', 'lobber', 'frost_corsair', 'frost_pirate_captain', 'undead_iceman',
                               'undead_ice_archer', 'labyrinth_warden', 'weeping_frost_statue', 'fallen_arch_deacon')]
    everyone = [FB + m for m in MOBS] + people
    hats = [FB + h for h in ('red_pom_pom_beanie', 'santa_hat', 'fur_trapper_hat', 'elf_cap', 'woolen_ear_flap_hat')]
    write(f'{ROOT}/tools/assets/tags/mobs.json', {
        'minecraft:mineable/axe': [FB + 'carved_holiday_pumpkin'],
        'frostbound:mild_warmth_sources': [FB + 'carved_holiday_pumpkin'],
        'entity_type|frostbound:frost_legion': legion + [FB + 'frost_king'],
        'entity_type|frostbound:blizzard_spawns': [FB + 'ice_walker', FB + 'ice_archer', FB + 'frost_wraith'],
        'entity_type|minecraft:immune_to_freezing': everyone,
        'entity_type|minecraft:powder_snow_walkable_mobs': [m for m in everyone if m not in (FB + 'frost_brute', FB + 'glacial_foreman', FB + 'rimehorn', FB + 'lobber', FB + 'frost_king', FB + 'weeping_frost_statue', FB + 'fallen_arch_deacon')],
        'entity_type|minecraft:undead': [FB + m for m in ('ice_walker', 'ice_archer', 'frost_wraith', 'undead_iceman', 'undead_ice_archer', 'lobber', 'frost_corsair', 'frost_pirate_captain', 'labyrinth_warden', 'gilded_warden')],
        'entity_type|minecraft:can_equip_saddle': [FB + 'reindeer'],
        'entity_type|minecraft:fall_damage_immune': [FB + 'fallen_arch_deacon', FB + 'weeping_frost_statue', FB + 'frost_king', FB + 'santa_claus', FB + 'frost_wraith', FB + 'nutcracker_golem', FB + 'festive_snow_golem'],
        'entity_type|minecraft:arrows': [FB + 'frost_arrow', FB + 'frost_bolt', FB + 'candy_cane_arrow'],
        'entity_type|minecraft:impact_projectiles': [FB + 'packed_snowball', FB + 'snowball_grenade', FB + 'ice_chunk', FB + 'lobbed_ice', FB + 'solstice_star'],
        'item|frostbound:reindeer_food': [FB + 'snow_lichen', 'minecraft:carrot', 'minecraft:golden_carrot'],
        'item|frostbound:dresses_snow_golems': hats + [FB + 'festive_scarf'],
        'item|frostbound:repairs_ice_weapons': [FB + 'ice_solstice_shard'],
        'item|minecraft:swords': [FB + 'icicle_blade', FB + 'rimed_cutlass', FB + 'glacial_cutlass'],
        'item|minecraft:enchantable/bow': [FB + 'crystalline_bow', FB + 'gulch_longbow'],
        'item|minecraft:enchantable/crossbow': [FB + 'frost_repeater'],
        'item|minecraft:enchantable/durability': [FB + 'crystalline_bow', FB + 'frost_repeater', FB + 'gulch_longbow'],
        'worldgen/biome|frostbound:legion_country': ['#frostbound:is_frostbound', '#c:is_snowy', '#c:is_cold/overworld'],
        'worldgen/biome|frostbound:goblin_haunts': [FB + b for b in (
            'candy_cane_canyon', 'gingerbread_canyon', 'frosted_pine_valley', 'starlight_tinsel_canopy', 'frozen_toybox_valley',
            'sleigh_bell_woods', 'candlelit_waxwood', 'patchwork_downs')],
        'worldgen/biome|frostbound:goblin_country': ['#frostbound:goblin_haunts', FB + 'chocolate_river_valley', FB + 'marshmallow_snowdrifts'],
        'damage_type|minecraft:no_knockback': [FB + 'snowball_to_the_head']})


def arena():
    """Test structure test/arena: a 15x8x15 box of barriers over a snow floor, so tests cannot see each other's mobs."""
    def name(text):
        return struct.pack('>H', len(text)) + text.encode()

    def integer(key, value):
        return b'\x03' + name(key) + struct.pack('>i', value)

    def tag_list(key, tag, values):
        return b'\x09' + name(key) + struct.pack('>Bi', tag, len(values)) + b''.join(values)

    def vector(key, *v):
        return tag_list(key, 3, [struct.pack('>i', n) for n in v])

    w, h = 15, 8
    cells = [((x, y, z), 0 if y == 0 else 1) for x in range(w) for y in range(h) for z in range(w)
             if y in (0, h - 1) or x in (0, w - 1) or z in (0, w - 1)]
    palette = [b'\x08' + name('id') + name(b) + b'\0' for b in ('minecraft:snow_block', 'minecraft:barrier')]
    nbt = (b'\x0a\0\0' + integer('DataVersion', 5141) + vector('size', w, h, w) + tag_list('palette', 10, palette)
           + tag_list('blocks', 10, [vector('pos', *p) + integer('state', s) + b'\0' for p, s in cells])
           + tag_list('entities', 10, []) + b'\0')
    path = f'{DATA}/frostbound/structure/test/arena.nbt'
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'wb') as f:
        f.write(gzip.compress(nbt, compresslevel=9, mtime=0))


def main():
    for name, make in rigs(wild=False).items():
        make().bake().export(ASSETS)
    for coat, colour in ((1, 'red'), (2, 'blue'), (3, 'brown')):      # the elf's other coats are only textures
        png(Image.fromarray(rigs()['workshop_elf'](coat).bake().texture), 'entity', 'workshop_elf_' + colour)
    import presents
    for wrap in presents.WRAPS:                                       # the presents in all four papers; the plain name is the red one
        for make in presents.ALL:
            rig = make(wrap).bake()
            png(Image.fromarray(rig.texture), 'entity', f'{rig.name}_{wrap}')
            if rig.glow.any():
                png(Image.fromarray(rig.glow), 'entity', f'{rig.name}_{wrap}_glowmask')
    items()
    blocks()
    loot()
    pranks()
    recipes()
    world()
    fragments()
    arena()
    print('mob assets written')


if __name__ == '__main__':
    main()
