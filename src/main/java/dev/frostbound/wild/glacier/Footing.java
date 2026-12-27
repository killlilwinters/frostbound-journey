package dev.frostbound.wild.glacier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** What the ground is like: how high it lies, and whether somebody may be pushed that way. On the glacier and in the fjord there is an edge everywhere, and nobody is to be swept over one. */
public final class Footing {
    /** How far a push carries on ice, in blocks for each block per tick. So far one has to look before one pushes somebody and lets them glide. */
    public static final double GLIDE = 10;

    private Footing() {}

    /** The top of what one would stand on inside this block, or NaN. */
    public static double top(ServerLevel level, BlockPos p) {
        BlockState state = level.getBlockState(p);
        VoxelShape shape = state.getCollisionShape(level, p);
        return shape.isEmpty() ? Double.NaN : p.getY() + shape.max(Direction.Axis.Y);
    }

    /** How high the ground lies here, looked for from {@code up} blocks above {@code near} to {@code down} blocks below it; NaN if there is none, if it is under water or if there are not two blocks of air over it. */
    public static double ground(ServerLevel level, double x, double near, double z, int up, int down) {
        BlockPos p = BlockPos.containing(x, near + 0.02, z);
        for (int k = up; k >= -down; k--) {
            BlockPos q = p.above(k);
            double top = top(level, q);
            if (Double.isNaN(top)) {
                if (!level.getFluidState(q).isEmpty()) return Double.NaN;
                continue;
            }
            boolean whole = top > q.getY() + 0.95;
            return open(level, q.above()) && (whole ? open(level, q.above(2)) : true) && level.getFluidState(q).isEmpty() ? top : Double.NaN;
        }
        return Double.NaN;
    }

    private static boolean open(ServerLevel level, BlockPos p) { return level.getBlockState(p).getCollisionShape(level, p).isEmpty() && level.getFluidState(p).isEmpty(); }

    /** Is there firm ground, no more than two blocks down, for so many blocks in this direction? A wall is as good as ground: it stops whoever is pushed. */
    public static boolean safe(ServerLevel level, LivingEntity who, Vec3 way, double far) {
        Vec3 flat = way.multiply(1, 0, 1);
        if (flat.lengthSqr() < 1.0E-6) return true;
        flat = flat.normalize();
        double y = who.getY();
        for (double d = 0.6; d <= far; d += 0.7) {
            Vec3 at = who.position().add(flat.scale(d));
            BlockPos p = BlockPos.containing(at.x, y + 0.6, at.z);
            if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty() && top(level, p) > y + 0.7) return true;
            Double ground = under(level, p);
            if (ground == null) return false;
            y = ground;
        }
        return true;
    }

    private static @Nullable Double under(ServerLevel level, BlockPos p) {
        for (int k = 0; k <= 3; k++) {
            BlockPos q = p.below(k);
            if (!level.getFluidState(q).isEmpty()) return null;
            double top = top(level, q);
            if (!Double.isNaN(top)) return top;
        }
        return null;
    }

    /** After an ordinary blow: it throws nobody over an edge or into the water either. */
    public static void steady(ServerLevel level, LivingEntity who) { if (!safe(level, who, who.getDeltaMovement(), GLIDE * who.getDeltaMovement().horizontalDistance())) stand(who); }

    private static void stand(LivingEntity who) {
        who.setDeltaMovement(0, who.getDeltaMovement().y, 0);
        who.needsSync = true;
    }

    /** Pushes somebody. If there is an edge or water that way they are not pushed but stand where they are, whatever else has just given them a blow; and in case they get to one all the same they come down softly. False if
     * they were not pushed. */
    public static boolean push(ServerLevel level, LivingEntity who, Vec3 how, double far) {
        if (who.isPassenger() || who.isSleeping()) return false;
        if (!safe(level, who, how, far)) {
            stand(who);
            return false;
        }
        who.setDeltaMovement(how.x, Math.max(who.getDeltaMovement().y, how.y), how.z);
        who.needsSync = true;
        if (!who.hasEffect(MobEffects.SLOW_FALLING)) who.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false, false));
        return true;
    }
}
