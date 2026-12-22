"""Run with Python -I, then run tools/assets/gen_assets.py to merge tag and language fragments."""
from pathlib import Path
import json
import math
import random
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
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
data("dimension/santas_realm", dict(type=dimension, generator=dict(type=NS+"cloud_realm", biome=dimension)))
attrs = {"minecraft:visual/"+k: v for k, v in dict(sky_color="#142449", fog_color="#1b2746",
         ambient_light_color="#252746", sky_light_color="#cedbff", sky_light_factor=.6, sun_angle=184,
         moon_angle=38, star_angle=25, star_brightness=.96).items()}
attrs.update({"neoforge:custom_skybox": NS+"aurora", "minecraft:gameplay/sky_light_level": 14,
              "minecraft:gameplay/can_start_raid": False})
data("dimension_type/santas_realm", dict(has_fixed_time=True, ambient_light=.20, has_skylight=True, has_ceiling=False,
     has_ender_dragon_fight=False, coordinate_scale=1, min_y=0, height=256, logical_height=256,
     infiniburn="#minecraft:infiniburn_overworld", monster_spawn_light_level=0, monster_spawn_block_light_limit=0,
     timelines=[], attributes=attrs))
particles = [dict(particle=dict(type=name), probability=p) for name, p in [(NS+"drifting_snow", .008)]]
data("worldgen/biome/santas_realm", dict(has_precipitation=False, temperature=.15, downfall=0, features=[], carvers=[],
     effects=dict(water_color="#739ada"), attributes={"minecraft:visual/ambient_particles": dict(modifier="append", argument=particles),
     "minecraft:gameplay/natural_mob_spawns": dict(modifier="overlay", argument=dict(spawn_costs={}, spawns_by_category={
         k: [] for k in "ambient axolotls creature misc monster underground_water_creature water_ambient water_creature".split()}))}))

for test in ("north_star_portal", "realm_islands", "citadel_ways", "cloud_routes", "cloud_updraft"):
    data("test_instance/"+test, dict(type="minecraft:function", function=NS+test, environment="minecraft:default",
         structure="minecraft:empty", max_ticks=80, setup_ticks=1, required=True))

ingot = NS+"aurora_star_ingot"
for name, ingredients, count in [
        ("north_star_igniter", ["minecraft:flint_and_steel", ingot] + ["minecraft:glowstone_dust"]*2, 1),
        ("festive_garland", ["minecraft:spruce_leaves", "minecraft:sweet_berries", "minecraft:glowstone_dust"], 4),
        ("elf_gift_crate", ["minecraft:barrel", NS+"cloud_wool", NS+"peppermint_crystals", NS+"clockwork_brass"], 1)]:
    data("recipe/"+name, dict(type="minecraft:crafting_shapeless", category="misc", ingredients=ingredients,
                               result=dict(id=NS+name, count=count)))
data("recipe/north_star_compass", dict(type="minecraft:crafting_shaped", category="equipment", pattern=[" I ", "ICI", " I "],
     key={"I": ingot, "C": "minecraft:compass"}, result=dict(id=NS+"north_star_compass")))
data("advancement/recipes/north_star_igniter", dict(parent="minecraft:recipes/root",
     criteria=dict(first_ingot=dict(trigger="minecraft:inventory_changed", conditions=dict(items=[dict(items=ingot)]))),
     rewards=dict(recipes=[NS+"north_star_igniter", NS+"north_star_compass"])))

materials = ["cloud_wool", "peppermint_crystals", "clockwork_brass", "aurora_dust"]
blocks = ["aurora_portal", "festive_garland", "elf_gift_crate", "frost_tuft"]
lang = {"biome.frostbound.santas_realm": "Santa's Cloud Realm", "dimension.frostbound.santas_realm": "Santa's Cloud Realm"}
for name in materials + blocks + ["north_star_igniter", "north_star_compass"]:
    lang[("block" if name in blocks else "item")+".frostbound."+name] = name.replace("_", " ").title()
