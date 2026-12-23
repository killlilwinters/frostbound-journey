# Festive Village

`frostbound:festive_village` uses Minecraft 26.4.1 jigsaw data and DataVersion 5141.
The [piece sheet](previews/pieces.png) shows all templates. The [example](previews/layout.png)
uses the generated connectors and pool weights on level ground, with a deterministic Python
random seed of 5141. It illustrates one possible layout. It does not predict a world seed.
The [compiled manifest](manifest.json) lists template paths, pools, resident and connector
counts, and every block state explicitly written to the palettes.

## Rebuild

From the repository root with Python 3.13 and Pillow, run the following commands.

```powershell
python -I tools/spatial_blueprints/regen_all.py
python -I tools/spatial_blueprints/festive_village/validate.py
```

For only the village (about 15 seconds), and for a picture of any piece without starting the game (about 4 seconds):

```bash
bash tools/spatial_blueprints/festive_village/build.sh
python -I tools/spatial_blueprints/festive_village/look.py out.jpg high,front fair_lane:1 fair_rink:2 high_street:1
```

`look.py` takes `piece:seed` and draws the pieces that the pools put inside it, so another seed shows other stalls.

`build.sh` first runs the alpine village and Holiday Fair scripts, which produce intermediate templates and source manifests with DATA markers.
Always finish with the village compiler. It reads the manifests and templates in place,
resolves markers, writes the 26.4 palettes directly, and regenerates the registries, loot and
previews. It also accepts its own compiled outputs. The global palette fixer stays last in
`regen_all.py`.

The validator needs only the standard library. It defaults to the NeoForm client jar under
`~/.gradle/caches/neoformruntime/artifacts/`. Pass a jar path as its first argument to override.
It reads the actual NBT, checks block properties against vanilla and local blockstates, follows
pool targets and fallbacks, checks loot and spawns, and compares the horizontal footprints
of sibling branches across all primary choices. Each branch can rotate with the square.
Terrain relief, world height limits, entity AI and interaction behavior need an in-game check.

## Layout

Two villages should not look alike, and no two fairs should offer the same round. So a village draws three times.

- **The centre**, one of three with even odds. The *tree square* has the great tree, as before. The *market square* and the *high street*
  have a kiosk in their middle, the way the concept art shows it, with stalls or shops around it. Every centre has the bell that
  villagers gather round. All four of its gates are rigid; the north one is served first (both priorities 100) and only a fair answers it.
- **The fair**, one of six: the old plaza (weight 2), a crooked market lane with a candle pyramid, an ice rink, a carousel, a big wheel and
  a show tent (3 each). The new five have a free outline with a trodden path through them, not a square floor.
- **What stands in them.** The new squares and fairs only reserve room (`SIZES` in `market.py`): 5 × 5 for a stall, 9 × 9 for a kiosk,
  11 × 9 for a game or a sight. A connector on the floor points inward, and the pools fill it: twelve stalls in three groups
  (`stall_food`, `stall_gifts`, `stall_craft`), three kiosks, three games (shooting gallery, high striker, slots arcade) and four sights
  (reindeer pen, snow fort, puppet theatre, fireside). A croupier's stall is always there, so tokens can be had at every fair.

A child inside its parent needs the connector's target cell to lie inside the parent's box, and must fit in it without touching a sibling.
The validator checks that for every pool entry, and for the free outlines that nothing hangs over the edge.

- East, west and south of the centre lead to market, rocket and stable roads. Each road has a dedicated
  business lot, a home, a lamppost and a seasonal prop. The homes pool weights each cottage twice as often as the chalet. Streets lead
  to cottage, well or hearth lanes or a row of market stalls, then to the outskirts. The street and outskirts pools fall back to a short terminus.
- Streets are trodden: dirt path with snow drifting in from the sides. The processor list turns path to planks over water and ice.
- `village/StiltVillageStructure` sets the floor of the centre to the median height of the ground 32 blocks around it. One column in the
  very middle, as vanilla takes it, put villages into pits. It also builds the walls and piers under anything that would float.
- The structure uses size 6, a 96-block limit, thin beard terrain adaptation and vanilla's
  village salt, with a spacing of 23 and a separation of 9. The biome tag includes Gift Tundra,
  Frosted Pine Valley and Frozen Toybox Valley. Keep those biomes out of the vanilla
  village tags when regenerating biome data.
- Rigid pieces have a foundation at Y0, surface at Y1 and feet at Y2. The extra layer
  accounts for the start height of −1. Terrain-matching roads use vanilla street levels
  with a path at Y0 and connectors at Y1. A vanilla rule processor swaps
  snow for spruce planks on water and ice. Single pool elements retain explicit clearing
  air. Inlets target the vanilla empty pool and all connectors resolve to air.
- The old plaza's north-facing bell at (29, 3, 9) scans five south-facing targets at Z3, with
  lateral offsets −5, −2, 1, 4 and 7. The two residents of the plaza have bunks in the booths.
  Every resident is an unemployed snow villager. Actual workstation assignment follows
  vanilla POI behavior. The unregistered live reindeer are represented by plushies
  on the hay in the stable.

## Runtime checks

Use `/locate structure frostbound:festive_village` in newly generated terrain and
`/place structure frostbound:festive_village` on open ground. Check the paired gates,
road heights, vendor job claims, gallery round, cocoa and chest loot. No custom Java
structure processor or marker handler is needed.
