<div align="center">

# ❄️ The Frostbound Journey 🎄

**A winter total-conversion survival adventure for Minecraft 26.4.1 "Deep Freeze"**

*Built for one long, snowy co-op night with friends: New Year's Eve 2026* 🎆

![NeoForge 26.4.1](https://img.shields.io/badge/NeoForge-26.4.1-c9652b?style=flat-square)
![Java 25](https://img.shields.io/badge/Java-25-5382a1?style=flat-square)
![Milestone](https://img.shields.io/badge/milestone-2%20of%208-3a9e5c?style=flat-square)

![The Starlight Tinsel Canopy at dusk](docs/devlog/hero/starlight_tinsel_canopy.jpg)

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
| 🛠️ | **M3** Blizzards and warmth, festive villages, Holiday Fair and the Aurora Slots casino | |
| ⏳ | **M4** Winter wildlife, Nutcracker Golems and the Frost Legion | |
| ⏳ | **M5** Three-tier Frost Raider Outposts, the Labyrinth, the Vault and the Aurora ore caverns | |
| ⏳ | **M6** The Frozen Nether | |
| ⏳ | **M7** North Star Portal, Santa's Cloud Realm, the Citadel, the Frost King and liberation | |
| ⏳ | **M8** New Year's Eve polish and dedicated-server testing | |

The full design lives in [`docs/spec/`](docs/spec) (with the original concept art in
[`docs/reference_art/`](docs/reference_art)); [`docs/SPEC.md`](docs/SPEC.md) indexes it and tracks progress.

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

### 🏰 Big builds, by Astra

The large structures are designed by a second AI builder, **Astra**, as generator scripts that write Minecraft
structure templates. 76 templates so far: the M2 set pieces now spawn in the biomes, and the kits for villages,
outposts, the Cloud Realm and Santa's Workshop Citadel are ready for their milestones.

| | |
|---|---|
| ![Santa's Workshop Citadel](docs/devlog/astra/citadel.jpg)<br>🕰️ **Santa's Workshop Citadel** (M7) | ![Frost Raider Outpost](docs/devlog/astra/outpost_fortress.jpg)<br>⚔️ **Frost Raider Outpost** (M5) |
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
| `tools/spatial_blueprints/regen_all.py` | All of Astra's structure templates, in the 26.4 palette format |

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
