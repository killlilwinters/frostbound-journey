"""The scenes of the Bosun Seal, the Figurehead, the Bookworm and the Overdue, written out for Moblab.

    python tools/mobs/wild/scenes/fjord_and_archives.py

Times are those of the acts in the game, and so are ways and speeds. In the film +x is on the right and -z is in front; it is the mirror image of the game, so what is on somebody's left there is on their left here as well."""
import json
import math
import pathlib
import random
import sys

HERE = pathlib.Path(__file__).resolve().parent
TICK = .05


def toward(a, b):
    """The yaw with which one looks from a to b: 0 is -z, -90 is +x."""
    return math.degrees(math.atan2(a[0] - b[0], a[2] - b[2]))


def near(yaw, last): return last + (yaw - last + 180) % 360 - 180


class Actor:
    def __init__(self, at, yaw, **what):
        self.head, self.at, self.yaw, self.keys = {**what, 'at': list(at), 'yaw': round(yaw, 1)}, list(at), yaw, {}

    def key(self, t, **what):
        if 'at' in what:
            self.at = what['at'] = [round(v, 3) for v in what['at']]
        if 'yaw' in what:
            self.yaw = near(what['yaw'], self.yaw)
            what['yaw'] = round(self.yaw, 1)
        self.keys.setdefault(round(t, 3), {}).update(what)
        return self

    def stay(self, t): return self.key(t, at=self.at, yaw=self.yaw)

    def turn(self, t0, t1, yaw):
        self.stay(t0)
        was, to = self.yaw, near(yaw, self.yaw)
        for k in range(1, 6):
            u = k / 5
            self.key(t0 + (t1 - t0) * u, at=self.at, yaw=was + (to - was) * u * u * (3 - 2 * u))
        return self

    def go(self, t0, speed, *through, soft=.3, face=None, back=False):
        """Along a curve through these places at so many blocks a second, starting and stopping softly; back: without turning round. Returns when it is there."""
        p = [self.at, *through]
        p = [[2 * a - b for a, b in zip(p[0], p[1])], *p, [2 * a - b for a, b in zip(p[-1], p[-2])]]
        line = [[.5 * (2 * b[i] + (c[i] - a[i]) * u + (2 * a[i] - 5 * b[i] + 4 * c[i] - d[i]) * u * u + (3 * b[i] - a[i] - 3 * c[i] + d[i]) * u ** 3) for i in range(3)]
                for a, b, c, d in zip(p, p[1:], p[2:], p[3:]) for u in (k / 24 for k in range(24))] + [list(through[-1])]
        way = [0]
        for a, b in zip(line, line[1:]):
            way.append(way[-1] + math.dist(a, b))
        soft = min(soft, way[-1] / speed * .9)
        long = way[-1] / speed + soft
        self.stay(t0)
        first, heading = self.yaw, None
        n = max(3, round(long / .1))
        for k in range(1, n + 1):
            t = long * k / n
            s = speed * (t * t / 2 / soft if t < soft else long - soft - (long - t) ** 2 / 2 / soft if t > long - soft else t - soft / 2)
            i = next((i for i in range(len(way) - 1) if way[i + 1] >= s - 1e-9), len(way) - 2)
            u = 0 if way[i + 1] == way[i] else min(1, (s - way[i]) / (way[i + 1] - way[i]))
            heading = near(toward(line[i], line[i + 1]), self.yaw)
            yaw = first + (near(heading, first) - first) * min(1, t / .25)
            if back:
                yaw = first + (near(face, first) - first) * t / long
            elif face is not None and long - t < .3:
                yaw += (near(face, yaw) - yaw) * (1 - (long - t) / .3)
            self.key(t0 + t, at=[line[i][c] + (line[i + 1][c] - line[i][c]) * u for c in range(3)], yaw=yaw)
        return t0 + long

    def json(self): return {**self.head, 'keys': [{'t': t, **self.keys[t]} for t in sorted(self.keys)]}


def bits(rng, n, at, t, colors, up=(.3, 1.6), wide=.8, spread=.2, scale=(.05, .1), long=.6, gravity=7):
    return [dict(at=[round(at[0] + rng.uniform(-spread, spread), 2), round(at[1], 2), round(at[2] + rng.uniform(-spread, spread), 2)], velocity=[round(rng.uniform(-wide, wide), 2), round(rng.uniform(*up), 2), round(rng.uniform(-wide, wide), 2)],
                 gravity=gravity, start=round(t + rng.uniform(0, .05), 2), end=round(t + long * rng.uniform(.7, 1), 2), color=rng.choice(colors), scale=round(rng.uniform(*scale), 3)) for _ in range(n)]


def heard(who, **sounds):
    """name=[(time, volume, pitch), ...], as in the game."""
    return [dict(t=round(t, 2), sound=f'frostbound:entity.{who}.{name}', volume=v, pitch=p) for name, all_ in sounds.items() for t, v, p in all_]


def block(name, x, y, z, *size): return dict(block=name if ':' in name else 'frostbound:' + name, at=[x, y, z], **({'size': list(size)} if size else {}))


def ground(x, z, *rows, **what):
    """A floor, drawn as one sees it from above: a letter for each block."""
    out = []
    for dz, row in enumerate(rows):
        k = 0
        while k < len(row):
            n = 1
            while k + n < len(row) and row[k + n] == row[k]:
                n += 1
            out.append(block(what[row[k]], x + k, -1, z + dz, n, 1, 1))
            k += n
    return out


