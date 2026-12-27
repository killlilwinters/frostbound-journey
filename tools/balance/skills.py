"""What the winter skills cost, and what one player of four earns on the way to the Frost King. Python 3.13 -I.

The prices and what a creature leaves are read from the code. How many of each a group meets is an estimate, written down in JOURNEY so that it can be argued with.
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
CODE = ROOT / "src/main/java/dev/frostbound"
PLAYERS = 4
BRANCH, OPENS = 2, 2            # the fork lies before the third column; two ranks open what comes next


def xp(level):
    """All the experience from nothing up to this level."""
    if level <= 16:
        return level * level + 6 * level
    if level <= 31:
        return round(2.5 * level * level - 40.5 * level + 360)
    return round(4.5 * level * level - 162.5 * level + 2220)


def skills():
    """[path][place] = (name, prices), in the order of the enum: the root, then the two lanes of four."""
    text = (CODE / "skill/WinterSkill.java").read_text(encoding="utf8")
    paths = {}
    for name, path, numbers in re.findall(r"^    ([A-Z_]+)\(Path\.([A-Z]+), ([\d, ]+)\)[,;]", text, re.M):
        paths.setdefault(path, []).append((name, [int(n) for n in numbers.split(",")][2:]))
    return paths


def worth(name):
    """What the creature of this class leaves."""
    found = next(CODE.rglob(name + ".java")).read_text(encoding="utf8")
    return int(re.search(r"xpReward = (\d+)", found)[1])


# what the whole group of four does: how often, and what one of it leaves
JOURNEY = {
    "The first days (coal, iron, food, monsters at night)": [(250, 1), (300, .7), (200, .35), (110, 5), (60, 2)],
    "Caves and ore (redstone, lapis, diamonds, their monsters)": [(120, 3), (60, 3.5), (45, 5), (160, 5)],
    "Aurora Star ore": [(90, 2.5)],
    "Storm nights and patrols": [(260, 5), (25, "FrostWraith")],
    "Four outposts": [(70, "FrostPillager"), (80, 5), (5, "FrostBrute"), (4, "LabyrinthWarden")],
    "Raids on a village": [(35, 5), (6, "FrostPillager"), (6, "Lobber"), (4, "Rimehorn")],
    "The ghost ship": [(16, "FrostCorsair"), (1, "FrostPirateCaptain")],
    "Sweet lands, graves, presents, the Works": [(45, "SnowballGoblin"), (25, "RimeWeaver"), (12, "GiftMimic"), (2, "GoblinForeman"), (1, "GlacialForeman"), (15, "BuriedOne")],
    "The cathedral": [(25, "WeepingFrostStatue"), (1, "FallenArchDeacon")],
    "The Nether of ice": [(40, "IceBlaze"), (60, 5), (150, 3.5)],
    "The Citadel": [(70, 5), (30, "FrostPillager"), (5, "FrostBrute"), (1, "GildedWarden"), (4, "PermafrostPylon"), (1, "FrostKing")],
    "Animals, trades, bottles from chests": [(260, 2), (350, 4.5), (70, 7)],
}
FEATS = 5 * 100                 # five advancements of the story, a hundred for everybody
ENCHANTING = 3 * (xp(30) - xp(27)) + 6 * xp(8)      # three great enchantments, and a few small ones and repairs


def main():
    paths = skills()
    whole = cheapest = 0
    print("Costs, in levels and in experience from level nothing:")
    for path, row in paths.items():
        root, lanes = row[0], (row[1:5], row[5:9])
        every = lambda some: sum(sum(xp(p) for p in prices) for _, prices in some)
        total = every(row)
        ends = []
        for lane in lanes:
            way = root[1][:OPENS] + lane[0][1][:OPENS] + [p for _, prices in lane[1:] for p in prices]
            ends.append((sum(way), sum(map(xp, way))))
        whole += total
        cheapest = max(cheapest, max(e[1] for e in ends))
        print(f"  {path:8} root {every([root]):5}  lanes " + " ".join(f"{every(lane[:1]):5}" for lane in lanes) + "  branches " + " ".join(f"{every(lane[1:]):5}" for lane in lanes)
              + f"  all {total:5}   shortest way to an end: {ends[0][0]} levels, {ends[0][1]} experience")
    most = whole - sum(sum(sum(xp(p) for p in prices) for _, prices in row[6:9]) for row in paths.values())
    print(f"The whole tree {whole}; what one player can know at most, with one branch of every path, {most}.")

    print(f"\nEarned by one of {PLAYERS}, over the whole journey:")
    income = FEATS
    for what, things in JOURNEY.items():
        each = sum(n * (worth(w) if isinstance(w, str) else w) for n, w in things) / PLAYERS
        income += each
        print(f"  {each:6.0f}  {what}")
    print(f"  {FEATS:6}  Advancements of the story\n  {income:6.0f}  together; enchanting and mending take about {ENCHANTING}")
    left = income - ENCHANTING
    roots = [sum(xp(p) for p in row[0][1][:2]) for row in paths.values()]
    print(f"  {left:6.0f}  left for skills = {left / whole:.0%} of the tree = {left / cheapest:.1f} ends."
          f" One end ({cheapest}) and two ranks of every other root ({sum(roots[1:])}) leave {left - cheapest - sum(roots[1:]):.0f}.")
    print(f"  Together the four can buy {PLAYERS * left / whole:.0%} of the tree.")


if __name__ == "__main__":
    main()
