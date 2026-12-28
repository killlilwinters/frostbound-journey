"""What it takes to write a scene for Moblab down as a story: who goes where, in curves, softly; who looks at whom; what is heard, and the steam.

Used by bog_gorge_downs.py. Places are [x, y, z]; a yaw of 0 looks to -z and -90 to +x."""
import json
import math
import pathlib

HERE = pathlib.Path(__file__).resolve().parent
IDLE = 'misc.idle'


def toward(a, b): return math.degrees(math.atan2(a[0] - b[0], a[2] - b[2]))
def near(old, new): return old + (new - old + 180) % 360 - 180
def ease(u): return u * u * (3 - 2 * u)
def r3(p): return [round(v, 3) for v in p]


def curve(points, n=24):
    """Through all of them, without a corner."""
    p = [[2 * points[0][i] - points[1][i] for i in range(3)], *points, [2 * points[-1][i] - points[-2][i] for i in range(3)]]
    line = []
    for a, b, c, d in zip(p, p[1:], p[2:], p[3:]):
        for k in range(n):
            u = k / n
            line.append([.5 * (2 * b[i] + (c[i] - a[i]) * u + (2 * a[i] - 5 * b[i] + 4 * c[i] - d[i]) * u * u + (3 * b[i] - a[i] - 3 * c[i] + d[i]) * u ** 3) for i in range(3)])
    return line + [list(points[-1])]


class Actor:
    def __init__(self, at, yaw=0, **what):
        self.head = {**what, 'at': list(at), 'yaw': yaw}
        self.at, self.yaw, self.keys = list(at), yaw, []
        self.more, self.looks = [], []

    def key(self, t, **what):
        t = round(t, 3)
        if 'at' in what:
            self.at = what['at'] = r3(what['at'])
        if 'yaw' in what:
            self.yaw = what['yaw'] = round(near(self.yaw, what['yaw']), 1)
        if self.keys and abs(self.keys[-1]['t'] - t) < 1e-6:
            self.keys[-1].update(what)
        else:
            assert not self.keys or t > self.keys[-1]['t'], (t, self.keys[-1])
            self.keys.append({'t': t, **what})
        return self

    def do(self, t, clip=None, **what):
        """Something in the place where it stands. Everything that is not named stays as it is until then."""
        if clip:
            what['animation'] = clip
        return self.key(t, **{'at': self.at, 'yaw': self.yaw, **what})

    def turn(self, t0, t1, to, **what):
        """`to`: a place, or a yaw."""
        self.do(t0)
        return self.do(t1, yaw=toward(self.at, to) if isinstance(to, (list, tuple)) else to, **what)

    def go(self, t0, speed, *through, face=None, soft=.3, back=False, clip=None, step=.15, t1=None, **what):
        """Along a curve through these places; `speed` in blocks a second. Gathers way and loses it over `soft` seconds. Returns when it is there."""
        line = curve([self.at, *through])
        way = [0]
        for a, b in zip(line, line[1:]):
            way.append(way[-1] + math.dist(a, b))
        total = way[-1]
        if t1 is None:
            t1 = t0 + total / speed + soft if total / speed > soft else t0 + 2 * soft
        long = t1 - t0
        soft = min(soft, long / 2)
        top = total / (long - soft)
        self.do(t0, clip, **what)
        stood, round_ = self.yaw, min(.45, long / 2)
        n = max(3, round(long / step))
        j = 0
        for k in range(1, n + 1):
            t = long * k / n
            far = top * t * t / (2 * soft) if t < soft else total - top * (long - t) ** 2 / (2 * soft) if t > long - soft else top * (t - soft / 2)
            while j < len(way) - 2 and way[j + 1] < far:
                j += 1
            u = min(1, (far - way[j]) / max(1e-9, way[j + 1] - way[j]))
            a, b = line[j], line[j + 1]
            here = [a[i] + (b[i] - a[i]) * u for i in range(3)]
            ahead = line[min(j + 3, len(line) - 1)]
            back_ = line[max(j - 1, 0)]
            yaw = toward(back_, ahead) + (180 if back else 0)
            # nobody turns round in a single frame, neither when it sets out nor when it is there
            if t < round_:
                yaw = stood + (near(stood, yaw) - stood) * ease(t / round_)
            if face is not None and long - t < round_:
                to = toward(here, face) if isinstance(face, (list, tuple)) else face
                yaw += (near(yaw, to) - yaw) * ease(1 - (long - t) / round_)
            self.key(t0 + t, at=here, yaw=yaw)
        return t1

    def put(self, t, **what):
        """Something it does on the way, at any time: it does not change where it is."""
        self.more.append((round(t, 3), what))
        return self

    def look(self, t, at=None, pitch=0):
        """From now on a player's head follows this: a place, another actor (its head), or nothing but the way ahead. The neck goes so far and no farther."""
        self.looks.append((round(t, 3), at, pitch))
        return self

    def where(self, t):
        """Place and yaw at that time."""
        old = {'t': -1, 'at': self.head['at'], 'yaw': self.head['yaw']}
        for k in self.keys:
            new = {'t': k['t'], 'at': k.get('at', old['at']), 'yaw': k.get('yaw', old['yaw'])}
            if new['t'] > t:
                f = (t - old['t']) / (new['t'] - old['t'])
                return [u + (v - u) * f for u, v in zip(old['at'], new['at'])], old['yaw'] + (new['yaw'] - old['yaw']) * f
            old = new
        return old['at'], old['yaw']

    def neck(self, look, t):
        _, to, pitch = look
        if to is None:
            return 0, pitch
        at, yaw = self.where(t)
        if isinstance(to, Actor):
            to = to.where(t)[0]
            to = [to[0], to[1] + 1.5, to[2]]
        far = math.hypot(to[0] - at[0], to[2] - at[2])
        return max(-70, min(70, near(0, toward(at, to) - yaw))), max(-50, min(60, math.degrees(math.atan2(at[1] + 1.62 - to[1], max(far, .4)))))

    def merged(self):
        self.looks.sort(key=lambda v: v[0])
        times = {}
        for t, what in sorted(self.more, key=lambda v: v[0]):
            times.setdefault(t, {}).update(what)
        if self.looks:
            end = max([k['t'] for k in self.keys] + [v[0] for v in self.looks] + list(times)) + .3
            for n in range(int(end / .4) + 1):
                times.setdefault(round(n * .4, 3), {})
            for t, _, _ in self.looks:
                times.setdefault(t, {}), times.setdefault(round(t + .25, 3), {})
        keys = [dict(k) for k in self.keys]
        for t, what in times.items():
            same = [k for k in keys if abs(k['t'] - t) < 1e-6]
            if same:
                same[0].update(what)
            else:
                at, yaw = self.where(t)
                keys.append({'t': t, 'at': r3(at), 'yaw': round(yaw, 1), **what})
        keys.sort(key=lambda k: k['t'])
        if self.looks:
            for k in keys:
                now = [v for v in self.looks if v[0] <= k['t'] + 1e-6]
                if not now or 'lookYaw' in k:
                    continue
                f = min(1, (k['t'] - now[-1][0]) / .25)
                a, b = self.neck(now[-2], k['t']) if len(now) > 1 else (0, 0), self.neck(now[-1], k['t'])
                k['lookYaw'], k['lookPitch'] = (round(u + (v - u) * f, 1) for u, v in zip(a, b))
        return keys

    def throw(self, t, velocity, **what):
        self.key(t, throw={'velocity': [round(v, 3) for v in velocity]}, **what)
        return self

    def out(self): return {**self.head, 'keys': self.merged()}


