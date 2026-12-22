#!/usr/bin/env bash
# Run Gradle one checkout at a time. The dev PC has 8 GB of RAM, and several agents build in parallel worktrees,
# so every Gradle call goes through one machine-wide lock:
#   tools/dev/gradlew_locked.sh compileJava
#   tools/dev/gradlew_locked.sh runGameTestServer
# The lock is a directory holding the owner's PID and start time. A lock whose owner is gone, or older than 40 minutes, counts as abandoned.
set -u
LOCK="${LOCALAPPDATA:-/tmp}/frostbound_gradle_lock"
export JAVA_HOME="${JAVA_HOME_25:-/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot}"
cd "$(dirname "$0")/../.." || exit 1

while ! mkdir "$LOCK" 2>/dev/null; do
  pid=$(sed -n 's/.* :: pid \([0-9]*\)$/\1/p' "$LOCK/owner" 2>/dev/null)
  if [ -n "$pid" ] && ! kill -0 "$pid" 2>/dev/null || [ -n "$(find "$LOCK" -maxdepth 0 -mmin +40 2>/dev/null)" ]; then
    echo "[lock] removing abandoned lock ($(cat "$LOCK/owner" 2>/dev/null))"
    rm -f "$LOCK/owner"; rmdir "$LOCK"
    continue
  fi
  echo "[lock] waiting for $(cat "$LOCK/owner" 2>/dev/null || echo another build)"
  sleep 10
done
echo "$PWD :: $* :: $(date '+%H:%M:%S') :: pid $$" > "$LOCK/owner"
trap 'rm -f "$LOCK/owner"; rmdir "$LOCK" 2>/dev/null' EXIT INT TERM
# One warm daemon is shared by every checkout (same JVM args, never two builds at once), so repeat builds are quick.
./gradlew -Dorg.gradle.jvmargs=-Xmx1536m -Dorg.gradle.daemon.idletimeout=1200000 "$@"
