"""How the wild creatures walk, told to Moblab.

In the game the *Looks classes move the legs in Java, on top of the clips. Moblab cannot read Java, so the same formulas stand here once more and are written as Molang
into tools/mobs/wild/gaits.json. Whoever changes a gait in Java changes it here too.

    python tools/mobs/gaits.py
"""
import json
import math
import pathlib
import re

ROOT = pathlib.Path(__file__).resolve().parents[2]
JAVA = ROOT / 'src/main/java/dev/frostbound/wild'
CLIPS = ROOT / 'src/main/resources/assets/frostbound'


class X:
    """A formula of the game, in radians, that writes itself down as Molang, in degrees."""
    def __init__(self, s): self.s = s
    def __neg__(self): return X('(0-%s)' % self.s)
    def __add__(self, o): return X('(%s+%s)' % (self.s, x(o)))
    def __radd__(self, o): return X('(%s+%s)' % (x(o), self.s))
    def __sub__(self, o): return X('(%s-%s)' % (self.s, x(o)))
    def __rsub__(self, o): return X('(%s-%s)' % (x(o), self.s))
    def __mul__(self, o): return X('%s*%s' % (self.s, x(o)))
    def __rmul__(self, o): return X('%s*%s' % (x(o), self.s))


def x(v): return v.s if isinstance(v, X) else ('%.5f' % v).rstrip('0').rstrip('.') if v >= 0 else '(0-%s)' % x(-v)
def sin(v): return X('math.sin(%s*57.29578)' % x(v))
def cos(v): return X('math.cos(%s*57.29578)' % x(v))
def most(a, b): return X('math.max(%s,%s)' % (x(a), x(b)))
def least(a, b): return X('math.min(%s,%s)' % (x(a), x(b)))
def size(v): return X('math.abs(%s)' % x(v))


SPIN = 14             # degrees a tick: the letters of the Unanswered at their quietest
POS, SPEED, SECONDS = X('query.walk_pos'), X('query.walk_speed'), X('query.life_time')
AGE = SECONDS * 20
LOOKS = X('query.head_pitch'), X('query.head_yaw')
ROLLED = POS * 0.25          # blocks covered: below a quarter of a block a tick the game counts four times the way
PI = math.pi


class Gait:
    def __init__(self): self.bones = {}
    def turn(self, bone, a=0, b=0, c=0): self.add(bone, 'rotation', (a, b, c), 180 / PI)
    def looks(self):
        """The head turns to what it looks at, as in GeoRenderers. Moblab does that by itself only for creatures without a gait of their own."""
        self.turn('head', LOOKS[0] * (PI / 180), LOOKS[1] * (PI / 180))

    def lift(self, bone, y): self.add(bone, 'position', (0, y, 0), 1)

    def add(self, bone, what, values, unit):
        row = self.bones.setdefault(bone, {}).setdefault(what, [0, 0, 0])
        for i, v in enumerate(values):
            if isinstance(v, X) or v:
                new = v * unit
                row[i] = new if not isinstance(row[i], X) and row[i] == 0 else row[i] + new


GAITS = {}


def gait(mob, java=None):
    def keep(f):
        g = Gait()
        f(g)
        GAITS[mob] = (g, java or ''.join(w.capitalize() for w in mob.split('_')))
        return f
    return keep


def walks(pos, speed=1.0): return POS * pos, least(1, SPEED * speed)


def quadruped(g):
    pos, speed = walks(.6662)
    legs = cos(pos) * 1.3 * speed
    for leg, way in (('hr', 1), ('hl', -1), ('fr', -1), ('fl', 1)): g.turn('leg_' + leg, legs if way > 0 else -legs)


def twos(g, step, *rows):
    """The usual: bones that swing with a step or against it."""
    for bone, much in rows: g.turn(bone, step * much)


# ------------------------------------------------------------------------------------------------ bog apothecary, archives
@gait('tonic_toad')
def _(g):
    pos, speed = walks(1.1, 1.5)
    twos(g, cos(pos) * speed, ('arm_r', .7), ('arm_l', -.7), ('leg_r', -.6), ('leg_l', .6))
    g.turn('body', 0, 0, sin(pos) * .06 * speed)
    g.turn('house', 0, 0, -sin(pos - .5) * .07 * speed)
    g.lift('body', size(sin(pos)) * .7 * speed)
    for herb in ('sage', 'thyme', 'mint'): g.bones[herb] = {'scale': [.6, .5, .6]}             # seedlings, as long as it has eaten none


