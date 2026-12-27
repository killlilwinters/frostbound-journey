#!/usr/bin/env bash
# Runs every creature test (or those that match) several times in one go and counts how often each of them fails: a test that fails once in twenty times hides something.
#   bash tools/dev/hunt_flaky.sh [times, 5] [patterns, wild_*]        the log is run/hunt.txt
set -u
cd "$(dirname "$0")/../.."
times=${1:-5}; shift; at=src/main/resources/data/frostbound/test_instance
[ $# -gt 0 ] || set -- 'wild_*'
clean() { rm -f src/main/resources/data/frostbound/test_instance/hunt_*.json; }
trap clean EXIT
for what in "$@"; do for f in $at/$what.json; do one=$(<"$f"); for ((k = 1; k <= times; k++)); do printf '%s\n' "$one" > "$at/hunt_${k}_${f##*/}"; done; done; done
bash tools/dev/gradlew_locked.sh runGameTestServer "-Ptests=frostbound:hunt_*" > run/hunt.txt 2>&1
grep "GAME TESTS COMPLETE\|error:" run/hunt.txt | sed 's/.*=== //; s/ ===.*//'
grep -o "frostbound:hunt_[0-9]*_[a-z_0-9]* failed at.*" run/hunt.txt | sed 's/frostbound:hunt_[0-9]*_//; s/ failed at [-0-9, ]*//' | sort | awk -F'!' '{n[$1]++; w[$1]=$2} END {for (k in n) print n[k] " of '"$times"'  " k " :" w[k]}' | sort -rn
