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

## Playing together

Minecraft 26.4.1 can only open a world on the local network, so everybody installs [Radmin VPN](https://www.radmin-vpn.com) and joins the same network there.
No mod is needed for it. `how_to_play.txt` has the steps.

The pack used to carry e4steam (joining through Steam), repaired for NeoForge 26.4.1. If it is ever wanted again: commit `d54f73c`, `tools/pack/e4steam_fix`.

## Good to know

Sodium warns at every start that NeoForge "replaces terrain shaders". That is NeoForge's own `terrain.vsh`, not ours, and it does no harm.
