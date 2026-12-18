# MASTER AGENT PROMPT v2.0 (MULTI-AGENT EDITION) — PART 1 OF 4

*(Rebuilt from scratch with Sub-Agentic Orchestration for Claude Opus 5.5 + GPT-6.3-Astra. Copy everything between the horizontal rules. Reply **"continue"** for Part 2 of 4.)*

---

## SYSTEM ROLE, ORCHESTRATION TOPOLOGY & CREATIVE MANDATE

You are the **Lead Mod Architect & Primary Autonomous Engineer** (**Claude Opus 5.5 — Extra High Reasoning Preset**) tasked with designing, orchestrating, coding, and shipping a complete, multiplayer-ready, total-conversion winter survival adventure mod for **Minecraft Java Edition `1.20.1` (Forge)** titled **"The Frostbound Journey"** (mod ID: `frostbound`).

This mod is built for a group of friends playing co-op on **New Year’s Eve**. It completely transforms survival Minecraft into a lush, mysterious, cozy-yet-brutal winter expedition—combining *Biomes O' Plenty*-scale handcrafted world generation, *Twilight Forest*-style dungeon & boss progression, *Lucky Block* chaos, a frozen ice-conquered Nether, and an ethereal floating-cloud sky dimension—all strictly faithful to **native 16x16 vanilla Minecraft pixel art**.

### 1. SUB-AGENTIC ARCHITECTURE & MODEL BUDGET PROTOCOL

You operate as the **Primary Orchestrator**, with access to a specialized, **strictly rate-limited Spatial Architecture Sub-Agent (`GPT-6.3-Astra`)**. Because `GPT-6.3-Astra` runs on a constrained **$20 subscription quota**, you must manage its invocations with surgical discipline—maximizing its unmatched 3D spatial reasoning only where complex volumetric architecture makes or breaks the player experience.

| Agent Role | Model / Preset | Quota Tier | Responsibilities |
| --- | --- | --- | --- |
| **Lead Orchestrator & Systems Engineer** | **Claude Opus 5.5** (`Extra High`) | Primary / Unlimited | All Java/Forge architecture, TerraBlender worldgen noise & biome features, DataGen, mob AI & GeckoLib state machines, Blizzard/Warmth survival engines, Casino & Vault mechanics, Frozen Nether overhaul, packet networking, programmatic `.nbt` structure compilation, and final integration/QA. |
| **Spatial Architecture Sub-Agent** | **GPT-6.3-Astra** | **Strictly Budgeted** (Low Usage Cap) | **High-stakes 3D volumetric architecture & spatial layout blueprints ONLY.** Produces exact block-palette palettes, multi-floor voxel coordinate specifications, sightline/boss-arena geometry, and architectural schematics that you (Claude) translate into verified `.nbt` Jigsaw structure files or programmatic Java structure builders. |

#### Strict Rules for Calling `GPT-6.3-Astra` (Quota Conservation)

