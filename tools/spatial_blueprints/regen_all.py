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

HERE = os.path.dirname(os.path.abspath(__file__))
GENERATORS = [
    "toybox_candy/generate_toybox_candy_nbt.py",
    "ornament_canopy_caverns/generate.py",
    "holiday_fair/generate_holiday_fair_nbt.py",
    "frost_outpost/generate_frost_outpost_nbt.py",
    "frost_labyrinth/generate_frost_labyrinth_nbt.py",
    "alpine_village/generate_alpine_village_nbt.py",
    # Resolves both village kits after their source templates have been written.
    "festive_village/generate.py",
]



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
        for variant in json.loads(file.read_text()).get("variants", {}):
            for part in filter(None, variant.split(",")):
                key, value = part.split("=")
                properties.setdefault(key, set()).add(value)
        registry["blocks"][name] = {key: sorted(values) for key, values in properties.items()}
        print("new block", name)
    registry["blocks"] = dict(sorted(registry["blocks"].items()))
    path.write_text(json.dumps(registry, indent=1), newline="\n")


refresh_registry()
for g in GENERATORS:
    path = os.path.join(HERE, g)
    if not os.path.exists(path):
        print(f"skip (missing) {g}")
        continue
    print(f"== {g}")
    r = subprocess.run([sys.executable, "-I", path], cwd=os.path.dirname(path), capture_output=True, text=True)
    tail = (r.stdout + r.stderr).strip().splitlines()[-3:]
    print("   " + "\n   ".join(tail))
    if r.returncode != 0:
        sys.exit(f"{g} failed")

subprocess.run([sys.executable, "-I", os.path.join(HERE, "fix_palette_26_4.py")], check=True)
