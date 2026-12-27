package dev.frostbound.lab;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.frostbound.tale.world.Sites;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Makes the pieces of world an order asks for, without a player and without a picture, and writes down everything there is to know about them for {@code tools/worldlab}.
 *
 * <p>The order is a text file, one wish per line: {@code structure <id> <count> [margin]}, {@code site <kind> <count> [radius]}, {@code ruin <kind> <n> [radius]},
 * {@code biome <id> <radius>}, {@code box <dimension> <x0> <z0> <x1> <z1> [name]}, {@code out <folder>}. Searches begin at 0, 0 or where {@code from <x> <z>} says.
 */
final class WorldLab {
    static final Logger LOG = LoggerFactory.getLogger("lab");
    /** Loads and finishes chunks, but nothing in them moves or grows. */
    private static final TicketType TICKET = new TicketType(0L, TicketType.FLAG_LOADING);
    private static final int REACH = 4, AT_ONCE = 3;
    private static final Pattern TOWN = Pattern.compile("\\S+ (-?\\d+), (-?\\d+), (-?\\d+) facing (\\w+).*");

    record Place(String name, String kind, ResourceKey<Level> dim, BlockPos middle, String front, BoundingBox box) {
        JsonObject json() {
            var o = new JsonObject();
            o.addProperty("name", name);
            o.addProperty("kind", kind);
            o.addProperty("dim", dim.identifier().toString());
            o.add("middle", numbers(middle.getX(), middle.getY(), middle.getZ()));
            if (front != null) o.addProperty("front", front);
            o.add("box", WorldLab.box(box));
            return o;
        }
    }

    static JsonArray numbers(int... all) {
        var a = new JsonArray();
        for (int n : all) a.add(n);
        return a;
    }

    static JsonArray box(BoundingBox b) { return numbers(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()); }

    static void run(MinecraftServer server) {
        long begin = System.currentTimeMillis();
        String end = "done";
        try {
            List<String> order = Files.readAllLines(Path.of(System.getProperty("frostbound.lab")));
            server.submit(() -> server.tickRateManager().setFrozen(true)).join();
            var places = new ArrayList<Place>();
            int[] from = {0, 0};
            for (String line : order) {
                String[] w = line.strip().split("\\s+");
                if (line.isBlank() || line.startsWith("#") || w[0].equals("out")) continue;
                if (w[0].equals("from")) {
                    from[0] = Integer.parseInt(w[1]);
                    from[1] = Integer.parseInt(w[2]);
                    continue;
                }
                long t = System.currentTimeMillis();
                List<Place> found = server.submit(() -> find(server, w, from[0], from[1])).join();
                LOG.info("[lab] {}: {} found in {} s", line, found.size(), (System.currentTimeMillis() - t) / 1000);
                if (found.isEmpty()) Paper.line("missing.txt", line);
                places.addAll(found);
            }
            Map<ResourceKey<Level>, Set<ChunkPos>> wanted = new LinkedHashMap<>();
            for (Place p : places) {
                var set = wanted.computeIfAbsent(p.dim, d -> new LinkedHashSet<>());
                for (int x = p.box.minX() >> 4; x <= p.box.maxX() >> 4; x++) for (int z = p.box.minZ() >> 4; z <= p.box.maxZ() >> 4; z++) set.add(new ChunkPos(x, z));
            }
            int all = wanted.values().stream().mapToInt(Set::size).sum();
            LOG.info("[lab] {} places, {} chunks", places.size(), all);
            var list = new JsonArray();
            for (Place p : places) list.add(p.json());
            Paper.write("places.json", list.toString());
            ExecutorService pack = Executors.newFixedThreadPool(2);
            int[] done = {0};
            for (var e : wanted.entrySet()) make(server, server.getLevel(e.getKey()), e.getValue(), pack, done, all, begin);
            pack.shutdown();
            pack.awaitTermination(10, TimeUnit.MINUTES);
            for (var e : wanted.entrySet()) server.submit(() -> towns(server.getLevel(e.getKey()), e.getValue())).join();
            Facts.states();
        } catch (Throwable t) {
            LOG.error("[lab] failed", t);
            end = "failed: " + t;
        }
        try {
            Paper.close();
            Paper.write("done.txt", end + "\n" + (System.currentTimeMillis() - begin) / 1000 + " s\n");
        } catch (RuntimeException e) { LOG.error("[lab] could not finish the files", e); }
        LOG.info("[lab] {} after {} s", end, (System.currentTimeMillis() - begin) / 1000);
        server.halt(false);
    }

    // ---- where to look ----

