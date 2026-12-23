"""Shape of the winter Overworld: canyons, gorges, crags and chasms.

Vanilla decides the height of the land with three plain data functions (offset, factor, jaggedness). This script writes our versions of them:
vanilla's own function, bent inside the climate boxes that FrostboundRegion hands to the canyon biomes. One winding noise, frostbound:gorge,
is the middle line of every canyon. The surface rules (gen_worldgen.py) read the same noise, so a river always lies exactly on the canyon floor.

    python -I tools/worldgen/gen_terrain.py <vanilla client jar>

The climate boxes here and in FrostboundRegion.refine() have to agree. Look at the result with tools/worldgen/terrain_map.sh.
"""
import json
import os
import sys
import zipfile

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
DATA = os.path.join(ROOT, "src", "main", "resources", "data")
MC = "minecraft:overworld/"
T, H, C, E, R = (MC + n for n in ("temperature", "vegetation", "continents", "erosion", "ridges"))
FLOOR = 67          # the canyon floors: the finished ground lies a block or two lower, still above the sea


def fn(kind: str, **kw) -> dict:
    return {"type": "minecraft:" + kind, **kw}


def two(kind: str, a, b, *more) -> dict:
    out = fn(kind, left=a, right=b)
    for m in more:
        out = fn(kind, left=out, right=m)
    return out


def add(*a): return two("add", *a)
def mul(*a): return two("mul", *a)
def sub(a, b): return two("sub", a, b)
def top(*a): return two("max", *a)
def low(*a): return two("min", *a)
def once(a): return fn("cache", input=a)
def mix(alpha, a, b): return fn("lerp", alpha=alpha, first=a, second=b)


def curve(x, *points) -> dict:
    """A smooth curve through (x, y) points, level at each of them, so two points at the same height make a flat ledge."""
    return fn("spline", spline={"coordinate": x, "points": [{"location": a, "derivative": 0.0, "value": b} for a, b in points]})


def rise(x, a: float, b: float) -> dict:
    return curve(x, (a, 0.0), (b, 1.0))


def fall(x, a: float, b: float) -> dict:
    return curve(x, (a, 1.0), (b, 0.0))


def height(y: float) -> float:
    """Block height -> vanilla's offset."""
    return (y - 128) / 128


def write(ns: str, path: str, obj) -> str:
    p = os.path.join(DATA, ns, "worldgen", path + ".json")
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=1 if ns == "minecraft" or "vanilla" in path else 2)
        f.write("\n")
    return f"{ns}:{path.split('/', 1)[1]}"


def func(name: str, obj) -> str:
    return write("frostbound", "density_function/" + name, obj)


