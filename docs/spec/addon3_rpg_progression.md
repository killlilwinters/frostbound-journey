# ADD-ON #3: RPG CHARACTER UPGRADES (user, 2026-12-22)

**Stashed. Not part of M1 to M8.** Nothing here is started or decided beyond the user's own words.

## The brief, word for word

> You know what? I've been thinking about a new mechanic. I want an RPG mechanic. So treat this just like any other prompt you treated
> previously. Add this to your to-do list, but do not mind it right now. I want something like RPG because, right? I guess the freezing
> mechanic will be severe at first, but players that will grind through and. Get experience, right? Would be able to upgrade their character
> for it. So the XP that you are grinding in Minecraft is not only going to be useful for brewing stuff. It's also going to be use useful if
> you just press E, and you can go in survival. You would go to the RPG like upgrade tab to upgrade your characters and make it withstand
> winter better. I don't know. Perhaps some more things you may come up with. At this point, you know this mod better than I do. So, yeah,
> that that that would be pretty great. So this would feel native because it will be using the native XP that you get from the mobs in from
> Minecraft in general. Also make it so that the ore, the star ore, when you mine it, you get experience as well, like from coal, but a bit
> more, of course. So yeah, there's that. I think it's great. So it's gonna feel native and it's gonna be very innovative as well. So append
> that to your list.

## What that asks for

- The cold is harsh at the start. Players who earn experience grow into it.
- Upgrades are paid with **vanilla XP**, no second currency.
- They live in a tab of the **survival inventory** (press E), so it feels native.
- The main line makes the character withstand winter better. More lines are welcome; Claude proposes them.
- **Aurora Star ore gives XP when mined**, like coal but a bit more (both variants, not with Silk Touch).

## Notes for whoever builds it (Claude's ideas, not decided)

- Hooks that exist already: warmth loss and insulation (`survival/WarmthManager`), blizzard exposure, Flash Freeze length, snowshoes,
  sleds, mounts, hot drinks. An upgrade can bend one of these numbers instead of adding a new system.
- Coal drops 0 to 2 XP and diamond 3 to 7, so 1 to 4 fits "a bit more than coal".
- Things to settle: what happens to upgrades on death (vanilla XP is lost), co-op fairness, whether early cold gets harsher than it is now,
  and prices against enchanting, which spends the same levels.
- Must work in multiplayer: the server decides, the client only shows the tab.
- The tab must look like vanilla's own inventory: same grey panel, same slots, muted icons.
