"""The scenes of the Stocking Stoat, the Rimecracker, the Cloud Sheep and the Thunderray, written out for Moblab.

    python tools/mobs/wild/scenes/props.py
    python tools/mobs/wild/scenes/realm_and_reefs.py [stoat nutcracker sheep ray]

Times, speeds and distances are those of the Java. Moblab looks from -z, and a yaw of 0 looks there, too; -90 is +x. Whoever changes a time there changes it here too."""
import math
import random
import sys

from stage import IDLE, Actor, Stage, ease, near, toward

TICK = .05


# ------------------------------------------------------------------------------------------------------ the stoat
def stoat():
    s = Stage('stocking_stoat', 25.4, {'yaw': -24, 'pitch': 21, 'zoom': 1.12}, [
        ('spruce_planks', [-4, -1, -3], [8, 1, 5]), ('spruce_planks', [-4, 0, 2], [8, 3, 1]), ('spruce_log', [-4, 0, 1], [1, 3, 1]), ('frostbound:red_gift_block', [1.2, 0, -1], [1, 1, 1]), ('frostbound:green_gift_block', [3, 0, 1], [1, 1, 1]),
        ('frostbound:gold_gift_block', [3, 0, 0], [1, 1, 1]), ('frostbound:gold_gift_block', [3, 1, 1], [1, 1, 1])])
    under, wall, shelf = [-.5, 0, 1.4], 180, [.7, 0, -.93]
    it = Actor([.8, 0, -1.7], 40, mob='stocking_stoat', variant='green', animation=IDLE)
    t = it.go(0, 4.2, [0, 0, -.4], under, face=wall)
    hear = lambda at, name, volume=.8, pitch=1.0: s.hear(at, 'stocking_stoat.' + name, volume, pitch)
    it.do(t, 'misc.sniff')
    for k in range(4):
        hear(t + (2 + 9 * k) * TICK, 'sniff', .7, (1.35, 1.5, 1.4, 1.55)[k])
    t += 1.6
    it.do(t, 'misc.leap_1')
    gone_in = t + .7
    hear(t + .35, 'leap', .7, 1.2), hear(gone_in, 'lost', .9, 1.1)
    t += 1.5
    hops = t
    t = it.go(t, 1.33, [-.2, 0, .1], shelf, clip='misc.sock_hop', face=-90)                # a stocking does not see where it is going
    for k in range(int((t - hops) / .6)):
        hear(hops + .1 + .6 * k, 'hop', .7)
    it.do(t, 'misc.bump')
    bump = t + .25
    hear(bump, 'bump', .8, 1.2)
    for k in range(9):
        s.puff(bump + .01 * k, [1.18, .5, shelf[2]], [-.6 - .1 * k, .4 + .13 * k, .25 * (k - 4)], .35, .05, 'd9c78a', 4)
    t += 1.3
    it.do(t, 'misc.lost').key(t + 2.8, animation='misc.wrong_end', at=shelf, yaw=-269.9)     # in it goes round once more, so that it has room when it comes out
    for k, pitch in enumerate((1.1, .95, 1.2, 1.0)):
        hear(t + (6 + 14 * k) * TICK, 'lost', .7, pitch)
    t += 2.8
    wrong = t
    hear(t + 1.1, 'out', .8, 1.3)
    t += 2.8
    it.do(t, 'misc.wriggle').do(t + .7).key(t + 1.7, at=[shelf[0] - .5, 0, shelf[2]], yaw=it.yaw)
    hear(t + .6, 'out', .8, 1.1)
    t += 2.7
    t = it.go(t, 1.94, [-.1, 0, -.3], under, clip='misc.drag', face=wall)
    it.do(t, 'misc.hang_1')
    hangs = t + .5
    hear(hangs, 'leap', .7, .9)
    t += 1.2
    it.do(t, 'misc.admire')
    t += 2.6
    stands = [-2.1, 0, .85]
    before = [stands[0] + 1.15, 0, stands[2] - .4]                                                 # so that one sees both their faces
    t = it.go(t, 3.0, [-.45, 0, .8], before, clip='misc.carry', face=stands)
    it.do(t, 'misc.give')
    lays = t + .5
    hear(lays, 'give', .8, 1.4)
    f = math.radians(it.yaw)
    ground = [before[0] - math.sin(f) * .55, .03, before[2] - math.cos(f) * .55]
    it.do(t + 1.8, IDLE)
    hung = Actor(under, wall, mob='stocking_stoat', variant='green', animation='misc.hung')
    hung.key(gone_in, hidden=True).key(hangs, hidden=False)

    who = Actor([-3.0, 0, -2.2], -60, player=True, skin='teal')
    who.go(.3, 3.2, [-2.7, 0, -.6], stands, face=[.6, 0, -.2])
    who.look(0, it)
    who.turn(gone_in + 1.2, gone_in + 1.7, [.8, 0, .2]).turn(bump + .3, bump + .8, shelf)
    for a, b in ((wrong + .75, .32), (wrong + 1.3, .3), (wrong + 1.85, .9)):                 # doubled up with laughter: that is what it has noticed
        who.put(a, crouch=True).put(a + b, crouch=False)
    who.turn(hangs - 1.4, hangs - .8, under)
    takes = lays + .85
    who.put(lays + .15, crouch=True).put(takes + .2, crouch=False)
    sweet = Actor(ground, it.yaw + 90, mob='scene_sweet', animation=IDLE, start=round(lays, 3))
    sweet.key(takes - .1, at=ground).key(takes + .05, at=[(ground[0] + stands[0]) / 2, .75, (ground[2] + stands[2]) / 2]).key(takes + .1, held_by={'actor': 1, 'bone': 'hand_r', 'offset': [0, -.05, -.1]})
    who.look(takes + .3, [stands[0] + .5, 1.0, stands[2] + .2]).look(takes + .7, it)
    s.data['duration'] = round(takes + 1.4, 2)
    s.data['shots'] = [{'from': 0, 'to': round(hops + 1.2, 2)}, {'from': round(hops + 1.2, 2), 'to': round(hangs - 1.6, 2)}, {'from': round(hangs - 1.6, 2), 'to': s.data['duration']}]
    s.write(it, who, hung, sweet)


