# MASTER AGENT PROMPT v2.0 (MULTI-AGENT EDITION) — PART 3 OF 4

*(Copy everything between the horizontal rules and append directly after Part 2. Reply **"continue"** for Part 4 of 4.)*

---

## 11. THE FROZEN NETHER OVERHAUL (`minecraft:the_nether`)

Because **Frost Raider Outposts** and **The Frost King** are tuned as genuinely punishing co-op encounters, friends will inevitably venture into the Nether to excavate **Ancient Debris** and forge **Netherite gear**. Leaving the Nether as a bright red fiery cavern would shatter the mod’s immersion. The Frost King’s conquest must visibly consume the Nether itself—turning it into a dead, fog-choked, sub-zero mining frontier that squads only dare enter together in **full diamond armor**.

* **Sub-Agent Budget Rule (`ZERO Astra Quota`):** Execute 100% of the Frozen Nether Overhaul directly on **Claude Opus 5.5**. Because vanilla Nether Fortresses and Bastion Remnants retain their existing ruined layouts, zero `GPT-6.3-Astra` spatial tokens are needed here.

### Environmental & Visual Restyling (Strict 16x16 Native Pixel Art)

* **Ash-Frosted Gray Netherrack:** Restyle `netherrack` (plus the base rock of `nether_quartz_ore` and `nether_gold_ore`) from crimson red into cold, jagged **ash-gray and frost-slate volcanic rock**. Preserve exact vanilla hardness and blast resistance so Efficiency diamond-pickaxe strip-mining, TNT blasting, and bed-mining for **Ancient Debris** feel crisp and authentic.
* **Cryo-Blue Glowstone:** Restyle ceiling and cavern `glowstone` veins into emissive **icy cyan-blue crystalline clusters** (`Light Level 15`), casting eerie, cold blue pools of light through the subterranean mist.
* **Smothered Lava Fissures + Optional Surface Freeze Config:**
* *Default Behavior:* Keep vanilla lava rivers, pockets, and deep fissures intact so Netherite excavation keeps its classic hazard and tension—paired with dense rising white steam particles, frost-rimmed basalt ledges, and heavy mist so distant orange glow looks choked and dying rather than bright and tropical.
* *Config Option (`freezeSurfaceLavaSeas`, default `false`):* Optionally crusts wide surface lava seas (`Y = 31`) with cracked obsidian and dark packed-ice plates while keeping underground pockets molten.


* **Oppressive Freezing Fog & Muted Biomes:**
* Override warm red/orange fog across all Nether biomes (`nether_wastes`, `crimson_forest`, `warped_forest`, `soul_sand_valley`, `basalt_deltas`) with thick **blue-gray freezing mist** (visibility ~36–48 blocks), drifting ash-snow particles, and hollow subterranean wind acoustics.
* Shift Crimson/Warped foliage and shroomlights into desaturated frost-slate and pale cyan palettes so zero jarring bright-red patches break the cold atmosphere, while preserving full wood, fungi, and brewing ingredient compatibility.
* Apply steady passive ambient Warmth drain inside the Nether—rewarding friends who bring **Hot Cocoa**, fur-trimmed winter gear, or place campfires/furnaces inside forward excavation tunnels.



### Preserving Ruined Vanilla Structures

* **Keep Classic Geometry Intact:** Do **not** redesign or replace the architecture of vanilla **Nether Fortresses** or **Bastion Remnants**; their shattered dark-brick bridges and ruined blackstone ramparts already fit a desolate conquered realm.
* **Lightweight Frost Weathering Pass:** Apply a clean post-generation chunk decorator (`NetherStructureFrostPass`) that dusts exposed horizontal brick and blackstone ledges with sparse snow layers, hangs occasional icicles beneath arches, and swaps interior fire/torch accents for **Cryo-Blue Glowstone** and **Soul Lanterns**.

### Frozen Nether Mobs (Tactical Freezing Disruption Over Stat Bloat)

Keep HP and base damage close to vanilla equivalents—never turn mobs into annoying bullet sponges. Instead, make them **tactically treacherous through freezing crowd control** that punishes careless solo dashes and rewards co-op cover:

1. **Ice Blazes (`frostbound:ice_blaze`) — *Signature Tactical Menace*:**
* *Spawning:* Replaces natural `minecraft:blaze` spawns and Fortress Blaze Spawners.
* *Visuals (16x16 Native):* Orbiting translucent cyan **icicle rods** spinning around a frosted core with piercing white-blue eyes, emitting swirling frost mist and crystalline chime crackles.
* *Core Mechanic — Flash Freeze Volley:* Fires bursts of 3 fast **Frost Bolts**. Any unblocked hit inflicts **Flash Freeze (`Slowness II` + Heavy Frostbite for 5–6 seconds + `Mining Fatigue I` for 3 seconds)**:
* **HUD & Combat Impact:** Immediately spreads a thick **frosted ice vignette** across the player's screen borders, turns HUD hearts icy-blue, strips sprinting/escape speed on narrow Fortress bridges, and slows melee swing cadence—making coordinated shields, pillar cover, Hot Cocoa, or teammate aggro-swaps essential.


