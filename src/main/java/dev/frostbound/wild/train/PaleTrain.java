package dev.frostbound.wild.train;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.frostbound.wild.Blows;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The 11:53, or as much of it as has come: an engine and two wagons one can see through. It runs where the {@link IceTrack} goes. Where that ends it brakes, stands there for a moment,
 * and then it is not there any more. Whoever is in the way it takes along to there, and never farther. The engine leads; the wagons do what it does. */
public class PaleTrain extends Entity implements GeoEntity {
    static final double SPEED = 0.55;
    /** How much slower it gets in a tick when it brakes, how far before the last of the rails it comes to a stop, and for how long it stands there and then fades. */
    private static final double BRAKES = 0.042, STOP = 0.3;
    private static final int STANDS = 14, FADES = 16, BREAKS_OFF = 12;
    private static final EntityDataAccessor<Float> THERE = SynchedEntityData.defineId(PaleTrain.class, EntityDataSerializers.FLOAT);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("misc.idle");
    /** Somebody is swept along for no longer than this. */
    private static final int LONGEST = 24;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private @Nullable TheSwitchman man;
    private @Nullable IceTrack track;
    private List<IceTrack.Cell> way = List.of();
    private double gone;
    private boolean decided, engine, leaves;
    private @Nullable PaleTrain lead;
    private double behind, speed = SPEED;
    private int stood, faded;
    /** How far it has rolled, on the client: its wheels turn by that and by nothing else. */
    private float rolled, rolledBefore;
    private final Map<LivingEntity, Integer> swept = new HashMap<>();
    private final Set<LivingEntity> hit = new HashSet<>();

    public PaleTrain(EntityType<? extends PaleTrain> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** @param behind how far behind the engine it runs: nought for the engine itself */
    static PaleTrain send(ServerLevel level, TheSwitchman man, IceTrack track, double behind, @Nullable PaleTrain lead) {
        PaleTrain one = new PaleTrain(behind == 0 ? TrainLife.PALE_ENGINE.get() : TrainLife.PALE_WAGON.get(), level);
        one.man = man;
        one.track = track;
        one.engine = behind == 0;
        one.lead = lead;
        one.behind = behind;
        one.gone = -behind;
        one.way = track.way(IceTrack.OUT);
        one.place(0);
        level.addFreshEntity(one);
        return one;
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(THERE, 0F); }

    /** How much of it is there: it comes out of nothing and goes into nothing. */
    float there() { return entityData.get(THERE); }

    float rolled(float partialTick) { return Mth.lerp(partialTick, rolledBefore, rolled); }

    /** Does it stand at the end of the rails? */
    boolean stands() { return speed == 0; }

    private void place(double at) {
        int k = Math.clamp((int) at, 0, way.size() - 1);
        IceTrack.Cell cell = way.get(k);
        double t = Math.clamp(at - k, 0, 1);
        Vec3 p = cell.on(t), ahead = cell.way(t);
        setPos(p.x, p.y + 0.06, p.z);
        setYRot((float) (Mth.atan2(ahead.z, ahead.x) * Mth.RAD_TO_DEG) - 90);
        setXRot((float) (-Mth.atan2(ahead.y, ahead.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    @Override
    public void tick() {
        Vec3 before = position();
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            rolledBefore = rolled;
            double far = position().distanceTo(before);
            if (far < 2) rolled += (float) far;                                                                    // more than that is no rolling: it has only just been put there
            return;
        }
        if (lead != null && lead.isRemoved()) {
            discard();
            return;
        }
        if (man == null || !man.isAlive() || track == null || track.isRemoved() || track.melts() || lead != null && lead.leaves) leaves = true;                 // whoever has called it is gone, and so it goes too
        if (lead != null) follow(lead);
        else drive();
        double far = way.size() - gone;
        if (faded >= (leaves ? BREAKS_OFF : FADES)) {
            vanish(level);
            return;
        }
        entityData.set(THERE, (float) (Math.clamp(gone / 2.5, 0, 1) * (1 - faded / (double) (leaves ? BREAKS_OFF : FADES))));
        place(Math.max(0, gone));
        if (gone <= 0 || leaves) {
            if (leaves) letGo(0.45);
            return;
        }
        if (speed == 0) {
            letGo(0.45);
            if (engine && stood == 1) playSound(SoundEvents.FIRE_EXTINGUISH, 0.5F, 0.6F);
            if (engine && stood < 10 && stood % 2 == 1) for (int side = -1; side <= 1; side += 2) {
                Vec3 out = Vec3.directionFromRotation(0, getYRot() + side * 90);
                level.sendParticles(ParticleTypes.CLOUD, getX() + out.x * 0.6, getY() + 0.3, getZ() + out.z * 0.6, 0, out.x, 0.1, out.z, 0.12);
            }
            return;
        }
        if (engine) {
            if (tickCount % 8 == 1) playSound(TrainLife.TRAIN.get(), 1.4F, 1);
            if (tickCount % 2 == 0) level.sendParticles(ParticleTypes.WHITE_SMOKE, getX(), getY() + 1.7, getZ(), 2, 0.1, 0.1, 0.1, 0.02);
        }
        if (tickCount % 2 == 0) level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.1, getZ(), 2, 0.4, 0.05, 0.4, 0.02);
        strike(level);
        sweep(level, far);
    }

    /** At the points it is decided where it goes. Before the last of the rails it gets slower, as heavy things do. */
    private void drive() {
        if (!decided && track != null && gone >= track.trunk() - 0.5) {
            decided = true;
            way = track.way(track.set() ? IceTrack.BACK : IceTrack.OUT);
        }
        double far = way.size() - STOP - gone;
        speed = far < 0.02 ? 0 : Math.min(far, Math.clamp(Math.sqrt(2 * BRAKES * far), 0.03, SPEED));
        gone += speed;
        if (speed == 0) stood++;
        if (leaves || stood > STANDS) faded++;
    }

    private void follow(PaleTrain first) {
        decided = first.decided;
        way = first.way;
        speed = first.speed;
        gone = first.gone - behind;
        stood = first.stood;
        faded = first.faded;
    }

    private void letGo(double keeps) {
        for (LivingEntity one : swept.keySet()) {
            one.setDeltaMovement(one.getDeltaMovement().multiply(keeps, 1, keeps));
            one.needsSync = true;
        }
        swept.clear();
    }

    private void strike(ServerLevel level) {
        if (man == null) return;
        if (track != null && decided && track.set() && getBoundingBox().inflate(0.1, 0, 0.1).intersects(man.getBoundingBox())) man.struck(level, this);
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.15, 0, 0.15), e -> Blows.victim(man, e) && !hit.contains(e) && !e.isPassenger() && !e.isSleeping())) {
            hit.add(one);
            if (!man.hits(one)) continue;
            Blows.strike(level, man, one, 1.35, position(), 0);
            Blows.chill(one, 4, man);
            playSound(TrainLife.HIT.get(), 1.2F, 1);
            swept.put(one, 0);
        }
    }

