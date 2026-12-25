"""The two presents that are alive. Both wear the very paper of the gift blocks, so that one of them among others is a present and nothing else."""
import os

import numpy as np
from PIL import Image

import riglib
from riglib import C, Rig, ramp

BLOCKS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src', 'main', 'resources', 'assets', 'frostbound', 'textures', 'block')
WRAPS = ('red', 'green', 'blue', 'gold')
RIBBON = {'red': '#e5c25a', 'green': '#c94a4a', 'blue': '#dfe6ee', 'gold': '#b8434a'}
ICE = ramp('#4c7896', '#7fb0c9', '#b4d8e4', '#e2f2f4', n=6)
DARK = ramp('#0b1220', '#141f33', '#22324a', n=4)


def mix(a, b, t):
    """riglib's, for pixels that come out of a picture: those are bytes, and bytes run over."""
    return riglib.mix(a if isinstance(a, str) else tuple(int(v) for v in a), b, t)


def paper(wrap, part):
    return np.array(Image.open(os.path.join(BLOCKS, f'{wrap}_gift_block_{part}.png')).convert('RGBA'))


def ribbon_of(wrap):
    """The four shades of the band as the block has them, from the side of the parcel."""
    side = paper(wrap, 'side')
    return [tuple(int(v) for v in side[8, x]) for x in range(6, 10)]


def lid(wrap, inside=True):
    side, top = paper(wrap, 'side'), paper(wrap, 'top')

    def paint(f):
        for name in ('front', 'back', 'left', 'right'):
            getattr(f, name)[:] = side[:4]
        f.top[:] = top
        if inside:
            f.material(DARK, grain=.5, faces=('bottom',))
            for x in range(16):                                                                                    # the paper is folded over the edge, and rimed where the breath goes by
                for y, k in ((0, 0), (15, 15)):
                    f.bottom[y, x] = mix(side[3, x], ICE[4], .35 if f.rng.random() < .5 else .1)
                    f.bottom[x, y] = mix(side[3, x], ICE[4], .35 if f.rng.random() < .5 else .1)
        else:
            f.bottom[:] = C(DARK[1])
    return paint