def write(name, long, camera, blocks, actors, particles=(), strips=(), sounds=()):
    assert len(actors) <= 12 and len(particles) <= 64 and len(strips) <= 96 and len(sounds) < 64, (name, len(actors), len(particles), len(strips), len(sounds))
    out = dict(duration=long, camera=camera, blocks=blocks, actors=[a.json() for a in actors], particles=list(particles), strips=list(strips), sounds=sorted(sounds, key=lambda s: s['t']))
    text = json.dumps({k: v for k, v in out.items() if v != []}, separators=(', ', ': '))
    for key in ('camera', 'blocks', 'actors', 'particles', 'strips', 'sounds'):
        text = text.replace(f', "{key}": ', f',\n "{key}": ')
    for key in ('block', 'mob', 'player', 'item'):
        text = text.replace(f'{{"{key}": ', f'\n  {{"{key}": ')
    (HERE / f'{name}.json').write_text(text + '\n', encoding='utf-8', newline='\n')


# ------------------------------------------------------------------------------------------------------ letters
GLYPHS = dict(K=('#   #', '#  # ', '###  ', '#  # ', '#   #', '#   #', '#   #'), N=('#   #', '##  #', '# # #', '#  ##', '#   #', '#   #', '#   #'), E=('#####', '#    ', '###  ', '#    ', '#    ', '#    ', '#####'),
              L=('#    ',) * 6 + ('#####',), T=('#####',) + ('  #  ',) * 6, A=(' ### ', '#   #', '#####', '#   #', '#   #', '#   #', '#   #'))


def rows(letter):
    """The fewest strips that make it: long upright ones first, then what is left, row by row."""
    g, out = [list(r) for r in GLYPHS[letter]], []
    for x in range(5):
        y = 0
        while y < 7:
            n = 0
            while y + n < 7 and g[y + n][x] == '#':
                n += 1
            if n >= 4:
                out.append((x, y, 1, n))
                for k in range(n):
                    g[y + k][x] = ' '
            y += max(1, n)
    for y in range(7):
        x = 0
        while x < 5:
            n = 0
            while x + n < 5 and g[y][x + n] == '#':
                n += 1
            if n:
                out.append((x, y, n, 1))
            x += max(1, n)
    return out


def letter(ch, middle, size, right, color, born, dies, way):
    """middle: where the middle of the letter is in the end. way(t): how far from there it is, how large and how opaque, at any time."""
    out = []
    for x, y, w, h in rows(ch):
        tall = h > w
        x0, x1, y0, y1 = x - 2.5, x - 2.5 + w, 3.5 - y - h, 3.5 - y
        keys = []
        steps = [born + .05 * k for k in range(int((dies - born) / .05) + 1)]
        last = None
        for t in steps:
            dx, dy, big, seen = way(t)
            u = size * big
            ends = ((((x0 + x1) / 2 * u, y0 * u), ((x0 + x1) / 2 * u, y1 * u)) if tall else ((x0 * u, (y0 + y1) / 2 * u), (x1 * u, (y0 + y1) / 2 * u)))
            a, b = ([round(middle[0] + (dx + e[0]) * right[0], 3), round(middle[1] + dy + e[1], 3), round(middle[2] + (dx + e[0]) * right[2], 3)] for e in ends)
            now = dict([('from', a), ('to', b), ('width', round((w if tall else h) * u, 3)), ('color', color + f'{round(255 * seen):02x}')])
            if now != last or t == steps[-1]:
                keys.append(dict(t=round(t, 2), **now))
            last = now
        out.append({'from': keys[0]['from'], 'to': keys[0]['to'], 'width': keys[0]['width'], 'color': keys[0]['color'], 'start': round(born, 2), 'end': round(dies, 2), 'keys': keys})
    return out


def across(yaw): return (math.cos(math.radians(yaw)), 0, -math.sin(math.radians(yaw)))


