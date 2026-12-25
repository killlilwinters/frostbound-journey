"""What the iron golem of the canyon wears: a felt hat with a rolled brim, a duster coat to the shins, a belt. It fits on vanilla's iron golem, whose bones it shares.

`duster.py <out.png>` draws it on the golem without starting the game; `duster.py --export` writes the rig and the texture into the resources.
"""
import io
import json
import sys
import zipfile
from pathlib import Path

import numpy as np
from PIL import Image

HERE = Path(__file__).resolve().parent
sys.path[:0] = [str(HERE), str(HERE.parent / "mobs")]
import canyon  # noqa: E402
import soft  # noqa: E402
from riglib import Rig  # noqa: E402

COAT = canyon.ramp("#36261a", "#533b27", "#6f5136", "#87643f")
FELT = canyon.ramp("#33251b", "#51392a", "#6d5039")
LINING, HIDE, BOOT = canyon.WOOL, canyon.HIDE, canyon.BOOT
BRASS, DARK, TIN = (199, 154, 63, 255), (138, 100, 40, 255), (188, 190, 184, 255)


def cloth(a, tones, name, light=0.0, bulge=0.8, fall=0.8, folds=0.0, grain=0.85):
    """One side of a box, painted the way the villagers' clothes are."""
    h, w = a.shape[:2]
    if not h or not w:
        return
    weave = soft.noise("duster." + name, "v" if h > 5 else "h", (h, w))
    hang = soft.noise("duster.fold." + name, "v", (1, max(2, w)))[0]
    if w > 6:  # folds are two pixels wide on something this large
        hang = (hang + np.roll(hang, 1)) / 1.5
    for q in range(h):
        for p in range(w):
            side = abs((p + 0.5) / w * 2 - 1)
            v = 3 + light + bulge * (0.75 - 1.7 * side ** 2) - fall * (q / max(1, h - 1) - 0.4) + weave[q, p] * grain + folds * hang[p] * (0.4 + q / h)
            a[q, p] = (*tones[int(np.clip(round(v), 0, 6))], 255)


SHADE = dict(front=0.3, back=0, right=-0.4, left=-0.4, top=0.7, bottom=-1.6)


def dress(f, tones, name, **how):
    for side in f.NAMES:
        cloth(getattr(f, side), tones, name + "." + side, light=SHADE[side], **{**how, **({} if side in ("front", "back", "left", "right") else dict(fall=0, folds=0))})


def edge(a, column, tones, name):
    cloth(a[:, column:column + 1], tones, name, bulge=0, fall=1.0, light=0.4)


def torso(f):
    dress(f, COAT, "torso", folds=0.5)
    front = f.front
    for y in range(f.h):  # it hangs open; the lapels turn back over the chest
        gap = 3 if y < 3 else 4
        front[y, 9 - gap:9 + gap] = 0
        for p in ((9 - gap - 2, 9 - gap - 1) if y < 8 else (9 - gap - 1,)):
            front[y, p] = (*HIDE[3 if (p + y) % 3 else 2], 255)
        for p in ((9 + gap, 9 + gap + 1) if y < 8 else (9 + gap,)):
            front[y, p] = (*HIDE[2 if (p + y) % 3 else 1], 255)
    front[8, 3] = front[8, 14] = (*HIDE[1], 255)
    for p, q in ((14, 3), (13, 4), (14, 4), (15, 4), (14, 5)):  # a tin star
        front[q, p] = TIN if (p, q) != (15, 4) and (p, q) != (14, 5) else (150, 152, 146, 255)
    f.top[2:, 4:14] = 0  # the neck
    f.top[:2, 5:13] = [[(*COAT[2], 255)] * 8, [(*COAT[1], 255)] * 8]
    f.bottom[:] = 0
    f.back[0, :] = [(*COAT[5], 255)] * f.w
    for p in range(2, 16):  # the yoke
        f.back[4 if 5 < p < 12 else 3, p] = (*COAT[1], 255)
    f.back[5:, 8] = [(*COAT[1], 255)] * (f.h - 5)
    f.back[5:, 9] = [(*COAT[4], 255)] * (f.h - 5)


