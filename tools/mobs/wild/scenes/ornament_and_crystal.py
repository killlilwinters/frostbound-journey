"""The scenes of the Bauble Hermit, the Shattered, the Geode Tortoise and the Prism, written out for Moblab.

    python tools/mobs/wild/scenes/ornament_and_crystal.py [name ...]

Times, ways and speeds are those of the acts in the game; what a formula of the game moves (a hop, a slide, a ring, a lens) is moved by the same formula here. In the film +x is on the right and -z in front."""
import json
import math
import pathlib
import random
import shutil
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
from fjord_and_archives import Actor, across, bits, block, ground, heard, near, toward, write  # noqa: E402

TICK = .05


def speed(attribute, times): return (attribute * times) ** 2 * 43.2                         # what the game makes of it on plain ground, in blocks a second
def ahead(yaw): return (-math.sin(math.radians(yaw)), 0, -math.cos(math.radians(yaw)))
def plus(a, b, k=1.0): return [a[i] + b[i] * k for i in range(3)]


def struck(one, t, way, push=.26, up=.36):
    """One that is hit flies back as in the game, and stays where it comes down."""
    v = [way[0] * push, up, way[2] * push]
    one.stay(t - .01)
    one.key(t, hurt=True, throw=dict(velocity=[round(x, 4) for x in v]))
    v, at = [round(x, 4) for x in v], list(one.at)
    for n in range(1, 60):
        at = [at[i] + v[i] for i in range(3)]
        down = at[1] <= 0
        if down:
            at[1] = 0
        k = .546 if down else .91
        v = [v[0] * k, 0 if down else (v[1] - .08) * .98, v[2] * k]
        if down and math.hypot(v[0], v[2]) < .001:
            break
    one.at = [round(x, 3) for x in at]
    return t + n * TICK


