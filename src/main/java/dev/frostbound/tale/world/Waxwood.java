package dev.frostbound.tale.world;

import dev.frostbound.tale.CandleBlocks;
import dev.frostbound.tale.WaxDripBlock;
import dev.frostbound.tale.WickFlameBlock;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The landmarks of the Candlelit Waxwood. */
final class Waxwood {
    private static final Supplier<? extends Block> WAX = CandleBlocks.BEESWAX_PILLAR_BLOCK, RED = CandleBlocks.CRIMSON_WAX_BLOCK, GOLD = CandleBlocks.GOLDEN_WAX_BLOCK,
            TAPERS = CandleBlocks.TAPER_CANDLE_SAPLING, PUDDLE = CandleBlocks.MOLTEN_WAX_PUDDLE;
    private static final int NONE = Integer.MIN_VALUE;

    private Waxwood() {}

    // ------------------------------------------------------------------------- the great candles
    static boolean pillar(Brush b) {
        int wide = b.chance(0.3) ? 4 : b.chance(0.35) ? 2 : 3;
        return candle(b, b.at(), wide, wide == 2 ? b.in(7, 12) : wide == 3 ? b.in(10, 17) : b.in(14, 21), b.chance(0.14) ? RED : WAX);
    }

    /**
     * A trunk of wax on a spreading foot. Round its top the wax has run over: the rim stands out by one block and hangs down in ridges of all lengths,
     * each with a drop or tongues at its end, and on top burns a fire as wide as the trunk.
     */
    private static boolean candle(Brush b, BlockPos corner, int wide, int h, Supplier<? extends Block> wax) {
        BlockPos from = corner.offset(-(wide - 1) / 2, 0, -(wide - 1) / 2);
        int low = corner.getY(), high = low;
        for (int x = -1; x <= wide; x++) for (int z = -1; z <= wide; z++) {
            int y = b.ground(from.getX() + x, from.getZ() + z, NONE);
            if (y == NONE) return false;
            low = Math.min(low, y);
            high = Math.max(high, y);
            for (int up = 4; up <= h + 3; up += 2) if (!b.isOpen(from.offset(x, up, z))) return false;
        }
        if (high - low > 4) return false;
        BlockState body = Brush.pillar(wax, Direction.Axis.Y);
        for (int x = 0; x < wide; x++) for (int z = 0; z < wide; z++) {
            b.footing(from.offset(x, 0, z), 6, () -> body);
            for (int y = 0; y <= h; y++) b.force(from.offset(x, y, z), body);
        }
        double lump = b.turn();
        for (int x = -1; x <= wide; x++) for (int z = -1; z <= wide; z++) {
            boolean ex = x == -1 || x == wide, ez = z == -1 || z == wide;
            if (!ex && !ez) continue;
            boolean corners = ex && ez;
            double a = Math.atan2(z - (wide - 1) / 2.0, x - (wide - 1) / 2.0), bulge = 0.5 + 0.5 * Math.sin(a * 2 + lump);
            BlockPos column = from.offset(x, 0, z);
            Direction in = x == -1 ? Direction.EAST : x == wide ? Direction.WEST : z == -1 ? Direction.SOUTH : Direction.NORTH;
            // the ridge that ran over the rim
            int run = corners ? (b.chance(0.45) ? b.in(1, 3) : 0) : (int) Math.round(h * (0.10 + 0.30 * bulge * b.random().nextDouble())) + (b.chance(0.85) ? 1 : 0);
            int rim = h - (b.chance(0.3) ? 1 : 0);
            for (int y = 0; y < run; y++) b.open(column.above(rim - y), body);
            BlockPos end = column.above(rim - run);
            if (run > 0) {
                if (corners || b.chance(0.55)) drop(b, end, b.in(1, 2));
                else sheet(b, end, in, b.in(1, 3));
            } else if (!corners) {
                sheet(b, end, in, b.in(2, 5));
            }
            // the foot
            int foot = corners ? (b.chance(0.4) ? 1 : 0) : (int) Math.round(bulge * h * 0.22 + b.random().nextDouble());
            int g = b.ground(column.getX(), column.getZ(), from.getY()) - from.getY();
            for (int y = Math.min(0, g); y <= foot; y++) if (foot > 0) b.open(column.above(y), body);
            if (foot > 0) b.footing(column.above(Math.min(0, g)), 5, () -> body);
        }
        flames(b, from, wide, h);
        ivy(b, from, wide, h);
        skirt(b, corner, wide);
        return true;
    }

