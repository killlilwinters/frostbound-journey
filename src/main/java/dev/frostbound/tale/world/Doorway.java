package dev.frostbound.tale.world;

import dev.frostbound.worldgen.feature.FeatureUtil;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The way from a door to the open. Most doors have the ground right before them and nothing happens. Where a house was set into a slope, or over the edge of one, this finds the
 * shortest way to land one can walk on, cuts it where the ground is higher and lays it where there is none.
 */
final class Doorway {
    private static final int REACH = 13, SIDE = 2 * REACH + 1, ENOUGH = 80, NONE = Settlement.NONE;

    private record Step(BlockPos feet, Step from, int cost) {}

    private final Brush b;
    private final BlockPos start;
    private final int[] land = new int[SIDE * SIDE];

    private Doorway(Brush b, BlockPos start) {
        this.b = b;
        this.start = start;
    }

    /** @param start where somebody stands who has just come out
     *  @param floor for the ground, @param plank where there is none, @param stairs for either */
    static void lead(Brush b, BlockPos start, Direction out, Supplier<BlockState> floor, Supplier<? extends Block> plank, Supplier<? extends Block> stairs) {
        new Doorway(b, start).lead(out, floor, plank, stairs);
    }

    private void lead(Direction out, Supplier<BlockState> floor, Supplier<? extends Block> plank, Supplier<? extends Block> stairs) {
        if (!b.reach(start) || walked() || !survey()) return;
        Step end = search(out);
        if (end == null) return;
        for (Step s = end.from; s != null; s = s.from) {
            BlockPos under = s.feet.below();
            for (int k = 0; k < 3; k++) if (!free(s.feet.above(k))) b.force(s.feet.above(k), Brush.AIR);
            boolean bare = !b.get(under).isFaceSturdy(b.level(), under, Direction.UP);
            Direction up = null;
            for (Step o : new Step[] {s.from, s == end.from ? end : next(end, s)})                                 // the higher one of two is the stair, and climbs away from the lower
                if (o != null && o.feet.getY() < s.feet.getY()) up = Direction.getApproximateNearest(s.feet.getX() - o.feet.getX(), 0, s.feet.getZ() - o.feet.getZ());
            if (s.from == null) up = null;                                                                        // the threshold stays level
            boolean over = b.isOpen(under.below());
            if (up != null) b.force(under, stairs.get().defaultBlockState().setValue(StairBlock.FACING, up));
            else if (bare) b.force(under, over ? plank.get().defaultBlockState() : floor.get());
            if (over) for (int k = 2; k <= 5; k++) if (!b.isOpen(s.feet.below(k))) {
                for (int i = 2; i < k; i++) b.force(s.feet.below(i), floor.get());
                break;
            }
        }
    }

    private static Step next(Step end, Step s) {
        Step n = end;
        while (n.from != s) n = n.from;
        return n;
    }

    // ---- what is there
    private boolean free(BlockPos p) {
        return b.get(p).getCollisionShape(b.level(), p).isEmpty();
    }

    private boolean stands(BlockPos feet) {
        BlockPos under = feet.below();
        return free(feet) && free(feet.above()) && b.reach(under) && !b.get(under).getCollisionShape(b.level(), under).isEmpty();
    }

    /** Whether one gets away from here as it is. */
    private boolean walked() {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        for (int y = 1; y >= -1 && open.isEmpty(); y--) if (stands(start.above(y))) open.add(start.above(y));
        seen.addAll(open);
        while (!open.isEmpty() && seen.size() < ENOUGH) {
            BlockPos at = open.poll();
            for (Direction d : Direction.Plane.HORIZONTAL) for (int y = 1; y >= -1; y--) {
                BlockPos to = at.relative(d).above(y);
                if (!stands(to) || !free(y > 0 ? at.above(2) : to.above(1 - y))) continue;
                if (seen.add(to)) open.add(to);
                break;
            }
        }
        return seen.size() >= ENOUGH;
    }

