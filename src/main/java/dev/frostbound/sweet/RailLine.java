package dev.frostbound.sweet;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The stretch of rails a train stands on, laid end to end, so that every place on it is one number: blocks from where the train was put on the line. The engine and each of its cars keep to
 * their own number, and that is why no train can come apart, derail or stall. Rails are only read where the train comes to, one after the other, forwards or backwards.
 */
final class RailLine {
    /** One end of a rail: the way it leaves the block, and whether that is a step up. */
    record End(Direction to, boolean up) {
        static final Codec<End> CODEC = RecordCodecBuilder.create(i -> i.group(Direction.CODEC.fieldOf("to").forGetter(End::to), Codec.BOOL.fieldOf("up").forGetter(End::up)).apply(i, End::new));

        Vec3 at(BlockPos rail) {
            return new Vec3(rail.getX() + 0.5 + to.getStepX() * 0.5, rail.getY() + 0.0625 + (up ? 1 : 0), rail.getZ() + 0.5 + to.getStepZ() * 0.5);
        }

        BlockPos beyond(BlockPos rail) {
            return rail.relative(to).above(up ? 1 : 0);
        }
    }

    /** {@code dark}: no rail, but the straight way into the rock behind a tunnel's end. It is that many blocks long. */
    record Piece(BlockPos rail, End back, End front, int dark) {
        static final Codec<Piece> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("rail").forGetter(Piece::rail), End.CODEC.fieldOf("back").forGetter(Piece::back),
            End.CODEC.fieldOf("front").forGetter(Piece::front), Codec.INT.optionalFieldOf("dark", 0).forGetter(Piece::dark)).apply(i, Piece::new));

        Vec3 start() { return back.at(rail); }

        Vec3 end() { return dark == 0 ? front.at(rail) : start().add(front.to.getStepX() * dark, 0, front.to.getStepZ() * dark); }

        double length() { return start().distanceTo(end()); }
    }

    private final List<Piece> pieces = new ArrayList<>();
    /** The number of the first piece's beginning, and of the last one's end. */
    private double first, last;

    static @Nullable RailLine at(Level level, BlockPos rail, Direction heading) {
        End[] ends = ends(level, rail);
        if (ends == null) return null;
        int front = ends[1].to == heading ? 1 : ends[0].to == heading ? 0 : ends[1].to == heading.getOpposite() ? 0 : 1;
        RailLine line = new RailLine();
        line.add(new Piece(rail.immutable(), ends[1 - front], ends[front], 0));
        return line;
    }

    /** A train that comes out of the mountain: its line begins that far inside. */
    static @Nullable RailLine outOf(Level level, BlockPos rail, Direction heading, int dark) {
        RailLine line = at(level, rail, heading);
        if (line == null) return null;
        Vec3 mouth = line.pieces.getFirst().start();
        BlockPos deep = rail.relative(heading, -dark);
        line.pieces.addFirst(new Piece(deep, new End(heading.getOpposite(), false), new End(heading, false), dark));
        line.first = -line.pieces.getFirst().start().distanceTo(mouth);
        return line;
    }

    RailLine() {}

    RailLine(double first, List<Piece> pieces) {
        this.first = this.last = first;
        pieces.forEach(this::add);
    }

    private void add(Piece p) {
        pieces.add(p);
        last += p.length();
    }

    double first() { return first; }

    double last() { return last; }

    List<Piece> pieces() { return pieces; }

    // ------------------------------------------------------------------------- finding the way
    private static End @Nullable [] ends(Level level, BlockPos rail) {
        BlockState s = level.getBlockState(rail);
        if (!(s.getBlock() instanceof BaseRailBlock block)) return null;
        RailShape shape = block.getRailShape(s, level, rail, null);
        return switch (shape) {
            case NORTH_SOUTH -> two(Direction.NORTH, false, Direction.SOUTH, false);
            case EAST_WEST -> two(Direction.WEST, false, Direction.EAST, false);
            case ASCENDING_EAST -> two(Direction.WEST, false, Direction.EAST, true);
            case ASCENDING_WEST -> two(Direction.EAST, false, Direction.WEST, true);
            case ASCENDING_NORTH -> two(Direction.SOUTH, false, Direction.NORTH, true);
            case ASCENDING_SOUTH -> two(Direction.NORTH, false, Direction.SOUTH, true);
            case SOUTH_EAST -> two(Direction.SOUTH, false, Direction.EAST, false);
            case SOUTH_WEST -> two(Direction.SOUTH, false, Direction.WEST, false);
            case NORTH_WEST -> two(Direction.NORTH, false, Direction.WEST, false);
            case NORTH_EAST -> two(Direction.NORTH, false, Direction.EAST, false);
        };
    }

    private static End[] two(Direction a, boolean aUp, Direction b, boolean bUp) {
        return new End[] {new End(a, aUp), new End(b, bUp)};
    }

    /** The rail one comes to on leaving another by this end, turned so that its back is where one comes in. */
    private static @Nullable Piece next(Level level, BlockPos rail, End by) {
        BlockPos q = by.beyond(rail);
        if (!level.isLoaded(q)) return null;
        Direction in = by.to.getOpposite();
        for (int down = 0; down <= 1; down++) {
            BlockPos r = q.below(down);
            End[] ends = ends(level, r);
            if (ends == null) continue;
            for (int k = 0; k < 2; k++) if (ends[k].to == in && ends[k].up == (down == 1)) return new Piece(r, ends[k], ends[1 - k], 0);
            if (down == 0 && !ends[0].up && !ends[1].up && ends[0].to == ends[1].to.getOpposite()) return new Piece(r, new End(in, false), new End(by.to, false), 0);      // a crossing: straight over it
        }
        return null;
    }

    /** One more rail in front. False where the line ends. A train of the timetable goes on into the dark where the line ends at a tunnel portal; for all others that is the end. */
    boolean ahead(Level level, boolean through) {
        Piece p = pieces.getLast();
        if (p.dark > 0) return false;
        Piece n = next(level, p.rail, p.front);
        if (n == null && through && level.getBlockState(p.front.beyond(p.rail)).is(SweetBlocks.RAIL_PORTAL)) n = new Piece(p.front.beyond(p.rail), new End(p.front.to.getOpposite(), false), new End(p.front.to, false), RailPortalBlock.DEEP);
        if (n == null) return false;
        add(n);
        return true;
    }

    /** One more rail behind, for a train that has to back up. */
    boolean behind(Level level) {
        Piece p = pieces.getFirst();
        if (p.dark > 0) return false;
        Piece n = next(level, p.rail, p.back);
        if (n == null) return false;
        n = new Piece(n.rail, n.front, n.back, 0);
        pieces.addFirst(n);
        first -= n.length();
        return true;
    }

    /** Whether the line only seems to end here, because what comes next has not been loaded. */
    boolean unseen(Level level, boolean ahead) {
        Piece p = ahead ? pieces.getLast() : pieces.getFirst();
        return p.dark == 0 && !level.isLoaded((ahead ? p.front : p.back).beyond(p.rail));
    }

    /** Forgets what lies further off than this. */
    void keep(double from, double to) {
        while (pieces.size() > 1 && first + pieces.getFirst().length() < from) first += pieces.removeFirst().length();
        while (pieces.size() > 1 && last - pieces.getLast().length() > to) last -= pieces.removeLast().length();
    }

    // ------------------------------------------------------------------------- where things are
    Vec3 at(double s) {
        double here = first;
        for (Piece p : pieces) {
            double long_ = p.length();
            if (s <= here + long_ || p == pieces.getLast()) return p.start().lerp(p.end(), Math.clamp((s - here) / long_, 0, 1));
            here += long_;
        }
        return Vec3.ZERO;
    }

    @Nullable Piece piece(double s) {
        double here = first;
        for (Piece p : pieces) {
            here += p.length();
            if (s <= here) return p;
        }
        return null;
    }

    /** Where the mountain begins: beyond this number in front, or before it behind, a train is out of the world. */
    double exit() { return pieces.getLast().dark > 0 ? last - pieces.getLast().length() : Double.POSITIVE_INFINITY; }

    double entrance() { return pieces.getFirst().dark > 0 ? first + pieces.getFirst().length() : Double.NEGATIVE_INFINITY; }
}
