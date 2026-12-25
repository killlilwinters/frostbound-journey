package dev.frostbound.tale.world;

import dev.frostbound.cotton.Cotton;
import dev.frostbound.cotton.Flavor;
import dev.frostbound.cotton.SugarSpinnerBlock;
import dev.frostbound.worldgen.FrostboundBiomes;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

/** What the pickers have left standing between the rows and beside the brook, and what the wind has carried away from them. */
final class OrchardWays {
    private OrchardWays() {}

    private static final Supplier<Block> FENCE = () -> Blocks.PALE_OAK_FENCE, SEAT = () -> Blocks.PALE_OAK_STAIRS, SLAB = () -> Blocks.PALE_OAK_SLAB;

    private static BlockState candy(Brush b) {
        return Cotton.CANDY.get(b.any(Flavor.values())).get().defaultBlockState();
    }

    private static BlockState floss(Brush b) {
        return Cotton.FLOSS.get(b.any(Flavor.values())).get().defaultBlockState();
    }

    private static void sign(Plan p, int u, int v, String key) {
        Clutter.sign(p.b, p.at(u, v, 1), p.ahead, "orchard." + key);
    }

    // ------------------------------------------------------------------------- between the rows
    /** Stands beside a lane and looks at it. */
    static boolean wayside(Brush b) {
        if (b.at().getY() < CocoaValley.LEVEL + 3 || b.unevenness(2) > 3) return false;
        if (b.chance(0.3) && ladder(b)) return true;
        CocoaValley.Shore lane = Orchard.lane(b, 9);
        if (lane == null || !Orchard.open(b, 2)) return false;
        Plan p = new Plan(b, b.at(), lane.to());
        for (int y = 1; y <= 4; y++) if (!b.isOpen(p.at(0, 0, y))) return false;
        switch (b.in(0, 7)) {
            case 0 -> spilled(p);
            case 1 -> picnic(p);
            case 2 -> kite(p);
            case 3 -> honestStall(p);
            case 4 -> scarecrow(p);
            case 5 -> scale(p);
            case 6 -> fence(p);
            default -> den(p);
        }
        b.finish();
        return true;
    }

    /** Somebody has been called to supper in the middle of the picking. */
    private static boolean ladder(Brush b) {
        for (BlockPos q : BlockPos.betweenClosed(b.at().offset(-5, 0, -5), b.at().offset(5, 3, 5))) {
            if (!b.is(q, Cotton.PAPER_STEM) || !b.is(q.above(), Cotton.PAPER_STEM) || b.is(q.below(), Cotton.PAPER_STEM) && b.isOpen(q.below().north())) continue;
            BlockPos stem = q.immutable();
            Direction out = b.side();
            BlockPos foot = stem.relative(out);
            int high = 0;
            while (high < 9 && b.is(stem.above(high), Cotton.PAPER_STEM) && b.isOpen(foot.above(high))) high++;
            if (high < 3 || !b.get(foot.below()).canOcclude()) continue;
            for (int y = 0; y < high; y++) b.force(foot.above(y), Plan.ladder(out));
            Direction side = out.getClockWise();
            for (int k = -1; k <= 1; k += 2) {
                BlockPos basket = foot.relative(side, k).relative(out);
                if (!b.isOpen(basket) || !b.get(basket.below()).canOcclude()) continue;
                b.force(basket, k < 0 ? Blocks.COMPOSTER.defaultBlockState() : Clutter.barrel(Direction.UP));
                if (k > 0) b.stock(basket, "orchard_basket");
            }
            if (b.chance(0.5)) Clutter.sign(b, foot.relative(out, 2), out, "orchard.ladder_" + b.in(1, 3));
            return true;
        }
        return false;
    }

    /** One wheel in the ditch, and the load three terraces further down. */
    private static void spilled(Plan p) {
        Brush b = p.b;
        CocoaValley.level(p, -3, -3, 3, 2);
        Clutter.cart(p, 0, 0, 1, false);
        Flavor f = b.any(Flavor.values());
        SpindleHollow.bale(p, 0, -2, 3, f);
        for (int k = 0; k < 9; k++) {
            BlockPos q = p.at(b.in(-6, 6), b.in(1, 6), 0);
            int y = b.ground(q.getX(), q.getZ(), Settlement.NONE);
            if (y != Settlement.NONE) b.open(q.atY(y + 1), b.chance(0.5) ? Cotton.CANDY.get(f).get().defaultBlockState() : Cotton.FLOSS.get(f).get().defaultBlockState());
        }
        sign(p, -3, 1, "spilled");
    }

    /** A cloth in the colors of the trees, and supper on it. The raccoons have been invited, or think so. */
    private static void picnic(Plan p) {
        Brush b = p.b;
        CocoaValley.level(p, -2, -2, 2, 2);
        DyeColor c = b.any(DyeColor.PINK, DyeColor.YELLOW);
        for (int u = -2; u <= 1; u++) for (int v = -1; v <= 1; v++) p.open(u, v, 1, SpindleHollow.cloth(Math.floorMod(u + v, 2) == 0 ? c : DyeColor.WHITE));
        p.put(-1, 0, 1, CocoaValley.mugs(b, true));
        p.put(0, 1, 1, CocoaValley.mugs(b, true));
        p.put(0, 0, 1, Blocks.CAKE.defaultBlockState().setValue(CakeBlock.BITES, b.in(1, 5)));
        p.open(2, -1, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(2, -1, 1), "orchard_basket");
        p.open(2, 1, 1, Blocks.LANTERN);
        p.open(-3, 1, 1, candy(b));
        if (b.chance(0.5)) sign(p, 1, 2, "picnic");
    }

