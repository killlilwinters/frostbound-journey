package dev.frostbound.tale.world;

import dev.frostbound.Frostbound;
import dev.frostbound.sweet.PipeContents;
import dev.frostbound.sweet.SweetBlocks;
import dev.frostbound.worldgen.FrostboundBiomes;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.synth.Noise;

/**
 * Valve Nine, where the pipe crews of the gorge live. A round control house stands on a glass trunk in the middle of the chasm, with bridges to either ledge; on the ledges are the canteen, the
 * bunkhouse, the workshop and the goods yard, and a ladder tower goes up to the rim. docs/spec/AM10_stories.md has the story.
 */
final class ValveNine {
    private static final int CELL = 416, LEDGE = Chasm.LEDGE, SPOTS = 13, MIDDLE = SPOTS / 2;
    /** What {@link Settlement.Site#lie} holds, for every eighth block along the gorge: how far off the cliff and the brink of the near ledge are, then the brink and the cliff of the one with the rails. */
    private static final int NEAR_CLIFF = 0, NEAR_BRINK = SPOTS, FAR_BRINK = 2 * SPOTS, FAR_CLIFF = 3 * SPOTS;

    private ValveNine() {}

    // ------------------------------------------------------------------------- where it stands
    /** In the middle of the gorge, where it runs straight along the grid of the world for a while, so that house, bridges and cliffs stand square to each other. */
    private static Settlement.Site fit(Settlement.Land land, int x, int z, long seed) {
        Noise line = land.state().getOrCreateNoise(ResourceKey.create(Registries.NOISE, Frostbound.id("gorge")));
        double px = x, pz = z, gx = 0, gz = 0;
        for (int k = 0; k < 20; k++) {
            double here = line.get(px, 0, pz);
            gx = (line.get(px + 1, 0, pz) - line.get(px - 1, 0, pz)) / 2;
            gz = (line.get(px, 0, pz + 1) - line.get(px, 0, pz - 1)) / 2;
            if (Math.abs(here) < 0.001) break;
            double steep = Math.max(1e-7, gx * gx + gz * gz), step = Math.clamp(-here / steep, -10 / Math.sqrt(steep), 10 / Math.sqrt(steep));
            px += gx * step;
            pz += gz * step;
        }
        int hx = (int) Math.round(px), hz = (int) Math.round(pz);
        if (Math.floorDiv(hx, CELL) != Math.floorDiv(x, CELL) || Math.floorDiv(hz, CELL) != Math.floorDiv(z, CELL)) return null;         // that belongs to the neighbour
        if (Math.abs(Math.floorMod(hx, CELL) - CELL / 2) > 150 || Math.abs(Math.floorMod(hz, CELL) - CELL / 2) > 150 || Math.abs(line.get(hx, 0, hz)) > 0.006) return null;
        if (!land.is(hx, hz, FrostboundBiomes.GLASS_PIPE_CARAMEL_GORGE)) return null;
        double steep = Math.hypot(gx, gz), most = Math.max(Math.abs(gx), Math.abs(gz));
        if (steep < 0.0022 || most / steep < (land.last() ? 0.74 : 0.92)) return null;
        Direction front = Math.abs(gx) > Math.abs(gz) ? gx > 0 ? Direction.EAST : Direction.WEST : gz > 0 ? Direction.SOUTH : Direction.NORTH;
        Settlement.Site s = new Settlement.Site(new BlockPos(hx, LEDGE, hz), front, new int[4 * SPOTS], seed);
        for (int k = 0; k < SPOTS; k++) {
            int u = (k - MIDDLE) * 8;
            s.lie()[NEAR_CLIFF + k] = -reach(line, s, u, -1, -Chasm.CLIFF);
            s.lie()[NEAR_BRINK + k] = -reach(line, s, u, -1, -Chasm.BRINK);
            s.lie()[FAR_BRINK + k] = reach(line, s, u, 1, Chasm.BRINK);
            s.lie()[FAR_CLIFF + k] = reach(line, s, u, 1, Chasm.CLIFF);
            if (Math.abs(u) > 24) continue;
            int room = Math.abs(u) <= 12 ? 10 : 4;                                        // the house needs the width, the ledges beside it may come closer
            if (s.lie()[NEAR_CLIFF + k] < -58 || s.lie()[FAR_CLIFF + k] > 58 || s.lie()[NEAR_BRINK + k] > -room || s.lie()[FAR_BRINK + k] < room) return null;
        }
        // the ledges have to be where they are expected, and there must be rock behind them
        for (int u = -24; u <= 24; u += 12) {
            BlockPos near = s.at(u, (at(s, NEAR_CLIFF, u) + at(s, NEAR_BRINK, u)) / 2, 0), far = s.at(u, (at(s, FAR_CLIFF, u) + at(s, FAR_BRINK, u)) / 2, 0), wall = s.at(u, at(s, FAR_CLIFF, u) + 12, 0), back = s.at(u, at(s, NEAR_CLIFF, u) - 12, 0);
            if (!land.is(near.getX(), near.getZ(), FrostboundBiomes.GLASS_PIPE_CARAMEL_GORGE) || !land.is(far.getX(), far.getZ(), FrostboundBiomes.GLASS_PIPE_CARAMEL_GORGE)) return null;
            if (Math.abs(land.height(near.getX(), near.getZ()) - LEDGE) > 5 || Math.abs(land.height(far.getX(), far.getZ()) - LEDGE) > 5) return null;
            if (!land.roughly(wall.getX(), LEDGE + 14, wall.getZ()) || !land.roughly(back.getX(), LEDGE + 14, back.getZ())) return null;
        }
        return s;
    }

