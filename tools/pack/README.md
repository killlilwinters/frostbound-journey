# The mod pack

```bash
tools/dev/gradlew_locked.sh jar
python tools/pack/build_pack.py
```

This makes two files in `build/pack/`, with exactly the same mods and settings:

| File | For whom |
|---|---|
| `Frostbound-<version>.mrpack` | Launchers that install packs by themselves: HMCL, Prism Launcher, the Modrinth App |
| `Frostbound-<version>.zip` | The normal Minecraft launcher: a ready game folder, with `HOW TO PLAY.txt` in it |

- **The `.mrpack`** only lists other people's work, with its official download address. **The `.zip`** carries the mods unchanged, with their licenses.
  Sildur's shaders are in neither: their license forbids it, so the launcher or the player fetches them.
- **Versions** stand in `build_pack.py`, those of GeckoLib, TerraBlender, Distant Horizons, NeoForge and Minecraft in `gradle.properties`. Change one, then try the pack in the game.
- **Everybody needs the same version of the pack**, so raise `mod_version` in `gradle.properties` before you hand out a new one.
- **Settings:** Sildur's High is on from the start (Extreme-VL only in the `.mrpack`, for strong graphics cards), warm lamps, brighter moonlight, `minlight=0.020` so that the
  Nether is not black, and Distant Horizons with 48 chunks and vertical quality "High".

## e4steam, repaired

[e4steam](https://github.com/Kamilhik/e4steam) lets friends join through Steam. Its release 0.3.10 for NeoForge keeps **every** world from opening on Minecraft 26.4.1:
the game accepts only its own kind of permission check on a command, and e4steam puts another one on `/e4steam`, `/ban`, `/banlist` and `/pardon`.

`e4steam_fix/neoforge.patch` and `e4steam_fix/make.py` repair that. To build the file again:

1. Clone e4steam at `v0.3.10`, apply `neoforge.patch`.
2. Compile `CommandPermissionCompat.java` and `E4steamClient.java` from `common/src/minecraft26.4/java` against the released jar, the patched Minecraft jar and the
   NeoForge jar (`javac --release 25`).
3. `python tools/pack/e4steam_fix/make.py <released jar> <class folder> build/pack/e4steam/e4steam-neoforge-mc26.4-26.4.1-v0.3.10-frostbound.jar`

As soon as there is an official version that works, use that one instead.

Sodium warns at every start that NeoForge "replaces terrain shaders". That is NeoForge's own `terrain.vsh`, not ours, and it does no harm.
