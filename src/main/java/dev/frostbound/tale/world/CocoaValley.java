package dev.frostbound.tale.world;

import dev.frostbound.Frostbound;
import dev.frostbound.block.LollipopBlock;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.sweet.CocoaMugsBlock;
import dev.frostbound.sweet.SweetBlocks;
import dev.frostbound.worldgen.feature.LollipopFeature;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** The Chocolate River and Lollipop Valley: cane trees with lanterns over mint terraces, lollipops in groves along the banks, footbridges and docks. The river itself is {@link SweetWaters}. */
final class CocoaValley {
    /** The river stands full to the top of this block. */
    static final int LEVEL = 62;
    private static final Supplier<Block> STALK = () -> Blocks.DARK_OAK_FENCE, PLANKS = () -> Blocks.DARK_OAK_PLANKS, SLAB = () -> Blocks.DARK_OAK_SLAB, LOG = () -> Blocks.DARK_OAK_LOG;

    private CocoaValley() {}

    // ------------------------------------------------------------------------- the river
    static boolean wet(Brush b, BlockPos column) {
        BlockPos p = column.atY(LEVEL);
        // where a cave has drained the bed, SweetWaters fills it again, but perhaps only after the next chunk asks
        return b.reach(p) && (!b.level().getFluidState(p).isEmpty() || b.get(p).isAir() && b.ground(p.getX(), p.getZ(), LEVEL) < LEVEL);
    }

    /** Which way the river lies from here, and how far off. */
    record Shore(Direction to, int far) {}

    static @Nullable Shore shore(Brush b, int most) {
        for (int far = 1; far <= most; far++) for (Direction d : Direction.Plane.HORIZONTAL) if (wet(b, b.at().relative(d, far))) return new Shore(d, far);
        return null;
    }

    static BlockState mugs(Brush b, boolean full) {
        return SweetBlocks.COCOA_MUGS.get().defaultBlockState().setValue(CocoaMugsBlock.MUGS, b.in(1, 4)).setValue(CocoaMugsBlock.FULL, full);
    }

