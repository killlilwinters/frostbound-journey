package dev.frostbound.tale.world;

import dev.frostbound.registry.ModBlocks;
import dev.frostbound.sweet.SweetBlocks;
import dev.frostbound.worldgen.FrostboundBiomes;
import dev.frostbound.worldgen.feature.FeatureUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;

/** The Toy-Train Pass between its bridges: a path along each shelf with red and white snow poles, a frozen brook at the bottom, rubble under the cliffs, dark spruces, and what the trains have lost. */
final class Pass {
    /** In the middle of the shelf runs the path. */
    private static final double PATH = 0.125;

    private Pass() {}

    private static boolean land(Brush b, int x, int z) {
        return b.level().getBiome(new BlockPos(x, Trestle.SHELF, z)).is(FrostboundBiomes.TOY_TRAIN_ALPINE_PASS);
    }

    static boolean built(Brush b, int margin) {
        return Trestle.TOWN.built(b, margin);
    }

    // ------------------------------------------------------------------------- trees
    /** Tall spruces in tiers, close together on the slopes, none on the path and none in the brook. */
    static boolean pine(Brush b) {
        double n = Math.abs(Chasm.line(b.level()).get(b.at().getX(), 0, b.at().getZ()));
        if (n < 0.012 || Math.abs(n - PATH) < 0.015 || !Chasm.natural(b.get(b.at())) || built(b, 3)) return false;
        if (n < 0.1) {                                                                                     // nothing stands in front of a bridge
            Settlement.Site s = Settlement.near(b.level(), Trestle.TOWN.kind, b.at().getX(), b.at().getZ(), 40);
            if (s != null && Math.abs(s.u(b.at().getX(), b.at().getZ())) < 20 + b.in(0, 8)) return false;
        }
        BlockPos foot = b.at();
        int h = b.in(8, 13) + (n < 0.09 ? b.in(0, 5) : 0);
        for (int y = 1; y <= h; y++) if (!b.isOpen(foot.above(y))) return false;
        for (BlockPos p : BlockPos.betweenClosed(foot.offset(-1, 3, -1), foot.offset(1, 4, 1))) if (!b.isOpen(p)) return false;
        b.force(foot, Blocks.DIRT.defaultBlockState());
        Firs.tiers(b, foot, h, h > 14 ? 4 : 3, b.in(2, 3), Firs.SPRUCE);
        for (int y = 1; y < h; y++) b.force(foot.above(y), Brush.pillar(() -> Blocks.SPRUCE_LOG, Direction.Axis.Y));
        Firs.settle(b, foot, 6, h);
        return true;
    }

    // ------------------------------------------------------------------------- the path
    /** Gravel and trodden earth along the shelf, laid chunk by chunk along the same line, with a snow pole every few steps and a lantern on every third. */
    static boolean path(Brush b) {
        Chasm c = new Chasm(b);
        if (!c.within(0.15)) return false;
        for (int x = c.x0; x < c.x0 + 16; x++) for (int z = c.z0; z < c.z0 + 16; z++) {
            double off = Math.abs(c.n(x, z)) - PATH, steep = Math.max(0.0012, Math.hypot(c.gx(x, z), c.gz(x, z)));
            double blocks = off / steep;                                                                    // how many blocks from the middle of the path
            if (Math.abs(blocks) > 2.6 || !land(b, x, z)) continue;
            BlockPos at = new BlockPos(x, Trestle.SHELF, z);
            if (built(b.moved(at), 1)) continue;
            int y = b.ground(x, z, Settlement.NONE);
            if (y == Settlement.NONE || Math.abs(y - Trestle.SHELF) > 7 || !Chasm.natural(b.get(at.atY(y)))) continue;
            if (Math.abs(blocks) < 1.2) {
                boolean trodden = b.chance(Math.abs(blocks) < 0.7 ? 0.86 : 0.4);                               // the snow does not lie where people walk, and lies on the gravel beside it
                b.force(at.atY(y), (trodden ? Blocks.DIRT_PATH : b.chance(0.6) ? Blocks.GRAVEL : Blocks.COARSE_DIRT).defaultBlockState());
                if (trodden && b.get(at.atY(y + 1)).is(Blocks.SNOW)) b.force(at.atY(y + 1), Brush.AIR);
            } else if (blocks > 1.5 && blocks < 2.5 && Math.floorMod(c.mile(x, z), 11) == 3 && b.isOpen(at.atY(y + 1)) && b.isOpen(at.atY(y + 3))) {
                for (int k = 1; k <= 2; k++) b.force(at.atY(y + k), SweetBlocks.CANDY_CANE_FENCE.get().defaultBlockState());
                if (Math.floorMod(c.mile(x, z), 33) == 3) b.force(at.atY(y + 3), Blocks.LANTERN.defaultBlockState());
                else b.force(at.atY(y + 3), SweetBlocks.CANDY_CANE_FENCE.get().defaultBlockState());
            }
        }
        b.finish();
        return true;
    }

