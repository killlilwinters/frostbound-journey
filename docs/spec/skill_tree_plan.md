# The bigger skill tree

The owner played with friends, liked choosing the next upgrade and asked for a bigger decision tree with more capabilities, without the game getting too easy.
This continues `AM11_plan.md`. What is said there about the tab, the click and the price in levels still holds.

## The shape

Four paths, nine skills each: 36 instead of 16. Every path begins with one skill and parts into two lanes.

```
                 lane one:  A1 --|-- B1 -- C1 -- END
   ROOT --<                      signpost: only one of the two
                 lane two:  A2 --|-- B2 -- C2 -- END
```

- The root and the first skill of both lanes are for everybody. Behind them stands a **signpost**: the first skill learned behind it closes the other lane.
- A skill opens at rank II of the one before it, or at its only rank.
- The old skills keep their names, ranks and effects. They are placed so that nobody's old world holds both lanes of a path: each old last skill lies in one lane.
- The eight ends say who somebody is among the friends: the one who keeps them warm, the hermit in the snow, the guide, the sleigh driver, the toymaker, Santa's helper, the archer, the one who jumps in first.

## The tree

Prices are experience levels. Skills marked with a star are new.

| Path | Place | Skill | What it does | Levels |
|---|---|---|---|---|
| **The Cold** | root | Thick Skin | The cold takes 8% less from you, for each rank | 3, 5, 8, 12, 16 |
| | one | Warm Blood | Fires and hot meals warm you 20% more, for each rank | 5, 9, 14 |
| | | Walking Stove * | After something hot to eat or drink you warm everybody beside you for half a minute | 13 |
| | | Huddle | Every friend, villager or animal beside you keeps 10% of the cold off you, up to four, for your friends too | 19 |
| | end | **Fire Keeper** * | Crouch beside a fire: nobody within ten blocks freezes, and their wounds heal slowly | 26 |
| | two | Long Ember | After a good fire the cold leaves you alone for 20 seconds, for each rank | 5, 9, 14 |
| | | Ice Bather * | Cold water takes no warmth from you, and your breath lasts twice as long | 13 |
| | | Stamp Your Feet * | Every jump warms you a little and shakes off two seconds of any frost | 19 |
| | end | **Snow Fox** * | Crouch in the snow: you lose no warmth, and monsters see you only from close by | 26 |
| **The Trail** | root | Snow Legs | You walk 5% faster on snow and ice, for each rank | 3, 5, 8 |
| | one | Second Wind | Running makes you 20% less hungry, for each rank | 5, 9, 14 |
| | | Keen Ears * | Crouch and hold still for a moment: you hear where the monsters are, and they glow for everybody | 13 |
| | | Storm Eyes | You see twice as far in a blizzard | 19 |
| | end | **Trail Breaker** * | You walk up whole blocks in the snow, and friends near you walk and see in a storm as well as you | 26 |
| | two | Soft Landing | You can fall one block further, for each rank | 5, 9, 14 |
| | | Warm Saddle * | On an animal's back you feel half the cold, and its wounds close while you ride | 13 |
| | | Sleigh Bells * | Ring a bell or blow a goat horn, and your own animals come to you | 19 |
| | end | **Sleigh Driver** * | Your mounts and sleds are a quarter faster and knock monsters out of the way | 26 |
| **Handcraft** | root | Quick Hands | You break snow, ice and ore 15% faster, for each rank | 3, 5, 8 |
| | one | Star Finder | Aurora Star ore gives a second star 10% of the time, for each rank | 5, 9, 14 |
| | | Steady Hand * | Ice, glass and crystals come off whole, without Silk Touch | 13 |
| | | Snow Mason * | Crouch while you place snow or ice, and two more blocks go up on top | 19 |
| | end | **Toymaker** * | Wind a golem up with clockwork scrap: it follows you for five minutes and hits half as hard again. Up to three | 26 |
| | two | Sweet Tooth | Sweets and hot meals fill you 25% more, for each rank | 5, 9, 14 |
| | | Been Good This Year | Half of the nasty surprises in presents turn into nice ones | 13 |
| | | Sweet Bribe * | Throw a monster something sweet: it eats and leaves everybody alone for ten seconds | 19 |
| | end | **Santa's Helper** * | Every present you open holds something more, for you and for each friend beside you | 26 |
| **Courage** | root | Stout Heart | One more heart, for each rank | 3, 5, 8, 12, 16 |
| | one | Snowball Arm | Your snowballs hurt monsters, half a heart for each rank | 5, 9, 14 |
| | | Face Full of Snow * | A monster hit by your snowball sees nobody for three seconds | 13 |
| | | Fire Arrows * | Stand by a fire, and your arrows burn | 19 |
| | end | **Long Shot** * | An arrow that finds its mark from fifteen blocks away does 40% more damage and pins it down for a moment | 26 |
| | two | Icebreaker | You deal 10% more damage to everything made of ice, for each rank | 5, 9, 14 |
| | | Over Here! * | Crouch behind your shield: nothing moves you, and monsters leave your friends and come for you | 13 |
| | | Last Candle | Once a day, a blow that would have killed you or a friend beside you leaves three hearts | 19 |
| | end | **Avalanche** * | Jump down among monsters from three blocks or more: the landing hurts them and not you | 26 |

