package dev.frostbound.tale.world;

import dev.frostbound.registry.ModBlocks;
import dev.frostbound.sweet.SweetBlocks;
import dev.frostbound.sweet.SweetFluids;
import dev.frostbound.tale.StrandBlock;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The Marshmallow Basin: dark chocolate pines hung with icing and lanterns, soft boulders on the slopes and in the warm pools, and shelters dug in under the wafer cliffs, with a fire in front. */
final class Basin {
    private static final int LEVEL = CocoaValley.LEVEL;

    private Basin() {}

    static boolean puff(BlockState s) {
        return s.is(SweetBlocks.MARSHMALLOW_BLOCK) || s.is(SweetBlocks.PINK_MARSHMALLOW_BLOCK) || s.is(SweetBlocks.TOASTED_MARSHMALLOW_BLOCK);
    }

    static BlockState soft(Brush b, double pink) {
        return (b.chance(pink) ? SweetBlocks.PINK_MARSHMALLOW_BLOCK : SweetBlocks.MARSHMALLOW_BLOCK).get().defaultBlockState();
    }

    private static BlockState trunk(Direction.Axis axis) {
        return Brush.pillar(SweetBlocks.DARK_CHOCOLATE_LOG, axis);
    }

    // ------------------------------------------------------------------------- trees
    /** Skirts of needles, one over the other, each shorter than the last. The great ones carry a roof of them high up, and one can live below it. */
    static boolean pine(Brush b) {
        BlockPos foot = b.at();
        boolean great = b.chance(0.2);
        int high = great ? b.in(15, 20) : b.in(9, 14), wide = great ? 2 : 1, bare = great ? b.in(6, 8) : b.in(2, 4);
        if (CocoaValley.wet(b, foot) || b.unevenness(1) > 3) return false;
        for (int x = 0; x < wide; x++) for (int z = 0; z < wide; z++) for (int y = 1; y <= high; y++) if (!b.isOpen(foot.offset(x, y, z))) return false;
        for (BlockPos p : BlockPos.betweenClosed(foot.offset(-2, 2, -2), foot.offset(1 + wide, 3, 1 + wide))) if (!b.isOpen(p)) return false;
        BlockState needles = SweetBlocks.COCOA_PINE_LEAVES.get().defaultBlockState();
        double widest = great ? 6.4 : high > 11 ? 4.3 : 3.5, off = (wide - 1) / 2.0;
        for (int y = bare; y < high; y += 3) {
            double r = Math.max(1.3, widest * (1 - 0.86 * (y - bare) / (high - bare)));
            skirt(b, foot.above(y), r, off, needles);
            skirt(b, foot.above(y + 1), r - (great ? 1.7 : 1.2), off, needles);
            if (y + 2 < high) skirt(b, foot.above(y + 2), Math.max(1.0, r - 2.6), off, needles);
        }
        for (int x = 0; x < wide; x++) for (int z = 0; z < wide; z++) {
            for (int y = 0; y < high; y++) b.force(foot.offset(x, y, z), trunk(Direction.Axis.Y));
            b.open(foot.offset(x, high, z), needles);
            b.footing(foot.offset(x, -1, z), 5, () -> trunk(Direction.Axis.Y));
        }
        b.open(foot.above(high + 1), needles);
        if (great) for (Direction d : Direction.Plane.HORIZONTAL) if (b.chance(0.6)) {
            BlockPos root = foot.offset(d.getStepX() > 0 ? 2 : d.getStepX(), 1, d.getStepZ() > 0 ? 2 : d.getStepZ());
            b.open(root, trunk(Direction.Axis.Y));
            b.footing(root.below(), 5, () -> trunk(Direction.Axis.Y));
        }
        dress(b, foot, bare, (int) widest + wide, great ? b.in(4, 7) : b.chance(0.45) ? b.in(1, 3) : 0);
        return true;
    }

    private static void skirt(Brush b, BlockPos c, double r, double off, BlockState needles) {
        int e = (int) Math.ceil(r + 1);
        for (int x = -e; x <= e + 1; x++) for (int z = -e; z <= e + 1; z++) {
            double d = Math.max(Math.hypot(x - off, z - off), (Math.abs(x - off) + Math.abs(z - off)) * 0.78);      // eight corners rather than a circle
            if (d <= r - 0.4 || d <= r + 0.2 && b.chance(0.72)) b.open(c.offset(x, 0, z), needles);
        }
    }

