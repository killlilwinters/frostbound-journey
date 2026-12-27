#!/bin/bash
# Rebuilds and checks the village alone, in seconds. regen_all.py does the same for every structure set.
cd "$(dirname "$0")/.." || exit 1
PY="$LOCALAPPDATA/Programs/Python/Python313/python.exe"
"$PY" -I alpine_village/generate_alpine_village_nbt.py > /dev/null & "$PY" -I holiday_fair/generate_holiday_fair_nbt.py > /dev/null & wait
"$PY" -I festive_village/generate.py | tail -1 && "$PY" -I join_templates.py | tail -1 && "$PY" -I festive_village/validate.py 2>&1 | tail -6
