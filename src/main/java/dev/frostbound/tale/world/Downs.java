package dev.frostbound.tale.world;

import dev.frostbound.tale.BuntingBlock;
import dev.frostbound.tale.LooseYarnBlock;
import dev.frostbound.tale.TapestryBlock;
import dev.frostbound.tale.WoolBlocks;
import dev.frostbound.worldgen.feature.FeatureUtil;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** The landmarks of the Wool and Quilt Patchwork Downs. */
final class Downs {
    private static final int NONE = Integer.MIN_VALUE;
    private static final Supplier<? extends Block> OAK = () -> Blocks.STRIPPED_OAK_LOG, SPRUCE = () -> Blocks.SPRUCE_LOG;

    private Downs() {}

    // ------------------------------------------------------------------------- the quilt itself
    private static double scatter(long seed, int x, int y, int z) {
        long h = seed ^ x * 0x9E3779B97F4A7C15L ^ y * 0xC2B2AE3D27D4EB4FL ^ z * 0x165667B19E3779F9L;
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        return ((h ^ h >>> 31) >>> 11) * 0x1.0p-53;
    }

    /** Smooth noise from 0 to 1 that is the same for every chunk that asks. */
    private static double drift(long seed, double x, double z) {
        int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
        double fx = x - ix, fz = z - iz;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double a = scatter(seed, ix, 0, iz), b = scatter(seed, ix + 1, 0, iz), c = scatter(seed, ix, 0, iz + 1), d = scatter(seed, ix + 1, 0, iz + 1);
        return (a + (b - a) * fx) * (1 - fz) + (c + (d - c) * fx) * fz;
    }

    /** Sews one chunk of hillside: wherever the slope shows earth or stone, it is patches of wool, three or four blocks to a patch. */
    static boolean quilt(Brush b) {
        long seed = b.level().getSeed();
        int cx = b.at().getX() & ~15, cz = b.at().getZ() & ~15;
        boolean sewn = false;
        for (int x = cx; x < cx + 16; x++) for (int z = cz; z < cz + 16; z++) {
            double where = 0.7 * drift(seed, x / 26.0, z / 26.0) + 0.3 * drift(seed + 1, x / 11.0, z / 11.0);
            if (where < 0.40) continue;
            int y = b.ground(x, z, NONE);
            if (y == NONE) continue;
            int low = y;
            for (Direction d : Direction.Plane.HORIZONTAL) low = Math.min(low, b.ground(x + d.getStepX(), z + d.getStepZ(), y));
            if (low == y && where < 0.60) continue;
            for (int k = y; k >= Math.max(low, y - 14); k--) {
                if (k == low && low < y) break;
                BlockPos p = new BlockPos(x, k, z);
                if (!FeatureUtil.isGround(b.get(p)) || b.get(p).is(Blocks.ICE) || b.get(p).is(Blocks.DIRT_PATH) || b.get(p).is(Blocks.GRAVEL)) continue;
                b.force(p, patch(seed, x, k, z));
                sewn = true;
            }
        }
        return sewn;
    }

    private static BlockState patch(long seed, int x, int y, int z) {
        int row = Math.floorDiv(y, 3), px = Math.floorDiv(x + (Math.floorMod(row, 2) == 0 ? 0 : 2), 4), pz = Math.floorDiv(z + (Math.floorMod(row, 2) == 0 ? 1 : 3), 4);
        int k = (int) (scatter(seed, px, row, pz) * 5);
        if (k == (int) (scatter(seed, px - 1, row, pz) * 5) || k == (int) (scatter(seed, px, row, pz - 1) * 5)) k = (k + 1 + (int) (scatter(seed + 7, px, row, pz) * 3)) % 5;
        return WoolBlocks.QUILTED_TURF.get(k).get().defaultBlockState();
    }

    // ------------------------------------------------------------------------- yarn
    /** A ball of yarn as big as a cottage's door, wound from whole blocks, with its loose end trailing off over the snow. */
    static boolean yarnBall(Brush b) {
        int k = b.random().nextInt(5);
        Block yarn = WoolBlocks.YARN.get(k).get();
        int size = b.any(3, 4, 5, 5, 6, 7);
        if (b.unevenness(size / 2 + 1) > (size > 5 ? 4 : 3)) return false;
        double r = size / 2.0, mid = (size - 1) / 2.0;
        BlockPos from = b.at().offset(-(size / 2), size > 3 ? 0 : 1, -(size / 2));
        for (int y = 2; y < size; y++) for (int x = 0; x < size; x++) for (int z = 0; z < size; z++) if (!b.isOpen(from.offset(x, y, z))) return false;
        for (int x = 0; x < size; x++) for (int y = 0; y < size; y++) for (int z = 0; z < size; z++) {
            double dx = Math.abs(x - mid), dy = Math.abs(y - mid), dz = Math.abs(z - mid);
            // three blocks: a cube without its corners. Four and five: without its edges as well.
            if (size == 3 ? dx + dy + dz > 2.5 : dx * dx + dy * dy + dz * dz > (r + 0.12) * (r + 0.12)) continue;
            b.force(from.offset(x, y, z), yarn.defaultBlockState());
        }
        thread(b, k, size);
        return true;
    }