    /** Icing under the lowest skirts, and lanterns on chains of different length. */
    private static void dress(Brush b, BlockPos foot, int bare, int reach, int lamps) {
        List<BlockPos> under = new ArrayList<>();
        for (int x = -reach; x <= reach; x++) for (int z = -reach; z <= reach; z++) for (int y = bare; y <= bare + 4; y += 3) {
            BlockPos p = foot.offset(x, y - 1, z);
            if (b.get(p).isAir() && b.reach(p) && b.get(p.above()).is(SweetBlocks.COCOA_PINE_LEAVES)) under.add(p);
        }
        if (under.isEmpty()) return;
        for (int k = 0; k < lamps; k++) {
            BlockPos p = under.get(b.in(0, under.size() - 1));
            if (Math.abs(p.getX() - foot.getX()) + Math.abs(p.getZ() - foot.getZ()) < 2) continue;
            int room = 0;
            while (room < 7 && b.get(p.below(room)).isAir()) room++;
            if (room > 2) b.hang(p, Math.min(room - 2, b.in(0, 3)), () -> Blocks.LANTERN);
        }
        for (int k = 0; k < under.size() / 7 + 2; k++) vine(b, under.get(b.in(0, under.size() - 1)), b.in(1, 3));
    }

    static void vine(Brush b, BlockPos top, int length) {
        int room = 0;
        while (room < length && b.get(top.below(room)).isAir() && b.reach(top.below(room))) room++;
        for (int k = 0; k < room; k++) b.open(top.below(k), SweetBlocks.ICING_VINES.get().defaultBlockState().setValue(StrandBlock.TIP, k == room - 1));
    }

    /** What grows where a marshmallow has been planted: a dark stem and a pink cloud on it. */
    static boolean puffTree(Brush b) {
        BlockPos foot = b.at();
        int stem = b.in(3, 5);
        double wide = 1.9 + b.in(0, 9) / 10.0, tall = 1.5 + b.in(0, 7) / 10.0;
        if (CocoaValley.wet(b, foot) || b.unevenness(1) > 3) return false;
        for (int y = 1; y <= stem + 4; y++) if (!b.isOpen(foot.above(y))) return false;
        BlockPos mid = foot.above(stem + (int) tall + 1);
        int e = (int) Math.ceil(wide);
        double phase = b.turn();
        for (int x = -e; x <= e; x++) for (int z = -e; z <= e; z++) for (int y = -2; y <= 2; y++) {
            double lump = 1 + 0.16 * Math.sin(phase + x * 1.7 + z * 2.3 + y);
            if (Math.pow(x / wide, 2) + Math.pow(z / wide, 2) + Math.pow(y / tall, 2) <= lump) b.open(mid.offset(x, y, z), soft(b, y > 0 ? 0.55 : 0.9));
        }
        for (int y = 0; y <= stem; y++) b.force(foot.above(y), trunk(Direction.Axis.Y));
        b.footing(foot.below(), 4, () -> trunk(Direction.Axis.Y));
        return true;
    }

    // ------------------------------------------------------------------------- marshmallows
    /** A heap of them, some with a top the sun or somebody's fire has browned. */
    static boolean stack(Brush b) {
        BlockPos at = b.at();
        BlockState stuff = soft(b, 0.35);
        if (CocoaValley.wet(b, at)) return false;
        CocoaValley.pile(b, at, b.in(2, 5), b.in(2, 4), b.in(2, 4), stuff);
        if (b.chance(0.5)) CocoaValley.pile(b, at.offset(b.in(-5, 5), 0, b.in(-5, 5)), b.in(2, 3), 2, b.in(1, 2), soft(b, 0.35));
        toast(b, at, 7, b.chance(0.6) ? 0.4 : 0);
        return true;
    }

    /** Browns the tops round here. */
    static void toast(Brush b, BlockPos at, int reach, double share) {
        if (share == 0) return;
        for (BlockPos q : BlockPos.betweenClosed(at.offset(-reach, 1, -reach), at.offset(reach, 6, reach))) {
            if (puff(b.get(q)) && !puff(b.get(q.above())) && b.chance(share)) {
                b.force(q.immutable(), SweetBlocks.TOASTED_MARSHMALLOW_BLOCK.get().defaultBlockState());
            }
        }
    }

    private static boolean pool(Brush b, BlockPos p) {
        return b.reach(p) && b.level().getFluidState(p.atY(LEVEL)).is(SweetFluids.CHOCOLATE.get());
    }

    /** One stone, down to the bed of the pool. */
    private static void stone(Brush b, BlockPos p, BlockState s, int top) {
        if (!pool(b, p)) return;
        for (int y = top; y > LEVEL - 7 && (y > LEVEL || !b.level().getFluidState(p.atY(y)).isEmpty() || b.get(p.atY(y)).isAir()); y--) b.force(p.atY(y), s);
    }

