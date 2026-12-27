package dev.frostbound.tale.world;

import dev.frostbound.keeper.CathedralData;
import dev.frostbound.keeper.CreepingFrostBlock;
import dev.frostbound.keeper.IceBound;
import dev.frostbound.keeper.KeeperBlocks;
import dev.frostbound.keeper.KeeperTags;
import dev.frostbound.nether.EverfrostIcicleBlock;
import dev.frostbound.nether.NetherModule;
import dev.frostbound.tale.ArchiveBlocks;
import dev.frostbound.tale.CandleShrineBlock;
import dev.frostbound.tale.SleighBellBlock;
import dev.frostbound.tale.TaleBlocks;
import dev.frostbound.worldgen.FrostboundBiomes;
import dev.frostbound.worldgen.feature.FeatureUtil;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;

/**
 * What the first breath of the open door did to the land round the cathedral. This runs last of all, over whatever stands there by then, and freezes it: soil to black
 * permafrost with a net of glowing cracks in it, trees to ice, lamps and hearths to nothing. It looks a little way into the chunks beside its own, because trees reach over,
 * and doing a place twice changes nothing. The church itself stays as it was, but for the frost that climbs its feet.
 * <p>It is felt long before the church is seen: first a tree of ice among green ones and rime in the grass, then groves, frozen ponds and patches of black ground, a herd that
 * did not get away, and at last nothing else.
 */
final class DeadZone {
    private static final int FULL = 190, FRINGE = 250, ROUND_VILLAGE = 60, ROUND_ROAD = 38, MARGIN = 11, DEEP = 6;
    private static final BlockState AIR = Brush.AIR;

    private DeadZone() {}

    // ------------------------------------------------------------------------- how far it reaches
    /** How deep this place lies in the zone: 0 at its ragged edge, less outside of it. */
    static double depth(Settlement.Site s, double wx, double wz) {
        int x = Mth.floor(wx), z = Mth.floor(wz);
        double u = s.u(x, z), v = s.v(x, z);
        double ragged = 9 * Math.sin(wx * 0.061 + 1.3) * Math.cos(wz * 0.053) + 5 * Math.sin(wx * 0.137 - wz * 0.119) + 2.5 * Math.sin(wx * 0.41 + wz * 0.33);
        double d = FULL - Math.hypot(u, Math.max(Math.abs(v) - 30, 0));
        if (s.lie()[0] != Settlement.NONE) {
            double tu = s.lie()[0], tv = s.lie()[1];
            d = Math.max(d, Math.max(ROUND_VILLAGE - Math.hypot(u - tu, v - tv), ROUND_ROAD - Abbey.segment(u, v, 0, 100, tu, tv)));
        }
        return d + ragged;
    }

    /** How much of the land the frost has taken here: all of it in the zone itself, then less and less over a long way, and nothing at 0. */
    static double share(Settlement.Site s, double wx, double wz) {
        return Math.clamp(1 + depth(s, wx, wz) / FRINGE, 0, 1);
    }

    /** Whether the ground itself is dead here. Outside of the zone it lies in patches with fingers, which grow together on the way to the church. */
    private static boolean dead(long seed, int x, int z, double share) {
        return share >= 1 || 0.68 * field(seed, x / 27.0, z / 27.0, 65) + 0.24 * field(seed, x / 9.0, z / 9.0, 66) + 0.08 * field(seed, x * 0.41, z * 0.41, 67) < (share - 0.24) * 1.2;
    }

    /** Whether trees have turned to ice here. They were the first to. */
    private static boolean glazed(long seed, int x, int z, double share) {
        return share >= 1 || field(seed, x / 19.0, z / 19.0, 68) < 0.02 + share * 1.15;
    }

    static double hash(long seed, int a, int b, int c) {
        long h = seed ^ a * 341873128712L ^ b * 42317861L ^ c * 132897987541L;
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        h ^= h >>> 31;
        return (h >>> 12) / (double) (1L << 52);
    }

    /** Smooth, between 0 and 1. */
    static double field(long seed, double x, double z, int salt) {
        int x0 = Mth.floor(x), z0 = Mth.floor(z);
        double fx = x - x0, fz = z - z0;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        return Mth.lerp2(fx, fz, hash(seed, x0, salt, z0), hash(seed, x0 + 1, salt, z0), hash(seed, x0, salt, z0 + 1), hash(seed, x0 + 1, salt, z0 + 1));
    }

