"""The clothes of the people of Almond Gulch: felt hat, sheepskin coat to the calf, waistcoat, neckerchief, a sprig of holly in the hatband. Grown up, small and undead."""
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageColor

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent / "textures"))
import soft  # noqa: E402


def ramp(*stops):
    """Seven close tones through the given colours."""
    c = np.array([ImageColor.getrgb(s)[:3] for s in stops], float)
    at = np.linspace(0, len(stops) - 1, 7)
    return [tuple(int(round(np.interp(a, range(len(stops)), c[:, k]))) for k in range(3)) for a in at]


COAT = ramp("#3b281b", "#5c4029", "#7d5b3a", "#93703f")
FELT = ramp("#3a2a20", "#5a4230", "#77583f")
WOOL = ramp("#8f7c5e", "#c1ae8a", "#e2d5b6")
VEST = ramp("#26352a", "#3a4f3b", "#52694c")
SHIRT = ramp("#9a8c74", "#c9bb9d", "#ddd1b6")
CLOTH = ramp("#571c1c", "#8a2c28", "#a9443a")
JEANS = ramp("#2f2820", "#463c30", "#5b4f3f")
HIDE = ramp("#55381f", "#84592f", "#a87a45")
BOOT = ramp("#22160f", "#3a2618", "#50361f")
BRASS, DARK_BRASS, LEAF, BERRY = "#c79a3f", "#8a6428", "#4a7043", "#a5342c"


class Sheet:
    def __init__(self, size=(64, 64), worn=False):
        self.im, self.worn = Image.new("RGBA", size), worn

    def put(self, x, y, colour):
        if colour is None:
            self.im.putpixel((x, y), (0, 0, 0, 0))
            return
        c = np.array(ImageColor.getrgb(colour)[:3] if isinstance(colour, str) else colour, float)
        if self.worn:  # out in the weather for weeks: greyer, greener, darker
            c = (c * 0.72 + c.mean() * 0.28) * (0.80, 0.86, 0.78)
        self.im.putpixel((x, y), tuple(int(round(k)) for k in c) + (255,))

    def face(self, x, y, w, h, tones, light=0.0, round_=1.0, fall=0.8, folds=0.0, name=""):
        """One side of a box: brighter where it bulges to the viewer, darker toward its edges and its foot, with folds that hang down."""
        weave = soft.noise(f"canyon.{x}.{y}.{w}.{h}.{name}", "v" if h > 5 else "h", (h, w))
        hang = soft.noise(f"canyon.fold.{x}.{y}.{name}", "v", (1, max(w, 2)))[0]
        for q in range(h):
            for p in range(w):
                side = abs((p + 0.5) / w * 2 - 1)
                v = 3 + light + round_ * (0.75 - 1.7 * side ** 2) - fall * (q / max(1, h - 1) - 0.4) + weave[q, p] * 0.95 + folds * hang[p] * (0.35 + q / h)
                self.put(x + p, y + q, tones[int(np.clip(round(v), 0, 6))])

    def rows(self, x, y, *rows, **key):
        for q, row in enumerate(rows):
            for p, k in enumerate(row):
                if k == " ":
                    self.put(x + p, y + q, None)
                elif k != ".":
                    self.put(x + p, y + q, key[k])


def box(s, u, v, w, h, d, tones, faces="tbrflk", **how):
    at = {"t": (u + d, v, w, d), "b": (u + d + w, v, w, d), "r": (u, v + d, d, h), "f": (u + d, v + d, w, h), "l": (u + d + w, v + d, d, h), "k": (u + 2 * d + w, v + d, w, h)}
    for f in faces:
        s.face(*at[f], tones, light={"t": 0.5, "b": -1.5, "r": -0.6, "l": -0.6, "k": -0.2, "f": 0.3}[f], **how)


def hat(s):
    # The crown: four rows of felt over a leather band, pinched in front and creased along the top.
    s.face(40, 0, 8, 8, FELT, light=0.7, round_=0.8, fall=-0.6)
    for y in range(1, 8):
        s.put(43, y, FELT[1 if y < 7 else 2]); s.put(44, y, FELT[2])
        s.put(42, y, FELT[5]); s.put(45, y, FELT[4])
    for x, light in ((32, -0.5), (40, 0.4), (48, -0.5), (56, 0)):
        s.face(x, 8, 8, 3, FELT, light=light, round_=0.9, fall=0.6)
        for p in range(8):
            s.put(x + p, 11, BOOT[4 if 1 < p < 6 else 3])
    s.put(41, 8, FELT[2]); s.put(46, 8, FELT[2]); s.put(43, 9, FELT[2]); s.put(44, 9, FELT[3])
    s.put(43, 11, BRASS); s.put(44, 11, DARK_BRASS)
    s.rows(49, 9, "g..g", "ggrg", ".rg.", g=LEAF, r=BERRY)  # holly at the left side of the band
    # The brim: its front is the last row, the sides curl up into the light.
    weave = soft.noise("canyon.brim", "h", (16, 16))
    for q in range(16):
        cut = (4, 2, 1, 1, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 2, 4)[q]
        for p in range(16):
            if not cut <= p < 16 - cut:
                continue
            edge = min(p, 15 - p)
            v = 2.6 + (1.9 if edge == cut else 1.0 if edge == cut + 1 else 0) + (0.7 if q > 12 else 0) - (1.5 if 3 < p < 12 and 3 < q < 12 else 0) + weave[q, p] * 0.8
            s.put(31 + p, 48 + q, FELT[int(np.clip(round(v), 0, 6))])


