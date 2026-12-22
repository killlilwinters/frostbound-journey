"""Milestone 7: Santa's Cloud Realm from the arrival island to the Citadel. The realm has the same seed as the save, so spots repeat.

Writes tools/autoshot/current.txt for `runAutoshot -Pworld=frostbound_dev`. Parts: arrival far near inside islands (default: all)
"""
import math
import os
import sys

PARTS = sys.argv[1:] or ["arrival", "far", "near", "inside", "islands"]
IN = "execute in frostbound:santas_realm run "
lines = ["cmd gamemode spectator @a", "cmd effect clear @a", "cmd gamerule spawn_mobs false", "cmd difficulty peaceful", "hud off"]


def shot(name, cam, at, wait):
    dx, dy, dz = (b - a for a, b in zip(cam, at))
    look = f"{math.degrees(math.atan2(-dx, dz)):.1f} {-math.degrees(math.atan2(dy, math.hypot(dx, dz))):.1f}"
    lines.extend([f"cmd {IN}tp @a {cam[0]} {cam[1]} {cam[2]} {look}", f"wait {wait}", f"shot {name}"])


if "arrival" in PARTS:
    shot("m7_arrival", (0.5, 93, -190), (0, 96, -130), 260)
    shot("m7_arrival_back", (10, 97, -172), (-2, 92, -196), 40)
if "far" in PARTS:
    shot("m7_citadel_far", (40, 118, -128), (4, 124, 10), 420)
    shot("m7_citadel_side", (-128, 128, -40), (0, 122, 20), 260)
if "near" in PARTS:
    shot("m7_citadel_gate", (4, 95, -70), (0, 112, -10), 160)
    shot("m7_citadel_yard", (24, 99, -14), (-14, 108, 14), 100)
    shot("m7_citadel_back", (56, 128, 128), (0, 122, 30), 260)
if "inside" in PARTS:
    shot("m7_hall", (0.5, 97, 17), (0.5, 97, 70), 100)
    shot("m7_works", (36, 95.5, 12), (47, 92, 34), 60)
    shot("m7_boilers", (-34, 96, 44), (-48, 94, 22), 60)
    shot("m7_hall_gate", (0.5, 99, 50), (0.5, 107, 14), 60)
    shot("m7_organ", (9, 105.6, 26), (-3, 110, 14), 40)
    shot("m7_clock_room", (9, 118, 10), (-8, 119, 2), 60)
    shot("m7_sky_bridge", (28, 126, -16), (30, 116, 6), 40)
    shot("m7_mill", (84, 104.5, 27), (95, 103, 36), 60)
if "islands" in PARTS:
    shot("m7_islands", (40, 128, -250), (120, 92, -170), 300)
    shot("m7_islands_low", (22, 97, -160), (-10, 90, -128), 160)
    shot("m7_islands_below", (-60, 74, -150), (10, 92, -120), 120)
    shot("m7_islands_2", (150, 118, -90), (220, 92, -20), 300)
    shot("m7_islands_3", (-120, 112, -260), (-190, 92, -330), 300)
lines += ["wait 5", "quit"]
with open(os.path.join(os.path.dirname(__file__), "..", "current.txt"), "w") as f:
    f.write("\n".join(lines) + "\n")
print(len(lines), "steps")
