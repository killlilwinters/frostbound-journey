package dev.frostbound.wild.parish;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Whether a coffin with four who carry it fits somewhere. It is much longer than it is wide, and the game only knows bodies that are as long as they are wide. */
final class Room {
    enum Fit { YES, WALL, EDGE }

    /** Where they walk, as in the model: front right, front left, back right, back left; aside (to their left) and ahead, in blocks. */
    static final double[][] SLOTS = {{-9 / 16.0, 13 / 16.0}, {9 / 16.0, 13 / 16.0}, {-9 / 16.0, -13 / 16.0}, {9 / 16.0, -13 / 16.0}};
    /** How far up or down one of them can be from the others. */
    static final double STEP = 1.05;
    private static final double[] ALONG = {-1.02, -0.34, 0.34, 1.02};

    private Room() {}

    static Vec3 at(Vec3 middle, float yaw, double aside, double ahead) { return middle.add(Vec3.directionFromRotation(0, yaw).scale(ahead)).add(Vec3.directionFromRotation(0, yaw - 90).scale(aside)); }

    static Vec3 slot(Vec3 middle, float yaw, int k) { return at(middle, yaw, SLOTS[k][0], SLOTS[k][1]); }

    /** How high the ground is here: NaN if it goes down too far or into water, infinite if there is something in the way. */
    static double ground(CollisionGetter level, double x, double near, double z) {
        BlockPos p = BlockPos.containing(x, near + 0.05, z);
        for (int k = 1; k >= -2; k--) {
            BlockPos q = p.above(k);
            BlockState state = level.getBlockState(q);
            if (!state.getFluidState().isEmpty()) return Double.NaN;
            VoxelShape shape = state.getCollisionShape(level, q);
            if (shape.isEmpty()) continue;
            double top = q.getY() + shape.max(Direction.Axis.Y);
            return top > near + STEP ? Double.POSITIVE_INFINITY : top < near - STEP ? Double.NaN : top;
        }
        return Double.NaN;
    }

    /** @param fallen a bit for each of them who is no longer there and needs no room */
    static Fit fits(CollisionGetter level, Entity who, Vec3 middle, float yaw, int fallen) {
        Fit all = Fit.YES;
        for (int k = 0; k < 4; k++) {
            if ((fallen & 1 << k) != 0) continue;
            Vec3 at = slot(middle, yaw, k);
            double y = ground(level, at.x, middle.y, at.z);
            if (y == Double.POSITIVE_INFINITY) return Fit.WALL;
            if (Double.isNaN(y)) all = Fit.EDGE;
            else if (!free(level, who, new AABB(at.x - 0.27, y + 0.12, at.z - 0.27, at.x + 0.27, y + 1.72, at.z + 0.27))) return Fit.WALL;
        }
        for (double z : ALONG) {
            Vec3 at = at(middle, yaw, 0, z);
            if (!free(level, who, new AABB(at.x - 0.33, middle.y + 1.25, at.z - 0.33, at.x + 0.33, middle.y + 1.95, at.z + 0.33))) return Fit.WALL;
        }
        return all;
    }

    private static boolean free(CollisionGetter level, Entity who, AABB box) { return level.noBlockCollision(who, box); }

    /** Enough for them to come here at all, whichever way they look. */
    static boolean free(CollisionGetter level, BlockPos pos) {
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (!Double.isFinite(ground(level, pos.getX() + 0.5 + dx, pos.getY(), pos.getZ() + 0.5 + dz))) return false;
        return level.noBlockCollision(null, new AABB(pos).inflate(1, 0, 1).setMinY(pos.getY() + STEP + 0.1).setMaxY(pos.getY() + 2.6));
    }

    static float toward(Vec3 from, Vec3 to) { return (float) (Mth.atan2(to.z - from.z, to.x - from.x) * Mth.RAD_TO_DEG) - 90; }
}