# ------------------------------------------------------------------------------------------------------ the seals
def seals():
    rng = random.Random(4)
    P, F, B, T, A, X, S, W, L = .4, 2.1, 5.1, 7.3, 9.5, 13.9, 16.5, 19.0, 21.8              # pipe, fetch, balance, toss, applause, it falls, silence, shame, and the last one
    END = 24.8
    boss = Actor((0, 0, 0), 90, mob='bosun_seal', animation='misc.idle')
    for t, clip in ((P, 'pipe'), (F, 'fetch'), (B, 'balance'), (T, 'toss'), (A, 'balance'), (A + 2.2, 'balance'), (X, 'fumble'), (S, 'silence'), (W, 'shame'), (L, 'watch')):
        boss.key(t, animation='misc.' + clip)
    seats = [(-3.5 * math.cos(math.radians(a)), 0, 3.5 * math.sin(math.radians(a))) for a in (-37, 0, 37)]
    late = 2
    from_ = [((-5.6, 0, -3.6), (-4.2, 0, -3.0)), ((-6.6, 0, -.9), (-5.0, 0, -.1)), ((-5.2, 0, 3.9), (-3.8, 0, 3.2))]
    crowd = []
    for k, seat in enumerate(seats):
        start, over = from_[k]
        one = Actor(start, toward(start, over), mob='bosun_seal', animation='misc.idle', scale=(1, .97, .94)[k])
        there = one.go(.15 * k, 1.38 if k == late else 1.95, over, seat, face=toward(seat, (0, 0, 0)))
        one.key(there + .05, animation='misc.watch')
        eye = .75

        def look(t, up, side=0, dist=3.5):
            one.key(t, lookPitch=round(-math.degrees(math.atan2(up - eye, dist)), 1), lookYaw=round(side, 1))
        look(there, .8)
        aside = near(toward(seat, seats[late]), one.yaw) - one.yaw
        aside = max(-65, min(65, aside))
        look(F, .7), look(F + 2.2, .7), look(F + 2.5, 1.7), look(F + 2.75, 1.3)
        look(T + .5, 1.3)
        for n in range(1, 11):
            look(T + .5 + .11 * n, 1.3 + 2.25 * (1 - ((n - 5) / 5) ** 2))
        if k != late:
            one.key(A + .2 + .15 * k, animation='misc.clap').key(A + 2.2 + .15 * k, animation='misc.watch')
            look(A + 3.25, 1.3), look(A + 3.55, .8, aside), look(A + 4.4, .8, aside), look(A + 4.7, 1.3)
        else:
            one.key(A + 2.7, animation='misc.clap_once').key(A + 3.7, animation='misc.watch')
            look(A + 3.3, 1.3)
        look(X + 1.7, 1.3), look(X + 2.15, 0), look(X + 2.45, 0), look(X + 2.7, .7), look(L + 1.2, .7)
        if k != late:
            look(L + 1.5, .8, aside), look(END + .1, .8, aside)
        else:
            one.key(L + .7, animation='misc.clap_once').key(L + 1.7, animation='misc.watch')
        crowd.append(one)
    boss.key(L, lookYaw=0, lookPitch=0)
    boss.key(L + 1.1, lookYaw=0, lookPitch=0).key(L + 1.5, lookYaw=round(near(toward((0, 0, 0), seats[late]), 90) - 90, 1), lookPitch=-2)
    snow = []
    for k in range(5):
        snow += bits(rng, 5, (-1.1, .1, 0), F + 1.35 + .15 * k, ('f3f7f8', 'e2ebee', 'd3dfe4'), up=(.8, 2.2), wide=1.1)
    glass = bits(rng, 20, (-.69, .1, -.44), X + 2.15, ('6fae86', '8cc49d', '4d8a66', 'b4dcc0'), up=(.6, 2.4), wide=1.5, spread=.1, scale=(.03, .07), long=.5)
    claps = [(A + .2 + .15 * k + (8 + round(n * 5.6)) * TICK, .7, (.95, 1.0)[k]) for k in range(2) for n in range(5)]
    sounds = heard('bosun_seal', pipe=[(P + .5, 1.3, 1), (P + 1.1, 1.3, 1.33)], dig=[(F + t * TICK, .8, 1) for t in (27, 31, 35, 39)], toss=[(F + 2.15, .7, 1.1), (T + .5, .8, 1)], catch=[(F + 2.6, .8, 1), (T + 1.6, .8, 1)],
                   clap=claps + [(A + 3.15, 1, 1.1), (L + 1.15, 1, 1.1)], smash=[(X + 2.15, 1.2, 1)], whimper=[(W + .9, .7, 1)])
    floor = ground(-7, -4, 'iiiiiiiiiii', 'iiiiiiissii', 'iiiiisssssi', 'iiiisssssss', 'iiisssssssi', 'iiiissssssi', 'siiiissssii', 'ssiiiissssi', 'sssiiisssss', i='minecraft:packed_ice', s='minecraft:snow_block')
    things = [block('minecraft:barrel', 2, 0, 3), block('harbor_storm_lantern', 2, 1, 3), block('minecraft:barrel', 3, 0, 2), block('minecraft:spruce_fence_post', -1, 0, 4, 1, 2, 1), block('hanging_fishing_net', 0, 0, 4, 1, 2, 1),
              block('hanging_fishing_net', 1, 0, 4, 1, 2, 1), block('minecraft:spruce_fence_post', 2, 0, 4, 1, 2, 1), block('minecraft:snow_block', 3, 0, 4), block('minecraft:snow_block', -7, 0, 4)]
    write('bosun_seal', 25, dict(yaw=-8, pitch=27, zoom=1), floor + things, [boss, *crowd], snow + glass, sounds=sounds)


