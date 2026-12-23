package dev.frostbound.tale.world;

import dev.frostbound.tale.ArchiveBlocks;
import dev.frostbound.tale.CathedralBlocks;
import dev.frostbound.tale.CathedralBlocks.Glass;
import dev.frostbound.tale.StarBlocks;
import dev.frostbound.worldgen.FrostboundBiomes;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The abbey in the glade. The cathedral stands in the middle of it; round it lies everything that some forty people needed to keep a great church and a small
 * valley company: a gatehouse with a wall, a processional way, cloister, refectory, scriptorium, a hostel, a graveyard, and the sexton's cottage, whose
 * hearth is still warm.
 */
final class Abbey {
    private static final int NONE = Settlement.NONE;
    private static final Supplier<? extends Block> ASHLAR = CathedralBlocks.CATHEDRAL_MOSSY_ASHLAR, STAIRS = CathedralBlocks.CATHEDRAL_MOSSY_ASHLAR_STAIRS, SLAB = CathedralBlocks.CATHEDRAL_MOSSY_ASHLAR_SLAB,
        WALL = CathedralBlocks.CATHEDRAL_MOSSY_ASHLAR_WALL, PILLAR = CathedralBlocks.CARVED_GOTHIC_PILLAR, SHRINE = CathedralBlocks.SANCTUARY_CANDLE_SHRINE;
    private static final Function<Brush, BlockState> STONE = Cathedral::stone;
    private static final House.Style ABBEY = new House.Style(STONE, STONE, PILLAR, () -> Blocks.DARK_OAK_PLANKS, () -> Blocks.DARK_OAK_STAIRS, () -> Blocks.DARK_OAK_SLAB, () -> Blocks.DARK_OAK_FENCE,
        () -> Blocks.DEEPSLATE_TILE_STAIRS, () -> Blocks.DEEPSLATE_TILE_SLAB, () -> Blocks.DEEPSLATE_TILES, () -> Blocks.DARK_OAK_DOOR, () -> Blocks.DARK_OAK_TRAPDOOR, () -> Blocks.LANTERN, 0.55);
    private static final House.Style COTTAGE = new House.Style(STONE, b -> (b.chance(0.9) ? Blocks.CALCITE : Blocks.DIORITE).defaultBlockState(), () -> Blocks.DARK_OAK_LOG, () -> Blocks.SPRUCE_PLANKS,
        () -> Blocks.SPRUCE_STAIRS, () -> Blocks.SPRUCE_SLAB, () -> Blocks.SPRUCE_FENCE, () -> Blocks.DARK_OAK_STAIRS, () -> Blocks.DARK_OAK_SLAB, () -> Blocks.DARK_OAK_PLANKS, () -> Blocks.DARK_OAK_DOOR,
        () -> Blocks.DARK_OAK_TRAPDOOR, () -> Blocks.LANTERN, 0.04);

    static final Settlement.Kind ABBEY_SITE = new Settlement.Kind(FrostboundBiomes.STAINED_GLASS_CATHEDRAL_GLADE, 272, 76, 30, 1.0, 9011, (land, x, z, seed) -> {
        int low = 999, high = -999;
        for (int dx = -40; dx <= 40; dx += 20) for (int dz = -40; dz <= 40; dz += 20) {
            int y = land.height(x + dx, z + dz);
            low = Math.min(low, y);
            high = Math.max(high, y);
        }
        if (low < 64 || high - low > 13) return null;
        Direction front = Direction.from2DDataValue((int) (seed >>> 20 & 3));
        return new Settlement.Site(new BlockPos((x & ~15) + 8, land.height(x, z), (z & ~15) + 8), front, new int[0], seed);
    });

    private interface Part {
        void build(Plan p, Brush b, Settlement.Site s);
    }

    /** Where a part has its middle, seen from the crossing of the church: u to the right of who comes in by the gate, v toward the gate. */
    private record Lot(int u, int v, Part part) {}