def gift_mimic(wrap='red'):
    """A present on four legs of ice. The lid is a jaw, the ribbon a tongue, and there is something in the dark in there that looks back. Asleep it is a gift block to the pixel."""
    r = Rig('gift_mimic', 128, seed=211, visible=(3, 3))
    side, bottom = paper(wrap, 'side'), paper(wrap, 'bottom')
    body = r.bone('root').bone('body', (0, 5, 0))

    def wall(cols, outer):
        """One wall of the box: paper outside, dark inside, rime on the edge."""
        def paint(f):
            f.material(DARK, grain=.6, fall=1.6)
            for name in ('left', 'right') if outer in ('front', 'back') else ('front', 'back'):
                edge = getattr(f, name)
                edge[:] = side[4:16, :1]
            getattr(f, outer)[:] = side[4:16, cols]
            for y in range(f.top.shape[0]):
                for x in range(f.top.shape[1]):
                    f.top[y, x] = f.pick(ICE[3:]) if f.rng.random() < .45 else mix(side[4, 1], DARK[2], .25)
        return paint
    body.cube((-8, 5, -8), (16, 12, 1), wall(slice(0, 16), 'front'))
    body.cube((-8, 5, 7), (16, 12, 1), wall(slice(0, 16), 'back'))
    body.cube((-8, 5, -7), (1, 12, 14), wall(slice(1, 15), 'right'))
    body.cube((7, 5, -7), (1, 12, 14), wall(slice(1, 15), 'left'))

    def floor(f):
        f.material(DARK, grain=.6)
        f.bottom[:] = bottom[1:15, 1:15]
    body.cube((-7, 5, -7), (14, 5, 14), floor)

    # whoever lives in there
    dweller = body.bone('dweller', (0, 10, 0))
    dweller.cube((-6, 11.5, -4), (12, 10, 6), lambda f: f.material(DARK, grain=.7, fall=1.2, streak=.4).stamp('front', 1, 1, [
        'c........c',
        'eec....cee',
        '.eec..cee.'], {'e': '#c9f6f8', 'c': '#4f9db8'}, glow='ec'))

    def ice(f):
        f.material(ICE, grain=.8, fall=1.4, streak=.8)
    jaw = body.bone('lid', (0, 17, 8))
    jaw.cube((-8, 17, -8), (16, 4, 16), lid(wrap))
    for i, (x, z, thick, long) in enumerate(((-6.7, -6.8, 2, 6.4), (-4, -6.9, 1, 3.4), (-2.2, -6.8, 1, 4.4), (.2, -6.9, 1, 2.8), (2.1, -6.8, 1, 4), (4.8, -6.8, 2, 7), (-6.9, -3.4, 1, 4.2), (-6.9, .4, 1, 2.6), (5.9, -3, 1, 4.6), (5.9, 1.2, 1, 2.4))):
        if thick == 2:                                                                                             # an icicle: broad where it hangs, and then for a long time nothing but a point
            jaw.cube((x, 14, z), (2, 3, 2), ice, share='fang')
        jaw.cube((x + (thick - 1) / 2 + .02 * i, 17 - long, z + (thick - 1) / 2), (1, 4, 1), ice, share='tip', inflate=-.1 if thick == 2 else -.04)
        if long < 4.05 and thick == 1:
            continue
        jaw.cube((x + (thick - 1) / 2 + .02 * i, 16.6 - long, z + (thick - 1) / 2), (1, 3, 1), ice, share='point', inflate=-.26)
    for i, (x, z, high) in enumerate(((-4.9, -6.9, 1.6), (-.7, -6.9, 1), (3.5, -6.9, 1.8), (-6.9, -5, 1.4), (5.9, -4.8, 1.2))):
        body.cube((x, 14 + high, z), (1, 3, 1), ice, share='nib', inflate=-.02 * i)

    # the band has come loose from the parcel, and it is wet
    band = ribbon_of(wrap)

    def ribbon(tail):
        def paint(f):
            for a in (f.front, f.back, f.top):
                for y in range(a.shape[0]):
                    for x in range(min(4, a.shape[1])):
                        a[y, x] = mix(band[x], '#5a3a34', .22) if f.rng.random() < .85 else mix(band[x], '#8fb8cc', .4)
            if tail:                                                                                               # cut like a swallow's tail, frozen stiff at the ends
                for a in (f.front, f.back):
                    a[-1, 1:3] = 0
                    a[-1, 0] = a[-1, 3] = C(ICE[4])
                    a[-2, 0] = a[-2, 3] = mix(band[0], ICE[3], .5)
        return paint
    tongue = body.bone('tongue', (1, 17.4, -2), (0, 9, 0))
    tongue.cube((-1, 17.4, -10), (4, 0, 8), ribbon(False))
    second = tongue.bone('tongue2', (1, 17.4, -10), (0, 0, -7))
    second.cube((-1, 9.4, -10), (4, 8, 0), ribbon(False))
    second.bone('tongue3', (1, 9.4, -10.12), (0, 0, 13)).cube((-1, 0.4, -10.12), (4, 9, 0), ribbon(True))

    for name, sx, sz in (('fr', -1, -1), ('fl', 1, -1), ('hr', -1, 1), ('hl', 1, 1)):
        yaw = {(-1, -1): 40, (1, -1): -40, (-1, 1): 140, (1, 1): -140}[(sx, sz)]
        at = (sx * 5.5, 7, sz * 5.5)
        leg = body.bone('leg_' + name, at, (0, yaw, 0)).bone('thigh_' + name, at, (-38, 0, 0))
        leg.cube((at[0] - 1, at[1] - 1, at[2] - 9), (2, 2, 9), ice, share='thigh')
        knee = (at[0], at[1], at[2] - 8.5)
        shin = leg.bone('shin_' + name, knee, (26, 0, 0))
        shin.cube((knee[0] - 1, knee[1] - 5.2, knee[2] - 1), (2, 6, 2), ice, share='shin', inflate=-.06)
        shin.cube((knee[0] - .5, knee[1] - 12, knee[2] - .5), (1, 7, 1), ice, share='claw')

    legs, tiny = ('fr', 'fl', 'hr', 'hl'), (.01, .01, .01)
    # --- asleep: down on the snow, everything drawn in. Now and then it breathes.
    a = r.anim('misc.lurk', 9.0, True)
    a.pos('body', (0, (0, -5, 0)), (9, (0, -5, 0))).pos('dweller', (0, (0, -7, 0)), (9, (0, -7, 0)))
    a.rot('lid', (0, (0, 0, 0)), (7.2, (0, 0, 0)), (7.7, (-2.2, 0, 0)), (8.1, (-1.6, 0, 0)), (8.6, (0, 0, 0)), (9, (0, 0, 0)))
    a.scale('tongue', (0, tiny), (9, tiny))
    for leg in legs:
        a.scale('leg_' + leg, (0, tiny), (9, tiny))
    # --- awake
    a = r.anim('misc.idle', 3.2, True)
    a.wave('lid', (5, 0, 0), base=(-27, 0, 0)).wave('body', (0, .5, 0), channel='position').wave('body', (0, 0, 1.6), phase=.25).wave('dweller', (0, .6, 0), phase=.4, channel='position')
    a.wave('tongue2', (7, 0, 0), base=(6, 0, 0)).wave('tongue3', (12, 0, 0), phase=.2, base=(-8, 0, 0))
    a = r.anim('move.walk', .56, True)
    a.wave('lid', (9, 0, 0), base=(-26, 0, 0), cycles=2).wave('body', (0, .8, 0), channel='position', cycles=2).wave('body', (0, 0, 4)).wave('tongue2', (14, 0, 0), base=(16, 0, 0)).wave('tongue3', (18, 0, 0), phase=.25)
    for leg, phase in zip(legs, (0, .5, .5, 0)):
        a.wave('leg_' + leg, (0, 24, 0), phase=phase).wave('thigh_' + leg, (13, 0, 0), phase=phase + .25, base=(-6, 0, 0))
    a = r.anim('misc.open', .7)
    a.rot('lid', (0, (0, 0, 0)), (.16, (-78, 0, 0)), (.42, (-52, 0, 0)), (.7, (-27, 0, 0))).pos('body', (0, (0, -5, 0)), (.2, (0, 2.5, 0)), (.45, (0, 0, 0)), (.7, (0, 0, 0)))
    a = r.anim('attack.bite', .6)
    a.rot('lid', (0, (-27, 0, 0)), (.16, (-74, 0, 0)), (.27, (0, 0, 0)), (.38, (-4, 0, 0)), (.6, (-27, 0, 0)))
    a.rot('body', (0, (0, 0, 0)), (.16, (-16, 0, 0)), (.27, (20, 0, 0)), (.6, (0, 0, 0))).pos('body', (0, (0, 0, 0)), (.16, (0, 1.5, 3)), (.27, (0, 1, -7)), (.6, (0, 0, 0)))
    a.rot('tongue2', (0, (6, 0, 0)), (.16, (70, 0, 0)), (.3, (-10, 0, 0)), (.6, (6, 0, 0))).pos('dweller', (0, (0, 0, 0)), (.16, (0, 1, 0)), (.24, (0, -6, 0)), (.38, (0, -6, 0)), (.6, (0, 0, 0)))
    return r