    // ------------------------------------------------------------------------- the net of cracks
    private static final int SHARD = 9;

    /** Which shard of the broken ground this column belongs to. */
    private static long shard(long seed, int x, int z) {
        double wx = x + 2.2 * Math.sin(z * 0.35 + x * 0.09), wz = z + 2.2 * Math.sin(x * 0.31 - z * 0.12), best = 1e9;
        int cx = Math.floorDiv(x, SHARD), cz = Math.floorDiv(z, SHARD);
        long who = 0;
        for (int i = cx - 1; i <= cx + 1; i++) for (int j = cz - 1; j <= cz + 1; j++) {
            double px = (i + 0.1 + 0.8 * hash(seed, i, 71, j)) * SHARD - wx, pz = (j + 0.1 + 0.8 * hash(seed, i, 72, j)) * SHARD - wz, d = px * px + pz * pz;
            if (d < best) {
                best = d;
                who = i * 73856093L ^ j * 19349663L;
            }
        }
        return who;
    }

    /** Whether a crack runs through this column. Between the same two shards it is either there or not, so the net has loose ends but no gaps; the farther out, the thinner it gets. */
    private static boolean cracked(long seed, int x, int z, double out) {
        long a = shard(seed, x, z), b = shard(seed, x + 1, z);
        if (a == b) b = shard(seed, x, z + 1);
        if (a == b) b = shard(seed, x + 1, z + 1);
        if (a == b) return false;
        long pair = a ^ b;
        return hash(seed, (int) pair, 73, (int) (pair >>> 20)) < Math.max(0.95 - out * 0.0042, 0.3);
    }

    // ------------------------------------------------------------------------- and the ones that climb
    private static final int APART = 9;

    /** Whether frost climbs the wall here, {@code c} along it and {@code y} up: like lightning from the ground, forking as it rises. {@code plane} tells one wall from the next. */
    private static boolean climbs(long seed, int plane, int c, int y, double much) {
        int here = Math.floorDiv(c, APART);
        for (int i = here - 1; i <= here + 1; i++) {
            if (hash(seed, i, 80, plane) > much) continue;
            int root = i * APART + 1 + (int) (hash(seed, i, 81, plane) * 7), high = 3 + (int) (Math.pow(hash(seed, i, 82, plane), 1.5) * 15 * much), fork = 2 + (int) (hash(seed, i, 83, plane) * 4);
            if (y > high) continue;
            int lean = hash(seed, i, 84, plane) < 0.5 ? -1 : 1;                                                     // the trunk goes to one side, the fork to the other: they never run side by side
            if (on(seed, i, plane, root, lean, 0, 0, c, y)) return true;
            if (y >= fork && y <= high - 2 && hash(seed, i, 85, plane) < much && on(seed, i + 1000, plane, at(seed, i, plane, root, lean, 0, fork), -lean, 2, fork, c, y)) return true;
        }
        return false;
    }

    /** Where a crack is after {@code y} blocks of its way: straight up, with a step to its side now and then, never two in a row. */
    private static int at(long seed, int i, int plane, int root, int lean, int leap, int y) {
        int steps = y > 0 ? leap : 0;
        boolean stepped = leap > 0;
        for (int k = 1; k <= y; k++) {
            stepped = !stepped && hash(seed, i, 90 + k, plane) < 0.55;
            if (stepped) steps++;
        }
        return root + lean * steps;
    }

    private static boolean on(long seed, int i, int plane, int root, int lean, int leap, int from, int c, int y) {
        int now = at(seed, i, plane, root, lean, leap, y - from), next = at(seed, i, plane, root, lean, leap, y + 1 - from);
        return c >= Math.min(now, next) && c <= Math.max(now, next);
    }

