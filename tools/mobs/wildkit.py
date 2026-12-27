"""The creatures of the lands (tools/mobs/wild/<biome>.py): what a land's file says, and how it becomes files of the mod.

    python -X utf8 tools/mobs/wildkit.py <biome> [<biome> ...]     writes everything of these lands (no name: of all lands)
    python -X utf8 tools/mobs/wildkit.py --shared                  only the files all lands share: villagers' fear, tests, words, tags, sounds (then run tools/assets/gen_assets.py)

A land's file begins with `from wildkit import *` and has

LAND        its biome
CREATURES   id -> dict(
              name    'Cane Crane'
              rig     the function that makes it (see riglib.py); its Rig has the creature's id as its name and an animation misc.idle
              voice   {'ambient': ('Cane Crane honks', loan('entity.parrot.ambient', pitch=.6)), 'hurt': ..., 'death': ...}   what the subtitle says, and the sound
              sounds  {'gulp': ('Something gulps', loan('entity.generic.drink'))}                      more of them: Wild.sound("entity.cane_crane.gulp")
              loot    [drop('peppermint_bark', 0, 2), ...]                                            as in gen_mobs.py; chance=.05 is a rare drop
              egg     ('#f4e9e2', [('#c8414b', 6), ('#ffffff', 4)], ([16 rows of 16], {letter: colour}))   ground, spots, and what makes it recognizable
              spawns  (60, 1, 2)          monsters only: weight (an Ice Walker has 200, an archer 100, a Rime Weaver 110), least, most
              fear    8                   monsters only: how far villagers keep away from it, in blocks
              tags    ['minecraft:undead', 'frostbound:frost_legion'])                                 entity type tags besides those that all of them get
ITEMS       id -> dict(name='Crane Feather', picture=function that returns a 16x16 image, desc='optional second line', handheld=False)
WORDS       {'whatever.key': 'more English texts'}
TESTS       {'wild_candycane_crane': 400}      the names registered in the ...Trials class, and after how many ticks they have failed
SEEN        dict(id='one_leg', title='One Leg', text='Watch a Cane Crane pull its foot out of the syrup', icon='cherry_syrup_bucket')
            the advancement for having watched the scene: Advances.grant(List.of(player), "one_leg")
make()      optional: writes whatever else belongs to the land, with write(path, object) and png(image, folder, name)

Nothing here is shared between two lands. English only: the translations come at the very end.
"""
import glob
import importlib
import json
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
for place in (HERE, os.path.join(HERE, '..', 'textures')):
    if place not in sys.path:
        sys.path.insert(0, place)
import numpy as np  # noqa: E402
from PIL import Image  # noqa: E402

import riglib  # noqa: E402
from gen_mobs import ASSETS, DATA, FB, ROOT, drop, png, simple, spawns, uniform, write  # noqa: E402
from riglib import C, Rig, ramp  # noqa: E402

__all__ = ['np', 'Image', 'riglib', 'C', 'Rig', 'ramp', 'mix', 'drop', 'uniform', 'write', 'png', 'simple', 'loan', 'own', 'ASSETS', 'DATA', 'FB']


def mix(a, b, t):
    """riglib's, also for pixels read back out of a face: those are bytes, and bytes run over."""
    return riglib.mix(tuple(int(v) for v in C(a)), tuple(int(v) for v in C(b)), t)


def loan(event, volume=1.0, pitch=1.0):
    """A sound of the game at another pitch. The event must exist in the game's sounds.json."""
    return {'name': 'minecraft:' + event, 'type': 'event', 'pitch': pitch, 'volume': volume}


def own(file, volume=1.0, pitch=1.0):
    """A sound of ours: assets/frostbound/sounds/<file>.ogg, mono."""
    return {'name': FB + file, 'pitch': pitch, 'volume': volume}


def lands(names=()):
    folder = os.path.join(HERE, 'wild')
    if folder not in sys.path:
        sys.path.append(folder)
    sys.modules.setdefault('wildkit', sys.modules[__name__])
    return [importlib.import_module(n) for n in names or sorted(os.path.basename(p)[:-3] for p in glob.glob(os.path.join(folder, '*.py')))]


def pkg(land):
    """The short name of a land: that of its Java package."""
    for p in glob.glob(os.path.join(ROOT, 'src/main/java/dev/frostbound/wild/*/*Life.java')):
        with open(p, encoding='utf8') as f:
            if f'LAND = "{land}"' in f.read():
                return os.path.basename(os.path.dirname(p))
    raise SystemExit(f'no Life class for {land}')


