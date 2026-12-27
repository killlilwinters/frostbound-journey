package dev.frostbound.prank;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** Where a prankster hides, where it steps out to throw, and how a snowball gets from there to a head. */
final class PrankSpots {
    /** So far away it stands when it throws. */
    static final double NEAR = 5.0, FAR = 12.0;
    /** The flight of a thrown snowball, as the game reckons it. */
    private static final double SPEED = 1.3, GRAVITY = 0.03, DRAG = 0.99;
    private static final int LOOKS = 140, BEST = 5;

    /** A place behind something, and the one beside it from which the head is in plain view. In the open both are the same. */
    record Spot(BlockPos hide, BlockPos stand, boolean covered) {}

    private PrankSpots() {}

    // ------------------------------------------------------------------------------------------------------- the ground
    /** How high one stands above the bottom of this block, snow on the ground included, or -1 where nobody can stand. */
    static double footing(Level level, BlockPos p) {
        if (!level.getFluidState(p).isEmpty() || !level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()) return -1;
        VoxelShape here = level.getBlockState(p).getCollisionShape(level, p);
        if (!here.isEmpty()) return here.max(Direction.Axis.Y) < 0.5 ? here.max(Direction.Axis.Y) : -1;
        BlockState under = level.getBlockState(p.below());
        return under.isFaceSturdy(level, p.below(), Direction.UP) ? 0 : -1;
    }

    static Vec3 feet(Level level, BlockPos p) { return Vec3.atBottomCenterOf(p).add(0, Math.max(0, footing(level, p)), 0); }

    /** The ground in this column nearest to the given height, or null. */
    static @Nullable BlockPos ground(Level level, BlockPos near, int reach) {
        for (int k = 0; k <= reach * 2; k++) {
            BlockPos p = near.above(k % 2 == 0 ? k / 2 : -(k + 1) / 2);
            if (footing(level, p) >= 0) return p;
        }
        return null;
    }

    // --------------------------------------------------------------------------------------------------------- the eyes
    /** Whether something solid stands between these eyes and a goblin at that place, cap and feet. */
    static boolean hidden(Level level, LivingEntity from, Vec3 feet) {
        for (double up : new double[]{0.25, 1.0}) if (free(level, from.getEyePosition(), feet.add(0, up, 0), from, ClipContext.Block.VISUAL)) return false;
        return true;
    }

    /** 1: they look straight at it, 0: it is beside them, -1: it is behind their back. */
    static double facing(LivingEntity who, Vec3 at) {
        Vec3 to = at.subtract(who.position()).multiply(1, 0, 1).normalize();
        return Vec3.directionFromRotation(0, who.getYHeadRot()).dot(to);
    }

    private static boolean free(Level level, Vec3 a, Vec3 b, Entity who, ClipContext.Block shape) {
        return level.clip(new ClipContext(a, b, shape, ClipContext.Fluid.NONE, who)).getType() == HitResult.Type.MISS;
    }

    // -------------------------------------------------------------------------------------------------------- the throw
    static Vec3 hand(Vec3 feet, Vec3 to) { return feet.add(0, 1.0, 0).add(to.subtract(feet).multiply(1, 0, 1).normalize().scale(0.3)); }

    /** The way a snowball has to leave the hand to arrive there, or null when a block is in its way. */
    static @Nullable Vec3 flight(Level level, Vec3 from, Vec3 to, Entity who) {
        double far = to.subtract(from).horizontalDistance();
        if (far < 1.0) return null;
        Vec3 aim = to;
        for (int k = 0; k < 6; k++) aim = aim.add(0, to.y - heightAt(from, aim, far), 0);
        Vec3 start = aim.subtract(from).normalize().scale(SPEED), v = start, p = from;
        Vec3 side = new Vec3(-v.z, 0, v.x).normalize().scale(0.2);                                               // it is as thick as a fist, and no goblin throws like a ruler
        for (int t = 0; t < 40; t++) {
            v = v.add(0, -GRAVITY, 0).scale(DRAG);
            Vec3 next = p.add(v);
            boolean there = next.subtract(from).horizontalDistance() >= far - 0.3;
            if (there) next = to;
            for (Vec3 off : new Vec3[]{Vec3.ZERO, side, side.reverse()}) if (!free(level, p.add(off), next.add(off), who, ClipContext.Block.COLLIDER)) return null;
            if (there) return start;
            p = next;
        }
        return null;
    }

