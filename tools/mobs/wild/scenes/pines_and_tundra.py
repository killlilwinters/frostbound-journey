"""The scenes of the Fir Hedgehog, the Hollow Carolers, the Parcel Goose and the Sackbearer, written out for Moblab.

    python tools/mobs/wild/scenes/pines_and_tundra.py [creature ...]

Times, ways and distances are those of the acts in the game."""
import math
import sys

from stage import Actor, IDLE, Stage, ease, flight, near, toward

RUST = {'jacket': '8c4a36', 'scarf': 'd9cfae', 'hair': '4a3020'}
MOSS = {'jacket': '4f6b4a', 'scarf': 'cfa95a', 'hair': '6b4a2c'}


def fir(x, z, high=5, floor=0):
    """A young fir with its needles down to the snow."""
    leaves, up = 'minecraft:spruce_leaves', floor + 1
    rows = [('minecraft:spruce_log', (x, floor, z), (1, high - 2, 1)), (leaves, (x, floor + high - 2, z), (1, 2, 1)), ('snow', (x, floor + high, z), (1, 1, 1))]
    rows += [(leaves, (x + i, up, z + j), (1, 1 if i and j else high - 3, 1)) for i in (-1, 0, 1) for j in (-1, 0, 1) if i or j]
    return rows + [('snow', (x + i, up + (1 if i and j else high - 3), z + j), (1, 1, 1)) for i in (-1, 0, 1) for j in (-1, 0, 1) if (i or j) and (i + 2 * j + x) % 3]


def turning(actor, t, to, ticks):
    """As Errand.turn does it: quick at first and then slower."""
    goal = near(actor.yaw, toward(actor.at, to))
    for k in range(ticks):
        off = goal - actor.yaw
        actor.do(t + k * .05, yaw=goal if abs(off) < 3 else actor.yaw + max(-16, min(16, off * .3)))


