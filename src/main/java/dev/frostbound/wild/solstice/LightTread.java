package dev.frostbound.wild.solstice;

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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** What a {@link WishHart} treads on where there is nothing to tread on. It is there for as long as the hoof is, and carries nobody else. */
public class LightTread extends Entity implements GeoEntity {
    static final int FADES = 6;
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(LightTread.class, EntityDataSerializers.INT);
    private static final RawAnimation SHOW = RawAnimation.begin().thenPlayAndHold("misc.show");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    public LightTread(EntityType<? extends LightTread> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    LightTread(ServerLevel level, Vec3 at, float yaw, int life) {
        this(SolsticeLife.LIGHT_TREAD.get(), level);
        setPos(at);
        setYRot(yaw);
        entityData.set(LIFE, life);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(LIFE, 18); }

    int life() { return entityData.get(LIFE); }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && tickCount > life()) discard();
    }

    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float damage) { return false; }
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(new AnimationController<LightTread>("show", 0, test -> test.setAndContinue(SHOW))); }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}
