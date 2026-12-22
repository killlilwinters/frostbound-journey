"""Hand-drawn 16 px silhouettes, cold steel ramps, and the UV sheet for the articulated vault."""
from random import Random
from PIL import Image, ImageDraw

INK, IRON, EDGE, FROST = "#121a2b", "#36455b", "#718da0", "#c4e8f1"
DEEP, AZURE, MINT, WHITE = "#154569", "#258fbc", "#5df5fa", "#f4ffff"
OAK, GRAIN, BRASS, GOLD = "#482c2a", "#98613d", "#e39737", "#ffeb90"


def tile(base, grain=10, size=(16,16)):
    im = Image.new("RGBA", size, base)
    rng = Random(17)
    for y in range(size[1]):
        for x in range(size[0]):
            offset = rng.randint(-grain, grain)
            im.putpixel((x,y), tuple(max(0,min(255,v+offset)) for v in im.getpixel((x,y))[:3])+(255,))
    return im


def tablet(glyph):
    im = Image.new("RGBA", (16,16))
    p = ImageDraw.Draw(im)
    p.polygon([(4,0),(11,0),(14,3),(14,13),(11,15),(3,15),(1,13),(1,3)], IRON, INK)
    p.line([(2,12),(2,3),(4,1),(11,1),(13,3)], FROST)
    p.rectangle((4,3,11,12), DEEP, EDGE)
    p.line((4,13,11,13), AZURE)
    for y, row in enumerate(glyph):
        for x, c in enumerate(row):
            if c == "#":
                p.point((5+x,4+y), WHITE if y < 3 else MINT)
    return im


def items():
    for key, glyph in {
        "hearth":["..#...","..##..",".###..","#.###.","##.###","#..#.#",".####.","######"],
        "pylons":["..##..","..##..","#.##.#","#.##.#","#.##.#","#.##.#","#....#","######"],
        "embers":["...###","..####","..###.",".###..","####..",".##.#.","##....","#....."],
        "nova":["..#...","#.#..#",".####.","######",".####.","#.#..#","..#...","......"],
    }.items():
        yield "tablet_"+key, tablet(glyph)
    for key in ("vault_key","glacial_aegis","hearthfire_blade","frost_piercing_crossbow","frost_raider_explorer_map"):
        im = Image.new("RGBA", (16,16))
        d = ImageDraw.Draw(im)
        if key == "vault_key":
            d.line((1,14,10,5), OAK, 4)
            d.line((1,13,10,4), GOLD, 2)
            for x in (2,5):
                d.line((x,14-x,x+2,16-x), BRASS, 2)
            for r, col in enumerate((INK, EDGE, WHITE, DEEP, MINT)):
                d.polygon([(11,r),(15-r,4),(11,8-r),(7+r,4)], col)
            d.rectangle((10,3,12,5), MINT)
            d.point((11,4), WHITE)
        elif key == "glacial_aegis":
            for i,c in enumerate((INK, FROST, IRON, DEEP)):
                d.polygon([(1+i,2+i),(7,i),(14-i,2+i),(13-i,10),(7,15-i),(2+i,10)],c)
            d.line((7,2,7,13), MINT, 2)
            d.line((3,4,12,10), AZURE, 2)
            d.line((3,10,12,4), AZURE, 2)
            d.polygon([(7,3),(11,7),(7,11),(4,7)], WHITE, MINT)
            d.line((7,6,7,8), AZURE)
            for x in (2,13):
                d.point((x,3), WHITE)
        elif key == "hearthfire_blade":
            d.line((1,14,6,9), INK, 4)
            d.line((1,14,6,9), GRAIN, 2)
            d.polygon([(4,9),(11,2),(15,0),(14,5),(7,12)], INK)
            d.polygon([(5,9),(12,2),(14,1),(13,5),(7,11)], "#ee4c23")
            d.line((5,9,13,1), GOLD)
            d.line((7,9,12,4), "#ff931a")
            d.line((2,7,8,13), INK, 4)
            d.line((2,7,8,13), BRASS, 2)
            d.rectangle((4,9,6,11), GOLD, "#e54a21")
            d.rectangle((0,13,2,15), GOLD, BRASS)
        elif key == "frost_piercing_crossbow":
            d.line([(1,6),(4,12),(10,15)], EDGE)
            d.line((1,14,13,2), INK, 4)
            d.line((1,14,13,2), GRAIN, 2)
            d.line((5,10,14,1), MINT)
            d.line([(1,7),(4,4),(8,4),(12,8),(12,12),(9,15)], INK, 4)
            d.line([(1,6),(4,3),(8,3),(13,8),(13,12),(10,15)], AZURE, 2)
            d.line([(1,5),(4,2),(8,2),(14,8),(14,12)], FROST)
            d.polygon([(10,1),(15,0),(14,5)], WHITE, MINT)
            d.rectangle((7,6,9,8), GOLD, BRASS)
        else:
            d.polygon([(0,3),(5,1),(10,3),(15,1),(15,12),(10,14),(5,12),(0,14)], GOLD, OAK)
            d.line([(1,7),(4,6),(6,7),(6,10),(10,11),(14,9)], AZURE, 2)
            for x in (5,10):
                d.line((x,3,x,12), BRASS)
            d.line((9,4,13,8), "#a42d37", 2)
            d.line((9,8,13,4), "#a42d37", 2)
        yield key, im


