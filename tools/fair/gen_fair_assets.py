"""Generate the assets of the Holiday Fair. Run with python -I (Pillow)."""
import gzip
import json
import struct
import sys
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
sys.path.insert(0, str(HERE.parent / 'assets'))
from boxmodel import brick as box, used  # noqa: E402
sys.path.insert(0, str(HERE.parent / 'textures'))
import surfaces  # noqa: E402

ASSETS = ROOT / 'src/main/resources/assets/frostbound'
DATA = ROOT / 'src/main/resources/data/frostbound'
NAMES = {
    'aurora_slot_machine': 'Aurora Slot Machine',
    'gallery_bell': 'Gallery Bell',
    'snowball_target': 'Snowball Target',
    'high_striker': 'High Striker',
    'reindeer_plushie': 'Reindeer Plushie',
    'snowman_plushie': 'Snowman Plushie',
    'cocoa_cauldron': 'Community Cocoa Cauldron',
    'festive_snowman': 'Festive Snowman',
}


def write(folder, path, obj):
    file = folder / (path + '.json')
    file.parent.mkdir(parents=True, exist_ok=True)
    if 'elements' in obj:
        # One face per line keeps generated models diffable without expanding every UV component.
        header = json.dumps({k: v for k, v in obj.items() if k != 'elements'}, indent=2)[:-2]
        elements = []
        for part in obj['elements']:
            faces = ',\n'.join(f'        "{side}": {json.dumps(face)}' for side, face in part['faces'].items())
            elements.append('    {\n      "from": %s, "to": %s,\n      "faces": {\n%s\n      }\n    }'
                            % (part['from'], part['to'], faces))
        text = header + ',\n  "elements": [\n' + ',\n'.join(elements) + '\n  ]\n}'
    else:
        text = json.dumps(obj, indent=2)
    file.write_text(text + '\n', encoding='utf8', newline='\n')


def data():
    write(ROOT, 'tools/assets/lang/fair', {
        **{'block.frostbound.' + key: name for key, name in NAMES.items()},
        'fair.frostbound.busy': 'The reels are still spinning!',
        'fair.frostbound.wager': 'Insert an emerald, a diamond or a Festive Fair Token.',
        'fair.frostbound.jackpot': '[Fairground] %s HIT THE AURORA JACKPOT!',
        'fair.frostbound.score': 'Snowball Gallery   %1$s hits   %2$s s left',
        'fair.frostbound.striker': 'Hit it as hard as you can. A full swing out of a jump counts most.',
        'fair.frostbound.round_busy': 'A gallery round is already in progress.',
    })
    write(ROOT, 'tools/assets/tags/fair', {
        'minecraft:mineable/pickaxe': ['frostbound:cocoa_cauldron', 'frostbound:gallery_bell'],
        'minecraft:mineable/axe': ['frostbound:aurora_slot_machine', 'frostbound:snowball_target', 'frostbound:high_striker'],
        'minecraft:mineable/shovel': ['frostbound:festive_snowman'],
    })
    for name in NAMES:
        write(DATA, 'loot_table/blocks/' + name, {
            'type': 'minecraft:block',
            'pools': [{'condition': {'type': 'minecraft:survives_explosion'},
                       'entries': [item('frostbound:' + name)], 'rolls': 1}],
            'random_sequence': 'frostbound:blocks/' + name,
        })
    for prize, entries in {
        'bust': [item('minecraft:coal')],
        'small': [item('frostbound:hot_cocoa_mug', 1, 2), item('frostbound:gingerbread_cookie', 4, 8),
                  item('frostbound:peppermint_bark', 2, 4), item('minecraft:firework_rocket', 2, 4),
                  item('minecraft:snowball', 6, 12), item('frostbound:snowball_grenade', 1, 3), item('frostbound:mulled_cider', 1, 2),
                  item('frostbound:roast_goose', 1, 2)],
        'medium': [item('minecraft:iron_' + tool, enchant=True) for tool in ('axe', 'pickaxe', 'shovel', 'hoe')]
                  + [item('minecraft:emerald', 3, 6, weight=4), item('frostbound:winter_charm', weight=2),
                     item('minecraft:potion', potion='frostbound:frost_resistance', weight=2),
                     item('minecraft:splash_potion', potion='frostbound:long_frost_resistance')],
        # Rare festive armour: the winter outfit, enchanted, plus the odd diamond piece.
        'big': [item('frostbound:' + piece, enchant=True) for piece in
                ('fur_lined_parka', 'fur_lined_trousers', 'fur_lined_boots', 'santa_hat', 'fur_trapper_hat')]
               + [item('minecraft:diamond_chestplate'), item('minecraft:diamond_helmet'),
                  item('frostbound:gold_gift_block', weight=5), item('frostbound:raw_aurora_star', weight=2)],
        'jackpot': [item('frostbound:aurora_star_block')],
    }.items():
        write(DATA, 'loot_table/fair/slots_' + prize, {
            'type': 'minecraft:chest', 'pools': [{'rolls': 1, 'entries': entries}],
            'random_sequence': 'frostbound:fair/slots_' + prize,
        })

    def recipe(name, pattern, count=1, category='misc', **ingredients):
        write(DATA, 'recipe/' + name, {
            'type': 'minecraft:crafting_shaped', 'category': category, 'pattern': pattern,
            'key': {key: 'minecraft:' + value for key, value in ingredients.items()},
            'result': {'id': 'frostbound:' + name, 'count': count},
        })

    recipe('cocoa_cauldron', ['C C', 'CBC', 'CCC'], C='copper_ingot', B='cocoa_beans')
    recipe('gallery_bell', ['SRS', 'SGS', 'SIS'], category='redstone', S='stick', R='red_wool', G='gold_block', I='iron_nugget')
    recipe('high_striker', [' T ', 'SIS', 'SRS'], T='target', S='spruce_planks', I='iron_block', R='redstone')
    recipe('snowball_target', [' T ', 'SIS'], T='target', S='spruce_slab', I='iron_nugget')