    // ------------------------------------------------------------------------- the bottom of the valley
    /** The brook, frozen from bank to bank, with stones in it. */
    static boolean brook(Brush b) {
        Chasm c = new Chasm(b);
        if (!c.within(0.012)) return false;
        for (int x = c.x0; x < c.x0 + 16; x++) for (int z = c.z0; z < c.z0 + 16; z++) {
            double steep = Math.max(0.0012, Math.hypot(c.gx(x, z), c.gz(x, z))), blocks = Math.abs(c.n(x, z) + 0.004 * Math.sin(c.mile(x, z) * 0.13)) / steep;
            if (blocks > 3.4 || !land(b, x, z) || Halfway.asleep(b, x, z)) continue;
            int y = b.ground(x, z, Settlement.NONE);
            BlockPos at = new BlockPos(x, y, z);
            if (y == Settlement.NONE || y > 76 || !Chasm.natural(b.get(at))) continue;
            if (blocks < 2.1) {
                b.force(at, b.chance(0.05) ? Blocks.STONE.defaultBlockState() : Blocks.ICE.defaultBlockState());
                b.force(at.below(), Blocks.PACKED_ICE.defaultBlockState());
                if (b.get(at.above()).is(Blocks.SNOW)) b.force(at.above(), Brush.AIR);
            } else if (b.chance(0.6)) b.force(at, (b.chance(0.6) ? Blocks.GRAVEL : Blocks.STONE).defaultBlockState());
        }
        return true;
    }

