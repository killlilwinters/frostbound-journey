# How to give a land its creatures (0.10.0)

For everybody who works on one of the 17 pairs in [wild_roster.md](wild_roster.md). Read this once from top to bottom. It is everything you need to know about the mod; the rest is in your two lands.

## 1. The wish

The user, in their own words: "fill that biome with biome-specific enemies, monsters, right? Biome-specific animals perhaps, like in a waffle biome, you will have a waffle golem, right? ... they're more like fairy tale
creatures that you'll be able to kill, maybe get some food, maybe something else. Obviously there's not going to be like a lot of them until you beat in the game and save the Santa and lift this curse from the world.
But you will still meet them. And just like raccoons washing their cotton candy away in the nearest river, I want them to have ... not so high of a chance to hit this interesting animation ... What is hard is to come up
with the scenes for them, right? And for the enemies, you wouldn't come up with the scene obviously. But you would come up with some type of new attack for them. There's going to be like insanely interesting and cool ...
But make sure that this all adheres to our story."

Players are four friends in co-op. They are meant to call each other over: "come here, you have to see this."

## 2. The story, as far as your creatures know it

- **The night.** Just before New Year's Eve the **Frost King**, an ancient sovereign of winter, made a pact with the Pillagers. His **Frost Legion** took **Santa's cloud realm**, beat the clockwork Nutcracker Golems and
  shut Santa in a cage of ice in his own workshop citadel. At **eight minutes to twelve** the furnaces of the Works above the clouds went out. Everything below that lives on their warmth stood still for the length of a
  breath and went on a little colder. The Overworld froze over; even the Nether did.
- **Before** (`LegionSpawns.marching` is true): days 1 to 3 are quiet. From the fourth day on the Legion walks about, and so do your monsters. Fairy-tale animals are rare and shy: they are what is left of the good
  winter. Whoever meets one has been lucky.
- **After** (the Frost King has fallen, Santa is free, it is the New Year): your monsters are gone from the open land, and the animals are back everywhere. The framework does both, you need not.
- **Monsters are what the cold has made of something that belonged to this land**: a shepherd, a bell striker, a toy, a guest, a gargoyle. Each has one sentence of a past. They are frozen, hollow and without a soul,
  not funny, not cute, no grin. Ice, rime, breath, empty sockets, slow and then suddenly fast. No blood, no gore.
- **Animals are warm**: they have habits, vanity, bad luck and friends. They never explain themselves. They are comical because they are serious about it.
- What is told is told by finding it (a name in a loot item, a subtitle, an advancement), never by an explanation. Your land's own history is in the documents named in section 10. Do not contradict it. No child has come
  to harm anywhere, and nothing may suggest it.

## 3. What to make for each land

1. **One fairy-tale animal** (`WildAnimal`): body, idle, walk, young, a voice, something it eats, loot, spawn egg, **one scene of several parts** with a beginning, a turn and an end, and an advancement for whoever has
   watched it.
2. **One monster** (`WildMonster`): body, idle, walk, an ordinary blow if it needs one, **one attack that nobody else has**, with an announcement, a way out and an answer, loot with something from its past, spawn egg.
3. Tests for both, and pictures.

Quality before number. A third creature only when the two are finished and it is excellent. New blocks: no. New items: at most two or three per land, only where they mean something (what the monster was, what the animal is
hunted for), and each has a use: food, fuel, an ingredient of something that exists.

**A scene** is a small story: it wants something, does something, something goes wrong or right, it reacts. Movement tells it, seen from ten blocks away, without text. 5 to 15 seconds altogether. Look at the Cane Crane:
stands, gets stuck, tugs three times harder each time, sits down with a plop, looks round whether anybody has seen it.

**An attack** has four things: one *sees and hears it coming* (at least 0.8 s, a pose nobody can mistake, a sound of its own, the place marked with `Blows.ring` or `Blows.line`); there is *a way out* that has to do with
the land; it *does something to where or how one moves*, not only to one's health; and *friends can help*. It works in a team: against four players, and not only against the one who is its target.

## 4. The rule the user has made for all scenes

