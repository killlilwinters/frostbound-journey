"""The scenes of the Tonic Toad, the Bog Distiller, the Pipe Ferret, the Fitter, the Patchwork Lamb and the Coverlet, written out for Moblab.

    python tools/mobs/wild/scenes/bog_gorge_downs.py [creature ...]

Times, ways and distances are those of the acts in the game."""
import math
import sys

from stage import Actor, IDLE, Stage, curve, flight, near, toward

GOLD = {'jacket': 'b98a3c', 'scarf': 'd9d2c0', 'hair': '5a3a26'}
TEAL = {'jacket': '3f7f7a', 'scarf': 'e8e0cf', 'hair': '2f2620'}
SWORD, SHIELD = 'minecraft:iron_sword', 'minecraft:shield'


# ------------------------------------------------------------------------------------------------ the gorge
def ledge(x0=-8, x1=9, z0=-4, z1=5):
    """An inspection ledge: snow, the wall of the gorge behind it, a pipe along the wall."""
    w, d = x1 - x0, z1 - z0
    return [('snow_block', (x0, -1, z0), (w, 1, d)), ('stone', (x0, 0, z1), (w, 1, 1)), ('stone', (x0, 1, z1), (3, 2, 1)), ('andesite', (x0 + 3, 1, z1), (4, 1, 1)), ('stone', (x1 - 4, 1, z1), (4, 2, 1)), ('snow_block', (x0 + 3, 2, z1), (2, 1, 1)),
            ('snow_block', (x0, 3, z1), (3, 1, 1)), ('snow_block', (x1 - 4, 3, z1), (4, 1, 1))]