    /** Where the open land lies round about: columns one can walk between, and enough of them. Says no if there is none. */
    private boolean survey() {
        int[] high = new int[SIDE * SIDE];
        for (int i = 0; i < high.length; i++) {
            int x = start.getX() + i % SIDE - REACH, z = start.getZ() + i / SIDE - REACH, g = b.ground(x, z, NONE);
            high[i] = g == NONE || !stands(new BlockPos(x, g + 1, z)) ? NONE : g + 1;
        }
        Arrays.fill(land, NONE);
        boolean[] seen = new boolean[high.length];
        boolean any = false;
        for (int i = 0; i < high.length; i++) {
            if (seen[i] || high[i] == NONE) continue;
            ArrayDeque<Integer> open = new ArrayDeque<>();
            Set<Integer> all = new HashSet<>();
            open.add(i);
            seen[i] = true;
            while (!open.isEmpty()) {
                int at = open.poll();
                all.add(at);
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    int x = at % SIDE + d.getStepX(), z = at / SIDE + d.getStepZ(), to = z * SIDE + x;
                    if (x < 0 || z < 0 || x >= SIDE || z >= SIDE || seen[to] || high[to] == NONE || Math.abs(high[to] - high[at]) > 1) continue;
                    seen[to] = true;
                    open.add(to);
                }
            }
            if (all.size() < ENOUGH) continue;
            any = true;
            for (int k : all) land[k] = high[k];
        }
        return any;
    }

    // ---- the way
    private Step search(Direction out) {
        int first = price(start, false);
        if (first < 0) return null;
        PriorityQueue<Step> open = new PriorityQueue<>(Comparator.comparingInt(Step::cost));
        Map<BlockPos, Integer> best = new HashMap<>();
        open.add(new Step(start, null, first));
        best.put(start, first);
        while (!open.isEmpty()) {
            Step s = open.poll();
            if (s.cost > best.get(s.feet)) continue;
            if (s.from != null && land(s.feet) == s.feet.getY()) return s;
            for (Direction d : Direction.Plane.HORIZONTAL) for (int y = -1; y <= 1; y++) {
                if (s.from == null && (d == out.getOpposite() || y > 0)) continue;
                BlockPos to = s.feet.relative(d).above(y);
                int more = price(to, y != 0);
                if (more < 0 || Math.max(Math.abs(to.getX() - start.getX()), Math.abs(to.getZ() - start.getZ())) > REACH) continue;
                int cost = s.cost + more;
                if (cost >= best.getOrDefault(to, 200) || crosses(s, to)) continue;
                best.put(to, cost);
                open.add(new Step(to, s, cost));
            }
        }
        return null;
    }

    /** Whether the way would come back here above or below itself: one of the two would then run through the footing of the other. */
    private static boolean crosses(Step way, BlockPos to) {
        for (Step s = way; s != null; s = s.from) if (s.feet.getX() == to.getX() && s.feet.getZ() == to.getZ() && Math.abs(s.feet.getY() - to.getY()) < 7) return true;
        return false;
    }

    private int land(BlockPos feet) {
        return land[(feet.getZ() - start.getZ() + REACH) * SIDE + feet.getX() - start.getX() + REACH];
    }

    /** What it takes to stand here, or -1 where somebody has built something. */
    private int price(BlockPos feet, boolean slope) {
        if (!b.reach(feet)) return -1;
        int cost = slope ? 2 : 1;
        for (int k = 0; k < 3; k++) {
            BlockState s = b.get(feet.above(k));
            if (free(feet.above(k))) continue;
            if (!wild(s)) return -1;
            cost += 2;
        }
        BlockState under = b.get(feet.below());
        if (FeatureUtil.isOpen(under)) {
            for (int k = 2; k <= 5; k++) {                                                                        // not over the way from another door, nor down through it
                BlockState low = b.get(feet.below(k));
                if (FeatureUtil.isOpen(low)) continue;
                if (!wild(low)) return -1;
                break;
            }
            cost += 3;
        }
        else if (!under.isFaceSturdy(b.level(), feet.below(), Direction.UP) && !under.getFluidState().isEmpty()) cost += 4;
        return cost;
    }

    private static boolean wild(BlockState s) {
        return DeadZone.soil(s) || FeatureUtil.isFoliage(s) || Chasm.natural(s) || s.is(BlockTags.SNOW);
    }
}
