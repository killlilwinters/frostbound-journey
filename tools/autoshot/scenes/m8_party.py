"""Milestone 8: the countdown clock and its settings, firework racks, the strike, a sparkler and a party popper, on a stage by the village.

Writes tools/autoshot/current.txt for `runAutoshot -Pworld=frostbound_m2`. Clears the stage first, so it can run again and again.
Parts can be named on the command line: clock countdown sparkler
"""
import math
import os
import sys

parts = sys.argv[1:] or ["clock", "countdown", "sparkler"]
X, Z = 6322, 1492
HERE = f"execute positioned {X - 7} 0 {Z} positioned over motion_blocking_no_leaves positioned ~7 ~-1 ~ run "
lines = ["cmd gamemode spectator @a", "cmd difficulty peaceful", "cmd gamerule advance_time false", "cmd weather clear 1000000", "cmd time set 13500",
         "cmd frostbound state liberated", "hud off", f"cmd tp @a {X} 110 {Z}", "wait 260"]


def cmd(*commands):
    lines.extend(f"cmd {HERE}{c}" for c in commands)


def look(cam, target):
    dx, dy, dz = (b - a for a, b in zip(cam, target))
    # "positioned" stands in the middle of a block; the numbers here count from its corner.
    cmd(f"tp @a ~{cam[0] - 0.5} ~{cam[1]} ~{cam[2] - 0.5} {math.degrees(math.atan2(-dx, dz)):.1f} {-math.degrees(math.atan2(dy, math.hypot(dx, dz))):.1f}")


def shot(name, wait):
    lines.extend([f"wait {wait}", f"shot m8_{name}"])


rocket = '{id:"minecraft:firework_rocket",count:%d,components:{"minecraft:fireworks":{flight_duration:%db,explosions:[{shape:"%s",colors:[I;%s],fade_colors:[I;%s],has_twinkle:1b,has_trail:1b}]}},Slot:%db}'
kinds = [("large_ball", "0xD9A945,0xFFF4D6", "0xFFFFFF"), ("star", "0xC0392B,0xF2D7B0", "0xF5C844"), ("burst", "0x3FA796,0x8FC9F0", "0xFFFFFF"), ("large_ball", "0x4F8A4E,0xE9E1CC", "0xD9A945")]
kinds = [(s, *(",".join(str(int(v, 16)) for v in c.split(",")) for c in cs)) for s, *cs in kinds]


def load(slots, shift=0):
    return "{Items:[" + ",".join(rocket % (16, 1 + (i + shift) % 2, kinds[(i + shift) % 4][0], kinds[(i + shift) % 4][1], kinds[(i + shift) % 4][2], i) for i in range(slots)) + "]}"


cmd("fill ~-8 ~ ~-8 ~8 ~ ~12 snow_block", "fill ~-8 ~1 ~-8 ~8 ~14 ~12 air", "kill @e[type=item,distance=..24]", "fill ~-3 ~ ~-3 ~3 ~ ~3 spruce_planks", "fill ~-3 ~ ~-3 ~3 ~ ~-3 stripped_spruce_log[axis=x]",
    "fill ~-3 ~ ~3 ~3 ~ ~3 stripped_spruce_log[axis=x]", "setblock ~ ~1 ~ chiseled_stone_bricks", "setblock ~ ~2 ~ frostbound:countdown_clock[facing=south]")
for x, slots, rockets in ((-2, 9, 3), (2, 6, 2)):
    cmd(f"setblock ~{x} ~1 ~1 frostbound:firework_rack[facing=south,rockets={rockets}]{load(slots, x + 2)}")
for x in (-3, 3):
    cmd(f"setblock ~{x} ~1 ~-2 spruce_fence", f"setblock ~{x} ~2 ~-2 frostbound:star_lantern")

