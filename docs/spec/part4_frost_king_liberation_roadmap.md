# MASTER AGENT PROMPT v2.0 (MULTI-AGENT EDITION) — PART 4 OF 4

*(Copy everything between the horizontal rules and append directly after Part 3. This completes the entire Master Agent Prompt v2.0.)*

---

## 15. THE FINAL CLIMAX: THE FROST KING (`frostbound:frost_king`)

The battle inside the Great Workshop Hall must stand out as an unforgettable **endgame New Year’s Eve co-op event**—punishing for careless solo rushes, exhilarating when friends communicate, cover each other with shields, and share boss mechanics.

### Model, Animation & Arena Integration

* **Visuals & GeckoLib 4 Rig:** A towering (`3.5-block-tall`) sovereign forged from dark jagged permafrost, crystalline cyan-blue armor plates, spiked icy pauldrons, a jagged icicle crown, blazing cyan eyes, and an oversized runic **Scepter of Eternal Winter**.
* **Blueprint Binding:** Bind `FrostKingArenaManager` directly to the `citadel_anchors.json` coordinate manifest generated from `GPT-6.3-Astra`’s Citadel blueprint (`frost_king_spawn`, `santa_cage_origin`, `pylon_1`–`pylon_3`, `brazier_left`, `brazier_right`, `cavalry_gate_origin`).
* **Dynamic Multiplayer Scaling:**
* When the first player crosses the Great Hall threshold, scan all survival players within a `64-block` radius and scale boss stats cleanly:
* `MaxHP = 500 + (nearbyPlayers - 1) * 225` (e.g., `500 HP` solo, `950 HP` for 3 friends, `1,625 HP` for 6 friends).
* Add spawn wave counts and Pylon HP scale proportionally with player count.
* Displays an ornate icy-blue boss bar: **`THE FROST KING — WINTER SOVEREIGN`**.
* **Arena Respawn Fairness:** Place an optional craftable/activatable `Waystone Bell` or cozy respawn alcove right outside the Great Hall entrance in the West Factory Wing so downed teammates can re-enter after a short respawn timer rather than being stranded back in the Overworld.



### Multi-Phase Co-op Encounter State Machine

1. **Phase 1 (`100%–65% HP`) — *Sovereign of the Frost*:**
* **Glacial Cleave:** Heavy telegraphed scepter sweep (`0.9s` windup with glowing blue arc) dealing high knockback and heavy Frostbite.
* **Permafrost Rupture:** Slams the scepter onto the red velvet carpet, launching `3–5` glowing cyan ground fissures toward random players that erupt into jagged ice spikes `1.2s` later.
* **Royal Guard:** Summons coordinated waves of `Ice Walkers` and `Ice Archers` from the hall's side archways.


2. **Phase 2 (`65%–30% HP`) — *Heart of the Blizzard*:**
* The Frost King leaps to `frost_king_spawn`, encases himself in an impervious **90% Damage-Reduction Blizzard Shield**, and materializes **3 Floating Permafrost Pylons** (`frostbound:permafrost_pylon`) at `pylon_1`, `pylon_2`, and `pylon_3` above the elevated balconies.
* A howling indoor whiteout engulfs the Great Hall, rapidly stacking Frostbite on exposed players.
* **Co-op Coordination Mechanic:**
* Players sprint to `brazier_left` and `brazier_right` to ignite/stoke the **Hearth Braziers** (with Flint & Steel, Fire Charge, or right-click interaction)—projecting glowing golden warmth zones that immediately thaw Frostbite and temporarily imbue nearby players' weapons and bows with `Hearthfire` (bonus damage to ice shields & Pylons).
* While teammates hold off spawning Ice Walkers and keep the Braziers roaring, ranged/climber teammates destroy all 3 Permafrost Pylons. Shattering the final Pylon collapses the Blizzard Shield, clears the indoor storm, and **stuns The Frost King for 6 seconds** (`+50%` vulnerability window!).




3. **Phase 3 (`30%–0% HP`) — *The Shattered Crown*:**
* Overhead chandeliers flicker, decorative frost cracks creep visually across the Great Hall tiles, and the Frost King enters a ferocious final stand:
* **Frost-Blink Dash:** Teleports in a streak of cyan snowflakes behind a targeted player before unleashing a rapid downward slam.
* **Radial Ice Nova:** Expanding knee-high freezing shockwave ring across the carpet (avoidable by timing a sprint-jump or blocking with a Glacial Aegis / Netherite Shield).
* **Desperate Garrison:** Summons `Frost Brutes` to pressure the squad.


