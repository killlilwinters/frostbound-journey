"""What must not happen in a world, as rules. Every rule looks at one Volume and returns Findings; report() puts equal ones together.

A new rule is a function with @rule above it. What is meant to be so is written into meant.txt (rule | words of the finding | why) and is then left out.
"""
import collections
import os
import re

import numpy as np

import lab as labs

RULES = {}
Finding = collections.namedtuple("Finding", "rule weight key text at count")        # weight 3 serious, 2 worth a look, 1 small


def rule(f):
    RULES[f.__name__] = f
    return f


# ---- tools

def groups(cells, size, faces=False):
    """Splits cells (numbers) into clumps that touch, corners included (or only faces). Returns a clump number for every cell."""
    cells = np.asarray(cells)
    order = np.argsort(cells)
    known, clump = cells[order], np.full(len(cells), -1)
    spots = np.stack(np.unravel_index(known, size), 1)
    steps = np.array([(a, b, c) for a in (-1, 0, 1) for b in (-1, 0, 1) for c in (-1, 0, 1) if (a, b, c) > (0, 0, 0) and (not faces or abs(a) + abs(b) + abs(c) == 1)])
    parent = np.arange(len(known))

    def root(i):
        while (parent[i] != parent[parent[i]]).any():
            parent[i] = parent[parent[i]]
        return parent[i]

    pairs = []
    for s in steps:
        near = spots + s
        ok = ((near >= 0) & (near < size)).all(1)
        number = np.ravel_multi_index(near[ok].T, size)
        at = np.clip(np.searchsorted(known, number), 0, len(known) - 1)
        hit = known[at] == number
        pairs.append(np.stack([np.nonzero(ok)[0][hit], at[hit]], 1))
    pairs = np.concatenate(pairs) if pairs else np.zeros((0, 2), int)
    while len(pairs):                                          # the lowest number wins, round by round
        a, b = root(pairs[:, 0]), root(pairs[:, 1])
        apart = a != b
        pairs, a, b = pairs[apart], a[apart], b[apart]
        if len(pairs):
            np.minimum.at(parent, np.maximum(a, b), np.minimum(a, b))
    parent = root(np.arange(len(known)))
    clump[order] = np.unique(parent, return_inverse=True)[1]
    return clump


def wider(a):
    """Cells and their 26 neighbors."""
    for axis in range(3):
        a = np.swapaxes(a, 0, axis)
        b = a.copy()
        b[1:] |= a[:-1]
        b[:-1] |= a[1:]
        a = np.swapaxes(b, 0, axis)
    return a


def flood(free, start, faces=False):
    """Everything in free that can be reached from start by steps to one of the 26 neighbors, or only through the six faces."""
    free, start = np.pad(free, 1), np.pad(start, 1)            # an empty rim, so that no step leaves the box
    columns = np.logical_and.accumulate(np.where(start.any(1, keepdims=True), free | ~np.logical_or.accumulate(start, 1), False), 1) & free      # solid ground at once, column by column
    begin = (start & free) | (columns & np.logical_or.accumulate(start, 1))
    seen, left = begin.ravel(), free.ravel() & ~begin.ravel()
    front = np.nonzero((touching(begin) if faces else wider(begin)).ravel() & left)[0]
    _, high, deep = free.shape
    steps = [(a * high + b) * deep + c for a in (-1, 0, 1) for b in (-1, 0, 1) for c in (-1, 0, 1) if (abs(a) + abs(b) + abs(c) == 1 if faces else (a, b, c) != (0, 0, 0))]
    left[front] = False
    seen[front] = True
    while len(front):
        found = []
        for s in steps:
            number = front + s
            number = number[left[number]]
            left[number] = False
            found.append(number)
        front = np.unique(np.concatenate(found))
        seen[front] = True
    return seen.reshape(free.shape)[1:-1, 1:-1, 1:-1]


def touching(a):
    """Cells and their six neighbors."""
    out = a.copy()
    for axis in range(3):
        b, c = np.swapaxes(out, 0, axis), np.swapaxes(a, 0, axis)
        b[1:] |= c[:-1]
        b[:-1] |= c[1:]
    return out


def words(name):
    return name.split("[")[0].split(":")[-1]


def split(a, b):
    """Where two chains of lines, outermost first, part: the line they share, and what comes after it in each."""
    i = 0
    while i < min(len(a), len(b)) and a[i] == b[i]:
        i += 1
    return a[i - 1] if i else "", " > ".join(a[i:][:3] or a[-1:]) or "?", " > ".join(b[i:][:3] or b[-1:]) or "?"


