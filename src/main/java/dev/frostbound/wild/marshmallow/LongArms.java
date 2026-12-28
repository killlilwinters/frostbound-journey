package dev.frostbound.wild.marshmallow;

import dev.frostbound.wild.Blows;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The arms of the {@link TallTale}, where they are nothing but a shadow on the ground. They creep along it, up one step and down two, after whoever they are meant for, and they end exactly where the light of a fire
 * begins. They are only drawn: no block is changed for them.
 *
 * <p>The way they take is a row of points a tenth of a block apart. Only how it bends is sent, three bits for every piece of it; both sides find the ground under it by themselves.
 */
public class LongArms extends Entity {
    /** How bright it has to be for a shadow of this kind to end: seven blocks from a torch. */
    static final int LIGHT = 7;
    static final double STEP = 0.1, SPEED = 0.22;
    private static final int PIECE = 6, PIECES = 20, BEND = 10;
    static final int CREEPS = 0, RETREATS = 1, BURNS = 2;
    private static final EntityDataAccessor<Long> BENDS = SynchedEntityData.defineId(LongArms.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> LENGTH = SynchedEntityData.defineId(LongArms.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(LongArms.class, EntityDataSerializers.INT);

    private final List<Vec3> points = new ArrayList<>();
    private @Nullable TallTale teller;
    private boolean atLight, atWall;
    private int age, burning;
    private long known = -1;
    /** For whoever draws it. */
    float before;

    public LongArms(EntityType<? extends LongArms> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** They begin where its hands lie. Null if there is no ground there. */
    static @Nullable LongArms lay(ServerLevel level, TallTale teller, Vec3 toward) {
        LongArms one = new LongArms(MarshmallowLife.LONG_ARMS.get(), level);
        Vec3 way = toward.subtract(teller.position()).multiply(1, 0, 1).normalize(), from = teller.position().add(way.scale(teller.hands()));
        double ground = ground(level, from.x, teller.getY(), from.z);
        if (Double.isNaN(ground)) {                                                                                // it stands close to a wall
            from = teller.position().add(way.scale(0.4));
            ground = ground(level, from.x, teller.getY(), from.z);
        }
        if (Double.isNaN(ground)) return null;
        one.teller = teller;
        one.setPos(from.x, ground, from.z);
        one.setYRot((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90);
        one.points.add(one.position());
        level.addFreshEntity(one);
        return one;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(BENDS, 0L);
        data.define(LENGTH, 0F);
        data.define(STATE, CREEPS);
    }

    // ------------------------------------------------------------------------- the way over the ground
    /** The top of the ground there, one block up or two down from where one comes from; NaN if there is a wall, a cliff or water. */
    static double ground(Level level, double x, double near, double z) {
        for (int k = 1; k >= -2; k--) {
            BlockPos p = BlockPos.containing(x, near + 0.02 + k, z);
            if (!level.getFluidState(p).isEmpty()) return Double.NaN;
            var shape = level.getBlockState(p).getCollisionShape(level, p);
            if (shape.isEmpty()) continue;
            double top = p.getY() + shape.max(Direction.Axis.Y);
            return top <= near + 1.01 && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty() ? top : Double.NaN;
        }
        return Double.NaN;
    }

    private static int light(Level level, Vec3 at) { return level.getBrightness(LightLayer.BLOCK, BlockPos.containing(at.x, at.y + 0.1, at.z)); }

    private int bend(int piece) { return (int) (entityData.get(BENDS) >>> 3 * piece & 7); }

    private double heading(int piece) {
        double yaw = getYRot();
        for (int k = 0; k <= piece; k++) {
            int bend = bend(k);
            yaw += bend == 0 ? 0 : (bend - 4) * BEND;
        }
        return yaw;
    }

    private @Nullable Vec3 next() {
        Vec3 last = points.getLast(), way = Vec3.directionFromRotation(0, (float) heading(Math.min(PIECES - 1, (points.size() - 1) / PIECE)));
        double x = last.x + way.x * STEP, z = last.z + way.z * STEP, y = ground(level(), x, last.y, z);
        return Double.isNaN(y) ? null : new Vec3(x, y, z);
    }

    /** As far as it lies there now, from the hands to the fingertips. */
    List<Vec3> points() { return Collections.unmodifiableList(points); }

    Vec3 tip() { return points.isEmpty() ? position() : points.getLast(); }

    double length() { return (points.size() - 1) * STEP; }

    int state() { return entityData.get(STATE); }

    float burnt() { return burning; }

    boolean atLight() { return atLight; }

    // ------------------------------------------------------------------------- the server
    /** A little farther, toward somebody, but no farther than that. */
    void creep(ServerLevel level, @Nullable Vec3 toward, double most) {
        atLight = atWall = false;
        double want = Math.min(Math.min(length() + SPEED, most), PIECES * PIECE * STEP);
        while (length() + STEP * 0.5 < want) {
            int k = points.size() - 1;
            if (k % PIECE == 0) turn(k / PIECE, toward);
            Vec3 p = next();
            if (p == null) atWall = true;
            else if (light(level, p) >= LIGHT) atLight = true;
            if (atWall || atLight) break;
            points.add(p);
        }
        entityData.set(LENGTH, (float) length());
        Vec3 tip = tip();
        if (atLight && age % 4 == 0) level.sendParticles(ParticleTypes.SMALL_FLAME, tip.x, tip.y + 0.06, tip.z, 2, 0.3, 0.02, 0.3, 0.005);
        else if (age % 3 == 0) level.sendParticles(ParticleTypes.SMOKE, tip.x, tip.y + 0.05, tip.z, 1, 0.25, 0.02, 0.25, 0.005);
    }

    private void turn(int piece, @Nullable Vec3 toward) {
        int bend = 0;
        if (toward != null && piece > 0) {
            Vec3 to = toward.subtract(tip());
            double yaw = Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG - 90;
            bend = Math.clamp(Math.round(Mth.wrapDegrees(yaw - heading(piece - 1)) / BEND), -3, 3) + 4;
        }
        long all = entityData.get(BENDS) & ~(-1L << 3 * piece);
        entityData.set(BENDS, all | (long) bend << 3 * piece);
    }

    /** Back by so much. */
    void pull(double by) {
        for (int k = 0; k < Math.round(by / STEP) && points.size() > 1; k++) points.removeLast();
        entityData.set(LENGTH, (float) length());
    }

    /** Somebody has made light where they lie. */
    boolean lit(ServerLevel level) {
        for (int k = 0; k < points.size(); k += 3) if (light(level, points.get(k)) > LIGHT) return true;
        return false;
    }

    /** Is the ground they were laid on still there, and nothing built on them? */
    boolean lie() {
        for (int k = 0; k < points.size(); k += 3) {
            Vec3 at = points.get(k);
            BlockPos under = BlockPos.containing(at.x, at.y - 0.02, at.z), over = BlockPos.containing(at.x, at.y + 0.02, at.z);
            var shape = level().getBlockState(under).getCollisionShape(level(), under);
            if (shape.isEmpty() || Math.abs(under.getY() + shape.max(Direction.Axis.Y) - at.y) > 0.01 || !over.equals(under) && !level().getBlockState(over).getCollisionShape(level(), over).isEmpty()) return false;
        }
        return true;
    }

    /** Whom the hands can close on: whoever has their feet on the ground there. */
    @Nullable LivingEntity catches() {
        Vec3 tip = tip();
        if (teller == null || length() < 1) return null;
        return Blows.around(teller, tip, 0.45, 1).stream().filter(e -> e.onGround() && Math.abs(e.getY() - tip.y) < 0.6 && !e.isPassenger() && !e.isSleeping()).findFirst().orElse(null);
    }

    void retreat() { if (state() == CREEPS) entityData.set(STATE, RETREATS); }

    void burn(ServerLevel level) {
        entityData.set(STATE, BURNS);
        for (int k = 0; k < points.size(); k += 4) level.sendParticles(ParticleTypes.FLAME, points.get(k).x, points.get(k).y + 0.08, points.get(k).z, 1, 0.25, 0.02, 0.25, 0.01);
    }

    @Override
    public void tick() {
        super.tick();
        age++;
        if (!(level() instanceof ServerLevel)) {
            before = points.isEmpty() ? 0 : (float) length();
            if (state() == BURNS) burning++;
            follow();
            return;
        }
        if (teller == null || !teller.isAlive() || teller.isRemoved() || teller.level() != level() || age > 400) discard();
        else if (state() == RETREATS) {
            pull(0.6);
            if (length() < 0.3) discard();
        } else if (state() == BURNS && ++burning > 16) discard();
        else if (state() == CREEPS && !teller.lays(this)) retreat();
    }

    /** The same way as on the server. */
    private void follow() {
        long bends = entityData.get(BENDS);
        if (points.isEmpty() || known != bends && !samePast(bends)) {
            points.clear();
            points.add(position());
        }
        known = bends;
        int want = Math.round(entityData.get(LENGTH) / (float) STEP) + 1;
        while (points.size() > Math.max(1, want)) points.removeLast();
        while (points.size() < want) {
            Vec3 p = next();
            if (p == null) return;
            points.add(p);
        }
    }

    private boolean samePast(long bends) {
        int piece = Math.min(PIECES - 1, Math.max(0, points.size() - 2) / PIECE);
        long mask = piece >= 21 ? -1 : ~(-1L << 3 * (piece + 1));
        return (known & mask) == (bends & mask);
    }

    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}
}