* **Heroic Cavalry Climax (`20% HP`):** A brass trumpet fanfare echoes across the hall as **`2–4` Allied Nutcracker Golems** smash through `cavalry_gate_origin`, charging down the red carpet to intercept the Frost Brutes and draw aggro—delivering a cinematic, chaotic co-op finish!



### Defeat & Santa Liberation Sequence

* At `0 HP`, The Frost King rises briefly into the air, fractures with blinding aurora-rainbow light, and detonates in an explosion of stardust, snowflakes, and resonant chime bells.
* Simultaneously, all remaining hostile ice mobs in the Citadel dissolve into harmless snow puffs, the rune-etched **`frostbound:santa_ice_cage`** at `santa_cage_origin` shatters in warm golden sparks, bright festive light fills the Great Hall, and **Santa Claus** descends the grand staircase to thank the players personally.

---

## 16. POST-VICTORY WORLD, SANTA’S REWARDS & SANDBOX ENDGAME

Defeating The Frost King permanently flips `FrostboundWorldData.isSantaRescued = true`, transitioning the server from `CURSED_WINTER` to `LIBERATED_NEW_YEAR`.

### Santa Claus NPC (`frostbound:santa_claus`) & Victory Rewards

* **Indestructible Friendly NPC:** Resides peacefully in the Great Workshop Hall (greeting players by username and reacting if players return wearing festive hats).
* **Granted to Every Boss Participant:**
* **Santa’s Blessing:** Permanent mild `Luck I` + heightened Cold Resistance while exploring Overworld winter biomes.
* **Scepter of the Solstice (Reforged Boss Weapon):** Melee/ranged hybrid weapon that launches arcing aurora-star bolts (`3s` cooldown) and clears localized blizzards/storms when shift-right-clicked toward the sky.
* **Clockwork Heart Blueprint & Drops (`frostbound:clockwork_heart`):** Unlocks the crafting ritual to build and summon loyal **Nutcracker Golems** anywhere in the Overworld to guard villages and player bases against zombies, skeletons, and pillagers.


* **Santa’s Royal Trade Menu:** Offers rare decorative steampunk factory blocks (`Steam Pipes`, `Animated Clockwork Gears`, `Toy Conveyors`, `Solstice Chandeliers`), exclusive festive hats, custom multi-burst New Year’s fireworks, and high-tier enchanted winter gear in exchange for Emeralds, Diamonds, or Solstice Crystals.

### Global World Aftermath

* **Overworld Celebration:** The moment any player steps back through the North Star Portal into the Overworld, a server-wide toast announces: **`The Curse of Eternal Winter is broken! Santa is free!`** Nearby Festive Villages launch synchronized multi-colored firework barrages for 3 consecutive nights, and Winter Villagers apply permanent **"Hero of the New Year"** trade discounts.
* **Restored Overworld Survival:**
* Nighttime Blizzards drop from `70%+` to a rare, cozy scenic `5–8%` occurrence.
* Overworld nights become clear, starry, and calm—standard fences and torches reliably protect bases from normal vanilla zombies, skeletons, and creepers.
* Remaining Ice Legion forces retreat permanently inside unconquered **Frost Raider Outposts** (keeping dungeon raiding replayable indefinitely) and appear only as rare solitary encounters in deep Aurora Glaciers.


* **Enduring Dimensions:**
* **Santa’s Cloud Realm** remains peacefully accessible forever for sky-island building and exclusive resource gathering.
* **The Frozen Nether** stays permanently scarred as a moody, foggy, ash-gray Ancient Debris mining frontier.



---

## 17. AUDIO ATMOSPHERE & NEW YEAR’S EVE INTERACTIVE POLISH ("JUICE")

Elevate the multiplayer New Year’s Eve vibe with tactile, joyful details that friends will immediately play with:

* **Layered Soundscape (`ModSounds`):** Dynamic blizzard wind loops (muffled automatically indoors), crunchy deep-snow footsteps, soft sleigh-bell jingles on trotting Reindeer, rhythmic Note-Block slot machine ticks + jackpot fanfare, heavy stone-and-iron Vault padlock clunks, hissing copper steam vents, ticking clockwork gears inside Santa’s Citadel, and crystalline Ice Blaze chimes.
* **Craftable `New Year’s Countdown Clock` Block (`frostbound:countdown_clock`):**
* Place in your village square or base roof and configure via a clean GUI: set a custom countdown (`10s` to `60m`) OR toggle **Real-World Midnight Sync** (reads server/host local clock!).
* Displays crisp glowing 16x16 pixel digits on its face, tolls deep resonant clocktower bells on the final `10... 9... 8...` seconds, emits a strong Redstone pulse at `00:00`, and automatically triggers linked nearby Dispenser/Firework Racks in a synchronized midnight firework show!


