"""Pixel art for the mob module's items, blocks, spawn eggs and projectiles. Everything is drawn here, 16x16 unless noted."""
import math
import random
import zlib

import numpy as np
from PIL import Image


def C(h, a=255):
    h = h.lstrip('#')
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (a,)


def canvas(w=16, h=16):
    return Image.new('RGBA', (w, h), (0, 0, 0, 0))


def art(rows, key, w=16, h=16):
    """Pixels from text rows: ' ' and '.' are transparent, other letters look up `key`."""
    img = canvas(w, h)
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch not in ' .':
                img.putpixel((x, y), C(key[ch]))
    return img


def dot(img, x, y, colour):
    if 0 <= x < img.width and 0 <= y < img.height:
        img.putpixel((int(x), int(y)), C(colour) if isinstance(colour, str) else colour)


def outline(img, colour):
    """Trace the silhouette with one dark pixel, staying inside the canvas."""
    src = img.copy()
    for y in range(img.height):
        for x in range(img.width):
            if src.getpixel((x, y))[3]:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if 0 <= nx < img.width and 0 <= ny < img.height and src.getpixel((nx, ny))[3]:
                    dot(img, x, y, colour)
                    break
    return img


ICE = dict(d='#1d4a78', m='#4c9bd6', l='#9fdcf7', w='#eefcff', k='#12304f')
WOOD = dict(D='#2c2430', M='#4a3d4c', L='#6d5b69')


def snow_splat(stage):
    """What a snowball leaves on a head, 64x32: a skin around the head (vanilla's head box at 0,0) that is empty but for the side that was hit, and two lumps at 32,0. It melts in three steps."""
    rng = np.random.default_rng(1207)
    img = canvas(64, 32)
    grain = rng.random((24, 40))
    soft = (grain + np.roll(grain, 1, 0) + np.roll(grain, 1, 1) + np.roll(grain, 1, (0, 1))) / 4

    def snow(x, y, shade):
        v = np.clip(shade + (soft[y % 24, x % 40] - 0.5) * 34, 0, 255)
        img.putpixel((x, y), (int(min(255, v - 7)), int(min(255, v)), int(min(255, v + 5)), 255))

    size, sag = (4.7, 3.6, 2.3)[stage], (0.0, 0.7, 1.6)[stage]
    for y in range(-4, 8):                                      # the face, and what went over its edges: up onto the crown, round to both ears
        for x in range(-3, 11):
            if y < 0 and not 0 <= x < 8:
                continue
            ragged = (soft[(y + 5) % 24, (x + 21) % 40] - 0.5) * 4.6
            far = math.hypot((x - 3.4) * 0.92, (y - 2.6 - sag) * (1.05 if y < 3 else 0.86)) + ragged
            drip = stage > 0 and x in (2, 5) and 3 < y < 6 + stage
            if far > size and not drip:
                continue
            snow(8 + x, 8 + y, 240 - 13 * (far > size - 1.1) - 1.3 * max(0, y))
    if stage < 2:
        for x in range(32, 44):
            for y in range(5):
                snow(x, y, 243 if y < 2 else 233)
        for x in range(32, 40):
            for y in range(5, 7):
                snow(x, y, 240)
    return img


# ------------------------------------------------------------------------------------------------------------- weapons
def icicle_blade():
    return art([
        '.............kkk',
        '............kwlk',
        '...........kwlmk',
        '........k.kwlmk.',
        '.......kwkwlmk..',
        '.......klwlmk...',
        '......kwwlmkkk..',
        '..kk.kwwlmmlwk..',
        '..kGkkwlmdkkk...',
        '..kGGklmdk......',
        '...kGGkdk.......',
        '....kGGk........',
        '...kDkGGk.......',
        '..kLDkkGGk......',
        'kkcDk..kkk......',
        'kwck............',
    ], {**ICE, **WOOD, 'G': '#59636f', 'c': '#5fd8f0'})


def rimed_cutlass():
    """Broad and curved, with a shell of brass round the hand. The sea has been at it.
    The edge is at the upper left: that is the side the game turns forward and down in a hand."""
    return art([
        '..........kkkkk.',
        '........kkwwwllk',
        '.......kwwllmmdk',
        '......kwilmmddk.',
        '.....kwilmddkk..',
        '....kwwlmdkk....',
        '....kwlmmdk.....',
        '...kwwlmdk......',
        '.kkkwllmdk......',
        'kbBBkllmk.......',
        'kBkkBBmdk.......',
        'kBkkLDBBk.......',
        'kBkLDkkBbk......',
        'kbLDk..kkk......',
        '.kbbk...........',
        '..kk............',
    ], {**WOOD, 'k': '#22303a', 'w': '#dfe9ea', 'l': '#b3c6cb', 'm': '#8aa2aa', 'd': '#62798a', 'i': '#a9dbe8', 'B': '#9c8350', 'b': '#6f5a34'})


def glacial_cutlass():
    """The captain's own: clear ice where the others have steel, gold round the hand."""
    return art([
        '.........kkkkkk.',
        '.......kkwwwwclk',
        '......kwwcccllmk',
        '.....kwwcllmmdk.',
        '....kwwcllmddk..',
        '...kwwcllmddk...',
        '...kwwclmdkk....',
        '..kwwcllmdk.....',
        '.kkkwcllmdk.....',
        'kGHGkcllmk......',
        'kGkkHGlmdk......',
        'kGkkLDGGkkk.....',
        'kGkLDkkGHGGk....',
        'kGLDk..kkkk.....',
        'kwcck...........',
        '.kkk............',
    ], {**ICE, **WOOD, 'k': '#1f4058', 'c': '#8fe4ee', 'G': '#c2a055', 'H': '#ecd58c'})


