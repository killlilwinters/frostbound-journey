# ADD-ON PROMPT: THE FAIRY-TALE BIOME & SOUNDTRACK EXPANSION — PART 1 OF 2

*(Append this directly to your existing Mod Specification alongside the attached biome reference screenshots. Reply **"continue"** for Part 2 of 2.)*

---

## A. ADD-ON PURPOSE, INTEGRATION CONTEXT & VERSION ALIGNMENT

This document is an **official expansion add-on** to the primary specification for **The Frostbound Journey** (`mod_id: frostbound`), targeting **Minecraft Java Edition `26.4.1`**.

Your objective is to seamlessly integrate **11 new ultra-dense fairy-tale surface biomes** plus **1 vertically coupled subterranean cave biome** (12 biome registries total) into the existing Overworld winter world-generation pipeline—alongside every custom block, flora piece, micro-structure, crafting chain, ambient soundscape, and **bespoke signature musical composition** detailed below.

### How to Use the Attached Reference Screenshots

You have been provided with visual reference screenshots for these new biomes. Treat those screenshots as **artistic direction for color palette, visual density, lighting mood, and landmark scale**—NOT as permission to break native Minecraft block geometry. Every biome must feel just as lush, dense, and jaw-dropping in-game as in the screenshots, achieved purely through layered native Minecraft voxels, custom 16x16 textures, clever block combinations, hanging foliage, emissive details, and rich environmental storytelling.

---

## B. STRICT NATIVE VOXEL & 16x16 PIXEL-ART STANDARDS

1. **Pure 16x16 Native Textures:** Every new block, plant, item, particle, and entity texture introduced by this expansion MUST strictly follow classic **16x16 Mojang pixel-art resolution** and color shading. Never generate 32x, 64x, or 128x high-resolution textures.
2. **TRUE BLOCK-BUILT MACRO GEOMETRY (NO SMOOTH/ROUNDED 3D MODELS):**
* Large biome features—including giant yarn balls, massive bellflower stems, frozen waterfalls, cathedral arches, bookshelves, brass telescopes, armillary rings, shipwrecks, and organ pipes—**MUST be built out of standard Minecraft cubic blocks, stairs, slabs, walls, fences, trapdoors, and carpets**.
* **Explicit Anti-Sphere Rule:** Do NOT replace macro environmental objects with smooth, high-poly, circular, or spherical custom `.json`/entity models (for example, the giant yarn balls in *Wool & Quilt Patchwork Downs* must be sculpted as chunky, stepped voxel spheres made of textured wool blocks and carpet layers, never smooth rounded balls).
* Reserve custom non-cubic block models strictly for small, native-feeling details (lanterns, sleigh bells, crystal clusters, hanging potion bottles, candle clusters, open books, and delicate flowers/vines).


3. **Anti-Barren Density Rule:** Never let a biome degenerate into flat snow with sparse recolored trees. Every chunk across all 12 biomes must layer at least **four visual tiers**:
* **Ground Layer:** Varied snow depths, custom soils/moss/cobble patches, puddles/streams, pebbles, flowers, mushrooms, berries, or fallen props.
* **Mid-Level Layer:** Dense shrubs, boulders, ruins, lanterns, fences, boardwalks, shrines, or interactive resource nodes.
* **Canopy / Vertical Layer:** Custom multi-variant trees, giant flora, cliffs, arches, pipes, hanging vines/garlands/chimes, and emissive fixtures.
* **Atmospheric Layer:** Custom biome-tinted fog/sky shifts, floating biome particles, 3D localized ambient sounds, and the biome's dedicated musical track.



---

## C. CREATIVE AUTONOMY MANDATE

Every mechanic, block palette, landmark, and musical direction in this add-on is your **creative foundation—not a ceiling**. You are explicitly authorized and encouraged to exercise deep creative judgment throughout implementation:

* Invent additional fitting micro-structures, hidden secrets, buried lore books, cozy decorative blocks, winter foods, potion ingredients, and environmental storytelling vignettes whenever they strengthen a biome's fairy-tale identity.
* Ensure every biome feels **mechanically meaningful** to a multiplayer survival group—offering distinct reasons to visit, forage, build bases, shelter from Nighttime Blizzards, or prepare for Frost Raider Outposts and the endgame.
* Never cut corners on visual density or atmosphere. If an extra detail makes players stop dead in their tracks to take a screenshot with their friends, build it.

---

## D. BESPOKE BIOME SOUNDTRACK & DYNAMIC AUDIO ENGINE

**Every single biome in this expansion MUST have its own original, dedicated musical track** rendered as clean, seamless looping `.ogg` audio and registered into a dynamic client-side `BiomeMusicController`.

### Stepping Beyond Classic Minimalist Minecraft Audio

* **Do NOT limit these compositions to sparse, classic solo-piano Minecraft plinks.** Keep thoughtful pacing, emotional breathing room, and tasteful restraint so the music enhances survival exploration rather than feeling like noisy arcade loops—**but step boldly outside traditional Minecraft instrumentation** to achieve genuinely breathtaking, cinema-grade emotional impact.
* Use rich, evocative instrumentation tailored to each biome's soul: booming cathedral pipe organs, haunting wordless/sacred choirs, orchestral string ensembles, soaring cellos, glass harmonicas, analog cosmic synthesizers, sub-bass swells, brass horns, celesta, music-box tines, hammered dulcimers, sleigh bells, crystalline chimes, warm folk woodwinds, and subtle atmospheric drones.
* **Music Must Amplify Emotion Without Drowning Gameplay:** Keep exploration mixes dynamic and spacious—letting sparse, haunting openings gradually swell into unforgettable emotional peaks before receding gently back into ambient soundscapes.

### Technical Audio Integration Rules

* **Crossfading & Hysteresis:** Entering a new biome smoothly crossfades the previous track out over **4.0 seconds** while fading the new biome track in, protected by a **10-second border hysteresis buffer** so stepping back and forth across a chunk line never restarts songs awkwardly.
* **Vertical Transition Awareness:** Descending underground from *Frozen Lantern Fjord* into *Bioluminescent Frost-Coral Caverns* triggers a smooth subterranean low-pass filter sweep into the cavern’s dedicated bioluminescent underwater-chime soundtrack.
* **Priority Hierarchy:** Boss Music > Outpost Raid / Labyrinth Tension > Nighttime Blizzard Storm Layer *(suppressed inside warm sanctuary biomes like Candlelit Waxwood or Stained-Glass Cathedral)* > Village Bazaar Theme > Individual Biome Signature Track.
* **Jukebox Collectibility:** Include rare **Custom Music Disc** versions of the flagship tracks (especially *Stained-Glass Cathedral Glade* and *Astral Observatory Peaks*) inside biome treasure caches and Outpost Vaults.

---

## E. EXHAUSTIVE BIOME DOSSIERS (BIOMES 1–6 OF 12)

---

### BIOME 1: Silver Birch & Sleigh-Bell Woods (`frostbound:sleigh_bell_woods`)

* **Fantasy & Role:** A luminous, enchanted high-canopy silver forest where crisp winter sunlight slices through white birch trunks, wind chimes ripple overhead with every breeze, and glowing blue fairy-ring mushrooms guide travelers through the drifts. Serves as a vibrant early-to-mid-game foraging woodland and potion-ingredient hub.
* **Terrain Shaping & Climate Placement:**
* *Climate:* Cool, moderate-humidity woodland transitioning cleanly between *Frosted Pine Valley*, *Gift Tundra*, and *Bellflower Ice Meadow*.
* *Topography:* Gently rolling ridges with shallow mossy depressions, low snow-draped moss boulders (`2×2` to `4×3` mossy cobblestone/snow-cap mounds), and winding natural snow clearings dappled with bright light shafts.