@gait('bog_distiller')
def _(g):
    pos, speed = walks(.9, 1.4)
    third = 2 * PI / 3
    g.turn('leg_r', cos(pos) * .6 * speed)
    g.turn('leg_l', cos(pos + third) * .6 * speed)
    g.turn('leg_b', cos(pos + third * 2) * .6 * speed)
    g.turn('torso', cos(pos + third * 2) * .05 * speed, 0, sin(pos) * .09 * speed)
    g.turn('beak', sin(pos * 2) * .07 * speed)
    twos(g, cos(pos) * speed, ('arm_r', -.35), ('arm_l', .35))


@gait('bookworm')
def _(g):
    pos, speed = walks(2, 2)
    up = [most(0, sin(pos + k * 1.25)) * 2.3 for k in range(5)]
    along, tilt = [cos(pos + k * 1.25) * 1.1 for k in range(5)], [cos(pos + k * 1.25) * -.13 for k in range(5)]
    for k in range(5):
        by = k + 1 if k < 2 else k - 1 if k > 2 else None
        less = lambda row: (row[k] if by is None else row[k] - row[by]) * speed
        g.add('seg_%d' % (k + 1), 'position', (0, less(up), less(along)), 1)
        g.turn('seg_%d' % (k + 1), less(tilt))
    g.turn('head', tilt[0] * -.8 * speed)
    g.looks()
    g.turn('ribbon', sin(pos + 5.6) * .25 * speed, sin(pos * .5) * .2 * speed)
    twos(g, sin(pos) * speed, ('arm_r', .6), ('arm_l', -.6))


@gait('the_overdue')
def _(g):
    g.looks()
    pos, speed = walks(.5, 1.6)
    heave, late = sin(pos), sin(pos - .7)
    g.turn('body', heave * .04 * speed)
    g.turn('torso', (heave * .09 + .06) * speed)
    g.turn('head', heave * -.08 * speed)
    g.turn('pile', late * -.05 * speed, 0, sin(pos * .5) * .03 * speed)
    for k in range(1, 7): g.turn('tome_%d' % k, 0, 0, sin(pos - .35 * k) * .014 * speed)


# ------------------------------------------------------------------------------------------------ astral, bellflower
@gait('comet_fox')
def _(g):
    pos, speed = walks(.9, 1.3)
    twos(g, cos(pos) * .75 * speed, ('leg_fr', 1), ('leg_hl', 1), ('leg_fl', -1), ('leg_hr', -1))
    g.turn('body', sin(pos * 2) * .03 * speed)
    for k, bone in enumerate(('tail', 'tail_1', 'tail_2')):
        g.turn(bone, (sin(pos * 2 - .9 * (k + 1)) * .1 + .08) * speed, sin(pos - .8 * (k + 1)) * .14 * speed)


@gait('the_starless')
def _(g):
    pos, speed = walks(.62)
    twos(g, cos(pos) * speed, ('leg_r', .7), ('leg_l', -.7), ('arm_r', -.25), ('arm_l', .35))
    g.turn('torso', SPEED * .05, 0, sin(pos) * .04 * speed)
    g.turn('hem', sin(pos * 2) * .05 * speed)
    g.turn('page', (sin(pos * 2 - .8) * .09 + .16) * speed, 0, sin(pos - .8) * .07 * speed)


@gait('muff_bee')
def _(g):
    goes, beat = least(1, SPEED * 2.2), sin(AGE * 2.3)
    g.lift('root', goes * (sin(AGE * .33) * 1.6 + 4.5 + beat * .4))
    g.turn('body', goes * .14, 0, sin(AGE * .21) * .12 * goes)
    g.turn('wing_r', 0, 0, (beat * .75 + .35) * goes)
    g.turn('wing_l', 0, 0, -(beat * .75 + .35) * goes)
    for k, row in enumerate('fmh'):
        for side in 'rl': g.turn('leg_' + row + side, (sin(AGE * .7 + k * 1.3 + (PI if side == 'l' else 0)) * .42 + .3) * goes)


@gait('last_dance')
def _(g):
    pos, goes = walks(.9, 1.5)
    leg = cos(pos) * .55 * goes
    twos(g, leg, ('leg_r', 1), ('leg_l', -1))
    g.turn('tail_r', goes * .16 + most(0, leg) * .8)
    g.turn('tail_l', goes * .16 + most(0, -leg) * .8)
    g.turn('body', 0, leg * .12)
    g.lift('body', (.5 - cos(pos * 2) * .5) * .8 * goes)


# ------------------------------------------------------------------------------------------------ candy cane, caramel
@gait('crookback')
def _(g):
    pos, speed = walks(.6)
    step = cos(pos) * speed
    twos(g, step, ('leg_r', .8), ('leg_l', -.8), ('arm_l', .35), ('arm_r', -.18), ('crook', .18))
    g.turn('body', 0, 0, step * .05)