# ------------------------------------------------------------------------------------------------------ the nutcracker
def nutcracker():
    s = Stage('rimecracker', 21, {'yaw': -20, 'pitch': 14, 'zoom': 1.1}, [
        ('snow_block', [-7, -1, -3], [14, 1, 7]), ('packed_ice', [3, 0, 3], [2, 1, 1]), ('packed_ice', [4, 1, 3], [1, 1, 1]), ('spruce_log', [-3, 0, 3], [1, 4, 1]), ('spruce_leaves', [-4, 2, 3], [1, 1, 1]), ('spruce_leaves', [-2, 2, 3], [1, 1, 1]),
        ('spruce_leaves', [-3, 4, 3], [1, 1, 1]), ('frostbound:frostbell', [1, 0, 3], [1, 1, 1], {'solid': False}), ('snow', [-6, 0, 2], [1, 1, 1], {'solid': False}), ('snow', [5, 0, 2], [1, 1, 1], {'solid': False})])
    rng = random.Random(9)
    ICE = ['bcd3da', '9dbcc6', 'd8e6e8']
    SWORD = 'minecraft:iron_sword'
    hear = lambda at, name, volume=1.0, pitch=1.0: s.hear(at, 'rimecracker.' + name, volume, pitch)
    clip = lambda name: 'misc.two_off+' + name

    def splinters(t, at, n, up, wide, size):
        for _ in range(n):
            s.puff(t + rng.uniform(0, .05), [at[i] + rng.uniform(-.3, .3) * (2 if i == 1 else 1) for i in range(3)], [rng.uniform(-wide, wide), rng.uniform(.2, up), rng.uniform(-wide, wide)], rng.uniform(.5, .9), rng.uniform(*size), rng.choice(ICE), 9)
    # it is not the first time tonight that somebody has struck him: two pieces of his ice are off
    it = Actor([-2.7, 0, 0], -90, mob='rimecracker', animation=clip(IDLE), hand='bite')
    raises = .7
    it.do(raises, clip('attack.raise'))
    for k in range(4):
        hear(raises + .3 * k, 'creak', 1, .6 + .12 * k)
    gapes = raises + 1.2
    hear(gapes, 'lever', 1, .7), hear(gapes + .5, 'creak', .8, 1.1)
    bites = it.go(gapes, 2.33, [-.55, 0, 0], clip=clip('attack.gape'), face=-90)
    it.do(bites, clip('attack.catch'), item=SWORD)
    hear(bites, 'seize', 1, .8)
    it.do(bites + .8, clip('misc.hold'))
    closer = it.go(bites + 1.0, 2.33, [.35, 0, 0], clip=clip('misc.hold'), face=-90)
    chops = closer + .1
    it.do(chops, clip('attack.chop'))
    hear(chops + .4, 'creak', 1, .8), hear(chops + .95, 'chop', 1, .7)
    it.do(chops + 1.5, clip('misc.hold'))
    pulled = chops + 2.0
    it.do(pulled, clip('misc.pulled'), item=None)
    hear(pulled, 'lever', 1, .9), hear(pulled + .05, 'spit', .8, .9)
    splinters(pulled, [.35, 1.2, 0], 5, 1.5, 1, (.05, .09))
    first, last = pulled + .95, pulled + 1.6
    it.do(first, hurt=True)
    s.hear(first, 'rimecracker.hurt')
    splinters(first, [.75, 1.6, 0], 10, 2, 1.4, (.05, .11))
    it.do(last, hidden=True)
    hear(last, 'death'), hear(last, 'thaw', 1, .8)
    splinters(last, [.35, 1.3, 0], 40, 3, 2.2, (.08, .2))

    a = Actor([4.7, 0, 1.2], 80, player=True, skin='teal', item=SWORD)
    a.go(0, 3.6, [3.4, 0, .6], [2.35, 0, 0], face=90)
    a.look(0, it)
    a.put(bites - .1, swing=True).put(bites, item=None)
    a.go(bites + .35, 2.0, [2.75, 0, .1], back=True, face=90)                                # it is gone, and he comes nearer
    a.look(bites + .4, [1.2, .9, 0]).look(bites + 1.1, it)
    a.do(chops + .95, hurt=True)
    s.hear(chops + .95, 'minecraft:entity.player.hurt')
    a.put(chops + .97, crouch=True).put(chops + 1.3, crouch=False)
    a.go(chops + 1.35, 3.0, [3.3, 0, .15], back=True, face=90)
    a.put(pulled, item=SWORD).look(pulled, [2.6, .9, 0]).look(pulled + .3, it)
    a.go(pulled + .3, 4.3, [2.5, 0, 0], face=90, soft=.15)
    a.put(first - .1, swing=True).put(last - .1, swing=True)

    b = Actor([-4.7, 0, 2.2], -60, player=True, skin='orange')
    b.look(0, it)
    comes = pulled - 1.35
    b.go(comes, 4.6, [-3.4, 0, 1.4], [-1.7, 0, .3], [-.85, 0, 0], face=-90)
    b.put(pulled - .1, swing=True)
    b.go(last + .7, 2.6, [-1.3, 0, .9], [-.6, 0, 1.75], [.5, 0, 1.9], [1.25, 0, 1.75], face=[.7, 0, 0])

    # the one who has stood in it
    guard = Actor([.35, 0, 0], -90, mob='thawed_guard', animation='misc.thanks', start=round(last, 3))
    guard.do(last)
    b.look(last + .1, guard), a.look(last + .1, guard)
    hear(last + 3.7, 'crack', 1, 1.5)
    half = last + 6.3
    nut = Actor([1.05, 1.0, 0], 0, item='frostbound:walnut_halves', scale=.45, start=round(half, 3))
    at, v = [1.05, 1.0, 0], [.08, .12, 0]
    for k in range(1, 9):                                                                     # an item of the game: thrown, and drawn to whoever is near enough
        at = [at[i] + v[i] for i in range(3)]
        v = [v[0] * .98, (v[1] - .04) * .98, 0]
        nut.key(half + k * TICK, at=at, yaw=9 * k)
    nut.key(half + .6, at=[2.35, .9, 0], yaw=130).key(half + .65, held_by={'actor': 1, 'bone': 'hand_l', 'offset': [0, -.05, -.1]}, yaw=130)
    s.hear(half + .6, 'minecraft:entity.item.pickup', .3, 1.6)
    a.look(half + .7, [2.2, .9, -.4]).look(half + 1.3, guard)
    a.put(last + .9, item=None)                                                               # nobody needs that any more
    for one, late in ((a, 0), (b, .3)):
        one.put(last + 7.6 + late, crouch=True).put(last + 8.1 + late, crouch=False)
    goes = last + 9.4
    guard.do(goes, 'misc.march').key(goes + .75, at=guard.at, yaw=-270)
    ends = goes + .75 + 4.3 / 2.2
    guard.key(ends, at=[-3.95, 0, 0], yaw=-270).key(ends + .02, hidden=True)
    for k in range(int((ends - goes) / .4)):
        hear(goes + .4 * k, 'march', .6)
    for _ in range(64 - len(s.particles)):
        s.puff(ends - .05 + rng.uniform(0, .1), [-3.95 + rng.uniform(-.3, .3), 1.3 + rng.uniform(-.9, .9), rng.uniform(-.3, .3)], [rng.uniform(-.5, .5), rng.uniform(-.5, .3), rng.uniform(-.5, .5)], .9, .07, 'eef4f6')
    s.data['duration'] = round(ends + 1.3, 2)
    s.data['shots'] = [{'from': 0, 'to': round(comes - .3, 2)}, {'from': round(comes - .3, 2), 'to': round(last + 4.4, 2)}, {'from': round(last + 4.4, 2), 'to': round(goes - .1, 2)}, {'from': round(goes - .1, 2), 'to': s.data['duration']}]
    s.write(it, a, b, guard, nut)