* **Custom 16x16 Block, Flora & Prop Palette:**
* `frostbound:silver_birch_log` & `frostbound:silver_birch_planks` — Crisp snowy-white bark with pale silver-gray streaks and frost crevices; crafts into bright silvery-white decorative winter timber.
* `frostbound:frosted_birch_leaves` — Dense, translucent-feeling white-and-pale-sage leaves dusted heavily with snow along top edges, shedding subtle sparkling frost motes.
* `frostbound:brass_sleigh_bell` — Small hanging custom-modeled golden brass bell block that attaches beneath birch branches and logs; sways visually in wind and emits delicate pitched bell chimes when players walk within 6 blocks or hit it with snowballs.
* `frostbound:crimson_berry_lantern` — Warm glowing red glass-and-iron hanging lantern (`Light Level 13`) suspended by short chains from overhanging silver branches.
* `frostbound:frostcap_mushroom` — Emissive icy-cyan glowing mushroom (`Light Level 9`) generating exclusively in distinct **circular Fairy Rings** (radius `3–5` blocks) around mossy patches.
* Ground clutter: `frostbound:frosted_silver_grass` (tall wispy pale-cyan blades), `frostbound:holly_bush` (dense dark-green shrub dotted with bright red berries), and layered snowdrifts.


* **Landmarks, Micro-Structures & Visual Density:**
* **Curving Arch-Birch Trees:** Custom tall multi-branching birch trees (heights `10–18` blocks) with distinct horizontal side-arms jutting out specifically to hold dangling `brass_sleigh_bell` and `crimson_berry_lantern` clusters at varying heights, creating a densely layered, cathedral-like sunlit canopy.
* **Mossy Bell-Shrine Arbors:** Rare rustic white-birch timber archways draped in sleigh-bells and garlands marking ancient forest crossroads, concealing small moss-covered chests with leather winter wear, arrows, and silver wood curios.
* **Fairy-Ring Clearings:** Naturally spaced bright clearings ringed by glowing `frostcap_mushroom` circles centered on a mossy boulder or weathered birch stump.


* **Gameplay, Survival & Crafting Hooks:**
* **Frost-Sight Brewing:** Brewing `frostcap_mushroom` in a Brewing Stand creates **Potions of Frost-Sight**—granting crystal-clear vision that cuts directly through **Nighttime Blizzard whiteouts** and **Frozen Nether blue-gray fog**, plus highlighting nearby hidden ice mobs with a faint cyan outline.
* **Sleigh-Bell Alarm System:** Players can harvest `brass_sleigh_bell` blocks with Silk Touch or craft them to string around their survival base perimeter; any hostile mob passing beneath a hung sleigh-bell rings it audibly to alert friends indoors.
* **Wildlife & Threats:** Abundant winter foxes, rabbits, and roaming **Reindeer** by day; occasional mischievous **Snowball Goblins** stealing berries beneath the bushes; Ice Walkers stalk between the pale trunks during Day 4+ blizzards.


* **Ambient Soundscape & Particles:** Soft, randomized harmonic wind-chime tinkles triggered near canopy bells, crisp snow-crunch ambiance, drifting golden-white sunlit snow motes.
* **Signature Musical Composition — *"Chimes of the Silver Canopy"*:**
* *Vibe:* Crisp, luminous, fairytale-delicate, and quietly nostalgic.
* *Instrumentation:* Sparkling celesta, bright bowed string harmonics, gentle plucked concert harp, subtle real brass sleigh-bell rhythmic accents (never cheesy jingle-bells—delicate, wintry, reverberant chimes), and a warm legato cello melody gliding underneath.
* *Pacing:* Begins sparse with airy wind-chime arpeggios, swells warmly into an uplifting enchanted waltz in 3/4 time, then dissolves gracefully into shimmering high strings.



---

### BIOME 2: Bellflower Ice Meadow (`frostbound:bellflower_ice_meadow`)

* **Fantasy & Role:** A breathtaking high-alpine storybook valley frozen mid-bloom beneath the northern lights, where colossal arching botanical stalks suspend giant translucent glowing cyan bellflowers overhead like living streetlamps. Acts as a magical enchanting-reagent sanctuary and stunning base-building valley.
* **Terrain Shaping & Climate Placement:**
* *Climate:* High-elevation alpine valley cradled between *Aurora Glacier*, *Shattered Ornament Peaks*, and *Silver Birch Woods*.
* *Topography:* Broad undulating glacial meadow bowls bordered by steep snow-dusted cliff walls, bisected by narrow frozen crystal-ice rivulets and crisscrossed by low, crumbling **mossy dry-stone pasture walls** (`1–2` blocks tall, overgrown with snow and frost-ivy).


