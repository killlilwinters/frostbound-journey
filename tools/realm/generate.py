"""Run with Python -I, then run tools/assets/gen_assets.py to merge tag and language fragments."""
from pathlib import Path
import json
import math
import random
import sys
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools/textures"))
import compasses  # noqa: E402

DATA = ROOT / "src/main/resources/data/frostbound"
ART = ROOT / "src/main/resources/assets/frostbound"
NS = "frostbound:"


def write(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2) + "\n", encoding="utf8", newline="\n")


def data(path, obj):
    write(DATA / (path + ".json"), obj)


def art(path, obj):
    write(ART / (path + ".json"), obj)


def texture(name, image):
    path = ART / "textures" / (name + ".png")
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path)


def item_model(name, image):
    texture("item/" + name, image)
    art("models/item/" + name, dict(parent="minecraft:item/generated", textures=dict(layer0=NS+"item/"+name)))
    return dict(type="minecraft:model", model=NS+"item/"+name)


dimension = NS + "santas_realm"
data("dimension/santas_realm", dict(type=dimension, generator=dict(type=NS+"cloud_realm", biome=dimension, reefs=NS+"spun_sugar_cloud_reefs")))
attrs = {"minecraft:visual/"+k: v for k, v in dict(sky_color="#142449", fog_color="#1b2746",
         ambient_light_color="#252746", sky_light_color="#cedbff", sky_light_factor=.6, sun_angle=184,
         moon_angle=38, star_angle=25, star_brightness=.96).items()}
attrs.update({"neoforge:custom_skybox": NS+"aurora", "minecraft:gameplay/sky_light_level": 14,
              "minecraft:gameplay/can_start_raid": False})
data("dimension_type/santas_realm", dict(has_fixed_time=True, ambient_light=.20, has_skylight=True, has_ceiling=False,
     has_ender_dragon_fight=False, coordinate_scale=1, min_y=0, height=256, logical_height=256,
     infiniburn="#minecraft:infiniburn_overworld", monster_spawn_light_level=0, monster_spawn_block_light_limit=0,
     timelines=[], attributes=attrs))

def biome(name, dust, **looks):
    particles = [dict(particle=dict(type=NS+kind), probability=p) for kind, p in dust]
    data("worldgen/biome/"+name, dict(has_precipitation=False, temperature=.15, downfall=0, features=[], carvers=[],
         effects=dict(water_color="#739ada"), attributes={"minecraft:visual/ambient_particles": dict(modifier="append", argument=particles),
         "minecraft:gameplay/natural_mob_spawns": dict(modifier="overlay", argument=dict(spawn_costs={}, spawns_by_category={
             k: [] for k in "ambient axolotls creature misc monster underground_water_creature water_ambient water_creature".split()})),
         **{"minecraft:visual/"+k: v for k, v in looks.items()}}))


biome("santas_realm", [("drifting_snow", .008)])
# Spun sugar hangs in the air here, and the sky has a little of its colour.
biome("spun_sugar_cloud_reefs", [("sugar_dust", .0016), ("heaven_dust", .0008), ("drifting_snow", .003)], sky_color="#1d2250", fog_color="#2a2850")

for test in ("north_star_portal", "realm_islands", "citadel_ways", "cloud_routes", "cloud_updraft", "cloud_reefs"):
    data("test_instance/"+test, dict(type="minecraft:function", function=NS+test, environment="minecraft:default",
         structure="minecraft:empty", max_ticks=80, setup_ticks=1, required=True))

ingot = NS+"aurora_star_ingot"
for name, ingredients, count in [
        ("festive_garland", ["minecraft:spruce_leaves", "minecraft:sweet_berries", "minecraft:glowstone_dust"], 4),
        ("elf_gift_crate", ["minecraft:barrel", NS+"cloud_wool", NS+"peppermint_crystals", NS+"clockwork_brass"], 1)]:
    data("recipe/"+name, dict(type="minecraft:crafting_shapeless", category="misc", ingredients=ingredients,
                               result=dict(id=NS+name, count=count)))
data("recipe/north_star_compass", dict(type="minecraft:crafting_shaped", category="equipment", pattern=[" I ", "ICI", " I "],
     key={"I": ingot, "C": "minecraft:compass"}, result=dict(id=NS+"north_star_compass")))