def the_fitter():
    s = Stage('the_fitter', 18.4, dict(yaw=-32, pitch=18, zoom=1), ledge() + [
        ('frostbound:copper_pipe_joint', (-1, 0, 2), (1, 1, 1)), ('frostbound:copper_pipe_joint', (0, 0, 2), (1, 1, 1)), ('frostbound:glass_fluid_pipe_item', (0, 0, 3), (1, 1, 1)), ('frostbound:copper_pipe_joint', (0, 0, 4), (1, 1, 1))])
    full = 66.0                                                                                       # what is on the gauge
    it, a, b = Actor((-5.6, 0, .9), -90, mob='the_fitter'), Actor((-1.9, 0, 0), 90, player=True, skin=GOLD, item=SWORD), Actor((1.2, 0, 1.0), 75, player=True, skin=TEAL, item=SWORD)
    state = {'clip': IDLE, 't': 0.0, 'still': False}

    def clip(p): return '%s+%s@%.2f' % (state['clip'], 'gauge.needle' if state['still'] else 'gauge.full', p / 100)

    def act(t, name, still=False, p=None, **what):
        state.update(clip=name, t=t, still=still)
        it.do(t, clip(full if p is None else p), offset=0 if name != IDLE else round(t % 4, 3), **what)

    def gauge(t0, t1, p0, p1, step=.5):
        """The needle goes from here to there; the clip goes on underneath."""
        rows = []
        n = max(1, round((t1 - t0) / step))
        for k in range(1, n + 1):
            t = t0 + (t1 - t0) * k / n
            rows.append((t, dict(animation='%s+%s@%.2f' % (state['clip'], 'gauge.needle' if state['still'] else 'gauge.full', (p0 + (p1 - p0) * k / n) / 100), offset=round((t - state['t']) if state['clip'] != IDLE else t % 4, 3), blend=0)))
        return rows

    def mixin(rows):
        for t, what in rows:
            it.put(t, **what)

    hiss = lambda t, red: (s.hear(t, 'the_fitter.whistle', .8 if red else .5, 1.1 if red else 1), [s.puff(t + .06 * k, (it.at[0] - .55 + .1 * k, 1.2, it.at[2] + .12 * (-1) ** k), (-.5 - .2 * k, .5 + .2 * k, .12 * (-1) ** k), .6, .13) for k in range(3 if red else 2)])

    # it comes along the ledge, and the needle is not far from the red any more
    act(0, IDLE)
    t = it.go(0, 2.3, (-4.4, 0, .45), (-3.45, 0, .1), face=(-1.9, 0, 0), clip=clip(full))
    mixin(gauge(.0, t - .1, 66, 65 + t * 10))
    for k in range(3):
        s.hear(.25 + .45 * k, 'the_fitter.step', .5)
    a.look(0, it)
    b.look(0, it)
    # over the shoulder, and down
    full = 66 + t * 10
    act(t, 'wrench.swing')
    s.hear(t + .45, 'the_fitter.swing', .9)
    hit = t + .55
    a.do(hit - .05).do(hit, hurt=True)
    way = (.27, .34, -.03)
    a.throw(hit, way)
    s.hear(hit, 'minecraft:entity.player.hurt')
    a.at = flight(a.at, way, .85)
    a.do(hit + .85)
    t2 = t + 1.1
    act(t2, IDLE, p=full + 11)
    it.go(t2, 1.9, (-2.75, 0, 0), face=(0, 0, 0), clip=clip(full + 11))
    # and gets one back. That was one too many: every blow from the front makes it worse
    at = a.go(hit + .9, 3.4, (-.9, 0, -.05), face=(-3, 0, 0), soft=.12)
    a.put(at + .02, swing=True)
    s.hear(at + .1, 'minecraft:entity.player.attack.strong')
    s.hear(at + .12, 'the_fitter.hurt')
    it.put(at + .14, hurt=True)
    strain = at + .2
    full = 100
    act(strain, 'steam.strain', True)
    where = list(it.at)
    for k, g in enumerate((0, .7, 1.35)):
        s.hear(strain + g, 'the_fitter.strain', 1, .9 + .13 * k)
    for g in range(5):
        s.hear(strain + g * .4, 'the_fitter.whistle', .9, 1.2 + g * .1)
    s.ring(strain, strain + 2.05, where, 5)
    # the one with the sword cannot believe it, and then runs too late; the other one knows a place
    a.do(strain + .3)
    a.go(strain + .3, 1.6, (-.2, 0, -.1), back=True, soft=.15)
    a.do(strain + .97)
    a.look(strain + 1.45)
    a.go(strain + 1.45, 5, (.6, 0, -.3), (1.6, 0, -.5), t1=strain + 2.2, soft=.25)
    b.do(strain + .45).look(strain + .5)
    there = b.go(strain + .5, 4, (1.75, 0, 1.6), (1.5, 0, 2.6), soft=.2)
    b.do(there + .05, crouch=True, yaw=toward(b.at, where)).look(there + .3, it)
    # everything at once, on all sides
    boom = strain + 2
    act(boom, 'steam.burst', True)
    mixin(gauge(boom + .25, boom + .6, 75, 0, .1))
    s.hear(boom + .05, 'the_fitter.burst', 1.6)
    for k in range(22):
        c = 2 * math.pi * k / 22
        s.puff(boom + .04, (where[0] + .5 * math.cos(c), .5 + k % 4 * .4, where[2] + .5 * math.sin(c)), (math.cos(c) * 7.5, .4, math.sin(c) * 7.5), .62, .3)
    cut = [k for k in a.keys if k['t'] <= boom + .1]
    a.keys, a.at, a.yaw = cut, list(cut[-1]['at']), cut[-1]['yaw']
    far = math.hypot(a.at[0] - where[0], a.at[2] - where[2])
    way = ((a.at[0] - where[0]) / far * .7, .32, (a.at[2] - where[2]) / far * .7)
    a.throw(boom + .12, way, hurt=True, pitch=-18)
    s.hear(boom + .12, 'minecraft:entity.player.hurt')
    a.at = flight(a.at, way, .95)
    a.key(boom + .5, pitch=-60)
    a.do(boom + 1.07, lie=True, pitch=0)
    s.hear(boom + .62, 'minecraft:entity.player.small_fall')
    a.do(boom + 1.7, lie=None, crouch=True)
    a.do(boom + 2.1, crouch=None)
    # now it is an empty suit on two legs, for two seconds
    slack = boom + 1
    act(slack, 'steam.drained', True, 0)
    s.hear(slack + 1.35, 'the_fitter.fill', .8)
    a.turn(boom + 2.15, boom + 2.6, where).look(boom + 1.8, it)
    b.do(slack + .7, crouch=None, yaw=toward(b.at, where))
    wake = slack + 2
    act(wake, IDLE, p=0)
    # the one keeps it busy, with a shield, from the front, and the other one goes round
    a.put(wake - .5, offhand=SHIELD)
    a.go(wake - .35, 3.6, (3, 0, -.5), (1.35, 0, 0), face=where)
    met = it.go(wake + .05, 2.3, (-1.4, 0, 0), (-.35, 0, 0), face=(1.3, 0, 0), clip=clip(0))
    p = lambda t: (t - wake) * 10 + 9 * sum(1 for h in hits if t >= h)
    hits = [met - .05, met + 1.15, met + 2.3, met + 2.95]
    s2 = met + .02
    behind = b.go(wake + .1, 2.3, (1.9, 0, 1.4), (.2, 0, 1.2), (-2.2, 0, 1.7), (-2.9, 0, .8), (-2.35, 0, .1), face=(0, 0, 0), t1=met + 2.3)
    a.do(hits[0], swing=True)
    act(s2, 'wrench.swing', p=p(s2))
    a.do(s2 + .2, use='block')
    a.do(s2 + .55)
    a.do(s2 + .62, at=(a.at[0] + .22, 0, a.at[2]))
    s.hear(s2 + .45, 'the_fitter.swing', .9)
    s.hear(s2 + .56, 'minecraft:item.shield.block')
    a.do(s2 + .95, use=None)
    a.do(hits[1], at=(1.3, 0, 0), swing=True)
    s3 = met + 1.35
    act(s2 + 1.1, IDLE, p=p(s2 + 1.1))
    act(s3, 'wrench.swing', p=p(s3))
    s.hear(s3 + .45, 'the_fitter.swing', .9)
    a.go(s3 + .22, 4.2, (2.45, 0, -.1), back=True, soft=.1)                                             # this time it steps back, and the wrench goes past
    act(s3 + 1.1, IDLE, p=p(s3 + 1.1))
    a.go(s3 + .62, 3.4, (1.75, 0, 0), face=(-.3, 0, 0), soft=.12)
    for h in hits[2:]:
        a.put(h, swing=True)
    it.go(s3 + 1.15, 1.6, (.1, 0, 0), face=(1.7, 0, 0), clip=clip(p(s3 + 1.15)))
    for h in hits:
        s.hear(h + .1, 'minecraft:entity.player.attack.strong')
        s.hear(h + .12, 'the_fitter.hurt')
        mixin([(h + .1, dict(hurt=True))])
    turn = met + 3.4
    state.update(clip=IDLE, still=False)
    rows, k = [], met + 2.75
    while k < turn - .05:
        rows.append((k, dict(animation=clip(p(k)), offset=round(k % 4, 3), blend=0)))
        k += .25
    mixin(rows)
    state['clip'] = IDLE
    it_at = it.at
    for h in (met + 2.0, met + 2.75):
        it.at = [-.3, 0, 0]
        hiss(h, h > met + 2.6)
    it.at = it_at
    # the wheel
    b.look(behind + .1, (0, 1.05, 0))
    b.go(turn - .35, 3, (-1.55, 0, .05), face=(0, 0, 0), soft=.1)
    b.put(turn - .1, swing=True)
    s.hear(turn, 'the_fitter.valve', 1.4)
    s.hear(turn, 'minecraft:entity.player.attack.strong')
    full = p(turn)
    act(turn, 'steam.jet', True, full, hurt=True)
    x = it.at[0]
    for n, on in enumerate((.1, .24, .38, .48, .54, .56, .54, .48, .4, .32, .24, .16, .1, .06)):
        x += on
        it.do(turn + (n + 1) * .05, at=(x, 0, it.at[2]))
    mixin(gauge(turn + .25, turn + .65, full * .6, 0, .1))
    a.do(turn - .12)
    a.go(turn - .1, 4.6, (2.0, 0, -1.1), (2.6, 0, -1.75), soft=.1, face=(3.6, 0, 0))
    for k in range(6):
        s.puff(turn + .1 + k * .09, (it_at[0] - .6 + k * .5, 1.2, 0), (-3 - k % 2, .5, (-1) ** k * .5), .5, .28)
    down = turn + .8
    s.hear(turn + .7, 'the_fitter.fall', 1.2)
    act(down, 'steam.tipped', True, 0)
    for k in range(6):
        c = 2 * math.pi * k / 6
        s.puff(down, (x + 1.2 + .5 * math.cos(c), .15, .5 * math.sin(c)), (math.cos(c) * 1.3, .3, math.sin(c) * 1.3), .5, .16, 'f4f7f8')
    # there it lies. They look at it, and at each other
    face = (x + .9, .3, 0)
    a.look(down + .3, face)
    b.look(turn + .2, it)
    b.go(down + .3, 3, (.6, 0, -.3), (1.9, 0, -1.2), face=face)
    b.look(down + 1.6, face)
    a.look(down + 1.9, b)
    b.look(down + 2.1, a)
    a.look(down + 2.8, face)
    b.look(down + 2.8, face)
    # and then it gets up again
    a.go(down + 3.1, 1.6, (a.at[0] - .2, 0, -2.7), back=True)
    b.go(down + 3.2, 1.6, (b.at[0] - .9, 0, -1.7), back=True)
    act(down + 4, IDLE, p=0)
    for one in (a, b):
        one.look(down + 3.8, it)
    it.do(down + 4.2)
    it.do(down + 4.9, yaw=toward(it.at, a.at))
    s.data['duration'] = round(down + 5.6, 2)
    s.write(it, a, b)


