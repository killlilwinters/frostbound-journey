"""The scenes of the Stocking Stoat, the Rimecracker, the Cloud Sheep and the Thunderray, written out for Moblab.

    python tools/mobs/wild/scenes/props.py
    python tools/mobs/wild/scenes/realm_and_reefs.py

Times are those of the acts in the game. Ways are curves, and whoever goes one starts slowly and stops slowly."""
import json
import math
import pathlib
import random

HERE = pathlib.Path(__file__).resolve().parent
W, IDLE = 'misc.walk', 'misc.idle'


def toward(a, b):
    """Moblab looks from -z, and there is where a yaw of 0 looks, too; -90 is +x."""
    return math.degrees(math.atan2(a[0] - b[0], a[2] - b[2]))


class Actor:
    def __init__(self, at, yaw=0, **what):
        self.head = {**what, 'at': list(at), 'yaw': yaw}
        self.at, self.yaw, self.keys = list(at), yaw, []

    def key(self, t, **what):
        if 'at' in what:
            self.at = [round(v, 3) for v in what['at']]
        if 'yaw' in what:
            self.yaw = what['yaw'] = round(self.yaw + (what['yaw'] - self.yaw + 180) % 360 - 180, 1)
        if self.keys and abs(self.keys[-1]['t'] - t) < 1e-6:
            self.keys[-1].update(what)
        else:
            assert not self.keys or t > self.keys[-1]['t'], (t, self.keys[-1])
            self.keys.append({'t': round(t, 3), **what})
        return self

    def do(self, t, clip, **what): return self.key(t, animation=clip, at=self.at, yaw=what.pop('yaw', self.yaw), **what)

    def stay(self, t): return self.key(t, at=self.at, yaw=self.yaw)

    def go(self, t0, t1, *through, legs=None, loop=1.7, clip=IDLE, then=IDLE, face=None, soft=.35, turn=True):
        """Along a curve through all these places."""
        p = [self.at, *through]
        p = [[2 * p[0][i] - p[1][i] for i in range(3)], *p, [2 * p[-1][i] - p[-2][i] for i in range(3)]]
        line = []
        for a, b, c, d in zip(p, p[1:], p[2:], p[3:]):
            for k in range(24):
                u = k / 24
                line.append([.5 * (2 * b[i] + (c[i] - a[i]) * u + (2 * a[i] - 5 * b[i] + 4 * c[i] - d[i]) * u * u + (3 * b[i] - a[i] - 3 * c[i] + d[i]) * u ** 3) for i in range(3)])
        line.append(list(through[-1]))
        way = [0]
        for a, b in zip(line, line[1:]):
            way.append(way[-1] + math.dist(a, b))
        long, last = t1 - t0, self.yaw
        start = dict(animation=clip, at=self.at, yaw=self.yaw)
        if legs:
            start |= dict(while_moving=legs, distance_per_loop=round(way[-1] / max(1, round(way[-1] / loop)), 4))
        self.key(t0, **start)
        soft = min(soft, long / 2)
        n = max(2, round(long / .1))
        for k in range(1, n + 1):
            t = long * k / n
            full = long - soft                                                                # as far as one gets at full speed
            s = t * t / 2 / soft if t < soft else full - (long - t) ** 2 / 2 / soft if t > long - soft else t - soft / 2
            s *= way[-1] / full
            i = next((i for i in range(len(way) - 1) if way[i + 1] >= s - 1e-9), len(way) - 2)
            u = 0 if way[i + 1] == way[i] else (s - way[i]) / (way[i + 1] - way[i])
            at = [line[i][c] + (line[i + 1][c] - line[i][c]) * u for c in range(3)]
            if turn and math.dist(line[i][::2], line[i + 1][::2]) > 1e-4:
                last = toward(line[i], line[i + 1])
            if face is not None and long - t < .3:
                last = self.yaw + ((face - self.yaw + 180) % 360 - 180) * (1 - (long - t) / .4)
            self.key(t0 + t, at=at, yaw=last)
        self.key(t1, animation=then, yaw=face if face is not None else self.yaw, **({'while_moving': None} if legs else {}))
        return self

    def json(self): return {**self.head, 'keys': self.keys}


def person(who, at, yaw): return Actor(at, yaw, mob=who, scale=.94, animation=IDLE)


