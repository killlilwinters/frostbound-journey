"""Generate Holiday Fair assets and orthographic previews. Run with python -I (Pillow)."""
import gzip
import json
import struct
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
ASSETS = ROOT / 'src/main/resources/assets/frostbound'
DATA = ROOT / 'src/main/resources/data/frostbound'
PREVIEWS = HERE / 'previews'
NAMES = {
    'aurora_slot_machine': 'Aurora Slot Machine',
    'gallery_bell': 'Gallery Bell',
    'snowball_target': 'Snowball Target',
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
        'item.frostbound.gingerbread': 'Gingerbread',
        'fair.frostbound.busy': 'The reels are still spinning!',
        'fair.frostbound.wager': 'Insert an emerald, a diamond or a Festive Fair Token.',
        'fair.frostbound.jackpot': '[Fairground] %s HIT THE AURORA JACKPOT!',
        'fair.frostbound.score': 'Snowball Gallery   %1$s hits   %2$s s left',
        'fair.frostbound.round_busy': 'A gallery round is already in progress.',
    })
    write(ROOT, 'tools/assets/tags/fair', {
        'minecraft:mineable/pickaxe': ['frostbound:cocoa_cauldron', 'frostbound:gallery_bell'],
        'minecraft:mineable/axe': ['frostbound:aurora_slot_machine', 'frostbound:snowball_target'],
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
        'small': [item('frostbound:hot_cocoa_mug', 1, 2), item('frostbound:peppermint_bark', 2, 4),
                  item('minecraft:firework_rocket', 2, 4), item('minecraft:snowball', 6, 12)],
        'medium': [item('minecraft:iron_' + tool, enchant=True) for tool in ('axe', 'pickaxe', 'shovel', 'hoe')]
                  + [item('minecraft:emerald', 3, 6, weight=4)],
        'big': [item('minecraft:diamond_' + part) for part in ('helmet', 'chestplate', 'leggings', 'boots')]
               + [item('frostbound:gold_gift_block', weight=4), item('frostbound:raw_aurora_star', 1, 2, weight=4)],
        'jackpot': [item('frostbound:aurora_star_block')],
    }.items():
        write(DATA, 'loot_table/fair/slots_' + prize, {
            'type': 'minecraft:chest', 'pools': [{'rolls': 1, 'entries': entries}],
            'random_sequence': 'frostbound:fair/slots_' + prize,
        })

    def recipe(name, pattern, count=1, **ingredients):
        write(DATA, 'recipe/' + name, {
            'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': pattern,
            'key': {key: 'minecraft:' + value for key, value in ingredients.items()},
            'result': {'id': 'frostbound:' + name, 'count': count},
        })

    recipe('cocoa_cauldron', ['C C', 'CBC', 'CCC'], C='copper_ingot', B='cocoa_beans')
    recipe('gallery_bell', ['SRS', 'SGS', 'SIS'], S='stick', R='red_wool', G='gold_block', I='iron_nugget')
    recipe('snowball_target', [' T ', 'SIS'], T='target', S='spruce_slab', I='iron_nugget')
    recipe('gingerbread', [' S ', 'WBW'], 4, S='sugar', W='wheat', B='cocoa_beans')


def item(name, lo=None, hi=None, weight=1, enchant=False):
    result = {'type': 'minecraft:item', 'name': name}
    if weight != 1:
        result['weight'] = weight
    if enchant:
        result['modifier'] = [{'type': 'minecraft:enchant_randomly'}]
    if lo:
        result['modifier'] = [{'type': 'minecraft:set_count',
                               'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]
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


# Each material is hand-drawn at native resolution. Palette order is shadow to highlight.
PALETTES = {
    'cedar': '422234 653137 884038 ab5534 ca7640 f6a952',
    'gold': '75342b af5725 da8123 ffbf31 ffe677 fffbc8',
    'copper': '61293a 913e36 b95738 df7746 ffad70 ffd898',
    'ribbon': '6c1834 a71838 d5273e f94149 ff7664 ffb683',
    'pine': '0e2934 0b4746 116051 198569 33b982 86f2b1',
    'snow': '7297bc 92b8d6 b3d9eb d9f1ff f2fcff ffffff',
    'fur': '552b35 7d4037 a85b39 c87a44 ecab63 ffda94',
    'coal': '101122 191729 252437 36364a 51536c 8686a2',
    'carrot': '952c21 bc4016 e76017 ff8722 ffa531 ffda6a',
    'cocoa': '4f2232 632b2e 803933 9b5034 c67b48 ffcd89',
    'reel': '0e122e 1c1b43 243360 275086 40a8aa 95ffde',
}
TEXTURES = {}
MODELS = {}


def paint(key, palette=None, base=3):
    colors = ['#' + c for c in PALETTES[palette or key].split()]
    image = Image.new('RGB', (16, 16), colors[base])
    TEXTURES[key] = image
    pen = ImageDraw.Draw(image)

    def rect(color, x1, y1, x2=None, y2=None):
        pen.rectangle((x1, y1, x1 if x2 is None else x2, y1 if y2 is None else y2),
                      colors[color] if isinstance(color, int) else color)
    return rect


def textures():
    for key in ('cedar', 'gold', 'copper', 'fur', 'snow', 'coal', 'carrot', 'ribbon', 'pine'):
        r = paint(key, base=4 if key == 'snow' else 3)
        if key in ('gold', 'copper', 'coal', 'carrot'):
            r(2, 0, 11, 15, 15)
            r(4, 2, 0, 4, 10)
            r(4, 11, 1, 12, 4)
            r(2, 14, 0, 15, 12)
            r(1, 0, 15, 15, 15)
            r(4, 0, 0, 15, 0)
            r(5, 2, 0, 4, 1)
            r(5, 3, 4, 3, 5)
            if key == 'copper':
                for x in (1, 12):
                    for y in (2, 10):
                        r(1, x, y, x + 2, y + 2)
                        r(4, x, y, x + 1, y + 1)
                        r(5, x, y)
                r(1, 0, 13, 15, 13)
                r(4, 0, 14, 15, 14)
        elif key == 'cedar':
            for y in (0, 5, 11):
                r(1, 0, y, 15, y)
                r(4, 0, y + 1, 15, y + 1)
                x = (y * 2 + 3) % 16
                r(2, x, y + 2, x + 5, y + 2)
                r(2, x - 4, y + 3, x + 1, y + 3)
                r(4, x + 3, y + 3, x + 6, y + 3)
            r(0, 11, 8, 13, 8)
            r(4, 10, 9, 12, 9)
        elif key in ('pine', 'ribbon'):
            for y in range(0, 16, 4):
                for x in range(0, 16, 4):
                    r(4, x, y, x + 1, y)
                    r(4, x + 1, y + 1)
                    r(2, x + 2, y + 1)
                    r(2, x + 3, y)
                    r(2, x + 1, y + 3, x + 2, y + 3)
            r(1, 0, 15, 15, 15)
        else:
            r(2, 0, 14, 15, 15)
            r(2, 13, 9, 15, 14)
            r(1, 0, 15, 15, 15)
            r(5, 0, 0, 14, 0)
            for x, y in ((1, 2), (6, 1), (4, 7), (9, 5), (2, 11), (10, 12)):
                r(5 if key == 'snow' else 4, x, y, x + 2, y)
                r(3 if key == 'snow' else 2, x + 2, y + 1)
    r = paint('stripe', 'ribbon')
    for x in range(16):
        for y in range(16):
            n = (x + y) % 8
            r(('#a81833', '#ed2941', '#ff4952', '#ff7569', '#bfd6e9', '#faffff', '#ffffff', '#f9edd2')[n], x, y)
    r = paint('cocoa', base=2)
    for x, y, w in [(1, 4, 3), (6, 2, 4), (10, 6, 4), (4, 9, 4), (9, 13, 3), (1, 12, 2)]:
        r(1, x, y + 1, x + w, y + 1)
        r(3, x, y, x + w - 1, y)
        r(4, x + 1, y)
    for x, y in [(3, 3), (9, 8), (6, 11), (11, 3)]:
        r(0, x, y + 2, x + 2, y + 2)
        r('#ffe1b8', x, y, x + 2, y + 1)
        r('#fffef5', x, y, x + 1, y)
    r = paint('reel', base=0)
    for x in (0, 5, 10):
        r(1, x + 1, 1, x + 4, 14)
        r(2, x + 1, 3, x + 4, 12)
        r(3, x + 1, 6, x + 4, 9)
        r(4, x + 1, 13, x + 4, 13)
    r = paint('target', 'cedar', 1)
    for y in range(16):
        for x in range(16):
            d = (x - 7.5)**2 + (y - 7.5)**2
            for radius, color in ((54, '#63203c'), (48, '#dc2141'), (32, '#fffbe7'),
                                  (18, '#f53446'), (9, '#fffbe7'), (4, '#ffad26')):
                if d <= radius:
                    r(color, x, y)
    r = paint('marquee', 'pine', 1)
    for x, y in ((3, 6), (12, 6), (7, 4)):
        r('#ffb51d', x, y - 2, x + 1, y + 4)
        r('#ffb51d', x - 2, y, x + 3, y + 1)
        r('#fff5a9', x - 1, y - 1, x + 2, y + 2)
        r('#ffffff', x, y, x + 1, y + 1)
    r(3, 0, 12, 15, 13)
    r(4, 0, 14, 15, 14)
    image = Image.new('RGBA', (16, 16))
    pen = ImageDraw.Draw(image)
    colors = dict(zip('#o+x@RG', ('#622a26', '#db7c37', '#ffbd71', '#231626', '#fff7df', '#e22241', '#00834e')))
    for y, row in enumerate([
        '......####......', '.....#oooo#.....', '....#o+oooo#....', '....#oxooox#....',
        '....#oo@@oo#....', '.####oooooo####.', '#o@ooooRooooo@o#', '#oo@oooRoooo@oo#',
        '.###oooooooo###.', '....#ooGooo#....', '....#oooooo#....', '...#ooo##ooo#...',
        '...#@@o##o@@#...', '..#ooo#..#ooo#..', '..#oo#....#oo#..', '...##......##...']):
        for x, pixel in enumerate(row):
            if pixel != '.':
                pen.point((x, y), colors[pixel])
    TEXTURES['gingerbread'] = image
    for key, tex in TEXTURES.items():
        path = ASSETS / 'textures' / ('item/gingerbread.png' if key == 'gingerbread' else 'block/fair_' + key + '.png')
        path.parent.mkdir(parents=True, exist_ok=True)
        tex.save(path)


def box(material, x, y, z, X, Y, Z, **overrides):
    assert -16 <= min(x, y, z) and max(X, Y, Z) <= 32 and x < X and y < Y and z < Z
    faces = {}
    for face in ('north', 'south', 'east', 'west', 'up', 'down'):
        tex = overrides.get(face, material)
        width = Z - z if face in ('east', 'west') else X - x
        height = Z - z if face in ('up', 'down') else Y - y
        # Preserve texel density on narrow strips, fit illustrated faces to their panels.
        if tex in ('target', 'marquee', 'reel', 'cocoa', 'copper'):
            uv = [0, 0, 16, 16]
        else:
            uv = [0, 0, min(16, max(1, width)), min(16, max(1, height))]
        faces[face] = {'texture': '#' + tex, 'uv': uv}
    return {'from': [x, y, z], 'to': [X, Y, Z], 'faces': faces}


def cabinet():
    return [
        box('cedar', 0, 1, 3, 16, 15, 15),
        box('gold', 0, 0, 0, 16, 1, 16),
        box('pine', 0, 1, 0.5, 16, 5, 3),
        box('gold', 0, 5, 0, 16, 6, 3),
        box('gold', 4, 2, 0, 12, 4, 0.5),
        box('coal', 5, 2.5, -0.2, 11, 3.5, 0),
        box('stripe', 0, 6, 0, 2, 15, 3),
        box('stripe', 14, 6, 0, 16, 15, 3),
        box('reel', 2, 6, 2.7, 14, 11, 3),
        box('gold', 2, 11, 0, 14, 12, 3),
        box('pine', 2, 12, 0, 14, 15, 3, north='marquee'),
        box('gold', 0, 15, 0, 16, 16, 16),
        box('gold', -2, 4, 5, 0, 7, 8),
        box('coal', -2, 7, 6, -1, 12, 7),
        box('ribbon', -3, 11, 5, 0, 14, 8),
    ]


def gallery():
    bell = [box('cedar', 1, 0, 4, 15, 2, 12), box('pine', 0, 13, 5, 16, 15, 11),
            box('stripe', 0, 15, 5, 16, 16, 11),
            box('coal', 7, 11, 7, 9, 13, 9), box('gold', 6, 10, 6, 10, 12, 10),
            box('gold', 5, 6, 5, 11, 10, 11), box('gold', 4, 4, 4, 12, 6, 12),
            box('coal', 7, 3, 7, 9, 4, 9), box('ribbon', 7, 12, 4, 9, 15, 5)]
    for x in (1, 13):
        bell.extend([box('cedar', x, 2, 6, x + 2, 13, 10), box('gold', x, 3, 5.9, x + 2, 4, 6)])
    MODELS['gallery_bell'] = bell
    base = [box('cedar', 1, 0, 4, 15, 2, 12, north='stripe'),
            box('gold', 0, 1, 6, 2, 4, 10), box('gold', 14, 1, 6, 16, 4, 10)]
    MODELS['snowball_target'] = base + [box('cedar', 2, 2, 2, 14, 4, 14, up='target')]
    MODELS['snowball_target_raised'] = base + [
        box('gold', 6, 2, 7, 10, 4, 9),
        box('cedar', 2, 4, 7, 14, 16, 9, north='target', south='target')]


def cauldron():
    parts = [box('copper', 1, 2, 1, 15, 10, 15),
             box('gold', 1, 10, 1, 15, 11, 15),
             box('copper', 0, 11, 0, 16, 14, 2), box('copper', 0, 11, 14, 16, 14, 16),
             box('copper', 0, 11, 2, 2, 14, 14), box('copper', 14, 11, 2, 16, 14, 14),
             box('cocoa', 2, 11, 2, 14, 13.5, 14),
             box('pine', 6, 5, 0.5, 10, 9, 1), box('gold', 7, 6, 0, 9, 8, 0.5)]
    for x in (1, 12):
        for z in (1, 12):
            parts.append(box('coal', x, 0, z, x + 3, 2, z + 3))
    for x in (0, 15):
        parts.append(box('coal', x, 7, 5, x + 1, 10, 11))
    return parts


def reindeer():
    parts = [box('fur', 5, 1, 5, 11, 7, 12), box('fur', 4, 6, 4, 12, 12, 11),
             box('pine', 4.5, 5, 4, 11.5, 6, 12), box('gold', 7, 4, 3, 9, 6, 4),
             box('snow', 6, 6, 3, 10, 8, 4), box('ribbon', 7, 7, 2, 9, 9, 3)]
    for x in (4, 9):
        parts.append(box('fur', x, 0, 3, x + 3, 3, 6))
        parts.append(box('coal', x, 0, 2, x + 3, 2, 3))
    for x in (5, 10):
        parts.append(box('coal', x, 9, 3.5, x + 1, 10.5, 4))
        parts.append(box('cedar', x, 12, 7, x + 1, 15, 8))
    for x in (2, 12):
        parts.append(box('fur', x, 10, 6, x + 2, 12, 8))
        parts.append(box('cedar', x + 1 if x == 2 else x - 1, 13, 7, x + 3 if x == 2 else x + 1, 14, 8))
    for x in (3, 12):
        parts.append(box('cedar', x, 14, 7, x + 1, 16, 8))
    return parts


def snowman():
    parts = [
        box('snow', 2, 0, 2, 14, 10, 14), box('snow', 3, 10, 3, 13, 18, 13),
        box('snow', 4, 18, 4, 12, 25, 12),
        box('ribbon', 2.5, 16, 2.5, 13.5, 18, 13.5),
        box('ribbon', 4, 11, 2, 6, 17, 2.5), box('stripe', 4, 11, 1.8, 6, 12, 2),
        box('ribbon', 3, 24, 3, 13, 26, 13), box('ribbon', 4, 26, 4, 12, 28, 12),
        box('ribbon', 5, 28, 5, 11, 29, 11), box('snow', 7, 29, 7, 10, 32, 10),
        box('carrot', 7, 20.5, 2, 9, 22, 4), box('carrot', 7.5, 20.75, 0, 8.5, 21.75, 2),
    ]
    for x in (5, 10):
        parts.append(box('coal', x, 22, 3.7, x + 1, 23.5, 4))
    for x, y in ((5, 20), (6.5, 19), (8.5, 19), (10, 20)):
        parts.append(box('coal', x, y, 3.7, x + 1, y + 1, 4))
    for y, z in ((5, 2), (11, 3), (14, 3)):
        parts.append(box('coal', 7.25, y, z - 0.5, 8.75, y + 1.5, z))
    # Slightly shorter in-world than two full blocks.
    for part in parts:
        for key in ('from', 'to'):
            part[key][1] = round(part[key][1] * 0.92, 3)
    return parts


def models():
    MODELS['aurora_slot_machine'] = cabinet()
    gallery()
    MODELS['reindeer_plushie'] = reindeer()
    MODELS['snowman_plushie'] = [
        box('snow', 4, 0, 4, 12, 6, 12), box('snow', 5, 6, 5, 11, 11, 11),
        box('pine', 4, 5, 3, 12, 6.5, 12), box('pine', 5, 3, 2.5, 7, 6, 3),
        box('ribbon', 4, 10, 4, 12, 11, 12), box('ribbon', 5, 11, 5, 11, 13, 11),
        box('snow', 7, 13, 7, 9, 15, 9), box('carrot', 7, 7, 3, 9, 8, 5),
        box('coal', 6, 8, 4.5, 7, 9, 5), box('coal', 9, 8, 4.5, 10, 9, 5),
        box('coal', 7.5, 3, 3.5, 8.5, 4, 4), box('coal', 7.5, 1, 3.5, 8.5, 2, 4)]
    MODELS['cocoa_cauldron'] = cauldron()
    MODELS['festive_snowman'] = snowman()

    for key, elements in MODELS.items():
        used = sorted({face['texture'][1:] for part in elements for face in part['faces'].values()})
        assert set(used) <= TEXTURES.keys()
        tex = {name: 'frostbound:block/fair_' + name for name in used}
        tex['particle'] = elements[0]['faces']['east']['texture']
        model = {'parent': 'minecraft:block/block', 'textures': tex, 'elements': elements}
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
                else:
                    variants[facing] = {'model': ref, **rot}
        write(ASSETS, 'blockstates/' + key, {'variants': variants})
        parent = ref + '_raised' if key == 'snowball_target' else ref
        model = {'parent': parent}
        if key == 'festive_snowman':
            model['display'] = {'gui': {'rotation': [15, 205, 0], 'scale': [0.45] * 3, 'translation': [0, -3, 0]}}
        write(ASSETS, 'models/item/' + key, model)
    write(ASSETS, 'models/item/gingerbread', {'parent': 'minecraft:item/generated',
                                               'textures': {'layer0': 'frostbound:item/gingerbread'}})
    for key in [*NAMES, 'gingerbread']:
        write(ASSETS, 'items/' + key, {'model': {'type': 'minecraft:model', 'model': 'frostbound:item/' + key}})


def draw_model(parts, size=240):
    """Rasterize the three visible textured faces per box with a shallow oblique projection."""
    img = Image.new('RGBA', (size, size))
    depth = [float('inf')] * (size * size)
    top = max(p['to'][1] for p in parts)
    scale = min((size - 40) / 20, (size - 30) / (top + 5))
    for part in parts:
        x, y, z = part['from']
        X, Y, Z = part['to']
        for side, shade in [('north', 1), ('west', 0.69), ('up', 1.06)]:
            face = part['faces'][side]
            tex = TEXTURES[face['texture'][1:]]
            _, _, u, v = face['uv']
            for j in range(int(size/2 + (top/2 - Y - (Z-8)*.31)*scale) - 2,
                           int(size/2 + (top/2 - y - (z-8)*.31)*scale) + 2):
                sy = (j + .5 - size/2)/scale - top/2
                for i in range(int(size/2 + (8-X + (z-8)*.19)*scale) - 2,
                               int(size/2 + (8-x + (Z-8)*.19)*scale) + 2):
                    sx = (i + .5 - size/2)/scale
                    if side == 'north':
                        t = z
                    elif side == 'west':
                        t = 8 + (sx + x - 8)/.19
                    else:
                        t = 8 - (sy + Y)/.31
                    a, b = 8 - sx + (t-8)*.19, -(t-8)*.31 - sy
                    if not (x-1e-6 <= a <= X+1e-6 and y-1e-6 <= b <= Y+1e-6 and z-1e-6 <= t <= Z+1e-6):
                        continue
                    if not (0 <= i < size and 0 <= j < size) or depth[j*size+i] <= t:
                        continue
                    depth[j*size+i] = t
                    U = (t-z)/(Z-z) if side == 'west' else (X-a)/(X-x)
                    V = (t-z)/(Z-z) if side == 'up' else (Y-b)/(Y-y)
                    rgb = tex.getpixel((min(15, int(U*u)), min(15, int(V*v))))
                    img.putpixel((i, j), tuple(min(255, int(c*shade)) for c in rgb) + (255,))
    return img


def previews():
    PREVIEWS.mkdir(parents=True, exist_ok=True)
    for models, entries, columns, width, height in [(False, TEXTURES, 6, 164, 166), (True, MODELS, 4, 250, 282)]:
        rows = (len(entries) + columns - 1) // columns
        sheet = Image.new('RGB', (width * columns + 32, height * rows + 86), '#101b30')
        draw = ImageDraw.Draw(sheet)
        try:
            title = ImageFont.truetype('arialbd.ttf', 22)
            font = ImageFont.truetype('arial.ttf', 15)
        except OSError:
            title = ImageFont.load_default(size=22)
            font = ImageFont.load_default(size=15)
        heading = 'Cabinets, games & decorations' if models else 'Material palette  /  16 x 16 at 8x'
        draw.text((22, 21), 'HOLIDAY FAIR', font=title, fill='#ffce60')
        draw.text((200, 27), heading, font=font, fill='#b5e6eb')
        for index, (name, entry) in enumerate(entries.items()):
            x = 16 + (index % columns)*width
            y = 66 + (index // columns)*height
            draw.rounded_rectangle((x+4, y, x+width-4, y+height-8), 8, fill='#20304a')
            pic = draw_model(entry) if models else entry.resize((128, 128), Image.Resampling.NEAREST).convert('RGBA')
            sheet.paste(pic, (x + (width-pic.width)//2, y+6), pic)
            label = NAMES.get(name, name.replace('_', ' ').title())
            draw.text((x + width//2, y+height-24), label, font=font, fill='#ecf6ff', anchor='mm')
        sheet.save(PREVIEWS / ('models.png' if models else 'textures.png'))


if __name__ == '__main__':
    data()
    test_structure()
    textures()
    models()
    previews()
