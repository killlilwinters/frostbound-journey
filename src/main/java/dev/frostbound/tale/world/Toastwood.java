package dev.frostbound.tale.world;

import dev.frostbound.registry.ModBlocks;
import dev.frostbound.sweet.SweetBlocks;
import dev.frostbound.worldgen.FrostboundBiomes;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Camp Toastwood, a winter camp for children: thirty-one of them, four grown-ups and a llama. They are safe. Nobody has judged the marshmallow sculptures, though. docs/spec/AM10_stories.md has the story. */
final class Toastwood {
    private static final int LEVEL = CocoaValley.LEVEL, CELL = 384, POOL = 0;

    private Toastwood() {}

    // ------------------------------------------------------------------------- where it stands
    /** On the flats, with a warm pool in front. */
    private static Settlement.Site fit(Settlement.Land land, int x, int z, long seed) {
        if (Math.abs(Math.floorMod(x, CELL) - CELL / 2) > 130 || Math.abs(Math.floorMod(z, CELL) - CELL / 2) > 130) return null;
        int mid = land.height(x, z);
        if (mid < LEVEL + 1 || mid > LEVEL + 9) return null;
        Direction front = null;
        int pool = 0;
        for (int step = 14; step <= 38 && front == null; step += 4) for (Direction d : Direction.Plane.HORIZONTAL) if (front == null && land.height(x + d.getStepX() * step, z + d.getStepZ() * step) < LEVEL) {
            front = d;
            pool = step;
        }
        if (front == null && !land.last()) return null;
        Settlement.Site s = new Settlement.Site(new BlockPos(x, mid, z), front == null ? Direction.SOUTH : front, new int[] {pool}, seed);
        int good = 0, dry = 0;
        for (int u = -28; u <= 28; u += 14) for (int v = -28; v <= 14; v += 14) {
            BlockPos q = s.at(u, v, 0);
            int h = land.height(q.getX(), q.getZ());
            if (h >= LEVEL) dry++;
            if (h >= LEVEL && Math.abs(h - mid) <= 5 && land.is(q.getX(), q.getZ(), FrostboundBiomes.MARSHMALLOW_SNOWDRIFTS)) good++;
        }
        return good >= (land.last() ? 13 : 16) && dry >= 16 ? s : null;
    }

    // ------------------------------------------------------------------------- what stands where
    private static Town.Lot[] plan(Settlement.Site s) {
        List<Town.Lot> lots = new ArrayList<>();
        int end = s.lie()[POOL] == 0 ? 40 : s.lie()[POOL] - 3;
        lots.add(new Town.Lot(0, 0, 8, Toastwood::fire));
        if (s.lie()[POOL] > 0) lots.add(new Town.Lot(0, end - 1, 4, Toastwood::jetty));
        lots.add(new Town.Lot(0, -35, 5, Toastwood::gate));
        lots.add(new Town.Lot(0, -21, 9, Toastwood::gallery));
        place(lots, end, 9, Toastwood::mess, -22, -9, 22, -9, -24, -26);
        place(lots, end, 6, Toastwood::office, 19, -14, -19, -14, 22, 4);
        String[] patrols = {"owls", "foxes", "hares", "badgers", "moles"};
        int[][] near = {{-13, 5}, {13, 5}, {-14, 14, -22, 8}, {14, 14, 22, 8}, {-23, 7, 23, 9, 22, -2}};
        for (int k = 0; k < patrols.length; k++) {
            int n = k;
            place(lots, end, 4, (p, b, site) -> tent(p, b, site, patrols[n], n), near[k]);
        }
        place(lots, end, 6, Toastwood::bounce, 34, -4, 33, 9, -36, 2, 28, -30);
        place(lots, end, 7, Toastwood::course, -36, -10, -34, 8, 36, -18, -28, -36);
        place(lots, end, 2, Toastwood::hut, 13, -30, -14, -34, 30, -20, -30, -22);
        place(lots, end, 3, Toastwood::stable, -11, -10, 10, -11, 12, -20, -12, -24);
        return lots.toArray(Town.Lot[]::new);
    }