    /** It flew very well until the first tree. */
    private static void kite(Plan p) {
        Brush b = p.b;
        for (int y = 1; y <= 7; y++) p.open(0, 0, y, FENCE);
        BlockState one = Blocks.WOOL.pick(DyeColor.YELLOW).defaultBlockState(), other = Blocks.WOOL.pick(DyeColor.PINK).defaultBlockState();
        int[][] shape = {{0, 7}, {-1, 8}, {0, 8}, {1, 8}, {-2, 9}, {-1, 9}, {0, 9}, {1, 9}, {2, 9}, {-1, 10}, {0, 10}, {1, 10}, {0, 11}};
        for (int[] q : shape) p.put(q[0], 0, q[1], (q[0] < 0) == (q[1] > 9) ? one : other);
        for (int k = 0; k < 4; k++) p.open(1 + k / 2, 0, 7 - k, Cotton.STRANDS.get(k % 2 == 0 ? Flavor.PINK : Flavor.LEMON).get().defaultBlockState());
        p.open(1, 1, 1, Clutter.crate());
        sign(p, -1, 1, "kite");
    }

    /** A table, a box for the money, and nobody there. */
    private static void honestStall(Plan p) {
        Brush b = p.b;
        CocoaValley.level(p, -2, -2, 2, 2);
        Flavor f = b.any(Flavor.values());
        for (int u = -2; u <= 2; u += 4) for (int y = 1; y <= 3; y++) p.put(u, -1, y, FENCE);
        for (int u = -2; u <= 2; u++) for (int v = -1; v <= 1; v++) p.put(u, v, v == 1 ? 3 : 4, Blocks.WOOL.pick(u % 2 == 0 ? SpindleHollow.dye(f) : DyeColor.WHITE).defaultBlockState());
        for (int u = -1; u <= 1; u++) p.put(u, 0, 1, u == 1 ? Clutter.barrel(Direction.UP) : Plan.slab(SLAB, true));
        b.stock(p.at(1, 0, 1), "hollow_stall");
        p.open(-1, 0, 2, SpindleHollow.spinner(f, b.any(1, 2, SugarSpinnerBlock.DONE)));
        p.open(0, 0, 2, Plan.candles(1));
        sign(p, 2, 1, "stall");
    }

