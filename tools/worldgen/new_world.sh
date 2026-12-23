#!/usr/bin/env bash
# Makes a new world as a server would, stops, and tells where it begins.
#   tools/worldgen/new_world.sh frostbound2026
cd "$(dirname "$0")/../.." || exit 1
seed="${1:?which seed}"
folder="${seed}_$(date +%m%d%H%M%S)"
mkdir -p "run/new_worlds/$folder" && cp run/eula.txt "run/new_worlds/$folder/"
printf 'level-seed=%s\nonline-mode=false\nserver-port=25599\nview-distance=4\n' "$seed" > "run/new_worlds/$folder/server.properties"
tools/dev/gradlew_locked.sh runNewWorld "-Pfolder=$folder" --quiet > build/new_world.log 2>&1
grep -h "The world begins\|error:\|Exception\|Failed to\|Preparing spawn\|Done (" build/new_world.log "run/new_worlds/$folder/logs/latest.log" | sed 's/.*\]: //' | cut -c1-240 | sort -u | head -12
