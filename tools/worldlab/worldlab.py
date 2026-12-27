"""Makes pieces of world and inspects them, for people and for agents: no game window, no screenshots.

As a command:      worldlab.py <tool> [name=value ...]          e.g.  worldlab.py check world=try1 place=gulch
As an MCP server:  worldlab.py serve                            (JSON-RPC over standard input and output; needs nothing but Python, numpy and Pillow)

Tools: worlds, generate, job, places, check, find, who, plan, section, view, walk, compare. "worldlab.py help" describes them.
"""
import base64
import io
import json
import os
import re
import subprocess
import sys
import time

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import numpy as np  # noqa: E402

import lab as labs  # noqa: E402

BASH = next((p for p in (r"C:\Program Files\Git\bin\bash.exe", r"C:\Program Files\Git\usr\bin\bash.exe") if os.path.exists(p)), "bash")
PICTURES = os.path.join(labs.ROOT, "run", "lab", "pictures")
STRUCTURES = ["frost_raider_outpost", "aurora_lighthouse", "festive_village", "giant_gift", "legion_camp", "legion_camp_below"]
SITES = ["harbor", "cove", "post", "feast", "baths", "guild", "school", "quilters", "scribes", "cure", "watch", "landing", "valve", "camp", "halt", "gulch", "arch", "survey", "glade", "hollow"]
REALM = ["box frostbound:santas_realm -80 -60 130 105 citadel", "box frostbound:santas_realm 200 -190 376 0 works", "box frostbound:santas_realm -40 -230 40 -150 arrival"]
BUNDLES = {
    "structures": [f"structure frostbound:{s} 2" for s in STRUCTURES],
    "sites": [f"site {s} 1" for s in SITES],
    "cathedral": ["site abbey 1 150"],
    "realm": REALM,
}
TOOLS, OPEN = {}, {}


def tool(about, **params):
    def add(f):
        TOOLS[f.__name__] = (f, about, params)
        return f
    return add


class Problem(Exception):
    pass


def world(name):
    if not name:
        done = finished()
        if not done:
            raise Problem("no world has been made yet; use generate")
        name = done[0]
    stamp = os.path.getmtime(os.path.join(labs.WORLDS, name, "lab", "done.txt")) if os.path.exists(os.path.join(labs.WORLDS, name, "lab", "done.txt")) else 0
    if name not in OPEN or OPEN[name][0] != stamp:
        OPEN.clear()                                            # one world at a time, the computer is small
        OPEN[name] = (stamp, labs.Lab(name))
    return OPEN[name][1]


def finished():
    if not os.path.isdir(labs.WORLDS):
        return []
    done = [n for n in os.listdir(labs.WORLDS) if os.path.exists(os.path.join(labs.WORLDS, n, "lab", "done.txt"))]
    return sorted(done, key=lambda n: -os.path.getmtime(os.path.join(labs.WORLDS, n, "lab", "done.txt")))


def numbers(text, n):
    out = [int(float(v)) for v in re.split(r"[ ,;]+", str(text).strip())]
    if len(out) != n:
        raise Problem(f"{n} numbers wanted, not '{text}'")
    return out


def box_of(lab, place, box, dim, margin=0):
    """The box that is meant: six numbers, or a place, and there everything from its lowest building up to its roofs."""
    if box:
        return dim or labs.OVER, *(lambda b: (b[:3], b[3:]))(numbers(box, 6))
    p = lab.place(place) if place else lab.places[0]
    return p["dim"], [p["box"][0] - margin, p["box"][1], p["box"][2] - margin], [p["box"][3] + margin, p["box"][4], p["box"][5] + margin]


def gaps(v):
    """A warning where part of a box was never recorded: nothing can be said about it."""
    return "" if v.made.all() else f"\nnot recorded: {100 * (1 - v.made.mean()):.0f} % of the ground of this box; nothing is known there, and nobody walks through it"


def trimmed(lab, dim, low, high):
    """The same box without the empty sky and without the untouched ground, or None."""
    v = lab.volume(dim, low, high)
    rows = np.nonzero(v.built.any((0, 2)))[0]
    if not len(rows):
        rows = np.nonzero((v.ids != 0).any((0, 2)))[0][-20:]
    return [low[0], max(int(v.low[1]), int(v.low[1] + rows[0]) - 6), low[2]], [high[0], min(int(v.high[1]), int(v.low[1] + rows[-1]) + 8), high[2]]


