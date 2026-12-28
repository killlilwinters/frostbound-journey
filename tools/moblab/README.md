# Moblab for Frostbound

Preview GeckoLib rigs without opening the game. Requires JDK 25 and Python 3.13, with no installed packages. In PowerShell at the checkout root, run `tools\moblab\moblab.cmd serve` once for a Streamable HTTP client and connect it to `http://127.0.0.1:47321/mcp`. For automatic startup use the CLI or register the same command with `stdio` as a local transport. A URL alone cannot launch a stopped process. All clients share three low-priority Java workers, a 320 MiB heap limit, and a three-hour idle timeout. No connection settings are changed.

Every MCP call needs `root`, your **absolute checkout path**. The CLI defaults to the checkout containing the script. Results go under that checkout's `run/moblab/`. Use the returned PNG path for full resolution. File changes reload on the next call. The local game jar is optional for vanilla materials, items, player and texture statistics. The launcher looks for the relative path in `moblab.json` in this checkout and the main worktree. To override it set `MOBLAB_VANILLA` before startup.

## Ten useful calls

```powershell
$ml = ".\tools\moblab\moblab.cmd"
& $ml list mob=raccoon
& $ml picture mob=raccoon animation=wash candy=lemon time=1.2 view=side
& $ml picture mob=frost_brute animation=walk+attack.slam@0.8 time=0.5 dark=true
& $ml picture "mob=raccoon,frost_brute" player=true grid=true yaw=30 pitch=12
& $ml sheet mob=rime_weaver animation=bite "angles=front,side" frames=6
& $ml sheet mob=goblin_foreman ref=HEAD "angles=front,90,back,top"
& $ml texture mob=frost_king
& $ml pick mob=raccoon x=320 y=320
& $ml check mob=raccoon samples=16 speed=1.2 details=true
& $ml film scene=tools/moblab/wash.json yaw=-25 pitch=20 frames=6 fps=12
```

`list` alone gives all rigs and durations in seconds. A star means loop. `picture` defaults to idle or rest, 640 px, three-quarter view. Set `view=front|side|back|top|three_quarter`, degrees for `yaw` and `pitch`, `background=transparent` or hex RGB, `zoom`, `scale`, `baby`, `walk`, `stride`, `lookYaw`, `lookPitch`, `item=cookie`, `hand=mouth`, `variant`, `thread` in blocks, or `raw=true` to bypass conditional bones. Layers add by default. `replace=true` blends each keyed channel over its predecessor. `pick` repeats the exact picture arguments with pixel coordinates from the top left. Cubes are numbered from zero within a bone. Gray atlas cells are unused. Pink cells are transparent inside UVs.

`sheet` keeps one scale across a sequence. Use `columns`, tile `size`, `duration`, `frames`, and comma-separated `angles`. `scene` returns a storyboard. `film` accepts either a scene or a mob and always returns a storyboard and APNG path. See [wash.json](wash.json) for a tree detour and [sealed.json](sealed.json) for failure. Positions are blocks, Y up and negative Z forward. Block origins are minimum corners. Actor positions are foot centers. Keys use absolute seconds. A `walk_to` key uses block-grid A* with one-block steps, registered dimensions, `speed` 1.2 blocks/s, `patience` 10 s and `swims` false by default. `then` runs on arrival and `otherwise` on failure. Straight `at` keys interpolate without routing. Both paths report swept block overlaps. Assume a flat floor at zero and solid unit blocks unless `solid=false` or `height` is supplied.

## Players in scenes

Use a `player` actor for a posed figure. The top-level `player=true` option on a mob picture adds a neutral figure for scale. This scene moves from an ordinary grip into a crouching block and then raises both arms.

```json
{
  "duration": 3,
  "actors": [{
    "player": true, "at": [0, 0, 0],
    "item": "iron_sword", "offhand": "shield",
    "keys": [
      {"t": 0.5, "crouch": true, "use": "block"},
      {"t": 1.2, "crouch": false, "use": "none", "item": null, "offhand": null},
      {"t": 2, "arms": {"right": -90, "left": [-120, 10, -15]}},
      {"t": 2.5, "arms": {"right": -90, "left": [-120, 10, -15]}},
      {"t": 3, "arms": null}
    ]
  }]
}
```

