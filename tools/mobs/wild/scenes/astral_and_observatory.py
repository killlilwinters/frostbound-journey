"""The scenes of the Comet Fox, the Starless, the Stargazing Marmots and the Orrery, for Moblab.

    python tools/mobs/wild/scenes/astral_and_observatory.py [comet_fox ...]

They are calculated and not written by hand: what is thrown, dragged and drawn here goes by the same numbers as in CometFox, Constellation, StargazingMarmot and TheOrrery. Whoever changes a time there changes it here too.
"""
import json
import math
import pathlib
import random
import sys

HERE = pathlib.Path(__file__).resolve().parent
TICK = .05
SNOWS = {'indigo': ('6f70b4', '55579c', '8d90c8'), 'white': ('f4f8fb', 'dfe8ef', 'cfdbe6')}
STAR = 'frostbound:entity/falling_star'


def r3(v): return [round(float(x), 3) for x in v] if isinstance(v, (list, tuple)) else round(float(v), 3)
def toward(a, b): return math.degrees(math.atan2(-(b[0] - a[0]), -(b[2] - a[2])))
def wrap(a): return (a + 180) % 360 - 180
def lerp(a, b, t): return [p + (q - p) * t for p, q in zip(a, b)]
def far(a, b): return math.hypot(a[0] - b[0], a[2] - b[2])


class Film:
    def __init__(self, name, **top):
        self.name, self.d, self.rng = name, dict(top), random.Random(name)
        for k in ('blocks', 'actors', 'particles', 'strips', 'sounds'): self.d[k] = []

    def block(self, name, at, size=None, solid=False):
        b = {'block': name, 'at': at, 'solid': solid}
        if size: b['size'] = size
        self.d['blocks'].append(b)

    def ground(self, name, x0, x1, z0, z1):
        for x in range(x0, x1, 16):
            for z in range(z0, z1, 16): self.block(name, [x, -1, z], [min(16, x1 - x), 1, min(16, z1 - z)])

    def actor(self, keys, **a):
        keys = [k for _, k in sorted(enumerate(keys), key=lambda e: (e[1]['t'], e[0]))]
        self.d['actors'].append({**a, 'keys': [{k: r3(v) if k in ('t', 'at', 'yaw', 'walk_to') else v for k, v in key.items()} for key in keys]})
        return len(self.d['actors']) - 1

    def sound(self, t, what, volume=1, pitch=1): self.d['sounds'].append({'t': r3(t), 'sound': 'frostbound:entity.' + what if ':' not in what else what, 'volume': volume, 'pitch': pitch})

    def puff(self, t, at, count, colors, up=2.0, out=1.0, wide=.2, last=.6, scale=.09, gravity=9):
        """Snow that is thrown up. The camera has room for 64 bits of it in one film."""
        for _ in range(count):
            a, w = self.rng.uniform(0, 2 * math.pi), self.rng.uniform(.4, 1)
            self.d['particles'].append({'start': r3(t + self.rng.uniform(0, .06)), 'end': r3(t + last * self.rng.uniform(.7, 1.1)), 'at': r3([at[0] + math.cos(a) * wide * w, at[1] + .05, at[2] + math.sin(a) * wide * w]),
                                        'velocity': r3([math.cos(a) * out * w, up * self.rng.uniform(.6, 1.1), math.sin(a) * out * w]), 'gravity': gravity, 'color': self.rng.choice(colors), 'scale': r3(scale * self.rng.uniform(.7, 1.2))})

    def ring(self, start, end, middle, radius, count, color='e4edf4'):
        """Blows.ring: the place is marked."""
        for k in range(count):
            a, b = 2 * math.pi * k / count, 2 * math.pi * (k + .32) / count
            p, q = ([middle[0] + math.cos(c) * radius, middle[1] + .01, middle[2] + math.sin(c) * radius] for c in (a, b))
            late = .25 * k / count
            self.d['strips'].append({'start': r3(start + late), 'end': r3(end + .3), 'flat': True, 'width': .07, 'color': color + '00', 'from': r3(p), 'to': r3(q),
                                     'keys': [{'t': r3(start + late + .2), 'color': color + 'd0'}, {'t': r3(end), 'color': color + 'd0'}, {'t': r3(end + .3), 'color': color + '00'}]})

    def light(self, keys, start, end):
        """A star, turned toward whoever looks. keys: (time, place, half its size)"""
        def square(at, s): return {'from': r3([at[0], at[1] - s, at[2]]), 'to': r3([at[0], at[1] + s, at[2]]), 'width': r3(2 * s)}
        self.d['strips'].append({'start': r3(start), 'end': r3(end), 'texture': STAR, 'color': 'ffffffff', **square(*keys[0][1:]), 'keys': [{'t': r3(t), **square(at, s)} for t, at, s in keys]})

    def save(self):
        self.d['duration'] = r3(self.d['duration'])
        self.d['sounds'].sort(key=lambda s: s['t'])
        assert len(self.d['particles']) <= 64 and len(self.d['strips']) <= 96 and len(self.d['sounds']) <= 64, (self.name, len(self.d['particles']), len(self.d['strips']), len(self.d['sounds']))
        (HERE / (self.name + '.json')).write_text(json.dumps(self.d, indent=1) + '\n', encoding='utf-8', newline='\n')
        print(self.name, self.d['duration'], 's,', len(self.d['particles']), 'bits of snow,', len(self.d['strips']), 'strips')