# ------------------------------------------------------------------------------------------------------ the sheep
def sheep():
    s = Stage('cloud_sheep', 19.4, {'yaw': -22, 'pitch': 13, 'zoom': 1.12}, [
        ('frostbound:cloud_block', [-5, -1, -3], [10, 1, 7]), ('frostbound:cotton_candy_cloud_pink', [1, 0, 3], [3, 1, 1]), ('frostbound:cotton_candy_cloud_pink', [2, 1, 3], [1, 1, 1]), ('frostbound:cloud_block', [-4, 0, 3], [2, 1, 1]),
        ('frostbound:mint_tuft', [-2, 0, 2], [1, 1, 1], {'solid': False})])
    rng = random.Random(3)
    hear = lambda at, name, volume=.8, pitch=1.0: s.hear(at, 'cloud_sheep.' + name, volume, pitch)
    place = [-.2, 0, .3]
    it = Actor([-3.1, 0, 1.4], -70, mob='cloud_sheep', animation=IDLE)
    grazes = it.go(0, 2.3, [-1.6, 0, 1.0], place, face=-62)
    it.do(grazes, 'misc.graze')
    for k, pitch in enumerate((.9, 1.0, .85)):
        hear(grazes + .5 + k, 'graze', .8, pitch)
    swells = grazes + 3.4
    it.do(swells, 'misc.swell')
    hear(swells + .5, 'rumble', .7, 1.7), hear(swells + 1.7, 'rumble', .7, 1.4)
    rises = swells + 2.4
    it.do(rises, 'misc.rise').do(rises + .3)
    hear(rises + .3, 'rise', .8, 1.2)
    for k in range(1, 21):                                                                    # as CloudSheep.hover does it
        it.key(rises + .3 + .1 * k, at=[place[0], 2.2 * ease(k / 20), place[2]], yaw=-62)
    rains = rises + 2.6
    it.do(rains, 'misc.rain').do(rains + 2.8)
    for k in range(1, 15):
        it.key(rains + 2.8 + .1 * k, at=[place[0], 2.2 * (1 - ease(k / 14)), place[2]], yaw=-62)
    lands = rains + 4.4
    it.do(lands, 'misc.landed').do(lands + 2.6, 'misc.idle_small')
    hear(lands, 'landed', .8, 1.3)
    for k in range(8):
        hear(rains + .2 + .5 * k, 'rain', .5, 1.3)

    who = Actor([3.4, 0, -1.1], 90, player=True, skin='purple')
    stands, below = [1.75, 0, -.35], [.1, 0, .05]
    who.go(swells - 1.4, 2.6, [2.6, 0, -.8], stands, face=place)
    who.look(0, it)
    steps = rises + 1.5
    under = who.go(steps, 2.2, below, face=place)                                             # what is that? One has to have a look at it from below
    who.look(steps + .3, [below[0] - .3, 3.0, below[2] + .3])
    wet = rains + .75
    who.look(wet, [below[0] + .5, 0, below[2] - .6]).put(wet, crouch=True).put(wet + .45, crouch=False)
    who.go(wet + .5, 4.6, [1.2, 0, -.5], [2.2, 0, -.7], face=place, soft=.15)
    dry = wet + 1.35
    for k in range(7):                                                                        # and shakes the water off
        who.put(dry + .11 * k, lookYaw=(-38, 38)[k % 2] * (1 - k / 9), lookPitch=14)
    who.look(dry + .8, it)
    for a, b in ((lands + 1.9, .3), (lands + 2.4, .3)):
        who.put(a, crouch=True).put(a + b, crouch=False)
    for k in range(24):                                                                       # he drips for quite a while
        t = wet + .2 + .16 * k
        at, _ = who.where(t)
        s.puff(t, [at[0] + rng.uniform(-.28, .28), rng.uniform(.8, 1.7), at[2] + rng.uniform(-.28, .28)], [0, 0, 0], .42, .045, '8fb8c9', 9)
    # what falls out of its belly: hardest at first, and it ends where it lands
    long = .36
    for k in range(44):
        t = t0 = rains + .2 + rng.uniform(0, long)
        keys, first = [], None
        while t + long < rains + 3.9:
            at, _ = it.where(t)
            x, z = at[0] + max(-.62, min(.62, rng.gauss(0, .3))), at[2] + max(-.62, min(.62, rng.gauss(0, .3)))
            here, _ = who.where(t + long)
            floor = 1.75 if math.hypot(x - here[0], z - here[2]) < .3 else 0
            top = at[1] + .3
            if top - floor > .5 and (t < rains + 3.2 or k % 2):
                a, b = dict(zip(('from', 'to'), ([x, top, z], [x, top - .3, z]))), dict(zip(('from', 'to'), ([x, floor + .28, z], [x, floor, z])))
                a, b = ({n: [round(v, 3) for v in p] for n, p in q.items()} for q in (a, b))
                keys += [dict(t=round(t, 3), **a, width=.05), dict(t=round(t + long, 3), **b, width=.05), dict(t=round(t + long + .001, 3), **b, width=0)]
                first = first or a
            t += long + .02
        if keys:
            s.strips.append({**first, 'width': 0, 'color': '86b2c6e0', 'start': round(t0 - .01, 3), 'end': round(keys[-1]['t'], 3), 'keys': keys})
    for k in range(36):
        t = rains + .6 + .09 * k
        s.puff(t, [place[0] + rng.uniform(-.6, .6), .04, place[2] + rng.uniform(-.6, .6)], [rng.uniform(-.7, .7), 1.1, rng.uniform(-.7, .7)], .2, .04, 'a5c8d6', 9)
    sugar = Actor([place[0] + .75, .16, place[2] - .5], 20, item='minecraft:sugar', scale=.45, start=round(rains + 3.0, 3))
    sugar.key(rains + 3.0, at=[place[0], 1.9, place[2]]).key(rains + 3.2, at=[place[0] + .3, 1.7, place[2] - .2]).key(rains + 3.4, at=[place[0] + .55, 1.1, place[2] - .35]).key(rains + 3.6, at=[place[0] + .75, .16, place[2] - .5])
    # and the sugar is his
    there = who.go(lands + 2.9, 2.0, [1.75, 0, -.75], face=place)
    sugar.key(there, at=[place[0] + .75, .16, place[2] - .5]).key(there + .12, at=[1.35, .7, -.5]).key(there + .15, held_by={'actor': 1, 'bone': 'hand_l', 'offset': [0, -.05, -.1]})
    s.hear(there + .1, 'minecraft:entity.item.pickup', .3, 1.6)
    who.look(there - .5, [place[0] + .75, .1, place[2] - .5]).look(there + .5, it)
    s.data['duration'] = round(there + 1.5, 2)
    s.data['shots'] = [{'from': 0, 'to': round(swells - .1, 2)}, {'from': round(swells - .1, 2), 'to': round(rains + 3.0, 2)}, {'from': round(rains + 3.0, 2), 'to': s.data['duration']}]
    s.write(it, who, sugar)


