# Developer notes: working on Frostbound with MC 26.4.1 / NeoForge

## Builds
- The dev PC has 8 GB of RAM. **Every Gradle call goes through `tools/dev/gradlew_locked.sh <task>`** (Git Bash). It
  waits for other checkouts' builds and shares one warm daemon, so `compileJava` takes seconds.
- Check order: `compileJava`, then `runGameTestServer` (must end with "All N required tests passed").
- Python: `"$LOCALAPPDATA/Programs/Python/Python313/python.exe" -I <script>`. With `-I`, sibling imports need
  `sys.path.insert(0, dirname(__file__))`. Pillow and numpy are installed.
- Generators own their output: edit the generator, not the generated JSON/PNG. Run `tools/assets/gen_assets.py` last; it
  merges the lang and tag fragments in `tools/assets/lang/*.json` and `tools/assets/tags/*.json` (tag keys may carry a
  registry prefix, e.g. `item|frostbound:foo`).

## 26.4 API traps
- **Structure NBT palette entries use `id` / `properties`** at DataVersion 5141. Legacy `Name` / `Properties` load as air
  with no error.
- `#minecraft:dirt` no longer contains grass, podzol or moss. Use `#minecraft:substrate_overworld` for natural ground.
- **Raw brigadier argument types break datapack loading** ("Invalid argument type"). Use the wrappers in
  `net.minecraft.commands.arguments` (`FloatArgument`, ...).
- Brewing is data-driven: `data/<ns>/recipe/brewing/*.json`, type `minecraft:brewing`.
- Loot entry functions sit under the key `modifier`; `minecraft:set_potion` takes `id`.
- Gamerules are snake_case (`advance_time`, `send_command_feedback`).
- Recipe `category: "decorations"` is invalid.
- `/place structure` can fail silently. Look for `Generated structure ...` in the log before trusting a screenshot.
- TerraBlender: never remove the vanilla overworld region; park an empty region in slot 0 (see `FrostboundRegion`).
- Item and block properties need their registry id at construction; use `DeferredRegister.Items/Blocks` helpers.

## Patterns in this repo
- A feature module is one package with an `init(IEventBus modBus)` called from `Frostbound`, its own `DeferredRegister`s,
  a client class annotated `@EventBusSubscriber(value = Dist.CLIENT)` or `@Mod(dist = CLIENT)`, a generator in
  `tools/<module>/`, and lang/tag fragments. `dev.frostbound.fair` and `dev.frostbound.village` are good examples.
- Items join the creative tab through `ModItems.CREATIVE_ORDER.add(...)`.
- Delayed work: `ServerTasks.schedule(ticks, runnable)`. World arc: `FrostboundWorldData`. Tunables: `FrostboundConfig`.
- Mobs are spawned by id with `FrostSpawns`; ids are in `docs/ENTITIES.md`.
- Game tests: a `DeferredRegister` on `Registries.TEST_FUNCTION` plus `data/frostbound/test_instance/<name>.json`.
- Nothing under a common package may touch `net.minecraft.client.*`; dedicated servers must load every common class.
