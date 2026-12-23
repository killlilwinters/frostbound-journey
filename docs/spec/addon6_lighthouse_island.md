# ADD-ON #6: THE AURORA LIGHTHOUSE ISLAND AND THE GHOST SHIP (user, 2026-12-23)

**Belongs to AM12, with the monster camps and the screamers** (the user's own words: "the milestone where we were supposed to create campsites for monsters"). The enhanced text below
says "Milestone 5"; that one was finished long ago, and the user's words go first. Not started.

Picture: `docs/reference_art/addon/13_aurora_lighthouse_island.jpg` (island, striped lighthouse, stairs, pier, ghost ship). The text speaks of a second picture, the lantern room from inside;
only the first one was attached.

## The brief, word for word

> We should add, I think, by the coast, or you know what, an island. We should add a rare, maybe you could append it as another milestone. No,
> actually, what was the milestone where we were supposed to create campsites for monsters? Put the new a new idea in that milestone. So. With
> some chance, it's not that often that you will get this, but you may receive. You may find a lighthouse island in the sea or an ocean. That
> island is going to be heavily guarded by, By, the monsters obviously. Maybe we could design a new monster. I'll think about this. In the
> ghost ship, the ghost ship. Besides that lighthouse, island, but the lighthouse is going to be lit up. Is going to be a very big challenge,
> to raid that island. And but the lighthouse will turn out to be powered by an aurora block, so not even the ore, but a solid aurora block.
> So it is high risk, high reward kind of situation. And the the aurora block is going to be at the top of the lighthouse, powering the the
> light itself that shines. You know.

## What matters most in it

- **Rare.** "It's not that often that you will get this." An island in the open sea, heavily guarded, a very big challenge to raid.
- **The lamp is a solid aurora star block**, not ore. It sits at the very top, it powers the light that really shines, and it is the prize: high risk, high reward.
- **The ghost ship** lies at the island. The user may still think up a new monster for it ("Maybe we could design a new monster. I'll think about this").
- Standing wishes apply here too: a composed scene like the picture, dense, not boxy, with a story, furnished inside; native muted textures; the sails see-through like stained glass.

## The enhanced text the user sent with it

# MILESTONE: RARE OCEAN RAID — THE AURORA LIGHTHOUSE ISLAND & SPECTRAL GHOST SHIP
*(Append this directly into **Milestone 5: Frost Raider Outposts, Labyrinths, Vaults & Aurora Star Ore** for **The Frostbound Journey**, targeting **Minecraft Java Edition 26.4.1**. Use the two attached reference screenshots—the Exterior Island/Ghost Ship composite and the Summit Lantern Room interior—as your exact visual targets.)*

## Overview & Role in Progression
Introduce a rare, high-risk / high-reward maritime raid landmark—**The Aurora Lighthouse Island & Spectral Ghost Ship** (`frostbound:aurora_lighthouse_island`)—generating exclusively in deep frozen oceans and polar seas.

Unlike inland Frost Raider Outposts (where squads fight through labyrinths to mine raw Aurora Star Ore), the Lighthouse Island is an **intense open-air coastal siege culminating in a vertical tower climb and mini-boss duel**. At the very top of the lighthouse sits **1x solid `frostbound:aurora_star_block`** powering the beacon beam—giving bold squads an instant full portal block (saving 9 ingots of smelting), balanced by brutal enemy density, exposed ocean footing, and a dedicated **Ice Pirate Captain mini-boss**.

## Worldgen, Rarity & Visual Standards (100% Native 16x16 Voxel)
* **Placement & Rarity:** Generates rarely (`low weight`, spaced ~1,400–2,200 blocks apart) in deep cold/frozen ocean biomes, far enough from mainland coasts to require boats, ice-floe crossings, or Frost Walker travel. Never clips into mainland beaches.
* **Strict Native 16x16 Voxel Fidelity:** Every lighthouse brick, deepslate sea cliff, pier piling, ship hull plank, blocky mast, and sail must use crisp native 16x16 textures and true cubic voxel construction (blocks, stairs, slabs, fences, iron bars, glass panes).
* **Long-Range Prismatic Beacon:** While the solid `Aurora Star Block` remains mounted in the summit lantern pedestal, the lighthouse projects a vivid, sweeping **prismatic aurora light beam** visible from afar through polar fog and snowfall—acting as a dramatic horizon lure for exploring players.

## Structure Blueprint (2 Linked Ocean Pieces)

### 1. The Extended Sea-Stack Lighthouse Island
Build the island **generously scaled** (`~56 × 48 × 52` footprint, not a cramped tiny rock) so co-op squads have room for a proper multi-stage coastal assault:
* **Terrain & Approach:** A dramatic, craggy snowy deepslate sea-stack island rising out of jagged blue-ice floes, backed by a towering jagged rocky cliff crag and dotted with snow-heavy spruce trees.
* **Fortified Landing Pier & Winding Cliff Stairs:** A wide, weathered timber landing pier (`5` blocks wide) extends into the icy water for boat landings and connects straight into wide, lantern-lit winding stone cliff stairs and terraced rocky ledges climbing up to the lighthouse plaza—creating escalating vertical ambush zones.
* **The Red-and-White Striped Lighthouse Tower:** Crowning the central rocky plateau stands a classic, weathered **red-brick and pale-stone striped masonry lighthouse** (thick square-to-octagonal voxel profile with snow ledges, hanging icicles, arrow-slit firing galleries, interior spiral staircase, and cramped supply landings).
* **The Glass Summit Lantern Room & Prize:**
  * A panoramic glass-and-deepslate octagonal chamber framed in brass/iron at the peak of the tower, offering a clear view down onto the floating Ghost Ship through frosted windows.
  * At the exact center rests a raised brass-and-deepslate pedestal cradling **1x solid `frostbound:aurora_star_block`**.
  * **Mining Behavior:** Once unlocked/reached, mining the block (`Iron Pickaxe+`) drops the full solid `Aurora Star Block`, immediately extinguishes the lighthouse's prismatic beam with a resonant crystalline power-down chime, and dims the lantern room! *(Lock the block with a protective frost-ward shimmer until the **Ice Pirate Captain** mini-boss is defeated so players cannot simply pillar up the outside and cheese-mine it without fighting him!)*

### 2. The Moored Spectral Ghost Ship
Hovering slightly or half-entombed in eerie freezing mist right beside the island’s wooden landing pier floats a haunting, luminous **Blocky Spectral Ghost Ship** (`~32` blocks long):
* **Glowing Phantom Hull:** Constructed from pale frost-white and glowing spectral-cyan timber blocks (`frostbound:spectral_plank`, `frostbound:spectral_log`, plus soft emissive hull portholes/lanterns) casting an eerie cold glow over the surrounding dark ocean waves and mist.
* **Blocky Masts & Semi-Transparent Ghost Sails (CRITICAL VISUAL REQUIREMENT):**
  * Rigged with tall blocky spectral masts, rope-fence ratlines, and billowed voxel sails built from a custom **semi-transparent 16x16 translucent cyan block** (`frostbound:spectral_sail_block`, `RenderType.translucent()`).
  * Players must be able to **faintly see the night aurora, falling snow, and mist right through the tattered, glowing cyan sails** (ensure clean alpha-blending/sorting under `26.4.1`'s Vulkan renderer!).
* **Boarding & Ship Loot:** A spectral gangplank connects the Ghost Ship’s deck directly to the island pier/cliffside. Boarding and clearing the Captain’s Cabin and lower cargo hold rewards rich nautical raid loot (enchanted weapons/armor, Golden Apples, Heart of the Sea, Spyglasses, Flare Guns, Thermal Potions, and rare Frost-Legion nautical logs).

## Garrison & New Maritime Enemies

### Island & Ship Defenders
* **Pier & Cliff Garrison:** Coordinated squads of **Ice Walkers**, **Ice Archers** firing from cliff terraces and lighthouse balconies, hovering **Frost Wraiths** drifting around the Ghost Ship and water, and a **Frost Brute** holding the main doorway at the base of the tower.
* **Frostbound Corsairs (`frostbound:frost_corsair`):** Spectral, glowing-cyan frostbitten undead pirate crew wearing tattered icy tricorn hats and sea coats, wielding frosted cutlasses or flintlock-style frost crossbows. They patrol the pier and swarm across the gangplank from the Ghost Ship deck whenever players storm the island, inflicting brief `Chilled` (`Slowness I`) on hit.

### Mini-Boss: The Ice Pirate Captain (`frostbound:frost_pirate_captain`)
Guarding the **Glass Summit Lantern Room** around the solid `Aurora Star Block` pedestal stands a dedicated, memorable co-op mini-boss:
* **Visuals (16x16 Native):** Towering frost-armored spectral pirate captain wearing a frost-crusted tricorn hat, glowing cyan eyes, tattered icy captain’s coat, and wielding a shimmering **Glacial Cutlass**.
* **Boss Bar & Co-op Scaling:** Displays a sleek cyan mini-boss bar (**`CAPTAIN FROSTBEARD — SPECTRAL SCOURGE`**) when players breach the upper tower (`MaxHP = 180 + (nearbyPlayers - 1) * 75`).
* **Signature Combat Moveset:**
  1. **Rime-Cleaver Slash:** Heavy wide cutlass sweep that inflicts `Chilled` and high knockback across the lantern room.
  2. **Phantom Fog Dash:** Briefly dissolves into translucent cyan mist (`0.6s`), dashes behind a targeted player around the Aurora pedestal, and strikes with a frosty lunge.
  3. **Ghostly Bosun's Whistle (at 50% HP):** Blows an eerie echoing pipe that calls 2–3 **Frostbound Corsairs** (or a **Frost Wraith**) up the tower stairwell / outside the glass windows to pressure the squad.
  4. **Freezing Broadside Wave:** Slams his cutlass onto the deepslate floor, sending a narrow fan of jagged ice spikes skimming across the lantern room tiles.
* **Guaranteed Mini-Boss Drops:**
  * Shatters the protective ward on the **solid `Aurora Star Block`** pedestal so the squad can mine their prize.
  * **Glacial Cutlass (`frostbound:glacial_cutlass`):** Fast-swinging pirate sword (Diamond+ tier) that inflicts `Chilled` and grants brief swiftness on kills.
  * **Captain’s Frost-Tricorn (`frostbound:captain_tricorn`):** Iconic wearable 3D pirate winter hat providing Cold Resistance and fast boat/water mobility.
  * Bonus nautical treasure (`Aurora Star Shards`, emeralds, or a rare **Music Disc**).

## Audio, Atmosphere & Persistence
* **Audio:** Approaching within 80 blocks of the island blends a haunting distant foghorn chime, creaking ghostly hull timbers, and lapping icy waves over the Milestone 5 Raid Tension soundtrack (intensifying during the Captain duel in the lantern room).
* **World-State Persistence:** Unconquered Lighthouse Islands stay heavily guarded even after `LIBERATED_NEW_YEAR`, keeping high-stakes ocean raiding playable indefinitely.

## Milestone 5 Verification Checklist (`26.4.1`)
* Confirm the extended sea-stack island, landing pier, red-and-white striped lighthouse, and glowing Ghost Ship generate cleanly together on deep ocean water with zero floating piers or submerged stairs.
* Verify `frostbound:spectral_sail_block` renders with crisp, semi-transparent translucent cyan shading under `26.4.1` Vulkan without sorting artifacts against water or aurora fog.
* Verify the solid `Aurora Star Block` remains ward-protected until `frostbound:frost_pirate_captain` is defeated, and that mining it cleanly extinguishes the long-range prismatic lighthouse beam and drops the full block.
