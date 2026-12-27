package dev.frostbound.tale.world;

import dev.frostbound.worldgen.FrostboundBiomes;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The Geyser Survey: a station on the hot ground that has timed every vent for twenty-two years. Its test person went up at eight minutes to twelve and has not come down yet. docs/spec/AM10_stories.md has the story. */
final class Survey {
    private Survey() {}

    // ------------------------------------------------------------------------- what stands where
    /** Everybody looks at Vent No. 1: the benches in front of it, the houses behind the benches, and further vents behind the vent. */
    private static Town.Lot[] plan(Settlement.Site s) {
        List<Town.Lot> lots = new ArrayList<>();
        lots.add(new Town.Lot(0, 0, 6, Survey::benches));
        lots.add(new Town.Lot(0, 15, 7, Survey::ventOne, true));
        lots.add(new Town.Lot(-11, 1, 4, Survey::timetable));
        place(lots, 10, Survey::baths, -24, -8, 24, -8, -26, 10);
        place(lots, 8, Survey::laboratory, 21, -9, -22, -12, 22, 8);
        place(lots, 10, Survey::lodge, 0, -21, 2, -26, -16, -28);
        place(lots, 3, Survey::umbrellas, 11, 2, 12, 6, -12, 8);
        place(lots, 4, Survey::painter, -14, 12, 15, 11, -17, 4);
        place(lots, 5, Survey::instruments, 26, 6, -28, 6, 30, 0, 16, 22);
        for (int side = -1; side <= 1; side += 2) {
            place(lots, 5, Survey::mattress, side * 14, 22, side * 24, 18, side * 13, 30);
            place(lots, 6, Survey::vent, side * 6, 31, side * 20, 32, side * 28, 24);
            place(lots, 8, Survey::spring, side * 20, -28, side * 34, 14, side * 38, -8, side * 36, -26);
            place(lots, 6, Survey::tower, side * 34, 2, side * 32, -20, side * 12, -38);
        }
        return lots.toArray(Town.Lot[]::new);
    }

    private static void place(List<Town.Lot> lots, int half, Town.Part part, int... places) {
        for (int k = 0; k < places.length; k += 2) if (Landing.free(lots, places[k], places[k + 1], half)) {
            lots.add(new Town.Lot(places[k], places[k + 1], half, part));
            return;
        }
    }

    static final Town TOWN = new Town(Town.inland(FrostboundBiomes.PEPPERMINT_GEYSER_SPRINGS, 384, 48, 9106, 26, 7), 8,
        b -> (b.chance(0.9) ? Blocks.SPRUCE_PLANKS : Blocks.STRIPPED_SPRUCE_WOOD).defaultBlockState(), () -> Blocks.SPRUCE_FENCE, () -> Blocks.LANTERN, Survey::plan);

    // ------------------------------------------------------------------------- how they build
    private static final Supplier<Block> LOG = () -> Blocks.STRIPPED_SPRUCE_LOG, PLANKS = () -> Blocks.SPRUCE_PLANKS, SEAT = () -> Blocks.SPRUCE_STAIRS, SLAB = () -> Blocks.SPRUCE_SLAB, FENCE = () -> Blocks.SPRUCE_FENCE, LANTERN = () -> Blocks.LANTERN;

    /** Pale boards on a foot of calcite, and copper on the roofs, which the steam has turned as green as mint. */
    private static final House.Style STYLE = new House.Style(b -> Blocks.CALCITE.defaultBlockState(), b -> Blocks.PALE_OAK_PLANKS.defaultBlockState(), LOG, PLANKS, SEAT, SLAB, FENCE,
        () -> Blocks.CUT_COPPER_STAIRS.waxed().oxidized(), () -> Blocks.CUT_COPPER_SLAB.waxed().oxidized(), () -> Blocks.CUT_COPPER.waxed().oxidized(), () -> Blocks.SPRUCE_DOOR, () -> Blocks.SPRUCE_TRAPDOOR, LANTERN, 0.0);

    private static BlockState log(Direction.Axis axis) {
        return Brush.pillar(LOG, axis);
    }

    private static BlockState wool(DyeColor c) {
        return Blocks.WOOL.pick(c).defaultBlockState();
    }

    private static BlockState cloth(DyeColor c) {
        return Blocks.CARPET.pick(c).defaultBlockState();
    }

