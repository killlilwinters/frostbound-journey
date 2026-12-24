"""The Confectioner's Treasury Chest: the frame of the Legion's war chest in gilded brass over dark chocolate boards, heaped with gold.

`chest.py <out.png>` renders it without starting the game; `chest.py --export` writes the rig and the texture into the resources.
"""
import importlib.util
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
spec = importlib.util.spec_from_file_location("war_chest", HERE.parent / "outpost" / "chest.py")
war = importlib.util.module_from_spec(spec)
spec.loader.exec_module(war)
C = war.C

war.IRON = [C(c) for c in ("#76582a", "#8d6c38", "#a28148", "#b5945a", "#c5a76d", "#d8bf88")]
war.DARK = [C(c) for c in ("#38241a", "#432c20", "#4e3528", "#593e30", "#674a3a")]
war.WORN = C("#75553f")
war.GEM = dict(a=C("#f0e6dc"), b=C("#c96a63"), c=C("#b5524e"), d=C("#8a3436"))                        # a drop of peppermint on each clasp
COIN = [C(c) for c in ("#9c7430", "#b48a3e", "#c79d4c", "#d6b062", "#e4c57e", "#f0d99c")]


def front(f):
    """Boards with a thin gilded scroll in the lower corners."""
    war.boards(f)
    h, w = f.front.shape[:2]
    if h > 10:
        gilt = dict(a=war.IRON[4], b=war.IRON[2])
        f.stamp("front", 1, 7, ["ab...", "a.a..", "ab.a.", ".aaab"], gilt)
        f.stamp("front", w - 6, 7, ["...ba", "..a.a", ".a.ba", "baaa."], gilt)


war.front = front


def heap(f):
    """Coins seen from above: small round tones, a lighter rim here and there."""
    f.material(COIN[1:5], grain=1.0, fall=0.3, top=0.3)
    for n in ("top",) + war.SIDES:
        a = getattr(f, n)
        for _ in range(a.shape[0] * a.shape[1] // 14):
            y, x = int(f.rng.integers(0, a.shape[0])), int(f.rng.integers(0, a.shape[1]))
            a[y, x] = COIN[5]
            if y + 1 < a.shape[0]:
                a[y + 1, x] = COIN[1]


def truffle(f):
    f.material([C(c) for c in ("#4b2c1c", "#5d3a26", "#704a33")], grain=0.7, fall=0.8, top=0.5)
    f.top[0, :] = COIN[3]


def hoard(rig, base, lid):
    gold = rig.bone("hoard")
    gold.cube((-14, 1, -8), (28, 13, 16), heap)
    gold.cube((-11, 14, -6), (21, 2, 12), heap)
    gold.cube((-6, 16, -4), (13, 1, 8), heap)
    for x, y, z in ((-13, 14, -5), (6, 16, 1), (-9, 16, 0), (9, 14, -7), (1, 17, -3)):
        gold.cube((x, y, z), (3, 2, 3), truffle)


def chest():
    return war.chest("confectioner_treasury_chest", 21, hoard)


if __name__ == "__main__":
    r = chest()
    if sys.argv[1] == "--export":
        war.export(str(HERE.parents[1] / "src/main/resources/assets/frostbound").replace("\\", "/"), r)
    else:
        r.sheet(sys.argv[1], poses=(None, dict(lid=(-70, 0, 0))), views=((0, 8), (32, 22), (90, 4)), scale=11)
        print(r.tw, r.th, len(r.bones), r.zfights())
