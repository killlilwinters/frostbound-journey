package dev.frostbound.tale.world;

import dev.frostbound.Frostbound;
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
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.block.state.properties.RedstoneSide;
import net.minecraft.world.level.levelgen.synth.Noise;

/**
 * The railway of the pass. It comes out of one mountain, crosses the valley on a braced trestle at the height of the two shelves, and goes into the other. On every plan u counts along the valley
 * and v across it, and the track is u = 0. At every other crossing there is a station ({@link Halfway}), at the rest a hut for the line-keeper.
 */
final class Trestle {
    /** The height of the shelves, and with them of the deck. */
    static final int SHELF = 96;
    static final double EDGE = 0.1, CLIFF = 0.1515;
    /** How far the tunnels go into the mountain. */
    static final int TUNNEL = 14;
    private static final int CELL = 288, SPOTS = 13, MIDDLE = SPOTS / 2;
    private static final int NEAR_CLIFF = 0, NEAR_EDGE = SPOTS, FAR_EDGE = 2 * SPOTS, FAR_CLIFF = 3 * SPOTS, STATION = 4 * SPOTS;

    private Trestle() {}

    // ------------------------------------------------------------------------- where it stands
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
        if (Math.abs(Math.floorMod(hx, CELL) - CELL / 2) > 96 || Math.abs(Math.floorMod(hz, CELL) - CELL / 2) > 96 || Math.abs(line.get(hx, 0, hz)) > 0.006) return null;
        if (!land.is(hx, hz, FrostboundBiomes.TOY_TRAIN_ALPINE_PASS)) return null;
        double steep = Math.hypot(gx, gz), most = Math.max(Math.abs(gx), Math.abs(gz));
        if (steep < 0.0018 || most / steep < (land.last() ? 0.72 : 0.90)) return null;
        Direction front = Math.abs(gx) > Math.abs(gz) ? gx > 0 ? Direction.EAST : Direction.WEST : gz > 0 ? Direction.SOUTH : Direction.NORTH;
        Settlement.Site s = new Settlement.Site(new BlockPos(hx, SHELF, hz), front, new int[4 * SPOTS + 1], seed);
        for (int k = 0; k < SPOTS; k++) {
            int u = (k - MIDDLE) * 8;
            s.lie()[NEAR_CLIFF + k] = -reach(line, s, u, -1, CLIFF);
            s.lie()[NEAR_EDGE + k] = -reach(line, s, u, -1, EDGE);
            s.lie()[FAR_EDGE + k] = reach(line, s, u, 1, EDGE);
            s.lie()[FAR_CLIFF + k] = reach(line, s, u, 1, CLIFF);
        }
        for (int side = -1; side <= 1; side += 2) {
            int cliff = Math.abs(cliff(s, side, 0)), edge = Math.abs(edge(s, side, 0));
            if (cliff > 71 || edge < 16 || cliff - edge < 6) return null;
            BlockPos shelf = s.at(0, side * (cliff + edge) / 2, 0), rock = s.at(0, side * (cliff + 9), 0), deep = s.at(0, side * (cliff + TUNNEL + 4), 0);
            if (!land.is(shelf.getX(), shelf.getZ(), FrostboundBiomes.TOY_TRAIN_ALPINE_PASS) || !land.is(deep.getX(), deep.getZ(), FrostboundBiomes.TOY_TRAIN_ALPINE_PASS)) return null;
            if (Math.abs(land.height(shelf.getX(), shelf.getZ()) - SHELF) > 4) return null;
            if (!land.roughly(rock.getX(), SHELF + 11, rock.getZ()) || !land.roughly(deep.getX(), SHELF + 13, deep.getZ())) return null;
        }
        if (land.height(hx, hz) > SHELF - 16) return null;
        s.lie()[STATION] = (Math.floorDiv(hx, CELL) + Math.floorDiv(hz, CELL) & 1) == 0 && room(land, s) ? 1 : 0;
        return s;
    }

    /** Whether the shelves are wide and level enough on both sides of the track for a station and all that belongs to it. */
    private static boolean room(Settlement.Land land, Settlement.Site s) {
        for (int side = -1; side <= 1; side += 2) for (int u : new int[] {-19, -13, -6, 5, 12, 19}) {
            int a = Math.abs(edge(s, side, u)), c = Math.abs(cliff(s, side, u));
            if (c - a < (Math.abs(u) == 13 || u == 12 ? 8 : 7) || c > 80) return false;
            BlockPos q = s.at(u, side * (a + c) / 2, 0);
            if (Math.abs(land.height(q.getX(), q.getZ()) - SHELF) > 5 || !land.is(q.getX(), q.getZ(), FrostboundBiomes.TOY_TRAIN_ALPINE_PASS)) return false;
        }
        return true;
    }

    private static int reach(Noise line, Settlement.Site s, int u, int way, double to) {
        for (int v = 1; v < 90; v++) {
            BlockPos q = s.at(u, v * way, 0);
            if (way * line.get(q.getX(), 0, q.getZ()) >= to) return v;
        }
        return 90;
    }

    private static int at(Settlement.Site s, int row, int u) {
        return s.lie()[row + Math.clamp(MIDDLE + Math.round(u / 8F), 0, SPOTS - 1)];
    }

    /** Where the mountain begins behind the shelf on this side, and where the shelf ends above the valley. */
    static int cliff(Settlement.Site s, int side, int u) {
        return at(s, side > 0 ? FAR_CLIFF : NEAR_CLIFF, u);
    }

    static int edge(Settlement.Site s, int side, int u) {
        return at(s, side > 0 ? FAR_EDGE : NEAR_EDGE, u);
    }

    static boolean station(Settlement.Site s) {
        return s.lie()[STATION] == 1;
    }

    private static Town.Lot[] plan(Settlement.Site s) {
        List<Town.Lot> lots = new ArrayList<>();
        int from = Math.floorDiv(cliff(s, -1, 0) - TUNNEL - 2, 8), to = Math.floorDiv(cliff(s, 1, 0) + TUNNEL + 2, 8) + 1;
        for (int k = from; k <= to; k++) lots.add(new Town.Lot(0, k * 8, 7, Trestle::stretch, true));
        if (station(s)) Halfway.plan(lots, s);
        else Halfway.keeper(lots, s);
        return lots.toArray(Town.Lot[]::new);
    }

    static final Town TOWN = new Town(new Settlement.Kind(FrostboundBiomes.TOY_TRAIN_ALPINE_PASS, CELL, 88, 260, 1.0, 9104, Trestle::fit), 40,
        b -> Blocks.GRAVEL.defaultBlockState(), () -> Blocks.SPRUCE_FENCE, () -> Blocks.LANTERN, Trestle::plan);

    // ------------------------------------------------------------------------- the line
    static final Supplier<Block> BEAM = () -> SweetBlocks.TRESTLE_SPRUCE_BEAM.get(), PLANKS = () -> Blocks.SPRUCE_PLANKS, STAIRS = () -> Blocks.SPRUCE_STAIRS, SLAB = () -> Blocks.SPRUCE_SLAB,
        RAILING = () -> SweetBlocks.GARLAND_RAILING.get(), FENCE_GATE = () -> Blocks.SPRUCE_FENCE_GATE, LANTERN = () -> Blocks.LANTERN;

    static BlockState masonry(Brush b) {
        return (b.chance(0.78) ? Blocks.STONE_BRICKS : b.chance(0.7) ? Blocks.CRACKED_STONE_BRICKS : Blocks.ANDESITE).defaultBlockState();
    }

    private static BlockState along(Plan p) {
        return Brush.pillar(BEAM, p.ahead.getAxis());
    }

    private static BlockState across(Plan p) {
        return Brush.pillar(BEAM, p.right.getAxis());
    }

    private static BlockState rail(Plan p) {
        return Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, p.ahead.getAxis() == Direction.Axis.X ? RailShape.EAST_WEST : RailShape.NORTH_SOUTH);
    }

    /** Eight blocks of the line, whatever they lead through. */
    private static void stretch(Plan p, Brush b, Settlement.Site s) {
        int from = s.v(p.o.getX(), p.o.getZ());
        boolean open = false;
        for (int v = -4; v <= 3; v++) {
            int far = from + v, side = far < 0 ? -1 : 1, deep = Math.abs(far) - Math.abs(cliff(s, side, 0));
            if (deep > TUNNEL + 1) continue;
            if (deep > 0) tunnel(p, b, v, deep);
            else if (!deck(p, b, v, far, station(s) && far >= -3 && far <= 3)) bed(p, b, v);
            else open |= v == 0;
        }
        for (int v = -4; v <= 3; v++) {
            int far = from + v, side = far < 0 ? -1 : 1;
            if (Math.abs(far) == Math.abs(cliff(s, side, 0))) portal(p, b, v, side);
        }
        int side = from < 0 ? -1 : 1;
        if (open) {
            int foot = bent(p, b, Math.floorMod(from, 16) == 8, from == 0);
            if (from == -8 && !station(s) && (s.heart().getX() & 1) == 0 && foot < -8) plot(p, b, foot);
        }
        if (Math.abs(from) < Math.abs(cliff(s, side, 0)) + 8) braces(p, b, s, from);
    }

    /** One row of the deck, if there is nothing under it. The stretch where No. 7 went over has no railing any more. */
    private static boolean deck(Plan p, Brush b, int v, int far, boolean broken) {
        BlockPos q = p.at(0, v, 0);
        int g = b.ground(q.getX(), q.getZ(), Settlement.NONE);
        if (g == Settlement.NONE || g >= q.getY() - 1) return false;
        for (int u = -4; u <= 4; u++) for (int y = 1; y <= 7; y++) {
            BlockState s = p.get(u, v, y);
            if (!s.isAir() && (Chasm.natural(s) || Chasm.soft(s))) p.clear(u, v, y);
        }
        for (int u = -3; u <= 3; u++) {
            boolean edge = Math.abs(u) == 3;
            if (broken && u == 3) continue;
            p.put(u, v, 0, edge ? along(p) : PLANKS.get().defaultBlockState());
            if (u % 2 != 0) p.put(u, v, -1, along(p));
            if (!edge && u != 0 && b.chance(0.72)) b.snow(p.at(u, v, 0));
        }
        p.put(0, v, 1, rail(p));
        boolean post = Math.floorMod(far, 8) == 0;
        for (int side = -1; side <= 1; side += 2) {
            if (broken && side > 0) {                                                                      // a rope in place of the railing, one block in
                if (Math.abs(far) == 3) p.put(2, v, 1, Blocks.SPRUCE_FENCE);
                else p.put(2, v, 1, Brush.pillar(() -> Blocks.IRON_CHAIN, p.ahead.getAxis()));
                continue;
            }
            p.put(side * 3, v, 1, post ? Brush.pillar(BEAM, Direction.Axis.Y) : RAILING.get().defaultBlockState());
            if (post) p.put(side * 3, v, 2, LANTERN);
            p.open(side * 4, v, 0, CocoaValley.garland(side > 0 ? p.right : p.right.getOpposite()));
        }
        return true;
    }

    /** The trackbed on solid ground. What stands in the way is cut, what is missing filled. */
    private static void bed(Plan p, Brush b, int v) {
        for (int u = -4; u <= 4; u++) {
            for (int y = 1; y <= 8; y++) {
                BlockState s = p.get(u, v, y);
                if (!s.isAir() && (Chasm.natural(s) || Chasm.soft(s))) p.clear(u, v, y);
            }
            boolean ballast = Math.abs(u) <= 2;
            BlockState top = ballast ? (b.chance(0.75) ? Blocks.GRAVEL : Blocks.COARSE_DIRT).defaultBlockState() : Blocks.SNOW_BLOCK.defaultBlockState();
            for (int y = -1; y >= -9 && !Chasm.natural(p.get(u, v, y)); y--) p.put(u, v, y, y > -3 ? Blocks.DIRT : Blocks.STONE);
            p.put(u, v, 0, top);
            if (ballast && u != 0 && b.chance(0.35)) b.snow(p.at(u, v, 0));
        }
        for (int side = -1; side <= 1; side += 2) for (int u = 5; u <= 8; u++) {                           // and the banks on either side cut back
            boolean cut = false;
            for (int y = 8; y > (u - 4) / 2; y--) {
                BlockState s = p.get(side * u, v, y);
                if (s.isAir() || !Chasm.natural(s) && !Chasm.soft(s)) continue;
                p.clear(side * u, v, y);
                cut = true;
            }
            if (cut) b.snow(p.at(side * u, v, (u - 4) / 2));
        }
        p.put(0, v, 1, rail(p));
    }

    /** A bent: two legs under a cap, raking posts outside them, sills every eight blocks with a cross between, all of it on stone. Every other one carries an arch with lanterns over the track. Returns the height of the ground at the right foot. */
    private static int bent(Plan p, Brush b, boolean arch, boolean ways) {
        for (int u = -6; u <= 6; u++) p.put(u, 0, -2, across(p));
        int[] foot = new int[2];
        for (int side = -1; side <= 1; side += 2) {
            foot[side > 0 ? 1 : 0] = leg(p, b, side * 4, 0, -3);
            int u = side * 6;                                                                              // the raker steps out by one every five blocks
            for (int top = -3; top > -48; top -= 5) {
                int down = 0;
                while (down < 5 && !Chasm.natural(p.get(u, 0, top - down))) p.put(u, 0, top - down++, Brush.pillar(BEAM, Direction.Axis.Y));
                if (down < 5) {
                    p.put(u, 0, top - down, Blocks.STONE_BRICKS);
                    break;
                }
                p.put(u, 0, top - 4, across(p));
                u += side;
                p.put(u, 0, top - 4, across(p));
            }
        }
        for (int s = 0; s < 5; s++) {
            int y = -10 - 8 * s;
            if (y < Math.min(foot[0], foot[1]) - 6) break;
            for (int k = 0; k < 7; k++) {
                p.open(k - 3, 0, y + 7 - k, Brush.stairs(STAIRS, p.right.getOpposite(), false));
                if (k != 3) p.open(3 - k, 0, y + 7 - k, Brush.stairs(STAIRS, p.right, false));
            }
            for (int u = -5 - 8 * (s + 1) / 5; u <= 5 + 8 * (s + 1) / 5; u++) if (Math.abs(u) != 4) p.open(u, 0, y, across(p));
        }
        if (ways) {                                                                                        // a ladder from the bottom of the valley, up the leg and through a gap in the railing
            for (int y = -1; y <= 0; y++) p.put(-4, 0, y, Brush.pillar(BEAM, Direction.Axis.Y));
            for (int y = 0; y > foot[0] && y > -46; y--) p.put(-4, 1, y, Plan.ladder(p.ahead));
            p.put(-3, 1, 1, FENCE_GATE.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.right));
        }
        if (!arch) return foot[1];
        for (int side = -1; side <= 1; side += 2) {
            p.put(side * 3, 0, 1, Brush.pillar(BEAM, Direction.Axis.Y));
            for (int y = 2; y <= 5; y++) p.put(side * 3, 0, y, Blocks.SPRUCE_FENCE);
        }
        for (int u = -4; u <= 4; u++) {
            p.put(u, 0, 6, across(p));
            b.snow(p.at(u, 0, 6));
            if (Math.abs(u) > 3) continue;
            p.open(u, 1, 6, CocoaValley.garland(p.ahead));
            p.open(u, -1, 6, CocoaValley.garland(p.ahead.getOpposite()));
        }
        for (int side = -1; side <= 1; side += 2) b.hang(p.at(side * 2, 0, 5), b.in(0, 1), LANTERN);
        return foot[1];
    }

    /** Somebody has a plan with this bridge: powder at the foot of a leg, a lever at what they take for a safe distance, and between the two not quite enough redstone. */
    private static void plot(Plan p, Brush b, int foot) {
        Plan q = new Plan(b, p.at(9, 3, foot), p.ahead);
        PipeWorks.level(q, -4, -1, 5, 2, 3);
        for (int[] c : new int[][] {{-4, -1, 1}, {-4, 0, 1}, {-3, -1, 1}, {-4, -1, 2}}) q.put(c[0], c[1], c[2], Blocks.TNT);
        for (int u : new int[] {-3, -2, -1, 2, 3}) {
            BlockState dust = Blocks.REDSTONE_WIRE.defaultBlockState();
            for (Direction d : new Direction[] {p.right, p.right.getOpposite()}) dust = dust.setValue(RedstoneWireBlock.PROPERTY_BY_DIRECTION.get(d), RedstoneSide.SIDE);
            q.put(u, 0, 1, dust);
        }
        q.put(4, 0, 1, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR).setValue(LeverBlock.FACING, p.right));
        q.open(5, 1, 1, Clutter.crate());
        q.open(5, -1, 1, CocoaValley.mugs(b, false));
        Clutter.sign(b, q.at(3, 1, 1), p.ahead, "pass.plan_" + b.in(1, 2));
        Halfway.powder(b, q.at(-2, 2, 1), 0, b.in(0, 359));
        q.finish();
    }

    /** Down to the ground, onto a foot of stone. Returns the height of the ground. */
    private static int leg(Plan p, Brush b, int u, int v, int from) {
        int y = from;
        while (y > -48 && !Chasm.natural(p.get(u, v, y))) p.put(u, v, y--, Brush.pillar(BEAM, Direction.Axis.Y));
        for (int du = -1; du <= 1; du++) for (int dv = -1; dv <= 1; dv++) {
            p.put(u + du, v + dv, y, masonry(b));
            if (du * dv == 0 && b.isOpen(p.at(u + du, v + dv, y + 1))) p.put(u + du, v + dv, y + 1, masonry(b));
        }
        return y;
    }

    /** Between this bent and the next: a sill along either side every eight blocks, and a cross in every field. */
    private static void braces(Plan p, Brush b, Settlement.Site s, int from) {
        for (int side = -4; side <= 4; side += 8) for (int k = 0; k < 5; k++) {
            int y = -10 - 8 * k;
            if (Chasm.natural(p.get(side, 4, y + 8))) break;
            if (!p.get(side, 0, y + 7).is(BEAM.get()) && !p.get(side, 8, y + 7).is(BEAM.get()) && !bentAt(p, from, s, side, y + 7)) break;
            for (int v = 1; v <= 7; v++) {
                p.open(side, v, y + 8 - v, Brush.stairs(STAIRS, p.ahead.getOpposite(), false));
                if (v != 4) p.open(side, 8 - v, y + 8 - v, Brush.stairs(STAIRS, p.ahead, false));
                p.open(side, v, y, along(p));
            }
        }
    }

    /** The next bent may belong to a chunk that has not been built yet: whether there will be a leg follows from the ground. */
    private static boolean bentAt(Plan p, int from, Settlement.Site s, int u, int y) {
        for (int v = 0; v <= 8; v += 8) {
            BlockPos q = p.at(0, v, 0), leg = p.at(u, v, 0);
            int far = from + v, g = p.b.ground(q.getX(), q.getZ(), Settlement.NONE), under = p.b.ground(leg.getX(), leg.getZ(), Settlement.NONE);
            if (Math.abs(far) <= Math.abs(cliff(s, far < 0 ? -1 : 1, 0)) && g != Settlement.NONE && g < q.getY() - 1 && under != Settlement.NONE && under < q.getY() + y) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------------- into the mountain
    /** Whether (u, y) lies in the open part of the tunnel: seven wide, six high, round at the top, and in the first five blocks a hall nine wide and eight high. */
    private static boolean bore(int u, int y, boolean hall) {
        if (hall) return y >= 1 && Math.abs(u) <= (y <= 5 ? 4 : y == 6 ? 3 : y == 7 ? 2 : y == 8 ? 0 : -1);
        return y >= 1 && Math.abs(u) <= (y <= 4 ? 3 : y == 5 ? 2 : y == 6 ? 1 : -1);
    }

    /** What lies right round the opening. */
    private static boolean ring(int u, int y, boolean hall) {
        return bore(u - 1, y, hall) || bore(u + 1, y, hall) || bore(u, y - 1, hall) || bore(u - 1, y - 1, hall) || bore(u + 1, y - 1, hall);
    }

    private static void tunnel(Plan p, Brush b, int v, int deep) {
        boolean frame = deep % 5 == 3 && deep > 5, end = deep == TUNNEL + 1, hall = deep <= 5;
        for (int u = -6; u <= 6; u++) for (int y = 0; y <= 10; y++) {
            boolean in = bore(u, y, hall), skin = !in && (y == 0 && Math.abs(u) <= 5 || ring(u, y, hall) || deep == 6 && bore(u, y, true));
            if (end) {
                if (in) p.put(u, v, y, SweetBlocks.RAIL_PORTAL);
                else if (skin) p.put(u, v, y, Blocks.DEEPSLATE);
            } else if (in) {
                boolean post = frame && (Math.abs(u) == 3 && y <= 4 || y == 5 && Math.abs(u) == 2);
                p.put(u, v, y, post ? Brush.pillar(BEAM, Direction.Axis.Y) : frame && y == 6 ? across(p) : Brush.AIR);
            } else if (skin) p.put(u, v, y, y == 0 ? (Math.abs(u) <= 2 ? Blocks.GRAVEL.defaultBlockState() : masonry(b)) : deep > 9 && b.chance((deep - 9) * 0.2) ? Blocks.DEEPSLATE.defaultBlockState() : masonry(b));
            else if (deep < 7 && !Chasm.natural(p.get(u, v, y))) p.put(u, v, y, Blocks.STONE);
        }
        if (deep < 7) {                                                                                    // the mountain closes over it
            for (int u = -9; u <= 9; u++) for (int y = 0; y <= 12 - Math.max(0, Math.abs(u) - 4); y++) if (Math.abs(u) > 6 || y > 10) {
                if (p.get(u, v, y).isAir() || Chasm.soft(p.get(u, v, y))) p.put(u, v, y, b.chance(0.6) ? Blocks.STONE : Blocks.ANDESITE);
            }
            for (int u = -9; u <= 9; u++) p.snow(u, v, 14, 6);
        }
        if (end) return;
        p.put(0, v, 1, rail(p));
        if (frame) {
            b.hang(p.at(0, v, 5), 0, LANTERN);
            return;
        }
        if (hall && deep == 3) for (int side = -1; side <= 1; side += 2) b.hang(p.at(side * 2, v, 7), 1, LANTERN);
        for (int t = 0; t < (hall ? 12 : 7); t++) {                                                        // the aurora has got into the rock, most of all near the mouth
            int side = b.chance(0.5) ? 1 : -1, y = b.in(1, 5), wall = hall ? 4 : 3;
            if (!b.chance(hall ? 0.6 : 0.22)) continue;
            if (y <= 4) crystal(p, side * wall, v, y, side > 0 ? p.right.getOpposite() : p.right);
            else for (int u = side * b.in(0, wall), top = 8; top > 3; top--) if (p.get(u, v, top).isAir()) {
                crystal(p, u, v, top, Direction.DOWN);
                break;
            }
            if (hall && b.chance(0.3)) crystal(p, side * wall, v, 1, Direction.UP);
        }
    }

    static void crystal(Plan p, int u, int v, int y, Direction out) {
        BlockPos q = p.at(u, v, y);
        if (!p.b.get(q).isAir() || !p.b.get(q.relative(out.getOpposite())).canOcclude()) return;
        BlockState[] hues = SweetBlocks.AURORA_TUNNEL_CRYSTAL.get().getStateDefinition().getPossibleStates().stream().filter(s -> s.getValue(net.minecraft.world.level.block.DirectionalBlock.FACING) == out).toArray(BlockState[]::new);
        p.set(q, hues[p.b.random().nextInt(hues.length)]);
    }

    /** The mouth: brick pillars with lanterns, an arch of worked stone, a gable in steps with snow on every one, and long ice under the arch. {@code side}: 1 where the mountain lies ahead. */
    private static void portal(Plan p, Brush b, int v, int side) {
        Direction out = side > 0 ? p.ahead.getOpposite() : p.ahead;
        for (int u = -8; u <= 8; u++) {
            int w = Math.abs(u), top = w <= 1 ? 13 : w <= 3 ? 12 : w <= 5 ? 11 : 9;
            boolean pillar = w == 6 || w == 7;
            for (int thick = 0; thick <= (pillar ? 2 : w == 8 ? 0 : 1); thick++) {
                int at = v - side * thick;
                b.footing(p.at(u, at, -1), 6, () -> Blocks.STONE_BRICKS.defaultBlockState());
                for (int y = 0; y <= top; y++) {
                    if (bore(u, y, true)) {
                        p.clear(u, at, y);
                        continue;
                    }
                    boolean arch = ring(u, y, true) || w <= 2 && y == 10;
                    if (y == 0 && w <= 2) p.put(u, at, y, Blocks.GRAVEL);
                    else p.put(u, at, y, pillar && y == top ? across(p) : arch || y <= 1 || w == 8 ? masonry(b) : b.chance(0.08) && !pillar ? masonry(b) : Blocks.BRICKS.defaultBlockState());
                }
                if (p.get(u, at, top + 1).isAir()) p.put(u, at, top + 1, Plan.drift(b.in(1, 3)));
            }
        }
        for (int thick = 0; thick <= 1; thick++) p.put(0, v - side * thick, 1, rail(p));
        int face = v - side * 2;
        for (int u = -4; u <= 4; u++) {                                                                    // ice under the arch, longest at its shoulders
            int w = Math.abs(u), y = w == 0 ? 8 : w <= 2 ? 7 : w == 3 ? 6 : 5;
            if (b.chance(0.85)) b.icicle(p.at(u, v - side, y), w >= 3 ? b.in(1, 2) : b.in(1, 3));
            if (b.chance(0.6)) b.icicle(p.at(u, v, y), b.in(1, 2));
        }
        for (int hand = -1; hand <= 1; hand += 2) {
            int a = v - side * 3;
            p.put(hand * 6, a, 9, along(p));
            b.hang(p.at(hand * 6, a, 8), 3, LANTERN);
            for (int k = 0; k < 6; k++) {                                                                  // crystals at the foot of the pillars, where the light comes out of the ground
                BlockPos q = p.at(hand * b.in(4, 8), v - side * b.in(2, 4), 1);
                int g = b.ground(q.getX(), q.getZ(), Settlement.NONE);
                if (g != Settlement.NONE && Math.abs(g - p.o.getY()) < 3 && b.isOpen(q.atY(g + 1)) && b.get(q.atY(g)).canOcclude()) crystal(new Plan(b, q.atY(g), p.ahead), 0, 0, 1, Direction.UP);
            }
            for (int k = 0; k < 7; k++) crystal(p, hand * 4, v - side * b.in(0, 1), b.in(1, 5), hand > 0 ? p.right.getOpposite() : p.right);
        }
        // the signal, on the right-hand side of whoever drives in
        int u = side * 5, a = v - side * 5;
        BlockPos q = p.at(u, a, 0);
        int g = b.ground(q.getX(), q.getZ(), Settlement.NONE);
        if (g != Settlement.NONE && Math.abs(g - p.o.getY()) < 4) {
            Plan here = new Plan(b, q.atY(g), p.ahead);
            here.put(0, 0, 0, Blocks.STONE_BRICKS);
            for (int y = 1; y <= 4; y++) here.put(0, 0, y, SweetBlocks.STRIPED_RAIL_SIGNAL.get().defaultBlockState().setValue(dev.frostbound.sweet.RailSignalBlock.LAMP, y == 4));
        }
        Clutter.plaque(b, p.at(-side * 7, face - side, 3), out, "pass.tunnel_" + (side > 0 ? "far" : "near"));
    }
}