    /** Ways across the pools: wafers that lie level with the chocolate and marshmallows that stick out of it, close enough for a jump. And broken wafers along the shore. */
    static boolean stones(Brush b) {
        int x0 = b.at().getX() & ~15, z0 = b.at().getZ() & ~15;
        BlockState wafer = SweetBlocks.GRAHAM_WAFER_STONE.get().defaultBlockState();
        boolean any = false, crossed = !b.chance(0.4);
        for (int k = 0; k < 20; k++) {
            BlockPos p = new BlockPos(x0 + b.in(0, 15), LEVEL, z0 + b.in(0, 15));
            if (pool(b, p)) continue;
            Direction to = null;
            for (Direction d : Direction.Plane.HORIZONTAL) if (pool(b, p.relative(d))) to = d;
            if (to == null) continue;
            any = true;
            for (int side = b.in(-2, 0); side <= 1; side++) {                                         // a wafer that has come to pieces, half on the snow and half in the pool
                BlockPos q = p.relative(to.getClockWise(), side);
                int g = b.ground(q.getX(), q.getZ(), -99);
                if (g >= LEVEL && g <= LEVEL + 2 && b.isOpen(q.atY(g + 1)) && b.chance(0.7)) b.force(q.atY(g + 1), Plan.slab(SweetBlocks.GRAHAM_WAFER_SLAB, false));
                if (b.chance(0.4)) stone(b, q.relative(to), wafer, LEVEL);
            }
            if (k % 4 == 0) {                                                                         // soft ones that have rolled down
                BlockState s = soft(b, 0.4);
                BlockPos q = p.relative(to, b.in(1, 2));
                stone(b, q, s, LEVEL + 1);
                stone(b, q.relative(to.getClockWise()), s, b.in(0, 1) + LEVEL);
                if (b.chance(0.5)) stone(b, q.relative(to), s, LEVEL);
            }
            if (crossed) continue;
            crossed = true;
            BlockPos q = p;
            for (int far = 1; far <= 15; far += 2) {
                q = p.relative(to, far).relative(to.getClockWise(), b.in(-1, 1));
                if (!pool(b, q)) break;
                boolean puff = b.chance(0.4);
                stone(b, q, puff ? soft(b, 0.4) : wafer, puff ? LEVEL + 1 : LEVEL);
                if (b.chance(0.45)) stone(b, q.relative(b.side()), puff ? soft(b, 0.4) : wafer, LEVEL);
            }
        }
        return any;
    }

    // ------------------------------------------------------------------------- shelters
    /** An overhang under a wafer cliff: room for six on the benches, a fire before the entrance, and a crate that is filled up by whoever leaves last. */
    static boolean shelter(Brush b) {
        BlockPos at = b.at();
        if (at.getY() < LEVEL || CocoaValley.wet(b, at)) return false;
        for (Direction wall : Direction.Plane.HORIZONTAL) for (int far = 1; far <= 5; far++) {
            BlockPos foot = at.relative(wall, far);
            if (!steep(b, foot, wall, at.getY())) continue;
            dig(new Plan(b.moved(foot.relative(wall.getOpposite()).atY(at.getY())), foot.relative(wall.getOpposite()).atY(at.getY()), wall.getOpposite()));
            return true;
        }
        return false;
    }

    /** Rock from here on, five blocks deep and at least five high, on the whole width. */
    private static boolean steep(Brush b, BlockPos foot, Direction in, int floor) {
        for (int u = -2; u <= 2; u += 2) {
            BlockPos q = foot.relative(in.getClockWise(), u);
            int front = b.ground(q.relative(in, -2).getX(), q.relative(in, -2).getZ(), -99), back = b.ground(q.relative(in).getX(), q.relative(in).getZ(), -99), end = b.ground(q.relative(in, 4).getX(), q.relative(in, 4).getZ(), -99);
            if (front == -99 || Math.abs(front - floor) > 1 || back < floor + 4 || end < floor + 4) return false;
        }
        return true;
    }

