"""The Glacial War Chest as a rig: a dark iron-bound strongbox after concept 8, drawn on Minecraft's own pixel grid.

Muted on purpose: worn grey iron over near-black panels, and the only colour is a 2x2 frost gem on each clasp.
`chest.py <out.png>` renders it without starting the game.
"""
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "mobs"))
from PIL import Image  # noqa: E402
from riglib import C, Rig, _dump, mix  # noqa: E402

IRON = [C(c) for c in ("#5d6464", "#6f7777", "#808888", "#929a99", "#a3abaa", "#b4bcba")]
DARK = [C(c) for c in ("#232226", "#2a292e", "#323238", "#3a3b42", "#454950")]
WORN = C("#545f66")
GEM = dict(a=C("#a9d3dc"), b=C("#5fa6c4"), c=C("#4a8fb2"), d=C("#336f92"))
SIDES = ("right", "front", "left", "back")


def iron(f):
    """Plain worn iron: a lit top edge, a shaded bottom edge and no hard outline."""
    f.material(IRON[1:5], grain=0.55, fall=0.9, top=0.6)
    for n in SIDES:
        a = getattr(f, n)
        if a.shape[0] > 2:
            for x in range(a.shape[1]):
                a[0, x] = IRON[5] if f.rng.random() < 0.6 else IRON[4]
                a[-1, x] = IRON[0] if f.rng.random() < 0.7 else IRON[1]


def strap(f):
    """A band four pixels wide: light rims and a darker groove down the middle."""
    f.material(IRON[2:5], grain=0.5, fall=0.6, top=0.4)
    for n in ("front", "back", "top"):
        a = getattr(f, n)
        for y in range(a.shape[0]):
            a[y, 0] = IRON[5 if f.rng.random() < 0.5 else 4]
            for x in range(1, a.shape[1] - 1):
                a[y, x] = IRON[1 if f.rng.random() < 0.6 else 2]
            a[y, -1] = IRON[4 if f.rng.random() < 0.6 else 3]


def rail(f):
    f.material(IRON[1:5], grain=0.7, fall=0.3, top=0.4)
    for n in SIDES:
        a = getattr(f, n)
        for x in range(a.shape[1]):
            if f.rng.random() < 0.45:
                a[0, x] = IRON[5]
            a[-1, x] = IRON[0]


