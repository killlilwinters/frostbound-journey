# MASTER AGENT PROMPT v2.0 (MULTI-AGENT EDITION) — PART 2 OF 4

*(Copy everything between the horizontal rules and append directly after Part 1. Reply **"continue"** for Part 3 of 4.)*

---

## 6. FESTIVE WINTER VILLAGES, HOLIDAY FAIRS & THE AURORA SLOTS CASINO

Villages must serve as warm, bustling social hubs packed with **activities, personality, and multiplayer fun**—contrasting starkly with the howling blizzards and brutal dungeons outside their lantern-lit fences.

### Architectural Overhaul (Jigsaw Village Replacement)

* Override vanilla snowy village generation with bespoke **Festive Alpine Jigsaw Structures**:
* Steep timber-and-plaster alpine cottages with layered snow roofs, glistening pixel-art icicles along the eaves, smoking cobblestone chimneys (using subtle campfire smoke plumes), holly door wreaths, and strung emissive fairy lights.
* A vibrant **Village Square** anchored by a towering, fully decorated **Community New Year’s Tree** ringed with wrapped gifts, communal bonfires, warm packed-snow pathways, and charming custom-modeled **Festive Snowmen** (knit scarves, coal grins, carrot noses, red hats).


* **Sub-Agent Budget Note (`Tier 2 — Optional`):** Implement standard village cottages, stables, and Jigsaw road pooling directly on **Claude Opus 5.5**. You may optionally spend 1 `GPT-6.3-Astra` call on the centerpiece **Holiday Fair Plaza & Aurora Slots Pavilion** if remaining quota allows and you want maximum architectural flair.

### Winter Villagers & Custom Professions