# ------------------------------------------------------------------------------------------------------ the fox
def comet_fox():
    f = Film('comet_fox', night=True, camera={'yaw': -20, 'pitch': 13, 'zoom': 1.1})
    snow = SNOWS['indigo']
    f.ground('frostbound:indigo_snow_block', -11, 13, -7, 9)
    f.block('frostbound:runic_deepslate', [-3, 0, 0], [1, 2, 1], solid=True)
    f.block('frostbound:runic_deepslate', [-6, 0, 5], [1, 3, 1], solid=True)
    f.block('frostbound:runic_deepslate', [5, 0, 6], [1, 2, 1], solid=True)
    for x, z in ((-5, 3), (2, 5), (7, 2), (-1, 6), (-8, -3), (6, -4)): f.block('frostbound:frosted_fern', [x, 0, z])

    fox, star, who = [-5.4, 0, .25], [3.3, 0, .3], [-.3, 0, 3.1]
    see = .8                                                                               # misc.glimpse
    down = see + 54 * TICK
    creep = [star[0] - 3, 0, star[2]]
    stalk = see + 3.0 + 2.05                                                               # so long it takes to get there and to look where it has to
    wiggle = stalk + 2.2
    jump = wiggle + 1.4
    stuck = jump + .7
    out = stuck + 3.6
    proud = out + 1.3
    bring = proud + 3.0
    back = lerp(who, star, 1.8 / far(who, star))
    lay = bring + far(star, back) / 3.4 + .55
    given = lay + .7
    take = given + 1.35
    f.d['duration'] = take + 2.2
    f.d['shots'] = [{'from': 0, 'to': see + 3.0, 'zoom': .56, 'pitch': 5, 'crop': [.24, 0, .7, .7]}, {'from': see + 3.0, 'to': stalk, 'zoom': 1.12}, {'from': stalk, 'to': stuck + .9, 'zoom': 1.2, 'crop': [.05, .02, 1, 1]},
                    {'from': stuck + .9, 'to': bring, 'zoom': 1.04, 'crop': [.03, 0, 1, 1]}, {'from': bring, 'to': f.d['duration'], 'yaw': 37, 'zoom': 1.1, 'crop': [-.05, 0, 1, 1]}]

    keys = [dict(t=0, animation='misc.idle', yaw=-150), dict(t=see, animation='misc.glimpse', yaw=-150), dict(t=see + .2, yaw=-150), dict(t=see + .55, yaw=-104), dict(t=see + .9, yaw=-90),
            dict(t=see + 3.0, walk_to=creep, speed=3.6, then=dict(animation='misc.idle')), dict(t=stalk - .3, yaw=-90), dict(t=stalk, animation='misc.stalk', yaw=-90)]
    x = creep[0]
    for a, b in ((6, 20), (29, 37)):
        keys.append(dict(t=stalk + a * TICK, at=[x, 0, star[2]]))
        x = min(star[0] - 2.2, x + .04 * (b - a))
        keys.append(dict(t=stalk + b * TICK, at=[x, 0, star[2]]))
    keys += [dict(t=wiggle, animation='misc.wiggle'), dict(t=jump, animation='misc.pounce', at=[x, 0, star[2]]), dict(t=jump + .1, at=[x, 0, star[2]])]
    for g in range(2, 13):
        u = (g - 1) / 11
        keys.append(dict(t=jump + .05 + g * TICK, at=[x + (star[0] - x) * u, 1.1 * 4 * u * (1 - u), star[2]]))
    keys += [dict(t=stuck, animation='misc.stuck'), dict(t=out, animation='misc.out'), dict(t=proud, animation='misc.proud', yaw=-90), dict(t=bring, animation='misc.carry', walk_to=back, speed=3.4, then=dict(animation='misc.carry')),
             dict(t=lay - .2, yaw=toward(back, who)), dict(t=lay, animation='misc.lay', yaw=toward(back, who)), dict(t=lay + 1.8, animation='misc.idle')]
    f.actor(keys, mob='comet_fox', at=fox, yaw=-150)

    # whoever has been watching: up to the star, down with it, and then after the fox
    face = toward(who, [0, 0, 0])

    def look(t, at, pitch=6, **more): return dict(t=t, lookYaw=round(max(-70, min(70, wrap(toward(who, at) - face))), 1), lookPitch=pitch, **more)
    near = [who[0] + .55, 0, who[2] - .55]
    keys = [dict(t=0, yaw=face, walk_to=who, speed=1.5, lookPitch=4, then=dict(yaw=face)), look(1.0, fox, 10), look(see + .35, fox, 10), look(see + .8, [30, 0, .3], -40), look(see + 1.9, [30, 0, .3], -34), look(down - .3, [14, 0, .3], -16), look(down, star, 12), look(see + 3.0, star, 12),
            look(see + 3.4, fox, 12), look(stalk - .6, creep, 12), look(jump, [x, 0, .3], 12), look(jump + .35, star, -4), look(stuck, star, 14), look(stuck + 1.0, star, 14)]
    who = near
    keys += [dict(t=stuck + 1.0, walk_to=near, speed=1.4, then=dict(yaw=toward(near, star))), dict(t=stuck + 1.9, yaw=toward(near, star), lookYaw=0, lookPitch=16), dict(t=stuck + 2.0, crouch=True, lookPitch=2)]
    face = toward(near, star)
    keys += [look(out + .2, star, 2), dict(t=out + .25, crouch=False), look(out + .4, star, -6), look(proud, star, 10), look(bring, star, 12), look(lay - .5, back, 22), dict(t=lay - .1, yaw=toward(near, back), lookYaw=0, lookPitch=30)]
    face = toward(near, back)
    keys += [look(given, back, 40), dict(t=take - .5, crouch=True, lookPitch=36), dict(t=take, item='frostbound:star_crumb', swing=True), dict(t=take + .5, crouch=False, lookPitch=30), look(take + .8, back, 26), look(take + 1.2, back, 34), look(take + 1.7, back, 22)]
    f.actor(keys, player=True, at=[-1.5, 0, 4.6], yaw=face, skin='orange')

    nose = [back[0] - math.sin(math.radians(toward(back, near))) * .6, .2, back[2] - math.cos(math.radians(toward(back, near))) * .6]
    f.actor([dict(t=given + .4, at=[nose[0], .32, nose[2]], yaw=30), dict(t=take - .1, at=[nose[0], .24, nose[2]], yaw=80), dict(t=take, at=[near[0], .8, near[2]], yaw=100)], item='frostbound:star_crumb', at=nose, start=r3(given), end=r3(take), scale=.42)

    # the star, as AstralLooks draws it: a point of light, and behind it a tail that burns out when it is down
    sky = [34, 44, 1.5]
    def way(u): return [star[0] + sky[0] * (1 - u), .12 + sky[1] * (1 - u), star[2] + sky[2] * (1 - u)]
    f.light([(see, way(0), .42), (down, way(1), .3)] + [(down + .4 * k, way(1), .3 if k % 2 else .24) for k in range(1, int((stuck - down) / .4) + 1)], see, stuck)
    for k in range(7):
        a, b = k / 7 * .34, (k + 1) / 7 * .34
        shade = lambda q: 'f3e9c6%02x' % int(150 * q * q)                                  # noqa: E731
        f.d['strips'].append({'start': r3(see), 'end': r3(down + .6), 'width': r3(.2 * (1 - k / 7.5)), 'color': shade(1 - k / 7), 'from': r3(way(-a)), 'to': r3(way(-b)),
                              'keys': [{'t': r3(down), 'from': r3(way(1 - a)), 'to': r3(way(1 - b))}, {'t': r3(down + .6), 'color': 'f3e9c600', 'width': .01}]})
    f.puff(down, star, 6, snow, 1.6, .8, .12)
    f.puff(stuck, star, 14, snow, 2.8, 1.5, .3)
    for k, g in enumerate((16, 20, 24, 28, 44, 48, 52, 56)): f.puff(stuck + g * TICK, star, 2, snow, 2.4, 1.1, .3)
    f.puff(out + .25, star, 16, snow, 3.4, 1.7, .3, .75)
    f.puff(proud + .75, [star[0] + .3, .8, star[2]], 6, snow, 1.0, 1.4, .25, .5)

    f.sound(see, 'comet_fox.star', .9)
    f.sound(down, 'comet_fox.land')
    for g in (9, 13, 17, 29, 33): f.sound(stalk + g * TICK, 'minecraft:block.snow.step', .12, 1.3)
    f.sound(jump + .1, 'comet_fox.leap', .8)
    f.sound(stuck - .1, 'comet_fox.dive')
    for g in (16, 20, 24, 28, 44, 48, 52, 56): f.sound(stuck + g * TICK, 'comet_fox.dig', .5, .9 + .3 * f.rng.random())
    f.sound(out + .25, 'comet_fox.dive', .9, 1.3)
    f.sound(given, 'comet_fox.land', .5, 1.4)
    f.sound(take, 'minecraft:entity.item.pickup', .3, 1.5)
    f.save()