* **Festive Toys & Props:**
* **Handheld `Sparklers`:** Cheap iron-and-gunpowder party wands emitting trailing golden pixel sparks and gentle dynamic light while held (great for group screenshots).
* **Party Poppers:** Right-click to burst harmless colorful pixel confetti particles and a sharp festive *POP!*
* **Flare Guns:** Fire slow-falling bright red or aurora-green flares that illuminate dark Outpost Labyrinths and pierce through Blizzard whiteouts so lost friends can regroup.


* **3 Custom Music Discs** (Rare drops in Outpost Vaults, Solstice Geodes, and Gold Lucky Gifts): *"Midnight Aurora"*, *"Peppermint Waltz"*, and *"Clockwork Toybox"*.

---

## 18. COMPLETE TECHNICAL PACKAGE ARCHITECTURE

Organize the Forge `1.20.1` repository cleanly so code, programmatic `.nbt` spatial generators, and DataGen stay modular and easy to audit:

```text
frostbound-journey/
├── docs/
│   └── reference_art/                     # Visual reference pack for Claude & GPT-6.3-Astra
├── tools/
│   └── spatial_blueprints/                # Python-to-NBT scripts authored by GPT-6.3-Astra + Claude validator
│       ├── generate_citadel_nbt.py        # [Tier 1 Astra] Compiles 4 aligned Citadel .nbt pieces + citadel_anchors.json
│       ├── generate_outpost_nbt.py        # [Tier 2 Optional Astra / Claude] Compiles Surface Outpost + Vault Dais .nbt
│       └── validate_nbt_schematics.py     # [Claude] Verifies block palette, doorway widths >=3, zero orphaned blocks
└── src/main/java/com/frostbound/mod/
    ├── FrostboundMod.java                 # Main mod entrypoint, event bus registration, TerraBlender & GeckoLib init
    ├── config/
    │   └── FrostboundConfig.java          # Blizzard odds, casino weights, boss scaling, void updraft, lava crust toggle
    ├── core/
    │   ├── FrostboundWorldData.java       # Overworld SavedData (isSantaRescued, day counter, blizzard state, flags)
    │   ├── BlizzardManager.java           # Server weather ticker, grace window -> escalation -> liberation curve
    │   └── WarmthManager.java             # Lightweight player warmth capability, shelter & Hot Cocoa Spring checks
    ├── network/
    │   └── FrostboundNetworking.java      # SimpleChannel packets (Blizzard, Warmth, Flash Freeze vignette, Slots, Clock)
    ├── registry/
    │   ├── ModBlocks.java                 # Peppermint, Gingerbread, Solstice Crystals, Aurora Ore/Block, Pipes, Gears, Vault, Slots, Clock
    │   ├── ModItems.java                  # Hats, Parkas, Snowshoes, Aurora Gear, Vault Key, Igniter, Compass, Flare Gun, Foods, Scepter
    │   ├── ModEntities.java               # Wildlife, Golems, Frost Legion, Frozen Nether mobs, Santa, Frost King, Pylons
    │   ├── ModBlockEntities.java          # AuroraSlotMachine, OutpostVaultChest, ClockworkGear, SteamVent, CountdownClock
    │   ├── ModSounds.java                 # All custom sound events
    │   ├── ModParticles.java              # Sugar snow, aurora sparkles, blizzard wind, steam puffs, confetti, frost mist
    │   └── ModCreativeTabs.java           # Curated "The Frostbound Journey" creative tabs
    ├── worldgen/
    │   ├── biome/                         # TerraBlender 100% Winter Region + 10 Surface Biomes + Solstice Crystal Caverns
    │   ├── feature/                       # Candy Cane Arches, Peppermint Pines, Ornament Geodes, Cocoa Springs, Gears, Tinsel Vines, Gift Clusters
    │   ├── structure/                     # Festive Villages, Holiday Fair, 3-Tier Frost Raider Outpost + Labyrinth + Ore Cavern, Citadel
    │   ├── nether/
    │   │   ├── FrozenNetherSurfaceHandler.java  # Gray netherrack, cryo-blue glowstone, muted fungi, optional lava crust
    │   │   └── NetherStructureFrostPass.java    # Lightweight frost & icicle weathering on vanilla Fortresses & Bastions
    │   └── dimension/
    │       ├── CloudRealmChunkGenerator.java    # Sculpted floating cloud archipelago, bridges, cottages, candy canes
    │       └── CloudUpdraftHandler.java         # Co-op void safety updraft recovery
    ├── entity/
    │   ├── passive/                       # Reindeer, FestiveLlama, FestiveSnowGolem, NutcrackerGolem, SantaClausNPC
    │   ├── hostile/                       # IceWalker, IceArcher, FrostWraith, SnowballGoblin, FrostPillager, FrostBrute, UndeadIceMan, LabyrinthWarden
    │   ├── nether/                        # IceBlaze (Flash Freeze), IcePiglin, IcePiglinBrute, FrostGhast, CryoSlime
    │   └── boss/
    │       ├── FrostKingEntity.java       # 3-phase GeckoLib boss + dynamic multiplayer HP scaling
    │       ├── PermafrostPylonEntity.java # Phase 2 destructible balcony pylons
    │       └── FrostKingArenaManager.java # Binds citadel_anchors.json, Braziers, Cage shatter & Nutcracker cavalry
    ├── client/
    │   ├── render/                        # GeckoLib renderers, Emissive layers, Aurora Skybox, Portal & Frozen Nether Fog Handler
    │   └── hud/                           # Blizzard bar, Frostbite hearts, Flash Freeze screen vignette, Slot & Clock GUIs
    └── datagen/
        └── ModDataGenerators.java         # Automated BlockStates, ItemModels, Recipes, LootTables, Tags, Worldgen JSONs

```