lang["block.frostbound.aurora_portal"] = "North Star Portal"
write(ROOT / "tools/assets/lang/realm.json", lang)
write(ROOT / "tools/assets/tags/realm.json", {"frostbound:portal_corners": ["minecraft:carved_pumpkin", "minecraft:jack_o_lantern"]
      + [NS+c+"_ornament_glass" for c in ("blue", "gold", "red", "green")]})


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


ink, gold, pearl, teal = "#352945", "#f5b64e", "#ffedab", "#68ffe7"
im, d = canvas()
for w, c in [(5, ink), (3, "#735aa2"), (1, teal)]:
    d.line((3, 13, 10, 6), c, w)
    d.line((3, 13, 2, 8, 5, 5), c, w)
d.polygon([(6, 6), (11, 4), (12, 0), (13, 4), (15, 5), (12, 7), (10, 11), (9, 7)], gold)
spark(d, 11, 5)
spark(d, 4, 11, teal)
make_item("north_star_igniter", im)
im, d = canvas()
for x, y, r in [(5, 9, 4), (8, 6, 5), (11, 9, 4), (8, 11, 4)]:
    for offset, color in [(0, "#5275a7"), (1, "#a4d5f2"), (2, "#f2ffff")]:
        d.ellipse((x-r+offset, y-r+offset, x+r-offset, y+r-offset), color)
spark(d, 5, 6, teal)
make_item("cloud_wool", im)
im, d = canvas()
for x, y, h in [(5, 10, 6), (11, 11, 6), (8, 14, 10)]:
    d.polygon([(x-3,y), (x-3,y-h), (x,y-h-3), (x+2,y-h), (x+2,y), (x,y+1)], "#8e284c")
    d.rectangle((x-2,y-h,x+1,y-1), "#ef4258")
    for k in range(y-h+1, y, 4):
        d.line((x-2,k+1,x+1,k-1), "#ffe9e9", 2)
    d.line((x-2,y-h,x,y-h-2), "white")
make_item("peppermint_crystals", im)
im, d = canvas()
for x, y in [(2,6), (6,1), (11,6), (6,11), (3,3), (10,3), (3,10), (10,10)]:
    d.rectangle((x-1,y-1,x+3,y+3), "#803c29")
    d.rectangle((x,y,x+2,y+2), gold)
d.ellipse((2,2,13,13), "#ad5928", ink)
d.ellipse((3,3,12,12), gold, pearl)
d.ellipse((5,5,10,10), ink, "#b06131")
d.ellipse((6,6,9,9), (0,0,0,0))
make_item("clockwork_brass", im)
im, d = canvas()
for x,y,c in [(4,6,teal), (11,3,pearl), (12,9,"#bb91ff"), (8,7,pearl)]:
    spark(d,x,y,c)
for y in range(10,15):
    for x in range(13-y,3+y):
        d.point((x,y), ["#67469d","#9777ef","#50d6c7",teal][(x*7+y*3)%4])
make_item("aurora_dust", im)

entries = []
for n in range(32):
    im, d = canvas()
    for j,c in enumerate([ink, "#a76437", pearl, "#215573", "#14304e"]):
        d.ellipse((j,j,15-j,15-j), c)
    for x,y in [(1,7),(7,1),(13,7),(7,13)]:
        d.rectangle((x,y,x+1,y+1), gold)
    a = math.tau*n/32
    for sign,c in [(-1, "#af88ff"), (1, teal)]:
        # CompassAngle returns zero turns when the target is straight ahead.
        dx,dy = math.sin(a)*sign, -math.cos(a)*sign
        d.polygon([(round(7.5+dx*k+dy*w),round(7.5+dy*k-dx*w)) for k,w in [(6,0),(0,1.8),(-1,0),(0,-1.8)]], c)
    d.rectangle((7,7,8,8), pearl)
    entries.append(dict(threshold=max(0,n-.5), model=item_model("north_star_compass_%02d"%n,im)))
entries.append(dict(threshold=31.5, model=entries[0]["model"]))
art("items/north_star_compass", dict(model=dict(type="minecraft:range_dispatch", property="minecraft:compass",
    target="lodestone", scale=32, entries=entries)))


