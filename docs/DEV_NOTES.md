# Developer notes: working on Frostbound with MC 26.4.1 / NeoForge

## Builds
- The dev PC has 8 GB of RAM. **Every Gradle call goes through `tools/dev/gradlew_locked.sh <task>`** (Git Bash). It
  waits for other checkouts' builds and shares one warm daemon, so `compileJava` takes seconds.
- **A game never runs next to a build, a test run or another game.** Everything that starts Minecraft goes through the same lock: `gradlew_locked.sh runAutoshot`, or
  `tools/dev/game_locked.sh <command>` for a game started by hand. First come, first served, across all checkouts (`tools/dev/machine_lock.sh`). It also waits while somebody
  is playing on this computer. Waiting can take many minutes, so start such commands in the background.
- **Worldlab (`tools/worldlab`, `src/lab`): making pieces of world and inspecting them without a game window and without screenshots.** A server without players makes only the places that were asked
  for and writes down every block, what the game itself says about it, and which line of our code put it there. The rest is Python and answers in seconds. It is an MCP server (`worldlab` in T3 Code,
  `worldlab.py serve`) and a command: `python tools/worldlab/worldlab.py help`. The usual way: `generate name=w1 want="structures;sites;cathedral;realm"`, `job name=w1` until it is finished, `places`, `check`,
  and then `who`, `plan`, `section`, `view` for whatever looks wrong. `compare a=old b=new` shows what a change of the code did to the same seed.
  - `src/lab` is a second little mod (`frostboundlab`) that only this server loads; it is never part of the jar. It may use mixins, the mod itself may not. One of them watches `WorldGenRegion.setBlock`, one
    `Canvas.set`, so new builders need no hooks.
  - The rules are in `tools/worldlab/rules.py`, one function each. What is meant to be so goes into `tools/worldlab/meant.txt` with the reason, and is then left out.
  - The worlds lie in `run/lab/worlds`. They can be deleted at any time.
  - The castles, the ship, the lighthouse and Santa's islands need no world: `tools/castle/preview.sh out.jpg front WORKS` draws them into `build/castle/WORKS.bin`, and
    `python tools/worldlab/drawing.py build/castle/WORKS.bin m1` runs the rules over the drawing (`m1` is any lab world; it lends the shapes of the blocks). With a place behind it (`17,1,-32`) it says
    what cannot be reached on foot from there, with several places whether the others can.
  - Check a large world place by place (`check world=w1 place="abbey 1"`), several side by side; all at once takes minutes. A place is a box, so a building cut by its edge may look like a closed room:
    ask `walk` with a larger box before repairing anything.
- **What a builder heaps up is not in the height maps.** `WORLD_SURFACE_WG` and `OCEAN_FLOOR_WG` stay as they were while features are placed; `FeatureUtil.groundY` therefore climbs through soil.
  And features cause no neighbor updates: a lamp whose ceiling is gone stays where it is until somebody touches it. `Brush.finish()` takes such things away; a new kind of block that hangs, leans or
  stands on something belongs into its `loose()` list.
- `tools/dev/scan_world.py <save>/dimensions/minecraft/overworld/region` walks through a saved world without the game (about 45 seconds for 6000 chunks) and lists panes
  and fences that do not join, stairs and ladders under a ceiling, blocked doors, chests that cannot open, walled-in fires and things that hang on nothing.
- Check order: `compileJava`, then `runGameTestServer` (must end with "All N required tests passed").
- Python: `"$LOCALAPPDATA/Programs/Python/Python313/python.exe" -I <script>`. With `-I`, sibling imports need
  `sys.path.insert(0, dirname(__file__))`. Pillow and numpy are installed.
- Generators own their output: edit the generator, not the generated JSON/PNG. Run `tools/assets/gen_assets.py` last; it
  merges the lang and tag fragments in `tools/assets/lang/*.json` and `tools/assets/tags/*.json` (tag keys may carry a
  registry prefix, e.g. `item|frostbound:foo`).