    /** How high it is when it has come that far. */
    private static double heightAt(Vec3 from, Vec3 aim, double far) {
        Vec3 v = aim.subtract(from).normalize().scale(SPEED), p = from;
        double gone = 0;
        for (int t = 0; t < 60; t++) {
            v = v.add(0, -GRAVITY, 0).scale(DRAG);
            double step = v.horizontalDistance();
            if (gone + step >= far) return p.y + v.y * (far - gone) / step;
            gone += step;
            p = p.add(v);
        }
        return p.y;
    }

    /** About how many ticks it is in the air. */
    static double ticks(Vec3 from, Vec3 to) { return to.distanceTo(from) / (SPEED * 0.96); }

    /** The same for somebody who stands in the way: a cow, or a friend. */
    static boolean blocked(Level level, Vec3 from, Vec3 to, Entity thrower, Entity mark) {
        return !level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(0.5), e -> e != thrower && e != mark && !e.isSpectator() && e.getBoundingBox().inflate(0.35).clip(from, to).isPresent()).isEmpty();
    }

    // -------------------------------------------------------------------------------------------------------- the places
    /** Whether this is still a place for the prank: the right distance, not before their eyes, and the head in reach. */
    static boolean good(ServerLevel level, LivingEntity mark, Spot spot) {
        Vec3 at = feet(level, spot.stand());
        double far = at.subtract(mark.position()).horizontalDistance();
        return far >= NEAR - 1 && far <= FAR + 2 && facing(mark, at) < 0.6 && flight(level, hand(at, mark.getEyePosition()), mark.getEyePosition(), mark) != null;
    }

    /** Places around somebody from which their back or their side can be hit, the best first. Behind a tree, a drift or a wall is better than in the open, and in the open only their back will do. */
    static List<Spot> around(ServerLevel level, LivingEntity mark) {
        record Found(Spot spot, double worth) {}
        RandomSource random = level.getRandom();
        List<Found> found = new ArrayList<>();
        Vec3 head = mark.getEyePosition();
        for (int k = 0; k < LOOKS; k++) {
            double turn = random.nextDouble() * Math.PI * 2, far = NEAR + random.nextDouble() * (FAR - NEAR);
            BlockPos column = BlockPos.containing(mark.getX() + Math.cos(turn) * far, mark.getY() + 0.5, mark.getZ() + Math.sin(turn) * far);
            if (!level.isLoaded(column)) continue;
            BlockPos hide = ground(level, column, 4);
            if (hide == null) continue;
            Vec3 at = feet(level, hide);
            double facing = facing(mark, at);
            if (facing > 0.45) continue;
            boolean covered = hidden(level, mark, at);
            if (!covered && facing > -0.35) continue;
            BlockPos stand = covered ? beside(level, mark, hide) : flight(level, hand(at, head), head, mark) != null ? hide : null;
            if (stand != null) found.add(new Found(new Spot(hide, stand, covered), (covered ? 6 : 0) - facing * 2 - Math.abs(far - 8) * 0.35 + random.nextDouble() * 1.5));
        }
        return found.stream().sorted(Comparator.comparingDouble(f -> -f.worth())).limit(BEST).map(Found::spot).toList();
    }

    /** One step out of the hiding place, where nothing is between the hand and the head. */
    private static @Nullable BlockPos beside(ServerLevel level, LivingEntity mark, BlockPos hide) {
        BlockPos best = null;
        for (BlockPos q : BlockPos.betweenClosed(hide.offset(-1, -1, -1), hide.offset(1, 1, 1))) {
            if (footing(level, q) < 0 || best != null && best.distSqr(hide) <= q.distSqr(hide)) continue;
            Vec3 at = feet(level, q);
            if (flight(level, hand(at, mark.getEyePosition()), mark.getEyePosition(), mark) != null) best = q.immutable();
        }
        return best;
    }
}