PLUMBING = re.compile(r"^(FeatureUtil|Brush|Plan|Canvas|PlainFeature|Drawing|Carver)\.|lambda\$|^Town\.parts:")
# what a builder may dig away or pave over
GROUND = re.compile(r"^(cave_|void_)?air$|^untouched$|^structure_void$|dirt|grass|gravel|sand$|mud$|_path$|podzol|moss|snow|ice$|liquid_|syrup|^water$|^lava$|fern|tuft|_rock$|strata$|leaves|^stone$|deepslate$|tuff$|fudge|terracotta|"
                    r"roots|vine|mushroom|flower|_ore$|band_block|icing|frosting|sprout|berry|lichen|clay|calcite|andesite$|diorite$|granite$")


def told(v, who, run):
    chain = [f for f in reversed(v.lab.chains.get(int(who), ())) if not PLUMBING.match(f)]
    label = v.lab.labels.get(int(who)) or ("" if chain else v.lab.runs[int(run)][0])
    return tuple(chain) + ((f"[{label}]",) if label else ())


# what is there for a reason, one block at a time
UNSEEN = r"^(light|squall_emitter|frost_lance|barrier|structure_void)$"      # nobody sees them, or they are longer than one block
PRECIOUS = r"(?<!trap)door$|_bed$|ladder|chest$|barrel|lantern|sign$|lectern|campfire|furnace|smoker|stove|_table$|anvil|bell$|bookshelf|loom|cauldron|brewing|grindstone|stonecutter|composter|candle|torch|(?<!_)rail$|spawner|statue|bauble|crate|pot$|banner"


# ---- the rules

def clashes(v, cell, who, run, before, after, name, kinds):
    """One builder destroys what another has put down. name: words for the numbers in before and after."""
    same = np.nonzero(cell[1:] == cell[:-1])[0] + 1
    if not len(same):
        return []
    first, then = same - 1, same
    keep = kinds[before[then]] > 0
    keep &= name[before[then]] != name[after[then]]
    keep &= (who[first] != who[then]) | (run[first] != run[then])
    first, then = first[keep], then[keep]
    found = collections.defaultdict(list)
    chains = {}
    for i, j in zip(first, then):
        key = who[i], who[j], run[i] if not v.lab.chains.get(int(who[i])) else 0, run[j] if not v.lab.chains.get(int(who[j])) else 0
        if key not in chains:
            chains[key] = told(v, who[i], run[i]), told(v, who[j], run[j])
        a, b = chains[key]
        if a == b:
            continue
        found[(split(a, b), name[before[j]], name[after[j]])].append(cell[j])
    out = []
    for (place, was, now), cells in found.items():
        shared, a, b = place
        out.append((shared, a, b, was, now, np.array(cells)))
    return out


def kinds_of(names):
    find = re.compile(PRECIOUS).search
    return np.array([2 if find(n) else 0 if GROUND.search(n) else 1 for n in names])


@rule
def built_into(v):
    """One object built into another: a piece of one is gone because another was put there later."""
    out = []
    short = v.lab.short
    specs = np.array([words(s.split(" ")[0]) for s in v.lab.specs] or ["untouched"], object)
    g, d = v.log, v.drawn
    built = np.array([bool(v.lab.chains.get(i) or v.lab.labels.get(i)) for i in range(max(v.lab.chains, default=0) + 1)])
    mine = built[g["who"]] if len(g["who"]) else np.zeros(0, bool)
    sets = [clashes(v, *(g[k][mine] for k in ("cell", "who", "run", "before", "after")), short, kinds_of(short))]
    for s in np.unique(d["sketch"]):
        at = d["sketch"] == s
        sets.append(clashes(v, *(d[k][at] for k in ("cell", "who")), np.zeros(int(at.sum()), int), *(d[k][at] for k in ("before", "after")), specs, kinds_of(specs)))
    final = np.array([re.sub(r"\[.*", "", n) for n in short], object)
    together = collections.defaultdict(list)
    for shared, a, b, was, now, cells in (c for s in sets for c in s):
        # what came back later is no loss
        cells = cells[final[v.ids.ravel()[cells]] != was]
        if len(cells):
            together[shared, a, b].append((was, now, cells))
    for (shared, a, b), losses in together.items():
        cells = np.unique(np.concatenate([c for _, _, c in losses]))
        lost = collections.Counter()
        came = collections.Counter()
        for was, now, c in losses:
            lost[was] += len(c)
            came[now] += len(c)
        dear = [w for w in lost if re.search(PRECIOUS, w)]
        method = lambda path: path.split(" > ")[0].split(":")[0]  # noqa: E731
        # one builder that goes over its own work (a window in its own wall) is not two objects
        own = method(a) == method(b) or a.split(".")[0] == b.split(".")[0] == shared.split(".")[0]
        if not dear and (own or len(cells) < 4):
            continue
        weight = 2 if own else 3 if dear or len(cells) >= 24 else 2
        what = ", ".join(f"{n} {w}" for w, n in lost.most_common(5))
        with_ = ", ".join(w for w, _ in came.most_common(4))
        out.append(Finding("built_into", weight, (shared, a, b), f"{b} builds over {a} (both in {shared or 'the land'}): {what} lost to {with_}", v.world(cells[:1])[0], len(cells)))
    return out


