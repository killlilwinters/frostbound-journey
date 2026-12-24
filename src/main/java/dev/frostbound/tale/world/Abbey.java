package dev.frostbound.tale.world;

import dev.frostbound.keeper.KeeperBlocks;
import dev.frostbound.nether.EverfrostIcicleBlock;
import dev.frostbound.nether.NetherModule;
import dev.frostbound.tale.ArchiveBlocks;
import dev.frostbound.tale.CathedralBlocks;
import dev.frostbound.tale.CathedralBlocks.Glass;
import dev.frostbound.tale.StarBlocks;
import dev.frostbound.worldgen.FrostboundBiomes;
import java.util.ArrayList;
import java.util.List;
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
 * The abbey in the glade. The black cathedral ({@link Dom}) stands alone in a wide clearing, with nothing round it but graves, bare trees and stone figures, and a wall
 * with one gate. Whoever kept it did not care to live beside it: their village lies a good walk outside the gate, and the only house in it whose hearth is still warm is
 * the sexton's.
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

    /** Where the gate stands, before the west front. */
    private static final int GATE = 88;

    /**
     * The cathedral as it would stand here, or null where the land does not take it. {@code lie}: the middle of the village as u, v and the height of the ground there, or {@link #NONE}
     * where the land has no room for one. The heart is on the floor of the church.
     */
    static Settlement.Site fit(Settlement.Land land, int ox, int oz, long seed) {
        int x = (ox & ~15) + 8, z = (oz & ~15) + 8, turn = (int) (seed >>> 20 & 3);
        for (int[] far : new int[][] {{0, 0}, {56, 0}, {-56, 0}, {0, 56}, {0, -56}, {40, 40}, {-40, -40}, {40, -40}, {-40, 40}}) if (!land.roughly(x + far[0], 60, z + far[1])) return null;           // in the sea
        for (int k = 0; k < 2; k++) {
            Direction along = Direction.from2DDataValue(turn + k & 3);
            int floor = level(land, x, z, along);
            if (floor == NONE) continue;
            for (int way = 0; way < 2; way++) {
                Settlement.Site s = new Settlement.Site(new BlockPos(x, floor, z), way == 0 ? along : along.getOpposite(), new int[] {NONE, NONE, NONE}, seed);
                if (villageOf(land, s) || land.last()) return s;
            }
        }
        return null;
    }

    /** The floor of a cathedral that looks along {@code front} here: four steps above most of the ground, or NONE where the ground is too uneven or too wet. */
    private static int level(Settlement.Land land, int x, int z, Direction front) {
        int[] all = new int[35];
        int low = 999, high = -999, n = 0;
        for (int v = -60; v <= 60; v += 20) for (int u = -40; u <= 40; u += 20) {
            int y = land.height(x + front.getStepX() * v + front.getStepZ() * u, z + front.getStepZ() * v + front.getStepX() * u);
            low = Math.min(low, y);
            high = Math.max(high, y);
            if (low < 63 || high - low > (land.last() ? 26 : 18)) return NONE;
            all[n++] = y;
        }
        java.util.Arrays.sort(all);
        return all[20] + 4;
    }

    private static final int[][] ROOM = {{0, 166}, {28, 160}, {-28, 160}, {50, 152}, {-50, 152}, {0, 150}};

    private static boolean villageOf(Settlement.Land land, Settlement.Site s) {
        for (int[] r : ROOM) {
            BlockPos c = s.at(r[0], r[1], 0);
            if (!land.roughly(c.getX(), 60, c.getZ())) continue;
            int mid = land.height(c.getX(), c.getZ());
            if (mid < 63 || Math.abs(mid - s.heart().getY()) > 26) continue;
            boolean fits = true;
            for (int k = 0; k < 8 && fits; k++) {
                double a = k * Math.PI / 4;
                int y = land.height(c.getX() + (int) (24 * Math.cos(a)), c.getZ() + (int) (24 * Math.sin(a)));
                fits = y >= 63 && Math.abs(y - mid) <= 9;
            }
            if (!fits) continue;
            s.lie()[0] = r[0];
            s.lie()[1] = r[1];
            s.lie()[2] = mid;
            return true;
        }
        return false;
    }

    private interface Part {
        void build(Plan p, Brush b, Settlement.Site s);
    }

    /** Where a part has its middle: u to the right of who comes in by the gate, v toward the gate. In the clearing it is counted from the church, in the village from its square. */
    private record Lot(int u, int v, int half, Part part) {}

    private static final Lot[] CLEARING = {
        new Lot(-40, 26, 11, Abbey::graves), new Lot(40, 26, 11, Abbey::graves), new Lot(-38, 48, 11, Abbey::graves), new Lot(38, 47, 11, Abbey::graves), new Lot(-37, -44, 11, Abbey::graves), new Lot(37, -43, 11, Abbey::graves),
        new Lot(-56, -12, 6, Abbey::mausoleum), new Lot(-24, 73, 9, Abbey::fallenBell), new Lot(0, GATE, 9, Abbey::gatehouse),
        new Lot(-22, GATE, 13, Abbey::wall), new Lot(22, GATE, 13, Abbey::wall), new Lot(-48, GATE - 3, 13, Abbey::wall), new Lot(48, GATE - 3, 13, Abbey::wall),
        new Lot(26, 76, 3, Abbey::bareTree), new Lot(47, 66, 3, Abbey::bareTree), new Lot(-52, 64, 3, Abbey::bareTree), new Lot(-56, 34, 3, Abbey::bareTree), new Lot(57, 8, 3, Abbey::bareTree), new Lot(-46, 8, 3, Abbey::bareTree),
        new Lot(54, -30, 3, Abbey::bareTree), new Lot(-54, -34, 3, Abbey::bareTree), new Lot(-22, -66, 3, Abbey::bareTree), new Lot(26, -68, 3, Abbey::bareTree), new Lot(3, -74, 3, Abbey::bareTree), new Lot(58, 38, 3, Abbey::bareTree)};
    private static final Lot[] VILLAGE = {
        new Lot(-19, -18, 10, Abbey::sexton), new Lot(5, -15, 14, Abbey::hostel), new Lot(-19, 6, 11, Abbey::refectory), new Lot(22, 9, 10, Abbey::scriptorium), new Lot(-15, 30, 10, Abbey::cloister), new Lot(12, 31, 9, Abbey::garden),
        new Lot(0, 3, 4, Abbey::square)};

    private Abbey() {}

    static Settlement.Site near(Brush b, int x, int z) {
        return near(b.level(), x, z);
    }

    static Settlement.Site near(net.minecraft.world.level.WorldGenLevel level, int x, int z) {
        return Minster.near(level, x, z);
    }

    private static boolean hasVillage(Settlement.Site s) {
        return s.lie()[0] != NONE;
    }

    /** True where no old fir may stand in the way: in the whole clearing, along the road, and in the village. */
    static boolean covers(Brush b, BlockPos at) {
        Settlement.Site s = near(b, at.getX(), at.getZ());
        if (s == null) return false;
        int u = s.u(at.getX(), at.getZ()), v = s.v(at.getX(), at.getZ());
        if (Math.hypot(u, Math.max(Math.abs(v) - 24, 0)) < 66 || Math.abs(u) < 14 && v > 0 && v < GATE + 26 || road(s, u, v) < 5) return true;
        if (hasVillage(s)) for (Lot l : VILLAGE) if (Math.abs(u - s.lie()[0] - l.u) <= l.half + 2 && Math.abs(v - s.lie()[1] - l.v) <= l.half + 2) return true;
        return false;
    }

    /** The clearing round the church, where nothing taller than a gravestone may stand but what the abbey has planted. In the glade no tree tries to; other lands do not know that. */
    static boolean bare(Settlement.Site s, double u, double v) {
        return v < 78 && Math.hypot(u, Math.max(Math.abs(v) - 24, 0)) < 62;
    }

    /** Whether something of the abbey stands here or passes by: a house, a grave, a wall, the road or a path. */
    static boolean occupied(Settlement.Site s, double u, double v, double margin) {
        if (road(s, u, v) < 3 + margin || paths(s, u, v) < 1.5 + margin) return true;
        for (Lot l : CLEARING) if (Math.abs(u - l.u) <= l.half + margin && Math.abs(v - l.v) <= l.half + margin) return true;
        if (hasVillage(s)) for (Lot l : VILLAGE) if (Math.abs(u - s.lie()[0] - l.u) <= l.half + margin && Math.abs(v - s.lie()[1] - l.v) <= l.half + margin) return true;
        return false;
    }

    /** The sexton's house and yard. His fire is the only one that never went out. */
    static boolean sextons(Settlement.Site s, double u, double v) {
        Lot l = VILLAGE[0];
        return hasVillage(s) && Math.abs(u - s.lie()[0] - l.u) <= l.half + 2 && Math.abs(v - s.lie()[1] - l.v) <= l.half + 2;
    }

    static boolean parts(Brush b) {
        int x0 = b.at().getX() & ~15, z0 = b.at().getZ() & ~15;
        Settlement.Site s = near(b, x0 + 8, z0 + 8);
        if (s == null) return false;
        lots(b, s, CLEARING, 0, 0, s.heart().getY() - 4);
        if (hasVillage(s)) lots(b, s, VILLAGE, s.lie()[0], s.lie()[1], s.lie()[2]);
        return true;
    }

    private static void lots(Brush b, Settlement.Site s, Lot[] lots, int du, int dv, int about) {
        int x0 = b.at().getX() & ~15, z0 = b.at().getZ() & ~15;
        for (Lot l : lots) {
            BlockPos q = s.at(du + l.u, dv + l.v, about);
            if ((q.getX() & ~15) != x0 || (q.getZ() & ~15) != z0) continue;
            for (int x = q.getX() - l.half - 2; x <= q.getX() + l.half + 2; x++) for (int z = q.getZ() - l.half - 2; z <= q.getZ() + l.half + 2; z++) Dom.ease(b, s, x, z);      // the ground first, also in the chunks that come later
            int y = b.ground(q.getX(), q.getZ(), NONE);
            if (y == NONE || Math.abs(y - about) > 16) continue;
            Brush here = b.moved(q.atY(y));
            l.part.build(new Plan(here, here.at(), s.front()), here, s);
        }
    }

    // ------------------------------------------------------------------------- the way in
    /** How far (u, v) lies from the middle of the road that leads from the west door through the gate, and on to the village and beyond it. */
    private static double road(Settlement.Site s, double u, double v) {
        double d = segment(u, v, 0, 60, 0, GATE + 6);
        if (!hasVillage(s)) return Math.min(d, segment(u, v, 0, GATE + 6, 0, GATE + 40));
        double tu = s.lie()[0], tv = s.lie()[1];
        if (v > GATE + 5 && v < tv - 21) d = Math.min(d, Math.abs(u - middle(s, v)));
        d = Math.min(d, segment(u, v, tu, tv - 22, tu, tv + 44));
        return d;
    }

    /** Where the middle of the road runs at this distance from the church. */
    static double middle(Settlement.Site s, double v) {
        if (!hasVillage(s) || v <= GATE + 5) return 0;
        double tu = s.lie()[0], t = Math.clamp((v - GATE - 6) / (s.lie()[1] - 22.0 - GATE - 6), 0, 1);
        return tu * t * t * (3 - 2 * t) + 5 * Math.sin(t * Math.PI * 2);
    }

    static double segment(double u, double v, double u0, double v0, double u1, double v1) {
        double du = u1 - u0, dv = v1 - v0, t = Math.clamp(((u - u0) * du + (v - v0) * dv) / (du * du + dv * dv), 0, 1);
        return Math.hypot(u - u0 - du * t, v - v0 - dv * t);
    }

    /** Paths between the houses of the village. */
    private static double paths(Settlement.Site s, double u, double v) {
        if (!hasVillage(s)) return 99;
        double d = 99;
        u -= s.lie()[0];
        v -= s.lie()[1];
        for (Lot l : VILLAGE) d = Math.min(d, segment(u, v, 0, l.v * 0.8 + 3, l.u, l.v + (Math.abs(l.v) < 20 ? 8 : 0)));
        return d;
    }

    /** Flagstones from the village through the gate to the west door, with lamps and shrines on both sides, and from the gate on with figures of stone. Follows the ground. */
    static boolean way(Brush b) {
        int x0 = b.at().getX() & ~15, z0 = b.at().getZ() & ~15;
        Settlement.Site s = near(b, x0 + 8, z0 + 8);
        if (s == null) return false;
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) {
            int u = s.u(x, z), v = s.v(x, z);
            double main = road(s, u, v), side = main > 2.6 ? paths(s, u, v) : 0;
            if (v < 66 && v > -60 && Math.abs(u) < 40 || main > 2.6 && side > 1.4) continue;
            int y = b.ground(x, z, NONE);
            if (y == NONE || b.get(new BlockPos(x, y, z)).is(ASHLAR.get())) continue;
            BlockPos q = new BlockPos(x, y, z);
            if (b.chance(main <= 2.6 ? 0.92 : 0.7)) b.force(q, (b.chance(0.86) ? ArchiveBlocks.SNOW_DUSTED_FLAGSTONE.get() : b.chance(0.6) ? Blocks.MOSSY_COBBLESTONE : Blocks.MOSS_BLOCK).defaultBlockState());
            if (!b.get(q.above()).isAir()) b.force(q.above(), Brush.AIR);
        }
        int last = hasVillage(s) ? s.lie()[1] + 40 : GATE + 40;
        for (int v = 68; v <= last; v += 7) for (int side = -1; side <= 1; side += 2) {
            double near = 99;
            int mid = 0;
            for (int u = -70; u <= 70; u++) {
                double d = road(s, u, v);
                if (d < near) {
                    near = d;
                    mid = u;
                }
            }
            BlockPos q = s.at(mid + side * 4, v, 0);
            if ((q.getX() & ~15) != x0 || (q.getZ() & ~15) != z0 || Math.abs(v - GATE) < 9) continue;
            int y = b.ground(q.getX(), q.getZ(), NONE);
            if (y == NONE || !b.isOpen(q.atY(y + 1)) || !b.get(q.atY(y)).canOcclude()) continue;
            if (v < GATE || v < GATE + 30 && v % 2 == 0) {                                                    // they look at whoever goes past
                b.force(q.atY(y + 1), Blocks.CHISELED_DEEPSLATE.defaultBlockState());
                Dom.figure(b, q.atY(y + 2), side > 0 ? s.side().getOpposite() : s.side());
            } else if (v % 2 == 0) {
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
        Clutter.plaque(b, p.at(-4, 4, 3), p.ahead, "abbey.dusk");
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
        if (y != NONE) Firs.dark(b.moved(foot.atY(y)));
    }

    // ------------------------------------------------------------------------- beside the church
    /** The bell of the north tower. It came down the night it rang by itself, and nobody has cared to hang it up again. */
    private static void fallenBell(Plan p, Brush b, Settlement.Site s) {
        BlockState brass = StarBlocks.WEATHERED_BRASS_BLOCK.get().defaultBlockState();
        BlockPos c = p.at(0, 0, 0);
        for (int x = -5; x <= 6; x++) for (int z = -6; z <= 6; z++) {                                        // the hollow it has beaten into the ground
            double r = Math.hypot(x * 0.9, z);
            BlockPos q = c.relative(p.right, x).relative(p.ahead, z);
            int g = b.ground(q.getX(), q.getZ(), NONE);
            if (g == NONE || r > 6.2 || Math.abs(g - c.getY()) > 3) continue;
            if (r > 4.8 && b.chance(0.5)) b.open(q.atY(g + 1), b.chance(0.5) ? Blocks.COARSE_DIRT.defaultBlockState() : Dom.rubble(b));
            else if (r < 4.4) for (int y = g; y > c.getY() - 2; y--) b.force(q.atY(y), y == c.getY() - 1 ? Blocks.COARSE_DIRT.defaultBlockState() : Brush.AIR);
        }
        for (int x = -4; x <= 4; x++) for (int y = -4; y <= 4; y++) for (int z = -4; z <= 4; z++) {           // on its side, its mouth toward the towers
            double r = x == 4 ? 3.9 : x >= 2 ? 3.2 : x >= -1 ? 2.8 : x >= -3 ? 2.2 : 1.1, d = Math.hypot(y, z);
            BlockPos q = c.relative(p.right.getOpposite(), x).relative(p.ahead, z).above(y + 1);
            if (d <= r && (d > r - 1.05 || x <= -4) && !(x == 2 && y > 1 && z > 0)) b.force(q, brass);           // cracked where it struck
            else if (d <= r) b.force(q, y < -1 ? Blocks.SNOW_BLOCK.defaultBlockState() : Brush.AIR);
        }
        for (int k = 0; k < 3; k++) b.open(c.relative(p.right.getOpposite(), 2 + k).above(), Blocks.IRON_CHAIN.defaultBlockState().setValue(RotatedPillarBlock.AXIS, p.right.getAxis()));
        Clutter.sign(b, p.at(3, 7, 1), p.ahead, "abbey.bell");
    }

    /** One of the old trees of the churchyard. It had no leaves that night, so the ice has taken every bough by itself, and hangs from them all. */
    private static void bareTree(Plan p, Brush b, Settlement.Site s) {
        BlockPos foot = p.o;
        BlockState wood = KeeperBlocks.ICE_BOUND_LOG.get().defaultBlockState();
        int h = b.in(8, 12), many = b.in(5, 7);
        double lean = b.turn(), first = b.turn();
        for (Direction d : Direction.Plane.HORIZONTAL) if (b.chance(0.6)) {
            BlockPos root = foot.relative(d);
            b.open(root.above(), wood);
            b.footing(root, 4, () -> wood);
        }
        List<BlockPos> boughs = new ArrayList<>();
        BlockPos trunk = foot;
        for (int y = 1; y <= h; y++) {
            BlockPos next = foot.offset((int) Math.round(Math.cos(lean) * y * 0.14), y, (int) Math.round(Math.sin(lean) * y * 0.14));
            b.force(next, wood);
            if (next.getX() != trunk.getX() || next.getZ() != trunk.getZ()) b.open(next.below(), wood);                 // where it bends it holds on to itself
            trunk = next;
            int from = h - many;
            if (y <= from) continue;
            // the lower a bough, the longer; every one goes out and then up, away from the one below it
            double a = first + (y - from) * 2.4;
            int far = Math.max(1, (int) Math.round((h - y) * 0.6) + b.in(1, 3));
            BlockPos at = next;
            for (int k = 1; k <= far; k++) {
                BlockPos out = next.offset((int) Math.round(Math.cos(a) * k), at.getY() - next.getY(), (int) Math.round(Math.sin(a) * k));
                if (out.getX() != at.getX() && out.getZ() != at.getZ()) b.open(new BlockPos(out.getX(), at.getY(), at.getZ()), wood.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
                b.open(out, wood.setValue(RotatedPillarBlock.AXIS, Math.abs(Math.cos(a)) > Math.abs(Math.sin(a)) ? Direction.Axis.X : Direction.Axis.Z));
                boughs.add(out);
                at = out;
                if (k == far) icicle(b, out.above(), Direction.UP, b.in(1, 2));                                        // it ends in a point, like every twig
                else if (k % 2 == 0) {
                    at = out.above();
                    b.open(at, wood);
                }
            }
        }
        icicle(b, trunk.above(), Direction.UP, 2);
        if (b.chance(0.5)) b.hang(boughs.get(b.in(0, 2)).below(), 1, () -> Blocks.SOUL_LANTERN);
        for (BlockPos bough : boughs) {
            if (!b.chance(0.45)) continue;
            int length = b.in(1, 2);
            boolean free = true;
            for (int k = 1; k <= length + 1; k++) free &= b.isOpen(bough.below(k));
            if (free) icicle(b, bough.below(), Direction.DOWN, length);
        }
    }

    private static void icicle(Brush b, BlockPos from, Direction tip, int length) {
        for (int k = 0; k < length; k++) b.open(from.relative(tip, k), EverfrostIcicleBlock.segment(NetherModule.EVERFROST_ICICLE.get().defaultBlockState(), tip, k, length));
    }

    /** A pump, a bench and the board on which the abbey let the village know what it needed to know. */
    private static void square(Plan p, Brush b, Settlement.Site s) {
        for (int u = -3; u <= 3; u++) for (int v = -3; v <= 3; v++) {
            BlockPos q = p.at(u, v, 0);
            int g = b.ground(q.getX(), q.getZ(), NONE);
            if (g != NONE && Math.hypot(u, v) < 3.7 && Math.abs(g - p.o.getY()) < 4) b.force(q.atY(g), paving(b));
        }
        p.open(0, 0, 1, Blocks.CAULDRON);
        p.open(-1, 0, 1, Brush.pillar(() -> Blocks.DARK_OAK_LOG, Direction.Axis.Y));
        p.open(-1, 0, 2, Brush.pillar(() -> Blocks.DARK_OAK_LOG, Direction.Axis.Y));
        p.open(0, 0, 3, Plan.slab(Blocks.DARK_OAK_SLAB, false));
        p.open(-1, 0, 3, Plan.slab(Blocks.DARK_OAK_SLAB, false));
        p.open(-2, 0, 2, Brush.stairs(() -> Blocks.DARK_OAK_STAIRS, p.right, true));
        for (int k = 0; k < 2; k++) p.open(3, k, 1, Brush.stairs(() -> Blocks.SPRUCE_STAIRS, p.right, false));
        for (int y = 1; y <= 2; y++) for (int u = -1; u <= 1; u++) p.open(u, -3, y, y == 1 && u == 0 ? Brush.AIR : (y == 2 ? Blocks.DARK_OAK_PLANKS : Blocks.DARK_OAK_FENCE).defaultBlockState());
        Clutter.plaque(b, p.at(-1, -2, 2), p.ahead, "abbey.count");
        Clutter.plaque(b, p.at(1, -2, 2), p.ahead, "abbey.banns");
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
        Clutter.lectern(b, p.at(-9, 2, 1), p.right, "emberly");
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
            else if (b.chance(0.09)) Dom.weeper(b, own.at(-1, 2, 1), p.ahead);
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

    /** The one house in the glade that somebody looks after. The sexton would not live any nearer. */
    private static void sexton(Plan p, Brush b, Settlement.Site s) {
        House h = new House(p, COTTAGE).wing(-5, -4, 2, 2, 1).wing(-1, -1, 4, 5, 1).raise();
        h.door(2, 5).hearth(-5, -1, true).windows(1.0);
        Clutter.lectern(b, p.at(0, 1, 1), p.ahead, "sexton");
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