def pipe_ferret():
    pipe = [('frostbound:copper_pipe_joint', (2, 0, 0), (1, 1, 1)), ('frostbound:copper_pipe_joint', (2, 0, -5), (1, 1, 1)), ('frostbound:glass_fluid_pipe_item', (2, 0, -4), (1, 1, 4), dict(solid=False))]
    s = Stage('pipe_ferret', 25, dict(yaw=46, pitch=25, zoom=1.25), [('snow_block', (-5, -1, -7), (10, 1, 10)), ('stone', (3, 0, 1), (2, 1, 2)), ('stone', (2, 0, 2), (1, 1, 1)), ('snow_block', (3, 1, 1), (2, 1, 2)), ('spruce_log', (4, 0, -5), (1, 2, 1)), ('spruce_leaves', (3, 2, -6), (2, 1, 3)), ('spruce_leaves', (4, 3, -5), (1, 1, 1)), *pipe])
    one, two = Actor((-1.7, 0, -1.6), -150, mob='pipe_ferret', width=.4), Actor((-3.6, 0, -4.6), -60, mob='pipe_ferret', width=.4)
    hatch, out = (1.5, 0, .5), (1.5, 0, -4.5)
    hear = lambda t, what, v=.8, p=1: s.hear(t, 'pipe_ferret.' + what, v, p)
    # it knows every hatch there is
    t = one.go(.2, 3.2, (-1.3, 0, -.2), (.4, 0, .55), hatch, face=(2.5, 0, .5), clip=IDLE)
    t += .15
    one.do(t, 'pipe.sniff', yaw=-90)
    hear(t + .3, 'sniff'), hear(t + 1.15, 'hatch')
    two.do(1.2)
    two.go(1.2, 1.6, (-3.2, 0, -3.2), (-2.6, 0, -2.6), face=hatch)                                  # the other one has seen that, and comes nearer
    q = t + 2
    one.do(q, 'pipe.squeeze')
    hear(q + .6, 'squeeze'), hear(q + 1.3, 'squeeze', .8, 1.15)
    for k in range(6):
        hear(q + 1 + k * .22, 'kick', .4, .9 + k % 3 * .1)
    st = q + 2.5
    one.do(st, 'pipe.stuck')
    hear(st + .2, 'stuck', .6)
    # somebody has to pull
    p = two.go(st + .1, 3.0, (-1.8, 0, -.5), (-.6, 0, .45), (.3, 0, .5), face=hatch) + .1
    two.do(p, 'pipe.pull', yaw=-90)
    one.do(p, 'pipe.tugged')
    for k, g in enumerate((.35, 1.05, 1.8)):
        hear(p + g, 'tug', .7, .95 + .1 * k)
    hear(p + 2.35, 'pop', 1)
    f = p + 2.7
    one.do(f, 'pipe.tumble')
    two.do(f, 'pipe.tumble_over')
    for who, a, b, n in ((one, 1.5, .5, 13), (two, .3, -1.5, 18)):
        for k in range(1, n + 1):
            u = k / n
            who.key(f + k * .05, at=(a + (b - a) * (1 - (1 - u) * (1 - u * .6)), 0, .5), gait=False)
        hear(f + n * .05, 'thump', .8, 1 if who is one else .85)
        for k in range(5):
            c = 2 * math.pi * k / 5
            s.puff(f + n * .05, (b + .3 * math.cos(c), .1, .5 + .4 * math.sin(c)), (math.cos(c) * .7, .5, math.sin(c) * .7), .4, .09)
    one.do(f + 2.3, 'pipe.shake', gait=None)
    two.do(f + 2.6, 'pipe.shake', gait=None)
    hear(f + 2.5, 'shake', .7)
    # and once more, with a run-up
    g = f + 4.3
    one.do(g, IDLE)
    two.do(g + .3, IDLE)
    d = one.go(g, 2.6, hatch, face=(2.5, 0, .5)) + .05
    one.do(d, 'pipe.dive', yaw=-90)
    hear(d + .45, 'pop', .8, 1.3)
    r = d + .8
    blocks = [(2.5, .24, .5 - k) for k in range(6)]
    one.do(r, 'pipe.run', blend=0, gait=False)
    one.key(r + .001, at=blocks[0], yaw=0, snap=True)
    n = 13
    for k in range(1, n + 1):
        one.key(r + .001 + k * .05, at=(2.5, .24, .5 - min(5, k * .4)), yaw=0)
        if k % 3 == 1:
            hear(r + k * .05, 'run', .5, .95 + k % 2 * .2)
    o = r + .001 + n * .05
    # what is in the glass; round the one that runs there is nothing
    for j in range(4):
        here = 1 + j
        empty = [m for m in range(n + 1) if abs(min(5, m * .4) + .5 - here - .5) < 1.55]
        ends = {'from': [2.5, .47, -j - .02], 'to': [2.5, .47, -j - .98], 'width': .56, 'color': 'ffffff', 'texture': 'frostbound:block/liquid_caramel_still'}
        s.strips += [{**ends, 'end': round(r + empty[0] * .05, 3)}, {**ends, 'start': round(r + empty[-1] * .05 + .15, 3)}]
    # out of the other one, with everything on it that was in the pipe
    one.key(o + .001, hidden=True, at=out, yaw=90, snap=True)
    three = Actor(out, 90, mob='pipe_ferret', variant='caramel_2', start=o, animation='pipe.out', gait=False)
    hear(o + .15, 'out', 1), hear(o + .15, 'hatch', .8, 1.1)
    for k in range(9):
        c = math.pi * (k / 8 - .5)
        s.puff(o + .2, (1.3, .4, -4.5), (-1.6 * math.cos(c) - .3, 1 + k % 3 * .5, 1.3 * math.sin(c)), .45, .07, 'cb8d3f', 5)
    w = o + 1.4
    three.do(w, IDLE, gait=None)
    # the other one has to have a look at that
    k = two.go(w + .05, 3.2, (-1.7, 0, -1.3), (-1.0, 0, -3.6), (.15, 0, -4.5), face=out) + .15
    two.do(k, 'pipe.lick', yaw=-90)
    three.do(k, 'pipe.licked')
    for j in range(6):
        hear(k + .25 + j * .4, 'lick', .6, .95 + j % 2 * .1)
    four = Actor(out, 90, mob='pipe_ferret', variant='caramel_1', start=round(k + 2, 3), animation='pipe.licked', offset=2)
    three.head['end'] = round(k + 2, 3)
    four.do(k + 3, IDLE, offset=0)
    two.do(k + 3, IDLE)
    s.data['duration'] = round(k + 4.4, 2)
    s.write(one, two, three, four)


