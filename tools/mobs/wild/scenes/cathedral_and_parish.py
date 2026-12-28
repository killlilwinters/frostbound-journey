"""The scenes of the Rose-Window Moth, the Downspout, the Sexton Crow and the Pallbearers, for Moblab.

    python tools/mobs/wild/scenes/cathedral_and_parish.py [rose_window_moth ...]

They are calculated and not written by hand: when something clicks, freezes, falls or strikes stands in RoseWindow, Downspout, SextonCrow and Pallbearers, and whoever changes a time there changes it here too.
A place [x, y, z] here is (x, y, -z) in the game."""
import math
import pathlib
import random
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[2]))
sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
from stage import Actor, Stage, r3, toward                                                 # noqa: E402
from wildkit import ASSETS, C, Rig, ramp                                                   # noqa: E402

TICK = .05
STONE, SNOW = 'frostbound:cathedral_mossy_ashlar', 'snow_block'


def crumbs(s, rng, t, at, n, out=1.0, up=1.6, wide=.12, color=('eef3f5', 'dfe8ec', 'cfdbe0'), long=.5, scale=.07, gravity=8):
    """What flies up where something falls into the snow, or against something."""
    for _ in range(n):
        a, w = rng.uniform(0, 2 * math.pi), rng.uniform(.3, 1)
        s.puff(t + rng.uniform(0, .05), [at[0] + math.cos(a) * wide * w, at[1], at[2] + math.sin(a) * wide * w], (math.cos(a) * out * w, up * rng.uniform(.5, 1.1), math.sin(a) * out * w), long * rng.uniform(.7, 1.1), round(scale * rng.uniform(.7, 1.3), 3),
               rng.choice(color), gravity)


