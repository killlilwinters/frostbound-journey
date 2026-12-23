package dev.frostbound.tale.world;

import dev.frostbound.registry.ModBlocks;
import dev.frostbound.tale.TaleBlocks;
import dev.frostbound.worldgen.feature.CanyonWalls;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/** The landmarks of the Snowglobe Terraces. */
final class Terraces {
    private static final Supplier<? extends Block> ICE = TaleBlocks.FROZEN_CASCADE_ICE, SPRING = TaleBlocks.THERMAL_SPRING_WATER, ROCK = TaleBlocks.FROSTED_LIMESTONE,
            LOG = TaleBlocks.BONSAI_PINE_LOG, LEAVES = TaleBlocks.SNOW_DUSTED_BONSAI_LEAVES;
    private static final int NONE = Integer.MIN_VALUE;

    private Terraces() {}

    // ------------------------------------------------------------------------- falls and springs
    /**
     * A waterfall that froze on its way down over the ledges, and at its foot a warm spring. Some falls hide the cave of a hermit behind the ice,
     * and over some of the springs goes a bridge.
     */
    static boolean falls(Brush b) {
        CanyonWalls.Spot spot = CanyonWalls.find(b.level(), b.random(), b.at(), 3, 40);
        if (spot == null) return false;
        BlockPos c = spot.open().below();                                                          // the ground right before the cliff
        for (int x = -12; x <= 12; x += 2) for (int z = -12; z <= 12; z += 2) {
            int y = b.ground(c.getX() + x, c.getZ() + z, NONE);
            if (y != NONE && (b.is(new BlockPos(c.getX() + x, y, c.getZ() + z), ICE) || b.is(new BlockPos(c.getX() + x, y + 1, c.getZ() + z), SPRING))) return false;
        }
        Direction out = spot.out(), side = out.getClockWise();
        int half = b.in(2, 4), r = b.in(3, 5);
        boolean pool = spring(b, c.relative(out, r), out, r + b.random().nextInt(2), r);
        boolean cave = spot.height() >= 5 && b.chance(0.4);
        if (cave) grotto(b, c, out.getOpposite(), side);
        for (int i = -half - 2; i <= half + 2; i++) fall(b, c.relative(side, i), out.getOpposite(), i, half);
        if (pool && b.chance(0.5)) bridge(b, c.relative(out, r + (r > 3 ? 1 : 0)), side, r + 4);
        if (pool) for (int s = -1; s <= 1; s += 2) if (b.chance(0.7)) shrine(b, c.relative(out, b.in(1, 2)).relative(side, s * (r + 3)));
        return true;
    }

    /** One column of the falls, from the spring up over as many ledges as there are. The outermost columns only hang down from the edge. */
    private static void fall(Brush b, BlockPos start, Direction in, int i, int half) {
        int off = Math.abs(i) - half;                                                            // 1 and 2 are the fringe
        int before = NONE;
        for (int s = -2; s <= 9; s++) {
            BlockPos p = start.relative(in, s), next = p.relative(in);
            int here = b.ground(p.getX(), p.getZ(), NONE), there = b.ground(next.getX(), next.getZ(), NONE);
            if (b.is(p.atY(start.getY()), SPRING)) here = start.getY();
            if (here == NONE || there == NONE) return;
            int drop = there - here;
            if (drop >= 3) {
                int most = off <= 0 ? drop : Math.max(1, (int) (drop * (off == 1 ? 0.6 : 0.3) + b.random().nextDouble()));
                for (int y = there; y > there - most; y--) b.open(p.atY(y), ICE);
                if (off > 0) b.icicle(p.atY(there - most), b.in(1, 2));
                BlockPos lip = p.relative(in.getOpposite());
                int front = b.ground(lip.getX(), lip.getZ(), here);
                if (off <= 0 && front < there - 2) {
                    boolean over = b.chance(0.62);
                    if (over && b.open(lip.atY(there), ICE)) b.icicle(lip.atY(there - 1), Math.min(there - front - 2, b.in(1, 4)));
                    int swell = Math.min(drop - 3, (int) Math.round((half - Math.abs(i)) * 0.5 + b.random().nextDouble()));       // the foot of the ice bulges out
                    if (s > -2) for (int y = 1; y <= swell; y++) b.open(lip.atY(Math.max(front, here) + y), ICE);
                }
                before = there;
            } else if (before != NONE && off <= (s % 3 == 0 ? 0 : -1)) {
                b.force(p.atY(here), ICE);                                                          // between two ledges the water froze as it ran
                for (int y = 1; y <= drop; y++) b.open(p.atY(here + y), ICE);
            }
            if (before != NONE && drop >= 3 && off <= 0) b.force(next.atY(there), ICE);
        }
    }

