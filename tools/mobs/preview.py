"""Render rigs to PNG without starting the game: preview.py <out dir> [rig names...]"""
import importlib
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

SETS = ('wildlife', 'legion', 'garrison', 'citadel', 'keeper', 'warband', 'haunts', 'crew', 'presents', 'orchard')


def rigs(wild=True):
    """All of them by name; those of the lands (tools/mobs/wild) too, unless somebody writes them himself."""
    out = {}
    for s in SETS:
        if os.path.exists(os.path.join(os.path.dirname(os.path.abspath(__file__)), s + '.py')):
            for f in importlib.import_module(s).ALL:
                out[f.__name__] = f
    if wild:
        import wildkit
        for land in wildkit.lands():
            for name, one in land.CREATURES.items():
                out[name] = one['rig']
    return out


if __name__ == '__main__':
    out, names = sys.argv[1], sys.argv[2:]
    for n, f in rigs().items():
        if names and n not in names:
            continue
        r = f().bake()
        idle = r.anims.get('misc.idle')
        r.sheet(f'{out}/{n}.png', poses=(idle.pose(0) if idle else None,), scale=8, hide=('nose_red', 'saddle'))
        print(n, f'{r.tw}x{r.th}', len(r.bones), 'bones', sum(len(b.cubes) for b in r.bones), 'cubes')
        for pair, area in r.zfights().items():
            print('   z-fight', area, pair)