@gait('cane_crane')
def _(g):
    pos, speed = walks(.8)
    for side, phase in (('r', pos), ('l', pos + PI)):
        swing, lift = cos(phase) * .62 * speed, most(0, sin(phase)) * speed
        g.turn('leg_' + side, swing + lift * .5)
        g.turn('shin_' + side, lift * -1.15)
        g.turn('foot_' + side, lift * .95 - swing)
    g.turn('neck', sin(pos * 2) * .12 * speed)
    g.turn('head', sin(pos * 2) * -.12 * speed)


@gait('pipe_ferret')
def _(g):
    pos, speed = walks(1.3, 1.5)
    wave = sin(pos) * speed
    twos(g, wave, ('front', .2), ('rear', -.2), ('head', -.16), ('tail', .25))
    g.turn('leg_fr', cos(pos) * .9 * speed)
    g.turn('leg_fl', cos(pos - .7) * .9 * speed)
    g.turn('leg_hr', cos(pos) * -.9 * speed)
    g.turn('leg_hl', cos(pos - .7) * -.9 * speed)
    g.turn('tail_2', sin(pos - .8) * .2 * speed)
    g.lift('ferret', most(0, wave) * 1.6)


@gait('the_fitter')
def _(g):
    pos, speed = walks(.75, 1.5)
    twos(g, cos(pos) * speed, ('leg_r', .75), ('leg_l', -.75), ('arm_l', .45), ('arm_r', -.25))
    g.turn('torso', speed * .05, 0, sin(pos) * .09 * speed)


# ------------------------------------------------------------------------------------------------ chocolate, clockwork
gait('truffle_pig')(quadruped)


@gait('the_unset')
def _(g):
    pos, speed = walks(1)
    flows = sin(pos * .45) * speed
    g.turn('torso', (cos(pos * .9) * .07 + .16) * speed, flows * .24, flows * -.09)
    twos(g, flows, ('arm_r', .4), ('arm_l', -.4))


@gait('wind_up_hare')
def _(g):
    pos, speed = walks(.9, 1.4)
    reach = cos(pos) * speed
    g.turn('key', 0, 0, POS * .9)
    g.turn('cog_r', POS * .6)
    g.turn('cog_l', POS * .6)
    g.lift('root', most(0, sin(pos)) * 4 * speed)
    g.turn('body', reach * -.24)
    g.turn('head', reach * .16)
    for side, late in (('r', 0), ('l', .25)):
        g.turn('leg_h' + side, cos(pos - late) * .8 * speed)
        g.turn('foot_' + side, most(0, cos(pos - late)) * .5 * speed)
        g.turn('leg_f' + side, cos(pos - late) * -.75 * speed)
        g.turn('ear_' + side, (sin(pos - .9) * .22 - .12) * speed)


@gait('frozen_jack')
def _(g):
    """He walks to the beat of his own clock: twelve ticks a step, the first five of them moving. Between two beats he is walking too (scenes say "walk": 1), he only does not move."""
    side = X('math.clamp(%s*1.65,(0-1),1)' % sin((AGE - 2.5) * (PI / 12)).s)
    leg = side * .7 * least(1, SPEED * 4)
    g.lift('root', leg * leg * -5.3)
    for bone, way in (('leg_r', 1), ('leg_l', -1), ('foot_r', -1), ('foot_l', 1)): g.turn(bone, leg if way > 0 else -leg)
    g.turn('chest', 0, leg * .16, leg * .1)
    g.turn('arms', 0, leg * -.1)
    g.turn('pendulum', 0, 0, cos(AGE * (PI / 12)) * math.radians(16))


# ------------------------------------------------------------------------------------------------ coral, crystal, fjord
@gait('chandelier_jelly')
def _(g): pass


@gait('the_lure')
def _(g): pass


@gait('geode_tortoise')
def _(g):
    pos, speed = walks(2, 3.5)
    for k, leg in enumerate(('hr', 'fr', 'hl', 'fl')):
        g.turn('leg_' + leg, cos(pos - k * PI / 2) * .62 * speed)
        g.lift('leg_' + leg, most(0, sin(pos - k * PI / 2)) * .9 * speed)
    g.turn('body', 0, 0, sin(pos) * .05 * speed)
    g.turn('neck', sin(pos * 2) * .08 * speed)


@gait('prism')
def _(g):
    g.turn('body', SPEED * .22)
    for k in range(3): g.turn('tail_%d' % k, SPEED * .16)