@rule
def grown_into(v):
    """Something of the land (tree, snow, ore, a feature of the base game) stands where a builder had made room or built something."""
    g = v.log
    if not len(g["cell"]):
        return []
    ours = np.array([bool(v.lab.chains.get(i) or v.lab.labels.get(i)) and not labs.is_growth(v.lab.chains.get(i, ())) for i in range(max(v.lab.chains, default=0) + 1)])
    same = np.nonzero(g["cell"][1:] == g["cell"][:-1])[0] + 1
    hit = same[ours[g["who"][same - 1]] & ~ours[g["who"][same]]]
    solid = v.lab.solid
    hit = hit[solid[g["after"][hit]] | solid[g["before"][hit]]]
    found = collections.defaultdict(list)
    for j in hit:
        now = v.lab.short[v.ids.ravel()[g["cell"][j]]]
        was, new = v.lab.short[g["before"][j]], v.lab.short[g["after"][j]]
        if now == new != was and new != "snow":
            found[(told(v, g["who"][j - 1], g["run"][j - 1])[-1:], told(v, g["who"][j], g["run"][j])[-1:], new)].append((g["cell"][j], was))
    return [Finding("grown_into", 2 if len(c) >= 2 else 1, k, f"{k[1][0] if k[1] else '?'} puts {k[2]} into {k[0][0] if k[0] else '?'} (was {', '.join(w for w, _ in collections.Counter(w for _, w in c).most_common(3))})", v.world([c[0][0]])[0], len(c)) for k, c in found.items()]


@rule
def game_disagrees(v):
    """The game itself would change or drop this block as soon as something moves beside it: panes that do not join, fences, torches without a wall, sand over nothing."""
    out = collections.defaultdict(list)
    for f in v.lab.facts:
        if f["dim"] != v.dim or not v.inside(*f["at"]):
            continue
        cell = v.cell(*f["at"])
        if not v.built[cell]:
            continue
        name, then = words(f["state"]), words(f["then"])
        change = ""
        if f["then"] and name == then:
            a, b = (dict(p.split("=") for p in s.split("[")[1][:-1].split(",")) for s in (f["state"], f["then"]))
            names = sorted(k for k in a if a[k] != b[k])
            if not set(names) - {"distance", "snowy", "waterlogged"}:
                continue
            change = "joins differently" if set(names) <= {"north", "south", "east", "west", "up"} else ", ".join(f"{k} {a[k]} -> {b[k]}" for k in names)
        elif f["then"]:
            change = f"becomes {then}"
        what = f["what"] if not f["then"] else change
        who = told(v, v.maker[cell], v.runs[cell])
        out[(what, name, who[-1:] and who[-1])].append(f["at"])
    return [Finding("game_disagrees", 1 if k[1] in ("snow", "dirt_path", "gravel", "farmland") else 3 if k[0] in ("falls off", "falls down") or k[0].startswith("becomes") else 2, k, f"{k[1]} {k[0]} ({k[2]})", at[0], len(at)) for k, at in out.items()]


def bumps(v, c):
    """What a creature that is stuck is stuck in."""
    x, y, z = c["at"]
    w, h = [s / 32 if i == 0 else s / 16 for i, s in enumerate(c.get("size") or (10, 30))]
    low, high, names = np.array([x - w, y, z - w]) + 0.05, np.array([x + w, y + h, z + w]) - 0.05, []
    for p in np.ndindex(*(np.floor(high).astype(int) - np.floor(low).astype(int) + (1, 2, 1))):
        q = np.floor(low).astype(int) + p - (0, 1, 0)
        if v.inside(*q):
            state = v.ids[v.cell(*q)]
            if any((q + b[:3] / 16 < high).all() and (q + b[3:] / 16 > low).all() for b in v.lab.shapes[state]):
                names.append(v.lab.short[state])
    return ", ".join(sorted(set(names)))


