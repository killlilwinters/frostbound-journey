<div align="center">

<img src="docs/icon.png" width="240" alt="The Frostbound Journey icon: a grinning blue Snowball Goblin in a Santa hat">

# ❄️ The Frostbound Journey 🎄

**A winter total-conversion survival adventure for Minecraft 26.4.1 "Deep Freeze"**

*Built for one long, snowy co-op night with friends: New Year's Eve 2026* 🎆

![NeoForge 26.4.1](https://img.shields.io/badge/NeoForge-26.4.1-c9652b?style=flat-square)
![Java 25](https://img.shields.io/badge/Java-25-5382a1?style=flat-square)
![Milestones](https://img.shields.io/badge/milestones-17%20of%2017-3a9e5c?style=flat-square)

![A black cathedral at midnight, seen from below, with the full moon between its two towers and the aurora behind it](docs/pictures/cathedral.jpg)

</div>

---

## 📜 The story so far

Just before New Year's Eve, **the Frost King**, an ancient sovereign of eternal winter, struck a deal with the
Pillagers. Their Frost Legion stormed **Santa's Cloud Realm**, overwhelmed the clockwork Nutcracker Golems and sealed
Santa inside a Glacial Prison Cage in his own steampunk workshop.

The curse spilled into every dimension. The Overworld froze into a strange, glittering winter where festive anomalies
erupt from the snow, and the Nether choked into an ash-gray, sub-zero wasteland. The only way up to the Cloud Realm is
a portal forged from **Aurora Star Ore**, and the Legion has built Frost Raider Outposts on top of every vein. And the
only spark that can light it hangs in chains over the altar of a cathedral that nobody has come back from. ⛪

Grab a mug of cocoa ☕, gather your friends, and go get Santa back before the clock strikes midnight. 🕛

## 📸 A look around

Just a few places, so that there is something left for you to find.

![A striped lighthouse on a rock among icebergs, its beam crossing the aurora, with a pale green ship at its pier](docs/pictures/lighthouse.jpg)

*Somebody still lights the lamp out there. Whose ship that is, better ask in daylight.* 🌊

![A snowy village with a Christmas tree and striped market stalls, in the last light of the day](docs/pictures/village.jpg)

*Get your shopping done before dark. And mind the two towers on the horizon.* 🎪

![Tall pines wrapped in strings of lights around a clearing, under the aurora](docs/pictures/glade.jpg)

*Nobody remembers hanging up all these lights.* ✨

All four pictures, the one at the top included, were taken with shaders and a long view. The next chapter tells how to get the same.

---

## 🌟 For the best experience

You **need** these two, or the game will not start with the mod:

| Mod | Version | What for |
|---|---|---|
| [GeckoLib](https://modrinth.com/mod/geckolib) | 5.6 or newer | Moves the creatures |
| [TerraBlender](https://modrinth.com/mod/terrablender) | 26.3.0.0.10 or newer | Puts the winter lands into the world |

And these make it **as pretty as in the pictures**. The mod works fine without them, but it knows them: with them, the aurora and the lighthouse
keep shining, the ghost ship gets its green glow, and the ice stays ice as far as you can see.

| | Version we used | What it does |
|---|---|---|
| ⚡ [Sodium](https://modrinth.com/mod/sodium) | 0.9.4 | Makes the game run faster. Iris needs it |
| 🌈 [Iris](https://modrinth.com/mod/iris) | 1.12.5 | Lets the game use shaders |
| 🌅 [Sildur's Vibrant Shaders](https://sildurs-shaders.github.io/) | 2.03 Extreme-VL | Sunlight, long shadows, glowing lanterns, water like a mirror |
| 🏔️ [Distant Horizons](https://modrinth.com/mod/distanthorizons) | 3.5.0 | Shows the land far beyond the usual edge, so the cathedral can stare at you from the village |

**Our settings, if you want exactly the same look:**

- **Sildur's:** *Shadows Render Distance* 300, *Shadows Resolution* 4096, *Moonlight* 0.006, and for the light of lamps red 1.2, green 0.7, blue 0.4.
- **Sildur's, before you go to the Nether:** *Minimum Light* 0.020 (Advanced Settings, Emissive Light). Out of the box, the pack leaves the Nether almost
  black. This also brightens caves and nights a little, so turn it back to 0.003 afterwards if you like them dark.
- **Distant Horizons:** *Vertical Quality* High (with Medium, bridges and towers look smeared from far away) and a render distance of 48 chunks.

**Good to know:**

- Extreme-VL is the heaviest edition of Sildur's and wants a strong graphics card. If the game stutters, take a lighter one, such as High.
- Distant Horizons fills in the far land little by little, so give it some time in a new world.
- Playing with friends? Everyone needs the mod itself, GeckoLib and TerraBlender. The four pretty ones are up to each player. With Distant
  Horizons on the server as well, it sends the far land to everyone who has it.

---

## 🗺️ Roadmap

| | Milestone | Tag |
|---|---|---|
| ✅ | **M1** Core foundation: blocks, items, textures, saved world state, screenshot director | [`m1-foundation`](../../tree/m1-foundation) |
| ✅ | **M2** 11 hand-crafted winter biomes and Lucky Gift surprises | [`m2-biomes`](../../tree/m2-biomes) |
| ✅ | **M3** Blizzards and warmth, winter gear, festive villages, Holiday Fair and the Aurora Slots casino | [`m3-winter-villages`](../../tree/m3-winter-villages) |
| ✅ | **M4** Winter wildlife, Nutcracker Golems, the Frost Legion, sleds and reindeer rides | [`m4-frost-legion`](../../tree/m4-frost-legion) |
| ✅ | **M5** Three-tier Frost Raider Outposts, the Labyrinth, the Vault and the Aurora ore caverns | [`m5-frost-outposts`](../../tree/m5-frost-outposts) |
| ✅ | **M6** The Frozen Nether: ice over fire, six frozen mobs and Flash Freeze | [`m6-frozen-nether`](../../tree/m6-frozen-nether) |
| ✅ | **M7** North Star Portal, Santa's Cloud Realm, the Citadel, the Frost King and liberation | [`m7-frost-king`](../../tree/m7-frost-king) |
| ✅ | **M8** New Year's Eve: the countdown clock and firework racks, party toys, three music discs, a layered soundscape and dedicated-server testing | [`m8-new-year`](../../tree/m8-new-year) |
| ✅ | **AM9** 12 fairy-tale biomes, and an original soundtrack with a theme for every biome in the mod | [`AM9`](../../tree/AM9) |
| ✅ | **AM9b** One lonely cathedral on a dead black hill, its keeper, and the only spark that can open the way up. Every land's theme now has a morning, day, evening and night version | [`AM9b`](../../tree/AM9b) |
| ✅ | **AM10** Santa's realm grows into the Heavens: the Chocolate Factory, gift trains and 8 confectionery biomes | [`AM10`](../../tree/AM10) |
| ✅ | **AM10b** Living villages: the cowboy town of Almond Gulch, an archery range, dressed-up golems and raids out of the cold | [`AM10b`](../../tree/AM10b) |
| ✅ | **AM11** RPG character upgrades: spend your normal XP in a new inventory tab and learn to withstand the winter | [`AM11`](../../tree/AM11) |
| ✅ | **AM12** Monster camps scattered through the biomes, a lighthouse far out at sea, and something that crawls out of the ground behind you | [`AM12`](../../tree/AM12) |
| ✅ | **AM13** Many more surprises in the Lucky Gifts, so you almost never unwrap the same thing twice, giant gifts in the land to break into, and livelier villagers | [`AM13`](../../tree/AM13) |
| ✅ | **AM13b** Cotton candy trees with crowns like wool, and a land of their own for them, with raccoons that wash their supper | [`AM13b`](../../tree/AM13b) |
| ✅ | **AM14** The whole mod in 22 languages, starting with Ukrainian: 4,803 texts each, written and then read a second time | [`AM14`](../../tree/AM14) |

\* **M** is a milestone, **AM** is an add-on milestone: it joined the plan later, so it is built after M1 to M8. The split only
describes the order of work. In the game there is none: it is all one mod. 🎄

The full design lives in [`docs/spec/`](docs/spec) (with the original concept art in
[`docs/reference_art/`](docs/reference_art)); [`docs/SPEC.md`](docs/SPEC.md) indexes it and tracks progress.
Run `gen_assets.py` after the other generators: it merges their lang and tag fragments.

---

## 🌍 Languages

The whole mod can be played in 22 languages: every block and creature, every skill, sign, letter, book and bad pun.

| | |
|---|---|
| **The Americas** | English (United States), Spanish (Latin America) |
| **Eastern and Central Europe** | Ukrainian, Polish, Czech, Slovak, Belarusian |
| **Western and Southern Europe** | German, French, Dutch, Italian, Spanish (Spain), Portuguese |
| **The North** | Swedish, Norwegian, Estonian, Latvian, Lithuanian |
| **Asia** | Chinese (Simplified), Japanese, Korean, Kazakh, Turkish |

Close relatives such as Austrian German or Canadian French get the text of their nearest neighbor instead of English. All of it is
written and read a second time by Claude, not by native speakers. If something sounds wrong in your language, corrections are very
welcome: [`tools/lang/README.md`](tools/lang/README.md) tells how the texts are kept.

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
| `tools/survival/gen_survival_assets.py` | Winter gear icons and armor layers, HUD sprites, particles, warmth data maps |
| `tools/survival/gen_sounds.py` | Synthesized blizzard wind, gusts and frostbite sounds (needs `numpy` and `soundfile`) |
| `tools/villagers/gen_villager_assets.py`, `tools/fair/gen_fair_assets.py` | Villager trades and textures; fair blocks, models and payouts |
| `tools/mobs/gen_mobs.py`, `tools/mobs/gen_mob_sounds.py` | GeckoLib rigs, animations and textures of every creature, their items, loot, spawns and voices |
| `tools/nether/gen_nether.py`, `tools/nether/art.py`, `tools/nether/gen_sounds.py` | The Frozen Nether: biomes, dimension, loot and palettes; overlays and icons; sounds |
| `tools/outpost/gen_outpost.py` | Outpost, trap and vault blocks, Glacial weapons, war banner, loot tables |
| `tools/party/gen_party.py`, `tools/party/gen_party_sounds.py` | The countdown clock, firework racks, party toys and music discs; bells, pops and sparks |
| `tools/soundscape/gen_soundscape.py` | Deep snow, steam, clockwork, the vault's padlock and the Ice Blaze's chimes |
| `tools/music/<song>/compose.py`, `tools/music/export.py` | The scores of the music discs, every note written out; the finished records |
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
- Idea, design and art direction (and the New Year's Eve deadline) by Maksym ✨
- The bells, the drum and the shrill violin you may hear right behind you: arranged by Claude in a chat with Maksym, from recordings of the free orchestra library
  [VSCO 2 Community Edition](https://github.com/sgossner/VSCO-2-CE) (public domain, CC0). The voice that may come after them is
  ["Demonic Woman Scream"](https://freesound.org/people/nick121087/sounds/333832/) by nick121087 (CC0), sent down a frozen hall. Thank you for giving them away! 🎻

## 🤖 The AI models that helped

The mod was made in [T3 Code](https://github.com/pingdotgg/t3code), with Claude Code and Codex working side by side. This is who did what:

| Model | What it did | Commits | Lines of code | Share |
|---|---|---:|---:|---:|
| 🎅 **Claude Opus 5.6** | Most of M4 to M8 and all the add-ons: creatures, the Frozen Nether, the Frost King, most textures and all of the music | 108 | 109,438 | 85% |
| 🎁 **Astra** (GPT-6.3) | The first great structures: village, fair, outposts, labyrinth and Cloud Realm, plus the fair's games and the villagers' jobs. 75 of the 108 structure files began with it | 8 | 11,174 | 9% |
| ⛄ **Claude Opus 5.5** | The foundation (M1 to M3): the first blocks and textures, the first 11 biomes, blizzards, warmth and winter gear | 10 | 8,212 | 6% |
| 🔧 **Claude Sonnet 5.6** | Installed the music skill, its synthesizer and its sound banks | | | |
| 🧦 **Claude Haiku 5.5** | Installed the Minecraft skills and answered questions on the side | | | |

Opus 5.6 also wrote the translations. It did the Ukrainian itself, and 41 helper agents on the same model translated or proofread the
rest: 4,803 texts in each of 22 language files. They are not in the line count.

**How it was counted:** every line of Java, Python and shell script in the mod at [`AM14`](../../tree/AM14) goes to the model that wrote
the commit it comes from. Files written by scripts, such as textures, models and structures, are left out. T3 Code's history told
which model was at work when, and which helpers it sent out. You can count again with
[`tools/dev/who_wrote_it.py`](tools/dev/who_wrote_it.py).

## 🎓 The skills they used

| Skill | From | Used for |
|---|---|---|
| `minecraft-modding` | [minecraft-agent-skills](https://github.com/Jahrome907/minecraft-agent-skills) | The groundwork of the mod, the fair's games, the villagers' jobs and the labyrinth |
| `minecraft-world-generation` | [minecraft-agent-skills](https://github.com/Jahrome907/minecraft-agent-skills) | The structures: biome landmarks, villages, the fair, the outposts, the Cloud Realm and the Citadel |
| `minecraft-testing` | [minecraft-agent-skills](https://github.com/Jahrome907/minecraft-agent-skills) | Tests for those structures, the fair and the villagers |
| `minecraft-resource-pack` | [minecraft-agent-skills](https://github.com/Jahrome907/minecraft-agent-skills) | Checking the textures and models of the winter villagers |
| `music-production` | [music-skill](https://github.com/owoevan-dev/music-skill) | The first three music discs, written note by note |

One more was installed for the soundtrack and never needed: `game-audio-director` from
[AlterLab GameForge](https://github.com/AlterLab-IEU/AlterLab_GameForge). Thank you to everyone who wrote them! 💙

<div align="center">

*Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.*

🎄 ❄️ 🎁 ☃️ 🎆

</div>