@gait('bosun_seal')
def _(g):
    pos, speed = walks(1.4, 2.5)
    heave = sin(pos) * speed
    g.lift('body', most(0, sin(pos - .9)) * 1.7 * speed)
    g.turn('body', sin(pos - 1.1) * .1 * speed, 0, sin(pos * .5) * .03 * speed)
    g.turn('chest', heave * -.3 - speed * .05)
    g.turn('head', heave * .2)
    g.looks()
    g.turn('rear', sin(pos - 1.7) * .24 * speed - speed * .08)
    g.turn('tail', sin(pos - 2.4) * .32 * speed)
    g.turn('arm_r', heave * .3, cos(pos) * .7 * speed)
    g.turn('arm_l', heave * .3, cos(pos) * -.7 * speed)


@gait('the_figurehead')
def _(g):
    g.looks()
    pos, speed = walks(.7, 2)
    g.turn('hull', sin(pos) * .09 * speed - speed * .03, 0, sin(pos * .5) * .12 * speed)


# ------------------------------------------------------------------------------------------------ geyser, gingerbread, glacier
@gait('geyser_otter')
def _(g):
    pos, speed = walks(1.5, 1.3)
    arch = sin(pos) * speed
    g.lift('root', most(0, arch) * 1.1)
    for leg, late, much in (('fr', 0, .9), ('fl', .5, .9), ('hr', .2, -.9), ('hl', .7, -.9)): g.turn('leg_' + leg, cos(pos - late) * much * speed)
    twos(g, arch, ('body', -.12), ('chest', .24), ('head', -.12))
    g.turn('tail', sin(pos - .9) * .2 * speed)
    g.turn('tip', sin(pos - 1.5) * .24 * speed)


@gait('encruster')
def _(g):
    pos, speed = walks(1.05, 1.4)
    step = cos(pos) * speed
    g.lift('root', size(step) * -.8)
    g.turn('leg_r', step * .9)
    g.turn('leg_l', step * -.55, 0, speed * -.06)
    g.turn('torso', speed * .05, 0, sin(pos) * -.1 * speed)
    g.turn('arm_l', step * .25)
    g.turn('string', sin(pos - .8) * .35 * speed, 0, step * .15)


@gait('waffle_golem')
def _(g):
    pos, speed = walks(.9, 1.4)
    step = cos(pos) * speed
    twos(g, step, ('leg_r', .9), ('leg_l', -.9))
    g.turn('body', 0, 0, sin(pos) * .16 * speed)
    g.turn('arm_r', step * -.4, 0, speed * .12)
    g.turn('arm_l', step * .4, 0, speed * -.12)
    g.turn('butter', 0, sin(pos - .9) * .22 * speed)


@gait('stale_man')
def _(g):
    pos, speed = walks(.55, 1.3)
    twos(g, cos(pos) * speed, ('leg_r', .45), ('leg_l', -.45))
    g.turn('root', 0, 0, sin(pos) * .17 * speed)


@gait('toboggan_penguin')
def _(g):
    pos, speed = walks(1.3, 2)
    step, sway = cos(pos) * speed, sin(pos) * speed
    twos(g, step, ('leg_r', .6), ('leg_l', -.6))
    g.turn('body', 0, step * .1, sway * .15)
    g.turn('head', 0, 0, sway * -.1)
    g.turn('arm_r', 0, 0, speed * .35)
    g.turn('arm_l', 0, 0, speed * -.35)


@gait('serac')
def _(g):
    pos, speed = walks(.9, 2)
    for k in range(1, 4): g.turn('piece_%d' % k, 0, sin(pos - .7 * k) * .16 * speed, cos(pos - .7 * k) * .03 * speed)
    g.turn('tower', 0, sin(pos) * .12 * speed, sin(pos) * .05 * speed)


# ------------------------------------------------------------------------------------------------ marshmallow, music box
@gait('mallow_bear')
def _(g):
    pos, speed = walks(.95, .6)                # the renderer takes four tenths of its walking speed away
    for k, leg in enumerate(('hr', 'fr', 'hl', 'fl')): g.turn('leg_' + leg, cos(pos - k * PI / 2) * 2.4 * speed)
    g.turn('body', 0, 0, sin(pos) * .07 * speed)
    g.turn('head', 0, 0, sin(pos) * -.05 * speed)


@gait('tall_tale')
def _(g):
    pos, speed = walks(.5, 1.6)
    for k in range(1, 7): g.turn('told_%d' % k, speed * .05, 0, sin(pos - .6 * k) * .07 * speed)
    for side in 'rl': g.turn('arm_' + side, speed * .12)