# ------------------------------------------------------------------------------------------------------ the ray
def covers(ray, yaw, at, more):
    """Thunderray.covers"""
    f = math.radians(yaw)
    x, z = at[0] - ray[0], at[2] - ray[2]
    ahead, side = -math.sin(f) * x - math.cos(f) * z, abs(-math.cos(f) * x + math.sin(f) * z)
    return side < .6 + more and -1 - more < ahead < 1.95 + more or side < 1.35 + more and abs(ahead) < .9 + more or side < 2.5 + more and abs(ahead) < .65 + more or side < .2 + more and -3.8 - more < ahead < 0


def ray():
    s = Stage('thunderray', 20, {'yaw': -30, 'pitch': 30, 'zoom': 1.1}, [])
    C = [.5, 0, .5]                                                                           # the middle of the bowl
    hear = lambda at, name, volume=1.0, pitch=1.0: s.hear(at, 'thunderray.' + name, volume, pitch)
    rng = random.Random(4)
    shows = 1.7                                                                               # it has felt somebody's steps
    rains = shows + 3.0
    shade = Actor([4.2, .03, 1.4], 40, mob='scene_shadow', animation=IDLE)
    shade.go(0, 5.0, [3.4, .03, 3.2], [.6, .03, 4.0], [-1.7, .03, 2.8], [-1.3, .03, 1.0], [C[0], .03, C[2]], soft=.5)
    shade.do(rains).key(rains + .9, scale=.5, at=shade.at, yaw=shade.yaw).key(rains + 1.1, scale=.001, at=shade.at, yaw=shade.yaw)
    legs = dict(while_moving='misc.walk', distance_per_loop=1.7)
    who = Actor([-3.9, 0, -2.0], -60, mob='scene_traveler', scale=.94, animation=IDLE)
    t = who.go(0, 2.7, [-2.0, 0, -1.2], [C[0], 0, C[2]], face=-150, **legs)
    who.do(t, 'misc.startle', while_moving=None).do(t + .6, 'misc.watch')
    for k in range(4):
        hear(shows + .75 * k, 'thunder', .8 if k < 3 else 1, .7 if k < 3 else .55)
    s.ring(shows + 1.7, rains + .5, C, 3.4, 'b9c7d6')

    # the ground rains away from under them, from outside to inside
    cloud = Actor(C, 180, mob='scene_cloud', animation=IDLE)
    cloud.do(rains, 'misc.rain')
    who.do(rains + .15, 'misc.totter')
    for k in range(3):
        hear(rains + .6 * k, 'pour', .9, 1.1)
    for k in range(26):
        a, r = rng.uniform(0, 6.3), rng.uniform(1.2, 3.2)
        s.puff(rains + .04 * k, [C[0] + math.cos(a) * r, -.2, C[2] + math.sin(a) * r], [0, -.3, 0], .55, .06, rng.choice(['a9c3d0', 'c9dae3']), 7)
    falls = rains + 1.25
    who.do(falls, 'misc.drop')
    for k in range(1, 9):
        who.key(falls + k * TICK, at=[C[0], -16 * (k * TICK) ** 2, C[2]], yaw=who.yaw)
    sits = falls + .4
    it = Actor([C[0], -5.6, C[2]], shade.yaw, mob='thunderray', animation='attack.rain', hidden=True)
    y = -5.6
    for k in range(round((sits - rains) / TICK)):
        y = min(-2.98, y + (.12 if k < 30 else .3))
        if k % 2:
            it.key(rains + (k + 1) * TICK, at=[C[0], y, C[2]], yaw=it.yaw, **({'hidden': False} if y > -4 and it.head.pop('unseen', 1) else {}))

    # it weighs up who that is; then up, once round, and down where there is ground: Thunderray.carry, tick by tick
    WEIGHS, RISES, ROUND, R, HOVER = 22, 24, 84, 4, 2.2
    at, yaw, pitch, turned, shore = [C[0], y, C[2]], it.yaw, 0, math.pi * 1.25, [5.5, 0, .5]
    middle = [C[0], HOVER, C[2]]

    def glide(to, fastest):
        nonlocal at, yaw, pitch
        way = [q - p for p, q in zip(at, to)]
        far = math.hypot(*way)
        v = [w * min(1, fastest / far) if far > 1e-3 else 0 for w in way]
        at = [p + q for p, q in zip(at, v)]
        if v[0] ** 2 + v[2] ** 2 > .0009:
            yaw += max(-12, min(12, near(0, toward([0, 0, 0], v) - yaw)))
        pitch += max(-4, min(4, max(-40, min(40, -v[1] * 90)) - pitch))

    def shown(t, **more):
        it.key(t, at=at, yaw=yaw, pitch=round(pitch, 1), **more)

    def seated(t, **more):
        f = math.radians(yaw)
        who.key(t, at=[at[0] + math.sin(f) * .2, at[1] + .58, at[2] + math.cos(f) * .2], yaw=yaw, **more)
    shown(sits, animation='attack.carry')
    seated(sits, animation='misc.sit')
    hear(sits, 'catch', 1, .8)
    does = {WEIGHS + RISES - 6: dict(animation='misc.peer'), WEIGHS + RISES + 26: dict(animation='misc.startle', hurt=True), WEIGHS + RISES + 38: dict(animation='misc.pay'), WEIGHS + RISES + 72: dict(animation='misc.sit')}
    t0, k = sits, 0
    while True:
        k += 1
        t = k - WEIGHS - RISES
        if k <= WEIGHS:
            at[1] += .02 if k % 8 < 4 else -.02
        elif t < 0:
            glide(middle, min(.42, .06 + .03 * (k - WEIGHS)))
        elif t < ROUND:
            part = t / ROUND
            a, r = turned + part * math.pi * 2, R * min(1, part * 5)
            glide([middle[0] + math.cos(a) * r, middle[1] + math.sin(t * .2) * .2, middle[2] + math.sin(a) * r], .75)
        else:
            to = [shore[0], .4, shore[2]]
            glide(to, max(.1, min(.5, math.dist(at, to) * .16)))
            if math.dist(at, to) ** 2 < .4:
                break
        if k % 2 == 0 or k in does:
            shown(t0 + k * TICK), seated(t0 + k * TICK, **does.get(k, {}))
    shock, pays = t0 + (WEIGHS + RISES + 26) * TICK, t0 + (WEIGHS + RISES + 38) * TICK
    hear(shock, 'shock', .9, 1.3), hear(pays + .8, 'fare', 1, 1.2)
    here, _ = who.where(shock)
    for _ in range(14):
        s.puff(shock + rng.uniform(0, .12), [here[i] + rng.uniform(-.35, .35) + (.5 if i == 1 else 0) for i in range(3)], [rng.uniform(-1.6, 1.6), rng.uniform(-.4, 1.6), rng.uniform(-1.6, 1.6)], .3, .05, rng.choice(['fff2b8', 'cfe6f2']))
    coin = Actor(here, 0, item='minecraft:gold_nugget', scale=.4, start=round(pays + .1, 3), end=round(pays + .8, 3))
    coin.key(pays + .1, held_by={'actor': 3, 'bone': 'arm_r', 'offset': [0, -.62, -.12]})

    down = t0 + k * TICK
    shown(down, animation='attack.set_down'), seated(down, animation='misc.sit')
    for k in range(1, 13):
        glide([shore[0], .1, shore[2]], .12)
        if k % 2 == 0:
            shown(down + k * TICK), seated(down + k * TICK)
    off = down + .6
    free = [[math.floor(at[0]) + .5 + x, 0, math.floor(at[2]) + .5 + z] for x in range(-4, 5) for z in range(-4, 5)]
    f = math.radians(yaw)
    left = lambda p: -math.cos(f) * (p[0] - at[0]) + math.sin(f) * (p[2] - at[2])
    free = [p for p in free if not covers(at, yaw, p, .4) and math.hypot(p[0] - C[0], p[2] - C[2]) >= 4.4 and -6 < p[0] < 9 and -6 < p[2] < 7]
    to = min(free, key=lambda p: math.hypot(p[0] - at[0], p[2] - at[2]) + (.6 if left(p) < 0 else 0))
    print('set down at', [round(v, 2) for v in at], 'yaw', round(yaw), '-> beside it at', to)
    a = who.at
    who.do(off, 'misc.off')
    high, up, goes, far = .58, .36, 1, 0
    for k in range(1, 12):
        far += goes / 6.78
        goes *= .91
        high = max(0, high + up)
        up = (up - .08) * .98
        who.key(off + k * TICK, at=[a[0] + (to[0] - a[0]) * min(1, far), high, a[2] + (to[2] - a[2]) * min(1, far)], yaw=who.yaw)
    who.do(off + .75, IDLE).key(off + 1.25, at=who.at, yaw=toward(who.at, at))

    # a coin is a coin: it goes down again and lets them be
    dives = down + 1.0
    glide([shore[0], .1, shore[2]], .12)
    shown(dives, animation=IDLE)
    v, high = 0, at[1]
    for k in range(1, 40):
        v = max(-.26, v - .016)
        f = math.radians(yaw)
        at = [at[0] - math.sin(f) * .17, at[1] + v, at[2] - math.cos(f) * .17]
        pitch = min(56, pitch + 5)
        if k % 2 == 0:
            shown(dives + k * TICK)
        if k % 2 and at[1] > high - 2.2 and len(s.particles) < 61:
            for _ in range(2):
                s.puff(dives + k * TICK, [at[0] + rng.uniform(-.8, .8), .15, at[2] + rng.uniform(-.8, .8)], [rng.uniform(-.3, .3), .35, rng.uniform(-.3, .3)], .7, rng.uniform(.12, .22), 'f3f6f9')
        if at[1] < high - 3.3:
            break
    it.key(dives + (k + 1) * TICK, hidden=True)
    hear(dives + .7, 'regrow', 1, .6)
    who.do(dives + .9, 'misc.wave').do(dives + 2.7, IDLE)
    back = dives + 1.0                                                                        # Cloud.release
    print('the cloud is owed from', round(back - rains, 2), 'on; props.cloud has to say the same')
    for k in range(8):
        hear(back + .4 * k, 'regrow', .5, .9 + .04 * k)
    s.data['duration'] = end = round(back + 5.2, 1)
    cuts = [0, round(rains - .2, 2), round(sits + 1.0, 2), round(down - .5, 2), round(back, 2), end]
    s.data['shots'] = [{'from': a, 'to': b, **view} for a, b, view in zip(cuts, cuts[1:], ({'pitch': 34, 'zoom': 1.05}, {'pitch': 48, 'zoom': 1.35}, {}, {'pitch': 26, 'zoom': 1.3}, {'zoom': 1.3}))]
    hole = {(x, z): min(3, 4 - max(abs(x), abs(z))) for x in range(-3, 4) for z in range(-3, 4) if abs(x) + abs(z) <= 5}
    # where the blocks that go touch those that stay the picture has seams: a thread of cloud over each of them, before it rains and when everything is whole again
    for x, z in hole:
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if (x + dx, z + dz) in hole:
                continue
            mx, mz = x + .5 + dx / 2, z + .5 + dz / 2
            for t0, t1 in ((0, rains), (back + 3.9, end)):
                s.strips.append({'from': [mx - abs(dz) * .5, .012, mz - abs(dx) * .5], 'to': [mx + abs(dz) * .5, .012, mz + abs(dx) * .5], 'flat': True, 'width': .07, 'color': 'f2f5faff', 'start': round(t0, 3), 'end': round(t1, 3)})
    for y in range(4):
        for z in range(-6, 7):
            row, x = [], -6
            while x < 15:
                if hole.get((x, z), 0) > y:
                    x += 1
                    continue
                n = x
                while n < 15 and hole.get((n, z), 0) <= y:
                    n += 1
                s.data['blocks'].append({'block': 'frostbound:cloud_block', 'at': [x, -1 - y, z], 'size': [n - x, 1, 1], 'solid': False})
                x = n
    s.write(cloud, shade, it, who, coin)


if __name__ == '__main__':
    for name in sys.argv[1:] or ('stoat', 'nutcracker', 'sheep', 'ray'):
        globals()[name]()
