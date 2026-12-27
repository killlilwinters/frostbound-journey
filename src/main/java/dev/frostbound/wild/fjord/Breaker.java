package dev.frostbound.wild.fjord;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.glacier.Footing;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The sea that the {@link Figurehead} brings with her: five blocks wide, and it runs ten blocks straight ahead over ice, snow and water. It takes along whoever has no hold, a few steps and never over an edge or into the
 * water. A wall breaks it, and behind a wall one stays dry. It wets nothing and changes no block; at the end of its way it is only snow.
 */
public class Breaker extends Entity implements GeoEntity {
    static final double FAR = 10, HALF = 2.4;
    private static final double FAST = 0.55;
    private static final int CARRIES = 7, ENDS = 14;
    private static final EntityDataAccessor<Boolean> SPENT = SynchedEntityData.defineId(Breaker.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation RUNS = RawAnimation.begin().thenPlay("misc.rise").thenLoop("misc.idle"), RUNS_OUT = RawAnimation.begin().thenPlayAndHold("misc.run_out");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final Set<LivingEntity> met = new HashSet<>();
    private final Map<LivingEntity, Integer> carried = new HashMap<>();
    private @Nullable Figurehead by;
    private Vec3 way = Vec3.ZERO, from = Vec3.ZERO;
    private double gone;
    private int left = ENDS;

    public Breaker(EntityType<? extends Breaker> type, Level level) { super(type, level); }

    static Breaker launch(ServerLevel level, Figurehead by, Vec3 at, Vec3 way) {
        Breaker one = new Breaker(FjordLife.BREAKER.get(), level);
        one.by = by;
        one.way = way;
        one.from = by.position().add(0, 0.9, 0);
        one.setPos(at.x, by.getY(), at.z);
        one.setYRot((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90);
        level.addFreshEntity(one);
        return one;
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(SPENT, false); }

    boolean spent() { return entityData.get(SPENT); }

    /** That was all. It falls in on itself. */
    void runOut() {
        if (!spent()) entityData.set(SPENT, true);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (by == null || by.isRemoved() && !by.isDeadOrDying()) {
            letGo();
            discard();
            return;
        }
        carry(level);
        if (spent()) {
            if (carried.isEmpty() && --left <= 0) discard();
            return;
        }
        Vec3 to = position().add(way.scale(FAST));
        double y = surface(level, to);
        if (Double.isNaN(y) || (gone += FAST) > FAR) {
            foam(level, 5);
            playSound(FjordLife.WAVE.get(), 1.2F, 1.3F);
            runOut();
            return;
        }
        setPos(to.x, Mth.lerp(0.6, getY(), y), to.z);
        foam(level, 1);
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(HALF + 0.5, 1, HALF + 0.5), e -> Blows.victim(by, e) && !met.contains(e))) {
            Vec3 off = one.position().subtract(position());
            double along = off.x * way.x + off.z * way.z, aside = Math.abs(off.x * way.z - off.z * way.x), wide = one.getBbWidth() / 2;
            if (Math.abs(along) > 0.6 + wide || aside > HALF + wide || off.y > 1.7 || off.y < -1.6 || !open(one)) continue;
            met.add(one);
            boolean braced = Figurehead.braced(one);
            if (!Blows.strike(level, by, one, braced ? 0.5 : 1.25, position(), 0)) continue;
            one.clearFire();
            one.playSound(FjordLife.WASH.get(), 1, 1);
            if (braced) {
                one.setDeltaMovement(Vec3.ZERO);                                                                  // the blow alone would lift one up and push one along
                one.needsSync = true;
                continue;
            }
            Blows.chill(one, 3, by);
            carried.put(one, CARRIES);
        }
    }

    /** A few steps with the water, and then it sets one down again. */
    private void carry(ServerLevel level) {
        carried.entrySet().removeIf(e -> {
            LivingEntity one = e.getKey();
            int more = e.getValue() - 1;
            e.setValue(more);
            if (one.isAlive() && more > 0 && Footing.push(level, one, way.scale(0.48).add(0, 0.04, 0), 1.6)) return false;
            Figurehead.stop(one, 0.1);
            return true;
        });
    }

    private void letGo() {
        for (LivingEntity one : carried.keySet()) Figurehead.stop(one, 0.1);
        carried.clear();
    }

    @Override
    public void onRemoval(RemovalReason reason) {
        super.onRemoval(reason);
        letGo();
    }

    /** What it runs on: ground or water. NaN if it is a wall, or a hole it would fall into. */
    private double surface(ServerLevel level, Vec3 at) {
        BlockPos p = BlockPos.containing(at.x, getY() + 0.3, at.z);
        for (int k = 1; k >= -2; k--) {
            BlockPos q = p.above(k);
            double top = Footing.top(level, q);
            if (Double.isNaN(top) && level.getFluidState(q).isEmpty()) continue;
            return !Double.isNaN(Footing.top(level, q.above())) ? Double.NaN : Double.isNaN(top) ? q.getY() + 0.9 : top;
        }
        return Double.NaN;
    }

    private boolean open(LivingEntity one) {
        return level().clip(new ClipContext(from, one.position().add(0, Math.min(0.9, one.getBbHeight() * 0.8), 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    private void foam(ServerLevel level, int how) {
        for (double s = -HALF; s <= HALF; s += 0.8) {
            double x = getX() + way.z * s, z = getZ() - way.x * s;
            level.sendParticles(ParticleTypes.SPLASH, x, getY() + 0.3, z, 3 * how, 0.3, 0.2, 0.3, 0.1);
            if (random.nextInt(3) < how) level.sendParticles(ParticleTypes.CLOUD, x, getY() + 1.2, z, how, 0.2, 0.2, 0.2, 0.02);
        }
    }

    @Override protected InterpolationHandler createInterpolationHandler() { return LinearInterpolationHandler.create(this); }

    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }

    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(new AnimationController<Breaker>("sea", 0, test -> test.setAndContinue(spent() ? RUNS_OUT : RUNS))); }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}