def item(name, lo=None, hi=None, weight=1, enchant=False, potion=None):
    result = {'type': 'minecraft:item', 'name': name}
    if weight != 1:
        result['weight'] = weight
    modifiers = []
    if lo:
        modifiers.append({'type': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}})
    if enchant:
        modifiers.append({'type': 'minecraft:enchant_randomly'})
    if potion:
        modifiers.append({'type': 'minecraft:set_potion', 'id': potion})
    if modifiers:
        result['modifier'] = modifiers
    return result


def test_structure():
    """Seven-block test area with a stone floor, using the 26.4 palette format."""
    def name(text):
        return struct.pack('>H', len(text)) + text.encode()

    def integer(key, value):
        return b'\x03' + name(key) + struct.pack('>i', value)

    def tag_list(key, tag, values):
        return b'\x09' + name(key) + struct.pack('>Bi', tag, len(values)) + b''.join(values)

    def vector(key, x, y, z):
        return tag_list(key, 3, [struct.pack('>i', n) for n in (x, y, z)])

    blocks = [vector('pos', x, 0, z) + integer('state', 0) + b'\0' for x in range(7) for z in range(7)]
    nbt = (b'\x0a\0\0' + integer('DataVersion', 5141) + vector('size', 7, 5, 7)
           + tag_list('palette', 10, [b'\x08' + name('id') + name('minecraft:stone') + b'\0'])
           + tag_list('blocks', 10, blocks) + tag_list('entities', 10, []) + b'\0')
    file = DATA / 'structure/test/fair.nbt'
    file.parent.mkdir(parents=True, exist_ok=True)
    file.write_bytes(gzip.compress(nbt, compresslevel=9, mtime=0))