def bits(rng, n, at, t, color, up=2.2, wide=1.6, size=(.05, .11), long=.7, spread=.25):
    return [dict(at=[round(at[i] + rng.uniform(-spread, spread) * (1 if i != 1 else 2), 2) for i in range(3)], velocity=[round(rng.uniform(-wide, wide), 2), round(rng.uniform(.2, up), 2), round(rng.uniform(-wide, wide), 2)],
                 gravity=9, start=round(t + rng.uniform(0, .06), 2), end=round(t + rng.uniform(.6, 1) * long, 2), color=rng.choice(color), scale=round(rng.uniform(*size), 3)) for _ in range(n)]


def arc(item, a, b, t0, t1, high=.4, scale=.5, **more):
    """A thing that flies from one hand to another."""
    one = Actor(a, 0, **({'mob': item, 'animation': IDLE} if item.startswith('scene_') else {'item': item}), scale=scale, **more)
    one.head |= dict(start=t0, end=t1)
    for k in range(1, 7):
        u = k / 6
        one.key(t0 + (t1 - t0) * u, at=[a[0] + (b[0] - a[0]) * u, a[1] + (b[1] - a[1]) * u + 4 * high * u * (1 - u), a[2] + (b[2] - a[2]) * u], yaw=0)
    return one


def cues(who, **sounds):
    """What is to be heard, as in the game: name=[(time, pitch), ...]."""
    return sorted((dict(t=round(t, 2), sound=f'frostbound:entity.{who}.{name}', volume=.8, pitch=pitch) for name, all_ in sounds.items() for t, pitch in all_), key=lambda c: c['t'])


def write(name, long, blocks, actors, particles=(), sounds=()):
    out = dict(duration=long, blocks=blocks, actors=[a.json() for a in actors])
    if particles:
        out['particles'] = list(particles)
    if sounds:
        out['sounds'] = list(sounds)
    lines = json.dumps(out, separators=(', ', ': ')).replace('"actors": [', '\n "actors": [').replace('{"mob"', '\n  {"mob"').replace('{"item"', '\n  {"item"').replace('"particles": [', '\n "particles": [').replace('"blocks"', '\n "blocks"').replace('"sounds"', '\n "sounds"')
    (HERE / f'{name}.json').write_text(lines + '\n', encoding='utf-8', newline='\n')
    print(name, long, 's', len(actors), 'actors', len(particles), 'bits')


def block(name, at, size=None): return {'block': name, 'at': at, **({'size': size} if size else {})}


