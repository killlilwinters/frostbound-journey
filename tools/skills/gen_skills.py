"""The window of the winter skills: vanilla's gray panel, and in it a night over snowy hills that stays quiet behind the icons. And the signpost where a path
parts, and small pictures for the skills that no thing of the game stands for.

    gen_skills.py            writes the textures
    gen_skills.py <folder>   writes them there, enlarged as well, to look at
"""
import math, pathlib, random, sys
from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parents[2]
OUT = ROOT / 'src/main/resources/assets/frostbound/textures/gui'
W, H = 378, 196
X, Y, IW, IH = 8, 18, 362, 154          # the picture inside its sunken edge; SkillScreen knows these numbers too

def mix(a, b, t): return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))

def panel(size=(W, H)):
    """The gray of every vanilla container: a black line with cut corners, white light from the upper left, dark gray below."""
    im = Image.new('RGBA', (512, 256)); p = im.load(); w, h = size
    for y in range(h):
        for x in range(w):
            d = [x, y, w - 1 - x, h - 1 - y]                       # left, top, right, bottom
            c = min(d[0], d[2]) + min(d[1], d[3])
            if c < 2: continue
            if min(d) == 0 or c == 2: col = (0, 0, 0)
            elif d[0] <= 2 and d[3] > 2 and d[1] > 0 or d[1] <= 2 and d[2] > 2: col = (255, 255, 255)
            elif d[2] <= 2 or d[3] <= 2: col = (85, 85, 85)
            else: col = (198, 198, 198)
            p[x, y] = (*col, 255)
    return im