@gait('fiddle_cricket')
def _(g):
    goes = least(1, SPEED * 2)
    up = size(sin(POS * .8)) * goes
    g.lift('root', up * 3.2)
    g.turn('body', goes * .2)
    g.turn('head', goes * -.16)
    for side in 'rl':
        g.turn('thigh_' + side, up * -.5)
        g.turn('shin_' + side, up)
        g.turn('leg_' + side, up * .5)
        g.turn('feeler_' + side, goes * .35 - up * .5)


@gait('frozen_prima')
def _(g):
    goes = least(1, SPEED * 2.5)
    g.turn('figure', goes * -.05, 0, sin(AGE * 1.9) * .02 * goes)
    g.turn('key', 0, 0, sin(AGE * 1.3) * .06 * goes)


# ------------------------------------------------------------------------------------------------ observatory, orchard, ornament
@gait('stargazing_marmot')
def _(g):
    pos, speed = walks(1.1, 1.4)
    for bone, late, much in (('arm_r', 0, .8), ('arm_l', -.5, .8), ('leg_hr', 1.6, .5), ('leg_hl', 1.1, .5)): g.turn(bone, cos(pos - late) * much * speed)
    g.turn('body', sin(pos) * .1 * speed)
    g.turn('tail', sin(pos - .8) * .22 * speed)


@gait('the_orrery')
def _(g): g.turn('wheel', ROLLED * (1 / .9375))


gait('sugar_glider')(quadruped)


@gait('carder')
def _(g):
    pos, speed = walks(.55)
    step = cos(pos) * speed
    twos(g, step, ('leg_r', .75), ('leg_l', -.75))
    g.turn('apron', size(step) * -.35)
    g.turn('chest', speed * .06, step * .06)


@gait('bauble_hermit')
def _(g):
    pos, speed = walks(2.2, 2)
    for k in range(3):
        phase = pos + k * PI
        swing = cos(phase) * .5 * speed
        g.turn('leg_%dr' % k, 0, swing, most(0, sin(phase)) * .45 * speed)
        g.turn('leg_%dl' % k, 0, swing, most(0, sin(phase + PI)) * -.45 * speed)
    g.turn('body', 0, 0, sin(pos) * .05 * speed)


@gait('the_shattered')
def _(g):
    pos, speed = walks(.6662)
    twos(g, cos(pos) * speed, ('leg_r', .95), ('leg_l', -.95), ('arm_l', .6), ('arm_r', -.35))
    g.turn('rack', 0, 0, sin(pos - .7) * .07 * speed)
    g.turn('torso', speed * .05, 0, sin(pos) * -.05 * speed)


# ------------------------------------------------------------------------------------------------ patchwork, pine, praline
gait('patchwork_lamb')(quadruped)


@gait('coverlet')
def _(g): g.turn('roll', ROLLED * (1 / .375))


@gait('fir_hedgehog')
def _(g):
    pos, speed = walks(1.5, 1.6)
    twos(g, cos(pos) * .8 * speed, ('leg_hr', 1), ('leg_hl', -1), ('leg_fr', -1), ('leg_fl', 1))
    g.turn('body', 0, 0, sin(pos) * .05 * speed)
    g.turn('top', 0, 0, sin(pos - .7) * -.09 * speed)


@gait('hollow_caroler')
def _(g):
    pos, speed = walks(.5, 1.4)
    g.turn('root', speed * .12)
    g.lift('root', (1 - cos(pos * 2)) * .6 * speed)
    g.turn('body', 0, sin(pos) * .12 * speed, sin(pos) * .09 * speed)
    g.turn('chest', speed * .05, sin(pos) * -.1 * speed, sin(pos - .6) * -.08 * speed)
    g.turn('head', speed * -.14, 0, sin(pos - 1.0) * -.07 * speed)
    g.turn('tail_0', (sin(pos * 2) * .15 - .5) * speed, 0, sin(pos - 1.2) * .2 * speed)
    g.turn('tail_1', (sin(pos * 2 - .7) * .15 - .6) * speed, 0, sin(pos - 1.6) * .2 * speed)


@gait('jackalope')
def _(g):
    pos, speed = walks(.75, 1.4)
    up = most(0, sin(pos))
    for side, late in (('r', 0), ('l', .35)):
        g.turn('leg_h' + side, cos(pos) * .8 * speed)
        g.turn('leg_f' + side, cos(pos + late) * -.7 * speed)
        g.turn('ear_' + side, up * .35 * speed)
    g.turn('body', cos(pos) * .12 * speed)
    g.lift('root', up * 2.4 * speed)


