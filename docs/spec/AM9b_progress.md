# AM9b: where the work stands (2026-12-23, late evening)

Branch `wip/am9b`. **It does not compile yet**: `KeeperModule` and `FallenArchDeacon` are named in the code but not written. `main` (tag `AM9` and one commit of briefs) builds.
Plan and lore: `AM9b_plan.md`. Brief: `addon7_cathedral_spark.md`. Delete this file when the milestone is done.

## Written, never compiled
- `tale/world/Minster` (one site per world, searched when the Overworld loads, rings of 1500 blocks outward from 1500), `DeadZone`, `Caught`; `Abbey.fit/occupied/sextons/middle`, `Sites.find("abbey")`, feature `dead_zone`.
- `CandleShrineBlock.LIT` (default true, any flame relights; `HallowedGround` counts lit ones only).
- `keeper/`: `CathedralData`, `Church`, `Seal`, `Spark`, `SparkShrineBlock`, `SpireAnchorBlock`, `SolsticeEye`, `IceBound`, `CreepingFrostBlock`, `KeeperBlocks`, `KeeperTags`, `client/IceSkins`.

## Models (rendered with `tools/mobs/preview.py`, not seen in the game)
`tools/mobs/keeper.py`: `fallen_arch_deacon`, `glacial_seraph`, `weeping_frost_statue`, with all animations.
To fix: the bell staff covers his face from the front (hold it farther out); the cracks on the statue are too dark and coarse; a few z-fights that the preview lists.

## Next, in this order
1. `KeeperModule` (entities, eye item, blocks, `init` in `Frostbound`), then `FallenArchDeacon` after the pattern of `FrostKing`:
   - He kneels at (0, 3, 86) facing the altar; `Seal.KEEPER_Z` and `Church.round` still say 85 and 78 and must follow. Moods: dormant, awakening 80 ticks, fighting, rending 80, unfolding 60.
   - Life 420 + 190 per further player. At half: Seraph (synced flag, larger box). Whole again after 900 ticks without guests.
   - Deacon: sweep 21/34, toll 20/40, fissures 22/38, censer 23/38 (windup/length in ticks). Seraph: gaze 20/84, plumes 18/40, double toll 17/60, fissures 19/36, dive 16/32. Veil about every 45 s with 2 to 4 statues.
   - `FrostNova.spread` and `IceFissure.run` need public overloads with a damage value.
   - At his death: `CathedralData.fall()`, loot, bells, and the soul lamps of the church turn warm in a wave from the altar to the west door.
2. Weeping statue entity (pose as a synced byte, `MournerBlock.watched` is the pattern), renderers, chains and beams (`PylonRenderer` has a beam).
3. `IceBound.touch` still calls `KeeperModule.THAWED`: use `Advances.grant(List.of(player), "thaw")`.
4. Solstice Spark replaces `north_star_igniter` (`RealmModule`, `Igniter`, `RealmTests:97`, `tools/realm/generate.py`, `tools/balance/stars.py`).
5. Data: `dom_walls`, `abbey_way`, `abbey_parts`, `dom_furnish`, `dead_zone` move from the glade biome to a biome modifier for all Overworld biomes; outposts and villages keep away from the church.
6. Then steps 3, 4, 6, 7 and 8 of the plan (furniture, lore, music, tests, pictures, tag).