    private static int reach(Noise line, Settlement.Site s, int u, int way, double to) {
        for (int v = 1; v < 60; v++) {
            BlockPos q = s.at(u, v * way, 0);
            if (way * line.get(q.getX(), 0, q.getZ()) >= Math.abs(to)) return v;
        }
        return 60;
    }

    private static int at(Settlement.Site s, int row, int u) {
        return s.lie()[row + Math.clamp(MIDDLE + Math.round(u / 8F), 0, SPOTS - 1)];
    }

    // ------------------------------------------------------------------------- what stands where
    private static Town.Lot[] plan(Settlement.Site s) {
        List<Town.Lot> lots = new ArrayList<>();
        lots.add(new Town.Lot(0, 0, 10, ValveNine::controlHouse, true));
        for (int side = -1; side <= 1; side += 2) {
            lots.add(new Town.Lot(0, side * 14, 5, ValveNine::bridge, true));
            lots.add(new Town.Lot(0, side * 28, 5, ValveNine::bridge, true));
        }
        near(lots, s, -16, 7, 5, ValveNine::canteen);
        near(lots, s, 15, 7, 5, ValveNine::bunkhouse);
        near(lots, s, -32, 5, 4, ValveNine::garden);
        near(lots, s, 30, 4, 1, (p, b, site) -> PipeWorks.climb(p, "gorge.climb_up"));
        far(lots, s, 17, 7, 3, ValveNine::workshop);
        far(lots, s, -17, 7, 2, ValveNine::yard);
        far(lots, s, 34, 3, 2, ValveNine::gate);
        far(lots, s, -34, 3, 2, ValveNine::gate);
        far(lots, s, 0, 3, 1, ValveNine::notices);
        return lots.toArray(Town.Lot[]::new);
    }

    /** On the ledge without rails, {@code deep} blocks from the cliff. The other ledge has been made level for the trains, so everything over there keeps to their height. */
    private static void near(List<Town.Lot> lots, Settlement.Site s, int u, int half, int deep, Town.Part part) {
        lots.add(new Town.Lot(u, at(s, NEAR_CLIFF, u) + deep, half, part, false));
    }

    private static void far(List<Town.Lot> lots, Settlement.Site s, int u, int half, int deep, Town.Part part) {
        lots.add(new Town.Lot(u, at(s, FAR_CLIFF, u) - deep, half, part, true));
    }

    static final Town TOWN = new Town(new Settlement.Kind(FrostboundBiomes.GLASS_PIPE_CARAMEL_GORGE, CELL, 56, 400, 1.0, 9102, ValveNine::fit), 6,
        b -> (b.chance(0.5) ? Blocks.GRAVEL : b.chance(0.6) ? Blocks.SPRUCE_PLANKS : Blocks.COARSE_DIRT).defaultBlockState(), () -> Blocks.SPRUCE_FENCE, () -> Blocks.LANTERN, ValveNine::plan);

    /** The space round the house belongs to its own pipes; the net of the gorge goes round it. */
    static boolean clear(Settlement.Site s, int x, int z) {
        return s != null && Math.abs(s.u(x, z)) <= 13 && s.v(x, z) >= at(s, NEAR_CLIFF, 0) - 2 && s.v(x, z) <= at(s, FAR_CLIFF, 0) + 2;
    }

    private static final Block BRICK = Blocks.BRICKS, CUT = Blocks.CUT_COPPER.waxed().unaffected(), PLATE = Blocks.COPPER_BLOCK.waxed().unaffected();
    private static final Supplier<Block> BEAM = () -> SweetBlocks.TRESTLE_SPRUCE_BEAM.get(), PLANKS = () -> Blocks.SPRUCE_PLANKS, SLAB = () -> Blocks.SPRUCE_SLAB, SEAT = () -> Blocks.SPRUCE_STAIRS,
        CUT_SLAB = () -> Blocks.CUT_COPPER_SLAB.waxed().unaffected(), RAILING = () -> SweetBlocks.GARLAND_RAILING.get();