# ------------------------------------------------------------------------------------------------ the starless
def the_starless():
    f = Film('the_starless', night=True, camera={'yaw': -24, 'pitch': 21, 'zoom': 1.12})
    f.ground('frostbound:indigo_snow_block', -11, 11, -7, 9)
    f.block('frostbound:runic_deepslate', [-3, 0, 6], [1, 3, 1])
    f.block('frostbound:runic_deepslate', [4, 0, 5], [1, 2, 1])
    for x, z in ((-7, 3), (0, 6), (7, 3), (-6, -4), (6, -4)): f.block('frostbound:frosted_fern', [x, 0, z])

    it = [-5.7, 0, .5]
    plot = 1.6
    throw, join = plot + 23 * TICK, plot + 1.8
    shut_from = join + 3.5
    shut = shut_from + 4 * TICK
    frozen = 60 * TICK
    n = 5
    big = 4 / (2 * math.sin(math.pi / n))
    spots = [[big * math.cos(-math.pi / n + 2 * math.pi * k / n), 1.15, big * math.sin(-math.pi / n + 2 * math.pi * k / n)] for k in range(n)]

    yaw = toward(it, [0, 0, 0])
    front = [-math.sin(math.radians(yaw)), -math.cos(math.radians(yaw))]
    left = [-front[1], front[0]]
    hand = [it[0] + front[0] * .4 + left[0] * .27, 2.7, it[2] + front[1] * .4 + left[1] * .27]

    walks = shut_from + 1.2
    stab_at = [-1.75, 0, .1]
    there = walks + far(it, stab_at) / 2.5
    f.actor([dict(t=0, animation='misc.idle', yaw=yaw + 35), dict(t=.7, yaw=yaw + 35), dict(t=1.5, yaw=yaw), dict(t=plot, animation='misc.plot', yaw=yaw), dict(t=join, animation='misc.join'), dict(t=shut_from, animation='misc.close'),
             dict(t=walks, animation='misc.idle', walk_to=stab_at, speed=2.5, then=dict(animation='misc.idle')), dict(t=there + .1, animation='attack.stab', yaw=toward(stab_at, [0, 0, 0])), dict(t=there + .9, animation='misc.idle'),
             dict(t=there + 1.6, yaw=toward(stab_at, [6, 0, 1])), dict(t=there + 2.4, yaw=toward(stab_at, [6, 0, 1]))], mob='the_starless', at=it, yaw=yaw + 35)

    for k, spot in enumerate(spots):
        nxt = spots[(k + 1) % n]
        begins = join + (2 + 13 * k) * TICK
        keys = []
        for age in range(1, 11):
            u = 1 - (1 - age / 10) ** 2
            p = lerp(hand, spot, u)
            keys.append(dict(t=throw + (age - 1) * TICK, at=[p[0], p[1] - .375 + math.sin(u * math.pi) * 1.2, p[2]]))
        keys += [dict(t=begins, animation='misc.join', blend=0), dict(t=begins + 12 * TICK, animation='misc.joined', blend=0), dict(t=shut, animation='misc.shut', blend=0)]
        f.actor(keys, mob='chart_star', name='star %d' % (k + 1), at=r3([hand[0], hand[1] - .375, hand[2]]), yaw=r3(toward(spot, nxt)), start=r3(throw), end=r3(shut + .7), animation='misc.idle')
        f.sound(begins, 'the_starless.join', 1, round(.7 + .12 * k, 2))

    # somebody on their way home. They run the wrong way first, then the right way too late
    runs = join + .15
    hit = runs + .75
    second = join + (2 + 13 * 4) * TICK + .5
    wall = spots[0][0] - .32
    keys = [dict(t=0, walk_to=[0, 0, 0], speed=2.3, lookPitch=6, then=dict(yaw=72)), dict(t=plot - .1, yaw=72, lookPitch=4), dict(t=plot + .35, yaw=80, lookYaw=8, lookPitch=-8), dict(t=throw, lookYaw=8, lookPitch=-20), dict(t=throw + .3, lookYaw=34, lookPitch=-22),
            dict(t=throw + .55, lookYaw=-40, lookPitch=-10, crouch=False), dict(t=runs - .05, lookYaw=0, lookPitch=2, yaw=0), dict(t=runs, walk_to=[wall, 0, .1], speed=4.4), dict(t=hit, hurt=True, yaw=-90, at=[wall, 0, .1], throw=dict(velocity=[-.42, .12, 0])),
            dict(t=hit + .75, yaw=-90, lookPitch=12), dict(t=hit + .95, yaw=-120, lookYaw=-30, lookPitch=2), dict(t=hit + 1.35, yaw=-150, lookYaw=34), dict(t=second - .75, yaw=-10, lookYaw=0, lookPitch=4)]
    at = [wall - 1.62, 0, .1]
    gap = [.75, 0, -big * math.cos(math.pi / n) + .34]
    keys += [dict(t=second - .7, at=at), dict(t=second - .69, walk_to=gap, speed=4.6), dict(t=second, at=gap, hurt=True, yaw=-5, throw=dict(velocity=[-.06, .12, .4])), dict(t=second + .65, yaw=20, lookPitch=-6), dict(t=shut, hurt=True, yaw=40, lookPitch=-12, lookYaw=0)]
    stands = [.55, 0, -.75]
    free = shut + frozen
    t = shut + .1
    keys.append(dict(t=shut + .05, at=stands, gait=False))
    side = 1
    while t < free - .1:                                                                   # whoever is frozen shivers
        keys.append(dict(t=t, yaw=40 + 2.4 * side))
        side, t = -side, t + .06
    off = free + .02
    keys += [dict(t=off, yaw=40, gait=True, lookPitch=-4), dict(t=off + .22, yaw=-90, lookPitch=0), dict(t=off + .23, walk_to=[4.4, 0, 1.0], speed=5.2, then=dict(yaw=60)), dict(t=there + 2.2, yaw=80, lookPitch=0)]
    f.actor(keys, player=True, at=[3.4, 0, -3.6], yaw=60, skin='teal')
    f.d['duration'] = max(there + 3.0, off + 3.0)
    f.d['shots'] = [{'from': 0, 'to': throw + .1, 'zoom': 1.05}, {'from': throw + .1, 'to': shut + .8, 'zoom': 1.08}, {'from': shut + .8, 'to': f.d['duration'], 'zoom': 1.1, 'pitch': 15}]

    f.ring(plot, throw, [0, 0, 0], 3.4, 28)
    ice = ('dfeaf2', 'c3d6e4', 'f3f7fa')
    f.puff(hit, [wall + .3, 1.1, .1], 7, ice, .8, 1.4, .1, .5, .07, 5)
    f.puff(second, [gap[0], 1.1, gap[2] - .3], 7, ice, .8, 1.4, .1, .5, .07, 5)
    f.puff(shut, [stands[0], .7, stands[2]], 22, ice, .9, .9, .4, 1.0, .08, 2.4)
    f.puff(free, [stands[0], .8, stands[2]], 14, ice, 1.4, 1.8, .3, .6, .09)
    f.sound(plot, 'the_starless.throw', 1)
    f.sound(hit, 'the_starless.touch')
    f.sound(second, 'the_starless.touch')
    f.sound(shut, 'the_starless.close')
    f.sound(shut + .02, 'player.flash_freeze', .8)
    for k in range(int((there - walks) / .55)): f.sound(walks + .3 + .55 * k, 'the_starless.step', .5, .9 + .2 * f.rng.random())
    f.save()