@rule
def creatures(v):
    """Creatures stuck in blocks, pictures and frames without a wall."""
    out = collections.defaultdict(list)
    for c in v.lab.creatures(v.dim, v.low, v.high):
        what = "is stuck in " + (bumps(v, c) or "something") if c.get("stuck") else "has no wall to hang on" if c.get("falls") else None
        if what:
            out[words(c["id"]), what].append([int(np.floor(i)) for i in c["at"]])
    return [Finding("creatures", 3, k, f"{k[0]} {k[1]}", at[0], len(at)) for k, at in out.items()]


@rule
def things(v):
    """Chests that cannot be opened or hold nothing, signs and lecterns without words."""
    out = collections.defaultdict(list)
    for t in v.lab.things(v.dim, v.low, v.high):
        cell = v.cell(*t["at"])
        if not v.inside(*t["at"]) or not v.built[cell]:
            continue
        name = words(t["id"])
        who = (told(v, v.maker[cell], v.runs[cell]) or ("?",))[-1]
        if t.get("blocked"):
            out["things", 3, f"{name} cannot be opened: a block sits on it ({who})"].append(t["at"])
        if t.get("missing"):
            out["things", 3, f"{name} asks for loot that does not exist: {t['loot']} ({who})"].append(t["at"])
        if t.get("items") == 0 and name in ("chest", "barrel", "trapped_chest"):
            out["things", 2, f"{name} is empty ({who})"].append(t["at"])
        if t.get("text") == []:
            out["things", 2, f"sign without words ({who})"].append(t["at"])
        if t.get("book") == "":
            out["things", 1, f"lectern without a book ({who})"].append(t["at"])
    return [Finding(k[0], k[1], k[2], k[2], at[0], len(at)) for k, at in out.items()]


@rule
def floating(v):
    """Blocks that hang together with nothing that stands on the ground, and small things that touch the rest only with an edge or a corner."""
    there = ~(v.lab.is_("aLw") | v.lab.like(UNSEEN))[v.ids] & ~(v.lab.is_("W") & ~v.lab.solid)[v.ids]
    start = np.zeros(v.size, bool)
    start[:, 0, :] = True
    for side in (np.s_[0], np.s_[-1], np.s_[:, :, 0], np.s_[:, :, -1]):
        start[side] = True                                      # what leaves the box may stand on something out there
    start |= touching(np.broadcast_to(~v.made[:, None, :], v.size))    # beside what was not recorded nobody can tell
    if v.dim == labs.REALM:
        start |= there & ~v.built                               # clouds carry
    held, out = flood(there, start), []
    corner = np.nonzero((there & held & v.built & ~flood(there, start, True)).ravel())[0]
    if len(corner):
        clump, by = groups(corner, v.size, True), collections.defaultdict(list)
        few = np.bincount(clump) <= 3                           # a slanting beam or a branch holds on by its corners, a lamp does not
        for c in corner[few[clump]]:
            by[v.lab.short[v.ids.ravel()[c]], (told(v, v.maker.ravel()[c], v.runs.ravel()[c]) or ("?",))[-1]].append(c)
        for i in np.nonzero(~few)[0]:                           # a whole roof may do so as well
            cells = corner[clump == i]
            names = collections.Counter(v.lab.short[v.ids.ravel()[cells]])
            who = (told(v, v.maker.ravel()[cells[0]], v.runs.ravel()[cells[0]]) or ("?",))[-1]
            out.append(Finding("floating", 2 if len(cells) >= 12 else 1, ("part", tuple(sorted(names))[:3], who), f"{len(cells)} blocks hold on to the rest only by corners: {', '.join(n for n, _ in names.most_common(3))} ({who})", v.world(cells[:1])[0], 1))
        out += [Finding("floating", 2 if re.search(PRECIOUS, k[0]) else 1, ("corner", k), f"{k[0]} touches the rest only with a corner ({k[1]})", v.world(c[:1])[0], len(c)) for k, c in by.items()]
    loose = np.nonzero((there & ~held).ravel())[0]
    if not len(loose):
        return out
    clump = groups(loose, v.size)
    for i in range(clump.max() + 1):
        cells = loose[clump == i]
        if not v.built.ravel()[cells].any() and len(cells) < 3:
            continue
        names = collections.Counter(v.lab.short[v.ids.ravel()[cells]])
        c = cells[np.argmax(v.built.ravel()[cells])]
        who = (told(v, v.maker.ravel()[c], v.runs.ravel()[c]) or ("?",))[-1]
        out.append(Finding("floating", 3 if v.built.ravel()[cells].any() else 1, (tuple(sorted(names))[:3], who), f"{len(cells)} blocks hang in the air: {', '.join(n for n, _ in names.most_common(3))} ({who})", v.world([c])[0], 1))
    return out