def chest():
    im = tile("#263448", 9, (128,64))
    d = ImageDraw.Draw(im)
    for y in (0,25):
        for k in (1,5,8,13,17,22):
            d.line((0,y+k,87,y+k), INK)
            d.line((0,y+k+1,87,y+k+1), IRON)
        for x in (18,39,62,81):
            d.polygon([(x,y+16),(x+3,y+19),(x,y+22),(x-3,y+19)], EDGE, INK)
    for y in (0,28):
        d.rectangle((90,y,127,y+25), EDGE)
        for x in (90,106,109,125):
            d.line((x,y,x,y+25), FROST)
            d.line((x+2,y,x+2,y+25), IRON)
        for x in (106,125):
            for v in (17,22):
                d.rectangle((x,y+v,x+2,y+v+2), MINT, AZURE)
                d.point((x+1,y+v+1), WHITE)
    d.rectangle((0,49,12,55), MINT)
    d.rectangle((3,52,5,54), WHITE, AZURE)
    d.rectangle((16,48,34,57), EDGE)
    d.rectangle((19,51,24,56), FROST, IRON)
    d.rectangle((21,52,22,53), INK)
    d.line((21,54,21,55), INK)
    d.rectangle((40,48,52,53), FROST, EDGE)
    return im


def fabrics():
    for key, base, shine, shade in [("steel",IRON,EDGE,INK),("wood",GRAIN,"#b67e53",OAK),
                                    ("ice",AZURE,MINT,DEEP),("silver",EDGE,FROST,IRON)]:
        im = tile(base)
        d = ImageDraw.Draw(im)
        for y in (0,8) if key == "wood" else (0,):
            d.line((0,y,15,y), shine)
            d.line((0,15-y,15,15-y), shade)
        for x,y in [(2,2),(2,13),(13,2),(13,13)]:
            d.rectangle((x-1,y-1,x+1,y+1), shade)
            d.point((x,y), shine)
        yield "raider_"+key, im
    im = tile("#6997c5", 12)
    d = ImageDraw.Draw(im)
    for x in (0,5,11):
        d.line((x,0,x-6,10), FROST)
    for path in [[(5,0),(7,4),(5,5),(9,9),(6,12),(8,15)],[(0,7),(3,8),(6,6)],[(8,10),(13,6),(15,7)]]:
        d.line([(x+1,y) for x,y in path], MINT)
        d.line(path, DEEP)
    yield "cracked_glacial_wall", im
    im = banner()
    yield "war_banner", im


SKULL = ["...########...", "..##########..", ".############.", ".############.", "##############", "##############", "##...####...##",
         "#.....##.....#", "#.....##.....#", "##...####...##", "######..######", ".####....####.", "..##########..", "...#.##.##.#..", "...#.##.##.#.."]