---

## 19. 8-MILESTONE MULTI-AGENT BUILD & VERIFICATION ROADMAP

Execute strictly **one milestone at a time**. Run `./gradlew runData` and `./gradlew build` after every milestone and resolve all compiler/registration errors before advancing. Respect the **Model Budget Gates** below so `GPT-6.3-Astra` quota is never wasted.

* **Milestone 1 — Core Foundation, Registries & 16x16 Asset Pipeline** `[Claude Opus 5.5 — 0 Astra calls]`
* Scaffold Forge `1.20.1` + TerraBlender + GeckoLib 4 Gradle workspace, `FrostboundConfig`, `FrostboundWorldData`, `FrostboundNetworking`, `ModCreativeTabs`, core blocks/items, and automated DataGen providers with crisp 16x16 native textures.


* **Milestone 2 — Overworld 11-Biome Worldgen & Lucky Gifts** `[Claude Opus 5.5 — Optional 0–1 Tier 2 Astra call for Fallen Nutcracker / Giant Arch templates]`
* Implement the 100% TerraBlender winter region covering all **10 Surface Biomes** (`Candy Cane Canyon`, `Shattered Ornament Peaks`, `Gingerbread & Hot Cocoa Canyon`, `Clockwork Frostwood Gorge`, `Starlight Tinsel Canopy`, `Midnight Astral Snowfield`, `Frozen Toybox Valley`, `Gift Tundra`, `Aurora Glacier`, `Frosted Pine Valley`) + underground **`Solstice Crystal Caverns`**, plus the 4-tier `Lucky Gift Block` event table.


* **Milestone 3 — Blizzard/Warmth Survival, Festive Villages & Aurora Slots Casino** `[Claude Opus 5.5 — Optional 0–1 Tier 2 Astra call for Holiday Fair Plaza]`
* Build `BlizzardManager` (Days 1–3 grace -> Day 4+ escalation -> Post-Liberation calm), `WarmthManager` (Hot Cocoa Springs, wearable 3D winter hats/parkas, snowshoes), Alpine Festive Village Jigsaw overrides, Winter Villager professions, and the synchronized `AuroraSlotMachineBlockEntity` + Fairground mini-games.


* **Milestone 4 — Wildlife, Nutcracker Golems & The Frost Legion Alliance** `[Claude Opus 5.5 — 0 Astra calls]`
* Implement GeckoLib rigs, AI, and native 16x16 textures for `Reindeer`, `FestiveLlama`, `FestiveSnowGolem`, `NutcrackerGolem`, and all 7 Frost Legion hostiles (`IceWalker`, `IceArcher`, `FrostWraith`, `SnowballGoblin`, `FrostPillager`, `FrostBrute`, `UndeadIceMan` / `LabyrinthWarden`).


* **Milestone 5 — 3-Tier Frost Raider Outposts, Labyrinths, Vaults & Aurora Star Ore** `[Claude Opus 5.5 + Recommended 1 Tier 2 Astra call for Surface Fortress & Vault Dais]`
* Build the unified 3-tier vertical Outpost structure (intimidating Surface Fortress -> Trap-filled Jigsaw Subterranean Labyrinth with `Vault Key` hunt -> Custom 2-block `OutpostVaultChest` -> Underlying `Aurora Star Ore` caverns). Validate `.nbt` clearances via `validate_nbt_schematics.py`.