    /** Along the rails, where there is ground under them all the way, and no farther than to the last of them. */
    private void sweep(ServerLevel level, double far) {
        swept.entrySet().removeIf(e -> {
            LivingEntity one = e.getKey();
            boolean there = one.isAlive() && !one.isRemoved() && one.level() == level && !one.isPassenger();
            if (there && (far < 3 || speed < SPEED * 0.8) && engine) {                                             // it brakes, and they do not: off they go, beside the rails, not under the wheels
                off(level, one);
                return true;
            }
            if (!there || e.getValue() > LONGEST || far < 1 || one.distanceToSqr(this) > 9) {
                one.setDeltaMovement(one.getDeltaMovement().multiply(0.45, 1, 0.45));
                one.needsSync = true;
                return true;
            }
            e.setValue(e.getValue() + 1);
            int k = Math.clamp((int) (gone + 1), 0, way.size() - 1);
            Vec3 to = way.get(k).on(Math.clamp(gone + 1 - k, 0, 1)).subtract(one.position());
            double flat = Math.max(0.01, to.horizontalDistance()), fast = Math.min(flat, speed * 1.15) / flat;
            one.setDeltaMovement(to.x * fast, to.y > 0.3 && one.onGround() ? 0.42 : Math.min(one.getDeltaMovement().y, 0.15), to.z * fast);
            one.fallDistance = 0;
            one.needsSync = true;
            return false;
        });
    }

    /** Forward and to the side on which there is ground to fall on. If there is none on either they are only let go. */
    private void off(ServerLevel level, LivingEntity one) {
        Vec3 ahead = Vec3.directionFromRotation(0, getYRot());
        int first = one.position().subtract(position()).dot(ahead.yRot(Mth.HALF_PI)) >= 0 ? 1 : -1;
        for (int side : new int[] {first, -first}) {
            Vec3 out = ahead.yRot(side * Mth.HALF_PI);
            boolean ground = true;
            for (double d = 0.5; d <= 2; d += 0.5) ground &= IceTrack.ground(level, BlockPos.containing(one.position().add(out.scale(d)).add(ahead.scale(d * 0.8)))) != null;
            if (!ground) continue;
            one.setDeltaMovement(out.x * 0.3 + ahead.x * 0.24, 0.3, out.z * 0.3 + ahead.z * 0.24);
            one.fallDistance = 0;
            one.needsSync = true;
            return;
        }
        one.setDeltaMovement(one.getDeltaMovement().multiply(0.2, 1, 0.2));
        one.needsSync = true;
    }

    private void vanish(ServerLevel level) {
        letGo(0.2);
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.7, getZ(), 12, 0.4, 0.4, 0.4, 0.05);
        discard();
    }

    @Override protected InterpolationHandler createInterpolationHandler() { return LinearInterpolationHandler.create(this); }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(new AnimationController<PaleTrain>("idle", 0, test -> test.setAndContinue(IDLE))); }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}
