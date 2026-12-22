"""Milestone 4 checks that need a living world rather than a stage. Every count lands in run/logs/latest.log as "[AutoShot]".

Writes tools/autoshot/current.txt for `runAutoshot -Pworld=frostbound_m2`: a naturally generated Festive Village, herds and
lichen in new chunks, natural night spawns, blizzard waves, day patrols, goblins, sled and reindeer riding, and the storm shots.
`tick sprint` runs the server flat out, so half an hour of game time passes in well under a minute.
"""
import os
import sys

FAR = int(sys.argv[1]) if len(sys.argv) > 1 else 9000   # pick a new number to get chunks nobody has seen yet
PARTS = sys.argv[2:] or ["village", "herds", "night", "blizzard", "patrol", "riding", "goblins"]
LEGION = ("ice_walker", "ice_archer", "frost_wraith", "snowball_goblin")
lines = ["cmd gamemode spectator @a", "cmd weather clear 1000000", "cmd gamerule advance_time false", "cmd gamerule spawn_mobs true",
         "cmd gamerule spawn_monsters false", "cmd gamerule spawn_monsters true",  # the server only re-reads its monster switch when this one changes
         "cmd gamerule mob_drops false", "cmd difficulty normal", "hud off", "cmd effect give @a minecraft:resistance infinite 5 true"]


def say(text):
    lines.append(f"cmd say == {text}")


def count(*kinds):
    for kind in kinds:
        lines.append(f"cmd execute if entity @e[type={kind if ':' in kind else 'frostbound:' + kind}]")


def cull():
    lines.append("cmd kill @e[type=!player]")


def land(eye=0.0, pitch=4):
    lines.extend([f"cmd execute as @a at @s positioned over motion_blocking_no_leaves run tp @s ~ ~{eye} ~ ~ {pitch}", "wait 20"])


def sprint(ticks, wait):
    lines.extend([f"cmd tick sprint {ticks}", f"wait {wait}"])


# --------------------------------------------------------------------------------------- a village the world made by itself
if "village" in PARTS:
    lines += ["cmd time set 241500", f"cmd tp @a {FAR} 200 {FAR}", "wait 40", "struct frostbound:festive_village 62 34", "wait 500", "shot v_village_air"]
    say("village")
    count("minecraft:villager", "minecraft:iron_golem")
    lines += ["near frostbound:aurora_slot_machine 80 7 2", "wait 60", "shot v_village_slots"]

# ------------------------------------------------------------------------------------------------- herds in fresh chunks
if "herds" in PARTS:
    lines += [f"cmd tp @a {FAR + 3000} 200 {FAR}", "wait 20", "goto frostbound:gift_tundra 22", "wait 200"]
    say("herds and lichen in new chunks")
    count("reindeer", "festive_llama")
    lines.append("cmd execute at @p positioned over motion_blocking_no_leaves run fill ~-24 ~-6 ~-24 ~24 ~6 ~24 minecraft:air replace frostbound:snow_lichen")

# ------------------------------------------------------------------------------------------------------- the night shift
if "night" in PARTS:
    cull()
    lines += [f"cmd tp @a {FAR + 3000} 200 {FAR}", "wait 20", "goto frostbound:gift_tundra 22", "wait 100",
              "cmd gamemode creative @a", "cmd time set 256000"]
    land()
    sprint(1500, 240)
    say("natural night spawns, day 11")
    count(*LEGION, "minecraft:zombie", "minecraft:creeper", "minecraft:stray")
    cull()
    lines.append("cmd time set 40000")
    sprint(1500, 240)
    say("natural night spawns inside the grace days (Legion should be absent)")
    count(*LEGION, "minecraft:zombie", "minecraft:creeper", "minecraft:stray")

# ------------------------------------------------------------------------------------------------------- blizzard waves
if "blizzard" in PARTS:
    cull()
    lines += ["cmd gamerule spawn_mobs false", "cmd time set 256000", "cmd gamemode survival @a", "cmd frostbound blizzard start"]
    sprint(900, 120)
    say("blizzard waves")
    count(*LEGION, "minecraft:stray")
    lines += ["cmd frostbound blizzard stop"]
    cull()

# ----------------------------------------------------------------------------------------------------------- day patrols
if "patrol" in PARTS:
    lines += ["cmd time set 246000", "cmd weather rain 1000000"]
    sprint(7000, 320)
    say("day patrols under an overcast sky")
    count(*LEGION)
    cull()
    lines += ["cmd weather clear 1000000"]

# --------------------------------------------------------------------------------------------------------- riding
if "riding" in PARTS:
    lines += ["cmd gamemode survival @a", "cmd tp @a 0 231 0 0 10", "wait 80", "cmd fill -6 229 -6 6 229 60 minecraft:snow_block", "wait 20", "cmd tp @a 0 230 0 0 10",
              "cmd summon frostbound:sled 0 230 2 {Rotation:[0f,0f]}", "wait 10", "cmd ride @p mount @e[type=frostbound:sled,limit=1]", "wait 5", "hold up"]
    lines += ["wait 50", "shot v_sled"]
    say("sled after 50 ticks of W (started at z=2)")
    lines += ["cmd data get entity @e[type=frostbound:sled,limit=1] Pos", "hold none", "cmd ride @p dismount", "cmd kill @e[type=frostbound:sled]",
              "cmd tp @a 0 230 0 0 10", 'cmd summon frostbound:reindeer 0 230 2 {Tame:1b,equipment:{saddle:{id:"minecraft:saddle"}},Rotation:[0f,0f]}', "wait 10",
              "cmd ride @p mount @e[type=frostbound:reindeer,limit=1]", "wait 5", "cmd rotate @p 0 5", "wait 5", "hold up", "wait 30", "shot v_reindeer_ride", "cmd data get entity @p Rotation"]
    say("reindeer after 30 ticks of W (started at z=2)")
    lines += ["cmd data get entity @e[type=frostbound:reindeer,limit=1] Pos", "hold none", "cmd ride @p dismount", "cmd gamemode creative @a", "cmd fill -6 229 -6 6 229 60 minecraft:air"]
    cull()

# --------------------------------------------------------------------------------------------------------------- goblins
if "goblins" in PARTS:
    lines += ["cmd gamemode creative @a", "cmd gamerule spawn_mobs true", "cmd time set 246000", "goto frostbound:candy_cane_canyon 10", "wait 160"]
    land()
    sprint(3000, 200)
    say("goblins in the candy canyon by day")
    count("snowball_goblin")
    cull()

lines += ["cmd gamerule spawn_mobs false", "cmd gamerule mob_drops true", "cmd gamemode spectator @a", "quit"]

out = os.path.join(os.path.dirname(__file__), "..", "current.txt")
with open(out, "w", encoding="utf-8", newline="\n") as f:
    f.write("# generated by scenes/m4_verify.py\n" + "\n".join(lines) + "\n")
print(f"wrote {len(lines)} steps to {os.path.normpath(out)}")
