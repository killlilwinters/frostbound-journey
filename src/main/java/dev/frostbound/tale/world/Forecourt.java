package dev.frostbound.tale.world;

import dev.frostbound.keeper.KeeperBlocks;
import dev.frostbound.nether.EverfrostIcicleBlock;
import dev.frostbound.nether.NetherModule;
import dev.frostbound.tale.ArchiveBlocks;
import dev.frostbound.tale.CathedralBlocks;
import dev.frostbound.tale.CathedralBlocks.Glass;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;

/** What stands between the gate and the west door, and the houses of the dead round the church: the fountain, the walk with the broken windows, and the crypts. */
final class Forecourt {
    private static final int NONE = Settlement.NONE;

    private Forecourt() {}

    private static BlockState ice() {
        return Blocks.BLUE_ICE.defaultBlockState();
    }

    // ------------------------------------------------------------------------- the fountain
    /** A round basin with a cup on a pillar in it. The water rose out of it that night on both sides, and has stayed in the air ever since. */
    static void fountain(Plan p, Brush b, Settlement.Site s) {
        for (int u = -9; u <= 9; u++) for (int v = -9; v <= 9; v++) {
            double r = Math.hypot(u, v);
            if (r > 9.3) continue;
            for (int y = 11; y >= 1; y--) p.clear(u, v, y);
            b.footing(p.at(u, v, -1), 8, () -> Ruins.stone(b, 0, 0.6));
            if (r > 5.7) {
                double slick = Math.hypot(u, v * (v > 0 ? 0.72 : 1.25)) + 1.6 * Math.sin(Math.atan2(u, v) * 5 + 1);                    // it has run over the brim, most of it with the wind
                p.put(u, v, 0, slick < 7.2 ? ice() : b.chance(0.66) ? ArchiveBlocks.SNOW_DUSTED_FLAGSTONE.get().defaultBlockState() : b.chance(0.5) ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState() : Blocks.MOSSY_COBBLESTONE.defaultBlockState());
                continue;
            }
            p.put(u, v, 0, Ruins.stone(b, 2, 0.3));
            if (r > 4.5) {                                                                                                          // the brim
                boolean pier = Math.abs(Math.abs(u) - Math.abs(v)) >= 4 || Math.abs(u) == Math.abs(v);
                p.put(u, v, 1, pier ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Ruins.stone(b, 2, 0.35));
                p.put(u, v, 2, pier ? Blocks.STONE_BRICKS.defaultBlockState() : Plan.slab(b.chance(0.4) ? Blocks.MOSSY_STONE_BRICK_SLAB : Blocks.STONE_BRICK_SLAB, false));
            } else p.put(u, v, 1, ice());
        }
        // the pillar with its cup, and what stood up out of it
        for (int y = 1; y <= 5; y++) p.put(0, 0, y, y == 1 || y == 5 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Brush.pillar(CathedralBlocks.CARVED_GOTHIC_PILLAR, Direction.Axis.Y));
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos q = p.at(0, 0, 0).relative(d);
            b.force(q.above(2), Brush.stairs(() -> Blocks.STONE_BRICK_STAIRS, d.getOpposite(), false));
            b.force(q.above(5), Brush.stairs(() -> Blocks.STONE_BRICK_STAIRS, d.getOpposite(), true));
        }
        for (int u = -2; u <= 2; u++) for (int v = -2; v <= 2; v++) {
            double r = Math.hypot(u, v);
            if (r > 2.5) continue;
            p.put(u, v, 6, r > 1.8 ? ice() : Blocks.STONE_BRICKS.defaultBlockState());
            if (r < 1.2) p.put(u, v, 7, ice());
            else if (r < 1.8 && b.chance(0.5)) p.put(u, v, 7, ice());
        }
        for (int u = -2; u <= 2; u++) for (int v = -2; v <= 2; v++) if (Math.hypot(u, v) > 1.8 && Math.hypot(u, v) <= 2.5) b.icicle(p.at(u, v, 5), Math.abs(u) == 2 && v == 0 || u == 0 ? 3 : b.in(1, 3));
        for (int y = 8; y <= 10; y++) p.put(0, 0, y, ice());
        p.put(0, 1, 8, ice());
        spike(b, p.at(0, 0, 11), 2);
        spike(b, p.at(0, 1, 9), 1);
        // The water left the basin on both sides like a pair of wings and never came down. Behind the pillar two smaller ones
        wing(p, b, Math.PI / 2 - 0.12, 9.4, 5.6);
        wing(p, b, -Math.PI / 2 + 0.12, 9.4, 5.6);
        wing(p, b, Math.PI - 0.75, 6.6, 3.2);
        wing(p, b, -Math.PI + 0.75, 6.6, 3.2);
        // and it has run over the brim
        for (int k = 0; k < 14; k++) {
            double a = (k + 0.5) * Mth.TWO_PI / 14;
            int iu = (int) Math.round(Math.sin(a) * 5.1), iv = (int) Math.round(Math.cos(a) * 5.1), ou = (int) Math.round(Math.sin(a) * 6.1), ov = (int) Math.round(Math.cos(a) * 6.1);
            if (Math.abs(ou) <= 1 && ov > 0 || !b.isOpen(p.at(ou, ov, 1)) || !b.isOpen(p.at(ou, ov, 2)) || b.chance(0.35)) continue;
            p.put(iu, iv, 2, ice());
            p.put(ou, ov, 2, ice());
            if (b.chance(0.5)) p.put(ou, ov, 1, ice());
            else b.icicle(p.at(ou, ov, 1), 1);
        }
        for (int k = 0; k < 16; k++) {
            double a = k * Mth.TWO_PI / 16;
            BlockPos q = p.at((int) Math.round(Math.sin(a) * 7.3), (int) Math.round(Math.cos(a) * 7.3), 1);
            if (Math.abs(Math.sin(a)) > 0.3 && b.isOpen(q) && b.get(q.below()).is(Blocks.BLUE_ICE) && b.chance(0.35)) spike(b, q, 1);
        }
        Clutter.plaque(b, p.at(0, 6, 1), p.ahead, "parish.fountain");
        for (int k = 0; k < 6; k++) {
            double a = (k + 0.5) * Mth.TWO_PI / 6;
            Parish.lamp(new Plan(b, p.at((int) Math.round(Math.sin(a) * 14.5), (int) Math.round(Math.cos(a) * 14.5), 0), Direction.getApproximateNearest(-Math.sin(a) * p.right.getStepX() - Math.cos(a) * p.ahead.getStepX(), 0,
                -Math.sin(a) * p.right.getStepZ() - Math.cos(a) * p.ahead.getStepZ())), 0, 0);
        }
        p.finish();
    }

    /** One sheet of water in the air: out of the basin at {@code turn} from the front, up over the brim in a curve, thick at its root and thin where it ends. */
    private static void wing(Plan p, Brush b, double turn, double far, double high) {
        double du = Math.sin(turn), dv = Math.cos(turn);
        for (double r = 2.6; r <= far; r += 0.25) {
            double t = (r - 2.6) / (far - 2.6), low = 1 + high * Math.pow(t, 1.7), top = low + Mth.lerp(t, 1.9, 0.2) + 0.9 * Math.sin(t * Math.PI), half = Mth.lerp(t, 1.4, 0.1);
            for (double w = -half; w <= half; w += 0.4) {
                int u = (int) Math.round(du * r - dv * w), v = (int) Math.round(dv * r + du * w);
                double less = Math.abs(w) > 0.9 ? 1 : 0;
                for (int y = (int) Math.round(low); y <= (int) Math.round(top - less); y++) if (y > 0) p.put(u, v, y, ice());
            }
        }
        spike(b, p.at((int) Math.round(du * far), (int) Math.round(dv * far), (int) Math.round(high + 1.2) + 1), 2);
        for (double r = far; r > 6.8; r -= 1) {
            BlockPos q = p.at((int) Math.round(du * r), (int) Math.round(dv * r), 0);
            for (int y = 2; y < high + 2; y++) if (b.get(q.above(y + 1)).is(Blocks.BLUE_ICE) && b.isOpen(q.above(y))) {
                if (b.chance(0.7)) b.icicle(q.above(y), b.in(1, 2));
                break;
            }
        }
    }

    private static void spike(Brush b, BlockPos from, int length) {
        for (int k = 0; k < length; k++) b.open(from.above(k), EverfrostIcicleBlock.segment(NetherModule.EVERFROST_ICICLE.get().defaultBlockState(), Direction.UP, k, length));
    }

    // ------------------------------------------------------------------------- the walk
    private static final Glass[] HUES = {Glass.AMETHYST, Glass.GOLD, Glass.EMERALD, Glass.ROSE_MOSAIC, Glass.GOLD};

    /** The west walk of the old cloister. Its vault is open to the sky in two places; whoever fled from the forecourt that night has put his things down under the rest of it. */
    static void walk(Plan lot, Brush b, Settlement.Site s) {
        Plan p = new Plan(b, lot.o, s.side());                                                                                      // looks at the fountain; u runs along the walk
        int gap = b.in(-6, -3), end = 12;
        long own = b.random().nextLong();
        for (int u = -15; u <= 15; u++) for (int v = -5; v <= 4; v++) {
            for (int y = 11; y >= 1; y--) p.clear(u, v, y);
            b.footing(p.at(u, v, -1), 9, () -> Ruins.stone(b, 0, 0.6));
            p.put(u, v, 0, b.chance(0.6) ? ArchiveBlocks.SNOW_DUSTED_FLAGSTONE.get().defaultBlockState() : Ruins.stone(b, 2, 0.4));
        }
        for (int u = -15; u <= 15; u++) {
            int bay = Math.floorMod(u - 3, 6), mid = bay - 3;                                                                        // 0 at a pier, and mid is 0 in the middle of a bay
            boolean pier = bay == 0;
            double hole = Math.min(Math.abs(u - gap) - 5.5, Math.abs(u - end) - 3.5), rough = DeadZone.field(own, u / 2.3, 0.5, 21) * 2 - 1;
            // the outer wall, a pointed window in every bay
            int high = Math.abs(u - end) < 5 ? 3 + (int) Math.round(Math.abs(u - end) * 0.9 + rough) : 8;
            for (int y = 1; y <= high; y++) {
                boolean light = Math.abs(mid) <= 1 && y >= 2 && y <= (mid == 0 ? 6 : 5);
                if (!light) p.put(u, -5, y, Ruins.stone(b, y, 0.25));
                else if (Math.hypot(mid * 1.1, y - 3.4 - 1.4 * Math.sin(u * 2.1)) > 1.35 && high > 6 || y == 2) p.put(u, -5, y, CathedralBlocks.STAINED.get(HUES[Math.floorMod(u * 3 + y * 2 + (y > 4 ? 1 : 0), 5)]));
            }
            if (pier) for (int y = 1; y <= Math.min(high, 5); y++) p.put(u, -6, y, y == 5 ? Brush.stairs(() -> Blocks.STONE_BRICK_STAIRS, p.ahead, false) : Ruins.stone(b, y, 0.5));
            // the arcade
            boolean open = hole < -1 + rough;
            int arch = pier ? 1 : mid == 0 ? 7 : Math.abs(mid) == 1 ? 6 : 5, over = open ? pier ? b.in(2, 5) : 0 : 8;
            for (int y = arch; y <= over; y++) p.put(u, 2, y, pier && y > 1 && y < 5 ? Brush.pillar(CathedralBlocks.CARVED_GOTHIC_PILLAR, Direction.Axis.Y) : pier && y == 1 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Ruins.stone(b, y, 0.25));
            if (!pier && !open && mid != 0) p.put(u, 2, arch - 1, Brush.stairs(() -> Blocks.STONE_BRICK_STAIRS, mid < 0 ? p.right.getOpposite() : p.right, true));
            if (!open) p.put(u, 3, 8, Brush.stairs(() -> Blocks.STONE_BRICK_STAIRS, p.ahead.getOpposite(), true));
            // the vault between them, with a rib at every pier
            for (int v = -4; v <= 1; v++) {
                double rim = hole + (v < 0 ? -v * 0.75 : 0) + DeadZone.field(own, u / 1.9, v / 1.9, 22) * 2.4 - 1.2;
                if (rim < 0) {
                    if (b.chance(0.34)) p.open(u, v, 1, Ruins.rubble(b));
                    else if (b.chance(0.5)) p.open(u, v, 1, Plan.drift(b.in(1, 3)));
                    continue;
                }
                p.put(u, v, 8, Ruins.stone(b, 8, 0.15));
                if (pier) p.put(u, v, 7, v == -4 || v == 1 ? Blocks.STONE_BRICKS.defaultBlockState() : Plan.slab(Blocks.STONE_BRICK_SLAB, true));
                if (pier && (v == -4 || v == 1)) p.put(u, v, 6, Brush.stairs(() -> Blocks.STONE_BRICK_STAIRS, v < 0 ? p.ahead.getOpposite() : p.ahead, true));
                else if (!pier && (v == -4 || v == 1) && Math.abs(mid) == 2) p.put(u, v, 7, Brush.stairs(() -> Blocks.STONE_BRICK_STAIRS, v < 0 ? p.ahead.getOpposite() : p.ahead, true));
                int lie = (int) Math.round(DeadZone.field(own, u / 3.0, v / 3.0, 23) * 3.4 - 1.2);                                    // snow and ice on top of it
                for (int y = 1; y <= lie; y++) p.put(u, v, 8 + y, ice());
                if (lie <= 0) b.snow(p.at(u, v, 8));
                if (rim < 1.1 && b.chance(0.4)) b.icicle(p.at(u, v, 7), b.in(1, 3));
            }
            if (mid == 0 && hole > 1) b.hang(p.at(u, -1, 7), 2, () -> Blocks.SOUL_LANTERN);
        }
        // what they carried this far
        for (int bay = -1; bay <= 1; bay += 2) {
            int u = bay < 0 ? -12 : 5;
            Parish.chest(p, u, -4, 1, p.ahead, bay < 0 ? "parish_ruin" : "parish_cellar");
            Parish.barrel(p, u - 1, -4, 1);
            p.open(u - 1, -4, 2, Clutter.crate());
            p.open(u + 2, -4, 1, Clutter.crate());
            Parish.barrel(p, u + 1, -4, 1);
            if (b.chance(0.6)) p.open(u + 2, -4, 2, Clutter.barrel(Direction.UP));
            p.open(u + 2, -3, 1, Clutter.crate());
        }
        for (int u = -1; u <= 1; u++) p.open(u, -4, 1, Brush.stairs(() -> Blocks.DARK_OAK_STAIRS, p.ahead.getOpposite(), false));
        p.open(-14, -4, 6, Blocks.COBWEB);
        p.open(8, 1, 6, Blocks.COBWEB);
        Clutter.lectern(b, p.at(2, 0, 1), p.ahead, "warmth");
        Clutter.plaque(b, p.at(-9, 3, 2), p.ahead, "parish.walk");
        for (int k = 0; k < 9; k++) Ruins.put(p, b.in(-14, 14), b.in(4, 7), Ruins.rubble(b));
        p.finish();
    }

    // ------------------------------------------------------------------------- the crypts
    /** A little house of stone for one family: a stepped gable, a gate of iron that no longer shuts, and somebody has lit the candles. Its door is at v = 4. */
    static void crypt(Plan p, Brush b, Settlement.Site s) {
        int back = -4, front = 3;
        for (int u = -4; u <= 4; u++) for (int v = back; v <= front + 2; v++) {
            for (int y = 9; y >= 1; y--) if (Math.abs(u) < 4 || v <= front) p.clear(u, v, y);
            if (Math.abs(u) == 4 && v > front) continue;
            b.footing(p.at(u, v, 0), 7, () -> Ruins.stone(b, 0, 0.8));
            p.put(u, v, 0, Math.abs(u) == 4 ? Ruins.stone(b, 0, 0.8) : v > front || b.chance(0.4) ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : ArchiveBlocks.SNOW_DUSTED_FLAGSTONE.get().defaultBlockState());
        }
        for (int v = back; v <= front; v++) for (int u = -3; u <= 3; u++) {
            int a = Math.abs(u), roof = 7 - a;
            boolean end = v == front || v == back;
            for (int y = 1; y < (end ? roof + 1 : a == 3 ? 5 : 1); y++) {
                boolean door = v == front && a <= 1 && y <= (a == 0 ? 4 : 3);
                if (!door) p.put(u, v, y, v == front && a == 0 && y == 6 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Ruins.stone(b, y, y > 3 ? 0.95 : 0.4));
            }
            if (!end) {
                p.put(u, v, roof, a == 0 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Brush.stairs(() -> b.chance(0.75) ? Blocks.MOSSY_STONE_BRICK_STAIRS : Blocks.STONE_BRICK_STAIRS, u > 0 ? p.right.getOpposite() : p.right, false));
                if (a == 0) p.put(u, v, roof + 1, Plan.slab(Blocks.MOSSY_STONE_BRICK_SLAB, false));
            } else {                                                                                                                // the gables stand a step higher than the roof
                p.put(u, v, roof + 1, Plan.slab(a % 2 == 0 ? Blocks.MOSSY_STONE_BRICK_SLAB : Blocks.STONE_BRICK_SLAB, false));
                if (a > 0) b.snow(p.at(u, v, roof + 1));
            }
        }
        for (int side = -1; side <= 1; side += 2) {                                                                                // buttresses at the corners, and the eaves
            for (int y = 1; y <= 4; y++) for (int v : new int[] {back, front}) p.put(side * 4, v, y, y == 4 ? Brush.stairs(() -> Blocks.MOSSY_STONE_BRICK_STAIRS, side > 0 ? p.right.getOpposite() : p.right, false) : Ruins.stone(b, y, 0.6));
            for (int v = back + 1; v < front; v++) p.open(side * 4, v, 4, Brush.stairs(() -> Blocks.MOSSY_STONE_BRICK_STAIRS, side > 0 ? p.right.getOpposite() : p.right, true));
            for (int y = 1; y <= 3; y++) if (side < 0 || !b.chance(0.45)) p.put(side, front, y, bars(p));
        }
        p.put(-2, front + 1, 3, Plan.slab(Blocks.STONE_BRICK_SLAB, false));
        p.put(-2, front + 1, 2, Plan.hung(() -> Blocks.SOUL_LANTERN));
        // inside
        for (int v = back + 1; v <= back + 3; v++) {
            p.put(0, v, 1, v == back + 1 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Ruins.stone(b, 3, 0.3));
            p.put(0, v, 2, Plan.slab(Blocks.SMOOTH_STONE_SLAB, false));
        }
        p.put(0, back, 4, CathedralBlocks.STAINED.get(b.any(Glass.AMETHYST, Glass.GOLD, Glass.EMERALD)));
        Parish.chest(p, 2, back + 3, 1, p.right.getOpposite(), "parish_crypt");
        p.put(2, back + 2, 1, Plan.candles(b.in(2, 4)));
        p.put(-2, back + 1, 1, Plan.candles(b.in(1, 3)));
        p.open(-2, front - 1, 3, Blocks.COBWEB);
        p.open(2, back + 1, 3, Blocks.COBWEB);
        Parish.pot(p, -2, back + 3, 1);
        Clutter.plaque(b, p.at(2, front + 1, 2), p.ahead, "parish.crypt_" + (1 + Math.floorMod(p.o.getX() + p.o.getZ(), 4)));
        p.finish();
    }

    private static BlockState bars(Plan p) {
        return Blocks.IRON_BARS.defaultBlockState();
    }

    /** One that goes down into the ground: a gable over a stair, and under the graves a vault with those who paid for more than a stone. Not all who kneel there are statues. */
    static void vault(Plan p, Brush b, Settlement.Site s) {
        int door = 8, foot = 2, deep = -6;
        // the vault
        for (int u = -5; u <= 5; u++) for (int v = -9; v <= foot; v++) for (int y = deep; y <= -1; y++) {
            boolean shell = Math.abs(u) == 5 || v == -9 || v == foot || y == deep || y == -1;
            p.put(u, v, y, !shell ? Brush.AIR : y == deep ? b.chance(0.7) ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.CRACKED_STONE_BRICKS.defaultBlockState() : Ruins.stone(b, 3, 0.3));
        }
        for (int v = -7; v <= 0; v += 3) for (int side = -1; side <= 1; side += 2) {                                                  // piers, and between them the niches
            for (int y = deep + 1; y <= -2; y++) p.put(side * 4, v, y, y == -2 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Brush.pillar(CathedralBlocks.CARVED_GOTHIC_PILLAR, Direction.Axis.Y));
            p.put(side * 3, v, -2, Brush.stairs(() -> Blocks.STONE_BRICK_STAIRS, side > 0 ? p.right : p.right.getOpposite(), true));
            if (v > -7) {
                for (int l = 1; l <= 2; l++) {
                    p.put(side * 4, v - l, deep + 1, l == 1 ? Blocks.CHISELED_STONE_BRICKS : Blocks.STONE_BRICKS);
                    p.put(side * 4, v - l, deep + 2, Plan.slab(Blocks.SMOOTH_STONE_SLAB, false));
                }
                if (b.chance(0.6)) p.put(side * 4, v - 1, deep + 3, Dom.cold(Plan.candles(b.in(1, 4))));
            }
        }
        for (int u = -1; u <= 1; u++) for (int v = -8; v <= -7; v++) p.put(u, v, deep + 1, Plan.slab(Blocks.STONE_BRICK_SLAB, v == -8));
        Parish.chest(p, 0, -8, deep + 2, p.ahead, "parish_crypt");
        p.put(-1, -8, deep + 2, Plan.candles(3));
        p.put(1, -8, deep + 2, Plan.candles(2));
        Parish.pot(p, -3, -8, deep + 1);
        Parish.pot(p, 3, 1, deep + 1);
        p.open(3, -8, -2, Blocks.COBWEB);
        b.hang(p.at(0, -4, -2), 1, () -> Blocks.SOUL_LANTERN);
        // the stair
        for (int v = foot; v <= door; v++) {
            int y = deep + (v - foot);
            for (int u = -2; u <= 2; u++) {
                boolean side = Math.abs(u) == 2;
                for (int k = Math.max(3, y + 4); k > y; k--) if (!side && (k < y + 4 || k > -1 && v > 4)) p.put(u, v, k, Brush.AIR);
                if (side) for (int k = y; k <= 0; k++) p.put(u, v, k, Ruins.stone(b, 3, 0.5));
                else p.put(u, v, y, v == foot ? Blocks.STONE_BRICKS.defaultBlockState() : Brush.stairs(() -> Blocks.MOSSY_STONE_BRICK_STAIRS, p.ahead, false));
                if (!side && y + 4 <= 0 && v <= 4) p.put(u, v, y + 4, Ruins.stone(b, 3, 0.5));
            }
        }
        // the gable over it
        for (int u = -3; u <= 3; u++) for (int v = 4; v <= door; v++) {
            int a = Math.abs(u), roof = 6 - a;
            boolean face = v == door || v == 4;
            if (a >= 2) {
                b.footing(p.at(u, v, 0), 6, () -> Ruins.stone(b, 0, 0.8));
                if (a == 3 && !face) continue;
                for (int y = 1; y < roof; y++) p.put(u, v, y, Ruins.stone(b, y, 0.7));
            } else for (int y = 1; y < roof; y++) p.put(u, v, y, v == 4 || y >= 4 ? Ruins.stone(b, y, 0.7) : Brush.AIR);
            if (a < 3) p.put(u, v, roof, a == 0 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Brush.stairs(() -> Blocks.MOSSY_STONE_BRICK_STAIRS, u > 0 ? p.right.getOpposite() : p.right, false));
            if (face && a == 0) p.put(u, v, roof + 1, Blocks.MOSSY_STONE_BRICK_WALL);
        }
        for (int y = 1; y <= 2; y++) if (b.chance(0.8)) p.put(1, door, y, bars(p));
        Clutter.plaque(b, p.at(2, door + 1, 2), p.ahead, "parish.vault");
        Dom.weeper(b, p.at(-2, -1, deep + 1), p.ahead);
        Dom.figure(b, p.at(2, -5, deep + 1), p.right.getOpposite());
        Dom.figure(b, p.at(-2, -6, deep + 1), p.right);
        p.finish();
        Doorway.lead(b, p.at(0, door + 1, 1), p.ahead, () -> Ruins.stone(b, 0, 0.8), () -> Blocks.STONE_BRICKS, () -> Blocks.MOSSY_STONE_BRICK_STAIRS);      // the ground may rise before it
    }

    /** The candles in the crypts burn. Somebody comes by with a light, now and then, and it is not hard to guess who. */
    static boolean tended(int u, int v, int[][] crypts) {
        for (int[] c : crypts) if (Math.abs(u - c[0]) <= 10 && Math.abs(v - c[1]) <= 10) return true;
        return false;
    }

    static BlockState lantern() {
        return KeeperBlocks.FROZEN_LANTERN.get().defaultBlockState();
    }

    static boolean joins(BlockState s) {
        return s.getBlock() instanceof IronBarsBlock;
    }
}
