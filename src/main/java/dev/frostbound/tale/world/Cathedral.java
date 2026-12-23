package dev.frostbound.tale.world;

import dev.frostbound.tale.ArchiveBlocks;
import dev.frostbound.tale.CathedralBlocks;
import dev.frostbound.tale.CathedralBlocks.Glass;
import dev.frostbound.tale.LoreBooks;
import dev.frostbound.tale.StainedLightBlock;
import dev.frostbound.tale.StainedLightBlock.Tint;
import dev.frostbound.tale.TallFrostPlantBlock;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;

/** The Stained-Glass Cathedral Glade: a sanctuary that the forest has taken back, the cloisters that led to it, and the shrines somebody still tends. */
final class Cathedral {
    private static final Supplier<? extends Block> ASHLAR = CathedralBlocks.CATHEDRAL_MOSSY_ASHLAR, STAIRS = CathedralBlocks.CATHEDRAL_MOSSY_ASHLAR_STAIRS, SLAB = CathedralBlocks.CATHEDRAL_MOSSY_ASHLAR_SLAB,
        WALL = CathedralBlocks.CATHEDRAL_MOSSY_ASHLAR_WALL, PILLAR = CathedralBlocks.CARVED_GOTHIC_PILLAR, SHRINE = CathedralBlocks.SANCTUARY_CANDLE_SHRINE;
    private static final BlockState LEAVES = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    private static final Glass[] LIGHTS = {Glass.RUBY, Glass.EMERALD, Glass.GOLD, Glass.AMETHYST, Glass.SAPPHIRE};
    private static final int NONE = Integer.MIN_VALUE;

    private Cathedral() {}

    static BlockState stone(Brush b) {
        double k = b.random().nextDouble();
        return (k < 0.84 ? ASHLAR.get() : k < 0.92 ? Blocks.MOSSY_STONE_BRICKS : k < 0.97 ? Blocks.MOSSY_COBBLESTONE : Blocks.CRACKED_STONE_BRICKS).defaultBlockState();
    }

    private static BlockState shaft() {
        return Brush.pillar(PILLAR, Direction.Axis.Y);
    }

    private static BlockState glass(Glass g) {
        return CathedralBlocks.STAINED.get(g).get().defaultBlockState();
    }

    private static Tint tint(Glass g) {
        return switch (g) {
            case RUBY, ROSE_MOSAIC -> Tint.RUBY;
            case GOLD -> Tint.GOLD;
            case EMERALD -> Tint.EMERALD;
            case SAPPHIRE -> Tint.SAPPHIRE;
            case AMETHYST -> Tint.AMETHYST;
        };
    }

    /** Height of a pointed arch above its springers, {@code x} blocks from the middle: two arcs that meet at {@code rise}. */
    static double pointed(double x, double half, double rise) {
        double r = (rise * rise + half * half) / (2 * half), d = Math.abs(x) + r - half;
        return Math.sqrt(Math.max(0, r * r - d * d));
    }