def land_files(land):
    import art
    name, all_ = land.LAND, land.CREATURES
    for who, one in all_.items():
        rig = one['rig']()
        if rig.name != who:
            raise SystemExit(f'{name}: the rig of {who} calls itself {rig.name}')
        rig.bake().export(ASSETS)
        simple(who + '_spawn_egg', art.egg(who, *one['egg']))
        write(f'{DATA}/frostbound/loot_table/entities/{who}.json', {'type': 'minecraft:entity', 'pools': one.get('loot', []), 'random_sequence': FB + 'entities/' + who})
    for item, one in land.ITEMS.items():
        simple(item, one['picture'](), 'minecraft:item/handheld' if one.get('handheld') else 'minecraft:item/generated')
    monsters = [(who, *one['spawns']) for who, one in all_.items() if 'spawns' in one]
    if monsters:
        spawns('wild_' + name, FB + name, *monsters)
    trials(land)
    if land.TESTS:
        write(f'{DATA}/frostbound/test_environment/wild_{pkg(name)}.json', {'type': 'minecraft:all_of', 'definitions': []})
    seen = getattr(land, 'SEEN', None)
    for one in ([seen] if isinstance(seen, dict) else seen or []):
        icon = one['icon'] if ':' in one['icon'] else FB + one['icon']
        write(f"{DATA}/frostbound/advancement/story/{one['id']}.json", {
            'parent': FB + 'story/root', 'display': {'icon': {'id': icon}, 'title': {'translate': f"advancement.frostbound.{one['id']}"},
                                                    'description': {'translate': f"advancement.frostbound.{one['id']}.description"}},
            'criteria': {'done': {'trigger': 'minecraft:impossible'}}})
    if hasattr(land, 'make'):
        land.make()
    fragments(land)
    print(name, ':', ', '.join(all_) or 'nobody yet')


def trials(land):
    """The arenas stand eight blocks farther apart than the game puts them: animals look for each other, and must not find the ones of the test next door."""
    for test, ticks in land.TESTS.items():
        write(f'{DATA}/frostbound/test_instance/{test}.json', {'type': 'minecraft:function', 'environment': f'{FB}wild_{pkg(land.LAND)}', 'function': FB + test, 'structure': FB + 'test/arena',
                                                              'max_ticks': ticks, 'setup_ticks': 1, 'required': True, 'padding': 8})


def fragments(land):
    """Words, tags and sounds of one land: a file for each, which gen_assets.py puts together with all others."""
    name, lang, sounds, tags = land.LAND, dict(land.WORDS), {}, {}
    for who, one in land.CREATURES.items():
        lang[f'entity.frostbound.{who}'] = one['name']
        lang[f'item.frostbound.{who}_spawn_egg'] = one['name'] + ' Spawn Egg'
        for kind, (text, *files) in {**one['voice'], **one.get('sounds', {})}.items():
            key = f'entity.{who}.{kind}'
            lang['subtitles.frostbound.' + key] = text
            sounds[key] = {'subtitle': 'subtitles.frostbound.' + key, 'sounds': files}
        for tag in ['minecraft:immune_to_freezing', 'minecraft:powder_snow_walkable_mobs', *one.get('tags', [])]:
            tags.setdefault('entity_type|' + tag, []).append(FB + who)
    for item, one in land.ITEMS.items():
        lang[f'item.frostbound.{item}'] = one['name']
        if one.get('desc'):
            lang[f'item.frostbound.{item}.desc'] = one['desc']
        for tag in one.get('tags', []):
            tags.setdefault('item|' + tag, []).append(FB + item)
    seen = getattr(land, 'SEEN', None)
    for one in ([seen] if isinstance(seen, dict) else seen or []):
        lang[f"advancement.frostbound.{one['id']}"] = one['title']
        lang[f"advancement.frostbound.{one['id']}.description"] = one['text']
    for kind, what in (('lang', lang), ('sounds', sounds), ('tags', tags)):
        path = f'{ROOT}/tools/assets/{kind}/wild_{name}.json'
        if what:
            write(path, what)
        elif os.path.exists(path):
            os.remove(path)


def shared(all_lands):
    for land in all_lands:
        trials(land)
        fragments(land)
    path = f'{DATA}/neoforge/data_maps/entity_type/acceptable_villager_distances.json'
    with open(path, encoding='utf8') as f:
        fear = json.load(f)
    for land in all_lands:
        for who, one in land.CREATURES.items():
            if one.get('fear'):
                fear['values'][FB + who] = {'acceptable_villager_distance': float(one['fear'])}
    write(path, fear)


def main():
    names = [a for a in sys.argv[1:] if not a.startswith('--')]
    if '--shared' not in sys.argv:
        for land in lands(names):
            land_files(land)
    shared(lands())


if __name__ == '__main__':
    main()
