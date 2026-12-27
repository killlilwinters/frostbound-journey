#!/usr/bin/env bash
# Makes the pieces of world an order asks for and writes down everything about them, without a player and without a window. Waits for the lock like every other game.
#   tools/worldlab/lab.sh <name> <seed> < order.txt        what an order may say: src/lab/java/dev/frostbound/lab/WorldLab.java
# The result lies in run/lab/worlds/<name>/lab, for tools/worldlab/lab.py. Usually started by lab.py or by the MCP server, not by hand.
set -u
cd "$(dirname "$0")/../.." || exit 1
name="${1:?a name}"; seed="${2:?a seed}"; order="$(cat)"
export JAVA_HOME="${JAVA_HOME_25:-/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot}"
. tools/dev/machine_lock.sh
HOLD_MINUTES="${HOLD_MINUTES:-300}"                    # a large world takes its time; the loop below stops a silent one
machine_lock "world lab $name"
M=build/moddev
if [ ! -f $M/labserverModArgs.txt ] || [ -n "$(find src build.gradle gradle.properties -newer $M/labserverModArgs.txt -type f | head -1)" ]; then
  echo "[lab] compiling"
  ./gradlew -Dorg.gradle.jvmargs=-Xmx1536m devLaunchFiles --quiet --console=plain > build/lab_compile.log 2>&1 || { grep -E "error:|symbol:|location:|wrong|What" -A1 build/lab_compile.log | head -60; echo "[lab] did not compile"; rm -f $M/labserverModArgs.txt; exit 1; }
fi
./gradlew --stop > /dev/null 2>&1
G=run/lab; W="$G/worlds/$name"
mkdir -p "$W/lab" && cp run/eula.txt $G/
printf '%s\n' "level-seed=$seed" "level-name=worlds/$name" online-mode=false server-port=25598 view-distance=2 simulation-distance=2 max-tick-time=-1 pause-when-empty-seconds=-1 spawn-protection=0 difficulty=normal > $G/server.properties
{ echo "out $(cygpath -m "$PWD/$W/lab")"; echo "$order"; } > $G/order.txt
echo "$seed" > "$W/lab/seed.txt"
R="$(cygpath -w "$PWD/$M")"
cd $G || exit 1
echo "[lab] starting"
"$JAVA_HOME/bin/java" -Xmx"${LAB_HEAP:-3g}" "@$R\\labserverRunVmArgs.txt" "@$R\\labserverModArgs.txt" -cp "$(cat "$OLDPWD/$M/labserverClasspath.txt")" net.neoforged.devlaunch.Main "@$R\\labserverRunProgramArgs.txt" < /dev/null > log.txt 2>&1 &
java=$!
# a server that has crashed likes to hang about, and it would keep the lock
while kill -0 $java 2>/dev/null; do
  sleep 1
  if grep -q "ReportedException\|crash report has been saved\|Failed to start the minecraft server\|unexpected exception\|OutOfMemoryError\|\[lab\] failed" log.txt; then echo "[lab] crashed"; sleep 5; kill -9 $java 2>/dev/null; fi
  if [ $(( $(date +%s) - $(stat -c %Y log.txt) )) -gt "${LAB_SILENCE:-600}" ]; then echo "[lab] silent for too long"; kill -9 $java 2>/dev/null; fi
done
wait $java 2>/dev/null
grep -h "\[lab\]\|Exception\|^Caused by" log.txt | sed 's/^.*\[lab\]: \[lab\]/[lab]/;s/^.*\[lab\/\]: //' | cut -c1-300 | tail -12
[ -f "worlds/$name/lab/done.txt" ] || echo "failed: the server stopped early, see run/lab/log.txt" > "worlds/$name/lab/failed.txt"
[ -f "worlds/$name/lab/done.txt" ] && head -1 "worlds/$name/lab/done.txt" | grep -q "^done"
