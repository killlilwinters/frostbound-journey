# AutoShot — automated in-game screenshots

Dev-only harness for progress screenshots without anyone playing.

1. Generate (or regenerate) the showcase world headlessly:
   `./gradlew runWorldgen` then copy `run/frostbound_dev` -> `run/saves/frostbound_dev`
   (settings come from `run/server.properties`; currently a flat snowy world).
2. Write a scene script, e.g. `python -I tools/autoshot/scenes/m1_materials.py`
   (writes `tools/autoshot/current.txt`).
3. `./gradlew runAutoshot -Pworld=<save name>` (default `frostbound_dev`) — launches the client straight into the world, runs the
   script (`cmd`, `wait`, `hud`, `goto <biome> [distance]`, `shot`, `quit`) and saves PNGs to `run/screenshots/`.

The harness (`dev.frostbound.dev.AutoShot`) only activates when the JVM gets
`-Dfrostbound.autoshot=<script>`, so it never runs for players.