- A new recipe needs an unlock, or nobody ever sees it in the recipe book. `tools/assets/unlock.py` writes them all (`gen_assets.py` calls it; run it alone
  after another generator). It picks the characteristic ingredient itself and stops where it cannot decide: then add a line to its table `WHEN`. `--list` shows
  what every item unlocks. The test `recipes_unlocked` finds forgotten ones.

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
- `SoundType` is gone: `net.minecraft.world.level.block.sounds.BlockSoundSets.*`. A single block sound is
  `SoundEvents.SNOW.breakSound().orElseThrow().value()`.
- `PushReaction` is `PUSH_PULL, PUSH, POPPED, IMMOVEABLE, IGNORE_ENTITY` (`POPPED` is the old `DESTROY`).
- There is no `ParticleTypes.ITEM_SNOWBALL`; use `new ItemParticleOption(ParticleTypes.ITEM, Items.SNOWBALL)`.
- Crafting remainders: override `getCraftingRemainder(ItemInstance)`, returning an `ItemStackTemplate`.
- No `Block.codec()` / `simpleCodec`.
- Block models: `"shade": false` is gone and is ignored without a word. Write `"shade_direction_override": "up"` for a face that keeps its own color on every side.

### Entities
- Renderers are a client registry: `DependentDeferredRegister.createEntityRenderers(modid)`, `registerRenderer(holder,
  provider)`, `register(bus)` in a `@Mod(dist = CLIENT)` class. `EntityRenderersEvent.RegisterRenderers` does not exist.
- GeckoLib: `GeoRenderState` is mixed into vanilla states at runtime, so a renderer needs
  `R extends LivingEntityRenderState & GeoRenderState`. A glow layer without a `_glowmask` texture turns the mob magenta.
- The half second after a hit is `LivingEntity.damageCooldownTime` (public). `Entity.setInvulnerableTime` is something else and does not
  let a second hit through. `RangedAttackGoal` takes `IntSupplier` intervals.
- Villager trades are data: `villager_trade/<name>.json` and `trade_set/<name>.json`; `addOffersFromTradeSet` fills a merchant.
- A stand-in `ServerPlayer` on an `EmbeddedChannel` (see `CitadelTests.fighter`) is seen by `level.getPlayers`; `makeMockPlayer` is not.
  Such a player has no client channels, so check `connection.hasChannel(TYPE)` before sending one of our packets.
- Nobody ticks such a player either: `PlayerTickEvent` needs `player.doTick()` from the test, and `onGround` has to be set by hand. Before `handleAcceptPlayerLoad` nothing hurts them.
- Pranks (`dev.frostbound.prank`): `Pranks` decides when, `PrankGoal` is the play from hiding place to flight, `PrankSpots` knows where one can hide and how a snowball flies. The times in `PrankGoal`
  belong to the `prank.*` animations in `tools/mobs/legion.py`; GeckoLib blends for 5 ticks before an animation starts.
- A damage type of its own with `"scaling": "never"` costs the same on every difficulty; `thrown` and `mobAttack` do not.
- Biome spawns live in the environment attribute `minecraft:gameplay/natural_mob_spawns`; NeoForge's
  `neoforge:add_spawns` biome modifier feeds it. Counts are an int or a `minecraft:uniform` object.
- Tags that matter: `minecraft:immune_to_freezing`, `minecraft:can_equip_saddle`. Villagers flee mobs listed in the
  fear data map (`{"acceptable_villager_distance": 8.0}`).
- `GameTestHelper.spawn(type, pos)` without a reason skips `finalizeSpawn`, so mobs arrive unarmed; pass
  `EntitySpawnReason.EVENT`.

## Testing in a real world
- **The server re-reads its monster switch only on world load or when `spawn_monsters` changes.** After turning
  `spawn_mobs` on mid-session, toggle `spawn_monsters` off and on, or no hostile mob ever spawns.
- A save created with `generate-structures=false` never generates structures, and `/locate` finds nothing. The flag is
  `generate_structures` in the save's `data/minecraft/world_gen_settings.dat`.
