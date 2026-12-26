# ADD-ON #4: MONSTER CAMPS AND SCREAMERS (user, 2026-12-23)

**Stashed. Not part of M1 to M8.** Nothing here is started or decided beyond the user's own words.

**AM12 also holds the lighthouse island and the ghost ship: `addon6_lighthouse_island.md`.**

## The brief, word for word

> So while you're working, I want you to add another task to our additions, right? And this one is going to be when you're wandering in Nether
> or under the outposts, or perhaps any other, Place where those ice mobs could be, right? They also, you know what, we should add. We should
> add, camps. Suppose you know these ice creatures are mostly living in outposts, but they could also be in the middle of some biome. Maybe
> multiple camps in one biome, where there would be a couple of monsters, wandering around. So you could kill them, get some. Okay, ish loot
> from their base in their camp. Maybe the loot would be related to the biome they're in, right? It's like the stuff that they were gathering
> along the way, wandering, looking for the veins of, the star or right, and then you would kill them, right? And you would loot their place,
> but. You could also have this kind of like screamer thing where one mob monster, like a ghost, could crawl from underneath the ground and
> scare you away. It would do that behind your back, and then the one of these two sounds will play. Okay, that I'm sending you currently. Make
> the animation of it, going. From under the ground, very nice and very cool, crawling from from under it, and so so yeah, that's going to be
> that the screamers, in those locations that I mentioned, and the the campsites, right, and also do variations of campsites, that you've done
> variations of out outposts.

## What that asks for

**Camps**
- Small camps of the ice creatures out in the biomes, several in one biome. A couple of monsters wander round each.
- Decent, not great, loot in the camp, **matching the biome**: what the band picked up on its way while it looked for Aurora Star ore.
- **Variations**, the way the outposts vary. No two camps should feel stamped.

**Screamers**
- A ghost-like monster crawls out of the ground **behind the player's back** to scare them, and one of the user's two sounds plays.
- Where: the Nether, the labyrinths under the outposts, the camps, and any other place where the ice mobs are at home.
- The climb out of the ground is the showpiece: "very nice and very cool". Give it a real GeckoLib animation, not a slide upwards.

## The sounds

The user's own files, kept in [`addon4_sounds/`](addon4_sounds). The mono pair is the one for the game: Minecraft gives only mono sounds a
place in the world, and this one has to come from behind.

| File | Length | What happens when (measured) |
|---|---|---|
| `ding_boom_mono.ogg` | 5.2 s | three dings at 0.1, 0.5 and 0.9 s, the boom at **1.3 s**, then a long rumble |
| `ding_boom_scream_mono.ogg` | 5.5 s | quicker dings at 0.1, 0.3 and 0.5 s, the boom at **0.7 s**, a shrill violin from about 1.7 to 2.6 s (no voice, whatever the file name says: the user listened) |

**Since 2026-12-26 the scream is a sound of its own** (the user's idea, so that the moment of the face can move without the files being lost). Of four takes the user chose
"The Woman", "the most terrifying". Everything about it is in [`tools/haunt/README.md`](../../tools/haunt/README.md).

## Notes for whoever builds it (Claude's ideas, not decided)

- The dings are the warning and the boom is the arrival: hands break the ground on the dings, the body is out on the boom, the scream belongs to
  the face. So there are two animation timings, one for each sound.
- Rare and unpredictable, or it stops working: a long pause per player, never twice in the same spot, never in the middle of a fight, only on
  ground that can be crawled out of, and only when the player really looks the other way.
- To settle: does it only scare and sink back, or does it fight; what the others in a co-op group see and hear; an option to turn it off.
- It has to be scary, not funny: muted, soulless, no pupils, no cartoon contrast (see the native look rules in `docs/DEV_NOTES.md`).
- Exists already: Frost Wraiths, `OutpostStructure` and `castle/RaiderCastle` (variation by seed), the Frost Legion, the "Aurora Star" ore, loot
  generators. Camps are small, so they can be built by the same code-drawn canvas: silhouette first, never a box to fill.
- Rights, settled (user, 2026-12-26): Claude made both sounds for the user in another chat, out of violin and drum recordings of the VSCO 2 Community Edition. That library is
  CC0 (public domain; license looked up at https://github.com/sgossner/VSCO-2-CE), so they may be published with the mod, and no credit is needed. The README gives one anyway.