@rule
def short_legs(v):
    """Supports that end in the air: a footing, a terrace, a pier or a leg that did not reach the ground."""
    leg = re.compile(r"\.(footing|terrace|trestle|pier|support|leg|stilt|foundation)s?:")
    chains = np.array([any(leg.search(f) for f in v.lab.chains.get(i, ())) for i in range(max(v.lab.chains, default=0) + 1)] + [False])
    solid, free = v.lab.solid[v.ids], (v.lab.is_("a") | v.lab.is_("r") & ~v.lab.is_("WwL"))[v.ids]
    foot = np.zeros(v.size, bool)
    foot[:, 1:] = (solid & v.built & chains[v.maker])[:, 1:] & free[:, :-1] & v.made[:, None, :]
    cells = np.nonzero(foot.ravel())[0]
    by = collections.defaultdict(list)
    for c in cells:
        by[v.lab.short[v.ids.ravel()[c]], (told(v, v.maker.ravel()[c], v.runs.ravel()[c]) or ("?",))[-1]].append(c)
    return [Finding("short_legs", 2 if len(c) >= 3 else 1, k, f"{k[0]} that should reach the ground ends in the air ({k[1]})", v.world(c[:1])[0], len(c)) for k, c in by.items()]


class Walk:
    """Where a player can stand and get to, on foot: steps of a little over a block up, falls, ladders, water; doors and trapdoors open."""

    def __init__(self, v):
        lab = v.lab
        floor, roof, doors = np.zeros(len(lab.states)), np.full(len(lab.states), 16.0), lab.is_("d")
        for i, s in enumerate(lab.shapes):
            mid = s[(s[:, 0] < 10.5) & (s[:, 3] > 5.5) & (s[:, 2] < 10.5) & (s[:, 5] > 5.5)] if len(s) else s
            if len(mid) and not doors[i]:
                floor[i], roof[i] = mid[:, 4].max(), mid[:, 1].min()
        wet, climb = lab.is_("Ww"), lab.is_("c")
        f, r = floor[v.ids], roof[v.ids]
        up = lambda a, n, fill: np.concatenate([a[:, n:], np.full((v.size[0], n, v.size[2]), fill)], 1)
        down = np.concatenate([np.full((v.size[0], 1, v.size[2]), 16.0), f[:, :-1]], 1)
        swims = (wet | climb)[v.ids]
        own = np.where((f > 0) & (f < 16) & (r <= 0.5), f, 0)               # stands on a slab, a stair or a carpet of this cell
        feet = np.where(own > 0, own, np.where(down >= 16, down - 16, 0))
        stands = ((own > 0) | (f == 0)) & ((own > 0) | (down >= 16) | swims)
        clear = np.minimum(np.where(r > 0.5, r, 99), 16)                      # a lamp under the ceiling of the own cell
        head1, head2 = up(np.where(f > 0, r, 99.0), 1, 99.0), up(np.where(f > 0, r, 99.0), 2, 99.0)
        room = np.minimum(np.where((r > 0.5) & (f > 0), clear, 99), np.minimum(head1 + 16, head2 + 32)) - feet
        safe = ~lab.is_("L")[v.ids] & v.made[:, None, :]                      # not through lava, and not where nothing was recorded
        self.v, self.ok, self.feet, self.swims, self.room = v, stands & (room >= 28.8 - 1e-6) & safe, feet, swims, room
        self.open = np.where(f > 0, r, 99.0) > 0                             # nothing to bump into at the bottom of the cell

    def moves(self, front):
        """For cells one can stand in: pairs (from, to) of all steps out of them."""
        size, ok = np.array(self.v.size), self.ok.ravel()
        feet, swims, room = self.feet.ravel(), self.swims.ravel(), self.room.ravel()
        spots, pairs = np.stack(np.unravel_index(front, size), 1), []
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for dy in (1, 0, -1, -2, -3, -4, -5):
                near = spots + (dx, dy, dz)
                k = ((near >= 0) & (near < size)).all(1)
                a, b = front[k], np.ravel_multi_index(near[k].T, size)
                k = ok[b]
                a, b = a[k], b[k]
                rise = dy * 16 + feet[b] - feet[a]
                k = (rise <= np.where(swims[a], 30, 20.5)) & (rise >= -80) & ((rise <= 0) | (room[a] >= 28.8 + rise))
                if dy < 0:                                       # the way down has to be open
                    top = np.stack(np.unravel_index(b, size), 1)
                    free = np.ones(len(b), bool)
                    for h in range(1, -dy + 1):
                        t = top + (0, h, 0)
                        inside = t[:, 1] < size[1]
                        free[inside] &= self.open.ravel()[np.ravel_multi_index(t[inside].T, size)]
                    k &= free
                pairs.append(np.stack([a[k], b[k]], 1))
        for dy in (1, -1):
            near = spots + (0, dy, 0)
            k = (near[:, 1] >= 0) & (near[:, 1] < size[1])
            a, b = front[k], np.ravel_multi_index(near[k].T, size)
            k = ok[b] & (swims[a] | swims[b])
            pairs.append(np.stack([a[k], b[k]], 1))
        return np.concatenate(pairs)

    def reach(self, start):
        seen = np.zeros(self.ok.size, bool)
        front = np.unique(start[self.ok.ravel()[start]])
        seen[front] = True
        while len(front):
            to = self.moves(front)[:, 1]
            front = np.unique(to[~seen[to]])
            seen[front] = True
        return seen

    def outside(self):
        """Cells under the open sky at the edge of the box."""
        edge = np.zeros(self.v.size, bool)
        edge[[0, 1, -1, -2]] = edge[:, :, [0, 1, -1, -2]] = True
        return np.nonzero((edge & self.ok & ((self.v.light >> 4) == 15)).ravel())[0]


