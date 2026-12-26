# AM12: camps, the Buried, and the lighthouse island

Sources: `addon4_camps_and_screamers.md` (user's words and sounds), `addon6_lighthouse_island.md` (user's words, enhanced text), picture `docs/reference_art/addon/13_aurora_lighthouse_island.jpg`.

One story holds the three together. The Legion looks for Aurora Star. Bands of it camp all over the country and take along whatever the land has to give. What they buried on the way does not lie still.
And far out at sea stands the one lamp that has a whole block of star in it: a captain came for it two winters ago, and his ship never left.

## 1. Camps

Structure `frostbound:legion_camp`, a grid of its own (about one camp per 250 blocks where the ground allows it, so several in a biome), away from villages, outposts, towns, the cathedral and the first 200 blocks round spawn.
Every part of a camp stands on its own piece of ground, so a camp follows the land and is never a flattened square.

| Kind | What the band is doing | Who |
|---|---|---|
| March | resting: ridge tents around the fire, banner, racks | walkers, archer, pillager |
| Dig | looking for the vein: a pit with a hoist, spoil heaps, a tent for the tools | walkers, brute |
| Caravan | on the way home with the takings: sleds in a half circle | walkers, goblins |
| Hunters | lean-tos, hides on frames, meat over the fire, an animal in a cage | archers, walker |
| Warlord | one great round tent, stakes, trophies | brute, pillager, walkers |
| Lookout | a tower on three legs with a brazier | archers, pillager |
| Hollow | no tents: domes of snow and ice, no fire, bones | undead icemen and archers |
| Below | the same in the frozen Nether, of blackstone and basalt | ice piglins |

- Number, size, place and turn of everything is drawn from the seed. Weapons, cages, trophies, wood and hides vary.
- **The haul:** a heap of the blocks of the land they are in (candy, gears, ornaments, books, reef, wax ...) with a crate or two beside it. Loot table by biome: things of the land, a little food, now and then a raw star. Good, not great.
- Whoever is caged can be let out.
- The monsters wander around the camp and go home again. They stay after the liberation, like garrisons do.

## 2. The Buried

`frostbound:buried_one`. It comes up **behind** a player's back, to one of the user's two sounds, and goes down again.

- **Model:** gaunt, long arms, rags, hair of frost before the face, black hollows for eyes, a mouth that opens too far. Muted, see-through below the waist. Reference for the movement: the game's own Warden digging itself out.
- **Two timings.** `ding_boom`: one hand on the first ding (0.1 s), the other on the second (0.5), the crown of the head on the third (0.9), out to the waist on the boom (1.3), then it stands and sways through the rumble. `ding_boom_scream`:
  hands and head on 0.1, 0.3, 0.5, out on 0.7, the scream with the face from 1.7 to 2.6. Then it is dragged down again.
- **It scares.** Whoever is within reach when it is out loses some warmth and is slow for a moment; no hearts. One blow sends it back, with a little experience for the nerve.
- **When:** in the labyrinths under the outposts, the camps, the frozen Nether, the crypt, the island: wherever the ice people are at home. Only when the player looks the other way, stands on ground that can be crawled out of, and is not fighting. A long pause per
  player, never twice in the same place. Others nearby see and hear it too.
- **Config:** on or off, and how long the pause is.

## 3. The island and the ship

Structure `frostbound:aurora_lighthouse`: rare (1400 to 2200 blocks apart), deep frozen sea, nowhere near a coast.

- **Island:** craggy deepslate stack, crag behind, terraces, firs, pier, stairs with lamps, floes and an iceberg or two. Sheds and boats, a graveyard of the crews that tried.
- **Tower:** red brick and pale stone, storeroom, kitchen, bunk room, chart room, lamp room; firing slits; gallery. The keeper's log says what happened.
- **Lamp:** an `aurora_star_block` on a pedestal. While the captain lives a ward keeps it. The beams can be seen from very far, also beyond the loaded land. Taking the block puts the light out for good; a new block on the pedestal lights it again.
- **Ship:** three decks of glowing pale timber, see-through sails, cabin and hold with loot, gangplank to the pier.
- **Crew:** corsairs with cutlass or crossbow, the captain in the lamp room (sweep, fog dash, whistle at half health, ice along the floor). The user wants to think about a monster of their own for the ship: leave room for it.
- **Prizes:** the block, Glacial Cutlass, the captain's tricorn, sea loot. A chart in the harbor towns and the fjord's lighthouses can lead there.
- **Sound:** fog horn from afar, timbers, bells; the raid music of the outposts.
- It stays guarded after the liberation.

## Order of work

1. Camps, seen in five biomes. 2. The Buried, seen from behind and from the front. 3. Island and tower against the picture. 4. Ship. 5. Crew and captain. 6. Lamp from afar, charts, sounds. 7. Tests, server with a client, tag.

## Open, for the user

- Where the two sounds come from. Settled on 2026-12-26: made by Claude for the user from CC0 recordings, see `addon4_camps_and_screamers.md`.
- Their own idea for a monster on the ship.