    /** A bowl of warm water, level with the ground at the foot of the cliff. Where the ground falls away, a wall of limestone holds it. */
    private static boolean spring(Brush b, BlockPos c, Direction out, int across, int along) {
        int level = c.getY(), low = 0, cells = 0;
        Set<BlockPos> water = new HashSet<>();
        double wave = b.turn();
        for (int u = -along - 2; u <= along + 2; u++) for (int v = -across - 2; v <= across + 2; v++) {
            double a = Math.atan2(v, u), edge = 1 + 0.12 * Math.sin(a * 3 + wave);
            double e = Math.sqrt((double) u * u / (along * along) + (double) v * v / (across * across)) / edge;
            BlockPos p = c.relative(out, u).relative(out.getClockWise(), v);
            int here = b.ground(p.getX(), p.getZ(), NONE);
            if (e > 1 || here == NONE) continue;
            cells++;
            if (here < level - 3) low++;
            else if (here <= level + 2) water.add(p);
        }
        if (low * 4 > cells || water.size() < 14) return false;
        for (BlockPos p : water) {
            boolean deep = true;
            for (Direction d : Direction.Plane.HORIZONTAL) deep &= water.contains(p.relative(d));
            for (int y = 5; y >= 1; y--) b.force(p.above(y), Brush.AIR);
            int depth = deep ? 2 : 1;
            for (int y = 0; y < depth; y++) b.force(p.below(y), SPRING);
            b.force(p.below(depth), ROCK);
            b.footing(p.below(depth + 1), 4, () -> ROCK.get().defaultBlockState());
        }
        for (BlockPos p : water) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {        // the rim
            BlockPos q = p.offset(x, 0, z);
            if (water.contains(q)) continue;
            int here = b.ground(q.getX(), q.getZ(), level);
            if (here > level) continue;
            b.footing(q, 7, () -> ROCK.get().defaultBlockState());
            b.force(q, ROCK);
            b.force(q.below(), ROCK);
            if (!b.isOpen(q.above())) continue;
            if (b.chance(0.12)) b.open(q.above(), TaleBlocks.FROSTED_LIMESTONE_SLAB);
            else if (b.chance(0.45)) b.snow(q);
        }
        return true;
    }