* **Custom 16x16 Block, Flora & Prop Palette:**
* `frostbound:giant_bellflower_stem` — Thick, vibrant frosted-sage segmented botanical stem block (`16x16` ribbed plant texture) capable of curving upward and arching `7–13` blocks overhead across walking paths.
* `frostbound:crystal_bellflower_blossom` — Multi-block sculpted voxel lantern-blossom built from glowing translucent cyan-and-white crystalline petal blocks (`Light Level 14`) hanging downwards in clusters of 2–3 off each arched stalk, continuously dripping shimmering cyan pollen-snow particles onto the trail below.
* `frostbound:bellflower_petal_block` & `frostbound:bellflower_lamp` — Craftable glowing cyan-white floral light blocks and hanging base lanterns.
* Dense ground flora: `frostbound:snowdrop_cluster` (delicate white nodding blossoms), `frostbound:frost_crocus` (vivid periwinkle-blue flowers), `frostbound:ice_fern`, and frosted mossy cobblestone rubble along the old stone walls.


* **Landmarks, Micro-Structures & Visual Density:**
* **Living Bellflower Arcades:** Giant arching bellflower stalks naturally generate in paired clusters along valley trails and frozen brooks, creating glowing cyan floral tunnels you literally walk underneath while gazing up at the aurora sky.
* **Ruined Shepherd Stone Enclosures:** Low, weathered mossy stone-brick ring walls half-buried in drifts, enclosing dense patches of rare frost-crocuses, glowing crystal buds, and occasional weathered stone benches or buried supply urns.


* **Gameplay, Survival & Crafting Hooks:**
* **Winter Charm Enchanting:** Shearing or harvesting `crystal_bellflower_blossom` yields `Luminous Bellflower Petals`—a primary crafting component for **Winter Charms** (passive Cold Resistance, gentle Mana/Regeneration boosts, or Snowfall Light Aura) and stunning decorative cyan base lighting.
* **Pollen Glow Trail:** Walking directly beneath dripping giant bellflower blossoms grants 20 seconds of `Starlight Step` (leaves brief harmless twinkling footsteps that help co-op friends follow each other through twilight and blizzards).
* **Wildlife & Threats:** Peaceful grazing **Reindeer** and glowing frost-moth ambient particles; serene during clear nights, though **Frost Wraiths** drift eerily between the glowing stalks during Day 4+ blizzards.


* **Ambient Soundscape & Particles:** Soft crystalline hum radiating from giant bellflowers, gentle alpine breeze whistling through stone walls, constant falling cyan pollen-sparkles.
* **Signature Musical Composition — *"Lullaby of the Frozen Bloom"*:**
* *Vibe:* Dreamlike, tender, luminous, and bittersweet—like discovering a secret garden preserved forever in glass.
* *Instrumentation:* Ethereal glass harmonica, soft felt-hammer piano, lush warm string quartet swells, delicate glockenspiel droplets mimicking falling glowing pollen, and a hauntingly pure solo flute line echoing gently across the valley.



---

### BIOME 3: The Snowglobe Terraces (`frostbound:snowglobe_terraces`)

* **Fantasy & Role:** A dramatic vertical fairy-tale mountain gorge carved into stepped snowy limestone shelves, where roaring mountain waterfalls froze mid-cascade into shimmering translucent ice curtains pouring into steaming turquoise thermal pools. Serves as a scenic vertical traversal biome, natural Warmth sanctuary, and hidden-cave treasure zone.
* **Terrain Shaping & Climate Placement:**
* *Climate:* Steep alpine highland and river-headwater zone bordering *Aurora Glacier*, *Frosted Pine Valley*, and *Astral Observatory Peaks*.
* *Topography:* Multi-tiered **terraced limestone & snow-capped rock ledges** (`4–8` blocks tall per tier) stepping dramatically up cliff amphitheaters, sculpted with natural basin depressions at the foot of every tier to cradle hot-spring pools.