def adult(undead=False):
    s = Sheet(worn=undead)
    hat(s)
    # Underneath: a wool shirt, a waistcoat with brass buttons, the neckerchief knotted in front.
    box(s, 16, 20, 8, 12, 6, VEST, round_=0.7)
    for y in range(26, 31):
        for x in range(25, 29):
            if abs(x - 26.5) < 2.4 - (y - 26) * 0.45:
                s.put(x, y, SHIRT[4 if x < 28 else 3])
    for y in (31, 33, 35):
        s.put(26, y, BRASS)
        s.put(27, y - 1, VEST[1]); s.put(27, y, VEST[1])
    # Trousers and boots.
    box(s, 0, 22, 4, 12, 4, JEANS, round_=0.6)
    for x in range(0, 16, 4):
        s.face(x, 34, 4, 4, BOOT, light=0.8, round_=0.7, fall=1.0, name="boot")
    for x in range(16):
        s.put(x, 34, BOOT[5 if x % 4 in (1, 2) else 4])
    s.put(13, 36, DARK_BRASS); s.put(14, 36, BRASS)
    # The coat: open in front, sheepskin turned out along the edges, collar and hem.
    s.face(6, 38, 8, 6, WOOL, light=0.4, round_=0.5)
    for x, y, w, light in ((0, 44, 6, -0.5), (6, 44, 8, 0.3), (14, 44, 6, -0.5), (20, 44, 8, 0.1)):
        s.face(x, y, w, 20, COAT, light=light, round_=0.9, fall=1.1, folds=0.9, name="coat")
        s.face(x, 44, w, 2, WOOL, light=light + 0.3, round_=0.5, fall=1.4, name="collar")
        s.face(x, 62, w, 2, WOOL, light=light - 0.5, round_=0.4, fall=1.0, name="hem")
    for y in range(44, 64):
        inner = 1 if y < 47 else 2 if y < 54 else 1  # where the belt holds it together it closes
        for p in range(8):
            if inner < p < 7 - inner:
                s.put(6 + p, y, None)
        s.put(6 + inner, y, WOOL[4 if y % 3 else 3]); s.put(13 - inner, y, WOOL[3 if y % 3 else 2])
    for y in (47, 48):
        s.put(20 + 3, y, COAT[1]); s.put(20 + 4, y, COAT[2])
    for y in range(55, 62):  # the slit behind, for the saddle
        s.put(23, y, COAT[0]); s.put(24, y, COAT[1 if y % 2 else 2])
    for x in list(range(0, 28)):  # belt with a brass buckle
        if x in (9, 10):
            continue
        s.put(x, 54, HIDE[2 if x % 5 else 1]); s.put(x, 55, HIDE[1])
    for x in range(8, 12):
        s.put(x, 54, HIDE[3]); s.put(x, 55, HIDE[1])
    s.rows(9, 53, "bb", "bd", "dd", b=BRASS, d=DARK_BRASS)
    for x in (1, 15):  # patch pockets
        s.rows(x, 56, "hhhh", "....", "....", h=COAT[1])
        s.rows(x, 57, "llll", "l..l", "dddd", l=COAT[5], d=COAT[1])
    # The neckerchief lies over coat and waistcoat.
    s.rows(6, 44, "crrrrrrd", ".crccrd.", "...rd...", c=CLOTH[2], r=CLOTH[4], d=CLOTH[1])
    for x in (0, 14, 20):
        for p in range(8 if x == 20 else 6):
            s.put(x + p, 44, CLOTH[2 if p % 3 else 3])
    s.rows(22, 45, "crrd", ".cd.", c=CLOTH[2], r=CLOTH[4], d=CLOTH[1])
    # Sleeves and gloves.
    long_ = 12 if undead else 8
    s.face(48, 22, 4, 4, COAT, light=0.8); s.face(52, 22, 4, 4, HIDE, light=-0.4)
    for x, light in ((44, -0.4), (48, 0.5), (52, -0.4), (56, 0)):
        s.face(x, 26, 4, long_, COAT, light=light, round_=0.8, fall=1.0, folds=0.5, name="sleeve")
        cuff = 26 + long_ - (4 if undead else 2)
        s.face(x, cuff, 4, 1, WOOL, light=light, round_=0.5, name="cuff")
        s.face(x, cuff + 1, 4, 3 if undead else 1, HIDE, light=light, round_=0.6, name="glove")
    if not undead:
        box(s, 40, 38, 8, 4, 4, HIDE, round_=0.6)
        for x in (44, 51):
            for y in range(42, 46):
                s.put(x, y, COAT[2 if y < 45 else 1])
        for y in range(42, 46):  # one glove tucked behind the other
            s.put(47, y, HIDE[2 if y == 42 else 1]); s.put(48, y, HIDE[4 if y < 45 else 3])
    else:
        rng = np.random.default_rng(5)
        for x in range(0, 28):  # hem and sleeves in rags
            for y in range(63 - int(rng.integers(0, 5)), 64):
                s.put(x, y, None)
        for x in range(44, 60):
            for y in range(38 - int(rng.integers(0, 3)), 38):
                s.put(x, y, None)
        for x, y in ((3, 51), (4, 51), (4, 52), (16, 58), (25, 50), (25, 51), (26, 51), (21, 60), (46, 29), (57, 31), (58, 31), (36, 57), (33, 60), (34, 60)):
            s.put(x, y, None)
    return s.im


