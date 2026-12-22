"""Milestone 8: the Holiday Fair's blocks, the villagers' workstations, a garland, a gift crate and a breathing steam vent, on a stage by the village.

Writes tools/autoshot/current.txt for `runAutoshot -Pworld=frostbound_m2`. Clears the stage first, so it can run again and again.
"""
import math
import os

X, Z = 6322, 1492
HERE = f"execute positioned {X - 7} 0 {Z} positioned over motion_blocking_no_leaves positioned ~7 ~-1 ~ run "
lines = ["cmd gamemode spectator @a", "cmd difficulty peaceful", "cmd gamerule advance_time false", "cmd weather clear 1000000", "cmd time set 4000", "hud off",
         f"cmd tp @a {X} 110 {Z}", "wait 260"]


def cmd(*commands):
    lines.extend(f"cmd {HERE}{c}" for c in commands)


def shot(name, wait, cam, target):
    dx, dy, dz = (b - a for a, b in zip(cam, target))
    # "positioned" stands in the middle of a block; the numbers here count from its corner. Eyes are 1.62 above the feet.
    dy -= 1.62
    cmd(f"tp @a ~{cam[0] - 0.5} ~{cam[1]} ~{cam[2] - 0.5} {math.degrees(math.atan2(-dx, dz)):.1f} {-math.degrees(math.atan2(dy, math.hypot(dx, dz))):.1f}")
    lines.extend([f"wait {wait}", f"shot m8_fair_{name}"])


cmd("fill ~-8 ~ ~-8 ~8 ~ ~12 spruce_planks", "fill ~-8 ~1 ~-8 ~8 ~14 ~12 air", "kill @e[type=item,distance=..24]", "fill ~-8 ~1 ~4 ~8 ~4 ~4 dark_oak_planks", "fill ~-8 ~ ~-8 ~8 ~ ~-1 snow_block")
cmd("fill ~-7 ~4 ~3 ~7 ~4 ~3 frostbound:festive_garland[facing=north]", "setblock ~-4 ~ ~-4 frostbound:steam_vent", "setblock ~-4 ~ ~-5 frostbound:brass_block")
rows = {"games": ["aurora_slot_machine", "gallery_bell", "snowball_target[raised=true]", "snowball_target", "cocoa_cauldron", "reindeer_plushie", "snowman_plushie", "festive_snowman"],
        "work": ["winter_market_stall", "firework_workbench", "croupier_podium", "elf_gift_crate", "star_lantern", "ice_lantern", "peppermint_toadstool", "frost_poinsettia"]}
for name, row in rows.items():
    cmd("fill ~-7 ~1 ~3 ~7 ~2 ~3 air", "fill ~-7 ~ ~3 ~-5 ~ ~3 snow_block")
    for i, block in enumerate(row):
        cmd(f"setblock ~{7 - 2 * i} ~1 ~3 frostbound:{block}")
    shot(name + "_left", 40, (4.5, 1.1, -0.4), (4.5, 1.9, 3.5))
    shot(name + "_right", 30, (-3.5, 1.1, -0.4), (-3.5, 1.9, 3.5))
shot("slots", 30, (7.9, 0.5, 1.2), (7.4, 1.6, 3.5))
cmd("fill ~-7 ~1 ~3 ~7 ~2 ~3 air")
shot("vent", 60, (-7, 0.4, -7.4), (-3.4, 1.6, -3.4))
# The village once more in the same place, for its windows at dusk.
lines += ["cmd tp @a 6380 120 1536", "wait 100", "cmd execute positioned 6380 73 1536 run place structure frostbound:festive_village ~ ~ ~", "cmd time set 12900", "wait 200"]
for i, (x, y, z, yaw, pitch) in enumerate(((6322, 74, 1478, -40, -4), (6345, 82, 1470, -20, 14))):
    lines += [f"cmd tp @a {x} {y} {z} {yaw} {pitch}", "wait 140", f"shot m8_fair_dusk_{i}"]
lines += ["wait 20", "quit"]
with open(os.path.join(os.path.dirname(__file__), "..", "current.txt"), "w", newline="\n") as f:
    f.write("\n".join(lines) + "\n")
print(len(lines), "steps")