def banner():
    """Two blocks wide and three tall on a 64 px sheet: horned skull over bones that end in snowflakes, hem torn by the wind."""
    im = Image.new("RGBA", (64,64))
    d = ImageDraw.Draw(im)
    rng = Random(24)
    hem = [44,45,44,42,41,39,40,38,36,35,37,38,40,42,44,46,46,44,43,41,38,37,35,36,38,37,40,41,43,44,45,43]
    for x in range(32):
        for y in range(hem[x]):
            shade = 0.86 + 0.10 * ((x // 4) % 2) + rng.uniform(-0.05, 0.05)           # folds
            glow = max(0, y - hem[x] + 13) / 13                                        # frost creeping up from the hem
            base = [36 + 60 * glow, 70 + 122 * glow, 98 + 116 * glow]
            im.putpixel((x,y), tuple(int(min(255, v * shade)) for v in base) + (255,))
    for y in range(17):                                                                # horns of frost from the top corners
        for x in range(int(2 + y * 0.55), int(7 + y * 0.42)):
            c = (120, 212, 226, 255) if (x + y) % 5 else (178, 238, 244, 255)
            im.putpixel((x - 2, y), c)
            im.putpixel((33 - x, y), c)
    bones = [((5,28),(26,38)), ((26,28),(5,38))]
    for ink, width, shift in ((INK, 5, 0), ("#dff2f4", 3, 0)):
        for one, two in bones:
            d.line((one, two), ink, width)
        for x, y in (p for bone in bones for p in bone):
            for dx, dy in ((-3,0),(3,0),(0,-3),(0,3)):
                d.line((x, y, x + dx, y + dy), ink, width - 2 if width > 3 else 1)
    for j, row in enumerate(SKULL):
        for i, c in enumerate(row):
            x, y = 9 + i, 13 + j
            if c == "#":
                im.putpixel((x,y), (236,246,246,255) if j < 5 or i % 13 > 2 else (178,208,218,255))
            elif 0 < j < 13 and 0 < i < 13:
                im.putpixel((x,y), (18,26,43,255) if j < 10 else (40,58,84,255))
    for x in (12, 19):
        im.putpixel((x + 1, 21), (93,245,250,255))
    return im


def icicles(seed):
    """A cluster of icicles hanging from the top edge: glassy core, bright left rim, dark right rim, a drip of light at the tip."""
    rng = Random(seed)
    im = Image.new("RGBA", (16,16))
    for cx, length, half in rng.sample([(3,9,1.6),(7,15,2.4),(12,11,1.9),(10,6,1.2),(5,5,1.1)], 4):
        length -= rng.randrange(3)
        for y in range(length):
            w = half * (1 - y / length) ** 0.75
            for x in range(16):
                d = x - cx
                if abs(d) <= w + 0.2:
                    c = "#eafcff" if d <= -w + 0.7 else "#6fb4dc" if d >= w - 0.5 else "#a9dcf2" if (y + x) % 5 else "#cdf1fb"
                    im.putpixel((x,y), tuple(int(c[i:i+2],16) for i in (1,3,5)) + (255,))
        im.putpixel((cx, length - 1), (244,255,255,255))
    for x in range(16):
        if rng.random() < 0.8:
            im.putpixel((x,0), (222,246,255,255))
    return im


def boxes():
    return {
        "ice_ballista":[("wood",1,0,1,15,3,15),("steel",5,3,5,11,10,11),("wood",6,9,-3,10,13,20),
                        ("steel",-3,9,1,19,12,4),("silver",-6,9,3,-2,12,7),("silver",18,9,3,22,12,7),
                        ("ice",7,13,-6,9,15,15),("ice",6,12,-7,10,16,-4),("wood",6,6,14,10,10,17)],
        "weapon_rack":[("wood",0,0,4,16,3,12),("wood",1,3,8,3,15,11),("wood",13,3,8,15,15,11),
                       ("wood",0,9,7,16,12,10)] + [b for x in (4,8,12) for b in
                       [("silver",x-1,2,4,x+1,11,6),("steel",x-2,10,3,x+2,12,7),("wood",x-1,12,4,x+1,16,6)]],
        "war_banner":[("wood",-9,29,12,25,32,15),("war_banner",-8,-16,13.6,24,30,13.9)],
        "mine_icicle":[],
        "ice_dart_trap":[("steel",0,0,0,16,16,16),("silver",4,4,-1,12,12,0),("ice",6,6,-2,10,10,-1)],
        "frost_spike_trap":[("steel",0,0,0,16,16,16),("silver",2,15,3,14,16,13)],
        "vault_key_pedestal":[("steel",1,0,1,15,3,15),("ice",4,3,4,12,5,12),("silver",7,5,7,9,13,9),
                              ("silver",8,6,7,12,8,9),("ice",5,11,6,11,16,10)],
        "cracked_glacial_wall":[("cracked_glacial_wall",0,0,0,16,16,16)],
        "outpost_vault_chest":[], "squall_emitter":[], "outpost_sentry":[],
    }


def paint(root, blocks, weapons, tablets, write):
    def save(folder, name, im):
        path = root / f"textures/{folder}/{name}.png"
        path.parent.mkdir(exist_ok=True, parents=True)
        im.save(path)
    def ref(path):
        return {"type":"minecraft:model", "model":"frostbound:"+path}

    for name, im in items():
        save("item",name,im)
        parent = "minecraft:item/handheld" if name in (weapons[0], weapons[2]) else "minecraft:item/generated"
        model = dict(parent=parent, textures=dict(layer0="frostbound:item/"+name))
        write(root / f"models/item/{name}.json", model)
        obj = ref("item/"+name)
        if name == "glacial_aegis":
            display = {f"firstperson_{side}hand":dict(rotation=[0,0,0], translation=[-6,4,1], scale=[1.25]*3)
                       for side in ("left","right")}
            write(root / f"models/item/{name}_blocking.json", dict(model, display=display))
            obj = dict(type="minecraft:condition", property="minecraft:using_item",
                       on_true=ref("item/"+name+"_blocking"), on_false=obj)
        write(root / f"items/{name}.json",dict(model=obj))
    save("entity","glacial_war_chest",chest())
    fort = Image.new("RGBA",(16,16))
    d = ImageDraw.Draw(fort)
    d.rectangle((1,7,14,14), IRON, INK)
    for x in (1,10):
        d.rectangle((x,4,x+4,13), EDGE, INK)
        d.polygon([(x-1,4),(x+2,0),(x+5,4)], MINT, INK)
        d.line((x+2,6,x+2,8), DEEP)
    d.rectangle((6,10,9,14), INK)
    d.line((6,8,9,8), FROST)
    save("map/decorations","frost_raider_outpost",fort)
    for name, im in fabrics():
        save("block", name, im)
    for i, seed in enumerate((4, 11, 23)):
        save("block", f"icicle_{i}", icicles(seed))
        write(root / f"models/block/icicle_{i}.json", dict(parent="minecraft:block/cross", textures=dict(cross=f"frostbound:block/icicle_{i}")))
    write(root / "blockstates/mine_icicle.json", dict(variants={"": [dict(model=f"frostbound:block/icicle_{i}") for i in range(3)]}))
    shapes = boxes()
    assert set(shapes) == set(blocks)
    for name, shape in shapes.items():
        if name == "mine_icicle":
            continue
        fixture = name in ("ice_ballista","war_banner","weapon_rack","ice_dart_trap","frost_spike_trap","vault_key_pedestal")
        variants = {}
        for active in range(2 if name == "frost_spike_trap" else 1):
            path = name + ("_extended" if active else "")
            elements = []
            textures = dict(particle="frostbound:block/raider_steel")
            spikes = [("ice",x,16,z,x+2,27,z+2) for x in (3,7,11) for z in (4,10)] if active else []
            for material,x,y,z,u,v,w in shape + spikes:
                tex = material if material in ("war_banner","cracked_glacial_wall") else "raider_"+material
                textures[material] = "frostbound:block/"+tex
                faces = {side:dict(texture="#"+material, uv=[0,0,16,16]) for side in ("up","down","east","west","north","south")}
                if material == "war_banner":
                    faces = {side:dict(texture="#war_banner", uv=[0,0,8,11.5]) for side in ("north","south")}
                elements.append({"from":[x,y,z],"to":[u,v,w],"faces":faces})
            model = dict(parent="minecraft:block/block", textures=textures, elements=elements)
            if name == "war_banner":
                model["display"] = dict(gui=dict(rotation=[0,0,0], translation=[0,0.5,0], scale=[0.32]*3),
                                        fixed=dict(rotation=[0,180,0], translation=[0,0,0], scale=[0.4]*3))
            write(root / f"models/block/{path}.json",model)
            if fixture:
                for i, direction in enumerate(("north","east","south","west")):
                    for phase in range(4):
                        if (name=="frost_spike_trap" and phase==1) == bool(active):
                            variants[f"facing={direction},phase={phase}"] = dict(model="frostbound:block/"+path, y=i*90)
            else:
                variants[""] = dict(model="frostbound:block/"+path)
        write(root / f"blockstates/{name}.json",dict(variants=variants))
        if (fixture and name != "vault_key_pedestal") or name == "cracked_glacial_wall":
            write(root / f"items/{name}.json",dict(model=ref("block/"+name)))
