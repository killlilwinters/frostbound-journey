package dev.frostbound.tale.world;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The arches that brought the water from the hills to the fountain. They run straight away from the left side of the close, further than one can see. The farther out, the more of them have
 * fallen; and wherever one is missing, the water hangs out of the end of the channel as it was falling that night.
 */
final class Aqueduct {
    private static final int NONE = Settlement.NONE, SPAN = 9, END = 372;
    /** The line it follows, and where it ends beside the close. */
    static final int LINE = -30, START = -80;

    private Aqueduct() {}

    private static double hash(Settlement.Site s, int n, int salt) {
        return DeadZone.hash(s.seed(), n, salt, 11);
    }

    private static boolean spans(Settlement.Site s, int n) {
        return n >= 0 && n < END / SPAN && hash(s, n, 101) < 0.93 - 0.66 * n * SPAN / END;
    }

    /** What is left of the pier before span {@code n}: all of it wherever something rests on it. */
    private static boolean stands(Settlement.Site s, int n) {
        return spans(s, n) || spans(s, n - 1) || n >= 0 && n <= END / SPAN && hash(s, n, 102) < 0.45;
    }

    /** Height of the channel's floor over the church's. It falls toward the town, as water wants it to. */
    private static int deck(int n) {
        return 11 + n / 7;
    }

    static void column(Brush b, Settlement.Site s, int x, int z, int u, int v) {
        int t = START - u, d = v - LINE;
        if (t < 0 || t >= END || Math.abs(d) > 3) return;
        int n = t / SPAN, at = t % SPAN, top = s.heart().getY() + deck(n);
        boolean edge = Math.abs(d) == 1;
        int g = b.ground(x, z, NONE);
        if (g == NONE || g >= top - 2 || top - g > 60) return;
        BlockPos q = new BlockPos(x, 0, z);
        Supplier<BlockState> foot = () -> Ruins.stone(b, 0, 0.6);
        if (Math.abs(d) > 1) {
            spill(b, s, q, n, at, d, g, top);
            return;
        }
        boolean whole = spans(s, n);
        if (at < 2) {                                                                                                         // a pier
            int high = stands(s, n) ? top : g + 1 + (int) (hash(s, n, 103) * 7) - (b.chance(0.4) ? 1 : 0);
            for (int y = Math.min(high, whole || spans(s, n - 1) ? top : high); y >= g - 1; y--) b.force(q.atY(y), y > g + 1 && (y - top) % 6 == 0 && edge ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Ruins.stone(b, y - g, 0.5));
            if (high == top && (whole || spans(s, n - 1))) channel(b, q, top, edge);
            else if (b.chance(0.4)) b.open(q.atY(high + 1), Plan.slab(Blocks.MOSSY_STONE_BRICK_SLAB, false));
            return;
        }
        int off = at - 5, under = top - 5 + (int) Math.round(Math.sqrt(12.6 - off * off));                                     // a round arch, three and a half blocks wide on either side
        boolean stub = !whole && (at <= 3 && stands(s, n) && spans(s, n - 1) || at >= 7 && spans(s, n + 1));
        if (whole || stub && b.chance(0.85)) {
            for (int y = under; y <= top; y++) b.force(q.atY(y), Ruins.stone(b, 3, 0.45));
            if (whole) channel(b, q, top, edge);
            if (top - g > 19) for (int y = under - 13; y <= top - 13; y++) if (y > g) b.force(q.atY(y), Ruins.stone(b, 3, 0.45));           // over a hollow there are two rows of them
            if (b.chance(whole ? 0.24 : 0.5)) b.icicle(q.atY(under - 1), b.in(1, 4));
        } else if (b.chance(0.3)) b.open(q.atY(g + 1), Ruins.rubble(b));
        spill(b, s, q, n, at, d, g, top);
    }