CRYSTAL_BOW = {'k': '#122c48', 'd': '#1f4f7c', 'm': '#3f82b4', 'l': '#7fbcd8', 'w': '#dcf3f7', 'K': '#2b1f1c', 'g': '#6b4a35', 'G': '#8f6a4a'}
# The upper limb at rest, half drawn and fully drawn: it bends towards the string. The lower limb mirrors it.
LIMBS = [[
    '........d.......',
    '.......dl..dddd.',
    '....d..mmddlmmwk',
    '...dlddlmmmkkkk.',
    '....lmmmkkk.....',
    '.....GgK........',
    '......K.........'
], [
    '................',
    '.......d........',
    '....d.dldddddd..',
    '...dlddlmmmllmwk',
    '....lmmmmkkkkkk.',
    '.....GgKk.......',
    '......K.........'
], [
    '................',
    '................',
    '....d..d........',
    '...dlddldddddd..',
    '....lmmmlmmlmmwk',
    '.....GgKkkkkkkk.',
    '......K.........'
]]
# For each stage the limb, the upper half of the string, and where the tip of the arrow lies.
BOW_STAGES = {
    -1: (0, [(13, 4), (12, 5), (11, 6), (10, 7), (9, 8)], None),
    0: (0, [(13, 4), (13, 5), (13, 6), (12, 7), (11, 8), (10, 9)], 1),
    1: (1, [(13, 5), (13, 6), (13, 7), (12, 8), (12, 9), (11, 10)], 2),
    2: (2, [(14, 6), (14, 7), (14, 8), (13, 9), (13, 10), (12, 11)], 3),
}


def crystalline_bow(pull=-1):
    """pull -1 is at rest; 0, 1 and 2 are the drawing stages."""
    limb, string, tip = BOW_STAGES[pull]
    img = canvas()
    for x, y in string:
        dot(img, x, y, '#566875')
        dot(img, y, x, '#566875')
    for y, row in enumerate(LIMBS[limb]):
        for x, ch in enumerate(row):
            if ch != '.' and x >= y:
                dot(img, x, y, CRYSTAL_BOW[ch])
                dot(img, y, x, CRYSTAL_BOW[ch])
    if tip is not None:
        for i in range(tip + 2, tip + 10):
            dot(img, i, i, '#94794f')
            if i < tip + 9:
                dot(img, i + 1, i, '#5d4a35')
        for x, y, c in ((tip, tip, 'w'), (tip + 1, tip, 'l'), (tip, tip + 1, 'w'), (tip + 1, tip + 1, 'l')):
            dot(img, x, y, CRYSTAL_BOW[c])
    return img


# Dark steel all over: a flat bow with blunt, hooked ends, three slits of ice side by side behind it for the three bolts of a burst, a broad fore-part up to where the drawn string is
# held (12, 12), and a slim grip behind that. No more than twelve tones with a load on it, or surfaces.calm() joins some of them and the frames no longer match.
REPEATER = [
    '................',
    '........mmmgk...',
    '......mllggkkk..',
    '....mmlggkk.....',
    '...mggIk........',
    '...mgIXSk.......',
    '..mlIXVXSk......',
    '..mgkSXVXSk.....',
    '.mlg.kSXVXSk....',
    '.mgk..kSXVXSk...',
    '.mgk...kSXVSk...',
    '.gk.....kSXSk...',
    '.gkk.....kkkXk..',
    '..k.........kXk.',
    '............kglk',
    '.............kk.']
REPEATER_COLORS = dict(k='#191f27', g='#36414d', m='#4e5b69', l='#6b7a89', I='#6ea5bd', S='#29313b', X='#3a4450', V='#1c232b', a='#4e5b69', b='#718494', c='#9db3c1')
# The upper half of the string, from the bow to where it is held; the lower half mirrors it. It runs where the game's own crossbow has it.
REPEATER_STRINGS = {
    'standby': [(12, 3), (11, 4), (10, 5), (9, 6), (8, 7)],
    'pulling_0': [(12, 3), (12, 4), (11, 5), (10, 6), (10, 7), (9, 8), (9, 9)],
    'pulling_1': [(12, 3), (12, 4), (11, 5), (11, 6), (11, 7), (11, 8), (10, 9), (10, 10)],
    'pulling_2': [(12, y) for y in range(3, 13)],
}
# Three bolts at once: the middle one with the bright tip, and the points of the two beside it.
VOLLEY = [
    '................',
    '.w..............',
    '..wa............',
    '..aw............',
    '....t.i.........',
    '.....tj.........',
    '....ijtj........',
    '......jtj.......',
    '.......jtj......',
    '........jtj.....',
    '.........jt.....',
    '...........f....']
VOLLEY_COLORS = dict(w='#e9fdff', a='#a7efff', i='#a7efff', t='#7fa9bb', j='#3f5a6b', f='#9db3c1')
FLARE = [
    'wab.............',
    'aabbd...........',
    'bbabbd..........',
    '.dbbYYd.........',
    '..dbYbbd........',
    '...ddbbd........',
    '....dbdt........',
    '......dtj.......',
    '.......jtj......',
    '........jtj.....',
    '.........jtj....',
    '..........jt....']
FLARE_COLORS = dict(w='#e9fdff', a='#a7dfec', b='#5a9db8', d='#36414d', Y='#b0935a', t='#718494', j='#29313b')