@rule
def out_of_reach(v):
    """Rooms and useful things nobody can walk to from outside."""
    w = Walk(v)
    seen, size = w.reach(w.outside()), np.array(v.size)
    near, open_ = seen.reshape(v.size).copy(), ~v.lab.is_("F")[v.ids]
    for _ in range(4):                                          # an arm is four and a half blocks long, and it does not go through walls
        near |= touching(near) & open_
    near = touching(near)
    useful = v.lab.like(r"chest$|barrel$|lectern|_bed$|door$|crafting_table|furnace$|anvil|spawner|bell$") & ~v.lab.like("trapdoor")
    out = []
    lost = np.nonzero((useful[v.ids] & ~near & v.built).ravel())[0]
    by = collections.defaultdict(list)
    for c in lost:
        by[v.lab.short[v.ids.ravel()[c]], (told(v, v.maker.ravel()[c], v.runs.ravel()[c]) or ("?",))[-1]].append(c)
    out += [Finding("out_of_reach", 3, k, f"nobody can get to {k[0]} ({k[1]})", v.world(c[:1])[0], len(c)) for k, c in by.items()]
    # rooms: places to stand on a built floor, with a built roof, that were not reached
    built, sky = v.built, (v.light >> 4) >= 14
    floor = np.concatenate([built[:, :1], built[:, :-1]], 1) | built
    shut = np.nonzero((w.ok & ~seen.reshape(v.size) & floor & ~sky & ~w.swims).ravel())[0]
    if len(shut):
        clump = groups(shut, v.size)
        for i, n in enumerate(np.bincount(clump)):
            if n >= 8:
                c = shut[clump == i]
                m = c[len(c) // 2]
                under = c - v.size[2]                           # the floor knows whose room it is
                under = np.where(v.built.ravel()[under], under, c)
                under = under[v.built.ravel()[under]]
                names = collections.Counter((told(v, v.maker.ravel()[u], v.runs.ravel()[u]) or ("?",))[-1] for u in under[:200])
                who = names.most_common(1)[0][0] if names else "?"
                out.append(Finding("out_of_reach", 3 if n >= 20 else 2, ("room", who), f"a closed room of {n} places to stand ({who})", v.world([m])[0], 1))
    return out


@rule
def stairs_to_nowhere(v):
    """A flight of stairs whose last step ends under a block."""
    stair = v.lab.like("stairs$") & np.array([p.get("half") == "bottom" for p in v.lab.props])
    cells = np.nonzero((stair[v.ids] & v.built).ravel())[0]
    if not len(cells):
        return []
    solid, spots, size = v.lab.solid, np.stack(np.unravel_index(cells, v.size), 1), np.array(v.size)
    way = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}
    found = collections.defaultdict(list)
    at = lambda p: v.ids[tuple(p)] if ((p >= 0) & (p < size)).all() else 0
    for p, c in zip(spots, cells):
        dx, dz = way[v.lab.props[v.ids.ravel()[c]]["facing"]]
        below = at(p - (dx, 1, dz))
        if not stair[below] or not stair[at(p - (2 * dx, 2, 2 * dz))]:
            continue                                            # at least the third step of a flight
        doors = v.lab.is_("d")
        over = [at(p + (0, 1, 0)), at(p + (0, 2, 0)), at(p + (dx, 2, dz)), at(p + (dx, 1, dz))]
        shut = [solid[o] and not doors[o] for o in over]
        if shut[0] or shut[1] and not stair[at(p + (dx, 1, dz))] or shut[1] and shut[2] or shut[2] and not stair[over[3]] and shut[3]:
            who = (told(v, v.maker.ravel()[c], v.runs.ravel()[c]) or ("?",))[-1]
            if re.search(r"roof|gable|spire|hat|eave|cornice|arch|crown|steeple|top", who.split(":")[0].split(".")[-1], re.I):
                continue
            found[who].append((p, v.lab.short[next(o for o, s in zip(over, shut) if s)]))
    return [Finding("stairs_to_nowhere", 3, k, f"stairs end under {hits[0][1]} ({k})", hits[0][0] + v.low, len(hits)) for k, hits in found.items()]


