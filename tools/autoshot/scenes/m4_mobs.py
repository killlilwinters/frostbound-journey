"""Milestone 4 creatures: wildlife and golems by day, the Frost Legion by night, the crypt guard, and a live skirmish.

Writes tools/autoshot/current.txt for `runAutoshot -Pworld=frostbound_dev` (flat snow, surface y=-60).
"""
import os

G = -59
lines = ["cmd gamemode spectator @a", "cmd weather clear 1000000", "cmd gamerule advance_time false",
         "cmd gamerule spawn_mobs false", "cmd difficulty normal", "cmd gamerule mob_drops false", "hud off"]


STILL = 'attributes:[{id:"minecraft:movement_speed",base:0.0d}]'   # NoAI mobs never count as on the ground, so reindeer would leap


def mob(kind, x, z, yaw=0, extra="", y=G, ai=False, still=False):
    pose = [] if ai else [STILL] if still else ["NoAI:1b"]
    tags = [f"Rotation:[{yaw}f,0f]", "PersistenceRequired:1b", "Silent:1b"] + pose + ([extra] if extra else [])
    lines.append(f"cmd summon frostbound:{kind} {x} {y} {z} {{{','.join(tags)}}}")


def hold(item):
    return f'equipment:{{mainhand:{{id:"{item}"}}}}'


def shot(name, x, y, z, yaw=180, pitch=6, wait=30):
    lines.extend([f"cmd tp @a {x} {y} {z} {yaw} {pitch}", f"wait {wait}", f"shot {name}"])


def stage(x0, z0, time, half=14, trees=True):
    lines.extend([f"cmd time set {time}", f"cmd tp @a {x0} {G + 3} {z0 + 10} 180 6", "wait 100",
                  f"cmd kill @e[type=!player,x={x0},y={G},z={z0},distance=..60]", "cmd kill @e[type=item]",
                  f"cmd fill {x0 - half} {G} {z0 - 12} {x0 + half} {G + 6} {z0 + 12} minecraft:air",
                  f"cmd fill {x0 - half} {G - 1} {z0 - 12} {x0 + half} {G - 1} {z0 + 12} minecraft:snow_block"])
    if trees:
        for i, x in enumerate(range(x0 - half, x0 + half + 1, 4)):
            z = z0 - 9 - i % 2 * 2
            lines.extend([f"cmd setblock {x} {G - 1} {z} minecraft:dirt", f"cmd place feature minecraft:spruce {x} {G} {z}"])


# ------------------------------------------------------------------------------------------------- wildlife and golems
X, Z = 4000, 0
stage(X, Z, 3500)
for i, x in enumerate((X - 10, X - 7, X - 4, X + 2, X + 7, X + 10)):
    lines.append(f"cmd setblock {x} {G} {Z - 4 + i % 3} frostbound:{'snow_lichen' if i % 2 else 'frosted_fern'}")
mob("reindeer", X - 8, Z - 2, 25, 'Tame:1b,equipment:{saddle:{id:"minecraft:saddle"}}', still=True)
mob("reindeer", X - 5, Z - 0.5, -20, "RedNose:1b", still=True)
mob("reindeer", X - 6.3, Z + 2, 40, "Age:-24000", still=True)
mob("festive_llama", X - 1.8, Z - 1.5, 15, "Tame:1b,ChestedHorse:1b", still=True)
mob("festive_llama", X + 0.3, Z + 0.4, -25, still=True)
mob("festive_snow_golem", X + 3, Z, -10)
mob("nutcracker_golem", X + 6, Z - 1.5, -15)
lines.append(f"cmd summon frostbound:sled {X + 9} {G} {Z + 0.5} {{Rotation:[-60f,0f]}}")
lines.append(f"cmd setblock {X + 3} {G} {Z - 3} frostbound:carved_holiday_pumpkin[facing=south]")
lines.append("wait 60")
shot("m4_wildlife", X + 0.5, G + 0.6, Z + 8.5, 180, 4)
shot("m4_reindeer", X - 5.5, G + 0.5, Z + 5, 170, 4)
shot("m4_llamas", X - 0.6, G + 0.4, Z + 4.4, 180, 2)
shot("m4_golems", X + 5.2, G + 0.6, Z + 5, 185, 2)

# ---------------------------------------------------------------------------------------------------- the Legion at dusk
X = 4100
stage(X, Z, 13200)
for x in (X - 9, X + 9):
    lines.extend([f"cmd setblock {x} {G} {Z + 1} minecraft:soul_campfire"])
mob("ice_walker", X - 7, Z - 0.5, 12, hold("frostbound:icicle_blade"))
mob("ice_archer", X - 4.6, Z - 1, 8, hold("frostbound:crystalline_bow"))
mob("frost_wraith", X - 2.2, Z - 1, 5, y=G + 0.5)
mob("snowball_goblin", X - 0.4, Z + 1.5, 0)
mob("frost_pillager", X + 1.8, Z - 0.5, -8, hold("frostbound:frost_repeater"))
mob("frost_pillager", X + 3.6, Z - 1.5, -8, hold("frostbound:frost_repeater"))
mob("frost_brute", X + 6.6, Z - 1, -14)
lines.append("wait 60")
shot("m4_legion", X, G + 0.6, Z + 8, 180, 3)
shot("m4_legion_left", X - 4.8, G + 0.5, Z + 4, 180, 3)
shot("m4_legion_right", X + 4.2, G + 0.6, Z + 5, 180, 1)
shot("m4_goblin", X - 0.4, G - 0.7, Z + 4, 180, 5)

