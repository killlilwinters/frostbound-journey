"""candy_cane_canyon: the creatures of this land. What each entry means stands in tools/mobs/wildkit.py. The Cane Crane is the worked example for all lands."""
from wildkit import *

LAND = 'candy_cane_canyon'

RED, CREAM = ramp('#8f3138', '#ad4247', '#c25c5c', n=4), ramp('#dcd0c8', '#eee5dd', n=3)


def striped(f, first=0):
    """Candy cane all the way round, a slanting stripe every two pixels, as the game would paint it: no line around it, both colors broken."""
    for side, turn in ((f.front, 0), (f.right, 1), (f.back, 0), (f.left, 1)):
        for y in range(side.shape[0]):
            for x in range(side.shape[1]):
                side[y, x] = f.pick(RED[1:3] if (y + x + turn + first) // 2 % 2 else CREAM)
    for flat in (f.top, f.bottom):
        flat[:] = C(CREAM[1])


# ------------------------------------------------------------------------------------------------------ cane crane
def cane_crane():
    r = Rig('cane_crane', 64, seed=411)
    down = ramp('#c3b6b4', '#ddd2ce', '#efe8e3', '#f8f4f0', n=6)
    blush = ramp('#b98486', '#d1a3a2', '#e3c3bf', n=4)
    root = r.bone('root')
    body = root.bone('body', (0, 12, 1))

    def plumage(f):
        f.material(down, grain=.8, fall=1.3)
        for side in (f.left, f.right):                                                    # feathers lie in rows, one over the other
            for y in range(1, side.shape[0], 2):
                for x in range(side.shape[1]):
                    if (x + y // 2) % 3 == 0:
                        side[y, x] = C(f.pick(down[1:3]))
        f.bottom[:] = [[f.pick(down[:2]) for _ in range(f.w)] for _ in range(f.d)]
    body.cube((-3, 11, -4), (6, 6, 9), plumage)
    body.cube((-2, 12, -5), (4, 5, 1), plumage)
    tail = body.bone('tail', (0, 15, 5), (24, 0, 0))
    tail.cube((-2, 13, 4.6), (4, 2, 4), plumage)
    tail.cube((-1.5, 12.5, 8), (3, 2, 2), lambda f: f.material(blush, grain=.8))

    def wing(f):
        plumage(f)
        for side in (f.left, f.right, f.top, f.bottom):                                   # the long feathers at the end have been in the syrup
            back = side[:, -3:] if side is f.left else side[:, :3] if side is f.right else side[:3]
            for y in range(back.shape[0]):
                for x in range(back.shape[1]):
                    if f.rng.random() < .75:
                        back[y, x] = C(f.pick(blush[:3]))
        f.back[:] = [[f.pick(blush[:2]) for _ in range(f.w)] for _ in range(f.h)]
    for side, sx in (('r', -1), ('l', 1)):
        body.bone(f'wing_{side}', (sx * 3, 16.5, -2)).cube((3 if sx > 0 else -4, 11.7, -3), (1, 5, 9), wing, mirror=sx > 0, share='wing')
        leg = root.bone(f'leg_{side}', (sx * 1.5, 11.5, 1))
        leg.cube((sx * 1.5 - .5, 6, .5), (1, 6, 1), striped, share='thigh')
        shin = leg.bone(f'shin_{side}', (sx * 1.5, 6, 1))
        shin.cube((sx * 1.5 - .5, 0, .5), (1, 6, 1), lambda f: striped(f, 2), share='shin', inflate=-.04)
        shin.cube((sx * 1.5 - 1.5, 0, -1.5), (3, 1, 3), lambda f: f.material(RED[:3], grain=.6).stamp('top', 0, 1, ['-.-', '-.-'], {}).stamp('bottom', 0, 1, ['-.-', '-.-'], {}), share='foot', inflate=-.08)

    neck = body.bone('neck', (0, 15.5, -4), (10, 0, 0))
    neck.cube((-1, 14.5, -5.5), (2, 9, 2), plumage)
    head = neck.bone('head', (0, 23, -4.5), (-10, 0, 0))

    def face(f):
        f.material(down[2:], grain=.6, fall=.6)
        for side, x in ((f.right, 2), (f.left, 1)):                                       # small dark eyes, no whites
            side[1, x] = C('#241a1c')
        f.top[:, 1:-1] = [[f.pick(RED[:3]) for _ in range(f.w - 2)] for _ in range(f.d)]
    head.cube((-1.5, 22, -7), (3, 3, 4), face)
    head.bone('crest', (0, 25, -3.5), (-28, 0, 0)).cube((-.5, 24, -3.8), (1, 2, 2), lambda f: f.material(RED[:3], grain=.7))

    def beak(f):
        """A whole candy cane, the hook at the far end."""
        for side in (f.right, f.left, f.top, f.bottom):
            for y in range(side.shape[0]):
                for x in range(side.shape[1]):
                    side[y, x] = f.pick(RED[1:3] if ((x if side.shape[1] > 1 else y) // 2) % 2 else CREAM)
        f.front[:] = C(CREAM[1])
    head.cube((-.5, 22.6, -12), (1, 1, 5), beak)
    head.cube((-.5, 20.6, -12), (1, 2, 1), lambda f: f.material(RED[1:3], grain=.4), inflate=-.02)

    a = r.anim('misc.idle', 4.0, True)
    a.wave('neck', (2, 0, 0)).wave('head', (-2, 0, 0), phase=.05).wave('tail', (3, 0, 0), cycles=2, phase=.3)
    a.rot('wing_r', (0, (0, 0, 0)), (4, (0, 0, 0)))
    folded = {'leg_l': (-38, 0, 0), 'shin_l': (96, 0, 0)}
    a = r.anim('misc.stand', 2.0, 'hold_on_last_frame')                                   # one leg up, as cranes do, very pleased with itself
    for bone, turn in folded.items():
        a.rot(bone, (0, (0, 0, 0)), (.6, turn), (2, turn))
    a.rot('neck', (0, (0, 0, 0)), (.8, (-8, 0, 0)), (2, (-8, 0, 0))).rot('head', (0, (0, 0, 0)), (.8, (4, 0, 0)), (1.4, (4, 26, 0)), (2, (4, 0, 0)))
    a = r.anim('misc.tug', 3.0, 'hold_on_last_frame')                                     # the foot has frozen to the syrup. Three times it pulls, each time harder
    for bone, turn in folded.items():
        a.rot(bone, (0, turn), (3, turn))
    pulls = [(.3, .8), (1.1, 1.3), (1.9, 2.0)]
    lift, stretch, flap, bow = [(0, (0, 0, 0))], [(0, (1, 1, 1))], [(0, (0, 0, 0))], [(0, (-8, 0, 0))]
    for at, how in pulls:
        lift += [(at, (0, 0, 0)), (at + .35, (0, how, 0)), (at + .6, (0, 0, 0))]
        stretch += [(at, (1, 1, 1)), (at + .35, (1, 1 + how / 11.5, 1)), (at + .6, (1, 1, 1))]   # the foot stays where it is, so the leg gets longer
        flap += [(at, (0, 0, 0)), (at + .15, (0, 0, -70 * how / 2)), (at + .3, (0, 0, -10)), (at + .45, (0, 0, -70 * how / 2)), (at + .6, (0, 0, 0))]    # what hangs at +x opens outward with -z
        bow += [(at, (-8, 0, 0)), (at + .35, (-26, 0, 0)), (at + .6, (14, 0, 0))]
    for bone in ('body', 'leg_r', 'leg_l'):
        a.pos(bone, *lift, (3, (0, 0, 0)))
    a.scale('leg_r', *stretch, (3, (1, 1, 1))).rot('neck', *bow, (3, (30, 0, 0)))
    a.rot('head', (0, (4, 0, 0)), (2.5, (4, 0, 0)), (3, (24, 0, 0)))                      # and then it looks at the foot
    a.rot('wing_l', *flap, (3, (0, 0, 0))).rot('wing_r', *[(t, (x, y, -z)) for t, (x, y, z) in flap], (3, (0, 0, 0)))
    a = r.anim('misc.plop', 1.0, 'hold_on_last_frame')                                    # it comes off, and the crane sits down
    for bone, turn in folded.items():
        a.rot(bone, (0, turn), (.35, (-86, 0, 0) if bone == 'leg_l' else (8, 0, 0)), (1, (-86, 0, 0) if bone == 'leg_l' else (8, 0, 0)))
    a.rot('leg_r', (0, (0, 0, 0)), (.15, (-40, 0, 0)), (.35, (-86, 0, 0)), (1, (-86, 0, 0)))
    for bone in ('leg_r', 'leg_l'):
        a.pos(bone, (0, (0, 0, 0)), (.15, (0, 2, 1)), (.4, (0, -10, 1)), (1, (0, -10, 1)))
    a.pos('body', (0, (0, 0, 0)), (.15, (0, 3, 1)), (.4, (0, -11, 2)), (.5, (0, -10, 2)), (1, (0, -11, 2)))
    a.rot('body', (0, (0, 0, 0)), (.4, (-14, 0, 0)), (1, (-14, 0, 0)))
    a.rot('wing_l', (0, (0, 0, 0)), (.2, (0, 0, -95)), (.5, (0, 0, -60)), (1, (0, 0, 0))).rot('wing_r', (0, (0, 0, 0)), (.2, (0, 0, 95)), (.5, (0, 0, 60)), (1, (0, 0, 0)))
    a.rot('neck', (0, (30, 0, 0)), (.3, (-30, 0, 0)), (.7, (0, 0, 0)), (1, (0, 0, 0)))
    a = r.anim('misc.look', 2.5, 'hold_on_last_frame')                                    # has anybody seen that?
    for bone in ('leg_r', 'leg_l'):
        a.rot(bone, (0, (-86, 0, 0)), (1.9, (-86, 0, 0)), (2.5, (0, 0, 0)))
        a.pos(bone, (0, (0, -10, 1)), (1.9, (0, -10, 1)), (2.5, (0, 0, 0)))
    a.pos('body', (0, (0, -11, 2)), (1.9, (0, -11, 2)), (2.5, (0, 0, 0))).rot('body', (0, (-14, 0, 0)), (1.9, (-14, 0, 0)), (2.5, (0, 0, 0)))
    a.rot('head', (0, (0, 0, 0)), (.25, (0, 60, 0)), (.75, (0, 60, 0)), (1.05, (0, -60, 0)), (1.6, (0, -60, 0)), (1.9, (-6, 0, 0)), (2.5, (0, 0, 0)))
    a.rot('neck', (0, (0, 0, 0)), (1.6, (0, 0, 0)), (2.0, (-12, 0, 0)), (2.5, (0, 0, 0)))
    return r


CREATURES = {
    'cane_crane': dict(
        name='Cane Crane', rig=cane_crane,
        voice={'ambient': ('Cane Crane clatters', loan('entity.parrot.ambient', .6, .55)), 'hurt': ('Cane Crane hurts', loan('entity.parrot.hurt', .8, .6)), 'death': ('Cane Crane dies', loan('entity.parrot.death', .8, .6))},
        sounds={'tug': ('Something is stuck', loan('block.honey_block.step', 1, .7)), 'plop': ('Something comes unstuck', loan('block.honey_block.break', 1, 1.3))},
        loot=[drop('minecraft:feather', 0, 2), drop('minecraft:chicken', 1, 1), drop('peppermint_bark', 0, 1)],
        egg=('#eae0da', [('#d9ccc6', 6), ('#f8f4f0', 5)], ([
            '................', '......rr........', '......rr........', '................', '.....k..........', '.....rcrcrcr....', '...........c....', '...........r....', '................',
            '................', '................', '......r..c......', '......c..r......', '......r..c......', '................', '................'], dict(r=RED[1], c=CREAM[1], k='#241a1c')))),
}
ITEMS = {}
WORDS = {}
SEEN = dict(id='one_leg', title='One Leg', text='Watch a Cane Crane find out that syrup is colder than it looks', icon='cherry_syrup_ice')
TESTS = {'wild_candycane_crane': 900, 'wild_candycane_crane_no_way': 200}