# ------------------------------------------------------------------------------------------------------ the stoat
def stoat():
    under, shelf = [1.5, 0, 1.4], [-1.72, 0, .5]
    rng = random.Random(5)
    it = Actor([3.4, 0, -1.8], 60, mob='stocking_stoat', animation=IDLE)
    it.go(0, 2.2, [2.7, 0, -.3], under, face=180)
    it.do(2.4, 'misc.sniff').do(4.0, 'misc.leap_1').do(5.5, 'misc.sock_idle').stay(7.1)
    it.go(7.1, 10.7, [.6, 0, .1], [-.5, 0, -.5], shelf, clip='misc.sock_hop', then='misc.bump', face=toward(shelf, [-3, 0, .5]), soft=.15)
    it.do(12.0, 'misc.lost', yaw=90).key(14.8, animation='misc.wrong_end', at=it.at, yaw=-60)
    it.do(17.6, 'misc.wriggle')
    fwd = math.radians(-60)
    out = [it.at[0] - math.sin(fwd) * .5, 0, it.at[2] - math.cos(fwd) * .5]
    it.key(19.7, animation='misc.drag', at=out, yaw=120, snap=True)
    it.key(19.75, snap=False)
    it.go(19.75, 22.95, [-.6, 0, -.7], [.7, 0, -.1], under, clip='misc.drag', then='misc.hang_1', face=180)
    it.do(24.15, 'misc.admire').do(26.75, 'misc.carry')
    stand = [-3.8, 0, -1.8]
    near = [stand[0] + 1.05, 0, stand[2] + .75]
    it.go(26.95, 30.35, [1.0, 0, -.1], [-.9, 0, -1.1], near, clip='misc.carry', then='misc.give', face=toward(near, [stand[0] + .1, 0, stand[2] + .3]))
    it.do(32.15, IDLE)
    hung = Actor(under, 180, mob='stocking_stoat', animation='misc.hung')
    hung.key(0).key(4.72, hidden=True).key(23.45, hidden=False)

    # somebody who has been standing about, and cannot believe it
    who = person('scene_traveler', [-3.2, 0, -3.3], 110)
    who.do(0, IDLE).do(4.6, IDLE).do(5.2, 'misc.look', yaw=toward(who.at, under)).stay(6.6)
    who.go(6.6, 8.0, [-3.75, 0, -2.6], stand, legs=W, face=toward(stand, [.4, 0, 0]), then='misc.look')
    who.do(10.4, IDLE, yaw=toward(stand, shelf)).key(10.9, at=stand, yaw=toward(stand, shelf))
    who.do(15.6, 'misc.laugh').do(18.0, 'misc.bent').do(24.4, 'misc.bent', yaw=toward(stand, [.6, 0, -.4])).do(30.2, 'misc.bent', yaw=toward(stand, near))
    who.do(31.8, 'misc.take').do(34.2, 'misc.take', offset=2.39)
    lip, palm = [stand[0] + .7, .1, stand[2] + .58], [stand[0] + .48, 1.0, stand[2] + .4]
    candy = arc('scene_sweet', lip, lip, 30.86, 32.35, high=0, scale=1)
    held = arc('scene_sweet', lip, palm, 32.35, 33.1, high=.12, scale=1)
    for t in (33.2, 35.0):
        held.key(t, at=palm, yaw=0)
    held.head['end'] = 35.0
    write('stocking_stoat', 35, [block('spruce_planks', [-5, -1, -4], [9, 1, 6]), block('spruce_planks', [-5, 0, 2], [9, 3, 1]), block('frostbound:red_gift_block', [-3, 0, 0]), block('frostbound:green_stocking', [-1, 1, 1])],
          [it, hung, who, candy, held], bits(rng, 10, [-2, .7, .5], 10.95, ['cfa956', 'a2342e'], long=.5),
          cues('stocking_stoat', sniff=[(2.5 + .45 * k, 1.4) for k in range(3)], leap=[(4.35, 1.2), (22.95, .9)], hop=[(7.2 + .6 * k, 1) for k in range(6)], bump=[(10.75, 1.2)],
               lost=[(5.5, 1.1), (12.3, 1.1), (13.0, .9), (13.7, 1.2)], out=[(15.9, 1.3), (18.2, 1.1)], give=[(31.2, 1.4)]))


