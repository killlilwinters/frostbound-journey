"""Milestone 5: outlines of natural Frost Raider Outposts, one after another.

Usage: m5_castles.py views x,z [x,z ...]     writes tools/autoshot/current.txt for `runAutoshot -Pworld=frostbound_m2`
Positions are relative to the gate marker: ^left ^up ^out of the gate, so every castle is seen from the same side.
"""
import os
import sys

VIEWS = {                      # left, up, out, then the point looked at (up only) and the time of day
    "far": (52, 16, 92, 24, 242500), "front": (6, 6, 88, 20, 242500), "high": (-60, 75, 70, 4, 242500), "back": (-45, 18, -95, 22, 242500),
    "side": (-100, 14, 20, 22, 242500), "gate": (9, 4, 62, 9, 242500), "dusk": (60, 12, 84, 26, 252900), "night": (40, 14, 80, 22, 255000),
    "yard": (14, 5, 24, 14, 242500), "wall": (30, 16, 60, 10, 242500), "road": (1, 3, 58, 14, 242500), "over": (22, 60, 34, 0, 242500),
    "hall": (6, 3, 6, -1, 242500), "barracks": (6, 11, -6, 9, 242500), "armory": (6, 18, 6, 16, 242500), "shaft": (0, 1.5, 0, 0, 242500), "deck": (24, 32, 48, 22, 242500),
}
views, places = sys.argv[1].split(","), [p.split(",") for p in sys.argv[2:]]
lines = ["cmd gamemode spectator @a", "cmd weather clear 1000000", "cmd gamerule advance_time false", "cmd gamerule spawn_mobs false",
         "cmd difficulty normal", "hud off", "cmd time set 242500"]
for i, (x, z) in enumerate(places):
    lines += [f"cmd tp @a {x} 200 {z}", "wait 40", "struct frostbound:frost_raider_outpost 60 60", "wait 300"]
    for v in views:
        left, up, out, aim, time = VIEWS[v]
        if v == "shaft":       # the stairwell never turns with the castle
            lines += ["cmd execute at @e[type=minecraft:marker,tag=gate] run tp @a ~ ~0.6 ~-5 facing ~ ~-5 ~4", "wait 60", f"shot castle_{i}_{v}"]
            continue
        lines += ["cmd frostbound blizzard stop", "cmd weather clear 1000000", f"cmd time set {time}",
                  f"cmd execute at @e[type=minecraft:marker,tag=gate] run tp @a ^{left} ^{up} ^{out} facing ~ ~{aim} ~", "wait 130", f"shot castle_{i}_{v}"]
    lines.append(f"cmd say == castle {i} garrison")
    lines += [f"cmd execute at @e[type=minecraft:marker,tag=gate] if entity @e[type=frostbound:{m},distance=..90]"
              for m in ("frost_pillager", "ice_walker", "frost_brute", "labyrinth_warden", "undead_iceman", "undead_ice_archer")]
lines += ["wait 5", "quit"]
with open(os.path.join(os.path.dirname(__file__), "..", "current.txt"), "w") as f:
    f.write("\n".join(lines) + "\n")
print(len(lines), "steps")