* **Custom 16x16 Block, Flora & Prop Palette:**
* `frostbound:frosted_limestone` & `frostbound:carved_terrace_stone` — Warm cream-and-pale-gray layered sedimentary rock with icy crevices that contrasts richly against blue ice and snow.
* `frostbound:frozen_cascade_ice` — Vertically streaked translucent cyan-and-white glacial ice blocks with hanging voxel icicle fringes along lower overhangs, mimicking frozen falling water.
* `frostbound:thermal_spring_water` — Vibrant milky-turquoise steaming water liquid (`Light Level 6`) emitting thick rising cozy white steam plumes and gentle surface ripples.
* `frostbound:bonsai_pine_log` & `frostbound:snow_dusted_bonsai_leaves` — Gnarled, leaning dark-bark cliffside pines with flat, heavily snow-capped horizontal foliage pads hanging warm iron lanterns on chains.
* `frostbound:terrace_stone_shrine` — Mossy stepped cobblestone-and-lantern shrine pillars placed organically along pool rims.


* **Landmarks, Micro-Structures & Visual Density:**
* **Frozen Cascade Curtains:** Multi-story translucent ice sheets spanning cliff faces from upper terraces down into lower turquoise basins, framed by jagged icicle stalactites.
* **Arched Fairy-Light Footbridges:** Rustic spruce-and-slab arched wooden bridges draped in tiny glowing pixel fairy lights spanning across narrow turquoise pools and waterfall spillways between terraces.
* **Behind-the-Falls Hidden Grottoes:** Roughly 40% of major frozen waterfall curtains conceal **hollow mossy rock chambers** carved directly behind the translucent ice wall—players who mine through the ice discover hidden lantern-lit hermit alcoves containing thermal potions, rare ores, fishing/mining gear, or lore journals.


* **Gameplay, Survival & Crafting Hooks:**
* **Natural Thermal Oases:** Standing in `thermal_spring_water` rapidly clears Frostbite, restores Warmth to 100%, and grants 90 seconds of `Steaming Vigor` (Warmth Drain Immunity + Regeneration I)—making the Terraces a lifesaving checkpoint during long expeditions.
* **Bottling Thermal Water:** Right-clicking a spring with a Glass Bottle collects `Bottled Spring Steam`, an upgraded base ingredient for Warmth and Hearthfire Potions.
* **Wildlife & Threats:** Mountain goats leaping across limestone steps; stray **Ice Archers** perching on high waterfall ledges after Day 4, challenging players to cross bridges with shields up.


* **Ambient Soundscape & Particles:** Gentle bubbling hot-spring water, subtle creaking glacial ice, wind-rustled bonsai needles, thick cozy white steam rising off every turquoise basin.
* **Signature Musical Composition — *"Stillness of the Glass Cascade"*:**
* *Vibe:* Majestic, tranquil, crystalline, and deeply restorative.
* *Instrumentation:* Resonant hammered dulcimer, flowing harp arpeggios (evoking water frozen in motion), warm low woodwinds (bass clarinet & oboe), shimmering metallic vibraphone tones, and slow sweeping orchestral cellos.



---

### BIOME 4: Candlelit Waxwood Thicket (`frostbound:candlelit_waxwood`)

* **Fantasy & Role:** A surreal, unforgettable nocturnal sanctuary where colossal melting beeswax pillar trees burn permanently with giant flickering candle flames, turning an otherwise pitch-black evergreen thicket into a golden, honey-scented fortress against the winter dark.
* **Terrain Shaping & Climate Placement:**
* *Climate:* Dense deep-forest basin tucked beside *Starlight Tinsel Canopy*, *Stained-Glass Cathedral Glade*, and *Lantern Spruce Forest*.
* *Topography:* Enclosed shadowy woodland hills with uneven snow-blanketed hollows, terraced ledges coated in hardened golden wax flows, and dense dark-pine perimeters that frame the golden glow from afar like a beacon at night.