# ------------------------------------------------------------------------------------------------ the moths
def rose_window_moth():
    M, FEET, R = [.5, 2.4, 2.5], .25, 9 / 16                                               # RoseWindow.HIGH, FEET, RADIUS
    wall = [(STONE, (-5, 0, 5), (9, 1, 1)), (STONE, (-5, 1, 5), (3, 3, 1)), (STONE, (1, 1, 5), (3, 3, 1)), (STONE, (-4, 4, 5), (7, 1, 1)), (STONE, (-2, 5, 5), (3, 1, 1)), ('frostbound:carved_gothic_pillar', (-6, 0, 4), (1, 4, 1)), ('frostbound:carved_gothic_pillar', (4, 0, 4), (1, 3, 1))]
    s = Stage('rose_window_moth', 1, {'yaw': -20, 'pitch': 12, 'zoom': 1.15}, [(SNOW, (-7, -1, -8), (15, 1, 16)), *wall, *[('frostbound:crimson_frost_rose', at, (1, 1, 1)) for at in ((-3, 0, 4), (2, 0, 4), (5, 0, 0), (-5, 0, 1), (-1, 0, -5))]])
    seat = [[M[0] + x * R, M[1] + y * R - FEET, M[2]] for x, y in ((0, 1), (1, 0), (0, -1), (-1, 0))]
    comes = [([-1.0, 1, 5.35], [(-.9, 1.9, 4.2), (-.1, 2.9, 3.2)], .4), ([3.4, 0, 1.9], [(3.0, 1.6, 1.0), (1.9, 2.5, 1.6)], .8), ([2.6, .02, -1.2], [(2.3, 1.2, -.6), (1.4, 1.5, 1.2)], 1.5), ([-3.0, 0, 1.2], [(-3.1, 1.5, .6), (-2.2, 2.6, .9), (-1.2, 2.4, 1.9)], 1.9)]
    moths, there = [], []
    for k, (at, way, t) in enumerate(comes):
        a = Actor(at, toward(at, way[0]) + (40, -30, 60, -50)[k], mob='rose_window_moth', name=f'moth {k + 1}', translucent=True, animation='misc.idle')
        a.turn(max(0, t - .3), t, way[0])
        there.append(a.go(t + .01, 2.6, *way, seat[k], face=0, soft=.75, clip='misc.fly', step=.1))
        moths.append(a)
        s.hear(t, 'rose_window_moth.flap', .5, 1.1)
    enter = max(there) + .6
    wrong = enter + 55 * TICK
    shine = wrong + 79 * TICK
    leave = shine + 137 * TICK
    free = leave + 15 * TICK
    for k, a in enumerate(moths):
        a.do(there[k] + .05, 'misc.wait')
        if k < 3:
            a.do(enter + .7 * k, f'window.enter_{k}').do(enter + .7 * k + 1, f'window.hold_{k}').do(wrong, f'window.stare_{k}')
            s.hear(enter + .7 * k + .75, 'rose_window_moth.click', 1, .9 + .12 * k)
        else:
            a.do(wrong, 'window.wrong')
        a.do(shine, f'window.shine_{k}').do(leave, f'window.leave_{k}')
    # they do not all drop out of the air: each goes its own way
    down = [([-.6, 1, 5.4], [(.3, 3.1, 3.3), (-.3, 2.3, 4.6)], 20), ([3.9, 0, 1.1], [(1.9, 2.6, 2.0), (3.2, 1.3, 1.3)], 60), ([.95, 0, -.95], [(.7, 2.0, 1.3), (1.0, .9, -.2)], 30), ([-3.1, 0, 1.6], [(-1.0, 2.7, 2.1), (-2.4, 1.5, 1.5)], -40)]
    ends = []
    for k, (at, way, yaw) in enumerate(down):
        ends.append(moths[k].go(free + .06 * k, 2.3, *way, at, face=yaw, soft=.6, clip='misc.fly', step=.1))
        moths[k].do(ends[-1] + .02, 'misc.idle')
        s.hear(free + .3 + .2 * k, 'rose_window_moth.flap', .3, 1.1)
    s.data['duration'] = round(max(ends) + 2.3, 2)
    s.hear(wrong + .75, 'rose_window_moth.wrong'), s.hear(wrong + 1.3, 'rose_window_moth.wrong', 1, .9), s.hear(wrong + 69 * TICK, 'rose_window_moth.click', 1, 1.3)
    s.hear(shine + .1, 'rose_window_moth.shine', 1.4), s.hear(leave, 'rose_window_moth.flap')
    for i, up in enumerate((0, 4, 7, 12)):
        for t in (4, 84):
            s.hear(shine + (t + 7 * i) * TICK, 'rose_window_moth.chord', .9, 2 ** ((up - 5) / 12))

    # what falls through it on the snow, two blocks in front: from the middle outward, once round, and away again
    names = ('ruby', 'gold', 'emerald', 'amethyst')
    at = lambda clock: round(shine + clock * TICK, 3)                                      # noqa: E731
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            far = math.hypot(dx, dz)
            if far > 2.3:
                continue
            sector = -1 if far < .8 else math.floor(math.atan2(-dz, dx) / (math.pi / 2) + .25) % 4
            tint = lambda turned: 'frostbound:block/stained_light_snow_' + ('gold' if sector < 0 else names[(sector + turned) % 4])      # noqa: B023, E731
            x, z = M[0] + dx, M[2] - 2 + dz
            s.strips.append({'from': r3([x, 0, z - .5]), 'to': r3([x, 0, z + .5]), 'flat': True, 'width': 1, 'color': 'ffffffff', 'texture': tint(0), 'start': at(next(c for c, reach in ((6, .5), (9, 1.1), (12, 1.7), (15, 9)) if far <= reach)),
                             'end': at(126 if far > 1.7 else 129 if far > 1.1 else 137), 'keys': [] if sector < 0 else [{'t': at(c), 'texture': tint(n)} for n, c in ((1, 42), (2, 69), (3, 96), (4, 123))]})
    rng = random.Random(4)
    for c in range(6, 130, 2):                                                             # RoseWindow.shine: bits of color on their way down
        k, u = c // 2 % 4, rng.random()
        p = [M[0] + (seat[k][0] - M[0]) * .8 + rng.gauss(0, .2), M[1] + (seat[k][1] - M[1]) * .8 - u * 2.2 + rng.gauss(0, .15), M[2] - 2 * u + rng.gauss(0, .2)]
        s.puff(at(c), p, (0, -.35, 0), .7, .07, ('e0584f', 'f0c046', '4fb878', 'a874d8')[k])

    # somebody on their way through the ruin
    p = Actor([-3.9, 0, -4.6], 200, player=True, skin='orange')
    p.look(0, None, 2).look(1.0, [-1, 2.8, 2.6])
    t = p.go(.1, 2.1, (-3.0, 0, -3.9), (-1.7, 0, -2.9), face=M, soft=.45)
    p.look(t + .1, [1.6, 1.6, 1]).look(t + .9, [-2.4, 2.8, 1.4]).look(enter - .3, M)
    p.look(wrong + 1.45, [M[0] - .5, M[1], M[2]], 0)
    for i, (dt, roll) in enumerate(((1.6, 8), (2.0, -8), (2.4, 8), (2.8, 0))):             # no. Not like that
        q = p.neck((0, M, 0), wrong)
        p.put(wrong + dt, lookYaw=round(q[0] + roll, 1), lookPitch=round(q[1] + 4, 1))
    p.look(shine + .3, M).look(shine + 1.0, [.2, 0, -.6])
    t = p.go(shine + 1.3, 1.5, (-1.2, 0, -2.4), (-.7, 0, -1.9), face=[.5, 0, .5], soft=.4)
    p.look(t + .5, M).look(t + 1.9, [.5, 0, .3]).look(t + 2.9, M).look(leave + .4, [M[0], 2.4, 2.2])
    p.look(free + .7, [.95, .3, -.95])
    q = max(ends[2] + .2, free + 1.0)
    p.turn(q, q + .5, [.95, 0, -.95]).put(q + .55, crouch=True)
    s.data['shots'] = [{'from': 0, 'to': round(enter, 2), 'zoom': 1.15}, {'from': round(enter, 2), 'to': round(shine, 2), 'yaw': -16, 'pitch': 5, 'zoom': 1.15}, {'from': round(shine, 2), 'to': round(free, 2), 'yaw': -28, 'pitch': 22, 'zoom': 1.12}, {'from': round(free, 2), 'to': s.data['duration'], 'pitch': 14, 'zoom': 1.15}]
    s.write(*moths, p)


# ------------------------------------------------------------------------------------------------ the downspout
INNER, OUTER, OPEN = 1.6, 2.6, 50


