# AM13b: the cotton candy land

Comes after AM13 (gifts and villagers) and before AM14 (translations), so that every name in it gets translated with the rest.

## The brief, word for word (2026-12-25)

> I want you to add. I want you to add cotton candy trees. They're gonna look like wool. When you break it with your hand or whatever, honestly, you're gonna be able to get this cotton candy block. That you're gonna be able to put in one of the slots in your crafting inventory. You're gonna be able to then craft. Cotton Candy Bite or Cotton Cotton Candy Rip is going to be a good name for it, and you're going to be able to eat it, and it will restore as much hunger as the lollipop, so almost none, right? But it's going to be fun. It's going to be very fun. So you either make a cotton candy biome all by yourself. I think at this point you know the drill, and you do awesome job. With the style of the game, I just love it. I'm I'm on I'm honest with you. Keep up the good work. You're keeping everything Minecraft native, but also very interesting and very innovative. This is what I like to see. So you either build a whole new biome and you append it as a add-on milestone, or you just add cotton, candy trees into, the lollipop land or whatever that biome is. Honestly, the choice is yours. I think either one is going to be amazing.

## Decided

A biome of its own, and a few stray trees of it in the lollipop land (Chocolate River & Lollipop Valley).

**What was asked for, exactly:**
- Cotton candy trees whose crowns look like wool: soft, muted, no outlines.
- The crown breaks by hand, at once like wool or leaves, and drops the **cotton candy block** itself. No tool needed.
- One block in the 2×2 grid of the inventory gives **Cotton Candy Rips**.
- A rip is eaten and restores as much as a small lollipop: half a drumstick. Eaten also when full, like the lollipop, because it is fun.

**Still to design, by the golden rules:**
- Colors: pink, and two or three others (pale blue, lilac, mint). Never white, blue and red in a row, nor pink standing in for red between white and blue.
- How the block behaves: compare with wool, then find the one thing that makes it cotton candy (falls soft like hay; melts in water and leaves the water colored for a moment; rain and snow).
- Trunk: a paper cone or a twisted stick, from what the game already has if possible.
- The land around it: a settlement with a story, things to find, a lead-up, its own music in four versions, creatures, a place in the climate next to the other sweet lands.
- Compare with the Marshmallow Basin (puff trees) and the Spun-Sugar Cloud Reefs of the realm, so that the three do not look like one another.

## The Cotton Candy Orchard (design, 2026-12-25)

**Id** `cotton_candy_orchard`, town **Spindle Hollow**. The seventh land where the heavens spill over, between the lollipop valley and the marshmallow basin.

**The law of the place.** Everywhere else the sugar comes down through the aurora as rivers. Above these hills the air is colder, and what drips down hot turns into threads before it lands.
The threads caught on the paper cones people had stuck into the snow to mark their fields. The next year the cones had grown.

**The picture.** Soft hills in long low steps, like combed wool. The trees stand in rows that follow the steps, as vines do, with lanes for the carts between them: tall pale stems of rolled paper, and on
top of each a crown like a cloud on a stick, one color to a row. Loose floss drifts over the lanes and catches on fences, signposts and the pines at the edge. Colors: pink, lilac, lemon, on mint grass and snow.
**No blue anywhere in this land**, so that no flag can happen by accident.

**The people.** Pickers with ladders and baskets, cone rollers, spinners, one weigher who does not trust any of them. In the middle of the hollow stands **Old Dizzy**, a copper drum as big as a house,
which spins what the trees do not give. On the night the furnaces went out it was still running. It got no more sugar, and there was frost in it. What it spun then had legs.

**Blocks.** Cotton candy in three colors (soft to land on, breaks at once by hand and drops itself, dissolves in water), thin floss as a carpet, floss strands that hang from crowns, the paper stem (two sheets of paper
from one), the **cotton candy cone** (one paper and one candy: it is the sapling, and it looks like what one buys at a fair), and the **sugar spinner**, a small Old Dizzy for the home: sugar in, candy out.

**Food.** One block in the 2×2 grid gives Cotton Candy Rips. Half a drumstick each, eaten at any time, quickly.

**Creatures.**
- The **raccoon**. It picks up any cotton candy left lying about, carries it to the nearest water and washes it. It is gone. The raccoon looks at its paws. It never learns. Whoever hands it a rip straight into
  the paws, more than once, has a friend, and a friend brings things that shine.
- The **rime weaver**: a spider of ice with a spindle for a body. It sits in the crowns after dark and lets itself down on a thread behind whoever walks below. What it spits is spun ice, which holds like a cobweb
  and is gone when the sun gets to it. Empty eyes, no jokes.

**Things to find.** Signs that say "please do not wash", the children's book about the raccoon, the weigher's ledger (the same bale weighs less every evening), picnic blankets, a kite of floss in a tree,
a stall that sells cones, the ladder that is still leaning, and Old Dizzy from the inside.

**Lead-up.** 400 blocks out a thread on a pine. Then fences with floss in them, then a cart that lost its load, then the first row.