* **Milestone 6 — The Frozen Nether Overhaul** `[Claude Opus 5.5 — 0 Astra calls]`
* Apply native 16x16 gray netherrack and emissive cryo-blue glowstone overrides, thick blue-gray fog & ash-snow renderer, lightweight frost weathering on intact vanilla Fortresses & Bastions, `IceBlazeEntity` (with Flash Freeze Slowness + frosted HUD vignette), `IcePiglinEntity` / `IcePiglinBruteEntity`, and verify full vanilla Ancient Debris / Netherite / Brewing compatibility.


* **Milestone 7 — Portal, Santa’s Cloud Realm, Steampunk Citadel & Frost King Boss** `[MANDATORY Tier 1 GPT-6.3-Astra Call for Santa's Workshop Citadel + Claude Opus 5.5]`
* **Step 7A (Mandatory Astra Handoff):** Invoke `GPT-6.3-Astra` with the complete Section 14 Spatial Brief to produce `generate_citadel_nbt.py` -> compile the 4 aligned `.nbt` Citadel pieces + `citadel_anchors.json` -> run Claude’s structural validator.
* **Step 7B (Claude Implementation):** Build `Aurora Star Block` & `North Star Portal` (with pumpkin/garland support), `CloudRealmChunkGenerator` (floating cloud islands, candy canes, kooky cottages, bridges, void updraft), wire `FrostKingArenaManager` to `citadel_anchors.json`, implement the 3-phase `FrostKingEntity` fight (Pylons, Braziers, 20% Nutcracker cavalry), and implement Santa’s liberation triggering `LIBERATED_NEW_YEAR`.


* **Milestone 8 — NYE Polish & Dedicated Multiplayer QA Audit** `[Claude Opus 5.5 — 0 Astra calls]`
* Add `Countdown Clock` (with real-world midnight sync), `Sparklers`, `Party Poppers`, `Flare Guns`, and Custom Music Discs.
* Run a strict dedicated-server audit: zero `Minecraft.getInstance()` leaks in common/server classes, verified `SavedData` persistence across server restarts, smooth 2+ player concurrent portal transit, synchronized casino animations, and verified boss scaling & liberation fireworks.



---

## 20. VISUAL REFERENCE ASSET MANIFEST (FOR AGENT CONTEXT)

Before beginning Milestone 1, inspect any concept art placed in `docs/reference_art/` to anchor palette, block density, atmospheric fog, and native 16x16 visual expectations:

* `docs/reference_art/biomes/` — Reference screenshots for **Candy Cane & Gingerbread Canyon**, **Solstice Crystal Caverns**, **Shattered Ornament Peaks**, **Gingerbread & Hot Cocoa Canyon**, **Clockwork Frostwood Gorge**, **Starlight Tinsel Canopy**, **Midnight Astral Snowfield**, **Frozen Toybox Valley**, **Gift Tundra**, and **Aurora Glacier**.
* `docs/reference_art/villages/` — Festive Winter Villages, costumed villagers, Community New Year’s Tree, and the **Holiday Fair & Aurora Slots Casino** plaza.
* `docs/reference_art/survival_and_mobs/` — Nighttime Blizzard whiteout + Ice Walkers/Wraiths, Reindeer & Festive Llama herds, Frost Raider Outpost fortress silhouette, Subterranean Labyrinth corridors, custom Reinforced Glacial Vault Chest, and Aurora Star Ore caverns.
* `docs/reference_art/frozen_nether/` — Ash-gray netherrack caverns, cryo-blue glowstone, Ancient Debris excavation, ruined Fortress ambush by Ice Blazes (with Flash Freeze HUD vignette), and Bastion Remnant patrolled by Ice Piglins.
* `docs/reference_art/endgame/` — Aurora Star Block crafting, North Star Portal (unlit with pumpkins/garland & lit aurora vortex), **Santa’s Cloud Realm** floating candy-cane cloud archipelago, **Santa’s Steampunk Workshop Citadel** (copper steam pipes, gears, Nutcrackers), **The Frost King** boss fight inside the Great Hall with caged Santa, and the **Liberated Overworld Fireworks Celebration**.

### Final Execution Kickoff Clause

You are crafting a once-a-year New Year’s Eve adventure meant to blow a group of friends away. Uphold every core lore pillar, strict native 16x16 Minecraft visual standard, multiplayer safety requirement, and `GPT-6.3-Astra` quota boundary above—and whenever your creative instincts spot an opportunity to make a biome richer, a dungeon creepier, a village cozier, or a holiday Easter egg funnier, **build it in**. Begin now by inspecting the workspace and proposing your exact Milestone 1 implementation plan before writing code.