* **Custom 16x16 Block, Flora & Prop Palette:**
* `frostbound:beeswax_pillar_block` & `frostbound:crimson_wax_block` — Smooth warm cream-ivory and deep festive crimson 16x16 wax blocks with subtle translucent sheen; mine quickly with axes or shovels.
* `frostbound:dripping_wax_overhang` — Melted, stepped wax-drip trim and hanging wax stalactites wrapping the upper shoulders of every giant candle trunk.
* `frostbound:giant_wick_flame` — A colossal, permanently burning animated `3×3` / `2×2` voxel fire crown (`Light Level 15`, non-spreading, warm golden ember particles) blazing atop each waxwood tree—visible from 100+ blocks away through blizzard fog!
* `frostbound:molten_wax_puddle` — Glowing warm amber-gold floor slabs/carpets pooling around candle tree bases (softly warm to stand on; never burns players).
* `frostbound:taper_candle_sapling` — Clusters of 3–5 miniature glowing ground candles sprouting like mushrooms along snow trails, tangled tightly with dark `spruce` trees and climbing `frostbound:holly_vines`.


* **Landmarks, Micro-Structures & Visual Density:**
* **Colossal Waxwood Pillars:** Towering `3×3` to `5×5` voxel candle trunks rising `10–22` blocks high with asymmetrical melted wax ridges, hanging drip overhangs, climbing green ivy/holly vines, and roaring golden flames crowning their summits.
* **Wax-Taper Groves & Shrine Clearings:** Dense clusters of smaller ground candles encircling flat golden wax pools where travelers can camp safely without spending torches.


* **Gameplay, Survival & Crafting Hooks:**
* **Natural Blizzard Sanctuary:** The immense collective heat and `Light Level 15` canopy of *Candlelit Waxwood Thicket* **suppresses Blizzard Frostbite buildup** and blocks Nighttime Blizzard Ice Legion spawns directly beneath lit waxwood canopies—making it a legendary natural campsite when friends are caught far from home at dusk!
* **Blizzard-Proof Lighting Craftables:** Harvesting `beeswax_pillar_block` yields `Enchanted Beeswax`, used to craft **Stormproof Wax Lanterns** (never dimmed by Frost Wraiths!), **Ever-Burning Hearth Candles** (radiate personal Warmth in a 6-block radius indoors), and wax-sealed waterproof storage crates.
* **Unique Biome Hazard (Creative Twist):** While Ice Walkers shun the heat, mischievous **Snowball Goblins** and rare **Tallow Mimics** (blocky melting-wax ambusher golems disguised beside wax pools) guard the richest golden wax deposits.


* **Ambient Soundscape & Particles:** Cozy crackling fireplace/flame roar echoing from overhead canopies, soft waxy sizzle, rising golden ember sparks and slow drifting warm ash motes mixed with snowflakes.
* **Signature Musical Composition — *"Vigil of the Burning Wax"*:**
* *Vibe:* Warm, hypnotic, slightly eerie fairytale mystery—like standing beside a giant hearth in an ancient enchanted forest at midnight.
* *Instrumentation:* Warm rich viola and cello ostinato, flickering acoustic harp/lute motifs, smoky low brass pads, subtle glowing glass bells, and delicate crackling rhythmic textures woven right into the percussion bed.



---

### BIOME 5: Enchanted Music-Box Glade (`frostbound:music_box_glade`)

* **Fantasy & Role:** A whimsical yet haunting woodland hollow where colossal tarnished brass organ pipes and golden spiked music-box cylinders burst straight out of snowy cliffs alongside dense pines—physically connecting the Overworld's fairy-tale magic to the ancient steampunk clockwork of **Santa’s Workshop Citadel**.
* **Terrain Shaping & Climate Placement:**
* *Climate:* Sheltered forested hollow neighboring *Clockwork Frostwood Gorge*, *Frozen Toybox Valley*, and *Silver Birch Woods*.
* *Topography:* Bowl-shaped acoustic pine glades surrounded by mossy terraced cliff walls (acting like natural amphitheaters), with snow-dusted **concentric mossy cobblestone spiral rings** embedded across the flat forest floor.


