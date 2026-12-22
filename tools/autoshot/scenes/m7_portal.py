"""Milestone 7: the North Star Portal by the festive village, a real walk through it and back, and the villages' celebration.

Writes tools/autoshot/current.txt for `runAutoshot -Pworld=frostbound_m2`. Takes the portal down and curses the world again.
"""
import math
import os

X, Z = 6322, 1492
# Measured from the ground a few steps west of the frame, because the frame itself would raise the ground.
HERE = f"execute positioned {X - 7} 0 {Z} positioned over motion_blocking_no_leaves positioned ~7 ~-1 ~ run "
STAR, REALM = "frostbound:aurora_star_block", "execute in frostbound:santas_realm run "
lines = ["cmd gamemode spectator @a", "cmd difficulty peaceful", "cmd gamerule advance_time false", "cmd weather clear 1000000", "cmd time set 5000",
         "cmd frostbound state cursed", "hud off", f"cmd tp @a {X} 110 {Z}", "wait 260"]


def cmd(*commands, at=HERE):
    lines.extend(f"cmd {at}{c}" for c in commands)


def look(cam, target, at=HERE):
    dx, dy, dz = (b - a for a, b in zip(cam, target))
    turn = f"{math.degrees(math.atan2(-dx, dz)):.1f} {-math.degrees(math.atan2(dy, math.hypot(dx, dz))):.1f}"
    place = " ".join(f"~{v}" for v in cam) if at == HERE else " ".join(str(v) for v in cam)
    cmd(f"tp @a {place} {turn}", at=at)


def shot(name, wait):
    lines.extend([f"wait {wait}", f"shot m7p_{name}"])


# An opening of four by five, pumpkins in the corners and garlands over the front.
cmd("fill ~-4 ~ ~-3 ~7 ~ ~8 snow_block", "fill ~-4 ~1 ~-3 ~7 ~12 ~8 air")
cmd(f"fill ~-1 ~1 ~ ~4 ~7 ~ {STAR}", "fill ~ ~2 ~ ~3 ~6 ~ air")
for x, y, block in ((-1, 1, "jack_o_lantern[facing=south]"), (4, 1, "jack_o_lantern[facing=south]"), (-1, 7, "carved_pumpkin[facing=south]"), (4, 7, "carved_pumpkin[facing=south]")):
    cmd(f"setblock ~{x} ~{y} ~ {block}")
cmd("fill ~ ~7 ~1 ~3 ~7 ~1 frostbound:festive_garland[facing=south]")
for x in (-1, 4):
    cmd(f"fill ~{x} ~2 ~1 ~{x} ~6 ~1 frostbound:festive_garland[facing=south]")
look((6, 4, 9), (1.5, 4.5, 0)); shot("unlit", 60)
cmd("fill ~ ~2 ~ ~3 ~6 ~ frostbound:aurora_portal[axis=x]")
look((-2, 4, 9), (1.5, 4.5, 0)); shot("lit_day", 60)
lines.append("cmd time set 18000")
look((5, 3.5, 8), (1.5, 4.5, 0)); shot("lit_night", 60)
look((2, 3.5, 4), (2, 4.5, 0)); shot("close", 20)
# Home with good news: step through as a real player, look back, and return.
lines += ["cmd frostbound state liberated", "cmd gamemode survival @a", "hud on"]
cmd("tp @a ~2 ~2 ~0.5 180 0"); shot("inside", 50)
shot("arrived", 160)
lines += ["cmd gamemode spectator @a", "hud off"]
look((7, 94, -186), (0.5, 94, -197), at=REALM); shot("return_portal", 200)
lines += ["cmd gamemode survival @a", "hud on"]
cmd("tp @a 0.5 91 -193.5 180 0", at=REALM)
lines.append("wait 320")
cmd("tp @a 0.5 91 -196.5 180 0", at=REALM)
shot("veil", 50); shot("home_news", 200)
lines += ["cmd gamemode spectator @a", "hud off", "cmd tp @a 6330 100 1490 -48 -4"]
for i in range(4):
    shot(f"celebration_{i}", 130 if i else 200)
lines += ["cmd tp @a 6380 77 1536 0 0", "near frostbound:ornament_cap 60 20 3"]
shot("celebration_square", 120)
cmd("fill ~-1 ~1 ~ ~4 ~7 ~1 air")
lines += ["cmd frostbound state cursed", "cmd time set 5000", "wait 5", "quit"]
with open(os.path.join(os.path.dirname(__file__), "..", "current.txt"), "w") as f:
    f.write("\n".join(lines) + "\n")
print(len(lines), "steps")
