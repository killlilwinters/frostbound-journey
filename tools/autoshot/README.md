# AutoShot — automated in-game screenshots

Dev-only harness for progress screenshots without anyone playing.

1. Generate (or regenerate) the showcase world headlessly:
   `./gradlew runWorldgen` then copy `run/frostbound_dev` -> `run/saves/frostbound_dev`
   (settings come from `run/server.properties`; currently a flat snowy world).
2. Write a scene script, e.g. `python -I tools/autoshot/scenes/m1_materials.py`
   (writes `tools/autoshot/current.txt`).
3. `./gradlew runAutoshot -Pworld=<save name>` (default `frostbound_dev`) — launches the client straight into the world, runs the
   script (`cmd`, `wait`, `hud`, `goto <biome>`, `struct <structure>`, `near <block>`, `frame <block>` (finds the best angle itself), `hold <keys>`, `fov <degrees>`, `key <letter>` (one tap, also for keys of other mods; `key mouse.left` strikes), `mods` (opens the Mods screen), `shot`, `quit`; see `AutoShot.java`) and saves PNGs to `run/screenshots/`.

The harness (`dev.frostbound.dev.AutoShot`) only activates when the JVM gets
`-Dfrostbound.autoshot=<script>`, so it never runs for players.

`scenes/m4_verify.py` is a check rather than a photo shoot: it counts natural spawns, blizzard waves and patrols, finds a
natural village and rides the mounts. The results are the `[AutoShot]` lines in `run/logs/latest.log`.
