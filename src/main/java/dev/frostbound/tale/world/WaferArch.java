package dev.frostbound.tale.world;

import dev.frostbound.registry.ModBlocks;
import dev.frostbound.worldgen.FrostboundBiomes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The colossal arches of the badlands: grown wafer, five to seven blocks wide, from one rim of the canyon to the other, twenty and more blocks above the caramel. Somebody has bitten into a few of them. */
final class WaferArch {
    private static final int CELL = 112, TOP = 104;
    /** What {@link Settlement.Site#lie} holds: how far off the cliffs stand on either side down by the river, and how far off the rims. */
    private static final int NEAR_FOOT = 0, FAR_FOOT = 1, NEAR_RIM = 2, FAR_RIM = 3, BITTEN = 4;

    private WaferArch() {}

    // ------------------------------------------------------------------------- where it stands
    private static Settlement.Site fit(Settlement.Land land, int x, int z, long seed) {
        BlockPos mid = Praline.river(land.state(), x, z);
        if (mid == null || Math.floorDiv(mid.getX(), CELL) != Math.floorDiv(x, CELL) || Math.floorDiv(mid.getZ(), CELL) != Math.floorDiv(z, CELL)) return null;             // that belongs to the neighbour
        if (Math.abs(Math.floorMod(mid.getX(), CELL) - CELL / 2) > 42 || Math.abs(Math.floorMod(mid.getZ(), CELL) - CELL / 2) > 42 || !land.is(mid.getX(), mid.getZ(), FrostboundBiomes.PRALINE_CARAMEL_BADLANDS)) return null;
        double[] g = Praline.slope(land.state(), mid.getX(), mid.getZ());
        double most = Math.max(Math.abs(g[0]), Math.abs(g[1]));
        if (most / Math.hypot(g[0], g[1]) < (land.last() ? 0.80 : 0.93)) return null;
        Direction front = Math.abs(g[0]) > Math.abs(g[1]) ? g[0] > 0 ? Direction.EAST : Direction.WEST : g[1] > 0 ? Direction.SOUTH : Direction.NORTH;
        Settlement.Site s = new Settlement.Site(mid.atY(TOP), front, new int[5], seed);
        for (int side = 0; side < 2; side++) {
            int way = side == 0 ? -1 : 1, foot = 0, rim = 0;
            for (int v = 14; v <= 54 && rim == 0; v++) {
                BlockPos q = s.at(0, way * v, 0);
                if (foot == 0 && land.roughly(q.getX(), 80, q.getZ())) foot = v;
                if (land.roughly(q.getX(), TOP - 2, q.getZ())) rim = v;
            }
            if (rim == 0 || foot > 36 || rim - foot > 18) return null;
            for (int u = -5; u <= 5; u += 5) {                                                             // it wants solid ground to stand on, not the mouth of a slot
                BlockPos q = s.at(u, way * (rim + 5), 0);
                if (!land.roughly(q.getX(), TOP - 4, q.getZ()) || !land.is(q.getX(), q.getZ(), FrostboundBiomes.PRALINE_CARAMEL_BADLANDS)) return null;
            }
            s.lie()[side] = foot;
            s.lie()[NEAR_RIM + side] = rim;
        }
        if (land.height(mid.getX(), mid.getZ()) > CocoaValley.LEVEL + 4) return null;
        Settlement.Site town = Settlement.near(land.level(), AlmondGulch.TOWN.kind, mid.getX(), mid.getZ(), 80);       // not over the roofs of the town, but gladly at the end of its street
        if (town != null && Math.abs(town.u(mid.getX(), mid.getZ())) < 66 && Math.abs(town.v(mid.getX(), mid.getZ())) < 60) return null;
        s.lie()[BITTEN] = Math.floorMod(seed, 3) == 0 ? 1 : 0;
        return s;
    }

    private static Town.Lot[] plan(Settlement.Site s) {
        List<Town.Lot> lots = new ArrayList<>();
        for (int k = Math.floorDiv(-s.lie()[NEAR_RIM] - 4, 8); k <= Math.floorDiv(s.lie()[FAR_RIM] + 4, 8) + 1; k++) lots.add(new Town.Lot(0, k * 8, 8, WaferArch::stretch, true));
        return lots.toArray(Town.Lot[]::new);
    }

    static final Town TOWN = new Town(new Settlement.Kind(FrostboundBiomes.PRALINE_CARAMEL_BADLANDS, CELL, 64, 80, 1.0, 9106, WaferArch::fit), 60,
        b -> Blocks.COARSE_DIRT.defaultBlockState(), () -> Blocks.SPRUCE_FENCE, () -> Blocks.LANTERN, WaferArch::plan);

    // ------------------------------------------------------------------------- the arch
    private static double hash(Settlement.Site s, int a, int b, int c) {
        long h = s.seed() ^ a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL ^ c * 0x165667B19E3779F9L;
        h = (h ^ h >>> 29) * 0xBF58476D1CE4E5B9L;
        return (h >>> 40) / (double) (1L << 24);
    }

