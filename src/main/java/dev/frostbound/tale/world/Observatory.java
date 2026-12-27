package dev.frostbound.tale.world;

import dev.frostbound.tale.LoreBooks;
import dev.frostbound.tale.ReefBlocks;
import dev.frostbound.tale.StarBlocks;
import dev.frostbound.tale.TelescopeBlock;
import dev.frostbound.worldgen.feature.CanyonWalls;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The Astral Observatory Peaks: brass telescopes as long as a ship, floors that are maps of the sky, and rings of gold that hang over the abyss. */
final class Observatory {
    private static final Supplier<? extends Block> BRASS = StarBlocks.WEATHERED_BRASS_BLOCK, LENS = StarBlocks.OBSERVATORY_LENS_GLASS, LAMP = StarBlocks.COPPER_OBSERVATORY_LAMP;
    private static final Supplier<? extends Block> COPPER = () -> Blocks.CUT_COPPER.waxed().unaffected(), ROD = () -> Blocks.LIGHTNING_ROD.waxed().unaffected();
    private static final Catwalk.Timber GANTRY = new Catwalk.Timber(b -> Blocks.SPRUCE_PLANKS.defaultBlockState(), () -> Blocks.SPRUCE_LOG, () -> Blocks.SPRUCE_STAIRS, () -> Blocks.SPRUCE_FENCE,
        () -> Blocks.SPRUCE_FENCE, LAMP);
    private static final int NONE = Integer.MIN_VALUE;

    private Observatory() {}

    private static BlockState paving(Brush b) {
        double k = b.random().nextDouble();
        return (k < 0.36 ? Blocks.COBBLED_DEEPSLATE : k < 0.62 ? Blocks.ANDESITE : k < 0.80 ? Blocks.STONE : k < 0.92 ? Blocks.COBBLESTONE : Blocks.SNOW_BLOCK).defaultBlockState();
    }

    private static BlockState masonry(Brush b) {
        return (b.chance(0.6) ? Blocks.STONE_BRICKS : b.chance(0.5) ? Blocks.COBBLED_DEEPSLATE : Blocks.ANDESITE).defaultBlockState();
    }

    private static double octagon(double x, double z) {
        return Math.max(Math.max(Math.abs(x), Math.abs(z)), (Math.abs(x) + Math.abs(z)) * 0.7071);
    }

    // ------------------------------------------------------------------------- terraces
    /** Levels an eight-sided deck into the slope, with a wall under it where it stands out over the valley. */
    private static void deck(Plan p, int cu, int cv, double r, int y, int headroom) {
        Brush b = p.b;
        int e = (int) Math.ceil(r);
        for (int u = -e; u <= e; u++) for (int v = -e; v <= e; v++) {
            double d = octagon(u, v);
            if (d > r) continue;
            for (int k = headroom; k >= 1; k--) p.clear(cu + u, cv + v, y + k);
            p.put(cu + u, cv + v, y, paving(b));
            for (int k = 1; k <= 14; k++) {
                BlockPos q = p.at(cu + u, cv + v, y - k);
                if (!b.isOpen(q) && k > 1) break;
                if (d > r - 1.2 || k < 3) b.force(q, masonry(b));
            }
        }
    }

    /** The map of the sky, let into the floor and framed in gold. */
    private static void mosaic(Plan p, int cu, int cv, double r, int y) {
        int e = (int) Math.ceil(r) + 1;
        for (int u = -e; u <= e; u++) for (int v = -e; v <= e; v++) {
            double d = octagon(u, v);
            BlockPos q = p.at(cu + u, cv + v, y);
            if (d <= r) p.set(q, StarBlocks.STAR_CHART_TILE.get().at(q));
            else if (d <= r + 1) p.set(q, StarBlocks.GILDED_CONSTELLATION_TILE.get().defaultBlockState());
        }
    }

    /** A copper post with an arm, and a lamp that hangs from it toward {@code to}. */
    private static void post(Plan p, int u, int v, int y, Direction to) {
        BlockPos foot = p.at(u, v, y + 1);
        if (!p.b.reach(foot)) return;
        p.set(foot, COPPER.get().defaultBlockState());
        for (int k = 1; k <= 3; k++) p.set(foot.above(k), ROD.get().defaultBlockState());
        p.set(foot.above(4), COPPER.get().defaultBlockState());
        BlockPos arm = foot.above(4).relative(to);
        p.set(arm, Blocks.CUT_COPPER_SLAB.waxed().unaffected().defaultBlockState().setValue(net.minecraft.world.level.block.SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP));
        p.set(arm.below(), Plan.hung(LAMP));
    }