* **Custom 16x16 Block, Flora & Prop Palette:**
* `frostbound:brass_organ_pipe` — Ribbed, weathered antique-gold 16x16 metallic pipe blocks (with dark recessed sound-mouth vent blocks near the tops) arranged in soaring stepped vertical organ ranks (`8–18` blocks tall) erupting organically from cliff edges and tree roots.
* `frostbound:music_box_cylinder` — Blocky horizontal golden-brass drum blocks studded with protruding pixel-art metal tuning pins, half-buried in snowy ledges and mossy banks (built strictly from full voxel blocks, stairs, and pin-stud accent blocks).
* `frostbound:crystal_note_chime` — Hanging multicolored translucent crystal prisms (ruby, emerald, sapphire, amber, amethyst; `Light Level 10`) suspended beneath tuned `Note Block`-style carved wooden housings dangling from high pine boughs.
* Dense pine canopy, frosted ferns, mossy cobble spirals, and scattered `Clockwork Scrap` debris.


* **Landmarks, Micro-Structures & Visual Density:**
* **Cliffside Brass Pipe Organs:** Stepped clusters of 5 to 11 massive organ pipes jutting dramatically out of snowy embankments, periodically puffing faint frost mist out of their pipe mouths when they play a resonant chord.
* **Hanging Crystal Chime Arbors:** Overhead pine boughs dripping with multicolored crystal wind chimes that shimmer and release floating pixel musical-note particles whenever a player walks underneath.
* **The Spiral Tuning Amphitheater:** Central mossy stone spiral rings on the snow floor—stepping on the center slab triggers a lush, randomized 6-note harmonized arpeggio across all nearby organ pipes and crystal chimes!


* **Gameplay, Survival & Crafting Hooks:**
* **Interactive Musical Redstone & Base Building:** Players can harvest `brass_organ_pipe` and `crystal_note_chime` blocks to build custom monumental organs, doorbell chimes, and synchronized New Year’s countdown fanfares back at their village or base.
* **Clockwork Lore & Music Disc Hub:** Mining weathered `music_box_cylinder` structures yields `Clockwork Scrap`, gold nuggets, brass ingots, and has the **highest natural loot chance in the Overworld** for discovering rare **Custom Holiday Music Discs** hidden inside hollow cylinder cores.
* **Wildlife & Threats:** Friendly wandering Reindeer attracted to the music; at night, rhythmic ticking attracts solitary **Frost Brutes** or wandering Ice Walkers drawn to the echo.


* **Ambient Soundscape & Particles:** Soft distant wind-blown organ fifths, crystal chime tinkles, gentle mechanical winding clicks, colorful glowing musical notes and gold sparkles drifting upward from the snow.
* **Signature Musical Composition — *"Waltz of the Clockwork Pines"*:**
* *Vibe:* Enchanting, intricate, playful yet wistfully mysterious—evoking a colossal magical music box winding down in the snow.
* *Instrumentation:* Authentic resonant steel-tine **music box** lead, rich warm chamber **pipe organ** accompaniment (lighter and more fairy-tale than the terrifying Cathedral organ), pizzicato violins, ticking brass clockwork percussion, and soaring romantic string counter-melodies.



---

### BIOME 6: Wool & Quilt Patchwork Downs (`frostbound:patchwork_downs`)

* **Fantasy & Role:** A heartwarming, storybook wonderland of rolling snow-dusted hills stitched together like giant handmade winter patchwork quilts, dotted with blocky wool yarn-boulders, towering wooden knitting-needle signposts, woolly flocks, and tiny smoking shepherd cottages. Serves as the ultimate cozy textile, winter-clothing, and base-building biome.
* **Terrain Shaping & Climate Placement:**
* *Climate:* Gentle sunlit pastoral hills transitioning smoothly into *Frosted Pine Valley*, *Gift Tundra*, and *Gingerbread & Hot Cocoa Canyon*.
* *Topography:* Soft, sweeping terraced hillsides cut by cozy winding gravel-and-snow hollow lanes framed with painted multi-colored wooden fences (`red`, `spruce`, `forest green`, `blue`).


