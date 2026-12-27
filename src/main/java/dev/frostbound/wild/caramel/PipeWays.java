package dev.frostbound.wild.caramel;

import dev.frostbound.sweet.GlassPipeBlock;
import dev.frostbound.sweet.PipeContents;
import dev.frostbound.sweet.PipeNet;
import dev.frostbound.wild.tinsel.Footing;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Where one gets into the pipes, where one gets out again, and what lies between: only what really hangs together, block by block, and only where the world is loaded. */
final class PipeWays {
    /** So many blocks of pipe are looked at, no more; and a way has at least so many. */
    private static final int MOST = 500, LONGEST = 64, SHORTEST = 4;
    /** How far from where it went in it may come out: whoever has watched the one is to see the other. */
    private static final int ASIDE = 20, UP_OR_DOWN = 8;

    private PipeWays() {}

    /** An opening: the side of a copper fitting, or the end of a glass pipe, with firm ground before it to stand on. */
    record Hatch(BlockPos pipe, Direction side) {
        BlockPos before() { return pipe.relative(side); }
        Vec3 spot() { return Vec3.atBottomCenterOf(before()); }
        /** Half a block up in the middle of the pipe. */
        Vec3 mouth() { return Vec3.atCenterOf(pipe); }
        Vec3 away() { return spot().add(side.getStepX() * 8, 0, side.getStepZ() * 8); }
        /** So many steps back from it. */
        BlockPos back(int steps) { return before().relative(side, steps); }

        boolean opens(LevelReader level) {
            if (!loaded(level, pipe) || !loaded(level, before())) return false;
            BlockState state = level.getBlockState(pipe);
            if (!PipeNet.joins(state) || state.getBlock() instanceof GlassPipeBlock && (state.getValue(GlassPipeBlock.ARMS.get(side)) || !state.getValue(GlassPipeBlock.ARMS.get(side.getOpposite())))) return false;
            return firm(level, before());
        }

        boolean isGlass(BlockGetter level) { return level.getBlockState(pipe).getBlock() instanceof GlassPipeBlock; }
    }

    private static boolean loaded(LevelReader level, BlockPos at) { return level.hasChunk(at.getX() >> 4, at.getZ() >> 4); }

    /** Ground, and not the top of another pipe: those lead out over the gorge. */
    static boolean firm(BlockGetter level, BlockPos at) { return Footing.stands(level, at, 1) && !PipeNet.joins(level.getBlockState(at.below())); }

    static List<Hatch> hatches(LevelReader level, BlockPos around, int far, int most) {
        List<Hatch> found = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(around.offset(-far, -2, -far), around.offset(far, 2, far))) {
            if (!level.hasChunk(p.getX() >> 4, p.getZ() >> 4) || !PipeNet.joins(level.getBlockState(p))) continue;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                Hatch one = new Hatch(p.immutable(), side);
                if (one.opens(level)) found.add(one);
                if (found.size() >= most) return found;
            }
        }
        found.sort(Comparator.comparingDouble(h -> h.before().distSqr(around)));
        return found;
    }

    /** Can one get from this block into the next? Both have to be open toward each other. */
    static boolean open(LevelReader level, BlockPos from, Direction way) {
        BlockPos to = from.relative(way);
        return loaded(level, from) && loaded(level, to) && arm(level.getBlockState(from), way) && arm(level.getBlockState(to), way.getOpposite());
    }

    private static boolean arm(BlockState state, Direction way) { return PipeNet.joins(state) && (!(state.getBlock() instanceof GlassPipeBlock) || state.getValue(GlassPipeBlock.ARMS.get(way))); }

    /**
     * @param in where it goes in
     * @param out where it comes out
     * @param blocks every block of pipe between them, the first and the last one too
     */
    record Way(Hatch in, Hatch out, List<BlockPos> blocks) {
        Way back() {
            List<BlockPos> other = new ArrayList<>(blocks);
            Collections.reverse(other);
            return new Way(out, in, other);
        }

        /** What one is covered with after that, or EMPTY. */
        PipeContents stuff(BlockGetter level) {
            PipeContents last = PipeContents.EMPTY;
            for (BlockPos p : blocks) {
                PipeContents here = PipeNet.contents(level.getBlockState(p));
                if (here != PipeContents.EMPTY && here != PipeContents.STEAM) last = here;
            }
            return last;
        }
    }

    /** Every way from here to another opening: first those where somebody else can stand before it to receive whoever comes out, and of these the long ones. */
    static List<Way> ways(LevelReader level, Hatch in) {
        List<Way> found = new ArrayList<>();
        if (!in.opens(level)) return found;
        Map<BlockPos, BlockPos> before = new HashMap<>();
        Map<BlockPos, Integer> steps = new HashMap<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>();
        next.add(in.pipe());
        steps.put(in.pipe(), 1);
        while (!next.isEmpty() && steps.size() < MOST) {
            BlockPos at = next.remove();
            int far = steps.get(at);
            if (far >= SHORTEST) for (Direction side : Direction.Plane.HORIZONTAL) {
                Hatch out = new Hatch(at, side);
                BlockPos spot = out.before();
                if (Math.max(Math.abs(spot.getX() - in.pipe().getX()), Math.abs(spot.getZ() - in.pipe().getZ())) > ASIDE || Math.abs(spot.getY() - in.pipe().getY()) > UP_OR_DOWN || spot.closerThan(in.before(), 2) || !out.opens(level)) continue;
                List<BlockPos> blocks = new ArrayList<>();
                for (@Nullable BlockPos p = at; p != null; p = before.get(p)) blocks.add(p);
                Collections.reverse(blocks);
                found.add(new Way(in, out, blocks));
            }
            if (far >= LONGEST) continue;
            for (Direction way : Direction.values()) {
                BlockPos to = at.relative(way);
                if (steps.containsKey(to) || !open(level, at, way)) continue;
                steps.put(to, far + 1);
                before.put(to, at);
                next.add(to);
            }
        }
        found.sort(Comparator.<Way>comparingInt(w -> firm(level, w.out().back(1)) ? 0 : 1).thenComparingInt(w -> -Math.min(24, w.blocks().size())));
        return found;
    }
}