def frost_repeater(stage='standby'):
    """The states of the game's own crossbow. Only the string and the load change from one to the next."""
    img = art(REPEATER, REPEATER_COLORS)
    for i, (x, y) in enumerate(REPEATER_STRINGS.get(stage, REPEATER_STRINGS['pulling_2'])):
        tone = REPEATER_COLORS['c' if x - y < 2 else 'a' if i < 2 else 'b']         # dark at the bow, pale where it lies on the stock
        dot(img, x, y, tone)
        dot(img, y, x, tone)
    if stage in ('arrow', 'firework'):
        img.alpha_composite(art(VOLLEY, VOLLEY_COLORS) if stage == 'arrow' else art(FLARE, FLARE_COLORS))
    return img


def snowball_grenade():
    """The game's snowball, tied up with one turn of twine that ends in a short fuse."""
    return art([
        '............o...',
        '...........oy...',
        '..........t.....',
        '.........t......',
        '.....mmbTmm.....',
        '...mmbwWwTbmm...',
        '..mbwWWWwTtbbr..',
        '..mwWWwWWwTtbr..',
        '.mbWWWWwWwTtbbr.',
        '.mwWwWWWwwTtbbr.',
        '.mbwWWwWwwTtbbr.',
        '.mbwwwwwbwTtbbr.',
        '..mbwbwwbTtbbr..',
        '..rmbbbwbTtbrr..',
        '...rrmbbTtmrr...',
        '.....rrrrrr.....',
    ], {'r': '#5f8a90', 'm': '#86adb0', 'b': '#b3cfd1', 'w': '#d3e9eb', 'W': '#ecf8f8', 't': '#3a2719', 'T': '#7a5735', 'o': '#d9731e', 'y': '#f6c24a'})


# ---------------------------------------------------------------------------------------------------------- golem craft
def festive_scarf():
    return art([
        '................',
        '...rRRwgGwRRr...',
        '..rRRRwGGwRRRr..',
        '.rRRrkkkkkkrRRr.',
        '.gwgk......kgwg.',
        '.gGgg......gGGg.',
        '.rRRRwggggwRRRr.',
        '..rRRwGGGGwRRr..',
        '...rrRwGGwRRrr..',
        '.......rRRrrRRr.',
        '.......wwwwrRRr.',
        '.......gGGgwwww.',
        '.......gGGggGGg.',
        '.......rRRrgGGg.',
        '.......w.w.rRRr.',
        '...........w.w..',
    ], {'k': '#5e1d22', 'r': '#93262d', 'R': '#bf383a', 'g': '#28613a', 'G': '#3a8550', 'w': '#e9e1d2'})


def clockwork_heart():
    """A machine part and no valentine: a lumpy casing with two pipe stubs, open in front, a gear in it and a dull red core."""
    return art([
        '.....kkkk.......',
        '....kHBBAk.kkk..',
        '....kBAkBAkkHAk.',
        '..kkkBAkBAkkBAk.',
        '.kHHBBBBBBBBBAk.',
        'kHBBgggggBBBkBAk',
        'kHBggggRRRgBBBAk',
        'kBBgGgGRrRRgBBAk',
        'kBBGGGGGRRRgBAk.',
        'kBBgGgGggRggBAk.',
        '.kBGGGGGgggBBAk.',
        '.kBBGgGgBBBkAk..',
        '..kBBBBBBBBAAk..',
        '...kABBBBBAAk...',
        '....kkABAAkk....',
        '......kkkk......',
    ], {'k': '#2f1e0d', 'A': '#6e4d20', 'B': '#a0742f', 'H': '#d6ac58', 'G': '#e6c67c', 'g': '#3f2911', 'R': '#8a2a24', 'r': '#cc5a44'})


def clockwork_heart_blueprint():
    return art([
        '................',
        '.kkkkkkkkkkkkkk.',
        '.kPppppppppppPk.',
        '.kpBBBBBBBBBBpk.',
        '.kpBbwwBBwwbBpk.',
        '.kpBwBBwwBBwBpk.',
        '.kpBwBwBBwBwBpk.',
        '.kpBwBBwwBBwBpk.',
        '.kpBBwBBBBwBBpk.',
        '.kpBbBwBBwBbBpk.',
        '.kpBBBBwwBBBBpk.',
        '.kpBwwBBBBwwBpk.',
        '.kPpppppppppRRk.',
        '.kkkkkkkkkkkRrRk',
        '.............RR.',
        '................',
    ], {'k': '#3b2a18', 'P': '#c9a66b', 'p': '#e8d2a0', 'B': '#2a5f9e', 'b': '#3f7dc0', 'w': '#d9efff', 'R': '#c9303a', 'r': '#7e1a24'})


def sled_item():
    return art([
        '................',
        '................',
        '............kk..',
        '...........kYk..',
        '..kk......kRRk..',
        '.kRRk....kRRRRk.',
        '.kRRRkkkkRRRRRk.',
        '.krRYYYYYYYYRRk.',
        '..krRRRRRRRRRrk.',
        '...kWWWWWWWWrk..',
        '....krrrrrrrk...',
        '..k..kg..kg..kk.',
        '.kGk.kG..kG.kGk.',
        '.kGGkkGkkGkkGgk.',
        '..kgGGGGGGGGgk..',
        '...kkkkkkkkkk...',
    ], {'k': '#331315', 'R': '#d43c3a', 'r': '#92242b', 'Y': '#f4c652', 'W': '#8a5a34', 'G': '#e9b949', 'g': '#a8762a'})


# -------------------------------------------------------------------------------------------------------------- blocks
def _noise(name, lo, hi, w=16, h=16):
    r = np.random.default_rng(zlib.crc32(name.encode()))
    return r.uniform(lo, hi, (h, w))


