package dev.frostbound.lab;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;

/** How one drawing came about, step by step. Every chunk may draw its building anew; the same drawing is kept once. */
public final class Sketch {
    public interface Holder { Sketch lab$sketch(); }

    static final Names<String> SPECS = new Names<>("untouched");
    private static final Map<Long, Integer> KNOWN = new HashMap<>();
    private static final Set<Long> SEEN = new HashSet<>();

    private final String kind;
    private int id = -1, n;
    private int[] cell = new int[1 << 16], who = new int[1 << 16];
    private short[] before = new short[1 << 16], after = new short[1 << 16];

    public Sketch(String kind) { this.kind = kind; }

    public synchronized void note(int x, int y, int z, String from, String to) {
        if (id >= 0) return;
        if (n == cell.length) {
            cell = Arrays.copyOf(cell, n * 2);
            who = Arrays.copyOf(who, n * 2);
            before = Arrays.copyOf(before, n * 2);
            after = Arrays.copyOf(after, n * 2);
        }
        cell[n] = x + 512 | y + 512 << 10 | z + 512 << 20;
        before[n] = (short) SPECS.id(from);
        after[n] = (short) SPECS.id(to);
        who[n++] = Witness.who();
    }

    /** Cell x, y, z of this drawing was put down at {@code pos}. A few of these per chunk are enough to find out how the drawing lies in the world. */
    void stands(int x, int y, int z, BlockPos pos, String dim) {
        if (id < 0) keep();
        long chunk = (long) id << 48 ^ (pos.getX() >> 4 & 0xFFFFFFL) << 24 ^ pos.getZ() >> 4 & 0xFFFFFFL;
        synchronized (SEEN) {
            if ((x * 7 + y * 3 + z) % 5 != 0 || !SEEN.add(chunk ^ (long) (y & 3) << 62)) return;
        }
        Paper.line("stands.tsv", id + "\t" + dim + "\t" + x + "\t" + y + "\t" + z + "\t" + pos.getX() + "\t" + pos.getY() + "\t" + pos.getZ());
    }

    private synchronized void keep() {
        if (id >= 0) return;
        long hash = kind.hashCode() * 31L + n;
        for (int i = 0; i < n; i++) hash = (hash ^ cell[i] ^ (long) after[i] << 32) * 0x9E3779B97F4A7C15L + (hash >>> 29);
        synchronized (KNOWN) {
            Integer same = KNOWN.get(hash);
            if (same == null) {
                KNOWN.put(hash, same = KNOWN.size());
                Paper.blob("sketches", same + "\t" + kind + "\t" + n, 12 * n, out -> {
                    for (int i = 0; i < n; i++) out.putInt(cell[i]);
                    for (int i = 0; i < n; i++) out.putInt(who[i]);
                    for (int i = 0; i < n; i++) out.putShort(before[i]);
                    for (int i = 0; i < n; i++) out.putShort(after[i]);
                });
            }
            id = same;
        }
        cell = who = null;
        before = after = null;
    }
}
