package dev.frostbound.dev;

import dev.frostbound.Frostbound;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.synth.Noise;

/**
 * Dev-only: a shaded relief map of the Overworld in biome colours, drawn from the generator without making a single chunk.
 * {@code -Pmap=size,step} draws the land around 0/0 and lists, for every biome, a place well inside it on the middle line of a canyon.
 * {@code -Pmap=size,step,x,z} draws one place, with a west-east cut through it below the map. Several maps are separated by a slash.
 */
final class TerrainMap {
    private static final Map<String, Integer> COLOURS = Map.ofEntries(Map.entry("candy_cane_canyon", 0xe0708a), Map.entry("gingerbread_canyon", 0xb07a45),
        Map.entry("clockwork_frostwood_gorge", 0x6f9088), Map.entry("starlight_tinsel_canopy", 0x3f7a4c), Map.entry("midnight_astral_snowfield", 0x7a70d0),
        Map.entry("frozen_toybox_valley", 0xd8b84a), Map.entry("gift_tundra", 0xe8e8f0), Map.entry("aurora_glacier", 0x5fb8e8),
        Map.entry("frosted_pine_valley", 0x8fc09a), Map.entry("shattered_ornament_peaks", 0xa8b4d8), Map.entry("frozen_ocean", 0x26407a),
        Map.entry("deep_frozen_ocean", 0x182c5c), Map.entry("frozen_river", 0x4a78c8), Map.entry("snowy_beach", 0xd8d0b0),
        Map.entry("sleigh_bell_woods", 0xc9a24a), Map.entry("bellflower_ice_meadow", 0x4fd0d8), Map.entry("snowglobe_terraces", 0x9fe0d0),
        Map.entry("candlelit_waxwood", 0xf0d890), Map.entry("music_box_glade", 0xb08a30), Map.entry("patchwork_downs", 0xd05048),
        Map.entry("sunken_frost_archives", 0x6a5a8a), Map.entry("apothecary_greenhouse_bog", 0x4a8a5a), Map.entry("frozen_lantern_fjord", 0x34506a),
        Map.entry("frost_coral_caverns", 0xf070c0), Map.entry("stained_glass_cathedral_glade", 0x9a3a8a), Map.entry("astral_observatory_peaks", 0xf0f0a0),
        Map.entry("chocolate_river_valley", 0x7a4426), Map.entry("cotton_candy_orchard", 0xf0a0d0), Map.entry("glass_pipe_caramel_gorge", 0xd98a30), Map.entry("marshmallow_snowdrifts", 0xf4dfe4), Map.entry("toy_train_alpine_pass", 0x3a7a50),
        Map.entry("praline_caramel_badlands", 0xc06a3a), Map.entry("peppermint_geyser_springs", 0x90f0c0));

    private TerrainMap() {}

    static void draw(MinecraftServer server, String specs) {
        if (specs.startsWith("cathedrals")) dev.frostbound.tale.world.Minster.survey(server.overworld(), Integer.parseInt(specs.substring(10)));
        else if (specs.startsWith("camps")) dev.frostbound.camp.CampStructure.survey(server.overworld(), Integer.parseInt(specs.substring(5))).forEach(line -> Frostbound.LOGGER.info("[Map] {}", line));
        else if (specs.startsWith("outposts")) dev.frostbound.outpost.OutpostModule.survey(server.overworld(), Integer.parseInt(specs.substring(8))).forEach(line -> Frostbound.LOGGER.info("[Map] {}", line));
        else if (specs.startsWith("gifts")) dev.frostbound.gift.GiantGiftStructure.survey(server.overworld(), Integer.parseInt(specs.substring(5))).forEach(line -> Frostbound.LOGGER.info("[Map] {}", line));
        else if (specs.startsWith("steps_")) steps(server, specs.split("_"));
        else if (specs.equals("ruins")) dev.frostbound.tale.world.Sites.list(server.overworld()).forEach(line -> Frostbound.LOGGER.info("[Map] {}", line));
        else for (String spec : specs.split("/")) if (spec.startsWith("town_")) {         // town_landing_608_248_2: the places of this kind in the cells round there
            String[] a = spec.split("_");
            dev.frostbound.tale.world.Sites.towns(server.overworld(), a[1], Integer.parseInt(a[2]), Integer.parseInt(a[3]), Integer.parseInt(a[4])).forEach(line -> Frostbound.LOGGER.info("[Map] {}", line));
        } else drawOne(server, spec);
    }