* **Visuals (16x16 Native):** Replace standard snowy villager outfits with rich winter attire—fur-trimmed parkas, woolen scarves, mittens, and festive knit beanies/holiday caps.
* **New Custom Professions:**
1. **Winter Merchant (Timber Market Stall):** Trades fur-lined parkas, cozy hats, snowshoes, sleds, hot cocoa, roast goose, gingerbread stacks, and—at Journeyman/Master level—**Frost Raider Explorer Maps** pointing to the nearest unconquered **Frost Raider Outpost**.
2. **Firework Pyrotechnician:** Trades custom multi-burst New Year’s fireworks, handheld **Sparklers**, **Party Poppers**, and **Flare Guns** (fires long-burning glowing flares that illuminate dark Outpost Labyrinths or mark teammates' locations during whiteout blizzards).
3. **Fairground Croupier (Casino Host):** Runs the Holiday Fair plaza, exchanges emeralds/diamonds for **Festive Fair Tokens**, and offers flavor dialogue/rumors hinting at the Frost King’s alliance with the Pillagers.



### The Holiday Fair & Interactive "Aurora Slots" Casino

Every major Festive Village generates a lively **Holiday Fair Plaza** lined with striped red-and-white / blue-and-white market stalls and playable attractions—headlined by the **Aurora Slots Casino**:

* **Design Philosophy (Vanilla Redstone Soul + Modded Reliability):** Capture the unmistakable charm of classic Minecraft redstone casinos—flashing **Redstone Lamps**, rhythmic **Note Block** chimes, wooden canopy framing, visible prize displays, and a tactile pull lever/button—powered underneath by a clean, crash-proof custom `BlockEntity` (`AuroraSlotMachineBlockEntity`) so it never jams in multiplayer and syncs animations to every friend watching nearby.
* **Wager Tiers:** Insert `1 Emerald` (Standard Spin), `1 Diamond` (High-Roller Spin), or `Festive Fair Tokens` (looted from Lucky Gifts or Fair mini-games).
* **Audio-Visual Juice:** Pulling the lever triggers escalating Note Block spin ticks, 3 sequential animated 16x16 icon reels (`Coal`, `Snowball`, `Gingerbread`, `Emerald`, `Diamond`, `Aurora Star`) locking in one by one, perimeter Redstone Lamps flashing in rhythm, and celebratory particle bursts.
* **Balanced Payout Table (Exciting Gamble Without Replacing Raiding):**
* *Bust (35%):* `1x Coal` + sad descending Note Block trombone riff.
* *Small Win (35%):* Hot Cocoa mugs, Gingerbread stacks, Fireworks, or Snowball Grenades.
* *Medium Win (20%):* Enchanted Winter Tools, Emerald clusters, Winter Charms, or Frost Resistance Potions.
* *Big Win (8.5%):* Rare Festive Armor pieces, a `Gold Lucky Gift Block`, or `1–2x Aurora Star Shards`.
* *MEGA JACKPOT (1.5% on Diamond Spin / 0.3% on Emerald Spin):* **`1x Full Aurora Star Block`**, a server-wide chat broadcast (`[Fairground] <Player> HIT THE AURORA JACKPOT!`), synchronized overhead fireworks, and a victorious Note Block fanfare!


* **Bonus Fairground Attractions (Creative Activities):**
* **Snowball Target Gallery:** Interactive redstone-style shooting booth where hitting moving pop-up targets with snowballs before a bell timer expires dispenses Fair Tokens or decorative plushie trophies.
* **Community Cocoa Cauldron:** Bubbling copper cauldron in the square where players can fill empty mugs with steaming `Hot Cocoa` (instant Warmth restore + Cozy Regeneration).



---

## 7. SURVIVAL ATMOSPHERE: NIGHTTIME BLIZZARDS, WARMTH & WINTER GEAR

Surviving `CURSED_WINTER` must feel deeply atmospheric, physically cold, and genuinely tense after dark—without turning into tedious micromanagement.

### The Nighttime Blizzard Engine (`BlizzardManager`)

* **Custom Weather State:** Server-authoritative `BLIZZARD` weather state synced via `SimpleChannel` packets, displaying a sleek frosted boss-bar HUD (`BLIZZARD IN PROGRESS`) and a subtle creeping frost-vignette around screen edges whenever exposed to open sky.
* **Sensory Immersion:**
* **Visuals:** Slanting, high-velocity 16x16 snow sheets, horizontal wind-streak particles whipping across drifts, clamped fog visibility (~24–32 blocks), and desaturated icy moonlight.
* **Dynamic Audio:** Layered howling wind loops that smoothly muffle into a cozy dull roar the moment the player steps inside an enclosed shelter (validated via sky-light & surrounding solid-block check).


* **Difficulty & Progression Curve:**
* **Days 1–3 (Grace Window):** Mild scenic snowfalls only; lets friends gather gear, explore the wild biomes, and build a shelter.
* **Day 4+ (`CURSED_WINTER`):** 70%+ chance of a fierce Nighttime Blizzard rolling in at dusk. Exposure builds Frostbite rapidly, and aggressive **Ice Legion** squads (Ice Walkers, Ice Archers, Frost Wraiths) spawn even in lit yards up to **Light Level 11**—forcing friends to build proper enclosed shelters or arm up heavily before venturing out at night.
* **Post-Liberation (`LIBERATED_NEW_YEAR`):** Blizzards recede to a rare scenic **5–8%** weather chance; standard fences and torches once again keep Overworld nights safe and calm.



### The Warmth & Frostbite System (`WarmthManager`)

* **Clean Native HUD:** Render frost crystals creeping across the player’s **Heart Bar** (turning hearts icy-blue as freezing deepens, seamlessly matching vanilla’s Powder Snow aesthetic) paired with an unobtrusive minimal thermometer icon near the armor bar.
* **Warmth Sources:** Campfires, fireplaces, furnaces, enclosed heated rooms, **Hot Cocoa Springs** (in Gingerbread Canyon), steaming mineral brooks, and winter comfort foods (**Hot Cocoa**, **Mulled Cider**, **Roast Goose**, **Peppermint Bark**).
* **Winter Clothing & Armor Progression:**
* **3D Wearable Winter Hats & Beanies** (`Red Pom-Pom Beanie`, `Santa Hat`, `Fur Trapper Hat`, `Elf Cap`, `Woolen Ear-Flap Hat`): Craftable or looted from Lucky Gifts. Render natively on the player model (helmet slot or Curios head slot) and provide strong Cold Insulation.
* **Fur-Lined Parkas & Explorer Sets:** Crafted from leather, rabbit/reindeer hide, and wool. Iron-tier protection with high Warmth insulation and cozy winter aesthetics.
* **Snowshoes / Glacial Crampons:** Boot item or enchantment preventing Powder Snow sinking and granting `+25%` movement speed on snow and packed ice.
* **Aurora-Infused Winter Armor:** Endgame smithing/crafting upgrade combining Diamond or Netherite gear with `Aurora Star Ingots`—delivering top-tier defense, full Blizzard Frostbite immunity, and subtle shimmering trim.



---

## 8. WILDLIFE, MOUNTS & DEFENSIVE CONSTRUCTS

Populate the Overworld with lively, native 16x16 creatures (animated via GeckoLib 4) that reward exploration and enhance multiplayer logistics.

1. **Reindeer (`frostbound:reindeer`):**
* *Visuals:* Classic blocky Minecraft proportions with branching 3D pixel-art antlers, dappled winter coats, and optional red jingle-bell collars. Include a rare `1-in-50` **Glowing Red-Nose Variant** that casts soft dynamic light!
* *Mechanics:* Roam in herds of 3–6 across the Gift Tundra and Frosted Pine Valley. Tame with `Snow Lichen` or `Carrots`, equip a Saddle, and ride. Reindeer never slip on ice, gallop faster than horses over snow, leap smoothly over snowdrifts, and jingle softly as they trot.


2. **Festive Llamas (`frostbound:festive_llama`):**
* *Visuals:* Fluffy winter-coat llamas draped in knit red-green-and-gold holiday blankets, holly sprigs, and tiny brass cheek bells.
* *Utility:* Upgraded caravan pack mounts with `15` chest inventory slots and full immunity to Blizzard movement slowdown—built for hauling massive loads of `Aurora Star Ore` and Outpost Vault loot back home with friends.


3. **Festive Snow Golems (`frostbound:festive_snow_golem`):**
* *Creation:* Right-click any vanilla Snow Golem with a `Winter Hat` or `Festive Scarf` (or construct with a `Carved Holiday Pumpkin`).
* *Combat Role:* Upgraded `24 HP`, rapid-firing packed snowballs that deal `2–3` actual damage plus brief Slowness—making them genuinely useful (and adorable) village and base sentries.


4. **Nutcracker Golems (`frostbound:nutcracker_golem`):**
* *Visuals:* Towering Iron-Golem-scale clockwork toy soldiers in bright red-and-gold dress uniforms, tall black shako hats, painted mustaches, and oversized candy-striped halberds.
* *Lore & Role:* Santa’s royal defenders. During `CURSED_WINTER`, players witness heroic Nutcracker Golems fighting losing skirmishes against the Frost Legion at the gates of Santa’s Citadel. After defeating The Frost King, surviving Nutcrackers faithfully guard the Citadel, and Santa gifts players the **Clockwork Heart** crafting blueprint so friends can construct their own loyal Nutcracker Golems back in the Overworld to crush zombies, skeletons, and pillagers.



---

## 9. THE THREAT: THE FROST LEGION ALLIANCE (HOSTILE MOBS)

The combat loop must feel unmistakably dangerous. **Pillagers and the Ice Legion have united**, and encountering them—especially in blizzards or at Outposts—must demand real armor, shields, potions, and teamwork.

### Overworld & Blizzard Forces

1. **Ice Walkers (`frostbound:ice_walker`):** Pale frostbitten warriors in tattered permafrost cloaks with glowing cyan eyes, wielding jagged `Icicle Blades`. Fast pack hunters emerging during Nighttime Blizzards and overcast Day 4+ patrols; hits inflict `Chilled` (`Slowness I` + Frostbite).
2. **Ice Archers (`frostbound:ice_archer`):** Translucent icy skeletons clad in frozen rib-plates wielding `Crystalline Bows`. Fire freezing arrows that inflict heavy Slowness and leave brief slowing frost shards on impact.
3. **Frost Wraiths (`frostbound:frost_wraith`):** Hovering, ragged spectral ice spirits drifting silently through blizzard winds. Float straight over standard fences, phase briefly on hit, and emit an eerie shriek that dims nearby light and rapidly drains player Warmth.
4. **Snowball Goblins (`frostbound:snowball_goblin`):** Tiny, cackling blue-skinned imps wearing stolen red holiday hats. Pop out of chaotic Lucky Gift Blocks or ambush players in candy/spruce forests, pelting knockback snowballs and attempting to snatch dropped items before darting away.

### Outpost Garrison & Labyrinth Guardians

5. **Frost-Sworn Pillagers (`frostbound:frost_pillager`):** **Must NOT look or feel like casual vanilla pillagers.** Heavy dark-iron fur-trimmed war coats, icy horned helms, blue war paint, and frost-forged repeating crossbows firing glowing `Frost Bolts`. Fight in disciplined squads alongside Ice Walkers and blow icy war horns to summon fortress reinforcements.
6. **Frost Brutes (`frostbound:frost_brute`):** Hulking, broad-shouldered glacial juggernauts (Ravager / Piglin-Brute threat tier) carrying massive spiked ice warhammers or hurling boulder-sized ice chunks. Guard Outpost drawbridges, labyrinth choke points, and the Frost King’s hall with shield-disabling ground slams.
7. **Undead Ice Men (`frostbound:undead_iceman` — Crypt Zombies & Crypt Skeletons):** Ancient, frost-petrified soldiers entombed beneath Outposts in corroded dark-stone and permafrost armor with icicles jutting from their shoulders. Lurk silently inside dark Subterranean Labyrinth corridors and prison cells, lunging out to defend the Vault and ore veins.

---

## 10. FROST RAIDER OUTPOSTS, SUBTERRANEAN LABYRINTHS, VAULTS & AURORA STAR ORE

This is the **spine of mid-game Overworld survival**. Spotting an Outpost on the horizon must send genuine shivers down the players' spines—an ominous, fortified war-camp signaling that serious preparation is required.

### Lore-Coupled 3-Tier Vertical Worldgen

Because the Pillager/Ice Legion alliance specifically built their fortresses directly over every rich vein of **Aurora Star Ore** to stop Overworlders from reaching Santa, **every `Frost Raider Outpost` structure guarantees a unified 3-tier vertical complex** (spaced ~650–950 blocks apart across winter biomes, locatable via Winter Merchant Explorer Maps):

1. **Tier 1 — The Surface Fortress (`Frost Raider Outpost`):**
* **Silhouette & Dread:** A menacing multi-story dark-spruce, deepslate-brick, and jagged packed-ice fortress—complete with ice-spiked palisade walls, four corner watchtowers crowned with mounted **Ice Ballistas**, dangling soul-lantern chains, skull-and-snowflake war banners, a narrow fortified drawbridge, and localized swirling snow squall particles.
* **The Breach:** Friends must fight across the drawbridge and courtyard through coordinated **Frost-Sworn Pillagers**, **Ice Walkers**, and a **Frost Brute** gatekeeper to breach the central keep and descend through the reinforced basement trapdoor.


2. **Tier 2 — The Subterranean Labyrinth & The Vault Key Hunt:**
* **Atmosphere:** Feels like being trapped in a dark blizzard underground—claustrophobic, disorienting, and tense. Procedurally stitched Jigsaw corridors of cracked stone brick, mossy brick, frost-stone, and iron prison bars lit only by dim blue soul torches, choked with cobwebs, dead-end cells, and pressure-plate ice-dart / frost-spike traps.
* **The Key Hunt:** Hidden in a fortified wing of the maze stands the **Labyrinth Warden** (an elite armored Undead Ice Man Knight) guarding the ornate **Outpost Vault Key** (`frostbound:vault_key`). Squads must light their path, watch for traps, defeat the Warden, and escort the key-carrier back to the central **Vault Chamber**.
* **The Epic Outpost Vault Chest (`frostbound:outpost_vault_chest`):**
* *Custom Visuals:* Never use a plain wooden Minecraft chest! Model a commanding, oversized **2-block-wide Reinforced Glacial War Chest** resting atop a raised stone-and-packed-ice dais flanked by weapon racks and frozen guardian statues—banded in dark iron, glowing cyan frost-rivets, crystal corners, and a heavy central iron padlock.
* *Unlock Spectacle:* Using the `Vault Key` triggers a booming mechanical unlock, frost-shatter particles as the padlock snaps, and a slow dramatic lid opening.
* *Vault Loot (Anti-Frost Endgame Arsenal):* Guaranteed high-tier weapons, armor, and supplies tailored for conquering Santa's Realm—**Hearthfire Blades** (bonus thermal/fire damage vs. ice mobs), **Glacial Aegis Shields**, **Frost-Piercing Crossbows**, **Thermal Resistance Potions**, **Golden Apples**, **Totems of Undying**, bonus `Aurora Star Ingots`, and **Lore Tablets** detailing the Frost King's weaknesses.




3. **Tier 3 — Saturated Aurora Star Ore Caverns:**
* **Location:** Directly beneath the Labyrinth (accessible via a cracked glacial wall behind the Vault or a descending mine shaft) lie eerie, timber-braced **Glacial Mine Caverns** richly saturated with **Aurora Star Ore** (`frostbound:aurora_star_ore`).
* **Ore Design & Balance:** Native 16x16 stone/deepslate block veined with shimmering pastel-rainbow crystals emitting gentle starlight sparkles. Requires an **Iron Pickaxe or better** (Fortune applies) and drops `Raw Aurora Star`.
* **Progression Pacing:** Clearing 1 complete Outpost + its underlying ore caverns yields enough `Raw Aurora Star` to forge roughly **3 to 5 `Aurora Star Blocks`**. Since a portal frame requires **10–14 blocks**, friends are naturally driven to explore multiple biomes, raid **2 to 3 distinct Outposts** (or gamble big at the Village Casino), and gear up properly before opening the rift to Santa’s Cloud Realm.



### Sub-Agent Delegation Directive (`Tier 2 — High-Value Candidate for GPT-6.3-Astra`)

* **Recommended Split:** If your `GPT-6.3-Astra` quota allows 1 secondary call beyond Santa’s Citadel, delegate the **Surface Fortress Exterior Silhouette + Central Keep Basement Shaft + Symmetrical Vault Chamber Dais** to `GPT-6.3-Astra` as a parametric `.nbt` schematic brief—ensuring the fortress looks genuinely terrifying, balanced for co-op siege sightlines, and unmistakably distinct from vanilla pillager towers.
* **Claude Opus 5.5 Ownership:** Build the procedural Jigsaw Labyrinth corridor tiles, trap redstone/block mechanics, `OutpostVaultChestBlockEntity` lock/key logic, `Labyrinth Warden` AI, and the underlying `Aurora Star Ore` cavern carver directly on Claude.

---

**[END OF REVISED PART 2 OF 4]**