# ------------------------------------------------------------------------------------------------- the marmots
def stargazing_marmot():
    f = Film('stargazing_marmot', night=True, camera={'yaw': -16, 'pitch': 14, 'zoom': 1.1})
    snow = SNOWS['white']
    f.ground('snow_block', -11, 11, -8, 9)
    f.block('frostbound:brass_telescope', [-5, 0, 3])
    for x, z in ((7, 5), (-8, 4)):                                                         # firs, at the sides: once the camera stands behind them all
        f.block('spruce_log', [x, 0, z], [1, 3, 1], solid=True)
        f.block('spruce_leaves', [x - 1, 2, z - 1], [3, 1, 3])
        f.block('spruce_leaves', [x, 3, z - 1], [1, 1, 3])
        f.block('spruce_leaves', [x - 1, 3, z], [3, 1, 1])
        f.block('spruce_leaves', [x, 4, z])
    for x, z in ((-6, 1), (5, 2), (-6, 5), (6, -4), (-6, -4)): f.block('frostbound:frosted_silver_grass', [x, 0, z])

    speed = 2.7
    seats = [[-1.275, 0, 0], [-.425, 0, 0], [.425, 0, 0], [1.275, 0, 0]]
    comes = [[-4.4, 0, 1.6], [-1.5, 0, 3.8], [2.6, 0, 5.4], [3.7, 0, -1.7]]
    comes[2] = [1.9, 0, 4.2]
    starts = [0, .15, .9, .3]
    sits = [s + far(a, b) / speed + .6 for s, a, b in zip(starts, comes, seats)]
    gaze = max(sits) + 1.1
    late, first = 2, 1
    where = gaze + 8.5
    whistle = where + 2.6
    f_out = gaze + 160 * TICK
    startle = {0: whistle + 9 * TICK, 3: whistle + 12 * TICK, 2: whistle + 23 * TICK}
    holes = [[-5.0, 0, 2.9], [3.9, 0, 3.0], [4.6, 0, -2.3], [-3.6, 0, -2.6]]
    turns = [-60, 30, 55, -40]
    stays = [48, 62, 45, 54]
    ups = []
    for k in range(4):
        keys = [dict(t=0, animation='misc.idle')]
        keys += [dict(t=starts[k], walk_to=seats[k], speed=speed, then=dict(animation='misc.idle')), dict(t=sits[k] - .1, yaw=0), dict(t=sits[k], animation='misc.sit', yaw=0), dict(t=sits[k] + 1, animation='misc.wait')]
        keys.append(dict(t=gaze + (.6 if k == late else 0), animation='misc.gaze'))
        if k == late:
            keys += [dict(t=gaze + 9.1, animation='misc.hold'), dict(t=startle[k], animation='misc.alone')]
            dive = startle[k] + 2.2
        elif k == first:
            keys += [dict(t=where, animation='misc.where'), dict(t=whistle, animation='misc.whistle')]
            dive = whistle + 1.3
        else:
            keys += [dict(t=where, animation='misc.where'), dict(t=whistle, animation='misc.wait'), dict(t=startle[k], animation='misc.startle')]
            dive = startle[k] + .7
        under, stay = dive + .8, stays[k] * TICK
        up = under + stay
        ups.append(up)
        keys += [dict(t=dive, animation='misc.dive'), dict(t=under, animation='misc.under'), dict(t=under + stay / 2 - .01, at=seats[k], yaw=0), dict(t=under + stay / 2, at=holes[k], yaw=turns[k], snap=True), dict(t=up, animation='misc.up')]
        if k == 0: keys += [dict(t=up + 2.6, animation='misc.idle', walk_to=[holes[0][0] + 1.5, 0, holes[0][2] - .9], speed=2.2)]
        elif k == 3: keys += [dict(t=up + 2.6, animation='misc.idle', walk_to=[holes[3][0] + 1.4, 0, holes[3][2] + .7], speed=2.2)]
        else: keys += [dict(t=up + 2.6, animation='misc.idle')]
        f.actor(keys, mob='stargazing_marmot', name='marmot %d' % (k + 1), at=comes[k], yaw=r3(toward(comes[k], seats[k])))
        f.puff(dive + .45, [seats[k][0], 0, seats[k][2] - .4], 6, snow, 2.4, 1.2, .2)
        for g in range(1, 6):                                                              # one sees where it is going, if one looks closely
            f.puff(under + (stay - .3) * g / 6, lerp(seats[k], holes[k], g / 6), 1, snow, .9, .1, .1, .5)
        f.puff(up + .1, holes[k], 2, snow, 1.8, .7, .2)
        f.puff(up + 1.9, holes[k], 3, snow, 2.2, 1.0, .25)
        f.sound(dive + .45, 'stargazing_marmot.dive', .9, round(.9 + .3 * f.rng.random(), 2))
        f.sound(up + .1, 'stargazing_marmot.up', .6)
        f.sound(up + 1.9, 'stargazing_marmot.up', .6)

    # somebody has crept up, and looks where they look
    seat = [2.5, 0, .1]
    creeps = 1.6
    sit = creeps + far([5.6, 0, 2.2], seat) / 1.3 + .1

    def sky(t):
        u = max(0, min(1, (t - gaze - .5) / 7.5))
        return -48 + 96 * u, 28 + 20 * math.sin(math.pi * u)
    keys = [dict(t=0, crouch=True, lookPitch=4), dict(t=creeps, walk_to=seat, speed=1.3, then=dict(yaw=0)), dict(t=sit + .3, yaw=0, lookYaw=30, lookPitch=6), dict(t=sit + .8, lookYaw=30, lookPitch=6)]
    t = max(sit + 1.2, gaze + .9)
    while t < f_out:
        turn, high = sky(t)
        keys.append(dict(t=t, lookYaw=round(turn, 1), lookPitch=round(-high, 1)))
        t += .5
    keys += [dict(t=f_out + .5, lookYaw=48, lookPitch=-28), dict(t=f_out + 1.1, lookYaw=30, lookPitch=-24), dict(t=f_out + 1.7, lookYaw=50, lookPitch=-30), dict(t=whistle, lookYaw=50, lookPitch=-28), dict(t=whistle + .5, lookYaw=52, lookPitch=2), dict(t=whistle + 1.5, lookYaw=54, lookPitch=6, crouch=False),
             dict(t=whistle + 2.7, lookYaw=54, lookPitch=12), dict(t=startle[late] + 2.9, lookYaw=54, lookPitch=20), dict(t=startle[late] + 3.5, yaw=0), dict(t=startle[late] + 4.0, yaw=60, lookYaw=0, lookPitch=24), dict(t=max(ups) + .6, yaw=60, lookYaw=0, lookPitch=20), dict(t=max(ups) + 1.1, yaw=10, lookYaw=-50, lookPitch=10),
             dict(t=max(ups) + 2.6, lookYaw=-54, lookPitch=10)]
    f.actor(keys, player=True, at=[5.6, 0, 2.2], yaw=60, skin='green')

    # the star: in the direction in which all the noses point
    def place(t):
        turn, high = (math.radians(v) for v in sky(t))
        return [-4.6 * math.sin(turn) * math.cos(high), .9 + 4.6 * math.sin(high), -4.6 * math.cos(turn) * math.cos(high)]
    keys = [(gaze + .9, place(gaze + .9), .34)]
    t = gaze + 1.0
    while t < f_out - .1:
        keys.append((t, place(t), .34 if int(t * 5) % 2 else .3))
        t += .25
    keys += [(f_out, place(f_out), .32), (f_out + .28, place(f_out), .62), (f_out + .6, place(f_out), .01)]
    f.light(keys, gaze + .9, f_out + .6)
    f.d['duration'] = max(ups) + 2.9
    f.d['shots'] = [{'from': 0, 'to': gaze + .9, 'zoom': 1.06, 'crop': [.02, 0, 1, 1]}, {'from': gaze + .9, 'to': f_out + 1.0, 'yaw': 174, 'pitch': 4, 'zoom': .52, 'crop': [.17, 0, .76, .76]}, {'from': f_out + 1.0, 'to': startle[late] + 3.1, 'zoom': 1.12, 'crop': [0, -.16, 1, 1]}, {'from': startle[late] + 3.1, 'to': f.d['duration'], 'zoom': 1.05, 'pitch': 18}]
    f.sound(f_out, 'stargazing_marmot.out', 1)
    f.sound(where + .5, 'stargazing_marmot.hm', .5)
    f.sound(whistle + .35, 'stargazing_marmot.whistle', 1, 1)
    f.sound(whistle + .8, 'stargazing_marmot.whistle', .9, 1.12)
    f.save()


