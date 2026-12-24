# The Cathedral, the Solstice Spark and the Fallen Arch-Deacon (milestone AM9b, directly after AM9)

The user's message of 2026-12-23, word for word, with four pictures in `docs/reference_art/addon7/` (1 boss fight, 2 cloister statues, 3 exterior and permafrost, 4 the Eye of the Solstice).
When to build it was left to me. It comes before the sweet lands (AM10): it changes the portal, the cathedral and the story that everything after it refers to.

## Notes on the message

- The text speaks of five pictures, four arrived. Missing is number 3, the nave with the seal dome and the two spire chains.
- The boss of the text is the **Fallen Arch-Deacon** (a tall ice illager with mitre and bell staff). The boss in picture 1 is **"The Glacial Seraph - Keeper of the Seal"**: six wings of ice, a turning square ring full of eyes,
  dark cubes in the middle, frost beams. The user was told, with this proposal as the default: the Arch-Deacon is the first half of the fight, the Seraph is what the seal makes of him in the second.
- The pictures' rooms are too empty. The nave, cloisters and spires have to be furnished like everything else.
- From the last paragraph: animals and monsters caught in the zone (cows, pigs, creepers) stand there frozen, in textures of blue ice. They never move by themselves, but players can push them.
- No underground part. Festive Village architecture stays as it is, only a frozen pass over it.
- The portal may stand anywhere. The Spark is the only igniter, reusable, and can never be lost for good.

---

# NEW MILESTONE / CONTENT ADDITION: THE UNIQUE CATHEDRAL, THE SOLSTICE SPARK & THE FALLEN ARCH-DEACON
*(Drop-in expansion for **The Frostbound Journey**, targeting **Minecraft Java Edition 26.4.1**. Slot this cleanly into your current milestone plan and harmonize it with the existing codebase, cathedral build, and progression loop.)*

---

## 1. HIGH-LEVEL PURPOSE & UPDATED ENDGAME LORE

Our colossal dark deepslate **Cathedral** is already an iconic centerpiece, and this addition gives it **major campaign meaning** as the **single unique Stronghold-style landmark on the entire Overworld map**—acting as the final Overworld lock standing between players and Santa’s Cloud Realm.

### Core Lore Integration
* **Origin of the Invasion:** The **Solstice Spark** (the radiant, star-like dimensional relic sealed inside the Cathedral) is the exact power source the Frost King and his Ice Legion used to tear open their portal from **Santa’s Cloud Realm** into the Overworld, allowing them to corrupt both realms.
* **The Two-Part Portal Lockdown:**
  1. **Step 1 — The Frame (Aurora Star Ore / Blocks):** Across the Overworld, the Ice Legion and Pillagers heavily guard **Aurora Star Ore** inside Outposts (and rare Aurora Lighthouse Islands) because they know Aurora Star Blocks are needed to construct a portal frame.
  2. **Step 2 — The Ignition (The Solstice Spark):** Replace any casual craftable Flint-and-Steel-style portal igniter! To actually ignite an Aurora Star Portal, players MUST track down the **one-of-a-kind Cathedral**, break its seal, defeat its guardian boss (**The Fallen Arch-Deacon**), and claim the **Solstice Spark**.
* **Player Freedom on Portal Placement (CRITICAL):** Do **NOT** force players to build or keep their portal inside the Cathedral. Players are completely free to mine Aurora Star Ore, build their Aurora Star Portal frame **anywhere in the Overworld they choose** (their base, a village, a favorite biome), and then bring the **Solstice Spark** home to ignite it.
* **Difficulty Tier:** Conquering the Cathedral and defeating **The Fallen Arch-Deacon** should be **one of the hardest challenges in the entire mod**—demanding enchanted Diamond/Netherite gear, potions, and co-op coordination—tuned to be a serious pre-dimension climax, just slightly more doable than the final Frost King fight in Santa’s Cloud Realm.
* **NO Underground Catacombs:** Keep all underground dungeon-crawling exclusive to **Frost Raider Outposts**. Everything in the Cathedral happens **above ground** across its massive nave, dark side cloisters, and towering twin spires.

---

## 2. VISUAL REFERENCE GUIDE (EXPLAINING THE 5 ATTACHED SCREENSHOTS)

Use the 5 attached concept screenshots to guide palette, atmosphere, lighting, and native 16x16 voxel aesthetics:

1. **Screenshot 1 — Tracking the One Cathedral (`Eye of the Solstice`):** Shows a player tossing a glowing prismatic **Eye of the Solstice** into the night sky, floating toward the single dark twin-spired Cathedral on the frozen horizon.
2. **Screenshot 2 — Cathedral Exterior & Permafrost Exclusion Zone:** Shows the existing **dark deepslate Cathedral kept intact** (do NOT turn the cathedral itself into ice—its dark silhouette makes the stained-glass windows pop!), with glowing cyan ice fissures creeping only up its lower stone foundation, surrounded by a dead frozen perimeter of ice trees and blackened permafrost soil. [Image: Gemini_Generated_Image_b377752742122cd7.jpeg; ref=image_d352deb2-5bf7-4505-89c4-5a93e4ea82d3] [Image: Gemini_Generated_Image_961bd63a7fbba1f32.jpeg; ref=image_57e8b486-c841-4851-bb94-9536ff7f7081] [Image: Gemini_Generated_Image_961bd63a7fbba1f31.jpeg; ref=image_0b3a45f7-1ee7-44a7-a2ed-898b2500dc87] [Image: Gemini_Generated_Image_961bd63a7fbba1f3.jpeg; ref=image_fb73aed4-0721-43c3-9d5d-d99715a5e0ca] 
4. **Screenshot 4 — Cloister Horror (`Weeping Frost Statues`):** Shows eerie, cracked blue-ice statues with glowing eyes lurking inside the Cathedral’s dark side corridors, stalking silently behind an unsuspecting player.
5. **Screenshot 5 — Boss Fight (`The Fallen Arch-Deacon — Keeper of the Seal`):** Shows a strictly **native blocky Minecraft** towering boss (oversized corrupted ice-illager proportions, blocky stepped bishop mitre, glowing 2-pixel cyan eyes, dark frost-trimmed robe, and blocky bronze-and-ice bell staff) unleashing a snowflake shockwave ring in the central aisle while teammates in diamond armor fight him beneath the rose window.

---

## 3. PROGRESSION & GAMEPLAY SYSTEMS TO IMPLEMENT

### A. Tracking the Single Unique Cathedral (`Eye of the Solstice`)
* **Worldgen Uniqueness:** Configure the Cathedral so **only ONE generates per Overworld** (at a meaningful exploration distance from world spawn, e.g., `1,500–3,000` blocks out, similar to a Stronghold) and persist its coordinates cleanly in `FrostboundWorldData`.
* **Cross-Dimension Crafting Recipe:** Players craft the throwable **Eye of the Solstice** (`frostbound:eye_of_the_solstice`) by combining **`Aurora Star Shard`** (earned from Overworld Outposts) + **`Ice Blaze Powder`** (earned from **Ice Blazes** in the Frozen Nether).
* **Behavior:** Works like an Eye of Ender—right-clicking throws a glowing aurora-tinted orb that rises, drifts cleanly toward the single Cathedral's `(X, Z)` coordinates while trailing starlight particles, and drops/shatters cleanly so squads naturally connect Outpost raiding, Frozen Nether runs, and the Cathedral hunt into one cohesive loop.

### B. The Permafrost Exclusion Zone & Frozen Perimeter
When the unique Cathedral generates, transform a wide surrounding radius (e.g., `~90–140` blocks around the monument) into a deadly, cursed dead zone:
* **Keep the Cathedral Dark Deepslate:** Preserve our existing dark deepslate gothic architecture and glowing stained-glass windows; only add subtle creeping cyan ice-crystal fissures cracking up the exterior foundation and frost lining the base steps.
* **Rock-Hard Permafrost Soil (`frostbound:cursed_permafrost`):** Replace natural dirt/grass/stone surface layers in the radius with blackened, frost-veined permafrost that has **extremely high mining hardness** (brutally slow to dig even with enchanted Diamond/Netherite Efficiency picks). This makes the ground look scorched-frozen and naturally discourages tunneling underneath the Cathedral walls to cheese the entrance.
* **Frozen Ice Forest:** Replace trees inside the exclusion zone with eerie, lifeless **solid translucent blue-ice and packed-ice trees** dusted with frost.
* **Frozen Nearby Villages (DO NOT REWORK VILLAGES):** Do NOT redesign our existing Festive Village architecture. Instead, if one of our existing Festive Villages happens to generate within or along the edge of the Cathedral's cursed radius (or if a small frozen outpost hamlet spawns nearby using our *exact* existing village house templates), apply a chilling frozen-in-time pass: extinguish campfires, frost over the windows/bazaar stalls, and replace live villagers inside that dead zone with silent **Ice-Encased Villager Statues** frozen mid-fleeing away from the Cathedral.