Nothing needs a new key. The actions are ones a player does anyway: crouch, jump, eat, throw, ring, ride, raise a shield, stand by a fire.
Bosses, wardens, foremen and captains (tag `too_grand_for_tricks`) cannot be bribed, blinded, pinned down or called away from a friend.

## The sums

From `tools/balance/skills.py`, which reads the prices and what every creature leaves from the code. How many creatures a group meets is an estimate, listed in the script.

- One player of four earns about **3750 experience** on the way to the Frost King. Enchanting and mending take about 1600 of it, so about **2150** are left for skills.
- The shortest way to an end costs 79 levels, **2009 experience** from level nothing. The old tree asked 2026 for its last skill, so a strong branch costs what it cost before.
- The whole tree costs 19,568 (the old one 12,780). One player can know 12,620 of it at the very most, because the other half is closed.
- So one player reaches one end and a rank or two elsewhere, or no end and more of everything. Four friends can each be the one who is good at something.
- Whoever saves levels up before spending pays more, as with enchanting: the thirtieth level costs ten times as much as the third.

**Beside vanilla.** Three great enchantments cost about 1050. For twice that an end gives something that no enchantment gives, and almost nothing that one does: the overlaps are
Fire Arrows (Flame, but only beside a fire), Long Shot (+40%, Power V gives +150%) and Steady Hand (Silk Touch for ice and glass only).
**Beside our own armor.** A full winter outfit keeps off 90% of the cold, the Aurora set all of it. The skills of the Cold multiply with what is left and never reach zero except where one crouches or stands at a fire.

## What becomes too easy, and what is done about it

Nothing in the first days changes: Ice Walkers, archers, wraiths, goblins and single pillagers stay as they are, so that somebody alone with iron things and no skill comes through as before.
What changes stands where a group with skills arrives.

| Creature | Before | After | Why |
|---|---|---|---|
| Frost Brute, health | 90 | 100 | Pinning and winding golems up shorten this fight most |
| Frost Brute, time between two boulders | 90 ticks | 70 ticks | Standing far away with Long Shot should not be safe |
| Frost Corsair, health | 30 | 34 | A crew falls to one good Avalanche otherwise |
| Frost Pirate Captain, health | 180, +75 for each further player | 200, +90 | Four players with skills hit harder than four without |
| Rimehorn, health | 110 | 125 | Golems that hit half as hard again meet it in every raid |
| Raid | pillagers as many as the wave says | one more from three players on, where the wave has any | Their horns make the wave move, which is more interesting than more health |
| Fallen Arch-Deacon, for each further player | +190 | +220 | Alone he stays at 420 |
| Frost King, for each further player | +225 | +260 | Alone he stays at 500 |

No creature deals more damage than before.

## Changing one's mind

At the signpost one can **turn back**: the lane behind it is forgotten and opens again, and half of its experience comes back. It takes two clicks, so that it does not happen by accident.
What comes back is counted in experience from level nothing and never in levels, so turning back can never make a profit. The root and the first skills of the lanes cannot be sold.
In the spirit of the game: nobody is stuck with a choice made on the first evening, but going back down the mountain costs something.

## Who decides

The server does. The client only says "I would like this one" or "I turn back here", and the server looks at the price, the skill before and the signpost. What is known is an attachment of the player:
saved, kept on death and in every dimension, sent to its owner only. Ids are kept, so skills of old worlds survive; an old last skill counts as having chosen its lane.

## The screen

- One picture of a winter night with the four paths in it, two beside each other and two below: a path is five skills wide and two lanes high, read from left to right.
- The panel is 378 wide. Where the window is smaller than that, the picture can be dragged and scrolled like the advancements.
- Learned: the golden frame. Can be learned: bright. Not yet: dim. Closed by a choice: darker still and without a line to it.
- A signpost stands between the lanes. While the choice is open, pointing at a skill behind it darkens what it would close, and the tooltip names it. Afterwards the signpost is the way back.
- Icons: things of the game as before; the new skills whose thing does not exist get a small painted picture from `tools/skills/gen_skills.py`.
