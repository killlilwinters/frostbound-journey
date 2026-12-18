"""Milestone 1 showcase: a small winter diorama built from the first Frostbound blocks.

Writes tools/autoshot/current.txt for the `runAutoshot` Gradle task.
World: flat snowy world (snow surface at y=-60), so ground placements are at y=-59.
"""
import os

G = -59  # first air block above the snow surface
F = "frostbound:"
cmds: list[str] = []


def c(s: str) -> None:
    cmds.append("cmd " + s)


def setb(x, y, z, b):
    c(f"setblock {x} {y} {z} {b}")


def fill(x1, y1, z1, x2, y2, z2, b, mode=""):
    c(f"fill {x1} {y1} {z1} {x2} {y2} {z2} {b} {mode}".strip())


# --- clean slate ----------------------------------------------------------------------------
c("gamemode spectator @a")
c("weather clear")
c("time set 3000")
# (flat world: everything above the snow is already air)
fill(-30, G - 1, -30, 30, G - 1, 40, "snow_block")

# --- backdrop: a row of snowy spruces + a gingerbread cliff -----------------------------------
for x in range(-18, 19, 5):
    z = -14 - (abs(x) % 3)
    setb(x, G - 1, z, "dirt")
    c(f"place feature minecraft:spruce {x} {G} {z}")
fill(-16, G, -9, -9, G + 3, -8, F + "gingerbread_stone")
fill(-16, G + 4, -9, -9, G + 4, -8, F + "icing_snow")
fill(-14, G + 1, -7, -10, G + 1, -7, F + "gingerbread_bricks")
for x, b in [(-15, "red"), (-13, "lime"), (-11, "purple"), (-10, "yellow")]:
    setb(x, G + 2, -7, F + b + "_gumdrop_block")

# --- candy cane arch (2 deep) ----------------------------------------------------------------
for z in (-5, -4):
    for y in range(G, G + 5):
        setb(-3, y, z, F + "candy_cane_block")
        setb(3, y, z, F + "candy_cane_block")
    for x, y in [(-2, G + 5), (2, G + 5), (-1, G + 6), (0, G + 6), (1, G + 6)]:
        setb(x, y, z, F + "candy_cane_block")

# --- peppermint trees --------------------------------------------------------------------------
def peppermint_tree(x, z, h):
    for y in range(G, G + h):
        setb(x, y, z, F + "peppermint_log")
    top = G + h
    fill(x - 2, top - 2, z - 2, x + 2, top - 1, z + 2, F + "peppermint_leaves", "keep")
    fill(x - 1, top, z - 1, x + 1, top, z + 1, F + "peppermint_leaves", "keep")
    setb(x, top + 1, z, F + "peppermint_leaves")
    for dx, dz in [(-2, -2), (2, -2), (-2, 2), (2, 2)]:
        setb(x + dx, top - 1, z + dz, "air")


peppermint_tree(-8, -2, 6)
peppermint_tree(-12, 2, 5)

# --- solstice crystal spires --------------------------------------------------------------------
for (x, z, h, col) in [(7, -3, 6, "ice"), (8, -2, 4, "ruby"), (6, -2, 3, "emerald"), (8, -4, 2, "gold"),
                        (10, 0, 3, "gold"), (11, -1, 5, "emerald"), (9, 1, 2, "ruby")]:
    fill(x, G, z, x, G + h - 1, z, F + col + "_solstice_crystal_block")

# --- aurora star showcase: ore vein + forged block on a pedestal ---------------------------------
setb(4, G, 3, F + "aurora_star_ore")
setb(5, G, 4, F + "deepslate_aurora_star_ore")
setb(6, G, 3, F + "aurora_star_ore")
setb(5, G, 2, "polished_deepslate")
setb(5, G + 1, 2, F + "aurora_star_block")
setb(5, G + 2, 2, F + "cryo_glowstone")

# --- gift pile -------------------------------------------------------------------------------------
for (x, y, z, col) in [(-2, G, 3, "red"), (-1, G, 5, "green"), (1, G, 4, "blue"), (0, G, 2, "gold"),
                        (1, G + 1, 4, "red"), (-4, G, 6, "gold"), (2, G, 6, "green")]:
    setb(x, y, z, F + col + "_gift_block")

# --- floating clouds -------------------------------------------------------------------------------
fill(-6, G + 11, -8, -2, G + 11, -6, F + "cloud_block")
fill(-5, G + 12, -8, -3, G + 12, -7, F + "cloud_block")
fill(4, G + 13, -10, 7, G + 13, -9, F + "cloud_block")

# --- lineup of every block, south of the diorama ----------------------------------------------------
row1 = ["aurora_star_ore", "deepslate_aurora_star_ore", "aurora_star_block", "red_gift_block",
        "green_gift_block", "blue_gift_block", "gold_gift_block", "peppermint_log", "peppermint_planks",
        "peppermint_leaves", "candy_cane_block", "gingerbread_stone"]
row2 = ["gingerbread_bricks", "icing_snow", "red_gumdrop_block", "lime_gumdrop_block", "purple_gumdrop_block",
        "yellow_gumdrop_block", "ruby_solstice_crystal_block", "emerald_solstice_crystal_block",
        "ice_solstice_crystal_block", "gold_solstice_crystal_block", "cryo_glowstone", "cloud_block"]
for i, b in enumerate(row1):
    setb(-11 + i * 2, G, 30, F + b)
for i, b in enumerate(row2):
    setb(-11 + i * 2, G, 33, "polished_deepslate")
    setb(-11 + i * 2, G + 1, 33, F + b)

# --- shots -----------------------------------------------------------------------------------------
steps = cmds + [
    "wait 40",
    "cmd tp @a 0.5 -53.5 13.5 180 16",
    "hud off",
    "wait 140",
    "shot m1_diorama_day",
    "cmd tp @a 7.5 -56.5 7.5 200 12",
    "wait 80",
    "shot m1_closeup_crystals_gifts",
    "cmd tp @a 0.5 -55.0 23.5 0 22",
    "wait 80",
    "shot m1_block_lineup",
    "cmd time set 18000",
    "cmd tp @a 0.5 -53.5 13.5 180 16",
    "wait 100",
    "shot m1_diorama_night",
    "wait 10",
    "quit",
]

out = os.path.join(os.path.dirname(__file__), "..", "current.txt")
with open(out, "w", encoding="utf-8", newline="\n") as f:
    f.write("# generated by scenes/m1_materials.py\n" + "\n".join(steps) + "\n")
print(f"wrote {len(steps)} steps -> {os.path.abspath(out)}")