# ------------------------------------------------------------------------------------------------ the pines
def fir_hedgehog():
    high = lambda x: 3 if x < -1 else 2 if x < 1 else 1 if x < 3 else 0
    hill = [('snow_block', (-7, -1, -3), (16, 1, 9))]
    for x, wide in ((-7, 6), (-1, 2), (1, 2)):
        h = high(x)
        hill += [('snow_block', (x, 0, 0), (wide, h, 6))] + [('snow_block', (x, 0, -k), (wide, h - k, 1)) for k in (1, 2) if h > k]
    s = Stage('fir_hedgehog', 21, dict(yaw=-24, pitch=17, zoom=1), hill + fir(-5, 4, 5, 3) + fir(0, 4, 4, 2) + fir(6, 4, 5))
    it, who = Actor((-5.6, 3, 1.9), -60, mob='fir_hedgehog'), Actor((8.3, 0, 2.6), 80, player=True, skin=RUST)
    say = lambda t, what, volume=.8, pitch=1: s.hear(t, 'fir_hedgehog.' + what, volume, pitch)

    # it comes out of the trees, up to the edge
    t = it.go(0, 2.5, (-4.2, 3, .8), (-2.6, 3, .35), (-1.5, 3, .5), face=-90, clip=IDLE)
    t += .05
    it.do(t, 'misc.edge')
    say(t + .5, 'sniff', .7, 1.3), say(t + 1.5, 'sniff', .7, 1.1)
    t += 2.4
    it.do(t, 'misc.topple')
    say(t + .05, 'whoops', .9, 1.3)
    for k in range(5):
        s.puff(t + .55 + .1 * k, (-1.4 + .1 * (-1) ** k, 3.1, .5 + .25 * (-1) ** k), (.6 * (-1) ** k, 1.2, .5 * (-1) ** (k // 2)), .4, .1, gravity=4)
    t += 1.1

    # somebody comes along down there
    top = round(t - .04, 2)
    who.head['start'] = top
    who.at, who.yaw = [7.6, 0, 2.1], 75
    who.go(top, 2.6, (6.7, 0, 1.6), face=(-1, 0, .5), soft=.2)
    who.look(top, it)
    # down: the same sum as in FirHedgehog.roll
    it.do(t, 'misc.roll', while_moving='move.roll', distance_per_loop=2)
    x, y, fall, pace, rolled, ground, k = -1.5, 3.0, -.0784, .05, 0, True, 0
    while 6 - rolled >= .03:
        pace = min(pace + (.009 if ground else .018), .25, math.sqrt(.026 * (6 - rolled)))
        x, rolled = x + pace, rolled + pace
        floor, was = high(x - .375), ground
        y += fall
        ground = y <= floor
        if ground:
            y, fall = floor, 0
        fall = (fall - .08) * .98
        k += 1
        it.key(t + k * .05, at=(x, y, .5))
        if ground and not was:
            say(t + k * .05, 'thump', .5, 1.2)
            for j in range(4):
                s.puff(t + k * .05, (x, y + .1, .5), (1.2 * math.cos(j * 1.57 + .6), 1.4, 1.2 * math.sin(j * 1.57 + .6)), .4, .11, gravity=5)
        if k % 4 == 0:
            say(t + k * .05, 'roll', .7, 1.3 - k * .012)
    # whoever stands there takes a step back
    who.do(t + 1.2)
    who.go(t + 1.25, 2.4, (7.3, 0, 1.75), back=True, soft=.15)
    t += k * .05
    print('  rolled', round(rolled, 2), 'blocks in', k, 'ticks')
    cut = t
    it.do(t, 'misc.rest', while_moving=None)
    say(t, 'thump', .9, .8)
    t += 1.8
    # is there somebody in it?
    who.go(t - .9, 1.7, (6.35, 0, 1.55), face=it.at, soft=.25)
    it.do(t, 'misc.nose')
    say(t + 1.1, 'sniff', .6, 1.5), say(t + 1.6, 'sniff', .6, 1.5)
    who.do(t + .9, crouch=True)
    t += 2.6
    it.do(t, 'misc.burst')
    say(t + .05, 'out')
    for j in range(16):
        a = j * 2.4
        s.puff(t + .05 + .01 * (j % 5), (it.at[0] + .2 * math.cos(a), .4 + .03 * j, .5 + .2 * math.sin(a)), (2.2 * math.cos(a), 1.6 + .12 * j, 2.2 * math.sin(a)), .55, .1, gravity=7)
    who.do(t + .1, crouch=None)
    who.go(t + .12, 2.6, (6.85, 0, 1.75), back=True, soft=.12)
    t += 2.4
    it.do(t, 'misc.again')
    say(t + .25, 'again', .8, 1.2)
    turning(it, t + .6, (-1.5, 0, .5), 22)
    t += 2.7
    # and up it goes
    last = t
    it.do(t, IDLE)
    home = [it.at[0], 0, .5]
    t1 = it.go(t, 2.5, (2, 0, .75), (0, 0, .3), (-1.5, 0, .5), step=.1)
    turning(it, t1 + .05, (0, 0, .5), 20)
    for key in it.keys:
        if key['t'] > t:
            x = key['at'][0]
            up = lambda x: high(x - .375)
            key['at'][1] = round(sum(up(x + d) for d in (0, .06, .12, .18, .24)) / 5, 3)
    s.data['duration'] = round(t1 + 2.2, 1)
    s.data['shots'] = [{'from': 0, 'to': top}, {'from': top, 'to': round(cut + .5, 2)}, {'from': round(cut + .5, 2), 'to': round(last - .02, 2)}, {'from': round(last - .02, 2), 'to': s.data['duration']}]
    s.write(it, who)


SAGE, MAUVE, STRAW = '7f9a7c', '9a7f98', 'c4ae79'                                                     # one hears each voice in its own color


def hollow_caroler():
    s = Stage('hollow_caroler', 13, dict(yaw=-36, pitch=24, zoom=1), [('snow_block', (-9, -1, -3), (18, 1, 11)), ('snow_block', (7, 0, 1), (2, 1, 5)), ('snow_block', (8, 1, 2), (1, 1, 4)), ('snow_block', (-9, 0, 4), (2, 1, 2))]
              + fir(-6, 4, 6) + fir(3, 4, 6) + fir(-2, 6, 7))
    s.data['night'] = True
    row = [(-3.5, 0, -1.35), (-3.6, 0, .25), (-3.45, 0, 1.75)]
    three = [Actor(at, yaw, mob='hollow_caroler', variant=v) for at, yaw, v in (((-7.6, 0, -1.0), -100, 'low'), ((-8.2, 0, .9), -85, 'middle'), ((-7.3, 0, 2.6), -80, 'high'))]
    a, b = Actor((3.4, 0, 1.3), -60, player=True, skin=MOSS, offhand='minecraft:lantern'), Actor((4.3, 0, -.6), -75, player=True, skin=RUST, item='minecraft:iron_sword')
    say = lambda t, what, volume=1.0, pitch=1.0: s.hear(t, 'hollow_caroler.' + what, volume, pitch)

    # they come over the snow without a step
    a.go(0, 2.6, (4.1, 0, .6), face=None), b.go(0, 2.4, (4.7, 0, -1.4))
    b.look(0).look(.9, three[1]), a.look(0).look(.8, three[1])
    a.turn(1.05, 1.4, row[1]), b.turn(1.0, 1.4, row[1])
    there = max(one.go(.1 + .15 * k, 3.0, ((one.at[0] + row[k][0]) / 2, 0, (one.at[2] + row[k][2]) / 2 + (-.35, .3, .3)[k]), row[k], face=a.at, clip=IDLE, soft=.35) for k, one in enumerate(three))
    for one in three:
        one.do(there + .05)
    # all of them look at the sheet, and one voice after the other comes in
    page = there + .3
    for k, one in enumerate(three):
        one.do(page, 'misc.page')
        say(page + .45 + .02 * k, 'page', 1, .7 + .1 * k)
        if k:
            one.do(page + 1.2, IDLE)
        one.do(page + 1.2 * (k + 1), 'attack.sing')
        say(page + 1.2 * (k + 1), ('low', 'middle', 'high')[k], 1.4)
    chord = page + 5.0
    struck = chord + .5
    # the one knows what that is, and runs for the tree. The other one listens
    hid = page + 3.3
    b.go(page + 2.2, 4.6, (4.6, 0, .6), (5.7, 0, 2.4), (5.6, 0, 4.4), t1=hid + .3, soft=.2)
    b.turn(hid + .3, hid + .7, (0, 0, 3))
    b.look(page + 2.2).look(hid + .5, three[2])
    a.look(page + 1.3, three[0]).look(page + 2.6, three[1]).look(page + 3.8, three[2])
    a.put(page + 2.3, lookPitch=0)
    a.do(page + 3.9)
    a.go(page + 3.95, 1.1, (4.7, 0, .55), back=True, soft=.2)                                      # too late, and too slowly
    for k, (one, color) in enumerate(zip(three, (SAGE, MAUVE, STRAW))):
        first = page + 1.2 * (k + 1)
        for who, index, last in ((a, 3, struck), (b, 4, hid)):
            if first + .3 > last:
                continue
            on = [dict(t=round(first + .3, 3), color=color + 'c0', width=.05)] + [dict(t=round(t, 3), color=color + ('78' if n % 2 else 'd0'), width=.05) for n, t in enumerate(first + .3 + .4 * j for j in range(1, 12)) if t < min(last, chord) - .1]
            if last == struck:
                on += [dict(t=round(chord + .25, 3), color=color + 'ff', width=.12)]
            s.strips.append({'from': {'actor': k, 'bone': 'jaw', 'offset': [0, .05, -.1]}, 'to': {'actor': index, 'bone': 'body', 'offset': [0, -.1, 0]}, 'width': .02, 'color': color + '00', 'sag': .12, 'start': round(first, 3), 'end': round(last, 3),
                             'keys': on})
            for n in range(5):                                                                     # a third of a ring round their feet
                c, d = (2 * math.pi * (k / 3 + (n + e) / 15) for e in (0, .92))
                s.strips.append({'from': {'actor': index, 'offset': [round(.9 * math.cos(c), 3), .04, round(.9 * math.sin(c), 3)]}, 'to': {'actor': index, 'offset': [round(.9 * math.cos(d), 3), .04, round(.9 * math.sin(d), 3)]}, 'flat': True,
                                 'width': .1, 'color': color + '00', 'start': round(first + .06 * n, 3), 'end': round(last, 3), 'keys': [dict(t=round(first + .06 * n + .25, 3), color=color + 'f0')]})
    # breath, and then all three at once
    for k, one in enumerate(three):
        one.do(chord, 'attack.chord')
        say(chord, 'chord', 1, .8 + .2 * k)
        mouth, breast = (one.at[0] + .35, 1.65, one.at[2]), (a.at[0], 1.1, a.at[2])
        for n in range(5):
            f = [mouth[i] + .12 * ((n * (i + 2)) % 3 - 1) for i in range(3)]
            s.puff(chord + .3 + .025 * n, f, [(breast[i] - f[i]) / .22 for i in range(3)], .2, .17)
        one.do(chord + 1.4, IDLE)
    a.do(struck - .02)
    a.look(struck)
    way = near(0, 0), a.at[0] - three[1].at[0], a.at[2] - three[1].at[2]
    far = math.hypot(way[1], way[2])
    v = [.9 * way[1] / far, .4, .9 * way[2] / far]
    a.do(struck, hurt=True, gait=False)
    s.hear(struck, 'minecraft:entity.player.hurt')
    for n in range(14):
        s.puff(struck + .01 * n, (a.at[0] + .3 * math.cos(n * 2.4), .5 + .09 * n, a.at[2] + .3 * math.sin(n * 2.4)), (1.4 * math.cos(n * 2.4) + 1.5, .9, 1.4 * math.sin(n * 2.4)), .6, .09, gravity=2)
    at, landed = list(a.at), None
    for k in range(1, 16):                                                                         # thrown as the game throws, as far as the bank of snow
        at = [at[i] + v[i] for i in range(3)]
        if at[0] > 6.7:
            at[0], v[0] = 6.7, 0
        if at[1] <= 0:
            at[1] = 0
            landed = landed or struck + k * .05
        v = [v[0] * (.546 if at[1] == 0 else .91), 0 if at[1] == 0 else (v[1] - .08) * .98, v[2] * (.546 if at[1] == 0 else .91)]
        a.do(struck + k * .05, at=at, pitch=-min(20, 5 * k))
    s.hear(landed, 'minecraft:entity.player.small_fall')
    a.do(landed + .2, lie=True, pitch=0)
    a.do(landed + 1.1, lie=None, crouch=True)
    a.do(landed + 1.6, crouch=None, gait=True)
    a.turn(landed + 1.65, landed + 2.0, three[1].at).look(landed + 1.5, three[1])
    # it is quiet. The other one comes to help
    b.look(landed + .3, a)
    t = b.go(landed + .4, 4.2, (5.6, 0, 3.1), (5.0, 0, 1.1), face=three[1].at)
    b.look(t + .3, a).look(t + 1.0, three[1])
    s.data['duration'] = round(t + 2.3, 1)
    s.data['shots'] = [dict(zip(('from', 'to', 'crop'), v)) for v in ((0, round(page, 2), [0, .16, 1, .64]), (round(page, 2), round(page + 2.1, 2), [.02, .21, .5, .32]), (round(page + 2.1, 2), s.data['duration'], [0, .16, 1, .64]))]
    s.write(*three, a, b)


# ------------------------------------------------------------------------------------------------ the tundra
def parcel_goose():
    """All of it without a pause, as the acts follow each other: 48, 50, 48, 24, 36, 32, 48 and 46 ticks."""
    s = Stage('parcel_goose', 25, dict(yaw=22, pitch=20, zoom=1), [('snow_block', (-6, -1, -4), (15, 1, 9)), ('snow_block', (-6, 0, 3), (5, 1, 2)), ('snow_block', (-6, 1, 4), (3, 1, 1)),
              ('frostbound:green_gift_block', (-3, 0, 2), (1, 1, 1)), ('frostbound:gold_gift_block', (6, 0, 3), (1, 1, 1))] + fir(3, 4, 6))
    say = lambda t, what, volume=.7, pitch=1.0: s.hear(t, 'parcel_goose.' + what, volume, pitch)
    goose = Actor((-5.0, 0, .9), -80, mob='parcel_goose')

    def snow(t, n, at):
        for k in range(n):
            a = k * 2.4 + t
            s.puff(t + .01 * k, (at[0] + .2 * math.cos(a), .1, at[2] + .2 * math.sin(a)), (.8 * math.cos(a), 1.1, .8 * math.sin(a)), .35, .08, gravity=5)
    # here? No
    t = goose.go(0, 3.0, (-3.8, 0, .35), (-2.7, 0, .3), clip=IDLE, soft=.25)
    goose.do(t, 'misc.inspect')
    first = t
    say(t + .7, 'mutter'), say(t + 1.7, 'mutter', .7, .85)
    # here
    t = goose.go(t + 2.4, 3.0, (-1.4, 0, -.35), (.2, 0, -.5), (1.2, 0, -.3), face=-90, clip=IDLE, soft=.25)
    goose.do(t, 'misc.tread')
    for k in range(4):
        say(t + .25 * (k + 1), 'tread', .6, 1.1 + .05 * k), snow(t + .25 * (k + 1), 3, goose.at)
    t += 2.5
    goose.do(t, 'misc.lay')
    say(t + .7, 'mutter', .6, 1.2)
    out = t + 1.5
    say(out, 'lay', .9), snow(out + .3, 6, (goose.at[0] - .7, 0, goose.at[2]))
    parcel = Actor((goose.at[0] - .7, 0, goose.at[2]), 90, mob='goose_parcel', variant='green', scale=.001)
    parcel.do(out - .01, scale=.001).do(out, 'misc.land', scale=1).do(out + .9, IDLE)
    # round to have a look at it: the sum of ParcelGoose.onAct
    t += 2.4
    goose.do(t, 'misc.turn')
    x = goose.at[0]
    for k in range(3, 21):
        u = (k - 3) / 17
        goose.do(t + (k + 1) * .05, at=(x + .25 * (k - 2) / 18, 0, goose.at[2]), yaw=-90 + 180 * ease(u) if k < 20 else 90)
        if k % 5 == 0:
            say(t + k * .05, 'tread', .4, 1.3)
    for clip, long, sounds in (('misc.pride', 1.8, [(.6, 'pride', 1, 1)]), ('misc.notice', 1.6, [(.8, 'mutter', .6, .75)]), ('misc.tug', 2.4, [(.5, 'tug', .8, 1.0), (1.1, 'tug', .8, 1.12), (1.35, 'tug', .8, 1.17)]), ('misc.snub', 2.3, [(1.5, 'huff', .9, 1)])):
        t += 1.2 if clip == 'misc.pride' else 0
        goose.do(t, clip)
        if clip == 'misc.tug':
            parcel.do(t, 'misc.tug').do(t + 2.3, 'misc.spoiled')
        for d, what, volume, pitch in sounds:
            say(t + d, what, volume, pitch)
        t += long
    # it was never here
    off = t
    t = goose.go(t, 3.0, (2.6, 0, -1.3), (4.6, 0, -1.6), (7.0, 0, -.6), clip=IDLE, soft=.25)
    goose.do(t + .05)
    # and somebody finds it
    one = Actor((-3.9, 0, .95), -80, player=True, skin=RUST)
    one.head['start'] = round(off, 3)
    t = one.go(off + .3, 3.6, (-2.2, 0, .55), (-.3, 0, .45), face=parcel.at, soft=.35)
    one.look(off, goose).look(off + 1.3, parcel.at)
    one.do(t + .15, crouch=True).do(t + .6, swing=True)
    opens = t + .7
    parcel.do(opens, 'misc.open').do(opens + .59, scale=1).do(opens + .6, scale=.001)
    say(opens, 'unwrap', .9)
    for k in range(9):
        a = k * 2.4
        s.puff(opens + .3, (parcel.at[0] + .1 * math.cos(a), .4, parcel.at[2] + .1 * math.sin(a)), (.9 * math.cos(a), 1.9, .9 * math.sin(a)), .7, .09, color='e9e4d3', gravity=5)
    one.do(opens + .75, swing=False, item='frostbound:gingerbread_cookie').do(opens + 1.0, crouch=False)
    one.look(opens + 1.1, goose)
    s.data['duration'] = round(opens + 2.6, 1)
    turned, small = round(first + 2.4, 2), {'crop': [0, .12, 1, .75], 'zoom': .93}
    s.data['shots'] = [{'from': 0, 'to': turned, **small, 'zoom': .8}, {'from': turned, 'to': round(out - 1.5, 2), 'crop': [0, .12, 1, .75]}, {'from': round(out - 1.5, 2), 'to': round(off, 2), **small}, {'from': round(off, 2), 'to': s.data['duration'], 'crop': [0, .12, 1, .75]}]
    s.write(goose, parcel, one)


def sackbearer():
    """At night. It comes out of the dark, opens its sack, has one of the two and carries them off; the other one runs after it."""
    s = Stage('sackbearer', 20, dict(yaw=24, pitch=18, zoom=1), [('snow_block', (-11, -1, -4), (20, 1, 10)), ('snow_block', (-11, 0, 4), (7, 1, 2)), ('snow_block', (-10, 1, 5), (4, 1, 1)),
              ('frostbound:red_gift_block', (6, 0, 2), (1, 1, 1)), ('frostbound:gold_gift_block', (7, 0, 1), (1, 1, 1)), ('frostbound:green_gift_block', (7, 0, 2), (1, 1, 1))] + fir(-1, 4, 6) + fir(5, 4, 5))
    s.data['night'] = True
    say = lambda t, what, volume=1.0, pitch=1.0: s.hear(t, 'sackbearer.' + what, volume, pitch)
    it = Actor((-4.6, 0, .9), -75, mob='sackbearer')
    a, b = Actor((2.8, 0, .1), -70, player=True, skin=MOSS, offhand='minecraft:lantern'), Actor((5.3, 0, -.4), -140, player=True, skin=RUST, item='minecraft:iron_sword')
    # it comes, not fast. They look at the presents
    t = it.go(0, 2.7, (-2.4, 0, .5), (-.4, 0, .1), face=a.at, clip=IDLE, soft=.3)
    a.look(0, (6.5, .5, 2.4)).look(t - .5, it), b.look(0, (6.5, .5, 2.4)).look(t + .3, it)
    a.do(0).turn(t - .4, t + .1, it.at), b.do(0).turn(t + .4, t + .9, it.at)
    # so much fits into it. The edges are on the ground from the sixth tick, and thick as soon as it has made up its mind
    begin = t
    it.do(t, 'attack.open')
    say(t, 'untie', 1.2, .7), say(t + 1.0, 'untie', 1.2, .5)
    way = toward(it.at, a.at)
    def ground(turn, far): return [it.at[0] - math.sin(math.radians(way + turn)) * far, .05, it.at[2] - math.cos(math.radians(way + turn)) * far]
    corner, left, right = ground(0, .3), ground(32, 4.6), ground(-32, 4.6)
    for p, q in ((corner, left), (corner, right), (left, right)):
        for k in range(8):
            u, v = ([p[i] + (q[i] - p[i]) * (k + e) / 8 for i in range(3)] for e in (0, .6))
            s.strips.append({'from': [round(x, 3) for x in u], 'to': [round(x, 3) for x in v], 'flat': True, 'width': .06, 'color': '7fa3b800', 'start': round(t + .3, 3), 'end': round(t + 1.85, 3),
                             'keys': [dict(t=round(t + .5, 3), color='7fa3b8b0', width=.06), dict(t=round(t + 1.0, 3), color='7fa3b8b0', width=.06), dict(t=round(t + 1.1, 3), color='5f8ba6ff', width=.15)]})
    # one steps back, but not far enough. The other one gets away
    a.do(t + .9)
    a.go(t + .95, 1.0, (a.at[0] + .55, 0, a.at[2]), back=True, soft=.2)
    b.go(t + 1.25, 3.4, (6.0, 0, -1.6), back=True, soft=.15)
    # the lunge: a step of .36 in every tick from the third to the tenth, until somebody is there
    t += 1.8
    it.do(t, 'attack.lunge')
    for k in range(3, 11):
        if math.dist(it.at, a.at) < 1.9:
            break
        far = math.dist(it.at, a.at)
        it.do(t + k * .05, at=[it.at[i] + (a.at[i] - it.at[i]) / far * .36 for i in range(3)])
    caught = t + k * .05
    print('  caught in tick', k, 'of the lunge')
    a.do(caught, hurt=True, gait=False, pitch=0, scale=1)
    say(caught, 'catch', 1.2, .7), s.hear(caught, 'minecraft:entity.player.hurt')
    here, ahead = list(a.at), [(a.at[i] - it.at[i]) / math.dist(it.at, a.at) for i in range(3)]
    mouth = [it.at[i] + ahead[i] + (1.1 if i == 1 else 0) for i in range(3)]
    for k in range(1, 9):                                                                          # as Sackbearer.seen
        seen = 1 - (k / 8) ** 2
        a.do(caught + k * .05, at=[mouth[i] + (here[i] - mouth[i]) * (1 - k / 8 if i == 1 else seen) for i in range(3)], pitch=-24 * k / 8, scale=.2 + .8 * seen if k < 8 else .001)
    for k in range(6):
        s.puff(caught + .02 * k, (mouth[0] + .1 * k - .3, 1.1, mouth[2] + .12 * (k % 3) - .1), (.7 * (-1) ** k, 1.2, .5), .5, .09, color='6b5238', gravity=5)
    a.do(caught + .45, hurt=False)
    b.look(caught, it)
    t += .7
    it.do(t, 'misc.sling')
    t += 1.0
    # away with it, as fast as it goes
    it.do(t, 'misc.carry')
    gone = t
    t = it.go(t, 4.5, (it.at[0] - .3, 0, -1.3), (-1.8, 0, -1.6), (-4.6, 0, -.7), (-7.0, 0, .3), soft=.2)
    for k in range(4, round((t - gone) * 20), 11):
        say(gone + k * .05, 'kick', .7, .8 + .1 * (k % 3))
    b.turn(caught + .3, caught + .7, it.at)
    b.go(gone + .35, 4.3, (3.4, 0, -1.5), (-.4, 0, -1.9), (-3.6, 0, -1.7), face=(-7.6, 0, .4), soft=.3)
    # far enough
    tip = max(t, gone + .65)
    it.do(tip, 'misc.tip')
    out = tip + .7
    say(out - .15, 'tip', 1, .8)
    ahead = [-math.sin(math.radians(it.yaw)), 0, -math.cos(math.radians(it.yaw))]
    at = [it.at[0] + ahead[0] * 1.25, .7, it.at[2] + ahead[2] * 1.25]
    a.do(out - .05, at=at, yaw=it.yaw + 180, scale=.001, pitch=0)
    v = [ahead[0] * .16, .05, ahead[2] * .16]
    for k in range(0, 13):                                                                         # the way the game lets somebody fall who is let go there
        u = min(1, k / 6)
        a.do(out + k * .05, at=at, scale=.2 + .8 * u * (2 - u), pitch=-min(60, 12 * k))
        at = [at[i] + v[i] for i in range(3)]
        if at[1] <= 0:
            at[1] = 0
        v = [v[0] * (.546 if at[1] == 0 else .91), (v[1] - .08) * .98, v[2] * (.546 if at[1] == 0 else .91)]
    s.hear(out + .3, 'minecraft:entity.player.small_fall')
    for k in range(12):
        s.puff(out + .3 + .02 * k, (a.at[0] + .3 * math.cos(k * 2.4), .3, a.at[2] + .3 * math.sin(k * 2.4)), (.6 * math.cos(k * 2.4), .5, .6 * math.sin(k * 2.4)), .8, .08, color='dff0f6')
    a.do(out + .65, lie=True, pitch=0)
    a.do(out + 1.7, lie=None, crouch=True)
    a.do(out + 2.3, crouch=None, gait=True)
    a.look(out + 2.2, it)
    a.go(out + 2.4, 1.3, (a.at[0] - .7, 0, a.at[2] - .3), back=True, face=it.at, soft=.2)
    t = tip + 1.7
    it.do(t, IDLE)
    t = out + 3.2
    b.look(out, a).look(out + 2.4, it)
    b.do(out + .5)
    b.go(out + .7, 2.4, (-4.4, 0, -1.4), (-5.0, 0, -.6), face=it.at, soft=.3)
    s.data['duration'] = round(t + 1.2, 1)
    cuts = [0, round(begin, 2), round(gone, 2), round(tip, 2), s.data['duration']]
    s.data['shots'] = [{'from': u, 'to': v, 'crop': [0, .13, 1, .74]} for u, v in zip(cuts, cuts[1:])]
    s.data['shots'][1].update(yaw=-32, zoom=.92, crop=[0, .15, 1, .74])                                                         # from here one looks into it
    print('  opens', round(begin, 2), 'caught', round(caught, 2), 'carries', round(gone, 2), 'tips', round(tip, 2), 'out', round(out, 2))
    s.write(it, a, b)


ALL = {f.__name__: f for f in (fir_hedgehog, hollow_caroler, parcel_goose, sackbearer)}

if __name__ == '__main__':
    for name in sys.argv[1:] or ALL:
        ALL[name]()
