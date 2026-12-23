package dev.frostbound.tale.world;

import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.tale.TaleBlocks;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The landmarks of the Silver Birch and Sleigh-Bell Woods. */
final class BirchWoods {
    private static final Supplier<? extends Block> LOG = TaleBlocks.SILVER_BIRCH_LOG, LEAVES = TaleBlocks.FROSTED_BIRCH_LEAVES;

    private BirchWoods() {}

    // ------------------------------------------------------------------------- trees
    /** A white column two blocks thick whose bare arms carry bells and red lanterns, under a wide roof of frosted leaves that hangs down in strands. */
    static boolean great(Brush b) {
        return tree(b, b.in(11, 18), 2);
    }

    static boolean slender(Brush b) {
        return tree(b, b.in(7, 11), 1);
    }

    private static boolean tree(Brush b, int h, int wide) {
        BlockPos foot = b.at();
        for (int y = 1; y <= h + 2; y++) if (!b.isOpen(foot.above(y))) return false;
        if (b.near(TaleBlocks.FROSTCAP_MUSHROOM, 3, -1, 2, 1) || b.near(LOG, wide + 2, 2, 4, 1)) return false;
        for (int y = -2; y <= h; y++) for (int x = 0; x < wide; x++) for (int z = 0; z < wide; z++) {
            BlockPos p = foot.offset(x, y, z);
            if (y <= 0) b.footing(p, 4, () -> Brush.pillar(LOG, Direction.Axis.Y));
            else b.open(p, Brush.pillar(LOG, Direction.Axis.Y));
        }
        crown(b, foot.above(h), wide);
        Direction d = b.side();
        int arms = wide == 2 ? b.in(4, 6) : b.in(1, 3);
        for (int k = 0; k < arms; k++, d = b.chance(0.75) ? d.getClockWise() : d.getOpposite()) {
            int low = wide == 2 ? 5 : 4, y = low + k * Math.max(1, h - low - 3) / Math.max(1, arms) + b.random().nextInt(2);
            arm(b, foot.above(Math.min(y, h - 2)), d, wide, wide == 2 ? b.in(2, 4) : b.in(1, 2));
        }
        return true;
    }

    private static void arm(Brush b, BlockPos trunk, Direction d, int wide, int reach) {
        boolean far = d.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        BlockPos p = trunk.relative(d.getClockWise().getAxisDirection() == Direction.AxisDirection.POSITIVE ? d.getClockWise() : d.getCounterClockWise(), b.random().nextInt(wide))
                .relative(d, far ? wide - 1 : 0);
        for (int s = 1; s <= reach; s++) b.open(p.relative(d, s), Brush.pillar(LOG, d.getAxis()));
        BlockPos tip = p.relative(d, reach);
        if (b.chance(0.55)) {                                                                       // the arm goes into leaves of its own
            pad(b, tip.above(), 1.7 + b.random().nextDouble());
            if (b.chance(0.5)) strand(b, tip.relative(d).below(b.random().nextInt(2)), b.in(2, 4));
        }
        for (int s = 1; s <= reach; s++) {
            BlockPos under = p.relative(d, s).below();
            if (s == reach || b.chance(0.45)) ornament(b, under, 3);
        }
    }

    /** Three bells to two lanterns, on chains of their own length. */
    private static void ornament(Brush b, BlockPos top, int longest) {
        b.hang(top, b.random().nextInt(longest), b.chance(0.6) ? TaleBlocks.BRASS_SLEIGH_BELL : TaleBlocks.CRIMSON_BERRY_LANTERN);
    }

