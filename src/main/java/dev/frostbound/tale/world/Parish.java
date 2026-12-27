package dev.frostbound.tale.world;

import dev.frostbound.keeper.HeadstoneBlock;
import dev.frostbound.keeper.IceBound;
import dev.frostbound.keeper.KeeperBlocks;
import dev.frostbound.tale.ArchiveBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The land one crosses on the way to the cathedral. There was a town here once, with a church of its own; the Arch-Deacon had it taken down house by house, because his towers needed stone.
 * What he left stands about in the frost: a cross or the corner of a wall far out, then chimneys without houses, broken towers, chapels without roofs, more of them with every step, along four
 * old roads that all lead to the same door. Water came to the fountain over a row of arches from the west; it froze as it fell out of them.
 * <p>Whatever stands here has lost the side that looked at the church, and its stones lie on the other.
 */
final class Parish {
    private static final int NONE = Settlement.NONE, EDGE = 440;
    /** Where the fountain stands, before the west front. */
    static final int COURT = 83;

    private Parish() {}

    // ------------------------------------------------------------------------- the lie of the land
    /** How far (u, v) lies outside of the wall round the close: a long rounded shape about the church, with its front at the gate. Negative inside. */
    static double wall(double u, double v) {
        double a = Math.abs(u) / 66, c = Math.abs(v - 12) / (Abbey.GATE - 12), f = Math.pow(a * a * a * a + c * c * c * c, 0.25);
        if (f < 0.05) return -60;
        return (f - 1) / Math.hypot(a * a * a / 66, c * c * c / (Abbey.GATE - 12)) * f * f * f;
    }

    /** Which way old road {@code k} runs at this distance from the church, as an angle from its front. */
    private static double angle(Settlement.Site s, int k, double r) {
        double phase = (s.seed() >>> 8 * k & 255) / 255.0 * Mth.TWO_PI, wave = 0.27 * Math.sin(r / 83 + phase), turn = (s.seed() >>> 30 + 6 * k & 63) / 63.0 * 0.5 - 0.25;
        return switch (k) {
            case 0 -> Math.atan2(first(s, 0)[0], first(s, 0)[1]) + wave - 0.27 * Math.sin(start(s, 0) / 83 + phase);             // goes on from the last house of the village
            case 1 -> Math.PI / 2 + turn + wave;
            case 2 -> Math.PI + turn + wave;
            default -> -Math.PI / 2 + 0.42 + turn * 0.4 + wave * 0.8;                                                             // and never crosses the arches
        };
    }

    private static double[] first(Settlement.Site s, int k) {
        return s.lie()[0] == NONE ? new double[] {0, Abbey.GATE + 40} : new double[] {s.lie()[0], s.lie()[1] + 44};
    }

    private static double start(Settlement.Site s, int k) {
        return k == 0 ? Math.hypot(first(s, 0)[0], first(s, 0)[1]) : 56;
    }

    /** How far this place is from the middle of the nearest of the old roads. */
    static double road(Settlement.Site s, double u, double v) {
        double r = Math.hypot(u, v), best = 99, at = Math.atan2(u, v);
        if (r < 56 || r > EDGE) return best;
        for (int k = 0; k < 4; k++) if (r >= start(s, k)) best = Math.min(best, Math.abs(Mth.wrapDegrees(Math.toDegrees(at - angle(s, k, r)))) * Mth.DEG_TO_RAD * r);
        return best;
    }

