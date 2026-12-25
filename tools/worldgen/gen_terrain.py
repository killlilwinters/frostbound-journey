"""Shape of the winter Overworld: canyons, gorges, crags and chasms.

Vanilla decides the height of the land with three plain data functions (offset, factor, jaggedness). This script writes our versions of them:
vanilla's own function, bent inside the climate boxes that FrostboundRegion hands to the canyon biomes. One winding noise, frostbound:gorge,
is the middle line of every canyon. The surface rules (gen_worldgen.py) read the same noise, so a river always lies exactly on the canyon floor.

    python -I tools/worldgen/gen_terrain.py <vanilla client jar>

The world has two halves. Where the noise frostbound:realm is above zero lie the fairy-tale lands, with a climate table and shapes of their own:
there the temperature that the biomes are chosen by is four higher than the real one (frostbound:warmth), so the two tables never meet.
Out of both of them the noise frostbound:spill cuts a third part, the sweet lands, where it is eight higher.

The climate boxes here have to agree with FrostboundRegion.refine(), TaleLands and SweetLands. Look at the result with tools/worldgen/terrain_map.sh.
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
SPILL = 0.20        # where frostbound:spill is higher than this lie the sweet lands: about a quarter of the world
SWEET_HEAT = (-0.13, 0.21)         # SweetLands.HEAT: between their three bands; dry and wet part at 0
SWEET_DAMP = 0.22                 # in the middle band: drier than this the lollipop valley, wetter the cotton candy orchard (SweetLands.java)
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
    write("frostbound", "noise/spill", {"base_octave": -10, "octave_count": 3, "amplitude_modifiers": [1.0, 0.7, 0.2], "base_amplitude": 1.0})
    write("frostbound", "noise/patches", {"base_octave": -4, "octave_count": 2, "amplitude_modifiers": [1.0, 0.8], "base_amplitude": 1.0})       # snow and turf by turns, three to eight blocks across
    write("frostbound", "noise/pools", {"base_octave": -6, "octave_count": 3, "amplitude_modifiers": [1.0, 0.6, 0.35], "base_amplitude": 1.0})
    spill = func("spill", once(fn("noise", noise="frostbound:spill", **shift)))
    realm = func("realm", once(low(fn("noise", noise="frostbound:realm", **shift), sub(SPILL, spill))))        # never above zero where the sweet lands are
    write("minecraft", "density_function/overworld/temperature",
          add(T, fn("range_choice", input=spill, min_inclusive=SPILL, max_exclusive=1000.0, when_in_range=8.0,
                    when_out_of_range=fn("range_choice", input=realm, min_inclusive=0.0, max_exclusive=1000.0, when_in_range=4.0, when_out_of_range=0.0))))
    tales = func("tales", once(rise(realm, -0.03, 0.03)))
    sweets = func("sweets", once(rise(spill, SPILL - 0.03, SPILL + 0.03)))
    here = sub(1.0, add(tales, sweets))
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

    # The sweet lands, in the order of SweetLands.LANDS. Rivers, beaches and peaks inside of them are theirs as well
    def candy(name: str, heat: int, wet: bool, *among) -> str:
        """among: what else has to hold where three lands share one band of heat."""
        bands = ([rise(T, SWEET_HEAT[heat - 1] - 0.03, SWEET_HEAT[heat - 1] + 0.03)] if heat else []) + ([fall(T, SWEET_HEAT[heat] - 0.03, SWEET_HEAT[heat] + 0.03)] if heat < 2 else [])
        return func("shape/" + name, once(mul(sweets, *bands, rise(H, -0.03, 0.03) if wet else fall(H, -0.03, 0.03), *among, rise(C, -0.21, -0.13))))
    railway, pipes = candy("toy_train_pass", 0, False), candy("glass_pipe_gorge", 0, True)
    drifts, cocoa = candy("marshmallow_basin", 1, False), candy("chocolate_valley", 1, True, fall(H, SWEET_DAMP - 0.03, SWEET_DAMP + 0.03))
    orchard = candy("cotton_candy_orchard", 1, True, rise(H, SWEET_DAMP - 0.03, SWEET_DAMP + 0.03))
    mesas, geysers = candy("praline_badlands", 2, False), candy("peppermint_springs", 2, True)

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
    # ---- the sweet lands. A river lies wherever the ground sinks below the sea: vanilla fills it with water, and SweetWaters makes chocolate of that
    G = fn("noise", noise="frostbound:gorge", xz_scale=1.0, y_scale=0.0)

    def lay(keep: float, x, *points) -> dict:
        """The land follows the points (x, block height), with a part of its own hills on top."""
        return add(flat(keep, 0), curve(x, *((a, height(y + 1.5)) for a, y in points)), -height(0))
    # Chocolate valley: the river, then mint terraces of two and three blocks, then the hills with the pines
    banks_of_mint = lay(0.10, g, (0.010, 56), (0.020, 59), (0.028, 62.6), (0.040, 63), (0.046, 65), (0.076, 65), (0.084, 67), (0.106, 67), (0.112, 70), (0.142, 70), (0.149, 73), (0.190, 73),
                        (0.198, 76), (0.250, 77), (0.330, 90), (0.450, 97), (0.700, 112))
    # Glass-pipe gorge: a dark chasm with a caramel stream, one inspection ledge on each side, and the rim far above it
    chute = lay(0.12, g, (0.024, 57), (0.036, 61), (0.044, 66), (0.056, 90), (0.060, 91), (0.090, 91), (0.102, 121), (0.200, 124), (0.300, 130), (0.500, 136))
    # Marshmallow basin: a chain of warm pools with land bridges between them. Wafer cliffs stand on one side, whipped terraces climb on the other, and where the basin widens there is room for a camp
    wide = mul(fall(n, -0.20, -0.04), 0.085)
    off = sub(g, add(wide, 0.007))
    baked = lay(0.10, off, (0.028, 65), (0.034, 73), (0.060, 74), (0.066, 82), (0.190, 84), (0.260, 90), (0.450, 97))
    whipped = lay(0.10, off, (0.024, 65), (0.028, 67), (0.040, 67), (0.044, 69), (0.056, 69), (0.060, 71), (0.072, 72), (0.077, 75), (0.095, 75), (0.100, 78), (0.122, 78), (0.128, 82), (0.190, 83), (0.300, 92), (0.450, 98))
    puddle = fn("noise", noise="frostbound:pools", xz_scale=1.0, y_scale=0.0)
    pools = mul(fall(add(sub(g, mul(wide, 0.14)), mul(puddle, 0.012)), 0.009, 0.021), rise(puddle, -0.34, -0.20), fall(puddle, 0.26, 0.40))
    basin = add(mix(rise(G, -0.006, 0.006), baked, whipped), mul(rise(g, 0.20, 0.34), n, 26 / 128), mul(pools, -7 / 128))
    # Toy-train pass: a deep V, with one shelf for the station half way up each wall and a cliff behind it for the tunnels
    vale = add(lay(0.03, g, (0.020, 66), (0.036, 68), (0.062, 77), (0.095, 92), (0.101, 94.4), (0.149, 94.4), (0.157, 107), (0.210, 118), (0.270, 129), (0.420, 144), (0.700, 152)), mul(rise(g, 0.15, 0.25), n, 22 / 128), mul(rise(g, 0.155, 0.24), add(flat(0.14, 0), -height(0))))
    # Praline badlands: a caramel river, a floor that climbs in low steps to the foot of the cliffs, mesas in three storeys, slots cut right through them. In some places the canyon opens, and there a town fits in
    away = sub(g, mul(fall(n, -0.26, -0.12), 0.042))
    tables = low(lay(0.08, g, (0.020, 57), (0.030, 60), (0.038, 65), (0.046, 70), (0.080, 130)),
                 lay(0.08, away, (0.036, 65), (0.054, 66), (0.072, 67.6), (0.092, 70), (0.101, 86), (0.124, 87.5), (0.132, 104), (0.280, 106), (0.290, 114), (0.700, 116)))
    slot = mul(fall(fn("abs", input=sub(n, 0.05)), 0.010, 0.020), rise(away, 0.10, 0.13))
    tables = mix(slot, tables, height(70))
    # Peppermint springs: a caldera of low steps, with a ring of slopes about it
    caldera = add(lay(0.10, n, *((-0.270 + k * 0.075 + d, 65 + 3 * (k + (d > 0))) for k in range(7) for d in (0.0, 0.014))), mul(rise(g, 0.24, 0.46), 26 / 128))
    # Cotton candy orchard: an even slope down to the brook. Orchard.java cuts it into steps of two blocks, which is less than this machinery can draw: it thinks in cells of eight
    comb = func("orchard_steps", once(low(n, add(mul(1.4, g), -0.356))))
    rows = low(lay(0.0, comb, (-0.360, 63.5), (0.450, 90.5)),
               lay(0.0, g, (0.010, 57), (0.022, 59), (0.036, 63), (0.050, 66), (0.080, 150)))
    for where, form in ((orchard, rows), (cocoa, banks_of_mint), (pipes, chute), (drifts, basin), (railway, vale), (mesas, tables), (geysers, caldera)):
        own = mix(where, own, form)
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
    shelf = add(18.0, mul(railway, rise(g, 0.080, 0.100), fall(g, 0.150, 0.166), 42.0))                 # the shelves of the train pass are built upon, so they lie nearly level
    write("minecraft", "density_function/overworld/factor", once(mix(orchard, mix(low(add(cocoa, orchard, pipes, drifts, railway, mesas, geysers), 1.0), mix(
        low(add(terraces, fjord, archives), 1.0), mix(low(add(warm, gorge, crags), 1.0), mix(low(add(plains, meadow, birches, cathedral, organ, downs, bog, wax), 1.0), factor, 9.0), firm), 18.0), shelf), 6.5)))
    write("minecraft", "density_function/overworld/jaggedness", once(mul(jagged, sub(1.0, low(add(warm, gorge, crags, plains, tales, sweets), 1.0)))))

    # The Overworld itself: vanilla's dimension with our night sky (realm/client/AuroraSky.java)
    dimension = json.loads(z.read("data/minecraft/dimension_type/overworld.json"))
    dimension["attributes"]["neoforge:custom_skybox"] = "frostbound:aurora"
    with open(os.path.join(DATA, "minecraft", "dimension_type", "overworld.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(dimension, f, indent=2)
        f.write("\n")
    print("terrain written")


if __name__ == "__main__":
    main(sys.argv[1])