    private static List<Place> find(MinecraftServer server, String[] w, int x, int z) {
        ServerLevel over = server.overworld();
        var found = new ArrayList<Place>();
        switch (w[0]) {
            case "structure" -> {
                int count = Integer.parseInt(w[2]), margin = w.length > 3 ? Integer.parseInt(w[3]) : 16;
                var key = ResourceKey.create(Registries.STRUCTURE, Identifier.parse(w[1]));
                var holder = over.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(key);
                var seen = new HashSet<BlockPos>();
                String name = key.identifier().getPath();
                for (int ring = 0; ring < 5 && found.size() < count; ring++) for (int[] o : ring(ring)) {
                    if (found.size() >= count) break;
                    for (ServerLevel level : List.of(over, server.getLevel(Level.NETHER))) {
                        var hit = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(holder), new BlockPos(x + o[0] * 1600, 64, z + o[1] * 1600), 60, false);
                        if (hit == null) continue;
                        StructureStart start = level.getChunk(hit.getFirst()).getAllStarts().get(holder.value());
                        if (start == null || start.getPieces().isEmpty() || !seen.add(start.getChunkPos().getWorldPosition())) continue;
                        BoundingBox b = start.getBoundingBox();
                        found.add(new Place(name + " " + (found.size() + 1), "structure " + name, level.dimension(), b.getCenter(), null, b.inflatedBy(margin, 0, margin)));
                        break;
                    }
                }
            }
            case "site" -> {
                int count = Integer.parseInt(w[2]), r = w.length > 3 ? Integer.parseInt(w[3]) : 72;
                for (int cells = 1; cells <= 16 && found.size() < count; cells *= 2) {        // cells are 208 to 900 blocks wide, and some lands begin far out
                    found.clear();
                    if (w[1].equals("abbey")) {
                        Sites.Place p = Sites.find(over, "abbey", x, z, 1);
                        if (p != null) found.add(site(over, "abbey", 1, p.heart(), p.front().getName(), r));
                        break;
                    }
                    var hearts = new ArrayList<Object[]>();
                    for (String line : Sites.towns(over, w[1], x, z, cells)) {
                        var m = TOWN.matcher(line);
                        if (m.matches()) hearts.add(new Object[]{new BlockPos(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3))), m.group(4)});
                    }
                    hearts.sort(Comparator.comparingDouble(h -> ((BlockPos) h[0]).distSqr(new BlockPos(x, 64, z))));
                    for (var h : hearts) if (found.size() < count) found.add(site(over, w[1], found.size() + 1, (BlockPos) h[0], (String) h[1], r));
                }
            }
            case "ruin" -> {
                Sites.Place p = Sites.ruin(over, w[1], Integer.parseInt(w[2]));
                if (p != null) found.add(site(over, "ruin " + w[1], Integer.parseInt(w[2]), p.heart(), p.front().getName(), w.length > 3 ? Integer.parseInt(w[3]) : 24));
            }
            case "biome" -> {
                int r = Integer.parseInt(w[2]);
                var key = ResourceKey.create(Registries.BIOME, Identifier.parse(w[1]));
                for (ServerLevel level : server.getAllLevels()) {
                    var hit = level.findClosestBiome3d(b -> b.is(key), new BlockPos(x, 64, z), 6400, 32, 64);
                    if (hit == null) continue;
                    BlockPos p = hit.getFirst();
                    found.add(new Place(w[1].replaceAll(".*:", ""), "biome", level.dimension(), p, null, around(level, p, r)));
                    break;
                }
            }
            case "box" -> {
                var dim = ResourceKey.create(Registries.DIMENSION, Identifier.parse(w[1]));
                ServerLevel level = server.getLevel(dim);
                int[] n = new int[4];
                for (int i = 0; i < 4; i++) n[i] = Integer.parseInt(w[2 + i]);
                found.add(new Place(w.length > 6 ? w[6] : "box", "box", dim, new BlockPos((n[0] + n[2]) / 2, 64, (n[1] + n[3]) / 2), null, new BoundingBox(n[0], level.getMinY(), n[1], n[2], level.getMaxY(), n[3])));
            }
            default -> throw new IllegalArgumentException("what is '" + w[0] + "'?");
        }
        return found;
    }

    private static Place site(ServerLevel level, String kind, int n, BlockPos heart, String front, int r) {
        return new Place(kind + " " + n, "site " + kind, level.dimension(), heart, front, around(level, heart, r));
    }

    private static BoundingBox around(ServerLevel level, BlockPos p, int r) {
        return new BoundingBox(p.getX() - r, level.getMinY(), p.getZ() - r, p.getX() + r, level.getMaxY(), p.getZ() + r);
    }

    /** Points of a square ring round the origin, or the origin itself. */
    private static List<int[]> ring(int n) {
        var all = new ArrayList<int[]>();
        for (int x = -n; x <= n; x++) for (int z = -n; z <= n; z++) if (Math.max(Math.abs(x), Math.abs(z)) == n) all.add(new int[]{x, z});
        return all;
    }

    // ---- making it ----

    private record Tile(ChunkPos middle, List<ChunkPos> chunks) {}

    /** The chunks of one dimension, a few tiles at a time, so that the workers never run dry and the memory never fills up. */
    private static void make(MinecraftServer server, ServerLevel level, Set<ChunkPos> wanted, ExecutorService pack, int[] done, int all, long begin) throws InterruptedException {
        int side = 2 * REACH + 1;
        Map<Long, Tile> tiles = new LinkedHashMap<>();
        for (ChunkPos c : wanted) {
            int tx = Math.floorDiv(c.x(), side), tz = Math.floorDiv(c.z(), side);
            tiles.computeIfAbsent(ChunkPos.pack(tx, tz), k -> new Tile(new ChunkPos(tx * side + REACH, tz * side + REACH), new ArrayList<>())).chunks.add(c);
        }
        var starts = new HashMap<String, JsonObject>();
        var queue = new ArrayDeque<>(tiles.values());
        var open = new ArrayDeque<Tile>();
        var source = level.getChunkSource();
        while (!queue.isEmpty() || !open.isEmpty()) {
            server.submit(() -> {
                while (open.size() < AT_ONCE && !queue.isEmpty()) {
                    Tile t = queue.poll();
                    source.addTicketWithRadius(TICKET, t.middle, REACH + 2);
                    open.add(t);
                }
                for (var it = open.iterator(); it.hasNext(); ) {
                    Tile t = it.next();
                    if (!ready(level, t)) continue;
                    for (ChunkPos c : t.chunks) {
                        LevelChunk chunk = source.getChunkNow(c.x(), c.z());
                        Facts.chunk(level, chunk, pack);
                        chunk.getAllStarts().forEach((structure, start) -> { if (!start.getPieces().isEmpty()) structure(level, structure, start, starts); });
                    }
                    source.removeTicketWithRadius(TICKET, t.middle, REACH + 2);
                    it.remove();
                    done[0] += t.chunks.size();
                    long s = (System.currentTimeMillis() - begin) / 1000;
                    LOG.info("[lab] {} of {} chunks, {} s, {} MB used", done[0], all, s, (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) >> 20);
                    break;                                   // one tile per turn, the server has other things to do
                }
            }).join();
            Thread.sleep(20);
        }
        starts.values().forEach(o -> Paper.line("structures.jsonl", o.toString()));
    }

    private static boolean ready(ServerLevel level, Tile t) {
        for (ChunkPos c : t.chunks) {
            LevelChunk chunk = level.getChunkSource().getChunkNow(c.x(), c.z());
            if (chunk == null || !chunk.getFullStatus().isOrAfter(FullChunkStatus.BLOCK_TICKING) || !level.areEntitiesLoaded(c.pack())) return false;
        }
        return true;
    }

    private static void structure(ServerLevel level, Structure structure, StructureStart start, Map<String, JsonObject> into) {
        String id = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getKey(structure).toString();
        into.computeIfAbsent(id + start.getChunkPos(), k -> {
            var o = new JsonObject();
            o.addProperty("id", id);
            o.addProperty("dim", level.dimension().identifier().toString());
            o.add("box", box(start.getBoundingBox()));
            var pieces = new JsonArray();
            for (var p : start.getPieces()) {
                var q = new JsonObject();
                q.addProperty("type", BuiltInRegistries.STRUCTURE_PIECE.getKey(p.getType()).toString());
                q.addProperty("what", p.toString().replaceAll("@[0-9a-f]+", ""));
                q.add("box", box(p.getBoundingBox()));
                pieces.add(q);
            }
            o.add("pieces", pieces);
            return o;
        });
    }

    /** Every town that lies in what was made, asked for or not. */
    private static void towns(ServerLevel level, Set<ChunkPos> made) {
        if (level.dimension() != Level.OVERWORLD) return;
        for (String kind : new String[]{"harbor", "cove", "post", "feast", "baths", "guild", "school", "quilters", "scribes", "cure", "watch", "landing", "valve", "camp", "halt", "gulch", "arch", "survey", "glade", "hollow"}) {
            var seen = new HashSet<String>();
            for (ChunkPos c : made) if ((c.x() & 7) == 0 && (c.z() & 7) == 0) for (String line : Sites.towns(level, kind, c.getMinBlockX(), c.getMinBlockZ(), 0)) {
                var m = TOWN.matcher(line);
                if (m.matches() && made.contains(new ChunkPos(Integer.parseInt(m.group(1)) >> 4, Integer.parseInt(m.group(3)) >> 4)) && seen.add(line))
                    Paper.line("towns.tsv", kind + "\t" + m.group(1) + "\t" + m.group(2) + "\t" + m.group(3) + "\t" + m.group(4));
            }
        }
    }

    private WorldLab() {}
}