data("advancement/recipes/north_star_compass", dict(parent="minecraft:recipes/root",
     criteria=dict(first_ingot=dict(trigger="minecraft:inventory_changed", conditions=dict(items=[dict(items=ingot)]))),
     rewards=dict(recipes=[NS+"north_star_compass"])))

materials = ["cloud_wool", "peppermint_crystals", "clockwork_brass", "aurora_dust"]
blocks = ["aurora_portal", "festive_garland", "elf_gift_crate", "frost_tuft"]
lang = {"biome.frostbound.santas_realm": "Santa's Cloud Realm", "biome.frostbound.spun_sugar_cloud_reefs": "Spun-Sugar Cloud Reefs", "dimension.frostbound.santas_realm": "Santa's Cloud Realm"}
for name in materials + blocks + ["north_star_compass"]:
    lang[("block" if name in blocks else "item")+".frostbound."+name] = name.replace("_", " ").title()
lang["block.frostbound.aurora_portal"] = "North Star Portal"
write(ROOT / "tools/assets/lang/realm.json", lang)
write(ROOT / "tools/assets/tags/realm.json", {"frostbound:portal_corners": ["minecraft:carved_pumpkin", "minecraft:jack_o_lantern"]
      + [NS+c+"_ornament_glass" for c in ("red", "orange", "gold", "green", "light_blue", "blue", "purple", "pink", "white")]})


def loot(name, entries, rolls, kind="chest"):
    data("loot_table/"+name, dict(type="minecraft:"+kind, pools=[dict(rolls=rolls, entries=[
        dict(type="minecraft:item", name=id, weight=weight, modifier=dict(type="minecraft:set_count",
             count=dict(type="minecraft:uniform", min=1, max=n))) for id, weight, n in entries])]))


drops = [(NS+id, w, 1) for id, w in zip(materials, [8, 5, 2, 3])]
loot("blocks/elf_gift_crate", drops, 4, "block")
loot("blocks/frost_tuft", drops + [(NS+"frost_tuft", 4, 1)], 1, "block")
loot("blocks/festive_garland", [(NS+"festive_garland", 1, 1)], 1, "block")
loot("chests/elf_cottage", drops + [(NS+"elf_gift_crate", 6, 2), ("minecraft:cookie", 7, 6), ("minecraft:honey_bottle", 4, 2)], 5)
loot("chests/citadel_supplies", [("minecraft:arrow", 9, 24), ("minecraft:golden_carrot", 8, 5), ("minecraft:golden_apple", 3, 2),
      ("minecraft:cooked_beef", 6, 8), (NS+"elf_gift_crate", 4, 1), (NS+"clockwork_brass", 3, 4)], 6)

# Tiny silhouettes. Multiple outline widths keep the gilded rims legible at inventory scale.
def canvas():
    image = Image.new("RGBA", (16, 16))
    return image, ImageDraw.Draw(image)


def spark(draw, x, y, color="#fff7bc"):
    draw.line((x-1, y, x+1, y), color)
    draw.line((x, y-1, x, y+1), color)
    draw.point((x, y), "white")


def make_item(name, image):
    art("items/"+name, dict(model=item_model(name, image)))


def relief(d, mask, ramp, seed=0):
    """Shades a shape as vanilla draws its items: a dark rim of its own colour, darkest below and right, light along the upper left."""
    rng, inside = random.Random(seed), set(mask)
    rim = {p: 0 if {(p[0]+1, p[1]), (p[0], p[1]+1)} - inside else 1 for p in inside
           if {(p[0]+1, p[1]), (p[0], p[1]+1), (p[0]-1, p[1]), (p[0], p[1]-1)} - inside}
    for x, y in sorted(inside):
        tone = rim.get((x, y))
        if tone is None:
            lit, shaded = rim.keys() & {(x-1, y), (x, y-1)}, rim.keys() & {(x+1, y), (x, y+1)}
            tone = 5 if lit and not shaded else 2 if shaded and not lit else rng.choice((3, 3, 4))
        d.point((x, y), ramp[tone] if isinstance(ramp, list) else ramp(x, y)[tone])


BRASS = ["#4f3516", "#6f4d20", "#97702f", "#b98f42", "#caa254", "#ecd08a"]
STEEL = ["#2b3138", "#434c56", "#66727e", "#8794a0", "#99a6b1", "#c9d3da"]