def told(image, name):
    os.makedirs(PICTURES, exist_ok=True)
    path = os.path.join(PICTURES, re.sub(r"[^a-z0-9_.-]+", "_", name.lower()) + ".png")
    image.save(path)
    return path


# ---- making worlds

@tool("Lists the worlds that have been made, newest first.")
def worlds():
    out = []
    for n in finished():
        lab = os.path.join(labs.WORLDS, n, "lab")
        out.append(f"{n}: seed {''.join(labs.lines(os.path.join(lab, 'seed.txt')))}, {', '.join(labs.lines(os.path.join(lab, 'done.txt')))}, {len(labs.lines(os.path.join(lab, 'chunks.tsv')))} chunks")
    return "\n".join(out) or "none yet"


@tool("Makes pieces of a new world in the background, without a player and without a window. It waits for the lock of this computer, so it never runs beside a game. Ask 'job' how far it is.",
      name=("string", "name of the new world", True), seed=("string", "world seed, default frostbound2026", False),
      want=("string", "what to make, separated by ';'. Bundles: structures, sites, cathedral, realm. Or single wishes: 'structure frostbound:frost_raider_outpost 3', 'site gulch 1 [radius]', 'ruin chapel 1', "
                      "'biome frostbound:frosted_orchard 96', 'box minecraft:overworld x0 z0 x1 z1 [name]', 'from x z' (where searches begin)", True),
      checkout=("string", "folder of another checkout of the mod whose code should be used (it must contain tools/worldlab)", False))
def generate(name, want, seed="frostbound2026", checkout=""):
    if not re.fullmatch(r"[a-z0-9_-]+", name):
        raise Problem("a name of small letters, digits, _ and - please")
    root = checkout or labs.ROOT
    if os.path.exists(os.path.join(labs.WORLDS, name)):
        raise Problem(f"{name} exists already, choose another name")
    order = [line for w in re.split(r"[;\n]", want) if w.strip() for line in BUNDLES.get(w.strip(), [w.strip()])]
    for line in order:
        if line.split()[0] not in ("structure", "site", "ruin", "biome", "box", "from"):
            raise Problem(f"what is '{line}'? Known: {', '.join(BUNDLES)}, structure, site, ruin, biome, box, from")
    os.makedirs(os.path.join(labs.ROOT, "run", "lab", "jobs"), exist_ok=True)
    log = os.path.join(labs.ROOT, "run", "lab", "jobs", name + ".txt")
    with open(log, "w", encoding="utf-8") as out:
        p = subprocess.Popen([BASH, "tools/worldlab/lab.sh", name, seed], cwd=root, stdin=subprocess.PIPE, stdout=out, stderr=subprocess.STDOUT, creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0) | getattr(subprocess, "CREATE_NEW_PROCESS_GROUP", 0))
        p.stdin.write("\n".join(order).encode())
        p.stdin.close()
    return f"started {name} with {len(order)} wishes:\n" + "\n".join(order)


@tool("How far a world is that is being made.", name=("string", "its name", True), wait=("integer", "wait up to so many seconds for the end (at most 50)", False))
def job(name, wait=0):
    log, done = os.path.join(labs.ROOT, "run", "lab", "jobs", name + ".txt"), os.path.join(labs.WORLDS, name, "lab", "done.txt")
    until = time.time() + min(50, int(wait))
    failed = os.path.join(os.path.dirname(done), "failed.txt")
    while time.time() < until and not os.path.exists(done) and not os.path.exists(failed):
        time.sleep(1)
    rows = labs.lines(log)[-6:]
    if os.path.exists(done):
        return "finished: " + ", ".join(labs.lines(done)) + "\n" + "\n".join(rows)
    if os.path.exists(failed) or any("did not compile" in s or "gave up" in s for s in rows):
        return "failed:\n" + "\n".join(rows + labs.lines(failed))
    live = [re.sub(r"^.*\[lab\]", "[lab]", s) for s in labs.lines(os.path.join(labs.ROOT, "run", "lab", "log.txt")) if "[lab]" in s][-2:] if any("starting" in s for s in rows) else []
    return "\n".join(["still at it"] + rows + live)


# ---- looking round