- `/tick sprint N` runs the server flat out (300 to 450 ticks per second here): half an hour of game time takes a minute.
- NoAI mobs never count as standing on the ground. For staged shots set `minecraft:movement_speed` to 0 instead.
- Vanilla rain fog starts 160 blocks *behind* the camera, so any fog tint already covers things at arm's length.
- Structures that must stay clear of trees use step `top_layer_modification`; at `surface_structures` trees grow on the roofs.
- `ExtractLevelRenderStateEvent` can edit `skyRenderState` (sunset band, star brightness) before it is drawn.

## The land

- The shape of the Overworld is data in 26.4: `minecraft:density_function/overworld/{offset,factor,jaggedness}` can be overridden. `tools/worldgen/gen_terrain.py
  <vanilla client jar>` writes ours (y = 128 + 128 * offset). A high factor follows the profile closely (flat ledges, sheer walls), a low one lets the land wander.
  The terrain is interpolated in cells of 4 x 8 x 4 blocks, so a step in a profile is never sharper than that.
- One noise, `frostbound:gorge`, is the middle line of every canyon. The profiles are curves over its absolute value, and the surface rules test the same noise,
  so the rivers lie exactly on the canyon floors. `frostbound:cave_river` does the same for the frozen river in the crystal caverns.
- Which profile applies depends on climate boxes. `gen_terrain.py` and `FrostboundRegion.refine()` hold the same boxes: change both or neither.
- `minecraft:above_preliminary_surface` is far too coarse for canyons; the canyon rules test the height instead.
- The Frost-Coral Caverns are one hollow under each fjord. `minecraft:overworld/depth` is overridden (vanilla's value lives on as `frostbound:depth`): in the climate of a fjord
  it stays under the surface value down to y 24..28 and reaches the bottom value at y -52..-48. `TaleLands` adds a filler entry a little below the surface to every land, so
  that the caverns win nowhere outside their own box. `sloped_cheese` must keep using `frostbound:depth`, or the ground itself moves.
- The Observatory Peaks are lifted after all other shapes (`frostbound:shape/observatory_heights`), because river valleys cut through them down to the sea otherwise.
  Median height is y 110, the tops reach y 170 and more.
- **Looking for a place before its chunks exist** (`tale/world/Settlement`): `getFirstOccupiedHeight` works out a whole column of noise, and sampling the final density point by
  point repeats all the large noises each time. The harbor's search did that some 75,000 times per cell; it froze a server for 40 seconds and threw the player out. Now `Land.roughly`
  (one value of `depth`) rules out most spots, `Land.ground` computes the box of the few that are left in one go, and each cell is searched by one thread while the others wait for it.
  To see such a thing, profile a dedicated server in a new world (`jcmd <pid> JFR.start settings=profile`), and compare with another biome, not with a number of seconds.
- `tools/worldgen/terrain_map.sh 16384,64` draws a relief map without making chunks (about a minute), with the share of each biome and a good place in it.
- Judge the land only on untouched chunks: copy `run/clean_save_frostbound2026` (only `level.dat` and `data` of a save) into a new folder under `run/saves`, then `tools/autoshot/scenes/{land,gate_biomes,gate_places}.py`.
- Snow layers stay off blocks in `#minecraft:cannot_support_snow_layer`, so the syrup and mirror ice rivers keep showing.
- Environment attributes work per biome and blend at the borders: `visual/ambient_light_color` gives the caverns and the midnight snowfield their color in the dark,
  and `neoforge:custom_skybox` (dimension type) hands the night sky to `AuroraSky`.
- A new world begins about 90 blocks outside the festive village nearest to where vanilla would have started (`village/WorldStart`).
  `tools/worldgen/new_world.sh <seed>` makes a world as a server does and prints that place (under a minute).
- The photo saves copied from `frostbound_gate` carry `spawn_mobs = false`. Turn it on before the chunks are made, or the land has no animals.
- `frostbound:pale_moonlight` is a timeline that adds to vanilla's night light color, so snow at night is pale and not loud blue.
- Villages draw their center (three), their fair (six) and every stall, game and sight in them from pools: `tools/spatial_blueprints/festive_village/market.py`
  and its README. `build.sh` there rebuilds and checks them in 15 seconds, `look.py` draws a piece without the game. `struct` in AutoShot logs what a village got.
- **Balance is measured, not felt.** `tools/balance/stars.py` reads the real loot tables and the real mine, and plays 10,000 groups of friends. The smallest
  portal takes 90 raw stars plus one for the eye that finds the cathedral, and an outpost yields 41 (no Fortune) to 57 (Fortune III): two or three outposts, never one. Gifts, the
  slots and bartering only sweeten the way. Run it after touching the ore, the mine, the portal frame recipe, the gifts or the slots.
- Giant alphabet blocks are 27 pieces of one block (`GiantToyBlock`). Each side shows its ninth of a 48 pixel painting (`toy_face()` in `gen_textures.py`).
- A bad data file does not end the game, it leaves the client on an empty screen. Run the game tests first, they fail on it at once.

## Patterns in this repo
- A feature module is one package with an `init(IEventBus modBus)` called from `Frostbound`, its own `DeferredRegister`s,
  a client class annotated `@EventBusSubscriber(value = Dist.CLIENT)` or `@Mod(dist = CLIENT)`, a generator in
  `tools/<module>/`, and lang/tag fragments. `dev.frostbound.fair` and `dev.frostbound.village` are good examples.
- Items join the creative tab through `ModItems.CREATIVE_ORDER.add(...)`.
- Delayed work: `ServerTasks.schedule(ticks, runnable)`. World arc: `FrostboundWorldData`. Tunables: `FrostboundConfig`.
- Mobs are spawned by id with `FrostSpawns`; ids are in `docs/ENTITIES.md`.
- Game tests: a `DeferredRegister` on `Registries.TEST_FUNCTION` plus `data/frostbound/test_instance/<name>.json`.
- Nothing under a common package may touch `net.minecraft.client.*`; dedicated servers must load every common class.

## Looking like Minecraft
The rule for every texture and model, set by the user on 2026-12-22 after the first vault chest looked "like a Mario game":
- **Mute it.** Vanilla blocks have few colors of nearly the same brightness. Measure it: the standard deviation of a texture's luminance
  should be close to the vanilla block it stands beside (usually 10 to 22). `settle()` and the `CALM` table in
  `tools/textures/gen_textures.py` do this when a texture is saved.
- **No flat patches.** What still looked "8-bit" after that was measured on 2026-12-23: vanilla has no areas of one color larger than about 16 pixels, ours had 47
  to 134. `tools/textures/check_soft.py <client jar>` measures it. `surfaces.py` paints every large surface with the brushes of `soft.py` and softens the rest when it
  is saved (`finish()` for blocks, `calm()` for items and hats), so a new block texture needs nothing. Snow and moss change the color of a stone and hardly its
  brightness: white lines in the joints are what makes paving look like a cartoon.
- **Items may have a rim**, but of their own color, as vanilla's do: `relief()` in `tools/realm/generate.py` shades any shape that way.
- **Blocks must join.** The first mirror ice was turned at random, so its glints ran every way, and each block had its own light and dark side. Wide
  grounds come from `strewn()` or `ice_grain()`; where one texture would show a grid, `four()` makes four that share their ground (block model
  `varied`). Never turn a texture that has a direction. `tools/textures/check_tiles.py` measures every seam and runs at the end of `gen_assets.py`;
  with a file prefix it draws all blocks laid out as they lie in the world.
- **Solstice crystals are solid and full of stars**: white four-pointed ones with bright arms, like little pyramids from above (`solstice_crystal()`). Round flecks
  look like gravel, and see-through crystal only looks right with a glass texture, which is what the baubles have.
- **The spiral North Star Portal stays as it is.** It is the user's favorite texture.
- **No ink outlines, no painted highlights, no pupils in skulls.** Form comes from two or three shades and noise.
- **One texture pixel is one model pixel.** `tools/assets/boxmodel.py` keeps UVs on the pixel grid. Use vanilla textures where they fit:
  the Holiday Fair and the villagers' workstations are spruce, brass, wool, copper and redstone lamps, named in a `MATERIALS` table.
- **Pieces must join.** Pipes have elbows (`BrassPipeBlock.between(a, b)` picks the piece), racks merge, furniture stands on the room's axis.
- **Detailed furniture is an entity-style model.** `RigMesh.load(name)` turns a riglib rig into a vanilla `LayerDefinition`, so a block
  entity renderer can draw it (see `outpost/OutpostClient`).
- **Check it in game** with `tools/autoshot/scenes/native_look.py x,z 70 -5 126`: props on a stage, a wild vault and wild pipes. Use
  unexplored land, and compare against the concept picture itself, not against memory.

## Castles
- `dev.frostbound.castle.Canvas` draws blocks in memory with masonry tools (masses, spires, ice shards, curves, chains). It uses no
  game classes on purpose, so `tools/castle/preview.sh out.jpg far,front 1:CROWN:JAWS 2` compiles it alone and renders outlines in
  seconds. Look at `far` first: the outline has to work before any detail does.
- `RaiderCastle(seed, keep, gate)` is one outpost fortress. `CastlePiece` saves only those three values and draws the castle again for
  every chunk, so **changing the drawing code changes half-generated castles**. Generate fresh chunks when testing.
- The land is clamped per column between `Canvas.low` and `Canvas.high`; `leg` columns continue down to the terrain; `bare` columns lose
  whatever grew there. The piece opts out of the vanilla beardifier through NeoForge's `PieceBeardifierModifier`.
- The stairwell never turns with the castle, because the labyrinth below does not. `outpost_castle` checks that a squad can walk from the
  bridge to it, and to every chest, for all keep and gate combinations.
- Vanilla 26.4 icicles stand up as well as hang (`vertical_direction=up`). `Canvas.finish()` works out their thickness, and the arms of
  fences, walls and bars, because the blocks are placed without neighbor updates.
- `tools/autoshot/scenes/m5_castles.py far,gate x,z ...` photographs natural outposts from the same side, whatever way the gate faces.

## The Cloud Realm and the Citadel
- `realm/Archipelago` decides from the seed which islands exist and which bridges join them; `castle/CloudIsland`, `CloudBridge` and
  `SantaCitadel` draw them on a `Canvas`; `realm/Drawing` turns a canvas into block states. `CloudRealmChunkGenerator` cuts the drawings
  into chunks, so nothing is saved as a structure. Preview: `tools/castle/preview.sh out.jpg far CITADEL`, `ISLE:KIND:radius:seed`,
  `BRIDGE:length:rise:seed`. To see a change in the game, delete `dimensions/frostbound/santas_realm` of the test save.
- `realm_islands`, `cloud_routes` and `citadel_ways` walk every island, bridge, stair and chest on foot, for many seeds.
- All places of the Great Hall (throne, pylons, braziers, arches, cavalry gate) are constants in `SantaCitadel`, measured from
  `CitadelSite.CENTRE`. `citadel/Arena` turns them into world positions, so a king summoned elsewhere fights in a hall of the same size.
- **Every solid block belongs in `minecraft:blocks_motion_no_leaves`** (`tools/assets/tags/solid.json`). 26.4 reads "solid" from that tag for its
  height maps, for suffocation and for enderman landings. A ground block missing from it is invisible to `OCEAN_FLOOR`, and no tree grows on it.
  The game test `solid_blocks` names whatever is missing. Blocks that should stay bare in a snowfall go into `cannot_support_snow_layer`.
- Foliage comes from `foliage()` in `gen_textures.py`: small single leaves with 30 to 60 clear pixels between them, like vanilla's.
- String lights are never placed by hand. `string_lights()` in `festive_village/generate.py` hangs them on the houses, `Canvas.strings()` on the
  Citadel, wherever a roof or parapet looks out into the open. `tools/castle/preview.sh out.jpg far,back CITADEL ANNEX` shows the result.
- `citadel/FrostKing` is a state machine (`Mood`) with three phases on top of `HeavyAttackGoal`. Damage is capped so that no blow can skip
  the storm or the last stand. `CitadelKeeper` puts him and Santa in place when someone comes near, and finishes a liberation that a
  server stop interrupted. `Liberation` ends the fight, `Aftermath` is everything that happens in the Overworld later.
- `CitadelTests.king` plays the whole fight on a bare stage. `tools/autoshot/scenes/m7_fight.py` photographs it in the real hall.
- What Santa and the elves say and sell is in `tools/citadel/folk.py`; the advancement tab is `tools/story/gen_story.py`.

## The Frozen Nether
- **Vanilla blocks are recoloured, never copied.** `client/Repaint` is a sprite source (`frostbound:repainted`, listed in
  `assets/minecraft/atlases/blocks.json` and `items.json`) and `client/Repaints` holds the entity skins. Both read vanilla's own textures while
  loading and move them onto a palette from `tools/nether/frozen.py`, so contrast, noise and animation stay vanilla's and no vanilla picture
  ships with the mod. `{"from": ..., "palette": ...}` makes a new sprite out of an old one (the spawn eggs).
- Everything else is data from `tools/nether/gen_nether.py`: biomes, dimension type (fog, ambient light), fortress spawns, loot, bartering,
  tags, six advancements. Run `tools/assets/gen_assets.py` after it.
- `frozen_nether_pass` is the last feature of every Nether biome. It lays snow, ice and icicles over whatever stands there, fortresses and
  bastions included, and swaps the blaze cages. A world made before M6 keeps its old chunks; only the mobs and textures change there.
- Vanilla mobs that join the Nether are replaced one tick later by `NetherMobs.freeze`, which keeps names, gear and age.
- Vanilla icicles longer than one block fall near a lamp and anywhere water evaporates. Use `frostbound:everfrost_icicle`.
- Fog on screen is about 15% darker than the color in the biome file. Night Vision turns it bright blue, so clear effects before a photo.
- `tools/dev/region.py` reads a saved world without starting the game: `pieces x z` lists a structure's pieces with their boxes, `map` prints
  a layer of blocks. That is how `tools/autoshot/scenes/m6_mobs.py` got its camera spots.

### The way in and the way home

- The veil a player sees inside a portal is hard-wired to the Nether's picture. `realm/client/PortalVeil` puts it out for that one HUD layer and
  draws the aurora instead.
- Villages need a bell: the celebration looks for one (`PoiTypes.MEETING`), and villagers gather round it. It hangs in the south gateway of
  `village_square_tree`. Where a village has none, the fireworks go up over the houses.
- `tools/autoshot/scenes/m7_portal.py` walks through the portal and back as a real player.

## Music
- Every piece is written as Python in `tools/music`: `lands_new.py` and `lands_old.py` (a land each), `events.py` (bosses, raid, labyrinth, storm, bazaar, Santa's realm,
  the sea), instruments in `synth.py`. `render.py <piece>` plays one in two to five minutes and needs up to 2 GB, so never two while the game runs. Then `register.py`
  (sound events, titles, `music_lengths.json`), `export.py --lands` (the three records pressed from lands) and `gen_assets.py`.
- `client/sound/BiomeMusicController` decides: boss > raid or labyrinth > village > land, a storm lies over the last two. Four seconds of crossfade, ten seconds of patience at
  a border, none after a teleport. A land plays for about four minutes and then rests as long as vanilla's music frequency option says.
- What only the server knows (raid, labyrinth, village) comes as `MusicCuePayload` from `core/MusicCues`, once a second and only when it changes.
- Muffling is done on the samples in `MuffledStream`, not with OpenAL filters: it needs no reflection. Four buffers always wait in line, so a change is heard two to four
  seconds later.
- Vanilla's music is switched off in the Overworld and Santa's realm through `SelectMusicEvent`. Without the mod's controller the biomes still name our pieces.
- In an AutoShot scene `music` logs what is playing and `music 6` sets the volume first (`run/options.txt` has it at 0).

## Texts and languages
- **American English** in everything a player or reader sees: *color, gray, armor, harbor*. The test `texts_american` knows the usual slips. Ids keep their names.
- **Every text has a key**, operator commands and lore books included. Change a text where it is written (`tools/assets/lang/*.json`, `tools/assets/*_words.py`, `*_assets.py`, `tools/mobs/gen_mobs.py`,
  `tools/citadel/folk.py`, `tools/story/gen_story.py`), then run `gen_assets.py`, and then see to it that the other languages say it too: `texts_translated` only finds missing keys and gaps, never old wording.
- **The bench:** `tools/lang/pack.py export <folder>` writes all texts as numbered lists with notes on who speaks and where; `build <code> <folder>` makes a language file of the translated lists and names every
  fault (missing texts, other gaps, letters the font lacks, signs and buttons that are too narrow). `check` goes over finished files. `game_words.py <code> <pattern>` shows how Minecraft itself says something.
  Tone, limits and the names of things are in `tools/lang/README.md`.
- A sign's four lines are one text for the translator, with `/` where a line has to end; the bench breaks it to 90 pixels. So a language may need fewer lines than English, but never more than four.
- **Near relatives** (`de_at`, `fr_ca`, `es_ar`, `pt_br` …) are copied by the Gradle task `generateNearRelatives`, because the game goes from a missing variant straight to English. Never write them by hand.
- In an AutoShot scene `lang uk_ua` switches the texts at once; buttons then answer to their keys (`press gui.done`). `read taster 2` opens a book, `advancements` the mod's own tab.

## New Year's Eve and the server
- `party/` holds the countdown clock, the firework racks, sparklers and poppers; its data comes from `tools/party/gen_party.py`. The clock keeps the
  time zone of the player who set it, so a rented server on another continent still strikes at *their* midnight. The year comes from the calendar
  unless somebody chose one.
- **Records** live as scores in `tools/music/<song>/compose.py`. Render them with the music skill, then `tools/music/export.py`, `gen_party.py`
  and `gen_assets.py`. The jukebox needs the length, which `export.py` writes to `tools/party/songs.json`.
- `tools/spatial_blueprints/regen_all.py` adds new blocks of the mod to the list its generators check against, so they can be built with at once.
- **Sounds**: `tools/soundscape/gen_soundscape.py` (snow, steam, clockwork, padlock, Ice Blaze) aims at the loudness of vanilla's own files. A
  vanilla snow step peaks near 0.2, a chest near 1.0. `survival/SnowSteps` swaps the snow step through `PlayLevelSoundEvent`; the player at the
  computer arrives there as `AtEntity`, everybody else as `AtPosition`.
- **Test with two processes.** `tools/dev/two_sides.sh prepare`, `server`, then `client` plays `tools/autoshot/current.txt` over the network
  (scene `m8_remote.py`). In single player both sides share their static fields, so a value that is never sent looks fine there.
- Hosting: a new 26.4 server starts with its **whitelist on** (`white-list=true`), so add everyone with `whitelist add <name>` or turn it off.
  With `online-mode=false`, `op <name>` before the player's first visit picks the account of that name at Mojang, not the one that will join.
- Starting the game without Gradle needs `-Dfml.modFolders=...`. Without it the game runs, but as plain Minecraft, and says nothing.

## Shader packs and Distant Horizons

- The mod is made for plain rendering and depends on none of these. `client/ShaderPacks` talks to Iris by reflection, `client/FarLand` to the Distant Horizons API (`compileOnly`).
- A shader pack draws only pipelines it knows. Every light of our own has to be given to Iris by name (`ShaderPacks.light`), or it is missing without a word.
- Far blocks one can see through are left unlit by Sildur's when only sky is behind them, so frozen woods glowed at night. `FarLand` makes ice solid there. The transparency
  setting of Distant Horizons cannot do it: beside Iris it is always "complete".
- Distant Horizons: vertical quality "Medium" smears the top block down thin pillars. "High" does not.
- Sildur's tilts the path of sun and moon by 40 degrees. The moon stands between the cathedral's towers only with this pack.
- Sildur's gives no Nether any light of its own beyond its option `minlight`. At the default 0.003 ours is close to black, at 0.020 one sees the way.
- Tried together: Iris 1.12.5, Sodium 0.9.4, Sildur's 2.03 (Extreme-VL and High) and Distant Horizons 3.5.0, in the Overworld, the Nether and Santa's realm.
- For AutoShot: `key k` twice loads a changed shader option. `key r`, meant for that, did nothing.
