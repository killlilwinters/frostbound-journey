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
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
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

/** The 11:53, or as much of it as has come: an engine and two wagons one can see through. It runs where the {@link IceTrack} goes and is gone where that ends. Whoever is in the way it takes along to there, and never farther. */
public class PaleTrain extends Entity implements GeoEntity {
    static final double SPEED = 0.55;
    private static final EntityDataAccessor<Float> THERE = SynchedEntityData.defineId(PaleTrain.class, EntityDataSerializers.FLOAT);
    private static final RawAnimation ROLLS = RawAnimation.begin().thenLoop("move.roll");
    /** Somebody is swept along for no longer than this. */
    private static final int LONGEST = 24;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private @Nullable TheSwitchman man;
    private @Nullable IceTrack track;
    private List<IceTrack.Cell> way = List.of();
    private double gone;
    private boolean decided, engine;
    private final Map<LivingEntity, Integer> swept = new HashMap<>();
    private final Set<LivingEntity> hit = new HashSet<>();

    public PaleTrain(EntityType<? extends PaleTrain> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** @param behind how far behind the engine it runs: nought for the engine itself */
    static PaleTrain send(ServerLevel level, TheSwitchman man, IceTrack track, double behind) {
        PaleTrain one = new PaleTrain(behind == 0 ? TrainLife.PALE_ENGINE.get() : TrainLife.PALE_WAGON.get(), level);
        one.man = man;
        one.track = track;
        one.engine = behind == 0;
        one.gone = -behind;
        one.way = track.way(IceTrack.OUT);
        one.place(0);
        level.addFreshEntity(one);
        return one;
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(THERE, 0F); }

    /** How much of it is there: it comes out of nothing and goes into nothing. */
    float there() { return entityData.get(THERE); }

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
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (man == null || !man.isAlive() || track == null || track.isRemoved() || track.melts()) {
            vanish(level);
            return;
        }
        if (!decided && gone >= track.trunk() - 0.5) {
            decided = true;
            way = track.way(track.set() ? IceTrack.BACK : IceTrack.OUT);
        }
        gone += SPEED;
        double far = way.size() - gone;
        if (far <= 0) {
            vanish(level);
            return;
        }
        entityData.set(THERE, (float) Math.clamp(Math.min(gone / 2.5, far / 2), 0, 1));
        place(Math.max(0, gone));
        if (gone <= 0) return;
        if (engine) {
            if (tickCount % 8 == 1) playSound(TrainLife.TRAIN.get(), 1.4F, 1);
            if (tickCount % 2 == 0) level.sendParticles(ParticleTypes.WHITE_SMOKE, getX(), getY() + 1.7, getZ(), 2, 0.1, 0.1, 0.1, 0.02);
        }
        if (tickCount % 2 == 0) level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.1, getZ(), 2, 0.4, 0.05, 0.4, 0.02);
        strike(level);
        sweep(level, far);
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
            if (!one.isAlive() || one.isRemoved() || one.level() != level || one.isPassenger() || e.getValue() > LONGEST || far < 1.6 || one.distanceToSqr(this) > 9) {
                one.setDeltaMovement(one.getDeltaMovement().multiply(0.2, 1, 0.2));
                one.needsSync = true;
                return true;
            }
            e.setValue(e.getValue() + 1);
            int k = Math.clamp((int) (gone + 1), 0, way.size() - 1);
            Vec3 to = way.get(k).on(Math.clamp(gone + 1 - k, 0, 1)).subtract(one.position());
            double flat = Math.max(0.01, to.horizontalDistance()), fast = Math.min(flat, SPEED * 1.15) / flat;
            one.setDeltaMovement(to.x * fast, to.y > 0.3 && one.onGround() ? 0.42 : Math.min(one.getDeltaMovement().y, 0.15), to.z * fast);
            one.fallDistance = 0;
            one.needsSync = true;
            return false;
        });
    }

    private void vanish(ServerLevel level) {
        for (LivingEntity one : swept.keySet()) {
            one.setDeltaMovement(one.getDeltaMovement().multiply(0.2, 1, 0.2));
            one.needsSync = true;
        }
        level.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.7, getZ(), 14, 0.4, 0.4, 0.4, 0.03);
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.7, getZ(), 20, 0.4, 0.4, 0.4, 0.05);
        discard();
    }

    @Override protected InterpolationHandler createInterpolationHandler() { return LinearInterpolationHandler.create(this); }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(new AnimationController<PaleTrain>("wheels", 0, test -> test.setAndContinue(ROLLS))); }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}