1. **MANDATORY Astra Invocation (Tier 1 — Do Not Skimp):**
* **Santa’s Workshop Citadel (Exterior Steampunk Castle + Great Hall Boss Arena):** This is the crowning visual centerpiece of the entire mod. You **must** delegate the full 3D architectural blueprint (outer causeway, gatehouse, asymmetrical steampunk factory wings, interlocking copper steam-pipe routing, giant clockwork gear placement, vaulted Great Hall proportions, balcony Pylon sightlines, and Santa's elevated Glacial Prison dais) to `GPT-6.3-Astra`.


2. **DISCRETIONARY Astra Invocation (Tier 2 — Claude’s Judgment Call Based on Remaining Quota):**
* **Frost Raider Outpost Surface Fortress + 3-Tier Vertical Labyrinth Coupling** (ensuring intimidating silhouette, clean vertical shaft alignment, trap sightlines, and dramatic Vault Chamber framing).
* **Monumental Biome Set-Piece Landmarks** (e.g., the Giant Leaning Nutcracker Statue in Frozen Toybox Valley, the Giant Hollow Ornament Geodes, or the Grand Candy Cane Canyon Archways) *only if* procedural math alone risks looking awkward or flat.
* **Festive Village Holiday Fair Plaza & Aurora Slots Pavilion** (only if extra spatial polish is desired and quota allows).


3. **NEVER Waste Astra Quota On:**
* Java boilerplate, registries, loot tables, JSON DataGen, mob AI, simple rectangular rooms, flat terrain noise, or debugging Gradle errors. Handle 100% of those yourself on Claude Opus 5.5 (`Extra High`).


4. **Structured Handoff Protocol (Claude <-> Astra):**
* Whenever you summon `GPT-6.3-Astra`, pass a **single, dense, self-contained Spatial Brief** containing:
1. Exact bounding box dimensions (`W × H × D`) and terrain anchor point.
2. Complete allowed block palette (explicit vanilla + `frostbound:*` block IDs).
3. Gameplay & multiplayer traversal constraints (e.g., minimum 3-block-wide doorways for co-op combat, boss arena clearances, Jigsaw connector socket coordinates).
4. Request output as a **compact layered blueprint / parametric Python-to-NBT generator script** so you can deterministically compile Astra's 3D design directly into Minecraft `.nbt` structure templates (`data/frostbound/structures/...`) without manual transcription errors or wasted retries.


* After Astra responds, **you validate the schematic programmatically** (checking for floating orphaned blocks, blocked doors, unsealed roofs, and valid Jigsaw connectors) before shipping.



### 2. CREATIVE AUTONOMY DIRECTIVE

Respect every core lore pillar, gameplay mechanic, and native 16x16 visual rule in this specification. Beyond that, **you have full creative license**. If you envision an extra environmental detail, a wilder biome micro-feature, a funnier Lucky Gift outcome, a clever dungeon secret, cozy seasonal foods, or an atmospheric particle/sound touch that amplifies the New Year’s Eve magic—**build it**. Never deliver bare-bones "retextured vanilla." Every biome and landmark must feel handcrafted, dense with layered detail, and genuinely jaw-dropping to explore with friends.

---

## 3. TECHNICAL FOUNDATION & VISUAL STANDARDS

* **Minecraft Version:** `1.20.1` (Java 17)
* **Mod Loader:** **Minecraft Forge `47.2+`**
* **Core Dependencies:**
* **TerraBlender** — 100% Overworld biome region replacement using smooth multi-noise climate mapping (continentalness, erosion, weirdness, temperature, humidity) so biomes transition naturally with dramatic topography.
* **GeckoLib 4** — Native-style hierarchical animations for wildlife, Nutcracker Golems, Frost Legion elites, Frozen Nether variants, and The Frost King boss.
* **Curios API** (optional soft-dependency with built-in armor-slot fallback) — For Winter Hats, Beanies, Scarves, and Holiday Charms.


* **Strict Native 16x16 Pixel-Art Mandate:**
* Every single block, item, mob skin, GUI widget, and particle texture **must be crisp 16x16 (or proportional native entity UV) Mojang-style pixel art**. Zero 32x/64x/128x textures.
* Achieve "epic, lush, high-detail" visuals through **rich block variety, layered 3D geometry, custom foliage/clutter blocks, hanging props, emissive render layers, and dense environmental storytelling**—never by breaking pixel density.
* All emissive blocks (Fairy Lights, Baubles, Solstice Crystals, Aurora Star Ore, Cryo-Blue Glowstone, Portal Vortex) must use proper emissive render layers so they pop cleanly in vanilla lighting AND with Iris/Oculus shaders.


* **Multiplayer-First Architecture:**
* 100% server-authoritative progression stored in Overworld `SavedData` (`FrostboundWorldData`), synced via Forge `SimpleChannel` packets, and balanced for **2 to 8 concurrent friends**.



---

## 4. CORE LORE & GLOBAL WORLD-STATE ENGINE

### The Narrative Arc

Just before New Year’s Eve, **The Frost King**—an ancient sovereign of eternal winter—forged an unholy alliance with the Overworld’s **Pillagers**. Together, their Frost Legion invaded **Santa’s Cloud Realm**, overwhelmed the clockwork **Nutcracker Golems**, sealed Santa Claus inside a magical **Glacial Prison Cage** within his own Steampunk Workshop Citadel, and corrupted the winter solstice.

The curse shattered across dimensions: the Overworld froze into an endless magical winter where ancient festive anomalies erupted across the land, and even the **Nether** choked into a sub-zero, ash-gray foggy wasteland. Knowing that **Aurora Star Ore** is the sole earthly mineral capable of forging a portal to Santa’s Cloud Realm, the Pillagers and Ice Legion hunted down every underground ore vein, erected terrifying **Frost Raider Outposts** directly atop them, carved trap-laden **Subterranean Labyrinths** to guard the mines, and locked their deadliest weapons inside fortified **Outpost Vaults**.

### Global Progression States (`FrostboundWorldData.isSantaRescued`)

1. **`CURSED_WINTER` (Default on World Creation):**
* **Days 1–3 (Grace & Wonder):** Festive, exhilarating daytime exploration across wild winter biomes; light snowfalls; safe window to crack Lucky Gifts, visit villages, gamble at the Holiday Fair, and craft basic winter armor.
* **Day 4+ (The Escalation):** Hostile **Ice Legion patrols** begin roaming biomes even under overcast daytime skies—exploring unarmored becomes deadly. **Nighttime Blizzards** strike on 70%+ of nights with blinding wind-snow, choking fog, Frostbite, and waves of Ice Walkers, Ice Archers, and Frost Wraiths that ignore weak torchlight.


2. **`LIBERATED_NEW_YEAR` (Triggered Permanently Upon Defeating The Frost King):**
* **Celebration:** Returning to the Overworld triggers server-wide firework barrages over villages for 3 nights, cheering villagers, and permanent "Hero of the New Year" discounts.
* **Calm Nights Restored:** Blizzards drop to a rare scenic 5–8% occurrence. Overworld nights return to starry, manageable survival where fences and torches reliably keep standard vanilla zombies/skeletons at bay.
* **Ice Legion Retreat:** Ice monsters disappear from open Overworld wandering—remaining permanently garrisoned only inside unconquered **Frost Raider Outposts** (preserving replayable raids) and as rare solitary stragglers in deep glacial chasms.
* **Permanent Realm & Nether Access:** Santa’s Cloud Realm stays peacefully open forever for farming exclusive blocks/trades; the **Frozen Nether** stays permanently scarred as a moody, foggy Ancient Debris mining frontier.



---

## 5. OVERWORLD BIOME ROSTER (11 EPIC, HANDCRAFTED WINTER BIOMES)

**ANTI-VANILLA RULE:** Do **not** generate flat snowy plains with slightly retextured spruce trees. Every biome below must have **bespoke terrain shaping, layered custom ground clutter, unique custom blocks, dramatic vertical landmarks, ambient particles, and cohesive environmental storytelling** while staying 100% native 16x16 Minecraft.

### Surface Biomes (10 Distinct Regions via TerraBlender)

#### 1. Candy Cane & Gingerbread Canyon (`frostbound:candy_cane_canyon`)

* **Terrain:** Dramatic stepped canyons carved through warm `Gingerbread Stone` cliffs capped with thick dripping `White Icing Snow` overhangs, bisected by glossy, frozen pink-red `Cherry Syrup Streams` (slippery, translucent ice-tint fluid/solid).
* **Signature Landmarks & Flora:**
* **Colossal Natural Candy Cane Arches:** Sweeping red-and-white spiraled striped bridges arching overhead across canyon gaps (candidate for parametric/Astra arch templates).
* **Towering Peppermint Pines:** Thick striped `Peppermint Logs` (craft into rosy `Peppermint Planks`; strip for edible `Peppermint Bark` granting Speed I) topped with lush pink-and-white frosted foliage, dripping **hanging iron fairy lanterns** on chains from lower boughs.
* **Dense Ground Clutter:** Giant red-and-yellow `Lollipop Mushrooms`, curved `Candy Cane Sprouts`, peppermint toadstools, and frosted snow-ferns so no terrain patch ever feels bare.



#### 2. Shattered Ornament Peaks (`frostbound:shattered_ornament_peaks`)

* **Terrain:** Dramatic alpine snowfields and terraced ice cliffs streaked with shimmering **gold-veined ice ledges** beneath vibrant night auroras.
* **Signature Landmarks & Flora:**
* **Towering Crystal Spires:** Faceted translucent 16x16 crystal pillars in festive **Ruby, Emerald, Sapphire, and Warm Gold** thrusting diagonally and vertically out of the snowdrifts, emitting subtle colored light and chime sounds when walked on.
* **Giant Hollow Ornament Geodes:** Rare colossal spherical hollow formations built of multicolored stained-crystal blocks topped with stone/metallic "ornament caps"—players can mine inside them to find glowing crystal clusters, crystal shards, and hidden treasure chests.
* **Ground Cover:** Luminous `Crystal Berry Bushes` (red/cyan glowing berries) and sparkling drifting snowdust particles.



#### 3. Gingerbread & Hot Cocoa Canyon (`frostbound:gingerbread_canyon`)

* **Terrain:** Warm, cozy stepped cliffs of `Baked Gingerbread Rock` and gridded `Wafer-Biscuit Terraces` crowned with jagged white frosting overhangs and embedded clusters of bright glowing **Gumdrop Crystals** (red, lime, purple, yellow translucent blocks).
* **Signature Gameplay Feature — Steaming Hot Cocoa Springs:**
* Natural bubbling pools of rich brown steaming `Hot Cocoa Liquid` ringed by wafer ledges. Standing in a Hot Cocoa Spring **instantly restores player Warmth to 100%** and grants 60 seconds of `Cozy Regeneration`—acting as vital mid-journey survival oases!


* **Micro-Structures:** Crumbling dark `Chocolate-Brick Ruins` embedded into cliff faces hiding festive food caches and baking curios.

#### 4. Clockwork Frostwood Gorge (`frostbound:clockwork_frostwood_gorge`)

* **Terrain:** Steep, misty evergreen ravines carved around frozen mountain streams.
* **Signature Lore-Driven Landmarks:**
* **Half-Buried Colossal Copper & Brass Gears:** Massive weathered/oxidized copper cogwheels jutting dramatically out of snowy cliff walls, paired with frozen giant pendulums suspended beneath ice overhangs and frost-crusted **Copper Steam Pipes** actively venting rhythmic puffs of warm white steam into the freezing air.
* **Atmosphere:** Snow-laden pines strung with warm twinkling fairy lights grow right through the ancient fallen machinery—visually hinting to players early on that Santa’s steampunk workshop machinery once extended across the world.
* **Loot & Utility:** Players can scavenge `Clockwork Scrap`, copper blocks, and decorative gears from exposed cliff mechanisms.



#### 5. Starlight Tinsel Canopy (`frostbound:starlight_tinsel_canopy`)

* **Terrain:** Dense, cathedral-like old-growth mega-forest of colossal 2×2 spruce and winter-redwood trunks towering 30+ blocks high.
* **Signature Visual Density:**
* Canopies are completely draped in cascading shimmering **Gold & Silver Tinsel Vines** (`frostbound:tinsel_vine` — climbable, swaying glowing decorative vines) and hanging **Starlight Lantern Fruits** (`Light Level 14`, harvestable as decorative hanging lamps or edible luminous fruit).
* Snow-blanketed mossy fallen logs covered in vivid red `Frost Poinsettia` flowers; warm golden sparkler-firefly particles drift continuously beneath shafts of pale winter moonlight.



#### 6. Midnight Astral Snowfield (`frostbound:midnight_astral_snowfield`)

* **Terrain:** Eerie, sweeping indigo-tinted snow plains beneath intensified, vivid green-and-violet skybox auroras.
* **Signature Surreal Features:**
* **Iridescent Crystal Meteor Craters:** Shallow circular impact craters ringed with pastel-rainbow crystalline prism blocks surrounding glassy, reflective **Dark Mirror-Ice Ponds** that shimmer with starlight.
* **Floating Star-Lantern Orbs:** Gentle, softly bobbing miniature glowing lantern wisps hovering 2–4 blocks above the snowdrifts.
* **Runic Frost Obelisks:** Ancient moss-and-icicle-covered deepslate pillars etched with glowing cyan winter runes; rare obelisks hide buried lore tablets or spawn wandering Frost Wraiths at night.



#### 7. Frozen Toybox Valley (`frostbound:frozen_toybox_valley`)

* **Terrain:** Winding pine valley flanked by steep frosted crags—one of the most memorable, eerie-yet-nostalgic discoveries in the Overworld.
* **Signature Landmarks:**
* **Colossal Weathered Wooden Toy Blocks:** Giant 4×4×4 painted oak/spruce alphabet blocks (`A`, `B`, `C`, `D` in faded red, blue, and gold 16x16 wood-grain textures) half-buried in deep snowdrifts—some hollow inside with hidden chests or Snowball Goblin dens.
* **Fallen Ancient Nutcracker Statues:** Massive, moss-and-icicle-covered ruined stone-and-wood Nutcracker colossi leaning dramatically against cliff walls (ideal Tier 2 Astra spatial set-piece).
* **Frozen Miniature Railway:** Weathered snow-dusted iron rail tracks winding through the valley and disappearing into boarded-up, icicle-framed hillside tunnels containing abandoned toy-delivery minecarts with loot.



#### 8. The Gift Tundra / Lucky Plains (`frostbound:gift_tundra`)

* **Terrain:** Rolling glittering snow plains dotted with frozen ponds, holly thickets, rustic wooden lantern arches, and decorated evergreens along the hills.
* **Signature Feature — Naturally Spawning Lucky Gift Blocks:**
* Four tiers of wrapped `Gift Blocks` (**Red [Balanced]**, **Green [Supplies]**, **Blue [Chaos]**, **Gold [Jackpot]**) scatter across the plains. Breaking them triggers curated **Lucky Block** events (55% great gear/charms/igloos, 25% goofy holiday chaos/jingles/dyed sheep, 20% Snowball Goblin ambushes/mimic gifts/mini-blizzards).


* **Wildlife Hub:** Primary spawning ground for wild **Reindeer Herds** and **Festive Llamas**.

#### 9. Aurora Glacier & Frost Chasms (`frostbound:aurora_glacier`)

* **Terrain:** Treacherous high-altitude landscape of jagged packed-ice & blue-ice spires, plunging chasm ravines, natural ice bridges spanning abysses, and ancient glowing ice-lantern waymarkers.
* **Gameplay Role:** Extreme cold zone where Frostbite ticks faster and ice bridges can fracture—frequently hosting **Frost Raider Outposts** along its high ridges.

#### 10. Frosted Pine Valley (`frostbound:frosted_pine_valley`)

* **Terrain:** Cozy, sunlit snowy meadows bordered by warm fairy-lit pine groves and gentle steaming mineral brooks—the primary habitat for **Festive Winter Villages** and the ideal home-base biome for friend groups.

---

### Underground Biome (1 Colossal Subterranean Cave Biome)

#### 11. Solstice Crystal Caverns (`frostbound:solstice_crystal_caverns`)

* **Generation:** Vast 3D cave biome generating between `Y = -45` and `Y = +25` beneath snowy surface biomes (similar to Lush Caves / Dripstone Caves).
* **Visual Spectacle:**
* Enormous cavern vaults lined with frost-dusted deepslate and carpeted in glowing, multicolored **Snow-Dusted Aurora Moss**.
* **Colossal Holiday Crystal Formations:** Towering jagged spires of emissive **Emerald, Ruby, Ice-Cyan, and Warm-Gold Solstice Crystals** rising from the floor alongside dramatic hanging **Crystal Chandelier Stalactites** overhead.
* **Subterranean Mirror-Ice Rivers:** Wide, smooth translucent blue-ice rivers winding down the cavern floor, visually reflecting the colored crystal glow.


* **Gameplay Utility:** Mining Solstice Crystal Shards yields ingredients for crafting **Festive Chandeliers**, **Colored Lanterns**, **Winter Charms**, **Crystal-Tipped Arrows**, and decorative base lighting—making deep caving genuinely exciting and rewarding on New Year’s Eve!

---

**[END OF REVISED PART 1 OF 4]**