# ------------------------------------------------------------------------------------------------------ heavy weather
def storm():
    rng = random.Random(9)
    N, R, B, G = 2.5, 4.7, 7.7, 9.2                                                         # she sings, the deck rolls, the sea comes, she lies aground
    FOAM, WATER = 'e6eff1', 'a9c9d2'
    ship = Actor((-3.4, 0, .9), -90, mob='the_figurehead', animation='misc.idle')
    ship.go(.1, 1.9, (-1.7, 0, .7), (0, 0, 0), face=-90)
    for t, clip in ((N, 'attack.song'), (R, 'attack.roll'), (B, 'attack.breaker'), (G, 'misc.aground'), (G + 3.4, 'misc.idle')):
        ship.key(t, animation=clip)
    # one of them has no hold. In the game her left is where the deck goes first, and that is +z here
    a = Actor((6.4, 0, -.3), 90, player=True, skin='teal', item='minecraft:iron_sword')
    stood = a.go(.2, 1.6, (5.6, 0, -.25), (5, 0, 0), face=90)
    first, second = 9 * .27 + .15, 11 * .34 + .15
    a.stay(R + .4).key(R + .4, gait=False)
    for t0, long, far, sign in ((R + .4, .45, first, 1), (R + 1.65, .55, second, -1)):
        z = a.at[2]
        for k in range(1, 8):
            u = k / 7
            a.key(t0 + long * u + (.12 if k == 7 else 0), at=(5, 0, z + sign * far * (u if k < 7 else 1)), yaw=90)
    lean = ((R, 0, 0), (R + .4, 6, 0), (R + .6, -17, 6), (R + .9, -20, -4), (R + 1.05, 9, 3), (R + 1.3, 2, 0), (R + 1.62, -8, 0), (R + 1.85, 18, 7), (R + 2.15, 22, -4), (R + 2.35, -10, 4), (R + 2.7, 0, 0))
    for t, roll, pitch in lean:
        a.key(t, roll=roll, pitch=pitch)
    a.key(R + 2.5, gait=True)
    z = a.at[2]
    far = math.hypot(5, z)
    way = (5 / far, 0, z / far)
    heads = toward((0, 0, 0), (5, 0, z))
    a.turn(B + .1, B + .5, toward((5, 0, z), (0, 0, 0)))
    ship.turn(B, B + .45, heads)
    meets = B + .9 + (far - .9 - .9) / 11
    a.stay(meets).key(meets, hurt=True, gait=False, roll=0, pitch=0)
    for k in range(1, 8):
        a.key(meets + .05 * k, at=[a.at[i] + way[i] * (.48 if k < 7 else .3) for i in range(3)], yaw=a.yaw)
    a.key(meets + .15, pitch=-24, roll=8).key(meets + .35, pitch=-16, roll=-12).key(meets + .55, pitch=20, roll=5).key(meets + .75, pitch=24, roll=0).key(meets + 1.0, pitch=0, roll=0, gait=True)
    # and now it is their turn
    a.key(meets + .7, lookPitch=20).key(meets + .95, lookPitch=0)
    side = (way[2], 0, -way[0])
    hits = a.go(meets + 1.0, 5.6, [way[i] * 5 + side[i] * .5 for i in range(3)], [way[i] * 2.0 + side[i] * .3 for i in range(3)], face=heads + 180, soft=.25)
    blows = [hits - .05, hits + .6]
    for t in blows:
        a.key(t, swing=True)
        ship.key(t + .12, hurt=True)
    back = a.go(hits + 1.05, 2.4, [way[i] * 4.1 + side[i] * .7 for i in range(3)], face=heads + 180, back=True)
    # the other one holds on
    b = Actor((7.9, 0, 3.5), 90, player=True, skin='a07a35')
    takes = b.go(.3, 1.5, (7.2, 0, 3.3), (6.55, 0, 3.45), face=66)
    b.key(takes, lookPitch=0).key(N + .3, crouch=False).key(N + 1.9, crouch=True)
    b.key(R + .3, lookYaw=0).key(R + .7, lookYaw=-25).key(R + 1.7, lookYaw=-20).key(R + 2.2, lookYaw=0)
    wet = B + .9 + (6.55 * way[0] + 3.45 * way[2] - .9 - .9) / 11
    b.key(wet, hurt=True, pitch=0).key(wet + .12, pitch=-13).key(wet + .5, pitch=4).key(wet + .8, pitch=0)
    b.key(G + .9, crouch=True).key(G + 1.2, crouch=False, lookYaw=0).key(G + 1.8, lookYaw=0)
    # the sea
    sea = Actor((way[0] * .9, 0, way[2] * .9), heads, mob='breaker', hidden=True)
    sea.key(B + .9, at=(way[0] * .9, 0, way[2] * .9), hidden=False, animation='misc.rise', blend=0).key(B + 1.2, animation='misc.idle')
    sea.key(B + 1.8, at=(way[0] * 10.8, 0, way[2] * 10.8), animation='misc.run_out').key(B + 2.5, at=(way[0] * 11.1, 0, way[2] * 11.1), hidden=True)

    strips = []

    def ring(t, long, r0, r1, n, width=.24, color=FOAM):
        for k in range(n):
            p = [[[round(r * math.cos(2 * math.pi * (k + e) / n), 2), .1, round(r * math.sin(2 * math.pi * (k + e) / n), 2)] for e in (0, 1)] for r in (r0, r1)]
            strips.append({'from': p[0][0], 'to': p[0][1], 'width': width * .5, 'color': color + 'e0', 'start': round(t, 2), 'end': round(t + long + .35, 2), 'keys': [
                dict(t=round(t + long, 2), **{'from': p[1][0], 'to': p[1][1]}, width=width, color=color + 'd0'), dict(t=round(t + long + .35, 2), **{'from': p[1][0], 'to': p[1][1]}, width=width * .3, color=color + '00')]})
    for k, t in enumerate((4, 16, 28)):
        ring(N + t * TICK, .35, 3 * (k + .25), 3 * (k + 1), 12)
    for k in range(10):                                                                    # so far reaches the deck
        for end in (0, 1):
            w = 2 * math.pi * (k + .5 * end) / 10
            at = [[round(9 * math.cos(w + d), 2), .1, round(9 * math.sin(w + d), 2)] for d in (0, .22)]
            strips.append({'from': at[0], 'to': at[1], 'width': .02, 'color': FOAM + '00', 'start': R, 'end': R + 3, 'keys': [dict(t=round(R + .15 * j, 2), width=.24 if (j + end) % 2 else .06, color=FOAM + ('d0' if (j + end) % 2 else '40')) for j in range(1, 20)] + [dict(t=R + 3, width=.02, color=FOAM + '00')]})
    for t0, long, speed, sign in ((R + .25, .6, 5.4, 1), (R + 1.5, .7, 6.8, -1)):           # the water runs down across it
        for k in range(13):
            r, w = 8.4 * math.sqrt(rng.random()), rng.uniform(0, 2 * math.pi)
            x, z0 = r * math.cos(w), r * math.sin(w) - sign * 1.6
            start = t0 + rng.uniform(0, .25)
            long_ = rng.uniform(.7, 1.5)
            strips.append({'from': [round(x, 2), .04, round(z0, 2)], 'to': [round(x, 2), .04, round(z0 + sign * .1, 2)], 'flat': True, 'width': .08, 'color': rng.choice((FOAM, FOAM, WATER)) + 'f0', 'start': round(start, 2), 'end': round(start + long, 2), 'keys': [
                dict(t=round(start + .12, 2), **{'from': [round(x, 2), .04, round(z0 + sign * speed * .06, 2)], 'to': [round(x, 2), .04, round(z0 + sign * (speed * .12 + long_), 2)]}, width=.17),
                dict(t=round(start + long, 2), **{'from': [round(x, 2), .04, round(z0 + sign * speed * long, 2)], 'to': [round(x, 2), .04, round(z0 + sign * (speed * long + .3), 2)]}, width=.06, color=FOAM + '00')]})
    for s in (-1, 1):                                                                      # and this is where the sea will come
        for part in range(6):
            ends = [[round(way[i] * (1.2 + d) + side[i] * s * 2.4 + (.1 if i == 1 else 0), 2) for i in range(3)] for d in (1.68 * part, 1.68 * part + 1.25)]
            strips.append({'from': ends[0], 'to': ends[1], 'width': .02, 'color': FOAM + '00', 'start': B + .45, 'end': B + 1.7, 'keys': [dict(t=round(B + .45 + .1 * j, 2), width=.28 if (j + part) % 2 else .1, color=FOAM + ('d8' if (j + part) % 2 else '70')) for j in range(1, 10)] + [dict(t=B + 1.7, width=.02, color=FOAM + '00')]})
    drops = []
    for t, sign in ((R, -1), (R + 1.25, 1)):                                                 # over the rail on the side that rises
        for k in range(6):
            x = -5 + 2 * k
            drops += bits(rng, 2, (x, .2, sign * math.sqrt(81 - x * x) * .97), t, (FOAM, WATER), up=(1.5, 3), wide=.7, spread=.4, scale=(.08, .16), long=.7)
    drops += bits(rng, 9, (a.head['at'][0] - 1.4, .5, z), meets, (FOAM, WATER), up=(1.5, 3.2), wide=2, spread=.5, scale=(.06, .13), long=.7)
    drops += bits(rng, 7, (6.4, .5, 3.3), wet, (FOAM, WATER), up=(1.2, 2.8), wide=1.6, spread=.4, scale=(.06, .12), long=.6)
    for t in (5, 29, 44):
        drops += bits(rng, 5, (.2, .1, .5), G + t * TICK, ('9db9dc', '86a5cd', 'c3d6ea'), up=(.8, 2.2), wide=1.3, spread=.4, scale=(.05, .1))
    sounds = heard('the_figurehead', song=[(N + .2, 1, 1), (N + .8, 1, 1.189), (N + 1.4, 1, 1.498)], heel=[(R, 1, 1), (R + 1.25, 1, .85), (B + .1, 1, .7)], wave=[(B + .9, 1, 1), (B + 1.8, 1, 1.3)], wash=[(meets, 1, 1), (wet, 1, 1)],
                   aground=[(G + .25, 1, 1), (G + 1.45, 1, 1.2), (G + 2.2, 1, 1.2)], glide=[(.5, .5, 1), (1.2, .5, .95), (1.9, .5, 1.05)], hurt=[(t + .1, 1, 1) for t in blows])
    ice, snow = 'minecraft:packed_ice', 'minecraft:snow_block'
    floor = [block(ice, -10, -1, -10, 15, 1, 20), block(snow, 5, -1, 4, 8, 1, 6), block(ice, 5, -1, -10, 8, 1, 14)]
    log, plank = 'minecraft:spruce_log', 'minecraft:spruce_planks'                          # what is left of her ship
    things = [block('minecraft:spruce_fence_post', 6, 0, 4, 1, 2, 1), block('hanging_fishing_net', 7, 0, 4, 1, 2, 1), block('hanging_fishing_net', 8, 0, 4, 1, 2, 1), block('minecraft:spruce_fence_post', 9, 0, 4, 1, 2, 1), block('minecraft:barrel', 10, 0, 5),
              block('harbor_storm_lantern', 10, 1, 5), *(block(log, -7, 0, z, 1, h, 1) for z, h in ((-1, 2), (1, 4), (3, 3), (5, 4))), *(block(plank, -7, 0, z, 1, h, 1) for z, h in ((0, 1), (2, 2), (4, 2))),
              block(snow, -6, 0, 5, 1, 1, 2), block(snow, -5, 0, 6, 2, 1, 2), block(snow, -4, 1, 7), block('minecraft:barrel', -2, 0, 6), block('harbor_storm_lantern', -2, 1, 6)]
    write('the_figurehead', round(back + 1, 1), dict(yaw=-50, pitch=20, zoom=1), floor + things, [ship, a, b, sea], drops, strips, sounds)
    print('figurehead: stood', round(stood, 2), 'meets', round(meets, 2), 'wet', round(wet, 2), 'hits', round(hits, 2), 'back', round(back, 2), 'way', [round(v, 2) for v in way])