# ------------------------------------------------------------------------------------------------ the bog
def tonic_toad():
    herb = 'frostbound:hearth_sage'
    s = Stage('tonic_toad', 19, dict(yaw=-34, pitch=20, zoom=1.2), [('snow_block', (-5, -1, -4), (11, 1, 8)), (herb, (1, 0, 0), (1, 1, 1), dict(solid=False)), (herb, (2, 0, 2), (1, 1, 1), dict(solid=False)), ('frostbound:ember_thyme', (0, 0, 2), (1, 1, 1), dict(solid=False)),
        ('frostbound:glacier_mint', (-2, 0, 3), (1, 1, 1), dict(solid=False)), ('frostbound:bog_willow_log', (4, 0, 2), (1, 3, 1)), ('spruce_leaves', (4, 3, 1), (2, 1, 3)), ('spruce_leaves', (4, 4, 2), (1, 1, 1)), ('frostbound:mossy_bog_planks', (-4, 0, 3), (2, 1, 1))])
    toad, plant = Actor((-3.9, 0, -1.7), -60, mob='tonic_toad'), (1.5, .4, .5)
    one, two = Actor((3.3, 0, .2), 90, player=True, skin=GOLD), Actor((-1.9, 0, 1.9), 10, player=True, skin=TEAL)
    hear = lambda t, what, v=.8, p=1: s.hear(t, 'tonic_toad.' + what, v, p)
    # across the bed to the sage
    t = toad.go(0, 2.0, (-2.6, 0, -1.35), (-1.2, 0, -.1), (-.1, 0, .5), face=plant, soft=.4, clip=IDLE) + .1
    one.look(0, toad)
    two.look(.3, toad)
    toad.do(t, 'tonic.eye', yaw=-90)
    toad.go(t + .05, .8, (.35, 0, .5), face=-90, soft=.2)
    lick = t + 2
    one.go(t + .3, 1.6, (2.75, 0, .5), face=plant)                                                    # what has it got there?
    one.do(t + 1.4, crouch=True)
    toad.do(lick, 'tonic.lick')
    hear(lick + .2, 'lick', 1)
    for k in range(4):
        s.puff(lick + .22, (1.4, .4, .5), (-.8 + .3 * k, 1, .5 - .3 * k), .4, .06, '8f9a5a', 6)
    chew = lick + 1.1
    toad.do(chew, 'tonic.chew')
    for g in (.15, .45, .7, 1):
        hear(chew + g, 'chew', .7, .9 + g * .2)
    hear(chew + 1.45, 'swallow')
    ponder = chew + 2.2
    # it comes up in the glass, slowly: a little at first, and all the way when the color climbs
    clip, begun, grown = 'tonic.chew', chew, 0.0
    acts = [(ponder, 'tonic.consider', None), (ponder + 2.5, 'tonic.swell', None), (ponder + 5, 'tonic.burp', None), (ponder + 6.8, 'tonic.hiccup', None), (ponder + 9.8, IDLE, None)]
    swell, burp, hic, rest = (a[0] for a in acts[1:])
    now = chew + 1.7
    steps = [(swell + .6, 'sage_1'), (swell + 1.3, 'sage_2'), (swell + 2, 'sage_3')]
    marks = sorted({round(now + .2 * k, 3) for k in range(int((swell + 2.4 - now) / .2))} | {round(a[0], 3) for a in acts} | {round(a[0], 3) for a in steps})
    before, coats = now, [toad]
    for m in marks:
        aim = .4 if m < swell else 1
        grown = aim + (grown - aim) * .94 ** ((m - before) * 20)
        before = m
        fresh = False
        for at, name, _ in acts:
            if abs(at - m) < 1e-3:
                clip, begun, fresh = name, at, True
        pose = dict(animation='%s+glass.sage@%.2f' % (clip, grown), offset=round(m - begun, 3))
        for at, coat in steps:
            if abs(at - m) < 2e-3:                                                                    # every color is an actor of its own for Moblab
                coats[-1].head['end'] = m
                coats.append(Actor(toad.at, toad.yaw, mob='tonic_toad', variant=coat, start=m, **pose))
                break
        else:
            coats[-1].put(m, **pose, **({} if fresh else {'blend': 0}))
    hear(ponder + .45, 'consider', .7), hear(ponder + 1.45, 'consider', .7, .85)
    hear(swell + .1, 'swell', .9)
    two.go(swell - .6, 1.8, (-1.1, 0, 2.1), face=(.6, 0, .5))
    one.look(ponder, toad)
    # out with it, and there is somebody in the way
    hear(burp + .15, 'burp', 1.4), hear(burp + .75, 'roof', .7), hear(burp + .95, 'roof', .7, .85)
    for k in range(12):
        s.puff(burp + .15 + .03 * k, (1.0, .55, .5), (3.4 - .12 * k, .35 + .12 * (k % 3), (-1) ** k * .12 * k), .6, .1 + .005 * k, 'cfb857', -.2)
    for k in range(4):
        s.puff(burp + .15, (.35, 1.2, .5), (-.4 + .3 * k, 1.1, .4 * (-1) ** k), .8, .14)
    for k in range(34):
        c, far = k * 2.4, .35 + 1.5 * math.sqrt(k / 34)
        s.puff(burp + .45 + (k * .37 % 2.6), (1.75 + far * math.cos(c), .45 + k % 5 * .22, .5 + far * math.sin(c)), (.06, .12, .05), 1.5, .1 + k % 3 * .02, 'cfb857', 0)
    one.do(burp + .25, crouch=None)
    one.look(burp + .28, None, -35)
    one.go(burp + .28, 3, (3.5, 0, .75), back=True, soft=.1)
    one.look(burp + 1.1, None, 20)
    for k in range(3):
        one.put(burp + 1.0 + k * .3, swing=True)                                                      # he waves it away
    # and then he notices that he is warm
    for k in range(6):
        c = k * 1.05
        s.puff(burp + 2.1 + k * .05, (3.5 + .35 * math.cos(c), .5 + k * .2, .75 + .35 * math.sin(c)), (0, .7, 0), .7, .07, 'cfb857', 0)
    one.look(burp + 2.1, None, 48)
    one.look(burp + 2.9, two)
    two.look(burp + 1.6, one)
    for k in range(3):
        one.put(burp + 3.2 + k * .5, crouch=True), one.put(burp + 3.45 + k * .5, crouch=None)
    hear(hic + 1.75, 'hiccup', .7)
    for k in range(3):
        s.puff(hic + 1.78, (1.0, .55, .5), (.8, .5 + .2 * k, .2 * (k - 1)), .5, .07, 'cfb857', 0)
    one.look(hic + 1.9, toad)
    two.look(hic + 1.85, toad)
    s.data['duration'] = round(rest + 1.1, 2)
    s.write(*coats, one, two)


