package dev.frostbound.tale.world;

import dev.frostbound.registry.ModBlocks;
import dev.frostbound.tale.TaleBlocks;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;

/** The landmarks of the Bellflower Ice Meadow. */
final class BellMeadow {
    private static final Supplier<? extends Block> STEM = TaleBlocks.GIANT_BELLFLOWER_STEM, PETAL = TaleBlocks.BELLFLOWER_PETAL_BLOCK,
            HEART = TaleBlocks.CRYSTAL_BELLFLOWER_BLOSSOM, FRILL = TaleBlocks.BELLFLOWER_PETAL_STAIRS;

    private BellMeadow() {}

    // ------------------------------------------------------------------------- flowers
    /** One flower that leans over in any direction. */
    static boolean flower(Brush b) {
        if (b.near(STEM, 7, 1, 5, 1)) return false;
        return stalk(b, b.at(), b.turn(), b.chance(0.35) ? b.in(8, 10) : b.in(13, 18));
    }

    /** Flowers in pairs on both sides of a path or of the frozen brook. They bow to each other, and one walks through under their bells. */
    static boolean arcade(Brush b) {
        BlockPos c = b.at();
        double along = b.turn();
        // Where the brook runs through here, the arcade follows it.
        double sx = 0, sz = 0, xx = 0, zz = 0, xz = 0;
        int n = 0;
        for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) {
            int y = b.ground(c.getX() + x, c.getZ() + z, Integer.MIN_VALUE);
            if (y == Integer.MIN_VALUE || !b.get(new BlockPos(c.getX() + x, y, c.getZ() + z)).is(Blocks.PACKED_ICE)) continue;
            n++;
            sx += x;
            sz += z;
            xx += x * x;
            zz += z * z;
            xz += x * z;
        }
        boolean brook = n >= 14;
        if (brook) {
            sx /= n;
            sz /= n;
            along = 0.5 * Math.atan2(2 * (xz / n - sx * sz), xx / n - sx * sx - (zz / n - sz * sz));
            c = c.offset((int) Math.round(sx), 0, (int) Math.round(sz));
        }
        double ax = Math.cos(along), az = Math.sin(along);
        int away = 7, built = 0;
        for (int row = -1; row <= 1; row++) for (int s = -1; s <= 1; s += 2) {
            double u = row * 9 + b.random().nextDouble() * 1.5, v = s * (away + b.random().nextDouble());
            int x = c.getX() + (int) Math.round(ax * u - az * v), z = c.getZ() + (int) Math.round(az * u + ax * v);
            int y = b.ground(x, z, Integer.MIN_VALUE);
            if (y == Integer.MIN_VALUE || Math.abs(y - c.getY()) > 5) continue;
            if (stalk(b, new BlockPos(x, y, z), along + (s < 0 ? 1 : -1) * Math.PI / 2 + (b.random().nextDouble() - 0.5) * 0.5, b.in(15, 19))) built++;
        }
        if (built == 0) return false;
        if (!brook) for (int u = -11; u <= 11; u++) for (int v = -1; v <= 1; v++) {                   // a trodden path of its own
            double bend = Math.sin(u * 0.35) * 0.9;
            int x = c.getX() + (int) Math.round(ax * u - az * (v + bend)), z = c.getZ() + (int) Math.round(az * u + ax * (v + bend));
            int y = b.ground(x, z, Integer.MIN_VALUE);
            if (y != Integer.MIN_VALUE && b.chance(0.8) && b.get(new BlockPos(x, y + 1, z)).isAir()) {
                b.force(new BlockPos(x, y, z), b.any(Blocks.PACKED_ICE, Blocks.PACKED_ICE, Blocks.GRAVEL, Blocks.SNOW_BLOCK).defaultBlockState());
            }
        }
        return true;
    }

    /**
     * The stalk goes straight up, thicker only right at its foot, and then bows over. Its bells hang from the far half of the bow,
     * one below the other, and a large flower has another on a side shoot.
     */
    private static boolean stalk(Brush b, BlockPos foot, double turn, int high) {
        boolean large = high >= 12;
        double r = large ? 3.6 + (high - 12) * 0.14 : 2.7, cx = Math.cos(turn), cz = Math.sin(turn), end = 0.88;
        int straight = (int) Math.round(high * (large ? 0.58 : 0.66)), bow = high - straight;
        for (int y = 1; y <= high; y++) if (!b.isOpen(foot.above(y))) return false;
        BlockPos tip = arch(foot, cx, cz, r, straight, bow, end);
        if (!b.reach(tip.offset((int) Math.round(cx * 2), 0, (int) Math.round(cz * 2)))) return false;
        for (double t : new double[]{0.42, 0.64, end}) {
            BlockPos p = arch(foot, cx, cz, r, straight, bow, t);
            if (b.ground(p.getX(), p.getZ(), Integer.MAX_VALUE) > p.getY() - (large ? 8 : 5)) return false;     // no bell touches a hillside
        }
        for (int k = 0; k < 4; k++) {
            BlockPos leg = foot.offset(k & 1, 0, k >> 1);
            b.footing(leg, 5, () -> Brush.pillar(STEM, Direction.Axis.Y));
            b.force(leg, Brush.pillar(STEM, Direction.Axis.Y));
            int top = k == 0 ? straight : !large || k == 3 ? 0 : k;
            for (int y = 1; y <= top; y++) b.open(leg.above(y), Brush.pillar(STEM, Direction.Axis.Y));
        }
        blades(b, foot);
        BlockPos last = foot.above(straight);
        int steps = (int) (r * 14);
        for (int i = 0; i <= steps; i++) last = connect(b, last, arch(foot, cx, cz, r, straight, bow, end * i / steps));
        for (double t : high >= 16 ? new double[]{0.40, 0.64, end} : large ? new double[]{0.54, end} : new double[]{end}) {
            BlockPos top = arch(foot, cx, cz, r, straight, bow, t).below();
            while (b.is(top, STEM)) top = top.below();
            if (t < end) {
                b.open(top, Brush.pillar(STEM, Direction.Axis.Y));
                top = top.below();
            }
            bell(b, top, large);
        }
        if (large && b.chance(0.75)) {                                                          // the side shoot
            int y = (int) Math.round(straight * 0.72);
            double side = turn + (b.chance(0.5) ? 1 : -1) * (0.9 + b.random().nextDouble() * 0.5);
            BlockPos from = foot.above(y);
            for (int i = 1; i <= 8; i++) {
                double t = i / 8.0;
                from = connect(b, from, foot.offset((int) Math.round(Math.cos(side) * 3 * t), y + (int) Math.round(Math.sin(t * Math.PI * 0.62) * 1.7), (int) Math.round(Math.sin(side) * 3 * t)));
            }
            if (b.ground(from.getX(), from.getZ(), Integer.MAX_VALUE) <= from.getY() - 6) bell(b, from.below(), false);
        }
        return true;
    }

    private static BlockPos arch(BlockPos foot, double cx, double cz, double r, int straight, int bow, double t) {
        double out = r * (1 - Math.cos(Math.PI * t));
        return foot.offset((int) Math.round(cx * out), straight + (int) Math.round(Math.sin(Math.PI * t) * bow), (int) Math.round(cz * out));
    }

    /** Joins two points of the arch so that its blocks always share a face. */
    private static BlockPos connect(Brush b, BlockPos from, BlockPos to) {
        BlockPos p = from;
        while (!p.equals(to)) {
            int dx = to.getX() - p.getX(), dy = to.getY() - p.getY(), dz = to.getZ() - p.getZ();
            Direction d = Math.abs(dy) >= Math.max(Math.abs(dx), Math.abs(dz)) ? (dy > 0 ? Direction.UP : Direction.DOWN)
                    : Math.abs(dx) >= Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : dz > 0 ? Direction.SOUTH : Direction.NORTH;
            p = p.relative(d);
            b.open(p, Brush.pillar(STEM, d.getAxis()));
        }
        return p;
    }

    private static void blades(Brush b, BlockPos foot) {
        int n = b.in(3, 5);
        double turn = b.turn();
        for (int k = 0; k < n; k++) {
            double a = turn + k * 2 * Math.PI / n, reach = 1.4 + b.random().nextDouble() * 1.8;
            int high = b.in(2, 5);
            BlockPos last = null;
            for (int y = 0; y <= high; y++) {
                double t = (double) y / high, out = 1.2 + reach * t * t;
                BlockPos p = foot.offset((int) Math.round(0.5 + Math.cos(a) * out), y + 1, (int) Math.round(0.5 + Math.sin(a) * out));
                if (last == null) b.footing(p.below(), 4, () -> Brush.pillar(STEM, Direction.Axis.Y));
                b.open(p, Brush.pillar(STEM, Direction.Axis.Y));
                last = p;
            }
        }
    }

    /**
     * A hanging bell: the shoulder is a little hipped roof, the body blue at its edges and mint in the middle of every side,
     * and below it swings outwards on all four sides, with open corners between them like the points of a petal.
     */
    private static void bell(Brush b, BlockPos top, boolean large) {
        BlockState lip = TaleBlocks.BELLFLOWER_PETAL_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        b.open(top, HEART);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockState slope = Brush.stairs(FRILL, d.getOpposite(), false);
            b.open(top.relative(d), slope);
            if (large) b.open(top.relative(d).relative(d.getClockWise()), slope.setValue(StairBlock.SHAPE, StairsShape.OUTER_RIGHT));
        }
        int body = large ? 2 : 1;
        for (int y = 1; y <= body; y++) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            boolean corner = x != 0 && z != 0;
            b.open(top.offset(x, -y, z), corner || y == 1 && (x != 0 || z != 0) ? HEART : PETAL);
        }
        BlockPos rim = top.below(body + 1);
        b.open(rim, PETAL);
        if (large) {
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) b.open(rim.offset(x, 0, z), PETAL);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                for (int v = -1; v <= 1; v++) b.open(rim.relative(d, 2).relative(d.getClockWise(), v), Brush.stairs(FRILL, d.getOpposite(), false));
                b.open(rim.below().relative(d, 2), lip);
            }
            b.open(rim.below(), PETAL);
        } else {
            for (Direction d : Direction.Plane.HORIZONTAL) for (int v = 0; v <= 1; v++) b.open(rim.relative(d).relative(d.getClockWise(), v), lip);
        }
    }

    // ------------------------------------------------------------------------- old walls
    private static BlockState stone(Brush b) {
        int k = b.random().nextInt(12);
        return (k < 7 ? Blocks.MOSSY_COBBLESTONE : k < 10 ? Blocks.COBBLESTONE : k < 11 ? Blocks.MOSS_BLOCK : Blocks.MOSSY_STONE_BRICKS).defaultBlockState();
    }

    private static void wall(Brush b, int x, int z, int high) {
        int y = b.ground(x, z, Integer.MIN_VALUE);
        if (y == Integer.MIN_VALUE) return;
        BlockPos g = new BlockPos(x, y, z);
        if (b.is(g, TaleBlocks.GIANT_BELLFLOWER_STEM) || b.get(g).is(Blocks.PACKED_ICE)) return;
        for (int k = 1; k <= high; k++) b.open(g.above(k), stone(b));
        if (b.chance(0.7)) b.snow(g.above(high));
    }

    /** A pasture wall, laid without mortar and half fallen down. It goes its own way over the meadow. */
    static boolean dryWall(Brush b) {
        double start = b.turn();
        int gone = b.in(4, 9);
        for (int s = -1; s <= 1; s += 2) {
            double x = b.at().getX(), z = b.at().getZ(), a = start + (s < 0 ? Math.PI : 0), bend = (b.random().nextDouble() - 0.5) * 0.12;
            int length = b.in(9, 15), last = Integer.MIN_VALUE;
            for (int k = 0; k < length * 2; k++, x += Math.cos(a) * 0.5, z += Math.sin(a) * 0.5, a += bend * 0.5) {
                int bx = (int) Math.floor(x), bz = (int) Math.floor(z), key = bx * 31 + bz;
                if (key == last) continue;
                last = key;
                if (k > 4 && k % (gone * 2) < 3) continue;                                      // a gap where the stones have rolled away
                wall(b, bx, bz, k % 7 < 3 || b.chance(0.25) ? 2 : 1);
                if (k % 9 == 0) wall(b, bx + b.in(-1, 1), bz + b.in(-1, 1), 1);
            }
        }
        return true;
    }

    /** What is left of a shepherd's fold: a ring wall with a gate, inside it crocuses, a bench and a buried urn. */
    static boolean fold(Brush b) {
        int r = b.in(4, 6);
        if (b.unevenness(r) > 3) return false;
        BlockPos c = b.at();
        double gate = b.turn();
        for (int x = -r - 1; x <= r + 1; x++) for (int z = -r - 1; z <= r + 1; z++) {
            double far = Math.sqrt(x * x + z * z), a = Math.atan2(z, x);
            int gx = c.getX() + x, gz = c.getZ() + z;
            double open = Math.abs(Math.atan2(Math.sin(a - gate), Math.cos(a - gate))) * r;
            if (Math.abs(far - r) < 0.55) {
                if (open < 1.4) continue;
                wall(b, gx, gz, open < 2.4 ? 3 : 1 + (int) Math.round(0.6 + 0.9 * Math.sin(a * 2.5 + gate)));
            } else if (far < r) {
                int y = b.ground(gx, gz, Integer.MIN_VALUE);
                if (y == Integer.MIN_VALUE) continue;
                BlockPos g = new BlockPos(gx, y, gz);
                if (b.chance(0.3)) b.force(g, b.any(Blocks.MOSS_BLOCK, Blocks.MOSS_BLOCK, Blocks.COARSE_DIRT).defaultBlockState());
                if (far > 1.2 && b.chance(0.42)) b.open(g.above(), b.chance(0.6) ? TaleBlocks.FROST_CROCUS : b.any(TaleBlocks.SNOWDROP_CLUSTER, TaleBlocks.ICE_FERN));
            }
        }
        Direction back = Direction.getNearest(-(int) Math.round(Math.cos(gate) * 10), 0, -(int) Math.round(Math.sin(gate) * 10), Direction.NORTH), side = back.getClockWise();
        for (int v = -1; v <= 1; v++) {                                                          // the bench has its back to the wall across from the gate
            BlockPos p = c.relative(back, r - 2).relative(side, v);
            int y = b.ground(p.getX(), p.getZ(), Integer.MIN_VALUE);
            if (y == Integer.MIN_VALUE || Math.abs(y - c.getY()) > 2) continue;
            b.force(p.atY(y + 1), Brush.stairs(() -> Blocks.MOSSY_COBBLESTONE_STAIRS, back, false));
        }
        int urns = b.in(1, 2);
        for (int k = 0; k < urns; k++) {
            BlockPos p = c.relative(side, (k == 0 ? 1 : -1) * (r - 2));
            int y = b.ground(p.getX(), p.getZ(), Integer.MIN_VALUE);
            if (y == Integer.MIN_VALUE) continue;
            BlockPos urn = p.atY(y);                                                             // sunk to its neck in the ground
            b.force(urn, Blocks.DECORATED_POT.defaultBlockState());
            b.stock(urn, "supply_urn");
            b.force(urn.above(), Brush.AIR);
        }
        for (int k = 0; k < 2; k++) {
            BlockPos p = c.relative(back, b.in(0, 1)).relative(side, b.in(-1, 1));
            int y = b.ground(p.getX(), p.getZ(), Integer.MIN_VALUE);
            if (y != Integer.MIN_VALUE) b.force(p.atY(y + 1), ModBlocks.ICE_CRYSTAL_CLUSTER);
        }
        return true;
    }
}