# The fair is built from what Minecraft already has: every plain material is a block's own texture, laid on the way vanilla does it.
MATERIALS = {
    'planks': 'minecraft:block/spruce_planks',
    'dark': 'minecraft:block/dark_oak_planks',
    'post': 'minecraft:block/stripped_spruce_log',
    'brass': 'frostbound:block/brass_block',
    'copper': 'minecraft:block/copper_block',
    'trim': 'minecraft:block/cut_copper',
    'iron': 'frostbound:block/worn_iron',
    'red': 'minecraft:block/red_wool',
    'green': 'minecraft:block/green_wool',
    'white': 'minecraft:block/white_wool',
    'brown': 'minecraft:block/brown_wool',
    'tan': 'minecraft:block/terracotta',
    'carrot': 'minecraft:block/orange_wool',
    'black': 'minecraft:block/black_wool',
    'coal': 'minecraft:block/coal_block',
    'snow': 'minecraft:block/snow',
    'candy': 'frostbound:block/candy_cane_block',
    'cocoa': 'frostbound:block/hot_cocoa_still',
    'target': 'minecraft:block/target_top',
    'cobble': 'minecraft:block/cobblestone',
    'lever': 'minecraft:block/lever',
    'marquee': 'frostbound:block/fair_marquee',
    'reel': 'frostbound:block/fair_reel',
}
MODELS = {}


def textures():
    """The two things vanilla has no block for: the row of lamps over the machine and the paper strips behind its window."""
    lamps = Image.new('RGB', (16, 16), '#3f2b17')
    for y, row in enumerate(('................', '.oOo..oOOo..oOo.', '.OWO..OWWO..OWO.', '.oOo..oOOo..oOo.', '................')):
        for x, c in enumerate(row):
            if c != '.':
                lamps.putpixel((x, y), {'o': (142, 91, 52), 'O': (203, 143, 88), 'W': (249, 217, 166)}[c])
    surfaces.finish(lamps, 'fair_marquee').save(ASSETS / 'textures/block/fair_marquee.png')
    reel = Image.new('RGB', (16, 16), '#231d18')
    shade = (92, 118, 138, 146, 148, 148, 143, 130, 104)
    for y in range(9):
        for x in range(12):
            if x % 4 != 3:
                n = shade[y] + ((x * 7 + y * 5) % 3 - 1) * 2
                reel.putpixel((x, y), (n, n - 3, n - 10))
    surfaces.finish(reel, 'fair_reel').save(ASSETS / 'textures/block/fair_reel.png')


def cabinet():
    """A spruce cabinet in brass edging: lamps on top, three paper reels behind the window, a coin tray and a lever on the side."""
    lever = {'north': [7, 6, 9, 16], 'south': [7, 6, 9, 16], 'east': [7, 6, 9, 16], 'west': [7, 6, 9, 16], 'up': [7, 6, 9, 8], 'down': [7, 6, 9, 8]}
    return [
        box('planks', 0, 1, 3, 16, 15, 16),
        box('brass', 0, 0, 1, 16, 1, 16),
        box('planks', 0, 1, 1, 16, 5, 3),
        box('brass', 0, 5, 0, 16, 6, 3),
        box('brass', 4, 2, 0, 12, 4, 1, north='black'),
        box('brass', 4, 1, 0, 12, 2, 1),
        box('candy', 0, 6, 1, 2, 15, 3),
        box('candy', 14, 6, 1, 16, 15, 3),
        box('reel', 2, 6, 2.7, 14, 11, 3, uv={'north': [0, 0, 11, 9]}),
        box('dark', 2, 11, 1, 14, 15, 3),
        box('marquee', 1, 11, 0, 15, 15, 1, uv={'north': [1, 0, 15, 4]}, south='dark', east='dark', west='dark', up='dark', down='dark'),
        box('brass', 0, 15, 0, 16, 16, 16),
        box('cobble', -1, 4, 5, 0, 8, 11),
        box('lever', -2, 5, 7, 0, 15, 9, uv=lever),
        box('red', -3, 13, 6, 0, 16, 10),
    ]