    static BlockState garland(Direction out) {
        return BuiltInRegistries.BLOCK.getValue(Frostbound.id("festive_garland")).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, out);
    }

    // ------------------------------------------------------------------------- cane trees
    private static BlockState tone(int k) {
        return (Math.floorMod(k, 2) == 0 ? ModBlocks.RED_CANDY_BLOCK : ModBlocks.WHITE_CANDY_BLOCK).get().defaultBlockState();
    }

    private static boolean candy(BlockState s) {
        return s.is(ModBlocks.RED_CANDY_BLOCK.get()) || s.is(ModBlocks.WHITE_CANDY_BLOCK.get());
    }

    /** A candy cane as tall as a tree. Its boughs climb a step, run out and hook over, and lanterns hang from them on chains. */
    static boolean cane(Brush b) {
        BlockPos foot = b.at();
        boolean great = b.chance(0.68);
        int high = great ? b.in(11, 15) : b.in(7, 9), wide = great ? 2 : 1;
        if (foot.getY() > 84 || wet(b, foot) || b.unevenness(2) > 4) return false;
        for (int x = 0; x < wide; x++) for (int z = 0; z < wide; z++) for (int y = 2; y <= high + 1; y++) if (!b.isOpen(foot.offset(x, y, z))) return false;
        for (BlockPos p : BlockPos.betweenClosed(foot.offset(-13, 6, -13), foot.offset(13, 6, 13))) if (candy(b.get(p))) return false;
        for (int x = 0; x < wide; x++) for (int z = 0; z < wide; z++) {
            for (int y = -1; y <= high; y++) b.force(foot.offset(x, y, z), tone(x + y + z));
            for (int y = 2; y < 6 && b.isOpen(foot.offset(x, -y, z)); y++) b.force(foot.offset(x, -y, z), tone(x - y + z));
        }
        for (Direction d : Direction.Plane.HORIZONTAL) {                          // roots, so that it does not stand there like a post
            if (!b.chance(great ? 0.8 : 0.5)) continue;
            BlockPos root = side(b, foot, d, wide).relative(d);
            int up = b.in(1, great ? 3 : 1);
            for (int y = up; y > -5 && (y > 0 || b.isOpen(root.above(y))); y--) b.force(root.above(y), tone(y + 1));
            b.snow(root.above(up));
        }
        Direction first = b.side();
        int boughs = great ? b.in(3, 5) : b.in(2, 3);
        for (int k = 0; k < boughs; k++) {
            Direction d = k == 0 ? first : k == 1 ? first.getOpposite() : b.side();
            int y = k == 0 ? high : k == 1 ? high - b.in(0, 2) : b.in(high / 2 + 1, high - 1);
            bough(b, side(b, foot, d, wide).above(y), d, y + 1, great);
        }
        for (int x = 0; x < wide; x++) for (int z = 0; z < wide; z++) b.snow(foot.offset(x, high, z));
        return true;
    }

    /** The cell of the trunk that faces this way. */
    private static BlockPos side(Brush b, BlockPos foot, Direction d, int wide) {
        int across = b.in(0, wide - 1);
        int x = d.getAxis() == Direction.Axis.X ? d.getStepX() > 0 ? wide - 1 : 0 : across, z = d.getAxis() == Direction.Axis.Z ? d.getStepZ() > 0 ? wide - 1 : 0 : across;
        return foot.offset(x, 0, z);
    }

    private static void bough(Brush b, BlockPos from, Direction d, int phase, boolean great) {
        List<BlockPos> path = new ArrayList<>();
        BlockPos p = from;
        int before = b.in(1, 2), along = b.in(2, great ? 4 : 3), drop = b.in(1, 3);
        for (int k = 0; k < before; k++) path.add(p = p.relative(d));
        if (b.chance(0.8)) path.add(p = p.above());
        int span = path.size();
        for (int k = 0; k < along; k++) path.add(p = p.relative(d));
        if (b.chance(0.35)) {
            path.add(p = p.below());
            path.add(p = p.relative(d));
        }
        int hook = path.size();
        for (int k = 0; k < drop; k++) path.add(p = p.below());
        int done = 0;
        for (; done < path.size() && (b.isOpen(path.get(done)) || b.get(path.get(done)).is(net.minecraft.tags.BlockTags.LEAVES)); done++) b.force(path.get(done), tone(phase + done));
        int lamp = span + b.in(0, along - 1), other = b.chance(0.5) ? before - 1 : -1;
        for (int k = 0; k < done; k++) {
            BlockPos q = path.get(k);
            b.snow(q);
            if (k >= hook && k < done - 1 || !b.get(q.below()).isAir()) continue;
            if ((k == lamp || k == other) && b.hang(q.below(), b.in(1, 3), () -> Blocks.LANTERN)) continue;
            if (b.chance(0.7)) b.open(q.below(), ModBlocks.ICING_DRIP);           // white, for ice next to red and white would look blue
        }
    }

    // ------------------------------------------------------------------------- lollipops
    /** Three to six of them, large and small, all turned to whoever comes along the river. */
    static boolean lollies(Brush b) {
        BlockPos heart = b.at();
        if (heart.getY() > 80) return false;
        Shore shore = shore(b, 16);
        Direction.Axis face = shore == null ? b.any(Direction.Axis.X, Direction.Axis.Z) : shore.to.getClockWise().getAxis();
        int many = b.in(3, 6);
        List<BlockPos> stand = new ArrayList<>();
        boolean any = false;
        for (int k = 0; k < many * 4 && stand.size() < many; k++) {
            int x = heart.getX() + b.in(-7, 7), z = heart.getZ() + b.in(-7, 7), y = b.ground(x, z, -99);
            BlockPos foot = new BlockPos(x, y, z);
            if (y == -99 || Math.abs(y - heart.getY()) > 6 || wet(b, foot) || stand.stream().anyMatch(o -> Math.max(Math.abs(o.getX() - x), Math.abs(o.getZ() - z)) < 5)) continue;
            if (!lolly(b, foot, face, b.any(1, 2, 2, 2, 3))) continue;
            stand.add(foot);
            any = true;
        }
        return any;
    }

    /** Which two flavours go together, by their place in name; none is plain white. No blue: beside red and white canes it would look like a flag. */
    private static final String[][] TASTES = {{"pink", "yellow"}, {"red", "yellow"}, {"orange", ""}, {"green", ""}, {"pink", ""}, {"purple", "pink"}, {"red", ""}, {"yellow", "orange"}, {"purple", ""}};

    private static BlockState taste(String name, boolean lit) {
        if (name.isEmpty()) return ModBlocks.WHITE_CANDY_BLOCK.get().defaultBlockState();
        for (var swirl : ModBlocks.LOLLIPOP_SWIRLS) if (swirl.getId().getPath().equals("lollipop_" + name + "_swirl")) return swirl.get().defaultBlockState().setValue(LollipopBlock.LIT, lit);
        throw new IllegalArgumentException(name);
    }

    /** A lollipop of the same candy as those in the canyons, but on a slim stalk: {@code r} blocks from the middle to the rim. */
    static boolean lolly(Brush b, BlockPos foot, Direction.Axis face, int r) {
        int stalk = b.in(2, 3) + r;
        BlockPos mid = foot.above(stalk + r + 1);
        for (int y = 1; y <= stalk; y++) if (!b.isOpen(foot.above(y))) return false;
        for (int u = -r; u <= r; u++) for (int v = -r; v <= r; v++) if (!b.isOpen(face == Direction.Axis.X ? mid.offset(0, v, u) : mid.offset(u, v, 0))) return false;
        for (int y = 1; y <= stalk; y++) b.force(foot.above(y), STALK);
        String[] tastes = b.any(TASTES);
        boolean lit = b.chance(0.4);
        LollipopFeature.spiral(b.level(), mid, r, face == Direction.Axis.X, b.chance(0.5), b.in(0, 3), taste(tastes[0], lit), taste(tastes[1], lit));
        return true;
    }

    // ------------------------------------------------------------------------- marshmallows
    /** Soft blocks piled up where the river has washed them ashore, wider below than above and never quite a pyramid. */
    static boolean marshmallows(Brush b) {
        if (b.at().getY() > 76) return false;
        BlockState stuff = (b.chance(0.12) ? SweetBlocks.PINK_MARSHMALLOW_BLOCK : SweetBlocks.MARSHMALLOW_BLOCK).get().defaultBlockState();
        pile(b, b.at(), b.in(2, 4), b.in(2, 3), b.in(2, 4), stuff);
        if (b.chance(0.4)) pile(b, b.at().offset(b.in(-5, 5), 0, b.in(-5, 5)), 2, b.in(1, 2), b.in(1, 2), stuff);
        return true;
    }

    static void pile(Brush b, BlockPos heart, int wide, int deep, int high, BlockState stuff) {
        int x0 = heart.getX() - wide / 2, z0 = heart.getZ() - deep / 2, x1 = x0 + wide, z1 = z0 + deep, y0 = b.ground(heart.getX(), heart.getZ(), -99) + 1;
        if (y0 < 0) return;
        for (int k = 0; k < high && x1 > x0 && z1 > z0; k++) {
            for (int x = x0; x < x1; x++) for (int z = z0; z < z1; z++) {
                BlockPos p = new BlockPos(x, y0 + k, z);
                boolean corner = (x == x0 || x == x1 - 1) && (z == z0 || z == z1 - 1) && (x1 - x0) * (z1 - z0) > 2;
                if (corner && b.chance(0.3) || k > 0 && !b.get(p.below()).is(stuff.getBlock())) continue;
                if (b.isOpen(p) || wet(b, p) && p.getY() <= LEVEL) b.force(p, stuff);
                if (k == 0) for (int d = 1; d < 4 && (b.isOpen(p.below(d)) || !b.get(p.below(d)).getFluidState().isEmpty()); d++) b.force(p.below(d), stuff);
            }
            switch (b.in(0, 3)) {                                               // each layer keeps to one side of the one below
                case 0 -> x0++;
                case 1 -> x1--;
                case 2 -> z0++;
                default -> z1--;
            }
            if (b.chance(0.55)) {
                if (x1 - x0 > z1 - z0) x0++;
                else z1--;
            }
        }
    }

    // ------------------------------------------------------------------------- bridges
    /** An arched footbridge of dark timber with a striped railing and green along its sides, wherever the river of this chunk is narrow enough. */
    static boolean footbridge(Brush b) {
        int cx = (b.at().getX() & ~15) + 8, cz = (b.at().getZ() & ~15) + 8;
        BlockPos mid = null;
        for (int far = 0; far < 8 && mid == null; far++) for (int x = -far; x <= far && mid == null; x++) for (int z = -far; z <= far; z++) {
            if (Math.max(Math.abs(x), Math.abs(z)) == far && wet(b, new BlockPos(cx + x, 0, cz + z))) {
                mid = new BlockPos(cx + x, LEVEL, cz + z);
                break;
            }
        }
        if (mid == null) return false;
        Direction along = null;
        int back = 0, width = 21;
        for (Direction d : new Direction[] {Direction.EAST, Direction.SOUTH}) {
            int less = 0, more = 0;
            while (less < 20 && wet(b, mid.relative(d, -less - 1))) less++;
            while (more < 20 && wet(b, mid.relative(d, more + 1))) more++;
            if (less + more + 1 >= width) continue;
            width = less + more + 1;
            along = d;
            back = less;
        }
        if (along == null || width < 5) return false;
        BlockPos first = mid.relative(along, -back);                             // the first wet column on the near side
        int run = 4;
        int near = land(b, first.relative(along, -run)), far = land(b, first.relative(along, width - 1 + run));
        if (near < LEVEL || far < LEVEL || near > LEVEL + 5 || far > LEVEL + 5) return false;
        Plan p = new Plan(b, first.atY(0), along);
        // heights in half blocks, so that one can walk up without jumping
        int crown = Math.max((LEVEL + 4) * 2, Math.max(near, far) * 2 + 3), last = width - 1 + run;
        for (int v = -run; v <= last; v++) {
            int h = Math.min(crown, Math.min((near + 1) * 2 + v + run, (far + 1) * 2 + last - v)), floor = (h >> 1) - 1;
            for (int u = -2; u <= 2; u++) {
                boolean edge = Math.abs(u) == 2;
                for (int y = 1; y <= 4; y++) if (!edge || y > 1) p.clear(u, v, floor + y);
                p.put(u, v, floor, edge ? Brush.pillar(LOG, along.getAxis()) : PLANKS.get().defaultBlockState());
                if (edge) {
                    p.put(u, v, floor + 1, SweetBlocks.CANDY_CANE_FENCE);
                    BlockPos out = p.at(u + Integer.signum(u), v, floor);
                    if (Math.floorMod(v, 3) != 1 && b.isOpen(out)) b.open(out, garland(u > 0 ? p.right : p.right.getOpposite()));
                } else if ((h & 1) == 1) p.put(u, v, floor + 1, Plan.slab(SLAB, false));
                // nothing but air under a step on dry land looks like a mistake
                if (v < 0 || v >= width) for (int y = floor - 1; y > floor - 6 && b.isOpen(p.at(u, v, y)); y--) p.put(u, v, y, edge ? LOG.get() : Blocks.DIRT);
            }
        }
        for (int side = -2; side <= 2; side += 4) {
            for (int v : new int[] {-run, last}) {
                int floor = (v < 0 ? near : far) + 1;
                p.put(side, v, floor, STALK.get());
                p.put(side, v, floor + 1, SweetBlocks.CANDY_CANE_FENCE);
                p.put(side, v, floor + 2, Blocks.LANTERN);
            }
            if (width > 9) for (int v : new int[] {width / 3, width - 1 - width / 3}) {
                for (int y = (Math.min(crown, Math.min((near + 1) * 2 + v + run, (far + 1) * 2 + last - v)) >> 1) - 2; y > LEVEL - 9 && !solid(b, p.at(side, v, y)); y--) p.put(side, v, y, LOG.get());
            }
        }
        b.finish();
        return true;
    }

    private static boolean solid(Brush b, BlockPos p) {
        BlockState s = b.get(p);
        return !s.isAir() && !s.canBeReplaced() && s.getFluidState().isEmpty();
    }

    private static int land(Brush b, BlockPos column) {
        return wet(b, column) ? -99 : b.ground(column.getX(), column.getZ(), -99);
    }

    // ------------------------------------------------------------------------- docks
    /** A small pier over the river with everything on it that is needed to taste it. */
    static boolean dock(Brush b) {
        Shore s = shore(b, 4);
        BlockPos at = b.at();
        if (s == null || at.getY() < LEVEL || at.getY() > LEVEL + 2) return false;
        BlockPos start = at.relative(s.to, s.far - 1);
        int reach = b.in(4, 6);
        for (int u = -2; u <= 2; u += 2) if (!wet(b, start.relative(s.to, reach + 2).relative(s.to.getClockWise(), u)) || land(b, start.relative(s.to.getClockWise(), u).relative(s.to, -1)) > LEVEL + 2) return false;
        pier(new Plan(b, start.atY(LEVEL + 1), s.to), reach, b.chance(0.5));
        b.finish();
        return true;
    }

    static void pier(Plan p, int reach, boolean roofed) {
        pier(p, reach, roofed, "cocoa.dock_" + p.b.in(1, 5), "tasting_dock");
    }

    static void pier(Plan p, int reach, boolean roofed, String sign, String stores) {
        Brush b = p.b;
        for (int v = -2; v <= reach; v++) for (int u = -2; u <= 2; u++) {
            if (Math.abs(u) == 2 && v < 1) continue;
            for (int y = 1; y <= 4; y++) p.clear(u, v, y);
            if (v < 0 && !b.isOpen(p.at(u, v, 0))) continue;                    // on the bank it lies on the ground
            p.put(u, v, 0, Math.abs(u) == 2 ? Brush.pillar(LOG, p.ahead.getAxis()) : b.chance(0.12) ? Plan.slab(SLAB, true) : PLANKS.get().defaultBlockState());
        }
        for (int u = -2; u <= 2; u += 4) for (int v : new int[] {1, reach}) {
            for (int y = -1; y > -9 && !solid(b, p.at(u, v, y)); y--) p.put(u, v, y, LOG.get());
            if (roofed) for (int y = 1; y <= 3; y++) p.put(u, v, y, SweetBlocks.CANDY_CANE_FENCE);
        }
        if (roofed) {                                                             // an awning in the colours of the cane trees
            for (int u = -2; u <= 2; u++) for (int v = 1; v <= reach; v++) p.put(u, v, 4, Blocks.WOOL.pick(Math.floorMod(v, 2) == 0 ? DyeColor.RED : DyeColor.WHITE));
            for (int u = -2; u <= 2; u += 4) for (int v = 2; v < reach; v++) p.open(u, v, 3, garlandOn(p, u));
            p.open(0, reach - 1, 3, Plan.hung(() -> Blocks.LANTERN));
            for (int u = -2; u <= 2; u++) for (int v = 1; v <= reach; v++) p.snow(u, v, 5, 4);
        } else {
            for (int u = -2; u <= 2; u += 4) {
                p.put(u, reach, 1, SweetBlocks.CANDY_CANE_FENCE);
                if (u < 0) p.put(u, reach, 2, Blocks.LANTERN);
                p.put(u, 1, 1, SweetBlocks.CANDY_CANE_FENCE);
            }
        }
        // the counter
        int row = b.chance(0.5) ? -1 : 1;
        p.put(row, 2, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(row, 2, 1), stores);
        p.put(row, 3, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(row, 3, 1), stores);
        p.open(row, 2, 2, mugs(b, true));
        p.open(row, 3, 2, mugs(b, b.chance(0.6)));
        if (b.chance(0.6)) p.put(row, 4, 1, BuiltInRegistries.BLOCK.getValue(Frostbound.id("chocolate_cauldron")));
        p.put(-row, reach, 1, Brush.stairs(() -> Blocks.DARK_OAK_STAIRS, p.ahead.getOpposite(), false));
        if (b.chance(0.5)) p.put(0, reach, 1, Brush.stairs(() -> Blocks.DARK_OAK_STAIRS, p.ahead.getOpposite(), false));
        Clutter.sign(b, p.at(-row, 0, 1), p.ahead.getOpposite(), sign);
        if (b.chance(0.45)) Clutter.rowboat(p, b.chance(0.5) ? -4 : 4, reach - 1, -1, false);
    }

    private static BlockState garlandOn(Plan p, int u) {
        return garland(u > 0 ? p.right.getOpposite() : p.right);
    }

    // ------------------------------------------------------------------------- pines on the hills
    static boolean pine(Brush b) {
        return b.at().getY() >= 70 + b.in(0, 4) && !candy(b.get(b.at())) && Firs.dark(b);
    }

    // ------------------------------------------------------------------------- by the way
    static boolean wayside(Brush b) {
        if (b.at().getY() > 82 || wet(b, b.at()) || b.unevenness(3) > 3) return false;
        Shore s = shore(b, 14);
        Direction look = s == null ? b.side() : s.to;
        Plan p = new Plan(b, b.at(), look);
        if (!b.isOpen(p.at(0, 0, 1)) || !b.isOpen(p.at(0, 0, 3))) return false;
        switch (b.in(0, 6)) {
            case 0 -> picnic(p);
            case 1 -> angler(p, s);
            case 2 -> {
                level(p, -2, -3, 3, 2);
                Clutter.cart(p, 0, 0, 1, true);
                Clutter.goods(b, p.at(3, 1, 1), 3);
                Clutter.sign(b, p.at(-2, 2, 1), look, "cocoa.cart");
            }
            case 3 -> {
                Clutter.snowman(p, 0, 0, 1, look);
                p.open(1, 0, 1, ModBlocks.CANDY_CANE_SPROUT);
                p.open(-1, 0, 2, Blocks.AIR);
                p.open(-1, 1, 1, mugs(b, true));
            }
            case 4 -> nursery(p);
            case 5 -> felled(p);
            default -> {
                pile(b, b.at(), 3, 2, 2, SweetBlocks.MARSHMALLOW_BLOCK.get().defaultBlockState());
                Clutter.fire(p, 0, 3, 1, true);
                p.open(1, 3, 1, mugs(b, false));
            }
        }
        b.finish();
        return true;
    }

    /** Evens out a small rectangle and keeps whatever covers it. */
    static void level(Plan p, int u0, int v0, int u1, int v1) {
        Town.terrace(p, u0, v0, u1, v1);
    }

    /** A cloth on the turf, and lunch on it, frozen between two bites. */
    private static void picnic(Plan p) {
        Brush b = p.b;
        level(p, -2, -2, 2, 2);
        for (int u = -2; u <= 1; u++) for (int v = -1; v <= 1; v++) p.open(u, v, 1, Blocks.CARPET.pick(Math.floorMod(u + v, 2) == 0 ? DyeColor.RED : DyeColor.WHITE));
        p.put(-1, 0, 1, mugs(b, true));
        p.put(0, 1, 1, mugs(b, true));
        p.put(0, 0, 1, Blocks.CAKE.defaultBlockState().setValue(net.minecraft.world.level.block.CakeBlock.BITES, b.in(1, 5)));
        p.open(2, -1, 1, Clutter.barrel(Direction.UP));
        p.open(2, 1, 1, Blocks.LANTERN);
    }

    /** A chair at the water's edge, and a line out with a marshmallow on it. */
    private static void angler(Plan p, @Nullable Shore s) {
        Brush b = p.b;
        if (s == null || s.far > 6) {
            picnic(p);
            return;
        }
        int v = s.far - 1;
        int y = b.ground(p.at(0, v, 0).getX(), p.at(0, v, 0).getZ(), p.o.getY()) - p.o.getY();
        p.open(0, v - 1, y + 1, Brush.stairs(() -> Blocks.DARK_OAK_STAIRS, p.ahead.getOpposite(), false));
        p.open(1, v - 1, y + 1, Clutter.barrel(Direction.UP));
        p.open(1, v - 1, y + 2, mugs(b, true));
        b.stock(p.at(1, v - 1, y + 1), "tasting_dock");
        for (int k = 0; k <= 2; k++) p.open(0, v + k, y + 1 + k, STALK);
        for (int k = 3; k <= 3; k++) p.open(0, v + k, y + 3, Brush.pillar(STALK2, p.ahead.getAxis()));
        BlockPos tip = p.at(0, v + 3, y + 2);
        for (int k = 0; k < 6 && b.isOpen(tip.below(k)); k++) b.open(tip.below(k), Brush.CHAIN);
        Clutter.sign(b, p.at(-1, v - 1, y + 1), p.ahead.getOpposite(), "cocoa.angler");
    }

    private static final Supplier<Block> STALK2 = () -> Blocks.IRON_CHAIN;

    /** Where lollipops come from: beds behind a striped fence, sown in rows, from the first green to the ones that are nearly ripe. */
    private static void nursery(Plan p) {
        Brush b = p.b;
        level(p, -4, -3, 4, 3);
        for (int u = -4; u <= 4; u++) for (int v = -3; v <= 3; v++) {
            boolean rim = Math.abs(u) == 4 || Math.abs(v) == 3;
            if (rim && !(v == 3 && u == 0)) p.open(u, v, 1, SweetBlocks.CANDY_CANE_FENCE);
            if (rim) continue;
            boolean path = v == 0 || u == 0;
            p.put(u, v, 0, path ? Blocks.GRAVEL : SweetBlocks.MINT_SUGAR_GRASS.get());
            if (path) continue;
            int age = u < 0 ? v < 0 ? 0 : 1 : v < 0 ? 2 : 3;
            if (age == 0) p.open(u, v, 1, b.chance(0.7) ? SweetBlocks.MINT_TUFT.get() : ModBlocks.CANDY_CANE_SPROUT.get());
            else if (age == 1 && b.chance(0.8)) p.open(u, v, 1, STALK);
            else if (age == 2 && b.chance(0.85)) p.open(u, v, 1, ModBlocks.SMALL_LOLLIPOPS.get(b.in(0, ModBlocks.SMALL_LOLLIPOPS.size() - 1)));
            else if (age == 3 && u == 2 && v == 2) lolly(b, p.at(u, v, 0), p.right.getAxis(), 1);
        }
        Clutter.sign(b, p.at(1, 4, 1), p.ahead, "cocoa.nursery");
    }

    /** One cane tree less: the stump, the trunk in the snow, and a stack of what has been cut from it. */
    private static void felled(Plan p) {
        Brush b = p.b;
        level(p, -4, -2, 5, 2);
        p.put(-3, 0, 1, tone(0));
        for (int u = -1; u <= 4; u++) p.open(u, 0, 1, tone(u));
        p.open(4, 1, 1, tone(5));
        p.open(4, 2, 1, tone(6));
        p.open(3, 2, 1, tone(7));
        for (int u = -1; u <= 4; u++) p.snow(u, 0, 2, 1);
        for (int u = -2; u <= 0; u++) p.open(u, -2, 1, Brush.pillar(ModBlocks.PEPPERMINT_LOG, p.ahead.getAxis()));
        p.open(-1, -2, 2, Brush.pillar(ModBlocks.PEPPERMINT_LOG, p.ahead.getAxis()));
        p.open(-4, 1, 1, Blocks.SMITHING_TABLE);
        Clutter.sign(b, p.at(-3, 1, 1), p.ahead, "cocoa.felled");
    }
}
