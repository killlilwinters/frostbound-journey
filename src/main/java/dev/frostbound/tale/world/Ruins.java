package dev.frostbound.tale.world;

import dev.frostbound.tale.ArchiveBlocks;
import dev.frostbound.tale.CathedralBlocks;
import dev.frostbound.tale.CathedralBlocks.Glass;
import dev.frostbound.keeper.KeeperBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * The pieces the old town has been left in. Every wall here is as high as the blow and the masons have let it be: lowest on the side of the church, highest away from it, corners and
 * chimneys longest of all. {@code whole} is the share of a thing that still stands.
 */
final class Ruins {
    private static final int NONE = Settlement.NONE;

    private Ruins() {}

    // ------------------------------------------------------------------------- stone
    /** Old masonry: cobbles at its foot, bricks above, moss where it stays damp. */
    static BlockState stone(Brush b, int y, double moss) {
        double k = b.random().nextDouble(), damp = moss * (y <= 1 ? 0.8 : 0.5);
        if (y <= 0) return (k < 0.5 ? Blocks.MOSSY_COBBLESTONE : Blocks.COBBLESTONE).defaultBlockState();
        if (y == 1 && k > 0.8) return (k < 0.92 ? Blocks.MOSSY_COBBLESTONE : Blocks.COBBLESTONE).defaultBlockState();
        return (k < damp ? Blocks.MOSSY_STONE_BRICKS : k < damp + (1 - damp) * 0.76 ? Blocks.STONE_BRICKS : k < 0.97 ? Blocks.CRACKED_STONE_BRICKS : Blocks.ANDESITE).defaultBlockState();
    }

    static BlockState rubble(Brush b) {
        return switch (b.in(0, 6)) {
            case 0, 1 -> Plan.slab(Blocks.COBBLESTONE_SLAB, false);
            case 2 -> Plan.slab(Blocks.MOSSY_STONE_BRICK_SLAB, false);
            case 3 -> Brush.stairs(() -> Blocks.STONE_BRICK_STAIRS, b.side(), false);
            case 4 -> Blocks.MOSSY_COBBLESTONE.defaultBlockState();
            case 5 -> Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
            default -> Plan.slab(Blocks.STONE_BRICK_SLAB, false);
        };
    }

    private static BlockState shaft() {
        return Brush.pillar(CathedralBlocks.CARVED_GOTHIC_PILLAR, Direction.Axis.Y);
    }

    /** What lies on the top of a broken wall, so that no two of them end alike. */
    private static void crest(Plan p, int u, int v, int y) {
        Brush b = p.b;
        if (p.get(u, v, y - 1).isAir()) return;
        double k = b.random().nextDouble();
        if (k < 0.22) p.put(u, v, y, Plan.slab(b.chance(0.6) ? Blocks.MOSSY_STONE_BRICK_SLAB : Blocks.STONE_BRICK_SLAB, false));
        else if (k < 0.4) p.put(u, v, y, Brush.stairs(() -> b.chance(0.5) ? Blocks.STONE_BRICK_STAIRS : Blocks.MOSSY_STONE_BRICK_STAIRS, b.side(), false));
        else if (k < 0.48) p.put(u, v, y, Blocks.STONE_BRICK_WALL);
        if (k > 0.48 && k < 0.8) b.snow(p.at(u, v, y - 1));
    }

    /** Away from the church, in the directions of the plan. */
    private static double[] blow(Plan p, Settlement.Site s) {
        double x = p.o.getX() - s.heart().getX(), z = p.o.getZ() - s.heart().getZ(), n = Math.max(1, Math.hypot(x, z));
        return new double[] {(x * p.right.getStepX() + z * p.right.getStepZ()) / n, (x * p.ahead.getStepX() + z * p.ahead.getStepZ()) / n};
    }

    /** Stones that lie where they have rolled to: round about, and most of them on the far side. */
    private static void scatter(Plan p, double[] blow, double radius, int n) {
        Brush b = p.b;
        for (int k = 0; k < n; k++) {
            double a = b.turn(), r = radius * (0.35 + 0.75 * Math.sqrt(b.random().nextDouble())), push = radius * 0.45;
            put(p, (int) Math.round(Math.cos(a) * r * 0.8 + blow[0] * push), (int) Math.round(Math.sin(a) * r * 0.8 + blow[1] * push), rubble(b));
        }
    }

    /** On the ground of this column. */
    static void put(Plan p, int u, int v, BlockState what) {
        BlockPos q = p.at(u, v, 0);
        int y = p.b.ground(q.getX(), q.getZ(), NONE);
        if (y != NONE && Math.abs(y - q.getY()) < 8 && p.b.get(q.atY(y)).canOcclude()) p.b.open(q.atY(y + 1), what);
    }

