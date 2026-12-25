# AM9b: the last lock

Source: `addon7_cathedral_spark.md`, pictures in `docs/reference_art/addon7/`. This file says how it fits what is there, and how it is built.

## What happened (the new lore)

- The **Solstice Spark** is the light that opens the way between the house above the clouds and the world, one night a year. The house lends it to the abbey for the longest night; that is why
  every door in the valley stands open then.
- **Arch-Deacon Corvin** kept it for forty years. He came to think that a light which is given to everybody must run out one day. He wanted to keep it.
- On the solstice the king from the far north sat in the last row and did not find himself in the windows (tablet "solstice", already in the game). The Arch-Deacon offered him the Spark
  for a promise: *nobody shall leave my church again, and no candle in it shall burn down.* The king kept that promise in his own way.
- With the Spark he tore the way open, took the house above, and let his Legion down through it into the valley. Behind him he had the Spark locked up under the rose window, with a chain in each spire, so that
  nobody can follow. The first breath of the open door froze everything around the church: trees, cattle, the village, the guests on the road.
- So that is what the raiders want with the stars: not to build a gate, but that nobody else can. The lights on the way to the sky are two: the frame of stars, and the Spark that lights it.
- To rewrite: books `clouds`, `solstice`, `pact`, `ledger`/`stars` (one sentence each), signs `abbey.*`, new books: the Arch-Deacon's own (three volumes: nave, south tower, north tower), the sexton's diary, the last page in the
  frozen village. Santa and the elves mention the Spark. Advancements between "Follow the Star" and "Above the Weather".

## One cathedral in the world

- `Abbey.ABBEY_SITE` has a grid of 512 today. New: one site per world, chosen from the seed: all cells between 1500 and 3000 blocks from the origin, in a shuffled order, the first that fits; then 3000 to 6000, and so on outwards.
  Found once in the background at server start, then kept in `CathedralData` (site, front, village, both chains, boss, spark), so a later change of the rules never moves it in an old world.
- Its features leave the glade's own list and go to all Overworld biomes by a biome modifier. Each of them asks for the distance first and is done at once elsewhere. So nothing is cut off where the biome ends.
- The glade keeps its cloisters, shrines and firs; other glades simply have no cathedral.
- **Eye of the Solstice**: aurora star + ice blaze powder. Own entity: rises, drifts, leaves a trail of aurora and gold sparks, sinks, shatters or drops.

## The dead zone

Wish of 2026-12-24: "the radius around the cathedral frozen stuff has to be much bigger", one should notice it from far away and think "we're coming up to it now".
So: all dead up to about 190 blocks around the church, with a ragged edge and a tongue along the road around the village; in front of it another 250 blocks in which the frost grows
(`DeadZone.share`): single ice trees and a lone frozen animal first, then groves, frozen ponds, early snow and patches of black ground, then herds. The cold grows on the same way.

- One feature, last of all steps, goes over what stands there and freezes it, whatever made it: soil and stone of the surface to `cursed_permafrost` (6 deep, 40 deep under and around the church, hardness 180), logs and leaves to
  `ice_bound_log` and `ice_bound_leaves` (translucent, needles inside), plants to `rimed_husk`, water to ice, campfires, candles, furnaces out, lanterns to dead ones, panes to `rimed_glass_pane`, stalls and carpets with rime.
  It also covers 8 blocks of the neighbor chunks, since trees reach over; doing it twice changes nothing. So a Festive Village that happens to lie there is frozen as well, without a template of its own.
- Color: black earth with cyan veins near the church and along fissures, snow over it farther out.
- **Ice-bound creatures**: no new models. Any mob can carry the attachment `ice_bound`: it keeps the pose of the moment, makes no sound, thinks nothing, and slides when pushed. Textures: its own ones repainted in blue ice.
  Cows, pigs, sheep, chickens, reindeer, wolves, creepers, zombies, skeletons, a patrol of raiders, a trader with llamas, the wedding guests on the road, the villagers, all of them running away from the church.
  Nothing thaws them while the Spark is locked up. Once the Deacon has fallen, a flame or a hot drink frees one. That is the quiet reward of the place.
- Cold: warmth falls faster, no natural spawns but the Legion, no birds, no music but the organ.