    /** steps_720_160_300: how high each step of the orchard really came out, against what gen_terrain.py asked for. */
    private static void steps(MinecraftServer server, String[] a) {
        ServerLevel level = server.overworld();
        RandomState random = level.getChunkSource().randomState();
        Noise rows = random.getOrCreateNoise(ResourceKey.create(Registries.NOISE, Frostbound.id("terraces"))), line = random.getOrCreateNoise(ResourceKey.create(Registries.NOISE, Frostbound.id("gorge")));
        Map<Integer, Map<Integer, Integer>> found = new TreeMap<>();
        int cx = Integer.parseInt(a[1]), cz = Integer.parseInt(a[2]), r = Integer.parseInt(a[3]);
        for (int x = cx - r; x <= cx + r; x += 9) for (int z = cz - r; z <= cz + r; z += 9) {
            double g = Math.abs(line.get(x, 0, z)), s = (Math.min(rows.get(x, 0, z), 1.4 * g - 0.356) + 0.300) / 0.0375, part = s - Math.floor(s);
            if (g < 0.06 || part < 0.45 || part > 0.85) continue;
            found.computeIfAbsent((int) Math.floor(s), k -> new TreeMap<>()).merge(level.getChunkSource().getGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, random), 1, Integer::sum);
        }
        found.forEach((k, heights) -> Frostbound.LOGGER.info("[Map] step {} {}", String.format("%3d", k), heights));
    }

    private static void drawOne(MinecraftServer server, String spec) {
        try {
            int[] a = java.util.Arrays.stream(spec.split(",")).mapToInt(Integer::parseInt).toArray();
            int size = a[0], step = a[1], n = size / step, cx = a.length > 2 ? a[2] : 0, cz = a.length > 3 ? a[3] : 0;
            ServerLevel level = server.overworld();
            var generator = level.getChunkSource().getGenerator();
            RandomState random = level.getChunkSource().randomState();
            Noise line = random.getOrCreateNoise(ResourceKey.create(Registries.NOISE, Frostbound.id("gorge")));
            int x0 = cx - size / 2, z0 = cz - size / 2;
            int[][] h = new int[n][n];
            String[][] biome = new String[n][n];
            int[][][] reef = new int[n][n][];                     // lowest and highest place in this column where the coral caverns are
            long start = System.nanoTime();
            IntStream.range(0, n).parallel().forEach(i -> {
                NoiseBiomeResolver biomes = generator.getBiomeSource().createCachingResolver(random);
                for (int j = 0; j < n; j++) {
                    int x = x0 + j * step, z = z0 + i * step;
                    h[i][j] = generator.getFirstFreeHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, random) - 1;
                    biome[i][j] = biomes.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(h[i][j]), QuartPos.fromBlock(z)).unwrapKey().orElseThrow().identifier().getPath();
                    if ((i & 1 | j & 1) == 0) for (int y = -60; y < h[i][j]; y += 4)
                        if (biomes.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z)).is(Frostbound.id("frost_coral_caverns")))
                            reef[i][j] = new int[] {reef[i][j] == null ? y : reef[i][j][0], y};
                }
            });
            int zoom = Math.max(1, 1000 / n), cut = a.length > 2 ? 220 : 0;
            BufferedImage out = new BufferedImage(n * zoom, n * zoom + cut * zoom / Math.max(1, step), BufferedImage.TYPE_INT_RGB);
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < n; j++) {
                    int c = COLOURS.getOrDefault(biome[i][j], 0xff00ff);
                    double slope = (h[i][j] - h[Math.max(0, i - 1)][j] + h[i][j] - h[i][Math.max(0, j - 1)]) / (double) step;
                    double light = Math.clamp(.62 + (h[i][j] - 62) / 260.0 + slope * .16, .15, 1.25);
                    if (h[i][j] < 63) light *= .8;
                    int rgb = shade(c >> 16 & 255, light) << 16 | shade(c >> 8 & 255, light) << 8 | shade(c & 255, light);
                    for (int u = 0; u < zoom; u++) for (int v = 0; v < zoom; v++) out.setRGB(j * zoom + v, i * zoom + u, rgb);
                }
            }
            if (cut > 0) {                                                   // the cut through the middle row, same scale both ways
                int s = Math.max(1, zoom / step), top = n * zoom, row = n / 2, high = out.getHeight() - top;
                for (int j = 0; j < n; j++) for (int v = 0; v < zoom; v++) for (int y = 0; y < high; y++) {
                    int block = 40 + (high - 1 - y) / s;
                    out.setRGB(j * zoom + v, top + y, block > h[row][j] ? block == 63 ? 0x2a4a80 : (block - 40) % 20 == 0 ? 0x30343c : 0x20242c
                        : COLOURS.getOrDefault(biome[row][j], 0xff00ff));
                }
            }
            File dir = new File("maps");
            dir.mkdirs();
            File file = new File(dir, "terrain" + (cut > 0 ? "_" + cx + "_" + cz : "") + ".png");
            ImageIO.write(out, "png", file);
            Map<String, Integer> share = new TreeMap<>();
            Map<String, long[]> best = new HashMap<>();
            for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) {
                share.merge(biome[i][j], 1, Integer::sum);
                if (i < 6 || j < 6 || i >= n - 6 || j >= n - 6) continue;
                int same = 0;
                for (int u = -6; u <= 6; u++) for (int v = -6; v <= 6; v++) if (biome[i + u][j + v].equals(biome[i][j])) same++;
                int x = x0 + j * step, z = z0 + i * step;
                double off = Math.abs(line.get(x, 0, z));
                long score = (long) (same * 60 - Math.min(off, .3) * 20000 - Math.hypot(x - cx, z - cz) * .25);
                if (!best.containsKey(biome[i][j]) || best.get(biome[i][j])[0] < score) best.put(biome[i][j], new long[] {score, x, h[i][j], z, same, (long) (off * 1000)});
            }
            for (String name : new String[] {"minecraft:temperature", "minecraft:vegetation", "frostbound:realm", "frostbound:spill", "frostbound:gorge", "frostbound:fjord", "frostbound:terraces"}) {
                Noise noise = random.getOrCreateNoise(ResourceKey.create(Registries.NOISE, net.minecraft.resources.Identifier.parse(name)));
                double scale = name.startsWith("minecraft") ? .25 : 1;
                double[] v = IntStream.range(0, 90000).mapToDouble(k -> noise.get((k % 300 - 150) * 97 * scale, 0, (k / 300 - 150) * 97 * scale)).sorted().toArray();
                StringBuilder q = new StringBuilder();
                for (int k = 0; k <= 20; k++) q.append(" %.2f".formatted(v[Math.min(v.length - 1, v.length * k / 20)]));
                Frostbound.LOGGER.info("[Map] {} quantiles{}", name, q);
            }
            Frostbound.LOGGER.info("[Map] {} in {} ms", file, (System.nanoTime() - start) / 1_000_000);
            Map<String, Integer> above = new TreeMap<>();
            int low = 999, high = -999;
            for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) if (reef[i][j] != null) {
                above.merge(biome[i][j], 1, Integer::sum);
                low = Math.min(low, reef[i][j][0]);
                high = Math.max(high, reef[i][j][1]);
            }
            Frostbound.LOGGER.info("[Map] coral caverns from y={} to y={}, below {}", low, high, above);
            Map<String, java.util.List<Integer>> heights = new HashMap<>();
            for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) heights.computeIfAbsent(biome[i][j], b -> new java.util.ArrayList<>()).add(h[i][j]);
            heights.values().forEach(java.util.Collections::sort);
            share.forEach((b, count) -> Frostbound.LOGGER.info("[Map] {} {}%  y {}..{}..{}  best {}", b, Math.round(count * 1000.0 / n / n) / 10.0,
                heights.get(b).get(count / 10), heights.get(b).get(count / 2), heights.get(b).get(count * 9 / 10),
                best.containsKey(b) ? "x=%d y=%d z=%d same=%d line=%d".formatted(best.get(b)[1], best.get(b)[2], best.get(b)[3], best.get(b)[4], best.get(b)[5]) : "-"));
        } catch (Exception ex) {
            Frostbound.LOGGER.error("[Map] failed", ex);
        }
    }

    private static int shade(int c, double light) {
        return (int) Math.clamp(c * light, 0, 255);
    }
}