    private static final Lot[] LOTS = {
        new Lot(0, 0, (p, b, s) -> Cathedral.nave(b, s.front().getOpposite())),
        new Lot(-20, 27, Abbey::belfry), new Lot(-25, -4, Abbey::cloister), new Lot(-25, -24, Abbey::refectory), new Lot(-46, -4, Abbey::scriptorium), new Lot(-46, 20, Abbey::garden),
        new Lot(27, 2, Abbey::graves), new Lot(27, -22, Abbey::graves), new Lot(30, 26, Abbey::sexton), new Lot(8, 34, Abbey::hostel), new Lot(0, 50, Abbey::gatehouse),
        new Lot(-22, 50, Abbey::wall), new Lot(22, 50, Abbey::wall), new Lot(-44, 48, Abbey::wall), new Lot(44, 48, Abbey::wall), new Lot(48, 4, Abbey::mausoleum)};

    private Abbey() {}

    static Settlement.Site near(Brush b, int x, int z) {
        return Settlement.near(b.level(), ABBEY_SITE, x, z);
    }

    /** True inside the walls, where no old fir may stand in the way. */
    static boolean covers(Brush b, BlockPos at) {
        Settlement.Site s = near(b, at.getX(), at.getZ());
        if (s == null) return false;
        int u = s.u(at.getX(), at.getZ()), v = s.v(at.getX(), at.getZ());
        for (Lot l : LOTS) if (Math.abs(u - l.u) <= 12 && Math.abs(v - l.v) <= 12) return true;
        return Math.abs(u) <= 4 && v > 0 && v < 72 || Math.abs(u) < 14 && Math.abs(v) < 24;
    }

    static boolean parts(Brush b) {
        int x0 = b.at().getX() & ~15, z0 = b.at().getZ() & ~15;
        Settlement.Site s = near(b, x0 + 8, z0 + 8);
        if (s == null) return false;
        for (Lot l : LOTS) {
            BlockPos q = s.at(l.u, l.v, s.heart().getY());
            if ((q.getX() & ~15) != x0 || (q.getZ() & ~15) != z0) continue;
            int y = b.ground(q.getX(), q.getZ(), NONE);
            if (y == NONE || Math.abs(y - s.heart().getY()) > 12) continue;
            Brush here = new Brush(b.level(), b.random(), q.atY(y));
            Plan p = new Plan(here, here.at(), s.front());
            l.part.build(p, here, s);
            p.finish();
        }
        return true;
    }

