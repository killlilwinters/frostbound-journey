# AM9: where the work stopped (2026-12-23, 18:52)

## Done
- Twelve lands, their towns and stories, the cathedral as a black gothic giant (commit 638bf59).
- All block textures repainted or softened and measured against vanilla (`tools/textures/surfaces.py`, `soft.py`, `check_soft.py`). Not yet seen in the game.
- Music written for all 23 lands (`tools/music/lands_new.py`, `lands_old.py`) and for bosses, raid, labyrinth, storm, bazaar, Santa's realm and the sea (`events.py`, never rendered yet).
- Rendered: every file in `assets/frostbound/sounds/music/`. Nothing plays them yet: no sound events, no controller.

## Still to render (`python -E tools/music/render.py <piece>`, never while the game client runs)
- Old lands: midnight_astral_snowfield, frozen_toybox_valley, gift_tundra, aurora_glacier, frosted_pine_valley, solstice_crystal_caverns
- New lands: frost_coral_caverns, stained_glass_cathedral_glade, astral_observatory_peaks, clockwork_pines (record)
- Events: boss_frost_king, boss_beast, raid, labyrinth, whiteout, bazaar, santas_realm, frozen_sea

## Music controller, designed but not written (`dev.frostbound.client.sound`)
- `MusicVoice`: looping streamed sound, source MUSIC, relative, equal-power fade of 80 ticks. `getStream` (NeoForge's `SoundInstanceExtension`) returns a wrapper that low-passes the samples itself, so no OpenAL filter, reflection or access transformer. Read chunks of 0.4 s only below ground, whole seconds otherwise (four buffers are queued, so the chunk size sets the delay).
- `BiomeMusicController`, on `ClientTickEvent.Post`: boss (`mc.gui.hud.getBossOverlay().shouldPlayMusic()`, king's piece if a FrostKing is near) > raid or labyrinth cue > storm layer (ducks the land, silent in candlelit_waxwood and stained_glass_cathedral_glade) > bazaar cue > land. 200 ticks of patience at a border, none after a teleport. Coming back while a voice still fades out revives it. Rivers and beaches keep the land's track, oceans play frozen_sea.
- Rest between plays follows `options.musicFrequency()`. Records playing nearby duck it. Below y 60 without sky light the land's track sinks into a low-pass; the coral caverns open from one. A tall roof must not count as underground (cathedral).
- Vanilla music: `SelectMusicEvent.overrideMusic(null)` in the Overworld and Santa's realm, unless a screen brings its own.
- Server: `MusicCuePayload` (NONE, RAID, LABYRINTH, BAZAAR), worked out about every 20 ticks from the structure the player is in; no raid or labyrinth once `OutpostTracker` has it as conquered. `setPlayBossMusic(true)` on the bars of FrostKing and LabyrinthWarden.
- `gen_worldgen.py`: `music=` of each biome still names vanilla tracks; point it at `frostbound:music.<biome>`.

## Then
1. In-game pictures of the softened textures (scene `soft1`: road, wall, nave, graves, mast), and the cathedral version 2 pictures, both promised to the user.
2. Records: Dies Irae in Frost (reliquary, guaranteed), The Infinite Cold (astronomer's chest, guaranteed), Waltz of the Clockwork Pines.
3. `gen_outpost.py` lines 52-54 would put outposts into every biome: write the hand-chosen list there.
4. Checklist G of the add-on spec, the 55 game tests, DEV_NOTES, tag AM9.