def ring(spout):
    """Downspout.ring: round the middle of [0, 0], in the order in which it freezes. `spout`: where it sits, from there. Both, and what comes back, as in the scene."""
    front = math.atan2(-spout[1], spout[0])
    cells = []
    for dx in range(-3, 4):
        for dz in range(-3, 4):
            far, off = math.hypot(dx, dz), (math.degrees(math.atan2(dz, dx) - front) + 180) % 360 - 180
            if INNER <= far < OUTER and abs(off) > OPEN:
                cells.append((0 if off > 0 or off < -179 else 1, -abs(off), dx, -dz))
    return [(dx, dz) for _, _, dx, dz in sorted(cells)]


def ice_wall(cells, stands):
    """The wall it draws, for those who cannot place blocks. Nothing of it is in the game: there it is packed ice. The name begins with scene_, as in props.py."""
    r = Rig('scene_ice_wall', 64, seed=12, visible=(6, 3))
    root = r.bone('root')
    grow = r.anim('misc.grow', 9.0, 'hold_on_last_frame')
    pal = ramp('#7f9fb4', '#92b2c4', '#a6c3d1', '#b9d2dc', n=6)
    for k, (dx, dz) in enumerate(cells):
        bone, t = root.bone(f'ice_{k}', (16 * dx, 0, 16 * dz)), (2 + 2 * k) * TICK
        for up in (0, 1):
            bone.cube((16 * dx - 8, 16 * up, 16 * dz - 8), (16, 16, 16), lambda f: f.material(pal, grain=.7, fall=.3), share='ice', inflate=-.02)
        grow.scale(f'ice_{k}', (0, (0, 0, 0)), (t, (0, 0, 0)), (t + .01, (1, .5, 1)), (t + .06, (1, 1, 1)), (t + stands, (1, 1, 1)), (t + stands + .06, (0, 0, 0)), (9, (0, 0, 0)))
    r.bake().export(ASSETS)


WIDE = .95                                                                                 # Downspout's box