def child(undead=False):
    """A hat a size too large, a poncho, small boots."""
    s = Sheet(worn=undead)
    s.face(7, 30, 8, 7, FELT, light=0.7, round_=0.8, fall=-0.6)
    for y in range(31, 37):
        s.put(10, y, FELT[1]); s.put(11, y, FELT[2])
    for x, w, light in ((0, 7, -0.5), (7, 8, 0.4), (15, 7, -0.5), (22, 8, 0)):
        s.face(x, 37, w, 3, FELT, light=light, round_=0.8, fall=0.5)
        for p in range(w):
            s.put(x + p, 40, BOOT[4])
    s.put(10, 40, BRASS); s.put(11, 40, DARK_BRASS)
    weave = soft.noise("canyon.small brim", "h", (12, 14))
    for part in (0, 1):
        for q in range(12):
            for p in range(14):
                v = (3.0 if part == 0 else 1.2) + (1.6 if p in (0, 13) else 0.8 if p in (1, 12) else 0) + (0.6 if q > 9 else 0) + weave[q, p] * 0.8
                corner = (p in (0, 13)) and (q in (0, 11))
                s.put(12 + 14 * part + p, 45 + q, None if corner else FELT[int(np.clip(round(v), 0, 6))])
    for x, w in ((0, 12), (12, 14), (26, 12), (38, 14)):
        for p in range(w):
            s.put(x + p, 57, FELT[4 if 0 < p < w - 1 else 5])
    box(s, 0, 15, 4, 5, 3, SHIRT, round_=0.5)
    for x, w, light in ((16, 3, -0.4), (19, 4, 0.4), (23, 3, -0.4), (26, 4, 0)):  # poncho with one woven stripe and a fringe
        s.face(x, 24, w, 6, COAT, light=light, round_=0.6, fall=0.8)
        for p in range(w):
            s.put(x + p, 24, CLOTH[3 if p % 2 else 4]); s.put(x + p, 27, WOOL[4 if (x + p) % 2 else 2])
            if (x + p) % 2:
                s.put(x + p, 29, None)
    s.face(19, 21, 4, 3, CLOTH, light=0.2)
    for u in (0, 8):
        box(s, u, 23, 2, 3, 2, JEANS, round_=0.3)
        for x in range(u, u + 8):
            s.put(x, 26, BOOT[3]); s.put(x, 27, BOOT[2])
    for u in (36, 16):
        box(s, u, 15, 2, 4, 2, COAT, round_=0.4)
        for x in range(u, u + 8):
            s.put(x, 20, HIDE[3 if x % 2 else 4])
    box(s, 24, 17, 4, 2, 2, HIDE, round_=0.4)
    return s.im


if __name__ == "__main__":
    import io
    import zipfile

    import figure
    JAR = Path.home() / ".gradle/caches/neoformruntime/artifacts/minecraft_26.4.1_client.jar"
    z = zipfile.ZipFile(JAR)
    van = lambda p: Image.open(io.BytesIO(z.read("assets/minecraft/textures/entity/" + p))).convert("RGBA")
    out = Path(sys.argv[1]); out.mkdir(parents=True, exist_ok=True)
    kw = dict(size=(330, 400), scale=10.5)
    figure.sheet(out / "canyon.jpg", [(figure.VILLAGER, [van("villager/villager.png"), adult()]), (figure.VILLAGER, [van("villager/villager.png"), van("villager/type/savanna.png")])], **kw)
    figure.sheet(out / "canyon2.jpg", [(figure.ZOMBIE_VILLAGER, [van("zombie_villager/zombie_villager.png"), adult(True)]), (figure.BABY, [van("villager/villager_baby.png"), child()])], **kw)
    flat = Image.new("RGB", (1200, 400), (90, 110, 90))
    for i, im in enumerate((adult(), child(), adult(True))):
        big = im.resize((384, 384), 0)
        flat.paste(big, (8 + i * 400, 8), big)
    flat.save(out / "canyon_flat.png")
