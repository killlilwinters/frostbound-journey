"""The comparison with the concept art, part one: every biome from where its picture was painted, in the same light.

Writes tools/autoshot/current.txt for `runAutoshot -Pworld=...`, a world with the seed frostbound2026 and untouched land.
Concept numbers can be given on the command line. Pictures: run/screenshots/gate_<number>.png
"""
import os
import sys

DAY, NIGHT = 5000, 16500
# number: biome, time, what the picture is about, how far away and how high the camera stands
SCENES = {
    "01": ("frozen_toybox_valley", DAY, "toy_block_b", 18, 5),
    "02": ("shattered_ornament_peaks", NIGHT, "ornament_cap", 34, 0),
    "04": ("candy_cane_canyon", DAY, "peppermint_log", 9, 1),
    "05": ("solstice_crystal_caverns", DAY, "mirror_ice", 12, 5),
    "07": ("clockwork_frostwood_gorge", DAY, "steam_vent", 14, 3),
    "14": ("gingerbread_canyon", DAY, "hot_cocoa", 13, 5),
    "23": ("candy_cane_canyon", DAY, "cherry_syrup_ice", 22, 8),
    "32": ("starlight_tinsel_canopy", NIGHT, "gold_tinsel_vine", 14, -7),
    "33": ("midnight_astral_snowfield", NIGHT, "prism_crystal_block", 16, 6),
    "29": ("aurora_glacier", NIGHT, "ice_lantern", 22, 6),
    "11": ("gift_tundra", DAY, "ice_lantern", 13, 4),
    "18": ("gift_tundra", DAY, "red_gift_block", 6, 2),
}
# the middle of a large one of each, from tools/worldgen/terrain_map.sh 16384,64 (seed frostbound2026)
PLACES = {"frozen_toybox_valley": (-512, 6272), "shattered_ornament_peaks": (6272, -6848), "candy_cane_canyon": (768, 4480),
          "clockwork_frostwood_gorge": (1408, -5760), "gingerbread_canyon": (-1920, -768), "starlight_tinsel_canopy": (-4224, 7232),
          "midnight_astral_snowfield": (5248, 7744), "aurora_glacier": (1152, -3392), "gift_tundra": (2048, -3840)}
lines = ["cmd gamemode spectator @a", "cmd frostbound state cursed", "cmd difficulty peaceful", "cmd gamerule advance_time false", "cmd weather clear 1000000", "hud off"]
biome = None
for number in sys.argv[1:] or SCENES:
    place, time, block, back, up = SCENES[number]
    if place != biome:
        x, z = PLACES.get(place, (0, 0))
        lines += [f"cmd tp @a {x} {150 if 'peaks' in place else 90} {z}" if x else f"goto frostbound:{place} 24", "wait 460"]
        biome = place
    lines += [f"cmd time set {time}", f"frame frostbound:{block} 90 {back} {up}", "wait 200", f"shot gate_{number}"]
lines += ["wait 20", "quit"]
with open(os.path.join(os.path.dirname(__file__), "..", "current.txt"), "w", newline="\n") as f:
    f.write("\n".join(lines) + "\n")
print(len(lines), "steps")