def runaway_parcel(wrap='red'):
    """The same paper on two legs in borrowed boots. It has no teeth and no plans beyond the next hill."""
    r = Rig('runaway_parcel', 128, seed=223, visible=(2, 2))
    side, bottom = paper(wrap, 'side'), paper(wrap, 'bottom')
    sock, boot = ramp('#8e8676', '#c9c0ac', '#e6dfcd', n=4), ramp('#33241a', '#5a4030', '#7d5b43', n=4)
    body = r.bone('root').bone('body', (0, 6, 0))

    def box(f):
        for name in ('front', 'back', 'left', 'right'):
            getattr(f, name)[:] = side[4:16]
        f.bottom[:] = bottom
        f.top[:] = C(DARK[1])
    body.cube((-8, 6, -8), (16, 12, 16), box)
    body.bone('lid', (0, 18, 8)).cube((-8, 18, -8), (16, 4, 16), lid(wrap, False))
    for s, sx in (('r', -1), ('l', 1)):
        leg = r.by_name['root'].bone('leg_' + s, (sx * 3.5, 7, 0))
        leg.cube((sx * 3.5 - 1, 2, -1), (2, 5, 2), lambda f: f.material(sock, grain=.5, fall=.4), share='sock')
        leg.cube((sx * 3.5 - 2, 0, -4), (4, 3, 6), lambda f: f.material(boot, grain=.5, fall=.5).rows(0, 1, sock[1:]), share='boot', mirror=sx > 0)
    a = r.anim('misc.idle', 1.6, True)
    a.wave('lid', (3, 0, 0), base=(-4, 0, 0)).wave('body', (0, .4, 0), channel='position', cycles=2).wave('body', (0, 7, 0))
    a = r.anim('move.walk', .4, True)
    a.wave('leg_r', (58, 0, 0)).wave('leg_l', (58, 0, 0), phase=.5).wave('body', (0, 1.2, 0), channel='position', cycles=2).wave('body', (0, 0, 7), base=(7, 0, 0)).wave('lid', (9, 0, 0), base=(-9, 0, 0), cycles=2)
    return r


ALL = [gift_mimic, runaway_parcel]
