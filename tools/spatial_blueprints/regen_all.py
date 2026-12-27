"""Rebuilds every Astra structure set, then upgrades the palettes to the 26.4 format.

The individual generators write legacy "Name"/"Properties" palette keys; fix_palette_26_4.py must always
run after them or the templates load as air. Use this script instead of running a generator directly:

    python -I tools/spatial_blueprints/regen_all.py
"""
import json
import os
import pathlib
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor

HERE = os.path.dirname(os.path.abspath(__file__))
CHAINS = [                      # the chains know nothing of each other
    ["toybox_candy/generate_toybox_candy_nbt.py"],
    ["ornament_canopy_caverns/generate.py"],
    ["holiday_fair/generate_holiday_fair_nbt.py"],
    ["frost_outpost/generate_frost_outpost_nbt.py", "frost_labyrinth/generate_frost_labyrinth_nbt.py"],     # it lies under the outpost
    ["alpine_village/generate_alpine_village_nbt.py"],
]
LAST = "festive_village/generate.py"    # puts the village together from the templates written above
AT_ONCE = 3                             # leaves room for the game or a build next to it


def refresh_registry():
    """The generators check every block against this list; blocks the mod has gained since are added from their blockstate files."""
    path = pathlib.Path(HERE, "block_registry_26_4_1.json")
    registry = json.loads(path.read_text())
    states = pathlib.Path(HERE).parents[1] / "src/main/resources/assets/frostbound/blockstates"
    for file in states.glob("*.json"):
        name = "frostbound:" + file.stem
        if name in registry["blocks"]:
            continue
        properties = {}
        model = json.loads(file.read_text())
        for part in model.get("multipart", []):
            for key in part.get("when", {}):
                properties[key] = {"false", "true"}
        for variant in model.get("variants", {}):
            for part in filter(None, variant.split(",")):
                key, value = part.split("=")
                properties.setdefault(key, set()).add(value)
        registry["blocks"][name] = {key: sorted(values) for key, values in properties.items()}
        print("new block", name)
    registry["blocks"] = dict(sorted(registry["blocks"].items()))
    path.write_text(json.dumps(registry, indent=1), newline="\n")


def generate(g: str) -> bool:
    path = os.path.join(HERE, g)
    r = subprocess.run([sys.executable, "-I", path], cwd=os.path.dirname(path), capture_output=True, text=True)
    print(f"== {g}\n   " + "\n   ".join((r.stdout + r.stderr).strip().splitlines()[-3:]), flush=True)
    return r.returncode == 0


refresh_registry()
with ThreadPoolExecutor(AT_ONCE) as pool:
    fine = all(list(pool.map(lambda chain: all(map(generate, chain)), CHAINS)))
if not fine or not generate(LAST):
    sys.exit("failed, see above")

for last in ("fix_palette_26_4.py", "join_templates.py"):          # then the fences, panes, walls and corner stairs, as the game would join them
    subprocess.run([sys.executable, "-I", os.path.join(HERE, last)], check=True)
