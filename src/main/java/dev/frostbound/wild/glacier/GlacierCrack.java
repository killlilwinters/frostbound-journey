package dev.frostbound.wild.glacier;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Where a {@link Serac} is about to fall. It is only drawn on the ground, half a block at a time and each half at the height the ground has there, and it closes again. No block is changed for it. How high the ground is is
 * known to the server, so it is sent: six bits for each half block, in sixteenths.
 */
public class GlacierCrack extends Entity implements GeoEntity {
    /** As in the model: STEPS in tools/mobs/wild/aurora_glacier.py. */
    static final int STEPS = 10;
    private static final int NONE = 63, MIDDLE = 31, OPEN = 60, CLOSES = 60;
    private static final EntityDataAccessor<Long> GROUND = SynchedEntityData.defineId(GlacierCrack.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> BURST = SynchedEntityData.defineId(GlacierCrack.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation RUNS = RawAnimation.begin().thenPlayAndHold("misc.idle"), TEETH = RawAnimation.begin().thenPlayAndHold("misc.burst");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private @Nullable Serac tower;
    private int age;

    public GlacierCrack(EntityType<? extends GlacierCrack> type, Level level) { super(type, level); }

    static GlacierCrack open(ServerLevel level, Serac tower, Vec3 way, double[] ground) {
        GlacierCrack one = new GlacierCrack(GlacierLife.GLACIER_CRACK.get(), level);
        one.tower = tower;
        one.setPos(tower.position().add(way.scale(0.4)));
        one.setYRot((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90);
        long all = 0;
        for (int k = 0; k < STEPS; k++) {
            long bits = Double.isNaN(ground[k]) ? NONE : Math.clamp(Math.round((ground[k] - tower.getY()) * 16) + MIDDLE, 0, NONE - 1);
            all |= bits << 6 * k;
        }
        one.entityData.set(GROUND, all);
        level.addFreshEntity(one);
        return one;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(GROUND, 0L);
        data.define(BURST, false);
    }

    /** How much higher the ground is there than under the tower, in sixteenths, or null where there is none. */
    @Nullable Integer height(int k) {
        int bits = (int) (entityData.get(GROUND) >>> 6 * k & NONE);
        return bits == NONE ? null : bits - MIDDLE;
    }

    /** It has fallen: up come the teeth. */
    void burst() {
        entityData.set(BURST, true);
        age = 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel && (++age > (entityData.get(BURST) ? CLOSES : OPEN) || !entityData.get(BURST) && (tower == null || !tower.isAlive() || !tower.acts().is(Serac.TOPPLE)))) discard();
    }

    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }

    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<GlacierCrack>("ice", 0, test -> test.setAndContinue(entityData.get(BURST) ? TEETH : RUNS)));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}
