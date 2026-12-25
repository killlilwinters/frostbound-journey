# AM13: gifts, giant gifts, and livelier villagers

The user's brief is in `addon5_gift_variety.md`. This is how it is built. It is the last of the add-ons, so it may use everything the mod has.

**The measure for gifts:** players almost never get the same thing twice. **The measure for villagers:** it should feel like something the game always had.

## 1. Lucky Gifts

Today: 19 events from a flat list, and the mimic has no body of its own (silverfish stand in for it).

- **Memory.** A player keeps the last 24 events they unwrapped (saved, kept on death). The last 14 do not come again, the ten before them seldom. Friends within 24 blocks remember it too, since they saw it.
  The same for the single treasures, by item.
- **Many events, each with many faces.** Around seventy, and most of them draw a variation of their own (which tune, which house, which animal, what rains).
- **They know where they are:** the land (the heap a camp of the Legion has there), night, a blizzard, a friend standing near.
- Nothing breaks what players built: little buildings and trees only take air, snow and plants, and explosions leave blocks alone.

| Good | Goofy | Nasty |
|---|---|---|
| supplies, gear, experience (as today) | a tune (eight carols on bells, flute, harp) | goblins: thieves, a sled patrol, a snowball line |
| one treasure, drawn from a long list and never one you just had | a rain of something: snowballs, biscuits, sweets, feathers, carrots | a pocket blizzard, a cloud that follows you |
| a blessing: one of the winter effects | a flock: rainbow sheep, party chickens, a choir of cats, rabbits, goats | Gift Mimic |
| a little house: igloo, fishing hut, tent, cocoa stall, snow fort, hearth corner, look-out, sauna | up in the air; three bounces; everybody floats | ice trap, a hole of powder snow, icicles from below |
| a tame animal with a ribbon and a name | shrunk, or grown, for two minutes | one of the Buried, right behind you |
| a hat, a disc, a map to somewhere | a cracker: a paper hat, a toy and a bad joke | a parcel that ticks (it takes no blocks) |
| a feast | a snowman with your face | a frozen postman who still has your parcel |
| something falls from the sky and it is a star | parcels from above | wool moths in the wrapping |
| what the land has to give, a heap of it | the parcel runs away: catch it | too many sweets |
| a decorated tree grows, with gifts beneath | everyone near gets a silly hat | the band from the next camp has heard it |
| a nutcracker to walk with you for a while | swap places with somebody | |
| mending: the elves had your tools overnight | a letter from an elf; a fortune | |
| two of something, for you and the friend beside you | snowball duel for whoever is near | |
| fireworks and the jackpot (gold) | a gift in a gift, and the third one is golden | |

- **Gift Mimic** (`frostbound:gift_mimic`): a present in one of the four wrappings, lid for a mouth, ribbon for a tongue. It sits still like a block until somebody is near. What it ate falls out of it. Muted, scary, not a toy.
- **The runaway parcel** is the same body with legs and no teeth.

## 2. Giant gifts

Structure `frostbound:giant_gift`: presents of 5 to 11 blocks, standing in the snow of most lands, alone or two or three together.

- **Outside:** wrapping of wool, yarn, terracotta or paper stripes in a dozen pairs of colours (never white, blue and red in a row), ribbon of `golden_ribbon_block` or wool on all four sides, a bow on top, a tag that says who it is for.
  Some sunk to one side, some half under the snow, some torn open by somebody with claws.
- **Inside**, drawn by size, and every one gives a small hint outside for those who look closely:
  - *small:* a present in a present in a present; one good block on a cushion; powder snow to the lid; a dog, a cat or a fox in a basket (air holes in the wrapping); a jack-in-the-box; coal, with one diamond in it; moths in the wool.
  - *medium:* a tiny furnished room where somebody spent the winter; a goblins' den; a Brute asleep in front of a chest, whom one can sneak past; a toy train on its loop; a village under glass; a sweet shop's stockroom; four sentries of tin who are not quite empty.
  - *the whole thing is a mimic.*
- About one per 300 blocks, away from towns and camps.

## 3. Villagers

No new screens. Ordinary trades, and behaviour one finds out by watching.

- **Winter Merchant:** Crystal-Cutter's Pickaxe (Silk Touch, level 4, by chance), a Silk Touch book (level 5, by chance), a wrapped Lucky Gift (level 5), and during a blizzard a trade that exists only then.
- **Others:** the cartographer sells the way to the next outpost and to the light at sea; a trader takes picked lollipops, as the farmer takes melons; the wandering trader brings things from far lands.
- **Heroes** get winter presents from the three winter professions, by the game's own Hero of the Village tables.
- **Children** come after a lollipop as cows do after wheat. Give one away and there is a heart, a better name in the village, and later a small thing in return.
- **Carols:** after dark a handful of villagers gathers at the tree and hums a tune, in the voice villagers have.
- **A present thrown to a friend:** on some evenings villagers who think well of somebody throw them something small.
- **Stockings:** hang one near a fire and sleep in the same house. Not every night, but some mornings it is not empty.

## Order of work

1. Memory and engine, tests that count repeats. 2. Gift Mimic. 3. The events, in three batches, each tried in the client. 4. Giant gifts: the outside against each other, then the insides. 5. Trades. 6. Children, carols, presents, stockings. 7. All tests, server with a client, tag.

## Where it stands (2026-12-25, evening)

**Done and tested:** the gift engine with its memory, 60 surprises, Gift Mimic, runaway parcels, little houses. The last full run (99 of 99) was before the giant gifts went in.

**Written, compiles, but not yet tested or seen in the game:** the giant gifts.
- `castle/GiantGift` (15 kinds), `gift/GiantGiftPiece`, `gift/GiantGiftStructure` (spacing 15, separation 7), `worldgen/structure/giant_gift.json` and its set and tag.
- `gift/TinSentry`: empty armor that steps down when somebody touches the barrel it watches.
- The Frost Brute sleeps (`misc.sleep`); creeping gets one past it. Pose seen in the offline preview only.
- Loot `gifts/giant_*`, the tags on the presents, the book "The Winter I Lived in a Box".

**Next, in this order:**
1. All game tests, with the new `gift_giants` and `gift_sleeper`. They were stopped before they had a result.
2. How often they turn up: `bash tools/worldgen/terrain_map.sh gifts1400` (new), and adjust the spacing.
3. Grow a new world (world92) and take pictures in the client.
4. Trades, then children, carols, thrown presents and stockings (section 3).
5. Server with a client, README row, merge, tag `AM13`, push, tidy.
