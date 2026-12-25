package dev.frostbound.raid;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/**
 * The way a warband takes. It is laid from the middle of the village outward over ground one can walk on, on a grid of two blocks, and it begins as far away as somebody still has the land awake. So the
 * Legion comes up the canyon and through the gate, and neither over a cliff nor out of the river.
 */
final class WarRoute {
    private static final int R = 52, N = 2 * R + 1, NONE = Integer.MIN_VALUE;

    private WarRoute() {}

    /** Waypoints eight blocks apart, the muster ground first and the middle of the village last. Null if one cannot get there from anywhere. */
    static @Nullable List<BlockPos> find(ServerLevel level, BlockPos centre, int nearest, RandomSource random) {
        int[] high = new int[N * N], from = new int[N * N];
        double[] walk = new double[N * N];
        Arrays.fill(walk, 1e9);
        for (int i = 0; i < N; i++) for (int j = 0; j < N; j++) high[i * N + j] = ground(level, centre.getX() + 2 * (i - R), centre.getZ() + 2 * (j - R), centre.getY());
        PriorityQueue<double[]> next = new PriorityQueue<>((a, b) -> Double.compare(a[0], b[0]));
        for (int i = R - 5; i <= R + 5; i++) for (int j = R - 5; j <= R + 5; j++) {                                    // whoever reaches the houses is there
            int c = i * N + j;
            if (high[c] == NONE || Math.abs(high[c] - centre.getY()) > 4) continue;
            walk[c] = 2 * Math.hypot(i - R, j - R);
            from[c] = -1;
            next.add(new double[] {walk[c], c});
        }
        while (!next.isEmpty()) {
            double[] top = next.poll();
            int c = (int) top[1], i = c / N, j = c % N;
            if (top[0] > walk[c]) continue;
            for (int di = -1; di <= 1; di++) for (int dj = -1; dj <= 1; dj++) {
                int x = i + di, z = j + dj, q = x * N + z;
                if (di == 0 && dj == 0 || x < 0 || z < 0 || x >= N || z >= N || high[q] == NONE) continue;
                int climb = high[c] - high[q];                                                                         // they come the other way
                if (climb > 2 || climb < -3) continue;
                double far = top[0] + 2 * Math.hypot(di, dj) + 1.2 * Math.abs(climb);
                if (far >= walk[q]) continue;
                walk[q] = far;
                from[q] = c;
                next.add(new double[] {far, q});
            }
        }
        int best = -1;
        double most = 0;
        for (int i = 2; i < N - 2; i++) for (int j = 2; j < N - 2; j++) {
            int c = i * N + j;
            double d = 2 * Math.hypot(i - R, j - R);
            if (walk[c] > 1e8 || d < nearest || walk[c] > 2.6 * d + 20) continue;
            int even = 0;
            for (int di = -2; di <= 2; di++) for (int dj = -2; dj <= 2; dj++) if (Math.abs(high[c] - high[(i + di) * N + j + dj]) <= 1 && walk[(i + di) * N + j + dj] < 1e8) even++;
            if (even < 18) continue;
            double worth = Math.min(d, 96) - 6 * walk[c] / d + 26 * random.nextDouble();                               // far away, and not always from the same side
            if (worth > most) {
                most = worth;
                best = c;
            }
        }
        if (best < 0) return null;
        List<BlockPos> way = new ArrayList<>();
        int step = 0;
        for (int c = best; c != -1; c = from[c], step++) if (step % 4 == 0) way.add(new BlockPos(centre.getX() + 2 * (c / N - R), high[c], centre.getZ() + 2 * (c % N - R)));
        way.add(centre);
        return way;
    }

    /** The first free block over the ground, or {@link #NONE} where nobody walks. */
    static int ground(ServerLevel level, int x, int z, int about) {
        BlockPos at = new BlockPos(x, about, z);
        if (!level.isPositionEntityTicking(at)) return NONE;
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        return y <= level.getMinY() || !level.getFluidState(at.atY(y - 1)).isEmpty() ? NONE : y;
    }
}