# ------------------------------------------------------------------------------------------------- the orrery
def round_it(at, kind, own=None, phase=0.0):
    """What TheOrrery.turn does with somebody in seventy ticks, and what TheOrrery.fling gives them. kind: caught, holds, item. Returns their places and that last velocity."""
    p, v, seen = list(at), [0, 0, 0], []
    for gone in range(70):
        r = max(math.hypot(p[0], p[2]), .01)
        out = [p[0] / r, p[2] / r]
        turn = [-out[1], out[0]]
        pull = max(0, min(1, (gone - 3) / 32))
        speed = .14 + (.7 - .14) * (gone / 70) ** 1.15
        want = max(1.7, min(3.6, r)) if kind == 'item' else max(2.4, min(4.2, r))
        fast, grip = min(speed, .2 * r), .12 if kind == 'holds' else pull * pull
        inward = max(-.12, min(.12, (want - r) * .12))
        swept = max(0, min(1, (gone - 44) / 18))
        high = .5 + .2 * math.sin(gone * .3 + phase) if kind == 'item' else .55 * swept + .06 * swept * math.sin(gone * .5 + phase)
        way = [turn[0] * fast + out[0] * inward, -.05 if kind == 'holds' else max(-.2, min(.3, (high - p[1]) * .25)), turn[1] * fast + out[1] * inward]
        v = [a * (1 - grip) + b * grip for a, b in zip(v, way)]
        if own: v = [a + b for a, b in zip(v, own(gone))]
        p = [a + b for a, b in zip(p, v)]
        stands = p[1] <= 0
        p[1] = max(0, p[1])
        drag = .546 if stands and kind != 'item' else .59 if stands else .91
        v = [v[0] * drag, (0 if stands else v[1] - .08) * .98, v[2] * drag]
        seen.append(list(p))
    r = math.hypot(p[0], p[2])
    out = [p[0] / r, p[2] / r]
    way = [out[0] * .6 - out[1] * .8, out[1] * .6 + out[0] * .8]
    return seen, ([way[0] * .35, .2, way[1] * .35] if kind == 'item' else [way[0] * .9, .42, way[1] * .9])