@gait('the_stranger')
def _(g):
    pos, speed = walks(.6)
    twos(g, cos(pos) * speed, ('leg_r', .75), ('leg_l', -.75), ('coat_r', .3), ('coat_l', -.3), ('arm_r', -.25), ('arm_l', .25))
    g.turn('shin_r', most(0, sin(pos)) * .7 * speed)
    g.turn('shin_l', most(0, -sin(pos)) * .7 * speed)


# ------------------------------------------------------------------------------------------------ sleigh bells, snow globe, solstice
@gait('postal_owl')
def _(g):
    pos, speed = walks(1.2, 1.5)
    twos(g, cos(pos) * speed, ('leg_r', .8), ('leg_l', -.8))
    g.turn('body', 0, 0, sin(pos) * .12 * speed)


@gait('trace_hound')
def _(g):
    pos, speed = walks(.8)
    twos(g, cos(pos) * 1.05 * speed, ('leg_hr', 1), ('leg_fl', 1), ('leg_hl', -1), ('leg_fr', -1))
    g.looks()
    g.lift('root', size(sin(pos)) * .7 * speed)
    for k, leg in enumerate(('hr', 'hl', 'fl', 'fr')): g.turn('shin_' + leg, most(0, sin(pos + k % 2 * PI)) * .9 * speed)


@gait('snow_macaque')
def _(g):
    pos, speed = walks(1.4)
    g.lift('root', size(cos(pos)) * -.7 * speed)
    twos(g, cos(pos) * speed, ('leg_r', 1.3), ('leg_l', -1.3), ('arm_r', -.8), ('arm_l', .8))
    g.turn('body', speed * .14, 0, sin(pos) * .08 * speed)


@gait('globebearer')
def _(g):
    pos, speed = walks(1, 1.4)
    g.lift('root', size(cos(pos)) * -1.4 * speed)
    twos(g, cos(pos) * speed, ('leg_r', .75), ('leg_l', -.75))
    g.turn('torso', 0, 0, sin(pos) * .07 * speed)
    g.turn('globe', 0, 0, sin(pos - .6) * -.05 * speed)
    g.turn('skirt', size(sin(pos)) * .08 * speed)


@gait('wish_hart')
def _(g):
    pos, speed = walks(.55, 1.3)
    for k, leg in enumerate(('hl', 'fl', 'hr', 'fr')):
        phase = pos - k * PI / 2
        g.turn('leg_' + leg, cos(phase) * -.55 * speed)
        g.turn('shin_' + leg, most(0, -sin(phase)) * .85 * speed)
    g.turn('neck', sin(pos * 2) * .05 * speed)


@gait('the_unanswered')
def _(g):
    for bone, much in (('ring_0', 1.2), ('ring_1', .8), ('ring_2', .5), ('coil', 1)): g.turn(bone, 0, AGE * math.radians(SPIN * much))


# ------------------------------------------------------------------------------------------------ tinsel, toybox, train
@gait('lantern_squirrel')
def _(g):
    pos, speed = walks(1.3, 1.4)
    g.lift('root', most(0, sin(pos + .9)) * 1.8 * speed)
    for side in 'rl':
        g.turn('leg_h' + side, sin(pos) * .9 * speed)
        g.turn('leg_f' + side, sin(pos + .5) * -.9 * speed)
    g.turn('body', cos(pos) * .2 * speed)
    g.turn('tail', (cos(pos - .6) * .2 + .75) * speed)
    g.turn('tail_up', (cos(pos - 1.4) * .25 - .35) * speed)


@gait('garland')
def _(g): pass


@gait('pull_along_duck')
def _(g):
    turn, flaps = ROLLED * 8, least(1, SPEED * 3)
    for wheel in ('fr', 'fl', 'hr', 'hl'): g.turn('wheel_' + wheel, turn)
    wing = (.5 - cos(turn * .5) * .5) * .75 * flaps
    g.turn('wing_r', 0, 0, wing)
    g.turn('wing_l', 0, 0, -wing)
    g.turn('body', 0, 0, sin(turn * .5) * .05 * flaps)
    g.turn('head', sin(turn) * .09 * flaps)
    for k in range(3):
        for n in range(4): g.turn('duckling_wheel_%d%d' % (k, n), turn * 2)


@gait('jack_in_the_drift', 'DriftJack')
def _(g): pass


