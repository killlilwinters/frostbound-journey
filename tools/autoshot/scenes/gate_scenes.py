"""The comparison with the concept art, part three: what happens in the land. Blizzard, herd, portal, slot machine, ore vein.

Writes tools/autoshot/current.txt for `runAutoshot -Pworld=...`, a world with the seed frostbound2026. Parts can be named on the command line.
Pictures: run/screenshots/gate_<number>.png
"""
import os
import sys

DAY, NIGHT = 5000, 17000
lines = ["cmd gamemode spectator @a", "cmd frostbound state cursed", "cmd difficulty normal", "cmd gamerule advance_time false", "cmd gamerule spawn_mobs false",
         "cmd gamerule mob_drops false", "cmd weather clear 1000000", "hud off"]
SPOT = "execute at @e[type=minecraft:marker,tag=spot] "


def clearing(x, z, time):
    lines.extend([f"cmd time set {time}", f"cmd tp @a {x} 130 {z}", "wait 420", "cmd kill @e[tag=shoot]", "clearing", "wait 5"])


def spot(x, z, time):
    """Marks the real ground at a place; everything after this counts from there."""
    lines.extend([f"cmd time set {time}", f"cmd tp @a {x} 110 {z}", "wait 420", "cmd kill @e[type=minecraft:marker,tag=spot]", "cmd kill @e[tag=shoot]",
                  f"cmd execute positioned {x} 0 {z} positioned over motion_blocking_no_leaves run summon minecraft:marker ~ ~ ~ {{Tags:[\"spot\"]}}"])


def actor(kind, dx, dz, yaw, extra=""):
    lines.append(f"cmd {SPOT}positioned ~{dx} ~ ~{dz} positioned over motion_blocking_no_leaves run summon {kind} ~ ~ ~ "
                 f"{{NoAI:1b,Silent:1b,PersistenceRequired:1b,Tags:[\"shoot\"],Rotation:[{yaw}f,0f]{extra}}}")


def shot(name, dx, dy, dz, yaw, pitch, wait=80):
    lines.extend([f"cmd {SPOT}run tp @a ~{dx} ~{dy} ~{dz} {yaw} {pitch}", f"wait {wait}", f"shot gate_{name}"])


def herd():
    clearing(*FOREST, DAY)
    for i, (dx, dz) in enumerate(((-4, 8), (-2, 7), (0, 8), (1, 6.5), (-3, 10), (-1, 10), (2, 9.5), (0.5, 12))):
        actor("frostbound:reindeer", dx, dz, (170, 200, 150, 185, 160, 190, 140, 180)[i])
    for dx, dz, yaw in ((4, 6.5, 150), (5.5, 8, 160), (4, 9.5, 170)):
        actor("frostbound:festive_llama", dx, dz, yaw)
    shot("25", 0.5, 1.7, 0, 0, 6)


def blizzard():
    clearing(*FOREST, NIGHT)
    for dx, dz, yaw in ((-3, 7, 165), (-5.5, 11, 160), (0, 12, 180)):
        actor("frostbound:ice_walker", dx, dz, yaw)
    actor("frostbound:ice_archer", 4, 8, 190)
    actor("frostbound:frost_wraith", 2.5, 13, 180)
    lines.extend([f"cmd {SPOT}positioned ~0.5 ~ ~6 positioned over motion_blocking_no_leaves run setblock ~ ~ ~ minecraft:torch", "cmd frostbound blizzard start", "wait 260"])
    shot("12", 0.5, 1.7, 0, 0, 3)
    lines.extend(["cmd frostbound blizzard stop", "cmd weather clear 1000000"])


def portal():
    """The village stands behind it."""
    x, z = 402, 1118
    spot(x, z, DAY)
    here = SPOT + "positioned ~ ~-1 ~ run "

    def cmd(*commands):
        lines.extend(f"cmd {here}{c}" for c in commands)
    cmd("fill ~-4 ~ ~-7 ~7 ~ ~2 snow_block", "fill ~-4 ~1 ~-7 ~7 ~9 ~2 air")
    cmd("fill ~-1 ~1 ~ ~4 ~7 ~ frostbound:aurora_star_block", "fill ~ ~2 ~ ~3 ~6 ~ air")
    for px, py, block in ((-1, 1, "jack_o_lantern"), (4, 1, "jack_o_lantern"), (-1, 7, "carved_pumpkin"), (4, 7, "carved_pumpkin")):
        cmd(f"setblock ~{px} ~{py} ~ {block}[facing=north]")
    cmd("fill ~ ~7 ~-1 ~3 ~7 ~-1 frostbound:festive_garland[facing=north]")
    for px in (-1, 4):
        cmd(f"fill ~{px} ~2 ~-1 ~{px} ~6 ~-1 frostbound:festive_garland[facing=north]")
    for px, name in ((-0.6, "Steve"), (1.8, "Alex"), (4.2, "Chloe")):
        lines.append(f"cmd {here}summon minecraft:mannequin ~{px} ~1 ~-3 {{Tags:[\"shoot\"],Rotation:[0f,0f],CustomName:\"{name}\",hide_description:1b,profile:\"{name}\"}}")
    shot("15", 2, 2.2, -9, 0, -4)
    lines.append(f"cmd time set {NIGHT}")
    cmd("fill ~ ~2 ~ ~3 ~6 ~ frostbound:aurora_portal[axis=x]")
    shot("22", 2, 1.8, -7.5, 0, -8)


def slots():
    lines.extend([f"cmd time set {DAY}", "cmd tp @a 1504 110 1136", "wait 420", "near frostbound:aurora_slot_machine 110 7 2", "wait 100", "shot gate_21"])
    lines.extend(["cmd time set 13600", "cmd tp @a 392 74 1150 -40 -6", "wait 100", "shot gate_34"])


def vein():
    lines.extend([f"cmd time set {DAY}", "cmd tp @a 1408 200 -5760", "wait 40", "struct frostbound:frost_raider_outpost 60 60", "wait 420"])
    # The mine may lie any way round: one of the four looks at the vein from its tunnel.
    for yaw in (0, 90, 180, 270):
        lines.extend(["cmd execute at @e[type=minecraft:marker,tag=deep] run tp @a ~ ~ ~", "wait 40", f"near frostbound:aurora_star_ore 95 3.4 0.5 {yaw}", "wait 60", f"shot gate_31_{yaw}"])


FOREST = (2112, -2880)     # the middle of a large frosted pine valley
PARTS = {"herd": herd, "blizzard": blizzard, "portal": portal, "slots": slots, "vein": vein}
for part in sys.argv[1:] or PARTS:
    PARTS[part]()
lines += ["wait 20", "quit"]
with open(os.path.join(os.path.dirname(__file__), "..", "current.txt"), "w", newline="\n") as f:
    f.write("\n".join(lines) + "\n")
print(len(lines), "steps")
