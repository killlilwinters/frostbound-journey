#!/usr/bin/env bash
# Run Gradle one checkout at a time (see machine_lock.sh). Every Gradle call goes through this:
#   tools/dev/gradlew_locked.sh compileJava
#   tools/dev/gradlew_locked.sh runGameTestServer
set -u
export JAVA_HOME="${JAVA_HOME_25:-/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot}"
cd "$(dirname "$0")/../.." || exit 1
. tools/dev/machine_lock.sh
machine_lock "gradle $*"
# One warm daemon is shared by every checkout (same JVM args, never two builds at once), so repeat builds are quick.
./gradlew -Dorg.gradle.jvmargs=-Xmx1536m -Dorg.gradle.daemon.idletimeout=1200000 "$@"
