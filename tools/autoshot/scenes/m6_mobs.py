"""Milestone 6 creatures, posed in the fortress and the bastion of the frostbound_m2 save (found with tools/dev/region.py).

Writes tools/autoshot/current.txt for `runAutoshot -Pworld=frostbound_m2`. Parts: blazes lineup hud bastion views tunnel (default: all)
"""
import math
import os
import sys

PARTS = sys.argv[1:] or ["blazes", "lineup", "hud", "bastion", "views", "tunnel"]
IN = "execute in minecraft:the_nether run "
lines = ["cmd gamemode spectator @a", "cmd effect clear @a", "cmd gamerule spawn_mobs false", "cmd gamerule mob_drops false",
         "cmd gamerule mob_griefing false", "cmd difficulty normal", "hud off"]


def cmd(text):
    lines.append(f"cmd {IN}{text}")


def mob(kind, x, y, z, yaw=0, extra="", ai=False):
    tags = [f"Rotation:[{yaw}f,0f]", "PersistenceRequired:1b", "Silent:1b", 'Tags:["posed"]'] + ([] if ai else ["NoAI:1b"]) + ([extra] if extra else [])
    cmd(f"summon frostbound:{kind} {x} {y} {z} {{{','.join(tags)}}}")


def hold(item, more=""):
    return f'equipment:{{mainhand:{{id:"minecraft:{item}"}}{more}}}'


def look(cam, at):
    dx, dy, dz = (b - a for a, b in zip(cam, at))
    return f"{math.degrees(math.atan2(-dx, dz)):.1f} {-math.degrees(math.atan2(dy, math.hypot(dx, dz))):.1f}"


def shot(name, cam, at, wait=30):
    cmd(f"tp @a {cam[0]} {cam[1]} {cam[2]} {look(cam, at)}")
    lines.extend([f"wait {wait}", f"shot {name}"])


def clean():
    cmd("kill @e[tag=posed]")
    cmd("kill @e[type=item]")


def bolt(x, y, z, kind="flash_bolt"):
    cmd(f'summon frostbound:{kind} {x} {y} {z} {{Tags:["posed"],Motion:[0.0d,0.0d,0.0d],acceleration_power:0.0d}}')


# the long open bridge: walkway x 2202-2204, floor 73, from z 629 to 704
BX, BY = 2203.5, 74
cmd(f"tp @a {BX} {BY + 3} 690 180 8")
lines.append("wait 200")

if "blazes" in PARTS:
    clean()
    mob("ice_blaze", BX - 1.6, BY + 2.4, 675, 10)
    mob("ice_blaze", BX + 0.9, BY + 0.3, 680.5, 15)
    mob("ice_blaze", BX + 5, BY + 2, 678, 30)
    bolt(BX - 0.6, BY + 2.6, 678.5)
    bolt(BX + 3.2, BY + 2.2, 680.5)
    shot("m6_blazes", (BX - 1, BY + 3.6, 688.5), (BX + 1, BY + 1.2, 678), 60)
    shot("m6_blaze_close", (BX + 1, BY + 1.9, 684), (BX + 0.9, BY + 1.3, 680.5))