@tool("What there is in a world: the places asked for, every structure with its box, every town.", world_=("string", "name of the world, default the newest", False))
def places(world_=""):
    lab = world(world_)
    out = [f"{lab.name}, seed {lab.seed}, {len(lab.chunks)} chunks"]
    out += [f"place '{p['name']}' ({p['kind']}) in {p['dim']}, middle {p['middle']}, faces {p.get('front', '-')}, box {p['box']}" for p in lab.places]
    out += [f"structure {s['id']} in {s['dim']}, box {s['box']}, {len(s['pieces'])} pieces" for s in lab.structures]
    out += [f"town {t[0]} at {t[1]},{t[2]},{t[3]} facing {t[4]}" for t in lab.towns]
    out += [f"NOT FOUND: {s}" for s in labs.lines(lab.path("missing.txt"))]
    return "\n".join(out)


WORLD = ("string", "name of the world, default the newest", False)
PLACE = ("string", "name of a place, or part of it (see places); default the first", False)
BOX = ("string", "instead of a place: x0,y0,z0,x1,y1,z1", False)
DIM = ("string", "dimension of the box, default minecraft:overworld", False)


@tool("Runs the rules over places: one object built into another, things grown into rooms, blocks the game itself would drop or change, floating parts, rooms and chests nobody can reach, stairs into the ceiling, walled-in fires, "
      "stuck creatures, chests that cannot open, water that runs out, dungeons that stick out of a hill. !!! serious, !! worth a look, ! small.",
      world_=WORLD, place=("string", "one place; default all of them", False), box=BOX, dim=DIM, rules=("string", "only these rules, separated by commas", False),
      all_=("boolean", "also what meant.txt says is meant to be so", False), most=("integer", "how many lines at most, default 60", False))
def check(world_="", place="", box="", dim="", rules="", all_=False, most=60):
    import rules as laws
    lab, found, where, begin, note = world(world_), [], [], time.time(), ""
    unknown = [r for r in rules.replace(" ", "").split(",") if r and r not in laws.RULES]
    if unknown:
        raise Problem(f"no rule {unknown}; there are: {', '.join(laws.RULES)}")
    boxes = [("", *box_of(lab, "", box, dim))] if box else [(p["name"], *box_of(lab, p["name"], "", "")) for p in (lab.places if not place else [lab.place(place)])]
    for name, d, low, high in boxes:
        low, high = trimmed(lab, d, low, high)
        v = lab.volume(d, low, high)
        note += gaps(v) if box else ""
        more = laws.check(v, set(rules.replace(" ", "").split(",")) if rules else None, all_)
        found += more
        where += [name] * len(more)
        lab.chunk.cache_clear()
    return f"{len(boxes)} places, {len(found)} findings, {time.time() - begin:.0f} s{note}\n" + laws.report(found, where, int(most))


@tool("Finds blocks by name (a regular expression) with their places, counted per builder.", block=("string", "e.g. campfire|ladder$", True), world_=WORLD, place=PLACE, box=BOX, dim=DIM, most=("integer", "places shown per builder, default 5", False))
def find(block, world_="", place="", box="", dim="", most=5):
    import rules as laws
    lab = world(world_)
    v = lab.volume(*box_of(lab, place, box, dim))
    by = {}
    for c in np.nonzero(lab.like(block)[v.ids].ravel())[0]:
        by.setdefault((v.lab.short[v.ids.ravel()[c]], (laws.told(v, v.maker.ravel()[c], v.runs.ravel()[c]) or ("the land",))[-1] if v.maker.ravel()[c] >= 0 else "the land"), []).append(c)
    rows = [f"{len(c):5d} {name}  {who}  " + " ".join(",".join(map(str, w)) for w in v.world(c[:int(most)])) for (name, who), c in sorted(by.items(), key=lambda e: -len(e[1]))]
    return "\n".join(rows[:80]) or "none"


@tool("The whole history of one block: what stood there, what came, and which lines of the code did it.", at=("string", "x,y,z", True), world_=WORLD, dim=DIM)
def who(at, world_="", dim=""):
    p = numbers(at, 3)
    v = world(world_).volume(dim or labs.OVER, [p[0] - 1, p[1] - 1, p[2] - 1], [p[0] + 1, p[1] + 1, p[2] + 1])
    return "\n".join(v.who(*p))


@tool("One floor of a building: as a picture from above with everything over it taken away, or in letters.", y=("integer", "height of the floor one stands on", True), world_=WORLD, place=PLACE, box=("string", "x0,z0,x1,z1 instead of the whole place", False), dim=DIM,
      letters=("boolean", "letters instead of a picture", False), height=("integer", "how many blocks above the floor stay, default 2", False))
