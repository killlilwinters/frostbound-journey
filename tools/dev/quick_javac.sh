#!/usr/bin/env bash
# Compiles outside of Gradle, only to see errors: no lock, nothing in build/ changes. Works in every checkout; the list of libraries is taken from the main one if this
# one has never been built.
#   bash tools/dev/quick_javac.sh          what has changed since the last time without errors, against what was compiled then (a few seconds)
#   bash tools/dev/quick_javac.sh --all    everything (about 50 seconds): once in a new checkout (it does that by itself), after changing something others use, and before you hand in
cd "$(dirname "$0")/../.." || exit 1
JDK="$(ls -d "/c/Program Files/Eclipse Adoptium"/jdk-25* | tail -1)/bin"
DH="$(cygpath -m "$(find "$HOME/.gradle/caches/modules-2/files-2.1/maven.modrinth/distanthorizons" -name "*.jar" | head -1)")"
LIST=build/moddev/labserverClasspath.txt
[ -f "$LIST" ] || LIST="$(dirname "$(git rev-parse --path-format=absolute --git-common-dir)")/build/moddev/labserverClasspath.txt"
# What was compiled here comes first, and never the classes of the main checkout: they are older than this one.
OUT=run/tmp/cls STAMP=run/tmp/cls.stamp
mkdir -p "$OUT"; touch run/tmp/cls.now
if [ "$1" = --all ] || [ ! -f "$STAMP" ]; then git ls-files -co --exclude-standard 'src/main/java/*.java' > run/tmp/files.txt
else find src/main/java -name '*.java' -newer "$STAMP" > run/tmp/files.txt; fi
[ -s run/tmp/files.txt ] || { echo "nothing has changed"; exit 0; }
"$JDK/javac" -J-Xmx700m -proc:none -nowarn -encoding UTF-8 -d "$OUT" -cp "$OUT;$(tr ';' '\n' < "$LIST" | grep -v "build.classes" | tr '\n' ';');$DH" @run/tmp/files.txt > run/tmp/javac.txt 2>&1
CODE=$?
grep -E "error|symbol|location" -A1 run/tmp/javac.txt | head -60
if [ $CODE = 0 ]; then mv run/tmp/cls.now "$STAMP"; echo "compiles ($(wc -l < run/tmp/files.txt) files)"; else echo "DOES NOT COMPILE"; exit 1; fi