    /** It was made to frighten raccoons. They bring it things. */
    private static void scarecrow(Plan p) {
        Brush b = p.b;
        p.open(0, 0, 1, FENCE);
        p.open(0, 0, 2, Blocks.HAY_BLOCK);
        for (int side = -1; side <= 1; side += 2) p.open(side, 0, 2, FENCE);
        p.open(0, 0, 3, Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.ahead));
        for (int k = 0; k < 6; k++) p.open(b.in(-2, 2), b.in(-1, 2), 1, b.any(floss(b), Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE.defaultBlockState(), floss(b), candy(b)));
        sign(p, 1, 1, "scarecrow");
    }

    private static void scale(Plan p) {
        Brush b = p.b;
        CocoaValley.level(p, -2, -1, 2, 1);
        for (int y = 1; y <= 4; y++) p.put(0, 0, y, FENCE);
        for (int u = -2; u <= 2; u++) if (u != 0) p.put(u, 0, 4, FENCE);
        p.put(-2, 0, 3, Brush.CHAIN);
        p.put(-2, 0, 2, Plan.slab(SLAB, false));
        p.put(2, 0, 3, Brush.CHAIN);
        p.put(2, 0, 2, candy(b));
        p.open(-1, 1, 1, Clutter.barrel(Direction.UP));
        sign(p, 1, 1, "scale");
    }

    /** A length of fence that has combed the wind for years. */
    private static void fence(Plan p) {
        Brush b = p.b;
        for (int u = -4; u <= 4; u++) {
            BlockPos q = p.at(u, 0, 0);
            int y = b.ground(q.getX(), q.getZ(), Settlement.NONE);
            if (y == Settlement.NONE || Math.abs(y - p.o.getY()) > 2) continue;
            b.open(q.atY(y + 1), FENCE);
            if (b.chance(0.45)) b.open(q.atY(y + 2), candy(b));
            else if (Math.abs(u) == 4) b.open(q.atY(y + 2), Blocks.LANTERN.defaultBlockState());
            if (b.chance(0.5)) b.open(q.atY(y + 1).relative(p.ahead, b.any(-1, 1)), floss(b));
        }
    }

    private static void den(Plan p) {
        CocoaValley.level(p, -3, -3, 3, 2);
        SpindleHollow.raccoonHome(p);
        Town.animal(p.b, p.at(0, 3, 1), Cotton.RACCOON.get());
    }

    // ------------------------------------------------------------------------- beside the brook
    static boolean brookside(Brush b) {
        CocoaValley.Shore s = CocoaValley.shore(b, 7);
        if (s == null || CocoaValley.wet(b, b.at()) || b.at().getY() > CocoaValley.LEVEL + 5) return false;
        Plan p = new Plan(b, b.at(), s.to());
        if (!b.isOpen(p.at(0, 0, 1)) || !b.isOpen(p.at(0, 0, 3))) return false;
        switch (b.in(0, 3)) {
            case 0 -> Clutter.sign(b, p.at(0, 0, 1), p.ahead.getOpposite(), "orchard.do_not_wash_" + b.in(1, 4));
            case 1 -> {                                                           // a stone to kneel on, worn hollow, and what is left of supper
                BlockPos q = b.at().relative(s.to(), Math.max(0, s.far() - 1));
                int y = b.ground(q.getX(), q.getZ(), Settlement.NONE);
                if (y == Settlement.NONE) return false;
                b.force(q.atY(y), Blocks.SMOOTH_STONE.defaultBlockState());
                b.open(q.atY(y + 1), Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE.defaultBlockState());
                for (int k = 0; k < 4; k++) b.open(q.atY(y + 1).offset(b.in(-2, 2), 0, b.in(-2, 2)), floss(b));
                Town.animal(b, p.at(0, 0, 1), Cotton.RACCOON.get());
            }
            case 2 -> {                                                           // stones across
                for (int far = Math.max(1, s.far() - 1); far <= 15; far++) {
                    BlockPos q = p.at(0, far, 0).atY(CocoaValley.LEVEL);
                    if (!CocoaValley.wet(b, q)) {
                        if (far > s.far() + 1) break;
                        continue;
                    }
                    if ((far - s.far()) % 2 != 0) continue;
                    for (int y = 0; y >= -5 && !b.level().getFluidState(q.above(y)).isEmpty(); y--) b.force(q.above(y), (y == 0 ? Blocks.CALCITE : Blocks.SNOW_BLOCK).defaultBlockState());
                }
            }
            default -> {                                                          // a chair to look at it from
                p.open(0, 0, 1, Brush.stairs(SEAT, p.ahead.getOpposite(), false));
                p.open(1, 0, 1, Clutter.barrel(Direction.UP));
                p.open(1, 0, 2, CocoaValley.mugs(b, b.chance(0.5)));
                b.stock(p.at(1, 0, 1), "orchard_basket");
                p.open(-1, 0, 1, floss(b));
            }
        }
        b.finish();
        return true;
    }

    // ------------------------------------------------------------------------- on the way there
    /** How far off the orchard begins, up to four hundred blocks, or 999. Asked in rings, for it is asked in every land there is. */
    private static int away(Brush b) {
        Settlement.Land land = Settlement.land(b.level());
        int x = b.at().getX(), z = b.at().getZ();
        for (int far : new int[] {48, 112, 190, 290, 400}) for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4;
            if (land.is(x + (int) (Math.cos(a) * far), z + (int) (Math.sin(a) * far), FrostboundBiomes.COTTON_CANDY_ORCHARD)) return far;
        }
        return 999;
    }

    /** First a thread in a pine, four hundred blocks out. Then more of them. Then tufts on the ground, and once in a while a tree that somebody must have carried there as a cone. */
    static boolean stray(Brush b) {
        if (!b.chance(0.4) || b.level().getBiome(b.at()).is(FrostboundBiomes.COTTON_CANDY_ORCHARD)) return false;
        int far = away(b);
        if (far > 400 || !b.chance(far <= 48 ? 0.9 : far <= 112 ? 0.6 : far <= 190 ? 0.4 : 0.2)) return false;
        Orchard.caught(b, 6, 24);
        if (far > 112) return true;
        Flavor f = b.any(Flavor.values());
        for (int k = 0; k < (far <= 48 ? 5 : 2); k++) {
            int x = b.at().getX() + b.in(-6, 6), z = b.at().getZ() + b.in(-6, 6), y = b.ground(x, z, Settlement.NONE);
            BlockPos q = new BlockPos(x, y + 1, z);
            BlockState tuft = Cotton.FLOSS.get(f).get().defaultBlockState();
            if (y != Settlement.NONE && b.get(q).isAir() && tuft.canSurvive(b.level(), q)) b.open(q, tuft);
        }
        return true;
    }

    /** One of these in the land of the lollipops, where somebody has planted what was left on the stick. */
    static boolean single(Brush b) {
        if (b.at().getY() < CocoaValley.LEVEL + 2 || CocoaValley.wet(b, b.at()) || b.unevenness(2) > 3) return false;
        for (BlockPos p : BlockPos.betweenClosed(b.at().offset(-4, 3, -4), b.at().offset(4, 9, 4))) if (!b.get(p).isAir()) return false;
        return CottonTree.grow(b, b.any(Flavor.values()), b.any(CottonTree.Size.SMALL, CottonTree.Size.MIDDLE, CottonTree.Size.MIDDLE, CottonTree.Size.LARGE));
    }
}