    // ------------------------------------------------------------------------- small things
    static void cross(Plan p) {
        Brush b = p.b;
        for (int u = -1; u <= 1; u++) for (int v = -1; v <= 1; v++) {
            b.footing(p.at(u, v, 0), 4, () -> stone(b, 0, 0.6));
            if (u != 0 || v != 0) p.put(u, v, 1, u != 0 && v != 0 ? b.chance(0.7) ? Plan.slab(Blocks.MOSSY_COBBLESTONE_SLAB, false) : Brush.AIR
                : Brush.stairs(() -> Blocks.MOSSY_STONE_BRICK_STAIRS, v > 0 ? p.ahead.getOpposite() : v < 0 ? p.ahead : u > 0 ? p.right.getOpposite() : p.right, false));
        }
        p.put(0, 0, 1, Blocks.MOSSY_STONE_BRICKS);
        p.put(0, 0, 2, Blocks.CHISELED_STONE_BRICKS);
        int high = b.chance(0.25) ? 3 : 6;
        for (int y = 3; y <= high; y++) p.put(0, 0, y, Blocks.STONE_BRICK_WALL);
        if (high == 6) for (int u = -1; u <= 1; u += 2) if (!b.chance(0.15)) p.put(u, 0, 5, Blocks.STONE_BRICK_WALL);
        if (high == 3) put(p, 1, 2, Blocks.STONE_BRICK_WALL.defaultBlockState());
        if (b.chance(0.6)) put(p, 0, 2, b.chance(0.5) ? Dom.cold(Plan.candles(b.in(1, 4))) : Blocks.POTTED_DEAD_BUSH.defaultBlockState());
        p.finish();
    }

    /** It says how far it still is. */
    static void milestone(Plan p, Settlement.Site s, double whole) {
        Brush b = p.b;
        double far = Math.hypot(s.u(p.o.getX(), p.o.getZ()), s.v(p.o.getX(), p.o.getZ()));
        p.put(0, 0, 1, Blocks.CHISELED_STONE_BRICKS);
        p.put(0, 0, 2, Blocks.MOSSY_STONE_BRICKS);
        p.put(0, 0, 3, Plan.slab(Blocks.MOSSY_STONE_BRICK_SLAB, false));
        Clutter.plaque(b, p.at(0, 1, 2), p.ahead, "parish.mile_" + (far > 330 ? 4 : far > 230 ? 3 : far > 150 ? 2 : 1));
    }

    static void cairn(Plan p) {
        Brush b = p.b;
        for (int u = -1; u <= 1; u++) for (int v = -1; v <= 1; v++) if (Math.abs(u) + Math.abs(v) < 2 || b.chance(0.5)) put(p, u, v, (b.chance(0.6) ? Blocks.MOSSY_COBBLESTONE : Blocks.COBBLESTONE).defaultBlockState());
        p.put(0, 0, 2, Blocks.COBBLESTONE);
        p.put(0, 0, 3, b.chance(0.5) ? KeeperBlocks.FROZEN_LANTERN.get() : Blocks.MOSSY_COBBLESTONE_WALL);
        if (b.chance(0.3)) Parish.barrel(p, 2, 0, 1);
    }

    /** A load of somebody's house that never got as far as the church. */
    static void stoneCart(Plan p) {
        Brush b = p.b;
        for (int u = -1; u <= 2; u++) for (int v = -2; v <= 2; v++) b.footing(p.at(u, v, 0), 3, () -> stone(b, 0, 0.5));
        Clutter.cart(p, 0, 1, 1, false);
        for (int l = 0; l <= 2; l++) for (int w = 0; w <= 1; w++) if (b.chance(0.75)) p.put(w, 1 - l, 3, b.chance(0.7) ? Blocks.STONE_BRICKS : Blocks.CRACKED_STONE_BRICKS);
        if (b.chance(0.7)) put(p, 3, 0, Blocks.CRACKED_STONE_BRICKS.defaultBlockState());
        put(p, -2, -2, Blocks.STONE_BRICKS.defaultBlockState());
        p.finish();
    }

    /** Two walls that lean on each other, all that is left of a house. */
    static void corner(Plan p, double whole) {
        Brush b = p.b;
        int long1 = b.in(3, 4), long2 = b.in(2, 4), high = b.in(3, 4) + (int) Math.round(whole * 2);
        for (int side = 0; side < 2; side++) for (int k = side; k <= (side == 0 ? long1 : long2); k++) {
            int u = side == 0 ? -2 + k : -2, v = side == 0 ? -2 : -2 + k, h = Math.max(1, (int) Math.round(high * (1 - Math.pow(k / (double) (side == 0 ? long1 + 1 : long2 + 1), 1.3))) - (b.chance(0.3) ? 1 : 0));
            BlockPos q = p.at(u, v, 0);
            int y = b.ground(q.getX(), q.getZ(), NONE);
            if (y == NONE) continue;
            b.footing(p.at(u, v, 0), 6, () -> stone(b, 0, 0.6));
            boolean window = k == 2 && h >= 4;
            for (int i = Math.min(0, y - q.getY()); i <= h; i++) if (!window || i != 2 && i != 3) p.put(u, v, i, stone(b, i, 0.6));
            crest(p, u, v, h + 1);
        }
        for (int k = 0; k < 6; k++) put(p, b.in(-1, 4), b.in(-1, 4), rubble(b));
        if (b.chance(0.45)) Parish.pot(p, -1, -1, 1);
        else if (b.chance(0.4)) Parish.barrel(p, -1, -1, 1);
        p.finish();
    }

