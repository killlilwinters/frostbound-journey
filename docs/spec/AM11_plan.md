# AM11: Winter Skills

The user's brief is in `addon3_rpg_progression.md`. This is how it is built.

## The idea

Press **E**: above the survival inventory stand two tabs, the way they stand above the creative inventory. The second one is **Winter Skills**.
It is a window like the advancements', four rows of four skills, joined by lines. A click learns the next rank and costs **experience levels**,
like enchanting and the anvil do. No second currency, no points, nothing to carry around.

What Mojang would do, and what we do: creative tabs, advancement frames and lines, items as icons, the enchanting table's words for the price,
the experience bar at the bottom. No new widgets.

## The four rows

| Row | 1st | 2nd | 3rd | Last |
|---|---|---|---|---|
| **Cold** | Thick Skin (5): the cold takes 8% less each | Warm Blood (3): fires and hot meals warm 20% more each | Long Ember (3): after a fire the cold leaves you alone for 20 s each | Huddle: every friend, villager or animal beside you keeps 10% off (up to 40%), for your friends too |
| **Trail** | Snow Legs (3): 5% faster on snow and ice each | Soft Landing (3): one block further to fall each | Second Wind (3): running makes 20% less hungry each | Storm Eyes: see twice as far in a blizzard |
| **Craft** | Quick Hands (3): snow, ice and ore break 15% faster each | Star Finder (3): 10% chance of a second Aurora Star each | Sweet Tooth (3): hot meals and sweets fill 25% more each | Been Good This Year: half of the nasty surprises in presents turn out nice |
| **Courage** | Stout Heart (5): one more heart each | Snowball Arm (3): snowballs hurt monsters, half a heart each | Icebreaker (3): 10% more damage to whatever is made of ice each | Last Candle: once a day a deadly blow leaves you three hearts |

- A skill opens at **rank II** of the one before it (the last one at rank II of the third).
- Prices in levels: first 3, 5, 8 (12, 16); second 5, 9, 14; third 8, 13, 19; last 30.
- Skills outlive death (experience does not, so there is a reason to spend it in time).
- Nobody becomes immune: the skills multiply with clothes, fires and drinks. Only the Aurora set is blizzard-proof, as before.
- Creative: free. Spectators: nothing.

## Other parts of the brief

- **Aurora Star ore gives experience**: 1 to 4 (coal 0 to 2, diamond 3 to 7), both kinds of ore, never with Silk Touch.
- The cold stays as harsh at the start as the first spec made it.

## How it is built

- `dev.frostbound.skill`: `WinterSkill` (enum: rows, ranks, prices), `Skills` (what a player knows: attachment, saved, kept on death, synced to
  its owner only), `SkillEffects` (every hook), `LearnSkillPayload` (client asks, server decides), `SkillTests`; `client/SkillScreen`, `client/InventoryTabs`.
- Config (server): `skills.enabled`, `skills.priceMultiplier`.
- Operators: `/frostbound skills all | forget | info`.
- Advancements: the first skill; the end of a row; saved by the last candle.

## Status

Begun 2026-12-25. Paused the same day, not merged or tagged yet (branch `wip/am11`).

**Done:** all sixteen skills with their effects, the two tabs, the window (`tools/skills/gen_skills.py` paints it), prices, config, commands,
three advancements, experience from Aurora Star ore. Four new game tests (`SkillTests`, `hardened` in `SurvivalTests`); all 87 tests passed
twice. Seen in the real client: tabs, learning by click, tooltips, locked skills, extra hearts.

**Changed after those test runs, compiled only:** the window darkens the world like the inventory (it blurred it), and the numeral of a
finished skill is green (gold on gold could not be read).

**Still to do:**
- Look at those two changes, at the last candle burning, and at a blizzard with and without Storm Eyes (AutoShot scene below).
- A dedicated server with a real client: learning over the network, and Huddle with two players if possible.
- Run all tests again, merge into `main`, tag `AM11`.

Scene for it: on a fresh copy of `run/qa/world83` (an old save has Ice Walkers left from the last storm, which kill the player):
survival, `frostbound skills all`, `damage @p 100 minecraft:generic`, then `inventory`, `press Winter Skills`, `focus Last Candle`.