def flight(at, velocity, seconds, floor=0):
    """Where the game's own rules bring somebody who is thrown: the same sum as in Flight.java."""
    at, v = list(at), list(velocity)
    for _ in range(round(seconds * 20)):
        q = [at[i] + v[i] for i in range(3)]
        down = q[1] <= floor
        if down:
            q[1] = floor
        at = q
        f = .546 if down else .91
        v = [v[0] * f, 0 if down else (v[1] - .08) * .98, v[2] * f]
    return at


class Stage:
    def __init__(self, name, duration, camera, blocks):
        self.name, self.data = name, {'duration': duration, 'camera': camera, 'blocks': [dict(block=b, at=list(at), size=list(size), **(more[0] if more else {})) for b, at, size, *more in blocks]}
        self.sounds, self.particles, self.strips = [], [], []

    def hear(self, t, sound, volume=1, pitch=1):
        self.sounds.append(dict(t=round(t, 3), sound=sound if ':' in sound else 'frostbound:entity.' + sound, volume=round(volume, 2), pitch=round(pitch, 2)))

    def puff(self, t, at, velocity=(0, .5, 0), long=.7, scale=.14, color='eef3f4', gravity=0):
        self.particles.append(dict(at=r3(at), velocity=r3(velocity), gravity=gravity, start=round(t, 3), end=round(t + long, 3), scale=scale, color=color))

    def ring(self, t0, t1, at, radius, color='a9c0ca', n=28, width=.16, breathe=.4):
        """What the game marks with particles on the ground, as a dashed ring that breathes."""
        for k in range(n):
            a, b = (2 * math.pi * (k + d) / n for d in (0, .62))
            keys, t, on = [], t0, True
            while t < t1 - breathe:
                t += breathe
                on = not on
                keys.append(dict(t=round(t, 3), color=color + ('ee' if on else '70')))
            self.strips.append({'from': r3([at[0] + math.cos(a) * radius, .03, at[2] + math.sin(a) * radius]), 'to': r3([at[0] + math.cos(b) * radius, .03, at[2] + math.sin(b) * radius]),
                                'flat': True, 'width': width, 'color': color + '30', 'start': round(t0, 3), 'end': round(t1, 3), 'keys': keys})

    def write(self, *actors):
        d = self.data
        d['actors'] = [a.out() for a in actors]
        for what in ('sounds', 'particles', 'strips'):
            if getattr(self, what):
                d[what] = sorted(getattr(self, what), key=lambda s: s['t']) if what == 'sounds' else getattr(self, what)
        assert len(self.sounds) <= 64 and len(self.particles) <= 64 and len(self.strips) <= 96, (len(self.sounds), len(self.particles), len(self.strips))
        for a in actors:
            assert len(a.merged()) <= 256, len(a.merged())
        rows = lambda v: ',\n  '.join(json.dumps(e, ensure_ascii=False) for e in v)
        text = '{\n' + ',\n'.join(f' "{k}": ' + (f'[\n  {rows(v)}\n ]' if isinstance(v, list) else json.dumps(v)) for k, v in d.items()) + '\n}\n'
        (HERE / f'{self.name}.json').write_text(text, encoding='utf-8', newline='\n')
        print(self.name, d['duration'], 's,', len(self.sounds), 'sounds,', len(self.particles), 'particles,', len(self.strips), 'strips')