    /** A dry chamber in the rock, closed off by the falls: moss, a lamp, a sleeping place and what the hermit kept. */
    private static void grotto(Brush b, BlockPos c, Direction in, Direction side) {
        int floor = c.getY();
        for (int s = 1; s <= 7; s++) for (int v = -3; v <= 3; v++) for (int y = 0; y <= 4; y++) {
            BlockPos p = c.relative(in, s).relative(side, v).above(y);
            boolean wide = s >= 2 && s <= 6;
            boolean room = y >= 1 && (wide ? Math.abs(v) <= 2 && y <= (Math.abs(v) == 2 || s == 6 ? 2 : 3) : s == 1 && Math.abs(v) <= 1 && y <= 2);
            if (room) b.force(p, Brush.AIR);
            else if (s > 1 && !b.isOpen(p)) b.force(p, y == 0 ? b.any(Blocks.MOSS_BLOCK, Blocks.MOSSY_COBBLESTONE, Blocks.MOSS_BLOCK).defaultBlockState()
                    : b.any(Blocks.MOSSY_COBBLESTONE, Blocks.MOSS_BLOCK, Blocks.STONE, ROCK.get()).defaultBlockState());
        }
        BlockPos middle = c.relative(in, 4);
        b.hang(middle.above(3), 0, () -> Blocks.LANTERN);
        BlockPos back = c.relative(in, 6).above();
        BlockPos barrel = back.relative(side, b.any(-1, 1));
        b.force(barrel, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, in.getOpposite()));
        b.stock(barrel, "hermit_grotto");
        b.force(back, Blocks.BOOKSHELF.defaultBlockState());
        b.force(c.relative(in, 5).relative(side, 2).above(), Blocks.HAY_BLOCK.defaultBlockState());
        b.force(c.relative(in, 4).relative(side, 2).above(), Blocks.HAY_BLOCK.defaultBlockState());
        b.force(c.relative(in, 5).relative(side, -2).above(), Blocks.CRAFTING_TABLE.defaultBlockState());
        b.force(c.relative(in, 3).relative(side, -2).above(), b.any(Blocks.FURNACE, Blocks.CAULDRON).defaultBlockState());
        for (int s = 2; s <= 5; s++) for (int v = -1; v <= 1; v++) if (b.chance(0.3)) b.open(c.relative(in, s).relative(side, v).atY(floor + 1), Blocks.MOSS_CARPET.defaultBlockState());
    }

    /** A bridge of spruce, bent like a bow, with small lamps strung along both sides. */
    private static void bridge(Brush b, BlockPos c, Direction along, int half) {
        Direction across = along.getClockWise();
        for (int s = -1; s <= 1; s += 2) {
            BlockPos end = c.relative(along, s * half);
            int y = b.ground(end.getX(), end.getZ(), NONE);
            if (y == NONE || Math.abs(y - c.getY()) > 2) return;
        }
        BlockState planks = Blocks.SPRUCE_PLANKS.defaultBlockState(), slab = Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        double rise = half > 7 ? 5 : 4;                                                             // in half blocks
        for (int u = -half; u <= half; u++) {
            double t = (double) u / (half + 0.5);
            int h = (int) Math.round(rise * (1 - t * t)) + 1, y = h / 2;
            boolean step = h % 2 == 1;
            for (int v = -2; v <= 2; v++) {
                BlockPos p = c.relative(along, u).relative(across, v).above(y);
                if (Math.abs(v) == 2) {
                    if (Math.abs(u) < half) b.open(p, ModBlocks.STRING_LIGHTS.get().defaultBlockState().setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(v < 0 ? across : across.getOpposite()), true));
                    continue;
                }
                for (int k = 4; k >= 1; k--) if (!b.is(p.above(k), ICE)) b.force(p.above(k), Brush.AIR);
                b.force(p, planks);
                if (Math.abs(u) >= half - 1) b.footing(p.below(), 4, Blocks.SPRUCE_LOG::defaultBlockState);
                if (Math.abs(v) == 1) {
                    if (step) b.force(p.above(), planks);
                    b.force(p.above(step ? 2 : 1), Blocks.SPRUCE_FENCE.defaultBlockState());
                    if (Math.abs(u) == half) {
                        b.force(p.above(step ? 3 : 2), Blocks.SPRUCE_FENCE.defaultBlockState());
                        b.force(p.above(step ? 4 : 3), Blocks.LANTERN.defaultBlockState());
                    }
                } else if (step) {
                    b.force(p.above(), slab);
                }
            }
        }
        joinFences(b, c, along, across, half);
    }

    private static void joinFences(Brush b, BlockPos c, Direction along, Direction across, int half) {
        for (int u = -half; u <= half; u++) for (int v = -1; v <= 1; v += 2) for (int y = 1; y <= 6; y++) {
            BlockPos p = c.relative(along, u).relative(across, v).above(y);
            BlockState s = b.get(p);
            if (!s.is(Blocks.SPRUCE_FENCE)) continue;
            for (Direction d : new Direction[]{along, along.getOpposite()}) {
                BlockState other = b.get(p.relative(d));
                s = s.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d), other.is(Blocks.SPRUCE_FENCE) || other.is(Blocks.SPRUCE_PLANKS));
            }
            b.force(p, s);
        }
    }

    /** A stone lantern on an old post, at the edge of the spring. */
    private static void shrine(Brush b, BlockPos at) {
        int y = b.ground(at.getX(), at.getZ(), NONE);
        if (y == NONE || Math.abs(y - at.getY()) > 6) return;
        BlockPos p = at.atY(y);
        if (b.is(p.above(), SPRING) || !b.isOpen(p.above(1)) || !b.isOpen(p.above(3))) return;
        for (Direction d : Direction.Plane.HORIZONTAL) if (b.chance(0.5)) {
            BlockPos q = p.relative(d);
            if (b.ground(q.getX(), q.getZ(), NONE) == y) b.force(q, b.any(Blocks.MOSS_BLOCK, Blocks.MOSSY_COBBLESTONE).defaultBlockState());
        }
        b.force(p, Blocks.MOSSY_COBBLESTONE.defaultBlockState());
        b.force(p.above(), Blocks.MOSSY_COBBLESTONE.defaultBlockState());
        b.force(p.above(2), Blocks.MOSSY_COBBLESTONE_WALL.defaultBlockState());
        b.force(p.above(3), TaleBlocks.TERRACE_STONE_SHRINE);
        b.snow(p.above(3));
    }

    // ------------------------------------------------------------------------- pines
    /** A bent old pine that leans out over the ledge. Its boughs end in flat cushions with snow on them, and lanterns hang below. */
    static boolean bonsai(Brush b) {
        BlockPos foot = b.at();
        for (int y = 1; y <= 7; y++) if (!b.isOpen(foot.above(y))) return false;
        if (b.near(LOG, 4, 1, 4, 1) || b.is(foot, ICE) || b.is(foot, ROCK) && b.is(foot.above(), SPRING)) return false;
        Direction lean = b.side();
        int best = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {                                             // downhill, where there is room
            int y = b.ground(foot.getX() + d.getStepX() * 3, foot.getZ() + d.getStepZ() * 3, foot.getY());
            if (foot.getY() - y > best) {
                best = foot.getY() - y;
                lean = d;
            }
        }
        boolean tall = b.chance(0.35);
        int storeys = tall ? 4 : b.in(2, 3);
        BlockPos p = foot;
        for (int y = 0; y >= -2; y--) b.footing(p.below(-y), 1, () -> Brush.pillar(LOG, Direction.Axis.Y));
        b.force(p, Brush.pillar(LOG, Direction.Axis.Y));
        int rise = b.in(2, 3);
        for (int k = 0; k < storeys; k++) {
            for (int y = 0; y < rise; y++) b.open(p = p.above(), Brush.pillar(LOG, Direction.Axis.Y));
            boolean top = k == storeys - 1;
            Direction bough = k % 2 == 0 ? lean : b.any(lean.getOpposite(), lean.getClockWise(), lean.getCounterClockWise());
            if (top) {
                cushion(b, p.above(), tall ? 2.2 : 2.6 + b.random().nextDouble() * 0.9, true);
            } else {
                int reach = b.in(2, 3);
                BlockPos q = p;
                for (int s = 0; s < reach; s++) b.open(q = q.relative(bough), Brush.pillar(LOG, bough.getAxis()));
                cushion(b, q.above(), 1.8 + b.random().nextDouble() * (tall ? 1.4 : 0.8), false);
                if (!tall || b.chance(0.4)) b.open(p = p.relative(k % 2 == 0 ? lean : bough), Brush.pillar(LOG, lean.getAxis()));      // the trunk itself bends the same way
            }
            rise = b.in(tall ? 2 : 1, 2);
        }
        return true;
    }

    private static void cushion(Brush b, BlockPos c, double r, boolean twoLayers) {
        int e = (int) Math.ceil(r);
        for (int y = 0; y <= (twoLayers ? 1 : 0); y++) for (int x = -e; x <= e; x++) for (int z = -e; z <= e; z++) {
            double d = Math.sqrt(x * x + z * z), rr = r - y * 1.3;
            if (d <= rr - 0.4 || d <= rr + 0.3 && b.chance(0.65)) b.open(c.offset(x, y, z), LEAVES);
        }
        for (int k = 0; k < 3; k++) {
            BlockPos under = c.offset(b.in(-e, e), -1, b.in(-e, e));
            if (b.is(under.above(), LEAVES) && b.chance(0.6)) b.hang(under, b.in(1, 3), () -> Blocks.LANTERN);
        }
    }

    /** Icicles along the edges of the rock, and small cushions of pine on the ledges. */
    static boolean ledgeIce(Brush b) {
        boolean any = false;
        for (int t = 0; t < 24; t++) {
            CanyonWalls.Spot spot = CanyonWalls.find(b.level(), b.random(), b.at(), 3, 1);
            if (spot == null) continue;
            Direction side = spot.out().getClockWise();
            for (int i = 0; i < 3; i++) {
                BlockPos p = spot.open().relative(side, i).atY(spot.rim());
                if (!b.isOpen(p) || b.isOpen(p.relative(spot.out().getOpposite()))) continue;
                b.open(p, ICE);
                b.icicle(p.below(), Math.min(spot.height() - 2, b.in(1, 3)));
                any = true;
            }
        }
        return any;
    }
}
