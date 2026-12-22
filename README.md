<div align="center">

<img src="docs/icon.png" width="240" alt="The Frostbound Journey icon: a grinning blue Snowball Goblin in a Santa hat">

# ❄️ The Frostbound Journey 🎄

**A winter total-conversion survival adventure for Minecraft 26.4.1 "Deep Freeze"**

*Built for one long, snowy co-op night with friends: New Year's Eve 2026* 🎆

![NeoForge 26.4.1](https://img.shields.io/badge/NeoForge-26.4.1-c9652b?style=flat-square)
![Java 25](https://img.shields.io/badge/Java-25-5382a1?style=flat-square)
![Milestone](https://img.shields.io/badge/milestone-6%20of%208-3a9e5c?style=flat-square)

![The Starlight Tinsel Canopy at dusk](docs/devlog/m2/starlight_tinsel_canopy.jpg)

</div>

---

## 📜 The story so far

Just before New Year's Eve, **the Frost King**, an ancient sovereign of eternal winter, struck a deal with the
Pillagers. Their Frost Legion stormed **Santa's Cloud Realm**, overwhelmed the clockwork Nutcracker Golems and sealed
Santa inside a Glacial Prison Cage in his own steampunk workshop.

The curse spilled into every dimension. The Overworld froze into a strange, glittering winter where festive anomalies
erupt from the snow, and the Nether choked into an ash-grey, sub-zero wasteland. The only way up to the Cloud Realm is
a portal forged from **Aurora Star Ore**, and the Legion has built Frost Raider Outposts on top of every vein.

Grab a mug of cocoa ☕, gather your friends, and go get Santa back before the clock strikes midnight. 🕛

## 🗺️ Roadmap

| | Milestone | Tag |
|---|---|---|
| ✅ | **M1** Core foundation: blocks, items, textures, saved world state, screenshot director | [`m1-foundation`](../../tree/m1-foundation) |
| ✅ | **M2** 11 hand-crafted winter biomes and Lucky Gift surprises | [`m2-biomes`](../../tree/m2-biomes) |
| ✅ | **M3** Blizzards and warmth, winter gear, festive villages, Holiday Fair and the Aurora Slots casino | [`m3-winter-villages`](../../tree/m3-winter-villages) |
| ✅ | **M4** Winter wildlife, Nutcracker Golems, the Frost Legion, sleds and reindeer rides | [`m4-frost-legion`](../../tree/m4-frost-legion) |
| ✅ | **M5** Three-tier Frost Raider Outposts, the Labyrinth, the Vault and the Aurora ore caverns | [`m5-frost-outposts`](../../tree/m5-frost-outposts) |
| ✅ | **M6** The Frozen Nether: ice over fire, six frozen mobs and Flash Freeze | [`m6-frozen-nether`](../../tree/m6-frozen-nether) |
| 🛠️ | **M7** North Star Portal, Santa's Cloud Realm, the Citadel, the Frost King and liberation | |
| ⏳ | **M8** New Year's Eve polish and dedicated-server testing | |

The full design lives in [`docs/spec/`](docs/spec) (with the original concept art in
[`docs/reference_art/`](docs/reference_art)); [`docs/SPEC.md`](docs/SPEC.md) indexes it and tracks progress.
Run `gen_assets.py` after the other generators: it merges their lang and tag fragments.

---

## 📸 Dev log

### 🎁 M1: Core foundation

Seventy-seven festive blocks, every texture painted by a script at native 16×16: Lucky Gifts in four tiers, solstice
crystals, ornament glass, toy planks, gingerbread, candy cane, aurora moss, frostwood and a hot cocoa fluid.

| | |
|---|---|
| ![Block diorama at night](docs/devlog/m1/diorama_night.jpg) | ![Block diorama by day](docs/devlog/m1/diorama_day.jpg) |
| ![Every block in a row](docs/devlog/m1/block_lineup.jpg) | ![Crystals and gifts up close](docs/devlog/m1/closeup_crystals_gifts.jpg) |

### 🏔️ M2: Eleven winter biomes

Vanilla's overworld biomes are gone. In their place: ten surface biomes and one cavern biome, each with its own
terrain, ground cover, trees, landmarks and particles. Break open a Lucky Gift you find in the snow and you might get
a fountain of loot, a pop-up igloo, a flock of festive sheep, a lump of coal... or an ambush. ⛄

| | |
|---|---|
| ![Candy Cane Canyon](docs/devlog/m2/candy_cane_canyon.jpg)<br>🍭 **Candy Cane Canyon** | ![Aurora Glacier](docs/devlog/m2/aurora_glacier.jpg)<br>🧊 **Aurora Glacier** |
| ![Gift Tundra](docs/devlog/m2/gift_tundra.jpg)<br>🎁 **Gift Tundra** | ![Midnight Astral Snowfield](docs/devlog/m2/midnight_astral_snowfield.jpg)<br>🌌 **Midnight Astral Snowfield** |
| ![Shattered Ornament Peaks](docs/devlog/m2/shattered_ornament_peaks.jpg)<br>🔮 **Shattered Ornament Peaks** | ![Gingerbread and Hot Cocoa Canyon](docs/devlog/m2/gingerbread_canyon.jpg)<br>🍪 **Gingerbread & Hot Cocoa Canyon** |
| ![Clockwork Frostwood Gorge](docs/devlog/m2/clockwork_frostwood_gorge.jpg)<br>⚙️ **Clockwork Frostwood Gorge** | ![Frozen Toybox Valley](docs/devlog/m2/frozen_toybox_valley.jpg)<br>🧸 **Frozen Toybox Valley** |
| ![Frosted Pine Valley](docs/devlog/m2/frosted_pine_valley.jpg)<br>🌲 **Frosted Pine Valley** | ![Solstice Crystal Caverns](docs/devlog/m2/solstice_crystal_caverns.jpg)<br>💎 **Solstice Crystal Caverns** |

### 🏘️ M3: Blizzards, warmth and the Festive Village

Every night after the first few days of grace, a **blizzard** may roll in at dusk: slanting snow, wind streaks, a
whiteout that closes to about 30 blocks, wind that howls outdoors and muffles to a roar behind walls, and strays and
frostbites prowling the drifts. Out in the cold your **warmth** drains; it shows as a little thermometer by your
hearts, then as frost creeping over the screen and your hearts, and finally as frostbite. ❄️

Stay warm the cozy way:

- 🔥 Stand near a campfire, a furnace, a lantern or the village cocoa cauldron, or shelter in a heated room
- ☕ Drink hot cocoa, mulled cider or eat a roast goose; bathe in a hot cocoa spring
- 🧣 Wear knit hats (beanie, Santa hat, trapper hat, elf cap, ear-flap hat), the fur-lined set, or snowshoes that
  stride over powder snow
- 🧿 Carry a **Winter Charm**, brew a **Potion of Frost Resistance** (crystal berries in an awkward potion), or
  smith your diamond gear into the blizzard-proof **Aurora-Infused** set

The **Festive Village** replaces vanilla villages in the Gift Tundra, Frosted Pine Valley and Frozen Toybox Valley.
Every one grows around a Community New Year's Tree, with a **Holiday Fair** attached to its square: a row of
synchronized **Aurora Slots** (bet emeralds, diamonds or Fair Tokens; the jackpot is a whole Aurora Star block and a
server-wide announcement), a Snowball Target Gallery, a prize stand and the cocoa cauldron. Three new villagers move
in: the **Winter Merchant** (food, hats, the fur-lined outfit, snowshoes), the **Firework Pyrotechnician** (sparklers,
party poppers, flare guns, New Year's rockets) and the **Fairground Croupier** (tokens, prizes and rumours). 🎪

| | |
|---|---|
| ![A Festive Village from the air](docs/devlog/m3/village_aerial.jpg)<br>🏘️ **A Festive Village** | ![The Community New Year's Tree](docs/devlog/m3/village_tree.jpg)<br>🎄 **The Community New Year's Tree** |
| ![Aurora Slots](docs/devlog/m3/fair_slots.jpg)<br>🎰 **The Aurora Slots** | ![The Fairground Croupier's podium](docs/devlog/m3/fair_croupier.jpg)<br>🎟️ **The Croupier's prize stand** |
| ![Snowball Target Gallery](docs/devlog/m3/fair_gallery.jpg)<br>🎯 **Snowball Target Gallery** | ![The pyrotechnician's workshop](docs/devlog/m3/pyrotechnician.jpg)<br>🎆 **The Pyrotechnician's workshop** |
| ![Warmth thermometer by the hearts](docs/devlog/m3/warmth_hud.jpg)<br>🌡️ **Warm and dressed for it** | ![A blizzard over the village square](docs/devlog/m3/blizzard_village.jpg)<br>🌨️ **A blizzard over the square** |
| ![Frostbite](docs/devlog/m3/frostbite.jpg)<br>🥶 **Frostbite** | ![The winter outfits](docs/devlog/m3/outfits.jpg)<br>🧥 **The winter wardrobe** |
| ![Knit hats and fur-lined gear](docs/devlog/m3/outfit_hats.jpg)<br>🧶 **Knit hats and fur-lined gear** | ![Aurora-Infused armour](docs/devlog/m3/outfit_aurora.jpg)<br>🌌 **Aurora-Infused armour** |

### 🦌 M4: Wildlife, golems and the Frost Legion

The winter finally has inhabitants: thirteen creatures, every one modelled, painted and animated by script. 🐾

**On your side:**

- 🦌 **Reindeer** graze the tundra and the pine valley. Win one over with snow lichen, saddle up and leap over the
  drifts. About one in fifty has a glowing red nose that lights the way through a storm
- 🦙 **Festive Llamas** in wreaths and blankets, ready to carry your loot
- ⛄ **Festive Snow Golems**: a carved holiday pumpkin on two snow blocks, or just give a snow golem a scarf or a hat
- 🪖 **Nutcracker Golems**, Santa's royal guard: an iron golem frame, a carved holiday pumpkin and a Clockwork Heart
  to wind it up (its blueprint is a gift from Santa himself, coming in M7)
- 🛷 A two-seat **sled** that races over snow and ice. Hitch it to a reindeer with a lead for a proper sleigh ride

**On the Frost King's side**, once the first days of grace are over:

- 🧊 **Ice Walkers** and **Ice Archers** hunt by night, march out of blizzards and patrol on overcast days
- 👻 **Frost Wraiths** drift in with the storm and drain your warmth
- 😈 **Snowball Goblins** lurk in the candy and spruce forests, pelt you with snow and run off with anything you drop
- 🏹 **Frost Pillagers** blow a horn for reinforcements; **Frost Brutes** break shields with one slam
- 💀 **Undead Icemen** and the **Labyrinth Warden** wait below ground for the outposts of M5

| | |
|---|---|
| ![A reindeer herd and festive llamas](docs/devlog/m4/herd.jpg)<br>🦌 **A herd on the Gift Tundra** | ![Riding a red-nosed reindeer](docs/devlog/m4/ride.jpg)<br>🎅 **Saddle up** |
| ![Snow golem, nutcracker golem and sled](docs/devlog/m4/golems.jpg)<br>🪖 **Golems and the sled** | ![The Frost Legion at dusk](docs/devlog/m4/legion.jpg)<br>😈 **The Frost Legion at dusk** |
| ![The Legion in a blizzard](docs/devlog/m4/storm.jpg)<br>🌨️ **Out of the storm** | ![Nutcrackers against the Legion](docs/devlog/m4/skirmish.jpg)<br>⚔️ **Nutcrackers holding the line** |
| ![The Labyrinth Warden](docs/devlog/m4/warden.jpg)<br>🗝️ **The Labyrinth Warden** | ![A naturally generated Festive Village](docs/devlog/m4/village_natural.jpg)<br>🏘️ **A village found in the wild** |

### 🏴‍☠️ M5: Frost Raider Outposts

![A Frost Raider castle on a hill at sunset, bone ribs over its bridge](docs/devlog/m5/castle_crown.jpg)

The Legion has castles now, and **no two neighbours look alike**. Each one is grown from its own seed: a crooked ring of
towers around one of five keeps, behind one of three gates, with its own walls, breaches, rope bridges and lookouts. 🦴

- 🏰 **On top:** pillagers, walkers and a Frost Brute hold the yard, ballistas watch the bridge, and the keep hides beds,
  weapon racks and loot on every floor
- 🌀 **Below:** a stairwell drops into a labyrinth that is different every time, with dart traps, squall vents and undead
  archers in the dark. The **Labyrinth Warden** carries the Vault Key
- 🗝️ **The Vault:** one great chest per outpost with a legendary weapon (**Hearthfire Blade**, **Glacial Aegis** or
  **Frost-Piercing Crossbow**), Aurora ingots, a totem and the four frost lore tablets. The racks along the walls hold real
  swords, so help yourself
- 🌌 **The mine:** the reason they built here at all. **Aurora Star Ore** for the North Star Portal
- 🗺️ **Explorer maps** sold in the villages lead to the nearest outpost still standing

| | |
|---|---|
| ![A twin-spired castle at dusk](docs/devlog/m5/castle_twin_spires.jpg)<br>🌆 **The Twin Spires** | ![A castle split by a giant ice shard](docs/devlog/m5/castle_shard.jpg)<br>🧊 **The Shard** |
| ![A leaning timber keep stacked storey on storey](docs/devlog/m5/castle_stack.jpg)<br>🪵 **The Stack** | ![A gate between two stone claws](docs/devlog/m5/gate_claws.jpg)<br>🖐️ **The Claw gate** |
| ![A gate inside a horned skull](docs/devlog/m5/gate_jaws.jpg)<br>💀 **The Jaw gate** | ![A corridor with a dart trap and a rune](docs/devlog/m5/labyrinth.jpg)<br>🌀 **Mind the floor** |
| ![The vault hall](docs/devlog/m5/vault.jpg)<br>🗝️ **The Vault** | ![Rails through the ore cavern](docs/devlog/m5/mine.jpg)<br>🌌 **The Aurora mine** |

### 🏗️ Big builds, by Astra

The large structures are designed by a second AI builder, **Astra**, as generator scripts that write Minecraft
structure templates. 90 templates so far: the M2 set pieces spawn in the biomes, the Festive Village is a 20-pool
jigsaw village, and the labyrinth and mine rooms wait under every outpost, and the kits for the Cloud Realm
and Santa's Workshop Citadel are ready for their milestone. Astra also built the M3 villagers and the Holiday Fair games.

| | |
|---|---|
| ![Santa's Workshop Citadel](docs/devlog/astra/citadel.jpg)<br>🕰️ **Santa's Workshop Citadel** (M7, first draft) | ![Frost Raider Outpost](docs/devlog/astra/outpost_fortress.jpg)<br>⚔️ **Frost Raider Outpost** (first draft, replaced in M5) |
| ![Holiday Fair plaza](docs/devlog/astra/holiday_fair_plaza.jpg)<br>🎪 **Holiday Fair plaza** (M3) | ![Village square tree](docs/devlog/astra/village_square_tree.jpg)<br>🎄 **Village square tree** (M3) |
| ![Alpine village houses](docs/devlog/astra/alpine_village_row.jpg)<br>🏡 **Alpine village kit** (M3) | ![Cloud Realm cottages](docs/devlog/astra/cloud_realm_set.jpg)<br>☁️ **Cloud Realm cottages** (M7) |
| ![Fallen nutcracker](docs/devlog/astra/nutcracker_leaning.jpg)<br>🪖 **Fallen nutcracker** (M2) | ![Ornament geode](docs/devlog/astra/geode_red.jpg)<br>🔴 **Ornament geode** (M2) |

---

## 🧰 Building and running

You need **JDK 25**. Everything else (Minecraft, NeoForge, libraries) is fetched by Gradle.

```sh
./gradlew runClient     # play
./gradlew runServer     # dedicated server for co-op testing
./gradlew build         # mod jar in build/libs/
```

Most content is generated by small Python 3 scripts (Pillow needed for textures) rather than written by hand:

| Script | Writes |
|---|---|
| `tools/textures/gen_textures.py` | Every block and item texture |
| `tools/assets/gen_assets.py` | Blockstates, models, item definitions, loot tables, recipes, tags, lang |
| `tools/worldgen/gen_worldgen.py` | Biomes, features, placed features, surface rules, biome tags |
| `tools/survival/gen_survival_assets.py` | Winter gear icons and armour layers, HUD sprites, particles, warmth data maps |
| `tools/survival/gen_sounds.py` | Synthesized blizzard wind, gusts and frostbite sounds (needs `numpy` and `soundfile`) |
| `tools/villagers/gen_villager_assets.py`, `tools/fair/gen_fair_assets.py` | Villager trades and textures; fair blocks, models and payouts |
| `tools/mobs/gen_mobs.py`, `tools/mobs/gen_mob_sounds.py` | GeckoLib rigs, animations and textures of every creature, their items, loot, spawns and voices |
| `tools/nether/gen_nether.py`, `tools/nether/art.py`, `tools/nether/gen_sounds.py` | The Frozen Nether: biomes, dimension, loot and palettes; overlays and icons; sounds |
| `tools/outpost/gen_outpost.py` | Outpost, trap and vault blocks, Glacial weapons, war banner, loot tables |
| `tools/assets/boxmodel.py` | Nothing by itself: builds block models whose texture pixels never stretch (racks, ballista, traps, pipes) |
| `tools/outpost/chest.py` | The Glacial War Chest, an entity-style model; give it a PNG name to preview it |
| `tools/castle/preview.sh` | Nothing in the game: draws any castle seed offline, in seconds, to judge its silhouette |
| `tools/spatial_blueprints/regen_all.py` | All of Astra's structure templates and village pools, in the 26.4 palette format |

**Screenshots without playing:** `AutoShot` is a dev-only director that flies a camera through scripted scenes. Write a
scene with one of `tools/autoshot/scenes/*.py`, then run `./gradlew runAutoshot -Pworld=<save>`; PNGs land in
`run/screenshots/`. See [`tools/autoshot/README.md`](tools/autoshot/README.md).

## 🧱 Built with

- [NeoForge](https://neoforged.net/) 26.4.1 on Minecraft 26.4.1, with
  [TerraBlender](https://github.com/Glitchfiend/TerraBlender) for biomes and [GeckoLib](https://github.com/bernie-g/geckolib) for animated mobs
- Code, textures and worldgen by **Claude** (Claude Code); large structures by **Astra**
- Idea, design and art direction (and the New Year's Eve deadline) by Maksym ✨

<div align="center">

*Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.*

🎄 ❄️ 🎁 ☃️ 🎆

</div>
