# AM10: the heavens spill over

Source: `addon2_part1_heavens_factory.md`, `addon2_part2_biomes.md`, pictures in `docs/reference_art/addon2/`. This file says who lives there and how it is built.
The standing wishes apply: composed scenes like the pictures and not scatter, no lone landmark, nothing boxy, soft 16x16 textures, no "expansion" wording in the game.

## The law of spillover

Whatever is made above the clouds drips through the aurora. Where it lands, valleys run sweet. The people below know it and have made a living of it:
the **Sweetwater Company** taps the rivers, pumps, mines, bakes and ships, and the **Alpine Gift Line** carries it all. On the night of the solstice the furnaces
above went out. Below, the pipes stalled, the trains stopped where they stood, and everybody went to look what had happened to the sky.

It joins the wedding that waited (AM9): the presents, the sugar flowers and the golden ribbon were on **train No. 7**. It lies in the snow under the trestle.

| Land | Who lived there | What lies there now |
| --- | --- | --- |
| Chocolate River Valley | ferrymen, coopers and cocoa millers of Sweetwater Landing | the ferry half way over, a mill that still turns, tasting docks with full mugs |
| Glass-Pipe Gorge | the pipefitters of Valve Nine | pump houses with ledgers, an inspector's report that gets shorter every day |
| Marshmallow Basin | Camp Toastwood, a winter camp for children | tents, a flag, a contest of marshmallow sculptures nobody judged |
| Toy-Train Pass | the railwaymen of Halfway Station | the waiting room with luggage, the signal box, train No. 7 |
| Praline Badlands | the diggers of Almond Gulch, a frontier town | saloon, assay office, bank with a hole in the wall, quarry shafts |
| Peppermint Springs | the Geyser Survey | a timetable of eruptions, warning signs with boot marks on them, a chair on a spring |
| Solstice Glade | nobody. People come, leave a letter and go | letters on the ribbon vines, a hermit's hut with two chairs |
| Cloud Reefs | the elf lookouts | crooked gingerbread towers, a telescope pointed down at the world |
| Confectionery Works | Foreman Nougat and the night shift | the shift clock stopped at the same minute as every clock in the valley |

## The sky and the ground

- `frostbound:realm` splits the Overworld in two halves today. A second noise, `frostbound:spill`, cuts a third part out of both: warmth +8, table `SweetLands`.
  Aim: 6 lands of 3 to 5 % each, the glade below 1 %.
- **Rivers lie at sea level.** Where a profile sinks under y 63, vanilla fills the bed with water, level and still. A feature of step 0 then turns the water of a sweet land into its own
  fluid. No fluid ever has to flow at world generation, no surface rule has to hit a line.
- Profiles, along the middle line `frostbound:gorge`:
  chocolate valley: river 12 to 22 wide, 3 to 6 deep, mint terraces of 2 to 3 blocks, pine hills above;
  gorge: chasm, ledge of 4 to 7 on both sides at half height, walls to +35..60;
  basin: billows, wafer steps of 6 to 14 around flats with pools;
  pass: V with walls 20 to 35 below the rail and as much above;
  badlands: flat mesas 25 to 45 with bands, slot canyons, caramel river on the floor;
  springs: a caldera of low terraces with pools, ringed by pine slopes.
- Bands of the badlands come from surface rules by height, bent a little by noise, never a perfect level line.

## Systems

- **Fluids** `liquid_chocolate`, `liquid_caramel`, `berry_syrup`, `peppermint_spring_water`: own `FluidType` each (viscosity, no quick drowning, warmth, fog colour), bucket, dispenser, cauldron.
  Caramel holds monsters fast. Chocolate thaws ice it touches.
- **Pipes** `glass_fluid_pipe` + `copper_pipe_joint`, `copper_pipe_valve`, `copper_pump_joint`, `steam_exhaust_vent`: state `contents` (empty, chocolate, caramel, berry_syrup, rainbow_nectar, steam)
  and six arms. Full cubes as in the pictures, so that a span can be walked on. A bucket or a pump fills the whole connected net, at most 512 blocks, spread over ticks. The core inside is an animated texture;
  faster after the rescue is not possible per state, so `contents` has bright twins (`flow=calm|bright`) that the world state chooses.
- **Trains.** One idea for all of them: the locomotive walks along real rails and remembers its way; its cars stand on that way at fixed distances. So nothing can derail, stall on a chunk border or drift apart.
  `gift_minecart` alone is a chest minecart. `festive_locomotive` couples up to eight carts. A `rail_portal` in each tunnel of the pass sends a train every 2 to 3 minutes while somebody is near, and takes it back.
  The Sky-Rail Express is the same train on the track from the Works to the Citadel.
- **Conveyor** exists (`toy_conveyor`); the Works get a dark iron one with items riding on it.
- **Candy arms**: battleaxe (+35 % against the frozen), pickaxe (ice, crystal, sweets), truffles, skewers, s'mores, cocoa ingots, tonics.
- **World state**: `FrostboundWorldData` after the rescue: beams blaze, pipes run bright, trains throw sparks, sweet lands have calm nights.

## The Works

On a `Canvas` like the Citadel, seen first as an outline from afar: chimneys of different heights, a clock tower, two great wheels, gables, the candy gate, the spillway into its copper basin on a cloud of its own.
Order of play: bridge, river hall, boiler room (3 valves), conveyor floor (foreman goblin, brass wrench), ovens (safe), tempering wing (Glacial Foreman, golden key), treasury, roof with the lever, train to the Citadel.
Rooms follow the building and not the other way round: halls of different height, stairs between them, catwalks that see into the next room.

## Order of work

1. Fluids, pipes, blocks, items, textures. 2. The third part of the world and its seven lands, one after the other, each compared with its picture. 3. Trains. 4. Cloud Reefs. 5. The Works. 6. Towns and stories
(as each land is built, not afterwards). 7. Music: eight lands, the two states of the Works, one record. 8. Checklist G, pictures, tag.