* **Custom 16x16 Block, Flora & Prop Palette:**
* `frostbound:quilted_turf_red`, `quilted_turf_green`, `quilted_turf_cream`, `quilted_turf_navy`, `quilted_turf_gold` — Warm knit-wool-and-stitched-patchwork hillside blocks (`16x16` woven yarn texture with visible stitched seam borders) generated via Voronoi/checkerboard patch noise across cliff faces and hillsides, topped cleanly with soft white snow layers so the whole valley looks like a hand-sewn quilt!
* `frostbound:woven_yarn_block` (multiple holiday colors: crimson, teal, cream, mustard-gold, pine-green) — Textured criss-crossed thick yarn-strand blocks used to construct chunky **block-built voxel yarn boulders**.
* `frostbound:button_flower` — Adorable tiny colorful stitched-button wildflowers (`red`, `yellow`, `blue`) poking through frosted clover patches.
* `frostbound:woolen_bunting_banner` — Hanging triangular knit fabric pennant garlands strung overhead between giant knitting-needle posts.


* **STRICT VOXEL GEOMETRY RULE FOR YARN BALLS & NEEDLES:**
* **NO ROUNDED / CIRCULAR 3D MODELS.** Every giant yarn ball (`3×3×3` up to `5×5×5` stepped voxel clusters) **MUST be constructed strictly from full `woven_yarn_block` / vanilla wool blocks and wool carpet layers** (with trailing single-pixel wool-carpet "loose yarn strings" snaking across the snow beside them).
* Giant slanted **Knitting Needles** jutting out of the hilltops (`8–14` blocks tall) MUST be constructed cleanly out of stripped oak/spruce logs, wooden fence posts, and wooden slab/plank tips—strung between each other with colorful pixel-art woolen pennant bunting.


* **Landmarks, Micro-Structures & Visual Density:**
* **Cozy Shepherd Cottages:** Small, ultra-charming alpine timber huts (`7×6×7`) with colorful patchwork wool-block roofs, smoking cobblestone chimneys, glowing warm windows, stacked wool crates, and cozy interiors containing looms, spinning wheels, warm campfires, and chests packed with **Cosmetic Winter Hats, Scarves, Dyed Wool, and Insulated Fur Thread**.
* **Painted Fenced Pastures:** Winding roadside fences enclosing dense herds of extra-fluffy winter sheep (spawning naturally in festive red, white, green, cream, and navy wool coats) alongside occasional **Festive Llamas**.


* **Gameplay, Survival & Crafting Hooks:**
* **Premier Winter-Clothing Supply Hub:** Shearing `woven_yarn_block` boulders or looting shepherd huts yields `Thermal Knit Yarn`—the key material for crafting high-insulation **Fur-Lined Parkas**, **Custom 3D Beanies & Santa Hats**, **Cozy Quilted Beds** (granting a "Well-Rested Warmth" buff upon waking), and insulated wall-tapestries that double indoor heating efficiency.
* **Safe Early-Game Base Paradise:** High daytime visibility, abundant wool/food/wood, and cozy cottage shelters make *Wool & Quilt Patchwork Downs* a top choice for friends establishing their starting New Year's homestead.


* **Ambient Soundscape & Particles:** Gentle sheep bleats, soft flapping woolen bunting in the crisp hillside breeze, cozy distant chimney crackles, and slow drifting fluffy snow-tuft particles.
* **Signature Musical Composition — *"Stitches in the Snow"*:**
* *Vibe:* Whimsical, sunlit, heartwarming, and deeply cozy—like wrapping up in a thick blanket by a window watching snow fall over storybook hills.
* *Instrumentation:* Warm fingerpicked acoustic guitar, playful baroque wooden flute and oboe duet, gentle accordion chords, soft brushed snare/tambourine lilt, and a cheerful bouncing upright-bass line.



---

**[END OF ADD-ON PROMPT — PART 1 OF 2]**
