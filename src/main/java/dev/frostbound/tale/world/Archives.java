package dev.frostbound.tale.world;

import dev.frostbound.entity.ModEntities;
import dev.frostbound.tale.ArchiveBlocks;
import dev.frostbound.tale.StorybookPageBlock;
import dev.frostbound.tale.LoreBooks;
import dev.frostbound.tale.TomesBlock;
import dev.frostbound.worldgen.feature.CanyonWalls;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The landmarks of the Sunken Frost-Archives: a library without a roof that a spruce wood has grown through. */
final class Archives {
    private static final Supplier<? extends Block> SHELF = ArchiveBlocks.FROSTED_BOOKSHELF, MOSSY_SHELF = ArchiveBlocks.MOSSY_ARCHIVE_BOOKSHELF, PAGE = ArchiveBlocks.INSCRIBED_STORYBOOK_BLOCK,
            LAMP = ArchiveBlocks.ARCHIVE_BRASS_LANTERN;
    private static final int NONE = Integer.MIN_VALUE;

    private Archives() {}

    private static BlockState stone(Brush b) {
        int k = b.random().nextInt(20);
        return (k < 11 ? Blocks.MOSSY_STONE_BRICKS : k < 16 ? Blocks.MOSSY_COBBLESTONE : k < 18 ? Blocks.STONE_BRICKS : Blocks.CRACKED_STONE_BRICKS).defaultBlockState();
    }

    private static BlockState tomes(Brush b) {
        return ArchiveBlocks.STACKED_TOMES.get().defaultBlockState().setValue(TomesBlock.BOOKS, b.in(1, 4)).setValue(TomesBlock.FACING, b.side());
    }

    private static boolean shelf(BlockState s) {
        return s.is(SHELF.get()) || s.is(MOSSY_SHELF.get());
    }

    private static boolean shelvesNear(Brush b, int radius) {
        return b.near(SHELF, radius, 0, 6, 3) || b.near(MOSSY_SHELF, radius, 0, 6, 3);
    }

    /** Whether a library tree stands where a long wall would run into it: nothing else has a trunk this thick. */
    private static boolean treeNear(Brush b) {
        for (int x = -15; x <= 15; x += 3) for (int z = -15; z <= 15; z += 3) {
            BlockPos q = b.at().offset(x, 4, z);
            if (!b.reach(q) || !b.is(q, () -> Blocks.SPRUCE_LOG)) continue;
            int round = 0;
            for (Direction d : Direction.Plane.HORIZONTAL) if (b.is(q.relative(d), () -> Blocks.SPRUCE_LOG)) round++;
            if (round >= 3) return true;
        }
        return false;
    }

    /** Looks at every block: the ring of shelves round an enchanting table slips through a wider mesh. */
    static boolean near(Brush b, int radius) {
        return b.near(SHELF, radius, 0, 6, 1) || b.near(MOSSY_SHELF, radius, 0, 6, 1);
    }

