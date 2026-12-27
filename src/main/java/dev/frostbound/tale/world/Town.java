package dev.frostbound.tale.world;

import dev.frostbound.worldgen.feature.FeatureUtil;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;

/** A place on dry land with several buildings, the lanes between them, and lamps along the lanes. Which building stands where is written down once; each chunk builds its own share. */
final class Town {
    interface Part {
        void build(Plan p, Brush b, Settlement.Site s);
    }

    /** {@code u} to the right and {@code v} toward whoever comes in from the front; {@code half} is how far the lot reaches. The plan of a part looks toward the front. A lot that is
     *  {@code fixed} lies at the height of the heart, whatever the ground does there, or if there is none. */
    record Lot(int u, int v, int half, Part part, boolean fixed) {
        Lot(int u, int v, int half, Part part) {
            this(u, v, half, part, false);
        }
    }

    final Settlement.Kind kind;
    private final Function<Brush, BlockState> lane;
    private final Supplier<? extends Block> post, lamp;
    private final int steep;
    private final Function<Settlement.Site, Lot[]> plan;
    private int reach;

    /** @param steep how much higher or lower than the heart a lot may lie */
    Town(Settlement.Kind kind, int steep, Function<Brush, BlockState> lane, Supplier<? extends Block> post, Supplier<? extends Block> lamp, Lot... lots) {
        this(kind, steep, lane, post, lamp, s -> lots);
    }

    /** For towns whose shape depends on where they stand, such as along a river. The same site must always give the same plan. */
    Town(Settlement.Kind kind, int steep, Function<Brush, BlockState> lane, Supplier<? extends Block> post, Supplier<? extends Block> lamp, Function<Settlement.Site, Lot[]> plan) {
        this.kind = kind;
        this.steep = steep;
        this.lane = lane;
        this.post = post;
        this.lamp = lamp;
        this.plan = plan;
        this.reach = kind.radius();
    }

    /** For a place that has something outside its gates. Where it stands does not change by this. */
    Town reaching(int far) {
        reach = far;
        return this;
    }

