# The scream of the Buried One

The game plays **two separate sounds** for it, so the moment of the face can be moved without losing anything:

| In the game | What it is | Starts |
|---|---|---|
| `quick_bells.ogg` | The user's own `ding_boom_scream_mono.ogg`, untouched: quick bells, the boom and a violin | When it begins to dig |
| `scream.ogg` | Only the voice, made by `scream.py` | When the face is there |

(`bells.ogg`, the other way it can come up, is the user's `ding_boom_mono.ogg`, also untouched. It has no scream.)

**To move the face:** change the tick in `BuriedOne.Way` (20 ticks are a second) and the times in `tools/mobs/haunts.py`. The scream follows by itself.
The violin does not: it is part of the first sound.

**To change the voice:** `python -E -P tools/haunt/scream.py --listen` writes four different takes to `run/show/screams`. Without `--listen` it writes the
chosen one into the game.

**Where the recordings come from.** All of it is CC0 (public domain), so it may be changed and passed on without asking:

- `voices/demonic_woman.mp3`: ["Demonic Woman Scream" by nick121087](https://freesound.org/people/nick121087/sounds/333832/), found on
  [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Nick121087_-_Demonic_Woman_Scream_(cc0)_(freesound).mp3)
- `voices/ahhh.mp3`: ["ahhh" by UncleSigmund](https://freesound.org/people/UncleSigmund/sounds/30988/), only in the takes that were not chosen
- The user's two sounds: made from the [VSCO 2 Community Edition](https://github.com/sgossner/VSCO-2-CE), originals in `docs/spec/addon4_sounds/`