@gait('keg_dog')
def _(g):
    pos, speed = walks(1.1)
    much, trot = least(1, speed * 2.2), most(0, speed - .75) * 4
    for leg, lag in (('hl', 0), ('fl', (trot + 1) * (PI / 2)), ('hr', PI), ('fr', (trot + 3) * (PI / 2))):
        step = pos - lag - .3 + cos(pos - lag) * .3
        g.turn('leg_' + leg, -(cos(step) * (trot * .2 + .52) * much))
        g.lift('leg_' + leg, most(0, -sin(step)) * 1.7 * much)
    twice, once = cos(pos * 2 - .6) * much, sin(pos) * much
    g.lift('body', twice * (trot * .5 + .4))
    g.turn('body', twice * .025, once * .03, once * .045)
    g.turn('neck', cos(pos * 2 - 1.4) * .07 * much, once * -.03, once * -.045)
    g.turn('keg', cos(pos * 2 - 1.9) * .16 * much, 0, sin(pos - .7) * .24 * much)
    g.turn('tail', twice * .08, sin(pos - .5) * .22 * much)
    for ear, way in (('r', 1), ('l', -1)): g.turn('ear_' + ear, 0, 0, (cos(pos * 2 - 2.2) * .5 + .5) * .22 * way * much)


@gait('the_switchman')
def _(g):
    pos, speed = walks(.6662)
    twos(g, cos(pos) * speed, ('leg_r', 1.1), ('leg_l', -1.1), ('arm_r', -.35), ('stand', .35), ('arm_l', .5))
    g.turn('lantern', cos(pos) * -.8 * speed, 0, sin(pos) * .2 * speed)
    g.turn('skirt', speed * .12)


# ------------------------------------------------------------------------------------------------ tundra, waxwood
@gait('parcel_goose')
def _(g):
    pos, speed = walks(1.1, 1.3)
    twos(g, cos(pos) * speed, ('leg_r', .85), ('leg_l', -.85))
    g.turn('body', 0, 0, sin(pos) * .13 * speed)
    g.turn('neck', cos(pos * 2) * .08 * speed, 0, sin(pos) * -.13 * speed)
    g.turn('tail', 0, sin(pos - .6) * .3 * speed)


@gait('sackbearer')
def _(g):
    pos, speed = walks(.6662)
    twos(g, cos(pos) * speed, ('leg_r', .8), ('leg_l', -.8), ('arm_l', .45))
    g.turn('torso', speed * .04, 0, sin(pos) * .05 * speed)
    g.turn('bag', 0, 0, sin(pos - .6) * -.08 * speed)


@gait('wick_mouse')
def _(g):
    pos, speed = walks(1.6, 1.4)
    twos(g, cos(pos) * .8 * speed, ('leg_r', 1), ('leg_l', -1), ('arm_r', -1), ('arm_l', 1))
    g.turn('body', 0, sin(pos) * .06 * speed)
    g.turn('tail', speed * .22, 0, sin(pos * .5) * .1 * speed)
    g.turn('tail_2', speed * -.2)


@gait('the_snuffer')
def _(g):
    pos, speed = walks(.6, 1.3)
    step = cos(pos) * speed
    twos(g, step, ('leg_r', .6), ('leg_l', -.6), ('arm_r', -.16), ('pole', .16), ('arm_l', .1), ('lamp', .22))
    g.turn('skirt', speed * .05, 0, step * .03)
    g.turn('body', speed * .05, 0, step * .035)
    g.turn('bell', step * -.2 + sin(AGE * .05) * .03)


# ------------------------------------------------------------------------------------------------ cathedral, parish
@gait('downspout')
def _(g): quadruped(g)


@gait('sexton_crow')
def _(g):
    pos, speed = walks(2.4, 2.2)
    twos(g, cos(pos) * .75 * speed, ('leg_r', 1), ('leg_l', -1))
    g.turn('body', 0, 0, sin(pos) * .08 * speed)
    g.turn('neck', cos(pos * 2) * .11 * speed)


@gait('pallbearers')
def _(g):
    pos, speed = walks(1.4, 2.4)
    for k in range(4):
        twos(g, cos(pos) * .72 * speed, (f'foot_{k}r', 1), (f'foot_{k}l', -1))
        g.turn(f'gown_{k}', speed * .06, 0, sin(pos) * .05 * speed)
        g.turn(f'chest_{k}', 0, 0, sin(pos) * .04 * speed)
    g.turn('coffin', 0, 0, sin(pos - .5) * -.025 * speed)


# ------------------------------------------------------------------------------------------------ Santa's realm, reefs
@gait('stocking_stoat')
def _(g):
    pos, speed = walks(.9, 1.4)
    g.turn('leg_fr', cos(pos) * .9 * speed)
    g.turn('leg_fl', cos(pos - .25) * .9 * speed)
    g.turn('leg_hr', cos(pos - .5) * -.9 * speed)
    g.turn('leg_hl', cos(pos - .75) * -.9 * speed)
    g.turn('body', sin(pos) * .12 * speed)
    g.turn('tail', sin(pos - .6) * -.25 * speed)


