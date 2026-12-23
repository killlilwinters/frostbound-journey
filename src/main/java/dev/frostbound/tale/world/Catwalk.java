package dev.frostbound.tale.world;

import java.util.Arrays;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Walks of timber: one kind goes along a cliff on props, the other spans the open between two things and sags a little. */
final class Catwalk {
    /** What it is made of. */
    record Timber(Function<Brush, BlockState> planks, Supplier<? extends Block> log, Supplier<? extends Block> stairs, Supplier<? extends Block> rail, Supplier<? extends Block> post,
                  Supplier<? extends Block> lantern) {}

    static final int NONE = Integer.MIN_VALUE;

    private Catwalk() {}

    private static boolean rock(Brush b, BlockPos p) {
        BlockState s = b.get(p);
        return dev.frostbound.worldgen.feature.FeatureUtil.isGround(s) && s.canOcclude();
    }

    /** For every column along a wall: how far out its rock reaches at this height. */
    static int[] faces(Brush b, BlockPos open, Direction out, int half, int y) {
        Direction along = out.getClockWise();
        int[] face = new int[2 * half + 1];
        Arrays.fill(face, NONE);
        for (int side = -1; side <= 1; side += 2) {
            int before = 0;
            for (int k = side < 0 ? 1 : 0; k <= half; k++) {
                BlockPos column = open.relative(along, k * side).atY(y);
                int found = NONE;
                for (int d = before + 4; d >= before - 5 && found == NONE; d--) if (rock(b, column.relative(out, d))) found = d;
                if (found == NONE || !b.reach(column.relative(out, found + 4))) break;
                if (found == before + 4 && rock(b, column.relative(out, found + 1))) break;                   // a corner that juts out
                face[half + k * side] = before = found;
            }
        }
        return face;
    }

    /** A walk two or three planks wide along the wall, on props that stand on the ground, with a rail, lanterns below, and a ladder at one end. */
    static boolean along(Brush b, BlockPos open, Direction out, int[] face, int y, Timber t, int longestProp) {
        int half = face.length / 2, from = half, to = half;
        if (face[half] == NONE) return false;
        while (from > 0 && face[from - 1] != NONE) from--;
        while (to < 2 * half && face[to + 1] != NONE) to++;
        if (to - from < 6) return false;
        Direction in = out.getOpposite();
        Plan p = new Plan(b, open.atY(y), out.getCounterClockWise());                                       // u goes out from the wall, v along it
        int lamp = b.random().nextInt(4);
        int[] edge = new int[2 * half + 1];
        for (int i = from; i <= to; i++) {
            int most = NONE;
            for (int j = Math.max(from, i - 2); j <= Math.min(to, i + 2); j++) most = Math.max(most, face[j]);
            edge[i] = most + (Math.floorMod(i - from, 7) == 3 ? 3 : 2);
        }
        for (int i = from; i <= to; i++) {
            int v = half - i;                                                                                // clockwise of out is behind on this plan
            for (int u = face[i] + 1; u <= edge[i]; u++) {
                p.put(u, v, 0, t.planks().apply(b));
                for (int h = 1; h <= 3; h++) if (b.isOpen(p.at(u, v, h))) p.clear(u, v, h);
                if (b.chance(0.3)) b.snow(p.at(u, v, 0));
            }
            boolean last = i == from || i == to;
            p.put(edge[i], v, 1, t.rail());
            for (int j = i - 1; j <= i + 1; j += 2) if (j >= from && j <= to) for (int u = edge[j] + 1; u < edge[i]; u++) p.put(u, v, 1, t.rail());
            if (last && i != from) for (int u = face[i] + 1; u < edge[i]; u++) p.put(u, v, 1, t.rail());
            if (last || Math.floorMod(i - from, 4) == 0) {
                BlockPos prop = p.at(edge[i], v, -1);
                int deep = 0;
                while (deep < longestProp && !rock(b, prop.below(deep)) && b.reach(prop.below(deep))) deep++;
                if (deep < longestProp) {
                    for (int k = 0; k < deep; k++) p.set(prop.below(k), Brush.pillar(t.log(), Direction.Axis.Y));
                } else {                                                                                     // too high above the ground: a brace back to the wall
                    for (int u = face[i] + 1; u <= edge[i]; u++) p.put(u, v, -1, u == edge[i] ? Brush.stairs(t.stairs(), in, true) : Brush.pillar(t.log(), out.getAxis()));
                }
                p.put(edge[i], v, 1, t.post());
                if (last || b.chance(0.5)) p.put(edge[i], v, 2, t.post());
            } else if (Math.floorMod(i - from, 4) == 2 && Math.floorMod(i / 4 + lamp, 2) == 0) {
                b.hang(p.at(edge[i], v, -1), b.in(0, 2), t.lantern());
            }
        }
        // the way up
        int v = half - from;
        BlockPos post = p.at(edge[from], v, 0), way = post.relative(out.getClockWise(), -1);
        for (BlockPos q : new BlockPos[] {post.relative(p.ahead), post.relative(out)}) {
            if (!b.isOpen(q) || !b.get(post.below()).is(t.log().get())) continue;
            way = q;
            Direction off = Direction.getNearest(q.getX() - post.getX(), 0, q.getZ() - post.getZ(), out);
            for (int k = 0; k < longestProp && b.isOpen(way.below(k)) && b.get(post.below(k)).canOcclude(); k++) p.set(way.below(k), Plan.ladder(off));
            p.set(post.above(), Brush.AIR);
            p.set(post.above(2), Brush.AIR);
            break;
        }
        p.finish();
        return true;
    }