# ------------------------------------------------------------------------------------------------------ the hermits
def hermits():
    rng = random.Random(3)
    APART, ASIDE = .72, .8
    S = 2.5
    SHOW, SHOW2, COVET, GLANCE, OUT = S, S + 2.2, S + 4.4, S + 5.7, S + 7.2
    POP, BASHFUL = OUT + 1.15, OUT + 1.5
    CROSS = BASHFUL + 1.4
    yaws, spots = (-90, 90), ((-APART, 0, 0), (APART, 0, 0))
    right = [[-v for v in across(y)] for y in yaws]
    both, there = [], []
    for k in range(2):
        start, over = (((-2.4, 0, -.7), (-1.6, 0, -.45)), ((2.5, 0, .75), (1.6, 0, .5)))[k]
        one = Actor(start, toward(start, over), mob='bauble_hermit', variant=('gold', 'purple')[k], animation='misc.idle')
        one.go(.1 + .3 * k, speed(.2, 1.1), over, spots[k], face=yaws[k])
        one.key(SHOW, animation=('misc.show', 'misc.tap')[k], at=spots[k], yaw=yaws[k]).key(SHOW2, animation=('misc.tap', 'misc.show')[k])
        one.key(COVET, animation='misc.covet').key(GLANCE, animation='misc.glance').key(OUT, animation='misc.out')
        out = plus(spots[k], right[k], ASIDE)
        one.stay(POP - .01)
        one.key(POP, throw=dict(velocity=[round(right[k][0] * .15, 3), .3, round(right[k][2] * .15, 3)]))
        one.key(BASHFUL, animation='misc.bashful').key(BASHFUL + .35, at=out, yaw=yaws[k])
        one.key(CROSS, animation='misc.bare', at=out, yaw=yaws[k])
        # past each other, half sideways, and then it turns its back to what it wants
        before = plus(plus(spots[1 - k], right[k], ASIDE), ahead(yaws[1 - k]), .3)
        t = one.go(CROSS + .02, speed(.2, 1.25), before, soft=.15)
        for at, key in one.keys.items():
            if CROSS + .02 < at <= t and 'yaw' in key:
                key['yaw'] = round(yaws[k] + 34 * min(1, (at - CROSS) / .15, max(0, (t - at) / .15)), 1)
        one.yaw = yaws[k]
        one.turn(t, t + .65, yaws[1 - k])
        there.append(t + .65)
        both.append((one, before))
    IN = round(max(there) + .05, 2)
    INSIDE, FIT = IN + .8, IN + 1.4
    PART = FIT + 2.0
    for k, (one, before) in enumerate(both):
        to, front = spots[1 - k], plus(spots[1 - k], ahead(yaws[1 - k]), .3)
        one.key(IN, animation='misc.in', at=before, yaw=yaws[1 - k])
        one.stay(IN + .3)
        for n in range(1, 10):
            u = n / 9
            v = 1 - u
            at = [before[i] * v * v + front[i] * 2 * u * v + to[i] * u * u for i in range(3)]
            at[1] += 1.7 * u * v
            one.key(IN + .3 + TICK * n, at=at)
        one.key(INSIDE, variant=('purple', 'gold')[k], at=to, yaw=yaws[1 - k])
        one.key(FIT, animation='misc.fit').key(PART, animation='misc.idle')
        away = plus(to, ahead(yaws[k]), 1.05)
        away[2] += (-.35, .35)[k]
        bend = plus(to, ahead(yaws[k]), .5)
        bend[2] += (-.35, .35)[k]
        end = one.go(PART + .04, speed(.2, 1.0), bend, away)
        there[k] = end
    LOOK = round(max(there) + .05, 2)
    for one, _ in both:
        one.key(LOOK, animation='misc.look_back')
    END = LOOK + 3.3
    for one, _ in both:
        one.key(END, animation='misc.idle')
    shells = [dict(mob='hermit_bauble', variant=('gold', 'purple')[k], animation='misc.rock', at=list(spots[k]), yaw=yaws[k], start=round(POP, 3), end=round(INSIDE, 3)) for k in range(2)]
    knocks = [(t + d, .9, p) for t, p in ((SHOW, 1.0), (SHOW2, 1.26)) for d in (.95, 1.35)]
    sounds = heard('bauble_hermit', ring=knocks + [(FIT + .3, .7, 1.0), (FIT + .3, .7, 1.26)], tug=[(OUT + t * TICK, .6, .9 + t * .02) for t in (3, 10, 17)], pop=[(POP, .9, 1), (INSIDE, .7, .7)],
                   scuttle=[(.3 + .22 * k, .12, 1.1) for k in range(7)] + [(CROSS + .1 + .12 * k, .14, 1.5) for k in range(5)] + [(PART + .15 + .22 * k, .12, 1.1) for k in range(5)])
    glints = []
    for k, (t, _, _) in enumerate(knocks):
        x = (-.36, .36)[k // 2]
        glints += bits(rng, 4, (x + (.12, -.12)[k // 2], .55, 0), t, ('f6dc8e', 'fff2c4') if k < 2 else ('d9b8ec', 'f0dcf8'), up=(.4, 1.2), wide=.7, spread=.06, scale=(.025, .045), long=.45, gravity=4)
    puffs = []
    for t, spots_ in ((INSIDE, spots),):
        for s in spots_:
            puffs += bits(rng, 6, (s[0], .06, s[2]), t, ('f3f7f8', 'dfe8ec'), up=(.4, 1.1), wide=1.1, scale=(.04, .07), long=.4)
    floor = [block('minecraft:snow_block', -5, -1, -3, 10, 1, 7)]
    things = [block('ornament_spruce_leaves', -4, 0, 2, 2, 1, 2), block('ornament_spruce_leaves', -4, 1, 2, 2, 1, 2), block('ornament_spruce_leaves', -4, 2, 3), block('green_ornament_glass', 2, 0, 2, 2, 2, 2), block('ornament_cap', 2, 2, 2),
              block('minecraft:snow_block', 1, 0, 3), block('minecraft:snow_block', 4, 0, 1, 1, 1, 3)]
    write('bauble_hermit', round(END + .9, 2), dict(yaw=10, pitch=31, zoom=1), floor + things, [both[0][0], both[1][0], *(Plain(s) for s in shells)], glints + puffs, sounds=sounds)
    shots('bauble_hermit', [{'from': 0, 'to': round(S, 2), 'pitch': 24}, {'from': round(S, 2), 'to': round(PART + .1, 2), 'crop': [0, .32, 1, .62]}, {'from': round(PART + .1, 2), 'to': round(END + .9, 2), 'pitch': 22}], crop=[0, .19, 1, .62])


# ------------------------------------------------------------------------------------------------------ five of the shattered
ENTITY = pathlib.Path(__file__).resolve().parents[4] / 'src/main/resources/assets/frostbound'


def mirrored(who, name):
    """What stands in a mirror has the blade in the other hand. The game turns the picture over; Moblab gets a body of its own for it, which is not in the game."""
    models, clips, skins = ENTITY / 'geckolib/models/entity', ENTITY / 'geckolib/animations/entity', ENTITY / 'textures/entity'
    model, clip = (json.loads((folder / f'{who}.{end}.json').read_text(encoding='utf-8')) for folder, end in ((models, 'geo'), (clips, 'animation')))
    model['minecraft:geometry'][0]['description']['identifier'] = f'geometry.{name}'
    for bone in model['minecraft:geometry'][0]['bones']:
        bone['pivot'][0] *= -1
        if 'rotation' in bone:
            bone['rotation'] = [bone['rotation'][0], -bone['rotation'][1], -bone['rotation'][2]]
        for cube in bone.get('cubes', ()):
            cube['origin'][0] = round(-cube['origin'][0] - cube['size'][0], 4)
            cube['mirror'] = not cube.get('mirror', bone.get('mirror', False))
    for one in clip['animations'].values():
        for bone in one.get('bones', {}).values():
            for what, signs in (('rotation', (1, -1, -1)), ('position', (-1, 1, 1))):
                for key in bone.get(what, {}).values():
                    key['vector'] = [v * k for v, k in zip(key['vector'], signs)]
    (models / f'{name}.geo.json').write_text(json.dumps(model, separators=(',', ':')), encoding='utf-8', newline='\n')
    (clips / f'{name}.animation.json').write_text(json.dumps(clip, separators=(',', ':')), encoding='utf-8', newline='\n')
    shutil.copyfile(skins / f'{who}.png', skins / f'{name}.png')


def circle(middle, r, n, **what):
    p = [[round(middle[0] + r * math.cos(2 * math.pi * k / n), 3), .03, round(middle[2] + r * math.sin(2 * math.pi * k / n), 3)] for k in range(n)]
    return [{'from': p[k], 'to': p[(k + 1) % n], 'flat': True, **what} for k in range(n)]


def ring():
    mirrored('the_shattered', 'scene_shattered_image')
    rng = random.Random(12)
    RADIUS, WAY, ROUND, HIDDEN = 3.4, .016, 100, .25
    P = 1.9                                                                                 # it folds up; it bursts; five come out of the dust; round they go; they lift their blades
    BURST = P + 1.3
    GO = BURST + .9
    CLOSE = GO + 5.0
    STRIKE, GONE = CLOSE + 1.0, CLOSE + 1.35
    OVER = CLOSE + 1.9
    M = (0, 0, 0)
    THROUGH = GO + 1.75                                                                     # the player walks out between two of them, at the right
    turned, pace, way = [0], 0, 0
    for k in range(1, ROUND):
        pace = min(min(1, pace + .15), (ROUND - k) / 8)
        way += WAY * pace
        turned.append(way)
    turned.append(way)
    base = math.radians(36) + turned[round((THROUGH - GO) / TICK)]

    def place(k, t):
        n = max(0, min(ROUND, (t - GO) / TICK))
        a = base + 2 * math.pi * k / 5 - (turned[int(n)] + (turned[min(ROUND, int(n) + 1)] - turned[int(n)]) * (n - int(n)))
        at = [RADIUS * math.cos(a), 0, RADIUS * math.sin(a)]
        return at, toward(at, M)
    real = Actor((5.1, 0, 2.0), toward((5.1, 0, 2.0), M), mob='the_shattered', animation='misc.idle')
    real.go(.1, speed(.26, 1.0) * .8, (4.7, 0, 1.4), (3.7, 0, .9), face=toward((3.7, 0, .9), M))
    real.key(P, animation='misc.split', at=real.at, yaw=toward(real.at, M)).stay(BURST - .01)
    HIS = 3
    figures = [real]
    for k in range(5):
        at, yaw = place(k, 0)
        one = real if k == HIS else Actor(at, yaw, mob='scene_shattered_image', animation='misc.rise', start=round(BURST + HIDDEN, 3), end=round(GONE, 3))
        if one is real:
            one.key(BURST, hidden=True, animation='misc.rise', at=at, yaw=yaw, snap=True).key(BURST + HIDDEN, hidden=False, snap=False)
        else:
            one.head['offset'] = HIDDEN
            figures.append(one)
        one.key(GO, animation='misc.ring' if one is real else 'misc.ring_back', at=at, yaw=yaw, **({} if one is real else {'offset': 0}))
        for n in range(4, ROUND + 1, 4):
            at, yaw = place(k, GO + n * TICK)
            one.key(GO + n * TICK, at=at, yaw=yaw)
        one.key(CLOSE, animation='misc.close')
    # somebody who walks out of it and comes in again
    you = Actor((-3.6, 0, -1.3), -70, player=True, skin='teal', item='minecraft:iron_sword')
    you.go(.1, 3.2, (-2.6, 0, -1.0), M, face=toward(M, real.head['at']))
    you.key(P + .1, lookPitch=0).key(P + .5, lookPitch=6)
    you.stay(BURST)
    you.key(BURST + .2, lookYaw=0).key(BURST + .5, lookYaw=52).key(BURST + .85, lookYaw=52).key(BURST + 1.2, lookYaw=-58).key(BURST + 1.5, lookYaw=-58, lookPitch=0).key(BURST + 1.75, lookYaw=0)
    out = RADIUS + .35
    fast = 4.3
    start = THROUGH - (out / fast + .15)
    you.turn(start - .32, start - .02, -90)
    lead = you.go(start, fast, (1.8, 0, -.1), (out, 0, 0), soft=.3)
    you.keys[max(you.keys)]['at'] = [out, 0, 0]
    IN = round(lead + .001, 3)
    you.key(IN, at=[-(RADIUS - .7), 0, 0], yaw=-90, snap=True)
    you.key(IN + .05, snap=False)
    stop = you.go(IN + .051, 3.0, (-1.6, 0, .05), (-.9, 0, .1), soft=.35)
    you.key(stop + .15, lookYaw=0).key(stop + .4, lookYaw=-62).key(stop + .75, lookYaw=-62).key(stop + 1.1, lookYaw=60).key(stop + 1.4, lookYaw=60).key(stop + 1.6, lookYaw=0)
    you.turn(stop + 1.65, stop + 2.15, 60)
    you.turn(CLOSE + .15, CLOSE + .5, -30)
    you.key(CLOSE + .1, lookPitch=0).key(CLOSE + .5, lookPitch=-14).key(STRIKE - .2, lookPitch=-14)
    you.key(STRIKE, hurt=True, lookPitch=24).stay(STRIKE + .01)
    you.key(STRIKE + .08, crouch=True, pitch=0).key(STRIKE + .3, roll=5).key(STRIKE + .5, roll=-3).key(STRIKE + .7, roll=0, lookPitch=20).key(GONE + .55, crouch=False).key(GONE + .8, lookPitch=0, yaw=you.yaw, at=you.at)
    # and now there is only one left
    last, yaw = place(HIS, CLOSE)
    far = plus(last, ahead(yaw), 1.5)
    t = you.go(GONE + .85, 4.0, [(you.at[i] + far[i]) / 2 + (.25 if i == 0 else 0) for i in range(3)], far, face=toward(far, last))
    HIT = t + .12
    you.key(HIT - .1, swing=True).stay(HIT)
    push = ahead(you.yaw)
    real.key(OVER, animation='misc.idle')
    rest = struck(real, HIT, push)
    you.stay(HIT + .55)
    real.stay(max(rest, HIT + 1.2))
    END = HIT + 1.9
    ICE = ('c9d8e4', 'e6eef3', 'a9bccd')
    dust = bits(rng, 13, (3.7, 1.1, .9), BURST - .05, ICE, up=(.2, 2.4), wide=2.2, spread=.35, scale=(.06, .13), long=.6)
    for k in range(5):
        at, _ = place(k, 0)
        dust += bits(rng, 2, (at[0], .9, at[2]), BURST + .1, ICE, up=(.2, 1.6), wide=.9, spread=.3, scale=(.05, .1), long=.5)
        if k != HIS:
            at, _ = place(k, CLOSE)
            dust += bits(rng, 4, (at[0], 1.2, at[2]), GONE, ICE, up=(.1, 2), wide=1.3, spread=.3, scale=(.06, .13), long=.6)
    for n in range(7, ROUND, 14):                                                           # he treads on the snow, and he breathes. The others do neither
        at, yaw = place(HIS, GO + n * TICK)
        dust += bits(rng, 1, (at[0], .08, at[2]), GO + n * TICK, ('ffffff', 'e8eff2'), up=(.6, 1.0), wide=.5, scale=(.07, .1), long=.4)
        mouth = plus(at, ahead(yaw), .5)
        dust.append(dict(at=[round(mouth[0], 2), 1.62, round(mouth[2], 2)], velocity=[round(v * .35, 2) for v in ahead(yaw)], gravity=-.3, start=round(GO + n * TICK, 2), end=round(GO + n * TICK + .55, 2), color='f4f8fa', scale=.11))
    for x in (out, -(RADIUS - .7)):
        dust += bits(rng, 3, (x, 1.0, 0), IN, ICE, up=(0, 1), wide=.8, spread=.3, scale=(.05, .09), long=.4)
    lines = circle(M, RADIUS, 20, width=.09, color='cfe0ea00', start=round(P + .1, 2), end=round(BURST + .4, 2), keys=[dict(t=round(P + .5, 2), color='cfe0eaa0'), dict(t=round(BURST, 2), color='cfe0ead0'), dict(t=round(BURST + .4, 2), color='cfe0ea00')])
    lines += circle(M, 2.3, 18, width=.12, color='9fc3da00', start=round(CLOSE, 2), end=round(STRIKE + .25, 2), keys=[dict(t=round(CLOSE + .25, 2), color='9fc3dae0'), dict(t=round(STRIKE, 2), color='9fc3daff'), dict(t=round(STRIKE + .25, 2), color='9fc3da00')])
    for k in range(5):
        at, yaw = place(k, CLOSE)
        near_ = plus(at, ahead(yaw), .5)
        lines.append({'from': [round(at[0], 2), .04, round(at[2], 2)], 'to': [0, .04, 0], 'flat': True, 'width': .06, 'color': 'cfe0ea00', 'start': round(CLOSE + .2, 2), 'end': round(STRIKE + .1, 2), 'keys': [dict(t=round(CLOSE + .5, 2), color='cfe0eac0'), dict(t=round(STRIKE + .1, 2), color='cfe0ea00')]})
        lines.append({'from': [round(near_[0], 2), 1.2, round(near_[2], 2)], 'to': [0, .6, 0], 'width': .1, 'color': 'e4eef4f0', 'start': round(STRIKE - .02, 2), 'end': round(STRIKE + .22, 2), 'keys': [dict(t=round(STRIKE + .22, 2), width=.02, color='e4eef400')]})
    sounds = heard('the_shattered', crack=[(P, 1, .8), (P + .45, .8, 1.27), (P + .75, .8, 1.45), (CLOSE, 1, .6)], shatter=[(BURST, 1, 1), (STRIKE, 1.2, .8), (GONE, .7, 1.2)], through=[(IN, .8, 1.2)],
                   step=[(GO + n * TICK, .45, .9) for n in range(7, ROUND, 7)], hurt=[(HIT, 1, 1)]) + [dict(t=round(STRIKE, 2), sound='minecraft:entity.player.hurt', volume=.8, pitch=1), dict(t=round(HIT, 2), sound='minecraft:entity.player.attack.strong', volume=.8, pitch=1)]
    floor = [block('minecraft:snow_block', -6, -1, -5, 13, 1, 11)]
    things = [block('ornament_spruce_leaves', -5, 0, 4, 2, 2, 2), block('ornament_spruce_leaves', -5, 2, 5, 1, 1, 1), block('green_ornament_glass', 3, 0, 4, 2, 2, 2), block('ornament_cap', 3, 2, 4), block('minecraft:snow_block', -3, 0, 5, 1, 1, 1), block('minecraft:snow_block', 5, 0, 5, 2, 1, 1)]
    write('the_shattered', round(END, 2), dict(yaw=8, pitch=27, zoom=1), floor + things, [*figures, you], dust, lines, sounds)
    shots('the_shattered', [{'from': 0, 'to': round(OVER - .1, 2)}, {'from': round(OVER - .1, 2), 'to': round(END, 2)}], crop=[0, .12, 1, .76])


# ------------------------------------------------------------------------------------------------------ the jewel box
def jewel_box():
    rng = random.Random(8)
    GOLD, FROST = ('f0c060', 'f6d98a', 'd9a441'), ('d5e4e8', 'eaf2f4')
    who = Actor((-3.1, 0, 1.2), toward((-3.1, 0, 1.2), (-1.8, 0, -.6)), mob='geode_tortoise', variant='gold', animation='misc.idle')
    here = (.35, 0, .5)
    t = who.go(.1, speed(.17, 1.1), (-1.9, 0, -.45), (-.7, 0, .1), here, soft=.4)
    who.turn(t, t + .4, -90)
    GAZE = round(t + .45, 2)
    OPEN = GAZE + 2.2
    POSE = OPEN + 2.4
    CLAP = POSE + 3.0
    SLIDE = CLAP + .6
    PEEK = SLIDE + 2.2
    IDLE = PEEK + 3.4
    for at, clip in ((GAZE, 'gaze'), (OPEN, 'open'), (POSE, 'pose'), (CLAP, 'clap'), (SLIDE, 'slide')):
        who.key(at, animation='misc.' + clip)
    who.stay(SLIDE)
    # the slide, tick by tick, as GeodeTortoise.slide does it; at x = 3 there is a crystal in the way
    way, spin, at, yaw, bumps, skids = [.17, 0, -.012], -34, list(here), who.yaw, [], []
    for n in range(44):
        grip = min(1, (n + 1) / 6) ** 2
        step = [v * grip for v in way]
        if n % 5 == 0 and math.hypot(*step) > .032:
            skids.append((SLIDE + n * TICK, round(math.hypot(*step) * 4, 2), 1.2))
        if at[0] + .475 + step[0] * 1.2 > 3:
            bumps.append(SLIDE + n * TICK)
            way, step, spin = [v * -.6 for v in way], [v * -.6 for v in step], -spin
        at = plus(at, step)
        yaw += spin * grip
        who.keys.setdefault(round(SLIDE + (n + 1) * TICK, 3), {}).update(at=[round(v, 3) for v in at], yaw=round(yaw, 1))
        if n >= 5:
            way, spin = [v * .945 for v in way], spin * .93
    who.at, who.yaw = [round(v, 3) for v in at], yaw
    who.key(PEEK, animation='misc.peek').key(IDLE, animation='misc.idle')
    END = IDLE + 1.6
    over = (here[0], .95, here[2])

    def glitter(t, n): return bits(rng, n, over, t, GOLD, up=(.1, .7), wide=.25, spread=.32, scale=(.035, .06), long=.8, gravity=.4)
    dust = [b for k in range(36, 48, 3) for b in glitter(OPEN + k * TICK, 1)] + [b for k in range(0, 60, 3) for b in glitter(POSE + k * TICK, 1)] + glitter(CLAP + .15, 10)
    for at_, much, _ in skids:
        near_ = who.keys[round(at_ + TICK, 3)]['at']
        dust += bits(rng, 3, (near_[0], .05, near_[2]), at_, FROST, up=(.3, .9), wide=.6, spread=.3, scale=(.04, .07), long=.4)
    sounds = heard('geode_tortoise', creak=[(OPEN + 1.45, .9, 1)], glitter=[(OPEN + 2.0, 1, 1)] + [(POSE + n * TICK, .6, .9 + n * .008) for n in range(4, 60, 15)], clap=[(CLAP + .15, 1, 1)] + [(b, .3, 1.6) for b in bumps], slide=skids)
    floor = ground(-4, -2, 'ssssssssss', 'ssssmmmsss', 'ssssmmmsss', 'ssssmmmsss', 'ssssssssss', 'ssssssssss', s='minecraft:stone', m='mirror_ice')
    things = [block('gold_solstice_crystal_block', 3, 0, 0, 1, 1, 1), block('gold_crystal_cluster', 3, 1, 0), block('minecraft:stone', 3, 0, 1, 2, 2, 2), block('emerald_solstice_crystal_block', -3, 0, 3, 1, 2, 1), block('emerald_crystal_cluster', -3, 2, 3), block('emerald_solstice_crystal_block', -2, 0, 3), block('minecraft:stone', -4, 0, 3, 1, 1, 1),
              block('minecraft:stone', 1, 0, 3, 2, 1, 1), block('gold_crystal_cluster', 1, 1, 3)]
    write('geode_tortoise', round(END, 2), dict(yaw=-32, pitch=24, zoom=1), floor + things, [who], dust, (), sounds)
    shots('geode_tortoise', [{'from': 0, 'to': round(OPEN - .3, 2), 'yaw': -20}, {'from': round(OPEN - .3, 2), 'to': round(SLIDE - .15, 2), 'yaw': -42, 'pitch': 26, 'zoom': .82, 'crop': [0, .11, 1, .75]}, {'from': round(SLIDE - .15, 2), 'to': round(END, 2), 'yaw': -14}], crop=[0, .14, 1, .75])


# ------------------------------------------------------------------------------------------------------ the light that was in the chandelier
def three_colors():
    rng = random.Random(21)
    COLORS, WHITE = ('f0c86e', '84d6a2', 'b596e0'), 'e8f4f6'
    CRYSTAL = (-.5, 2.5, 4.5)
    MIDDLE, FAN = .44, 17
    EYE = (-.1, .28, -.95)
    figures, rays, dust, sounds = [], [], [], []

    def heart(at): return plus(at, (0, 1.2, 0))
    def arm(at, yaw, k): return plus(heart(at), ahead(yaw + 120 * (k + 1)))

    def ray(a, b, color, start, end, wide, how):
        rays.append({'from': [round(v, 3) for v in a], 'to': [round(v, 3) for v in b], 'width': wide, 'color': color + how, 'start': round(start, 2), 'end': round(end, 2)})

    def light(a, b, color, hint, hot, out, gone):
        """A thread as a hint, a shaft when it burns, and for a moment a thread again."""
        ray(a, b, color, hint, min(hot, gone), .045, '70')
        if hot < out:
            ray(a, b, color, hot, out, .26, '78')
            pale = ''.join(f'{round(int(color[i:i + 2], 16) * .4 + 255 * .6):02x}' for i in (0, 2, 4))
            ray(plus(a, EYE, .04), plus(b, EYE, .04), pale, hot, out, .09, 'ff')            # a little nearer to the camera than its coat
        if out < gone:
            ray(a, b, color, out, gone, .045, '70')

    def floor_or_far(a, way, far=15):
        k = far if way[1] >= 0 else min(far, a[1] / -way[1])
        return plus(a, way, k)

    def attack(F, prism, at, first_yaw, you, lens, struck_at=None):
        """From the moment it draws its arms in. Without struck_at the light burns to its end; with it the middle lens is turned, and the light comes home."""
        prism.key(F, animation='misc.focus', at=at, yaw=first_yaw)
        prism.key(F + 1.8, animation='misc.burn')
        BURN = F + 1.8
        BACK = BURN + .3
        chest = plus(you, (0, .99, 0))
        flat = [you[0] - lens[0], 0, you[2] - lens[2]]
        flat = [v / math.hypot(*flat) for v in flat]
        way = plus(chest, lens, -1)
        way = [v / math.hypot(*way) for v in way]
        yaw = prism.yaw
        starts, ways = [], []
        for k in range(3):
            starts.append(plus(lens, (flat[2], 0, -flat[0]), (k - 1) * .72))
            a = math.radians((k - 1) * FAN)
            ways.append([way[0] * math.cos(a) + way[2] * math.sin(a), way[1], way[2] * math.cos(a) - way[0] * math.sin(a)])
        for k in range(3):
            begin, to = arm(at, yaw, k), starts[k]
            turn, goal = yaw + 120 * (k + 1), toward((0, 0, 0), ways[k])
            f = Actor(plus(begin, (0, -MIDDLE, 0)), turn, mob='prism_facet', variant='abc'[k], animation='misc.idle', start=round(F + .35, 3))
            for n in range(1, 12):
                u = n / 11
                u = 1 - (1 - u) ** 2
                turn += ((goal - turn + 180) % 360 - 180) * .35
                f.key(F + .35 + n * TICK, at=plus([begin[i] + (to[i] - begin[i]) * u for i in range(3)], (0, -MIDDLE, 0)), yaw=goal if n == 11 else turn)
            if struck_at and k == 1:
                f.key(struck_at, animation='misc.struck')
            leaves, takes = (BACK, 8) if struck_at else (BURN + 1.55, 13)
            f.stay(leaves)
            from_, turn = list(f.at), f.yaw
            for n in range(1, takes + 1):
                u = n / takes
                u = u * u * (3 - 2 * u)
                there = heart([at[0], max(0, at[1] - .16 * n), at[2]]) if struck_at else arm(at, yaw, k)
                turn += ((yaw + 120 * (k + 1) - turn + 180) % 360 - 180) * .3
                f.key(leaves + n * TICK, at=[from_[i] + (there[i] - (MIDDLE if i == 1 else 0) - from_[i]) * u for i in range(3)], yaw=turn)
            f.head['end'] = round(leaves + takes * TICK, 3)
            figures.append(f)
        HINT, OUT, GONE = F + .9, BURN + 1.55, BURN + 1.8
        if struck_at:
            OUT = GONE = BACK
        light(heart(at), CRYSTAL, WHITE, HINT, BURN, OUT, GONE)
        light(CRYSTAL, lens, WHITE, HINT, BURN + .15, OUT, GONE)
        for k in range(3):
            end = floor_or_far(starts[k], ways[k])
            if struck_at and k == 1:
                ray(starts[k], end, COLORS[k], HINT, struck_at, .045, '70')
                light(starts[k], heart(at), COLORS[k], struck_at, BACK - .1, BACK + .05, BACK + .05)
            else:
                light(starts[k], end, COLORS[k], HINT, BURN + .3, OUT, GONE)
                if not struck_at:
                    dust.extend(b for n in range(8, 31, 7) for b in bits(rng, 1, (end[0], end[1] + .05, end[2]), BURN + n * TICK, ('f4f8fa',), up=(.3, .8), wide=.4, scale=(.05, .08), long=.5))
        for n in range(0, 36, 9):
            dust.extend(bits(rng, 1, heart(at), F + n * TICK, ('fbf8ee', 'f2ecd8'), up=(-.2, .3), wide=.3, spread=.5, scale=(.04, .07), long=.8, gravity=0))
        sounds.extend(heard('prism', focus=[(F, 1.2, 1)], beam=[(BURN, .7, 1.3), (BURN + .15, .7, 1.3), (BURN + .3, .7, 1.3)], **(dict(fail=[(BACK, 1.2, .6)]) if struck_at else {})))
        if struck_at:
            sounds.extend(heard('prism', turn=[(struck_at, 1, 1.4)]))
        return BURN

    # it hangs there and turns to whoever comes in
    A, B, C = (-3.3, 1.2, 1.6), (-3.7, 1.4, -1.2), (-4.0, 1.3, 1.1)
    YOU = (1.6, 0, -.6)
    prism = Actor(A, 40, mob='prism', animation='misc.idle')
    you = Actor((4.6, 0, -1.7), 80, player=True, skin='teal', item='minecraft:iron_sword')
    prism.turn(.5, 1.5, toward(A, YOU))
    t = you.go(.1, 3.4, (3.2, 0, -1.35), YOU, face=toward(YOU, A))
    you.key(t, lookPitch=0).key(t + .3, lookPitch=-14)
    F1 = 1.9
    lens = (1.25, 2.1, 3.1)
    BURN = attack(F1, prism, A, toward(A, YOU), YOU, lens)
    # the lenses fly past, and one looks after them
    you.key(F1 + .5, lookYaw=0).key(F1 + .95, lookYaw=-62, lookPitch=-14).key(BURN + .28, lookYaw=-66)
    for k, n in enumerate((6, 19)):
        hit = BURN + n * TICK
        you.stay(hit).key(hit, hurt=True, lookPitch=(12, 26)[k])
        you.key(hit + .1, crouch=True).key(hit + .15, roll=5).key(hit + .35, roll=-4).key(hit + .5, roll=0)
        sounds.append(dict(t=round(hit, 2), sound='minecraft:entity.player.hurt_freeze', volume=.8, pitch=1))
    you.key(BURN + 1.9, crouch=False, lookYaw=-20).key(BURN + 2.3, lookYaw=0, lookPitch=-12)
    FREE = BURN + 3.0
    prism.key(BURN + 1.8, animation='misc.gather').key(FREE, animation='misc.idle').stay(FREE)
    # it takes another place, and one goes for it. It has a long icicle for that
    t = prism.go(FREE + .05, 2.3, (-4.0, 1.5, .2), B, face=toward(B, YOU), soft=.5)
    RUN = FREE + .7
    close = plus((B[0], 0, B[2]), ahead(toward(B, YOU)), 1.95)
    you.turn(RUN - .45, RUN - .05, toward(YOU, B))
    t = you.go(RUN, 4.3, close, face=toward(close, B))
    FLICK = max(t - .2, FREE + 1.6)
    prism.key(FLICK, animation='attack.flick', at=B, yaw=toward(B, close))
    HIT = FLICK + .35
    you.key(t, lookPitch=-24)
    you.stay(t)
    away = ahead(prism.yaw)
    down = struck(you, HIT, away, push=.42, up=.4)
    you.key(HIT + .12, pitch=-14, lookPitch=10).key(HIT + .5, pitch=0, crouch=True).key(HIT + 1.1, crouch=True).key(HIT + 1.35, crouch=False, lookPitch=-10)
    sounds.append(dict(t=round(HIT, 2), sound='minecraft:entity.player.hurt', volume=.8, pitch=1))
    you.stay(max(down, HIT + 1.3))
    prism.key(FLICK + .7, animation='misc.idle').stay(FLICK + .9)
    # round it goes, now here and now there, and one goes round with it
    HERE, THERE, F2 = (1.7, 0, .7), (-3.4, 1.9, 2.1), FREE + 7.7
    prism.go(FLICK + .95, 2.3, (-4.2, 1.8, .4), THERE, face=toward(THERE, HERE), soft=.5)
    prism.go(F2 - 1.55, 1.2, (-3.8, 1.5, 1.7), C, face=toward(C, HERE), soft=.4)
    SECOND = (1.1, 0, -.9)
    t = you.go(HIT + 1.7, 1.5, [(you.at[i] + HERE[i]) / 2 + (.25, 0, 0)[i] for i in range(3)], HERE, back=True, face=toward(HERE, THERE))
    assert t < F2 - 1.7, t
    you.go(F2 - 1.6, 1.3, (1.5, 0, -.1), SECOND, back=True, face=toward(SECOND, C))
    # now one knows what comes
    lens2 = (.55, 1.95, 2.75)
    TURN = F2 + 1.74
    you.stay(F2 + .6)
    here = list(you.at)
    BURN2 = attack(F2, prism, C, toward(C, here), here, lens2, struck_at=TURN)
    you.turn(F2 + .85, F2 + 1.1, toward(here, lens2))
    by = (.62, 0, 1.2)
    t = you.go(F2 + 1.1, 5.4, by, face=toward(by, lens2), soft=.15)
    you.key(TURN - .1, swing=True, lookPitch=-12)
    BACK = BURN2 + .3
    prism.key(BACK - .001, at=C, yaw=prism.yaw)
    prism.key(BACK, animation='misc.dazed', hurt=True)
    at, v = list(C), 0
    for n in range(1, 30):
        v = (v - .08) * .98
        at[1] = max(0, at[1] + v)
        prism.key(BACK + n * TICK, at=at)
        if at[1] == 0:
            break
    dust.extend(bits(rng, 12, heart(C), BACK, ('fbf8ee', 'f0c86e', '84d6a2', 'b596e0'), up=(-.4, 1.6), wide=1.6, spread=.3, scale=(.05, .09), long=.9, gravity=1))
    you.turn(BACK + .15, BACK + .45, toward(you.at, at))
    beside = plus(at, ahead(toward(at, you.at)), 1.75)
    t = you.go(BACK + .5, 4.6, beside, face=toward(beside, at))
    BLOW = t + .15
    you.key(BLOW - .1, swing=True, lookPitch=14).stay(BLOW)
    struck(prism, BLOW, ahead(you.yaw), push=.2, up=.3)
    sounds.append(dict(t=round(BLOW, 2), sound='minecraft:entity.player.attack.strong', volume=.8, pitch=1))
    sounds.extend(heard('prism', hurt=[(BACK, 1, 1), (BLOW, 1, 1.05)]))
    UP = BACK + 3.0
    prism.stay(UP).key(UP, animation='misc.idle')
    you.key(BLOW + .5, lookPitch=10)
    you.stay(BLOW + .7)
    you.go(BLOW + .75, 1.7, plus(you.at, ahead(you.yaw), -1.0), back=True, face=you.yaw)
    top = [prism.at[0] - .2, 1.3, prism.at[2] + .1]
    prism.go(UP + .05, 1.5, top, face=toward(top, you.at), soft=.5)
    you.key(UP + .1, lookPitch=6).key(UP + .9, lookPitch=-12)
    END = UP + 1.9
    floor = [block('minecraft:deepslate', -7, -1, -5, 14, 1, 11)]
    things = [block('emerald_solstice_crystal_block', -1, 0, 4, 1, 3, 1), block('emerald_crystal_cluster', -1, 3, 4), block('emerald_solstice_crystal_block', 0, 0, 5, 1, 2, 1), block('gold_solstice_crystal_block', 4, 0, 4, 1, 2, 1), block('gold_crystal_cluster', 4, 2, 4), block('minecraft:deepslate', 5, 0, 4, 2, 1, 2),
              block('emerald_crystal_cluster', 2, 0, 5)]
    write('prism', round(END, 2), dict(yaw=6, pitch=16, zoom=1), floor + things, [prism, *figures, you], dust, rays, sounds)
    shots('prism', [{'from': 0, 'to': round(FREE, 2)}, {'from': round(FREE, 2), 'to': round(F2 - .2, 2)}, {'from': round(F2 - .2, 2), 'to': round(END, 2)}], crop=[0, .14, 1, .64])
    print('prism:', dict(F1=F1, BURN=round(BURN, 2), FREE=round(FREE, 2), FLICK=round(FLICK, 2), F2=round(F2, 2), TURN=round(TURN, 2), BACK=round(BACK, 2), BLOW=round(BLOW, 2), END=round(END, 2)))


class Plain:
    """An actor that only stands there."""
    def __init__(self, what): self.what = what
    def json(self): return self.what


def shots(name, all_, crop=None, **more):
    """Where the film is cut, which part of the picture is kept, and what else the camera has to know."""
    if crop:
        all_ = [{'crop': crop, **one} for one in all_]
    path = pathlib.Path(__file__).resolve().parent / f'{name}.json'
    text = path.read_text(encoding='utf-8')
    extra = ''.join(f' "{k}": {json.dumps(v)},\n' for k, v in {'shots': all_, **more}.items() if v)
    path.write_text(text.replace(' "camera":', extra + ' "camera":', 1), encoding='utf-8', newline='\n')


SCENES = dict(bauble_hermit=hermits, the_shattered=ring, geode_tortoise=jewel_box, prism=three_colors)
if __name__ == '__main__':
    for name in sys.argv[1:] or SCENES:
        SCENES[name]()