    private static void dig(Plan p) {
        Brush b = p.b;
        BlockState wafer = SweetBlocks.GRAHAM_WAFER_STONE.get().defaultBlockState();
        for (int u = -3; u <= 3; u++) for (int v = -5; v <= 1; v++) {
            boolean corner = Math.abs(u) == 3 && (v == -5 || v == 1);
            if (corner) continue;
            boolean skin = Math.abs(u) == 3 || v == -5;
            for (int y = 0; y <= 4; y++) {
                boolean shell = y == 0 || y == 4 || skin && v < -1;
                BlockState s = p.get(u, v, y);
                if (v >= -1 && y == 4) continue;
                if (shell) {
                    if (v < 0 && !s.isAir()) p.put(u, v, y, wafer);                                 // the rock is baked right through in here
                    else if (y == 0) p.put(u, v, y, wafer);
                } else if (!s.isAir()) p.clear(u, v, y);
            }
        }
        // the lip: a beam on two posts, and slabs over it
        for (int u = -3; u <= 3; u += 6) {
            for (int y = 1; y <= 3; y++) p.put(u, 0, y, trunk(Direction.Axis.Y));
            b.footing(p.at(u, 0, 0), 4, () -> trunk(Direction.Axis.Y));
        }
        for (int u = -3; u <= 3; u++) {
            p.put(u, 0, 4, trunk(p.right.getAxis()));
            p.put(u, -1, 4, SweetBlocks.DARK_CHOCOLATE_PLANKS);
            p.open(u, 1, 4, Plan.slab(SweetBlocks.DARK_CHOCOLATE_SLAB, false));
            if (b.chance(0.55)) vine(b, p.at(u, 1, 3), b.in(1, 2));
            p.snow(u, 0, 5, 4);
            p.snow(u, 1, 5, 4);
        }
        // the fire, with a spit over it
        p.put(0, 2, 0, wafer);
        p.put(0, 2, 1, Blocks.CAMPFIRE);
        for (int u = -1; u <= 1; u += 2) {
            p.put(u, 2, 0, wafer);
            p.put(u, 2, 1, SweetBlocks.DARK_CHOCOLATE_FENCE);
        }
        for (int side = -1; side <= 1; side += 2) {                                                  // benches along the walls and one at the back
            for (int v = -3; v <= -1; v++) p.open(side * 2, v, 1, Brush.stairs(SweetBlocks.DARK_CHOCOLATE_STAIRS, side > 0 ? p.right : p.right.getOpposite(), false));
            p.open(side * 2, -4, 1, side > 0 ? Clutter.barrel(Direction.UP) : Clutter.crate());
        }
        b.stock(p.at(2, -4, 1), "smores_shelter");
        p.open(-2, -4, 2, CocoaValley.mugs(b, b.chance(0.5)));
        p.open(b.chance(0.5) ? 0 : 1, -4, 1, SweetBlocks.CHOCOLATE_PEBBLES);
        p.open(-1, -4, 1, soft(b, 0.5));
        b.hang(p.at(0, -2, 3), 0, () -> Blocks.LANTERN);
        for (int u = -2; u <= 2; u += 4) b.hang(p.at(u, 0, 3), 0, () -> Blocks.LANTERN);
        Clutter.plaque(b, p.at(0, -4, 2), p.ahead, "basin.shelter_" + b.in(1, 6));
        CocoaValley.pile(b, p.at(b.chance(0.5) ? 5 : -5, 2, 0), 2, 2, 2, soft(b, 0.4));
        b.finish();
    }