def bog_distiller():
    s = Stage('bog_distiller', 18, dict(yaw=-24, pitch=21, zoom=1.05), [('snow_block', (-6, -1, -2), (12, 1, 7)), ('frostbound:bog_willow_log', (-5, 0, 4), (1, 3, 1)), ('frostbound:bog_willow_log', (4, 0, 4), (1, 3, 1)), ('spruce_leaves', (3, 3, 3), (3, 1, 2)), ('spruce_leaves', (-6, 3, 3), (3, 1, 2)),
        ('frostbound:mossy_bog_planks', (-1, 0, 4), (3, 1, 1)), ('frostbound:mossy_bog_planks', (-1, 1, 4), (1, 1, 1)), ('frostbound:ember_thyme', (-3, 0, 4), (1, 1, 1), dict(solid=False)), ('frostbound:hearth_sage', (3, 0, 4), (1, 1, 1), dict(solid=False))])
    it = Actor((-5.4, 0, 1.9), -80, mob='bog_distiller')
    a, b = Actor((2.5, 0, .5), 90, player=True, skin=GOLD, item=SWORD), Actor((4.3, 0, 2.2), 75, player=True, skin=TEAL, item=SWORD)
    hear = lambda t, what, v=1, p=1: s.hear(t, 'bog_distiller.' + what, v, p)
    # it has got up to see to itself, and there is somebody
    t0 = it.go(0, 2.0, (-3.9, 0, 1.2), (-2.2, 0, .5), face=a.at, clip=IDLE) + .1
    for k in range(4):
        hear(.2 + .45 * k, 'step', .4)
    a.look(0, it)
    b.look(0, it)

    def dram(t, side, to):
        """A measure from one of its two bottles, held up against the light, and thrown."""
        it.do(t, 'draught.' + side)
        hear(t + .4, 'tap', 1, .95 if side == 'amber' else 1.15)
        go, down = t + 1.3, t + 2.0
        hear(go, 'throw')
        ahead = (it.at[0] + .73, 1.7, it.at[2] - .33)
        flask = Actor(ahead, 180, mob='bog_draught', start=round(go, 3), animation='puddle.fly', **({} if side == 'amber' else {'variant': 'teal'}))
        for k in range(1, 14):
            u = k / 14
            flask.key(go + k * .05, at=[p + (q - p) * u + (1.3 * math.sin(u * math.pi) if n == 1 else 0) for n, (p, q) in enumerate(zip(ahead, to))])
        flask.key(down, at=to, animation='puddle.land')
        hear(down, 'splash', 1, .95 if side == 'amber' else 1.1)
        for k in range(5):
            c = k * 1.25 + .3
            s.puff(down, (to[0] + .4 * math.cos(c), .15, to[2] + .4 * math.sin(c)), (math.cos(c) * 1.4, 1.6, math.sin(c) * 1.4), .45, .08, 'dda646' if side == 'amber' else '4ba893', 6)
        it.do(t + 1.9, IDLE)
        return flask, down
    # one of them does nothing at all
    one, down = dram(t0, 'amber', (2.5, 0, -.5))
    one.key(down + .5, animation=IDLE)
    a.look(t0 + 1.35, one)
    a.look(down + .1, (2.5, 0, -.6))
    b.look(down + .1, (2.5, 0, -.6))
    a.look(down + 1.3, it)
    b.look(down + 1.5, it)
    # but where it touches the other kind
    t1 = t0 + 3.9
    two, met = dram(t1, 'teal', (2.5, 0, 1.5))
    met += .1
    one.key(met, animation='puddle.react')
    two.key(met, animation='puddle.react')
    mid = (2.5, 0, .5)
    hear(met, 'fizz', 1.3)
    s.ring(met, met + 1.4, mid, 2.2, 'dda646')
    for k in range(7):
        s.puff(met + .3 + k * .15, (2.5 + .6 * math.cos(k * 2.4), .2, .5 + .9 * math.sin(k * 2.4)), (0, .7, 0), .6, .13)
    a.look(met + .15, (2.4, 0, 1.6))
    a.look(met + .65, (2.4, 0, -.7))
    b.look(met + .2, (2.5, 0, 1))
    b.go(met + .45, 2.6, (5.2, 0, 2.6), back=True, soft=.15)
    boom = met + 1.4
    a.go(boom - .3, 2.2, (2.95, 0, .35), back=True, soft=.12, t1=boom + .02)
    for p in (one, two):
        p.head['end'] = round(boom, 3)
    hear(boom, 'burst', 1.4)
    for k in range(16):
        c = k * 2.4
        s.puff(boom, (2.5 + .22 * k ** .7 * math.cos(c), .2 + k % 4 * .3, .5 + .22 * k ** .7 * math.sin(c)), (math.cos(c) * .8, 2.4 - k % 4 * .3, math.sin(c) * .8), .7, .26, 'e2ebd0' if k % 3 else 'eef3f4', 1.5)
    # straight up with him, and some of his strength stays in the air
    a.throw(boom + .05, (.03, .36, 0), hurt=True)
    s.hear(boom + .05, 'minecraft:entity.player.hurt')
    a.at = flight(a.at, (.03, .36, 0), .75)
    a.do(boom + .8)
    s.hear(boom + .55, 'minecraft:entity.player.small_fall', .6)
    it.do(boom + .05, 'draught.draw')
    hear(boom + .15, 'draw', 1.1)

    def thread(t, back=False):
        p, q = (a.at[0], 1, a.at[2]), (it.at[0] + .8, 1.75, it.at[2])
        if back:
            p, q = q, p
        s.puff(t, p, (q[0] - p[0], q[1] - p[1] + 2, q[2] - p[2]), 1, .09, 'eeab80', 4)
    for k in range(9):
        thread(boom + .15 + k * .14)
    a.look(boom + .8, None, 35)
    a.do(boom + .9, crouch=True)                                                                     # his knees give way
    laden = boom + 2.05
    it.do(laden, 'misc.laden')
    a.look(boom + 1.7, it)
    a.do(laden - .3, crouch=None)
    a.go(laden - .2, 1.2, (2.2, 0, .3), soft=.3, face=it.at)                                           # he tries to get there; it is slow going
    for k in range(3):
        thread(laden + .1 + k * .6)
    # the other one has seen where it went, and runs round
    b.look(boom + .3, a)
    b.look(boom + .9, it)
    blow = b.go(boom + .9, 5, (3.4, 0, 3.1), (0, 0, 2.9), (-2.0, 0, 2.7), (-3.9, 0, 1.8), (-3.75, 0, .5), face=it.at, soft=.25) + .1
    b.put(blow, swing=True)
    s.hear(blow + .08, 'minecraft:entity.player.attack.strong')
    spill = blow + .12
    it.do(spill, 'draught.spill', hurt=True)
    s.hear(spill, 'bog_distiller.hurt')
    hear(spill, 'spill', 1.2)
    for k in range(7):
        c = k * .9
        s.puff(spill, (it.at[0], 1.6, it.at[2]), (math.cos(c) * 1.5, 1.4, math.sin(c) * 1.5), .6, .1, 'eeab80' if k % 2 else 'dff0ee', 6)
    for k in range(7):
        thread(spill + .05 + k * .09, True)
    # and it all runs back to where it belongs
    well = spill + 1.1
    a.do(well)
    a.look(well, None, 30)
    a.look(well + .7, it)
    a.put(well + .2, crouch=True), a.put(well + .45, crouch=None)
    b.go(spill + .5, 2, (-4.4, 0, .5), back=True, face=it.at, soft=.2)
    a.go(well + .75, 3.6, (1.2, 0, .45), (-.5, 0, .5), face=it.at)
    end = spill + 2.5
    it.do(end, IDLE)
    it.turn(end + .1, end + .8, b.at)
    s.data['duration'] = round(end + 1.4, 2)
    s.write(it, one, two, a, b)