* *Drops:* Drops `Blaze Rods` (or `Frost-Charged Rods` tagged `#forge:rods/blaze`) so vanilla Brewing Stands, Eyes of Ender, and fuel recipes work seamlessly, plus optional `Chilling Arrows`.


2. **Ice Piglins & Ice Piglin Brutes (`frostbound:ice_piglin`, `frostbound:ice_piglin_brute`):**
* *Spawning:* Replace natural Piglins and Brutes across the Frozen Nether and Bastions.
* *Visuals (16x16 Native):* Pale frostbitten blue-gray skin, visible icy breath puffs, heavy fur-trimmed tattered golden armor, and frost-tipped crossbows / gilded battleaxes.
* *Mechanics:* Maintain full vanilla gold-armor neutrality (for standard Ice Piglins) and gold bartering—expanded with winter bonus barters (`Warmth Potions`, `Cryo-Blue Glowstone Dust`, `Snowshoes` books, rare `Aurora Star Shards`). Their attacks match vanilla damage while applying a 3-second `Chilled` (`Slowness I` + light frost) debuff.


3. **Cohesive Frozen Roster (Creative Polish):**
* Provide native 16x16 frost/ash reskins & subtle particle updates for **Zombified Ice Piglins**, **Frost Ghasts** (pale mist specters weeping sleet and firing concussive frost-charges that coat blast zones in snow), and **Cryo-Slimes / Frozen Magma Cubes** (slate-and-ice cubes pulsing with dim cyan cores; preserve Magma Cream drops).



### Post-Liberation Persistence

* Even after The Frost King falls (`LIBERATED_NEW_YEAR`), the **Frozen Nether remains permanently scarred** as a cold, foggy gray wasteland—preserving its moody identity as a high-stakes Ancient Debris excavation zone.

---

## 12. FORGING THE GATEWAY: AURORA STAR BLOCKS & THE NORTH STAR PORTAL

Opening the rift to Santa’s Cloud Realm is the culminating mid-game co-op milestone—earned after raiding 2–3 **Frost Raider Outposts** (or hitting a legendary jackpot at the Village Aurora Slots Casino).

### Crafting & Activation Chain

1. **Smelting:** `Raw Aurora Star` (excavated from Outpost ore caverns) smelts into shimmering pastel-rainbow `Aurora Star Ingots` (`frostbound:aurora_star_ingot`).
2. **Block Forging:** `9x Aurora Star Ingots` craft `1x Aurora Star Block` (`frostbound:aurora_star_block`)—an iridescent 16x16 crystalline block inlaid with glowing cyan, violet, and gold snowflake filigree.
3. **Igniter Crafting:** `1x Flint and Steel` + `1x Aurora Star Ingot` + `2x Glowstone Dust` crafts the `North Star Igniter` (`frostbound:north_star_igniter`), auto-unlocked via Advancement when acquiring the first ingot.
4. **North Star Compass (Optional Craftable Tracker):** `1x Compass` + `4x Aurora Star Ingots` crafts the `North Star Compass` (`frostbound:north_star_compass`), which locks onto the nearest unconquered Outpost in the Overworld and points straight toward **Santa’s Workshop Citadel** once inside Santa’s Cloud Realm.

### Portal Geometry & Festive Visuals

* **Frame Rules:** Standard rectangular Nether-style portal (`4×5` minimum up to `12×12` maximum) built of `Aurora Star Blocks` (`10` minimum without corners, `14` full).
* **Holiday Corner & Garland Validation:** Explicitly allow `Carved Pumpkins`, `Jack o'Lanterns`, or `Glowing Ornament Blocks` in the 4 frame corners without invalidating the portal—and allow `Festive Garland` blocks/vines to attach directly onto the frame face for an iconic holiday gateway silhouette.
* **Vortex Render & Teleportation:**
* Igniting the inner bottom edge triggers a crystalline bell chime, radial snow-star particles, and fills the frame with `AuroraPortalBlock` (`frostbound:aurora_portal`).
* **Portal Shader / Animated Texture:** Translucent swirling vortex blending emerald aurora green, cosmic violet, and starlight white—emitting drifting pixel snowflakes and sparkling stardust.
* **Safe Multiplayer Arrival:** Stepping through teleports players to a spacious, pre-cleared **Arrival Cloud Island** in Santa’s Cloud Realm with a linked return portal automatically constructed so no player ever spawns over open void.



---

## 13. SANTA’S CLOUD REALM (`frostbound:santas_realm`)

