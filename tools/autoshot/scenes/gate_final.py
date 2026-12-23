"""The comparison with the concept art, part five: the canyons once more, from inside, at several places each. Pictures: run/screenshots/fin_<name>.png

Writes tools/autoshot/current.txt for `runAutoshot -Pworld=...`, a world with the seed frostbound2026 and untouched land.
"""
import os
import sys

DAY, NIGHT = 5000, 17000
# name: x, z, time, then the views as height above the floor, pitch, turn
PLACES = {
    "23a": (-912, -320, DAY, (14, 4, 0), (9, 0, 180)),
    "23b": (768, 4480, DAY, (16, 6, 0), (10, 2, 180)),
    "29a": (1696, -1664, NIGHT, (22, 8, 0), (16, 0, 180)),
    "29b": (1152, -3392, NIGHT, (20, 6, 0), (14, 0, 180)),
    "14": (-1456, 336, DAY, (10, 6, 0), (7, 2, 180)),
    "07": (1408, -5760, DAY, (18, 6, 0), (12, 0, 180)),
}
lines = ["cmd gamemode spectator @a", "cmd frostbound state cursed", "cmd difficulty peaceful", "cmd gamerule advance_time false", "cmd weather clear 1000000", "hud off"]
for name in sys.argv[1:] or PLACES:
    x, z, time, *views = PLACES[name]
    lines += [f"cmd time set {time}", f"gorge {x} {z} 20 0 0", "wait 380"]
    for i, (up, pitch, turn) in enumerate(views):
        lines += [f"gorge {x} {z} {up} {pitch} {turn}", "wait 90", f"shot fin_{name}_{i}"]
lines += ["wait 10", "quit"]
with open(os.path.join(os.path.dirname(__file__), "..", "current.txt"), "w", newline="\n") as f:
    f.write("\n".join(lines) + "\n")
print(len(lines), "steps")