# ------------------------------------------------------------------------------------------------------ the nutcracker
def nutcracker():
    rng = random.Random(9)
    ICE = ['bcd3da', '9dbcc6', 'd8e6e8']
    start, near = [-2.4, 0, 0], [-.05, 0, 0]
    it = Actor(start, -90, mob='rimecracker', animation=IDLE, hand='bite')
    it.do(0, IDLE).do(2.6, 'attack.raise').go(3.8, 5.8, [-1.2, 0, .12], near, clip='attack.gape', then='attack.gape', face=-90)
    it.do(6.0, 'attack.catch', item='minecraft:iron_sword').do(6.8, 'misc.hold').do(8.8, 'attack.chop').do(10.3, 'misc.hold').do(12.3, 'misc.pulled').key(12.42, item=None)
    it.do(14.5, 'attack.shut').do(15.5, 'attack.crack').do(16.2, 'attack.shut', offset=.2).do(17.1, 'attack.crack').key(17.3, hidden=True)

    a = person('scene_traveler', [4.4, 0, 1.9], 100)
    a.head |= dict(item='minecraft:iron_sword', hand='hand_r')
    at = [1.6, 0, 0]
    a.go(0, 2.3, [3.0, 0, .9], at, legs=W, face=90, then=IDLE)
    a.do(3.0, 'misc.ready').do(3.5, 'misc.guard').do(5.1, 'misc.guard').do(5.68, 'misc.strike').key(6.0, item=None)
    a.do(6.08, 'misc.tug').do(9.08, 'misc.tug').do(9.76, 'misc.reel')
    a.key(10.2, at=[1.95, 0, .05], yaw=90).stay(11.06).do(11.06, IDLE).do(12.3, 'misc.grab').key(12.72, item='minecraft:iron_sword')
    a.go(13.1, 14.0, [1.62, 0, .03], legs=W, clip='misc.guard', then='misc.guard', face=90, turn=False).do(15.12, 'misc.hit').do(16.02, 'misc.guard').do(16.72, 'misc.hit').do(17.62, 'misc.lower').do(18.32, IDLE)
    a.do(22.4, 'misc.bow').do(24.2, IDLE)

    b = person('scene_friend', [-4.8, 0, 2.4], 150)
    hold = [-1.42, 0, 0]
    b.do(0, IDLE).do(6.0, IDLE).do(6.5, 'misc.look', yaw=toward(b.at, near)).stay(9.2)
    b.go(9.2, 11.75, [-3.9, 0, 1.2], [-2.7, 0, .25], hold, legs='misc.run', loop=2.5, face=-90, then='misc.lever')
    b.do(14.15, IDLE).go(14.8, 16.2, [-1.75, 0, -.5], [-1.45, 0, -1.25], legs=W, face=toward([-1.45, 0, -1.25], near)).do(19.0, IDLE).do(22.7, 'misc.bow').do(24.5, IDLE)

    guard = Actor(near, -90, mob='thawed_guard', animation='misc.thanks')
    guard.do(0, IDLE, hidden=True).key(17.3, animation='misc.thanks', hidden=False).do(26.7, IDLE)
    blade = arc('minecraft:iron_sword', [.72, 1.6, 0], [1.2, 1.15, -.2], 12.42, 12.72, high=.35, scale=.8)
    write('rimecracker', 27, [block('snow_block', [-6, -1, -3], [12, 1, 7]), block('packed_ice', [4, 0, 3]), block('blue_ice', [5, 0, 3]), block('packed_ice', [5, 1, 3]), {**block('frostbound:frostbell', [-3, 0, 3]), 'solid': False}, {**block('frostbound:frostbell', [2, 0, 3]), 'solid': False}],
          [it, a, b, guard, blade], bits(rng, 14, [.35, 1.7, 0], 15.52, ICE) + bits(rng, 8, [.35, 1.7, 0], 17.12, ICE) + bits(rng, 42, [-.05, 1.1, 0], 17.24, ICE, up=3.4, wide=2.4, size=(.08, .2), long=1.1, spread=.4),
          cues('rimecracker', creak=[(2.6 + .3 * k, .6 + .12 * k) for k in range(4)] + [(4.3, 1.1), (5.3, 1.1), (9.2, .8)], seize=[(6.0, .8)], chop=[(9.76, .7)], lever=[(12.3, .9)], spit=[(12.42, .9)], snap=[(14.5, .8), (16.2, .9)],
               crack=[(15.5, .8), (17.12, .6), (21.0, 1.5)], thaw=[(17.3, .8)]))


# ------------------------------------------------------------------------------------------------------ the sheep
def sheep():
    it = Actor([-3.2, 0, 1.2], -100, mob='cloud_sheep', animation=IDLE)
    it.go(0, 3.0, [-1.8, 0, .9], [-.3, 0, .1], face=-62)
    it.do(4.0, 'misc.graze').do(7.4, 'misc.swell').do(9.8, 'misc.rise').stay(10.1)

    def ease(u): return u * u * (3 - 2 * u)
    for k in range(1, 21):                                                                    # as CloudSheep.hover does it
        it.key(10.1 + .1 * k, at=[it.at[0], 2.2 * ease(k / 20), it.at[2]], yaw=-62)
    it.do(12.4, 'misc.rain').stay(15.2)
    for k in range(1, 15):
        it.key(15.2 + .1 * k, at=[it.at[0], 2.2 * (1 - ease(k / 14)), it.at[2]], yaw=-62)
    it.do(16.8, 'misc.landed').do(19.4, 'misc.idle_small')

    who = person('scene_traveler', [4.0, 0, -2.0], -40)
    stand, below = [1.75, 0, -.45], [.42, 0, -.1]
    who.do(0, IDLE).do(4.4, IDLE).do(4.9, IDLE, yaw=toward(who.at, [-.3, 0, .1])).stay(6.2)
    who.go(6.2, 8.4, [3.1, 0, -1.6], stand, legs=W, face=toward(stand, [-.3, 0, .1]))
    who.do(10.6, 'misc.up').do(11.3, 'misc.gaze').stay(12.5)
    who.do(12.5, 'misc.gaze').do(13.3, 'misc.palm').do(14.5, 'misc.soaked').do(16.9, IDLE).do(17.5, 'misc.laugh').do(19.9, 'misc.bent')
    write('cloud_sheep', 21.4, [block('frostbound:cloud_block', [-5, -1, -3], [6, 1, 7]), block('frostbound:cloud_block', [1, -1, -3], [4, 1, 5]), block('frostbound:cotton_candy_cloud_pink', [1, -1, 2], [4, 1, 2]), block('frostbound:cotton_candy_cloud_pink', [2, 0, 3], [3, 1, 1])],
          [it, who], sounds=cues('cloud_sheep', graze=[(4.6, .9), (5.6, 1), (6.6, .9)], rumble=[(7.9, 1.7), (9.1, 1.4)], rise=[(10.1, 1.2)], rain=[(12.6 + .5 * k, 1.3) for k in range(8)], landed=[(16.8, 1.3)]))