    private static final House.Style STYLE = new House.Style(b -> (b.chance(0.85) ? Blocks.STONE_BRICKS : Blocks.CRACKED_STONE_BRICKS).defaultBlockState(), b -> Blocks.BRICKS.defaultBlockState(),
        () -> Blocks.STRIPPED_SPRUCE_LOG, PLANKS, SEAT, SLAB, () -> Blocks.SPRUCE_FENCE, () -> Blocks.CUT_COPPER_STAIRS.waxed().unaffected(), CUT_SLAB, () -> CUT, () -> Blocks.SPRUCE_DOOR,
        () -> Blocks.SPRUCE_TRAPDOOR, () -> Blocks.LANTERN, 0.03);

    // ------------------------------------------------------------------------- the control house
    private static double round(int u, int v) {
        return Math.sqrt(u * u + v * v);
    }

    /** From below: the trunk, the works in a copper funnel, the deck, the hall with the nine pipes, the foreman's room, the roof with its chimneys. */
    private static void controlHouse(Plan p, Brush b, Settlement.Site s) {
        trunk(p);
        for (int y = -9; y <= -1; y++) {
            double r = 2.4 + (y + 9) * 0.58;
            for (int u = -8; u <= 8; u++) for (int v = -8; v <= 8; v++) {
                double d = round(u, v);
                if (d > r) continue;
                boolean skin = d > r - 1.1, rib = u == 0 || v == 0 || Math.abs(u) == Math.abs(v);
                if (skin || y == -9) p.put(u, v, y, rib ? PLATE : y % 3 == 0 ? PipeWorks.copper().getBlock() : CUT);
                else if (Math.abs(u) > 1 || Math.abs(v) > 1) p.put(u, v, y, PipeWorks.copper());
            }
        }
        // the deck, and the railing round it
        for (int u = -10; u <= 10; u++) for (int v = -10; v <= 10; v++) {
            double d = round(u, v);
            if (d > 9.4) continue;
            boolean edge = d > 8.4;
            p.put(u, v, 0, edge ? Brush.pillar(BEAM, Math.abs(u) > Math.abs(v) ? p.ahead.getAxis() : p.right.getAxis()) : PLANKS.get().defaultBlockState());
            if (edge && Math.abs(u) > 1) p.put(u, v, 1, RAILING);
            if (d > 6.6 && d <= 8.4 && b.chance(0.35)) b.snow(p.at(u, v, 0));
        }
        for (int k = 0; k < 8; k++) {
            int u = (int) Math.round(8.4 * Math.cos((k + 0.5) * Math.PI / 4)), v = (int) Math.round(8.4 * Math.sin((k + 0.5) * Math.PI / 4));
            if (p.get(u, v, 1).is(RAILING.get())) p.put(u, v, 2, Blocks.LANTERN);
        }
        drum(p, 1, 5, 6.3, true);
        for (int u = -7; u <= 7; u++) for (int v = -7; v <= 7; v++) {
            double d = round(u, v);
            if (d <= 7.3 && d > 5.4) p.put(u, v, 6, d > 6.3 ? Plan.slab(CUT_SLAB, false) : CUT.defaultBlockState());
            else if (d <= 5.4) p.put(u, v, 6, PLANKS);
        }
        drum(p, 7, 10, 5.3, false);
        for (int y = 11; y <= 17; y++) {                                              // a bell of copper: steep at the top, flaring out at the eaves
            double r = new double[] {6.6, 5.6, 4.5, 3.5, 2.6, 1.8, 1.1}[y - 11];
            for (int u = -7; u <= 7; u++) for (int v = -7; v <= 7; v++) {
                double d = round(u, v);
                if (d > r) continue;
                if (d > r - 1.5 || y == 17) {
                    p.put(u, v, y, d > r - 0.6 && y < 13 ? Plan.slab(CUT_SLAB, false) : CUT.defaultBlockState());
                    if (b.chance(0.55) && y < 17) b.snow(p.at(u, v, y));
                } else p.clear(u, v, y);
            }
        }
        for (int[] at : new int[][] {{4, 4, 15}, {-4, 4, 19}, {-4, -4, 12}}) chimney(p, at[0], at[1], at[2]);
        chimney(p, 0, 0, 21, 16);
        wheel(p);
        hall(p, b);
        office(p, b);
        // the ninth pipe goes up from the roof, higher than all others, and there is nothing in it
        BlockState silent = PipeWorks.pipe(PipeContents.EMPTY, Direction.UP);
        for (int y = 7; y <= 34; y++) for (int u = 4; u <= 5; u++) for (int v = -5; v <= -4; v++) p.put(u, v, y, y % 9 == 7 || y > 33 ? PipeWorks.copper() : silent);
        for (int u = 3; u <= 6; u++) for (int v = -6; v <= -3; v++) for (int y : new int[] {7, 16, 25}) p.put(u, v, y, PipeWorks.copper());
        b.icicle(p.at(3, -6, 24), 3);
        b.icicle(p.at(6, -3, 15), 2);
        b.icicle(p.at(6, -6, 24), 2);
    }