    // ------------------------------------------------------------------------- one chunk
    static boolean freeze(Brush b) {
        int x0 = b.at().getX() & ~15, z0 = b.at().getZ() & ~15;
        Settlement.Site s = Minster.near(b.level(), x0 + 8, z0 + 8, Minster.REACH);
        if (s == null || share(s, x0 + 8, z0 + 8) <= 0) return false;
        hush(b, s, x0, z0);
        Pass pass = new Pass(b.moved(new BlockPos(x0 + 8, s.heart().getY(), z0 + 8)), s, new Dom(s), new LinkedHashSet<>());
        int beside = pass.fell(x0, z0) ? MARGIN : 0;
        for (int x = x0 - MARGIN; x < x0 + 16 + MARGIN; x++) for (int z = z0 - MARGIN; z < z0 + 16 + MARGIN; z++) {
            double share = share(s, x, z);
            if (share > 0) pass.column(x, z, share);
        }
        pass.join();
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) pass.thorns(x, z);
        pass.caught(x0, z0);
        Boughs.prune(pass.b, x0 - beside, z0 - beside, x0 + 15 + beside, z0 + 15 + beside, s.heart().getY() - 24, s.heart().getY() + 56, true, t -> FeatureUtil.isFoliage(t) || t.is(BlockTags.LOGS));
        return true;
    }

    /** The land round the church has an air of its own, whatever land it is. It lasts as long as the keeper does. */
    private static void hush(Brush b, Settlement.Site s, int x0, int z0) {
        var there = b.level().registryAccess().lookupOrThrow(Registries.BIOME);
        Holder<Biome> air = there.getOrThrow(CathedralData.get(b.level().getLevel().getServer()).fallen() ? FrostboundBiomes.STAINED_GLASS_CATHEDRAL_GLADE : FrostboundBiomes.HUSHED_PARISH);
        ChunkAccess chunk = b.level().getChunk(x0 >> 4, z0 >> 4);
        int deepest = s.heart().getY() - 60;
        chunk.fillBiomes((bx, by, bz) -> by >= deepest && share(s, bx, bz) > 0.8 ? air : chunk.getBiome(bx, by, bz));
    }

    private record Pass(Brush b, Settlement.Site s, Dom dom, Set<BlockPos> cracks) {
        /** Takes out whatever trees have come up in the clearing. All of them are looked for first, since a trunk is only known by the leaves on it. */
        boolean fell(int x0, int z0) {
            List<BlockPos> gone = new ArrayList<>();
            for (int x = x0 - MARGIN; x < x0 + 16 + MARGIN; x++) for (int z = z0 - MARGIN; z < z0 + 16 + MARGIN; z++) {
                if (!Abbey.bare(s, s.u(x, z), s.v(x, z)) ) continue;
                BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, 0, z);
                int top = b.level().getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                for (int y = top; y > Math.min(top - 60, s.heart().getY() - 2) && y > b.level().getMinY() + 1; y--) {      // also under the roof of the church, which is higher than that
                    BlockState now = b.get(p.setY(y));
                    if (soil(now)) break;
                    if (FeatureUtil.isFoliage(now) || petal(now) || now.is(TaleBlocks.GIANT_BELLFLOWER_STEM.get()) || now.is(BlockTags.LOGS) && !now.is(KeeperBlocks.ICE_BOUND_LOG.get()) && grown(p)) gone.add(p.immutable());        // the bare trees of the abbey were put there
                }
            }
            for (BlockPos p : gone) {
                set(p, AIR);
                if (b.get(p.above()).getBlock() instanceof SnowLayerBlock) set(p.above(), AIR);
            }
            for (BlockPos p : gone) for (BlockPos q = p.below(); hangs(b.get(q)); q = q.below()) set(q, AIR);          // and whatever it had on its branches
            return !gone.isEmpty();
        }

        /** Everything in one column, from the top down to a few blocks below the ground. */
        void column(int wx, int wz, double share) {
            int x = dom.x(wx, wz), z = dom.z(wx, wz);
            boolean church = Dom.footprint(x, z);
            double out = Dom.outside(x, z);
            if (out < 5) climb(wx, wz, x, z);
            if (church) return;
            boolean dead = dead(s.seed(), wx, wz, share), glazed = glazed(s.seed(), wx, wz, share), warm = !dead || Abbey.sextons(s, s.u(wx, wz), s.v(wx, wz)) || Abbey.tended(s, s.u(wx, wz), s.v(wx, wz)), open = true;
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(wx, 0, wz);
            int top = b.level().getHeight(Heightmap.Types.WORLD_SURFACE, wx, wz), ground = Settlement.NONE, foot = top;
            for (Direction d : Direction.Plane.HORIZONTAL) foot = Math.min(foot, b.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wx + d.getStepX(), wz + d.getStepZ()));
            for (int y = top; y > top - 96 && y > b.level().getMinY() + 1 && (ground == Settlement.NONE || y > Math.min(ground, foot) - DEEP); y--) {                 // and down the side of whatever is steep
                BlockState now = b.get(p.setY(y));
                if (now.isAir()) continue;
                if (soil(now) || share >= 1 && now.is(KeeperTags.DEAD_GROUND)) {
                    if (ground == Settlement.NONE) {
                        ground = y;
                        if (y < s.heart().getY() - 60) return;
                        if (!dead) break;
                    }
                    set(p, KeeperBlocks.CURSED_PERMAFROST.get().defaultBlockState());
                } else {
                    BlockState then = frozen(p, now, share, glazed, warm, open);
                    if (then != now) set(p, then);
                }
                open &= now.getFluidState().isEmpty();
            }
            if (ground == Settlement.NONE) return;
            if (dead) cover(wx, wz, top, share, out);
            else dust(wx, wz, ground, share);
        }

        private void set(BlockPos p, BlockState state) {
            FeatureUtil.setForce(b.level(), p, state);
        }

        /** Where the ground still lives: snow that came too early, in drifts, more of it the nearer the church is. */
        private void dust(int wx, int wz, int ground, double share) {
            BlockPos over = new BlockPos(wx, ground + 1, wz);
            if (field(s.seed(), wx / 13.0, wz / 13.0, 69) * 0.75 + 0.25 * field(s.seed(), wx * 0.37, wz * 0.37, 70) > share * 0.95) return;
            BlockState under = b.get(over.below());
            if (!b.get(over).isAir() || !under.isFaceSturdy(b.level(), over.below(), Direction.UP)) return;
            set(over, Blocks.SNOW.defaultBlockState());
            if (under.hasProperty(BlockStateProperties.SNOWY)) set(over.below(), under.setValue(BlockStateProperties.SNOWY, true));
        }

        /** What lies on the ground: cracks, the more the nearer the church, snow in drifts, the more the farther from it, and frozen stalks between them. */
        private void cover(int wx, int wz, int top, double share, double out) {
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(wx, 0, wz);
            for (int y = top; y > top - 60; y--) {
                BlockState on = b.get(p.setY(y));
                if (!on.is(KeeperBlocks.CURSED_PERMAFROST.get()) && !on.is(ArchiveBlocks.SNOW_DUSTED_FLAGSTONE.get()) && !on.is(Blocks.MOSSY_COBBLESTONE)) continue;
                BlockPos over = p.above().immutable();
                BlockState now = b.get(over);
                boolean husk = now.is(KeeperBlocks.RIMED_HUSK.get()), snow = now.getBlock() instanceof SnowLayerBlock;
                if (!now.isAir() && !snow && !husk) return;
                if (cracked(s.seed(), wx, wz, out)) {
                    set(over, KeeperBlocks.CREEPING_FROST.get().defaultBlockState().setValue(CreepingFrostBlock.ON, Direction.DOWN));
                    cracks.add(over);
                    return;
                }
                boolean trodden = !on.is(KeeperBlocks.CURSED_PERMAFROST.get());
                double deep = Math.clamp(0.46 + (out - 24) / 260, 0.46, 0.68) - (share < 1 ? 0.2 : trodden ? 0.12 : 0) - field(s.seed(), wx * 0.13, wz * 0.13, 61) - 0.35 * field(s.seed(), wx * 0.45, wz * 0.45, 62);
                if (deep > 0) set(over, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, trodden || deep < 0.16 ? 1 : deep < 0.3 ? 2 : 3));
                else if (snow) set(over, AIR);
                else if (!husk && !trodden && hash(s.seed(), wx, 63, wz) < (tuft(wx, wz) ? 0.2 : 0.035)) set(over, KeeperBlocks.RIMED_HUSK.get().defaultBlockState());
                return;
            }
        }

        // ---- the church
        /** Frost on its outer walls, and a little of it inside, along the feet of the piers. */
        private void climb(int wx, int wz, int x, int z) {
            int a = Math.abs(x);
            boolean inside = a <= 14 && z >= 5 && z <= 101 || a <= 29 && Math.abs(z - Dom.CROSS) <= 7;
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            for (int y = 1; y <= (inside ? 6 : 18); y++) {
                p.set(wx, s.heart().getY() + y, wz);
                BlockState now = b.get(p);
                if (!now.isAir() && !now.is(KeeperBlocks.CREEPING_FROST.get()) && !(now.getBlock() instanceof SnowLayerBlock)) continue;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockPos wall = p.relative(d);
                    if (!Dom.footprint(dom.x(wall.getX(), wall.getZ()), dom.z(wall.getX(), wall.getZ()))) continue;
                    boolean alongZ = d.getAxis() == Direction.Axis.X;
                    if (!climbs(s.seed(), (alongZ ? wall.getX() * 2 : wall.getZ() * 2 + 1) * 4 + d.get2DDataValue(), alongZ ? wz : wx, y, inside ? 0.22 : 0.92)) continue;
                    if (!b.get(wall).isFaceSturdy(b.level(), wall, d.getOpposite())) continue;
                    BlockPos at = p.immutable();
                    set(at, KeeperBlocks.CREEPING_FROST.get().defaultBlockState().setValue(CreepingFrostBlock.ON, d));
                    cracks.add(at);
                    break;
                }
            }
        }

        /** When all of them lie, every crack reaches out for its neighbours. */
        void join() {
            Set<BlockPos> all = new LinkedHashSet<>(cracks);
            for (BlockPos p : cracks) for (Direction d : Direction.values()) all.add(p.relative(d));
            for (BlockPos p : all) {
                BlockState now = b.get(p);
                if (!now.is(KeeperBlocks.CREEPING_FROST.get())) continue;
                BlockState then = CreepingFrostBlock.joined(now, b.level(), p);
                if (CreepingFrostBlock.alone(then)) set(p, AIR);
                else if (then != now) set(p, then);
            }
        }

        // ---- ice
        /** Spikes that the cold has driven out of the ground, all of them leaning away from the church. */
        void thorns(int wx, int wz) {
            int cell = 21, i = Math.floorDiv(wx, cell), j = Math.floorDiv(wz, cell);
            if (wx != i * cell + (int) (hash(s.seed(), i, 40, j) * cell) || wz != j * cell + (int) (hash(s.seed(), i, 41, j) * cell) || hash(s.seed(), i, 42, j) > 0.55) return;
            int u = s.u(wx, wz), v = s.v(wx, wz);
            double out = Dom.outside(dom.x(wx, wz), dom.z(wx, wz));
            if (out < 9 || share(s, wx, wz) < 0.5 || Parish.wall(u, v) < 4 || Abbey.occupied(s, u, v, 4) || Parish.road(s, u, v) < 5 || Parish.covers(s, u, v, 3)) return;
            double far = Math.hypot(u, v), du = u / far, dv = v / far;
            for (int k = 0; k < 2 + (int) (hash(s.seed(), i, 43, j) * 4); k++) {
                double turn = hash(s.seed(), i, 50 + k, j) * Mth.TWO_PI, off = k == 0 ? 0 : 1.6 + hash(s.seed(), i, 60 + k, j) * 1.8, lean = 0.32 + 0.2 * hash(s.seed(), i, 70 + k, j);
                BlockPos foot = s.at(u + (int) Math.round(Math.cos(turn) * off), v + (int) Math.round(Math.sin(turn) * off), 0);
                int y = b.ground(foot.getX(), foot.getZ(), Settlement.NONE), high = (k == 0 ? 4 : 2) + (int) (hash(s.seed(), i, 80 + k, j) * 3);
                if (y == Settlement.NONE || !b.get(foot.atY(y)).is(KeeperBlocks.CURSED_PERMAFROST.get())) continue;
                BlockPos last = foot.atY(y);
                for (int n = 0; n <= high; n++) {
                    BlockPos q = new BlockPos(foot.getX() + (int) Math.round((s.side().getStepX() * du + s.front().getStepX() * dv) * n * lean), y + n, foot.getZ() + (int) Math.round((s.side().getStepZ() * du + s.front().getStepZ() * dv) * n * lean));
                    if (q.getX() != last.getX() || q.getZ() != last.getZ()) b.open(q.below(), Blocks.BLUE_ICE.defaultBlockState());                   // never only corner to corner
                    if (n == 0) b.force(q, Blocks.BLUE_ICE.defaultBlockState());
                    else b.open(q, Blocks.BLUE_ICE.defaultBlockState());
                    last = q;
                }
                for (int n = 0; n < 2; n++) b.open(last.above(n + 1), EverfrostIcicleBlock.segment(NetherModule.EVERFROST_ICICLE.get().defaultBlockState(), Direction.UP, n, 2));
            }
        }

        // ---- things
        /** What the frost makes of one thing that grew, burned or stood here. The same thing if it leaves it alone. */
        private BlockState frozen(BlockPos p, BlockState now, double share, boolean glazed, boolean warm, boolean open) {
            Block block = now.getBlock();
            if (hangs(now) && b.get(p.above()).isAir()) return AIR;                                          // what it hung from has fallen in
            if (FeatureUtil.isFoliage(now) || petal(now)) return !glazed ? now : block instanceof SlabBlock ? AIR : KeeperBlocks.ICE_BOUND_LEAVES.get().defaultBlockState();
            if (now.is(TaleBlocks.GIANT_BELLFLOWER_STEM.get())) return !glazed ? now : KeeperBlocks.ICE_BOUND_LOG.get().withPropertiesOf(now);
            if (now.is(BlockTags.LOGS)) return glazed && grown(p) ? KeeperBlocks.ICE_BOUND_LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, now.getOptionalValue(RotatedPillarBlock.AXIS).orElse(Direction.Axis.Y)) : now;
            if (now.is(Blocks.WATER)) return open && now.getFluidState().isSource() && field(s.seed(), p.getX() / 31.0, p.getZ() / 31.0, 58) < share * 1.5 ? Blocks.ICE.defaultBlockState() : now;
            if (now.is(Blocks.LAVA)) return share < 1 ? now : Blocks.OBSIDIAN.defaultBlockState();
            if (!now.getFluidState().isEmpty()) return now;
            if (block instanceof dev.frostbound.block.GiftBlock) return hash(s.seed(), p.getX(), 60, p.getZ()) > share * 0.95 ? now : AIR;                                    // hardly anybody has brought a present here
            if (block instanceof FlowerPotBlock && !now.is(Blocks.FLOWER_POT)) return share < 0.6 ? now : Blocks.POTTED_DEAD_BUSH.defaultBlockState();
            if (share > 0.6 && block instanceof IronBarsBlock && !now.is(Blocks.IRON_BARS) && !now.is(KeeperBlocks.RIMED_GLASS_PANE.get())) return KeeperBlocks.RIMED_GLASS_PANE.get().withPropertiesOf(now);
            if (!warm) {
                if (block instanceof LanternBlock && !now.is(Blocks.SOUL_LANTERN) && !now.is(KeeperBlocks.FROZEN_LANTERN.get())) return KeeperBlocks.FROZEN_LANTERN.get().withPropertiesOf(now);
                if (now.is(Blocks.TORCH) || now.is(Blocks.WALL_TORCH)) return AIR;
                if (now.hasProperty(BlockStateProperties.LIT) && now.getValue(BlockStateProperties.LIT) && !now.is(Blocks.SOUL_CAMPFIRE)) return now.setValue(BlockStateProperties.LIT, false);
            }
            if (block instanceof VineBlock) return share < 1 ? now : AIR;
            if (block instanceof SnowLayerBlock || now.is(KeeperBlocks.RIMED_HUSK.get()) || now.is(KeeperBlocks.CREEPING_FROST.get())) return now;
            if (growth(now)) {
                boolean upper = now.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && now.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER;
                if (warm && share < 1) return hash(s.seed(), p.getX(), 59, p.getZ()) > share * 0.8 ? now : upper ? AIR : b.get(p.below()).canOcclude() ? KeeperBlocks.RIMED_HUSK.get().defaultBlockState() : now;
                return !upper && hash(s.seed(), p.getX(), 64, p.getZ()) < (tuft(p.getX(), p.getZ()) ? 0.5 : 0.07) && b.get(p.below()).canOcclude() ? KeeperBlocks.RIMED_HUSK.get().defaultBlockState() : AIR;
            }
            return now;
        }

        /** Frozen stalks stand together, as they grew. */
        private boolean tuft(int x, int z) {
            return field(s.seed(), x * 0.13, z * 0.13, 57) > 0.6;
        }

        /** Whether this log is part of a tree: there are leaves on it, or it is a branch of one that has some. */
        private boolean grown(BlockPos p) {
            if (leafy(p)) return true;
            Direction.Axis lies = b.get(p).getOptionalValue(RotatedPillarBlock.AXIS).orElse(Direction.Axis.Y);
            if (lies == Direction.Axis.Y) return false;
            for (Direction d : new Direction[]{Direction.fromAxisAndDirection(lies, Direction.AxisDirection.POSITIVE), Direction.fromAxisAndDirection(lies, Direction.AxisDirection.NEGATIVE)}) {
                BlockPos q = p.relative(d);
                for (int k = 0; k < 8 && b.reach(q.relative(d)) && (b.get(q).is(b.get(p).getBlock()) || b.get(q).is(KeeperBlocks.ICE_BOUND_LOG.get())); k++, q = q.relative(d)) if (leafy(q)) return true;
            }
            return false;
        }

        /** Whether there are leaves up along this log, or right beside it. */
        private boolean leafy(BlockPos p) {
            BlockPos.MutableBlockPos q = p.mutable();
            for (int k = 0; k < 28; k++) {
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockState side = b.get(q.relative(d));
                    if (FeatureUtil.isFoliage(side) || side.is(KeeperBlocks.ICE_BOUND_LEAVES.get())) return true;
                }
                BlockState up = b.get(q.move(Direction.UP));
                if (FeatureUtil.isFoliage(up) || up.is(KeeperBlocks.ICE_BOUND_LEAVES.get())) return true;
                if (!up.is(BlockTags.LOGS) && !up.is(KeeperBlocks.ICE_BOUND_LOG.get())) return false;
            }
            return false;
        }

        // ------------------------------------------------------------------------- whoever was out that night
        /** Herds, travellers and hunters of this chunk, all of them on their way from the church when it caught them. */
        void caught(int x0, int z0) {
            Caught.place(b, s, dom, x0, z0);
        }
    }

    /** The great bells of the ice meadow glow like lamps, and nothing does that here. */
    private static boolean petal(BlockState now) {
        return now.is(TaleBlocks.BELLFLOWER_PETAL_BLOCK.get()) || now.is(TaleBlocks.CRYSTAL_BELLFLOWER_BLOSSOM.get()) || now.is(TaleBlocks.BELLFLOWER_PETAL_STAIRS.get()) || now.is(TaleBlocks.BELLFLOWER_PETAL_SLAB.get());
    }

    /** What trees carry on their branches: a chain, a bell, a lantern. */
    private static boolean hangs(BlockState now) {
        return now.is(Blocks.IRON_CHAIN) && now.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y || now.getBlock() instanceof SleighBellBlock || now.getBlock() instanceof LanternBlock && now.getValue(LanternBlock.HANGING);
    }

    private static boolean growth(BlockState now) {
        return now.canBeReplaced() && now.getFluidState().isEmpty() || now.getBlock() instanceof net.minecraft.world.level.block.VegetationBlock || now.is(BlockTags.FLOWERS) || now.is(BlockTags.CROPS);
    }

    static boolean soil(BlockState now) {
        return now.is(BlockTags.DIRT) || now.is(BlockTags.BASE_STONE_OVERWORLD) || now.is(BlockTags.SAND) || now.is(Blocks.GRASS_BLOCK) || now.is(Blocks.PODZOL) || now.is(Blocks.MYCELIUM) || now.is(Blocks.COARSE_DIRT) || now.is(Blocks.ROOTED_DIRT)
            || now.is(Blocks.MUD) || now.is(Blocks.MOSS_BLOCK) || now.is(Blocks.CLAY) || now.is(Blocks.GRAVEL) || now.is(Blocks.SNOW_BLOCK) || now.is(Blocks.POWDER_SNOW) || now.is(Blocks.DIRT_PATH) || now.is(Blocks.FARMLAND)
            || now.is(BlockTags.TERRACOTTA) || now.is(Blocks.SANDSTONE) || now.is(Blocks.RED_SANDSTONE) || now.is(Blocks.CALCITE) || now.is(Blocks.PACKED_ICE) || now.is(KeeperBlocks.CURSED_PERMAFROST.get());
    }
}