def _tint(base, f):
    return tuple(max(0, min(255, int(v * f))) for v in C(base)[:3]) + (255,)


def pumpkin_side(name='side'):
    img, n = canvas(), _noise('pumpkin' + name, 0.93, 1.06)
    for x in range(16):
        rib = (0.72, 0.9, 1.05, 1.0)[x % 4] if x % 8 < 4 else (0.8, 1.0, 1.08, 0.94)[x % 4]
        for y in range(16):
            dot(img, x, y, _tint('#e07f22', rib * n[y, x] * (1.04 - y * 0.012)))
    drip = random.Random(zlib.crc32(name.encode()))        # icing of snow along the rim
    for x in range(16):
        depth = drip.choice((1, 2, 2, 3))
        for y in range(depth):
            dot(img, x, y, '#ffffff' if y < depth - 1 else '#d5e7f2')
    return img


def pumpkin_front():
    img = pumpkin_side('front')
    face = ['................', '................', '................', '................',
            '...Yy......yY...', '..YYYy....yYYY..', '..YOOy....yOOY..', '................',
            '.......oo.......', '..y..........y..', '..YY........YY..', '..kYYw.YY.wYYk..',
            '...kYYYYYYYYk...', '....kkOYYOkk....', '................', '................']
    key = {'Y': '#ffe27a', 'y': '#8a4210', 'O': '#ffb53e', 'o': '#7a3a0e', 'k': '#8a4210', 'w': '#fff6c8'}
    for y, row in enumerate(face):
        for x, ch in enumerate(row):
            if ch != '.':
                dot(img, x, y, key[ch])
    return img


def pumpkin_top():
    """A cap of snow that leaves the shoulders bare in a few uneven places, four at most to a side."""
    img, n = canvas(), _noise('pumpkin_top', 0.96, 1.02)
    bare = {(0, 0), (1, 0), (2, 0), (0, 1), (15, 0), (15, 1), (0, 15), (1, 15), (15, 15), (14, 15), (13, 15), (15, 14), (15, 13), (0, 9), (0, 10), (0, 11),
            (8, 0), (9, 0), (6, 15), (7, 15), (15, 6), (1, 10), (14, 14), (1, 1)}
    for y in range(16):
        for x in range(16):
            shaded = (x, y) not in bare and ((x - 1, y) in bare or (x + 1, y) in bare or (x, y - 1) in bare or (x, y + 1) in bare)
            dot(img, x, y, _tint('#c96f20' if (x, y) in bare else '#dfe9f1' if shaded else '#f4fafd', n[y, x]))
    return img


def pumpkin_bottom():
    img, n = canvas(), _noise('pumpkin_bottom', 0.92, 1.06)
    for y in range(16):
        for x in range(16):
            dot(img, x, y, _tint('#c56d1d', n[y, x] * (0.8 + 0.03 * min(x, y, 15 - x, 15 - y))))
    return img


def hat_cloth(red=True):
    img, n = canvas(), _noise('hat%s' % red, 0.9, 1.06)
    for y in range(16):
        for x in range(16):
            dot(img, x, y, _tint('#c62b33' if red else '#f5f9fb', n[y, x] * (0.94 if (x + y) % 4 == 0 else 1.0)))
    return img


def frost_shards():
    img, r = canvas(), random.Random(77)
    for x0, height, lean in ((1, 4, 0), (3, 7, 1), (6, 5, -1), (8, 8, 0), (11, 6, 1), (13, 4, -1)):
        for i in range(height):
            t = i / height
            x = x0 + round(lean * t * 2)
            dot(img, x, 15 - i, ICE['m'] if t < 0.4 else ICE['l'])
            if t < 0.6:
                dot(img, x + 1, 15 - i, ICE['d'] if r.random() < 0.4 else ICE['m'])
        dot(img, x0 + lean * 2, 15 - height, ICE['w'])
    return img


def snow_lichen():
    img, r = canvas(), random.Random(12)
    pal = ['#7d9c88', '#a3bfa6', '#c9dcc6', '#eaf3e6']

    def branch(x, y, angle, length):
        for i in range(length):
            dot(img, round(x), round(y), pal[min(3, int((15 - y) / 2.6))])
            x += math.cos(angle)
            y -= math.sin(angle)
            if i > 1 and r.random() < 0.5 and length > 3:
                branch(x, y, angle + r.choice((-0.8, 0.8)), length - i - 1)
        dot(img, round(x), round(y), '#f6fbf4')

    for x0, a in ((3, 2.0), (5, 1.5), (8, 1.7), (8, 1.2), (11, 1.4), (13, 1.0)):
        branch(x0, 15, a, r.randint(5, 8))
    return img


# -------------------------------------------------------------------------------------------------------- projectiles
def arrow(shaft, shaft2, head, head2, feather, feather2):
    """Vanilla arrow layout: 32x32, the shaft strip mirrored in rows 0-4, the crossed back plate at rows 5-9."""
    img = canvas(32, 32)
    strip = {}
    for x in range(3, 13):
        strip[(x, 2)] = shaft if x % 2 else shaft2
    for (x, y), c in {(0, 0): feather, (1, 0): feather, (1, 1): feather2, (2, 1): feather, (0, 4): feather, (1, 4): feather,
                      (1, 3): feather2, (2, 3): feather, (2, 2): shaft2, (12, 1): head2, (13, 1): head, (12, 3): head2,
                      (13, 3): head, (13, 2): head, (14, 2): head, (15, 2): '#ffffff', (14, 1): head2, (14, 3): head2}.items():
        strip[(x, y)] = c
    for (x, y), c in strip.items():
        dot(img, x, y, c)
        dot(img, 31 - x, y, c)
    for ox in (0, 5):
        for x, y, c in ((0, 0, feather), (1, 1, feather2), (3, 1, feather2), (4, 0, feather), (2, 2, shaft), (1, 3, feather2),
                        (0, 4, feather), (3, 3, feather2), (4, 4, feather)):
            dot(img, ox + x, 5 + y, c)
    return img


