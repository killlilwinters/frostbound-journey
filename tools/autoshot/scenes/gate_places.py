"""The comparison with the concept art, part two: villages, outposts and the labyrinth on the land the world makes today.

Writes tools/autoshot/current.txt for `runAutoshot -Pworld=...`, a world with the seed frostbound2026 and untouched land.
Parts can be named on the command line. Pictures: run/screenshots/gate_<part>_<n>.png
"""
import os
import sys

DAY, DUSK, NIGHT = 5000, 12700, 16500
lines = ["cmd gamemode spectator @a", "cmd frostbound state cursed", "cmd difficulty peaceful", "cmd gamerule advance_time false", "cmd weather clear 1000000", "hud off"]


def village(name, x, z):
    lines.extend([f"cmd time set {DAY}", f"cmd tp @a {x} 120 {z}", "wait 60", "struct frostbound:festive_village 46 26", "wait 420", f"shot gate_{name}_0"])
    for i, (dx, dy, dz, yaw, pitch, time) in enumerate(((-34, 10, -34, -45, 8, DAY), (3, 4, -20, 8, 4, DUSK))):
        lines.extend([f"cmd time set {time}", f"cmd execute at @e[tag=origin] run tp @a ~{dx} ~{dy} ~{dz} {yaw} {pitch}", "wait 140", f"shot gate_{name}_{i + 1}"])


def outpost(name, x, z):
    lines.extend([f"cmd time set {DUSK}", f"cmd tp @a {x} 200 {z}", "wait 40", "struct frostbound:frost_raider_outpost 60 60", "wait 420"])
    for i, (left, up, out, aim) in enumerate(((52, 16, 92, 24), (9, 4, 62, 9))):
        lines.extend([f"cmd execute at @e[type=minecraft:marker,tag=gate] run tp @a ^{left} ^{up} ^{out} facing ~ ~{aim} ~", "wait 160", f"shot gate_{name}_{i}"])


def labyrinth():
    lines.extend([f"cmd time set {NIGHT}", "cmd tp @a 40 208 -20", "wait 60"])
    row = ("end_cap", "corridor_straight_a", "corridor_straight_b", "corridor_t", "corridor_straight_c", "corridor_cross", "corridor_straight_a", "corridor_straight_b")
    for k, piece in enumerate(row):
        # the end cap opens to the north, so it closes the far end
        lines.append(f"cmd place template frostbound:frost_labyrinth/{piece} 40 200 {(len(row) - 1 - k) * 9}")
    lines.append("cmd place template frostbound:frost_labyrinth/guard_room 80 200 0")
    lines.append("cmd place template frostbound:frost_labyrinth/hub_junction 80 200 40")
    for i, (x, y, z, yaw, pitch) in enumerate(((44.5, 201.4, 1.5, 0, 0), (43.2, 201.6, 20, -8, 2), (84.5, 202, 2, -20, 4), (84.5, 202, 42, -25, 2))):
        lines.extend([f"cmd tp @a {x} {y} {z} {yaw} {pitch}", "wait 100", f"shot gate_labyrinth_{i}"])


PARTS = {"tundra_village": lambda: village("tundra_village", 2048, -3840), "astral_village": lambda: village("astral_village", 5248, 7744), "home_village": lambda: village("home_village", 0, 0),
         "candy_outpost": lambda: outpost("candy_outpost", 768, 4480), "gorge_outpost": lambda: outpost("gorge_outpost", 1408, -5760), "labyrinth": labyrinth}
for part in sys.argv[1:] or PARTS:
    PARTS[part]()
lines += ["wait 20", "quit"]
with open(os.path.join(os.path.dirname(__file__), "..", "current.txt"), "w", newline="\n") as f:
    f.write("\n".join(lines) + "\n")
print(len(lines), "steps")