    /** Eight blocks of it. All of its shape comes from the site alone, so the pieces fit. */
    private static void stretch(Plan p, Brush b, Settlement.Site s) {
        int from = s.v(p.o.getX(), p.o.getZ());
        BlockState wafer = Brush.pillar(ModBlocks.WAFER_BLOCK, p.ahead.getAxis());
        double mid = (s.lie()[FAR_FOOT] - s.lie()[NEAR_FOOT]) / 2.0, half = (s.lie()[FAR_FOOT] + s.lie()[NEAR_FOOT]) / 2.0 - 2;
        int bite = (int) Math.round(mid + half * 0.36), side = (s.seed() >> 9 & 1) == 0 ? 1 : -1;
        for (int k = -4; k <= 3; k++) {
            int v = from + k, rim = v < 0 ? s.lie()[NEAR_RIM] : s.lie()[FAR_RIM];
            if (Math.abs(v) > rim + 3) continue;
            double t = Math.abs(v - mid) / half, under = t >= 1 ? -40 : -31 + 25 * Math.sqrt(1 - t * t);         // an ellipse: its feet stand 31 blocks below the top, its crown 6
            double over = 1.2 * Math.cos(Math.clamp(t, 0, 1) * Math.PI / 2);
            for (int u = -8; u <= 8; u++) {
                double wide = 2.6 + 2.2 * t * t + (hash(s, 0, v >> 1, 0) - 0.5) * 1.1;
                int top = NONE;
                for (int y = (int) Math.round(over); y >= Math.max(-40, under); y--) {
                    double depth = under > -39 ? Math.clamp((y - under) / Math.max(1, over - under), 0, 1) : 1;
                    double here = wide + (t > 0.72 ? Math.min(2.4, (over - y) * 0.09) : 0) - (depth < 0.2 && t < 0.9 ? 0.9 : 0) + (hash(s, u >> 1, v >> 1, y >> 1) - 0.5) * 1.5;
                    if (Math.abs(u + 0.01) > here) continue;
                    if (s.lie()[BITTEN] == 1 && Math.hypot(Math.hypot(v - bite, y - over + 1), u - side * 4) < 3.3) continue;
                    BlockState now = p.get(u, k, y);
                    boolean open = Praline.soft(now);
                    if (!open && !(Praline.rock(now) && y > -8 && hash(s, u, v, y) < 0.7 && Math.abs(v) < rim + 2)) continue;
                    if (y < -30 && open && !Praline.rock(p.get(u, k, y - 1)) && b.get(p.at(u, k, y - 1)).getFluidState().isEmpty() && t < 1) continue;
                    p.put(u, k, y, wafer);
                    top = Math.max(top, y);
                }
                if (top == NONE) continue;
                double cap = hash(s, u >> 1, v >> 1, 77);
                if (p.get(u, k, top + 1).isAir()) p.put(u, k, top + 1, Plan.drift(cap < 0.45 ? 1 : cap < 0.8 ? 2 : 3));
                if (under > -29 && b.chance(0.16)) drip(p, u, k, (int) Math.ceil(under) - 2);
            }
        }
        if (s.lie()[BITTEN] == 1 && bite >= from - 4 && bite <= from + 3) Clutter.sign(b, p.at(0, bite - from, 3).below(b.isOpen(p.at(0, bite - from, 2)) ? 1 : 0), side > 0 ? p.right : p.right.getOpposite(), "praline.bite");
    }

    private static final int NONE = -99;

    /** Ice and icing on the underside. */
    private static void drip(Plan p, int u, int v, int from) {
        Brush b = p.b;
        for (int y = from; y <= from + 6; y++) {
            if (p.get(u, v, y).isAir() && p.get(u, v, y + 1).is(ModBlocks.WAFER_BLOCK)) {
                if (b.chance(0.6)) b.icicle(p.at(u, v, y), b.in(1, 4));
                else Basin.vine(b, p.at(u, v, y), b.in(1, 3));
                return;
            }
        }
    }

    static boolean build(Brush b) {
        for (Settlement.Site s : Settlement.around(b.level(), TOWN.kind, (b.at().getX() & ~15) + 8, (b.at().getZ() & ~15) + 8, 72)) TOWN.parts(b, s);
        return true;
    }

    static boolean built(Brush b, int margin) {
        for (Settlement.Site s : Settlement.around(b.level(), TOWN.kind, b.at().getX(), b.at().getZ(), 64)) {
            int v = s.v(b.at().getX(), b.at().getZ());
            if (Math.abs(s.u(b.at().getX(), b.at().getZ())) <= 7 + margin && v >= -s.lie()[NEAR_RIM] - 3 - margin && v <= s.lie()[FAR_RIM] + 3 + margin) return true;
        }
        return false;
    }
}