def the_orrery():
    f = Film('the_orrery', night=True, camera={'yaw': -20, 'pitch': 24, 'zoom': 1.25})
    snow = SNOWS['white']
    f.ground('snow_block', -12, 16, -9, 11)
    for x, z, h in ((-8, 7, 3), (6, 8, 3)):
        f.block('spruce_log', [x, 0, z], [1, h, 1], solid=True)
        f.block('spruce_leaves', [x - 1, 2, z - 1], [3, 1, 3])
        f.block('spruce_leaves', [x, 3, z - 1], [1, 1, 3])
        f.block('spruce_leaves', [x - 1, 3, z], [3, 1, 1])
        f.block('spruce_leaves', [x, 4, z])
    f.block('frostbound:weathered_brass_block', [-6, 0, 6], [2, 1, 1], solid=True)
    f.block('frostbound:weathered_brass_block', [-6, 1, 6], solid=True)
    f.block('frostbound:brass_telescope', [0, 0, 8])
    for x, z in ((-9, 2), (9, 4), (3, 7), (-7, -5), (8, -4)): f.block('frostbound:frosted_silver_grass', [x, 0, z])

    wind = 2.4
    orbit, fling = wind + 1.5, wind + 5.0
    lets_go = fling + TICK
    # caught at that place from which it is thrown to the right, where the camera sees it come down
    best, NEAR = None, 3.2
    for deg in range(0, 360, 4):
        a = math.radians(deg)
        begin = [NEAR * math.cos(a), 0, NEAR * math.sin(a)]
        path, v = round_it(begin, 'caught', lambda g: [math.cos(a) * .05 * (g < 16), 0, math.sin(a) * .05 * (g < 16)])
        land = [path[-1][0] + v[0] * 7.6, path[-1][2] + v[2] * 7.6]
        score = land[0] - abs(land[1] - .5) * 2 + (3 if begin[0] > 1.5 else 0) - (4 if begin[2] > 2 else 0)
        if best is None or score > best[0]: best = (score, begin, path, v, land)
    _, begin, path, v, land = best
    print('caught at', r3(begin), 'comes down near', r3(land))

    f.actor([dict(t=0, animation='misc.idle', walk_to=[0, 0, 0], speed=2.7, then=dict(animation='misc.idle')), dict(t=wind, animation='misc.wind'), dict(t=orbit, animation='misc.orbit'), dict(t=fling, animation='misc.fling'), dict(t=fling + 1.2, animation='misc.idle')],
            mob='the_orrery', at=[-4.8, 0, 1.2], yaw=r3(toward([-4.8, 0, 1.2], [0, 0, 0])))

    # the first one runs too late
    u = [begin[0] / NEAR, begin[2] / NEAR]
    stood = [u[0] * 2.0, 0, u[1] * 2.0]
    comes = [stood[0] + 3.2, 0, stood[2] - 1.6]
    see, away = toward(stood, [0, 0, 0]), toward([0, 0, 0], begin)
    keys = [dict(t=0, walk_to=stood, speed=2.6, lookPitch=2, then=dict(yaw=see)), dict(t=wind - .5, yaw=see, lookPitch=4), dict(t=wind + .3, lookPitch=-2, lookYaw=10), dict(t=wind + .65, lookYaw=0), dict(t=wind + .95, yaw=away), dict(t=wind + .96, walk_to=begin, speed=3.4, lookPitch=0)]
    for g in range(0, 70, 2):
        p = path[g]
        inward = toward(p, [0, 0, 0])
        if g < 36: yaw = away + wrap(inward - away) * max(0, (g - 12) / 24) if g > 12 else away
        else: yaw = inward
        lean = -6 * min(1, g / 20) if g < 40 else -6 - 44 * min(1, (g - 40) / 20)          # dragged by the heels first, and then the feet are where the middle is
        key = dict(t=orbit + (g + 1) * TICK, at=p, yaw=yaw, pitch=round(lean, 1))
        if g == 14: key['lookPitch'] = -8
        if g == 44: key['lookPitch'] = 18
        keys.append(key)
        if 8 < g < 44 and g % 6 == 0: f.puff(orbit + (g + 1) * TICK, p, 2, snow, 1.5, .8, .2, .45)
    last = keys[-1]['yaw']
    keys.append(dict(t=lets_go, at=path[-1], yaw=last, hurt=True, throw=dict(velocity=r3(v))))
    down = lets_go + 11 * TICK
    keys += [dict(t=lets_go + .3, yaw=last + 50, pitch=-60), dict(t=down, yaw=last + 80, pitch=0, lie=True, lookPitch=0), dict(t=down + 1.5, lie=False, crouch=True, yaw=last + 80, lookPitch=26), dict(t=down + 2.1, crouch=False, lookPitch=4)]
    q, w = list(path[-1]), list(v)
    for _ in range(60):
        q = [a + b for a, b in zip(q, w)]
        lands = q[1] <= 0
        q[1] = max(0, q[1])
        w = [w[0] * (.546 if lands else .91), 0 if lands else (w[1] - .08) * .98, w[2] * (.546 if lands else .91)]
    keys += [dict(t=down + 2.7, yaw=toward(q, [0, 0, 0]), lookPitch=2), dict(t=down + 3.4, lookYaw=0)]
    f.actor(keys, player=True, at=comes, yaw=r3(toward(comes, stood)), skin='teal')

    # the other one knows what to do: down, and hold on
    a = math.atan2(-begin[2], -begin[0]) - 1.2                                              # nearer the middle than the one who is carried round, so that they do not meet
    hold = [2.9 * math.cos(a), 0, 2.9 * math.sin(a)]
    slides, _ = round_it(hold, 'holds')
    keys = [dict(t=0, walk_to=hold, speed=2.4, then=dict(yaw=toward(hold, [0, 0, 0]))), dict(t=wind - .3, yaw=toward(hold, [0, 0, 0]), lookPitch=2), dict(t=wind + .8, crouch=True, lookPitch=8), dict(t=orbit, gait=False)]
    for g in range(4, 70, 5): keys.append(dict(t=orbit + (g + 1) * TICK, at=slides[g], yaw=toward(slides[g], [0, 0, 0])))
    end = slides[69]
    f.actor(keys + [dict(t=fling + .5, at=end, gait=True, lookPitch=2), dict(t=down + .3, crouch=False, yaw=toward(end, q), lookPitch=4), dict(t=down + .5, walk_to=[q[0] - 1.3, 0, q[2] - .5], speed=4.6, then=dict(yaw=toward([q[0] - 1.3, 0, q[2] - .5], q))), dict(t=down + 3.4, lookPitch=6)],
            player=True, at=[hold[0] + 1.6, 0, hold[2] + 3.4], yaw=25, skin='orange')

    for k, (item, deg, r) in enumerate((('minecraft:apple', 200, 2.0), ('minecraft:gold_ingot', 320, 1.7), ('minecraft:arrow', 80, 1.9))):
        a = math.radians(deg)
        at = [r * math.cos(a), 0, r * math.sin(a)]
        way, v = round_it(at, 'item', phase=k * 2.1)
        keys = [dict(t=orbit, at=[at[0], .2, at[2]], yaw=30 * k)]
        for g in range(2, 70, 3): keys.append(dict(t=orbit + (g + 1) * TICK, at=[way[g][0], way[g][1] + .2, way[g][2]], yaw=(30 * k + g * 14) % 360))
        q, w = list(way[-1]), list(v)
        for g in range(1, 26):
            q = [a + b for a, b in zip(q, w)]
            lands = q[1] <= 0
            q[1] = max(0, q[1])
            w = [w[0] * (.59 if lands else .98), 0 if lands else (w[1] - .04) * .98, w[2] * (.59 if lands else .98)]
            if g % 2: keys.append(dict(t=lets_go + g * TICK, at=[q[0], q[1] + .2, q[2]], yaw=(30 * k + 980 + g * 6) % 360))
        f.actor(keys, item=item, at=r3([at[0], .2, at[2]]), yaw=30 * k, scale=.45)

    f.ring(wind, orbit + .1, [0, 0, 0], 5.5, 40)
    for g in range(4, 70, 6):                                                              # the snow goes round as well
        for k in range(3):
            a, r = g * (.09 + g * .0016) + k * 2 * math.pi / 3, 2.2 + k * 1.3
            p, q = ([r * math.cos(a + d), .15, r * math.sin(a + d)] for d in (-.05 - .004 * g, .05 + .004 * g))
            f.d['strips'].append({'start': r3(orbit + g * TICK), 'end': r3(orbit + g * TICK + .4), 'width': .05, 'color': 'f6fafccc', 'from': r3(p), 'to': r3(q), 'keys': [{'t': r3(orbit + g * TICK + .4), 'color': 'f6fafc00'}]})
    f.puff(lets_go, [0, .5, 0], 18, snow, .8, 7, .4, .5, .1, 2)
    f.puff(down, land and [land[0], 0, land[1]], 8, snow, 2, 1.6, .3)
    f.d['duration'] = down + 3.6
    f.d['shots'] = [{'from': 0, 'to': orbit, 'zoom': 1.12}, {'from': orbit, 'to': fling, 'zoom': 1.05}, {'from': fling, 'to': f.d['duration'], 'zoom': 1.15, 'pitch': 18, 'crop': [.07, 0, 1, 1]}]
    f.sound(wind, 'the_orrery.wind')
    for g in (0, 6, 12, 18): f.sound(wind + g * TICK, 'the_orrery.tick', 1, round(.7 + g * .02, 2))
    for g in range(1, 70, 10): f.sound(orbit + g * TICK, 'the_orrery.turn', 1, round(.6 + g * .012, 2))
    f.sound(lets_go, 'the_orrery.fling')
    for t in (.3, .8, 1.3): f.sound(t, 'the_orrery.step', .5)
    f.save()


ALL = dict(comet_fox=comet_fox, the_starless=the_starless, stargazing_marmot=stargazing_marmot, the_orrery=the_orrery)
if __name__ == '__main__':
    for one in sys.argv[1:] or ALL: ALL[one]()