@gait('rimecracker')
def _(g):
    pos, speed = walks(1, 2.4)
    twos(g, cos(pos) * speed, ('leg_r', .5), ('leg_l', -.5), ('arm_r', -.2), ('arm_l', .2))
    g.turn('torso', 0, 0, sin(pos) * .07 * speed)


@gait('cloud_sheep')
def _(g): quadruped(g)


# Which clips leave the gait running: all of them but the acts it stands still for; those who drop it for every act they have say so here.
EVERY_ACT = {'bookworm', 'muff_bee', 'truffle_pig', 'mallow_bear', 'fiddle_cricket', 'frozen_prima', 'postal_owl', 'lantern_squirrel', 'coverlet', 'wish_hart'}
ALWAYS = {'pull_along_duck', 'bog_distiller', 'tonic_toad', 'crookback', 'cane_crane', 'the_starless', 'geode_tortoise', 'prism', 'bosun_seal', 'the_figurehead', 'serac', 'tall_tale', 'the_orrery', 'sugar_glider', 'carder',
          'bauble_hermit', 'patchwork_lamb', 'hollow_caroler', 'trace_hound', 'parcel_goose', 'jackalope', 'the_stranger', 'the_unset', 'waffle_golem', 'stale_man', 'the_unanswered', 'rimecracker'}
# And those whose feet move in some of the acts they stand for: they are shifted about in them. Named are the clips that have the legs to themselves.
OFF_ITS_FEET = {'toboggan_penguin': {'misc.' + w for w in ('flop', 'slide', 'rise', 'slip', 'slide_back', 'rise_back', 'bowled')}}
# But not for these: acts one stands still for and yet begins with a step, or the last hand's breadth to a place that is hopped.
WALKS_ON = {'wick_mouse': {'misc.sniff'}, 'the_snuffer': {'attack.snuff', 'attack.fling'}, 'fiddle_cricket': {'misc.wait', 'misc.wait_late'}}
WITHOUT = {'trace_hound': ('attack.run', 'attack.halt'), 'postal_owl': ('misc.fly',)}      # and here a clip moves the legs by itself
ACT = re.compile(r'Act\.(still|moving|looping)\("([^"]+)",[^;]*?(true|false)?\)')


def main():
    out = {}
    sources = {p.stem: p for p in JAVA.rglob('*.java')}
    for mob, (g, java) in sorted(GAITS.items()):
        source = sources.get(java) or sources.get(java.removeprefix('The'))
        if not source:
            print(mob, ': where is its class?')
            continue
        text = source.read_text(encoding='utf-8')
        fast = re.search(r'Attributes\.MOVEMENT_SPEED, ([0-9.]+)', text)
        clips = json.loads(next(CLIPS.rglob(mob + '.animation.json')).read_text(encoding='utf-8'))['animations']
        geo = json.loads(next(CLIPS.rglob(mob + '.geo.json')).read_text(encoding='utf-8'))
        bones = {b['name'] for b in geo['minecraft:geometry'][0]['bones']}
        for bone in g.bones:
            if bone not in bones: print(mob, 'has no bone', bone)
        row = {'bones': {bone: {what: [v.s if isinstance(v, X) else v for v in values] for what, values in kinds.items()} for bone, kinds in g.bones.items()}}
        if fast: row['speed'] = round(float(fast.group(1)) ** 2 * 43.2, 2)            # what the game makes of it on plain ground, in blocks a second
        if mob in OFF_ITS_FEET: row['clips'] = [c for c in clips if c not in OFF_ITS_FEET[mob]]
        elif mob not in ALWAYS and g.bones:
            acts = {}
            for m in ACT.finditer(text): acts[m.group(2)] = m.group(1) == 'still' or m.group(3) == 'true'
            row['clips'] = [c for c in clips if c not in acts or mob not in EVERY_ACT and not acts[c] or c in WALKS_ON.get(mob, ())]
        if mob in WITHOUT: row['clips'] = [c for c in row.get('clips', clips) if c not in WITHOUT[mob]]
        out[mob] = row
    longest = max(len(s) for r in out.values() for b in r['bones'].values() for v in b.values() for s in v if isinstance(s, str))
    path = ROOT / 'tools/mobs/wild/gaits.json'
    path.write_text(json.dumps(out, indent=1) + '\n', encoding='utf-8', newline='\n')
    print(len(out), 'gaits; the longest formula has', longest, 'letters; no speed:', [m for m, r in out.items() if 'speed' not in r])


if __name__ == '__main__': main()
