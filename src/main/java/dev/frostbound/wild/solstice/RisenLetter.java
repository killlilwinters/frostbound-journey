package dev.frostbound.wild.solstice;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** A letter that goes on by itself: up until nobody can see it any more, or down from there into a pair of antlers. Or one that has not got up there, and lies in the snow until a {@link WishHart} bows to it. It is only the picture of one. The letter itself is in the hart, or has arrived. */
public class RisenLetter extends Entity implements GeoEntity {
    static final int UP = 70, FADES = 14;
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(RisenLetter.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> LIES = SynchedEntityData.defineId(RisenLetter.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("misc.idle"), LIE = RawAnimation.begin().thenLoop("misc.lie");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private Vec3 to = Vec3.ZERO;
    private boolean up;

    public RisenLetter(EntityType<? extends RisenLetter> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    static RisenLetter up(ServerLevel level, Vec3 from, float yaw) { return new RisenLetter(level, from, from, yaw, UP, true); }

    static RisenLetter down(ServerLevel level, Vec3 to, float yaw, int ticks) { return new RisenLetter(level, to.add(0, 5, 0), to, yaw, ticks, false); }

    /** For as long as it may take a hart to get there. */
    static RisenLetter lies(ServerLevel level, Vec3 at, float yaw) {
        RisenLetter one = new RisenLetter(level, at, at, yaw, 360, false);
        one.entityData.set(LIES, true);
        return one;
    }

    /** It gets up out of the snow, and is there after so many ticks. */
    void comes(Vec3 to, int ticks) {
        this.to = to;
        entityData.set(LIES, false);
        entityData.set(LIFE, tickCount + ticks);
    }

    private RisenLetter(ServerLevel level, Vec3 from, Vec3 to, float yaw, int life, boolean up) {
        this(SolsticeLife.RISEN_LETTER.get(), level);
        setPos(from);
        setYRot(yaw);
        this.to = to;
        this.up = up;
        entityData.set(LIFE, life);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(LIFE, UP).define(LIES, false); }

    int life() { return entityData.get(LIFE); }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (tickCount > life()) {
            if (up) level.playSound(null, getX(), getY(), getZ(), SolsticeLife.HEARD.get(), getSoundSource(), 3, 1);
            discard();
            return;
        }
        if (entityData.get(LIES)) return;
        double left = Math.max(1, life() - tickCount);
        setPos(up ? position().add(0, Math.min(0.2, 0.02 + tickCount * 0.004), 0) : position().add(to.subtract(position()).scale(Math.min(1, 1.6 / left))));
        if (tickCount % 3 == 0) level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.1, getZ(), 1, 0.15, 0.05, 0.15, 0.002);
    }

    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float damage) { return false; }
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}
    @Override protected InterpolationHandler createInterpolationHandler() { return LinearInterpolationHandler.create(this); }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(new AnimationController<RisenLetter>("drift", 4, test -> test.setAndContinue(entityData.get(LIES) ? LIE : IDLE))); }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}
