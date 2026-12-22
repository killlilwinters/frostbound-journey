"""Milestone 7: the Frost King from his sleep to Santa's thanks, in the real Great Hall (places are measured from the hall, like in SantaCitadel).

Writes tools/autoshot/current.txt for `runAutoshot -Pworld=frostbound_dev`. Leaves the save cursed again. The one behind the
camera is a real fighter in survival; resistance keeps them alive.
"""
import math
import os

IN = "execute in frostbound:santas_realm run "
KING, PYLON = "@e[type=frostbound:frost_king,limit=1]", "@e[type=frostbound:permafrost_pylon,limit=1]"
lines = ["cmd gamemode spectator @a", "cmd frostbound state cursed", "cmd gamerule spawn_mobs false", "cmd difficulty normal", "hud off"]


def cmd(*commands):
    lines.extend("cmd " + c for c in commands)


def look(cam, at):
    cam, at = ((x, 90 + y, 24 + z) for x, y, z in (cam, at))
    dx, dy, dz = (b - a for a, b in zip(cam, at))
    cmd(f"{IN}tp @a {cam[0]} {cam[1]} {cam[2]} {math.degrees(math.atan2(-dx, dz)):.1f} {-math.degrees(math.atan2(dy, math.hypot(dx, dz))):.1f}")


def shot(name, wait=0):
    if wait:
        lines.append(f"wait {wait}")
    lines.append("shot m7k_" + name)


def fight():
    cmd("effect give @a resistance infinite 4 true", "effect give @a regeneration infinite 4 true", "gamemode survival @a")


THRONE = (0.5, 7, 47)
look((0.5, 5, 8), THRONE); shot("throne", 260)
look((3.5, 8, 41), (0.5, 7.5, 47.5)); shot("santa_in_ice", 40)
look((0.5, 1, 22), (0.5, 3, 33)); fight(); shot("awakening", 38)
lines.append("wait 26")
for i in range(5):
    shot(f"blow_{i}", 16)
lines.append("hud on"); shot("hud", 20); lines.append("hud off")
cmd("gamemode spectator @a", f"{IN}damage {KING} 9000 minecraft:player_attack")
look((-10, 9, 8), (4, 7, 34)); shot("storm", 40)
look((9, 5, 22), (0.5, 3, 33)); shot("shield", 30)
look((13, 12, 9), (21, 11.5, 4)); shot("pylon", 14)
for _ in range(3):
    cmd(f"{IN}damage {PYLON} 9000 minecraft:player_attack")
look((4, 2, 24), (0.5, 2, 33)); shot("stunned", 40)
look((-7, 6, 28), (0.5, 1, -6))
cmd(f"{IN}damage {KING} 9000 minecraft:player_attack"); lines.append("wait 12"); cmd(f"{IN}damage {KING} 90 minecraft:player_attack")
shot("cavalry", 16); shot("charge", 24)
look((2, 1.2, 20), (0.5, 2.5, 33)); fight()
for i in range(6):
    shot(f"last_{i}", 14)
cmd("gamemode spectator @a")
look((0.5, 10, 14), (0.5, 1, 33)); shot("cracks", 30)
cmd(f"{IN}damage {KING} 9000 minecraft:player_attack")
look((5, 3, 23), (0.5, 4, 33)); shot("rising", 44); shot("burst", 34); shot("cage", 36)
look((3, 3, 31), (0.5, 2, 41)); cmd("gamemode survival @a"); shot("santa_comes", 60); shot("santa_gives", 100)
cmd("gamemode spectator @a")
look((0.5, 5, 8), THRONE); shot("free_hall", 60)
cmd("frostbound state cursed", "effect clear @a", "clear @a")
lines += ["wait 5", "quit"]
with open(os.path.join(os.path.dirname(__file__), "..", "current.txt"), "w") as f:
    f.write("\n".join(lines) + "\n")
print(len(lines), "steps")