**Music.** One theme in four versions, thin and turning: glass, harp, a music box that slows down and is wound up again. The rules of the timetable apply.

**Also:** a few of the trees in the lollipop valley, rips among the things village children like, a cone in some gifts and stockings.

### The raccoon, in the words of the brief (2026-12-25)

> You know how raccoons usually like to wash their food. Make it make a chance if there is a river nearby. The raccoon takes the cotton candy, actually goes up to the river, try to tries to wash it, to find out it disappeared. Like that that would that would be amazing.

So: it picks up candy that lies about, or takes it out of a hand. With water in reach there is a **chance** (about two in three) that it carries it down to the bank, sits up and washes it with both paws. The candy gets smaller
and is gone, the water takes its color for a moment, the raccoon feels about for it in the water, left and right, and then looks at its empty paws. The other times, and with no water near, it simply eats it.

### Settled while building

**Climate.** The warm-and-snowy band of the sweet lands, on its wet side: dry is the marshmallow basin, middling the lollipop valley, wet the orchard (humidity above 0.22).

**Ground.** Long low steps, two blocks high and about ten wide, that follow the `terraces` noise from y 66 to y 98, with a brook along the `gorge` noise. The water has the color of pink lemonade, the grass is mint.
The terrain is worked out in cells eight blocks high, so steps this low cannot come from the density: a feature (`Orchard.steps`) cuts them afterwards.

**Rows.** Trees stand on the contour lines of the same noise, one color to a row, about five blocks apart. Every few rows a cart lane runs between them.

**Trees.** A stem of rolled paper, one block thick, which opens into a plus shape for the last two blocks under the crown, as a paper cone does. The crown is an egg-shaped, lumpy cloud of a single color with strands
hanging from it; three sizes. The sapling grows by the same builder.

**Blocks.** `<color>_cotton_candy`, `<color>_floss`, `<color>_floss_strands`, `<color>_cotton_candy_cone` for pink, lilac and lemon; `paper_stem`, `sugar_spinner`, `spun_ice`. The item tag `frostbound:cotton_candy` also holds the
clouds of the realm, so those give rips too.

**Food.** Four rips to a block, each one half a drumstick, always edible, eaten fast.

**Spindle Hollow.** A town of sixteen lots on a brook: Old Dizzy (a copper drum with the winder on top and the machine room below, where something came out through the wall), the market with a pink and a lemon stall,
the balance, the cone rollers, the picking lodge, barn, bunkhouse, nursery with the mother tree, wash-house, the raccoons' den, the lookout, a snow raccoon with a cone in its paw, parked carts. Raccoons live in the barn,
the den and the wash-house. All candy blocks, signs and books are those of the land; the books are "The Weigher's Ledger", "The Raccoon Who Washed His Food" and "Old Dizzy's log".

**Lots and chunks.** All features of one chunk run before those of the next. So whatever shapes the ground leaves out columns that belong to a lot whose middle lies in another chunk, and the lot shapes them itself before
anything is built on it.

**Nothing hangs in the air.** Signs, lamps, carpets, plates, candles and plants are remembered while a building goes up and are taken away at the end if they have nothing to hold on to. A lamp beside a door brings its own
beam when no eave reaches over it. A sign on a wall needs a whole block behind it, a signpost firm ground below it, and spun ice only grows from something solid. This holds for every town in the mod.

**Music.** "Wind Me a Cloud", in D major with five beats to the bar, so that it keeps turning and never quite comes round. By day glass, harp and music box; in the morning it is being wound up; in the evening it runs down;
at night there is only the spring and a few notes.

**The bank.** The turf beside the brook lies level with the lemonade, so that players can climb out and a raccoon can reach in. Splashes and bubbles have the color of what they come from.

**What a raccoon has in its mouth** (asked for on 2026-12-25: "Can you add a chance of raccoon having something valuable in its mouth, a golden apple, perhaps, huh?"). One in four has found something: a golden apple,
an emerald, amethyst, a gold ingot, a shard, a clock, a spyglass, a name tag, rarely a diamond, and sometimes an empty bottle that it is just as proud of. As with foxes it hangs from the mouth for everybody to see. It has only one mouth: for
cotton candy, out of a hand or off the ground, it lets go of the find, and whoever offered the candy may keep it (advancement "Fair Trade"). Hunting it for the find seldom works, just as with foxes. A friend that brings a present now
carries it in its mouth all the way.

**The rime weaver** looks for a crown close by that leaves room for its legs, and takes a little more thread where the crown is lumpy.

**For operators.** `/frostbound village supper` sends the nearest raccoon to wash a piece of candy.

**Checked.** Tests `cotton_wash`, `cotton_chance` (twenty raccoons, most of them wash), `cotton_supper` (feeding, trading, how often they have something), `cotton_sugar`, `cotton_weaver`, `cotton_tree`, `hollow_town`; the town and the wild rows in the real
game by day, at dusk and at night; trade, spinner, planting and the spider on a real server with a client.
