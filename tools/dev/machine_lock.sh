#!/usr/bin/env bash
# One lock for the whole computer. The dev PC has 8 GB of RAM: one build, one test run or one game at a time, never two, however many checkouts and
# agents there are. Sourced by gradlew_locked.sh and game_locked.sh, never run by itself.
#   machine_lock "<what for>"      waits for its turn (first come, first served), then holds the lock until the script ends
# It also waits while somebody plays Minecraft here, and while a game whose script was killed is still running.
LOCK="${LOCALAPPDATA:-/tmp}/frostbound_gradle_lock"
QUEUE="${LOCK}_queue"

# Prints one line for every Java process that needs the computer for itself: "<pid> <what> <checkout>". Never prints command lines, they can hold sign-in tokens.
busy_java() {
  powershell -NoProfile -Command '
    foreach ($p in Get-CimInstance Win32_Process -Filter "Name=''java.exe'' or Name=''javaw.exe''") {
      $c = [string]$p.CommandLine; $what = $null
      if ($c -match "GradleDaemon") { continue }
      if ($c -match "(gameTestServer|autoshot|remote|client|server|newWorld|terrainMap|worldgen)Run(Vm|Program)Args|GradleWrapperMain|pack[\\/]prod[\\/]args") { $what = "ours" }
      elseif ($c -match "--accessToken|--gameDir" -or ($c -match "tlauncher|\.minecraft" -and $p.WorkingSetSize -gt 900MB)) { $what = "player" }
      if ($what) { $where = if ($c -match "([A-Za-z]:[^""@;]*?)[\\/](build[\\/]moddev|gradle[\\/]wrapper|run[\\/]pack)") { $Matches[1] } else { "-" }; "$($p.ProcessId) $what $where" }
    }' 2>/dev/null | tr -d '\r'
}

unlock_machine() {
  rm -f "$TICKET"
  if [ "$(sed -n 's/.* :: pid \([0-9]*\)$/\1/p' "$LOCK/owner" 2>/dev/null)" = "$$" ]; then rm -f "$LOCK/owner"; rmdir "$LOCK" 2>/dev/null; fi
}

machine_lock() {
  local what="$1" shown="" now="" pid first until=$(( $(date +%s) + ${LOCK_WAIT_MINUTES:-90} * 60 ))
  mkdir -p "$QUEUE"
  local stamp; stamp=$(date +%s%N)
  [ -z "${LOCK_FIRST:-}" ] || stamp=${stamp#?}            # LOCK_FIRST=1: to the head of the queue. For the one who leads the others, and only for short things.
  TICKET="$QUEUE/$stamp-$$"
  echo "$what" > "$TICKET"
  trap unlock_machine EXIT
  trap 'exit 130' INT TERM
  while :; do
    for t in "$QUEUE"/*; do kill -0 "${t##*-}" 2>/dev/null || rm -f "$t"; done            # who left the queue
    first=$(ls "$QUEUE" | sort -n | head -1)
    pid=$(sed -n 's/.* :: pid \([0-9]*\)$/\1/p' "$LOCK/owner" 2>/dev/null)
    if [ -d "$LOCK" ] && [ -n "$pid" ] && ! kill -0 "$pid" 2>/dev/null; then
      echo "[lock] the owner is gone, taking over from: $(cat "$LOCK/owner" 2>/dev/null)"
      rm -f "$LOCK/owner"; rmdir "$LOCK" 2>/dev/null
    fi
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
}