def downspout():
    S, P = [-4.5, 3, .5], [1.5, 0, .5]
    cells = ring((S[0] - P[0], S[2] - P[2]))
    stands = 130 * TICK
    ice_wall(cells, stands)
    s = Stage('downspout', 19.6, {'yaw': -16, 'pitch': 15, 'zoom': 1.1}, [(SNOW, (-8, -1, -5), (16, 1, 11)), (STONE, (-6, 0, -1), (2, 3, 3)), (STONE, (-7, 0, 0), (1, 5, 4)), (STONE, (-7, 5, 1), (1, 1, 2)), (STONE, (-3, 0, 4), (4, 1, 1)),
                                                                   ('frostbound:carved_gothic_pillar', (1, 0, 4), (1, 4, 1)), ('frostbound:crimson_frost_rose', (-4, 0, 3), (1, 1, 1)), ('frostbound:crimson_frost_rose', (4, 0, 4), (1, 1, 1))])
    rng = random.Random(9)
    wet, water = ('dfeaec', 'c4d9da', 'eef4f4'), ('c4d9da', 'a9c4c8', 'e4f1f0')
    mouth = [S[0] + 1.3, S[1] + .72, S[2]]

    def drip(t):
        for k in (0, .12):
            s.puff(t + k, [mouth[0], mouth[1] - .25, mouth[2]], (0, 0, 0), .85, .08, 'a9c4c8', 9)
        s.hear(t, 'downspout.drip', .9)
        crumbs(s, rng, t + .8, [mouth[0], .03, mouth[2]], 3, .5, .9, .05, wet, .3, .05)
    drip(.5), drip(3.0)
    wake = 4.5
    swell = wake + 24 * TICK + .2
    gutter = swell + 32 * TICK
    gulp = gutter + 28 * TICK
    flush = gulp + 20 * TICK
    done = flush + 24 * TICK

    g = Actor(S, -90, mob='downspout', animation='misc.sit')
    g.do(wake, 'misc.wake').do(wake + .65)
    s.hear(wake + .35, 'downspout.wake', 1.2)
    crumbs(s, rng, wake + .35, [S[0] + .3, S[1] + .6, S[2]], 7, 1.0, 1.0, .4, ('8c9083', '787b70', '64675d'), .7, .08)

    # somebody comes along below, hears it drip, looks up: a stone like any other
    p = Actor([4.4, 0, -1.6], 80, player=True, skin='orange')
    p.look(0, None, 6)
    t = p.go(.1, 2.3, (3.6, 0, -1.2), (1.8, 0, -.3), (.6, 0, -.1), soft=.45)
    p.look(t - .5, [mouth[0], .2, mouth[2]]).look(t + .55, S)
    p.go(wake - .45, 1.1, (.1, 0, 0), soft=.25)
    p.look(wake - .5, [-2, .4, -1.5]).look(wake + .45, S)
    p.go(swell - .1, 2.1, (.8, 0, .2), P, face=S, soft=.25, back=True)
    g.do(wake + .65).do(swell - .2, yaw=toward(S, p.where(swell - .2)[0])).do(swell, 'attack.swell').do(swell + .8, yaw=toward(S, P))
    s.hear(swell, 'downspout.swell', 1.4), s.hear(swell + .8, 'downspout.swell', 1.2, 1.3)
    for dx, dz in cells:                                                                   # what it means to do is marked on the ground, where the wall will be
        x, z = P[0] + dx, P[2] + dz
        keys, on = [], False
        for k in range(1, 9):
            on = not on
            keys.append({'t': round(swell + .15 + .2 * k, 3), 'color': '55737d' + ('b0' if on else '60')})
        s.strips.append({'from': r3([x, 0, z - .38]), 'to': r3([x, 0, z + .38]), 'flat': True, 'width': .76, 'color': '55737d00', 'start': round(swell + .15, 3), 'end': round(gutter + .1, 3), 'keys': keys})

    # the thin jet draws the wall: Downspout.draws and CathedralLooks.jet
    g.do(gutter, 'attack.gutter')
    wall = Actor([P[0], 0, P[2]], 0, mob='scene_ice_wall', animation='misc.grow', start=round(gutter, 3))
    keys, first = [], None
    last = len(cells) - 1
    for gone in range(1, 2 + 2 * (last + 2)):
        u = max(0, min(last, (gone - 2) / 2))
        k = int(u)
        a, b = cells[k], cells[min(k + 1, last)]
        to = [P[0] + a[0] + (b[0] - a[0]) * (u - k), 1 + .5 * math.sin(gone * 1.7), P[2] + a[1] + (b[1] - a[1]) * (u - k)]
        one = {'to': r3(to), 'sag': round(-min(1.2, .09 * math.dist(mouth, to)), 3)}
        if first is None:
            first = one
        else:
            keys.append({'t': round(gutter + gone * TICK, 3), **one})
        if gone % 4 == 2:
            crumbs(s, rng, gutter + gone * TICK, to, 1, 1.2, 1.4, .1, water, .3, .08)
    for width, color in ((.17, 'c4d9dae6'), (.08, 'eef6f6ff')):
        s.strips.append({'from': r3(mouth), **first, 'width': width, 'color': color, 'start': round(gutter + TICK, 3), 'end': round(gutter + (2 + 2 * (last + 1)) * TICK, 3), 'keys': keys})
    for k in range(0, 28, 6):
        s.hear(gutter + k * TICK, 'downspout.jet', 1, 1 + k * .01)
    for k in range(len(cells)):
        s.hear(gutter + (2 + 2 * k) * TICK, 'downspout.wall', .7, .8 + .06 * k)
    behind = P[0] + 1.5
    p.look(gutter + .2, [P[0] + cells[0][0], 1.2, P[2] + cells[0][1]]).turn(gutter + .25, gutter + .55, [behind, 0, P[2] + 1])
    p.look(gutter + .75, [P[0] + cells[-2][0], 1.3, P[2] + cells[-2][1]]).turn(gutter + .8, gutter + 1.15, [behind, 0, P[2] - 1.4])
    p.look(gulp + .1, S).turn(gulp + .05, gulp + .45, S)
    g.do(gulp, 'attack.gulp')
    s.hear(gulp + .1, 'downspout.gulp', 1.4)
    p.go(gulp + .55, 1.0, (P[0] + .35, 0, P[2] + .05), soft=.15, back=True, face=S)

    # and what comes through the gutter, twice
    g.do(flush, 'attack.flush')
    s.hear(flush + TICK, 'downspout.flush', 1.5)
    for wide, color in ((1, 'c4d9dae6'), (.5, 'eef6f6ff')):
        thick = lambda c: .42 * wide * max(.2, min(1, c / 3, (21 - c) / 4))                # noqa: B023, E731
        end = [P[0], .05, P[2]]
        s.strips.append({'from': r3(mouth), 'to': r3(end), 'sag': round(-min(1.2, .09 * math.dist(mouth, end)), 3), 'width': round(thick(1), 3), 'color': color, 'start': round(flush + TICK, 3), 'end': round(flush + 21 * TICK, 3),
                         'keys': [{'t': round(flush + c * TICK, 3), 'width': round(thick(c), 3)} for c in (3, 17, 20)]})
    for c in range(1, 20, 3):
        crumbs(s, rng, flush + c * TICK, [P[0], .1, P[2]], 2, 2.0, 2.4, .6, water, .5, .13)
    hit = flush + 4 * TICK
    p.look(flush + .05, S, 0).throw(hit, (.22, 0, 0), hurt=True)
    away = [P[0] + .35 + .22 / (1 - .546), 0, P[2] + .05]
    p.at = r3(away)
    p.put(hit + .05, crouch=True).put(hit + .3, crouch=False)
    out = [-.8, 0, -2.3]
    p.look(hit + .3, None, 14)
    t = p.go(hit + .33, 5.0, (.5, 0, -.1), (-.5, 0, -.9), out, face=S, soft=.18)          # there is one way out, and it is open: before the second one comes
    g.do(done, 'misc.idle')
    p.look(t + .1, S)
    w0 = p.yaw
    for k in range(5):                                                                     # like a wet dog
        p.do(t + .55 + .1 * k, yaw=w0 + (22 if k % 2 else -22))
    p.do(t + 1.1, yaw=w0)
    crumbs(s, rng, t + .6, [out[0], 1.2, out[2]], 5, 1.6, 1.0, .25, water, .5, .07)
    p.look(t + 1.2, [out[0] - .5, 0, out[2]]).put(t + 1.35, crouch=True, lookPitch=50).put(t + 1.6, swing=True).put(t + 1.8, item='minecraft:snowball').put(t + 2.0, crouch=False)
    g.do(done + .2).do(done + .9, yaw=toward(S, out))
    s.hear(t + 1.7, 'minecraft:block.snow.break', .6)
    p.look(t + 2.1, S)

    # later: it needs as long as that to fill again (Downspout.rest), and in the meantime the ice has gone
    cut = round(t + 2.7, 2)
    wall.head['end'] = cut
    again = cut + .15
    g.do(again, 'attack.swell')
    s.hear(again, 'downspout.swell', 1.4)
    throw = again + 15 * TICK
    p.look(cut + .05, S, 0).put(throw, swing=True).put(throw + .1, item=None)
    s.hear(throw + .05, 'minecraft:entity.snowball.throw', .5, .5)
    stuck = throw + .3
    a, b = [out[0] - .35, 1.6, out[2] + .2], [mouth[0] - .25, mouth[1] + .05, mouth[2]]
    ball = Actor(a, 0, item='minecraft:snowball', scale=.42, start=round(throw + .07, 3), end=round(stuck, 3))
    for k in range(1, 6):
        u = k / 5
        ball.key(throw + .07 + (.3 - .07) * u, at=[a[i] + (b[i] - a[i]) * u + (.5 * 4 * u * (1 - u) if i == 1 else 0) for i in range(3)], yaw=90 * k)
    # something in the wrong pipe
    g.do(stuck, 'misc.choke').do(stuck + 6 * TICK)
    s.hear(stuck, 'downspout.choke', 1.3)
    yaw = math.radians(g.yaw)
    to = [S[0] - 2 * math.sin(yaw), 0, S[2] - 2 * math.cos(yaw)]
    def tumble(u, hop):                                                                    # Ledge.tumble
        push, along = 2 * (hop + math.sqrt(hop * hop + hop * S[1])), u * (2 - u)
        return [S[0] + (to[0] - S[0]) * along, S[1] + push * u - (push + S[1]) * u * u, S[2] + (to[2] - S[2]) * along]

    # Downspout.TOPPLES: the lowest way on which its box does not cut the edge of the wall, which is half a block before it
    hop = next(h for h in (.12, .25, .45, .7) if all(q[1] >= S[1] or q[0] - WIDE / 2 + .02 >= S[0] + .5 for q in (tumble(k / 32, h) for k in range(1, 33))))
    print('  topples', hop)
    for k in range(1, 17):
        g.key(stuck + (6 + k) * TICK, at=r3(tumble(k / 16, hop)), yaw=g.yaw)
    lands = stuck + 22 * TICK
    s.hear(lands, 'downspout.land', 1.3)
    crumbs(s, rng, lands, [to[0], .05, to[2]], 8, 2.4, 2.2, .6, long=.6, scale=.11)
    face = [to[0] - 1.3 * math.sin(yaw), 0, to[2] - 1.3 * math.cos(yaw)]
    for k in (1, 3, 5):
        crumbs(s, rng, stuck + 8 * k * TICK, [face[0], .75 if k > 2 else 3.2, face[2]], 1, .7, .9, .08, water, .4, .08)
    p.look(lands + .1, [to[0], .8, to[2]]).put(stuck + .2, item='minecraft:iron_sword')
    side = [to[0] + 1.75, 0, to[2] - 1.35]
    t = p.go(lands + .15, 4.4, (-.8, 0, -2.2), side, face=to, soft=.2)
    for k, dt in enumerate((.12, .75)):
        p.put(t + dt, swing=True)
        g.put(t + dt + .1, hurt=True)
        s.hear(t + dt + .1, 'downspout.hurt'), s.hear(t + dt, 'minecraft:entity.player.attack.strong', .7)
        crumbs(s, rng, t + dt + .1, [to[0] + .5, .8, to[2] - .4], 2, 1.6, 1.2, .2, ('8c9083', '787b70'), .4, .09)
    cough = stuck + 56 * TICK
    s.hear(cough, 'downspout.free', 1.2)
    crumbs(s, rng, cough, [face[0], .8, face[2]], 7, 2.0, 1.6, .1, long=.6, scale=.12)
    p.look(cough + .05, [to[0], .8, to[2]]).go(cough + .1, 2.6, (side[0] + 1.0, 0, side[2] - .7), face=to, soft=.2, back=True)
    end = stuck + 64 * TICK
    g.do(end, 'misc.idle').do(end + .1).do(end + .8, yaw=toward(to, p.at))
    s.data['duration'] = round(end + 1.9, 2)
    s.data['shots'] = [{'from': 0, 'to': round(gutter - .1, 2), 'zoom': 1.15}, {'from': round(gutter - .1, 2), 'to': cut, 'pitch': 24, 'yaw': 54, 'zoom': 1.04}, {'from': cut, 'to': round(s.data['duration'], 2), 'pitch': 12, 'yaw': 4, 'zoom': 1.03}]
    s.write(g, p, wall, ball)