    static void columns(Plan p, double whole) {
        Brush b = p.b;
        int n = b.in(3, 4);
        boolean pair = b.chance(0.55);
        for (int k = 0; k < n; k++) for (int side = 0; side < (pair ? 2 : 1); side++) {
            int u = -6 + k * 4, v = pair ? side * 5 - 2 : 0;
            BlockPos q = p.at(u, v, 0);
            int g = b.ground(q.getX(), q.getZ(), NONE);
            if (g == NONE || Math.abs(g - q.getY()) > 5) continue;
            int y = g - p.o.getY(), h = b.chance(0.35 + whole * 0.3) ? b.in(5, 7) : b.in(1, 3);
            p.put(u, v, y, Blocks.MOSSY_COBBLESTONE);
            p.put(u, v, y + 1, Blocks.CHISELED_STONE_BRICKS);
            for (int i = 2; i <= h; i++) p.put(u, v, y + i, shaft());
            if (h >= 5) {
                p.put(u, v, y + h + 1, Blocks.CHISELED_STONE_BRICKS);
                for (Direction d : Direction.Plane.HORIZONTAL) if (b.chance(0.8)) b.open(p.at(u, v, y + h + 1).relative(d), Brush.stairs(() -> Blocks.STONE_BRICK_STAIRS, d.getOpposite(), true));
            } else for (int i = 1; i <= b.in(2, 4); i++) put(p, u + (pair ? i : 0), v + (pair ? 0 : i), Brush.pillar(CathedralBlocks.CARVED_GOTHIC_PILLAR, pair ? p.right.getAxis() : p.ahead.getAxis()));       // its drums lie as they fell
        }
        p.finish();
    }

    static void arch(Plan p, double whole) {
        Brush b = p.b;
        boolean broken = !b.chance(0.35 + whole * 0.4);
        int wide = b.in(2, 3), spring = b.in(3, 5);
        for (int u = -wide - 1; u <= wide + 1; u++) {
            boolean pier = Math.abs(u) > wide;
            int arch = pier ? 1 : spring + (int) Math.round(Cathedral.pointed(u, wide + 0.4, wide + 1.2)), top = spring + wide + 3 - Math.abs(u) / 2;
            if (pier) b.footing(p.at(u, 0, 0), 7, () -> stone(b, 0, 0.7));
            if (broken && u > -1 && u <= wide) continue;
            if (broken && pier && u > 0) top = b.in(2, spring);
            for (int y = arch; y <= top; y++) p.put(u, 0, y, pier && y > 1 && y < spring ? shaft() : stone(b, y, 0.55));
            crest(p, u, 0, top + 1);
            if (!pier && !broken && b.chance(0.45)) b.icicle(p.at(u, 0, arch - 1), b.in(1, 2));
        }
        if (!broken) p.put(-wide, 0, 2, CathedralBlocks.STAINED.get(b.any(Glass.AMETHYST, Glass.GOLD, Glass.EMERALD)));
        for (int k = 0; k < (broken ? 7 : 3); k++) put(p, b.in(-1, 4), b.in(-3, 3), rubble(b));
        p.finish();
    }

    /** Dry, or frozen. Things have been let down into it that nobody was to find. */
    static void well(Plan p) {
        Brush b = p.b;
        for (int u = -1; u <= 1; u++) for (int v = -1; v <= 1; v++) {
            boolean mid = u == 0 && v == 0;
            for (int y = 0; y >= -9; y--) if (!mid || y <= -8) p.put(u, v, y, stone(b, y < -1 ? 2 : 0, 0.8));
            if (!mid && b.chance(0.88)) p.put(u, v, 1, b.chance(0.7) ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Plan.slab(Blocks.MOSSY_STONE_BRICK_SLAB, false));
        }
        for (int y = 0; y >= -7; y--) p.put(0, 0, y, y == -7 ? Clutter.barrel(Direction.UP) : y >= -6 && y < 0 ? Plan.ladder(p.ahead) : Brush.AIR);
        b.stock(p.at(0, 0, -7), "parish_cellar");
        for (int side = -1; side <= 1; side += 2) for (int y = 2; y <= (side < 0 || b.chance(0.5) ? 3 : 2); y++) p.put(side, 0, y, Blocks.DARK_OAK_FENCE);
        for (int u = -1; u <= (b.chance(0.35) ? -1 : b.chance(0.4) ? 0 : 1); u++) p.open(u, 0, 4, Plan.slab(Blocks.DARK_OAK_SLAB, false));
        put(p, 2, 1, Blocks.CAULDRON.defaultBlockState());
        p.finish();
    }

    static void tombs(Plan p) {
        Brush b = p.b;
        for (int k = 0; k < 5; k++) Parish.grave(p, k * 2 - 4 + (k > 2 ? 1 : 0), k % 2 * 4 - 3 + b.in(0, 1));
        if (b.chance(0.5)) Parish.lamp(p, 0, 4);
        p.finish();
    }

    /** A ring of dry stone, and the flock that was driven into it that evening. */
    static void fold(Plan p) {
        Brush b = p.b;
        double way = b.turn(), wild = b.turn();
        for (int u = -7; u <= 7; u++) for (int v = -7; v <= 7; v++) {
            double a = Math.atan2(v, u), r = 5.6 + 0.8 * Math.sin(a * 2 + wild);
            if (Math.abs(Math.hypot(u, v) - r) > 0.62 || Math.abs(Mth.wrapDegrees(Math.toDegrees(a - way))) < 16 || b.chance(0.1)) continue;
            put(p, u, v, stone(b, 0, 0.6));
            if (b.chance(0.65)) put(p, u, v, b.chance(0.5) ? Blocks.MOSSY_COBBLESTONE_WALL.defaultBlockState() : Plan.slab(Blocks.COBBLESTONE_SLAB, false));
        }
        put(p, -2, -2, Blocks.HAY_BLOCK.defaultBlockState());
        put(p, -3, -2, Blocks.HAY_BLOCK.defaultBlockState());
        if (b.chance(0.6)) put(p, 2, -3, Blocks.CAULDRON.defaultBlockState());
        for (int k = 0; k < b.in(2, 4); k++) {
            BlockPos q = p.at(b.in(-3, 3), b.in(0, 3), 0);
            int y = b.ground(q.getX(), q.getZ(), NONE);
            if (y != NONE) Parish.sheep(b, q.atY(y + 1), b.random());
        }
        p.finish();
    }

