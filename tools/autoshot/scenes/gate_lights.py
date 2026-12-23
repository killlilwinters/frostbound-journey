"""The comparison with the concept art, part seven: string lights on the village houses and on Santa's Workshop. Pictures: run/screenshots/lit_<name>.png

    python -I tools/autoshot/scenes/gate_lights.py x,z          (the village that tools/worldgen/new_world.sh prints)
"""
import math
import os
import sys

X, Z = map(int, sys.argv[1].split(","))
REALM = "execute in frostbound:santas_realm run "
lines = ["cmd gamemode spectator @a", "cmd frostbound state cursed", "cmd difficulty peaceful", "cmd gamerule advance_time false", "cmd weather clear 1000000", "hud off",
         "cmd time set 13400", f"cmd tp @a {X} 100 {Z}", "wait 700"]
for i, (dx, dz, up, yaw, pitch) in enumerate(((-34, -34, 7, -45, 12), (34, 34, 7, 135, 12), (0, 44, 5, 180, 8), (-44, 0, 5, -90, 8))):
    lines += [f"cmd execute positioned {X + dx} 0 {Z + dz} positioned over motion_blocking run tp @a ~ ~{up} ~ {yaw} {pitch}", "wait 120", f"shot lit_dusk_{i}"]
lines += [f"cmd tp @a {X} 90 {Z}", "wait 20", "near frostbound:string_lights 100 7 1", "wait 120", "shot lit_eave_dusk", "cmd time set 5000", "wait 80", "shot lit_eave_day"]
lines += [f"cmd tp @a {X} 90 {Z}", "wait 20", "near frostbound:colored_string_lights 100 7 1", "wait 80", "shot lit_colored_day"]


def shot(name, cam, at, wait):
    dx, dy, dz = (b - a for a, b in zip(cam, at))
    look = f"{math.degrees(math.atan2(-dx, dz)):.1f} {-math.degrees(math.atan2(dy, math.hypot(dx, dz))):.1f}"
    lines.extend([f"cmd {REALM}tp @a {cam[0]} {cam[1]} {cam[2]} {look}", f"wait {wait}", f"shot {name}"])


lines += [f"cmd tp @a {X} 80 {Z}", "wait 10", "near frostbound:aurora_slot_machine 110 13 2.5", "wait 120", "shot lit_market"]
shot("lit_citadel_road", (-7, 99, -78), (6, 112, -20), 500)
shot("lit_citadel_gate", (22, 104, -72), (-8, 112, -20), 200)
shot("lit_citadel_side", (62, 118, -84), (14, 114, -20), 200)
shot("lit_citadel_back", (56, 128, 128), (0, 122, 30), 300)
lines += ["wait 10", "quit"]
with open(os.path.join(os.path.dirname(__file__), "..", "current.txt"), "w", newline="\n") as f:
    f.write("\n".join(lines) + "\n")
print(len(lines), "steps")
