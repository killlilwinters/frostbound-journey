package dev.frostbound.tale.world;

import dev.frostbound.sweet.ParcelPileBlock;
import dev.frostbound.sweet.PipeContents;
import dev.frostbound.sweet.SweetBlocks;
import dev.frostbound.worldgen.feature.FeatureUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CopperBulbBlock;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

/** What the pipe crews of the gorge left along its ledges: basins that catch the caramel, pump houses in the rock, loading platforms, benches, leaks, and chimneys up on the rim. */
final class PipeWorks {
    private static final Supplier<Block> SLAB = () -> Blocks.SPRUCE_SLAB, SEAT = () -> Blocks.SPRUCE_STAIRS, PLANKS = () -> Blocks.SPRUCE_PLANKS;
    static final int SIGNS = 8;

    private PipeWorks() {}

    /** A row of places along one line of the gorge, one or none in each cell of a grid. */
    private record Series(double at, int cell, int apart, int salt, Works works) {
        BlockPos spot(Chasm c, int i, int j) {
            RandomSource dice = Chasm.dice(c.b.level().getSeed(), i, j, salt);
            return c.slide(i * cell + dice.nextInt(cell), j * cell + dice.nextInt(cell), at);
        }

        /** The places of this row that lie in this chunk and not too close to the ones before them. */
        List<BlockPos> here(Chasm c) {
            List<BlockPos> found = new ArrayList<>();
            int i0 = Math.floorDiv(c.x0 + 8, cell), j0 = Math.floorDiv(c.z0 + 8, cell);
            for (int i = i0 - 2; i <= i0 + 2; i++) for (int j = j0 - 2; j <= j0 + 2; j++) {
                BlockPos s = spot(c, i, j);
                if (s == null || !c.own(s.getX(), s.getZ())) continue;
                boolean crowded = false;
                for (int di = -2; di <= 2 && !crowded; di++) for (int dj = -2; dj <= 2 && !crowded; dj++) {
                    if (di < 0 || di == 0 && dj <= 0) continue;
                    BlockPos t = spot(c, i + di, j + dj);
                    crowded = t != null && Math.max(Math.abs(t.getX() - s.getX()), Math.abs(t.getZ() - s.getZ())) < apart;
                }
                if (!crowded) found.add(s);
            }
            return found;
        }
    }

    private interface Works {
        void build(Plan p, Chasm c, RandomSource dice);
    }

    private static final Series BROW = new Series(-0.077, 40, 22, 6101, PipeWorks::brow), PLATFORM = new Series(0.0885, 44, 24, 6102, PipeWorks::behindTheRails), ROCK = new Series(-0.0895, 58, 24, 6103, (p, c, dice) -> pumpHouse(p, dice));

    static boolean places(Brush b) {
        Chasm c = new Chasm(b);
        if (!c.within(Chasm.RIM)) return false;
        List<BlockPos> brow = BROW.here(c);
        for (Series s : List.of(BROW, PLATFORM, ROCK)) for (BlockPos at : s == BROW ? brow : s.here(c)) {
            int y = c.floor(at.getX(), at.getZ(), Chasm.LEDGE + 4);
            if (Math.abs(y - Chasm.LEDGE) > 4 || !c.land(at.getX(), at.getZ())) continue;
            if (s == ROCK && brow.stream().anyMatch(t -> t.closerThan(at, 14))) continue;
            Brush here = b.moved(at.atY(y));
            if (ValveNine.TOWN.covers(here, 6)) continue;
            Plan p = new Plan(here, here.at(), c.down(at.getX(), at.getZ()));
            s.works.build(p, c, Chasm.dice(b.level().getSeed(), at.getX(), at.getZ(), s.salt + 7));
            p.finish();
        }
        return true;
    }

    private static void brow(Plan p, Chasm c, RandomSource dice) {
        double what = dice.nextDouble();
        if (what < 0.55 && basin(p, dice)) return;
        if (what < 0.72) leak(p, dice);
        else if (what < 0.87) listener(p, dice);
        else lunch(p, dice);
    }

