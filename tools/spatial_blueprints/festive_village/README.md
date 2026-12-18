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

For only the village, run the following instead.

```powershell
python -I tools/spatial_blueprints/alpine_village/generate_alpine_village_nbt.py
python -I tools/spatial_blueprints/holiday_fair/generate_holiday_fair_nbt.py
python -I tools/spatial_blueprints/festive_village/generate.py
python -I tools/spatial_blueprints/festive_village/validate.py
```

The first two scripts produce intermediate templates and source manifests with DATA markers.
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

- The only start is the 23 × 32 × 23 tree square. Its local north connector has both priorities
  set to 100. Only the 41 × 15 × 41 fair can answer it, through the fair's south gate.
  Both pieces are rigid. No other exit competes for that space. The other fair exits lead
  to lamp-lined promenades with sleds and snowmen.
- East, west and south lead to market, rocket and stable roads. Each has a dedicated
  business lot, a home, a lamppost and a seasonal prop. The homes pool weights each
  cottage twice as often as the chalet. Streets lead to cottage, well or hearth lanes,
  then to the outskirts. The street and outskirts pools fall back to a short terminus.
- The structure uses size 6, an 80-block limit, thin beard terrain adaptation and the
  vanilla village spacing, separation and salt. The biome tag includes Gift Tundra,
  Frosted Pine Valley and Frozen Toybox Valley. Keep those biomes out of the vanilla
  village tags when regenerating biome data.
- Rigid pieces have a foundation at Y0, surface at Y1 and feet at Y2. The extra layer
  accounts for the start height of −1. Terrain-matching roads use vanilla street levels
  with a full snow-block path at Y0 and connectors at Y1. A vanilla rule processor swaps
  snow for spruce planks on water and ice. Single pool elements retain explicit clearing
  air. Inlets target the vanilla empty pool and all connectors resolve to air.
- The fair's north-facing bell at (29, 3, 9) scans five south-facing targets at Z3, with
  lateral offsets −5, −2, 1, 4 and 7. The two fair residents have bunks in the booths.
  Every resident is an unemployed snow villager. Actual workstation assignment follows
  vanilla POI behavior. The unregistered live reindeer are represented by plushies
  on the hay in the stable.

## Runtime checks

Use `/locate structure frostbound:festive_village` in newly generated terrain and
`/place structure frostbound:festive_village` on open ground. Check the paired gates,
road heights, vendor job claims, gallery round, cocoa and chest loot. No custom Java
structure processor or marker handler is needed.