def main(jar: str) -> None:
    z = zipfile.ZipFile(jar)
    vanilla = {n: json.loads(z.read(f"data/minecraft/worldgen/density_function/overworld/{n}.json")) for n in ("offset", "factor", "jaggedness")}
    # offset is cache(lerp(blend, old chunks, land)); only the land part is ours to bend
    land = func("vanilla/land", vanilla["offset"]["input"]["second"])
    factor = func("vanilla/factor", vanilla["factor"])
    jagged = func("vanilla/jaggedness", vanilla["jaggedness"])

    write("frostbound", "noise/gorge", {"base_octave": -8, "octave_count": 3, "amplitude_modifiers": [1.0, 0.45, 0.12], "base_amplitude": 1.0})
    write("frostbound", "noise/cave_river", {"base_octave": -7, "octave_count": 2, "amplitude_modifiers": [1.0, 0.3], "base_amplitude": 1.0})
    g = func("gorge", once(fn("abs", input=fn("noise", noise="frostbound:gorge", xz_scale=1.0, y_scale=0.0))))

    # ---------------------------------------------------------------- where each shape applies (0 to 1)
    dry = fall(H, -0.14, -0.06)
    inland = mul(rise(C, -0.13, -0.03), rise(E, -0.62, -0.42), rise(fn("abs", input=R), 0.045, 0.085))   # not on the coast, on the highest peaks or on a river
    warm = func("shape/candy_canyons", once(mul(top(rise(T, 0.51, 0.59), mul(rise(T, 0.16, 0.24), dry)), inland)))
    gorge = func("shape/clockwork_gorge", once(mul(rise(T, -0.17, -0.10), fall(T, 0.15, 0.22), rise(H, 0.08, 0.14), fall(H, 0.26, 0.32), inland)))
    crags = func("shape/toybox_crags", once(mul(rise(T, -0.17, -0.10), fall(T, 0.51, 0.59), rise(H, -0.12, -0.06), fall(H, 0.06, 0.12), inland)))
    plains = func("shape/tundra_plains", once(mul(top(mul(fall(T, 0.15, 0.22), dry), mul(fall(T, -0.19, -0.12), fall(H, 0.06, 0.12))), inland)))
    ice_plain = mul(top(mul(fall(T, -0.50, -0.43), fall(H, -0.14, -0.07)), mul(fall(T, -0.19, -0.12), fall(H, -0.39, -0.32))), rise(fn("abs", input=R), 0.05, 0.12), rise(C, -0.13, -0.03))
    ice_peak = mul(fall(T, 0.12, 0.22), fall(E, -0.45, -0.36), rise(R, 0.40, 0.50), rise(C, -0.05, 0.05))
    ice = func("shape/glacier_chasms", once(low(add(ice_plain, ice_peak), 1.0)))

    # ---------------------------------------------------------------- the profiles, from the middle line outwards
    floor = height(FLOOR)
    # Candy canyons: river, bank, then three walls with snowy ledges between them, and far from the canyon one more step up
    rim = add(mul(0.35, land), height(110) - 0.35 * height(72))
    steps = curve(g, (0.014, 0.0), (0.022, 0.06), (0.038, 0.10), (0.043, 0.38), (0.068, 0.42), (0.073, 0.70), (0.102, 0.74), (0.107, 1.0),
                  (0.250, 1.03), (0.262, 1.24), (0.400, 1.28), (0.415, 1.50))
    canyon = add(floor, mul(steps, sub(rim, floor)))
    # Clockwork gorge: a frozen stream between two tall walls, with a single ledge for the machinery
    high = add(mul(0.35, land), height(122) - 0.35 * height(72))
    walls = curve(g, (0.016, 0.0), (0.034, 0.08), (0.046, 0.52), (0.070, 0.56), (0.082, 1.0), (0.200, 1.02), (0.240, 1.18))
    ravine = add(floor, mul(walls, sub(high, floor)))
    # Toybox valley: a broad winding floor for the railway, with crags on both sides
    valley = add(land, curve(g, (0.085, 0.0), (0.097, 12 / 128), (0.125, 14 / 128), (0.137, 32 / 128), (0.200, 35 / 128), (0.212, 48 / 128), (0.340, 54 / 128)))
    # Tundra and midnight snowfield: wide open and nearly flat
    open_snow = add(mul(0.28, land), height(72) - 0.28 * height(74))
    # Glacier: a narrow, bottomless-looking crack; on the plain the ice first rises above the snow
    lifted = add(land, mul(ice_plain, 34 / 128))
    chasm = top(sub(lifted, curve(g, (0.022, 86 / 128), (0.036, 70 / 128), (0.052, 0.0))), floor)
    shaped = mix(ice, mix(crags, mix(gorge, mix(warm, mix(plains, land, open_snow), canyon), ravine), valley), chasm)
    offset = vanilla["offset"]
    offset["input"]["second"] = shaped
    write("minecraft", "density_function/overworld/offset", offset)

    # A high factor makes the land follow the profile closely (flat ledges, sheer walls); a low one lets it wander.
    firm = curve(g, (0.020, 40.0), (0.034, 14.0), (0.200, 12.0), (0.300, 7.0))
    write("minecraft", "density_function/overworld/factor", once(mix(low(add(warm, gorge, crags), 1.0), mix(plains, factor, 9.0), firm)))
    write("minecraft", "density_function/overworld/jaggedness", once(mul(jagged, sub(1.0, low(add(warm, gorge, crags, plains), 1.0)))))

    # The Overworld itself: vanilla's dimension with our night sky (realm/client/AuroraSky.java)
    dimension = json.loads(z.read("data/minecraft/dimension_type/overworld.json"))
    dimension["attributes"]["neoforge:custom_skybox"] = "frostbound:aurora"
    with open(os.path.join(DATA, "minecraft", "dimension_type", "overworld.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(dimension, f, indent=2)
        f.write("\n")
    print("terrain written")


if __name__ == "__main__":
    main(sys.argv[1])
