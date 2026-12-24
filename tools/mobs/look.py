"""One rig in one pose from chosen sides: look.py <out.png> <rig> [animation] [seconds] [yaw,yaw,...]"""
import sys

from preview import rigs

out, name = sys.argv[1:3]
anim, at = sys.argv[3] if len(sys.argv) > 3 else 'misc.idle', float(sys.argv[4]) if len(sys.argv) > 4 else 0
views = [int(v) for v in sys.argv[5].split(',')] if len(sys.argv) > 5 else [0, 35, -35]
r = rigs()[name]().bake()
r.sheet(out, poses=(r.anims[anim].pose(at),), views=tuple((v, 10) for v in views), scale=8)