    /** The same place, looking at the vent and the benches. */
    static Plan inward(Plan p, Settlement.Site s) {
        int u = s.u(p.o.getX(), p.o.getZ()), v = s.v(p.o.getX(), p.o.getZ()) - 8;
        return new Plan(p.b, p.o, Math.abs(u) > Math.abs(v) ? u > 0 ? p.right.getOpposite() : p.right : v > 0 ? p.ahead.getOpposite() : p.ahead);
    }

    private static void plaque(Plan p, int u, int v, int y, String key) {
        Clutter.plaque(p.b, p.at(u, v, y), p.ahead, "survey." + key);
    }

    private static void sign(Plan p, int u, int v, Direction out, String key) {
        Clutter.sign(p.b, p.at(u, v, 1), out, "survey." + key);
    }

    // ------------------------------------------------------------------------- the show
    /** Three rows for the guests, the back ones higher than the front ones. Every thirteen seconds they clapped. */
    private static void benches(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -6, -6, 6, 6);
        for (int row = 0; row < 3; row++) {
            int v = 2 - row * 3;
            for (int u = -5; u <= 5; u++) {
                boolean aisle = u == 0;
                for (int k = 0; k < 3; k++) if (row > 0) for (int y = 1; y <= row; y++) p.put(u, v - k, y, y == row ? PLANKS.get().defaultBlockState() : LOG.get().defaultBlockState());
                if (row == 0) for (int k = 0; k < 3; k++) p.put(u, v - k, 0, PLANKS);
                if (aisle) {
                    if (row > 0) p.put(u, v + 1, row, Brush.stairs(SEAT, p.ahead.getOpposite(), false));
                    continue;
                }
                p.put(u, v - 1, row + 1, Brush.stairs(SEAT, p.ahead.getOpposite(), false));
                if (b.chance(0.2)) p.open(u, v, row + 1, b.chance(0.6) ? CocoaValley.mugs(b, b.chance(0.4)) : Blocks.CAKE.defaultBlockState());
                else if (b.chance(0.10)) p.open(u, v - 2, row + 1, cloth(b.any(DyeColor.YELLOW, DyeColor.LIME, DyeColor.ORANGE)));
            }
        }
        for (int u = -5; u <= 5; u++) {
            p.open(u, -6, 3, u % 5 == 0 ? FENCE.get().defaultBlockState() : Brush.AIR);
            if (u % 5 == 0) p.open(u, -6, 4, LANTERN);
        }
        // the two best seats have been taken since the first of November
        Clutter.plaque(b, p.at(2, 3, 1), p.ahead, "survey.plums");
        p.put(2, 2, 0, PLANKS);
        p.open(3, 2, 1, Clutter.crate());
        p.open(4, 2, 1, cloth(DyeColor.PURPLE));
        sign(p, -5, 5, p.ahead.getOpposite(), "applause");
    }

    /** The mound with the frame over it that held the chair, and beside it the pole that was not long enough. */
    private static void ventOne(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -6, -6, 6, 6);
        Springs.raise(b, 5.2, 2, 6);
        for (int u = -3; u <= 3; u += 6) for (int v = -3; v <= 3; v += 6) {
            b.footing(p.at(u, v, 0), 5, () -> log(Direction.Axis.Y));
            for (int y = 0; y <= 8; y++) p.put(u, v, y, log(Direction.Axis.Y));
        }
        for (int k = -3; k <= 3; k++) for (int side = -3; side <= 3; side += 6) {
            p.put(k, side, 8, log(p.right.getAxis()));
            p.put(side, k, 8, log(p.ahead.getAxis()));
        }
        for (int u = -3; u <= 3; u += 6) for (int v = -3; v <= 3; v += 6) p.put(u, v, 8, log(Direction.Axis.Y));
        // four chains, torn off at different lengths
        for (int[] c : new int[][] {{-3, 0, 2}, {3, 0, 4}, {0, -3, 1}, {0, 3, 3}}) for (int k = 0; k < c[2]; k++) p.put(c[0], c[1], 7 - k, Brush.CHAIN);
        // a stair up to it, and a rail for holding on
        for (int k = 0; k < 2; k++) p.put(0, -5 + k, k + 1, Brush.stairs(SEAT, p.ahead, false));
        for (int u = -1; u <= 1; u += 2) for (int k = 0; k < 2; k++) p.put(u, -5 + k, k + 1, FENCE);
        sign(p, 2, -6, p.ahead.getOpposite(), "vent_one");
        sign(p, -2, -6, p.ahead.getOpposite(), "chair");
        // the pole: a mark on every fifth block, and what was found there
        int pu = 6, pv = 0;
        b.footing(p.at(pu, pv, 0), 5, () -> log(Direction.Axis.Y));
        for (int y = 1; y <= 24; y++) {
            boolean mark = y % 5 == 0;
            p.put(pu, pv, y, mark ? wool(y % 10 == 0 ? DyeColor.ORANGE : DyeColor.YELLOW) : y < 20 || b.chance(0.9) ? log(Direction.Axis.Y) : log(p.right.getAxis()));
            if (y < 24) p.put(pu, pv - 1, y, Plan.ladder(p.ahead.getOpposite()));
        }
        for (int y : new int[] {5, 10, 15, 20}) Clutter.plaque(b, p.at(pu - 1, pv, y + 1), p.right.getOpposite(), "survey.pole_" + y);
        for (int y : new int[] {9, 19}) for (int u = -1; u <= 1; u++) for (int v = -2; v <= 0; v++) if ((u != 0 || v < -1) && !(u == 0 && v == 0)) p.open(pu + u, pv + v, y, Plan.slab(SLAB, true));
        p.open(pu + 1, pv, 15, FENCE);
        p.open(pu + 1, pv, 16, cloth(DyeColor.WHITE));                                                             // the Chancellor's wig
        p.put(pu, pv, 25, Blocks.LIGHTNING_ROD.waxed().oxidized());
    }

    private static void timetable(Plan at, Brush b, Settlement.Site s) {
        Plan p = inward(at, s);
        Town.terrace(p, -4, -3, 4, 3);
        for (int u = -4; u <= 4; u++) for (int v = -1; v <= 2; v++) p.put(u, v, 0, PLANKS);
        for (int u = -4; u <= 4; u++) for (int y = 1; y <= 5; y++) p.put(u, -1, y, Math.abs(u) == 4 ? log(Direction.Axis.Y) : y == 5 || y == 1 ? log(p.right.getAxis()) : Blocks.DARK_OAK_PLANKS.defaultBlockState());
        for (int u = -5; u <= 5; u++) {
            p.put(u, -2, 6, Brush.stairs(() -> Blocks.CUT_COPPER_STAIRS.waxed().oxidized(), p.ahead, false));
            p.put(u, 0, 6, Brush.stairs(() -> Blocks.CUT_COPPER_STAIRS.waxed().oxidized(), p.ahead.getOpposite(), false));
            p.put(u, -1, 6, Blocks.CUT_COPPER.waxed().oxidized());
            p.put(u, -1, 7, Plan.slab(() -> Blocks.CUT_COPPER_SLAB.waxed().oxidized(), false));
        }
        for (int k = 0; k < 7; k++) Clutter.plaque(b, p.at(-3 + k, 0, k % 2 == 0 ? 4 : 3), p.ahead, "survey.timetable_" + (k + 1));
        plaque(p, 0, 0, 2, "timetable_note");
        for (int u = -4; u <= 4; u += 8) b.hang(p.at(u, 0, 5), 0, LANTERN);
        p.open(3, 2, 1, Clutter.barrel(Direction.UP));
        p.open(-3, 2, 1, Brush.stairs(SEAT, p.ahead, false));
    }

    // ------------------------------------------------------------------------- the houses
    /** The Warm Foot: a hall built round a spring. The changing cabins are along the wall, and the towels where they were dropped. */
    private static void baths(Plan at, Brush b, Settlement.Site s) {
        Plan p = inward(at, s);
        Town.terrace(p, -10, -9, 10, 10);
        House h = new House(p, STYLE).iced().wing(-8, -7, 8, 4, 1, true, false).wing(-3, 3, 3, 7, 1).raise();
        h.door(0, 7).hearth(8, -1, true).windows(1.0);
        for (int u = -5; u <= 6; u++) for (int v = -3; v <= 2; v++) {
            double d = Math.hypot((u - 0.5) / 5.6, (v + 0.5) / 3.0);
            boolean fire = u == 6 && Math.abs(v + 1) <= 1, in = d < 1 && u < 6, deep = d < 0.72;             // dry feet in front of the hearth
            if (d > 1.32) continue;
            for (int y = 1; y <= 3; y++) h.keep(u, v, y, Brush.AIR);
            p.put(u, v, -3, Springs.STONE);
            p.put(u, v, -2, deep ? Springs.STONE.get().defaultBlockState() : Springs.STONE.get().defaultBlockState());
            p.put(u, v, -1, deep ? Springs.WATER : Springs.STONE);
            if (!fire) p.put(u, v, 0, in ? Springs.WATER : Springs.STONE);
        }
        // four cabins with a bench each; one has been occupied for a long time
        for (int k = 0; k < 4; k++) {
            int u = -7 + k * 3;
            for (int y = 1; y <= 2; y++) for (int v = -6; v <= -5; v++) h.keep(u + 2, v, y, PLANKS.get().defaultBlockState());
            h.keep(u, -6, 1, Brush.stairs(SEAT, p.ahead.getOpposite(), false));
            h.keep(u + 1, -6, 1, k == 2 ? Clutter.crate() : cloth(b.any(DyeColor.YELLOW, DyeColor.PINK, DyeColor.LIME)));
            for (int du = 0; du <= 1; du++) h.keep(u + du, -4, 3, wool(k % 2 == 0 ? DyeColor.PINK : DyeColor.LIME));
            if (k == 2) for (int y = 1; y <= 2; y++) for (int du = 0; du <= 1; du++) h.keep(u + du, -4, y, wool(DyeColor.PINK));
        }
        Clutter.plaque(b, p.at(0, -3, 2), p.ahead, "survey.cabin");
        for (int k = 0; k < 6; k++) p.open(b.in(-7, 7), b.any(-4, 3, 3), 1, cloth(b.any(DyeColor.YELLOW, DyeColor.LIME, DyeColor.PINK, DyeColor.LIGHT_GRAY)));
        h.keep(-7, 2, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(-7, 2, 1), "survey_bath");
        h.keep(-7, 1, 1, wool(DyeColor.WHITE)).keep(-7, 0, 1, wool(DyeColor.LIGHT_GRAY));
        p.open(-7, 1, 2, cloth(DyeColor.WHITE));
        for (int u = -5; u <= 5; u += 5) b.hang(p.at(u, -1, 5), 0, LANTERN);
        h.furnish(House.Room.PARLOUR, 0, -2, 4, 2, 6, null).weather();
        plaque(p, -1, 8, 2, "baths");
        plaque(p, 1, 8, 2, "baths_rules");
        Clutter.plaque(b, p.at(4, 3, 2), p.ahead.getOpposite(), "survey.baths_kettle");
        for (int side = -1; side <= 1; side += 2) p.open(side * 5, 6, 1, Brush.stairs(SEAT, p.ahead.getOpposite(), false));
        Clutter.rack(p, -7, 7, 1, 3);
    }

    /** Everything that can be measured has been measured here, twice. */
    private static void laboratory(Plan at, Brush b, Settlement.Site s) {
        Plan p = inward(at, s);
        Town.terrace(p, -8, -7, 8, 7);
        House h = new House(p, STYLE).iced().wing(-6, -4, 6, 3, 1).wing(2, -6, 7, 1, 2, false, false).raise();
        h.door(-2, 3).hearth(-6, -1, true).ladder(6, -4, 0).windows(1.0);
        for (int u = -4; u <= 0; u++) h.keep(u, 0, 1, u == -4 ? Plan.table(SEAT, p.right) : u == 0 ? Plan.table(SEAT, p.right.getOpposite()) : Plan.counter(SLAB));                                      // the long table with the steam in bottles
        p.open(-4, 0, 2, Blocks.BREWING_STAND);
        p.open(-3, 0, 2, Plan.candles(2));
        p.open(-1, 0, 2, Blocks.BREWING_STAND);
        p.open(0, 0, 2, Blocks.GLASS);
        for (int u = -4; u <= 0; u += 2) h.keep(u, 1, 1, Brush.stairs(SEAT, p.ahead, false));
        h.keep(-5, 2, 1, Blocks.CAULDRON.defaultBlockState());
        h.keep(1, -2, 1, Brush.AIR);
        Clutter.lectern(b, p.at(1, -2, 1), p.ahead, "survey_log");
        // a small vent of plaster, for visitors who are not allowed near the big ones
        h.keep(4, -2, 1, Springs.STONE.get().defaultBlockState());
        p.open(4, -2, 2, Plan.candles(1));
        for (Direction d : Direction.Plane.HORIZONTAL) b.open(p.at(4, -2, 1).relative(d), Plan.slab(() -> Blocks.SMOOTH_QUARTZ_SLAB, false));
        h.furnish(House.Room.STUDY, 0, -5, -3, 5, 2, "survey_lab").furnish(House.Room.STUDY, 1, 3, -5, 6, 0, "survey_lab").weather();
        plaque(p, -3, 4, 2, "laboratory");
        plaque(p, -1, 4, 2, "laboratory_hours");
        Clutter.plaque(b, p.at(-1, 2, 2), p.ahead.getOpposite(), "survey.funding");
        Clutter.goods(b, p.at(0, 5, 1), 3);
        p.open(5, 4, 1, Blocks.COMPOSTER);
    }

    /** Beds for two dozen guests. All the mattresses are gone. */
    private static void lodge(Plan at, Brush b, Settlement.Site s) {
        Plan p = inward(at, s);
        Town.terrace(p, -10, -8, 10, 10);
        House h = new House(p, STYLE).iced().lived().wing(-8, -5, 8, 3, 2).wing(-7, 2, -1, 7, 1, false, false).raise();
        h.door(3, 3).door(-4, 7).hearth(8, -1, true).ladder(-7, -3, 0).windows(1.0);
        for (int u : new int[] {-5, -2, 1, 4}) for (int v : new int[] {-4, 1}) {                                    // slats without anything on them
            h.keep(u, v, 5, Plan.slab(SLAB, false));
            h.keep(u + 1, v, 5, Plan.slab(SLAB, false));
            h.keep(u - 1, v, 5, Brush.stairs(SEAT, p.right.getOpposite(), false));                                // the headboard
        }
        Clutter.plaque(b, p.at(0, -4, 6), p.ahead, "survey.no_mattress");
        h.furnish(House.Room.TAVERN, 0, 0, -4, 7, 2, "survey_lodge").furnish(House.Room.KITCHEN, 0, -7, -4, -1, 1, null).furnish(House.Room.PARLOUR, 0, -6, 3, -2, 6, null).furnish(House.Room.STUDY, 1, 6, -4, 7, 2, "survey_lodge").weather();
        plaque(p, 2, 4, 2, "lodge");
        plaque(p, 4, 4, 2, "lodge_rules");
        for (int u = 6; u <= 7; u++) p.open(u, 4, 1, Brush.stairs(SEAT, p.ahead.getOpposite(), false));
        p.open(5, 5, 1, Clutter.crate());
        Clutter.woodpile(p, 0, 6, 1, LOG);
    }

    // ------------------------------------------------------------------------- the small ones
    /** Hal Nougat has been here too. */
    private static void umbrellas(Plan at, Brush b, Settlement.Site s) {
        Plan p = inward(at, s);
        Town.terrace(p, -3, -3, 3, 3);
        for (int u = -2; u <= 2; u += 4) for (int v = -1; v <= 1; v += 2) for (int y = 1; y <= 3; y++) p.put(u, v, y, FENCE);
        for (int u = -2; u <= 2; u++) for (int v = -1; v <= 2; v++) p.put(u, v, v == 2 ? 3 : 4, wool(u % 2 == 0 ? DyeColor.YELLOW : DyeColor.PURPLE));
        for (int u = -1; u <= 1; u++) p.put(u, 1, 1, u == 0 ? Clutter.barrel(p.ahead) : Plan.counter(SLAB));
        b.stock(p.at(0, 1, 1), "umbrella_stall");
        p.open(-1, -1, 1, Clutter.crate());
        p.open(1, 1, 2, LANTERN);
        Clutter.sign(b, p.at(3, 2, 1), p.ahead, "survey.umbrellas");
        Clutter.sign(b, p.at(-3, 2, 1), p.ahead, "survey.umbrellas_back");
    }

    /** Where little Otto paints the warnings, one vent behind as always. */
    private static void painter(Plan at, Brush b, Settlement.Site s) {
        Plan p = inward(at, s);
        Town.terrace(p, -4, -3, 4, 3);
        for (int u = -3; u <= 3; u++) p.put(u, -2, 1, u == 0 ? Clutter.barrel(Direction.UP) : Math.abs(u) == 3 ? log(Direction.Axis.Y) : Plan.counter(SLAB));
        p.open(1, -2, 2, Plan.candles(1));
        p.open(-3, 0, 1, Blocks.CAULDRON);
        p.open(3, 0, 1, Blocks.CAULDRON);
        for (int k = 0; k < 5; k++) Clutter.sign(b, p.at(-4 + k * 2, k % 2 == 0 ? 2 : 3, 1), p.ahead, "survey.warning_" + (k + 1));
        p.open(0, 0, 1, Brush.stairs(SEAT, p.ahead, false));
        b.stock(p.at(0, -2, 1), "survey_tent");
    }

    private static void instruments(Plan at, Brush b, Settlement.Site s) {
        Plan p = inward(at, s);
        Town.terrace(p, -4, -4, 4, 4);
        for (int u = -4; u <= 4; u++) for (int v = -4; v <= 4; v++) if (Math.max(Math.abs(u), Math.abs(v)) == 4 && !(v == 4 && Math.abs(u) < 2)) p.put(u, v, 1, FENCE);
        Block[] things = {Blocks.LIGHTNING_ROD.waxed().oxidized(), Blocks.COMPOSTER, Blocks.DAYLIGHT_DETECTOR, Blocks.CAULDRON, Blocks.TARGET};
        int k = 0;
        for (int[] q : new int[][] {{-2, -2}, {2, -2}, {0, 0}, {-2, 2}, {2, 2}}) {
            p.put(q[0], q[1], 1, k % 2 == 0 ? log(Direction.Axis.Y) : Blocks.CALCITE.defaultBlockState());
            p.put(q[0], q[1], 2, things[k++]);
        }
        Clutter.sign(b, p.at(0, 2, 1), p.ahead, "survey.instruments");
        Clutter.sign(b, p.at(3, 0, 1), p.ahead, "survey.target");
    }

    private static void mattress(Plan p, Brush b, Settlement.Site s) {
        Springs.mattresses(inward(p, s));
    }

    private static void vent(Plan p, Brush b, Settlement.Site s) {
        Springs.raise(b, b.in(34, 48) / 10.0, b.in(2, 3), 0);
        Clutter.sign(b, b.at().relative(p.ahead.getOpposite(), 6).atY(Math.max(b.at().getY() - 3, b.ground(b.at().relative(p.ahead.getOpposite(), 6).getX(), b.at().relative(p.ahead.getOpposite(), 6).getZ(), b.at().getY())) + 1), p.ahead.getOpposite(), "survey.vent_" + b.in(1, 4));
    }

    private static void spring(Plan p, Brush b, Settlement.Site s) {
        Springs.basin(b, b.in(38, 56) / 10.0, false);
    }

    private static void tower(Plan p, Brush b, Settlement.Site s) {
        Springs.spire(b);
    }

    // ------------------------------------------------------------------------- on the way there
    static boolean signpost(Brush b) {
        Settlement.Site s = Settlement.near(b.level(), TOWN.kind, b.at().getX(), b.at().getZ(), 160);
        if (s == null || !Springs.soil(b.get(b.at())) || b.unevenness(2) > 2) return false;
        int u = s.u(b.at().getX(), b.at().getZ()), v = s.v(b.at().getX(), b.at().getZ());
        if (Math.abs(u) < 44 && Math.abs(v) < 44) return false;
        int dx = s.heart().getX() - b.at().getX(), dz = s.heart().getZ() - b.at().getZ();
        Direction to = Math.abs(dx) > Math.abs(dz) ? dx > 0 ? Direction.EAST : Direction.WEST : dz > 0 ? Direction.SOUTH : Direction.NORTH;
        Plan p = new Plan(b, b.at(), to.getOpposite());
        for (int y = 1; y <= 3; y++) p.open(0, 0, y, FENCE);
        p.open(0, 0, 4, LANTERN);
        Clutter.sign(b, p.at(0, 1, 1), p.ahead, "survey.way_" + to.getName());
        for (int k = 0; k < 3; k++) p.open(b.in(-2, 2), b.in(-2, 2), 1, b.any(Clutter.crate(), cloth(DyeColor.YELLOW), Plan.drift(3)));
        p.finish();
        return true;
    }
}