# ------------------------------------------------------------------------------------------------ the downs
def turf(x0, z0, w, d, plan):
    """The hills are quilted: patches three blocks wide."""
    return [('frostbound:quilted_turf_' + dict(g='green', c='cream', o='gold')[plan[(z - z0) // 3][(x - x0) // 3]], (x, -1, z), (min(3, x0 + w - x), 1, min(3, z0 + d - z))) for x in range(x0, x0 + w, 3) for z in range(z0, z0 + d, 3)]


def patchwork_lamb():
    s = Stage('patchwork_lamb', 19, dict(yaw=-20, pitch=24, zoom=1), turf(-6, -3, 12, 8, ['gogo', 'ogog', 'gogg']) + [
        *[('frostbound:cream_painted_fence_inventory', (-3, 0, z), (1, 1, 1), dict(solid=False)) for z in (1, 2, 3)], ('frostbound:yellow_button_flower', (-1, 0, 3), (1, 1, 1), dict(solid=False)), ('frostbound:red_button_flower', (4, 0, 3), (1, 1, 1), dict(solid=False)),
        ('spruce_log', (-5, 0, 4), (1, 2, 1)), ('spruce_leaves', (-6, 2, 3), (3, 1, 2)), ('spruce_leaves', (-5, 3, 4), (1, 1, 1))])
    lamb, who = Actor((2.4, 0, -1.9), 70, mob='patchwork_lamb'), Actor((1.2, 0, 3.2), 0, player=True, skin=TEAL)
    hear = lambda t, what, v=.8, p=1: s.hear(t, 'patchwork_lamb.' + what, v, p)
    who.look(0, lamb)
    # past the fence, and something holds it
    t = lamb.go(0, 2.5, (.9, 0, -.6), (-.4, 0, .7), (-1.5, 0, 1.5), face=(-2.5, 0, 1.5), clip=IDLE) + .1
    lamb.do(t, 'misc.snag', yaw=90)
    hear(t + .4, 'snag', 1)
    # it goes its way all the same. The smaller it is, the smaller are its steps
    u = t + 1.2
    lamb.do(u, 'misc.unravel')
    way = curve([lamb.at, (-1.35, 0, .85), (-.4, 0, .3), (1.2, 0, .9), (2.6, 0, .5), (3.8, 0, -.4), (5.2, 0, -1)], 40)
    step = [0]
    for p, q in zip(way, way[1:]):
        step.append(step[-1] + math.dist(p, q))
    trail, far, yaw = [(0, list(lamb.at), 0)], 0.0, 90.0                                              # (when, where, how far along)

    def place(d):
        j = next(k for k in range(1, len(step)) if step[k] >= d)
        f = (d - step[j - 1]) / (step[j] - step[j - 1])
        return [p + (q - p) * f for p, q in zip(way[j - 1], way[j])], toward(way[j - 1], way[j])
    for k in range(1, 101):
        pace = .9 * (1 - .3 * k / 100) * (1 if k < 84 else 1 - .55 * min(1, (k - 84) / 14)) * min(1, k / 5)
        far += (.23 * pace) ** 2 * 43.2 / 20
        here, to = place(far)
        yaw = near(yaw, to) if abs(near(yaw, to) - yaw) < 14 else yaw + math.copysign(14, near(yaw, to) - yaw)
        if k % 3 == 0 or k == 100:
            lamb.key(u + k / 20, at=here, yaw=yaw)
        if math.dist(here, trail[-1][1]) > .4:
            trail.append((u + k / 20, here, far))
        if k % 14 == 2:
            hear(u + k / 20, 'unravel', .7, .9 + k * .005)
        if k % 14 == 9:
            s.puff(u + k / 20, (here[0], .4, here[2]), (.3, .7, .2), .5, .05, 'd9ccac', 5)
    n = u + 5
    length = far
    who.go(u + 2.2, 1.5, (2.2, 0, 2.6), (2.7, 0, 1.75), face=lamb.at)
    who.do(u + 4.2, crouch=True)
    # a draft
    lamb.do(n, 'misc.notice')
    hear(n + .7, 'notice', 1, 1.3), hear(n + 2, 'notice', 1, 1.6)
    who.do(n + 1.6, crouch=None)
    # and back again, along its own thread
    w = n + 3
    lamb.do(w, 'misc.rewind')
    left = lambda t: length * max(0, min(1, (w + 4.35 - t) / 4.2))
    for k in range(4, 88, 3):
        here, to = place(left(w + k / 20))
        lamb.key(w + k / 20, at=here, yaw=to)
    lamb.key(w + 4.35, at=way[0], yaw=lamb.yaw)
    for k in range(5, 88, 7):
        hear(w + k / 20, 'wind', .5, .9 + k * .009)

    # the thread: from the fence down to the ground, and along the way it has gone. The last piece hangs on the lamb
    wool = ['d9ccac', 'b5706a', 'd9ccac', '8a9a6b', 'd9ccac', 'c9a562']
    size = lambda t: .75 if t < n or t > w else .5

    def tail(t):
        at, turn = lamb.where(t)
        z = size(t)
        c = math.radians(turn)
        return [round(at[0] + .42 * z * math.sin(c), 3), round(.42 * z, 3), round(at[2] + .42 * z * math.cos(c), 3)]
    done = lambda d: w + .15 + 4.2 * (1 - d / length)                                                 # when it is back at a place so far along its way
    points = [(t + .4, w + 4.4, [-2.36, .5, 1.5]), (t + .4, w + 4.4, [-1.95, .16, 1.5])]               # (from when, until when, where)
    for k, (when, p, along) in enumerate(trail):
        q, o = trail[min(k + 1, len(trail) - 1)][1], trail[max(k - 1, 0)][1]
        aside, d = .09 * math.sin(k * 1.7) + .05 * math.sin(k * .9 + 2), math.dist(o, q)
        points.append((max(when, u), done(along), [round(p[0] - (q[2] - o[2]) / d * aside, 3), .03, round(p[2] + (q[0] - o[0]) / d * aside, 3)]))

    def piece(k, start, end, to=None):
        """From one point to the next, or to the tail of the lamb wherever that is."""
        if end - start < .02:
            return
        more = dict(to=to) if to else dict(to=tail(start), keys=[dict(t=round(start + .1 * n_, 3), to=tail(start + .1 * n_)) for n_ in range(1, int((end - start) / .1) + 2)])
        s.strips.append({'from': points[k][2], 'start': round(start, 3), 'end': round(end, 3), 'width': .05, 'color': wool[k // 4 % 6], **more})
    piece(0, points[0][0], points[0][1], points[1][2])
    for k in range(1, len(points)):
        born, dies, _ = points[k]
        if k + 1 == len(points):
            piece(k, born, dies)
        else:
            piece(k, born, points[k + 1][0])
            piece(k, points[k + 1][0], points[k + 1][1], points[k + 1][2])
            piece(k, points[k + 1][1], dies)
    # a good shake, and everything is where it was. Nearly
    x = w + 4.5
    lamb.do(x, 'misc.wrong')
    hear(x + .1, 'shake', 1, 1.2), hear(x + 2.3, 'notice', 1, 1)
    who.go(w + 1.5, 2.2, (1.6, 0, 2.3), (.2, 0, 2.6), face=(-1.5, 0, 1.5))
    who.do(x + 1.3, crouch=True)
    who.do(x + 2.4, crouch=None)
    lamb.do(x + 3, 'misc.idle_wrong')
    lamb.turn(x + 3.1, x + 3.7, -150)
    s.data['duration'] = round(x + 4.4, 2)
    s.write(lamb, who)


def coverlet():
    s = Stage('coverlet', 15, dict(yaw=-24, pitch=22, zoom=1.05), [('snow_block', (-6, -1, -3), (12, 1, 7)), ('frostbound:quilted_turf_green', (-6, -1, 4), (3, 1, 2)), ('frostbound:quilted_turf_cream', (-3, -1, 4), (3, 1, 2)), ('frostbound:quilted_turf_gold', (0, -1, 4), (3, 1, 2)), ('frostbound:quilted_turf_green', (3, -1, 4), (3, 1, 2)),
        *[('frostbound:cream_painted_fence_inventory', (-6, 0, z), (1, 1, 1), dict(solid=False)) for z in (1, 2, 3, 4)], ('spruce_log', (4, 0, 4), (1, 3, 1)), ('spruce_leaves', (3, 3, 3), (3, 1, 3)), ('spruce_leaves', (4, 4, 4), (1, 1, 1)), ('frostbound:yellow_button_flower', (1, 0, 4), (1, 1, 1), dict(solid=False))])
    it, a, b = Actor((0, 0, 0), -90, mob='coverlet'), Actor((-5.2, 0, -.7), -90, player=True, skin=GOLD), Actor((4.2, 0, 1.6), 80, player=True, skin=TEAL)
    hear = lambda t, what, v=1.2, p=1: s.hear(t, 'coverlet.' + what, v, p)
    a.look(0, b), b.look(0, a)

    def tufts(t, n):
        for k in range(n):
            c = k * 2.4 + t
            s.puff(t, (1.45 * math.cos(c), .3, 1.45 * math.sin(c)), (.4 * math.cos(c), 1.3, .4 * math.sin(c)), .5, .06, ('889d62', 'dccfae', 'd4ad60')[k % 3], 6)
    # a piece of meadow. Somebody is on his way across it
    there = a.go(0, 3, (-3, 0, -.25), (-1.2, 0, 0), (0, 0, 0), soft=.3)
    t0 = next(k['t'] for k in a.keys if k['at'][0] > -1.55)
    it.do(t0, 'attack.tense')
    hear(t0, 'tense', 1.2, .8), hear(t0 + .45, 'tense', 1.2, 1.05)
    tufts(t0 + .3, 4)
    a.look(t0 + .35, (1.4, 0, -1))
    a.look(t0 + .75, (.8, 0, 1.4))
    b.look(t0 + .3, (0, 0, 0))

    def flies(v):
        y, t = 0, 0
        while True:
            y, v, t = y + v, (v - .08) * .98, t + 1
            if y <= 0 or t >= 80:
                return t

    def up(ticks):
        v = .2
        while flies(v) < ticks:
            v += .03
        return v
    t = t0 + .9
    a.do(max(there, t) + .02)
    for name, ticks, pitch, turn, lean in (('throw', 16, .8, 25, 8), ('throw_high', 19, .95, 80, -14), ('throw_higher', 22, 1.1, 170, 22)):
        it.do(t, 'attack.' + name)
        go = t + .3
        hear(go, 'throw', 1.3, pitch)
        s.hear(go, 'minecraft:entity.player.hurt', .7)
        tufts(go, 5)
        a.do(go, hurt=True)
        y, v, yaw = 0, up(ticks), a.yaw
        for k in range(1, ticks + 1):
            y, v = max(0, y + v), (v - .08) * .98
            if k % 2 == 0 or k == ticks:
                f = k / ticks
                a.key(go + k / 20, at=(0, y, 0), yaw=yaw + turn * f * f * (3 - 2 * f), pitch=lean * math.sin(math.pi * f))
        for k in range(2):
            a.put(go + .3 + .3 * k, swing=True)
        a.look(go + .05, None, 30 if ticks > 16 else 10)
        t += ticks / 20
    b.look(t0 + 1.2, a)
    b.go(t - 1.2, 1.8, (3.3, 0, .9), face=(0, 0, 0))
    # the fourth time it closes over him
    it.do(t, 'attack.fold')
    a.key(t + .45, at=(0, .12, 0), yaw=a.yaw)
    hear(t + .3, 'fold', 1.2, .8)
    a.look(t + .3, None, 20)
    a.look(t + .7, b)
    h = t + .8
    it.do(h, 'attack.held')
    base = toward((0, 0, 0), b.at)
    a.do(h, yaw=base)
    for k in range(3):
        a.do(h + k + .3, yaw=base - 16)
        a.do(h + k + .48, hurt=True, yaw=base + 4)
        a.do(h + k + .62, yaw=base + 18)
        a.do(h + k + .85, yaw=base)
        hear(h + k + .5, 'fold', .8, 1.1)
        s.hear(h + k + .5, 'minecraft:entity.player.hurt')
        tufts(h + k + .5, 2)
    b.look(h + .2, a)
    b.go(h + .7, 2.2, (2.75, 0, .35), (2.0, 0, .1), face=(0, 0, 0))
    b.put(h + 1.9, swing=True), b.put(h + 2.3, swing=True)
    b.go(h + 2.75, 3, (3.1, 0, .5), back=True, face=(0, 0, 0), soft=.12)
    # that was all it had in it
    o = h + 3
    it.do(o, 'attack.open')
    a.do(o + .3), a.do(o + .4, at=(0, .03, 0))
    m = o + .7
    it.do(m, 'attack.limp')
    hear(m, 'limp', 1, .8), hear(m + 1.9, 'spread', .7, 1.4)
    a.look(m, (-1, 0, -1)), a.look(m + .6, (1, 0, 1)), a.look(m + 1.2, b)
    a.put(m + .9, crouch=True), a.put(m + 1.25, crouch=None)
    b.look(m + 1.4, a)
    # and off with him
    r = m + 2.6
    it.do(r, 'misc.roll_up')
    hear(r + .05, 'spread', 1, 1.2)
    a.do(r + .5)
    b.do(r + .3)
    b.go(r + .35, 2.5, (3.5, 0, 1.3), soft=.12, back=True, face=(1.8, 0, 0))
    way = (.32, .3, 0)
    a.throw(r + .55, way, pitch=14)
    a.at = flight(a.at, way, .85)
    a.do(r + 1.4, pitch=0)
    s.hear(r + 1.0, 'minecraft:entity.player.small_fall', .6)
    it.do(r + 1.2, 'misc.rolled')
    # they look at it, and it looks as if nothing had been
    a.look(r + 1.1, None, 25)
    a.turn(r + 1.7, r + 2.2, (0, 0, 0))
    a.look(r + 1.8, (0, .4, 0)), b.look(r + 1.5, (0, .4, 0))
    a.look(r + 2.7, b), b.look(r + 2.8, a)
    s.data['duration'] = round(r + 3.4, 2)
    s.write(it, a, b)


ALL = dict(the_fitter=the_fitter, pipe_ferret=pipe_ferret, tonic_toad=tonic_toad, bog_distiller=bog_distiller, patchwork_lamb=patchwork_lamb, coverlet=coverlet)
if __name__ == '__main__':
    for name in sys.argv[1:] or ALL:
        ALL[name]()
