#!/usr/bin/env bash
# Run a game, or anything else that needs the computer for itself, when nothing else does (see machine_lock.sh):
#   tools/dev/game_locked.sh python run/pack/start.py --quickPlaySingleplayer speed
# The warm Gradle daemon is stopped first, because the game needs its memory.
set -u
export JAVA_HOME="${JAVA_HOME_25:-/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot}"
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
. "$ROOT/tools/dev/machine_lock.sh"
machine_lock "game $*"
[ -n "${KEEP_GRADLE:-}" ] || (cd "$ROOT" && ./gradlew --stop > /dev/null 2>&1)
"$@"