Stepping through the North Star Portal must deliver an immediate sense of storybook awe. **Do NOT generate standard snowy mountain terrain here.** This dimension is a surreal, celestial **Sky Archipelago of Floating Cloud Islands** suspended beneath an endless cosmic aurora.

### Dimension & Floating-Island Worldgen

* **Dimension Type & Skybox:** Fixed celestial twilight (`hasSkylight = true`, locked deep sapphire starlight so everything stays bright, crisp, and magical without pitch-black blindness), zero rain, slow drifting stardust snowflakes, and an expansive **multi-layered animated Aurora Borealis skybox** spanning overhead.
* **Cloud Archipelago Generator (`CloudRealmChunkGenerator`):**
* Custom 3D island-density noise shaping lush, sculpted **Floating Cloud Islands** across `Y = 65` to `Y = 145`.
* Islands are sculpted from layered `Solidified Cloud Blocks` (`frostbound:cloud_block` — pillowy white and pale ice-blue 16x16 blocks that **reduce fall damage by 75%** and puff soft white mist particles under players' boots) topped with pristine snow carpets and frost-tuft grass.
* Neighboring islands automatically link via charming **Festive Suspension Bridges** (spruce planks, rope fences, colorful triangular bunting flags, and glowing star-lanterns dangling from chains beneath the cloud undersides).


* **Island Landmarks & Storybook Architecture:**
* **Colossal Curving Candy Canes:** Towering red-and-white striped candy cane arches and glowing peppermint lampposts sprouting straight out of the clouds.
* **Kooky Festive Cottages:** Whimsical, slightly asymmetrical timber-and-gingerbread elf cottages with crooked icing-trimmed roofs, candy-striped trim, puffing chimneys, and warm cozy interiors stocked with holiday curios, hidden friendly Workshop Elves, and supply chests. *(Claude builds a varied Jigsaw pool of 5–6 cottage templates; optionally spend a Tier 2 Astra call only if quota permits.)*
* **Starlight Spruce Groves:** Compact enchanted pine clusters glowing with golden tree-topper stars.


* **Co-op Void Safety Updraft (`CloudUpdraftHandler`):**
* Falling off a floating cloud into the starry abyss below (`Y < 10`) does **not** permanently erase players' hard-earned Netherite/diamond gear on New Year’s Eve. Instead, a swirling **Cloud Updraft** catches falling players with a dramatic whoosh of white particles and boosts them safely back onto the nearest cloud island surface (applying a mild `3-heart` wind-chill penalty; configurable to classic void death in `FrostboundConfig`).


* **Permanent Post-Game Value:**
* Players can revisit Santa’s Cloud Realm forever to farm exclusive renewable decorative and crafting materials (`Cloud Wool`, `Peppermint Crystals`, `Clockwork Brass`, `Aurora Dust`, `Elf Gift Crates`) and trade with Santa and his liberated Elves.



---

## 14. SANTA’S WORKSHOP CITADEL — MANDATORY TIER 1 `GPT-6.3-ASTRA` SPATIAL BLUEPRINT

Towering atop a monumental central mega-cloud island (visible from across the archipelago as an awe-inspiring glowing silhouette and tracked by the `North Star Compass`) stands **Santa’s Workshop Citadel**—a mesmerizing fusion of fairy-tale holiday grandeur and intricate **native-Minecraft Steampunk Toy-Factory engineering**.

### MANDATORY `GPT-6.3-ASTRA` DELEGATION DIRECTIVE (PRIORITY #1 QUOTA ALLOCATION)

**Do NOT approximate this castle with simple procedural boxes.** Santa’s Workshop Citadel is the architectural climax of the entire mod. You **must** dedicate your primary `GPT-6.3-Astra` invocation to generating its full 3D volumetric spatial blueprint before compiling it into verified `.nbt` structure templates (`data/frostbound/structures/citadel/*.nbt`).

#### Exact Spatial Brief to Send to `GPT-6.3-Astra`

When invoking `GPT-6.3-Astra`, transmit a single, dense, self-contained prompt containing all of the following hard specifications:

1. **Overall Footprint & Modular Split (For Clean Chunk-Safe Generation):**
* Total Citadel footprint: **`96 (W) × 64 (H) × 112 (D)`** anchored atop a sculpted mega-cloud island pedestal (`Y = 90` base courtyard level), split cleanly into **4 aligned interlocking `.nbt` sub-templates** (`citadel_causeway_gate`, `citadel_west_factory`, `citadel_east_factory`, `citadel_great_hall_core`) so Minecraft’s `32×32` / `48×48` structure piece limits never clip or corrupt during generation.


2. **Required Exterior Steampunk Factory Architecture:**
* **The Grand Cloud Causeway & Siege Gatehouse (`citadel_causeway_gate`):** A wide (`9-block` clear width) snow-dusted stone-brick bridge lined with glowing lanterns spanning across a cloud chasm to a fortified twin-towered brick-and-stone gatehouse draped in festive wreaths and fairy lights. Must include flanking elevated alcoves holding 2 towering **Nutcracker Sentinel Statues** and clear courtyard skirmish space where live **Nutcracker Golems** clash with Frost Brutes and Ice Walkers.
* **Exposed Copper & Brass Steam Pipe Network:** Thick interlocking `frostbound:steam_pipe` conduits and oxidized copper elbows snaking visibly across outer castle walls, bridging between towers, and plunging into the cloud cliffs—with designated vertical exhaust vents (`frostbound:steam_vent`) emitting rhythmic plumes of white steam.
* **Giant Rotating Clockwork Gears & Grand Clocktower:** A soaring central gothic-alpine brick clocktower featuring a giant readable pixel-art clock face (`11:55` midnight motif!) flanked by recessed exterior shafts mounting massive animated `frostbound:clockwork_gear` cogwheels (`5×5` and `7×7` visual footprint clearances).
* **Smoking Mega-Chimneys & Exterior Toy Conveyors:** 4–6 tall brick factory smokestacks wrapped in twinkling fairy lights puffing cozy campfire smoke into the aurora sky, plus elevated glass-and-brass enclosed **Toy Conveyor Sky-Bridges** visibly carrying decorative wrapped gift blocks between the West and East Factory Wings.


3. **Required Interior Zones & Boss Arena Geometry (`citadel_great_hall_core`):**
* **Outer Factory Wings (West & East):** Two explorable side wings packed with toy-crafting benches, glowing steam boilers, conveyor belts, towering stacks of giant multicolored gift blocks, and resupply loot barrels (potions, food, arrows) so co-op squads can catch their breath before the boss doors.
* **The Great Workshop Hall (Multi-Phase Boss Arena):**
* **Clear Internal Dimensions:** Minimum **`33 (W) × 20 (H) × 45 (D)`** completely unobstructed combat floor—wide enough for **2 to 8 players** to sprint, dodge Frost-Blink dashes, and fight without getting snagged on clutter.
* **Visual Staging:** Sweeping central **`7-block-wide` red velvet wool carpet** leading down a vaulted dark-spruce timber and stone-brick cathedral hall; massive hanging emissive iron-and-crystal chandeliers suspended high (`Y +13` to `Y +16`); stacks of colossal wrapped presents tucked neatly along outer side alcoves.
* **Tactical Phase-2 Geometry (HARD REQUIREMENT):**
* **Two Elevated Side Balconies** (`Y +6` above arena floor, accessible via twin staircases AND clear bow sightlines from the main carpet) with **3 explicit pedestal coordinates** marking where the Frost King’s **3 Floating Permafrost Pylons** manifest during Phase 2.
* **Two Flanking Hearth Brazier Pedestals** (`frostbound:hearth_brazier`, positioned symmetrically at left and right mid-hall) that players can stoke during Phase 2 to create warm frostbite-clearing safe zones.


* **The Royal Dais & Santa’s Glacial Prison:** At the far end of the Great Hall, a grand **`9-block-wide` stepped staircase** ascends to an elevated throne platform (`Y +5`) framing Santa’s crimson-and-gold throne—directly encased by the glowing, rune-etched **`frostbound:santa_ice_cage`** (`5×6×5` enclosure) holding **Santa Claus** in clear sight throughout the entire boss fight!




4. **Output Format Requested from `GPT-6.3-Astra`:**
* Instruct Astra to return a **deterministic, self-contained Python generator script (using `nbtlib` or standard gzipped NBT serialization)** that outputs the exact 4 aligned `.nbt` structure files + a `citadel_anchors.json` coordinate manifest recording exact relative `(x, y, z)` offsets for:
* Boss spawn center (`frost_king_spawn`)
* Santa prison center (`santa_cage_origin`)
* 3 Permafrost Pylon anchors (`pylon_1`, `pylon_2`, `pylon_3`)
* 2 Hearth Brazier positions (`brazier_left`, `brazier_right`)
* Nutcracker cavalry reinforcement door trigger (`cavalry_gate_origin`)
* Gatehouse skirmish spawn points (`courtyard_spawns`)




5. **Claude Opus 5.5 Post-Astra Verification Checklist:**
* Execute Astra’s script locally, inspect the generated `.nbt` bounding boxes, verify zero unregistered block IDs, confirm all doorway widths are `>= 3` blocks wide and `>= 4` blocks tall (so Frost Brutes and Nutcracker Golems never jam!), verify unobstructed line-of-sight from the Great Hall center to all 3 Pylon anchors, and bind `citadel_anchors.json` directly into your `FrostKingArenaManager` Java class.



---

**[END OF REVISED PART 3 OF 4]**