# ------------------------------------------------------------------------------------------------------ the ray
def ray():
    rng = random.Random(4)
    C = [.5, 0, .5]                                                                           # the middle of the bowl
    BELOW, RAINS = -4.6 - .4, 7.4
    under = lambda x, z: [x, BELOW, z]
    it = Actor(under(5.5, 4.5), 90, mob='thunderray', animation='attack.shadow')
    shade = Actor([5.0, .02, 3.6], 90, mob='scene_shadow', animation=IDLE)
    who = person('scene_traveler', [-6.3, 0, -3.6], -60)

    # it circles, somebody comes, it has felt their steps
    way = [[3.2, 0, 4.2], [-.6, 0, 4.0], [-3.2, 0, 1.6], [-2.4, 0, -1.4], [.2, 0, -.9], [C[0], 0, C[2]]]
    shade.do(0, IDLE, scale=.001).key(.7, scale=1, at=shade.at, yaw=90)
    shade.go(.7, 5.4, *[[x, .02, z] for x, _, z in way], soft=.5)
    it.go(.7, 5.4, *[under(x, z) for x, _, z in way], clip='attack.shadow', then='attack.shadow', soft=.5)
    first = [-.9, 0, -.4]
    who.go(0, 3.0, [-4.4, 0, -2.6], [-2.6, 0, -1.2], first, legs=W, face=-60)
    who.do(3.5, 'misc.startle', yaw=toward(first, [-2.8, 0, .8])).do(4.1, 'misc.watch')
    who.go(4.7, 5.7, [-.2, 0, .1], [C[0], 0, C[2]], legs=W, clip='misc.watch', then='misc.watch', face=-90)
    it.stay(RAINS)
    # the ground rains away from under them, from outside to inside
    who.do(7.3, 'misc.watch').do(RAINS + .1, 'misc.totter')
    shade.stay(RAINS).key(RAINS + .9, scale=.45, at=shade.at, yaw=shade.yaw).key(RAINS + 1.25, scale=.001, at=shade.at, yaw=shade.yaw)
    it.go(RAINS, 9.6, [C[0], -2.2, C[2]], clip='attack.rain', then='attack.rain', turn=False)
    who.do(8.9, 'misc.drop')
    for k in range(1, 8):
        u = k / 7
        who.key(8.9 + .7 * u, at=[C[0], -1.62 * u ** 2, C[2] + .12 * u], yaw=-90)
    cloud = Actor(C, 180, mob='scene_cloud', animation=IDLE)
    cloud.do(0, IDLE).do(RAINS, 'misc.rain')

    # it weighs up who that is; then up, once round, and down where there is ground
    ride = [(9.6, C[0], -2.2, C[2], it.yaw)]
    for k in range(1, 12):
        ride.append((9.6 + .1 * k, C[0], -2.2 + .05 * math.sin(k * 1.4), C[2], it.yaw))
    R, y0, turned = 3.6, it.yaw, ride[-1][0]
    first_yaw = -90
    for k in range(1, 13):
        u = k / 12
        s = u * u * (3 - 2 * u)
        ride.append((turned + .1 * k, C[0], -2.2 + 4.6 * s, C[2], y0 + ((first_yaw - y0 + 180) % 360 - 180) * s))
    t = ride[-1][0]
    for k in range(1, 43):                                                                    # a curve that opens, goes round and closes again
        u = k / 42
        a, r = -math.pi / 2 + u * 2.3 * math.pi, R * min(1, u * 3.4)
        ride.append((t + .1 * k, C[0] + math.cos(a) * r + 0, 2.4 + .2 * math.sin(k * .2), C[2] + math.sin(a) * r, None))
    t = ride[-1][0]
    shore, a0 = [-4.6, .38, .9], ride[-1]
    for k in range(1, 15):
        u = k / 14
        s = u * u * (3 - 2 * u)
        ride.append((t + .1 * k, a0[1] + (shore[0] - a0[1]) * s, a0[2] + (shore[1] - a0[2]) * s, a0[3] + (shore[2] - a0[3]) * s - 1.0 * math.sin(math.pi * u), None))
    lands = ride[-1][0]
    it.key(9.6, animation='attack.carry')
    who.do(9.6, 'misc.sit')
    yaw = it.yaw
    does = {12: 'misc.peer', 36: 'misc.pay', 52: 'misc.sit'}
    for i, (t, x, y, z, w) in enumerate(ride[1:], 1):
        if w is None:
            nx, nz = (ride[i + 1][1], ride[i + 1][3]) if i + 1 < len(ride) else (x + x - ride[i - 1][1], z + z - ride[i - 1][3])
            if math.hypot(nx - x, nz - z) > .015:
                w = toward([x, 0, z], [nx, 0, nz])
            else:
                w = yaw
        d = (w - yaw + 180) % 360 - 180
        yaw += max(-14, min(14, d))
        it.key(t, at=[x, y, z], yaw=yaw)
        f = math.radians(yaw)
        who.key(t, at=[x + math.sin(f) * .12, y + .58, z + math.cos(f) * .12], yaw=yaw, **({'animation': does[i]} if i in does else {}))
    it.do(lands, 'attack.set_down')
    off = [it.at[0] + .1, 0, it.at[2] - 1.75]
    who.do(lands + .3, 'misc.off')
    a = who.at
    for k in range(1, 8):
        u = k / 7
        who.key(lands + .3 + .7 * u, at=[a[0] + (off[0] - a[0]) * u, a[1] * (1 - u * u) + .5 * u * (1 - u), a[2] + (off[2] - a[2]) * u], yaw=who.yaw)
    who.do(lands + 1.0, IDLE).key(lands + 1.5, at=off, yaw=toward(off, it.at))
    leaves = lands + 1.0
    it.go(leaves, leaves + 3.0, [-3.4, .6, 2.6], [-.9, .2, 4.2], [2.0, -2.0, 4.6], [3.6, -5.2, 3.6], clip=IDLE, then=IDLE)
    who.do(lands + 2.0, 'misc.wave').do(lands + 3.8, IDLE)
    back = RAINS + 10.0
    puffs = bits(rng, 30, [.9, .1, 4.4], leaves + 1.75, ['f3f6f9', 'dfe6ee'], up=1.6, wide=1.4, size=(.1, .24), long=1, spread=.9) + bits(rng, 26, [.5, .1, .5], RAINS + .2, ['a9c3d0', 'dfe6ee'], up=.8, wide=1.0, long=1.6, spread=1.6)
    layers = []
    hole = {(x, z): min(3, 4 - max(abs(x), abs(z))) for x in range(-3, 4) for z in range(-3, 4) if abs(x) + abs(z) <= 5}
    for y in range(4):
        for z in range(-5, 7):
            row, x = [], -7
            while x < 7:
                if hole.get((x, z), 0) > y:
                    x += 1
                    continue
                n = x
                while n < 7 and hole.get((n, z), 0) <= y:
                    n += 1
                layers.append(block('frostbound:cloud_block', [x, -1 - y, z], [n - x, 1, 1]))
                x = n
    write('thunderray', round(max(lands + 4.6, back + 4.6), 1), layers, [cloud, shade, it, who], puffs,
          cues('thunderray', thunder=[(RAINS - 3 + .75 * k, .7 if k < 3 else .55) for k in range(4)], pour=[(RAINS + .6 * k, 1.1) for k in range(4)], catch=[(9.6, 1)], fare=[(13.9, 1.2)], regrow=[(back + .4 * k, 1) for k in range(8)]))


stoat()
nutcracker()
sheep()
ray()
