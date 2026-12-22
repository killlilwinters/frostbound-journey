"""Milestone 8: the same mod with the server in another process. A player who joined over the network lives through whatever has to be told to the client.

Writes tools/autoshot/current.txt for `tools/dev/two_sides.sh client`, with `tools/dev/two_sides.sh server` running and "op Dev" typed into it.
Parts can be named on the command line: storm clock slots portal king nether
"""
import math
import os
import sys

parts = sys.argv[1:] or ["storm", "clock", "slots", "portal", "king", "nether"]
X, Z = 60, 1440                                                                               # beside the first village of the test world
HERE = f"execute in overworld positioned {X - 7} 0 {Z} positioned over motion_blocking_no_leaves positioned ~7 ~-1 ~ run "
IN = "execute in frostbound:santas_realm run "
lines = ["cmd gamemode spectator @a", "cmd frostbound state cursed", "cmd gamerule advance_time false", "cmd gamerule advance_weather false", "cmd gamerule spawn_mobs false",
         "cmd weather clear 1000000", "cmd time set 5000", "cmd difficulty peaceful",  # or Snowball Goblins push the player off the stage
          f"cmd execute in overworld run tp @a {X} 110 {Z}", "wait 400"]


def cmd(*commands, at=HERE):
    lines.extend(f"cmd {at}{c}" for c in commands)


def look(cam, target, at=HERE):
    dx, dy, dz = (b - a for a, b in zip((cam[0], cam[1] + 1.62, cam[2]), target))                # from the eyes, or the crosshair misses
    turn = f"{math.degrees(math.atan2(-dx, dz)):.1f} {-math.degrees(math.atan2(dy, math.hypot(dx, dz))):.1f}"
    cmd(f"tp @a ~{cam[0] - 0.5} ~{cam[1]} ~{cam[2] - 0.5} {turn}")


def hall(cam, target):
    cam, target = ((x, 90 + y, 24 + z) for x, y, z in (cam, target))
    dx, dy, dz = (b - a for a, b in zip(cam, target))
    cmd(f"tp @a {cam[0]} {cam[1]} {cam[2]} {math.degrees(math.atan2(-dx, dz)):.1f} {-math.degrees(math.atan2(dy, math.hypot(dx, dz))):.1f}", at=IN)


def shot(name, wait):
    lines.extend([f"wait {wait}", f"shot m8r_{name}"])


cmd("fill ~-8 ~ ~-8 ~8 ~ ~12 snow_block", "fill ~-8 ~1 ~-8 ~8 ~14 ~12 air", "kill @e[type=item,distance=..24]")
look((0.5, 1, 6.5), (0.5, 1.6, 0.5))
lines += ["cmd clear @a", "cmd gamemode survival @a", "cmd effect give @a resistance infinite 4 true", "hud on"]
shot("join", 60)
if "storm" in parts:
    lines += ["cmd frostbound warmth 30", "cmd frostbound blizzard start"]; shot("storm", 260)
    lines += ["cmd frostbound blizzard stop", "cmd frostbound warmth 100"]; shot("calm", 200)
if "clock" in parts:
    lines.append("cmd time set 13500")
    cmd("setblock ~ ~1 ~ frostbound:countdown_clock[facing=south]")
    look((0.5, 1, 2.6), (0.5, 1.5, 0.5))
    lines += ["wait 30", "hold use", "wait 2", "hold none", "wait 15"] + ["press -10s"] * 9; shot("clock_screen", 5)
    lines += ["press Start", "wait 3", "press"]
    look((0.5, 1, 5), (0.5, 2.6, 0.5)); shot("clock_runs", 90); shot("clock_strikes", 140)
    cmd("setblock ~ ~1 ~ air")
if "slots" in parts:
    cmd("setblock ~ ~1 ~ frostbound:aurora_slot_machine[facing=south]", "setblock ~1 ~1 ~ redstone_lamp", "setblock ~-1 ~1 ~ redstone_lamp")
    look((0.5, 1, 2.7), (0.5, 1.6, 0.5))
    lines += ["cmd item replace entity @a weapon.mainhand with frostbound:festive_fair_token 8", "wait 30", "hold use", "wait 2", "hold none"]
    shot("slots_spin", 22); shot("slots_done", 110)
    lines.append("cmd item replace entity @a weapon.mainhand with air")
    cmd("fill ~-1 ~1 ~ ~1 ~1 ~ air")
if "portal" in parts:
    cmd("fill ~-1 ~1 ~ ~4 ~7 ~ frostbound:aurora_star_block", "fill ~ ~2 ~ ~3 ~6 ~ frostbound:aurora_portal[axis=x]")
    look((2, 2, 4.5), (2, 3.6, 0.5)); shot("portal", 40)
    look((2, 2, 0.5), (2, 3.6, 0.0)); shot("in_portal", 30); shot("realm", 300)
if "king" in parts:
    lines += ["cmd gamemode spectator @a", "cmd difficulty normal", "hud off"]
    hall((0.5, 5, 8), (0.5, 7, 47)); shot("throne", 300)
    hall((0.5, 1, 22), (0.5, 3, 33))
    lines += ["cmd effect give @a resistance infinite 4 true", "cmd effect give @a regeneration infinite 4 true", "cmd gamemode survival @a", "hud on"]
    shot("king_wakes", 60); shot("king_fights", 60); shot("king_fights_on", 40)
    lines.append("cmd gamemode spectator @a")
if "nether" in parts:
    lines += ["hud off", "cmd gamemode spectator @a", "cmd execute in the_nether run tp @a 0 70 0 0 10"]; shot("nether", 260)
lines += [f"cmd execute in overworld run tp @a {X} 110 {Z}", "cmd frostbound state liberated", "cmd time set 18000", "hud on"]
look((0.5, 3, 12), (0.5, 9, -20)); shot("liberated", 200)
lines += ["cmd frostbound state cursed", "wait 20", "quit"]
with open(os.path.join(os.path.dirname(__file__), "..", "current.txt"), "w", encoding="utf-8", newline="\n") as f:
    f.write("\n".join(lines) + "\n")
print(len(lines), "steps")