if "lineup" in PARTS:
    clean()
    for i, (kind, extra) in enumerate((("ice_piglin", hold("golden_sword")), ("ice_piglin", hold("crossbow")),
                                       ("ice_piglin_brute", hold("golden_axe")), ("zombified_ice_piglin", hold("golden_sword")))):
        mob(kind, 2202.2 + i % 2 * 2.2, BY, 676 + i // 2 * 3.2, 0, extra)
    mob("cryo_slime", BX + 7, BY - 1, 676, 20, "Size:3")
    mob("cryo_slime", BX + 5, BY + 0.5, 680, 20, "Size:1")
    mob("frost_ghast", BX - 9, BY + 2, 668, -20)
    bolt(BX - 5, BY + 2, 677, "sleet_charge")
    shot("m6_lineup", (BX, BY + 2.4, 686.5), (BX, BY + 1.4, 676), 60)
    shot("m6_piglins", (BX, BY + 1.7, 683), (BX, BY + 1.1, 677))
    shot("m6_ghast", (BX - 3, BY + 3, 682), (BX - 9, BY + 4, 668))
    shot("m6_slimes", (BX + 5.6, BY + 2, 684), (BX + 6.2, BY + 0.2, 677))

if "hud" in PARTS:
    clean()
    lines += ["hud on", "cmd gamemode survival @a", "cmd clear @a", "cmd effect clear @a",
              "cmd item replace entity @a armor.head with minecraft:diamond_helmet", "cmd item replace entity @a armor.chest with minecraft:diamond_chestplate",
              "cmd item replace entity @a armor.legs with minecraft:diamond_leggings", "cmd item replace entity @a armor.feet with minecraft:diamond_boots",
              "cmd item replace entity @a weapon.mainhand with minecraft:diamond_sword", "cmd item replace entity @a weapon.offhand with minecraft:shield"]
    cmd(f"tp @a {BX} {BY} 690 180 0")
    lines.append("wait 20")
    mob("ice_blaze", BX - 1.6, BY + 1.5, 677, 0, ai=True)
    mob("ice_blaze", BX + 2, BY + 1.5, 675, 0, ai=True)
    lines.append("wait 60")
    for i in range(3):
        lines += ["wait 20", f"shot m6_frozen_{i}"]
    lines += ["cmd effect clear @a", "cmd gamemode spectator @a", "hud off", "cmd clear @a"]

if "bastion" in PARTS:
    clean()
    cmd("tp @a 1856.5 68 655 180 5")
    lines.append("wait 200")
    cmd("setblock 1857 66 646 minecraft:chest[facing=south]")
    mob("ice_piglin", 1855.2, 66, 647, -15, hold("crossbow"))
    mob("ice_piglin", 1856.2, 66, 645.2, 0, hold("golden_sword"))
    mob("ice_piglin_brute", 1858.6, 66, 645.4, 10, hold("golden_axe"))
    mob("ice_piglin", 1859.8, 66, 647.4, 20, hold("golden_sword"))
    mob("ice_piglin", 1857.2, 66, 643.8, 5, hold("crossbow"))
    shot("m6_bastion_guard", (1856.2, 68.4, 654.5), (1857.4, 66.6, 646), 60)
    shot("m6_bastion_close", (1857.4, 67.4, 650.6), (1857.4, 67, 646))

if "views" in PARTS:
    clean()
    shot("m6_fortress", (2198, 92, 592), (2152, 78, 616), 160)
    shot("m6_lava_sea", (2238, 44, 608), (2196, 38, 580), 140)
    shot("m6_cavern_c", (984, 60, 984), (962, 50, 960), 300)
    shot("m6_cavern_d", (3016, 60, 1032), (3046, 52, 1012), 300)

if "tunnel" in PARTS:   # concept 20: strip mining for ancient debris
    clean()
    cmd("tp @a 2190.5 13.1 660.5 180 4")
    lines.append("wait 120")
    cmd("fill 2188 13 634 2192 16 662 minecraft:netherrack")
    cmd("fill 2189 13 636 2191 15 661 minecraft:air")
    for z in (640, 647, 654):
        cmd(f"setblock 2190 16 {z} minecraft:glowstone")
        cmd(f"setblock 2189 14 {z + 3} minecraft:soul_wall_torch[facing=east]")
    for x, y, z in ((2191, 13, 656), (2192, 14, 653), (2192, 15, 653), (2188, 13, 650)):
        cmd(f"setblock {x} {y} {z} minecraft:ancient_debris")
    cmd("setblock 2191 15 648 minecraft:cobweb")
    lines += ["wait 60", "shot m6_tunnel"]

clean()
lines += ["wait 5", "quit"]
with open(os.path.join(os.path.dirname(__file__), "..", "current.txt"), "w") as f:
    f.write("\n".join(lines) + "\n")
print(len(lines), "steps")