    // ------------------------------------------------------------------------- small growth
    /** Ivy down a face, from {@code top} as far as the wall goes. {@code wall} is the side the stone is on. */
    static void ivy(Brush b, BlockPos top, Direction wall, int length) {
        BlockState vine = Blocks.VINE.defaultBlockState().setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(wall), true);
        for (int k = 0; k < length; k++) {
            BlockPos q = top.below(k);
            BlockState behind = b.get(q.relative(wall));
            if (!b.get(q).isAir() || !behind.isFaceSturdy(b.level(), q.relative(wall), wall.getOpposite()) || behind.getBlock() instanceof net.minecraft.world.level.block.TransparentBlock) return;
            b.force(q, vine);
        }
    }

    static void rose(Brush b, BlockPos at) {
        if (!b.isOpen(at) || !b.isOpen(at.above()) || !b.get(at.below()).canOcclude()) return;
        if (!b.get(at.below()).is(Blocks.GRASS_BLOCK)) b.force(at.below(), Blocks.PODZOL.defaultBlockState());
        if (b.chance(0.72)) {
            BlockState tall = CathedralBlocks.TALL_CRIMSON_FROST_ROSE.get().defaultBlockState();
            b.force(at, tall.setValue(TallFrostPlantBlock.HALF, DoubleBlockHalf.LOWER));
            b.force(at.above(), tall.setValue(TallFrostPlantBlock.HALF, DoubleBlockHalf.UPPER));
        } else {
            b.force(at, CathedralBlocks.CRIMSON_FROST_ROSE.get().defaultBlockState());
        }
    }

    // ------------------------------------------------------------------------- the nave
    private static final int WIDE = 9, SPRING = 9, HIGH = 13, RIDGE = 20, WEST = -18, EAST = 18, BAY = 6;

    /** The church, with its altar {@code ahead} of whoever stands in the middle of it. */
    static boolean nave(Brush at, Direction ahead) {
        BlockPos middle = new BlockPos((at.at().getX() & ~15) + 8, at.at().getY(), (at.at().getZ() & ~15) + 8);
        int low = Integer.MAX_VALUE, high = NONE, sum = 0, n = 0;
        for (int l = -18; l <= 18; l += 6) for (int w = -9; w <= 9; w += 9) {
            BlockPos q = middle.relative(ahead, l).relative(ahead.getClockWise(), w);
            int y = at.ground(q.getX(), q.getZ(), NONE);
            if (y == NONE || !at.level().getFluidState(q.atY(y + 1)).isEmpty()) return false;
            low = Math.min(low, y);
            high = Math.max(high, y);
            sum += y;
            n++;
        }
        if (high - low > 12) return false;
        Brush b = new Brush(at.level(), at.random(), middle.atY(Math.round((float) sum / n)));
        new Nave(b, new Plan(b, b.at(), ahead)).build();
        return true;
    }

    /** On the plan v runs from the west front to the altar, u across. */
    private static final class Nave {
        private final Brush b;
        private final Plan p;
        private final int fallen;                                                                      // the side whose third bay has come down
        private final int[][] top = new int[2][EAST - WEST + 1];

        Nave(Brush b, Plan p) {
            this.b = b;
            this.p = p;
            this.fallen = b.random().nextInt(2);
            for (int side = 0; side < 2; side++) for (int v = WEST; v <= EAST; v++) {
                double ruin = Math.max(0, (2 - v) / 20.0) * 5 + (side == fallen ? Math.max(0, 5 - Math.abs(v + 8)) * 1.6 : 0);
                top[side][v - WEST] = Math.clamp((int) Math.round(HIGH - ruin + b.random().nextDouble() * 1.8 - 0.6), 3, HIGH);
            }
        }

        void build() {
            floor();
            walls();
            piers();
            ribs();
            front();
            for (int side = -1; side <= 1; side += 2) transept(side);
            apse();
            altar();
            crypt();
            trees();
            pews();
            furnish();
            p.finish();
            overgrow();
        }

        private void floor() {
            for (int u = -WIDE - 1; u <= WIDE + 1; u++) for (int v = WEST - 1; v <= EAST + 1; v++) {
                for (int y = 24; y >= 1; y--) p.clear(u, v, y);
                if (Math.abs(u) == WIDE + 1 || v == WEST - 1 || v == EAST + 1) {
                    b.footing(p.at(u, v, 0), 9, () -> stone(b));
                    continue;
                }
                boolean aisle = Math.abs(u) <= 2, worn = Math.floorMod(Math.floorDiv(u + 20, 3) * 7 + Math.floorDiv(v + 20, 3) * 5, 8) < 3;
                p.put(u, v, 0, aisle ? b.chance(0.8) ? ArchiveBlocks.SNOW_DUSTED_FLAGSTONE.get() : Blocks.MOSSY_COBBLESTONE
                    : worn ? Blocks.MOSSY_COBBLESTONE : b.chance(0.5) ? ArchiveBlocks.SNOW_DUSTED_FLAGSTONE.get() : b.chance(0.3) ? Blocks.MOSS_BLOCK : ASHLAR.get());
                b.footing(p.at(u, v, -1), 8, () -> stone(b));
            }
        }

        private void walls() {
            for (int side = 0; side < 2; side++) for (int v = WEST; v <= EAST; v++) {
                int u = side == 0 ? -WIDE : WIDE, h = top[side][v - WEST];
                for (int y = 1; y <= h; y++) p.put(u, v, y, stone(b));
                for (int y = 1; y <= 2; y++) p.open(u + Integer.signum(u), v, y, y == 2 ? Brush.stairs(STAIRS, u > 0 ? p.right.getOpposite() : p.right, false) : stone(b));   // a plinth outside
            }
            int k = b.random().nextInt(5);
            for (int v0 = WEST + 6; v0 <= EAST - 6; v0 += BAY) for (int side = 0; side < 2; side++) window(side, v0, LIGHTS[Math.floorMod(k++ + side * 2, 5)]);
        }

        /** Two lancets with a quatrefoil over them, one glass for most of it and a second for some of the panes. */
        private void window(int side, int v0, Glass g) {
            int u = side == 0 ? -WIDE : WIDE;
            Glass other = b.any(Glass.ROSE_MOSAIC, Glass.ROSE_MOSAIC, b.any(LIGHTS));
            Direction out = side == 0 ? p.right.getOpposite() : p.right;
            for (int v = v0 - 2; v <= v0 + 2; v++) for (int y = 3; y <= 12; y++) {
                int d = Math.abs(v - v0);
                boolean lancet = d > 0 && y <= (d == 1 ? 8 : 7), foil = y >= 9 && (d == 0 && y >= 9 && y <= 11 || d == 1 && y == 10);
                if (y > top[side][v - WEST] - 1 || !lancet && !foil) continue;
                boolean gone = b.chance(top[side][v0 - WEST] < 10 ? 0.35 : 0.03);
                p.put(u, v, y, gone ? Brush.AIR : glass(foil ? Glass.ROSE_MOSAIC : (y / 2 + d) % 3 == 0 ? other : g));
            }
            for (int v = v0 - 3; v <= v0 + 3; v++) if (Math.abs(v - v0) != 0) {                         // the sill
                p.open(u + (side == 0 ? 1 : -1), v, 2, Brush.stairs(STAIRS, out, true));
            }
            // and its light on the floor
            for (int w = 1; w <= 5; w++) for (int v = v0 - 2; v <= v0 + 2; v++) {
                int uu = u + (side == 0 ? w : -w), vv = v + (w + 1) / 3;
                if (top[side][v0 - WEST] < 9 || !b.chance(1.05 - w * 0.12)) continue;
                p.open(uu, vv, 1, CathedralBlocks.STAINED_LIGHT_SNOW.get().defaultBlockState().setValue(StainedLightBlock.TINT, tint(v < v0 ? g : other == Glass.ROSE_MOSAIC ? g : other)));
            }
        }

        private static int[] bays() {
            int[] out = new int[(EAST - WEST) / BAY];
            for (int k = 0; k < out.length; k++) out[k] = WEST + 3 + k * BAY;
            return out;
        }

        /** Bundled shafts against the wall between the windows, and outside the buttresses that hold them up. */
        private void piers() {
            for (int v : bays()) for (int side = 0; side < 2; side++) {
                int s = side == 0 ? -1 : 1, h = Math.min(top[side][v - WEST], HIGH);
                for (int y = 1; y <= Math.min(h, SPRING + 1); y++) {
                    p.put(s * (WIDE - 1), v, y, y <= 1 || y == SPRING ? stone(b) : shaft());
                    p.put(s * (WIDE - 1), v + 1, y, y <= 1 || y == SPRING ? stone(b) : shaft());
                    if (y <= SPRING) p.put(s * (WIDE - 2), v, y, y == 1 || y == SPRING ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : shaft());
                }
                Direction out = s > 0 ? p.right : p.right.getOpposite();
                p.open(s * (WIDE - 2), v + 1, 1, stone(b));
                int stump = Math.min(h - 3, 8);
                if (stump < 4) continue;
                for (int y = -1; y <= stump; y++) for (int w = 2; w <= 4; w++) {                        // flying buttress: a pier that steps back, and a half arch to the wall
                    if (w == 2 && y < stump - 1 || w == 4 && y > stump - 3) continue;
                    BlockPos q = p.at(s * (WIDE + w), v, y);
                    if (y <= 0) b.footing(q, 9, () -> stone(b));
                    else p.set(q, y == stump && w == 3 ? shaft() : stone(b));
                }
                p.open(s * (WIDE + 4), v, stump - 2, Brush.stairs(STAIRS, out.getOpposite(), false));
                p.put(s * (WIDE + 3), v, stump + 1, WALL);
                for (int w = 1; w <= 2; w++) p.put(s * (WIDE + w), v, stump + 3 - w, Brush.stairs(STAIRS, out.getOpposite(), false));
                p.put(s * (WIDE + 1), v, stump + 1, stone(b));
            }
        }

        /** Pointed ribs from pier to pier across the nave. Those by the altar still stand, the others have lost their middle; between them hang scraps of the vault. */
        private void ribs() {
            int[] bays = bays();
            for (int k = 0; k < bays.length; k++) {
                int v = bays[k];
                double half = WIDE - 1, rise = RIDGE - SPRING;
                boolean whole = k >= bays.length - 2 || k == bays.length - 3 && b.chance(0.6);
                for (int side = 0; side < 2; side++) {
                    int s = side == 0 ? -1 : 1;
                    if (top[side][v - WEST] < SPRING + 1) continue;
                    int stop = whole ? 0 : b.in(2, 5);
                    for (int x = (int) half - 1; x >= stop; x--) {
                        int y0 = SPRING + (int) Math.round(pointed(x + 1, half, rise)), y1 = SPRING + (int) Math.round(pointed(x, half, rise));
                        for (int y = y0 + (y1 > y0 ? 1 : 0); y <= y1 + 1; y++) p.put(s * x, v, y, y == y1 + 1 && y1 - y0 <= 1 && x > 0 ? Brush.stairs(STAIRS, s > 0 ? p.right.getOpposite() : p.right, false) : stone(b));
                        if (y1 - y0 <= 1) p.open(s * x, v, y1 - 1, Brush.stairs(STAIRS, s > 0 ? p.right : p.right.getOpposite(), true));
                        if (x == stop && !whole && b.chance(0.7)) b.icicle(p.at(s * x, v, y0 - 1), b.in(1, 3));
                    }
                }
                if (whole) {
                    p.put(0, v, RIDGE, Blocks.CHISELED_STONE_BRICKS);
                    if (k < bays.length - 1) for (int w = 1; w < BAY; w++) if (b.chance(0.85)) p.put(0, v + w, RIDGE + 1, Brush.pillar(PILLAR, p.ahead.getAxis()));
                    b.hang(p.at(0, v, RIDGE - 1), b.in(4, 7), () -> Blocks.LANTERN);
                }
            }
            // what is left of the webs, always starting at the wall
            for (int side = 0; side < 2; side++) for (int v = WEST + 3; v <= EAST; v++) {
                int s = side == 0 ? -1 : 1, h = top[side][v - WEST];
                if (h < HIGH - 1) continue;
                double wave = 0.5 + 0.5 * Math.sin(v * 0.9 + side * 2.1) * Math.cos(v * 0.37 + side);
                int far = WIDE - 1 - (int) Math.round(wave * (v > 6 ? 5 : 3.4));
                for (int x = WIDE - 1; x >= far; x--) {
                    int y = Math.max(HIGH - 1, SPRING + 1 + (int) Math.round(pointed(x, WIDE - 1, RIDGE - SPRING)));
                    if (y > RIDGE) continue;
                    p.open(s * x, v, y, x == far ? Plan.slab(SLAB, true) : stone(b));
                    if (x < WIDE - 1 && y - 1 > SPRING + 1 + (int) Math.round(pointed(x + 1, WIDE - 1, RIDGE - SPRING))) p.open(s * x, v, y - 1, stone(b));
                    if (x < WIDE - 1 && b.chance(0.10)) b.icicle(p.at(s * x, v, y - 1), b.in(1, 3));
                    else if (b.chance(0.12)) for (BlockPos q : BlockPos.betweenClosed(p.at(s * x, v, y - 1), p.at(s * x, v, y - b.in(1, 2)))) b.open(q, LEAVES);
                }
            }
        }

        /** The west front: a pointed door between the stumps of two towers. */
        private void front() {
            for (int side = 0; side < 2; side++) {
                int s = side == 0 ? -1 : 1, h = b.in(11, 19);
                for (int u = 6; u <= WIDE + 1; u++) for (int v = WEST - 2; v <= WEST + 1; v++) {
                    b.footing(p.at(s * u, v, 0), 9, () -> stone(b));
                    int here = h - (int) (b.random().nextDouble() * 3) - (u == 6 ? 3 : 0);
                    boolean hollow = (u == 7 || u == 8) && (v == WEST - 1 || v == WEST);
                    for (int y = 1; y <= here; y++) {
                        boolean corner = (u == 6 || u == WIDE + 1) && (v == WEST - 2 || v == WEST + 1);
                        if (!hollow || y < 2) p.put(s * u, v, y, corner && y > 2 ? shaft() : stone(b));
                        else p.put(s * u, v, y, Brush.AIR);
                    }
                }
                for (int y = 5; y <= 8; y++) p.put(s * 8, WEST - 2, y, y == 8 ? glass(Glass.ROSE_MOSAIC) : glass(side == 0 ? Glass.SAPPHIRE : Glass.RUBY));
            }
            for (int u = -5; u <= 5; u++) for (int v = WEST - 1; v <= WEST; v++) {
                int arch = 5 + (int) Math.round(pointed(u, 3.6, 5)), wall = 12 - b.in(0, 2) - Math.abs(u) / 3;
                for (int y = 1; y <= wall; y++) {
                    if (Math.abs(u) <= 3 && y < arch) p.clear(u, v, y);
                    else p.put(u, v, y, Math.abs(u) == 4 && y < 6 ? shaft() : stone(b));
                }
            }
        }

        /** An arm of the cross, with a gable window of its own and an altar where the smaller feasts were kept. */
        private void transept(int s) {
            int near = WIDE, far = WIDE + 8, v0 = 1, v1 = 9, mid = 5;
            boolean ruined = (s < 0 ? 0 : 1) == fallen;
            for (int w = near; w <= far; w++) for (int v = v0; v <= v1; v++) {
                boolean wall = w == far || v == v0 || v == v1;
                for (int y = 20; y >= 1; y--) if (w > near || Math.abs(v - mid) <= 3) p.clear(s * w, v, y);
                p.put(s * w, v, 0, b.chance(0.6) ? ArchiveBlocks.SNOW_DUSTED_FLAGSTONE.get() : b.chance(0.5) ? Blocks.MOSSY_COBBLESTONE : ASHLAR.get());
                b.footing(p.at(s * w, v, -1), 9, () -> stone(b));
                if (w == near) continue;
                int h = w == far ? 16 - (int) (Math.abs(v - mid) * 1.1) : 10;
                if (ruined) h -= (int) Math.round(3 + 2.5 * Math.sin(w * 1.3 + v));
                if (wall) for (int y = 1; y <= h; y++) p.put(s * w, v, y, (w == far || w == near + 1) && (v == v0 || v == v1) ? shaft() : stone(b));
                if (wall && h >= 10) p.put(s * w, v, h + 1, w == far ? Brush.stairs(STAIRS, v > mid ? p.ahead.getOpposite() : v < mid ? p.ahead : p.ahead, false) : Plan.slab(SLAB, false));
            }
            for (int v = mid - 4; v <= mid + 4; v++) {                                                    // the arch that opens into the nave
                int arch = 6 + (int) Math.round(pointed(v - mid, 3.6, 6));
                for (int y = 1; y <= HIGH; y++) p.put(s * near, v, y, y < arch && Math.abs(v - mid) <= 3 ? Brush.AIR : Math.abs(v - mid) == 4 ? shaft() : stone(b));
            }
            Glass g = s < 0 ? Glass.SAPPHIRE : Glass.RUBY;
            for (int v = -3; v <= 3; v++) for (int y = -3; y <= 3; y++) {                                  // a smaller rose
                double d = Math.hypot(v, y);
                int yy = 9 + y;
                if (d > 3.4 || p.get(s * far, mid + v, yy).isAir()) continue;
                p.put(s * far, mid + v, yy, d > 2.6 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : d < 0.8 ? glass(Glass.GOLD) : Math.floorMod(v + y, 2) == 0 ? glass(g) : glass(Glass.ROSE_MOSAIC));
            }
            for (int w = near + 3; w <= far - 2; w += 3) for (int side = 0; side < 2; side++) {               // lancets in its flanks
                int v = side == 0 ? v0 : v1;
                for (int y = 3; y <= 7; y++) if (!p.get(s * w, v, y).isAir()) p.put(s * w, v, y, glass(y == 7 ? Glass.ROSE_MOSAIC : side == 0 ? Glass.EMERALD : Glass.AMETHYST));
            }
            for (int v = mid - 1; v <= mid + 1; v++) {
                p.put(s * (far - 1), v, 1, v == mid ? SHRINE.get().defaultBlockState() : Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
                if (v != mid) p.put(s * (far - 1), v, 2, Plan.candles(b.in(2, 4)));
            }
            for (int k = 0; k < 6; k++) p.open(s * b.in(near + 1, far - 2), b.in(v0 + 1, v1 - 1), 1, k < 3 ? CathedralBlocks.STAINED_LIGHT_SNOW.get().defaultBlockState().setValue(StainedLightBlock.TINT, tint(g))
                : k < 5 ? Plan.slab(SLAB, false) : stone(b));
            rose(b, p.at(s * (far - 1), v0 + 1, 1));
            rose(b, p.at(s * (far - 1), v1 - 1, 1));
            if (ruined) b.icicle(p.at(s * (near + 2), v0 + 1, 9), 2);
        }

        /** Benches for the guests, white ribbon on the ends of the rows. A few have been pushed over. */
        private void pews() {
            for (int v = WEST + 5; v <= 0; v += 2) for (int s = -1; s <= 1; s += 2) for (int u = 3; u <= 5; u++) {
                if (!p.get(s * u, v, 1).isAir() && !p.get(s * u, v, 1).is(CathedralBlocks.STAINED_LIGHT_SNOW.get()) || b.chance(0.14)) continue;
                boolean over = b.chance(0.06);
                p.put(s * u, v, 1, Brush.stairs(() -> Blocks.DARK_OAK_STAIRS, over ? p.ahead : p.ahead.getOpposite(), over));
                if (u == 3 && b.chance(0.5)) p.open(s * 2, v, 1, b.chance(0.5) ? CathedralBlocks.CRIMSON_FROST_ROSE.get().defaultBlockState() : Plan.candles(1));
            }
            for (int v = WEST + 2; v <= 10; v++) if (b.chance(0.72)) p.open(0, v, 1, Blocks.CARPET.pick(net.minecraft.world.item.DyeColor.WHITE).defaultBlockState());   // the runner for the bride
            Clutter.plaque(b, p.at(-5, WEST - 2, 2), p.ahead.getOpposite(), "abbey.banns");
        }

        /** The altar wall, whole to the tip of its gable, with the rose. */
        private void apse() {
            for (int u = -WIDE - 1; u <= WIDE + 1; u++) {
                int h = 22 - (int) Math.round(Math.abs(u) * 0.95);
                for (int y = 1; y <= h; y++) p.put(u, EAST, y, stone(b));
                p.put(u, EAST, h + 1, u == 0 ? stone(b) : Brush.stairs(STAIRS, u > 0 ? p.right.getOpposite() : p.right, false));
            }
            p.put(0, EAST, 24, WALL);
            for (int s = -1; s <= 1; s += 2) {
                for (int y = 1; y <= 17; y++) p.put(s * (WIDE + 1), EAST, y, y == 17 ? WALL.get().defaultBlockState() : shaft());
                for (int y = 1; y <= 12; y++) p.put(s * 7, EAST - 1, y, y == 12 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : shaft());
            }
            int c = 13;
            Glass[] wheel = {Glass.RUBY, Glass.GOLD, Glass.EMERALD, Glass.SAPPHIRE, Glass.AMETHYST, Glass.RUBY, Glass.GOLD, Glass.SAPPHIRE, Glass.EMERALD, Glass.ROSE_MOSAIC, Glass.AMETHYST, Glass.SAPPHIRE};
            for (int u = -6; u <= 6; u++) for (int y = -6; y <= 6; y++) {
                double d = Math.sqrt(u * u + y * y);
                if (d > 6.3) continue;
                BlockState s;
                if (d > 5.4) s = Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
                else if (d < 1.2) s = glass(Glass.ROSE_MOSAIC);
                else if (d > 1.9 && d < 2.6 && (Math.abs(u) == 2 && Math.abs(y) == 0 || Math.abs(y) == 2 && u == 0 || Math.abs(u) == Math.abs(y))) s = stone(b);
                else if (d > 4.2 && Math.abs(u) == Math.abs(y)) s = stone(b);
                else s = glass(wheel[Math.floorMod((int) Math.floor((Math.atan2(y, u) + Math.PI) / (Math.PI / 6) + 0.5), 12)]);
                p.put(u, EAST, c + y, s);
            }
            // its colours on the steps of the altar
            for (int u = -5; u <= 5; u++) for (int v = 5; v <= 10; v++) if (b.chance(0.5)) {
                p.open(u, v, 1, CathedralBlocks.STAINED_LIGHT_SNOW.get().defaultBlockState().setValue(StainedLightBlock.TINT, Tint.values()[Math.floorMod((u + 5) / 2 + v / 3, 5)]));
            }
        }

        private void altar() {
            for (int u = -6; u <= 6; u++) for (int v = 11; v < EAST; v++) {
                int h = v >= 13 && Math.abs(u) <= 5 ? 2 : 1;
                for (int y = 1; y <= h; y++) p.put(u, v, y, stone(b));
                if (v == 11 && Math.abs(u) <= 5) p.put(u, v, 1, Brush.stairs(STAIRS, p.ahead, false));
                if (v == 13 && Math.abs(u) <= 4) p.put(u, v, 2, Brush.stairs(STAIRS, p.ahead, false));
            }
            for (int u = -2; u <= 2; u++) {
                p.put(u, 15, 3, Math.abs(u) == 2 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Brush.pillar(PILLAR, p.right.getAxis()));
                p.put(u, 15, 4, u == 0 ? Blocks.CANDLE_CAKE.defaultBlockState() : Plan.candles(b.in(2, 4)));
            }
            p.put(0, 15, 4, Blocks.GOLD_BLOCK.defaultBlockState());
            p.put(0, 15, 5, Plan.candles(3));
            for (int s = -1; s <= 1; s += 2) {
                p.put(s * 4, 14, 3, SHRINE);
                p.put(s * 5, 16, 3, shaft());
                p.put(s * 5, 16, 4, SHRINE);
                p.put(s * 3, 16, 3, Plan.candles(b.in(2, 4)));
            }
            p.put(-2, 14, 3, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, p.ahead.getOpposite()).setValue(LecternBlock.HAS_BOOK, true));
            if (b.level().getBlockEntity(p.at(-2, 14, 3)) instanceof LecternBlockEntity desk) desk.setBook(LoreBooks.of(b.chance(0.6) ? "king" : "warmth"));
            p.put(2, 16, 3, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, p.ahead.getOpposite()));
            b.stock(p.at(2, 16, 3), "altar");
        }

        /** Behind the altar one of the flagstones is a trapdoor. */
        private void crypt() {
            int deep = -9;
            if (!b.reach(p.at(0, EAST - 1, deep))) return;
            for (int u = -5; u <= 5; u++) for (int v = 3; v <= 14; v++) for (int y = deep - 1; y <= deep + 5; y++) {           // the vault itself
                boolean shell = Math.abs(u) == 5 || v == 3 || v == 14 || y == deep - 1 || y == deep + 5;
                boolean corbel = y == deep + 4 && Math.abs(u) == 4;
                p.put(u, v, y, shell ? stone(b) : corbel ? Brush.stairs(STAIRS, u > 0 ? p.right : p.right.getOpposite(), true) : Brush.AIR);
            }
            // a stair that winds down round a pillar
            int[][] round = {{1, 1}, {1, 0}, {1, -1}, {0, -1}, {-1, -1}, {-1, 0}, {-1, 1}, {0, 1}};
            Direction[] up = {p.ahead, p.ahead, p.right, p.right, p.ahead.getOpposite(), p.ahead.getOpposite(), p.right.getOpposite(), p.right.getOpposite()};
            for (int y = 2; y >= deep - 1; y--) for (int u = -2; u <= 2; u++) for (int v = -2; v <= 2; v++) {
                int vv = 16 + v;
                if (vv > EAST - 1 && y > 0) continue;
                if (u == 0 && v == 0) p.put(u, vv, y, shaft());
                else if (Math.max(Math.abs(u), Math.abs(v)) == 2 || y == deep - 1) {
                    if (y < 1) p.put(u, vv, y, stone(b));
                } else p.put(u, vv, y, Brush.AIR);
            }
            int step = 0;
            for (int y = 1; y >= deep; y--, step++) {
                int[] c = round[Math.floorMod(step + 7, 8)];
                p.put(c[0], 16 + c[1], y, Brush.stairs(STAIRS, up[Math.floorMod(step + 7, 8)], false));
                if (y > deep) p.put(c[0], 16 + c[1], y - 1, stone(b));
            }
            for (int u = -1; u <= 1; u++) for (int v = 15; v <= 17; v++) p.put(u, v, 2, v == 15 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Plan.slab(SLAB, true));
            p.put(0, 17, 2, Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.FACING, p.ahead.getOpposite()).setValue(TrapDoorBlock.HALF, Half.TOP));
            for (int y = 1; y >= 0; y--) if (!b.get(p.at(0, 17, y)).getBlock().equals(STAIRS.get())) p.put(0, 17, y, Brush.AIR);
            for (int y = deep; y <= deep + 2; y++) for (int v = 14; v <= 14; v++) p.put(0, v, y, Brush.AIR);
            p.put(0, 14, deep + 2, Brush.stairs(STAIRS, p.right, true));
            // two tombs, shrines in the corners and what they kept
            for (int s = -1; s <= 1; s += 2) {
                for (int v = 6; v <= 8; v++) {
                    p.put(s * 3, v, deep, Blocks.CHISELED_STONE_BRICKS);
                    p.put(s * 3, v, deep + 1, v == 7 ? Plan.slab(SLAB, false) : Brush.stairs(STAIRS, v == 6 ? p.ahead : p.ahead.getOpposite(), false));
                }
                for (int v = 4; v <= 12; v += 8) p.put(s * 4, v, deep, SHRINE);
                for (int y = deep; y <= deep + 3; y++) p.put(s * 4, 10, y, shaft());
                p.put(s * 2, 4, deep, Plan.candles(b.in(2, 4)));
            }
            p.put(0, 4, deep, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, p.ahead));
            b.stock(p.at(0, 4, deep), "reliquary");
            for (int s = -1; s <= 1; s += 2) p.put(s, 4, deep, Blocks.GOLD_BLOCK.defaultBlockState());
            for (int y = deep + 1; y <= deep + 3; y++) for (int u = -1; u <= 1; u++) if (y < deep + 3 || u == 0) p.put(u, 3, y, glass(Glass.GOLD));
            for (int v = 5; v <= 13; v++) if (b.chance(0.8)) p.put(0, v, deep, Blocks.CARPET.pick(net.minecraft.world.item.DyeColor.RED).defaultBlockState());
        }

        /** Spruces have seeded themselves between the pillars. */
        private void trees() {
            for (int k = 0; k < 3; k++) {
                int s = k % 2 == 0 ? 1 : -1, v = new int[] {3, -5, -12}[k] + b.in(-1, 1), h = b.in(10, 15);
                BlockPos foot = p.at(s * 5, v, 0);
                b.force(foot, Blocks.PODZOL.defaultBlockState());
                Firs.tiers(b, foot, h, 3, b.in(3, 4), LEAVES);
                for (int y = 1; y < h; y++) b.force(foot.above(y), Brush.pillar(() -> Blocks.SPRUCE_LOG, Direction.Axis.Y));
            }
        }

        private void furnish() {
            int k = 0;
            for (int v : bays()) for (int s = -1; s <= 1; s += 2) {
                if (v > 9) continue;
                if (k++ % 3 != 2) p.open(s * (WIDE - 3), v, 1, SHRINE);
                else {
                    p.open(s * (WIDE - 3), v, 1, stone(b));
                    p.open(s * (WIDE - 3), v, 2, Plan.candles(b.in(2, 4)));
                }
                for (int w = 2; w <= 5; w++) if (b.chance(0.7)) {
                    BlockPos q = p.at(s * (WIDE - 1), v + w, 1);
                    if (b.get(q).is(CathedralBlocks.STAINED_LIGHT_SNOW.get())) b.force(q, Brush.AIR);
                    rose(b, q);
                }
            }
            for (int i = 0; i < 9; i++) {                                                              // fallen stones, tufts and small lights along the aisle
                int u = b.any(-1, 1) * b.in(3, 5), v = b.in(WEST + 3, 9);
                if (!p.get(u, v, 1).isAir()) continue;
                p.put(u, v, 1, i < 4 ? stone(b) : i < 6 ? Plan.candles(b.in(1, 3)) : Brush.stairs(STAIRS, b.side(), b.chance(0.3)));
                if (i < 2) p.open(u, v, 2, Plan.candles(b.in(2, 4)));
                if (i < 4) p.open(u + b.any(-1, 1), v, 1, b.chance(0.5) ? Plan.slab(SLAB, false) : Blocks.MOSSY_COBBLESTONE.defaultBlockState());
            }
            int bell = WEST + 1;
            BlockPos hook = p.at(0, bell - 1, 13);
            if (b.get(hook).isAir() && b.get(hook.below()).isAir()) b.force(hook, stone(b));
        }

        /** Ivy on every pier and wall, moss at their feet. Goes last, for it holds on to what stands. */
        private void overgrow() {
            for (int side = 0; side < 2; side++) for (int v = WEST + 1; v < EAST; v++) {
                int s = side == 0 ? -1 : 1, h = top[side][v - WEST];
                Direction wall = s > 0 ? p.right : p.right.getOpposite();
                if (b.chance(0.34)) ivy(b, p.at(s * (WIDE - 1), v, Math.min(h, HIGH - 2)), wall, b.in(3, 10));
                if (b.chance(0.42)) ivy(b, p.at(s * (WIDE - 2), v, b.in(5, SPRING)), wall, b.in(3, 8));
                if (b.chance(0.6)) ivy(b, p.at(s * (WIDE - 3), v, SPRING), wall, b.in(3, 9));
                if (b.chance(0.5)) ivy(b, p.at(s * (WIDE + 1), v, h), wall.getOpposite(), b.in(3, 11));
            }
            for (int u = -8; u <= 8; u++) if (b.chance(0.3)) ivy(b, p.at(u, EAST - 1, u > -7 && u < 7 ? b.in(4, 6) : b.in(8, 13)), p.ahead, b.in(2, 6));
            for (int u = -WIDE; u <= WIDE; u++) for (int v = WEST; v <= 10; v++) {
                if (Math.abs(u) > 2 && b.chance(0.06) && p.get(u, v, 0).canOcclude()) p.open(u, v, 1, Blocks.MOSS_CARPET);
            }
        }
    }

    // ------------------------------------------------------------------------- cloisters
    /** A row of pointed arches that once led somewhere. Some still have their glass, one may have a bell. */
    static boolean cloister(Brush b) {
        if (b.unevenness(6) > 5) return false;
        Plan p = new Plan(b, b.at(), b.side());
        int arches = b.in(2, 4), bell = b.in(0, 5), start = -(arches * 6) / 2;
        for (int k = 0; k <= arches; k++) {                                                             // the piers
            int u = start + k * 6, h = k == 0 || k == arches ? b.in(4, 8) : b.in(8, 10);
            for (int w = 0; w <= 1; w++) for (int v = 0; v <= 1; v++) {
                b.footing(p.at(u + w, v, 0), 7, () -> stone(b));
                for (int y = 1; y <= h - (w == 1 ? 1 : 0); y++) p.put(u + w, v, y, y > 1 && y < h - 1 && v == 0 && w == 0 ? shaft() : stone(b));
            }
            if (b.chance(0.5)) p.put(u, 0, h + 1, WALL);
        }
        for (int k = 0; k < arches; k++) {
            int u0 = start + k * 6;
            double half = 2;
            boolean broken = b.chance(0.35), glazed = !broken && b.chance(0.7), ring = !broken && k == bell;
            Glass g = b.any(LIGHTS);
            for (int u = u0 + 2; u <= u0 + 5; u++) {
                double x = u - (u0 + 3.5);
                int arch = 6 + (int) Math.round(pointed(x, half + 0.1, 3));
                boolean gap = broken && Math.abs(x) < 1;
                b.footing(p.at(u, 0, 0), 6, () -> stone(b));
                if (!gap) for (int y = arch; y <= 10 + (Math.abs(x) < 1 ? 1 : 0); y++) for (int v = 0; v <= 1; v++) p.put(u, v, y, stone(b));
                if (glazed && !ring) for (int y = 3; y < arch; y++) if (!b.chance(0.1)) p.put(u, 1, y, glass((y + u) % 4 == 0 ? Glass.ROSE_MOSAIC : g));
                if (glazed && !ring) for (int y = 1; y <= 2; y++) p.put(u, 1, y, stone(b));
                if (glazed && !ring) for (int v = 1; v <= 3; v++) if (b.chance(1.1 - v * 0.2)) {
                    BlockPos q = p.at(u, -v, 0);
                    int y = b.ground(q.getX(), q.getZ(), NONE);
                    if (y != NONE && b.get(q.atY(y)).canOcclude()) b.open(q.atY(y + 1), CathedralBlocks.STAINED_LIGHT_SNOW.get().defaultBlockState().setValue(StainedLightBlock.TINT, tint(g)));
                }
                if (gap && b.chance(0.5)) p.open(u, b.any(-1, 2), 1, stone(b));
            }
            if (ring) {
                BlockPos q = p.at(u0 + 3, 0, 6 + (int) Math.round(pointed(-0.5, 2.1, 3)) - 1);
                b.open(q, Blocks.BELL.defaultBlockState().setValue(net.minecraft.world.level.block.BellBlock.ATTACHMENT, net.minecraft.world.level.block.state.properties.BellAttachType.CEILING));
            }
            if (b.chance(0.65)) rose(b, p.at(u0 + b.in(2, 5), -1, 1));
        }
        p.open(start + 1, -1, 1, SHRINE);
        p.finish();
        for (int k = 0; k < 14; k++) {
            int u = b.in(start, start + arches * 6 + 1);
            ivy(b, p.at(u, -1, b.in(4, 10)), p.ahead, b.in(2, 7));
            ivy(b, p.at(u, 2, b.in(4, 10)), p.ahead.getOpposite(), b.in(2, 7));
        }
        return true;
    }

    /** A lone shrine under a gable of stone, with roses on both sides. */
    static boolean shrine(Brush b) {
        if (b.unevenness(3) > 3) return false;
        Plan p = new Plan(b, b.at(), b.side());
        for (int u = -2; u <= 2; u++) {
            b.footing(p.at(u, 1, 0), 5, () -> stone(b));
            int h = 5 - Math.abs(u);
            for (int y = 1; y <= h; y++) p.put(u, 1, y, Math.abs(u) == 2 ? shaft() : stone(b));
            if (u != 0) p.put(u, 1, h + 1, Brush.stairs(STAIRS, u > 0 ? p.right.getOpposite() : p.right, false));
        }
        Glass g = b.any(LIGHTS);
        p.put(0, 1, 3, glass(g));
        p.put(0, 1, 4, glass(Glass.ROSE_MOSAIC));
        p.put(0, 1, 6, WALL);
        p.put(0, 0, 1, SHRINE);
        for (int s = -1; s <= 1; s += 2) {
            p.open(s, 0, 1, Plan.candles(b.in(1, 4)));
            rose(b, p.at(s * 2, 0, 1));
            if (b.chance(0.6)) rose(b, p.at(s * 3, b.in(0, 1), 1));
        }
        for (int u = -1; u <= 1; u++) for (int v = -2; v <= 0; v++) {
            BlockPos q = p.at(u, v, 0);
            if (b.get(q).canOcclude() && b.chance(0.7)) b.force(q, ArchiveBlocks.SNOW_DUSTED_FLAGSTONE.get().defaultBlockState());
        }
        p.finish();
        ivy(b, p.at(-1, 2, 4), p.ahead.getOpposite(), 3);
        ivy(b, p.at(1, 2, 4), p.ahead.getOpposite(), 4);
        return true;
    }
}
