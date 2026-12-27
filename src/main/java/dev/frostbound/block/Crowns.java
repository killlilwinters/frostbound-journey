package dev.frostbound.block;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

/**
 * What holds the leaves of a tree. A crown whose trunk is felled withers, the way it does in the game's own woods.
 * <ul>
 *   <li>Our own leaves ({@link DecorLeavesBlock}) stay until somebody fells a log near them. Then all those that no other log reaches wither one by one. Hedges, wreathed gates
 *       and whatever a player has placed never do.</li>
 *   <li>The game's leaves count their distance to the trunk themselves; {@link #settle} gives a tree that has just grown the right numbers. Trees that grew before that were
 *       told to stay for ever. They get their numbers when somebody begins to fell them.</li>
 * </ul>
 */
public final class Crowns {
    /** As far as the game lets a leaf be from its log. */
    static final int REACH = LeavesBlock.DECAY_DISTANCE - 1;
    /** How far from a felled log leaves may have hung on it (the oldest trees have wide boughs), and how much farther to look for the log of a neighbor. */
    private static final int HUNG = 10, BEYOND = 8;

    /** Sideways before up and down: a branch follows its bough. */
    private static final Direction[] WAYS = {Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH, Direction.DOWN, Direction.UP};

    private Crowns() {}

    public static void install(IEventBus bus) {
        bus.addListener(EventPriority.LOWEST, (BreakBlockEvent e) -> {
            if (e.getLevel() instanceof ServerLevel level && e.getState().is(BlockTags.LOGS)) felled(level, e.getPos().immutable());
        });
    }

    private static boolean leaf(BlockState s) {
        return s.getBlock() instanceof LeavesBlock || s.getBlock() instanceof DecorLeavesBlock;
    }

    /** How many steps from leaf to leaf it is from {@code roots} to every leaf within {@code far} steps. */
    private static Map<BlockPos, Integer> spread(Iterable<BlockPos> roots, int far, Predicate<BlockPos> leaf, Map<BlockPos, BlockPos> from) {
        Map<BlockPos, Integer> steps = new HashMap<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>();
        for (BlockPos p : roots) {
            steps.put(p, 0);
            next.add(p);
        }
        while (!next.isEmpty()) {
            BlockPos p = next.poll();
            int d = steps.get(p) + 1;
            if (d > far) continue;
            for (Direction way : WAYS) {
                BlockPos q = p.relative(way);
                if (steps.containsKey(q) || !leaf.test(q)) continue;
                steps.put(q, d);
                if (from != null) from.put(q, p);
                next.add(q);
            }
        }
        return steps;
    }

