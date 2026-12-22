"""Milestone 6: the Frozen Nether, biome by biome, plus a fortress and a bastion.

Usage: m6_nether.py x,z [part ...]    parts: biomes fortress bastion mobs (default: biomes fortress bastion); x,z should be unexplored Nether land
Writes tools/autoshot/current.txt for `runAutoshot -Pworld=frostbound_m2`.
"""
import os
import sys

X, Z = map(int, sys.argv[1].split(","))
PARTS = sys.argv[2:] or ["biomes", "fortress", "bastion"]
IN = "execute in minecraft:the_nether run "
lines = ["cmd gamemode spectator @a", "cmd effect clear @a", "cmd gamerule spawn_mobs false", "cmd difficulty normal", "hud off", f"cmd {IN}tp @a {X} 90 {Z}", "wait 100"]

if "biomes" in PARTS:
    for biome in ("nether_wastes", "crimson_forest", "warped_forest", "soul_sand_valley", "basalt_deltas"):
        lines += [f"goto minecraft:{biome}", "wait 260", f"shot m6_{biome}"]
    lines += ["goto minecraft:nether_wastes", "wait 100", "near minecraft:glowstone 60 12 -5", "wait 60", "shot m6_glowstone"]
if "fortress" in PARTS:
    lines += ["struct minecraft:fortress 34 14", "wait 300", "shot m6_fortress_a", "cmd execute as @a at @s run tp @s ~22 ~2 ~-30 90 14", "wait 120", "shot m6_fortress_b"]
if "bastion" in PARTS:
    lines += ["struct minecraft:bastion_remnant 44 10", "wait 300", "shot m6_bastion_a", "near minecraft:gold_block 60 9 3", "wait 100", "shot m6_bastion_b"]
lines += ["wait 5", "quit"]
with open(os.path.join(os.path.dirname(__file__), "..", "current.txt"), "w") as f:
    f.write("\n".join(lines) + "\n")
print(len(lines), "steps")