def frost_arrow():
    return arrow('#6fb3d8', '#4a87b5', '#d8f6ff', '#7fd0ee', '#eaf7fc', '#a9cfe3')


def frost_bolt():
    return arrow('#58e2ff', '#2bb4e6', '#ffffff', '#a4f3ff', '#37536e', '#5a7f9d')


# ---------------------------------------------------------------------------------------------------------- spawn eggs
EGG = ['................',
       '......####......',
       '....########....',
       '...##########...',
       '...##########...',
       '..############..',
       '..############..',
       '..############..',
       '..############..',
       '..############..',
       '..############..',
       '..############..',
       '...##########...',
       '...##########...',
       '.....######.....',
       '................']


def egg(name, base, spots, features):
    """An egg in the mob's colours, wearing its most recognisable parts. features: rows overlaid on the 16x16 egg."""
    img, r = canvas(), random.Random(zlib.crc32(name.encode()))
    n = _noise(name, 0.95, 1.05)
    for y, row in enumerate(EGG):
        for x, ch in enumerate(row):
            if ch == '#':
                light = 1.12 - 0.030 * max(0, x - 5) - 0.028 * max(0, y - 4)
                dot(img, x, y, _tint(base, light * n[y, x]))
    body = [(x, y) for y, row in enumerate(EGG) for x, ch in enumerate(row) if ch == '#']
    for colour, count in spots:
        for _ in range(count):
            x, y = r.choice(body)
            for dx, dy in ((0, 0), (1, 0), (0, 1)):
                if (x + dx, y + dy) in body and r.random() < 0.8:
                    dot(img, x + dx, y + dy, _tint(colour, n[y, x]))
    outline(img, _tint(base, 0.38))
    rows, key = features
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '.':
                dot(img, x, y, key[ch])
    return img