Seeing a goblin walk through blocks toward a raccoon, they wrote: "the animation has to account for the obstacles ... if the obstacle is holding the mob for too long, it sort of like refuses to play a scene ... it should
have path found. It should have found a path around the tree instead. And once it knows that it's been able to approach the raccoon, only then it plays the animation."

- Walk with `goThen(spot, facing, () -> acts().start(FIRST))`. It fails at once if there is no way, begins the act only on arrival, and gives up after a while (`letItBe()`).
- `perform` returns false, and has changed nothing, when something is missing: no water, no partner, no room above. **Check the room the act needs** (a jump needs air above it, a fall at full length a free line).
- Two that act together: both have to have arrived before either begins. If one is killed or frightened, the other must not go on as if nothing had happened.
- What flies, falls or is thrown is stopped by blocks (`level.clip`). Nobody is pushed, pulled or set down inside a block: test the free space first (`level.noCollision`). Long reach needs a line of sight.
- Pain ends an act. Whatever was changed for it (a block, an item, a passenger, `noGravity`, a player who is held) is given back in **every** case: end of act, death, unloading, logout. Nothing about it may be lost with a
  save. A player is never held longer than 5 seconds, can always get out, and is never moved out of a boat, a bed or another dimension.

## 5. How it is built

Everything of your lands stands in files that belong to you alone. Nobody else touches them, and you touch nothing else.

| Where | What |
|---|---|
| `tools/mobs/wild/<land>.py` | bodies, skins, animations, loot, eggs, items, words, sounds, spawns, tests' names. The docstring of `tools/mobs/wildkit.py` explains every entry |
| `src/main/java/dev/frostbound/wild/<short>/` | `<Short>Life` registers, `<Short>Looks` draws (client only), `<Short>Trials` tests, and a class of its own for each creature and thing |

Read these first, they are short: `wild/Act`, `Acts`, `Performer`, `Errand`, `WildAnimal`, `WildMonster`, `Blows`, `Wild`, `WildTests`. Then the worked example from end to end: `tools/mobs/wild/candy_cane_canyon.py` and
`wild/candycane/`. Good older examples: `cotton/Raccoon.java`, `cotton/RimeWeaver.java`, `entity/client/OrchardRenderers.java`, `tools/mobs/orchard.py`.

- An **act** is one animation and its length in ticks; a test compares the two. Long scenes are several acts, started from each other in `onActEnd`. The server decides, `onAct(level, act, gone)` is called every tick for
  sounds, particles and blows; the client only draws.
