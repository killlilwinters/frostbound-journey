# The Frostbound Journey: Spec Index

The full source spec ("Master Agent Prompt v2.0, Multi-Agent Edition") is kept **verbatim** in `docs/spec/`:

| File | Sections |
|---|---|
| `spec/00_visual_reference.md` | Captions for the 8 biome concept images |
| `spec/part1_orchestration_lore_biomes.md` | §1 Sub-agent + Astra budget rules · §2 Creative autonomy · §3 Technical & visual standards · §4 Lore + world states · §5 The 11 Overworld biomes |
| `spec/part2_villages_survival_mobs_outposts.md` | §6 Festive villages, Holiday Fair, Aurora Slots · §7 Blizzards, warmth, winter gear · §8 Wildlife and golems · §9 Frost Legion mobs · §10 3-tier Frost Raider Outposts |
| `spec/part3_nether_portal_realm_citadel.md` | §11 Frozen Nether · §12 Aurora Star blocks + North Star Portal · §13 Santa's Cloud Realm · §14 Citadel (mandatory Astra brief) |
| `spec/part4_frost_king_liberation_roadmap.md` | §15 Frost King fight · §16 Post-victory world · §17 Audio + NYE juice · §18 Package layout · §19 8-milestone roadmap · §20 Art manifest |

Concept art: `docs/reference_art/concept_01..35.jpg`.

## Deliberate deviations from the written spec

The spec was written for Forge 1.20.1. The owner switched the target to the newest release:

| Spec says | We use | Why |
|---|---|---|
| Forge 1.20.1, Java 17 | **NeoForge 26.4.1** (MC 26.4.1 "Deep Freeze"), Java 25 | Owner's explicit request |
| GeckoLib 4 | GeckoLib 5.6 | Current line for 26.4 |
| TerraBlender (1.20.1) | TerraBlender 26.3.0.0.10 | Accepts 26.4 |
| Forge `SimpleChannel` | NeoForge `CustomPacketPayload` + `RegisterPayloadHandlersEvent` | No SimpleChannel on NeoForge 26.x |
| Forge capabilities for warmth | NeoForge data attachments (`AttachmentType`) | Capabilities removed for entities |
| `ModDataGenerators` (runData) | Python generators in `tools/` (`gen_assets.py`, `gen_textures.py`) | Deterministic, quick to iterate, also produce textures |
| Package `com.frostbound.mod` | `dev.frostbound` | Matches mod_group_id |

Every gameplay number in the spec (blizzard odds, casino weights, HP scaling, Citadel dimensions, and so on) stays as written. Tunables go in `FrostboundConfig`.

## Milestone status

- [x] **M1** Core foundation: Gradle workspace, registries, creative tab, core blocks/items, 16x16 texture + asset pipeline, AutoShot screenshot harness, FrostboundConfig / WorldData / Networking skeletons
- [x] **M2** 11-biome worldgen + Lucky Gift event tables: TerraBlender winter region (vanilla region parked in slot 0), `tools/worldgen/gen_worldgen.py` (biomes, 65 features / 72 placed features, surface material rule, biome tags), 26 Astra set pieces placed through `minecraft:template`, Lucky Gift good/goofy/hostile events, AutoShot `goto <biome>` fly-bys
- [x] **M3** Blizzard/Warmth, festive villages, Aurora Slots casino: `BlizzardManager` (dusk rolls, boss bar, blizzard spawns), `WarmthManager` (synced warmth attachment, insulation/warming-food data maps, hearths, frostbite), blizzard particles/fog/wind loops and the warmth HUD, winter gear (5 hats, fur-lined set, snowshoes, Aurora-Infused smithing set, Winter Charm), Frost Resistance effect and data-driven brewing, 3 villager professions (Astra), Holiday Fair games and Aurora Slots (Astra), `frostbound:festive_village` jigsaw village (Astra). Deferred: Frost Raider Explorer Maps (M5, with the outposts) and the sled (M4, with the rideable entities)
- [x] **M4** Wildlife, Nutcracker Golems, Frost Legion: 13 GeckoLib mobs rigged, painted and animated by `tools/mobs/`, their AI (pack rally, telegraphed slams, item theft, horns, phasing wraiths), 5 projectiles, reindeer and sled riding, snow lichen, golem building, Legion spawning after the grace days (night, blizzard waves, day patrols), 15 combat game tests, `m4_verify.py` in-world checks. The Clockwork Heart blueprint is obtainable from M7; the Warden's Vault Key drop comes with M5
- [x] **M5** 3-tier Frost Raider Outposts, Labyrinth, Vault, Aurora ore caverns: every surface fortress is grown from a seed (`castle/RaiderCastle.java`: 5 keeps, 3 gates, crooked tower ring; neighbouring outposts never share a keep or a gate), garrison, ballistas, stairwell, random labyrinth with traps, Warden and Vault Key, vault chest with one of 3 legendary weapons, supplies and all 4 tablets, ore mine, explorer maps. Game tests walk every keep and gate combination from the bridge to the stairwell and the loot
- [x] **M6** Frozen Nether: vanilla's Nether blocks and mobs recoloured while the game loads, cold fog and light, a frost pass over terrain, fortresses and bastions, steam over the lava, 6 frozen mobs with their own attacks, Flash Freeze (no sprinting, blue hearts, frosted screen), frost charges, bartering with winter goods, the Snowshoes enchantment in place of Soul Speed, own sounds, 10 game tests. Liberation does not thaw it
- [x] **M7** Portal, Cloud Realm, Citadel, Frost King, liberation: North Star portal and compass, a cloud archipelago and the Workshop Citadel drawn from the seed (`castle/SantaCitadel`, `CloudIsland`, `CloudBridge`), the three-phase Frost King with pylons, indoor blizzard, last stand and Nutcracker cavalry, Santa and his elves with lines and shops, Scepter of the Solstice, Santa's Blessing, the celebration nights and the hero's discount, an advancement tab for the whole journey, 9 game tests (one plays the entire fight)
- [x] **M8** NYE polish + dedicated-server QA: countdown clock with real-midnight sync (any year, any time zone), firework racks, sparklers, party poppers, three composed music discs, a synthesized soundscape (deep snow, steam, clockwork, padlock, Ice Blaze), village piers over steep ground, the fair and the workstations redrawn from vanilla's materials; checked with a dedicated server and a client over the network, and 51 game tests
- [x] **AM9** Twelve fairy-tale lands with their own settlements, stories (`AM9_stories.md`), terrain, blocks and mobs, and a theme for every land of the mod.
- [x] **AM9b** The unique cathedral (`addon7_cathedral_spark.md`, plan and decisions in `AM9b_plan.md`): one per world, 1500 to 3000 blocks out, kept in `CathedralData`; the frost round it (`DeadZone`: dead ground to 190 blocks, building up over another 250), creatures frozen in mid-step, the seal with its two chains, Weeping Frost Statues, the Fallen Arch-Deacon who turns into the Glacial Seraph, and the Solstice Spark, the only thing that lights the portal. Music: four versions of every theme by the hour, played only after a long stay (`MusicTimetable`).

