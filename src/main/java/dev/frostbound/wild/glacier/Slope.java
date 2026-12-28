package dev.frostbound.wild.glacier;

import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A way down for penguins: a straight row of blocks, level at the top where they stand in line, then never more than one block down at a time and never up, and level again at the end for as long as it takes to stop.
 * Because no step is higher than one block they can walk up again the same way.
 *
 * <p>One slides on the edges of the steps and not into the corners between them: {@link #high}. That is the way of its whole box, which has to be past an edge before it can go down behind it; the penguin one sees is drawn
 * so much farther back that its belly runs over the edge itself.
 */
final class Slope {
    static final double ROOM = 0.8, APART = 0.95;
    private static final int REACH = 12, LONGEST = 22, TRIES = 48;
    private static final double LEAST = 3, STEP = 1.05, LEVEL = 0.3;
    /** From the middle of a block to its edge, and from there half the width of a penguin. */
    static final double WIDTH = 0.3, HALF = 0.5 + WIDTH;

    final Vec3 top, way;
    final Direction to;
    /** Ground of each block, the first {@code back} of them behind the edge, and where the last one comes to rest. */
    private final double[] ground;
    final int back;
    final double end;

    private Slope(Vec3 top, Direction to, double[] ground, int back) {
        this.top = top;
        this.to = to;
        this.way = to.getUnitVec3();
        this.ground = ground;
        this.back = back;
        this.end = ground.length - back - 1;
    }

    static @Nullable Slope find(ServerLevel level, TobogganPenguin one, int many) {
        RandomSource random = one.getRandom();
        Slope best = null;
        for (int k = 0; k < TRIES; k++) {
            double x = one.getBlockX() + 0.5 + (k == 0 ? 0 : random.nextInt(2 * REACH + 1) - REACH), z = one.getBlockZ() + 0.5 + (k == 0 ? 0 : random.nextInt(2 * REACH + 1) - REACH);
            double y = Double.NaN;
            for (int n = 0; n <= 14 && Double.isNaN(y); n++) y = Footing.ground(level, x, one.getY() + (n % 2 == 0 ? -n / 2 : (n + 1) / 2), z, 0, 0);     // what is nearest to its own height, not the roof over it
            if (Double.isNaN(y)) continue;
            for (Direction to : Direction.Plane.HORIZONTAL) {
                Slope slope = from(level, new Vec3(x, y, z), to, many);
                if (slope != null && (best == null || slope.fall() > best.fall())) best = slope;
            }
            if (best != null && best.fall() > 6) break;
        }
        return best;
    }

    /** The slope that begins here, or null. */
    static @Nullable Slope from(ServerLevel level, Vec3 top, Direction to, int many) {
        Vec3 way = to.getUnitVec3();
        int back = (int) Math.ceil((many - 1) * ROOM), rest = (int) Math.ceil((many - 1) * APART) + 1, flat = 0;
        double[] all = new double[back + LONGEST];
        all[back] = top.y;
        double y = top.y;
        for (int k = 1; k < LONGEST; k++) {                                                                       // down first: that is where most places are no good
            double next = Footing.ground(level, top.x + way.x * k, y, top.z + way.z * k, 1, 2);
            if (Double.isNaN(next) || next > y + 0.05 && k < 3 || next > y + LEVEL || y - next > STEP) return null;
            if (k == 2 && top.y - next < 0.5) return null;                                                        // the edge has to be here
            flat = Math.abs(next - y) <= LEVEL ? flat + 1 : 0;
            all[back + k] = y = next;
            if (top.y - y < LEAST) {
                if (flat > 3) return null;
                continue;
            }
            if (flat < rest) continue;
            for (int b = 1; b <= back; b++) {
                double behind = Footing.ground(level, top.x - way.x * b, top.y, top.z - way.z * b, 1, 1);
                if (Double.isNaN(behind) || Math.abs(behind - all[back - b + 1]) > LEVEL) return null;
                all[back - b] = behind;
            }
            return new Slope(top, to, Arrays.copyOf(all, back + k + 1), back);
        }
        return null;
    }

    double fall() { return ground[back] - ground[ground.length - 1]; }

    /** How high somebody lies who has come so far. */
    double high(double s) {
        double y = -1.0E9;
        int at = (int) Math.round(s) + back;
        for (int k = Math.max(0, at - 3); k <= Math.min(ground.length - 1, at + 1); k++) {
            double off = s - (k - back);
            if (off >= -HALF) y = Math.max(y, ground[k] - Math.max(0, off - HALF));
        }
        return y < -1.0E8 ? ground[Math.clamp(at, 0, ground.length - 1)] : y;
    }

    Vec3 at(double s) { return new Vec3(top.x + way.x * s, high(s), top.z + way.z * s); }

    /** Is it still as it was? Somebody may have built something there while they were being polite. */
    boolean stands(ServerLevel level) {
        for (int k = 0; k < ground.length; k++) {
            double x = top.x + way.x * (k - back), z = top.z + way.z * (k - back);
            if (!(Math.abs(Footing.ground(level, x, ground[k], z, 1, 1) - ground[k]) < 0.6)) return false;
        }
        return true;
    }

    BlockPos foot() { return BlockPos.containing(at(end)); }
}
