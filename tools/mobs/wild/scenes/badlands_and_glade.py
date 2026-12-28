"""The scenes of the Jackalopes, the Stranger, the Wish Hart and the Unanswered, written out for Moblab.

    python tools/mobs/wild/scenes/badlands_and_glade.py

Times are those of the acts in the game, and so are the distances. Whoever goes somewhere starts slowly and stops slowly."""
import json
import math
import pathlib
import random

HERE = pathlib.Path(__file__).resolve().parent
IDLE = 'misc.idle'


def toward(a, b):
    """Moblab looks from -z, and there is where a yaw of 0 looks, too; -90 is +x."""
    return round(math.degrees(math.atan2(a[0] - b[0], a[2] - b[2])), 1)


def smooth(f): return f * f * (3 - 2 * f)


class Actor:
    def __init__(self, at, yaw=0, **what):
        self.head = {**what, 'at': list(at), 'yaw': yaw}
        self.at, self.keys = list(at), []

    def key(self, t, **what):
        if 'at' in what:
            self.at = what['at'] = [round(v, 3) for v in what['at']]
        if self.keys and abs(self.keys[-1]['t'] - t) < 1e-6:
            self.keys[-1].update(what)
        else:
            assert not self.keys or t > self.keys[-1]['t'], (t, self.keys[-1])
            self.keys.append({'t': round(t, 3), **what})
        return self

    def stay(self, t, **what): return self.key(t, at=self.at, **what)

    def go(self, t, t1, *points, steps=0, **what):
        """Along a soft curve through these points, from t to t1."""
        way = [self.at, *points]
        n = steps or max(4, round((t1 - t) * 10))
        self.stay(t, **what)
        for k in range(1, n + 1):
            f = smooth(k / n) * .55 + k / n * .45                                         # soft at both ends, and even in between
            while len(way) > 3: way = [*way[:2], *way[2:]]; break
            p = curve(way, f)
            q = curve(way, max(0, f - .04))
            self.key(t + (t1 - t) * k / n, at=p, **({} if what.get('keeps') else {'yaw': toward(q, p)}))
        return self

    def json(self): return {**self.head, 'keys': self.keys}


def curve(p, f):
    """A Bezier curve through any number of handles."""
    p = [list(v) for v in p]
    while len(p) > 1: p = [[a + (b - a) * f for a, b in zip(u, v)] for u, v in zip(p, p[1:])]
    return p[0]


class Scene:
    def __init__(self, name, duration, camera):
        self.name, self.data = name, {'duration': duration, 'camera': camera, 'blocks': [], 'actors': [], 'strips': [], 'particles': [], 'sounds': []}
        self.rng = random.Random(name)

    def block(self, what, at, size=None, **more):
        self.data['blocks'].append({'block': what, 'at': list(at), **({'size': list(size)} if size else {}), **more})

    def actor(self, *args, **what):
        a = Actor(*args, **what)
        self.data['actors'].append(a)
        return a

    def sound(self, t, what, volume=1.0, pitch=1.0): self.data['sounds'].append({'t': round(t, 2), 'sound': 'frostbound:entity.' + what, 'volume': volume, 'pitch': round(pitch, 2)})

    def puff(self, t, at, n, color, wide=1.2, high=1.6, last=.5, scale=.07, gravity=6.0):
        """What the game does with particles, with fewer of them."""
        for k in range(n):
            a = math.tau * (k + self.rng.random()) / n
            much = .5 + self.rng.random() * .5
            self.data['particles'].append({'at': [round(v, 2) for v in (at[0] + math.cos(a) * .2, at[1] + .08, at[2] + math.sin(a) * .2)], 'velocity': [round(math.cos(a) * wide * much, 2), round(high * much, 2), round(math.sin(a) * wide * much, 2)],
                                           'gravity': gravity, 'start': round(t, 2), 'end': round(t + last * (.7 + .3 * much), 2), 'scale': scale, 'color': color})

    def write(self):
        data = {k: v for k, v in self.data.items() if v != []}
        data['actors'] = [a.json() for a in self.data['actors']]
        data['sounds'].sort(key=lambda s: s['t'])
        assert len(data['actors']) <= 12 and len(data.get('particles', [])) <= 64 and len(data.get('strips', [])) <= 96 and len(data['sounds']) <= 64, self.name
        lines = []
        for k, v in data.items():
            if isinstance(v, list):
                lines.append(f' {json.dumps(k)}: [\n' + ',\n'.join('  ' + (json.dumps({n: m for n, m in one.items() if n != 'keys'})[:-1] + (', "keys": [\n' + ',\n'.join('    ' + json.dumps(key) for key in one['keys']) + ']}' if 'keys' in one else '}')) for one in v) + ']')
            else:
                lines.append(f' {json.dumps(k)}: {json.dumps(v)}')
        (HERE / f'{self.name}.json').write_text('{\n' + ',\n'.join(lines) + '\n}\n', encoding='utf-8', newline='\n')
        print(self.name, data['duration'], 's,', len(data['actors']), 'actors,', len(data['sounds']), 'sounds')