def tail(right):
    def paint(f):
        dress(f, COAT, "tail" + str(right), folds=1.1, fall=1.2, bulge=0.5)
        f.top[:] = 0
        f.bottom[:] = 0
        inner = f.left if right else f.right
        inner[:] = 0
        a = f.front if right else f.front[:, ::-1]  # from the outside inward
        a[:, 6:] = 0
        for y in range(f.h):
            a[y, 5] = (*HIDE[(2 if right else 1) + (y % 3 > 0)], 255)
        b = f.back[:, ::-1] if right else f.back
        b[:, f.w - 1] = [(*COAT[1 if y % 4 else 2], 255) for y in range(f.h)]
        for s in (f.front, f.back, f.right, f.left):
            for p in range(s.shape[1]):
                if s[-1, p, 3]:
                    s[-1, p] = (*COAT[0 if p % 3 else 1], 255)
                    s[-2, p] = (*COAT[1 if p % 2 else 2], 255)
        out = f.right if right else f.left  # a flap pocket
        out[5, 2:7] = (*COAT[5], 255); out[6, 2:7] = (*COAT[3], 255); out[7, 2:7] = (*COAT[0], 255)
        out[6, 4] = BRASS
    return paint


def sleeve(f):
    dress(f, COAT, "sleeve", folds=0.6, fall=1.1)
    f.bottom[:] = 0
    for s in f.sides():
        s[1, :] = [(*COAT[1], 255)] * s.shape[1]


def cuff(f):
    dress(f, COAT, "cuff", bulge=0.6, fall=0.6)
    f.top[:] = 0
    f.bottom[:] = 0
    for s in f.sides():
        s[0, :] = [(*COAT[5], 255)] * s.shape[1]
        s[-1, :] = [(*COAT[0], 255)] * s.shape[1]
    f.right[1, 2] = f.left[1, 3] = BRASS


def belt(f):
    dress(f, HIDE, "belt", bulge=0.4, fall=1.2, grain=0.5)
    f.top[:] = 0
    f.bottom[:] = 0
    for s in f.sides():
        s[-1, :] = [(*BOOT[4 if p % 4 else 3], 255) for p in range(s.shape[1])]
    f.front[:, 3:6] = [[BRASS, BRASS, DARK], [BRASS, (*BOOT[2], 255), DARK], [DARK, DARK, DARK]][:f.h]


def crown(f):
    dress(f, FELT, "crown", bulge=0.9, fall=0.7, grain=0.55)
    f.bottom[:] = 0
    for s in f.sides():
        for p in range(s.shape[1]):
            s[-2, p] = (*BOOT[5 if 1 < p < s.shape[1] - 2 else 4], 255)
            s[-1, p] = (*BOOT[3], 255)
    for y, x in ((0, 1), (0, 6), (1, 2), (1, 5)):  # pinched in front
        f.front[y, x] = (*FELT[1], 255)
    f.front[-2:, 3:5] = [[BRASS, DARK], [DARK, DARK]]
    f.top[:, 3:5] = [[(*FELT[0], 255), (*FELT[1], 255)]] * f.d


def ridge(f):
    dress(f, FELT, "ridge", bulge=0.5, fall=0)
    f.bottom[:] = 0


def brim(f):
    dress(f, FELT, "brim", bulge=-0.5, grain=0.7)
    f.top[-1, :] = [(*FELT[5 if p % 4 else 4], 255) for p in range(f.w)]
    f.top[0, :] = [(*FELT[4], 255)] * f.w
    for s in (f.top, f.bottom):
        for x in (0, f.w - 1):
            s[0, x] = 0
    f.front[:] = [[(*FELT[5 if p % 5 else 4], 255) for p in range(f.w)]] * f.h


def roll(f):
    dress(f, FELT, "roll", bulge=0.2, grain=0.6)
    f.top[:, :] = [[(*FELT[5 if (x + z) % 4 else 4], 255) for x in range(f.w)] for z in range(f.d)]