    private static void thread(Brush b, int colour, int size) {
        LooseYarnBlock yarn = WoolBlocks.LOOSE_YARN.get(colour).get();
        Direction d = b.side();
        BlockPos p = b.at().relative(d, size / 2 + 1);
        Set<BlockPos> laid = new LinkedHashSet<>();
        int length = b.in(9, 22), last = b.ground(p.getX(), p.getZ(), NONE);
        for (int k = 0; k < length; k++) {
            int y = b.ground(p.getX(), p.getZ(), NONE);
            if (y == NONE || last == NONE || Math.abs(y - last) > 1) break;
            BlockPos on = p.atY(y + 1);
            if (b.get(on).canOcclude()) break;
            if (b.isOpen(on)) {
                b.force(on, yarn.defaultBlockState());
                laid.add(on);
            }
            last = y;
            if (k > 0 && b.chance(0.42)) d = b.chance(0.5) ? d.getClockWise() : d.getCounterClockWise();
            p = p.relative(d);
        }
        for (BlockPos q : laid) b.force(q, yarn.laid(b.level(), q));
    }

    // ------------------------------------------------------------------------- knitting needles
    /** Three knitting needles stuck into a hill, each leaning its own way, with knitted pennants strung from one to the next. */
    static boolean needles(Brush b) {
        Direction along = b.side(), across = along.getClockWise();
        int apart = b.in(8, 10);
        List<BlockPos> tips = new ArrayList<>();
        for (int k = -1; k <= 1; k++) {
            BlockPos p = b.at().relative(along, k * apart);
            int y = b.ground(p.getX(), p.getZ(), NONE);
            if (y == NONE || Math.abs(y - b.at().getY()) > 9) continue;
            int h = Math.clamp(b.in(9, 12) + (b.at().getY() - y) / 2, 8, 15);
            // toward its neighbours or away from them, never sideways: the cord has to run straight
            double lean = (k == 0 ? b.any(-0.18, 0.18) : -k * b.any(0.30, 0.24, -0.22));
            boolean free = true;
            for (int up = 2; up <= h + 1; up++) free &= b.isOpen(p.relative(along, (int) Math.round(up * lean)).atY(y + up));
            if (!free) continue;
            BlockPos top = p;
            for (int up = -3; up <= h; up++) {
                top = p.relative(along, (int) Math.round(up * lean)).atY(y + up);
                b.force(top, Brush.pillar(OAK, Direction.Axis.Y));
                if ((int) Math.round((up + 1) * lean) != (int) Math.round(up * lean) && up < h && up > 0) {
                    b.open(p.relative(along, (int) Math.round((up + 1) * lean)).atY(y + up), Brush.stairs(() -> Blocks.OAK_STAIRS, lean > 0 ? along.getOpposite() : along, true));
                }
            }
            // the knob: a head only a little wider than the shaft, so that it cannot be taken for a cross
            BlockState lid = Blocks.SPRUCE_TRAPDOOR.defaultBlockState();
            for (Direction d : Direction.Plane.HORIZONTAL) b.open(top.relative(d), lid.setValue(TrapDoorBlock.FACING, d).setValue(TrapDoorBlock.OPEN, true));
            b.open(top.above(), lid.setValue(TrapDoorBlock.HALF, Half.BOTTOM));
            tips.add(top.below(2));
        }
        if (tips.size() < 2) return !tips.isEmpty();
        for (int k = 0; k + 1 < tips.size(); k++) bunting(b, tips.get(k), tips.get(k + 1), along);
        return true;
    }

    /** Pennants on a cord that sags between its two ends. */
    static void bunting(Brush b, BlockPos from, BlockPos to, Direction along) {
        int n = Math.abs((to.getX() - from.getX()) * along.getStepX() + (to.getZ() - from.getZ()) * along.getStepZ());
        BlockState flag = WoolBlocks.WOOLEN_BUNTING.get().defaultBlockState().setValue(BuntingBlock.AXIS, along.getAxis());
        double sag = Math.min(2.6, n * 0.22);
        for (int k = 1; k < n; k++) {
            double t = (double) k / n, y = from.getY() + (to.getY() - from.getY()) * t - sag * 4 * t * (1 - t);
            int cell = (int) Math.ceil(y), drop = Math.clamp((int) Math.round((cell - y) * 4), 0, 3);
            b.open(from.relative(along, k).atY(cell), flag.setValue(BuntingBlock.DROP, drop));
        }
    }