# ------------------------------------------------------------------------------------------------ the crow
def sexton_crow():
    stone, spot = [.5, 0, 2.5], [.5, 0, 2.5 - 1.32]
    s = Stage('sexton_crow', 1, {'yaw': -52, 'pitch': 12, 'zoom': 1.02}, [(SNOW, (-7, -1, -6), (15, 1, 14)), ('frostbound:weathered_headstone_0', (0, 0, 2), (1, 1, 1)), ('frostbound:weathered_headstone_1', (-3, 0, 3), (1, 1, 1)), ('frostbound:weathered_headstone_2', (3, 0, 4), (1, 1, 1)),
                                                                     ('frostbound:weathered_headstone_3', (-1, 0, 6), (1, 1, 1)), ('frostbound:frosted_fern', (-2, 0, 4), (1, 1, 1)), ('frostbound:frosted_silver_grass', (2, 0, 3), (1, 1, 1)), ('frostbound:frosted_silver_grass', (-4, 0, 0), (1, 1, 1)),
                                                                     ('spruce_log', (5, 0, 6), (1, 5, 1)), ('spruce_leaves', (4, 3, 5), (3, 2, 3))])
    rng = random.Random(3)
    who = [-.95, 0, -.3]
    dug = [1.95, 0, -1.2]
    c = Actor([2.6, 0, -2.0], 60, mob='sexton_crow', animation='misc.idle')
    t = c.go(.1, 1.9, dug, soft=.35, face=100)
    dig = t + .25
    c.do(dig, 'misc.dig')
    nose = lambda at, yaw, far=.55, high=.1: [at[0] - far * math.sin(math.radians(yaw)), high, at[2] - far * math.cos(math.radians(yaw))]        # noqa: E731
    for k in (21, 26, 32, 40):
        s.hear(dig + k * TICK, 'sexton_crow.peck', .7, .9 + k * .008)
        crumbs(s, rng, dig + k * TICK, nose(dug, 100), 4, .9, 1.7)
    s.hear(dig + 45 * TICK, 'sexton_crow.find', .9)
    crumbs(s, rng, dig + 45 * TICK, nose(dug, 100, .55, .3), 8, 1.2, 1.8)
    c.put(dig + 45 * TICK, item='minecraft:cookie', hand='hand_item_r')
    lay = c.go(dig + 64 * TICK, 2.0, (1.2, 0, -1.0), (.6, 0, -.3), spot, face=180, soft=.35, clip='misc.idle') + .1
    c.do(lay, 'misc.lay')
    drop = lay + 22 * TICK
    c.put(drop, item=None)
    s.hear(drop, 'sexton_crow.lay', .6)
    tidy = lay + 40 * TICK
    c.do(tidy, 'misc.tidy')
    s.hear(tidy + 1.5, 'sexton_crow.push', .6)
    bow = tidy + 60 * TICK
    c.do(bow, 'misc.bow')
    s.hear(bow + .7, 'sexton_crow.bow', .6)
    falls = bow + 44 * TICK
    s.hear(falls, 'sexton_crow.plop', 1.2)
    shake = bow + 88 * TICK
    c.do(shake, 'misc.shake')
    s.hear(shake + 1.7, 'sexton_crow.shake', .8)
    head = nose(spot, 180, .3, .95)
    for k in range(34, 42, 2):
        crumbs(s, rng, shake + k * TICK, head, 3, 1.4, .7, .2)
    round_ = shake + 52 * TICK
    c.do(round_, 'misc.idle').do(round_ + .05)
    to = toward(spot, who)
    c.do(round_ + .8, yaw=to)
    nod = round_ + .95
    c.do(nod, 'misc.nod')
    c.do(nod + 1.4, 'misc.idle')

    # what it has found: a cookie. It falls into the snow, and is put straight
    a, b = nose(spot, 180, .62, .24), nose(spot, 180, .55, .03)
    cookie = Actor(a, 30, item='minecraft:cookie', scale=.5, pitch=80, start=round(drop, 3))
    cookie.key(drop, pitch=60).key(drop + .15, at=b, pitch=88).key(tidy + 31 * TICK).key(tidy + 35 * TICK, at=[b[0] - .12, b[1], b[2]], yaw=0)

    # the snow on the stone
    for k, (x, wide) in enumerate(((.3, .24), (.5, .3), (.7, .24))):
        s.particles.append(dict(at=[x, 1.06, stone[2]], velocity=[0, 0, 0], color='eef3f5', scale=wide, end=round(falls, 3), keys=[dict(t=0, at=[x, 1.06, stone[2]], scale=wide), dict(t=round(falls - .3 + .03 * k, 3), at=[x, 1.06, stone[2]], scale=wide),
                                dict(t=round(falls, 3), at=[.5 + (x - .5) * .6, .66, spot[2] + .55], scale=round(wide * .9, 3))]))
    crumbs(s, rng, falls, [.5, .62, spot[2] + .55], 9, 1.0, .8, .2)

    # somebody who happens to come by, and stays. When it bows, so do they
    p = Actor([-2.7, 0, -2.2], 230, player=True, skin='green')
    p.look(0, None, 4).look(1.3, c)
    p.look(1.3, [dug[0], .6, dug[2]])
    p.go(.2, 1.7, (-1.8, 0, -1.5), who, face=[1.6, 0, 0], soft=.45)
    p.look(dig + 3.3, [1.6, .6, -1.0]).look(dig + 4.4, [.6, .6, .4])
    p.turn(lay - .4, lay + .2, [.5, 0, 1.6])
    p.look(lay + .2, [.5, .4, 1.4]).look(tidy + .4, [.5, .2, 1.7])
    p.put(bow + 1.2, crouch=True).look(bow + 1.15, None, 34)
    p.look(falls + .15, [.5, .7, 1.7]).put(shake + .6, crouch=False).look(shake + .7, [.5, .95, 1.5])
    p.look(nod - .3, [spot[0], .8, spot[2]]).put(nod + 1.5, crouch=True).look(nod + 1.45, None, 34).put(nod + 2.1, crouch=False).look(nod + 2.05, [spot[0], .8, spot[2]])
    s.data['duration'] = round(nod + 3.6, 2)
    low = [0, .06, 1, .84]
    s.data['shots'] = [{'from': 0, 'to': round(lay - .3, 2), 'yaw': -12, 'zoom': 1.15, 'crop': low}, {'from': round(lay - .3, 2), 'to': round(round_, 2), 'yaw': -52, 'pitch': 12, 'zoom': 1.08, 'crop': low}, {'from': round(round_, 2), 'to': s.data['duration'], 'yaw': -34, 'pitch': 12, 'zoom': 1.05, 'crop': low}]
    s.write(c, p, cookie)