    /** A fence round the open sides of a deck, but only where there is a drop behind it. */
    private static void railing(Plan p, int cu, int cv, double r, int y) {
        Brush b = p.b;
        int e = (int) Math.ceil(r);
        for (int u = -e; u <= e; u++) for (int v = -e; v <= e; v++) {
            double d = octagon(u, v);
            if (d > r || d <= r - 1 && octagon(Math.abs(u) + 1, v) <= r && octagon(u, Math.abs(v) + 1) <= r) continue;
            if (octagon(Math.abs(u) + 1, v) <= r && octagon(u, Math.abs(v) + 1) <= r) continue;
            BlockPos q = p.at(cu + u, cv + v, y + 1), beyond = p.at(cu + u + Integer.signum(u) * 2, cv + v + Integer.signum(v) * 2, y);
            int g = b.ground(beyond.getX(), beyond.getZ(), y);
            if (g < p.o.getY() + y - 2 && b.isOpen(q)) p.set(q, Blocks.SPRUCE_FENCE.defaultBlockState());
        }
    }

    // ------------------------------------------------------------------------- telescopes
    /**
     * A telescope on a frame of timber. It stands on (cu, cv) and looks along the plan and up into the sky; {@code size} is the length of the barrel.
     * The barrel is made of three sections, each wider than the last, with a band of copper at every joint and the lens set back behind its rim.
     */
    private static void telescope(Plan p, int cu, int cv, int y, int size, double tilt) {
        Brush b = p.b;
        int legs = size > 13 ? 7 : 5, span = size > 13 ? 3 : 2;
        for (int su = -1; su <= 1; su += 2) for (int sv = -1; sv <= 1; sv += 2) {
            p.put(cu + su * span, cv + sv * 2, y + 1, BRASS);
            for (int k = 2; k <= legs; k++) p.put(cu + su * span, cv + sv * 2, y + k, Brush.pillar(() -> Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.Y));
        }
        for (int su = -1; su <= 1; su += 2) {
            for (int v = -2; v <= 2; v++) p.put(cu + su * span, cv + v, y + legs, Brush.pillar(() -> Blocks.STRIPPED_DARK_OAK_LOG, p.ahead.getAxis()));
            for (int v = -1; v <= 1; v++) p.put(cu + su * span, cv + v, y + 3, Blocks.DARK_OAK_PLANKS);
            p.put(cu + su * span, cv, y + legs + 1, BRASS);
            for (int k = 1; k <= legs; k++) p.put(cu + su * (span + 1), cv + 2, y + k, Plan.ladder(su > 0 ? p.right : p.right.getOpposite()));
            p.open(cu + su * span, cv - 1, y + 4, Brush.stairs(() -> Blocks.DARK_OAK_STAIRS, p.ahead.getOpposite(), true));
        }
        for (int u = -span + 1; u < span; u++) {
            p.put(cu + u, cv - 2, y + 3, Brush.pillar(() -> Blocks.STRIPPED_DARK_OAK_LOG, p.right.getAxis()));
            p.put(cu + u, cv + 2, y + legs, Brush.pillar(() -> Blocks.STRIPPED_DARK_OAK_LOG, p.right.getAxis()));
        }
        // the barrel
        double cos = Math.cos(tilt), sin = Math.sin(tilt), py = y + legs + 2.0, back = size * 0.32, front = size - back, wide = size > 13 ? 3.1 : 2.4;
        int e = size + 2;
        for (int v = -e; v <= e; v++) for (int h = -e; h <= e; h++) for (int u = -4; u <= 4; u++) {
            double t = v * cos + h * sin, across = -v * sin + h * cos;
            if (t < -back || t > front) continue;
            double part = (t + back) / size, r = part < 0.22 ? wide * 0.45 : part < 0.62 ? wide * 0.72 : wide, d = octagon(u, across);
            if (d > r + 0.35) continue;
            boolean shell = d > r - 0.75, end = t < -back + 1;
            boolean band = Math.abs(part - 0.22) * size < 0.6 || Math.abs(part - 0.62) * size < 0.6;
            BlockState s = shell || end ? band ? COPPER.get().defaultBlockState() : BRASS.get().defaultBlockState() : t > front - 2.6 && t <= front - 1.3 ? LENS.get().defaultBlockState() : Brush.AIR;
            p.put(cu + u, cv + v, (int) Math.round(py) + h, s);
        }
        // the eyepiece on its pedestal behind the frame, a step to stand on, and a lamp
        BlockPos stand = p.at(cu, cv - 4, y + 1);
        p.set(stand, Blocks.CHISELED_COPPER.waxed().unaffected().defaultBlockState());
        p.set(stand.above(), StarBlocks.BRASS_TELESCOPE.get().defaultBlockState().setValue(TelescopeBlock.FACING, p.ahead));
        for (int u = -1; u <= 1; u += 2) if (b.isOpen(p.at(cu + u, cv - 4, y + 1))) p.set(p.at(cu + u, cv - 4, y + 1), Brush.stairs(() -> Blocks.DARK_OAK_STAIRS, u > 0 ? p.right.getOpposite() : p.right, false));
        for (int k = 0; k < 2; k++) b.hang(p.at(cu + (k == 0 ? -1 : 1), cv + 2, y + legs - 1), 0, LAMP);
    }