### C. Inside the Cathedral: The Twin-Spire Seal & Cloister Horror
* **The Altar Seal:** At the altar beneath the rose window hovers the radiant **Solstice Spark** encased inside an indestructible frost-crystal dome, visibly linked by **two glowing cyan energy chains** stretching up into the Cathedral’s twin front spires.
* **Breaking the Seal (Twin Spires):** To shatter the altar's barrier and summon the boss, players must explore the dark side cloisters and ascend **both twin spires** to destroy/break the two frozen **Spire Seal Anchors** (or thaw/strike frozen spire bells—adapt whichever interacts most cleanly with our existing spire interior geometry). Breaking the first anchor visibly shatters one chain with a booming echo; breaking the second snaps the final chain, shatters the altar dome, plunges the nave into swirling frost mist, and awakens **The Fallen Arch-Deacon**!
* **New Horror Mob — Weeping Frost Statues (`frostbound:weeping_frost_statue`):**
  * *Visuals (16x16 Native):* Rigid, blocky cracked-blue-ice choir/sentinel figures with cold glowing eyes placed along the dim cloister hallways and spire stairwells.
  * *Core Mechanic:* **Freeze completely motionless** (invulnerable or high-resistance stone/ice state) whenever any player is looking directly at them within sightline; the moment all players turn their backs or break eye contact, they glide silently and rapidly forward, dealing heavy freezing melee strikes (`Chilled` + frostbite) if they catch a player off-guard. Forces squads to watch each other's backs while navigating the dark corridors!

### D. Boss Encounter: The Fallen Arch-Deacon — Keeper of the Seal (`frostbound:fallen_arch_deacon`)
* **Strict Native Minecraft Model:** Must look 100% native to Minecraft (see Screenshot 5)—a towering `~3.5`-block-tall corrupted ice-illager/evoker silhouette built strictly from crisp cubic boxes and 16x16 textures (pale frost-gray villager/illager face with furrowed brow and glowing cyan eyes, stepped deepslate-and-ice bishop mitre, layered dark frost-and-gold robes, wielding a heavy blocky bronze-and-ice bell staff). **Zero realistic/Dark Souls anatomy or smooth meshes.**
* **Multiplayer Scaling:** Custom boss bar (`THE FALLEN ARCH-DEACON — KEEPER OF THE SEAL`) scaling HP and attack pressure smoothly for `2–8` concurrent players—tuned as a punishing, memorable co-op fight just below the Frost King's final tier.
* **Signature Attacks & Mechanics:**
  1. **Tolling Bell Shockwave:** Slams his bronze-and-ice staff down with a booming cathedral bell chime, unleashing an expanding ring of pixelated cyan frost-mist and snowflake particles across the stone aisle (heavy knockback + `Chilled`, avoidable via timed jump or shield block).
  2. **Sanctuary Frost Fissures:** Sweeps his staff to send jagged rows of blue-ice spikes racing straight down the nave between the pews.
  3. **Veil of Judgment (Phase 2 at ~50% HP):** Briefly dims the nave in swirling cold fog while summoning 2–3 **Weeping Frost Statues** or **Frost Wraiths** down the flanks, forcing teammates to call out sightlines while dodging his sweeping bell strikes.
  4. **Censer Frost-Bolts:** Launches arcing cyan frost orbs from the staff tip to punish players trying to snipe him from afar.
* **Audio Integration:** Pair the Cathedral zone and fight seamlessly with our haunting sacred-dread cathedral organ & choir soundtrack—intensifying dynamically with heavy percussion and tolling sanctuary bells when The Fallen Arch-Deacon awakens.

### E. Victory Reward & Portal Ignition (`The Solstice Spark`)
* Defeating **The Fallen Arch-Deacon** clears the boss fog, drops his signature loot (such as a rare **Arch-Deacon’s Bell Staff** or **Cursed Mitre** plus enchanted relics/Music Disc), and unlocks the **Solstice Spark** (`frostbound:solstice_spark`) floating above the altar.
* **Portal Activation:** Picking up the **Solstice Spark** grants a major server-wide advancement (`Keeper of the Spark`) and serves as the **sole reusable ignition relic** capable of lighting any valid **Aurora Star Block** portal frame anywhere in the Overworld—allowing players to carry it back to their home base or build their gateway wherever they wish!
* **Post-Defeat State:** Keep the surrounding exclusion zone hauntingly frozen (or optionally let the Cathedral’s stained glass shine warmer once the Deacon falls), while ensuring the Solstice Spark cannot be permanently lost in multiplayer (e.g., indestructible item entity, craftable backup/duplication at the cleared altar, or safely re-claimable by teammates).

---

## 4. CREATIVE FREEDOM & INTEGRATION DIRECTIVE

