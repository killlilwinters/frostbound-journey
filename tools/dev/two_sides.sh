#!/usr/bin/env bash
# A dedicated server and a real client as two processes, the way friends will play. Started by hand, because Gradle runs one task at a time
# and would take the memory the second Java needs.
#   tools/dev/two_sides.sh prepare            write the launch files (after every change of the code) and stop Gradle
#   tools/dev/two_sides.sh server             run the server in run/qa until "stop" (log: run/qa/logs/latest.log)
#   tools/dev/two_sides.sh say <command>      type a command into the server console
#   tools/dev/two_sides.sh client [name]      join it and play tools/autoshot/current.txt (log: run/logs/latest.log)
set -u
cd "$(dirname "$0")/../.." || exit 1
ROOT="$PWD"; MODDEV="$ROOT/build/moddev"; QA="$ROOT/run/qa"; PORT=25599
export JAVA_HOME="${JAVA_HOME_25:-/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot}"
launch() {  # side, heap, extra program arguments
  local side=$1 heap=$2; shift 2
  "$JAVA_HOME/bin/java" -Xmx"$heap" "@$(cygpath -w "$MODDEV/${side}RunVmArgs.txt")" "@$(cygpath -w "$MODDEV/${side}ModArgs.txt")" -cp "$(cat "$MODDEV/${side}Classpath.txt")" net.neoforged.devlaunch.Main "@$(cygpath -w "$MODDEV/${side}RunProgramArgs.txt")" "$@"
}
case "${1:-}" in
  prepare) tools/dev/gradlew_locked.sh devLaunchFiles --quiet && JAVA_HOME="$JAVA_HOME" ./gradlew --stop >/dev/null ;;
  server)
    mkdir -p "$QA" && cd "$QA" || exit 1
    [ -f eula.txt ] || cp ../eula.txt eula.txt
    [ -f server.properties ] || printf '%s\n' "server-port=$PORT" online-mode=false enforce-secure-profile=false white-list=false level-name=world level-seed=frostbound2026 \
      view-distance=8 simulation-distance=6 difficulty=normal gamemode=survival spawn-protection=0 pause-when-empty-seconds=-1 "motd=Frostbound test" > server.properties
    : > console.txt
    launch server 1400m < <(tail -n +1 -f console.txt)
    echo >> console.txt ;;                                  # wakes the tail, which then finds nobody listening
  say) shift; echo "$*" >> "$QA/console.txt" ;;
  client)
    cd run || exit 1
    sed '/^--quickPlaySingleplayer/,+1d' "$MODDEV/autoshotRunProgramArgs.txt" > "$MODDEV/remoteRunProgramArgs.txt"
    cp "$MODDEV/autoshotRunVmArgs.txt" "$MODDEV/remoteRunVmArgs.txt"; cp "$MODDEV/autoshotClasspath.txt" "$MODDEV/remoteClasspath.txt"; cp "$MODDEV/autoshotModArgs.txt" "$MODDEV/remoteModArgs.txt"
    launch remote 1700m --quickPlayMultiplayer "localhost:$PORT" --username "${2:-Dev}" ;;
  *) sed -n '2,8p' "$0" ;;
esac
