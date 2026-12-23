#!/usr/bin/env bash
# Relief map of the winter Overworld, drawn from the generator without making chunks.
#   tools/worldgen/terrain_map.sh 4096,16           the land around 0/0, and for every biome a place on the middle line of a canyon
#   tools/worldgen/terrain_map.sh 384,2,1200,-600   one place from close up, with a west-east cut below it
cd "$(dirname "$0")/../.." || exit 1
tools/dev/gradlew_locked.sh runTerrainMap "-Pmap=${1:-4096,16}" --quiet > build/terrain_map.log 2>&1
grep -h "\[Map\]\|error:\|Couldn't parse\|Failed to parse\|IllegalState" build/terrain_map.log run/logs/latest.log | sed 's/.*\[Map\] //' | cut -c1-260 | sort -u | head -80