You have complete visibility into our existing codebase, cathedral geometry, village generator, and progression pacing. Use your engineering and design judgment freely:
* If any detail above (such as exact spire staircase routing, how the two spire chain anchors fit inside the existing towers, boss HP/damage numbers, or how frozen perimeter villages hook into our existing Festive Village generator) needs adjusting to make the gameplay feel tighter, fairer, and more coherent with the rest of our world—**adapt and refine it proactively**.
* Ensure strict `Minecraft 26.4.1` multiplayer safety (server-authoritative boss state, zero client-class leaks on dedicated servers, clean `SavedData` persistence for the unique Cathedral coordinates and defeated seal state, and crisp native 16x16 textures throughout).

It's free up to you to decide when you're going to be doing this. Whether you're going to be appending this as next add on milestone or you will consider this as a kind of like, storytelling enhancement and will decide to do it now. That doesn't matter to me. What matters is, the Screenshots of the concept art. It's just a concept art. It doesn't mean you should follow it one to one. Obviously, keep the cathedral model close to what it is on the concept arts because this is basically the model that we currently have. You will just have to make it a bit frozen looking. You know, there is going to be the radius where everything else will be frozen in there. So I don't know. Maybe maybe you know what you you know what what will be good. Take mobs cows, pigs, even creepers for that matter. Restyle them to be frozen. like make that make make their texture blueish, right? Blue tint over it, and make them frozen, actually frozen. But the players will be able to push them. Like they're still gonna be mobs. They will not be moving. They they're just not gonna be moving. To emphasize how big of an influence this power that these ice creatures are holding have, and obviously, so what was I talking about? The concept arts is that the interiors are may not be as filled as we would have liked it to be, right? Especially in the screenshot in the concept art where the unsettling nave and twin spire chains are over the, Altar, right? It looks so empty. We don't need that. As I told you before, everything you create, you gotta fill it in. You gotta make it look filled, nice. I see you've been doing a lot of work to actually make this mod not just a follow, not just follow the concept arts blindly, and you actually enhanced it so much since. This is the spirit that I want you to keep here. Okay, so I'm just sending you this idea. This has to be implemented. This has to edit the lore. It has to change the lore of the game that we're making, the mod that we're making. There you go.

---

## Follow-up of 2026-12-24: the land that leads up to the cathedral

The user's words, with two pictures (`docs/reference_art/addon7/5_graveyard_and_crypts.jpg`,
`docs/reference_art/addon7/6_ruined_cloister_and_fountain.jpg`):

> Don't you feel like the area around cathedral is a little bit empty like I would like ruins around it I like to see
> ruins around there right and with some chests to loot maybe it's not good now like crazy rude loot loot but is gonna be
> something 70s concert photos you see frozen fountain I would like to see this in front how they cathedral and then the
> Grave which is also rendered in front of the cathedral this can be in the back in just some general like stone ruins
> around it do without refined to explore before actually coming into the cathedral this is this is my take about filling
> out stuff right we not only should fill out interiors but also exteriers of around the structures so the biggest take
> Minecraft default mention it is very interesting to explore there's like nothing around it it's just like sticks out so
> much and it's so huge as it takes out from the rest of the world right so we got to build this gradual kind of like lead
> up to the cathedral and so first the player will see the frozen blend around it frozen animals that once again I'm going
> to repeat your able you see account that's absolutely not moving very able to push it like it's an entity you're able to
> kill it for food but it's frozen and it looks blue right and also but then you come closer and you come closer as that
> you're starting to see like stone ruins or stone brake ruins and as you come closer you see more of them and then you
> come to the cathedral which has these around the stuff finally concept are that I'm sending you once again it's up to
> you to decide when you're going to be doing this

What it asks for:

1. **A frozen fountain** in front of the cathedral (picture 6): round stone basin, centre column, ice standing where the
   water leapt, icicles on every rim, ice run over the paving.
2. **A graveyard with crypts** (picture 5): walled and railed, headstones, table tombs, broken lamp posts with cold
   lanterns, small mausoleums that can be entered, with a chest, candles and cobwebs. It may lie at the back or the side.
3. **A ruined cloister** (picture 6): arches with half their roof gone, a wall with broken coloured windows, crates,
   barrels and chests tucked inside.
4. **Stone ruins all around**, thin far out and thicker close in, with modest loot, so that there is something to explore
   before going in.
5. **The order of the approach**: frozen land first, then frozen animals, then the first stones of a ruin, then more and
   more of them, then the cathedral in the middle of it all.
6. **Frozen animals are creatures, not statues of blocks**: a cow that does not move at all, that can be pushed like any
   other, that can be killed for food, and that looks blue.
7. As a rule for every great building: fill the outside as well as the inside.