    private static void place(List<Town.Lot> lots, int end, int half, Town.Part part, int... places) {
        for (int k = 0; k < places.length; k += 2) {
            int u = places[k], v = places[k + 1];
            if (v + half > end + 4 || !Landing.free(lots, u, v, half)) continue;
            lots.add(new Town.Lot(u, v, half, part));
            return;
        }
    }

    static final Town TOWN = new Town(new Settlement.Kind(FrostboundBiomes.MARSHMALLOW_SNOWDRIFTS, CELL, 48, 160, 1.0, 9103, Toastwood::fit), 7,
        b -> (b.chance(0.5) ? Blocks.COARSE_DIRT : b.chance(0.6) ? SweetBlocks.GRAHAM_WAFER_STONE.get() : Blocks.GRAVEL).defaultBlockState(), SweetBlocks.DARK_CHOCOLATE_FENCE, () -> Blocks.LANTERN, Toastwood::plan);

    private static final Supplier<Block> LOG = () -> SweetBlocks.DARK_CHOCOLATE_LOG.get(), PLANKS = () -> SweetBlocks.DARK_CHOCOLATE_PLANKS.get(), SEAT = () -> SweetBlocks.DARK_CHOCOLATE_STAIRS.get(), SLAB = () -> SweetBlocks.DARK_CHOCOLATE_SLAB.get(),
        FENCE = () -> SweetBlocks.DARK_CHOCOLATE_FENCE.get(), WAFER = () -> SweetBlocks.GRAHAM_WAFER_STONE.get();

    private static final House.Style STYLE = new House.Style(b -> SweetBlocks.GRAHAM_WAFER_STONE.get().defaultBlockState(), b -> SweetBlocks.GRAHAM_WAFER_STONE.get().defaultBlockState(), LOG, () -> Blocks.SPRUCE_PLANKS, SEAT, SLAB, FENCE, SEAT, SLAB, PLANKS,
        () -> Blocks.SPRUCE_DOOR, () -> Blocks.SPRUCE_TRAPDOOR, () -> Blocks.LANTERN, 0.0);

    private static BlockState log(Direction.Axis axis) {
        return Brush.pillar(LOG, axis);
    }

    /** The same place, but looking at whatever lies at the heart of the camp. */
    private static Plan toFire(Plan p, Settlement.Site s) {
        int u = s.u(p.o.getX(), p.o.getZ()), v = s.v(p.o.getX(), p.o.getZ());
        Direction to = Math.abs(u) > Math.abs(v) ? u > 0 ? p.right.getOpposite() : p.right : v > 0 ? p.ahead.getOpposite() : p.ahead;
        return new Plan(p.b, p.o, to);
    }