if "clock" in parts:
    lines.append("cmd time set 6000")
    cmd("setblock ~-2 ~1 ~3 frostbound:firework_rack[facing=south]", "setblock ~2 ~1 ~3 frostbound:firework_rack[facing=east,rockets=1]" + load(3))
    look((1.6, 3.4, 5.5), (0.5, 2.2, 0.5)); shot("day", 40)
    look((1.3, 1.1, 2.7), (0.5, 2.75, 1)); shot("close", 20)
    look((3.0, 3.6, -1.6), (0.5, 2.6, 0.5)); shot("back", 20)
    look((-1.0, 2.9, 5.2), (-1.4, 1.3, 2.6)); shot("racks", 20)
    lines += ["cmd gamemode survival @a", "cmd clear @a", "hud on"]
    for i, item in enumerate(("frostbound:countdown_clock", "frostbound:firework_rack", "frostbound:sparkler", "frostbound:sparkler[damage=5]", "frostbound:party_popper",
                              "frostbound:music_disc_midnight_aurora", "frostbound:music_disc_peppermint_waltz", "frostbound:music_disc_clockwork_toybox")):
        lines.append(f"cmd item replace entity @a hotbar.{i} with {item}")
    look((0.5, 1, 2.6), (0.5, 0.95, 0.5))
    lines += ["hold none", "wait 30", "hold use", "wait 2", "hold none"]; shot("screen", 15)
    lines += ["press +1m", "press +1m", "press -10s", "press +", "press +", "press +"]; shot("screen_set", 10)
    lines += ["press Start"]; shot("screen_running", 30)
    lines += ["press Stop", "wait 5", "press", "cmd clear @a", "hud off", "cmd time set 13500"]
    cmd("setblock ~-2 ~1 ~3 air", "setblock ~2 ~1 ~3 air")

if "countdown" in parts:
    # Turned round, so that the village stands behind the show.
    cmd("setblock ~ ~2 ~ air", "setblock ~ ~2 ~ frostbound:countdown_clock[facing=north]")
    lines += ["cmd gamemode survival @a", "hud on"]
    look((0.5, 1, -1.6), (0.5, 0.95, 0.5))
    lines += ["hold none", "wait 40", "hold use", "wait 2", "hold none", "wait 15"] + ["press -10s"] * 5 + ["press Start", "wait 5", "press", "cmd gamemode spectator @a", "hud off"]
    look((-1.6, 1.6, -5.5), (1.2, 4.3, 1)); shot("ten", 40)
    shot("five", 70); shot("two", 55)
    look((-2.5, 1.2, -9.5), (2.5, 8.5, 1)); lines.append("hud on"); shot("strike", 35)
    lines.append("hud off")
    for i in range(4):
        shot(f"show_{i}", 34)

if "sparkler" in parts:
    lines += ["cmd time set 16000", "cmd gamemode survival @a", "cmd item replace entity @a weapon.mainhand with frostbound:sparkler", "hud on"]
    look((0.5, 1, 6.5), (0.5, 0.6, 0.5)); shot("sparkler_cold", 40)
    lines += ["hold use", "wait 2", "hold none"]; shot("sparkler_first", 30)
    shot("sparkler_steady", 21)
    lines += ["view front", "hud off"]; shot("sparkler_front", 25)
    lines += ["view back"]; shot("sparkler_back", 20)
    lines += ["view first", "cmd item replace entity @a weapon.mainhand with frostbound:party_popper 5", "cmd time set 6000", "wait 30", "hold use", "wait 2", "hold none"]
    shot("popper_0", 3); shot("popper_1", 12); shot("popper_2", 40)
    look((0.5, 1, 6.5), (0.5, 0.2, 3.5)); shot("popper_floor", 60)

lines += ["cmd clear @a", "cmd gamemode spectator @a"]
cmd("setblock ~ ~2 ~ air", "setblock ~-2 ~1 ~1 air", "setblock ~2 ~1 ~1 air")
lines += ["cmd frostbound state cursed", "wait 20", "quit"]
with open(os.path.join(os.path.dirname(__file__), "..", "current.txt"), "w", encoding="utf-8", newline="\n") as f:
    f.write("\n".join(lines) + "\n")
print(len(lines), "steps")