def smooth(rng, n, step):
    """Soft hills: random heights, joined with a cosine."""
    knots = [rng.random() for _ in range(n // step + 3)]
    out = []
    for i in range(n):
        k, t = divmod(i, step); t = (1 - math.cos(math.pi * t / step)) / 2
        out.append(knots[k] * (1 - t) + knots[k + 1] * t)
    return out

BAYER = [[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]

def ramp(cols, t, x, y):
    """A band of a few colors, the step between two of them broken up a little, the way a painter of pixels does it."""
    t = max(0, min(0.9999, t)) * (len(cols) - 1); i = int(t)
    return cols[i + 1] if (t - i - 0.5) * 2.2 + 0.5 > (BAYER[y % 4][x % 4] + 0.5) / 16 else cols[i]

def night(seed=5):
    rng = random.Random(seed)
    im = Image.new('RGB', (IW, IH)); p = im.load()
    sky = [(25, 30, 56), (29, 35, 64), (34, 41, 73), (39, 48, 82), (45, 56, 91), (52, 65, 99)]
    curtain = smooth(rng, IW, 23)
    for x in range(IW):
        low = 38 + curtain[x] * 26
        for y in range(IH):
            col = ramp(sky, y / 118, x, y)
            up = low - y                                              # an aurora hangs here, hardly brighter than the sky
            if 0 < up < 42:
                glow = min(1, up / 10) * (1 - up / 42) * (0.26 + 0.07 * math.sin(x * 0.4 + curtain[x] * 6))
                col = mix(col, mix((86, 168, 150), (112, 120, 176), up / 42), max(0, glow))
            p[x, y] = col
    for _ in range(120):
        x, y = rng.randrange(IW), int(rng.random() ** 1.5 * 104)
        p[x, y] = mix(p[x, y], (222, 228, 245), rng.choice((.25, .35, .35, .6)))
    ridges = [(106, 14, 47, (57, 70, 105), (64, 78, 114)), (120, 13, 38, (72, 87, 124), (81, 97, 135)), (136, 11, 53, (93, 109, 147), (104, 121, 158))]
    for n, (base, high, step, shade, light) in enumerate(ridges):
        line = smooth(rng, IW, step)
        tops = [round(base - high * line[x]) for x in range(IW)]
        for x in range(IW):
            for y in range(max(0, tops[x]), IH):
                deep = y - tops[x]
                p[x, y] = light if deep < 2 else ramp([light, shade], (deep - 1) / 13, x, y)
        x = rng.randrange(4, 12)
        while x < IW - 4:                                             # firs in loose groups
            for _ in range(rng.choice((1, 2, 3, 3))):
                if x >= IW - 3: break
                fir(p, x, tops[x] + 1, 6 + 3 * n + rng.randrange(3), mix((27, 36, 58), (38, 52, 74), n / 2), light)
                x += 4 + n + rng.randrange(3)
            x += rng.randrange(12, 26)
    return im

def fir(p, x, foot, high, col, snow):
    for i in range(high):
        half = (i % 3 + i // 3 + 1) // 2 + (i > high * .5)
        for dx in range(-half, half + 1):
            q, r = x + dx, foot - high + i
            if 0 <= q < IW and 0 <= r < IH: p[q, r] = mix(col, snow, .45) if dx == -half and i % 3 == 1 else col

def window(inside):
    im = panel(); p = im.load()
    for x in range(X - 1, X + IW + 1):
        p[x, Y - 1] = (55, 55, 55, 255); p[x, Y + IH] = (255, 255, 255, 255)
    for y in range(Y - 1, Y + IH + 1):
        p[X - 1, y] = (55, 55, 55, 255); p[X + IW, y] = (255, 255, 255, 255)
    p[X + IW, Y - 1] = p[X - 1, Y + IH] = (139, 139, 139, 255)
    im.paste(inside, (X, Y))
    return im

# ------------------------------------------------------------------------------------------------------------ small pictures
def draw(rows, colors):
    """One letter, one pixel; a dot is nothing."""
    im = Image.new('RGBA', (len(rows[0]), len(rows)))
    for y, row in enumerate(rows):
        assert len(row) == im.width, (y, row)
        for x, c in enumerate(row):
            if c != '.': im.putpixel((x, y), (*bytes.fromhex(colors[c]), 255))
    return im

WOOD = {'a': '4f3b28', 'b': '6a5036', 'c': '7f6343', 'd': '937650', 'w': 'dfe7ee', 'v': 'bccbd9'}
SIGNPOST = draw([
    '......wvv.......',
    '.....wwwvv......',
    '......bcb.......',
    '..ddddddddddd...',
    '..dcccccccccdd..',
    '..cccbbcccbcccd.',
    '..bcccccccccbb..',
    '..aabbbbbbbba...',
    '......bcb.......',
    '......bca.......',
    '..wvwvvwwvvwv...',
    '..ddddddddddd...',
    '..dcccccccccdd..',
    '..ccbcccbbccccd.',
    '..bcccccccccbb..',
    '..aabbbbbbbba...',
    '......bca.......',
    '......bcb.......',
    '......bca.......',
    '.....wbcav......',
    '...wwwwvvvvv....',
    '..vwvvwwvvvvvv..'], WOOD)

ICONS = {
    # a little iron stove that has put its boots on
    'walking_stove': (['................',
                       '..........gg....',
                       '..........hf....',
                       '....hhhhhhhff...',
                       '...hgggggggffe..',
                       '...ggfffffffee..',
                       '...gfyyoyyofee..',
                       '...gfyoyyoofee..',
                       '...gfoyoorofee..',
                       '...gffrorrffee..',
                       '...ffeeeeeeeed..',
                       '....eeedddddd...',
                       '....bb.....bb...',
                       '....bc.....bc...',
                       '...bbca...bbca..',
                       '...aaaa...aaaa..'], {'d': '3a3b41', 'e': '484a51', 'f': '585b63', 'g': '6b6f78', 'h': '838892', 'y': 'f0c766', 'o': 'dd9445', 'r': 'b5603a', 'a': '4c3626', 'b': '6d4e35', 'c': '86644a'}),
    # a flame with two logs under it
    'fire_keeper': (['................',
                     '........o.......',
                     '.......oo.......',
                     '.......oyo......',
                     '.....r.oyoo.....',
                     '.....oroyyo.r...',
                     '....royyyyooo...',
                     '....oyyzzyyoor..',
                     '....oyzzzzyyor..',
                     '....oyzwwzzyor..',
                     '....royzwwzyr...',
                     '..cc.royzzyr.cb.',
                     '..dccbbrrrbbccb.',
                     '...bdccccccdba..',
                     '..ccbbaaaabbdcb.',
                     '..dba......abba.'], {'r': 'b45a38', 'o': 'd98a42', 'y': 'ecb757', 'z': 'f4d784', 'w': 'fbedbd', 'a': '4a3523', 'b': '654a31', 'c': '7e6041', 'd': 'a4855d'}),
    # a white fox, only its face
    'snow_fox': (['................',
                  '..b..........b..',
                  '..cb........bc..',
                  '..cpb......bpc..',
                  '..cppc....cppc..',
                  '..bccdccccdccb..',
                  '..bcdddddddccb..',
                  '..bcdddddddccb..',
                  '..bckddddddkcb..',
                  '.bccddddddddccb.',
                  '.bcdddddddddccb.',
                  '..bccddddddccb..',
                  '...abcdkkdcba...',
                  '.....abccba.....',
                  '.......aa.......',
                  '................'], {'a': '94a4b6', 'b': 'b3c1cf', 'c': 'cfd9e3', 'd': 'e6ecf1', 'k': '3f4552', 'p': 'c9a2a0'}),
    # a hare that listens
    'keen_ears': (['....bb....bb....',
                   '...bcb....bcb...',
                   '...bpc....cpb...',
                   '...bpc....cpb...',
                   '...bpc....cpb...',
                   '....bpc..cpb....',
                   '....bpc..cpb....',
                   '....abccccba....',
                   '....bcddddcb....',
                   '...bcddddddcb...',
                   '...bckddddkcb...',
                   '...bcddddddcb...',
                   '...abcdppdcba...',
                   '....abddddba....',
                   '.....aabbaa.....',
                   '................'], {'a': '6f5a45', 'b': '8d745a', 'c': 'a98f72', 'd': 'c2ab8d', 'p': 'c79c90', 'k': '2f2722'}),
    # a mitten with a piece of ice on its palm, and not a crack in it
    'steady_hand': (['................',
                     '......iiiii.....',
                     '.....ijjjjjl....',
                     '.....ijijjkl....',
                     '.....ijjjikl....',
                     '.....ijijjkl....',
                     '.gg..ijjjjkl....',
                     'ghhg.lkkkklggg..',
                     'ghhhggllllghhhg.',
                     'fghhhhhhhhhhhhg.',
                     '.fghhhhhhhhhhgvv',
                     '..fgghhhhhhggwwv',
                     '...ffggggggfwvwv',
                     '.....ffffffuwwvv',
                     '...........uvwvu',
                     '............uuu.'], {'f': '7d3f3c', 'g': '97514b', 'h': 'ab665e', 'i': 'd9eaf0', 'j': 'b7d6e2', 'k': '98bfd1', 'l': '7ea8bf', 'w': 'e3dfd6', 'v': 'cbc5b9', 'u': 'a9a294'}),
    # a monster that has just got one
    'face_full_of_snow': (['................',
                           '..eeeeeeeeeeee..',
                           '..eddddddddddc..',
                           '..eddwwwdddddc..',
                           '..edwwwwwdvddc..',
                           '..eowwxwwwwvdc..',
                           '..wwwxxxwwwxdc..',
                           '..wwxxxxxwwwwc..',
                           '..dwwxxxxxwwvc..',
                           '..ddwwwxxwwvdc..',
                           '..dvdwwwwwvddc..',
                           '..ddddwvdvdddb..',
                           '..dckkkkkkkdcb..',
                           '..dcckkkkkccbb..',
                           '..cbbbbbbbbbbb..',
                           '................'], {'b': '3f5a41', 'c': '4d6d4d', 'd': '5f845d', 'e': '73986c', 'k': '2c3b2f', 'o': '2c3b2f', 'w': 'e4ebf1', 'x': 'f4f7f9', 'v': 'bfccd9'}),
    # an arrow with a burning head
    'fire_arrows': (['..........r.....',
                     '.........ro..r..',
                     '........royoro..',
                     '........oyyyor..',
                     '.......royzzyo..',
                     '........oyzwyor.',
                     '........soyyyo..',
                     '.......sbroyor..',
                     '......sba..rr...',
                     '.....sba........',
                     '....sba.........',
                     '.wv.ba..........',
                     '.uwva...........',
                     '..uwv...........',
                     '..vuwv..........',
                     '...v.u..........'], {'r': 'b45a38', 'o': 'd98a42', 'y': 'ecb757', 'z': 'f4d784', 'w': 'eeeae0', 'a': '57402b', 'b': '735739', 's': '92724d', 'v': 'cfcabd', 'u': 'a29d92'}),
    # snow coming down a mountain
    'avalanche': (['................',
                   '.........w......',
                   '........wwv.....',
                   '.......wwvvs....',
                   '......wwwvsss...',
                   '.....wwwwvrss...',
                   '....vwwwvsrrss..',
                   '....wwwwvvsrrs..',
                   '...swwwwwvrrsrs.',
                   '..rwwwwwwvvsrrs.',
                   '..wwxwwwwwvvsrr.',
                   '.wxxxwwxxwwvvsr.',
                   '.wxxwwxxxxwwvvs.',
                   'wwwvwwwxxwwvwwvv',
                   'vwvvvwwvvwvvvvvu',
                   '.uvuuuvuuuvuuu..'], {'r': '5b6371', 's': '727b89', 'w': 'dce5ec', 'x': 'f3f6f9', 'v': 'b9c7d5', 'u': '94a5b8'}),
}

if __name__ == '__main__':
    pictures = {'winter_skills': window(night()), 'skill/signpost': SIGNPOST} | {f'skill/{name}': draw(*what) for name, what in ICONS.items()}
    looks = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else None
    for name, im in pictures.items():
        to = (looks or OUT) / f'{name}.png'; to.parent.mkdir(parents=True, exist_ok=True); im.save(to)
    if looks:
        sheet = Image.new('RGBA', (len(pictures) * 180, 200), (84, 92, 118, 255))
        for i, im in enumerate(list(pictures.values())[1:]):
            big = im.resize((im.width * 10, im.height * 8 if im.height > 16 else im.height * 10), 0); sheet.alpha_composite(big, (i * 180 + 10, 10))
        sheet.save(looks / 'small.png')
    print('wrote', len(pictures), 'textures')