    private static void drop(Brush b, BlockPos top, int length) {
        BlockState drip = CandleBlocks.DRIPPING_WAX_OVERHANG.get().defaultBlockState().setValue(WaxDripBlock.FACING, Direction.UP);
        int room = 0;
        while (room < length && b.get(top.below(room)).isAir()) room++;
        for (int k = 0; k < room; k++) b.open(top.below(k), drip.setValue(WaxDripBlock.TIP, k == room - 1));
    }

    private static void sheet(Brush b, BlockPos top, Direction wall, int length) {
        BlockState drip = CandleBlocks.DRIPPING_WAX_OVERHANG.get().defaultBlockState().setValue(WaxDripBlock.FACING, wall);
        int room = 0;
        while (room < length && b.get(top.below(room)).isAir() && b.get(top.below(room).relative(wall)).canOcclude()) room++;
        for (int k = 0; k < room; k++) b.open(top.below(k), drip.setValue(WaxDripBlock.TIP, k == room - 1));
    }

    private static void flames(Brush b, BlockPos from, int wide, int h) {
        BlockState tip = CandleBlocks.GIANT_WICK_FLAME.get().defaultBlockState(), heart = tip.setValue(WickFlameBlock.TIP, false);
        int peak = wide > 2 ? 3 : 2, lean = b.random().nextInt(2);
        for (int x = 0; x < wide; x++) for (int z = 0; z < wide; z++) {
            boolean edge = wide > 2 && (x == 0 || z == 0 || x == wide - 1 || z == wide - 1), corner = wide > 2 && (x == 0 || x == wide - 1) && (z == 0 || z == wide - 1);
            if (corner && b.chance(0.6)) continue;
            // highest in the middle, so that the whole fire comes to a point
            int high = wide <= 2 ? wide == 1 || (x + z) % 2 == lean ? peak : 1 : corner ? 1 : edge ? b.in(1, 2) : peak;
            for (int k = 0; k < high; k++) b.open(from.offset(x, h + 1 + k, z), k == high - 1 ? tip : heart);
        }
    }