def plane(name, z0, z1):
    faces = {f: dict(uv=[0,0,16,16], texture="#sheet") for f in ("north","south")}
    return dict(ambientocclusion=False, textures=dict(sheet=NS+"block/"+name, particle="#sheet"),
                elements=[{"from":[0,0,z0], "to":[16,16,z1], "shade":False, "faces":faces}])


rng = random.Random(731)
im,d = canvas()
for x in range(16):
    y = round(2+4*math.sin(math.pi*x/15))
    d.line((x,y,x,y+4), "#123b32")
    d.line((x,y+1,x,y+2), rng.choice(["#217452", "#389756", "#58ad67"]))
    if x%2 == 0:
        d.point((x,y), "#ceffef")
for x,y,c in [(3,8,"#da2f48"),(8,10,gold),(13,8,"#d93252")]:
    d.ellipse((x-2,y-1,x+2,y+3), c, ink)
    d.point((x-1,y), "white")
    d.point((x,y-2), pearl)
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
im,d = canvas()
for x in range(16):
    for y in range(16):
        d.point((x,y), "#7b302c" if y%5==0 else rng.choice(["#ba4340","#cb5640","#b53b38"]))
d.rectangle((0,0,15,15), outline=ink)
for x in (1,12):
    d.rectangle((x,0,x+2,15), "#18504d")
    d.line((x+1,0,x+1,15), "#37a27c")
    for y in (1,14):
        d.point((x+1,y), pearl)
d.rectangle((0,5,15,7), "#874321")
d.line((0,5,15,5), gold)
d.polygon([(7,3),(9,6),(12,7),(9,8),(8,12),(6,8),(4,7),(6,6)], gold)
spark(d,7,7)
texture("block/elf_gift_crate", im)
art("models/block/elf_gift_crate", dict(parent="minecraft:block/cube_all", textures=dict(all=NS+"block/elf_gift_crate")))
art("items/elf_gift_crate", dict(model=dict(type="minecraft:model", model=NS+"block/elf_gift_crate")))
for name in ("elf_gift_crate","frost_tuft"):
    art("blockstates/"+name, dict(variants={"": dict(model=NS+"block/"+name)}))

# Curtains of light sway past each other. Every wave fits the tile a whole number of times, so neighbours flow
# together, and every wave turns a whole number of times in 32 frames, so the last frame runs into the first.
def ramp(f, stops):
    for (a, ca), (b, cb) in zip(stops, stops[1:]):
        if f <= b:
            k = max(0, (f - a) / (b - a))
            return tuple(int(p + (q - p) * k) for p, q in zip(ca, cb))
    return stops[-1][1]
AURORA = [(.05,(44,30,92,170)), (.28,(66,52,128,185)), (.48,(52,104,140,195)), (.66,(70,160,142,205)), (.84,(138,206,170,215)), (1,(214,236,220,230))]
sheet = Image.new("RGBA",(16,512))
for i in range(32):
    im,d = canvas()
    t = math.tau*i/32
    for x in range(16):
        for y in range(16):
            u,v = x*math.tau/16, y*math.tau/16
            sway = 1.1*math.sin(v+t) + .5*math.sin(2*v-t+1.3)
            f = .48 + .25*math.sin(u+sway) + .13*math.sin(2*u-sway*.8+v+t+.7) + .08*math.sin(u-2*v-t+2.1)
            d.point((x,y), ramp(max(0, min(1, f+rng.uniform(-.05,.05))), AURORA))
    if i%8 < 5:
        k = i//8
        for (sx,sy) in [((3,12),(11,4),(13,13),(6,6))[k]]:
            d.point((sx,sy), (222,240,226,235))
    sheet.paste(im,(0,i*16))
texture("block/aurora_portal",sheet)
write(ART/"textures/block/aurora_portal.png.mcmeta",dict(animation=dict(frametime=2, interpolate=True)))
art("models/block/aurora_portal", plane("aurora_portal",6,10))
art("blockstates/aurora_portal", dict(variants={"axis="+axis:dict(model=NS+"block/aurora_portal",y=i*90)
    for i,axis in enumerate("xz")}))
