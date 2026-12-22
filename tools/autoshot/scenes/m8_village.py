"""Milestone 8: a festive village where the ground will not carry it. One is found, and the one that hung over the ice is built again.

Writes tools/autoshot/current.txt for `runAutoshot -Pworld=frostbound_m2`. 
"""
import os

lines = ["cmd gamemode spectator @a", "cmd difficulty peaceful", "cmd gamerule advance_time false", "cmd weather clear 1000000", "cmd time set 4000", "hud off",
         "cmd tp @a 6322 74 1478 -40 -4", "wait 260", "shot m8v_old"]
# A fresh one, wherever the world puts it.
lines += ["cmd tp @a 9000 120 -3000", "wait 100", "struct frostbound:festive_village 46 26", "wait 400", "shot m8v_found"]
for i, (x, y, z, yaw, pitch) in enumerate(((-30, 6, -30, -45, 0), (55, 4, -20, 45, -2), (50, 10, 55, 135, 6))):
    lines += [f"cmd execute at @e[tag=origin] run tp @a ~{x} ~{y} ~{z} {yaw} {pitch}", "wait 100", f"shot m8v_found_{i}"]
# The old one once more in the same place. The seed gives it the same houses, and now it gets what it stands on.
lines += ["cmd tp @a 6380 120 1536", "wait 260", "cmd execute positioned 6380 73 1536 run place structure frostbound:festive_village ~ ~ ~", "wait 200"]
for i, (x, y, z, yaw, pitch) in enumerate(((6322, 74, 1478, -40, -4), (6335, 68, 1490, -45, -12), (6360, 66, 1478, 20, -8), (6345, 82, 1470, -20, 14))):
    lines += [f"cmd tp @a {x} {y} {z} {yaw} {pitch}", "wait 140", f"shot m8v_piers_{i}"]
lines += ["wait 20", "quit"]
with open(os.path.join(os.path.dirname(__file__), "..", "current.txt"), "w", encoding="utf-8", newline="\n") as f:
    f.write("\n".join(lines) + "\n")
print(len(lines), "steps")
