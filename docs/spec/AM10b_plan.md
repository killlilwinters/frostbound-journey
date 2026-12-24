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

Done: step 1. Begun: step 2. The wreath (`evergreen_wreath`) and the two stockings exist with recipes; no builder places them yet, and nothing of the town itself has changed.

**Next: a place for the ranch and the range.** `AlmondGulch.outskirts` looks at the ground outside both gates and writes the middle of the ranch and the firing line of the range into the site's notes (`RANCH`, `RANGE`; 0,0 = none).
As it is now it asks for too much: of the eight towns looked at, two get a ranch and seven a range. The ranch needs 23 by 23 blocks that differ by five at most, and the canyon floor is long and narrow. To do: build the ranch as a strip
along the road, about 30 long and 12 deep, stable and corral side by side, and cut it into the slope where necessary. The heights still have to be looked at before that is settled: a print of them through standard output never reached the
log of `terrain_map.sh`; it shows lines with `[Map]` only.

**Decided for the town, not built yet:**

- *Square* (0, 9): half 8 instead of 5. Cobble well with garland, roof and the village bell in the middle, spruce tree with presents (one in three an angel), two stalls, a snowman in a hat, Dolores' pedestal moved aside with its sign.
- *Saloon:* open to the roof; gallery over the bar and along the back wall, reaching the door to the outer balcony; chimney breast of brick on the right with two fires, garland and four stockings; brewing stand and bottles at the bar;
  tables with benches and candles; rug in red, yellow and brown; tree with presents in the front right corner; the piano stays, under the gallery.
- *Ranch:* long stable with open stalls and a gabled barn in the middle, corral, five or six horses, hay, cauldrons, wreaths, string lights. The livery and the llama stay in town.
- *Lookout:* wood on cobble, ladder, roof, bell, lantern, a fire and blankets. Nobody in it.
- *People:* about twelve villagers and two or three children of the type `canyon`, no profession given; one golem in the duster coat on the square; at least as many beds as villagers.
- *Street:* wreaths on the fronts, garlands and lights across, lanterns lit, horses at the rails.
- *Range:* posts for targets are set by several lots; the bell sorts out those it cannot see from the counter when a round begins.

**The story of the return** (it has to agree with `works_board`, where Mrs. Bell counts them all in): after eleven days of climbing they found Dolores at home in a house on a cloud, where the roll is called at eight minutes to twelve. Mrs.
Bell's train took them back. Christmas had waited and is now held every day. A light burns in the bank's yard every night, in case she looks down. Santa has not been, and somebody ought to go and look. To change: `gulch.people` ("214 and
one llama", most of them at the range), `gulch.leaving` ("We did. Eleven days. The baths are better here."), `gulch.deputy`, `gulch.gazette_late`, `gulch.wanted`, `gulch.depot` ("Trains: ONE. It was on time."), `gulch.depot_delay` ("ask Mrs.
Bell"), a new `gulch.light`, and the last page of the Gazette (page count in `LoreBooks.java`).