@rule
def fire_walled_in(v):
    """A hearth nobody can see: a fire with something solid on all four sides."""
    fire = v.lab.like(r"campfire$|^fire$|soul_fire$")
    full = v.lab.is_("F")
    padded = np.pad(full[v.ids], 1, constant_values=True)
    shut = padded[2:, 1:-1, 1:-1] & padded[:-2, 1:-1, 1:-1] & padded[1:-1, 1:-1, 2:] & padded[1:-1, 1:-1, :-2]
    cells = np.nonzero((fire[v.ids] & shut & v.built).ravel())[0]
    by = collections.defaultdict(list)
    for c in cells:
        by[(told(v, v.maker.ravel()[c], v.runs.ravel()[c]) or ("?",))[-1]].append(c)
    return [Finding("fire_walled_in", 3, k, f"a fire with walls on all sides ({k})", v.world(c[:1])[0], len(c)) for k, c in by.items()]


@rule
def doors_shut_in(v):
    """A door with a solid block right before or behind it."""
    door = v.lab.like("door$") & ~v.lab.like("trapdoor")
    lower = door & np.array([p.get("half") == "lower" for p in v.lab.props])
    full = v.lab.is_("F")
    found = collections.defaultdict(list)
    for c in np.nonzero((lower[v.ids] & v.built).ravel())[0]:
        p, state = np.array(np.unravel_index(c, v.size)), v.ids.ravel()[c]
        dx, dz = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}[v.lab.props[state]["facing"]]
        for s in (1, -1):
            q = p + (dx * s, 0, dz * s)
            if (q >= 0).all() and (q < v.size).all() and (full[v.ids[tuple(q)]] and full[v.ids[tuple(q + (0, 1, 0))]] or full[v.ids[tuple(q + (0, 1, 0))]]):
                found[(told(v, v.maker.ravel()[c], v.runs.ravel()[c]) or ("?",))[-1], v.lab.short[v.ids[tuple(q + (0, 1, 0))]]].append(p + v.low)
    return [Finding("doors_shut_in", 3, k, f"{k[1]} right at a door ({k[0]})", at[0], len(at)) for k, at in found.items()]