    private static void crown(Brush b, BlockPos top, int wide) {
        double r = wide == 2 ? 3.6 + b.random().nextDouble() * 1.2 : 2.3 + b.random().nextDouble() * 0.6;
        blob(b, top.above(), r, wide == 2 ? 2.3 : 1.7);
        int lobes = wide == 2 ? b.in(4, 6) : b.in(2, 3);
        double turn = b.turn();
        for (int k = 0; k < lobes; k++) {
            double a = turn + k * 2 * Math.PI / lobes, out = r * (0.75 + b.random().nextDouble() * 0.35);
            BlockPos lobe = top.offset((int) Math.round(Math.cos(a) * out), -b.random().nextInt(3), (int) Math.round(Math.sin(a) * out));
            blob(b, lobe, wide == 2 ? 2.4 + b.random().nextDouble() * 0.8 : 1.6, 1.5);
            for (int t = 0; t < (wide == 2 ? 4 : 2); t++) {
                BlockPos under = lobe.offset(b.in(-2, 2), 0, b.in(-2, 2));
                while (b.get(under).is(LEAVES.get())) under = under.below();
                if (!b.get(under.above()).is(LEAVES.get())) continue;
                if (t % 2 == 0) strand(b, under, b.in(1, 4));
                else if (b.chance(0.55)) b.hang(under, b.in(1, 5), b.chance(0.5) ? TaleBlocks.BRASS_SLEIGH_BELL : TaleBlocks.CRIMSON_BERRY_LANTERN);
            }
        }
    }

    private static void strand(Brush b, BlockPos top, int length) {
        for (int k = 0; k < length; k++) if (!b.open(top.below(k), LEAVES)) return;
    }

    private static void pad(Brush b, BlockPos centre, double r) {
        blob(b, centre, r, 0.8);
    }

    private static void blob(Brush b, BlockPos centre, double r, double high) {
        int e = (int) Math.ceil(r), v = (int) Math.ceil(high);
        for (int x = -e; x <= e; x++) for (int z = -e; z <= e; z++) for (int y = -v + 1; y <= v; y++) {
            double d = (x * x + z * z) / (r * r) + y * y / (high * high);
            if (d < 0.8 || d < 1.12 && b.chance(0.6)) b.open(centre.offset(x, y, z), LEAVES);
        }
    }

    // ------------------------------------------------------------------------- on the ground
    private static BlockState mossy(Brush b) {
        int k = b.random().nextInt(10);
        return (k < 6 ? Blocks.MOSSY_COBBLESTONE : k < 8 ? Blocks.MOSS_BLOCK : k < 9 ? Blocks.COBBLESTONE : Blocks.MOSSY_STONE_BRICKS).defaultBlockState();
    }

    /** Two or three blocks of an old boulder, one on the other, with a cap of snow on every step. */
    static boolean boulder(Brush b) {
        if (b.unevenness(3) > 4) return false;
        int w = b.in(2, 4), d = b.in(2, 3), h = b.in(1, 2);
        lump(b, b.at(), w, d, h);
        lump(b, b.at().offset(b.in(0, 1), h, b.in(0, 1)), Math.max(1, w - b.in(1, 2)), Math.max(1, d - 1), b.in(1, 2));
        if (b.chance(0.6)) lump(b, b.at().offset(b.any(-2, w), 0, b.in(-1, 1)), 2, b.in(1, 2), 1);
        return true;
    }

