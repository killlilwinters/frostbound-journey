# ADD-ON #5: MORE SURPRISES IN THE GIFTS, GIFT-SHAPED BUILDINGS, AND LIVELIER VILLAGERS (user, 2026-12-23)

**Stashed. Not part of M1 to M8.** Workflow name: **AM13**.

## The brief, word for word

> Also, one more idea I want to throw in there. I saw the code for gifts. Once you just added them into the game, and I saw that there were
> some variations of the good, the wacky, and the bad stuff that could fall out of there, right? And there wasn't too much. So perhaps now
> that we added more items. And since, we're—I wouldn't say we're finishing up. We're very far from it. But perhaps append the new, add-on
> milestone that would expand the gifts. What could happen from it? So players almost never receive the same thing, right?

And a little later:

> You know what should also be in that AM thirteen add-on the bit the gifts structures. So those will be relatively small and medium
> structures that are gifts that look like gifts. If you break in inside of them, you may receive a block. You may receive a gift inside of a
> gift. There may be a monster inside of it. Just stuff like that. Be creative with that. Roll with that, right? But that's only for AM
> thirteen.

And on the villagers:

> Also in the add-on milestone for new gifts ideas add some cool trades and mechanics to villagers - not too over the top, cause we want it to
> feel native to the game

## What that asks for

- Many more outcomes, good, wacky and bad, until players **almost never get the same thing twice**.
- Use everything the mod has gained since the gifts were written: outpost and Nether loot, citadel relics, party toys, music discs, winter
  gear, the frozen mobs, the lollipops, and whatever AM9 to AM12 add. That is why this one comes last.

- **Giant gifts as structures**, small and medium, that look like wrapped presents standing in the land. You break in, and inside may be a
  valuable block, another gift (and another inside that), or a monster. We are free to invent more.

- **Villagers:** a few good new trades and mechanics. The measure is restraint: it should feel like something the game always had. No new
  screens, no quest log; the ordinary trade window, ordinary professions and levels, and behaviour one discovers by watching.

## Where it stands

`gift/LuckyGifts.java` holds 19 events (6 good, 9 goofy, 4 hostile), picked by weight from a flat list.

Villagers already have three winter professions with trades of their own (`village/WinterVillagers.java`, `data/frostbound/villager_trade/`): the
winter merchant, the pyrotechnician and the fair croupier, who also tells rumours. Workshop elves and Santa trade in the realm, and prices
fall once the Frost King is beaten.

## Ideas to weigh when the work starts

- Give each event several variations of its own (what falls, how many, which mob, which little building), so one event is already many.
- Remember what a player unwrapped lately (saved with the player) and make a repeat unlikely, instead of relying on the number of events.
- Giant gifts: wrapping paper, ribbon and bow built from blocks in several colours and sizes, some tilted, some half sunk in the snow, some
  already torn open by somebody. Insides to draw from: a gift in a gift in a gift that ends with one tiny excellent thing; a box full of
  powder snow; a snoring monster you can still sneak past; a tiny furnished room; a jack-in-the-box that throws you out; a mimic that is the
  whole building. The outside should give a small hint, for those who look closely.
- Villagers, small and native: masters sell a rolled Lucky Gift, and the tier follows the village's reputation of the buyer; a trader takes
  picked lollipops, as the farmer takes melons; the cartographer sells a map to the next outpost; villagers hand each other presents on
  New Year's Eve and throw a small one to a player they like, as they throw bread; children run after a player who holds a lollipop and give
  a trinket for it; carol singers gather at the tree after dark; a trade that only exists while a blizzard lasts. Check first what
  `village/` already does, so that nothing is built twice.
- Outcomes that fit the biome the gift lies in, and a few that need two friends standing nearby.

## Added 2026-12-23: a villager who sells silk touch

The user: the solstice crystals "should only be broken with a pickaxe with a silk touch. And I guess that pickaxe could be sold by a villager […]
Or the silk touch enchantment book will be sold by some villager. Right, with some chance." And later: "You can do the soft touch villagers stuff in
the last milestone add-on when you're going to be working on gifts and villagers."

- The crystal rule itself is already in the game (`tale/CrystalCutting.java`, loot `silk:` for the four `*_solstice_crystal_block`s).
- For AM13: Winter Merchant, level 4, by chance (3 of 6 offers are drawn): "Crystal-Cutter's Pickaxe", an iron pickaxe with Silk Touch and Unbreaking II,
  about 22 emeralds and 4 ice solstice shards, 2 uses. Level 5, by chance: a Silk Touch book for about 30 emeralds and a book, 2 uses. Both through
  `given_item_modifier` / `minecraft:set_enchantments` in `tools/villagers/gen_villager_assets.py`.
