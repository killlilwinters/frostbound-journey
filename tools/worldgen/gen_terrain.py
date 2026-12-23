"""Shape of the winter Overworld: canyons, gorges, crags and chasms.

Vanilla decides the height of the land with three plain data functions (offset, factor, jaggedness). This script writes our versions of them:
vanilla's own function, bent inside the climate boxes that FrostboundRegion hands to the canyon biomes. One winding noise, frostbound:gorge,
is the middle line of every canyon. The surface rules (gen_worldgen.py) read the same noise, so a river always lies exactly on the canyon floor.

    python -I tools/worldgen/gen_terrain.py <vanilla client jar>

The world has two halves. Where the noise frostbound:realm is above zero lie the fairy-tale lands, with a climate table and shapes of their own:
there the temperature that the biomes are chosen by is four higher than the real one (frostbound:warmth), so the two tables never meet.

The climate boxes here have to agree with FrostboundRegion.refine() and TaleLands. Look at the result with tools/worldgen/terrain_map.sh.
"""
import json
import os
import sys
import zipfile

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
DATA = os.path.join(ROOT, "src", "main", "resources", "data")
MC = "minecraft:overworld/"
T = "frostbound:warmth"            # vanilla's temperature, without the step between the two halves of the world
H, C, E, R = (MC + n for n in ("vegetation", "continents", "erosion", "ridges"))
HEAT = (-0.29, -0.06, 0.15, 0.38)  # TaleLands.HEAT: between the five bands of the fairy-tale lands; dry and wet part at 0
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
    write("frostbound", "noise/reef", {"base_octave": -6, "octave_count": 3, "amplitude_modifiers": [1.0, 0.45, 0.2], "base_amplitude": 1.0})
    func("warmth", json.loads(z.read("data/minecraft/worldgen/density_function/overworld/temperature.json")))
    write("frostbound", "noise/realm", {"base_octave": -10, "octave_count": 3, "amplitude_modifiers": [1.0, 0.8, 0.25], "base_amplitude": 1.0})
    write("frostbound", "noise/fjord", {"base_octave": -9, "octave_count": 3, "amplitude_modifiers": [1.0, 0.5, 0.15], "base_amplitude": 1.0})
    write("frostbound", "noise/terraces", {"base_octave": -8, "octave_count": 3, "amplitude_modifiers": [1.0, 0.4, 0.1], "base_amplitude": 1.0})
    shift = {"shift_x": "minecraft:shift_x", "shift_z": "minecraft:shift_z", "xz_scale": 1.0, "y_scale": 0.0}
    realm = func("realm", once(fn("noise", noise="frostbound:realm", **shift)))
    write("minecraft", "density_function/overworld/temperature",
          add(T, fn("range_choice", input=realm, min_inclusive=0.0, max_exclusive=1000.0, when_in_range=4.0, when_out_of_range=0.0)))
    tales = func("tales", once(rise(realm, -0.03, 0.03)))
    here = sub(1.0, tales)
    n = func("terraces", once(fn("noise", noise="frostbound:terraces", xz_scale=1.0, y_scale=0.0)))
    f = func("fjord", once(fn("abs", input=fn("noise", noise="frostbound:fjord", xz_scale=1.0, y_scale=0.0))))
    g = func("gorge", once(fn("abs", input=fn("noise", noise="frostbound:gorge", xz_scale=1.0, y_scale=0.0))))

    # ---------------------------------------------------------------- where each shape applies (0 to 1)
    dry = fall(H, -0.14, -0.06)
    inland = mul(rise(C, -0.13, -0.03), rise(E, -0.62, -0.42), rise(fn("abs", input=R), 0.045, 0.085))   # not on the coast, on the highest peaks or on a river
    warm = func("shape/candy_canyons", once(mul(top(rise(T, 0.51, 0.59), mul(rise(T, 0.16, 0.24), dry)), inland, here)))
    gorge = func("shape/clockwork_gorge", once(mul(rise(T, -0.17, -0.10), fall(T, 0.15, 0.22), rise(H, 0.08, 0.14), fall(H, 0.26, 0.32), inland, here)))
    crags = func("shape/toybox_crags", once(mul(rise(T, -0.17, -0.10), fall(T, 0.51, 0.59), rise(H, -0.12, -0.06), fall(H, 0.06, 0.12), inland, here)))
    plains = func("shape/tundra_plains", once(mul(top(mul(fall(T, 0.15, 0.22), dry), mul(fall(T, -0.19, -0.12), fall(H, 0.06, 0.12))), inland, here)))
    ice_plain = mul(top(mul(fall(T, -0.50, -0.43), fall(H, -0.14, -0.07)), mul(fall(T, -0.19, -0.12), fall(H, -0.39, -0.32))), rise(fn("abs", input=R), 0.05, 0.12), rise(C, -0.13, -0.03))
    ice_peak = mul(fall(T, 0.12, 0.22), fall(E, -0.45, -0.36), rise(R, 0.40, 0.50), rise(C, -0.05, 0.05))
    ice = func("shape/glacier_chasms", once(mul(low(add(ice_plain, ice_peak), 1.0), here)))

    # The fairy-tale lands, in the order of TaleLands.LANDS
    def tale(name: str, heat: int, wet: bool, where=None) -> str:
        bands = ([rise(T, HEAT[heat - 1] - 0.03, HEAT[heat - 1] + 0.03)] if heat else []) + ([fall(T, HEAT[heat] - 0.03, HEAT[heat] + 0.03)] if heat < 4 else [])
        return func("shape/" + name, once(mul(tales, *bands, rise(H, -0.03, 0.03) if wet else fall(H, -0.03, 0.03), where or lowland)))
    lowland = mul(rise(C, -0.13, -0.03), rise(E, -0.62, -0.42))
    fjord = tale("lantern_fjord", 0, False, mul(rise(C, -0.21, -0.17), rise(E, -0.62, -0.42)))      # out into the sea, and never cut by a river
    archives = tale("sunken_archives", 0, True, inland)
    meadow = tale("bellflower_meadow", 1, False, inland)
    birches = tale("sleigh_bell_woods", 1, True, inland)
    cathedral = tale("cathedral_glade", 2, False, inland)
    organ = tale("music_box_glade", 2, True, inland)
    downs = tale("patchwork_downs", 3, False, inland)
    bog = tale("greenhouse_bog", 3, True, inland)
    terraces = tale("snowglobe_terraces", 4, False, inland)
    wax = tale("candlelit_waxwood", 4, True, inland)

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

    def flat(keep: float, y: float) -> dict:
        """The land with only a part of its hills left, around the height y."""
        return add(mul(keep, land), height(y) - keep * height(74))
    # Frozen fjord: deep dark water under the ice, then slate cliffs with one ledge for the bridges and the lighthouse
    slate = add(mul(0.12, land), curve(f, (0.040, height(47)), (0.058, height(60)), (0.070, height(84)), (0.098, height(86)), (0.110, height(106)),
                                       (0.200, height(108)), (0.420, height(118))), -0.12 * height(74))
    # Sunken archives: reading courts two flights of stairs below the woods
    courts = add(flat(0.15, 0), curve(n, (-0.150, height(67)), (-0.128, height(72)), (-0.070, height(72)), (-0.048, height(78)), (0.200, height(80))), -height(0))
    # Bellflower meadow: an icy rivulet between low banks, like steps cut by the melt
    banks = add(flat(0.20, 69), curve(g, (0.012, -1 / 128), (0.022, 1 / 128), (0.060, 1 / 128), (0.070, 4 / 128), (0.120, 4 / 128), (0.132, 7 / 128),
                                      (0.200, 7 / 128), (0.215, 10 / 128), (0.350, 11 / 128)))
    # Snowglobe terraces: a hillside of eight limestone steps, each wide enough for a pool
    level = [(-0.300 + k * 0.075 + d, height(67 + 5 * (k + (d > 0)))) for k in range(8) for d in (0.0, 0.016)]
    stairs = add(flat(0.10, 0), curve(n, *level), -height(0))
    # Patchwork downs: round hills, one behind the other
    hills = top(add(flat(0.15, 80), mul(n, 34 / 128), mul(fn("noise", noise="frostbound:gorge", xz_scale=1.0, y_scale=0.0), 14 / 128)), height(66))    # dry valleys for the lanes
    # Greenhouse bog: barely above the water, with ponds everywhere
    mire = add(flat(0.04, 64), mul(fn("noise", noise="frostbound:gorge", xz_scale=1.0, y_scale=0.0), 9 / 128))
    waxhills = add(flat(0.25, 73), mul(n, 20 / 128))
    summits = low(land, add(mul(0.25, land), 0.75 * height(176)))                # the peaks end in broad tops, high enough for a telescope
    own = land
    for where, form in ((tales, summits), (birches, flat(0.45, 75)), (cathedral, flat(0.22, 73)), (organ, flat(0.18, 71)), (wax, waxhills), (meadow, banks),
                        (downs, hills), (bog, mire), (archives, courts), (terraces, stairs), (fjord, slate)):
        own = mix(where, own, form)
    # and their valleys are high valleys: only the rivers, the coast and the last step of the range lie low
    crest = func("shape/observatory_heights", once(mul(tales, fall(E, -0.415, -0.365), rise(C, -0.12, -0.02), rise(fn("abs", input=R), 0.05, 0.16))))
    own = mix(crest, own, top(own, add(mul(0.35, own), 0.65 * height(114))))
    shaped = mix(ice, mix(crags, mix(gorge, mix(warm, mix(plains, own, open_snow), canyon), ravine), valley), chasm)
    offset = vanilla["offset"]
    offset["input"]["second"] = shaped
    write("minecraft", "density_function/overworld/offset", offset)

    # The coral caverns follow the depth below the ground, so inside a tall cliff of the fjord they would climb far above the sea. What the biomes are
    # chosen by therefore ends at y 28 there, and at -48 below; the shape of the land keeps vanilla's own depth.
    deep = func("depth", json.loads(z.read("data/minecraft/worldgen/density_function/overworld/depth.json")))
    def only(x, a: float, b: float, then) -> dict:
        return fn("range_choice", input=x, min_inclusive=a, max_exclusive=b, when_in_range=then, when_out_of_range=0.0)
    slates = once(only(realm, 0.0, 1000.0, only(T, -1000.0, HEAT[0], only(H, -1000.0, 0.0, 1.0))))
    lid = fn("gradient", axis="y", from_coordinate=24, from_value=1.5, to_coordinate=28, to_value=0.0)
    base = fn("gradient", axis="y", from_coordinate=-52, from_value=1.0, to_coordinate=-48, to_value=-2.0)
    write("minecraft", "density_function/overworld/depth",
          fn("range_choice", input=slates, min_inclusive=0.5, max_exclusive=2.0, when_in_range=top(low(deep, lid), base), when_out_of_range=deep))
    body = json.loads(z.read("data/minecraft/worldgen/density_function/overworld/sloped_cheese.json"))
    tilt = body["input"]["left"]["left"]["input"]["left"]
    assert tilt["left"] == "minecraft:overworld/depth"
    tilt["left"] = deep
    write("minecraft", "density_function/overworld/sloped_cheese", body)

    # A high factor makes the land follow the profile closely (flat ledges, sheer walls); a low one lets it wander.
    firm = curve(g, (0.020, 40.0), (0.034, 14.0), (0.200, 12.0), (0.300, 7.0))
    write("minecraft", "density_function/overworld/factor", once(mix(
        low(add(terraces, fjord, archives), 1.0), mix(low(add(warm, gorge, crags), 1.0), mix(low(add(plains, meadow, birches, cathedral, organ, downs, bog, wax), 1.0), factor, 9.0), firm), 18.0)))
    write("minecraft", "density_function/overworld/jaggedness", once(mul(jagged, sub(1.0, low(add(warm, gorge, crags, plains, tales), 1.0)))))

    # The Overworld itself: vanilla's dimension with our night sky (realm/client/AuroraSky.java)
    dimension = json.loads(z.read("data/minecraft/dimension_type/overworld.json"))
    dimension["attributes"]["neoforge:custom_skybox"] = "frostbound:aurora"
    with open(os.path.join(DATA, "minecraft", "dimension_type", "overworld.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(dimension, f, indent=2)
        f.write("\n")
    print("terrain written")


if __name__ == "__main__":
    main(sys.argv[1])