    /**
     * A bridge from the edge {@code from} (the first block in the open, at the height of the planks) in the direction {@code d}, until it lands. Two planks to walk on, between rails.
     * Nothing is built when there is nothing to land on.
     */
    static boolean span(Brush b, BlockPos from, Direction d, int longest, int sag, Timber t) {
        int length = NONE, land = 0;
        for (int k = 2; k <= longest && length == NONE; k++) {
            BlockPos p = from.relative(d, k);
            if (!b.reach(p.relative(d.getClockWise(), 2)) || !b.reach(p.relative(d.getCounterClockWise(), 2))) return false;
            for (int y : new int[] {0, -1, 1, -2, 2}) {
                if (rock(b, p.above(y)) && b.isOpen(p.above(y + 1)) && b.isOpen(p.above(y + 2)) && rock(b, p.relative(d).above(y))) {
                    length = k;
                    land = y;
                    break;
                }
            }
        }
        if (length < 3) return false;
        Plan p = new Plan(b, from, d);
        for (int v = 0; v < length; v++) for (int u = -1; u <= 2; u++) if (!b.isOpen(p.at(u, v, height(v, length, sag, land) + 1))) return false;
        for (int v = 0; v < length; v++) {
            int y = height(v, length, sag, land);
            boolean post = v == 0 || v == length - 1 || Math.floorMod(v, 5) == 0;
            for (int u = -1; u <= 2; u++) {
                p.put(u, v, y, t.planks().apply(b));
                boolean rail = u == -1 || u == 2;
                if (rail) {
                    p.put(u, v, y + 1, post ? t.post() : t.rail());
                    if (post && v % 10 == 0) p.put(u, v, y + 2, t.lantern());
                } else if (b.chance(0.35)) {
                    b.snow(p.at(u, v, y));
                }
            }
            int next = v + 1 < length ? height(v + 1, length, sag, land) : y;
            if (next != y) for (int u = -1; u <= 2; u += 3) p.put(u, next > y ? v : v + 1, Math.max(y, next) + 1, t.post());          // the rail keeps together where it steps
            if (post && v > 0 && v < length - 1 && b.chance(0.6)) b.hang(p.at(b.random().nextInt(2), v, y - 1), b.in(0, 2), t.lantern());
        }
        p.finish();
        return true;
    }

    private static int height(int v, int length, int sag, int land) {
        double t = (double) v / length;
        return (int) Math.round(land * t - sag * Math.sin(Math.PI * t));
    }

    static final Timber SPRUCE = new Timber(b -> Blocks.SPRUCE_PLANKS.defaultBlockState(), () -> Blocks.SPRUCE_LOG, () -> Blocks.SPRUCE_STAIRS, () -> Blocks.SPRUCE_FENCE,
            () -> Blocks.SPRUCE_FENCE, dev.frostbound.tale.ArchiveBlocks.ARCHIVE_BRASS_LANTERN);
}