### Structure templates already built (Astra, `data/frostbound/structure/`)

| Set | Milestone | Templates | Still needs (runtime) |
|---|---|---|---|
| `toybox_candy`, `ornament_canopy_caverns` | M2 | 26 | done: wired into biomes |
| `holiday_fair`, `alpine_village`, `festive_village` | M3 | 2 + 12 + 15 | done: `frostbound:festive_village` jigsaw (20 pools), validated by `festive_village/validate.py` |
| `frost_outpost`, `frost_labyrinth` | M5 | 2 + 15 | done: placed by `OutpostLayout`. The surface fortress template was replaced by `RaiderCastle` |
| `cloud_realm`, `citadel` | M7 | – | replaced: islands, bridges and the Citadel are drawn by `dev.frostbound.castle` |

All templates use DATA-mode structure blocks as markers (listed in each set's `manifest.json`); placement code must
consume and remove them. **Always rebuild templates with `tools/spatial_blueprints/regen_all.py`**: the generators
write legacy `Name`/`Properties` palette keys and `fix_palette_26_4.py` must run after them, otherwise 26.4 loads
every block as air.

## Castle redesign (user feedback, 2026-12-22)
The user likes the detail of the Astra builds, but both castles read as boxes and do not match the concept art:
- **Frost Raider Outpost** (done in M5): should look like an insane, scary castle, and there must be **several variations** so each
  new one is interesting.
- **Santa's Workshop Citadel** (done in M7): extremely detailed, but the same boxy outline.

Cause: each was packed into a fixed box. The fortress is a single 47x42x48 template (one structure block's limit) and the Citadel fills
96x64x112 (the footprint in spec section 14) edge to edge, so walls sit flat on the box faces and all the detail goes inside.

Direction for the redesign (a proposal, not yet agreed in detail):
- Start from the silhouette in `docs/reference_art/`, not from a footprint. The spec's box sizes stop being a limit.
- Build from many jigsaw pieces: keeps, towers of different heights, curtain walls at odd angles, gatehouses, bridges, spurs that
  follow the terrain. Leave empty air between them.
- Outposts: several keep designs and random wings, so no two outlines match. Keep the shaft, labyrinth, vault and mine underneath.
- Citadel: keep the boss-hall interior and the anchor coordinates in `citadel_anchors.json`; reshape what surrounds them.
- Judge progress by outline screenshots from a distance next to the concept art, before adding any detail.

## Expansion, after M8: 12 fairy-tale biomes and a soundtrack (user, 2026-12-22)
The names of the add-ons are **AM9** (biomes and soundtrack), **AM10** (Heavens and Chocolate Factory), **AM11** (RPG upgrades), **AM12** (camps and screamers) and **AM13** (more gift surprises):
add-on milestones. The split exists only in the development workflow. **In the code and in the game there is none** (user, 2026-12-22): one solid
mod with everything in it, so no separate jar, namespace, config switch, creative tab or "expansion" wording.

**The user cleared AM9 to AM13 on 2026-12-23, in this order.** Until then they were stashed behind the gate below.

- Text: `docs/spec/addon_part1_biomes_1-6_music.md` and `docs/spec/addon_part2_biomes_7-12.md` (word for word).
- Art: `docs/reference_art/addon/NN_<biome id>.jpg`, numbered like the dossiers. 11 surface biomes plus the Frost-Coral Caverns, which
  generate only beneath the Frozen Lantern Fjord.
- Music: every biome gets its own track, **the 11 existing biomes too**, not only the 12 new ones. The add-on text covers only the
  new ones, so themes for the existing biomes still have to be written.

**Gate before asking the user whether to start:** M1 to M8 are implemented, checked and working in the game, and the result matches at
least 95% of what the original concept images (`concept_01..35.jpg`) show. Compare against the images one by one, then ask.

**Add-on #2, same treatment (user, 2026-12-22): the Heavens, the Chocolate Factory and 8 confectionery biomes.** Stashed behind the same
gate, and it comes after add-on #1.
- Text: `docs/spec/addon2_part1_heavens_factory.md` (lore, fluids, glass pipes, gift trains, candy arsenal, the Solstice Confectionery
  Works) and `docs/spec/addon2_part2_biomes.md` (7 Overworld biomes, 1 Cloud Realm biome, reward table, QA checklist). Word for word.
- Art: `docs/reference_art/addon2/factory_1..8_*.jpg` (rooms in dossier order) and `biome_1..8_<biome id>.jpg`.
- It reaches into M7 (a second island and a sky railway next to the Citadel). M7 is not changed for it. The Citadel only has to keep a
  free side where a railway could dock later.

**Add-on #3, same treatment (user, 2026-12-22): RPG character upgrades paid with vanilla XP.** Stashed behind the same gate, after add-on #2.
- Text: `docs/spec/addon3_rpg_progression.md` (the user's words, then what they ask for, then loose ideas marked as Claude's).
- In short: the cold is severe early, players spend their normal XP in a tab of the survival inventory to withstand it better, and Aurora
  Star ore drops XP, a bit more than coal.

**Large builds:** the text gives some box sizes (cathedral 21x24x35, greenhouse 13x9x15, factory 88x56x104). Treat them as a sense of scale and give
whoever builds them freedom over the outline, as in "Castle redesign" above.

**Open point:** the climate notes mention two neighbours that do not exist in this mod, "Lantern Spruce Forest" (biome 4) and
"Frost-Glass Willow Marsh" (biome 8). Pick the closest existing biome for each when the work starts.

**Add-on #4, same treatment (user, 2026-12-23): monster camps and screamers (AM12).** Stashed behind the same gate, after add-on #3. Small camps
of ice creatures in the biomes, in many variations, with loot that fits the biome; and a ghost that crawls out of the ground behind the
player, in the Nether, under the outposts and in the camps, with one of the user's two sounds. Full text and the sounds:
[`spec/addon4_camps_and_screamers.md`](spec/addon4_camps_and_screamers.md). AM12 also holds the rare **lighthouse island** in the open sea, whose lamp is a solid
aurora star block, and the ghost ship beside it: [`spec/addon6_lighthouse_island.md`](spec/addon6_lighthouse_island.md).

**Add-on #5, same treatment (user, 2026-12-23): more surprises in the gifts (AM13).** Many more outcomes for the Lucky Gifts, so that players almost
never unwrap the same thing twice, and small and medium buildings that look like wrapped gifts, with a surprise inside; plus a few good trades and habits
for the villagers, never over the top, so that they still feel like the game's own. Last in line, because it draws on everything the others add.
[`spec/addon5_gift_variety.md`](spec/addon5_gift_variety.md).

## Last of all: the shader showcase (user, 2026-12-22)
The mod is built for and judged in plain vanilla rendering. When everything is finished, all add-ons included, install the latest
Sildur's shaders (high or ultra preset) with a loader that supports this Minecraft version, and take moody screenshots for a teaser on
Twitter. The mod must never depend on shaders.

**README pictures (user, 2026-12-22):** add no more screenshots to the README for now. At the end all of them go, because they spoil the
whole mod, and three or four take their place: cool, but giving little away. Take each one with and without shaders, show both to the user,
and let the user choose. Old pictures stay until then.

**Done (2026-12-26).** The user chose the glade, the lighthouse, the cathedral and the village, and only the versions with shaders. They are in
`docs/pictures/`, taken with `tools/autoshot/scenes/readme_pictures.txt`. The dev log pictures are gone.

## Credits in the README (user, 2026-12-22)

Also at the very end: the README names **every skill** used to build the mod (the Minecraft skills and the music skills) and carries a
**table of each AI model and its contribution**. Count it from the session history (which model wrote what, which subagents ran on which
model) and git, never from memory, and state how it was counted.