def gallery():
    """The bell of the shooting gallery in a small market stand."""
    bell = [box('planks', 1, 0, 4, 15, 2, 12), box('green', 0, 13, 4, 16, 14, 12), box('candy', 0, 14, 4, 16, 16, 12),
            box('post', 7, 11, 7, 9, 13, 9), box('brass', 6, 10, 6, 10, 11, 10),
            box('brass', 5, 5, 5, 11, 10, 11), box('brass', 4, 4, 4, 12, 5, 12), box('iron', 7, 3, 7, 9, 4, 9)]
    bell += [box('post', x, 2, 7, x + 2, 13, 9) for x in (1, 13)]
    MODELS['gallery_bell'] = bell
    face = [2, 2, 14, 14]
    base = [box('planks', 1, 0, 4, 15, 2, 12), box('iron', 0, 1, 7, 1, 3, 9), box('iron', 15, 1, 7, 16, 3, 9)]
    MODELS['snowball_target'] = base + [box('planks', 2, 2, 2, 14, 4, 14, up='target')]
    MODELS['snowball_target_raised'] = base + [
        box('iron', 7, 2, 7, 9, 4, 9),
        box('planks', 2, 4, 7, 14, 16, 9, uv={'north': face, 'south': face}, north='target', south='target')]


def striker():
    """A sprung pad on a boarded base, with the target to hit on top."""
    parts = [box('planks', 0, 0, 0, 16, 3, 16), box('brass', 1, 3, 1, 15, 4, 15), box('iron', 6, 4, 6, 10, 7, 10),
             box('dark', 2, 7, 2, 14, 10, 14, up='target')]
    parts += [box('iron', x, 4, z, x + 1, 7, z + 1) for x in (3, 12) for z in (3, 12)]
    return parts


def cauldron():
    """A cauldron of beaten copper on iron feet, brimming with cocoa and three marshmallows."""
    parts = [box('copper', 1, 2, 1, 15, 11, 15),
             box('trim', 0, 11, 0, 16, 14, 2), box('trim', 0, 11, 14, 16, 14, 16),
             box('trim', 0, 11, 2, 2, 14, 14), box('trim', 14, 11, 2, 16, 14, 14),
             box('cocoa', 2, 11, 2, 14, 13, 14)]
    parts += [box('white', x, 13, z, x + 2, 13.5, z + 2) for x, z in ((4, 5), (9, 4), (8, 10))]
    parts += [box('iron', x, 0, z, x + 3, 2, z + 3) for x in (1, 12) for z in (1, 12)]
    parts += [box('iron', x, 6, 6, x + 1, 9, 10) for x in (0, 15)]
    return parts


def reindeer():
    parts = [box('brown', 5, 1, 5, 11, 7, 12), box('brown', 4, 6, 4, 12, 12, 11),
             box('green', 4, 5, 4, 12, 6, 12), box('brass', 7, 4, 3, 9, 6, 4),
             box('tan', 6, 6, 3, 10, 9, 4), box('red', 7, 7, 2, 9, 9, 3)]
    for x in (4, 9):
        parts += [box('brown', x, 0, 3, x + 3, 3, 6), box('black', x, 0, 2, x + 3, 2, 3)]
    for x in (5, 10):
        parts += [box('coal', x, 9, 3.75, x + 1, 10, 4), box('post', x, 12, 7, x + 1, 15, 8)]
    for x in (2, 12):
        parts += [box('brown', x, 10, 6, x + 2, 11, 8), box('post', 3 if x == 2 else 11, 13, 7, 5 if x == 2 else 13, 14, 8)]
    parts += [box('post', x, 14, 7, x + 1, 16, 8) for x in (3, 12)]
    return parts