B = '................'
EGGS = {
    'reindeer': ('#8a6242', [('#a98360', 7), ('#6b4930', 5)], ([
        '.c.c........c.c.', '.ccc..c..c..ccc.', '...cc.c..c.cc...', '....ccc..ccc....', B, B,
        '....kw....kw....', B, '......nnnn......', '......nRrn......', '......nnnn......', B, '....rrrrrrrr....', '.......yy.......'],
        dict(c='#d9c39a', k='#1c120c', w='#ffffff', n='#c9a882', R='#e2362f', r='#b3272c', y='#f2c544'))),
    'festive_llama': ('#efe3cb', [('#d8c6a4', 6)], ([
        '..tt........tt..', '..pt........tp..', B, B, '....k......k....', B, '......mmmm......', '......mkkm......', B,
        '..RRRRRRRRRRRR..', '..GyGGyGGyGGyG..', '..RRRRRRRRRRRR..', '...yGyyGyyGyy...'],
        dict(t='#cdb78f', p='#d79a94', k='#21160f', m='#c3a77c', R='#c62f34', G='#2f8a49', y='#f1c64c'))),
    'festive_snow_golem': ('#f4f9fc', [('#d6e6f0', 7)], ([
        '.....KKKKKK.....', '.....KKKKKK.....', '.....RRRRRR.....', '...KKKKKKKKKK...', B, '.....kk..kk.....', '.....kk..kk.....',
        '.......OOoo.....', B, '..RRRRRRRRRRRR..', '...RRgRRgRRRR...', '..........RRg...', '......kk..RR....'],
        dict(K='#20222b', R='#c93237', g='#2f8a49', k='#23262e', O='#f0862a', o='#c96416'))),
    'nutcracker_golem': ('#c22f35', [('#a0242c', 6)], ([
        '....KKKKKKKK....', '....KKKyyKKK....', '....KKyYYyKK....', '....KKKyyKKK....', '....yyyyyyyy....', '...ffffffffff...',
        '...ffkffffkff...', '...fffwwwwfff...', '...fwwffffwwf...', '..yyyyyyyyyyyy..', '.......yy.......', '..yyy..yy..yyy..',
        '.......yy.......'],
        dict(K='#1d1c24', y='#efc049', Y='#fff0a8', f='#f0c49a', k='#241610', w='#ffffff'))),
    'ice_walker': ('#a9cfe2', [('#7fb2cf', 7), ('#d8eff8', 5)], ([
        '................', '......cccc......', '....cccccccc....', '...cc......cc...', '...c........c...', B, '....EE....EE....',
        '....eE....Ee....', B, B, '...cc......cc...', '..cccc....cccc..', '...cccc..cccc...', '...c.cc..cc.c...'],
        dict(c='#3b4a63', E='#5ff4ff', e='#ffffff'))),
    'ice_archer': ('#cfeaf5', [('#a3d2e8', 7)], ([
        B, B, B, B, B, '....DD....DD....', '....DE....ED....', B, '.......DD.......', '.....DwDwDw.....', B,
        '...dddddddddd...', '.....d.dd.d.....', '....dddddddd....'],
        dict(D='#2c5b82', E='#7df3ff', d='#6ba7c9', w='#ffffff'))),
    'frost_wraith': ('#42566f', [('#5b7694', 7), ('#2f3f55', 5)], ([
        B, '......dddd......', '....dddddddd....', '...dd......dd...', B, '....EEE..EEE....', '....eEE..EEe....', '.....E....E.....',
        B, '......kkkk......', '......kkkk......', '..s..........s..', '..ss.s....s.ss..', '...ss.s..s.ss...'],
        dict(d='#23303f', E='#6ff6ff', e='#ffffff', k='#131b26', s='#8fc3da'))),
    'snowball_goblin': ('#5f8fd0', [('#4a74b4', 6), ('#83aee4', 4)], ([
        '........RRRw....', '......RRRRww....', '....RRRRRR......', '...wwwwwwwwww...', '...wwwwwwwwww...', B, '.bb.YYk..kYY.bb.',
        '.bbbYYk..kYYbbb.', '..b..........b..', '.....kkkkkk.....', '.....kwkwkk.....'],
        dict(R='#cf3236', w='#ffffff', b='#7aa6e0', Y='#ffe45c', k='#14203a'))),
    'goblin_foreman': ('#5f8fd0', [('#4a74b4', 6), ('#83aee4', 4)], ([
        '......yyyy......', '....yyYYYYyy....', '...yyyYkkYyyy...', '..yyyyyyyyyyyy..', B, B, '.bb.YYk..kYY.bb.',
        '.bbbYYk..kYYbbb.', '..b..........b..', '.....kkkkkk.....', '.....kwkwkk.....', '....mmm..mmm....', '....mmm..mmm....'],
        dict(y='#a8833a', Y='#cda656', w='#ffffff', b='#7aa6e0', k='#14203a', m='#5a2b2c'))),
    'glacial_foreman': ('#8fc8e2', [('#c4e8f4', 7), ('#5f9fc4', 5)], ([
        '.w...w.ww.w...w.', '.lw..wlwwlw..wl.', '..ll.llllll.ll..', '...llllllllll...', '...DDDDDDDDDD...', '....EE....EE....', B, '.....wkkkkw.....',
        '.....wkkkkw.....', B, '....aaaaaaaa....', '....aaaaaaaa....', '.....aaaaaa.....'],
        dict(w='#f2fdff', l='#d2f0f9', D='#28557c', E='#eaffff', k='#132a42', a='#4b3024'))),
    'frost_pillager': ('#8d979c', [('#767f86', 6)], ([
        '.hh..........hh.', '.h.h........h.h.', '...IIIIIIIIII...', '...IIIIiiIIII...', '....bbbbbbbb....', '...kE.nnn.Ek....',
        '....bb.nn.bb....', '....bb.nn.bb....', '.......nn.......', B, '..ffffffffffff..', '..CCfCCffCCfCC..', '...CCCCCCCCCC...',
        '...CCCCkkCCCC...'],
        dict(h='#d8f2fb', I='#343c47', i='#6c7b8a', b='#2f79c4', E='#a4ecff', k='#13161b', n='#a3adb0', f='#c8bda9', C='#28303b'))),
    'frost_brute': ('#5d9ccb', [('#8cc5e6', 7), ('#3d739f', 5)], ([
        '.w....w..w....w.', '.lw..wl..lw..wl.', '..l..l....l..l..', B, '...DDDDDDDDDD...', '....EE....EE....', B, '.....wkkkkw.....',
        '.....wkkkkw.....', B, '..IIIIIIIIIIII..', '..I.I.I..I.I.I..'],
        dict(w='#f2fdff', l='#a9def3', D='#28557c', E='#c5fbff', k='#132a42', I='#39434f'))),
    'rimehorn': ('#858c8e', [('#6d7476', 7), ('#a2a8a8', 4)], ([
        '.....l...l......', '....ll..lll.....', '...DDDDDDDDDD...', '.hh.DDDDDDDD.hh.', 'hHhhDDDDDDDDhhHh', 'hH.hDsssssssh.Hh', 'hH..DEDDDDED..Hh', '.Hh..DDDDDD..hH.',
        '..HhkkkkkkkkhH..', '...hkNkkkkNkh...', '....tkkkkkkt....', '....t......t....'],
        dict(l='#9fd2e6', D='#4a5459', h='#b6cccf', H='#8fa9b0', s='#c9cfcf', E='#6ff0ff', k='#343c42', N='#14181c', t='#e2e6e2'))),
    'lobber': ('#35544a', [('#2a443c', 7), ('#456a5d', 4)], ([
        '....BBBBBBBB....', '...BBBBBBBBBB...', '...bbBBBBBBbb...', '...wBwwBBwwBw...', B, '.lLl.EE..EE.....', '.LLL.eE..Ee.....', 'lLlLl...........',
        'LLlLL.kkkkkk....', 'LlLLl...........', 'lLLlL.cccccccc..', 'LLlLL.cccccccc..', '.LLL...cccccc...'],
        dict(B='#6a5145', b='#523d34', w='#dbeaf0', l='#c3e4f0', L='#86b6cc', E='#5ff4ff', e='#e8ffff', k='#1c2f29', c='#4a3a33'))),
    'frost_corsair': ('#2c4249', [('#1b2a30', 7), ('#5f858a', 4)], ([
        '......hhhh......', '..s..hhhhhh..s..', '.shhhhhhhhhhhhs.', '..shhhhhhhhhhs..', '...bbbbbbbbbb...', '...gggggggggg...', '...gkEkggkkkg...', '...gkkgggkEkg...',
        '....ggkkkkgg....', '.....iiiiii.....', '......i.i.......', B, '....ssssssss....', '...B...ss...B...'],
        dict(h='#161f25', s='#c3d3d5', b='#766540', g='#6d9297', k='#14252a', E='#7ff0f0', i='#9fd2e6', B='#bda669'))),
    'frost_pirate_captain': ('#1f343b', [('#132027', 7), ('#3b5a63', 4)], ([
        '.........ww.....', '.....hhhh.ww....', '.G..hhhhhhhw..G.', '.hGGhhhhhhhhGGh.', '..hhhhhhhhhhhh..', '....gggggggg....', '....kEkggkEk....', '...iiiiggiiii...',
        '...iwiiiiiiwi...', '....iiwiiwii....', '....iiiiiiii....', '.....iiwiii.....', '......iiii......', '.......ii.......'],
        dict(h='#141c22', w='#e0eae9', G='#bd9c50', g='#6d9297', k='#14252a', E='#8ff6f2', i='#a5d5e6'))),
    'buried_one': ('#5a5452', [('#46413f', 7), ('#6d6663', 5)], ([
        '....hhhhhhhh....', '...hhhHHhhhhh...', '...hHhhhhhHhh...', '...hskkskkssh...', '...hskkskkshh...', '..hhsskskssh....', '..hhskkkkksh....', '...hskkkkkshh...',
        '...h.skkks..h...', '...h........h...', B, '..f...f..f...f..', '..ff.ff..ff.ff..'],
        dict(h='#9aa19e', H='#b9c0bc', s='#7b898c', k='#0d0e10', f='#8b9798'))),
    'undead_iceman': ('#5e6b72', [('#49545b', 7), ('#7d9a8c', 4)], ([
        '..w..........w..', '..lw........wl..', '...IIIIIIIIII...', '...IIIIIIIIII...', B, '....EE....EE....', B, '......kkkk......',
        '.....k.kk.k.....', B, '...IIIIIIIIII...', '...I.IIIIII.I...'],
        dict(w='#eafaff', l='#8fd0ea', I='#363d44', E='#58e6ff', k='#1a1f24'))),
    'undead_ice_archer': ('#8a9799', [('#6d797c', 7), ('#a9b7b7', 4)], ([
        B, B, '....IIIIIIII....', '...II......II...', B, '....kk....kk....', '....kE....Ek....', '.......kk.......', '.....kkkkkk.....',
        B, '....rrrrrrrr....', '.....r.rr.r.....', '....rrrrrrrr....'],
        dict(I='#333a40', k='#1b2024', E='#58e6ff', r='#4c575b'))),
    'frost_king': ('#2f4052', [('#4c6d86', 7), ('#1f2c3a', 6)], ([
        '....l..l..l.....', '...ll.lll.ll....', '...mlmmlmmlm....', '...mmmmmmmmmm...', B, '....EE....EE....', '.....E....E.....', B,
        '....llllllll....', '...l.ll..ll.l...', '......l..l......', B, '..mm........mm..', '...mm......mm...'],
        dict(l='#a9cbdc', m='#6f9bb6', E='#7fd6e2'))),
    'santa_claus': ('#8f3530', [('#7a2a27', 7), ('#a34740', 4)], ([
        B, B, B, '..wwwwwwwwwwww..', '..wwwwwwwwwwww..', '....ssssssss....', '....ks.ss.sk....', '....ssnnnnss....', '...wwwwwwwwww...',
        '...wwwwwwwwww...', '....wwwwwwww....', '.....wwwwww.....', '..bbbbyybbbbbb..'],
        dict(w='#dcdbd4', s='#c08f76', k='#2b2f36', n='#b0745f', b='#2c2420', y='#c0a05a'))),
    'workshop_elf': ('#46653c', [('#35502f', 7), ('#587a4b', 4)], ([
        '........yy......', '.......gg.......', B, B, '...yyyyyyyyyy...', '....ssssssss....', '.s..ks.ss.sk..s.', '.ss.ssnnnnss.ss.', '..s.ssnnnnss.s..',
        '....ssssssss....', '...y..y..y..y...', B, '....bbbyybbb....'],
        dict(y='#c0a05a', g='#35502f', s='#c08f76', k='#2b3a2a', n='#b0785f', b='#4a3320'))),
    'gilded_warden': ('#6f5630', [('#8f7140', 6), ('#4d3b20', 5)], ([
        '...y..y..y..y...', '...yyyyyyyyyy...', '...IIIIIIIIII...', '...IIIIiiIIII...', '...kkkkiikkkk...', '...kEEkiikEEk...',
        '...IIIIiiIIII...', '...I.I.ii.I.I...', '...II.IiiI.II...', B, '..CCCCCCCCCCCC..', '..CC..yyyy..CC..', '...C..yccy..C...',
        '.......yy.......'],
        dict(y='#d8bc7c', I='#9a7a40', i='#c2a260', k='#1c1309', E='#ffd88a', C='#5a1c28', c='#fff0c8'))),
    'fallen_arch_deacon': ('#1f2831', [('#313d48', 7), ('#141a21', 5)], ([
        '.......ll.......', '......mmmm......', '.....mmggmm.....', '....mmmggmmm....', '....gggggggg....', '....ssssssss....', '....kksssskk....',
        '....sEsnnsEs....', '....sssnnsss....', '....ssssssss....', '...gggggggggg...', '..g...g..g...g..', '......g..g......', '......g..g......'],
        dict(l='#cfe6ee', m='#33475a', g='#8f7a4c', s='#8b979f', n='#a3aeb4', k='#333f4a', E='#7ff0ff'))),
    'weeping_frost_statue': ('#7398b5', [('#8fb0c8', 8), ('#58799a', 6)], ([
        B, B, '.....hhhhhh.....', '....hkkkkkkh....', '....hkaaaakh....', '....hEaaaaEh....', '....hTaaaaTh....', '....hTaaaaTh....', '....hTakkaTh....', '.....h.aa.h.....',
        '....h......h....'],
        dict(h='#4f6f8c', k='#20344a', a='#a5c2d4', E='#8df2ff', T='#def4fb'))),
    'raccoon': ('#8b8781', [('#a29d95', 7), ('#6f6b67', 5)], ([
        B, '...gg......gg...', '...gpg....gpg...', B, '......wwww......', '....wwgffgww....', '...wkkkffkkkw...', '...kkekffkekk...', '...wkkwffwkkw...', '....wwwwwwww....', '......wkkw......', '.......ww.......', B,
        '....k..kk..k....'],
        dict(g='#5d5955', p='#b9a8a2', w='#e2ddd3', f='#a7a199', k='#2b2827', e='#e8e4d8'))),
    'rime_weaver': ('#6f93aa', [('#86a9be', 7), ('#54768e', 6)], ([
        B, '......llll......', '.....pllypl.....', '.....llpply.....', '......lyll......', B, '.d....dddd....d.', '..d..dddddd..d..', '.dd.dEdEEdEd.dd.', 'd...dddddddd...d', '..dd.dddddd.dd..', '.d....i..i....d.', 'd..d..i..i..d..d',
        '..d..........d..'],
        dict(l='#cbb9e4', p='#b09bd0', y='#eddb9f', d='#2f4a60', E='#a9f1ff', i='#dff3f9'))),
    'gift_mimic': ('#8c2229', [('#a5313a', 7), ('#6f1a22', 5)], ([
        '..rrrrgyrrrrrr..', '..rrrrgyrrrrrr..', '..RRRRGYRRRRRR..', '..kikkikkikkik..', '..kikkkkkkkkik..', '..keekkkkkkeek..', '..kkeekkkkeekk..', '..rrrrgyrrrrrr..', '..rrrrgyrrrrrr..',
        '..rrrrgyrrrrrr..', '.i....gy......i.', '.i.i..g.....i.i.'],
        dict(r='#a92c34', R='#74191f', g='#c79a3c', y='#e0bd5c', G='#9a7430', Y='#b08b3a', k='#0f1828', i='#b4d8e4', e='#a5eef6'))),
    'tin_sentry': ('#8b9198', [('#a5abb1', 7), ('#6f757c', 6)], ([
        B, B, '....IIIIIIII....', '...IIiiiiiiII...', '...IiIIIIIIiI...', '...IIIIIIIIII...', '...IkkkIIkkkI...', '...IkkkIIkkkI...', '...IIIkIIkIII...',
        '...IIIkkkkIII...', '...III.kk.III...', '...II......II...'],
        dict(I='#c3c8cc', i='#e2e6e8', k='#15181c'))),
    'runaway_parcel': ('#2f6b2f', [('#3f8040', 7), ('#245525', 5)], ([
        B, '...rrrgyrrrrr...', '...rrrgyrrrrr...', '...RRRGYRRRRR...', '...rrrgyrrrrr...', '...rrrgyrrrrr...', '...rrrgyrrrrr...', '...rrrgyrrrrr...', '.....s....s.....', '.....s....s.....',
        '...bbb..bbb.....', '...bbb..bbb.....'],
        dict(r='#a92c34', R='#74191f', g='#c79a3c', y='#e0bd5c', G='#9a7430', Y='#b08b3a', s='#c9c0ac', b='#5a4030'))),
    'tallow_mimic': ('#cdac74', [('#e0c591', 7), ('#a88552', 5)], ([
        '....o...o.......', '....w...w..o....', '....w...w..w....', '...wwwwwwwwww...', '..wwwwwwwwwwww..', '..wkkwwwwwwkkw..', '..kook.ww.kook..',
        '..wkkwwwwwwkkw..', '..wwwwwwwwwwww..', '..wwwkkkkkkwww..', '..w.wk....kw.w..', '..w..w.ww.w..w..'],
        dict(o='#ffb54a', w='#efdcb4', k='#4a2f1a'))),
    'labyrinth_warden': ('#39424e', [('#4c5867', 6), ('#2a313b', 5)], ([
        '...y..y..y..y...', '...yyyyyyyyyy...', '...IIIIIIIIII...', '...IIIIiiIIII...', '...kkkkiikkkk...', '...kEEkiikEEk...',
        '...IIIIiiIIII...', '...I.I.ii.I.I...', '...II.IiiI.II...', B, '..CCCCCCCCCCCC..', '..CC..yyyy..CC..', '...C..yccy..C...',
        '.......yy.......'],
        dict(y='#86c9e4', I='#566373', i='#8393a5', k='#10151b', E='#63f0ff', C='#25476b', c='#dffaff'))),
}


# ------------------------------------------------------------------------------------------------------- status icon
def chilled_icon():
    img = canvas(18, 18)
    for a in range(6):
        ang = math.pi / 3 * a + math.pi / 6
        for i in range(1, 8):
            x, y = 8.5 + math.cos(ang) * i, 8.5 + math.sin(ang) * i
            dot(img, round(x), round(y), '#c9f3ff' if i < 6 else '#ffffff')
            if i in (4, 6):
                for s in (-1, 1):
                    b = ang + s * 1.05
                    dot(img, round(x + math.cos(b) * 1.6), round(y + math.sin(b) * 1.6), '#7fc9ec')
    dot(img, 8, 8, '#ffffff'); dot(img, 9, 9, '#ffffff'); dot(img, 8, 9, '#ffffff'); dot(img, 9, 8, '#ffffff')
    return outline(img, '#24517c')