    /** Holly climbs one or two sides of the trunk, thicker toward the ground. */
    private static void ivy(Brush b, BlockPos from, int wide, int h) {
        int sides = b.in(1, 2);
        Direction d = b.side();
        for (int k = 0; k < sides; k++, d = d.getClockWise()) {
            Direction wall = d.getOpposite();
            BlockState vine = CandleBlocks.HOLLY_VINES.get().defaultBlockState().setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(wall), true);
            for (int v = 0; v < wide; v++) {
                BlockPos column = d.getAxis() == Direction.Axis.X ? from.offset(d == Direction.EAST ? wide - 1 : 0, 0, v) : from.offset(v, 0, d == Direction.SOUTH ? wide - 1 : 0);
                int top = (int) (h * (0.25 + 0.5 * b.random().nextDouble()));
                for (int y = 1; y <= top; y++) for (int out = 1; out <= 3; out++) {
                    BlockPos p = column.relative(d, out).above(y);
                    if (b.get(p).isAir() && b.get(p.relative(wall)).canOcclude()) {
                        if (y < top - 2 || b.chance(0.6)) b.open(p, vine);
                        break;
                    }
                }
            }
        }
    }

    /** Hardened golden wax round the foot, in steps, then puddles that are still soft, and small candles where a drop has fallen. */
    private static void skirt(Brush b, BlockPos c, int wide) {
        double lump = b.turn();
        int reach = wide / 2 + 4;
        for (int x = -reach; x <= reach; x++) for (int z = -reach; z <= reach; z++) {
            double a = Math.atan2(z, x), far = Math.sqrt(x * x + z * z) - wide / 2.0, edge = 1.5 + 1.1 * Math.sin(a * 3 + lump) + 0.5 * Math.sin(a * 5 - lump);
            if (far < 0) continue;
            int y = b.ground(c.getX() + x, c.getZ() + z, NONE);
            if (y == NONE || Math.abs(y - c.getY()) > 4) continue;
            BlockPos g = new BlockPos(c.getX() + x, y, c.getZ() + z);
            if (!b.get(g.above()).isAir()) continue;
            if (far < edge) {
                b.force(g, GOLD);
                double k = b.random().nextDouble();
                if (far < 1.2 && k < 0.22) b.open(g.above(), GOLD);
                else if (k < 0.42) b.open(g.above(), CandleBlocks.GOLDEN_WAX_SLAB);
                else if (k < 0.60) b.open(g.above(), Brush.stairs(CandleBlocks.GOLDEN_WAX_STAIRS, Direction.getNearest(-x, 0, -z, Direction.NORTH), false));
                else if (k < 0.72) b.open(g.above(), TAPERS);
            } else if (far < edge + 1.6) {
                double k = b.random().nextDouble();
                if (k < 0.34) b.open(g.above(), PUDDLE);
                else if (k < 0.46) b.open(g.above(), TAPERS);
            }
        }
    }

    // ------------------------------------------------------------------------- groves
    /** A pool of golden wax with candles all round it: a place to spend the night. Some keep a crate sealed with wax. */
    static boolean grove(Brush b) {
        if (b.unevenness(4) > 3) return false;
        BlockPos c = b.at();
        double r = 2.4 + b.random().nextDouble() * 1.2;
        int e = (int) Math.ceil(r + 3);
        for (int x = -e; x <= e; x++) for (int z = -e; z <= e; z++) {
            double far = Math.sqrt(x * x + z * z) + b.random().nextDouble() * 0.7;
            int y = b.ground(c.getX() + x, c.getZ() + z, NONE);
            if (y == NONE || Math.abs(y - c.getY()) > 2) continue;
            BlockPos g = new BlockPos(c.getX() + x, y, c.getZ() + z);
            if (!b.isOpen(g.above())) continue;
            if (far < r) {
                b.force(g, GOLD);
                b.force(g.above(), far < r - 1.2 ? PUDDLE.get().defaultBlockState() : Brush.AIR);
            } else if (far < r + 1.1) {
                b.force(g, b.any(GOLD.get(), Blocks.PODZOL, GOLD.get()).defaultBlockState());
                if (b.chance(0.5)) b.force(g.above(), TAPERS);
            } else if (far < r + 2.6 && b.chance(0.14)) {
                b.force(g.above(), TAPERS);
            }
        }
        if (b.chance(0.3)) Town.animal(b, c.offset(b.in(-1, 1), 0, (int) Math.round(r + 2)).atY(b.ground(c.getX(), c.getZ() + (int) Math.round(r + 2), c.getY()) + 1), dev.frostbound.entity.ModEntities.TALLOW_MIMIC.get());
        int stumps = b.in(2, 4);
        double turn = b.turn();
        for (int k = 0; k < stumps; k++) {                                                   // candles as tall as a man
            double a = turn + k * 2 * Math.PI / stumps + b.random().nextDouble() * 0.6;
            BlockPos p = c.offset((int) Math.round(Math.cos(a) * (r + 1)), 0, (int) Math.round(Math.sin(a) * (r + 1)));
            int y = b.ground(p.getX(), p.getZ(), NONE), h = b.in(2, 4);
            if (y == NONE) continue;
            p = p.atY(y);
            for (int q = 1; q <= h; q++) b.force(p.above(q), Brush.pillar(WAX, Direction.Axis.Y));
            Direction side = b.side();
            if (h > 2) sheet(b, p.relative(side).above(h), side.getOpposite(), 2);
            b.force(p.above(h + 1), CandleBlocks.GIANT_WICK_FLAME.get().defaultBlockState());
        }
        if (b.chance(0.35)) {
            BlockPos p = c.relative(b.side(), (int) Math.round(r));
            int y = b.ground(p.getX(), p.getZ(), NONE);
            if (y != NONE) {
                p = p.atY(y + 1);
                b.force(p, CandleBlocks.WAX_SEALED_CRATE.get().defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
                b.stock(p, "waxwood_cache");
            }
        }
        return true;
    }
}