    private static void channel(Brush b, BlockPos q, int top, boolean edge) {
        if (!edge) b.force(q.atY(top + 1), Blocks.BLUE_ICE.defaultBlockState());
        else if (!b.chance(0.08)) {
            b.force(q.atY(top + 1), Ruins.stone(b, 3, 0.55));
            if (b.chance(0.5)) b.snow(q.atY(top + 1));
        }
    }

    /** Where the channel breaks off, a fall of ice hangs from it down to the ground, and lies there in a sheet. The water came from outside, so it is the outer end that ran out. */
    private static void spill(Brush b, Settlement.Site s, BlockPos q, int n, int at, int d, int g, int top) {
        if (spans(s, n) || !spans(s, n + 1)) return;
        double reach = Math.hypot(at - 6.4, d * 1.1);
        if (d == 0 && at == 6) {
            for (int y = top + 1; y > g; y--) b.force(q.atY(y), Blocks.BLUE_ICE.defaultBlockState());
            return;
        }
        if (at == 7 && d == 0) b.force(q.atY(top + 1), Blocks.BLUE_ICE.defaultBlockState());
        if (reach < 1.3) {
            int long1 = 3 + (int) (hash(s, n * 31 + at * 7 + d, 104) * (top - g) * 0.7), foot = 1 + (int) (hash(s, n * 31 + at * 7 + d, 105) * 3);
            for (int k = 0; k < long1; k++) if (at <= 6) b.open(q.atY(top - k), Blocks.BLUE_ICE.defaultBlockState());
            if (at <= 6) b.icicle(q.atY(top - long1), 2);
            for (int k = 1; k <= foot; k++) b.open(q.atY(g + k), Blocks.BLUE_ICE.defaultBlockState());
        } else if (reach < 3.2 && b.chance(1.25 - reach * 0.3)) b.open(q.atY(g + 1), Plan.drift(b.in(1, 2)));
    }

    /** The little house at the end of the arches, where the water was shared out. It burst. */
    static void cistern(Plan p, Settlement.Site s) {
        Brush b = p.b;
        int top = s.heart().getY() + deck(0) - p.o.getY(), high = Math.clamp(top - 1, 5, 14);
        for (int u = -4; u <= 4; u++) for (int v = -4; v <= 4; v++) {
            double r = Math.max(Math.max(Math.abs(u), Math.abs(v)), (Math.abs(u) + Math.abs(v)) * 0.72);
            if (r > 4.1) continue;
            boolean wall = r > 3;
            for (int y = high + 5; y >= 1; y--) p.clear(u, v, y);
            b.footing(p.at(u, v, 0), 9, () -> Ruins.stone(b, 0, 0.7));
            p.put(u, v, 0, wall ? Ruins.stone(b, 0, 0.7) : Blocks.MOSSY_COBBLESTONE.defaultBlockState());
            boolean burst = v > 1 && Math.abs(u) <= 2;                                                                       // toward the close
            int h = burst ? 1 + Math.abs(u) + b.in(0, 1) : high + (r > 3.6 ? 1 : 0) - (b.chance(0.25) ? 1 : 0);
            if (wall) for (int y = 1; y <= h; y++) p.put(u, v, y, y == high - 1 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Ruins.stone(b, y, 0.6));
            else for (int y = 1; y <= Math.max(1, 4 - Math.abs(u) - Math.max(v, 0)); y++) p.put(u, v, y, Blocks.BLUE_ICE);
        }
        for (int v = 4; v <= 8; v++) for (int u = -3; u <= 3; u++) if (Math.abs(u) + (v - 4) * 0.6 < 3.4) {                       // what ran out of it
            Ruins.put(p, u, v, Blocks.BLUE_ICE.defaultBlockState());
            if (v < 7 && Math.abs(u) < 2 && b.chance(0.6)) Ruins.put(p, u, v, Blocks.BLUE_ICE.defaultBlockState());
        }
        Clutter.plaque(b, p.at(3, 5, 2), p.ahead, "parish.water");
        Parish.pot(p, -3, 5, 1);
        p.finish();
    }

    static Direction toward(Settlement.Site s) {
        return s.side();
    }
}