im, d = canvas()
relief(d, {(x, y) for x in range(16) for y in range(16) if any(math.hypot(x-a, y-b) < r for a, b, r in ((4.5, 9.5, 3.6), (6, 6, 3.4), (10.5, 5.5, 3.2), (11.5, 9.5, 3.5), (8, 11, 3.6)))},
       ["#8ba0b5", "#a9bccd", "#c4d3df", "#dde7ee", "#e8eff4", "#fbfdfe"], 3)
make_item("cloud_wool", im)
RED, WHITE = ["#5f1a1e", "#7c2325", "#96302e", "#ad3f39", "#ba4c44", "#d0776a"], ["#8d8279", "#a99e94", "#c5bbb0", "#dbd3c9", "#e4ddd4", "#f7f3ec"]


def pile(rows, ramp):
    """A small heap. The figures are its light, 0 to 5; `ramp` says what lies at that place."""
    image, draw = canvas()
    for y, row in enumerate(rows):
        for x, tone in enumerate(row):
            if tone != ".":
                draw.point((x, y), ramp(x, y)[int(tone)])
    return image


def candy(x, y):
    """Three pieces of candy cane, each with stripes that run its own way."""
    return RED if (y+x//2 if x < 5 else y-x//2+9 if x < 11 else y+x//2+1) % 5 < 2 else WHITE


make_item("peppermint_crystals", pile([
    "", "",
    ".......11.......",
    "......1520......",
    ".....155320.....",
    "..11.154320.11..",
    ".15201543201520.",
    "1543215432154320",
    "1543215432155320",
    "1543215432154320",
    "1432015432154320",
    ".132015432014320",
    ".12200143200320.",
    "..000.0220.0000.",
    ".......00......."], candy))
im, d = canvas()
gear = {(x, y) for x in range(16) for y in range(16)
        if 2 < math.hypot(x-7.5, y-7.5) < (7.9 if math.cos(8*math.atan2(y-7.5, x-7.5)) > .1 else 6)}
relief(d, gear, BRASS, 5)
make_item("clockwork_brass", im)
TEAL, LILAC = ["#2d5a5c", "#3b7a78", "#549c93", "#79bfae", "#9ad6c4", "#d2f3e6"], ["#3d3560", "#544a80", "#6f649e", "#8c82b8", "#a79dd0", "#d5cfee"]


def northern_light(x, y):
    """Teal, with violet that gathered in a few places."""
    return LILAC if any(math.hypot(x-a, y-b) < r for a, b, r in ((10.5, 8, 2.4), (4, 11.5, 2.2), (6.5, 5, 1.1))) or x > 10 and y > 11 else TEAL


make_item("aurora_dust", pile([
    "", "", "",
    ".......11.......",
    "......1531......",
    ".....154320.....",
    "....15534210....",
    "...1454353210...",
    "..154435543210..",
    ".1534453324210..",
    ".14354234431320.",
    ".03443325432210.",
    "..013233221210..",
    "...0012121100...",
    ".....000000....."], northern_light))

entries = []
for n in range(compasses.FRAMES):
    # CompassAngle returns zero turns when the target is straight ahead.
    entries.append(dict(threshold=max(0,n-.5), model=item_model("north_star_compass_%02d"%n, compasses.north_star(n))))
entries.append(dict(threshold=31.5, model=entries[0]["model"]))
art("items/north_star_compass", dict(model=dict(type="minecraft:range_dispatch", property="minecraft:compass",
    target="lodestone", scale=32, entries=entries)))


def plane(name, z0, z1):
    faces = {f: dict(uv=[0,0,16,16], texture="#sheet") for f in ("north","south")}
    return dict(ambientocclusion=False, textures=dict(sheet=NS+"block/"+name, particle="#sheet"),
                elements=[{"from":[0,0,z0], "to":[16,16,z1], "faces":faces}])


# A rope of spruce twigs: loose needles at its edges, dark underneath, three small baubles hung in it.
rng = random.Random(731)
im,d = canvas()
needles = ["#24402b", "#2f5236", "#3b6341", "#4a7450"]
for x in range(16):
    y = round(2+4*math.sin(math.pi*x/15))
    for k in range(-1, 6):
        if k in (-1, 5) and rng.random() < .5:
            continue
        d.point((x,y+k), needles[min(3, max(0, 3-(k+1)//2 + rng.choice((-1,0,0,1))))])
for x,y,dark,mid,light in [(3,8,"#7a2220","#9e2f2a","#bf5a4c"),(8,10,"#97712c","#bf9640","#dcbd70"),(12,8,"#7a2220","#9e2f2a","#bf5a4c")]:
    d.rectangle((x-1,y,x+1,y+2), mid)
    d.line((x-1,y+2,x+1,y+2), dark)
    d.point((x+1,y+1), dark)
    d.point((x-1,y), light)
    d.point((x,y-1), "#8d8a80")
texture("block/festive_garland", im)
art("models/block/festive_garland", plane("festive_garland", 14, 15))
art("blockstates/festive_garland", dict(variants={"facing="+face:dict(model=NS+"block/festive_garland", y=i*90)
    for i,face in enumerate(["north","east","south","west"])}))
art("items/festive_garland", dict(model=item_model("festive_garland",im)))
im,d = canvas()
for i in range(13):
    x = rng.randrange(2,14)
    j = max(0,min(15,x+(x-8)//2))
    h = rng.randrange(5,14)
    d.line((x,15,j,h), rng.choice(["#438394","#6ebac3","#95d4ed"]))
    d.point((j,h), "#eaffff")
spark(d,9,6)
texture("block/frost_tuft",im)
art("models/block/frost_tuft", dict(parent="minecraft:block/cross", textures=dict(cross=NS+"block/frost_tuft")))
art("items/frost_tuft", dict(model=item_model("frost_tuft",im)))
# A spruce crate wrapped in red felt, held by a brass band with a plain round clasp.
im,d = canvas()
for x in range(16):
    for y in range(16):
        d.point((x,y), "#6e2422" if y%4==3 and rng.random()<.7 else rng.choice(["#852a28","#8f302c","#97352f"]))
for k in range(16):
    for x,y in ((k,0),(k,15),(0,k),(15,k),(1,k),(14,k)):
        d.point((x,y), rng.choice(["#5a4127","#664a2d","#6f5232"]))
for x in range(16):
    d.point((x,6), "#caa254"); d.point((x,7), rng.choice(["#a87e38","#b08640"])); d.point((x,8), "#7d5a26")
for x,y in ((x,y) for x in range(6,10) for y in range(5,10) if (x,y) not in ((6,5),(9,5),(6,9),(9,9))):
    d.point((x,y), BRASS[5 if y==5 or x==6 else 1 if y==9 or x==9 else 3])
texture("block/elf_gift_crate", im)
art("models/block/elf_gift_crate", dict(parent="minecraft:block/cube_all", textures=dict(all=NS+"block/elf_gift_crate")))
art("items/elf_gift_crate", dict(model=dict(type="minecraft:model", model=NS+"block/elf_gift_crate")))
for name in ("elf_gift_crate","frost_tuft"):
    art("blockstates/"+name, dict(variants={"": dict(model=NS+"block/"+name)}))

# The user's favourite: spirals like the Nether's own portal, in the colours of the aurora. Leave it as it is.
# Concentric currents rotate into one another. Frame 32 wraps to frame zero.
sheet = Image.new("RGBA",(16,512))
for i in range(32):
    im,d = canvas()
    t = math.tau*i/32
    for x in range(16):
        for y in range(16):
            u,v = x-7.5, y-7.5
            r,a = math.hypot(u,v), math.atan2(v,u)
            wave = math.sin(3*a + r*.98 - t)
            band = math.sin(2*a - r*1.35 + 2*t)
            glow = (wave+1)*.5
            d.point((x,y),(int(110-72*glow), int(51+174*glow), int(195+32*band), int(157+46*band)))
            if wave>.93 and band>.25:
                d.point((x,y), "#c5fff7")
    for k in range(3):
        a = t+k*math.tau/3
        spark(d,round(7.5+5*math.cos(a)),round(7.5+5*math.sin(a)), "#acfbe9")
    sheet.paste(im,(0,i*16))
texture("block/aurora_portal",sheet)
write(ART/"textures/block/aurora_portal.png.mcmeta",dict(animation=dict(frametime=2, interpolate=True)))
art("models/block/aurora_portal", plane("aurora_portal",6,10))
art("blockstates/aurora_portal", dict(variants={"axis="+axis:dict(model=NS+"block/aurora_portal",y=i*90)
    for i,axis in enumerate("xz")}))
