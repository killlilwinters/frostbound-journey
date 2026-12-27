#!/usr/bin/env bash
# One lock for the whole computer. The dev PC has 8 GB of RAM: one build, one test run or one game at a time, never two, however many checkouts and
# agents there are. Sourced by gradlew_locked.sh, game_locked.sh and lab.sh, never run by itself (except: `machine_lock.sh --who` says who has it).
#   machine_lock "<what for>"      waits for its turn (first come, first served), then holds the lock until the script ends
# It also waits while somebody plays Minecraft here. What a killed script of ours left running is stopped, and so is a game that has held the lock for longer than
# HOLD_MINUTES (60): it hangs.
LOCK="${LOCALAPPDATA:-/tmp}/frostbound_gradle_lock"
QUEUE="${LOCK}_queue"

# Prints one line for every Java process that needs the computer for itself: "<pid> <what> <checkout>". Never prints command lines, they can hold sign-in tokens.
# No single quotes inside: the whole program stands in some.
busy_java() {
  powershell -NoProfile -Command '
    $ErrorActionPreference = "Stop"; $q = [char]39
    foreach ($p in Get-CimInstance Win32_Process -Filter "Name=${q}java.exe$q or Name=${q}javaw.exe$q") {
      $c = [string]$p.CommandLine; $what = $null
      if ($c -match "GradleDaemon") { continue }
      if ($c -match "(gameTestServer|autoshot|remote|client|server|newWorld|terrainMap|worldgen)Run(Vm|Program)Args|GradleWrapperMain|pack[\\/]prod[\\/]args") { $what = "ours" }
      elseif ($c -match "--accessToken|--gameDir" -or ($c -match "tlauncher|\.minecraft" -and $p.WorkingSetSize -gt 900MB)) { $what = "player" }
      if ($what) { $where = if ($c -match "([A-Za-z]:[^""@;]*?)[\\/](build[\\/]moddev|gradle[\\/]wrapper|run[\\/]pack)") { $Matches[1] } else { "-" }; "$($p.ProcessId) $what $where" }
    }' 2>&1 | tr -d '\r'
}

same_place() { [ "$(cygpath -m "$1" | tr 'A-Z\\' 'a-z/')" = "$(cygpath -m "$2" | tr 'A-Z\\' 'a-z/')" ]; }

# Stops the games and Gradle clients of one checkout. Only for a checkout whose script is gone or has run out of time.
stop_ours() {
  local pid what where
  busy_java | while read -r pid what where; do
    if [ "$what" = ours ] && same_place "$where" "$1"; then echo "[lock] stopping what was left of $1: $pid"; taskkill //F //T //PID "$pid" > /dev/null 2>&1; fi
  done
}

owner_pid() { sed -n 's/.* :: pid \([0-9]*\)$/\1/p' "$LOCK/owner" 2>/dev/null; }

unlock_machine() {
  trap - EXIT
  rm -f "$TICKET"
  [ -z "${WATCH:-}" ] || kill "$WATCH" 2>/dev/null
  if [ "$(owner_pid)" = "$$" ]; then
    [ -z "${CUT_SHORT:-}" ] || stop_ours "$HERE"
    rm -f "$LOCK/owner"; rmdir "$LOCK" 2>/dev/null
  fi
}

machine_lock() {
  local what="$1" shown="" now="" pid first gone minutes="${HOLD_MINUTES:-60}" until=$(( $(date +%s) + ${LOCK_WAIT_MINUTES:-90} * 60 ))
  HERE="$PWD"
  mkdir -p "$QUEUE"
  local stamp; stamp=$(date +%s%N)
  [ -z "${LOCK_FIRST:-}" ] || stamp=${stamp#?}            # LOCK_FIRST=1: to the head of the queue. For the one who leads the others, and only for short things.
  TICKET="$QUEUE/$stamp-$$"
  trap unlock_machine EXIT
  trap 'CUT_SHORT=1; exit 130' INT TERM HUP
  while :; do
    [ -f "$TICKET" ] || echo "$what" > "$TICKET"
    for t in "$QUEUE"/*; do kill -0 "${t##*-}" 2>/dev/null || rm -f "$t"; done            # who left the queue
    first=$(ls "$QUEUE" | sort -n | head -1)
    pid=$(owner_pid)
    if [ -d "$LOCK" ] && [ -n "$pid" ] && ! kill -0 "$pid" 2>/dev/null; then
      gone=$(cat "$LOCK/owner" 2>/dev/null)
      echo "[lock] the owner is gone, taking over from: $gone"
      [ -z "$gone" ] || stop_ours "${gone%% :: *}"
      [ "$(owner_pid)" != "$pid" ] || { rm -f "$LOCK/owner"; rmdir "$LOCK" 2>/dev/null; }
    elif [ -z "$pid" ] && [ -n "$(find "$LOCK" -maxdepth 0 -mmin +2 2>/dev/null)" ]; then rmdir "$LOCK" 2>/dev/null; fi          # it died before it could write its name
    if [ "$first" = "${TICKET##*/}" ] && mkdir "$LOCK" 2>/dev/null; then
      echo "$PWD :: $what :: $(date '+%H:%M:%S') :: pid $$" > "$LOCK/owner"
      break
    fi
    now="waiting for $(cat "$LOCK/owner" 2>/dev/null || echo 'the one before me')"
    [ "$now" = "$shown" ] || { echo "[lock] $now"; shown="$now"; }
    [ "$(date +%s)" -lt "$until" ] || { echo "[lock] gave up after ${LOCK_WAIT_MINUTES:-90} minutes"; exit 75; }
    sleep 3
  done
  shown=""
  while now="$(busy_java)"; [ -n "$now" ]; do
    [ "$now" = "$shown" ] || { echo "[lock] my turn, but Java is still busy (pid, whose, checkout): $(echo $now)"
      echo "[lock] 'player' = somebody plays, leave it alone. 'ours' = left over from a killed script; stop it only if the checkout is yours."; shown="$now"; }
    [ "$(date +%s)" -lt "$until" ] || { echo "[lock] gave up after ${LOCK_WAIT_MINUTES:-90} minutes"; exit 75; }
    sleep 10
  done
  rm -f "$TICKET"
  ( trap 'kill $nap 2> /dev/null; exit' TERM; sleep $(( minutes * 60 )) < /dev/null > /dev/null 2>&1 & nap=$!; wait $nap
    [ "$(owner_pid)" = "$$" ] || exit                        # it was killed, and somebody else has the lock by now
    echo "[lock] $what has run for $minutes minutes, that is a game that hangs"; stop_ours "$HERE" ) &
  WATCH=$!
}

if [ "${BASH_SOURCE[0]}" = "$0" ]; then
  echo "has it:  $(cat "$LOCK/owner" 2>/dev/null || echo nobody)"; for t in "$QUEUE"/*; do [ ! -f "$t" ] || echo "waits:   $(cat "$t")"; done
  echo "Java:    $(busy_java | tr '\n' ' ')"
fi