# ------------------------------------------------------------------------------------------------------ the worm
def worm():
    rng = random.Random(5)
    yaw = 30
    right = across(yaw)
    it = Actor((-.75, 0, 2.3), 0, mob='bookworm', animation='misc.idle')
    there = it.go(.3, 1.69, (-.8, 0, 1.2), (-.2, 0, .45), (.7, 0, .3), (1.7, 0, .5), face=-90)
    B = round(there, 1) + .1
    T, E, P, H, R, I = (round(B + d, 2) for d in (2.4, 4.8, 8.4, 11.0, 14.2, 17.2))
    for t, clip in ((B, 'browse'), (T, 'take'), (E, 'eat'), (P, 'put_back'), (H, 'hiccup'), (R, 'read'), (I, 'idle')):
        it.key(t, animation='misc.' + clip)
    END = I + 2.3
    mouth = (2.65, .25, .5)
    middle = (mouth[0], mouth[1] + 1.1 + .18, mouth[2])
    size, float_ = .36 / 9, R + 2.5
    strips = []
    for k, (ch, born) in enumerate(zip('TEA', (H + .55, H + 1.45, H + 2.45))):
        at = (k - 1) * 6 * size

        def way(t, k=k, at=at, born=born):
            n = (t - born) / TICK
            u = min(1, n / 22)
            u = u * u * (3 - 2 * u)
            x, y, big, seen = at * u + .12 * math.sin(n * .18 + k) * (1 - u), -1.05 * (1 - u) + .03 * math.sin(n * .12 + k * 1.7), .4 + .6 * u, 1
            if t > float_:
                f = (t - float_) / TICK
                y += .012 * f + .0002 * f * f
                x += .12 * math.sin(f * .07 + 2 * k) + (k - 1) * .006 * f
                seen = max(0, 1 - f / 90)
            return x, y, big, seen
        strips += letter(ch, middle, size, right, 'e9ddb8', born, END + .2, way)
    crumbs = []
    bites = [t for t in range(7, 62) if (t - 7) * 10 % 76 < 10]
    for t in bites:
        crumbs += bits(rng, 5, (2.55, .3, .5), E + t * TICK, ('ece5cf', 'dcd1b2', 'f4efdf'), up=(.5, 1.5), wide=.7, spread=.1, scale=(.03, .055), long=.5)
    sounds = heard('bookworm', hum=[(B + .8, .5, .95), (B + 1.5, .5, 1.05), (R + 2.35, .6, 1.2)], adjust=[(B + 2.0, .5, 1), (R + .55, .5, 1.1)], pull=[(T + .65, .9, 1)], put=[(T + 1.5, .6, .7), (P + 1.4, .9, 1)],
                   open=[(T + 1.8, .9, 1), (P + .3, .7, .8)], bite=[(E + t * TICK, .7, rng.uniform(.9, 1.1)) for t in bites], hiccup=[(H + .55, .7, 1.07), (H + 1.45, .9, .99), (H + 2.45, 1, .91)],
                   letter=[(H + .55, .7, 1), (H + 1.45, .7, 1.2), (H + 2.45, .7, 1.4)])
    blocks = [block('snow_dusted_flagstone', -2, -1, -1, 6, 1, 5), block('frosted_bookshelf', 3, 0, 0, 1, 2, 3), block('frosted_bookshelf', 3, 2, 1, 1, 1, 2), block('mossy_archive_bookshelf', 0, 0, 1, 1, 1, 2), block('stacked_tomes_3', 0, 1, 2),
              block('archive_brass_lantern', 3, 2, 0), block('stacked_tomes_4', 2, 0, 2), block('frosted_bookshelf', -2, 0, 3, 5, 2, 1)]
    write('bookworm', round(END, 1), dict(yaw=yaw, pitch=22, zoom=1), blocks, [it], crumbs, strips, sounds)
    print('bookworm: there', round(there, 2), 'acts', B, T, E, P, H, R, I, 'end', END)


