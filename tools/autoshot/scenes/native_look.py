"""Close-ups that show whether models join, sit straight and look like Minecraft: a set of props, a wild vault and wild pipes.

Usage: native_look.py x,z cx cy cz (the vault chamber relative to the castle, 70 -5 126)
Writes tools/autoshot/current.txt for `runAutoshot -Pworld=frostbound_m2`; x,z should be unexplored land
"""
import os
import sys

X, Z = map(int, sys.argv[1].split(","))
CORNER = (int(sys.argv[2]), int(sys.argv[3]), int(sys.argv[4]))       # vault chamber relative to the "origin" marker
lines = ["cmd gamemode spectator @a", "cmd weather clear 1000000", "cmd gamerule advance_time false", "cmd gamerule spawn_mobs false",
         "cmd difficulty normal", "hud off", "cmd time set 242500", f"cmd tp @a {X} 200 {Z}", "wait 160"]


def shot(name, x, y, z, yaw, pitch, at, wait=40):
    lines.extend([f"cmd execute {at} run tp @a ~{x:g} ~{y:g} ~{z:g} {yaw} {pitch}", f"wait {wait}", f"shot {name}"])


# props on a stage in the sky
P = "minecraft:stone_bricks"
B = [f"fill {X-9} 219 {Z-3} {X+12} 219 {Z+4} {P}", f"fill {X-9} 220 {Z+4} {X+12} 224 {Z+4} {P}", f"fill {X-6} 221 {Z+4} {X-4} 223 {Z+4} minecraft:packed_ice",
     f"fill {X-5} 221 {Z+4} {X-5} 222 {Z+4} frostbound:cracked_glacial_wall",
     f"setblock {X-8} 222 {Z+3} frostbound:war_banner[facing=north]", f"setblock {X-2} 220 {Z+3} frostbound:outpost_vault_chest[side=middle]",
     f"setblock {X+1} 220 {Z+3} frostbound:weapon_rack[facing=north,right=true]", f"setblock {X+2} 220 {Z+3} frostbound:weapon_rack[facing=north,left=true,right=false]"]
B[-2:] = [f"setblock {X+1} 220 {Z+3} frostbound:weapon_rack[facing=north,left=true]{{Items:[{{Slot:0b,id:\"minecraft:iron_sword\",count:1}},{{Slot:1b,id:\"minecraft:diamond_sword\",count:1}}]}}",
          f"setblock {X+2} 220 {Z+3} frostbound:weapon_rack[facing=north,right=true]{{Items:[{{Slot:0b,id:\"minecraft:iron_axe\",count:1}},{{Slot:1b,id:\"minecraft:stone_sword\",count:1}}]}}"]
B += [f"setblock {X+4} 220 {Z+1} frostbound:ice_ballista[facing=north,phase=3]", f"setblock {X+6} 220 {Z+4} frostbound:ice_dart_trap[facing=north,phase=3]",
      f"setblock {X+6} 219 {Z+1} frostbound:frost_spike_trap[phase=1]", f"setblock {X+7} 219 {Z+1} frostbound:frost_spike_trap[phase=3]",
      f"setblock {X+7} 220 {Z+3} frostbound:vault_key_pedestal"]
for dx, dy, state in ((9, 0, "axis=y"), (9, 1, "axis=y,bend=down_east"), (10, 1, "axis=x"), (11, 1, "axis=x,bend=up_west"), (11, 2, "axis=y")):
    B.append(f"setblock {X+dx} {220+dy} {Z+2} frostbound:brass_pipe[{state}]")
B += [f"setblock {X+11} 223 {Z+2} frostbound:steam_vent", f"setblock {X+9} 220 {Z} frostbound:brass_pipe[axis=z,bend=north_east]", f"setblock {X+10} 220 {Z} frostbound:brass_pipe[axis=x]"]
lines += ["cmd " + c for c in B] + ["wait 30"]
stage = f"positioned {X} 220 {Z}"
shot("look_props_a", -3, 0.6, -2.6, 0, 6, stage, 60)
shot("look_props_b", 7, 1.2, -4.2, 0, 14, stage)
shot("look_rack", 1.7, 0.3, 0.6, -8, 12, stage)
shot("look_chest", -2.6, 0.5, 0.2, -18, 14, stage)

# a row of the brighter blocks, to see them in one light
ROW = ("red_gift_block", "blue_gift_block", "toy_block_a", "toy_block_b", "red_ornament_glass", "gold_ornament_glass", "red_candy_block", "lime_gumdrop_block",
       "candy_cane_block", "peppermint_log", "ruby_solstice_crystal_block", "ice_solstice_crystal_block", "cryo_glowstone", "runic_deepslate", "aurora_star_block",
       "aurora_star_ore", "brass_block", "ornament_cap", "gingerbread_bricks", "chocolate_bricks", "wafer_block", "red_toy_planks", "gold_veined_ice", "prism_crystal_block")
lines += [f"cmd setblock {X - 9 + i % 12} {225 + i // 12} {Z + 4} frostbound:{b}" for i, b in enumerate(ROW)]
shot("look_blocks", -3, 4.6, -2.6, 0, 2, stage)

lines += ["struct frostbound:frost_raider_outpost 60 60", "wait 900"]
origin = "at @e[type=minecraft:marker,tag=origin]"


def vault(name, x, y, z, yaw, pitch, wait=60):
    shot(name, x + CORNER[0], y + CORNER[1], z + CORNER[2], yaw, pitch, origin, wait)


vault("look_vault", 11.5, 3.6, 10.6, 0, 5, 100)
vault("look_vault_chest", 11.5, 4.2, 14.2, 0, 4)
vault("look_vault_side", 13.5, 3.4, 10.4, 60, 6)
vault("look_vault_back", 9.6, 5.2, 19.4, -20, 8)
shot("look_castle", 0, 0, 0, 0, 0, "at @e[type=minecraft:marker,tag=gate]")
lines[-3] = "cmd execute at @e[type=minecraft:marker,tag=gate] run tp @a ^9 ^4 ^40 facing ~ ~11 ~"
lines += ["near frostbound:war_banner 90 6 0 front", "wait 60", "shot look_banner"]
for biome in ("candy_cane_canyon", "frozen_toybox_valley"):
    lines += [f"goto frostbound:{biome} 36", "wait 300", f"shot look_{biome}"]
lines += ["goto frostbound:clockwork_frostwood_gorge 20", "wait 300", "shot look_gorge", "near frostbound:steam_vent 90 7 1 front", "wait 60", "shot look_pipe_wild_a",
          "near frostbound:steam_vent 90 14 5 45", "wait 60", "shot look_pipe_wild_b", "wait 5", "quit"]
with open(os.path.join(os.path.dirname(__file__), "..", "current.txt"), "w") as f:
    f.write("\n".join(lines) + "\n")
print(len(lines), "steps")