    // ------------------------------------------------------------------------- walls of any outline
    /** An outline on the plan, and how high its walls still are. */
    private static final class Shell {
        final Plan p;
        final Brush b;
        final boolean[][] in = new boolean[37][37];
        final int[][] high = new int[37][37];
        final double[] blow;
        final long own;

        Shell(Plan p, Settlement.Site s) {
            this.p = p;
            this.b = p.b;
            blow = blow(p, s);
            own = b.random().nextLong();
        }

        void room(int u0, int v0, int u1, int v1) {
            for (int u = Math.max(u0, -17); u <= Math.min(u1, 17); u++) for (int v = Math.max(v0, -17); v <= Math.min(v1, 17); v++) in[u + 18][v + 18] = true;
        }

        boolean in(int u, int v) {
            return Math.abs(u) <= 17 && Math.abs(v) <= 17 && in[u + 18][v + 18];
        }

        boolean wall(int u, int v) {
            if (!in(u, v)) return false;
            for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) if (!in(u + i, v + j)) return true;
            return false;
        }

        boolean corner(int u, int v) {
            return wall(u, v) && !(in(u - 1, v) && in(u + 1, v)) && !(in(u, v - 1) && in(u, v + 1));
        }

        int high(int u, int v) {
            return Math.abs(u) > 17 || Math.abs(v) > 17 ? 0 : high[u + 18][v + 18];
        }

        /** Works out how much is left of every wall. {@code most}: as high as they were built. */
        void crumble(double most, double whole, double reach) {
            for (int u = -17; u <= 17; u++) for (int v = -17; v <= 17; v++) {
                if (!wall(u, v)) continue;
                double lee = (u * blow[0] + v * blow[1]) / reach, rough = DeadZone.field(own, u / 3.4, v / 3.4, 5) - 0.5;
                double h = most * (0.16 + 0.42 * whole + 0.34 * lee + 1.05 * rough) + (corner(u, v) ? most * 0.22 : 0);
                high[u + 18][v + 18] = (int) Math.round(Math.clamp(h, 0, most));
            }
        }

        /** The ground inside made even, and whatever grew there taken out. */
        void floor(double kept, java.util.function.Function<Brush, BlockState> of) {
            for (int u = -17; u <= 17; u++) for (int v = -17; v <= 17; v++) {
                if (!in(u, v)) continue;
                for (int y = 9; y >= 1; y--) p.clear(u, v, y);
                b.footing(p.at(u, v, wall(u, v) ? 0 : -1), 7, () -> stone(b, 0, 0.6));
                if (wall(u, v)) p.put(u, v, 0, stone(b, 0, 0.6));
                else if (DeadZone.field(own, u / 2.8, v / 2.8, 6) < kept) p.put(u, v, 0, of.apply(b));
                else if (b.isOpen(p.at(u, v, 0))) p.put(u, v, 0, Blocks.COARSE_DIRT);
            }
        }

        /** Puts the walls up. {@code sill} and {@code lintel}: between them there are windows, {@code every} so many blocks, one in the middle of each stretch. */
        void raise(int sill, int lintel, int every, int doorU, int doorV) {
            for (int u = -17; u <= 17; u++) for (int v = -17; v <= 17; v++) {
                if (!wall(u, v)) continue;
                int h = high(u, v), along = in(u - 1, v) && in(u + 1, v) && (!in(u, v - 1) || !in(u, v + 1)) ? u : v;
                boolean light = !corner(u, v) && Math.floorMod(along, every) == every / 2, door = Math.abs(u - doorU) + Math.abs(v - doorV) == 0;
                for (int y = 1; y <= h; y++) if (!(door && y <= 2) && !(light && y >= sill && y < lintel)) p.put(u, v, y, stone(b, y, 0.5));
                if (light && h >= lintel && b.chance(0.35)) b.icicle(p.at(u, v, lintel - 1), 1);
                if (h > 0 && !(door && h < 3)) crest(p, u, v, h + 1);
            }
        }