def plan(y, world_="", place="", box="", dim="", letters=False, height=2):
    import show
    lab = world(world_)
    y = int(y)
    d, low, high = (dim or (lab.place(place)["dim"] if place else labs.OVER), *(lambda b: ([b[0], 0, b[1]], [b[2], 0, b[3]]))(numbers(box, 4))) if box else box_of(lab, place, "", "")
    v = lab.volume(d, [low[0], y - 6, low[2]], [high[0], y + 4, high[2]])
    if letters:
        return show.plan(v, y)
    return show.floor(v, y, int(height)), f"{lab.name}_{place or 'box'}_plan_y{y}"


@tool("A cut through a building, seen from the side: a picture, or letters. axis x: the plane x=at seen from the west; axis z: the plane z=at seen from the south.", axis=("string", "x or z", True), at=("integer", "where to cut", True), world_=WORLD, place=PLACE, box=BOX, dim=DIM,
      letters=("boolean", "letters instead of a picture", False))
def section(axis, at, world_="", place="", box="", dim="", letters=False):
    import show
    lab = world(world_)
    d, low, high = box_of(lab, place, box, dim)
    if not box:
        low, high = trimmed(lab, d, low, high)
    v = lab.volume(d, low, high)
    if letters:
        return show.section(v, axis, int(at))
    return show.cut(v, axis, int(at)), f"{lab.name}_{place or 'box'}_cut_{axis}{at}"


@tool("A picture from anywhere, with the real models and textures: what somebody at eye would see looking at look.", eye=("string", "x,y,z", True), look=("string", "x,y,z", True), world_=WORLD, dim=DIM, night=("boolean", "at night", False),
      roof=("integer", "leave out everything from this height up, to look into rooms", False), far=("integer", "how far it sees, default 90", False), size=("string", "default 960x540", False))
def view(eye, look, world_="", dim="", night=False, roof=None, far=90, size="960x540"):
    import show
    lab, a, b, far = world(world_), [float(v) for v in eye.split(",")], [float(v) for v in look.split(",")], int(far)
    ahead = (np.array(b) - a) / np.linalg.norm(np.array(b) - a)
    tip = np.array(a) + ahead * far
    low, high = np.minimum(a, tip) - far * 0.6, np.maximum(a, tip) + far * 0.6                # only what the camera can see
    low, high = np.maximum(low, np.array(a) - far), np.minimum(high, np.array(a) + far)
    v = lab.volume(dim or labs.OVER, [int(i) for i in low], [int(i) for i in high])
    return show.view(v, a, b, tuple(int(s) for s in size.split("x")), 70, night, None if roof is None else int(roof)), f"{lab.name}_view_{eye}"


@tool("Whether a player on foot gets from one spot to another, and where the way ends if not.", start=("string", "x,y,z, or 'outside'", True), goal=("string", "x,y,z", True), world_=WORLD, place=PLACE, box=BOX, dim=DIM)
def walk(start, goal, world_="", place="", box="", dim=""):
    import rules as laws
    lab = world(world_)
    d, low, high = box_of(lab, place, box, dim)
    if not box:
        low, high = trimmed(lab, d, low, high)
    v = lab.volume(d, low, high)
    w = laws.Walk(v)
    cell = lambda p: np.ravel_multi_index(v.cell(*p), v.size)
    begin = w.outside() if start == "outside" else np.array([cell(numbers(start, 3))])
    end, seen = numbers(goal, 3), w.reach(begin)
    spots = v.world(np.nonzero(seen)[0])
    if not len(spots):
        return "one cannot even stand at the start" + gaps(v)
    away = np.abs(spots - end).sum(1)
    best = spots[np.argmin(away)]
    return f"{'yes' if away.min() == 0 else 'no'}: {len(spots)} places reached, the nearest to the goal is {','.join(map(str, best))}, {away.min()} blocks from it" + gaps(v)