    /** Glass three wide from the stream up into the house, and four legs round it. */
    private static void trunk(Plan p) {
        Brush b = p.b;
        BlockState glass = PipeWorks.pipe(PipeContents.CARAMEL, Direction.UP);
        int foot = -9;
        while (foot > -40 && !Chasm.natural(p.get(0, 0, foot))) foot--;
        for (int y = foot; y <= -9; y++) for (int u = -2; u <= 2; u++) for (int v = -2; v <= 2; v++) {
            boolean collar = Math.floorMod(y, 7) == 5 || y < foot + 4;
            int far = Math.max(Math.abs(u), Math.abs(v));
            if (far == 2 ? collar && Math.abs(u) + Math.abs(v) < 4 : true) p.put(u, v, y, collar ? PipeWorks.copper() : glass);
        }
        for (int u = -6; u <= 6; u += 12) for (int v = -6; v <= 6; v += 12) {
            for (int y = -1; y > -40 && !Chasm.natural(p.get(u, v, y)); y--) p.put(u, v, y, BEAM);
            for (int y = -1; y >= -4; y--) {                                                        // knees under the deck
                int k = -y;
                if (k < 3) p.put(u, v + Integer.signum(v) * k, k - 3, Brush.pillar(BEAM, p.ahead.getAxis()));
            }
        }
        for (int y : new int[] {-9, -16, -23}) for (int k = -5; k <= 5; k++) for (int side = -6; side <= 6; side += 12) {      // frames at the height of the collars
            p.open(k, side, y, Brush.pillar(BEAM, p.right.getAxis()));
            p.open(side, k, y, Brush.pillar(BEAM, p.ahead.getAxis()));
        }
        for (int y : new int[] {-9, -16, -23}) for (int k = 3; k <= 5; k++) for (int side = -1; side <= 1; side += 2) {      // and braces from them to the trunk
            p.open(0, side * k, y, Brush.pillar(BEAM, p.ahead.getAxis()));
            p.open(side * k, 0, y, Brush.pillar(BEAM, p.right.getAxis()));
        }
        b.hang(p.at(6, 5, -10), 1, () -> Blocks.LANTERN);
        b.hang(p.at(-6, -5, -10), 1, () -> Blocks.LANTERN);
    }

    /** A round wall of brick with copper ribs. */
    private static void drum(Plan p, int from, int to, double r, boolean doors) {
        for (int u = -7; u <= 7; u++) for (int v = -7; v <= 7; v++) {
            double d = round(u, v);
            if (d > r) continue;
            boolean wall = round(Math.abs(u) + 1, v) > r || round(u, Math.abs(v) + 1) > r;
            for (int y = from; y <= to; y++) {
                if (!wall) {
                    p.clear(u, v, y);
                    continue;
                }
                double turn = Math.floorMod(Math.round(Math.toDegrees(Math.atan2(v, u))), 45L);
                boolean rib = turn < 7 || turn > 38, window = !rib && turn > 13 && turn < 32 && y > from && y < to;
                p.put(u, v, y, window ? Blocks.GLASS_PANE : rib && !(u == 0 || v == 0) ? PLATE : y == from || y == to ? CUT : BRICK);
            }
        }
        if (!doors) return;
        for (int side = -1; side <= 1; side += 2) for (int v = 5; v <= 6; v++) for (int u = -1; u <= 1; u++) for (int y = 1; y <= 4; y++) {
            boolean frame = Math.abs(u) == 1 || y == 4;
            if (v == 6) p.put(u, side * v, y, frame ? PipeWorks.copper() : y <= 3 ? Brush.AIR : CUT.defaultBlockState());
            else if (!frame || y < 4 && u == 0) p.clear(u, side * v, y);
        }
    }

    private static void chimney(Plan p, int u, int v, int top) {
        chimney(p, u, v, top, 1);
    }