def snowman():
    parts = [
        box('snow', 2, 0, 2, 14, 9, 14), box('snow', 3, 9, 3, 13, 16, 13), box('snow', 4, 16, 4, 12, 23, 12),
        box('red', 3, 15, 2, 13, 17, 3), box('red', 3, 15, 13, 13, 17, 14), box('red', 2, 15, 2, 3, 17, 14), box('red', 13, 15, 2, 14, 17, 14),
        box('red', 4, 10, 2, 6, 15, 3), box('white', 4, 9, 2, 6, 10, 3),
        box('white', 3, 22, 3, 13, 24, 13), box('red', 4, 24, 4, 12, 26, 12), box('red', 5, 26, 5, 11, 28, 11), box('white', 7, 28, 7, 9, 30, 9),
        box('carrot', 7, 19, 1, 9, 20, 4),
    ]
    parts += [box('coal', x, 20, 3.75, x + 1, 21, 4) for x in (5, 10)]
    parts += [box('coal', x, y, 3.75, x + 1, y + 1, 4) for x, y in ((5, 18), (6, 17), (7, 17), (8, 17), (9, 17), (10, 18))]
    parts += [box('coal', 7, y, z - 0.25, 9, y + 1, z) for y, z in ((3, 2), (6, 2), (11, 3), (13, 3))]
    return parts


def models():
    MODELS['aurora_slot_machine'] = cabinet()
    gallery()
    MODELS['reindeer_plushie'] = reindeer()
    MODELS['snowman_plushie'] = [
        box('white', 4, 0, 4, 12, 6, 12), box('white', 5, 6, 5, 11, 11, 11),
        box('green', 4, 5, 4, 12, 7, 12), box('green', 5, 2, 3, 7, 6, 4),
        box('red', 4, 10, 4, 12, 11, 12), box('red', 5, 11, 5, 11, 13, 11),
        box('white', 7, 13, 7, 9, 15, 9), box('carrot', 7, 8, 3, 9, 9, 5),
        box('coal', 6, 9, 4.75, 7, 10, 5), box('coal', 9, 9, 4.75, 10, 10, 5),
        box('coal', 8, 3, 3.75, 9, 4, 4), box('coal', 8, 1, 3.75, 9, 2, 4)]
    MODELS['cocoa_cauldron'] = cauldron()
    MODELS['high_striker'] = striker()
    MODELS['festive_snowman'] = snowman()

    for key, elements in MODELS.items():
        model = {'parent': 'minecraft:block/block', 'textures': used(elements, MATERIALS), 'elements': elements}
        write(ASSETS, 'models/block/' + key, model)
    for key in NAMES:
        ref = 'frostbound:block/' + key
        variants = {}
        if key == 'cocoa_cauldron':
            variants[''] = {'model': ref}
        else:
            for i, direction in enumerate(('north', 'east', 'south', 'west')):
                facing = 'facing=' + direction
                rot = {'y': 90 * i} if i else {}
                if key == 'snowball_target':
                    variants[facing + ',raised=false'] = {'model': ref, **rot}
                    variants[facing + ',raised=true'] = {'model': ref + '_raised', **rot}
                elif key == 'high_striker':
                    variants |= {f'{facing},strength={n}': {'model': ref, **rot} for n in range(16)}
                else:
                    variants[facing] = {'model': ref, **rot}
        write(ASSETS, 'blockstates/' + key, {'variants': variants})
        parent = ref + '_raised' if key == 'snowball_target' else ref
        model = {'parent': parent}
        if key == 'festive_snowman':
            model['display'] = {'gui': {'rotation': [15, 205, 0], 'scale': [0.45] * 3, 'translation': [0, -3, 0]}}
        if key.endswith('_plushie'):                                  # it looks at whoever holds it
            model['display'] = {f'firstperson_{hand}hand': {'rotation': [0, 150, 0], 'translation': [0, 4.2, 0], 'scale': [0.4] * 3} for hand in ('right', 'left')}
        write(ASSETS, 'models/item/' + key, model)
    for key in NAMES:
        write(ASSETS, 'items/' + key, {'model': {'type': 'minecraft:model', 'model': 'frostbound:item/' + key}})


if __name__ == '__main__':
    data()
    test_structure()
    textures()
    models()
    import subprocess
    import sys
    from pathlib import Path
    subprocess.run([sys.executable, "-W", "ignore", str(Path(__file__).resolve().parents[1] / "mobs/fights.py"), "--mend"], check=True)              # no two faces in one plane