    // ------------------------------------------------------------------------- one chunk
    static boolean build(Brush b) {
        int x0 = b.at().getX() & ~15, z0 = b.at().getZ() & ~15;
        Settlement.Site s = Minster.near(b.level(), x0 + 8, z0 + 8, Minster.REACH);
        if (s == null || Math.hypot(s.u(x0 + 8, z0 + 8), s.v(x0 + 8, z0 + 8)) > EDGE + 30) return false;
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) {
            int u = s.u(x, z), v = s.v(x, z);
            pave(b, s, x, z, u, v);
            enclose(b, s, x, z, u, v);
            Aqueduct.column(b, s, x, z, u, v);
        }
        Close.build(b, s, x0, z0);
        for (Spot spot : spots(s)) {
            BlockPos q = s.at(spot.u, spot.v, 0);
            if ((q.getX() & ~15) != x0 || (q.getZ() & ~15) != z0) continue;
            int y = b.ground(q.getX(), q.getZ(), NONE);
            if (y == NONE || y < 60 || Math.abs(y - s.heart().getY()) > 60 || !b.get(q.atY(y + 1)).getFluidState().isEmpty()) continue;
            Brush here = new Brush(b.level(), RandomSource.create(spot.seed), q.atY(y), b.joints());
            if (here.unevenness(spot.kind.half) > spot.kind.slope && spot.kind.half > 3) {
                Ruins.corner(new Plan(here, here.at(), spot.ahead), spot.whole);                                             // on a slope only a corner of it is left
                continue;
            }
            spot.kind.part.build(new Plan(here, here.at(), spot.ahead), s, spot.whole);
        }
        b.finish();
        return true;
    }

    // ---- the roads
    private static void pave(Brush b, Settlement.Site s, int x, int z, int u, int v) {
        double d = road(s, u, v), r = Math.hypot(u, v), lane = wall(u, v) < -2 ? Close.lane(u, v) : 99, off = Dom.outside(u, Dom.LENGTH / 2 - v);
        boolean way = d <= 3 && off >= 8;
        if (!way && (lane > 1.9 || off < 1)) return;
        double left = way ? Math.clamp(1.0 - (r - 90) / 460, 0.2, 0.95) : 0.74;                                                // less and less of it, the farther out
        if (!way) d = lane + 0.5;
        if (DeadZone.field(s.seed(), u / 6.0, v / 6.0, 91) * 0.8 + DeadZone.hash(s.seed(), u, 92, v) * 0.2 > left - Math.max(0, d - 1.4) * 0.22) return;
        int y = b.ground(x, z, NONE);
        BlockPos q = new BlockPos(x, y, z);
        if (y == NONE || !b.isOpen(q.above()) || !way && !DeadZone.soil(b.get(q))) return;
        b.force(q, (DeadZone.hash(s.seed(), u, 93, v) < 0.74 ? ArchiveBlocks.SNOW_DUSTED_FLAGSTONE.get() : Blocks.MOSSY_COBBLESTONE).defaultBlockState());
        if (!b.get(q.above()).isAir()) b.force(q.above(), Brush.AIR);
    }

    // ---- the wall round the close
    /** High and thick on both sides of the gate, elsewhere a low wall with railings on it. It has been breached here and there. */
    private static void enclose(Brush b, Settlement.Site s, int x, int z, int u, int v) {
        double d = wall(u, v);
        if (Math.abs(d) > 3 || v > 0 && Math.abs(u) <= 8) return;
        boolean outer = d >= 0 && around(u, v, true), inner = d < 0 && v > 84 && around(u, v, false);
        if (!outer && !inner) return;
        double lane = road(s, u, v);
        if (lane < 3.4) return;
        boolean flat = Math.abs(u) / 66.0 < Math.abs(v - 12) / (Abbey.GATE - 12.0);                                           // whether it runs along u here
        int along = flat ? u : v, y = b.ground(x, z, NONE);
        if (y == NONE) return;
        BlockPos q = new BlockPos(x, y, z);
        double worn = DeadZone.field(s.seed(), u / 8.0, v / 8.0, 94);
        boolean post = Math.floorMod(along, 7) == 0 || lane < 4.6;
        if (v > 84) {
            int h = (int) Math.round(Math.min(4.4, 1 + (0.78 - worn) * 16)) + (post && worn < 0.7 ? 1 : 0);
            for (int k = 0; k <= h; k++) b.force(q.above(k), Ruins.stone(b, k, 0.5));
            if (h >= 4 && !post && outer) b.force(q.above(h + 1), Plan.slab(Blocks.MOSSY_STONE_BRICK_SLAB, false));
            return;
        }
        if (worn > 0.83) {
            if (b.chance(0.35)) b.open(q.above(), Ruins.rubble(b));
            return;
        }
        b.force(q, Ruins.stone(b, 0, 0.7));
        b.force(q.above(), Ruins.stone(b, 1, 0.75));
        if (post) {
            for (int k = 2; k <= (worn < 0.6 ? 4 : 2); k++) b.force(q.above(k), Ruins.stone(b, k, 0.55));
            if (worn < 0.6) b.force(q.above(5), Plan.slab(Blocks.MOSSY_STONE_BRICK_SLAB, false));
        } else if (worn < 0.72) {
            for (int k = 2; k <= 3 && !b.chance(k == 3 ? 0.12 : 0.05); k++) b.force(q.above(k), Blocks.IRON_BARS.defaultBlockState());
        } else break1(b, q);
    }

    private static void break1(Brush b, BlockPos q) {
        if (b.chance(0.5)) b.open(q.above(2), Plan.slab(Blocks.MOSSY_STONE_BRICK_SLAB, false));
    }

    private static boolean around(int u, int v, boolean inside) {
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) if (wall(u + i, v + j) < 0 == inside) return true;
        return false;
    }

    // ---- the graves
    static BlockState headstone(Direction look, int cut) {
        return KeeperBlocks.WEATHERED_HEADSTONE.get().defaultBlockState().setValue(HeadstoneBlock.FACING, look).setValue(HeadstoneBlock.CUT, cut).setValue(HeadstoneBlock.CARVED, true);
    }

    /** One grave with its foot toward v + . Follows the ground by itself. */
    static void grave(Plan p, int u, int v) {
        Brush b = p.b;
        int kind = b.in(0, 99);
        BlockPos at = p.at(u, v, 0);
        int y = b.ground(at.getX(), at.getZ(), NONE) - p.o.getY();
        if (Math.abs(y) > 8) return;
        if (kind < 66) {
            p.open(u, v, y + 1, headstone(p.ahead, b.chance(0.42) ? 0 : b.chance(0.36) ? 1 : b.chance(0.6) ? 2 : 3));
            if (kind < 24) for (int l = 1; l <= 2; l++) low(p, u, v + l, Plan.slab(b.chance(0.6) ? Blocks.MOSSY_COBBLESTONE_SLAB : Blocks.STONE_BRICK_SLAB, false));
            else if (kind < 31) low(p, u, v + 1, b.chance(0.5) ? Dom.cold(Plan.candles(b.in(1, 3))) : Blocks.POTTED_DEAD_BUSH.defaultBlockState());
        } else if (kind < 80) tomb(p, u, v, y);
        else if (kind < 87) {                                                                                                // an urn on a pillar
            p.put(u, v, y + 1, Blocks.CHISELED_STONE_BRICKS);
            p.put(u, v, y + 2, Blocks.MOSSY_STONE_BRICK_WALL);
            if (b.chance(0.6)) {
                p.put(u, v, y + 3, Blocks.DECORATED_POT);
                b.stock(p.at(u, v, y + 3), "parish_ruin");
            }
        } else if (kind < 92) {
            p.put(u, v, y + 1, Blocks.CHISELED_STONE_BRICKS);
            Dom.figure(b, p.at(u, v, y + 2), p.ahead);
        } else if (kind < 96) {                                                                                              // one that has been dug and not been filled
            p.open(u, v, y + 1, headstone(p.ahead, 0));
            for (int l = 1; l <= 2; l++) for (int k = 0; k > -2; k--) p.put(u, v + l, y + k, Brush.AIR);
            for (int l = 0; l <= 2; l++) low(p, u + 1, v + l, Plan.slab(Blocks.MOSSY_COBBLESTONE_SLAB, false));
            if (b.chance(0.5)) {
                p.put(u, v + 2, y - 1, Blocks.DECORATED_POT);
                b.stock(p.at(u, v + 2, y - 1), "parish_ruin");
            }
        } else {
            p.put(u, v, y + 1, Blocks.MOSSY_STONE_BRICKS);
            p.put(u, v, y + 2, Blocks.SOUL_LANTERN);
        }
    }

    /** On the ground of this very column, if nothing is there yet. */
    private static void low(Plan p, int u, int v, BlockState what) {
        BlockPos q = p.at(u, v, 0);
        int y = p.b.ground(q.getX(), q.getZ(), NONE);
        if (y != NONE && Math.abs(y - q.getY()) < 9 && p.b.get(q.atY(y)).canOcclude()) p.b.open(q.atY(y + 1), what);
    }

    /** A table tomb: two steps of old stone and a lid, some of them pushed aside. */
    static void tomb(Plan p, int u, int v, int y) {
        Brush b = p.b;
        for (int w = 0; w <= 1; w++) for (int l = 0; l <= 3; l++) {
            b.footing(p.at(u + w, v + l, y), 3, () -> Ruins.stone(b, 0, 0.6));
            p.put(u + w, v + l, y + 1, l == 3 ? Brush.stairs(() -> Blocks.MOSSY_STONE_BRICK_STAIRS, p.ahead.getOpposite(), false) : Ruins.stone(b, 1, 0.6));
        }
        boolean open = b.chance(0.2);
        for (int l = 0; l <= 1; l++) p.put(u, v + l, y + 2, open && l == 1 ? Brush.AIR : l == 0 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Plan.slab(Blocks.STONE_BRICK_SLAB, false));
        if (open) p.put(u, v + 1, y + 1, Blocks.COBWEB);
        else if (b.chance(0.3)) p.open(u + 1, v + 1, y + 2, Dom.cold(Plan.candles(b.in(1, 3))));
    }

    /** A post with one lamp. The cold has not put them all out: some burn with it. */
    static void lamp(Plan p, int u, int v) {
        Brush b = p.b;
        BlockPos q = p.at(u, v, 0);
        int y = b.ground(q.getX(), q.getZ(), NONE);
        if (y == NONE || Math.abs(y - q.getY()) > 6 || !b.isOpen(q.atY(y + 1)) || !b.get(q.atY(y)).canOcclude()) return;
        y -= p.o.getY();
        p.put(u, v, y + 1, Blocks.MOSSY_STONE_BRICKS);
        if (b.chance(0.25)) {                                                                                                // bent, broken, and its lamp on the ground
            p.put(u, v, y + 2, Blocks.COBBLED_DEEPSLATE_WALL);
            low(p, u, v + 1, KeeperBlocks.FROZEN_LANTERN.get().defaultBlockState());
            return;
        }
        for (int k = 2; k <= 4; k++) p.put(u, v, y + k, Blocks.COBBLED_DEEPSLATE_WALL);
        p.put(u, v, y + 5, Blocks.CHISELED_DEEPSLATE);
        p.put(u, v + 1, y + 5, Plan.slab(Blocks.DEEPSLATE_TILE_SLAB, false));
        p.put(u, v + 1, y + 4, Plan.hung(() -> b.chance(0.7) ? Blocks.SOUL_LANTERN : KeeperBlocks.FROZEN_LANTERN.get()));
    }

    // ------------------------------------------------------------------------- what is left of the town
    interface Part {
        void build(Plan p, Settlement.Site s, double whole);
    }

    /** @param half how far it reaches from its middle, @param slope how much the ground may rise and fall under it */
    enum Kind {
        CROSS(2, 9, (p, s, w) -> Ruins.cross(p)), MILESTONE(1, 9, Ruins::milestone), LAMP(1, 9, (p, s, w) -> lamp(p, 0, 0)), CAIRN(2, 9, (p, s, w) -> Ruins.cairn(p)), CART(3, 3, (p, s, w) -> Ruins.stoneCart(p)),
        CORNER(4, 5, (p, s, w) -> Ruins.corner(p, w)), COLUMNS(7, 4, (p, s, w) -> Ruins.columns(p, w)), ARCH(4, 5, (p, s, w) -> Ruins.arch(p, w)), WELL(3, 4, (p, s, w) -> Ruins.well(p)), TOMBS(5, 6, (p, s, w) -> Ruins.tombs(p)),
        HOUSE(9, 6, Ruins::house), TOWER(5, 6, Ruins::tower), FOLD(7, 5, (p, s, w) -> Ruins.fold(p)), CHAPEL(10, 6, Ruins::chapel), CHURCH(16, 9, Ruins::church), YARD(13, 8, (p, s, w) -> Ruins.yard(p)),
        CISTERN(6, 9, (p, s, w) -> Aqueduct.cistern(p, s));

        final int half, slope;
        final Part part;

        Kind(int half, int slope, Part part) {
            this.half = half;
            this.slope = slope;
            this.part = part;
        }
    }

    private static final Kind[] FAR = {Kind.CORNER, Kind.CROSS, Kind.ARCH, Kind.CAIRN, Kind.WELL, Kind.COLUMNS, Kind.CORNER, Kind.HOUSE, Kind.CART, Kind.TOMBS},
        MIDDLE = {Kind.HOUSE, Kind.CORNER, Kind.TOWER, Kind.ARCH, Kind.FOLD, Kind.COLUMNS, Kind.HOUSE, Kind.TOMBS, Kind.WELL, Kind.CHAPEL, Kind.CORNER, Kind.CROSS},
        NEAR = {Kind.HOUSE, Kind.CHAPEL, Kind.HOUSE, Kind.TOWER, Kind.COLUMNS, Kind.HOUSE, Kind.ARCH, Kind.CORNER, Kind.TOMBS, Kind.HOUSE, Kind.FOLD, Kind.CART};

    /** @param whole how much of it still stands, 0 to 1 */
    private record Spot(int u, int v, Kind kind, Direction ahead, double whole, long seed) {}

    private record Known(Settlement.Site site, List<Spot> spots) {}

    private static volatile Known known;

    /** Where everything stands. It follows from the seed and the plan of the place alone, so every chunk comes to the same answer. */
    private static List<Spot> spots(Settlement.Site s) {
        Known now = known;
        if (now != null && now.site.equals(s)) return now.spots;
        List<Spot> all = new ArrayList<>();
        RandomSource random = s.random(5200);
        add(all, s, random, Kind.CISTERN, Aqueduct.START + 4, Aqueduct.LINE, true);
        one(all, s, random, Kind.YARD, 0.15, 0.6, 124);                                                                     // the masons, before the gate
        one(all, s, random, Kind.CHURCH, 0.9, 1.7, 112);                                                                    // the old church, on the side away from the arches
        for (int k = 0; k < 4; k++) {                                                                                       // along the roads
            int side = k % 2 * 2 - 1, n = 0;
            for (double r = Math.max(start(s, k), 84) + 8; r < EDGE - 12; r += 10 + r * 0.045 + random.nextInt(7), side = -side, n++) {
                double a = angle(s, k, r);
                boolean mark = n % 3 == 0;
                Kind kind = mark ? n % 6 == 0 ? Kind.MILESTONE : Kind.LAMP : pick(random, s, all, Math.sin(a) * r, Math.cos(a) * r);
                double off = side * (kind.half + 3.5 + (mark ? 0 : random.nextInt(4)));
                add(all, s, random, kind, (int) Math.round(Math.sin(a) * r + Math.cos(a) * off), (int) Math.round(Math.cos(a) * r - Math.sin(a) * off), false);
            }
        }
        for (double r = 92; r < EDGE - 10; r += 23) for (int k = 0, n = (int) (Mth.TWO_PI * r / 27); k < n; k++) {             // and between them
            double a = (k + random.nextDouble() * 0.8) * Mth.TWO_PI / n, out = r + random.nextInt(15) - 7, u = Math.sin(a) * out, v = Math.cos(a) * out, share = share(s, u, v), luck = random.nextDouble();
            if (luck > (share >= 1 ? 0.9 : 0.62 * Math.pow(share, 1.5))) continue;
            add(all, s, random, pick(random, s, all, u, v), (int) u, (int) v, false);
        }
        known = new Known(s, List.copyOf(all));
        return known.spots;
    }

    /** Exactly one of these, somewhere within a slice round the church, and farther out the longer nothing fits. */
    private static void one(List<Spot> all, Settlement.Site s, RandomSource random, Kind kind, double from, double wide, int near) {
        for (int t = 0, before = all.size(); t < 200 && all.size() == before; t++) {
            double a = from + random.nextDouble() * wide * (1 + t / 80.0), r = near + random.nextInt(30) + t / 2.0;
            add(all, s, random, kind, (int) (Math.sin(a) * r), (int) (Math.cos(a) * r), false);
        }
    }

    private static double share(Settlement.Site s, double u, double v) {
        BlockPos q = s.at((int) u, (int) v, 0);
        return DeadZone.share(s, q.getX(), q.getZ());
    }

    /** Something that does not stand near here already. */
    private static Kind pick(RandomSource random, Settlement.Site s, List<Spot> all, double u, double v) {
        double share = share(s, u, v);
        Kind[] from = share >= 1 ? NEAR : share > 0.45 ? MIDDLE : FAR;
        Kind kind = null;
        for (int t = 0; t < 5; t++) {
            Kind k = kind = from[random.nextInt(from.length)];
            if (all.stream().noneMatch(o -> o.kind == k && Math.hypot(o.u - u, o.v - v) < (k == Kind.HOUSE ? 26 : 70))) break;
        }
        return kind;
    }

    private static void add(List<Spot> all, Settlement.Site s, RandomSource random, Kind kind, int u, int v, boolean sure) {
        long own = random.nextLong();
        Direction any = Direction.from2DDataValue(random.nextInt(4));
        double share = share(s, u, v);
        if (!sure) {
            if (share < 0.06 || wall(u, v) < kind.half + 4 || Abbey.occupied(s, u, v, kind.half + 2) || road(s, u, v) < kind.half + 2 || u < -60 && Math.abs(v - Aqueduct.LINE) < kind.half + 5) return;
            for (Spot o : all) if (Math.max(Math.abs(o.u - u), Math.abs(o.v - v)) < o.kind.half + kind.half + 2) return;
        }
        // whatever stands by a road looks at it
        Direction ahead = any;
        double least = 99;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos q = s.at(u, v, 0).relative(d, kind.half);
            double r = road(s, s.u(q.getX(), q.getZ()), s.v(q.getX(), q.getZ()));
            if (r < least && r < 14) {
                least = r;
                ahead = d;
            }
        }
        all.add(new Spot(u, v, kind, kind == Kind.CISTERN ? s.side() : kind == Kind.CHURCH ? s.front().getOpposite() : ahead, Math.clamp(0.25 + share * 0.6 + (own & 15) / 60.0 - 0.1, 0.1, 1), own));
    }

    /** Whether one of the ruins stands here. */
    static boolean covers(Settlement.Site s, double u, double v, double margin) {
        for (Spot o : spots(s)) if (Math.abs(o.u - u) <= o.kind.half + margin && Math.abs(o.v - v) <= o.kind.half + margin) return true;
        return u < Aqueduct.START + 8 && Math.abs(v - Aqueduct.LINE) < 3 + margin;
    }

    /** For the camera and the tests: the middle of the {@code n}th ruin of this kind, counted from the church outward, on the ground plan. */
    static int[] find(Settlement.Site s, String kind, int n) {
        return spots(s).stream().filter(o -> o.kind.name().equalsIgnoreCase(kind)).sorted(java.util.Comparator.comparingDouble(o -> Math.hypot(o.u, o.v))).skip(n).findFirst().map(o -> new int[] {o.u, o.v, o.ahead.get2DDataValue()}).orElse(null);
    }

    static List<String> list(Settlement.Site s) {
        return spots(s).stream().sorted(java.util.Comparator.comparingDouble(o -> Math.hypot(o.u, o.v))).map(o -> {
            BlockPos q = s.at(o.u, o.v, 0);
            return "%4.0f %s at %d, %d facing %s, %.2f of it".formatted(Math.hypot(o.u, o.v), o.kind, q.getX(), q.getZ(), o.ahead, o.whole);
        }).toList();
    }

    /** For the tests: middle and half width of everything on the plan. */
    static List<int[]> outline(Settlement.Site s) {
        return spots(s).stream().map(o -> new int[] {o.u, o.v, o.kind.half}).toList();
    }

    static int count(Settlement.Site s) {
        return spots(s).size();
    }

    static void sheep(Brush b, BlockPos at, RandomSource random) {
        if (b.isOpen(at) && b.isOpen(at.above()) && b.get(at.below()).canOcclude())
            IceBound.place(b.level(), EntityTypes.SHEEP, Vec3.atBottomCenterOf(at), random.nextFloat() * 360, random, m -> m.setBaby(random.nextInt(4) == 0));
    }

    static void chest(Plan p, int u, int v, int y, Direction look, String table) {
        p.put(u, v, y, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, look));
        p.b.stock(p.at(u, v, y), table);
    }

    static void pot(Plan p, int u, int v, int y) {
        if (!p.b.isOpen(p.at(u, v, y)) || !p.b.get(p.at(u, v, y - 1)).canOcclude()) return;
        p.put(u, v, y, Blocks.DECORATED_POT);
        p.b.stock(p.at(u, v, y), "parish_ruin");
    }

    static void barrel(Plan p, int u, int v, int y) {
        if (!p.b.isOpen(p.at(u, v, y))) return;
        p.put(u, v, y, Clutter.barrel(p.b.chance(0.7) ? Direction.UP : p.b.side()));
        p.b.stock(p.at(u, v, y), "parish_ruin");
    }

    static boolean is(BlockState s, Block... any) {
        for (Block x : any) if (s.is(x)) return true;
        return false;
    }
}