@tool("What differs between two worlds of the same seed, for instance before and after a change of the code, counted per builder.", a=("string", "first world", True), b=("string", "second world", True), place=PLACE, box=BOX, dim=DIM)
def compare(a, b, place="", box="", dim=""):
    import collections
    import rules as laws
    one, two = labs.Lab(a), labs.Lab(b)
    args = box_of(one, place, box, dim)
    v, w = one.volume(*args), two.volume(*args)
    here, there = np.array(one.states, object)[v.ids], np.array(two.states, object)[w.ids]
    both = v.made[:, None, :] & w.made[:, None, :]
    apart, by = np.argwhere((here != there) & both), collections.defaultdict(list)
    for x, y, z in apart:
        m = w if w.maker[x, y, z] >= 0 else v
        by[(laws.told(m, m.maker[x, y, z], m.runs[x, y, z]) or ("the land",))[-1] if m.maker[x, y, z] >= 0 else "the land"].append((x, y, z))
    rows = [f"{len(c):6d} {who}: {here[c[0]]} -> {there[c[0]]} at {','.join(str(int(i)) for i in np.array(c[0]) + v.low)}" for who, c in sorted(by.items(), key=lambda e: -len(e[1]))]
    return f"{len(apart)} blocks differ\n" + "\n".join(rows[:60])


# ---- as a command and as a server

def call(name, args):
    if name not in TOOLS:
        raise Problem(f"no tool {name}; there are: {', '.join(TOOLS)}")
    f, _, params = TOOLS[name]
    clean = {}
    for k, v in args.items():
        k = k if k in params else k + "_"
        if k not in params:
            raise Problem(f"{name} does not know '{k.rstrip('_')}'; it takes: {', '.join(p.rstrip('_') for p in params)}")
        clean[k] = v in (True, "true", "1", "yes") if params[k][0] == "boolean" else v
    missing = [k for k, p in params.items() if p[2] and k not in clean]
    if missing:
        raise Problem(f"{name} needs {', '.join(missing)}")
    return f(**clean)


def serve():
    out = os.fdopen(os.dup(1), "wb")
    os.dup2(2, 1)                                               # whatever prints by mistake must not get into the answers

    def answer(message):
        out.write(json.dumps(message, ensure_ascii=False).encode() + b"\n")
        out.flush()

    for line in sys.stdin.buffer:
        if not line.strip():
            continue
        try:
            ask = json.loads(line)
        except ValueError:
            continue
        number, method, params = ask.get("id"), ask.get("method"), ask.get("params") or {}
        if number is None:
            continue
        if method == "initialize":
            result = {"protocolVersion": params.get("protocolVersion", "2025-06-18"), "capabilities": {"tools": {}}, "serverInfo": {"name": "worldlab", "version": "1"},
                      "instructions": "Makes pieces of Minecraft world with the mod in this checkout and inspects them without starting the game. Order: generate, job until finished, places, check, then who/plan/section/view for what looks wrong."}
        elif method == "ping":
            result = {}
        elif method == "tools/list":
            result = {"tools": [{"name": n, "description": about, "inputSchema": {"type": "object", "properties": {k.rstrip("_"): {"type": p[0], "description": p[1]} for k, p in params_.items()},
                                                                                  "required": [k.rstrip("_") for k, p in params_.items() if p[2]]}} for n, (_, about, params_) in TOOLS.items()]}
        elif method == "tools/call":
            try:
                got = call(params.get("name"), params.get("arguments") or {})
                if isinstance(got, tuple):
                    image, name = got
                    path, data = told(image, name), io.BytesIO()
                    image.save(data, "PNG")
                    content = [{"type": "image", "data": base64.b64encode(data.getvalue()).decode(), "mimeType": "image/png"}, {"type": "text", "text": f"{path} ({image.width} x {image.height})"}]
                else:
                    content = [{"type": "text", "text": got}]
                result = {"content": content}
            except Exception as e:                              # an answer that says what went wrong is better than a dead server
                result = {"content": [{"type": "text", "text": f"{type(e).__name__}: {e}"}], "isError": True}
        else:
            answer({"jsonrpc": "2.0", "id": number, "error": {"code": -32601, "message": f"unknown method {method}"}})
            continue
        answer({"jsonrpc": "2.0", "id": number, "result": result})


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    if len(sys.argv) < 2 or sys.argv[1] == "help":
        print(__doc__)
        for n, (_, about, params) in TOOLS.items():
            print(f"{n}: {about}")
            for k, p in params.items():
                print(f"    {k.rstrip('_')}{'' if p[2] else ' (optional)'}: {p[1]}")
        return
    if sys.argv[1] == "serve":
        serve()
        return
    try:
        got = call(sys.argv[1], dict(a.split("=", 1) for a in sys.argv[2:]))
    except (Problem, ValueError) as e:
        sys.exit(str(e))
    print(told(*got) if isinstance(got, tuple) else got)


if __name__ == "__main__":
    main()