        /** Free places on the floor, in no order. */
        List<int[]> free() {
            List<int[]> all = new ArrayList<>();
            for (int u = -17; u <= 17; u++) for (int v = -17; v <= 17; v++) if (in(u, v) && !wall(u, v) && b.isOpen(p.at(u, v, 1)) && b.get(p.at(u, v, 0)).canOcclude()) all.add(new int[] {u, v});
            java.util.Collections.shuffle(all, new java.util.Random(own));
            return all;
        }
    }

    private static BlockState boards(Brush b) {
        return (b.chance(0.7) ? Blocks.SPRUCE_PLANKS : b.chance(0.5) ? Blocks.DARK_OAK_PLANKS : Blocks.MOSSY_COBBLESTONE).defaultBlockState();
    }

    private static BlockState flags(Brush b) {
        return (b.chance(0.6) ? ArchiveBlocks.SNOW_DUSTED_FLAGSTONE.get() : b.chance(0.5) ? Blocks.MOSSY_COBBLESTONE : Blocks.CRACKED_STONE_BRICKS).defaultBlockState();
    }

    // ------------------------------------------------------------------------- the houses
    /** One of the houses the Arch-Deacon bought. The chimney was left for last. */
    static void house(Plan p, Settlement.Site s, double whole) {
        Brush b = p.b;
        Shell w = new Shell(p, s);
        int hu = b.in(3, 5), hv = b.in(3, 4), side = b.chance(0.5) ? 1 : -1;
        w.room(-hu, -hv, hu, hv);
        if (b.chance(0.65)) {
            int far = Math.min(8, hv + b.in(3, 4)), broad = b.in(4, 5);
            w.room(side > 0 ? hu - broad : -hu, -far, side > 0 ? hu : -hu + broad, -hv + 1);
        }
        w.crumble(5.5, whole, 6);
        w.floor(0.35 + whole * 0.35, Ruins::boards);
        w.raise(2, 4, 4, b.in(-1, 1), hv);
        // the hearth, on the wall that has kept best
        int hearth = w.blow[0] > 0 ? hu - 1 : -hu + 1, tall = b.in(7, 9);
        for (int v = -1; v <= 1; v++) for (int d = 0; d <= 1; d++) {
            int u = hearth + (hearth > 0 ? d : -d);
            for (int y = 1; y <= (v == 0 ? tall : d == 0 ? 3 : 5) - (b.chance(0.3) ? 1 : 0); y++) p.put(u, v, y, (b.chance(0.7) ? Blocks.COBBLESTONE : Blocks.MOSSY_COBBLESTONE).defaultBlockState());
        }
        Direction out = hearth > 0 ? p.right.getOpposite() : p.right;
        p.put(hearth, 0, 1, Blocks.CAMPFIRE.defaultBlockState().setValue(net.minecraft.world.level.block.CampfireBlock.LIT, false));
        p.put(hearth, 0, 2, Brush.AIR);
        for (int v = -1; v <= 1; v++) p.put(hearth, v, 4, Brush.stairs(() -> Blocks.COBBLESTONE_STAIRS, out.getOpposite(), false));
        for (int y = 5; y <= tall; y++) p.clear(hearth, 0, y);
        // what was too poor to take along
        List<int[]> free = w.free();
        int k = 0;
        for (int[] q : free) {
            int u = q[0], v = q[1];
            if (Math.abs(u - hearth) <= 1 && Math.abs(v) <= 1 || !b.isOpen(p.at(u, v, 1))) continue;
            switch (k++) {
                case 0 -> Parish.barrel(p, u, v, 1);
                case 1 -> {
                    p.put(u, v, 1, Blocks.SPRUCE_FENCE);
                    p.put(u, v, 2, Blocks.SPRUCE_PRESSURE_PLATE);
                    p.open(u, v + 1, 1, Brush.stairs(() -> Blocks.SPRUCE_STAIRS, p.ahead, false));
                }
                case 2 -> Parish.pot(p, u, v, 1);
                case 3 -> p.put(u, v, 1, b.any(Blocks.BOOKSHELF, Blocks.LOOM, Blocks.CRAFTING_TABLE, Blocks.COMPOSTER, Blocks.SPRUCE_PLANKS));
                case 4 -> p.put(u, v, 1, Blocks.COBWEB);
                case 5, 6 -> p.open(u, v, 1, rubble(b));
                default -> {
                }
            }
            if (k > 6) break;
        }
        // a rafter that has come down, one end still on the wall
        int beam = b.in(-hu + 2, hu - 2);
        if (Math.abs(beam - hearth) == 1) beam -= Integer.signum(hearth);                 // not right in front of the fire
        boolean leans = w.high(beam, hv) >= 2 && !p.get(beam, hv, 2).isAir();
        for (int v = -hv + 1; v < hv; v++) {
            if (v <= 0 || !leans) p.open(beam, v, 1, Brush.pillar(() -> Blocks.DARK_OAK_LOG, p.ahead.getAxis()));
            if (v >= 0 && leans) p.open(beam, v, 2, Brush.pillar(() -> Blocks.DARK_OAK_LOG, p.ahead.getAxis()));
        }
        if (b.chance(0.4)) cellar(p, w.free());
        scatter(p, w.blow, Math.max(hu, hv) + 3, 12 + (int) (whole * 6));
        p.finish();
    }

    /** Below a trapdoor under the dust. The masons only took what they could see. */
    private static void cellar(Plan p, List<int[]> free) {
        Brush b = p.b;
        int[] at = null;
        for (int[] q : free) if (Math.abs(q[0]) <= 2 && Math.abs(q[1]) <= 2) at = q;
        if (at == null) return;
        int u0 = -3, u1 = 3, v0 = -3, v1 = 2;
        for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) for (int y = -6; y <= -1; y++) {
            boolean shell = u == u0 || u == u1 || v == v0 || v == v1 || y == -6 || y == -1;
            p.put(u, v, y, shell ? stone(b, y == -6 ? 0 : 2, 0.4) : Brush.AIR);
        }
        for (int y = -1; y >= -5; y--) {
            p.put(at[0], at[1] - 1, y, stone(b, 1, 0.3));
            p.put(at[0], at[1], y, Plan.ladder(p.ahead));
        }
        p.put(at[0], at[1], 0, Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP).setValue(HorizontalDirectionalBlock.FACING, p.ahead));
        p.clear(at[0], at[1], 1);
        int side = at[0] > 0 ? -2 : 2;
        Parish.chest(p, side, -1, -5, side > 0 ? p.right.getOpposite() : p.right, "parish_cellar");
        for (int k = 0; k < 3; k++) {
            int v = k == 0 ? -2 : k == 1 ? 0 : 1;
            if (b.isOpen(p.at(side, v, -5))) p.put(side, v, -5, b.chance(0.6) ? Clutter.barrel(Direction.UP) : Clutter.crate());
            if (b.chance(0.5)) p.open(side, v, -4, k == 1 ? Dom.cold(Plan.candles(b.in(1, 3))) : Clutter.crate());
        }
        p.open(-side, 1, -5, Blocks.BOOKSHELF);
        p.open(-side, 1, -4, Blocks.BOOKSHELF);
        p.open(-side, -2, -3, Blocks.COBWEB);
        Parish.pot(p, -side, 0, -5);
    }

    /** Round, split from the top to half its height, with a ladder on the side that stands. */
    static void tower(Plan p, Settlement.Site s, double whole) {
        Brush b = p.b;
        double[] blow = blow(p, s);
        double lee = Math.atan2(blow[1], blow[0]);
        int most = 7 + b.in(0, 3) + (int) Math.round(whole * 4);
        long own = b.random().nextLong();
        for (int u = -4; u <= 4; u++) for (int v = -4; v <= 4; v++) {
            double r = Math.hypot(u, v);
            if (r > 4.4) continue;
            boolean wall = r > 3.3;
            for (int y = most + 1; y >= 1; y--) p.clear(u, v, y);
            b.footing(p.at(u, v, wall ? 0 : -1), 8, () -> stone(b, 0, 0.6));
            p.put(u, v, 0, wall ? stone(b, 0, 0.6) : flags(b));
            if (!wall) continue;
            double a = Mth.wrapDegrees(Math.toDegrees(Math.atan2(v, u) - lee)) / 180;
            int h = (int) Math.round(Math.clamp(most * (1 - 0.95 * Math.pow(Math.abs(a), 1.4)) + 3 * (DeadZone.field(own, u / 2.2, v / 2.2, 8) - 0.5), 1, most));
            boolean slit = (u == 0 || v == 0) && h >= 4;
            for (int y = 1; y <= h; y++) if (!slit || y % 5 != 3) p.put(u, v, y, stone(b, y, 0.5));
            crest(p, u, v, h + 1);
        }
        // the door looks at the road; a floor of boards halfway up, and what was kept there
        for (int y = 1; y <= 2; y++) p.clear(0, 4, y);
        Direction back = Math.abs(blow[0]) > Math.abs(blow[1]) ? blow[0] > 0 ? p.right : p.right.getOpposite() : blow[1] > 0 ? p.ahead : p.ahead.getOpposite();
        BlockPos up = p.o.relative(back, 3);
        int floor = 5;
        for (int u = -3; u <= 3; u++) for (int v = -3; v <= 3; v++) if (Math.hypot(u, v) <= 3.3 && u * blow[0] + v * blow[1] > 0.4) p.open(u, v, floor, Plan.slab(Blocks.SPRUCE_SLAB, true));
        for (int y = 1; y <= floor; y++) if (b.get(up.above(y).relative(back)).canOcclude()) b.force(up.above(y), Plan.ladder(back.getOpposite()));
        BlockPos box = up.relative(back.getClockWise());
        if (b.isOpen(box.above(floor + 1)) && !b.isOpen(box.above(floor))) {
            b.force(box.above(floor + 1), Clutter.barrel(Direction.UP));
            b.stock(box.above(floor + 1), "parish_cellar");
        }
        Parish.pot(p, -1, -1, 1);
        if (b.chance(0.5)) Parish.barrel(p, 1, -2, 1);
        scatter(p, blow, 6, 12);
        p.finish();
    }

    // ------------------------------------------------------------------------- where they went on Sundays
    static void chapel(Plan p, Settlement.Site s, double whole) {
        nave(p, s, whole, b2(p, 3, 4), 8, 6, false);
    }

    /** The church of the old town. It was small and warm, and it had a door on every side. */
    static void church(Plan p, Settlement.Site s, double whole) {
        nave(p, s, whole, 7, 15, 9, true);
    }

    private static int b2(Plan p, int least, int most) {
        return p.b.in(least, most);
    }

    private static void nave(Plan p, Settlement.Site s, double whole, int half, int length, int high, boolean great) {
        Brush b = p.b;
        Shell w = new Shell(p, s);
        int front = great ? 8 : length;
        w.room(-half, -length + 3, half, front);
        for (int v = -length; v < -length + 3; v++) w.room(-half + (-length + 3 - v), v, half - (-length + 3 - v), v);                    // the choir comes to a point
        w.crumble(high, whole, length);
        for (int u = -17; u <= 17; u++) for (int v = -17; v <= 17; v++) if (w.wall(u, v) && v < -length + 3) w.high[u + 18][v + 18] = Math.max(w.high(u, v), high - 1 - (b.chance(0.3) ? 1 : 0));      // the light behind the altar was kept
        w.floor(0.72, Ruins::flags);
        w.raise(3, great ? 7 : 5, 4, 99, 99);
        for (int u = -1; u <= 1; u++) for (int y = 1; y <= Math.max(u == 0 ? 4 : 3, w.high(u, front) <= 4 ? 5 : 0); y++) p.clear(u, front, y);
        Glass[] hues = {Glass.AMETHYST, Glass.GOLD, Glass.EMERALD, Glass.ROSE_MOSAIC};
        for (int y = 3; y <= high - 3; y++) for (int u = -1; u <= 1; u++) if (!b.chance(0.3) && (Math.abs(u) < 1 || y < high - 3)) p.put(u, -length, y, CathedralBlocks.STAINED.get(hues[(y + 4 + u) % 4]));
        // buttresses
        for (int v = -length + 4; v < front; v += 4) for (int side = -1; side <= 1; side += 2) {
            int h = Math.min(w.high(side * half, v) - 1, high - 3);
            b.footing(p.at(side * (half + 1), v, 0), 7, () -> stone(b, 0, 0.7));
            for (int y = 1; y <= h; y++) p.put(side * (half + 1), v, y, stone(b, y, 0.6));
            if (h > 0) p.put(side * (half + 1), v, h + 1, Brush.stairs(() -> Blocks.MOSSY_STONE_BRICK_STAIRS, side > 0 ? p.right.getOpposite() : p.right, false));
        }
        if (great) for (int v = -length + 5; v < front - 1; v += 4) for (int side = -1; side <= 1; side += 2) {
            int h = b.chance(0.5) ? high - 1 : b.in(1, 4);
            p.put(side * 3, v, 1, Blocks.CHISELED_STONE_BRICKS);
            for (int y = 2; y <= h; y++) p.put(side * 3, v, y, shaft());
            if (h == high - 1) for (int u = 4; u < half; u++) p.open(side * u, v, h, stone(b, h, 0.4));                                  // one rib of the vault
        }
        // the altar
        int altar = -length + 3;
        for (int u = -1; u <= 1; u++) {
            p.put(u, altar, 1, u == 0 ? Blocks.CHISELED_STONE_BRICKS : Blocks.STONE_BRICKS);
            p.put(u, altar + 1, 1, Brush.stairs(() -> Blocks.MOSSY_STONE_BRICK_STAIRS, p.ahead.getOpposite(), false));
        }
        p.put(-1, altar, 2, Dom.cold(Plan.candles(b.in(2, 4))));
        p.put(0, altar, 2, Dom.cold(CathedralBlocks.SANCTUARY_CANDLE_SHRINE.get().defaultBlockState()));
        Parish.chest(p, 0, altar - 1, 1, p.ahead.getOpposite(), great ? "parish_crypt" : "parish_cellar");
        // benches: some stand, some are firewood
        for (int v = altar + 4; v < front - 2; v += 2) for (int side = -1; side <= 1; side += 2) for (int u = 1; u < (great ? 3 : half); u++) if (b.chance(0.62)) p.open(side * u, v, 1, Brush.stairs(() -> Blocks.DARK_OAK_STAIRS, p.ahead, false));
        for (int k = 0; k < (great ? 5 : 2); k++) Parish.pot(p, b.in(-half + 1, half - 1), b.in(altar + 2, front - 1), 1);
        if (great) steeple(p, w, front, high);
        else if (b.chance(0.6)) p.open(b.in(-1, 1), 0, 1, Blocks.BELL.defaultBlockState().setValue(BellBlock.FACING, p.right));
        scatter(p, w.blow, length, great ? 26 : 14);
        p.finish();
    }

    /** A square tower before the west door, open to the sky, with half its bell floor left. */
    private static void steeple(Plan p, Shell w, int front, int high) {
        Brush b = p.b;
        for (int u = -4; u <= 4; u++) for (int v = front; v <= front + 8; v++) {
            boolean wall = Math.abs(u) == 4 || v == front || v == front + 8, edge = Math.abs(u) == 4 && (v == front || v == front + 8);
            for (int y = 17; y >= 1; y--) if (wall || y > 0) p.clear(u, v, y);
            b.footing(p.at(u, v, wall ? 0 : -1), 8, () -> stone(b, 0, 0.6));
            p.put(u, v, 0, wall ? stone(b, 0, 0.6) : flags(b));
            if (!wall) continue;
            double lee = (u * w.blow[0] + (v - front - 4) * w.blow[1]) / 5;
            int h = (int) Math.round(Math.clamp(11 + 5 * lee + 5 * (DeadZone.field(w.own, u / 3.0, v / 3.0, 9) - 0.5) + (edge ? 2 : 0), 5, 17));
            boolean door = Math.abs(u) <= 1 && (v == front || v == front + 8);
            for (int y = 1; y <= h; y++) {
                boolean opening = door && y <= (u == 0 ? 4 : 3) || y >= 9 && y <= 12 && (Math.abs(u) <= 1 && Math.abs(u) != 4 || Math.abs(v - front - 4) <= 1 && Math.abs(u) == 4) && !(y == 12 && u != 0 && v != front + 4);
                if (!opening) p.put(u, v, y, stone(b, y, 0.5));
            }
            crest(p, u, v, h + 1);
        }
        for (int u = -3; u <= 3; u++) for (int v = front + 1; v < front + 8; v++) if (u * w.blow[0] + (v - front - 4) * w.blow[1] > -0.5 && !b.chance(0.12)) p.open(u, v, 7, Plan.slab(Blocks.DARK_OAK_SLAB, true));
        for (int y = 1; y <= 7; y++) p.put(-3, front + 1, y, Plan.ladder(p.ahead));
        for (int y = 1; y <= 7; y++) if (b.isOpen(p.at(-3, front, y))) p.put(-3, front, y, stone(b, y, 0.4));
        Clutter.plaque(b, p.at(2, front + 9, 2), p.ahead, "parish.old_church");
        BlockPos box = p.at(3, front + 7, 8);
        if (b.isOpen(box) && !b.isOpen(box.below())) {
            b.force(box, Clutter.barrel(Direction.UP));
            b.stock(box, "parish_cellar");
        }
        p.open(0, front + 4, 1, Blocks.BELL.defaultBlockState().setValue(BellBlock.FACING, p.right));
    }

    // ------------------------------------------------------------------------- where the houses went
    /** The masons' yard: doorsteps, lintels and hearthstones of a whole town, squared and stacked by size, and the last block still on the hook. */
    static void yard(Plan p) {
        Brush b = p.b;
        Block[] cut = {Blocks.STONE_BRICKS, CathedralBlocks.CATHEDRAL_MOSSY_ASHLAR.get(), CathedralBlocks.SOOT_BLACKENED_ASHLAR.get(), Blocks.POLISHED_ANDESITE};
        for (int k = 0; k < 9; k++) {
            int u = -10 + k % 3 * 5 + b.in(0, 1), v = -9 + k / 3 * 4 + b.in(0, 1), wide = b.in(2, 3), high = b.in(1, 3);
            Block of = cut[b.in(0, 3)];
            for (int i = 0; i < wide; i++) for (int l = 0; l < 2; l++) for (int y = 1; y <= high - (i == wide - 1 && b.chance(0.6) ? 1 : 0); y++) {
                BlockPos q = p.at(u + i, v + l, 0);
                int g = b.ground(q.getX(), q.getZ(), NONE);
                if (y == 1 && g != NONE && Math.abs(g - q.getY()) < 6) b.footing(q, 5, () -> stone(b, 0, 0.5));
                p.open(u + i, v + l, y, of);
            }
        }
        for (int u = 4; u <= 6; u++) for (int v = -4; v <= -2; v++) {
            b.footing(p.at(u, v, 0), 6, () -> stone(b, 0, 0.4));
            p.put(u, v, 0, Blocks.COBBLESTONE);
        }
        Clutter.crane(p, 5, -3, 1, 9, 5);
        // the shed where they drew and quarrelled
        House h = new House(p, Abbey.COTTAGE.ruined(0.35)).wing(5, 4, 11, 10, 1).raise();
        h.door(5 + 3, 10).windows(0.8);
        Clutter.lectern(b, p.at(8, 7, 1), p.ahead, "stone");
        h.keep(8, 7, 1, p.get(8, 7, 1));
        h.furnish(House.Room.WORKSHOP, 0, 6, 5, 10, 9, "parish_cellar").weather();
        Clutter.plaque(b, p.at(7, 11, 2), p.ahead, "parish.yard");
        // a mourner who was never finished, on the block he was to come out of
        p.put(-2, 6, 1, CathedralBlocks.SOOT_BLACKENED_ASHLAR);
        p.put(-2, 6, 2, CathedralBlocks.SOOT_BLACKENED_ASHLAR);
        p.put(-3, 6, 1, Blocks.SPRUCE_FENCE);
        p.put(-3, 6, 2, Plan.slab(Blocks.SPRUCE_SLAB, true));
        p.put(-5, 7, 1, CathedralBlocks.SOOT_BLACKENED_ASHLAR);
        Dom.figure(b, p.at(-5, 7, 2), p.ahead);
        Clutter.cart(p, 1, 9, 1, false);
        for (int l = 0; l <= 2; l++) p.put(1, 9 - l, 3, Blocks.STONE_BRICKS);
        stand(p, -9, 7);
        Parish.pot(p, 0, 1, 1);
        for (int k = 0; k < 14; k++) put(p, b.in(-11, 11), b.in(-10, 10), b.chance(0.6) ? rubble(b) : Plan.slab(Blocks.POLISHED_ANDESITE_SLAB, false));
        p.finish();
    }

    /** A pointed window frame laid out flat on the ground, to see whether it fits. */
    private static void stand(Plan p, int u, int v) {
        for (int k = 0; k <= 4; k++) {
            put(p, u, v - k, Plan.slab(CathedralBlocks.CATHEDRAL_MOSSY_ASHLAR_SLAB, false));
            put(p, u + 4, v - k, Plan.slab(CathedralBlocks.CATHEDRAL_MOSSY_ASHLAR_SLAB, false));
        }
        for (int[] q : new int[][] {{1, 1}, {3, 1}, {2, 2}}) put(p, u + q[0], v + q[1], Plan.slab(CathedralBlocks.CATHEDRAL_MOSSY_ASHLAR_SLAB, false));
    }
}