    // ------------------------------------------------------------------------- the way in
    /** Flagstones from the woods through the gate to the west door, with lamps and shrines on both sides. Follows the ground. */
    static boolean way(Brush b) {
        int x0 = b.at().getX() & ~15, z0 = b.at().getZ() & ~15;
        Settlement.Site s = near(b, x0 + 8, z0 + 8);
        if (s == null) return false;
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) {
            int u = s.u(x, z), v = s.v(x, z);
            boolean main = v >= 20 && v <= 74 && Math.abs(u + Math.round(1.6 * Math.sin(v * 0.13))) <= 2, side = v >= 24 && v <= 26 && u > -44 && u < 26 || Math.abs(u + 36) <= 1 && v > -20 && v < 24;
            if (!main && !side) continue;
            int y = b.ground(x, z, NONE);
            if (y == NONE || b.get(new BlockPos(x, y, z)).is(ASHLAR.get())) continue;
            BlockPos q = new BlockPos(x, y, z);
            if (b.chance(main ? 0.9 : 0.7)) b.force(q, (b.chance(0.72) ? ArchiveBlocks.SNOW_DUSTED_FLAGSTONE.get() : b.chance(0.6) ? Blocks.MOSSY_COBBLESTONE : Blocks.MOSS_BLOCK).defaultBlockState());
            if (!b.get(q.above()).isAir()) b.force(q.above(), Brush.AIR);
        }
        for (int v = 24; v <= 72; v += 8) for (int side = -1; side <= 1; side += 2) {
            BlockPos q = s.at(side * 4, v, 0);
            if ((q.getX() & ~15) != x0 || (q.getZ() & ~15) != z0) continue;
            int y = b.ground(q.getX(), q.getZ(), NONE);
            if (y == NONE || !b.isOpen(q.atY(y + 1))) continue;
            if (v / 8 % 2 == 0) {
                b.force(q.atY(y + 1), PILLAR.get().defaultBlockState());
                b.force(q.atY(y + 2), WALL.get().defaultBlockState());
                b.force(q.atY(y + 3), Blocks.LANTERN.defaultBlockState());
            } else b.force(q.atY(y + 1), SHRINE.get().defaultBlockState());
        }
        return true;
    }

    /** Levels a piece of ground for something to stand on. */
    private static void level(Plan p, int u0, int v0, int u1, int v1, Function<Brush, BlockState> floor, int high) {
        Brush b = p.b;
        for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) {
            for (int y = high; y >= 1; y--) p.clear(u, v, y);
            p.put(u, v, 0, floor.apply(b));
            b.footing(p.at(u, v, -1), 9, () -> STONE.apply(b));
        }
    }

    private static BlockState paving(Brush b) {
        return (b.chance(0.62) ? ArchiveBlocks.SNOW_DUSTED_FLAGSTONE.get() : b.chance(0.5) ? Blocks.MOSSY_COBBLESTONE : b.chance(0.5) ? Blocks.MOSS_BLOCK : Blocks.PODZOL).defaultBlockState();
    }

    private static BlockState turf(Brush b) {
        return (b.chance(0.45) ? Blocks.GRASS_BLOCK : b.chance(0.5) ? Blocks.MOSS_BLOCK : b.chance(0.5) ? Blocks.PODZOL : Blocks.SNOW_BLOCK).defaultBlockState();
    }

    /** Two round-shouldered towers and an arch between them; the leaves of the gate lie in the snow. */
    private static void gatehouse(Plan p, Brush b, Settlement.Site s) {
        for (int side = -1; side <= 1; side += 2) {
            int h = b.in(9, 13);
            for (int u = 4; u <= 8; u++) for (int v = -3; v <= 3; v++) {
                boolean cut = (u == 4 || u == 8) && Math.abs(v) == 3, shell = u == 4 || u == 8 || Math.abs(v) == 3;
                if (cut) continue;
                b.footing(p.at(side * u, v, 0), 9, () -> STONE.apply(b));
                int top = h - (b.chance(0.4) ? b.in(0, 3) : 0);
                for (int y = 1; y <= top; y++) p.put(side * u, v, y, shell ? STONE.apply(b) : y == 1 || y == 6 ? Blocks.DARK_OAK_PLANKS.defaultBlockState() : Brush.AIR);
                if (shell && (u + v) % 2 == 0) p.put(side * u, v, top + 1, ASHLAR);                         // battlements
            }
            for (int y = 2; y <= 3; y++) p.put(side * 4, 0, y, Brush.AIR);
            for (int y = 2; y <= 6; y++) p.put(side * 5, 2, y, Plan.ladder(p.ahead.getOpposite()));
            p.put(side * 6, 3, 8, CathedralBlocks.STAINED.get(side > 0 ? Glass.RUBY : Glass.SAPPHIRE));
            p.put(side * 7, -1, 2, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, side > 0 ? p.right.getOpposite() : p.right));
            b.stock(p.at(side * 7, -1, 2), "abbey_store");
            p.open(side * 7, 1, 2, Clutter.barrel(Direction.UP));
            b.hang(p.at(side * 3, 3, 5), 1, () -> Blocks.LANTERN);
        }
        for (int u = -3; u <= 3; u++) for (int v = -1; v <= 1; v++) {
            int arch = 5 + (int) Math.round(Cathedral.pointed(u, 3.6, 4));
            for (int y = 1; y < arch; y++) p.clear(u, v, y);
            for (int y = arch; y <= 11 - (b.chance(0.3) ? 1 : 0); y++) p.put(u, v, y, STONE.apply(b));
            if (v == 0 && b.chance(0.6)) p.put(u, v, 12, WALL);
        }
        for (int l = 0; l < 4; l++) for (int w = 0; w < 3; w++) if (b.chance(0.85)) p.open(-5 + w, 5 + l, 1, Plan.slab(Blocks.DARK_OAK_SLAB, false));
        Clutter.plaque(b, p.at(4, 4, 3), p.ahead, "abbey.gate");
        Cathedral.ivy(b, p.at(-6, 4, b.in(5, 9)), p.ahead.getOpposite(), 6);
        Cathedral.ivy(b, p.at(7, 4, b.in(5, 9)), p.ahead.getOpposite(), 7);
        Clutter.cart(p, 1, 8, 1, true);
    }

    /** A length of the abbey wall, with a breach where a fir has pushed through. */
    private static void wall(Plan p, Brush b, Settlement.Site s) {
        int gap = b.in(-8, 8);
        for (int u = -13; u <= 13; u++) {
            BlockPos q = p.at(u, 0, 0);
            int y = b.ground(q.getX(), q.getZ(), NONE);
            if (y == NONE) continue;
            int h = Math.max(1, 4 - Math.max(0, 4 - Math.abs(u - gap))) + (u % 6 == 0 ? 1 : 0);
            for (int k = 0; k <= h; k++) b.force(q.atY(y + k), u % 6 == 0 && k > 0 ? PILLAR.get().defaultBlockState() : STONE.apply(b));
            if (h > 3) b.force(q.atY(y + h + 1), Plan.slab(SLAB, false));
            if (b.chance(0.4)) Cathedral.ivy(b, q.atY(y + h).relative(p.ahead), p.ahead.getOpposite(), b.in(2, 4));
            if (b.chance(0.12)) Cathedral.rose(b, q.atY(y + 1).relative(p.ahead.getOpposite()));
        }
        BlockPos foot = p.at(gap, 0, 0);
        int y = b.ground(foot.getX(), foot.getZ(), NONE);
        if (y != NONE) Firs.dark(new Brush(b.level(), b.random(), foot.atY(y)));
    }

    // ------------------------------------------------------------------------- beside the church
    /** The bell tower fell the night the bell rang by itself: a stump, a line of masonry through the trees, and the bell. */
    private static void belfry(Plan p, Brush b, Settlement.Site s) {
        for (int u = -4; u <= 4; u++) for (int v = -4; v <= 4; v++) {
            boolean shell = Math.max(Math.abs(u), Math.abs(v)) == 4;
            b.footing(p.at(u, v, 0), 9, () -> STONE.apply(b));
            int h = shell ? 7 + (int) (4 * Math.sin(u * 0.8 + 1) + 3 * Math.cos(v * 0.7)) : 0;
            for (int y = 14; y > Math.max(h, 0); y--) p.clear(u, v, y);
            for (int y = 0; y <= Math.max(0, h); y++) p.put(u, v, y, y > 0 && Math.abs(u) == 4 && Math.abs(v) == 4 ? Brush.pillar(PILLAR, Direction.Axis.Y) : STONE.apply(b));
        }
        for (int y = 1; y <= 3; y++) for (int u = -1; u <= 1; u++) if (y < 3 || u == 0) p.put(u, 4, y, Brush.AIR);
        for (int k = 0; k < 9; k++) {                                                                    // a stair that ends in the air
            int[][] round = {{3, -3}, {3, -1}, {3, 1}, {3, 3}, {1, 3}, {-1, 3}, {-3, 3}, {-3, 1}, {-3, -1}};
            p.open(round[k][0], round[k][1], 1 + k, STONE.apply(b));
            p.open(round[k][0], round[k][1] - (k < 3 ? -1 : 0), 1 + k, Plan.slab(SLAB, false));
        }
        for (int l = 5; l <= 15; l++) for (int w = -3; w <= 3; w++) {                                       // where the rest of it lies
            double heap = 3.2 - Math.abs(w) * 0.9 - (l - 5) * 0.12 + b.random().nextDouble() * 1.6 - 0.8;
            BlockPos q = p.at(-l, w + (l - 5) / 4, 0);
            int y = b.ground(q.getX(), q.getZ(), NONE);
            if (y == NONE || Math.abs(y - p.o.getY()) > 6) continue;
            for (int k = 1; k <= heap; k++) b.open(q.atY(y + k), b.chance(0.12) ? Brush.pillar(PILLAR, p.right.getAxis()) : STONE.apply(b));
            if (heap > 0 && b.chance(0.3)) b.open(q.atY(y + Math.max(1, (int) heap + 1)), b.chance(0.5) ? Brush.stairs(STAIRS, b.side(), false) : Plan.slab(SLAB, false));
        }
        int bu = -12, bv = 6;                                                                              // the bell itself, on its side, half sunk
        BlockPos c = p.at(bu, bv, 0);
        int g = b.ground(c.getX(), c.getZ(), p.o.getY());
        BlockState brass = StarBlocks.WEATHERED_BRASS_BLOCK.get().defaultBlockState();
        for (int x = -2; x <= 3; x++) for (int y = -1; y <= 4; y++) for (int z = -3; z <= 3; z++) {
            double r = x == 3 ? 2.9 : x >= 1 ? 2.3 : x == 0 ? 2.1 : x == -1 ? 1.6 : 0.9, d = Math.hypot(y - 1.4, z);
            if (d <= r && (d > r - 1.05 || x == -2)) b.force(c.atY(g).relative(p.right.getOpposite(), -x).relative(p.ahead, z).above(y), brass);
            else if (d <= r) b.force(c.atY(g).relative(p.right.getOpposite(), -x).relative(p.ahead, z).above(y), y < 0 ? Blocks.SNOW_BLOCK.defaultBlockState() : Brush.AIR);
        }
        Clutter.sign(b, p.at(2, 6, 1), p.ahead, "abbey.bell");
    }

    /** Four walks with pointed arches round a garden. The roof of one of them has come down. */
    private static void cloister(Plan p, Brush b, Settlement.Site s) {
        int half = 9, down = b.in(0, 3);
        level(p, -half, -half, half, half, Abbey::turf, 9);
        for (int u = -half; u <= half; u++) for (int v = -half; v <= half; v++) {
            int d = Math.max(Math.abs(u), Math.abs(v)), side = d == Math.abs(u) ? u > 0 ? 0 : 1 : v > 0 ? 2 : 3, along = d == Math.abs(u) ? v : u;
            if (d >= half - 3) p.put(u, v, 0, paving(b));
            boolean fallen = side == down && Math.abs(along) < 7;
            if (d == half) {                                                                              // the outer wall
                int h = fallen ? b.in(1, 3) : 4;
                boolean door = Math.abs(along) <= 1 && side != 3;
                for (int y = 1; y <= h; y++) if (!door || y > 3) p.put(u, v, y, STONE.apply(b));
            } else if (d == half - 3) {                                                                   // the arcade toward the garden
                boolean pier = along % 3 == 0;
                if (fallen && !pier) continue;
                int h = fallen ? b.in(1, 3) : 4;
                if (pier) for (int y = 1; y <= h; y++) p.put(u, v, y, Brush.pillar(PILLAR, Direction.Axis.Y));
                else {
                    if (along % 6 != 1 || d != Math.abs(v)) p.put(u, v, 1, Math.abs(along) <= 1 ? Brush.AIR : WALL.get().defaultBlockState());
                    p.put(u, v, 4, STONE.apply(b));
                    Direction to = d == Math.abs(u) ? Math.floorMod(along, 3) == 1 ? p.ahead.getOpposite() : p.ahead : Math.floorMod(along, 3) == 1 ? p.right.getOpposite() : p.right;
                    p.put(u, v, 3, Brush.stairs(STAIRS, to, true));
                }
            }
            if (d >= half - 3 && !fallen) {                                                                // a roof that leans on the wall
                int y = 5 + (d - half + 3) / 2;
                Direction rise = d == Math.abs(u) ? u > 0 ? p.right : p.right.getOpposite() : v > 0 ? p.ahead : p.ahead.getOpposite();
                p.put(u, v, y, (d - half + 3) % 2 == 0 ? Plan.slab(Blocks.DEEPSLATE_TILE_SLAB, false) : Brush.stairs(() -> Blocks.DEEPSLATE_TILE_STAIRS, rise, false));
                if (d == half) for (int k = 5; k < y; k++) p.put(u, v, k, STONE.apply(b));
            } else if (fallen && d >= half - 2 && d < half && b.chance(0.4)) p.open(u, v, 1, b.chance(0.5) ? STONE.apply(b) : Plan.slab(Blocks.DEEPSLATE_TILE_SLAB, false));
        }
        for (int u = -2; u <= 2; u++) for (int v = -2; v <= 2; v++) {                                       // the well in the garden
            int d = Math.max(Math.abs(u), Math.abs(v));
            if (d == 2) continue;
            if (d == 1) p.put(u, v, 1, Math.abs(u) == Math.abs(v) ? ASHLAR.get().defaultBlockState() : Plan.slab(SLAB, false));
            if (d == 1) p.put(u, v, 0, ASHLAR);
            if (d == 0) for (int y = 0; y >= -5; y--) p.put(u, v, y, y < -3 ? Blocks.WATER.defaultBlockState() : Brush.AIR);
            if (Math.abs(u) == 1 && v == 0) for (int y = 2; y <= 3; y++) p.put(u, v, y, Blocks.DARK_OAK_FENCE);
        }
        for (int u = -1; u <= 1; u++) p.put(u, 0, 4, Plan.slab(Blocks.DARK_OAK_SLAB, false));
        p.put(0, 0, 3, Brush.CHAIN);
        p.put(0, 0, 2, Brush.CHAIN);
        for (int q = 0; q < 4; q++) for (int u = 3; u <= 5; u++) for (int v = 3; v <= 5; v++) {              // four beds of herbs and roses
            int x = q % 2 == 0 ? u : -u, z = q < 2 ? v : -v;
            p.put(x, z, 0, Blocks.PODZOL);
            if (q % 2 == 0) Cathedral.rose(b, p.at(x, z, 1));
            else if (b.chance(0.8)) p.open(x, z, 1, (q == 1 ? dev.frostbound.tale.BogBlocks.HEARTH_SAGE : dev.frostbound.tale.BogBlocks.GLACIER_MINT).get().defaultBlockState());
        }
        for (int k = 0; k < 4; k++) p.open(k % 2 == 0 ? 7 : -7, k < 2 ? 7 : -7, 1, SHRINE);
        for (int k = 0; k < 10; k++) Cathedral.ivy(b, p.at(b.in(-8, 8), half + 1, 4), p.ahead.getOpposite(), b.in(2, 4));
        Clutter.lectern(b, p.at(7, 0, 1), p.right.getOpposite(), "warmth");
    }

    /** One long hall with long tables. The bowls are still on them. */
    private static void refectory(Plan p, Brush b, Settlement.Site s) {
        House h = new House(p, ABBEY).wing(-10, -5, 10, 4, 1, true, false).wing(-10, -8, -4, -3, 1).raise();
        h.door(0, 4).door(-7, -8).hearth(10, 0, false).windows(1.0);
        for (int row = 0; row < 2; row++) for (int u = -7; u <= 7; u++) {
            int v = row == 0 ? -2 : 1;
            if (u == 0) continue;
            h.keep(u, v, 1, Math.abs(u) % 6 == 1 ? Blocks.DARK_OAK_FENCE.defaultBlockState() : Brush.AIR);
            p.put(u, v, 2, Plan.slab(Blocks.DARK_OAK_SLAB, false));
            if (b.chance(0.4)) p.put(u, v, 3, b.chance(0.5) ? Plan.candles(b.in(1, 3)) : Blocks.FLOWER_POT.defaultBlockState());
            for (int side = -1; side <= 1; side += 2) if (b.chance(0.75)) h.keep(u, v + side, 1, Brush.stairs(() -> Blocks.DARK_OAK_STAIRS, side > 0 ? p.ahead : p.ahead.getOpposite(), false));
        }
        h.furnish(House.Room.KITCHEN, 0, -9, -7, -5, -4, "abbey_store").furnish(House.Room.STORE, 0, 6, -4, 9, 3, null);
        h.weather().weather();
        Clutter.plaque(b, p.at(2, 5, 2), p.ahead, "abbey.supper");
    }

    /** Desks under tall windows, each with the page it was left at. */
    private static void scriptorium(Plan p, Brush b, Settlement.Site s) {
        House h = new House(p, ABBEY.ruined(0.3)).wing(-6, -7, 5, 5, 2).wing(2, 1, 8, 7, 1).raise();
        h.door(-1, 5).door(5, 7).ladder(-6, -3, 0).windows(1.0);
        for (int k = 0; k < 6; k++) {
            int u = -3 + k % 3 * 3, v = k < 3 ? -4 : 0;
            Clutter.lectern(b, p.at(u, v, 1), p.ahead, new String[] {"king", "clouds", "pact", "vaults", "elegy", "herbs"}[k]);
            h.keep(u, v, 1, p.get(u, v, 1)).keep(u, v + 1, 1, Brush.stairs(() -> Blocks.DARK_OAK_STAIRS, p.ahead, false)).keep(u + 1, v, 1, Blocks.DARK_OAK_PLANKS.defaultBlockState()).keep(u + 1, v, 2, Plan.candles(b.in(1, 3)));
        }
        h.furnish(House.Room.STUDY, 0, -5, -6, 4, 4, "archive_cache").furnish(House.Room.BUNKS, 1, -5, -6, 4, 4, "abbey_store").furnish(House.Room.STORE, 0, 3, 2, 7, 6, null).weather();
        Clutter.plaque(b, p.at(1, 6, 2), p.ahead, "abbey.silence");
    }

    /** Beds of what the kitchen and the sick needed, hives of straw, and a pond that has frozen over. */
    private static void garden(Plan p, Brush b, Settlement.Site s) {
        level(p, -8, -7, 8, 7, Abbey::turf, 8);
        for (int u = -8; u <= 8; u++) for (int v = -7; v <= 7; v++) {
            boolean rim = Math.abs(u) == 8 || Math.abs(v) == 7;
            if (rim && !(u == 0 && v == 7) && b.chance(0.85)) p.put(u, v, 1, Blocks.DARK_OAK_FENCE);
            if (rim || Math.hypot(u - 4, (v + 2) * 1.3) < 3.4) {
                if (!rim) p.put(u, v, 0, Math.hypot(u - 4, (v + 2) * 1.3) > 2.6 ? ASHLAR.get() : Blocks.ICE);
                continue;
            }
            if (u < 0 && v < 5 && Math.floorMod(v, 3) != 2 && u > -8 && u != -4) {                          // rows
                p.put(u, v, 0, Blocks.PODZOL);
                Block herb = Math.floorDiv(v, 3) % 2 == 0 ? dev.frostbound.tale.BogBlocks.HEARTH_SAGE.get() : dev.frostbound.tale.BogBlocks.EMBER_THYME.get();
                if (b.chance(0.7)) p.open(u, v, 1, herb);
            }
        }
        for (int k = 0; k < 3; k++) {
            p.put(2 + k * 2, 5, 1, Blocks.SPRUCE_FENCE);
            p.put(2 + k * 2, 5, 2, Blocks.BEE_NEST);
        }
        for (int k = 0; k < 2; k++) {
            BlockPos foot = p.at(-6 + k * 5, 6 - k, 0);
            Firs.tiers(b, foot, 7, 2, 2, Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
            for (int y = 1; y < 7; y++) b.force(foot.above(y), Brush.pillar(() -> Blocks.SPRUCE_LOG, Direction.Axis.Y));
        }
        Clutter.sign(b, p.at(1, 6, 1), p.ahead, "abbey.garden");
        p.open(-2, 5, 1, Blocks.COMPOSTER);
    }

    /** Rows of stones, most of them with a name. Somebody has brushed the snow off a few. */
    private static void graves(Plan p, Brush b, Settlement.Site s) {
        String[] names = {"abbey.grave_1", "abbey.grave_2", "abbey.grave_3", "abbey.grave_4", "abbey.grave_5", "abbey.grave_6", "abbey.grave_7", "abbey.grave_8"};
        int k = b.in(0, 7);
        for (int u = -8; u <= 8; u += 4) for (int v = -8; v <= 6; v += 5) {
            if (b.chance(0.16)) continue;
            BlockPos q = p.at(u + b.in(0, 1), v, 0);
            int y = b.ground(q.getX(), q.getZ(), NONE);
            if (y == NONE || Math.abs(y - p.o.getY()) > 7 || !b.isOpen(q.atY(y + 1))) continue;
            Plan own = new Plan(b, q.atY(y), p.ahead);
            Clutter.grave(own, 0, 0, 1, b.chance(0.7) ? names[k++ % 8] : null);
            if (b.chance(0.25)) Cathedral.rose(b, own.at(1, 0, 1));
            own.finish();
        }
        for (int e = -10; e <= 10; e++) {
            if (Math.abs(e) <= 1) continue;
            BlockPos q = p.at(e, 9, 0);
            int y = b.ground(q.getX(), q.getZ(), NONE);
            if (y != NONE && b.chance(0.8)) b.open(q.atY(y + 1), e % 5 == 0 ? Brush.pillar(PILLAR, Direction.Axis.Y) : Blocks.IRON_BARS.defaultBlockState());
        }
    }

    private static void mausoleum(Plan p, Brush b, Settlement.Site s) {
        House h = new House(p, ABBEY.ruined(0.1)).wing(-3, -5, 3, 2, 1, false, false).raise();
        for (int y = 1; y <= 2; y++) p.put(0, 2, y, Brush.AIR);
        for (int u = -1; u <= 1; u += 2) {
            for (int y = 1; y <= 4; y++) p.put(u * 2, 3, y, Brush.pillar(PILLAR, Direction.Axis.Y));
            p.open(u * 2, 1, 1, SHRINE);
        }
        for (int v = -3; v <= -1; v++) h.keep(0, v, 1, Blocks.CHISELED_STONE_BRICKS.defaultBlockState()).keep(0, v, 2, Plan.slab(SLAB, false));
        p.put(0, -5, 2, CathedralBlocks.STAINED.get(Glass.AMETHYST));
        p.put(0, -5, 3, CathedralBlocks.STAINED.get(Glass.ROSE_MOSAIC));
        p.put(-2, -4, 1, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, p.ahead));
        b.stock(p.at(-2, -4, 1), "abbey_store");
        Clutter.plaque(b, p.at(1, 3, 2), p.ahead, "abbey.founder");
    }

    /** The one house in the glade that somebody looks after. */
    private static void sexton(Plan p, Brush b, Settlement.Site s) {
        House h = new House(p, COTTAGE).wing(-5, -4, 2, 2, 1).wing(-1, -1, 4, 5, 1).raise();
        h.door(2, 5).hearth(-5, -1, true).windows(1.0);
        Clutter.lectern(b, p.at(0, 1, 1), p.ahead, "solstice");
        h.keep(0, 1, 1, p.get(0, 1, 1));
        h.furnish(House.Room.KITCHEN, 0, -4, -3, -1, 1, null).furnish(House.Room.BUNKS, 0, 0, 0, 3, 4, "abbey_store").weather();
        Clutter.woodpile(p, -5, 4, 1, () -> Blocks.SPRUCE_LOG);
        p.open(5, 2, 1, SHRINE);
        p.open(-3, 3, 1, Clutter.barrel(Direction.UP));
        for (int k = 0; k < 3; k++) Cathedral.rose(b, p.at(5, k - 2, 1));
        Clutter.plaque(b, p.at(3, 6, 2), p.ahead, "abbey.sexton");
        Clutter.cart(p, -4, 9, 1, false);
        Clutter.snowman(p, 6, 7, 1, p.ahead);
    }

    /** Where the wedding guests were to sleep. Every bed is made. */
    private static void hostel(Plan p, Brush b, Settlement.Site s) {
        House h = new House(p, COTTAGE.ruined(0.25)).wing(4, -5, 14, 3, 2).wing(6, 1, 10, 6, 1).raise();
        h.door(8, 6).hearth(14, -1, false).ladder(4, -2, 0).windows(1.0);
        h.furnish(House.Room.TAVERN, 0, 5, -4, 13, 2, "abbey_store").furnish(House.Room.BUNKS, 1, 5, -4, 13, 2, "sailor_trunk").furnish(House.Room.BUNKS, 1, 5, -4, 13, 2, null).weather();
        Clutter.plaque(b, p.at(9, 7, 2), p.ahead, "abbey.hostel");
        p.open(12, 5, 1, Blocks.HAY_BLOCK);
        p.open(13, 5, 1, Blocks.HAY_BLOCK);
        p.open(13, 6, 1, Blocks.CAULDRON);
        for (int u = 11; u <= 14; u++) p.open(u, 7, 1, Blocks.SPRUCE_FENCE);
    }

    static BlockState across(Plan p) {
        return PILLAR.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, p.right.getAxis());
    }

    static BlockState ribbon() {
        return Blocks.CARPET.pick(DyeColor.WHITE).defaultBlockState();
    }
}
