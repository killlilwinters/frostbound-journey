#!/bin/bash
# Draws castles without starting the game. Usage: preview.sh out.jpg view[,view...] seed[:KEEP[:GATE]] ... (or CITADEL ANNEX, drawn together, ISLE:kind:radius:seed, BRIDGE:length:rise:seed, REEF:kind:radius:seed, LINK:tie:length:rise:seed, WORKS, SKYRAIL, LIGHT:seed, LITTLE:kind:seed, GIANT:kind:seed[:CUT])
cd "$(dirname "$0")/../.." || exit 1
JDK="$(ls -d "/c/Program Files/Eclipse Adoptium"/jdk-25* | tail -1)/bin"
WORK="build/castle"
OUT="$1"; VIEWS="$2"; shift 2
mkdir -p "$WORK/classes"
"$JDK/javac" -d "$WORK/classes" src/main/java/dev/frostbound/castle/{Canvas,Cogwheel,RaiderCastle,SantaCitadel,CloudIsland,CloudBridge,ReefIsland,ReefLink,Masonry,WorksShell,ConfectioneryWorks,SkyRail,GhostShip,LighthouseIsle,LittleBuild,GiantGift}.java tools/castle/Preview.java || exit 1
"$JDK/java" $JOPT -cp "$WORK/classes;src/main/resources" Preview "$WORK" "$@" || exit 1
FILES=(); for s in "$@"; do FILES+=("$WORK/${s//:/_}.bin"); done
"$LOCALAPPDATA/Programs/Python/Python313/python.exe" -I tools/castle/render.py "$OUT" "$VIEWS" "${FILES[@]}"
