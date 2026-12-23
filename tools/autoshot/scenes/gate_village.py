"""The comparison with the concept art, part six: the village nearest to the start, its market and the evening. Pictures: run/screenshots/vil_<name>.png

    python -I tools/autoshot/scenes/gate_village.py x,z          (the place that tools/worldgen/new_world.sh prints)
"""
import os
import sys

X, Z = map(int, sys.argv[1].split(","))
lines = ["cmd gamemode spectator @a", "cmd frostbound state cursed", "cmd difficulty peaceful", "cmd gamerule advance_time false", "cmd weather clear 1000000", "hud off",
         "cmd time set 5000", f"cmd tp @a {X} 100 {Z}", "wait 700"]
for i, (block, back, up) in enumerate((("aurora_slot_machine", 9, 1.5), ("aurora_slot_machine", 20, 5), ("winter_market_stall", 12, 2), ("croupier_podium", 10, 2))):
    lines += [f"cmd tp @a {X} 80 {Z}", "wait 10", f"near frostbound:{block} 110 {back} {up}", "wait 120", f"shot vil_{i}"]
lines += [f"cmd tp @a {X} 100 {Z}", "wait 20", "frame frostbound:winter_market_stall 90 16 3", "wait 100", "shot vil_market"]
for name, time in (("day", 5000), ("dusk", 13600)):
    lines.append(f"cmd time set {time}")
    for k, (dx, dz, yaw) in enumerate(((-48, -48, -45), (48, 48, 135), (0, 60, 180), (-60, 0, -90))):
        lines += [f"cmd execute positioned {X + dx} 0 {Z + dz} positioned over motion_blocking run tp @a ~ ~9 ~ {yaw} 14", "wait 100", f"shot vil_{name}_{k}"]
lines += ["wait 10", "quit"]
with open(os.path.join(os.path.dirname(__file__), "..", "current.txt"), "w", newline="\n") as f:
    f.write("\n".join(lines) + "\n")
print(len(lines), "steps")
