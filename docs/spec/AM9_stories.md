# The twelve lands: who lived there

The user, 2026-12-23: a biome must not be "just a thing and nothing around it or inside it", but "a whole world, a whole story behind this biome",
denser, with small abandoned places to explore. "Don't limit yourself to some certain size. Don't make it boxy." "You are allowed to have some creativity here."

So every land has people who lived in it, one night on which they left, and things that are still lying where they put them down. Nothing is explained on a
screen: signs, letters, ledgers, laid tables and unfinished work tell it. Each land can be enjoyed alone; whoever visits several finds that they belong together.

## The thread: the wedding that waited

On the day of the winter solstice Marigold, the beekeeper's daughter of the bellflower meadow, was to marry Tobin, first mate of the *Cormorant*. The whole
valley had a part in it. That night the Frost King left the cathedral, the harbour froze between two strokes of the bell, and the ice pulled the fleet down.

| Land | Their part in the wedding | What lies there now |
| --- | --- | --- |
| 1 Sleigh-Bell Woods | the winter post carried the invitations | sacks of answers that never arrived |
| 2 Bellflower Meadow | the feast itself | tables laid under the great flowers, a cake with one slice cut |
| 3 Snowglobe Terraces | the baths, where the guests were to rest | a guest book, booked out for the solstice |
| 4 Candlelit Waxwood | the chandlers poured the wedding candles | one candle for each ship, still burning |
| 5 Music-Box Glade | the toymaker built a music box that plays their waltz | the stage, the chairs in rows, the unfinished box |
| 6 Patchwork Downs | the quilters sewed the wedding quilt | the quilt on its frame, one patch missing |
| 7 Sunken Archives | the registry with their names | the page is open, the line for the date is empty |
| 8 Greenhouse Bog | the apothecary cured the bride's cold in time | a bill marked "paid in honey" |
| 9 Lantern Fjord | the groom's ship; the *Marigold* carries the bride's name | the harbour, with every lamp still lit for them |
| 10 Coral Caverns | the crew came down alive | their camp, and Tobin's letters |
| 11 Cathedral Glade | where they were to be married | the banns on the door, the flowers on the altar |
| 12 Observatory Peaks | the astronomer picked the night for its stars | the entry in which the stars go wrong |

There is no quest and no reward screen. Reading along is its own reward, and in the last chapter (after the Frost King) the letters may arrive after all.

## The lands and their places

Sizes from a whole village down to a mitten on a fence. The aim for a walker: something to look at every few steps, somewhere to go in every minute.

1. **Sleigh-Bell Woods, the winter post.** Post house with stables, sorting room and a stove; bell foundry with its mould pit; woodcutters' yard; charcoal kiln;
   overturned sleighs with their parcels; milestones; hunting blinds; drivers' shrine (stands already).
2. **Bellflower Meadow, the feast.** Long tables, dance floor, bandstand, arch of honour, guests' wagons; the beekeeper's farm with hives; a mill on the frozen
   brook; footbridges; sheepfolds (stand already).
3. **Snowglobe Terraces, the baths.** An inn on the ledges, bathing cabins, tea pavilions, a nursery for bonsai pines, stairs with lamps, a shrine for each spring.
4. **Candlelit Waxwood, the chandlers.** Guild house with vats and moulds, straw skeps, drying lofts, the pilgrims' vigil with names, watchmen's huts, the tallow mimic.
5. **Music-Box Glade, the toymaker's school.** Workshop, stage with rows of chairs, practice huts, a caravan of players, a giant winding key, a tuner's garden.
6. **Patchwork Downs, the quilters.** Hamlets round a green: weaving shed, dye works with coloured vats, market stalls, pens, washing lines, snowmen in scarves.
7. **Sunken Archives, the librarians.** Bindery with its press, the registrar's office, scholars' tents, a cart of rescued books, reading pavilions.
8. **Greenhouse Bog, the apothecary.** House on stilts with a ward, punts and landings, herb racks, peat cutters' camp, mushroom garden, "The Remedy", a shop.
9. **Lantern Fjord, the harbour and the cove.** Under the cliffs a town on stilts: customs house, the tavern "The Drowned Bell", chandlery, sailmaker's loft,
   warehouse with a crane, fish racks, net poles, a slip with a half-built hull, the harbour master's office with a barrier; rowing boats in the ice, sledges
   between the ships. Round the corner the free traders: a cove with a palisade, a gibbet cage used as a lamp, tents of black sail, contraband (star shards for
   the raiders), a hidden cellar, a map. The customs men and the smugglers wrote letters to each other. Most of them are funny.
10. **Coral Caverns, the crew below.** Camps of sailcloth beside the wrecks, hammocks, a table made of a hatch, tally marks, a garden of coral, a stair begun
    toward the light and given up, a diving bell, the skeleton of a whale in clear ice, the captain's cache.
11. **Cathedral Glade, the priory.** Not one hall but a whole abbey the forest has eaten: gatehouse, nave with transepts and chapels, a fallen bell tower, cloister
    round a garth, refectory, scriptorium, sexton's cottage, herb beds, a graveyard with names, a hostel for pilgrims, shrines along the old processional way.
12. **Observatory Peaks, the night watch.** Astronomers' lodge with bunks, stove and charts, lens grinder's workshop, supply crane over the cliff, weather mast,
    meridian stones, a lost camp, telescopes and rings (stand already).

## How it is built

- `tale/world/Settlement`: a town or an abbey has one anchor, found from the seed alone, so that its parts can be built chunk by chunk and still belong together.
- `tale/world/House`: buildings of any ground plan made of overlapping wings, with roofs that run into each other, jetties, chimneys, broken places and rooms
  furnished by purpose. `Clutter`: boats, carts, crates, racks, wells, graves, signposts, tents.
- Signs and letters have their words in the language file (`sign.frostbound.*`, `book.frostbound.*`).
