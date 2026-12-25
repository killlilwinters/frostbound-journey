# AM10b: living villages, the archery range and the raids of the Ice Legion

Source: `addon8_living_villages_raids.md`, pictures in `docs/reference_art/addon8/`. This file says how it is built. The corrections to the pictures count more than the pictures: nobody stands in the tower,
villagers never fight, shoot or rebuild, no revolver.

## Who lives where

| Place | Dressed as | Golem | Something to do |
| --- | --- | --- | --- |
| Festive villages | vanilla's snow clothes, by data map for our winter lands | the nutcracker that exists already | the fair, as it is |
| Almond Gulch | villager type `frostbound:canyon`: wide hat, winter vest, scarf | an iron golem in hat, duster coat and belt | the archery range |
| Every other town of the sweet lands | nobody. They stay as their stories have them | none | |

- Clothes by NeoForge's data map `villager_types`, so whoever is born, cured or placed in the canyon wears the hat. They stay plain villagers with vanilla jobs. The hat belongs to the type and gives way to a job's own hat.
- Work: the jobs follow from the workstations in the houses (livery: leatherworker, printer: librarian, dentist: cleric, range: fletcher, saloon kitchen: butcher, depot: cartographer). The store sells what the canyon
  gives, on the market of the square and over the counter.
- Trades are vanilla's plus a few of the land's own, by the predicate on the type: pralines, almonds, chocolate bricks, saddles, lead ropes, a horse's armour, arrows. Never a complete second economy.

## Almond Gulch comes home

Story: they followed Big Dolores up the cliff for eleven days and came back without her, in time for Christmas. Nobody has given up on her; there is a light in the bank's yard every night. To change: signs `gulch.people` and
`gulch.leaving`, the last page of the Gazette, `posse_lunch`. The hole in the bank, the bricks, the trail and the vault stay.

- The layout stays. On top of it: wreaths with red ribbons, garlands over the street, lanterns lit, a snowman with a hat.
- **Saloon:** open to the roof, a gallery on two sides with the rooms behind it, chandelier, hearth with stockings, bar with bottles and brewing stand, tree in the corner with presents (and the angel's chance).
- **Square:** a well with a garland where the pedestal of Dolores was moved aside, two stalls, a spruce tree with presents.
- **Livery:** open stalls and a corral against the cliff, five or six horses, the llama is still deputy. Horses at the rails of the street.
- **Lookout:** wood and cobble on the shoulder of the arch or above the gate, a ladder, a bell for whoever sees them coming. Empty.

## The range

Along the cliff behind the town, or beyond the gate where the canyon is widest. A counter with a bell, the rules on a board, a slate with the best score.

- Three rounds. Bells: targets stand. Rails: targets ride along the ledges. Coyotes: targets show themselves for two seconds one after the other, near and far, up on the cliff and down by the river.
- Targets are blocks at drawn places, so that everybody sees the same and nothing drifts. A hit counts by ring, like vanilla's target; ice monsters painted on them.
- Bow and crossbow both count. Hard, but fair: the last round allows two misses. A stranger's arrow does not count for somebody else's round.
- Prizes: candy cane arrows for a good round, the **Gulch Longbow** once for the whole course, arrows and emeralds after that. Candy cane arrows also go into the chests of the reef towers (`reef_tower`).

## The raid

- **When:** a stormy night, Santa still captive, a player within a village that is lived in (villagers with beds), who has spent at least one day and night's worth of time there. One night in five of those, never two within
  five days. A switch and the chance in the config.
- **How it begins:** a horn far off, then nothing for a while. Then lights in the snow. They gather 70 to 100 blocks away, on the side where the ground lets them come, and march. Whoever stands in the lookout sees them first.
- **Who:** three waves, four or five with more players: walkers and archers in front, a frost pillager with the horn, the **Rimehorn** in the second and the last, the **lobber** from the second on.
  - *Rimehorn* (the brief's Frost Siege Beast): a head taller than the ravager, shaggy ice, horns like a ram's. It charges, roars, and is stunned when it runs into a wall. It breaks leaves, crops and snow, no walls.
  - *Lobber*: shoots a lump of ice in a high arc. It breaks the one block it hits, if that is wood, a fence, a pane or a lantern (tag `raid_fragile`), and only where mobs may grief.
- **The village:** the bell rings, everybody runs home. Golems go to meet them and mostly fall. A boss bar counts like vanilla's.
- **After:** won: Hero of the Village, a chest of the Legion's baggage where the last of them fell, bells. Lost: they stay until dawn, then the storm takes them. Nothing is repaired.
- It ends for good in `LIBERATED_NEW_YEAR`.

## Order of work

1. Clothes, data maps, the two golems. 2. Almond Gulch, part by part, each against its picture. 3. The range. 4. The beast, the lobber, the raid. 5. Tests with several players, pictures by day and in a storm, tag.

## Where the work stands (2026-12-25)

Finished: all five steps, with game tests, seen in the real client by day, at dusk and in a storm, and played once with a dedicated server and a client of its own.

- **Places outside the town** (`GulchOutskirts`): ranch, lookout and range are looked for on a height map around both gates and written into the site's notes behind the ordinary spots, together with the rail for the riding figures and the
  posts of the targets. `GulchGrounds` builds them and everything new inside the town (square, stalls, people, horses, wreaths, lights).
- **The range** (package `dev.frostbound.range`): the bell surveys the figures it can see within 64 blocks when a round begins, so a figure hidden by a rock never counts. Ten bells in 45 seconds (8 wins), ten on the rails (6), twelve
  coyotes for two seconds each (10). Only arrows of whoever rang count. Walking more than nine blocks away ends the round.
- **Tests:** `gulch_houses` builds every lot on level ground and looks for floating blocks, empty chests, missing people and horses; `archery_range` shoots a round; `candy_cane_arrow`; the canyon clothes and trades are in `winter_villagers`.
- **The story of the return** stands in `AM10_stories.md`, section 5.
- **The raid** (package `dev.frostbound.raid`): `LegionRaids` notes who lives where and casts the dice once per stormy night, `WarRoute` looks for a way over the ground from 34 to 104 blocks away, `Warband` is one march (saved with the
  world). The village is the bell with the most villagers round it, because a lookout has a bell too. `MarchGoal` walks along the route as long as there is nobody to fight. While it lasts the storm opens up from 32 to 96 blocks for the
  players concerned (`UNDER_RAID`), and ordinary storm creatures stay away. Soldiers who sleep through the end in some far chunk vanish when that chunk wakes up.
- **To try it:** stand in a village at night and use `/frostbound raid start`, then `hurry` (no waiting), `info`, `stop`. Such a raid needs neither storm nor night.
- **In the config** (`blizzard`): `villageRaids`, `villageRaidChance` 0.2, `villageRaidStayDays` 1.0, `villageRaidGapDays` 5.
- **Tests:** `village_raid` plays a whole night with four villagers and three waves, `raid_newcomers` checks what a lump of ice may break and what the Rimehorn does.