    private static void behindTheRails(Plan p, Chasm c, RandomSource dice) {
        if (dice.nextDouble() < 0.5 && pumpHouse(p, dice)) return;
        if (dice.nextDouble() < 0.4 && climb(p, "gorge.climb_up")) return;
        if (dice.nextDouble() < 0.6) platform(p, dice);
        else shed(p, dice);
    }

    // ------------------------------------------------------------------------- small helpers
    static BlockState caramel() {
        return SweetBlocks.LIQUID_CARAMEL.get().defaultBlockState();
    }

    static BlockState falling(BlockState fluid) {
        return fluid.setValue(LiquidBlock.LEVEL, 8);
    }

    static BlockState copper() {
        return SweetBlocks.COPPER_PIPE_JOINT.get().defaultBlockState();
    }

    static BlockState valve(Direction out) {
        return SweetBlocks.COPPER_PIPE_VALVE.get().defaultBlockState().setValue(DirectionalBlock.FACING, out);
    }

    static BlockState pipe(PipeContents what, Direction along) {
        return SweetBlocks.GLASS_FLUID_PIPE.get().joined(what, along, along.getOpposite());
    }

    static BlockState bulb() {
        return Blocks.COPPER_BULB.waxed().unaffected().defaultBlockState().setValue(CopperBulbBlock.LIT, true);
    }

    static BlockState parcels(RandomSource dice, Direction facing) {
        return SweetBlocks.PARCEL_PILE.get().defaultBlockState().setValue(ParcelPileBlock.PILE, dice.nextInt(ParcelPileBlock.LOADS)).setValue(HorizontalDirectionalBlock.FACING, facing);
    }

    static PipeContents some(RandomSource dice) {
        return dice.nextDouble() < 0.5 ? PipeContents.CARAMEL : dice.nextDouble() < 0.6 ? PipeContents.CHOCOLATE : PipeContents.BERRY_SYRUP;
    }

    private static boolean rock(Plan p, int u, int v, int y) {
        return Chasm.natural(p.get(u, v, y));
    }