@rule
def spills(v):
    """Water or lava that a builder touched and that will run out as soon as it wakes up."""
    lab = v.lab
    source, air = lab.is_("WL") & ~lab.solid, lab.is_("a")
    touched = np.zeros(v.size, bool)
    near = v.built.copy()
    for axis in (0, 2):
        a = np.swapaxes(v.built, 0, axis)
        b = np.swapaxes(near, 0, axis)
        b[1:] |= a[:-1]
        b[:-1] |= a[1:]
    s, e = source[v.ids], air[v.ids]
    open_ = np.zeros(v.size, bool)
    open_[1:] |= e[:-1]
    open_[:-1] |= e[1:]
    open_[:, :, 1:] |= e[:, :, :-1]
    open_[:, :, :-1] |= e[:, :, 1:]
    open_[:, 1:] |= e[:, :-1]
    cells = np.nonzero((s & open_ & near).ravel())[0]
    if not len(cells):
        return []
    clump, out = groups(cells, v.size), []
    for i, n in enumerate(np.bincount(clump)):
        c = cells[clump == i][0]
        who = (told(v, v.maker.ravel()[c], v.runs.ravel()[c]) or ("the land",))[-1] if v.maker.ravel()[c] >= 0 else "the land"
        out.append(Finding("spills", 2, who, f"{lab.short[v.ids.ravel()[c]]} beside air, {n} blocks of it ({who})", v.world([c])[0], 1))
    return out


@rule
def laid_bare(v):
    """Rooms that belong under the ground, with a wall out in the open: the dungeon that sticks out of the hill."""
    sky = (v.light >> 4) >= 12
    found = collections.defaultdict(lambda: [0, 0, None])
    solid = v.lab.is_("F")[v.ids]
    for s in v.lab.structures:
        if s["dim"] != v.dim:
            continue
        for p in s["pieces"]:
            m = re.search(r"([a-z_0-9]+:[a-z_0-9/]+)", p["what"].split("|")[0])
            name = m.group(1) if m else p["type"]
            if not re.search("labyrinth|dungeon|below|crypt|vault|cellar|tunnel|mine", s["id"] + name):
                continue
            a, b = np.array(p["box"][:3]) - v.low, np.array(p["box"][3:]) - v.low
            if (b < 1).any() or (a >= np.array(v.size) - 1).any():
                continue
            a, b = np.clip(a, 1, None), np.minimum(b, np.array(v.size) - 2)
            for axis in range(3):
                for side in (a, b):
                    if axis == 1 and side is b:
                        continue
                    at = [np.s_[a[i]:b[i] + 1] for i in range(3)]
                    at[axis] = side[axis]
                    out = list(at)
                    out[axis] = side[axis] + (1 if side is b else -1)
                    bare = solid[tuple(at)] & ~solid[tuple(out)] & sky[tuple(out)]
                    e = found[name]
                    e[0] += int(bare.sum())
                    e[1] += int(solid[tuple(at)].sum())
                    if bare.any() and e[2] is None:
                        spot = [a[0], a[1], a[2]]
                        rest = [i for i in range(3) if i != axis]
                        hit = np.argwhere(bare)[0]
                        spot[axis] = side[axis]
                        for r, h in zip(rest, hit):
                            spot[r] = a[r] + h
                        e[2] = np.array(spot) + v.low
    return [Finding("laid_bare", 3 if bare > 25 else 2, k, f"{k}: {bare} of {all_} blocks of its outer walls are in the open", at, 1) for k, (bare, all_, at) in found.items() if bare > 6]


# ---- all of them

def meant():
    out = []
    for line in labs.lines(os.path.join(os.path.dirname(os.path.abspath(__file__)), "meant.txt")):
        if line.strip() and not line.startswith("#"):
            name, text, *why = (p.strip() for p in line.split("|"))
            out.append((name, text))
    return out


def check(volume, only=None, all_=False):
    known, out = [] if all_ else meant(), []
    for name, f in RULES.items():
        if only and name not in only:
            continue
        out += [x for x in f(volume) if not any(n in (name, "*") and t in x.text for n, t in known)]
    return out


def report(findings, places=None, most=60):
    """The same thing in several places is one line."""
    together = collections.defaultdict(list)
    for i, f in enumerate(findings):
        together[f.rule, re.sub(r"\d+ (?=blocks|places|of)", "", re.sub(r": \d.*", "", f.text))].append((f, places[i] if places else ""))
    rows = []
    for (name, _), all_ in together.items():
        f = max((x for x, _ in all_), key=lambda x: x.count)
        spots = "; ".join(dict.fromkeys(",".join(str(int(c)) for c in x.at) + (f" ({p})" if p else "") for x, p in all_[:4]))
        rows.append((-f.weight, name, -sum(x.count for x, _ in all_), f"{'!' * f.weight:3} {name}: {f.text}  x{sum(x.count for x, _ in all_)}  at {spots}"))
    rows.sort(key=lambda r: r[:3])
    return "\n".join([r[3] for r in rows[:most]] + ([f"... and {len(rows) - most} more"] if len(rows) > most else [])) or "nothing found"