    // ------------------------------------------------------------------------- by the way
    static boolean wayside(Brush b) {
        if (b.at().getY() > 84 || CocoaValley.wet(b, b.at()) || b.unevenness(3) > 3) return false;
        CocoaValley.Shore s = CocoaValley.shore(b, 12);
        Plan p = new Plan(b, b.at(), s == null ? b.side() : s.to());
        if (!b.isOpen(p.at(0, 0, 1)) || !b.isOpen(p.at(0, 0, 4))) return false;
        switch (b.in(0, 7)) {
            case 0, 1 -> {                                                                             // somebody's fire, still going, for it is chocolate wood
                Town.terrace(p, -3, -3, 3, 3);
                Clutter.fire(p, 0, 0, 1, true);
                CocoaValley.pile(b, p.at(3, -2, 0), 2, 2, 2, soft(b, 0.4));
                toast(b, p.at(3, -2, 0), 3, 0.7);
                p.open(-2, 1, 1, CocoaValley.mugs(b, b.chance(0.4)));
                p.open(1, 2, 1, SweetBlocks.CHOCOLATE_PEBBLES);
            }
            case 2 -> record(p);
            case 3 -> sledge(p);
            case 4 -> nap(p);
            case 5 -> {
                Clutter.sign(b, p.at(1, 0, 1), p.ahead, "basin.melting");
                p.open(0, 0, 1, SweetBlocks.MARSHMALLOW_BLOCK);
                p.open(0, 0, 2, SweetBlocks.MARSHMALLOW_BLOCK);
                p.open(0, 0, 3, Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, p.ahead));
                p.open(-1, 0, 1, Plan.drift(3));
                p.open(0, 1, 1, Plan.drift(2));
                p.open(0, -1, 1, Plan.drift(4));
            }
            default -> rope(p, b.in(7, 11), "basin.rope_" + b.in(1, 4));
        }
        b.finish();
        return true;
    }

    /** The largest marshmallow ever toasted in one piece, on a stem as thick as a mast. */
    private static void record(Plan p) {
        Brush b = p.b;
        Town.terrace(p, -3, -3, 4, 3);
        for (int u = -1; u <= 1; u++) for (int v = -1; v <= 1; v++) if (b.chance(0.8)) p.put(u, v, 1, u == 0 && v == 0 ? Blocks.CAMPFIRE : Blocks.SPRUCE_LOG);
        for (int y = 1; y <= 5; y++) p.put(3, 0, y, trunk(Direction.Axis.Y));
        for (int u = 1; u <= 3; u++) p.put(u, 0, 5, trunk(p.right.getAxis()));
        for (int u = -1; u <= 1; u++) for (int v = -1; v <= 1; v++) for (int y = 4; y <= 6; y++) if (Math.abs(u) + Math.abs(v) + Math.abs(y - 5) < 3 || b.chance(0.6))
            p.put(u, v, y, y == 4 || b.chance(0.35) ? SweetBlocks.TOASTED_MARSHMALLOW_BLOCK : SweetBlocks.MARSHMALLOW_BLOCK);
        Clutter.sign(b, p.at(2, 2, 1), p.ahead, "basin.record");
        p.open(-3, 1, 1, Brush.stairs(SweetBlocks.DARK_CHOCOLATE_STAIRS, p.right.getOpposite(), false));
    }

    /** A sledge that has found a soft hill. */
    private static void sledge(Plan p) {
        Brush b = p.b;
        CocoaValley.pile(b, p.at(0, 3, 0), 4, 3, 3, soft(b, 0.4));
        for (int v = -1; v <= 1; v++) p.open(0, v, 1, Plan.slab(Blocks.SPRUCE_SLAB, true));
        p.open(0, 1, 2, Blocks.SPRUCE_FENCE_GATE.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, p.ahead));
        p.open(-2, -1, 1, b.chance(0.5) ? ModBlocks.GREEN_GIFT_BLOCK : ModBlocks.GOLD_GIFT_BLOCK);
        Clutter.sign(b, p.at(2, 0, 1), p.ahead.getOpposite(), "basin.sledge");
    }

    /** The best bed in the basin. */
    private static void nap(Plan p) {
        Brush b = p.b;
        Town.terrace(p, -2, -2, 2, 3);
        for (int u = -1; u <= 1; u++) for (int v = -1; v <= 1; v++) p.put(u, v, 1, SweetBlocks.PINK_MARSHMALLOW_BLOCK);
        for (int u = -1; u <= 1; u++) p.put(u, -2, 2, SweetBlocks.MARSHMALLOW_BLOCK);
        for (int u = -1; u <= 1; u++) p.put(u, -2, 1, SweetBlocks.MARSHMALLOW_BLOCK);
        for (int u = -1; u <= 1; u++) for (int v = 0; v <= 1; v++) p.open(u, v, 2, Blocks.CARPET.pick(net.minecraft.world.item.DyeColor.YELLOW));
        p.open(2, -2, 1, Blocks.LANTERN);
        Clutter.sign(b, p.at(2, 1, 1), p.ahead, "basin.nap");
    }

    /** Posts with a rope from one to the next, and a knot in it for every child. It leads away from the camp. */
    static void rope(Plan p, int long_, String sign) {
        Brush b = p.b;
        int before = -99;
        for (int v = 0; v <= long_; v++) {
            BlockPos q = p.at(0, v, 0);
            int y = b.ground(q.getX(), q.getZ(), -99);
            if (y == -99 || CocoaValley.wet(b, q) || before != -99 && Math.abs(y - before) > 3) break;
            boolean post = v % 3 == 0;
            if (post) {
                b.open(q.atY(y + 1), SweetBlocks.DARK_CHOCOLATE_FENCE);
                b.open(q.atY(y + 2), SweetBlocks.DARK_CHOCOLATE_FENCE);
                before = y;
            } else b.open(q.atY(before + 2), Brush.pillar(() -> Blocks.IRON_CHAIN, p.ahead.getAxis()));
            if (post && v % 6 == 0) b.open(q.atY(y + 3), () -> Blocks.LANTERN);
        }
        BlockPos q = p.at(1, 1, 0);
        int y = b.ground(q.getX(), q.getZ(), -99);
        if (y != -99) Clutter.sign(b, q.atY(y + 1), p.right, sign);
    }
}
