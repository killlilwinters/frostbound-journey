package dev.frostbound.tale.world;

import dev.frostbound.keeper.KeeperModule;
import dev.frostbound.keeper.WeepingFrostStatue;
import dev.frostbound.nether.EverfrostIcicleBlock;
import dev.frostbound.nether.NetherModule;
import dev.frostbound.tale.ArchiveBlocks;
import dev.frostbound.tale.CathedralBlocks.Glass;
import dev.frostbound.tale.CathedralBlocks;
import dev.frostbound.tale.MournerBlock;
import dev.frostbound.tale.StainedLightBlock;
import dev.frostbound.tale.StarBlocks;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * The cathedral of the glade: black, enormous, and empty. Two towers whose spires end in the clouds, a nave as high as a hill, a crossing with a needle of its own,
 * and all round it a forest of buttresses, flying arches and pinnacles.
 *
 * <p>It is far larger than what a feature may touch, so it is not built but computed: {@link #at} says for every single place in it what is there, from the shape
 * alone, and each chunk asks for its own columns. {@code x} counts from the middle line, {@code z} from the west front (0) to behind the altar (106), {@code y} from
 * the floor. The body repeats every {@value #BAY} blocks: pier, arch, pier.
 */
final class Dom {
    static final int LENGTH = 106, WIDE = 34, TOP = 124, CROSS = 65, BAY = 7;
    private static final int EAST = 93, VAULT = 22, EAVES = 34, TOWER_X = 16, TOWER_Z = 11;
    private static final BlockState AIR = Brush.AIR;
    private static final Supplier<? extends Block> SOOT = CathedralBlocks.SOOT_BLACKENED_ASHLAR, STAIRS = CathedralBlocks.SOOT_BLACKENED_ASHLAR_STAIRS, SLAB = CathedralBlocks.SOOT_BLACKENED_ASHLAR_SLAB,
        WALL = CathedralBlocks.SOOT_BLACKENED_ASHLAR_WALL, PILLAR = CathedralBlocks.SOOT_BLACKENED_PILLAR, SHRINE = CathedralBlocks.SANCTUARY_CANDLE_SHRINE;

    private final Settlement.Site site;
    private final long seed;
    private final Direction east;                                                                         // toward the altar

    Dom(Settlement.Site site) {
        this.site = site;
        this.seed = site.seed();
        this.east = site.front().getOpposite();
    }

    int x(int wx, int wz) {
        return site.u(wx, wz);
    }

    int z(int wx, int wz) {
        return LENGTH / 2 - site.v(wx, wz);
    }

    BlockPos pos(int x, int y, int z) {
        return site.at(x, LENGTH / 2 - z, site.heart().getY() + y);
    }

    /** World direction of a step in the building's own axes. */
    Direction way(int dx, int dz) {
        return dx > 0 ? site.side() : dx < 0 ? site.side().getOpposite() : dz > 0 ? east : east.getOpposite();
    }

    // ------------------------------------------------------------------------- stone
    double hash(int x, int y, int z) {
        long h = seed ^ x * 341873128712L ^ y * 42317861L ^ z * 132897987541L;
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        return (h >>> 12) / (double) (1L << 52);
    }

    private BlockState stone(int x, int y, int z) {
        double k = hash(x, y, z);
        if (y < 9 && k < 0.30 - y * 0.03) return (k < 0.09 ? Blocks.MOSSY_STONE_BRICKS : CathedralBlocks.CATHEDRAL_MOSSY_ASHLAR.get()).defaultBlockState();                     // the damp creeps up from below
        return (k < 0.80 ? SOOT.get() : k < 0.93 ? Blocks.DEEPSLATE_BRICKS : k < 0.965 ? Blocks.CRACKED_DEEPSLATE_BRICKS : Blocks.POLISHED_DEEPSLATE).defaultBlockState();
    }

    private static BlockState shaft() {
        return PILLAR.get().defaultBlockState();
    }

    private static BlockState trim() {
        return Blocks.CHISELED_DEEPSLATE.defaultBlockState();
    }

    private static BlockState roof() {
        return Blocks.DEEPSLATE_TILES.defaultBlockState();
    }

    private static BlockState spike(int k, int n) {
        return EverfrostIcicleBlock.segment(NetherModule.EVERFROST_ICICLE.get().defaultBlockState(), Direction.UP, k, n);
    }

    private static double pointed(double x, double half, double rise) {
        return Cathedral.pointed(x, half, rise);
    }

    private static double octagon(double a, double b) {
        return Math.max(Math.max(a, b), (a + b) * 0.7071);
    }

    private static final Glass[] HUES = {Glass.SAPPHIRE, Glass.RUBY, Glass.AMETHYST, Glass.RUBY, Glass.SAPPHIRE, Glass.EMERALD, Glass.RUBY, Glass.GOLD};

    /** The glass of one window: a ground colour, medallions of a second one up its middle, and mosaic in the tracery. */
    private static BlockState pane(int window, double off, int y, int top) {
        Glass ground = HUES[Math.floorMod(window, HUES.length)], medal = HUES[Math.floorMod(window * 3 + 2, HUES.length)];
        Glass g = y >= top ? Glass.ROSE_MOSAIC : off < 1 && Math.floorMod(y, 5) < 3 ? medal == ground ? Glass.GOLD : medal : Math.floorMod(y, 5) == 4 ? Glass.ROSE_MOSAIC : ground;
        return glass(g);
    }

    /** A rose window: {@code a} and {@code b} from its middle. Eight petals round a ring of stone, and a small wheel within the ring. Null outside of it. */
    private static BlockState rose(int a, int b, double r) {
        double d = Math.hypot(a, b);
        if (d > r + 1) return null;
        int p = Math.abs(a), q = Math.abs(b);
        if (d > r) return shaft();
        if (d < 1.2) return glass(Glass.GOLD);
        if (d < 2.5) return glass(Glass.RUBY);
        if (d < 3.4) return SOOT.get().defaultBlockState();
        if (p == 0 || q == 0 || p == q) return SOOT.get().defaultBlockState();
        int petal = (p > q ? 0 : 1) + (a > 0 == b > 0 ? 0 : 2);
        return glass(d > r - 0.7 ? Glass.GOLD : petal == 0 || petal == 3 ? Glass.SAPPHIRE : Glass.AMETHYST);
    }

    private static BlockState glass(Glass g) {
        return CathedralBlocks.STAINED.get(g).get().defaultBlockState();
    }

    /** A pinnacle on (0, 0) of its own coordinates: a block of three by three, a shaft, a point, and frost that has grown on it like a thorn. */
    private BlockState pinnacle(int a, int b, int y, int from, int high) {
        int p = Math.abs(a), q = Math.abs(b), h = y - from, foot = high * 2 / 5, tip = 2 + high / 6;
        if (h < 0 || h >= high + tip || p > 1 || q > 1) return null;
        if (h < foot) return p + q == 2 && h > foot - 2 ? null : p + q == 0 ? stone(a, y, b) : p + q == 1 ? shaft() : stone(a + 5, y, b);
        if (h == foot) return p + q == 0 ? stone(a, y, b) : p + q == 1 ? WALL.get().defaultBlockState() : null;
        if (p + q > 0) return null;
        return h < high - 2 ? shaft() : h < high ? WALL.get().defaultBlockState() : spike(h - high, tip);
    }

    // ------------------------------------------------------------------------- the towers
    /** Where the upper ladder of a tower stands, from its middle: just inside the eight walls of the belfry, with one of them behind it. */
    private static final int STEPS_X = 5, STEPS_Z = -4;

    private BlockState tower(int x, int y, int z) {
        int s = x < 0 ? -1 : 1, cx = Math.abs(x) - TOWER_X, cz = z - TOWER_Z, p = Math.abs(cx), q = Math.abs(cz), m = Math.max(p, q);
        if (y <= 50) {
            boolean low = y <= 26;
            int base = low ? 0 : 26, hw = low ? 10 : 9, up = y - base;
            // The way up. The first ladder ends in a niche of the thicker wall above, on the ringers' floor. The second stands in the open on a post, since the belfry is narrower than this room.
            if (cx == 8 && cz == -6 && y <= 28) return y == 28 ? AIR : Plan.ladder(way(-s, 0));
            if (y > 26 && cz == STEPS_Z && cx == STEPS_X) return Plan.ladder(way(-s, 0));
            if (y > 26 && y < 50 && cz == STEPS_Z && cx == STEPS_X + 1) return Blocks.DARK_OAK_LOG.defaultBlockState();
            // buttresses on both sides of every corner, stepping back as they rise
            int out = hw + 3 - up / 8;
            if (cx > -hw && (q >= hw - 2 && q <= hw && p > hw && p <= out || p >= hw - 2 && p <= hw && q > hw && q <= out)) return up % 8 == 7 && Math.max(p, q) == out ? trim() : (p + q) % 2 == 0 ? shaft() : stone(x, y, z);
            if (m > hw + 1) return null;
            boolean face = p > q;                                                                        // which wall this is, and how far along it
            int c = face ? cz : cx, d = Math.min(Math.abs(c - 3), Math.abs(c + 3));
            boolean inner = face && cx < 0, nave = !face && cz > 0;
            if (m == hw + 1) {                                                                           // string courses, and steep gables over the windows
                if (q == p || cx < -hw + 1) return null;
                if (up == 24 || up == 1) return trim();
                double gable = (low ? 27.5 : 24.5) - up;
                return !inner && !nave && gable > 0 && gable < 8 && d <= gable * 0.42 && d > gable * 0.42 - 1.3 ? shaft() : null;
            }
            if (m >= hw - 1) {
                if (!low || !inner && !nave) {
                    double arch = (low ? 15.5 : 16.5) + pointed(d, 1.6, 3.2);
                    boolean window = d <= 1 && up >= (low ? 8 : 4) && up < arch && Math.min(p, q) < hw - 2;
                    if (window && !(low && nave)) return m == hw ? AIR : pane(s * 3 + (face ? 1 : 2) + (low ? 0 : 5) + (c > 0 ? 1 : 0), d, up, (int) (low ? 15 : 16));
                }
                if (low && nave && Math.abs(Math.abs(x) - 11) <= 1 && y < 6 + pointed(Math.abs(x) - 11, 1.6, 2)) return AIR;                                                                 // to the aisle
                if (low && inner && Math.abs(cz) <= 1 && y < 5 + pointed(cz, 1.6, 2)) return AIR;                                                                // to the porch
                return m == hw && (c % 6 == 0 || Math.abs(c) == 1) ? shaft() : up == 25 ? trim() : stone(x, y, z);
            }
            return y == 26 || y == 50 ? stone(x, y, z) : low && y == 13 && m > hw - 4 ? Blocks.DARK_OAK_PLANKS.defaultBlockState() : AIR;
        }
        BlockState turret = pinnacle(p - 8, q - 8, y, 51, 20);
        if (turret != null) return turret;
        double o = octagon(p, q);
        if (y <= 72) {                                                                                     // the belfry: eight tall openings, and the wind in them
            if (o > 8.2) return o <= 9.2 && (y == 52 || y == 71) ? trim() : null;
            if (o > 6.7) {
                double d = Math.min(Math.min(p, q), Math.abs(p - q) * 0.75);
                if (d <= 1.2 && y >= (q > p && cz < 0 ? 52 : 54) && y < 65 + pointed(d, 1.7, 4)) return AIR;
                return d > 1.9 && d < 2.9 ? shaft() : stone(x, y, z);
            }
            return belfry(p, q, y, cx, cz, x, z, s);
        }
        // the spire: eight ribs, and between them nothing but tracery
        double t = (y - 73) / 41.0, r = 7.6 * Math.pow(1 - Math.min(t, 1), 1.04) + 0.45;
        if (y <= 113) {
            boolean rib = Math.abs(p - 2.414 * q) < 1.15 || Math.abs(q - 2.414 * p) < 1.15;
            if (o > r) return rib && o <= r + 1.15 && y % 4 == 0 && r > 1.4 ? SLAB.get().defaultBlockState() : null;                                                          // crockets
            if (r > 2.1 && o <= r - 1.2) return AIR;
            return rib || y % 6 == 0 || y % 6 == 5 || r <= 2.1 ? rib ? shaft() : stone(x, y, z) : (p + q + y) % 3 == 0 ? shaft() : AIR;
        }
        if (y <= 118) return p + q == 0 ? shaft() : y == 116 && p + q == 1 ? trim() : null;                  // the flower of stone at its end
        return p + q == 0 && y <= 121 ? Blocks.LIGHTNING_ROD.waxed().oxidized().defaultBlockState() : null;
    }

    /** In the south tower hangs the great bell. In the north tower there is only its yoke. */
    private BlockState belfry(int p, int q, int y, int cx, int cz, int x, int z, int s) {
        if (cx == STEPS_X && cz == STEPS_Z) return Plan.ladder(way(-s, 0));                                 // on through both floors, up into the spire
        if (y == 51) return Blocks.DARK_OAK_PLANKS.defaultBlockState();
        if (y == 70 && q == 0) return Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, site.side().getAxis());
        if (y == 72) return stone(x, y, z);
        if (p == 4 && q == 4 && y == 52) return Blocks.SOUL_LANTERN.defaultBlockState();
        if (s > 0 && y >= 57 && y <= 65) {
            double r = y == 57 ? 3.6 : y < 60 ? 3.0 : y < 63 ? 2.6 : y < 65 ? 1.8 : 0.6, d = Math.hypot(cx, cz);
            if (d <= r && (d > r - 1.1 || y >= 64)) return StarBlocks.WEATHERED_BRASS_BLOCK.get().defaultBlockState();
            if (d < 0.5 && y < 63) return y == 57 ? Blocks.IRON_BLOCK.defaultBlockState() : Brush.CHAIN;
        }
        if (p == 0 && q == 0 && y > 58 && y < 70) return Brush.CHAIN;                                          // the bell hangs above the windows, where the beam rests in the wall. In the other tower the chain ends in the air
        return AIR;
    }

    /** Between the towers: the portal, the great west window and the gable, and behind them a porch as narrow as a ravine, with the organ on its loft. */
    private BlockState westFront(int x, int y, int z) {
        int a = Math.abs(x);
        if (y > EAVES) {
            if (z == 1 || z == 2) {
                double gable = (59 - y) * 0.3;
                if (a <= gable) return a > gable - 1.2 ? shaft() : z == 1 && y < 50 && y < 44 + pointed(a, 1.6, 4) && y > 37 && a < 2 ? a == 0 ? shaft() : AIR : stone(x, y, z);
            }
            return y == EAVES + 1 && z > 2 ? stone(x, y, z) : pinnacle(x, z - 1, y, 59, 8);
        }
        if (z == 0) return a == 5 && y < 16 ? shaft() : y == 16 || y == EAVES ? trim() : a <= 3 && y > 16 && y <= 22 - a * 2 ? y == 22 - a * 2 ? shaft() : stone(x, y, z) : null;
        if (y <= 17) {
            double arch = 9 + pointed(a, 5.2 - (z - 1) * 0.5, 6.5) - z * 0.5;
            if (z <= 4) return a <= 5 - (z + 1) / 2 && y < arch ? AIR : z % 2 == 1 ? shaft() : stone(x, y, z);
            if (z == 5) return (a == 1 || a == 2) && y <= 5 ? AIR : y >= 7 && y < 8 + pointed(a, 3.4, 5) && a <= 3 ? pane(7, a, y, 9) : a == 0 && y < 7 ? shaft() : stone(x, y, z);
        } else if (z <= 3) {
            boolean window = a <= 4 && y >= 19 && y < 26 + pointed(a, 4.4, 6);
            return z == 3 ? window ? a % 2 == 0 && y < 26 ? shaft() : pane(a > 2 ? 2 : 6, 1.5, y, 26) : stone(x, y, z) : window ? AIR : a == 5 ? shaft() : stone(x, y, z);
        }
        if (z >= 13 && y >= 12 && y < 31) {                                                                   // the loft
            if (y == 12) return z == 22 ? trim() : stone(x, y, z);
            if (z == 22 && y == 13) return WALL.get().defaultBlockState();
            int high = PIPES[a] + 13;
            if (z == 19 && y < high) return dev.frostbound.tale.MusicBlocks.BRASS_ORGAN_PIPE.get().defaultBlockState().setValue(dev.frostbound.tale.OrganPipeBlock.FACING, east).setValue(dev.frostbound.tale.OrganPipeBlock.MOUTH, y == 15 || y == high - 2);
            if (z == 18 && y < high - 3) return Blocks.DARK_OAK_PLANKS.defaultBlockState();
            if (z == 19 && y == high && a % 5 == 0) return SLAB.get().defaultBlockState();
        }
        if (z >= 13 && z <= 22 && y >= 9 && y < 12) return y < 9 + pointed(a, 5.6, 3) ? AIR : z == 22 ? shaft() : stone(x, y, z);
        return y < 27 + pointed(a, 5.9, 6) ? AIR : stone(x, y, z);
    }

    /** How high the pipes stand, from the middle outwards. */
    private static final int[] PIPES = {15, 12, 9, 7, 9, 12};

    // ------------------------------------------------------------------------- nave, choir and transept
    private static int ridge(int a) {
        return a > 8 ? -1 : EAVES + (int) Math.round((8 - a) * 1.8);
    }

    /** Where something heavy has come through the roof. */
    private boolean hole(int x, int z) {
        double d1 = Math.hypot((x - 4) / 4.5, (z - 39) / 5.0), d2 = Math.hypot((x + 5) / 3.5, (z - 51) / 3.6), d3 = Math.hypot((x - 1) / 4.0, (z - 80) / 3.0);
        return Math.min(d1, Math.min(d2, d3)) + 0.35 * hash(x, 7, z) < 1;
    }

    private BlockState roofs(int x, int y, int z) {
        int a = Math.abs(x), c = Math.abs(z - CROSS);
        int here = Math.max(z >= 22 && z <= EAST ? ridge(a) : -1, a <= 31 ? ridge(c) : -1);
        if (y > here) return y == here + 1 && (x + z) % 2 == 0 && !hole(x, z) && (a == 0 && z > 24 && z < EAST && c > 9 || c == 0 && a > 9 && a < 30) ? WALL.get().defaultBlockState() : null;       // cresting
        int lower = Math.min(Math.max(z >= 22 && z <= EAST ? ridge(a + 1) : -1, a <= 31 ? ridge(c) : -1), Math.max(z >= 22 && z <= EAST ? ridge(a) : -1, a <= 31 ? ridge(c + 1) : -1));
        if (hole(x, z)) return AIR;
        return y > lower || y == here ? roof() : AIR;
    }

    /**
     * The section every arm of the cross shares: {@code a} blocks from its middle line, {@code b} (0 to 6) along the bay, whose pier is at 0. {@code aisles}: with a lower
     * aisle beside it. Null where it has nothing to say.
     */
    private BlockState vessel(int a, int y, int b, int window, boolean aisles, int x, int z, Direction outward) {
        double mid = Math.abs(b - 3.5);
        if (a <= 6) {
            double v = VAULT + pointed(a, 7, 10);
            if (a == 6 && b == 0 && y < VAULT) return shaft();                                               // the shaft that carries the rib
            if (y < v - (b == 0 || Math.abs(b - 3.5) * 2 - a < 0.6 && Math.abs(b - 3.5) * 2 - a > -0.6 ? 1 : 0)) return AIR;
            return y > v + 1.2 ? AIR : hole(x, z) ? AIR : b == 0 ? shaft() : stone(x, y, z);
        }
        if (a == 7) {
            boolean pier = b == 0 || b == 1 || b == 6;
            if (aisles && !pier && y < 8 + pointed(mid, 2.4, 4)) return AIR;
            if (aisles && y >= 15 && y <= 17) return b % 2 == 1 || pier ? shaft() : AIR;                       // the gallery nobody can get to
            int sill = aisles ? 20 : 6;
            if (!pier && y >= sill && y < 26 + pointed(mid, 2.4, 4)) return b == 3 && y < 26 && y % 7 != 0 ? shaft() : pane(window, mid - 0.5, y, 26);
            return y == 14 || y == 19 || y == EAVES - 1 ? trim() : pier ? b == 0 ? shaft() : stone(x, y, z) : stone(x, y, z);
        }
        if (a == 8 && y > 19) return b == 0 && y < EAVES ? shaft() : y == EAVES ? trim() : aisles ? null : b == 0 || b == 1 ? stone(x, y, z) : null;
        if (!aisles) {                                                                                     // buttresses straight against the wall
            if (b > 1 || a > 13) return null;
            int top = 30 - (a - 8) * 4;
            BlockState peak = a >= 10 ? pinnacle(a - 11, b, y, 18, 16) : null;
            return y <= top ? a >= 12 && y == top ? Brush.stairs(STAIRS, outward.getOpposite(), false) : b == 0 ? stone(x, y, z) : shaft() : peak;
        }
        if (a <= 13) {
            double v = 10 + pointed(a - 10.5, 3.4, 3.5);
            if (y < v) return AIR;
            if (y <= v + 1.2) return b == 0 ? shaft() : stone(x, y, z);
            int lean = 15 + (int) Math.round((14 - a) * 0.7);
            if (y <= lean) return y == lean ? Brush.stairs(() -> Blocks.DEEPSLATE_TILE_STAIRS, outward.getOpposite(), false) : AIR;
        }
        if (a == 14) {
            boolean pier = b == 0 || b == 1 || b == 6;
            if (y <= 15) return !pier && y >= 3 && y < 9 + pointed(mid, 2.4, 3.5) ? b == 3 && y < 9 && y != 6 ? shaft() : pane(window + 4, mid - 0.5, y, 9) : y == 15 ? trim() : pier && b == 0 ? shaft() : stone(x, y, z);
            if (y == 16) return b % 2 == 0 ? WALL.get().defaultBlockState() : null;
        }
        // outer piers, and two flights of arches that lean from them against the wall of the nave
        if (b <= 1 && a >= 15 && a <= 19) {
            int top = a <= 17 ? 24 : a == 18 ? 15 : 8;
            if (y <= top) return y == top && a > 17 ? Brush.stairs(STAIRS, outward.getOpposite(), false) : (a + y) % 5 == 0 ? trim() : b == 0 ? stone(x, y, z) : shaft();
            BlockState peak = a <= 17 ? pinnacle(a - 16, b, y, 25, 15) : null;
            if (peak != null) return peak;
        }
        if (b == 0 && a >= 8 && a <= 16) {
            double low = 19 + 8 * (1 - Math.pow((a - 8) / 8.0, 2)), line = 29.5 - (a - 8) * 0.75, high = 27 + 6 * (1 - Math.pow((a - 8) / 8.0, 2)), second = 35 - (a - 8) * 0.55;
            if (y >= low && y <= line || y >= high && y <= second) return y + 1 > line && y <= line || y + 1 > second && y <= second ? Brush.stairs(STAIRS, outward.getOpposite(), false) : stone(x, y, z);
        }
        if (b == 0 && (a == 18 || a == 19) && y == 21) return a == 18 ? Brush.stairs(STAIRS, outward.getOpposite(), true) : WALL.get().defaultBlockState();      // what looks down from there
        return null;
    }

    private BlockState body(int x, int y, int z) {
        int a = Math.abs(x), c = Math.abs(z - CROSS);
        if (y > EAVES) return roofs(x, y, z);
        // the crossing, on four piers like towers
        if (a <= 8 && c <= 8) {
            if (a >= 7 && c >= 7) return a + c == 14 ? shaft() : stone(x, y, z);
            if (a <= 6 && c <= 6) return y < 33 ? AIR : stone(x, y, z);
            double arch = VAULT + pointed(Math.min(a, c), 6.6, 9);
            return y < arch ? AIR : stone(x, y, z);
        }
        if (a > 8 && c <= 14 && a <= 34) {                                                                 // an arm of the cross
            if (a >= 30) return transeptFront(x, y, z, a, z - CROSS);
            int b = Math.floorMod(a - 14, BAY);
            if (c == 7 && a <= 13) return y < 7 + pointed(a - 11, 2.6, 4) ? AIR : y == 14 || y == 19 ? trim() : a == 13 ? shaft() : stone(x, y, z);                       // where the aisles come in
            if (c <= 7 || a >= 14) {
                BlockState s = vessel(c, y, b, a / BAY + (z > CROSS ? 2 : 5) + (x > 0 ? 1 : 0), false, x, z, way(0, z > CROSS ? 1 : -1));
                if (s != null || c <= 7) return s;
            }
        }
        if (z >= 22 && z < EAST) {
            int b = Math.floorMod(z - CROSS + 1, BAY);
            if (c <= 8 && a > 8) return null;
            return vessel(a, y, b, Math.floorDiv(z, BAY) + (x > 0 ? 3 : 0), true, x, z, way(x, 0));
        }
        return z >= EAST ? choirEnd(x, y, z, a) : null;
    }

    /** The wall at the end of an arm: a door, a rose, a gable, and a turret on either side. */
    private BlockState transeptFront(int x, int y, int z, int a, int off) {
        int c = Math.abs(off);
        BlockState turret = pinnacle(c - 9, a - 31, y, 34, 24);
        if (turret != null) return turret;
        if (c >= 7 && c <= 10 && a <= 33 && octagon(Math.abs(c - 8.5), Math.abs(a - 31)) < 2.4) return y <= EAVES ? (c + a) % 3 == 0 ? shaft() : stone(x, y, z) : null;
        if (a == 30 && c <= 7) {
            if (c <= 1 && y <= 5) return AIR;
            BlockState rose = rose(off, y - 21, 6.2);
            if (rose != null) return rose;
            return y >= 8 && y <= 13 && c <= 5 && c % 2 == 1 ? pane(x > 0 ? 1 : 4, 1, y, 13) : c == 7 ? shaft() : stone(x, y, z);
        }
        if (a == 31 && c <= 3 && y <= 9) return y < 6 + pointed(c, 2.6, 3) ? c <= 2 ? AIR : shaft() : y <= 9 + 3 - c ? shaft() : null;
        return null;
    }

    /** The altar wall with the great rose, a low ring of chapels behind it, and three more flying arches. */
    private BlockState choirEnd(int x, int y, int z, int a) {
        if (z == EAST) {
            if (a <= 7) {
                BlockState rose = rose(x, y - 22, 6.3);
                if (rose != null) return rose;
                if (y >= 5 && y <= 13 && a <= 5 && a % 2 == 1) return pane(a == 1 ? 7 : a == 3 ? 1 : 0, 1, y, 13);
                return a == 7 || y == 14 ? shaft() : stone(x, y, z);
            }
            if (a == 8) return stone(x, y, z);
        }
        if (z <= 101 && a <= 14) {
            if (z == 101 || a == 14) {
                int along = a == 14 ? z : x;
                if (y > 15) return y == 16 && along % 2 == 0 ? WALL.get().defaultBlockState() : null;
                if (z == 101 && (a <= 2 || a >= 9 && a <= 11) && y < 6) return AIR;                            // into the chapels
                return Math.floorMod(along, 4) == 2 && y >= 4 && y <= 11 ? pane(along, 0, y, 11) : y == 15 ? trim() : stone(x, y, z);
            }
            int lean = 15 + (int) Math.round(Math.min(101 - z, 14 - a + 2) * 0.6);
            if (y < 13 && z > EAST) return AIR;
            if (y <= 14 && z > EAST) return stone(x, y, z);
            if (y <= lean && z > EAST) return y == lean ? roof() : AIR;
        }
        for (int cx = -10; cx <= 10; cx += 10) {                                                             // three chapels, each with a pointed cap
            double o = octagon(Math.abs(x - cx), Math.abs(z - 103));
            if (z < 101 || o > 4.4) continue;
            if (y > 13) {
                double r = 4.4 * (1 - (y - 14) / 9.0);
                return o <= r ? roof() : o < 0.5 && y < 27 ? spike(y - 23, 4) : null;
            }
            if (o <= 3.2) return AIR;
            return y >= 4 && y <= 10 && Math.min(Math.abs(x - cx), Math.abs(z - 103)) < 1 ? pane(cx + 20, 0, y, 10) : stone(x, y, z);
        }
        if (a == 6 && z > EAST && z <= 105) {
            int k = z - EAST + 7;
            if (k >= 15) return y <= 26 ? stone(x, y, z) : pinnacle(0, k - 16, y, 27, 14);
            double low = 19 + 8 * (1 - Math.pow((k - 8) / 8.0, 2)), line = 29.5 - (k - 8) * 0.75;
            return y >= low && y <= line ? stone(x, y, z) : null;
        }
        return null;
    }

    /** The needle over the crossing. */
    private BlockState needle(int x, int y, int z) {
        int p = Math.abs(x), q = Math.abs(z - CROSS);
        double o = octagon(p, q);
        if (y < 40 || o > 5.2) return null;
        if (y <= 60) return o > 4.2 ? y == 60 || y == 48 ? trim() : null : o > 2.9 ? Math.min(p, q) < 1 && y > 49 && y < 58 ? AIR : p == q || y > 58 || y < 49 ? shaft() : stone(x, y, z) : y < 49 ? stone(x, y, z) : p + q == 0 && y == 52 ? Blocks.SOUL_LANTERN.defaultBlockState() : AIR;
        double r = 3.6 * (1 - (y - 61) / 25.0) + 0.4;
        if (y <= 86) return o <= r ? p == q || p * q == 0 ? shaft() : stone(x, y, z) : o <= r + 1 && y % 4 == 0 && p * q == 0 && r > 1.2 ? SLAB.get().defaultBlockState() : null;
        return p + q == 0 && y <= 89 ? Blocks.LIGHTNING_ROD.waxed().oxidized().defaultBlockState() : null;
    }

    /** What is at this place of the building: a block, air where it is hollow, or null outside of it. */
    BlockState at(int x, int y, int z) {
        int a = Math.abs(x);
        BlockState s = needle(x, y, z);
        if (s != null) return s;
        if (z <= 22 && a <= 5) return z >= 0 ? westFront(x, y, z) : null;
        if (z <= 25 && a >= 6) {
            s = tower(x, y, z);
            if (s != null) return s;
        }
        return z >= 22 && z <= LENGTH && a <= WIDE ? body(x, y, z) : null;
    }

    static boolean footprint(int x, int z) {
        int a = Math.abs(x);
        return a <= 20 && z >= 22 && z <= 108 || a <= WIDE && Math.abs(z - CROSS) <= 14 || a <= 30 && z >= -3 && z <= 26;
    }

    /** How far outside of the building a column is, 0 at its foot. */
    static double outside(int x, int z) {
        int a = Math.abs(x);
        return Math.max(0, Math.min(Math.min(box(a, z, 20, 22, 108), box(a, z, WIDE + 4, CROSS - 14, CROSS + 14)), box(a, z, 30, -11, 26)));
    }

    private static double box(int a, int z, int half, int z0, int z1) {
        return Math.hypot(Math.max(0, a - half), Math.max(0, Math.max(z0 - z, z - z1)));
    }

    // ------------------------------------------------------------------------- the floor and what stands on it
    private BlockState paving(int x, int z) {
        int a = Math.abs(x);
        double k = hash(x, 2, z);
        if (z < 0 || a > 14 && Math.abs(z - CROSS) > 8 && z > 24 || z > 101) return k < 0.12 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : k < 0.3 ? ArchiveBlocks.SNOW_DUSTED_FLAGSTONE.get().defaultBlockState() : stone(x, 20, z);     // the terrace outside
        if (a <= 1 && z < 87) return (k < 0.88 ? Blocks.POLISHED_DEEPSLATE : Blocks.CRACKED_DEEPSLATE_TILES).defaultBlockState();
        return k < 0.05 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : k < 0.12 ? ArchiveBlocks.SNOW_DUSTED_FLAGSTONE.get().defaultBlockState() : (Math.floorMod(Math.floorDiv(x, 2) + Math.floorDiv(z, 2), 2) == 0 ? k < 0.25 ? Blocks.CRACKED_DEEPSLATE_TILES : Blocks.DEEPSLATE_TILES : Blocks.POLISHED_DEEPSLATE).defaultBlockState();
    }

    private static final int STEPS = 4, EASE = 18;                                                       // the church stands four steps above the ground, which is made even as far as that

    private static boolean natural(BlockState s) {
        return s.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD) || s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.DIRT) || s.is(Blocks.PODZOL) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.MOSS_BLOCK) || s.is(Blocks.MOSSY_COBBLESTONE)
            || s.is(Blocks.GRAVEL) || s.is(ArchiveBlocks.SNOW_DUSTED_FLAGSTONE.get());
    }

    /** Brings one column of ground near the church to its level, the less so the farther out. Doing it twice changes nothing, so whoever comes first may do it. */
    static void ease(Brush b, Settlement.Site s, int wx, int wz) {
        int x = s.u(wx, wz), z = LENGTH / 2 - s.v(wx, wz);
        double far = Math.min(outside(x, z), box(Math.abs(x), z, 22, -48, -11)), d = Math.max(0, far - 1.5 + 1.8 * Math.sin(wx * 0.23 + 1) * Math.cos(wz * 0.19) + 1.2 * Math.sin(wx * 0.07 - wz * 0.11));            // not in rings
        if (far > EASE || footprint(x, z)) return;
        int g = b.ground(wx, wz, Settlement.NONE), slope = (int) Math.round(d * 0.2 + d * d * 0.05), most = s.heart().getY() - STEPS + slope, least = s.heart().getY() - STEPS - slope;
        if (g == Settlement.NONE) return;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        if (g > most && natural(b.get(p.set(wx, most + 1, wz)))) {
            BlockState cover = b.get(p.set(wx, g, wz));
            for (int y = g + 14; y > most; y--) if (!b.get(p.set(wx, y, wz)).isAir()) b.force(p, AIR);
            b.force(p.set(wx, most, wz), natural(cover) ? cover : Blocks.PODZOL.defaultBlockState());
        } else if (g < least && b.isOpen(p.set(wx, least, wz))) {
            BlockState cover = b.get(p.set(wx, g, wz));
            for (int y = g; y < least; y++) b.force(p.set(wx, y, wz), Blocks.DIRT.defaultBlockState());
            b.force(p.set(wx, least, wz), natural(cover) ? cover : Blocks.PODZOL.defaultBlockState());
        }
    }

    /** The flights of steps before the three doors, as {level, 1 for a stair}, or null: the levels count down from the floor. */
    private static int[] steps(int x, int z) {
        int a = Math.abs(x), out = z < -3 && a <= 15 ? -4 - z : a > WIDE && Math.abs(z - CROSS) <= 4 ? (a - WIDE - 1) * 2 : -1;
        return out < 0 || out > 7 ? null : new int[] {-(out + 1) / 2, out % 2 == 0 ? 1 : 0};
    }

    /** One chunk of the building, and the ground made level round it. */
    static boolean build(Brush b) {
        int x0 = b.at().getX() & ~15, z0 = b.at().getZ() & ~15;
        Settlement.Site s = Abbey.near(b, x0 + 8, z0 + 8);
        if (s == null) return false;
        Dom dom = new Dom(s);
        int floor = s.heart().getY();
        boolean any = false;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int wx = x0; wx < x0 + 16; wx++) for (int wz = z0; wz < z0 + 16; wz++) {
            int x = dom.x(wx, wz), z = dom.z(wx, wz);
            if (outside(x, z) > EASE && box(Math.abs(x), z, 22, -48, -11) > EASE) continue;
            any = true;
            ease(b, s, wx, wz);
            int g = b.ground(wx, wz, Settlement.NONE);
            if (g == Settlement.NONE) continue;
            if (!footprint(x, z)) {
                for (int y = TOP; y >= 1; y--) {                                                             // gargoyles and the like reach out over the edge
                    BlockState t = dom.at(x, y, z);
                    if (t != null && !t.isAir()) b.force(p.set(wx, floor + y, wz), t);
                }
                int[] step = steps(x, z);
                int cheek = z < -3 && z >= -11 && Math.abs(x) >= 16 && Math.abs(x) <= 18 ? z >= -7 ? 0 : -2 : Math.abs(x) > WIDE && Math.abs(x) <= WIDE + 4 && Math.abs(Math.abs(z - CROSS) - 5.5) < 1 ? -1 : 1;
                if (step == null && cheek > 0) continue;
                int top = step != null ? step[0] : cheek;
                for (int y = floor + 3; y > floor + top; y--) if (!b.get(p.set(wx, y, wz)).isAir()) b.force(p, AIR);
                b.force(p.set(wx, floor + top, wz), step == null ? trim() : step[1] == 1 ? Brush.stairs(STAIRS, Math.abs(x) > WIDE ? dom.way(x < 0 ? 1 : -1, 0) : dom.east, false) : dom.paving(x, z));
                for (int y = floor + top - 1; y > floor - 20 && (y > g || y > floor - 6); y--) b.force(p.set(wx, y, wz), dom.stone(x, y - floor, z));
                continue;
            }
            for (int y = TOP; y >= 1; y--) {
                BlockState t = dom.at(x, y, z);
                p.set(wx, floor + y, wz);
                if (t != null) {
                    if (!(t.isAir() && b.get(p).isAir())) b.force(p, t);
                } else if (y < 40 && !b.get(p).isAir()) b.force(p, AIR);
            }
            b.force(p.set(wx, floor, wz), dom.paving(x, z));
            for (int y = floor - 1; y > floor - 30 && (y > g || y > floor - 6); y--) b.force(p.set(wx, y, wz), dom.stone(x, y - floor, z));
        }
        return any;
    }

    /** One of the hooded figures. */
    static void figure(Brush b, BlockPos p, Direction look) {
        if (b.get(p.below()).getBlock() instanceof net.minecraft.world.level.block.StairBlock && !b.get(p.below()).isFaceSturdy(b.level(), p.below(), Direction.UP)) {      // in the pew, not on it
            p = p.below();
            b.force(p, AIR);
        }
        if (!b.isOpen(p) || !b.isOpen(p.above()) || !b.get(p.below()).isFaceSturdy(b.level(), p.below(), Direction.UP)) return;
        BlockState m = CathedralBlocks.HOODED_MOURNER.get().defaultBlockState().setValue(MournerBlock.TURN, MournerBlock.facing(look));
        b.force(p, m);
        b.force(p.above(), m.setValue(MournerBlock.HALF, DoubleBlockHalf.UPPER));
    }

    static BlockState rubble(Brush b) {
        return b.chance(0.4) ? Plan.slab(SLAB, false) : b.chance(0.5) ? SOOT.get().defaultBlockState() : Brush.stairs(STAIRS, b.side(), false);
    }

    /** Everything that is not stone: benches, statues, lights, and the altar. Runs after the walls of its chunk are up. */
    static boolean furnish(Brush b) {
        int x0 = b.at().getX() & ~15, z0 = b.at().getZ() & ~15;
        Settlement.Site s = Abbey.near(b, x0 + 8, z0 + 8);
        if (s == null) return false;
        Dom d = new Dom(s);
        Fit fit = new Fit(b, d, x0, z0);
        Fittings.place(fit);
        fit.nave();
        fit.rest();
        BlockPos altar = d.pos(0, 0, 88);
        if ((altar.getX() & ~15) == x0 && (altar.getZ() & ~15) == z0) Cathedral.sanctuary(b.moved(altar), d.east);
        return true;
    }

    /** No candle in this church burns, but they are all still there (Relief lights them again). */
    static BlockState cold(BlockState s) {
        return s.hasProperty(BlockStateProperties.LIT) && !s.is(Blocks.SOUL_CAMPFIRE) ? s.setValue(BlockStateProperties.LIT, false) : s;
    }

    /** One of the choir that sang that night, among the figures of stone. */
    static void weeper(Brush b, BlockPos p, Direction look) {
        if (!b.isOpen(p) || !b.isOpen(p.above()) || !b.get(p.below()).canOcclude()) return;
        WeepingFrostStatue statue = KeeperModule.STATUE.get().create(b.level().getLevel(), EntitySpawnReason.STRUCTURE);
        if (statue == null) return;
        if (!Town.settle(b, statue, p, look.toYRot())) return;
        statue.setYBodyRot(look.toYRot());
        statue.setYHeadRot(look.toYRot());
        statue.stance((p.getX() + p.getZ()) % 2 == 0 ? WeepingFrostStatue.Stance.PRAYING : WeepingFrostStatue.Stance.WEEPING);
        b.level().addFreshEntityWithPassengers(statue);
    }

    record Fit(Brush b, Dom d, int x0, int z0) {
        boolean here(BlockPos p) {
            return (p.getX() & ~15) == x0 && (p.getZ() & ~15) == z0;
        }

        void put(int x, int y, int z, BlockState s) {
            BlockPos p = d.pos(x, y, z);
            if (here(p) && b.isOpen(p) && (y > 1 || b.get(p.below()).canOcclude())) b.force(p, cold(s));
        }

        void mourner(int x, int y, int z, int dx, int dz) {
            BlockPos p = d.pos(x, y, z);
            if (!here(p)) return;
            if (y == 1 && z > 20 && d.hash(x, 9, z) < 0.13) Dom.weeper(b, p, d.way(dx, dz));                         // nobody knows which of them are stone
            else figure(b, p, d.way(dx, dz));
        }

        void weeper(int x, int y, int z, int dx, int dz) {
            BlockPos p = d.pos(x, y, z);
            if (here(p)) Dom.weeper(b, p, d.way(dx, dz));
        }

        /** The wheel of candles that hung here has come down on the benches. */
        private static double fallen(int x, int z) {
            return Math.hypot(x - 2, z - 46);
        }

        void nave() {
            for (int z = 27; z <= 55; z += 2) for (int side = -1; side <= 1; side += 2) for (int x = 2; x <= 5; x++) {          // benches; some rows are not empty
                double k = d.hash(side * x, 3, z), crash = fallen(side * x, z);
                if (crash < 3.7) {
                    put(side * x, 1, z, crash > 2.4 ? Plan.slab(() -> Blocks.POLISHED_DEEPSLATE_SLAB, k < 0.5) : k < 0.45 ? Plan.slab(() -> Blocks.DARK_OAK_SLAB, false) : k < 0.6 ? Plan.candles(1) : Brush.AIR);
                    continue;
                }
                if (k < 0.10) continue;
                boolean over = k > 0.96;
                put(side * x, 1, z, Brush.stairs(() -> Blocks.DARK_OAK_STAIRS, over ? d.way(1, 0) : d.way(0, -1), over));
                if (x == 4 && d.hash(side, 4, z) < 0.22) mourner(side * x, 1, z + 1, 0, 1);
            }
            for (int z = 23; z < 87; z++) if (d.hash(0, 5, z) < 0.85) put(0, 1, z, Blocks.CARPET.pick(z > 60 ? DyeColor.RED : d.hash(1, 5, z) < 0.5 ? DyeColor.RED : DyeColor.BLACK).defaultBlockState());
            for (int z = 22; z <= 92; z++) {
                int bay = Math.floorMod(z - CROSS + 1, BAY);
                if (bay != 0 || Math.abs(z - CROSS) < 9) continue;
                for (int side = -1; side <= 1; side += 2) {                                                  // at every pier a figure on a plinth, and a light at its feet
                    put(side * 5, 1, z, trim());
                    mourner(side * 5, 2, z, -side, 0);
                    put(side * 5, 1, z + 1, z % 2 == 0 ? SHRINE.get().defaultBlockState() : Blocks.SOUL_LANTERN.defaultBlockState());
                    put(side * 12, 1, z, SHRINE.get().defaultBlockState());
                    mourner(side * 9, 1, z, side, 0);
                }
            }
            for (int z = 32; z <= 84; z += 14) {                                                              // wheels of iron and candles on chains from the vault
                if (Math.abs(z - CROSS) < 8) continue;
                for (int y = z == 46 ? 25 : 18; y <= 31; y++) put(0, y, z, Brush.CHAIN);
                if (z == 46) continue;
                put(0, 17, z, WALL.get().defaultBlockState());
                for (int x = -3; x <= 3; x++) for (int w = -3; w <= 3; w++) {
                    double r = Math.hypot(x, w);
                    if (Math.abs(r - 3) < 0.6) put(x, 17, z + w, Plan.slab(() -> Blocks.POLISHED_DEEPSLATE_SLAB, true));
                    else if ((x == 0) != (w == 0) && r < 3) put(x, 17, z + w, Brush.CHAIN.setValue(RotatedPillarBlock.AXIS, (x == 0 ? d.east : d.site.side()).getAxis()));
                    if (Math.abs(r - 3) < 0.6 && (x + w) % 2 == 0) put(x, 18, z + w, Plan.candles(3));
                }
            }
            for (int k = 0; k < 60; k++) {                                                                    // what lies under the holes in the roof
                int x = (int) (d.hash(k, 11, 1) * 13) - 6, z = 33 + (int) (d.hash(k, 11, 2) * 24);
                if (!d.hole(x, z) && d.hash(k, 11, 3) < 0.8) continue;
                put(x, 1, z, k % 4 == 0 ? Plan.slab(SLAB, false) : k % 4 == 1 ? Plan.drift(b.in(2, 6)) : k % 4 == 2 ? d.stone(x, 30, z) : Brush.stairs(STAIRS, b.side(), b.chance(0.4)));
                if (k % 7 == 2) put(x, 2, z, d.stone(x, 31, z));
            }
        }

        void rest() {
            for (int side = -1; side <= 1; side += 2) {
                for (int z = 24; z <= 92; z++) for (int in = 0; in < 4; in++) {                               // light from the aisle windows
                    int bay = Math.floorMod(z - CROSS + 1, BAY);
                    if (bay < 2 || bay > 5 || Math.abs(z - CROSS) < 9 || d.hash(side * in, 6, z) > 1.04 - in * 0.2) continue;
                    Glass g = HUES[Math.floorMod(Math.floorDiv(z, BAY) + (side > 0 ? 3 : 0) + 4, HUES.length)];
                    put(side * (13 - in), 1, z, CathedralBlocks.STAINED_LIGHT_SNOW.get().defaultBlockState().setValue(StainedLightBlock.TINT, Cathedral.tint(g)));
                }
                for (int x = 11; x <= 27; x += 4) for (int w = -1; w <= 1; w += 2) mourner(side * x, 1, CROSS + w * 5, 0, -w);                                  // two rows of them in the arms of the cross
                for (int x = 10; x <= 28; x += 6) put(side * x, 1, CROSS, SHRINE.get().defaultBlockState());
                // outside: a line of them on both sides of the great door, and lamps with a cold flame
                for (int z = -4; z >= -7; z -= 3) mourner(side * 17, 1, z, z == -4 ? 0 : -side, z == -4 ? -1 : 0);
                mourner(side * 17, -1, -10, 0, -1);
                for (int w = -1; w <= 1; w += 2) mourner(side * 37, 0, CROSS + w * 5, side, 0);
                put(side * 5, 1, -3, Blocks.SOUL_CAMPFIRE.defaultBlockState());
                for (int k = 0; k < 4; k++) {
                    int z = 29 + k * 21;
                    put(side * 21, 1, z, Blocks.SOUL_LANTERN.defaultBlockState());
                }
                mourner(side * 8, 1, 4, 0, -1);
                put(side * 19, 27, 5, Blocks.CHEST.defaultBlockState());
                if (here(d.pos(side * 19, 27, 5))) b.stock(d.pos(side * 19, 27, 5), "abbey_store");
                put(side * 14, 52, 7, Blocks.CHEST.defaultBlockState());
                if (here(d.pos(side * 14, 52, 7))) b.stock(d.pos(side * 14, 52, 7), "altar");
            }
            for (int x = -10; x <= 10; x += 10) {                                                              // the three chapels
                put(x, 1, 105, trim());
                put(x, 2, 105, Plan.candles(4));
                put(x + 1, 1, 105, SHRINE.get().defaultBlockState());
                mourner(x - 1, 1, 104, 0, -1);
            }
            for (int k = 0; k < 40; k++) {                                                                    // cobwebs and frost where nobody dusts
                int x = (int) (d.hash(k, 12, 1) * 27) - 13, z = 23 + (int) (d.hash(k, 12, 2) * 76), y = 6 + (int) (d.hash(k, 12, 3) * 9);
                BlockPos p = d.pos(x, y, z);
                if (here(p) && b.get(p).isAir() && b.get(p.above()).canOcclude()) {
                    if (k % 2 == 0) b.force(p, Blocks.COBWEB.defaultBlockState());
                    else b.icicle(p, b.in(1, 3));
                }
            }
            for (int side = -1; side <= 1; side += 2) {
                BlockPos board = d.pos(side * 7, 3, -3);
                if (here(board)) Clutter.plaque(b, board, d.east.getOpposite(), side < 0 ? "abbey.count" : "abbey.door");
            }
            for (int y = 24; y <= 33; y++) {                                                                    // one lantern in the porch, a very long way up
                BlockPos lamp = d.pos(0, y, 9);
                if (here(lamp) && b.get(lamp).isAir()) b.force(lamp, y == 24 ? Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true) : Brush.CHAIN);
            }
            BlockPos bench = d.pos(0, 13, 16);                                                                 // where the organist sat
            if (here(bench)) {
                b.force(bench.relative(d.east), Blocks.DARK_OAK_PLANKS.defaultBlockState());
                b.force(bench.relative(d.east).above(), Plan.candles(2));
                b.force(bench, Brush.stairs(() -> Blocks.DARK_OAK_STAIRS, d.east.getOpposite(), false));
                Clutter.lectern(b, bench.relative(d.site.side(), 2), d.east.getOpposite(), "elegy");
                mourner(-3, 13, 15, 0, 1);
            }
        }
    }
}