    /** Ground that does not differ by more than {@code even} within {@code reach} blocks. */
    static Settlement.Kind inland(ResourceKey<Biome> biome, int cell, int radius, long salt, int reach, int even) {
        return new Settlement.Kind(biome, cell, radius, 34, 1.0, salt, (land, x, z, seed) -> {
            int mid = land.height(x, z), low = mid, high = mid;
            if (mid < 63) return null;
            Direction front = Direction.NORTH;
            int down = Integer.MAX_VALUE;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int sum = 0;
                for (int far = reach / 2; far <= reach; far += reach / 2) for (int side = -1; side <= 1; side++) {
                    int y = land.height(x + d.getStepX() * far + d.getStepZ() * side * reach / 2, z + d.getStepZ() * far + d.getStepX() * side * reach / 2);
                    low = Math.min(low, y);
                    high = Math.max(high, y);
                    if (high - low > even || low < 62) return null;
                    sum += y;
                }
                if (sum < down) {
                    down = sum;
                    front = d;
                }
            }
            return new Settlement.Site(new BlockPos(x, mid, z), front, new int[0], seed);
        });
    }

    Lot[] lots(Settlement.Site s) {
        return plan.apply(s);
    }

    private Settlement.Site near(Brush b) {
        return Settlement.near(b.level(), kind, b.at().getX(), b.at().getZ(), reach);
    }

    boolean covers(Brush b, int margin) {
        Settlement.Site s = near(b);
        if (s == null) return false;
        int u = s.u(b.at().getX(), b.at().getZ()), v = s.v(b.at().getX(), b.at().getZ());
        for (Lot l : plan.apply(s)) if (Math.abs(u - l.u) <= l.half + margin && Math.abs(v - l.v) <= l.half + margin || along(l, u, v) < 2.6) return true;
        return false;
    }

    /** Whether one of its buildings stands here, for a place that has no lanes. */
    boolean built(Brush b, int margin) {
        Settlement.Site s = near(b);
        if (s == null) return false;
        int u = s.u(b.at().getX(), b.at().getZ()), v = s.v(b.at().getX(), b.at().getZ());
        for (Lot l : plan.apply(s)) if (Math.abs(u - l.u) <= l.half + margin && Math.abs(v - l.v) <= l.half + margin) return true;
        return false;
    }

    /** How far (u, v) lies from the lane that leads to this lot. */
    private static double along(Lot l, int u, int v) {
        double long_ = Math.hypot(l.u, l.v), t = long_ < 1 ? 0 : Math.clamp((u * l.u + v * l.v) / (long_ * long_), 0, 1);
        double bend = Math.sin(t * Math.PI) * Math.sin(l.u * 0.7 + l.v) * long_ * 0.14;
        return Math.hypot(u - l.u * t + (long_ < 1 ? 0 : l.v / long_ * bend), v - l.v * t - (long_ < 1 ? 0 : l.u / long_ * bend));
    }

    boolean lanes(Brush b) {
        int x0 = b.at().getX() & ~15, z0 = b.at().getZ() & ~15;
        Settlement.Site s = Settlement.near(b.level(), kind, x0 + 8, z0 + 8, reach);
        if (s == null) return false;
        Lot[] lots = plan.apply(s);
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) {
            int u = s.u(x, z), v = s.v(x, z);
            double d = 99;
            for (Lot l : lots) d = Math.min(d, along(l, u, v));
            if (d > 3.2) continue;
            int y = b.ground(x, z, Settlement.NONE);
            if (y == Settlement.NONE || Math.abs(y - s.heart().getY()) > steep + 4) continue;
            BlockPos q = new BlockPos(x, y, z);
            if (built(b, q)) continue;
            if (d < 1.4 && b.chance(0.92)) {
                b.force(q, lane.apply(b));
                if (!b.get(q.above()).isAir()) b.force(q.above(), Brush.AIR);
            } else if (d > 2 && Math.floorMod(x * 5 + z * 11, 47) == 0 && b.isOpen(q.above())) {
                b.force(q.above(), post.get().defaultBlockState());
                b.force(q.above(2), post.get().defaultBlockState());
                b.force(q.above(3), lamp.get().defaultBlockState());
            }
        }
        return true;
    }

    /** Whether a house of the next chunk stands here already. No lane runs through a parlor. */
    private static boolean built(Brush b, BlockPos ground) {
        BlockState s = b.get(ground);
        if (s.is(BlockTags.PLANKS) || s.is(BlockTags.STAIRS) || s.is(BlockTags.SLABS) || b.get(ground.above()).getBlock() instanceof FenceBlock) return true;
        for (int y = 2; y <= 9; y++) {
            BlockState over = b.get(ground.above(y));
            if (over.canOcclude() && !FeatureUtil.isFoliage(over) && !over.is(BlockTags.LOGS)) return true;
        }
        return false;
    }

    boolean parts(Brush b) {
        Settlement.Site s = Settlement.near(b.level(), kind, (b.at().getX() & ~15) + 8, (b.at().getZ() & ~15) + 8, reach);
        return s != null && parts(b, s);
    }

    /** Those of its lots that lie in this chunk. */
    boolean parts(Brush b, Settlement.Site s) {
        int x0 = b.at().getX() & ~15, z0 = b.at().getZ() & ~15;
        for (Lot l : plan.apply(s)) {
            BlockPos q = s.at(l.u, l.v, 0);
            if ((q.getX() & ~15) != x0 || (q.getZ() & ~15) != z0) continue;
            int y = l.fixed ? s.heart().getY() : b.ground(q.getX(), q.getZ(), Settlement.NONE);
            if (y == Settlement.NONE || Math.abs(y - s.heart().getY()) > steep || !b.level().getFluidState(q.atY(y + 1)).isEmpty()) continue;
            Brush here = b.moved(q.atY(y));
            Plan p = new Plan(here, here.at(), s.front());
            l.part.build(p, here, s);
            p.finish();
        }
        return true;
    }

    // ------------------------------------------------------------------------- what every part needs
    /** Cuts and fills the ground to the floor of the plan, and keeps whatever it was covered with. */
    static void terrace(Plan p, int u0, int v0, int u1, int v1) {
        terrace(p, u0, v0, u1, v1, q -> false);
    }

    /** The same, but it leaves alone the columns in which a neighbor has something standing. */
    static void terrace(Plan p, int u0, int v0, int u1, int v1, Predicate<BlockPos> theirs) {
        Brush b = p.b;
        for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) {
            BlockPos q = p.at(u, v, 0);
            if (theirs.test(q)) continue;
            int g = b.ground(q.getX(), q.getZ(), Settlement.NONE);
            if (g == Settlement.NONE || Math.abs(g - q.getY()) > 9) continue;
            BlockState cover = b.get(q.atY(g));
            for (int y = Math.max(g, q.getY()) + 9; y > q.getY(); y--) {
                BlockState s = b.get(q.atY(y));
                boolean post = s.getBlock() instanceof FenceBlock || s.getBlock() instanceof LanternBlock;                   // of a lane that an earlier chunk has laid
                if (!s.isAir() && (y <= g + 1 || post || FeatureUtil.isFoliage(s) || s.is(BlockTags.LOGS) || s.canBeReplaced())) b.force(q.atY(y), Brush.AIR);
            }
            for (int y = g; y < q.getY(); y++) b.force(q.atY(y), Blocks.DIRT.defaultBlockState());
            if (g != q.getY()) b.force(q, cover);
        }
    }

    /** Puts a creature where it fits: here, or up to a block and a half to one side. The place beside a wall that is wide enough for a cat is too narrow for a horse. */
    public static boolean settle(ServerLevelAccessor level, Mob mob, BlockPos at, float yaw) {
        for (int far = 0; far <= 3; far++) for (int x = -far; x <= far; x++) for (int z = -far; z <= far; z++) {
            if (Math.max(Math.abs(x), Math.abs(z)) != far) continue;
            mob.snapTo(at.getX() + 0.5 + x * 0.5, at.getY(), at.getZ() + 0.5 + z * 0.5, yaw, 0);
            BlockPos under = mob.blockPosition().below();
            if (level.noCollision(mob) && level.getBlockState(under).isFaceSturdy(level, under, Direction.UP)) return true;
        }
        return false;
    }

    static boolean settle(Brush b, Mob mob, BlockPos at, float yaw) {
        return settle(b.level(), mob, at, yaw);
    }

    /** Somebody who stayed behind. */
    static void animal(Brush b, BlockPos at, EntityType<? extends Mob> type) {
        if (!b.isOpen(at) || !b.reach(at)) return;
        Mob mob = type.create(b.level().getLevel(), EntitySpawnReason.STRUCTURE);
        if (mob == null) return;
        if (!settle(b, mob, at, b.random().nextFloat() * 360)) return;
        mob.finalizeSpawn(b.level(), b.level().getCurrentDifficultyAt(at), EntitySpawnReason.STRUCTURE, null);
        mob.setPersistenceRequired();
        b.level().addFreshEntityWithPassengers(mob);
    }
}