    /** Somebody is about to take the log at {@code felled} away. */
    static void felled(ServerLevel level, BlockPos felled) {
        Map<BlockPos, Integer> crown = spread(List.of(felled), HUNG + BEYOND, p -> level.isLoaded(p) && leaf(level.getBlockState(p)), null);
        if (crown.size() < 2) return;
        List<BlockPos> logs = new ArrayList<>();
        for (BlockPos p : crown.keySet()) for (Direction way : WAYS) {
            BlockPos q = p.relative(way);
            if (!q.equals(felled) && level.isLoaded(q) && level.getBlockState(q).is(BlockTags.LOGS)) logs.add(q);
        }
        Map<BlockPos, Integer> held = spread(logs, HUNG + 2, p -> crown.containsKey(p) && !p.equals(felled), null);
        crown.forEach((p, d) -> {
            if (d == 0 || d > HUNG) return;
            BlockState s = level.getBlockState(p);
            int other = held.getOrDefault(p, Integer.MAX_VALUE);
            if (s.getBlock() instanceof DecorLeavesBlock leaves) {
                if (leaves.withers(s) && other > Math.max(REACH, d + 2)) level.scheduleTick(p, s.getBlock(), 40 + level.getRandom().nextInt(1400));
            } else if (s.getValue(LeavesBlock.PERSISTENT) && s.getValue(LeavesBlock.DISTANCE) == LeavesBlock.DECAY_DISTANCE && Math.min(d, other) <= REACH) {
                // whoever places leaves gets the right number at once, so these have grown
                level.setBlock(p, s.setValue(LeavesBlock.PERSISTENT, false).setValue(LeavesBlock.DISTANCE, Math.min(d, other)), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        });
    }

    /** Whether a log is still within reach of the leaves at {@code pos}. */
    static boolean held(ServerLevel level, BlockPos pos) {
        for (BlockPos p : spread(List.of(pos), REACH - 1, q -> !level.isLoaded(q) || leaf(level.getBlockState(q)), null).keySet()) for (Direction way : WAYS) {
            BlockPos q = p.relative(way);
            if (!level.isLoaded(q) || level.getBlockState(q).is(BlockTags.LOGS)) return true;
        }
        return false;
    }

    /**
     * Counts for the needles of a spruce that has just grown between {@code low} and {@code high} how far each is from the trunk, so that the tree stands and withers by the rules
     * of the game. Where a bough is too wide for that, a branch goes into it, as the game's own old oaks have them. Needles of a neighbor that have their number are left alone.
     */
    public static void settle(BlockPos low, BlockPos high, Function<BlockPos, BlockState> get, BiConsumer<BlockPos, BlockState> set) {
        Set<BlockPos> logs = new LinkedHashSet<>();
        Map<BlockPos, BlockState> crown = new LinkedHashMap<>();
        for (BlockPos p : BlockPos.betweenClosed(low, high)) {
            BlockState s = get.apply(p);
            if (s == null) continue;
            if (s.is(BlockTags.LOGS)) logs.add(p.immutable());
            else if (s.getBlock() instanceof DecorLeavesBlock || s.getBlock() instanceof LeavesBlock && s.getValue(LeavesBlock.PERSISTENT)) crown.put(p.immutable(), s);
        }
        Map<BlockPos, Integer> steps;
        for (int round = 0; ; round++) {
            Map<BlockPos, BlockPos> from = new HashMap<>();
            steps = spread(logs, 2 * REACH + 8, crown::containsKey, from);
            BlockPos far = null;
            for (var e : crown.entrySet()) {
                if (e.getValue().getBlock() instanceof LeavesBlock && steps.getOrDefault(e.getKey(), 0) > (far == null ? REACH : steps.get(far))) far = e.getKey();
            }
            if (far == null || round == 80) break;
            for (int left = steps.get(far) - 1, wood = steps.get(far) - REACH; left >= 0; left--) {
                BlockPos root = from.get(far);
                if (left < wood) {
                    set.accept(far, Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,
                        root.getY() != far.getY() ? Direction.Axis.Y : root.getX() != far.getX() ? Direction.Axis.X : Direction.Axis.Z));
                    crown.remove(far);
                    logs.add(far);
                }
                far = root;
            }
        }
        // a needle at a corner of a bough touches the others only with an edge: one more between them, and it hangs on the tree
        for (var e : List.copyOf(crown.entrySet())) {
            if (steps.containsKey(e.getKey()) || !(e.getValue().getBlock() instanceof LeavesBlock)) continue;
            BlockPos link = null;
            int least = REACH - 1;
            for (Direction way : WAYS) {
                BlockPos q = e.getKey().relative(way);
                BlockState there = get.apply(q);
                if (there == null || !there.isAir()) continue;
                for (Direction on : WAYS) {
                    int d = steps.getOrDefault(q.relative(on), REACH);
                    if (d >= least) continue;
                    least = d;
                    link = q;
                }
            }
            if (link == null) continue;
            crown.put(link, e.getValue());
            steps.put(link, least + 1);
            steps.put(e.getKey(), least + 2);
        }
        for (var e : crown.entrySet()) {
            int d = steps.getOrDefault(e.getKey(), LeavesBlock.DECAY_DISTANCE);
            if (d <= REACH && e.getValue().getBlock() instanceof LeavesBlock) set.accept(e.getKey(), e.getValue().setValue(LeavesBlock.PERSISTENT, false).setValue(LeavesBlock.DISTANCE, d));
        }
    }
}
