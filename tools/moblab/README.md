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

## Reading check

`!` marks a likely issue. `?` marks a review note. Use `details=true` for more locations. Geometry distances are model pixels, 16 per block. A painted coplanar pair can flicker if visible. Shared UVs, torn cloth, static poses, large hats, and intentional submersion may be valid. Set `speed` in blocks/s for foot slip and `animation` to focus motion sampling. Luma change measures neighboring opaque texels. Hard edges differ by at least 64/255, compared against 15 local vanilla mobs. The checks sample motion and cannot prove an entire animation is clean.

The preview models numeric keyframes and a subset of time-based Molang. It approximates translucent sorting, item display transforms, block model variants and renderer-specific effects. It does not execute entity AI, game physics or Java controllers. Review final work in game. Run `selftest.py` with Python 3.13 to test the shared endpoint. `moblab.cmd compare <absolute-reference-directory>` runs the offline capture comparison with a cameras.json manifest, outside the MCP service.

## Owner window

Run `tools\moblab\moblab.cmd window mob=raccoon`. Pick a creature and clip, drag to turn, scroll to zoom, pause or scrub the timeline, and toggle Night to check glow. Saved assets reload while the window is open. Closing the window leaves the shared service available.
