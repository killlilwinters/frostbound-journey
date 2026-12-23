"""The comparison with the concept art, part four: the ore veins, better views of caverns, springs, candy canyon and market, and the Nether.

Writes tools/autoshot/current.txt for `runAutoshot -Pworld=...`, a world with the seed frostbound2026 and untouched land.
Parts can be named on the command line. Pictures: run/screenshots/rest_<name>.png
"""
import os
import sys

DAY, NIGHT = 5000, 17000
IN = "execute in minecraft:the_nether run "
lines = ["cmd gamemode spectator @a", "cmd frostbound state cursed", "cmd difficulty normal", "cmd gamerule advance_time false", "cmd gamerule spawn_mobs false",
         "cmd weather clear 1000000", "hud off"]


def frames(name, block, views, radius=90):
    for i, (back, up) in enumerate(views):
        lines.extend([f"frame {block} {radius} {back} {up}", "wait 130", f"shot rest_{name}_{i}"])


def vein():
    lines.extend([f"cmd time set {DAY}", "cmd tp @a 1408 200 -5760", "wait 40", "struct frostbound:frost_raider_outpost 60 60", "wait 400"])
    for i, ore in enumerate(("aurora_star_ore", "deepslate_aurora_star_ore")):
        lines.extend(["cmd execute at @e[type=minecraft:marker,tag=deep] run tp @a ~ ~ ~", "wait 30"])
        frames(f"27{'ab'[i]}", f"frostbound:{ore}", [(4, 0.6), (6, 1.5)], 60)


def caverns():
    lines.extend(["cmd tp @a 0 90 0", "wait 20", "goto frostbound:solstice_crystal_caverns", "wait 400", "shot rest_05_0"])
    frames("05m", "frostbound:mirror_ice", [(20, 5), (12, 3)], 70)
    lines.extend(["cmd execute as @a at @s run tp @s ^ ^ ^90", "wait 200"])
    frames("05n", "frostbound:mirror_ice", [(16, 4)], 70)


def cocoa():
    lines.extend([f"cmd time set {DAY}", "cmd tp @a -1920 90 -768", "wait 400"])
    frames("14", "frostbound:hot_cocoa", [(9, 4), (15, 6), (20, 8)])
    lines.append("cmd tp @a -1456 90 336")
    lines.append("wait 300")
    frames("14n", "frostbound:hot_cocoa", [(12, 5)])


def candy():
    lines.extend([f"cmd time set {DAY}", "cmd tp @a 768 90 4480", "wait 420"])
    frames("23", "frostbound:cherry_syrup_ice", [(18, 3), (30, 10)])
    frames("04", "frostbound:peppermint_log", [(12, 2), (22, 5)])


def market():
    lines.extend([f"cmd time set {DAY}", "cmd tp @a 1504 110 1136", "wait 40", "struct frostbound:festive_village 60 40", "wait 300", "cmd execute as @a at @s run tp @s ^ ^-20 ^60"])
    lines.extend(["near frostbound:aurora_slot_machine 110 16 3", "wait 60", "shot rest_21_0", "near frostbound:aurora_slot_machine 110 26 9", "wait 60", "shot rest_21_1"])


def nether():
    lines.extend([f"cmd {IN}tp @a 700 90 700", "wait 200"])
    for biome in ("nether_wastes", "crimson_forest", "warped_forest", "soul_sand_valley", "basalt_deltas"):
        lines.extend([f"goto minecraft:{biome}", "wait 240", f"shot rest_n_{biome}"])
    lines.extend(["struct minecraft:fortress 34 14", "wait 280", "shot rest_n_fortress"])
    frames("n_lava", "minecraft:lava", [(16, 6)], 60)


PARTS = {"vein": vein, "caverns": caverns, "cocoa": cocoa, "candy": candy, "market": market, "nether": nether}
for part in sys.argv[1:] or PARTS:
    PARTS[part]()
lines += ["wait 10", "quit"]
with open(os.path.join(os.path.dirname(__file__), "..", "current.txt"), "w", newline="\n") as f:
    f.write("\n".join(lines) + "\n")
print(len(lines), "steps")