    // ------------------------------------------------------------------------- the great fire
    /** Two rings of logs, enough for thirty-one and four. Every mug is still where it was put down. */
    private static void fire(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -8, -8, 8, 8);
        for (int u = -8; u <= 8; u++) for (int v = -8; v <= 8; v++) {
            double d = Math.hypot(u, v);
            if (d < 1.6) p.put(u, v, 0, Blocks.COARSE_DIRT);
            else if (d < 7.8 && b.chance(d < 5.6 ? 1.0 : 0.6)) p.put(u, v, 0, Blocks.DIRT_PATH);       // no snow stays as near as this
        }
        for (int u = -1; u <= 1; u++) for (int v = -1; v <= 1; v++) if (u == 0 || v == 0) p.put(u, v, 1, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, false));
        for (int k = 0; k < 4; k++) {                                                                  // logs leaning over the flames
            int u = k % 2 == 0 ? 0 : k == 1 ? 2 : -2, v = k % 2 == 1 ? 0 : k == 0 ? 2 : -2;
            p.put(u, v, 1, log(k % 2 == 0 ? p.right.getAxis() : p.ahead.getAxis()));
        }
        for (double r : new double[] {4.4, 6.6}) for (int u = -8; u <= 8; u++) for (int v = -8; v <= 8; v++) {
            double d = Math.hypot(u, v);
            if (Math.abs(d - r) > 0.5 || Math.abs(u) < 2 || Math.abs(v) < 2 || r > 5 && v > 2) continue;
            boolean side = Math.abs(u) > Math.abs(v);
            if (b.chance(0.26)) {                                                                      // a log to put things on, or a seat
                p.put(u, v, 1, log(side ? p.ahead.getAxis() : p.right.getAxis()));
                p.open(u, v, 2, b.chance(0.75) ? CocoaValley.mugs(b, true) : Blocks.CARPET.pick(b.any(DyeColor.YELLOW, DyeColor.GREEN, DyeColor.ORANGE)).defaultBlockState());
            } else p.put(u, v, 1, Brush.stairs(SEAT, side ? u > 0 ? p.right : p.right.getOpposite() : v > 0 ? p.ahead : p.ahead.getOpposite(), false));
        }
        for (int u = -7; u <= 7; u += 14) for (int v = -7; v <= 7; v += 14) {
            for (int y = 1; y <= 4; y++) p.put(u, v, y, y < 4 ? log(Direction.Axis.Y) : log(p.right.getAxis()));
            int in = -Integer.signum(u);
            p.put(u + in, v, 4, log(p.right.getAxis()));
            b.hang(p.at(u + in, v, 3), 0, () -> Blocks.LANTERN);
            p.snow(u, v, 5, 4);
            p.snow(u + in, v, 5, 4);
        }
        // the flag, quilted by everybody together
        for (int y = 1; y <= 9; y++) p.put(-3, -7, y, FENCE);
        for (int w = 0; w < 4; w++) for (int y = 7; y <= 9; y++) p.put(-3 + 1 + w, -7, y, Blocks.WOOL.pick((w + y) % 3 == 0 ? DyeColor.BROWN : (w + y) % 3 == 1 ? DyeColor.YELLOW : DyeColor.ORANGE));
        Clutter.sign(b, p.at(2, -6, 1), p.ahead, "camp.fire");
        Clutter.sign(b, p.at(3, 7, 1), p.ahead.getOpposite(), "camp.song");
        Clutter.woodpile(p, 4, -8, 1, LOG);
        p.put(-2, 6, 0, Blocks.COARSE_DIRT);                                       // they do not lie on a trodden path
        p.open(-2, 6, 1, SweetBlocks.CHOCOLATE_PEBBLES);
    }

    // ------------------------------------------------------------------------- the contest
    private static final String[][] RABBIT = {{"WWW", "WWW", "W.W"}, {"WWW", "WWW", "..."}, {"WWW", "WPW", "..."}, {"WWW", "CWC", "..."}, {"W.W", "...", "..."}, {"P.P", "...", "..."}},
        CASTLE = {{"WWWWW", "W...W", "W.P.W", "W...W", "WW.WW"}, {"WWWWW", "W...W", "W.P.W", "W...W", "WWWWW"}, {"T.T.T", ".....", "T.P.T", ".....", "T.T.T"}, {".....", ".....", "..T..", ".....", "....."}},
        DUCK = {{".TTT..", "TTTTT.", ".TTT.."}, {"TTTT..", "TTTTT.", "TTTT.."}, {"......", "...TT.", "......"}, {"...TT.", "...TTG", "...TT."}, {"......", "...TT.", "......"}},
        SNAIL = {{"WWWWWWW"}, {".PPP.WW"}, {".PTP..W"}, {".PPP..W"}},
        WHALE = {{"..WWWW", ".WWWWW", "..WWWW"}, {"W.WWWW", "WWWWWW", "W.WWWC"}, {"......", "..WWW.", "......"}, {"......", "...P..", "......"}, {"......", "..PPP.", "......"}},
        LLAMA = {{"W..W", "W..W"}, {"WWWW", "WWWW"}, {"WWWW", "WWWW"}, {"...W", "...W"}, {"...WW", "...WC"}, {"...WW", "...WW"}, {"...T.", "...T."}};

    /** Rows from the back to the front, layers from below. */
    private static void sculpt(Plan p, int u0, int v0, String[]... layers) {
        for (int y = 0; y < layers.length; y++) for (int v = 0; v < layers[y].length; v++) for (int u = 0; u < layers[y][v].length(); u++) {
            Supplier<? extends Block> s = switch (layers[y][v].charAt(u)) {
                case 'W' -> SweetBlocks.MARSHMALLOW_BLOCK;
                case 'P' -> SweetBlocks.PINK_MARSHMALLOW_BLOCK;
                case 'T' -> SweetBlocks.TOASTED_MARSHMALLOW_BLOCK;
                case 'C' -> PLANKS;
                case 'G' -> WAFER;
                default -> null;
            };
            if (s != null) p.put(u0 + u, v0 + v, y + 1, s);
        }
    }

    /** Six works in two rows with the way from the gate between them. The seventh was a dragon. */
    private static void gallery(Plan at, Brush b, Settlement.Site s) {
        Town.terrace(at, -10, -9, 10, 9);
        String[][][] left = {RABBIT, SNAIL, WHALE}, right = {CASTLE, LLAMA, DUCK};
        for (int side = -1; side <= 1; side += 2) {
            Plan p = new Plan(b, at.o, side < 0 ? at.right : at.right.getOpposite());                 // looks at the way
            for (int k = 0; k < 3; k++) {
                String[][] work = side < 0 ? left[k] : right[k];
                int mid = -6 + k * 6, wide = work[0][0].length(), deep = work[0].length, u0 = mid - wide / 2, v0 = -4 - deep;
                for (int u = u0 - 1; u <= u0 + wide; u++) for (int v = v0 - 1; v <= v0 + deep; v++) p.put(u, v, 0, u == u0 - 1 || u == u0 + wide || v == v0 - 1 || v == v0 + deep ? PLANKS : WAFER);
                sculpt(p, u0, v0, work);
                Clutter.sign(b, p.at(mid, v0 + deep + 1, 1), p.ahead, "camp.art_" + (side < 0 ? k + 1 : k + 4));
            }
        }
        // the table of the jury, right on the way
        for (int u = -1; u <= 1; u++) at.put(u, 6, 1, u == 0 ? Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, at.ahead.getOpposite()) : Plan.counter(SLAB));
        b.stock(at.at(0, 6, 1), "contest_prize");
        at.open(-1, 6, 2, CocoaValley.mugs(b, true));
        at.open(1, 6, 2, Blocks.LANTERN);
        for (int u = -1; u <= 1; u++) at.open(u, 8, 1, Brush.stairs(SEAT, at.ahead, false));
        Clutter.sign(b, at.at(2, 5, 1), at.ahead.getOpposite(), "camp.judge");
        Clutter.sign(b, at.at(-2, 5, 1), at.ahead.getOpposite(), "camp.ribbon");
        // what is left of the dragon
        CocoaValley.pile(b, at.at(8, 8, 0), 3, 2, 2, SweetBlocks.TOASTED_MARSHMALLOW_BLOCK.get().defaultBlockState());
        at.open(6, 8, 1, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        Clutter.sign(b, at.at(6, 7, 1), at.ahead.getOpposite(), "camp.art_7");
    }

    // ------------------------------------------------------------------------- the gate
    private static void gate(Plan at, Brush b, Settlement.Site s) {
        Plan p = new Plan(b, at.o, at.ahead.getOpposite());                                            // looks out
        Town.terrace(p, -5, -2, 5, 3);
        for (int u = -4; u <= 4; u += 8) {
            for (int y = 1; y <= 6; y++) p.put(u, 0, y, log(Direction.Axis.Y));
            for (int y = 1; y <= 2; y++) for (Direction d : Direction.Plane.HORIZONTAL) if (y == 1 || b.chance(0.4)) b.open(p.at(u, 0, y).relative(d), Basin.soft(b, 0.4));
            p.put(u, 0, 7, SweetBlocks.TOASTED_MARSHMALLOW_BLOCK);
            b.hang(p.at(u / 2, 0, 4), 0, () -> Blocks.LANTERN);
        }
        for (int u = -4; u <= 4; u++) {
            p.put(u, 0, 5, log(p.right.getAxis()));
            if (Math.abs(u) < 4) p.put(u, 0, 6, Math.abs(u) == 3 ? Plan.slab(SweetBlocks.GRAHAM_WAFER_SLAB, false) : WAFER.get().defaultBlockState());
        }
        for (int u = -1; u <= 1; u++) p.put(u, 0, 7, u == 0 ? WAFER.get().defaultBlockState() : Plan.slab(SweetBlocks.GRAHAM_WAFER_SLAB, false));
        p.put(0, 0, 8, SweetBlocks.PINK_MARSHMALLOW_BLOCK);
        for (int u = -2; u <= 2; u += 4) b.hang(p.at(u, 0, 4), 1, () -> Blocks.LANTERN);
        for (int u = -3; u <= 3; u++) if (Math.abs(u) != 2) Basin.vine(b, p.at(u, 0, 4), 1);
        Clutter.plaque(b, p.at(0, 1, 6), p.ahead, "camp.gate");
        Clutter.sign(b, p.at(3, 2, 1), p.ahead, "camp.count");
        Clutter.sign(b, p.at(-3, -2, 1), p.ahead.getOpposite(), "camp.out");
        for (int side = -1; side <= 1; side += 2) for (int u = 6; u <= 9; u++) {
            BlockPos q = p.at(side * u, 0, 0);
            int y = b.ground(q.getX(), q.getZ(), -99);
            if (y != -99 && Math.abs(y - p.o.getY()) < 4) b.open(q.atY(y + 1), FENCE);
        }
        Basin.rope(new Plan(b, p.at(2, 3, 0), p.ahead), 9, "camp.rope");
    }

    // ------------------------------------------------------------------------- houses
    private static void mess(Plan at, Brush b, Settlement.Site s) {
        Plan p = toFire(at, s);
        Town.terrace(p, -9, -7, 9, 8);
        House h = new House(p, STYLE).iced().wing(-7, -6, 7, 2, 1).wing(-3, 1, 3, 4, 1).raise();
        h.door(0, 4).door(-7, -2).hearth(7, -2, true).windows(1.0);
        for (int row = 0; row < 2; row++) for (int u = -5; u <= 3; u++) {                              // two long tables, laid
            int v = -4 + row * 4;
            h.keep(u, v, 1, u == -5 ? Plan.table(SEAT, p.right) : u == 3 ? Plan.table(SEAT, p.right.getOpposite()) : Plan.counter(SLAB));
            if (b.chance(0.45)) p.open(u, v, 2, CocoaValley.mugs(b, b.chance(0.5)));
            else if (b.chance(0.1)) p.open(u, v, 2, Blocks.CAKE);
            for (int side = -1; side <= 1; side += 2) if (v + side != -2 || row == 0) h.keep(u, v + side, 1, b.chance(0.85) ? Brush.stairs(SEAT, side > 0 ? p.ahead : p.ahead.getOpposite(), false) : Brush.AIR);
        }
        h.furnish(House.Room.KITCHEN, 0, 4, -5, 6, 1, "camp_mess").weather();
        for (int u = -4; u <= 2; u += 3) b.hang(p.at(u, -2, 4), 0, () -> Blocks.LANTERN);
        Clutter.plaque(b, p.at(1, 5, 2), p.ahead, "camp.mess");
        Clutter.plaque(b, p.at(-1, 5, 2), p.ahead, "camp.menu");
        Clutter.goods(b, p.at(6, 4, 1), 5);
        Clutter.woodpile(p, -7, 4, 1, LOG);
        p.open(5, 6, 1, Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.FLOOR).setValue(BellBlock.FACING, p.ahead));
    }

    private static void office(Plan at, Brush b, Settlement.Site s) {
        Plan p = toFire(at, s);
        Town.terrace(p, -6, -5, 6, 6);
        House h = new House(p, STYLE).iced().wing(-4, -4, 4, 2, 1).shed(-4, 2, 4, 4).raise();
        h.door(0, 2).hearth(-4, -2, true).windows(1.0);
        h.keep(2, -3, 1, Brush.AIR);
        Clutter.lectern(b, p.at(2, -3, 1), p.ahead, "roll_call");
        h.furnish(House.Room.STUDY, 0, -3, -3, 0, 1, "camp_tent").furnish(House.Room.BUNKS, 0, 1, -3, 3, 1, "camp_tent").weather();
        Clutter.plaque(b, p.at(-1, 3, 2), p.ahead, "camp.office");
        Clutter.plaque(b, p.at(1, 3, 2), p.ahead, "camp.lost");
        p.open(-3, 3, 1, Brush.stairs(SEAT, p.right.getOpposite(), false));
        p.open(-2, 3, 1, Clutter.barrel(Direction.UP));
        p.open(-2, 3, 2, CocoaValley.mugs(b, true));
        b.hang(p.at(3, 3, 3), 0, () -> Blocks.LANTERN);
    }

    // ------------------------------------------------------------------------- patrols
    private static void tent(Plan at, Brush b, Settlement.Site s, String patrol, int k) {
        Plan p = toFire(at, s);
        Town.terrace(p, -4, -4, 4, 4);
        DyeColor cloth = new DyeColor[] {DyeColor.BROWN, DyeColor.ORANGE, DyeColor.YELLOW, DyeColor.GREEN, DyeColor.LIGHT_GRAY}[k];
        Clutter.tent(p, 0, 1, 1, () -> Blocks.WOOL.pick(cloth), "camp_tent");
        for (int l = 0; l < 4; l++) p.snow(0, 1 - l, 5, 3);
        Clutter.sign(b, p.at(2, 3, 1), p.ahead, "camp.tent_" + patrol);
        p.open(-3, 2, 1, b.chance(0.5) ? CocoaValley.mugs(b, false) : Blocks.LANTERN.defaultBlockState());
        switch (k) {                                                                                   // a hobby each
            case 0 -> p.open(3, -1, 1, Blocks.BOOKSHELF);
            case 1 -> p.open(3, -1, 1, Blocks.TARGET);
            case 2 -> CocoaValley.pile(b, p.at(3, -2, 0), 2, 2, 2, Basin.soft(b, 1));
            case 3 -> Clutter.woodpile(p, 2, -3, 1, LOG);
            default -> {
                p.put(3, -1, 0, Plan.drift(4));
                p.open(3, 0, 1, Blocks.COARSE_DIRT);
            }
        }
    }

    // ------------------------------------------------------------------------- things to do
    /** A tower to jump from, and something to land on. */
    private static void bounce(Plan at, Brush b, Settlement.Site s) {
        Plan p = toFire(at, s);
        Town.terrace(p, -4, -6, 4, 7);
        int high = 11;
        for (int u = -2; u <= 2; u += 4) for (int v = -5; v <= -1; v += 4) {
            for (int y = 1; y <= high; y++) p.put(u, v, y, log(Direction.Axis.Y));
            b.footing(p.at(u, v, 0), 4, () -> log(Direction.Axis.Y));
        }
        for (int y : new int[] {5, high}) for (int u = -2; u <= 2; u++) for (int v = -5; v <= -1; v++) if (u != 0 || v != -5) {
            boolean rim = Math.abs(u) == 2 || v == -5 || v == -1;
            p.put(u, v, y, rim ? log(Math.abs(u) == 2 ? p.ahead.getAxis() : p.right.getAxis()) : PLANKS.get().defaultBlockState());
            if (rim && !(v == -1 && u == 0) && y == high) p.put(u, v, y + 1, FENCE);
            if (rim && y == 5 && Math.abs(u) == 2 && b.chance(0.7)) p.open(u, v, 6, FENCE);
        }
        for (int y = 1; y <= high; y++) {
            p.put(0, -4, y, y % 6 == 5 ? PLANKS.get().defaultBlockState() : Brush.AIR);
            p.put(0, -6, y, log(Direction.Axis.Y));
            p.put(0, -5, y, Plan.ladder(p.ahead));
        }
        for (int v = 0; v <= 1; v++) p.put(0, v, high, Plan.slab(SLAB, true));                         // the board
        for (int u = -2; u <= 2; u += 4) p.put(u, -5, high + 2, Blocks.LANTERN);
        for (int u = -3; u <= 3; u++) for (int v = 1; v <= 7; v++) for (int y = 0; y <= 2; y++) {
            boolean rim = Math.abs(u) == 3 || v == 1 || v == 7;
            if (y == 2 && (!rim || b.chance(0.25)) || rim && Math.abs(u) == 3 && (v == 1 || v == 7)) continue;
            p.put(u, v, y, rim ? SweetBlocks.MARSHMALLOW_BLOCK : SweetBlocks.PINK_MARSHMALLOW_BLOCK);
        }
        Clutter.sign(b, p.at(1, -6, 1), p.ahead, "camp.tower");
        Clutter.sign(b, p.at(-4, -2, 1), p.ahead, "camp.record");
    }

    /** From post to post without touching the snow, which is lava until lunch. */
    private static void course(Plan at, Brush b, Settlement.Site s) {
        Plan p = toFire(at, s);
        int[][] posts = {{-6, 5}, {-6, 1}, {-3, -2}, {1, -3}, {4, -1}, {6, 3}, {3, 6}};
        for (int k = 0; k < posts.length; k++) {
            int u = posts[k][0], v = posts[k][1];
            BlockPos q = p.at(u, v, 0);
            int y = b.ground(q.getX(), q.getZ(), -99);
            if (y == -99 || Math.abs(y - p.o.getY()) > 5) continue;
            int top = p.o.getY() + 3 + k % 3;
            for (int h = y + 1; h <= top; h++) b.force(q.atY(h), log(Direction.Axis.Y));
            for (Direction d : Direction.Plane.HORIZONTAL) if (k % 2 == 0 && !(k == 0 && d == p.ahead)) b.open(q.relative(d).atY(top), Plan.slab(SLAB, true));
            if (k % 3 == 0) b.open(q.atY(top + 1), () -> Blocks.LANTERN);
            if (k == 0) for (int h = y + 1; h <= top; h++) b.open(q.relative(p.ahead).atY(h), Plan.ladder(p.ahead));
            if (k + 1 < posts.length) {                                                                // planks, marshmallows or a rope to the next
                int eu = posts[k + 1][0], ev = posts[k + 1][1];
                while (Math.abs(eu - u) + Math.abs(ev - v) > 1) {                                      // block by block, so that every one of them holds on to the one before
                    if (Math.abs(eu - u) >= Math.abs(ev - v)) u += Integer.signum(eu - u);
                    else v += Integer.signum(ev - v);
                    BlockPos m = p.at(u, v, 0).atY(top);
                    switch (k % 3) {
                        case 0 -> b.open(m, Plan.slab(SLAB, true));
                        case 1 -> b.open(m, SweetBlocks.PINK_MARSHMALLOW_BLOCK);
                        default -> b.open(m, FENCE);
                    }
                }
            }
        }
        BlockPos q = p.at(-4, 6, 0);
        int y = b.ground(q.getX(), q.getZ(), -99);
        if (y != -99) Clutter.sign(b, q.atY(y + 1), p.ahead, "camp.course");
    }

    /** The smallest house of the camp. One knocks. */
    private static void hut(Plan at, Brush b, Settlement.Site s) {
        Plan p = toFire(at, s);
        Town.terrace(p, -2, -2, 2, 3);
        for (int u = -1; u <= 1; u++) for (int v = -1; v <= 1; v++) {
            p.put(u, v, 0, WAFER);
            for (int y = 1; y <= 3; y++) p.put(u, v, y, u == 0 && v == 0 || u == 0 && v == 1 && y < 3 ? Brush.AIR : Math.abs(u) == 1 && Math.abs(v) == 1 ? log(Direction.Axis.Y) : PLANKS.get().defaultBlockState());
            p.put(u, v, 4, u == 0 ? PLANKS.get().defaultBlockState() : Brush.stairs(SEAT, u < 0 ? p.right : p.right.getOpposite(), false));
            p.snow(u, v, 5, 4);
        }
        p.put(0, 0, 1, Blocks.COMPOSTER);
        for (int y = 1; y <= 2; y++) p.put(0, 1, y, Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, p.ahead.getOpposite()).setValue(DoorBlock.HALF, y == 1 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER));
        Clutter.plaque(b, p.at(1, 2, 2), p.ahead, "camp.hut");
        p.open(-1, 2, 1, Blocks.LANTERN);
    }

    /** Captain Biscuit lives here. He went as well; somebody has to carry the small ones. */
    private static void stable(Plan at, Brush b, Settlement.Site s) {
        Plan p = toFire(at, s);
        Town.terrace(p, -3, -3, 3, 3);
        for (int u = -3; u <= 3; u++) for (int v = -3; v <= 2; v++) {
            boolean rim = Math.abs(u) == 3 || v == -3 || v == 2;
            if (rim && !(v == 2 && u == 1)) p.open(u, v, 1, FENCE);
            else if (b.chance(0.5)) p.put(u, v, 0, Blocks.HAY_BLOCK);
        }
        for (int u = -3; u <= 0; u++) for (int v = -3; v <= -1; v++) {
            boolean corner = (u == -3 || u == 0) && (v == -3 || v == -1);
            if (corner) for (int y = 1; y <= 2; y++) p.put(u, v, y, FENCE);
            p.put(u, v, 3, Plan.slab(SLAB, false));
            p.snow(u, v, 4, 3);
        }
        p.open(-2, -2, 1, Blocks.HAY_BLOCK);
        p.open(2, -2, 1, Blocks.POWDER_SNOW_CAULDRON);
        Clutter.sign(b, p.at(2, 3, 1), p.ahead, "camp.llama");
    }

    // ------------------------------------------------------------------------- the pool
    private static void jetty(Plan at, Brush b, Settlement.Site s) {
        int edge = -1;
        for (int v = -6; v <= 10 && edge < 0; v++) if (CocoaValley.wet(b, at.at(0, v, 0))) edge = v;
        if (edge < 0) return;
        CocoaValley.pier(new Plan(b, at.at(0, edge, 0).atY(LEVEL + 1), at.ahead), 4, false, "camp.pool", "smores_shelter");
        for (int side = -1; side <= 1; side += 2) CocoaValley.pile(b, at.at(side * b.in(5, 7), edge - 1, 0), 3, 2, 2, Basin.soft(b, 0.5));
    }

    // ------------------------------------------------------------------------- the way there
    static boolean signpost(Brush b) {
        Settlement.Site s = Settlement.near(b.level(), TOWN.kind, b.at().getX(), b.at().getZ(), 150);
        if (s == null || CocoaValley.wet(b, b.at())) return false;
        int dx = s.heart().getX() - b.at().getX(), dz = s.heart().getZ() - b.at().getZ();
        if (Math.max(Math.abs(dx), Math.abs(dz)) < 52) return false;
        Direction to = Math.abs(dx) > Math.abs(dz) ? dx > 0 ? Direction.EAST : Direction.WEST : dz > 0 ? Direction.SOUTH : Direction.NORTH;
        Clutter.sign(b, b.at().above(), to.getOpposite(), "camp.way_" + to.getName());
        b.open(b.at().relative(to.getClockWise()).above(), Basin.soft(b, 0.6));
        return true;
    }
}
