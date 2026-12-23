# ADD-ON #5: MORE SURPRISES IN THE GIFTS, AND GIFT-SHAPED BUILDINGS (user, 2026-12-23)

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

## What that asks for

- Many more outcomes, good, wacky and bad, until players **almost never get the same thing twice**.
- Use everything the mod has gained since the gifts were written: outpost and Nether loot, citadel relics, party toys, music discs, winter
  gear, the frozen mobs, the lollipops, and whatever AM9 to AM12 add. That is why this one comes last.

- **Giant gifts as structures**, small and medium, that look like wrapped presents standing in the land. You break in, and inside may be a
  valuable block, another gift (and another inside that), or a monster. We are free to invent more.

## Where it stands

`gift/LuckyGifts.java` holds 19 events (6 good, 9 goofy, 4 hostile), picked by weight from a flat list.

## Ideas to weigh when the work starts

- Give each event several variations of its own (what falls, how many, which mob, which little building), so one event is already many.
- Remember what a player unwrapped lately (saved with the player) and make a repeat unlikely, instead of relying on the number of events.
- Giant gifts: wrapping paper, ribbon and bow built from blocks in several colours and sizes, some tilted, some half sunk in the snow, some
  already torn open by somebody. Insides to draw from: a gift in a gift in a gift that ends with one tiny excellent thing; a box full of
  powder snow; a snoring monster you can still sneak past; a tiny furnished room; a jack-in-the-box that throws you out; a mimic that is the
  whole building. The outside should give a small hint, for those who look closely.
- Outcomes that fit the biome the gift lies in, and a few that need two friends standing nearby.