    /** What the frost has broken off the cliffs: blocks as big as a cart, smaller ones round them, snow in between. */
    static boolean talus(Brush b) {
        double n = Math.abs(Chasm.line(b.level()).get(b.at().getX(), 0, b.at().getZ()));
        if (n > 0.10 || n < 0.014 || built(b, 3) || !Chasm.natural(b.get(b.at()))) return false;
        for (int k = 0; k < b.in(3, 6); k++) {
            int x = b.at().getX() + b.in(-6, 6), z = b.at().getZ() + b.in(-6, 6), y = b.ground(x, z, Settlement.NONE);
            if (y == Settlement.NONE || !Chasm.natural(b.get(new BlockPos(x, y, z)))) continue;
            double rx = 0.7 + 1.6 * b.random().nextDouble(), ry = 0.7 + 1.2 * b.random().nextDouble(), rz = 0.7 + 1.6 * b.random().nextDouble();
            BlockState rock = (b.chance(0.55) ? Blocks.STONE : b.chance(0.5) ? Blocks.ANDESITE : Blocks.COBBLESTONE).defaultBlockState();
            for (int dx = -3; dx <= 3; dx++) for (int dy = -1; dy <= 3; dy++) for (int dz = -3; dz <= 3; dz++) {
                if (dx * dx / (rx * rx) + dy * dy / (ry * ry) + dz * dz / (rz * rz) > 1.15) continue;
                BlockPos q = new BlockPos(x + dx, y + dy, z + dz);
                if (dy > 0 ? b.isOpen(q) : b.isOpen(q)) b.force(q, b.chance(0.9) ? rock : Blocks.COBBLESTONE.defaultBlockState());
            }
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                int top = b.ground(x + dx, z + dz, Settlement.NONE);
                if (top != Settlement.NONE && b.chance(0.8)) b.snow(new BlockPos(x + dx, top, z + dz));
            }
        }
        return true;
    }

    // ------------------------------------------------------------------------- what the trains have lost
    /** A gift cart off the rails, up to the rim in a bank of snow, with the rest of its track and a few crates round it. */
    static boolean derailed(Brush b) {
        double n = Math.abs(Chasm.line(b.level()).get(b.at().getX(), 0, b.at().getZ()));
        if (n > 0.092 || built(b, 4) || !Chasm.natural(b.get(b.at())) || b.unevenness(2) > 3 || b.get(b.at()).is(Blocks.ICE)) return false;
        BlockPos at = b.at();
        double turn = b.turn();
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
            double d = Math.hypot(dx, dz), front = dx * Math.cos(turn) + dz * Math.sin(turn);
            int y = b.ground(at.getX() + dx, at.getZ() + dz, Settlement.NONE);
            if (d < 1 || d > 4 || front < -0.8 || y == Settlement.NONE || Math.abs(y - at.getY()) > 2) continue;
            BlockPos q = new BlockPos(at.getX() + dx, y + 1, at.getZ() + dz);
            if (!b.isOpen(q)) continue;
            if (d < 2.6 && b.chance(0.8)) {
                b.force(q, Blocks.SNOW_BLOCK.defaultBlockState());
                if (b.chance(0.5)) b.open(q.above(), Plan.drift(b.in(2, 5)));
            } else b.force(q, Plan.drift(b.in(2, 6)));
        }
        if (b.chance(0.14)) Halfway.powder(b, at.above(), 0, (float) (turn * 57.3) + 90);
        else Halfway.cart(b, at.above(), 0, (float) (turn * 57.3) + 90, "derailed_cart");
        for (int k = 0; k < 9; k++) {
            BlockPos q = at.offset(b.in(-5, 5), 0, b.in(-5, 5));
            int y = b.ground(q.getX(), q.getZ(), Settlement.NONE);
            if (y == Settlement.NONE || Math.abs(y - at.getY()) > 3 || q.closerThan(at, 1.5) || !b.isOpen(q.atY(y + 1)) || !b.get(q.atY(y)).canOcclude()) continue;
            b.force(q.atY(y + 1), switch (b.in(0, 7)) {
                case 0 -> Clutter.crate();
                case 1 -> b.any(ModBlocks.RED_GIFT_BLOCK, ModBlocks.GREEN_GIFT_BLOCK, ModBlocks.GOLD_GIFT_BLOCK).get().defaultBlockState();
                case 2 -> Brush.pillar(Trestle.BEAM, b.side().getAxis());
                default -> Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, b.any(RailShape.EAST_WEST, RailShape.NORTH_SOUTH, RailShape.NORTH_EAST, RailShape.SOUTH_WEST));
            });
        }
        b.finish();
        return true;
    }

    // ------------------------------------------------------------------------- along the path
    /** Where the shelf is free, now and then: a gallery against avalanches, a sledge with post, a stop for a rest, a milestone. */
    static boolean places(Brush b) {
        Chasm c = new Chasm(b);
        if (!c.within(0.15)) return false;
        int cx = Math.floorDiv(c.x0, 48), cz = Math.floorDiv(c.z0, 48);
        RandomSource dice = Chasm.dice(b.level().getSeed(), cx, cz, 5301);                                // one place at most in every square of three chunks, on either shelf
        for (int side = -1; side <= 1; side += 2) {
            BlockPos at = c.slide(cx * 48 + 8 + dice.nextInt(32), cz * 48 + 8 + dice.nextInt(32), side * PATH);
            int kind = dice.nextInt(7);
            if (at == null || !c.own(at.getX(), at.getZ()) || !land(b, at.getX(), at.getZ())) continue;
            int y = b.ground(at.getX(), at.getZ(), Settlement.NONE);
            if (y == Settlement.NONE || Math.abs(y - Trestle.SHELF) > 5 || !Chasm.natural(b.get(at.atY(y)))) continue;
            Brush here = b.moved(at.atY(y));
            if (built(here, 8)) continue;
            Plan p = new Plan(here, here.at(), c.down(at.getX(), at.getZ()));
            switch (kind) {
                case 0, 1 -> gallery(p);
                case 2 -> post(p);
                case 3, 4 -> rest(p);
                case 5 -> shrine(p);
                default -> stone(p);
            }
            p.finish();
        }
        return true;
    }

    /** A roof of heavy timber over the path, leaning against the mountain. The snow slides over it and down into the valley. */
    private static void gallery(Plan p) {
        Brush b = p.b;
        for (int u = -7; u <= 7; u++) {
            boolean post = Math.floorMod(u, 4) == 3;
            for (int v = -3; v <= 3; v++) {
                BlockPos q = p.at(u, v, 0);
                int g = b.ground(q.getX(), q.getZ(), Settlement.NONE);
                if (g == Settlement.NONE) return;
                int y = 5 - Math.floorDiv(v + 3, 3);
                if (g - p.o.getY() >= y) continue;                                                         // inside the mountain
                for (int k = 1; k < y; k++) if (Chasm.natural(p.get(u, v, k)) && v > -3 || Chasm.soft(p.get(u, v, k))) p.clear(u, v, k);
                p.put(u, v, y, v == 3 ? Brush.stairs(Trestle.STAIRS, p.ahead.getOpposite(), false) : (v + 3) % 3 == 0 ? Brush.stairs(Trestle.STAIRS, p.ahead.getOpposite(), false) : Trestle.PLANKS.get().defaultBlockState());
                b.snow(p.at(u, v, y));
                if (post && v < 3) p.put(u, v, y - 1, Brush.pillar(Trestle.BEAM, p.ahead.getAxis()));
                if (post && v == 2) for (int k = y - 1; k > -8 && (k > 0 || !Chasm.natural(p.get(u, v, k))); k--) p.put(u, v, k, Brush.pillar(Trestle.BEAM, Direction.Axis.Y));
                if (v == 3 && b.chance(0.5)) b.icicle(p.at(u, v, y - 1), b.in(1, 2));
            }
            if (!post && Math.abs(u) < 7) p.open(u, 2, 1, Trestle.RAILING);
        }
        for (int u = -3; u <= 5; u += 4) b.hang(p.at(u - 1, 0, 3), 0, Trestle.LANTERN);
        for (int u = -1; u <= 1; u++) p.open(u, -2, 1, Brush.stairs(Trestle.STAIRS, p.ahead.getOpposite(), false));
        if (b.chance(0.6)) p.open(3, -2, 1, Clutter.crate());
        Clutter.sign(b, p.at(6, -1, 1), p.ahead, "pass.gallery_" + b.in(1, 2));
    }

    /** The post goes on foot when the trains are late. The trains are never late. */
    private static void post(Plan p) {
        Brush b = p.b;
        PipeWorks.level(p, -3, -1, 3, 2, 4);
        for (int u = -1; u <= 1; u++) p.open(u, 1, 1, Plan.slab(Trestle.SLAB, true));
        p.open(-1, 1, 2, PipeWorks.gift(b.random()));
        p.open(0, 1, 2, Clutter.crate());
        p.open(2, 1, 1, Trestle.FENCE_GATE.get().defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, p.right));
        p.open(-3, 0, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(-3, 0, 1), "derailed_cart");
        Clutter.sign(b, p.at(3, 0, 1), p.ahead, "pass.post");
        PipeWorks.lamp(p, -3, 2);
    }

    /** A bench under a lamp and a fire that has only just gone out. */
    private static void rest(Plan p) {
        Brush b = p.b;
        PipeWorks.level(p, -3, -2, 3, 2, 4);
        for (int u = -1; u <= 1; u++) p.open(u, -2, 1, Brush.stairs(Trestle.STAIRS, p.ahead.getOpposite(), false));
        p.open(0, 1, 1, Blocks.CAMPFIRE.defaultBlockState().setValue(net.minecraft.world.level.block.CampfireBlock.LIT, b.chance(0.4)));
        p.open(-2, -1, 1, CocoaValley.mugs(b, b.chance(0.3)));
        PipeWorks.lamp(p, 3, -1);
        Clutter.sign(b, p.at(-3, 0, 1), p.ahead, "pass.rest_" + b.in(1, 3));
    }

    /** For whoever built the line: a small bell in a stone arch, and mugs of cocoa that people put down in front of it. */
    private static void shrine(Plan p) {
        Brush b = p.b;
        PipeWorks.level(p, -2, -3, 2, 1, 5);
        for (int u = -2; u <= 2; u++) {
            p.put(u, -2, 0, Trestle.masonry(b));
            for (int y = 1; y <= 3; y++) if (Math.abs(u) == 2) p.put(u, -2, y, Trestle.masonry(b));
            p.put(u, -2, 4, Math.abs(u) == 2 ? Brush.stairs(() -> Blocks.STONE_BRICK_STAIRS, u > 0 ? p.right.getOpposite() : p.right, false) : Blocks.STONE_BRICKS.defaultBlockState());
            if (Math.abs(u) < 2) p.put(u, -3, 1, Trestle.masonry(b));
        }
        p.put(0, -2, 5, Plan.slab(() -> Blocks.STONE_BRICK_SLAB, false));
        for (int u = -1; u <= 1; u++) for (int y = 2; y <= 3; y++) p.put(u, -3, y, Trestle.masonry(b));
        p.put(0, -2, 3, Blocks.BELL.defaultBlockState().setValue(net.minecraft.world.level.block.BellBlock.ATTACHMENT, net.minecraft.world.level.block.state.properties.BellAttachType.CEILING).setValue(net.minecraft.world.level.block.BellBlock.FACING, p.ahead));
        for (int u = -1; u <= 1; u++) if (b.chance(0.7)) p.open(u, -2, 1, u == 0 ? Plan.candles(b.in(2, 4)) : CocoaValley.mugs(b, b.chance(0.5)));
        Clutter.plaque(b, p.at(2, -1, 2), p.ahead, "pass.shrine");
    }

    private static void stone(Plan p) {
        Brush b = p.b;
        p.put(1, -1, 0, Blocks.STONE_BRICKS);
        p.put(1, -1, 1, Blocks.CHISELED_STONE_BRICKS);
        p.put(1, -1, 2, Plan.slab(() -> Blocks.STONE_BRICK_SLAB, false));
        Clutter.plaque(b, p.at(1, 0, 1), p.ahead, "pass.mile_" + b.in(1, 4));
    }

    // ------------------------------------------------------------------------- the ice and the signs
    static boolean ice(Brush b) {
        Chasm c = new Chasm(b);
        if (!c.within(0.175)) return false;
        for (int k = 0; k < 110; k++) {
            BlockPos p = new BlockPos(c.x0 + b.in(0, 15), b.in(68, 118), c.z0 + b.in(0, 15));
            if (Math.abs(c.n(p)) > 0.175 || !b.get(p).isAir()) continue;
            int up = 0;
            while (up < 9 && b.get(p.above(up + 1)).isAir()) up++;
            BlockPos under = p.above(up);
            if (!Chasm.natural(b.get(under.above())) || !FeatureUtil.isOpen(b.get(under.below(3)))) continue;
            b.icicle(under, b.in(1, 4));
            for (Direction d : Direction.Plane.HORIZONTAL) if (b.chance(0.5) && b.get(under.relative(d)).isAir() && Chasm.natural(b.get(under.relative(d).above()))) b.icicle(under.relative(d), b.in(1, 2));
        }
        return true;
    }

    /** The way to the next station, for whoever has got lost between the bridges. */
    static boolean signpost(Brush b) {
        Settlement.Site s = Settlement.near(b.level(), Trestle.TOWN.kind, b.at().getX(), b.at().getZ(), 260);
        double n = Math.abs(Chasm.line(b.level()).get(b.at().getX(), 0, b.at().getZ()));
        if (s == null || built(b, 3) || n < 0.014 || n > 0.15 || !Chasm.natural(b.get(b.at()))) return false;
        int dx = s.heart().getX() - b.at().getX(), dz = s.heart().getZ() - b.at().getZ();
        if (Math.max(Math.abs(dx), Math.abs(dz)) < 40) return false;
        Direction to = Math.abs(dx) > Math.abs(dz) ? dx > 0 ? Direction.EAST : Direction.WEST : dz > 0 ? Direction.SOUTH : Direction.NORTH;
        Clutter.sign(b, b.at().above(), to.getOpposite(), (Trestle.station(s) ? "halt.way_" : "pass.way_") + to.getName());
        return true;
    }
}