MUD, DUST = '9a6f4e', 'c9a077'


def badlands(s, x0, x1, z0, z1, deep=1):
    s.block('packed_mud', (x0, -deep, z0), (x1 - x0, deep, z1 - z0))


# ---------------------------------------------------------------------------------------------------------------- the jackalopes
def jackalope():
    s = Scene('jackalope', 26.4, {'yaw': 32, 'pitch': 14, 'zoom': 1.05})
    badlands(s, -6, 7, -2, 4)
    for at, size in (((-6, 0, 3), (3, 1, 1)), ((-6, 1, 3), (1, 1, 1)), ((4, 0, 3), (2, 1, 1))): s.block('frostbound:butterscotch_band_block', at, size)
    for at in ((-2, 0, 3), (6, 0, 2), (2, 0, 3)): s.block('dead_bush', at, solid=False)
    a = s.actor((3.7, 0, 1.6), 90, mob='jackalope')                                          # it stamps
    b = s.actor((-3.4, 0, -1.7), -90, mob='jackalope')                                       # it faints
    APART, BACKS, STEP = 1.12, .62, .3
    for one, sx, late in ((a, 1, 0), (b, -1, .12)):
        one.key(.15 + late, walk_to=[sx * APART, 0, 0], speed=4.8, then={'animation': 'misc.up', 'yaw': 90 * sx})
        one.key(1.32 + late, animation='misc.ready', yaw=90 * sx)
        one.at = [sx * APART, 0, 0]
    t = 1.6
    s.sound(t + .8, 'jackalope.bow', .6)
    s.sound(t + .82, 'jackalope.bow', .6, 1.12)
    s.sound(t + 2.9 + 4.6, 'jackalope.whirl', .7)
    for one, sx in ((a, 1), (b, -1)):
        face, back = 90 * sx, -90 * sx
        one.stay(t, animation='misc.bow', yaw=face).stay(t + 1.5, animation='misc.back', yaw=face)
        one.key(t + 1.6, at=(sx * APART, 0, 0), yaw=face - 40).key(t + 1.88, at=(sx * .82, 0, 0), yaw=back).key(t + 2.3, at=(sx * BACKS, 0, 0), yaw=back)
        h = t + 2.9
        for k in range(10):
            x = BACKS + k * STEP
            one.stay(h, animation='misc.hop', yaw=back)
            for dt, f, y in ((.1, .25, .42), (.2, .5, .52), (.3, .75, .3), (.4, 1, 0)): one.key(h + dt, at=(sx * (x + STEP * f), y, 0))
            if sx > 0:
                s.sound(h, 'jackalope.hop', .8, .845 + k * .045)
            h += .45
        far = sx * (BACKS + 10 * STEP)
        one.stay(h, animation='misc.whirl', yaw=back).stay(h + .15, yaw=back).stay(h + .35, yaw=back + 90).stay(h + .55, yaw=face).stay(h + .8, animation='misc.stare', yaw=face)
        s.puff(h + .55, (far, 0, 0), 4, DUST, .9, 1.0)
    bang = h + 2.8 + .5                                                                     # h: the last hop is over
    a.stay(bang - .5, animation='misc.stamp')
    b.stay(bang, animation='misc.faint')
    s.sound(bang, 'jackalope.stamp', 1.4)
    s.puff(bang, (a.at[0] - .1, 0, -.2), 10, DUST, 1.6, 1.8)
    a.stay(bang + .6, animation='misc.ready')
    s.sound(bang + .05, 'jackalope.gasp'), s.sound(bang + 1.9, 'jackalope.gasp', .8, .75)
    s.sound(bang + 2.6, 'jackalope.thud', 1.2), s.sound(bang + 3, 'jackalope.sigh', .8)
    s.puff(bang + 2.6, (b.at[0], 0, .1), 10, DUST, 1.5, 1.2)
    b.stay(bang + 3.4, animation='misc.gone')
    oh = bang + 3.0
    a.stay(oh, animation='misc.aghast')
    s.sound(oh + .1, 'jackalope.aghast', .8), s.sound(oh + .9, 'jackalope.aghast', .8, 1.2)
    run = oh + 1.6
    beside = b.at[0] + 1.6
    a.key(run, walk_to=[beside, 0, 0], speed=6.2, then={'animation': 'misc.fan', 'yaw': 90})
    fan = run + (a.at[0] - beside) / 6.2
    a.at = [beside, 0, 0]
    for k in range(1, 8): s.sound(fan + .35 * k, 'jackalope.fan', .6, .9 + .03 * (k * 5 % 7))
    b.stay(fan + 1.2, animation='misc.peek')
    up = fan + 1.2 + 2.2
    b.stay(up, animation='misc.rise')
    a.key(up, animation='misc.up', at=a.at).key(up + .5, animation='misc.ready')
    s.sound(up + 1.4, 'jackalope.well', .9)
    end = up + 2.2
    for one, p in ((a, 1), (b, 1.12)):
        one.key(end, animation='misc.bow', at=one.at)
        one.key(end + .5, at=(one.at[0] + (.32 if one is a else -.32), 0, 0))
        s.sound(end + .8, 'jackalope.bow', .6, p)
        one.stay(end + 1.5, animation=IDLE)
    s.data['duration'] = round(end + 2.6, 1)
    s.write()


