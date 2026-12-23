"""The canyon landscapes, seen along their middle lines: runAutoshot -Pworld=<a save with the seed frostbound2026 and untouched land>.

    python -I tools/autoshot/scenes/land.py [name ...]          pictures: run/screenshots/land_<name>.png
Places come from tools/worldgen/terrain_map.sh 4096,16.
"""
import os
import sys

# name: x, z, height above the canyon floor, pitch, turn, time
PLACES = {"candy": (-912, -320, 22, 8, 0, 5000), "candy_floor": (-912, -320, 3, -6, 180, 5000), "candy_night": (-912, -320, 9, 2, 0, 17000), "ginger": (-1456, 336, 18, 8, 0, 5000),
          "ginger_floor": (-1456, 336, 3, -4, 180, 5000), "gorge": (448, -48, 24, 8, 0, 5000), "gorge_floor": (448, -48, 4, -8, 180, 5000),
          "toybox": (-64, -80, 12, 6, 0, 5000), "glacier": (1696, -1664, 14, 10, 0, 5000), "glacier_night": (1696, -1664, 14, -12, 0, 17000)}
lines = ["cmd gamemode spectator @a", "cmd frostbound state cursed", "cmd difficulty peaceful", "cmd gamerule advance_time false", "cmd weather clear 1000000", "hud off"]
for name in sys.argv[1:] or PLACES:
    x, z, up, pitch, turn, time = PLACES[name]
    lines += [f"cmd time set {time}", f"gorge {x} {z} {up} {pitch} {turn}", "wait 40", f"gorge {x} {z} {up} {pitch} {turn}", "wait 60" if name.endswith(("floor", "night")) else "wait 360", f"shot land_{name}"]
lines += ["wait 20", "quit"]
with open(os.path.join(os.path.dirname(__file__), "..", "current.txt"), "w", newline="\n") as f:
    f.write("\n".join(lines) + "\n")
print(len(lines), "steps")