    // ------------------------------------------------------------------------- the rings
    /** Rings of brass, one inside the other, with a star in the middle. Hangs freely in the air. */
    private static boolean sphere(Plan p, int cu, int cv, int cy, int r) {
        Brush b = p.b;
        int blocked = 0, seen = 0;
        for (int u = -r; u <= r; u += 3) for (int v = -r; v <= r; v += 3) for (int y = -r; y <= r; y += 3) {
            if (u * u + v * v + y * y > r * r) continue;
            seen++;
            if (!b.reach(p.at(cu + u, cv + v, cy + y)) || !b.isOpen(p.at(cu + u, cv + v, cy + y))) blocked++;
        }
        if (blocked * 9 > seen) return false;
        int inner = Math.max(4, r - 3);
        BlockState brass = BRASS.get().defaultBlockState();
        double lean = b.any(-1, 1) * 0.42, cos = Math.cos(lean), sin = Math.sin(lean);
        for (int u = -r - 1; u <= r + 1; u++) for (int v = -r - 1; v <= r + 1; v++) for (int y = -r - 1; y <= r + 1; y++) {
            boolean meridian = v == 0 && Math.abs(Math.hypot(u, y) - r) < 0.68, cross = u == 0 && Math.abs(Math.hypot(v, y) - r) < 0.68, equator = y == 0 && Math.abs(Math.hypot(u, v) - r) < 0.68;
            // the small ring leans over: its plane is turned about the axis v
            double a = u * cos + y * sin, up = -u * sin + y * cos;
            boolean tilted = Math.abs(up) < 0.55 && Math.abs(Math.hypot(a, v) - inner) < 0.70;
            if (!meridian && !cross && !equator && !tilted) continue;
            BlockPos q = p.at(cu + u, cv + v, cy + y);
            if (b.reach(q) && b.isOpen(q)) p.set(q, tilted && !meridian && !cross && !equator && (u + v) % 4 == 0 ? COPPER.get().defaultBlockState() : brass);
        }
        BlockState amber = ReefBlocks.GLOWSTONES.get(6).get().defaultBlockState();
        for (int s = -1; s <= 1; s += 2) for (int k = 0; k < 2; k++) {                                   // nodes where the rings meet
            BlockPos node = k == 0 ? p.at(cu + s * r, cv, cy) : p.at(cu, cv + s * r, cy);
            p.set(node, amber);
            Direction out = k == 0 ? s > 0 ? p.right : p.right.getOpposite() : s > 0 ? p.ahead : p.ahead.getOpposite();
            b.open(node.relative(out), StarBlocks.CELESTIAL_STAR_CRYSTAL.get().defaultBlockState().setValue(AmethystClusterBlock.FACING, out));
            b.hang(node.below(), b.in(1, 2), LAMP);
        }
        // the star in the middle, between two chains
        for (int y = r - 1; y >= -r + 1; y--) {
            BlockPos q = p.at(cu, cv, cy + y);
            if (Math.abs(y) <= 1) p.set(q, y == 0 ? amber : brass);
            else if (b.get(q).isAir()) b.force(q, Brush.CHAIN);
        }
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos q = p.at(cu, cv, cy).relative(d);
            p.set(q, brass);
            b.open(q.relative(d), StarBlocks.CELESTIAL_STAR_CRYSTAL.get().defaultBlockState().setValue(AmethystClusterBlock.FACING, d));
        }
        for (int k = 0; k < 7; k++) {                                                                      // and small ones on the rings
            double a = b.turn();
            BlockPos q = p.at(cu + (int) Math.round(Math.cos(a) * r), cv, cy + (int) Math.round(Math.sin(a) * r));
            if (b.get(q).is(BRASS.get())) b.open(q.below(), StarBlocks.CELESTIAL_STAR_CRYSTAL.get().defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.DOWN));
        }
        return true;
    }

    // ------------------------------------------------------------------------- the landmarks
    /** The way down the slope from here, by the ground {@code far} blocks off. */
    private static Direction downhill(Brush b, BlockPos o, int far) {
        Direction best = Direction.NORTH;
        int low = Integer.MAX_VALUE;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int y = b.ground(o.getX() + d.getStepX() * far, o.getZ() + d.getStepZ() * far, Integer.MAX_VALUE);
            if (y < low) {
                low = y;
                best = d;
            }
        }
        return best;
    }

    /** The whole observatory: the great telescope on its deck, two steps down the plaza with the chart, and the rings over the drop in front of it. */
    static boolean grand(Brush at, Direction out) {
        BlockPos middle = new BlockPos((at.at().getX() & ~15) + 8, at.at().getY(), (at.at().getZ() & ~15) + 8);
        BlockPos heart = middle.relative(out, -4);
        int y = at.ground(heart.getX(), heart.getZ(), NONE), behind = at.ground(middle.relative(out, -14).getX(), middle.relative(out, -14).getZ(), NONE);
        if (y == NONE || behind == NONE || behind - y > 15 || y - behind > 10) return false;
        for (int u = -7; u <= 7; u += 7) for (int v = -10; v <= 3; v += 6) {
            BlockPos q = middle.relative(out, v).relative(out.getClockWise(), u);
            int g = at.ground(q.getX(), q.getZ(), NONE);
            if (g == NONE || Math.abs(g - y) > 15) return false;
        }
        Brush b = at.moved(middle.atY(y));
        Plan p = new Plan(b, b.at(), out);
        deck(p, 0, -3, 7.5, 0, 14);                                                                       // the lower one first: it clears the air above it, and the upper one reaches over it
        deck(p, 0, -13, 6.6, 2, 18);
        mosaic(p, 0, -2, 4.2, 0);
        mosaic(p, 0, -13, 4.2, 2);
        for (int u = -2; u <= 2; u++) for (int s = 0; s < 2; s++) {                                        // the steps between them
            p.put(u, -8 + s, 2 - s, Brush.stairs(() -> Blocks.STONE_BRICK_STAIRS, out.getOpposite(), false));
            for (int k = 1; k <= 3; k++) p.clear(u, -8 + s, 2 - s + k);
            if (s == 0) p.put(u, -8, 1, masonry(b));
        }
        telescope(p, 0, -12, 2, b.in(16, 18), Math.toRadians(b.in(46, 56)));
        railing(p, 0, -3, 7.5, 0);
        railing(p, 0, -13, 6.6, 2);
        for (int s = -1; s <= 1; s += 2) {
            Direction in = s > 0 ? p.right.getOpposite() : p.right;
            post(p, s * 6, -5, 0, in);
            post(p, s * 6, 1, 0, in);
            post(p, s * 5, -16, 2, in);
            for (int v = -4; v <= -2; v++) p.open(s * 6, v, 1, Brush.stairs(() -> Blocks.STONE_BRICK_STAIRS, s > 0 ? p.right : p.right.getOpposite(), false));   // benches that face the chart
        }
        p.put(-3, -17, 3, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, out));
        b.stock(p.at(-3, -17, 3), "astronomer_chest");
        p.put(-2, -18, 3, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        p.put(-2, -18, 4, LAMP);
        p.put(3, -17, 3, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, out).setValue(LecternBlock.HAS_BOOK, true));
        if (b.level().getBlockEntity(p.at(3, -17, 3)) instanceof LecternBlockEntity desk) desk.setBook(LoreBooks.of("stars"));
        p.put(2, -18, 3, Blocks.CARTOGRAPHY_TABLE);
        sphere(p, 0, 13, 5, 7);
        p.finish();
        return true;
    }

    /** A smaller chart with lamps round it, for a rest on the way up. */
    static boolean plaza(Brush b) {
        if (b.unevenness(6) > 9 || b.near(StarBlocks.STAR_CHART_TILE, 14, -8, 8, 2)) return false;
        Plan p = new Plan(b, b.at(), downhill(b, b.at(), 10));
        deck(p, 0, 0, 5.5, 0, 9);
        mosaic(p, 0, 0, 3.2, 0);
        railing(p, 0, 0, 5.5, 0);
        for (int s = -1; s <= 1; s += 2) {
            post(p, s * 4, 3, 0, s > 0 ? p.right.getOpposite() : p.right);
            p.open(s * 5, -1, 1, Brush.stairs(() -> Blocks.STONE_BRICK_STAIRS, s > 0 ? p.right : p.right.getOpposite(), false));
            p.open(s * 5, 0, 1, Brush.stairs(() -> Blocks.STONE_BRICK_STAIRS, s > 0 ? p.right : p.right.getOpposite(), false));
        }
        p.put(0, 4, 1, Blocks.CHISELED_COPPER.waxed().unaffected());
        p.put(0, 4, 2, StarBlocks.BRASS_TELESCOPE.get().defaultBlockState().setValue(TelescopeBlock.FACING, p.ahead));
        if (b.chance(0.45)) {
            p.put(-3, -4, 1, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, p.ahead));
            b.stock(p.at(-3, -4, 1), "astronomer_chest");
        }
        p.finish();
        return true;
    }

    /** A telescope by itself on a spur of rock. */
    static boolean outlook(Brush b) {
        if (b.unevenness(5) > 9 || b.near(BRASS, 15, -2, 12, 3)) return false;
        Plan p = new Plan(b, b.at(), downhill(b, b.at(), 9));
        deck(p, 0, -1, 5.6, 0, 15);
        telescope(p, 0, 0, 0, b.in(11, 13), Math.toRadians(b.in(38, 55)));
        railing(p, 0, -1, 5.6, 0);
        post(p, b.any(-4, 4), -3, 0, p.ahead);
        p.finish();
        return true;
    }

    /** Rings over a drop, beside the rock but touching nothing. */
    static boolean armillary(Brush at) {
        BlockPos c = new BlockPos((at.at().getX() & ~15) + 8, 0, (at.at().getZ() & ~15) + 8);
        int below = at.ground(c.getX(), c.getZ(), NONE), r = at.in(7, 9);
        if (below == NONE) return false;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int rim = at.ground(c.getX() + d.getStepX() * (r + 6), c.getZ() + d.getStepZ() * (r + 6), NONE);
            if (rim == NONE || rim - below < 6) continue;
            int y = Math.max(rim + 2, below + r + 3);
            Brush b = at.moved(c.atY(y));
            if (sphere(new Plan(b, b.at(), d), 0, 0, 0, r)) return true;
        }
        return false;
    }

    /** Walks of timber along the cliffs, with copper lamps. */
    static boolean gantry(Brush b) {
        CanyonWalls.Spot s = CanyonWalls.find(b.level(), b.random(), b.at(), 7, 40);
        if (s == null || s.rim() - s.foot() < 7) return false;
        int y = s.foot() + b.in(4, Math.max(4, s.rim() - s.foot() - 2));
        int[] face = Catwalk.faces(b, s.open(), s.out(), b.in(6, 10), y);
        return Catwalk.along(b, s.open(), s.out(), face, y, GANTRY, 14);
    }

    /** A boulder of granite in which stars have stuck. */
    static boolean starstone(Brush b) {
        double rx = 1.4 + 1.6 * b.random().nextDouble(), rz = 1.4 + 1.6 * b.random().nextDouble(), h = 1.6 + 1.6 * b.random().nextDouble();
        Block rock = b.any(Blocks.GRANITE, Blocks.ANDESITE, Blocks.STONE);
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) for (int y = -1; y <= 4; y++) {
            double d = x * x / (rx * rx) + z * z / (rz * rz) + y * y / (h * h) + 0.3 * b.random().nextDouble();
            if (d < 1.1 && !b.get(b.at().offset(x, y - 1, z)).isAir()) b.open(b.at().offset(x, y, z), rock.defaultBlockState());
        }
        for (int k = 0; k < 16; k++) {
            BlockPos q = b.at().offset(b.in(-3, 3), b.in(0, 4), b.in(-3, 3));
            if (!b.get(q).is(rock)) continue;
            Direction d = b.any(Direction.UP, Direction.UP, b.side());
            b.open(q.relative(d), StarBlocks.CELESTIAL_STAR_CRYSTAL.get().defaultBlockState().setValue(AmethystClusterBlock.FACING, d));
        }
        return true;
    }
}