## The church

- Shape and stone stay. `creeping_frost` (glowing cracks, grows on any side of a block like glow lichen) climbs the plinth and the lowest 14 blocks in branching lines. Icicles, rime on the steps.
- Fuller inside: pews with hymn books, coats and presents of the guests, side altars in every bay, confessionals, choir stalls, a font, a bier, banners, candle stands, scaffolding where the roof fell in, bell ropes; in the towers a ringers' room,
  a clock room with a dead movement, a store of broken statues, nests; in the cloister walks reading desks and frozen brothers.
- **The seal.** A dome of `seal_ice` (cannot be broken) over the altar, the Spark hovering in it, two chains of light from it up to the west wall and through it into the towers.
  In each belfry an anchor: ice grown around the great bell in the south, around the empty yoke in the north. It has a heart that must be broken; it answers with cold blasts. First one: one chain goes, a boom in the whole zone. Second: dome gone, fog, he wakes.
- **Weeping Frost Statues** along aisles, stairs and side rooms. Still while anybody looks (server side: view cone, line of sight), quick and silent when nobody does. While looked at only pickaxes hurt them.
  The mourners that already stand there are the hiding place: nobody knows which of them are stone.

## The keeper

- **The Fallen Arch-Deacon**, 3.5 blocks, illager shape, miter, robe, bell staff. Bell shockwave (jump or shield), fissures between the pews, censer bolts against archers.
- At half his life the seal tears him open: **the Glacial Seraph** of picture 1, six wings, a turning ring of eyes, beams that sweep the nave, with statues on the flanks. If the user wants only one of the two, only this step changes.
- Life for one player a little under the Frost King, more for 2 to 8. He stays inside the church, and is whole again when everybody has left or died.
- Drops: bell staff, miter, record, relics. The chapels open.

## The Spark

- The only igniter; `north_star_igniter` and its recipe go. Reusable, does not burn, does not fall into the void, does not despawn.
- Shared light does not get less: after the fight anyone may touch an aurora star to the altar and take a Spark of their own. So it can never be lost for good.
- Advancement "Keeper of the Spark" for everybody on the server.
- Balance: `tools/balance/stars.py` counts eyes and extra Sparks.

## Order of work

1 one site and its data, eye. 2 dead zone, ice-bound creatures. 3 frost and furniture of the church. 4 seal, anchors, statues. 5 both shapes of the keeper. 6 Spark, portal, advancements, lore. 7 music of the fight. 8 game tests, two clients, pictures, tag `AM9b`.

## The way up to it

Wish of 2026-12-24, with pictures 5 and 6: the land around the cathedral is too empty. First the frozen land with frozen animals, then a ruin, then more and more of them, then the church with its own grounds.

- **Story.** There was a town here with a church of its own. The Arch-Deacon had it taken down house by house, because his towers needed stone. Whatever stands has lost the side that looked at the church. Four old roads lead to the same door.
- **Rings** (`Parish`): from 440 blocks out single frozen animals, a cross, a cairn, the corner of a wall. Then arches, wells, columns, folds with sheep, houses with a chimney and nothing else. Near the wall towers, chapels, a church without a roof,
  the masons' yard with the stones that were never used. Seventeen kinds in `Ruins`; every one turns toward its road, and how much is left of it depends on where it stands. Modest loot: `parish_ruin`, `parish_cellar`, `parish_crypt`, `household`.
- **Water** (`Aqueduct`): a row of arches from the west, frozen as it fell out of them, ends in a cistern.
- **The close** (`Close`, `Forecourt`): a wall with railings and one gate; behind it the fountain with a bowl, icicles and two wings of ice, the ruined cloister walk with colored glass and crates, crypts with stairs, table tombs, urns, families behind
  railings of their own, lanes with lamps from door to door, about two hundred headstones, thirty epitaphs. Snow in drifts, less of it the nearer the church is; frosted tufts.
- **Frozen animals** can be pushed and killed for their food. People and iron golems cannot be hurt: they wait for the Spark.
- Presents hardly lie on dead ground.

Rule for every great building from now on: what lies round it is planned together with it, in rings, so that one notices it long before one sees it.