Each arm accepts a pitch or `[pitch, yaw, roll]` in model degrees. Zero hangs down, -90 reaches forward and -180 reaches overhead. Positive roll lifts the right arm outward, negative roll lifts the left. An override sets the final arm angles, including during a swing. The shoulder and held item still follow the player. Omitted arms keep their previous settings. A null side returns that arm to its automatic pose. Keys ease over the interval from the previous scene key, with zero speed at either end. Repeat a value to hold it.

* Put an item ID in `item` for the right hand or `offhand` for the left. Bare IDs mean Minecraft. Use a namespace for mod items such as `frostbound:star_crumb`. Clear a hand with `null` or `"none"`. Item definitions select models from the game jar and the checkout. Parent models supply missing display settings. Shields, banners, tridents and other special items use separate meshes.
* Set `use` to `block`, `bow`, `charge` (crossbow), `charged` (arrow), `rocket`, `trident`, `spear`, `spyglass`, `horn`, `brush`, `eat`, `drink`, `cast` (fishing rod) or `none`. The matching hand is selected automatically. Set `useHand` to `left` or `right` for an ambiguous pair. A new use key starts the clock. Set `useTicks` to freeze a specific stage, then clear it with null. Bow pull changes at ticks 13 and 18. An ordinary crossbow charges in 25 ticks. Key the loaded state explicitly. Eating and drinking use the regular third-person grip.
* Use `swing:true` to attack, optionally with `swingHand:"left"`. Use `hurt:true` for a half-second red flash and `dies:true` for the death fall. Other poses include `sit` (or `ride`), `swim`, `fallFlying` and `lie` (face up, with the actor origin at the feet). Supply the mount or bed height in `at`.
* `crouch` switches at the key, as it does for remote players. Legs move back four model pixels. The avatar render offset lowers the figure by two pixels, so a solid floor covers part of each boot. Authored paths drive the walk cycle by actual distance. For a sneak, use about 1.3 blocks/s. With explicit `walk` and `stride`, crouching multiplies both by the default sneak factor of 0.3.
* Keep a coat color or palette object in `skin`, or use a texture ID such as `"skin":{"texture":"minecraft:entity/player/slim/alex"}`. A 64×64 skin includes separate left limbs and hat, jacket, sleeve and pants layers. A legacy 64×32 skin mirrors the right limbs. The `/slim/` directory selects three-pixel arms. Set `slim` in the skin object to override that choice.

## Reading check

`!` marks a likely issue. `?` marks a review note. Use `details=true` for more locations. Geometry distances are model pixels, 16 per block. A painted coplanar pair can flicker if visible. Shared UVs, torn cloth, static poses, large hats, and intentional submersion may be valid. Set `speed` in blocks/s for foot slip and `animation` to focus motion sampling. Luma change measures neighboring opaque texels. Hard edges differ by at least 64/255, compared against 15 local vanilla mobs. The checks sample motion and cannot prove an entire animation is clean.

The preview models numeric keyframes and a subset of time-based Molang. It approximates translucent sorting, block variants, special item meshes and renderer-specific effects. World-dependent items use default states. Custom stack components, banner patterns, enchantment glint, entity AI, game physics and Java controllers are outside the preview. Review final work in game. Run `selftest.py` with Python 3.13 and the game jar to check the player geometry, pixel snapshots and shared endpoint. Use `--serial` on a busy machine to skip the concurrent benchmark and cap picture tiles at 320 px. `moblab.cmd compare <absolute-reference-directory>` runs the offline capture comparison with a cameras.json manifest, outside the MCP service.

## Owner window

Run `tools\moblab\moblab.cmd window mob=raccoon`. Pick a creature and clip, drag to turn, scroll to zoom, pause or scrub the timeline, and toggle Night to check glow. Saved assets reload while the window is open. Closing the window leaves the shared service available.