- Walking is not an animation: the renderer adds it (`GeoRenderers.Walker` with `Gait.BIPED`, `HEAVY`, `QUADRUPED`, `NONE`, or your own `adjustModelBonesForRender` like the crane's). Bone names matter: `head`, `leg_r`, `leg_l`, `arm_r`, `arm_l`.
- Minecraft 26.4.1, NeoForge 26.4.1.7-beta, Java 25, GeckoLib 5.6. Much has another name than you remember. When in doubt, look how the mod does it, or into the decompiled game (the sources jar is below
  `build/moddev/artifacts` in the main checkout `C:/dev/christmas-minecraft-mod`). `victim.knockback(strength, dx, dz, source, damage)` and `victim.needsSync = true`; `Identifier.fromNamespaceAndPath`; no mixins, no access transformers.
- `registerGoals` and `repertoire` run before your class's own fields have their values. Constants are fine, anything else is null.
- Blocks a monster changes: only for a while, only air, snow or its own land's blocks, never what a player has built, respect `mobGriefing` (snake_case names of game rules in 26.4), and they are put back.
- Loops over blocks: at most a few hundred per try, never every tick, never `getEntitiesOfClass` with a huge box every tick.

## 6. How it looks

The user has refused textures more often than anything else. What they want is what Mojang would paint.

- **Soft, not "8-bit Mario"**: no outlines, no black pixels around things, neighboring tones close together, light from above, wear and grain, no flat areas of one color and no checkerboards. `f.material(ramp, grain, fall)`
  does the groundwork, then small things by hand. Details have low contrast; the eyes may have more.
- **Native**: 16 pixels to a block everywhere, right angles, few boxes but well placed. Proportions as in the game. No smooth human faces, no pupils with whites, no cartoon mouths, no eyelashes. Eyes are one or two dark
  pixels; monsters have empty or faintly glowing ones. Glow is rare and small.
- **Frozen**: monsters are ice creatures, half transparent ice, rime, icicles (points that hang down), not blue-painted zombies. Under one lid lies one kind of ice; do not mix three.
- **Silhouette first**: at twenty blocks one must know which one it is. No two creatures of the mod share one. Look also for what a shape could be mistaken for: nothing suggestive, ever.
- **Joined**: parts touch where they should and never lie in the same plane (`rig.zfights()` finds that, `inflate=±.02` cures it). Legs reach the ground, hands hold what they hold in the middle, nothing hangs in the air beside
  the body. No arm goes through a body in any pose.
- **Colors**: never white, blue and red next to each other in that order or the reverse, on anything. No blue in the cotton candy orchard.
- **Never touched**: existing mobs (above all the goblin), the Porcelain Angel, crystals, baubles, candy cane pickaxe. Your creatures must not resemble them either.
- **Animations**: weight and delay. Anticipation before, overshoot after; ears, tails and cloth follow late; three hops are three different hops. Nothing moves like a robot unless it is one. Holds are allowed: a creature
  that stares for a second is funnier than one that wriggles. Loops close without a jump. `a.wave(...)` of `riglib` makes loops that close; `a.rot`, `a.pos` and `a.scale` take keys.

## 7. How it sounds

Borrow from the game with another pitch (`loan`), or from the mod (`tools/assets/sounds`), and put several together. Every sound has a subtitle in the game's style ("Cane Crane clatters"). New files only if you can make them from
sources that are free (CC0 or better) and you note the source; mono, short. You cannot hear: never claim how something sounds, say "not listened to".

## 8. Numbers

| | Health | Blow | Speed | Remarks |
|---|---|---|---|---|
| Ice Walker | 24 | 2 | .27 | the ordinary soldier of the Legion, weight 200 |
| Snowball Goblin | 12 | 1 | .33 | |
| Rime Weaver | 24 | 3.5 | .29 | a special one, weight 110 |
| **your monster** | 20 to 40 | 2.5 to 5 | .2 to .32 | by night 90 to 130, one at a time: an Ice Walker brings one or two more, so by heads that is about one in eight (by day as well, or below ground: 40 to 60) |
| **your animal** | 4 to 20 | none | .2 to .3 | food like chicken or pork at best |

- The special attack does at most 8 damage to somebody in no armor at normal difficulty, altogether, and does not come again for 7 to 10 seconds. It does not kill at full health, nor by falling: whoever is thrown up gets
  a soft landing. Players on their first evening must be able to run away from it.
- Difficulty counts as in the game. In peaceful nothing happens.
- Loot: what fits, 0 to 2; a rare thing (2.5 to 8 %) with a reason. No aurora star ore, no netherite, no diamonds in heaps. Experience 5 to 12.
- Animals: `urge()` 60 and `rest()` 2400 are good values (about once in three minutes near somebody). Never a scene without a player near.

## 9. Tools, and the computer

It is an old computer (6 cores, 8 GB) that several of you share. **Nobody starts Minecraft.** What you need instead:

- **Moblab** (`tools/moblab`), one program for everybody. If you have the tools `mcp__moblab__*`, use them; otherwise `python tools/moblab/moblab.py <tool> name=value ...` calls the same server, and starts it if it is not
  running. Never stop or restart it, others are using it. **Every call needs `root`, the absolute path of your own checkout with `/`.** `check` finds z-fighting, limbs in the ground, holes in the skin, and compares the
  contrast with the game's; `sheet mob=.. angles=front,three_quarter,side,back`; `film mob=.. animation=.. duration=.. frames=6 columns=6` is a strip of one act; `scene scene=run/x.json frames=8` plays a whole scene with blocks,
  where `walk_to` goes round obstacles and `then` begins only on arrival (example: `tools/mobs/wild/scenes/cane_crane.json`); `pick` tells which box and texel is at a place of a picture. Write the scene of each of
  your creatures into `tools/mobs/wild/scenes/<creature>.json`. Look at every act from the front *and* from the side, and at the whole scene as a strip, before you call it finished: the crane's wings once beat into
  its own body, and only the front view showed it. Look at your picture as the user would: what would they say?
  Glass and ice painted with half-transparent pixels are drawn see-through by themselves (`translucent=false` forbids it); `check` then reminds you that your renderer in the game needs `RenderTypes.entityTranslucent`,
  as in `wild/ornament/OrnamentLooks.java`. No need to write a renderer of your own.
- `tools/mobs/look.py <out.png> <creature> [animation] [second] [yaw,yaw,...]`: a quick look without any server.
- `bash tools/dev/quick_javac.sh`: compiles what has changed, in seconds. `--all` if it reports nonsense.
- `python tools/mobs/wildkit.py <land>` writes your land's files. Python is `"$LOCALAPPDATA/Programs/Python/Python313/python.exe" -X utf8`. Never `python -` (it hangs): write scripts to `run/` (ignored by git).
- Tests: `bash tools/dev/gradlew_locked.sh runGameTestServer -Ptests='frostbound:wild_<short>_*'`. There is one lock for everybody, and your turn may take minutes: do something else meanwhile, and gather several changes
  before you test. Before the first run of your checkout run `wildkit.py --shared` and `tools/assets/gen_assets.py` (it always ends with exit code 1, that is known). Never call `gradlew` directly. Never kill a Java process
  that is not yours.
- Tests run beside each other. Yours use the arena (15 x 8 x 15, `WildTests.floor`) and an environment of their own; both come from the generator. Test at least: the scene from beginning to end behind a wall that has to be
  walked round; that it does not begin when there is no way; that the attack hits whoever stands still, misses whoever does the right thing, and lets go of its victim when the monster dies.

## 10. Your lands

`docs/spec`: the eleven first lands in `part1_orchestration_lore_biomes.md`; `addon_part1_biomes_1-6_music.md` (sleigh bells, tundra, pines, glacier, fjord, meadow, music box ...), `addon_part2_biomes_7-12.md`,
`addon2_part2_biomes.md` and `addon2_part1_heavens_factory.md` (sweet lands, solstice glade, cloud reefs), `AM9_stories.md`, `AM10_stories.md` (who lived there), `AM13b_plan.md` (orchard), `AM9b_plan.md` and
`addon7_cathedral_spark.md` (cathedral, parish), `part3_nether_portal_realm_citadel.md` (Santa's realm). Pictures: `docs/reference_art`, `docs/pictures`. Which blocks and plants there are: `git grep <land>` in
`src/main/java` and `tools/worldgen`, and `src/main/resources/data/frostbound/worldgen/biome/<land>.json`. Use what grows there; walk your scene over it in your mind: is there water, a slope, a tree within 14 blocks in most places?

## 11. How it is written

- United States English everywhere. Short, dry, exact, with a little affection. Comments say what a thing is and why, not what the next line does. No dashes for effect, no exclamation marks, no jokes that wink.
- English texts only; the other languages come at the very end. One supported language is never named in public text; you do not need to mention any.
- Lines up to 220 characters as in the neighboring files, code for all lands in the framework and not copied. If the framework lacks something that others will need too, say so in your report instead of changing it, and
  solve it in your own package for now.

## 12. When you are done

1. `wildkit.py <land>` for both lands, compile, your tests pass, and `frostbound:wild_complete` and `frostbound:wild_alive` pass too.
2. Commit **only your own files**: the two generator files, your packages, and what `wildkit.py <land>` wrote for your creatures (models, animations, textures, items, loot tables, test files, advancement, biome modifier,
   the fragments `tools/assets/*/wild_<land>.json`). **Not** the files all share: `en_us.json`, `sounds.json`, tags in `data/minecraft`, villager distances; they are made again when everything comes together. End the message with
   `Co-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>`. Do not push and do not merge.
3. Report briefly, for the user to read: for each creature who it is, its scene or attack in two sentences, how one gets out, numbers, loot; the absolute path of **one picture per creature** (`run/show/<creature>.png`, body from
   two sides and four moments of the scene or attack side by side); tests and results; what is not verified. Then your branch.
