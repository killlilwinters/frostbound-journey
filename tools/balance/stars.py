"""How many Aurora Stars the world gives and what the portal costs, counted from the data the game itself loads. Python 3.13 -I.

Prints the average yield of every source, and plays ten thousand groups to see how many outposts they need before the smallest frame stands.
"""
import gzip
import json
import random
from pathlib import Path

DATA = Path(__file__).resolve().parents[2] / "src/main/resources/data/frostbound"
STARS = {"frostbound:raw_aurora_star": 1, "frostbound:aurora_star_ingot": 1, "frostbound:aurora_star_block": 9}
BONUS = json.loads((DATA / "loot_table/blocks/aurora_star_ore.json").read_text())["pools"][0]["entries"][0]["children"][1]["modifier"][0]["parameters"]["probability"]
FRAME, EYES = 10 * 9, 3              # ten blocks: the smallest frame, 4 by 5, without its corners; and six Eyes of the Solstice to find the Spark with


def between(value):
    if isinstance(value, dict):
        return value.get("min", 0), value.get("max", 0)
    return value, value


def table(name):
    return json.loads((DATA / "loot_table" / (name + ".json")).read_text(encoding="utf8"))


def mean(name):
    """Stars in an average roll of a loot table."""
    total = 0
    for pool in table(name).get("pools", []):
        weight = sum(e.get("weight", 1) for e in pool["entries"])
        stars = 0
        for entry in pool["entries"]:
            each = STARS.get(entry.get("name"), 0)
            if entry["type"].endswith("loot_table") and str(entry.get("value", "")).startswith("frostbound:"):
                each = mean(entry["value"].split(":")[1])
            modifiers = entry.get("modifier", [])
            for m in modifiers if isinstance(modifiers, list) else [modifiers]:
                if m["type"].endswith("set_count"):
                    each *= sum(between(m["count"])) / 2
            stars += each * entry.get("weight", 1) / weight
        chance = 1
        for term in (pool.get("condition") or {}).get("terms", [pool.get("condition") or {}]):
            chance *= term.get("unenchanted_chance", term.get("chance", 1))
        total += stars * chance * sum(between(pool["rolls"])) / 2
    return total


def ores():
    raw = gzip.decompress((DATA / "structure/frost_outpost/glacial_mine.nbt").read_bytes())
    # The palette is a list of names in order; count the cells that point at an ore.
    import struct
    at = 3

    def read(kind):
        nonlocal at
        if kind in (1, 2, 3, 4, 5, 6):
            size = (1, 2, 4, 8, 4, 8)[kind-1]
            value = struct.unpack_from(">" + "bhiqfd"[kind-1], raw, at)[0]
            at += size
            return value
        if kind == 8:
            n = struct.unpack_from(">H", raw, at)[0]
            at += 2 + n
            return raw[at-n:at].decode()
        if kind == 9:
            item, n = struct.unpack_from(">bi", raw, at)
            at += 5
            return [read(item) for _ in range(n)]
        out = {}
        while kind := read(1):
            key = read(8)
            out[key] = read(kind)
        return out

    root = read(10)
    named = {i for i, s in enumerate(root["palette"]) if s.get("id", s.get("Name")).endswith("aurora_star_ore")}
    return sum(b["state"] in named for b in root["blocks"])


def outpost(rng, ore, fortune):
    """The drift under one outpost, its vault, its warden and the brute at its gate."""
    stars = ore + sum(rng.random() < BONUS for _ in range(ore * fortune))
    return stars + rng.randint(2, 4) + rng.randint(1, 2) + (rng.random() < .15)


def main():
    ore, rng = ores(), random.Random(1)
    print(f"The smallest portal: {FRAME} stars for ten blocks and {EYES} for six eyes to find the Spark. One drift holds {ore} ores.")
    for fortune in range(4):
        needed = []
        for _ in range(10000):
            stars = n = 0
            while stars < FRAME + EYES:
                stars += outpost(rng, ore, fortune)
                n += 1
            needed.append(n)
        average = sum(outpost(rng, ore, fortune) for _ in range(2000)) / 2000
        print(f"  Fortune {fortune}: {average:5.1f} stars from an outpost; outposts needed: " + ", ".join(f"{n} in {needed.count(n)/100:.0f}%" for n in sorted(set(needed))))
    print("Besides, in stars each:")
    good = .55
    for colour in ("red", "green", "blue", "gold"):
        print(f"  {colour} gift {good * mean('gifts/'+colour+'_good'):.3f}", end="")
    mix = sum(w * mean("gifts/"+c+"_good") for c, w in (("red", 40), ("green", 30), ("blue", 20), ("gold", 6))) / 96 * good
    print(f"; a gift found in the snow {mix:.3f}, so a portal is {(FRAME+EYES)/mix:.0f} of them")
    for wager, jackpot in (("an emerald or a token", .003), ("a diamond", .015)):
        spin = .085 * mean("fair/slots_big") + jackpot * mean("fair/slots_jackpot")
        print(f"  a spin for {wager} {spin:.3f}, so a portal is {(FRAME+EYES)/spin:.0f} spins")
    print(f"  a bauble chest {mean('chests/ornament_bauble'):.2f}, a barter {mean('gameplay/winter_barter'):.3f}")


if __name__ == "__main__":
    main()
