package dev.frostbound.lab;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Remembers for every block that is placed while a world is made: what stood there, what came, which line of our code did it, and as part of what. */
public final class Witness {
    static final Names<BlockState> STATES = new Names<>(Blocks.AIR.defaultBlockState());
    static final boolean ON = System.getProperty("frostbound.lab") != null;

    /** What was placed in one chunk, in order. */
    static final class Page {
        int n;
        int[] pos = new int[256], who = new int[256], run = new int[256], order = new int[256];
        short[] before = new short[256], after = new short[256];

        synchronized void add(int p, int from, int to, int by, int in, int at) {
            if (n == pos.length) {
                pos = Arrays.copyOf(pos, n * 2);
                who = Arrays.copyOf(who, n * 2);
                run = Arrays.copyOf(run, n * 2);
                order = Arrays.copyOf(order, n * 2);
                before = Arrays.copyOf(before, n * 2);
                after = Arrays.copyOf(after, n * 2);
            }
            pos[n] = p;
            before[n] = (short) from;
            after[n] = (short) to;
            who[n] = by;
            run[n] = in;
            order[n++] = at;
        }
    }

    record Where(ResourceKey<Level> dim, long chunk) {}

    /** What this thread is doing. */
    private static final class Now {
        Supplier<String> what;
        int run, cx, cz;
        String label;
        Sketch.Holder canvas;
        int x, y, z;
        Where where;
        Page page;
        final StackWalker.StackFrame[] frames = new StackWalker.StackFrame[14];
    }

    private static final ThreadLocal<Now> NOW = ThreadLocal.withInitial(Now::new);
    private static final ConcurrentHashMap<Where, Page> PAGES = new ConcurrentHashMap<>();
    private static final AtomicInteger RUNS = new AtomicInteger(), ORDER = new AtomicInteger();
    private static final StackWalker WALKER = StackWalker.getInstance();
    private static final ConcurrentHashMap<Long, Integer> CHAINS = new ConcurrentHashMap<>();
    private static final AtomicInteger CHAIN = new AtomicInteger();
    /** The chains in which a line of ours takes part. */
    private static final java.util.Set<Integer> OURS = ConcurrentHashMap.newKeySet();

    /** A feature or a structure starts to build in this chunk. */
    public static void begins(Supplier<String> what, ChunkPos chunk) {
        if (!ON) return;
        Now now = NOW.get();
        now.what = what;
        now.run = -1;
        now.cx = chunk.x();
        now.cz = chunk.z();
        now.canvas = null;
    }

    public static void label(String label) {
        if (ON) NOW.get().label = label;
    }

    /** Somebody looks at a cell of a drawing. If the next thing is a block in the world, it was that cell. */
    public static void reads(Sketch.Holder canvas, int x, int y, int z) {
        if (!ON) return;
        Now now = NOW.get();
        now.canvas = canvas;
        now.x = x;
        now.y = y;
        now.z = z;
    }

    public static void placed(ResourceKey<Level> dim, BlockPos pos, BlockState before, BlockState after) {
        if (!ON) return;
        Now now = NOW.get();
        if (now.canvas != null) {
            now.canvas.lab$sketch().stands(now.x, now.y, now.z, pos, dim.identifier().toString());
            now.canvas = null;
        }
        if (before == null || before == after && !after.isAir()) return;
        int who = who();
        if (before == after && !OURS.contains(who)) return;          // room that a builder claims, though it was free already
        if (now.run < 0) {
            now.run = RUNS.incrementAndGet();
            String name = now.what == null ? "?" : now.what.get();
            Paper.line("runs.tsv", now.run + "\t" + name.replaceAll("^.* / |]$", "") + "\t" + dim.identifier() + "\t" + now.cx + "\t" + now.cz);
        }
        long chunk = ChunkPos.pack(pos);
        if (now.where == null || now.where.chunk != chunk || now.where.dim != dim || PAGES.get(now.where) != now.page) {
            now.where = new Where(dim, chunk);
            now.page = PAGES.computeIfAbsent(now.where, w -> new Page());
        }
        now.page.add(pos.getX() & 15 | (pos.getZ() & 15) << 4 | pos.getY() + 1024 << 8, STATES.id(before), STATES.id(after), who, now.run, ORDER.incrementAndGet());
    }

    static Page take(ResourceKey<Level> dim, ChunkPos chunk) {
        Page p = PAGES.remove(new Where(dim, chunk.pack()));
        return p == null ? new Page() : p;
    }

    /** The lines of our own code that led here, innermost first, as a number; {@code who.tsv} has them written out. */
    static int who() {
        Now now = NOW.get();
        int n = WALKER.walk(frames -> {
            int k = 0;
            for (var it = frames.iterator(); it.hasNext() && k < now.frames.length; ) {
                var f = it.next();
                String c = f.getClassName();
                if (c.startsWith("dev.frostbound.")) {
                    if (!c.startsWith("dev.frostbound.lab.") && f.getMethodName().indexOf("lab$") < 0) now.frames[k++] = f;
                } else if (k > 0 && c.startsWith("net.minecraft.world.level.levelgen.")) break;
            }
            return k;
        });
        long key = now.label == null ? 7 : now.label.hashCode();
        for (int i = 0; i < n; i++) key = (key ^ now.frames[i].getClassName().hashCode() * 31L ^ now.frames[i].getMethodName().hashCode() * 131071L ^ (long) now.frames[i].getByteCodeIndex() << 40) * 0x9E3779B97F4A7C15L + (key >>> 31);
        Integer known = CHAINS.get(key);
        if (known != null) return known;
        List<StackWalker.StackFrame> chain = List.of(Arrays.copyOf(now.frames, n));
        String label = now.label;
        return CHAINS.computeIfAbsent(key, k -> {
            int id = CHAIN.getAndIncrement();
            if (!chain.isEmpty()) OURS.add(id);
            var line = new StringBuilder().append(id).append('\t').append(label == null ? "" : label);
            for (var f : chain) line.append('\t').append(f.getClassName().substring(15)).append('.').append(f.getMethodName()).append(':').append(f.toStackTraceElement().getLineNumber());
            Paper.line("who.tsv", line.toString());
            return id;
        });
    }

    private Witness() {}
}