# ------------------------------------------------------------------------------------------------ the pallbearers
def pallbearers():
    FRONT, STEPS = 1.55, 21
    s = Stage('pallbearers', 1, {'yaw': -20, 'pitch': 15, 'zoom': 1.1}, [(SNOW, (-10, -1, -7), (20, 1, 14)), *[(f'frostbound:weathered_headstone_{k % 4}', at, (1, 1, 1)) for k, at in enumerate(((-6, 0, 4), (-3, 0, 4), (0, 0, 4), (3, 0, 4), (6, 0, 4)))],
                                                                      ('frostbound:frosted_silver_grass', (-4, 0, 5), (1, 1, 1)), ('frostbound:frosted_silver_grass', (4, 0, 5), (1, 1, 1)), ('frostbound:frosted_fern', (-1, 0, 4), (1, 1, 1)), ('spruce_log', (8, 0, 4), (1, 5, 1)), ('spruce_leaves', (7, 3, 3), (3, 2, 3))])
    s.data['night'] = True
    rng = random.Random(6)
    who = [2.2, 0, .1]
    halt = [-2.7, 0, .4]
    four = Actor([-5.6, 0, 2.6], -55, mob='pallbearers', animation='misc.idle')
    t = four.go(.05, 1.9, (-4.3, 0, 1.4), halt, soft=.5, clip='misc.idle')
    for k in range(6):
        s.hear(.2 + .5 * k, 'pallbearers.step', .5, .9 + .05 * (k % 3))
    knell = t + .3
    aim = toward(halt, who)
    four.do(knell, 'attack.knell').do(knell + 14 * TICK, yaw=aim)
    s.hear(knell + 3 * TICK, 'pallbearers.knell', 2), s.hear(knell + 21 * TICK, 'pallbearers.close', .4, 1.4)
    ahead = [-math.sin(math.radians(aim)), -math.cos(math.radians(aim))]
    place = lambda far, aside=0: [halt[0] + ahead[0] * far - ahead[1] * aside, 0, halt[2] + ahead[1] * far + ahead[0] * aside]       # noqa: E731
    # where they are going to run is on the snow before they do
    pace = [min(.5, .14 + .12 * min(i, STEPS - 1 - i)) for i in range(STEPS)]
    ways = [sum(pace[:i + 1]) for i in range(STEPS)]
    for aside in (-.75, .75):
        for i in range(0, STEPS, 1):
            a, b = place(1.2 + ways[i] - .12, aside), place(1.2 + ways[i] + .12, aside)
            s.strips.append({'from': r3(a), 'to': r3(b), 'flat': True, 'width': .13, 'color': '4a5f6900', 'start': round(knell + .75, 3), 'end': round(knell + 2.0, 3), 'keys': [{'t': round(knell + .8, 3), 'color': '4a5f69e0'}, {'t': round(knell + 1.5, 3), 'color': '4a5f69e0'}, {'t': round(knell + 2.0, 3), 'color': '4a5f6900'}]})

    # somebody on their way home. They see the four, and stand still: one does, before a coffin
    p = Actor([4.5, 0, -2.0], 100, player=True, skin='teal')
    p.look(0, None, 8)
    p.go(.1, 2.0, (3.6, 0, -1.2), (2.5, 0, -.2), soft=.45)
    p.look(1.2, [-3.5, 1.4, .8])
    p.turn(2.35, 2.75, halt)
    p.go(knell + .35, 1.1, who, soft=.25, face=halt)
    p.look(knell + .85, [0, 0, .2]).look(knell + 1.3, [-2, 1.4, .3])

    ram = knell + 30 * TICK
    four.do(ram, 'attack.ram')
    gap = math.dist(halt, who) - FRONT - .3
    ticks = next(i for i, w in enumerate(ways) if w >= gap)
    p.look(ram + .05, [-1, 1.4, .3])
    p.go(ram + .12, 2.6, (who[0] + .12, 0, who[2] - .35), soft=.12, face=aim + 180 + 40)   # too late
    far = 0
    for i in range(ticks + 1):
        far = min(gap, ways[i])
        four.key(ram + (i + 1) * TICK, at=place(far), yaw=aim)
        if i % 4 == 0:
            s.hear(ram + i * TICK, 'pallbearers.run', .9)
        if i % 2 == 0:
            crumbs(s, rng, ram + i * TICK, place(far, rng.choice((-.6, .6))), 2, .8, 1.0)
    hit = ram + (ticks + 1) * TICK
    stand = place(far)
    p.look(hit + .02, None, -14).throw(hit, [ahead[0] * .42, 0, ahead[1] * .42], hurt=True)
    slid = .42 / (1 - .546)
    held = [p.where(hit)[0][i] + slid * (ahead[0], 0, ahead[1])[i] for i in range(3)]
    p.at = r3(held)
    s.hear(hit, 'minecraft:entity.player.hurt', .7), s.hear(hit, 'minecraft:entity.player.attack.knockback', .8, .7)
    crumbs(s, rng, hit, [stand[0] + ahead[0] * 1.6, 1.1, stand[2] + ahead[1] * 1.6], 6, 1.6, 1.0, .2)

    open_ = hit + TICK
    grasp = open_ + 14 * TICK
    four.do(open_, 'attack.open').do(grasp, 'attack.grasp')
    s.hear(open_ + 4 * TICK, 'pallbearers.open', 1.4)
    for k in range(5, 13, 2):
        crumbs(s, rng, open_ + k * TICK, [stand[0] + ahead[0] * 1.45, 1.6, stand[2] + ahead[1] * 1.45], 2, .7, .8, .4, long=.7, gravity=2)
    p.do(hit + .6)
    p.turn(hit + .62, hit + .9, stand)
    p.look(hit + .5, [stand[0], 2.4, stand[2]])
    grip = grasp + 4 * TICK
    hands = Actor(held, 20, mob='cold_grasp', animation='misc.rise', start=round(grip, 3))
    hands.do(grip, 'misc.rise', blend=0).do(grip + .4, 'misc.idle')
    s.hear(grip, 'pallbearers.hands', 1.3), s.hear(grip + .02, 'pallbearers.hold')
    p.look(grip + .15, [held[0], 0, held[2]], 0).put(grip + .16, lookPitch=52)
    # they cannot take a step. They try
    p.key(grip + .25, gait=False)
    y0 = p.yaw
    for k in range(6):
        p.do(grip + .4 + .13 * k, yaw=y0 + (13 if k % 2 else -13))
    p.do(grip + 1.25, yaw=y0)
    p.look(grip + 1.1, [stand[0], 1.3, stand[2]]).put(grip + .9, item='minecraft:iron_sword')
    shut = grasp + 39 * TICK
    for k in (12, 30):
        p.put(grasp + k * TICK, hurt=True)
        s.hear(grasp + k * TICK, 'minecraft:entity.player.hurt_freeze', .7)
    p.put(grip + 1.4, swing=True)
    four.put(grip + 1.5, hurt=True)
    s.hear(grip + 1.5, 'pallbearers.hurt', .8)

    # one alone does not get away in time. Two do
    beside = place(far - .1, -1.75) if place(far, -1.5)[2] < stand[2] else place(far - .1, 1.75)
    arrives = shut - .3
    f = Actor([-3.4, 0, -4.6], -120, player=True, skin='orange', start=round(ram, 3), item='minecraft:iron_axe')
    f.look(0, [-1, 1.4, .3]).look(ram + .3, [stand[0], 1.4, stand[2]])
    f.go(arrives - 2.1, 3.8, (-2.2, 0, -3.9), beside, face=stand, soft=.25, t1=arrives)
    f.put(shut - .1, swing=True)
    four.do(shut, 'attack.close', hurt=True)
    s.hear(shut, 'pallbearers.hurt'), s.hear(shut, 'minecraft:entity.player.attack.strong', .8), s.hear(shut + .02, 'pallbearers.let_go'), s.hear(shut + .3, 'pallbearers.close', 1.3)
    hands.head['end'] = round(shut, 3)
    crumbs(s, rng, shut, [held[0], .25, held[2]], 12, 1.6, 1.6, .25, ('c0d4d6', 'dde8e7', '9db9bf'), .6, .09)
    p.key(shut + .1, gait=True)
    p.look(shut + .15, None, 6)
    # and off
    a = p.go(shut + .3, 4.6, (held[0] + .9, 0, held[2] - .5), (4.6, 0, -1.3), (5.9, 0, -1.6), face=[0, 0, -.6], soft=.25)
    f.look(shut + .4, None, 4)
    b = f.go(shut + .45, 4.5, (beside[0] + 1.0, 0, beside[2] - .9), (3.4, 0, -3.0), (4.9, 0, -3.1), face=[0, 0, -.6], soft=.25)
    p.look(a - .2, [stand[0], 1.4, stand[2]])
    f.look(b - .2, [stand[0], 1.4, stand[2]])
    # they rise, look after them, and take up their walk again
    up = shut + 22 * TICK
    four.do(up, 'misc.idle')
    e = four.go(up + .15, 1.7, (stand[0] + .8, 0, stand[2] - .1), (stand[0] + 1.5, 0, stand[2] - .5), soft=.5)
    s.hear(up + .4, 'pallbearers.step', .5), s.hear(up + .9, 'pallbearers.step', .5, .95)
    s.data['duration'] = round(max(a, b, e) + 1.4, 2)
    wide = [0, .14, 1, .68]
    s.data['shots'] = [{'from': 0, 'to': round(ram, 2), 'zoom': 1.08, 'crop': wide}, {'from': round(ram, 2), 'to': round(shut - 1.2, 2), 'yaw': -26, 'zoom': 1.07, 'crop': wide}, {'from': round(shut - 1.2, 2), 'to': s.data['duration'], 'yaw': -14, 'zoom': 1.08, 'crop': wide}]
    s.write(four, p, f, hands)


if __name__ == '__main__':
    for one in sys.argv[1:] or ('rose_window_moth', 'downspout', 'sexton_crow', 'pallbearers'):
        globals()[one]()