    private static void lectern(Plan p, int u, int v, int y, Direction reader) {
        p.put(u, v, y, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, reader).setValue(LecternBlock.HAS_BOOK, true));
        if (p.b.reach(p.at(u, v, y)) && p.b.level().getBlockEntity(p.at(u, v, y)) instanceof LecternBlockEntity lectern) lectern.setBook(LoreBooks.any(p.b.random()));
    }

    // ------------------------------------------------------------------------- walls of shelves
    /** One wing of a ruin: thick mossy piers with bays of shelves between them, which can be read from both sides. It crumbles toward the far end. */
    private static void wing(Plan p, int bays, int high) {
        Brush b = p.b;
        int v = 0;
        for (int k = 0; k <= bays; k++) {
            int top = Math.max(2, high + b.in(0, 1) - (k == bays ? b.in(1, 3) : k == bays - 1 ? b.in(0, 1) : 0));
            pier(p, v, top);
            v += 2;
            if (k == bays) break;
            int wide = b.in(3, 4), h = Math.max(3, high - (k == bays - 1 ? b.in(0, 2) : b.in(0, 1)));
            bay(p, v, wide, h, k > 0 && b.chance(0.25));
            v += wide;
        }
    }

    private static void pier(Plan p, int v, int top) {
        Brush b = p.b;
        for (int u = -1; u <= 1; u++) for (int d = 0; d < 2; d++) {
            b.footing(p.at(u, v + d, 0), 6, () -> stone(b));
            int h = top - (b.chance(0.3) ? 1 : 0);
            for (int y = 1; y <= h; y++) p.put(u, v + d, y, stone(b));
            if (b.chance(0.25)) p.put(u, v + d, h + 1, Plan.slab(Blocks.MOSSY_STONE_BRICK_SLAB, false));
            p.snow(u, v + d, h + 1, 1);
        }
    }

    private static void bay(Plan p, int v0, int wide, int h, boolean arch) {
        Brush b = p.b;
        Supplier<? extends Block> books = b.chance(0.65) ? SHELF : MOSSY_SHELF;
        boolean low = b.chance(0.5);
        for (int d = 0; d < wide; d++) {
            int v = v0 + d;
            b.footing(p.at(0, v, 0), 6, () -> stone(b));
            boolean end = d == 0 || d == wide - 1;
            if (arch) {
                for (int y = 1; y < h; y++) p.clear(0, v, y);
                if (end) for (int u = -1; u <= 1; u++) p.put(u, v, h - 1, Brush.stairs(() -> Blocks.MOSSY_STONE_BRICK_STAIRS, d == 0 ? p.ahead.getOpposite() : p.ahead, true));
            } else {
                for (int y = 1; y < h; y++) p.put(0, v, y, y == 1 && low ? stone(b) : b.chance(0.05) ? Blocks.SPRUCE_PLANKS.defaultBlockState() : books.get().defaultBlockState());
                if (low) for (int u = -1; u <= 1; u += 2) {                                             // a ledge in front of the books
                    if (b.chance(0.6)) p.open(u, v, 1, b.chance(0.6) ? Plan.slab(Blocks.MOSSY_STONE_BRICK_SLAB, false) : stone(b));
                    if (p.get(u, v, 1).canOcclude() && b.chance(0.5)) p.open(u, v, 2, b.chance(0.7) ? tomes(b) : Plan.candles(b.in(2, 4)));
                } else if (b.chance(0.3)) {
                    p.open(b.any(-1, 1), v, 1, tomes(b));
                }
            }
            for (int u = -1; u <= 1; u++) {                                                             // the lintel, with ice below
                if (b.chance(0.93) || u == 0) p.put(u, v, h, stone(b));
                if (b.chance(0.3)) p.put(u, v, h + 1, b.chance(0.5) ? stone(b) : Plan.slab(Blocks.MOSSY_STONE_BRICK_SLAB, false));
                p.snow(u, v, h + 1, h);
                if (u != 0 && b.chance(0.62)) b.icicle(p.at(u, v, h - 1), b.in(1, 3));
            }
        }
        if (arch || b.chance(0.4)) b.hang(p.at(arch ? 0 : b.any(-1, 1), v0 + wide / 2, h - 1), arch ? 1 : 0, LAMP);
    }

    /** A length of wall that still stands among the trees. Some hide a barrel where the stones are cracked. */
    static boolean ruin(Brush b) {
        if (b.unevenness(6) > 5 || shelvesNear(b, 9) || treeNear(b)) return false;
        int bays = b.in(1, 3);
        Plan p = new Plan(b, b.at().relative(Direction.NORTH, 0), b.side());
        Plan wall = new Plan(b, p.at(0, -bays * 3 - 1, 0), p.ahead);
        wing(wall, bays, b.in(4, 7));
        if (b.chance(0.35)) hoard(wall, 0);
        wall.finish();
        return true;
    }

    /** Behind cracked bricks in the foot of a pier. */
    private static void hoard(Plan p, int v) {
        p.put(0, v, 1, Clutter.barrel(p.right));                                                          // the pier stands on it, so a chest would never open
        p.b.stock(p.at(0, v, 1), "archive_cache");
        p.put(1, v, 1, Blocks.CRACKED_STONE_BRICKS);
        p.put(1, v + 1, 1, Blocks.CRACKED_STONE_BRICKS);
        p.put(0, v, 2, stone(p.b));
    }

    /** Three wings round a paved court with a lectern, candles and books left out in the snow. */
    static boolean court(Brush b) {
        if (b.unevenness(7) > 5 || shelvesNear(b, 11)) return false;
        Direction out = lowest(b, 8);
        Plan p = new Plan(b, b.at(), out);
        int half = 6, high = b.in(5, 7);
        for (int u = -half + 1; u < half; u++) for (int v = -5; v <= 6; v++) {
            BlockPos q = p.at(u, v, 0);
            int y = b.ground(q.getX(), q.getZ(), NONE);
            if (y == NONE || Math.abs(y - p.o.getY()) > 5) continue;
            for (int k = Math.max(y, p.o.getY()); k > p.o.getY(); k--) p.set(q.atY(k), Brush.AIR);
            if (y < p.o.getY() && v < 5) b.footing(q.below(), 6, () -> stone(b));
            if (y >= p.o.getY() || v < 5) {
                int kind = Math.floorMod(q.getX() / 2 * 7 + q.getZ() / 2 * 13, 9);
                p.set(q, (kind < 4 ? ArchiveBlocks.SNOW_DUSTED_FLAGSTONE.get() : kind < 7 ? Blocks.MOSSY_COBBLESTONE : Blocks.SNOW_BLOCK).defaultBlockState());
            }
            for (int k = 1; k <= 6; k++) if (b.isOpen(p.at(u, v, k))) p.clear(u, v, k);
            if (b.chance(0.12)) p.open(u, v, 1, tomes(b));
            else if (b.chance(0.35)) b.snow(p.at(u, v, 0));
        }
        wing(new Plan(b, p.at(half, -7, 0), p.right.getOpposite()), 2, high);                       // the back
        wing(new Plan(b, p.at(-half, -5, 0), out), b.in(1, 2), high - b.in(0, 1));
        wing(new Plan(b, p.at(half, -5, 0), out), b.in(1, 2), high - b.in(0, 2));
        lectern(p, 0, -2, 1, out);
        for (int side = -1; side <= 1; side += 2) {
            p.put(side * 2, -3, 1, stone(b));
            p.put(side * 2, -3, 2, Plan.candles(b.in(2, 4)));
        }
        p.put(b.any(-1, 1), -3, 1, tomes(b));
        for (int side = -1; side <= 1; side += 2) p.put(side, -2, 1, Blocks.CARPET.pick(net.minecraft.world.item.DyeColor.RED));
        p.put(0, -1, 1, Blocks.CARPET.pick(net.minecraft.world.item.DyeColor.RED));
        if (b.chance(0.4)) {
            p.put(-half + 2, -5, 1, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, out));
            b.stock(p.at(-half + 2, -5, 1), "archive_cache");
        }
        p.finish();
        return true;
    }

    private static Direction lowest(Brush b, int far) {
        Direction out = b.side();
        int best = Integer.MAX_VALUE;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int y = b.ground(b.at().getX() + d.getStepX() * far, b.at().getZ() + d.getStepZ() * far, b.at().getY());
            if (y < best) {
                best = y;
                out = d;
            }
        }
        return out;
    }

    /** Shelves let into a cliff between piers, and a timber walk along the upper ones. */
    static boolean cliff(Brush b) {
        CanyonWalls.Spot s = CanyonWalls.find(b.level(), b.random(), b.at(), 5, 40);
        if (s == null) return false;
        int half = b.in(7, 11), low = s.foot() + 1, deck = s.foot() + (s.height() >= 7 ? b.in(4, 5) : 4);
        int[] face = Catwalk.faces(b, s.open(), s.out(), half, low + 1);
        Direction along = s.out().getClockWise();
        int seen = 0;
        for (int f : face) if (f != NONE) seen++;
        if (seen < 7) return false;
        int shift = b.random().nextInt(5);
        for (int i = 0; i < face.length; i++) {
            if (face[i] == NONE) continue;
            BlockPos column = s.open().relative(along, i - half).relative(s.out(), face[i]).atY(low);
            int rim = b.ground(column.getX(), column.getZ(), NONE), foot = b.ground(column.getX() + s.out().getStepX(), column.getZ() + s.out().getStepZ(), NONE);
            if (rim == NONE || foot == NONE || rim - foot < 3) continue;
            int slot = Math.floorMod(i + shift, 5), top = Math.min(rim, foot + 10);
            if (slot == 0) {
                for (int y = foot; y <= top; y++) b.force(column.atY(y), stone(b));
                for (int y = foot + 1; y <= top - b.in(0, 1); y++) b.force(column.relative(s.out()).atY(y), stone(b));
            } else {
                boolean mossy = Math.floorMod((i + shift) / 5 + low, 3) == 0;
                for (int y = foot + 1; y < top; y++) b.force(column.atY(y), y == deck ? Blocks.SPRUCE_PLANKS.defaultBlockState() : (mossy ? MOSSY_SHELF : SHELF).get().defaultBlockState());
                b.force(column.atY(top), stone(b));
                if (top - foot >= 4 && b.chance(0.8)) {
                    b.open(column.relative(s.out()).atY(top), Brush.stairs(() -> Blocks.MOSSY_STONE_BRICK_STAIRS, s.out().getOpposite(), true));
                    if (top - 1 != deck && b.chance(0.6)) b.icicle(column.relative(s.out()).atY(top - 1), b.in(1, 2));
                }
                if (b.chance(0.2)) b.open(column.relative(s.out()).atY(foot + 1), tomes(b));
            }
            b.snow(column.atY(rim));
        }
        if (s.height() >= 6) {
            int[] above = Catwalk.faces(b, s.open(), s.out(), half, deck);
            Catwalk.along(b, s.open(), s.out(), above, deck, Catwalk.SPRUCE, 12);
        }
        return true;
    }

    // ------------------------------------------------------------------------- the great book
    private static final BlockState BOARD = Blocks.DARK_PRISMARINE.defaultBlockState();

    /** An open book as big as a house, on a mossy plinth, leaning back so that it can be read from the ground. */
    static boolean storybook(Brush b) {
        if (b.unevenness(5) > 4) return false;
        int wide = StorybookPageBlock.WIDE, deep = StorybookPageBlock.HIGH, base = b.in(3, 4);
        Direction out = lowest(b, 7);
        Plan p = new Plan(b, b.at(), out.getOpposite());                                              // v goes up the page, away from the reader
        for (int u = -wide - 2; u <= wide + 2; u++) for (int v = -3; v <= deep + 1; v++) {
            for (int y = 1; y <= 12; y++) if (!b.isOpen(p.at(u, v, y))) return false;
        }
        BlockState page = ArchiveBlocks.STORYBOOK_PAGE.get().defaultBlockState().setValue(StorybookPageBlock.FACING, p.ahead);
        BlockState climb = Brush.stairs(() -> Blocks.DARK_PRISMARINE_STAIRS, p.ahead, false), under = Brush.stairs(() -> Blocks.DARK_PRISMARINE_STAIRS, out, true);
        for (int u = -wide - 1; u <= wide + 1; u++) for (int v = -1; v <= deep; v++) {
            int a = Math.abs(u), y = base + v;
            if (a <= wide && v >= 0 && v < deep) {
                int row = deep - 1 - v;
                p.put(u, v, y, page.setValue(StorybookPageBlock.PART, u == 0 ? StorybookPageBlock.FOLD : StorybookPageBlock.part(u < 0 ? 0 : 1, u < 0 ? u + wide : u - 1, row)));
                p.put(u, v, y - 1, ArchiveBlocks.BOUND_PAGES);
                p.put(u, v, y - 2, BOARD);
                p.put(u, v, y - 3, under);
            } else if (v == deep) {                                                                     // the upper edge of the boards
                p.put(u, v, y - 1, BOARD);
                p.put(u, v, y - 2, BOARD);
                p.put(u, v, y - 3, under);
                p.snow(u, v, y - 1, y - 1);
            } else {
                p.put(u, v, y - 1, climb);
                if (y - 2 > 0) p.put(u, v, y - 2, under);
            }
            // the plinth
            if (a > wide - 1 || v < 1) continue;
            for (int k = y - 3; k > 0; k--) p.put(u, v, k, stone(b));
            b.footing(p.at(u, v, 0), 6, () -> stone(b));
        }
        for (int u = -wide; u <= wide; u++) if (b.chance(0.3)) b.icicle(p.at(u, deep, base + deep - 4), b.in(1, 2));
        // two low steps round it, with lamps and candles for whoever reads
        for (int u = -wide - 2; u <= wide + 2; u++) for (int v = -3; v <= deep + 1; v++) {
            boolean inner = Math.abs(u) <= wide + 1 && v >= -2 && v <= deep;
            BlockPos q = p.at(u, v, 0);
            int y = b.ground(q.getX(), q.getZ(), NONE);
            if (y == NONE || Math.abs(y - p.o.getY()) > 3 || !b.isOpen(q.atY(y + 1))) continue;
            if (inner && b.chance(0.75)) b.force(q.atY(y), b.chance(0.5) ? ArchiveBlocks.SNOW_DUSTED_FLAGSTONE.get().defaultBlockState() : Blocks.MOSSY_COBBLESTONE.defaultBlockState());
            else if (!inner && b.chance(0.3)) b.open(q.atY(y + 1), b.chance(0.6) ? Plan.slab(Blocks.MOSSY_STONE_BRICK_SLAB, false) : stone(b));
            if (inner && v < 0 && b.chance(0.2)) b.open(q.atY(y + 1), b.chance(0.6) ? tomes(b) : Plan.candles(b.in(1, 4)));
        }
        for (int side = -1; side <= 1; side += 2) {
            BlockPos q = p.at(side * (wide + 2), -2, 0);
            int y = b.ground(q.getX(), q.getZ(), NONE);
            if (y == NONE) continue;
            int h = b.in(2, 3);
            for (int k = 1; k <= h; k++) p.set(q.atY(y + k), k == h ? Blocks.MOSSY_STONE_BRICK_WALL.defaultBlockState() : stone(b));
            p.set(q.atY(y + h + 1), LAMP.get().defaultBlockState());
        }
        p.finish();
        return true;
    }

    // ------------------------------------------------------------------------- library trees
    private static final BlockState NEEDLES = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true), LOG = Brush.pillar(() -> Blocks.SPRUCE_LOG, Direction.Axis.Y);

    /** A spruce as thick as a tower, with shelves built into its trunk, a ladder, and a walk round it high above the snow. Bridges lead to whatever is near enough. */
    static boolean libraryTree(Brush b) {
        BlockPos foot = b.at();
        if (b.unevenness(4) > 5) return false;
        for (int y = 6; y <= 22; y += 4) for (int x = -5; x <= 5; x += 5) for (int z = -5; z <= 5; z += 5) if (!b.isOpen(foot.offset(x, y, z))) return false;
        int h = b.in(25, 34), deck = b.in(8, 11);
        Direction front = lowest(b, 6);
        Plan p = new Plan(b, foot, front);
        for (int y = 1; y <= h; y++) {
            double r = y < 3 ? 3.7 : y <= deck + 7 ? 3.2 : 3.2 - 2.6 * (y - deck - 7) / (double) (h - deck - 7);
            int e = (int) Math.ceil(r);
            for (int u = -e; u <= e; u++) for (int v = -e; v <= e; v++) {
                if (u * u + v * v > r * r) continue;
                if (y == 1) b.footing(p.at(u, v, 0), 6, () -> LOG);
                p.put(u, v, y, LOG);
            }
        }
        int roots = b.in(5, 7);
        double turn = b.turn();
        for (int k = 0; k < roots; k++) {
            double a = turn + k * 2 * Math.PI / roots;
            for (int s = 4; s <= b.in(5, 7); s++) {
                BlockPos q = foot.offset((int) Math.round(Math.cos(a) * s), 0, (int) Math.round(Math.sin(a) * s));
                int y = b.ground(q.getX(), q.getZ(), NONE);
                if (y == NONE || Math.abs(y - foot.getY()) > 3) break;
                for (int up = s == 4 ? 2 : 1; up >= (s > 5 ? 1 : 0); up--) b.open(q.atY(y + up), Brush.pillar(() -> Blocks.SPRUCE_LOG, up == 2 ? Direction.Axis.Y : Math.abs(Math.cos(a)) > 0.7 ? Direction.Axis.X : Direction.Axis.Z));
            }
        }
        // shelves in the bark
        for (Direction side : Direction.Plane.HORIZONTAL) {
            Plan q = new Plan(b, foot, side);
            boolean ladder = side == front;
            for (int part = 0; part < 2; part++) {
                int from = part == 0 ? 2 : deck + 1, to = part == 0 ? deck - 2 - b.in(0, 1) : deck + b.in(4, 5);
                if (b.chance(0.12)) continue;
                for (int y = from; y <= to; y++) {                                                   // a board under every third row
                    BlockState row = (y - from) % 4 == 3 ? Brush.pillar(() -> Blocks.STRIPPED_SPRUCE_LOG, side.getClockWise().getAxis()) : SHELF.get().defaultBlockState();
                    for (int u = -1; u <= 1; u++) q.put(u, 3, y, row);
                }
                if (!ladder || part == 1) for (int u = -1; u <= 1; u++) q.open(u, 4, to + 1, Brush.stairs(() -> Blocks.SPRUCE_STAIRS, side.getOpposite(), true));
                if (part == 0 && b.chance(0.5)) q.open(b.any(-1, 1), 4, 1, tomes(b));
            }
        }
        // the walk
        for (int u = -6; u <= 6; u++) for (int v = -6; v <= 6; v++) {
            double d = Math.sqrt(u * u + v * v);
            if (d <= 3.2 || d > 6.3) continue;
            boolean hole = u == 0 && v == 4;
            if (hole) {
                p.clear(u, v, deck);
                continue;
            }
            p.put(u, v, deck, Blocks.SPRUCE_PLANKS);
            boolean rim = Math.sqrt((Math.abs(u) + 1) * (Math.abs(u) + 1) + v * v) > 6.3 || Math.sqrt(u * u + (Math.abs(v) + 1) * (Math.abs(v) + 1)) > 6.3;
            for (int y = 1; y <= 3; y++) p.clear(u, v, deck + y);
            if (rim) p.put(u, v, deck + 1, Blocks.SPRUCE_FENCE);
            else if (b.chance(0.08)) p.open(u, v, deck + 1, tomes(b));
            if (!rim && b.chance(0.25)) b.snow(p.at(u, v, deck));
            if (rim && b.chance(0.12)) b.icicle(p.at(u, v, deck - 1), b.in(1, 3));
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {                                             // beams under it, and lamps at their ends
            Plan q = new Plan(b, foot, side);
            for (int u = -2; u <= 2; u += 4) {
                for (int v = 3; v <= 5; v++) q.put(u, v, deck - 1, Brush.pillar(() -> Blocks.SPRUCE_LOG, side.getAxis()));
                q.put(u, 3, deck - 2, Brush.stairs(() -> Blocks.SPRUCE_STAIRS, side.getOpposite(), true));
                if (b.chance(0.75)) b.hang(q.at(u, 5, deck - 2), b.in(0, 3), LAMP);
            }
        }
        for (int y = 1; y <= deck; y++) p.put(0, 4, y, Plan.ladder(front));
        for (int y = 0; y > -7 && b.isOpen(p.at(0, 4, y)) && p.get(0, 3, y).canOcclude(); y--) p.put(0, 4, y, Plan.ladder(front));      // where the ground falls away before it
        for (int k = 1; k <= 2; k++) p.clear(0, 4, deck + k);
        Direction away = front.getOpposite();
        p.put(b.any(-1, 1), -4, deck + 1, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, away));
        for (int u = -1; u <= 1; u += 2) b.stock(p.at(u, -4, deck + 1), "archive_cache");
        if (b.chance(0.5)) {
            lectern(p, 4, -1, deck + 1, p.right);
            p.put(4, 0, deck + 1, Plan.candles(b.in(2, 4)));
        }
        p.finish();
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (d == front) continue;
            BlockPos edge = foot.relative(d, 7).above(deck);
            if (Catwalk.span(b, edge, d, 16, 1, Catwalk.SPRUCE)) for (int u = 0; u <= 1; u++) b.force(foot.relative(d, 6).relative(d.getClockWise(), u).above(deck + 1), Brush.AIR);
        }
        // boughs in broad tiers, the lowest well above the walk
        int from = deck + 6;
        for (int y = from; y <= h; y += 3) {
            double r = 8.0 * (1 - (y - from) / (double) (h - from + 6)) + 0.8;
            Firs.layer(b, foot.above(y), r, NEEDLES);
            Firs.layer(b, foot.above(y + 1), r - 1.6, NEEDLES);
            Firs.layer(b, foot.above(y - 1), 0, NEEDLES);
            int hanging = y < from + 7 ? 5 : 2;
            for (int k = 0; k < hanging; k++) {
                double a = b.turn();
                BlockPos tip = foot.offset((int) Math.round(Math.cos(a) * r), y - 1, (int) Math.round(Math.sin(a) * r));
                if (b.get(tip.above()).is(Blocks.SPRUCE_LEAVES)) {
                    b.open(tip, NEEDLES);
                    if (k % 2 == 0 && y < from + 7) b.hang(tip.below(), b.in(1, 5), LAMP);
                }
            }
        }
        for (int y = 1; y <= 3; y++) b.open(foot.above(h + y), NEEDLES);
        return true;
    }

    // ------------------------------------------------------------------------- rare rooms
    /** A ring of broken columns round an enchanting table that somebody has already furnished with shelves. */
    static boolean circle(Brush b) {
        if (b.unevenness(5) > 3) return false;
        Plan p = new Plan(b, b.at(), lowest(b, 7));
        for (int u = -6; u <= 6; u++) for (int v = -6; v <= 6; v++) {
            double d = Math.sqrt(u * u + v * v);
            if (d > 6.3) continue;
            BlockPos q = p.at(u, v, 0);
            int y = b.ground(q.getX(), q.getZ(), NONE);
            if (y == NONE || Math.abs(y - p.o.getY()) > 4) continue;
            for (int k = y; k > p.o.getY(); k--) p.set(q.atY(k), Brush.AIR);
            for (int k = 1; k <= 5; k++) if (b.isOpen(p.at(u, v, k))) p.clear(u, v, k);
            if (y < p.o.getY()) b.footing(q.below(), 5, () -> stone(b));
            p.set(q, (d < 3 ? ArchiveBlocks.SNOW_DUSTED_FLAGSTONE.get() : Math.floorMod(u * u + v * v, 3) == 0 ? Blocks.MOSS_BLOCK : Blocks.MOSSY_COBBLESTONE).defaultBlockState());
        }
        p.put(0, 0, 1, Blocks.ENCHANTING_TABLE);
        for (int u = -2; u <= 2; u++) for (int v = -2; v <= 2; v++) {
            if (Math.max(Math.abs(u), Math.abs(v)) != 2 || v == 2 && Math.abs(u) <= 1) continue;
            for (int y = 1; y <= 2; y++) p.put(u, v, y, Math.abs(u) == 2 && Math.abs(v) == 2 ? MOSSY_SHELF : SHELF);
            p.put(u, v, 3, Math.abs(u) == 2 && Math.abs(v) == 2 ? Plan.candles(b.in(2, 4)) : b.chance(0.3) ? tomes(b) : Brush.SNOW);
        }
        int[] tops = new int[8];
        for (int k = 0; k < 8; k++) {
            int u = (int) Math.round(Math.cos(k * Math.PI / 4) * 5), v = (int) Math.round(Math.sin(k * Math.PI / 4) * 5);
            tops[k] = b.in(2, 5);
            for (int y = 1; y <= tops[k]; y++) p.put(u, v, y, y == 1 || y == tops[k] ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : stone(b));
            p.put(u, v, tops[k] + 1, b.chance(0.5) ? LAMP.get().defaultBlockState() : Plan.slab(Blocks.MOSSY_STONE_BRICK_SLAB, false));
        }
        p.finish();
        return true;
    }

    /** Stairs under a broken arch lead down to a study whose readers have never left. */
    static boolean study(Brush b) {
        if (b.unevenness(5) > 4) return false;
        Plan p = new Plan(b, b.at(), b.side());
        int floor = -7;
        for (int u = -5; u <= 5; u++) for (int v = 3; v <= 12; v++) for (int y = floor; y <= -1; y++) {
            boolean wall = Math.abs(u) == 5 || v == 3 || v == 12, lid = y == floor || y == -1;
            if (!b.reach(p.at(u, v, y))) return false;
            if (wall || lid) p.put(u, v, y, stone(b));
            else p.put(u, v, y, Brush.AIR);
        }
        for (int s = 0; s <= 6; s++) for (int u = -2; u <= 2; u++) {                                 // the way down
            int v = s - 3, y = -s;
            boolean wall = Math.abs(u) == 2;
            for (int k = y; k <= Math.min(1, y + 4); k++) {
                if (wall && k <= 0) p.put(u, v, k, stone(b));
                else if (!wall) p.put(u, v, k, k == y ? Brush.stairs(() -> Blocks.MOSSY_STONE_BRICK_STAIRS, p.ahead.getOpposite(), false) : Brush.AIR);
            }
            if (!wall) p.put(u, v, y - 1, stone(b));
        }
        for (int v = 3; v <= 4; v++) for (int u = -1; u <= 1; u++) for (int y = floor + 1; y <= floor + 3; y++) p.put(u, v, y, Brush.AIR);
        for (int side = -2; side <= 2; side += 4) for (int v = -3; v <= 1; v += 4) {
            int h = b.in(2, 4);
            for (int y = 1; y <= h; y++) p.put(side, v, y, stone(b));
            p.snow(side, v, h, h);
        }
        for (int u = -4; u <= 4; u++) for (int v = 4; v <= 11; v++) {
            boolean edge = Math.abs(u) == 4 || v == 11;
            if (edge && Math.floorMod(u + v, 4) != 0) for (int y = floor + 1; y <= floor + 3 + b.in(0, 1); y++) p.put(u, v, y, b.chance(0.85) ? MOSSY_SHELF.get().defaultBlockState() : Blocks.COBWEB.defaultBlockState());
            else if (edge) for (int y = floor + 1; y < -1; y++) p.put(u, v, y, stone(b));
            else if (b.chance(0.12)) p.put(u, v, floor + 1, b.chance(0.7) ? tomes(b) : stone(b));
            if (!edge && b.chance(0.12)) b.icicle(p.at(u, v, -2), b.in(1, 2));
        }
        p.put(0, 8, floor + 1, Blocks.SPAWNER);
        if (b.level().getBlockEntity(p.at(0, 8, floor + 1)) instanceof SpawnerBlockEntity spawner) spawner.setEntityId(ModEntities.UNDEAD_ICEMAN.get(), b.random());
        p.put(0, 10, floor + 1, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, p.ahead.getOpposite()));
        b.stock(p.at(0, 10, floor + 1), "study_vault");
        for (int side = -1; side <= 1; side += 2) p.put(side * 2, 10, floor + 1, Plan.candles(b.in(1, 3)));
        p.put(2, 6, floor + 1, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.ahead));
        b.hang(p.at(0, 6, -2), 0, LAMP);
        p.finish();
        return true;
    }
}