    private static void lump(Brush b, BlockPos corner, int w, int d, int h) {
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) {
            BlockPos column = corner.offset(x, 0, z);
            b.footing(column, 4, () -> mossy(b));
            for (int y = 1; y <= h; y++) b.open(column.above(y), mossy(b));
            if (b.chance(0.8)) b.snow(column.above(h));
        }
    }

    /** A clearing with a ring of glowing mushrooms on moss and earth, and in its middle a boulder or the stump of an old birch. */
    static boolean fairyRing(Brush b) {
        int r = b.in(3, 5);
        if (b.unevenness(r) > 2) return false;
        BlockPos c = b.at();
        int e = r + 2, stand = b.random().nextInt(3);
        double phase = b.turn();
        for (int x = -e; x <= e; x++) for (int z = -e; z <= e; z++) {
            double far = Math.sqrt(x * x + z * z);
            if (far > e) continue;
            int y = b.ground(c.getX() + x, c.getZ() + z, Integer.MIN_VALUE);
            if (y == Integer.MIN_VALUE || Math.abs(y - c.getY()) > 2) continue;
            BlockPos g = new BlockPos(c.getX() + x, y, c.getZ() + z);
            if (!b.isOpen(g.above())) continue;
            double off = Math.abs(far - r), angle = Math.atan2(z, x) + phase;
            boolean patch = off < 0.7 + 0.5 * Math.sin(angle * 3);                               // the turf breaks through in stretches round the ring
            if (patch) b.force(g, turf(b));
            if (off < 0.5 && Math.floorMod(x * 3 + z * 5 + stand, 5) < 3) {
                if (!b.get(g).is(Blocks.MOSS_BLOCK) && !patch) b.force(g, Blocks.MOSS_BLOCK.defaultBlockState());
                b.force(g.above(), TaleBlocks.FROSTCAP_MUSHROOM);
            } else if (patch && b.chance(0.5)) {
                b.force(g.above(), Blocks.MOSS_CARPET.defaultBlockState());
            }
        }
        if (b.chance(0.4)) {
            int h = b.in(1, 2);
            for (int k = 0; k < 4; k++) {
                BlockPos p = c.offset(k & 1, 0, k >> 1);
                b.footing(p, 3, () -> Brush.pillar(LOG, Direction.Axis.Y));
                for (int y = 1; y <= h - (k == 3 ? 1 : 0); y++) b.force(p.above(y), Brush.pillar(LOG, Direction.Axis.Y));
            }
            b.open(c.above(h + 1), TaleBlocks.FROSTCAP_MUSHROOM);
        } else {
            lump(b, c.offset(-1, 0, -1), 2, 3, 1);
            lump(b, c.offset(-1, 1, 0), 2, 1, 1);
        }
        return true;
    }

    private static BlockState turf(Brush b) {
        int k = b.random().nextInt(10);
        return (k < 5 ? Blocks.MOSS_BLOCK : k < 7 ? Blocks.PODZOL : k < 9 ? Blocks.MOSSY_COBBLESTONE : Blocks.ROOTED_DIRT).defaultBlockState();
    }

    /**
     * The arbor at a crossroads: four white posts and a low gable of birch over a stony path, hung with bells and garlands. A small chest stands
     * against one of the posts under the moss.
     */
    static boolean arbor(Brush b) {
        if (b.unevenness(5) > 2) return false;
        BlockPos c = b.at();
        Direction way = b.side(), side = way.getClockWise();
        Supplier<? extends Block> stairs = TaleBlocks.SILVER_BIRCH_STAIRS, slab = TaleBlocks.SILVER_BIRCH_SLAB, fence = TaleBlocks.SILVER_BIRCH_FENCE;
        for (int u = -4; u <= 4; u++) for (int v = -4; v <= 4; v++) for (int y = 1; y <= 7; y++) b.force(c.relative(way, u).relative(side, v).above(y), Brush.AIR);
        for (int u = -9; u <= 9; u++) for (int v = -1; v <= 1; v++) {                                // the path runs on into the woods and gets lost there
            if (Math.abs(u) > 4 && b.chance((Math.abs(u) - 4) * 0.16)) continue;
            BlockPos p = c.relative(way, u).relative(side, v);
            int y = Math.abs(u) <= 4 ? c.getY() : b.ground(p.getX(), p.getZ(), Integer.MIN_VALUE);
            if (y == Integer.MIN_VALUE || Math.abs(y - c.getY()) > 3) continue;
            b.footing(p.atY(y), 3, Blocks.DIRT::defaultBlockState);
            b.force(p.atY(y), b.any(Blocks.MOSSY_COBBLESTONE, Blocks.COBBLESTONE, Blocks.GRAVEL, Blocks.MOSSY_COBBLESTONE, Blocks.MOSS_BLOCK).defaultBlockState());
        }
        for (int u : new int[]{-2, 2}) for (int v : new int[]{-2, 2}) {
            BlockPos post = c.relative(way, u).relative(side, v);
            b.footing(post, 4, Blocks.MOSSY_COBBLESTONE::defaultBlockState);
            b.force(post.above(), Blocks.MOSSY_COBBLESTONE.defaultBlockState());
            for (int y = 2; y <= 4; y++) b.force(post.above(y), Brush.pillar(LOG, Direction.Axis.Y));
            BlockPos inner = post.relative(side, v < 0 ? 1 : -1);
            b.force(inner.above(4), Brush.stairs(stairs, v < 0 ? side.getOpposite() : side, true));         // the brace under the beam
        }
        for (int v : new int[]{-2, 2}) for (int u = -3; u <= 3; u++) b.force(c.relative(way, u).relative(side, v).above(5), Brush.pillar(LOG, way.getAxis()));
        for (int u : new int[]{-2, 2}) for (int v = -1; v <= 1; v++) b.force(c.relative(way, u).relative(side, v).above(5), Brush.pillar(LOG, side.getAxis()));
        for (int u = -3; u <= 3; u++) {
            BlockPos line = c.relative(way, u);
            for (int s : new int[]{-1, 1}) {
                Direction up = s < 0 ? side : side.getOpposite();
                b.force(line.relative(side, 3 * s).above(5), Brush.stairs(stairs, up, false));
                b.force(line.relative(side, 2 * s).above(6), Brush.stairs(stairs, up, false));
                b.force(line.relative(side, s).above(7), Brush.stairs(stairs, up, false));
                for (int k = 1; k <= 3; k++) if (b.chance(0.55)) b.snow(line.relative(side, k * s).above(8 - k));
            }
            b.force(line.above(7), TaleBlocks.SILVER_BIRCH_PLANKS);
            b.force(line.above(8), slab);
            b.snow(line.above(8));
            if (Math.abs(u) == 3) {
                b.force(line.above(6), LOG.get().defaultBlockState());
                for (int s : new int[]{-1, 1}) b.force(line.relative(side, s).above(6), TaleBlocks.SILVER_BIRCH_PLANKS);
            }
        }
        for (int u : new int[]{-2, 2}) for (int v = -1; v <= 1; v++) {                               // bells under both beams, the middle one deepest
            BlockPos top = c.relative(way, u).relative(side, v).above(4);
            if (v == 0) b.hang(top, 0, TaleBlocks.BRASS_SLEIGH_BELL);
            Direction face = u < 0 ? way.getOpposite() : way;
            b.open(c.relative(way, u + Integer.signum(u)).relative(side, v).above(5),
                    BuiltInRegistries.BLOCK.getValue(Frostbound.id("festive_garland")).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, face));
        }
        b.hang(c.above(6), 1, TaleBlocks.CRIMSON_BERRY_LANTERN);
        for (int v : new int[]{-3, 3}) for (int u : new int[]{-3, 0, 3}) if (b.chance(0.8)) b.hang(c.relative(way, u).relative(side, v).above(4), b.random().nextInt(2), TaleBlocks.BRASS_SLEIGH_BELL);
        for (int v : new int[]{-2, 2}) for (int u = -1; u <= 1; u++) b.force(c.relative(way, u).relative(side, v).above(), fence);
        int v = b.any(-3, 3);
        BlockPos chest = c.relative(way, b.any(-1, 1)).relative(side, v).above();
        b.footing(chest.below(), 3, Blocks.MOSSY_COBBLESTONE::defaultBlockState);
        b.force(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, v < 0 ? side.getOpposite() : side));
        b.stock(chest, "bell_shrine");
        b.open(chest.above(), Blocks.MOSS_CARPET.defaultBlockState());
        for (Direction d : new Direction[]{way, way.getOpposite()}) {
            b.footing(chest.relative(d).below(), 3, Blocks.MOSSY_COBBLESTONE::defaultBlockState);
            b.open(chest.relative(d), b.chance(0.5) ? Blocks.MOSS_BLOCK.defaultBlockState() : ModBlocks.HOLLY_BUSH.get().defaultBlockState());
        }
        return true;
    }
}