    // ------------------------------------------------------------------------- fences and lanes
    static BlockState fence(Brush b) {
        return WoolBlocks.PAINTED_FENCES.get(b.random().nextInt(WoolBlocks.PAINTED_FENCES.size())).get().defaultBlockState();
    }

    static void join(Brush b, Iterable<BlockPos> fences) {
        for (BlockPos p : fences) {
            BlockState s = b.get(p);
            if (!(s.getBlock() instanceof FenceBlock)) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) s = s.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d), b.get(p.relative(d)).getBlock() instanceof FenceBlock);
            b.force(p, s);
        }
    }

    private static void post(Brush b, int x, int z, Set<BlockPos> set) {
        int y = b.ground(x, z, NONE);
        if (y == NONE) return;
        BlockPos p = new BlockPos(x, y + 1, z);
        if (b.is(p.below(), () -> Blocks.DIRT_PATH) || !b.isOpen(p)) return;
        b.force(p, fence(b));
        set.add(p);
    }

    /** A hollow lane that winds over the downs between painted fences. No two of their posts have the same colour for long. */
    static boolean lane(Brush b) {
        double x = b.at().getX(), z = b.at().getZ(), a = b.turn(), bend = (b.random().nextDouble() - 0.5) * 0.16;
        Set<BlockPos> path = new LinkedHashSet<>(), posts = new LinkedHashSet<>();
        x -= Math.cos(a) * 13;
        z -= Math.sin(a) * 13;
        List<double[]> line = new ArrayList<>();
        for (int k = 0; k < 54; k++, x += Math.cos(a) * 0.5, z += Math.sin(a) * 0.5, a += bend * 0.5 + 0.02 * Math.sin(k * 0.2)) {
            line.add(new double[]{x, z, a});
            for (double v = -1; v <= 1; v += 0.5) {
                int px = (int) Math.floor(x - Math.sin(a) * v), pz = (int) Math.floor(z + Math.cos(a) * v), y = b.ground(px, pz, NONE);
                if (y != NONE) path.add(new BlockPos(px, y, pz));
            }
        }
        for (BlockPos p : path) {
            double k = b.random().nextDouble();
            if (k > 0.86 || !b.isOpen(p.above()) || b.get(p).is(Blocks.ICE)) continue;
            b.force(p, (k < 0.52 ? Blocks.DIRT_PATH : k < 0.76 ? Blocks.GRAVEL : Blocks.COARSE_DIRT).defaultBlockState());
            if (!b.get(p.above()).isAir()) b.force(p.above(), Brush.AIR);
        }
        for (int s = -1; s <= 1; s += 2) {
            int gap = b.in(12, 20), start = b.random().nextInt(10);
            for (int k = start; k < line.size(); k++) {
                if ((k - start) % (gap + 8) >= gap) continue;
                double[] at = line.get(k);
                int px = (int) Math.floor(at[0] - Math.sin(at[2]) * 2.6 * s), pz = (int) Math.floor(at[1] + Math.cos(at[2]) * 2.6 * s);
                BlockPos next = new BlockPos(px, 0, pz);
                BlockPos last = posts.isEmpty() ? null : last(posts);
                if (last != null && last.getX() != px && last.getZ() != pz && Math.abs(last.getX() - px) == 1 && Math.abs(last.getZ() - pz) == 1) {
                    post(b, last.getX(), pz, posts);                                          // round the corner, so that the rails meet
                }
                if (last == null || last.getX() != next.getX() || last.getZ() != next.getZ()) post(b, px, pz, posts);
            }
        }
        join(b, posts);
        return !posts.isEmpty();
    }

    private static BlockPos last(Set<BlockPos> set) {
        BlockPos out = null;
        for (BlockPos p : set) out = p;
        return out;
    }

    // ------------------------------------------------------------------------- cottages
    /** A shepherd's cottage: beams of spruce, walls of oak, and a steep roof sewn from the same patches as the hills. The hearth is lit. */
    static boolean cottage(Brush b) {
        if (b.unevenness(5) > 4) return false;
        BlockPos c = b.at();
        Direction out = b.side();
        int best = Integer.MAX_VALUE;
        for (Direction d : Direction.Plane.HORIZONTAL) {                                      // its door looks down into the valley
            int y = b.ground(c.getX() + d.getStepX() * 7, c.getZ() + d.getStepZ() * 7, c.getY());
            if (y < best) {
                best = y;
                out = d;
            }
        }
        new Cottage(b, c, out, b.random().nextBoolean() ? out.getClockWise() : out.getCounterClockWise()).build();
        return true;
    }

    /** {@code out} is the way the door looks, {@code side} the way to the hearth. */
    private record Cottage(Brush b, BlockPos c, Direction out, Direction side) {
        private static final int HALF = 3;

        BlockPos at(int u, int v, int y) {
            return c.relative(out, u).relative(side, v).above(y);
        }

        void put(int u, int v, int y, BlockState s) {
            b.force(at(u, v, y), s);
        }

        void put(int u, int v, int y, Block block) {
            put(u, v, y, block.defaultBlockState());
        }

        BlockState turf() {
            return WoolBlocks.QUILTED_TURF.get(b.random().nextInt(5)).get().defaultBlockState();
        }

        void build() {
            BlockState beam = Brush.pillar(SPRUCE, Direction.Axis.Y), across = Brush.pillar(SPRUCE, side.getAxis()), deep = Brush.pillar(SPRUCE, out.getAxis());
            for (int u = -HALF - 1; u <= HALF + 1; u++) for (int v = -HALF - 1; v <= HALF + 1; v++) {
                for (int y = 1; y <= 8; y++) if (!b.get(at(u, v, y)).isAir()) put(u, v, y, Blocks.AIR);
                if (Math.abs(u) <= HALF && Math.abs(v) <= HALF) {
                    boolean wall = Math.abs(u) == HALF || Math.abs(v) == HALF;
                    put(u, v, 0, wall ? b.any(Blocks.COBBLESTONE, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE) : Blocks.SPRUCE_PLANKS);
                    b.footing(at(u, v, -1), 5, () -> Blocks.COBBLESTONE.defaultBlockState());
                }
            }
            for (int u = -HALF; u <= HALF; u++) for (int v = -HALF; v <= HALF; v++) {
                boolean front = Math.abs(u) == HALF, end = Math.abs(v) == HALF;
                if (!front && !end) continue;
                for (int y = 1; y <= 3; y++) {
                    put(u, v, y, front && end ? beam : y == 3 ? (front ? across : deep) : Blocks.OAK_PLANKS.defaultBlockState());
                }
                if (end) for (int y = 4; y < roof(u); y++) put(u, v, y, u == 0 ? beam : Blocks.OAK_PLANKS.defaultBlockState());
            }
            // roof
            for (int v = -HALF - 1; v <= HALF + 1; v++) {
                boolean edge = Math.abs(v) == HALF + 1;
                for (int u = -HALF - 1; u <= HALF + 1; u++) {
                    int y = roof(u);
                    Direction up = u > 0 ? out.getOpposite() : out;
                    if (u == 0) {
                        put(u, v, y, edge ? across : turf());
                        put(u, v, y + 1, Blocks.SPRUCE_SLAB);
                    } else if (edge || Math.abs(u) == HALF + 1) {
                        put(u, v, y, Brush.stairs(() -> Blocks.SPRUCE_STAIRS, up, false));
                        if (edge && Math.abs(u) <= HALF) put(u, v, y - 1, Brush.stairs(() -> Blocks.SPRUCE_STAIRS, up.getOpposite(), true));
                    } else {
                        put(u, v, y, turf());
                    }
                }
            }
            // door and windows
            BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, out.getOpposite());
            put(HALF, 0, 1, door);
            put(HALF, 0, 2, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
            put(HALF + 1, 0, 0, Blocks.COBBLESTONE);
            b.footing(at(HALF + 1, 0, -1), 3, () -> Blocks.COBBLESTONE.defaultBlockState());
            BlockState pane = Blocks.GLASS_PANE.defaultBlockState();
            for (int v = -2; v <= 2; v += 4) put(HALF, v, 2, joined(pane, side));
            put(-HALF, 0, 2, joined(pane, side));
            put(-1, -HALF, 2, joined(pane, out));
            put(1, -HALF, 2, joined(pane, out));
            put(0, -HALF, 5, joined(pane, out));
            for (int v = -1; v <= 1; v += 2) b.open(at(HALF + 1, v * 2, 2), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            // hearth and chimney
            for (int u = -1; u <= 1; u++) for (int y = 0; y <= 3; y++) {
                put(u, HALF, y, b.any(Blocks.COBBLESTONE, Blocks.STONE_BRICKS, Blocks.COBBLESTONE));
                if (y > 0 || u == 0) put(u, HALF + 1, y, u == 0 || y < 3 ? b.any(Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.COBBLESTONE) : Blocks.COBBLESTONE_SLAB);
                b.footing(at(u, HALF + 1, 0), 5, () -> Blocks.COBBLESTONE.defaultBlockState());
            }
            for (int y = 3; y <= 8; y++) put(0, HALF + 1, y, y == 8 ? Blocks.COBBLESTONE_WALL : b.any(Blocks.COBBLESTONE, Blocks.COBBLESTONE, Blocks.STONE_BRICKS));
            put(0, HALF + 1, 8, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.FACING, out));
            put(0, HALF, 1, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.FACING, side.getOpposite()));
            put(0, HALF, 2, Blocks.AIR);
            // inside
            put(0, 0, 4, deep);
            for (int u = -2; u <= 2; u++) put(u, 0, 4, deep);
            put(0, 0, 3, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            BlockState bed = WoolBlocks.COZY_QUILTED_BED.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, side.getOpposite());
            put(-2, -1, 1, bed.setValue(BedBlock.PART, BedPart.FOOT));
            put(-2, -2, 1, bed.setValue(BedBlock.PART, BedPart.HEAD));
            put(-2, 0, 1, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, out));
            b.stock(at(-2, 0, 1), "shepherd_cottage");
            put(-2, 2, 1, WoolBlocks.YARN.get(b.random().nextInt(5)).get());
            put(-2, 1, 1, WoolBlocks.YARN.get(b.random().nextInt(5)).get());
            put(-2, 2, 2, WoolBlocks.YARN.get(b.random().nextInt(5)).get());
            put(2, -2, 1, Blocks.LOOM.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, side));
            put(1, -2, 1, Blocks.GRINDSTONE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, out.getAxis() == Direction.Axis.X ? Direction.EAST : Direction.SOUTH)
                    .setValue(net.minecraft.world.level.block.GrindstoneBlock.FACE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
            put(2, 2, 1, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
            for (int u = -1; u <= 1; u++) for (int v = -1; v <= 1; v++) put(u, v, 1, Blocks.CARPET.pick(Math.abs(u) + Math.abs(v) < 2 ? DyeColor.RED : DyeColor.WHITE));
            put(-2, -2, 3, Blocks.AIR);
            put(-2, 1, 2, WoolBlocks.QUILTED_TAPESTRY.get().defaultBlockState().setValue(TapestryBlock.FACING, out));
            // outside: a stack of wool, and a yard with a painted fence
            put(HALF + 1, -3, 1, WoolBlocks.YARN.get(b.random().nextInt(5)).get());
            b.footing(at(HALF + 1, -3, 0), 4, () -> Blocks.COBBLESTONE.defaultBlockState());
            Set<BlockPos> posts = new LinkedHashSet<>();
            for (int u = -3; u <= 3; u++) for (int v = -HALF - 7; v <= -HALF - 1; v++) {
                boolean edge = Math.abs(u) == 3 || v == -HALF - 7;
                BlockPos p = at(u, v, 0);
                int y = b.ground(p.getX(), p.getZ(), NONE);
                if (y == NONE || Math.abs(y - c.getY()) > 3) continue;
                if (edge) {
                    if (u == 3 && v == -HALF - 4) continue;                                  // the way in
                    Downs.post(b, p.getX(), p.getZ(), posts);
                } else if (u == -2 && v == -HALF - 6) {
                    b.force(p.atY(y + 1), Blocks.HAY_BLOCK.defaultBlockState());
                }
            }
            Downs.join(b, posts);
            for (int u = HALF + 1; u <= HALF + 7; u++) for (int v = -1; v <= 1; v++) {
                BlockPos p = at(u, v + (u > HALF + 4 ? 1 : 0), 0);
                int y = b.ground(p.getX(), p.getZ(), NONE);
                if (y == NONE || Math.abs(y - c.getY()) > 3 || v != 0 && b.chance(0.35) || !b.isOpen(p.atY(y + 1))) continue;
                b.force(p.atY(y), (b.chance(0.7) ? Blocks.DIRT_PATH : Blocks.GRAVEL).defaultBlockState());
                if (!b.get(p.atY(y + 1)).isAir()) b.force(p.atY(y + 1), Brush.AIR);
            }
        }

        private static int roof(int u) {
            return 3 + HALF + 1 - Math.abs(u);
        }

        private static BlockState joined(BlockState pane, Direction along) {
            return pane.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(along), true).setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(along.getOpposite()), true);
        }
    }
}