def coat(golem=None):
    r = Rig("duster_coat", 128, seed=88, visible=(4, 4))
    head, body = r.bone("head", None, (0, 31, -2)), r.bone("body", None, (0, 31, 0))
    ra, la = r.bone("right_arm", None, (0, 31, 0)), r.bone("left_arm", None, (0, 31, 0))
    rl, ll = r.bone("right_leg", None, (-4, 13, 0)), r.bone("left_leg", None, (5, 13, 0))
    if golem is not None:
        def skin(u, v):
            def paint(f):
                w, h, d = f.w, f.h, f.d
                for name, (x, y) in dict(right=(0, d), front=(d, d), left=(d + w, d), back=(2 * d + w, d), top=(d, 0), bottom=(d + w, 0)).items():
                    a = getattr(f, name)
                    a[:] = golem[v + y:v + y + a.shape[0], u + x:u + x + a.shape[1]]
            return paint
        head.cube((-4, 33, -7.5), (8, 10, 8), skin(0, 0)).cube((-1, 32, -9.5), (2, 4, 2), skin(24, 0))
        body.cube((-9, 21, -6), (18, 12, 11), skin(0, 40)).cube((-4.5, 16, -3), (9, 5, 6), skin(0, 70), inflate=0.5)
        ra.cube((-13, 3.5, -3), (4, 30, 6), skin(60, 21))
        la.cube((9, 3.5, -3), (4, 30, 6), skin(60, 58))
        rl.cube((-7.5, 0, -3), (6, 16, 5), skin(37, 0))
        ll.cube((1.5, 0, -3), (6, 16, 5), skin(60, 0), mirror=True)
    # Hat. The brim stands above the eyes, its sides are rolled up.
    head.cube((-4, 41, -7.5), (8, 5, 8), crown, inflate=0.7)
    head.cube((-4, 46.2, -7), (3, 1, 7), ridge, inflate=0.3, share="ridge").cube((1, 46.2, -7), (3, 1, 7), ridge, inflate=0.3, share="ridge", mirror=True)
    head.cube((-7, 40.3, -13), (14, 1, 19), brim)
    head.cube((-10, 40.3, -11), (3, 1, 15), roll, rot=(0, 0, 30), pivot=(-7, 40.3, -4), share="roll").cube((7, 40.3, -11), (3, 1, 15), roll, rot=(0, 0, -30), pivot=(7, 40.3, -4), share="roll", mirror=True)
    # Coat: the body, a tail for each leg, sleeves with turned-back cuffs.
    body.cube((-9, 21, -6), (18, 12, 11), torso, inflate=0.55)
    body.cube((-4.5, 18, -3), (9, 3, 6), belt, inflate=1.0)
    rt, lt = body.bone("right_tail", (-4, 21, 0)), body.bone("left_tail", (4, 21, 0))
    rt.cube((-9, 4, -5), (9, 17, 10), tail(True), inflate=0.35)
    lt.cube((0, 4, -5), (9, 17, 10), tail(False), inflate=0.35)
    for bone, x, m in ((ra, -13, False), (la, 9, True)):
        bone.cube((x, 14.5, -3), (4, 19, 6), sleeve, inflate=0.6, mirror=m, share="sleeve")
        bone.cube((x, 12, -3), (4, 4, 6), cuff, inflate=0.95, mirror=m, share="cuff")
    return r.bake()


def export():
    res = HERE.parents[1] / "src/main/resources/assets/frostbound"
    r = coat().settle()
    (res / "rigs/duster_coat.json").write_text(json.dumps(r.geometry(), separators=(",", ":")) + "\n", encoding="utf8", newline="\n")
    path = res / "textures/entity/iron_golem/duster_coat.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    Image.fromarray(r.texture).save(path)


if __name__ == "__main__":
    if sys.argv[1] == "--export":
        export()
    else:
        jar = zipfile.ZipFile(Path.home() / ".gradle/caches/neoformruntime/artifacts/minecraft_26.4.1_client.jar")
        skin = np.array(Image.open(io.BytesIO(jar.read("assets/minecraft/textures/entity/iron_golem/iron_golem.png"))).convert("RGBA"))
        r = coat(skin)
        step = dict(right_leg=(24, 0, 0), left_leg=(-24, 0, 0), right_tail=(15, 0, 0), left_tail=(-15, 0, 0), right_arm=(-20, 0, 0), left_arm=(16, 0, 0))
        r.sheet(sys.argv[1], poses=(None, step), views=((25, 12), (-70, 8), (190, 14)), scale=9)
        print(r.tw, r.th, r.zfights())