    /** Level ground for something that needs it: natural humps are taken away, gaps filled. */
    static void level(Plan p, int u0, int v0, int u1, int v1, int high) {
        for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) {
            for (int y = 1; y <= high; y++) {
                BlockState s = p.get(u, v, y);
                if (!s.isAir() && (Chasm.natural(s) || Chasm.soft(s))) p.clear(u, v, y);
            }
            boolean gap = false;
            for (int y = -1; y >= -7 && !gap; y--) gap = rock(p, u, v, y);
            if (!gap) continue;
            for (int y = -1; y >= -7 && !rock(p, u, v, y); y--) p.put(u, v, y, y > -3 ? Blocks.DIRT : Blocks.STONE);
            if (!rock(p, u, v, 0)) p.put(u, v, 0, Blocks.SNOW_BLOCK);
        }
    }

    /** A post with a lamp on it. */
    static void lamp(Plan p, int u, int v) {
        if (!p.b.get(p.at(u, v, 0)).canOcclude() || !p.b.isOpen(p.at(u, v, 2))) return;
        p.put(u, v, 1, Blocks.SPRUCE_FENCE);
        p.put(u, v, 2, Blocks.SPRUCE_FENCE);
        p.put(u, v, 3, Blocks.LANTERN);
    }

    // ------------------------------------------------------------------------- the catch basins
    /** A copper mouth high in the cliff pours caramel into a stepped wooden tub on the brink, and what is too much runs over the edge and down into the gorge. */
    private static boolean basin(Plan p, RandomSource dice) {
        Brush b = p.b;
        int cliff = 0;
        for (int v = -2; v >= -13 && cliff == 0; v--) if (rock(p, 0, v, 8) && rock(p, 1, v - 1, 9)) cliff = v;
        if (cliff == 0) return false;
        level(p, -4, -4, 5, 5, 6);
        for (int u = -4; u <= 5; u++) for (int v = -4; v <= 5; v++) {
            double du = Math.abs(u - 0.5), dv = Math.abs(v - 0.5), ring = Math.max(Math.max(du, dv), (du + dv) * 0.74);
            if (ring > 4.6) continue;
            if (ring <= 2.6) {
                p.put(u, v, 0, PLANKS);
                p.put(u, v, 1, caramel());
            } else if (ring <= 3.6) p.put(u, v, 1, Brush.pillar(() -> Blocks.STRIPPED_SPRUCE_LOG, du > dv ? p.ahead.getAxis() : p.right.getAxis()));
            else p.put(u, v, 1, Plan.slab(SLAB, false));
        }
        // the mouth
        for (int v = -1; v >= cliff - 1; v--) for (int u = -1; u <= 2; u++) for (int y = 7; y <= 10; y++) {
            boolean inside = u >= 0 && u <= 1 && y >= 8 && y <= 9;
            p.put(u, v, y, inside && v > -5 ? caramel() : copper());
        }
        for (int u = -2; u <= 3; u++) for (int y = 6; y <= 11; y++) if (!rock(p, u, cliff + 1, y) && (u == -2 || u == 3 || y == 6 || y == 11)) p.open(u, cliff + 1, y, copper());       // the plate it comes out of
        for (int u = -1; u <= 2; u++) p.put(u, 0, 10, copper());
        for (int u = -1; u <= 2; u += 3) p.put(u, 0, 9, copper());
        for (int u = 0; u <= 1; u++) for (int y = 9; y >= 2; y--) p.put(u, 0, y, falling(caramel()));
        p.open(-1, -1, 11, SweetBlocks.STEAM_EXHAUST_VENT);
        // over the brink
        for (int v = 3; v <= 13; v++) {
            boolean ground = false;
            for (int y = 0; y >= -2 && !ground; y--) ground = !b.isOpen(p.at(0, v, y));
            if (!ground) {
                for (int u = 0; u <= 1; u++) for (int y = 1; y > -50 && b.isOpen(p.at(u, v, y)); y--) p.put(u, v, y, falling(caramel()));
                break;
            }
            for (int u = -1; u <= 2; u++) {
                p.put(u, v, 0, PLANKS);
                p.put(u, v, 1, u == 0 || u == 1 ? caramel() : Brush.pillar(() -> Blocks.STRIPPED_SPRUCE_LOG, p.ahead.getAxis()));
                for (int y = 2; y <= 4; y++) if (Chasm.natural(p.get(u, v, y))) p.clear(u, v, y);
            }
        }
        lamp(p, -5, -2);
        lamp(p, 6, 3);
        if (p.b.get(p.at(-5, 2, 0)).canOcclude()) {
            p.open(-5, 2, 1, Clutter.barrel(Direction.UP));
            b.stock(p.at(-5, 2, 1), "tasting_dock");
        }
        Clutter.sign(b, p.at(6, -1, 1), p.right, "gorge.basin_" + (1 + dice.nextInt(3)));
        return true;
    }

    // ------------------------------------------------------------------------- the pump houses
    /** A brick room in the rock behind a copper door frame: pipes from floor to ceiling, a bench, spare parts, and always a place to sit. */
    static boolean pumpHouse(Plan p, RandomSource dice) {
        Brush b = p.b;
        int back = 0;
        for (int v = 1; v >= -5 && back == 0; v--) if (rock(p, 0, v, 2) && rock(p, -3, v, 3) && rock(p, 3, v, 3) && rock(p, 0, v, 5)) back = v;
        if (back == 0 || !rock(p, -4, back - 5, 2) || !rock(p, 4, back - 5, 2)) return false;
        Plan q = new Plan(b, p.at(0, back, 0), p.ahead);
        PipeContents what = some(dice), other = some(dice);
        Block brick = Blocks.BRICKS, trim = Blocks.CUT_COPPER.waxed().unaffected();
        for (int u = -4; u <= 4; u++) for (int v = -6; v <= 0; v++) for (int y = 0; y <= 5; y++) {
            boolean inside = Math.abs(u) <= 3 && v < 0 && v > -6 && y >= 1 && y <= (Math.abs(u) == 3 ? 3 : 4), front = v == 0;
            if (inside || front && Math.abs(u) <= 1 && y >= 1 && y <= 3) q.clear(u, v, y);
            else if (y == 0) q.put(u, v, y, Math.abs(u) <= 3 ? Math.floorMod(u + v, 2) == 0 ? trim : brick : Blocks.STONE);
            else if (front) q.put(u, v, y, y == 5 || Math.abs(u) == 2 || y == 4 && Math.abs(u) <= 1 ? y == 5 ? trim.defaultBlockState() : copper() : brick.defaultBlockState());
            else q.put(u, v, y, brick);
        }
        for (int u = -3; u <= 3; u++) for (int v = 1; v <= 3; v++) for (int y = 1; y <= 4; y++) if (Chasm.natural(q.get(u, v, y))) q.clear(u, v, y);
        // the machine at the back
        for (int u = -2; u <= 2; u += 4) {
            q.put(u, -5, 1, copper());
            q.put(u, -5, 2, pipe(u < 0 ? what : other, Direction.UP));
            q.put(u, -5, 3, pipe(u < 0 ? what : other, Direction.UP));
            q.put(u, -5, 4, copper());
        }
        for (int u = -1; u <= 1; u++) q.put(u, -5, 4, u == 0 ? bulb() : copper());
        q.put(0, -5, 1, SweetBlocks.COPPER_PUMP_JOINT);
        q.put(0, -5, 2, SweetBlocks.GLASS_FLUID_PIPE.get().joined(what, Direction.UP, Direction.DOWN));
        q.put(0, -5, 3, copper());
        q.put(-1, -5, 2, valve(p.ahead));
        q.put(1, -5, 1, Blocks.CAULDRON);
        // the bench, the spares, the chair
        q.put(-3, -4, 1, Blocks.CRAFTING_TABLE);
        q.put(-3, -3, 1, Clutter.barrel(Direction.UP));
        b.stock(q.at(-3, -3, 1), "pump_house");
        q.put(-3, -3, 2, CocoaValley.mugs(b, false));
        q.put(-3, -2, 1, Plan.slab(SLAB, true));
        if (dice.nextBoolean()) q.put(-3, -2, 2, Plan.candles(1 + dice.nextInt(3)));
        for (int v = -4; v <= -2; v++) q.put(3, v, 1, v == -3 ? copper() : SweetBlocks.GLASS_FLUID_PIPE.get().joined(PipeContents.EMPTY, p.ahead, p.ahead.getOpposite()));
        q.put(3, -4, 2, SweetBlocks.GLASS_FLUID_PIPE.get().joined(PipeContents.EMPTY));
        q.put(2, -1, 1, Brush.stairs(SEAT, q.right, false));
        b.hang(q.at(0, -2, 4), 0, () -> Blocks.LANTERN);
        for (int u = -3; u <= 3; u += 6) if (b.get(q.at(u, 1, 0)).canOcclude()) {
            q.put(u, 1, 1, SweetBlocks.TRESTLE_SPRUCE_BEAM);
            q.put(u, 1, 2, Blocks.LANTERN);
        }
        if (b.isOpen(q.at(-3, 0, 7))) {
            q.put(-3, 0, 6, copper());
            q.put(-3, 0, 7, SweetBlocks.STEAM_EXHAUST_VENT);
        }
        Clutter.plaque(b, q.at(-2, 1, 3), q.ahead, "gorge.pump_" + (1 + dice.nextInt(SIGNS)));
        return true;
    }

    // ------------------------------------------------------------------------- along the rails
    /** Where the presents are loaded: a wooden platform against the cliff, stacked with parcels. */
    private static void platform(Plan p, RandomSource dice) {
        Brush b = p.b;
        level(p, -5, -2, 5, 0, 4);
        for (int u = -5; u <= 5; u++) for (int v = -2; v <= 0; v++) {
            if (rock(p, u, v, 1)) continue;
            p.put(u, v, 1, v == 0 ? Brush.pillar(SweetBlocks.TRESTLE_SPRUCE_BEAM, p.right.getAxis()) : PLANKS.get().defaultBlockState());
            if (v == 0 || !b.isOpen(p.at(u, v, 2))) continue;
            double what = dice.nextDouble();
            if (what < 0.38) p.put(u, v, 2, parcels(dice, dice.nextBoolean() ? p.ahead : p.right));
            else if (what < 0.62) p.put(u, v, 2, dice.nextBoolean() ? Clutter.crate() : Clutter.barrel(Direction.UP));
        }
        for (int u = -5; u <= 5; u += 10) {
            for (int y = 1; y <= 4; y++) p.put(u, 0, y, Brush.pillar(SweetBlocks.TRESTLE_SPRUCE_BEAM, Direction.Axis.Y));
            p.open(u, 0, 5, Blocks.LANTERN);
        }
        for (int u = -4; u <= 4; u++) p.put(u, 0, 4, Brush.pillar(SweetBlocks.TRESTLE_SPRUCE_BEAM, p.right.getAxis()));
        for (int u = -4; u <= 4; u++) for (int v = -2; v <= 0; v++) if (b.isOpen(p.at(u, v, 5))) {
            p.put(u, v, 5, Plan.slab(SLAB, false));
            if (b.chance(0.8)) b.snow(p.at(u, v, 5));
        }
        for (int u = -3; u <= 3; u += 2) b.open(p.at(u, 1, 4), CocoaValley.garland(p.ahead));
        b.hang(p.at(0, -1, 4), 0, () -> Blocks.LANTERN);
        p.put(-4, -1, 2, Clutter.barrel(p.ahead));
        b.stock(p.at(-4, -1, 2), "gift_cart");
        p.open(0, 1, 1, Plan.slab(SLAB, false));
        Clutter.sign(b, p.at(3, 1, 1), p.ahead, "gorge.freight_" + (1 + dice.nextInt(4)));
    }

    /** A lean-to with rails, sleepers and tools. */
    private static void shed(Plan p, RandomSource dice) {
        Brush b = p.b;
        level(p, -4, -3, 3, 0, 4);
        for (int u = -4; u <= 3; u++) for (int v = -3; v <= 0; v++) {
            if (rock(p, u, v, 1)) continue;
            boolean post = (u == -4 || u == 3) && v == 0, wall = u == -4 || u == 3 || rock(p, u, v - 1, 2);
            for (int y = 1; y <= 3; y++) if (post) p.put(u, v, y, SweetBlocks.TRESTLE_SPRUCE_BEAM); else if (wall && v < 0) p.put(u, v, y, PLANKS);
            p.put(u, v, 4, v == 0 ? Brush.stairs(SEAT, p.ahead.getOpposite(), false) : PLANKS.get().defaultBlockState());
            if (b.chance(0.8)) b.snow(p.at(u, v, 4));
        }
        p.open(-3, -1, 1, Clutter.barrel(Direction.UP));
        if (b.get(p.at(-3, -1, 1)).is(Blocks.BARREL)) b.stock(p.at(-3, -1, 1), "pump_house");
        for (int u = -1; u <= 1; u++) p.open(u, -2, 1, Brush.pillar(SweetBlocks.TRESTLE_SPRUCE_BEAM, p.right.getAxis()));
        for (int u = -1; u <= 1; u++) if (dice.nextBoolean()) p.open(u, -2, 2, Brush.pillar(SweetBlocks.TRESTLE_SPRUCE_BEAM, p.right.getAxis()));
        p.open(2, -2, 1, Blocks.ANVIL.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.ahead));
        p.open(2, -1, 1, Blocks.SMITHING_TABLE);
        b.hang(p.at(0, -1, 3), 0, () -> Blocks.LANTERN);
        Clutter.sign(b, p.at(4, 0, 1), p.ahead, "gorge.shed_" + (1 + dice.nextInt(3)));
    }

    /** A tower of timber with a ladder in it, from the ledge up to the rim. The only way to get from the one to the other without wings. */
    static boolean climb(Plan p, String sign) {
        Brush b = p.b;
        int high = 0;
        for (int v = -4; v >= -14 && high == 0; v--) if (rock(p, 0, v, 14)) for (int y = 15; y < 48 && high == 0; y++) if (!rock(p, 0, v, y) && b.isOpen(p.at(0, v, y + 1)) && rock(p, 0, v, y - 1)) high = y - 1;
        if (high < 14) return false;
        level(p, -2, -2, 2, 2, 5);
        for (int y = 1; y <= high + 3; y++) for (int u = -2; u <= 2; u++) for (int v = -2; v <= 2; v++) {
            boolean post = Math.abs(u) == 2 && Math.abs(v) == 2 && y <= high + 2, back = u == 0 && v == -1 && y <= high - 1, way = u == 0 && v == 0 && y <= high, floor = y % 7 == 0 && y < high - 3 || y == high;
            BlockState s = post || back ? Brush.pillar(SweetBlocks.TRESTLE_SPRUCE_BEAM, Direction.Axis.Y) : way ? Plan.ladder(p.ahead) : floor ? Math.abs(u) == 2 || Math.abs(v) == 2 ? Brush.pillar(SweetBlocks.TRESTLE_SPRUCE_BEAM, Math.abs(u) == 2 ? p.ahead.getAxis() : p.right.getAxis()) : PLANKS.get().defaultBlockState()
                : (y % 7 == 1 && y > 1 && y < high - 2 || y == high + 1 && v > -2) && (Math.abs(u) == 2 || Math.abs(v) == 2) ? Blocks.SPRUCE_FENCE.defaultBlockState() : Brush.AIR;
            BlockState now = p.get(u, v, y);
            if (!s.isAir()) p.put(u, v, y, s);
            else if (Chasm.natural(now) || Chasm.soft(now)) p.clear(u, v, y);
        }
        // from the top across to the rim
        for (int v = -3; v >= -15; v--) {
            boolean there = rock(p, -1, v, high) && rock(p, 0, v, high) && rock(p, 1, v, high);
            for (int u = -1; u <= 1; u++) {
                for (int y = high + 1; y <= high + 3; y++) if (Chasm.natural(p.get(u, v, y)) || Chasm.soft(p.get(u, v, y))) p.clear(u, v, y);
                if (!rock(p, u, v, high)) p.put(u, v, high, PLANKS);
            }
            if (there) break;
            for (int u = -2; u <= 2; u += 4) if (b.isOpen(p.at(u, v, high))) {
                p.put(u, v, high, Brush.pillar(SweetBlocks.TRESTLE_SPRUCE_BEAM, p.ahead.getAxis()));
                p.put(u, v, high + 1, Blocks.SPRUCE_FENCE);
            }
        }
        for (int u = -2; u <= 2; u += 4) for (int v = -2; v <= 2; v += 4) p.put(u, v, high + 3, Blocks.LANTERN);
        for (int y = 7; y < high - 3; y += 7) b.hang(p.at(y % 2 == 0 ? 1 : -1, 1, y - 1), 0, () -> Blocks.LANTERN);
        for (int u = -1; u <= 1; u++) p.clear(u, 2, 1);
        Clutter.sign(b, p.at(2, 3, 1), p.ahead, sign);
        return true;
    }

    // ------------------------------------------------------------------------- on the other ledge
    /** A small pipe on trestles that has burst in the frost. Whatever ran out has gone hard. */
    private static void leak(Plan p, RandomSource dice) {
        Brush b = p.b;
        PipeContents what = some(dice);
        for (int u = -7; u <= 7; u++) {
            if (!b.isOpen(p.at(u, -1, 3))) continue;
            boolean joint = Math.floorMod(u, 5) == 2, burst = u >= -1 && u <= 1;
            if (joint) {
                p.put(u, -1, 3, copper());
                for (int y = 2; y > -6 && b.isOpen(p.at(u, -1, y)); y--) p.put(u, -1, y, Brush.pillar(SweetBlocks.TRESTLE_SPRUCE_BEAM, Direction.Axis.Y));
            } else if (!burst) p.put(u, -1, 3, pipe(u < 0 ? what : PipeContents.EMPTY, p.right));
        }
        for (int u = -1; u <= 1; u++) for (int v = -2; v <= 0; v++) if (b.isOpen(p.at(u, v, 1)) && b.get(p.at(u, v, 0)).canOcclude()) {
            if (u == 0 && v == -1) p.put(u, v, 1, Blocks.CAULDRON);
            else if (dice.nextDouble() < 0.5) p.put(u, v, 1, Plan.drift(1 + dice.nextInt(3)));
        }
        for (int u = -6; u <= 6; u++) if (b.isOpen(p.at(u, -1, 2)) && !b.get(p.at(u, -1, 3)).isAir() && dice.nextDouble() < 0.35) b.icicle(p.at(u, -1, 2), 1);
        p.open(3, 0, 1, Clutter.barrel(Direction.UP));
        if (b.get(p.at(3, 0, 1)).is(Blocks.BARREL)) b.stock(p.at(3, 0, 1), "pump_house");
        Clutter.sign(b, p.at(-3, 1, 1), p.ahead.getOpposite(), "gorge.leak_" + (1 + dice.nextInt(3)));
        lamp(p, -4, 1);
    }

    /** A stool beside a pipe. Somebody sat here every day and listened. */
    private static void listener(Plan p, RandomSource dice) {
        Brush b = p.b;
        PipeContents what = some(dice);
        level(p, -2, -2, 2, 2, 4);
        int top = 5 + dice.nextInt(3);
        for (int y = 1; y <= top; y++) p.put(0, -1, y, y == 1 || y == top || y == 4 ? copper() : pipe(what, Direction.UP));
        for (int v = -2; v >= -10 && b.isOpen(p.at(0, v, top)); v--) p.put(0, v, top, v % 4 == 0 ? copper() : pipe(what, p.ahead));
        p.put(0, -1, top + 1, SweetBlocks.STEAM_EXHAUST_VENT);
        p.put(1, -1, 2, valve(p.right));
        p.open(-1, 0, 1, Brush.stairs(SEAT, p.right.getOpposite(), false));
        p.open(-1, -1, 1, Clutter.barrel(Direction.UP));
        p.open(-1, -1, 2, CocoaValley.mugs(b, false));
        Clutter.sign(b, p.at(1, 1, 1), p.ahead, "gorge.listen_" + (1 + dice.nextInt(4)));
        lamp(p, 2, 0);
    }

    /** A bench with the best view of the gorge. */
    private static void lunch(Plan p, RandomSource dice) {
        Brush b = p.b;
        level(p, -3, -1, 3, 2, 4);
        for (int u = -1; u <= 1; u++) p.open(u, 0, 1, Brush.stairs(SEAT, p.ahead.getOpposite(), false));
        for (int u = -2; u <= 2; u += 4) p.open(u, 0, 1, Plan.slab(SLAB, true));
        p.open(-2, 0, 2, CocoaValley.mugs(b, dice.nextBoolean()));
        p.open(2, 0, 2, Blocks.CAKE);
        for (int u = -2; u <= 2; u++) if (b.get(p.at(u, 3, 0)).canOcclude()) p.open(u, 3, 1, Blocks.SPRUCE_FENCE);
        p.open(3, -1, 1, Clutter.barrel(Direction.UP));
        if (b.get(p.at(3, -1, 1)).is(Blocks.BARREL)) b.stock(p.at(3, -1, 1), "tasting_dock");
        Clutter.sign(b, p.at(-3, 1, 1), p.ahead, "gorge.lunch_" + (1 + dice.nextInt(3)));
        lamp(p, -4, 0);
    }

    // ------------------------------------------------------------------------- up on the rim
    /** Chimneys of the net below, in ones and threes. Long before anybody sees the gorge they see its steam. */
    static boolean chimneys(Brush b) {
        double n = Math.abs(Chasm.line(b.level()).get(b.at().getX(), 0, b.at().getZ()));
        if (n < Chasm.RIM + 0.008 || !Chasm.natural(b.get(b.at())) || b.at().getY() < 104 || b.unevenness(3) > 3 || ValveNine.TOWN.covers(b, 5)) return false;
        Plan p = new Plan(b, b.at(), b.side());
        int stacks = b.chance(0.4) ? 3 : 1;
        for (int k = 0; k < stacks; k++) {
            int u = k * 4 - (stacks - 1) * 2, high = b.in(3, 6);
            for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++) {
                b.footing(p.at(u + x, z, 0), 5, PipeWorks::copper);
                for (int y = 0; y <= high; y++) p.put(u + x, z, y, y == high ? SweetBlocks.STEAM_EXHAUST_VENT.get().defaultBlockState() : y == high - 1 || y < 2 ? copper() : Blocks.CUT_COPPER.waxed().unaffected().defaultBlockState());
            }
            if (k == 0) p.put(u, 2, 2, valve(p.ahead));
        }
        // a pipe that comes up to look at the sky and goes down again
        PipeContents what = b.any(PipeContents.CARAMEL, PipeContents.CHOCOLATE, PipeContents.BERRY_SYRUP);
        int far = b.in(5, 9);
        for (int v = -1; v >= -far; v--) {
            BlockPos q = p.at(0, v, 0);
            int g = b.ground(q.getX(), q.getZ(), Settlement.NONE);
            if (g == Settlement.NONE || Math.abs(g - q.getY()) > 2) break;
            p.put(0, v, 1, v == -1 || v == -far || v % 5 == 0 ? copper() : pipe(what, p.ahead));
            if (v == -far) p.put(0, v, 0, copper());
            for (int y = 0; y > -3 && b.isOpen(p.at(0, v, y)); y--) p.put(0, v, y, SweetBlocks.TRESTLE_SPRUCE_BEAM);
        }
        Clutter.sign(b, p.at(3, 3, 1), p.ahead, "gorge.vent_" + b.in(1, 4));
        for (int u = -4; u <= 5; u += 3) if (b.chance(0.7) && b.isOpen(p.at(u, 4, 1)) && b.get(p.at(u, 4, 0)).canOcclude()) p.open(u, 4, 1, Blocks.SPRUCE_FENCE);
        Clutter.goods(b, p.at(-3, 3, 1), b.in(0, 3));
        return true;
    }

    /** Firs on the rim, and some on the ledge where no train runs. */
    static boolean pine(Brush b) {
        double n = Chasm.line(b.level()).get(b.at().getX(), 0, b.at().getZ());
        if (n > 0 && n < Chasm.CLIFF + 0.006 || Math.abs(n) < Chasm.BRINK + 0.004 || !Chasm.natural(b.get(b.at())) || ValveNine.TOWN.covers(b, 3)) return false;
        if (Math.abs(n) < Chasm.RIM && b.chance(0.35)) return false;
        return Firs.dark(b);
    }

    /** Ice under every overhang of the cliffs, and long teeth of it in the mouths of the caves. */
    static boolean ice(Brush b) {
        Chasm c = new Chasm(b);
        if (!c.within(Chasm.RIM)) return false;
        for (int k = 0; k < 90; k++) {
            BlockPos p = new BlockPos(c.x0 + b.in(0, 15), b.in(66, 116), c.z0 + b.in(0, 15));
            if (Math.abs(c.n(p)) > Chasm.RIM || !b.get(p).isAir()) continue;
            int up = 0;
            while (up < 9 && b.get(p.above(up + 1)).isAir()) up++;
            BlockPos under = p.above(up);
            if (!Chasm.natural(b.get(under.above())) || !FeatureUtil.isOpen(b.get(under.below(3)))) continue;
            b.icicle(under, b.in(1, 3));
            for (Direction d : Direction.Plane.HORIZONTAL) if (b.chance(0.5) && b.get(under.relative(d)).isAir() && Chasm.natural(b.get(under.relative(d).above()))) b.icicle(under.relative(d), b.in(1, 2));
        }
        return true;
    }
}