def boards(f):
    """Near-black panels with a few scuffs where the paint has worn to the metal."""
    f.material(DARK[:4], grain=0.75, fall=0.7, top=0.5)
    for n in SIDES + ("top",):
        a = getattr(f, n)
        h, w = a.shape[:2]
        for _ in range(h * w // 60):
            y, x = int(f.rng.integers(0, h)), int(f.rng.integers(0, w))
            for i in range(int(f.rng.integers(2, 5))):
                if x + i < w:
                    a[y, x + i] = DARK[4] if f.rng.random() < 0.7 else WORN


def end(f):
    """The end of the chest: an iron frame around a dark panel. Front and back show the corner strap."""
    strap(f)
    for n in ("right", "left"):
        a = getattr(f, n)
        frame = a.copy()
        f.material(DARK[:4], grain=0.6, fall=0.8, faces=[n])
        h, w = a.shape[:2]
        top, low = (3, h - 3) if h > 12 else (0, h - 3)
        for y in range(h):
            for x in range(w):
                if not (4 <= x < w - 4 and top <= y < low):
                    a[y, x] = IRON[0] if y == h - 1 else frame[y, x]
        a[top, 4:w - 4] = DARK[0]


def front(f):
    """The dark front between the end straps, with rime in the two lower corners."""
    boards(f)
    h, w = f.front.shape[:2]
    if h > 10:
        ice = dict(a=GEM["a"], b=mix(GEM["a"], GEM["b"], 0.5))
        f.stamp("front", 0, 8, ["b....", ".a...", ".ba.."], ice)
        f.stamp("front", w - 5, 8, ["....b", "...a.", "..ab."], ice)
        for x in (1, w - 4):
            f.stamp("front", x, 4, ["n..", ".w.", "..n"] if x == 1 else ["..n", ".w.", "n.."], dict(n=DARK[0], w=WORN))


def clasp(f):
    iron(f)
    h, w = f.front.shape[:2]
    x, y = (w - 2) // 2, h - 3
    f.stamp("front", x, y, ["ab", "cd"], GEM)
    f.stamp("back", x, y, ["ab", "cd"], GEM)


def lock(f):
    iron(f)
    f.front[1:-1, 1:-1] = IRON[3]
    for _ in range(9):
        f.front[int(f.rng.integers(1, 7)), int(f.rng.integers(1, 7))] = IRON[int(f.rng.integers(2, 5))]
    for y, x in ((1, 1), (1, 6), (6, 1), (6, 6)):
        f.front[y, x] = IRON[0]
    f.stamp("front", 3, 2, ["kk", "kk", "gk", "kk"], dict(k=C("#141316"), g=C("#1f1e22")))


def hasp(f):
    iron(f)
    f.stamp("front", 1, 1, ["dddd", "dddd", "dddd", "dddd", "dddd"], dict(d=IRON[1]))


def chest(name="glacial_war_chest", seed=8, more=None):
    """`more` may put something into the open chest; tools/works/chest.py builds another one on this frame."""
    rig = Rig(name, width=128, seed=seed)
    base = rig.bone("base")
    for z in (-10, 8):
        base.cube((-15, 0, z), (30, 15, 2), front)
    base.cube((-15, 0, -8), (30, 1, 16), boards)
    lid = rig.bone("lid", pivot=(0, 15, 10))
    for z in (-10, 8):
        lid.cube((-15, 15, z), (30, 7, 2), front)
    lid.cube((-15, 23, -6), (30, 2, 12), boards)
    for bone, y, h in ((base, 0, 3), (base, 13, 2), (lid, 15, 3)):
        for z in (-11, 10):
            bone.cube((-15, y, z), (30, h, 1), rail, inflate=-0.02)
    slope = math.degrees(math.atan2(3, 4))

    def shoulders(x, w, out, paint):
        """The two sloping shoulders of the lid. A 3-4-5 triangle, so the pixels stay whole."""
        for s in (-1, 1):
            z, y = s * (10 + out), 22 + out
            lid.cube((x, y - 2, min(z, z - 5 * s)), (w, 2, 5), paint, rot=(-s * slope, 0, 0), pivot=(0, y, z))
    shoulders(-15, 30, 0, boards)
    for x in (-19, 15):
        base.cube((x, 0, -11.5), (4, 15, 23), end)
        lid.cube((x, 15, -11.5), (4, 8, 23), end)
        lid.cube((x, 23, -7.5), (4, 3, 15), strap)
        lid.cube((x, 23, -9.5), (4, 1, 19), iron, inflate=-0.03)
        shoulders(x, 4, 1.5, strap)
    for x in (-10, 6):
        for z in (-11.5, 9.5):
            base.cube((x, 0, z), (4, 15, 2), strap)
            lid.cube((x, 15, z), (4, 8, 2), strap)
        lid.cube((x, 24, -7.5), (4, 2, 15), strap)
        shoulders(x, 4, 1.5, strap)
    for x in (-19.5, -10.5, 5.5, 14.5):
        for z in (-12.5, 10.5):
            base.cube((x, 0, z), (5, 4, 2), clasp, inflate=0.02)
            base.cube((x, 11, z), (5, 4, 2), clasp, inflate=0.02)
            lid.cube((x, 15, z), (5, 5, 2), clasp, inflate=0.02)
    latch = rig.bone("lock", pivot=(0, 14, -12))
    latch.cube((-4, 4, -13.5), (8, 8, 2), lock)
    for x in (-3, 2):
        latch.cube((x, 12, -13), (1, 3, 1), iron)
    latch.cube((-2, 15, -13), (4, 1, 1), iron)
    lid.cube((-3, 14, -12), (6, 7, 1), hasp)
    lid.cube((-1, 13, -13.5), (2, 4, 2), iron)
    if more:
        more(rig, base, lid)
    return rig.bake()


def export(assets, rig=None):
    """Geometry for client/RigMesh.java, and the texture."""
    rig = (rig or chest()).settle()
    _dump(f"{assets}/rigs/{rig.name}.json", rig.geometry())
    Image.fromarray(rig.texture).save(f"{assets}/textures/entity/{rig.name}.png")


if __name__ == "__main__":
    r = chest()
    r.sheet(sys.argv[1], poses=(None, dict(lid=(-70, 0, 0))), views=((0, 8), (32, 22), (90, 4)), scale=11)
    print(r.tw, r.th, len(r.bones), r.zfights())
