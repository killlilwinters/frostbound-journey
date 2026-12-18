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
- [ ] **M2** 11-biome worldgen + Lucky Gift event tables
- [ ] **M3** Blizzard/Warmth, festive villages, Aurora Slots casino
- [ ] **M4** Wildlife, Nutcracker Golems, Frost Legion
- [ ] **M5** 3-tier Frost Raider Outposts, Labyrinth, Vault, Aurora ore caverns
- [ ] **M6** Frozen Nether
- [ ] **M7** Portal, Cloud Realm, Citadel (Astra), Frost King, liberation
- [ ] **M8** NYE polish + dedicated-server QA
