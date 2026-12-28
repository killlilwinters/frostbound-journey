package dev.frostbound.wild.cathedral;

import dev.frostbound.tale.CathedralBlocks;
import dev.frostbound.wild.tinsel.Footing;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Where masons put a gargoyle: on top of a wall, with nothing in front of its face. And how one gets up there, if one is of stone. */
final class Ledge {
    /** So deep it has to go down in front of it, and so high above the ground it may be. */
    private static final int DROP = 3, HIGHEST = 13;

    private Ledge() {}

    record Seat(BlockPos at, Direction out) {}

    static boolean masonry(BlockState state) {
        return state.is(CathedralBlocks.CATHEDRAL_MOSSY_ASHLAR) || state.is(CathedralBlocks.CATHEDRAL_MOSSY_ASHLAR_SLAB) || state.is(CathedralBlocks.CATHEDRAL_MOSSY_ASHLAR_STAIRS) || state.is(CathedralBlocks.CARVED_GOTHIC_PILLAR)
            || state.is(CathedralBlocks.SOOT_BLACKENED_ASHLAR) || state.is(CathedralBlocks.SOOT_BLACKENED_PILLAR);
    }

    /** The nearest one on something that belongs to this land, or null. It looks to where it goes down farthest. */
    static @Nullable Seat find(ServerLevel level, BlockPos from, int far, Entity who) {
        List<Seat> all = new ArrayList<>();
        for (int dx = -far; dx <= far; dx++) for (int dz = -far; dz <= far; dz++) {
            int x = from.getX() + dx, z = from.getZ() + dz;
            if (!level.hasChunk(x >> 4, z >> 4)) continue;
            for (int high = 3; high <= HIGHEST; high++) {
                BlockPos p = new BlockPos(x, from.getY() + high, z);
                if (!masonry(level.getBlockState(p.below())) || !Footing.stands(level, p, 2)) continue;
                Direction best = null;
                int deep = DROP - 1;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    int fall = 0;
                    while (fall < HIGHEST && Footing.open(level, p.relative(d).below(fall)) && Footing.open(level, p.relative(d, 2).below(fall))) fall++;
                    fall--;                                                                                       // the first of them is its own height
                    if (fall <= deep) continue;
                    deep = fall;
                    best = d;
                }
                if (best != null) all.add(new Seat(p, best));
            }
        }
        all.sort(java.util.Comparator.comparingDouble(s -> s.at.distSqr(from)));
        for (Seat s : all) if (level.noCollision(who, who.getType().getDimensions().makeBoundingBox(Vec3.atBottomCenterOf(s.at)).deflate(0.01))) return s;
        return null;
    }

    /** Where it is at {@code t} of its leap, 0 to 1. */
    static Vec3 arc(Vec3 from, Vec3 to, double t) {
        double up = Math.max(from.y, to.y) + 1.2 + 0.08 * from.distanceTo(to);
        double y = (1 - t) * (1 - t) * from.y + 2 * t * (1 - t) * (2 * up - (from.y + to.y) / 2) + t * t * to.y;
        return new Vec3(from.x + (to.x - from.x) * t, y, from.z + (to.z - from.z) * t);
    }

    /** The same for one that topples over the edge: forward first, only {@code hop} above it, and then down like a stone. */
    static Vec3 tumble(Vec3 from, Vec3 to, double t, double hop) {
        double drop = Math.max(0, from.y - to.y), push = 2 * (hop + Math.sqrt(hop * hop + hop * drop)), along = t * (2 - t);
        return new Vec3(from.x + (to.x - from.x) * along, from.y + push * t - (push + from.y - to.y) * t * t, from.z + (to.z - from.z) * along);
    }

    /** Is there nothing in its way? It is broad, and it does not go through walls. */
    static boolean clear(ServerLevel level, Entity who, Vec3 from, Vec3 to) { return clear(level, who, t -> arc(from, to, t)); }

    static boolean clear(ServerLevel level, Entity who, DoubleFunction<Vec3> way) {
        for (int k = 1; k <= 32; k++)
            if (!level.noBlockCollision(who, who.getType().getDimensions().makeBoundingBox(way.apply(k / 32.0).add(0, 0.01, 0)).deflate(0.02, 0, 0.02))) return false;
        return true;
    }

    /** A place on the ground from where, or to where, it can leap; nearest to {@code near}. */
    static @Nullable Vec3 below(ServerLevel level, Entity who, Vec3 ledge, Vec3 near, double least, double most, boolean up) {
        Vec3 best = null;
        BlockPos middle = BlockPos.containing(near);
        int r = (int) Math.ceil(most);
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            BlockPos p = Footing.near(level, middle.offset(dx, 0, dz), 2, 3, 2);
            if (p == null) continue;
            Vec3 at = Vec3.atBottomCenterOf(p);
            double far = at.subtract(near).horizontalDistance();
            if (far < least || far > most || best != null && at.distanceToSqr(near) >= best.distanceToSqr(near)) continue;
            if (up ? clear(level, who, at, ledge) : clear(level, who, ledge, at)) best = at;
        }
        return best;
    }
}