    private static void chimney(Plan p, int u, int v, int top, int from) {
        for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++) for (int y = from; y <= top; y++)
            p.put(u + x * (u < 0 ? -1 : 1), v + z * (v < 0 ? -1 : 1), y, y == top ? SweetBlocks.STEAM_EXHAUST_VENT.get().defaultBlockState() : y % 6 == 3 || y == top - 1 ? PipeWorks.copper() : BRICK.defaultBlockState());
    }

    /** The wheel of Number Nine, taller than two men, on the side that looks down the gorge. Nobody has turned it since that night. */
    private static void wheel(Plan p) {
        Block red = Blocks.DYED_TERRACOTTA.pick(net.minecraft.world.item.DyeColor.RED);
        for (int u = 6; u <= 11; u++) p.put(u, 0, -3, u == 11 ? PLATE.defaultBlockState() : Brush.pillar(BEAM, p.right.getAxis()));
        for (int v = -5; v <= 5; v++) for (int y = -5; y <= 5; y++) {
            double d = round(v, y);
            if (d <= 5.3 && d > 4.2 || d <= 4.2 && (v == 0 || y == 0) && d > 0) p.put(11, v, y - 3, red);
        }
        for (int v = -1; v <= 1; v += 2) p.put(11, v, -3, PLATE);
        for (int y = -1; y <= 1; y += 2) p.put(11, 0, y - 3, PLATE);
    }

    /** The hall. Eight pipes along the wall that hum, one that does not; a stool in front of each. */
    private static void hall(Plan p, Brush b) {
        for (int u = -1; u <= 1; u++) for (int v = -1; v <= 1; v++) for (int y = 0; y <= 6; y++) p.put(u, v, y, y == 0 || y == 6 ? PipeWorks.copper() : PipeWorks.pipe(PipeContents.CARAMEL, Direction.UP));
        PipeContents[] runs = {PipeContents.CARAMEL, PipeContents.CHOCOLATE, PipeContents.CARAMEL, PipeContents.BERRY_SYRUP, PipeContents.CHOCOLATE, PipeContents.CARAMEL, PipeContents.BERRY_SYRUP, PipeContents.CHOCOLATE, PipeContents.EMPTY};
        int[][] at = {{-5, -1}, {-5, 1}, {-4, 3}, {-3, 4}, {3, 4}, {4, 3}, {5, 1}, {5, -1}, {4, -3}};
        for (int k = 0; k < at.length; k++) {
            int u = at[k][0], v = at[k][1];
            for (int y = 1; y <= 5; y++) p.put(u, v, y, y == 1 || y == 5 ? PipeWorks.copper() : PipeWorks.pipe(runs[k], Direction.UP));
            boolean wide = Math.abs(u) > Math.abs(v);
            Direction in = wide ? u > 0 ? p.right.getOpposite() : p.right : v > 0 ? p.ahead.getOpposite() : p.ahead;
            BlockPos before = p.at(u, v, 3).relative(in);
            if (b.isOpen(before)) {
                p.set(p.at(u, v, 3), PipeWorks.copper());
                Clutter.plaque(b, before, in, "nine.pipe_" + (k + 1));
            }
            BlockPos stool = p.at(u, v, 1).relative(in, 2);
            if (k % 2 == 0 && b.isOpen(stool)) b.force(stool, Brush.stairs(SEAT, in, false));
        }
        Clutter.lectern(b, p.at(2, -3, 1), p.ahead.getOpposite(), "valve_log");
        p.put(-2, -4, 1, Blocks.CARTOGRAPHY_TABLE);
        p.put(-3, -4, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(-3, -4, 1), "pump_house");
        p.put(-3, -4, 2, CocoaValley.mugs(b, false));
        // the way up, behind the trunk
        for (int y = 1; y <= 6; y++) {
            p.put(-4, -3, y, Brush.pillar(BEAM, Direction.Axis.Y));
            p.put(-3, -3, y, Plan.ladder(p.right));
        }
        b.hang(p.at(3, 0, 5), 1, () -> Blocks.LANTERN);
        b.hang(p.at(-3, 0, 5), 1, () -> Blocks.LANTERN);
        Clutter.plaque(b, p.at(2, 7, 2), p.ahead, "nine.house");
        Clutter.plaque(b, p.at(2, -7, 2), p.ahead.getOpposite(), "nine.gone");
    }

    /** The foreman's room under the roof: a bed, a desk, and windows to every side. */
    private static void office(Plan p, Brush b) {
        p.put(3, 2, 7, Blocks.BED.pick(net.minecraft.world.item.DyeColor.GREEN).defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.FACING, p.ahead).setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT));
        p.put(3, 3, 7, Blocks.BED.pick(net.minecraft.world.item.DyeColor.GREEN).defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.FACING, p.ahead).setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
        p.put(2, 3, 7, Blocks.CHEST.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.ahead.getOpposite()));
        b.stock(p.at(2, 3, 7), "valve_office");
        for (int u = -2; u <= 0; u++) p.put(u, 3, 7, Plan.counter(SLAB));
        p.put(-1, 2, 7, Brush.stairs(SEAT, p.ahead.getOpposite(), false));
        p.put(-2, 3, 8, Plan.candles(3));
        p.put(0, 3, 8, CocoaValley.mugs(b, false));
        p.put(-3, 2, 7, Blocks.BOOKSHELF);
        p.put(-3, 1, 7, Blocks.BOOKSHELF);
        p.put(-3, 2, 8, Blocks.LANTERN);
        Clutter.plaque(b, p.at(-1, 4, 9), p.ahead.getOpposite(), "nine.desk");
        b.hang(p.at(0, 0, 13), 2, () -> Blocks.LANTERN);
        for (int u = -2; u <= 2; u++) for (int v = -1; v <= 1; v++) if (b.isOpen(p.at(u, v, 7)) && !b.get(p.at(u, v, 6)).isAir()) p.put(u, v, 7, Blocks.CARPET.pick(net.minecraft.world.item.DyeColor.BROWN).defaultBlockState());
        p.clear(-3, -3, 7);
        p.open(3, -1, 7, Clutter.barrel(Direction.UP));
    }

    // ------------------------------------------------------------------------- the bridges
    /** From the house toward the ledge on this side: planks between garlands, and above them the two mains that go into the cliff. Each piece builds its own stretch. */
    private static void bridge(Plan p, Brush b, Settlement.Site s) {
        int from = s.v(p.o.getX(), p.o.getZ()), side = Integer.signum(from), a = Math.abs(from) == 14 ? 8 : 21, z = Math.abs(from) == 14 ? 20 : 34;
        int brink = Math.abs(at(s, side > 0 ? FAR_BRINK : NEAR_BRINK, 0)) + 2;
        for (int k = a; k <= z; k++) {
            int v = side * k - from;
            if (k <= brink || !Chasm.natural(p.get(0, v, 0)) && k <= brink + 4) {
                for (int u = -2; u <= 2; u++) {
                    boolean edge = Math.abs(u) == 2;
                    p.put(u, v, 0, edge ? Brush.pillar(BEAM, p.ahead.getAxis()) : PLANKS.get().defaultBlockState());
                    for (int y = 1; y <= 4; y++) if (Chasm.natural(p.get(u, v, y))) p.clear(u, v, y);
                    if (edge && !(side > 0 && k > brink - 1)) p.put(u, v, 1, RAILING);
                    if (edge && k % 6 == 2) p.put(u, v, 2, Blocks.LANTERN);
                }
                if (k % 6 == 5) for (int u = -2; u <= 2; u++) p.put(u, v, -1, Brush.pillar(BEAM, p.right.getAxis()));
                if (b.chance(0.4)) b.snow(p.at(b.in(-1, 1), v, 0));
            }
            // the mains
            for (int u : new int[] {-6, 5}) {
                if (Chasm.natural(p.get(u, v, 8))) continue;
                boolean collar = k % 9 >= 7 || Chasm.natural(p.get(u, v + side, 8));
                BlockState glass = PipeWorks.pipe(u < 0 ? PipeContents.BERRY_SYRUP : PipeContents.CARAMEL, p.ahead);
                for (int x = collar ? -1 : 0; x <= (collar ? 2 : 1); x++) for (int y = collar ? 7 : 8; y <= (collar ? 10 : 9); y++) p.put(u + x, v, y, collar ? PipeWorks.copper() : glass);
            }
        }
        if (a != 8) return;
        // from the mains across to the house
        for (int u : new int[] {-6, 5}) for (int k = 4; k <= 8; k++) for (int x = 0; x <= 1; x++) for (int y = 8; y <= 9; y++) p.open(u + x, side * k - from, y, PipeWorks.copper());
    }

    // ------------------------------------------------------------------------- on the ledges
    private static void clearing(Plan p, int u0, int v0, int u1, int v1) {
        PipeWorks.level(p, u0, v0, u1, v1, 9);
    }

    /** Where everybody eats. The sandwiches for the way were made here, and the list of who takes how many still hangs there. */
    private static void canteen(Plan p, Brush b, Settlement.Site s) {
        clearing(p, -7, -5, 7, 4);
        House h = new House(p, STYLE).lived().wing(-6, -5, 6, 1, 1).wing(-2, -5, 2, 3, 1).raise().door(0, 3).hearth(-6, -2, true).windows(1.0);
        for (int u = 3; u <= 5; u++) h.keep(u, -1, 1, Plan.counter(SLAB));
        h.keep(4, -1, 2, Blocks.CAKE.defaultBlockState());
        h.keep(3, -1, 2, CocoaValley.mugs(b, true));
        h.furnish(House.Room.KITCHEN, 0, 3, -4, 5, 0, "canteen").furnish(House.Room.TAVERN, 0, -5, -4, 2, 2, null).weather();
        Clutter.plaque(b, p.at(-1, 4, 3), p.ahead, "nine.canteen");
        Clutter.sign(b, p.at(4, 3, 1), p.ahead, "nine.lunch");
        p.open(-4, 3, 1, Clutter.barrel(Direction.UP));
        p.open(-5, 3, 1, Clutter.crate());
        PipeWorks.lamp(p, 6, 3);
        chimney(p, 6, -5, 9, 4);
    }

    private static void bunkhouse(Plan p, Brush b, Settlement.Site s) {
        clearing(p, -7, -5, 7, 4);
        House h = new House(p, STYLE).lived().wing(-6, -5, 1, 1, 2).wing(1, -4, 6, 2, 1).raise().door(-2, 1).door(4, 2).hearth(-6, -3, false).ladder(0, -4, 0).windows(1.0);
        h.furnish(House.Room.PARLOUR, 0, -5, -4, 0, 0, null).furnish(House.Room.WORKSHOP, 0, 2, -3, 5, 1, "pump_house").furnish(House.Room.BUNKS, 1, -5, -4, 0, 0, "canteen").weather();
        Clutter.plaque(b, p.at(-1, 2, 2), p.ahead, "nine.bunks");
        Clutter.plaque(b, p.at(5, 3, 2), p.ahead, "nine.pip");
        Clutter.woodpile(p, -6, 3, 1, () -> Blocks.SPRUCE_LOG);
        if (b.chance(0.6)) Clutter.snowman(p, 1, 4, 1, p.ahead);
        PipeWorks.lamp(p, 2, 3);
    }

    /** Old Ferrule's garden: the only green thing for miles, warmed by a pipe that runs under it. */
    private static void garden(Plan p, Brush b, Settlement.Site s) {
        clearing(p, -5, -3, 5, 3);
        for (int u = -4; u <= 4; u++) for (int v = -2; v <= 2; v++) {
            boolean rim = Math.abs(u) == 4 || Math.abs(v) == 2;
            p.put(u, v, 0, rim ? CUT : Math.floorMod(u, 3) == 0 ? PipeWorks.copper().getBlock() : Blocks.PODZOL);
            for (int y = 1; y <= 3; y++) if (rim) p.put(u, v, y, u == 0 && v == 2 && y < 3 ? Brush.AIR.getBlock() : Math.abs(u) == 4 && Math.abs(v) == 2 ? PLATE : y == 1 ? BRICK : Blocks.GLASS);
            else if (y < 3) p.clear(u, v, y);
            p.put(u, v, 4, rim ? Plan.slab(CUT_SLAB, false) : Blocks.GLASS.defaultBlockState());
            if (!rim && Math.floorMod(u, 3) != 0) p.open(u, v, 1, b.any(Blocks.FERN, Blocks.POPPY, Blocks.SWEET_BERRY_BUSH, Blocks.OXEYE_DAISY));
        }
        p.put(-3, 1, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(-3, 1, 1), "canteen");
        b.hang(p.at(0, 0, 3), 0, () -> Blocks.LANTERN);
        Clutter.sign(b, p.at(2, 3, 1), p.ahead, "nine.garden");
        p.open(5, 1, 1, SweetBlocks.STEAM_EXHAUST_VENT);
    }

    /** Behind the rails, half in the rock. Something was being built here for the ladder party. */
    private static void workshop(Plan at, Brush b, Settlement.Site s) {
        Plan p = new Plan(b, at.o, at.ahead.getOpposite());
        clearing(p, -7, -6, 7, 1);
        House h = new House(p, STYLE).lived().wing(-6, -6, 5, 0, 1).raise().door(-3, 0).windows(1.0);
        for (int u = 1; u <= 3; u++) for (int y = 1; y <= 3; y++) p.clear(u, 0, y);                                    // the big door stands open
        h.keep(1, -3, 1, Blocks.ANVIL.defaultBlockState()).keep(3, -4, 1, Blocks.BLAST_FURNACE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.ahead));
        for (int v = -4; v <= -1; v++) h.keep(-1, v, 1, Brush.pillar(BEAM, p.ahead.getAxis()));                          // a ladder, not long enough by far
        h.furnish(House.Room.WORKSHOP, 0, -5, -5, 4, -1, "pump_house").weather();
        Clutter.plaque(b, p.at(-4, 1, 2), p.ahead, "nine.workshop");
        for (int u = -6; u <= -5; u++) p.open(u, 1, 1, PipeWorks.pipe(PipeContents.EMPTY, p.right));
        p.open(-6, 1, 2, PipeWorks.pipe(PipeContents.EMPTY, p.right));
        chimney(p, 5, -6, 8, 4);
    }

    /** The goods yard: a platform along the rails, a crane, and everything that should have left on the solstice. */
    private static void yard(Plan at, Brush b, Settlement.Site s) {
        Plan p = new Plan(b, at.o, at.ahead.getOpposite());
        clearing(p, -8, -5, 8, 1);
        net.minecraft.util.RandomSource dice = s.random(17);
        for (int u = -7; u <= 7; u++) for (int v = -4; v <= 0; v++) {
            p.put(u, v, 1, v == 0 || Math.abs(u) == 7 ? Brush.pillar(BEAM, v == 0 ? p.right.getAxis() : p.ahead.getAxis()) : PLANKS.get().defaultBlockState());
            if (v == 0 || u == 0 || !b.isOpen(p.at(u, v, 2))) continue;
            for (int y = 2; y <= (v < -2 ? 3 : 2); y++) {
                double what = dice.nextDouble();
                if (what > 0.68 || y == 3 && !b.get(p.at(u, v, 2)).canOcclude()) break;
                p.put(u, v, y, what < 0.14 ? PipeWorks.gift(dice) : what < 0.5 ? Clutter.crate() : Clutter.barrel(Direction.UP));
            }
        }
        for (int u = -6; u <= -4; u += 2) {
            p.put(u, -1, 2, Clutter.barrel(p.ahead));
            b.stock(p.at(u, -1, 2), "gift_cart");
        }
        p.put(0, 1, 1, Plan.slab(SLAB, false));
        Clutter.crane(p, 2, -2, 2, 6, 4);
        for (int u = -7; u <= 7; u += 7) {
            for (int y = 2; y <= 4; y++) p.put(u, -4, y, BEAM);
            p.put(u, -4, 5, Blocks.LANTERN);
        }
        Clutter.sign(b, p.at(0, 0, 2), p.ahead, "nine.yard");
    }

    private static void gate(Plan at, Brush b, Settlement.Site s) {
        Plan p = new Plan(b, at.o, at.ahead.getOpposite());
        clearing(p, -2, -1, 2, 1);
        for (int u = -1; u <= 1; u += 2) for (int y = 1; y <= 4; y++) p.put(u, 0, y, BEAM);
        for (int u = -2; u <= 2; u++) p.put(u, 0, 5, Brush.pillar(BEAM, p.right.getAxis()));
        p.put(0, 0, 4, PLANKS);
        p.put(0, 0, 3, PLANKS);
        for (int k = 0; k < 2; k++) Clutter.plaque(b, p.at(0, k == 0 ? 1 : -1, 3), k == 0 ? p.ahead : p.ahead.getOpposite(), "nine.gate");
        b.hang(p.at(-2, 0, 4), 0, () -> Blocks.LANTERN);
        b.hang(p.at(2, 0, 4), 0, () -> Blocks.LANTERN);
        for (int u = -2; u <= 2; u++) b.snow(p.at(u, 0, 5));
    }

    /** Where bridge and railway meet: the board with everything one has to know. */
    private static void notices(Plan at, Brush b, Settlement.Site s) {
        Plan p = new Plan(b, at.o, at.ahead.getOpposite());
        clearing(p, -3, -1, 3, 1);
        for (int u = -2; u <= 2; u++) for (int y = 1; y <= 3; y++) p.put(u, 0, y, Math.abs(u) == 2 ? BEAM.get() : y == 1 ? Brush.AIR.getBlock() : PLANKS.get());
        for (int u = -2; u <= 2; u++) p.put(u, 0, 4, Plan.slab(CUT_SLAB, false));
        for (int u = -1; u <= 1; u++) Clutter.plaque(b, p.at(u, 1, 2), p.ahead, "nine.board_" + (u + 2));
        PipeWorks.lamp(p, 3, 1);
    }

    // ------------------------------------------------------------------------- the country round it
    /** A finger post that points to the town, on the ledges and up on the rim. */
    static boolean signpost(Brush b) {
        BlockPos at = b.at();
        Settlement.Site s = Settlement.near(b.level(), TOWN.kind, at.getX(), at.getZ(), 230);
        if (s == null || TOWN.covers(b, 6) || b.unevenness(1) > 1 || !b.isOpen(at.above()) || !Chasm.natural(b.get(at)) || at.getY() < 86) return false;
        double n = Chasm.line(b.level()).get(at.getX(), 0, at.getZ());
        if (Math.abs(n - Chasm.RAILS) < 0.011) return false;
        int x = s.heart().getX() - at.getX(), z = s.heart().getZ() - at.getZ(), far = Math.max(Math.abs(x), Math.abs(z));
        if (far < 48) return false;
        Direction to = Direction.getApproximateNearest(x, 0, z);
        for (int y = 1; y <= 3; y++) b.force(at.above(y), Brush.pillar(BEAM, Direction.Axis.Y));
        b.force(at.above(4), PLANKS.get().defaultBlockState());
        b.force(at.above(5), Blocks.LANTERN.defaultBlockState());
        for (Direction d : Direction.Plane.HORIZONTAL) if (d.getAxis() != to.getAxis()) Clutter.plaque(b, at.above(4).relative(d), d, "nine.way_" + to.getName());
        b.finish();
        return true;
    }
}