# ---------------------------------------------------------------------------------------------------------------- the Stranger
def the_stranger():
    s = Scene('the_stranger', 16.0, {'yaw': -48, 'pitch': 12, 'zoom': 1.1})
    badlands(s, -9, 8, -3, 6)
    s.block('packed_mud', (-9, -4, -3), (17, 3, 9))                                                             # so deep that the whole clock finds room in it
    for at, size in (((-9, 0, 5), (3, 1, 1)), ((-1, 0, 5), (9, 1, 1)), ((1, 1, 5), (6, 1, 1)), ((3, 2, 5), (3, 2, 1))): s.block('frostbound:butterscotch_band_block', at, size)
    for at in ((-8, 0, -1), (0, 0, 4), (5, 0, 3)): s.block('dead_bush', at, solid=False)
    he, there, mark = (-4, 0, 0), (-5.4, 0, 2.2), (3.2, 0, 0)
    who = s.actor(he, -90, mob='the_stranger')
    clock = s.actor(there, toward(there, mark), mob='stranger_noon')
    p = s.actor((7.4, 0, -2.4), 60, player=True, item='minecraft:iron_sword')
    p.key(.1, walk_to=list(mark), speed=4.0, then={'yaw': 90})
    p.at = list(mark)
    ask = 2.0
    who.stay(0, animation=IDLE).stay(ask, animation='attack.challenge')
    s.sound(ask + .7, 'the_stranger.challenge', 1.4)
    clock.key(0, hidden=True).key(ask + .8, hidden=False, animation='misc.come')
    s.sound(ask + .85, 'the_stranger.rise', 1.2)
    s.puff(ask + .95, there, 10, 'c8cac0', 1.3, 1.6)
    for t, yaw, pitch in ((ask + .5, 0, 0), (ask + .75, 0, 34), (ask + 1.15, 0, 34), (ask + 1.45, -14, -4), (ask + 2.2, -14, -4), (ask + 2.5, 0, 0)): p.stay(t, yaw=90, lookYaw=yaw, lookPitch=pitch)
    count = ask + 3
    noon = count + 4.8
    ring = [(mark[0] + 3 * math.cos(math.tau * k / 30), mark[2] + 3 * math.sin(math.tau * k / 30)) for k in range(30)]
    line = [(he[0] + .6 + .5 * k, 0) for k in range(8)]
    for k, (x, z) in enumerate(ring + line):
        start = ask + (.03 * k if k < 30 else .9 * (k - 29) / 8)
        s.data['strips'].append({'from': [round(x - .1, 2), .03, round(z, 2)], 'to': [round(x + .1, 2), .03, round(z, 2)], 'width': .2, 'flat': True, 'color': 'e6bd84ff', 'start': round(start, 2), 'end': round(noon + .3 if k < 30 else count + .3, 2)})
    who.stay(count, animation='attack.count')
    for k, t in [(k, .5 * k) for k in range(1, 6)] + [(6, 3.8), (7, 4.3)]:
        clock.stay(count + t, animation=f'misc.beat_{k}')
        if k == 5:
            clock.stay(count + 3, animation='misc.stuck_5')
            s.sound(count + 3, 'the_stranger.stuck', 1.4)
        s.sound(count + t, 'the_stranger.tick', 1.6, .8 + .05 * k)
    for t, yaw, pitch in ((3.05, 0, 0), (3.25, -15, -6), (3.75, -15, -6), (3.95, 0, 0)): p.stay(count + t, yaw=90, lookYaw=yaw, lookPitch=pitch)
    clock.stay(noon, animation='misc.noon')
    s.sound(noon, 'the_stranger.noon', 2.5)
    who.stay(noon, animation='attack.draw')
    p.stay(noon + .35, swing=True)                                                         # quicker than he is, for his arm is frozen
    hit = noon + .4
    hip = (-3.9, .95, -.4)
    for k in range(20):
        f = (k + 1) / 21
        s.data['particles'].append({'at': [round(a + (b - a) * f, 2) for a, b in zip((mark[0] - .5, 1.25, 0), hip)], 'velocity': [0, .05, 0], 'gravity': 0, 'start': round(hit + .004 * k, 3), 'end': round(hit + .3 + .012 * k, 2), 'scale': .09, 'color': 'c99a62'})
    s.puff(hit, hip, 14, 'd9963a', 1.7, 2.2, .8, .09, 9)
    who.stay(hit, animation='misc.beaten', hurt=True, throw={'velocity': [-.24, .2, 0]})
    s.sound(hit, 'the_stranger.beaten', 1.4)
    clock.stay(noon + 1.5, animation='misc.go_8').stay(noon + 2.7, hidden=True)
    p.stay(noon + .9, walk_to=[-2.4, 0, -.2], speed=5.4, then={'yaw': 90})                    # he is open now, and that is what one uses it for
    p.at = [-2.4, 0, -.2]
    p.stay(noon + 2.1, yaw=90, swing=True)
    who.key(noon + 2.2, hurt=True, throw={'velocity': [-.2, .1, 0]})
    s.sound(noon + 2.2, 'the_stranger.hit', 1)
    p.go(noon + 2.7, noon + 4.0, (-.6, 0, -.9), (1.2, 0, -.6), keeps=True)
    who.key(hit + 4, animation=IDLE)
    p.stay(hit + 4.4, yaw=90, crouch=True).stay(hit + 4.75, crouch=False)                       # no hard feelings
    s.write()


if __name__ == '__main__':
    import sys
    for what in sys.argv[1:] or ('jackalope', 'the_stranger', 'wish_hart', 'the_unanswered'): globals()[what]()