# ------------------------------------------------------------------------------------------------------ the one who waits for his books
def clerk():
    rng = random.Random(12)
    yaw = 24
    right = across(yaw)
    W, K, S = 1.8, 3.8, 6.4                                                                 # he writes, he waits, he stamps
    DUE, INK = 'e9ae52', '1b1a22'
    he = Actor((3.4, 0, 1.1), 90, mob='the_overdue', animation='misc.idle')
    he.go(.1, 1.9, (2.6, 0, .5), (1.6, 0, 0), face=90)
    he.key(W, animation='attack.write').key(K, animation='attack.kneel').key(S, animation='attack.stamp').key(S + 1.2, animation='misc.idle')
    a, b = Actor((-3.9, 0, -1.7), -90, player=True, skin='teal'), Actor((-4.2, 0, 1.0), -90, player=True, skin='a07a35')
    a.go(.0, 1.7, (-3.0, 0, -1.55), (-2.0, 0, -1.2), face=toward((-2.0, 0, -1.2), (1.6, 0, 0)))
    b.go(.2, 1.7, (-3.4, 0, 1.2), (-2.4, 0, 1.3), face=toward((-2.4, 0, 1.3), (1.6, 0, 0)))
    for one, d in ((a, 0), (b, .15)):
        one.key(W + .5 + d, lookPitch=0).key(W + .9 + d, lookPitch=-24).key(K + .3 + d, lookPitch=-24)
    a.key(K + .3, crouch=False).key(K + .45, crouch=True, lookPitch=-10).key(K + 2.3, crouch=True).key(K + 2.45, crouch=False)
    b.key(K + .9, lookPitch=-24, lookYaw=0).key(K + 1.2, lookPitch=6, lookYaw=52).key(K + 1.8, lookPitch=6, lookYaw=52).key(K + 2.1, lookPitch=-18, lookYaw=0).key(S + .3, lookPitch=-10)
    fined = S + .45
    b.key(fined, hurt=True, pitch=0, roll=0).key(fined + .12, pitch=-14, roll=6).key(fined + .4, pitch=9, roll=-3).key(fined + .75, pitch=0, roll=0, lookPitch=25).key(fined + 1.3, lookPitch=25).key(fined + 1.6, lookPitch=0)
    # he sets out toward them. Then he sees what one of them has in the hand
    M = S + 1.3
    held = M + .55
    stops = he.go(M, 1.9, (1.2, 0, -.02), (.65, 0, -.1), face=88, soft=.25)
    a.key(M + .1, lookPitch=20).key(held, item='frostbound:stacked_tomes', lookPitch=16).key(held + .35, lookPitch=0)
    hopes = max(stops, held + .15) + .05
    he.key(hopes, animation='misc.hopes')
    spot = (-1.25, 0, -.55)
    he.turn(hopes, hopes + .45, toward((.65, 0, -.1), spot))
    came = a.go(hopes + .55, 1.7, (-1.75, 0, -.95), spot, face=toward(spot, (.65, 0, -.1)))
    G1 = round(came + .35, 2)
    a.key(G1 - .08, swing=True).key(G1 + .06, item=None)
    he.key(G1, animation='misc.returned')
    # he counts them. The other one has got it now, too
    home = (-2.5, 0, -1.45)
    a.key(G1 + 2.0, lookPitch=0)
    left = a.go(G1 + 1.5, 1.6, (-1.8, 0, -1.2), home, face=toward(home, (.65, 0, -.1)), back=True)
    b.key(G1 + .6, lookPitch=0, item=None).key(G1 + .9, lookPitch=20, item='frostbound:stacked_tomes').key(G1 + 1.3, lookPitch=0)
    spot_b = (-1.2, 0, .55)
    cameb = b.go(G1 + 1.5, 1.6, (-1.9, 0, 1.0), spot_b, face=toward(spot_b, (.65, 0, -.1)))
    G2 = round(max(cameb + .2, G1 + 3.1), 2)
    b.key(G2 - .08, swing=True).key(G2 + .06, item=None)
    he.key(G1 + 3.0, animation='misc.idle')
    he.key(G2, animation='misc.returned')
    he.turn(G2, G2 + .5, toward((.65, 0, -.1), spot_b))
    a.key(G2 + .5, item=None, lookPitch=0).key(G2 + .8, item='frostbound:stacked_tomes', lookPitch=18).key(G2 + 1.2, lookPitch=0)
    b.go(G2 + 1.4, 1.6, (-1.8, 0, 1.0), (-2.6, 0, 1.3), face=toward((-2.6, 0, 1.3), (.65, 0, -.1)), back=True)
    camea = a.go(G2 + 1.6, 1.6, (-1.9, 0, -1.1), spot, face=toward(spot, (.65, 0, -.1)))
    G3 = round(max(camea + .2, G2 + 3.1), 2)
    a.key(G3 - .08, swing=True).key(G3 + .06, item=None)
    he.key(G2 + 3.0, animation='misc.idle').key(G3, animation='misc.closed')
    he.turn(G3, G3 + .5, toward((.65, 0, -.1), spot))
    gone = G3 + 4.4
    he.head['end'] = round(gone, 2)
    a.go(G3 + 2.1, 1.3, (-1.6, 0, -.8), (-1.9, 0, -.95), face=toward((-1.9, 0, -.95), (.65, 0, -.1)), back=True)
    for one, d in ((a, 0), (b, .2)):
        one.key(G3 + 3.3 + d, lookPitch=0, lookYaw=0).key(G3 + 3.9 + d, lookPitch=22, lookYaw=0).key(gone + .4 + d, lookPitch=22, lookYaw=0)
    a.key(gone + .8, lookYaw=-60, lookPitch=0)
    b.key(gone + 1.0, lookYaw=60, lookPitch=0)
    END = round(gone + 1.7, 1)

    # what he writes
    size, mid = 1 / 9, (1.6, 2.75 + .5, 0)
    strips = []
    fades = S + .45
    for k, ch in enumerate('KNEEL'):
        born = W + .05 * math.ceil(12 + 24 * k / 5 + .5)

        def way(t, k=k, born=born):
            u = min(1, (t - born) / .25)
            u = u * u * (3 - 2 * u)
            return (k - 2) * 6 * size, 0, 1.35 - .35 * u, (.35 + .65 * u) * (1 - max(0, min(1, (t - fades) / .6)))
        strips += letter(ch, mid, size, right, DUE, born, fades + .6, way)
    half = 14.5 * size
    bar = lambda u: {e: [round(mid[0] + s * half * u * right[0], 3), round(mid[1] - 5 * size, 3), round(mid[2] + s * half * u * right[2], 3)] for e, s in (('from', -1), ('to', 1))}
    strips.append({**bar(1), 'width': round(size, 3), 'color': DUE + 'e6', 'start': K, 'end': K + 2.55, 'keys': [dict(t=round(K + 2.55, 2), **bar(.01))]})
    # it goes from the stamp to whoever has to pay
    stamp, chest = (1.05, 1.15, 0), (-2.4, .95, 1.3)
    for k in range(9):
        p0, p1 = ([round(stamp[i] + (chest[i] - stamp[i]) * u, 2) for i in range(3)] for u in (k / 9 + .02, k / 9 + .07))
        strips.append({'from': p0, 'to': p1, 'width': .1, 'color': INK + 'ff', 'start': round(fined + .008 * k, 2), 'end': round(fined + .5, 2), 'keys': [dict(t=round(fined + .2, 2), width=.13), dict(t=round(fined + .5, 2), width=.03, color=INK + '00')]})
    drops = bits(rng, 8, (-2.4, 1.2, 1.3), fined, (INK, '2b2a35'), up=(.2, 1.4), wide=.8, spread=.2, scale=(.05, .1), long=.7)
    drops += bits(rng, 5, (-2.0, 2.0, -1.2), K + .6, ('f0b04a', 'f7cf7d'), up=(.1, .5), wide=.4, spread=.3, scale=(.04, .07), long=.7, gravity=0)
    for k in range(8):
        drops += bits(rng, 2 + k // 4, (.65, .8, -.1), G3 + 3.3 + .13 * k, ('f3f7f8', 'dfe9ec'), up=(.2, .9), wide=.6, spread=.45, scale=(.04, .08), long=.8, gravity=1)
    drops += bits(rng, 28, (.65, .7, -.1), gone - .02, ('f3f7f8', 'dfe9ec', 'cfdde2'), up=(.4, 2.2), wide=1.3, spread=.5, scale=(.05, .12), long=1.1, gravity=2.5)
    paper = [Actor(at, 0, item=what, scale=.45, start=round(gone, 2)) for what, at in (('minecraft:paper', (.35, .12, -.3)), ('minecraft:ink_sac', (.95, .12, .1)))]
    for k, one in enumerate(paper):
        for n in range(24):
            t = gone + .1 * n
            one.key(t, at=(one.head['at'][0], .16 + .05 * math.sin(2.2 * .1 * n + k) + (max(0, .5 - 2.6 * (.1 * n - .22) ** 2 * 4) if n < 5 else 0), one.head['at'][2]), yaw=115 * .1 * n + 60 * k)
    thuds = [G3 + round(20 * (2.5 + .13 * (6 - k) + .022 * k)) * TICK for k in range(7)]
    sounds = heard('the_overdue', dip=[(W + .15, .8, 1)], scratch=[(W + t * TICK, .8, rng.uniform(.9, 1.2)) for t in range(14, 37, 4)], kneel=[(K + t * TICK, 1, p) for t, p in ((0, 1.2), (4, .9), (8, .6), (26, 1.2), (30, .9), (34, .6))],
                   obeyed=[(K + .6, .7, 1)], tick=[(K + t * TICK, .7, .8 + (t - 32) * .02) for t in (32, 37, 42, 47)], stamp=[(S + .45, 1, 1), (G1 + 1.25, .5, 1.2), (G2 + 1.25, .5, 1.2), (G3 + .75, .6, .8)], fined=[(fined, 1, 1)],
                   hopes=[(hopes, .8, 1)], returned=[(G1, 1, 1), (G2, 1, 1), (G3, 1, 1)], closed=[(G3 + 1.8, 1, 1)], thud=[(G1 + 2.35, .5, 1.2), (G2 + 2.35, .5, 1.2)] + [(t, .7, .8 + .07 * k) for k, t in enumerate(thuds)])
    blocks = [block('snow_dusted_flagstone', -5, -1, -3, 10, 1, 6), block('frosted_bookshelf', 1, 0, 2, 3, 1, 1), block('mossy_archive_bookshelf', 3, 1, 2), block('frosted_bookshelf', -5, 0, 2, 3, 2, 1), block('mossy_archive_bookshelf', -5, 2, 2), block('stacked_tomes_4', 0, 0, 2), block('stacked_tomes_3', -2, 0, 2),
              block('stacked_tomes_2', 1, 1, 2), block('stacked_tomes_2', 4, 0, 1), block('frosted_bookshelf', 4, 0, 2), block('archive_brass_lantern', -4, 2, 2), block('archive_brass_lantern', 4, 1, 2)]
    write('the_overdue', END, dict(yaw=yaw, pitch=14, zoom=1.08), blocks, [he, a, b, *paper], drops, strips, sounds)
    print('overdue: hopes', round(hopes, 2), 'gifts', G1, G2, G3, 'gone', round(gone, 2), 'end', END, 'strips', len(strips))


if __name__ == '__main__':
    for name, make in dict(bosun_seal=seals, the_figurehead=storm, bookworm=worm, the_overdue=clerk).items():
        if len(sys.argv) < 2 or name in sys.argv[1:]:
            make()