# ----------------------------------------------------------------------------------------------------------- the crypt
X = 4200
stage(X, Z, 18000, trees=False)
lines.extend([f"cmd fill {X - 7} {G - 1} {Z - 8} {X + 7} {G + 6} {Z + 9} minecraft:stone_bricks",
              f"cmd fill {X - 6} {G} {Z - 7} {X + 6} {G + 5} {Z + 8} minecraft:air",
              f"cmd fill {X - 6} {G - 1} {Z - 7} {X + 6} {G - 1} {Z + 8} minecraft:deepslate_tiles"])
for x in (X - 5, X + 5):
    lines.extend([f"cmd setblock {x} {G + 5} {Z - 3} minecraft:soul_lantern[hanging=true]", f"cmd setblock {x} {G} {Z - 6} minecraft:packed_ice",
                  f"cmd setblock {x} {G + 1} {Z - 6} minecraft:soul_lantern", f"cmd setblock {x} {G + 5} {Z + 4} minecraft:soul_lantern[hanging=true]",
                  f"cmd fill {x} {G} {Z - 7} {x} {G + 4} {Z - 7} minecraft:blue_ice"])
for x in (X - 2, X + 2):
    lines.append(f"cmd setblock {x} {G + 5} {Z + 1} minecraft:soul_lantern[hanging=true]")
for x, y, z in ((X - 3, G + 4, Z + 3), (X + 3, G + 4, Z + 3), (X, G + 4, Z + 2)):
    lines.append(f"cmd setblock {x} {y} {z} minecraft:light[level=15]")
mob("undead_iceman", X - 3.6, Z - 1, 20, hold("minecraft:iron_sword"))
mob("labyrinth_warden", X, Z - 2.5, 0)
mob("undead_ice_archer", X + 3.6, Z - 1, -20, hold("frostbound:crystalline_bow"))
lines.append("wait 60")
shot("m4_crypt", X, G + 0.8, Z + 4.6, 180, 3)
shot("m4_warden", X + 1.6, G + 0.8, Z + 1.4, 158, 0)

# -------------------------------------------------------------------------------------------------------- a real fight
X = 4300
stage(X, Z, 12800)
for dx, dz, yaw in ((-5, -1, -90), (-6, 2, -90)):
    mob("nutcracker_golem", X + dx, Z + dz, yaw, ai=True)
mob("festive_snow_golem", X - 7.5, Z, -90, ai=True)
for dx, dz in ((3, -2), (4, 0), (3, 2), (6, 1)):
    mob("ice_walker", X + dx, Z + dz, 90, hold("frostbound:icicle_blade"), ai=True)
mob("frost_brute", X + 7, Z - 1, 90, ai=True)
mob("frost_pillager", X + 8, Z + 2, 90, hold("frostbound:frost_repeater"), ai=True)
lines.extend([f"cmd tp @a {X} {G + 1.2} {Z + 9} 180 8", "wait 40", "shot m4_skirmish_a", "wait 25", "shot m4_skirmish_b", "wait 30", "shot m4_skirmish_c",
              "wait 40", "shot m4_skirmish_d"])

# ------------------------------------------------------------------------------------------------------------- in the saddle
X = 4400
stage(X, Z, 1500, half=22)
lines += [f"cmd kill @e[type=!player,x={X},y={G},z={Z},distance=..60]", "cmd gamemode survival @a", "cmd effect give @a minecraft:resistance infinite 5 true",
          "cmd item replace entity @a armor.head with frostbound:santa_hat"]


def ride(x, z, yaw, summon, kind):
    lines.extend(["hold none", "cmd ride @p dismount", f"cmd tp @a {x} {G} {z} {yaw} 8", "wait 20", f"cmd summon frostbound:{summon}", "wait 8",
                  f"cmd ride @p mount @e[type=frostbound:{kind},limit=1,sort=nearest]", f"cmd rotate @p {yaw} 8", "wait 5"])


DEER = 'reindeer {x} {y} {z} {{Tame:1b,Silent:1b,RedNose:{red}b,equipment:{{saddle:{{id:"minecraft:saddle"}}}},Rotation:[{yaw}f,0f]}}'
ride(X + 18, Z + 4, 90, DEER.format(x=X + 17, y=G, z=Z + 4, yaw=90, red=1), "reindeer")
lines += ["wait 10", "shot m4_ride_view", "view back", "hold up", "wait 12", "shot m4_ride_a", "hold up jump", "wait 14", "hold up", "wait 3", "shot m4_ride_leap", "wait 6",
          "shot m4_ride_b", "view front", "wait 5", "shot m4_ride_front", "view first", "hold none", "wait 10"]
ride(X + 18, Z + 7, 90, f"sled {X + 17} {G} {Z + 7} {{Rotation:[90f,0f]}}", "sled")
lines += ["view back", "hold up", "wait 22", "shot m4_sled_a", "view front", "wait 6", "shot m4_sled_b", "view first", "hold none", "cmd ride @p dismount",
          "cmd item replace entity @a armor.head with minecraft:air", "cmd gamemode spectator @a", "cmd gamerule mob_drops true", "quit"]

out = os.path.join(os.path.dirname(__file__), "..", "current.txt")
with open(out, "w", encoding="utf-8", newline="\n") as f:
    f.write("# generated by scenes/m4_mobs.py\n" + "\n".join(lines) + "\n")
print(f"wrote {len(lines)} steps to {os.path.normpath(out)}")
